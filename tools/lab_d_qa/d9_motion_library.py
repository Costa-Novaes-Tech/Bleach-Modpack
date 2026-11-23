"""
D9 FASES D1-D4: Biomechanical Locomotion, Breathing Idle, Jump/Fall/Land State Suite,
Weapon Class Overlays (Longsword, Spear, Heavy Kanabo, Offhand Talisman),
Combined Sequences, and Live Weapon-Swap Animations.

Every multi-link limb is calibrated against Blockbench 5.2.2 verified ZYX Euler signs:
  - facing = -Z, model right = +X, model left = -X, up = +Y.
  - torso/spine/chest/hips: rx < 0 leans FORWARD; ry > 0 turns LEFT; rz > 0 tilts top LEFT.
  - legs/arms (-Y): rx > 0 swings FORWARD; rx < 0 swings BACKWARD.
  - knees: rx < 0 bends BACKWARD anatomically; elbows: rx > 0 bends FORWARD/UP anatomically.
  - planted feet stay anchored on Y=0 ground plane via analytical sole/ankle kinematics.
  - offhand 2H grips lock `socket_weapon_left` directly onto the weapon's grip point via 2-link IK.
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
    DESIGN_LAB_DIR,
    RIG_ORIGINS,
    RIG_PARENTS,
    RIG_ORDER,
    WEAPON_OFFHAND_LOCAL_DELTA,
    build_d0_model,
    compute_sole_contact_y,
    fk_solve,
    rot_zyx_matrix,
    solve_left_arm_ik_to_point,
    solve_leg_pose_to_foot_world,
)

RIG_BONE_LIST = [
    "root",
    "hips",
    "spine",
    "chest",
    "neck",
    "head",
    "shoulder_right",
    "arm_upper_right",
    "arm_lower_right",
    "hand_right",
    "socket_weapon_right",
    "shoulder_left",
    "arm_upper_left",
    "arm_lower_left",
    "hand_left",
    "socket_weapon_left",
    "leg_upper_right",
    "leg_lower_right",
    "foot_right",
    "leg_upper_left",
    "leg_lower_left",
    "foot_left",
]


def lerp_angle_dict(a: dict[str, list[float]], b: dict[str, list[float]], alpha: float) -> dict[str, list[float]]:
    keys = set(a.keys()) | set(b.keys())
    out = {}
    for k in keys:
        va = a.get(k, [0.0, 0.0, 0.0])
        vb = b.get(k, [0.0, 0.0, 0.0])
        out[k] = [va[i] * (1.0 - alpha) + vb[i] * alpha for i in range(3)]
    return out


def smoothstep01(u: float) -> float:
    u = max(0.0, min(1.0, u))
    return u * u * (3.0 - 2.0 * u)


# ==============================================================================
# FASE D1: Natural Breathing Idle (60 ticks = 3.0s @ 20 FPS, keys 0, 15, 30, 45, 60)
# ==============================================================================

def _idle_weapon_upper_pose(family: str, breath: float) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    `breath` in [0, 1]: 0 at t=0.0 & t=3.0 (exhale turnaround), 1 at t=1.5 (inhale crest).
    Returns (pose_rot, hips_meta_pos) for upper body + class weapon hold.
    """
    # Subtle breathing core: ~1.5 deg chest lift, smaller clavicle motion, head gaze lock
    hips_rot = [0.0, -4.0 + 0.4 * breath, 0.0]
    spine_rot = [-1.5 + 0.5 * breath, 1.5, 0.0]
    chest_rot = [-2.0 + 1.5 * breath, 2.5 - 0.3 * breath, 0.0]
    head_rot = [3.5 - 1.6 * breath, -1.5, 0.0]

    # Pelvis subtle weight sway around standing split stance (feet glued via IK!)
    hips_pos = [0.14 * math.sin(breath * math.pi), -0.22 - 0.06 * breath, 0.0]

    rot: dict[str, list[float]] = {
        "hips": hips_rot,
        "spine": spine_rot,
        "chest": chest_rot,
        "neck": [0.0, 0.0, 0.0],
        "head": head_rot,
        "leg_upper_right": [0.0, 0.0, 0.0],
        "leg_lower_right": [0.0, 0.0, 0.0],
        "foot_right": [0.0, 0.0, 0.0],
        "leg_upper_left": [0.0, 0.0, 0.0],
        "leg_lower_left": [0.0, 0.0, 0.0],
        "foot_left": [0.0, 0.0, 0.0],
    }

    if family == "longsword":
        # Natural relaxed 2H diagonal low-ready hold (NOT stiff perpendicular Chudan)
        rot["shoulder_right"] = [1.0 * breath, 12.0, -4.0 + 1.0 * breath]
        rot["arm_upper_right"] = [28.0 + 1.2 * breath, 14.0, -14.0]
        rot["arm_lower_right"] = [42.0 - 1.0 * breath, 0.0, 0.0]
        rot["hand_right"] = [18.0 + 1.0 * breath, 12.0, -6.0]
        rot["shoulder_left"] = [0.8 * breath, -14.0, 6.0 - 0.8 * breath]
    elif family == "spear":
        # Two-hand trail readiness: right near hip driving, left leading ahead on shaft inside comfortable reach
        rot["shoulder_right"] = [0.6 * breath, 6.0, 2.0 + 0.6 * breath]
        rot["arm_upper_right"] = [4.0 + 0.8 * breath, 22.0, 3.0]
        rot["arm_lower_right"] = [52.0 - 0.8 * breath, 0.0, 0.0]
        rot["hand_right"] = [-14.0 + 0.8 * breath, 14.0, 0.0]
        rot["shoulder_left"] = [0.8 * breath, -16.0, 6.0 - 0.8 * breath]
    elif family == "kanabo":
        # Heavy weight-bearing 2H low cradle elevated comfortably at waist/chest level so both hands stay relaxed
        rot["spine"] = [-3.0 + 0.6 * breath, 4.0, -1.2]
        rot["chest"] = [-2.5 + 1.3 * breath, 4.0, -1.5]
        rot["head"] = [5.0 - 1.5 * breath, -6.0, 1.5]
        rot["shoulder_right"] = [-1.0 + 0.7 * breath, 14.0, -4.0 + 0.6 * breath]
        rot["arm_upper_right"] = [30.0 + 0.8 * breath, 16.0, -12.0]
        rot["arm_lower_right"] = [58.0 - 0.6 * breath, 0.0, 0.0]
        rot["hand_right"] = [8.0 + 0.6 * breath, 14.0, -4.0]
        rot["shoulder_left"] = [0.5 * breath, -18.0, 8.0 - 0.5 * breath]
        hips_pos[1] = -0.45 - 0.05 * breath  # slightly heavier grounded knee flex
    elif family == "offhand":
        # Right holds short wakizashi nimble at ready; left holds Talisman forward-elevated
        rot["shoulder_right"] = [0.8 * breath, -4.0, 6.0 + 0.9 * breath]
        rot["arm_upper_right"] = [14.0 + 1.0 * breath, -8.0, 8.0]
        rot["arm_lower_right"] = [42.0 - 0.8 * breath, 0.0, 0.0]
        rot["hand_right"] = [8.0, 4.0, 0.0]
        rot["shoulder_left"] = [1.0 * breath, -12.0, -4.0 - 0.9 * breath]
        rot["arm_upper_left"] = [38.0 + 1.4 * breath, 12.0, -6.0]
        rot["arm_lower_left"] = [56.0 - 1.0 * breath, 0.0, 0.0]
        rot["hand_left"] = [-14.0 + 0.8 * breath, -4.0, 6.0]
    else:
        raise ValueError(family)

    return rot, {"hips": hips_pos}


