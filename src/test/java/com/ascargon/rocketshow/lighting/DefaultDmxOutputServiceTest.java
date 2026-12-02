package com.ascargon.rocketshow.lighting;

import com.ascargon.rocketshow.settings.Settings;
import com.ascargon.rocketshow.settings.SettingsService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

// Sending the universes to a node on this computer
class DefaultDmxOutputServiceTest {

    private DatagramSocket node;
    private DefaultDmxOutputService dmxOutputService;

    @BeforeEach
    void setUp() throws Exception {
        node = new DatagramSocket(0, InetAddress.getLoopbackAddress());
        node.setSoTimeout(5000);

        SettingsService settingsService = mock(SettingsService.class);
        when(settingsService.getSettings()).thenReturn(new Settings());

        dmxOutputService = new DefaultDmxOutputService(settingsService);
        dmxOutputService.artNetPort = node.getLocalPort();
        dmxOutputService.sacnPort = node.getLocalPort();
    }

    @AfterEach
    void tearDown() {
        dmxOutputService.close();
        node.close();
    }

    private static LightingUniverse universe(DmxProtocol protocol, int universeId, String destination) {
        LightingUniverse lightingUniverse = new LightingUniverse();
        lightingUniverse.setProtocol(protocol);
        lightingUniverse.setUniverseId(universeId);
        lightingUniverse.setDestination(destination);
        return lightingUniverse;
    }

    private byte[] receive() throws Exception {
        DatagramPacket packet = new DatagramPacket(new byte[1024], 1024);
        node.receive(packet);
        return Arrays.copyOf(packet.getData(), packet.getLength());
    }

    private static short[] values(int channel, int value) {
        short[] values = new short[512];
        values[channel] = (short) value;
        return values;
    }

    @Test
    void sendsArtNetToTheNode() throws Exception {
        dmxOutputService.send(universe(DmxProtocol.ARTNET, 3, "127.0.0.1"), values(0, 200));

        byte[] packet = receive();
        assertEquals(530, packet.length);
        assertEquals(3, packet[14]);
        assertEquals(1, packet[12]);
        assertEquals(200, packet[18] & 0xFF);

        dmxOutputService.send(universe(DmxProtocol.ARTNET, 3, "127.0.0.1"), values(0, 100));

        packet = receive();
        assertEquals(2, packet[12]);
        assertEquals(100, packet[18] & 0xFF);
    }

    @Test
    void sendsSacnToTheNode() throws Exception {
        dmxOutputService.send(universe(DmxProtocol.SACN, 9, "127.0.0.1"), values(511, 42));

        byte[] packet = receive();
        assertEquals(SacnPacket.LENGTH, packet.length);
        assertEquals(9, packet[114]);
        assertEquals(42, packet[637]);
    }

    @Test
    void sendsTheLastValuesAgain() throws Exception {
        dmxOutputService.send(universe(DmxProtocol.ARTNET, 1, "127.0.0.1"), values(5, 77));
        receive();

        long start = System.currentTimeMillis();
        byte[] again = receive();

        // The receivers drop their output after a few seconds without data
        assertTrue(System.currentTimeMillis() - start < 2500);
        assertEquals(77, again[18 + 5] & 0xFF);
    }

    @Test
    void sendsNothingMoreAfterTheUniversesChanged() throws Exception {
        dmxOutputService.send(universe(DmxProtocol.ARTNET, 1, "127.0.0.1"), values(0, 1));
        receive();

        dmxOutputService.reconfigure();

        node.setSoTimeout(1500);
        assertThrows(SocketTimeoutException.class, this::receive);
    }

    @Test
    void sendsNothingWithoutAUniverse() {
        LightingUniverse lightingUniverse = universe(DmxProtocol.ARTNET, 1, "127.0.0.1");
        lightingUniverse.setUniverseId(null);

        dmxOutputService.send(lightingUniverse, values(0, 1));

        assertNull(dmxOutputService.getHealthyError());
    }

    @Test
    void tellsTheHealthWhenItCannotSend() {
        dmxOutputService.send(universe(DmxProtocol.ARTNET, 1, "no-such-node.invalid"), values(0, 1));

        String error = dmxOutputService.getHealthyError();
        assertNotNull(error);
        assertTrue(error.contains("Art-Net"), error);
        assertTrue(error.contains("no-such-node.invalid"), error);
    }

    @Test
    void tellsTheHealthAboutAUniverseOutOfRange() {
        dmxOutputService.send(universe(DmxProtocol.SACN, 0, "127.0.0.1"), values(0, 1));

        assertNotNull(dmxOutputService.getHealthyError());
    }

}
