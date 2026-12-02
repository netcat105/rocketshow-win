package com.ascargon.rocketshow.health;

import com.ascargon.rocketshow.lighting.DmxOutputService;
import com.ascargon.rocketshow.update.VersionInfo;
import com.ascargon.rocketshow.update.VersionService;
import com.ascargon.rocketshow.util.*;
import org.apache.logging.log4j.core.LogEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DefaultHealthService implements HealthService {

    private final static Logger logger = LoggerFactory.getLogger(DefaultHealthService.class);

    private final DiskSpaceService diskSpaceService;
    private final DmxOutputService dmxOutputService;
    private final ErrorLogService errorLogService;
    private final VersionService versionService;

    public DefaultHealthService(
            DiskSpaceService diskSpaceService,
            DmxOutputService dmxOutputService,
            ErrorLogService errorLogService,
            VersionService versionService
    ) {
        this.diskSpaceService = diskSpaceService;
        this.dmxOutputService = dmxOutputService;
        this.errorLogService = errorLogService;
        this.versionService = versionService;
    }

    private void addReason(HealthStatus healthStatus, String reason) {
        healthStatus.getReasons().add(reason);
    }

    private void setDegraded(HealthStatus healthStatus) {
        if (healthStatus.getHealthStatusSeverity() == HealthStatusSeverity.OK) {
            healthStatus.setHealthStatusSeverity(HealthStatusSeverity.DEGRADED);
        }
    }

    @Override
    public HealthStatus getHealthStatus() {
        HealthStatus healthStatus = new HealthStatus();
        try {
            VersionInfo currentVersionInfo = versionService.getCurrentVersionInfo();
            healthStatus.setSoftwareVersion(currentVersionInfo.getVersion());
            healthStatus.setSoftwareDate(currentVersionInfo.getDate());
        } catch (Exception e) {
            logger.error("Could not read software version", e);
        }

        try {
            double used = diskSpaceService.get().getUsedMB();
            double available = diskSpaceService.get().getAvailableMB();

            double freePercent = (used + available) > 0
                    ? (available / (used + available)) * 100.0
                    : 0.0;

            healthStatus.setFreeDiskSpacePercentage(Math.round(freePercent));

            if (healthStatus.getFreeDiskSpacePercentage() < 5) {
                setDegraded(healthStatus);
                addReason(healthStatus, "Less than 5% free disk space left");
            }
        } catch (Exception e) {
            setDegraded(healthStatus);
            addReason(healthStatus, "Could not check free disk space");
        }

        String dmxError = dmxOutputService.getHealthyError();
        if (dmxError != null) {
            setDegraded(healthStatus);
            addReason(healthStatus, dmxError);
        }

        List<LogEvent> errorList = errorLogService.getLastLogs();
        healthStatus.setRecentErrorRate(errorList.size());
        int start = Math.max(0, errorList.size() - 3);
        for (int i = start; i < errorList.size(); i++) {
            LogEvent event = errorList.get(i);
            addReason(healthStatus, "Error log: " + event.getMessage().getFormattedMessage());
        }

        return healthStatus;
    }

}