def build_pose_with_grounded_feet_and_2h_grip(
    base_rot: dict[str, list[float]],
    base_pos: dict[str, list[float]],
    family: str,
    r_ankle_target: np.ndarray,
    l_ankle_target: np.ndarray,
    use_leg_ik: bool = True,
    elbow_outward_bias: float = -8.0,
) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    rot = copy.deepcopy(base_rot)
    pos = copy.deepcopy(base_pos)

    if use_leg_ik:
        # Compute world hip pivots with current hips translation & rotation
        fk0 = fk_solve(rot, pos)
        p_hr, _ = fk0["leg_upper_right"]
        p_hl, _ = fk0["leg_upper_left"]
        hr_tuple = tuple(rot["hips"])
        lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(p_hr, r_ankle_target, hr_tuple)  # type: ignore[arg-type]
        lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(p_hl, l_ankle_target, hr_tuple)  # type: ignore[arg-type]
        rot["leg_upper_right"], rot["leg_lower_right"], rot["foot_right"] = lu_r, ll_r, ft_r
        rot["leg_upper_left"], rot["leg_lower_left"], rot["foot_left"] = lu_l, ll_l, ft_l

        # Fine vertical trim so minimum sole Y sits accurately at Y=0.00
        yr, yl = compute_sole_contact_y(rot, pos)
        y_min = min(yr, yl)
        if abs(y_min) > 1e-3:
            pos.setdefault("hips", [0.0, 0.0, 0.0])[1] -= y_min

    # Exact 2H grip tracking for longsword, spear, kanabo
    off_delta = WEAPON_OFFHAND_LOCAL_DELTA.get(family)
    if off_delta is not None:
        fk1 = fk_solve(rot, pos)
        p_sock_r, R_sock_r = fk1["socket_weapon_right"]
        target_grip_world = p_sock_r + R_sock_r @ off_delta
        au_l, al_l, h_l = solve_left_arm_ik_to_point(rot, pos, target_grip_world, elbow_outward_bias=elbow_outward_bias)
        rot["arm_upper_left"], rot["arm_lower_left"], rot["hand_left"] = au_l, al_l, h_l

    return rot, pos


def build_idle_family(family: str) -> dict[str, Any]:
    """60-tick (3.0s @ 20 FPS) closed breathing loop with exact milestones at 0, 15, 30, 45, 60 ticks."""
    times = [0.0, 0.75, 1.5, 2.25, 3.0]
    r_anchor = np.array([2.25, 1.5, 0.35])
    l_anchor = np.array([-2.25, 1.5, -0.45])
    bias = -18.0 if family == "spear" else -6.0

    frames = []
    for t in times:
        breath = 0.5 * (1.0 - math.cos(2.0 * math.pi * t / 3.0))
        r0, p0 = _idle_weapon_upper_pose(family, breath)
        r_full, p_full = build_pose_with_grounded_feet_and_2h_grip(
            r0, p0, family, r_anchor, l_anchor, use_leg_ik=True, elbow_outward_bias=bias
        )
        frames.append((t, r_full, p_full))

    return frames_to_anim_dict(f"animation.combatant.idle_{family}", 3.0, True, frames, interp="catmullrom")


# ==============================================================================
# FASE D2 & D3 Core Bipedal Kinematics + Class Overlay Layering (D4)
# ==============================================================================

