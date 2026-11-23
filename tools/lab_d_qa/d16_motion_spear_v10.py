"""
D16 FASE 1: Biomechanical Motion Engine v10 (`ag_d_v10_spear`)
Builds directly on committed v9 (`ag_d_v9_spear`, fast C4 1.00s):
- Preserves C2 (`1.20s`), C3 (`0.90s`), C4 (`1.00s` fast circular sweep), and C5 (`1.40s`) bit-exact vs v9.
- Fixes `spear_guard_idle` & `spear_combo_1_thrust` right-hand/waist-sash clearance (`-1.404 BB` -> `0` severe OBB hits).
- Reconstructs armed locomotion (`run_start`, `run_loop`, `run_stop`, `jump_start`, `fall_loop`, `land`):
  * Dynamic shoulder/clavicle counter-rotation (`shoulder_right`, `shoulder_left`) synchronized with torso twist and arm pump;
  * Natural elbow/wrist spear carriage cleanly clear of chest/lamella/sash armor (`0` severe OBB hits instead of `-2.96 BB`);
  * Grounded stride transitions (`spear_guard_idle <-> run_start <-> run_loop <-> run_stop <-> spear_guard_idle` via `spear_run_chain_preview`);
  * Zero face occlusion (`0%`), tight coupled 2H grip (`< 0.002 blk`), and smooth continuous `1->5->guard` chain.
"""

from __future__ import annotations

import copy
import json
import math
from typing import Any

import numpy as np

from d9_rig_and_weapons import (
    compute_sole_contact_y,
    fk_solve,
    rot_zyx_matrix,
)
from d10_motion_v4 import (
    _base_run_cycle_frame_v4,
    build_fall_loop_v4,
    build_jump_start_v4,
    build_land_v4,
    build_run_loop_v4,
    build_run_start_v4,
    build_run_stop_v4,
    inject_anims_into_bbmodel_v4,
    lerp_angle_dict,
    smoothstep01,
    solve_leg_pose_to_foot_world,
)
from d12_motion_spear_v6 import (
    _extract_frames_from_v4_dict,
    _solve_grounded_stance_v6,
    unwrap_frames,
)
from d13_motion_spear_v7 import (
    _frames_to_anim_dict_v7_exact,
    _solve_right_arm_and_aim_v7,
    _solve_spear_2h_coupled_v7,
)
from d16_rig_spear_v10 import (
    DESIGN_LAB_V10_DIR,
    V9_ANIM_PATH,
    V9_BBMODEL_PATH,
    build_spear_combatant_v10_bbmodel,
)

PRESERVED_V9_COMBAT_CLIPS = (
    "animation.combatant.spear_combo_2_spin_downcut",
    "animation.combatant.spear_combo_3_rising_cut",
    "animation.combatant.spear_combo_4_tornado",
    "animation.combatant.spear_combo_5_overhead_slam",
)

GUARD_PALM_WORLD = np.array([5.55, 13.65, -2.70])
GUARD_AIM_WORLD = np.array([-0.46, 0.28, -0.84])


