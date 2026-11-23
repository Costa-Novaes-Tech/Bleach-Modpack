"""
D10 FASE D0 (v4 Refinement): 4-Layer Detailed Samurai/Shinigami Combatant Rigs
(`ag_d_v4_{longsword,spear,kanabo,offhand,swap}`), Enriched Palette Swatches,
Non-Overlapping Unified Weapon-Swap Hierarchy (`check_model == 0`), Close-Hip
Waist Scabbard, and Reused Exact Blockbench ZYX FK/IK Solvers.
"""

from __future__ import annotations

import base64
import copy
import io
import json
import math
import uuid
from pathlib import Path
from typing import Any

from PIL import Image, ImageDraw

from d9_rig_and_weapons import (
    RIG_ORDER,
    RIG_ORIGINS,
    RIG_PARENTS,
    SOLE_LOCAL_OFFSETS_L,
    SOLE_LOCAL_OFFSETS_R,
    SOURCE_BBMODEL,
    WEAPON_OFFHAND_LOCAL_DELTA,
    WEAPON_PRIMARY_LOCAL_DELTA,
    WORKSPACE_ROOT,
    build_polished_texture_b64,
    compute_sole_contact_y,
    find_outliner_node,
    fk_solve,
    make_group_dict,
    make_outliner_node,
    rot_zyx_matrix,
    sha256_file,
    solve_left_arm_ik_to_point,
    solve_leg_pose_to_foot_world,
)

DESIGN_LAB_V4_DIR = Path(
    r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261111_v4"
)
ROUND_V4_DOCS = (
    WORKSPACE_ROOT
    / "Docs"
    / "poderes"
    / "qa"
    / "antigravity"
    / "d"
    / "rodada-20261111-v4-refinamento"
)
F0_V4_DIR = ROUND_V4_DOCS / "f0_rig_modelos"
F1_V4_DIR = ROUND_V4_DOCS / "f1_locomocao_e_ataques"
F2_V4_DIR = ROUND_V4_DOCS / "f2_colisao_obb_e_metricas"
F3_V4_DIR = ROUND_V4_DOCS / "f3_comparativo_v3_vs_v4"
VIDEOS_V4_DIR = ROUND_V4_DOCS / "videos_20fps"

for _d in [
    DESIGN_LAB_V4_DIR,
    ROUND_V4_DOCS,
    F0_V4_DIR,
    F1_V4_DIR,
    F2_V4_DIR,
    F3_V4_DIR,
    VIDEOS_V4_DIR,
]:
    _d.mkdir(parents=True, exist_ok=True)

# Non-overlapping rest X-offsets for unified ag_d_v4_swap props under socket_weapon_right
SWAP_PROP_REST_OFFSETS: dict[str, list[float]] = {
    "prop_longsword": [0.0, 0.0, 0.0],
    "prop_shortsword": [5.2, 0.0, 0.0],
    "prop_kanabo": [10.4, 0.0, 0.0],
    "prop_spear": [15.6, 0.0, 0.0],
    "prop_talisman": [0.0, 0.0, 0.0],
}

# Precomputed sole-to-world and hand-to-weapon tips for v4
WEAPON_TIP_LOCAL_V4: dict[str, list[float]] = {
    "longsword": [0.0, 0.0, -28.0],
    "spear": [0.0, 0.0, -37.5],
    "kanabo": [0.0, 0.0, -26.0],
    "offhand": [0.0, 0.0, -18.5],
}


def build_v4_texture_b64(src_data_url: str, save_preview_to: Path | None = None) -> str:
    """
    Start from v3 symmetrical texture (`y=120..127` holds swatches 0..7) and
    populate unused top strip `y=0..15` (`64x16`) with swatches 8..15 for
    multi-layer samurai armor plates, gunmetal, lacquer, leather, silver & cyan visor.
    """
    base_url = build_polished_texture_b64(src_data_url, save_preview_to=None)
    b64 = base_url.split(",", 1)[1]
    im = Image.open(io.BytesIO(base64.b64decode(b64))).convert("RGBA")
    draw = ImageDraw.Draw(im)

    # Extra swatches 8..15 in completely unused row y=0..7 (no cube UVs in SOURCE_BBMODEL map y < 18)
    extra_swatches = [
        (0, (48, 59, 79, 255), (78, 94, 120, 255)),      # 8: slate armor plate
        (8, (32, 39, 51, 255), (58, 70, 88, 255)),       # 9: gunmetal / joints
        (16, (38, 48, 72, 255), (62, 78, 114, 255)),     # 10: indigo cloth
        (24, (24, 28, 36, 255), (52, 60, 74, 255)),      # 11: lacquered obsidian
        (32, (154, 38, 48, 255), (196, 62, 72, 255)),    # 12: crimson lacquer
        (40, (204, 216, 232, 255), (236, 244, 255, 255)),# 13: honed silver edge
        (48, (116, 78, 48, 255), (146, 102, 66, 255)),   # 14: saddle leather
        (56, (72, 224, 255, 255), (186, 248, 255, 255)), # 15: luminous spirit cyan
    ]
    for x0, col, hi in extra_swatches:
        draw.rectangle((x0, 0, x0 + 7, 7), fill=col)
        draw.rectangle((x0 + 1, 1, x0 + 6, 2), fill=hi)
        draw.point((x0 + 2, 5), fill=hi)
        draw.point((x0 + 5, 4), fill=hi)

    if save_preview_to:
        im.save(save_preview_to)
    buf = io.BytesIO()
    im.save(buf, format="PNG")
    return "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")