def _base_run_cycle_frame(phase: float, hips_y_extra: float = 0.0) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Canonical 12-tick (0.60s) athletic bipedal run cycle parameterized by phase in [0, 1].
    During stance support (0 <= u <= 0.25), the planted foot sole sweeps LINEARLY backward at
    exact cruise run speed (36.0 BB/s = 2.25 blocks/s) with Y_sole = 0.000 via analytical leg IK!
    `hips_y_extra` allows heavier weapons (e.g. kanabo) to lower CoM before solving knee flexion.
    """
    ang = 2.0 * math.pi * phase
    c2 = math.cos(2.0 * ang)

    # Athletic torso counter-rotation & forward sprint lean
    hips_rx = -4.0
    hips_ry = 5.5 * math.cos(ang)
    hips_rz = -2.0 * math.sin(ang)
    spine_rx = -7.0 - 1.2 * c2
    chest_rx = -6.5 - 1.0 * c2
    chest_ry = -6.5 * math.cos(ang)

    # Double-frequency athletic pelvis glide (always beneath standing height so stance leg NEVER hyperextends!):
    # lowest at mid-stance ~0.12 / 0.62 (-2.05), highest at flight ~0.39 / 0.89 (-0.75)
    hips_y_base = -1.40 - 0.65 * math.sin(2.0 * ang + 0.55) + hips_y_extra
    pos = {"hips": [0.0, hips_y_base, 0.0]}

    # Solve exact stance endpoint angles at u=0.0 and u=0.25 so swing matches seamlessly!
    def stance_foot_angles(u_st: float, x_side: float, h_y: float, h_ry: float, h_rz: float) -> tuple[list[float], list[float], list[float]]:
        # Ball sweeps -3.2 -> +1.9 over 0.15s (= 34.0 BB/s = 2.125 blocks/s); ankle is ball_z + 1.2
        z_ball = -3.2 + 5.1 * (u_st / 0.25)
        p_hip = np.array([0.0, 12.0 + h_y, 0.0]) + rot_zyx_matrix(hips_rx, h_ry, h_rz) @ np.array([x_side, 0.0, 0.0])
        return solve_leg_pose_to_foot_world(p_hip, np.array([x_side, 1.5, z_ball + 1.2]), (hips_rx, h_ry, h_rz))

    # Precompute swing boundary angles at exit (u=0.25) and strike (u=0.00)
    def swing_leg_angles(u_mod: float, x_side: float, phase_shift: float) -> tuple[list[float], list[float], list[float]]:
        # Compute exit angles at u=0.25 (when that leg finishes push-off) and entry at u=0.0
        exit_ang = 2.0 * math.pi * ((0.25 - phase_shift) % 1.0)
        entry_ang = 2.0 * math.pi * ((0.0 - phase_shift) % 1.0)
        hy_ex = -1.40 - 0.65 * math.sin(2.0 * exit_ang + 0.55) + hips_y_extra
        hy_en = -1.40 - 0.65 * math.sin(2.0 * entry_ang + 0.55) + hips_y_extra
        lu_ex, ll_ex, ft_ex = stance_foot_angles(0.25, x_side, hy_ex, 5.5 * math.cos(exit_ang), -2.0 * math.sin(exit_ang))
        lu_en, ll_en, ft_en = stance_foot_angles(0.00, x_side, hy_en, 5.5 * math.cos(entry_ang), -2.0 * math.sin(entry_ang))

        # Swing keyframes u in [0.25, 0.36, 0.56, 0.78, 0.91, 1.00]
        # Store (thigh_rx, knee_rx, foot_world_rx) so foot stays naturally oriented in world space instead of plunging toes down!
        pts = [0.25, 0.36, 0.56, 0.78, 0.91, 1.00]
        vals = [
            (lu_ex[0], ll_ex[0], hips_rx + lu_ex[0] + ll_ex[0] + ft_ex[0]),
            (-6.0, -64.0, -14.0),   # crisp push-off peel, toe slightly trailed but >1.2 BB clear
            (40.0, -104.0, 2.0),    # high folded recovery clearance over lowest mid-stance pelvis
            (52.0, -88.0, 6.0),     # strong knee drive forward
            (52.0, -82.0, 6.0),     # coiled pre-strike poise clearly above ground even for heavy kanabo before landing at 1.00
            (lu_en[0], ll_en[0], hips_rx + lu_en[0] + ll_en[0] + ft_en[0]),
        ]
        for i in range(len(pts) - 1):
            if pts[i] <= u_mod <= pts[i + 1]:
                a = smoothstep01((u_mod - pts[i]) / (pts[i + 1] - pts[i]))
                th = vals[i][0] * (1 - a) + vals[i + 1][0] * a
                kn = vals[i][1] * (1 - a) + vals[i + 1][1] * a
                fw = vals[i][2] * (1 - a) + vals[i + 1][2] * a
                ft = fw - (hips_rx + th + kn)
                return [round(th, 2), 0.0, 0.0], [round(kn, 2), 0.0, 0.0], [round(ft, 2), 0.0, 0.0]
        return lu_en, ll_en, ft_en

    u_r = phase % 1.0
    u_l = (phase + 0.5) % 1.0

    if u_r <= 0.25 + 1e-6:
        p_hr = np.array([0.0, 12.0 + hips_y_base, 0.0]) + rot_zyx_matrix(hips_rx, hips_ry, hips_rz) @ np.array([2.0, 0.0, 0.0])
        z_ball_r = -3.2 + 5.1 * (u_r / 0.25)
        lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(p_hr, np.array([2.0, 1.5, z_ball_r + 1.2]), (hips_rx, hips_ry, hips_rz))
    else:
        lu_r, ll_r, ft_r = swing_leg_angles(u_r, 2.0, 0.0)

    if u_l <= 0.25 + 1e-6:
        p_hl = np.array([0.0, 12.0 + hips_y_base, 0.0]) + rot_zyx_matrix(hips_rx, hips_ry, hips_rz) @ np.array([-2.0, 0.0, 0.0])
        z_ball_l = -3.2 + 5.1 * (u_l / 0.25)
        lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(p_hl, np.array([-2.0, 1.5, z_ball_l + 1.2]), (hips_rx, hips_ry, hips_rz))
    else:
        lu_l, ll_l, ft_l = swing_leg_angles(u_l, -2.0, 0.5)

    def arm_profile(u: float) -> tuple[float, float, float]:
        c = math.cos(2.0 * math.pi * u)
        arm_rx = 8.0 + 36.0 * (-c)
        elb_rx = 82.0 + 14.0 * (-c)
        clav_ry = 5.0 * (-c)
        return arm_rx, elb_rx, clav_ry

    ar_rx, elr_rx, cl_r_ry = arm_profile(phase)
    al_rx, ell_rx, cl_l_ry = arm_profile(phase + 0.5)

    rot = {
        "hips": [hips_rx, hips_ry, hips_rz],
        "spine": [spine_rx, 0.0, -hips_rz * 0.4],
        "chest": [chest_rx, chest_ry, -hips_rz * 0.4],
        "neck": [0.0, 0.0, 0.0],
        "head": [-(spine_rx + chest_rx + hips_rx) * 0.78, -chest_ry * 0.75, 0.0],
        "shoulder_right": [0.0, cl_r_ry, 2.0],
        "arm_upper_right": [ar_rx, 0.0, 5.0],
        "arm_lower_right": [elr_rx, 0.0, 0.0],
        "hand_right": [6.0, 0.0, 0.0],
        "shoulder_left": [0.0, -cl_l_ry, -2.0],
        "arm_upper_left": [al_rx, 0.0, -5.0],
        "arm_lower_left": [ell_rx, 0.0, 0.0],
        "hand_left": [6.0, 0.0, 0.0],
        "leg_upper_right": lu_r,
        "leg_lower_right": ll_r,
        "foot_right": ft_r,
        "leg_upper_left": lu_l,
        "leg_lower_left": ll_l,
        "foot_left": ft_l,
    }

    # Prevent any swing/push-off toe from dipping beneath ground plane Y=0
    yr, yl = compute_sole_contact_y(rot, pos)
    y_min = min(yr, yl)
    if y_min < -0.02:
        pos["hips"][1] -= y_min
    return rot, pos


def apply_weapon_run_overlay(rot: dict[str, list[float]], pos: dict[str, list[float]], family: str, phase: float, state: str = "run_loop", state_u: float = 0.0) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Layer FASE D4 biomechanical weapon class behavior onto any locomotion/jump/land frame:
    - longsword: 2H grip across body + 1-2 tick trailing wrist pitch lag
    - spear: wide 2H leading shaft grip + chest/wrist stabilization
    - kanabo: tight CoM elbows, deeper absorption, 2-4 tick tip overshoot settle
    - offhand: 1H agile short sword swing + upright stabilized Talisman carry in left hand
    """
    r = copy.deepcopy(rot)
    p = copy.deepcopy(pos)
    ang = 2.0 * math.pi * phase
    # 1-2 tick delayed harmonic for weapon lag (phase lag ~0.12..0.22 cycles)
    lag_1_2 = math.sin(2.0 * ang - 0.85)
    lag_kanabo = math.sin(2.0 * ang - 1.4)

    if family == "longsword":
        if state == "fall_loop":
            r["shoulder_right"] = [3.0, 12.0, -3.0]
            r["arm_upper_right"] = [30.0, 16.0, -12.0]
            r["arm_lower_right"] = [52.0, 0.0, 0.0]
            r["hand_right"] = [14.0, 12.0, -6.0]
        elif state in ("jump_start", "land"):
            dip = 12.0 * math.sin(max(0.0, state_u - 0.22) * math.pi / 0.78) if state == "land" else -8.0 * math.sin(state_u * math.pi)
            r["shoulder_right"] = [2.0, 12.0, -5.0]
            r["arm_upper_right"] = [30.0 + 0.4 * dip, 16.0, -14.0]
            r["arm_lower_right"] = [52.0 + 0.4 * dip, 0.0, 0.0]
            r["hand_right"] = [16.0 + dip, 12.0, -6.0]
        else:
            # 2H carry with gentle bounce & 1-2 tick blade tip follow-through
            r["shoulder_right"] = [2.0, 12.0 - 1.5 * math.cos(ang), -4.0]
            r["arm_upper_right"] = [26.0 + 4.0 * math.cos(ang), 16.0, -14.0]
            r["arm_lower_right"] = [48.0 + 6.0 * lag_1_2, 0.0, 0.0]
            r["hand_right"] = [16.0 + 8.0 * lag_1_2, 12.0, -6.0]
        r["shoulder_left"] = [1.0, -18.0, 8.0]

        fk = fk_solve(r, p)
        p_sr, R_sr = fk["socket_weapon_right"]
        tgt = p_sr + R_sr @ WEAPON_OFFHAND_LOCAL_DELTA["longsword"]
        r["arm_upper_left"], r["arm_lower_left"], r["hand_left"] = solve_left_arm_ik_to_point(r, p, tgt, elbow_outward_bias=-6.0)

    elif family == "spear":
        if state == "fall_loop":
            r["shoulder_right"] = [0.0, 6.0, 2.0]
            r["arm_upper_right"] = [6.0, 24.0, 2.0]
            r["arm_lower_right"] = [56.0, 0.0, 0.0]
            r["hand_right"] = [-14.0, 14.0, 0.0]
        else:
            bounce_comp = 5.0 * lag_1_2 if state == "run_loop" else 0.0
            yaw_comp = -r["chest"][1] * 0.5
            r["shoulder_right"] = [0.0, 6.0, 2.0]
            r["arm_upper_right"] = [4.0 - 0.5 * bounce_comp, 22.0 + yaw_comp, 3.0]
            r["arm_lower_right"] = [52.0 + 0.6 * bounce_comp, 0.0, 0.0]
            r["hand_right"] = [-14.0 + 0.3 * bounce_comp, 14.0, 0.0]
        r["shoulder_left"] = [0.0, -18.0, 6.0]

        fk = fk_solve(r, p)
        p_sr, R_sr = fk["socket_weapon_right"]
        tgt = p_sr + R_sr @ WEAPON_OFFHAND_LOCAL_DELTA["spear"]
        r["arm_upper_left"], r["arm_lower_left"], r["hand_left"] = solve_left_arm_ik_to_point(r, p, tgt, elbow_outward_bias=-12.0)

    elif family == "kanabo":
        # Heavier CoM pull, extra knee/hip absorption, 2-4 tick overshoot on decelerate/land
        if state in ("run_loop", "run_start"):
            r["chest"][2] -= 1.8
            r["shoulder_right"] = [-1.5, 14.0, -5.0]
            r["arm_upper_right"] = [28.0 + 4.0 * math.cos(ang), 16.0, -13.0]
            r["arm_lower_right"] = [56.0 + 8.0 * lag_kanabo, 0.0, 0.0]
            r["hand_right"] = [8.0 + 9.0 * lag_kanabo, 14.0, -5.0]
        elif state in ("run_stop", "land"):
            overshoot = 16.0 * math.sin(max(0.0, state_u - 0.18) * math.pi / 0.82) * math.exp(-1.2 * state_u)
            r["shoulder_right"] = [-1.5, 14.0, -5.0]
            r["arm_upper_right"] = [30.0 + 0.4 * overshoot, 16.0, -13.0]
            r["arm_lower_right"] = [56.0 + 0.5 * overshoot, 0.0, 0.0]
            r["hand_right"] = [8.0 + overshoot, 14.0, -4.0]
        else:  # jump_start / fall_loop
            r["shoulder_right"] = [0.0, 14.0, -5.0]
            r["arm_upper_right"] = [32.0, 16.0, -12.0]
            r["arm_lower_right"] = [58.0, 0.0, 0.0]
            r["hand_right"] = [8.0, 14.0, -4.0]
        r["shoulder_left"] = [-1.0, -18.0, 8.0]

        fk = fk_solve(r, p)
        p_sr, R_sr = fk["socket_weapon_right"]
        tgt = p_sr + R_sr @ WEAPON_OFFHAND_LOCAL_DELTA["kanabo"]
        r["arm_upper_left"], r["arm_lower_left"], r["hand_left"] = solve_left_arm_ik_to_point(r, p, tgt, elbow_outward_bias=-6.0)

    elif family == "offhand":
        # Right hand swings agilely; Left hand keeps glowing Talisman steady & shoulder-compensated
        if state == "run_loop":
            r["shoulder_left"] = [1.0, -12.0 - r["chest"][1] * 0.4, -3.0]
            r["arm_upper_left"] = [38.0 - 4.0 * lag_1_2, 10.0 - r["chest"][1] * 0.5, -5.0]
            r["arm_lower_left"] = [58.0 + 4.0 * lag_1_2, 0.0, 0.0]
            r["hand_left"] = [-14.0, -4.0, 5.0]
        elif state in ("run_start", "run_stop", "jump_start", "fall_loop", "land"):
            r["shoulder_left"] = [1.0, -12.0, -4.0]
            r["arm_upper_left"] = [36.0 if state != "land" else 30.0, 10.0, -6.0]
            r["arm_lower_left"] = [56.0, 0.0, 0.0]
            r["hand_left"] = [-12.0, -4.0, 5.0]
    else:
        raise ValueError(family)

    return r, p


