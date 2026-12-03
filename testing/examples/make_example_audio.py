#!/usr/bin/env python3
"""
Synthesizes the music of the two example compositions (src/main/resources/examples/media/audio), so they come without
anybody else's music. Needs numpy and ffmpeg (MP3 with libmp3lame):

    python3 testing/examples/make_example_audio.py src/main/resources/examples/media/audio

"Twelve Lights" (100 BPM, 32 bars), "Neon Drive" (128 BPM, 48 bars plus the end) and "Grand Finale" (124 BPM, 72 bars
plus the end). The designer projects of the
examples put their scenes on the bars of these songs (see testing/examples/make_example_projects.py).
"""
import os
import subprocess
import sys
import wave

import numpy as np

RATE = 44100
rng = np.random.default_rng(7)

NOTES = {'C': 0, 'C#': 1, 'D': 2, 'D#': 3, 'E': 4, 'F': 5, 'F#': 6, 'G': 7, 'G#': 8, 'A': 9, 'A#': 10, 'B': 11}


def freq(note):
    name, octave = note[:-1], int(note[-1])
    return 440.0 * 2 ** ((NOTES[name] + 12 * (octave + 1) - 69) / 12)


class Song:
    def __init__(self, bpm, seconds):
        self.bpm = bpm
        self.beat = 60.0 / bpm
        self.left = np.zeros(int(seconds * RATE) + RATE)
        self.right = np.zeros_like(self.left)

    def add(self, time, signal, gain=1.0, pan=0.0):
        start = int(time * RATE)
        end = min(start + len(signal), len(self.left))
        if end <= start:
            return
        signal = signal[:end - start] * gain
        self.left[start:end] += signal * np.sqrt((1 - pan) / 2)
        self.right[start:end] += signal * np.sqrt((1 + pan) / 2)

    def bar(self, bar):
        return bar * 4 * self.beat

    def write(self, path, seconds):
        stereo = np.stack([self.left, self.right], axis=1)[:int(seconds * RATE)]
        # A soft limiter
        stereo = np.tanh(stereo * 1.2) * 0.9
        fade = int(0.05 * RATE)
        stereo[-fade:] *= np.linspace(1, 0, fade)[:, None]
        data = (stereo * 32767).astype('<i2')
        with wave.open(path, 'wb') as file:
            file.setnchannels(2)
            file.setsampwidth(2)
            file.setframerate(RATE)
            file.writeframes(data.tobytes())


def t(seconds):
    return np.arange(int(seconds * RATE)) / RATE


def kick(length=0.45):
    x = t(length)
    pitch = 45 + 110 * np.exp(-x * 30)
    phase = 2 * np.pi * np.cumsum(pitch) / RATE
    click = rng.standard_normal(len(x)) * np.exp(-x * 400) * 0.3
    return np.sin(phase) * np.exp(-x * 7) + click


def snare(length=0.3):
    x = t(length)
    noise = np.diff(rng.standard_normal(len(x) + 1))
    tone = np.sin(2 * np.pi * 185 * x) * np.exp(-x * 25)
    return (noise * 0.35 * np.exp(-x * 14) + tone * 0.6) * 0.9


def clap(length=0.25):
    x = t(length)
    noise = np.diff(rng.standard_normal(len(x) + 1))
    envelope = np.exp(-x * 18)
    for offset in (0.0, 0.011, 0.022):
        envelope += np.where(x >= offset, np.exp(-(x - offset) * 120), 0) * 0.6
    return noise * envelope * 0.25


def hat(length=0.06, open_hat=False):
    x = t(0.3 if open_hat else length)
    noise = np.diff(np.diff(rng.standard_normal(len(x) + 2)))
    return noise * np.exp(-x * (9 if open_hat else 60)) * 0.12


def crash(length=2.5):
    x = t(length)
    noise = np.diff(rng.standard_normal(len(x) + 1))
    return noise * np.exp(-x * 1.6) * 0.18


