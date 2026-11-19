"""
D19 Trilha A (Gate A): Reproducible Performance Baseline & Diagnostic Method on Forge 1.20.1 + GeckoLib 4.8.4 (Isolated Harness)
- Preserves v3..v11 untouched.
- Fixed configuration across all scenarios: 1280x720, renderDistance=6, simulationDistance=6,
  FOV=50, maxFps=260, enableVsync=false, graphicsMode=1 (Fancy), warmup=120t (~6s), measure=200t (~10s).
- Strictly avoids fake GPU/FPS claims when PresentMon lacks ETW elevation (`SeSystemProfilePrivilege`);
  reports real JVM RenderTick frame times (p50/p95/p99/mean/min/max), process CPU %, CPU time,
  heap/non-heap/GC deltas, working set MB, and 3-rep medians + ranges + outliers.
- Also tests static/lossless collinear keyframe pruning cost & isolated Skin Layers 3D load check (`S6_skinlayers_on`).
"""

from __future__ import annotations

import argparse
import hashlib
import json
import os
import shutil
import statistics
import subprocess
import sys
import time
import zipfile
from pathlib import Path
from typing import Any

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))

from d9_rig_and_weapons import sha256_file
from d12_qa_spear_v6 import _draw_banner
import f4_forge_spear_qa as f4

REPO_ROOT = Path(__file__).resolve().parents[2]
GATE_A_DIR = REPO_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261119-gate-a-perf-baseline"
RAW_DIR = GATE_A_DIR / "raw_runs"
SHOTS_DIR = GATE_A_DIR / "screenshots_verificacao"
CHARTS_DIR = GATE_A_DIR / "graficos_e_pranchas"
TELEM_DIR = GATE_A_DIR / "telemetria"

SKINLAYERS_JAR = REPO_ROOT / "build/visual-lab/downloads/skinlayers3d-forge-1.11.4-mc1.20.1.jar"
V11_ANIM_PATH = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261119_spear_v11/ag_d_v11_spear.animation.json"
V11_GEO_PATH = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261119_spear_v11/ag_d_v11_spear.export.geo.json"

BENCH_RUN_DIR = REPO_ROOT / "run/perf-bench-gate-a"

SCENARIOS = [
    ("S1_no_animation", False, "0 entidades GeckoLib (mundo plano + observador)"),
    ("S2_guard_idle", False, "1 entidade v11 em loop continuo spear_guard_idle"),
    ("S3_run_loop", False, "1 entidade v11 em loop continuo run_loop"),
    ("S4_combo_chain", False, "1 entidade v11 em ciclo continuo combo_1..combo_5"),
    ("S5_multi_16", False, "16 entidades v11 animadas simultaneamente (368 bones / 2016 cubos)"),
    ("S6_skinlayers_off", False, "Jogador 3a pessoa visivel com Skin Layers 3D AUSENTE"),
    ("S6_skinlayers_on", True, "Jogador 3a pessoa visivel com skinlayers3d-1.11.4-mc1.20.1 ATIVO"),
]


def analyze_v11_animation_complexity() -> dict[str, Any]:
    """Static keyframe & bone inventory + lossless collinearity measurement (without modifying v11)."""
    anim_doc = json.loads(V11_ANIM_PATH.read_text(encoding="utf-8"))["animations"]
    geo_doc = json.loads(V11_GEO_PATH.read_text(encoding="utf-8"))
    bones = geo_doc["minecraft:geometry"][0]["bones"]
    cubes = sum(len(b.get("cubes", [])) for b in bones)

    total_kf = 0
    collinear_kf = 0
    clip_stats = {}

    for cname, cobj in anim_doc.items():
        ckf = 0
        ccol = 0
        cbones = cobj.get("bones", {})
        for bdata in cbones.values():
            for chan in ("rotation", "position"):
                series = bdata.get(chan)
                if not isinstance(series, dict):
                    continue
                items = sorted((float(tk), val) for tk, val in series.items())
                ckf += len(items)
                if len(items) >= 3:
                    for idx in range(1, len(items) - 1):
                        t0, v0 = items[idx - 1]
                        t1, v1 = items[idx]
                        t2, v2 = items[idx + 1]
                        if isinstance(v0, list) and isinstance(v1, list) and isinstance(v2, list) and (t2 - t0) > 1e-6:
                            alpha = (t1 - t0) / (t2 - t0)
                            max_err = max(abs(v1[j] - (v0[j] + (v2[j] - v0[j]) * alpha)) for j in range(3))
                            if max_err <= 0.001:
                                ccol += 1
        total_kf += ckf
        collinear_kf += ccol
        clip_stats[cname.replace("animation.combatant.", "")] = {
            "length_s": cobj.get("animation_length"),
            "animated_bones": len(cbones),
            "total_keyframes": ckf,
            "collinear_le_0_001_deg": ccol,
        }

    return {
        "geo_bones": len(bones),
        "geo_cubes": cubes,
        "geo_bytes": V11_GEO_PATH.stat().st_size,
        "anim_bytes": V11_ANIM_PATH.stat().st_size,
        "total_keyframes_all_15_clips": total_kf,
        "strictly_collinear_le_0_001": collinear_kf,
        "collinear_pct": round(100.0 * collinear_kf / max(1, total_kf), 2),
        "clips": clip_stats,
    }


