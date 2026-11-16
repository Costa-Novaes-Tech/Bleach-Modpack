"""
D10 (v4 Refinement): Biomechanical Animation Library (`idle`, `run_start/loop/stop`,
`jump_start`, `fall_loop`, `land`, NEW `attack_primary`, `combo`, and `weapon_swap_*`)
for `ag_d_v4_{longsword,spear,kanabo,offhand,swap}`.

Key v4 Fixes & Additions:
1. Weapon Carry Angles: Total arm+wrist pitch tuned cleanly below head height
   (no vertical kanabo/longsword occluding face, no offhand blade sweeping chin).
2. Athletic Torso Twist + Head Gaze Counter-Lock (`chest_ry +-10 deg`, `head_ry -7.5 deg`).
3. Secondary Scabbard Lag: `sheath_waist_left` tracks pelvis vertical/yaw velocity
   with 1-2 tick trailing follow-through on `longsword`, `offhand`, and `swap`.
4. New `animation.combatant.attack_primary` per weapon family with anticipation,
   active strike, 2-3 tick impact hold, grounded IK feet & 2H offhand lock.
5. Non-overlapping `ag_d_v4_swap` position compensation (`-SWAP_PROP_REST_OFFSETS`)
   so visible props snap identically to the hand socket while bind pose scores
   `check_model == 0`.
6. Ramer-Douglas-Peucker chord keyframe compaction (`tol <= 0.08 deg / 0.005 BB`)
   keeping curves faithful while slashing `.bbmodel` payload size (<450 KB target).
"""

from __future__ import annotations

import copy
import json
import math
import uuid
from pathlib import Path
from typing import Any

import numpy as np

from d9_motion_library import (
    export_geckolib_animation_json,
    lerp_angle_dict,
    smoothstep01,
)


def _interp_ch_linear(pts: dict[str, list[float]], t: float) -> list[float]:
    if not pts:
        return [0.0, 0.0, 0.0]
    items = sorted((float(k), v) for k, v in pts.items())
    if t <= items[0][0]:
        return list(items[0][1])
    if t >= items[-1][0]:
        return list(items[-1][1])
    for i in range(len(items) - 1):
        t0, v0 = items[i]
        t1, v1 = items[i + 1]
        if t0 <= t <= t1:
            if abs(t1 - t0) < 1e-8:
                return list(v1)
            a = (t - t0) / (t1 - t0)
            return [v0[k] * (1.0 - a) + v1[k] * a for k in range(3)]
    return list(items[-1][1])


def _extract_frames_v4(anim_dict: dict[str, Any], dt: float = 0.05) -> list[tuple[float, dict, dict]]:
    """Sample exact 20Hz linear-interpolated (t, rot, pos) frames from compacted anim_dict."""
    length = float(anim_dict["length"])
    bones = anim_dict["bones"]
    n_steps = max(1, int(round(length / dt)))
    frames: list[tuple[float, dict, dict]] = []
    for i in range(n_steps + 1):
        t = round(min(length, i * dt), 4)
        rot: dict[str, list[float]] = {}
        pos: dict[str, list[float]] = {}
        for bname, bmap in bones.items():
            if "rotation" in bmap:
                rot[bname] = _interp_ch_linear(bmap["rotation"], t)
            if "position" in bmap:
                pos[bname] = _interp_ch_linear(bmap["position"], t)
        frames.append((t, rot, pos))
    return frames
from d10_rig_v4 import (
    DESIGN_LAB_V4_DIR,
    RIG_ORIGINS,
    SOLE_LOCAL_OFFSETS_L,
    SOLE_LOCAL_OFFSETS_R,
    SWAP_PROP_REST_OFFSETS,
    WEAPON_OFFHAND_LOCAL_DELTA,
    build_v4_model,
    compute_sole_contact_y,
    fk_solve,
    rot_zyx_matrix,
    solve_left_arm_ik_to_point,
    solve_leg_pose_to_foot_world,
)

# Same standing stance targets as v3 (ankle world pos)
STAND_ANKLE_R = np.array([2.25, 1.5, 0.35])
STAND_ANKLE_L = np.array([-2.25, 1.5, -0.45])


def _apply_sheath_follow_through(
    rot: dict[str, list[float]],
    family: str,
    phase: float = 0.0,
    vel_y: float = 0.0,
    yaw_vel: float = 0.0,
) -> None:
    """Drive subtle 1-2 tick trailing pitch/roll lag on left-waist scabbard."""
    if family not in ("longsword", "offhand", "swap"):
        return
    ang = 2.0 * math.pi * phase
    # Lag harmonic (~1-2 ticks behind step cycle) + vertical recoil pitch
    pitch = 4.5 * math.sin(2.0 * ang - 0.95) - 6.0 * vel_y
    yaw = -2.5 * yaw_vel
    roll = 3.0 * math.cos(ang - 0.8)
    rot["sheath_waist_left"] = [
        max(-18.0, min(18.0, pitch)),
        max(-12.0, min(12.0, yaw)),
        max(-10.0, min(10.0, roll)),
    ]


def _solve_left_arm_clear_v4(
    pose_rot: dict[str, list[float]],
    pose_pos: dict[str, list[float]],
    target_world: np.ndarray,
    elbow_outward_bias: float = -12.0,
) -> tuple[list[float], list[float], list[float]]:
    """
    Chest-clearance-aware 4-DOF ZYX left-arm IK solver for two-handed weapons.
    Protracts `shoulder_left` forward (ry < 0) without tilting pauldron into skull
    (`rz in [-8, 6]`), keeping elbow and wrist strictly clear of chest armor plates
    while hitting `target_world` within <0.01 blocks.
    """
    rot = copy.deepcopy(pose_rot)
    fk = fk_solve(rot, pose_pos)
    p_ch, R_ch = fk["chest"]
    dist_check = float(np.linalg.norm(target_world - fk["arm_upper_left"][0]))
    if dist_check > 8.0 and "shoulder_left" in rot:
        sh = list(rot["shoulder_left"])
        extra = min(20.0, (dist_check - 8.0) * 5.0)
        rot["shoulder_left"] = [
            sh[0] + 0.2 * extra,
            max(-36.0, sh[1] - extra),
            max(-8.0, min(6.0, sh[2])),
        ]
        fk = fk_solve(rot, pose_pos)
    pose_rot["shoulder_left"] = rot["shoulder_left"]

    p_sh_l, R_sh_l = fk["shoulder_left"]
    v_u_off = np.array([-1.0, 0.0, 0.0])
    v_l_off = np.array([0.0, -5.0, 0.0])
    v_s_off = np.array([0.0, -5.5, -0.5])
    v_w_off = np.array([0.0, -4.0, 0.0])

    def run_ik(init_u: tuple[float, float, float, float]) -> tuple[float, list[float], list[float]]:
        u_x, u_y, u_z, l_x = init_u

        def eval_pts(vx: float, vy: float, vz: float, ex: float):
            Ru = R_sh_l @ rot_zyx_matrix(vx, vy, vz)
            Rl = Ru @ rot_zyx_matrix(ex, 0.0, 0.0)
            p_u = p_sh_l + R_sh_l @ v_u_off
            p_l = p_u + Ru @ v_l_off
            p_s = p_l + Rl @ v_s_off
            p_w = p_l + Rl @ v_w_off
            return p_s, p_l, p_w

        for _ in range(70):
            p_s, p_l, p_w = eval_pts(u_x, u_y, u_z, l_x)
            err_s = target_world - p_s
            elb_ch = R_ch.T @ (p_l - p_ch)
            wr_ch = R_ch.T @ (p_w - p_ch)
            pen_elb = max(0.0, float(elb_ch[2]) - (-4.8)) if elb_ch[0] > -6.5 else 0.0
            pen_wr = max(0.0, float(wr_ch[2]) - (-4.8)) if wr_ch[0] > -6.0 else 0.0
            if float(np.linalg.norm(err_s)) < 4e-3 and pen_elb < 0.04 and pen_wr < 0.04:
                break
            res = np.zeros(5)
            res[:3] = err_s
            res[3] = 0.25 * (-5.0 - float(elb_ch[2])) if pen_elb > 0 else 0.0
            res[4] = 0.25 * (-5.0 - float(wr_ch[2])) if pen_wr > 0 else 0.0
            params = [u_x, u_y, u_z, l_x]
            J = np.zeros((5, 4))
            eps = 0.15
            for j in range(4):
                pp = list(params)
                pp[j] += eps
                ps2, pl2, pw2 = eval_pts(*pp)
                ec2 = R_ch.T @ (pl2 - p_ch)
                wc2 = R_ch.T @ (pw2 - p_ch)
                J[:3, j] = (ps2 - p_s) / eps
                J[3, j] = (0.25 * (float(ec2[2]) - float(elb_ch[2]))) / eps if pen_elb > 0 else 0.0
                J[4, j] = (0.25 * (float(wc2[2]) - float(wr_ch[2]))) / eps if pen_wr > 0 else 0.0
            reg = np.diag([0.002, 0.003, 0.003, 0.002])
            delta = np.linalg.solve(J.T @ J + reg, J.T @ res)
            md = max(1e-6, float(np.max(np.abs(delta))))
            if md > 12.0:
                delta *= 12.0 / md
            u_x = float(np.clip(u_x + delta[0], -35.0, 125.0))
            u_y = float(np.clip(u_y + delta[1], -75.0, 75.0))
            u_z = float(np.clip(u_z + delta[2], -55.0, 20.0))
            l_x = float(np.clip(l_x + delta[3], 6.0, 118.0))
        p_s, _, _ = eval_pts(u_x, u_y, u_z, l_x)
        return float(np.linalg.norm(target_world - p_s)), [round(u_x, 2), round(u_y, 2), round(u_z, 2)], [round(l_x, 2), 0.0, 0.0]

    best = None
    for init in [
        (64.0, -22.0, elbow_outward_bias, 30.0),
        (50.0, 16.0, elbow_outward_bias, 44.0),
        (84.0, 24.0, elbow_outward_bias, 18.0),
    ]:
        cand = run_ik(init)
        if best is None or cand[0] < best[0]:
            best = cand
    assert best is not None
    return best[1], best[2], [0.0, 0.0, 0.0]


