import os
import sys
import subprocess
from pathlib import Path
from PIL import Image, ImageDraw, ImageFont
import imageio_ffmpeg

def main():
    root = Path(__file__).resolve().parents[6]
    qa_dir = root / "Docs" / "poderes" / "qa" / "antigravity" / "quincy-kit-qa"
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()

    print(f"Using FFmpeg: {ffmpeg_exe}")
    print(f"Processing in: {qa_dir}")

    # 1. Encode continuous videos
    videos = [
        ("quincy_continuous_profile.mp4", "continuous-profile-%02d.png"),
        ("quincy_continuous_front.mp4", "continuous-front-%02d.png")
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

    # 2. Generate Release Window Strips (1x9)
    # Strip A: Full Profile (t0..t8)
    strips = [
        ("quincy_release_window_profile_strip.png", "release-full-profile-t%d.png", "QUINCY RELEASE WINDOW 0-8 TICKS (FULL VFX PROFILE)"),
        ("quincy_release_window_front_strip.png", "release-front-t%d.png", "QUINCY RELEASE WINDOW 0-8 TICKS (REDUCED VFX FRONT)")
    ]

    thumb_w, thumb_h = 240, 135
    cols = 9
    pad = 8
    header_h = 60
    footer_h = 35
    cell_h = thumb_h + 30

    total_w = cols * thumb_w + (cols + 1) * pad
    total_h = header_h + cell_h + pad + footer_h

    # Parse telemetry for annotations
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

    for strip_name, pattern, title in strips:
        sheet = Image.new("RGB", (total_w, total_h), (12, 18, 28))
        draw = ImageDraw.Draw(sheet)

        # Header
        draw.rectangle([0, 0, total_w, header_h], fill=(8, 12, 20))
        draw.text((pad + 10, 12), title, fill=(200, 240, 255))
        draw.text((pad + 10, 36), "Analysis: Release at t=0 (reset pull) -> Entity packet in flight -> Arrow arrives t=2..3 (in-flight entity active)", fill=(130, 175, 210))

        shot_key = "full-profile" if "profile" in strip_name else "front"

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

        # Footer
        draw.rectangle([0, total_h - footer_h, total_w, total_h], fill=(8, 12, 20))
        draw.text((pad + 10, total_h - 24), "Forge 1.20.1 Client Automated QA | BleachMod | codex/quincy-vollstandig-refino-v11", fill=(100, 140, 170))

        strip_path = qa_dir / strip_name
        sheet.save(strip_path)
        print(f"Created strip: {strip_path.name}")

if __name__ == "__main__":
    main()
