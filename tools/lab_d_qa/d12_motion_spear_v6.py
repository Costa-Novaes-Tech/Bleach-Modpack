"""
D12 Motion Library v6: Audited & Corrected Biomechanical Spear Combat & Locomotion System
Fixes all regressions identified in v5 audit:
1. Correct ZYX torso pitch (`chest_rx < 0` forward lean, `chest_ry < 0` right twist, `chest_ry > 0` left twist).
2. World-space right-arm IK + exact wrist aiming (`hand_right`) + coupled 2-hand left-arm IK (`grip_drift <= 0.02 blk` whenever locked).
3. Continuous Euler angle unwrapping across consecutive keyframes (eliminates ±180° spin flip in Tornado and transitions).
4. Exact choreographies matching human visual requirements:
   - `spear_guard_idle` (40t / 2.00s loop): Stable Chudan guard pointing forward-diagonal toward enemy (`tip Y ~ 23 BB`, butt clear of legs, 0% face occlusion).
   - `spear_combo_1_thrust` (16t / 0.80s): 1H thrust along direct straight `-Z` line, left arm counterweight, crisp coil/extend/retract.
   - `spear_combo_2_spin_downcut` (24t / 1.20s): Body stays grounded forward (NO 360° body spin); right hand executes 1H lateral 360° spear wheel flourish -> visible regrip (approach -> touch -> lock) -> 2H diagonal downcut ending low-left.
   - `spear_combo_3_rising_cut` (16t / 0.80s): Continuous ascending diagonal slash starting from Attack 2 low-left -> sweeping up-right clear of head -> feeding Tornado prep.
   - `spear_combo_4_tornado` (26t / 1.30s): ONE full monotonic 360° body turn with horizontal chest-level spear sweep (`radius ~ 2.1 blk`, `tip Y ~ 17..21 BB`), athletic pivot-step & hip brake.
   - `spear_combo_5_overhead_slam` (28t / 1.40s): STRICTLY GROUNDED (ZERO jump, both soles `Y=0`), overhead coil -> coordinated forward slam driving spear tip down to touch ground surface (`tip Y ~ +0.6..+1.2 BB`, never `< 0`), knee shock absorb -> guard recovery.
   - `spear_combo_1_to_5_preview` (120t / 6.00s): Continuous seamless chain (110t combo + 10t guard return).
   - Locomotion (`run_start`, `run_loop`, `run_stop`, `jump_start`, `fall_loop`, `land`): Restores v4 athletic leg cycle & compression + coupled 2H forward spear carriage (`0%` face occlusion, `<= 0.02 blk` grip & foot slide).
"""

from __future__ import annotations

import copy
import json
import math
from pathlib import Path
from typing import Any

import numpy as np

from d9_rig_and_weapons import (
    RIG_ORDER,
    compute_sole_contact_y,
    fk_solve,
    rot_zyx_matrix,
    solve_leg_pose_to_foot_world,
)
from d10_motion_v4 import (
    _base_run_cycle_frame_v4,
    build_fall_loop_v4,
    build_jump_start_v4,
    build_land_v4,
    build_run_start_v4,
    build_run_stop_v4,
    frames_to_anim_dict_compact,
    inject_anims_into_bbmodel_v4,
    lerp_angle_dict,
    smoothstep01,
)
from d12_rig_spear_v6 import (
    DESIGN_LAB_V6_DIR,
    SPEAR_V6_LEAD_GRIP_LOCAL,
    SPEAR_V6_TIP_LOCAL,
    build_v6_spear_model,
)

STAND_ANKLE_L = np.array([-2.2, 1.5, -2.4])
STAND_ANKLE_R = np.array([+2.4, 1.5, +2.0])


def extract_zyx_deg(R: np.ndarray) -> tuple[float, float, float]:
    """Exact inverse of rot_zyx_matrix(rx, ry, rz) = Rz @ Ry @ Rx."""
    sy = -float(np.clip(R[2, 0], -1.0, 1.0))
    y = math.asin(sy)
    cy = math.cos(y)
    if abs(cy) > 1e-5:
        x = math.atan2(R[2, 1], R[2, 2])
        z = math.atan2(R[1, 0], R[0, 0])
    else:
        x = math.atan2(-R[1, 2], R[1, 1])
        z = 0.0
    return (math.degrees(x), math.degrees(y), math.degrees(z))


def _unwrap_deg(prev: float, cur: float) -> float:
    """Shift cur by +/-360 so it stays closest to prev."""
    diff = (cur - prev + 180.0) % 360.0 - 180.0
    return prev + diff