# ==============================================================================
# 1. GUARD IDLE v10 (40 ticks = 2.00s, loop=True, 0 severe OBB hits)
# ==============================================================================
def build_spear_guard_idle_v10(
    duration: float = 2.00,
    n_frames: int = 41,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        u = t / duration
        ang = 2.0 * math.pi * u
        breath = math.sin(ang)
        breath2 = math.cos(ang)

        hips_y = -1.25 - 0.12 * breath
        r, p = _solve_grounded_stance_v6(
            hips_rot=[-1.5 + 0.5 * breath, -8.0 + 0.5 * breath2, 0.0],
            hips_dp=[0.12 * breath2, hips_y, 0.0],
            ankle_l_world=np.array([-2.3, 1.5, -2.5]),
            ankle_r_world=np.array([+2.5, 1.5, +2.2]),
        )
        r["spine"] = [round(-1.5 + 0.6 * breath, 3), -2.0, 0.0]
        r["chest"] = [round(-2.0 + 1.8 * breath, 3), round(-4.0 - 0.5 * breath2, 3), 0.0]
        r["neck"] = [round(1.5 - 0.6 * breath, 3), 5.0, 0.0]
        r["head"] = [round(3.5 - 1.6 * breath, 3), 9.0, 0.0]

        r["shoulder_right"] = [round(2.0 + 1.2 * breath, 3), 12.0, round(4.0 + 0.6 * breath, 3)]
        r["shoulder_left"] = [round(0.5 + 1.2 * breath, 3), -16.0, round(-4.0 - 0.6 * breath, 3)]

        palm_pref = np.array([GUARD_PALM_WORLD[0], GUARD_PALM_WORLD[1] + 0.22 * breath, GUARD_PALM_WORLD[2]])
        aim_dir = np.array([GUARD_AIM_WORLD[0], GUARD_AIM_WORLD[1] + 0.025 * breath, GUARD_AIM_WORLD[2]])
        _solve_spear_2h_coupled_v7(r, p, palm_pref, aim_dir, roll_deg=-10.0)
        frames.append((t, r, p))

    frames[-1] = (duration, copy.deepcopy(frames[0][1]), copy.deepcopy(frames[0][2]))
    return unwrap_frames(frames)


# ==============================================================================
# 2. ATTACK 1 v10: 1-HANDED THRUST (16t = 0.80s, 0 severe OBB hits, clean C1->C2 & Guard seams)
# ==============================================================================
def build_spear_combo_1_thrust_v10(
    duration: float = 0.80,
    n_frames: int = 17,
    end_to_attack2_gather: bool = False,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    idle0 = build_spear_guard_idle_v10(2.00, 41)[0]
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        if t <= 0.15 + 1e-6:
            a = smoothstep01(t / 0.15)
            hips_ry = -8.0 - 18.0 * a
            chest_ry = -4.0 - 16.0 * a
            chest_rx = -2.0 + 4.0 * a
            hips_dp = [0.3 * a, -1.25 - 0.55 * a, 0.8 * a]
            palm_t = np.array([
                GUARD_PALM_WORLD[0] + (6.85 - GUARD_PALM_WORLD[0]) * a + 0.45 * math.sin(a * math.pi),
                GUARD_PALM_WORLD[1] + (14.45 - GUARD_PALM_WORLD[1]) * a,
                GUARD_PALM_WORLD[2] + (1.40 - GUARD_PALM_WORLD[2]) * a,
            ])
            aim_d = GUARD_AIM_WORLD * (1.0 - a) + np.array([-0.05, 0.08, -0.99]) * a
            l_arm_u = [-12.0 * a, -18.0 * a, -18.0]
            l_arm_l = [55.0 + 18.0 * a, 0.0, 0.0]
            l_hand = [-10.0, 8.0, 0.0]
            use_2h_blend = max(0.0, 1.0 - a * 1.4)
        elif t <= 0.35 + 1e-6:
            a = smoothstep01((t - 0.15) / 0.20)
            hips_ry = -26.0 + 36.0 * a
            chest_ry = -20.0 + 42.0 * a
            chest_rx = 2.0 - 14.0 * a
            hips_dp = [0.3 - 0.5 * a, -1.80 - 0.15 * math.sin(a * math.pi), 0.8 - 2.4 * a]
            palm_t = np.array([
                6.85 - 2.05 * (a ** 1.35) + 1.15 * math.sin(a * math.pi),
                14.45 + 2.05 * a,
                1.40 - 10.20 * a,
            ])
            aim_d = np.array([-0.04, 0.08 - 0.04 * a, -0.996])
            l_arm_u = [-12.0 - 18.0 * a, -18.0 - 14.0 * a, -18.0 - 8.0 * a]
            l_arm_l = [73.0 - 25.0 * a, 0.0, 0.0]
            l_hand = [-10.0, 8.0, 0.0]
            use_2h_blend = 0.0
        elif t <= 0.45 + 1e-6:
            a = (t - 0.35) / 0.10
            hips_ry = 10.0
            chest_ry = 22.0
            chest_rx = -12.0
            hips_dp = [-0.2, -1.80, -1.6 - 0.15 * math.sin(a * math.pi)]
            palm_t = np.array([4.80, 16.50, -8.80 - 0.40 * math.sin(a * math.pi)])
            aim_d = np.array([-0.04, 0.04, -0.998])
            l_arm_u = [-30.0, -32.0, -26.0]
            l_arm_l = [48.0, 0.0, 0.0]
            l_hand = [-10.0, 8.0, 0.0]
            use_2h_blend = 0.0
        else:
            a = smoothstep01((t - 0.45) / 0.35)
            target_ry = -14.0 if end_to_attack2_gather else -8.0
            target_chy = -12.0 if end_to_attack2_gather else -4.0
            hips_ry = 10.0 + (target_ry - 10.0) * a
            chest_ry = 22.0 + (target_chy - 22.0) * a
            chest_rx = -12.0 + (9.0 if end_to_attack2_gather else 10.0) * a
            hips_dp = [
                -0.2 + (0.4 if end_to_attack2_gather else 0.2) * a,
                -1.80 + (0.45 if end_to_attack2_gather else 0.55) * a,
                -1.6 + (2.0 if end_to_attack2_gather else 1.6) * a,
            ]
            end_palm = np.array([7.20, 15.40, -2.80]) if end_to_attack2_gather else GUARD_PALM_WORLD.copy()
            end_aim = np.array([0.18, 0.06, -0.98]) if end_to_attack2_gather else GUARD_AIM_WORLD.copy()
            palm_t = np.array([4.80, 16.50, -8.80]) * (1.0 - a) + end_palm * a
            aim_d = np.array([-0.04, 0.04, -0.998]) * (1.0 - a) + end_aim * a
            l_arm_u = [
                -30.0 + (22.0 if end_to_attack2_gather else 36.0) * a,
                -32.0 + (18.0 if end_to_attack2_gather else 20.0) * a,
                -26.0 + 10.0 * a,
            ]
            l_arm_l = [48.0 + (0.0 if end_to_attack2_gather else -6.0) * a, 0.0, 0.0]
            l_hand = [-10.0 + (0.0 if end_to_attack2_gather else 10.0) * a, 8.0 + (0.0 if end_to_attack2_gather else -8.0) * a, 0.0]
            use_2h_blend = 0.0 if end_to_attack2_gather else max(0.0, (a - 0.55) / 0.45)

        r, p = _solve_grounded_stance_v6(
            hips_rot=[-2.0, hips_ry, 0.0],
            hips_dp=hips_dp,
            ankle_l_world=np.array([-2.3, 1.5, -2.6]),
            ankle_r_world=np.array([+2.5, 1.5, +2.3]),
        )
        r["spine"] = [round(0.4 * chest_rx, 3), round(0.35 * chest_ry, 3), 0.0]
        r["chest"] = [round(chest_rx, 3), round(chest_ry, 3), 0.0]
        r["neck"] = [round(-0.4 * chest_rx, 3), round(-0.4 * chest_ry, 3), 0.0]
        r["head"] = [round(-0.6 * chest_rx, 3), round(-0.6 * chest_ry, 3), 0.0]
        r["shoulder_right"] = [2.0, 14.0, 5.0]
        r["shoulder_left"] = [1.0, -16.0, -5.0]

        _solve_right_arm_and_aim_v7(r, p, palm_t, aim_d, roll_deg=-8.0)

        if use_2h_blend > 0.01:
            r_2h = copy.deepcopy(r)
            _solve_spear_2h_coupled_v7(r_2h, p, palm_t, aim_d, roll_deg=-10.0)
            for b in ("shoulder_left", "arm_upper_left", "arm_lower_left", "hand_left"):
                v_free = [l_arm_u, l_arm_l, l_hand][["arm_upper_left", "arm_lower_left", "hand_left"].index(b)] if b != "shoulder_left" else r["shoulder_left"]
                v_lock = r_2h[b]
                r[b] = [round(v_free[j] * (1.0 - use_2h_blend) + v_lock[j] * use_2h_blend, 2) for j in range(3)]
            if use_2h_blend > 0.85:
                r = r_2h
        else:
            r["arm_upper_left"] = [round(v, 2) for v in l_arm_u]
            r["arm_lower_left"] = [round(v, 2) for v in l_arm_l]
            r["hand_left"] = [round(v, 2) for v in l_hand]

        frames.append((t, r, p))

    frames[0] = (0.0, copy.deepcopy(idle0[1]), copy.deepcopy(idle0[2]))
    if not end_to_attack2_gather:
        frames[-1] = (duration, copy.deepcopy(idle0[1]), copy.deepcopy(idle0[2]))
    return unwrap_frames(frames)


# ==============================================================================
# 3. ARMED LOCOMOTION v10: NATURAL SHOULDERS/TORSO/ARMS + ZERO OBB HAND CLIP
# ==============================================================================
def _apply_spear_loco_2h_v10(
    frames_in: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]],
    clip_type: str,
    length: float,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    """
    Armed spear locomotion with:
    - Real dynamic shoulder/clavicle motion (`shoulder_right`, `shoulder_left`) coupled to chest twist & gait phase;
    - Athletic palm/elbow envelope cleanly outside chest/lamella/sash armor (`0` severe OBB penetrations);
    - Exact 2H locked shaft carriage (`grip <= 0.002 blk`, `0%` face occlusion).
    """
    out = []
    for t, r_in, p_in in frames_in:
        r = copy.deepcopy(r_in)
        p = copy.deepcopy(p_in)
        u = t / max(1e-6, length)
        ang = 2.0 * math.pi * u

        if clip_type == "fall_loop":
            w = math.sin(ang)
            r["leg_upper_right"] = [round(38.0 + 7.0 * w, 3), 0.0, 4.0]
            r["leg_lower_right"] = [round(-74.0 - 9.0 * w, 3), 0.0, 0.0]
            r["foot_right"] = [round(22.0 + 5.0 * w, 3), 0.0, 0.0]
            r["leg_upper_left"] = [round(14.0 - 7.0 * w, 3), 0.0, -4.0]
            r["leg_lower_left"] = [round(-44.0 + 9.0 * w, 3), 0.0, 0.0]
            r["foot_left"] = [round(28.0 - 5.0 * w, 3), 0.0, 0.0]
            r["hips"][0] = round(-5.0 + 2.5 * w, 3)
            r["chest"][0] = round(-6.0 - 2.5 * w, 3)

        chry = float(r.get("chest", [0.0, 0.0, 0.0])[1])

        if clip_type == "run_loop":
            # Active shoulder pump & scapula counter-swing synchronized with legs/chest!
            r["shoulder_right"] = [
                round(2.5 + 3.5 * math.cos(ang), 3),
                round(14.0 - 0.35 * chry + 4.5 * math.sin(ang), 3),
                round(5.5 + 2.5 * math.sin(ang), 3),
            ]
            r["shoulder_left"] = [
                round(1.5 - 3.5 * math.cos(ang), 3),
                round(-17.0 - 0.35 * chry - 4.5 * math.sin(ang), 3),
                round(-5.5 + 2.5 * math.sin(ang), 3),
            ]
        elif clip_type in ("run_start", "run_stop"):
            env = math.sin(u * math.pi)
            r["shoulder_right"] = [round(2.5 + 2.0 * env, 3), round(14.0 - 0.30 * chry, 3), round(6.5 + 1.5 * env, 3)]
            r["shoulder_left"] = [round(1.5 - 2.0 * env, 3), round(-18.0 - 0.30 * chry, 3), round(-7.5 - 1.5 * env, 3)]
        else:
            r["shoulder_right"] = [2.5, round(13.5 - 0.20 * chry, 3), 5.5]
            r["shoulder_left"] = [1.5, round(-17.0 - 0.20 * chry, 3), -6.5]

        fk_body = fk_solve(r, p)
        p_ch, R_ch = fk_body["chest"]

        if clip_type == "run_loop":
            palm_loc = np.array([
                5.65 + 0.40 * math.sin(ang),
                -0.65 + 0.60 * math.cos(2.0 * ang),
                -3.05 - 0.45 * math.cos(ang),
            ])
            aim_w = np.array([
                -0.46 - 0.04 * math.cos(ang),
                0.22 + 0.05 * math.sin(2.0 * ang),
                -0.86,
            ])
        elif clip_type == "fall_loop":
            w = math.sin(ang)
            palm_loc = np.array([5.75, -0.10 + 0.50 * w, -3.10])
            aim_w = np.array([-0.46, 0.24 + 0.06 * w, -0.85])
        elif clip_type == "jump_start":
            dip = -1.1 * math.sin(min(1.0, u / 0.45) * math.pi) if u < 0.45 else 0.7 * (u - 0.45) / 0.55
            palm_loc = np.array([5.75, 0.55 + 0.45 * dip, -3.50])
            aim_w = np.array([-0.58, 0.22 + 0.14 * dip, -0.78])
        elif clip_type == "land":
            squash = math.sin(u * math.pi)
            palm_loc = np.array([5.75, 0.50 - 0.25 * squash, -3.50])
            aim_w = np.array([-0.58, 0.22 - 0.12 * squash, -0.78])
        else:
            # run_start / run_stop smooth shoulder & carry arc cleanly ahead of waist armor
            palm_loc = np.array([
                5.85 + 0.20 * math.sin(u * math.pi),
                0.35 - 0.20 * math.sin(u * math.pi),
                -3.35 - 0.15 * u,
            ])
            aim_w = np.array([-0.46, 0.24, -0.85])

        palm_w = p_ch + R_ch @ palm_loc
        _solve_spear_2h_coupled_v7(r, p, palm_w, aim_w, roll_deg=-10.0)
        out.append((t, r, p))

    if clip_type in ("run_loop", "fall_loop") and out:
        out[-1] = (length, copy.deepcopy(out[0][1]), copy.deepcopy(out[0][2]))
    return unwrap_frames(out)


def _solve_legs_grounded_step_v10(
    rr: dict[str, list[float]],
    pp: dict[str, list[float]],
    ankle_l_tgt: np.ndarray | None = None,
    ankle_r_tgt: np.ndarray | None = None,
    left_override: tuple[list[float], list[float], list[float]] | None = None,
    right_override: tuple[list[float], list[float], list[float]] | None = None,
) -> None:
    """Solve IK feet / override swing legs and clamp sole height to y=0 without horizontal drift."""
    for _ in range(2):
        fk_b = fk_solve(rr, pp)
        hr_tuple = (float(rr["hips"][0]), float(rr["hips"][1]), float(rr["hips"][2]))
        if left_override is not None:
            rr["leg_upper_left"], rr["leg_lower_left"], rr["foot_left"] = [list(v) for v in left_override]
        elif ankle_l_tgt is not None:
            lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(fk_b["leg_upper_left"][0], ankle_l_tgt, hr_tuple)
            rr["leg_upper_left"], rr["leg_lower_left"], rr["foot_left"] = lu_l, ll_l, ft_l
        if right_override is not None:
            rr["leg_upper_right"], rr["leg_lower_right"], rr["foot_right"] = [list(v) for v in right_override]
        elif ankle_r_tgt is not None:
            lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(fk_b["leg_upper_right"][0], ankle_r_tgt, hr_tuple)
            rr["leg_upper_right"], rr["leg_lower_right"], rr["foot_right"] = lu_r, ll_r, ft_r
        yr, yl = compute_sole_contact_y(rr, pp)
        y_min = min(yr, yl)
        if abs(y_min) > 1e-3:
            pp["hips"][1] = round(float(pp["hips"][1]) - y_min, 3)


def build_armed_run_start_v10(duration: float = 0.30, n_frames: int = 7) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    guard0 = build_spear_guard_idle_v10(2.00, 41)[0]
    run0 = _apply_spear_loco_2h_v10(_extract_frames_from_v4_dict(build_run_loop_v4("spear")), "run_loop", 0.60)[0]

    l_guard_ank = np.array([-2.3, 1.5, -2.5])
    r_guard_ank = np.array([+2.5, 1.5, +2.2])
    r_run0_ank = np.array([+2.1, 1.5, -2.2])

    out_locked = []
    phase_l_takeoff = None
    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        if i == 0:
            out_locked.append((0.0, copy.deepcopy(guard0[1]), copy.deepcopy(guard0[2])))
            continue
        if i == n_frames - 1:
            out_locked.append((duration, copy.deepcopy(run0[1]), copy.deepcopy(run0[2])))
            continue

        u = i / (n_frames - 1)
        a = smoothstep01(u)
        rr = lerp_angle_dict(guard0[1], run0[1], a)
        pp = {
            "hips": [
                guard0[2]["hips"][k] * (1.0 - a) + run0[2]["hips"][k] * a
                for k in range(3)
            ]
        }
        pp["hips"][1] -= 0.55 * math.sin(u * math.pi)

        if i <= 3:
            # Left stance stays planted stationary at guard0 (-2.3, 1.5, -2.5); right swings forward with clear sole lift.
            su_r = smoothstep01(i / 4.0)
            lift_r = 1.85 * math.sin((i / 4.0) * math.pi)
            ank_r = r_guard_ank * (1.0 - su_r) + r_run0_ank * su_r + np.array([0.0, lift_r, 0.0])
            _solve_legs_grounded_step_v10(rr, pp, ankle_l_tgt=l_guard_ank, ankle_r_tgt=ank_r)
            if i == 3:
                phase_l_takeoff = copy.deepcopy(rr)
        else:
            # Right plants stationary at run0 touchdown (+2.1, 1.5, -2.2) while left swings smoothly into run0 swing pose.
            assert phase_l_takeoff is not None
            su_l = (i - 3) / 3.0
            su_hip = su_l ** 1.5
            su_kn = smoothstep01(su_l)
            l_hip = [phase_l_takeoff["leg_upper_left"][j] * (1.0 - su_hip) + run0[1]["leg_upper_left"][j] * su_hip for j in range(3)]
            l_kn = [phase_l_takeoff["leg_lower_left"][j] * (1.0 - su_kn) + run0[1]["leg_lower_left"][j] * su_kn for j in range(3)]
            l_ft = [phase_l_takeoff["foot_left"][j] * (1.0 - su_kn) + run0[1]["foot_left"][j] * su_kn for j in range(3)]
            # Lift knee/ankle cleanly into sprint swing so left sole clears floor without toe-drag (`yl > 0.6 BB`).
            lift_arc = math.sin(su_l * math.pi)
            l_hip[0] -= 10.0 * lift_arc
            l_kn[0] -= 32.0 * lift_arc
            l_ft[0] -= 16.0 * lift_arc
            _solve_legs_grounded_step_v10(rr, pp, ankle_r_tgt=r_run0_ank, left_override=(l_hip, l_kn, l_ft))

        chry = float(rr["chest"][1])
        rr["shoulder_right"] = [round(2.5 + 2.0 * math.sin(u * math.pi), 3), round(14.0 - 0.30 * chry, 3), round(6.5 + 1.5 * math.sin(u * math.pi), 3)]
        rr["shoulder_left"] = [round(1.5 - 2.0 * math.sin(u * math.pi), 3), round(-18.0 - 0.30 * chry, 3), round(-7.5 - 1.5 * math.sin(u * math.pi), 3)]
        fk_b = fk_solve(rr, pp)
        p_ch, R_ch = fk_b["chest"]
        palm_loc = np.array([5.85 + 0.15 * math.sin(u * math.pi), 0.25 - 0.15 * math.sin(u * math.pi), -3.30 - 0.10 * u])
        _solve_spear_2h_coupled_v7(rr, pp, p_ch + R_ch @ palm_loc, np.array([-0.46, 0.24, -0.85]), roll_deg=-10.0)
        out_locked.append((t, rr, pp))
    return unwrap_frames(out_locked)


def build_armed_run_loop_v10(duration: float = 0.60) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    raw = _extract_frames_from_v4_dict(build_run_loop_v4("spear"))
    return _apply_spear_loco_2h_v10(raw, "run_loop", duration)


def build_armed_run_stop_v10(duration: float = 0.40, n_frames: int = 9) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    guard0 = build_spear_guard_idle_v10(2.00, 41)[0]
    run_mid = _apply_spear_loco_2h_v10(_extract_frames_from_v4_dict(build_run_loop_v4("spear")), "run_loop", 0.60)[6]

    l_mid_ank = np.array([-2.1, 1.5, -2.2])
    l_guard_ank = np.array([-2.3, 1.5, -2.5])
    r_guard_ank = np.array([+2.5, 1.5, +2.2])
    fk_rm = fk_solve(run_mid[1], run_mid[2])
    r_mid_ank = np.array([float(fk_rm["foot_right"][0][0]), max(2.2, float(fk_rm["foot_right"][0][1])), float(fk_rm["foot_right"][0][2])])

    frames = []
    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        if i == 0:
            frames.append((0.0, copy.deepcopy(run_mid[1]), copy.deepcopy(run_mid[2])))
            continue
        if i == n_frames - 1:
            frames.append((duration, copy.deepcopy(guard0[1]), copy.deepcopy(guard0[2])))
            continue

        u = i / (n_frames - 1)
        a = smoothstep01(u)
        rr = lerp_angle_dict(run_mid[1], guard0[1], a)
        pp = {
            "hips": [
                run_mid[2]["hips"][k] * (1.0 - a) + guard0[2]["hips"][k] * a
                for k in range(3)
            ]
        }
        pp["hips"][1] -= 0.65 * math.sin(u * math.pi)
        rr["chest"][0] = round(max(-4.5, float(rr["chest"][0])), 3)

        if i <= 2:
            # Left stance stays planted stationary at run_mid (-2.1, 1.5, -2.2); right leg lowers from swing toward back anchor.
            su_r = smoothstep01(i / 3.0)
            ank_r = r_mid_ank * (1.0 - su_r) + r_guard_ank * su_r + np.array([0.0, 1.25 * math.sin((i / 3.0) * math.pi), 0.0])
            _solve_legs_grounded_step_v10(rr, pp, ankle_l_tgt=l_mid_ank, ankle_r_tgt=ank_r)
        elif i == 3:
            # Double-support braking handoff before micro-step left settling.
            _solve_legs_grounded_step_v10(rr, pp, ankle_l_tgt=l_mid_ank, ankle_r_tgt=r_guard_ank)
        elif i <= 5:
            # Right stance stays planted stationary at guard0 (+2.5, 1.5, +2.2); left takes a crisp 2-tick lifted settling step.
            su_l = smoothstep01((i - 3) / 3.0)
            lift_l = 1.25 * math.sin(((i - 3) / 3.0) * math.pi)
            ank_l = l_mid_ank * (1.0 - su_l) + l_guard_ank * su_l + np.array([0.0, lift_l, 0.0])
            _solve_legs_grounded_step_v10(rr, pp, ankle_l_tgt=ank_l, ankle_r_tgt=r_guard_ank)
        else:
            # Both feet planted stationary at guard0 while torso & spear settle smoothly.
            _solve_legs_grounded_step_v10(rr, pp, ankle_l_tgt=l_guard_ank, ankle_r_tgt=r_guard_ank)

        chry = float(rr["chest"][1])
        rr["shoulder_right"] = [round(2.5 + 2.0 * math.sin(u * math.pi), 3), round(14.0 - 0.30 * chry, 3), round(6.5 + 1.5 * math.sin(u * math.pi), 3)]
        rr["shoulder_left"] = [round(1.5 - 2.0 * math.sin(u * math.pi), 3), round(-18.0 - 0.30 * chry, 3), round(-6.5 - 1.5 * math.sin(u * math.pi), 3)]
        fk_b = fk_solve(rr, pp)
        p_ch, R_ch = fk_b["chest"]
        palm_loc = np.array([5.65 + 0.10 * math.sin(u * math.pi), 0.55 - 0.15 * math.sin(u * math.pi), -3.45 + 0.25 * u])
        _solve_spear_2h_coupled_v7(rr, pp, p_ch + R_ch @ palm_loc, np.array([-0.60, 0.24 + 0.04 * u, -0.76]), roll_deg=-10.0)
        frames.append((t, rr, pp))
    return unwrap_frames(frames)


def build_spear_run_chain_preview_v10() -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    """Continuous armed run preview: guard -> run_start (0.30s) -> run_loop 1.5x (0.90s) -> run_stop (0.40s) -> guard (1.60s = 32t)."""
    rs = build_armed_run_start_v10(0.30, 7)
    rl = build_armed_run_loop_v10(0.60)
    rl_half = rl[:7]  # 0.00..0.30s ending at exact run_mid matching run_stop[0]!
    rst = build_armed_run_stop_v10(0.40)
    combined: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]] = []
    t_off = 0.0
    for seg, seg_len in [(rs, 0.30), (rl, 0.60), (rl_half, 0.30), (rst, 0.40)]:
        for idx, (lt, r, p) in enumerate(seg):
            if idx == 0 and combined:
                continue
            combined.append((round(t_off + lt, 4), copy.deepcopy(r), copy.deepcopy(p)))
        t_off = round(t_off + seg_len, 4)
    return unwrap_frames(combined)