# ==============================================================================
# Individual D2 & D3 Clips
# ==============================================================================

def build_run_start(family: str = "offhand", name_override: str | None = None) -> dict[str, Any]:
    """6 ticks (0.30s): transition from idle split-stance -> CoM drop & lean -> push-off -> run_loop(0)."""
    hy_extra = -0.35 if family == "kanabo" else 0.0
    r_idle, p_idle = _idle_weapon_upper_pose(family, 0.0)
    r_idle, p_idle = build_pose_with_grounded_feet_and_2h_grip(
        r_idle, p_idle, family, np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
        use_leg_ik=True, elbow_outward_bias=-12.0 if family == "spear" else -6.0
    )
    r_end, p_end = _base_run_cycle_frame(0.0, hips_y_extra=hy_extra)
    r_end, p_end = apply_weapon_run_overlay(r_end, p_end, family, 0.0, state="run_start", state_u=1.0)

    frames = []
    times = [0.00, 0.05, 0.10, 0.15, 0.20, 0.25, 0.30]
    for t in times:
        u = t / 0.30
        a = smoothstep01(u)
        rr = lerp_angle_dict(r_idle, r_end, a)
        pp = {"hips": [0.0, p_idle["hips"][1] * (1 - a) + p_end["hips"][1] * a - 0.85 * math.sin(math.pi * min(1.0, u * 1.6)), 0.0]}

        # Keep Left foot pushing smoothly backward on ground Y=0 during u in [0, 0.75];
        # Right foot stays planted briefly for u <= 0.20 then lifts forward cleanly to land at (-2.2, 1.5)
        hr_tuple = tuple(rr["hips"])
        fk_cur = fk_solve(rr, pp)
        p_hr, p_hl = fk_cur["leg_upper_right"][0], fk_cur["leg_upper_left"][0]

        if u <= 0.18:
            lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(p_hr, np.array([2.15, 1.5, 0.35]), hr_tuple)  # type: ignore[arg-type]
            rr["leg_upper_right"], rr["leg_lower_right"], rr["foot_right"] = lu_r, ll_r, ft_r
        else:
            # Swing Right leg forward cleanly above ground toward strike at u=1.0
            su = (u - 0.18) / 0.82
            th_r = 4.0 + 48.0 * math.sin(su * math.pi * 0.72) if su < 0.7 else 48.0 * (1 - (su - 0.7) / 0.3) + r_end["leg_upper_right"][0] * ((su - 0.7) / 0.3)
            kn_r = -14.0 - 74.0 * math.sin(su * math.pi) + r_end["leg_lower_right"][0] * su * 0.35
            ft_r = 10.0 - (hr_tuple[0] + th_r + kn_r)
            rr["leg_upper_right"], rr["leg_lower_right"], rr["foot_right"] = [round(th_r, 2), 0.0, 0.0], [round(kn_r, 2), 0.0, 0.0], [round(ft_r, 2), 0.0, 0.0]

        if u <= 0.72:
            # Left foot anchors at idle (-0.45) then accelerates smoothly backward into push-off (+2.5)
            z_push_l = -0.45 + 3.0 * (max(0.0, u - 0.10) / 0.62)
            lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(p_hl, np.array([-2.05, 1.5, z_push_l + 0.6]), hr_tuple)  # type: ignore[arg-type]
            rr["leg_upper_left"], rr["leg_lower_left"], rr["foot_left"] = lu_l, ll_l, ft_l
        else:
            sa = smoothstep01((u - 0.72) / 0.28)
            sa_lift = min(1.0, sa ** 0.55)
            lu_l0, ll_l0, ft_l0 = solve_leg_pose_to_foot_world(p_hl, np.array([-2.05, 1.5, 3.15]), hr_tuple)  # type: ignore[arg-type]
            rr["leg_upper_left"] = [lu_l0[j] * (1 - sa_lift) + r_end["leg_upper_left"][j] * sa_lift for j in range(3)]
            rr["leg_lower_left"] = [ll_l0[j] * (1 - sa_lift) + r_end["leg_lower_left"][j] * sa_lift for j in range(3)]
            rr["foot_left"] = [ft_l0[j] * (1 - sa_lift) + r_end["foot_left"][j] * sa_lift for j in range(3)]

        # Enforce exact floor boundary (never < 0) and exact endpoint equality
        yr, yl = compute_sole_contact_y(rr, pp)
        if min(yr, yl) < -0.02:
            pp["hips"][1] -= min(yr, yl)
        rr, pp = apply_weapon_run_overlay(rr, pp, family, u * 0.2, state="run_start", state_u=u)
        if abs(t - 0.30) < 1e-6:
            rr, pp = copy.deepcopy(r_end), copy.deepcopy(p_end)
        frames.append((t, rr, pp))

    return frames_to_anim_dict(name_override or "animation.combatant.run_start", 0.30, False, frames, interp="linear")


def build_run_loop(family: str = "offhand", name_override: str | None = None) -> dict[str, Any]:
    """12 ticks (0.60s @ 20 FPS) exact closed locomotion loop."""
    hy_extra = -0.35 if family == "kanabo" else 0.0
    times = [round(i * 0.05, 4) for i in range(13)]
    frames = []
    for t in times:
        phase = t / 0.60
        rr, pp = _base_run_cycle_frame(phase % 1.0, hips_y_extra=hy_extra)
        rr, pp = apply_weapon_run_overlay(rr, pp, family, phase % 1.0, state="run_loop", state_u=phase % 1.0)
        if abs(t - 0.60) < 1e-6 and frames:
            rr = copy.deepcopy(frames[0][1])
            pp = copy.deepcopy(frames[0][2])
        frames.append((t, rr, pp))
    return frames_to_anim_dict(name_override or "animation.combatant.run_loop", 0.60, True, frames, interp="linear")


