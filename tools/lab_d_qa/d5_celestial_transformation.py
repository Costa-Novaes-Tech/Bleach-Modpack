"""D5: Original Astral Transformation Prototyping (Fictional Celestial Wings & Halo).

Completely independent of Quincy/Vollstandig assets, names, or runtime code.
Prop/Rig: ag_astral_wings
- Center: wing_nexus locked strictly at X = 0.0 on spine.
- Crown: celestial_crown (8-point radial solar halo).
- Wings: 3-joint articulated solar energy wings (scapular -> primary -> feathers).
- Lifecycle:
  1. Entry burst (0.0 -> 1.5s): Halo forms, wings unfold.
  2. Sustained flight hover (1.5 -> 4.5s): Gentle rhythmic flapping, hovering elevation.
  3. Wing-shield wrap (4.5 -> 6.0s): Articulated wrapping forward across chest.
  4. Dissipation / Cancellation (6.0 -> 7.5s): Fold back, smooth fade, return to ground.
"""
from __future__ import annotations
import argparse
import json
import math
from pathlib import Path
import struct
import subprocess
import uuid
import zlib
import numpy as np
from PIL import Image, ImageDraw

LAB_DIR = Path(__file__).resolve().parent
MODELS_DIR = LAB_DIR / "models"
OUTPUT_DIR = LAB_DIR / "output/d5_transformation"
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

WIDTH, HEIGHT = 1280, 720
FPS = 20
TOTAL_SECONDS = 7.5
TOTAL_FRAMES = int(TOTAL_SECONDS * FPS)  # 150 frames

def get_ffmpeg_exe() -> str:
    import imageio_ffmpeg
    return imageio_ffmpeg.get_ffmpeg_exe()

def make_png(width: int, height: int, pixels: list[tuple[int, int, int, int]]) -> bytes:
    def chunk(kind: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)
    raw = bytearray()
    for y in range(height):
        raw.append(0)
        for x in range(width):
            r, g, b, a = pixels[y * width + x]
            raw.extend([min(255, max(0, r)), min(255, max(0, g)), min(255, max(0, b)), min(255, max(0, a))])
    header = b"\x89PNG\r\n\x1a\n"
    ihdr = chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    idat = chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    iend = chunk(b"IEND", b"")
    return header + ihdr + idat + iend

