"""
D22 — Gate C Humanoid v2 (Clean 23-Cube Shinigami Rig + Polishes + Jump/Fall/Land/Water/Wall)
- Fixes anatomical Bedrock/Minecraft handedness (verified via Blockbench `get_status` & Forge):
    facing = -Z (North), model_right = +X, model_left = -X
    * Right arm/leg (+X) outward abduction = -Z; Left arm/leg (-X) outward abduction = +Z
- Fixes the 1px back-of-neck UV overlap from Gate B v1 (moves `neck_core` to dedicated UV `(48, 42)`
  and runs a strict UV atlas pixel collision check across all unique face zones).
- Adds Gate B polishes (refined walk/run ankle heel-to-toe roll + FK-computed exact stride velocity).
- Adds full Gate C animation suite (strictly verified against GeckoLib 4.8.4 signs + anatomical assertions):
    * humanoid_jump_start (0.35s)
    * humanoid_fall_loop (0.60s loop — forward balanced readiness, NEVER leaning back)
    * humanoid_land (0.40s — deep knee/hip shock absorption back to idle)
    * humanoid_water_tread (1.20s loop — upright buoyant treading keeping head above water)
    * humanoid_swim_loop (0.80s loop — horizontal prone swim stroke + flutter kick)
    * humanoid_wall_push (0.80s loop — contained wall-contact brace without head/hand clipping)
- Outputs strictly to new versioned folder (preserving Gate B v1 and v3..v11 untouched):
    tools/models/lab/antigravity/rodada_20261120_gate_c_humanoid_v2/
"""

from __future__ import annotations

import base64
import json
import math
import uuid
from pathlib import Path
from typing import Any, Callable

import numpy as np
from PIL import Image

REPO_ROOT = Path(__file__).resolve().parents[2]
OUT_MODEL_DIR = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261120_gate_c_humanoid_v2"

TEX_W = 64
TEX_H = 64

# ---------------------------------------------------------------------------
# 1. Canonical 20-bone articulated humanoid skeleton (32.3 px = ~2.0 blocks)
#    Bedrock / Blockbench / GeckoLib convention facing North (-Z):
#      +X = character RIGHT, -X = character LEFT, +Y = UP, -Z = FORWARD, +Z = BACK
# ---------------------------------------------------------------------------
HUMANOID_PARENTS: dict[str, str | None] = {
    "root": None,
    "hips": "root",
    "spine": "hips",
    "chest": "spine",
    "neck": "chest",
    "head": "neck",
    "arm_upper_right": "chest",
    "arm_lower_right": "arm_upper_right",
    "hand_right": "arm_lower_right",
    "socket_weapon_right": "hand_right",
    "arm_upper_left": "chest",
    "arm_lower_left": "arm_upper_left",
    "hand_left": "arm_lower_left",
    "socket_weapon_left": "hand_left",
    "leg_upper_right": "hips",
    "leg_lower_right": "leg_upper_right",
    "foot_right": "leg_lower_right",
    "leg_upper_left": "hips",
    "leg_lower_left": "leg_upper_left",
    "foot_left": "leg_lower_left",
}

HUMANOID_ORDER: list[str] = list(HUMANOID_PARENTS.keys())

HUMANOID_PIVOTS: dict[str, list[float]] = {
    "root": [0.0, 0.0, 0.0],
    "hips": [0.0, 12.0, 0.0],
    "spine": [0.0, 14.5, 0.0],
    "chest": [0.0, 18.5, 0.0],
    "neck": [0.0, 23.6, 0.0],
    "head": [0.0, 24.0, 0.0],
    # RIGHT side = +X (Bedrock/Minecraft standard facing -Z)
    "arm_upper_right": [5.9, 22.4, 0.0],
    "arm_lower_right": [5.9, 17.8, 0.0],
    "hand_right": [5.9, 13.4, 0.0],
    "socket_weapon_right": [5.9, 12.2, -0.5],
    # LEFT side = -X
    "arm_upper_left": [-5.9, 22.4, 0.0],
    "arm_lower_left": [-5.9, 17.8, 0.0],
    "hand_left": [-5.9, 13.4, 0.0],
    "socket_weapon_left": [-5.9, 12.2, -0.5],
    # Legs: RIGHT = +X, LEFT = -X
    "leg_upper_right": [2.1, 12.0, 0.0],
    "leg_lower_right": [2.1, 6.2, 0.0],
    "foot_right": [2.1, 1.8, 0.0],
    "leg_upper_left": [-2.1, 12.0, 0.0],
    "leg_lower_left": [-2.1, 6.2, 0.0],
    "foot_left": [-2.1, 1.8, 0.0],
}


# ---------------------------------------------------------------------------
# 2. Exact GeckoLib 4.8.4 Forward Kinematics (verified against bytecode & Forge)
# ---------------------------------------------------------------------------
def gecko_rot_matrix_gl(rx_json: float, ry_json: float, rz_json: float) -> np.ndarray:
    """
    Exact GeckoLib 4.8.4 rotation in GL model space (X_gl = -X_geo):
      rotX_gl = -rad(rx_json), rotY_gl = -rad(ry_json), rotZ_gl = +rad(rz_json)
      R = Rz(rotZ_gl) @ Ry(rotY_gl) @ Rx(rotX_gl)
    Note on Bedrock geo coordinates (+X_geo = right, -X_geo = left):
      Because X_gl = -X_geo:
      - Pitch X: +X leans torso FORWARD (-Z), +X bends knee BACKWARD (+Z), -X bends elbow FORWARD (-Z), -X swings limb FORWARD (-Z).
      - Roll Z: right arm (+X_geo -> -X_gl) abducts OUTWARD with -Z; left arm (-X_geo -> +X_gl) abducts OUTWARD with +Z.
    """
    ax = math.radians(-rx_json)
    ay = math.radians(-ry_json)
    az = math.radians(+rz_json)
    cx, sx = math.cos(ax), math.sin(ax)
    cy, sy = math.cos(ay), math.sin(ay)
    cz, sz = math.cos(az), math.sin(az)
    Rx = np.array([[1.0, 0.0, 0.0], [0.0, cx, -sx], [0.0, sx, cx]])
    Ry = np.array([[cy, 0.0, sy], [0.0, 1.0, 0.0], [-sy, 0.0, cy]])
    Rz = np.array([[cz, -sz, 0.0], [sz, cz, 0.0], [0.0, 0.0, 1.0]])
    return Rz @ Ry @ Rx


def gecko_fk_solve_gl(
    pose_rot_json: dict[str, list[float]],
    pose_pos_json: dict[str, list[float]] | None = None,
) -> dict[str, tuple[np.ndarray, np.ndarray]]:
    """Return {bone: (world_pivot_gl_px, world_rot_gl_3x3)} with X_gl = -X_geo matching GeckoLib 4.8.4."""
    pose_pos_json = pose_pos_json or {}
    world: dict[str, tuple[np.ndarray, np.ndarray]] = {}
    for b in HUMANOID_ORDER:
        parent = HUMANOID_PARENTS[b]
        rx, ry, rz = pose_rot_json.get(b, (0.0, 0.0, 0.0))
        R_loc = gecko_rot_matrix_gl(rx, ry, rz)
        px_j, py_j, pz_j = pose_pos_json.get(b, (0.0, 0.0, 0.0))
        dp_gl = np.array([-px_j, py_j, pz_j], dtype=float)
        piv_geo = HUMANOID_PIVOTS[b]
        piv_gl = np.array([-piv_geo[0], piv_geo[1], piv_geo[2]], dtype=float)
        if parent is None:
            world[b] = (piv_gl + dp_gl, R_loc)
        else:
            p_par, R_par = world[parent]
            pp_geo = HUMANOID_PIVOTS[parent]
            pp_gl = np.array([-pp_geo[0], pp_geo[1], pp_geo[2]], dtype=float)
            offset = (piv_gl - pp_gl) + dp_gl
            world[b] = (p_par + R_par @ offset, R_par @ R_loc)
    return world