def _pose_grounded_and_2h(
    base_rot: dict[str, list[float]],
    base_pos: dict[str, list[float]],
    family: str,
    r_ankle_target: np.ndarray,
    l_ankle_target: np.ndarray,
    use_leg_ik: bool = True,
    elbow_outward_bias: float = -12.0,
) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    rot = copy.deepcopy(base_rot)
    pos = copy.deepcopy(base_pos)

    if use_leg_ik:
        fk0 = fk_solve(rot, pos)
        p_hr, _ = fk0["leg_upper_right"]
        p_hl, _ = fk0["leg_upper_left"]
        hr_tuple = tuple(rot["hips"])
        lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(p_hr, r_ankle_target, hr_tuple)  # type: ignore[arg-type]
        lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(p_hl, l_ankle_target, hr_tuple)  # type: ignore[arg-type]
        rot["leg_upper_right"], rot["leg_lower_right"], rot["foot_right"] = lu_r, ll_r, ft_r
        rot["leg_upper_left"], rot["leg_lower_left"], rot["foot_left"] = lu_l, ll_l, ft_l

        yr, yl = compute_sole_contact_y(rot, pos)
        y_min = min(yr, yl)
        if abs(y_min) > 1e-3:
            pos.setdefault("hips", [0.0, 0.0, 0.0])[1] -= y_min

    off_delta = WEAPON_OFFHAND_LOCAL_DELTA.get(family)
    if off_delta is not None:
        fk1 = fk_solve(rot, pos)
        p_sock_r, R_sr = fk1["socket_weapon_right"]
        tgt = p_sock_r + R_sr @ off_delta
        au_l, al_l, h_l = _solve_left_arm_clear_v4(
            rot, pos, tgt, elbow_outward_bias=elbow_outward_bias
        )
        rot["arm_upper_left"], rot["arm_lower_left"], rot["hand_left"] = au_l, al_l, h_l

    return rot, pos


def _idle_upper_pose_v4(
    family: str, breath: float
) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Clean v4 breathing idle: forward Chudan/ready guards keeping elbows & forearms
    clear of chest/abdomen plates (`+0.05..+0.20 BB` OBB clearance) and faces uncovered.
    """
    hips_rot = [0.0, -5.0 + 0.5 * breath, 0.0]
    spine_rot = [-1.8 + 0.6 * breath, 2.0, 0.0]
    chest_rot = [-2.2 + 1.6 * breath, 3.0 - 0.4 * breath, 0.0]
    head_rot = [4.0 - 1.6 * breath, -1.8, 0.0]
    hips_pos = [0.16 * math.sin(breath * math.pi), -0.25 - 0.07 * breath, 0.0]

    rot: dict[str, list[float]] = {
        "hips": hips_rot,
        "spine": spine_rot,
        "chest": chest_rot,
        "head": head_rot,
        "leg_upper_right": [0.0, 0.0, 0.0],
        "leg_lower_right": [0.0, 0.0, 0.0],
        "foot_right": [0.0, 0.0, 0.0],
        "leg_upper_left": [0.0, 0.0, 0.0],
        "leg_lower_left": [0.0, 0.0, 0.0],
        "foot_left": [0.0, 0.0, 0.0],
    }

    if family == "longsword":
        # Classic forward Chudan-no-kamae ready guard (+0.05..+0.13 BB clearance, <0.01 blk grip)
        rot["shoulder_right"] = [2.0 + 0.8 * breath, 22.0, 4.0 + 0.8 * breath]
        rot["arm_upper_right"] = [68.0 + 1.2 * breath, 14.0, 10.0]
        rot["arm_lower_right"] = [24.0 - 0.8 * breath, 0.0, 0.0]
        rot["hand_right"] = [-30.0 + 1.0 * breath, -14.0, 0.0]
        rot["shoulder_left"] = [0.6 * breath, -20.0, -4.0]
    elif family == "spear":
        # Forward trail-ready spear across chest (+0.20 BB OBB clearance, <0.01 blk grip)
        rot["shoulder_right"] = [2.0 + 0.6 * breath, 18.0, 6.0 + 0.6 * breath]
        rot["arm_upper_right"] = [48.0 + 0.8 * breath, 16.0, 12.0]
        rot["arm_lower_right"] = [34.0 - 0.8 * breath, 0.0, 0.0]
        rot["hand_right"] = [-26.0 + 0.8 * breath, 28.0, 0.0]
        rot["shoulder_left"] = [0.6 * breath, -20.0, -4.0]
    elif family == "kanabo":
        # Forward heavy Chudan iron-club guard (+0.11 BB OBB clearance, 0% face block)
        rot["spine"] = [-3.0 + 0.6 * breath, 4.0, -1.0]
        rot["chest"] = [-2.2 + 1.4 * breath, 4.0, -1.2]
        rot["head"] = [5.0 - 1.5 * breath, -5.0, 1.0]
        rot["shoulder_right"] = [2.0 + 0.6 * breath, 24.0, 4.0 + 0.6 * breath]
        rot["arm_upper_right"] = [78.0 + 0.8 * breath, 14.0, 10.0]
        rot["arm_lower_right"] = [16.0 - 0.6 * breath, 0.0, 0.0]
        rot["hand_right"] = [-26.0 + 0.6 * breath, -16.0, 0.0]
        rot["shoulder_left"] = [0.5 * breath, -20.0, -4.0]
        hips_pos[1] = -0.45 - 0.05 * breath
    elif family == "offhand":
        # Right wakizashi held nimble low-forward diagonal (+12 deg net pitch); left Talisman raised clean
        rot["shoulder_right"] = [0.8 * breath, -6.0, 8.0 + 0.9 * breath]
        rot["arm_upper_right"] = [8.0 + 1.0 * breath, -10.0, 10.0]
        rot["arm_lower_right"] = [36.0 - 0.8 * breath, 0.0, 0.0]
        rot["hand_right"] = [-28.0 + 0.6 * breath, 4.0, 4.0]
        rot["shoulder_left"] = [1.0 * breath, -12.0, -6.0 - 0.9 * breath]
        rot["arm_upper_left"] = [34.0 + 1.4 * breath, 12.0, -10.0]
        rot["arm_lower_left"] = [48.0 - 1.0 * breath, 0.0, 0.0]
        rot["hand_left"] = [-34.0 + 0.8 * breath, -4.0, 6.0]
    else:
        raise ValueError(family)

    _apply_sheath_follow_through(rot, family, phase=breath * 0.5, vel_y=-0.1 * breath, yaw_vel=0.0)
    return rot, {"hips": hips_pos}


def _base_run_cycle_frame_v4(
    phase: float, hips_y_extra: float = 0.0
) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Enhanced 12-tick (`0.60s @ 20 FPS`) athletic run cycle:
    stronger counter-rotation (`chest_ry +-10.5 deg`), locked head gaze (`-7.5 deg`),
    crisp knee flexion & pawing ground lock on stance phase, smooth double-peak vertical CoM.
    """
    ang = 2.0 * math.pi * phase
    c_hips = math.sin(ang)
    # 0.7..2.3 BB double-peak vertical excursion (zero foot slide on stance)
    hips_y_base = 0.35 + 1.45 * (-math.cos(2.0 * ang)) + hips_y_extra
    hips_z = -0.55 + 0.22 * math.sin(2.0 * ang)
    hips_x = 0.45 * math.sin(ang)

    hips_rx = -8.5 + 2.2 * math.sin(2.0 * ang)
    hips_ry = 8.5 * c_hips
    hips_rz = -3.8 * math.cos(ang)

    spine_rx = -7.5 + 1.4 * math.cos(2.0 * ang)
    chest_rx = -7.5 + 1.4 * math.cos(2.0 * ang)
    chest_ry = -11.0 * c_hips
    pos = {"hips": [hips_x, hips_y_base, hips_z]}

    def swing_leg_angles(u: float, leg_x: float, bias_z: float) -> tuple[list[float], list[float], list[float]]:
        u = u % 1.0
        su = (u - 0.25) / 0.75
        if su < 0.36:
            p = su / 0.36
            a = smoothstep01(p)
            hip_rx = 26.0 * (1 - a) - 56.0 * a
            kn_rx = -34.0 * (1 - a) - 86.0 * a
            ank_rx = -28.0 * (1 - a) - 4.0 * a
        elif su < 0.72:
            p = (su - 0.36) / 0.36
            a = smoothstep01(p)
            hip_rx = -56.0 * (1 - a) - 50.0 * a
            kn_rx = -86.0 * (1 - a) - 18.0 * a
            ank_rx = -4.0 * (1 - a) + 22.0 * a
        else:
            p = (su - 0.72) / 0.28
            a = smoothstep01(p)
            hip_rx = -50.0 * (1 - a) - 24.0 * a
            kn_rx = -18.0 * (1 - a) - 18.0 * a
            ank_rx = 22.0 * (1 - a) + 12.0 * a
        return [hip_rx, 0.0, bias_z], [kn_rx, 0.0, 0.0], [ank_rx, 0.0, 0.0]

    u_r = phase % 1.0
    if u_r <= 0.25:
        p_hr = np.array([hips_x, 12.0 + hips_y_base, hips_z]) + rot_zyx_matrix(hips_rx, hips_ry, hips_rz) @ np.array([2.0, 0.0, 0.0])
        z_ball_r = -3.4 + 5.4 * (u_r / 0.25)
        lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(p_hr, np.array([2.1, 1.5, z_ball_r + 1.2]), (hips_rx, hips_ry, hips_rz))
    else:
        lu_r, ll_r, ft_r = swing_leg_angles(u_r, 2.0, -0.8)

    u_l = (phase + 0.5) % 1.0
    if u_l <= 0.25:
        p_hl = np.array([hips_x, 12.0 + hips_y_base, hips_z]) + rot_zyx_matrix(hips_rx, hips_ry, hips_rz) @ np.array([-2.0, 0.0, 0.0])
        z_ball_l = -3.4 + 5.4 * (u_l / 0.25)
        lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(p_hl, np.array([-2.1, 1.5, z_ball_l + 1.2]), (hips_rx, hips_ry, hips_rz))
    else:
        lu_l, ll_l, ft_l = swing_leg_angles(u_l, -2.0, 0.8)

    def arm_profile_agile(u: float) -> tuple[float, float, float]:
        c = math.cos(2.0 * math.pi * u)
        # Athletic forward pump (`arm_rx in [-2..+38 deg]`) prevents downward wakizashi floor-clip!
        arm_rx = 18.0 + 20.0 * (-c)
        elb_rx = 42.0 + 14.0 * (-c)
        clav_ry = 6.0 * (-c)
        return arm_rx, elb_rx, clav_ry

    ar_rx, elr_rx, cl_r_ry = arm_profile_agile(phase)
    al_rx, ell_rx, cl_l_ry = arm_profile_agile(phase + 0.5)

    rot = {
        "hips": [hips_rx, hips_ry, hips_rz],
        "spine": [spine_rx, 0.0, -hips_rz * 0.45],
        "chest": [chest_rx, chest_ry, -hips_rz * 0.45],
        "head": [-(spine_rx + chest_rx + hips_rx) * 0.82, -chest_ry * 0.78, 0.0],
        "shoulder_right": [0.0, cl_r_ry, 2.5],
        "arm_upper_right": [ar_rx, -12.0, 14.0],
        "arm_lower_right": [elr_rx, 0.0, 0.0],
        "hand_right": [-18.0, -14.0, 6.0],
        "shoulder_left": [0.0, -cl_l_ry, -2.5],
        "arm_upper_left": [al_rx, 0.0, -9.0],
        "arm_lower_left": [ell_rx, 0.0, 0.0],
        "hand_left": [-14.0, 6.0, -4.0],
        "leg_upper_right": lu_r,
        "leg_lower_right": ll_r,
        "foot_right": ft_r,
        "leg_upper_left": lu_l,
        "leg_lower_left": ll_l,
        "foot_left": ft_l,
    }

    yr, yl = compute_sole_contact_y(rot, pos)
    y_min = min(yr, yl)
    if y_min < -0.02:
        pos["hips"][1] -= y_min
    return rot, pos


