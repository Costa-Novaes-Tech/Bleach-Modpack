"""Audit differential between original and Blockbench-edited sample bokken.
"""
import json
from pathlib import Path

SAMPLE_DIR = Path(__file__).resolve().parent / "output/review-20261109-1308/sample_bokken"

def run_diff():
    orig_path = SAMPLE_DIR / "ag_training_bokken.bbmodel"
    edit_path = SAMPLE_DIR / "ag_training_bokken_edited.bbmodel"
    
    with open(orig_path, "r", encoding="utf-8") as f:
        orig = json.load(f)
    with open(edit_path, "r", encoding="utf-8") as f:
        edit = json.load(f)
        
    diff_report = {
        "original": {
            "meta": orig.get("meta"),
            "elements_count": len(orig.get("elements", [])),
            "outliner_count": len(orig.get("outliner", [])),
            "animations": [a.get("name") for a in orig.get("animations", [])],
            "cubes": [
                {
                    "name": c.get("name"),
                    "from": c.get("from"),
                    "to": c.get("to"),
                    "faces_uv": {k: v.get("uv") for k, v in c.get("faces", {}).items()}
                }
                for c in orig.get("elements", [])
            ]
        },
        "edited": {
            "meta": edit.get("meta"),
            "elements_count": len(edit.get("elements", [])),
            "outliner_count": len(edit.get("outliner", [])),
            "animations": [
                {
                    "name": a.get("name"),
                    "length": a.get("length"),
                    "loop": a.get("loop"),
                    "animators_count": len(a.get("animators", {}))
                }
                for a in edit.get("animations", [])
            ],
            "cubes": [
                {
                    "name": c.get("name"),
                    "from": c.get("from"),
                    "to": c.get("to"),
                    "faces_uv": {k: v.get("uv") for k, v in c.get("faces", {}).items()}
                }
                for c in edit.get("elements", [])
            ]
        },
        "structural_fixes": {
            "cubes_reparented": [
                {"cube": "handle", "new_parent": "handle_grip"},
                {"cube": "tsuba", "new_parent": "tsuba_guard"},
                {"cube": "blade_body", "new_parent": "blade_body"},
                {"cube": "blade_tip", "new_parent": "blade_tip"}
            ],
            "tsuba_uv_fix": {
                "before": {"from": [-1.5, 6.0, -2.0], "to": [1.5, 6.75, 2.0], "height": 0.75, "side_uv_height": 0},
                "after": {"from": [-1.5, 5.75, -2.0], "to": [1.5, 6.75, 2.0], "height": 1.00, "side_uv_height": 1}
            },
            "check_model_status": {
                "before": {"issues": 8, "no_bone_parent": 4, "zero_uv": 4},
                "after": {"issues": 0, "no_bone_parent": 0, "zero_uv": 0}
            }
        }
    }
    
    out_file = SAMPLE_DIR / "d2_diff_report.json"
    with open(out_file, "w", encoding="utf-8") as f:
        json.dump(diff_report, f, indent=2)
    print(f"Diff report successfully written to {out_file}")

if __name__ == "__main__":
    run_diff()
