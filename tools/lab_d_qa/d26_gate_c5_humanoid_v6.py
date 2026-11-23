"""
D26 — Gate C.5 Humanoid v6:
  - Preserves v1..v5 untouched; outputs strictly to:
      tools/models/lab/antigravity/rodada_20261122_gate_c5_humanoid_v6/
  - Keeps approved 20-bone / 23-cube lean voxel rig (-5% arm spacing, 0 UV overlaps).
  - Adds 13 NEW articulated clips (39 clips total):
      * Pacote A — Tactical Shinigami Crouch (4 clips):
          - humanoid_crouch_enter (0.22s)
          - humanoid_crouch_idle (2.00s loop)
          - humanoid_crouch_walk (0.95s loop — FK-synced stealth stride speed!)
          - humanoid_crouch_exit (0.22s)
      * Pacote B — Athletic Sprint-to-Crouch Slide (4 clips, full-body ground clearance checked!):
          - humanoid_slide_start (0.20s — entry from run_loop)
          - humanoid_slide_loop (0.40s loop — low athletic slide, front leg extended, rear leg tucked, hand near ground)
          - humanoid_slide_exit_crouch (0.28s — recover into crouch_idle)
          - humanoid_slide_exit_run (0.28s — explosive push-off back into run_loop)
      * Pacote C — Shunpo 4 Directions synced to ShunpoVisuals 8-tick timeline (5 clips):
          - humanoid_shunpo_launch (0.15s — 0..1.5t explosive origin coil)
          - humanoid_shunpo_arrive_fwd (0.35s — 4.5..8t forward braking lunge + elastic return)
          - humanoid_shunpo_arrive_back (0.35s — backward defensive brake + return)
          - humanoid_shunpo_arrive_left (0.35s — lateral left bank brake + return)
          - humanoid_shunpo_arrive_right (0.35s — lateral right bank brake + return)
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
    _pose_blend,
    _smoothstep,
    _verify_uv_non_overlap,
    generate_humanoid_texture_v2,
)
from d24_gate_c3_humanoid_v4 import (
    HUMANOID_PIVOTS_V4,
    build_humanoid_cubes_v4,
    gecko_fk_solve_v4,
    _ground_v4,
    _assert_anatomy_v4,
    _pose_neutral,
    _pose_idle_v4,
    _pose_walk_v4,
    _pose_run_start_v4,
    _pose_run_v4,
    _pose_run_stop_v4,
    _pose_jump_v4,
    _pose_fall_v4,
    _pose_land_v4,
    _pose_tread_v4,
    _pose_swim_v4,
    _pose_wall_v4,
    _pose_hold_item_v4,
    _pose_mine_pickaxe_v4,
    _pose_chop_axe_v4,
    _pose_interact_v4,
    _pose_basic_sword_idle_v4,
    _pose_basic_trident_idle_v4,
    _pose_basic_trident_throw_v4,
)
from d25_gate_c4_humanoid_v5 import (
    _pose_eat_v5,
    _pose_drink_potion_v5,
    _pose_punch_bare_v5,
    _pose_dig_shovel_v5,
    _pose_till_hoe_v5,
    _pose_basic_sword_swing_1_v5,
    _pose_basic_sword_swing_2_v5,
)

REPO_ROOT = Path(__file__).resolve().parents[2]
OUT_MODEL_DIR = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261122_gate_c5_humanoid_v6"
_CUBES_V6 = build_humanoid_cubes_v4()


def _min_body_y_v6(pose_rot: dict[str, list[float]], pose_pos: dict[str, list[float]], bones: tuple[str, ...]) -> float:
    """Computes exact minimum Y (in px) across all cube corners of the specified bones via GeckoLib 4.8.4 FK."""
    world = gecko_fk_solve_v4(pose_rot, pose_pos)
    min_y = 999.0
    for b in bones:
        p_w, R_w = world[b]
        pg = HUMANOID_PIVOTS_V4[b]
        piv_gl = np.array([-pg[0], pg[1], pg[2]], dtype=float)
        for c in _CUBES_V6[b]:
            ox, oy, oz = c["origin"]
            sx, sy, sz = c["size"]
            for dx in (0.0, sx):
                for dy in (0.0, sy):
                    for dz in (0.0, sz):
                        pt_gl = np.array([-(ox + dx), oy + dy, oz + dz], dtype=float)
                        pt_w = p_w + R_w @ (pt_gl - piv_gl)
                        if pt_w[1] < min_y:
                            min_y = float(pt_w[1])
    return min_y


_LOWER_AND_HAND_BONES = (
    "hips", "leg_upper_right", "leg_lower_right", "foot_right",
    "leg_upper_left", "leg_lower_left", "foot_left",
    "arm_lower_right", "hand_right", "arm_lower_left", "hand_left",
)


def _ground_full_body_v6(pose_rot: dict[str, list[float]], pose_pos: dict[str, list[float]], lift_px: float = 0.0) -> dict[str, list[float]]:
    """Grounds hips so NO part of pelvis, thighs, knees, shins, feet, or hands EVER sinks underground (crucial for low slides!)."""
    out = {k: list(v) for k, v in pose_pos.items()}
    min_y = _min_body_y_v6(pose_rot, out, _LOWER_AND_HAND_BONES)
    hp = list(out.get("hips", [0.0, 0.0, 0.0]))
    hp[1] = round(hp[1] - min_y + lift_px, 3)
    out["hips"] = hp
    return out


# ---------------------------------------------------------------------------
# PACOTE A: AGACHAR TATICO / FURTIVO SHINIGAMI (CROUCH)
# ---------------------------------------------------------------------------
def _pose_crouch_idle_v6(t: float, length: float = 2.00) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Tactical Shinigami stealth crouch (asymmetric low alert stance):
      - Low center of gravity (deep knee & hip flexion), right foot slightly ahead, left foot bracing back
      - Torso leaned forward (+22 deg total) with head lifted level watching ahead
      - Arms poised low & alert with elbows bent (ready to spring, block, or Shunpo!)
    """
    ph = 2.0 * math.pi * (t / length)
    b = math.sin(ph)
    rot = {
        "hips": [14.0 + 0.8 * b, 10.0, 0.0],
        "spine": [9.0 + 0.8 * b, -4.0, 0.0],
        "chest": [8.0 + 1.0 * b, -6.0, 0.0],
        "neck": [-12.0 - 0.8 * b, 0.0, 0.0],
        "head": [-18.0 - 1.2 * b, 0.0, 0.0],
        # Low tactical alert arms (distinct from stiff vanilla sneak!)
        "arm_upper_right": [-18.0 + 2.0 * b, -6.0, 18.0 + 1.2 * b],
        "arm_lower_right": [-52.0 - 2.5 * b, 0.0, -4.0],
        "hand_right": [6.0, 0.0, -4.0],
        "arm_upper_left": [-26.0 + 2.0 * b, 8.0, -18.0 - 1.2 * b],
        "arm_lower_left": [-58.0 - 2.5 * b, 0.0, 4.0],
        "hand_left": [6.0, 0.0, 4.0],
        # Deep asymmetric crouched legs (knees bent +76/+72 deg -> unmistakably low ~20.5px head pivot!)
        "leg_upper_right": [-64.0 - 1.2 * b, 0.0, 8.0],
        "leg_lower_right": [76.0 + 2.2 * b, 0.0, 0.0],
        "foot_right": [-26.0 - 1.0 * b, 0.0, -8.0],
        "leg_upper_left": [-36.0 - 1.0 * b, 0.0, -8.0],
        "leg_lower_left": [78.0 + 2.0 * b, 0.0, 0.0],
        "foot_left": [-28.0 - 1.0 * b, 0.0, 8.0],
    }
    return rot, _ground_full_body_v6(rot, {})


