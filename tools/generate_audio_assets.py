#!/usr/bin/env python3
"""
Generates original procedural WAV audio assets for Color Flow:
- sfx_click.wav
- sfx_select.wav
- sfx_pour.wav
- sfx_invalid.wav
- sfx_victory.wav
- sfx_reward.wav
- music_ambient.wav
"""

import math
import os
import random
import struct
import wave

SAMPLE_RATE = 22050
OUT_DIR = os.path.join(
    os.path.dirname(os.path.dirname(os.path.abspath(__file__))),
    "assets",
    "audio",
)


def write_wav(filename: str, samples: list[float]) -> None:
    path = os.path.join(OUT_DIR, filename)
    with wave.open(path, "w") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(SAMPLE_RATE)
        frames = bytearray()
        for s in samples:
            clamped = max(-0.98, min(0.98, s))
            frames.extend(struct.pack("<h", int(clamped * 32767)))
        wf.writeframes(bytes(frames))


def gen_click() -> list[float]:
    dur = 0.07
    n = int(SAMPLE_RATE * dur)
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        env = math.exp(-t * 55.0)
        freq = 920.0 - t * 2400.0
        out.append(0.35 * env * math.sin(2.0 * math.pi * freq * t))
    return out


def gen_select() -> list[float]:
    dur = 0.14
    n = int(SAMPLE_RATE * dur)
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        env = math.sin(min(1.0, t / 0.015) * math.pi * 0.5) * math.exp(-t * 18.0)
        freq = 520.0 + t * 900.0
        out.append(0.38 * env * math.sin(2.0 * math.pi * freq * t))
    return out


def gen_pour() -> list[float]:
    dur = 0.38
    n = int(SAMPLE_RATE * dur)
    rng = random.Random(42)
    out = []
    lp = 0.0
    for i in range(n):
        t = i / SAMPLE_RATE
        env = math.sin(min(1.0, t / 0.05) * math.pi * 0.5) * math.exp(-max(0.0, t - 0.18) * 10.0)
        # Bubble resonance + filtered water noise
        bubble_freq = 360.0 + 240.0 * (t / dur) + 45.0 * math.sin(2.0 * math.pi * 16.0 * t)
        bubble = math.sin(2.0 * math.pi * bubble_freq * t)
        noise = rng.uniform(-1.0, 1.0)
        lp = lp * 0.85 + noise * 0.15
        out.append(0.32 * env * (0.65 * bubble + 0.35 * lp))
    return out


def gen_invalid() -> list[float]:
    dur = 0.22
    n = int(SAMPLE_RATE * dur)
    out = []
    for i in range(n):
        t = i / SAMPLE_RATE
        env = math.exp(-t * 16.0)
        f1 = 190.0
        f2 = 245.0
        out.append(0.32 * env * (0.5 * math.sin(2.0 * math.pi * f1 * t) + 0.5 * math.sin(2.0 * math.pi * f2 * t)))
    return out


def gen_victory() -> list[float]:
    notes = [523.25, 659.25, 783.99, 1046.50]
    dur = 0.75
    n = int(SAMPLE_RATE * dur)
    out = [0.0] * n
    for idx, freq in enumerate(notes):
        start = int(idx * 0.09 * SAMPLE_RATE)
        for i in range(start, n):
            t = (i - start) / SAMPLE_RATE
            env = min(1.0, t / 0.02) * math.exp(-t * 4.5)
            out[i] += 0.24 * env * (math.sin(2.0 * math.pi * freq * t) + 0.3 * math.sin(4.0 * math.pi * freq * t))
    return out


def gen_reward() -> list[float]:
    notes = [659.25, 880.0, 1174.66]
    dur = 0.5
    n = int(SAMPLE_RATE * dur)
    out = [0.0] * n
    for idx, freq in enumerate(notes):
        start = int(idx * 0.07 * SAMPLE_RATE)
        for i in range(start, n):
            t = (i - start) / SAMPLE_RATE
            env = min(1.0, t / 0.015) * math.exp(-t * 6.5)
            out[i] += 0.25 * env * math.sin(2.0 * math.pi * freq * t)
    return out


def gen_ambient_music() -> list[float]:
    # Seamless 8-second calm pad loop (Cadd9 -> Am7 -> Fmaj7 -> G6)
    dur = 8.0
    n = int(SAMPLE_RATE * dur)
    chords = [
        [261.63, 329.63, 392.00, 587.33],
        [220.00, 261.63, 329.63, 392.00],
        [174.61, 220.00, 261.63, 329.63],
        [196.00, 246.94, 293.66, 329.63],
    ]
    out = [0.0] * n
    chord_len = dur / len(chords)
    for c_idx, freqs in enumerate(chords):
        start_s = c_idx * chord_len
        start_i = int(start_s * SAMPLE_RATE)
        end_i = int((c_idx + 1) * chord_len * SAMPLE_RATE)
        for i in range(start_i, min(n, end_i)):
            local_t = (i - start_i) / SAMPLE_RATE
            # Smooth crossfade envelope within each 2s chord
            fade_in = min(1.0, local_t / 0.35)
            fade_out = min(1.0, (chord_len - local_t) / 0.35)
            env = fade_in * fade_out
            t = i / SAMPLE_RATE
            val = 0.0
            for f in freqs:
                val += math.sin(2.0 * math.pi * f * t)
            out[i] = 0.08 * env * (val / len(freqs))
    return out


def main() -> None:
    os.makedirs(OUT_DIR, exist_ok=True)
    write_wav("sfx_click.wav", gen_click())
    write_wav("sfx_select.wav", gen_select())
    write_wav("sfx_pour.wav", gen_pour())
    write_wav("sfx_invalid.wav", gen_invalid())
    write_wav("sfx_victory.wav", gen_victory())
    write_wav("sfx_reward.wav", gen_reward())
    write_wav("music_ambient.wav", gen_ambient_music())
    print("Generated 7 original WAV assets in", OUT_DIR)


if __name__ == "__main__":
    main()
