"""
F4 Forge Isolated QA Runner for Frente D Spear v6.
Builds standalone QA mod `labdspearqa.jar` using cached Forge 1.20.1-47.4.10
and GeckoLib 4.8.4 (no edits to ClientModEvents, registrars, build.gradle, or production resources),
runs headless-automated real Forge client into disposable `run/spear-qa/`,
captures continuous 20 FPS frames + telemetry JSONL, and encodes 20 FPS MP4 + contact sheet.
"""

from __future__ import annotations

import json
import os
import shutil
import subprocess
import time
import zipfile
from pathlib import Path
from typing import Any

from PIL import Image, ImageDraw

from d9_rig_and_weapons import sha256_file
from d12_rig_spear_v6 import (
    DESIGN_LAB_V6_DIR,
    F0_V6_DIR,
    F4_V6_DIR,
    METRICS_V6_DIR,
)

REPO_ROOT = Path(__file__).resolve().parents[2]
QA_MOD_DIR = REPO_ROOT / "tools/lab_d_qa/forge_spear_qa"
QA_RUN_DIR = REPO_ROOT / "run/spear-qa"

GECKO_MAPPED_JAR = Path(
    r"C:\Users\joaop\.gradle\caches\forge_gradle\deobf_dependencies\maven\modrinth\geckolib\aC5KMoNg_mapped_official_1.20.1\geckolib-aC5KMoNg_mapped_official_1.20.1.jar"
)
PLAYERANIM_MAPPED_JAR = Path(
    r"C:\Users\joaop\.gradle\caches\forge_gradle\deobf_dependencies\maven\modrinth\playeranimator\1.0.2-rc1+1.20-forge_mapped_official_1.20.1\playeranimator-1.0.2-rc1+1.20-forge_mapped_official_1.20.1.jar"
)
CLOTH_MAPPED_JAR = Path(
    r"C:\Users\joaop\.gradle\caches\forge_gradle\deobf_dependencies\maven\modrinth\cloth-config\11.1.136+forge_mapped_official_1.20.1\cloth-config-11.1.136+forge_mapped_official_1.20.1.jar"
)
FORGE_USERDEV_JAR = Path(
    r"C:\Users\joaop\.gradle\caches\forge_gradle\maven_downloader\net\minecraftforge\forge\1.20.1-47.4.10\forge-1.20.1-47.4.10-userdev.jar"
)
ASSETS_DIR = Path(r"C:\Users\joaop\.gradle\caches\forge_gradle\assets")
BASE_CP_FILE = REPO_ROOT / "build/classpath/runClient_minecraftClasspath.txt"


def sync_v6_assets_into_qa_mod() -> dict[str, Any]:
    res_assets = QA_MOD_DIR / "resources/assets/labdspearqa"
    (res_assets / "geo").mkdir(parents=True, exist_ok=True)
    (res_assets / "animations").mkdir(parents=True, exist_ok=True)
    (res_assets / "textures/entity").mkdir(parents=True, exist_ok=True)

    src_geo = DESIGN_LAB_V6_DIR / "ag_d_v6_spear.export.geo.json"
    src_anim = DESIGN_LAB_V6_DIR / "ag_d_v6_spear.animation.json"
    src_tex = F0_V6_DIR / "ag_d_combatant_v6_spear_texture.png"

    dst_geo = res_assets / "geo/ag_d_v6_spear.geo.json"
    dst_anim = res_assets / "animations/ag_d_v6_spear.animation.json"
    dst_tex = res_assets / "textures/entity/ag_d_combatant_v6_spear.png"

    shutil.copy2(src_geo, dst_geo)
    shutil.copy2(src_anim, dst_anim)
    shutil.copy2(src_tex, dst_tex)

    return {
        "geo": {"src": str(src_geo), "dst": str(dst_geo), "sha256": sha256_file(dst_geo), "bytes": dst_geo.stat().st_size},
        "animation": {"src": str(src_anim), "dst": str(dst_anim), "sha256": sha256_file(dst_anim), "bytes": dst_anim.stat().st_size},
        "texture": {"src": str(src_tex), "dst": str(dst_tex), "sha256": sha256_file(dst_tex), "bytes": dst_tex.stat().st_size},
    }


