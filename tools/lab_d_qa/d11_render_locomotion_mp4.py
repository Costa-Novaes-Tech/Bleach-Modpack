"""
Render 20 FPS MP4 videos for the 6 locomotion clips directly from Blockbench Desktop viewport.
"""

from __future__ import annotations

import sys
from pathlib import Path

# Add lab_d_qa to path
sys.path.insert(0, str(Path(__file__).parent))

from d9_rig_and_weapons import sha256_file
from d11_qa_spear import encode_20fps_video_from_bb
from d11_rig_spear import DESIGN_LAB_SPEAR_DIR, F3_SPEAR_DIR, ROUND_SPEAR_DOCS
import json


def render_all_locomotion_mp4s():
    loco_clips = [
        ("run_start", 0.3, False, 1),
        ("run_loop", 0.6, True, 3),   # 3 cycles = 1.8s
        ("run_stop", 0.4, False, 1),
        ("jump_start", 0.35, False, 1),
        ("fall_loop", 0.6, True, 3),  # 3 cycles = 1.8s
        ("land", 0.35, False, 1),
    ]

    results = []
    for short_name, length, loop, loops in loco_clips:
        aname = f"animation.combatant.{short_name}"
        out_mp4 = F3_SPEAR_DIR / f"spear_{short_name}.mp4"
        print(f"Rendering 20 FPS MP4: {out_mp4.name} ({length:.2f}s x {loops} loops)...")
        vinfo = encode_20fps_video_from_bb(
            aname,
            length,
            out_mp4,
            views=["left", "front_right"],
            loops=loops,
            cell_w=460,
            cell_h=360,
            dt=0.05,
        )
        print(f"  -> Generated {vinfo['file']}: {vinfo['bytes']} bytes, {vinfo['frames']} frames, {vinfo['duration_s']}s")
        results.append(vinfo)

    # Update manifest
    manifest = {}
    for root in (DESIGN_LAB_SPEAR_DIR, ROUND_SPEAR_DOCS):
        for p in sorted(root.rglob("*")):
            if p.is_file() and p.name != "SHA256_MANIFEST.json":
                manifest[str(p)] = {"bytes": p.stat().st_size, "sha256": sha256_file(p)}
    (ROUND_SPEAR_DOCS / "SHA256_MANIFEST.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"Manifest updated with {len(manifest)} entries.")

    return results


if __name__ == "__main__":
    render_all_locomotion_mp4s()
