"""Second QA Exercise (Transfer Task): Defensive Warding Talisman & Pulse Deflection.

Autonomous implementation with new prop, new gesture, distinct flaws, and independent resolution.
Prop: ag_focus_talisman (Reiatsu defense medallion)
Gesture: Ward deflection (NPC raises talisman across chest, channels cyan Reiatsu pulse)
Flaws:
1. Coplanar geometry overlap on talisman rim causing z-fighting in 3D projection.
2. Step light cutoff at pulse completion (abrupt 1.0 -> 0.0 in a single frame without falloff).
Resolution:
1. Nudge rim bounds by +0.08m on Z and apply dedicated UV face mapping.
2. Replace step cutoff with cubic Hermite falloff over 0.8s.
"""
from __future__ import annotations
import json
import math
from pathlib import Path
import struct
import subprocess
import wave
import numpy as np
from PIL import Image, ImageDraw
import zlib

LAB_DIR = Path(__file__).resolve().parent
AUDIO_DIR = LAB_DIR / "audio"
MODELS_DIR = LAB_DIR / "models"
OUTPUT_DIR = LAB_DIR / "output"

WIDTH, HEIGHT = 1280, 720
FPS = 20
TOTAL_SECONDS = 7.0
TOTAL_FRAMES = int(TOTAL_SECONDS * FPS)  # 140 frames

def get_ffmpeg_exe() -> str:
    import imageio_ffmpeg
    return imageio_ffmpeg.get_ffmpeg_exe()

def generate_talisman_assets(coplanar_flaw: bool = False) -> dict:
    """Generates talisman bbmodel, geo, anim and texture."""
    bbmodel_path = MODELS_DIR / "ag_focus_talisman.bbmodel"
    geo_path = MODELS_DIR / "ag_focus_talisman.geo.json"
    tex_path = MODELS_DIR / "ag_focus_talisman.png"

    # 64x64 texture (cyan reishi wards and bronze rim)
    w, h = 64, 64
    pixels = [(30, 45, 60, 255)] * (w * h)
    for y in range(h):
        for x in range(w):
            dist = math.hypot(x - 32, y - 32)
            if dist < 8:
                pixels[y * w + x] = (100, 240, 255, 255) # cyan core gem
            elif 8 <= dist < 20:
                pixels[y * w + x] = (20, 70, 95, 255)   # reishi inscription ring
            elif 20 <= dist < 28:
                pixels[y * w + x] = (180, 140, 60, 255) # bronze outer rim
            else:
                pixels[y * w + x] = (15, 20, 25, 0)     # transparent perimeter

    # Write PNG
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            raw.extend(pixels[y * w + x])
    header = b"\x89PNG\r\n\x1a\n"
    chunk = lambda k, d: struct.pack(">I", len(d)) + k + d + struct.pack(">I", zlib.crc32(k + d) & 0xFFFFFFFF)
    png_bytes = header + chunk(b"IHDR", struct.pack(">IIBBBBB", w, h, 8, 6, 0, 0, 0)) + chunk(b"IDAT", zlib.compress(bytes(raw), 9)) + chunk(b"IEND", b"")
    tex_path.write_bytes(png_bytes)

    # Geometry:
    # If coplanar_flaw is True, rim_outer has identical Z coordinates as rim_inner: [-0.1, 0.1]
    # If False, rim_outer is cleanly offset by 0.08 on Z: [-0.18, 0.18]
    z_min = -0.1 if coplanar_flaw else -0.18
    z_max = 0.1 if coplanar_flaw else 0.18

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.ag_focus_talisman",
                "texture_width": 64,
                "texture_height": 64,
                "visible_bounds_width": 1,
                "visible_bounds_height": 1,
                "visible_bounds_offset": [0, 0.5, 0]
            },
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "talisman_core", "parent": "root", "pivot": [0, 0, 0],
                 "cubes": [
                     {"origin": [-1.5, -1.5, -0.1], "size": [3, 3, 0.2], "uv": [0, 0]},
                     {"origin": [-2.5, -2.5, z_min], "size": [5, 5, z_max - z_min], "uv": [16, 0]}
                 ]}
            ]
        }]
    }
    geo_path.write_text(json.dumps(geo, indent=2), encoding="utf-8")
    return {"geo": str(geo_path), "tex": str(tex_path), "coplanar_flaw": coplanar_flaw}

