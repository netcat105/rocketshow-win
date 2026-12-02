package com.ascargon.rocketshow.settings;

import com.ascargon.rocketshow.audio.AudioDevice;
import com.ascargon.rocketshow.audio.AudioService;
import com.ascargon.rocketshow.lighting.LightingService;
import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.core.config.Configurator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;

/**
 * Update the system according to the specified settings.
 */
@Service
public class DefaultSettingsUpdateSystemService implements SettingsUpdateSystemService {

    private final static Logger logger = LoggerFactory.getLogger(DefaultSettingsUpdateSystemService.class);

    private final SettingsService settingsService;
    private final AudioService audioService;
    private final LightingService lightingService;
    private final ApplicationEventPublisher applicationEventPublisher;

    // The audio devices with their channels and the rate applied last: the devices are opened again, when they change
    private String appliedAudioSettings;

    public DefaultSettingsUpdateSystemService(
            SettingsService settingsService,
            AudioService audioService,
            LightingService lightingService,
            ApplicationEventPublisher applicationEventPublisher
    ) {
        this.settingsService = settingsService;
        this.audioService = audioService;
        this.lightingService = lightingService;
        this.applicationEventPublisher = applicationEventPublisher;
    }

    // The audio devices in use, how many channels each plays and the rate. Package visible for the tests.
    String getAudioSettings(Settings settings) {
        StringBuilder audioSettings = new StringBuilder("rate=").append(settings.getAudioRate());

        for (AudioDevice audioDevice : audioService.getAudioDeviceInUseList(settings)) {
            audioSettings.append(";").append(audioDevice.getKey()).append("=")
                    .append(audioService.getChannelCountByAudioDevice(settings, audioDevice));
        }

        return audioSettings.toString();
    }

    private void updateAudioSystem(Settings settings) {
        String audioSettings = getAudioSettings(settings);

        if (audioSettings.equals(appliedAudioSettings)) {
            return;
        }

        // Changed after the start: the devices kept open and the default composition open again with them, without a
        // restart
        if (appliedAudioSettings != null) {
            applicationEventPublisher.publishEvent(new AudioSettingsChangedEvent());
        }

        appliedAudioSettings = audioSettings;
    }

    private void updateLoggingLevel(Settings settings) {
        // Set the proper logging level (map from the log4j enum to our own
        // enum)

        String loggerName = "com.ascargon.rocketshow";

        switch (settings.getLoggingLevel()) {
            case INFO:
                Configurator.setLevel(loggerName, Level.INFO);
                break;
            case WARN:
                Configurator.setLevel(loggerName, Level.WARN);
                break;
            case ERROR:
                Configurator.setLevel(loggerName, Level.ERROR);
                break;
            case DEBUG:
                Configurator.setLevel(loggerName, Level.DEBUG);
                break;
            case TRACE:
                Configurator.setLevel(loggerName, Level.TRACE);
                break;
        }
    }

    @Override
    public void update() {
        // Update all system settings

        Settings settings = settingsService.getSettings();

        try {
            updateAudioSystem(settings);
        } catch (Exception e) {
            logger.error("Could not update the audio system settings", e);
        }

        try {
            updateLoggingLevel(settings);
        } catch (Exception e) {
            logger.error("Could not update the logging level system settings", e);
        }

        try {
            lightingService.initializeUniverses();
        } catch (Exception e) {
            logger.error("Could not update the lighting system settings", e);
        }
    }

}
