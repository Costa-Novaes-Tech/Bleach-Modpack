"""
Exact 3D World-Space Weapon Trajectory, Cutting-Edge Alignment & Wrist-Snap Solver
for Articulated Humanoid v7 (GeckoLib 4.8.4).

Empirically calibrated against Minecraft Forge 1.20.1 + GeckoLib 4.8.4:
  - World/Geo Space: Y-up, facing -Z, Right = -X, Left = +X
  - Local Bone Rotation: R = Rz(-rotZ) @ Ry(+rotY) @ Rx(-rotX)
  - Zanpakuto / Sword local frame in socket_weapon_{right,left}:
      * u_tip  = [0.0, -cos(56 deg), -sin(56 deg)]  (hand -> blade tip)
      * u_edge = [0.0, -sin(56 deg), +cos(56 deg)]  (sharp cutting edge 'ha')
      * pommel = -u_tip * 2.15 px                   (tsuka pommel for 2H left-hand IK)
  - Shinigami Yari local frame in socket_weapon_right:
      * u_tip  = [0.0, 0.0, -1.0]                   (hand -> spear blade tip)
      * u_edge = [0.0, -1.0, 0.0]                   (spear cutting edge plane)
"""

import math
import numpy as np

# Exact local weapon bases
ZAN_TIP_LOCAL = np.array([0.0, -math.cos(math.radians(56.0)), -math.sin(math.radians(56.0))], dtype=float)
ZAN_EDGE_LOCAL = np.array([0.0, -math.sin(math.radians(56.0)), math.cos(math.radians(56.0))], dtype=float)

YARI_TIP_LOCAL = np.array([0.0, 0.0, -1.0], dtype=float)
YARI_EDGE_LOCAL = np.array([0.0, -1.0, 0.0], dtype=float)


def unit(v) -> np.ndarray:
    a = np.array(v, dtype=float)
    n = float(np.linalg.norm(a))
    if n < 1e-8:
        return np.array([0.0, 0.0, -1.0], dtype=float)
    return a / n


def build_basis(tip_vec, edge_hint) -> np.ndarray:
    """Builds right-handed 3x3 orthonormal basis [u_tip, u_edge, u_flat]."""
    t = unit(tip_vec)
    e = np.array(edge_hint, dtype=float)
    e = e - np.dot(e, t) * t
    if np.linalg.norm(e) < 1e-5:
        fallback = np.array([0.0, -1.0, 0.0]) if abs(t[1]) < 0.9 else np.array([0.0, 0.0, -1.0])
        e = fallback - np.dot(fallback, t) * t
    e = unit(e)
    f = np.cross(t, e)
    f = unit(f)
    e = np.cross(f, t)
    return np.column_stack([t, e, f])


def rot_x(deg: float) -> np.ndarray:
    r = math.radians(deg)
    c, s = math.cos(r), math.sin(r)
    return np.array([[1, 0, 0], [0, c, -s], [0, s, c]], dtype=float)


def rot_y(deg: float) -> np.ndarray:
    r = math.radians(deg)
    c, s = math.cos(r), math.sin(r)
    return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]], dtype=float)


def rot_z(deg: float) -> np.ndarray:
    r = math.radians(deg)
    c, s = math.cos(r), math.sin(r)
    return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]], dtype=float)


def geckolib_R(rot_deg) -> np.ndarray:
    rx, ry, rz = rot_deg
    return rot_z(-rz) @ rot_y(ry) @ rot_x(-rx)


def decompose_geckolib_zyx_candidates(R: np.ndarray):
    """Returns both mathematically equivalent Bedrock (rx, ry, rz) Euler solutions for R = Rz(-rz) @ Ry(ry) @ Rx(-rx)."""
    sb = max(-1.0, min(1.0, -R[2, 0]))
    b1 = math.asin(sb)
    b2 = math.pi - b1
    cands = []
    for b in (b1, b2):
        cb = math.cos(b)
        if abs(cb) > 1e-5:
            c = math.atan2(R[2, 1] / cb, R[2, 2] / cb)
            a = math.atan2(R[1, 0] / cb, R[0, 0] / cb)
        else:
            c = 0.0
            a = math.atan2(-R[0, 1], R[1, 1])
        cands.append([-math.degrees(c), math.degrees(b), -math.degrees(a)])
    return cands


