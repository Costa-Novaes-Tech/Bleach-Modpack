"""
D9 FASE D0: Versioned Lab Rigs (`ag_d_v3_*`), Polished Symmetrical Texture,
Four Multi-Cube Weapon Families, Outliner Hierarchy Fix, Exact Blockbench ZYX FK,
and GeckoLib Round-Trip Validation.
"""

from __future__ import annotations

import base64
import copy
import hashlib
import io
import json
import math
import urllib.request
import uuid
from pathlib import Path
from typing import Any

import numpy as np
from PIL import Image, ImageDraw

WORKSPACE_ROOT = Path(
    r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack"
)
DESIGN_LAB_DIR = Path(
    r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261110_2115"
)
SOURCE_BBMODEL = Path(
    r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261110_1615\ag_rt_combatant_longsword_source.bbmodel"
)
ROUND_DOCS = (
    WORKSPACE_ROOT
    / "Docs"
    / "poderes"
    / "qa"
    / "antigravity"
    / "d"
    / "rodada-20261110-2115-rig-locomocao-visual"
)
F0_DIR = ROUND_DOCS / "f0_rig_modelos"
F0_SHOTS = F0_DIR / "screenshots"

for _d in [DESIGN_LAB_DIR, ROUND_DOCS, F0_DIR, F0_SHOTS]:
    _d.mkdir(parents=True, exist_ok=True)


