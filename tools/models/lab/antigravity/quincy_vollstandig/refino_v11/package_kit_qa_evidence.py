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
    parser = argparse.ArgumentParser(description="Package Quincy Vollständig Kit Arrow QA Evidence")
    parser.add_argument("--dir", type=str, default=None, help="Target QA directory to package")
    parser.add_argument("--skip-manifests", action="store_true", help="Skip updating project media manifests")
    args = parser.parse_args()

    root = Path(__file__).resolve().parents[6]
    if args.dir:
        qa_dir = Path(args.dir).resolve()
    else:
        qa_dir = root / "Docs" / "poderes" / "qa" / "antigravity" / "quincy-kit-qa"
    media_dir = root / "Docs" / "poderes" / "media" / "antigravity-quincy-v11"

    print(f"Packaging Quincy Kit Arrow QA evidence in {qa_dir}...")

    # Canonical list of mandatory frames for the 5 poses across 2 views and 2 passes
    mandatory_frames = [
        "pass1-reduced-pose1-guarda-profile.png",
        "pass1-reduced-pose2-saque-profile.png",
        "pass1-reduced-pose3-mira-profile.png",
        "pass1-reduced-pose4-soltura-profile.png",
        "pass1-reduced-pose5-retorno-profile.png",

        "pass1-reduced-pose1-guarda-front.png",
        "pass1-reduced-pose2-saque-front.png",
        "pass1-reduced-pose3-mira-front.png",
        "pass1-reduced-pose4-soltura-front.png",
        "pass1-reduced-pose5-retorno-front.png",

        "pass2-full-pose1-guarda-profile.png",
        "pass2-full-pose2-saque-profile.png",
        "pass2-full-pose3-mira-profile.png",
        "pass2-full-pose4-soltura-profile.png",
        "pass2-full-pose5-retorno-profile.png",

        "pass2-full-pose1-guarda-front.png",
        "pass2-full-pose2-saque-front.png",
        "pass2-full-pose3-mira-front.png",
        "pass2-full-pose4-soltura-front.png",
        "pass2-full-pose5-retorno-front.png",

        # Continuous videos, release window strips and telemetry (Audit 09/11 / Phase A1 & A5)
        "quincy_continuous_profile.mp4",
        "quincy_continuous_front.mp4",
        "quincy_release_window_profile_strip.png",
        "quincy_release_window_front_strip.png",
        "release_window_telemetry.txt",
    ]

    missing = [f for f in mandatory_frames if not (qa_dir / f).exists()]
    if missing:
        print(f"ERROR: Mandatory Kit QA frames missing in {qa_dir} ({len(missing)} missing):")
        for m in missing:
            print(f"  - {m}")
        sys.exit(1)

    # Build animated GIFs for each pass & perspective (5 poses: guarda -> saque -> mira -> soltura -> retorno)
    gif_sequences = [
        ("quincy_arrow_action_reduced_profile", [
            "pass1-reduced-pose1-guarda-profile.png",
            "pass1-reduced-pose2-saque-profile.png",
            "pass1-reduced-pose3-mira-profile.png",
            "pass1-reduced-pose4-soltura-profile.png",
            "pass1-reduced-pose5-retorno-profile.png"
        ], 240),
        ("quincy_arrow_action_reduced_front", [
            "pass1-reduced-pose1-guarda-front.png",
            "pass1-reduced-pose2-saque-front.png",
            "pass1-reduced-pose3-mira-front.png",
            "pass1-reduced-pose4-soltura-front.png",
            "pass1-reduced-pose5-retorno-front.png"
        ], 240),
        ("quincy_arrow_action_full_profile", [
            "pass2-full-pose1-guarda-profile.png",
            "pass2-full-pose2-saque-profile.png",
            "pass2-full-pose3-mira-profile.png",
            "pass2-full-pose4-soltura-profile.png",
            "pass2-full-pose5-retorno-profile.png"
        ], 240),
        ("quincy_arrow_action_full_front", [
            "pass2-full-pose1-guarda-front.png",
            "pass2-full-pose2-saque-front.png",
            "pass2-full-pose3-mira-front.png",
            "pass2-full-pose4-soltura-front.png",
            "pass2-full-pose5-retorno-front.png"
        ], 240),
    ]

    for name, frames, dur in gif_sequences:
        imgs = [Image.open(qa_dir / f).convert("RGB") for f in frames]
        gif_path = qa_dir / f"{name}.gif"
        imgs[0].save(gif_path, save_all=True, append_images=imgs[1:], duration=dur, loop=0)

        # Inspect resulting GIF to verify actual encoded frames and per-frame durations
        encoded_frames = [f.copy() for f in ImageSequence.Iterator(Image.open(gif_path))]
        durations = [f.info.get("duration", dur) for f in encoded_frames]
        print(f"Created {gif_path.name}: {len(frames)} input frames -> {len(encoded_frames)} encoded frames, durations={durations}")

    # 5x4 Primary Composite Contact Sheet:
    # Columns (5): Guarda (1) | Saque (2) | Mira (3) | Soltura (4) | Retorno (5)
    # Rows (4):
    #   Row 1: Pass 1 Reduced VFX - Lateral Side Profile (+X)
    #   Row 2: Pass 1 Reduced VFX - Front View (+Z)
    #   Row 3: Pass 2 Full VFX - Lateral Side Profile (+X)
    #   Row 4: Pass 2 Full VFX - Front View (+Z)
    matrix_cells = [
        # Row 1: Pass 1 Profile
        ("P1.1 Guarda (Profile)", qa_dir / "pass1-reduced-pose1-guarda-profile.png"),
        ("P1.2 Saque (Profile)", qa_dir / "pass1-reduced-pose2-saque-profile.png"),
        ("P1.3 Mira (Profile)", qa_dir / "pass1-reduced-pose3-mira-profile.png"),
        ("P1.4 Soltura (Profile)", qa_dir / "pass1-reduced-pose4-soltura-profile.png"),
        ("P1.5 Retorno (Profile)", qa_dir / "pass1-reduced-pose5-retorno-profile.png"),

        # Row 2: Pass 1 Front
        ("P1.1 Guarda (Front)", qa_dir / "pass1-reduced-pose1-guarda-front.png"),
        ("P1.2 Saque (Front)", qa_dir / "pass1-reduced-pose2-saque-front.png"),
        ("P1.3 Mira (Front)", qa_dir / "pass1-reduced-pose3-mira-front.png"),
        ("P1.4 Soltura (Front)", qa_dir / "pass1-reduced-pose4-soltura-front.png"),
        ("P1.5 Retorno (Front)", qa_dir / "pass1-reduced-pose5-retorno-front.png"),

        # Row 3: Pass 2 Profile
        ("P2.1 Guarda Full (Profile)", qa_dir / "pass2-full-pose1-guarda-profile.png"),
        ("P2.2 Saque Full (Profile)", qa_dir / "pass2-full-pose2-saque-profile.png"),
        ("P2.3 Mira Full (Profile)", qa_dir / "pass2-full-pose3-mira-profile.png"),
        ("P2.4 Soltura Full (Profile)", qa_dir / "pass2-full-pose4-soltura-profile.png"),
        ("P2.5 Retorno Full (Profile)", qa_dir / "pass2-full-pose5-retorno-profile.png"),

        # Row 4: Pass 2 Front
        ("P2.1 Guarda Full (Front)", qa_dir / "pass2-full-pose1-guarda-front.png"),
        ("P2.2 Saque Full (Front)", qa_dir / "pass2-full-pose2-saque-front.png"),
        ("P2.3 Mira Full (Front)", qa_dir / "pass2-full-pose3-mira-front.png"),
        ("P2.4 Soltura Full (Front)", qa_dir / "pass2-full-pose4-soltura-front.png"),
        ("P2.5 Retorno Full (Front)", qa_dir / "pass2-full-pose5-retorno-front.png"),
    ]

    thumb_w, thumb_h = 384, 216
    cols, rows = 5, 4
    header_h = 80
    footer_h = 40
    pad = 10

    total_w = cols * thumb_w + (cols + 1) * pad
    total_h = header_h + rows * (thumb_h + 24) + (rows + 1) * pad + footer_h

    sheet = Image.new("RGB", (total_w, total_h), (10, 16, 26))
    draw = ImageDraw.Draw(sheet)

    # Header
    draw.rectangle([0, 0, total_w, header_h], fill=(6, 10, 18))
    draw.text((pad + 10, 14), "QUINCY VOLLSTANDIG KIT ARROW QA - 5-POSE MATRIX (PASS 1 REDUCED & PASS 2 FULL VFX)", fill=(200, 240, 255))
    draw.text((pad + 10, 42), "5 Poses: Guarda (Idle Carry) -> Saque (Inception) -> Mira (Full Draw) -> Soltura (Loose) -> Retorno (Recovery) | Forge 1.20.1", fill=(130, 175, 210))

    for idx, (label, img_path) in enumerate(matrix_cells):
        r = idx // cols
        c = idx % cols
        x = pad + c * (thumb_w + pad)
        y = header_h + pad + r * (thumb_h + 24 + pad)

        im = Image.open(img_path).resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
        sheet.paste(im, (x, y))

        draw.rectangle([x, y + thumb_h, x + thumb_w, y + thumb_h + 22], fill=(16, 24, 38))
        draw.text((x + 6, y + thumb_h + 4), f"{label} [Sampled Capture]", fill=(215, 245, 255))

    # Footer
    draw.rectangle([0, total_h - footer_h, total_w, total_h], fill=(6, 10, 18))
    draw.text((pad + 10, total_h - 26), "Automated Client Testbench: QuincyVollstandigQaSequence | BleachMod Forge 1.20.1 | Branch: codex/quincy-vollstandig-refino-v11", fill=(110, 150, 180))

    contact_path = qa_dir / "quincy_kit_arrow_qa_contact_sheet.png"
    sheet.save(contact_path)
    print(f"Created kit contact sheet: {contact_path.name}")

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

    # Mirror to media_dir if exists
    if not args.skip_manifests and media_dir.exists():
        media_manifest = {}
        for f in sorted(media_dir.iterdir()):
            if f.is_file() and f.name != "manifest.json":
                media_manifest[f.name] = {
                    "bytes": f.stat().st_size,
                    "sha256": sha256_file(f)
                }
        with open(media_dir / "manifest.json", "w", encoding="utf-8") as out_f:
            json.dump(media_manifest, out_f, indent=2)

if __name__ == "__main__":
    main()