def make_v4_swatch_cube(
    name: str,
    x0: float,
    y0: float,
    z0: float,
    x1: float,
    y1: float,
    z1: float,
    origin: list[float],
    swatch_idx: int,
    rotation: list[float] | None = None,
    uid_salt: str = "",
) -> dict[str, Any]:
    """
    Create a box_uv=False cube mapped cleanly inside swatch 0..7 (y=120..127)
    or 8..15 (y=0..7) with safe 1px inset (area = 36 px^2 >= 1).
    """
    assert 0 <= swatch_idx <= 15, f"Invalid swatch_idx {swatch_idx}"
    assert x1 > x0 + 0.04 and y1 > y0 + 0.04 and z1 > z0 + 0.04, f"Degenerate cube {name}"

    if swatch_idx < 8:
        col_idx = swatch_idx
        v0, v1 = 121, 127
    else:
        col_idx = swatch_idx - 8
        v0, v1 = 1, 7

    u0 = col_idx * 8 + 1
    u1 = col_idx * 8 + 7
    cube: dict[str, Any] = {
        "name": name,
        "box_uv": False,
        "rescale": False,
        "locked": False,
        "from": [round(x0, 4), round(y0, 4), round(z0, 4)],
        "to": [round(x1, 4), round(y1, 4), round(z1, 4)],
        "autouv": 0,
        "color": 0,
        "origin": [round(float(v), 4) for v in origin],
        "faces": {
            fn: {"uv": [u0, v0, u1, v1], "texture": 0}
            for fn in ("north", "east", "south", "west", "up", "down")
        },
        "type": "cube",
        "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"v4_{uid_salt}_{name}_{x0}_{y0}_{z0}")),
    }
    if rotation is not None:
        cube["rotation"] = [round(float(v), 4) for v in rotation]
    return cube