def run_single_perf_rep(scenario: str, rep_idx: int, with_skinlayers: bool, mod_info: dict[str, Any], qa_ver: str = "v11") -> dict[str, Any]:
    if BENCH_RUN_DIR.exists():
        shutil.rmtree(BENCH_RUN_DIR)
    (BENCH_RUN_DIR / "mods").mkdir(parents=True, exist_ok=True)
    shutil.copy2(f4.GECKO_MAPPED_JAR, BENCH_RUN_DIR / "mods" / f4.GECKO_MAPPED_JAR.name)
    if with_skinlayers:
        assert SKINLAYERS_JAR.exists(), f"Missing {SKINLAYERS_JAR}"
        shutil.copy2(SKINLAYERS_JAR, BENCH_RUN_DIR / "mods" / SKINLAYERS_JAR.name)

    (BENCH_RUN_DIR / "options.txt").write_text(
        "\n".join([
            "onboardAccessibility:false",
            "tutorialStep:none",
            "narrator:0",
            "soundCategory_master:0.0",
            "renderDistance:6",
            "simulationDistance:6",
            "graphicsMode:1",
            "renderClouds:\"false\"",
            "enableVsync:false",
            "maxFps:260",
            "fov:0.0",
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
    legacy_cp_file = BENCH_RUN_DIR / "qa_legacy_classpath.txt"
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
        f"-Dlabd.spearQa.version={qa_ver}",
        f"-Dlabd.perfBench.scenario={scenario}",
        "-Dlabd.perfBench.warmupTicks=120",
        "-Dlabd.perfBench.measureTicks=200",
        "-cp", ";".join(cp_entries), cfg["main"],
        "--launchTarget", "forgeclientuserdev", "--version", "MOD_DEV",
        "--assetIndex", "5", "--assetsDir", str(f4.ASSETS_DIR),
        "--gameDir", str(BENCH_RUN_DIR),
        "--fml.forgeVersion", "47.4.10", "--fml.mcVersion", "1.20.1",
        "--fml.forgeGroup", "net.minecraftforge", "--fml.mcpVersion", "20230612.114412",
        "--width", "1280", "--height", "720",
    ]
    env = os.environ.copy()
    env["MOD_CLASSES"] = f"labdspearqa%%{mod_info['classes_dir']};labdspearqa%%{mod_info['resources_dir']}"
    env["MCP_MAPPINGS"] = "official_1.20.1"

    t0 = time.time()
    proc = subprocess.run(cmd, cwd=str(BENCH_RUN_DIR), env=env, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=240)
    elapsed = round(time.time() - t0, 2)

    run_out_dir = RAW_DIR / f"{scenario}_rep{rep_idx}"
    run_out_dir.mkdir(parents=True, exist_ok=True)
    SHOTS_DIR.mkdir(parents=True, exist_ok=True)

    log_src = BENCH_RUN_DIR / "logs/latest.log"
    if log_src.exists():
        shutil.copy2(log_src, run_out_dir / "latest.log")
    csv_src = BENCH_RUN_DIR / "perf_bench_ticks.csv"
    if csv_src.exists():
        shutil.copy2(csv_src, run_out_dir / "perf_bench_ticks.csv")
    json_src = BENCH_RUN_DIR / "perf_bench_result.json"
    bench_data: dict[str, Any] = {}
    if json_src.exists():
        bench_data = json.loads(json_src.read_text(encoding="utf-8"))
        shutil.copy2(json_src, run_out_dir / "perf_bench_result.json")
    png_src = BENCH_RUN_DIR / f"perf_verify_{scenario}.png"
    png_dst = SHOTS_DIR / f"verify_{scenario}_rep{rep_idx}.png"
    if png_src.exists():
        shutil.copy2(png_src, png_dst)

    log_txt = (run_out_dir / "latest.log").read_text(encoding="utf-8", errors="replace") if (run_out_dir / "latest.log").exists() else ""
    real_err = [
        ln for ln in log_txt.splitlines()
        if ("FATAL" in ln or "ERROR" in ln or "Exception" in ln)
        and "RealmsClient" not in ln and "SignedJWT" not in ln and "AuthenticationUnavailableException" not in ln
        and "MinecraftClientException" not in ln and "#errorref" not in ln and "JsonSyntaxException" not in ln
        and "IllegalStateException: Expected BEGIN_OBJECT" not in ln and "Failed to parse into SignedJWT" not in ln
        and "SimpleCommentedConfig" not in ln and "ForgeConfigSpec" not in ln
    ]

    return {
        "scenario": scenario,
        "rep": rep_idx,
        "with_skinlayers": with_skinlayers,
        "returncode": proc.returncode,
        "elapsed_total_s": elapsed,
        "completed_ok": bool(proc.returncode == 0 and bench_data),
        "unexpected_log_errors": real_err[:12],
        "screenshot": str(png_dst.relative_to(REPO_ROOT)) if png_dst.exists() else None,
        "metrics": bench_data,
    }


def _aggregate_reps(reps: list[dict[str, Any]]) -> dict[str, Any]:
    ok_reps = [r for r in reps if r["completed_ok"]]
    if not ok_reps:
        return {"status": "FAIL", "ok_reps": 0, "total_reps": len(reps), "errors": [r["unexpected_log_errors"] for r in reps]}

    def stats_for(vals: list[float]) -> dict[str, Any]:
        s = sorted(vals)
        med = statistics.median(s)
        # Outlier check via relative > 20% from median or IQR when >= 3 values
        outliers = [round(v, 3) for v in vals if med > 0 and abs(v - med) / med > 0.20]
        return {
            "values": [round(v, 3) for v in vals],
            "median": round(med, 3),
            "min": round(min(s), 3),
            "max": round(max(s), 3),
            "outliers_gt_20pct": outliers,
        }

    return {
        "status": "PASS",
        "ok_reps": len(ok_reps),
        "total_reps": len(reps),
        "gecko_entity_count": ok_reps[0]["metrics"].get("gecko_entity_count"),
        "skinlayers3d_loaded": ok_reps[0]["metrics"].get("skinlayers3d_loaded"),
        "wall_duration_s": stats_for([float(r["metrics"]["wall_duration_s"]) for r in ok_reps]),
        "render_frames_total": stats_for([float(r["metrics"]["render_frames_total"]) for r in ok_reps]),
        "frame_time_p50_ms": stats_for([float(r["metrics"]["jvm_rendertick_frame_time_ms"]["p50"]) for r in ok_reps]),
        "frame_time_p95_ms": stats_for([float(r["metrics"]["jvm_rendertick_frame_time_ms"]["p95"]) for r in ok_reps]),
        "frame_time_p99_ms": stats_for([float(r["metrics"]["jvm_rendertick_frame_time_ms"]["p99"]) for r in ok_reps]),
        "frame_time_mean_ms": stats_for([float(r["metrics"]["jvm_rendertick_frame_time_ms"]["mean"]) for r in ok_reps]),
        "cpu_pct_mean": stats_for([float(r["metrics"]["process_cpu_pct_mean"]) for r in ok_reps]),
        "heap_used_max_mb": stats_for([float(r["metrics"]["heap_used_mb_max"]) for r in ok_reps]),
        "gc_count_delta": stats_for([float(r["metrics"]["gc_count_delta"]) for r in ok_reps]),
        "gc_time_ms_delta": stats_for([float(r["metrics"]["gc_time_ms_delta"]) for r in ok_reps]),
    }


def _render_charts_and_sheet(summaries: dict[str, dict[str, Any]]) -> list[str]:
    from PIL import ImageFont

    CHARTS_DIR.mkdir(parents=True, exist_ok=True)
    ok_names = [k for k, v in summaries.items() if v.get("status") == "PASS"]
    p50s = [summaries[k]["frame_time_p50_ms"]["median"] for k in ok_names]
    p95s = [summaries[k]["frame_time_p95_ms"]["median"] for k in ok_names]
    cpus = [summaries[k]["cpu_pct_mean"]["median"] for k in ok_names]

    W, H = 1360, 560
    chart = Image.new("RGB", (W, H), (18, 22, 30))
    dr = ImageDraw.Draw(chart)
    font = ImageFont.load_default()

    dr.text((22, 16), "Gate A Baseline Forge 1.20.1 + GeckoLib 4.8.4 - Mediana de 3 Reps (Menor = Melhor)", fill=(160, 225, 255), font=font)

    def draw_panel(x0: int, title: str, series_a: list[float], series_b: list[float] | None, label_a: str, label_b: str, unit: str) -> None:
        px, py, pw, ph = x0, 52, 620, 410
        dr.rectangle([px, py, px + pw, py + ph], outline=(55, 68, 90), fill=(24, 29, 40))
        dr.text((px + 12, py + 10), title, fill=(230, 236, 245), font=font)
        if not ok_names:
            return
        max_v = max(max(series_a), max(series_b) if series_b else 0.0, 1.0) * 1.15
        gx0, gy0, gx1, gy1 = px + 58, py + 44, px + pw - 20, py + ph - 76
        dr.line([gx0, gy1, gx1, gy1], fill=(120, 130, 150), width=1)
        dr.line([gx0, gy0, gx0, gy1], fill=(120, 130, 150), width=1)
        for step in range(5):
            yv = max_v * step / 4.0
            yy = int(gy1 - (gy1 - gy0) * (step / 4.0))
            dr.line([gx0, yy, gx1, yy], fill=(40, 48, 62), width=1)
            dr.text((px + 8, yy - 6), f"{yv:.1f}", fill=(160, 175, 195), font=font)

        slot = (gx1 - gx0) / max(1, len(ok_names))
        for i, name in enumerate(ok_names):
            cx = gx0 + slot * (i + 0.5)
            if series_b is not None:
                bw = max(10, int(slot * 0.30))
                h_a = int((gy1 - gy0) * (series_a[i] / max_v))
                h_b = int((gy1 - gy0) * (series_b[i] / max_v))
                dr.rectangle([int(cx - bw - 2), gy1 - h_a, int(cx - 2), gy1], fill=(78, 201, 176))
                dr.rectangle([int(cx + 2), gy1 - h_b, int(cx + 2 + bw), gy1], fill=(206, 145, 120))
                dr.text((int(cx - bw - 2), max(gy0, gy1 - h_a - 14)), f"{series_a[i]:.1f}", fill=(140, 245, 220), font=font)
                dr.text((int(cx + 2), max(gy0, gy1 - h_b - 14)), f"{series_b[i]:.1f}", fill=(245, 185, 155), font=font)
            else:
                bw = max(14, int(slot * 0.44))
                h_a = int((gy1 - gy0) * (series_a[i] / max_v))
                dr.rectangle([int(cx - bw / 2), gy1 - h_a, int(cx + bw / 2), gy1], fill=(86, 156, 214))
                dr.text((int(cx - bw / 2), max(gy0, gy1 - h_a - 14)), f"{series_a[i]:.1f}{unit}", fill=(170, 215, 255), font=font)
            short_nm = name.replace("_animation", "_anim").replace("_skinlayers_", "_sl_")
            dr.text((int(cx - slot * 0.42), gy1 + 10 + (14 if i % 2 else 0)), short_nm, fill=(210, 220, 235), font=font)

        dr.rectangle([px + 14, py + ph - 26, px + 26, py + ph - 14], fill=(78, 201, 176) if series_b is not None else (86, 156, 214))
        dr.text((px + 32, py + ph - 26), label_a, fill=(220, 230, 240), font=font)
        if series_b is not None:
            dr.rectangle([px + 145, py + ph - 26, px + 157, py + ph - 14], fill=(206, 145, 120))
            dr.text((px + 163, py + ph - 26), label_b, fill=(220, 230, 240), font=font)

    draw_panel(30, "JVM RenderTick Frame Time (ms)", p50s, p95s, "p50 ms", "p95 ms", "ms")
    draw_panel(690, "CPU Medio do Processo JVM (%)", cpus, None, "CPU %", "", "%")

    chart_p = CHARTS_DIR / "chart_gate_a_baseline_frametime_cpu.png"
    chart.save(chart_p)

    # Verification screenshot sheet (1 rep per scenario)
    shots = sorted(SHOTS_DIR.glob("verify_*_rep1.png"))
    cw, ch = 560, 315
    cols = 3 if len(shots) <= 6 else 4
    rows = max(1, (len(shots) + cols - 1) // cols)
    sh = Image.new("RGB", (cols * cw, rows * (ch + 34) + 44), (14, 18, 26))
    drs = ImageDraw.Draw(sh)
    drs.text((14, 14), "Gate A Baseline Forge 1.20.1 + GeckoLib 4.8.4 (Harness Isolado, 1280x720, RD=6, maxFps=260, VSync=OFF)", fill=(120, 220, 255))
    for idx, sp in enumerate(shots):
        ri, ci = divmod(idx, cols)
        im = Image.open(sp).convert("RGB").resize((cw, ch), Image.Resampling.LANCZOS)
        sc_name = sp.stem.replace("verify_", "").replace("_rep1", "")
        s_info = summaries.get(sc_name, {})
        lbl = f"{sc_name} | p50={s_info.get('frame_time_p50_ms', {}).get('median', '?')}ms | cpu={s_info.get('cpu_pct_mean', {}).get('median', '?')}%"
        sh.paste(_draw_banner(im, lbl), (ci * cw, 44 + ri * (ch + 34)))
    sh_p = CHARTS_DIR / "sheet_gate_a_scenarios_verify.png"
    sh.save(sh_p)
    return [str(chart_p.relative_to(REPO_ROOT)), str(sh_p.relative_to(REPO_ROOT))]


def validate_manifest_gate_a() -> dict[str, Any]:
    all_files = sorted(p for p in GATE_A_DIR.rglob("*") if p.is_file() and p.name not in ("SHA256_MANIFEST.json", "manifest_validation.json"))
    manifest = {}
    for p in all_files:
        rel = str(p.relative_to(GATE_A_DIR)).replace("\\", "/")
        manifest[rel] = {"bytes": p.stat().st_size, "sha256": sha256_file(p)}
    mp = GATE_A_DIR / "SHA256_MANIFEST.json"
    mp.write_text(json.dumps(manifest, indent=2), encoding="utf-8")

    loaded = json.loads(mp.read_text(encoding="utf-8"))
    errs = []
    ok = 0
    for rel, exp in loaded.items():
        p = GATE_A_DIR / rel
        if not p.exists() or p.stat().st_size != exp["bytes"] or hashlib.sha256(p.read_bytes()).hexdigest() != exp["sha256"]:
            errs.append(rel)
        else:
            ok += 1
    val = {"manifest_entries": len(loaded), "verified_ok": ok, "error_count": len(errs), "errors": errs, "all_valid": ok == len(loaded) and not errs}
    (TELEM_DIR / "manifest_validation.json").write_text(json.dumps(val, indent=2), encoding="utf-8")
    return val


def _load_existing_rep(scenario: str, rep_idx: int, with_skinlayers: bool) -> dict[str, Any]:
    run_out_dir = RAW_DIR / f"{scenario}_rep{rep_idx}"
    json_p = run_out_dir / "perf_bench_result.json"
    log_p = run_out_dir / "latest.log"
    png_dst = SHOTS_DIR / f"verify_{scenario}_rep{rep_idx}.png"
    bench_data: dict[str, Any] = json.loads(json_p.read_text(encoding="utf-8")) if json_p.exists() else {}
    log_txt = log_p.read_text(encoding="utf-8", errors="replace") if log_p.exists() else ""
    real_err = [
        ln for ln in log_txt.splitlines()
        if ("FATAL" in ln or "ERROR" in ln or "Exception" in ln)
        and "RealmsClient" not in ln and "SignedJWT" not in ln and "AuthenticationUnavailableException" not in ln
        and "MinecraftClientException" not in ln and "#errorref" not in ln and "JsonSyntaxException" not in ln
        and "IllegalStateException: Expected BEGIN_OBJECT" not in ln and "Failed to parse into SignedJWT" not in ln
        and "SimpleCommentedConfig" not in ln and "ForgeConfigSpec" not in ln
    ]
    return {
        "scenario": scenario,
        "rep": rep_idx,
        "with_skinlayers": with_skinlayers,
        "returncode": 0 if bench_data else 1,
        "elapsed_total_s": None,
        "completed_ok": bool(bench_data),
        "unexpected_log_errors": real_err[:12],
        "screenshot": str(png_dst.relative_to(REPO_ROOT)) if png_dst.exists() else None,
        "metrics": bench_data,
    }


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--smoke", action="store_true", help="Run 1 rep of S2 and S6_skinlayers_on only")
    parser.add_argument("--aggregate-only", action="store_true", help="Re-aggregate existing raw_runs without relaunching Forge")
    parser.add_argument("--reps", type=int, default=3)
    args = parser.parse_args()

    for d in (GATE_A_DIR, RAW_DIR, SHOTS_DIR, CHARTS_DIR, TELEM_DIR):
        d.mkdir(parents=True, exist_ok=True)

    mod_info = f4.compile_qa_mod()
    anim_diag = analyze_v11_animation_complexity()
    (TELEM_DIR / "v11_animation_static_cost.json").write_text(json.dumps(anim_diag, indent=2), encoding="utf-8")

    run_plan = (
        [("S2_guard_idle", False, "smoke"), ("S6_skinlayers_on", True, "smoke")]
        if args.smoke
        else SCENARIOS
    )
    reps_n = 1 if args.smoke else args.reps

    all_raw: list[dict[str, Any]] = []
    summaries: dict[str, dict[str, Any]] = {}
    for sc_name, with_sl, desc in run_plan:
        sc_reps = []
        for k in range(1, reps_n + 1):
            r = _load_existing_rep(sc_name, k, with_sl) if args.aggregate_only else run_single_perf_rep(sc_name, k, with_sl, mod_info)
            r["description"] = desc
            sc_reps.append(r)
            all_raw.append(r)
            print(f"[{sc_name} rep {k}/{reps_n}] rc={r['returncode']} ok={r['completed_ok']} p50={r['metrics'].get('jvm_rendertick_frame_time_ms', {}).get('p50')}ms cpu={r['metrics'].get('process_cpu_pct_mean')}% sl={r['metrics'].get('skinlayers3d_loaded')} errs={len(r['unexpected_log_errors'])}")
        summaries[sc_name] = _aggregate_reps(sc_reps)
        summaries[sc_name]["description"] = desc

    charts = _render_charts_and_sheet(summaries) if not args.smoke else []
    results_doc = {
        "gate": "Gate A — Baseline & Method",
        "environment": {
            "mc_version": "1.20.1", "forge_version": "47.4.10", "geckolib_version": "4.8.4",
            "skinlayers3d_jar": str(SKINLAYERS_JAR.relative_to(REPO_ROOT)),
            "skinlayers3d_jar_sha256": sha256_file(SKINLAYERS_JAR),
            "resolution": "1280x720", "renderDistance": 6, "simulationDistance": 6,
            "graphicsMode": "1 (Fancy)", "clouds": False, "maxFps": 260, "enableVsync": False, "fov": 50,
            "presentmon_hardware_gpu_fps": "INDISPONIVEL (SeSystemProfilePrivilege ausente na sessao nao elevada)",
            "classification": "Isolated Harness ONLY (labdspearqa — NOT full mod runtime)",
        },
        "mod_build": mod_info,
        "static_anim_diag": anim_diag,
        "summaries": summaries,
        "raw_runs": all_raw,
        "charts": charts,
    }
    (TELEM_DIR / "gate_a_perf_results.json").write_text(json.dumps(results_doc, indent=2), encoding="utf-8")
    val = validate_manifest_gate_a()
    print("GATE_A_DONE manifest:", val)


if __name__ == "__main__":
    main()
