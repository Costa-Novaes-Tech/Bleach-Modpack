"""
D13 FASE 1: Spear Combatant Rig v7 (`ag_d_v7_spear`)
Preserves v3/v4/v5/v6 models, configs, and QA evidence completely intact.
Maintains exact v6 23-bone hierarchy, pivots (`RIG_ORIGINS`), 126 cubes, scale (16 BB = 1 block),
forward orientation (`-Z`), and target stage at `Z = -44 BB` (`-2.75 blk`).
"""

from __future__ import annotations

import copy
import json
from pathlib import Path
from typing import Any

from d9_rig_and_weapons import (
    RIG_ORIGINS,
    WORKSPACE_ROOT,
)
from d12_rig_spear_v6 import (
    F0_V6_DIR,
    SPEAR_V6_BUTT_LOCAL,
    SPEAR_V6_COLLAR_LOCAL,
    SPEAR_V6_LEAD_GRIP_LOCAL,
    SPEAR_V6_REAR_GRIP_LOCAL,
    SPEAR_V6_TIP_LOCAL,
    build_qa_target_stage_bbmodel,
    build_v6_spear_model,
)

DESIGN_LAB_V7_DIR = (
    WORKSPACE_ROOT
    / "tools"
    / "models"
    / "lab"
    / "antigravity"
    / "rodada_20261116_spear_v7"
)
ROUND_V7_DOCS = (
    WORKSPACE_ROOT
    / "Docs"
    / "poderes"
    / "qa"
    / "antigravity"
    / "d"
    / "rodada-20261116-spear-v7"
)
F0_V7_DIR = ROUND_V7_DOCS / "f0_rig_modelos"
F1_V7_DIR = ROUND_V7_DOCS / "f1_animacoes_combate"
F2_V7_DIR = ROUND_V7_DOCS / "f2_locomocao_e_regressao"
F3_V7_DIR = ROUND_V7_DOCS / "f3_videos_20fps"
F4_V7_DIR = ROUND_V7_DOCS / "f4_forge_qa_runtime"
CMP_V7_DIR = ROUND_V7_DOCS / "comparacao_v6_vs_v7"
METRICS_V7_DIR = ROUND_V7_DOCS / "telemetria"

for _d in [
    DESIGN_LAB_V7_DIR,
    ROUND_V7_DOCS,
    F0_V7_DIR,
    F1_V7_DIR,
    F2_V7_DIR,
    F3_V7_DIR,
    F4_V7_DIR,
    CMP_V7_DIR,
    METRICS_V7_DIR,
]:
    _d.mkdir(parents=True, exist_ok=True)

SPEAR_V7_TIP_LOCAL = list(SPEAR_V6_TIP_LOCAL)
SPEAR_V7_COLLAR_LOCAL = list(SPEAR_V6_COLLAR_LOCAL)
SPEAR_V7_LEAD_GRIP_LOCAL = list(SPEAR_V6_LEAD_GRIP_LOCAL)
SPEAR_V7_REAR_GRIP_LOCAL = list(SPEAR_V6_REAR_GRIP_LOCAL)
SPEAR_V7_BUTT_LOCAL = list(SPEAR_V6_BUTT_LOCAL)


def build_spear_combatant_v7_bbmodel() -> tuple[dict[str, Any], str]:
    bb = copy.deepcopy(build_v6_spear_model())
    bb["name"] = "ag_d_v7_spear"
    bb["model_identifier"] = "ag_d_v7_spear"
    tex_b64 = ""
    if bb.get("textures"):
        bb["textures"][0]["name"] = "ag_d_combatant_v7_spear.png"
        tex_b64 = bb["textures"][0]["source"]
    return bb, tex_b64


def save_v7_spear_model(animations_list: list[dict[str, Any]] | None = None) -> tuple[Path, Path, Path]:
    bb, tex_b64 = build_spear_combatant_v7_bbmodel()
    if animations_list is not None:
        bb["animations"] = animations_list

    # Copy verified texture bytes cleanly into F0_V7_DIR without touching v6 files
    src_tex = F0_V6_DIR / "ag_d_combatant_v6_spear_texture.png"
    dst_tex = F0_V7_DIR / "ag_d_combatant_v7_spear_texture.png"
    if src_tex.exists():
        dst_tex.write_bytes(src_tex.read_bytes())
    else:
        import base64
        dst_tex.write_bytes(base64.b64decode(tex_b64))

    bb_lab = DESIGN_LAB_V7_DIR / "ag_d_v7_spear.bbmodel"
    bb_lab.write_text(json.dumps(bb, indent=2), encoding="utf-8")

    bb_docs = F0_V7_DIR / "ag_d_v7_spear.bbmodel"
    bb_docs.write_text(json.dumps(bb, indent=2), encoding="utf-8")

    stage_bb = build_qa_target_stage_bbmodel(bb, target_z=-44.0)
    stage_bb["name"] = "ag_d_v7_spear_qa_stage"
    stage_lab = DESIGN_LAB_V7_DIR / "ag_d_v7_spear_qa_stage.bbmodel"
    stage_lab.write_text(json.dumps(stage_bb, indent=2), encoding="utf-8")

    return bb_lab, bb_docs, stage_lab