def build_run_stop(family: str = "offhand", name_override: str | None = None) -> dict[str, Any]:
    """8 ticks (0.40s @ 20 FPS): shorten stride, plant lead foot forward, drop hips, chest check-back, gather to idle."""
    hy_extra = -0.35 if family == "kanabo" else 0.0
    r_start, p_start = _base_run_cycle_frame(0.0, hips_y_extra=hy_extra)
    r_start, p_start = apply_weapon_run_overlay(r_start, p_start, family, 0.0, state="run_stop", state_u=0.0)

    r_end, p_end = _idle_weapon_upper_pose(family, 0.0)
    r_end, p_end = build_pose_with_grounded_feet_and_2h_grip(
        r_end, p_end, family, np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
        use_leg_ik=True, elbow_outward_bias=-12.0 if family == "spear" else -6.0
    )

    r_brake = copy.deepcopy(r_end)
    r_brake["hips"] = [4.0, -4.0, 0.0]
    r_brake["spine"] = [1.0, 2.0, 0.0]
    r_brake["chest"] = [4.0, 2.0, 0.0]
    r_brake["head"] = [-4.0, -2.0, 0.0]

    frames = []
    times = [round(i * 0.05, 4) for i in range(9)]
    for t in times:
        u = t / 0.40
        if u <= 0.45:
            a = smoothstep01(u / 0.45)
            rr = lerp_angle_dict(r_start, r_brake, a)
            pp = {"hips": [0.0, p_start["hips"][1] * (1 - a) + (-2.1 + hy_extra) * a, 0.0]}
        else:
            a = smoothstep01((u - 0.45) / 0.55)
            rr = lerp_angle_dict(r_brake, r_end, a)
            pp = {"hips": [0.0, (-2.1 + hy_extra) * (1 - a) + p_end["hips"][1] * a, 0.0]}

        # Keep lead Right foot planted cleanly at z_ball ~ -2.2 braking into +0.35 idle
        hr_tuple = tuple(rr["hips"])
        fk_cur = fk_solve(rr, pp)
        p_hr, p_hl = fk_cur["leg_upper_right"][0], fk_cur["leg_upper_left"][0]
        if u <= 0.45:
            # Planted Right foot decels cleanly at z=-2.2 (brake plant) while Left lifts knee cleanly through air to -0.45!
            lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(p_hr, np.array([2.25, 1.5, -2.2 + 1.2 * (u / 0.45) * 0.2]), hr_tuple)  # type: ignore[arg-type]
            rr["leg_upper_right"], rr["leg_lower_right"], rr["foot_right"] = lu_r, ll_r, ft_r
            sa = u / 0.45
            swing_h = 1.6 * math.sin(math.pi * sa)
            lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(p_hl, np.array([-2.25, 1.5 + swing_h, 3.8 * (1 - sa) - 0.45 * sa]), hr_tuple)  # type: ignore[arg-type]
            rr["leg_upper_left"], rr["leg_lower_left"], rr["foot_left"] = lu_l, ll_l, ft_l
        else:
            a2 = smoothstep01((u - 0.45) / 0.55)
            # Step Right foot quickly & cleanly (brief 0.8 lift) back to split idle [+2.25, 1.5, 0.35], Left planted on -0.45!
            lift_r = 1.2 * math.sin(math.pi * a2)
            rz = -2.0 * (1 - a2) + 0.35 * a2
            lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(p_hr, np.array([2.25, 1.5 + lift_r, rz]), hr_tuple)  # type: ignore[arg-type]
            lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(p_hl, np.array([-2.25, 1.5, -0.45]), hr_tuple)  # type: ignore[arg-type]
            rr["leg_upper_right"], rr["leg_lower_right"], rr["foot_right"] = lu_r, ll_r, ft_r
            rr["leg_upper_left"], rr["leg_lower_left"], rr["foot_left"] = lu_l, ll_l, ft_l

        yr, yl = compute_sole_contact_y(rr, pp)
        if min(yr, yl) < -0.02:
            pp["hips"][1] -= min(yr, yl)
        rr, pp = apply_weapon_run_overlay(rr, pp, family, 0.0, state="run_stop", state_u=u)
        if abs(t - 0.0) < 1e-6:
            rr, pp = copy.deepcopy(r_start), copy.deepcopy(p_start)
        elif abs(t - 0.40) < 1e-6:
            rr, pp = copy.deepcopy(r_end), copy.deepcopy(p_end)
        frames.append((t, rr, pp))
    return frames_to_anim_dict(name_override or "animation.combatant.run_stop", 0.40, False, frames, interp="linear")


def build_jump_start(family: str = "offhand", name_override: str | None = None) -> dict[str, Any]:
    """7 ticks (0.35s @ 20 FPS, once): 3-4 ticks grounded crouch prep -> 3-4 ticks coordinated extension & lift."""
    r0, p0 = _idle_weapon_upper_pose(family, 0.0)
    r0, p0 = build_pose_with_grounded_feet_and_2h_grip(
        r0, p0, family, np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
        use_leg_ik=True, elbow_outward_bias=-16.0 if family == "spear" else -6.0
    )

    # Squat prep (t=0.15s): feet 100% anchored on ground! CoM drops -2.7 BB units, torso -18 deg forward, arms coil back
    r_crouch = copy.deepcopy(r0)
    r_crouch["hips"] = [-6.0, 0.0, 0.0]
    r_crouch["spine"] = [-10.0, 0.0, 0.0]
    r_crouch["chest"] = [-10.0, 0.0, 0.0]
    r_crouch["head"] = [20.0, 0.0, 0.0]
    if family == "offhand":
        r_crouch["arm_upper_right"] = [-26.0, -6.0, 10.0]
        r_crouch["arm_lower_right"] = [52.0, 0.0, 0.0]
    p_crouch = {"hips": [0.0, -2.7, -0.4]}
    r_crouch, p_crouch = build_pose_with_grounded_feet_and_2h_grip(
        r_crouch, p_crouch, family, np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
        use_leg_ik=True, elbow_outward_bias=-16.0 if family == "spear" else -6.0
    )

    # Explosive lift peak (t=0.35s): airborne knee tuck + trailing leg, arms up/forward
    r_lift = copy.deepcopy(r0)
    r_lift["hips"] = [-4.0, 4.0, 0.0]
    r_lift["spine"] = [-3.0, 0.0, 0.0]
    r_lift["chest"] = [-2.0, -4.0, 0.0]
    r_lift["head"] = [4.0, 0.0, 0.0]
    r_lift["leg_upper_right"] = [42.0, 0.0, 2.0]
    r_lift["leg_lower_right"] = [-74.0, 0.0, 0.0]
    r_lift["foot_right"] = [24.0, 0.0, 0.0]
    r_lift["leg_upper_left"] = [10.0, 0.0, -2.0]
    r_lift["leg_lower_left"] = [-36.0, 0.0, 0.0]
    r_lift["foot_left"] = [34.0, 0.0, 0.0]
    if family == "offhand":
        r_lift["arm_upper_right"] = [56.0, 0.0, 12.0]
        r_lift["arm_lower_right"] = [46.0, 0.0, 0.0]
    p_lift = {"hips": [0.0, 5.2, 0.0]}

    frames = []
    times = [round(i * 0.05, 4) for i in range(8)]  # 0.00..0.35
    for t in times:
        u = t / 0.35
        if t <= 0.15 + 1e-6:
            a = smoothstep01(t / 0.15)
            # Re-solve crouched feet along exact straight anchor interpolation to prevent mid-bend arc!
            rr = lerp_angle_dict(r0, r_crouch, a)
            pp = {"hips": [p0["hips"][i] * (1 - a) + p_crouch["hips"][i] * a for i in range(3)]}
            rr, pp = build_pose_with_grounded_feet_and_2h_grip(
                rr, pp, family, np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
                use_leg_ik=True, elbow_outward_bias=-16.0 if family == "spear" else -6.0
            )
        else:
            a = smoothstep01((t - 0.15) / 0.20)
            rr = lerp_angle_dict(r_crouch, r_lift, a)
            pp = {"hips": [p_crouch["hips"][i] * (1 - a) + p_lift["hips"][i] * a for i in range(3)]}
            # Brief push-off plantarflexion around t=0.20..0.25 before leaving ground
            if 0.18 <= t <= 0.27:
                push = math.sin(math.pi * (t - 0.18) / 0.09)
                rr["foot_right"][0] += 22.0 * push
                rr["foot_left"][0] += 26.0 * push
            rr, pp = apply_weapon_run_overlay(rr, pp, family, 0.0, state="jump_start", state_u=u)
        frames.append((t, rr, pp))
    return frames_to_anim_dict(name_override or "animation.combatant.jump_start", 0.35, False, frames, interp="linear")


