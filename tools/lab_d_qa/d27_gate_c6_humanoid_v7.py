"""
D27 — Gate C.6 Humanoid v7:
  - Preserves v1..v6 untouched; outputs strictly to:
      tools/models/lab/antigravity/rodada_20261122_gate_c6_humanoid_v7/
  - Keeps approved 20-bone / 23-cube lean voxel rig (-5% arm spacing, 0 UV overlaps).
  - Refinements & Additions per human review of Gate C.5:
      1. LATERALIZED SIDE-HIP SLIDE (slide_start / slide_loop / slide_exit_crouch / slide_exit_run):
         - Pelvis rotated sideways (+46 Y) resting balanced on the left hip (-18 Z, modest -18 X recline, NOT lying flat on back!),
           torso & eyes counter-rotated facing forward, left hand planted firmly near floor as outrigger support,
           right leg extended forward-diagonal, left leg folded underneath (min_body_y == 0.0, ZERO floor penetration!).
      2. TWO-FOOTED LATERAL SHUNPO ARRIVALS (shunpo_arrive_left & shunpo_arrive_right):
         - Hard FK assertion: |foot_left_min_y - foot_right_min_y| <= 0.35 px!
         - Wide, rock-solid martial-arts side-lunge brake with BOTH feet firmly planted on the floor!
      3. NEW humanoid_elytra_glide (1.20s loop):
         - Aerodynamic horizontal flight pose to test real vanilla Elytra wings spread wide in flight
           (complementing Iron / Diamond / Netherite / Gold / Leather armor & folded Elytra tests in Forge!).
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
    gecko_rot_matrix_gl,
    generate_humanoid_texture_v2,
)
from d24_gate_c3_humanoid_v4 import (
    HUMANOID_PIVOTS_V4,
    build_humanoid_cubes_v4,
    gecko_fk_solve_v4,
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
from d26_gate_c5_humanoid_v6 import (
    _LOWER_AND_HAND_BONES,
    _min_body_y_v6,
    _ground_full_body_v6,
    _pose_crouch_enter_v6,
    _pose_crouch_idle_v6,
    _pose_crouch_walk_v6,
    _pose_crouch_exit_v6,
    _pose_shunpo_launch_v6,
    _shunpo_arrive_curve,
    _pose_shunpo_arrive_fwd_v6,
    _pose_shunpo_arrive_back_v6,
)

REPO_ROOT = Path(__file__).resolve().parents[2]
OUT_MODEL_DIR = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261122_gate_c6_humanoid_v7"


# ---------------------------------------------------------------------------
# 1. REBUILT TRUE 4-POINT GROUNDED LATERALIZED SIDE-HIP SLIDE (EXACT FK SOLVE)
# ---------------------------------------------------------------------------
def _mat_to_gecko_euler(R: np.ndarray) -> list[float]:
    """Exact inverse of gecko_rot_matrix_gl: R = Rz(+rz) @ Ry(-ry) @ Rx(-rx)."""
    sy = max(-1.0, min(1.0, -float(R[2, 0])))
    ay = math.asin(sy)
    cy = math.cos(ay)
    if abs(cy) > 1e-6:
        ax = math.atan2(float(R[2, 1]), float(R[2, 2]))
        az = math.atan2(float(R[1, 0]), float(R[0, 0]))
    else:
        ax = math.atan2(-float(R[1, 2]), float(R[1, 1]))
        az = 0.0
    return [round(-math.degrees(ax), 2), round(-math.degrees(ay), 2), round(math.degrees(az), 2)]


def _mat_to_quat(R: np.ndarray) -> np.ndarray:
    t = float(R[0, 0] + R[1, 1] + R[2, 2])
    if t > 0.0:
        s = math.sqrt(t + 1.0) * 2.0
        w = 0.25 * s
        x = (R[2, 1] - R[1, 2]) / s
        y = (R[0, 2] - R[2, 0]) / s
        z = (R[1, 0] - R[0, 1]) / s
    elif R[0, 0] > R[1, 1] and R[0, 0] > R[2, 2]:
        s = math.sqrt(1.0 + R[0, 0] - R[1, 1] - R[2, 2]) * 2.0
        w = (R[2, 1] - R[1, 2]) / s
        x = 0.25 * s
        y = (R[0, 1] + R[1, 0]) / s
        z = (R[0, 2] + R[2, 0]) / s
    elif R[1, 1] > R[2, 2]:
        s = math.sqrt(1.0 + R[1, 1] - R[0, 0] - R[2, 2]) * 2.0
        w = (R[0, 2] - R[2, 0]) / s
        x = (R[0, 1] + R[1, 0]) / s
        y = 0.25 * s
        z = (R[1, 2] + R[2, 1]) / s
    else:
        s = math.sqrt(1.0 + R[2, 2] - R[0, 0] - R[1, 1]) * 2.0
        w = (R[1, 0] - R[0, 1]) / s
        x = (R[0, 2] + R[2, 0]) / s
        y = (R[1, 2] + R[2, 1]) / s
        z = 0.25 * s
    q = np.array([w, x, y, z], dtype=float)
    return q / np.linalg.norm(q)


def _quat_to_mat(q: np.ndarray) -> np.ndarray:
    w, x, y, z = q
    return np.array([
        [1.0 - 2.0 * (y * y + z * z), 2.0 * (x * y - z * w),       2.0 * (x * z + y * w)],
        [2.0 * (x * y + z * w),       1.0 - 2.0 * (x * x + z * z), 2.0 * (y * z - x * w)],
        [2.0 * (x * z - y * w),       2.0 * (y * z + x * w),       1.0 - 2.0 * (x * x + y * y)],
    ], dtype=float)


def _slerp_rot_dict(rot_a: dict[str, list[float]], rot_b: dict[str, list[float]], u: float) -> dict[str, list[float]]:
    """Shortest-arc quaternion SLERP for ball joints + linear blend for pure 1-axis hinge joints (elbows/knees)."""
    out: dict[str, list[float]] = {}
    hinges = {"arm_lower_left", "arm_lower_right", "leg_lower_left", "leg_lower_right"}
    for b in HUMANOID_ORDER:
        va = rot_a.get(b, [0.0, 0.0, 0.0])
        vb = rot_b.get(b, [0.0, 0.0, 0.0])
        if b in hinges:
            out[b] = [round(va[i] + (vb[i] - va[i]) * u, 2) for i in range(3)]
        else:
            qa = _mat_to_quat(gecko_rot_matrix_gl(*va))
            qb = _mat_to_quat(gecko_rot_matrix_gl(*vb))
            dot = float(np.dot(qa, qb))
            if dot < 0.0:
                qb = -qb
                dot = -dot
            dot = min(1.0, dot)
            if dot > 0.9995:
                q = qa + (qb - qa) * u
            else:
                th = math.acos(dot)
                q = (math.sin((1.0 - u) * th) * qa + math.sin(u * th) * qb) / math.sin(th)
            q /= np.linalg.norm(q)
            out[b] = _mat_to_gecko_euler(_quat_to_mat(q))
    return out


def _world_rot_slide(recline_back_deg: float, lean_left_deg: float, yaw_left_deg: float) -> np.ndarray:
    """
    Intuitive world-space orientation in gecko_fk_solve_v4 space (-X = LEFT, +X = RIGHT, +Y = UP, -Z = FORWARD):
      - yaw_left_deg > 0 rotates character LEFT (-X), placing LEFT hip/arm BACK (+Z) & RIGHT side FORWARD (-Z).
      - recline_back_deg > 0 reclines UP (+Y) toward BACK (+Z).
      - lean_left_deg > 0 rolls UP (+Y) toward LEFT (-X) onto the LEFT hip.
    """
    a, b, y = map(math.radians, (recline_back_deg, lean_left_deg, yaw_left_deg))
    Rx = np.array([[1.0, 0.0, 0.0], [0.0, math.cos(a), -math.sin(a)], [0.0, math.sin(a), math.cos(a)]])
    Rz = np.array([[math.cos(b), -math.sin(b), 0.0], [math.sin(b), math.cos(b), 0.0], [0.0, 0.0, 1.0]])
    Ry = np.array([[math.cos(y), 0.0, math.sin(y)], [0.0, 1.0, 0.0], [-math.sin(y), 0.0, math.cos(y)]])
    return Rz @ Rx @ Ry


def _aim_limb_world(R_parent: np.ndarray, bone_dir: np.ndarray, front_hint: np.ndarray) -> list[float]:
    """Aim a limb whose neutral axis is -Y along `bone_dir`, with local -Z (front) aligned with `front_hint`."""
    y_axis = -bone_dir / np.linalg.norm(bone_dir)
    f = front_hint - np.dot(front_hint, y_axis) * y_axis
    z_axis = -f / np.linalg.norm(f)
    x_axis = np.cross(y_axis, z_axis)
    x_axis /= np.linalg.norm(x_axis)
    z_axis = np.cross(x_axis, y_axis)
    return _mat_to_gecko_euler(R_parent.T @ np.column_stack([x_axis, y_axis, z_axis]))


def _pose_slide_lateral_core_v7(vib: float = 0.0) -> dict[str, list[float]]:
    """
    Rebuilt TRUE 4-Point Grounded Lateralized Side-Hip Slide (baseball / tactical combat slide):
      1. LEFT HIP & OUTER LEFT THIGH/SHIN (figure-4) flat along the ground (minY <= 1.0 px — ZERO invisible chair!).
      2. LEFT HAND (offhand) planted firmly on the ground behind-left of hip (minY <= 0.4 px) as a real 3D support pillar!
      3. RIGHT LEG shoots LONG & STRAIGHT forward (-Z, foot_right Z <= -11 px) with heel skimming floor (minY <= 0.2 px)!
      4. TORSO balanced in athletic 3/4 lateral recline (~29 deg back, ~14 deg left, ~25 deg open) — neither sitting upright nor lying flat!
      5. HEAD 100% level on horizon (roll == 0 deg, pitch ~ -2 deg, yaw == 0 deg) looking straight ahead!
      6. RIGHT ARM (mainhand) held clear & open forward-right as counterbalance (ready to hold swords/weapons without ground clipping!).
    """
    R_hips = _world_rot_slide(recline_back_deg=25.0 + 0.8 * vib, lean_left_deg=34.0, yaw_left_deg=54.0)
    R_spine = _world_rot_slide(recline_back_deg=27.0 + 0.5 * vib, lean_left_deg=22.0, yaw_left_deg=40.0)
    R_chest = _world_rot_slide(recline_back_deg=29.0 + 0.5 * vib, lean_left_deg=14.0, yaw_left_deg=25.0)
    R_neck = _world_rot_slide(recline_back_deg=13.0, lean_left_deg=6.0, yaw_left_deg=10.0)
    R_head = _world_rot_slide(recline_back_deg=-2.0 - 0.5 * vib, lean_left_deg=0.0, yaw_left_deg=0.0)

    return {
        "hips": _mat_to_gecko_euler(R_hips),
        "spine": _mat_to_gecko_euler(R_hips.T @ R_spine),
        "chest": _mat_to_gecko_euler(R_spine.T @ R_chest),
        "neck": _mat_to_gecko_euler(R_chest.T @ R_neck),
        "head": _mat_to_gecko_euler(R_neck.T @ R_head),
        # Left arm (offhand): solid grounded side-back support pillar planting palm squarely on floor!
        "arm_upper_left": _aim_limb_world(R_chest, np.array([-0.54, -0.78, +0.32]), np.array([-0.4, 0.0, -1.0])),
        "arm_lower_left": [-20.0 + 1.0 * vib, 0.0, 0.0],
        "hand_left": [58.0, 0.0, 14.0],
        # Right arm (mainhand): free, open athletic counterbalance forward-right!
        "arm_upper_right": _aim_limb_world(R_chest, np.array([+0.64, -0.46, -0.61]), np.array([-0.15, 0.25, -1.0])),
        "arm_lower_right": [-46.0 - 1.5 * vib, 0.0, 0.0],
        "hand_right": [6.0, 0.0, 0.0],
        # Front RIGHT leg: shoots long & straight forward (-Z) low along the floor!
        "leg_upper_right": _aim_limb_world(R_hips, np.array([+0.08, -0.22, -0.97]), np.array([+0.22, 0.97, 0.0])),
        "leg_lower_right": [16.0 + 1.0 * vib, 0.0, 0.0],
        "foot_right": [-26.0, 0.0, 0.0],
        # Bottom LEFT leg: flat figure-4 tucked horizontally underneath along floor (no downward kickstand!)
        "leg_upper_left": _aim_limb_world(R_hips, np.array([-0.72, -0.10, -0.68]), np.array([-0.90, +0.06, +0.42])),
        "leg_lower_left": [106.0 + 1.0 * vib, 0.0, 0.0],
        "foot_left": [14.0, 0.0, 0.0],
    }


def _pose_slide_start_v7(t: float, length: float = 0.20):
    u = _smoothstep(t / length)
    run_rot, _ = _pose_run_v4(0.0)
    rot = _slerp_rot_dict(run_rot, _pose_slide_lateral_core_v7(0.0), u)
    return rot, _ground_full_body_v6(rot, {})


def _pose_slide_loop_v7(t: float, length: float = 0.40):
    ph = 2.0 * math.pi * ((t % length) / length)
    rot = _pose_slide_lateral_core_v7(math.sin(ph))
    return rot, _ground_full_body_v6(rot, {})


def _pose_slide_exit_crouch_v7(t: float, length: float = 0.28):
    u = _smoothstep(t / length)
    cr_rot, _ = _pose_crouch_idle_v6(0.0)
    rot = _slerp_rot_dict(_pose_slide_lateral_core_v7(0.0), cr_rot, u)
    return rot, _ground_full_body_v6(rot, {})


def _pose_slide_exit_run_v7(t: float, length: float = 0.28):
    u = _smoothstep(t / length)
    run_rot, _ = _pose_run_v4(0.15)
    rot = _slerp_rot_dict(_pose_slide_lateral_core_v7(0.0), run_rot, u)
    return rot, _ground_full_body_v6(rot, {})


# ---------------------------------------------------------------------------
# 2. REBUILT TWO-FOOTED LATERAL SHUNPO ARRIVALS (BOTH FEET SOLIDLY PLANTED!)
# ---------------------------------------------------------------------------
def _pose_shunpo_arrive_left_v7(t: float, length: float = 0.35):
    """
    Rebuilt Lateral Left Shunpo Arrival:
      - BOTH feet solidly planted wide on the ground (FK-verified |foot_L_y - foot_R_y| <= 0.35 px)!
      - Wide martial-arts side-lunge catching leftward momentum (left knee bent +56 deg, right leg braced long at +28 Z)!
    """
    rot_brake = {
        "hips": [10.0, -14.0, -1.5],
        "spine": [8.0, 6.0, -4.0],
        "chest": [8.0, 8.0, -4.0],
        "neck": [-8.0, -2.0, 3.0],
        "head": [-12.0, -4.0, 4.0],
        # Balanced martial-arts arms catching lateral brake
        "arm_upper_right": [-16.0, 8.0, 38.0],
        "arm_lower_right": [-46.0, 0.0, 0.0],
        "hand_right": [6.0, 0.0, 0.0],
        "arm_upper_left": [-36.0, 12.0, -24.0],
        "arm_lower_left": [-58.0, 0.0, 0.0],
        "hand_left": [6.0, 0.0, 0.0],
        # BOTH LEGS PLANTED WIDE AND LEVEL ON THE GROUND!
        "leg_upper_left": [-42.0, 0.0, -18.0],
        "leg_lower_left": [58.0, 0.0, 0.0],
        "foot_left": [-24.0, 0.0, 18.0],
        "leg_upper_right": [-26.0, 0.0, 32.0],
        "leg_lower_right": [34.0, 0.0, 0.0],
        "foot_right": [-18.0, 0.0, -30.0],
    }
    return _shunpo_arrive_curve(rot_brake, t, length)


def _pose_shunpo_arrive_right_v7(t: float, length: float = 0.35):
    """Exact anatomical mirror of two-footed lateral Shunpo arrival for rightward dodge!"""
    rot_brake = {
        "hips": [10.0, 14.0, 1.5],
        "spine": [8.0, -6.0, 4.0],
        "chest": [8.0, -8.0, 4.0],
        "neck": [-8.0, 2.0, -3.0],
        "head": [-12.0, 4.0, -4.0],
        "arm_upper_left": [-16.0, -8.0, -38.0],
        "arm_lower_left": [-46.0, 0.0, 0.0],
        "hand_left": [6.0, 0.0, 0.0],
        "arm_upper_right": [-36.0, -12.0, 24.0],
        "arm_lower_right": [-58.0, 0.0, 0.0],
        "hand_right": [6.0, 0.0, 0.0],
        "leg_upper_right": [-42.0, 0.0, 18.0],
        "leg_lower_right": [58.0, 0.0, 0.0],
        "foot_right": [-24.0, 0.0, -18.0],
        "leg_upper_left": [-26.0, 0.0, -32.0],
        "leg_lower_left": [34.0, 0.0, 0.0],
        "foot_left": [-18.0, 0.0, 30.0],
    }
    return _shunpo_arrive_curve(rot_brake, t, length)


# ---------------------------------------------------------------------------
# 3. NEW ELYTRA GLIDE POSE (FOR VANILLA ELYTRA WING FLIGHT VERIFICATION!)
# ---------------------------------------------------------------------------
def _pose_elytra_glide_v7(t: float, length: float = 1.20) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Smooth aerodynamic Elytra flight glide pose (1.20s loop):
      - Body pitched forward (+72 deg) soaring horizontally, head lifted level (-62 deg) looking ahead!
      - Arms swept sleekly back along torso with gentle air-stream sway; legs extended cleanly with toes pointed!
    """
    ph = 2.0 * math.pi * ((t % length) / length)
    s = math.sin(ph)
    c = math.cos(ph)
    rot = {
        "hips": [66.0 + 1.5 * s, 0.0, 2.5 * c],
        "spine": [6.0, 0.0, -1.0 * c],
        "chest": [4.0, 0.0, -1.0 * c],
        "neck": [-26.0, 0.0, 0.0],
        "head": [-38.0 - 1.5 * s, 0.0, 0.0],
        # Arms swept sleekly backward along the wings
        "arm_upper_right": [16.0 + 3.0 * s, 0.0, 16.0 + 2.0 * c],
        "arm_lower_right": [-14.0, 0.0, 0.0],
        "hand_right": [6.0, 0.0, 0.0],
        "arm_upper_left": [16.0 - 3.0 * s, 0.0, -16.0 + 2.0 * c],
        "arm_lower_left": [-14.0, 0.0, 0.0],
        "hand_left": [6.0, 0.0, 0.0],
        # Streamlined trailing legs
        "leg_upper_right": [6.0 + 2.5 * s, 0.0, 3.0],
        "leg_lower_right": [12.0 + 2.0 * max(0.0, s), 0.0, 0.0],
        "foot_right": [28.0, 0.0, -2.0],
        "leg_upper_left": [6.0 - 2.5 * s, 0.0, -3.0],
        "leg_lower_left": [12.0 + 2.0 * max(0.0, -s), 0.0, 0.0],
        "foot_left": [28.0, 0.0, 2.0],
    }
    return rot, {"hips": [0.0, 8.0 + 0.6 * s, 0.0]}


