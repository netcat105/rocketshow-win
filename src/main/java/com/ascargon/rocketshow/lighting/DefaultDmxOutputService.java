package com.ascargon.rocketshow.lighting;

import com.ascargon.rocketshow.settings.SettingsService;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

@Service
public class DefaultDmxOutputService implements DmxOutputService {

    private final static Logger logger = LoggerFactory.getLogger(DefaultDmxOutputService.class);

    // Receivers drop their output after a few seconds without data (sACN after 2.5 seconds)
    private static final long KEEP_ALIVE_MILLIS = 900;

    private static final String SOURCE_NAME = "Rocket Show";

    private final SettingsService settingsService;

    // Package visible for the tests, which receive on other ports
    int artNetPort = ArtNetPacket.PORT;
    int sacnPort = SacnPacket.PORT;

    // The same source after a restart, as sACN asks
    private final UUID cid = UUID.nameUUIDFromBytes(("rocketshow-" + getHostName()).getBytes(StandardCharsets.UTF_8));

    private MulticastSocket socket;

    // The last values of each output, to send them again
    private final Map<Output, Frame> frames = new ConcurrentHashMap<>();

    private final Map<Output, Integer> sequences = new ConcurrentHashMap<>();

    // The last error of each output, which could not be sent
    private final Map<Output, String> errors = new ConcurrentHashMap<>();

    private ScheduledExecutorService keepAliveExecutor;

    private record Output(DmxProtocol protocol, int universe, String destination) {
    }

    private record Frame(short[] values, long sentMillis) {
    }

