"""
D30 Gate E Forge Runner — Opt-In Articulated Skin Layers 3D + Classic (4px) / Slim (3px) Matrix
  - Runs 2 fast Forge 1.20.1 + GeckoLib 4.8.4 captures:
      1. Classic (4px): OFF/Absent baseline, ON Full (Front/3-4/Back/Run/Crouch/Sword), ON Partial (Head+Torso), ON + Iron Armor (0 z-fighting).
      2. Slim (3px): ON Full (Front/3-4/Back/Run) sharing the exact 40-clip v7 animation library!
  - Outputs strictly to Docs/poderes/qa/antigravity/d/rodada-20261122-gate-e-skinlayers3d-v1/.
"""

from __future__ import annotations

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

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))
from d9_rig_and_weapons import sha256_file
from d28_run_gate_d_forge_qa import _annotate_frame, _build_grid_sheet, _load_font
from d30_gate_e_skinlayers3d_v1 import OUT_MODEL_DIR, build_all_gate_e_assets
import f4_forge_spear_qa as f4

REPO_ROOT = Path(__file__).resolve().parents[2]
OUT_DIR = REPO_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261122-gate-e-skinlayers3d-v1"
RUN_CLASSIC = REPO_ROOT / "run/gate-e-classic-qa"
RUN_SLIM = REPO_ROOT / "run/gate-e-slim-qa"


def sync_gate_e_assets() -> dict[str, Any]:
    res = f4.QA_MOD_DIR / "resources/assets/labdspearqa"
    pairs = [
        (OUT_MODEL_DIR / "ag_d_gate_e_skin_classic_64.png", res / "textures/entity/ag_d_gate_e_skin_classic_64.png"),
        (OUT_MODEL_DIR / "ag_d_gate_e_skin_slim_64.png", res / "textures/entity/ag_d_gate_e_skin_slim_64.png"),
        (OUT_MODEL_DIR / "ag_d_gate_e_humanoid_slim_v1.geo.json", res / "geo/ag_d_gate_e_humanoid_slim_v1.geo.json"),
        (OUT_MODEL_DIR / "ag_d_gate_e_humanoid_slim_v1.animation.json", res / "animations/ag_d_gate_e_humanoid_slim_v1.animation.json"),
        (OUT_MODEL_DIR / "ag_d_gate_e_humanoid_slim_v1.png", res / "textures/entity/ag_d_gate_e_humanoid_slim_v1.png"),
    ]
    out = {}
    for src, dst in pairs:
        dst.parent.mkdir(parents=True, exist_ok=True)
        shutil.copy2(src, dst)
        out[dst.name] = {"bytes": dst.stat().st_size, "sha256": sha256_file(dst)}
    return out