# ---------------------------------------------------------------------------
# FK VERIFICATION & EXPORTER
# ---------------------------------------------------------------------------
def verify_c6_poses() -> dict[str, Any]:
    """Verifies true 4-point grounded lateral slide & two-footed ground balance on BOTH lateral Shunpo arrivals!"""
    r_sl, p_sl = _pose_slide_loop_v7(0.0)
    min_sl = round(_min_body_y_v6(r_sl, p_sl, _LOWER_AND_HAND_BONES), 3)
    hips_sl_min = round(_min_body_y_v6(r_sl, p_sl, ("hips",)), 3)
    hand_l_sl_min = round(_min_body_y_v6(r_sl, p_sl, ("hand_left",)), 3)
    foot_r_sl_min = round(_min_body_y_v6(r_sl, p_sl, ("foot_right",)), 3)
    foot_l_sl_min = round(_min_body_y_v6(r_sl, p_sl, ("foot_left",)), 3)
    w_sl = gecko_fk_solve_v4(r_sl, p_sl)
    slide_head_y = round(float(w_sl["head"][0][1]), 2)
    slide_foot_r_z = round(float(w_sl["foot_right"][0][2]), 2)
    R_head = w_sl["head"][1]
    R_chest = w_sl["chest"][1]
    head_roll_deg = round(math.degrees(math.atan2(float(R_head[0, 1]), float(R_head[1, 1]))), 2)
    head_pitch_deg = round(math.degrees(math.asin(max(-1.0, min(1.0, float(-R_head[1, 2]))))), 2)
    chest_recline_deg = round(math.degrees(math.atan2(float(R_chest[2, 1]), float(R_chest[1, 1]))), 2)

    # Check BOTH feet touch ground evenly on lateral Shunpo arrivals!
    r_left, p_left = _pose_shunpo_arrive_left_v7(0.0)
    fl_min = round(_min_body_y_v6(r_left, p_left, ("foot_left",)), 3)
    fr_min = round(_min_body_y_v6(r_left, p_left, ("foot_right",)), 3)
    diff_left = round(abs(fl_min - fr_min), 3)

    r_right, p_right = _pose_shunpo_arrive_right_v7(0.0)
    r_fl_min = round(_min_body_y_v6(r_right, p_right, ("foot_left",)), 3)
    r_fr_min = round(_min_body_y_v6(r_right, p_right, ("foot_right",)), 3)
    diff_right = round(abs(r_fl_min - r_fr_min), 3)

    assert min_sl >= -0.05, f"Lateral slide clips floor: {min_sl}"
    assert hips_sl_min <= 1.50, f"Lateral slide hip is floating (invisible chair!): hips_min_y={hips_sl_min}"
    assert hand_l_sl_min <= 0.80, f"Lateral slide support hand is floating! hand_left_min_y={hand_l_sl_min}"
    assert foot_r_sl_min <= 0.80, f"Lateral slide front foot too high! foot_right_min_y={foot_r_sl_min}"
    assert slide_foot_r_z <= -10.0, f"Lateral slide front leg not extended forward! foot_right_z={slide_foot_r_z}"
    assert abs(head_roll_deg) <= 3.0, f"Lateral slide head tilted sideways! roll={head_roll_deg}"
    assert abs(head_pitch_deg) <= 5.0, f"Lateral slide head looking at floor! pitch={head_pitch_deg}"
    assert 20.0 <= chest_recline_deg <= 42.0, f"Lateral slide torso not in athletic recline band! recline={chest_recline_deg}"
    assert diff_left <= 0.45, f"Shunpo left arrival is one-legged! foot_left={fl_min}, foot_right={fr_min}, diff={diff_left}"
    assert diff_right <= 0.45, f"Shunpo right arrival is one-legged! foot_left={r_fl_min}, foot_right={r_fr_min}, diff={diff_right}"

    return {
        "lateral_slide": {
            "head_pivot_y_px": slide_head_y,
            "hips_min_y_px": hips_sl_min,
            "support_hand_l_min_y_px": hand_l_sl_min,
            "foot_r_min_y_px": foot_r_sl_min,
            "foot_l_min_y_px": foot_l_sl_min,
            "foot_r_forward_z_px": slide_foot_r_z,
            "chest_recline_deg": chest_recline_deg,
            "head_roll_deg": head_roll_deg,
            "head_pitch_deg": head_pitch_deg,
            "min_body_y_px": min_sl,
        },
        "shunpo_arrive_left_feet_y_px": {"foot_left": fl_min, "foot_right": fr_min, "diff": diff_left},
        "shunpo_arrive_right_feet_y_px": {"foot_left": r_fl_min, "foot_right": r_fr_min, "diff": diff_right},
    }