def build_fall_loop(family: str = "offhand", name_override: str | None = None) -> dict[str, Any]:
    """12 ticks (0.60s @ 20 FPS, loop): clean airborne suspension / descent posture (no leg cycling)."""
    times = [round(i * 0.05, 4) for i in range(13)]
    frames = []
    for t in times:
        w = math.sin(2.0 * math.pi * t / 0.60)
        rot = {
            "hips": [-4.0 + 1.5 * w, 2.0, 0.0],
            "spine": [-4.0, 0.0, 0.0],
            "chest": [-5.0 - 1.5 * w, -3.0, 0.0],
            "neck": [0.0, 0.0, 0.0],
            "head": [-5.0, 1.0, 0.0],  # slight downward look toward landing zone
            "shoulder_right": [4.0, 0.0, 14.0 + 2.0 * w],
            "arm_upper_right": [28.0 + 4.0 * w, -8.0, 20.0 + 3.0 * w],
            "arm_lower_right": [54.0 + 3.0 * w, 0.0, 0.0],
            "hand_right": [8.0, 0.0, 0.0],
            "shoulder_left": [4.0, 0.0, -14.0 - 2.0 * w],
            "arm_upper_left": [32.0 - 3.0 * w, 8.0, -20.0 - 3.0 * w],
            "arm_lower_left": [60.0 - 3.0 * w, 0.0, 0.0],
            "hand_left": [-8.0, 0.0, 0.0],
            "leg_upper_right": [36.0 + 3.0 * w, 0.0, 3.0],
            "leg_lower_right": [-68.0 - 4.0 * w, 0.0, 0.0],
            "foot_right": [22.0 + 2.0 * w, 0.0, 0.0],
            "leg_upper_left": [16.0 - 3.0 * w, 0.0, -3.0],
            "leg_lower_left": [-48.0 + 4.0 * w, 0.0, 0.0],
            "foot_left": [30.0 - 2.0 * w, 0.0, 0.0],
        }
        pos = {"hips": [0.0, 4.2 + 0.45 * math.cos(2.0 * math.pi * t / 0.60), 0.0]}
        rot, pos = apply_weapon_run_overlay(rot, pos, family, 0.0, state="fall_loop", state_u=t / 0.60)
        if abs(t - 0.60) < 1e-6 and frames:
            rot = copy.deepcopy(frames[0][1])
            pos = copy.deepcopy(frames[0][2])
        frames.append((t, rot, pos))
    return frames_to_anim_dict(name_override or "animation.combatant.fall_loop", 0.60, True, frames, interp="linear")


def build_land(family: str = "offhand", name_override: str | None = None) -> dict[str, Any]:
    """7 ticks (0.35s @ 20 FPS, once): onGround impact squash (30-38 deg knee flex, torso dip, weapon follow-through) -> recover."""
    r_end, p_end = _idle_weapon_upper_pose(family, 0.0)
    r_end, p_end = build_pose_with_grounded_feet_and_2h_grip(
        r_end, p_end, family, np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
        use_leg_ik=True, elbow_outward_bias=-16.0 if family == "spear" else -6.0
    )

    # Touchdown initial contact (t=0.00): slight knee flex, feet right on Y=0
    r_touch = copy.deepcopy(r_end)
    r_touch["spine"] = [-4.0, 0.0, 0.0]
    r_touch["chest"] = [-4.0, 0.0, 0.0]
    p_touch = {"hips": [0.0, -0.6, 0.0]}
    r_touch, p_touch = build_pose_with_grounded_feet_and_2h_grip(
        r_touch, p_touch, family, np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
        use_leg_ik=True, elbow_outward_bias=-16.0 if family == "spear" else -6.0
    )

    # Maximum compression absorption at t=0.10..0.12s (ticks 2-3): deep -3.2 BB hips drop, ~14 deg torso cushion
    r_squash = copy.deepcopy(r_end)
    r_squash["hips"] = [-5.0, -2.0, 0.0]
    r_squash["spine"] = [-8.0, 2.0, 0.0]
    r_squash["chest"] = [-9.0, 2.0, 0.0]
    r_squash["head"] = [16.0, 0.0, 0.0]
    if family == "offhand":
        r_squash["arm_upper_right"] = [28.0, -6.0, 12.0]
        r_squash["arm_lower_right"] = [64.0, 0.0, 0.0]
    p_squash = {"hips": [0.0, -3.2, -0.4]}
    r_squash, p_squash = build_pose_with_grounded_feet_and_2h_grip(
        r_squash, p_squash, family, np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
        use_leg_ik=True, elbow_outward_bias=-16.0 if family == "spear" else -6.0
    )

    frames = []
    times = [round(i * 0.05, 4) for i in range(8)]
    for t in times:
        u = t / 0.35
        if t <= 0.12:
            a = smoothstep01(t / 0.12)
            rr = lerp_angle_dict(r_touch, r_squash, a)
            pp = {"hips": [p_touch["hips"][i] * (1 - a) + p_squash["hips"][i] * a for i in range(3)]}
        else:
            a = smoothstep01((t - 0.12) / 0.23)
            rr = lerp_angle_dict(r_squash, r_end, a)
            pp = {"hips": [p_squash["hips"][i] * (1 - a) + p_end["hips"][i] * a for i in range(3)]}

        # Re-lock feet on floor during entire landing squash + recovery + overlay weapon follow-through
        rr, pp = apply_weapon_run_overlay(rr, pp, family, 0.0, state="land", state_u=u)
        rr, pp = build_pose_with_grounded_feet_and_2h_grip(
            rr, pp, family, np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
            use_leg_ik=True, elbow_outward_bias=-16.0 if family == "spear" else -6.0
        )
        frames.append((t, rr, pp))
    return frames_to_anim_dict(name_override or "animation.combatant.land", 0.35, False, frames, interp="linear")


# ==============================================================================
# FASE D4: Combined End-to-End Sequence + Active Weapon Swap Animations
# ==============================================================================

def _extract_frames(anim_dict: dict[str, Any]) -> list[tuple[float, dict, dict]]:
    bones = anim_dict["bones"]
    t_set = sorted({float(t) for b in bones.values() for ch in b.values() for t in ch.keys()})
    frames = []
    for t in t_set:
        t_str = f"{t:.4f}".rstrip("0").rstrip(".") or "0"
        rot, pos = {}, {}
        for bname, bmap in bones.items():
            if "rotation" in bmap and t_str in bmap["rotation"]:
                rot[bname] = list(bmap["rotation"][t_str])
            elif "rotation" in bmap:
                # Fallback match closest key
                ck = min(bmap["rotation"].keys(), key=lambda x: abs(float(x) - t))
                rot[bname] = list(bmap["rotation"][ck])
            if "position" in bmap and t_str in bmap["position"]:
                pos[bname] = list(bmap["position"][t_str])
            elif "position" in bmap:
                ck = min(bmap["position"].keys(), key=lambda x: abs(float(x) - t))
                pos[bname] = list(bmap["position"][ck])
        frames.append((t, rot, pos))
    return frames


