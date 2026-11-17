"""
D14 FASE 2: Targeted Biomechanical Motion Engine v8 (`ag_d_v8_spear`)
Restricted strictly to refining Combos 2, 3, and 4 on top of v7:
- Preserves rig (`23` bones, `126` cubes, `-Z` forward), `spear_guard_idle`,
  `spear_combo_1_thrust`, `spear_combo_5_overhead_slam`, and all locomotion clips
  (`run_start`, `run_loop`, `run_stop`, `jump_start`, `fall_loop`, `land`)
  verbatim from `ag_d_v7_spear.animation.json`.
- Combo 2 (`24t / 1.20s`): smooth outward 1H twirl (eliminating tick 5->6 snap),
  preserved paused 2H regrip (`<= 0.01 BB`), reinforced wide planted base and
  clear rear->front weight transfer before the diagonal downward cut.
- Combo 3 (`16t / 0.80s`): starts low from Combo 2 exit, slashes diagonally upward
  through the target zone, and finishes HIGH in silhouette ready for Combo 4.
- Combo 4 (`30t / 1.50s`): clearly separates Preparation (`hips_ry = 0.0°`, lower
  to horizontal) from the Active 360.0° Horizontal Tornado Spin (`0.0° -> +360.0°`,
  level blade height, zero-slide planted support + lifted pivot steps, zero jump)
  and returns cleanly to initial `0.0°` (mod 360°) facing / Combo 5 start pose.
- Also provides `spear_combo_2_to_4_preview` and updated `spear_combo_1_to_5_preview`.
"""

from __future__ import annotations

import copy
import json
import math
from typing import Any

import numpy as np

from d9_rig_and_weapons import (
    RIG_ORIGINS,
    fk_solve,
    rot_zyx_matrix,
)
from d10_motion_v4 import (
    inject_anims_into_bbmodel_v4,
    smoothstep01,
)
from d12_motion_spear_v6 import (
    _solve_grounded_stance_v6,
    build_spear_combo_1_thrust_v6,
    build_spear_guard_idle_v6,
    unwrap_frames,
)
from d13_motion_spear_v7 import (
    _combo1_to_combo2_gather_pose_v7,
    _frames_to_anim_dict_v7_exact,
    _solve_left_arm_v7,
    _solve_right_arm_and_aim_v7,
    _solve_spear_2h_coupled_v7,
    build_spear_combo_5_overhead_slam_v7,
)
from d14_rig_spear_v8 import (
    DESIGN_LAB_V8_DIR,
    SPEAR_V8_LEAD_GRIP_LOCAL,
    V7_ANIM_PATH,
    V7_BBMODEL_PATH,
    build_spear_combatant_v8_bbmodel,
)

PRESERVED_V7_CLIPS = (
    "animation.combatant.spear_guard_idle",
    "animation.combatant.spear_combo_1_thrust",
    "animation.combatant.spear_combo_5_overhead_slam",
    "animation.combatant.run_start",
    "animation.combatant.run_loop",
    "animation.combatant.run_stop",
    "animation.combatant.jump_start",
    "animation.combatant.fall_loop",
    "animation.combatant.land",
)


def _bezier_arc_xz(p0: np.ndarray, ctrl: np.ndarray, p1: np.ndarray, s: float) -> np.ndarray:
    u = smoothstep01(max(0.0, min(1.0, s)))
    return ((1.0 - u) ** 2) * p0 + 2.0 * (1.0 - u) * u * ctrl + (u ** 2) * p1


