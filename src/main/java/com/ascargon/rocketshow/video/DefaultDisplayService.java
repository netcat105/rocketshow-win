package com.ascargon.rocketshow.video;

import com.ascargon.rocketshow.settings.SettingsService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DefaultDisplayService implements DisplayService {

    private final static Logger logger = LoggerFactory.getLogger(DefaultDisplayService.class);

    private final SettingsService settingsService;

    private VideoWindow videoWindow;

    // The monitor the window shows on
    private VideoDisplay shownDisplay;

    public DefaultDisplayService(@Lazy SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @Override
    public boolean isConnected() {
        // Without a monitor (e.g. a remote desktop session without one), the videos can't show
        return !VideoWindow.isWindows() || !getDisplays().isEmpty();
    }

    @Override
    public List<VideoDisplay> getDisplays() {
        if (!VideoWindow.isWindows()) {
            return List.of();
        }

        try {
            return VideoWindow.getDisplays();
        } catch (Throwable e) {
            logger.error("Could not list the monitors", e);
            return List.of();
        }
    }

    // The monitor of the settings, else the primary one. Package visible for the tests.
    static VideoDisplay chooseDisplay(List<VideoDisplay> displays, String id) {
        for (VideoDisplay display : displays) {
            if (display.id().equals(id)) {
                return display;
            }
        }

        if (id != null && !id.isBlank()) {
            logger.warn("The monitor {} for the videos is not connected, they show on the primary one", id);
        }

        return displays.stream().filter(VideoDisplay::primary).findFirst().orElse(displays.isEmpty() ? null : displays.getFirst());
    }

    @Override
    public synchronized long showVideoWindow() {
        if (!VideoWindow.isWindows()) {
            return 0;
        }

        try {
            VideoDisplay display = chooseDisplay(getDisplays(), settingsService.getSettings().getVideoDisplay());
            if (display == null) {
                return 0;
            }

            if (videoWindow == null) {
                videoWindow = new VideoWindow();
            }

            long handle = videoWindow.show(display);
            shownDisplay = display;
            return handle;
        } catch (Throwable e) {
            logger.error("Could not show the video window", e);
            return 0;
        }
    }

    @Override
    public synchronized void videoStopped() {
        if (videoWindow != null && shownDisplay != null && shownDisplay.primary()) {
            videoWindow.hide();
        }
    }

}
