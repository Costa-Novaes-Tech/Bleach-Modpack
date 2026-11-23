"""
D30 — Gate E: Articulated Skin Layers 3D (Opt-In) + Classic (4px) / Slim (3px) Silhouette Matrix
  - Preserves v1..v7 and Gate D v1/v2 untouched; outputs strictly to:
      tools/models/lab/antigravity/rodada_20261122_gate_e_skinlayers3d_v1/
  - Generates:
      1. `ag_d_gate_e_skin_classic_64.png`: Standard 64x64 Minecraft player skin with rich 3D overlay layers
         (hat hair bangs/spikes, jacket white haori/collar + crimson sash, sleeve cuffs, pants hakama folds).
      2. `ag_d_gate_e_skin_slim_64.png`: Standard 64x64 Slim (3px arm) Minecraft skin (Rukia/Soifon-inspired
         Shinigami silhouette with 3D hair locks, collar/obi, 3px sleeve cuffs, leg wraps).
      3. `ag_d_gate_e_humanoid_slim_v1.geo.json`: Exact 20-bone / 23-cube v7 rig adapted to Slim (3px arms,
         slightly narrower waist) sharing 100% of the approved 40-clip v7 animation library!
"""

from __future__ import annotations

import json
import shutil
from pathlib import Path
from typing import Any

from PIL import Image, ImageDraw

from d24_gate_c3_humanoid_v4 import HUMANOID_PIVOTS_V4, build_humanoid_cubes_v4
from d22_gate_c_humanoid_v2 import HUMANOID_ORDER, HUMANOID_PARENTS, TEX_H, TEX_W

REPO_ROOT = Path(__file__).resolve().parents[2]
OUT_MODEL_DIR = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261122_gate_e_skinlayers3d_v1"
V7_DIR = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261122_gate_c6_humanoid_v7"


def _paint_mc_overlay_skin_64(out_path: Path, slim: bool = False) -> Path:
    """
    Creates a crisp 64x64 standard Minecraft skin overlay atlas containing ONLY the 2nd-layer (overlay)
    regions read by ArticulatedSkinLayers3DLayer:
      - Hat (32, 0, 32x16): 3D hair bangs, side locks, crown spikes, headband
      - Jacket (16, 32, 24x16): 3D white captain Haori / collar trim + crimson obi sash
      - Right Sleeve (40, 32, 16x16) & Left Sleeve (48, 48, 16x16): 3D white shihakusho cuffs & shoulder trim
      - Right Pants (0, 32, 16x16) & Left Pants (0, 48, 16x16): 3D hakama hem pleats & ankle wraps
    """
    im = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    dr = ImageDraw.Draw(im)

    HAIR_DK = (18, 22, 32, 255) if not slim else (26, 20, 42, 255)
    HAIR_HI = (42, 50, 72, 255) if not slim else (56, 44, 88, 255)
    HAORI_W = (242, 244, 248, 255)
    HAORI_S = (206, 212, 224, 255)
    GOLD_TR = (232, 186, 72, 255)
    CRIMSON = (188, 34, 44, 255)
    NAVY_3D = (24, 30, 46, 255)

    # 1. HAT OVERLAY (standard MC box UV at u=32, v=0, size 8x8x8):
    #    Top=(40,0,8x8), Front=(40,8,8x8), Right=(32,8,8x8), Left=(48,8,8x8), Back=(56,8,8x8)
    #    Crown hair top
    dr.rectangle([40, 0, 47, 7], fill=HAIR_DK)
    dr.rectangle([41, 1, 46, 6], fill=HAIR_HI)
    #    Front bangs (iconic anime strands leaving eyes clear!)
    dr.rectangle([40, 8, 47, 9], fill=HAIR_DK)
    for bx in (40, 43, 44, 47):
        dr.rectangle([bx, 10, bx, 11], fill=HAIR_DK)
    if slim:
        # Longer side framing locks on Slim skin
        dr.rectangle([40, 10, 40, 14], fill=HAIR_DK)
        dr.rectangle([47, 10, 47, 14], fill=HAIR_DK)
    #    Side & back hair volume
    dr.rectangle([32, 8, 39, 12], fill=HAIR_DK)
    dr.rectangle([48, 8, 55, 12], fill=HAIR_DK)
    dr.rectangle([56, 8, 63, 14], fill=HAIR_DK)
    dr.rectangle([57, 9, 62, 11], fill=HAIR_HI)

    # 2. JACKET OVERLAY (standard MC box UV at u=16, v=32, size 8x12x4):
    #    Front=(20,36,8x12), Back=(32,36,8x12), Right=(16,36,4x12), Left=(28,36,4x12)
    #    Captain Haori lapels on front left/right edges + open V-neck + crimson obi belt at bottom!
    dr.rectangle([20, 36, 21, 45], fill=HAORI_W)  # Front right lapel
    dr.rectangle([26, 36, 27, 45], fill=HAORI_W)  # Front left lapel
    dr.rectangle([20, 44, 27, 46], fill=CRIMSON)  # 3D crimson obi belt
    dr.rectangle([23, 44, 24, 46], fill=GOLD_TR)  # Gold obi knot
    #    Back of white Haori with dark division stripe
    dr.rectangle([32, 36, 39, 46], fill=HAORI_W)
    dr.rectangle([33, 45, 38, 46], fill=HAORI_S)
    dr.rectangle([35, 38, 36, 43], fill=NAVY_3D)
    #    Sides of Haori
    dr.rectangle([16, 36, 19, 46], fill=HAORI_W)
    dr.rectangle([28, 36, 31, 46], fill=HAORI_W)

    # 3. SLEEVES OVERLAY (Right at u=40,v=32; Left at u=48,v=48; width=4 classic or 3 slim, height=12, depth=4):
    aw = 3 if slim else 4
    for (u0, v0) in ((40, 32), (48, 48)):
        # Upper shoulder cap + forearm white cuff band (rows 0..2 and rows 8..10 of the 12px height!)
        row_w = 2 * (aw + 4)
        dr.rectangle([u0, v0 + 4, u0 + row_w - 1, v0 + 6], fill=HAORI_W)      # Shoulder Haori cap
        dr.rectangle([u0, v0 + 12, u0 + row_w - 1, v0 + 14], fill=HAORI_W)    # Wrist cuff 3D band
        dr.rectangle([u0, v0 + 12, u0 + row_w - 1, v0 + 12], fill=GOLD_TR)    # Gold trim line

    # 4. PANTS OVERLAY (Right at u=0,v=32; Left at u=0,v=48; size 4x12x4):
    for (u0, v0) in ((0, 32), (0, 48)):
        # Hakama upper pleat trim (rows 0..3) + white tabi ankle wrap (rows 8..10)
        dr.rectangle([u0, v0 + 4, u0 + 15, v0 + 7], fill=NAVY_3D)
        dr.rectangle([u0, v0 + 12, u0 + 15, v0 + 14], fill=HAORI_W)

    im.save(out_path)
    return out_path


