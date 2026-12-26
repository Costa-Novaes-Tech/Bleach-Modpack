#!/usr/bin/env python3
"""Synthesize the original combat posture sounds (mono Vorbis). Needs numpy and ffmpeg."""
import subprocess
from pathlib import Path

import numpy as np

RATE = 44100
PEAK = 10 ** (-7 / 20)  # 1 dB under the -6 dB ceiling: Vorbis may overshoot.
OUT = Path(__file__).resolve().parents[2] / "src/main/resources/assets/bleachmod/sounds/posture"


def axis(seconds):
    return np.arange(int(RATE * seconds)) / RATE


def band(rng, size, low, high):
    spectrum = np.fft.rfft(rng.standard_normal(size))
    freq = np.fft.rfftfreq(size, 1 / RATE)
    spectrum[(freq < low) | (freq > high)] = 0
    noise = np.fft.irfft(spectrum, size)
    return noise / np.max(np.abs(noise))


def env(t, start, attack, decay):
    """Linear attack, exponential tail."""
    x = t - start
    return np.where(x < 0, 0.0, np.minimum(1.0, x / attack) * np.exp(-np.maximum(0, x - attack) / decay))


def partials(t, start, items, attack=0.002):
    x = np.maximum(0, t - start)
    return sum(gain * np.sin(2 * np.pi * f * x) * env(t, start, attack, decay) for f, gain, decay in items)


def draw(rng):
    t = axis(0.35)
    # Blade sliding out, rising, then an inharmonic metal ring.
    slide = band(rng, t.size, 1800, 7000) * env(t, 0.0, 0.07, 0.035) * 0.7
    sweep = np.sin(2 * np.pi * (900 * t + 5200 * t * t)) * env(t, 0.01, 0.06, 0.03) * 0.15
    ring = partials(t, 0.085, [(2140, 0.55, 0.10), (3170, 0.35, 0.08), (4730, 0.25, 0.05), (6890, 0.12, 0.035)])
    return slide + sweep + ring


def sheathe(rng):
    t = axis(0.30)
    slide = band(rng, t.size, 1200, 5000) * env(t, 0.0, 0.11, 0.025) * 0.45
    # The guard meets the scabbard mouth: a dry wooden click with a little metal.
    click = band(rng, t.size, 700, 9000) * env(t, 0.19, 0.001, 0.006)
    body = partials(t, 0.19, [(310, 0.6, 0.018), (820, 0.35, 0.015), (2650, 0.2, 0.03)], 0.001)
    return slide + click + body


def refused(rng):
    t = axis(0.12)
    thud = partials(t, 0.0, [(150, 0.9, 0.025), (223, 0.5, 0.02)])
    return thud + band(rng, t.size, 200, 1400) * env(t, 0.0, 0.001, 0.01) * 0.4


def slot_flip(rng):
    t = axis(0.08)
    tick = band(rng, t.size, 2500, 9000) * env(t, 0.0, 0.001, 0.007)
    return tick + partials(t, 0.004, [(1760, 0.45, 0.014), (2640, 0.2, 0.01)])


def ready(rng):
    t = axis(0.15)
    return partials(t, 0.0, [(1175, 0.7, 0.035), (1760, 0.4, 0.045), (2350, 0.12, 0.03)], 0.012)


def main():
    OUT.mkdir(parents=True, exist_ok=True)
    for seed, make in enumerate((draw, sheathe, refused, slot_flip, ready), start=1):
        data = make(np.random.default_rng(seed))
        fade = int(RATE * 0.01)
        data[-fade:] *= np.linspace(1, 0, fade)
        data *= PEAK / np.max(np.abs(data))
        target = OUT / f"{make.__name__}.ogg"
        subprocess.run(["ffmpeg", "-hide_banner", "-loglevel", "error", "-y", "-f", "f32le", "-ar", str(RATE),
                        "-ac", "1", "-i", "pipe:0", "-map_metadata", "-1", "-fflags", "+bitexact",
                        "-flags:a", "+bitexact", "-c:a", "libvorbis", "-q:a", "5", str(target)],
                       input=data.astype("<f4").tobytes(), check=True)
        print(target.name, f"{data.size / RATE:.2f}s")


if __name__ == "__main__":
    main()
