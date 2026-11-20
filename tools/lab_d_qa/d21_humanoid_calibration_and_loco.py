"""
D21 — GeckoLib 4.8.4 Axis Calibration Clips + Gate B Unarmed Humanoid Locomotion Library (v1)
- Strictly follows verified GeckoLib 4.8.4 sign convention (BakedAnimationsAdapter + RenderUtils):
    * Torso forward lean: +X
    * Limb forward swing (thigh / upper arm): -X; backward swing: +X
    * Anatomical knee bend (shin back): +X (>= 0 ALWAYS)
    * Anatomical elbow bend (forearm forward): -X (<= 0 ALWAYS)
    * Foot dorsiflexion (toes up): -X; plantarflexion (toes down): +X
    * Arm abduction away from body (verified visually in Forge tk 291): right +Z, left -Z
- Automatically solves stance-foot ground contact via exact `gecko_fk_solve` so feet neither sink nor float,
  and asserts anatomical joint bounds across every single sampled frame before exporting.
"""

from __future__ import annotations

import json
import math
import uuid
from pathlib import Path
from typing import Any, Callable

import numpy as np

from d21_gecko_math_and_humanoid_rig import (
    HUMANOID_ORDER,
    HUMANOID_PIVOTS,
    OUT_MODEL_DIR,
    build_humanoid_cubes,
    export_humanoid_geo_and_bbmodel,
    gecko_fk_solve,
)

# Foot sole corners in local foot coordinates relative to foot_right / foot_left pivot
_CUBES = build_humanoid_cubes()


def _compute_min_foot_y(pose_rot: dict[str, list[float]], pose_pos: dict[str, list[float]]) -> float:
    """Compute exact lowest Y (in geo pixels) of both feet using GeckoLib 4.8.4 FK."""
    world = gecko_fk_solve(pose_rot, pose_pos)
    min_y = 999.0
    for foot_bone in ("foot_right", "foot_left"):
        p_w, R_w = world[foot_bone]
        piv = np.array(HUMANOID_PIVOTS[foot_bone], dtype=float)
        for c in _CUBES[foot_bone]:
            ox, oy, oz = c["origin"]
            sx, sy, sz = c["size"]
            for dx in (0.0, sx):
                for dy in (0.0, sy):
                    for dz in (0.0, sz):
                        pt_local = np.array([ox + dx, oy + dy, oz + dz], dtype=float) - piv
                        pt_world = p_w + R_w @ pt_local
                        if pt_world[1] < min_y:
                            min_y = float(pt_world[1])
    return min_y


def _ground_pose(
    pose_rot: dict[str, list[float]],
    pose_pos: dict[str, list[float]],
    airborne_lift_px: float = 0.0,
) -> dict[str, list[float]]:
    """Adjust hips Y translation so lowest foot vertex sits cleanly at `airborne_lift_px` (0.0 = ground)."""
    pos_out = {k: list(v) for k, v in pose_pos.items()}
    min_y = _compute_min_foot_y(pose_rot, pos_out)
    hips_p = list(pos_out.get("hips", [0.0, 0.0, 0.0]))
    hips_p[1] = round(hips_p[1] - min_y + airborne_lift_px, 3)
    pos_out["hips"] = hips_p
    return pos_out


def _lerp(a: float, b: float, u: float) -> float:
    return a + (b - a) * u


def _smoothstep(u: float) -> float:
    u = max(0.0, min(1.0, u))
    return u * u * (3.0 - 2.0 * u)


def _pose_blend(
    p0: tuple[dict[str, list[float]], dict[str, list[float]]],
    p1: tuple[dict[str, list[float]], dict[str, list[float]]],
    u: float,
) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    r0, pos0 = p0
    r1, pos1 = p1
    all_rb = sorted(set(r0.keys()) | set(r1.keys()))
    all_pb = sorted(set(pos0.keys()) | set(pos1.keys()))
    rot = {}
    for b in all_rb:
        v0 = r0.get(b, [0.0, 0.0, 0.0])
        v1 = r1.get(b, [0.0, 0.0, 0.0])
        rot[b] = [round(_lerp(v0[i], v1[i], u), 3) for i in range(3)]
    pos = {}
    for b in all_pb:
        v0 = pos0.get(b, [0.0, 0.0, 0.0])
        v1 = pos1.get(b, [0.0, 0.0, 0.0])
        pos[b] = [round(_lerp(v0[i], v1[i], u), 3) for i in range(3)]
    return rot, pos


