"""
D23 — Gate C.2 Humanoid v3 (Robust A-Stance Silhouette + Vanilla Items/Blocks + Basic Interactions & Combat)
- Preserves Gate B v1 and Gate C v2 untouched; outputs strictly to:
    tools/models/lab/antigravity/rodada_20261120_gate_c2_humanoid_v3/
- Model refinements (keeping lean 20 bones / 23 cubes, 0 UV overlaps, right=+X / left=-X):
    * Slightly more robust shoulders/chest (8.8px wide) & fuller arms (4.0px) with clean A-stance spacing
      (arm_upper_right rz=-15.5 deg, arm_upper_left rz=+15.5 deg in idle) for clear arm-to-torso negative space
      matching the user's silhouette reference.
- Complete 20-clip core player animation library (strictly verified GeckoLib 4.8.4 signs & anatomical bounds):
    * Base/Locomotion/Air/Water/Wall: calib_neutral, humanoid_idle, humanoid_walk_loop, humanoid_run_start,
      humanoid_run_loop, humanoid_run_stop, humanoid_jump_start, humanoid_fall_loop, humanoid_land,
      humanoid_water_tread, humanoid_swim_loop, humanoid_wall_push
    * NEW Gate C.2 Vanilla Gameplay & Basic Combat:
      - humanoid_hold_item (holding normal Minecraft item or block)
      - humanoid_eat (eating food — apple/steak)
      - humanoid_drink_potion (drinking potion bottle)
      - humanoid_punch_mine (punching / breaking blocks to gather items)
      - humanoid_interact (interacting with doors, chests, crafting tables)
      - humanoid_basic_sword_idle (vanilla 1-handed sword ready stance)
      - humanoid_basic_sword_swing (vanilla 1-handed sword diagonal slash)
      - humanoid_basic_trident (vanilla trident aim/charge + throw/thrust)
"""

from __future__ import annotations

import base64
import json
import math
import uuid
from pathlib import Path
from typing import Any, Callable

import numpy as np

from d22_gate_c_humanoid_v2 import (
    HUMANOID_ORDER,
    HUMANOID_PARENTS,
    TEX_H,
    TEX_W,
    _lerp,
    _pose_blend,
    _smoothstep,
    _uv_box,
    _verify_uv_non_overlap,
    generate_humanoid_texture_v2,
    gecko_rot_matrix_gl,
)

REPO_ROOT = Path(__file__).resolve().parents[2]
OUT_MODEL_DIR = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261120_gate_c2_humanoid_v3"

# Canonical GeckoLib 4.8.4 handedness (PROVEN in real Forge client!):
# In .geo.json: -X renders on character's TRUE RIGHT (East when facing North -Z, viewer's LEFT in front view),
#               +X renders on character's TRUE LEFT  (West when facing North -Z, viewer's RIGHT in front view).
HUMANOID_PIVOTS_V3: dict[str, list[float]] = {
    "root": [0.0, 0.0, 0.0],
    "hips": [0.0, 12.0, 0.0],
    "spine": [0.0, 14.5, 0.0],
    "chest": [0.0, 18.5, 0.0],
    "neck": [0.0, 23.6, 0.0],
    "head": [0.0, 24.0, 0.0],
    # TRUE RIGHT arm (-X in .geo.json -> +X world East)
    "arm_upper_right": [-6.4, 22.4, 0.0],
    "arm_lower_right": [-6.4, 17.8, 0.0],
    "hand_right": [-6.4, 13.4, 0.0],
    "socket_weapon_right": [-6.4, 12.0, -0.8],
    # TRUE LEFT arm (+X in .geo.json -> -X world West)
    "arm_upper_left": [6.4, 22.4, 0.0],
    "arm_lower_left": [6.4, 17.8, 0.0],
    "hand_left": [6.4, 13.4, 0.0],
    "socket_weapon_left": [6.4, 12.0, -0.8],
    # Legs: TRUE RIGHT = -X, TRUE LEFT = +X (4.0px fuller legs)
    "leg_upper_right": [-2.25, 12.0, 0.0],
    "leg_lower_right": [-2.25, 6.2, 0.0],
    "foot_right": [-2.25, 1.8, 0.0],
    "leg_upper_left": [2.25, 12.0, 0.0],
    "leg_lower_left": [2.25, 6.2, 0.0],
    "foot_left": [2.25, 1.8, 0.0],
}