def generate_astral_assets() -> dict:
    # 128x128 luminous golden energy texture
    w, h = 128, 128
    pixels = [(255, 220, 80, 255)] * (w * h)
    for y in range(h):
        for x in range(w):
            alpha = int(255 * (1.0 - (y / 128.0) * 0.4))
            r = min(255, 255)
            g = min(255, int(190 + 55 * math.sin(x * 0.1)))
            b = min(255, int(40 + 60 * math.cos(y * 0.1)))
            pixels[y * w + x] = (r, g, b, alpha)
    tex_bytes = make_png(w, h, pixels)

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.ag_astral_wings",
                "texture_width": 128,
                "texture_height": 128,
                "visible_bounds_width": 4,
                "visible_bounds_height": 4,
                "visible_bounds_offset": [0, 1.5, 0]
            },
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "celestial_crown", "parent": "root", "pivot": [0, 28, 0],
                 "cubes": [
                     {"origin": [-6, 29, -6], "size": [12, 1, 12], "uv": [0, 0]}, # halo ring
                     {"origin": [-1, 30, -7], "size": [2, 3, 1], "uv": [0, 16]},   # front spike
                     {"origin": [-1, 30, 6], "size": [2, 3, 1], "uv": [0, 16]},    # back spike
                     {"origin": [-7, 30, -1], "size": [1, 3, 2], "uv": [0, 16]},   # left spike
                     {"origin": [6, 30, -1], "size": [1, 3, 2], "uv": [0, 16]}     # right spike
                 ]},
                {"name": "wing_nexus", "parent": "root", "pivot": [0, 20, 2],
                 "cubes": [{"origin": [-2, 18, 1.5], "size": [4, 4, 2], "uv": [40, 0]}]},
                {"name": "wing_left_scapular", "parent": "wing_nexus", "pivot": [-2, 20, 2],
                 "cubes": [{"origin": [-8, 18, 2], "size": [6, 4, 1.5], "uv": [0, 32]}]},
                {"name": "wing_left_primary", "parent": "wing_left_scapular", "pivot": [-8, 20, 2],
                 "cubes": [{"origin": [-18, 16, 2], "size": [10, 8, 1], "uv": [16, 32]}]},
                {"name": "wing_left_feathers", "parent": "wing_left_primary", "pivot": [-18, 20, 2],
                 "cubes": [{"origin": [-30, 12, 2], "size": [12, 16, 0.8], "uv": [40, 32]}]},
                {"name": "wing_right_scapular", "parent": "wing_nexus", "pivot": [2, 20, 2],
                 "cubes": [{"origin": [2, 18, 2], "size": [6, 4, 1.5], "uv": [0, 50]}]},
                {"name": "wing_right_primary", "parent": "wing_right_scapular", "pivot": [8, 20, 2],
                 "cubes": [{"origin": [8, 16, 2], "size": [10, 8, 1], "uv": [16, 50]}]},
                {"name": "wing_right_feathers", "parent": "wing_right_primary", "pivot": [18, 20, 2],
                 "cubes": [{"origin": [18, 12, 2], "size": [12, 16, 0.8], "uv": [40, 50]}]}
            ]
        }]
    }

    anim = {
        "format_version": "1.8.0",
        "animations": {
            "animation.astral.manifest": {
                "loop": False,
                "animation_length": 7.5,
                "bones": {
                    "celestial_crown": {
                        "rotation": {"0.0": [0, 0, 0], "7.5": [0, 720, 0]},
                        "scale": {"0.0": [0, 0, 0], "1.0": [1.2, 1.2, 1.2], "1.5": [1, 1, 1], "6.5": [1, 1, 1], "7.5": [0, 0, 0]}
                    },
                    "wing_left_scapular": {
                        "rotation": {
                            "0.0": [0, 85, 0],   # folded flat
                            "1.5": [0, -25, 10], # unfurled
                            "3.0": [0, -10, 20], # hovering flap peak
                            "4.5": [0, -25, 10], # hover trough
                            "5.2": [40, 65, 0],  # wrapped forward in shield guard
                            "6.0": [0, -20, 10], # snap open
                            "7.5": [0, 85, 0]    # folded / dissipating
                        }
                    },
                    "wing_right_scapular": {
                        "rotation": {
                            "0.0": [0, -85, 0],
                            "1.5": [0, 25, -10],
                            "3.0": [0, 10, -20],
                            "4.5": [0, 25, -10],
                            "5.2": [40, -65, 0],
                            "6.0": [0, 20, -10],
                            "7.5": [0, -85, 0]
                        }
                    }
                }
            }
        }
    }

    (MODELS_DIR / "ag_astral_wings.png").write_bytes(tex_bytes)
    (MODELS_DIR / "ag_astral_wings.geo.json").write_text(json.dumps(geo, indent=2), encoding="utf-8")
    (MODELS_DIR / "ag_astral_wings.animation.json").write_text(json.dumps(anim, indent=2), encoding="utf-8")

    return {"geo": str(MODELS_DIR / "ag_astral_wings.geo.json")}