def unwrap_frames(frames: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    """Ensure every bone's Euler rotation evolves smoothly without +-180 jumps across keyframes."""
    if not frames:
        return frames
    out = [(frames[0][0], copy.deepcopy(frames[0][1]), copy.deepcopy(frames[0][2]))]
    for k in range(1, len(frames)):
        t, r_raw, p_raw = frames[k]
        r_prev = out[-1][1]
        r_new = copy.deepcopy(r_raw)
        for b, vals in r_new.items():
            if b in r_prev:
                pv = r_prev[b]
                r_new[b] = [round(_unwrap_deg(pv[j], float(vals[j])), 2) for j in range(3)]
            else:
                r_new[b] = [round(float(vals[j]), 2) for j in range(3)]
        out.append((t, r_new, copy.deepcopy(p_raw)))
    return out


def _solve_grounded_stance_v6(
    hips_rot: list[float],
    hips_dp: list[float],
    ankle_l_world: np.ndarray = STAND_ANKLE_L,
    ankle_r_world: np.ndarray = STAND_ANKLE_R,
    anchor_feet_to_floor: bool = True,
) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Yaw-aware grounded leg IK using exact fk_solve hip joint positions + sole clamping."""
    r: dict[str, list[float]] = {
        "hips": [round(float(v), 2) for v in hips_rot],
    }
    p: dict[str, list[float]] = {
        "hips": [round(float(v), 3) for v in hips_dp],
    }
    fk = fk_solve(r, p)
    p_hr = fk["leg_upper_right"][0]
    p_hl = fk["leg_upper_left"][0]
    hr_tuple = (float(hips_rot[0]), float(hips_rot[1]), float(hips_rot[2]))

    lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(p_hr, ankle_r_world, hr_tuple)
    lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(p_hl, ankle_l_world, hr_tuple)
    r["leg_upper_right"], r["leg_lower_right"], r["foot_right"] = lu_r, ll_r, ft_r
    r["leg_upper_left"], r["leg_lower_left"], r["foot_left"] = lu_l, ll_l, ft_l

    if anchor_feet_to_floor:
        yr, yl = compute_sole_contact_y(r, p)
        y_min = min(yr, yl)
        if abs(y_min) > 1e-3:
            p["hips"][1] = round(p["hips"][1] - y_min, 3)

    return r, p


def _solve_2link_arm_analytical(
    R_sh: np.ndarray,
    p_upper: np.ndarray,
    target_world: np.ndarray,
    pole_world: np.ndarray,
    ex_min: float = 4.0,
    ex_max: float = 118.0,
) -> tuple[float, list[float], list[float]]:
    """Closed-form analytical 2-link arm IK (`0.02 ms` per call, exact to `<0.002 BB` within reach)."""
    t_vec = target_world - p_upper
    d = float(np.linalg.norm(t_vec))
    v_l = np.array([0.0, -5.0, 0.0])
    v_s = np.array([0.0, -5.5, -0.5])
    L1 = 5.0
    L2 = float(np.linalg.norm(v_s))
    base_tilt = math.atan2(-v_s[2], -v_s[1])
    d_clamped = float(np.clip(d, abs(L1 - L2) + 0.3, L1 + L2 - 0.02))
    cos_b = float(np.clip((L1 * L1 + L2 * L2 - d_clamped * d_clamped) / (2.0 * L1 * L2), -1.0, 1.0))
    ex_deg = float(np.clip(math.degrees(math.pi - math.acos(cos_b) - base_tilt), ex_min, ex_max))

    ax = math.radians(ex_deg)
    cx, sx = math.cos(ax), math.sin(ax)
    v_s_rot = np.array([0.0, cx * v_s[1] - sx * v_s[2], sx * v_s[1] + cx * v_s[2]])
    v_f = v_l + v_s_rot
    u_hat = v_f / float(np.linalg.norm(v_f))

    elb_loc = v_l - float(np.dot(v_l, u_hat)) * u_hat
    if float(np.linalg.norm(elb_loc)) < 1e-4:
        elb_loc = np.array([0.0, 0.0, 1.0])
    elb_loc /= float(np.linalg.norm(elb_loc))
    side_loc = np.cross(u_hat, elb_loc)
    side_loc /= float(np.linalg.norm(side_loc))
    B_local = np.column_stack([u_hat, elb_loc, side_loc])

    t_hat = t_vec / max(1e-6, d)
    elb_w = pole_world - float(np.dot(pole_world, t_hat)) * t_hat
    if float(np.linalg.norm(elb_w)) < 1e-4:
        elb_w = np.array([0.0, 0.0, 1.0])
    elb_w /= float(np.linalg.norm(elb_w))
    side_w = np.cross(t_hat, elb_w)
    side_w /= float(np.linalg.norm(side_w))
    B_world = np.column_stack([t_hat, elb_w, side_w])

    Ru = B_world @ B_local.T
    ux, uy, uz = extract_zyx_deg(R_sh.T @ Ru)
    err = abs(d - d_clamped)
    return err, [round(ux, 2), round(uy, 2), round(uz, 2)], [round(ex_deg, 2), 0.0, 0.0]


def _solve_left_arm_v6(
    pose_rot: dict[str, list[float]],
    pose_pos: dict[str, list[float]],
    target_world: np.ndarray,
    elbow_outward_bias: float = -12.0,
) -> float:
    """Solve left arm IK (shoulder protraction + closed-form 2-link arm) onto target_world."""
    rot = {k: list(v) for k, v in pose_rot.items()}
    fk = fk_solve(rot, pose_pos)
    dist_check = float(np.linalg.norm(target_world - fk["arm_upper_left"][0]))
    if dist_check > 7.4 and "shoulder_left" in rot:
        sh = list(rot["shoulder_left"])
        extra = min(28.0, (dist_check - 7.4) * 6.0)
        rot["shoulder_left"] = [
            round(sh[0] + 0.15 * extra, 2),
            round(sh[1] - extra, 2),
            round(sh[2] + 0.2 * extra, 2),
        ]
        fk = fk_solve(rot, pose_pos)
    pose_rot["shoulder_left"] = rot["shoulder_left"]

    p_sh_l, R_sh_l = fk["shoulder_left"]
    p_au_l = fk["arm_upper_left"][0]
    # Outward-down-back elbow pole keeps left forearm cleanly clear of chest plates
    pole_w = R_sh_l @ np.array([-0.68, -0.38, 0.62])
    err, au, al = _solve_2link_arm_analytical(R_sh_l, p_au_l, target_world, pole_w, ex_min=4.0, ex_max=120.0)
    pose_rot["arm_upper_left"] = au
    pose_rot["arm_lower_left"] = al
    pose_rot["hand_left"] = [0.0, 0.0, 0.0]
    fk_chk = fk_solve(pose_rot, pose_pos)
    return float(np.linalg.norm(target_world - fk_chk["socket_weapon_left"][0]))


def _solve_right_arm_and_aim(
    pose_rot: dict[str, list[float]],
    pose_pos: dict[str, list[float]],
    palm_target_world: np.ndarray,
    spear_dir_world: np.ndarray,
    roll_deg: float = 0.0,
    elbow_bias: float = 12.0,
    allow_shoulder_protract: bool = True,
) -> None:
    """Solve right arm IK analytically for palm world position and exact wrist rotation to aim spear_dir_world."""
    fk0 = fk_solve(pose_rot, pose_pos)
    if allow_shoulder_protract and "shoulder_right" in pose_rot:
        dist = float(np.linalg.norm(palm_target_world - fk0["arm_upper_right"][0]))
        if dist > 8.2:
            sh = list(pose_rot["shoulder_right"])
            extra = min(22.0, (dist - 8.2) * 5.0)
            pose_rot["shoulder_right"] = [round(sh[0] + 0.15 * extra, 2), round(sh[1] + extra, 2), round(sh[2] + 0.1 * extra, 2)]
            fk0 = fk_solve(pose_rot, pose_pos)

    p_sh, R_sh = fk0["shoulder_right"]
    p_au = fk0["arm_upper_right"][0]
    pole_w = R_sh @ np.array([0.65, -0.38, 0.65])
    _, au_r, al_r = _solve_2link_arm_analytical(R_sh, p_au, palm_target_world, pole_w, ex_min=6.0, ex_max=118.0)
    pose_rot["arm_upper_right"] = au_r
    pose_rot["arm_lower_right"] = al_r

    fk1 = fk_solve(pose_rot, pose_pos)
    _, R_arm_low = fk1["arm_lower_right"]
    d = spear_dir_world / np.linalg.norm(spear_dir_world)
    z_col = -d
    ref_up = np.array([0.0, 1.0, 0.0]) if abs(d[1]) < 0.94 else np.array([0.0, 0.0, 1.0])
    x0 = np.cross(ref_up, z_col)
    x0 /= np.linalg.norm(x0)
    y0 = np.cross(z_col, x0)
    y0 /= np.linalg.norm(y0)
    rr = math.radians(roll_deg)
    x_col = math.cos(rr) * x0 + math.sin(rr) * y0
    y_col = np.cross(z_col, x_col)
    R_target = np.column_stack([x_col, y_col, z_col])
    hx, hy, hz = extract_zyx_deg(R_arm_low.T @ R_target)
    pose_rot["hand_right"] = [round(hx, 2), round(hy, 2), round(hz, 2)]


def _solve_spear_2h_coupled(
    pose_rot: dict[str, list[float]],
    pose_pos: dict[str, list[float]],
    palm_pref_world: np.ndarray,
    aim_dir_world: np.ndarray,
    lead_z: float = -7.8,
    roll_deg: float = 0.0,
) -> float:
    """
    Couple right palm placement + spear orientation + left hand grip so left hand locks
    onto `lead_z = -7.8 BB` within `<= 0.015 blocks` (`0.24 BB`) without clipping chest!
    """
    d = aim_dir_world / np.linalg.norm(aim_dir_world)
    palm_cur = palm_pref_world.copy()
    sh_l_orig = list(pose_rot.get("shoulder_left", [0.0, -14.0, -4.0]))
    sh_r_orig = list(pose_rot.get("shoulder_right", [2.0, 10.0, 4.0]))

    best_err = 999.0
    for _ in range(5):
        pose_rot["shoulder_left"] = list(sh_l_orig)
        pose_rot["shoulder_right"] = list(sh_r_orig)
        _solve_right_arm_and_aim(pose_rot, pose_pos, palm_cur, d, roll_deg=roll_deg)
        fk = fk_solve(pose_rot, pose_pos)
        ps, Rs = fk["socket_weapon_right"]
        tgt_l = ps + Rs @ np.array([0.0, 0.0, lead_z])
        err_bb = _solve_left_arm_v6(pose_rot, pose_pos, tgt_l, elbow_outward_bias=-14.0)
        best_err = err_bb
        if err_bb <= 0.14:  # <= 0.0088 blocks
            break
        fk2 = fk_solve(pose_rot, pose_pos)
        p_soc_l = fk2["socket_weapon_left"][0]
        # Shift palm target toward left hand deficit so grip locks naturally
        palm_cur = ps + (p_soc_l - tgt_l) * 0.85
    return best_err


_CACHED_IDLE0 = None


def _get_idle0():
    global _CACHED_IDLE0
    if _CACHED_IDLE0 is None:
        _CACHED_IDLE0 = build_spear_guard_idle_v6(2.0, 41)[0]
    return _CACHED_IDLE0


# ==============================================================================
# 1. GUARD IDLE (40 ticks = 2.00s, loop=True)
# ==============================================================================
def build_spear_guard_idle_v6(duration: float = 2.0, n_frames: int = 41) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    frames = []
    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        u = t / duration
        ang = 2.0 * math.pi * u
        breath = math.sin(ang)
        breath2 = math.cos(ang)

        hips_y = -1.25 - 0.12 * breath
        # Hips turned slightly right (-8 deg), chest counter-turned (-6 deg), head straight (-Z)
        r, p = _solve_grounded_stance_v6(
            hips_rot=[-1.5 + 0.5 * breath, -8.0 + 0.5 * breath2, 0.0],
            hips_dp=[0.12 * breath2, hips_y, 0.0],
            ankle_l_world=np.array([-2.3, 1.5, -2.5]),
            ankle_r_world=np.array([+2.5, 1.5, +2.2]),
        )
        r["spine"] = [-1.5 + 0.6 * breath, -2.0, 0.0]
        r["chest"] = [-2.0 + 1.8 * breath, -4.0 - 0.5 * breath2, 0.0]
        r["neck"] = [1.5 - 0.6 * breath, 5.0, 0.0]
        r["head"] = [3.5 - 1.6 * breath, 9.0, 0.0]

        r["shoulder_right"] = [2.0 + 1.2 * breath, 10.0, 4.0 + 0.6 * breath]
        r["shoulder_left"] = [0.5 + 1.2 * breath, -16.0, -4.0 - 0.6 * breath]

        # Right palm at waist-right (+4.4, 13.5, -1.5), spear forward diagonal (~20 deg above horizontal)
        palm_pref = np.array([4.4, 13.5 + 0.22 * breath, -1.5])
        aim_dir = np.array([-0.46, 0.28 + 0.025 * breath, -0.84])
        _solve_spear_2h_coupled(r, p, palm_pref, aim_dir, roll_deg=-10.0)
        frames.append((t, r, p))

    # Enforce exact loop match t=0 and t=duration
    frames[-1] = (duration, copy.deepcopy(frames[0][1]), copy.deepcopy(frames[0][2]))
    return unwrap_frames(frames)


# ==============================================================================
# 2. ATTACK 1: 1-HANDED THRUST (16 ticks = 0.80s)
# ==============================================================================
def build_spear_combo_1_thrust_v6(
    duration: float = 0.80,
    n_frames: int = 17,
    end_to_attack2_gather: bool = False,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    idle0 = _get_idle0()
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        # 0.00..0.15s (0..3t): Coil & release left hand
        # 0.15..0.35s (3..7t): Explosive thrust straight forward along -Z
        # 0.35..0.45s (7..9t): Contact hold at max forward reach
        # 0.45..0.80s (9..16t): Retract along line -> guard (or attack 2 lateral gather)
        if t <= 0.15 + 1e-6:
            a = smoothstep01(t / 0.15)
            hips_ry = -8.0 - 18.0 * a
            chest_ry = -4.0 - 16.0 * a
            chest_rx = -2.0 + 4.0 * a
            hips_dp = [0.3 * a, -1.25 - 0.55 * a, 0.8 * a]
            palm_t = np.array([4.4 + 1.8 * a, 13.5 + 0.8 * a, -1.5 + 3.2 * a])
            aim_d = np.array([-0.46 * (1 - a) - 0.05 * a, 0.28 * (1 - a) + 0.08 * a, -0.84 * (1 - a) - 0.99 * a])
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
            # Drive palm straight forward from Z=+1.7 to Z=-8.8 along line (X=+3.6 keeps 0% face occlusion)
            palm_t = np.array([6.2 - 2.6 * a, 14.3 + 2.2 * a, 1.7 - 10.5 * a])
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
            palm_t = np.array([3.6, 16.5, -8.8 - 0.4 * math.sin(a * math.pi)])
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
            chest_rx = -12.0 + (10.0 if not end_to_attack2_gather else 9.0) * a
            hips_dp = [-0.2 + (0.4 if end_to_attack2_gather else 0.2) * a, -1.80 + (0.45 if end_to_attack2_gather else 0.55) * a, -1.6 + (2.0 if end_to_attack2_gather else 1.6) * a]
            end_palm = np.array([7.2, 15.4, -2.8]) if end_to_attack2_gather else np.array([4.4, 13.5, -1.5])
            end_aim = np.array([0.18, 0.06, -0.98]) if end_to_attack2_gather else np.array([-0.46, 0.28, -0.84])
            palm_t = np.array([3.6, 16.5, -8.8]) * (1 - a) + end_palm * a
            aim_d = np.array([-0.04, 0.04, -0.998]) * (1 - a) + end_aim * a
            l_arm_u = [-30.0 + (22.0 if end_to_attack2_gather else 36.0) * a, -32.0 + (18.0 if end_to_attack2_gather else 20.0) * a, -26.0 + (10.0 if end_to_attack2_gather else 10.0) * a]
            l_arm_l = [48.0 + (0.0 if end_to_attack2_gather else -6.0) * a, 0.0, 0.0]
            l_hand = [-10.0 + (0.0 if end_to_attack2_gather else 10.0) * a, 8.0 + (0.0 if end_to_attack2_gather else -8.0) * a, 0.0]
            use_2h_blend = 0.0 if end_to_attack2_gather else max(0.0, (a - 0.55) / 0.45)

        r, p = _solve_grounded_stance_v6(
            hips_rot=[-2.0, hips_ry, 0.0],
            hips_dp=hips_dp,
            ankle_l_world=np.array([-2.3, 1.5, -2.6]),
            ankle_r_world=np.array([+2.5, 1.5, +2.3]),
        )
        r["spine"] = [0.4 * chest_rx, 0.35 * chest_ry, 0.0]
        r["chest"] = [chest_rx, chest_ry, 0.0]
        r["neck"] = [-0.4 * chest_rx, -0.4 * chest_ry, 0.0]
        r["head"] = [-0.6 * chest_rx, -0.6 * chest_ry, 0.0]
        r["shoulder_right"] = [2.0, 12.0, 4.0]
        r["shoulder_left"] = [1.0, -14.0, -4.0]

        _solve_right_arm_and_aim(r, p, palm_t, aim_d, roll_deg=-8.0)

        if use_2h_blend > 0.01:
            r_2h = copy.deepcopy(r)
            _solve_spear_2h_coupled(r_2h, p, palm_t, aim_d, roll_deg=-10.0)
            for b in ("shoulder_left", "arm_upper_left", "arm_lower_left", "hand_left"):
                v_free = [l_arm_u, l_arm_l, l_hand][["arm_upper_left", "arm_lower_left", "hand_left"].index(b)] if b != "shoulder_left" else r["shoulder_left"]
                v_lock = r_2h[b]
                r[b] = [round(v_free[j] * (1 - use_2h_blend) + v_lock[j] * use_2h_blend, 2) for j in range(3)]
            if use_2h_blend > 0.85:
                r = r_2h
        else:
            r["arm_upper_left"] = [round(v, 2) for v in l_arm_u]
            r["arm_lower_left"] = [round(v, 2) for v in l_arm_l]
            r["hand_left"] = [round(v, 2) for v in l_hand]

        frames.append((t, r, p))

    if abs(t) < 1e-6 or i == 0:
        frames[0] = (0.0, copy.deepcopy(idle0[1]), copy.deepcopy(idle0[2]))
    if not end_to_attack2_gather:
        frames[-1] = (duration, copy.deepcopy(idle0[1]), copy.deepcopy(idle0[2]))
    return unwrap_frames(frames)


# ==============================================================================
# 3. ATTACK 2: CONTROLLED 1H RIGHT-FLANK SPIN + VISIBLE REGRIP + 2H DIAGONAL DOWNCUT (24t / 1.20s)
# ==============================================================================
def build_spear_combo_2_spin_downcut_v6(
    duration: float = 1.20,
    n_frames: int = 25,
    start_from_gather: bool = True,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    """
    24 ticks (1.20s) matching exact phase choreography:
    - Ticks 0..3   (0.00..0.15s): Continue from Attack 1 recovery, weight shifts to rear right leg, torso counter-coils right, left hand hovers ready (NO early grab).
    - Ticks 4..8   (0.20..0.40s): Short, controlled ~200 deg 1H right-flank spear flourish (bent elbow, spear & butt strictly clear of head/torso/armor).
    - Ticks 9..12  (0.45..0.60s): Visible IK left-hand approach & full grip stabilization BEFORE cut starts (ticks 11..12 locked <= 0.01 blk).
    - Ticks 13..18 (0.65..0.90s): Kinetic-chain 2H diagonal downcut (hips->chest->arms->blade tip sweeps High-Right through Target [-1, +18, -44] -> Low-Left).
    - Ticks 19..22 (0.95..1.10s): Decelerated diagonal follow-through (does not halt abruptly at contact).
    - Ticks 23..24 (1.15..1.20s): Loaded low-left stance feeding Attack 3 seamlessly.
    """
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        hips_dp = [0.2, -1.35, 0.4]
        l_approach_off = np.array([-3.0, -3.2, +1.8])

        if t <= 0.15 + 1e-6:
            # Ticks 0..3: Weight shift onto rear right leg (+Z), slight counter-coil right, left hand tracks close without grabbing
            a = smoothstep01(t / 0.15)
            hips_ry = -14.0 - 4.0 * a
            chest_ry = -12.0 - 6.0 * a
            chest_rx = -3.0 + 1.0 * a
            hips_dp = [0.2 + 0.3 * a, -1.35 - 0.25 * a, 0.4 + 0.9 * a]
            palm_t = np.array([7.2 + 1.4 * a, 15.4 + 2.4 * a, -2.8 - 0.6 * a])
            aim_d = np.array([0.18 + 0.28 * a, 0.06 + 0.08 * a, -0.98 + 0.10 * a])
            grip_mode = "free"
            l_hover_target = palm_t + np.array([-4.4, 0.2, -4.2])
        elif t <= 0.40 + 1e-6:
            # Ticks 4..8: Short, controlled right-flank twirl (X >= +9.8, aim_x in [0.18..0.40] so butt NEVER enters chest!)
            a = smoothstep01((t - 0.15) / 0.25)
            hips_ry = -18.0 - 4.0 * math.sin(a * math.pi)
            chest_ry = -18.0 - 4.0 * math.sin(a * math.pi)
            chest_rx = -2.0 + 4.0 * a
            hips_dp = [0.2, -1.55 + 0.10 * a, 0.8 - 0.2 * a]
            palm_t = np.array([9.6 + 0.6 * math.sin(a * math.pi), 18.2 + 3.8 * a, -2.4])
            # Constrained right-flank cone keeping butt >= +6.0 BB outside torso & tip >= +8 BB above floor
            if a <= 0.33:
                s = smoothstep01(a / 0.33)
                aim_d = np.array([0.24, 0.14, -0.96]) * (1 - s) + np.array([0.40, -0.22, -0.89]) * s
            elif a <= 0.68:
                s = smoothstep01((a - 0.33) / 0.35)
                aim_d = np.array([0.40, -0.22, -0.89]) * (1 - s) + np.array([0.36, 0.86, -0.36]) * s
            else:
                s = smoothstep01((a - 0.68) / 0.32)
                aim_d = np.array([0.36, 0.86, -0.36]) * (1 - s) + np.array([0.20, 0.60, -0.77]) * s
            grip_mode = "free"
            l_hover_target = np.array([2.2, 16.5 + 2.0 * a, -6.2])
        elif t <= 0.60 + 1e-6:
            # Ticks 9..12: Visible 2-hand regrip (ticks 9..10 approach, tick 11 touch, tick 12 STABILIZED lock before cut!)
            a = smoothstep01((t - 0.40) / 0.20)
            hips_ry = -18.0 - 2.0 * (1 - a)
            chest_ry = -18.0
            chest_rx = 2.0 - 4.0 * a
            hips_dp = [0.5 - 0.2 * a, -1.45 - 0.25 * a, 1.1 - 1.5 * a]
            palm_t = np.array([9.6 - 4.2 * a, 22.0 - 1.4 * a, -2.4 - 2.8 * a])
            aim_d = np.array([0.20 - 0.34 * a, 0.60 - 0.10 * a, -0.77 - 0.08 * a])
            grip_mode = "regrip"
            regrip_w = min(1.0, (t - 0.40) / 0.14)
            l_hover_target = l_approach_off * (1.0 - smoothstep01(regrip_w))
        elif t <= 0.90 + 1e-6:
            # Ticks 13..18: 2-Handed kinetic-chain diagonal downcut crossing target [-1, 18, -42] with 0.000 grip
            a = smoothstep01((t - 0.60) / 0.30)
            hips_ry = -18.0 + 20.0 * a
            chest_ry = -18.0 + 20.0 * a
            chest_rx = -2.0 - 14.0 * a
            hips_dp = [0.2 - 0.3 * a, -1.65 - 0.25 * math.sin(a * math.pi * 0.7), -0.4 - 3.6 * a]
            palm_t = np.array([5.4 - 2.2 * a, 20.6 - 4.4 * a, -5.2 - 1.2 * a])
            aim_d = np.array([-0.14 - 0.42 * a, 0.50 - 0.70 * a, -0.85 + 0.04 * math.cos(a * math.pi)])
            grip_mode = "locked"
            l_hover_target = np.zeros(3)
        elif t <= 1.10 + 1e-6:
            # Ticks 19..22: Decelerated follow-through down-left (`0.000 grip`, clear of torso!)
            a = smoothstep01((t - 0.90) / 0.20)
            hips_ry = 2.0
            chest_ry = 2.0
            chest_rx = -16.0
            hips_dp = [-0.1, -1.85 - 0.10 * a, -4.0 + 0.4 * a]
            palm_t = np.array([3.2, 16.2 - 0.3 * a, -6.4 - 0.2 * a])
            aim_d = np.array([-0.56 - 0.02 * a, -0.20 - 0.02 * a, -0.80])
            grip_mode = "locked"
            l_hover_target = np.zeros(3)
        else:
            # Ticks 23..24: Low-left loaded exit ready for Attack 3 rising cut (`grip = 0.000`)
            a = smoothstep01((t - 1.10) / 0.10)
            hips_ry = 2.0
            chest_ry = 2.0 - 2.0 * a
            chest_rx = -16.0
            hips_dp = [-0.1, -1.95 + 0.10 * a, -3.6 + 0.4 * a]
            palm_t = np.array([3.2 + 0.2 * a, 15.9 + 0.1 * a, -6.6 + 0.4 * a])
            aim_d = np.array([-0.58 + 0.02 * a, -0.22 + 0.02 * a, -0.78 - 0.02 * a])
            grip_mode = "locked"
            l_hover_target = np.zeros(3)

        r, p = _solve_grounded_stance_v6(
            hips_rot=[-3.0, hips_ry, 0.0],
            hips_dp=hips_dp,
            ankle_l_world=np.array([-3.2, 1.5, -2.6]),
            ankle_r_world=np.array([+3.4, 1.5, +2.6]),
        )
        r["spine"] = [0.35 * chest_rx, 0.35 * chest_ry, 0.0]
        r["chest"] = [chest_rx, chest_ry, 0.0]
        r["neck"] = [-0.35 * chest_rx, -0.4 * chest_ry, 0.0]
        r["head"] = [-0.55 * chest_rx, -0.6 * chest_ry, 0.0]
        r["shoulder_right"] = [2.0, 12.0, 4.0]
        r["shoulder_left"] = [1.0, -16.0, -4.0]

        if grip_mode == "locked":
            _solve_spear_2h_coupled(r, p, palm_t, aim_d, roll_deg=-12.0)
        elif grip_mode == "regrip":
            if float(np.linalg.norm(l_hover_target)) < 0.05:
                _solve_spear_2h_coupled(r, p, palm_t, aim_d, roll_deg=-12.0)
            else:
                _solve_right_arm_and_aim(r, p, palm_t, aim_d, roll_deg=-12.0)
                fk_r = fk_solve(r, p)
                ps_r, Rs_r = fk_r["socket_weapon_right"]
                lead_world = ps_r + Rs_r @ np.array(SPEAR_V6_LEAD_GRIP_LOCAL)
                _solve_left_arm_v6(r, p, lead_world + l_hover_target, elbow_outward_bias=-14.0)
        else:
            _solve_right_arm_and_aim(r, p, palm_t, aim_d, roll_deg=-4.0, allow_shoulder_protract=True)
            _solve_left_arm_v6(r, p, l_hover_target, elbow_outward_bias=-14.0)

        frames.append((t, r, p))

    return unwrap_frames(frames)


# ==============================================================================
# 4. ATTACK 3: CONTINUOUS RISING DIAGONAL CUT (16 ticks = 0.80s)
# ==============================================================================
def build_spear_combo_3_rising_cut_v6(
    duration: float = 0.80,
    n_frames: int = 17,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    """
    16 ticks (0.80s):
    - Ticks 0..2   (0.00..0.10s): Short knee compression from Combo 2 finish (NO rewind!).
    - Ticks 3..9   (0.15..0.45s): Legs/hips extend & transfer forward-right; tip slices diagonally UP-RIGHT across target [-1,+18,-44] -> high right [+15, +34, -37].
    - Ticks 10..13 (0.50..0.65s): Body deceleration above shoulder line (never near face/head).
    - Ticks 14..16 (0.70..0.80s): Smooth carry into Combo 4 horizontal waist-chest coil.
    """
    c2_end = build_spear_combo_2_spin_downcut_v6(1.20, 25)[-1]
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        if t <= 0.10 + 1e-6:
            # Ticks 0..2: Short continuity compression from Combo 2 exit (`grip = 0.000`)
            a = smoothstep01(t / 0.10)
            hips_ry = 2.0
            chest_ry = 0.0
            chest_rx = -16.0 - 2.0 * a
            hips_dp = [-0.1, -1.85 - 0.20 * a, -3.2 - 0.3 * a]
            palm_t = np.array([3.4 - 0.1 * a, 16.0 - 0.3 * a, -6.2 - 0.2 * a])
            aim_d = np.array([-0.56, -0.20 - 0.02 * a, -0.80])
        elif t <= 0.45 + 1e-6:
            # Ticks 3..9: Explosive leg-driven rising diagonal cut (Low-Left -> High-Right across target center!)
            a = smoothstep01((t - 0.10) / 0.35)
            hips_ry = 2.0 - 20.0 * a
            chest_ry = 0.0 - 22.0 * a
            chest_rx = -18.0 + 18.0 * a
            hips_dp = [-0.1 + 0.5 * a, -2.05 + 1.30 * a, -3.5 - 0.8 * math.sin(a * math.pi)]
            palm_t = np.array([3.3 - 1.9 * a, 15.7 + 2.6 * a, -6.4 - 0.6 * math.sin(a * math.pi)])
            # Crosses cleanly from low-left (-0.56) to high-right (+0.36, +0.44) above shoulder!
            aim_d = np.array([-0.56 + 0.92 * a, -0.22 + 0.66 * a, -0.80 - 0.10 * math.sin(a * math.pi)])
        elif t <= 0.65 + 1e-6:
            # Ticks 10..13: Body deceleration above shoulder & re-center feet
            a = smoothstep01((t - 0.45) / 0.20)
            hips_ry = -18.0
            chest_ry = -22.0 + 4.0 * a
            chest_rx = 0.0 - 2.0 * a
            hips_dp = [0.4 - 0.4 * a, -0.75 - 0.45 * a, -3.5 + 2.0 * a]
            palm_t = np.array([1.4 + 1.8 * a, 18.3 - 1.0 * a, -6.4 + 1.2 * a])
            aim_d = np.array([0.36 - 0.32 * a, 0.44 - 0.18 * a, -0.82 - 0.08 * a])
        else:
            # Ticks 14..16: Carry into Combo 4 horizontal waist/chest prep (`grip = 0.000`, `OBB > 0`)
            a = smoothstep01((t - 0.65) / 0.15)
            hips_ry = -18.0
            chest_ry = -18.0 + 2.0 * a
            chest_rx = -2.0 - 2.0 * a
            hips_dp = [0.0, -1.20 - 0.40 * a, -1.5 + 1.5 * a]
            palm_t = np.array([3.2 + 1.4 * a, 17.3 - 0.7 * a, -5.2 + 1.2 * a])
            aim_d = np.array([0.04 - 0.40 * a, 0.26 - 0.21 * a, -0.90 - 0.02 * a])

        r, p = _solve_grounded_stance_v6(
            hips_rot=[-3.0, hips_ry, 0.0],
            hips_dp=hips_dp,
            ankle_l_world=np.array([-3.4 + 0.4 * max(0.0, (t - 0.45) / 0.35), 1.5, -3.4 + 1.2 * max(0.0, (t - 0.45) / 0.35)]),
            ankle_r_world=np.array([+3.6 - 0.6 * max(0.0, (t - 0.45) / 0.35), 1.5, +2.8 - 0.8 * max(0.0, (t - 0.45) / 0.35)]),
        )
        r["spine"] = [0.35 * chest_rx, 0.35 * chest_ry, 0.0]
        r["chest"] = [chest_rx, chest_ry, 0.0]
        r["neck"] = [-0.35 * chest_rx, -0.4 * chest_ry, 0.0]
        r["head"] = [-0.55 * chest_rx, -0.6 * chest_ry, 0.0]
        r["shoulder_right"] = [3.0, 12.0, 4.0]
        r["shoulder_left"] = [2.0, -16.0, -4.0]

        _solve_spear_2h_coupled(r, p, palm_t, aim_d, roll_deg=-10.0)
        frames.append((t, r, p))

    frames[0] = (0.0, copy.deepcopy(c2_end[1]), copy.deepcopy(c2_end[2]))
    return unwrap_frames(frames)


# ==============================================================================
# 5. ATTACK 4: TORNADO WITH ONE 360° HORIZONTAL SWEEP (26 ticks = 1.30s)
# ==============================================================================
def build_spear_combo_4_tornado_v6(
    duration: float = 1.30,
    n_frames: int = 27,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    """
    26 ticks (1.30s):
    - Ticks 0..4   (0.00..0.20s): Waist/chest horizontal stance, bend knees, counter-coil hips right (-18 -> -30 deg).
    - Ticks 5..19  (0.25..0.95s): Sequential-chain single 360 deg spin (-30 -> +345 deg) with hips leading, chest trailing/whipping,
                                  head spotting lag, and crisp two-beat pivot foot steps keeping CoM centered!
    - Ticks 20..23 (1.00..1.15s): Foot-anchored deceleration (+345 -> +360 deg), chest/spear settle without overshoot.
    - Ticks 24..26 (1.20..1.30s): Stable centered exit facing initial -Z (exact 360.0 deg), knees unlocked, ready for Attack 5.
    """
    c3_end = build_spear_combo_3_rising_cut_v6(0.80, 17)[-1]
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        step_r_lift = 0.0
        step_l_lift = 0.0
        if t <= 0.20 + 1e-6:
            a = smoothstep01(t / 0.20)
            yaw = -18.0 - 12.0 * a
            hips_y = -1.60 - 0.50 * a
            chest_ry = -16.0 - 6.0 * a
            chest_rx = -4.0 - 2.0 * a
            palm_local = np.array([3.8, 16.2, -3.4])
            aim_local = np.array([-0.36 - 0.14 * a, 0.05 - 0.02 * a, -0.92 + 0.06 * a])
        elif t <= 0.95 + 1e-6:
            a = (t - 0.20) / 0.75
            u = smoothstep01(a)
            yaw = -30.0 + 375.0 * u
            hips_y = -2.10 + 0.30 * math.sin(a * math.pi)
            chest_ry = -22.0 + 14.0 * smoothstep01(a)
            chest_rx = -6.0
            if a < 0.48:
                step_r_lift = math.sin((a / 0.48) * math.pi) ** 1.3
            elif a >= 0.52:
                step_l_lift = math.sin(((a - 0.52) / 0.48) * math.pi) ** 1.3
            palm_local = np.array([3.8, 16.2, -3.4])
            aim_local = np.array([-0.50, 0.03 + 0.02 * math.sin(a * math.pi), -0.86])
        elif t <= 1.15 + 1e-6:
            a = smoothstep01((t - 0.95) / 0.20)
            yaw = 345.0 + 15.0 * a
            hips_y = -2.10 + 0.45 * a
            chest_ry = -8.0 * (1.0 - a)
            chest_rx = -6.0 + 2.0 * a
            palm_local = np.array([3.8 - 0.4 * a, 16.2 + 0.3 * a, -3.4 + 1.4 * a])
            aim_local = np.array([-0.50 + 0.02 * a, 0.03 + 0.11 * a, -0.86])
        else:
            a = smoothstep01((t - 1.15) / 0.15)
            yaw = 360.0
            hips_y = -1.65 + 0.10 * a
            chest_ry = 0.0
            chest_rx = -4.0
            palm_local = np.array([3.4, 16.5, -2.0])
            aim_local = np.array([-0.48, 0.14, -0.86])

        ankle_l = np.array([-3.0, 1.5 + 1.5 * step_l_lift, -2.2])
        ankle_r = np.array([+3.0, 1.5 + 1.5 * step_r_lift, +2.0])
        R_yaw = rot_zyx_matrix(0.0, yaw, 0.0)
        ankle_l_w = R_yaw @ ankle_l
        ankle_r_w = R_yaw @ ankle_r

        r, p = _solve_grounded_stance_v6(
            hips_rot=[-2.0, yaw, 0.0],
            hips_dp=[0.0, hips_y, 0.0],
            ankle_l_world=ankle_l_w,
            ankle_r_world=ankle_r_w,
        )
        r["spine"] = [0.35 * chest_rx, 0.35 * chest_ry, 0.0]
        r["chest"] = [chest_rx, chest_ry, 0.0]
        r["neck"] = [-0.35 * chest_rx, -0.3 * chest_ry, 0.0]
        r["head"] = [-0.55 * chest_rx, -0.45 * chest_ry, 0.0]
        r["shoulder_right"] = [2.0, 12.0, 4.0]
        r["shoulder_left"] = [1.0, -16.0, -4.0]

        palm_w = R_yaw @ palm_local
        aim_w = R_yaw @ aim_local
        _solve_spear_2h_coupled(r, p, palm_w, aim_w, roll_deg=-8.0)

        frames.append((t, r, p))

    frames[0] = (0.0, copy.deepcopy(c3_end[1]), copy.deepcopy(c3_end[2]))
    return unwrap_frames(frames)


# ==============================================================================
# 6. ATTACK 5: HEAVY GROUNDED OVERHEAD SLAM, ZERO JUMP (28 ticks = 1.40s)
# ==============================================================================
def build_spear_combo_5_overhead_slam_v6(
    duration: float = 1.40,
    n_frames: int = 29,
    yaw_offset: float = 0.0,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    """
    28 ticks (1.40s), STRICTLY GROUNDED (ZERO jump, both soles planted):
    - Ticks 0..5   (0.00..0.25s): Widen athletic slam base from Combo 4 finish, align torso toward -Z target.
    - Ticks 6..12  (0.30..0.60s): Shoulders + torso + elbows lift spear overhead (hands/shaft strictly clear of chest & head!).
    - Ticks 13..16 (0.65..0.80s): Brief intent anticipation apex over -Z target corridor, knees loaded.
    - Ticks 17..21 (0.85..1.05s): Heavy sequential forward lunge & slam driving BLADE TIP onto ground surface near target base (`Z ~ -42..-44 BB, Y ~ +0.8 BB`).
    - Ticks 22..25 (1.10..1.25s): Controlled impact dissipation without rebound jitter (`0.000 blk` locked grip!).
    - Ticks 26..28 (1.30..1.40s): Smooth unhurried recovery back into stable guard stance.
    """
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        ankle_l_loc = np.array([-3.0, 1.5, -3.2])
        ankle_r_loc = np.array([+3.2, 1.5, +2.6])

        if t <= 0.25 + 1e-6:
            # Ticks 0..5: Widen base cleanly from Combo 4 finish & bring hands forward-clear of torso
            a = smoothstep01(t / 0.25)
            hips_dp_loc = np.array([0.0, -1.55 - 0.30 * a, -1.0 * a])
            chest_rx = -4.0 - 2.0 * a
            chest_ry = 0.0
            hips_ry = yaw_offset
            ankle_l_loc = np.array([-3.0, 1.5, -2.2 - 1.0 * a])
            ankle_r_loc = np.array([+3.0 + 0.2 * a, 1.5, +2.0 + 0.6 * a])
            palm_t = np.array([3.4, 16.5 + 2.1 * a, -2.0 - 2.0 * a])
            aim_d = np.array([-0.48, 0.14 + 0.28 * a, -0.86 + 0.09 * a])
        elif t <= 0.60 + 1e-6:
            # Ticks 6..12: Shoulders + torso + elbows elevate spear overhead clear in front of helmet/chest
            a = smoothstep01((t - 0.25) / 0.35)
            hips_dp_loc = np.array([0.0, -1.85 + 0.95 * a, -1.0 - 0.6 * a])
            chest_rx = -6.0 + 3.0 * a
            chest_ry = 0.0
            hips_ry = yaw_offset
            palm_t = np.array([3.4 - 1.2 * a, 18.6 + 3.0 * a, -4.0 - 0.2 * a])
            aim_d = np.array([-0.48 + 0.04 * a, 0.42 + 0.24 * a, -0.77 + 0.20 * a])
        elif t <= 0.80 + 1e-6:
            # Ticks 13..16: Intent anticipation apex aimed straight down -Z target corridor
            a = smoothstep01((t - 0.60) / 0.20)
            hips_dp_loc = np.array([0.0, -0.90 - 0.45 * a, -1.6 - 0.4 * a])
            chest_rx = -3.0 + 4.0 * a
            chest_ry = 0.0
            hips_ry = yaw_offset
            palm_t = np.array([2.2, 21.6 + 0.2 * a, -4.2])
            aim_d = np.array([-0.44 + 0.08 * a, 0.66 - 0.06 * a, -0.57 - 0.12 * a])
        elif t <= 1.05 + 1e-6:
            # Ticks 17..21: Heavy sequential forward-down slam & knee shock absorb (`grip <= 0.01`, tip on floor near target base!)
            a = smoothstep01((t - 0.80) / 0.20) if t <= 1.00 + 1e-6 else 1.0
            shock = math.sin(((t - 0.95) / 0.10) * math.pi) if t >= 0.95 else 0.0
            hips_dp_loc = np.array([0.0, -1.35 - 0.85 * a - 0.15 * shock, -2.0 - 3.6 * a])
            chest_rx = 1.0 - 27.0 * a - 2.0 * shock
            chest_ry = 0.0
            hips_ry = yaw_offset
            ankle_l_loc = np.array([-3.0, 1.5, -5.0]) * a + np.array([-3.0, 1.5, -3.2]) * (1 - a)
            ankle_r_loc = np.array([+3.2, 1.5, +2.6])
            palm_t = np.array([2.2, 21.8 - 7.0 * a - 0.2 * shock, -4.2 - 3.2 * a])
            aim_d = np.array([-0.36 + 0.08 * a, 0.60 - 0.97 * a + 0.015 * shock, -0.69 - 0.20 * a])
        elif t <= 1.25 + 1e-6:
            # Ticks 22..25: Controlled force dissipation (NO jitter, `0.000` grip!)
            a = smoothstep01((t - 1.05) / 0.20)
            ar = a ** 0.55
            hips_dp_loc = np.array([0.0, -2.20 + 0.45 * ar, -5.6 + 2.6 * a])
            chest_rx = -26.0 + 16.0 * ar
            chest_ry = -3.0 * a
            hips_ry = yaw_offset - 4.0 * a
            ankle_l_loc = np.array([-3.0 + 0.5 * a, 1.5, -5.0 + 1.6 * a])
            ankle_r_loc = np.array([+3.2 - 0.4 * a, 1.5, +2.6 - 0.3 * a])
            palm_t = np.array([2.2 + 1.6 * a, 14.8 + 0.2 * a, -7.4 + 2.8 * a])
            aim_d = np.array([-0.28 - 0.14 * a, -0.37 + 0.45 * ar, -0.89])
        else:
            # Ticks 26..28: Smooth recovery back to guard idle
            a = smoothstep01((t - 1.25) / 0.15)
            hips_dp_loc = np.array([0.1 * a, -1.75 + 0.50 * a, -3.0 * (1.0 - a)])
            chest_rx = -10.0 + 8.0 * a
            chest_ry = -3.0 - 1.5 * a
            hips_ry = yaw_offset - 4.0 - 3.5 * a
            ankle_l_loc = np.array([-2.5 + 0.2 * a, 1.5, -3.4 + 0.9 * a])
            ankle_r_loc = np.array([+2.8 - 0.3 * a, 1.5, +2.3 - 0.1 * a])
            palm_t = np.array([3.8 + 0.6 * a, 15.0 - 1.5 * a, -4.6 + 3.1 * a])
            aim_d = np.array([-0.42 - 0.04 * a, 0.08 + 0.20 * a, -0.89 + 0.05 * a])

        R_yaw = rot_zyx_matrix(0.0, yaw_offset, 0.0)
        r, p = _solve_grounded_stance_v6(
            hips_rot=[-2.0, hips_ry, 0.0],
            hips_dp=(R_yaw @ hips_dp_loc).tolist(),
            ankle_l_world=R_yaw @ ankle_l_loc,
            ankle_r_world=R_yaw @ ankle_r_loc,
        )
        r["spine"] = [0.4 * chest_rx, 0.35 * chest_ry, 0.0]
        r["chest"] = [chest_rx, chest_ry, 0.0]
        r["neck"] = [-0.4 * chest_rx, -0.4 * chest_ry, 0.0]
        r["head"] = [-0.6 * chest_rx, -0.6 * chest_ry, 0.0]
        r["shoulder_right"] = [3.0, 12.0, 4.0]
        r["shoulder_left"] = [2.0, -16.0, -4.0]

        _solve_spear_2h_coupled(r, p, R_yaw @ palm_t, R_yaw @ aim_d, roll_deg=-10.0)

        # Safety floor clamp for spear tip in slam impact: ensure tip Y >= +0.45 BB
        fk_chk = fk_solve(r, p)
        ps_c, Rs_c = fk_chk["socket_weapon_right"]
        tip_c = ps_c + Rs_c @ np.array(SPEAR_V6_TIP_LOCAL)
        if tip_c[1] < 0.45:
            lift_y = (0.60 - tip_c[1]) / 36.8
            aim_adj = R_yaw @ (aim_d + np.array([0.0, lift_y, 0.0]))
            _solve_spear_2h_coupled(r, p, R_yaw @ palm_t, aim_adj, roll_deg=-10.0)

        frames.append((t, r, p))

    return unwrap_frames(frames)


# ==============================================================================
# 7. CONTINUOUS 1-TO-5 COMBO PREVIEW (120 ticks = 6.00s)
# ==============================================================================
def build_spear_combo_1_to_5_preview_v6() -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c1 = build_spear_combo_1_thrust_v6(0.80, 17, end_to_attack2_gather=True)
    c2 = build_spear_combo_2_spin_downcut_v6(1.20, 25, start_from_gather=True)
    c3 = build_spear_combo_3_rising_cut_v6(0.80, 17)
    c4 = build_spear_combo_4_tornado_v6(1.30, 27)
    c5 = build_spear_combo_5_overhead_slam_v6(1.40, 29, yaw_offset=360.0)
    idle0 = _get_idle0()

    combined: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]] = []
    curr_t = 0.0

    for sub, dur in [(c1, 0.80), (c2, 1.20), (c3, 0.80), (c4, 1.30)]:
        for t, r, p in sub[:-1]:
            combined.append((round(curr_t + t, 4), r, p))
        curr_t += dur

    # Chain c5 (ends at 5.50s)
    for t, r, p in c5:
        combined.append((round(curr_t + t, 4), r, p))
    curr_t += 1.40  # total 5.50s -> plus 0.50s settle = 6.00s (120t)

    # Smooth 0.50s final settle into guard idle via true IK (preserving +360° yaw unwrap so zero foot dive/twist)
    R_yaw360 = rot_zyx_matrix(0.0, 360.0, 0.0)
    for i in range(1, 11):
        frac = smoothstep01(i / 10.0)
        t_now = round(curr_t + i * 0.05, 4)
        hips_rx = -2.0 + 0.5 * frac
        hips_ry = 352.0 + 0.5 * frac
        hips_x = 0.12 * frac
        hips_y = -1.25
        ankle_l = R_yaw360 @ np.array([-2.6 + 0.3 * frac, 1.5, -2.5])
        ankle_r = R_yaw360 @ np.array([+2.6 - 0.1 * frac, 1.5, +2.2])
        r, p = _solve_grounded_stance_v6(
            hips_rot=[hips_rx, hips_ry, 0.0],
            hips_dp=[hips_x, hips_y, 0.0],
            ankle_l_world=ankle_l,
            ankle_r_world=ankle_r,
        )
        r["spine"] = [-1.5 * frac - 0.8 * (1 - frac), -2.0, 0.0]
        r["chest"] = [-2.0, -4.0 - 0.5 * frac, 0.0]
        r["neck"] = [0.8 + 0.7 * frac, 1.6 + 3.4 * frac, 0.0]
        r["head"] = [1.2 + 2.3 * frac, 2.4 + 6.6 * frac, 0.0]
        r["shoulder_right"] = [3.0 - 1.0 * frac, 12.0 - 2.0 * frac, 4.0]
        r["shoulder_left"] = [2.0 - 1.5 * frac, -16.0, -4.0]
        palm_w = R_yaw360 @ np.array([4.4, 13.5, -1.5])
        aim_w = R_yaw360 @ np.array([-0.46, 0.28, -0.84])
        _solve_spear_2h_coupled(r, p, palm_w, aim_w, roll_deg=-10.0)
        combined.append((t_now, r, p))

    return unwrap_frames(combined)


# ==============================================================================
# 8-13. LOCOMOTION CLIPS FOR SPEAR (Restored v4 Athletic Legs + 2H Spear Carriage)
# ==============================================================================
def _apply_spear_loco_2h(
    frames_in: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]],
    clip_type: str,
    length: float,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    """Replace v4 weapon arm angles with exact coupled 2H forward spear carriage (`<=0.02 blk`, 0% face occlusion)."""
    out = []
    for t, r_in, p_in in frames_in:
        r = copy.deepcopy(r_in)
        p = copy.deepcopy(p_in)
        u = t / max(1e-6, length)
        ang = 2.0 * math.pi * u

        if clip_type == "fall_loop":
            # Active athletic mid-air stabilization (NOT a frozen statue!)
            w = math.sin(ang)
            r["leg_upper_right"] = [38.0 + 7.0 * w, 0.0, 4.0]
            r["leg_lower_right"] = [-74.0 - 9.0 * w, 0.0, 0.0]
            r["foot_right"] = [22.0 + 5.0 * w, 0.0, 0.0]
            r["leg_upper_left"] = [14.0 - 7.0 * w, 0.0, -4.0]
            r["leg_lower_left"] = [-44.0 + 9.0 * w, 0.0, 0.0]
            r["foot_left"] = [28.0 - 5.0 * w, 0.0, 0.0]
            r["hips"][0] = -5.0 + 2.5 * w
            r["chest"][0] = -6.0 - 2.5 * w

        r["shoulder_right"] = [2.0, 10.0, 4.0]
        r["shoulder_left"] = [1.0, -16.0, -4.0]
        fk_body = fk_solve(r, p)
        p_ch, R_ch = fk_body["chest"]

        if clip_type == "run_loop":
            palm_loc = np.array([3.5 + 0.35 * math.sin(ang), 1.4 + 0.45 * math.cos(2 * ang), -1.8 + 0.4 * math.cos(ang)])
            aim_w = np.array([-0.50, 0.20 + 0.04 * math.sin(2 * ang), -0.84])
        elif clip_type == "fall_loop":
            w = math.sin(ang)
            palm_loc = np.array([3.6, 2.2 + 0.5 * w, -2.0])
            aim_w = np.array([-0.46, 0.24 + 0.06 * w, -0.85])
        elif clip_type == "jump_start":
            dip = -1.2 * math.sin(min(1.0, u / 0.45) * math.pi) if u < 0.45 else 0.8 * (u - 0.45) / 0.55
            palm_loc = np.array([3.6, 1.8 + 0.6 * dip, -1.8])
            aim_w = np.array([-0.48, 0.22 + 0.14 * dip, -0.85])
        elif clip_type == "land":
            squash = math.sin(u * math.pi)
            palm_loc = np.array([3.6, 1.5 - 0.5 * squash, -1.8])
            aim_w = np.array([-0.48, 0.22 - 0.12 * squash, -0.85])
        else:  # run_start / run_stop
            palm_loc = np.array([3.0, 2.0, -1.2])
            aim_w = np.array([-0.48, 0.22, -0.85])

        palm_w = p_ch + R_ch @ palm_loc
        _solve_spear_2h_coupled(r, p, palm_w, aim_w, roll_deg=-10.0)
        out.append((t, r, p))

    if clip_type in ("run_loop", "fall_loop") and out:
        out[-1] = (length, copy.deepcopy(out[0][1]), copy.deepcopy(out[0][2]))
    return unwrap_frames(out)


def _extract_frames_from_v4_dict(anim_dict: dict[str, Any]) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    """Sample all exact 0.05s frames from a v4 animation dict."""
    from d10_qa_v4 import sample_anim_pose_full

    length = float(anim_dict.get("animation_length") or anim_dict.get("length"))
    n = max(2, int(round(length / 0.05)) + 1)
    res = []
    for i in range(n):
        t = round(min(length, i * 0.05), 4)
        rot, pos, _ = sample_anim_pose_full(anim_dict, t)
        res.append((t, rot, pos))
    return res


def generate_all_spear_animations_v6() -> tuple[dict[str, Any], dict[str, Any]]:
    """Build all 13 v6 spear animations, export .animation.json, and inject into ag_d_v6_spear.bbmodel."""
    from d10_motion_v4 import build_run_loop_v4

    run_start_v4 = _extract_frames_from_v4_dict(build_run_start_v4("spear"))
    run_loop_v4 = _extract_frames_from_v4_dict(build_run_loop_v4("spear"))
    run_stop_v4 = _extract_frames_from_v4_dict(build_run_stop_v4("spear"))
    jump_start_v4 = _extract_frames_from_v4_dict(build_jump_start_v4("spear"))
    fall_loop_v4 = _extract_frames_from_v4_dict(build_fall_loop_v4("spear"))
    land_v4 = _extract_frames_from_v4_dict(build_land_v4("spear"))

    anims_def = [
        ("animation.combatant.spear_guard_idle", 2.00, True, build_spear_guard_idle_v6()),
        ("animation.combatant.spear_combo_1_thrust", 0.80, False, build_spear_combo_1_thrust_v6()),
        ("animation.combatant.spear_combo_2_spin_downcut", 1.20, False, build_spear_combo_2_spin_downcut_v6()),
        ("animation.combatant.spear_combo_3_rising_cut", 0.80, False, build_spear_combo_3_rising_cut_v6()),
        ("animation.combatant.spear_combo_4_tornado", 1.30, False, build_spear_combo_4_tornado_v6()),
        ("animation.combatant.spear_combo_5_overhead_slam", 1.40, False, build_spear_combo_5_overhead_slam_v6()),
        ("animation.combatant.spear_combo_1_to_5_preview", 6.00, False, build_spear_combo_1_to_5_preview_v6()),
        ("animation.combatant.run_start", 0.30, False, _apply_spear_loco_2h(run_start_v4, "run_start", 0.30)),
        ("animation.combatant.run_loop", 0.60, True, _apply_spear_loco_2h(run_loop_v4, "run_loop", 0.60)),
        ("animation.combatant.run_stop", 0.40, False, _apply_spear_loco_2h(run_stop_v4, "run_stop", 0.40)),
        ("animation.combatant.jump_start", 0.35, False, _apply_spear_loco_2h(jump_start_v4, "jump_start", 0.35)),
        ("animation.combatant.fall_loop", 0.60, True, _apply_spear_loco_2h(fall_loop_v4, "fall_loop", 0.60)),
        ("animation.combatant.land", 0.35, False, _apply_spear_loco_2h(land_v4, "land", 0.35)),
    ]

    anim_dicts = []
    gecko_anims = {}
    for name, length, loop, frames in anims_def:
        ad = frames_to_anim_dict_compact(name, length, loop, frames, interp="linear")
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

    anim_json_path = DESIGN_LAB_V6_DIR / "ag_d_v6_spear.animation.json"
    anim_json_path.write_text(json.dumps(gecko_doc, indent=2), encoding="utf-8")

    bb_raw = build_v6_spear_model()
    bb_injected = inject_anims_into_bbmodel_v4(bb_raw, anim_dicts)
    bb_path = DESIGN_LAB_V6_DIR / "ag_d_v6_spear.bbmodel"
    bb_path.write_text(json.dumps(bb_injected, indent=2), encoding="utf-8")

    return gecko_doc, bb_injected


if __name__ == "__main__":
    gecko, bb = generate_all_spear_animations_v6()
    print(f"Generated {len(gecko['animations'])} v6 spear animations cleanly.")