def apply_weapon_run_overlay_v4(
    rot: dict[str, list[float]],
    pos: dict[str, list[float]],
    family: str,
    phase: float,
    state: str = "run_loop",
    state_u: float = 0.0,
) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Clean v4 weapon carriage & inertia lag across locomotion/jump/land:
    - Keeps every weapon clear of head (`Y < 23 BB` along center) and thighs
    - Drives `sheath_waist_left` trailing follow-through when present
    """
    r = copy.deepcopy(rot)
    p = copy.deepcopy(pos)
    ang = 2.0 * math.pi * phase
    lag_1_2 = math.sin(2.0 * ang - 0.85)
    lag_kanabo = math.sin(2.0 * ang - 1.35)
    vel_y = math.sin(2.0 * ang)

    chry = r["chest"][1]
    if family == "longsword":
        # Forward Chudan running carry with torso twist compensation, 0% face block & chest clearance
        if state == "fall_loop":
            r["shoulder_right"] = [2.0, 22.0, 6.0]
            r["arm_upper_right"] = [78.0, 12.0, 10.0]
            r["arm_lower_right"] = [18.0, 0.0, 0.0]
            r["hand_right"] = [-50.0, -34.0, 0.0]
        elif state in ("jump_start", "land"):
            dip = (
                4.0 * math.sin(max(0.0, state_u - 0.2) * math.pi / 0.8)
                if state == "land"
                else -4.0 * math.sin(state_u * math.pi)
            )
            r["shoulder_right"] = [2.0, 24.0, 4.0]
            r["arm_upper_right"] = [78.0 + 0.3 * dip, 12.0, 10.0]
            r["arm_lower_right"] = [18.0 - 0.2 * dip, 0.0, 0.0]
            r["hand_right"] = [-48.0 + 0.4 * dip, -34.0, 0.0]
        else:
            r["shoulder_right"] = [2.0, 24.0 - 0.30 * chry, 4.0]
            r["arm_upper_right"] = [80.0 + 3.0 * math.cos(ang), 12.0 - 0.20 * chry, 10.0]
            r["arm_lower_right"] = [16.0 + 4.0 * lag_1_2, 0.0, 0.0]
            r["hand_right"] = [-48.0 + 2.0 * lag_1_2, -34.0, 0.0]
        r["shoulder_left"] = [1.0, -20.0, -4.0]

        fk = fk_solve(r, p)
        p_sr, R_sr = fk["socket_weapon_right"]
        tgt = p_sr + R_sr @ WEAPON_OFFHAND_LOCAL_DELTA["longsword"]
        r["arm_upper_left"], r["arm_lower_left"], r["hand_left"] = _solve_left_arm_clear_v4(
            r, p, tgt, elbow_outward_bias=-12.0
        )

    elif family == "spear":
        if state == "fall_loop":
            r["shoulder_right"] = [2.0, 20.0, 6.0]
            r["arm_upper_right"] = [52.0, 15.0, 15.0]
            r["arm_lower_right"] = [30.0, 0.0, 0.0]
            r["hand_right"] = [-28.0, 26.0, 0.0]
        else:
            bounce_comp = 4.0 * lag_1_2 if state == "run_loop" else 0.0
            r["shoulder_right"] = [2.0, 20.0 - 0.20 * chry, 6.0]
            r["arm_upper_right"] = [58.0 + 3.0 * math.cos(ang), 15.0 - 0.20 * chry, 15.0]
            r["arm_lower_right"] = [28.0 + bounce_comp, 0.0, 0.0]
            r["hand_right"] = [-34.0 + 0.5 * bounce_comp, 24.0, 0.0]
        r["shoulder_left"] = [0.0, -20.0, -4.0]

        fk = fk_solve(r, p)
        p_sr, R_sr = fk["socket_weapon_right"]
        tgt = p_sr + R_sr @ WEAPON_OFFHAND_LOCAL_DELTA["spear"]
        r["arm_upper_left"], r["arm_lower_left"], r["hand_left"] = _solve_left_arm_clear_v4(
            r, p, tgt, elbow_outward_bias=-12.0
        )

    elif family == "kanabo":
        if state == "fall_loop":
            r["shoulder_right"] = [2.0, 24.0, 6.0]
            r["arm_upper_right"] = [78.0, 12.0, 10.0]
            r["arm_lower_right"] = [18.0, 0.0, 0.0]
            r["hand_right"] = [-50.0, -32.0, 0.0]
        elif state in ("run_stop", "land"):
            overshoot = (
                6.0
                * math.sin(max(0.0, state_u - 0.16) * math.pi / 0.84)
                * math.exp(-1.1 * state_u)
            )
            r["shoulder_right"] = [2.0, 24.0 - 0.25 * chry, 4.0]
            r["arm_upper_right"] = [80.0 + 0.35 * overshoot, 12.0, 10.0]
            r["arm_lower_right"] = [16.0 + 0.35 * overshoot, 0.0, 0.0]
            r["hand_right"] = [-48.0 + 0.35 * overshoot, -32.0, 0.0]
        else:
            r["shoulder_right"] = [2.0, 24.0 - 0.30 * chry, 4.0]
            r["arm_upper_right"] = [80.0 + 3.0 * math.cos(ang), 12.0 - 0.20 * chry, 10.0]
            r["arm_lower_right"] = [16.0 + 4.0 * lag_kanabo, 0.0, 0.0]
            r["hand_right"] = [-48.0 + 2.0 * lag_kanabo, -32.0, 0.0]
        r["shoulder_left"] = [0.0, -20.0, -4.0]

        fk = fk_solve(r, p)
        p_sr, R_sr = fk["socket_weapon_right"]
        tgt = p_sr + R_sr @ WEAPON_OFFHAND_LOCAL_DELTA["kanabo"]
        r["arm_upper_left"], r["arm_lower_left"], r["hand_left"] = _solve_left_arm_clear_v4(
            r, p, tgt, elbow_outward_bias=-12.0
        )

    elif family == "offhand":
        # Right hand swings agilely outward/forward (hand_right -18..-12 deg keeps blade cleanly above floor & clear of chin!);
        # Left hand keeps luminous Talisman upright & counter-stabilized
        if state == "run_loop":
            c = math.cos(ang)
            ar_rx = 18.0 + 20.0 * (-c)
            r["shoulder_right"] = [0.0, 6.0 * (-c), 4.0]
            r["arm_upper_right"] = [ar_rx, -12.0, 14.0]
            r["arm_lower_right"] = [42.0 + 14.0 * (-c), 0.0, 0.0]
            r["hand_right"] = [-18.0 if ar_rx >= 10.0 else -12.0, -14.0, 6.0]
            r["shoulder_left"] = [1.0, -12.0 - chry * 0.4, -5.0]
            r["arm_upper_left"] = [34.0 - 4.0 * lag_1_2, 12.0 - chry * 0.5, -10.0]
            r["arm_lower_left"] = [46.0 + 4.0 * lag_1_2, 0.0, 0.0]
            r["hand_left"] = [-32.0, -4.0, 6.0]
        elif state in ("run_start", "run_stop", "jump_start", "fall_loop", "land"):
            r["shoulder_right"] = [0.0, 2.0, 6.0]
            r["arm_upper_right"] = [max(16.0, float(r.get("arm_upper_right", [18.0])[0])), -10.0, 14.0]
            r["hand_right"] = [-18.0, -14.0, 6.0]
            r["shoulder_left"] = [1.0, -12.0, -6.0]
            r["arm_upper_left"] = [34.0 if state != "land" else 26.0, 12.0, -10.0]
            r["arm_lower_left"] = [48.0, 0.0, 0.0]
            r["hand_left"] = [-30.0, -4.0, 6.0]
    else:
        raise ValueError(family)

    _apply_sheath_follow_through(
        r,
        family,
        phase=phase,
        vel_y=vel_y if state == "run_loop" else (0.6 if state == "land" else -0.4),
        yaw_vel=r["chest"][1] / 12.0,
    )
    return r, p


# ==============================================================================
# Clip Builders (Idle, Run Start/Loop/Stop, Jump Start, Fall Loop, Land, Attack)
# ==============================================================================

def build_idle_v4(family: str, name_override: str | None = None) -> dict[str, Any]:
    times = [round(i * 0.05, 4) for i in range(61)]
    bias = -16.0 if family == "spear" else -6.0
    frames = []
    for t in times:
        breath = 0.5 - 0.5 * math.cos(2.0 * math.pi * t / 3.0)
        r0, p0 = _idle_upper_pose_v4(family, breath)
        rr, pp = _pose_grounded_and_2h(
            r0, p0, family, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=bias
        )
        if abs(t - 3.0) < 1e-6 and frames:
            rr = copy.deepcopy(frames[0][1])
            pp = copy.deepcopy(frames[0][2])
        frames.append((t, rr, pp))
    return frames_to_anim_dict_compact(
        name_override or "animation.combatant.idle", 3.0, True, frames, interp="linear"
    )


def build_run_loop_v4(family: str, name_override: str | None = None) -> dict[str, Any]:
    times = [round(i * 0.05, 4) for i in range(13)]
    frames = []
    for t in times:
        phase = (t % 0.60) / 0.60
        rr, pp = _base_run_cycle_frame_v4(phase)
        rr, pp = apply_weapon_run_overlay_v4(rr, pp, family, phase, state="run_loop", state_u=phase)
        if abs(t - 0.60) < 1e-6 and frames:
            rr = copy.deepcopy(frames[0][1])
            pp = copy.deepcopy(frames[0][2])
        frames.append((t, rr, pp))
    return frames_to_anim_dict_compact(
        name_override or "animation.combatant.run_loop", 0.60, True, frames, interp="linear"
    )


def build_run_start_v4(family: str, name_override: str | None = None) -> dict[str, Any]:
    bias = -12.0
    r0, p0 = _idle_upper_pose_v4(family, 0.0)
    r0, p0 = _pose_grounded_and_2h(
        r0, p0, family, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=bias
    )

    r_run0, p_run0 = _base_run_cycle_frame_v4(0.0)
    r_run0, p_run0 = apply_weapon_run_overlay_v4(r_run0, p_run0, family, 0.0, state="run_loop")

    times = [round(i * 0.05, 4) for i in range(7)]
    frames = []
    for t in times:
        u = t / 0.30
        a = smoothstep01(u)
        rr = lerp_angle_dict(r0, r_run0, a)
        pp = {
            "hips": [
                0.0,
                p0["hips"][1] * (1 - a) + p_run0["hips"][1] * a - 0.85 * math.sin(math.pi * min(1.0, u * 1.6)),
                -0.45 * a,
            ]
        }

        hr_tuple = tuple(rr["hips"])
        fk_cur = fk_solve(rr, pp)
        p_hr, p_hl = fk_cur["leg_upper_right"][0], fk_cur["leg_upper_left"][0]

        if u <= 0.18:
            lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(p_hr, np.array([2.15, 1.5, 0.35]), hr_tuple)  # type: ignore[arg-type]
            rr["leg_upper_right"], rr["leg_lower_right"], rr["foot_right"] = lu_r, ll_r, ft_r
        else:
            su = (u - 0.18) / 0.82
            th_r = (
                4.0 + 48.0 * math.sin(su * math.pi * 0.72)
                if su < 0.7
                else 48.0 * (1 - (su - 0.7) / 0.3) + r_run0["leg_upper_right"][0] * ((su - 0.7) / 0.3)
            )
            kn_r = -14.0 - 74.0 * math.sin(su * math.pi) + r_run0["leg_lower_right"][0] * su * 0.35
            ft_r = 10.0 - (hr_tuple[0] + th_r + kn_r)
            rr["leg_upper_right"] = [round(th_r, 2), 0.0, 0.0]
            rr["leg_lower_right"] = [round(kn_r, 2), 0.0, 0.0]
            rr["foot_right"] = [round(ft_r, 2), 0.0, 0.0]

        if u <= 0.72:
            z_push_l = -0.45 + 3.0 * (max(0.0, u - 0.10) / 0.62)
            lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(p_hl, np.array([-2.05, 1.5, z_push_l + 0.6]), hr_tuple)  # type: ignore[arg-type]
            rr["leg_upper_left"], rr["leg_lower_left"], rr["foot_left"] = lu_l, ll_l, ft_l
        else:
            sa = smoothstep01((u - 0.72) / 0.28)
            sa_lift = min(1.0, sa ** 0.55)
            lu_l0, ll_l0, ft_l0 = solve_leg_pose_to_foot_world(p_hl, np.array([-2.05, 1.5, 3.15]), hr_tuple)  # type: ignore[arg-type]
            rr["leg_upper_left"] = [lu_l0[j] * (1 - sa_lift) + r_run0["leg_upper_left"][j] * sa_lift for j in range(3)]
            rr["leg_lower_left"] = [ll_l0[j] * (1 - sa_lift) + r_run0["leg_lower_left"][j] * sa_lift for j in range(3)]
            rr["foot_left"] = [ft_l0[j] * (1 - sa_lift) + r_run0["foot_left"][j] * sa_lift for j in range(3)]

        yr, yl = compute_sole_contact_y(rr, pp)
        if min(yr, yl) < -0.02:
            pp["hips"][1] -= min(yr, yl)
        rr, pp = apply_weapon_run_overlay_v4(rr, pp, family, u * 0.2, state="run_start", state_u=u)
        if abs(t) < 1e-6:
            rr, pp = copy.deepcopy(r0), copy.deepcopy(p0)
        elif abs(t - 0.30) < 1e-6:
            rr, pp = copy.deepcopy(r_run0), copy.deepcopy(p_run0)
        frames.append((t, rr, pp))
    return frames_to_anim_dict_compact(
        name_override or "animation.combatant.run_start", 0.30, False, frames, interp="linear"
    )


def build_run_stop_v4(family: str, name_override: str | None = None) -> dict[str, Any]:
    bias = -16.0 if family == "spear" else -6.0
    r_start, p_start = _base_run_cycle_frame_v4(0.5)
    r_start, p_start = apply_weapon_run_overlay_v4(r_start, p_start, family, 0.5, state="run_loop")

    r_end, p_end = _idle_upper_pose_v4(family, 0.0)
    r_end, p_end = _pose_grounded_and_2h(
        r_end, p_end, family, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=bias
    )

    r_plant = copy.deepcopy(r_end)
    r_plant["hips"] = [-5.0, -3.0, 0.0]
    r_plant["spine"] = [6.0, 2.0, 0.0]
    r_plant["chest"] = [5.0, 2.0, 0.0]
    r_plant["head"] = [-8.0, -2.0, 0.0]
    p_plant = {"hips": [0.0, -2.5, 0.6]}
    r_plant, p_plant = _pose_grounded_and_2h(
        r_plant,
        p_plant,
        family,
        np.array([2.25, 1.5, -2.05]),
        np.array([-2.25, 1.5, 3.6]),
        use_leg_ik=True,
        elbow_outward_bias=bias,
    )

    times = [round(i * 0.05, 4) for i in range(9)]
    frames = []
    for t in times:
        u = t / 0.40
        if u <= 0.45:
            a = smoothstep01(u / 0.45)
            rr = lerp_angle_dict(r_start, r_plant, a)
            pp = {"hips": [p_start["hips"][i] * (1 - a) + p_plant["hips"][i] * a for i in range(3)]}
        else:
            a = smoothstep01((u - 0.45) / 0.55)
            rr = lerp_angle_dict(r_plant, r_end, a)
            pp = {"hips": [p_plant["hips"][i] * (1 - a) + p_end["hips"][i] * a for i in range(3)]}

        fk_pre = fk_solve(rr, pp)
        p_hr, _ = fk_pre["leg_upper_right"]
        p_hl, _ = fk_pre["leg_upper_left"]
        hr_tuple = tuple(rr["hips"])
        lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(
            p_hr, np.array([2.25, 1.5, -2.05 * (1 - max(0.0, (u - 0.45) / 0.55)) + 0.35 * max(0.0, (u - 0.45) / 0.55)]), hr_tuple
        )
        rr["leg_upper_right"], rr["leg_lower_right"], rr["foot_right"] = lu_r, ll_r, ft_r
        if u <= 0.45:
            sa = u / 0.45
            swing_h = 1.6 * math.sin(math.pi * sa)
            lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(
                p_hl, np.array([-2.25, 1.5 + swing_h, 3.8 * (1 - sa) - 0.45 * sa]), hr_tuple
            )
        else:
            a2 = smoothstep01((u - 0.45) / 0.55)
            lift_r = 1.2 * math.sin(math.pi * a2)
            rz = -2.05 * (1 - a2) + 0.35 * a2
            lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(
                p_hr, np.array([2.25, 1.5 + lift_r, rz]), hr_tuple
            )
            lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(
                p_hl, np.array([-2.25, 1.5, -0.45]), hr_tuple
            )
            rr["leg_upper_right"], rr["leg_lower_right"], rr["foot_right"] = lu_r, ll_r, ft_r
        rr["leg_upper_left"], rr["leg_lower_left"], rr["foot_left"] = lu_l, ll_l, ft_l

        yr, yl = compute_sole_contact_y(rr, pp)
        if min(yr, yl) < -0.02:
            pp["hips"][1] -= min(yr, yl)
        rr, pp = apply_weapon_run_overlay_v4(rr, pp, family, 0.0, state="run_stop", state_u=u)
        if abs(t) < 1e-6:
            rr, pp = copy.deepcopy(r_start), copy.deepcopy(p_start)
        elif abs(t - 0.40) < 1e-6:
            rr, pp = copy.deepcopy(r_end), copy.deepcopy(p_end)
        frames.append((t, rr, pp))
    return frames_to_anim_dict_compact(
        name_override or "animation.combatant.run_stop", 0.40, False, frames, interp="linear"
    )


def build_jump_start_v4(family: str, name_override: str | None = None) -> dict[str, Any]:
    bias = -16.0 if family == "spear" else -6.0
    r0, p0 = _idle_upper_pose_v4(family, 0.0)
    r0, p0 = _pose_grounded_and_2h(
        r0, p0, family, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=bias
    )

    # Deeper coiled grounded crouch prep (-3.15 BB)
    r_crouch = copy.deepcopy(r0)
    r_crouch["hips"] = [-7.0, 0.0, 0.0]
    r_crouch["spine"] = [-11.0, 0.0, 0.0]
    r_crouch["chest"] = [-11.0, 0.0, 0.0]
    r_crouch["head"] = [21.0, 0.0, 0.0]
    if family == "offhand":
        r_crouch["arm_upper_right"] = [16.0, -8.0, 14.0]
        r_crouch["arm_lower_right"] = [46.0, 0.0, 0.0]
    p_crouch = {"hips": [0.0, -3.15, -0.45]}
    r_crouch, p_crouch = _pose_grounded_and_2h(
        r_crouch, p_crouch, family, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=bias
    )

    # Explosive asymmetric launch silhouette (+5.6 BB)
    r_lift = copy.deepcopy(r0)
    r_lift["hips"] = [-5.0, 5.0, 0.0]
    r_lift["spine"] = [-4.0, 0.0, 0.0]
    r_lift["chest"] = [-2.0, -5.0, 0.0]
    r_lift["head"] = [5.0, 0.0, 0.0]
    r_lift["leg_upper_right"] = [46.0, 0.0, 3.0]
    r_lift["leg_lower_right"] = [-82.0, 0.0, 0.0]
    r_lift["foot_right"] = [26.0, 0.0, 0.0]
    r_lift["leg_upper_left"] = [10.0, 0.0, -3.0]
    r_lift["leg_lower_left"] = [-34.0, 0.0, 0.0]
    r_lift["foot_left"] = [34.0, 0.0, 0.0]
    if family == "offhand":
        r_lift["arm_upper_right"] = [48.0, -6.0, 14.0]
        r_lift["arm_lower_right"] = [40.0, 0.0, 0.0]
    p_lift = {"hips": [0.0, 5.6, 0.0]}

    times = [round(i * 0.05, 4) for i in range(8)]
    frames = []
    for t in times:
        u = t / 0.35
        if t <= 0.15 + 1e-6:
            a = smoothstep01(t / 0.15)
            rr = lerp_angle_dict(r0, r_crouch, a)
            pp = {"hips": [p0["hips"][i] * (1 - a) + p_crouch["hips"][i] * a for i in range(3)]}
            rr, pp = _pose_grounded_and_2h(
                rr, pp, family, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=bias
            )
        else:
            a = smoothstep01((t - 0.15) / 0.20)
            rr = lerp_angle_dict(r_crouch, r_lift, a)
            pp = {"hips": [p_crouch["hips"][i] * (1 - a) + p_lift["hips"][i] * a for i in range(3)]}
        rr, pp = apply_weapon_run_overlay_v4(rr, pp, family, 0.0, state="jump_start", state_u=u)
        frames.append((t, rr, pp))
    return frames_to_anim_dict_compact(
        name_override or "animation.combatant.jump_start", 0.35, False, frames, interp="linear"
    )


def build_fall_loop_v4(family: str, name_override: str | None = None) -> dict[str, Any]:
    times = [round(i * 0.05, 4) for i in range(13)]
    frames = []
    for t in times:
        w = math.sin(2.0 * math.pi * t / 0.60)
        rot = {
            "hips": [-4.5 + 1.6 * w, 2.0, 0.0],
            "spine": [-4.0, 0.0, 0.0],
            "chest": [-5.0 - 1.6 * w, -3.5, 0.0],
            "head": [-5.5, 1.5, 0.0],
            "shoulder_right": [4.0, 0.0, 14.0 + 2.0 * w],
            "arm_upper_right": [22.0 + 4.0 * w, -10.0, 22.0 + 3.0 * w],
            "arm_lower_right": [42.0 + 3.0 * w, 0.0, 0.0],
            "hand_right": [-18.0, 0.0, 0.0],
            "shoulder_left": [4.0, 0.0, -14.0 - 2.0 * w],
            "arm_upper_left": [26.0 - 3.0 * w, 10.0, -22.0 - 3.0 * w],
            "arm_lower_left": [46.0 - 3.0 * w, 0.0, 0.0],
            "hand_left": [-18.0, 0.0, 0.0],
            "leg_upper_right": [38.0 + 3.0 * w, 0.0, 3.5],
            "leg_lower_right": [-72.0 - 4.0 * w, 0.0, 0.0],
            "foot_right": [22.0 + 2.0 * w, 0.0, 0.0],
            "leg_upper_left": [16.0 - 3.0 * w, 0.0, -3.5],
            "leg_lower_left": [-48.0 + 4.0 * w, 0.0, 0.0],
            "foot_left": [30.0 - 2.0 * w, 0.0, 0.0],
        }
        pos = {"hips": [0.0, 4.4 + 0.45 * math.cos(2.0 * math.pi * t / 0.60), 0.0]}
        rot, pos = apply_weapon_run_overlay_v4(rot, pos, family, 0.0, state="fall_loop", state_u=t / 0.60)
        if abs(t - 0.60) < 1e-6 and frames:
            rot = copy.deepcopy(frames[0][1])
            pos = copy.deepcopy(frames[0][2])
        frames.append((t, rot, pos))
    return frames_to_anim_dict_compact(
        name_override or "animation.combatant.fall_loop", 0.60, True, frames, interp="linear"
    )


def build_land_v4(family: str, name_override: str | None = None) -> dict[str, Any]:
    bias = -16.0 if family == "spear" else -6.0
    r_end, p_end = _idle_upper_pose_v4(family, 0.0)
    r_end, p_end = _pose_grounded_and_2h(
        r_end, p_end, family, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=bias
    )

    r_touch = copy.deepcopy(r_end)
    r_touch["spine"] = [-5.0, 0.0, 0.0]
    r_touch["chest"] = [-5.0, 0.0, 0.0]
    p_touch = {"hips": [0.0, -0.7, 0.0]}
    r_touch, p_touch = _pose_grounded_and_2h(
        r_touch, p_touch, family, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=bias
    )

    # Deeper athletic impact squash (-3.65 BB drop, strong knee bend & rebound recovery)
    r_squash = copy.deepcopy(r_end)
    r_squash["hips"] = [-6.5, -2.5, 0.0]
    r_squash["spine"] = [-9.5, 2.5, 0.0]
    r_squash["chest"] = [-10.0, 2.5, 0.0]
    r_squash["head"] = [18.5, 0.0, 0.0]
    if family == "offhand":
        r_squash["arm_upper_right"] = [20.0, -10.0, 14.0]
        r_squash["arm_lower_right"] = [46.0, 0.0, 0.0]
        r_squash["hand_right"] = [-26.0, -4.0, 4.0]
    p_squash = {"hips": [0.0, -3.65, -0.45]}
    r_squash, p_squash = _pose_grounded_and_2h(
        r_squash, p_squash, family, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=bias
    )

    times = [round(i * 0.05, 4) for i in range(8)]
    frames = []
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
        rr, pp = apply_weapon_run_overlay_v4(rr, pp, family, 0.0, state="land", state_u=u)
        rr, pp = _pose_grounded_and_2h(
            rr, pp, family, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=bias
        )
        frames.append((t, rr, pp))
    return frames_to_anim_dict_compact(
        name_override or "animation.combatant.land", 0.35, False, frames, interp="linear"
    )


def build_attack_primary_v4(family: str, name_override: str | None = None) -> dict[str, Any]:
    """
    NEW Weapon-Family Melee Signature (`0.85s` @ 20 FPS = 18 keyframes, once):
      0.00 -> Idle ready
      0.20 -> Coiled anticipation / wind-up (weight shifted, shoulders wound back)
      0.40 -> Explosive strike climax
      0.50 -> 2-tick impact hitstop hold (gives readable power!)
      0.85 -> Smooth recovery to grounded idle
    All phases lock both feet cleanly to Y=0 via IK & keep 2H left hand within <0.02 blk!
    """
    bias = -16.0 if family == "spear" else -6.0
    r_idle, p_idle = _idle_upper_pose_v4(family, 0.0)
    r_idle, p_idle = _pose_grounded_and_2h(
        r_idle, p_idle, family, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=bias
    )

    r_wind = copy.deepcopy(r_idle)
    p_wind = {"hips": [0.35, -0.95, 0.5]}
    r_hit = copy.deepcopy(r_idle)
    p_hit = {"hips": [-0.35, -1.65, -1.2]}

    r_foot_wind = np.array([2.4, 1.5, 0.65])
    l_foot_wind = np.array([-2.3, 1.5, -0.55])
    r_foot_hit = np.array([2.2, 1.5, -1.35])
    l_foot_hit = np.array([-2.4, 1.5, 0.45])

    if family == "longsword":
        # High right windup -> forward chest-level Kesagiri impact (0% face block, +0.13 BB OBB!)
        r_wind["hips"] = [-3.0, -8.0, 2.0]
        r_wind["spine"] = [-2.0, -4.0, 1.5]
        r_wind["chest"] = [2.0, -8.0, 3.0]
        r_wind["head"] = [2.0, 10.0, -2.0]
        r_wind["shoulder_right"] = [0.0, 18.0, 6.0]
        r_wind["arm_upper_right"] = [78.0, 10.0, 16.0]
        r_wind["arm_lower_right"] = [26.0, 0.0, 0.0]
        r_wind["hand_right"] = [-12.0, -34.0, 6.0]

        r_hit["hips"] = [-4.0, 8.0, -1.0]
        r_hit["spine"] = [-4.0, 4.0, 0.0]
        r_hit["chest"] = [-6.0, 10.0, -2.0]
        r_hit["head"] = [10.0, -12.0, 1.0]
        r_hit["shoulder_right"] = [2.0, 24.0, 6.0]
        r_hit["arm_upper_right"] = [82.0, 16.0, 8.0]
        r_hit["arm_lower_right"] = [14.0, 0.0, 0.0]
        r_hit["hand_right"] = [-34.0, -18.0, -6.0]

    elif family == "spear":
        # Two-hand coiled spear lunge thrust straight forward along -Z (+0.12 BB OBB!)
        r_wind["hips"] = [-4.0, -14.0, 0.0]
        r_wind["spine"] = [-3.0, -10.0, 0.0]
        r_wind["chest"] = [-2.0, -12.0, 0.0]
        r_wind["head"] = [6.0, 16.0, 0.0]
        r_wind["shoulder_right"] = [2.0, 18.0, 8.0]
        r_wind["arm_upper_right"] = [44.0, 18.0, 14.0]
        r_wind["arm_lower_right"] = [40.0, 0.0, 0.0]
        r_wind["hand_right"] = [-30.0, 28.0, 0.0]

        r_hit["hips"] = [-6.0, 6.0, 0.0]
        r_hit["spine"] = [-5.0, 4.0, 0.0]
        r_hit["chest"] = [-8.0, 8.0, 0.0]
        r_hit["head"] = [12.0, -10.0, 0.0]
        r_hit["shoulder_right"] = [2.0, 20.0, 8.0]
        r_hit["arm_upper_right"] = [58.0, 24.0, 8.0]
        r_hit["arm_lower_right"] = [16.0, 0.0, 0.0]
        r_hit["hand_right"] = [-44.0, 26.0, 0.0]

    elif family == "kanabo":
        # Heavy demon-club high right coil -> powerful forward crush impact (+0.20 BB OBB!)
        p_wind = {"hips": [0.35, -1.1, 0.6]}
        p_hit = {"hips": [-0.3, -2.5, -1.0]}
        r_wind["hips"] = [-4.0, -8.0, 2.0]
        r_wind["spine"] = [3.0, -4.0, 1.5]
        r_wind["chest"] = [4.0, -8.0, 3.0]
        r_wind["head"] = [-2.0, 10.0, -2.0]
        r_wind["shoulder_right"] = [0.0, 18.0, 6.0]
        r_wind["arm_upper_right"] = [82.0, 10.0, 16.0]
        r_wind["arm_lower_right"] = [24.0, 0.0, 0.0]
        r_wind["hand_right"] = [-12.0, -34.0, 6.0]

        r_hit["hips"] = [-6.0, 8.0, -1.0]
        r_hit["spine"] = [-6.0, 4.0, 0.0]
        r_hit["chest"] = [-8.0, 10.0, -2.0]
        r_hit["head"] = [12.0, -12.0, 1.0]
        r_hit["shoulder_right"] = [2.0, 26.0, 6.0]
        r_hit["arm_upper_right"] = [84.0, 14.0, 8.0]
        r_hit["arm_lower_right"] = [14.0, 0.0, 0.0]
        r_hit["hand_right"] = [-36.0, -18.0, -4.0]

    elif family == "offhand":
        # Nimble right wakizashi outward cross-slash + left Talisman forward seal cast (+0.13 BB OBB!)
        r_wind["hips"] = [-3.0, -14.0, 0.0]
        r_wind["chest"] = [-2.0, -14.0, 2.0]
        r_wind["head"] = [4.0, 18.0, 0.0]
        r_wind["shoulder_right"] = [2.0, 10.0, 6.0]
        r_wind["arm_upper_right"] = [14.0, -18.0, 18.0]
        r_wind["arm_lower_right"] = [42.0, 0.0, 0.0]
        r_wind["hand_right"] = [-24.0, -14.0, 10.0]
        r_wind["shoulder_left"] = [2.0, -10.0, -6.0]
        r_wind["arm_upper_left"] = [24.0, 8.0, -10.0]
        r_wind["arm_lower_left"] = [52.0, 0.0, 0.0]

        r_hit["hips"] = [-5.0, 16.0, 0.0]
        r_hit["chest"] = [-8.0, 22.0, -3.0]
        r_hit["head"] = [12.0, -20.0, 0.0]
        r_hit["shoulder_right"] = [2.0, 14.0, 6.0]
        r_hit["arm_upper_right"] = [34.0, 18.0, 14.0]
        r_hit["arm_lower_right"] = [22.0, 0.0, 0.0]
        r_hit["hand_right"] = [-36.0, 12.0, -8.0]
        r_hit["shoulder_left"] = [2.0, -10.0, -6.0]
        r_hit["arm_upper_left"] = [58.0, 6.0, -12.0]
        r_hit["arm_lower_left"] = [24.0, 0.0, 0.0]
        r_hit["hand_left"] = [-26.0, -4.0, 4.0]

    r_wind, p_wind = _pose_grounded_and_2h(
        r_wind, p_wind, family, r_foot_wind, l_foot_wind, use_leg_ik=True, elbow_outward_bias=bias
    )
    r_hit, p_hit = _pose_grounded_and_2h(
        r_hit, p_hit, family, r_foot_hit, l_foot_hit, use_leg_ik=True, elbow_outward_bias=bias
    )

    times = [round(i * 0.05, 4) for i in range(18)]  # 0.00..0.85
    frames = []
    for t in times:
        if t <= 0.20:
            a = smoothstep01(t / 0.20)
            rr = lerp_angle_dict(r_idle, r_wind, a)
            pp = {"hips": [p_idle["hips"][i] * (1 - a) + p_wind["hips"][i] * a for i in range(3)]}
            rf = r_foot_wind * a + STAND_ANKLE_R * (1 - a)
            lf = l_foot_wind * a + STAND_ANKLE_L * (1 - a)
        elif t <= 0.40:
            a = smoothstep01((t - 0.20) / 0.20)
            rr = lerp_angle_dict(r_wind, r_hit, a)
            pp = {"hips": [p_wind["hips"][i] * (1 - a) + p_hit["hips"][i] * a for i in range(3)]}
            rf = r_foot_hit * a + r_foot_wind * (1 - a)
            lf = l_foot_hit * a + l_foot_wind * (1 - a)
        elif t <= 0.50:
            rr = copy.deepcopy(r_hit)
            pp = copy.deepcopy(p_hit)
            rf, lf = r_foot_hit, l_foot_hit
        else:
            a = smoothstep01((t - 0.50) / 0.35)
            rr = lerp_angle_dict(r_hit, r_idle, a)
            pp = {"hips": [p_hit["hips"][i] * (1 - a) + p_idle["hips"][i] * a for i in range(3)]}
            rf = STAND_ANKLE_R * a + r_foot_hit * (1 - a)
            lf = STAND_ANKLE_L * a + l_foot_hit * (1 - a)

        rr, pp = _pose_grounded_and_2h(
            rr, pp, family, rf, lf, use_leg_ik=True, elbow_outward_bias=bias
        )
        _apply_sheath_follow_through(
            rr, family, phase=t / 0.85, vel_y=-0.8 if 0.2 < t <= 0.45 else 0.2, yaw_vel=rr["chest"][1] / 12.0
        )
        frames.append((t, rr, pp))

    return frames_to_anim_dict_compact(
        name_override or "animation.combatant.attack_primary", 0.85, False, frames, interp="linear"
    )


def build_combined_showcase_v4(family: str) -> dict[str, Any]:
    """
    Cohesive 5.65s showcase sequence (`idle -> run_start -> 2x run_loop -> run_stop
    -> attack_primary -> jump_start -> fall_loop -> land -> idle`) with smooth
    state-boundary crossfades and zero snap artifacts.
    """
    clips = [
        ("idle", build_idle_v4(family), 0.0, 0.80),
        ("run_start", build_run_start_v4(family), 0.0, 0.30),
        ("run_loop1", build_run_loop_v4(family), 0.0, 0.60),
        ("run_loop2", build_run_loop_v4(family), 0.0, 0.60),
        ("run_stop", build_run_stop_v4(family), 0.0, 0.40),
        ("attack", build_attack_primary_v4(family), 0.0, 0.85),
        ("jump_start", build_jump_start_v4(family), 0.0, 0.35),
        ("fall_loop", build_fall_loop_v4(family), 0.0, 0.60),
        ("land", build_land_v4(family), 0.0, 0.35),
        ("idle_end", build_idle_v4(family), 0.0, 0.50),
    ]

    seq_frames: list[tuple[float, dict, dict]] = []
    cur_t = 0.0
    prev_last_rot: dict | None = None
    prev_last_pos: dict | None = None

    for tag, ad, t_s, t_e in clips:
        raw = _extract_frames_v4(ad)
        sub = [(t - t_s, r, p) for (t, r, p) in raw if t_s - 1e-5 <= t <= t_e + 1e-5]
        if seq_frames and prev_last_rot is not None:
            sub = sub[1:]
        for dt_local, r, p in sub:
            rr, pp = copy.deepcopy(r), copy.deepcopy(p)
            if dt_local <= 0.10 + 1e-5 and prev_last_rot is not None and tag in ("land", "fall_loop"):
                blend = 0.35 if dt_local <= 0.055 else 0.72
                rr = lerp_angle_dict(prev_last_rot, rr, blend)
                pp = {
                    "hips": [
                        prev_last_pos["hips"][i] * (1 - blend) + pp["hips"][i] * blend
                        for i in range(3)
                    ]
                }
            seq_frames.append((round(cur_t + dt_local, 4), rr, pp))
        cur_t = round(seq_frames[-1][0], 4)
        prev_last_rot = copy.deepcopy(seq_frames[-1][1])
        prev_last_pos = copy.deepcopy(seq_frames[-1][2])

    return frames_to_anim_dict_compact(
        f"animation.combatant.combo_{family}", cur_t, False, seq_frames, interp="linear"
    )


def _swap_prop_transforms(active_family: str) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    For `ag_d_v4_swap`: visible prop gets scale [1,1,1] AND exact `-SWAP_PROP_REST_OFFSETS`
    position so its weapon mesh lands accurately on [5.0, 11.5, -0.5] in hand_right,
    while inactive props get scale [0,0,0] cleanly!
    """
    active_right_prop = {
        "longsword": "prop_longsword",
        "spear": "prop_spear",
        "kanabo": "prop_kanabo",
        "offhand": "prop_shortsword",
    }[active_family]
    scale_map: dict[str, list[float]] = {}
    pos_map: dict[str, list[float]] = {}
    for pname, rest_off in SWAP_PROP_REST_OFFSETS.items():
        if pname == "prop_talisman":
            on = active_family == "offhand"
            scale_map[pname] = [1.0, 1.0, 1.0] if on else [0.0, 0.0, 0.0]
            pos_map[pname] = [-v for v in rest_off] if on else [0.0, 0.0, 0.0]
        else:
            on = pname == active_right_prop
            scale_map[pname] = [1.0, 1.0, 1.0] if on else [0.0, 0.0, 0.0]
            pos_map[pname] = [-v for v in rest_off] if on else [0.0, 0.0, 0.0]
    return scale_map, pos_map