def build_slim_humanoid_geo_e1(out_path: Path) -> dict[str, Any]:
    """
    Adapts the approved 20-bone / 23-cube v7 humanoid geometry to Slim (3px arms, slightly trimmer torso)
    so the EXACT same 40-clip v7 animation library drives both Classic (4px) and Slim (3px) silhouettes!
    """
    cubes_by_bone = build_humanoid_cubes_v4()
    pivots = {k: list(v) for k, v in HUMANOID_PIVOTS_V4.items()}

    # Trim arms from 4.0 px width to 3.0 px width (Slim/Alex standard) and tuck arm pivot slightly inward (±5.65)
    for b in ("arm_upper_right", "arm_lower_right", "hand_right", "socket_weapon_right"):
        pivots[b][0] = -5.65
    for b in ("arm_upper_left", "arm_lower_left", "hand_left", "socket_weapon_left"):
        pivots[b][0] = +5.65

    for b in ("arm_upper_right", "arm_lower_right", "hand_right", "arm_upper_left", "arm_lower_left", "hand_left"):
        is_right = b.endswith("_right")
        cx = -5.65 if is_right else +5.65
        for c in cubes_by_bone[b]:
            c["size"][0] = 3.0
            c["origin"][0] = round(cx - 1.5, 3)

    geo_bones = []
    total_cubes = 0
    for b in HUMANOID_ORDER:
        bd: dict[str, Any] = {"name": b, "pivot": [round(x, 3) for x in pivots[b]]}
        if HUMANOID_PARENTS[b]:
            bd["parent"] = HUMANOID_PARENTS[b]
        if cubes_by_bone.get(b):
            bd["cubes"] = [{"origin": c["origin"], "size": c["size"], "uv": c["uv"]} for c in cubes_by_bone[b]]
            total_cubes += len(bd["cubes"])
        geo_bones.append(bd)

    geo_doc = {
        "format_version": "1.12.0",
        "minecraft:geometry": [{
            "description": {
                "identifier": "geometry.ag_d_gate_e_humanoid_slim_v1",
                "texture_width": TEX_W, "texture_height": TEX_H,
                "visible_bounds_width": 3, "visible_bounds_height": 3, "visible_bounds_offset": [0, 1.0, 0],
            },
            "bones": geo_bones,
        }],
    }
    out_path.write_text(json.dumps(geo_doc, indent=2), encoding="utf-8")
    return {"geo_path": str(out_path), "bones": len(geo_bones), "cubes": total_cubes, "arm_width_px": 3.0}


def build_all_gate_e_assets() -> dict[str, Any]:
    OUT_MODEL_DIR.mkdir(parents=True, exist_ok=True)
    classic_skin = _paint_mc_overlay_skin_64(OUT_MODEL_DIR / "ag_d_gate_e_skin_classic_64.png", slim=False)
    slim_skin = _paint_mc_overlay_skin_64(OUT_MODEL_DIR / "ag_d_gate_e_skin_slim_64.png", slim=True)
    slim_geo = build_slim_humanoid_geo_e1(OUT_MODEL_DIR / "ag_d_gate_e_humanoid_slim_v1.geo.json")

    # Copy v7 animations & base texture so Slim model runs all 40 v7 clips identically!
    anim_dst = OUT_MODEL_DIR / "ag_d_gate_e_humanoid_slim_v1.animation.json"
    tex_dst = OUT_MODEL_DIR / "ag_d_gate_e_humanoid_slim_v1.png"
    shutil.copy2(V7_DIR / "ag_d_gate_c6_humanoid_v7.animation.json", anim_dst)
    shutil.copy2(V7_DIR / "ag_d_gate_c6_humanoid_v7.png", tex_dst)

    return {
        "classic_overlay_skin_64": str(classic_skin),
        "slim_overlay_skin_64": str(slim_skin),
        "slim_geo": slim_geo,
        "shared_v7_clips": 40,
    }


if __name__ == "__main__":
    print(json.dumps(build_all_gate_e_assets(), indent=2))
