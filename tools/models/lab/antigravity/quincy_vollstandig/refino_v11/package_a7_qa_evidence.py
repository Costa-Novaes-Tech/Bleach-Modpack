import os
import sys
import json
import hashlib
import argparse
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont, ImageSequence

def sha256_file(p: Path) -> str:
    h = hashlib.sha256()
    with open(p, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()

def main():
    parser = argparse.ArgumentParser(description="Package Quincy Vollständig Phase A7 QA Evidence")
    parser.add_argument("--dir", type=str, default=None, help="Target QA directory to package")
    args = parser.parse_args()

    root = Path(__file__).resolve().parents[6]
    if args.dir:
        qa_dir = Path(args.dir).resolve()
    else:
        qa_dir = root / "Docs" / "poderes" / "qa" / "antigravity" / "quincy-a7-qa"

    print(f"Packaging Quincy Phase A7 QA evidence in {qa_dir}...")

    mandatory_artifacts = [
        # Part 1: Base Bow
        "a7-base-pose-cancel.png",
        "a7-base-draw-tension.png",
        "a7-base-draw-full.png",
        "a7-base-soltura.png",
        "a7-base-flight.png",
        "a7-vollstandig-active-committed.png",

        # Part 2: Pass 1 Reduced Profile & Front
        "a7-p1-reduced-pose1-guarda-profile.png",
        "a7-p1-reduced-pose2-saque-profile.png",
        "a7-p1-reduced-pose3-mira-profile.png",
        "a7-p1-reduced-pose4-soltura-profile.png",
        "a7-p1-reduced-pose5-retorno-profile.png",
        "a7-p1-reduced-pose1-guarda-front.png",
        "a7-p1-reduced-pose2-saque-front.png",
        "a7-p1-reduced-pose3-mira-front.png",
        "a7-p1-reduced-pose4-soltura-front.png",
        "a7-p1-reduced-pose5-retorno-front.png",

        # Part 3: Pass 2 Full Profile (Target) & Front (Consecutive)
        "a7-p2-full-pose1-guarda-profile.png",
        "a7-p2-full-pose2-saque-profile.png",
        "a7-p2-full-pose3-mira-profile.png",
        "a7-p2-full-pose4-soltura-profile.png",
        "a7-p2-full-pose5-retorno-profile.png",
        "a7-p2-full-pose1-guarda-front.png",
        "a7-p2-full-pose2-saque-front.png",
        "a7-p2-full-pose3-mira-front.png",
        "a7-p2-full-pose4-soltura-front.png",
        "a7-p2-full-pose5-retorno-front.png",
        "a7-vollstandig-post-recoil-front.png",

        # Continuous Videos & Strips
        "quincy_a7_continuous_profile.mp4",
        "quincy_a7_continuous_front.mp4",
        "quincy_a7_base_release_window_strip.png",
        "quincy_a7_profile_release_window_strip.png",
        "quincy_a7_front_release_window_strip.png",
        "quincy_a7_full_profile_release_window_strip.png",
        "quincy_a7_full_front_release_window_strip.png",
        "quincy_a7_contact_sheet.png",

        # Telemetry & Results
        "release_window_telemetry.txt",
        "results.txt",
    ]

    missing = [f for f in mandatory_artifacts if not (qa_dir / f).exists()]
    if missing:
        print(f"ERROR: Mandatory Phase A7 QA artifacts missing in {qa_dir} ({len(missing)} missing):")
        for m in missing:
            print(f"  - {m}")
        sys.exit(1)

    # Build animated GIFs for each pass & perspective
    gif_sequences = [
        ("quincy_a7_action_reduced_profile", [
            "a7-p1-reduced-pose1-guarda-profile.png",
            "a7-p1-reduced-pose2-saque-profile.png",
            "a7-p1-reduced-pose3-mira-profile.png",
            "a7-p1-reduced-pose4-soltura-profile.png",
            "a7-p1-reduced-pose5-retorno-profile.png"
        ], 240),
        ("quincy_a7_action_reduced_front", [
            "a7-p1-reduced-pose1-guarda-front.png",
            "a7-p1-reduced-pose2-saque-front.png",
            "a7-p1-reduced-pose3-mira-front.png",
            "a7-p1-reduced-pose4-soltura-front.png",
            "a7-p1-reduced-pose5-retorno-front.png"
        ], 240),
        ("quincy_a7_action_full_profile", [
            "a7-p2-full-pose1-guarda-profile.png",
            "a7-p2-full-pose2-saque-profile.png",
            "a7-p2-full-pose3-mira-profile.png",
            "a7-p2-full-pose4-soltura-profile.png",
            "a7-p2-full-pose5-retorno-profile.png"
        ], 240),
        ("quincy_a7_action_full_front", [
            "a7-p2-full-pose1-guarda-front.png",
            "a7-p2-full-pose2-saque-front.png",
            "a7-p2-full-pose3-mira-front.png",
            "a7-p2-full-pose4-soltura-front.png",
            "a7-p2-full-pose5-retorno-front.png"
        ], 240),
    ]

    for name, frames, dur in gif_sequences:
        imgs = [Image.open(qa_dir / f).convert("RGB") for f in frames]
        gif_path = qa_dir / f"{name}.gif"
        imgs[0].save(gif_path, save_all=True, append_images=imgs[1:], duration=dur, loop=0)
        encoded_frames = [f.copy() for f in ImageSequence.Iterator(Image.open(gif_path))]
        durations = [f.info.get("duration", dur) for f in encoded_frames]
        print(f"Created {gif_path.name}: {len(frames)} input frames -> {len(encoded_frames)} encoded frames, durations={durations}")

    # Generate QA manifest.json
    qa_manifest = {}
    for f in sorted(qa_dir.iterdir()):
        if f.is_file() and f.name != "manifest.json":
            qa_manifest[f.name] = {
                "bytes": f.stat().st_size,
                "sha256": sha256_file(f)
            }
    with open(qa_dir / "manifest.json", "w", encoding="utf-8") as out_f:
        json.dump(qa_manifest, out_f, indent=2)
    print(f"Created {qa_dir / 'manifest.json'} ({len(qa_manifest)} entries)")

if __name__ == "__main__":
    main()
