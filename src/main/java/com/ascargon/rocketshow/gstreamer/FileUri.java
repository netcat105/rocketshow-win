package com.ascargon.rocketshow.gstreamer;

import java.nio.file.Path;

// The URI of a file for GStreamer, e.g. file:///C:/Users/Me/Documents/RocketShow/media/audio/Song%20%231.wav
public final class FileUri {

    private FileUri() {
    }

    public static String of(String path) {
        return Path.of(path).toAbsolutePath().normalize().toUri().toString();
    }

}