def sha256_file(p: Path) -> str:
    h = hashlib.sha256()
    with open(p, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()


def call_bb(action: str, params: dict | None = None, timeout: int = 180) -> dict:
    req = urllib.request.Request(
        "http://127.0.0.1:8787/command",
        data=json.dumps({"action": action, "params": params or {}}).encode("utf-8"),
        headers={"Content-Type": "application/json"},
    )
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return json.load(resp)


# ==============================================================================
# 1. Exact Blockbench Rig Structure & ZYX Forward Kinematics
# ==============================================================================

# Verified parent -> children bone DAG and exact origins (1 block = 16 BB units)
RIG_PARENTS: dict[str, str | None] = {
    "root": None,
    "hips": "root",
    "spine": "hips",
    "chest": "spine",
    "neck": "chest",
    "head": "neck",
    "shoulder_right": "chest",
    "arm_upper_right": "shoulder_right",
    "arm_lower_right": "arm_upper_right",
    "hand_right": "arm_lower_right",
    "socket_weapon_right": "hand_right",
    "shoulder_left": "chest",
    "arm_upper_left": "shoulder_left",
    "arm_lower_left": "arm_upper_left",
    "hand_left": "arm_lower_left",
    "socket_weapon_left": "hand_left",
    "leg_upper_right": "hips",
    "leg_lower_right": "leg_upper_right",
    "foot_right": "leg_lower_right",
    "leg_upper_left": "hips",
    "leg_lower_left": "leg_upper_left",
    "foot_left": "leg_lower_left",
    "sheath_waist_left": "hips",
}

RIG_ORIGINS: dict[str, np.ndarray] = {
    "root": np.array([0.0, 0.0, 0.0]),
    "hips": np.array([0.0, 12.0, 0.0]),
    "spine": np.array([0.0, 12.5, 0.0]),
    "chest": np.array([0.0, 18.5, 0.0]),
    "neck": np.array([0.0, 23.0, 0.0]),
    "head": np.array([0.0, 24.0, 0.0]),
    "shoulder_right": np.array([4.0, 22.0, 0.0]),
    "arm_upper_right": np.array([5.0, 22.0, 0.0]),
    "arm_lower_right": np.array([5.0, 17.0, 0.0]),
    "hand_right": np.array([5.0, 13.0, 0.0]),
    "socket_weapon_right": np.array([5.0, 11.5, -0.5]),
    "shoulder_left": np.array([-4.0, 22.0, 0.0]),
    "arm_upper_left": np.array([-5.0, 22.0, 0.0]),
    "arm_lower_left": np.array([-5.0, 17.0, 0.0]),
    "hand_left": np.array([-5.0, 13.0, 0.0]),
    "socket_weapon_left": np.array([-5.0, 11.5, -0.5]),
    "leg_upper_right": np.array([2.0, 12.0, 0.0]),
    "leg_lower_right": np.array([2.0, 6.5, 0.0]),
    "foot_right": np.array([2.0, 1.5, 0.0]),
    "leg_upper_left": np.array([-2.0, 12.0, 0.0]),
    "leg_lower_left": np.array([-2.0, 6.5, 0.0]),
    "foot_left": np.array([-2.0, 1.5, 0.0]),
    "sheath_waist_left": np.array([-4.6, 11.5, 0.0]),
}

RIG_ORDER = list(RIG_PARENTS.keys())

# Sole corners in world coords at rest (from=[+-0.35, 0, -3.4], to=[+-3.65, 1.7, 1.6])
SOLE_LOCAL_OFFSETS_R = np.array([
    [-1.65, -1.5, -3.4],  # inner toe (relative to foot_right origin [2, 1.5, 0])
    [+1.65, -1.5, -3.4],  # outer toe
    [-1.65, -1.5, +1.6],  # inner heel
    [+1.65, -1.5, +1.6],  # outer heel
    [0.0,   -1.5, -1.2],  # ball center (primary weight contact)
])
SOLE_LOCAL_OFFSETS_L = SOLE_LOCAL_OFFSETS_R.copy()

# Weapon offhand grip offset in socket_weapon_right-relative offset (at [5, 11.5, -0.5])
# Offset is delta from socket_weapon_right origin [5, 11.5, -0.5]
WEAPON_OFFHAND_LOCAL_DELTA = {
    "longsword": np.array([0.0, 0.0, +3.3]),   # second hand grips rear of handle (+z = +2.8 world z)
    "spear": np.array([0.0, 0.0, -7.2]),       # leading left hand grips forward wrap (-z = -7.7 world z toward spearhead!)
    "kanabo": np.array([0.0, 0.0, +3.6]),      # second hand grips rear leather handle (+z = +3.1 world z)
    "offhand": None,                           # left hand holds independent talisman focus!
}

# Primary right-hand socket center offset (middle of hand palm grip at socket origin)
WEAPON_PRIMARY_LOCAL_DELTA = np.array([0.0, 0.0, 0.0])


def rot_zyx_matrix(rx_deg: float, ry_deg: float, rz_deg: float) -> np.ndarray:
    """Verified Blockbench / Three.js 'ZYX' rotation matrix: R = Rz(z) @ Ry(y) @ Rx(x)."""
    ax, ay, az = math.radians(rx_deg), math.radians(ry_deg), math.radians(rz_deg)
    cx, sx = math.cos(ax), math.sin(ax)
    cy, sy = math.cos(ay), math.sin(ay)
    cz, sz = math.cos(az), math.sin(az)
    Rx = np.array([[1.0, 0.0, 0.0], [0.0, cx, -sx], [0.0, sx, cx]])
    Ry = np.array([[cy, 0.0, sy], [0.0, 1.0, 0.0], [-sy, 0.0, cy]])
    Rz = np.array([[cz, -sz, 0.0], [sz, cz, 0.0], [0.0, 0.0, 1.0]])
    return Rz @ Ry @ Rx


def fk_solve(pose_rot: dict[str, list[float]], pose_pos: dict[str, list[float]] | None = None) -> dict[str, tuple[np.ndarray, np.ndarray]]:
    """Return {bone: (world_origin_3, world_rot_3x3)} for all bones using Blockbench ZYX hierarchy."""
    pose_pos = pose_pos or {}
    world: dict[str, tuple[np.ndarray, np.ndarray]] = {}
    for bone in RIG_ORDER:
        parent = RIG_PARENTS[bone]
        rx, ry, rz = pose_rot.get(bone, (0.0, 0.0, 0.0))
        R_local = rot_zyx_matrix(rx, ry, rz)
        dp = np.array(pose_pos.get(bone, (0.0, 0.0, 0.0)), dtype=float)
        if parent is None:
            p_world = RIG_ORIGINS[bone] + dp
            R_world = R_local
        else:
            p_par, R_par = world[parent]
            local_offset = (RIG_ORIGINS[bone] - RIG_ORIGINS[parent]) + dp
            p_world = p_par + R_par @ local_offset
            R_world = R_par @ R_local
        world[bone] = (p_world, R_world)
    return world


def solve_left_arm_ik_to_point(
    pose_rot: dict[str, list[float]],
    pose_pos: dict[str, list[float]],
    target_world: np.ndarray,
    elbow_outward_bias: float = -8.0,
) -> tuple[list[float], list[float], list[float]]:
    """
    Solve (arm_upper_left, arm_lower_left, hand_left) ZYX Euler angles so that
    `socket_weapon_left` meets `target_world` accurately while keeping natural elbow bend.
    Automatically shifts `pose_rot["shoulder_left"]` protraction if target lies near max reach.
    """
    fk = fk_solve(pose_rot, pose_pos)
    p_sh_l, R_sh_l = fk["shoulder_left"]
    # If reach from arm_upper_left to target > 8.8 BB, boost clavicle protraction slightly
    dist_check = float(np.linalg.norm(target_world - fk["arm_upper_left"][0]))
    if dist_check > 8.6 and "shoulder_left" in pose_rot:
        sh = list(pose_rot["shoulder_left"])
        # ry < 0 protracts left shoulder forward (-Z); rz > 0 adducts inward (+X)
        extra = min(14.0, (dist_check - 8.6) * 4.5)
        pose_rot["shoulder_left"] = [sh[0] + 0.3 * extra, sh[1] - extra, sh[2] + 0.5 * extra]
        fk = fk_solve(pose_rot, pose_pos)
        p_sh_l, R_sh_l = fk["shoulder_left"]

    u_x, u_y, u_z = 36.0, 14.0, elbow_outward_bias
    l_x = 58.0

    v_u_off = np.array([-1.0, 0.0, 0.0])
    v_l_off = np.array([0.0, -5.0, 0.0])
    v_s_off = np.array([0.0, -5.5, -0.5])

    def eval_socket(vx, vy, vz, ex):
        Ru = R_sh_l @ rot_zyx_matrix(vx, vy, vz)
        Rl = Ru @ rot_zyx_matrix(ex, 0.0, 0.0)
        p_u = p_sh_l + R_sh_l @ v_u_off
        p_l = p_u + Ru @ v_l_off
        p_s = p_l + Rl @ v_s_off
        return p_s

    for _ in range(60):
        p_cur = eval_socket(u_x, u_y, u_z, l_x)
        err = target_world - p_cur
        if float(np.linalg.norm(err)) < 5e-3:
            break
        params = [u_x, u_y, u_z, l_x]
        J = np.zeros((3, 4))
        eps = 0.15
        for j in range(4):
            p_p = list(params)
            p_p[j] += eps
            J[:, j] = (eval_socket(*p_p) - p_cur) / eps
        reg = np.diag([0.001, 0.002, 0.002, 0.001])
        delta = np.linalg.solve(J.T @ J + reg, J.T @ err)
        # Keep steps bounded for monotonic convergence
        max_d = max(1e-6, float(np.max(np.abs(delta))))
        if max_d > 14.0:
            delta = delta * (14.0 / max_d)
        u_x = float(np.clip(u_x + delta[0], -60.0, 130.0))
        u_y = float(np.clip(u_y + delta[1], -75.0, 75.0))
        u_z = float(np.clip(u_z + delta[2], -45.0, 85.0))
        l_x = float(np.clip(l_x + delta[3], 6.0, 128.0))

    hand_l = [0.0, 0.0, 0.0]
    return [round(u_x, 2), round(u_y, 2), round(u_z, 2)], [round(l_x, 2), 0.0, 0.0], hand_l


def compute_sole_contact_y(pose_rot: dict[str, list[float]], pose_pos: dict[str, list[float]]) -> tuple[float, float]:
    """Return minimum world Y among SOLE_LOCAL_OFFSETS for (right_foot, left_foot)."""
    fk = fk_solve(pose_rot, pose_pos)
    p_r, R_r = fk["foot_right"]
    p_l, R_l = fk["foot_left"]
    yr = min(float((p_r + R_r @ off)[1]) for off in SOLE_LOCAL_OFFSETS_R)
    yl = min(float((p_l + R_l @ off)[1]) for off in SOLE_LOCAL_OFFSETS_L)
    return yr, yl


def solve_leg_pose_to_foot_world(
    hip_world: np.ndarray,
    foot_target_world: np.ndarray,
    hips_rot_deg: tuple[float, float, float] = (0.0, 0.0, 0.0),
) -> tuple[list[float], list[float], list[float]]:
    """
    Solve (leg_upper, leg_lower, foot) rotations so ankle hits `foot_target_world`
    and foot sole remains level on Y=0 ground!
    Thigh length = 5.5 (12->6.5), Shin length = 5.0 (6.5->1.5).
    """
    R_hips = rot_zyx_matrix(*hips_rot_deg)
    # Vector from hip pivot to ankle target expressed in hips-local frame
    d_local = R_hips.T @ (foot_target_world - hip_world)
    dx, dy, dz = float(d_local[0]), float(d_local[1]), float(d_local[2])

    L1, L2 = 5.5, 5.0
    r_sag = math.hypot(dy, dz)
    r_sag = max(1.6, min(L1 + L2 - 0.02, r_sag))

    # Cosine rule for knee bend (anatomical knee bend is negative X!)
    cos_knee = (L1 * L1 + L2 * L2 - r_sag * r_sag) / (2.0 * L1 * L2)
    cos_knee = max(-1.0, min(1.0, cos_knee))
    internal_knee = math.acos(cos_knee)
    knee_rx = -math.degrees(math.pi - internal_knee)  # negative X bends back!

    # Upper leg angle in sagittal YZ plane so total thigh+shin points at (dy, dz):
    # At rx=0, segment points (0, -L, 0). Under Rx(a), (0,-1,0) -> (0, -cos a, -sin a).
    # So target_dir_angle = atan2(-dz, -dy)
    dir_angle = math.atan2(-dz, -dy)
    cos_alpha = (L1 * L1 + r_sag * r_sag - L2 * L2) / (2.0 * L1 * r_sag)
    cos_alpha = max(-1.0, min(1.0, cos_alpha))
    alpha = math.acos(cos_alpha)
    # Knee bends back (+Z, i.e., negative sin), so thigh swings further forward (+alpha)
    thigh_rx = math.degrees(dir_angle + alpha)

    # Slight lateral abduction Z so dx matches if hips shifted laterally:
    # Under Rz(rz) on (0, -L, 0), x = +L * sin(rz)
    thigh_rz = math.degrees(math.asin(max(-0.5, min(0.5, dx / max(1e-4, -dy)))))

    # Keep sole horizontal in world (cancel accumulated X & Z pitch)
    foot_rx = -(hips_rot_deg[0] + thigh_rx + knee_rx)
    foot_ry = -hips_rot_deg[1]
    foot_rz = -(hips_rot_deg[2] + thigh_rz)

    return (
        [round(thigh_rx, 2), 0.0, round(thigh_rz, 2)],
        [round(knee_rx, 2), 0.0, 0.0],
        [round(foot_rx, 2), round(foot_ry, 2), round(foot_rz, 2)],
    )


# ==============================================================================
# 2. Polished Symmetrical Character Texture + Bottom Swatches
# ==============================================================================

def build_polished_texture_b64(src_data_url: str, save_preview_to: Path | None = None) -> str:
    b64 = src_data_url.split(",", 1)[1]
    im = Image.open(io.BytesIO(base64.b64decode(b64))).convert("RGBA")
    draw = ImageDraw.Draw(im)

    # Symmetrical upper arms, hands, pauldrons, torso kimono & cuirass
    im.paste(im.crop((0, 59, 16, 68)), (34, 59))   # arm_upper_right -> arm_upper_left
    im.paste(im.crop((0, 91, 14, 97)), (36, 91))   # hand_right -> hand_left

    # Soften hand_right & hand_left end caps to dark charcoal navy + clean thin cyan wrist band
    gauntlet_dark = (36, 44, 58, 255)
    gauntlet_trim = (56, 189, 248, 255)
    for hx in (0, 36):
        draw.rectangle((hx, 91, hx + 13, 97), fill=gauntlet_dark)
        draw.line((hx + 3, 95, hx + 10, 95), fill=gauntlet_trim)  # subtle 1px wrist ring

    # Symmetrical dark-slate pauldrons (copy pauldron_right [17..35, 70..78] -> left [40..58, 70..78])
    pauldron_slate = (52, 64, 84, 255)
    pauldron_rim = (78, 94, 120, 255)
    draw.rectangle((17, 70, 34, 78), fill=pauldron_slate)
    draw.rectangle((18, 71, 33, 73), fill=pauldron_rim)
    im.paste(im.crop((17, 70, 35, 78)), (40, 70))

    # Symmetrical dark armor boots with clean gold toe plates
    dark_boot = (32, 40, 54, 255)
    boot_trim = (186, 146, 64, 255)
    draw.rectangle((17, 91, 33, 97), fill=dark_boot)
    draw.rectangle((22, 95, 25, 96), fill=boot_trim)
    draw.rectangle((0, 99, 16, 105), fill=dark_boot)
    draw.rectangle((5, 103, 8, 104), fill=boot_trim)

    # Upper kimono matches lower hakama slate-indigo
    im.paste(im.crop((0, 35, 24, 44)), (27, 35))

    # Cohesive cuirass front & back
    cuirass_steel = (44, 54, 72, 255)
    cuirass_edge = (80, 94, 118, 255)
    gold = (192, 152, 68, 255)
    cyan = (56, 189, 248, 255)
    draw.rectangle((19, 99, 36, 105), fill=cuirass_steel)
    draw.rectangle((20, 100, 27, 104), fill=cuirass_edge)
    draw.line((20, 100, 27, 100), fill=gold)
    draw.point((23, 102), fill=cyan)
    draw.point((24, 102), fill=cyan)

    draw.rectangle((0, 107, 17, 113), fill=cuirass_steel)
    draw.rectangle((1, 108, 8, 112), fill=cuirass_edge)
    draw.line((1, 108, 8, 108), fill=gold)

    # Clean Box-UV regions on sheath_body_left & default sword
    blade_steel = (214, 226, 240, 255)
    draw.rectangle((33, 18, 54, 29), fill=blade_steel)
    draw.rectangle((34, 47, 51, 56), fill=blade_steel)
    draw.rectangle((23, 107, 34, 113), fill=blade_steel)
    draw.rectangle((38, 107, 47, 112), fill=(42, 46, 58, 255))
    draw.rectangle((32, 115, 41, 118), fill=gold)

    # Dedicated 8x8 swatches in unused row y=120..127 (for box_uv=False weapon cubes)
    swatches = [
        (0, (132, 92, 54, 255), (110, 74, 42, 255)),      # x=0..7   ash shaft
        (8, (60, 44, 36, 255), (46, 32, 26, 255)),       # x=8..15  charred oak (kanabo)
        (16, (82, 92, 108, 255), (132, 145, 165, 255)),  # x=16..23 forged iron / studs
        (24, (220, 232, 244, 255), (172, 188, 206, 255)),# x=24..31 honed blade steel
        (32, (194, 154, 68, 255), (154, 116, 44, 255)),  # x=32..39 brass / gold
        (40, (140, 46, 52, 255), (102, 32, 36, 255)),    # x=40..47 crimson wrap
        (48, (238, 228, 204, 255), (210, 198, 170, 255)),# x=48..55 parchment talisman
        (56, (56, 204, 244, 255), (26, 128, 168, 255)),  # x=56..63 cyan spirit seal
    ]
    for x0, col, alt in swatches:
        draw.rectangle((x0, 120, x0 + 7, 127), fill=col)
        draw.line((x0, 120, x0 + 7, 120), fill=alt)
        draw.point((x0 + 3, 123), fill=alt)
        draw.point((x0 + 4, 124), fill=alt)

    if save_preview_to:
        im.save(save_preview_to)
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def make_swatch_cube(name: str, x0: float, y0: float, z0: float, x1: float, y1: float, z1: float, origin: list[float], swatch_idx: int) -> dict:
    """Create a box_uv=False cube cleanly textured from swatch index 0..7 in row y=120..127."""
    u0 = swatch_idx * 8 + 1
    u1 = swatch_idx * 8 + 7
    v0, v1 = 121, 127
    return {
        "name": name,
        "box_uv": False,
        "rescale": False,
        "locked": False,
        "from": [x0, y0, z0],
        "to": [x1, y1, z1],
        "autouv": 0,
        "color": 0,
        "origin": origin,
        "faces": {fn: {"uv": [u0, v0, u1, v1], "texture": 0} for fn in ["north", "east", "south", "west", "up", "down"]},
        "type": "cube",
        "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"cube_{name}_{x0}_{z0}")),
    }


def make_group_dict(name: str, origin: list[float], group_uuid: str | None = None) -> dict:
    return {
        "name": name,
        "origin": origin,
        "color": 0,
        "uuid": group_uuid or str(uuid.uuid5(uuid.NAMESPACE_DNS, f"grp_{name}")),
        "export": True,
        "mirror_uv": False,
        "isOpen": False,
        "locked": False,
        "visibility": True,
        "autouv": 0,
        "children": [],
    }


def find_outliner_node(nodes: list, target_uuid: str) -> dict | None:
    for node in nodes:
        if isinstance(node, dict):
            if node.get("uuid") == target_uuid:
                return node
            found = find_outliner_node(node.get("children", []), target_uuid)
            if found is not None:
                return found
    return None


def make_outliner_node(grp_uuid: str, children: list | None = None) -> dict:
    return {
        "uuid": grp_uuid,
        "isOpen": False,
        "export": True,
        "visibility": True,
        "children": children or [],
    }


def weapon_cubes_for_family(family: str) -> tuple[list[dict], list[dict]]:
    """Return (right_socket_cubes, left_socket_cubes) for the chosen weapon family."""
    o_r = [5.0, 11.5, -0.5]
    o_l = [-5.0, 11.5, -0.5]
    # Swatch indices: 0=ash wood, 1=charred oak, 2=iron, 3=steel, 4=brass, 5=crimson wrap, 6=parchment, 7=cyan seal
    if family == "longsword":
        r_cubes = [
            make_swatch_cube("ls_pommel", 4.4, 10.65, 4.2, 5.6, 12.35, 5.4, o_r, 4),
            make_swatch_cube("ls_grip", 4.55, 11.05, -1.55, 5.45, 11.95, 4.2, o_r, 5),
            make_swatch_cube("ls_crossguard", 3.0, 10.75, -2.55, 7.0, 12.25, -1.55, o_r, 4),
            make_swatch_cube("ls_blade_base", 4.6, 11.0, -14.0, 5.4, 12.2, -2.55, o_r, 3),
            make_swatch_cube("ls_blade_spine", 4.75, 11.95, -24.5, 5.25, 12.3, -2.75, o_r, 2),
            make_swatch_cube("ls_blade_mid", 4.62, 11.02, -23.5, 5.38, 12.15, -14.0, o_r, 3),
            make_swatch_cube("ls_blade_tip", 4.68, 11.15, -28.0, 5.32, 12.0, -23.5, o_r, 3),
        ]
        l_cubes = []
        return r_cubes, l_cubes

    if family == "spear":
        r_cubes = [
            make_swatch_cube("sp_butt_cap", 4.45, 10.95, 15.0, 5.55, 12.05, 16.5, o_r, 4),
            make_swatch_cube("sp_shaft_main", 4.55, 11.05, -23.5, 5.45, 11.95, 15.0, o_r, 0),
            make_swatch_cube("sp_wrap_front", 4.48, 10.98, -2.18, 5.52, 12.02, 1.55, o_r, 5),
            make_swatch_cube("sp_wrap_lead", 4.48, 10.98, -9.6, 5.52, 12.02, -5.8, o_r, 5),
            make_swatch_cube("sp_collar", 4.25, 10.75, -25.2, 5.75, 12.25, -23.5, o_r, 4),
            make_swatch_cube("sp_crosslug", 3.5, 11.1, -24.8, 6.5, 11.9, -23.8, o_r, 2),
            make_swatch_cube("sp_head_base", 4.3, 10.9, -32.5, 5.7, 12.1, -25.2, o_r, 3),
            make_swatch_cube("sp_head_tip", 4.55, 11.15, -37.0, 5.45, 11.85, -32.5, o_r, 3),
        ]
        return r_cubes, []

    if family == "kanabo":
        r_cubes = [
            make_swatch_cube("kn_pommel", 4.3, 10.9, 5.5, 5.7, 12.1, 7.2, o_r, 2),
            make_swatch_cube("kn_grip", 4.5, 11.0, -2.6, 5.5, 12.0, 5.5, o_r, 5),
            make_swatch_cube("kn_collar", 3.9, 10.8, -5.0, 6.1, 12.2, -2.6, o_r, 4),
            make_swatch_cube("kn_body_core", 3.6, 10.7, -16.5, 6.4, 12.3, -5.0, o_r, 1),
            make_swatch_cube("kn_head_heavy", 3.3, 10.65, -25.0, 6.7, 12.35, -16.5, o_r, 1),
            make_swatch_cube("kn_stud_ring1", 3.2, 10.58, -10.5, 6.8, 12.42, -8.8, o_r, 2),
            make_swatch_cube("kn_stud_ring2", 3.1, 10.55, -16.2, 6.9, 12.45, -14.4, o_r, 2),
            make_swatch_cube("kn_stud_ring3", 3.1, 10.55, -22.2, 6.9, 12.45, -20.4, o_r, 2),
            make_swatch_cube("kn_end_cap", 3.55, 10.68, -26.4, 6.45, 12.32, -25.0, o_r, 2),
        ]
        return r_cubes, []

    if family == "offhand":
        r_cubes = [
            make_swatch_cube("sb_pommel", 4.45, 10.75, 2.5, 5.55, 12.25, 3.6, o_r, 4),
            make_swatch_cube("sb_grip", 4.58, 11.08, -1.55, 5.42, 11.92, 2.5, o_r, 5),
            make_swatch_cube("sb_guard", 3.5, 10.75, -2.35, 6.5, 12.25, -1.55, o_r, 4),
            make_swatch_cube("sb_blade", 4.65, 11.05, -14.5, 5.35, 12.05, -2.35, o_r, 3),
            make_swatch_cube("sb_tip", 4.72, 11.18, -18.0, 5.28, 11.92, -14.5, o_r, 3),
        ]
        # Soul Talisman / Ofuda Focus in Left Hand (extends forward/down slightly so crisp in profile & front!)
        l_cubes = [
            make_swatch_cube("of_handle_rod", -5.45, 11.0, -1.4, -4.55, 12.0, 1.4, o_l, 0),
            make_swatch_cube("of_brass_clamp", -5.85, 10.9, -2.2, -4.15, 12.1, -1.4, o_l, 4),
            make_swatch_cube("of_parchment", -6.1, 11.2, -6.2, -3.9, 11.8, -2.2, o_l, 6),
            make_swatch_cube("of_spirit_seal", -5.7, 11.78, -5.4, -4.3, 12.02, -2.8, o_l, 7),
        ]
        return r_cubes, l_cubes

    raise ValueError(f"Unknown family: {family}")


def build_d0_model(
    family: str,
    keep_sheath: bool | None = None,
    unified_swap: bool = False,
) -> dict[str, Any]:
    """
    Build a complete Blockbench 5.0 GeckoLib model (`ag_d_v3_<family>` or `ag_d_v3_swap`)
    from `SOURCE_BBMODEL`, with clean symmetrical texture, proper outliner nesting of
    `socket_weapon_left` under `hand_left`, and crisp 3D weapon geometry.
    """
    with open(SOURCE_BBMODEL, "r", encoding="utf-8") as f:
        data = copy.deepcopy(json.load(f))

    model_name = "ag_d_v3_swap" if unified_swap else f"ag_d_v3_{family}"
    data["name"] = model_name
    data["model_identifier"] = model_name
    data["animations"] = []

    tex_preview = F0_DIR / "ag_d_combatant_v3_texture.png"
    data["textures"][0]["name"] = "ag_d_combatant_v3.png"
    data["textures"][0]["source"] = build_polished_texture_b64(
        data["textures"][0]["source"], save_preview_to=tex_preview if not tex_preview.exists() else None
    )

    grp_by_name = {g["name"]: g for g in data["groups"]}

    # Remove original placeholder right-hand sword cubes cleanly (kept clean multi-part weapons instead!)
    old_sword_uuids = {
        el["uuid"] for el in data["elements"] if el["name"].startswith("sword_")
    }
    if keep_sheath is None:
        keep_sheath = family in ("longsword", "offhand") or unified_swap
    sheath_uuids = (
        set()
        if keep_sheath
        else {el["uuid"] for el in data["elements"] if el["name"].startswith("sheath_")}
    )
    removed_uuids = old_sword_uuids | sheath_uuids
    data["elements"] = [el for el in data["elements"] if el["uuid"] not in removed_uuids]

    def prune_outliner(nodes: list) -> list:
        res = []
        for n in nodes:
            if isinstance(n, str):
                if n not in removed_uuids:
                    res.append(n)
            elif isinstance(n, dict):
                if not keep_sheath and n.get("uuid") == grp_by_name["sheath_waist_left"]["uuid"]:
                    continue
                n["children"] = prune_outliner(n.get("children", []))
                res.append(n)
        return res

    data["outliner"] = prune_outliner(data["outliner"])
    if not keep_sheath:
        data["groups"] = [g for g in data["groups"] if g["name"] != "sheath_waist_left"]

    # Ensure socket_weapon_left exists under hand_left in BOTH groups & outliner
    sock_l_uuid = "d7010001-aaaa-bbbb-cccc-000000000001"
    if "socket_weapon_left" not in grp_by_name:
        sock_l_grp = make_group_dict("socket_weapon_left", [-5.0, 11.5, -0.5], sock_l_uuid)
        data["groups"].append(sock_l_grp)
        grp_by_name["socket_weapon_left"] = sock_l_grp

    out_sock_r = find_outliner_node(data["outliner"], grp_by_name["socket_weapon_right"]["uuid"])
    out_hand_l = find_outliner_node(data["outliner"], grp_by_name["hand_left"]["uuid"])
    assert out_sock_r is not None and out_hand_l is not None

    out_sock_l = find_outliner_node(out_hand_l["children"], sock_l_uuid)
    if out_sock_l is None:
        out_sock_l = make_outliner_node(sock_l_uuid, [])
        out_hand_l["children"].append(out_sock_l)

    if not unified_swap:
        r_cubes, l_cubes = weapon_cubes_for_family(family)
        for c in r_cubes:
            data["elements"].append(c)
            out_sock_r["children"].append(c["uuid"])
        for c in l_cubes:
            data["elements"].append(c)
            out_sock_l["children"].append(c["uuid"])
    else:
        # Unified weapon-swap rig: named child groups under sockets toggled cleanly via scale keyframes
        for fam, prop_name in [
            ("longsword", "prop_longsword"),
            ("spear", "prop_spear"),
            ("kanabo", "prop_kanabo"),
            ("offhand", "prop_shortsword"),
        ]:
            r_cubes, l_cubes = weapon_cubes_for_family(fam)
            p_grp = make_group_dict(prop_name, [5.0, 11.5, -0.5])
            data["groups"].append(p_grp)
            p_out = make_outliner_node(p_grp["uuid"], [])
            for c in r_cubes:
                c["name"] = f"sw_{fam}_{c['name']}"
                c["uuid"] = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"sw_{c['name']}"))
                data["elements"].append(c)
                p_out["children"].append(c["uuid"])
            out_sock_r["children"].append(p_out)

            if l_cubes:
                pl_grp = make_group_dict("prop_talisman", [-5.0, 11.5, -0.5])
                data["groups"].append(pl_grp)
                pl_out = make_outliner_node(pl_grp["uuid"], [])
                for c in l_cubes:
                    c["name"] = f"sw_{fam}_{c['name']}"
                    c["uuid"] = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"sw_{c['name']}"))
                    data["elements"].append(c)
                    pl_out["children"].append(c["uuid"])
                out_sock_l["children"].append(pl_out)

    return data


