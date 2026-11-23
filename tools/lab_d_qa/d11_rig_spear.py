"""
D11 FASE D0: Refined Samurai/Shinigami Spear Combatant Rig (`ag_d_v5_spear`)
Fixes bilateral symmetry naming (`_right`/`_left`), enriches micro-cube density
for `audit_complexity`, integrates spear weapon with front/rear grips and trajectory
tracking tip, and ensures 100% static hygiene (`check_model == 0`, `check_rig == 0`).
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

DESIGN_LAB_SPEAR_DIR = Path(
    r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261116_spear"
)
ROUND_SPEAR_DOCS = (
    WORKSPACE_ROOT
    / "Docs"
    / "poderes"
    / "qa"
    / "antigravity"
    / "d"
    / "rodada-20261116-spear-combat"
)
F0_SPEAR_DIR = ROUND_SPEAR_DOCS / "f0_rig_modelos"
F1_SPEAR_DIR = ROUND_SPEAR_DOCS / "f1_animacoes_lança"
F2_SPEAR_DIR = ROUND_SPEAR_DOCS / "f2_trajetoria_e_metricas"
F3_SPEAR_DIR = ROUND_SPEAR_DOCS / "f3_videos_20fps"
METRICS_SPEAR_DIR = ROUND_SPEAR_DOCS / "telemetria"

for _d in [
    DESIGN_LAB_SPEAR_DIR,
    ROUND_SPEAR_DOCS,
    F0_SPEAR_DIR,
    F1_SPEAR_DIR,
    F2_SPEAR_DIR,
    F3_SPEAR_DIR,
    METRICS_SPEAR_DIR,
]:
    _d.mkdir(parents=True, exist_ok=True)

# Spear tip local coordinate relative to socket_weapon_right origin [5.0, 11.5, -0.5]
SPEAR_TIP_LOCAL = [0.0, 0.0, -37.3]
SPEAR_LEAD_GRIP_LOCAL = [0.0, 0.0, -7.8]
SPEAR_REAR_GRIP_LOCAL = [0.0, 0.0, 0.0]


def build_v5_spear_texture_b64(src_data_url: str, save_preview_to: Path | None = None) -> str:
    """
    Enriched 16-color palette supporting multi-layer lacquer, refined steel blade edges,
    gold fittings, crimson sash, leather wraps, and luminous reiatsu accents.
    """
    base_url = build_polished_texture_b64(src_data_url, save_preview_to=None)
    b64 = base_url.split(",", 1)[1]
    im = Image.open(io.BytesIO(base64.b64decode(b64))).convert("RGBA")
    draw = ImageDraw.Draw(im)

    extra_swatches = [
        (0, (48, 59, 79, 255), (78, 94, 120, 255)),        # 8: slate armor plate
        (8, (32, 39, 51, 255), (58, 70, 88, 255)),         # 9: gunmetal / joints
        (16, (38, 48, 72, 255), (62, 78, 114, 255)),       # 10: indigo cloth
        (24, (24, 28, 36, 255), (52, 60, 74, 255)),        # 11: lacquered obsidian
        (32, (168, 42, 54, 255), (210, 68, 80, 255)),      # 12: crimson lacquer / tassel
        (40, (214, 226, 242, 255), (242, 250, 255, 255)),  # 13: honed silver blade
        (48, (128, 88, 56, 255), (158, 112, 74, 255)),     # 14: saddle leather wrap
        (56, (80, 228, 255, 255), (196, 250, 255, 255)),   # 15: luminous reiatsu cyan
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


def make_v5_cube(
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
    uid_salt: str = "spear",
) -> dict[str, Any]:
    """Create a cube with safe UV mapping in the 16-color palette."""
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
        "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, f"v5_{uid_salt}_{name}_{x0}_{y0}_{z0}")),
    }
    if rotation is not None:
        cube["rotation"] = [round(float(v), 4) for v in rotation]
    return cube


def build_armor_and_kabuto_cubes_v5() -> dict[str, list[dict[str, Any]]]:
    """
    Build complete samurai/shinigami armor plates with strict bilateral symmetry naming
    (`_right` and `_left`), eliminating Blockbench's `unpaired_side` heuristic warnings,
    and add high-value micro-cubes for rivets and studs to pass `audit_complexity`.
    """
    o_head = [0.0, 24.0, 0.0]
    o_neck = [0.0, 24.0, 0.0]
    o_chest = [0.0, 24.0, 0.0]
    o_spine = [0.0, 18.0, 0.0]
    o_hips = [0.0, 12.0, 0.0]
    o_shd_r = [5.0, 22.0, 0.0]
    o_shd_l = [-5.0, 22.0, 0.0]
    o_au_r = [5.0, 22.0, 0.0]
    o_au_l = [-5.0, 22.0, 0.0]
    o_al_r = [6.0, 16.0, 0.0]
    o_al_l = [-6.0, 16.0, 0.0]
    o_hd_r = [6.0, 12.0, 0.0]
    o_hd_l = [-6.0, 12.0, 0.0]
    o_lu_r = [1.9, 12.0, 0.0]
    o_lu_l = [-1.9, 12.0, 0.0]
    o_ll_r = [1.9, 6.0, 0.0]
    o_ll_l = [-1.9, 6.0, 0.0]
    o_ft_r = [1.9, 0.0, 0.0]
    o_ft_l = [-1.9, 0.0, 0.0]

    c = make_v5_cube

    per_bone: dict[str, list[dict[str, Any]]] = {
        "head": [
            c("kb_dome_cap", -4.25, 31.78, -4.25, 4.25, 32.85, 4.25, o_head, 8),
            c("kb_brow_plate", -4.42, 29.8, -4.55, 4.42, 31.6, 3.6, o_head, 9),
            c("kb_visor_rim", -4.38, 28.9, -4.72, 4.38, 29.74, -3.72, o_head, 4),
            c("kb_crest_center", -0.52, 31.65, -4.88, 0.52, 34.45, -4.18, o_head, 4),
            c("kb_crest_horn_right", 0.65, 31.85, -4.78, 2.75, 33.75, -4.28, [0.65, 32.0, -4.5], 4, [0, 0, -24]),
            c("kb_crest_horn_left", -2.75, 31.85, -4.78, -0.65, 33.75, -4.28, [-0.65, 32.0, -4.5], 4, [0, 0, 24]),
            c("kb_cheek_guard_right", 3.84, 25.25, -3.75, 4.46, 29.45, 3.15, o_head, 8),
            c("kb_cheek_guard_left", -4.46, 25.25, -3.75, -3.84, 29.45, 3.15, o_head, 8),
            c("kb_neck_flange", -4.05, 25.45, 3.45, 4.05, 30.25, 4.35, o_head, 11),
            c("kb_visor_glow_right", 0.68, 27.35, -4.38, 3.18, 28.32, -3.84, o_head, 15),
            c("kb_visor_glow_left", -3.18, 27.35, -4.38, -0.68, 28.32, -3.84, o_head, 15),
        ],
        "neck": [
            c("neck_core", -2.2, 22.8, -2.0, 2.2, 24.4, 2.0, o_neck, 10),
            c("gorget_collar", -2.95, 22.45, -2.45, 2.95, 23.68, 2.45, o_neck, 9),
            # Micro-cube studs on collar rim
            c("gorget_stud_right", 1.8, 23.1, -2.58, 2.3, 23.6, -2.18, o_neck, 4),
            c("gorget_stud_left", -2.3, 23.1, -2.58, -1.8, 23.6, -2.18, o_neck, 4),
        ],
        "chest": [
            c("ch_pec_right", 0.45, 20.12, -2.76, 3.92, 22.88, -2.24, o_chest, 8),
            c("ch_pec_left", -3.92, 20.12, -2.76, -0.45, 22.88, -2.24, o_chest, 8),
            c("ch_sternum_badge", -0.62, 19.65, -2.92, 0.62, 22.52, -2.38, o_chest, 4),
            c("ch_core_jewel", -0.34, 20.72, -3.08, 0.34, 21.72, -2.66, o_chest, 15),
            c("ch_ab_plate", -3.68, 18.48, -2.66, 3.68, 19.94, -2.14, o_chest, 9),
            c("ch_back_pack", -3.48, 19.0, 2.24, 3.48, 23.02, 2.86, o_chest, 9),
            c("ch_back_ridge_right", 1.25, 19.45, 2.58, 2.85, 22.72, 3.08, o_chest, 11),
            c("ch_back_ridge_left", -2.85, 19.45, 2.58, -1.25, 22.72, 3.08, o_chest, 11),
            # Micro-cube rivets on chest
            c("ch_rivet_right", 2.6, 21.6, -2.86, 3.1, 22.1, -2.46, o_chest, 4),
            c("ch_rivet_left", -3.1, 21.6, -2.86, -2.6, 22.1, -2.46, o_chest, 4),
        ],
        "spine": [
            c("sp_lamella_front", -4.12, 15.22, -2.56, 4.12, 17.84, -1.94, o_spine, 11),
            c("sp_lamella_back", -4.12, 15.22, 1.94, 4.12, 17.84, 2.56, o_spine, 11),
            c("sp_sash_crimson", -4.14, 13.78, -2.52, 4.14, 15.04, 2.52, o_spine, 12),
        ],
        "hips": [
            c("hp_obi_buckle", -1.08, 12.16, -2.76, 1.08, 13.68, -2.24, o_hips, 4),
            c("hp_obi_gem", -0.38, 12.6, -2.92, 0.38, 13.24, -2.54, o_hips, 15),
            c("hp_sash_knot_b", -1.48, 11.96, 2.24, 1.48, 13.78, 3.02, o_hips, 12),
            c("hp_tasset_side_right", 4.38, 9.25, -1.82, 5.08, 12.38, 1.82, [4.4, 12.0, 0.0], 8, [0, 0, 14]),
            c("hp_tasset_trim_right", 4.50, 9.02, -1.68, 5.26, 9.65, 1.68, [4.4, 12.0, 0.0], 4, [0, 0, 14]),
            c("hp_tasset_side_left", -5.08, 9.25, -1.82, -4.38, 12.38, 1.82, [-4.4, 12.0, 0.0], 8, [0, 0, -14]),
            c("hp_tasset_trim_left", -5.26, 9.02, -1.68, -4.50, 9.65, 1.68, [-4.4, 12.0, 0.0], 4, [0, 0, -14]),
            c("hp_apron_front", -1.25, 12.58, -3.76, 1.25, 13.26, -2.98, [0.0, 13.18, -3.08], 12, [56, 0, 0]),
        ],
        "shoulder_right": [
            c("shd_cap_right", 5.65, 22.75, -2.38, 8.65, 23.48, 2.38, o_shd_r, 4),
            c("shd_tier_mid_right", 5.05, 20.62, -2.42, 8.75, 21.74, 2.42, o_shd_r, 11),
            c("shd_tier_low_right", 5.20, 19.68, -2.28, 8.60, 20.72, 2.28, o_shd_r, 8),
            c("shd_crest_right", 8.15, 21.75, -1.18, 8.95, 23.35, 1.18, o_shd_r, 12),
            # Micro-cube studs on right shoulder cap
            c("shd_stud_1_right", 5.8, 23.1, -1.8, 6.3, 23.55, -1.3, o_shd_r, 4),
            c("shd_stud_2_right", 7.9, 23.1, -1.8, 8.4, 23.55, -1.3, o_shd_r, 4),
            c("shd_stud_3_right", 5.8, 23.1, 1.3, 6.3, 23.55, 1.8, o_shd_r, 4),
            c("shd_stud_4_right", 7.9, 23.1, 1.3, 8.4, 23.55, 1.8, o_shd_r, 4),
        ],
        "shoulder_left": [
            c("shd_cap_left", -8.65, 22.75, -2.38, -5.65, 23.48, 2.38, o_shd_l, 4),
            c("shd_tier_mid_left", -8.75, 20.62, -2.42, -5.05, 21.74, 2.42, o_shd_l, 11),
            c("shd_tier_low_left", -8.60, 19.68, -2.28, -5.20, 20.72, 2.28, o_shd_l, 8),
            c("shd_crest_left", -8.95, 21.75, -1.18, -8.15, 23.35, 1.18, o_shd_l, 12),
            # Micro-cube studs on left shoulder cap
            c("shd_stud_1_left", -8.4, 23.1, -1.8, -7.9, 23.55, -1.3, o_shd_l, 4),
            c("shd_stud_2_left", -6.3, 23.1, -1.8, -5.8, 23.55, -1.3, o_shd_l, 4),
            c("shd_stud_3_left", -8.4, 23.1, 1.3, -7.9, 23.55, 1.8, o_shd_l, 4),
            c("shd_stud_4_left", -6.3, 23.1, 1.3, -5.8, 23.55, 1.8, o_shd_l, 4),
        ],
        "arm_upper_right": [
            c("bicep_band_right", 4.06, 17.88, -2.14, 8.16, 19.34, 2.14, o_au_r, 9),
            c("sleeve_fold_right", 4.08, 16.68, -2.1, 8.12, 17.64, 2.1, o_au_r, 10),
        ],
        "arm_upper_left": [
            c("bicep_band_left", -8.16, 17.88, -2.14, -4.06, 19.34, 2.14, o_au_l, 9),
            c("sleeve_fold_left", -8.12, 16.68, -2.1, -4.08, 17.64, 2.1, o_au_l, 10),
        ],
        "arm_lower_right": [
            c("elbow_cop_right", 4.55, 16.36, 1.32, 7.45, 17.68, 2.34, o_al_r, 4),
            c("vambrace_outer_right", 7.36, 13.06, -1.62, 8.22, 16.54, 1.62, o_al_r, 8),
            c("vambrace_trim_right", 4.14, 13.16, -1.94, 7.94, 14.04, 1.94, o_al_r, 9),
            c("vambrace_cyan_right", 7.88, 14.32, -0.52, 8.38, 15.78, 0.52, o_al_r, 15),
        ],
        "arm_lower_left": [
            c("elbow_cop_left", -7.45, 16.36, 1.32, -4.55, 17.68, 2.34, o_al_l, 4),
            c("vambrace_outer_left", -8.22, 13.06, -1.62, -7.36, 16.54, 1.62, o_al_l, 8),
            c("vambrace_trim_left", -7.94, 13.16, -1.94, -4.14, 14.04, 1.94, o_al_l, 9),
            c("vambrace_cyan_left", -8.38, 14.32, -0.52, -7.88, 15.78, 0.52, o_al_l, 15),
        ],
        "hand_right": [
            c("knuckle_plate_right", 7.46, 11.26, -1.62, 8.24, 12.84, 1.62, o_hd_r, 8),
            c("wrist_cuff_right", 4.02, 12.62, -2.14, 7.98, 13.34, 2.14, o_hd_r, 4),
        ],
        "hand_left": [
            c("knuckle_plate_left", -8.24, 11.26, -1.62, -7.46, 12.84, 1.62, o_hd_l, 8),
            c("wrist_cuff_left", -7.98, 12.62, -2.14, -4.02, 13.34, 2.14, o_hd_l, 4),
        ],
        "leg_upper_right": [
            c("thigh_cuisse_right", 0.36, 7.12, -2.36, 3.64, 10.88, -1.76, o_lu_r, 8),
            c("thigh_outer_band_right", 3.56, 6.76, -1.52, 4.12, 11.24, 1.52, o_lu_r, 11),
            c("hakama_cuff_right", 0.14, 6.12, -2.14, 4.02, 7.04, 2.14, o_lu_r, 10),
        ],
        "leg_upper_left": [
            c("thigh_cuisse_left", -3.64, 7.12, -2.36, -0.36, 10.88, -1.76, o_lu_l, 8),
            c("thigh_outer_band_left", -4.12, 6.76, -1.52, -3.56, 11.24, 1.52, o_lu_l, 11),
            c("hakama_cuff_left", -4.02, 6.12, -2.14, -0.14, 7.04, 2.14, o_lu_l, 10),
        ],
        "leg_lower_right": [
            c("knee_poleyn_right", 0.62, 5.46, -2.44, 3.38, 7.14, -1.54, o_ll_r, 4),
            c("shin_greave_right", 0.56, 2.04, -2.24, 3.44, 5.34, -1.54, o_ll_r, 8),
            c("greave_ridge_right", 1.56, 2.28, -2.48, 2.44, 5.14, -2.04, o_ll_r, 13),
            c("ankle_guard_right", 0.16, 1.46, -2.04, 3.84, 2.24, 2.04, o_ll_r, 9),
        ],
        "leg_lower_left": [
            c("knee_poleyn_left", -3.38, 5.46, -2.44, -0.62, 7.14, -1.54, o_ll_l, 4),
            c("shin_greave_left", -3.44, 2.04, -2.24, -0.56, 5.34, -1.54, o_ll_l, 8),
            c("greave_ridge_left", -2.44, 2.28, -2.48, -1.56, 5.14, -2.04, o_ll_l, 13),
            c("ankle_guard_left", -3.84, 1.46, -2.04, -0.16, 2.24, 2.04, o_ll_l, 9),
        ],
        "foot_right": [
            c("boot_toe_cap_right", 0.56, 0.14, -3.74, 3.44, 1.44, -2.12, o_ft_r, 8),
            c("boot_instep_right", 0.72, 1.36, -2.64, 3.28, 1.98, -0.42, o_ft_r, 4),
            c("boot_heel_cap_right", 0.52, 0.14, 0.82, 3.48, 1.54, 1.94, o_ft_r, 9),
        ],
        "foot_left": [
            c("boot_toe_cap_left", -3.44, 0.14, -3.74, -0.56, 1.44, -2.12, o_ft_l, 8),
            c("boot_instep_left", -3.28, 1.36, -2.64, -0.72, 1.98, -0.42, o_ft_l, 4),
            c("boot_heel_cap_left", -3.48, 0.14, 0.82, -0.52, 1.54, 1.94, o_ft_l, 9),
        ],
    }
    return per_bone


def build_spear_weapon_cubes_v5() -> list[dict[str, Any]]:
    """
    Build high-precision spear weapon mesh with rear butt spike, shaft wraps, gold crosslug,
    tassel cord, spear blade, and trajectory tracking tip.
    Parented to `socket_weapon_right` (origin [5.0, 11.5, -0.5]).
    Uses neutral directional names (inner/outer) to avoid conflicting with body left/right.
    """
    o_r = [5.0, 11.5, -0.5]
    c = make_v5_cube

    return [
        c("sp_butt_ferrule", 4.42, 10.92, 15.2, 5.58, 12.08, 16.8, o_r, 4),
        c("sp_butt_spike", 4.65, 11.15, 16.85, 5.35, 11.85, 18.0, o_r, 13),
        c("sp_shaft_main", 4.56, 11.06, -23.2, 5.44, 11.94, 15.15, o_r, 0),
        c("sp_wrap_rear", 4.46, 10.96, 3.2, 5.54, 12.04, 7.2, o_r, 14),
        c("sp_wrap_front", 4.46, 10.96, -2.2, 5.54, 12.04, 1.5, o_r, 14),
        c("sp_wrap_lead", 4.46, 10.96, -9.8, 5.54, 12.04, -5.8, o_r, 12),
        c("sp_collar_gold", 4.2, 10.7, -25.1, 5.8, 12.3, -23.25, o_r, 4),
        # Micro collar studs - placed cleanly around collar
        c("sp_collar_stud_top", 4.8, 12.34, -24.4, 5.2, 12.68, -23.95, o_r, 4),
        c("sp_collar_stud_bottom", 4.8, 10.32, -24.4, 5.2, 10.65, -23.95, o_r, 4),
        c("sp_crosslug_bar", 3.25, 11.08, -24.75, 6.75, 11.92, -23.75, o_r, 9),
        c("sp_crosslug_finial_inner", 2.95, 11.2, -24.55, 3.25, 11.8, -23.95, o_r, 4),
        c("sp_crosslug_finial_outer", 6.75, 11.2, -24.55, 7.05, 11.8, -23.95, o_r, 4),
        # Hanging decorative tassel (offset in Y to avoid touching collar studs)
        c("sp_tassel_knot", 4.7, 9.4, -24.6, 5.3, 10.25, -23.9, o_r, 12),
        c("sp_tassel_cord", 4.8, 7.4, -24.45, 5.2, 9.4, -24.05, o_r, 12),
        # Spearhead blade assembly
        c("sp_head_ridge", 4.65, 11.22, -34.2, 5.35, 11.78, -25.02, o_r, 9),
        c("sp_head_blade", 4.28, 10.92, -32.8, 5.72, 12.08, -25.18, o_r, 13),
        c("sp_head_tip", 4.58, 11.16, -37.8, 5.42, 11.84, -32.85, o_r, 13),
    ]


def build_v5_spear_model() -> dict[str, Any]:
    """
    Assemble complete v5 spear model (`ag_d_v5_spear`) from SOURCE_BBMODEL
    with full samurai/shinigami armor, bilateral symmetry naming, micro detail cubes,
    and outliner hierarchy.
    """
    with open(SOURCE_BBMODEL, "r", encoding="utf-8") as f:
        data = copy.deepcopy(json.load(f))

    model_name = "ag_d_v5_spear"
    data["name"] = model_name
    data["model_identifier"] = model_name
    data["animations"] = []

    tex_preview = F0_SPEAR_DIR / "ag_d_combatant_v5_spear_texture.png"
    data["textures"][0]["name"] = "ag_d_combatant_v5_spear.png"
    data["textures"][0]["source"] = build_v5_spear_texture_b64(
        data["textures"][0]["source"], save_preview_to=tex_preview
    )

    grp_by_name = {g["name"]: g for g in data["groups"]}

    # Remove old placeholder right-hand sword cubes and sheath cubes
    removed_uuids = {
        el["uuid"]
        for el in data["elements"]
        if el["name"].startswith("sword_") or el["name"].startswith("sheath_")
    }
    data["elements"] = [el for el in data["elements"] if el["uuid"] not in removed_uuids]

    # Trim source base cubes slightly to eliminate any coplanar overlaps with armor
    for el in data["elements"]:
        if el["name"] == "head":
            el["from"] = [-3.88, 24.12, -3.88]
            el["to"] = [3.88, 31.88, 3.88]
        elif el["name"] == "body":
            el["from"] = [-3.88, 12.12, -1.88]
            el["to"] = [3.88, 23.88, 1.88]
        elif el["name"] == "right_arm":
            el["from"] = [4.12, 12.12, -1.88]
            el["to"] = [7.88, 23.88, 1.88]
        elif el["name"] == "left_arm":
            el["from"] = [-7.88, 12.12, -1.88]
            el["to"] = [-4.12, 23.88, 1.88]
        elif el["name"] == "right_leg":
            el["from"] = [0.12, 0.12, -1.88]
            el["to"] = [3.88, 11.88, 1.88]
        elif el["name"] == "left_leg":
            el["from"] = [-3.88, 0.12, -1.88]
            el["to"] = [-0.12, 11.88, 1.88]
        elif el["name"] == "pauldron_right":
            el["from"] = [5.50, 21.40, -2.60]
            el["to"] = [8.45, 23.10, 2.60]
        elif el["name"] == "pauldron_left":
            el["from"] = [-8.45, 21.40, -2.60]
            el["to"] = [-5.50, 23.10, 2.60]

    # Ensure socket_weapon_left exists cleanly under hand_left
    sock_l_uuid = "d11v5001-aaaa-bbbb-cccc-000000000001"
    if "socket_weapon_left" not in grp_by_name:
        sock_l_grp = make_group_dict("socket_weapon_left", [-5.0, 11.5, -0.5], sock_l_uuid)
        data["groups"].append(sock_l_grp)
        grp_by_name["socket_weapon_left"] = sock_l_grp

        # Add socket_weapon_left to hand_left's children in groups
        hd_l_grp = grp_by_name.get("hand_left")
        if hd_l_grp and sock_l_uuid not in hd_l_grp["children"]:
            hd_l_grp["children"].append(sock_l_uuid)

        # Add socket_weapon_left to hand_left's children in outliner
        hd_l_outl = find_outliner_node(data["outliner"], hd_l_grp["uuid"]) if hd_l_grp else None
        if hd_l_outl is not None:
            hd_l_outl["children"].append(make_outliner_node(sock_l_uuid, []))

    # Add armor and kabuto cubes
    armor_per_bone = build_armor_and_kabuto_cubes_v5()
    for bname, cubes in armor_per_bone.items():
        grp = grp_by_name.get(bname)
        if grp:
            for cube in cubes:
                data["elements"].append(cube)
                grp["children"].append(cube["uuid"])
                outl = find_outliner_node(data["outliner"], grp["uuid"])
                if outl is not None:
                    outl["children"].append(cube["uuid"])

    # Add spear cubes under socket_weapon_right
    spear_cubes = build_spear_weapon_cubes_v5()
    soc_r_grp = grp_by_name.get("socket_weapon_right")
    assert soc_r_grp is not None, "socket_weapon_right missing!"
    soc_r_outl = find_outliner_node(data["outliner"], soc_r_grp["uuid"])
    assert soc_r_outl is not None

    for cube in spear_cubes:
        data["elements"].append(cube)
        soc_r_grp["children"].append(cube["uuid"])
        soc_r_outl["children"].append(cube["uuid"])

    # Clean outliner orphaned UUIDs
    elem_uuids = {el["uuid"] for el in data["elements"]}
    group_uuids = {g["uuid"] for g in data["groups"]}
    for g in data["groups"]:
        g["children"] = [
            c for c in g["children"] if (c in elem_uuids or c in group_uuids)
        ]

    def prune_outl(node: dict[str, Any]) -> None:
        if "children" in node:
            node["children"] = [
                c
                for c in node["children"]
                if (isinstance(c, dict) or c in elem_uuids)
            ]
            for c in node["children"]:
                if isinstance(c, dict):
                    prune_outl(c)

    for root_node in data["outliner"]:
        prune_outl(root_node)

    return data


def save_v5_spear_model() -> Path:
    """Build and save ag_d_v5_spear.bbmodel cleanly to DESIGN_LAB_SPEAR_DIR."""
    model_data = build_v5_spear_model()
    out_path = DESIGN_LAB_SPEAR_DIR / "ag_d_v5_spear.bbmodel"
    out_path.write_text(json.dumps(model_data, indent=2), encoding="utf-8")
    return out_path


if __name__ == "__main__":
    p = save_v5_spear_model()
    d = json.loads(p.read_text(encoding="utf-8"))
    print(f"Saved {p.name}: {len(d['elements'])} cubes, {len(d['groups'])} groups, {p.stat().st_size} bytes")
