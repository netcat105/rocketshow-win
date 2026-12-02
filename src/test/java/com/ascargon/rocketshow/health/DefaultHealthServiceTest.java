package com.ascargon.rocketshow.health;

import com.ascargon.rocketshow.lighting.DmxOutputService;
import com.ascargon.rocketshow.update.VersionInfo;
import com.ascargon.rocketshow.update.VersionService;
import com.ascargon.rocketshow.util.DiskSpace;
import com.ascargon.rocketshow.util.DiskSpaceService;
import com.ascargon.rocketshow.util.ErrorLogService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class DefaultHealthServiceTest {

    private final DiskSpaceService diskSpaceService = mock(DiskSpaceService.class);
    private DefaultHealthService healthService;

    @BeforeEach
    void setUp() throws Exception {
        DmxOutputService dmxOutputService = mock(DmxOutputService.class);
        ErrorLogService errorLogService = mock(ErrorLogService.class);
        VersionService versionService = mock(VersionService.class);

        DiskSpace diskSpace = new DiskSpace();
        diskSpace.setUsedMB(50);
        diskSpace.setAvailableMB(950);

        when(versionService.getCurrentVersionInfo()).thenReturn(new VersionInfo());
        when(diskSpaceService.get()).thenReturn(diskSpace);
        when(errorLogService.getLastLogs()).thenReturn(List.of());

        healthService = new DefaultHealthService(diskSpaceService, dmxOutputService, errorLogService, versionService);
    }

    @Test
    void isOkWithoutProblems() {
        HealthStatus healthStatus = healthService.getHealthStatus();

        assertEquals(HealthStatusSeverity.OK, healthStatus.getHealthStatusSeverity());
        assertEquals(List.of(), healthStatus.getReasons());
        assertEquals(95, healthStatus.getFreeDiskSpacePercentage());
    }

    @Test
    void degradesWhenTheDiskIsAlmostFull() throws Exception {
        DiskSpace diskSpace = new DiskSpace();
        diskSpace.setUsedMB(980);
        diskSpace.setAvailableMB(20);
        when(diskSpaceService.get()).thenReturn(diskSpace);

        HealthStatus healthStatus = healthService.getHealthStatus();

        assertEquals(HealthStatusSeverity.DEGRADED, healthStatus.getHealthStatusSeverity());
        assertEquals(List.of("Less than 5% free disk space left"), healthStatus.getReasons());
    }

    @Test
    void tellsWhichCheckFailed() throws Exception {
        when(diskSpaceService.get()).thenThrow(new RuntimeException("no drive"));

        assertEquals(List.of("Could not check free disk space"), healthService.getHealthStatus().getReasons());
    }

}
