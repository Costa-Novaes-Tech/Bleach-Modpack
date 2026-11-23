"""
D16 FASE 1: Spear Combatant Rig v10 (`ag_d_v10_spear`)
Builds directly from committed v9 baseline (`ag_d_v9_spear.bbmodel`) keeping v3..v9 intact on disk and in Git.
Preserves exact 23-bone hierarchy, pivots (`RIG_ORIGINS`), 126 cubes, UVs, scale (16 BB = 1 blk),
forward orientation (`-Z`), and target dummy (`Z = -44 BB`).
"""

from __future__ import annotations

import base64
import copy
import json
from pathlib import Path
from typing import Any

from d9_rig_and_weapons import WORKSPACE_ROOT
from d12_rig_spear_v6 import (
    SPEAR_V6_BUTT_LOCAL,
    SPEAR_V6_COLLAR_LOCAL,
    SPEAR_V6_LEAD_GRIP_LOCAL,
    SPEAR_V6_REAR_GRIP_LOCAL,
    SPEAR_V6_TIP_LOCAL,
    build_qa_target_stage_bbmodel,
)
from d15_rig_spear_v9 import DESIGN_LAB_V9_DIR, F0_V9_DIR

DESIGN_LAB_V10_DIR = (
    WORKSPACE_ROOT
    / "tools"
    / "models"
    / "lab"
    / "antigravity"
    / "rodada_20261119_spear_v10"
)
ROUND_V10_DOCS = (
    WORKSPACE_ROOT
    / "Docs"
    / "poderes"
    / "qa"
    / "antigravity"
    / "d"
    / "rodada-20261119-spear-v10"
)
F0_V10_DIR = ROUND_V10_DOCS / "f0_rig_modelos"
F1_V10_DIR = ROUND_V10_DOCS / "f1_animacoes_combate"
F2_V10_DIR = ROUND_V10_DOCS / "f2_locomocao_e_regressao"
F3_V10_DIR = ROUND_V10_DOCS / "f3_videos_20fps"
F4_V10_DIR = ROUND_V10_DOCS / "f4_forge_qa_runtime"
CMP_V10_DIR = ROUND_V10_DOCS / "comparacao_v9_vs_v10"
METRICS_V10_DIR = ROUND_V10_DOCS / "telemetria"

for _d in [
    DESIGN_LAB_V10_DIR,
    ROUND_V10_DOCS,
    F0_V10_DIR,
    F1_V10_DIR,
    F2_V10_DIR,
    F3_V10_DIR,
    F4_V10_DIR,
    CMP_V10_DIR,
    METRICS_V10_DIR,
]:
    _d.mkdir(parents=True, exist_ok=True)

SPEAR_V10_TIP_LOCAL = list(SPEAR_V6_TIP_LOCAL)
SPEAR_V10_COLLAR_LOCAL = list(SPEAR_V6_COLLAR_LOCAL)
SPEAR_V10_LEAD_GRIP_LOCAL = list(SPEAR_V6_LEAD_GRIP_LOCAL)
SPEAR_V10_REAR_GRIP_LOCAL = list(SPEAR_V6_REAR_GRIP_LOCAL)
SPEAR_V10_BUTT_LOCAL = list(SPEAR_V6_BUTT_LOCAL)

V9_BBMODEL_PATH = DESIGN_LAB_V9_DIR / "ag_d_v9_spear.bbmodel"
V9_ANIM_PATH = DESIGN_LAB_V9_DIR / "ag_d_v9_spear.animation.json"
V9_GEO_PATH = DESIGN_LAB_V9_DIR / "ag_d_v9_spear.export.geo.json"


def build_spear_combatant_v10_bbmodel() -> tuple[dict[str, Any], str]:
    """Load preserved v9 `.bbmodel` directly and re-tag identifiers strictly to v10."""
    v9_bb = json.loads(V9_BBMODEL_PATH.read_text(encoding="utf-8"))
    bb = copy.deepcopy(v9_bb)
    bb["name"] = "ag_d_v10_spear"
    bb["model_identifier"] = "ag_d_v10_spear"
    tex_b64 = ""
    if bb.get("textures"):
        bb["textures"][0]["name"] = "ag_d_combatant_v10_spear.png"
        tex_b64 = bb["textures"][0]["source"]
    return bb, tex_b64


def save_v10_spear_model(animations_list: list[dict[str, Any]] | None = None) -> tuple[Path, Path, Path]:
    """Write v10 `.bbmodel`, texture PNG, and QA target stage `.bbmodel` preserving v3..v9 untouched."""
    bb, tex_b64 = build_spear_combatant_v10_bbmodel()
    if animations_list is not None:
        bb["animations"] = animations_list

    src_tex = F0_V9_DIR / "ag_d_combatant_v9_spear_texture.png"
    dst_tex = F0_V10_DIR / "ag_d_combatant_v10_spear_texture.png"
    if src_tex.exists():
        dst_tex.write_bytes(src_tex.read_bytes())
    else:
        dst_tex.write_bytes(base64.b64decode(tex_b64))

    bb_lab = DESIGN_LAB_V10_DIR / "ag_d_v10_spear.bbmodel"
    bb_lab.write_text(json.dumps(bb, indent=2), encoding="utf-8")

    bb_docs = F0_V10_DIR / "ag_d_v10_spear.bbmodel"
    bb_docs.write_text(json.dumps(bb, indent=2), encoding="utf-8")

    stage_bb = build_qa_target_stage_bbmodel(bb, target_z=-44.0)
    stage_bb["name"] = "ag_d_v10_spear_qa_stage"
    stage_lab = DESIGN_LAB_V10_DIR / "ag_d_v10_spear_qa_stage.bbmodel"
    stage_lab.write_text(json.dumps(stage_bb, indent=2), encoding="utf-8")

    return bb_lab, bb_docs, stage_lab