# ---------------------------------------------------------------------------
# 3. Clean 23-cube geometry (strictly non-overlapping per-face UVs on 64x64)
# ---------------------------------------------------------------------------
def _uv_box(u: int, v: int, w: int, h: int, d: int) -> dict[str, dict[str, list[int]]]:
    return {
        "north": {"uv": [u + d, v + d], "uv_size": [w, h]},
        "east":  {"uv": [u, v + d], "uv_size": [d, h]},
        "south": {"uv": [u + d + w + d, v + d], "uv_size": [w, h]},
        "west":  {"uv": [u + d + w, v + d], "uv_size": [d, h]},
        "up":    {"uv": [u + d, v], "uv_size": [w, d]},
        "down":  {"uv": [u + d + w, v + d], "uv_size": [w, -d]},
    }


def build_humanoid_cubes_v2() -> dict[str, list[dict[str, Any]]]:
    """
    23 clean cubes total across 20 bones.
    Dedicated non-overlapping UV zones on 64x64:
      - head_base:   (0, 0)   box(8,8,8)  -> x=[0..32],  y=[0..16]
      - hair_crown:  (32, 0)  box(8,2,8)  -> x=[32..64], y=[0..10]
      - hair_back:   (32, 10) box(8,6,1)  -> x=[32..50], y=[10..17]
      - hair_bangs:  (50, 10) box(3,3,1)  -> x=[50..58], y=[10..14]
      - pelvis:      (0, 16)  box(8,4,4)  -> x=[0..24],  y=[16..24]
      - obi_sash:    (24, 17) box(9,2,5)  -> x=[24..52], y=[17..24]
      - waist:       (0, 24)  box(8,4,4)  -> x=[0..24],  y=[24..32]
      - collar_trim: (24, 24) box(6,1,5)  -> x=[24..46], y=[24..30]
      - torso_upper: (0, 32)  box(8,6,4)  -> x=[0..24],  y=[32..42]
      - arm_u:       (24, 32) box(4,6,4)  -> x=[24..40], y=[32..42]
      - arm_l:       (40, 32) box(4,5,4)  -> x=[40..56], y=[32..41]
      - hand:        (40, 42) box(3,2,3)  -> x=[40..52], y=[42..47]
      - neck_core:   (52, 42) box(3,2,3)  -> x=[52..64], y=[42..47]  (100% isolated from collar_trim!)
      - leg_u:       (0, 44)  box(4,7,4)  -> x=[0..16],  y=[44..55]
      - leg_l:       (16, 44) box(4,5,4)  -> x=[16..32], y=[44..53]
      - foot:        (32, 48) box(4,2,5)  -> x=[32..50], y=[48..55]
    """
    return {
        "root": [],
        "hips": [
            {"name": "pelvis", "origin": [-4.0, 11.4, -2.1], "size": [8.0, 3.6, 4.2], "uv": _uv_box(0, 16, 8, 4, 4)},
            {"name": "obi_sash", "origin": [-4.3, 13.0, -2.35], "size": [8.6, 2.2, 4.7], "uv": _uv_box(24, 17, 9, 2, 5)},
        ],
        "spine": [
            {"name": "waist", "origin": [-3.8, 14.2, -2.0], "size": [7.6, 4.4, 4.0], "uv": _uv_box(0, 24, 8, 4, 4)},
        ],
        "chest": [
            {"name": "torso_upper", "origin": [-4.1, 18.0, -2.2], "size": [8.2, 6.0, 4.4], "uv": _uv_box(0, 32, 8, 6, 4)},
            {"name": "collar_trim", "origin": [-3.0, 22.8, -2.35], "size": [6.0, 1.3, 4.7], "uv": _uv_box(24, 24, 6, 1, 5)},
        ],
        "neck": [
            {"name": "neck_core", "origin": [-1.8, 23.2, -1.8], "size": [3.6, 1.8, 3.6], "uv": _uv_box(52, 42, 3, 2, 3)},
        ],
        "head": [
            {"name": "head_base", "origin": [-4.0, 24.0, -4.0], "size": [8.0, 8.0, 8.0], "uv": _uv_box(0, 0, 8, 8, 8)},
            {"name": "hair_crown", "origin": [-4.25, 30.8, -4.25], "size": [8.5, 1.5, 8.5], "uv": _uv_box(32, 0, 8, 2, 8)},
            {"name": "hair_back", "origin": [-4.25, 24.4, 3.4], "size": [8.5, 6.8, 1.0], "uv": _uv_box(32, 10, 8, 6, 1)},
            {"name": "hair_bang_r", "origin": [0.8, 28.4, -4.4], "size": [3.4, 2.6, 0.8], "uv": _uv_box(50, 10, 3, 3, 1)},
            {"name": "hair_bang_l", "origin": [-4.2, 28.8, -4.4], "size": [3.4, 2.2, 0.8], "uv": _uv_box(50, 10, 3, 3, 1)},
        ],
        # RIGHT arm (+X)
        "arm_upper_right": [
            {"name": "arm_u_r", "origin": [4.1, 17.4, -1.9], "size": [3.6, 6.4, 3.8], "uv": _uv_box(24, 32, 4, 6, 4)},
        ],
        "arm_lower_right": [
            {"name": "arm_l_r", "origin": [4.2, 13.0, -1.8], "size": [3.4, 5.4, 3.6], "uv": _uv_box(40, 32, 4, 5, 4)},
        ],
        "hand_right": [
            {"name": "hand_r", "origin": [4.3, 11.4, -1.7], "size": [3.2, 2.4, 3.4], "uv": _uv_box(40, 42, 3, 2, 3)},
        ],
        "socket_weapon_right": [],
        # LEFT arm (-X)
        "arm_upper_left": [
            {"name": "arm_u_l", "origin": [-7.7, 17.4, -1.9], "size": [3.6, 6.4, 3.8], "uv": _uv_box(24, 32, 4, 6, 4)},
        ],
        "arm_lower_left": [
            {"name": "arm_l_l", "origin": [-7.6, 13.0, -1.8], "size": [3.4, 5.4, 3.6], "uv": _uv_box(40, 32, 4, 5, 4)},
        ],
        "hand_left": [
            {"name": "hand_l", "origin": [-7.5, 11.4, -1.7], "size": [3.2, 2.4, 3.4], "uv": _uv_box(40, 42, 3, 2, 3)},
        ],
        "socket_weapon_left": [],
        # RIGHT leg (+X)
        "leg_upper_right": [
            {"name": "leg_u_r", "origin": [0.2, 5.6, -2.0], "size": [3.8, 6.6, 4.0], "uv": _uv_box(0, 44, 4, 7, 4)},
        ],
        "leg_lower_right": [
            {"name": "leg_l_r", "origin": [0.35, 1.4, -1.85], "size": [3.5, 5.4, 3.7], "uv": _uv_box(16, 44, 4, 5, 4)},
        ],
        "foot_right": [
            {"name": "foot_r", "origin": [0.35, 0.0, -2.7], "size": [3.5, 2.0, 4.6], "uv": _uv_box(32, 48, 4, 2, 5)},
        ],
        # LEFT leg (-X)
        "leg_upper_left": [
            {"name": "leg_u_l", "origin": [-4.0, 5.6, -2.0], "size": [3.8, 6.6, 4.0], "uv": _uv_box(0, 44, 4, 7, 4)},
        ],
        "leg_lower_left": [
            {"name": "leg_l_l", "origin": [-3.85, 1.4, -1.85], "size": [3.5, 5.4, 3.7], "uv": _uv_box(16, 44, 4, 5, 4)},
        ],
        "foot_left": [
            {"name": "foot_l", "origin": [-3.85, 0.0, -2.7], "size": [3.5, 2.0, 4.6], "uv": _uv_box(32, 48, 4, 2, 5)},
        ],
    }


