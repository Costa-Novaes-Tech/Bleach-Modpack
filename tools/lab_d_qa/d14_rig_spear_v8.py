"""
D14 FASE 1: Spear Combatant Rig v8 (`ag_d_v8_spear`)
Builds directly from preserved v7 (`ag_d_v7_spear.bbmodel`) without modifying v3..v7 models,
rig hierarchy (23 bones), pivots (`RIG_ORIGINS`), 126 cubes, scale (16 BB = 1 block),
forward orientation (`-Z`), or target stage (`Z = -44 BB`).
"""

from __future__ import annotations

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
from d13_rig_spear_v7 import DESIGN_LAB_V7_DIR, F0_V7_DIR

DESIGN_LAB_V8_DIR = (
    WORKSPACE_ROOT
    / "tools"
    / "models"
    / "lab"
    / "antigravity"
    / "rodada_20261117_spear_v8"
)
ROUND_V8_DOCS = (
    WORKSPACE_ROOT
    / "Docs"
    / "poderes"
    / "qa"
    / "antigravity"
    / "d"
    / "rodada-20261117-spear-v8"
)
F0_V8_DIR = ROUND_V8_DOCS / "f0_rig_modelos"
F1_V8_DIR = ROUND_V8_DOCS / "f1_animacoes_combate"
F2_V8_DIR = ROUND_V8_DOCS / "f2_locomocao_e_regressao"
F3_V8_DIR = ROUND_V8_DOCS / "f3_videos_20fps"
F4_V8_DIR = ROUND_V8_DOCS / "f4_forge_qa_runtime"
CMP_V8_DIR = ROUND_V8_DOCS / "comparacao_v7_vs_v8"
METRICS_V8_DIR = ROUND_V8_DOCS / "telemetria"

for _d in [
    DESIGN_LAB_V8_DIR,
    ROUND_V8_DOCS,
    F0_V8_DIR,
    F1_V8_DIR,
    F2_V8_DIR,
    F3_V8_DIR,
    F4_V8_DIR,
    CMP_V8_DIR,
    METRICS_V8_DIR,
]:
    _d.mkdir(parents=True, exist_ok=True)

SPEAR_V8_TIP_LOCAL = list(SPEAR_V6_TIP_LOCAL)
SPEAR_V8_COLLAR_LOCAL = list(SPEAR_V6_COLLAR_LOCAL)
SPEAR_V8_LEAD_GRIP_LOCAL = list(SPEAR_V6_LEAD_GRIP_LOCAL)
SPEAR_V8_REAR_GRIP_LOCAL = list(SPEAR_V6_REAR_GRIP_LOCAL)
SPEAR_V8_BUTT_LOCAL = list(SPEAR_V6_BUTT_LOCAL)

V7_BBMODEL_PATH = DESIGN_LAB_V7_DIR / "ag_d_v7_spear.bbmodel"
V7_ANIM_PATH = DESIGN_LAB_V7_DIR / "ag_d_v7_spear.animation.json"
V7_GEO_PATH = DESIGN_LAB_V7_DIR / "ag_d_v7_spear.export.geo.json"


def build_spear_combatant_v8_bbmodel() -> tuple[dict[str, Any], str]:
    """Load preserved v7 `.bbmodel` directly and re-tag identifiers strictly to v8."""
    v7_bb = json.loads(V7_BBMODEL_PATH.read_text(encoding="utf-8"))
    bb = copy.deepcopy(v7_bb)
    bb["name"] = "ag_d_v8_spear"
    bb["model_identifier"] = "ag_d_v8_spear"
    tex_b64 = ""
    if bb.get("textures"):
        bb["textures"][0]["name"] = "ag_d_combatant_v8_spear.png"
        tex_b64 = bb["textures"][0]["source"]
    return bb, tex_b64


def save_v8_spear_model(animations_list: list[dict[str, Any]] | None = None) -> tuple[Path, Path, Path]:
    """Write v8 `.bbmodel`, texture PNG, and QA target stage `.bbmodel` without touching v7 files."""
    bb, tex_b64 = build_spear_combatant_v8_bbmodel()
    if animations_list is not None:
        bb["animations"] = animations_list

    src_tex = F0_V7_DIR / "ag_d_combatant_v7_spear_texture.png"
    dst_tex = F0_V8_DIR / "ag_d_combatant_v8_spear_texture.png"
    if src_tex.exists():
        dst_tex.write_bytes(src_tex.read_bytes())
    else:
        import base64
        dst_tex.write_bytes(base64.b64decode(tex_b64))

    bb_lab = DESIGN_LAB_V8_DIR / "ag_d_v8_spear.bbmodel"
    bb_lab.write_text(json.dumps(bb, indent=2), encoding="utf-8")

    bb_docs = F0_V8_DIR / "ag_d_v8_spear.bbmodel"
    bb_docs.write_text(json.dumps(bb, indent=2), encoding="utf-8")

    stage_bb = build_qa_target_stage_bbmodel(bb, target_z=-44.0)
    stage_bb["name"] = "ag_d_v8_spear_qa_stage"
    stage_lab = DESIGN_LAB_V8_DIR / "ag_d_v8_spear_qa_stage.bbmodel"
    stage_lab.write_text(json.dumps(stage_bb, indent=2), encoding="utf-8")

    return bb_lab, bb_docs, stage_lab
