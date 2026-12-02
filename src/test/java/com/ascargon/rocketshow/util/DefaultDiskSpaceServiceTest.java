package com.ascargon.rocketshow.util;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The space on the drive of the data folder.
 */
class DefaultDiskSpaceServiceTest {

    @Test
    void readsTheSpaceOfTheDriveOfAFolder(@TempDir Path folder) {
        DiskSpace diskSpace = DefaultDiskSpaceService.get(folder.toFile());

        assertTrue(diskSpace.getAvailableMB() > 0, "available " + diskSpace.getAvailableMB());
        assertTrue(diskSpace.getUsedMB() >= 0, "used " + diskSpace.getUsedMB());
    }

}