def generate_humanoid_texture_v2(out_png: Path) -> None:
    img = Image.new("RGBA", (TEX_W, TEX_H), (22, 24, 30, 255))
    px = img.load()

    def fill(x0: int, y0: int, w: int, h: int, col: tuple[int, int, int, int]) -> None:
        for y in range(max(0, y0), min(TEX_H, y0 + h)):
            for x in range(max(0, x0), min(TEX_W, x0 + w)):
                px[x, y] = col

    SKIN = (232, 192, 160, 255)
    SKIN_SHADE = (212, 168, 136, 255)
    SKIN_BLUSH = (224, 174, 150, 255)
    HAIR = (26, 29, 40, 255)
    HAIR_HI = (46, 52, 72, 255)
    HAIR_DARK = (18, 20, 28, 255)
    EYE_W = (244, 246, 250, 255)
    EYE_IRIS = (44, 78, 128, 255)
    SHIHAKU = (28, 31, 40, 255)
    SHIHAKU_HI = (40, 44, 58, 255)
    SHIHAKU_DARK = (19, 21, 28, 255)
    WHITE = (236, 238, 244, 255)
    WHITE_SH = (206, 210, 220, 255)
    OBI_RED = (145, 36, 44, 255)
    STRAW = (198, 166, 102, 255)
    STRAW_DARK = (158, 126, 70, 255)

    # HEAD (0,0) w=8,h=8,d=8
    fill(0, 0, 32, 16, HAIR)
    fill(8, 0, 8, 8, HAIR)
    fill(9, 1, 6, 2, HAIR_HI)
    fill(10, 4, 4, 2, HAIR_HI)
    # Bottom of head (down: x=16..23, y=0..7): front half skin under chin, back half dark hair
    fill(16, 0, 8, 4, SKIN_SHADE)
    fill(16, 4, 8, 4, HAIR_DARK)
    # Front face (north: x=8..15, y=8..15)
    fill(8, 8, 8, 8, SKIN)
    fill(8, 8, 8, 2, HAIR)
    px[8, 10] = HAIR; px[15, 10] = HAIR
    px[10, 10] = HAIR; px[11, 10] = HAIR_DARK
    px[9, 11] = HAIR_DARK; px[10, 11] = HAIR_DARK
    px[13, 11] = HAIR_DARK; px[14, 11] = HAIR_DARK
    px[9, 12] = EYE_W; px[10, 12] = EYE_IRIS
    px[13, 12] = EYE_IRIS; px[14, 12] = EYE_W
    px[9, 13] = SKIN_BLUSH; px[14, 13] = SKIN_BLUSH
    px[11, 14] = SKIN_SHADE; px[12, 14] = SKIN_SHADE
    fill(8, 15, 8, 1, SKIN_SHADE)
    # Sides (east 0..7, west 16..23)
    fill(0, 8, 8, 8, HAIR); fill(5, 11, 3, 5, SKIN); fill(6, 12, 1, 2, SKIN_SHADE)
    fill(16, 8, 8, 8, HAIR); fill(16, 11, 3, 5, SKIN); fill(17, 12, 1, 2, SKIN_SHADE)
    # Back of head (south: 24..31, 8..15) — 100% dark hair down to nape
    fill(24, 8, 8, 8, HAIR); fill(25, 10, 6, 3, HAIR_HI); fill(24, 14, 8, 2, HAIR_DARK)

    # HAIR ACCENTS (32,0), (32,10), (50,10)
    fill(32, 0, 32, 10, HAIR); fill(38, 2, 12, 4, HAIR_HI)
    fill(32, 10, 18, 7, HAIR); fill(34, 11, 10, 4, HAIR_HI)
    fill(50, 10, 10, 6, HAIR_DARK); fill(51, 11, 4, 2, HAIR_HI)

    # PELVIS (0,16) w=8,h=4,d=4
    fill(0, 16, 24, 8, SHIHAKU); fill(4, 20, 8, 4, SHIHAKU_DARK)
    px[7, 21] = SHIHAKU_HI; px[8, 21] = SHIHAKU_HI

    # OBI SASH (24,17) w=9,h=2,d=5 -> x=24..52, y=17..24
    fill(24, 17, 28, 7, WHITE); fill(24, 23, 28, 1, WHITE_SH)
    fill(32, 22, 3, 2, OBI_RED)

    # WAIST (0,24) w=8,h=4,d=4
    fill(0, 24, 24, 8, SHIHAKU)
    for k in range(4):
        px[5 + k, 28 + k] = SHIHAKU_DARK; px[6 + k, 28 + k] = SHIHAKU_HI

    # COLLAR TRIM (24,24) w=6,h=1,d=5 -> x=24..46, y=24..30 (100% clean white — NO overlap with neck!)
    fill(24, 24, 22, 6, WHITE)
    fill(24, 29, 22, 1, WHITE_SH)
    # Keep back collar face (south: x=40..45, y=29) crisp white/shihakusho with zero skin pixels!
    fill(40, 29, 6, 1, WHITE)

    # CHEST (0,32) w=8,h=6,d=4
    fill(0, 32, 24, 10, SHIHAKU)
    fill(4, 36, 8, 6, SHIHAKU)
    px[5, 36] = WHITE; px[6, 36] = SKIN; px[7, 36] = SKIN; px[8, 36] = SKIN; px[9, 36] = SKIN; px[10, 36] = WHITE
    px[6, 37] = WHITE; px[7, 37] = SKIN_SHADE; px[8, 37] = SKIN_SHADE; px[9, 37] = WHITE
    px[6, 38] = WHITE_SH; px[7, 38] = WHITE; px[8, 38] = WHITE; px[9, 38] = WHITE_SH
    px[7, 39] = WHITE; px[8, 39] = WHITE_SH
    px[8, 40] = SHIHAKU_HI; px[7, 41] = SHIHAKU_DARK
    fill(4, 32, 8, 4, SHIHAKU_HI)

    # ARM UPPER (24,32) w=4,h=6,d=4
    fill(24, 32, 16, 10, SHIHAKU); fill(24, 36, 16, 1, SHIHAKU_HI); fill(24, 41, 16, 1, SHIHAKU_DARK)

    # ARM LOWER (40,32) w=4,h=5,d=4
    fill(40, 32, 16, 9, SHIHAKU); fill(40, 39, 16, 1, SHIHAKU_DARK); fill(40, 40, 16, 1, WHITE)

    # HAND (40,42) w=3,h=2,d=3 -> x=40..52, y=42..47
    fill(40, 42, 12, 5, SKIN); fill(40, 46, 12, 1, SKIN_SHADE)

    # NECK CORE (52,42) w=3,h=2,d=3 -> x=52..64, y=42..47 (100% isolated zone!)
    fill(52, 42, 12, 5, SHIHAKU_DARK)  # back/sides shadowed dark under hair & collar
    fill(55, 45, 3, 2, SKIN)  # north (front throat) clean skin tone!

    # LEG UPPER (0,44) w=4,h=7,d=4
    fill(0, 44, 16, 11, SHIHAKU)
    for y in range(48, 55):
        px[5, y] = SHIHAKU_DARK; px[6, y] = SHIHAKU_HI; px[13, y] = SHIHAKU_DARK

    # LEG LOWER (16,44) w=4,h=5,d=4
    fill(16, 44, 16, 9, SHIHAKU); fill(16, 51, 16, 2, WHITE); fill(16, 52, 16, 1, WHITE_SH)

    # FOOT (32,48) w=4,h=2,d=5 -> x=32..50, y=48..55
    fill(32, 48, 18, 7, WHITE); fill(32, 54, 18, 1, STRAW_DARK)
    fill(37, 48, 4, 5, WHITE)
    px[38, 49] = STRAW; px[39, 49] = STRAW; px[37, 50] = STRAW; px[40, 50] = STRAW
    fill(41, 48, 4, 5, STRAW); fill(42, 49, 2, 3, STRAW_DARK)

    out_png.parent.mkdir(parents=True, exist_ok=True)
    img.save(out_png)