def weapon_cubes_for_family_v4(
    family: str, dx: float = 0.0, dy: float = 0.0, dz: float = 0.0
) -> tuple[list[dict[str, Any]], list[dict[str, Any]]]:
    """
    Build layered v4 multi-part weapon meshes with optional local bind-pose translation
    `(dx, dy, dz)` so unified swap models never stack cubes on identical coordinates.
    """
    o_r = [5.0 + dx, 11.5 + dy, -0.5 + dz]
    o_l = [-5.0, 11.5, -0.5]

    def rc(name, x0, y0, z0, x1, y1, z1, sw, rot=None):
        return make_v4_swatch_cube(
            name,
            x0 + dx,
            y0 + dy,
            z0 + dz,
            x1 + dx,
            y1 + dy,
            z1 + dz,
            o_r,
            sw,
            rotation=rot,
            uid_salt=f"{family}_{dx}",
        )

    def lc(name, x0, y0, z0, x1, y1, z1, sw, rot=None):
        return make_v4_swatch_cube(
            name,
            x0,
            y0,
            z0,
            x1,
            y1,
            z1,
            o_l,
            sw,
            rotation=rot,
            uid_salt=f"{family}_l",
        )

    if family == "longsword":
        r_cubes = [
            rc("ls_pommel_cap", 4.35, 10.6, 4.4, 5.65, 12.4, 5.5, 4),
            rc("ls_pommel_ring", 4.5, 10.8, 3.85, 5.5, 12.2, 4.35, 2),
            rc("ls_grip", 4.56, 11.04, -1.45, 5.44, 11.96, 3.8, 5),
            rc("ls_menuki_inlay", 4.44, 11.28, 0.35, 5.56, 11.72, 2.25, 4),
            rc("ls_crossguard", 2.85, 10.65, -2.45, 7.15, 12.35, -1.5, 4),
            rc("ls_habaki_collar", 4.48, 10.9, -3.55, 5.52, 12.32, -2.5, 13),
            rc("ls_blade_base", 4.62, 11.02, -13.8, 5.38, 12.18, -3.6, 3),
            rc("ls_blade_mid", 4.64, 11.05, -23.2, 5.36, 12.12, -13.85, 3),
            rc("ls_blade_spine", 4.76, 11.98, -24.2, 5.24, 12.36, -3.65, 9),
            rc("ls_blade_edge_glow", 4.74, 10.92, -23.0, 5.26, 11.12, -3.7, 13),
            rc("ls_blade_tip", 4.68, 11.18, -28.4, 5.32, 11.98, -23.25, 13),
        ]
        return r_cubes, []

    if family == "spear":
        r_cubes = [
            rc("sp_butt_ferrule", 4.42, 10.92, 15.2, 5.58, 12.08, 16.8, 4),
            rc("sp_butt_spike", 4.65, 11.15, 16.85, 5.35, 11.85, 18.0, 13),
            rc("sp_shaft_main", 4.56, 11.06, -23.2, 5.44, 11.94, 15.15, 0),
            rc("sp_wrap_rear", 4.46, 10.96, 3.2, 5.54, 12.04, 7.2, 5),
            rc("sp_wrap_front", 4.46, 10.96, -2.2, 5.54, 12.04, 1.5, 5),
            rc("sp_wrap_lead", 4.46, 10.96, -9.8, 5.54, 12.04, -5.8, 12),
            rc("sp_collar_gold", 4.2, 10.7, -25.1, 5.8, 12.3, -23.25, 4),
            rc("sp_crosslug_bar", 3.25, 11.08, -24.75, 6.75, 11.92, -23.75, 9),
            rc("sp_crosslug_studs", 3.05, 11.2, -24.55, 6.95, 11.8, -23.95, 4),
            rc("sp_head_ridge", 4.65, 11.22, -34.2, 5.35, 11.78, -25.02, 9),
            rc("sp_head_blade", 4.28, 10.92, -32.8, 5.72, 12.08, -25.18, 13),
            rc("sp_head_tip", 4.58, 11.16, -37.8, 5.42, 11.84, -32.85, 13),
        ]
        return r_cubes, []

    if family == "kanabo":
        r_cubes = [
            rc("kn_pommel_ring", 4.45, 10.95, 6.85, 5.55, 12.05, 7.8, 4),
            rc("kn_pommel_cap", 4.25, 10.85, 5.4, 5.75, 12.15, 6.8, 9),
            rc("kn_grip", 4.5, 11.0, -2.5, 5.5, 12.0, 5.35, 14),
            rc("kn_grip_wrap", 4.42, 10.92, -1.4, 5.58, 12.08, 2.2, 5),
            rc("kn_collar", 3.85, 10.75, -5.0, 6.15, 12.25, -2.55, 4),
            rc("kn_body_taper", 3.62, 10.68, -16.2, 6.38, 12.32, -5.05, 1),
            rc("kn_head_club", 3.3, 10.58, -24.8, 6.7, 12.42, -16.25, 1),
            rc("kn_iron_band1", 3.18, 10.52, -10.4, 6.82, 12.48, -8.8, 9),
            rc("kn_iron_band2", 3.05, 10.48, -16.0, 6.95, 12.52, -14.3, 9),
            rc("kn_iron_band3", 3.02, 10.48, -22.1, 6.98, 12.52, -20.4, 9),
            rc("kn_studs_lr_a", 2.75, 11.15, -21.8, 7.25, 11.85, -20.7, 13),
            rc("kn_studs_ud_a", 4.65, 10.12, -15.7, 5.35, 12.88, -14.6, 13),
            rc("kn_end_cap", 3.55, 10.65, -26.4, 6.45, 12.35, -24.85, 9),
        ]
        return r_cubes, []

    if family == "offhand":
        r_cubes = [
            rc("sb_pommel", 4.42, 10.72, 2.6, 5.58, 12.28, 3.7, 4),
            rc("sb_grip", 4.56, 11.06, -1.45, 5.44, 11.94, 2.55, 5),
            rc("sb_guard", 3.4, 10.72, -2.46, 6.6, 12.28, -1.48, 4),
            rc("sb_habaki", 4.52, 10.95, -3.25, 5.48, 12.18, -2.45, 13),
            rc("sb_blade", 4.65, 11.04, -14.5, 5.35, 12.06, -3.3, 3),
            rc("sb_spine", 4.78, 11.92, -14.8, 5.22, 12.22, -3.35, 9),
            rc("sb_tip", 4.72, 11.18, -18.4, 5.28, 11.92, -14.55, 13),
        ]
        l_cubes = [
            lc("of_handle_rod", -5.4, 11.05, -1.35, -4.6, 11.95, 1.45, 0),
            lc("of_butt_cap", -5.54, 10.9, 1.5, -4.46, 12.1, 2.35, 4),
            lc("of_brass_clamp", -5.94, 10.86, -2.25, -4.06, 12.14, -1.4, 4),
            lc("of_parchment", -6.22, 11.22, -6.5, -3.78, 11.78, -2.32, 6),
            lc("of_crimson_border", -6.34, 11.34, -6.66, -3.66, 11.66, -5.85, 12),
            lc("of_spirit_seal", -5.72, 11.76, -5.55, -4.28, 12.06, -2.85, 15),
        ]
        return r_cubes, l_cubes

    raise ValueError(f"Unknown family: {family}")