# ---------------------------------------------------------------------------
# 1. Explicit Visual Axis Calibration Poses (to prove ALL signs in real Forge)
# ---------------------------------------------------------------------------
def _calib_neutral(_t: float) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    return {}, {}


def _calib_torso_fwd(t: float) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    s = _smoothstep(min(1.0, t / 0.35))
    rot = {
        "hips": [10.0 * s, 0.0, 0.0],
        "spine": [12.0 * s, 0.0, 0.0],
        "chest": [14.0 * s, 0.0, 0.0],
        "head": [-24.0 * s, 0.0, 0.0],
        "arm_upper_right": [-8.0 * s, 0.0, 8.0 * s],
        "arm_upper_left": [-8.0 * s, 0.0, -8.0 * s],
        "arm_lower_right": [-15.0 * s, 0.0, 0.0],
        "arm_lower_left": [-15.0 * s, 0.0, 0.0],
    }
    return rot, _ground_pose(rot, {})


def _calib_knee_bend(t: float) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Right thigh forward (-58 X), right knee bent BACKWARD (+88 X). Zero flamingo knee!"""
    s = _smoothstep(min(1.0, t / 0.35))
    rot = {
        "hips": [4.0 * s, 0.0, 0.0],
        "spine": [3.0 * s, 0.0, 0.0],
        "leg_upper_right": [-58.0 * s, 0.0, 0.0],
        "leg_lower_right": [88.0 * s, 0.0, 0.0],
        "foot_right": [18.0 * s, 0.0, 0.0],
        "leg_upper_left": [-4.0 * s, 0.0, 0.0],
        "leg_lower_left": [8.0 * s, 0.0, 0.0],
        "foot_left": [-4.0 * s, 0.0, 0.0],
        "arm_upper_right": [16.0 * s, 0.0, 10.0 * s],
        "arm_lower_right": [-28.0 * s, 0.0, 0.0],
        "arm_upper_left": [-24.0 * s, 0.0, -10.0 * s],
        "arm_lower_left": [-36.0 * s, 0.0, 0.0],
    }
    return rot, _ground_pose(rot, {})


def _calib_elbow_bend(t: float) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Both arms forward (-36 X) and elbows bent FORWARD/UP (-88 X). Zero backward arms!"""
    s = _smoothstep(min(1.0, t / 0.35))
    rot = {
        "spine": [3.0 * s, 0.0, 0.0],
        "chest": [3.0 * s, 0.0, 0.0],
        "arm_upper_right": [-36.0 * s, 0.0, 10.0 * s],
        "arm_lower_right": [-88.0 * s, 0.0, 0.0],
        "arm_upper_left": [-36.0 * s, 0.0, -10.0 * s],
        "arm_lower_left": [-88.0 * s, 0.0, 0.0],
        "leg_upper_right": [-5.0 * s, 0.0, 0.0],
        "leg_lower_right": [10.0 * s, 0.0, 0.0],
        "foot_right": [-5.0 * s, 0.0, 0.0],
        "leg_upper_left": [-5.0 * s, 0.0, 0.0],
        "leg_lower_left": [10.0 * s, 0.0, 0.0],
        "foot_left": [-5.0 * s, 0.0, 0.0],
    }
    return rot, _ground_pose(rot, {})