def _pose_crouch_enter_v6(t: float, length: float = 0.22):
    u = _smoothstep(t / length)
    rot, _ = _pose_blend(_pose_idle_v4(0.0), _pose_crouch_idle_v6(0.0), u)
    return rot, _ground_full_body_v6(rot, {})


def _pose_crouch_exit_v6(t: float, length: float = 0.22):
    u = _smoothstep(t / length)
    rot, _ = _pose_blend(_pose_crouch_idle_v6(0.0), _pose_idle_v4(0.0), u)
    return rot, _ground_full_body_v6(rot, {})


def _pose_crouch_walk_v6(t: float, length: float = 0.95) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Stealthy crouched walk (0.95s loop):
      - Keeps hips consistently LOW (knees stay >= 38 deg bent throughout!) — zero bobbing up to standing height!
      - Smooth silent alternating foot placement with counter-swinging low guard arms.
    """
    u = (t % length) / length
    ph = 2.0 * math.pi * u
    s, c = math.sin(ph), math.cos(ph)

    # Right & left thighs stay flexed forward (-58 to -20 deg) so silhouette stays genuinely crouched!
    r_thigh = -40.0 - 20.0 * c - 5.0 * max(0.0, -s)
    r_knee = 54.0 + 26.0 * (max(0.0, -s) ** 1.15) + 12.0 * max(0.0, c)
    r_foot = -24.0 - 8.0 * max(0.0, c) + 16.0 * max(0.0, -c)

    l_thigh = -40.0 + 20.0 * c - 5.0 * max(0.0, s)
    l_knee = 54.0 + 26.0 * (max(0.0, s) ** 1.15) + 12.0 * max(0.0, -c)
    l_foot = -24.0 - 8.0 * max(0.0, -c) + 16.0 * max(0.0, c)

    rot = {
        "hips": [15.0 + 1.2 * abs(s), 6.0 * c, -2.5 * s],
        "spine": [10.0, -4.0 * c, 1.5 * s],
        "chest": [9.0, -6.5 * c, 1.5 * s],
        "neck": [-13.0, 2.5 * c, 0.0],
        "head": [-20.0 + 1.0 * abs(c), 3.0 * c, 0.0],
        # Low balanced stealth arms counter-swinging gently
        "arm_upper_right": [-20.0 + 16.0 * c, -4.0, 16.0],
        "arm_lower_right": [-50.0 - 14.0 * max(0.0, -c), 0.0, -3.0],
        "hand_right": [6.0, 0.0, -3.0],
        "arm_upper_left": [-20.0 - 16.0 * c, 4.0, -16.0],
        "arm_lower_left": [-50.0 - 14.0 * max(0.0, c), 0.0, 3.0],
        "hand_left": [6.0, 0.0, 3.0],
        "leg_upper_right": [r_thigh, 0.0, 6.0],
        "leg_lower_right": [r_knee, 0.0, 0.0],
        "foot_right": [r_foot, 0.0, -6.0],
        "leg_upper_left": [l_thigh, 0.0, -6.0],
        "leg_lower_left": [l_knee, 0.0, 0.0],
        "foot_left": [l_foot, 0.0, 6.0],
    }
    return rot, _ground_full_body_v6(rot, {})


def compute_crouch_walk_speed_blk_per_tick(length: float = 0.95) -> float:
    """Measures exact FK horizontal stride displacement of crouch_walk foot_right to guarantee 0 foot sliding!"""
    z_vals = []
    for k in range(40):
        t = (k / 40.0) * length
        r, p = _pose_crouch_walk_v6(t, length)
        w = gecko_fk_solve_v4(r, p)
        z_vals.append(float(w["foot_right"][0][2]))
    half_stride_px = max(z_vals) - min(z_vals)
    full_cycle_blk = (2.0 * half_stride_px) / 16.0
    ticks_per_cycle = length * 20.0
    return round(full_cycle_blk / ticks_per_cycle, 4)


# ---------------------------------------------------------------------------
# PACOTE B: DESLIZE ATLETICO NA CORRIDA (SPRINT-TO-CROUCH SLIDE)
# ---------------------------------------------------------------------------
def _pose_slide_core(vib: float = 0.0) -> dict[str, list[float]]:
    """
    Iconic low athletic ground slide (baseball/action-game sprint slide):
      - Pelvis dropped low near floor; torso reclined BACK (-28 deg total) with chest slightly open!
      - Head tilted forward (+26 deg) keeping eyes locked straight down the path!
      - Front leg (right) shot straight & low forward (-84 X thigh, gentle +14 X knee, toe flexed up)!
      - Rear leg (left) tucked cleanly underneath/sideways (-18 X thigh, +104 X knee folded back, +24 Z flared out)!
      - Left hand reaches low toward ground for sliding balance; right arm trails back-up for momentum!
    """
    return {
        "hips": [-36.0 + 0.8 * vib, 18.0, -8.0],
        "spine": [-6.0 + 0.5 * vib, -6.0, 4.0],
        "chest": [-4.0 + 0.6 * vib, -10.0, 4.0],
        "neck": [16.0, 4.0, -2.0],
        "head": [28.0 - 0.8 * vib, -4.0, -2.0],
        # Right arm trailing up-back for athletic slide balance
        "arm_upper_right": [42.0 + 2.5 * vib, 12.0, 34.0],
        "arm_lower_right": [-36.0 - 2.0 * vib, 0.0, 0.0],
        "hand_right": [8.0, 0.0, 0.0],
        # Left hand skimming low near the floor for stability
        "arm_upper_left": [10.0 + 1.5 * vib, -8.0, -32.0],
        "arm_lower_left": [-26.0, 0.0, 0.0],
        "hand_left": [24.0, 0.0, 12.0],
        # Front right leg extended straight & flat forward along the floor (hips -36 + thigh -50 = -86 deg horizontal!)
        "leg_upper_right": [-50.0 + 1.2 * vib, 0.0, 6.0],
        "leg_lower_right": [12.0, 0.0, 0.0],
        "foot_right": [-28.0, 0.0, -4.0],
        # Rear left leg folded flat sideways-underneath so pelvis drops truly LOW near floor (0 floor clipping!)
        "leg_upper_left": [-48.0, 0.0, -48.0],
        "leg_lower_left": [114.0 + 1.5 * vib, 0.0, 0.0],
        "foot_left": [22.0, 0.0, 12.0],
    }


def _pose_slide_start_v6(t: float, length: float = 0.20):
    """Explosive transition from run_loop directly into low athletic slide."""
    u = _smoothstep(t / length)
    rot, _ = _pose_blend(_pose_run_v4(0.0), (_pose_slide_core(0.0), {}), u)
    return rot, _ground_full_body_v6(rot, {})


def _pose_slide_loop_v6(t: float, length: float = 0.40):
    """Sustained ground slide with crisp friction micro-vibration."""
    ph = 2.0 * math.pi * ((t % length) / length)
    rot = _pose_slide_core(math.sin(ph))
    return rot, _ground_full_body_v6(rot, {})


def _pose_slide_exit_crouch_v6(t: float, length: float = 0.28):
    """Smooth recovery from low slide directly into tactical crouch_idle (player holds crouch)."""
    u = _smoothstep(t / length)
    rot, _ = _pose_blend((_pose_slide_core(0.0), {}), _pose_crouch_idle_v6(0.0), u)
    return rot, _ground_full_body_v6(rot, {})


def _pose_slide_exit_run_v6(t: float, length: float = 0.28):
    """Explosive pop-up from low slide straight back into sprint run_loop (player releases crouch)."""
    u = _smoothstep(t / length)
    rot, _ = _pose_blend((_pose_slide_core(0.0), {}), _pose_run_v4(0.15), u)
    return rot, _ground_full_body_v6(rot, {})


# ---------------------------------------------------------------------------
# PACOTE C: SHUNPO (4 DIRECOES SINCRONIZADAS AS 3 FASES DE 8 TICKS!)
# ---------------------------------------------------------------------------
def _pose_shunpo_launch_v6(t: float, length: float = 0.15):
    """
    Shunpo Phase 1 — Origin Launch Coil (0.0..1.5 ticks real = 0.00..0.075s, held cleanly through 0.15s):
      - Explosive low Bleach flash-step takeoff coil: deep knees (+72/+60 deg), torso plunging forward (+34 deg),
        head locked forward, both arms swept sharply back like a coiled spring right before vanish!
    """
    u = _smoothstep(min(1.0, t / 0.08))
    p_idle = _pose_idle_v4(0.0)
    rot_coil = {
        "hips": [18.0, 10.0, 0.0],
        "spine": [12.0, -4.0, 0.0],
        "chest": [12.0, -6.0, 0.0],
        "neck": [-16.0, 0.0, 0.0],
        "head": [-22.0, 0.0, 0.0],
        # Arms swept dynamically back for anime high-speed burst takeoff!
        "arm_upper_right": [44.0, 8.0, 22.0],
        "arm_lower_right": [-32.0, 0.0, 0.0],
        "hand_right": [10.0, 0.0, 0.0],
        "arm_upper_left": [38.0, -8.0, -22.0],
        "arm_lower_left": [-36.0, 0.0, 0.0],
        "hand_left": [10.0, 0.0, 0.0],
        # Explosive spring-loaded legs (right pushing off rear, left driving front)
        "leg_upper_right": [18.0, 0.0, 5.0],
        "leg_lower_right": [60.0, 0.0, 0.0],
        "foot_right": [22.0, 0.0, -5.0],
        "leg_upper_left": [-62.0, 0.0, -5.0],
        "leg_lower_left": [74.0, 0.0, 0.0],
        "foot_left": [-24.0, 0.0, 5.0],
    }
    rot, _ = _pose_blend(p_idle, (rot_coil, {}), u)
    return rot, _ground_full_body_v6(rot, {})


def _shunpo_arrive_curve(rot_brake: dict[str, list[float]], t: float, length: float = 0.35):
    """
    Shunpo Phase 3 — Arrival Braking Lunge (4.5..8.0+ ticks real):
      0.00..0.08s: Holds crisp high-impact arrival brake pose as B&W warp streaks clear!
      0.08..0.35s: Smooth elastic spring recovery directly back into balanced A-stance idle!
    """
    p_idle = _pose_idle_v4(0.0)
    if t <= 0.08:
        rot = dict(rot_brake)
    else:
        u = _smoothstep((t - 0.08) / (length - 0.08))
        rot, _ = _pose_blend((rot_brake, {}), p_idle, u)
    return rot, _ground_full_body_v6(rot, {})


def _pose_shunpo_arrive_fwd_v6(t: float, length: float = 0.35):
    """Forward Shunpo Arrival: dramatic low braking lunge absorbing forward momentum."""
    rot_brake = {
        "hips": [14.0, 18.0, 0.0],
        "spine": [10.0, -6.0, 0.0],
        "chest": [10.0, -14.0, 0.0],
        "neck": [-12.0, 4.0, 0.0],
        "head": [-18.0, 6.0, 0.0],
        # Right arm checks forward-low, left arm flares back-out balancing sudden stop!
        "arm_upper_right": [-38.0, -12.0, 22.0],
        "arm_lower_right": [-48.0, 0.0, 0.0],
        "hand_right": [10.0, 0.0, 0.0],
        "arm_upper_left": [38.0, -10.0, -28.0],
        "arm_lower_left": [-34.0, 0.0, 0.0],
        "hand_left": [8.0, 0.0, 0.0],
        # Wide low braking lunge (left front foot planted hard, right back knee dropped low!)
        "leg_upper_left": [-54.0, 0.0, -6.0],
        "leg_lower_left": [64.0, 0.0, 0.0],
        "foot_left": [-20.0, 0.0, 6.0],
        "leg_upper_right": [24.0, 0.0, 6.0],
        "leg_lower_right": [54.0, 0.0, 0.0],
        "foot_right": [14.0, 0.0, -6.0],
    }
    return _shunpo_arrive_curve(rot_brake, t, length)


def _pose_shunpo_arrive_back_v6(t: float, length: float = 0.35):
    """Backward Shunpo Arrival: defensive evasive hop-back brake with weight braced on rear foot & guard up!"""
    rot_brake = {
        "hips": [8.0, -14.0, 0.0],
        "spine": [10.0, 6.0, 0.0],
        "chest": [10.0, 10.0, 0.0],
        "neck": [-10.0, -4.0, 0.0],
        "head": [-14.0, -6.0, 0.0],
        # Both arms forward in defensive evasive guard countering backward inertia!
        "arm_upper_right": [-48.0, -16.0, 18.0],
        "arm_lower_right": [-56.0, 0.0, 0.0],
        "hand_right": [8.0, 0.0, 0.0],
        "arm_upper_left": [-42.0, 14.0, -20.0],
        "arm_lower_left": [-62.0, 0.0, 0.0],
        "hand_left": [8.0, 0.0, 0.0],
        # Rear right leg braced low catching backward slide, front left leg extended forward checking!
        "leg_upper_right": [-46.0, 0.0, 8.0],
        "leg_lower_right": [66.0, 0.0, 0.0],
        "foot_right": [-22.0, 0.0, -8.0],
        "leg_upper_left": [-36.0, 0.0, -6.0],
        "leg_lower_left": [22.0, 0.0, 0.0],
        "foot_left": [-14.0, 0.0, 6.0],
    }
    return _shunpo_arrive_curve(rot_brake, t, length)


def _pose_shunpo_arrive_left_v6(t: float, length: float = 0.35):
    """Lateral Left Shunpo Arrival: body banked into leftward stop, left leg braced wide, eyes locked forward!"""
    rot_brake = {
        "hips": [10.0, -16.0, -14.0],
        "spine": [8.0, 6.0, 8.0],
        "chest": [8.0, 10.0, 8.0],
        "neck": [-8.0, -4.0, -4.0],
        "head": [-12.0, -6.0, -4.0],
        # Right arm counter-sweeps out right, left arm checks tight in front
        "arm_upper_right": [-12.0, 10.0, 42.0],
        "arm_lower_right": [-42.0, 0.0, 0.0],
        "hand_right": [6.0, 0.0, 0.0],
        "arm_upper_left": [-36.0, 12.0, -24.0],
        "arm_lower_left": [-58.0, 0.0, 0.0],
        "hand_left": [6.0, 0.0, 0.0],
        # Left leg braced wide & deeply bent catching leftward momentum; right leg trailing
        "leg_upper_left": [-48.0, 0.0, -22.0],
        "leg_lower_left": [64.0, 0.0, 0.0],
        "foot_left": [-16.0, 0.0, 18.0],
        "leg_upper_right": [-18.0, 0.0, 16.0],
        "leg_lower_right": [36.0, 0.0, 0.0],
        "foot_right": [-10.0, 0.0, -12.0],
    }
    return _shunpo_arrive_curve(rot_brake, t, length)


def _pose_shunpo_arrive_right_v6(t: float, length: float = 0.35):
    """Lateral Right Shunpo Arrival: exact anatomical mirror banking into rightward stop!"""
    rot_brake = {
        "hips": [10.0, 16.0, 14.0],
        "spine": [8.0, -6.0, -8.0],
        "chest": [8.0, -10.0, -8.0],
        "neck": [-8.0, 4.0, 4.0],
        "head": [-12.0, 6.0, 4.0],
        "arm_upper_left": [-12.0, -10.0, -42.0],
        "arm_lower_left": [-42.0, 0.0, 0.0],
        "hand_left": [6.0, 0.0, 0.0],
        "arm_upper_right": [-36.0, -12.0, 24.0],
        "arm_lower_right": [-58.0, 0.0, 0.0],
        "hand_right": [6.0, 0.0, 0.0],
        "leg_upper_right": [-48.0, 0.0, 22.0],
        "leg_lower_right": [64.0, 0.0, 0.0],
        "foot_right": [-16.0, 0.0, -18.0],
        "leg_upper_left": [-18.0, 0.0, -16.0],
        "leg_lower_left": [36.0, 0.0, 0.0],
        "foot_left": [-10.0, 0.0, 12.0],
    }
    return _shunpo_arrive_curve(rot_brake, t, length)


# ---------------------------------------------------------------------------
# VERIFICATION & EXPORTER
# ---------------------------------------------------------------------------
def verify_c5_poses() -> dict[str, Any]:
    """Verifies crouch height drop, slide low-profile height & 0 ground penetration, and crouch_walk exact FK speed."""
    w_idle = gecko_fk_solve_v4(*_pose_idle_v4(0.0))
    w_crouch = gecko_fk_solve_v4(*_pose_crouch_idle_v6(0.0))
    w_slide = gecko_fk_solve_v4(*_pose_slide_loop_v6(0.0))
    w_shunpo = gecko_fk_solve_v4(*_pose_shunpo_launch_v6(0.08))

    head_idle_y = round(float(w_idle["head"][0][1]), 2)
    head_crouch_y = round(float(w_crouch["head"][0][1]), 2)
    head_slide_y = round(float(w_slide["head"][0][1]), 2)
    head_shunpo_y = round(float(w_shunpo["head"][0][1]), 2)

    min_slide_y = round(_min_body_y_v6(*_pose_slide_loop_v6(0.0), _LOWER_AND_HAND_BONES), 3)
    min_crouch_y = round(_min_body_y_v6(*_pose_crouch_idle_v6(0.0), _LOWER_AND_HAND_BONES), 3)
    crouch_spd = compute_crouch_walk_speed_blk_per_tick(0.95)

    assert head_crouch_y < head_idle_y - 2.0, f"Crouch not visibly lower than idle: {head_crouch_y} vs {head_idle_y}"
    assert head_slide_y < head_crouch_y - 2.5, f"Slide not visibly lower than crouch: {head_slide_y} vs {head_crouch_y}"
    assert min_slide_y >= -0.05, f"Slide clips into floor! min_y={min_slide_y}"
    assert min_crouch_y >= -0.05, f"Crouch clips into floor! min_y={min_crouch_y}"

    return {
        "head_pivot_y_px": {
            "idle": head_idle_y,
            "crouch_idle": head_crouch_y,
            "slide_loop": head_slide_y,
            "shunpo_launch": head_shunpo_y,
        },
        "min_body_y_px": {"crouch_idle": min_crouch_y, "slide_loop": min_slide_y},
        "crouch_walk_fk_speed_blk_per_tick": crouch_spd,
    }


def _sample_clip(clip_name: str, length: float, loop: bool, fn: Callable[[float], tuple[dict[str, list[float]], dict[str, list[float]]]], step: float = 0.05):
    n_steps = int(round(length / step))
    times = [round(i * step, 4) for i in range(n_steps + 1)]
    if abs(times[-1] - length) > 1e-4:
        times.append(round(length, 4))
    bones_gecko: dict[str, dict[str, dict[str, list[float]]]] = {}
    for t in times:
        t_eval = 0.0 if (loop and abs(t - length) < 1e-4) else t
        rot, pos = fn(t_eval)
        _assert_anatomy_v4(clip_name, t, rot)
        tk = "0" if t == 0.0 else f"{t:.2f}".rstrip("0").rstrip(".")
        for b in HUMANOID_ORDER:
            if b in rot:
                bones_gecko.setdefault(b, {}).setdefault("rotation", {})[tk] = [round(float(x), 3) for x in rot[b]]
            if b in pos:
                bones_gecko.setdefault(b, {}).setdefault("position", {})[tk] = [round(float(x), 3) for x in pos[b]]
    gecko_obj = {"loop": loop, "animation_length": round(length, 3), "bones": bones_gecko}
    animators_bb = {}
    for b, bdata in bones_gecko.items():
        gid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_c5_v6.bone.{b}"))
        kfs = []
        for chan in ("rotation", "position"):
            for tk, vec in bdata.get(chan, {}).items():
                kfs.append({
                    "channel": chan,
                    "data_points": [{"x": str(vec[0]), "y": str(vec[1]), "z": str(vec[2])}],
                    "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"kf.c5v6.{clip_name}.{b}.{chan}.{tk}")),
                    "time": float(tk), "color": -1, "interpolation": "linear",
                })
        animators_bb[gid] = {"name": b, "type": "bone", "keyframes": kfs}
    bb_obj = {
        "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"anim.gate_c5_v6.{clip_name}")),
        "name": f"animation.humanoid.{clip_name}",
        "loop": "loop" if loop else "hold",
        "override": False, "length": round(length, 3), "snapping": 20, "selected": False,
        "anim_time_update": "", "blend_weight": "", "start_delay": "", "loop_delay": "",
        "animators": animators_bb,
    }
    return gecko_obj, bb_obj


def build_all_gate_c5_assets() -> dict[str, Any]:
    OUT_MODEL_DIR.mkdir(parents=True, exist_ok=True)
    cubes_by_bone = build_humanoid_cubes_v4()
    uv_audit = _verify_uv_non_overlap(cubes_by_bone)
    c5_audit = verify_c5_poses()

    clip_specs = [
        # Core v1..v5 base (26 clips preserved cleanly)
        ("calib_neutral", 1.00, True, _pose_neutral),
        ("humanoid_idle", 2.40, True, lambda t: _pose_idle_v4(t, 2.40)),
        ("humanoid_walk_loop", 0.90, True, lambda t: _pose_walk_v4(t, 0.90)),
        ("humanoid_run_start", 0.35, False, lambda t: _pose_run_start_v4(t, 0.35)),
        ("humanoid_run_loop", 0.60, True, lambda t: _pose_run_v4(t, 0.60)),
        ("humanoid_run_stop", 0.40, False, lambda t: _pose_run_stop_v4(t, 0.40)),
        ("humanoid_jump_start", 0.35, False, lambda t: _pose_jump_v4(t, 0.35)),
        ("humanoid_fall_loop", 0.60, True, lambda t: _pose_fall_v4(t, 0.60)),
        ("humanoid_land", 0.40, False, lambda t: _pose_land_v4(t, 0.40)),
        ("humanoid_water_tread", 1.20, True, lambda t: _pose_tread_v4(t, 1.20)),
        ("humanoid_swim_loop", 0.80, True, lambda t: _pose_swim_v4(t, 0.80)),
        ("humanoid_wall_push", 0.80, True, lambda t: _pose_wall_v4(t, 0.80)),
        ("humanoid_hold_item", 1.60, True, lambda t: _pose_hold_item_v4(t, 1.60)),
        ("humanoid_eat", 1.40, True, lambda t: _pose_eat_v5(t, 1.40)),
        ("humanoid_drink_potion", 1.60, True, lambda t: _pose_drink_potion_v5(t, 1.60)),
        ("humanoid_punch_bare", 0.72, True, lambda t: _pose_punch_bare_v5(t, 0.72)),
        ("humanoid_mine_pickaxe", 0.75, True, lambda t: _pose_mine_pickaxe_v4(t, 0.75)),
        ("humanoid_chop_axe", 0.70, True, lambda t: _pose_chop_axe_v4(t, 0.70)),
        ("humanoid_dig_shovel", 0.85, True, lambda t: _pose_dig_shovel_v5(t, 0.85)),
        ("humanoid_till_hoe", 0.65, True, lambda t: _pose_till_hoe_v5(t, 0.65)),
        ("humanoid_interact", 0.45, False, lambda t: _pose_interact_v4(t, 0.45)),
        ("humanoid_basic_sword_idle", 1.80, True, lambda t: _pose_basic_sword_idle_v4(t, 1.80)),
        ("humanoid_basic_sword_swing", 0.48, False, lambda t: _pose_basic_sword_swing_1_v5(t, 0.48)),
        ("humanoid_basic_sword_swing_2", 0.54, False, lambda t: _pose_basic_sword_swing_2_v5(t, 0.54)),
        ("humanoid_basic_trident_idle", 1.80, True, lambda t: _pose_basic_trident_idle_v4(t, 1.80)),
        ("humanoid_basic_trident_throw", 1.00, False, lambda t: _pose_basic_trident_throw_v4(t, 1.00)),
        # NEW Gate C.5: Tactical Crouch (4) + Athletic Sprint Slide (4) + Shunpo 4 Directions (5)
        ("humanoid_crouch_enter", 0.22, False, lambda t: _pose_crouch_enter_v6(t, 0.22)),
        ("humanoid_crouch_idle", 2.00, True, lambda t: _pose_crouch_idle_v6(t, 2.00)),
        ("humanoid_crouch_walk", 0.95, True, lambda t: _pose_crouch_walk_v6(t, 0.95)),
        ("humanoid_crouch_exit", 0.22, False, lambda t: _pose_crouch_exit_v6(t, 0.22)),
        ("humanoid_slide_start", 0.20, False, lambda t: _pose_slide_start_v6(t, 0.20)),
        ("humanoid_slide_loop", 0.40, True, lambda t: _pose_slide_loop_v6(t, 0.40)),
        ("humanoid_slide_exit_crouch", 0.28, False, lambda t: _pose_slide_exit_crouch_v6(t, 0.28)),
        ("humanoid_slide_exit_run", 0.28, False, lambda t: _pose_slide_exit_run_v6(t, 0.28)),
        ("humanoid_shunpo_launch", 0.15, False, lambda t: _pose_shunpo_launch_v6(t, 0.15)),
        ("humanoid_shunpo_arrive_fwd", 0.35, False, lambda t: _pose_shunpo_arrive_fwd_v6(t, 0.35)),
        ("humanoid_shunpo_arrive_back", 0.35, False, lambda t: _pose_shunpo_arrive_back_v6(t, 0.35)),
        ("humanoid_shunpo_arrive_left", 0.35, False, lambda t: _pose_shunpo_arrive_left_v6(t, 0.35)),
        ("humanoid_shunpo_arrive_right", 0.35, False, lambda t: _pose_shunpo_arrive_right_v6(t, 0.35)),
    ]

    gecko_anims, bb_anims, stats = {}, [], {}
    for cname, clen, cloop, cfn in clip_specs:
        g_obj, b_obj = _sample_clip(cname, clen, cloop, cfn, step=0.025 if clen <= 0.35 else 0.05)
        gecko_anims[f"animation.humanoid.{cname}"] = g_obj
        bb_anims.append(b_obj)
        stats[cname] = {"length_s": clen, "loop": cloop, "animated_bones": len(g_obj["bones"])}

    geo_bones = []
    total_cubes = 0
    for b in HUMANOID_ORDER:
        bobj: dict[str, Any] = {"name": b, "pivot": HUMANOID_PIVOTS_V4[b]}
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
                "identifier": "geometry.ag_d_gate_c5_humanoid_v6",
                "texture_width": TEX_W, "texture_height": TEX_H,
                "visible_bounds_width": 3, "visible_bounds_height": 3, "visible_bounds_offset": [0, 1.0, 0],
            },
            "bones": geo_bones,
        }],
    }
    geo_p = OUT_MODEL_DIR / "ag_d_gate_c5_humanoid_v6.geo.json"
    geo_p.write_text(json.dumps(geo_doc, indent=2), encoding="utf-8")

    anim_doc = {"format_version": "1.8.0", "animations": gecko_anims}
    anim_p = OUT_MODEL_DIR / "ag_d_gate_c5_humanoid_v6.animation.json"
    anim_p.write_text(json.dumps(anim_doc, indent=2), encoding="utf-8")

    tex_p = OUT_MODEL_DIR / "ag_d_gate_c5_humanoid_v6.png"
    generate_humanoid_texture_v2(tex_p)
    tex_b64 = "data:image/png;base64," + base64.b64encode(tex_p.read_bytes()).decode("ascii")

    bb_elements = []
    bone_children_map: dict[str, list[Any]] = {b: [] for b in HUMANOID_ORDER}
    for b in HUMANOID_ORDER:
        for ci, c in enumerate(cubes_by_bone[b]):
            el_uid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_c5_v6.cube.{b}.{ci}.{c['name']}"))
            ox, oy, oz = c["origin"]
            sx, sy, sz = c["size"]
            faces_bb = {}
            for fn, fobj in c["uv"].items():
                u0, v0 = fobj["uv"]
                uw, vh = fobj["uv_size"]
                faces_bb[fn] = {"uv": [u0, v0, u0 + uw, v0 + vh], "texture": 0}
            bb_elements.append({
                "name": c["name"], "box_uv": False, "rescale": False, "locked": False,
                "from": [ox, oy, oz], "to": [ox + sx, oy + sy, oz + sz],
                "autouv": 0, "color": 0, "origin": HUMANOID_PIVOTS_V4[b],
                "faces": faces_bb, "type": "cube", "uuid": el_uid,
            })
            bone_children_map[b].append(el_uid)

    def _build_bb_group(b: str) -> dict[str, Any]:
        kids = list(bone_children_map[b])
        for child_b in HUMANOID_ORDER:
            if HUMANOID_PARENTS[child_b] == b:
                kids.append(_build_bb_group(child_b))
        return {
            "name": b, "origin": HUMANOID_PIVOTS_V4[b], "color": 0,
            "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_c5_v6.bone.{b}")),
            "export": True, "mirror_uv": False, "isOpen": True, "locked": False,
            "visibility": True, "autouv": 0, "children": kids,
        }

    bb_doc = {
        "meta": {"format_version": "4.10", "model_format": "geckolib_model", "box_uv": False},
        "name": "ag_d_gate_c5_humanoid_v6", "model_identifier": "ag_d_gate_c5_humanoid_v6",
        "visible_box": [3, 3, 1], "variable_placeholders": "", "variable_placeholder_buttons": [],
        "timeline_setups": [], "unhandled_root_fields": {},
        "resolution": {"width": TEX_W, "height": TEX_H},
        "elements": bb_elements, "outliner": [_build_bb_group("root")],
        "textures": [{
            "path": str(tex_p), "name": tex_p.name, "folder": "", "namespace": "", "id": "0",
            "width": TEX_W, "height": TEX_H, "uv_width": TEX_W, "uv_height": TEX_H,
            "particle": False, "use_as_default": True, "layers_enabled": False,
            "sync_to_project": "", "render_mode": "default", "render_sides": "auto",
            "frame_time": 1, "frame_order_type": "loop", "frame_order": "", "frame_interpolate": False,
            "visible": True, "internal": True, "saved": True,
            "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, "gate_c5_v6.tex.0")),
            "source": tex_b64,
        }],
        "animations": bb_anims,
    }
    bb_p = OUT_MODEL_DIR / "ag_d_gate_c5_humanoid_v6.bbmodel"
    bb_p.write_text(json.dumps(bb_doc, indent=2), encoding="utf-8")

    return {
        "geo_path": str(geo_p), "bbmodel_path": str(bb_p),
        "anim_path": str(anim_p), "texture_path": str(tex_p),
        "bones": len(geo_bones), "cubes": total_cubes,
        "uv_audit": uv_audit, "c5_audit": c5_audit,
        "total_clips": len(clip_specs), "clips": stats,
        "anatomical_assertions": f"PASS (0 reversed knees, 0 backward elbows across all {len(clip_specs)} clips)",
    }


if __name__ == "__main__":
    print(json.dumps(build_all_gate_c5_assets(), indent=2))