# ==============================================================================
# 4. CONTINUOUS COMBO CHAINS (`1->5->Guarda` & `2->3->4` reusing preserved v9 C2..C5)
# ==============================================================================
def build_spear_combo_1_to_5_preview_v10(
    c2: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]],
    c3: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]],
    c4: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]],
    c5: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]],
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c1 = build_spear_combo_1_thrust_v10(0.80, 17, end_to_attack2_gather=True)
    guard0 = build_spear_guard_idle_v10(2.00, 41)[0]

    combined: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]] = []
    t_off = 0.0
    for seg, seg_len in [(c1, 0.80), (c2, 1.20), (c3, 0.90), (c4, 1.00), (c5, 1.40)]:
        for idx, (lt, r, p) in enumerate(seg):
            if idx == 0 and combined:
                continue
            combined.append((round(t_off + lt, 4), copy.deepcopy(r), copy.deepcopy(p)))
        t_off = round(t_off + seg_len, 4)

    # Smooth 0.50s return from C5 (+360 yaw) into fixed Guard Idle (+360 deg mod)
    last_r, last_p = copy.deepcopy(c5[-1][1]), copy.deepcopy(c5[-1][2])
    tgt_r = copy.deepcopy(guard0[1])
    tgt_r["hips"][1] = float(guard0[1]["hips"][1]) + 360.0
    tgt_p = copy.deepcopy(guard0[2])
    for j in range(1, 11):
        a = smoothstep01(j / 10.0)
        lt = round(t_off + j * 0.05, 4)
        rr = lerp_angle_dict(last_r, tgt_r, a)
        pp = {"hips": [last_p["hips"][k] * (1.0 - a) + tgt_p["hips"][k] * a for k in range(3)]}
        yr, yl = compute_sole_contact_y(rr, pp)
        pp["hips"][1] = round(pp["hips"][1] - min(yr, yl), 3)
        fk_b = fk_solve(rr, pp)
        p_ch, R_ch = fk_b["chest"]
        palm_loc = np.array([5.65 - 0.10 * a, -1.30 + 0.25 * a, -3.20 + 0.10 * a])
        _solve_spear_2h_coupled_v7(rr, pp, p_ch + R_ch @ palm_loc, GUARD_AIM_WORLD.copy(), roll_deg=-10.0)
        combined.append((lt, rr, pp))

    return unwrap_frames(combined)