def _calib_abduct_yaw(t: float) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Verify Z abduction (right +Z, left -Z -> arms lifted cleanly OUTWARD!) & Y torso twist."""
    s = _smoothstep(min(1.0, t / 0.35))
    rot = {
        "chest": [0.0, 26.0 * s, 0.0],
        "head": [0.0, -20.0 * s, 0.0],
        "arm_upper_right": [-8.0 * s, 0.0, 48.0 * s],
        "arm_lower_right": [-18.0 * s, 0.0, 0.0],
        "arm_upper_left": [-8.0 * s, 0.0, -48.0 * s],
        "arm_lower_left": [-18.0 * s, 0.0, 0.0],
    }
    return rot, _ground_pose(rot, {})


# ---------------------------------------------------------------------------
# 2. Gate B Core Unarmed Humanoid Locomotion Clips
# ---------------------------------------------------------------------------
def _pose_idle(t: float, length: float = 2.4) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    ph = 2.0 * math.pi * (t / length)
    breath = math.sin(ph)
    sway = math.sin(ph * 0.5)
    rot = {
        "hips": [2.0 + 0.5 * breath, 3.0 * sway, 1.0 * sway],
        "spine": [1.8 + 0.6 * breath, -1.5 * sway, -0.6 * sway],
        "chest": [1.5 + 1.0 * breath, -2.5 * sway, -0.6 * sway],
        "neck": [-1.2 - 0.5 * breath, 0.0, 0.0],
        "head": [-2.2 - 0.8 * breath, 1.5 * sway, 0.0],
        "arm_upper_right": [3.0 + 1.4 * breath, 0.0, 7.5 + 1.2 * breath],
        "arm_lower_right": [-16.0 - 2.0 * breath, 0.0, 0.0],
        "hand_right": [0.0, 0.0, -3.0],
        "arm_upper_left": [3.0 + 1.4 * breath, 0.0, -7.5 - 1.2 * breath],
        "arm_lower_left": [-16.0 - 2.0 * breath, 0.0, 0.0],
        "hand_left": [0.0, 0.0, 3.0],
        "leg_upper_right": [-4.5 - 0.6 * breath, 0.0, 2.2],
        "leg_lower_right": [9.0 + 1.2 * breath, 0.0, 0.0],
        "foot_right": [-4.5 - 0.6 * breath, 0.0, -2.2],
        "leg_upper_left": [-3.0 - 0.6 * breath, 0.0, -2.2],
        "leg_lower_left": [6.5 + 1.2 * breath, 0.0, 0.0],
        "foot_left": [-3.5 - 0.6 * breath, 0.0, 2.2],
    }
    return rot, _ground_pose(rot, {})


def _pose_walk(t: float, length: float = 0.90) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Natural human walking gait cycle (0.90s = 2 steps):
      u=0.00: Right heel-strike ahead, Left toe-off behind, Left arm forward, Right arm back
      u=0.25: Right mid-stance under hip, Left knee bent behind in passing swing
      u=0.50: Left heel-strike ahead, Right toe-off behind, Right arm forward, Left arm back
      u=0.75: Left mid-stance under hip, Right knee bent behind in passing swing
    """
    u = (t % length) / length
    ph = 2.0 * math.pi * u
    s = math.sin(ph)
    c = math.cos(ph)

    # Right leg phase (c=+1 -> heel strike ahead; c=-1 -> toe-off behind; s=-1 -> passing swing forward)
    # Thigh: negative X = forward, positive X = backward
    r_thigh = -26.0 * c - 4.0 * max(0.0, -s)
    # Knee: ALWAYS >= +4 deg (anatomical backward bend). Peaks ~+46 deg during swing recovery (s < 0)!
    r_knee = 8.0 + 38.0 * (max(0.0, -s) ** 1.2) + 12.0 * max(0.0, -c)
    # Foot: dorsiflexion (-10) at heel strike, plantarflexion (+16) at push-off
    r_foot = -10.0 * max(0.0, c) + 16.0 * max(0.0, -c) - 6.0 * max(0.0, -s)

    # Left leg exact half-cycle mirror (shift by pi -> -c, -s)
    l_thigh = 26.0 * c - 4.0 * max(0.0, s)
    l_knee = 8.0 + 38.0 * (max(0.0, s) ** 1.2) + 12.0 * max(0.0, c)
    l_foot = -10.0 * max(0.0, -c) + 16.0 * max(0.0, c) - 6.0 * max(0.0, s)

    # Natural counter-swing of arms (right arm swings opposite to right leg!)
    r_arm_u = 22.0 * c  # +22 back at right heel-strike, -22 forward at left heel-strike
    r_arm_l = -14.0 - 18.0 * max(0.0, -c)  # deeper forward elbow bend on forward swing
    l_arm_u = -22.0 * c
    l_arm_l = -14.0 - 18.0 * max(0.0, c)

    rot = {
        "hips": [3.5 + 1.0 * abs(s), -5.0 * c, 2.2 * s],
        "spine": [2.5, 4.0 * c, -1.2 * s],
        "chest": [2.0, 6.0 * c, -1.2 * s],
        "neck": [-2.5, -2.5 * c, 0.0],
        "head": [-4.5, -2.5 * c, 0.0],
        "arm_upper_right": [r_arm_u, 0.0, 7.5],
        "arm_lower_right": [r_arm_l, 0.0, 0.0],
        "hand_right": [0.0, 0.0, -2.0],
        "arm_upper_left": [l_arm_u, 0.0, -7.5],
        "arm_lower_left": [l_arm_l, 0.0, 0.0],
        "hand_left": [0.0, 0.0, 2.0],
        "leg_upper_right": [r_thigh, 0.0, 1.2],
        "leg_lower_right": [r_knee, 0.0, 0.0],
        "foot_right": [r_foot, 0.0, -1.2],
        "leg_upper_left": [l_thigh, 0.0, -1.2],
        "leg_lower_left": [l_knee, 0.0, 0.0],
        "foot_left": [l_foot, 0.0, 1.2],
    }
    return rot, _ground_pose(rot, {}, airborne_lift_px=0.0)