def compile_qa_mod() -> dict[str, Any]:
    classes_dir = QA_MOD_DIR / "classes"
    resources_dir = QA_MOD_DIR / "resources"
    build_dir = QA_MOD_DIR / "build"
    if classes_dir.exists():
        shutil.rmtree(classes_dir)
    classes_dir.mkdir(parents=True, exist_ok=True)
    build_dir.mkdir(parents=True, exist_ok=True)

    cp_entries = [p.strip() for p in BASE_CP_FILE.read_text(encoding="utf-8").splitlines() if p.strip()]
    compile_cp = [Path(p).as_posix() for p in (cp_entries + [str(GECKO_MAPPED_JAR)])]
    java_files = sorted(str(p) for p in (QA_MOD_DIR / "src").rglob("*.java"))
    javac_exe = shutil.which("javac") or "javac"

    cp_argfile = build_dir / "javac_args.txt"
    cp_str = ";".join(compile_cp)
    cp_argfile.write_text(f'-cp\n"{cp_str}"\n', encoding="utf-8")

    cmd = [
        javac_exe,
        "-source", "17",
        "-target", "17",
        "-encoding", "UTF-8",
        "-d", str(classes_dir),
        f"@{cp_argfile}",
        *java_files,
    ]
    res = subprocess.run(cmd, capture_output=True, text=True)
    if res.returncode != 0:
        raise RuntimeError(f"javac failed:\nSTDOUT:\n{res.stdout}\nSTDERR:\n{res.stderr}")

    jar_path = build_dir / "labdspearqa.jar"
    with zipfile.ZipFile(jar_path, "w", zipfile.ZIP_DEFLATED) as zf:
        for base in (classes_dir, resources_dir):
            for f in sorted(base.rglob("*")):
                if f.is_file():
                    zf.write(f, f.relative_to(base).as_posix())

    return {
        "jar_path": str(jar_path.relative_to(REPO_ROOT)),
        "jar_bytes": jar_path.stat().st_size,
        "jar_sha256": sha256_file(jar_path),
        "java_files": [Path(p).name for p in java_files],
        "classes_dir": str(classes_dir),
        "resources_dir": str(resources_dir),
    }


def stage_and_run_forge_client(mod_info: dict[str, Any], timeout_s: int = 100) -> dict[str, Any]:
    if QA_RUN_DIR.exists():
        shutil.rmtree(QA_RUN_DIR)
    (QA_RUN_DIR / "mods").mkdir(parents=True, exist_ok=True)

    # Copy ONLY GeckoLib into disposable mods/ (avoiding duplicate module layer conflicts)
    shutil.copy2(GECKO_MAPPED_JAR, QA_RUN_DIR / "mods" / GECKO_MAPPED_JAR.name)

    # Pre-configure silent clean options.txt for deterministic rendering
    (QA_RUN_DIR / "options.txt").write_text(
        "\n".join([
            "onboardAccessibility:false",
            "tutorialStep:none",
            "narrator:0",
            "soundCategory_master:0.0",
            "renderDistance:6",
            "simulationDistance:6",
            "fov:0.0",
            "maxFps:60",
            "pauseOnLostFocus:false",
            "fullscreen:false",
            "overrideWidth:1280",
            "overrideHeight:720",
        ]) + "\n",
        encoding="utf-8",
    )

    cp_entries = [p.strip() for p in BASE_CP_FILE.read_text(encoding="utf-8").splitlines() if p.strip()]
    module_prefixes = ("bootstraplauncher", "securejarhandler", "asm-commons", "asm-util", "asm-analysis", "asm-tree", "asm-", "JarJarFileSystems")
    module_jars = [p for p in cp_entries if Path(p).name.startswith(module_prefixes)]
    # Pass base Minecraft+Forge classpath ONLY (mods/ discovers geckolib + JarInJar mclib cleanly without duplicates)
    legacy_cp_file = QA_RUN_DIR / "qa_legacy_classpath.txt"
    legacy_cp_file.write_text("\n".join(cp_entries) + "\n", encoding="utf-8")

    # Parse exact official props/opens from Forge userdev config.json
    with zipfile.ZipFile(FORGE_USERDEV_JAR) as zf:
        cfg = json.loads(zf.read("config.json"))["runs"]["client"]

    jvm_args = []
    for a in cfg["jvmArgs"]:
        if a == "{modules}":
            jvm_args.append(";".join(module_jars))
        else:
            jvm_args.append(a)

    ignore_list = cfg["props"]["ignoreList"]
    merge_modules = cfg["props"]["mergeModules"]

    java_exe = shutil.which("java") or "java"
    cmd = [
        java_exe,
        "-Xms512m",
        "-Xmx2G",
        "-XX:+UseG1GC",
        *jvm_args,
        f"-DlegacyClassPath.file={legacy_cp_file}",
        f"-DignoreList={ignore_list}",
        f"-DmergeModules={merge_modules}",
        "-Dforge.enableGameTest=false",
        "-Dmixin.env.remapRefMap=true",
        f"-Dmixin.env.refMapRemappingFile={(REPO_ROOT / 'build/createSrgToMcp/output.srg').as_posix()}",
        "-Dlabd.spearQa.auto=true",
        "-cp", ";".join(cp_entries),
        cfg["main"],
        "--launchTarget", "forgeclientuserdev",
        "--version", "MOD_DEV",
        "--assetIndex", "5",
        "--assetsDir", str(ASSETS_DIR),
        "--gameDir", str(QA_RUN_DIR),
        "--fml.forgeVersion", "47.4.10",
        "--fml.mcVersion", "1.20.1",
        "--fml.forgeGroup", "net.minecraftforge",
        "--fml.mcpVersion", "20230612.114412",
        "--width", "1280",
        "--height", "720",
    ]

    env = os.environ.copy()
    # Strictly load ONLY labdspearqa — NEVER bleachmod or production ClientModEvents
    env["MOD_CLASSES"] = f"labdspearqa%%{mod_info['classes_dir']};labdspearqa%%{mod_info['resources_dir']}"
    env["MCP_MAPPINGS"] = "official_1.20.1"

    t0 = time.time()
    proc = subprocess.run(cmd, cwd=str(QA_RUN_DIR), env=env, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=timeout_s)
    elapsed = round(time.time() - t0, 2)

    return {
        "returncode": proc.returncode,
        "elapsed_s": elapsed,
        "stdout_tail": "\n".join((proc.stdout or "").splitlines()[-40:]),
        "stderr_tail": "\n".join((proc.stderr or "").splitlines()[-40:]),
        "run_dir": str(QA_RUN_DIR),
    }


