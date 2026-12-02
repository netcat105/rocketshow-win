package com.ascargon.rocketshow.online;

import com.ascargon.rocketshow.composition.CompositionService;
import com.ascargon.rocketshow.lighting.designer.DesignerService;
import com.ascargon.rocketshow.lighting.designer.Fixture;
import com.ascargon.rocketshow.lighting.designer.Project;
import com.ascargon.rocketshow.settings.Settings;
import com.ascargon.rocketshow.settings.SettingsService;
import com.ascargon.rocketshow.update.VersionInfo;
import com.ascargon.rocketshow.update.VersionService;
import com.ascargon.rocketshow.util.BuildInfoService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.databind.ObjectMapper;
import tools.jackson.databind.node.ArrayNode;
import tools.jackson.databind.node.ObjectNode;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/**
 * The registration of the device, sent with each sync of the fixture library (see the plan of the fixture library in
 * the designer, section 7). The privacy policy of rocketshow.net says what is sent and why.
 */
@Service
public class DefaultDeviceRegistrationService implements DeviceRegistrationService {

    private final static Logger logger = LoggerFactory.getLogger(DefaultDeviceRegistrationService.class);

    private final SettingsService settingsService;
    private final DeviceIdentifierService deviceIdentifierService;
    private final AccountService accountService;
    private final VersionService versionService;
    private final BuildInfoService buildInfoService;
    private final CompositionService compositionService;
    private final DesignerService designerService;

    private final ObjectMapper mapper = new ObjectMapper();

    public DefaultDeviceRegistrationService(
            SettingsService settingsService,
            DeviceIdentifierService deviceIdentifierService,
            AccountService accountService,
            VersionService versionService,
            BuildInfoService buildInfoService,
            CompositionService compositionService,
            DesignerService designerService
    ) {
        this.settingsService = settingsService;
        this.deviceIdentifierService = deviceIdentifierService;
        this.accountService = accountService;
        this.versionService = versionService;
        this.buildInfoService = buildInfoService;
        this.compositionService = compositionService;
        this.designerService = designerService;
    }

    private static void putIfKnown(ObjectNode node, String name, String value) {
        if (value != null && !value.isBlank()) {
            node.put(name, value.trim());
        }
    }

    // E.g. "Windows 11 10.0"
    private String readOperatingSystem() {
        return System.getProperty("os.name") + " " + System.getProperty("os.version");
    }

    private String getVersion() {
        try {
            VersionInfo versionInfo = versionService.getCurrentVersionInfo();
            return versionInfo == null ? null : versionInfo.getVersion();
        } catch (Exception e) {
            logger.debug("Could not read the version", e);
            return null;
        }
    }

    @Override
    public ObjectNode getRegistration() throws IOException {
        Settings settings = settingsService.getSettings();
        ObjectNode device = mapper.createObjectNode();

        device.put("kind", "rocketshow");
        device.put("identifier", deviceIdentifierService.getIdentifier());

        device.put("edition", "community");

        putIfKnown(device, "architecture", System.getProperty("os.arch"));
        putIfKnown(device, "os", readOperatingSystem());
        putIfKnown(device, "version", getVersion());
        putIfKnown(device, "build", buildInfoService.getBuildInfo().getBuildNumber());
        putIfKnown(device, "language", settings.getLanguage());

        device.put("compositions", compositionService.getAllCompositions().size());
        device.put("sets", compositionService.getAllSets().size());

        // A copy: a project may be saved meanwhile
        List<Project> projects = new ArrayList<>(designerService.getAllProjects());
        int fixtureCount = 0;
        TreeSet<String> profileUuids = new TreeSet<>();

        for (Project project : projects) {
            if (project.getFixtures() == null) {
                continue;
            }

            for (Fixture fixture : project.getFixtures()) {
                fixtureCount++;

                if (fixture.getProfileUuid() != null && !fixture.getProfileUuid().isBlank()) {
                    profileUuids.add(fixture.getProfileUuid());
                }
            }
        }

        device.put("projects", projects.size());
        device.put("fixtures", fixtureCount);

        // The versions of the profiles in use, for their usage (a plain uuid counts for its fixture)
        ArrayNode profiles = device.putArray("profiles");
        for (String profileUuid : profileUuids) {
            profiles.add(profileUuid);
        }

        // Only for "My devices" of the account
        if (accountService.getStatus().linked()) {
            putIfKnown(device, "name", settings.getDeviceName());
        }

        return device;
    }

}
