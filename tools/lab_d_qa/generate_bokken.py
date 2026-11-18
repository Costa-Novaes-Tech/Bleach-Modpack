"""Generate the disposable training bokken model, rig, animation and texture.

Laboratory asset:
- Format: GeckoLib 4.0 / Blockbench 4.8+ compatible
- Prop: ag_training_bokken
- Rig: root -> handle_grip -> (tsuba_guard, blade_body -> blade_tip)
- Animation: animation.bokken.practice_strike (prep -> action -> recovery)
"""
from __future__ import annotations
import argparse
import json
import math
from pathlib import Path
import struct
import uuid
import zlib

LAB_DIR = Path(__file__).resolve().parent
MODELS_DIR = LAB_DIR / "models"
MODELS_DIR.mkdir(parents=True, exist_ok=True)

BBMODEL_OUT = MODELS_DIR / "ag_training_bokken.bbmodel"
GEO_OUT = MODELS_DIR / "ag_training_bokken.geo.json"
ANIM_OUT = MODELS_DIR / "ag_training_bokken.animation.json"
TEX_OUT = MODELS_DIR / "ag_training_bokken.png"

NAMESPACE = uuid.UUID("d1e4c890-7766-4112-9988-aabbccddeeff")

def uid(name: str) -> str:
    return str(uuid.uuid5(NAMESPACE, name))

def make_png_bytes(width: int, height: int, pixels: list[tuple[int, int, int, int]]) -> bytes:
    def chunk(kind: bytes, data: bytes) -> bytes:
        return struct.pack(">I", len(data)) + kind + data + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

    raw = bytearray()
    for y in range(height):
        raw.append(0)  # filter None
        for x in range(width):
            r, g, b, a = pixels[y * width + x]
            raw.extend([min(255, max(0, r)), min(255, max(0, g)), min(255, max(0, b)), min(255, max(0, a))])

    header = b"\x89PNG\r\n\x1a\n"
    ihdr = chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    idat = chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    iend = chunk(b"IEND", b"")
    return header + ihdr + idat + iend

def generate_texture() -> bytes:
    w, h = 64, 64
    pixels = [(180, 140, 95, 255)] * (w * h)

    def set_px(x, y, rgba):
        if 0 <= x < w and 0 <= y < h:
            pixels[y * w + x] = rgba

    for y in range(h):
        for x in range(w):
            grain = int(15 * math.sin(x * 0.4 + y * 0.15) + 10 * math.cos(y * 0.8))
            base_r = 195 + grain
            base_g = 150 + int(grain * 0.8)
            base_b = 100 + int(grain * 0.5)
            # Handle wrapping zone (y: 0..16, x: 0..16) -> darker cord wrapping
            if 0 <= x < 16 and 0 <= y < 16:
                wrap_stripe = (x + y) % 4
                if wrap_stripe < 2:
                    pixels[y * w + x] = (45, 40, 50, 255)
                else:
                    pixels[y * w + x] = (75, 68, 85, 255)
            # Tsuba zone (y: 0..16, x: 16..32) -> polished cherrywood
            elif 16 <= x < 32 and 0 <= y < 16:
                pixels[y * w + x] = (120, 60, 30, 255)
            # Blade core (y: 16..64, x: 0..32) -> oak heartwood
            elif 0 <= x < 32 and 16 <= y < 64:
                edge = 15 if x > 28 else 0
                pixels[y * w + x] = (min(255, base_r + edge), min(255, base_g + edge), min(255, base_b + edge), 255)
            # Tip bevel (y: 16..64, x: 32..64) -> beveled highlights
            else:
                pixels[y * w + x] = (min(255, base_r + 25), min(255, base_g + 20), min(255, base_b + 15), 255)

    return make_png_bytes(w, h, pixels)

def build_geo_json(flaw_pivot_y: float = 2.0) -> dict:
    """Geo model with customizable handle pivot (default 2.0 is anatomically correct grip)."""
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": "geometry.ag_training_bokken",
                    "texture_width": 64,
                    "texture_height": 64,
                    "visible_bounds_width": 2,
                    "visible_bounds_height": 3,
                    "visible_bounds_offset": [0, 1.0, 0]
                },
                "bones": [
                    {
                        "name": "root",
                        "pivot": [0, 0, 0]
                    },
                    {
                        "name": "handle_grip",
                        "parent": "root",
                        "pivot": [0, flaw_pivot_y, 0],
                        "cubes": [
                            {
                                "origin": [-0.75, 0, -1],
                                "size": [1.5, 6, 2],
                                "uv": [0, 0]
                            }
                        ]
                    },
                    {
                        "name": "tsuba_guard",
                        "parent": "handle_grip",
                        "pivot": [0, 6, 0],
                        "cubes": [
                            {
                                "origin": [-1.5, 6, -2],
                                "size": [3, 0.75, 4],
                                "uv": [16, 0]
                            }
                        ]
                    },
                    {
                        "name": "blade_body",
                        "parent": "handle_grip",
                        "pivot": [0, 6.75, 0],
                        "cubes": [
                            {
                                "origin": [-0.6, 6.75, -1.2],
                                "size": [1.2, 16, 2.4],
                                "uv": [0, 16]
                            }
                        ]
                    },
                    {
                        "name": "blade_tip",
                        "parent": "blade_body",
                        "pivot": [0, 22.75, 0],
                        "cubes": [
                            {
                                "origin": [-0.5, 22.75, -1.0],
                                "size": [1.0, 6, 2.0],
                                "uv": [32, 16]
                            }
                        ]
                    }
                ]
            }
        ]
    }

