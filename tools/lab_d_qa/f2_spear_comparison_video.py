import urllib.request
import json
import base64
import os
import hashlib
import subprocess
import imageio_ffmpeg
from PIL import Image, ImageDraw
import io

DEST_DIR = r"Docs\poderes\qa\antigravity\d\rodada-20261110-0920-geckolib-forge\f3_transfer_exercise"
LAB_DIR = r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261110_0920"

def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()

def call_bb(action, params=None):
    if params is None:
        params = {}
    req = urllib.request.Request(
        "http://127.0.0.1:8787/command",
        data=json.dumps({"action": action, "params": params}).encode(),
        headers={"Content-Type": "application/json"}
    )
    with urllib.request.urlopen(req, timeout=45) as resp:
        return json.load(resp)

def make_comparison():
    print("[Comparison] Step 1: Loading spear model into Blockbench...")
    src_spear = os.path.join(LAB_DIR, "ag_d_combatant_spear_v2_fixed.bbmodel")
    call_bb("load_project", {"path": src_spear.replace("\\", "/")})

    times = [round(i * 0.1, 2) for i in range(32)]
    # Use front_right view for both to show profile and hands clearly
    print("[Comparison] Step 2: Sampling shots for flawed baseline...")
    res_flawed = call_bb("preview_animation", {
        "animation": "animation.combatant.spear_lunge_v1_flawed",
        "times": times,
        "views": ["front_right"]
    })
    shots_flawed = {round(float(s["time"]), 2): Image.open(io.BytesIO(base64.b64decode(s["data_url"].split(",", 1)[1]))).convert("RGB")
                    for s in res_flawed.get("result", {}).get("shots", [])}

    print("[Comparison] Step 3: Sampling shots for fixed correction...")
    res_fixed = call_bb("preview_animation", {
        "animation": "animation.combatant.spear_lunge_v2_fixed",
        "times": times,
        "views": ["front_right"]
    })
    shots_fixed = {round(float(s["time"]), 2): Image.open(io.BytesIO(base64.b64decode(s["data_url"].split(",", 1)[1]))).convert("RGB")
                   for s in res_fixed.get("result", {}).get("shots", [])}

    comp_dir = os.path.join(DEST_DIR, "screenshots", "spear_comparison_frames")
    os.makedirs(comp_dir, exist_ok=True)

    frame_paths = []
    for idx, t in enumerate(times):
        img_flawed = shots_flawed.get(t)
        img_fixed = shots_fixed.get(t)
        if not img_flawed or not img_fixed:
            continue
        w, h = img_flawed.size
        comp = Image.new("RGB", (w * 2, h + 50), (24, 26, 32))
        draw = ImageDraw.Draw(comp)
        draw.text((15, 15), f"BASELINE: Spear v1 Flawed (Hand detached, clipping)", fill=(255, 120, 120))
        draw.text((w + 15, 15), f"CORRECTION: Spear v2 Fixed (Synchronized grip, anchored foot)", fill=(120, 255, 150))
        draw.text((w - 50, 32), f"t={t:.2f}s", fill=(200, 200, 200))

        comp.paste(img_flawed, (0, 50))
        comp.paste(img_fixed, (w, 50))

        fpath = os.path.join(comp_dir, f"frame_{idx:03d}.png")
        comp.save(fpath)
        frame_paths.append(fpath)

    print(f"  Created {len(frame_paths)} side-by-side frames.")
    video_out = os.path.join(DEST_DIR, "videos", "ag_spear_baseline_vs_fixed_comparison_20fps.mp4")
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
    cmd = [
        ffmpeg_exe, "-nostdin", "-hide_banner", "-loglevel", "error",
        "-r", "20",
        "-i", os.path.join(comp_dir, "frame_%03d.png"),
        "-c:v", "libx264",
        "-pix_fmt", "yuv420p",
        "-y", video_out
    ]
    subprocess.run(cmd, check=True)
    print(f"  Comparison video encoded: {video_out} ({os.path.getsize(video_out)} bytes)")

    meta = {
        "video_path": video_out.replace("\\", "/"),
        "size_bytes": os.path.getsize(video_out),
        "sha256": sha256(video_out),
        "fps": 20,
        "frames_count": len(frame_paths),
        "duration_seconds": round(len(frame_paths) / 20.0, 2)
    }
    with open(os.path.join(DEST_DIR, "spear_comparison_meta.json"), "w", encoding="utf-8") as f:
        json.dump(meta, f, indent=2)
    print("Comparison video complete.")

if __name__ == "__main__":
    make_comparison()