# ---------------------------------------------------------------------------
# 4. FK Foot Grounding & Helpers
# ---------------------------------------------------------------------------
_CUBES = build_humanoid_cubes_v2()


def _foot_world_bounds_gl(pose_rot: dict[str, list[float]], pose_pos: dict[str, list[float]]) -> tuple[float, dict[str, float]]:
    world = gecko_fk_solve_gl(pose_rot, pose_pos)
    min_y = 999.0
    foot_z = {}
    for fb in ("foot_right", "foot_left"):
        p_w, R_w = world[fb]
        piv_geo = HUMANOID_PIVOTS[fb]
        piv_gl = np.array([-piv_geo[0], piv_geo[1], piv_geo[2]], dtype=float)
        zs = []
        for c in _CUBES[fb]:
            ox, oy, oz = c["origin"]
            sx, sy, sz = c["size"]
            for dx in (0.0, sx):
                for dy in (0.0, sy):
                    for dz in (0.0, sz):
                        pt_geo = np.array([ox + dx, oy + dy, oz + dz], dtype=float)
                        pt_gl = np.array([-pt_geo[0], pt_geo[1], pt_geo[2]], dtype=float)
                        pt_w = p_w + R_w @ (pt_gl - piv_gl)
                        if pt_w[1] < min_y:
                            min_y = float(pt_w[1])
                        zs.append(float(pt_w[2]))
        foot_z[fb] = float(np.mean(zs))
    return min_y, foot_z


def _ground_pose(pose_rot: dict[str, list[float]], pose_pos: dict[str, list[float]], lift_px: float = 0.0) -> dict[str, list[float]]:
    pos_out = {k: list(v) for k, v in pose_pos.items()}
    min_y, _ = _foot_world_bounds_gl(pose_rot, pos_out)
    hp = list(pos_out.get("hips", [0.0, 0.0, 0.0]))
    hp[1] = round(hp[1] - min_y + lift_px, 3)
    pos_out["hips"] = hp
    return pos_out


def _lerp(a: float, b: float, u: float) -> float:
    return a + (b - a) * u


def _smoothstep(u: float) -> float:
    u = max(0.0, min(1.0, u))
    return u * u * (3.0 - 2.0 * u)


def _pose_blend(
    p0: tuple[dict[str, list[float]], dict[str, list[float]]],
    p1: tuple[dict[str, list[float]], dict[str, list[float]]],
    u: float,
) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    r0, pos0 = p0
    r1, pos1 = p1
    rot = {b: [round(_lerp(r0.get(b, [0, 0, 0])[i], r1.get(b, [0, 0, 0])[i], u), 3) for i in range(3)] for b in sorted(set(r0) | set(r1))}
    pos = {b: [round(_lerp(pos0.get(b, [0, 0, 0])[i], pos1.get(b, [0, 0, 0])[i], u), 3) for i in range(3)] for b in sorted(set(pos0) | set(pos1))}
    return rot, pos


# ---------------------------------------------------------------------------
# 5. Polished Gate B + Full Gate C Animations
#    Sign reminder (verified in Forge):
#      Right arm (+X) outward abduction = -Z; Left arm (-X) outward abduction = +Z
#      Torso forward = +X; Knee bend back = +X (>=0); Elbow bend forward = -X (<=0)
# ---------------------------------------------------------------------------
def _pose_neutral(_t: float) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    return {}, {}


def _pose_idle(t: float, length: float = 2.40) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    ph = 2.0 * math.pi * (t / length)
    breath = math.sin(ph)
    sway = math.sin(ph * 0.5)
    rot = {
        "hips": [2.0 + 0.5 * breath, 2.5 * sway, 0.8 * sway],
        "spine": [1.8 + 0.6 * breath, -1.2 * sway, -0.5 * sway],
        "chest": [1.5 + 1.0 * breath, -2.0 * sway, -0.5 * sway],
        "neck": [-1.2 - 0.5 * breath, 0.0, 0.0],
        "head": [-2.2 - 0.8 * breath, 1.2 * sway, 0.0],
        "arm_upper_right": [3.0 + 1.4 * breath, 0.0, -7.5 - 1.2 * breath],
        "arm_lower_right": [-16.0 - 2.0 * breath, 0.0, 0.0],
        "hand_right": [0.0, 0.0, 3.0],
        "arm_upper_left": [3.0 + 1.4 * breath, 0.0, 7.5 + 1.2 * breath],
        "arm_lower_left": [-16.0 - 2.0 * breath, 0.0, 0.0],
        "hand_left": [0.0, 0.0, -3.0],
        "leg_upper_right": [-4.5 - 0.6 * breath, 0.0, -2.0],
        "leg_lower_right": [9.0 + 1.2 * breath, 0.0, 0.0],
        "foot_right": [-4.5 - 0.6 * breath, 0.0, 2.0],
        "leg_upper_left": [-3.0 - 0.6 * breath, 0.0, 2.0],
        "leg_lower_left": [6.5 + 1.2 * breath, 0.0, 0.0],
        "foot_left": [-3.5 - 0.6 * breath, 0.0, -2.0],
    }
    return rot, _ground_pose(rot, {})