def build_armor_and_kabuto_cubes() -> dict[str, list[dict[str, Any]]]:
    """
    Define layered 3D humanoid armor plates per bone (`~82` additional cubes on top
    of the `21` kept core cubes => `~103` total humanoid cubes before weapons).
    Every plate embeds >=0.12 BB into its carrier layer or stands proud >=0.15 BB,
    leaving ZERO coplanar kissing faces (`check_model == 0`).
    """
    o_head = [0.0, 24.0, 0.0]
    o_neck = [0.0, 23.0, 0.0]
    o_chest = [0.0, 18.5, 0.0]
    o_spine = [0.0, 12.5, 0.0]
    o_hips = [0.0, 12.0, 0.0]
    o_shd_r = [4.0, 22.0, 0.0]
    o_shd_l = [-4.0, 22.0, 0.0]
    o_au_r, o_au_l = [5.0, 22.0, 0.0], [-5.0, 22.0, 0.0]
    o_al_r, o_al_l = [5.0, 17.0, 0.0], [-5.0, 17.0, 0.0]
    o_hd_r, o_hd_l = [5.0, 13.0, 0.0], [-5.0, 13.0, 0.0]
    o_lu_r, o_lu_l = [2.0, 12.0, 0.0], [-2.0, 12.0, 0.0]
    o_ll_r, o_ll_l = [2.0, 6.5, 0.0], [-2.0, 6.5, 0.0]
    o_ft_r, o_ft_l = [2.0, 1.5, 0.0], [-2.0, 1.5, 0.0]

    c = make_v4_swatch_cube

    per_bone: dict[str, list[dict[str, Any]]] = {
        "head": [
            c("kb_dome_cap", -4.25, 31.78, -4.25, 4.25, 32.85, 4.25, o_head, 8, uid_salt="arm"),
            c("kb_brow_plate", -4.42, 29.8, -4.55, 4.42, 31.6, 3.6, o_head, 9, uid_salt="arm"),
            c("kb_visor_rim", -4.38, 28.9, -4.72, 4.38, 29.74, -3.72, o_head, 4, uid_salt="arm"),
            c("kb_crest_center", -0.52, 31.65, -4.88, 0.52, 34.45, -4.18, o_head, 4, uid_salt="arm"),
            c("kb_crest_horn_r", 0.65, 31.85, -4.78, 2.75, 33.75, -4.28, [0.65, 32.0, -4.5], 4, [0, 0, -24], "arm"),
            c("kb_crest_horn_l", -2.75, 31.85, -4.78, -0.65, 33.75, -4.28, [-0.65, 32.0, -4.5], 4, [0, 0, 24], "arm"),
            c("kb_cheek_guard_r", 3.84, 25.25, -3.75, 4.46, 29.45, 3.15, o_head, 8, uid_salt="arm"),
            c("kb_cheek_guard_l", -4.46, 25.25, -3.75, -3.84, 29.45, 3.15, o_head, 8, uid_salt="arm"),
            c("kb_neck_flange", -4.05, 25.45, 3.45, 4.05, 30.25, 4.35, o_head, 11, uid_salt="arm"),
            c("kb_visor_glow_r", 0.68, 27.35, -4.38, 3.18, 28.32, -3.84, o_head, 15, uid_salt="arm"),
            c("kb_visor_glow_l", -3.18, 27.35, -4.38, -0.68, 28.32, -3.84, o_head, 15, uid_salt="arm"),
        ],
        "neck": [
            c("neck_core", -2.2, 22.8, -2.0, 2.2, 24.4, 2.0, o_neck, 10, uid_salt="arm"),
            c("gorget_collar", -2.95, 22.45, -2.45, 2.95, 23.68, 2.45, o_neck, 9, uid_salt="arm"),
        ],
        "chest": [
            c("ch_pec_right", 0.45, 20.12, -2.76, 3.92, 22.88, -2.24, o_chest, 8, uid_salt="arm"),
            c("ch_pec_left", -3.92, 20.12, -2.76, -0.45, 22.88, -2.24, o_chest, 8, uid_salt="arm"),
            c("ch_sternum_badge", -0.62, 19.65, -2.92, 0.62, 22.52, -2.38, o_chest, 4, uid_salt="arm"),
            c("ch_core_jewel", -0.34, 20.72, -3.08, 0.34, 21.72, -2.66, o_chest, 15, uid_salt="arm"),
            c("ch_ab_plate", -3.68, 18.48, -2.66, 3.68, 19.94, -2.14, o_chest, 9, uid_salt="arm"),
            c("ch_back_pack", -3.48, 19.0, 2.24, 3.48, 23.02, 2.86, o_chest, 9, uid_salt="arm"),
            c("ch_back_ridge_r", 1.25, 19.45, 2.58, 2.85, 22.72, 3.08, o_chest, 11, uid_salt="arm"),
            c("ch_back_ridge_l", -2.85, 19.45, 2.58, -1.25, 22.72, 3.08, o_chest, 11, uid_salt="arm"),
        ],
        "spine": [
            c("sp_lamella_front", -4.12, 15.22, -2.56, 4.12, 17.84, -1.94, o_spine, 11, uid_salt="arm"),
            c("sp_lamella_back", -4.12, 15.22, 1.94, 4.12, 17.84, 2.56, o_spine, 11, uid_salt="arm"),
            c("sp_sash_crimson", -4.14, 13.78, -2.52, 4.14, 15.04, 2.52, o_spine, 12, uid_salt="arm"),
        ],
        "hips": [
            c("hp_obi_buckle", -1.08, 12.16, -2.76, 1.08, 13.68, -2.24, o_hips, 4, uid_salt="arm"),
            c("hp_obi_gem", -0.38, 12.6, -2.92, 0.38, 13.24, -2.54, o_hips, 15, uid_salt="arm"),
            c("hp_sash_knot_b", -1.48, 11.96, 2.24, 1.48, 13.78, 3.02, o_hips, 12, uid_salt="arm"),
            # Side kusazuri flared strictly outward (+14 deg on R, -14 deg on L cleanly pushes hem |X|>4.9 past thighs)
            c("hp_tasset_side_r", 4.38, 9.25, -1.82, 5.08, 12.38, 1.82, [4.4, 12.0, 0.0], 8, [0, 0, 14], "arm"),
            c("hp_tasset_trim_r", 4.50, 9.02, -1.68, 5.26, 9.65, 1.68, [4.4, 12.0, 0.0], 4, [0, 0, 14], "arm"),
            c("hp_tasset_side_l", -5.08, 9.25, -1.82, -4.38, 12.38, 1.82, [-4.4, 12.0, 0.0], 8, [0, 0, -14], "arm"),
            c("hp_tasset_trim_l", -5.26, 9.02, -1.68, -4.50, 9.65, 1.68, [-4.4, 12.0, 0.0], 4, [0, 0, -14], "arm"),
            # Flared upper front waist tasset (+56 deg X) clears +58 deg high-knee stops & lands positively (+0.18 BB)!
            c("hp_apron_front", -1.25, 12.58, -3.76, 1.25, 13.26, -2.98, [0.0, 13.18, -3.08], 12, [56, 0, 0], "arm"),
        ],
        "shoulder_right": [
            c("shd_cap_r", 5.65, 22.75, -2.38, 8.65, 23.48, 2.38, o_shd_r, 4, uid_salt="arm"),
            c("shd_tier_mid_r", 5.05, 20.62, -2.42, 8.75, 21.74, 2.42, o_shd_r, 11, uid_salt="arm"),
            c("shd_tier_low_r", 5.20, 19.68, -2.28, 8.60, 20.72, 2.28, o_shd_r, 8, uid_salt="arm"),
            c("shd_crest_r", 8.15, 21.75, -1.18, 8.95, 23.35, 1.18, o_shd_r, 12, uid_salt="arm"),
        ],
        "shoulder_left": [
            c("shd_cap_l", -8.65, 22.75, -2.38, -5.65, 23.48, 2.38, o_shd_l, 4, uid_salt="arm"),
            c("shd_tier_mid_l", -8.75, 20.62, -2.42, -5.05, 21.74, 2.42, o_shd_l, 11, uid_salt="arm"),
            c("shd_tier_low_l", -8.60, 19.68, -2.28, -5.20, 20.72, 2.28, o_shd_l, 8, uid_salt="arm"),
            c("shd_crest_l", -8.95, 21.75, -1.18, -8.15, 23.35, 1.18, o_shd_l, 12, uid_salt="arm"),
        ],
        "arm_upper_right": [
            c("bicep_band_r", 4.06, 17.88, -2.14, 8.16, 19.34, 2.14, o_au_r, 9, uid_salt="arm"),
            c("sleeve_fold_r", 4.08, 16.68, -2.1, 8.12, 17.64, 2.1, o_au_r, 10, uid_salt="arm"),
        ],
        "arm_upper_left": [
            c("bicep_band_l", -8.16, 17.88, -2.14, -4.06, 19.34, 2.14, o_au_l, 9, uid_salt="arm"),
            c("sleeve_fold_l", -8.12, 16.68, -2.1, -4.08, 17.64, 2.1, o_au_l, 10, uid_salt="arm"),
        ],
        "arm_lower_right": [
            c("elbow_cop_r", 4.55, 16.36, 1.32, 7.45, 17.68, 2.34, o_al_r, 4, uid_salt="arm"),
            c("vambrace_outer_r", 7.36, 13.06, -1.62, 8.22, 16.54, 1.62, o_al_r, 8, uid_salt="arm"),
            c("vambrace_trim_r", 4.14, 13.16, -1.94, 7.94, 14.04, 1.94, o_al_r, 9, uid_salt="arm"),
            c("vambrace_cyan_r", 7.88, 14.32, -0.52, 8.38, 15.78, 0.52, o_al_r, 15, uid_salt="arm"),
        ],
        "arm_lower_left": [
            c("elbow_cop_l", -7.45, 16.36, 1.32, -4.55, 17.68, 2.34, o_al_l, 4, uid_salt="arm"),
            c("vambrace_outer_l", -8.22, 13.06, -1.62, -7.36, 16.54, 1.62, o_al_l, 8, uid_salt="arm"),
            c("vambrace_trim_l", -7.94, 13.16, -1.94, -4.14, 14.04, 1.94, o_al_l, 9, uid_salt="arm"),
            c("vambrace_cyan_l", -8.38, 14.32, -0.52, -7.88, 15.78, 0.52, o_al_l, 15, uid_salt="arm"),
        ],
        "hand_right": [
            c("knuckle_plate_r", 7.46, 11.26, -1.62, 8.24, 12.84, 1.62, o_hd_r, 8, uid_salt="arm"),
            c("wrist_cuff_r", 4.02, 12.62, -2.14, 7.98, 13.34, 2.14, o_hd_r, 4, uid_salt="arm"),
        ],
        "hand_left": [
            c("knuckle_plate_l", -8.24, 11.26, -1.62, -7.46, 12.84, 1.62, o_hd_l, 8, uid_salt="arm"),
            c("wrist_cuff_l", -7.98, 12.62, -2.14, -4.02, 13.34, 2.14, o_hd_l, 4, uid_salt="arm"),
        ],
        "leg_upper_right": [
            c("thigh_cuisse_r", 0.36, 7.12, -2.36, 3.64, 10.88, -1.76, o_lu_r, 8, uid_salt="arm"),
            c("thigh_outer_band_r", 3.56, 6.76, -1.52, 4.12, 11.24, 1.52, o_lu_r, 11, uid_salt="arm"),
            c("hakama_cuff_r", 0.14, 6.12, -2.14, 4.02, 7.04, 2.14, o_lu_r, 10, uid_salt="arm"),
        ],
        "leg_upper_left": [
            c("thigh_cuisse_l", -3.64, 7.12, -2.36, -0.36, 10.88, -1.76, o_lu_l, 8, uid_salt="arm"),
            c("thigh_outer_band_l", -4.12, 6.76, -1.52, -3.56, 11.24, 1.52, o_lu_l, 11, uid_salt="arm"),
            c("hakama_cuff_l", -4.02, 6.12, -2.14, -0.14, 7.04, 2.14, o_lu_l, 10, uid_salt="arm"),
        ],
        "leg_lower_right": [
            c("knee_poleyn_r", 0.62, 5.46, -2.44, 3.38, 7.14, -1.54, o_ll_r, 4, uid_salt="arm"),
            c("shin_greave_r", 0.56, 2.04, -2.24, 3.44, 5.34, -1.54, o_ll_r, 8, uid_salt="arm"),
            c("greave_ridge_r", 1.56, 2.28, -2.48, 2.44, 5.14, -2.04, o_ll_r, 13, uid_salt="arm"),
            c("ankle_guard_r", 0.16, 1.46, -2.04, 3.84, 2.24, 2.04, o_ll_r, 9, uid_salt="arm"),
        ],
        "leg_lower_left": [
            c("knee_poleyn_l", -3.38, 5.46, -2.44, -0.62, 7.14, -1.54, o_ll_l, 4, uid_salt="arm"),
            c("shin_greave_l", -3.44, 2.04, -2.24, -0.56, 5.34, -1.54, o_ll_l, 8, uid_salt="arm"),
            c("greave_ridge_l", -2.44, 2.28, -2.48, -1.56, 5.14, -2.04, o_ll_l, 13, uid_salt="arm"),
            c("ankle_guard_l", -3.84, 1.46, -2.04, -0.16, 2.24, 2.04, o_ll_l, 9, uid_salt="arm"),
        ],
        "foot_right": [
            c("boot_toe_cap_r", 0.56, 0.14, -3.74, 3.44, 1.44, -2.12, o_ft_r, 8, uid_salt="arm"),
            c("boot_instep_r", 0.72, 1.36, -2.64, 3.28, 1.98, -0.42, o_ft_r, 4, uid_salt="arm"),
            c("boot_heel_cap_r", 0.52, 0.14, 0.82, 3.48, 1.54, 1.94, o_ft_r, 9, uid_salt="arm"),
        ],
        "foot_left": [
            c("boot_toe_cap_l", -3.44, 0.14, -3.74, -0.56, 1.44, -2.12, o_ft_l, 8, uid_salt="arm"),
            c("boot_instep_l", -3.28, 1.36, -2.64, -0.72, 1.98, -0.42, o_ft_l, 4, uid_salt="arm"),
            c("boot_heel_cap_l", -3.48, 0.14, 0.82, -0.52, 1.54, 1.94, o_ft_l, 9, uid_salt="arm"),
        ],
    }
    return per_bone


