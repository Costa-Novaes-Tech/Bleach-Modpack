import os
import sys
import argparse
import subprocess
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import imageio_ffmpeg

def main():
    parser = argparse.ArgumentParser(description="Generate Phase A7 Media Artifacts")
    parser.add_argument("--dir", type=str, default=None, help="Target QA directory to process")
    args = parser.parse_args()

    root = Path(__file__).resolve().parents[6]
    if args.dir:
        qa_dir = Path(args.dir).resolve()
    else:
        qa_dir = root / "Docs" / "poderes" / "qa" / "antigravity" / "quincy-a7-qa"
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()

    print(f"Using FFmpeg: {ffmpeg_exe}")
    print(f"Processing in: {qa_dir}")

    if not qa_dir.exists():
        print(f"ERROR: {qa_dir} does not exist!")
        sys.exit(1)

    # 1. Encode continuous videos
    videos = [
        ("quincy_a7_continuous_profile.mp4", "a7-continuous-profile-%02d.png"),
        ("quincy_a7_continuous_front.mp4", "a7-continuous-front-%02d.png")
    ]

    for out_name, in_pattern in videos:
        out_path = qa_dir / out_name
        cmd = [
            ffmpeg_exe,
            "-y",
            "-framerate", "20",
            "-i", str(qa_dir / in_pattern),
            "-c:v", "libx264",
            "-pix_fmt", "yuv420p",
            "-vf", "scale=trunc(iw/2)*2:trunc(ih/2)*2",
            str(out_path)
        ]
        print(f"Generating video {out_name}...")
        res = subprocess.run(cmd, capture_output=True, text=True)
        if res.returncode != 0:
            print(f"FFmpeg error for {out_name}: {res.stderr}")
            sys.exit(1)
        print(f"Successfully created {out_path.name} ({out_path.stat().st_size} bytes)")

    # 2. Parse telemetry for annotations
    telem_file = qa_dir / "release_window_telemetry.txt"
    telemetry = {}
    if telem_file.exists():
        for line in telem_file.read_text(encoding="utf-8").splitlines():
            line = line.strip()
            if not line:
                continue
            parts = dict(kv.split("=", 1) for kv in line.split(" ") if "=" in kv)
            shot = parts.get("shot", "")
            rel_tick = parts.get("relTick", "")
            if shot and rel_tick:
                telemetry[(shot, int(rel_tick))] = parts

    # 3. Generate Release Window Strips (1x9)
    strips = [
        ("quincy_a7_base_release_window_strip.png", "release-base-t%d.png", "base", "QUINCY BASE BOW RELEASE WINDOW (VOLLSTANDIG OFF: 1 ARROW, V=3.0F)"),
        ("quincy_a7_profile_release_window_strip.png", "release-profile-t%d.png", "profile", "QUINCY VOLLSTANDIG RELEASE WINDOW (REDUCED VFX PROFILE: CLOSE CAMERA)"),
        ("quincy_a7_front_release_window_strip.png", "release-front-t%d.png", "front", "QUINCY VOLLSTANDIG RELEASE WINDOW (REDUCED VFX FRONT: CLOSE CAMERA)"),
        ("quincy_a7_full_profile_release_window_strip.png", "release-full-profile-t%d.png", "full-profile", "QUINCY VOLLSTANDIG RELEASE WINDOW (FULL VFX PROFILE WITH TARGET: 5 ARROWS, V=3.6F)"),
        ("quincy_a7_full_front_release_window_strip.png", "release-full-front-t%d.png", "full-front", "QUINCY VOLLSTANDIG RELEASE WINDOW (FULL VFX FRONT CONSECUTIVE: RAPID SECOND SHOT)")
    ]

    thumb_w, thumb_h = 240, 135
    cols = 9
    pad = 8
    header_h = 60
    footer_h = 35
    cell_h = thumb_h + 30

    total_w = cols * thumb_w + (cols + 1) * pad
    total_h = header_h + cell_h + pad + footer_h

    for strip_name, pattern, shot_key, title in strips:
        sheet = Image.new("RGB", (total_w, total_h), (12, 18, 28))
        draw = ImageDraw.Draw(sheet)

        draw.rectangle([0, 0, total_w, header_h], fill=(8, 12, 20))
        draw.text((pad + 10, 12), title, fill=(200, 240, 255))
        draw.text((pad + 10, 36), "Analysis: t=0 Release Input -> Visual Bridge at Nock -> Entity Packet Arrival -> Authoritative Flight", fill=(130, 175, 210))

        for t in range(9):
            img_file = qa_dir / (pattern % t)
            x = pad + t * (thumb_w + pad)
            y = header_h + pad

            if img_file.exists():
                im = Image.open(img_file).resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
                sheet.paste(im, (x, y))
            else:
                draw.rectangle([x, y, x + thumb_w, y + thumb_h], fill=(40, 20, 20))

            t_data = telemetry.get((shot_key, t), {})
            arr_id = t_data.get("arrowId", "-1")
            arr_cnt = t_data.get("newArrows", "0")
            dist = t_data.get("distToNock", "-1.0")

            status_color = (100, 230, 150) if arr_id != "-1" else (240, 160, 100)
            status_text = f"t+{t} [Arr:{arr_cnt} id:{arr_id}]"

            draw.rectangle([x, y + thumb_h, x + thumb_w, y + thumb_h + 26], fill=(18, 26, 40))
            draw.text((x + 4, y + thumb_h + 3), status_text, fill=status_color)
            if dist != "-1.000" and dist != "-1.0":
                draw.text((x + 4, y + thumb_h + 15), f"d={dist}m", fill=(170, 200, 230))
            else:
                draw.text((x + 4, y + thumb_h + 15), "in transit", fill=(160, 160, 160))

        draw.rectangle([0, total_h - footer_h, total_w, total_h], fill=(8, 12, 20))
        draw.text((pad + 10, total_h - 24), "Forge 1.20.1 Client Automated QA | BleachMod | codex/quincy-vollstandig-refino-v11", fill=(100, 140, 170))

        strip_path = qa_dir / strip_name
        sheet.save(strip_path)
        print(f"Created strip: {strip_path.name}")

    # 4. Generate Master 5x4 Contact Sheet
    matrix_cells = [
        # Row 1: Base Bow (Cancel, Tension, Full Draw, Soltura, Flight)
        ("Base 1: Cancel Draw (0 PE)", qa_dir / "a7-base-pose-cancel.png"),
        ("Base 2: Draw Tension (45 deg)", qa_dir / "a7-base-draw-tension.png"),
        ("Base 3: Full Aim (20t Charge)", qa_dir / "a7-base-draw-full.png"),
        ("Base 4: Soltura (v=3.0F)", qa_dir / "a7-base-soltura.png"),
        ("Base 5: Flight (1 Arrow)", qa_dir / "a7-base-flight.png"),

        # Row 2: Pass 1 Reduced Profile (Close-up)
        ("P1.1 Guarda Profile", qa_dir / "a7-p1-reduced-pose1-guarda-profile.png"),
        ("P1.2 Saque Profile", qa_dir / "a7-p1-reduced-pose2-saque-profile.png"),
        ("P1.3 Mira Profile (12t)", qa_dir / "a7-p1-reduced-pose3-mira-profile.png"),
        ("P1.4 Soltura Profile", qa_dir / "a7-p1-reduced-pose4-soltura-profile.png"),
        ("P1.5 Retorno Profile", qa_dir / "a7-p1-reduced-pose5-retorno-profile.png"),

        # Row 3: Pass 2 Full Profile with Target (Com Alvo)
        ("P2.1 Guarda Full Profile", qa_dir / "a7-p2-full-pose1-guarda-profile.png"),
        ("P2.2 Saque Full Profile", qa_dir / "a7-p2-full-pose2-saque-profile.png"),
        ("P2.3 Mira Full Profile", qa_dir / "a7-p2-full-pose3-mira-profile.png"),
        ("P2.4 Soltura Full Profile", qa_dir / "a7-p2-full-pose4-soltura-profile.png"),
        ("P2.5 Retorno Full (Target Hit)", qa_dir / "a7-p2-full-pose5-retorno-profile.png"),

        # Row 4: Pass 2 Full Front Consecutive Shot (Rapid Second Shot)
        ("P2.1 Guarda Full Front", qa_dir / "a7-p2-full-pose1-guarda-front.png"),
        ("P2.2 Saque Full Front", qa_dir / "a7-p2-full-pose2-saque-front.png"),
        ("P2.3 Mira Full Front", qa_dir / "a7-p2-full-pose3-mira-front.png"),
        ("P2.4 Soltura Full Front", qa_dir / "a7-p2-full-pose4-soltura-front.png"),
        ("P2.5 Retorno Full (5 Arrows)", qa_dir / "a7-p2-full-pose5-retorno-front.png"),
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

    draw.rectangle([0, 0, total_w, header_h], fill=(6, 10, 18))
    draw.text((pad + 10, 14), "QUINCY VOLLSTANDIG & BASE BOW A7 QA MATRIX (BASE BOW, REDUCED VFX & FULL VFX WITH TARGET)", fill=(200, 240, 255))
    draw.text((pad + 10, 42), "Row 1: Base Bow (Cancel & Full) | Row 2: Reduced Profile | Row 3: Full Profile (Com Alvo) | Row 4: Consecutive Front (5 Arrows)", fill=(130, 175, 210))

    for idx, (label, img_path) in enumerate(matrix_cells):
        r = idx // cols
        c = idx % cols
        x = pad + c * (thumb_w + pad)
        y = header_h + pad + r * (thumb_h + 24 + pad)

        if img_path.exists():
            im = Image.open(img_path).resize((thumb_w, thumb_h), Image.Resampling.LANCZOS)
            sheet.paste(im, (x, y))
        else:
            draw.rectangle([x, y, x + thumb_w, y + thumb_h], fill=(40, 20, 20))

        draw.rectangle([x, y + thumb_h, x + thumb_w, y + thumb_h + 22], fill=(16, 24, 38))
        draw.text((x + 6, y + thumb_h + 4), f"{label} [Sampled Capture]", fill=(215, 245, 255))

    draw.rectangle([0, total_h - footer_h, total_w, total_h], fill=(6, 10, 18))
    draw.text((pad + 10, total_h - 26), "Automated Client Testbench: QuincyVollstandigQaSequence | BleachMod Forge 1.20.1 | Branch: codex/quincy-vollstandig-refino-v11", fill=(110, 150, 180))

    contact_path = qa_dir / "quincy_a7_contact_sheet.png"
    sheet.save(contact_path)
    print(f"Created A7 master contact sheet: {contact_path.name}")

if __name__ == "__main__":
    main()
