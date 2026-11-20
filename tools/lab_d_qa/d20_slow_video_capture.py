"""
D20 Slow-Motion In-Game Video Capture (0.25x Native GeckoLib Speed, 20 FPS Smooth Playback)
- Runs real isolated Forge 1.20.1 + GeckoLib 4.8.4 client using SlowVideoQaHarness (-Dlabd.spearQa.slowCapture=true).
- Preserves v3..v11 and Gate A artifacts 100% untouched.
- Outputs to Docs/poderes/qa/antigravity/d/rodada-20261120-spear-v11-slow-video/:
  - v11_in_game_slow_025x_completo.mp4 (master slow-mo video with title cards & clear telemetry HUD)
  - clipes_individuais/<chapter>.mp4 (individual chapter clips at 0.25x)
  - indice_visual_captura_lenta.png (contact index with exact MM:SS timestamps)
  - telemetria_captura_lenta.jsonl, forge_latest.log, slow_capture_summary.json, SHA256_MANIFEST.json
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import shutil
import subprocess
import sys
import time
import zipfile
from pathlib import Path
from typing import Any

from PIL import Image, ImageDraw, ImageFont

sys.path.insert(0, str(Path(__file__).resolve().parent))
from d9_rig_and_weapons import sha256_file
import f4_forge_spear_qa as f4

REPO_ROOT = Path(__file__).resolve().parents[2]
OUT_DIR = REPO_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261120-spear-v11-slow-video"
CLIPS_DIR = OUT_DIR / "clipes_individuais"
RUN_DIR = REPO_ROOT / "run/spear-slow-qa"


def _load_font(size: int) -> ImageFont.ImageFont | ImageFont.FreeTypeFont:
    for cand in (
        r"C:\Windows\Fonts\segoeui.ttf",
        r"C:\Windows\Fonts\arial.ttf",
        r"C:\Windows\Fonts\consola.ttf",
    ):
        if Path(cand).exists():
            try:
                return ImageFont.truetype(cand, size=size)
            except OSError:
                pass
    return ImageFont.load_default()


def run_slow_forge_client(mod_info: dict[str, Any], anim_speed: float = 0.25, timeout_s: int = 540) -> dict[str, Any]:
    if RUN_DIR.exists():
        shutil.rmtree(RUN_DIR)
    (RUN_DIR / "mods").mkdir(parents=True, exist_ok=True)
    shutil.copy2(f4.GECKO_MAPPED_JAR, RUN_DIR / "mods" / f4.GECKO_MAPPED_JAR.name)

    (RUN_DIR / "options.txt").write_text(
        "\n".join([
            "onboardAccessibility:false",
            "tutorialStep:none",
            "narrator:0",
            "soundCategory_master:0.0",
            "renderDistance:6",
            "simulationDistance:6",
            "graphicsMode:1",
            "renderClouds:\"false\"",
            "fov:0.0",
            "maxFps:260",
            "enableVsync:false",
            "pauseOnLostFocus:false",
            "fullscreen:false",
            "overrideWidth:1280",
            "overrideHeight:720",
        ]) + "\n",
        encoding="utf-8",
    )

    cp_entries = [p.strip() for p in f4.BASE_CP_FILE.read_text(encoding="utf-8").splitlines() if p.strip()]
    module_prefixes = ("bootstraplauncher", "securejarhandler", "asm-commons", "asm-util", "asm-analysis", "asm-tree", "asm-", "JarJarFileSystems")
    module_jars = [p for p in cp_entries if Path(p).name.startswith(module_prefixes)]
    legacy_cp_file = RUN_DIR / "qa_legacy_classpath.txt"
    legacy_cp_file.write_text("\n".join(cp_entries) + "\n", encoding="utf-8")

    with zipfile.ZipFile(f4.FORGE_USERDEV_JAR) as zf:
        cfg = json.loads(zf.read("config.json"))["runs"]["client"]

    jvm_args = [(";".join(module_jars) if a == "{modules}" else a) for a in cfg["jvmArgs"]]
    java_exe = shutil.which("java") or "java"
    cmd = [
        java_exe, "-Xms512m", "-Xmx2G", "-XX:+UseG1GC", *jvm_args,
        f"-DlegacyClassPath.file={legacy_cp_file}",
        f"-DignoreList={cfg['props']['ignoreList']}",
        f"-DmergeModules={cfg['props']['mergeModules']}",
        "-Dforge.enableGameTest=false", "-Dmixin.env.remapRefMap=true",
        f"-Dmixin.env.refMapRemappingFile={(REPO_ROOT / 'build/createSrgToMcp/output.srg').as_posix()}",
        "-Dlabd.spearQa.auto=false",
        "-Dlabd.spearQa.slowCapture=true",
        f"-Dlabd.spearQa.animSpeed={anim_speed}",
        "-Dlabd.spearQa.version=v11",
        "-cp", ";".join(cp_entries), cfg["main"],
        "--launchTarget", "forgeclientuserdev", "--version", "MOD_DEV",
        "--assetIndex", "5", "--assetsDir", str(f4.ASSETS_DIR),
        "--gameDir", str(RUN_DIR),
        "--fml.forgeVersion", "47.4.10", "--fml.mcVersion", "1.20.1",
        "--fml.forgeGroup", "net.minecraftforge", "--fml.mcpVersion", "20230612.114412",
        "--width", "1280", "--height", "720",
    ]
    env = os.environ.copy()
    env["MOD_CLASSES"] = f"labdspearqa%%{mod_info['classes_dir']};labdspearqa%%{mod_info['resources_dir']}"
    env["MCP_MAPPINGS"] = "official_1.20.1"

    t0 = time.time()
    proc = subprocess.run(cmd, cwd=str(RUN_DIR), env=env, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout_s)
    elapsed = round(time.time() - t0, 2)
    return {"returncode": proc.returncode, "elapsed_s": elapsed}


def _cam_label(cam: str) -> str:
    return {"front_right_3_4": "Vista 3/4 Frontal", "profile_left": "Perfil Esquerdo"}.get(cam, cam)


def _draw_title_card(w: int, h: int, chapter_idx: int, total_ch: int, title: str, anim_speed: float, font_lg: Any, font_sm: Any) -> Image.Image:
    card = Image.new("RGB", (w, h), (15, 20, 30))
    dr = ImageDraw.Draw(card)
    dr.rectangle([40, h // 2 - 90, w - 40, h // 2 + 90], outline=(85, 165, 235), fill=(22, 30, 44), width=2)
    dr.text((70, h // 2 - 58), f"CAPITULO {chapter_idx:02d}/{total_ch:02d}  |  CAPTURE EM JOGO (FORGE 1.20.1 + GECKOLIB 4.8.4)", fill=(130, 210, 255), font=font_sm)
    dr.text((70, h // 2 - 14), title, fill=(250, 220, 110), font=font_lg)
    dr.text((70, h // 2 + 44), f"Velocidade nativa no GeckoLib: {anim_speed:.2f}x ({int(round(1.0 / anim_speed))}x mais lento)  |  Vistas: 3/4 Frontal + Perfil Esquerdo", fill=(205, 215, 230), font=font_sm)
    return card


def _annotate_frame(im: Image.Image, row: dict[str, Any], font_hud: Any, font_sm: Any) -> Image.Image:
    w, h = im.size
    out = im.copy()
    dr = ImageDraw.Draw(out)
    # Clean 38px top header band (leaves entire floor and head unoccluded)
    dr.rectangle([0, 0, w, 38], fill=(14, 18, 26))
    lt = int(row.get("local_tick", 0))
    st = max(1, int(row.get("seg_ticks", 1)))
    spd = float(row.get("speed", 0.25))
    t_real = (lt + 1) * (0.05 * spd)
    dur_s = float(row.get("clip_dur_s", 1.0))
    txt_left = f"{row['title']}  |  {_cam_label(row['cam'])}"
    txt_right = f"t={t_real:.2f}s / {dur_s:.2f}s  |  Vel {spd:.2f}x  |  tk {row['tick']}  |  anim={row['gecko_anim'].split('.')[-1]}"
    dr.text((14, 8), txt_left, fill=(245, 215, 100), font=font_hud)
    dr.text((w - 14, 10), txt_right, fill=(180, 225, 255), font=font_sm, anchor="ra")

    # Subtle 4px bottom progress bar for current segment
    prog = min(1.0, (lt + 1) / float(st))
    dr.rectangle([0, h - 5, w, h], fill=(24, 30, 42))
    dr.rectangle([0, h - 5, int(w * prog), h], fill=(80, 200, 175))
    return out


def build_videos_and_index(anim_speed: float = 0.25) -> dict[str, Any]:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    CLIPS_DIR.mkdir(parents=True, exist_ok=True)

    frames_dir = RUN_DIR / "slow-qa-frames"
    telem_p = RUN_DIR / "slow_qa_telemetry.jsonl"
    log_p = RUN_DIR / "logs/latest.log"
    assert telem_p.exists() and frames_dir.exists(), "Missing slow capture outputs"

    shutil.copy2(telem_p, OUT_DIR / "telemetria_captura_lenta.jsonl")
    if log_p.exists():
        shutil.copy2(log_p, OUT_DIR / "forge_latest.log")

    rows = [json.loads(ln) for ln in telem_p.read_text(encoding="utf-8").splitlines() if ln.strip()]
    # Filter out transition _gap_* segments for crisp chapter flow
    chapters_order: list[str] = []
    by_chapter: dict[str, list[dict[str, Any]]] = {}
    for r in rows:
        cid = r["chapter_id"]
        if cid.startswith("_gap_"):
            continue
        if cid not in by_chapter:
            chapters_order.append(cid)
            by_chapter[cid] = []
        by_chapter[cid].append(r)

    sample = Image.open(frames_dir / rows[0]["file"]).convert("RGB")
    w, h = sample.size
    w_e, h_e = (w if w % 2 == 0 else w - 1), (h if h % 2 == 0 else h - 1)

    font_lg = _load_font(28)
    font_hud = _load_font(18)
    font_sm = _load_font(15)

    import imageio_ffmpeg
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()

    def open_writer(dest: Path) -> subprocess.Popen:
        return subprocess.Popen(
            [
                ffmpeg_exe, "-y",
                "-f", "rawvideo", "-vcodec", "rawvideo",
                "-s", f"{w_e}x{h_e}", "-pix_fmt", "rgb24",
                "-r", "20", "-i", "-",
                "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "17",
                "-movflags", "+faststart",
                str(dest),
            ],
            stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
        )

    master_mp4 = OUT_DIR / "v11_in_game_slow_025x_completo.mp4"
    ff_master = open_writer(master_mp4)
    master_frame_cursor = 0
    chapter_meta: list[dict[str, Any]] = []
    index_thumbs: list[tuple[Image.Image, str]] = []

    for idx, cid in enumerate(chapters_order, start=1):
        ch_rows = by_chapter[cid]
        ch_title = ch_rows[0]["title"]
        start_sec = master_frame_cursor / 20.0

        card = _draw_title_card(w_e, h_e, idx, len(chapters_order), ch_title, anim_speed, font_lg, font_sm)
        card_bytes = card.tobytes()
        for _ in range(16):  # 0.8s chapter card
            ff_master.stdin.write(card_bytes)
            master_frame_cursor += 1

        clip_mp4 = CLIPS_DIR / f"{cid}_025x.mp4"
        ff_clip = open_writer(clip_mp4)
        for j, r in enumerate(ch_rows):
            fp = frames_dir / r["file"]
            if not fp.exists():
                continue
            im = Image.open(fp).convert("RGB")
            if im.size != (w_e, h_e):
                im = im.crop((0, 0, w_e, h_e))
            ann = _annotate_frame(im, r, font_hud, font_sm)
            raw_b = ann.tobytes()
            ff_master.stdin.write(raw_b)
            ff_clip.stdin.write(raw_b)
            master_frame_cursor += 1
            if j == min(len(ch_rows) - 1, len(ch_rows) // 3):
                index_thumbs.append((ann, f"{cid} | {int(start_sec // 60):02d}:{int(start_sec % 60):02d}"))

        ff_clip.stdin.close()
        ff_clip.wait()
        end_sec = master_frame_cursor / 20.0
        chapter_meta.append({
            "chapter_id": cid,
            "title": ch_title,
            "frames": len(ch_rows),
            "master_start_s": round(start_sec, 2),
            "master_end_s": round(end_sec, 2),
            "master_ts": f"{int(start_sec // 60):02d}:{int(start_sec % 60):02d}",
            "clip_mp4": str(clip_mp4.relative_to(REPO_ROOT)),
            "clip_bytes": clip_mp4.stat().st_size,
        })

    ff_master.stdin.close()
    ff_master.wait()

    # Visual timestamp index sheet (3x3)
    cw, ch_h = 560, 315
    cols = 3
    rows_n = max(1, (len(index_thumbs) + cols - 1) // cols)
    idx_sheet = Image.new("RGB", (cols * cw, rows_n * (ch_h + 34) + 46), (14, 18, 26))
    dr_i = ImageDraw.Draw(idx_sheet)
    dr_i.text((14, 14), f"Indice da Captura em Jogo Lenta (0.25x / Forge 1.20.1 + GeckoLib 4.8.4) - Total {round(master_frame_cursor / 20.0, 1)}s", fill=(120, 220, 255), font=font_hud)
    for k, (th, lbl) in enumerate(index_thumbs):
        ri, ci = divmod(k, cols)
        sm = th.resize((cw, ch_h), Image.Resampling.LANCZOS)
        tile = Image.new("RGB", (cw, ch_h + 34), (20, 25, 36))
        tile.paste(sm, (0, 34))
        ImageDraw.Draw(tile).text((10, 8), lbl, fill=(245, 215, 100), font=font_sm)
        idx_sheet.paste(tile, (ci * cw, 46 + ri * (ch_h + 34)))
    idx_p = OUT_DIR / "indice_visual_captura_lenta.png"
    idx_sheet.save(idx_p)

    return {
        "master_mp4": {
            "path": str(master_mp4.relative_to(REPO_ROOT)),
            "bytes": master_mp4.stat().st_size,
            "sha256": sha256_file(master_mp4),
            "frames": master_frame_cursor,
            "fps": 20,
            "duration_s": round(master_frame_cursor / 20.0, 2),
        },
        "index_sheet": str(idx_p.relative_to(REPO_ROOT)),
        "chapters": chapter_meta,
    }


def validate_manifest() -> dict[str, Any]:
    all_files = sorted(p for p in OUT_DIR.rglob("*") if p.is_file() and p.name not in ("SHA256_MANIFEST.json", "manifest_validation.json"))
    manifest = {str(p.relative_to(OUT_DIR)).replace("\\", "/"): {"bytes": p.stat().st_size, "sha256": sha256_file(p)} for p in all_files}
    mp = OUT_DIR / "SHA256_MANIFEST.json"
    mp.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    loaded = json.loads(mp.read_text(encoding="utf-8"))
    errs = [rel for rel, exp in loaded.items() if not (OUT_DIR / rel).exists() or (OUT_DIR / rel).stat().st_size != exp["bytes"] or hashlib.sha256((OUT_DIR / rel).read_bytes()).hexdigest() != exp["sha256"]]
    val = {"manifest_entries": len(loaded), "verified_ok": len(loaded) - len(errs), "error_count": len(errs), "errors": errs, "all_valid": not errs}
    (OUT_DIR / "manifest_validation.json").write_text(json.dumps(val, indent=2), encoding="utf-8")
    return val


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--anim-speed", type=float, default=0.25)
    parser.add_argument("--repack-only", action="store_true")
    args = parser.parse_args()

    mod_info = f4.compile_qa_mod()
    run_res = {"skipped_launch": True} if args.repack_only else run_slow_forge_client(mod_info, anim_speed=args.anim_speed)
    if not args.repack_only and run_res["returncode"] != 0:
        raise RuntimeError(f"Slow Forge capture failed: {run_res}")

    pack = build_videos_and_index(anim_speed=args.anim_speed)
    summary = {"mod_build": mod_info, "run": run_res, "video_package": pack}
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    (OUT_DIR / "slow_capture_summary.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")
    val = validate_manifest()
    print("SLOW_VIDEO_CAPTURE_DONE:", json.dumps({"master": pack["master_mp4"], "chapters": len(pack["chapters"]), "manifest": val}, indent=2))


if __name__ == "__main__":
    main()
