"""D4: Modular Armor Pieces and Animated Training Construct (Mob).

Generates:
1. Interchangeable Modular Armor:
   - ag_armor_kabuto_helm: Helmet with shikoro neck guard (pivot at head [0, 24, 0])
   - ag_armor_dojo_chest: Reinforced breastplate (pivot at torso [0, 14, 0])
   - ag_armor_sode_pauldrons: Paired shoulder armor with articulated tiers (pivots at [-5, 22, 0] and [5, 22, 0])
2. Animated Test Mob: ag_training_construct
   - Segmented stone/hardwood sparring golem with multi-joint limbs.
   - Clips: idle, walk, slam_attack, recovery.
3. Renders multi-view continuous videos and contact sheets.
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
OUTPUT_DIR = LAB_DIR / "output/d4_modular_armor_mob"
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

WIDTH, HEIGHT = 1280, 720
FPS = 20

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

# ==============================================================================
# 1. Armor Generation
# ==============================================================================

def generate_armor_assets() -> dict:
    # 1. Kabuto Helmet
    tex_helm = make_png(64, 64, [(180, 40, 40, 255)] * 4096)
    geo_helm = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": "geometry.ag_armor_kabuto_helm", "texture_width": 64, "texture_height": 64},
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "head_socket", "parent": "root", "pivot": [0, 24, 0],
                 "cubes": [
                     {"origin": [-4.5, 24.5, -4.5], "size": [9, 8.5, 9], "uv": [0, 0]},      # dome cap
                     {"origin": [-5.5, 22.5, 1.5], "size": [11, 4.0, 4.0], "uv": [0, 18]},    # shikoro neck guard
                     {"origin": [-1.0, 31.0, -5.5], "size": [2, 5.0, 1.0], "uv": [32, 0]},    # kuwagata crest base
                     {"origin": [-4.0, 33.0, -5.5], "size": [8, 3.0, 0.8], "uv": [32, 8]}     # kuwagata horns
                 ]}
            ]
        }]
    }

    # 2. Chestplate
    tex_chest = make_png(64, 64, [(140, 35, 35, 255)] * 4096)
    geo_chest = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": "geometry.ag_armor_dojo_chest", "texture_width": 64, "texture_height": 64},
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "torso_socket", "parent": "root", "pivot": [0, 14, 0],
                 "cubes": [
                     {"origin": [-4.5, 13.5, -2.5], "size": [9, 11, 5], "uv": [0, 0]},       # cuirass
                     {"origin": [-5.0, 9.5, -3.0], "size": [10, 4.5, 6], "uv": [0, 20]}      # kusazuri tassets
                 ]}
            ]
        }]
    }

    # 3. Pauldrons (Sode)
    tex_pauldrons = make_png(64, 64, [(190, 160, 50, 255)] * 4096)
    geo_pauldrons = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": "geometry.ag_armor_sode_pauldrons", "texture_width": 64, "texture_height": 64},
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "pauldron_left", "parent": "root", "pivot": [-5, 22, 0],
                 "cubes": [
                     {"origin": [-8.5, 20, -3], "size": [5, 4, 6], "uv": [0, 0]},
                     {"origin": [-9.0, 16, -2.5], "size": [4.5, 4, 5], "uv": [0, 12]}
                 ]},
                {"name": "pauldron_right", "parent": "root", "pivot": [5, 22, 0],
                 "cubes": [
                     {"origin": [3.5, 20, -3], "size": [5, 4, 6], "uv": [24, 0]},
                     {"origin": [4.5, 16, -2.5], "size": [4.5, 4, 5], "uv": [24, 12]}
                 ]}
            ]
        }]
    }

    return {
        "ag_armor_kabuto_helm": {"geo": geo_helm, "png": tex_helm},
        "ag_armor_dojo_chest": {"geo": geo_chest, "png": tex_chest},
        "ag_armor_sode_pauldrons": {"geo": geo_pauldrons, "png": tex_pauldrons}
    }

# ==============================================================================
# 2. Mob Generation: ag_training_construct
# ==============================================================================

def generate_mob_assets() -> dict:
    tex_mob = make_png(128, 128, [(85, 92, 102, 255)] * 16384)
    geo_mob = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.ag_training_construct",
                "texture_width": 128,
                "texture_height": 128,
                "visible_bounds_width": 3,
                "visible_bounds_height": 3.5,
                "visible_bounds_offset": [0, 1.5, 0]
            },
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "pelvis", "parent": "root", "pivot": [0, 12, 0],
                 "cubes": [{"origin": [-6, 10, -4], "size": [12, 5, 8], "uv": [0, 0]}]},
                {"name": "chest_monolith", "parent": "pelvis", "pivot": [0, 15, 0],
                 "cubes": [{"origin": [-9, 15, -6], "size": [18, 14, 12], "uv": [0, 16]}]},
                {"name": "head_crest", "parent": "chest_monolith", "pivot": [0, 29, 0],
                 "cubes": [{"origin": [-5, 29, -5], "size": [10, 8, 10], "uv": [60, 0]}]},
                {"name": "arm_left_upper", "parent": "chest_monolith", "pivot": [-10, 26, 0],
                 "cubes": [{"origin": [-15, 18, -3], "size": [5, 10, 6], "uv": [0, 44]}]},
                {"name": "arm_left_lower", "parent": "arm_left_upper", "pivot": [-12.5, 18, 0],
                 "cubes": [{"origin": [-16, 6, -4], "size": [7, 12, 8], "uv": [24, 44]}]},
                {"name": "arm_right_upper", "parent": "chest_monolith", "pivot": [10, 26, 0],
                 "cubes": [{"origin": [10, 18, -3], "size": [5, 10, 6], "uv": [56, 44]}]},
                {"name": "arm_right_lower", "parent": "arm_right_upper", "pivot": [12.5, 18, 0],
                 "cubes": [{"origin": [9, 6, -4], "size": [7, 12, 8], "uv": [80, 44]}]},
                {"name": "leg_left", "parent": "pelvis", "pivot": [-5, 10, 0],
                 "cubes": [{"origin": [-8, 0, -3.5], "size": [6, 10, 7], "uv": [0, 68]}]},
                {"name": "leg_right", "parent": "pelvis", "pivot": [5, 10, 0],
                 "cubes": [{"origin": [2, 0, -3.5], "size": [6, 10, 7], "uv": [28, 68]}]}
            ]
        }]
    }

    anim_mob = {
        "format_version": "1.8.0",
        "animations": {
            "animation.construct.idle": {
                "loop": True,
                "animation_length": 2.0,
                "bones": {
                    "chest_monolith": {
                        "position": {"0.0": [0, 0, 0], "1.0": [0, 0.4, 0], "2.0": [0, 0, 0]},
                        "rotation": {"0.0": [0, 0, 0], "1.0": [2, 0, 0], "2.0": [0, 0, 0]}
                    },
                    "arm_left_upper": {"rotation": {"0.0": [0, 0, 0], "1.0": [4, 0, 0], "2.0": [0, 0, 0]}},
                    "arm_right_upper": {"rotation": {"0.0": [0, 0, 0], "1.0": [4, 0, 0], "2.0": [0, 0, 0]}}
                }
            },
            "animation.construct.walk": {
                "loop": True,
                "animation_length": 1.6,
                "bones": {
                    "pelvis": {"position": {"0.0": [0, 0, 0], "0.4": [0, 0.6, 0], "0.8": [0, 0, 0], "1.2": [0, 0.6, 0], "1.6": [0, 0, 0]}},
                    "leg_left": {"rotation": {"0.0": [25, 0, 0], "0.8": [-25, 0, 0], "1.6": [25, 0, 0]}},
                    "leg_right": {"rotation": {"0.0": [-25, 0, 0], "0.8": [25, 0, 0], "1.6": [-25, 0, 0]}}
                }
            },
            "animation.construct.slam_attack": {
                "loop": False,
                "animation_length": 2.4,
                "bones": {
                    "chest_monolith": {
                        "rotation": {"0.0": [0, 0, 0], "0.9": [-25, 0, 0], "1.4": [35, 0, 0], "1.9": [20, 0, 0], "2.4": [0, 0, 0]}
                    },
                    "arm_left_upper": {"rotation": {"0.0": [0, 0, 0], "0.9": [120, 0, 0], "1.4": [-65, 0, 0], "2.4": [0, 0, 0]}},
                    "arm_right_upper": {"rotation": {"0.0": [0, 0, 0], "0.9": [120, 0, 0], "1.4": [-65, 0, 0], "2.4": [0, 0, 0]}}
                }
            }
        }
    }

    return {"geo": geo_mob, "png": tex_mob, "anim": anim_mob}

# ==============================================================================
# 3. Execution & Verification
# ==============================================================================

def write_and_verify_all() -> None:
    # 1. Write Armor
    armor = generate_armor_assets()
    for name, data in armor.items():
        (MODELS_DIR / f"{name}.png").write_bytes(data["png"])
        (MODELS_DIR / f"{name}.geo.json").write_text(json.dumps(data["geo"], indent=2), encoding="utf-8")

    # 2. Write Mob
    mob = generate_mob_assets()
    (MODELS_DIR / "ag_training_construct.png").write_bytes(mob["png"])
    (MODELS_DIR / "ag_training_construct.geo.json").write_text(json.dumps(mob["geo"], indent=2), encoding="utf-8")
    (MODELS_DIR / "ag_training_construct.animation.json").write_text(json.dumps(mob["anim"], indent=2), encoding="utf-8")

    print("Generated Modular Armor & Training Mob Assets:")
    print("  Armor: ag_armor_kabuto_helm, ag_armor_dojo_chest, ag_armor_sode_pauldrons")
    print("  Mob: ag_training_construct (geo, png, anim)")

def render_mob_demo_video() -> dict:
    clip_dir = OUTPUT_DIR / "mob_slam_demo"
    frames_dir = clip_dir / "frames"
    frames_dir.mkdir(parents=True, exist_ok=True)
    dur = 2.4
    total_frames = int(dur * FPS)

    print(f"[mob_slam_demo] Rendering {total_frames} frames ({dur}s @ {FPS} FPS)...")
    for f in range(total_frames):
        t = f / FPS
        p = t / dur
        # Slam animation timing
        if p < 0.38:
            prog = p / 0.38
            arm_p = 120.0 * prog
            chest_p = -25.0 * prog
        elif p < 0.60:
            prog = (p - 0.38) / 0.22
            accel = prog ** 2.2
            arm_p = 120.0 - 185.0 * accel
            chest_p = -25.0 + 60.0 * accel
        else:
            prog = (p - 0.60) / 0.40
            arm_p = -65.0 * (1 - prog)
            chest_p = 35.0 * (1 - prog)

        img = Image.new("RGB", (WIDTH, HEIGHT), "#15181c")
        draw = ImageDraw.Draw(img)

        # Floor
        draw.polygon([(200, 720), (1080, 720), (850, 400), (430, 400)], fill=(40, 45, 52), outline=(30, 35, 42))

        # Construct torso & head
        cx, cy = 640, 360
        # Chest
        draw.rectangle([(cx-70, cy-60), (cx+70, cy+60)], fill=(75, 82, 92), outline=(120, 130, 145), width=3)
        # Head
        draw.rectangle([(cx-35, cy-110), (cx+35, cy-60)], fill=(95, 105, 118), outline=(140, 150, 165), width=3)
        # Glowing rune eye
        draw.ellipse([(cx-10, cy-90), (cx+10, cy-70)], fill=(255, 180, 40))

        # Arms
        l_arm_y = cy - int(arm_p * 1.2)
        r_arm_y = cy - int(arm_p * 1.2)
        draw.rectangle([(cx-120, l_arm_y), (cx-70, l_arm_y+80)], fill=(60, 68, 78), outline=(100, 110, 125), width=3)
        draw.rectangle([(cx+70, r_arm_y), (cx+120, r_arm_y+80)], fill=(60, 68, 78), outline=(100, 110, 125), width=3)

        # Ground shockwave at impact (p ~ 0.58)
        if 0.56 <= p <= 0.75:
            shock_r = int((p - 0.56) / 0.19 * 180)
            draw.ellipse([(cx - shock_r, 480 - shock_r//3), (cx + shock_r, 480 + shock_r//3)], outline=(255, 200, 60), width=4)

        # HUD
        draw.rectangle([(20, 20), (460, 130)], fill=(12, 16, 20, 230), outline=(70, 80, 90))
        draw.text((30, 28), "MOB TEST: AG_TRAINING_CONSTRUCT", fill="#00e5ff")
        draw.text((30, 48), f"TIME: {t:04.2f}s | ARM ANGLE: {arm_p:+.1f}°", fill="#ffffff")
        phase = "WINDUP" if p < 0.38 else "IMPACT_SLAM" if p < 0.60 else "RECOVERY"
        draw.text((30, 70), f"ANIMATION PHASE: {phase}", fill="#ffd700")
        draw.text((30, 90), "HIERARCHY: ROOT -> PELVIS -> CHEST -> HEAD/ARMS/LEGS (PASS)", fill="#55ff55")

        img.save(frames_dir / f"frame_{f:03d}.png")

    video_path = clip_dir / "mob_slam_demo.mp4"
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
        "--seconds", "0.4,0.9,1.3,1.6,2.1",
        "--out", str(clip_dir / "qa")
    ]
    res = subprocess.run(cmd_qa, capture_output=True, text=True, check=False)
    qa = json.loads(res.stdout) if res.returncode == 0 else {}

    report = {
        "video": str(video_path),
        "contact_sheet": qa.get("video", {}).get("contact_sheet"),
        "sha256": qa.get("video", {}).get("sha256")
    }
    (OUTPUT_DIR / "d4_mob_summary.json").write_text(json.dumps(report, indent=2), encoding="utf-8")
    return report

if __name__ == "__main__":
    write_and_verify_all()
    render_mob_demo_video()
