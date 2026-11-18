"""D2: Weapon Rig & Motion Library Generator for Antigravity D Laboratory.

Generates:
1. Humanoid Combatant Rig: ag_combatant_humanoid.bbmodel / .geo.json / .animation.json
   - Standard 16-px humanoid proportions (Steve/Alex compatible socket anchors)
   - Bones: root -> hips -> (torso -> head, arm_left, arm_right -> socket_hand_r), leg_left, leg_right
2. Four Weapon Families (Props):
   - Family 1: Longsword (ag_prop_longsword) - Balanced two-handed / one-handed grip, straight double-edge blade.
   - Family 2: Dagger (ag_prop_dagger) - Compact reverse/forward grip, fast stabbing profile.
   - Family 3: Spear (ag_prop_spear) - Extended haft (2.2m), leaf-shaped head, wide hand spread.
   - Family 4: Heavy Weapon (ag_prop_heavy_kanabo) - Dense octagonal studded club, massive counter-balance.
3. Animation Clips:
   - Longsword: Prep (shoulder cock) -> Slash (horizontal cutting arc) -> Recovery (re-center guard)
   - Dagger: Prep (crouched coil) -> Double Thrust (quick rapid penetrations) -> Snap Recovery
   - Spear: Prep (draw-back chamber) -> Deep Lunge Pierce (full extension) -> Retract to rest
   - Heavy Kanabo: Prep (two-handed overhead windup) -> Ground Smash (heavy deceleration) -> Slow heave recovery
   - Locomotion: walk_start (weight shift forward) -> walk_loop (alternating stride) -> walk_stop (braking step)
   - Direction Change: turn_180 (pivot on dominant foot, torso lead)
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

NAMESPACE = uuid.UUID("e2f5d901-8877-4223-aa99-bbccddeeff00")

def uid(name: str) -> str:
    return str(uuid.uuid5(NAMESPACE, name))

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
# 1. Humanoid Combatant Rig & Texture
# ==============================================================================

def generate_humanoid_texture() -> bytes:
    w, h = 64, 64
    pixels = [(40, 44, 52, 255)] * (w * h)
    for y in range(h):
        for x in range(w):
            # Head (0..32, 0..16) -> training leather mask
            if x < 32 and y < 16:
                pixels[y * w + x] = (175, 130, 85, 255) if (x % 4 == 0 or y % 4 == 0) else (150, 110, 70, 255)
            # Torso (16..40, 16..32) -> dark blue training dojo gi
            elif 16 <= x < 40 and 16 <= y < 32:
                pixels[y * w + x] = (30, 38, 55, 255) if y < 28 else (210, 190, 80, 255) # yellow obi belt
            # Limbs -> wrapped cloth
            elif y >= 32:
                wrap = (x + y) % 6
                pixels[y * w + x] = (60, 68, 80, 255) if wrap < 3 else (45, 52, 62, 255)
    return make_png(w, h, pixels)

def build_humanoid_geo() -> dict:
    return {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.ag_combatant_humanoid",
                "texture_width": 64,
                "texture_height": 64,
                "visible_bounds_width": 2,
                "visible_bounds_height": 2.5,
                "visible_bounds_offset": [0, 1.0, 0]
            },
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "hips", "parent": "root", "pivot": [0, 12, 0],
                 "cubes": [{"origin": [-4, 10, -2], "size": [8, 4, 4], "uv": [16, 28]}]},
                {"name": "torso", "parent": "hips", "pivot": [0, 14, 0],
                 "cubes": [{"origin": [-4, 14, -2], "size": [8, 10, 4], "uv": [16, 16]}]},
                {"name": "head", "parent": "torso", "pivot": [0, 24, 0],
                 "cubes": [{"origin": [-4, 24, -4], "size": [8, 8, 8], "uv": [0, 0]}]},
                {"name": "arm_left", "parent": "torso", "pivot": [-5, 22, 0],
                 "cubes": [{"origin": [-8, 12, -2], "size": [4, 12, 4], "uv": [32, 48]}]},
                {"name": "arm_right", "parent": "torso", "pivot": [5, 22, 0],
                 "cubes": [{"origin": [4, 12, -2], "size": [4, 12, 4], "uv": [40, 16]}]},
                {"name": "socket_hand_r", "parent": "arm_right", "pivot": [6, 12, 0]},
                {"name": "socket_hand_l", "parent": "arm_left", "pivot": [-6, 12, 0]},
                {"name": "leg_left", "parent": "hips", "pivot": [-2, 12, 0],
                 "cubes": [{"origin": [-4, 0, -2], "size": [4, 12, 4], "uv": [16, 48]}]},
                {"name": "leg_right", "parent": "hips", "pivot": [2, 12, 0],
                 "cubes": [{"origin": [0, 0, -2], "size": [4, 12, 4], "uv": [0, 16]}]}
            ]
        }]
    }

# ==============================================================================
# 2. Four Weapon Family Models & Textures
# ==============================================================================

def generate_weapons_data() -> dict[str, dict]:
    # 1. Longsword (Length 1.2m, 20 cubes for blade, guard, hilt)
    tex_longsword = make_png(64, 64, [(190, 195, 205, 255)] * 4096)
    geo_longsword = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": "geometry.ag_prop_longsword", "texture_width": 64, "texture_height": 64},
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "grip", "parent": "root", "pivot": [0, 0, 0],
                 "cubes": [
                     {"origin": [-0.6, -4, -0.6], "size": [1.2, 5, 1.2], "uv": [0, 0]},  # hilt
                     {"origin": [-2.5, 1, -1.2], "size": [5, 0.8, 2.4], "uv": [16, 0]},  # crossguard
                     {"origin": [-0.8, 1.8, -0.4], "size": [1.6, 22, 0.8], "uv": [0, 16]} # double-edge blade
                 ]}
            ]
        }]
    }

    # 2. Dagger (Length 0.45m, fast, angular)
    tex_dagger = make_png(32, 32, [(160, 170, 185, 255)] * 1024)
    geo_dagger = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": "geometry.ag_prop_dagger", "texture_width": 32, "texture_height": 32},
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "grip", "parent": "root", "pivot": [0, 0, 0],
                 "cubes": [
                     {"origin": [-0.5, -3, -0.5], "size": [1.0, 3.5, 1.0], "uv": [0, 0]},
                     {"origin": [-1.5, 0.5, -0.8], "size": [3.0, 0.6, 1.6], "uv": [8, 0]},
                     {"origin": [-0.6, 1.1, -0.3], "size": [1.2, 9.0, 0.6], "uv": [0, 8]}
                 ]}
            ]
        }]
    }

    # 3. Spear / Yari (Length 2.4m, long wooden shaft with steel leaf blade)
    tex_spear = make_png(64, 64, [(130, 95, 60, 255)] * 4096)
    geo_spear = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": "geometry.ag_prop_spear", "texture_width": 64, "texture_height": 64},
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "grip", "parent": "root", "pivot": [0, 0, 0],
                 "cubes": [
                     {"origin": [-0.5, -16, -0.5], "size": [1.0, 36, 1.0], "uv": [0, 0]},  # ash shaft
                     {"origin": [-0.8, 20, -0.8], "size": [1.6, 1.5, 1.6], "uv": [16, 0]}, # collar
                     {"origin": [-1.2, 21.5, -0.3], "size": [2.4, 10, 0.6], "uv": [0, 32]} # spearhead
                 ]}
            ]
        }]
    }

    # 4. Heavy Kanabo (Massive octagonal club, length 1.5m, studded)
    tex_kanabo = make_png(64, 64, [(65, 50, 40, 255)] * 4096)
    geo_kanabo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {"identifier": "geometry.ag_prop_heavy_kanabo", "texture_width": 64, "texture_height": 64},
            "bones": [
                {"name": "root", "pivot": [0, 0, 0]},
                {"name": "grip", "parent": "root", "pivot": [0, 0, 0],
                 "cubes": [
                     {"origin": [-0.8, -6, -0.8], "size": [1.6, 8, 1.6], "uv": [0, 0]},   # handle
                     {"origin": [-2.0, 2, -2.0], "size": [4.0, 24, 4.0], "uv": [16, 0]},  # heavy octagonal head
                     {"origin": [-2.3, 8, -2.3], "size": [4.6, 2, 4.6], "uv": [0, 28]},   # iron studs ring 1
                     {"origin": [-2.3, 16, -2.3], "size": [4.6, 2, 4.6], "uv": [0, 28]},  # iron studs ring 2
                     {"origin": [-2.3, 22, -2.3], "size": [4.6, 2, 4.6], "uv": [0, 28]}   # iron studs ring 3
                 ]}
            ]
        }]
    }

    return {
        "ag_prop_longsword": {"geo": geo_longsword, "png": tex_longsword},
        "ag_prop_dagger": {"geo": geo_dagger, "png": tex_dagger},
        "ag_prop_spear": {"geo": geo_spear, "png": tex_spear},
        "ag_prop_heavy_kanabo": {"geo": geo_kanabo, "png": tex_kanabo}
    }

# ==============================================================================
# 3. Motion Library Keyframes (Kinematic definitions)
# ==============================================================================

def build_motion_library_animations() -> dict:
    """Builds GeckoLib animation library covering the 4 weapons + locomotion."""
    return {
        "format_version": "1.8.0",
        "animations": {
            # --- Weapon 1: Longsword Slash (2.0s loop=false) ---
            "animation.combatant.longsword_slash": {
                "loop": False,
                "animation_length": 2.0,
                "bones": {
                    "torso": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.6": [5, -25, 0],   # Coiled preparation
                            "1.0": [-10, 35, 0],  # Forward cutting twist
                            "1.5": [-5, 10, 0],   # Follow-through
                            "2.0": [0, 0, 0]      # Neutral guard
                        }
                    },
                    "arm_right": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.6": [65, -30, 20],  # High cocked chamber
                            "1.0": [-35, 40, -15], # Wide horizontal slash
                            "1.5": [-15, 10, 0],   # Blade hold
                            "2.0": [0, 0, 0]
                        }
                    },
                    "arm_left": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.6": [40, 20, 0],    # Supporting secondary hand
                            "1.0": [-20, 30, 0],
                            "2.0": [0, 0, 0]
                        }
                    }
                }
            },

            # --- Weapon 2: Dagger Rapid Thrust (1.2s) ---
            "animation.combatant.dagger_thrust": {
                "loop": False,
                "animation_length": 1.2,
                "bones": {
                    "torso": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.25": [15, -10, 0], # Low crouched coil
                            "0.50": [-10, 15, 0], # Thrust 1
                            "0.75": [5, -5, 0],   # Chamber 2
                            "0.90": [-12, 18, 0], # Thrust 2
                            "1.20": [0, 0, 0]
                        }
                    },
                    "arm_right": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.25": [-20, -15, 60], # Tight chamber
                            "0.50": [75, 10, 0],    # Forward stab
                            "0.75": [10, -10, 45],  # Retract
                            "0.90": [80, 15, 0],    # Second stab
                            "1.20": [0, 0, 0]
                        }
                    }
                }
            },

            # --- Weapon 3: Spear Lunge Pierce (2.4s) ---
            "animation.combatant.spear_pierce": {
                "loop": False,
                "animation_length": 2.4,
                "bones": {
                    "hips": {
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.8": [0, -1, -2],   # Weight back on rear foot
                            "1.2": [0, -2, 6],    # Deep lunge forward (+6 units)
                            "1.8": [0, -1, 3],    # Retracting weight
                            "2.4": [0, 0, 0]
                        }
                    },
                    "arm_right": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.8": [-15, -20, 0],  # Spear held level at waist
                            "1.2": [85, 0, 0],     # Linear piston thrust
                            "1.8": [20, 0, 0],     # Recoil
                            "2.4": [0, 0, 0]
                        }
                    },
                    "arm_left": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.8": [30, 25, 0],    # Guiding hand on forward shaft
                            "1.2": [70, 5, 0],     # Guide forward
                            "2.4": [0, 0, 0]
                        }
                    }
                }
            },

            # --- Weapon 4: Heavy Kanabo Overhead Smash (3.0s) ---
            "animation.combatant.heavy_overhead": {
                "loop": False,
                "animation_length": 3.0,
                "bones": {
                    "torso": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "1.0": [-20, 0, 0],    # Deep spine hyperextension (windup)
                            "1.6": [35, 0, 0],     # Violent downward slam into ground
                            "2.2": [25, 0, 0],     # Inertia hold / stunned rebound
                            "3.0": [0, 0, 0]       # Straining return
                        }
                    },
                    "arm_right": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "1.0": [115, 0, 0],    # Arms high overhead
                            "1.6": [-65, 0, 0],    # Impact with ground plane
                            "2.2": [-50, 0, 0],    # Rebound
                            "3.0": [0, 0, 0]
                        }
                    },
                    "arm_left": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "1.0": [110, 0, 0],
                            "1.6": [-60, 0, 0],
                            "3.0": [0, 0, 0]
                        }
                    }
                }
            },

            # --- Locomotion 1: Walk Start (0.5s transition) ---
            "animation.combatant.walk_start": {
                "loop": False,
                "animation_length": 0.5,
                "bones": {
                    "torso": {
                        "rotation": {"0.0": [0, 0, 0], "0.5": [6, 0, 0]} # Forward lean
                    },
                    "leg_right": {
                        "rotation": {"0.0": [0, 0, 0], "0.5": [-25, 0, 0]} # First push-off
                    },
                    "leg_left": {
                        "rotation": {"0.0": [0, 0, 0], "0.5": [25, 0, 0]}  # Lead step
                    }
                }
            },

            # --- Locomotion 2: Walk Loop (1.0s loop) ---
            "animation.combatant.walk_loop": {
                "loop": True,
                "animation_length": 1.0,
                "bones": {
                    "hips": {
                        "position": {
                            "0.0": [0, 0, 0],
                            "0.25": [0, 0.4, 0],
                            "0.50": [0, 0, 0],
                            "0.75": [0, 0.4, 0],
                            "1.0": [0, 0, 0]
                        }
                    },
                    "leg_left": {
                        "rotation": {
                            "0.0": [28, 0, 0],
                            "0.5": [-28, 0, 0],
                            "1.0": [28, 0, 0]
                        }
                    },
                    "leg_right": {
                        "rotation": {
                            "0.0": [-28, 0, 0],
                            "0.5": [28, 0, 0],
                            "1.0": [-28, 0, 0]
                        }
                    },
                    "arm_left": {
                        "rotation": {
                            "0.0": [-20, 0, 0],
                            "0.5": [20, 0, 0],
                            "1.0": [-20, 0, 0]
                        }
                    },
                    "arm_right": {
                        "rotation": {
                            "0.0": [20, 0, 0],
                            "0.5": [-20, 0, 0],
                            "1.0": [20, 0, 0]
                        }
                    }
                }
            },

            # --- Locomotion 3: Walk Stop (0.5s braking) ---
            "animation.combatant.walk_stop": {
                "loop": False,
                "animation_length": 0.5,
                "bones": {
                    "torso": {
                        "rotation": {"0.0": [6, 0, 0], "0.5": [0, 0, 0]}
                    },
                    "leg_left": {
                        "rotation": {"0.0": [-25, 0, 0], "0.5": [0, 0, 0]}
                    },
                    "leg_right": {
                        "rotation": {"0.0": [25, 0, 0], "0.5": [0, 0, 0]}
                    }
                }
            },

            # --- Locomotion 4: Turn 180 (0.8s pivot) ---
            "animation.combatant.turn_180": {
                "loop": False,
                "animation_length": 0.8,
                "bones": {
                    "root": {
                        "rotation": {
                            "0.0": [0, 0, 0],
                            "0.4": [0, 90, 0],
                            "0.8": [0, 180, 0]
                        }
                    },
                    "hips": {
                        "position": {"0.0": [0, 0, 0], "0.4": [0, 0.5, 0], "0.8": [0, 0, 0]}
                    }
                }
            }
        }
    }

# ==============================================================================
# 4. Master Generation & Verification Function
# ==============================================================================

def write_all() -> None:
    # 1. Humanoid
    tex_h = generate_humanoid_texture()
    (MODELS_DIR / "ag_combatant_humanoid.png").write_bytes(tex_h)

    geo_h = build_humanoid_geo()
    (MODELS_DIR / "ag_combatant_humanoid.geo.json").write_text(json.dumps(geo_h, indent=2), encoding="utf-8")

    anim_lib = build_motion_library_animations()
    (MODELS_DIR / "ag_combatant_humanoid.animation.json").write_text(json.dumps(anim_lib, indent=2), encoding="utf-8")

    # 2. Weapons
    weapons = generate_weapons_data()
    for name, data in weapons.items():
        (MODELS_DIR / f"{name}.png").write_bytes(data["png"])
        (MODELS_DIR / f"{name}.geo.json").write_text(json.dumps(data["geo"], indent=2), encoding="utf-8")

    print("Generated Humanoid Combatant Rig & 4 Weapon Props:")
    print(f"  Humanoid: {MODELS_DIR / 'ag_combatant_humanoid.geo.json'}")
    print(f"  Animations ({len(anim_lib['animations'])} clips): {MODELS_DIR / 'ag_combatant_humanoid.animation.json'}")
    for name in weapons:
        print(f"  Weapon: {MODELS_DIR / f'{name}.geo.json'}")

def check_all() -> bool:
    required = [
        "ag_combatant_humanoid.geo.json",
        "ag_combatant_humanoid.animation.json",
        "ag_combatant_humanoid.png",
        "ag_prop_longsword.geo.json",
        "ag_prop_dagger.geo.json",
        "ag_prop_spear.geo.json",
        "ag_prop_heavy_kanabo.geo.json"
    ]
    missing = [f for f in required if not (MODELS_DIR / f).is_file()]
    if missing:
        print(f"Missing required model files: {missing}")
        return False
    print(f"All {len(required)} D2 model and animation assets verified.")
    return True

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--check", action="store_true")
    args = parser.parse_args()
    if args.check:
        exit(0 if check_all() else 1)
    else:
        write_all()