def _pose_run(t: float, length: float = 0.60) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """
    Athletic human sprint cycle (0.60s = 2 fast strides):
      - Forward torso lean (+22 deg cumulative, head leveled -17 deg)
      - High forward thigh drive (-48 deg) + anatomical heel kick behind (+86 deg knee!)
      - Pumping arms with forward-bent elbows (-68..-86 deg), zero behind-back twist!
      - Brief clean flight phase (airborne_lift_px up to 1.4px) at double-frequency peaks.
    """
    u = (t % length) / length
    ph = 2.0 * math.pi * u
    s = math.sin(ph)
    c = math.cos(ph)

    # Right leg
    r_thigh = -44.0 * c - 8.0 * max(0.0, -s)
    # Knee bend ALWAYS positive (+14 to +88 deg): absorbs impact slightly at contact, tucks high behind on swing!
    r_knee = 16.0 + 70.0 * (max(0.0, -s) ** 1.1) + 18.0 * max(0.0, -c)
    r_foot = -8.0 * max(0.0, c) + 26.0 * max(0.0, -c) + 12.0 * max(0.0, -s)

    # Left leg mirror
    l_thigh = 44.0 * c - 8.0 * max(0.0, s)
    l_knee = 16.0 + 70.0 * (max(0.0, s) ** 1.1) + 18.0 * max(0.0, c)
    l_foot = -8.0 * max(0.0, -c) + 26.0 * max(0.0, c) + 12.0 * max(0.0, s)

    # Athletic pumping arms (elbows ALWAYS bent forward -64..-86 deg!)
    r_arm_u = 42.0 * c - 4.0
    r_arm_l = -64.0 - 22.0 * max(0.0, -c)
    l_arm_u = -42.0 * c - 4.0
    l_arm_l = -64.0 - 22.0 * max(0.0, c)

    # Brief spring flight at mid-pushoff (twice per cycle)
    flight_px = 1.35 * (max(0.0, math.sin(2.0 * ph - 0.55)) ** 1.5)

    rot = {
        "hips": [7.5 + 1.5 * abs(s), -9.0 * c, 3.2 * s],
        "spine": [8.0, 7.5 * c, -1.8 * s],
        "chest": [7.0, 10.5 * c, -1.8 * s],
        "neck": [-6.5, -4.0 * c, 0.0],
        "head": [-11.5, -5.0 * c, 0.0],
        "arm_upper_right": [r_arm_u, 0.0, 10.0],
        "arm_lower_right": [r_arm_l, 0.0, 0.0],
        "hand_right": [0.0, 0.0, -3.0],
        "arm_upper_left": [l_arm_u, 0.0, -10.0],
        "arm_lower_left": [l_arm_l, 0.0, 0.0],
        "hand_left": [0.0, 0.0, 3.0],
        "leg_upper_right": [r_thigh, 0.0, 1.5],
        "leg_lower_right": [r_knee, 0.0, 0.0],
        "foot_right": [r_foot, 0.0, -1.5],
        "leg_upper_left": [l_thigh, 0.0, -1.5],
        "leg_lower_left": [l_knee, 0.0, 0.0],
        "foot_left": [l_foot, 0.0, 1.5],
    }
    return rot, _ground_pose(rot, {}, airborne_lift_px=flight_px)