def build_sheath_cubes_v4(family: str) -> list[dict[str, Any]]:
    """
    Build close-hip multi-part lacquered scabbard parented to `sheath_waist_left`
    with swept length (`12.2 BB` for longsword/swap, `9.5 BB` compact for offhand)
    instead of sticking rigidly far behind like SOURCE_BBMODEL's Z=+16 plank.
    """
    o_s = [-5.0, 11.6, 0.2]
    z_end = 12.2 if family in ("longsword", "swap") else 9.6
    c = make_v4_swatch_cube
    return [
        c("sh_collar", -5.58, 10.75, -1.6, -4.42, 12.45, 0.65, o_s, 4, uid_salt=f"sh_{family}"),
        c("sh_body_core", -5.45, 10.95, 0.6, -4.55, 12.15, z_end, o_s, 11, uid_salt=f"sh_{family}"),
        c("sh_band_mid", -5.56, 10.82, 3.1, -4.44, 12.28, 4.3, o_s, 4, uid_salt=f"sh_{family}"),
        c("sh_cord_wrap", -5.54, 10.85, 5.2, -4.46, 12.25, 6.7, o_s, 12, uid_salt=f"sh_{family}"),
        c("sh_chape", -5.4, 11.0, z_end + 0.05, -4.6, 12.1, z_end + 1.15, o_s, 4, uid_salt=f"sh_{family}"),
    ]


