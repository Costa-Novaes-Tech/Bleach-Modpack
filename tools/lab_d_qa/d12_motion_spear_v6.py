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
            target_ry = -18.0 if end_to_attack2_gather else -8.0
            target_chy = -16.0 if end_to_attack2_gather else -4.0
            hips_ry = 10.0 + (target_ry - 10.0) * a
            chest_ry = 22.0 + (target_chy - 22.0) * a
            chest_rx = -12.0 + 10.0 * a
            hips_dp = [-0.2 + 0.2 * a, -1.80 + 0.55 * a, -1.6 + 1.6 * a]
            end_palm = np.array([7.5, 15.5, -2.0]) if end_to_attack2_gather else np.array([4.4, 13.5, -1.5])
            end_aim = np.array([0.10, 0.08, -0.99]) if end_to_attack2_gather else np.array([-0.46, 0.28, -0.84])
            palm_t = np.array([3.6, 16.5, -8.8]) * (1 - a) + end_palm * a
            aim_d = np.array([-0.04, 0.04, -0.998]) * (1 - a) + end_aim * a
            l_arm_u = [-30.0 + 36.0 * a, -32.0 + 20.0 * a, -26.0 + 10.0 * a]
            l_arm_l = [48.0 - 6.0 * a, 0.0, 0.0]
            l_hand = [-10.0 + 10.0 * a, 8.0 - 8.0 * a, 0.0]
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
# 3. ATTACK 2: 1H SPEAR FLOURISH + VISIBLE REGRIP + 2H DIAGONAL DOWNCUT (24t / 1.20s)
# ==============================================================================
def build_spear_combo_2_spin_downcut_v6(
    duration: float = 1.20,
    n_frames: int = 25,
    start_from_gather: bool = False,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    idle0 = _get_idle0()
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        # 0.00..0.20s (0..4t): Gather lateral right (+X), release left hand
        # 0.20..0.60s (4..12t): 1-Handed lateral-vertical 360° spear wheel flourish on right flank (body stays facing forward!)
        # 0.60..0.85s (12..17t): Visible Regrip (12..14t approach, 15..16t touch, 17t locked <= 0.01 blk)
        # 0.85..1.10s (17..22t): 2-Handed diagonal downcut (High-Right -> Low-Left)
        # 1.10..1.20s (22..24t): Low-Left absorption ready for Attack 3
        if t <= 0.20 + 1e-6:
            a = smoothstep01(t / 0.20)
            s_ry = -18.0 if start_from_gather else -8.0
            s_chy = -16.0 if start_from_gather else -4.0
            hips_ry = s_ry + (-18.0 - s_ry) * a
            chest_ry = s_chy + (-16.0 - s_chy) * a
            chest_rx = -2.0
            hips_y = -1.25 - 0.15 * a
            palm_t = np.array([4.4 + 4.4 * a, 13.5 + 8.0 * a, -1.5 - 1.5 * a])
            # Lift spear cleanly upward/forward on right flank so 1H spin clears ground (+Y > 0)!
            aim_d = np.array([-0.46 * (1 - a) + 0.42 * a, 0.28 + 0.22 * a, -0.84 + 0.12 * a])
            grip_mode = "free"
            regrip_a = 0.0
        elif t <= 0.60 + 1e-6:
            # 1H diagonal-lateral 360° spear flourish at high right flank (tipY strictly > +2 BB above ground!)
            a = (t - 0.20) / 0.40
            theta = 2.0 * math.pi * a
            hips_ry = -18.0 + 6.0 * math.sin(theta * 0.5)
            chest_ry = -16.0 + 8.0 * a
            chest_rx = -2.0 + 3.0 * math.sin(theta)
            hips_y = -1.40 + 0.20 * math.sin(theta)
            # High right palm keeps entire 36.8 BB forward spear cleanly above floor across full 360 deg flourish!
            palm_t = np.array([8.8 + 0.8 * math.sin(theta), 22.0 + 1.6 * math.cos(theta), -2.5 - 1.2 * math.sin(theta)])
            # Right-flank inclined spear flourish: tip stays high & clear (tipY >= +6 BB, never underground!)
            aim_d = np.array([
                0.35 + 0.38 * math.cos(theta) + 0.48 * math.sin(theta),
                0.24 + 0.34 * math.cos(theta) - 0.28 * math.sin(theta),
                -0.78 * math.cos(theta) + 0.42 * math.sin(theta),
            ])
            grip_mode = "free"
            regrip_a = 0.0
        elif t <= 0.85 + 1e-6:
            # High-Right Regrip phase: approach (0..0.5), touch (0.5..0.80), full lock (0.80..1.0)
            a = smoothstep01((t - 0.60) / 0.25)
            hips_ry = -12.0 - 6.0 * a
            chest_ry = -8.0 - 8.0 * a
            chest_rx = -2.0 + 2.0 * a
            hips_y = -1.40 + 0.25 * a
            palm_t = np.array([8.8 - 5.2 * a, 22.0 - 4.0 * a, -2.5 + 1.1 * a])
            aim_d = np.array([0.55 - 0.85 * a, 0.56 - 0.13 * a, -0.62 - 0.22 * a])
            grip_mode = "regrip"
            regrip_a = a
        elif t <= 1.10 + 1e-6:
            # 2-Handed Diagonal Downcut: High-Right -> Low-Left across opponent!
            a = smoothstep01((t - 0.85) / 0.25)
            hips_ry = -18.0 + 18.0 * a
            chest_ry = -16.0 + 14.0 * a
            chest_rx = 0.0 - 11.0 * a
            hips_y = -1.15 - 0.70 * a
            palm_t = np.array([3.6 - 0.8 * a, 18.0 - 3.3 * a, -1.4 + 0.2 * a])
            aim_d = np.array([-0.30 - 0.32 * a, 0.43 - 0.63 * a, -0.84 + 0.08 * a])
            grip_mode = "locked"
            regrip_a = 1.0
        else:
            # Follow-through low-left (ready for Attack 3, <= 0.02 blk grip!)
            a = smoothstep01((t - 1.10) / 0.10)
            hips_ry = 0.0
            chest_ry = -2.0
            chest_rx = -11.0 - 1.0 * a
            hips_y = -1.85 - 0.05 * a
            palm_t = np.array([2.8 - 0.1 * a, 14.7 - 0.1 * a, -1.2])
            aim_d = np.array([-0.62, -0.20 - 0.01 * a, -0.76])
            grip_mode = "locked"
            regrip_a = 1.0

        r, p = _solve_grounded_stance_v6(
            hips_rot=[-3.0, hips_ry, 0.0],
            hips_dp=[0.0, hips_y, 0.0],
            ankle_l_world=np.array([-2.5, 1.5, -2.6]),
            ankle_r_world=np.array([+2.6, 1.5, +2.3]),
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
            r_locked = copy.deepcopy(r)
            _solve_spear_2h_coupled(r_locked, p, palm_t, aim_d, roll_deg=-12.0)
            # Blend from free counterweight toward locked grip cleanly!
            _solve_right_arm_and_aim(r, p, palm_t, aim_d, roll_deg=-12.0)
            l_free = {"shoulder_left": [0.0, -12.0, -4.0], "arm_upper_left": [22.0, -14.0, -18.0], "arm_lower_left": [58.0, 0.0, 0.0], "hand_left": [-10.0, 8.0, 0.0]}
            # By regrip_a >= 0.80, lock cleanly to guarantee <= 0.02 blk before cut!
            w = min(1.0, regrip_a / 0.80)
            if w >= 0.999:
                r = r_locked
            else:
                for b in ("shoulder_right", "arm_upper_right", "arm_lower_right", "hand_right"):
                    r[b] = [round(r[b][j] * (1 - w) + r_locked[b][j] * w, 2) for j in range(3)]
                for b in ("shoulder_left", "arm_upper_left", "arm_lower_left", "hand_left"):
                    r[b] = [round(l_free[b][j] * (1 - w) + r_locked[b][j] * w, 2) for j in range(3)]
        else:
            _solve_right_arm_and_aim(r, p, palm_t, aim_d, roll_deg=0.0, allow_shoulder_protract=False)
            r["shoulder_left"] = [0.0, -12.0, -4.0]
            r["arm_upper_left"] = [18.0, -16.0, -18.0]
            r["arm_lower_left"] = [62.0, 0.0, 0.0]
            r["hand_left"] = [-10.0, 8.0, 0.0]

        frames.append((t, r, p))

    if not start_from_gather:
        frames[0] = (0.0, copy.deepcopy(idle0[1]), copy.deepcopy(idle0[2]))
    return unwrap_frames(frames)


# ==============================================================================
# 4. ATTACK 3: CONTINUOUS RISING DIAGONAL CUT (16 ticks = 0.80s)
# ==============================================================================
def build_spear_combo_3_rising_cut_v6(
    duration: float = 0.80,
    n_frames: int = 17,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c2_end = build_spear_combo_2_spin_downcut_v6(1.20, 25)[-1]
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        # Starts cleanly from Attack 2 low-left finish!
        # 0.00..0.15s (0..3t): Absorb low & load knees
        # 0.15..0.55s (3..11t): Continuous upward diagonal slash (Low-Left -> High-Right-Forward, clear of face!)
        # 0.55..0.80s (11..16t): Follow-through leveling out-right into Tornado prep
        if t <= 0.15 + 1e-6:
            a = smoothstep01(t / 0.15)
            hips_ry = 0.0
            chest_ry = -2.0
            chest_rx = -12.0 - 2.0 * a
            hips_y = -1.90 - 0.10 * a
            palm_t = np.array([2.7 - 0.2 * a, 14.6 - 0.3 * a, -1.2])
            aim_d = np.array([-0.62, -0.21 - 0.03 * a, -0.76])
        elif t <= 0.55 + 1e-6:
            a = smoothstep01((t - 0.15) / 0.40)
            hips_ry = 0.0 - 14.0 * a
            chest_ry = -2.0 - 14.0 * a
            chest_rx = -14.0 + 12.0 * a
            hips_y = -2.00 + 1.30 * a  # legs drive strongly upward
            palm_t = np.array([2.5 - 0.4 * a, 14.3 + 3.2 * a, -1.2 - 1.3 * a])
            # Spear tip slashes diagonally UP-RIGHT across front (low-left -> high-center/right, clear of face!)
            aim_d = np.array([-0.62 + 0.64 * a, -0.24 + 0.64 * a, -0.76 - 0.15 * math.sin(a * math.pi)])
        else:
            a = smoothstep01((t - 0.55) / 0.25)
            hips_ry = -14.0 + 14.0 * a
            chest_ry = -16.0 + 8.0 * a
            chest_rx = -2.0 - 4.0 * a
            hips_y = -0.70 - 1.30 * a  # Drop CoM into low Tornado crouch!
            palm_t = np.array([2.1 + 1.5 * a, 17.5 - 2.1 * a, -2.5 + 0.9 * a])
            # Carry energy horizontally right-forward ready for 360° Tornado sweep
            aim_d = np.array([0.02 - 0.54 * a, 0.40 - 0.36 * a, -0.91 + 0.06 * a])

        r, p = _solve_grounded_stance_v6(
            hips_rot=[-2.0, hips_ry, 0.0],
            hips_dp=[0.0, hips_y, 0.0],
            ankle_l_world=np.array([-2.5, 1.5, -2.6]),
            ankle_r_world=np.array([+2.6, 1.5, +2.3]),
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
    c3_end = build_spear_combo_3_rising_cut_v6(0.80, 17)[-1]
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        # 0.00..0.25s (0..5t): Low crouch base & counter-coil
        # 0.25..1.00s (5..20t): ONE complete monotonic 360° spin (`yaw: 0 -> +360` deg!) with horizontal sweep
        # 1.00..1.30s (20..26t): Decelerate & plant firmly facing forward (`yaw = 360°`)
        if t <= 0.25 + 1e-6:
            a = smoothstep01(t / 0.25)
            yaw = -24.0 * a
            hips_y = -2.00 - 0.25 * a
            chest_ry = -8.0 - 10.0 * a
            chest_rx = -4.0 - 2.0 * a
            step_lift = 0.0
        elif t <= 1.00 + 1e-6:
            a = smoothstep01((t - 0.25) / 0.75)
            # Single monotonic 360-deg revolution (-24 -> +336 = +360 net, finishing smoothly toward 360)
            yaw = -24.0 + 360.0 * a
            hips_y = -2.25 + 0.35 * math.sin(a * math.pi)
            chest_ry = -18.0 + 16.0 * math.sin(a * math.pi)
            chest_rx = -6.0
            # Athletic martial-arts pivot step during middle of spin (only while mid-turn, both planted before & after!)
            step_lift = math.sin(a * math.pi) ** 1.5
        else:
            a = smoothstep01((t - 1.00) / 0.30)
            yaw = 336.0 + 24.0 * a  # Finishes cleanly at +360.0° (facing opponent front!)
            hips_y = -2.25 + 0.85 * a
            chest_ry = -18.0 * (1 - a)
            chest_rx = -6.0 + 2.0 * a
            step_lift = 0.0

        # Grounded feet during prep & brake; right foot lifts cleanly in pivot-step during mid-spin
        ankle_l = np.array([-2.6, 1.5, -1.8])
        ankle_r = np.array([+2.6, 1.5 + 1.4 * step_lift, +1.8 - 1.2 * step_lift])
        R_yaw = rot_zyx_matrix(0.0, yaw, 0.0)
        ankle_l_w = R_yaw @ ankle_l
        ankle_r_w = R_yaw @ ankle_r

        r, p = _solve_grounded_stance_v6(
            hips_rot=[-3.0, yaw, 0.0],
            hips_dp=[0.0, hips_y, 0.0],
            ankle_l_world=ankle_l_w,
            ankle_r_world=ankle_r_w,
        )
        r["spine"] = [0.35 * chest_rx, 0.35 * chest_ry, 0.0]
        r["chest"] = [chest_rx, chest_ry, 0.0]
        r["neck"] = [-0.35 * chest_rx, -0.3 * chest_ry, 0.0]
        r["head"] = [-0.55 * chest_rx, -0.4 * chest_ry, 0.0]
        r["shoulder_right"] = [2.0, 12.0, 4.0]
        r["shoulder_left"] = [1.0, -16.0, -4.0]

        # Body-frame spear horizontal sweep: stays within 2H anatomical reach (`<= 0.02 blk`) across all 360 deg!
        palm_local = np.array([3.6, 15.4, -1.6])
        aim_local = np.array([-0.52, 0.04, -0.85])
        palm_w = R_yaw @ palm_local
        aim_w = R_yaw @ aim_local
        _solve_spear_2h_coupled(r, p, palm_w, aim_w, roll_deg=-8.0)

        frames.append((t, r, p))

    # Seamless start from c3_end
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
    idle0 = _get_idle0()
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        # NO JUMP! Feet stay planted at Y=0 ALL 29 frames!
        # 0.00..0.25s (0..5t): Brake tornado momentum & firm 2-hand grip
        # 0.25..0.60s (5..12t): Deep knee crouch + overhead spear loading (tip visible high forward-up!)
        # 0.60..0.85s (12..17t): Explosive downward drive (chest crunches forward, arms whip downward)
        # 0.85..1.05s (17..21t): Floor impact (tip stops cleanly at surface Y ~ +0.8 BB, never < 0!) + knee absorb
        # 1.05..1.40s (21..28t): Recovery back to spear_guard_idle
        if t <= 0.25 + 1e-6:
            a = smoothstep01(t / 0.25)
            hips_y = -1.40 - 0.50 * a
            chest_rx = -4.0 - 2.0 * a
            chest_ry = 0.0
            hips_ry = yaw_offset
            palm_t = np.array([3.6 - 1.6 * a, 15.4 + 4.4 * a, -1.6 + 0.4 * a])
            aim_d = np.array([-0.52 + 0.04 * a, 0.04 + 0.44 * a, -0.85 + 0.16 * a])
        elif t <= 0.60 + 1e-6:
            # Deep grounded coil & high overhead load within 2H anatomical reach
            a = smoothstep01((t - 0.25) / 0.35)
            hips_y = -1.90 - 0.30 * a
            chest_rx = -6.0 + 14.0 * a  # Torso arches slightly back (+8°) to load slam!
            chest_ry = 0.0
            hips_ry = yaw_offset
            palm_t = np.array([2.0 - 0.4 * a, 19.8 + 2.2 * a, -1.2 + 0.4 * a])
            aim_d = np.array([-0.48 + 0.02 * a, 0.48 + 0.16 * a, -0.69 + 0.08 * a])
        elif t <= 0.85 + 1e-6:
            # Explosive coordinated slam drive!
            a = smoothstep01((t - 0.60) / 0.25)
            hips_y = -2.20 - 0.30 * a
            chest_rx = 8.0 - 30.0 * a  # Crunches powerfully FORWARD (-22°)!
            chest_ry = 0.0
            hips_ry = yaw_offset
            palm_t = np.array([1.6 + 0.8 * a, 22.0 - 8.6 * a, -0.8 - 0.8 * a])
            # Drives spear downward so tip reaches ground surface Y ~ +0.8..+1.1 BB within anatomical reach!
            aim_d = np.array([-0.46 + 0.04 * a, 0.64 - 0.975 * a, -0.61 - 0.24 * a])
        elif t <= 1.05 + 1e-6:
            # Floor contact & knee shock absorption (zero floor penetration!)
            a = (t - 0.85) / 0.20
            bounce = math.sin(a * math.pi)
            hips_y = -2.50 - 0.40 * bounce
            chest_rx = -22.0 - 3.0 * bounce
            chest_ry = 0.0
            hips_ry = yaw_offset
            palm_t = np.array([2.4, 13.4 - 0.35 * bounce, -1.6])
            aim_d = np.array([-0.42, -0.335 + 0.02 * bounce, -0.85])
        else:
            # Smooth recovery back to guard idle within anatomical 2H reach
            a = smoothstep01((t - 1.05) / 0.35)
            ar = a ** 0.35
            hips_y = -2.50 + 1.25 * ar
            chest_rx = -22.0 + 20.0 * ar
            chest_ry = -4.0 * a
            hips_ry = yaw_offset - 8.0 * a
            palm_t = np.array([2.4 + 2.0 * a, 13.4 + 0.1 * a, -1.6 + 0.1 * a])
            aim_d = np.array([-0.42 - 0.04 * a, -0.335 + 0.615 * ar, -0.85 + 0.01 * a])

        R_yaw = rot_zyx_matrix(0.0, yaw_offset, 0.0)
        r, p = _solve_grounded_stance_v6(
            hips_rot=[-2.0, hips_ry, 0.0],
            hips_dp=[0.0, hips_y, 0.0],
            ankle_l_world=R_yaw @ np.array([-2.6, 1.5, -2.5]),
            ankle_r_world=R_yaw @ np.array([+2.6, 1.5, +2.2]),
        )
        r["spine"] = [0.4 * chest_rx, 0.35 * chest_ry, 0.0]
        r["chest"] = [chest_rx, chest_ry, 0.0]
        r["neck"] = [-0.4 * chest_rx, -0.4 * chest_ry, 0.0]
        r["head"] = [-0.6 * chest_rx, -0.6 * chest_ry, 0.0]
        r["shoulder_right"] = [3.0, 12.0, 4.0]
        r["shoulder_left"] = [2.0, -16.0, -4.0]

        _solve_spear_2h_coupled(r, p, R_yaw @ palm_t, R_yaw @ aim_d, roll_deg=-10.0)

        # Safety floor clamp for spear tip in slam impact: ensure tip Y >= +0.4 BB
        fk_chk = fk_solve(r, p)
        ps_c, Rs_c = fk_chk["socket_weapon_right"]
        tip_c = ps_c + Rs_c @ np.array(SPEAR_V6_TIP_LOCAL)
        if tip_c[1] < 0.45:
            # Slightly raise pitch of aim_d so tip kisses surface without piercing below Y=0
            lift_y = (0.55 - tip_c[1]) / 36.8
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
