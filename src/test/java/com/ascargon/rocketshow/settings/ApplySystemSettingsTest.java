package com.ascargon.rocketshow.settings;

import com.ascargon.rocketshow.audio.AudioBus;
import com.ascargon.rocketshow.audio.AudioDevice;
import com.ascargon.rocketshow.audio.DefaultAudioService;
import com.ascargon.rocketshow.lighting.LightingService;
import com.ascargon.rocketshow.util.OperatingSystemInformation;
import com.ascargon.rocketshow.util.OperatingSystemInformationService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import java.io.File;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Applying the audio settings on each save: the files are recorded, not written.
 */
class ApplySystemSettingsTest {

    private final Settings settings = new Settings();
    private final List<String> files = new CopyOnWriteArrayList<>();
    private final ApplicationEventPublisher applicationEventPublisher = mock(ApplicationEventPublisher.class);
    private final AtomicInteger alsaReloads = new AtomicInteger();
    private final SettingsService settingsService = mock(SettingsService.class);
    private DefaultSettingsUpdateSystemService settingsUpdateSystemService;

    @BeforeEach
    void setUp() {
        settings.setLoggingLevel(Settings.LoggingLevel.INFO);
        settings.setAudioOutput(Settings.AudioOutput.HEADPHONES);

        when(settingsService.getSettings()).thenReturn(settings);
        OperatingSystemInformation operatingSystemInformation = new OperatingSystemInformation();
        operatingSystemInformation.setType(OperatingSystemInformation.Type.LINUX);
        OperatingSystemInformationService operatingSystemInformationService = mock(OperatingSystemInformationService.class);
        when(operatingSystemInformationService.getOperatingSystemInformation()).thenReturn(operatingSystemInformation);

        settingsUpdateSystemService = new DefaultSettingsUpdateSystemService(settingsService, new DefaultAudioService(operatingSystemInformationService),
                operatingSystemInformationService, mock(LightingService.class), applicationEventPublisher) {
            @Override
            void writeFile(String path, String content) {
                files.add(path);
            }

            @Override
            void reloadAlsaConfiguration() {
                alsaReloads.incrementAndGet();
            }
        };
    }

    private void apply() {
        files.clear();
        settingsUpdateSystemService.update();
    }

    @Test
    void opensTheAudioDevicesAgainWhenTheyChanged() throws Exception {
        settings.setAudioOutput(Settings.AudioOutput.DEVICE);
        AudioBus audioBus = new AudioBus();
        audioBus.setName("Main");
        audioBus.setChannels(2);
        audioBus.setAudioDevice(audioDevice(1, "Headphones"));
        settings.getAudioBusList().add(audioBus);

        // At the start, the devices are opened after
        apply();
        assertEquals(List.of(System.getProperty("user.home") + File.separator + ".asoundrc"), files.subList(0, 1));

        settings.setOffsetMillisMidi(10);
        apply();
        assertEquals(List.of(), files);

        // Another sound card for the bus
        audioBus.setAudioDevice(audioDevice(2, "UMC1820"));
        apply();

        assertEquals(List.of(System.getProperty("user.home") + File.separator + ".asoundrc"), files);
        assertEquals(1, alsaReloads.get());
        verify(applicationEventPublisher, times(1)).publishEvent(any(AudioSettingsChangedEvent.class));
    }

    private static AudioDevice audioDevice(int id, String key) {
        AudioDevice audioDevice = new AudioDevice();
        audioDevice.setId(id);
        audioDevice.setKey(key);
        audioDevice.setName(key + " name");
        return audioDevice;
    }

}
