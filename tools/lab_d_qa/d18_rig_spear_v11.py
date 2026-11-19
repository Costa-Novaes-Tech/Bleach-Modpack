"""
D18 FASE 1 Closure v11: Rig & Output Paths (`ag_d_v11_spear`)
Preserves v9 & v10 assets untouched; writes exclusively to `rodada_20261119_spear_v11/` and
`Docs/poderes/qa/antigravity/d/rodada-20261119-spear-v11/`.
"""

from __future__ import annotations

import copy
import json
from pathlib import Path
from typing import Any

from d9_rig_and_weapons import sha256_file
from d16_rig_spear_v10 import F0_V10_DIR

REPO_ROOT = Path(__file__).resolve().parents[2]
DESIGN_LAB_V11_DIR = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261119_spear_v11"
ROUND_V11_DOCS = REPO_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261119-spear-v11"

F0_V11_DIR = ROUND_V11_DOCS / "f0_rig_modelos"
F1_V11_DIR = ROUND_V11_DOCS / "f1_pranchas_padronizadas"
F2_V11_DIR = ROUND_V11_DOCS / "f2_locomocao_e_regressao"
F3_V11_DIR = ROUND_V11_DOCS / "f3_videos_20fps"
F4_V11_DIR = ROUND_V11_DOCS / "f4_forge_qa_runtime"
CMP_V11_DIR = ROUND_V11_DOCS / "comparacao_v10_vs_v11"
METRICS_V11_DIR = ROUND_V11_DOCS / "telemetria"

V10_BBMODEL_PATH = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261119_spear_v10/ag_d_v10_spear.bbmodel"
V10_ANIM_PATH = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261119_spear_v10/ag_d_v10_spear.animation.json"


def build_spear_combatant_v11_bbmodel() -> tuple[dict[str, Any], Path]:
    """Copy exact verified v10 rig/geometry/texture without altering bones, pivots, or cubes."""
    for d in (DESIGN_LAB_V11_DIR, F0_V11_DIR, F1_V11_DIR, F2_V11_DIR, F3_V11_DIR, F4_V11_DIR, CMP_V11_DIR, METRICS_V11_DIR):
        d.mkdir(parents=True, exist_ok=True)

    bb = json.loads(V10_BBMODEL_PATH.read_text(encoding="utf-8"))
    bb["name"] = "ag_d_v11_spear"
    bb["model_identifier"] = "ag_d_v11_spear"

    tex_src = F0_V10_DIR / "ag_d_combatant_v10_spear_texture.png"
    tex_dst = F0_V11_DIR / "ag_d_combatant_v11_spear_texture.png"
    if tex_src.exists():
        tex_dst.write_bytes(tex_src.read_bytes())
    return bb, tex_dst


def save_v11_spear_model(animations: list[dict[str, Any]]) -> dict[str, Any]:
    bb, tex_dst = build_spear_combatant_v11_bbmodel()
    bb["animations"] = animations

    bb_path = DESIGN_LAB_V11_DIR / "ag_d_v11_spear.bbmodel"
    bb_path.write_text(json.dumps(bb, indent=2), encoding="utf-8")

    f0_bb = F0_V11_DIR / "ag_d_v11_spear.bbmodel"
    f0_bb.write_text(json.dumps(bb, indent=2), encoding="utf-8")

    return {
        "bbmodel_path": str(bb_path.relative_to(REPO_ROOT)),
        "bbmodel_bytes": bb_path.stat().st_size,
        "bbmodel_sha256": sha256_file(bb_path),
        "texture_path": str(tex_dst.relative_to(REPO_ROOT)),
        "cubes": len(bb["elements"]),
        "groups": len(bb["groups"]),
        "animations_count": len(animations),
    }