def build_humanoid_cubes_v3() -> dict[str, list[dict[str, Any]]]:
    """23 clean cubes, robust shoulders/torso & athletic proportions, 0 UV overlaps."""
    return {
        "root": [],
        "hips": [
            {"name": "pelvis", "origin": [-4.2, 11.4, -2.2], "size": [8.4, 3.6, 4.4], "uv": _uv_box(0, 16, 8, 4, 4)},
            {"name": "obi_sash", "origin": [-4.5, 13.0, -2.45], "size": [9.0, 2.2, 4.9], "uv": _uv_box(24, 17, 9, 2, 5)},
        ],
        "spine": [
            {"name": "waist", "origin": [-4.0, 14.2, -2.1], "size": [8.0, 4.4, 4.2], "uv": _uv_box(0, 24, 8, 4, 4)},
        ],
        "chest": [
            {"name": "torso_upper", "origin": [-4.4, 18.0, -2.3], "size": [8.8, 6.0, 4.6], "uv": _uv_box(0, 32, 8, 6, 4)},
            {"name": "collar_trim", "origin": [-3.1, 22.8, -2.45], "size": [6.2, 1.3, 4.9], "uv": _uv_box(24, 24, 6, 1, 5)},
        ],
        "neck": [
            {"name": "neck_core", "origin": [-1.85, 23.2, -1.85], "size": [3.7, 1.8, 3.7], "uv": _uv_box(52, 42, 3, 2, 3)},
        ],
        "head": [
            {"name": "head_base", "origin": [-4.0, 24.0, -4.0], "size": [8.0, 8.0, 8.0], "uv": _uv_box(0, 0, 8, 8, 8)},
            {"name": "hair_crown", "origin": [-4.25, 30.8, -4.25], "size": [8.5, 1.5, 8.5], "uv": _uv_box(32, 0, 8, 2, 8)},
            {"name": "hair_back", "origin": [-4.25, 24.4, 3.4], "size": [8.5, 6.8, 1.0], "uv": _uv_box(32, 10, 8, 6, 1)},
            {"name": "hair_bang_r", "origin": [0.8, 28.4, -4.4], "size": [3.4, 2.6, 0.8], "uv": _uv_box(50, 10, 3, 3, 1)},
            {"name": "hair_bang_l", "origin": [-4.2, 28.8, -4.4], "size": [3.4, 2.2, 0.8], "uv": _uv_box(50, 10, 3, 3, 1)},
        ],
        # TRUE RIGHT arm (-X in .geo.json -> +X world East) — fuller 4.0px shoulders/sleeves
        "arm_upper_right": [
            {"name": "arm_u_r", "origin": [-8.45, 17.4, -2.0], "size": [4.0, 6.4, 4.0], "uv": _uv_box(24, 32, 4, 6, 4)},
        ],
        "arm_lower_right": [
            {"name": "arm_l_r", "origin": [-8.35, 13.0, -1.9], "size": [3.8, 5.4, 3.8], "uv": _uv_box(40, 32, 4, 5, 4)},
        ],
        "hand_right": [
            {"name": "hand_r", "origin": [-8.25, 11.4, -1.8], "size": [3.6, 2.4, 3.6], "uv": _uv_box(40, 42, 3, 2, 3)},
        ],
        "socket_weapon_right": [],
        # TRUE LEFT arm (+X in .geo.json -> -X world West)
        "arm_upper_left": [
            {"name": "arm_u_l", "origin": [4.45, 17.4, -2.0], "size": [4.0, 6.4, 4.0], "uv": _uv_box(24, 32, 4, 6, 4)},
        ],
        "arm_lower_left": [
            {"name": "arm_l_l", "origin": [4.55, 13.0, -1.9], "size": [3.8, 5.4, 3.8], "uv": _uv_box(40, 32, 4, 5, 4)},
        ],
        "hand_left": [
            {"name": "hand_l", "origin": [4.65, 11.4, -1.8], "size": [3.6, 2.4, 3.6], "uv": _uv_box(40, 42, 3, 2, 3)},
        ],
        "socket_weapon_left": [],
        # TRUE RIGHT leg (-X in .geo.json)
        "leg_upper_right": [
            {"name": "leg_u_r", "origin": [-4.25, 5.6, -2.1], "size": [4.0, 6.6, 4.2], "uv": _uv_box(0, 44, 4, 7, 4)},
        ],
        "leg_lower_right": [
            {"name": "leg_l_r", "origin": [-4.10, 1.4, -1.95], "size": [3.7, 5.4, 3.9], "uv": _uv_box(16, 44, 4, 5, 4)},
        ],
        "foot_right": [
            {"name": "foot_r", "origin": [-4.10, 0.0, -2.8], "size": [3.7, 2.0, 4.8], "uv": _uv_box(32, 48, 4, 2, 5)},
        ],
        # TRUE LEFT leg (+X in .geo.json)
        "leg_upper_left": [
            {"name": "leg_u_l", "origin": [0.25, 5.6, -2.1], "size": [4.0, 6.6, 4.2], "uv": _uv_box(0, 44, 4, 7, 4)},
        ],
        "leg_lower_left": [
            {"name": "leg_l_l", "origin": [0.40, 1.4, -1.95], "size": [3.7, 5.4, 3.9], "uv": _uv_box(16, 44, 4, 5, 4)},
        ],
        "foot_left": [
            {"name": "foot_l", "origin": [0.40, 0.0, -2.8], "size": [3.7, 2.0, 4.8], "uv": _uv_box(32, 48, 4, 2, 5)},
        ],
    }


_CUBES_V3 = build_humanoid_cubes_v3()


def gecko_fk_solve_v3(
    pose_rot_json: dict[str, list[float]],
    pose_pos_json: dict[str, list[float]] | None = None,
) -> dict[str, tuple[np.ndarray, np.ndarray]]:
    pose_pos_json = pose_pos_json or {}
    world: dict[str, tuple[np.ndarray, np.ndarray]] = {}
    for b in HUMANOID_ORDER:
        parent = HUMANOID_PARENTS[b]
        rx, ry, rz = pose_rot_json.get(b, (0.0, 0.0, 0.0))
        R_loc = gecko_rot_matrix_gl(rx, ry, rz)
        px_j, py_j, pz_j = pose_pos_json.get(b, (0.0, 0.0, 0.0))
        dp_gl = np.array([-px_j, py_j, pz_j], dtype=float)
        pg = HUMANOID_PIVOTS_V3[b]
        piv_gl = np.array([-pg[0], pg[1], pg[2]], dtype=float)
        if parent is None:
            world[b] = (piv_gl + dp_gl, R_loc)
        else:
            p_par, R_par = world[parent]
            ppg = HUMANOID_PIVOTS_V3[parent]
            pp_gl = np.array([-ppg[0], ppg[1], ppg[2]], dtype=float)
            world[b] = (p_par + R_par @ ((piv_gl - pp_gl) + dp_gl), R_par @ R_loc)
    return world


def _min_foot_y_v3(pose_rot: dict[str, list[float]], pose_pos: dict[str, list[float]]) -> float:
    world = gecko_fk_solve_v3(pose_rot, pose_pos)
    min_y = 999.0
    for fb in ("foot_right", "foot_left"):
        p_w, R_w = world[fb]
        pg = HUMANOID_PIVOTS_V3[fb]
        piv_gl = np.array([-pg[0], pg[1], pg[2]], dtype=float)
        for c in _CUBES_V3[fb]:
            ox, oy, oz = c["origin"]; sx, sy, sz = c["size"]
            for dx in (0.0, sx):
                for dy in (0.0, sy):
                    for dz in (0.0, sz):
                        pt_gl = np.array([-(ox + dx), oy + dy, oz + dz], dtype=float)
                        pt_w = p_w + R_w @ (pt_gl - piv_gl)
                        if pt_w[1] < min_y:
                            min_y = float(pt_w[1])
    return min_y


