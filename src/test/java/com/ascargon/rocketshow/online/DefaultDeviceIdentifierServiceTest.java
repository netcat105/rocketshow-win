package com.ascargon.rocketshow.online;

import com.ascargon.rocketshow.settings.Settings;
import com.ascargon.rocketshow.settings.SettingsService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * The identifier a device registers with: a random id kept in the base path, hashed.
 */
class DefaultDeviceIdentifierServiceTest {

    @TempDir
    Path basePath;

    private SettingsService settingsService;

    @BeforeEach
    void setUp() {
        Settings settings = new Settings();
        settings.setBasePath(basePath + File.separator);
        settingsService = mock(SettingsService.class);
        when(settingsService.getSettings()).thenReturn(settings);
    }

    private DefaultDeviceIdentifierService identifierService() {
        return new DefaultDeviceIdentifierService(settingsService);
    }

    @Test
    void keepsARandomIdWithoutASerial() throws Exception {
        String identifier = identifierService().getIdentifier();

        // Made once and kept, also for the next start
        Path file = basePath.resolve(DefaultDeviceIdentifierService.FILE_NAME);
        assertTrue(Files.isRegularFile(file));
        String id = Files.readString(file).trim();
        assertEquals(DefaultDeviceIdentifierService.hash(id), identifier);
        assertEquals(identifier, identifierService().getIdentifier());
        assertEquals(id, Files.readString(file).trim());

        // Hashed, nothing of the id is sent
        assertTrue(identifier.matches("[0-9a-f]{64}"));
        assertFalse(identifier.contains(id));
    }

    @Test
    void makesAnotherIdOnAnotherDevice() throws Exception {
        String identifier = identifierService().getIdentifier();
        Files.delete(basePath.resolve(DefaultDeviceIdentifierService.FILE_NAME));

        // E.g. a community installation set up anew
        assertNotEquals(identifier, identifierService().getIdentifier());
    }

}
