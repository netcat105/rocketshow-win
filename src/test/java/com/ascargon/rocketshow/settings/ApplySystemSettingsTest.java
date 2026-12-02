package com.ascargon.rocketshow.settings;

import com.ascargon.rocketshow.audio.AudioBus;
import com.ascargon.rocketshow.audio.AudioDevice;
import com.ascargon.rocketshow.audio.DefaultAudioService;
import com.ascargon.rocketshow.lighting.LightingService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.context.ApplicationEventPublisher;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

/**
 * Applying the audio settings on each save: the audio devices are opened again, only when they changed.
 */
class ApplySystemSettingsTest {

    private final Settings settings = new Settings();
    private final ApplicationEventPublisher applicationEventPublisher = mock(ApplicationEventPublisher.class);
    private final SettingsService settingsService = mock(SettingsService.class);
    private DefaultSettingsUpdateSystemService settingsUpdateSystemService;

    @BeforeEach
    void setUp() {
        settings.setLoggingLevel(Settings.LoggingLevel.INFO);
        settings.setAudioOutput(Settings.AudioOutput.DEVICE);
        settings.setAudioRate(48000);

        when(settingsService.getSettings()).thenReturn(settings);

        settingsUpdateSystemService = new DefaultSettingsUpdateSystemService(settingsService, new DefaultAudioService(),
                mock(LightingService.class), applicationEventPublisher);
    }

    @Test
    void opensTheAudioDevicesAgainWhenTheyChanged() {
        AudioBus audioBus = new AudioBus();
        audioBus.setName("Main");
        audioBus.setChannels(2);
        audioBus.setAudioDevice(audioDevice("{0.0.0.00000000}.{headphones}"));
        settings.getAudioBusList().add(audioBus);

        // At the start, the devices are opened after
        settingsUpdateSystemService.update();
        verify(applicationEventPublisher, never()).publishEvent(any(AudioSettingsChangedEvent.class));

        // Nothing of the audio changed
        settings.setOffsetMillisMidi(10);
        settingsUpdateSystemService.update();
        verify(applicationEventPublisher, never()).publishEvent(any(AudioSettingsChangedEvent.class));

        // Another sound card for the bus
        audioBus.setAudioDevice(audioDevice("{0.0.0.00000000}.{umc1820}"));
        settingsUpdateSystemService.update();
        verify(applicationEventPublisher, times(1)).publishEvent(any(AudioSettingsChangedEvent.class));

        // More channels
        audioBus.setChannels(4);
        settingsUpdateSystemService.update();
        verify(applicationEventPublisher, times(2)).publishEvent(any(AudioSettingsChangedEvent.class));

        // Another rate
        settings.setAudioRate(44100);
        settingsUpdateSystemService.update();
        verify(applicationEventPublisher, times(3)).publishEvent(any(AudioSettingsChangedEvent.class));
    }

    private static AudioDevice audioDevice(String key) {
        AudioDevice audioDevice = new AudioDevice();
        audioDevice.setId(AudioDevice.getIdOfKey(key));
        audioDevice.setKey(key);
        audioDevice.setName(key + " name");
        return audioDevice;
    }

}