def _assemble_torso_and_anchored_legs_v8(
    hips_ry: float,
    chest_ry: float,
    chest_rx: float,
    hips_dp: list[float] | np.ndarray,
    ankle_l_world: np.ndarray,
    ankle_r_world: np.ndarray,
    hips_pitch: float = -2.0,
    anchor_feet_to_floor: bool = True,
    foot_yaw_l_world: float = 0.0,
    foot_yaw_r_world: float = 0.0,
) -> tuple[dict[str, list[float]], dict[str, list[float]], np.ndarray, np.ndarray, np.ndarray]:
    """Assemble pelvis/legs at exact world ankle anchors + optional world foot yaw."""
    r, p = _solve_grounded_stance_v6(
        hips_rot=[hips_pitch, hips_ry, 0.0],
        hips_dp=list(hips_dp),
        ankle_l_world=ankle_l_world,
        ankle_r_world=ankle_r_world,
        anchor_feet_to_floor=False,
    )
    if abs(foot_yaw_l_world) > 1e-4:
        r["foot_left"][1] = round(-hips_ry + foot_yaw_l_world, 2)
    if abs(foot_yaw_r_world) > 1e-4:
        r["foot_right"][1] = round(-hips_ry + foot_yaw_r_world, 2)
    if anchor_feet_to_floor:
        from d9_rig_and_weapons import compute_sole_contact_y
        yr, yl = compute_sole_contact_y(r, p)
        y_min = min(yr, yl)
        if abs(y_min) > 1e-3:
            p["hips"][1] = round(p["hips"][1] - y_min, 3)

    r["spine"] = [round(0.35 * chest_rx, 3), round(0.35 * chest_ry, 3), 0.0]
    r["chest"] = [round(chest_rx, 3), round(chest_ry, 3), 0.0]
    r["neck"] = [round(-0.35 * chest_rx, 3), round(-0.4 * chest_ry, 3), 0.0]
    r["head"] = [round(-0.55 * chest_rx, 3), round(-0.6 * chest_ry, 3), 0.0]
    r["shoulder_right"] = [2.0, 12.0, 4.0]
    r["shoulder_left"] = [1.0, -16.0, -4.0]
    fk0 = fk_solve(r, p)
    p_ch, R_ch = fk0["chest"]
    total_yaw = hips_ry + 0.35 * chest_ry + chest_ry
    R_yaw = rot_zyx_matrix(0.0, total_yaw, 0.0)
    return r, p, p_ch, R_ch, R_yaw