def additive(frequency, length, harmonics, decay=0.0, attack=0.005, release=0.05, detune=0.0, square=False):
    x = t(length)
    signal = np.zeros_like(x)
    for n in range(1, harmonics + 1):
        if square and n % 2 == 0:
            continue
        if frequency * n > 12000:
            break
        for d in ((-detune, detune) if detune else (0,)):
            signal += np.sin(2 * np.pi * frequency * (1 + d) * n * x + n) / n
    envelope = np.minimum(1, x / attack) * np.minimum(1, (length - x) / release).clip(0)
    if decay:
        envelope *= np.exp(-x * decay)
    return signal * envelope / (2 if detune else 1)


def riser(length):
    x = t(length)
    noise = rng.standard_normal(len(x))
    # More of the highs towards the end
    highs = np.diff(noise, prepend=0)
    mix = x / length
    return (noise * (1 - mix) * 0.3 + highs * mix) * (mix ** 2) * 0.25


def twelve_lights(path):
    """Funk-pop at 100 BPM: intro (4 bars), verse (8), chorus (8), verse (4), chorus (8), end hit."""
    song = Song(100, 80)
    chords = [['A3', 'C4', 'E4'], ['F3', 'A3', 'C4'], ['C3', 'E3', 'G3'], ['G3', 'B3', 'D4']]
    bass = ['A1', 'F1', 'C2', 'G1']
    beat = song.beat

    for bar in range(32):
        start = song.bar(bar)
        chord = chords[bar % 4]
        part = 'intro' if bar < 4 else 'verse' if bar < 12 or 20 <= bar < 24 else 'chorus'

        # Pad
        for note in chord:
            song.add(start, additive(freq(note), 4 * beat, 6, attack=0.4, release=0.4, detune=0.004), 0.06 if part == 'chorus' else 0.045, pan=0.3 if note == chord[0] else -0.3)

        if part == 'intro':
            for eighth in range(8):
                song.add(start + eighth * beat / 2, hat(), 0.8, pan=0.4)
            continue

        for b in range(4):
            song.add(start + b * beat, kick(), 0.9)
            if b in (1, 3):
                song.add(start + b * beat, snare(), 0.8)
            for half in (0, 0.5):
                song.add(start + (b + half) * beat, hat(open_hat=(half == 0.5 and part == 'chorus')), 0.9, pan=0.4)

        # Bass on the eighths, an octave up on the off-beats
        for eighth in range(8):
            note = bass[bar % 4]
            frequency = freq(note) * (2 if eighth % 2 else 1)
            song.add(start + eighth * beat / 2, additive(frequency, beat / 2 * 0.9, 8, decay=4), 0.35)

        if part == 'chorus':
            # A melody of the chord on the quarters
            for b in range(4):
                note = chord[(b + bar) % 3]
                song.add(start + b * beat, additive(freq(note) * 2, beat * 0.8, 5, decay=3, square=True), 0.1, pan=-0.2)

    end = song.bar(32)
    song.add(end, kick(), 1)
    song.add(end, crash(3), 1.2)
    for note in chords[0]:
        song.add(end, additive(freq(note), 3, 6, decay=1.2, detune=0.004), 0.08)
    song.write(path, end + 3)
    return end + 3