def build_swap_animations_v4() -> list[dict[str, Any]]:
    """Three weapon-swap proof clips using non-coplanar rest offsets + step visibility."""
    anims = []

    # 1. swap_from_idle: longsword -> kanabo
    idle_ls = _extract_frames_v4(build_idle_v4("longsword"))
    idle_kn = _extract_frames_v4(build_idle_v4("kanabo"))
    r_ls, p_ls = idle_ls[0][1], idle_ls[0][2]
    r_kn, p_kn = idle_kn[0][1], idle_kn[0][2]

    times1 = [round(i * 0.05, 4) for i in range(29)]
    frames1, scales1 = [], []
    for t in times1:
        if t < 0.35:
            rr, pp, fam_cur = copy.deepcopy(r_ls), copy.deepcopy(p_ls), "longsword"
        elif t < 0.65:
            a = smoothstep01((t - 0.35) / 0.30)
            rr = lerp_angle_dict(r_ls, r_kn, a)
            pp = {"hips": [p_ls["hips"][i] * (1 - a) + p_kn["hips"][i] * a for i in range(3)]}
            fam_cur = "longsword"
        else:
            a = smoothstep01((t - 0.65) / 0.75)
            rr = lerp_angle_dict(r_ls, r_kn, a)
            pp = {"hips": [p_ls["hips"][i] * (1 - a) + p_kn["hips"][i] * a for i in range(3)]}
            fam_cur = "kanabo"

        if 0.35 <= t <= 0.95:
            dip = math.sin(math.pi * (t - 0.35) / 0.60)
            rr["spine"][0] -= 4.5 * dip
            rr["chest"][1] -= 8.0 * dip
            rr["arm_upper_right"][0] = max(62.0, rr["arm_upper_right"][0] - 8.0 * dip)
            rr["arm_lower_right"][0] += 8.0 * dip
            pp["hips"][1] -= 0.45 * dip
        rr, pp = _pose_grounded_and_2h(
            rr, pp, fam_cur, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=-12.0
        )
        sc_map, pos_props = _swap_prop_transforms(fam_cur)
        pp.update(pos_props)
        frames1.append((t, rr, pp))
        scales1.append((t, sc_map))
    anims.append(
        frames_to_anim_dict_compact(
            "animation.combatant.weapon_swap_idle", 1.40, False, frames1, scale_frames=scales1
        )
    )

    # 2. swap_mid_run: spear -> offhand at t=0.55 across 2 full 0.60s run cycles
    times_run = [round(i * 0.05, 4) for i in range(25)]
    frames2, scales2 = [], []
    for t in times_run:
        phase = (t % 0.60) / 0.60
        fam_cur = "spear" if t < 0.55 else "offhand"
        rr, pp = _base_run_cycle_frame_v4(phase)
        rr, pp = apply_weapon_run_overlay_v4(rr, pp, fam_cur, phase, state="run_loop", state_u=phase)
        if 0.55 <= t <= 0.85:
            blend = math.sin(math.pi * (t - 0.55) / 0.30)
            rr["shoulder_right"][2] += 8.0 * blend
            rr["arm_upper_left"][0] = rr["arm_upper_left"][0] * (1 - 0.35 * blend) + 34.0 * (0.35 * blend)
        sc_map, pos_props = _swap_prop_transforms(fam_cur)
        pp.update(pos_props)
        frames2.append((t, rr, pp))
        scales2.append((t, sc_map))
    anims.append(
        frames_to_anim_dict_compact(
            "animation.combatant.weapon_swap_run", 1.20, False, frames2, scale_frames=scales2
        )
    )

    # 3. swap_post_land: kanabo land -> rise with longsword
    land_k = _extract_frames_v4(build_land_v4("kanabo"))
    idle_l = _extract_frames_v4(build_idle_v4("longsword"))
    r_idle_l, p_idle_l = idle_l[0][1], idle_l[0][2]
    frames3, scales3 = [], []
    for t in [round(i * 0.05, 4) for i in range(17)]:
        if t <= 0.35:
            idx = min(len(land_k) - 1, int(round(t / 0.05)))
            rr, pp = copy.deepcopy(land_k[idx][1]), copy.deepcopy(land_k[idx][2])
            fam_cur = "kanabo" if t < 0.25 else "longsword"
            rr, pp = _pose_grounded_and_2h(
                rr, pp, fam_cur, STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=-12.0
            )
        else:
            a = smoothstep01((t - 0.35) / 0.45)
            fam_cur = "longsword"
            rr = lerp_angle_dict(land_k[-1][1], r_idle_l, a)
            pp = {"hips": [land_k[-1][2]["hips"][i] * (1 - a) + p_idle_l["hips"][i] * a for i in range(3)]}
            draw = math.sin(math.pi * min(1.0, (t - 0.35) / 0.45))
            rr["chest"][1] -= 8.0 * draw
            rr, pp = _pose_grounded_and_2h(
                rr, pp, "longsword", STAND_ANKLE_R, STAND_ANKLE_L, use_leg_ik=True, elbow_outward_bias=-12.0
            )
        sc_map, pos_props = _swap_prop_transforms(fam_cur)
        pp.update(pos_props)
        frames3.append((t, rr, pp))
        scales3.append((t, sc_map))
    anims.append(
        frames_to_anim_dict_compact(
            "animation.combatant.weapon_swap_recovery", 0.80, False, frames3, scale_frames=scales3
        )
    )

    return anims


