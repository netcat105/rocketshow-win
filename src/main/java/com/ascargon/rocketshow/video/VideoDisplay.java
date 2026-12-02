package com.ascargon.rocketshow.video;

// A monitor of Windows to show the videos on: its device (e.g. \\.\DISPLAY2), a name to show and where it is on the
// desktop
public record VideoDisplay(String id, String name, int x, int y, int width, int height, boolean primary) {
}