def _pose_run_start(t: float, length: float = 0.35) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Smooth explosive acceleration from idle (t=0) directly into run_loop entry (t=0.35)."""
    u = _smoothstep(t / length)
    p_idle = _pose_idle(0.0)
    p_run0 = _pose_run(0.0)
    rot, pos = _pose_blend(p_idle, p_run0, u)
    # Add mid-launch forward drive dip at u=0.45
    dip = math.sin(math.pi * u)
    rot["spine"] = [round(rot.get("spine", [0, 0, 0])[0] + 4.5 * dip, 3), rot.get("spine", [0, 0, 0])[1], rot.get("spine", [0, 0, 0])[2]]
    rot["leg_lower_right"] = [round(max(6.0, rot["leg_lower_right"][0] + 10.0 * dip), 3), 0.0, 0.0]
    rot["leg_lower_left"] = [round(max(6.0, rot["leg_lower_left"][0] + 14.0 * dip), 3), 0.0, 0.0]
    return rot, _ground_pose(rot, pos, airborne_lift_px=0.0)


def _pose_run_stop(t: float, length: float = 0.40) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    """Controlled deceleration from run_loop (t=0) with front-foot brake absorb into calm idle (t=0.40)."""
    u = _smoothstep(t / length)
    p_run0 = _pose_run(0.0)
    p_idle = _pose_idle(0.0)
    rot, pos = _pose_blend(p_run0, p_idle, u)
    # Braking knee absorption peak around u=0.38
    brake = math.sin(math.pi * min(1.0, u / 0.85))
    rot["leg_lower_right"] = [round(max(6.0, rot["leg_lower_right"][0] + 16.0 * brake), 3), 0.0, 0.0]
    rot["leg_lower_left"] = [round(max(6.0, rot["leg_lower_left"][0] + 14.0 * brake), 3), 0.0, 0.0]
    rot["arm_lower_right"] = [round(min(-10.0, rot["arm_lower_right"][0]), 3), 0.0, 0.0]
    rot["arm_lower_left"] = [round(min(-10.0, rot["arm_lower_left"][0]), 3), 0.0, 0.0]
    return rot, _ground_pose(rot, pos, airborne_lift_px=0.0)


# ---------------------------------------------------------------------------
# 3. Sampler + Anatomical Validator + GeckoLib / Blockbench Exporter
# ---------------------------------------------------------------------------
def _assert_anatomical_sanity(clip_name: str, t: float, rot: dict[str, list[float]], pos: dict[str, list[float]]) -> None:
    """Hard gate: mathematically prevents reversed knees, backward elbows, and backward run lean."""
    for knee in ("leg_lower_right", "leg_lower_left"):
        val = rot.get(knee, [0.0, 0.0, 0.0])[0]
        assert val >= -0.01, f"[{clip_name} t={t:.2f}] REVERSED KNEE detected: {knee}.x = {val}"
    for elbow in ("arm_lower_right", "arm_lower_left"):
        val = rot.get(elbow, [0.0, 0.0, 0.0])[0]
        assert val <= 0.01, f"[{clip_name} t={t:.2f}] BACKWARD ELBOW detected: {elbow}.x = {val}"
    if clip_name in ("humanoid_walk_loop", "humanoid_run_start", "humanoid_run_loop", "humanoid_run_stop"):
        torso_pitch = rot.get("hips", [0, 0, 0])[0] + rot.get("spine", [0, 0, 0])[0] + rot.get("chest", [0, 0, 0])[0]
        assert torso_pitch >= 0.0, f"[{clip_name} t={t:.2f}] BACKWARD TORSO LEAN detected: {torso_pitch}"
    min_y = _compute_min_foot_y(rot, pos)
    assert -0.15 <= min_y <= 2.5, f"[{clip_name} t={t:.2f}] Foot height out of bounds: min_y={min_y}"


def sample_clip(
    clip_name: str,
    length: float,
    loop: bool,
    fn: Callable[[float], tuple[dict[str, list[float]], dict[str, list[float]]]],
    step: float = 0.05,
) -> tuple[dict[str, Any], dict[str, Any]]:
    """Sample clip at 20 Hz, validate anatomy on every sample, and return (gecko_anim_obj, bb_anim_obj)."""
    n_steps = int(round(length / step))
    times = [round(i * step, 4) for i in range(n_steps + 1)]
    if abs(times[-1] - length) > 1e-4:
        times.append(round(length, 4))

    bones_gecko: dict[str, dict[str, dict[str, list[float]]]] = {}
    for t in times:
        t_eval = 0.0 if (loop and abs(t - length) < 1e-4) else t
        rot, pos = fn(t_eval)
        _assert_anatomical_sanity(clip_name, t, rot, pos)
        t_key = "0" if t == 0.0 else f"{t:.2f}".rstrip("0").rstrip(".")
        for b in HUMANOID_ORDER:
            if b in rot:
                bones_gecko.setdefault(b, {}).setdefault("rotation", {})[t_key] = [round(float(x), 3) for x in rot[b]]
            if b in pos:
                bones_gecko.setdefault(b, {}).setdefault("position", {})[t_key] = [round(float(x), 3) for x in pos[b]]

    gecko_obj: dict[str, Any] = {
        "loop": loop,
        "animation_length": round(length, 3),
        "bones": bones_gecko,
    }

    # Blockbench animator export
    animators_bb: dict[str, Any] = {}
    for b, bdata in bones_gecko.items():
        gid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"gate_b_v1.bone.{b}"))
        kfs = []
        for chan in ("rotation", "position"):
            for tk, vec in bdata.get(chan, {}).items():
                kfs.append({
                    "channel": chan,
                    "data_points": [{"x": str(vec[0]), "y": str(vec[1]), "z": str(vec[2])}],
                    "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"kf.{clip_name}.{b}.{chan}.{tk}")),
                    "time": float(tk),
                    "color": -1,
                    "interpolation": "linear",
                })
        animators_bb[gid] = {"name": b, "type": "bone", "keyframes": kfs}

    bb_obj = {
        "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"anim.gate_b_v1.{clip_name}")),
        "name": f"animation.humanoid.{clip_name}",
        "loop": "loop" if loop else "hold",
        "override": False,
        "length": round(length, 3),
        "snapping": 20,
        "selected": False,
        "anim_time_update": "",
        "blend_weight": "",
        "start_delay": "",
        "loop_delay": "",
        "animators": animators_bb,
    }
    return gecko_obj, bb_obj


def build_all_gate_b_assets() -> dict[str, Any]:
    clip_specs: list[tuple[str, float, bool, Callable[[float], tuple[dict[str, list[float]], dict[str, list[float]]]]]] = [
        # Part 1: Axis calibration verification clips
        ("calib_neutral", 1.00, True, _calib_neutral),
        ("calib_torso_fwd", 1.00, False, _calib_torso_fwd),
        ("calib_knee_bend", 1.00, False, _calib_knee_bend),
        ("calib_elbow_bend", 1.00, False, _calib_elbow_bend),
        ("calib_abduct_yaw", 1.00, False, _calib_abduct_yaw),
        # Part 2: Gate B Core Unarmed Locomotion Library
        ("humanoid_idle", 2.40, True, lambda t: _pose_idle(t, 2.40)),
        ("humanoid_walk_loop", 0.90, True, lambda t: _pose_walk(t, 0.90)),
        ("humanoid_run_start", 0.35, False, lambda t: _pose_run_start(t, 0.35)),
        ("humanoid_run_loop", 0.60, True, lambda t: _pose_run(t, 0.60)),
        ("humanoid_run_stop", 0.40, False, lambda t: _pose_run_stop(t, 0.40)),
    ]

    gecko_anims: dict[str, Any] = {}
    bb_anims: list[dict[str, Any]] = []
    stats: dict[str, Any] = {}

    for cname, clen, cloop, cfn in clip_specs:
        g_obj, b_obj = sample_clip(cname, clen, cloop, cfn)
        gecko_anims[f"animation.humanoid.{cname}"] = g_obj
        bb_anims.append(b_obj)
        kf_count = sum(
            len(bd.get("rotation", {})) + len(bd.get("position", {}))
            for bd in g_obj["bones"].values()
        )
        stats[cname] = {"length_s": clen, "loop": cloop, "animated_bones": len(g_obj["bones"]), "keyframes": kf_count}

    model_info = export_humanoid_geo_and_bbmodel(animations_bb=bb_anims)
    anim_path = OUT_MODEL_DIR / "ag_d_gate_b_humanoid_v1.animation.json"
    anim_doc = {"format_version": "1.8.0", "animations": gecko_anims}
    anim_path.write_text(json.dumps(anim_doc, indent=2), encoding="utf-8")

    return {
        "model": model_info,
        "anim_path": str(anim_path),
        "anim_bytes": anim_path.stat().st_size,
        "clips": stats,
        "anatomical_sanity_assertions": "PASS (0 reversed knees, 0 backward elbows, 0 backward run lean)",
    }


if __name__ == "__main__":
    res = build_all_gate_b_assets()
    print("GATE_B_HUMANOID_ASSETS_DONE:", json.dumps(res, indent=2))