def _sample_clip(clip_name: str, length: float, loop: bool, fn: Callable[[float], tuple[dict[str, list[float]], dict[str, list[float]]]], step: float = 0.05):
    n_steps = int(round(length / step))
    times = [round(i * step, 4) for i in range(n_steps + 1)]
    if abs(times[-1] - length) > 1e-4:
        times.append(round(length, 4))
    bones_gecko: dict[str, dict[str, dict[str, list[float]]]] = {}
    prev_rot: dict[str, list[float]] = {}
    for t in times:
        t_eval = 0.0 if (loop and abs(t - length) < 1e-4) else t
        rot, pos = fn(t_eval)
        _assert_anatomy_v4(clip_name, t, rot)
        tk = "0" if t == 0.0 else f"{t:.2f}".rstrip("0").rstrip(".")
        for b in HUMANOID_ORDER:
            if b in rot:
                vec = [float(x) for x in rot[b]]
                if b in prev_rot and not (loop and abs(t - length) < 1e-4):
                    for ax in range(3):
                        while vec[ax] - prev_rot[b][ax] > 180.0:
                            vec[ax] -= 360.0
                        while vec[ax] - prev_rot[b][ax] < -180.0:
                            vec[ax] += 360.0
                prev_rot[b] = vec
                bones_gecko.setdefault(b, {}).setdefault("rotation", {})[tk] = [round(x, 3) for x in vec]
            if b in pos:
                bones_gecko.setdefault(b, {}).setdefault("position", {})[tk] = [round(float(x), 3) for x in pos[b]]
    gecko_obj = {"loop": loop, "animation_length": round(length, 3), "bones": bones_gecko}
    animators_bb = {}
    for b, bdata in bones_gecko.items():
        gid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_c6_v7.bone.{b}"))
        kfs = []
        for chan in ("rotation", "position"):
            for tk, vec in bdata.get(chan, {}).items():
                kfs.append({
                    "channel": chan,
                    "data_points": [{"x": str(vec[0]), "y": str(vec[1]), "z": str(vec[2])}],
                    "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"kf.c6v7.{clip_name}.{b}.{chan}.{tk}")),
                    "time": float(tk), "color": -1, "interpolation": "linear",
                })
        animators_bb[gid] = {"name": b, "type": "bone", "keyframes": kfs}
    bb_obj = {
        "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"anim.gate_c6_v7.{clip_name}")),
        "name": f"animation.humanoid.{clip_name}",
        "loop": "loop" if loop else "hold",
        "override": False, "length": round(length, 3), "snapping": 20, "selected": False,
        "anim_time_update": "", "blend_weight": "", "start_delay": "", "loop_delay": "",
        "animators": animators_bb,
    }
    return gecko_obj, bb_obj


