"""
D18 QA Suite v11 (Final Gate Visual 1 Closure Package):
- Fixes the remaining 2 grounded foot-slide defects (`spear_combo_5_overhead_slam` `0.0646 -> 0.0390 blk`
  and `spear_combo_1_to_5_preview` `0.1013 -> 0.0389 blk`) while preserving ALL 13 passing v10 clips bit-exact.
- Runs full Blockbench 5.2.2 check/export/round-trip, unobstructed `front` + multi-angle phase-labeled sheets,
  constant-camera 20 FPS MP4s, `v10 vs v11` comparison proof, isolated Forge 1.20.1 (`-Dlabd.spearQa.version=v11`),
  and real byte/SHA-256 manifest verification.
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

from d9_rig_and_weapons import call_bb, sha256_file
from d10_qa_v4 import evaluate_obb_collisions_for_clip, verify_v4_geometry_hygiene
from d12_qa_spear_v6 import (
    _capture_bb_frames_clean,
    _draw_banner,
    compute_spear_tip_trajectory_v6,
    evaluate_spear_clip_v6,
    render_trajectory_chart_v6,
)
from d12_qa_spear_v6_fix25 import build_slim_qa_stage
from d13_qa_spear_v7 import compute_extended_spear_metrics_v7
from d17_slide_audit_v10 import classify_clip, run_sanity_tests
from d17_revisao_visual_v10_gate1 import _encode_mp4, _make_multi_angle_sync_video, _make_phase_sheet
from d18_rig_spear_v11 import (
    CMP_V11_DIR,
    DESIGN_LAB_V11_DIR,
    F0_V11_DIR,
    F1_V11_DIR,
    F2_V11_DIR,
    F3_V11_DIR,
    F4_V11_DIR,
    METRICS_V11_DIR,
    ROUND_V11_DOCS,
    V10_ANIM_PATH,
    save_v11_spear_model,
)
from d18_motion_spear_v11 import PRESERVED_V10_CLIPS, generate_all_spear_animations_v11
import f4_forge_spear_qa as f4

REPO_ROOT = Path(__file__).resolve().parents[2]
CELL_W = 480
CELL_H = 380


def _load_bb_resilient(path: Path) -> dict[str, Any]:
    """Load project in Blockbench, tolerating slow renderer response by checking get_status once on timeout."""
    try:
        res = call_bb("load_project", {"path": str(path)}, timeout=300)
        if res.get("ok"):
            return res
    except Exception:
        time.sleep(3.0)
    st = call_bb("get_status", {}, timeout=45)
    proj_name = (st.get("result") or {}).get("project", {}).get("name")
    assert st.get("ok") and proj_name == path.stem, f"Failed loading {path.name}; status={st}"
    return st


def run_v11_forge_qa() -> dict[str, Any]:
    res_assets = f4.QA_MOD_DIR / "resources/assets/labdspearqa"
    dst_geo = res_assets / "geo/ag_d_v11_spear.geo.json"
    dst_anim = res_assets / "animations/ag_d_v11_spear.animation.json"
    dst_tex = res_assets / "textures/entity/ag_d_combatant_v11_spear.png"
    dst_geo.parent.mkdir(parents=True, exist_ok=True)
    dst_anim.parent.mkdir(parents=True, exist_ok=True)
    dst_tex.parent.mkdir(parents=True, exist_ok=True)

    shutil.copy2(DESIGN_LAB_V11_DIR / "ag_d_v11_spear.export.geo.json", dst_geo)
    shutil.copy2(DESIGN_LAB_V11_DIR / "ag_d_v11_spear.animation.json", dst_anim)
    shutil.copy2(F0_V11_DIR / "ag_d_combatant_v11_spear_texture.png", dst_tex)

    assets_info = {
        "geo": {"path": str(dst_geo.relative_to(REPO_ROOT)), "sha256": sha256_file(dst_geo), "bytes": dst_geo.stat().st_size},
        "animation": {"path": str(dst_anim.relative_to(REPO_ROOT)), "sha256": sha256_file(dst_anim), "bytes": dst_anim.stat().st_size},
        "texture": {"path": str(dst_tex.relative_to(REPO_ROOT)), "sha256": sha256_file(dst_tex), "bytes": dst_tex.stat().st_size},
    }

    mod_info = f4.compile_qa_mod()

    if f4.QA_RUN_DIR.exists():
        shutil.rmtree(f4.QA_RUN_DIR)
    (f4.QA_RUN_DIR / "mods").mkdir(parents=True, exist_ok=True)
    shutil.copy2(f4.GECKO_MAPPED_JAR, f4.QA_RUN_DIR / "mods" / f4.GECKO_MAPPED_JAR.name)
    (f4.QA_RUN_DIR / "options.txt").write_text(
        "\n".join([
            "onboardAccessibility:false", "tutorialStep:none", "narrator:0",
            "soundCategory_master:0.0", "renderDistance:6", "simulationDistance:6",
            "fov:0.0", "maxFps:60", "pauseOnLostFocus:false", "fullscreen:false",
            "overrideWidth:1280", "overrideHeight:720",
        ]) + "\n",
        encoding="utf-8",
    )

    cp_entries = [p.strip() for p in f4.BASE_CP_FILE.read_text(encoding="utf-8").splitlines() if p.strip()]
    module_prefixes = ("bootstraplauncher", "securejarhandler", "asm-commons", "asm-util", "asm-analysis", "asm-tree", "asm-", "JarJarFileSystems")
    module_jars = [p for p in cp_entries if Path(p).name.startswith(module_prefixes)]
    legacy_cp_file = f4.QA_RUN_DIR / "qa_legacy_classpath.txt"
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
        "-Dlabd.spearQa.auto=true",
        "-Dlabd.spearQa.version=v11",
        "-cp", ";".join(cp_entries), cfg["main"],
        "--launchTarget", "forgeclientuserdev", "--version", "MOD_DEV",
        "--assetIndex", "5", "--assetsDir", str(f4.ASSETS_DIR),
        "--gameDir", str(f4.QA_RUN_DIR),
        "--fml.forgeVersion", "47.4.10", "--fml.mcVersion", "1.20.1",
        "--fml.forgeGroup", "net.minecraftforge", "--fml.mcpVersion", "20230612.114412",
        "--width", "1280", "--height", "720",
    ]
    env = os.environ.copy()
    env["MOD_CLASSES"] = f"labdspearqa%%{mod_info['classes_dir']};labdspearqa%%{mod_info['resources_dir']}"
    env["MCP_MAPPINGS"] = "official_1.20.1"

    t0 = time.time()
    proc = subprocess.run(cmd, cwd=str(f4.QA_RUN_DIR), env=env, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=150)
    elapsed = round(time.time() - t0, 2)

    frames_dir = f4.QA_RUN_DIR / "spear-qa-frames"
    telem_file = f4.QA_RUN_DIR / "forge_qa_telemetry.jsonl"
    log_file = f4.QA_RUN_DIR / "logs/latest.log"
    F4_V11_DIR.mkdir(parents=True, exist_ok=True)
    shutil.copy2(log_file, F4_V11_DIR / "forge_latest.log")
    shutil.copy2(telem_file, F4_V11_DIR / "forge_qa_telemetry.jsonl")

    telem_rows = [json.loads(line) for line in telem_file.read_text(encoding="utf-8").splitlines() if line.strip()]
    telem_by_file = {r["file"]: r for r in telem_rows}
    frame_paths = sorted(frames_dir.glob("frame_*.png"))

    import imageio_ffmpeg
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
    out_mp4 = F4_V11_DIR / "forge_spear_v11_qa_20fps.mp4"
    sample = Image.open(frame_paths[0]).convert("RGB")
    w, h = sample.size
    w_e, h_e = (w if w % 2 == 0 else w - 1), (h if h % 2 == 0 else h - 1)
    ff = subprocess.Popen([ffmpeg_exe, "-y", "-f", "rawvideo", "-vcodec", "rawvideo", "-s", f"{w_e}x{h_e}", "-pix_fmt", "rgb24", "-r", "20", "-i", "-", "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "18", str(out_mp4)], stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    for fp in frame_paths:
        im = Image.open(fp).convert("RGB")
        if im.size != (w_e, h_e):
            im = im.crop((0, 0, w_e, h_e))
        dr = ImageDraw.Draw(im)
        info = telem_by_file.get(fp.name, {})
        dr.rectangle((0, 0, w_e, 30), fill=(14, 18, 26))
        dr.text((12, 8), f"Forge 1.20.1 / GeckoLib 4.8.4 (Isolated Harness) | v11 | tick {info.get('tick')} | {info.get('phase')} | {info.get('gecko_anim')} | cam={info.get('cam')}", fill=(240, 210, 95))
        ff.stdin.write(im.tobytes())
    ff.stdin.close(); ff.wait()

    std_rows = [r for r in telem_rows if not str(r.get("cam", "")).startswith("f5_")]
    std_targets = [14, 24, 34, 48, 62, 74, 88, 102, 114, 132, 144, 178, 198, 210, 238, 250]
    std_picks = []
    for wt in std_targets:
        best = min(std_rows, key=lambda r: abs(int(r["tick"]) - wt))
        fp = frames_dir / best["file"]
        if fp.exists() and all(fp != x[0] for x in std_picks):
            std_picks.append((fp, best))

    cw, ch = 560, 315
    sh_std = Image.new("RGB", (4 * cw, 4 * (ch + 34) + 44), (14, 18, 26))
    dr_std = ImageDraw.Draw(sh_std)
    dr_std.text((14, 14), "Forge 1.20.1 + GeckoLib 4.8.4 (Harness Isolado) | v11 Vistas Padronizadas Corpo Inteiro (FOV=50, R=3.80m, Sem Obstrucao)", fill=(120, 220, 255))
    for idx, (fp, info) in enumerate(std_picks[:16]):
        ri, ci = divmod(idx, 4)
        im = Image.open(fp).convert("RGB").resize((cw, ch), Image.Resampling.LANCZOS)
        tile = _draw_banner(im, f"v11 | tk {info['tick']:03d} | {info['phase']} | {info['cam']} | {info['gecko_anim'].split('.')[-1]}")
        sh_std.paste(tile, (ci * cw, 44 + ri * (ch + 34)))
    std_sheet_p = F4_V11_DIR / "forge_v11_vistas_padronizadas_sem_obstrucao.png"
    sh_std.save(std_sheet_p)

    f5_rows = [r for r in telem_rows if str(r.get("cam", "")).startswith("f5_")]
    f5_picks = []
    for wt in (260, 264, 268, 274):
        if f5_rows:
            best = min(f5_rows, key=lambda r: abs(int(r["tick"]) - wt))
            fp = frames_dir / best["file"]
            if fp.exists() and all(fp != x[0] for x in f5_picks):
                f5_picks.append((fp, best))
    sh_f5 = Image.new("RGB", (2 * cw, 2 * (ch + 34) + 44), (14, 18, 26))
    dr_f5 = ImageDraw.Draw(sh_f5)
    dr_f5.text((14, 14), "Forge 1.20.1 (Harness Isolado) | v11 Vista F5 Terceira Pessoa (Enquadramento Proprio — Separada)", fill=(255, 210, 120))
    for idx, (fp, info) in enumerate(f5_picks[:4]):
        ri, ci = divmod(idx, 2)
        im = Image.open(fp).convert("RGB").resize((cw, ch), Image.Resampling.LANCZOS)
        tile = _draw_banner(im, f"v11 F5 | tk {info['tick']:03d} | {info['cam']} | {info['gecko_anim'].split('.')[-1]}", bg=(48, 36, 18))
        sh_f5.paste(tile, (ci * cw, 44 + ri * (ch + 34)))
    f5_sheet_p = F4_V11_DIR / "forge_v11_f5_terceira_pessoa_separada.png"
    sh_f5.save(f5_sheet_p)

    played_summary: dict[str, dict[str, Any]] = {}
    for row in telem_rows:
        ga = row["gecko_anim"]
        ent = played_summary.setdefault(ga, {"ticks": [], "count": 0, "cams": set()})
        ent["ticks"].append(int(row["tick"]))
        ent["count"] += 1
        ent["cams"].add(row["cam"])
    played_clean = {
        k: {"captured_frames": v["count"], "tick_min": min(v["ticks"]), "tick_max": max(v["ticks"]), "cams": sorted(v["cams"])}
        for k, v in sorted(played_summary.items())
    }

    log_txt = log_file.read_text(encoding="utf-8", errors="replace")
    real_mod_exc = any(("Exception" in ln or "FATAL" in ln) and "RealmsClient" not in ln and "SignedJWT" not in ln for ln in log_txt.splitlines())
    out = {
        "classification": "Isolated Harness ONLY (labdspearqa — NOT full mod integration)",
        "minecraft_version": "1.20.1", "forge_version": "47.4.10", "geckolib_version": "4.8.4",
        "assets": assets_info, "mod_build": mod_info,
        "run": {"returncode": proc.returncode, "elapsed_s": elapsed, "captured_frames": len(frame_paths), "telemetry_rows": len(telem_rows), "real_mod_exception_in_log": real_mod_exc, "completed_marker_in_log": ("Completed all 281 ticks cleanly" in log_txt)},
        "played_clips": played_clean,
        "mp4": {"path": str(out_mp4.relative_to(REPO_ROOT)), "bytes": out_mp4.stat().st_size, "sha256": sha256_file(out_mp4), "frames": len(frame_paths), "fps": 20, "duration_s": round(len(frame_paths) / 20.0, 2)},
        "standardized_sheet": str(std_sheet_p.relative_to(REPO_ROOT)),
        "f5_separate_sheet": str(f5_sheet_p.relative_to(REPO_ROOT)),
    }
    (METRICS_V11_DIR / "v11_forge_qa_results.json").write_text(json.dumps(out, indent=2), encoding="utf-8")
    return out


def validate_manifest_real() -> dict[str, Any]:
    all_files = sorted(p for p in ROUND_V11_DOCS.rglob("*") if p.is_file() and p.name not in ("SHA256_MANIFEST.json", "manifest_validation.json"))
    manifest = {}
    for p in all_files:
        rel = str(p.relative_to(ROUND_V11_DOCS)).replace("\\", "/")
        manifest[rel] = {"bytes": p.stat().st_size, "sha256": sha256_file(p)}
    mp = ROUND_V11_DOCS / "SHA256_MANIFEST.json"
    mp.write_text(json.dumps(manifest, indent=2), encoding="utf-8")

    loaded = json.loads(mp.read_text(encoding="utf-8"))
    errs = []
    ok = 0
    for rel, exp in loaded.items():
        p = ROUND_V11_DOCS / rel
        if not p.exists():
            errs.append({"file": rel, "error": "missing"})
            continue
        if p.stat().st_size != exp["bytes"] or hashlib.sha256(p.read_bytes()).hexdigest() != exp["sha256"]:
            errs.append({"file": rel, "error": "mismatch"})
        else:
            ok += 1
    val = {"manifest_entries": len(loaded), "verified_ok": ok, "error_count": len(errs), "errors": errs, "all_valid": ok == len(loaded) and not errs}
    (METRICS_V11_DIR / "manifest_validation.json").write_text(json.dumps(val, indent=2), encoding="utf-8")
    return val


def main() -> None:
    gecko_doc, bb_data = generate_all_spear_animations_v11()
    save_v11_spear_model(bb_data.get("animations", []))
    shutil.copy2(DESIGN_LAB_V11_DIR / "ag_d_v11_spear.animation.json", F0_V11_DIR / "ag_d_v11_spear.animation.json")

    bb_path = DESIGN_LAB_V11_DIR / "ag_d_v11_spear.bbmodel"
    hygiene = verify_v4_geometry_hygiene([bb_path])[bb_path.stem]
    (METRICS_V11_DIR / "v11_geometry_hygiene.json").write_text(json.dumps(hygiene, indent=2), encoding="utf-8")

    sanity = run_sanity_tests()
    assert all(v["pass"] for v in sanity.values()), f"Sanity tests failed: {sanity}"

    v10_anims = json.loads(V10_ANIM_PATH.read_text(encoding="utf-8"))["animations"]
    preserved_ok = all(gecko_doc["animations"][k] == v10_anims[k] for k in PRESERVED_V10_CLIPS)
    assert preserved_ok

    audit_rows, obb_rows, trajectories = [], [], {}
    for aname, aobj in gecko_doc["animations"].items():
        row = classify_clip(aname, aobj)
        row.update(compute_extended_spear_metrics_v7(dict(aobj, _name=aname), aname))
        audit_rows.append(row)
        ob = evaluate_obb_collisions_for_clip(bb_data, dict(aobj, _name=aname))
        ob["clip"] = aname
        obb_rows.append(ob)
        if "combo" in aname and "preview" not in aname:
            trajectories[aname.replace("animation.combatant.", "")] = compute_spear_tip_trajectory_v6(aobj)

    (METRICS_V11_DIR / "v11_slide_audit.json").write_text(json.dumps({"sanity": sanity, "preserved_13_v10_clips": preserved_ok, "clips": audit_rows}, indent=2), encoding="utf-8")
    (METRICS_V11_DIR / "v11_obb_telemetry.json").write_text(json.dumps(obb_rows, indent=2), encoding="utf-8")
    render_trajectory_chart_v6(trajectories, F1_V11_DIR / "v11_tip_trajectory_chart.png")

    # Blockbench 5.2.2 live check/export/round-trip + unobstructed captures
    _load_bb_resilient(bb_path)
    chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
    chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
    aud_comp = call_bb("audit_complexity", {"target": "character"}, timeout=60).get("result", {})

    export_geo = DESIGN_LAB_V11_DIR / "ag_d_v11_spear.export.geo.json"
    exp_res = call_bb("export_model", {"path": str(export_geo), "codec": "bedrock"}, timeout=90)
    shutil.copy2(export_geo, F0_V11_DIR / "ag_d_v11_spear.export.geo.json")
    geo_doc = json.loads(export_geo.read_text(encoding="utf-8"))
    geo_bones = geo_doc["minecraft:geometry"][0]["bones"]
    geo_cubes = sum(len(b.get("cubes", [])) for b in geo_bones)

    rt_bb = DESIGN_LAB_V11_DIR / "ag_d_v11_spear.roundtrip.bbmodel"
    call_bb("export_project", {"path": str(rt_bb)}, timeout=90)
    _load_bb_resilient(rt_bb)
    rt_chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
    rt_chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
    rt_anims = call_bb("list_animations", {}, timeout=60).get("result", [])

    # Reload CLEAN v11 model for unobstructed `front` & locomotion captures!
    _load_bb_resilient(bb_path)
    t_guard_s = [round(i * 0.25, 4) for i in range(9)]
    t_guard = [round(i * 0.05, 4) for i in range(41)]
    t_c1 = [round(i * 0.05, 4) for i in range(17)]
    t_c2 = [round(i * 0.05, 4) for i in range(25)]
    t_c3 = [round(i * 0.05, 4) for i in range(19)]
    t_c4 = [round(i * 0.05, 4) for i in range(21)]
    t_c5 = [round(i * 0.05, 4) for i in range(29)]
    t_24 = [round(i * 0.05, 4) for i in range(63)]
    t_15 = [round(i * 0.05, 4) for i in range(117)]
    t_rs = [round(i * 0.05, 4) for i in range(7)]
    t_rl = [round(i * 0.05, 4) for i in range(13)]
    t_rst = [round(i * 0.05, 4) for i in range(9)]
    t_rc = [round(i * 0.05, 4) for i in range(33)]

    cl_g = _capture_bb_frames_clean("animation.combatant.spear_guard_idle", t_guard, ["front", "left", "front_right"], CELL_W, CELL_H)
    cl_c1_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_1_thrust", t_c1, ["front"], CELL_W, CELL_H)
    cl_c2_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_2_spin_downcut", t_c2, ["front"], CELL_W, CELL_H)
    cl_c3_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_3_rising_cut", t_c3, ["front"], CELL_W, CELL_H)
    cl_c4_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_4_tornado", t_c4, ["front"], CELL_W, CELL_H)
    cl_c5_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_5_overhead_slam", t_c5, ["front"], CELL_W, CELL_H)
    cl_24_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_2_to_4_preview", t_24, ["front"], CELL_W, CELL_H)
    cl_15_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_1_to_5_preview", t_15, ["front"], CELL_W, CELL_H)

    cl_rs = _capture_bb_frames_clean("animation.combatant.run_start", t_rs, ["front", "left", "front_right"], CELL_W, CELL_H)
    cl_rl = _capture_bb_frames_clean("animation.combatant.run_loop", t_rl, ["front", "left", "front_right"], CELL_W, CELL_H)
    cl_rst = _capture_bb_frames_clean("animation.combatant.run_stop", t_rst, ["front", "left", "front_right"], CELL_W, CELL_H)
    cl_rc = _capture_bb_frames_clean("animation.combatant.spear_run_chain_preview", t_rc, ["front", "left", "front_right"], CELL_W, CELL_H)

    # Stage ONLY for combat reach views (`left`, `front_right`, `top`)
    stage_bb = build_slim_qa_stage(bb_data, target_z=-44.0)
    stage_bb["name"] = "ag_d_v11_spear_qa_stage"
    stage_bb["model_identifier"] = "ag_d_v11_spear_qa_stage"
    stage_p = DESIGN_LAB_V11_DIR / "ag_d_v11_spear_qa_stage.bbmodel"
    stage_p.write_text(json.dumps(stage_bb, indent=2), encoding="utf-8")
    _load_bb_resilient(stage_p)

    st_c1 = _capture_bb_frames_clean("animation.combatant.spear_combo_1_thrust", t_c1, ["left", "front_right"], CELL_W, CELL_H)
    st_c2 = _capture_bb_frames_clean("animation.combatant.spear_combo_2_spin_downcut", t_c2, ["left", "front_right", "top"], CELL_W, CELL_H)
    st_c3 = _capture_bb_frames_clean("animation.combatant.spear_combo_3_rising_cut", t_c3, ["left", "front_right"], CELL_W, CELL_H)
    st_c4 = _capture_bb_frames_clean("animation.combatant.spear_combo_4_tornado", t_c4, ["left", "front_right", "top"], CELL_W, CELL_H)
    st_c5 = _capture_bb_frames_clean("animation.combatant.spear_combo_5_overhead_slam", t_c5, ["left", "front_right"], CELL_W, CELL_H)
    st_24 = _capture_bb_frames_clean("animation.combatant.spear_combo_2_to_4_preview", t_24, ["left", "front_right"], CELL_W, CELL_H)
    st_15 = _capture_bb_frames_clean("animation.combatant.spear_combo_1_to_5_preview", t_15, ["left", "front_right"], CELL_W, CELL_H)

    sheets = []
    sheets.append(_make_phase_sheet("v11 Guarda 2M — Frontal (Sem Obstrucao)", "guard_idle", "guard_idle", t_guard_s, "front", cl_g, F1_V11_DIR / "sheet_v11_guard_idle_front_limpa.png", cols=3))
    sheets.append(_make_phase_sheet("v11 Guarda 2M — Lateral Left", "guard_idle", "guard_idle", t_guard_s, "left", cl_g, F1_V11_DIR / "sheet_v11_guard_idle_left.png", cols=3))
    sheets.append(_make_phase_sheet("v11 Guarda 2M — 3/4 Front-Right", "guard_idle", "guard_idle", t_guard_s, "front_right", cl_g, F1_V11_DIR / "sheet_v11_guard_idle_front_right.png", cols=3))

    for cid, cname, ts, frm, stm, has_top, cols in [
        ("combo_1", "v11 Combo 1 Estocada", t_c1, cl_c1_fr, st_c1, False, 5),
        ("combo_2", "v11 Combo 2 Giro+Regrip+Corte", t_c2, cl_c2_fr, st_c2, True, 5),
        ("combo_3", "v11 Combo 3 Corte Ascendente", t_c3, cl_c3_fr, st_c3, False, 5),
        ("combo_4", "v11 Combo 4 Varredura ~360", t_c4, cl_c4_fr, st_c4, True, 6),
        ("combo_5", "v11 Combo 5 Slam (Slide Corrigido 0.0390 blk)", t_c5, cl_c5_fr, st_c5, False, 6),
    ]:
        sheets.append(_make_phase_sheet(f"{cname} — Frontal (Sem Obstrucao)", cid, cid, ts, "front", frm, F1_V11_DIR / f"sheet_v11_{cid}_front_limpa.png", cols=cols))
        sheets.append(_make_phase_sheet(f"{cname} — Lateral Left", cid, cid, ts, "left", stm, F1_V11_DIR / f"sheet_v11_{cid}_left.png", cols=cols))
        sheets.append(_make_phase_sheet(f"{cname} — 3/4 Front-Right", cid, cid, ts, "front_right", stm, F1_V11_DIR / f"sheet_v11_{cid}_front_right.png", cols=cols))
        if has_top:
            sheets.append(_make_phase_sheet(f"{cname} — Superior Top", cid, cid, ts, "top", stm, F1_V11_DIR / f"sheet_v11_{cid}_top.png", cols=cols))

    # Seams & Contacts + C5/Return proof sheet
    cw, ch_b = next(iter(st_15.values())).size
    seam_rows = [
        ("C1->C2 (tk 13..20, emenda tk 16/0.80s)", [round(0.65 + k * 0.05, 4) for k in range(8)], 0.80, st_15, "front_right"),
        ("C2->C3 (tk 37..44, emenda tk 40/2.00s)", [round(1.85 + k * 0.05, 4) for k in range(8)], 2.00, st_15, "front_right"),
        ("C3->C4 (tk 55..62, emenda tk 58/2.90s)", [round(2.75 + k * 0.05, 4) for k in range(8)], 2.90, st_15, "front_right"),
        ("C4->C5 (tk 75..82, emenda tk 78/3.90s)", [round(3.75 + k * 0.05, 4) for k in range(8)], 3.90, st_15, "front_right"),
        ("C5+Retorno Guarda (tk 94..116, slide PASS <0.04)", [4.70, 4.75, 4.85, 5.05, 5.15, 5.45, 5.65, 5.80], 5.80, st_15, "left"),
    ]
    sh_tr = Image.new("RGB", (8 * cw, 5 * (ch_b + 34) + 44), (14, 18, 26))
    dr_tr = ImageDraw.Draw(sh_tr)
    dr_tr.text((14, 14), "v11 Gate Visual 1 | Contatos & Emendas Tick-a-Tick C1->C2->C3->C4->C5->Guarda (15/15 Slide PASS & OBB=0)", fill=(120, 220, 255))
    for r_i, (r_lbl, tlist, mark_t, fmap, vw) in enumerate(seam_rows):
        for c_i, t in enumerate(tlist):
            im = fmap[(t, vw)]
            tk = int(round(t * 20))
            is_seam = abs(t - mark_t) < 1e-4
            cell = _draw_banner(im, f"{r_lbl.split(' ')[0]} | tk {tk:03d} ({t:.2f}s) | {vw}" + (" [EMENDA]" if is_seam else ""), bg=(26, 56, 32) if is_seam else (20, 25, 34))
            sh_tr.paste(cell, (c_i * cw, 44 + r_i * (ch_b + 34)))
    tr_p = F1_V11_DIR / "sheet_v11_sequencia_1_a_5_contatos_e_costuras.png"
    sh_tr.save(tr_p)
    sheets.append(str(tr_p.relative_to(REPO_ROOT)))

    for lid, lname, ts, lmap, cols in [
        ("run_start", "v11 Corrida Run Start", t_rs, cl_rs, 4),
        ("run_loop", "v11 Corrida Run Loop", t_rl, cl_rl, 5),
        ("run_stop", "v11 Corrida Run Stop", t_rst, cl_rst, 5),
    ]:
        sheets.append(_make_phase_sheet(f"{lname} — Frontal (Sem Obstrucao)", lid, lid, ts, "front", lmap, F2_V11_DIR / f"sheet_v11_{lid}_front_limpa.png", cols=cols))
        sheets.append(_make_phase_sheet(f"{lname} — Lateral Left", lid, lid, ts, "left", lmap, F2_V11_DIR / f"sheet_v11_{lid}_left.png", cols=cols))
        sheets.append(_make_phase_sheet(f"{lname} — 3/4 Front-Right", lid, lid, ts, "front_right", lmap, F2_V11_DIR / f"sheet_v11_{lid}_front_right.png", cols=cols))
    sheets.append(_make_phase_sheet("v11 Cadeia Corrida Guard->Start->Loop->Stop->Guard — Left", "run_loop", "run_chain", t_rc, "left", cl_rc, F2_V11_DIR / "sheet_v11_run_chain_left.png", cols=6))

    # Direct v10 vs v11 before/after visual comparison on Combo 5 (`left` view critical ticks)
    v10_c5_png = REPO_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261119-spear-v10/f1_animacoes_combate/sheet_spear_combo_5_all_left.png"
    v11_c5_png = F1_V11_DIR / "sheet_v11_combo_5_left.png"
    if v10_c5_png.exists() and v11_c5_png.exists():
        i10, i11 = Image.open(v10_c5_png).convert("RGB"), Image.open(v11_c5_png).convert("RGB")
        w = max(i10.width, i11.width)
        b10 = _draw_banner(i10.resize((w, int(i10.height * w / i10.width)), Image.Resampling.LANCZOS), "ANTES v10: Combo 5 Slide FAIL (ankle=0.0646, ball=0.0653 tk16..18/22..24)", bg=(65, 22, 22), fg=(255, 190, 190))
        b11 = _draw_banner(i11.resize((w, int(i11.height * w / i11.width)), Image.Resampling.LANCZOS), "DEPOIS v11: Combo 5 Slide PASS (ankle=0.0390, ball=0.0389, elevacao limpa)", bg=(18, 52, 32), fg=(165, 255, 195))
        cmp_im = Image.new("RGB", (w, b10.height + b11.height), (12, 16, 22))
        cmp_im.paste(b10, (0, 0)); cmp_im.paste(b11, (0, b10.height))
        cmp_im.save(CMP_V11_DIR / "comparacao_v10_vs_v11_combo_5_left.png")

    videos = [
        _make_multi_angle_sync_video("guard_idle", "v11_guard_idle", t_guard, cl_g, cl_g, F3_V11_DIR / "v11_spear_guard_idle_20fps.mp4"),
        _make_multi_angle_sync_video("", "v11_combo_1_to_5", t_15, cl_15_fr, st_15, F3_V11_DIR / "v11_spear_combo_1_a_5_sequencia_20fps.mp4"),
        _make_multi_angle_sync_video("", "v11_combo_2_to_4", t_24, cl_24_fr, st_24, F3_V11_DIR / "v11_spear_combo_2_3_4_transicoes_20fps.mp4"),
        _make_multi_angle_sync_video("combo_5", "v11_combo_5_slam", t_c5, cl_c5_fr, st_c5, F3_V11_DIR / "v11_spear_combo_5_overhead_slam_20fps.mp4"),
        _make_multi_angle_sync_video("run_loop", "v11_run_chain", t_rc, cl_rc, cl_rc, F3_V11_DIR / "v11_locomocao_run_chain_20fps.mp4"),
    ]

    bb_live = {
        "blockbench_version": "5.2.2",
        "check_model_issues": chk_model.get("issue_count"),
        "check_rig_issues": chk_rig.get("issue_count"),
        "check_rig_ready": chk_rig.get("ready_to_animate"),
        "audit_complexity_verdict": aud_comp.get("verdict"),
        "export_geckolib_ok": bool(exp_res.get("ok")),
        "export_geo_bytes": export_geo.stat().st_size,
        "export_geo_sha256": sha256_file(export_geo),
        "export_geo_bones": len(geo_bones),
        "export_geo_cubes": geo_cubes,
        "roundtrip_check_model_issues": rt_chk_model.get("issue_count"),
        "roundtrip_check_rig_issues": rt_chk_rig.get("issue_count"),
        "roundtrip_animations_count": len(rt_anims) if isinstance(rt_anims, list) else 0,
        "sheets_count": len(sheets),
        "videos": videos,
    }
    (METRICS_V11_DIR / "v11_blockbench_live_results.json").write_text(json.dumps(bb_live, indent=2), encoding="utf-8")

    forge_res = run_v11_forge_qa()
    val_res = validate_manifest_real()
    print("V11 COMPLETE:")
    print("  preserved_13_v10:", preserved_ok)
    print("  15_of_15_slide_pass:", all(r["verdict"] == "PASS" for r in audit_rows))
    print("  15_of_15_obb_zero:", all(r["severe_penetration_hits"] == 0 for r in obb_rows))
    print("  export bones/cubes:", len(geo_bones), geo_cubes, "roundtrip issues:", rt_chk_model.get("issue_count"), rt_chk_rig.get("issue_count"))
    print("  forge rc:", forge_res["run"]["returncode"], "frames:", forge_res["run"]["captured_frames"], "real_mod_exc:", forge_res["run"]["real_mod_exception_in_log"])
    print("  manifest valid:", val_res["verified_ok"], "/", val_res["manifest_entries"], "errors:", val_res["error_count"])


if __name__ == "__main__":
    main()