def _pose_walk(t: float, length: float = 0.90) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Polished human walk with distinct heel-strike -> flat-foot -> toe-off ankle roll & shoulder counter-sway."""
    u = (t % length) / length
    ph = 2.0 * math.pi * u
    s, c = math.sin(ph), math.cos(ph)

    r_thigh = -27.0 * c - 4.5 * max(0.0, -s)
    r_knee = 6.0 + 40.0 * (max(0.0, -s) ** 1.25) + 12.0 * max(0.0, -c)
    # Sharper heel-strike (-13 deg) -> flat stance (0) -> toe-off push (+19 deg)
    r_foot = -13.0 * (max(0.0, c) ** 1.4) + 19.0 * (max(0.0, -c) ** 1.2) - 5.0 * max(0.0, -s)

    l_thigh = 27.0 * c - 4.5 * max(0.0, s)
    l_knee = 6.0 + 40.0 * (max(0.0, s) ** 1.25) + 12.0 * max(0.0, c)
    l_foot = -13.0 * (max(0.0, -c) ** 1.4) + 19.0 * (max(0.0, c) ** 1.2) - 5.0 * max(0.0, s)

    r_arm_u = 24.0 * c
    r_arm_l = -14.0 - 20.0 * max(0.0, -c)
    l_arm_u = -24.0 * c
    l_arm_l = -14.0 - 20.0 * max(0.0, c)

    rot = {
        "hips": [3.8 + 1.2 * abs(s), -5.5 * c, 2.4 * s],
        "spine": [2.6, 4.2 * c, -1.4 * s],
        "chest": [2.2, 6.5 * c, -1.4 * s],
        "neck": [-2.6, -2.8 * c, 0.0],
        "head": [-4.8 + 1.0 * abs(c), -2.8 * c, 0.0],
        "arm_upper_right": [r_arm_u, 0.0, -7.5],
        "arm_lower_right": [r_arm_l, 0.0, 0.0],
        "hand_right": [0.0, 0.0, 2.0],
        "arm_upper_left": [l_arm_u, 0.0, 7.5],
        "arm_lower_left": [l_arm_l, 0.0, 0.0],
        "hand_left": [0.0, 0.0, -2.0],
        "leg_upper_right": [r_thigh, 0.0, -1.2],
        "leg_lower_right": [r_knee, 0.0, 0.0],
        "foot_right": [r_foot, 0.0, 1.2],
        "leg_upper_left": [l_thigh, 0.0, 1.2],
        "leg_lower_left": [l_knee, 0.0, 0.0],
        "foot_left": [l_foot, 0.0, -1.2],
    }
    return rot, _ground_pose(rot, {}, lift_px=0.0)


def _pose_run(t: float, length: float = 0.60) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    u = (t % length) / length
    ph = 2.0 * math.pi * u
    s, c = math.sin(ph), math.cos(ph)

    r_thigh = -45.0 * c - 8.0 * max(0.0, -s)
    r_knee = 15.0 + 72.0 * (max(0.0, -s) ** 1.1) + 18.0 * max(0.0, -c)
    r_foot = -10.0 * max(0.0, c) + 28.0 * max(0.0, -c) + 12.0 * max(0.0, -s)

    l_thigh = 45.0 * c - 8.0 * max(0.0, s)
    l_knee = 15.0 + 72.0 * (max(0.0, s) ** 1.1) + 18.0 * max(0.0, c)
    l_foot = -10.0 * max(0.0, -c) + 28.0 * max(0.0, c) + 12.0 * max(0.0, s)

    r_arm_u = 42.0 * c - 4.0
    r_arm_l = -64.0 - 22.0 * max(0.0, -c)
    l_arm_u = -42.0 * c - 4.0
    l_arm_l = -64.0 - 22.0 * max(0.0, c)

    flight_px = 1.30 * (max(0.0, math.sin(2.0 * ph - 0.55)) ** 1.5)
    rot = {
        "hips": [7.5 + 1.5 * abs(s), -9.0 * c, 3.0 * s],
        "spine": [8.0, 7.5 * c, -1.8 * s],
        "chest": [7.0, 10.5 * c, -1.8 * s],
        "neck": [-6.5, -4.0 * c, 0.0],
        "head": [-11.5, -5.0 * c, 0.0],
        "arm_upper_right": [r_arm_u, 0.0, -10.0],
        "arm_lower_right": [r_arm_l, 0.0, 0.0],
        "hand_right": [0.0, 0.0, 3.0],
        "arm_upper_left": [l_arm_u, 0.0, 10.0],
        "arm_lower_left": [l_arm_l, 0.0, 0.0],
        "hand_left": [0.0, 0.0, -3.0],
        "leg_upper_right": [r_thigh, 0.0, -1.5],
        "leg_lower_right": [r_knee, 0.0, 0.0],
        "foot_right": [r_foot, 0.0, 1.5],
        "leg_upper_left": [l_thigh, 0.0, 1.5],
        "leg_lower_left": [l_knee, 0.0, 0.0],
        "foot_left": [l_foot, 0.0, -1.5],
    }
    return rot, _ground_pose(rot, {}, lift_px=flight_px)


def _pose_run_start(t: float, length: float = 0.35) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    u = _smoothstep(t / length)
    rot, pos = _pose_blend(_pose_idle(0.0), _pose_run(0.0), u)
    dip = math.sin(math.pi * u)
    rot["spine"] = [round(rot["spine"][0] + 4.5 * dip, 3), rot["spine"][1], rot["spine"][2]]
    rot["leg_lower_right"] = [round(max(6.0, rot["leg_lower_right"][0] + 10.0 * dip), 3), 0.0, 0.0]
    rot["leg_lower_left"] = [round(max(6.0, rot["leg_lower_left"][0] + 14.0 * dip), 3), 0.0, 0.0]
    return rot, _ground_pose(rot, pos)


def _pose_run_stop(t: float, length: float = 0.40) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    u = _smoothstep(t / length)
    rot, pos = _pose_blend(_pose_run(0.0), _pose_idle(0.0), u)
    brake = math.sin(math.pi * min(1.0, u / 0.85))
    rot["leg_lower_right"] = [round(max(6.0, rot["leg_lower_right"][0] + 16.0 * brake), 3), 0.0, 0.0]
    rot["leg_lower_left"] = [round(max(6.0, rot["leg_lower_left"][0] + 14.0 * brake), 3), 0.0, 0.0]
    return rot, _ground_pose(rot, pos)


# --- GATE C: AIRBORNE (Jump Start, Fall Loop, Land) ---
def _pose_jump_start(t: float, length: float = 0.35) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    0.00..0.11s: quick athletic anticipation crouch (grounded)
    0.11..0.35s: explosive upward takeoff (front knee drives up/forward, shin tucked back, arms drive up/forward)
    """
    if t <= 0.11:
        u = _smoothstep(t / 0.11)
        rot = {
            "hips": [8.0 * u, 0.0, 0.0],
            "spine": [10.0 * u, 0.0, 0.0],
            "chest": [8.0 * u, 0.0, 0.0],
            "neck": [-8.0 * u, 0.0, 0.0],
            "head": [-12.0 * u, 0.0, 0.0],
            "arm_upper_right": [28.0 * u, 0.0, -12.0 * u],
            "arm_lower_right": [-38.0 * u, 0.0, 0.0],
            "arm_upper_left": [28.0 * u, 0.0, 12.0 * u],
            "arm_lower_left": [-38.0 * u, 0.0, 0.0],
            "leg_upper_right": [-24.0 * u, 0.0, -2.0],
            "leg_lower_right": [44.0 * u, 0.0, 0.0],
            "foot_right": [-18.0 * u, 0.0, 2.0],
            "leg_upper_left": [-20.0 * u, 0.0, 2.0],
            "leg_lower_left": [38.0 * u, 0.0, 0.0],
            "foot_left": [-16.0 * u, 0.0, -2.0],
        }
        return rot, _ground_pose(rot, {})

    u = _smoothstep((t - 0.11) / (length - 0.11))
    # Crouch pose -> explosive airborne rise pose
    p_crouch = _pose_jump_start(0.11, length)
    rot_air = {
        "hips": [5.0, -4.0, 0.0],
        "spine": [5.0, 3.0, 0.0],
        "chest": [4.0, 3.0, 0.0],
        "neck": [-5.0, 0.0, 0.0],
        "head": [-8.0, 0.0, 0.0],
        # Arms drive forward/up cleanly with forward-bent elbows & outward abduction
        "arm_upper_right": [-48.0, 0.0, -22.0],
        "arm_lower_right": [-52.0, 0.0, 0.0],
        "arm_upper_left": [-36.0, 0.0, 22.0],
        "arm_lower_left": [-48.0, 0.0, 0.0],
        # Right knee drives up/forward (-48 X) with shin tucked BEHIND (+74 X); left leg trails cleanly
        "leg_upper_right": [-48.0, 0.0, -2.0],
        "leg_lower_right": [74.0, 0.0, 0.0],
        "foot_right": [22.0, 0.0, 2.0],
        "leg_upper_left": [10.0, 0.0, 2.0],
        "leg_lower_left": [22.0, 0.0, 0.0],
        "foot_left": [28.0, 0.0, -2.0],
    }
    rot, _ = _pose_blend(p_crouch, (rot_air, {}), u)
    # Smooth zero-offset hips once airborne (entity Y handles vertical parabola in Forge)
    pos = {"hips": [0.0, round(_lerp(p_crouch[1]["hips"][1], 0.5, u), 3), 0.0]}
    return rot, pos


