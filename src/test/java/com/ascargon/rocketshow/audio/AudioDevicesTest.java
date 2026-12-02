package com.ascargon.rocketshow.audio;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

/**
 * The audio devices offered for the audio buses, as the device providers of WASAPI tell them.
 */
class AudioDevicesTest {

    private static final String UMC_ID = "{0.0.0.00000000}.{8f3c2a7e-1111-4c2b-9d1e-0a1b2c3d4e5f}";
    private static final String SPEAKERS_ID = "{0.0.0.00000000}.{2b6d9c4a-2222-4f1e-8a7b-5c6d7e8f9a0b}";

    private static List<String> devices(List<DefaultAudioService.DeviceInfo> deviceInfos) {
        return DefaultAudioService.toAudioDevices(deviceInfos).stream()
                .map(audioDevice -> audioDevice.getName() + " (" + audioDevice.getChannels() + ")")
                .toList();
    }

    @Test
    void offersTheOutputsOfWasapi2() {
        List<DefaultAudioService.DeviceInfo> deviceInfos = List.of(
                new DefaultAudioService.DeviceInfo("wasapi2", UMC_ID, "OUT 1-8 (UMC1820)", "audio/x-raw, format=(string)F32LE, rate=(int)48000, channels=(int)8"),
                new DefaultAudioService.DeviceInfo("wasapi2", SPEAKERS_ID, "Speakers (Realtek(R) Audio)", "audio/x-raw, channels=(int)2"),
                // The same outputs through the older WASAPI
                new DefaultAudioService.DeviceInfo("wasapi", UMC_ID, "OUT 1-8 (UMC1820)", "audio/x-raw, channels=(int)8"),
                new DefaultAudioService.DeviceInfo("wasapi", SPEAKERS_ID, "Speakers (Realtek(R) Audio)", "audio/x-raw, channels=(int)2")
        );

        assertEquals(List.of("OUT 1-8 (UMC1820) (8)", "Speakers (Realtek(R) Audio) (2)"), devices(deviceInfos));
    }

    @Test
    void offersTheOutputsOfWasapiWithoutWasapi2() {
        List<DefaultAudioService.DeviceInfo> deviceInfos = List.of(
                new DefaultAudioService.DeviceInfo("wasapi", SPEAKERS_ID, "Speakers", "audio/x-raw, channels=(int)[ 1, 6 ]")
        );

        assertEquals(List.of("Speakers (6)"), devices(deviceInfos));
    }

    @Test
    void offersEachOutputOnce() {
        List<DefaultAudioService.DeviceInfo> deviceInfos = List.of(
                new DefaultAudioService.DeviceInfo("wasapi2", SPEAKERS_ID, "Speakers", ""),
                new DefaultAudioService.DeviceInfo("wasapi2", SPEAKERS_ID, "Speakers", ""),
                new DefaultAudioService.DeviceInfo("wasapi2", "", "Without ID", "")
        );

        assertEquals(List.of("Speakers (0)"), devices(deviceInfos));
    }

    @Test
    void keepsTheDeviceAfterARestart() {
        assertEquals(AudioDevice.getIdOfKey(UMC_ID), AudioDevice.getIdOfKey(new String(UMC_ID)));
        assertNotEquals(AudioDevice.getIdOfKey(UMC_ID), AudioDevice.getIdOfKey(SPEAKERS_ID));
        assertEquals(0, AudioDevice.getIdOfKey(AudioDevice.DEFAULT_KEY));
        assertNotEquals(0, AudioDevice.getIdOfKey(UMC_ID));

        AudioDevice audioDevice = DefaultAudioService.toAudioDevices(List.of(new DefaultAudioService.DeviceInfo("wasapi2", UMC_ID, "UMC", ""))).getFirst();
        assertEquals(UMC_ID, audioDevice.getKey());
        assertEquals(AudioDevice.getIdOfKey(UMC_ID), audioDevice.getId());
    }

    @Test
    void namesTheDevicesForGstreamer() {
        AudioDevice audioDevice = new AudioDevice();
        audioDevice.setId(42);

        assertEquals("device42", new DefaultAudioService().getAudioDeviceElementName(audioDevice));
    }

    @Test
    void readsTheChannelsOfTheCaps() {
        assertEquals(2, DefaultAudioService.getMaxChannels("audio/x-raw, format=(string)S16LE, layout=(string)interleaved, rate=(int)[ 44100, 48000 ], channels=(int)2"));
        assertEquals(8, DefaultAudioService.getMaxChannels("audio/x-raw, format=(string)S32LE, rate=(int)48000, channels=(int)[ 1, 8 ]"));
        assertEquals(6, DefaultAudioService.getMaxChannels("audio/x-raw, channels=(int){ 2, 6 }; audio/x-raw, channels=(int)4, channel-mask=(bitmask)0x0000000000000033"));
        assertEquals(0, DefaultAudioService.getMaxChannels("EMPTY"));
    }

}
