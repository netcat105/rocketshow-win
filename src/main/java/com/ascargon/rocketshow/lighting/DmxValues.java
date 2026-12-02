package com.ascargon.rocketshow.lighting;

final class DmxValues {

    private DmxValues() {
    }

    // Copies the 512 channel values (0-255) into a packet, missing ones as 0
    static void copy(short[] values, byte[] packet, int offset) {
        int count = values == null ? 0 : Math.min(values.length, 512);

        for (int i = 0; i < count; i++) {
            packet[offset + i] = (byte) Math.max(0, Math.min(255, values[i]));
        }
    }

}
