package com.ascargon.rocketshow.health;

import com.ascargon.rocketshow.lighting.OlaService;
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
    private final OlaService olaService;
    private final ErrorLogService errorLogService;
    private final VersionService versionService;

    public DefaultHealthService(
            DiskSpaceService diskSpaceService,
            OlaService olaService,
            ErrorLogService errorLogService,
            VersionService versionService
    ) {
        this.diskSpaceService = diskSpaceService;
        this.olaService = olaService;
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

        String olaError = olaService.getHealthyError();
        if (olaError != null) {
            setDegraded(healthStatus);
            addReason(healthStatus, olaError);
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