def _launch_gate_e(mod_info: dict[str, Any], run_dir: Path, model_ver: str, slim: bool, anim_speed: float = 0.25) -> dict[str, Any]:
    if run_dir.exists():
        shutil.rmtree(run_dir)
    (run_dir / "mods").mkdir(parents=True, exist_ok=True)
    shutil.copy2(f4.GECKO_MAPPED_JAR, run_dir / "mods" / f4.GECKO_MAPPED_JAR.name)
    (run_dir / "options.txt").write_text(
        "\n".join([
            "onboardAccessibility:false", "tutorialStep:none", "narrator:0",
            "soundCategory_master:0.0", "renderDistance:6", "simulationDistance:6",
            "graphicsMode:1", "renderClouds:\"false\"", "fov:0.0", "maxFps:260",
            "enableVsync:false", "pauseOnLostFocus:false", "fullscreen:false",
            "overrideWidth:1280", "overrideHeight:720",
        ]) + "\n",
        encoding="utf-8",
    )
    cp_entries = [p.strip() for p in f4.BASE_CP_FILE.read_text(encoding="utf-8").splitlines() if p.strip()]
    module_prefixes = ("bootstraplauncher", "securejarhandler", "asm-commons", "asm-util", "asm-analysis", "asm-tree", "asm-", "JarJarFileSystems")
    module_jars = [p for p in cp_entries if Path(p).name.startswith(module_prefixes)]
    legacy_cp_file = run_dir / "qa_legacy_classpath.txt"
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
        "-Dlabd.spearQa.auto=false", "-Dlabd.spearQa.slowCapture=false",
        "-Dlabd.humanoidQa.enabled=false", "-Dlabd.humanoidQa.gateC=false",
        "-Dlabd.humanoidQa.gateC2=false", "-Dlabd.humanoidQa.gateC3=false",
        "-Dlabd.humanoidQa.gateC4=false", "-Dlabd.humanoidQa.gateC5=false",
        "-Dlabd.humanoidQa.gateC6=false", "-Dlabd.humanoidQa.gateD=false",
        "-Dlabd.humanoidQa.gateE=true",
        f"-Dlabd.humanoidQa.slim={'true' if slim else 'false'}",
        f"-Dlabd.humanoidQa.version={model_ver}",
        f"-Dlabd.humanoidQa.animSpeed={anim_speed}",
        "-cp", ";".join(cp_entries), cfg["main"],
        "--launchTarget", "forgeclientuserdev", "--version", "MOD_DEV",
        "--assetIndex", "5", "--assetsDir", str(f4.ASSETS_DIR),
        "--gameDir", str(run_dir),
        "--fml.forgeVersion", "47.4.10", "--fml.mcVersion", "1.20.1",
        "--fml.forgeGroup", "net.minecraftforge", "--fml.mcpVersion", "20230612.114412",
        "--width", "1280", "--height", "720",
    ]
    env = os.environ.copy()
    env["MOD_CLASSES"] = f"labdspearqa%%{mod_info['classes_dir']};labdspearqa%%{mod_info['resources_dir']}"
    env["MCP_MAPPINGS"] = "official_1.20.1"
    t0 = time.time()
    proc = subprocess.run(cmd, cwd=str(run_dir), env=env, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=420)
    return {"returncode": proc.returncode, "elapsed_s": round(time.time() - t0, 2)}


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
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    assets = build_all_gate_e_assets()
    synced = sync_gate_e_assets()
    mod_info = f4.compile_qa_mod()

    res_classic = _launch_gate_e(mod_info, RUN_CLASSIC, "gate_c6_humanoid_v7", slim=False)
    if res_classic["returncode"] != 0:
        raise RuntimeError(f"Gate E Classic run failed: {res_classic}")

    res_slim = _launch_gate_e(mod_info, RUN_SLIM, "gate_e_humanoid_slim_v1", slim=True)
    if res_slim["returncode"] != 0:
        raise RuntimeError(f"Gate E Slim run failed: {res_slim}")

    # Copy logs & telemetry
    shutil.copy2(RUN_CLASSIC / "logs/latest.log", OUT_DIR / "forge_classic_latest.log")
    shutil.copy2(RUN_SLIM / "logs/latest.log", OUT_DIR / "forge_slim_latest.log")
    rows_c = [json.loads(ln) for ln in (RUN_CLASSIC / "gatee_qa_telemetry.jsonl").read_text(encoding="utf-8").splitlines() if ln.strip()]
    rows_s = [json.loads(ln) for ln in (RUN_SLIM / "gatee_qa_telemetry.jsonl").read_text(encoding="utf-8").splitlines() if ln.strip()]
    frames_c = RUN_CLASSIC / "gatee-qa-frames"
    frames_s = RUN_SLIM / "gatee-qa-frames"

    sample = Image.open(frames_c / rows_c[0]["file"]).convert("RGB")
    w_e, h_e = sample.size[0] & ~1, sample.size[1] & ~1
    font_hud, font_sm = _load_font(18), _load_font(14)

    import imageio_ffmpeg
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
    slow_mp4 = OUT_DIR / "gate_e_skinlayers3d_v1_in_game_slow_025x.mp4"
    rt_mp4 = OUT_DIR / "gate_e_skinlayers3d_v1_in_game_realtime_1x.mp4"

    def open_wr(dest: Path):
        return subprocess.Popen(
            [ffmpeg_exe, "-y", "-f", "rawvideo", "-vcodec", "rawvideo", "-s", f"{w_e}x{h_e}", "-pix_fmt", "rgb24",
             "-r", "20", "-i", "-", "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "17", "-movflags", "+faststart", str(dest)],
            stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
        )

    ff_s, ff_r = open_wr(slow_mp4), open_wr(rt_mp4)
    sf = rf = 0
    for rows_set, fdir in ((rows_c, frames_c), (rows_s, frames_s)):
        for j, r in enumerate(rows_set):
            fp = fdir / r["file"]
            if not fp.exists() or fp.stat().st_size < 1024:
                continue
            im = Image.open(fp).convert("RGB").crop((0, 0, w_e, h_e))
            ff_s.stdin.write(_annotate_frame(im, r, font_hud, font_sm).tobytes())
            sf += 1
            if j % 4 == 0:
                ff_r.stdin.write(_annotate_frame(im, r, font_hud, font_sm, speed_override="Tempo Real 1.0x").tobytes())
                rf += 1
    ff_s.stdin.close(); ff_s.wait()
    ff_r.stdin.close(); ff_r.wait()

    def pick(rows_set, fdir, pred, frac=0.5):
        m = [r for r in rows_set if pred(r) and (fdir / r["file"]).exists() and (fdir / r["file"]).stat().st_size >= 1024]
        return m[min(len(m) - 1, int(len(m) * frac))] if m else None

    # Sheet 1 (2x4 = 8): Classic 4px Full Opt-In Matrix
    sh1 = OUT_DIR / "prancha_01_skin3d_classic_matriz.png"
    _build_grid_sheet(
        "Gate E - Skin Layers 3D Opt-In (Classic 4px): OFF vs ON Completo, Articulacao, Parcial & Armadura Ferro",
        [
            ("Skin 3D OFF (Base v7)", pick(rows_c, frames_c, lambda r: r["skin_mode"] == "off")),
            ("Skin 3D ON (Frente)", pick(rows_c, frames_c, lambda r: r["skin_mode"] == "full" and r["cam"] == "front")),
            ("Skin 3D ON (3/4 Haori 3D)", pick(rows_c, frames_c, lambda r: r["skin_mode"] == "full" and r["clip_key"] == "idle" and r["cam"] == "front_right_3_4" and r["kit"] == "none")),
            ("Skin 3D ON (Costas Haori 3D)", pick(rows_c, frames_c, lambda r: r["skin_mode"] == "full" and r["cam"] == "back")),
            ("Skin 3D ON: Corrida (Artic.)", pick(rows_c, frames_c, lambda r: r["clip_key"] == "run_loop", 0.35)),
            ("Skin 3D ON: Espada Combate", pick(rows_c, frames_c, lambda r: r["clip_key"] == "basic_sword_swing", 0.45)),
            ("Skin 3D Parcial (Cabeca+Torso)", pick(rows_c, frames_c, lambda r: r["skin_mode"] == "partial_ht")),
            ("Skin 3D ON + Ferro (0 Z-Fight)", pick(rows_c, frames_c, lambda r: r["kit"] == "iron")),
        ],
        cols=4, crop=(260, 45, 1020, 695), tw=400, th=342, frames_dir=frames_c, font_hud=font_hud, font_sm=font_sm, out_path=sh1,
    )

    # Sheet 2 (1x4 = 4): Slim 3px Silhouette + Skin Layers 3D ON
    sh2 = OUT_DIR / "prancha_02_skin3d_slim_3px.png"
    _build_grid_sheet(
        "Gate E - Silhueta Slim (Bracos 3px) + Skin Layers 3D ON (Compartilhando os 40 Clipes v7!)",
        [
            ("Slim 3px + 3D: Frente", pick(rows_s, frames_s, lambda r: r["cam"] == "front")),
            ("Slim 3px + 3D: 3/4 Frontal", pick(rows_s, frames_s, lambda r: r["clip_key"] == "idle" and r["cam"] == "front_right_3_4")),
            ("Slim 3px + 3D: Costas", pick(rows_s, frames_s, lambda r: r["cam"] == "back")),
            ("Slim 3px + 3D: Corrida", pick(rows_s, frames_s, lambda r: r["clip_key"] == "run_loop", 0.35)),
        ],
        cols=4, crop=(260, 45, 1020, 695), tw=400, th=342, frames_dir=frames_s, font_hud=font_hud, font_sm=font_sm, out_path=sh2,
    )

    real_errs = []
    for lp in (OUT_DIR / "forge_classic_latest.log", OUT_DIR / "forge_slim_latest.log"):
        for ln in lp.read_text(encoding="utf-8", errors="replace").splitlines():
            if ("FATAL" in ln or "ERROR" in ln or "Exception" in ln) and "RealmsClient" not in ln and "SignedJWT" not in ln:
                real_errs.append(ln)

    summary = {
        "assets": assets, "synced": synced,
        "runs": {"classic": res_classic, "slim": res_slim},
        "slow_mp4": {"frames": sf, "duration_s": round(sf / 20.0, 2), "bytes": slow_mp4.stat().st_size},
        "rt_mp4": {"frames": rf, "duration_s": round(rf / 20.0, 2), "bytes": rt_mp4.stat().st_size},
        "unexpected_log_errors": real_errs[:10],
    }
    (OUT_DIR / "gate_e_qa_summary.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")
    val = validate_manifest()
    print("GATE_E_FORGE_QA_DONE:", json.dumps({"slow": summary["slow_mp4"], "rt": summary["rt_mp4"], "errs": len(real_errs), "manifest": val}, indent=2))


if __name__ == "__main__":
    main()
