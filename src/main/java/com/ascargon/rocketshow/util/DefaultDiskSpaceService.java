package com.ascargon.rocketshow.util;

import com.ascargon.rocketshow.settings.SettingsService;
import org.springframework.context.annotation.Lazy;
import org.springframework.stereotype.Service;

import java.io.File;

/**
 * Returns the used and available space on the drive of the data folder.
 *
 * @author Moritz A. Vieli
 */
@Service
public class DefaultDiskSpaceService implements DiskSpaceService {

    private final static double BYTES_PER_MB = 1000 * 1000;

    private final SettingsService settingsService;

    public DefaultDiskSpaceService(@Lazy SettingsService settingsService) {
        this.settingsService = settingsService;
    }

    @Override
    public DiskSpace get() {
        return get(new File(settingsService.getSettings().getBasePath()));
    }

    // Package visible for the tests
    static DiskSpace get(File directory) {
        DiskSpace diskSpace = new DiskSpace();
        long total = directory.getTotalSpace();
        long usable = directory.getUsableSpace();

        diskSpace.setUsedMB(Math.round((total - usable) / BYTES_PER_MB));
        diskSpace.setAvailableMB(Math.round(usable / BYTES_PER_MB));
        return diskSpace;
    }

}