def _ground_v3(pose_rot: dict[str, list[float]], pose_pos: dict[str, list[float]], lift_px: float = 0.0) -> dict[str, list[float]]:
    out = {k: list(v) for k, v in pose_pos.items()}
    min_y = _min_foot_y_v3(pose_rot, out)
    hp = list(out.get("hips", [0.0, 0.0, 0.0]))
    hp[1] = round(hp[1] - min_y + lift_px, 3)
    out["hips"] = hp
    return out


# ---------------------------------------------------------------------------
# 1. Core Stance & Locomotion (upgraded to robust A-stance arm angulation!)
# ---------------------------------------------------------------------------
def _pose_neutral(_t: float) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    return {}, {}


def _pose_idle_v3(t: float, length: float = 2.40) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Robust athletic A-stance idle matching the user's silhouette reference:
      - Arms angled cleanly outward (right -16.5 Z, left +16.5 Z) with visible negative space between arm & waist!
      - Relaxed natural elbows (-13 X) & subtle planted leg stance (right -4.5 Z, left +4.5 Z, ankles flat).
    """
    ph = 2.0 * math.pi * (t / length)
    breath = math.sin(ph)
    sway = math.sin(ph * 0.5)
    rot = {
        "hips": [2.0 + 0.5 * breath, 2.0 * sway, 0.8 * sway],
        "spine": [1.8 + 0.6 * breath, -1.0 * sway, -0.5 * sway],
        "chest": [1.5 + 1.0 * breath, -1.5 * sway, -0.5 * sway],
        "neck": [-1.2 - 0.5 * breath, 0.0, 0.0],
        "head": [-2.0 - 0.8 * breath, 1.0 * sway, 0.0],
        # Spaced athletic A-stance arms (clearly open silhouette!)
        "arm_upper_right": [2.0 + 1.2 * breath, 0.0, -16.5 - 1.5 * breath],
        "arm_lower_right": [-13.5 - 1.8 * breath, 0.0, 3.0],
        "hand_right": [0.0, 0.0, 4.0],
        "arm_upper_left": [2.0 + 1.2 * breath, 0.0, 16.5 + 1.5 * breath],
        "arm_lower_left": [-13.5 - 1.8 * breath, 0.0, -3.0],
        "hand_left": [0.0, 0.0, -4.0],
        # Subtle athletic planted legs
        "leg_upper_right": [-4.0 - 0.5 * breath, 0.0, -4.5],
        "leg_lower_right": [8.0 + 1.0 * breath, 0.0, 0.0],
        "foot_right": [-4.0 - 0.5 * breath, 0.0, 4.5],
        "leg_upper_left": [-3.0 - 0.5 * breath, 0.0, 4.5],
        "leg_lower_left": [6.5 + 1.0 * breath, 0.0, 0.0],
        "foot_left": [-3.5 - 0.5 * breath, 0.0, -4.5],
    }
    return rot, _ground_v3(rot, {})


def _pose_walk_v3(t: float, length: float = 0.90) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    u = (t % length) / length
    ph = 2.0 * math.pi * u
    s, c = math.sin(ph), math.cos(ph)
    r_thigh = -27.0 * c - 4.5 * max(0.0, -s)
    r_knee = 6.0 + 40.0 * (max(0.0, -s) ** 1.25) + 12.0 * max(0.0, -c)
    r_foot = -13.0 * (max(0.0, c) ** 1.4) + 19.0 * (max(0.0, -c) ** 1.2) - 5.0 * max(0.0, -s)
    l_thigh = 27.0 * c - 4.5 * max(0.0, s)
    l_knee = 6.0 + 40.0 * (max(0.0, s) ** 1.25) + 12.0 * max(0.0, c)
    l_foot = -13.0 * (max(0.0, -c) ** 1.4) + 19.0 * (max(0.0, c) ** 1.2) - 5.0 * max(0.0, s)
    rot = {
        "hips": [3.8 + 1.2 * abs(s), -5.5 * c, 2.4 * s],
        "spine": [2.6, 4.2 * c, -1.4 * s],
        "chest": [2.2, 6.5 * c, -1.4 * s],
        "neck": [-2.6, -2.8 * c, 0.0],
        "head": [-4.8 + 1.0 * abs(c), -2.8 * c, 0.0],
        "arm_upper_right": [24.0 * c, 0.0, -12.0],
        "arm_lower_right": [-14.0 - 20.0 * max(0.0, -c), 0.0, 2.0],
        "hand_right": [0.0, 0.0, 2.0],
        "arm_upper_left": [-24.0 * c, 0.0, 12.0],
        "arm_lower_left": [-14.0 - 20.0 * max(0.0, c), 0.0, -2.0],
        "hand_left": [0.0, 0.0, -2.0],
        "leg_upper_right": [r_thigh, 0.0, -2.0],
        "leg_lower_right": [r_knee, 0.0, 0.0],
        "foot_right": [r_foot, 0.0, 2.0],
        "leg_upper_left": [l_thigh, 0.0, 2.0],
        "leg_lower_left": [l_knee, 0.0, 0.0],
        "foot_left": [l_foot, 0.0, -2.0],
    }
    return rot, _ground_v3(rot, {})


def _pose_run_v3(t: float, length: float = 0.60) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    u = (t % length) / length
    ph = 2.0 * math.pi * u
    s, c = math.sin(ph), math.cos(ph)
    r_thigh = -45.0 * c - 8.0 * max(0.0, -s)
    r_knee = 15.0 + 72.0 * (max(0.0, -s) ** 1.1) + 18.0 * max(0.0, -c)
    r_foot = -10.0 * max(0.0, c) + 28.0 * max(0.0, -c) + 12.0 * max(0.0, -s)
    l_thigh = 45.0 * c - 8.0 * max(0.0, s)
    l_knee = 15.0 + 72.0 * (max(0.0, s) ** 1.1) + 18.0 * max(0.0, c)
    l_foot = -10.0 * max(0.0, -c) + 28.0 * max(0.0, c) + 12.0 * max(0.0, s)
    flight_px = 1.30 * (max(0.0, math.sin(2.0 * ph - 0.55)) ** 1.5)
    rot = {
        "hips": [7.5 + 1.5 * abs(s), -9.0 * c, 3.0 * s],
        "spine": [8.0, 7.5 * c, -1.8 * s],
        "chest": [7.0, 10.5 * c, -1.8 * s],
        "neck": [-6.5, -4.0 * c, 0.0],
        "head": [-11.5, -5.0 * c, 0.0],
        "arm_upper_right": [42.0 * c - 4.0, 0.0, -13.0],
        "arm_lower_right": [-64.0 - 22.0 * max(0.0, -c), 0.0, 0.0],
        "hand_right": [0.0, 0.0, 3.0],
        "arm_upper_left": [-42.0 * c - 4.0, 0.0, 13.0],
        "arm_lower_left": [-64.0 - 22.0 * max(0.0, c), 0.0, 0.0],
        "hand_left": [0.0, 0.0, -3.0],
        "leg_upper_right": [r_thigh, 0.0, -2.0],
        "leg_lower_right": [r_knee, 0.0, 0.0],
        "foot_right": [r_foot, 0.0, 2.0],
        "leg_upper_left": [l_thigh, 0.0, 2.0],
        "leg_lower_left": [l_knee, 0.0, 0.0],
        "foot_left": [l_foot, 0.0, -2.0],
    }
    return rot, _ground_v3(rot, {}, lift_px=flight_px)


def _pose_run_start_v3(t: float, length: float = 0.35) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    u = _smoothstep(t / length)
    rot, pos = _pose_blend(_pose_idle_v3(0.0), _pose_run_v3(0.0), u)
    dip = math.sin(math.pi * u)
    rot["spine"] = [round(rot["spine"][0] + 4.5 * dip, 3), rot["spine"][1], rot["spine"][2]]
    rot["leg_lower_right"] = [round(max(6.0, rot["leg_lower_right"][0] + 10.0 * dip), 3), 0.0, 0.0]
    rot["leg_lower_left"] = [round(max(6.0, rot["leg_lower_left"][0] + 14.0 * dip), 3), 0.0, 0.0]
    return rot, _ground_v3(rot, pos)


def _pose_run_stop_v3(t: float, length: float = 0.40) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    u = _smoothstep(t / length)
    rot, pos = _pose_blend(_pose_run_v3(0.0), _pose_idle_v3(0.0), u)
    brake = math.sin(math.pi * min(1.0, u / 0.85))
    rot["leg_lower_right"] = [round(max(6.0, rot["leg_lower_right"][0] + 16.0 * brake), 3), 0.0, 0.0]
    rot["leg_lower_left"] = [round(max(6.0, rot["leg_lower_left"][0] + 14.0 * brake), 3), 0.0, 0.0]
    return rot, _ground_v3(rot, pos)


# Import verified Gate C.1 poses (re-grounded to v3 pivots)
from d22_gate_c_humanoid_v2 import (
    _pose_fall_loop as _v2_fall,
    _pose_jump_start as _v2_jump,
    _pose_land as _v2_land,
    _pose_swim_loop as _v2_swim,
    _pose_wall_push as _v2_wall,
    _pose_water_tread as _v2_tread,
)


def _pose_jump_v3(t: float, length: float = 0.35):
    rot, pos = _v2_jump(t, length)
    return (rot, _ground_v3(rot, {})) if t <= 0.11 else (rot, pos)


def _pose_land_v3(t: float, length: float = 0.40):
    rot, _ = _v2_land(t, length)
    if t > 0.14:
        u = _smoothstep((t - 0.14) / (length - 0.14))
        rot_abs, _ = _v2_land(0.14, length)
        rot, _ = _pose_blend((rot_abs, {}), _pose_idle_v3(0.0), u)
    return rot, _ground_v3(rot, {})


def _pose_wall_v3(t: float, length: float = 0.80):
    rot, _ = _v2_wall(t, length)
    return rot, _ground_v3(rot, {"hips": [0.0, 0.0, 1.8]})


# ---------------------------------------------------------------------------
# 2. NEW GATE C.2: VANILLA ITEMS, BLOCKS, EAT, DRINK, PUNCH, INTERACT, BASIC COMBAT
# ---------------------------------------------------------------------------
def _pose_hold_item(t: float, length: float = 1.60) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Natural standing hold pose for vanilla items/blocks in right hand (preserves A-stance openness on left arm!)."""
    rot, _ = _pose_idle_v3(t, 2.40)
    ph = 2.0 * math.pi * (t / length)
    b = math.sin(ph)
    rot["arm_upper_right"] = [-22.0 + 1.5 * b, 0.0, -14.0]
    rot["arm_lower_right"] = [-28.0 - 2.0 * b, 0.0, 4.0]
    rot["hand_right"] = [8.0, 0.0, 0.0]
    return rot, _ground_v3(rot, {})


