package com.ascargon.rocketshow.lighting;

import org.junit.jupiter.api.Test;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ArtNetPacketTest {

    @Test
    void isAnArtDmxPacket() {
        short[] values = new short[512];
        values[0] = 255;
        values[1] = 128;
        values[511] = 7;

        byte[] packet = ArtNetPacket.dmx(0x1234, 42, values);

        assertEquals(530, packet.length);
        assertEquals("Art-Net\0", new String(packet, 0, 8, StandardCharsets.US_ASCII));
        assertArrayEquals(new byte[]{0x00, 0x50}, Arrays.copyOfRange(packet, 8, 10));  // OpDmx, little endian
        assertArrayEquals(new byte[]{0x00, 14}, Arrays.copyOfRange(packet, 10, 12));   // protocol version 14
        assertEquals(42, packet[12]);                                                // sequence
        assertEquals(0, packet[13]);                                                 // physical
        assertEquals(0x34, packet[14]);                                              // sub-net and universe
        assertEquals(0x12, packet[15]);                                              // net
        assertArrayEquals(new byte[]{0x02, 0x00}, Arrays.copyOfRange(packet, 16, 18)); // 512 channels, big endian
        assertEquals(255, packet[18] & 0xFF);
        assertEquals(128, packet[19] & 0xFF);
        assertEquals(0, packet[20]);
        assertEquals(7, packet[529]);
    }

    @Test
    void sendsMissingChannelsAsZeroAndKeepsTheValuesInRange() {
        byte[] packet = ArtNetPacket.dmx(1, 1, new short[]{300, -5});

        assertEquals(255, packet[18] & 0xFF);
        assertEquals(0, packet[19]);
        assertEquals(0, packet[20]);
    }

    @Test
    void refusesAUniverseOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> ArtNetPacket.dmx(32768, 1, new short[512]));
        assertThrows(IllegalArgumentException.class, () -> ArtNetPacket.dmx(-1, 1, new short[512]));
    }

}