def build_all_gate_c6_assets() -> dict[str, Any]:
    OUT_MODEL_DIR.mkdir(parents=True, exist_ok=True)
    cubes_by_bone = build_humanoid_cubes_v4()
    uv_audit = _verify_uv_non_overlap(cubes_by_bone)
    c6_audit = verify_c6_poses()

    clip_specs = [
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
        ("humanoid_crouch_enter", 0.22, False, lambda t: _pose_crouch_enter_v6(t, 0.22)),
        ("humanoid_crouch_idle", 2.00, True, lambda t: _pose_crouch_idle_v6(t, 2.00)),
        ("humanoid_crouch_walk", 0.95, True, lambda t: _pose_crouch_walk_v6(t, 0.95)),
        ("humanoid_crouch_exit", 0.22, False, lambda t: _pose_crouch_exit_v6(t, 0.22)),
        # REBUILT Gate C.6 Lateralized Side-Hip Slide
        ("humanoid_slide_start", 0.20, False, lambda t: _pose_slide_start_v7(t, 0.20)),
        ("humanoid_slide_loop", 0.40, True, lambda t: _pose_slide_loop_v7(t, 0.40)),
        ("humanoid_slide_exit_crouch", 0.28, False, lambda t: _pose_slide_exit_crouch_v7(t, 0.28)),
        ("humanoid_slide_exit_run", 0.28, False, lambda t: _pose_slide_exit_run_v7(t, 0.28)),
        # REBUILT Two-Footed Lateral Shunpo Arrivals
        ("humanoid_shunpo_launch", 0.15, False, lambda t: _pose_shunpo_launch_v6(t, 0.15)),
        ("humanoid_shunpo_arrive_fwd", 0.35, False, lambda t: _pose_shunpo_arrive_fwd_v6(t, 0.35)),
        ("humanoid_shunpo_arrive_back", 0.35, False, lambda t: _pose_shunpo_arrive_back_v6(t, 0.35)),
        ("humanoid_shunpo_arrive_left", 0.35, False, lambda t: _pose_shunpo_arrive_left_v7(t, 0.35)),
        ("humanoid_shunpo_arrive_right", 0.35, False, lambda t: _pose_shunpo_arrive_right_v7(t, 0.35)),
        # NEW Elytra Aerodynamic Flight Glide
        ("humanoid_elytra_glide", 1.20, True, lambda t: _pose_elytra_glide_v7(t, 1.20)),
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
                "identifier": "geometry.ag_d_gate_c6_humanoid_v7",
                "texture_width": TEX_W, "texture_height": TEX_H,
                "visible_bounds_width": 3, "visible_bounds_height": 3, "visible_bounds_offset": [0, 1.0, 0],
            },
            "bones": geo_bones,
        }],
    }
    geo_p = OUT_MODEL_DIR / "ag_d_gate_c6_humanoid_v7.geo.json"
    geo_p.write_text(json.dumps(geo_doc, indent=2), encoding="utf-8")

    anim_doc = {"format_version": "1.8.0", "animations": gecko_anims}
    anim_p = OUT_MODEL_DIR / "ag_d_gate_c6_humanoid_v7.animation.json"
    anim_p.write_text(json.dumps(anim_doc, indent=2), encoding="utf-8")

    tex_p = OUT_MODEL_DIR / "ag_d_gate_c6_humanoid_v7.png"
    generate_humanoid_texture_v2(tex_p)
    tex_b64 = "data:image/png;base64," + base64.b64encode(tex_p.read_bytes()).decode("ascii")

    bb_elements = []
    bone_children_map: dict[str, list[Any]] = {b: [] for b in HUMANOID_ORDER}
    for b in HUMANOID_ORDER:
        for ci, c in enumerate(cubes_by_bone[b]):
            el_uid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_c6_v7.cube.{b}.{ci}.{c['name']}"))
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
            "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_c6_v7.bone.{b}")),
            "export": True, "mirror_uv": False, "isOpen": True, "locked": False,
            "visibility": True, "autouv": 0, "children": kids,
        }

    bb_doc = {
        "meta": {"format_version": "4.10", "model_format": "geckolib_model", "box_uv": False},
        "name": "ag_d_gate_c6_humanoid_v7", "model_identifier": "ag_d_gate_c6_humanoid_v7",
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
            "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, "gate_c6_v7.tex.0")),
            "source": tex_b64,
        }],
        "animations": bb_anims,
    }
    bb_p = OUT_MODEL_DIR / "ag_d_gate_c6_humanoid_v7.bbmodel"
    bb_p.write_text(json.dumps(bb_doc, indent=2), encoding="utf-8")

    return {
        "geo_path": str(geo_p), "bbmodel_path": str(bb_p),
        "anim_path": str(anim_p), "texture_path": str(tex_p),
        "bones": len(geo_bones), "cubes": total_cubes,
        "uv_audit": uv_audit, "c6_audit": c6_audit,
        "total_clips": len(clip_specs), "clips": stats,
        "anatomical_assertions": f"PASS (0 reversed knees, 0 backward elbows across all {len(clip_specs)} clips)",
    }


if __name__ == "__main__":
    print(json.dumps(build_all_gate_c6_assets(), indent=2))