def _pose_eat(t: float, length: float = 1.20) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Eating food (Apple/Steak in right hand): raises hand to mouth with rhythmic bite/chew pulses."""
    rot, _ = _pose_idle_v3(t, 2.40)
    # 3 crisp bites per 1.2s loop
    bite = math.sin(2.0 * math.pi * (t / 0.40))
    chew = max(0.0, bite)
    rot["chest"] = [3.5 + 1.5 * chew, -6.0, 0.0]
    rot["neck"] = [2.0, 0.0, 0.0]
    rot["head"] = [6.0 + 9.0 * chew, 6.0, 0.0]
    # Right arm raises cleanly in front of mouth (forward -X, slight inward +Y, elbow bent forward -X)
    rot["arm_upper_right"] = [-64.0 - 8.0 * chew, 22.0, 8.0]
    rot["arm_lower_right"] = [-68.0 - 10.0 * chew, 0.0, 0.0]
    rot["hand_right"] = [-12.0 + 10.0 * chew, -15.0, 0.0]
    # Left arm rests naturally open in A-stance
    rot["arm_upper_left"] = [4.0, 0.0, 15.0]
    rot["arm_lower_left"] = [-16.0, 0.0, -3.0]
    return rot, _ground_v3(rot, {})


def _pose_drink_potion(t: float, length: float = 1.40) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Drinking potion bottle: lifts flask clearly in front of lips so glass & red potion remain readable."""
    rot, _ = _pose_idle_v3(t, 2.40)
    gulp = math.sin(2.0 * math.pi * (t / 0.466))
    rot["spine"] = [-1.5, 0.0, 0.0]
    rot["chest"] = [-3.0 - 1.5 * gulp, -4.0, 0.0]
    rot["neck"] = [-6.0, 0.0, 0.0]
    rot["head"] = [-18.0 - 4.0 * gulp, 4.0, 0.0]
    # Open forearm slightly forward so the full red Healing Potion flask stands clear of the chin!
    rot["arm_upper_right"] = [-66.0 - 4.0 * gulp, 16.0, 3.0]
    rot["arm_lower_right"] = [-50.0 - 5.0 * gulp, 0.0, 0.0]
    rot["hand_right"] = [-18.0 - 10.0 * gulp, -8.0, 0.0]
    rot["arm_upper_left"] = [4.0, 0.0, 16.0]
    rot["arm_lower_left"] = [-18.0, 0.0, -3.0]
    return rot, _ground_v3(rot, {})