def export_and_validate_d0():
    print("[FASE D0] Construindo e validando variantes versionadas `ag_d_v3_*` no Blockbench 5.2.2...")
    summary = {}
    targets = ["longsword", "spear", "kanabo", "offhand", "swap"]
    for t in targets:
        bb_data = build_d0_model("longsword" if t == "swap" else t, unified_swap=(t == "swap"))
        bb_path = DESIGN_LAB_DIR / f"ag_d_v3_{t}.bbmodel"
        geo_path = DESIGN_LAB_DIR / f"ag_d_v3_{t}.geo.json"
        bb_path.write_text(json.dumps(bb_data, indent=2), encoding="utf-8")

        res_load = call_bb("load_project", {"path": str(bb_path).replace("\\", "/")})
        assert res_load.get("ok"), f"load_project failed for {t}: {res_load}"

        res_cm = call_bb("check_model")["result"]
        res_cr = call_bb("check_rig")["result"]
        res_ac = call_bb("audit_complexity", {"target": "character"})["result"]

        # Multi-view screenshots of the 4 main weapon families
        shot_files = []
        if t != "swap":
            res_sv = call_bb(
                "screenshot_views",
                {"views": ["front", "left", "front_right", "back"], "width": 560, "height": 440},
            )["result"]
            views_map = {}
            for s in res_sv.get("shots", []):
                v = s.get("view")
                raw = base64.b64decode(s["data_url"].split(",", 1)[1])
                views_map[v] = Image.open(io.BytesIO(raw)).convert("RGB")
            imgs = [views_map[v] for v in ["front", "left", "front_right", "back"] if v in views_map]
            sheet = Image.new("RGB", (sum(i.width for i in imgs), imgs[0].height))
            x = 0
            for i in imgs:
                sheet.paste(i, (x, 0))
                x += i.width
            sheet_p = F0_SHOTS / f"d0_{t}_multiview.png"
            sheet.save(sheet_p)
            shot_files.append(str(sheet_p))

        # GeckoLib .geo.json export & re-import round-trip check
        res_exp = call_bb("export_project", {"path": str(geo_path).replace("\\", "/")})
        assert res_exp.get("ok") and geo_path.exists(), f"export_project failed for {t}"

        res_re = call_bb("load_project", {"path": str(geo_path).replace("\\", "/")})
        assert res_re.get("ok"), f"re-import failed for {t}"
        re_cm = call_bb("check_model")["result"]
        re_cr = call_bb("check_rig")["result"]

        summary[t] = {
            "bbmodel": str(bb_path),
            "bbmodel_bytes": bb_path.stat().st_size,
            "bbmodel_sha256": sha256_file(bb_path),
            "geo_json": str(geo_path),
            "geo_bytes": geo_path.stat().st_size,
            "geo_sha256": sha256_file(geo_path),
            "cubes": res_cm.get("cubes"),
            "groups": res_cm.get("groups"),
            "check_model_issues": res_cm.get("issue_count"),
            "check_rig_issues": res_cr.get("issue_count"),
            "check_rig_verdict": res_cr.get("verdict"),
            "complexity_verdict": res_ac.get("verdict"),
            "roundtrip_ok": (re_cm.get("issue_count") == 0 and re_cr.get("issue_count") == 0),
            "roundtrip_model_issues": re_cm.get("issue_count"),
            "roundtrip_rig_issues": re_cr.get("issue_count"),
            "multiview_png": shot_files,
        }
        print(
            f"  [D0:{t:10s}] cubes={summary[t]['cubes']} groups={summary[t]['groups']} "
            f"model_issues={summary[t]['check_model_issues']} rig_issues={summary[t]['check_rig_issues']} "
            f"roundtrip_ok={summary[t]['roundtrip_ok']} geo={summary[t]['geo_bytes']}B"
        )

    out_json = F0_DIR / "d0_validation_summary.json"
    out_json.write_text(json.dumps(summary, indent=2), encoding="utf-8")
    print(f"[FASE D0] Resumo salvo em {out_json}")
    return summary


if __name__ == "__main__":
    export_and_validate_d0()
