"""Generate laboratory sound cues and NPC dialogue for the QA training exercise.

Outputs 48kHz WAV files and encodes them to OGG via FFmpeg.
Cues:
1. cue_prep: Reiatsu intake / sword raise whoosh (0.8s)
2. cue_impact: Wooden bokken striking the training dummy (0.35s)
3. cue_recovery: Kinetic settling / breath release resonance (0.7s)
4. npc_speech_intro: "Alinhe o pulso com a respiracao; nao golpeie com o ombro."
5. npc_speech_success: "Corte limpo. O foco permaneceu na ponta da lamina."
6. npc_speech_rejection: "Muito apressado. Voce perdeu o equilibrio antes do impacto."
"""
from __future__ import annotations
import argparse
import math
from pathlib import Path
import struct
import subprocess
import wave

LAB_DIR = Path(__file__).resolve().parent
AUDIO_DIR = LAB_DIR / "audio"
AUDIO_DIR.mkdir(parents=True, exist_ok=True)

SAMPLE_RATE = 48000

def get_ffmpeg_exe() -> str:
    import imageio_ffmpeg
    return imageio_ffmpeg.get_ffmpeg_exe()

def write_wav(path: Path, samples: list[float], sample_rate: int = SAMPLE_RATE) -> None:
    path.parent.mkdir(parents=True, exist_ok=True)
    with wave.open(str(path), "wb") as wf:
        wf.setnchannels(1)  # mono laboratory stem
        wf.setsampwidth(2)  # 16-bit PCM
        wf.setframerate(sample_rate)
        raw = bytearray()
        for s in samples:
            clamped = max(-1.0, min(1.0, s))
            int_sample = int(clamped * 32767.0)
            raw.extend(struct.pack("<h", int_sample))
        wf.writeframes(raw)

def convert_to_ogg(wav_path: Path, ogg_path: Path) -> None:
    ffmpeg = get_ffmpeg_exe()
    cmd = [
        ffmpeg, "-nostdin", "-hide_banner", "-loglevel", "error",
        "-i", str(wav_path), "-c:a", "libvorbis", "-q:a", "5", "-y", str(ogg_path)
    ]
    res = subprocess.run(cmd, capture_output=True, check=False)
    if res.returncode != 0:
        raise RuntimeError(f"FFmpeg OGG conversion failed: {res.stderr.decode(errors='replace')}")

def synthesize_prep(duration: float = 0.8) -> list[float]:
    """Reiatsu intake / weapon draw whoosh."""
    num_samples = int(duration * SAMPLE_RATE)
    samples = []
    for i in range(num_samples):
        t = i / SAMPLE_RATE
        progress = t / duration
        # Frequency sweeps from 140 Hz to 420 Hz
        freq = 140.0 + 280.0 * (progress ** 1.8)
        # Envelope: gradual rise, quick rounded drop at end
        env = (math.sin(progress * math.pi * 0.9)) ** 1.5
        # Multi-harmonic airy breath
        tone = (
            0.6 * math.sin(2.0 * math.pi * freq * t) +
            0.25 * math.sin(2.0 * math.pi * freq * 1.5 * t) +
            0.15 * math.sin(2.0 * math.pi * freq * 2.2 * t)
        )
        # Peak at ~ -6 dBFS (0.50 amplitude)
        samples.append(tone * env * 0.50)
    return samples

def synthesize_impact(duration: float = 0.35) -> list[float]:
    """Crisp wooden bokken impact on straw/wood training dummy."""
    num_samples = int(duration * SAMPLE_RATE)
    samples = []
    for i in range(num_samples):
        t = i / SAMPLE_RATE
        # Fast exponential decay
        env = math.exp(-t * 28.0)
        # Transient click (first 5ms) + wooden body (650 Hz & 920 Hz)
        click = math.sin(2.0 * math.pi * 2400.0 * t) * math.exp(-t * 120.0)
        body = (
            0.65 * math.sin(2.0 * math.pi * 650.0 * t) +
            0.35 * math.sin(2.0 * math.pi * 920.0 * t)
        )
        tone = 0.45 * click + 0.55 * body
        # Peak at ~ -2 dBFS (0.79 amplitude)
        samples.append(tone * env * 0.79)
    return samples

def synthesize_recovery(duration: float = 0.7) -> list[float]:
    """Kinetic settling, resonant wood ring and breath release."""
    num_samples = int(duration * SAMPLE_RATE)
    samples = []
    for i in range(num_samples):
        t = i / SAMPLE_RATE
        progress = t / duration
        env = (1.0 - progress) ** 1.6
        # Low hum (190 Hz) with decaying overtone (380 Hz)
        tone = (
            0.7 * math.sin(2.0 * math.pi * 190.0 * t) +
            0.3 * math.sin(2.0 * math.pi * 380.0 * t)
        )
        # Peak at ~ -9 dBFS (0.35 amplitude)
        samples.append(tone * env * 0.35)
    return samples

def synthesize_formant_speech(text: str, duration: float, base_pitch: float = 120.0) -> list[float]:
    """Synthesize structured acoustic vocal formants for NPC dialogue verification."""
    num_samples = int(duration * SAMPLE_RATE)
    samples = []
    # Syllabic pulse modulation based on text length
    syllables = max(3, len(text.split()) * 2)
    syllable_rate = syllables / duration

    for i in range(num_samples):
        t = i / SAMPLE_RATE
        progress = t / duration
        # Overall phrase envelope
        phrase_env = math.sin(progress * math.pi) ** 0.5
        # Syllabic cadence
        cadence = (0.5 + 0.5 * math.cos(2.0 * math.pi * syllable_rate * t)) ** 1.2
        # Slight pitch intonation curve
        pitch = base_pitch * (1.0 - 0.15 * progress + 0.05 * math.sin(2.0 * math.pi * 1.5 * t))
        # Formants (F1 ~ 500Hz, F2 ~ 1500Hz, F3 ~ 2500Hz)
        glottal = math.sin(2.0 * math.pi * pitch * t)
        f1 = math.sin(2.0 * math.pi * 520.0 * t) * 0.5
        f2 = math.sin(2.0 * math.pi * 1480.0 * t) * 0.3
        f3 = math.sin(2.0 * math.pi * 2450.0 * t) * 0.2
        vocal = glottal * 0.4 + (f1 + f2 + f3) * 0.6
        # Peak at ~ -7 dBFS (0.45 amplitude)
        samples.append(vocal * phrase_env * cadence * 0.45)
    return samples

def generate_all() -> dict[str, Path]:
    cues = {
        "cue_prep": synthesize_prep(0.8),
        "cue_impact": synthesize_impact(0.35),
        "cue_recovery": synthesize_recovery(0.7),
        "npc_speech_intro": synthesize_formant_speech("Alinhe o pulso com a respiracao", 2.2, 125.0),
        "npc_speech_success": synthesize_formant_speech("Corte limpo. O foco permaneceu.", 1.8, 130.0),
        "npc_speech_rejection": synthesize_formant_speech("Muito apressado. Perdeu o equilibrio.", 2.0, 115.0),
    }

    results = {}
    for name, data in cues.items():
        wav = AUDIO_DIR / f"{name}.wav"
        ogg = AUDIO_DIR / f"{name}.ogg"
        write_wav(wav, data)
        convert_to_ogg(wav, ogg)
        results[name] = wav
        print(f"Generated audio {name}: {wav.name} and {ogg.name}")

    return results

if __name__ == "__main__":
    generate_all()