def _pose_punch_mine(t: float, length: float = 0.50) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Punching / mining blocks to gather items (0.50s loop):
      0.00..0.14s: shoulder windup & right fist cocked back
      0.14..0.30s: snappy forward punch/chop drive with torso twist & weight transfer
      0.30..0.50s: controlled recoil back to ready
    """
    u = (t % length) / length
    if u < 0.28:
        s = _smoothstep(u / 0.28)
        drive = -0.35 * s  # windup
    elif u < 0.58:
        s = _smoothstep((u - 0.28) / 0.30)
        drive = _lerp(-0.35, 1.0, s)  # explosive punch/mine impact!
    else:
        s = _smoothstep((u - 0.58) / 0.42)
        drive = _lerp(1.0, 0.0, s)

    rot = {
        "hips": [5.0 + 3.0 * max(0.0, drive), -10.0 * drive, 0.0],
        "spine": [4.0 + 4.0 * max(0.0, drive), -8.0 * drive, 0.0],
        "chest": [4.0 + 6.0 * max(0.0, drive), -14.0 * drive, 0.0],
        "neck": [-4.0, 6.0 * drive, 0.0],
        "head": [-5.0, 12.0 * drive, 0.0],
        # Right arm winds back (+10 X) then punches straight forward (-86 X) with elbow extending (-66 -> -12 X)!
        "arm_upper_right": [-30.0 - 58.0 * drive, 8.0 * max(0.0, drive), -16.0 + 12.0 * max(0.0, drive)],
        "arm_lower_right": [-56.0 + 44.0 * max(0.0, drive), 0.0, 0.0],
        "hand_right": [0.0, 0.0, 0.0],
        # Left arm stays in athletic counter-guard
        "arm_upper_left": [-24.0 + 26.0 * drive, 0.0, 18.0],
        "arm_lower_left": [-48.0, 0.0, 0.0],
        "leg_upper_right": [-8.0 - 8.0 * max(0.0, drive), 0.0, -5.0],
        "leg_lower_right": [16.0 + 10.0 * max(0.0, drive), 0.0, 0.0],
        "foot_right": [-8.0, 0.0, 5.0],
        "leg_upper_left": [8.0 + 6.0 * max(0.0, drive), 0.0, 5.0],
        "leg_lower_left": [14.0, 0.0, 0.0],
        "foot_left": [4.0, 0.0, -5.0],
    }
    return rot, _ground_v3(rot, {})


def _pose_interact(t: float, length: float = 0.45) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Interacting with doors, chests, crafting tables (right-click reach, tap/open, return to A-stance idle)."""
    u = t / length
    reach = math.sin(math.pi * _smoothstep(u))  # peaks cleanly at u=0.5
    p_idle = _pose_idle_v3(0.0)
    rot_reach = {
        "hips": [4.0, -6.0, 0.0],
        "spine": [5.0, -5.0, 0.0],
        "chest": [5.0, -8.0, 0.0],
        "neck": [-4.0, 4.0, 0.0],
        "head": [-5.0, 6.0, 0.0],
        "arm_upper_right": [-66.0, 6.0, -8.0],
        "arm_lower_right": [-24.0, 0.0, 0.0],
        "hand_right": [-14.0, 0.0, 0.0],
        "arm_upper_left": [6.0, 0.0, 17.0],
        "arm_lower_left": [-18.0, 0.0, -3.0],
        "leg_upper_right": [-8.0, 0.0, -4.5],
        "leg_lower_right": [14.0, 0.0, 0.0],
        "foot_right": [-6.0, 0.0, 4.5],
        "leg_upper_left": [4.0, 0.0, 4.5],
        "leg_lower_left": [10.0, 0.0, 0.0],
        "foot_left": [-2.0, 0.0, -4.5],
    }
    rot, _ = _pose_blend(p_idle, (rot_reach, {}), reach)
    return rot, _ground_v3(rot, {})


