"""
D15 FASE 1: Spear Combatant Rig v9 (`ag_d_v9_spear`)
Builds directly from committed v8 baseline (`ag_d_v8_spear.bbmodel`) while keeping v3..v8 intact.
Preserves exact 23-bone hierarchy, pivots (`RIG_ORIGINS`), 126 cubes, UV, scale (16 BB = 1 blk),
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
from d14_rig_spear_v8 import DESIGN_LAB_V8_DIR, F0_V8_DIR

DESIGN_LAB_V9_DIR = (
    WORKSPACE_ROOT
    / "tools"
    / "models"
    / "lab"
    / "antigravity"
    / "rodada_20261117_spear_v9"
)
ROUND_V9_DOCS = (
    WORKSPACE_ROOT
    / "Docs"
    / "poderes"
    / "qa"
    / "antigravity"
    / "d"
    / "rodada-20261117-spear-v9"
)
F0_V9_DIR = ROUND_V9_DOCS / "f0_rig_modelos"
F1_V9_DIR = ROUND_V9_DOCS / "f1_animacoes_combate"
F2_V9_DIR = ROUND_V9_DOCS / "f2_locomocao_e_regressao"
F3_V9_DIR = ROUND_V9_DOCS / "f3_videos_20fps"
F4_V9_DIR = ROUND_V9_DOCS / "f4_forge_qa_runtime"
CMP_V9_DIR = ROUND_V9_DOCS / "comparacao_v8_vs_v9"
METRICS_V9_DIR = ROUND_V9_DOCS / "telemetria"

for _d in [
    DESIGN_LAB_V9_DIR,
    ROUND_V9_DOCS,
    F0_V9_DIR,
    F1_V9_DIR,
    F2_V9_DIR,
    F3_V9_DIR,
    F4_V9_DIR,
    CMP_V9_DIR,
    METRICS_V9_DIR,
]:
    _d.mkdir(parents=True, exist_ok=True)

SPEAR_V9_TIP_LOCAL = list(SPEAR_V6_TIP_LOCAL)
SPEAR_V9_COLLAR_LOCAL = list(SPEAR_V6_COLLAR_LOCAL)
SPEAR_V9_LEAD_GRIP_LOCAL = list(SPEAR_V6_LEAD_GRIP_LOCAL)
SPEAR_V9_REAR_GRIP_LOCAL = list(SPEAR_V6_REAR_GRIP_LOCAL)
SPEAR_V9_BUTT_LOCAL = list(SPEAR_V6_BUTT_LOCAL)

V8_BBMODEL_PATH = DESIGN_LAB_V8_DIR / "ag_d_v8_spear.bbmodel"
V8_ANIM_PATH = DESIGN_LAB_V8_DIR / "ag_d_v8_spear.animation.json"
V8_GEO_PATH = DESIGN_LAB_V8_DIR / "ag_d_v8_spear.export.geo.json"


def build_spear_combatant_v9_bbmodel() -> tuple[dict[str, Any], str]:
    """Load preserved v8 `.bbmodel` directly and re-tag identifiers strictly to v9."""
    v8_bb = json.loads(V8_BBMODEL_PATH.read_text(encoding="utf-8"))
    bb = copy.deepcopy(v8_bb)
    bb["name"] = "ag_d_v9_spear"
    bb["model_identifier"] = "ag_d_v9_spear"
    tex_b64 = ""
    if bb.get("textures"):
        bb["textures"][0]["name"] = "ag_d_combatant_v9_spear.png"
        tex_b64 = bb["textures"][0]["source"]
    return bb, tex_b64


def save_v9_spear_model(animations_list: list[dict[str, Any]] | None = None) -> tuple[Path, Path, Path]:
    """Write v9 `.bbmodel`, texture PNG, and QA target stage `.bbmodel` preserving v8 untouched."""
    bb, tex_b64 = build_spear_combatant_v9_bbmodel()
    if animations_list is not None:
        bb["animations"] = animations_list

    src_tex = F0_V8_DIR / "ag_d_combatant_v8_spear_texture.png"
    dst_tex = F0_V9_DIR / "ag_d_combatant_v9_spear_texture.png"
    if src_tex.exists():
        dst_tex.write_bytes(src_tex.read_bytes())
    else:
        dst_tex.write_bytes(base64.b64decode(tex_b64))

    bb_lab = DESIGN_LAB_V9_DIR / "ag_d_v9_spear.bbmodel"
    bb_lab.write_text(json.dumps(bb, indent=2), encoding="utf-8")

    bb_docs = F0_V9_DIR / "ag_d_v9_spear.bbmodel"
    bb_docs.write_text(json.dumps(bb, indent=2), encoding="utf-8")

    stage_bb = build_qa_target_stage_bbmodel(bb, target_z=-44.0)
    stage_bb["name"] = "ag_d_v9_spear_qa_stage"
    stage_lab = DESIGN_LAB_V9_DIR / "ag_d_v9_spear_qa_stage.bbmodel"
    stage_lab.write_text(json.dumps(stage_bb, indent=2), encoding="utf-8")

    return bb_lab, bb_docs, stage_lab