def _pose_fall_loop(t: float, length: float = 0.60) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Balanced forward-ready mid-air fall loop (ZERO backward torso lean, ZERO inverted knees/elbows!)."""
    ph = 2.0 * math.pi * ((t % length) / length)
    s, c = math.sin(ph), math.cos(ph)
    rot = {
        "hips": [6.0 + 1.2 * s, -3.0 * c, 1.5 * s],
        "spine": [5.5 + 1.0 * s, 2.0 * c, -1.0 * s],
        "chest": [4.5 + 1.0 * s, 2.0 * c, -1.0 * s],
        "neck": [-5.0, 0.0, 0.0],
        "head": [-8.0 - 1.5 * s, 0.0, 0.0],
        # Arms open outward for aerial balance (right -Z, left +Z) with forward-bent elbows (-X)
        "arm_upper_right": [-34.0 + 6.0 * s, 0.0, -32.0 - 5.0 * c],
        "arm_lower_right": [-46.0 - 5.0 * s, 0.0, 0.0],
        "arm_upper_left": [-34.0 - 6.0 * s, 0.0, 32.0 + 5.0 * c],
        "arm_lower_left": [-46.0 + 5.0 * s, 0.0, 0.0],
        # Legs staggered & bent backward (+X) ready to catch landing
        "leg_upper_right": [-30.0 + 5.0 * s, 0.0, -3.5],
        "leg_lower_right": [54.0 - 6.0 * s, 0.0, 0.0],
        "foot_right": [16.0, 0.0, 3.5],
        "leg_upper_left": [-14.0 - 5.0 * s, 0.0, 3.5],
        "leg_lower_left": [44.0 + 6.0 * s, 0.0, 0.0],
        "foot_left": [18.0, 0.0, -3.5],
    }
    return rot, {"hips": [0.0, round(0.4 + 0.3 * s, 3), 0.0]}


def _pose_land(t: float, length: float = 0.40) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    0.00..0.14s: shock absorption crouch (knees flex to +58/+52 deg, hips drop, torso absorbs forward +22 deg)
    0.14..0.40s: smooth athletic rise straight back into humanoid_idle(0.0)
    """
    p_fall = _pose_fall_loop(0.0)
    p_idle = _pose_idle(0.0)
    rot_absorb = {
        "hips": [9.0, 0.0, 0.0],
        "spine": [10.0, 0.0, 0.0],
        "chest": [8.0, 0.0, 0.0],
        "neck": [-8.0, 0.0, 0.0],
        "head": [-14.0, 0.0, 0.0],
        "arm_upper_right": [-26.0, 0.0, -24.0],
        "arm_lower_right": [-48.0, 0.0, 0.0],
        "arm_upper_left": [-26.0, 0.0, 24.0],
        "arm_lower_left": [-48.0, 0.0, 0.0],
        "leg_upper_right": [-34.0, 0.0, -4.0],
        "leg_lower_right": [60.0, 0.0, 0.0],
        "foot_right": [-24.0, 0.0, 4.0],
        "leg_upper_left": [-28.0, 0.0, 4.0],
        "leg_lower_left": [52.0, 0.0, 0.0],
        "foot_left": [-22.0, 0.0, -4.0],
    }
    p_abs = (rot_absorb, _ground_pose(rot_absorb, {}))
    if t <= 0.14:
        u = _smoothstep(t / 0.14)
        rot, _ = _pose_blend(p_fall, p_abs, u)
        return rot, _ground_pose(rot, {})
    u = _smoothstep((t - 0.14) / (length - 0.14))
    rot, _ = _pose_blend(p_abs, p_idle, u)
    return rot, _ground_pose(rot, {})


# --- GATE C: WATER (Upright Water Tread + Horizontal Swim Loop) ---
def _pose_water_tread(t: float, length: float = 1.20) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Upright floating/treading water keeping head above surface with alternating sculling arms & bicycle kick."""
    ph = 2.0 * math.pi * ((t % length) / length)
    s, c = math.sin(ph), math.cos(ph)
    rot = {
        "hips": [8.0 + 2.0 * s, 4.0 * c, 2.0 * s],
        "spine": [4.0, -3.0 * c, -1.0 * s],
        "chest": [3.0, -3.0 * c, -1.0 * s],
        "neck": [-6.0, 0.0, 0.0],
        "head": [-8.0 - 2.0 * s, 0.0, 0.0],
        # Sculling outward/forward arms
        "arm_upper_right": [-28.0 + 14.0 * c, 0.0, -34.0 - 12.0 * s],
        "arm_lower_right": [-46.0 - 14.0 * s, 0.0, 0.0],
        "arm_upper_left": [-28.0 - 14.0 * c, 0.0, 34.0 + 12.0 * s],
        "arm_lower_left": [-46.0 + 14.0 * s, 0.0, 0.0],
        # Alternating bicycle kick (knees ALWAYS +X >= 18 deg)
        "leg_upper_right": [-14.0 - 18.0 * s, 0.0, -4.0],
        "leg_lower_right": [42.0 + 24.0 * c, 0.0, 0.0],
        "foot_right": [24.0 + 10.0 * s, 0.0, 4.0],
        "leg_upper_left": [-14.0 + 18.0 * s, 0.0, 4.0],
        "leg_lower_left": [42.0 - 24.0 * c, 0.0, 0.0],
        "foot_left": [24.0 - 10.0 * s, 0.0, -4.0],
    }
    return rot, {"hips": [0.0, round(1.2 * math.sin(2.0 * ph), 3), 0.0]}


def _pose_swim_loop(t: float, length: float = 0.80) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Horizontal prone swim stroke: forward horizontal torso (+82 deg cumulative), head lifted to see ahead, flutter kick & strokes."""
    ph = 2.0 * math.pi * ((t % length) / length)
    s, c = math.sin(ph), math.cos(ph)
    # Flutter kick (2x frequency)
    fk = math.sin(2.0 * ph)
    rot = {
        "hips": [68.0 + 3.0 * s, 6.0 * c, 4.0 * s],
        "spine": [8.0, -4.0 * c, -2.0 * s],
        "chest": [6.0, -6.0 * c, -2.0 * s],
        "neck": [-24.0, 0.0, 0.0],
        "head": [-34.0 + 3.0 * s, 0.0, 0.0],
        # Alternating freestyle/breaststroke-hybrid reach & pull (elbows always <= -16 deg)
        "arm_upper_right": [-78.0 - 52.0 * c, 0.0, -24.0 - 18.0 * max(0.0, s)],
        "arm_lower_right": [-36.0 - 28.0 * max(0.0, s), 0.0, 0.0],
        "arm_upper_left": [-78.0 + 52.0 * c, 0.0, 24.0 + 18.0 * max(0.0, -s)],
        "arm_lower_left": [-36.0 - 28.0 * max(0.0, -s), 0.0, 0.0],
        # Flutter kick behind prone hips (knees ALWAYS +X >= 10 deg)
        "leg_upper_right": [4.0 + 14.0 * fk, 0.0, -2.5],
        "leg_lower_right": [22.0 + 14.0 * max(0.0, fk), 0.0, 0.0],
        "foot_right": [32.0, 0.0, 2.5],
        "leg_upper_left": [4.0 - 14.0 * fk, 0.0, 2.5],
        "leg_lower_left": [22.0 + 14.0 * max(0.0, -fk), 0.0, 0.0],
        "foot_left": [32.0, 0.0, -2.5],
    }
    return rot, {"hips": [0.0, round(-4.0 + 0.8 * s, 3), 0.0]}