def _pose_basic_sword_idle(t: float, length: float = 1.80) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Basic vanilla 1-handed sword ready stance (distinct from advanced weapon combo kits)."""
    ph = 2.0 * math.pi * (t / length)
    b = math.sin(ph)
    rot = {
        "hips": [3.5 + 0.5 * b, -10.0, 0.0],
        "spine": [3.0 + 0.6 * b, -4.0, 0.0],
        "chest": [3.0 + 0.8 * b, -6.0, 0.0],
        "neck": [-2.5, 6.0, 0.0],
        "head": [-3.0, 12.0, 0.0],
        "arm_upper_right": [-26.0 + 2.0 * b, 0.0, -18.0 - 1.5 * b],
        "arm_lower_right": [-30.0 - 2.0 * b, 0.0, 0.0],
        "hand_right": [16.0, 0.0, 0.0],
        "arm_upper_left": [-12.0 + 1.5 * b, 0.0, 20.0 + 1.5 * b],
        "arm_lower_left": [-28.0 - 1.5 * b, 0.0, 0.0],
        "leg_upper_right": [-10.0, 0.0, -5.5],
        "leg_lower_right": [18.0, 0.0, 0.0],
        "foot_right": [-8.0, 0.0, 5.5],
        "leg_upper_left": [8.0, 0.0, 5.5],
        "leg_lower_left": [14.0, 0.0, 0.0],
        "foot_left": [4.0, 0.0, -5.5],
    }
    return rot, _ground_v3(rot, {})


def _pose_basic_sword_swing(t: float, length: float = 0.45) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Basic vanilla 1-handed sword diagonal slash (0.45s):
      0.00..0.12s: quick raise to right shoulder
      0.12..0.28s: crisp diagonal front slash (right-high to left-low)
      0.28..0.45s: recovery back to basic_sword_idle
    """
    p_idle = _pose_basic_sword_idle(0.0)
    rot_wind = {
        "hips": [4.0, 14.0, 0.0],
        "spine": [3.0, 10.0, 0.0],
        "chest": [2.0, 16.0, 0.0],
        "neck": [-2.0, -12.0, 0.0],
        "head": [-3.0, -18.0, 0.0],
        "arm_upper_right": [-104.0, -12.0, -32.0],
        "arm_lower_right": [-34.0, 0.0, 0.0],
        "hand_right": [-10.0, 0.0, 0.0],
        "arm_upper_left": [-22.0, 0.0, 22.0],
        "arm_lower_left": [-36.0, 0.0, 0.0],
        "leg_upper_right": [-10.0, 0.0, -5.5],
        "leg_lower_right": [20.0, 0.0, 0.0],
        "foot_right": [-10.0, 0.0, 5.5],
        "leg_upper_left": [10.0, 0.0, 5.5],
        "leg_lower_left": [16.0, 0.0, 0.0],
        "foot_left": [4.0, 0.0, -5.5],
    }
    rot_slash = {
        "hips": [7.0, -18.0, 0.0],
        "spine": [6.0, -12.0, 0.0],
        "chest": [6.0, -20.0, 0.0],
        "neck": [-5.0, 16.0, 0.0],
        "head": [-7.0, 24.0, 0.0],
        "arm_upper_right": [-28.0, 32.0, 14.0],
        "arm_lower_right": [-26.0, 0.0, 0.0],
        "hand_right": [24.0, 0.0, 0.0],
        "arm_upper_left": [14.0, 0.0, 24.0],
        "arm_lower_left": [-32.0, 0.0, 0.0],
        "leg_upper_right": [-18.0, 0.0, -5.5],
        "leg_lower_right": [28.0, 0.0, 0.0],
        "foot_right": [-10.0, 0.0, 5.5],
        "leg_upper_left": [16.0, 0.0, 5.5],
        "leg_lower_left": [18.0, 0.0, 0.0],
        "foot_left": [6.0, 0.0, -5.5],
    }
    if t <= 0.12:
        rot, _ = _pose_blend(p_idle, (rot_wind, {}), _smoothstep(t / 0.12))
    elif t <= 0.28:
        rot, _ = _pose_blend((rot_wind, {}), (rot_slash, {}), _smoothstep((t - 0.12) / 0.16))
    else:
        rot, _ = _pose_blend((rot_slash, {}), p_idle, _smoothstep((t - 0.28) / (length - 0.28)))
    return rot, _ground_v3(rot, {})


def _pose_basic_trident(t: float, length: float = 0.95) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Basic vanilla Trident aim/charge + forward throw/thrust (0.95s):
      0.00..0.48s: raises trident back beside right ear/shoulder, left arm aims forward
      0.48..0.72s: explosive forward throw/thrust follow-through
      0.72..0.95s: return to balanced ready stance
    """
    p_idle = _pose_basic_sword_idle(0.0)
    rot_charge = {
        "hips": [3.0, 24.0, 0.0],
        "spine": [2.0, 14.0, 0.0],
        "chest": [0.0, 18.0, 0.0],
        "neck": [-2.0, -20.0, 0.0],
        "head": [-3.0, -30.0, 0.0],
        # Trident held high beside right ear/shoulder with prongs aimed DEAD FORWARD (-Z, total pitch -16 deg) like a javelin!
        "arm_upper_right": [-124.0, -10.0, -24.0],
        "arm_lower_right": [-24.0, 0.0, 0.0],
        "hand_right": [132.0, 0.0, 0.0],
        # Left arm aims straight forward toward target
        "arm_upper_left": [-74.0, -12.0, 12.0],
        "arm_lower_left": [-14.0, 0.0, 0.0],
        "leg_upper_right": [14.0, 0.0, -5.0],
        "leg_lower_right": [22.0, 0.0, 0.0],
        "foot_right": [6.0, 0.0, 5.0],
        "leg_upper_left": [-20.0, 0.0, 5.0],
        "leg_lower_left": [26.0, 0.0, 0.0],
        "foot_left": [-8.0, 0.0, -5.0],
    }
    rot_throw = {
        "hips": [8.0, -22.0, 0.0],
        "spine": [8.0, -12.0, 0.0],
        "chest": [8.0, -18.0, 0.0],
        "neck": [-6.0, 18.0, 0.0],
        "head": [-10.0, 28.0, 0.0],
        "arm_upper_right": [-58.0, 16.0, -10.0],
        "arm_lower_right": [-14.0, 0.0, 0.0],
        "hand_right": [28.0, 0.0, 0.0],
        "arm_upper_left": [26.0, 0.0, 26.0],
        "arm_lower_left": [-44.0, 0.0, 0.0],
        "leg_upper_right": [-16.0, 0.0, -5.0],
        "leg_lower_right": [26.0, 0.0, 0.0],
        "foot_right": [-10.0, 0.0, 5.0],
        "leg_upper_left": [18.0, 0.0, 5.0],
        "leg_lower_left": [20.0, 0.0, 0.0],
        "foot_left": [10.0, 0.0, -5.0],
    }
    if t <= 0.30:
        rot, _ = _pose_blend(p_idle, (rot_charge, {}), _smoothstep(t / 0.30))
    elif t <= 0.48:
        # Hold steady aim with tiny breathing tension
        rot = dict(rot_charge)
    elif t <= 0.70:
        rot, _ = _pose_blend((rot_charge, {}), (rot_throw, {}), _smoothstep((t - 0.48) / 0.22))
    else:
        rot, _ = _pose_blend((rot_throw, {}), p_idle, _smoothstep((t - 0.70) / (length - 0.70)))
    return rot, _ground_v3(rot, {})


# ---------------------------------------------------------------------------
# 3. Anatomical Validator + Exporter
# ---------------------------------------------------------------------------
def _assert_anatomy_v3(clip_name: str, t: float, rot: dict[str, list[float]]) -> None:
    for knee in ("leg_lower_right", "leg_lower_left"):
        val = rot.get(knee, [0.0, 0.0, 0.0])[0]
        assert val >= -0.01, f"[{clip_name} t={t:.2f}] REVERSED KNEE: {knee}.x = {val}"
    for elbow in ("arm_lower_right", "arm_lower_left"):
        val = rot.get(elbow, [0.0, 0.0, 0.0])[0]
        assert val <= 0.01, f"[{clip_name} t={t:.2f}] BACKWARD ELBOW: {elbow}.x = {val}"


def _mirror_for_true_right_hand(
    rot: dict[str, list[float]], pos: dict[str, list[float]]
) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Exact YZ-plane reflection mapping authoring-space (right=+X) to verified GeckoLib 4.8.4
    in-game right-handed space (right=-X in .geo.json -> +X East in Minecraft world):
      rot: (rx, ry, rz) -> (rx, -ry, -rz)
      pos: (px, py, pz) -> (-px, py, pz)
    Preserves all X-axis anatomical signs (knee >= 0, elbow <= 0, forward swing < 0).
    """
    r_out = {b: [v[0], -v[1], -v[2]] for b, v in rot.items()}
    p_out = {b: [-v[0], v[1], v[2]] for b, v in pos.items()}
    return r_out, p_out


