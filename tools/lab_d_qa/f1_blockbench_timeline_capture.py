"""
Captura multi-angulo da timeline de animacao no Blockbench Desktop 5.2.2 via MCP bridge.
Gera frames front, profile e 3/4, video MP4 @ 20 FPS e contact sheet.
"""

import urllib.request
import json
import base64
import os
import hashlib
import subprocess
from pathlib import Path
from PIL import Image, ImageDraw
import imageio_ffmpeg

ROUND_DIR = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack\Docs\poderes\qa\antigravity\d\rodada-20261110-1615-roundtrip-hollow-combat\f1_blockbench_roundtrip")
FRAMES_DIR = ROUND_DIR / "frames"
VIDEOS_DIR = ROUND_DIR / "videos"
FRAMES_DIR.mkdir(parents=True, exist_ok=True)
VIDEOS_DIR.mkdir(parents=True, exist_ok=True)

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

print("[Blockbench MCP] Gerando capturas multi-angulo da timeline...")
# Amostrar 17 timestamps de t = 0.0s a t = 3.2s em passos de 0.2s
timestamps = [round(i * 0.2, 2) for i in range(17)]
views = ["front", "left", "front_right"]

collected_frames = []

for v in views:
    call_bb("set_camera_angle", {"view": v})
    for idx, t in enumerate(timestamps):
        res = call_bb("preview_animation", {
            "animation": "animation.combatant.loco_slash_guard_v2_fixed",
            "time": t
        })
        shots = res.get("result", {}).get("shots", [])
        if shots:
            img_data = shots[0].get("data_url", "")
            if img_data.startswith("data:image/png;base64,"):
                raw_bytes = base64.b64decode(img_data.split(",", 1)[1])
                fname = f"frame_{v}_{idx:02d}_t{t:.1f}s.png"
                fpath = FRAMES_DIR / fname
                fpath.write_bytes(raw_bytes)
                collected_frames.append((v, t, fpath))

print(f"[Blockbench MCP] Coletados {len(collected_frames)} frames.")

# Compilar Contact Sheet
sheet_w = 4 * 320
sheet_h = 3 * 240
sheet = Image.new("RGB", (sheet_w, sheet_h), "#121518")
draw = ImageDraw.Draw(sheet)

# Amostras para a folha: 4 colunas (t=0.0s, t=0.8s, t=1.6s, t=2.4s) x 3 linhas (front, left, front_right)
sample_times = [0.0, 0.8, 1.6, 2.4]
for r, v in enumerate(views):
    for c, st in enumerate(sample_times):
        f = FRAMES_DIR / f"frame_{v}_{int(st/0.2):02d}_t{st:.1f}s.png"
        if f.exists():
            im = Image.open(f).resize((320, 240))
            sheet.paste(im, (c * 320, r * 240))
            draw.text((c * 320 + 10, r * 240 + 10), f"{v.upper()} | t={st:.1f}s", fill="#00e5ff")

sheet.save(ROUND_DIR / "contact_sheet_roundtrip_timeline.png")
print("[Blockbench MCP] Contact sheet salvo.")

# Compilar video MP4 a 20 FPS usando imageio_ffmpeg
video_out = VIDEOS_DIR / "ag_longsword_roundtrip_timeline_20fps.mp4"
ffmpeg_bin = imageio_ffmpeg.get_ffmpeg_exe()

# Montar sequencia de frames para o video (percorrendo timestamps na vista 3/4 front_right)
front_right_frames = sorted([p for p in FRAMES_DIR.glob("frame_front_right_*.png")])
# Loopar os frames para dar 4 segundos de video suave (2 ciclos completos)
all_video_frames = front_right_frames + front_right_frames

# Pipe frames to ffmpeg
proc = subprocess.Popen([
    ffmpeg_bin, "-y",
    "-f", "image2pipe",
    "-vcodec", "png",
    "-r", "20",
    "-i", "-",
    "-vcodec", "libx264",
    "-pix_fmt", "yuv420p",
    str(video_out)
], stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

for frame_path in all_video_frames:
    proc.stdin.write(frame_path.read_bytes())
proc.stdin.close()
proc.wait()

print(f"[Blockbench MCP] Video MP4 gerado: {video_out} ({video_out.stat().st_size} bytes)")