def neon_drive(path):
    """Synthwave at 128 BPM: intro (8 bars), build (8), drop (16), break (8), final drop (8), end hit."""
    song = Song(128, 100)
    chords = [['A3', 'C4', 'E4'], ['F3', 'A3', 'C4'], ['D3', 'F3', 'A3'], ['E3', 'G#3', 'B3']]
    bass = ['A1', 'F1', 'D2', 'E1']
    arp = [0, 1, 2, 1, 2, 0, 1, 2]
    beat = song.beat

    for bar in range(48):
        start = song.bar(bar)
        chord = chords[bar % 4]
        if bar < 8:
            part = 'intro'
        elif bar < 16:
            part = 'build'
        elif bar < 32:
            part = 'drop'
        elif bar < 40:
            part = 'break'
        else:
            part = 'final'

        loud = part in ('drop', 'final')

        for note in chord:
            song.add(start, additive(freq(note), 4 * beat, 7, attack=0.6 if part in ('intro', 'break') else 0.05, release=0.3, detune=0.006), 0.07 if part == 'break' else 0.045, pan=0.5 if note == chord[0] else -0.5 if note == chord[2] else 0)

        if part == 'intro':
            for sixteenth in range(16):
                song.add(start + sixteenth * beat / 4, hat(), 0.5 + 0.4 * (sixteenth % 4 == 2), pan=0.3)
            if bar >= 4:
                song.add(start, kick(), 0.6)
                song.add(start + 2 * beat, kick(), 0.6)
            continue

        if part == 'break':
            if bar == 32:
                song.add(start, crash(4), 1.3)
            if bar >= 36:
                for b in range(4):
                    song.add(start + b * beat, clap(), 0.3 + 0.1 * (bar - 36))
            continue

        for b in range(4):
            song.add(start + b * beat, kick(), 1)
            if b in (1, 3):
                song.add(start + b * beat, clap() if loud else snare(), 1.1 if loud else 0.6)
            song.add(start + (b + 0.5) * beat, hat(open_hat=loud), 1, pan=0.4)

        # Rolling bass on the sixteenths, rests on the beats under the kick
        for sixteenth in range(16):
            if sixteenth % 4 == 0:
                continue
            song.add(start + sixteenth * beat / 4, additive(freq(bass[bar % 4]), beat / 4 * 0.85, 10, decay=6), 0.32)

        if loud:
            # The arpeggio of the lead
            for sixteenth in range(16):
                note = chord[arp[sixteenth % 8]]
                octave = 2 if sixteenth < 8 or part == 'drop' else 4
                song.add(start + sixteenth * beat / 4, additive(freq(note) * octave, beat / 4 * 0.9, 7, decay=10, square=True), 0.09, pan=0.6 * np.sin(sixteenth))

        if bar in (16, 40):
            song.add(start, crash(), 1.3)

        if part == 'build' and bar >= 14:
            # A snare roll getting denser, a riser over both bars
            for sixteenth in range(16):
                if bar == 15 or sixteenth % 2 == 0:
                    song.add(start + sixteenth * beat / 4, snare(0.15), 0.25 + 0.3 * sixteenth / 16)
            if bar == 14:
                song.add(start, riser(song.bar(2)), 1)

    # The riser at the end of the break
    song.add(song.bar(38), riser(song.bar(2)), 1.2)

    end = song.bar(48)
    song.add(end, kick(), 1.2)
    song.add(end, crash(4), 1.5)
    for note in chords[0] + ['A2']:
        song.add(end, additive(freq(note), 4, 8, decay=1, detune=0.006), 0.09)
    song.write(path, end + 4)
    return end + 4