def _sample_clip(clip_name: str, length: float, loop: bool, fn: Callable[[float], tuple[dict[str, list[float]], dict[str, list[float]]]], step: float = 0.05):
    n_steps = int(round(length / step))
    times = [round(i * step, 4) for i in range(n_steps + 1)]
    if abs(times[-1] - length) > 1e-4:
        times.append(round(length, 4))
    bones_gecko: dict[str, dict[str, dict[str, list[float]]]] = {}
    for t in times:
        t_eval = 0.0 if (loop and abs(t - length) < 1e-4) else t
        rot_raw, pos_raw = fn(t_eval)
        rot, pos = _mirror_for_true_right_hand(rot_raw, pos_raw)
        _assert_anatomy_v3(clip_name, t, rot)
        tk = "0" if t == 0.0 else f"{t:.2f}".rstrip("0").rstrip(".")
        for b in HUMANOID_ORDER:
            if b in rot:
                bones_gecko.setdefault(b, {}).setdefault("rotation", {})[tk] = [round(float(x), 3) for x in rot[b]]
            if b in pos:
                bones_gecko.setdefault(b, {}).setdefault("position", {})[tk] = [round(float(x), 3) for x in pos[b]]
    gecko_obj = {"loop": loop, "animation_length": round(length, 3), "bones": bones_gecko}
    animators_bb = {}
    for b, bdata in bones_gecko.items():
        gid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_c2_v3.bone.{b}"))
        kfs = []
        for chan in ("rotation", "position"):
            for tk, vec in bdata.get(chan, {}).items():
                kfs.append({
                    "channel": chan,
                    "data_points": [{"x": str(vec[0]), "y": str(vec[1]), "z": str(vec[2])}],
                    "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"kf.c2v3.{clip_name}.{b}.{chan}.{tk}")),
                    "time": float(tk), "color": -1, "interpolation": "linear",
                })
        animators_bb[gid] = {"name": b, "type": "bone", "keyframes": kfs}
    bb_obj = {
        "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"anim.gate_c2_v3.{clip_name}")),
        "name": f"animation.humanoid.{clip_name}",
        "loop": "loop" if loop else "hold",
        "override": False, "length": round(length, 3), "snapping": 20, "selected": False,
        "anim_time_update": "", "blend_weight": "", "start_delay": "", "loop_delay": "",
        "animators": animators_bb,
    }
    return gecko_obj, bb_obj