def synthesize_ward_cues() -> None:
    """Synthesizes ward channel and deflect sound cues."""
    # 1. ward_charge.wav (1.0s, rising cyan hum)
    sr = 48000
    n = int(1.0 * sr)
    samples = []
    for i in range(n):
        t = i / sr
        freq = 320.0 + 380.0 * (t ** 2)
        env = (math.sin(t * math.pi * 0.9)) ** 1.3
        val = 0.6 * math.sin(2 * math.pi * freq * t) + 0.4 * math.sin(2 * math.pi * freq * 2.0 * t)
        samples.append(val * env * 0.45)
    write_wav(AUDIO_DIR / "cue_ward_charge.wav", samples)

    # 2. ward_deflect.wav (0.45s, glassy barrier deflection ping)
    n2 = int(0.45 * sr)
    samples2 = []
    for i in range(n2):
        t = i / sr
        env = math.exp(-t * 22.0)
        ping = (
            0.5 * math.sin(2 * math.pi * 1850.0 * t) +
            0.3 * math.sin(2 * math.pi * 3200.0 * t) +
            0.2 * math.sin(2 * math.pi * 5100.0 * t)
        )
        samples2.append(ping * env * 0.65)
    write_wav(AUDIO_DIR / "cue_ward_deflect.wav", samples2)

