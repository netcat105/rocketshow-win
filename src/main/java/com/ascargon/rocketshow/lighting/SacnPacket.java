package com.ascargon.rocketshow.lighting;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

// A data packet of sACN (ANSI E1.31-2018)
final class SacnPacket {

    static final int PORT = 5568;

    static final int LENGTH = 638;

    private static final byte[] ACN_PACKET_IDENTIFIER = {
            0x41, 0x53, 0x43, 0x2d, 0x45, 0x31, 0x2e, 0x31, 0x37, 0x00, 0x00, 0x00
    };

    private static final int VECTOR_ROOT_E131_DATA = 0x00000004;
    private static final int VECTOR_E131_DATA_PACKET = 0x00000002;
    private static final byte VECTOR_DMP_SET_PROPERTY = 0x02;

    static final int DEFAULT_PRIORITY = 100;

    private SacnPacket() {
    }

    static byte[] data(UUID cid, String sourceName, int universe, int sequence, short[] values) {
        if (universe < 1 || universe > 63999) {
            throw new IllegalArgumentException("sACN universe must be 1-63999: " + universe);
        }

        ByteBuffer buffer = ByteBuffer.allocate(LENGTH);

        // Root layer
        buffer.putShort((short) 0x0010);                         // Preamble size
        buffer.putShort((short) 0x0000);                         // Post-amble size
        buffer.put(ACN_PACKET_IDENTIFIER);
        buffer.putShort(flagsAndLength(LENGTH - 16));
        buffer.putInt(VECTOR_ROOT_E131_DATA);
        buffer.putLong(cid.getMostSignificantBits());
        buffer.putLong(cid.getLeastSignificantBits());

        // Framing layer
        buffer.putShort(flagsAndLength(LENGTH - 38));
        buffer.putInt(VECTOR_E131_DATA_PACKET);
        byte[] name = new byte[64];
        byte[] nameBytes = sourceName.getBytes(StandardCharsets.UTF_8);
        System.arraycopy(nameBytes, 0, name, 0, Math.min(nameBytes.length, 63));
        buffer.put(name);
        buffer.put((byte) DEFAULT_PRIORITY);
        buffer.putShort((short) 0);                              // Synchronization address
        buffer.put((byte) sequence);
        buffer.put((byte) 0);                                    // Options
        buffer.putShort((short) universe);

        // DMP layer
        buffer.putShort(flagsAndLength(LENGTH - 115));
        buffer.put(VECTOR_DMP_SET_PROPERTY);
        buffer.put((byte) 0xa1);                                 // Address type and data type
        buffer.putShort((short) 0x0000);                         // First property address
        buffer.putShort((short) 0x0001);                         // Address increment
        buffer.putShort((short) 513);                            // Property value count: start code and 512 slots
        buffer.put((byte) 0);                                    // DMX start code

        byte[] packet = buffer.array();
        DmxValues.copy(values, packet, 126);
        return packet;
    }

    // The multicast address of a universe: 239.255.<high byte>.<low byte>
    static InetAddress multicastAddress(int universe) throws UnknownHostException {
        return InetAddress.getByAddress(new byte[]{(byte) 239, (byte) 255, (byte) (universe >> 8), (byte) (universe & 0xFF)});
    }

    private static short flagsAndLength(int length) {
        return (short) (0x7000 | length);
    }

}