def build_v4_model(
    family: str,
    keep_sheath: bool | None = None,
    unified_swap: bool = False,
) -> dict[str, Any]:
    """
    Assemble complete v4 model (`ag_d_v4_<family>` or `ag_d_v4_swap`) from
    `SOURCE_BBMODEL` with 4-layer samurai armor detailing (~114-122 cubes),
    enriched swatches, compact waist scabbard, `socket_weapon_left` under `hand_left`,
    and zero coplanar overlapping faces (including on `ag_d_v4_swap`).
    """
    with open(SOURCE_BBMODEL, "r", encoding="utf-8") as f:
        data = copy.deepcopy(json.load(f))

    model_name = "ag_d_v4_swap" if unified_swap else f"ag_d_v4_{family}"
    data["name"] = model_name
    data["model_identifier"] = model_name
    data["animations"] = []

    tex_preview = F0_V4_DIR / "ag_d_combatant_v4_texture.png"
    data["textures"][0]["name"] = "ag_d_combatant_v4.png"
    data["textures"][0]["source"] = build_v4_texture_b64(
        data["textures"][0]["source"], save_preview_to=tex_preview
    )

    grp_by_name = {g["name"]: g for g in data["groups"]}
    if keep_sheath is None:
        keep_sheath = family in ("longsword", "offhand") or unified_swap

    # Remove old placeholder right-hand sword AND old sheath plank cubes
    removed_uuids = {
        el["uuid"]
        for el in data["elements"]
        if el["name"].startswith("sword_") or el["name"].startswith("sheath_")
    }
    data["elements"] = [el for el in data["elements"] if el["uuid"] not in removed_uuids]

    # Trim inner/top corner of SOURCE_BBMODEL base pauldrons so shoulder raises & head turns never clip head_box
    for el in data["elements"]:
        if el["name"] == "pauldron_right":
            el["from"] = [5.50, 21.40, -2.60]
            el["to"] = [8.45, 23.10, 2.60]
        elif el["name"] == "pauldron_left":
            el["from"] = [-8.45, 21.40, -2.60]
            el["to"] = [-5.50, 23.10, 2.60]

    def prune_outliner(nodes: list) -> list:
        res = []
        for n in nodes:
            if isinstance(n, str):
                if n not in removed_uuids:
                    res.append(n)
            elif isinstance(n, dict):
                if (
                    not keep_sheath
                    and "sheath_waist_left" in grp_by_name
                    and n.get("uuid") == grp_by_name["sheath_waist_left"]["uuid"]
                ):
                    continue
                n["children"] = prune_outliner(n.get("children", []))
                res.append(n)
        return res

    data["outliner"] = prune_outliner(data["outliner"])
    if not keep_sheath:
        data["groups"] = [g for g in data["groups"] if g["name"] != "sheath_waist_left"]
    else:
        # Tuck sheath_waist_left tighter to left hip with cleaner silhouette angle
        sh_grp = grp_by_name["sheath_waist_left"]
        sh_grp["origin"] = [-5.0, 11.6, 0.2]
        sh_grp["rotation"] = [14, -4, 7]
        sh_out = find_outliner_node(data["outliner"], sh_grp["uuid"])
        assert sh_out is not None
        sh_cubes = build_sheath_cubes_v4("swap" if unified_swap else family)
        for cube in sh_cubes:
            data["elements"].append(cube)
            sh_out["children"].append(cube["uuid"])

    # Attach 4-layer humanoid & armor detailing cleanly under their exact parent outliner bones
    armor_by_bone = build_armor_and_kabuto_cubes()
    for bname, cubes in armor_by_bone.items():
        grp = grp_by_name[bname]
        b_out = find_outliner_node(data["outliner"], grp["uuid"])
        assert b_out is not None, f"Missing outliner node for bone {bname}"
        for cube in cubes:
            data["elements"].append(cube)
            b_out["children"].append(cube["uuid"])

    # Ensure socket_weapon_left exists cleanly under hand_left
    sock_l_uuid = "d10v4001-aaaa-bbbb-cccc-000000000001"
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
        r_cubes, l_cubes = weapon_cubes_for_family_v4(family)
        for c in r_cubes:
            data["elements"].append(c)
            out_sock_r["children"].append(c["uuid"])
        for c in l_cubes:
            data["elements"].append(c)
            out_sock_l["children"].append(c["uuid"])
    else:
        # Non-overlapping rest offsets so bind pose passes check_model == 0 cleanly!
        for fam, prop_name in [
            ("longsword", "prop_longsword"),
            ("offhand", "prop_shortsword"),
            ("kanabo", "prop_kanabo"),
            ("spear", "prop_spear"),
        ]:
            dx, dy, dz = SWAP_PROP_REST_OFFSETS[prop_name]
            r_cubes, l_cubes = weapon_cubes_for_family_v4(fam, dx=dx, dy=dy, dz=dz)
            p_grp = make_group_dict(prop_name, [5.0 + dx, 11.5 + dy, -0.5 + dz])
            data["groups"].append(p_grp)
            p_out = make_outliner_node(p_grp["uuid"], [])
            for c in r_cubes:
                c["name"] = f"sw_{fam}_{c['name']}"
                c["uuid"] = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"v4sw_{c['name']}"))
                data["elements"].append(c)
                p_out["children"].append(c["uuid"])
            out_sock_r["children"].append(p_out)

            if l_cubes:
                lx, ly, lz = SWAP_PROP_REST_OFFSETS["prop_talisman"]
                pl_grp = make_group_dict("prop_talisman", [-5.0 + lx, 11.5 + ly, -0.5 + lz])
                data["groups"].append(pl_grp)
                pl_out = make_outliner_node(pl_grp["uuid"], [])
                for c in l_cubes:
                    c["name"] = f"sw_{fam}_{c['name']}"
                    c["uuid"] = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"v4sw_{c['name']}"))
                    data["elements"].append(c)
                    pl_out["children"].append(c["uuid"])
                out_sock_l["children"].append(pl_out)

    return data


def save_v4_models() -> dict[str, Path]:
    paths: dict[str, Path] = {}
    for fam in ("longsword", "spear", "kanabo", "offhand"):
        bb = build_v4_model(fam, unified_swap=False)
        out = DESIGN_LAB_V4_DIR / f"ag_d_v4_{fam}.bbmodel"
        out.write_text(json.dumps(bb, separators=(",", ":")), encoding="utf-8")
        paths[fam] = out
    swap_bb = build_v4_model("offhand", unified_swap=True)
    out_swap = DESIGN_LAB_V4_DIR / "ag_d_v4_swap.bbmodel"
    out_swap.write_text(json.dumps(swap_bb, separators=(",", ":")), encoding="utf-8")
    paths["swap"] = out_swap
    return paths


if __name__ == "__main__":
    written = save_v4_models()
    for k, p in written.items():
        data = json.loads(p.read_text(encoding="utf-8"))
        print(
            f"[d10_rig_v4] {k:10s}: elements={len(data['elements'])} "
            f"groups={len(data['groups'])} size={p.stat().st_size}B -> {p.name}"
        )