def grand_finale(path):
    """A concert closer at 124 BPM: intro (8 bars), verse (16), chorus (8), breakdown (8), build (8), drop (16),
    outro (8), the last hit."""
    song = Song(124, 150)
    chords = [['E3', 'G3', 'B3'], ['C3', 'E3', 'G3'], ['G3', 'B3', 'D4'], ['D3', 'F#3', 'A3']]
    bass = ['E1', 'C2', 'G1', 'D2']
    melody = ['B4', 'G4', 'E4', 'G4', 'A4', 'G4', 'D4', 'F#4']
    beat = song.beat

    for bar in range(72):
        start = song.bar(bar)
        chord = chords[bar % 4]
        if bar < 8:
            part = 'intro'
        elif bar < 24:
            part = 'verse'
        elif bar < 32:
            part = 'chorus'
        elif bar < 40:
            part = 'breakdown'
        elif bar < 48:
            part = 'build'
        elif bar < 64:
            part = 'drop'
        else:
            part = 'outro'
        loud = part in ('chorus', 'drop')

        # Pads, wide
        for note in chord:
            song.add(start, additive(freq(note), 4 * beat, 7, attack=0.8 if part in ('intro', 'breakdown', 'outro') else 0.05,
                                     release=0.4, detune=0.006), 0.07 if part in ('intro', 'breakdown', 'outro') else 0.05,
                     pan=0.6 if note == chord[0] else -0.6 if note == chord[2] else 0)

        if part in ('intro', 'breakdown', 'outro'):
            # A slow melody on top
            for half in range(2):
                note = melody[(bar * 2 + half) % 8]
                song.add(start + half * 2 * beat, additive(freq(note), 2 * beat, 5, attack=0.1, release=0.5, decay=0.6), 0.1, pan=-0.2)
            if part == 'intro' and bar >= 4:
                for b in range(4):
                    song.add(start + b * beat, kick(), 0.5)
            if bar == 32:
                song.add(start, crash(4), 1.3)
            continue

        # Drums
        for b in range(4):
            song.add(start + b * beat, kick(), 1)
            if b in (1, 3):
                song.add(start + b * beat, snare() if part == 'verse' else clap(), 0.9 if loud else 0.7)
            for half in (0, 0.5):
                song.add(start + (b + half) * beat, hat(open_hat=(loud and half == 0.5)), 0.9, pan=0.4)

        # Bass: eighths in the verse, sixteenths when loud
        steps = 16 if loud or part == 'build' else 8
        for step in range(steps):
            if loud and step % 4 == 0:
                continue
            song.add(start + step * 4 * beat / steps, additive(freq(bass[bar % 4]) * (2 if step % 2 and not loud else 1), 4 * beat / steps * 0.85, 9, decay=6), 0.32)

        if loud:
            # The hook: the melody doubled an octave up, with an arpeggio under it
            for half in range(2):
                note = melody[(bar * 2 + half) % 8]
                song.add(start + half * 2 * beat, additive(freq(note) * 2, 2 * beat * 0.95, 6, decay=1.2, square=True), 0.08)
            for sixteenth in range(16):
                note = chord[[0, 1, 2, 1][sixteenth % 4]]
                song.add(start + sixteenth * beat / 4, additive(freq(note) * 2, beat / 4 * 0.9, 6, decay=10, square=True), 0.06, pan=0.6 * np.sin(sixteenth))

        if bar in (24, 48, 56):
            song.add(start, crash(), 1.3)

        if part == 'build':
            # Snare roll getting denser, a riser over the last 4 bars
            per_bar = 4 if bar < 44 else 8 if bar < 46 else 16
            for hit in range(per_bar):
                song.add(start + hit * 4 * beat / per_bar, snare(0.12), 0.2 + 0.4 * (bar - 40) / 8)
            if bar == 44:
                song.add(start, riser(song.bar(4)), 1.3)

    end = song.bar(72)
    song.add(end, kick(), 1.2)
    song.add(end, crash(5), 1.6)
    for note in chords[0] + ['E2']:
        song.add(end, additive(freq(note), 5, 8, decay=0.8, detune=0.006), 0.09)
    song.write(path, end + 5)
    return end + 5


def to_mp3(wav, mp3):
    subprocess.run(['ffmpeg', '-y', '-loglevel', 'error', '-i', wav, '-codec:a', 'libmp3lame', '-b:a', '160k', '-map_metadata', '-1', mp3], check=True)
    os.remove(wav)


if __name__ == '__main__':
    target = sys.argv[1] if len(sys.argv) > 1 else '.'
    os.makedirs(target, exist_ok=True)
    for name, make in (('twelve_lights', twelve_lights), ('neon_drive', neon_drive), ('grand_finale', grand_finale)):
        wav = os.path.join(target, name + '.wav')
        seconds = make(wav)
        to_mp3(wav, os.path.join(target, name + '.mp3'))
        print(f'{name}.mp3: {seconds:.3f} s')