# ==============================================================================
# ATTACK 2 v8: SMOOTH 1H FLANK TWIRL + REINFORCED BASE/WEIGHT TRANSFER + 2H REGRIP DOWNCUT (24t / 1.20s)
# ==============================================================================
def build_spear_combo_2_spin_downcut_v8(
    duration: float = 1.20,
    n_frames: int = 25,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c1_end = _combo1_to_combo2_gather_pose_v7()
    frames = []

    L_START = np.array([-2.3, 1.5, -2.6])
    R_START = np.array([+2.5, 1.5, +2.3])
    L_BASE = np.array([-3.0, 1.5, -4.2])
    R_BASE = np.array([+3.4, 1.5, +3.3])

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        roll_deg = -10.0

        # Foot step schedule: zero planted skating!
        if t <= 0.10 + 1e-6:
            s_r = smoothstep01(t / 0.10)
            ankle_r = R_START * (1.0 - s_r) + R_BASE * s_r
            ankle_r[1] = 1.5 + 0.8 * math.sin(s_r * math.pi)
            ankle_l = L_START.copy()
            fy_r, fy_l = -13.0 * s_r, 0.0
        elif t <= 0.25 + 1e-6:
            s_l = smoothstep01((t - 0.10) / 0.15)
            ankle_r = R_BASE.copy()
            ankle_l = L_START * (1.0 - s_l) + L_BASE * s_l
            ankle_l[1] = 1.5 + 0.9 * math.sin(s_l * math.pi)
            fy_r, fy_l = -13.0, -13.0 * s_l
        else:
            ankle_r = R_BASE.copy()
            ankle_l = L_BASE.copy()
            fy_r, fy_l = -13.0, -13.0

        if t <= 0.40 + 1e-6:
            # Smooth continuous 1H right-flank twirl across ticks 0..8 (no tick 5->6 cliff!)
            u = t / 0.40
            su = smoothstep01(u)
            w_load = smoothstep01(max(0.0, (u - 0.15) / 0.85))
            hips_ry = -14.0 - 4.0 * smoothstep01(min(1.0, u / 0.70))
            chest_ry = -12.0 - 4.0 * smoothstep01(min(1.0, u / 0.70))
            chest_rx = -3.0 + 1.0 * su
            hips_dp = np.array([
                0.0 + 0.35 * w_load,
                -1.35 - 0.30 * w_load,
                0.0 + 0.45 * w_load,
            ])

            pitch_deg = (
                4.0 * ((1.0 - su) ** 2)
                - 23.0 * math.sin(math.pi * su) * (1.0 - 0.45 * su)
                + 27.0 * smoothstep01(max(0.0, (u - 0.18) / 0.82))
            )
            out_rad = math.radians(6.0 + 22.0 * math.sin(math.pi * su) + 4.0 * smoothstep01(max(0.0, (u - 0.50) / 0.50)))
            p_rad = math.radians(pitch_deg)
            aim_yaw = np.array([
                math.sin(out_rad) * math.cos(p_rad),
                math.sin(p_rad),
                -math.cos(out_rad) * math.cos(p_rad),
            ])
            palm_ch = np.array([
                6.0 + 3.4 * math.sin(math.pi * min(1.0, 0.5 * su + 0.35)),
                -1.2 + 3.0 * smoothstep01(max(0.0, (u - 0.35) / 0.65)) - 0.4 * math.sin(math.pi * min(1.0, u / 0.55)),
                -2.8 - 0.5 * su,
            ])
            mode = "free"
            l_free_ch = np.array([
                -4.8 - 0.6 * math.sin(su * math.pi),
                -2.2 - 0.3 * math.sin(su * math.pi) + 1.2 * smoothstep01(max(0.0, (u - 0.55) / 0.45)),
                -4.2 - 0.5 * su,
            ])
        elif t <= 0.65 + 1e-6:
            # Beat 3 (ticks 8..13): Visible regrip (ticks 9..10) + LOCKED rear-leg poised coil (ticks 11..13) BEFORE cut!
            load_s = smoothstep01(min(1.0, (t - 0.40) / 0.14))
            hips_ry = -18.0
            chest_ry = -16.0
            chest_rx = -2.0
            hips_dp = np.array([0.35 + 0.05 * load_s, -1.65 - 0.08 * load_s, 0.45 - 0.15 * load_s])
            p_start = np.array([9.0, 1.8, -3.3])
            p_cocked = np.array([5.5, 1.5, -2.6])
            palm_ch = p_start * (1.0 - load_s) + p_cocked * load_s
            a_start = np.array([math.sin(math.radians(8.0)) * math.cos(math.radians(27.0)), math.sin(math.radians(27.0)), -math.cos(math.radians(8.0)) * math.cos(math.radians(27.0))])
            a_cocked = np.array([-0.46, 0.44, -0.77])
            aim_yaw = a_start * (1.0 - load_s) + a_cocked * load_s
            aim_yaw /= float(np.linalg.norm(aim_yaw))

            if t <= 0.50 + 1e-6:
                mode = "regrip"
                app_s = smoothstep01((t - 0.40) / 0.10)
                l_free_off = np.array([-3.6, -4.8, -2.4]) * (1.0 - app_s) + np.array([-1.2, -1.6, -1.2]) * app_s
            else:
                mode = "locked"
                l_free_off = np.zeros(3)
        elif t <= 0.95 + 1e-6:
            # Beat 4 (ticks 13..19): Clear rear->front weight transfer driving diagonal High-Right -> Low-Left slash!
            a_raw = (t - 0.65) / 0.30
            a = smoothstep01(a_raw)
            a_hips = smoothstep01(min(1.0, a_raw * 1.15))
            hips_ry = -18.0 + 22.0 * a_hips
            chest_ry = -16.0 + 6.0 * a
            chest_rx = -2.0 - 11.0 * a
            hips_dp = np.array([0.40 - 0.65 * a, -1.73 - 0.45 * a, 0.30 - 3.60 * a])
            palm_ch = np.array([5.5 + 0.3 * a, 1.5 - 2.7 * a, -2.6])
            aim_yaw = np.array([-0.46 - 0.16 * a, 0.44 - 0.62 * a, -0.77 - 0.05 * math.sin(a * math.pi)])
            aim_yaw /= float(np.linalg.norm(aim_yaw))
            mode = "locked"
        else:
            # Beat 5 (ticks 19..24): Decelerate solidly into low-left finish over planted front lunge
            a = smoothstep01((t - 0.95) / 0.25)
            hips_ry = 4.0 + 1.0 * a
            chest_ry = -10.0
            chest_rx = -13.0 - 1.0 * a
            hips_dp = np.array([-0.25 - 0.05 * a, -2.18 - 0.05 * math.sin(a * math.pi * 0.5), -3.30])
            palm_ch = np.array([5.8, -1.2 - 0.1 * a, -2.6])
            aim_yaw = np.array([-0.62 - 0.02 * a, -0.18 - 0.02 * a, -0.76])
            aim_yaw /= float(np.linalg.norm(aim_yaw))
            mode = "locked"

        r, p, p_ch, R_ch, R_yaw = _assemble_torso_and_anchored_legs_v8(
            hips_ry=hips_ry,
            chest_ry=chest_ry,
            chest_rx=chest_rx,
            hips_dp=hips_dp,
            ankle_l_world=ankle_l,
            ankle_r_world=ankle_r,
            foot_yaw_l_world=fy_l,
            foot_yaw_r_world=fy_r,
        )
        palm_w = p_ch + R_ch @ palm_ch
        aim_w = R_yaw @ aim_yaw

        if mode == "locked":
            _solve_spear_2h_coupled_v7(r, p, palm_w, aim_w, roll_deg=roll_deg)
        elif mode == "regrip":
            _solve_right_arm_and_aim_v7(r, p, palm_w, aim_w, roll_deg=roll_deg)
            fk_r = fk_solve(r, p)
            ps_r, Rs_r = fk_r["socket_weapon_right"]
            lead_w = ps_r + Rs_r @ np.array(SPEAR_V8_LEAD_GRIP_LOCAL)
            _solve_left_arm_v7(r, p, lead_w + l_free_off)
        else:
            _solve_right_arm_and_aim_v7(r, p, palm_w, aim_w, roll_deg=-4.0)
            _solve_left_arm_v7(r, p, p_ch + R_ch @ l_free_ch)

        frames.append((t, r, p))

    frames[0] = (0.0, copy.deepcopy(c1_end[1]), copy.deepcopy(c1_end[2]))
    return unwrap_frames(frames)


# ==============================================================================
# ATTACK 3 v8: LOW START -> RISING DIAGONAL THROUGH TARGET -> HIGH SILHOUETTE READY FOR C4 (16t / 0.80s)
# ==============================================================================
def build_spear_combo_3_rising_cut_v8(
    duration: float = 0.80,
    n_frames: int = 17,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c2_end = build_spear_combo_2_spin_downcut_v8(1.20, 25)[-1]
    frames = []

    L_START = np.array([-3.0, 1.5, -4.2])
    R_START = np.array([+3.4, 1.5, +3.3])
    L_READY = np.array([-3.6, 1.5, -3.2])

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)

        if t <= 0.45 + 1e-6:
            ankle_l = L_START.copy()
            ankle_r = R_START.copy()
            yaw_fl = -13.0
        elif t <= 0.75 + 1e-6:
            sl = smoothstep01((t - 0.45) / 0.30)
            ankle_l = L_START * (1.0 - sl) + L_READY * sl
            ankle_l[1] = 1.5 + 1.0 * math.sin(sl * math.pi)
            ankle_r = R_START.copy()
            yaw_fl = -13.0 * (1.0 - sl)
        else:
            ankle_l = L_READY.copy()
            ankle_r = R_START.copy()
            yaw_fl = 0.0

        if t <= 0.10 + 1e-6:
            # Beat 1 (ticks 0..2): Continue low from Combo 2 exit & sink into loaded front knee
            a = smoothstep01(t / 0.10)
            hips_ry = 5.0 + 1.0 * a
            chest_ry = -10.0 + 1.0 * a
            chest_rx = -14.0 - 2.0 * a
            hips_dp = np.array([-0.30, -2.18 - 0.18 * a, -3.30 - 0.20 * a])
            palm_ch = np.array([5.8, -1.3 - 0.2 * a, -2.6])
            aim_yaw = np.array([-0.64, -0.20 - 0.04 * a, -0.74])
        elif t <= 0.55 + 1e-6:
            # Beat 2 (ticks 2..11): Leg/hip drive launching ascending diagonal slash across target -> HIGH right!
            a_raw = (t - 0.10) / 0.45
            a = smoothstep01(a_raw)
            a_hips = smoothstep01(min(1.0, a_raw * 1.15))
            hips_ry = 6.0 - 6.0 * a_hips
            chest_ry = -9.0 - 6.0 * a
            chest_rx = -16.0 + 19.0 * a
            hips_dp = np.array([-0.30 + 0.35 * a, -2.36 + 1.36 * a, -3.50 + 2.10 * a])
            palm_ch = np.array([5.8 - 0.25 * a, -1.5 + 2.9 * a, -2.6 - 0.78 * a])
            aim_yaw = np.array([-0.64 + 0.18 * a, -0.24 + 0.70 * a, -0.74 + 0.02 * a])
        else:
            # Beat 3 (ticks 11..16): Poised HIGH silhouette finish above helmet (`tipY ~ 34-36 BB`), `<= 0.01 BB` grip & 0 OBB!
            a = smoothstep01((t - 0.55) / 0.25)
            hips_ry = 0.0
            chest_ry = -17.0
            chest_rx = 3.0 - 0.5 * a
            hips_dp = np.array([0.05 - 0.05 * a, -1.00 - 0.15 * a, -1.40 + 0.40 * a])
            palm_ch = np.array([5.55, 1.4 + 0.05 * a, -3.38])
            aim_yaw = np.array([-0.46, 0.46 + 0.02 * a, -0.76])

        aim_yaw /= float(np.linalg.norm(aim_yaw))
        r, p, p_ch, R_ch, R_yaw = _assemble_torso_and_anchored_legs_v8(
            hips_ry=hips_ry,
            chest_ry=chest_ry,
            chest_rx=chest_rx,
            hips_dp=hips_dp,
            ankle_l_world=ankle_l,
            ankle_r_world=ankle_r,
            foot_yaw_l_world=yaw_fl,
            foot_yaw_r_world=-13.0,
        )
        _solve_spear_2h_coupled_v7(r, p, p_ch + R_ch @ palm_ch, R_yaw @ aim_yaw, roll_deg=-10.0)
        frames.append((t, r, p))

    frames[0] = (0.0, copy.deepcopy(c2_end[1]), copy.deepcopy(c2_end[2]))
    return unwrap_frames(frames)


# ==============================================================================
# ATTACK 4 v8: SEPARATED PREP + HORIZONTAL 360° ACTIVE SPIN + ZERO-SLIDE PIVOT STEPS (30t / 1.50s)
# ==============================================================================
def build_spear_combo_4_tornado_v8(
    duration: float = 1.50,
    n_frames: int = 31,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c3_end = build_spear_combo_3_rising_cut_v8(0.80, 17)[-1]
    frames = []

    L_START_C4 = np.array([-3.6, 1.5, -3.2])
    L_SPIN = np.array([-3.0, 1.5, -2.5])
    R_FROM_C3 = np.array([+3.4, 1.5, +3.3])
    R_SPIN = np.array([+3.0, 1.5, +2.5])
    L_END = np.array([-3.6, 1.5, -3.2])
    R_END = np.array([+3.8, 1.5, +2.6])

    def _ring_pt(base: np.ndarray, theta_deg: float) -> np.ndarray:
        return rot_zyx_matrix(0.0, theta_deg, 0.0) @ np.array([base[0], 0.0, base[2]]) + np.array([0.0, base[1], 0.0])

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)

        if t <= 0.35 + 1e-6:
            # PHASE A (ticks 0..7, 0.00..0.35s): SEPARATED PREPARATION (`hips_ry == 0.0°`)
            a = smoothstep01(t / 0.35)
            hips_ry = 0.0
            chest_ry = -17.0 - 1.0 * a
            chest_rx = 2.5 - 7.5 * a
            hips_dp = np.array([0.0, -1.15 - 0.85 * a, -1.00 * (1.0 - a)])
            palm_ch = np.array([5.55 + 0.35 * a, 1.45 - 2.45 * a, -3.38 + 0.38 * a])
            aim_yaw = np.array([-0.46 - 0.16 * a, 0.48 - 0.45 * a, -0.76 - 0.02 * a])

            if t <= 0.20 + 1e-6:
                sr = smoothstep01(t / 0.20)
                ankle_r = R_FROM_C3 * (1.0 - sr) + R_SPIN * sr
                ankle_r[1] = 1.5 + 0.95 * math.sin(sr * math.pi)
                ankle_l = L_START_C4.copy()
                fyaw_r = -13.0 * (1.0 - sr)
                fyaw_l = 0.0
            else:
                sl = smoothstep01((t - 0.20) / 0.15)
                ankle_r = R_SPIN.copy()
                ankle_l = L_START_C4 * (1.0 - sl) + L_SPIN * sl
                ankle_l[1] = 1.5 + 0.85 * math.sin(sl * math.pi)
                fyaw_r, fyaw_l = 0.0, 0.0

        elif t <= 1.35 + 1e-6:
            # PHASE B (ticks 7..27, 0.35..1.35s): ACTIVE 360.0° HORIZONTAL SPIN
            a_spin = (t - 0.35) / 1.00
            chest_ry = -18.0 + 8.0 * smoothstep01(min(1.0, a_spin / 0.65)) - 4.0 * smoothstep01(max(0.0, (a_spin - 0.65) / 0.35))
            chest_rx = -5.0 - 1.0 * math.sin(a_spin * math.pi)
            hips_dp = np.array([0.0, -2.00, 0.0])
            palm_ch = np.array([5.9, -1.0, -3.0])
            aim_yaw = np.array([-0.62, 0.03, -0.78])

            if t <= 0.50 + 1e-6:
                s = smoothstep01((t - 0.35) / 0.15)
                theta_l, theta_r = 0.0, 75.0 * s
                ankle_l, ankle_r = _ring_pt(L_SPIN, theta_l), _ring_pt(R_SPIN, theta_r)
                ankle_r[1] = 1.5 + 1.15 * math.sin(s * math.pi)
            elif t <= 0.65 + 1e-6:
                s = smoothstep01((t - 0.50) / 0.15)
                theta_r, theta_l = 75.0, 145.0 * s
                ankle_r, ankle_l = _ring_pt(R_SPIN, theta_r), _ring_pt(L_SPIN, theta_l)
                ankle_l[1] = 1.5 + 1.15 * math.sin(s * math.pi)
            elif t <= 0.85 + 1e-6:
                s = smoothstep01((t - 0.65) / 0.20)
                theta_l, theta_r = 145.0, 75.0 + 140.0 * s
                ankle_l, ankle_r = _ring_pt(L_SPIN, theta_l), _ring_pt(R_SPIN, theta_r)
                ankle_r[1] = 1.5 + 1.15 * math.sin(s * math.pi)
            elif t <= 1.05 + 1e-6:
                s = smoothstep01((t - 0.85) / 0.20)
                theta_r, theta_l = 215.0, 145.0 + 140.0 * s
                ankle_r, ankle_l = _ring_pt(R_SPIN, theta_r), _ring_pt(L_SPIN, theta_l)
                ankle_l[1] = 1.5 + 1.15 * math.sin(s * math.pi)
            elif t <= 1.20 + 1e-6:
                s = smoothstep01((t - 1.05) / 0.15)
                theta_l, theta_r = 285.0, 215.0 + 145.0 * s
                ankle_l = _ring_pt(L_SPIN, theta_l)
                ankle_r = _ring_pt(R_SPIN, theta_r) * (1.0 - s) + R_END * s
                ankle_r[1] = 1.5 + 1.15 * math.sin(s * math.pi)
            else:
                s = smoothstep01((t - 1.20) / 0.15)
                theta_r, theta_l = 360.0, 285.0 + 75.0 * s
                ankle_r = R_END.copy()
                ankle_l = _ring_pt(L_SPIN, theta_l) * (1.0 - s) + L_END * s
                ankle_l[1] = 1.5 + 1.05 * math.sin(s * math.pi)

            hips_ry = 0.5 * (theta_l + theta_r)
            fyaw_l, fyaw_r = theta_l, theta_r

        else:
            # PHASE C (ticks 27..30, 1.35..1.50s): SETTLE BOTH PLANTED AT `360.0°` (= 0.0°) INTO C5 START
            a = smoothstep01((t - 1.35) / 0.15)
            hips_ry = 360.0
            chest_ry = -14.0 - 2.0 * a
            chest_rx = -5.0 + 1.0 * a
            hips_dp = np.array([0.0, -2.00 + 0.30 * a, 0.0])
            palm_ch = np.array([5.9 + 0.3 * a, -1.0 - 0.3 * a, -3.0 - 0.2 * a])
            aim_yaw = np.array([-0.62 + 0.10 * a, 0.03 + 0.11 * a, -0.78 - 0.06 * a])
            ankle_l = L_END.copy()
            ankle_r = R_END.copy()
            fyaw_l, fyaw_r = 360.0, 360.0

        aim_yaw /= float(np.linalg.norm(aim_yaw))
        r, p, p_ch, R_ch, R_yaw = _assemble_torso_and_anchored_legs_v8(
            hips_ry=hips_ry,
            chest_ry=chest_ry,
            chest_rx=chest_rx,
            hips_dp=hips_dp,
            ankle_l_world=ankle_l,
            ankle_r_world=ankle_r,
            foot_yaw_l_world=fyaw_l,
            foot_yaw_r_world=fyaw_r,
        )
        _solve_spear_2h_coupled_v7(r, p, p_ch + R_ch @ palm_ch, R_yaw @ aim_yaw, roll_deg=-8.0)
        frames.append((t, r, p))

    frames[0] = (0.0, copy.deepcopy(c3_end[1]), copy.deepcopy(c3_end[2]))
    return unwrap_frames(frames)


# ==============================================================================
# CONTINUOUS SEAM PREVIEWS (`2->3->4` & `1->5`)
# ==============================================================================
def build_spear_combo_2_to_4_preview_v8() -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c2 = build_spear_combo_2_spin_downcut_v8(1.20, 25)
    c3 = build_spear_combo_3_rising_cut_v8(0.80, 17)
    c4 = build_spear_combo_4_tornado_v8(1.50, 31)
    combined: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]] = []
    t_off = 0.0
    for seg, seg_len in [(c2, 1.20), (c3, 0.80), (c4, 1.50)]:
        for idx, (lt, r, p) in enumerate(seg):
            if idx == 0 and combined:
                continue
            combined.append((round(t_off + lt, 4), copy.deepcopy(r), copy.deepcopy(p)))
        t_off = round(t_off + seg_len, 4)
    return unwrap_frames(combined)


