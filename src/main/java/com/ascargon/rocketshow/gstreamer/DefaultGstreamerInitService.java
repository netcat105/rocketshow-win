package com.ascargon.rocketshow.gstreamer;

import com.ascargon.rocketshow.settings.CapabilitiesService;
import org.freedesktop.gstreamer.Gst;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

@Service
public class DefaultGstreamerInitService implements GstreamerInitService {

    private final static Logger logger = LoggerFactory.getLogger(DefaultGstreamerInitService.class);

    // The variable the installer of GStreamer (MSVC 64 bit) sets to its root folder
    private final static String GSTREAMER_ROOT_VARIABLE = "GSTREAMER_1_0_ROOT_MSVC_X86_64";

    public DefaultGstreamerInitService(CapabilitiesService capabilitiesService) {
        try {
            File binDirectory = findGstreamerBinDirectory();

            if (binDirectory == null) {
                logger.warn("Could not find GStreamer. Install the GStreamer runtime (MSVC 64 bit) or start Rocket Show with -Dgstreamer.path=<folder bin of GStreamer>.");
            } else {
                logger.info("Use GStreamer in {}", binDirectory);
                addJnaLibraryPath(binDirectory.getAbsolutePath());
            }

            Gst.init();
        } catch (Exception | UnsatisfiedLinkError e) {
            // Gstreamer might not be installed properly or not be installed at all
            logger.error("Could not initialize Gstreamer", e);
            capabilitiesService.getCapabilities().setGstreamer(false);
        }
    }

    // The folder bin of GStreamer: the one passed, the one of the installer's variable or the default installation
    static File findGstreamerBinDirectory() {
        List<File> candidates = new ArrayList<>();

        String gstreamerPath = System.getProperty("gstreamer.path", "").trim();
        if (!gstreamerPath.isEmpty()) {
            candidates.add(new File(gstreamerPath));
        }

        String root = System.getenv(GSTREAMER_ROOT_VARIABLE);
        if (root != null && !root.isBlank()) {
            candidates.add(new File(root.trim(), "bin"));
        }

        for (String programFiles : new String[]{System.getenv("ProgramFiles"), "C:\\Program Files", "C:\\"}) {
            if (programFiles != null && !programFiles.isBlank()) {
                candidates.add(new File(programFiles, "gstreamer\\1.0\\msvc_x86_64\\bin"));
            }
        }

        for (File candidate : candidates) {
            if (new File(candidate, "gstreamer-1.0-0.dll").isFile()) {
                return candidate;
            }
        }

        return null;
    }

    private static void addJnaLibraryPath(String path) {
        String jnaPath = System.getProperty("jna.library.path", "").trim();

        if (jnaPath.isEmpty()) {
            System.setProperty("jna.library.path", path);
        } else if (!List.of(jnaPath.split(File.pathSeparator)).contains(path)) {
            System.setProperty("jna.library.path", jnaPath + File.pathSeparator + path);
        }
    }

}