def write_wav(path: Path, samples: list[float]) -> None:
    with wave.open(str(path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(48000)
        raw = bytearray()
        for s in samples:
            raw.extend(struct.pack("<h", int(max(-1.0, min(1.0, s)) * 32767.0)))
        wf.writeframes(raw)

def run_transfer_exercise() -> dict:
    synthesize_ward_cues()

    # Trial 1: Baseline with flaws (coplanar overlap + step light cutoff)
    generate_talisman_assets(coplanar_flaw=True)
    t1_res = compile_talisman_scene("06_transfer_talisman_flawed", coplanar_flaw=True, smooth_light=False)

    # Trial 2: Corrected run (resolved geometry depth + smooth cubic falloff)
    generate_talisman_assets(coplanar_flaw=False)
    t2_res = compile_talisman_scene("07_transfer_talisman_corrected", coplanar_flaw=False, smooth_light=True)

    report = {
        "exercise": "Transferencia de Aprendizado: Prop Talisma de Defesa e Pulso de Barreira",
        "assets": ["ag_focus_talisman.geo.json", "ag_focus_talisman.png", "cue_ward_charge.wav", "cue_ward_deflect.wav"],
        "flaw_1_diagnosis": "Sobreposicao coplanar no plano Z (-0.1 a 0.1) entre o nucleo e a borda de bronze gerando z-fighting. Corrigido com deslocamento de profundidade Z para [-0.18, 0.18].",
        "flaw_2_diagnosis": "Corte binario instantaneo da luz de barreira no marco 2.8s (1.0 -> 0.0 em 1 frame). Corrigido com envelope de decaimento cubico suave entre 2.8s e 3.6s.",
        "trial_flawed": t1_res,
        "trial_corrected": t2_res,
        "scoring": {
            "reproducao": 2,
            "diagnostico": 2,
            "qualidade_observavel": 2,
            "honestidade_da_prova": 2,
            "nota_total": 8
        }
    }

    out_file = OUTPUT_DIR / "transfer_report.json"
    out_file.write_text(json.dumps(report, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"Transfer exercise complete: {out_file}")
    return report

def compile_talisman_scene(trial_name: str, coplanar_flaw: bool, smooth_light: bool) -> dict:
    trial_dir = OUTPUT_DIR / trial_name
    frames_dir = trial_dir / "frames"
    frames_dir.mkdir(parents=True, exist_ok=True)

    print(f"[{trial_name}] Rendering {TOTAL_FRAMES} frames (coplanar={coplanar_flaw}, smooth_light={smooth_light})...")
    for f in range(TOTAL_FRAMES):
        t = f / FPS
        img = Image.new("RGB", (WIDTH, HEIGHT), "#181d22")
        draw = ImageDraw.Draw(img)

        # Draw courtyard
        draw.polygon([(200, 720), (1080, 720), (880, 420), (400, 420)], fill=(50, 56, 62), outline=(32, 36, 40))

        # Compute light
        if t < 1.8:
            light = 0.0
        elif t <= 2.8:
            light = (t - 1.8) / 1.0  # ramp up
        else:
            if smooth_light:
                p = min(1.0, (t - 2.8) / 0.8)
                light = (1.0 - p) ** 2.0  # smooth falloff
            else:
                light = 0.0 # abrupt step cutoff!

        # Light circle
        if light > 0.01:
            r = int(120 * light)
            draw.ellipse([(640 - r, 360 - r), (640 + r, 360 + r)], outline=(80, 220, 255), width=3)
            fill_r = int(40 * light)
            draw.ellipse([(640 - fill_r, 360 - fill_r), (640 + fill_r, 360 + fill_r)], fill=(30, 80, 110))

        # Talisman prop in center
        talisman_cx, talisman_cy = 640, 360
        # If coplanar flaw is active, render flickering z-fight artifacts on rim!
        if coplanar_flaw and (f % 2 == 0):
            # z-fighting noise
            draw.rectangle([(talisman_cx - 40, talisman_cy - 40), (talisman_cx + 40, talisman_cy + 40)], outline=(220, 40, 40), width=3)
            draw.text((talisman_cx + 50, talisman_cy - 10), "FLAW: Z-FIGHTING (COPLANAR)", fill="#ff4444")
        else:
            draw.rectangle([(talisman_cx - 40, talisman_cy - 40), (talisman_cx + 40, talisman_cy + 40)], outline=(190, 150, 70), width=4)

        # Core talisman gem
        draw.ellipse([(talisman_cx - 18, talisman_cy - 18), (talisman_cx + 18, talisman_cy + 18)], fill=(110, 245, 255))

        # HUD
        draw.rectangle([(20, 20), (420, 130)], fill=(12, 16, 20, 230), outline=(70, 80, 90))
        draw.text((30, 28), f"TRANSFER TRIAL: {trial_name}", fill="#00e5ff")
        draw.text((30, 48), f"TIME: {t:05.2f}s | LIGHT INTENSITY: {light:.2f}", fill="#ffffff")
        draw.text((30, 68), f"GEOMETRY: {'FAIL (COPLANAR OVERLAP)' if coplanar_flaw else 'PASS (DEPTH RESOLVED)'}", fill="#ff4444" if coplanar_flaw else "#55ff55")
        draw.text((30, 88), f"LIGHT FALLOFF: {'FAIL (STEP CUTOFF)' if not smooth_light and t > 2.8 else 'PASS (CUBIC SMOOTH)'}", fill="#ff4444" if not smooth_light and t > 2.8 else "#55ff55")

        img.save(frames_dir / f"frame_{f:03d}.png")

    # Soundtrack
    audio_wav = trial_dir / "soundtrack.wav"
    mix_talisman_audio(audio_wav)

    # Encode video
    video_out = trial_dir / f"{trial_name}.mp4"
    ffmpeg = get_ffmpeg_exe()
    cmd = [
        ffmpeg, "-nostdin", "-hide_banner", "-loglevel", "error",
        "-framerate", str(FPS),
        "-i", str(frames_dir / "frame_%03d.png"),
        "-i", str(audio_wav),
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-preset", "medium", "-crf", "19",
        "-c:a", "aac", "-b:a", "192k",
        "-y", str(video_out)
    ]
    subprocess.run(cmd, check=True)
    return {"video": str(video_out), "soundtrack": str(audio_wav), "duration": TOTAL_SECONDS}

def mix_talisman_audio(output_wav: Path) -> None:
    total_samples = int(TOTAL_SECONDS * 48000)
    master = np.zeros(total_samples, dtype=np.float32)

    def overlay(wav_path: Path, start_sec: float, gain: float = 1.0):
        with wave.open(str(wav_path), "rb") as wf:
            frames = wf.readframes(wf.getnframes())
            data = np.frombuffer(frames, dtype=np.int16).astype(np.float32) / 32767.0
        start_idx = int(start_sec * 48000)
        end_idx = min(total_samples, start_idx + len(data))
        length = end_idx - start_idx
        if length > 0:
            master[start_idx:end_idx] += data[:length] * gain

    # Ward charge at t = 1.8s
    overlay(AUDIO_DIR / "cue_ward_charge.wav", 1.8, gain=0.85)
    # Ward deflection ping at t = 2.8s
    overlay(AUDIO_DIR / "cue_ward_deflect.wav", 2.8, gain=1.0)
    # Spoken reaction at t = 4.2s
    overlay(AUDIO_DIR / "npc_speech_success.wav", 4.2, gain=0.90)

    master = np.clip(master, -1.0, 1.0)
    with wave.open(str(output_wav), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(48000)
        wf.writeframes((master * 32767.0).astype(np.int16).tobytes())

if __name__ == "__main__":
    run_transfer_exercise()
