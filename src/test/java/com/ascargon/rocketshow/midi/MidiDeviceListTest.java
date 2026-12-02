package com.ascargon.rocketshow.midi;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

// The MIDI devices offered in the settings
class MidiDeviceListTest {

    @Test
    void offersTheMidiInterfaces() {
        assertTrue(DefaultMidiService.isDeviceAllowed("UMC1820"));
        assertTrue(DefaultMidiService.isDeviceAllowed("loopMIDI Port"));
        // The synthesizer of Windows, e.g. to listen to the MIDI of a composition
        assertTrue(DefaultMidiService.isDeviceAllowed("Microsoft GS Wavetable Synth"));
    }

    @Test
    void hidesTheDevicesOfJavaAndWindows() {
        assertFalse(DefaultMidiService.isDeviceAllowed("Real Time Sequencer"));
        assertFalse(DefaultMidiService.isDeviceAllowed("Gervill"));
        assertFalse(DefaultMidiService.isDeviceAllowed("Microsoft MIDI Mapper"));
    }

}
