"""
Generate crisp contact sheets for the 6 locomotion animations directly via Blockbench preview.
"""

from __future__ import annotations

import sys
from pathlib import Path

# Add lab_d_qa to path
sys.path.insert(0, str(Path(__file__).parent))

from d9_rig_and_weapons import sha256_file
from d11_qa_spear import make_contact_sheet
from d11_rig_spear import DESIGN_LAB_SPEAR_DIR, F1_SPEAR_DIR, ROUND_SPEAR_DOCS
import json


def render_all_locomotion_sheets():
    loco_clips = [
        ("run_start", 0.3),
        ("run_loop", 0.6),
        ("run_stop", 0.4),
        ("jump_start", 0.35),
        ("fall_loop", 0.6),
        ("land", 0.35),
    ]

    results = []
    for short_name, length in loco_clips:
        aname = f"animation.combatant.{short_name}"
        sheet_path = F1_SPEAR_DIR / f"sheet_spear_{short_name}.png"
        print(f"Generating contact sheet: {sheet_path.name} ({length:.2f}s)...")
        make_contact_sheet(
            title="Spear Locomotion v5",
            anim_name=aname,
            length=length,
            out_png=sheet_path,
            view="front_right",
            n_samples=8,
            cell_w=300,
            cell_h=240,
        )
        print(f"  -> Generated {sheet_path.name}: {sheet_path.stat().st_size} bytes")
        results.append(sheet_path)

    return results


if __name__ == "__main__":
    render_all_locomotion_sheets()
