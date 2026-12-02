package com.ascargon.rocketshow.lighting;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SacnPacketTest {

    @Test
    void isAnE131DataPacket() {
        UUID cid = UUID.fromString("01234567-89ab-cdef-0123-456789abcdef");
        short[] values = new short[512];
        values[0] = 255;
        values[511] = 9;

        ByteBuffer packet = ByteBuffer.wrap(SacnPacket.data(cid, "Rocket Show", 7, 200, values));

        assertEquals(638, packet.capacity());

        // Root layer
        assertEquals(0x0010, packet.getShort(0));
        assertEquals(0x0000, packet.getShort(2));
        assertEquals("ASC-E1.17\0\0\0", new String(packet.array(), 4, 12, StandardCharsets.US_ASCII));
        assertEquals(0x7000 | 622, packet.getShort(16) & 0xFFFF);
        assertEquals(0x00000004, packet.getInt(18));
        assertEquals(cid.getMostSignificantBits(), packet.getLong(22));
        assertEquals(cid.getLeastSignificantBits(), packet.getLong(30));

        // Framing layer
        assertEquals(0x7000 | 600, packet.getShort(38) & 0xFFFF);
        assertEquals(0x00000002, packet.getInt(40));
        assertEquals("Rocket Show", new String(packet.array(), 44, 11, StandardCharsets.UTF_8));
        assertEquals(0, packet.get(44 + 11));
        assertEquals(100, packet.get(108));      // priority
        assertEquals(0, packet.getShort(109));   // synchronization address
        assertEquals(200, packet.get(111) & 0xFF);
        assertEquals(0, packet.get(112));        // options
        assertEquals(7, packet.getShort(113));

        // DMP layer
        assertEquals(0x7000 | 523, packet.getShort(115) & 0xFFFF);
        assertEquals(0x02, packet.get(117));
        assertEquals(0xa1, packet.get(118) & 0xFF);
        assertEquals(0x0000, packet.getShort(119));
        assertEquals(0x0001, packet.getShort(121));
        assertEquals(513, packet.getShort(123));
        assertEquals(0, packet.get(125));        // start code
        assertEquals(255, packet.get(126) & 0xFF);
        assertEquals(9, packet.get(637));
    }

    @Test
    void sendsToTheMulticastAddressOfTheUniverse() throws Exception {
        assertEquals("239.255.0.1", SacnPacket.multicastAddress(1).getHostAddress());
        assertEquals("239.255.1.44", SacnPacket.multicastAddress(300).getHostAddress());
    }

    @Test
    void refusesAUniverseOutOfRange() {
        assertThrows(IllegalArgumentException.class, () -> SacnPacket.data(UUID.randomUUID(), "", 0, 1, new short[512]));
        assertThrows(IllegalArgumentException.class, () -> SacnPacket.data(UUID.randomUUID(), "", 64000, 1, new short[512]));
    }

}
