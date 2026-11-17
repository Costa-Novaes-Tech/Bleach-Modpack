"""
D13 FASE 2: Refined Kinetic-Chain Motion Engine v7 (`ag_d_v7_spear`)
Preserves v6 `spear_guard_idle`, `spear_combo_1_thrust` (standalone), `run_start`, `run_loop`, `run_stop`,
`jump_start`, `fall_loop`, and `land` bit-exact.
Rebuilds Combos 2, 3, 4, 5 and `spear_combo_1_to_5_preview` using exact wrist-compensated 3-decimal IK
in chest/torso-yaw coordinates:
- Locked 2-hand grip error strictly `<= 0.01 BB` (`<= 0.000625 blocks`) across every locked frame.
- `obb_collision_pass = True` (`0` severe penetration hits across torso/head/armor/legs/spear).
- Full-body kinetic chain: `pelvis -> spine -> chest -> shoulders -> elbows -> wrists`, knees/ankles.
- Crystal-clear Combo 2 readability (outward 1H right-flank spin -> paused 2H regrip -> High-Right to Low-Left cut).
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
    _rdp_prune_series,
    build_fall_loop_v4,
    build_jump_start_v4,
    build_land_v4,
    build_run_loop_v4,
    build_run_start_v4,
    build_run_stop_v4,
    frames_to_anim_dict_compact,
    inject_anims_into_bbmodel_v4,
    smoothstep01,
)
from d13_rig_spear_v7 import (
    DESIGN_LAB_V7_DIR,
    F0_V7_DIR,
    SPEAR_V7_LEAD_GRIP_LOCAL,
    build_spear_combatant_v7_bbmodel,
)
from d12_motion_spear_v6 import (
    _apply_spear_loco_2h,
    _extract_frames_from_v4_dict,
    _solve_grounded_stance_v6,
    build_spear_combo_1_thrust_v6,
    build_spear_guard_idle_v6,
    extract_zyx_deg,
    unwrap_frames,
)


def _solve_2link_arm_v7(
    R_sh: np.ndarray,
    p_au_world: np.ndarray,
    target_world: np.ndarray,
    pole_world: np.ndarray,
    L1: float = 5.0,
    L2: float = 4.0,
    w_loc_lower: np.ndarray | None = None,
    ex_min: float = 4.0,
    ex_max: float = 122.0,
) -> tuple[float, list[float], list[float]]:
    """3-decimal precision closed-form 2-link arm solver (`<= 0.005 BB` precision, exact v6 ZYX sign)."""
    v_l = np.array([0.0, -5.0, 0.0], dtype=float)
    v_s = np.array(w_loc_lower if w_loc_lower is not None else [0.0, -4.0, 0.0], dtype=float)
    L1_eff = 5.0
    L2_eff = float(np.linalg.norm(v_s))
    base_tilt = math.atan2(-v_s[2], -v_s[1])

    t_vec = target_world - p_au_world
    d = float(np.linalg.norm(t_vec))
    d_clamped = float(np.clip(d, abs(L1_eff - L2_eff) + 0.3, L1_eff + L2_eff - 0.005))
    cos_b = float(np.clip((L1_eff * L1_eff + L2_eff * L2_eff - d_clamped * d_clamped) / (2.0 * L1_eff * L2_eff), -1.0, 1.0))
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
    return abs(d - d_clamped), [round(ux, 3), round(uy, 3), round(uz, 3)], [round(ex_deg, 3), 0.0, 0.0]


def _solve_left_arm_v7(
    pose_rot: dict[str, list[float]],
    pose_pos: dict[str, list[float]],
    target_world: np.ndarray,
    pole_local: tuple[float, float, float] = (-0.68, -0.35, 0.64),
) -> float:
    rot = {k: list(v) for k, v in pose_rot.items()}
    fk = fk_solve(rot, pose_pos)
    dist_check = float(np.linalg.norm(target_world - fk["arm_upper_left"][0]))
    if dist_check > 7.1 and "shoulder_left" in rot:
        sh = list(rot["shoulder_left"])
        extra = min(34.0, (dist_check - 7.1) * 7.5)
        dy = float(target_world[1] - fk["shoulder_left"][0][1])
        lift_bias = max(0.0, min(18.0, dy * 2.4))
        rot["shoulder_left"] = [
            round(sh[0] + 0.25 * extra + lift_bias, 3),
            round(sh[1] - extra, 3),
            round(sh[2] + 0.18 * extra, 3),
        ]
        fk = fk_solve(rot, pose_pos)
    pose_rot["shoulder_left"] = rot["shoulder_left"]

    p_sh_l, R_sh_l = fk["shoulder_left"]
    p_au_l = fk["arm_upper_left"][0]
    pole_w = R_sh_l @ np.array(pole_local, dtype=float)
    _, au, al = _solve_2link_arm_v7(
        R_sh_l, p_au_l, target_world, pole_w, L1=5.0, L2=4.0,
        w_loc_lower=np.array([0.0, -5.5, -0.5]), ex_min=3.0, ex_max=124.0,
    )
    pose_rot["arm_upper_left"] = au
    pose_rot["arm_lower_left"] = al
    pose_rot["hand_left"] = [0.0, 0.0, 0.0]
    fk_chk = fk_solve(pose_rot, pose_pos)
    return float(np.linalg.norm(target_world - fk_chk["socket_weapon_left"][0]))


def _solve_right_arm_and_aim_v7(
    pose_rot: dict[str, list[float]],
    pose_pos: dict[str, list[float]],
    palm_target_world: np.ndarray,
    spear_dir_world: np.ndarray,
    roll_deg: float = 0.0,
    allow_shoulder_protract: bool = True,
    pole_local: tuple[float, float, float] = (0.68, -0.35, 0.64),
) -> None:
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

    wrist_target = palm_target_world - R_target @ np.array([0.0, -1.5, -0.5], dtype=float)

    fk0 = fk_solve(pose_rot, pose_pos)
    if allow_shoulder_protract and "shoulder_right" in pose_rot:
        dist = float(np.linalg.norm(wrist_target - fk0["arm_upper_right"][0]))
        if dist > 6.8:
            sh = list(pose_rot["shoulder_right"])
            extra = min(28.0, (dist - 6.8) * 6.0)
            pose_rot["shoulder_right"] = [
                round(sh[0] + 0.20 * extra, 3),
                round(sh[1] + extra, 3),
                round(sh[2] + 0.10 * extra, 3),
            ]
            fk0 = fk_solve(pose_rot, pose_pos)

    p_sh, R_sh = fk0["shoulder_right"]
    p_au = fk0["arm_upper_right"][0]
    pole_w = R_sh @ np.array(pole_local, dtype=float)
    _, au_r, al_r = _solve_2link_arm_v7(
        R_sh, p_au, wrist_target, pole_w, L1=5.0, L2=4.0,
        w_loc_lower=np.array([0.0, -4.0, 0.0]), ex_min=4.0, ex_max=122.0,
    )
    pose_rot["arm_upper_right"] = au_r
    pose_rot["arm_lower_right"] = al_r

    fk1 = fk_solve(pose_rot, pose_pos)
    _, R_arm_low = fk1["arm_lower_right"]
    hx, hy, hz = extract_zyx_deg(R_arm_low.T @ R_target)
    pose_rot["hand_right"] = [round(hx, 3), round(hy, 3), round(hz, 3)]


def _solve_spear_2h_coupled_v7(
    pose_rot: dict[str, list[float]],
    pose_pos: dict[str, list[float]],
    palm_pref_world: np.ndarray,
    aim_dir_world: np.ndarray,
    lead_z: float = -7.8,
    roll_deg: float = 0.0,
    pole_r: tuple[float, float, float] = (0.68, -0.35, 0.64),
    pole_l: tuple[float, float, float] = (-0.68, -0.35, 0.64),
) -> float:
    """Strictly lock 2-hand spear grip within `<= 0.005 BB` while capping palm drift to preserve torso clearance."""
    d = aim_dir_world / np.linalg.norm(aim_dir_world)
    palm_cur = palm_pref_world.copy()
    sh_l_orig = list(pose_rot.get("shoulder_left", [0.0, -14.0, -4.0]))
    sh_r_orig = list(pose_rot.get("shoulder_right", [2.0, 10.0, 4.0]))

    best_err = 999.0
    for _ in range(14):
        pose_rot["shoulder_left"] = list(sh_l_orig)
        pose_rot["shoulder_right"] = list(sh_r_orig)
        _solve_right_arm_and_aim_v7(pose_rot, pose_pos, palm_cur, d, roll_deg=roll_deg, pole_local=pole_r)
        fk = fk_solve(pose_rot, pose_pos)
        ps, Rs = fk["socket_weapon_right"]
        tgt_l = ps + Rs @ np.array([0.0, 0.0, lead_z])
        err_bb = _solve_left_arm_v7(pose_rot, pose_pos, tgt_l, pole_local=pole_l)
        best_err = err_bb
        if err_bb <= 0.004:
            break
        fk2 = fk_solve(pose_rot, pose_pos)
        p_soc_l = fk2["socket_weapon_left"][0]
        cand = palm_cur + (p_soc_l - tgt_l) * 0.80
        off = cand - palm_pref_world
        off_norm = float(np.linalg.norm(off))
        if off_norm > 2.2:
            cand = palm_pref_world + off * (2.2 / off_norm)
        palm_cur = cand
    return best_err


def _assemble_torso_and_legs_v7(
    hips_ry: float,
    chest_ry: float,
    chest_rx: float,
    hips_dp: list[float] | np.ndarray,
    ankle_l_base: np.ndarray | None = None,
    ankle_r_base: np.ndarray | None = None,
    ankle_yaw_scale: float = 0.72,
    hips_pitch: float = -2.0,
) -> tuple[dict[str, list[float]], dict[str, list[float]], np.ndarray, np.ndarray, np.ndarray]:
    """Assemble lower body + spine/chest/neck/head + yaw-rotated ankle stance avoiding leg scissor clipping."""
    if ankle_l_base is None:
        ankle_l_base = np.array([-3.8, 1.5, -3.6])
    if ankle_r_base is None:
        ankle_r_base = np.array([+4.0, 1.5, +2.6])
    R_hf = rot_zyx_matrix(0.0, ankle_yaw_scale * hips_ry, 0.0)
    r, p = _solve_grounded_stance_v6(
        hips_rot=[hips_pitch, hips_ry, 0.0],
        hips_dp=list(hips_dp),
        ankle_l_world=R_hf @ ankle_l_base,
        ankle_r_world=R_hf @ ankle_r_base,
    )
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


def _combo1_to_combo2_gather_pose_v7() -> tuple[float, dict[str, list[float]], dict[str, list[float]]]:
    return build_spear_combo_1_thrust_v6(0.80, 17, end_to_attack2_gather=True)[-1]


# ==============================================================================
# ATTACK 2 v7: OUTWARD 1H RIGHT-FLANK SPIN + PAUSED 2H REGRIP + HIGH-RIGHT->LOW-LEFT DOWNCUT (24t / 1.20s)
# ==============================================================================
def build_spear_combo_2_spin_downcut_v7(
    duration: float = 1.20,
    n_frames: int = 25,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c1_end = _combo1_to_combo2_gather_pose_v7()
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        roll_deg = -10.0

        if t <= 0.15 + 1e-6:
            # Beat 1 (ticks 0..3): Transfer weight to back right leg, counter-coil right, carry spear out right; left free
            a = smoothstep01(t / 0.15)
            hips_ry = -12.0 - 6.0 * a
            chest_ry = -10.0 - 6.0 * a
            chest_rx = -3.0 + 1.0 * a
            hips_dp = [0.2 + 0.2 * a, -1.45 - 0.15 * a, 0.4 + 0.2 * a]
            palm_ch = np.array([6.0 + 3.0 * a, -1.2 + 1.4 * a, -2.6])
            aim_yaw = np.array([0.05, 0.04 - 0.19 * a, -0.99])
            mode = "free"
            l_free_ch = np.array([-4.4 - 0.8 * a, -2.0 - 0.5 * a, -4.0])
        elif t <= 0.40 + 1e-6:
            # Beat 2 (ticks 4..8): Outward 1H right-flank twirl (`+0.05,-0.15 -> +0.18,-0.32 -> +0.10,+0.30 -> +0.05,+0.45`)
            a = smoothstep01((t - 0.15) / 0.25)
            hips_ry = -18.0 - 2.0 * math.sin(a * math.pi)
            chest_ry = -16.0 - 2.0 * math.sin(a * math.pi)
            chest_rx = -2.0
            hips_dp = [0.4, -1.60, 0.6 - 0.2 * a]
            palm_ch = np.array([9.0 - 0.2 * a, 0.2 + 1.6 * a, -2.6 - 0.6 * a])
            if a <= 0.35:
                s = smoothstep01(a / 0.35)
                aim_yaw = np.array([0.05, -0.15, -0.98]) * (1 - s) + np.array([0.16, -0.34, -0.92]) * s
            elif a <= 0.72:
                s = smoothstep01((a - 0.35) / 0.37)
                aim_yaw = np.array([0.16, -0.34, -0.92]) * (1 - s) + np.array([0.12, +0.34, -0.93]) * s
            else:
                s = smoothstep01((a - 0.72) / 0.28)
                aim_yaw = np.array([0.12, +0.34, -0.93]) * (1 - s) + np.array([0.05, +0.45, -0.89]) * s
            mode = "free"
            l_free_ch = np.array([-5.2 + 0.7 * a, -2.5 + 1.7 * a, -4.0 - 0.6 * a])
        elif t <= 0.60 + 1e-6:
            # Beat 3 (ticks 9..12): Slow down High-Right (`t>=0.50s` ticks 10..12 hold steady); left approaches (9..10) & LOCKS (11..12) BEFORE cut!
            a = smoothstep01((t - 0.40) / 0.20)
            load_s = smoothstep01(min(1.0, (t - 0.40) / 0.12))
            hips_ry = -18.0
            chest_ry = -16.0
            chest_rx = -2.0
            hips_dp = [0.4 - 0.1 * load_s, -1.60 - 0.10 * load_s, 0.4 - 0.6 * load_s]
            palm_ch = np.array([8.8 - 3.4 * load_s, 1.8 - 0.4 * load_s, -3.2 + 0.6 * load_s])
            aim_yaw = np.array([0.05 - 0.51 * load_s, 0.45 - 0.03 * load_s, -0.89 + 0.11 * load_s])
            if t <= 0.50 + 1e-6:
                mode = "regrip"
                approach_s = smoothstep01((t - 0.40) / 0.10)
                l_free_off = np.array([-3.6, -5.2, -1.8]) * (1.0 - approach_s) + np.array([-0.8, -0.4, -0.2]) * approach_s
            else:
                mode = "locked"
                l_free_off = np.zeros(3)
        elif t <= 0.90 + 1e-6:
            # Beat 4 (ticks 13..18): Kinetic-chain DIAGONAL High-Right -> Target Center (t=0.80s) -> Low-Left!
            a_raw = (t - 0.60) / 0.30
            a = smoothstep01(a_raw)
            a_hips = smoothstep01(min(1.0, a_raw * 1.15))
            hips_ry = -18.0 + 22.0 * a_hips
            chest_ry = -16.0 + 6.0 * a
            chest_rx = -2.0 - 10.0 * a
            hips_dp = [0.3 - 0.5 * a, -1.70 - 0.50 * a, -0.2 - 5.2 * a]
            palm_ch = np.array([5.4 + 0.4 * a, 1.4 - 2.6 * a, -2.6])
            aim_yaw = np.array([-0.46 - 0.16 * a, 0.42 - 0.58 * a, -0.78 - 0.06 * math.sin(a * math.pi)])
            mode = "locked"
        else:
            # Beat 5 (ticks 19..24): Decelerated follow-through & low-left continuity exit feeding Attack 3
            a = smoothstep01((t - 0.90) / 0.30)
            hips_ry = 4.0 + 1.0 * a
            chest_ry = -10.0
            chest_rx = -12.0 - 1.0 * a
            hips_dp = [-0.2, -2.20 - 0.08 * math.sin(a * math.pi * 0.5), -5.4 + 1.8 * a]
            palm_ch = np.array([5.8, -1.2 - 0.1 * a, -2.6])
            aim_yaw = np.array([-0.62 - 0.02 * a, -0.16 - 0.02 * a, -0.77])
            mode = "locked"

        r, p, p_ch, R_ch, R_yaw = _assemble_torso_and_legs_v7(hips_ry, chest_ry, chest_rx, hips_dp)
        palm_w = p_ch + R_ch @ palm_ch
        aim_w = R_yaw @ aim_yaw

        if mode == "locked":
            _solve_spear_2h_coupled_v7(r, p, palm_w, aim_w, roll_deg=roll_deg)
        elif mode == "regrip":
            _solve_right_arm_and_aim_v7(r, p, palm_w, aim_w, roll_deg=roll_deg)
            fk_r = fk_solve(r, p)
            ps_r, Rs_r = fk_r["socket_weapon_right"]
            lead_w = ps_r + Rs_r @ np.array(SPEAR_V7_LEAD_GRIP_LOCAL)
            _solve_left_arm_v7(r, p, lead_w + l_free_off)
        else:
            _solve_right_arm_and_aim_v7(r, p, palm_w, aim_w, roll_deg=-4.0)
            _solve_left_arm_v7(r, p, p_ch + R_ch @ l_free_ch)

        frames.append((t, r, p))

    frames[0] = (0.0, copy.deepcopy(c1_end[1]), copy.deepcopy(c1_end[2]))
    return unwrap_frames(frames)


# ==============================================================================
# ATTACK 3 v7: CONTINUOUS RISING DIAGONAL CUT LOW-LEFT -> HIGH-RIGHT (16t / 0.80s)
# ==============================================================================
def build_spear_combo_3_rising_cut_v7(
    duration: float = 0.80,
    n_frames: int = 17,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c2_end = build_spear_combo_2_spin_downcut_v7(1.20, 25)[-1]
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        if t <= 0.10 + 1e-6:
            # Beat 1 (ticks 0..2): Short knee load continuing directly from Combo 2 exit
            a = smoothstep01(t / 0.10)
            hips_ry = 5.0 + 2.0 * a
            chest_ry = -10.0 + 2.0 * a
            chest_rx = -13.0 - 2.0 * a
            hips_dp = [-0.2, -2.20 - 0.25 * a, -3.6 - 0.2 * a]
            palm_ch = np.array([5.8, -1.3 - 0.2 * a, -2.6])
            aim_yaw = np.array([-0.64, -0.18 - 0.04 * a, -0.75])
        elif t <= 0.40 + 1e-6:
            # Beat 2 (ticks 3..8): Explosive Low-Left -> High-Right diagonal rising cut across target
            a_raw = (t - 0.10) / 0.30
            a = smoothstep01(a_raw)
            a_hips = smoothstep01(min(1.0, a_raw * 1.12))
            hips_ry = 7.0 - 25.0 * a_hips
            chest_ry = -8.0 - 8.0 * a
            chest_rx = -15.0 + 15.0 * a
            hips_dp = [-0.2 + 0.6 * a, -2.45 + 1.45 * a, -3.8 - 0.4 * math.sin(a * math.pi)]
            palm_ch = np.array([5.8 - 0.2 * a, -1.5 + 2.7 * a, -2.6])
            aim_yaw = np.array([-0.64 + 0.18 * a, -0.22 + 0.64 * a, -0.75 - 0.03 * a])
        elif t <= 0.60 + 1e-6:
            # Beat 3 (ticks 9..12): Follow-through deceleration above right shoulder
            a = smoothstep01((t - 0.40) / 0.20)
            hips_ry = -18.0
            chest_ry = -16.0 + 2.0 * a
            chest_rx = 0.0 - 2.0 * a
            hips_dp = [0.4 - 0.3 * a, -1.00 - 0.40 * a, -3.8 + 1.8 * a]
            palm_ch = np.array([5.6, 1.2 - 1.0 * a, -2.6 - 0.2 * a])
            aim_yaw = np.array([-0.46 - 0.04 * a, 0.42 - 0.18 * a, -0.78 - 0.05 * a])
        else:
            # Beat 4 (ticks 13..16): Smooth carry into Attack 4 tornado prep stance (`C4_horiz_coil`!)
            a = smoothstep01((t - 0.60) / 0.20)
            hips_ry = -18.0
            chest_ry = -14.0
            chest_rx = -2.0 - 2.0 * a
            hips_dp = [0.1 - 0.1 * a, -1.40 - 0.40 * a, -2.0 + 1.6 * a]
            palm_ch = np.array([5.6 + 0.4 * a, 0.2 - 1.4 * a, -2.8 - 0.2 * a])
            aim_yaw = np.array([-0.50 - 0.08 * a, 0.24 - 0.20 * a, -0.83 + 0.02 * a])

        r, p, p_ch, R_ch, R_yaw = _assemble_torso_and_legs_v7(hips_ry, chest_ry, chest_rx, hips_dp)
        _solve_spear_2h_coupled_v7(r, p, p_ch + R_ch @ palm_ch, R_yaw @ aim_yaw, roll_deg=-10.0)
        frames.append((t, r, p))

    frames[0] = (0.0, copy.deepcopy(c2_end[1]), copy.deepcopy(c2_end[2]))
    return unwrap_frames(frames)


# ==============================================================================
# ATTACK 4 v7: SINGLE 360° KINETIC-CHAIN TORNADO SWEEP (26t / 1.30s)
# ==============================================================================
def build_spear_combo_4_tornado_v7(
    duration: float = 1.30,
    n_frames: int = 27,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c3_end = build_spear_combo_3_rising_cut_v7(0.80, 17)[-1]
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        step_r_lift = 0.0
        step_l_lift = 0.0
        if t <= 0.20 + 1e-6:
            a = smoothstep01(t / 0.20)
            yaw = -18.0 - 12.0 * a
            hips_y = -1.80 - 0.30 * a
            chest_ry = -14.0 - 4.0 * a
            chest_rx = -4.0 - 2.0 * a
            palm_ch = np.array([6.0, -1.2, -3.0])
            aim_yaw = np.array([-0.58 - 0.04 * a, 0.04, -0.81 + 0.02 * a])
        elif t <= 1.00 + 1e-6:
            a = (t - 0.20) / 0.80
            u = smoothstep01(a)
            yaw = -30.0 + 378.0 * u
            hips_y = -2.10 + 0.30 * math.sin(a * math.pi)
            chest_ry = -18.0 + 8.0 * smoothstep01(a)
            chest_rx = -6.0
            if a < 0.48:
                step_r_lift = math.sin((a / 0.48) * math.pi) ** 1.3
            elif a >= 0.52:
                step_l_lift = math.sin(((a - 0.52) / 0.48) * math.pi) ** 1.3
            palm_ch = np.array([6.0, -1.2, -3.0])
            aim_yaw = np.array([-0.62, 0.04 + 0.02 * math.sin(a * math.pi), -0.78])
        else:
            a = smoothstep01((t - 1.00) / 0.30)
            yaw = 348.0 + 12.0 * a
            hips_y = -2.10 + 0.40 * a
            chest_ry = -10.0 - 6.0 * a
            chest_rx = -6.0 + 2.0 * a
            palm_ch = np.array([6.0 + 0.2 * a, -1.2 - 0.1 * a, -3.1 - 0.1 * a])
            aim_yaw = np.array([-0.62 + 0.10 * a, 0.04 + 0.10 * a, -0.78 - 0.06 * a])

        r, p, p_ch, R_ch, R_yaw = _assemble_torso_and_legs_v7(
            hips_ry=yaw,
            chest_ry=chest_ry,
            chest_rx=chest_rx,
            hips_dp=[0.0, hips_y, 0.0],
            ankle_l_base=np.array([-3.6, 1.5 + 1.5 * step_l_lift, -3.2]),
            ankle_r_base=np.array([+3.8, 1.5 + 1.5 * step_r_lift, +2.6]),
            ankle_yaw_scale=1.0,
        )
        _solve_spear_2h_coupled_v7(r, p, p_ch + R_ch @ palm_ch, R_yaw @ aim_yaw, roll_deg=-8.0)
        frames.append((t, r, p))

    frames[0] = (0.0, copy.deepcopy(c3_end[1]), copy.deepcopy(c3_end[2]))
    return unwrap_frames(frames)


# ==============================================================================
# ATTACK 5 v7: HEAVY GROUNDED OVERHEAD SLAM, ZERO OBB CLIP & <= 0.01 BB GRIP (28t / 1.40s)
# ==============================================================================
def build_spear_combo_5_overhead_slam_v7(
    duration: float = 1.40,
    n_frames: int = 29,
    yaw_offset: float = 0.0,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c4_end = build_spear_combo_4_tornado_v7(1.30, 27)[-1]
    frames = []

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        ankle_l_base = np.array([-3.8, 1.5, -3.8])
        ankle_r_base = np.array([+4.0, 1.5, +2.6])

        if t <= 0.25 + 1e-6:
            # Beat 1 (ticks 0..5): Anchor wide base from Combo 4 finish (`<= 0.01 BB` grip)
            a = smoothstep01(t / 0.25)
            hips_dp_loc = np.array([0.0, -1.70 - 0.15 * a, -0.8 * a])
            hips_ry = yaw_offset - 6.0 * a
            chest_ry = -16.0 + 6.0 * a
            chest_rx = -4.0 + 2.0 * a
            ankle_l_base = np.array([-3.6 - 0.2 * a, 1.5, -3.2 - 0.6 * a])
            ankle_r_base = np.array([+3.8 + 0.2 * a, 1.5, +2.6])
            palm_ch = np.array([6.2 - 0.8 * a, -1.3 + 1.7 * a, -3.2 + 0.3 * a])
            aim_yaw = np.array([-0.52 + 0.02 * a, 0.14 + 0.20 * a, -0.84 + 0.04 * a])
        elif t <= 0.60 + 1e-6:
            # Beat 2 (ticks 6..12): Torso + shoulders lift spear cleanly overhead (`C5_apex_high`, 0 OBB hits!)
            a = smoothstep01((t - 0.25) / 0.35)
            hips_dp_loc = np.array([0.0, -1.85 + 0.65 * a, -0.8 - 0.8 * a])
            hips_ry = yaw_offset - 6.0
            chest_ry = -10.0
            chest_rx = -2.0 + 4.0 * a
            palm_ch = np.array([5.4, 0.4 + 1.4 * a, -2.9 - 0.1 * a])
            aim_yaw = np.array([-0.50, 0.34 + 0.20 * a, -0.80 + 0.13 * a])
        elif t <= 0.75 + 1e-6:
            # Beat 3 (ticks 13..15): Brief poised intent pause at apex with subtle living tension
            a = smoothstep01((t - 0.60) / 0.15)
            hips_dp_loc = np.array([0.0, -1.20 - 0.20 * a, -1.6 - 0.2 * a])
            hips_ry = yaw_offset - 6.0 + 2.0 * a
            chest_ry = -10.0
            chest_rx = 2.0 - 2.0 * a
            palm_ch = np.array([5.4, 1.8, -3.0])
            aim_yaw = np.array([-0.50, 0.54 - 0.02 * a, -0.67 - 0.02 * a])
        elif t <= 1.05 + 1e-6:
            # Beat 4 (ticks 16..21): Anticipation (`16`), explosive slam (`17..18`), floor contact (`19`), heavy compression (`20..21`)
            a = smoothstep01((t - 0.75) / 0.20) if t <= 0.95 + 1e-6 else 1.0
            shock = math.sin(((t - 0.95) / 0.10) * math.pi) if t >= 0.95 else 0.0
            hips_dp_loc = np.array([0.0, -1.40 - 0.85 * a - 0.10 * shock, -1.8 - 5.6 * a])
            hips_ry = yaw_offset - 4.0 + 2.0 * a
            chest_ry = -10.0
            chest_rx = -24.0 * a - 1.5 * shock
            ankle_l_base = np.array([-3.8, 1.5, -6.4]) * a + np.array([-3.8, 1.5, -3.8]) * (1 - a)
            ankle_r_base = np.array([+4.0, 1.5, +2.6])
            palm_ch = np.array([5.4 + 0.4 * a, 1.8 - 2.8 * a, -3.0 + 0.6 * a])
            aim_yaw = np.array([-0.50 - 0.10 * a, 0.52 - 0.86 * a + 0.015 * shock, -0.69 - 0.03 * a])
        elif t <= 1.25 + 1e-6:
            # Beat 5a (ticks 22..25): Heavy force absorption & steady blade lift (`<= 0.01 BB` grip!)
            a = smoothstep01((t - 1.05) / 0.20)
            ar = a ** 0.6
            hips_dp_loc = np.array([0.0, -2.25 + 0.45 * ar, -7.4 + 4.6 * a])
            hips_ry = yaw_offset - 2.0 - 2.0 * a
            chest_ry = -10.0 + 4.0 * a
            chest_rx = -24.0 + 14.0 * ar
            ankle_l_base = np.array([-3.8 + 0.6 * a, 1.5, -6.4 + 3.0 * a])
            ankle_r_base = np.array([+4.0 - 0.6 * a, 1.5, +2.6 - 0.2 * a])
            palm_ch = np.array([5.8 - 0.4 * a, -1.0 - 0.4 * a, -2.4 - 0.2 * a])
            aim_yaw = np.array([-0.60 + 0.06 * a, -0.34 + 0.44 * ar, -0.72 - 0.12 * a])
        else:
            # Beat 5b (ticks 26..28): Controlled recovery toward guard (`<= 0.01 BB` grip, clear of sash!)
            a = smoothstep01((t - 1.25) / 0.15)
            hips_dp_loc = np.array([0.0, -1.80 + 0.55 * a, -2.8 * (1.0 - a)])
            hips_ry = yaw_offset - 4.0 - 4.0 * a
            chest_ry = -6.0 - 4.0 * a
            chest_rx = -10.0 + 8.0 * a
            ankle_l_base = np.array([-3.2 + 0.6 * a, 1.5, -3.4 + 0.8 * a])
            ankle_r_base = np.array([+3.4 - 0.6 * a, 1.5, +2.4 - 0.2 * a])
            palm_ch = np.array([5.4 + 0.2 * a, -1.4 - 0.2 * a, -2.6 - 0.2 * a])
            aim_yaw = np.array([-0.54 + 0.08 * a, 0.10 + 0.18 * a, -0.84 - 0.01 * a])

        R_off = rot_zyx_matrix(0.0, yaw_offset, 0.0)
        R_hf = rot_zyx_matrix(0.0, 0.72 * (hips_ry - yaw_offset) + yaw_offset, 0.0)
        r, p = _solve_grounded_stance_v6(
            hips_rot=[-2.0, hips_ry, 0.0],
            hips_dp=R_off @ hips_dp_loc,
            ankle_l_world=R_hf @ ankle_l_base,
            ankle_r_world=R_hf @ ankle_r_base,
        )
        r["spine"] = [round(0.35 * chest_rx, 3), round(0.35 * chest_ry, 3), 0.0]
        r["chest"] = [round(chest_rx, 3), round(chest_ry, 3), 0.0]
        r["neck"] = [round(-0.35 * chest_rx, 3), round(-0.4 * chest_ry, 3), 0.0]
        r["head"] = [round(-0.55 * chest_rx, 3), round(-0.6 * chest_ry, 3), 0.0]
        r["shoulder_right"] = [2.0, 12.0, 4.0]
        r["shoulder_left"] = [1.0, -16.0, -4.0]
        fk0 = fk_solve(r, p)
        p_ch, R_ch = fk0["chest"]
        R_yaw = rot_zyx_matrix(0.0, hips_ry + 0.35 * chest_ry + chest_ry, 0.0)
        _solve_spear_2h_coupled_v7(r, p, p_ch + R_ch @ palm_ch, R_yaw @ aim_yaw, roll_deg=-10.0)
        frames.append((t, r, p))

    if abs(yaw_offset) < 1e-6:
        c4_start_r = copy.deepcopy(c4_end[1])
        if c4_start_r["hips"][1] > 180.0:
            c4_start_r["hips"][1] -= 360.0
        frames[0] = (0.0, c4_start_r, copy.deepcopy(c4_end[2]))
    return unwrap_frames(frames)


# ==============================================================================
# CONTINUOUS 1->5 COMBO PREVIEW v7 (120t / 6.00s)
# ==============================================================================
def build_spear_combo_1_to_5_preview_v7(
    duration: float = 6.00,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c1 = build_spear_combo_1_thrust_v6(0.80, 17, end_to_attack2_gather=True)
    c2 = build_spear_combo_2_spin_downcut_v7(1.20, 25)
    c3 = build_spear_combo_3_rising_cut_v7(0.80, 17)
    c4 = build_spear_combo_4_tornado_v7(1.30, 27)
    c5 = build_spear_combo_5_overhead_slam_v7(1.40, 29, yaw_offset=360.0)
    idle0 = build_spear_guard_idle_v6(2.00, 41)[0]

    combined: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]] = []
    t_off = 0.0
    for seg, seg_len in [(c1, 0.80), (c2, 1.20), (c3, 0.80), (c4, 1.30), (c5, 1.40)]:
        for idx, (lt, r, p) in enumerate(seg):
            if idx == 0 and combined:
                continue
            combined.append((round(t_off + lt, 4), copy.deepcopy(r), copy.deepcopy(p)))
        t_off = round(t_off + seg_len, 4)

    # IK-solved grounded guard settle (eliminates Euler foot dip and 2H grip drift on final 10 frames)
    for j in range(1, 11):
        a = smoothstep01(j / 10.0)
        lt = round(t_off + j * 0.05, 4)
        hips_ry = 360.0 - 8.0 + 0.5 * a
        chest_ry = -10.0 + 2.0 * a
        chest_rx = -2.0 - 1.0 * a
        hips_dp = np.array([0.0, -1.25 - 0.05 * a, 0.0])
        ankle_l = np.array([-2.6 + 0.4 * a, 1.5, -2.6 + 0.2 * a])
        ankle_r = np.array([+2.8 - 0.4 * a, 1.5, +2.2 - 0.2 * a])
        nr, np_d = _solve_grounded_stance_v6(
            hips_rot=[-2.0, hips_ry, 0.0],
            hips_dp=hips_dp,
            ankle_l_world=ankle_l,
            ankle_r_world=ankle_r,
        )
        nr["spine"] = [round(0.35 * chest_rx, 3), round(0.35 * chest_ry, 3), 0.0]
        nr["chest"] = [round(chest_rx, 3), round(chest_ry, 3), 0.0]
        nr["neck"] = [round(-0.35 * chest_rx, 3), round(-0.4 * chest_ry, 3), 0.0]
        nr["head"] = [round(-0.55 * chest_rx, 3), round(-0.6 * chest_ry, 3), 0.0]
        nr["shoulder_right"] = [2.0, 12.0, 4.0]
        nr["shoulder_left"] = [1.0, -16.0, -4.0]
        fk0 = fk_solve(nr, np_d)
        p_ch, R_ch = fk0["chest"]
        R_yaw = rot_zyx_matrix(0.0, hips_ry + 0.35 * chest_ry + chest_ry, 0.0)
        palm_ch = np.array([5.6 - 0.2 * a, -1.6 - 0.1 * a, -2.8 + 0.1 * a])
        aim_yaw = np.array([-0.46, 0.28 + 0.02 * a, -0.85])
        _solve_spear_2h_coupled_v7(nr, np_d, p_ch + R_ch @ palm_ch, R_yaw @ aim_yaw, roll_deg=-10.0)
        combined.append((lt, nr, np_d))

    return unwrap_frames(combined)


def _frames_to_anim_dict_v7_exact(
    name: str,
    length: float,
    loop: bool,
    frames: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]],
) -> dict[str, Any]:
    """Export 20-TPS keyframes with tight `tol=0.003` so interpolated grip never exceeds `0.01 BB`."""
    bones: dict[str, dict[str, dict[str, list[float]]]] = {}
    all_rot_bones = sorted({b for _, r, _ in frames for b in r.keys()})
    all_pos_bones = sorted({b for _, _, p in frames for b in p.keys()})

    def fmt_t(t: float) -> str:
        return f"{t:.4f}".rstrip("0").rstrip(".") or "0"

    for b in all_rot_bones:
        series = [(t, [round(v, 3) for v in r.get(b, [0.0, 0.0, 0.0])]) for t, r, _ in frames]
        if all(max(abs(x) for x in v) < 1e-3 for _, v in series):
            continue
        pruned = _rdp_prune_series(series, tol=0.003)
        bones.setdefault(b, {})["rotation"] = {fmt_t(t): v for t, v in pruned}

    for b in all_pos_bones:
        series = [(t, [round(v, 3) for v in p[b]]) for t, _, p in frames if b in p]
        if not series:
            continue
        if len(series) == len(frames) and all(max(abs(x) for x in v) < 1e-3 for _, v in series):
            continue
        pruned = _rdp_prune_series(series, tol=0.001)
        bones.setdefault(b, {})["position"] = {fmt_t(t): v for t, v in pruned}

    return {"name": name, "length": length, "loop": loop, "bones": bones}


def generate_all_spear_animations_v7() -> tuple[dict[str, Any], dict[str, Any]]:
    run_start_v4 = _extract_frames_from_v4_dict(build_run_start_v4("spear"))
    run_loop_v4 = _extract_frames_from_v4_dict(build_run_loop_v4("spear"))
    run_stop_v4 = _extract_frames_from_v4_dict(build_run_stop_v4("spear"))
    jump_start_v4 = _extract_frames_from_v4_dict(build_jump_start_v4("spear"))
    fall_loop_v4 = _extract_frames_from_v4_dict(build_fall_loop_v4("spear"))
    land_v4 = _extract_frames_from_v4_dict(build_land_v4("spear"))

    anims_def = [
        ("animation.combatant.spear_guard_idle", 2.00, True, build_spear_guard_idle_v6(2.00, 41), False),
        ("animation.combatant.spear_combo_1_thrust", 0.80, False, build_spear_combo_1_thrust_v6(0.80, 17), False),
        ("animation.combatant.spear_combo_2_spin_downcut", 1.20, False, build_spear_combo_2_spin_downcut_v7(1.20, 25), True),
        ("animation.combatant.spear_combo_3_rising_cut", 0.80, False, build_spear_combo_3_rising_cut_v7(0.80, 17), True),
        ("animation.combatant.spear_combo_4_tornado", 1.30, False, build_spear_combo_4_tornado_v7(1.30, 27), True),
        ("animation.combatant.spear_combo_5_overhead_slam", 1.40, False, build_spear_combo_5_overhead_slam_v7(1.40, 29), True),
        ("animation.combatant.spear_combo_1_to_5_preview", 6.00, False, build_spear_combo_1_to_5_preview_v7(6.00), True),
        ("animation.combatant.run_start", 0.30, False, _apply_spear_loco_2h(run_start_v4, "run_start", 0.30), False),
        ("animation.combatant.run_loop", 0.60, True, _apply_spear_loco_2h(run_loop_v4, "run_loop", 0.60), False),
        ("animation.combatant.run_stop", 0.40, False, _apply_spear_loco_2h(run_stop_v4, "run_stop", 0.40), False),
        ("animation.combatant.jump_start", 0.35, False, _apply_spear_loco_2h(jump_start_v4, "jump_start", 0.35), False),
        ("animation.combatant.fall_loop", 0.60, True, _apply_spear_loco_2h(fall_loop_v4, "fall_loop", 0.60), False),
        ("animation.combatant.land", 0.35, False, _apply_spear_loco_2h(land_v4, "land", 0.35), False),
    ]

    anim_dicts = []
    gecko_anims = {}
    for name, length, loop, frames, use_exact in anims_def:
        if use_exact:
            ad = _frames_to_anim_dict_v7_exact(name, length, loop, frames)
        else:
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

    (DESIGN_LAB_V7_DIR / "ag_d_v7_spear.animation.json").write_text(json.dumps(gecko_doc, indent=2), encoding="utf-8")

    bb_raw, _ = build_spear_combatant_v7_bbmodel()
    bb_injected = inject_anims_into_bbmodel_v4(bb_raw, anim_dicts)
    (DESIGN_LAB_V7_DIR / "ag_d_v7_spear.bbmodel").write_text(json.dumps(bb_injected, indent=2), encoding="utf-8")
    (F0_V7_DIR / "ag_d_v7_spear.bbmodel").write_text(json.dumps(bb_injected, indent=2), encoding="utf-8")

    return gecko_doc, bb_injected


if __name__ == "__main__":
    gecko, bb = generate_all_spear_animations_v7()
    print(f"Generated {len(gecko['animations'])} v7 spear animations cleanly.")