def build_combined_showcase(family: str) -> dict[str, Any]:
    """
    Smoothly concatenates per-family:
      idle_half (1.5s) -> run_start (0.30s) -> run_loop x2 (1.20s) -> run_stop (0.40s)
      -> jump_start (0.35s) -> fall_loop_2/3 (0.40s) -> land (0.35s) = 4.50s (90 ticks)
    """
    seg_idle = [f for f in _extract_frames(build_idle_family(family)) if f[0] <= 1.50]
    # Expand idle to 20 Hz smoothly from 0..1.5 so concatenation cadence is clean
    idle_20 = []
    for i in range(31):
        t = round(i * 0.05, 4)
        breath = 0.5 * (1.0 - math.cos(2.0 * math.pi * t / 3.0))
        r0, p0 = _idle_weapon_upper_pose(family, breath)
        rr, pp = build_pose_with_grounded_feet_and_2h_grip(
            r0, p0, family, np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
            use_leg_ik=True, elbow_outward_bias=-16.0 if family == "spear" else -6.0
        )
        idle_20.append((t, rr, pp))

    rs = _extract_frames(build_run_start(family))
    rl = _extract_frames(build_run_loop(family))
    rst = _extract_frames(build_run_stop(family))
    js = _extract_frames(build_jump_start(family))
    fl = _extract_frames(build_fall_loop(family))[:9]  # 0.40s descent
    ln = _extract_frames(build_land(family))

    combined: list[tuple[float, dict, dict]] = []
    offset = 0.0

    def append_seg(seg, skip_first=False, blend_first_ticks=0):
        nonlocal offset
        start_idx = 1 if skip_first else 0
        prev_r, prev_p = (combined[-1][1], combined[-1][2]) if combined else (None, None)
        for k, (t_loc, rr, pp) in enumerate(seg[start_idx:]):
            t_glob = round(offset + t_loc, 4)
            r_use, p_use = rr, pp
            if blend_first_ticks > 0 and k < blend_first_ticks and prev_r is not None:
                a = (k + 1) / (blend_first_ticks + 1)
                r_use = lerp_angle_dict(prev_r, rr, a)
                p_use = {"hips": [prev_p["hips"][j] * (1 - a) + pp["hips"][j] * a for j in range(3)]}
                yr, yl = compute_sole_contact_y(r_use, p_use)
                if min(yr, yl) < -0.02:
                    p_use["hips"][1] -= min(yr, yl)
                off_d = WEAPON_OFFHAND_LOCAL_DELTA.get(family)
                if off_d is not None:
                    fk_b = fk_solve(r_use, p_use)
                    tgt_b = fk_b["socket_weapon_right"][0] + fk_b["socket_weapon_right"][1] @ off_d
                    r_use["arm_upper_left"], r_use["arm_lower_left"], r_use["hand_left"] = solve_left_arm_ik_to_point(
                        r_use, p_use, tgt_b, elbow_outward_bias=-12.0 if family == "spear" else -6.0
                    )
            combined.append((t_glob, r_use, p_use))
        offset = combined[-1][0]

    append_seg(idle_20, skip_first=False)
    append_seg(rs, skip_first=True)
    append_seg(rl, skip_first=True)
    append_seg(rl, skip_first=True)
    append_seg(rst, skip_first=True)
    append_seg(js, skip_first=True)
    append_seg(fl, skip_first=True, blend_first_ticks=2)
    append_seg(ln, skip_first=True, blend_first_ticks=2)

    return frames_to_anim_dict(
        f"animation.combatant.combo_{family}", combined[-1][0], False, combined, interp="linear"
    )


def _prop_scale_map(active_family: str) -> dict[str, list[float]]:
    props = ["prop_longsword", "prop_spear", "prop_kanabo", "prop_shortsword", "prop_talisman"]
    res = {p: [0.0, 0.0, 0.0] for p in props}
    if active_family == "longsword":
        res["prop_longsword"] = [1.0, 1.0, 1.0]
    elif active_family == "spear":
        res["prop_spear"] = [1.0, 1.0, 1.0]
    elif active_family == "kanabo":
        res["prop_kanabo"] = [1.0, 1.0, 1.0]
    elif active_family == "offhand":
        res["prop_shortsword"] = [1.0, 1.0, 1.0]
        res["prop_talisman"] = [1.0, 1.0, 1.0]
    return res


def build_swap_animations() -> list[dict[str, Any]]:
    """
    Build 3 D4 weapon-swap scenarios on `ag_d_v3_swap`:
      1. weapon_swap_idle: longsword -> kanabo (sheath/draw dip + heavy lift & settle)
      2. weapon_swap_run: spear -> offhand mid-run without losing leg stride cadence!
      3. weapon_swap_recovery: kanabo -> longsword right during landing absorption & rise
    """
    anims = []

    # 1. swap_mid_idle (0..1.4s = 28 ticks)
    times_idle = [round(i * 0.05, 4) for i in range(29)]
    frames1 = []
    scales1 = []
    for t in times_idle:
        fam_cur = "longsword" if t < 0.65 else "kanabo"
        r0, p0 = _idle_weapon_upper_pose(fam_cur, 0.5 * (1.0 - math.cos(2.0 * math.pi * (t % 3.0) / 3.0)))
        rr, pp = build_pose_with_grounded_feet_and_2h_grip(
            r0, p0, fam_cur, np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
            use_leg_ik=True, elbow_outward_bias=-6.0
        )
        # During 0.35..0.95 tuck arms near hip/back to hand off & lift heavy kanabo with shoulder dip
        if 0.35 <= t <= 0.95:
            dip = math.sin(math.pi * (t - 0.35) / 0.60)
            rr["spine"][0] -= 4.0 * dip
            rr["chest"][1] -= 10.0 * dip
            rr["arm_upper_right"][0] -= 18.0 * dip
            rr["arm_lower_right"][0] += 18.0 * dip
            rr["arm_upper_left"][0] -= 10.0 * dip
            pp["hips"][1] -= 0.45 * dip
            rr, pp = build_pose_with_grounded_feet_and_2h_grip(
                rr, pp, fam_cur, np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
                use_leg_ik=True, elbow_outward_bias=-6.0
            )
        frames1.append((t, rr, pp))
        scales1.append((t, _prop_scale_map(fam_cur)))
    anims.append(frames_to_anim_dict("animation.combatant.weapon_swap_idle", 1.40, False, frames1, scale_frames=scales1))

    # 2. swap_mid_run (0..1.2s = 24 ticks = 2 continuous run_loop cycles, swapping spear -> offhand at t=0.55)
    times_run = [round(i * 0.05, 4) for i in range(25)]
    frames2, scales2 = [], []
    for t in times_run:
        phase = (t % 0.60) / 0.60
        fam_cur = "spear" if t < 0.55 else "offhand"
        rr, pp = _base_run_cycle_frame(phase)
        rr, pp = apply_weapon_run_overlay(rr, pp, fam_cur, phase, state="run_loop", state_u=phase)
        if 0.40 <= t <= 0.80:
            blend = math.sin(math.pi * (t - 0.40) / 0.40)
            rr["shoulder_right"][2] += 10.0 * blend
            rr["arm_upper_left"][0] = rr["arm_upper_left"][0] * (1 - 0.4 * blend) + 42.0 * (0.4 * blend)
        frames2.append((t, rr, pp))
        scales2.append((t, _prop_scale_map(fam_cur)))
    anims.append(frames_to_anim_dict("animation.combatant.weapon_swap_run", 1.20, False, frames2, scale_frames=scales2))

    # 3. swap_post_land (0..0.80s = fall approach + heavy kanabo land -> rise with longsword)
    land_k = _extract_frames(build_land("kanabo"))
    idle_l = _extract_frames(build_idle_family("longsword"))
    r_idle_l, p_idle_l = idle_l[0][1], idle_l[0][2]
    frames3, scales3 = [], []
    for t in [round(i * 0.05, 4) for i in range(17)]:
        if t <= 0.35:
            idx = min(len(land_k) - 1, int(round(t / 0.05)))
            rr, pp = copy.deepcopy(land_k[idx][1]), copy.deepcopy(land_k[idx][2])
            fam_cur = "kanabo" if t < 0.25 else "longsword"
        else:
            a = smoothstep01((t - 0.35) / 0.45)
            fam_cur = "longsword"
            rr = lerp_angle_dict(land_k[-1][1], r_idle_l, a)
            pp = {"hips": [land_k[-1][2]["hips"][i] * (1 - a) + p_idle_l["hips"][i] * a for i in range(3)]}
            # Tuck & draw during 0.35..0.60
            draw = math.sin(math.pi * min(1.0, (t - 0.35) / 0.45))
            rr["chest"][1] -= 8.0 * draw
            rr, pp = build_pose_with_grounded_feet_and_2h_grip(
                rr, pp, "longsword", np.array([2.25, 1.5, 0.35]), np.array([-2.25, 1.5, -0.45]),
                use_leg_ik=True, elbow_outward_bias=-6.0
            )
        frames3.append((t, rr, pp))
        scales3.append((t, _prop_scale_map(fam_cur)))
    anims.append(frames_to_anim_dict("animation.combatant.weapon_swap_recovery", 0.80, False, frames3, scale_frames=scales3))

    return anims


