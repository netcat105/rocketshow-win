package com.ascargon.rocketshow.lighting;

import java.util.List;

// Sends the universes over the network with Art-Net or sACN
public interface DmxOutputService {

    // Sends the 512 values of a universe. They're sent again about each second, until other values come: the
    // receivers keep their output only for a few seconds.
    void send(LightingUniverse lightingUniverse, short[] values);

    // Starts over after the universes or the network adapter changed: nothing is sent again to the old ones
    void reconfigure();

    List<DmxNetworkInterface> getNetworkInterfaces();

    // Why the lighting could not be sent lately, or null
    String getHealthyError();

    void close();

}