def build_spear_combo_1_to_5_preview_v8() -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c1 = build_spear_combo_1_thrust_v6(0.80, 17, end_to_attack2_gather=True)
    c2 = build_spear_combo_2_spin_downcut_v8(1.20, 25)
    c3 = build_spear_combo_3_rising_cut_v8(0.80, 17)
    c4 = build_spear_combo_4_tornado_v8(1.50, 31)
    c5 = build_spear_combo_5_overhead_slam_v7(1.40, 29, yaw_offset=360.0)

    combined: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]] = []
    t_off = 0.0
    for seg, seg_len in [(c1, 0.80), (c2, 1.20), (c3, 0.80), (c4, 1.50), (c5, 1.40)]:
        for idx, (lt, r, p) in enumerate(seg):
            if idx == 0 and combined:
                continue
            combined.append((round(t_off + lt, 4), copy.deepcopy(r), copy.deepcopy(p)))
        t_off = round(t_off + seg_len, 4)

    for j in range(1, 11):
        a = smoothstep01(j / 10.0)
        lt = round(t_off + j * 0.05, 4)
        hips_ry = 360.0 - 8.0 + 0.5 * a
        chest_ry = -10.0 + 2.0 * a
        chest_rx = -2.0 - 1.0 * a
        hips_dp = np.array([0.0, -1.25 - 0.05 * a, 0.0])
        ankle_l = np.array([-2.6 + 0.4 * a, 1.5, -2.6 + 0.2 * a])
        ankle_r = np.array([+2.8 - 0.4 * a, 1.5, +2.2 - 0.2 * a])
        nr, np_d, p_ch, R_ch, R_yaw = _assemble_torso_and_anchored_legs_v8(
            hips_ry=hips_ry,
            chest_ry=chest_ry,
            chest_rx=chest_rx,
            hips_dp=hips_dp,
            ankle_l_world=ankle_l,
            ankle_r_world=ankle_r,
        )
        palm_ch = np.array([5.6 - 0.2 * a, -1.6 - 0.1 * a, -2.8 + 0.1 * a])
        aim_yaw = np.array([-0.46, 0.28 + 0.02 * a, -0.85])
        _solve_spear_2h_coupled_v7(nr, np_d, p_ch + R_ch @ palm_ch, R_yaw @ aim_yaw, roll_deg=-10.0)
        combined.append((lt, nr, np_d))

    return unwrap_frames(combined)


