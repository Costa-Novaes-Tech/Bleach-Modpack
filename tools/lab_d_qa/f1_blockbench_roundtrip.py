import urllib.request
import json
import base64
import os
import time
import hashlib
import subprocess
import imageio_ffmpeg
from PIL import Image, ImageDraw, ImageFont
import io

DEST_DIR = r"Docs\poderes\qa\antigravity\d\rodada-20261110-0920-geckolib-forge\f1_blockbench_roundtrip"
LAB_DIR = r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261110_0920"
os.makedirs(DEST_DIR, exist_ok=True)
os.makedirs(os.path.join(DEST_DIR, "screenshots"), exist_ok=True)
os.makedirs(os.path.join(DEST_DIR, "videos"), exist_ok=True)
os.makedirs(LAB_DIR, exist_ok=True)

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

def run_f1():
    report = {
        "step": "F1 - Blockbench Real Round-Trip",
        "sample": "ag_d_combatant_longsword_v2_fixed.bbmodel",
        "timestamp": "2026-11-10T09:42:00-03:00",
        "metrics": {},
        "roundtrip_verified": False,
        "files": {}
    }

    print("[F1] Step 1: Loading primary sample into Blockbench...")
    src_model = os.path.join(LAB_DIR, "ag_d_combatant_longsword_v2_fixed.bbmodel")
    res_load = call_bb("load_project", {"path": src_model.replace("\\", "/")})
    assert res_load.get("ok"), f"Failed to load: {res_load}"
    report["metrics"]["initial_load"] = res_load.get("result")
    print("  Loaded:", res_load.get("result", {}).get("name"))

    print("[F1] Step 2: Auditing timeline, textures, pivots & rig...")
    res_anims = call_bb("list_animations")
    report["metrics"]["animations_count"] = len(res_anims.get("result", []))
    report["metrics"]["animations"] = [a.get("name") for a in res_anims.get("result", [])]

    res_tex = call_bb("list_textures")
    report["metrics"]["textures"] = res_tex.get("result", [])

    res_model = call_bb("check_model")
    report["metrics"]["check_model_initial"] = res_model.get("result")

    res_rig = call_bb("check_rig")
    report["metrics"]["check_rig_initial"] = res_rig.get("result")

    print("[F1] Step 3: Exporting project through GeckoLib format codec...")
    export_path = os.path.join(LAB_DIR, "ag_roundtrip_longsword_exported.geo.json")
    res_exp = call_bb("export_project", {"path": export_path.replace("\\", "/")})
    assert res_exp.get("ok"), f"Failed export: {res_exp}"
    print("  Exported to:", export_path)

    # Copy export to DEST_DIR
    local_export = os.path.join(DEST_DIR, "ag_roundtrip_longsword_exported.geo.json")
    with open(export_path, "rb") as sf, open(local_export, "wb") as df:
        df.write(sf.read())
    report["files"]["exported_geo_json"] = {
        "path": local_export.replace("\\", "/"),
        "size": os.path.getsize(local_export),
        "sha256": sha256(local_export)
    }

    print("[F1] Step 4: Reopening / importing exported file into Blockbench...")
    res_reopen = call_bb("load_project", {"path": export_path.replace("\\", "/")})
    assert res_reopen.get("ok"), f"Failed to reopen export: {res_reopen}"
    report["metrics"]["reopened_project"] = res_reopen.get("result")
    print("  Reopened:", res_reopen.get("result", {}).get("name"))

    print("[F1] Step 5: Checking linter on reopened export...")
    res_model_reopened = call_bb("check_model")
    res_rig_reopened = call_bb("check_rig")
    report["metrics"]["check_model_reopened"] = res_model_reopened.get("result")
    report["metrics"]["check_rig_reopened"] = res_rig_reopened.get("result")
    assert res_model_reopened.get("result", {}).get("issue_count") == 0, "Model issues found in reopened export!"
    assert res_rig_reopened.get("result", {}).get("issue_count") == 0, "Rig issues found in reopened export!"

    print("[F1] Step 6: Saving reloaded project as .bbmodel...")
    save_path = os.path.join(LAB_DIR, "ag_roundtrip_longsword_reloaded.bbmodel")
    res_save = call_bb("save_project", {"path": save_path.replace("\\", "/")})
    assert res_save.get("ok"), f"Failed save: {res_save}"
    local_saved = os.path.join(DEST_DIR, "ag_roundtrip_longsword_reloaded.bbmodel")
    with open(save_path, "rb") as sf, open(local_saved, "wb") as df:
        df.write(sf.read())
    report["files"]["saved_bbmodel"] = {
        "path": local_saved.replace("\\", "/"),
        "size": os.path.getsize(local_saved),
        "sha256": sha256(local_saved)
    }
    report["roundtrip_verified"] = True

    print("[F1] Step 7: Capturing continuous animation frames across 3 angles...")
    anim_name = "animation.combatant.loco_slash_guard_v2_fixed"
    # Sample times from 0.0 to 3.2 at dt = 0.1s (33 frames)
    times = [round(i * 0.1, 2) for i in range(33)]
    views = ["front", "left", "front_right"]

    res_preview = call_bb("preview_animation", {
        "animation": anim_name,
        "times": times,
        "views": views
    })
    shots = res_preview.get("result", {}).get("shots", [])
    print(f"  Received {len(shots)} shots from Blockbench renderer.")

    # Group shots by time
    shots_by_time = {}
    for s in shots:
        t = round(float(s["time"]), 2)
        v = s["view"]
        if t not in shots_by_time:
            shots_by_time[t] = {}
        data_b64 = s["data_url"].split(",", 1)[1]
        img_bytes = base64.b64decode(data_b64)
        shots_by_time[t][v] = Image.open(io.BytesIO(img_bytes)).convert("RGB")

    # Generate composite 3-angle contact frames
    frame_paths = []
    frames_dir = os.path.join(DEST_DIR, "screenshots", "anim_frames")
    os.makedirs(frames_dir, exist_ok=True)

    sorted_times = sorted(shots_by_time.keys())
    for idx, t in enumerate(sorted_times):
        v_dict = shots_by_time[t]
        img_front = v_dict.get("front")
        img_left = v_dict.get("left")
        img_right = v_dict.get("front_right")

        # Assume 400x400 per angle, composite is 1200x440 with header
        w, h = img_front.size
        comp = Image.new("RGB", (w * 3, h + 40), (28, 30, 38))
        draw = ImageDraw.Draw(comp)
        draw.text((15, 12), f"Longsword v2 Fixed | t={t:.2f}s / 3.20s | Angles: Front (Face), Left (Profile), Front-Right (3/4)", fill=(240, 240, 240))

        comp.paste(img_front, (0, 40))
        comp.paste(img_left, (w, 40))
        comp.paste(img_right, (w * 2, 40))

        fpath = os.path.join(frames_dir, f"frame_{idx:03d}.png")
        comp.save(fpath)
        frame_paths.append(fpath)

    print(f"  Created {len(frame_paths)} composite frames.")

    print("[F1] Step 8: Encoding continuous 20 FPS MP4 video with FFmpeg...")
    video_out = os.path.join(DEST_DIR, "videos", "ag_longsword_v2_fixed_3angles_20fps.mp4")
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
    
    cmd = [
        ffmpeg_exe, "-nostdin", "-hide_banner", "-loglevel", "error",
        "-r", "20",
        "-i", os.path.join(frames_dir, "frame_%03d.png"),
        "-c:v", "libx264",
        "-pix_fmt", "yuv420p",
        "-y", video_out
    ]
    subprocess.run(cmd, check=True)
    assert os.path.exists(video_out) and os.path.getsize(video_out) > 0, "Video generation failed!"
    print(f"  Video encoded: {video_out} ({os.path.getsize(video_out)} bytes)")

    report["files"]["continuous_video_mp4"] = {
        "path": video_out.replace("\\", "/"),
        "size": os.path.getsize(video_out),
        "sha256": sha256(video_out),
        "fps": 20,
        "frames_count": len(frame_paths),
        "duration_sec": round(len(frame_paths) / 20.0, 2)
    }

    report_path = os.path.join(DEST_DIR, "f1_roundtrip_report.json")
    with open(report_path, "w", encoding="utf-8") as f:
        json.dump(report, f, indent=2)
    print("F1 round-trip complete. Report saved to:", report_path)

if __name__ == "__main__":
    run_f1()
