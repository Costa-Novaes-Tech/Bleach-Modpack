"""
D11 Motion Library: Biomechanically Articulated Spear Combat System
Generates:
1. `spear_guard_idle` (40 ticks loop, natural breathing, subtle weight shift, zero snap)
2. `spear_combo_1_thrust` (20 ticks, single-handed thrust with counterweight recoil)
3. `spear_combo_2_spin_downcut` (26 ticks, 1H spin, visible regrip, 2H diagonal downcut)
4. `spear_combo_3_rising_cut` (20 ticks, ascending diagonal continuation cut)
5. `spear_combo_4_tornado` (30 ticks, 360° horizontal sweeping perimeter)
6. `spear_combo_5_overhead_slam` (26 ticks, overhead loading, downward drive, floor impact)
7. `spear_combo_1_to_5_preview` (132 ticks continuous 6.6s combo chain)
8-13. Locomotion clips (`run_start`, `run_loop`, `run_stop`, `jump_start`, `fall_loop`, `land`).
"""

from __future__ import annotations

import copy
import json
import math
import uuid
from pathlib import Path
from typing import Any

import numpy as np

from d9_rig_and_weapons import (
    RIG_ORIGINS,
    SOLE_LOCAL_OFFSETS_L,
    SOLE_LOCAL_OFFSETS_R,
    compute_sole_contact_y,
    fk_solve,
    rot_zyx_matrix,
    solve_left_arm_ik_to_point,
    solve_leg_pose_to_foot_world,
)
from d10_motion_v4 import (
    _rdp_prune_series,
    _solve_left_arm_clear_v4,
    export_geckolib_animation_json,
    frames_to_anim_dict_compact,
    inject_anims_into_bbmodel_v4,
    lerp_angle_dict,
    smoothstep01,
)
from d11_rig_spear import (
    DESIGN_LAB_SPEAR_DIR,
    SPEAR_LEAD_GRIP_LOCAL,
    SPEAR_REAR_GRIP_LOCAL,
    SPEAR_TIP_LOCAL,
    build_v5_spear_model,
)

STAND_ANKLE_L = [-1.9, 0.0, 0.0]
STAND_ANKLE_R = [1.9, 0.0, 0.0]


