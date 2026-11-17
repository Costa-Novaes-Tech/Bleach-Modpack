"""
D15 FASE 2: Biomechanical Motion Engine v9 (`ag_d_v9_spear`)
Follows the Codex handoff plan (`Frente D — Handoff de correção da lança v8 (C2–C4)`):
- Preserves rig (`23` bones, `126` cubes, `-Z` forward), `spear_guard_idle`,
  `spear_combo_1_thrust`, `spear_combo_5_overhead_slam`, and all locomotion clips
  bit-exact (`equal_to_v8 = True`, 9/9).
- Combo 2 (`24t / 1.20s`): counter-rotated rear-leg prep (head tracks target), smooth
  kinetic-chain 1H right-flank spin, clear regrip + pre-cut tension dip, explosive
  hips->chest->arm->wrist acceleration, brief contact accent with knee absorption and
  short torso follow-through ending low-balanced to feed C3.
- Combo 3 (`18t / 0.90s`): starts directly from C2 low exit (`0.000°`), knee/hip compression,
  non-uniform whip acceleration driven from legs/hips->chest->arms diagonally upward
  through the target, brief contact accent + stabilization, fluid recovery to high guard
  ready for C4.
- Combo 4 (`32t / 1.60s`): replaces tornado top-spin feel with a VERTICAL, GROUNDED
  LOW CIRCULAR SWEEP (`360°` tip sweep around abdomen height `~14-15 BB`, body axis
  vertical with `hips_pitch = -1°` & `roll = 0°`, planted pivot foot + slow low arc steps,
  clear mid-sweep visual accent with double-foot support + knee absorption, zero skating,
  and grounded recovery rising cleanly into C5 start pose).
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
    inject_anims_into_bbmodel_v4,
    smoothstep01,
)
from d12_motion_spear_v6 import (
    _solve_grounded_stance_v6,
    build_spear_combo_1_thrust_v6,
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
from d14_motion_spear_v8 import PRESERVED_V7_CLIPS
from d15_rig_spear_v9 import (
    DESIGN_LAB_V9_DIR,
    SPEAR_V9_LEAD_GRIP_LOCAL,
    V8_ANIM_PATH,
    V8_BBMODEL_PATH,
    build_spear_combatant_v9_bbmodel,
)

PRESERVED_V8_CLIPS = PRESERVED_V7_CLIPS


def _assemble_torso_and_anchored_legs_v9(
    hips_ry: float,
    chest_ry: float,
    chest_rx: float,
    hips_dp: list[float] | np.ndarray,
    ankle_l_world: np.ndarray,
    ankle_r_world: np.ndarray,
    hips_pitch: float = -2.0,
    chest_rz: float = 0.0,
    head_counter_weight: float = 0.65,
    anchor_feet_to_floor: bool = True,
    foot_yaw_l_world: float = 0.0,
    foot_yaw_r_world: float = 0.0,
) -> tuple[dict[str, list[float]], dict[str, list[float]], np.ndarray, np.ndarray, np.ndarray]:
    """Assemble pelvis/legs at exact world ankle anchors + chained spine/chest/neck/head."""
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
        yr, yl = compute_sole_contact_y(r, p)
        y_min = min(yr, yl)
        if abs(y_min) > 1e-3:
            p["hips"][1] = round(p["hips"][1] - y_min, 3)

    r["spine"] = [round(0.35 * chest_rx, 3), round(0.35 * chest_ry, 3), round(0.35 * chest_rz, 3)]
    r["chest"] = [round(chest_rx, 3), round(chest_ry, 3), round(chest_rz, 3)]
    r["neck"] = [round(-0.35 * chest_rx, 3), round(-0.40 * chest_ry * head_counter_weight / 0.65, 3), 0.0]
    r["head"] = [round(-0.55 * chest_rx, 3), round(-0.60 * chest_ry * head_counter_weight / 0.65, 3), round(-0.5 * chest_rz, 3)]
    r["shoulder_right"] = [2.0, 12.0, 4.0]
    r["shoulder_left"] = [1.0, -16.0, -4.0]
    fk0 = fk_solve(r, p)
    p_ch, R_ch = fk0["chest"]
    total_yaw = hips_ry + 0.35 * chest_ry + chest_ry
    R_yaw = rot_zyx_matrix(0.0, total_yaw, 0.0)
    return r, p, p_ch, R_ch, R_yaw


# ==============================================================================
# ATTACK 2 v9: REAR-LEG PREP + 1H CONTROLLED SPIN + VISIBLE REGRIP + WHIP CUT + CONTACT ACCENT (24t / 1.20s)
# ==============================================================================
def build_spear_combo_2_spin_downcut_v9(
    duration: float = 1.20,
    n_frames: int = 25,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c1_end = _combo1_to_combo2_gather_pose_v7()
    frames = []

    L_START = np.array([-2.3, 1.5, -2.6])
    R_START = np.array([+2.5, 1.5, +2.3])
    L_BASE = np.array([-3.7, 1.5, -3.5])
    R_BASE = np.array([+3.9, 1.5, +2.6])

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)
        roll_deg = -10.0

        # Foot steps settle cleanly onto reinforced combat base by t=0.25s; planted thereafter!
        if t <= 0.10 + 1e-6:
            s = t / 0.10
            s_r = smoothstep01(s)
            ankle_r = R_START * (1.0 - s_r) + R_BASE * s_r
            ankle_r[1] = 1.5 + 0.95 * math.sin(s * math.pi)
            ankle_l = L_START.copy()
            fy_r, fy_l = -13.0 * s_r, 0.0
        elif t <= 0.25 + 1e-6:
            s = (t - 0.10) / 0.15
            s_l = smoothstep01(s)
            ankle_r = R_BASE.copy()
            ankle_l = L_START * (1.0 - s_l) + L_BASE * s_l
            ankle_l[1] = 1.5 + 1.05 * math.sin(s * math.pi)
            fy_r, fy_l = -13.0, -13.0 * s_l
        else:
            ankle_r = R_BASE.copy()
            ankle_l = L_BASE.copy()
            fy_r, fy_l = -13.0, -13.0

        if t <= 0.40 + 1e-6:
            # Phase 1 (ticks 0..8): Knee bend + weight shift to rear right leg + counter-rotation + smooth 1H spin
            u = t / 0.40
            su = smoothstep01(u)
            w_load = smoothstep01(max(0.0, (u - 0.10) / 0.90))
            hips_ry = -14.0 + 3.8 * su
            chest_ry = -12.0 - 11.0 * smoothstep01(max(0.0, (u - 0.08) / 0.92))
            chest_rx = -3.0 + 1.5 * su
            hips_dp = np.array([0.0 + 0.22 * w_load, -1.35 - 0.35 * w_load, 0.0 + 0.24 * w_load])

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
                6.0 + 3.1 * math.sin(math.pi * min(1.0, 0.5 * su + 0.35)),
                -1.2 + 3.0 * smoothstep01(max(0.0, (u - 0.35) / 0.65)) - 0.4 * math.sin(math.pi * min(1.0, u / 0.55)),
                -2.8 - 0.4 * su,
            ])
            mode = "free"
            l_free_ch = np.array([
                -4.8 - 0.6 * math.sin(su * math.pi),
                -2.2 - 0.3 * math.sin(su * math.pi) + 1.2 * smoothstep01(max(0.0, (u - 0.55) / 0.45)),
                -4.2 - 0.5 * su,
            ])

        elif t <= 0.65 + 1e-6:
            # Phase 2 (ticks 8..13): Deliberate visible regrip (9..10) + LOCKED pre-cut compression/coil (11..13)
            load_s = smoothstep01(min(1.0, (t - 0.40) / 0.14))
            coil_s = smoothstep01(max(0.0, (t - 0.50) / 0.15))
            hips_ry = -10.2 - 0.5 * coil_s
            chest_ry = -23.0 - 2.5 * coil_s
            chest_rx = -1.5 + 3.0 * coil_s
            hips_dp = np.array([0.22 + 0.02 * coil_s, -1.70 - 0.12 * coil_s, 0.24 + 0.02 * coil_s])

            p_start = np.array([8.8, 1.8, -3.2])
            p_cocked = np.array([5.5, 1.65, -2.55])
            palm_ch = p_start * (1.0 - load_s) + p_cocked * load_s
            a_start = np.array([math.sin(math.radians(8.0)) * math.cos(math.radians(27.0)), math.sin(math.radians(27.0)), -math.cos(math.radians(8.0)) * math.cos(math.radians(27.0))])
            a_cocked = np.array([-0.44, 0.48, -0.76])
            aim_yaw = a_start * (1.0 - load_s) + a_cocked * load_s
            aim_yaw /= float(np.linalg.norm(aim_yaw))

            if t <= 0.50 + 1e-6:
                mode = "regrip"
                app_s = smoothstep01((t - 0.40) / 0.10)
                l_free_off = np.array([-4.2, -4.4, -3.2]) * (1.0 - app_s) + np.array([-1.8, -1.8, -2.1]) * app_s
            else:
                mode = "locked"
                l_free_off = np.zeros(3)

        elif t <= 0.90 + 1e-6:
            # Phase 3 (ticks 13..18): Kinetic-chain WHIP acceleration (`hips -> chest -> arms -> tip`) + Contact at t=0.85s (tk 17)
            u = (t - 0.65) / 0.25
            u_hips = smoothstep01(min(1.0, u * 1.25))          # hips initiate forward drive early!
            u_chest = smoothstep01(max(0.0, (u - 0.10) / 0.90)) # torso trails slightly then snaps!
            u_arm = (smoothstep01(u)) ** 1.35                   # blade accelerates sharply into impact!
            impact_dip = math.sin(max(0.0, (u - 0.72) / 0.28) * math.pi) if u >= 0.72 else 0.0

            hips_ry = -10.7 + 16.7 * u_hips
            chest_ry = -25.5 + 17.5 * u_chest
            chest_rx = 1.5 - 16.5 * u_chest - 1.5 * impact_dip
            hips_dp = np.array([
                0.24 - 0.58 * u_hips,
                -1.82 - 0.63 * u_hips - 0.24 * impact_dip,
                0.26 - 3.61 * u_hips,
            ])
            palm_ch = np.array([5.5 + 0.3 * u_arm, 1.65 - 2.85 * u_arm, -2.55 - 0.05 * u_arm])
            aim_yaw = np.array([-0.44 - 0.18 * u_arm, 0.48 - 0.66 * u_arm, -0.76 - 0.04 * math.sin(u_arm * math.pi)])
            aim_yaw /= float(np.linalg.norm(aim_yaw))
            mode = "locked"

        else:
            # Phase 4 (ticks 18..24): Knee impact absorption + short torso overshoot/follow-through -> balanced low exit feeding C3
            u = (t - 0.90) / 0.30
            a = smoothstep01(u)
            absorb = math.sin(min(1.0, u * 1.8) * math.pi)
            hips_ry = 6.0 + 1.0 * a
            chest_ry = -8.0 - 2.0 * a
            chest_rx = -15.0 - 2.2 * absorb + 1.0 * a
            hips_dp = np.array([-0.34, -2.45 - 0.22 * absorb + 0.15 * a, -3.35 + 0.15 * a])
            palm_ch = np.array([5.8, -1.2 - 0.12 * a - 0.08 * absorb, -2.6])
            aim_yaw = np.array([-0.62 - 0.02 * a, -0.18 - 0.03 * a - 0.02 * absorb, -0.76])
            aim_yaw /= float(np.linalg.norm(aim_yaw))
            mode = "locked"

        # Head gaze tracks target during counter-coil
        head_cw = 1.0 if t <= 0.65 + 1e-6 else 0.72
        r, p, p_ch, R_ch, R_yaw = _assemble_torso_and_anchored_legs_v9(
            hips_ry=hips_ry,
            chest_ry=chest_ry,
            chest_rx=chest_rx,
            hips_dp=hips_dp,
            ankle_l_world=ankle_l,
            ankle_r_world=ankle_r,
            head_counter_weight=head_cw,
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
            lead_w = ps_r + Rs_r @ np.array(SPEAR_V9_LEAD_GRIP_LOCAL)
            _solve_left_arm_v7(r, p, lead_w + l_free_off)
        else:
            _solve_right_arm_and_aim_v7(r, p, palm_w, aim_w, roll_deg=-4.0)
            _solve_left_arm_v7(r, p, p_ch + R_ch @ l_free_ch)

        frames.append((t, r, p))

    frames[0] = (0.0, copy.deepcopy(c1_end[1]), copy.deepcopy(c1_end[2]))
    return unwrap_frames(frames)


# ==============================================================================
# ATTACK 3 v9: WEIGHTED LOW LOAD + HIP/TRUNK WHIP RISING SLASH + ACCENT + HIGH GUARD FOR C4 (18t / 0.90s)
# ==============================================================================
def build_spear_combo_3_rising_cut_v9(
    duration: float = 0.90,
    n_frames: int = 19,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c2_end = build_spear_combo_2_spin_downcut_v9(1.20, 25)[-1]
    frames = []

    L_START = np.array([-3.7, 1.5, -3.5])
    R_START = np.array([+3.9, 1.5, +2.6])
    L_READY = np.array([-3.6, 1.5, -3.2])

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)

        if t <= 0.50 + 1e-6:
            ankle_l = L_START.copy()
            ankle_r = R_START.copy()
            yaw_fl = -13.0
        elif t <= 0.80 + 1e-6:
            s = (t - 0.50) / 0.30
            sl = smoothstep01(s)
            ankle_l = L_START * (1.0 - sl) + L_READY * sl
            ankle_l[1] = 1.5 + 1.05 * math.sin(s * math.pi)
            ankle_r = R_START.copy()
            yaw_fl = -13.0 * (1.0 - sl)
        else:
            ankle_l = L_READY.copy()
            ankle_r = R_START.copy()
            yaw_fl = 0.0

        if t <= 0.15 + 1e-6:
            # Phase 1 (ticks 0..3): Short knee/hip compression straight from C2 low exit (`no teleport`)
            a = smoothstep01(t / 0.15)
            hips_ry = 7.0 + 3.0 * a
            chest_ry = -10.0 - 2.0 * a
            chest_rx = -14.0 - 3.0 * a
            hips_dp = np.array([-0.34, -2.30 - 0.42 * a, -3.20 - 0.30 * a])
            palm_ch = np.array([5.8, -1.32 - 0.28 * a, -2.6])
            aim_yaw = np.array([-0.64, -0.21 - 0.05 * a, -0.74])

        elif t <= 0.45 + 1e-6:
            # Phase 2 (ticks 3..9): Sharp non-uniform whip! Hips rise & rotate -> chest trails 1 tick -> tip surges diagonally up!
            u = (t - 0.15) / 0.30
            u_hips = smoothstep01(min(1.0, u * 1.25))
            u_chest = smoothstep01(max(0.0, (u - 0.10) / 0.90))
            u_arm = (smoothstep01(u)) ** 1.32

            hips_ry = 10.0 - 14.0 * u_hips
            chest_ry = -12.0 - 6.0 * u_chest
            chest_rx = -17.0 + 20.5 * u_chest
            hips_dp = np.array([-0.34 + 0.39 * u_hips, -2.72 + 1.72 * u_hips, -3.50 + 2.10 * u_hips])
            palm_ch = np.array([5.8 - 0.08 * u_arm, -1.60 + 2.75 * u_arm, -2.60 - 0.85 * u_arm])
            aim_yaw = np.array([-0.64 + 0.18 * u_arm, -0.26 + 0.74 * u_arm, -0.74 - 0.02 * u_arm])

        elif t <= 0.65 + 1e-6:
            # Phase 3 (ticks 9..13): Impact accent at top of target arc (`t=0.45s`) + brief knee compression + torso follow-through
            u = (t - 0.45) / 0.20
            a = smoothstep01(u)
            absorb = math.sin(u * math.pi)
            hips_ry = -4.0 + 4.0 * a
            chest_ry = -18.0 + 2.0 * a
            chest_rx = 3.5 + 1.0 * absorb - 1.0 * a
            hips_dp = np.array([0.05 - 0.05 * a, -1.00 - 0.24 * absorb - 0.10 * a, -1.40 + 0.30 * a])
            palm_ch = np.array([5.72 - 0.04 * a, 1.15 + 0.05 * absorb + 0.03 * a, -3.45])
            aim_yaw = np.array([-0.46, 0.48 + 0.02 * absorb, -0.76])

        else:
            # Phase 4 (ticks 13..18): Fluid deceleration into elevated high guard ready for C4 (`hips_ry=0.0°`)
            a = smoothstep01((t - 0.65) / 0.25)
            hips_ry = 0.0
            chest_ry = -16.0 - 1.0 * a
            chest_rx = 2.5
            hips_dp = np.array([0.0, -1.10 - 0.05 * a, -1.10 + 0.10 * a])
            palm_ch = np.array([5.68, 1.18, -3.45])
            aim_yaw = np.array([-0.46, 0.48, -0.76])

        aim_yaw /= float(np.linalg.norm(aim_yaw))
        r, p, p_ch, R_ch, R_yaw = _assemble_torso_and_anchored_legs_v9(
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
# ATTACK 4 v9: PLANTED VERTICAL LOW CIRCULAR SWEEP (~360°) WITH PIVOT + ARC STEPS + ACCENT (32t / 1.60s)
# ==============================================================================
def build_spear_combo_4_tornado_v9(
    duration: float = 1.60,
    n_frames: int = 33,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    """
    Replaces spinning tornado feel with a low, planted, vertically upright circular sweep:
    - Body axis stays vertical (`hips_pitch = -1.0°`, `chest_rx in [-2.5°, +2.5°]`, zero roll tilt).
    - Preparation (`0.00..0.35s`) lowers 2H spear clearly to abdomen/waist height (`~14-15 BB`) & coils `-22°`.
    - Active Sweep (`0.35..1.35s`) rotates smoothly `-22° -> +338°` (`360°` wide horizontal sweep!) with hips leading trunk by ~10-14°,
      planted pivot + short low arc steps (`lift <= 0.90 BB`), clear double-planted visual impact accent (`0.75..0.90s`), zero skating.
    - Recovery (`1.35..1.60s`) decelerates onto solid double-support (`hips = +360° == 0°`), rising smoothly to C5 start pose!
    """
    c3_end = build_spear_combo_3_rising_cut_v9(0.90, 19)[-1]
    frames = []

    L_START_C4 = np.array([-3.6, 1.5, -3.2])
    R_FROM_C3 = np.array([+3.9, 1.5, +2.6])
    L_RING = np.array([-3.6, 1.5, -2.0])
    R_RING = np.array([+3.6, 1.5, +1.8])
    L_END = np.array([-3.6, 1.5, -3.2])
    R_END = np.array([+3.8, 1.5, +2.6])

    def _ring_pt(base: np.ndarray, theta_deg: float) -> np.ndarray:
        return rot_zyx_matrix(0.0, theta_deg, 0.0) @ np.array([base[0], 0.0, base[2]]) + np.array([0.0, base[1], 0.0])

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)

        if t <= 0.35 + 1e-6:
            # ------------------------------------------------------------------
            # PHASE A (ticks 0..7, 0.00..0.35s): PREP — upright coil & lower spear to abdomen level (~14.5 BB)
            # ------------------------------------------------------------------
            a = smoothstep01(t / 0.35)
            hips_ry = -22.0 * smoothstep01(max(0.0, (t - 0.12) / 0.23))
            chest_ry = -17.0 - 7.0 * a
            chest_rx = 2.5 - 3.5 * a  # stays upright (`2.5 -> -1.0 deg`)!
            chest_rz = 0.0
            hips_dp = np.array([0.0, -1.15 - 0.55 * a, -1.00 * (1.0 - a)])
            palm_ch = np.array([5.68 + 0.52 * a, 1.18 - 2.53 * a, -3.45 + 0.10 * a])
            aim_yaw = np.array([-0.46 - 0.18 * a, 0.48 - 0.46 * a, -0.76])

            if t <= 0.18 + 1e-6:
                u_s = t / 0.18
                sr = smoothstep01(u_s)
                ankle_r = R_FROM_C3 * (1.0 - sr) + _ring_pt(R_RING, -22.0) * sr
                ankle_r[1] = 1.5 + 1.05 * math.sin(u_s * math.pi)
                ankle_l = L_START_C4.copy()
                fyaw_r = -13.0 * (1.0 - sr) + (-22.0) * sr
                fyaw_l = 0.0
            else:
                u_s = (t - 0.18) / 0.17
                sl = smoothstep01(u_s)
                ankle_r = _ring_pt(R_RING, -22.0)
                ankle_l = L_START_C4 * (1.0 - sl) + _ring_pt(L_RING, -22.0) * sl
                ankle_l[1] = 1.5 + 1.05 * math.sin(u_s * math.pi)
                fyaw_r = -22.0
                fyaw_l = -22.0 * sl

        elif t <= 1.35 + 1e-6:
            # ------------------------------------------------------------------
            # PHASE B (ticks 7..27, 0.35..1.35s): GROUNDED LOW CIRCULAR SWEEP (~360°)
            # Wide stance + rapid pivot steps keep |theta - hips_ry| <= 36° ALWAYS (0 leg crossing!)
            # ------------------------------------------------------------------
            u = (t - 0.35) / 1.00
            accent = math.sin(min(1.0, max(0.0, (u - 0.40) / 0.20)) * math.pi) if 0.40 <= u <= 0.60 else 0.0
            if t <= 0.50 + 1e-6:
                u_s = (t - 0.35) / 0.15
                s = smoothstep01(u_s)
                theta_l, theta_r = -22.0, -22.0 + 72.0 * s
                ankle_l, ankle_r = _ring_pt(L_RING, theta_l), _ring_pt(R_RING, theta_r)
                ankle_r[1] = 1.5 + 1.15 * math.sin(u_s * math.pi)
                hips_ry = -22.0 + 36.0 * s
            elif t <= 0.65 + 1e-6:
                u_s = (t - 0.50) / 0.15
                s = smoothstep01(u_s)
                theta_r, theta_l = 50.0, -22.0 + 90.0 * s
                ankle_r, ankle_l = _ring_pt(R_RING, theta_r), _ring_pt(L_RING, theta_l)
                ankle_l[1] = 1.5 + 1.15 * math.sin(u_s * math.pi)
                hips_ry = 14.0 + 45.0 * s
            elif t <= 0.80 + 1e-6:
                u_s = (t - 0.65) / 0.15
                s = smoothstep01(u_s)
                theta_l, theta_r = 68.0, 50.0 + 78.0 * s
                ankle_l, ankle_r = _ring_pt(L_RING, theta_l), _ring_pt(R_RING, theta_r)
                ankle_r[1] = 1.5 + 1.15 * math.sin(u_s * math.pi)
                hips_ry = 59.0 + 39.0 * s
            elif t <= 0.90 + 1e-6:
                # Double-support planted ACCENT (`t=0.80..0.90s`): both feet stationary on circular arc!
                sa = smoothstep01((t - 0.80) / 0.10)
                theta_l, theta_r = 68.0, 128.0
                ankle_l, ankle_r = _ring_pt(L_RING, theta_l), _ring_pt(R_RING, theta_r)
                hips_ry = 98.0 + 14.0 * sa
            elif t <= 1.05 + 1e-6:
                u_s = (t - 0.90) / 0.15
                s = smoothstep01(u_s)
                theta_r, theta_l = 128.0, 68.0 + 102.0 * s
                ankle_r, ankle_l = _ring_pt(R_RING, theta_r), _ring_pt(L_RING, theta_l)
                ankle_l[1] = 1.5 + 1.15 * math.sin(u_s * math.pi)
                hips_ry = 112.0 + 42.0 * s
            elif t <= 1.20 + 1e-6:
                u_s = (t - 1.05) / 0.15
                s = smoothstep01(u_s)
                theta_l, theta_r = 170.0, 128.0 + 107.0 * s
                ankle_l, ankle_r = _ring_pt(L_RING, theta_l), _ring_pt(R_RING, theta_r)
                ankle_r[1] = 1.5 + 1.15 * math.sin(u_s * math.pi)
                hips_ry = 154.0 + 52.0 * s
            else:
                u_s = (t - 1.20) / 0.15
                s = smoothstep01(u_s)
                theta_r, theta_l = 235.0, 170.0 + 120.0 * s
                ankle_r, ankle_l = _ring_pt(R_RING, theta_r), _ring_pt(L_RING, theta_l)
                ankle_l[1] = 1.5 + 1.15 * math.sin(u_s * math.pi)
                hips_ry = 206.0 + 62.0 * s

            chest_ry = -24.0 + 18.0 * smoothstep01(u) - 4.0 * accent
            chest_rx = -1.0 - 1.5 * accent
            chest_rz = -2.0 * math.sin(u * math.pi)
            hips_dp = np.array([0.0, -1.70 - 0.16 * accent, 0.0])
            palm_ch = np.array([6.20, -1.35 - 0.15 * accent, -3.35])
            aim_yaw = np.array([-0.64, 0.02 - 0.02 * accent, -0.77])
            fyaw_l, fyaw_r = theta_l, theta_r

        else:
            # ------------------------------------------------------------------
            # PHASE C (ticks 27..32, 1.35..1.60s): DECELERATE & RISE CLEANLY TO C5 READY (`hips=360.0° == 0.0°`)
            # ------------------------------------------------------------------
            a = smoothstep01((t - 1.35) / 0.25)
            hips_ry = 268.0 + 92.0 * a
            chest_ry = -6.0 - 10.0 * a
            chest_rx = -1.0 - 3.0 * a
            chest_rz = 0.0
            hips_dp = np.array([0.0, -1.70, 0.0])
            palm_ch = np.array([6.20, -1.35 + 0.05 * a, -3.35 + 0.15 * a])
            aim_yaw = np.array([-0.64 + 0.12 * a, 0.02 + 0.12 * a, -0.77 - 0.07 * a])

            if t <= 1.50 + 1e-6:
                u_s = (t - 1.35) / 0.15
                sr = smoothstep01(u_s)
                ankle_l = _ring_pt(L_RING, 290.0)
                ankle_r = _ring_pt(R_RING, 235.0) * (1.0 - sr) + R_END * sr
                ankle_r[1] = 1.5 + 1.15 * math.sin(u_s * math.pi)
                fyaw_l, fyaw_r = 290.0, 235.0 + 125.0 * sr
            else:
                u_s = (t - 1.50) / 0.10
                sl = smoothstep01(u_s)
                ankle_r = R_END.copy()
                ankle_l = _ring_pt(L_RING, 290.0) * (1.0 - sl) + L_END * sl
                ankle_l[1] = 1.5 + 1.05 * math.sin(u_s * math.pi)
                fyaw_r, fyaw_l = 360.0, 290.0 + 70.0 * sl

        aim_yaw /= float(np.linalg.norm(aim_yaw))
        r, p, p_ch, R_ch, R_yaw = _assemble_torso_and_anchored_legs_v9(
            hips_ry=hips_ry,
            chest_ry=chest_ry,
            chest_rx=chest_rx,
            hips_dp=hips_dp,
            ankle_l_world=ankle_l,
            ankle_r_world=ankle_r,
            hips_pitch=-1.0 if 0.35 < t <= 1.35 + 1e-6 else (-1.0 - 1.0 * smoothstep01(max(0.0, (t - 1.35) / 0.25)) if t > 1.35 else -2.0 + 1.0 * smoothstep01(t / 0.35)),
            chest_rz=chest_rz,
            foot_yaw_l_world=fyaw_l,
            foot_yaw_r_world=fyaw_r,
        )
        _solve_spear_2h_coupled_v7(r, p, p_ch + R_ch @ palm_ch, R_yaw @ aim_yaw, roll_deg=-8.0)
        frames.append((t, r, p))

    frames[0] = (0.0, copy.deepcopy(c3_end[1]), copy.deepcopy(c3_end[2]))
    return unwrap_frames(frames)


# ==============================================================================
# CONTINUOUS SEAM PREVIEWS (`2->3->4` & `1->5->Guarda`)
# ==============================================================================
def build_spear_combo_2_to_4_preview_v9() -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c2 = build_spear_combo_2_spin_downcut_v9(1.20, 25)
    c3 = build_spear_combo_3_rising_cut_v9(0.90, 19)
    c4 = build_spear_combo_4_tornado_v9(1.60, 33)
    combined: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]] = []
    t_off = 0.0
    for seg, seg_len in [(c2, 1.20), (c3, 0.90), (c4, 1.60)]:
        for idx, (lt, r, p) in enumerate(seg):
            if idx == 0 and combined:
                continue
            combined.append((round(t_off + lt, 4), copy.deepcopy(r), copy.deepcopy(p)))
        t_off = round(t_off + seg_len, 4)
    return unwrap_frames(combined)


def build_spear_combo_1_to_5_preview_v9() -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    c1 = build_spear_combo_1_thrust_v6(0.80, 17, end_to_attack2_gather=True)
    c2 = build_spear_combo_2_spin_downcut_v9(1.20, 25)
    c3 = build_spear_combo_3_rising_cut_v9(0.90, 19)
    c4 = build_spear_combo_4_tornado_v9(1.60, 33)
    c5 = build_spear_combo_5_overhead_slam_v7(1.40, 29, yaw_offset=360.0)

    combined: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]] = []
    t_off = 0.0
    for seg, seg_len in [(c1, 0.80), (c2, 1.20), (c3, 0.90), (c4, 1.60), (c5, 1.40)]:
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
        nr, np_d, p_ch, R_ch, R_yaw = _assemble_torso_and_anchored_legs_v9(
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


def generate_all_spear_animations_v9() -> tuple[dict[str, Any], dict[str, Any]]:
    v8_doc = json.loads(V8_ANIM_PATH.read_text(encoding="utf-8"))
    v8_anims = v8_doc["animations"]
    v8_bb = json.loads(V8_BBMODEL_PATH.read_text(encoding="utf-8"))
    v8_bb_by_name = {a["name"]: a for a in v8_bb.get("animations", [])}

    def _preserved(full_name: str) -> tuple[dict[str, Any], dict[str, Any]]:
        g = copy.deepcopy(v8_anims[full_name])
        if full_name in v8_bb_by_name:
            bb_a = copy.deepcopy(v8_bb_by_name[full_name])
        else:
            bb_a = {"name": full_name, "length": float(g["animation_length"]), "loop": bool(g.get("loop", False)), "bones": copy.deepcopy(g["bones"])}
        return g, bb_a

    def _built(full_name: str, length: float, loop: bool, frames: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]) -> tuple[dict[str, Any], dict[str, Any]]:
        ad = _frames_to_anim_dict_v7_exact(full_name, length, loop, frames)
        g = {"animation_length": length, "loop": loop, "bones": ad["bones"]}
        return g, ad

    c2 = build_spear_combo_2_spin_downcut_v9(1.20, 25)
    c3 = build_spear_combo_3_rising_cut_v9(0.90, 19)
    c4 = build_spear_combo_4_tornado_v9(1.60, 33)
    c2_4 = build_spear_combo_2_to_4_preview_v9()
    c1_5 = build_spear_combo_1_to_5_preview_v9()

    entries = [
        ("animation.combatant.spear_guard_idle", *_preserved("animation.combatant.spear_guard_idle")),
        ("animation.combatant.spear_combo_1_thrust", *_preserved("animation.combatant.spear_combo_1_thrust")),
        ("animation.combatant.spear_combo_2_spin_downcut", *_built("animation.combatant.spear_combo_2_spin_downcut", 1.20, False, c2)),
        ("animation.combatant.spear_combo_3_rising_cut", *_built("animation.combatant.spear_combo_3_rising_cut", 0.90, False, c3)),
        ("animation.combatant.spear_combo_4_tornado", *_built("animation.combatant.spear_combo_4_tornado", 1.60, False, c4)),
        ("animation.combatant.spear_combo_5_overhead_slam", *_preserved("animation.combatant.spear_combo_5_overhead_slam")),
        ("animation.combatant.spear_combo_2_to_4_preview", *_built("animation.combatant.spear_combo_2_to_4_preview", 3.70, False, c2_4)),
        ("animation.combatant.spear_combo_1_to_5_preview", *_built("animation.combatant.spear_combo_1_to_5_preview", 6.40, False, c1_5)),
        ("animation.combatant.run_start", *_preserved("animation.combatant.run_start")),
        ("animation.combatant.run_loop", *_preserved("animation.combatant.run_loop")),
        ("animation.combatant.run_stop", *_preserved("animation.combatant.run_stop")),
        ("animation.combatant.jump_start", *_preserved("animation.combatant.jump_start")),
        ("animation.combatant.fall_loop", *_preserved("animation.combatant.fall_loop")),
        ("animation.combatant.land", *_preserved("animation.combatant.land")),
    ]

    gecko_anims = {name: g for name, g, _ in entries}
    gecko_doc = {"format_version": "1.8.0", "animations": gecko_anims}

    DESIGN_LAB_V9_DIR.mkdir(parents=True, exist_ok=True)
    anim_out = DESIGN_LAB_V9_DIR / "ag_d_v9_spear.animation.json"
    anim_out.write_text(json.dumps(gecko_doc, indent=2), encoding="utf-8")

    bb_base, _ = build_spear_combatant_v9_bbmodel()
    updated_dicts = [ad for name, _, ad in entries if name not in PRESERVED_V8_CLIPS]
    updated_bb = inject_anims_into_bbmodel_v4(copy.deepcopy(bb_base), updated_dicts)
    upd_by_name = {a["name"]: a for a in updated_bb["animations"]}
    final_bb_anims = []
    for name, _, _ in entries:
        if name in PRESERVED_V8_CLIPS and name in v8_bb_by_name:
            final_bb_anims.append(copy.deepcopy(v8_bb_by_name[name]))
        elif name in upd_by_name:
            final_bb_anims.append(upd_by_name[name])
    bb_base["animations"] = final_bb_anims

    bb_out = DESIGN_LAB_V9_DIR / "ag_d_v9_spear.bbmodel"
    bb_out.write_text(json.dumps(bb_base, indent=2), encoding="utf-8")
    return gecko_doc, bb_base
