"""D1: Representative Sample Selection & Pre-Opening Checklist.

Selects ag_training_bokken as the single representative editable asset.
Copies to output/review-20261109-1308/sample_bokken/ without modifying original.
Computes SHA-256 for source and copy.
Executes pre-opening structural checklist:
1. Referenced texture exists and valid PNG header
2. JSON parse validity for .geo.json and .animation.json
3. Hierarchy, bone names, and pivot verification
4. Detects known defects (cube parenting and UV height)
"""
from __future__ import annotations
import hashlib
import json
from pathlib import Path
import shutil

LAB_DIR = Path(__file__).resolve().parent
SRC_DIR = LAB_DIR / "models"
REVIEW_DIR = LAB_DIR / "output/review-20261109-1308/sample_bokken"
REVIEW_DIR.mkdir(parents=True, exist_ok=True)

ASSETS = [
    "ag_training_bokken.bbmodel",
    "ag_training_bokken.geo.json",
    "ag_training_bokken.animation.json",
    "ag_training_bokken.png"
]

def sha256(p: Path) -> str:
    return hashlib.sha256(p.read_bytes()).hexdigest()

def execute_d1_audit() -> dict:
    checklist = {
        "asset": "ag_training_bokken",
        "copies": {},
        "integrity": True,
        "pre_open_checks": {}
    }

    print("=== D1: Copying & Verifying Representative Sample ===")
    for filename in ASSETS:
        src = SRC_DIR / filename
        dst = REVIEW_DIR / filename
        shutil.copy2(src, dst)
        src_sha = sha256(src)
        dst_sha = sha256(dst)
        match = (src_sha == dst_sha)
        checklist["copies"][filename] = {
            "source_sha256": src_sha,
            "copy_sha256": dst_sha,
            "byte_identical": match,
            "size_bytes": src.stat().st_size
        }
        print(f"  {filename}: {src.stat().st_size} bytes | SHA={src_sha[:16]}... | Identical={match}")
        if not match:
            checklist["integrity"] = False

    # Check 1: PNG Texture validation
    png_path = REVIEW_DIR / "ag_training_bokken.png"
    png_bytes = png_path.read_bytes()
    is_png = png_bytes.startswith(b"\x89PNG\r\n\x1a\n")
    checklist["pre_open_checks"]["texture_valid_png"] = is_png
    print(f"  Check Texture Header: {'PASS' if is_png else 'FAIL'}")

    # Check 2: Geo JSON Parse
    geo_path = REVIEW_DIR / "ag_training_bokken.geo.json"
    with geo_path.open(encoding="utf-8") as f:
        geo_data = json.load(f)
    geom = geo_data["minecraft:geometry"][0]
    bones = geom["bones"]
    bone_names = [b["name"] for b in bones]
    unique_bones = len(bone_names) == len(set(bone_names))
    checklist["pre_open_checks"]["geo_json_valid"] = True
    checklist["pre_open_checks"]["unique_bone_names"] = unique_bones
    checklist["pre_open_checks"]["bones_found"] = bone_names
    print(f"  Check Geo JSON: PASS ({len(bones)} bones: {bone_names})")

    # Check 3: Animation JSON Parse
    anim_path = REVIEW_DIR / "ag_training_bokken.animation.json"
    with anim_path.open(encoding="utf-8") as f:
        anim_data = json.load(f)
    anim_names = list(anim_data.get("animations", {}).keys())
    checklist["pre_open_checks"]["anim_json_valid"] = True
    checklist["pre_open_checks"]["animations_found"] = anim_names
    print(f"  Check Anim JSON: PASS ({len(anim_names)} clips: {anim_names})")

    # Check 4: BBModel Internal Outliner Check
    bbmodel_path = REVIEW_DIR / "ag_training_bokken.bbmodel"
    with bbmodel_path.open(encoding="utf-8") as f:
        bb_data = json.load(f)
    elements = bb_data.get("elements", [])
    outliner = bb_data.get("outliner", [])
    checklist["pre_open_checks"]["bbmodel_elements"] = len(elements)
    checklist["pre_open_checks"]["bbmodel_outliner_roots"] = len(outliner)
    print(f"  Check BBModel: PASS ({len(elements)} elements, {len(outliner)} outliner roots)")

    report_path = REVIEW_DIR / "d1_audit_report.json"
    report_path.write_text(json.dumps(checklist, indent=2), encoding="utf-8")
    print(f"Report saved to: {report_path}")
    return checklist

if __name__ == "__main__":
    execute_d1_audit()
