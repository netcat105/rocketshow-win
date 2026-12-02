package com.ascargon.rocketshow.lighting;

import com.ascargon.rocketshow.settings.SettingsService;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.CopyOnWriteArrayList;

@Service
public class DefaultLightingService implements LightingService {

    private final static Logger logger = LoggerFactory.getLogger(DefaultLightingService.class);

    private final ActivityNotificationLightingService activityNotificationLightingService;
    private final SettingsService settingsService;
    private final DmxOutputService dmxOutputService;

    // Cache the channel values and send them each time
    private final List<LightingUniverseState> lightingUniverseList = new CopyOnWriteArrayList<>();

    // Delay sending of the universe because of 2 reasons:
    // - Performance: Sending the whole universe each midi event is not fast
    // enough
    // - Glitches: If we send each event separately, you can see the transitions
    // even if they're not meant to be (e.g. activate two channels at the same
    // time, but sent separately)
    private Timer sendUniverseTimer;

    private boolean externalSync = false;

    public DefaultLightingService(ActivityNotificationLightingService activityNotificationLightingService, SettingsService settingsService, DmxOutputService dmxOutputService) {
        this.activityNotificationLightingService = activityNotificationLightingService;
        this.settingsService = settingsService;
        this.dmxOutputService = dmxOutputService;
    }

    public void reset() {
        // Initialize the universes
        for (LightingUniverseState lightingUniverse : lightingUniverseList) {
            HashMap<Integer, Integer> universe = lightingUniverse.getUniverse();

            for (int i = 0; i < 512; i++) {
                universe.put(i, 0);
            }
        }

        sendUniverse(false);
    }

    private synchronized void sendUniverse(boolean enableMonitor) {
        logger.trace("Send the lighting universe");

        // Copy the list to protect against changes while mixing
        List<LightingUniverseState> lightingUniverseListCopy = new CopyOnWriteArrayList<>(lightingUniverseList);
        List<LightingUniverse> lightingUniverses = getLightingUniverses();

        for (LightingUniverse lightingUniverse : lightingUniverses) {
            if (lightingUniverse.getUniverseId() == null) {
                continue;
            }

            short[] mixedUniverse = mixLightingUniverses(lightingUniverseListCopy, lightingUniverse, lightingUniverses.size() == 1);
            dmxOutputService.send(lightingUniverse, mixedUniverse);
        }

        if (enableMonitor) {
            notifyMonitor(mixLightingUniverses(lightingUniverseListCopy));
        }
    }

    private List<LightingUniverse> getLightingUniverses() {
        return settingsService.getSettings().getLightingUniverseList();
    }

    private LightingUniverse getDefaultLightingUniverse() {
        List<LightingUniverse> lightingUniverses = getLightingUniverses();
        if (lightingUniverses.isEmpty()) {
            return null;
        }

        return lightingUniverses.getFirst();
    }

    private boolean isDefaultLightingUniverse(LightingUniverse lightingUniverse) {
        LightingUniverse defaultLightingUniverse = getDefaultLightingUniverse();
        return defaultLightingUniverse != null
                && (lightingUniverse == defaultLightingUniverse
                || Objects.equals(lightingUniverse.getUuid(), defaultLightingUniverse.getUuid()));
    }

    private boolean isConfiguredLightingUniverse(String uuid) {
        return getLightingUniverses().stream().anyMatch(lightingUniverse -> Objects.equals(lightingUniverse.getUuid(), uuid));
    }

    private boolean lightingUniverseMatchesMapping(LightingUniverseState lightingUniverseState, LightingUniverse lightingUniverse, boolean onlyOneMapping) {
        // A mapping to a universe which was removed from the settings (e.g. still used by the fixtures of a designer
        // project) counts as no mapping, instead of sending to no universe at all
        if (lightingUniverseState.getMappingUuid() != null && !lightingUniverseState.getMappingUuid().isBlank()
                && isConfiguredLightingUniverse(lightingUniverseState.getMappingUuid())) {
            return Objects.equals(lightingUniverseState.getMappingUuid(), lightingUniverse.getUuid());
        }

        if (onlyOneMapping) {
            return true;
        }

        if (lightingUniverseState.getName() == null || lightingUniverseState.getName().isBlank()) {
            return isDefaultLightingUniverse(lightingUniverse);
        }

        return lightingUniverseState.getName().equals(lightingUniverse.getName());
    }

    // Package visible for the tests
    short[] mixLightingUniverses(List<LightingUniverseState> sourceLightingUniverses, LightingUniverse lightingUniverse, boolean onlyOneMapping) {
        List<LightingUniverseState> matchingLightingUniverses = new ArrayList<>();

        for (LightingUniverseState lightingUniverseState : sourceLightingUniverses) {
            if (lightingUniverseMatchesMapping(lightingUniverseState, lightingUniverse, onlyOneMapping)) {
                matchingLightingUniverses.add(lightingUniverseState);
            }
        }

        return mixLightingUniverses(matchingLightingUniverses);
    }

