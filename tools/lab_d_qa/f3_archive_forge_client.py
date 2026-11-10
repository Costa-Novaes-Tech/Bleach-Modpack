import os
import shutil
import hashlib
import json
import subprocess
import imageio_ffmpeg
from PIL import Image

RUN_DIR = r"run\hollow-qa\aerial"
DEST_DIR = r"Docs\poderes\qa\antigravity\d\rodada-20261110-0920-geckolib-forge\f2_geckolib_forge_runtime"

def sha256(path):
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()

def archive():
    logs_dest = os.path.join(DEST_DIR, "logs")
    screens_dest = os.path.join(DEST_DIR, "screenshots")
    videos_dest = os.path.join(DEST_DIR, "videos")
    os.makedirs(logs_dest, exist_ok=True)
    os.makedirs(screens_dest, exist_ok=True)
    os.makedirs(videos_dest, exist_ok=True)

    # 1. Copy client logs
    client_latest = os.path.join(RUN_DIR, "logs", "latest.log")
    client_debug = os.path.join(RUN_DIR, "logs", "debug.log")
    shutil.copy2(client_latest, os.path.join(logs_dest, "client_latest.log"))
    shutil.copy2(client_debug, os.path.join(logs_dest, "client_debug.log"))
    print("[Archive] Copied client logs.")

    # 2. Find latest Hollow-QA directory
    ev_root = os.path.join(RUN_DIR, "hollow-evidence")
    subdirs = [os.path.join(ev_root, d) for d in os.listdir(ev_root) if os.path.isdir(os.path.join(ev_root, d)) and d.startswith("Hollow-QA-")]
    subdirs.sort(key=os.path.getmtime, reverse=True)
    assert subdirs, "No Hollow-QA evidence directory found!"
    latest_ev = subdirs[0]
    print(f"[Archive] Latest evidence directory: {latest_ev}")

    # Copy frames.jsonl and combat.jsonl
    frames_src = os.path.join(latest_ev, "frames.jsonl")
    combat_src = os.path.join(latest_ev, "combat.jsonl")
    shutil.copy2(frames_src, os.path.join(DEST_DIR, "frames.jsonl"))
    shutil.copy2(combat_src, os.path.join(DEST_DIR, "combat.jsonl"))

    # Copy screenshots
    src_screens = os.path.join(latest_ev, "screenshots")
    screenshot_files = [f for f in os.listdir(src_screens) if f.endswith(".png")]
    # Sort by tick extracted from filename (e.g. gait-side-80.png -> 80)
    def parse_tick(fname):
        parts = fname.replace(".png", "").split("-")
        try:
            return int(parts[-1])
        except ValueError:
            return 999999
    screenshot_files.sort(key=parse_tick)

    for f in screenshot_files:
        shutil.copy2(os.path.join(src_screens, f), os.path.join(screens_dest, f))
    print(f"[Archive] Copied {len(screenshot_files)} screenshots from Minecraft client.")

    # 3. Encode continuous 20 FPS video from real Minecraft screenshots
    # Create temp sequence directory
    temp_seq = os.path.join(screens_dest, "_seq_temp")
    os.makedirs(temp_seq, exist_ok=True)
    for idx, f in enumerate(screenshot_files):
        shutil.copy2(os.path.join(screens_dest, f), os.path.join(temp_seq, f"frame_{idx:04d}.png"))

    video_out = os.path.join(videos_dest, "mc_forge_client_hollow_gait_20fps.mp4")
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
    cmd = [
        ffmpeg_exe, "-nostdin", "-hide_banner", "-loglevel", "error",
        "-r", "20",
        "-i", os.path.join(temp_seq, "frame_%04d.png"),
        "-c:v", "libx264",
        "-pix_fmt", "yuv420p",
        "-y", video_out
    ]
    subprocess.run(cmd, check=True)
    shutil.rmtree(temp_seq)
    print(f"[Archive] Encoded real Minecraft client video: {video_out} ({os.path.getsize(video_out)} bytes)")

    # 4. Generate report
    report = {
        "step": "F2 - Minecraft 1.20.1 Forge Client Runtime Execution",
        "timestamp": "2026-11-10T09:47:00-03:00",
        "evidence_directory": latest_ev.replace("\\", "/"),
        "metrics": {
            "screenshots_count": len(screenshot_files),
            "video_path": video_out.replace("\\", "/"),
            "video_size_bytes": os.path.getsize(video_out),
            "video_sha256": sha256(video_out),
            "video_fps": 20,
            "video_duration_sec": round(len(screenshot_files) / 20.0, 2),
            "frames_jsonl_count": sum(1 for _ in open(frames_src, "r", encoding="utf-8", errors="ignore")),
            "combat_jsonl_count": sum(1 for _ in open(combat_src, "r", encoding="utf-8", errors="ignore")),
            "client_latest_log_sha256": sha256(os.path.join(logs_dest, "client_latest.log")),
            "client_debug_log_sha256": sha256(os.path.join(logs_dest, "client_debug.log"))
        },
        "geckolib_runtime_evidence": {
            "entity": "com.bleachmod.entity.HollowEntity (GeoEntity)",
            "renderer": "com.bleachmod.client.model.HollowRenderer (GeoEntityRenderer)",
            "model_resource": "bleachmod:geo/hollow_brute.geo.json",
            "animation_resource": "bleachmod:animations/hollow.animation.json",
            "passes_recorded": ["gait-side (ticks 80-198)", "gait-front (ticks 200-318)", "gait-rear (ticks 320-454)"]
        },
        "architectural_limitation_statement": "A inclusão e registro de novos itens ou entidades de laboratório (ex: armas ag_d_combatant) diretamente nas classes de inicialização de produção (ItemInit, EntityInit) do modpack é estritamente proibida pelas regras de preservação de escopo. Desta forma, o teste no cliente Forge comprova a operacionalidade do runtime da GeckoLib 4 através da entidade GeckoLib autorizada (HollowEntity via HollowQaBootstrap), enquanto os protótipos de armas e rigs de combate mantêm sua validação estrita no viewer/runtime compatível da GeckoLib (Blockbench Desktop 5.2.2)."
    }

    report_path = os.path.join(DEST_DIR, "f2_client_runtime_report.json")
    with open(report_path, "w", encoding="utf-8") as f:
        json.dump(report, f, indent=2)
    print(f"[Archive] Report saved to: {report_path}")

if __name__ == "__main__":
    archive()