    public DefaultDmxOutputService(@Lazy SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @Override
    public void send(LightingUniverse lightingUniverse, short[] values) {
        if (lightingUniverse.getUniverseId() == null) {
            return;
        }

        DmxProtocol protocol = lightingUniverse.getProtocol() == null ? DmxProtocol.ARTNET : lightingUniverse.getProtocol();
        String destination = lightingUniverse.getDestination() == null ? "" : lightingUniverse.getDestination().trim();
        Output output = new Output(protocol, lightingUniverse.getUniverseId(), destination);

        short[] copy = Arrays.copyOf(values, 512);
        sendOutput(output, copy);
        startKeepAlive();
    }

    private synchronized void sendOutput(Output output, short[] values) {
        frames.put(output, new Frame(values, System.currentTimeMillis()));

        try {
            byte[] packet = createPacket(output, values);
            InetAddress address = getAddress(output);
            int port = output.protocol() == DmxProtocol.SACN ? sacnPort : artNetPort;

            getSocket().send(new DatagramPacket(packet, packet.length, address, port));

            if (errors.remove(output) != null) {
                logger.info("Sending the lighting with {} to universe {} works again", output.protocol(), output.universe());
            }
        } catch (Exception e) {
            String error = "Could not send the lighting with " + getProtocolName(output.protocol()) + " to universe "
                    + output.universe() + (output.destination().isEmpty() ? "" : " at " + output.destination()) + ": "
                    + e.getMessage();

            // Once, not 40 times a second
            if (!error.equals(errors.put(output, error))) {
                logger.error(error, e);
            }

            // A broken socket (e.g. the network adapter is gone) is opened again
            closeSocket();
        }
    }

    private byte[] createPacket(Output output, short[] values) {
        int sequence = sequences.merge(output, 1, (previous, one) -> previous % 255 + 1);

        if (output.protocol() == DmxProtocol.SACN) {
            return SacnPacket.data(cid, SOURCE_NAME, output.universe(), sequence, values);
        }

        return ArtNetPacket.dmx(output.universe(), sequence, values);
    }

    private InetAddress getAddress(Output output) throws IOException {
        if (!output.destination().isEmpty()) {
            return InetAddress.getByName(output.destination());
        }

        if (output.protocol() == DmxProtocol.SACN) {
            return SacnPacket.multicastAddress(output.universe());
        }

        // The broadcast of the chosen network adapter. Without one, Windows sends 255.255.255.255 only to one adapter.
        InterfaceAddress interfaceAddress = getInterfaceAddress();
        if (interfaceAddress != null && interfaceAddress.getBroadcast() != null) {
            return interfaceAddress.getBroadcast();
        }

        return InetAddress.getByName("255.255.255.255");
    }

    private String getProtocolName(DmxProtocol protocol) {
        return protocol == DmxProtocol.SACN ? "sACN" : "Art-Net";
    }

    // The address of the network adapter chosen in the settings, if it still exists
    private InterfaceAddress getInterfaceAddress() throws SocketException {
        String address = settingsService.getSettings().getDmxNetworkInterfaceAddress();
        if (address == null || address.isBlank()) {
            return null;
        }

        for (NetworkInterface networkInterface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
            for (InterfaceAddress interfaceAddress : networkInterface.getInterfaceAddresses()) {
                if (address.equals(interfaceAddress.getAddress().getHostAddress())) {
                    return interfaceAddress;
                }
            }
        }

        return null;
    }

    private MulticastSocket getSocket() throws IOException {
        if (socket != null) {
            return socket;
        }

        InterfaceAddress interfaceAddress = getInterfaceAddress();

        MulticastSocket multicastSocket;
        if (interfaceAddress == null) {
            multicastSocket = new MulticastSocket(0);
        } else {
            multicastSocket = new MulticastSocket(new InetSocketAddress(interfaceAddress.getAddress(), 0));
            multicastSocket.setNetworkInterface(NetworkInterface.getByInetAddress(interfaceAddress.getAddress()));
            logger.info("Sending the lighting from the network adapter {}", interfaceAddress.getAddress().getHostAddress());
        }

        multicastSocket.setBroadcast(true);
        multicastSocket.setTimeToLive(16);
        socket = multicastSocket;
        return socket;
    }

    private synchronized void closeSocket() {
        if (socket != null) {
            socket.close();
            socket = null;
        }
    }

    private synchronized void startKeepAlive() {
        if (keepAliveExecutor != null) {
            return;
        }

        keepAliveExecutor = Executors.newSingleThreadScheduledExecutor(runnable -> {
            Thread thread = new Thread(runnable, "dmx-keep-alive");
            thread.setDaemon(true);
            return thread;
        });
        keepAliveExecutor.scheduleWithFixedDelay(this::sendAgain, 100, 100, TimeUnit.MILLISECONDS);
    }

    // Sends the values, which didn't change for a while, again
    private void sendAgain() {
        try {
            long now = System.currentTimeMillis();

            for (Map.Entry<Output, Frame> entry : frames.entrySet()) {
                if (now - entry.getValue().sentMillis() >= KEEP_ALIVE_MILLIS) {
                    sendOutput(entry.getKey(), entry.getValue().values());
                }
            }
        } catch (Exception e) {
            logger.error("Could not send the lighting again", e);
        }
    }

    @Override
    public synchronized void reconfigure() {
        frames.clear();
        errors.clear();
        closeSocket();
    }

    @Override
    public List<DmxNetworkInterface> getNetworkInterfaces() {
        List<DmxNetworkInterface> networkInterfaces = new ArrayList<>();

        try {
            for (NetworkInterface networkInterface : Collections.list(NetworkInterface.getNetworkInterfaces())) {
                if (!networkInterface.isUp() || networkInterface.isLoopback()) {
                    continue;
                }

                for (InterfaceAddress interfaceAddress : networkInterface.getInterfaceAddresses()) {
                    if (interfaceAddress.getAddress() instanceof Inet4Address) {
                        networkInterfaces.add(new DmxNetworkInterface(networkInterface.getDisplayName(), interfaceAddress.getAddress().getHostAddress()));
                    }
                }
            }
        } catch (SocketException e) {
            logger.error("Could not list the network adapters", e);
        }

        networkInterfaces.sort(Comparator.comparing(DmxNetworkInterface::getName));
        return networkInterfaces;
    }

    @Override
    public String getHealthyError() {
        return errors.values().stream().sorted().findFirst().orElse(null);
    }

    @Override
    @PreDestroy
    public synchronized void close() {
        if (keepAliveExecutor != null) {
            keepAliveExecutor.shutdownNow();
            keepAliveExecutor = null;
        }

        frames.clear();
        closeSocket();
    }

    private static String getHostName() {
        try {
            return InetAddress.getLocalHost().getHostName();
        } catch (Exception e) {
            return "localhost";
        }
    }

}