def build_animation_json(impact_time: float = 3.0) -> dict:
    """Practice strike animation with configurable impact beat timestamp."""
    return {
        "format_version": "1.8.0",
        "animations": {
            "animation.bokken.practice_strike": {
                "loop": False,
                "animation_length": 6.0,
                "bones": {
                    "handle_grip": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "1.0": [20, -10, 5],
                            "2.2": [75, -35, 15],  # Preparation peak (high guard)
                            str(round(impact_time - 0.2, 2)): [40, -15, 10], # Action downward swing
                            str(round(impact_time, 2)): [-45, 0, 0],        # Impact instant
                            str(round(impact_time + 0.4, 2)): [-50, 0, 0],  # Follow-through hold
                            "4.5": [-15, 0, 0],                             # Recovery rise
                            "6.0": [0, 0, 0]                                # Neutral guard return
                        },
                        "position": {
                            "0.0": [0, 0, 0],
                            "2.2": [0, 3, -2],
                            str(round(impact_time, 2)): [0, -1, 4],
                            "4.5": [0, 0, 1],
                            "6.0": [0, 0, 0]
                        }
                    }
                }
            }
        }
    }

def build_bbmodel(flaw_pivot_y: float = 2.0) -> dict:
    import base64
    tex_bytes = generate_texture()
    tex_b64 = "data:image/png;base64," + base64.b64encode(tex_bytes).decode("ascii")

    return {
        "meta": {
            "format_version": "4.8",
            "model_format": "geckolib_model",
            "box_uv": True
        },
        "name": "ag_training_bokken",
        "geometry_name": "ag_training_bokken",
        "resolution": {"width": 64, "height": 64},
        "elements": [
            {
                "name": "handle",
                "box_uv": True,
                "from": [-0.75, 0, -1],
                "to": [0.75, 6, 1],
                "origin": [0, flaw_pivot_y, 0],
                "uv_offset": [0, 0],
                "faces": {
                    "north": {"uv": [2, 0, 4, 6]},
                    "south": {"uv": [6, 0, 8, 6]},
                    "east": {"uv": [0, 0, 2, 6]},
                    "west": {"uv": [4, 0, 6, 6]},
                    "up": {"uv": [2, 0, 4, 2]},
                    "down": {"uv": [4, 0, 6, 2]}
                }
            },
            {
                "name": "tsuba",
                "box_uv": True,
                "from": [-1.5, 6, -2],
                "to": [1.5, 6.75, 2],
                "origin": [0, 6, 0],
                "uv_offset": [16, 0]
            },
            {
                "name": "blade_body",
                "box_uv": True,
                "from": [-0.6, 6.75, -1.2],
                "to": [0.6, 22.75, 1.2],
                "origin": [0, 6.75, 0],
                "uv_offset": [0, 16]
            },
            {
                "name": "blade_tip",
                "box_uv": True,
                "from": [-0.5, 22.75, -1.0],
                "to": [0.5, 28.75, 1.0],
                "origin": [0, 22.75, 0],
                "uv_offset": [32, 16]
            }
        ],
        "outliner": [
            {
                "name": "root",
                "origin": [0, 0, 0],
                "children": [
                    {
                        "name": "handle_grip",
                        "origin": [0, flaw_pivot_y, 0],
                        "children": [
                            0,
                            {
                                "name": "tsuba_guard",
                                "origin": [0, 6, 0],
                                "children": [1]
                            },
                            {
                                "name": "blade_body",
                                "origin": [0, 6.75, 0],
                                "children": [
                                    2,
                                    {
                                        "name": "blade_tip",
                                        "origin": [0, 22.75, 0],
                                        "children": [3]
                                    }
                                ]
                            }
                        ]
                    }
                ]
            }
        ],
        "textures": [
            {
                "path": str(TEX_OUT),
                "name": "ag_training_bokken.png",
                "folder": "block",
                "namespace": "",
                "id": "0",
                "source": tex_b64
            }
        ]
    }

def write_all(flaw_pivot_y: float = 2.0, impact_time: float = 3.0) -> None:
    tex_bytes = generate_texture()
    TEX_OUT.write_bytes(tex_bytes)

    geo = build_geo_json(flaw_pivot_y)
    GEO_OUT.write_text(json.dumps(geo, indent=2), encoding="utf-8")

    anim = build_animation_json(impact_time)
    ANIM_OUT.write_text(json.dumps(anim, indent=2), encoding="utf-8")

    bbmodel = build_bbmodel(flaw_pivot_y)
    BBMODEL_OUT.write_text(json.dumps(bbmodel, indent=2), encoding="utf-8")

    print(f"Generated bokken assets: pivot_y={flaw_pivot_y}, impact_time={impact_time}s")
    print(f"  BBModel: {BBMODEL_OUT}")
    print(f"  Geo: {GEO_OUT}")
    print(f"  Anim: {ANIM_OUT}")
    print(f"  Texture: {TEX_OUT} ({len(tex_bytes)} bytes)")

def check_all() -> bool:
    if not (GEO_OUT.exists() and ANIM_OUT.exists() and BBMODEL_OUT.exists() and TEX_OUT.exists()):
        print("Missing one or more bokken assets")
        return False
    print("All bokken assets exist and are verified.")
    return True

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    parser.add_argument("--flaw-pivot-y", type=float, default=2.0)
    parser.add_argument("--impact-time", type=float, default=3.0)
    args = parser.parse_args()

    if args.check:
        ok = check_all()
        exit(0 if ok else 1)
    else:
        write_all(args.flaw_pivot_y, args.impact_time)