def _solve_grounded_stance(
    hips_y: float,
    foot_l_xz: tuple[float, float],
    foot_r_xz: tuple[float, float],
    foot_l_rot: list[float] | None = None,
    foot_r_rot: list[float] | None = None,
    hips_rot: list[float] | None = None,
) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Solve grounded humanoid legs with planted soles."""
    r: dict[str, list[float]] = {}
    p: dict[str, list[float]] = {}

    h_rot = tuple(hips_rot or [0.0, 0.0, 0.0])
    r["hips"] = list(h_rot)
    p["hips"] = [0.0, hips_y, 0.0]

    # Hip joint world positions (origins: left = -1.9, 12.0, 0; right = 1.9, 12.0, 0)
    hip_world_l = np.array([-1.9, 12.0 + hips_y, 0.0])
    hip_world_r = np.array([1.9, 12.0 + hips_y, 0.0])

    # Target ankle world positions (ankle rests at Y=1.5 so sole is at Y=0.0)
    target_l = np.array([foot_l_xz[0], 1.5, foot_l_xz[1]])
    target_r = np.array([foot_r_xz[0], 1.5, foot_r_xz[1]])

    thigh_l, knee_l, foot_l = solve_leg_pose_to_foot_world(hip_world_l, target_l, h_rot)
    thigh_r, knee_r, foot_r = solve_leg_pose_to_foot_world(hip_world_r, target_r, h_rot)

    if foot_l_rot is not None:
        foot_l = foot_l_rot
    if foot_r_rot is not None:
        foot_r = foot_r_rot

    r["leg_upper_left"] = thigh_l
    r["leg_lower_left"] = knee_l
    r["foot_left"] = foot_l

    r["leg_upper_right"] = thigh_r
    r["leg_lower_right"] = knee_r
    r["foot_right"] = foot_r

    return r, p


def _solve_spear_2h(
    pose_rot: dict[str, list[float]],
    pose_pos: dict[str, list[float]],
    lead_grip_local: list[float] | None = None,
    elbow_bias: float = -12.0,
) -> None:
    """Position left arm onto spear shaft at `lead_grip_local` relative to socket_weapon_right."""
    grip = lead_grip_local or SPEAR_LEAD_GRIP_LOCAL
    fk = fk_solve(pose_rot, pose_pos)
    p_soc, R_soc = fk["socket_weapon_right"]
    target_world = p_soc + R_soc @ np.array(grip)
    _solve_left_arm_clear_v4(pose_rot, pose_pos, target_world, elbow_outward_bias=elbow_bias)


# ---------------------------------------------------------------------------
# 1. SPEAR GUARD IDLE (40 ticks = 2.0s, loop=True)
# ---------------------------------------------------------------------------
def build_spear_guard_idle(duration: float = 2.0, n_frames: int = 41) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = i * (duration / (n_frames - 1))
        u = t / duration
        sin_u = math.sin(2.0 * math.pi * u)
        cos_u = math.cos(2.0 * math.pi * u)

        # Staggered athletic stance: left foot forward, right foot rear
        hips_y = -0.75 + 0.08 * sin_u
        foot_l_xz = (-3.2, -3.2)
        foot_r_xz = (3.2, 3.2)
        hips_rot = [1.5 * sin_u, 4.0 + 1.0 * cos_u, 0.5 * sin_u]

        r, p = _solve_grounded_stance(hips_y, foot_l_xz, foot_r_xz, hips_rot=hips_rot)

        # Spine and chest breathing
        r["spine"] = [0.5 * sin_u, 1.5 + 0.5 * cos_u, 0.0]
        r["chest"] = [1.2 + 1.8 * sin_u, 3.0 + 1.2 * cos_u, 0.5 * sin_u]
        r["neck"] = [-0.5 * sin_u, -1.0 * cos_u, 0.0]
        r["head"] = [-0.8 * sin_u, -2.0 - 0.5 * cos_u, 0.0]

        # Right arm holds spear rear grip in live Chudan orientation
        r["shoulder_right"] = [1.0 + 1.2 * sin_u, 14.0, 2.0 + 0.5 * sin_u]
        r["arm_upper_right"] = [28.0 + 1.5 * sin_u, 16.0 + 1.0 * cos_u, -6.0]
        r["arm_lower_right"] = [62.0 + 1.0 * sin_u, 0.0, 0.0]
        r["hand_right"] = [-18.0 + 0.5 * sin_u, -14.0, 0.0]

        # Left arm dynamically solves onto front spear shaft
        r["shoulder_left"] = [0.8 + 1.0 * sin_u, -12.0, -1.5]
        _solve_spear_2h(r, p, lead_grip_local=[-0.2, 0.1, -7.6])

        frames.append((t, r, p))
    return frames


# ---------------------------------------------------------------------------
# 2. SPEAR COMBO 1: 1-HANDED THRUST (20 ticks = 1.0s, loop=False)
# ---------------------------------------------------------------------------
def build_spear_combo_1_thrust(duration: float = 1.0, n_frames: int = 21) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = i * (duration / (n_frames - 1))
        # Phases:
        # 0.00..0.15s (ticks 0..3): Preparation/Coil
        # 0.15..0.45s (ticks 4..9): Explosive impulse
        # 0.45..0.55s (ticks 9..11): Peak penetration & full extension
        # 0.55..0.80s (ticks 11..16): Controlled retraction
        # 0.80..1.00s (ticks 16..20): Recovery into lateral gather for combo 2

        if t < 0.15:
            # Coil back
            p_u = smoothstep01(t / 0.15)
            hips_y = -0.75 - 0.25 * p_u
            hips_ry = 4.0 + 10.0 * p_u
            chest_ry = 3.0 + 15.0 * p_u
            chest_rx = 1.2 - 3.0 * p_u
            r_sh_y = 14.0 - 6.0 * p_u
            r_arm_rx = 28.0 - 32.0 * p_u
            r_arm_ry = 16.0 + 8.0 * p_u
            r_elbow = 62.0 + 20.0 * p_u
            r_hand_rx = -18.0 - 12.0 * p_u

            # Left arm releases shaft, pulling back to ribs as counterweight
            l_sh_ry = -12.0 + 18.0 * p_u
            l_arm_rx = 15.0 - 25.0 * p_u
            l_arm_ry = -10.0 - 12.0 * p_u
            l_elbow = 40.0 + 35.0 * p_u
            l_hand_rx = -10.0
        elif t < 0.45:
            # Thrust impulse
            p_u = smoothstep01((t - 0.15) / 0.30)
            hips_y = -1.0 + 0.15 * p_u
            hips_ry = 14.0 - 24.0 * p_u
            chest_ry = 18.0 - 38.0 * p_u
            chest_rx = -1.8 + 12.0 * p_u
            r_sh_y = 8.0 + 16.0 * p_u
            r_arm_rx = -4.0 + 78.0 * p_u
            r_arm_ry = 24.0 - 18.0 * p_u
            r_elbow = 82.0 - 68.0 * p_u  # Extends forward
            r_hand_rx = -30.0 + 18.0 * p_u

            # Left arm counterbalances backward
            l_sh_ry = 6.0 + 8.0 * p_u
            l_arm_rx = -10.0 - 22.0 * p_u
            l_arm_ry = -22.0 - 8.0 * p_u
            l_elbow = 75.0 - 25.0 * p_u
            l_hand_rx = -10.0
        elif t < 0.55:
            # Peak extension hold
            p_u = (t - 0.45) / 0.10
            hips_y = -0.85
            hips_ry = -10.0
            chest_ry = -20.0
            chest_rx = 10.2
            r_sh_y = 24.0
            r_arm_rx = 74.0 + 2.0 * math.sin(p_u * math.pi)
            r_arm_ry = 6.0
            r_elbow = 14.0  # slight biomechanical bend
            r_hand_rx = -12.0
            l_sh_ry = 14.0
            l_arm_rx = -32.0
            l_arm_ry = -30.0
            l_elbow = 50.0
            l_hand_rx = -10.0
        elif t < 0.80:
            # Retraction
            p_u = smoothstep01((t - 0.55) / 0.25)
            hips_y = -0.85 + 0.10 * p_u
            hips_ry = -10.0 + 18.0 * p_u
            chest_ry = -20.0 + 28.0 * p_u
            chest_rx = 10.2 - 8.0 * p_u
            r_sh_y = 24.0 - 12.0 * p_u
            r_arm_rx = 74.0 - 52.0 * p_u
            r_arm_ry = 6.0 + 18.0 * p_u
            r_elbow = 14.0 + 38.0 * p_u
            r_hand_rx = -12.0 - 8.0 * p_u
            l_sh_ry = 14.0 - 16.0 * p_u
            l_arm_rx = -32.0 + 30.0 * p_u
            l_arm_ry = -30.0 + 20.0 * p_u
            l_elbow = 50.0 - 15.0 * p_u
            l_hand_rx = -10.0
        else:
            # Recovery to lateral gather for combo 2
            p_u = smoothstep01((t - 0.80) / 0.20)
            hips_y = -0.75 - 0.15 * p_u
            hips_ry = 8.0 + 12.0 * p_u
            chest_ry = 8.0 + 16.0 * p_u
            chest_rx = 2.2 - 1.0 * p_u
            r_sh_y = 12.0 + 6.0 * p_u
            r_arm_rx = 22.0 - 24.0 * p_u
            r_arm_ry = 24.0 + 12.0 * p_u
            r_elbow = 52.0 - 18.0 * p_u
            r_hand_rx = -20.0 + 6.0 * p_u
            l_sh_ry = -2.0 - 6.0 * p_u
            l_arm_rx = -2.0 + 16.0 * p_u
            l_arm_ry = -10.0 - 4.0 * p_u
            l_elbow = 35.0 + 10.0 * p_u
            l_hand_rx = -10.0

        r, p = _solve_grounded_stance(hips_y, (-3.2, -3.2), (3.2, 3.2), hips_rot=[0.0, hips_ry, 0.0])
        r["spine"] = [0.0, 0.4 * chest_ry, 0.0]
        r["chest"] = [chest_rx, chest_ry, 0.0]
        r["neck"] = [0.0, -0.4 * chest_ry, 0.0]
        r["head"] = [0.0, -0.6 * chest_ry, 0.0]

        r["shoulder_right"] = [2.0, r_sh_y, 2.0]
        r["arm_upper_right"] = [r_arm_rx, r_arm_ry, -4.0]
        r["arm_lower_right"] = [r_elbow, 0.0, 0.0]
        r["hand_right"] = [r_hand_rx, -12.0, 0.0]

        r["shoulder_left"] = [1.0, l_sh_ry, -2.0]
        r["arm_upper_left"] = [l_arm_rx, l_arm_ry, -12.0]
        r["arm_lower_left"] = [l_elbow, 0.0, 0.0]
        r["hand_left"] = [l_hand_rx, 8.0, 0.0]

        frames.append((t, r, p))
    return frames


# ---------------------------------------------------------------------------
# 3. SPEAR COMBO 2: SPIN & DOWNWARD CUT (26 ticks = 1.3s, loop=False)
# ---------------------------------------------------------------------------
def build_spear_combo_2_spin_downcut(duration: float = 1.3, n_frames: int = 27) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = i * (duration / (n_frames - 1))
        # Phases:
        # 0.00..0.25s (ticks 0..5): Preparation & lateral sweep
        # 0.25..0.65s (ticks 5..13): 1-handed spin of the spear shaft
        # 0.65..0.85s (ticks 13..17): Regrip (left hand closes on front shaft)
        # 0.85..1.10s (ticks 17..22): 2-handed descending diagonal cut
        # 1.10..1.30s (ticks 22..26): Follow-through low on left flank

        if t < 0.25:
            # Lateral gather
            p_u = smoothstep01(t / 0.25)
            hips_y = -0.90
            hips_ry = 20.0 + 8.0 * p_u
            chest_ry = 24.0 + 12.0 * p_u
            chest_rx = 1.2
            r_sh = [3.0, 18.0, 4.0]
            r_arm = [-2.0 - 18.0 * p_u, 36.0 + 8.0 * p_u, 14.0]
            r_elbow = [34.0 - 10.0 * p_u, 0.0, 0.0]
            r_hand = [-14.0, -18.0, 0.0]
            l_free = True
            l_target_mix = 0.0
        elif t < 0.65:
            # 1H Spin arc: spear rotates through shoulder & wrist
            p_u = (t - 0.25) / 0.40
            spin_ang = p_u * math.pi
            hips_y = -0.90 + 0.15 * math.sin(spin_ang)
            hips_ry = 28.0 - 20.0 * p_u
            chest_ry = 36.0 - 24.0 * p_u
            chest_rx = 1.2 + 6.0 * math.sin(spin_ang)
            r_sh = [3.0 + 8.0 * math.sin(spin_ang), 18.0 + 6.0 * math.cos(spin_ang), 4.0]
            # Arm rotates through high arch
            r_arm = [-20.0 + 115.0 * p_u, 44.0 - 30.0 * p_u, 14.0 - 18.0 * p_u]
            r_elbow = [24.0 + 38.0 * math.sin(spin_ang), 0.0, 0.0]
            r_hand = [-14.0 + 26.0 * math.sin(spin_ang), -18.0 + 10.0 * p_u, 0.0]
            l_free = True
            l_target_mix = smoothstep01(max(0.0, (p_u - 0.6) / 0.4))  # Starts reaching for shaft
        elif t < 0.85:
            # Regrip phase: Left hand locks firmly onto forward shaft at high prep
            p_u = smoothstep01((t - 0.65) / 0.20)
            hips_y = -0.85 - 0.20 * p_u
            hips_ry = 8.0 + 6.0 * p_u
            chest_ry = 12.0 + 10.0 * p_u
            chest_rx = 7.2 - 2.0 * p_u
            r_sh = [11.0 - 2.0 * p_u, 12.0, 2.0]
            r_arm = [95.0 + 8.0 * p_u, 14.0 - 4.0 * p_u, -4.0]
            r_elbow = [62.0 - 8.0 * p_u, 0.0, 0.0]
            r_hand = [12.0 - 4.0 * p_u, -8.0, 0.0]
            l_free = False
            l_target_mix = 1.0
        elif t < 1.10:
            # 2-Handed Downward Diagonal Cut
            p_u = smoothstep01((t - 0.85) / 0.25)
            hips_y = -1.05 - 0.20 * math.sin(p_u * math.pi)
            hips_ry = 14.0 - 38.0 * p_u
            chest_ry = 22.0 - 48.0 * p_u
            chest_rx = 5.2 + 10.0 * math.sin(p_u * math.pi)
            r_sh = [9.0 - 12.0 * p_u, 12.0 - 8.0 * p_u, 2.0]
            r_arm = [103.0 - 82.0 * p_u, 10.0 - 18.0 * p_u, -4.0 - 12.0 * p_u]
            r_elbow = [54.0 - 18.0 * p_u, 0.0, 0.0]
            r_hand = [8.0 - 24.0 * p_u, -8.0 - 12.0 * p_u, 0.0]
            l_free = False
            l_target_mix = 1.0
        else:
            # Follow-through low on left flank
            p_u = smoothstep01((t - 1.10) / 0.20)
            hips_y = -1.05 + 0.05 * p_u
            hips_ry = -24.0 - 4.0 * p_u
            chest_ry = -26.0 - 4.0 * p_u
            chest_rx = 5.2 - 3.0 * p_u
            r_sh = [-3.0, 4.0, 2.0]
            r_arm = [21.0 - 12.0 * p_u, -8.0 - 4.0 * p_u, -16.0]
            r_elbow = [36.0 + 8.0 * p_u, 0.0, 0.0]
            r_hand = [-16.0 - 4.0 * p_u, -20.0, 0.0]
            l_free = False
            l_target_mix = 1.0

        r, p = _solve_grounded_stance(hips_y, (-3.2, -3.2), (3.2, 3.2), hips_rot=[0.0, hips_ry, 0.0])
        r["spine"] = [0.0, 0.4 * chest_ry, 0.0]
        r["chest"] = [chest_rx, chest_ry, 0.0]
        r["neck"] = [0.0, -0.4 * chest_ry, 0.0]
        r["head"] = [0.0, -0.6 * chest_ry, 0.0]

        r["shoulder_right"] = r_sh
        r["arm_upper_right"] = r_arm
        r["arm_lower_right"] = r_elbow
        r["hand_right"] = r_hand

        if l_free and l_target_mix < 0.2:
            r["shoulder_left"] = [0.0, -8.0, 0.0]
            r["arm_upper_left"] = [20.0 + 15.0 * t, -14.0, -18.0]
            r["arm_lower_left"] = [45.0, 0.0, 0.0]
            r["hand_left"] = [-10.0, 10.0, 0.0]
        else:
            r["shoulder_left"] = [2.0, -14.0, -2.0]
            _solve_spear_2h(r, p, lead_grip_local=[-0.2, 0.1, -7.5])

        frames.append((t, r, p))
    return frames


# ---------------------------------------------------------------------------
# 4. SPEAR COMBO 3: RISING CONTINUATION CUT (20 ticks = 1.0s, loop=False)
# ---------------------------------------------------------------------------
def build_spear_combo_3_rising_cut(duration: float = 1.0, n_frames: int = 21) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = i * (duration / (n_frames - 1))
        # Phases:
        # 0.00..0.15s (ticks 0..3): Low coil, absorbing downward momentum
        # 0.15..0.55s (ticks 3..11): Upward drive through legs and core
        # 0.55..0.65s (ticks 11..13): Peak ascending cut across centerline
        # 0.65..1.00s (ticks 13..20): Momentum carry overhead-right into tornado prep

        if t < 0.15:
            p_u = smoothstep01(t / 0.15)
            hips_y = -1.0 - 0.15 * p_u
            hips_ry = -28.0 - 4.0 * p_u
            chest_ry = -30.0 - 6.0 * p_u
            chest_rx = 2.2 - 2.0 * p_u
            r_arm = [9.0 - 8.0 * p_u, -12.0 - 4.0 * p_u, -16.0]
            r_elbow = [44.0 + 10.0 * p_u, 0.0, 0.0]
            r_hand = [-20.0, -20.0, 0.0]
        elif t < 0.55:
            # Ascending slash
            p_u = smoothstep01((t - 0.15) / 0.40)
            hips_y = -1.15 + 0.85 * p_u  # Legs push upward
            hips_ry = -32.0 + 44.0 * p_u
            chest_ry = -36.0 + 56.0 * p_u
            chest_rx = 0.2 + 8.0 * math.sin(p_u * math.pi)
            r_arm = [1.0 + 72.0 * p_u, -16.0 + 36.0 * p_u, -16.0 + 18.0 * p_u]
            r_elbow = [54.0 - 24.0 * p_u, 0.0, 0.0]
            r_hand = [-20.0 + 26.0 * p_u, -20.0 + 12.0 * p_u, 0.0]
        elif t < 0.65:
            # Peak high diagonal extension
            p_u = (t - 0.55) / 0.10
            hips_y = -0.30
            hips_ry = 12.0
            chest_ry = 20.0
            chest_rx = 4.0
            r_arm = [73.0, 20.0, 2.0]
            r_elbow = [30.0, 0.0, 0.0]
            r_hand = [6.0, -8.0, 0.0]
        else:
            # Angular carry overhead into tornado prep
            p_u = smoothstep01((t - 0.65) / 0.35)
            hips_y = -0.30 - 0.80 * p_u  # Drops center of mass for tornado
            hips_ry = 12.0 - 12.0 * p_u
            chest_ry = 20.0 - 20.0 * p_u
            chest_rx = 4.0 - 2.5 * p_u
            r_arm = [73.0 - 45.0 * p_u, 20.0 - 6.0 * p_u, 2.0 - 8.0 * p_u]
            r_elbow = [30.0 + 28.0 * p_u, 0.0, 0.0]
            r_hand = [6.0 - 18.0 * p_u, -8.0 - 4.0 * p_u, 0.0]

        r, p = _solve_grounded_stance(hips_y, (-3.2, -3.2), (3.2, 3.2), hips_rot=[0.0, hips_ry, 0.0])
        r["spine"] = [0.0, 0.4 * chest_ry, 0.0]
        r["chest"] = [chest_rx, chest_ry, 0.0]
        r["neck"] = [0.0, -0.4 * chest_ry, 0.0]
        r["head"] = [0.0, -0.6 * chest_ry, 0.0]

        r["shoulder_right"] = [2.0, 14.0, 2.0]
        r["arm_upper_right"] = r_arm
        r["arm_lower_right"] = r_elbow
        r["hand_right"] = r_hand

        r["shoulder_left"] = [4.0, -14.0, -2.0]
        _solve_spear_2h(r, p, lead_grip_local=[-0.2, 0.1, -7.5])

        frames.append((t, r, p))
    return frames


# ---------------------------------------------------------------------------
# 5. SPEAR COMBO 4: 360° TORNADO SWEEP (30 ticks = 1.5s, loop=False)
# ---------------------------------------------------------------------------
def build_spear_combo_4_tornado(duration: float = 1.5, n_frames: int = 31) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = i * (duration / (n_frames - 1))
        # Phases:
        # 0.00..0.20s (ticks 0..4): Low athletic crouch & windup
        # 0.20..1.05s (ticks 4..21): Full 360° horizontal sweep
        # 1.05..1.30s (ticks 21..26): Deceleration & brake
        # 1.30..1.50s (ticks 26..30): Coiling spear overhead for slam

        if t < 0.20:
            # Windup
            p_u = smoothstep01(t / 0.20)
            hips_y = -1.10 - 0.15 * p_u
            yaw = -15.0 * p_u
            r_arm = [28.0 + 8.0 * p_u, 14.0 + 12.0 * p_u, -6.0]
            r_elbow = [58.0 - 12.0 * p_u, 0.0, 0.0]
        elif t < 1.05:
            # 360° Spin
            p_u = (t - 0.20) / 0.85
            # Yaw sweeps through 360 degrees
            yaw = -15.0 + 360.0 * p_u
            hips_y = -1.25 + 0.10 * math.sin(p_u * 2.0 * math.pi)
            # Spear held extended horizontally
            r_arm = [36.0 + 6.0 * math.sin(p_u * 2.0 * math.pi), 26.0, -6.0]
            r_elbow = [46.0, 0.0, 0.0]
        elif t < 1.30:
            # Brake & deceleration
            p_u = smoothstep01((t - 1.05) / 0.25)
            yaw = 345.0 + 15.0 * p_u
            hips_y = -1.25 + 0.25 * p_u
            r_arm = [36.0 + 20.0 * p_u, 26.0 - 12.0 * p_u, -6.0 + 4.0 * p_u]
            r_elbow = [46.0 + 14.0 * p_u, 0.0, 0.0]
        else:
            # Begin raising overhead for slam
            p_u = smoothstep01((t - 1.30) / 0.20)
            yaw = 0.0
            hips_y = -1.00 - 0.20 * p_u
            r_arm = [56.0 + 35.0 * p_u, 14.0 - 4.0 * p_u, -2.0 + 2.0 * p_u]
            r_elbow = [60.0 + 10.0 * p_u, 0.0, 0.0]

        # Normalized yaw in [-180, 180] for root/hips
        norm_yaw = ((yaw + 180.0) % 360.0) - 180.0
        r, p = _solve_grounded_stance(hips_y, (-3.2, -3.2), (3.2, 3.2), hips_rot=[0.0, norm_yaw, 0.0])

        r["spine"] = [0.0, 0.2 * norm_yaw, 0.0]
        r["chest"] = [1.5, 0.3 * norm_yaw, 0.0]
        r["neck"] = [0.0, 0.0, 0.0]
        r["head"] = [0.0, -0.2 * norm_yaw, 0.0]

        r["shoulder_right"] = [2.0, 14.0, 2.0]
        r["arm_upper_right"] = r_arm
        r["arm_lower_right"] = r_elbow
        r["hand_right"] = [-12.0, -12.0, 0.0]

        r["shoulder_left"] = [2.0, -14.0, -2.0]
        _solve_spear_2h(r, p, lead_grip_local=[-0.2, 0.1, -7.5])

        frames.append((t, r, p))
    return frames


# ---------------------------------------------------------------------------
# 6. SPEAR COMBO 5: OVERHEAD SLAM (26 ticks = 1.3s, loop=False)
# ---------------------------------------------------------------------------
def build_spear_combo_5_overhead_slam(duration: float = 1.3, n_frames: int = 27) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = i * (duration / (n_frames - 1))
        # Phases:
        # 0.00..0.30s (ticks 0..6): Elevating spear high overhead
        # 0.30..0.60s (ticks 6..12): Deep power crouch & loading
        # 0.60..0.85s (ticks 12..17): Explosive downward slam drive
        # 0.85..1.00s (ticks 17..20): Floor impact (blade stops at floor plane) & follow-through
        # 1.00..1.30s (ticks 20..26): Recovery back to guard idle stance

        if t < 0.30:
            # Raise overhead
            p_u = smoothstep01(t / 0.30)
            hips_y = -1.20 + 0.30 * p_u
            chest_rx = 1.5 - 6.0 * p_u
            r_arm = [91.0 + 14.0 * p_u, 10.0 - 4.0 * p_u, 0.0]
            r_elbow = [70.0 - 15.0 * p_u, 0.0, 0.0]
            r_hand = [-12.0, -8.0, 0.0]
        elif t < 0.60:
            # Heavy loading crouch
            p_u = smoothstep01((t - 0.30) / 0.30)
            hips_y = -0.90 - 0.65 * p_u  # Deep squat to -1.55 BB
            chest_rx = -4.5 - 4.5 * p_u  # Torso coils back
            r_arm = [105.0 + 10.0 * p_u, 6.0, 0.0]
            r_elbow = [55.0 + 18.0 * p_u, 0.0, 0.0]
            r_hand = [-12.0, -6.0, 0.0]
        elif t < 0.85:
            # Explosive downward slam
            p_u = smoothstep01((t - 0.60) / 0.25)
            hips_y = -1.55 + 0.20 * p_u
            chest_rx = -9.0 + 26.0 * p_u  # Torso slams forward to +17°
            r_arm = [115.0 - 105.0 * p_u, 6.0 + 8.0 * p_u, 0.0]
            r_elbow = [73.0 - 45.0 * p_u, 0.0, 0.0]
            r_hand = [-12.0 - 12.0 * p_u, -6.0 - 8.0 * p_u, 0.0]
        elif t < 1.00:
            # Impact hold & floor compression
            p_u = (t - 0.85) / 0.15
            rebound = math.sin(p_u * math.pi)
            hips_y = -1.35 - 0.10 * rebound
            chest_rx = 17.0 - 2.0 * rebound
            r_arm = [10.0 + 4.0 * rebound, 14.0, 0.0]
            r_elbow = [28.0 + 6.0 * rebound, 0.0, 0.0]
            r_hand = [-24.0, -14.0, 0.0]
        else:
            # Recovery to guard idle
            p_u = smoothstep01((t - 1.00) / 0.30)
            hips_y = -1.35 + 0.60 * p_u
            chest_rx = 15.0 - 13.8 * p_u
            r_arm = [14.0 + 14.0 * p_u, 14.0 + 2.0 * p_u, -6.0 * p_u]
            r_elbow = [34.0 + 28.0 * p_u, 0.0, 0.0]
            r_hand = [-24.0 + 6.0 * p_u, -14.0, 0.0]

        r, p = _solve_grounded_stance(hips_y, (-3.2, -3.2), (3.2, 3.2), hips_rot=[0.0, 0.0, 0.0])
        r["spine"] = [0.3 * chest_rx, 0.0, 0.0]
        r["chest"] = [chest_rx, 0.0, 0.0]
        r["neck"] = [-0.3 * chest_rx, 0.0, 0.0]
        r["head"] = [-0.5 * chest_rx, 0.0, 0.0]

        r["shoulder_right"] = [4.0, 14.0, 2.0]
        r["arm_upper_right"] = r_arm
        r["arm_lower_right"] = r_elbow
        r["hand_right"] = r_hand

        r["shoulder_left"] = [4.0, -14.0, -2.0]
        _solve_spear_2h(r, p, lead_grip_local=[-0.2, 0.1, -7.5])

        frames.append((t, r, p))
    return frames


# ---------------------------------------------------------------------------
# 7. CONTINUOUS COMBO PREVIEW 1 TO 5 (132 ticks = 6.6s, loop=False)
# ---------------------------------------------------------------------------
def build_spear_combo_1_to_5_preview() -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c1 = build_spear_combo_1_thrust(1.0, 21)
    c2 = build_spear_combo_2_spin_downcut(1.3, 27)
    c3 = build_spear_combo_3_rising_cut(1.0, 21)
    c4 = build_spear_combo_4_tornado(1.5, 31)
    c5 = build_spear_combo_5_overhead_slam(1.3, 27)
    idle = build_spear_guard_idle(2.0, 41)

    combined: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]] = []
    curr_t = 0.0

    # Chain c1 (0..1.0s)
    for t, r, p in c1[:-1]:
        combined.append((round(curr_t + t, 4), r, p))
    curr_t += 1.0

    # Chain c2 (1.0..2.3s)
    for t, r, p in c2[:-1]:
        combined.append((round(curr_t + t, 4), r, p))
    curr_t += 1.3

    # Chain c3 (2.3..3.3s)
    for t, r, p in c3[:-1]:
        combined.append((round(curr_t + t, 4), r, p))
    curr_t += 1.0

    # Chain c4 (3.3..4.8s)
    for t, r, p in c4[:-1]:
        combined.append((round(curr_t + t, 4), r, p))
    curr_t += 1.5

    # Chain c5 (4.8..6.1s)
    for t, r, p in c5:
        combined.append((round(curr_t + t, 4), r, p))
    curr_t += 1.3

    # Smooth 0.5s recovery to guard idle start pose
    t_end = curr_t
    last_r, last_p = combined[-1][1], combined[-1][2]
    target_r, target_p = idle[0][1], idle[0][2]
    n_rec = 11
    for i in range(1, n_rec):
        frac = smoothstep01(i / (n_rec - 1))
        t_now = round(t_end + i * 0.05, 4)
        interp_r: dict[str, list[float]] = {}
        for b in target_r:
            v0 = last_r.get(b, target_r[b])
            v1 = target_r[b]
            interp_r[b] = [round(v0[j] + frac * (v1[j] - v0[j]), 3) for j in range(3)]
        interp_p: dict[str, list[float]] = {}
        for b in target_p:
            p0 = last_p.get(b, target_p[b])
            p1 = target_p[b]
            interp_p[b] = [round(p0[j] + frac * (p1[j] - p0[j]), 3) for j in range(3)]
        combined.append((t_now, interp_r, interp_p))

    return combined


# ---------------------------------------------------------------------------
# 8-13. LOCOMOTION CLIPS FOR SPEAR
# ---------------------------------------------------------------------------
def _apply_spear_loco_arms(
    r: dict[str, list[float]],
    p: dict[str, list[float]],
    ang: float,
    chry: float,
    state: str = "run_loop",
) -> None:
    """Position arms in forward Chudan carry during locomotion with 0% face occlusion."""
    r["shoulder_right"] = [2.0, 16.0 - 0.25 * chry, 3.0]
    r["arm_upper_right"] = [62.0 + 3.0 * math.cos(ang), 14.0 - 0.15 * chry, 8.0]
    r["arm_lower_right"] = [22.0, 0.0, 0.0]
    r["hand_right"] = [-38.0, -28.0, 0.0]

    r["shoulder_left"] = [2.0, -14.0, -2.0]
    _solve_spear_2h(r, p, lead_grip_local=[-0.2, 0.1, -7.5])


def build_spear_run_start(duration: float = 0.3, n_frames: int = 7) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = i * (duration / (n_frames - 1))
        u = t / duration
        ang = u * math.pi
        chry = 6.0 * math.sin(ang)
        hips_y = -0.75 - 0.35 * math.sin(ang)

        foot_l_xz = (-3.2, -3.2 + 2.0 * u)
        foot_r_xz = (3.2, 3.2 - 2.0 * u)
        r, p = _solve_grounded_stance(hips_y, foot_l_xz, foot_r_xz, hips_rot=[4.0 * u, chry, 0.0])
        r["chest"] = [3.0 * u, chry, 0.0]
        r["spine"] = [1.5 * u, 0.5 * chry, 0.0]
        r["neck"] = [0.0, -0.4 * chry, 0.0]
        r["head"] = [0.0, -0.6 * chry, 0.0]

        _apply_spear_loco_arms(r, p, ang, chry, state="run_start")
        frames.append((t, r, p))
    return frames


def build_spear_run_loop(duration: float = 0.6, n_frames: int = 13) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = i * (duration / (n_frames - 1))
        u = t / duration
        ang = 2.0 * math.pi * u
        chry = 11.0 * math.sin(ang)
        hips_y = -1.35 - 0.65 * math.sin(2.0 * ang + 0.55)

        # Alternating leg run cycle
        stride = 3.6
        z_l = stride * math.cos(ang)
        z_r = -stride * math.cos(ang)
        foot_l_rot = [12.0 * math.sin(ang), 0.0, 0.0]
        foot_r_rot = [-12.0 * math.sin(ang), 0.0, 0.0]

        r, p = _solve_grounded_stance(hips_y, (-2.4, z_l), (2.4, z_r), foot_l_rot, foot_r_rot, hips_rot=[2.0, chry * 0.4, 0.0])
        r["chest"] = [4.0, chry, 0.0]
        r["spine"] = [2.0, chry * 0.5, 0.0]
        r["neck"] = [0.0, -0.3 * chry, 0.0]
        r["head"] = [0.0, -0.5 * chry, 0.0]

        _apply_spear_loco_arms(r, p, ang, chry, state="run_loop")
        frames.append((t, r, p))
    return frames


def build_spear_run_stop(duration: float = 0.4, n_frames: int = 9) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = i * (duration / (n_frames - 1))
        u = t / duration
        chry = 6.0 * (1.0 - u)
        hips_y = -1.2 + 0.45 * u

        foot_l_xz = (-3.2, -1.0 - 2.2 * (1.0 - u))
        foot_r_xz = (3.2, 1.0 + 2.2 * (1.0 - u))
        r, p = _solve_grounded_stance(hips_y, foot_l_xz, foot_r_xz, hips_rot=[2.0 * (1.0 - u), chry, 0.0])
        r["chest"] = [3.0 * (1.0 - u), chry, 0.0]
        r["spine"] = [1.5 * (1.0 - u), 0.5 * chry, 0.0]
        r["neck"] = [0.0, -0.4 * chry, 0.0]
        r["head"] = [0.0, -0.6 * chry, 0.0]

        _apply_spear_loco_arms(r, p, u * math.pi, chry, state="run_stop")
        frames.append((t, r, p))
    return frames


def build_spear_jump_start(duration: float = 0.35, n_frames: int = 8) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = i * (duration / (n_frames - 1))
        u = t / duration
        dip = math.sin(u * math.pi)
        hips_y = -0.75 - 0.70 * dip

        r, p = _solve_grounded_stance(hips_y, (-3.2, -3.2), (3.2, 3.2), hips_rot=[4.0 * dip, 0.0, 0.0])
        r["chest"] = [6.0 * dip, 0.0, 0.0]
        r["spine"] = [3.0 * dip, 0.0, 0.0]
        _apply_spear_loco_arms(r, p, 0.0, 0.0, state="jump_start")
        frames.append((t, r, p))
    return frames


def build_spear_fall_loop(duration: float = 0.6, n_frames: int = 13) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = i * (duration / (n_frames - 1))
        u = t / duration
        sin_u = math.sin(2.0 * math.pi * u)
        hips_y = 4.8 + 0.3 * sin_u

        r: dict[str, list[float]] = {}
        p: dict[str, list[float]] = {}
        p["hips"] = [0.0, hips_y, 0.0]
        r["hips"] = [-6.0, 0.0, 0.0]
        r["leg_upper_left"] = [-18.0 + 3.0 * sin_u, -4.0, 4.0]
        r["leg_lower_left"] = [-32.0, 0.0, 0.0]
        r["foot_left"] = [22.0, 0.0, 0.0]
        r["leg_upper_right"] = [-24.0 - 3.0 * sin_u, 4.0, -4.0]
        r["leg_lower_right"] = [-38.0, 0.0, 0.0]
        r["foot_right"] = [24.0, 0.0, 0.0]

        r["spine"] = [2.0, 0.0, 0.0]
        r["chest"] = [4.0 + 1.0 * sin_u, 0.0, 0.0]
        r["neck"] = [-2.0, 0.0, 0.0]
        r["head"] = [-4.0, 0.0, 0.0]

        _apply_spear_loco_arms(r, p, 0.0, 0.0, state="fall_loop")
        frames.append((t, r, p))
    return frames


def build_spear_land(duration: float = 0.35, n_frames: int = 8) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = i * (duration / (n_frames - 1))
        u = t / duration
        crouch = math.sin(u * math.pi)
        hips_y = -0.75 - 0.65 * crouch

        r, p = _solve_grounded_stance(hips_y, (-3.2, -3.2), (3.2, 3.2), hips_rot=[6.0 * crouch, 0.0, 0.0])
        r["chest"] = [8.0 * crouch, 0.0, 0.0]
        r["spine"] = [4.0 * crouch, 0.0, 0.0]
        _apply_spear_loco_arms(r, p, 0.0, 0.0, state="land")
        frames.append((t, r, p))
    return frames


# ---------------------------------------------------------------------------
# PIPELINE: Generate and write all animations
# ---------------------------------------------------------------------------
def generate_all_spear_animations() -> tuple[dict[str, Any], dict[str, Any]]:
    """Build all 13 spear animation clips into GeckoLib dict and inject into bbmodel."""
    anims_def = [
        ("animation.combatant.spear_guard_idle", 2.0, True, build_spear_guard_idle()),
        ("animation.combatant.spear_combo_1_thrust", 1.0, False, build_spear_combo_1_thrust()),
        ("animation.combatant.spear_combo_2_spin_downcut", 1.3, False, build_spear_combo_2_spin_downcut()),
        ("animation.combatant.spear_combo_3_rising_cut", 1.0, False, build_spear_combo_3_rising_cut()),
        ("animation.combatant.spear_combo_4_tornado", 1.5, False, build_spear_combo_4_tornado()),
        ("animation.combatant.spear_combo_5_overhead_slam", 1.3, False, build_spear_combo_5_overhead_slam()),
        ("animation.combatant.spear_combo_1_to_5_preview", 6.6, False, build_spear_combo_1_to_5_preview()),
        ("animation.combatant.run_start", 0.3, False, build_spear_run_start()),
        ("animation.combatant.run_loop", 0.6, True, build_spear_run_loop()),
        ("animation.combatant.run_stop", 0.4, False, build_spear_run_stop()),
        ("animation.combatant.jump_start", 0.35, False, build_spear_jump_start()),
        ("animation.combatant.fall_loop", 0.6, True, build_spear_fall_loop()),
        ("animation.combatant.land", 0.35, False, build_spear_land()),
    ]

    anim_dicts = []
    gecko_anims = {}
    for name, length, loop, frames in anims_def:
        ad = frames_to_anim_dict_compact(name, length, loop, frames)
        anim_dicts.append(ad)
        gecko_anims[name] = {
            "animation_length": length,
            "loop": loop,
            "bones": ad["bones"],
        }

    gecko_doc = {
        "format_version": "1.8.0",
        "animations": gecko_anims,
    }

    # Save animation.json
    anim_json_path = DESIGN_LAB_SPEAR_DIR / "ag_d_v5_spear.animation.json"
    anim_json_path.write_text(json.dumps(gecko_doc, indent=2), encoding="utf-8")

    # Inject into bbmodel
    bb_path = DESIGN_LAB_SPEAR_DIR / "ag_d_v5_spear.bbmodel"
    bb_raw = json.loads(bb_path.read_text(encoding="utf-8"))
    bb_injected = inject_anims_into_bbmodel_v4(bb_raw, anim_dicts)
    bb_path.write_text(json.dumps(bb_injected, indent=2), encoding="utf-8")

    return gecko_doc, bb_injected


if __name__ == "__main__":
    gecko, bb = generate_all_spear_animations()
    print(f"Generated {len(gecko['animations'])} animations for spear.")
