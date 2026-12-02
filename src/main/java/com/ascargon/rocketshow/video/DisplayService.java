package com.ascargon.rocketshow.video;

import java.util.List;

// The monitor the videos play on: a black window without border over all of it, which the videos are drawn into
public interface DisplayService {

    // Whether videos should play: true, also when it can't be told whether a monitor is connected
    boolean isConnected();

    // The monitors of Windows, the primary one first
    List<VideoDisplay> getDisplays();

    // Shows the video window on the monitor of the settings and returns its handle (HWND), 0 where there is no window
    // (not on Windows): the video sink opens its own one then
    long showVideoWindow();

    // A composition stopped: the window is hidden again on the primary monitor, so it doesn't cover the desktop. On
    // another monitor (e.g. a projector) it stays black.
    void videoStopped();

}
