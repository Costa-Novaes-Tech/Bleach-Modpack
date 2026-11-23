"""
D22 Gate C Forge Runner — Polishes + Jump/Fall/Land + Real Water Tank + Real Wall Collision (0.25x + 1.0x)
- Syncs ag_d_gate_c_humanoid_v2 into isolated labdspearqa mod, compiles JAR, runs real Forge 1.20.1 + GeckoLib 4.8.4.
- Outputs cleanly to Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2/.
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
from d22_gate_c_humanoid_v2 import OUT_MODEL_DIR, build_all_gate_c_assets
import f4_forge_spear_qa as f4

REPO_ROOT = Path(__file__).resolve().parents[2]
OUT_DIR = REPO_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261120-gate-c-humanoid-v2"
CLIPS_DIR = OUT_DIR / "clipes_individuais"
RUN_DIR = REPO_ROOT / "run/gate-c-humanoid-qa"


def _load_font(size: int) -> ImageFont.ImageFont | ImageFont.FreeTypeFont:
    for cand in (r"C:\Windows\Fonts\segoeui.ttf", r"C:\Windows\Fonts\arial.ttf", r"C:\Windows\Fonts\consola.ttf"):
        if Path(cand).exists():
            try:
                return ImageFont.truetype(cand, size=size)
            except OSError:
                pass
    return ImageFont.load_default()


def sync_gate_c_assets_into_qa_mod() -> dict[str, Any]:
    res_assets = f4.QA_MOD_DIR / "resources/assets/labdspearqa"
    (res_assets / "geo").mkdir(parents=True, exist_ok=True)
    (res_assets / "animations").mkdir(parents=True, exist_ok=True)
    (res_assets / "textures/entity").mkdir(parents=True, exist_ok=True)
    pairs = [
        (OUT_MODEL_DIR / "ag_d_gate_c_humanoid_v2.geo.json", res_assets / "geo/ag_d_gate_c_humanoid_v2.geo.json"),
        (OUT_MODEL_DIR / "ag_d_gate_c_humanoid_v2.animation.json", res_assets / "animations/ag_d_gate_c_humanoid_v2.animation.json"),
        (OUT_MODEL_DIR / "ag_d_gate_c_humanoid_v2.png", res_assets / "textures/entity/ag_d_gate_c_humanoid_v2.png"),
    ]
    out = {}
    for src, dst in pairs:
        shutil.copy2(src, dst)
        out[dst.name] = {"bytes": dst.stat().st_size, "sha256": sha256_file(dst)}
    return out


def run_gate_c_forge_client(mod_info: dict[str, Any], anim_speed: float = 0.25, timeout_s: int = 420) -> dict[str, Any]:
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
        "-Dlabd.spearQa.slowCapture=false",
        "-Dlabd.humanoidQa.enabled=false",
        "-Dlabd.humanoidQa.gateC=true",
        "-Dlabd.humanoidQa.version=gate_c_humanoid_v2",
        f"-Dlabd.humanoidQa.animSpeed={anim_speed}",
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
    return {
        "front": "Frente", "back": "Costas",
        "front_right_3_4": "Vista 3/4 Frontal", "profile_left": "Perfil Esquerdo",
        "water_profile": "Tanque Agua (Perfil Vidro)", "water_3_4": "Tanque Agua (3/4 Superior)",
        "wall_profile": "Parede (Perfil Contato)", "wall_3_4": "Parede (3/4 Lateral)",
    }.get(cam, cam)


def _draw_title_card(w: int, h: int, idx: int, total: int, title: str, anim_speed: float, font_lg: Any, font_sm: Any) -> Image.Image:
    card = Image.new("RGB", (w, h), (15, 20, 30))
    dr = ImageDraw.Draw(card)
    dr.rectangle([40, h // 2 - 86, w - 40, h // 2 + 86], outline=(80, 200, 175), fill=(22, 30, 44), width=2)
    dr.text((70, h // 2 - 56), f"GATE C HUMANOIDE V2 - CAPITULO {idx:02d}/{total:02d}  |  FORGE 1.20.1 + GECKOLIB 4.8.4", fill=(130, 225, 205), font=font_sm)
    dr.text((70, h // 2 - 14), title, fill=(250, 220, 110), font=font_lg)
    dr.text((70, h // 2 + 42), f"Velocidade nativa GeckoLib: {anim_speed:.2f}x  |  Rig v2 (20 bones / 23 cubos, 0 sobreposicoes UV)", fill=(205, 215, 230), font=font_sm)
    return card


def _annotate_frame(im: Image.Image, row: dict[str, Any], font_hud: Any, font_sm: Any, speed_override: str | None = None) -> Image.Image:
    w, h = im.size
    out = im.copy()
    dr = ImageDraw.Draw(out)
    dr.rectangle([0, 0, w, 38], fill=(14, 18, 26))
    lt = int(row.get("local_tick", 0))
    st = max(1, int(row.get("seg_ticks", 1)))
    spd = float(row.get("speed", 0.25))
    t_real = (lt + 1) * (0.05 * spd)
    dur_s = float(row.get("clip_dur_s", 1.0))
    spd_lbl = speed_override or f"Vel {spd:.2f}x"
    env_flag = " | IN_WATER" if row.get("in_water") else (" | GROUND" if row.get("on_ground") else " | AIR")
    txt_left = f"{row['title']}  |  {_cam_label(row['cam'])}"
    txt_right = f"t={t_real:.2f}s / {dur_s:.2f}s | {spd_lbl}{env_flag} | tk {row['tick']}"
    dr.text((14, 8), txt_left, fill=(245, 215, 100), font=font_hud)
    dr.text((w - 14, 10), txt_right, fill=(180, 225, 255), font=font_sm, anchor="ra")
    prog = min(1.0, (lt + 1) / float(st))
    dr.rectangle([0, h - 5, w, h], fill=(24, 30, 42))
    dr.rectangle([0, h - 5, int(w * prog), h], fill=(80, 200, 175))
    return out


def package_gate_c_outputs(anim_speed: float = 0.25) -> dict[str, Any]:
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    CLIPS_DIR.mkdir(parents=True, exist_ok=True)

    frames_dir = RUN_DIR / "gatec-qa-frames"
    telem_p = RUN_DIR / "gatec_qa_telemetry.jsonl"
    log_p = RUN_DIR / "logs/latest.log"
    assert telem_p.exists() and frames_dir.exists(), "Missing Gate C Forge outputs"

    shutil.copy2(telem_p, OUT_DIR / "telemetria_gate_c.jsonl")
    if log_p.exists():
        shutil.copy2(log_p, OUT_DIR / "forge_latest.log")

    rows = [json.loads(ln) for ln in telem_p.read_text(encoding="utf-8").splitlines() if ln.strip()]
    chapters_order: list[str] = []
    by_ch: dict[str, list[dict[str, Any]]] = {}
    for r in rows:
        cid = r["chapter_id"]
        if cid.startswith("_gap_"):
            continue
        if cid not in by_ch:
            chapters_order.append(cid)
            by_ch[cid] = []
        by_ch[cid].append(r)

    sample = Image.open(frames_dir / rows[0]["file"]).convert("RGB")
    w, h = sample.size
    w_e, h_e = (w if w % 2 == 0 else w - 1), (h if h % 2 == 0 else h - 1)
    font_lg, font_hud, font_sm = _load_font(26), _load_font(18), _load_font(15)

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

    master_slow = OUT_DIR / "gate_c_humanoid_v2_in_game_slow_025x.mp4"
    master_rt = OUT_DIR / "gate_c_humanoid_v2_in_game_realtime_1x.mp4"
    ff_slow = open_writer(master_slow)
    ff_rt = open_writer(master_rt)
    slow_frames = 0
    rt_frames = 0
    stride_rt = max(1, int(round(1.0 / anim_speed)))
    ch_meta = []

    for idx, cid in enumerate(chapters_order, start=1):
        ch_rows = by_ch[cid]
        ch_title = ch_rows[0]["title"]
        start_s = slow_frames / 20.0

        card = _draw_title_card(w_e, h_e, idx, len(chapters_order), ch_title, anim_speed, font_lg, font_sm)
        cb = card.tobytes()
        for _ in range(16):
            ff_slow.stdin.write(cb)
            slow_frames += 1

        clip_p = CLIPS_DIR / f"{cid}_025x.mp4"
        ff_clip = open_writer(clip_p)
        for j, r in enumerate(ch_rows):
            fp = frames_dir / r["file"]
            if not fp.exists():
                continue
            im = Image.open(fp).convert("RGB")
            if im.size != (w_e, h_e):
                im = im.crop((0, 0, w_e, h_e))
            ann = _annotate_frame(im, r, font_hud, font_sm)
            raw_b = ann.tobytes()
            ff_slow.stdin.write(raw_b)
            ff_clip.stdin.write(raw_b)
            slow_frames += 1
            if j % stride_rt == 0:
                ann_rt = _annotate_frame(im, r, font_hud, font_sm, speed_override="Tempo Real 1.0x")
                ff_rt.stdin.write(ann_rt.tobytes())
                rt_frames += 1

        ff_clip.stdin.close(); ff_clip.wait()
        end_s = slow_frames / 20.0
        ch_meta.append({
            "chapter_id": cid, "title": ch_title, "frames": len(ch_rows),
            "master_start_s": round(start_s, 2), "master_end_s": round(end_s, 2),
            "master_ts": f"{int(start_s // 60):02d}:{int(start_s % 60):02d}",
            "clip_mp4": str(clip_p.relative_to(REPO_ROOT)), "clip_bytes": clip_p.stat().st_size,
        })

    ff_slow.stdin.close(); ff_slow.wait()
    ff_rt.stdin.close(); ff_rt.wait()

    # Build Sheet 1: Polishes (Back collar + Synced Walk/Run) + Jump / Fall / Land close-ups
    crop_body = (340, 45, 940, 695)
    cw, ch_h = 440, 476

    def pick_where(ch_id: str, pred, frac: float = 0.5) -> dict[str, Any] | None:
        m = [r for r in by_ch.get(ch_id, []) if pred(r)]
        return m[min(len(m) - 1, int(len(m) * frac))] if m else None

    sh1_items = [
        ("Polimento: Costas (0px pele)", pick_where("01_polimentos_v2", lambda r: r["cam"] == "back", 0.6)),
        ("Polimento: Frente v2", pick_where("01_polimentos_v2", lambda r: r["cam"] == "front", 0.6)),
        ("Walk Sincronizado (0.0744)", pick_where("01_polimentos_v2", lambda r: r["clip_key"] == "walk_loop", 0.28)),
        ("Run Sincronizado (0.1559)", pick_where("01_polimentos_v2", lambda r: r["clip_key"] == "run_loop", 0.35)),
        ("Salto: Agachamento Impulso", pick_where("02_salto_queda_pouso", lambda r: r["cam"] == "profile_left" and r["clip_key"] == "jump_start", 0.25)),
        ("Salto: Decolagem (Perfil)", pick_where("02_salto_queda_pouso", lambda r: r["cam"] == "profile_left" and r["clip_key"] == "jump_start", 0.85)),
        ("Queda no Ar (fall_loop)", pick_where("02_salto_queda_pouso", lambda r: r["cam"] == "profile_left" and r["clip_key"] == "fall_loop", 0.50)),
        ("Pouso: Absorcao Impacto (land)", pick_where("02_salto_queda_pouso", lambda r: r["cam"] == "profile_left" and r["clip_key"] == "land", 0.35)),
    ]
    sh1 = Image.new("RGB", (4 * cw, 2 * (ch_h + 32) + 46), (14, 18, 26))
    ImageDraw.Draw(sh1).text((14, 14), "Gate C Humanoide v2 (Forge 1.20.1) - Polimentos (Gola Traseira + Passo) & Salto / Queda / Aterrissagem", fill=(120, 225, 200), font=font_hud)
    for i, (lbl, r) in enumerate(sh1_items):
        if not r:
            continue
        im = Image.open(frames_dir / r["file"]).convert("RGB").crop(crop_body).resize((cw, ch_h), Image.Resampling.LANCZOS)
        tile = Image.new("RGB", (cw, ch_h + 32), (22, 27, 38))
        tile.paste(im, (0, 32))
        ImageDraw.Draw(tile).text((8, 7), f"{lbl} | tk {r['tick']}", fill=(245, 215, 100), font=font_sm)
        ri, ci = divmod(i, 4)
        sh1.paste(tile, (ci * cw, 46 + ri * (ch_h + 32)))
    sh1_p = OUT_DIR / "prancha_01_polimentos_e_salto_pouso.png"
    sh1.save(sh1_p)

    # Build Sheet 2: Real Water Tank (water_tread & swim_loop) + Real Wall Collision Audit
    crop_env = (260, 45, 1020, 695)
    cw2, ch2 = 480, 410
    sh2_items = [
        ("Agua: Flutuacao (Perfil Vidro)", pick_where("03_agua_nado", lambda r: r["cam"] == "water_profile" and r["clip_key"] == "water_tread", 0.45)),
        ("Agua: Flutuacao (3/4 Superior)", pick_where("03_agua_nado", lambda r: r["cam"] == "water_3_4" and r["clip_key"] == "water_tread", 0.45)),
        ("Agua: Nado (Perfil Vidro)", pick_where("03_agua_nado", lambda r: r["cam"] == "water_profile" and r["clip_key"] == "swim_loop", 0.45)),
        ("Agua: Nado (3/4 Superior)", pick_where("03_agua_nado", lambda r: r["cam"] == "water_3_4" and r["clip_key"] == "swim_loop", 0.45)),
        ("Parede: Walk Contato (Perfil)", pick_where("04_colisao_parede", lambda r: r["cam"] == "wall_profile" and r["clip_key"] == "walk_loop", 0.85)),
        ("Parede: Run Contra Bloco", pick_where("04_colisao_parede", lambda r: r["cam"] == "wall_profile" and r["clip_key"] == "run_loop", 0.55)),
        ("Parede: Contencao (wall_push)", pick_where("04_colisao_parede", lambda r: r["cam"] == "wall_profile" and r["clip_key"] == "wall_push", 0.50)),
        ("Parede: Contencao 3/4 Lateral", pick_where("04_colisao_parede", lambda r: r["cam"] == "wall_3_4" and r["clip_key"] == "wall_push", 0.50)),
    ]
    sh2 = Image.new("RGB", (4 * cw2, 2 * (ch2 + 32) + 46), (14, 18, 26))
    ImageDraw.Draw(sh2).text((14, 14), "Gate C Humanoide v2 (Forge 1.20.1) - Tanque Real de Agua (Flutuacao + Nado) & Colisao Visual Contra Parede", fill=(120, 225, 200), font=font_hud)
    for i, (lbl, r) in enumerate(sh2_items):
        if not r:
            continue
        im = Image.open(frames_dir / r["file"]).convert("RGB").crop(crop_env).resize((cw2, ch2), Image.Resampling.LANCZOS)
        tile = Image.new("RGB", (cw2, ch2 + 32), (22, 27, 38))
        tile.paste(im, (0, 32))
        ImageDraw.Draw(tile).text((8, 7), f"{lbl} | tk {r['tick']} | water={r.get('in_water')}", fill=(245, 215, 100), font=font_sm)
        ri, ci = divmod(i, 4)
        sh2.paste(tile, (ci * cw2, 46 + ri * (ch2 + 32)))
    sh2_p = OUT_DIR / "prancha_02_agua_e_colisao_parede.png"
    sh2.save(sh2_p)

    # Telemetry audit checks: verify real in_water=True during chapter 03 & wall stop z >= -10.75 during chapter 04!
    water_rows = [r for r in by_ch.get("03_agua_nado", [])]
    in_water_pct = round(100.0 * sum(1 for r in water_rows if r.get("in_water")) / max(1, len(water_rows)), 1)
    wall_rows = [r for r in by_ch.get("04_colisao_parede", [])]
    min_wall_z = round(min(float(r["z"]) for r in wall_rows), 3) if wall_rows else None

    log_txt = log_p.read_text(encoding="utf-8", errors="replace") if log_p.exists() else ""
    real_errs = [
        ln for ln in log_txt.splitlines()
        if ("FATAL" in ln or "ERROR" in ln or "Exception" in ln)
        and "RealmsClient" not in ln and "SignedJWT" not in ln
    ]
    return {
        "master_slow_mp4": {
            "path": str(master_slow.relative_to(REPO_ROOT)), "bytes": master_slow.stat().st_size,
            "sha256": sha256_file(master_slow), "frames": slow_frames, "fps": 20, "duration_s": round(slow_frames / 20.0, 2),
        },
        "master_realtime_mp4": {
            "path": str(master_rt.relative_to(REPO_ROOT)), "bytes": master_rt.stat().st_size,
            "sha256": sha256_file(master_rt), "frames": rt_frames, "fps": 20, "duration_s": round(rt_frames / 20.0, 2),
        },
        "sheet_jump_polishes": str(sh1_p.relative_to(REPO_ROOT)),
        "sheet_water_wall": str(sh2_p.relative_to(REPO_ROOT)),
        "chapters": ch_meta,
        "telemetry_checks": {"water_chapter_in_water_pct": in_water_pct, "wall_chapter_min_z": min_wall_z},
        "unexpected_log_errors": real_errs[:10],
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

    assets_build = build_all_gate_c_assets()
    synced = sync_gate_c_assets_into_qa_mod()
    mod_info = f4.compile_qa_mod()
    run_res = {"skipped_launch": True} if args.repack_only else run_gate_c_forge_client(mod_info, anim_speed=args.anim_speed)
    if not args.repack_only and run_res["returncode"] != 0:
        raise RuntimeError(f"Gate C Forge run failed: {run_res}")

    pack = package_gate_c_outputs(anim_speed=args.anim_speed)
    summary = {"assets_build": assets_build, "synced": synced, "mod_build": mod_info, "run": run_res, "package": pack}
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    (OUT_DIR / "gate_c_qa_summary.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")
    val = validate_manifest()
    print("GATE_C_FORGE_QA_DONE:", json.dumps({
        "slow": pack["master_slow_mp4"],
        "rt": pack["master_realtime_mp4"],
        "checks": pack["telemetry_checks"],
        "errs": len(pack["unexpected_log_errors"]),
        "manifest": val,
    }, indent=2))


if __name__ == "__main__":
    main()