def generate_all_spear_animations_v10() -> tuple[dict[str, Any], dict[str, Any]]:
    v9_doc = json.loads(V9_ANIM_PATH.read_text(encoding="utf-8"))
    v9_anims = v9_doc["animations"]
    v9_bb = json.loads(V9_BBMODEL_PATH.read_text(encoding="utf-8"))
    v9_bb_by_name = {a["name"]: a for a in v9_bb.get("animations", [])}

    def _preserved(full_name: str) -> tuple[dict[str, Any], dict[str, Any]]:
        g = copy.deepcopy(v9_anims[full_name])
        if full_name in v9_bb_by_name:
            bb_a = copy.deepcopy(v9_bb_by_name[full_name])
        else:
            bb_a = {"name": full_name, "length": float(g["animation_length"]), "loop": bool(g.get("loop", False)), "bones": copy.deepcopy(g["bones"])}
        return g, bb_a

    def _built(full_name: str, length: float, loop: bool, frames: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]) -> tuple[dict[str, Any], dict[str, Any]]:
        ad = _frames_to_anim_dict_v7_exact(full_name, length, loop, frames)
        g = {"animation_length": length, "loop": loop, "bones": ad["bones"]}
        return g, ad

    guard_frames = build_spear_guard_idle_v10(2.00, 41)
    c1_frames = build_spear_combo_1_thrust_v10(0.80, 17, end_to_attack2_gather=False)

    # Extract exact C2..C5 from preserved v9 frames (with +360 yaw offset for C5 inside 1->5 chain)
    c2_frames = _extract_frames_from_v4_dict(v9_anims["animation.combatant.spear_combo_2_spin_downcut"])
    c3_frames = _extract_frames_from_v4_dict(v9_anims["animation.combatant.spear_combo_3_rising_cut"])
    c4_frames = _extract_frames_from_v4_dict(v9_anims["animation.combatant.spear_combo_4_tornado"])
    c5_raw = _extract_frames_from_v4_dict(v9_anims["animation.combatant.spear_combo_5_overhead_slam"])
    c5_chain = []
    for t, r, p in c5_raw:
        rr = copy.deepcopy(r)
        rr["hips"][1] = round(float(rr["hips"][1]) + 360.0, 3)
        c5_chain.append((t, rr, copy.deepcopy(p)))

    c1_5_frames = build_spear_combo_1_to_5_preview_v10(c2_frames, c3_frames, c4_frames, c5_chain)

    run_start_frames = build_armed_run_start_v10(0.30, 7)
    run_loop_frames = build_armed_run_loop_v10(0.60)
    run_stop_frames = build_armed_run_stop_v10(0.40)
    run_chain_frames = build_spear_run_chain_preview_v10()

    jump_frames = _apply_spear_loco_2h_v10(_extract_frames_from_v4_dict(build_jump_start_v4("spear")), "jump_start", 0.35)
    fall_frames = _apply_spear_loco_2h_v10(_extract_frames_from_v4_dict(build_fall_loop_v4("spear")), "fall_loop", 0.60)
    land_frames = _apply_spear_loco_2h_v10(_extract_frames_from_v4_dict(build_land_v4("spear")), "land", 0.35)

    entries = [
        ("animation.combatant.spear_guard_idle", *_built("animation.combatant.spear_guard_idle", 2.00, True, guard_frames)),
        ("animation.combatant.spear_combo_1_thrust", *_built("animation.combatant.spear_combo_1_thrust", 0.80, False, c1_frames)),
        ("animation.combatant.spear_combo_2_spin_downcut", *_preserved("animation.combatant.spear_combo_2_spin_downcut")),
        ("animation.combatant.spear_combo_3_rising_cut", *_preserved("animation.combatant.spear_combo_3_rising_cut")),
        ("animation.combatant.spear_combo_4_tornado", *_preserved("animation.combatant.spear_combo_4_tornado")),
        ("animation.combatant.spear_combo_5_overhead_slam", *_preserved("animation.combatant.spear_combo_5_overhead_slam")),
        ("animation.combatant.spear_combo_2_to_4_preview", *_preserved("animation.combatant.spear_combo_2_to_4_preview")),
        ("animation.combatant.spear_combo_1_to_5_preview", *_built("animation.combatant.spear_combo_1_to_5_preview", 5.80, False, c1_5_frames)),
        ("animation.combatant.run_start", *_built("animation.combatant.run_start", 0.30, False, run_start_frames)),
        ("animation.combatant.run_loop", *_built("animation.combatant.run_loop", 0.60, True, run_loop_frames)),
        ("animation.combatant.run_stop", *_built("animation.combatant.run_stop", 0.40, False, run_stop_frames)),
        ("animation.combatant.spear_run_chain_preview", *_built("animation.combatant.spear_run_chain_preview", 1.60, False, run_chain_frames)),
        ("animation.combatant.jump_start", *_built("animation.combatant.jump_start", 0.35, False, jump_frames)),
        ("animation.combatant.fall_loop", *_built("animation.combatant.fall_loop", 0.60, True, fall_frames)),
        ("animation.combatant.land", *_built("animation.combatant.land", 0.35, False, land_frames)),
    ]

    gecko_anims = {name: g for name, g, _ in entries}
    gecko_doc = {"format_version": "1.8.0", "animations": gecko_anims}

    DESIGN_LAB_V10_DIR.mkdir(parents=True, exist_ok=True)
    anim_out = DESIGN_LAB_V10_DIR / "ag_d_v10_spear.animation.json"
    anim_out.write_text(json.dumps(gecko_doc, indent=2), encoding="utf-8")

    bb_base, _ = build_spear_combatant_v10_bbmodel()
    preserved_all = PRESERVED_V9_COMBAT_CLIPS + ("animation.combatant.spear_combo_2_to_4_preview",)
    updated_dicts = [ad for name, _, ad in entries if name not in preserved_all]
    updated_bb = inject_anims_into_bbmodel_v4(copy.deepcopy(bb_base), updated_dicts)
    upd_by_name = {a["name"]: a for a in updated_bb["animations"]}
    final_bb_anims = []
    for name, _, _ in entries:
        if name in preserved_all and name in v9_bb_by_name:
            final_bb_anims.append(copy.deepcopy(v9_bb_by_name[name]))
        elif name in upd_by_name:
            final_bb_anims.append(upd_by_name[name])
    bb_base["animations"] = final_bb_anims

    bb_out = DESIGN_LAB_V10_DIR / "ag_d_v10_spear.bbmodel"
    bb_out.write_text(json.dumps(bb_base, indent=2), encoding="utf-8")
    return gecko_doc, bb_base