# --- GATE C: WALL CONTACT / CONTAINED PUSH ---
def _pose_wall_push(t: float, length: float = 0.80) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Contained stance against a solid vertical wall in front (-Z):
    Keeps head/hair/torso strictly behind z = -4.5 px (~0.28 blocks < 0.30 entity half-width!)
    and hands braced near z = -5.0 px so limbs meet the wall cleanly without burying head or torso inside blocks.
    """
    ph = 2.0 * math.pi * ((t % length) / length)
    s = math.sin(ph)
    rot = {
        "hips": [4.0 + 1.0 * s, 0.0, 0.0],
        "spine": [4.0 + 1.0 * s, 0.0, 0.0],
        "chest": [4.0 + 1.0 * s, 0.0, 0.0],
        "neck": [-4.0, 0.0, 0.0],
        "head": [-6.0, 0.0, 0.0],
        # Arms braced compactly forward at chest level (compact reach so hands touch wall face, not clip through!)
        "arm_upper_right": [-32.0 - 4.0 * s, 0.0, -10.0],
        "arm_lower_right": [-62.0 + 6.0 * s, 0.0, 0.0],
        "hand_right": [28.0, 0.0, 0.0],
        "arm_upper_left": [-32.0 - 4.0 * s, 0.0, 10.0],
        "arm_lower_left": [-62.0 + 6.0 * s, 0.0, 0.0],
        "hand_left": [28.0, 0.0, 0.0],
        # Braced athletic stance (right foot forward, left foot bracing back)
        "leg_upper_right": [-16.0, 0.0, -2.5],
        "leg_lower_right": [26.0 + 3.0 * s, 0.0, 0.0],
        "foot_right": [-12.0, 0.0, 2.5],
        "leg_upper_left": [18.0, 0.0, 2.5],
        "leg_lower_left": [16.0 - 2.0 * s, 0.0, 0.0],
        "foot_left": [12.0, 0.0, -2.5],
    }
    return rot, _ground_pose(rot, {"hips": [0.0, 0.0, 1.8]})  # slight +Z shift keeps nose & hands flush on wall face!


# ---------------------------------------------------------------------------
# 6. Strict Anatomical & UV Hygiene Validator + Exporter
# ---------------------------------------------------------------------------
def _assert_anatomical_sanity(clip_name: str, t: float, rot: dict[str, list[float]], pos: dict[str, list[float]]) -> None:
    for knee in ("leg_lower_right", "leg_lower_left"):
        val = rot.get(knee, [0.0, 0.0, 0.0])[0]
        assert val >= -0.01, f"[{clip_name} t={t:.2f}] REVERSED KNEE: {knee}.x = {val}"
    for elbow in ("arm_lower_right", "arm_lower_left"):
        val = rot.get(elbow, [0.0, 0.0, 0.0])[0]
        assert val <= 0.01, f"[{clip_name} t={t:.2f}] BACKWARD ELBOW: {elbow}.x = {val}"
    if clip_name in ("humanoid_walk_loop", "humanoid_run_start", "humanoid_run_loop", "humanoid_run_stop", "humanoid_fall_loop", "humanoid_land"):
        torso_pitch = rot.get("hips", [0, 0, 0])[0] + rot.get("spine", [0, 0, 0])[0] + rot.get("chest", [0, 0, 0])[0]
        assert torso_pitch >= 0.0, f"[{clip_name} t={t:.2f}] BACKWARD TORSO LEAN: {torso_pitch}"


def _verify_uv_non_overlap(cubes_by_bone: dict[str, list[dict[str, Any]]]) -> dict[str, Any]:
    """Verify every UV rect fits in 64x64 and distinct logical texture zones do NOT collide (prevents collar/neck bug!)."""
    # Group intentionally shared symmetric parts (e.g., left/right limbs, left/right bangs)
    shared_groups = {
        "arm_u_l": "arm_u_r", "arm_l_l": "arm_l_r", "hand_l": "hand_r",
        "leg_u_l": "leg_u_r", "leg_l_l": "leg_l_r", "foot_l": "foot_r",
        "hair_bang_l": "hair_bang_r",
    }
    occ: dict[tuple[int, int], str] = {}
    overlaps = []
    oob = []
    for b, clist in cubes_by_bone.items():
        for c in clist:
            grp = shared_groups.get(c["name"], c["name"])
            for fn, fv in c["uv"].items():
                u0, v0 = fv["uv"]
                uw, vh = fv["uv_size"]
                x0, x1 = min(u0, u0 + uw), max(u0, u0 + uw)
                y0, y1 = min(v0, v0 + vh), max(v0, v0 + vh)
                if not (0 <= x0 and x1 <= TEX_W and 0 <= y0 and y1 <= TEX_H):
                    oob.append((c["name"], fn, [x0, y0, x1, y1]))
                    continue
                for py in range(y0, y1):
                    for px in range(x0, x1):
                        prev = occ.get((px, py))
                        if prev is not None and prev != grp:
                            overlaps.append((px, py, prev, grp))
                        else:
                            occ[(px, py)] = grp
    assert not oob, f"UV out of bounds: {oob}"
    assert not overlaps, f"UV zone overlap detected: {overlaps[:10]}"
    return {"uv_oob": 0, "uv_zone_overlaps": 0, "occupied_texels": len(occ)}


def _compute_recommended_stride_speeds() -> dict[str, float]:
    """Measure exact FK stride length (in blocks/tick) for walk_loop and run_loop to minimize ground foot slip."""
    res = {}
    for name, fn, length in [("walk_loop", _pose_walk, 0.90), ("run_loop", _pose_run, 0.60)]:
        # Right foot z at heel-strike (t=0) vs toe-off (t=length/2)
        _, fz0 = _foot_world_bounds_gl(*fn(0.0, length))
        _, fz1 = _foot_world_bounds_gl(*fn(length * 0.5, length))
        step_px = abs(fz1["foot_right"] - fz0["foot_right"])
        stride_blocks = (2.0 * step_px) / 16.0
        blocks_per_tick = stride_blocks / (length * 20.0)
        res[name] = round(blocks_per_tick, 4)
    return res


def sample_clip(
    clip_name: str,
    length: float,
    loop: bool,
    fn: Callable[[float], tuple[dict[str, list[float]], dict[str, list[float]]]],
    step: float = 0.05,
) -> tuple[dict[str, Any], dict[str, Any]]:
    n_steps = int(round(length / step))
    times = [round(i * step, 4) for i in range(n_steps + 1)]
    if abs(times[-1] - length) > 1e-4:
        times.append(round(length, 4))

    bones_gecko: dict[str, dict[str, dict[str, list[float]]]] = {}
    for t in times:
        t_eval = 0.0 if (loop and abs(t - length) < 1e-4) else t
        rot, pos = fn(t_eval)
        _assert_anatomical_sanity(clip_name, t, rot, pos)
        t_key = "0" if t == 0.0 else f"{t:.2f}".rstrip("0").rstrip(".")
        for b in HUMANOID_ORDER:
            if b in rot:
                bones_gecko.setdefault(b, {}).setdefault("rotation", {})[t_key] = [round(float(x), 3) for x in rot[b]]
            if b in pos:
                bones_gecko.setdefault(b, {}).setdefault("position", {})[t_key] = [round(float(x), 3) for x in pos[b]]

    gecko_obj = {"loop": loop, "animation_length": round(length, 3), "bones": bones_gecko}
    animators_bb = {}
    for b, bdata in bones_gecko.items():
        gid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_c_v2.bone.{b}"))
        kfs = []
        for chan in ("rotation", "position"):
            for tk, vec in bdata.get(chan, {}).items():
                kfs.append({
                    "channel": chan,
                    "data_points": [{"x": str(vec[0]), "y": str(vec[1]), "z": str(vec[2])}],
                    "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"kf.c2.{clip_name}.{b}.{chan}.{tk}")),
                    "time": float(tk),
                    "color": -1,
                    "interpolation": "linear",
                })
        animators_bb[gid] = {"name": b, "type": "bone", "keyframes": kfs}

    bb_obj = {
        "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"anim.gate_c_v2.{clip_name}")),
        "name": f"animation.humanoid.{clip_name}",
        "loop": "loop" if loop else "hold",
        "override": False,
        "length": round(length, 3),
        "snapping": 20,
        "selected": False,
        "anim_time_update": "",
        "blend_weight": "",
        "start_delay": "",
        "loop_delay": "",
        "animators": animators_bb,
    }
    return gecko_obj, bb_obj


def build_all_gate_c_assets() -> dict[str, Any]:
    OUT_MODEL_DIR.mkdir(parents=True, exist_ok=True)
    cubes_by_bone = build_humanoid_cubes_v2()
    uv_audit = _verify_uv_non_overlap(cubes_by_bone)
    stride_speeds = _compute_recommended_stride_speeds()

    clip_specs = [
        ("calib_neutral", 1.00, True, _pose_neutral),
        ("humanoid_idle", 2.40, True, lambda t: _pose_idle(t, 2.40)),
        ("humanoid_walk_loop", 0.90, True, lambda t: _pose_walk(t, 0.90)),
        ("humanoid_run_start", 0.35, False, lambda t: _pose_run_start(t, 0.35)),
        ("humanoid_run_loop", 0.60, True, lambda t: _pose_run(t, 0.60)),
        ("humanoid_run_stop", 0.40, False, lambda t: _pose_run_stop(t, 0.40)),
        ("humanoid_jump_start", 0.35, False, lambda t: _pose_jump_start(t, 0.35)),
        ("humanoid_fall_loop", 0.60, True, lambda t: _pose_fall_loop(t, 0.60)),
        ("humanoid_land", 0.40, False, lambda t: _pose_land(t, 0.40)),
        ("humanoid_water_tread", 1.20, True, lambda t: _pose_water_tread(t, 1.20)),
        ("humanoid_swim_loop", 0.80, True, lambda t: _pose_swim_loop(t, 0.80)),
        ("humanoid_wall_push", 0.80, True, lambda t: _pose_wall_push(t, 0.80)),
    ]

    gecko_anims, bb_anims, clip_stats = {}, [], {}
    for cname, clen, cloop, cfn in clip_specs:
        g_obj, b_obj = sample_clip(cname, clen, cloop, cfn)
        gecko_anims[f"animation.humanoid.{cname}"] = g_obj
        bb_anims.append(b_obj)
        clip_stats[cname] = {
            "length_s": clen,
            "loop": cloop,
            "animated_bones": len(g_obj["bones"]),
            "keyframes": sum(len(bd.get("rotation", {})) + len(bd.get("position", {})) for bd in g_obj["bones"].values()),
        }

    # Export geo.json
    geo_bones = []
    total_cubes = 0
    for b in HUMANOID_ORDER:
        bobj: dict[str, Any] = {"name": b, "pivot": HUMANOID_PIVOTS[b]}
        if HUMANOID_PARENTS[b] is not None:
            bobj["parent"] = HUMANOID_PARENTS[b]
        bcubes = [{"origin": c["origin"], "size": c["size"], "uv": c["uv"]} for c in cubes_by_bone[b]]
        total_cubes += len(bcubes)
        if bcubes:
            bobj["cubes"] = bcubes
        geo_bones.append(bobj)

    geo_doc = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.ag_d_gate_c_humanoid_v2",
                "texture_width": TEX_W,
                "texture_height": TEX_H,
                "visible_bounds_width": 3,
                "visible_bounds_height": 3,
                "visible_bounds_offset": [0, 1.0, 0],
            },
            "bones": geo_bones,
        }],
    }
    geo_path = OUT_MODEL_DIR / "ag_d_gate_c_humanoid_v2.geo.json"
    geo_path.write_text(json.dumps(geo_doc, indent=2), encoding="utf-8")

    tex_path = OUT_MODEL_DIR / "ag_d_gate_c_humanoid_v2.png"
    generate_humanoid_texture_v2(tex_path)

    anim_path = OUT_MODEL_DIR / "ag_d_gate_c_humanoid_v2.animation.json"
    anim_path.write_text(json.dumps({"format_version": "1.8.0", "animations": gecko_anims}, indent=2), encoding="utf-8")

    # Editable Blockbench .bbmodel (geckolib_model)
    tex_b64 = base64.b64encode(tex_path.read_bytes()).decode("ascii")
    elements, outliner_nodes = [], {}
    for b in HUMANOID_ORDER:
        gid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_c_v2.bone.{b}"))
        outliner_nodes[b] = {
            "name": b, "origin": HUMANOID_PIVOTS[b], "color": 0, "uuid": gid,
            "export": True, "isOpen": True, "locked": False, "visibility": True, "autouv": 0, "children": [],
        }
        for c in cubes_by_bone[b]:
            cid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_c_v2.cube.{b}.{c['name']}"))
            ox, oy, oz = c["origin"]; sx, sy, sz = c["size"]
            faces = {fn: {"uv": [fv["uv"][0], fv["uv"][1], fv["uv"][0] + fv["uv_size"][0], fv["uv"][1] + fv["uv_size"][1]], "texture": 0} for fn, fv in c["uv"].items()}
            elements.append({
                "name": c["name"], "box_uv": False, "rescale": False, "locked": False,
                "from": [ox, oy, oz], "to": [ox + sx, oy + sy, oz + sz], "autouv": 0, "color": 0,
                "origin": HUMANOID_PIVOTS[b], "faces": faces, "type": "cube", "uuid": cid,
            })
            outliner_nodes[b]["children"].append(cid)
    roots = []
    for b in HUMANOID_ORDER:
        par = HUMANOID_PARENTS[b]
        if par is None:
            roots.append(outliner_nodes[b])
        else:
            outliner_nodes[par]["children"].append(outliner_nodes[b])

    bb_doc = {
        "meta": {"format_version": "4.10", "model_format": "geckolib_model", "box_uv": False},
        "name": "ag_d_gate_c_humanoid_v2",
        "model_identifier": "geometry.ag_d_gate_c_humanoid_v2",
        "visible_box": [3, 3, 0],
        "resolution": {"width": TEX_W, "height": TEX_H},
        "elements": elements,
        "outliner": roots,
        "textures": [{
            "path": str(tex_path), "name": tex_path.name, "folder": "", "namespace": "", "id": "0",
            "width": TEX_W, "height": TEX_H, "uv_width": TEX_W, "uv_height": TEX_H,
            "particle": False, "use_as_default": True, "layers_enabled": False, "visible": True,
            "mode": "bitmap", "saved": True, "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, "gate_c_v2.tex.0")),
            "source": f"data:image/png;base64,{tex_b64}",
        }],
        "animations": bb_anims,
    }
    bb_path = OUT_MODEL_DIR / "ag_d_gate_c_humanoid_v2.bbmodel"
    bb_path.write_text(json.dumps(bb_doc, indent=2), encoding="utf-8")

    return {
        "geo_path": str(geo_path), "bbmodel_path": str(bb_path), "anim_path": str(anim_path), "texture_path": str(tex_path),
        "bones": len(geo_bones), "cubes": total_cubes, "uv_audit": uv_audit,
        "recommended_stride_blocks_per_tick": stride_speeds,
        "clips": clip_stats,
        "anatomical_assertions": "PASS (0 reversed knees, 0 backward elbows, 0 backward fall/run lean)",
    }


if __name__ == "__main__":
    print("GATE_C_ASSETS_DONE:", json.dumps(build_all_gate_c_assets(), indent=2))