    private short[] mixLightingUniverses(List<LightingUniverseState> sourceLightingUniverses) {
        short[] mixedUniverse = new short[512];

        for (int i = 0; i < 512; i++) {
            int highestValue = 0;

            for (LightingUniverseState lightingUniverse : sourceLightingUniverses) {
                HashMap<Integer, Integer> universe = lightingUniverse.getUniverse();

                if (universe != null && universe.get(i) != null && universe.get(i) > highestValue) {
                    highestValue = universe.get(i);
                }
            }

            mixedUniverse[i] = (short) highestValue;
        }

        return mixedUniverse;
    }

    private void notifyMonitor(short[] mixedUniverse) {
        HashMap<Integer, Integer> mixedActivityUniverse = new HashMap<>();
        for (int i = 0; i < 512; i++) {
            mixedActivityUniverse.put(i, (int) mixedUniverse[i]);
        }
        LightingUniverseState activityUniverse = new LightingUniverseState();
        activityUniverse.setUniverse(mixedActivityUniverse);
        activityNotificationLightingService.notifyClients(activityUniverse);
    }

    // Make sure, this method is synchronized. Otherwise it may happen, that
    // some timers are started in parallel, because different threads send at
    // the same time.
    public synchronized void send() {
        logger.trace("Sending a lighting value");

        if (externalSync) {
            // Don't manage the send frequency internally, but rely on an external handler
            return;
        }

        // Schedule the specified count of executions in the specified delay
        if (sendUniverseTimer != null) {
            // There is already a timer running -> let it finish
            return;
        }

        Timer timer = new Timer();

        TimerTask timerTask = new TimerTask() {
            @Override
            public void run() {
                // Let the next value schedule a new send before sending this one. Otherwise, a value set while
                // sending would not be sent at all.
                synchronized (DefaultLightingService.this) {
                    if (sendUniverseTimer == timer) {
                        sendUniverseTimer = null;
                    }
                }

                // End the thread of the timer after this task
                timer.cancel();

                try {
                    // Send the universe
                    sendUniverse(settingsService.getSettings().getEnableMonitor());
                } catch (Exception e) {
                    logger.error("Could not send the lighting universe", e);
                }
            }
        };

        sendUniverseTimer = timer;
        timer.schedule(timerTask, settingsService.getSettings().getLightingSendDelayMillis());
    }

    @Override
    public void sendExternalSync(boolean enableMonitor) {
        if (!externalSync) {
            logger.debug("Cannot send external sync, because it is not enabled");
            return;
        }

        try {
            // Send the universe immediately
            sendUniverse(enableMonitor);
        } catch (Exception e) {
            logger.error("Could not send the lighting universe", e);
        }
    }

    @Override
    public synchronized void initializeUniverses() {
        // E.g. another network adapter
        dmxOutputService.reconfigure();
        send();
    }

    @Override
    public synchronized void updateUniverses(List<LightingUniverse> lightingUniverses) {
        // Nothing more to the universes which were removed or changed, the current values to the new ones
        dmxOutputService.reconfigure();
        send();
    }

    @Override
    public void addLightingUniverse(LightingUniverseState lightingUniverse) {
        lightingUniverseList.add(lightingUniverse);
    }

    @Override
    public void removeLightingUniverse(LightingUniverseState lightingUniverse) {
        lightingUniverseList.remove(lightingUniverse);
    }

    @Override
    public void setExternalSync(boolean externalSync) {
        this.externalSync = externalSync;
    }

    @Override
    @PreDestroy
    public void close() {
        if (sendUniverseTimer != null) {
            sendUniverseTimer.cancel();
            sendUniverseTimer = null;
        }

        reset();
    }

    @Override
    public List<DmxNetworkInterface> getNetworkInterfaces() {
        return dmxOutputService.getNetworkInterfaces();
    }

    private LightingUniverseState getLightingUniverseForAction(String universeUuid) {
        if (!hasLightingUniverse(universeUuid)) {
            logger.warn("Skipping lighting action for unknown universe '{}'", universeUuid);
            return null;
        }

        for (LightingUniverseState lightingUniverse : lightingUniverseList) {
            if (Objects.equals(lightingUniverse.getMappingUuid(), universeUuid)) {
                return lightingUniverse;
            }
        }

        LightingUniverseState lightingUniverse = new LightingUniverseState();
        lightingUniverse.setMappingUuid(universeUuid);
        lightingUniverseList.add(lightingUniverse);
        return lightingUniverse;
    }

    private boolean hasLightingUniverse(String universeUuid) {
        if (universeUuid == null || universeUuid.isBlank()) {
            return false;
        }

        for (LightingUniverse lightingUniverse : getLightingUniverses()) {
            if (Objects.equals(lightingUniverse.getUuid(), universeUuid)) {
                return true;
            }
        }

        return false;
    }

    @Override
    public void executeAction(ActionLighting actionLighting) {
        for (LightingActionUniverse lightingActionUniverse : actionLighting.getLightingActionUniverseList()) {
            LightingUniverseState lightingUniverse = getLightingUniverseForAction(lightingActionUniverse.getUniverseUuid());
            if (lightingUniverse == null) {
                continue;
            }

            for (LightingActionChannelValue channelValue : lightingActionUniverse.getChannelValueList()) {
                lightingUniverse.getUniverse().put(channelValue.getChannel(), channelValue.getValue());
            }
        }

        send();
    }

}