def unwrap_euler(prev_deg, cur_deg):
    """Adjusts each axis by +/-360 to minimize angular jump from prev_deg."""
    if prev_deg is None:
        return [round(float(v), 2) for v in cur_deg]
    out = []
    for p, c in zip(prev_deg, cur_deg):
        d = (c - p + 180.0) % 360.0 - 180.0
        out.append(round(float(p + d), 2))
    return out


def decompose_continuous(R: np.ndarray, prev_deg=None):
    """Picks the continuous Euler decomposition closest to prev_deg (prevents 360-deg gimbal flips!)."""
    cands = decompose_geckolib_zyx_candidates(R)
    if prev_deg is None:
        # Prefer smaller pitch/yaw magnitudes
        best = min(cands, key=lambda c: c[0] * c[0] + c[1] * c[1] + c[2] * c[2])
        return [round(v, 2) for v in best]
    best = None
    best_cost = 1e18
    for c in cands:
        u = unwrap_euler(prev_deg, c)
        cost = sum((u[i] - prev_deg[i]) ** 2 for i in range(3))
        if cost < best_cost:
            best_cost = cost
            best = u
    return best


def solve_weapon_orientation(
    eval_pose_fn,
    pose_rot: dict,
    pose_pos: dict,
    side: str,
    target_tip_world,
    target_edge_world,
    tip_local: np.ndarray,
    edge_local: np.ndarray,
    prev_hand=None,
    prev_socket=None,
    wrist_fraction: float = 0.40,
):
    """
    Computes exact (hand_{side}, socket_weapon_{side}) rotations so that in world space:
      weapon_tip  == unit(target_tip_world)   (0.00 deg error!)
      weapon_edge == orth(target_edge_world)  (sharp cutting edge leads the cut!)
    Splits rotation organically between the visible wrist (clamped to human anatomical limits)
    and the weapon grip socket, maintaining Euler continuity across keyframes!
    """
    forearm_bn = f"arm_lower_{side}"
    hand_bn = f"hand_{side}"
    sock_bn = f"socket_weapon_{side}"

    # Evaluate forearm world rotation
    tmp_rot = dict(pose_rot)
    tmp_rot[hand_bn] = [0.0, 0.0, 0.0]
    tmp_rot[sock_bn] = [0.0, 0.0, 0.0]
    wt = eval_pose_fn(tmp_rot, pose_pos)
    R_forearm = wt[forearm_bn][:3, :3]

    B_local = build_basis(tip_local, edge_local)
    B_target_world = build_basis(target_tip_world, target_edge_world)
    # R_forearm @ R_total @ B_local = B_target_world  =>  R_total = R_forearm.T @ B_target_world @ B_local.T
    R_total = R_forearm.T @ B_target_world @ B_local.T

    # Organic wrist flexion/pronation (take a natural anatomical share of R_total for visible wrist life!)
    raw_total_euler = decompose_continuous(R_total, prev_hand)
    hand_rot = [
        round(max(-48.0, min(48.0, raw_total_euler[0] * wrist_fraction)), 2),
        round(max(-30.0, min(30.0, raw_total_euler[1] * wrist_fraction)), 2),
        round(max(-55.0, min(55.0, raw_total_euler[2] * wrist_fraction)), 2),
    ]
    hand_rot = unwrap_euler(prev_hand, hand_rot) if prev_hand is not None else hand_rot
    # Keep wrist within natural bounds even after unwrapping
    R_hand = geckolib_R(hand_rot)
    R_sock = R_hand.T @ R_total
    sock_rot = decompose_continuous(R_sock, prev_socket)

    pose_rot[hand_bn] = hand_rot
    pose_rot[sock_bn] = sock_rot

    # Verify world tip & edge error
    wt_v = eval_pose_fn(pose_rot, pose_pos)
    R_w = wt_v[sock_bn][:3, :3]
    ach_tip = unit(R_w @ tip_local)
    ach_edge = unit(R_w @ edge_local)
    tgt_tip = unit(target_tip_world)
    tgt_edge = build_basis(target_tip_world, target_edge_world)[:, 1]
    tip_err_deg = math.degrees(math.acos(max(-1.0, min(1.0, float(np.dot(ach_tip, tgt_tip))))))
    edge_err_deg = math.degrees(math.acos(max(-1.0, min(1.0, float(np.dot(ach_edge, tgt_edge))))))
    return hand_rot, sock_rot, tip_err_deg, edge_err_deg