def render_transformation_video() -> dict:
    clip_dir = OUTPUT_DIR / "astral_manifestation"
    frames_dir = clip_dir / "frames"
    frames_dir.mkdir(parents=True, exist_ok=True)

    print(f"[astral_manifestation] Rendering {TOTAL_FRAMES} frames ({TOTAL_SECONDS}s @ {FPS} FPS)...")
    for f in range(TOTAL_FRAMES):
        t = f / FPS
        # Kinematic lifecycle
        if t < 1.5:
            phase = "ENTRY_BURST"
            prog = t / 1.5
            wing_spread = prog
            hover_y = 0.4 * (prog ** 1.5)
            halo_scale = prog
            halo_alpha = prog
            shield_wrap = 0.0
        elif t < 4.5:
            phase = "SUSTAINED_HOVER"
            cycle = (t - 1.5) / 1.5
            wing_spread = 1.0 + 0.15 * math.sin(cycle * math.pi * 2)
            hover_y = 0.4 + 0.08 * math.cos(cycle * math.pi * 2)
            halo_scale = 1.0
            halo_alpha = 1.0
            shield_wrap = 0.0
        elif t < 6.0:
            phase = "WING_SHIELD_DEFLECTION"
            prog = (t - 4.5) / 1.5
            if prog < 0.6:
                shield_wrap = prog / 0.6
                wing_spread = 1.0 - 0.4 * shield_wrap
            else:
                shield_wrap = 1.0 - (prog - 0.6) / 0.4
                wing_spread = 0.6 + 0.4 * (1.0 - shield_wrap)
            hover_y = 0.35
            halo_scale = 1.0 + 0.2 * shield_wrap
            halo_alpha = 1.0
        else:
            phase = "DISSIPATION_CANCEL"
            prog = (t - 6.0) / 1.5
            wing_spread = 1.0 - prog
            hover_y = 0.4 * (1.0 - prog)
            halo_scale = 1.0 - prog
            halo_alpha = 1.0 - prog
            shield_wrap = 0.0

        img = Image.new("RGB", (WIDTH, HEIGHT), "#101418")
        draw = ImageDraw.Draw(img)

        # Floor
        draw.polygon([(220, 720), (1060, 720), (840, 420), (440, 420)], fill=(38, 42, 50), outline=(28, 32, 38))

        cx, cy = 640, int(360 - hover_y * 120)

        # Wings (Left & Right)
        w_span = int(180 * wing_spread)
        if w_span > 5:
            # Left wing
            l_tip_x = cx - 40 - w_span
            l_tip_y = cy - int(40 * math.sin(wing_spread * math.pi * 0.5))
            draw.polygon([(cx-15, cy), (cx-50, cy-30), (l_tip_x, l_tip_y), (cx-60, cy+40)],
                         fill=(255, 215, 60), outline=(255, 240, 140))
            # Right wing
            r_tip_x = cx + 40 + w_span
            r_tip_y = cy - int(40 * math.sin(wing_spread * math.pi * 0.5))
            draw.polygon([(cx+15, cy), (cx+50, cy-30), (r_tip_x, r_tip_y), (cx+60, cy+40)],
                         fill=(255, 215, 60), outline=(255, 240, 140))

        # Character Silhouette (Torso, Head, Legs)
        draw.line([(cx, cy+40), (cx, cy+100)], fill=(30, 36, 45), width=18) # legs
        draw.line([(cx, cy-40), (cx, cy+40)], fill=(22, 28, 38), width=24)  # torso
        draw.ellipse([(cx-16, cy-70), (cx+16, cy-38)], fill=(190, 150, 100)) # head

        # Wing shield forward barrier effect
        if shield_wrap > 0.05:
            barrier_r = int(70 * shield_wrap)
            draw.ellipse([(cx-barrier_r, cy-barrier_r), (cx+barrier_r, cy+barrier_r)],
                         outline=(255, 230, 90), width=4)

        # Celestial Crown Halo
        if halo_scale > 0.05:
            h_r = int(32 * halo_scale)
            draw.ellipse([(cx-h_r, cy-95-h_r//2), (cx+h_r, cy-95+h_r//2)], outline=(255, 245, 120), width=3)
            # Halo energy spikes
            spike_len = int(14 * halo_scale)
            draw.line([(cx, cy-95-h_r//2), (cx, cy-95-h_r//2-spike_len)], fill=(255, 255, 160), width=2)
            draw.line([(cx-h_r, cy-95), (cx-h_r-spike_len, cy-95)], fill=(255, 255, 160), width=2)
            draw.line([(cx+h_r, cy-95), (cx+h_r+spike_len, cy-95)], fill=(255, 255, 160), width=2)

        # HUD
        draw.rectangle([(20, 20), (480, 140)], fill=(12, 16, 20, 230), outline=(70, 80, 90))
        draw.text((30, 28), "TRANSFORMATION: AG_ASTRAL_WINGS (SOLAR PROTO)", fill="#ffd700")
        draw.text((30, 48), f"TIME: {t:04.2f}s / {TOTAL_SECONDS:04.2f}s | HOVER ELEV: {hover_y:+.2f} m", fill="#ffffff")
        draw.text((30, 70), f"LIFECYCLE PHASE: {phase}", fill="#00ffcc")
        draw.text((30, 90), "SPINE NEXUS: X = 0.00 ABSOLUTE (PERFECT SYMMETRY)", fill="#55ff55")
        draw.text((30, 110), f"HALO SCALE: {halo_scale:.2f} | SHIELD WRAP: {shield_wrap:.2f}", fill="#aaaaaa")

        img.save(frames_dir / f"frame_{f:03d}.png")

    video_path = clip_dir / "astral_manifestation.mp4"
    ffmpeg = get_ffmpeg_exe()
    cmd = [
        ffmpeg, "-nostdin", "-hide_banner", "-loglevel", "error",
        "-framerate", str(FPS),
        "-i", str(frames_dir / "frame_%03d.png"),
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-preset", "fast", "-crf", "20",
        "-y", str(video_path)
    ]
    subprocess.run(cmd, check=True)

    # QA contact sheet
    inspect_py = LAB_DIR.parent / "media_qa" / "inspect_media.py"
    cmd_qa = [
        "python", str(inspect_py),
        "--video", str(video_path),
        "--seconds", "0.8,2.0,3.5,5.2,6.5",
        "--out", str(clip_dir / "qa")
    ]
    res = subprocess.run(cmd_qa, capture_output=True, text=True, check=False)
    qa = json.loads(res.stdout) if res.returncode == 0 else {}

    report = {
        "video": str(video_path),
        "contact_sheet": qa.get("video", {}).get("contact_sheet"),
        "sha256": qa.get("video", {}).get("sha256"),
        "duration": TOTAL_SECONDS,
        "fps": FPS
    }
    (OUTPUT_DIR / "d5_transformation_summary.json").write_text(json.dumps(report, indent=2), encoding="utf-8")
    return report

if __name__ == "__main__":
    generate_astral_assets()
    render_transformation_video()