def build_all_gate_c2_assets() -> dict[str, Any]:
    OUT_MODEL_DIR.mkdir(parents=True, exist_ok=True)
    cubes_by_bone = build_humanoid_cubes_v3()
    uv_audit = _verify_uv_non_overlap(cubes_by_bone)

    clip_specs = [
        ("calib_neutral", 1.00, True, _pose_neutral),
        ("humanoid_idle", 2.40, True, lambda t: _pose_idle_v3(t, 2.40)),
        ("humanoid_walk_loop", 0.90, True, lambda t: _pose_walk_v3(t, 0.90)),
        ("humanoid_run_start", 0.35, False, lambda t: _pose_run_start_v3(t, 0.35)),
        ("humanoid_run_loop", 0.60, True, lambda t: _pose_run_v3(t, 0.60)),
        ("humanoid_run_stop", 0.40, False, lambda t: _pose_run_stop_v3(t, 0.40)),
        ("humanoid_jump_start", 0.35, False, lambda t: _pose_jump_v3(t, 0.35)),
        ("humanoid_fall_loop", 0.60, True, lambda t: _v2_fall(t, 0.60)),
        ("humanoid_land", 0.40, False, lambda t: _pose_land_v3(t, 0.40)),
        ("humanoid_water_tread", 1.20, True, lambda t: _v2_tread(t, 1.20)),
        ("humanoid_swim_loop", 0.80, True, lambda t: _v2_swim(t, 0.80)),
        ("humanoid_wall_push", 0.80, True, lambda t: _pose_wall_v3(t, 0.80)),
        # NEW Gate C.2 Core Vanilla Gameplay & Basic Combat
        ("humanoid_hold_item", 1.60, True, lambda t: _pose_hold_item(t, 1.60)),
        ("humanoid_eat", 1.20, True, lambda t: _pose_eat(t, 1.20)),
        ("humanoid_drink_potion", 1.40, True, lambda t: _pose_drink_potion(t, 1.40)),
        ("humanoid_punch_mine", 0.50, True, lambda t: _pose_punch_mine(t, 0.50)),
        ("humanoid_interact", 0.45, False, lambda t: _pose_interact(t, 0.45)),
        ("humanoid_basic_sword_idle", 1.80, True, lambda t: _pose_basic_sword_idle(t, 1.80)),
        ("humanoid_basic_sword_swing", 0.45, False, lambda t: _pose_basic_sword_swing(t, 0.45)),
        ("humanoid_basic_trident", 0.95, False, lambda t: _pose_basic_trident(t, 0.95)),
    ]

    gecko_anims, bb_anims, stats = {}, [], {}
    for cname, clen, cloop, cfn in clip_specs:
        g_obj, b_obj = _sample_clip(cname, clen, cloop, cfn)
        gecko_anims[f"animation.humanoid.{cname}"] = g_obj
        bb_anims.append(b_obj)
        stats[cname] = {"length_s": clen, "loop": cloop, "animated_bones": len(g_obj["bones"])}

    geo_bones = []
    total_cubes = 0
    for b in HUMANOID_ORDER:
        bobj: dict[str, Any] = {"name": b, "pivot": HUMANOID_PIVOTS_V3[b]}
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
                "identifier": "geometry.ag_d_gate_c2_humanoid_v3",
                "texture_width": TEX_W, "texture_height": TEX_H,
                "visible_bounds_width": 3, "visible_bounds_height": 3, "visible_bounds_offset": [0, 1.0, 0],
            },
            "bones": geo_bones,
        }],
    }
    geo_path = OUT_MODEL_DIR / "ag_d_gate_c2_humanoid_v3.geo.json"
    geo_path.write_text(json.dumps(geo_doc, indent=2), encoding="utf-8")

    tex_path = OUT_MODEL_DIR / "ag_d_gate_c2_humanoid_v3.png"
    generate_humanoid_texture_v2(tex_path)

    anim_path = OUT_MODEL_DIR / "ag_d_gate_c2_humanoid_v3.animation.json"
    anim_path.write_text(json.dumps({"format_version": "1.8.0", "animations": gecko_anims}, indent=2), encoding="utf-8")

    tex_b64 = base64.b64encode(tex_path.read_bytes()).decode("ascii")
    elements, outliner_nodes = [], {}
    for b in HUMANOID_ORDER:
        gid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_c2_v3.bone.{b}"))
        outliner_nodes[b] = {
            "name": b, "origin": HUMANOID_PIVOTS_V3[b], "color": 0, "uuid": gid,
            "export": True, "isOpen": True, "locked": False, "visibility": True, "autouv": 0, "children": [],
        }
        for c in cubes_by_bone[b]:
            cid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_c2_v3.cube.{b}.{c['name']}"))
            ox, oy, oz = c["origin"]; sx, sy, sz = c["size"]
            faces = {fn: {"uv": [fv["uv"][0], fv["uv"][1], fv["uv"][0] + fv["uv_size"][0], fv["uv"][1] + fv["uv_size"][1]], "texture": 0} for fn, fv in c["uv"].items()}
            elements.append({
                "name": c["name"], "box_uv": False, "rescale": False, "locked": False,
                "from": [ox, oy, oz], "to": [ox + sx, oy + sy, oz + sz], "autouv": 0, "color": 0,
                "origin": HUMANOID_PIVOTS_V3[b], "faces": faces, "type": "cube", "uuid": cid,
            })
            outliner_nodes[b]["children"].append(cid)
    roots = [outliner_nodes[b] for b in HUMANOID_ORDER if HUMANOID_PARENTS[b] is None]
    for b in HUMANOID_ORDER:
        if HUMANOID_PARENTS[b] is not None:
            outliner_nodes[HUMANOID_PARENTS[b]]["children"].append(outliner_nodes[b])

    bb_doc = {
        "meta": {"format_version": "4.10", "model_format": "geckolib_model", "box_uv": False},
        "name": "ag_d_gate_c2_humanoid_v3",
        "model_identifier": "geometry.ag_d_gate_c2_humanoid_v3",
        "visible_box": [3, 3, 0], "resolution": {"width": TEX_W, "height": TEX_H},
        "elements": elements, "outliner": roots,
        "textures": [{
            "path": str(tex_path), "name": tex_path.name, "folder": "", "namespace": "", "id": "0",
            "width": TEX_W, "height": TEX_H, "uv_width": TEX_W, "uv_height": TEX_H,
            "particle": False, "use_as_default": True, "layers_enabled": False, "visible": True,
            "mode": "bitmap", "saved": True, "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, "gate_c2_v3.tex.0")),
            "source": f"data:image/png;base64,{tex_b64}",
        }],
        "animations": bb_anims,
    }
    bb_path = OUT_MODEL_DIR / "ag_d_gate_c2_humanoid_v3.bbmodel"
    bb_path.write_text(json.dumps(bb_doc, indent=2), encoding="utf-8")

    return {
        "geo_path": str(geo_path), "bbmodel_path": str(bb_path), "anim_path": str(anim_path), "texture_path": str(tex_path),
        "bones": len(geo_bones), "cubes": total_cubes, "uv_audit": uv_audit,
        "total_clips": len(stats), "clips": stats,
        "anatomical_assertions": "PASS (0 reversed knees, 0 backward elbows across all 20 clips)",
    }


if __name__ == "__main__":
    print("GATE_C2_ASSETS_DONE:", json.dumps(build_all_gate_c2_assets(), indent=2))
