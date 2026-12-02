package com.ascargon.rocketshow.lighting;

import java.nio.charset.StandardCharsets;

// An ArtDmx packet of Art-Net 4
final class ArtNetPacket {

    static final int PORT = 6454;

    private static final byte[] ID = "Art-Net\0".getBytes(StandardCharsets.US_ASCII);
    private static final int OP_DMX = 0x5000;
    private static final int PROTOCOL_VERSION = 14;

    private ArtNetPacket() {
    }

    // The universe is the 15 bit port-address (net, sub-net and universe). The sequence is 1-255 (0 turns the
    // reordering of the receivers off).
    static byte[] dmx(int universe, int sequence, short[] values) {
        if (universe < 0 || universe > 0x7FFF) {
            throw new IllegalArgumentException("Art-Net universe must be 0-32767: " + universe);
        }

        byte[] packet = new byte[18 + 512];
        System.arraycopy(ID, 0, packet, 0, ID.length);
        packet[8] = (byte) (OP_DMX & 0xFF);         // OpCode, little endian
        packet[9] = (byte) (OP_DMX >> 8);
        packet[10] = 0;                             // ProtVer, big endian
        packet[11] = PROTOCOL_VERSION;
        packet[12] = (byte) sequence;
        packet[13] = 0;                             // Physical
        packet[14] = (byte) (universe & 0xFF);      // SubUni
        packet[15] = (byte) (universe >> 8);        // Net
        packet[16] = (byte) (512 >> 8);             // Length, big endian
        packet[17] = (byte) (512 & 0xFF);
        DmxValues.copy(values, packet, 18);
        return packet;
    }

}
