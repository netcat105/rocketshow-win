package com.ascargon.rocketshow.lighting;

import org.springframework.stereotype.Service;

import java.util.List;

@Service
public interface LightingService {

    void reset();

    void send();

    void sendExternalSync(boolean enableMonitor);

    void addLightingUniverse(LightingUniverseState lightingUniverse);

    void removeLightingUniverse(LightingUniverseState lightingUniverse);

    void setExternalSync(boolean externalSync);

    void close();

    // Sends the universes again, e.g. after the network adapter changed
    void initializeUniverses();

    void updateUniverses(List<LightingUniverse> lightingUniverses);

    void executeAction(ActionLighting actionLighting);

    // The network adapters to send the lighting from
    List<DmxNetworkInterface> getNetworkInterfaces();

}
