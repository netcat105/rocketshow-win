package com.ascargon.rocketshow.util;

import java.io.File;

/**
 * Where Rocket Show keeps its data on Windows: the settings, the media, the designer and the logs. By default it's
 * the folder RocketShow in the documents of the user, e.g. C:\Users\name\Documents\RocketShow. Start Rocket Show
 * with -Drocketshow.directory=... to use another folder.
 */
public final class AppDirectories {

    public static final String DIRECTORY_PROPERTY = "rocketshow.directory";

    private AppDirectories() {
    }

    public static File getDataDirectory() {
        String directory = System.getProperty(DIRECTORY_PROPERTY, "").trim();

        if (directory.isEmpty()) {
            return new File(new File(System.getProperty("user.home"), "Documents"), "RocketShow");
        }

        return new File(directory);
    }

    public static File getLogDirectory() {
        return new File(getDataDirectory(), "log");
    }

    /**
     * Creates the data folder and tells the logging where to write, before anything is logged.
     */
    public static void prepare() {
        File dataDirectory = getDataDirectory();

        if (!dataDirectory.isDirectory() && !dataDirectory.mkdirs()) {
            System.err.println("Could not create the data folder " + dataDirectory.getAbsolutePath());
        }

        if (System.getProperty(DIRECTORY_PROPERTY, "").trim().isEmpty()) {
            System.setProperty(DIRECTORY_PROPERTY, dataDirectory.getAbsolutePath());
        }

        if (System.getProperty("log.path") == null) {
            System.setProperty("log.path", getLogDirectory().getAbsolutePath());
        }
    }

}
