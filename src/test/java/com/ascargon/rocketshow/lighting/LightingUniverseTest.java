package com.ascargon.rocketshow.lighting;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

// The universes of earlier releases, which sent through OLA
class LightingUniverseTest {

    private static LightingUniverse olaUniverse(int olaUniverseId, String device) {
        LightingUniverse lightingUniverse = new LightingUniverse();
        lightingUniverse.setProtocol(null);
        lightingUniverse.setOlaUniverseId(olaUniverseId);
        lightingUniverse.setOlaOutputPortDevice(device);
        return lightingUniverse;
    }

    @Test
    void takesOverTheSacnUniverseAndTheNode() {
        LightingUniverse lightingUniverse = olaUniverse(3, "E1.31 (DMX over ACN) [192.168.1.200]");

        assertTrue(lightingUniverse.migrateFromOla());

        assertEquals(3, lightingUniverse.getUniverseId());
        assertEquals(DmxProtocol.SACN, lightingUniverse.getProtocol());
        assertEquals("192.168.1.200", lightingUniverse.getDestination());
        assertNull(lightingUniverse.getOlaUniverseId());
        assertNull(lightingUniverse.getOlaOutputPortDevice());
    }

    @Test
    void takesOverAnArtNetUniverse() {
        LightingUniverse lightingUniverse = olaUniverse(1, "ArtNet [10.0.0.5]");

        lightingUniverse.migrateFromOla();

        assertEquals(1, lightingUniverse.getUniverseId());
        assertEquals(DmxProtocol.ARTNET, lightingUniverse.getProtocol());
        assertEquals("10.0.0.5", lightingUniverse.getDestination());
    }

    @Test
    void sendsOtherOutputsOfOlaWithArtNetToAllNodes() {
        // E.g. a USB interface, which OLA sent to: the universe stays, the user chooses the node
        LightingUniverse lightingUniverse = olaUniverse(2, "Anyma USB Device");

        lightingUniverse.migrateFromOla();

        assertEquals(2, lightingUniverse.getUniverseId());
        assertEquals(DmxProtocol.ARTNET, lightingUniverse.getProtocol());
        assertNull(lightingUniverse.getDestination());
    }

    @Test
    void leavesAUniverseOfThisVersionAlone() {
        LightingUniverse lightingUniverse = new LightingUniverse();
        lightingUniverse.setUniverseId(5);
        lightingUniverse.setProtocol(DmxProtocol.SACN);

        assertFalse(lightingUniverse.migrateFromOla());
        assertEquals(5, lightingUniverse.getUniverseId());
        assertEquals(DmxProtocol.SACN, lightingUniverse.getProtocol());
    }

}
