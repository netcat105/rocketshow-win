package com.ascargon.rocketshow.audio;

import com.ascargon.rocketshow.settings.Settings;
import org.freedesktop.gstreamer.Caps;
import org.freedesktop.gstreamer.ElementFactory;
import org.freedesktop.gstreamer.Structure;
import org.freedesktop.gstreamer.device.Device;
import org.freedesktop.gstreamer.device.DeviceMonitor;
import org.freedesktop.gstreamer.elements.BaseSink;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
public class DefaultAudioService implements AudioService {

    private final static Logger logger = LoggerFactory.getLogger(DefaultAudioService.class);

    // The channels in the caps of a sound card, e.g. "channels=(int)[ 1, 8 ]" or "channels=(int){ 2, 6 }"
    private static final Pattern CHANNELS_PATTERN = Pattern.compile("channels=\\(int\\)(\\[[^]]*]|\\{[^}]*}|\\d+)");
    private static final Pattern NUMBER_PATTERN = Pattern.compile("\\d+");

    // The sinks of Windows: WASAPI2 (GStreamer 1.20 and later), else WASAPI. The others for development elsewhere.
    private static final List<String> SINKS = List.of("wasapi2sink", "wasapisink", "pulsesink", "alsasink", "osxaudiosink");

    // The devices as the device providers of the sinks tell them: the API and the property with the endpoint ID
    private static final Map<String, String> DEVICE_ID_PROPERTIES = Map.of(
            "wasapi2", "device.id",
            "wasapi", "device.strid"
    );

    @Override
    public List<AudioDevice> getAudioDevices() {
        logger.debug("List audio devices...");

        List<AudioDevice> audioDeviceList = new ArrayList<>();
        audioDeviceList.add(createDefaultAudioDevice());

        DeviceMonitor deviceMonitor = null;

        try {
            deviceMonitor = new DeviceMonitor();
            deviceMonitor.addFilter("Audio/Sink", Caps.fromString("audio/x-raw"));

            if (!deviceMonitor.start()) {
                logger.warn("Could not list the audio devices of Windows");
                return audioDeviceList;
            }

            List<DeviceInfo> deviceInfos = new ArrayList<>();
            for (Device device : deviceMonitor.getDevices()) {
                Structure properties = device.getProperties();
                String api = properties != null && properties.hasField("device.api") ? properties.getString("device.api") : null;
                String idProperty = api == null ? null : DEVICE_ID_PROPERTIES.get(api);

                if (idProperty == null || !properties.hasField(idProperty)) {
                    continue;
                }

                Caps caps = device.getCaps();
                deviceInfos.add(new DeviceInfo(api, properties.getString(idProperty), device.getDisplayName(), caps == null ? "" : caps.toString()));
            }

            audioDeviceList.addAll(toAudioDevices(deviceInfos));
        } catch (Throwable e) {
            logger.error("Could not list audio devices", e);
        } finally {
            if (deviceMonitor != null) {
                deviceMonitor.stop();
            }
        }

        logger.debug("Audio devices listed");
        return audioDeviceList;
    }

    // A device as a device provider of GStreamer tells it. Package visible for the tests.
    record DeviceInfo(String api, String id, String name, String caps) {
    }

    // The devices of WASAPI2, else the ones of WASAPI: both list the same outputs. Package visible for the tests.
    static List<AudioDevice> toAudioDevices(List<DeviceInfo> deviceInfos) {
        boolean wasapi2 = deviceInfos.stream().anyMatch(deviceInfo -> "wasapi2".equals(deviceInfo.api()));
        String api = wasapi2 ? "wasapi2" : "wasapi";

        List<AudioDevice> audioDeviceList = new ArrayList<>();
        Set<String> keys = new HashSet<>();

        for (DeviceInfo deviceInfo : deviceInfos) {
            if (!api.equals(deviceInfo.api()) || deviceInfo.id() == null || deviceInfo.id().isBlank() || !keys.add(deviceInfo.id())) {
                continue;
            }

            AudioDevice audioDevice = new AudioDevice();
            audioDevice.setKey(deviceInfo.id());
            audioDevice.setId(AudioDevice.getIdOfKey(deviceInfo.id()));
            audioDevice.setName(deviceInfo.name());
            audioDevice.setChannels(getMaxChannels(deviceInfo.caps()));
            audioDeviceList.add(audioDevice);
        }

        audioDeviceList.sort(Comparator.comparing(AudioDevice::getName, Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));
        return audioDeviceList;
    }

    private static AudioDevice createDefaultAudioDevice() {
        AudioDevice audioDevice = new AudioDevice();
        audioDevice.setKey(AudioDevice.DEFAULT_KEY);
        audioDevice.setId(AudioDevice.getIdOfKey(AudioDevice.DEFAULT_KEY));
        audioDevice.setName("Windows");
        return audioDevice;
    }

    @Override
    public int getMaxAvailableSinkChannels() {
        return 9999;
    }

    @Override
    public String getAudioDeviceElementName(AudioDevice audioDevice) {
        return "device" + audioDevice.getId();
    }

    private static String getSinkFactoryName() {
        for (String sink : SINKS) {
            if (ElementFactory.find(sink) != null) {
                return sink;
            }
        }

        return "fakesink";
    }

    @Override
    public BaseSink getGstAudioSink(AudioDevice audioDevice, boolean provideClock) {
        String sinkFactoryName = getSinkFactoryName();
        BaseSink sink = (BaseSink) ElementFactory.make(sinkFactoryName, "audiosink_" + getAudioDeviceElementName(audioDevice));

        if (sinkFactoryName.startsWith("wasapi")) {
            if (audioDevice.getKey() != null && !AudioDevice.DEFAULT_KEY.equals(audioDevice.getKey())) {
                sink.set("device", audioDevice.getKey());
            }

            sink.set("low-latency", true);
        }

        // Should be set by default but make sure it's really n'sync
        sink.set("sync", true);

        if (!"fakesink".equals(sinkFactoryName)) {
            sink.set("provide-clock", provideClock);
        }

        return sink;
    }

    @Override
    public int getChannelCountByAudioDevice(Settings settings, AudioDevice audioDevice) {
        int count = 0;

        for (AudioBus audioBus : settings.getAudioBusList()) {
            // A bus without device doesn't play
            if (audioBus.getAudioDevice() != null && audioBus.getAudioDevice().getId() == audioDevice.getId()) {
                count += audioBus.getChannels();
            }
        }

        return count;
    }

    @Override
    public List<AudioDevice> getAudioDeviceInUseList(Settings settings) {
        // Get all uniquely used audio devices
        Set<AudioDevice> audioDeviceSet = new HashSet<>();
        for (AudioBus audioBus : settings.getAudioBusList()) {
            if (audioBus.getAudioDevice() != null) {
                audioDeviceSet.add(audioBus.getAudioDevice());
            }
        }
        // Always in the same order
        return audioDeviceSet.stream().sorted(Comparator.comparingInt(AudioDevice::getId)).toList();
    }

    // The most channels in caps. Package visible for the tests.
    static int getMaxChannels(String caps) {
        int maxChannels = 0;
        Matcher matcher = CHANNELS_PATTERN.matcher(caps);

        while (matcher.find()) {
            Matcher numbers = NUMBER_PATTERN.matcher(matcher.group(1));
            while (numbers.find()) {
                maxChannels = Math.max(maxChannels, Integer.parseInt(numbers.group()));
            }
        }

        return maxChannels;
    }

}