def package_forge_evidence(run_res: dict[str, Any]) -> dict[str, Any]:
    frames_dir = QA_RUN_DIR / "spear-qa-frames"
    telem_file = QA_RUN_DIR / "forge_qa_telemetry.jsonl"
    log_file = QA_RUN_DIR / "logs/latest.log"

    F4_V6_DIR.mkdir(parents=True, exist_ok=True)
    frame_paths = sorted(frames_dir.glob("frame_*.png")) if frames_dir.exists() else []
    telem_rows = []
    if telem_file.exists():
        for line in telem_file.read_text(encoding="utf-8").splitlines():
            if line.strip():
                telem_rows.append(json.loads(line))

    mp4_info: dict[str, Any] = {}
    sheet_path_out: str | None = None

    if frame_paths:
        import imageio_ffmpeg
        ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
        out_mp4 = F4_V6_DIR / "forge_spear_v6_qa_20fps.mp4"

        sample = Image.open(frame_paths[0]).convert("RGB")
        w, h = sample.size
        w_e = w if w % 2 == 0 else w - 1
        h_e = h if h % 2 == 0 else h - 1

        cmd = [
            ffmpeg_exe, "-y",
            "-f", "rawvideo", "-vcodec", "rawvideo",
            "-s", f"{w_e}x{h_e}", "-pix_fmt", "rgb24",
            "-r", "20", "-i", "-",
            "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "18",
            str(out_mp4),
        ]
        proc = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        telem_by_file = {r["file"]: r for r in telem_rows}

        for fp in frame_paths:
            im = Image.open(fp).convert("RGB")
            if im.size != (w_e, h_e):
                im = im.crop((0, 0, w_e, h_e))
            dr = ImageDraw.Draw(im)
            info = telem_by_file.get(fp.name, {})
            lbl = (
                f"Forge 1.20.1 / GeckoLib 4.8.4 | v6 | tick {info.get('tick', '?')} | "
                f"phase={info.get('phase', '?')} | anim={info.get('gecko_anim', '?')} | "
                f"cam={info.get('cam', '?')} | onGround={info.get('on_ground', '?')}"
            )
            dr.rectangle((0, 0, w_e, 30), fill=(16, 20, 28))
            dr.text((12, 8), lbl, fill=(240, 210, 95))
            proc.stdin.write(im.tobytes())

        proc.stdin.close()
        proc.wait()
        mp4_info = {
            "path": str(out_mp4.relative_to(REPO_ROOT)),
            "bytes": out_mp4.stat().st_size,
            "sha256": sha256_file(out_mp4),
            "frames": len(frame_paths),
            "fps": 20,
            "duration_s": round(len(frame_paths) / 20.0, 2),
        }

        # Build 16-frame highlights contact sheet picking nearest captured frame per target tick
        key_ticks = [12, 24, 34, 48, 60, 72, 86, 102, 114, 132, 142, 178, 198, 210, 240, 266]
        picks: list[Path] = []
        if telem_rows:
            for wt in key_ticks:
                best = min(telem_rows, key=lambda r: abs(int(r.get("tick", 0)) - wt))
                fp = frames_dir / best["file"]
                if fp.exists() and fp not in picks:
                    picks.append(fp)
        for fp in frame_paths:
            if len(picks) >= 16:
                break
            if fp not in picks:
                picks.append(fp)
        picks = picks[:16]
        cw, ch = 560, 315
        cols = 4
        rows_n = (len(picks) + cols - 1) // cols
        hdr = 44
        sheet = Image.new("RGB", (cols * cw, rows_n * (ch + 34) + hdr), (15, 19, 27))
        sdr = ImageDraw.Draw(sheet)
        sdr.text((14, 14), "Minecraft Forge 1.20.1 (47.4.10) + GeckoLib 4.8.4 | Spear v6 Isolated Harness — Combat, Loco, Interrupt & F5", fill=(120, 220, 255))
        for idx, fp in enumerate(picks):
            r_i, c_i = divmod(idx, cols)
            im = Image.open(fp).convert("RGB").resize((cw, ch), Image.Resampling.LANCZOS)
            info = telem_by_file.get(fp.name, {})
            hdr_c = Image.new("RGB", (cw, ch + 34), (20, 25, 34))
            hdr_c.paste(im, (0, 34))
            cd = ImageDraw.Draw(hdr_c)
            cd.text((8, 10), f"t={info.get('tick', idx)} | {info.get('phase', '')} | {info.get('cam', '')}", fill=(240, 210, 95))
            sheet.paste(hdr_c, (c_i * cw, hdr + r_i * (ch + 34)))
        sp = F4_V6_DIR / "forge_spear_v6_contact_sheet.png"
        sheet.save(sp)
        sheet_path_out = str(sp.relative_to(REPO_ROOT))

    # Archive logs & telemetry into F4_V6_DIR
    if telem_file.exists():
        shutil.copy2(telem_file, F4_V6_DIR / "forge_qa_telemetry.jsonl")
    if log_file.exists():
        shutil.copy2(log_file, F4_V6_DIR / "forge_latest.log")

    # Summary checks
    log_text = log_file.read_text(encoding="utf-8", errors="replace") if log_file.exists() else ""
    summary = {
        "returncode": run_res["returncode"],
        "elapsed_s": run_res["elapsed_s"],
        "captured_frames": len(frame_paths),
        "telemetry_rows": len(telem_rows),
        "unique_gecko_anims_played": sorted({r.get("gecko_anim", "") for r in telem_rows}),
        "phases_observed": sorted({r.get("phase", "") for r in telem_rows}),
        "mp4": mp4_info,
        "contact_sheet": sheet_path_out,
        "had_exception_in_log": ("FATAL" in log_text or "Exception" in log_text and "LabD Spear QA: Completed" not in log_text),
        "completed_marker_in_log": ("LabD Spear QA: Completed all 281 ticks cleanly" in log_text),
    }
    return summary


def run_f4_forge_qa() -> dict[str, Any]:
    assets_info = sync_v6_assets_into_qa_mod()
    mod_info = compile_qa_mod()
    run_res = stage_and_run_forge_client(mod_info)
    ev = package_forge_evidence(run_res)
    out = {"assets": assets_info, "mod_build": mod_info, "run": run_res, "evidence": ev}
    METRICS_V6_DIR.mkdir(parents=True, exist_ok=True)
    (METRICS_V6_DIR / "v6_forge_qa_results.json").write_text(json.dumps(out, indent=2), encoding="utf-8")
    return out


if __name__ == "__main__":
    res = run_f4_forge_qa()
    print("FORGE QA COMPLETE:")
    print(json.dumps(res["evidence"], indent=2))