def generate_all_spear_animations_v8() -> tuple[dict[str, Any], dict[str, Any]]:
    v7_doc = json.loads(V7_ANIM_PATH.read_text(encoding="utf-8"))
    v7_anims = v7_doc["animations"]
    v7_bb = json.loads(V7_BBMODEL_PATH.read_text(encoding="utf-8"))
    v7_bb_by_name = {a["name"]: a for a in v7_bb.get("animations", [])}

    def _preserved(full_name: str) -> tuple[dict[str, Any], dict[str, Any]]:
        g = copy.deepcopy(v7_anims[full_name])
        if full_name in v7_bb_by_name:
            bb_a = copy.deepcopy(v7_bb_by_name[full_name])
        else:
            bb_a = {"name": full_name, "length": float(g["animation_length"]), "loop": bool(g.get("loop", False)), "bones": copy.deepcopy(g["bones"])}
        return g, bb_a

    def _built(full_name: str, length: float, loop: bool, frames: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]) -> tuple[dict[str, Any], dict[str, Any]]:
        ad = _frames_to_anim_dict_v7_exact(full_name, length, loop, frames)
        g = {"animation_length": length, "loop": loop, "bones": ad["bones"]}
        return g, ad

    c2 = build_spear_combo_2_spin_downcut_v8(1.20, 25)
    c3 = build_spear_combo_3_rising_cut_v8(0.80, 17)
    c4 = build_spear_combo_4_tornado_v8(1.50, 31)
    c2_4 = build_spear_combo_2_to_4_preview_v8()
    c1_5 = build_spear_combo_1_to_5_preview_v8()

    entries = [
        ("animation.combatant.spear_guard_idle", *_preserved("animation.combatant.spear_guard_idle")),
        ("animation.combatant.spear_combo_1_thrust", *_preserved("animation.combatant.spear_combo_1_thrust")),
        ("animation.combatant.spear_combo_2_spin_downcut", *_built("animation.combatant.spear_combo_2_spin_downcut", 1.20, False, c2)),
        ("animation.combatant.spear_combo_3_rising_cut", *_built("animation.combatant.spear_combo_3_rising_cut", 0.80, False, c3)),
        ("animation.combatant.spear_combo_4_tornado", *_built("animation.combatant.spear_combo_4_tornado", 1.50, False, c4)),
        ("animation.combatant.spear_combo_5_overhead_slam", *_preserved("animation.combatant.spear_combo_5_overhead_slam")),
        ("animation.combatant.spear_combo_2_to_4_preview", *_built("animation.combatant.spear_combo_2_to_4_preview", 3.50, False, c2_4)),
        ("animation.combatant.spear_combo_1_to_5_preview", *_built("animation.combatant.spear_combo_1_to_5_preview", 6.20, False, c1_5)),
        ("animation.combatant.run_start", *_preserved("animation.combatant.run_start")),
        ("animation.combatant.run_loop", *_preserved("animation.combatant.run_loop")),
        ("animation.combatant.run_stop", *_preserved("animation.combatant.run_stop")),
        ("animation.combatant.jump_start", *_preserved("animation.combatant.jump_start")),
        ("animation.combatant.fall_loop", *_preserved("animation.combatant.fall_loop")),
        ("animation.combatant.land", *_preserved("animation.combatant.land")),
    ]

    gecko_anims = {name: g for name, g, _ in entries}
    gecko_doc = {"format_version": "1.8.0", "animations": gecko_anims}

    DESIGN_LAB_V8_DIR.mkdir(parents=True, exist_ok=True)
    anim_out = DESIGN_LAB_V8_DIR / "ag_d_v8_spear.animation.json"
    anim_out.write_text(json.dumps(gecko_doc, indent=2), encoding="utf-8")

    # Preserve exact v7 bbmodel animation keyframe timing/interp for preserved clips, inject updated for v8 clips
    bb_base, _ = build_spear_combatant_v8_bbmodel()
    updated_dicts = [ad for name, _, ad in entries if name not in PRESERVED_V7_CLIPS]
    updated_bb = inject_anims_into_bbmodel_v4(copy.deepcopy(bb_base), updated_dicts)
    upd_by_name = {a["name"]: a for a in updated_bb["animations"]}
    final_bb_anims = []
    for name, _, _ in entries:
        if name in PRESERVED_V7_CLIPS and name in v7_bb_by_name:
            final_bb_anims.append(copy.deepcopy(v7_bb_by_name[name]))
        elif name in upd_by_name:
            final_bb_anims.append(upd_by_name[name])
    bb_base["animations"] = final_bb_anims

    bb_out = DESIGN_LAB_V8_DIR / "ag_d_v8_spear.bbmodel"
    bb_out.write_text(json.dumps(bb_base, indent=2), encoding="utf-8")
    return gecko_doc, bb_base
