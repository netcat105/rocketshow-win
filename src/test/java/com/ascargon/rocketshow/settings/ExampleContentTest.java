package com.ascargon.rocketshow.settings;

import com.ascargon.rocketshow.lighting.DmxProtocol;
import com.ascargon.rocketshow.lighting.LightingUniverse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The examples a new Rocket Show starts with, copied into the folders of its settings.
 */
class ExampleContentTest {

    @TempDir
    Path basePath;

    private Settings getSettings() {
        Settings settings = new Settings();
        settings.setBasePath(basePath + File.separator);
        settings.setMediaPath("media");
        settings.setAudioPath("audio");
        settings.setMidiPath("midi");
        settings.setVideoPath("video");
        settings.setDesignerPath("designer");
        return settings;
    }

    @Test
    void installsTheExamplesIntoTheFoldersOfTheSettings() throws Exception {
        assertEquals(10, ExampleContent.install(getSettings()));

        assertTrue(Files.isRegularFile(basePath.resolve("compositions").resolve("Twelve Lights.xml")));
        assertTrue(Files.isRegularFile(basePath.resolve("compositions").resolve("Neon Drive.xml")));
        assertTrue(Files.isRegularFile(basePath.resolve("compositions").resolve("Grand Finale.xml")));
        assertTrue(Files.isRegularFile(basePath.resolve("designer").resolve("Grand Finale.json")));
        assertTrue(Files.size(basePath.resolve("media").resolve("audio").resolve("grand_finale.mp3")) > 100_000);
        assertTrue(Files.isRegularFile(basePath.resolve("sets").resolve("Examples.xml")));
        assertTrue(Files.isRegularFile(basePath.resolve("designer").resolve("Twelve Lights.json")));
        assertTrue(Files.isRegularFile(basePath.resolve("designer").resolve("Neon Drive.json")));
        assertTrue(Files.size(basePath.resolve("media").resolve("audio").resolve("twelve_lights.mp3")) > 100_000);
        assertTrue(Files.size(basePath.resolve("media").resolve("audio").resolve("neon_drive.mp3")) > 100_000);
    }

    @Test
    void keepsTheFilesAlreadyThere() throws Exception {
        Path composition = basePath.resolve("compositions").resolve("Neon Drive.xml");
        Files.createDirectories(composition.getParent());
        Files.writeString(composition, "mine");

        assertEquals(9, ExampleContent.install(getSettings()));
        assertEquals("mine", Files.readString(composition));

        assertEquals(0, ExampleContent.install(getSettings()));
    }

    @Test
    void usesTheFoldersOfTheSettings() {
        Settings settings = getSettings();
        settings.setMediaPath("Media");
        settings.setAudioPath("Music");
        settings.setDesignerPath("Lights");

        assertEquals(basePath.resolve("Media").resolve("Music").resolve("a.mp3"), ExampleContent.getTarget(settings, "media/audio/a.mp3"));
        assertEquals(basePath.resolve("Lights").resolve("a.json"), ExampleContent.getTarget(settings, "designer/a.json"));
        assertEquals(basePath.resolve("sets").resolve("a.xml"), ExampleContent.getTarget(settings, "sets/a.xml"));
        assertEquals(null, ExampleContent.getTarget(settings, "unknown/a.xml"));
    }

    @Test
    void newUnitSendsToArtNetUniverse0() {
        LightingUniverse lightingUniverse = ExampleContent.createUniverse();

        assertEquals(ExampleContent.UNIVERSE_UUID, lightingUniverse.getUuid());
        assertEquals(DmxProtocol.ARTNET, lightingUniverse.getProtocol());
        assertEquals(0, lightingUniverse.getUniverseId());
    }

}