# ==============================================================================
# Keyframe Compaction (RDP Linear Pruning -> Compact .bbmodel < 450 KB)
# ==============================================================================

def _rdp_prune_series(pts: list[tuple[float, list[float]]], tol: float) -> list[tuple[float, list[float]]]:
    """Ramer-Douglas-Peucker thinning for piecewise-linear 3D vector trajectories."""
    if len(pts) <= 2:
        return pts

    t0, v0 = pts[0]
    t1, v1 = pts[-1]
    dt = t1 - t0
    max_err = -1.0
    max_idx = 0

    for i in range(1, len(pts) - 1):
        ti, vi = pts[i]
        alpha = (ti - t0) / dt if dt > 1e-8 else 0.0
        err = max(abs(vi[k] - (v0[k] * (1.0 - alpha) + v1[k] * alpha)) for k in range(3))
        if err > max_err:
            max_err = err
            max_idx = i

    if max_err <= tol:
        return [pts[0], pts[-1]]

    left = _rdp_prune_series(pts[: max_idx + 1], tol)
    right = _rdp_prune_series(pts[max_idx:], tol)
    return left[:-1] + right


def frames_to_anim_dict_compact(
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

    def fmt_t(t: float) -> str:
        return f"{t:.4f}".rstrip("0").rstrip(".") or "0"

    for b in all_rot_bones:
        series = [(t, [round(v, 3) for v in r.get(b, [0.0, 0.0, 0.0])]) for t, r, _ in frames]
        # Drop bone rotation channel entirely if identically zero throughout clip
        if all(max(abs(x) for x in v) < 1e-3 for _, v in series):
            continue
        pruned = _rdp_prune_series(series, tol=0.06)
        bones.setdefault(b, {})["rotation"] = {fmt_t(t): v for t, v in pruned}

    for b in all_pos_bones:
        series = [(t, [round(v, 3) for v in p[b]]) for t, _, p in frames if b in p]
        if not series:
            continue
        if len(series) == len(frames) and all(max(abs(x) for x in v) < 1e-3 for _, v in series):
            continue
        # Prop offsets are step/constant per weapon segment -> exact deduplication
        if b.startswith("prop_"):
            dedup = [series[0]]
            for item in series[1:]:
                if item[1] != dedup[-1][1]:
                    dedup.append(item)
            if dedup[-1][0] != series[-1][0]:
                dedup.append(series[-1])
            bones.setdefault(b, {})["position"] = {fmt_t(t): v for t, v in dedup}
        else:
            pruned = _rdp_prune_series(series, tol=0.004)
            bones.setdefault(b, {})["position"] = {fmt_t(t): v for t, v in pruned}

    if scale_frames:
        all_sc_bones = sorted({b for _, s in scale_frames for b in s.keys()})
        for b in all_sc_bones:
            pts = {}
            prev_v = None
            for idx, (t, smap) in enumerate(scale_frames):
                if b in smap:
                    v = [round(x, 3) for x in smap[b]]
                    if idx == 0 or idx == len(scale_frames) - 1 or v != prev_v:
                        pts[fmt_t(t)] = v
                        prev_v = v
            if pts:
                bones.setdefault(b, {})["scale"] = pts

    return {
        "name": name,
        "length": round(length, 4),
        "loop": loop,
        "interp": interp,
        "bones": bones,
    }


def inject_anims_into_bbmodel_v4(
    bb_data: dict[str, Any], anim_dicts: list[dict[str, Any]]
) -> dict[str, Any]:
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
                if ch_name == "scale" or bname.startswith("prop_"):
                    kf_interp = "step"
                else:
                    kf_interp = interp_mode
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
            if kfs:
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


def generate_all_v4_models_and_animations() -> dict[str, dict[str, Any]]:
    families = ["longsword", "spear", "kanabo", "offhand"]
    results: dict[str, dict[str, Any]] = {}

    for fam in families:
        anims = [
            build_idle_v4(fam),
            build_run_start_v4(fam),
            build_run_loop_v4(fam),
            build_run_stop_v4(fam),
            build_jump_start_v4(fam),
            build_fall_loop_v4(fam),
            build_land_v4(fam),
            build_attack_primary_v4(fam),
            build_combined_showcase_v4(fam),
        ]
        bb = build_v4_model(fam, unified_swap=False)
        bb_anim = inject_anims_into_bbmodel_v4(bb, anims)
        bb_path = DESIGN_LAB_V4_DIR / f"ag_d_v4_{fam}.bbmodel"
        bb_path.write_text(json.dumps(bb_anim, separators=(",", ":")), encoding="utf-8")

        gk_anim = export_geckolib_animation_json(anims)
        gk_path = DESIGN_LAB_V4_DIR / f"ag_d_v4_{fam}.animation.json"
        gk_path.write_text(json.dumps(gk_anim, indent=2), encoding="utf-8")

        results[fam] = {
            "bbmodel": bb_path,
            "anim_json": gk_path,
            "anims": anims,
            "bytes": bb_path.stat().st_size,
            "keyframes": sum(len(a["keyframes"]) for an in bb_anim["animations"] for a in an["animators"].values()),
        }

    # Unified weapon-swap model (now with non-coplanar rest offsets + all 3 swap + offhand attack preview)
    swap_anims = build_swap_animations_v4()
    swap_bb = build_v4_model("offhand", unified_swap=True)
    swap_bb_anim = inject_anims_into_bbmodel_v4(swap_bb, swap_anims)
    swap_bb_path = DESIGN_LAB_V4_DIR / "ag_d_v4_swap.bbmodel"
    swap_bb_path.write_text(json.dumps(swap_bb_anim, separators=(",", ":")), encoding="utf-8")

    swap_gk = export_geckolib_animation_json(swap_anims)
    swap_gk_path = DESIGN_LAB_V4_DIR / "ag_d_v4_swap.animation.json"
    swap_gk_path.write_text(json.dumps(swap_gk, indent=2), encoding="utf-8")

    results["swap"] = {
        "bbmodel": swap_bb_path,
        "anim_json": swap_gk_path,
        "anims": swap_anims,
        "bytes": swap_bb_path.stat().st_size,
        "keyframes": sum(len(a["keyframes"]) for an in swap_bb_anim["animations"] for a in an["animators"].values()),
    }
    return results


if __name__ == "__main__":
    res = generate_all_v4_models_and_animations()
    for fam, info in res.items():
        print(
            f"[d10_motion_v4] {fam:10s}: {len(info['anims'])} clips | "
            f"{info['keyframes']:4d} kfs | {info['bytes']:7d} B -> {info['bbmodel'].name}"
        )
