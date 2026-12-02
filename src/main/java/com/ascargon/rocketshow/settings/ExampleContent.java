package com.ascargon.rocketshow.settings;

import com.ascargon.rocketshow.lighting.DmxProtocol;
import com.ascargon.rocketshow.lighting.LightingUniverse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * What a new Rocket Show starts with: the example compositions with their music, their designer projects and a set
 * with both (src/main/resources/examples, made by testing/examples/), and the universe their fixtures send to.
 * Installed on the first start only, so examples someone deleted stay deleted.
 */
public final class ExampleContent {

    private final static Logger logger = LoggerFactory.getLogger(ExampleContent.class);

    // The universe the fixtures of the examples (and of the designer template) send to
    public static final String UNIVERSE_UUID = "f869189e-4068-4800-a61f-66a1499946fd";

    // -Drocketshow.examples=false starts a new installation without them (e.g. the unit tests)
    public static final String ENABLED_PROPERTY = "rocketshow.examples";

    private static final String LOCATION = "examples/";

    private ExampleContent() {
    }

    public static boolean isEnabled() {
        return !"false".equalsIgnoreCase(System.getProperty(ENABLED_PROPERTY, "").trim());
    }

    // Art-Net universe 0 to the broadcast of the network, which most Art-Net nodes listen to out of the box
    public static LightingUniverse createUniverse() {
        LightingUniverse lightingUniverse = new LightingUniverse();
        lightingUniverse.setUuid(UNIVERSE_UUID);
        lightingUniverse.setName("Stage");
        lightingUniverse.setProtocol(DmxProtocol.ARTNET);
        lightingUniverse.setUniverseId(0);
        return lightingUniverse;
    }

    // Copies the examples into the data directory, keeping files already there. Returns how many were copied.
    public static int install(Settings settings) {
        int count = 0;

        try {
            Resource[] resources = new PathMatchingResourcePatternResolver(ExampleContent.class.getClassLoader())
                    .getResources("classpath*:" + LOCATION + "**/*");

            for (Resource resource : resources) {
                String relativePath = getRelativePath(resource);
                if (relativePath == null || relativePath.isEmpty() || relativePath.endsWith("/")) {
                    continue;
                }

                Path target = getTarget(settings, relativePath);
                if (target == null || Files.exists(target)) {
                    continue;
                }

                Files.createDirectories(target.getParent());
                try (InputStream inputStream = resource.getInputStream()) {
                    Files.copy(inputStream, target);
                }
                count++;
            }
        } catch (IOException e) {
            logger.error("Could not install the examples", e);
        }

        if (count > 0) {
            logger.info("Installed {} files of the examples", count);
        }

        return count;
    }

    // The path below examples/, e.g. "media/audio/neon_drive.mp3" (null for a folder)
    private static String getRelativePath(Resource resource) throws IOException {
        if (!resource.isReadable()) {
            return null;
        }

        String url = resource.getURL().toString();
        int index = url.lastIndexOf("/" + LOCATION);
        if (index < 0) {
            return null;
        }

        return java.net.URLDecoder.decode(url.substring(index + LOCATION.length() + 1), java.nio.charset.StandardCharsets.UTF_8);
    }

    // Where a file of the examples goes, by the folders of the settings
    static Path getTarget(Settings settings, String relativePath) {
        Path basePath = Path.of(settings.getBasePath());
        String[] parts = relativePath.split("/");

        if (parts.length == 2 && (parts[0].equals("compositions") || parts[0].equals("sets"))) {
            return basePath.resolve(parts[0]).resolve(parts[1]);
        }

        if (parts.length == 2 && parts[0].equals("designer")) {
            return basePath.resolve(settings.getDesignerPath()).resolve(parts[1]);
        }

        if (parts.length == 3 && parts[0].equals("media")) {
            String folder = switch (parts[1]) {
                case "audio" -> settings.getAudioPath();
                case "midi" -> settings.getMidiPath();
                case "video" -> settings.getVideoPath();
                default -> null;
            };

            if (folder != null) {
                return basePath.resolve(settings.getMediaPath()).resolve(folder).resolve(parts[2]);
            }
        }

        logger.warn("Unknown file of the examples: {}", relativePath);
        return null;
    }

}