# ==============================================================================
# Serialization Helpers (GeckoLib .animation.json & Blockbench .bbmodel)
# ==============================================================================

def frames_to_anim_dict(
    name: str,
    length: float,
    loop: bool,
    frames: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]],
    interp: str = "linear",
    scale_frames: list[tuple[float, dict[str, list[float]]]] | None = None,
) -> dict[str, Any]:
    bones: dict[str, dict[str, dict[str, list[float]]]] = {}
    all_rot_bones = sorted({b for _, r, _ in frames for b in r.keys()})
    all_pos_bones = sorted({b for _, _, p in frames for b in p.keys()})

    for b in all_rot_bones:
        bones.setdefault(b, {})["rotation"] = {}
    for b in all_pos_bones:
        bones.setdefault(b, {})["position"] = {}

    for t, rot, pos in frames:
        t_str = f"{t:.4f}".rstrip("0").rstrip(".") or "0"
        for b in all_rot_bones:
            v = rot.get(b, [0.0, 0.0, 0.0])
            bones[b]["rotation"][t_str] = [round(v[0], 3), round(v[1], 3), round(v[2], 3)]
        for b in all_pos_bones:
            if b in pos:
                v = pos[b]
                bones[b]["position"][t_str] = [round(v[0], 3), round(v[1], 3), round(v[2], 3)]

    if scale_frames:
        all_sc_bones = sorted({b for _, s in scale_frames for b in s.keys()})
        for b in all_sc_bones:
            bones.setdefault(b, {})["scale"] = {}
        for t, smap in scale_frames:
            t_str = f"{t:.4f}".rstrip("0").rstrip(".") or "0"
            for b, v in smap.items():
                bones[b]["scale"][t_str] = [round(v[0], 3), round(v[1], 3), round(v[2], 3)]

    return {
        "name": name,
        "length": round(length, 4),
        "loop": loop,
        "interp": interp,
        "bones": bones,
    }


def inject_anims_into_bbmodel(bb_data: dict[str, Any], anim_dicts: list[dict[str, Any]]) -> dict[str, Any]:
    out = copy.deepcopy(bb_data)
    grp_by_name = {g["name"]: g for g in out["groups"]}
    bb_anims = []
    for ad in anim_dicts:
        animators = {}
        interp_mode = ad.get("interp", "linear")
        for bname, channels in ad["bones"].items():
            grp = grp_by_name.get(bname)
            if not grp:
                continue
            kfs = []
            for ch_name, pts in channels.items():
                kf_interp = "step" if ch_name == "scale" else interp_mode
                for t_str, vec in pts.items():
                    kfs.append(
                        {
                            "channel": ch_name,
                            "data_points": [{"x": str(vec[0]), "y": str(vec[1]), "z": str(vec[2])}],
                            "uuid": str(uuid.uuid4()),
                            "time": float(t_str),
                            "color": -1,
                            "interpolation": kf_interp,
                        }
                    )
            animators[grp["uuid"]] = {
                "name": bname,
                "type": "bone",
                "keyframes": kfs,
            }
        bb_anims.append(
            {
                "name": ad["name"],
                "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"{out['name']}_{ad['name']}")),
                "loop": "loop" if ad["loop"] else "once",
                "length": ad["length"],
                "snapping": 20,
                "animators": animators,
            }
        )
    out["animations"] = bb_anims
    return out


def export_geckolib_animation_json(anim_dicts: list[dict[str, Any]]) -> dict[str, Any]:
    out_anims = {}
    for ad in anim_dicts:
        g_bones = {}
        for bname, chs in ad["bones"].items():
            g_bones[bname] = {}
            for ch_name, pts in chs.items():
                if ch_name == "scale":
                    g_bones[bname]["scale"] = pts
                else:
                    g_bones[bname][ch_name] = pts
        out_anims[ad["name"]] = {
            "loop": bool(ad["loop"]),
            "animation_length": ad["length"],
            "bones": g_bones,
        }
    return {"format_version": "1.8.0", "animations": out_anims}


def generate_all_models_and_animations() -> dict[str, dict[str, Any]]:
    """Build all 4 weapon .bbmodel + .animation.json files + unified ag_d_v3_swap.bbmodel."""
    families = ["longsword", "spear", "kanabo", "offhand"]
    results = {}

    for fam in families:
        base_bb = build_d0_model(fam, unified_swap=False)
        anim_list = [
            build_idle_family(fam),
            build_run_start(fam, name_override="animation.combatant.run_start"),
            build_run_loop(fam, name_override="animation.combatant.run_loop"),
            build_run_stop(fam, name_override="animation.combatant.run_stop"),
            build_jump_start(fam, name_override="animation.combatant.jump_start"),
            build_fall_loop(fam, name_override="animation.combatant.fall_loop"),
            build_land(fam, name_override="animation.combatant.land"),
            build_combined_showcase(fam),
        ]
        bb_full = inject_anims_into_bbmodel(base_bb, anim_list)
        bb_path = DESIGN_LAB_DIR / f"ag_d_v3_{fam}.bbmodel"
        anim_path = DESIGN_LAB_DIR / f"ag_d_v3_{fam}.animation.json"
        bb_path.write_text(json.dumps(bb_full, indent=2), encoding="utf-8")
        anim_path.write_text(json.dumps(export_geckolib_animation_json(anim_list), indent=2), encoding="utf-8")
        results[fam] = {"bb_path": bb_path, "anim_path": anim_path, "anims": anim_list}

    # Build unified swap model + 3 swap clips
    swap_base = build_d0_model("longsword", unified_swap=True)
    swap_anims = build_swap_animations()
    swap_full = inject_anims_into_bbmodel(swap_base, swap_anims)
    swap_bb_path = DESIGN_LAB_DIR / "ag_d_v3_swap.bbmodel"
    swap_anim_path = DESIGN_LAB_DIR / "ag_d_v3_swap.animation.json"
    swap_bb_path.write_text(json.dumps(swap_full, indent=2), encoding="utf-8")
    swap_anim_path.write_text(json.dumps(export_geckolib_animation_json(swap_anims), indent=2), encoding="utf-8")
    results["swap"] = {"bb_path": swap_bb_path, "anim_path": swap_anim_path, "anims": swap_anims}

    print(f"[D9 Motion] Gerados {len(results)} conjuntos .bbmodel + .animation.json em {DESIGN_LAB_DIR}")
    return results


if __name__ == "__main__":
    generate_all_models_and_animations()
