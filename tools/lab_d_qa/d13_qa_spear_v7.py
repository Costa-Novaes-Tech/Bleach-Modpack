"""
D13 QA Suite v7: Rigorous FK (<= 0.01 BB grip), OBB SAT (0 hits + full spear shaft audit),
Blockbench 5.2.2 export/round-trip, multi-angle contact sheets, 20 FPS MP4s, v6 vs v7 comparisons,
and isolated Minecraft 1.20.1 / Forge 47.4.10 / GeckoLib 4.8.4 runtime verification (`-Dlabd.spearQa.version=v7`).
Preserves all v3/v4/v5/v6 models, configs, and QA evidence completely intact.
"""

from __future__ import annotations

import json
import shutil
import subprocess
from pathlib import Path
from typing import Any

import numpy as np
from PIL import Image, ImageDraw

from d9_rig_and_weapons import call_bb, fk_solve, sha256_file
from d10_qa_v4 import evaluate_obb_collisions_for_clip, sample_anim_pose_full, verify_v4_geometry_hygiene
from d12_qa_spear_v6 import (
    _capture_bb_frames_clean,
    _compute_tip_and_butt,
    _draw_banner,
    compute_spear_tip_trajectory_v6,
    evaluate_spear_clip_v6,
    render_trajectory_chart_v6,
)
from d12_qa_spear_v6_fix25 import build_slim_qa_stage
from d13_rig_spear_v7 import (
    CMP_V7_DIR,
    DESIGN_LAB_V7_DIR,
    F0_V7_DIR,
    F1_V7_DIR,
    F2_V7_DIR,
    F3_V7_DIR,
    F4_V7_DIR,
    METRICS_V7_DIR,
    ROUND_V7_DOCS,
)
from d13_motion_spear_v7 import generate_all_spear_animations_v7
import f4_forge_spear_qa as f4

REPO_ROOT = Path(__file__).resolve().parents[2]
V6_REF_DIR = REPO_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix"


def compute_extended_spear_metrics_v7(anim_obj: dict[str, Any], name: str) -> dict[str, Any]:
    """Compute exact locked grip in BB (<= 0.01 BB) and full spear shaft/blade/butt vs torso/head clearance."""
    dur = float(anim_obj["animation_length"])
    n = int(round(dur * 20)) + 1
    max_g_bb = 0.0
    bad_frames_gt_001bb: list[dict[str, Any]] = []
    min_shaft_clr_bb = 999.0

    for i in range(n):
        t = round(min(dur, i * 0.05), 4)
        rot, pos, _ = sample_anim_pose_full(anim_obj, t)
        fk = fk_solve(rot, pos)
        ps, Rs = fk["socket_weapon_right"]
        _, lead, _ = _compute_tip_and_butt(fk)
        pl, _ = fk["socket_weapon_left"]
        g_bb = float(np.linalg.norm(lead - pl))

        is_locked = True
        if "combo_1_thrust" in name:
            is_locked = False
        elif "combo_2_spin_downcut" in name and t < 0.55 - 1e-6:
            is_locked = False
        elif "combo_1_to_5_preview" in name and (t < 1.35 - 1e-6):
            is_locked = False

        if is_locked:
            max_g_bb = max(max_g_bb, g_bb)
            if g_bb > 0.01:
                bad_frames_gt_001bb.append({"tick": i, "t": t, "grip_bb": round(g_bb, 4)})

        for sz in list(range(-36, -11, 3)) + [4, 7, 10]:
            wpt = ps + Rs @ np.array([0.0, 0.0, float(sz)])
            for bname in ("chest", "head"):
                pb, Rb = fk[bname]
                loc = Rb.T @ (wpt - pb)
                if bname == "chest":
                    d_box = max(abs(loc[0]) - 4.2, abs(loc[1] - 2.75) - 2.75, abs(loc[2]) - 2.2)
                else:
                    d_box = max(abs(loc[0]) - 4.0, abs(loc[1] - 4.0) - 4.0, abs(loc[2]) - 4.0)
                min_shaft_clr_bb = min(min_shaft_clr_bb, float(d_box))

    return {
        "locked_max_grip_bb": round(max_g_bb, 4),
        "locked_max_grip_blocks": round(max_g_bb / 16.0, 5),
        "grip_within_001bb": (len(bad_frames_gt_001bb) == 0),
        "bad_grip_frames_gt_001bb": bad_frames_gt_001bb,
        "full_spear_shaft_min_clearance_bb": round(min_shaft_clr_bb, 3),
    }


def make_contact_sheet_v7(
    short_name: str,
    anim_name: str,
    duration: float,
    out_png: Path,
    view: str = "front_right",
    n_samples: int = 12,
    cell_w: int = 560,
    cell_h: int = 440,
) -> Path:
    times = [round((i / max(1, n_samples - 1)) * duration, 4) for i in range(n_samples)]
    frames = _capture_bb_frames_clean(anim_name, times, [view], width=cell_w, height=cell_h)
    sample_im = next(iter(frames.values()))
    cw, ch_b = sample_im.width, sample_im.height
    cell_h_tot = ch_b + 34
    cols = 4
    rows = (len(times) + cols - 1) // cols
    hdr = 44
    sheet = Image.new("RGB", (cols * cw, rows * cell_h_tot + hdr), (15, 19, 27))
    dr = ImageDraw.Draw(sheet)
    ticks_tot = int(round(duration * 20))
    dr.text((16, 14), f"Frente D v7 | {short_name} ({ticks_tot}t / {duration:.2f}s) | Cam: {view} | Target Post Z=-44 BB", fill=(120, 220, 255))
    for idx, t in enumerate(times):
        r_i, c_i = divmod(idx, cols)
        im_r = frames.get((t, view)) or frames[min((k for k in frames if k[1] == view), key=lambda k: abs(k[0] - t))]
        tk = int(round(t * 20))
        cell = _draw_banner(im_r, f"v7 | {short_name} | tick {tk:03d}/{ticks_tot:03d} | t={t:4.2f}s | {view}")
        sheet.paste(cell, (c_i * cw, hdr + r_i * cell_h_tot))
    out_png.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_png)
    return out_png


def make_slice_contact_sheet_v7(
    short_name: str,
    anim_name: str,
    t_start: float,
    t_end: float,
    out_png: Path,
    view: str = "front_right",
    n_samples: int = 16,
    cell_w: int = 560,
    cell_h: int = 440,
) -> Path:
    times = [round(t_start + (i / max(1, n_samples - 1)) * (t_end - t_start), 4) for i in range(n_samples)]
    frames = _capture_bb_frames_clean(anim_name, times, [view], width=cell_w, height=cell_h)
    sample_im = next(iter(frames.values()))
    cw, ch_b = sample_im.width, sample_im.height
    cell_h_tot = ch_b + 34
    cols = 4
    rows = (len(times) + cols - 1) // cols
    hdr = 44
    sheet = Image.new("RGB", (cols * cw, rows * cell_h_tot + hdr), (15, 19, 27))
    dr = ImageDraw.Draw(sheet)
    dr.text((16, 14), f"Frente D v7 | {short_name} ({t_start:.2f}s -> {t_end:.2f}s) | Cam: {view}", fill=(120, 220, 255))
    for idx, t in enumerate(times):
        r_i, c_i = divmod(idx, cols)
        im_r = frames.get((t, view)) or frames[min((k for k in frames if k[1] == view), key=lambda k: abs(k[0] - t))]
        rel_t = round(t - t_start, 2)
        tk = int(round(rel_t * 20))
        cell = _draw_banner(im_r, f"v7 | {short_name} | tick {tk:03d} (rel {rel_t:4.2f}s) | {view}")
        sheet.paste(cell, (c_i * cw, hdr + r_i * cell_h_tot))
    out_png.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_png)
    return out_png


def encode_20fps_times_slice_v7(
    short_name: str,
    anim_name: str,
    t_start: float,
    t_end: float,
    out_mp4: Path,
    views: list[str],
    loops: int = 1,
    slow_mo_repeat: int = 1,
    cell_w: int = 560,
    cell_h: int = 440,
    dt: float = 0.05,
) -> dict[str, Any]:
    import imageio_ffmpeg

    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
    n_steps = max(2, int(round((t_end - t_start) / dt)) + 1)
    times = [round(min(t_end, t_start + i * dt), 4) for i in range(n_steps)]
    frames_map = _capture_bb_frames_clean(anim_name, times, views, width=cell_w, height=cell_h)
    composed: list[Image.Image] = []
    speed_tag = f"1/{slow_mo_repeat}x" if slow_mo_repeat > 1 else "1x (20 FPS)"

    for _ in range(loops):
        for t in times:
            t_k = round(float(t), 4)
            tick = int(round((t_k - t_start) * 20))
            panels = []
            for v in views:
                im = frames_map.get((t_k, v)) or frames_map[min((k for k in frames_map if k[1] == v), key=lambda k: abs(k[0] - t_k))]
                panels.append(_draw_banner(im, f"v7 | {short_name} | tick {tick:03d} ({t_k - t_start:4.2f}s) | {v} | {speed_tag}"))
            row_img = Image.new("RGB", (sum(p.width for p in panels), panels[0].height))
            xo = 0
            for p_img in panels:
                row_img.paste(p_img, (xo, 0))
                xo += p_img.width
            for _ in range(slow_mo_repeat):
                composed.append(row_img)

    out_mp4.parent.mkdir(parents=True, exist_ok=True)
    w, h = composed[0].size
    w_e, h_e = (w if w % 2 == 0 else w - 1), (h if h % 2 == 0 else h - 1)
    cmd = [
        ffmpeg_exe, "-y", "-f", "rawvideo", "-vcodec", "rawvideo",
        "-s", f"{w_e}x{h_e}", "-pix_fmt", "rgb24", "-r", "20", "-i", "-",
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "17", str(out_mp4),
    ]
    proc = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    for fr in composed:
        proc.stdin.write((fr if (w == w_e and h == h_e) else fr.crop((0, 0, w_e, h_e))).tobytes())
    proc.stdin.close()
    rc = proc.wait()
    assert rc == 0 and out_mp4.exists(), f"ffmpeg failed rc={rc}"
    return {
        "file": out_mp4.name,
        "path": str(out_mp4.relative_to(REPO_ROOT)),
        "bytes": out_mp4.stat().st_size,
        "sha256": sha256_file(out_mp4),
        "frames": len(composed),
        "fps": 20,
        "duration_s": round(len(composed) / 20.0, 2),
        "views": views,
    }


def make_v6_vs_v7_comparison(old_png: Path, new_png: Path, out_png: Path, label: str) -> None:
    if not old_png.exists() or not new_png.exists():
        return
    im_old = Image.open(old_png).convert("RGB")
    im_new = Image.open(new_png).convert("RGB")
    w = max(im_old.width, im_new.width)
    if im_old.width != w:
        im_old = im_old.resize((w, int(im_old.height * w / im_old.width)), Image.Resampling.LANCZOS)
    if im_new.width != w:
        im_new = im_new.resize((w, int(im_new.height * w / im_new.width)), Image.Resampling.LANCZOS)

    b_old = _draw_banner(im_old, f"REFERENCIA v6: {label}", bg=(45, 25, 25), fg=(255, 185, 185))
    b_new = _draw_banner(im_new, f"CORRIGIDO v7: {label}", bg=(18, 45, 30), fg=(155, 255, 195))
    out = Image.new("RGB", (w, b_old.height + b_new.height), (12, 15, 20))
    out.paste(b_old, (0, 0))
    out.paste(b_new, (0, b_old.height))
    out_png.parent.mkdir(parents=True, exist_ok=True)
    out.save(out_png)


def run_v7_forge_qa() -> dict[str, Any]:
    """Sync v7 assets alongside preserved v6 assets, compile labdspearqa.jar, and run Forge 1.20.1 with -Dlabd.spearQa.version=v7."""
    res_assets = f4.QA_MOD_DIR / "resources/assets/labdspearqa"
    dst_geo = res_assets / "geo/ag_d_v7_spear.geo.json"
    dst_anim = res_assets / "animations/ag_d_v7_spear.animation.json"
    dst_tex = res_assets / "textures/entity/ag_d_combatant_v7_spear.png"

    shutil.copy2(DESIGN_LAB_V7_DIR / "ag_d_v7_spear.export.geo.json", dst_geo)
    shutil.copy2(DESIGN_LAB_V7_DIR / "ag_d_v7_spear.animation.json", dst_anim)
    shutil.copy2(F0_V7_DIR / "ag_d_combatant_v7_spear_texture.png", dst_tex)

    assets_info = {
        "geo": {"path": str(dst_geo.relative_to(REPO_ROOT)), "sha256": sha256_file(dst_geo), "bytes": dst_geo.stat().st_size},
        "animation": {"path": str(dst_anim.relative_to(REPO_ROOT)), "sha256": sha256_file(dst_anim), "bytes": dst_anim.stat().st_size},
        "texture": {"path": str(dst_tex.relative_to(REPO_ROOT)), "sha256": sha256_file(dst_tex), "bytes": dst_tex.stat().st_size},
    }

    mod_info = f4.compile_qa_mod()

    # Patch stage_and_run logic to pass -Dlabd.spearQa.version=v7 cleanly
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

    import os, time, zipfile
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
        "-Dlabd.spearQa.version=v7",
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
    proc = subprocess.run(cmd, cwd=str(f4.QA_RUN_DIR), env=env, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=110)
    run_res = {
        "returncode": proc.returncode,
        "elapsed_s": round(time.time() - t0, 2),
        "stdout_tail": "\n".join((proc.stdout or "").splitlines()[-40:]),
        "stderr_tail": "\n".join((proc.stderr or "").splitlines()[-40:]),
        "run_dir": str(f4.QA_RUN_DIR),
    }

    # Redirect f4 output dirs strictly to V7 without touching audit-forge
    f4.F4_V6_DIR = F4_V7_DIR
    f4.METRICS_V6_DIR = METRICS_V7_DIR
    ev = f4.package_forge_evidence(run_res)

    # Rename captured v6-named outputs cleanly to v7 names
    src_mp4 = F4_V7_DIR / "forge_spear_v6_qa_20fps.mp4"
    dst_mp4 = F4_V7_DIR / "forge_spear_v7_qa_20fps.mp4"
    if src_mp4.exists():
        if dst_mp4.exists():
            dst_mp4.unlink()
        src_mp4.rename(dst_mp4)
        ev["mp4"]["path"] = str(dst_mp4.relative_to(REPO_ROOT))
    src_sh = F4_V7_DIR / "forge_spear_v6_contact_sheet.png"
    dst_sh = F4_V7_DIR / "forge_spear_v7_contact_sheet.png"
    if src_sh.exists():
        if dst_sh.exists():
            dst_sh.unlink()
        src_sh.rename(dst_sh)
        ev["contact_sheet"] = str(dst_sh.relative_to(REPO_ROOT))

    out = {"assets": assets_info, "mod_build": mod_info, "run": run_res, "evidence": ev}
    (METRICS_V7_DIR / "v7_forge_qa_results.json").write_text(json.dumps(out, indent=2), encoding="utf-8")
    return out


def run_all_v7_qa() -> dict[str, Any]:
    gecko_doc, bb_data = generate_all_spear_animations_v7()
    bb_path = DESIGN_LAB_V7_DIR / "ag_d_v7_spear.bbmodel"
    # Save texture copy & hygiene
    from d13_rig_spear_v7 import save_v7_spear_model
    save_v7_spear_model(bb_data.get("animations", []))

    hygiene = verify_v4_geometry_hygiene([bb_path])[bb_path.stem]
    (METRICS_V7_DIR / "v7_geometry_hygiene.json").write_text(json.dumps(hygiene, indent=2), encoding="utf-8")

    fk_rows, obb_rows = [], []
    trajectories = {}
    for aname, aobj in gecko_doc["animations"].items():
        aobj["_name"] = aname
        row = evaluate_spear_clip_v6(aobj, aname)
        row.update(compute_extended_spear_metrics_v7(aobj, aname))
        fk_rows.append(row)
        obb_row = evaluate_obb_collisions_for_clip(bb_data, aobj)
        obb_row["clip"] = aname
        obb_rows.append(obb_row)
        if "combo" in aname:
            trajectories[aname.replace("animation.combatant.", "")] = compute_spear_tip_trajectory_v6(aobj)

    (METRICS_V7_DIR / "v7_fk_telemetry.json").write_text(json.dumps(fk_rows, indent=2), encoding="utf-8")
    (METRICS_V7_DIR / "v7_obb_telemetry.json").write_text(json.dumps(obb_rows, indent=2), encoding="utf-8")
    render_trajectory_chart_v6(trajectories, F1_V7_DIR / "v7_tip_trajectory_chart.png")

    # Live Blockbench 5.2.2 check, export, round-trip & render
    st = call_bb("get_status")
    assert st.get("ok"), f"Blockbench MCP unreachable: {st}"

    call_bb("load_project", {"path": str(bb_path)}, timeout=120)
    chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
    chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
    aud_comp = call_bb("audit_complexity", {"target": "character"}, timeout=60).get("result", {})

    export_geo = DESIGN_LAB_V7_DIR / "ag_d_v7_spear.export.geo.json"
    exp_res = call_bb("export_model", {"path": str(export_geo), "codec": "bedrock"}, timeout=90)
    geo_doc = json.loads(export_geo.read_text(encoding="utf-8"))
    geo_bones = geo_doc["minecraft:geometry"][0]["bones"]
    geo_cubes = sum(len(b.get("cubes", [])) for b in geo_bones)

    roundtrip_bb = DESIGN_LAB_V7_DIR / "ag_d_v7_spear.roundtrip.bbmodel"
    call_bb("export_project", {"path": str(roundtrip_bb)}, timeout=90)
    rt_load = call_bb("load_project", {"path": str(roundtrip_bb)}, timeout=120)
    rt_chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
    rt_chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
    rt_anims = call_bb("list_animations", {}, timeout=60).get("result", [])

    # Stage slim reference target dummy for visual inspection in Blockbench
    stage_bb = build_slim_qa_stage(bb_data, target_z=-44.0)
    stage_bb["name"] = "ag_d_v7_spear_qa_stage"
    stage_bb["model_identifier"] = "ag_d_v7_spear_qa_stage"
    stage_path = DESIGN_LAB_V7_DIR / "ag_d_v7_spear_qa_stage.bbmodel"
    stage_path.write_text(json.dumps(stage_bb, indent=2), encoding="utf-8")
    call_bb("load_project", {"path": str(stage_path)}, timeout=120)

    sheets: list[str] = []
    videos: list[dict[str, Any]] = []

    sheet_specs = [
        ("spear_combo_2_spin_downcut", 1.20, "front", 12, F1_V7_DIR / "sheet_spear_combo_2_front.png"),
        ("spear_combo_2_spin_downcut", 1.20, "left", 12, F1_V7_DIR / "sheet_spear_combo_2_left.png"),
        ("spear_combo_2_spin_downcut", 1.20, "top", 12, F1_V7_DIR / "sheet_spear_combo_2_top.png"),
        ("spear_combo_2_spin_downcut", 1.20, "front_right", 12, F1_V7_DIR / "sheet_spear_combo_2_spin_downcut.png"),
        ("spear_combo_3_rising_cut", 0.80, "left", 8, F1_V7_DIR / "sheet_spear_combo_3_left.png"),
        ("spear_combo_3_rising_cut", 0.80, "front_right", 8, F1_V7_DIR / "sheet_spear_combo_3_rising_cut.png"),
        ("spear_combo_4_tornado", 1.30, "front", 12, F1_V7_DIR / "sheet_spear_combo_4_front.png"),
        ("spear_combo_4_tornado", 1.30, "back", 12, F1_V7_DIR / "sheet_spear_combo_4_back.png"),
        ("spear_combo_4_tornado", 1.30, "top", 12, F1_V7_DIR / "sheet_spear_combo_4_top.png"),
        ("spear_combo_4_tornado", 1.30, "front_right", 12, F1_V7_DIR / "sheet_spear_combo_4_tornado.png"),
        ("spear_combo_5_overhead_slam", 1.40, "left", 12, F1_V7_DIR / "sheet_spear_combo_5_left.png"),
        ("spear_combo_5_overhead_slam", 1.40, "front_right", 12, F1_V7_DIR / "sheet_spear_combo_5_overhead_slam.png"),
        ("spear_combo_1_to_5_preview", 6.00, "front_right", 16, F1_V7_DIR / "sheet_spear_combo_1_to_5_preview.png"),
        ("spear_guard_idle", 2.00, "front_right", 8, F2_V7_DIR / "sheet_spear_guard_idle_regcheck.png"),
        ("spear_combo_1_thrust", 0.80, "left", 8, F2_V7_DIR / "sheet_spear_combo_1_thrust_regcheck.png"),
        ("run_loop", 0.60, "left", 8, F2_V7_DIR / "sheet_run_loop_regcheck.png"),
    ]
    for sn, L, vw, ns, outp in sheet_specs:
        make_contact_sheet_v7(sn, f"animation.combatant.{sn}", L, outp, view=vw, n_samples=ns)
        sheets.append(str(outp.relative_to(REPO_ROOT)))

    s25 = F1_V7_DIR / "sheet_spear_combo_2_to_5_guard.png"
    make_slice_contact_sheet_v7("spear_combo_2_to_5_guard", "animation.combatant.spear_combo_1_to_5_preview", 0.80, 6.00, s25, view="front_right", n_samples=16)
    sheets.append(str(s25.relative_to(REPO_ROOT)))

    mp4_specs = [
        ("spear_combo_2_spin_downcut", 1.20, 1, 1, ["front", "left", "front_right"], "spear_combo_2_spin_downcut.mp4"),
        ("spear_combo_3_rising_cut", 0.80, 1, 1, ["left", "front_right"], "spear_combo_3_rising_cut.mp4"),
        ("spear_combo_4_tornado", 1.30, 1, 1, ["front", "top", "front_right"], "spear_combo_4_tornado.mp4"),
        ("spear_combo_5_overhead_slam", 1.40, 1, 1, ["left", "front_right"], "spear_combo_5_overhead_slam.mp4"),
        ("spear_combo_1_to_5_preview", 6.00, 1, 1, ["front_right", "left"], "spear_combo_1_to_5_preview.mp4"),
        ("spear_combo_1_to_5_preview", 6.00, 1, 3, ["front_right", "left"], "spear_combo_1_to_5_preview_slowmo_033x.mp4"),
        ("spear_guard_idle", 2.00, 1, 1, ["front_right", "left"], "spear_guard_idle_regcheck.mp4"),
        ("spear_combo_1_thrust", 0.80, 1, 1, ["left", "front_right"], "spear_combo_1_thrust_regcheck.mp4"),
        ("run_loop", 0.60, 2, 1, ["left", "front_right"], "run_loop_regcheck.mp4"),
    ]
    for sn, L, lp, sr, vws, fn in mp4_specs:
        videos.append(encode_20fps_times_slice_v7(sn, f"animation.combatant.{sn}", 0.0, L, F3_V7_DIR / fn, views=vws, loops=lp, slow_mo_repeat=sr))

    videos.append(encode_20fps_times_slice_v7(
        "spear_combo_2_to_5_guard", "animation.combatant.spear_combo_1_to_5_preview",
        0.80, 6.00, F3_V7_DIR / "spear_combo_2_to_5_guard.mp4",
        views=["front_right", "left"], slow_mo_repeat=1,
    ))

    comparisons = [
        (V6_REF_DIR / "f1_animacoes_combate/sheet_spear_combo_2_spin_downcut.png", F1_V7_DIR / "sheet_spear_combo_2_spin_downcut.png", CMP_V7_DIR / "comparacao_v6_vs_v7_c2_front_right.png", "Combo 2 (front_right)"),
        (V6_REF_DIR / "f1_animacoes_combate/sheet_spear_combo_2_left.png", F1_V7_DIR / "sheet_spear_combo_2_left.png", CMP_V7_DIR / "comparacao_v6_vs_v7_c2_left.png", "Combo 2 (perfil lateral)"),
        (V6_REF_DIR / "f1_animacoes_combate/sheet_spear_combo_3_rising_cut.png", F1_V7_DIR / "sheet_spear_combo_3_rising_cut.png", CMP_V7_DIR / "comparacao_v6_vs_v7_c3_rising.png", "Combo 3 (front_right)"),
        (V6_REF_DIR / "f1_animacoes_combate/sheet_spear_combo_4_tornado.png", F1_V7_DIR / "sheet_spear_combo_4_tornado.png", CMP_V7_DIR / "comparacao_v6_vs_v7_c4_tornado.png", "Combo 4 (front_right)"),
        (V6_REF_DIR / "f1_animacoes_combate/sheet_spear_combo_5_left.png", F1_V7_DIR / "sheet_spear_combo_5_left.png", CMP_V7_DIR / "comparacao_v6_vs_v7_c5_slam.png", "Combo 5 (perfil lateral)"),
        (V6_REF_DIR / "f1_animacoes_combate/sheet_spear_combo_1_to_5_preview.png", F1_V7_DIR / "sheet_spear_combo_1_to_5_preview.png", CMP_V7_DIR / "comparacao_v6_vs_v7_combo_chain.png", "Combo 1->5 Encadeado"),
    ]
    for old_p, new_p, out_p, lbl in comparisons:
        make_v6_vs_v7_comparison(old_p, new_p, out_p, lbl)

    bb_live = {
        "blockbench_version": "5.2.2",
        "check_model": chk_model,
        "check_rig": chk_rig,
        "audit_complexity": aud_comp,
        "export_geckolib_ok": bool(exp_res.get("ok")),
        "export_geo_bytes": export_geo.stat().st_size,
        "export_geo_sha256": sha256_file(export_geo),
        "export_geo_bones": len(geo_bones),
        "export_geo_cubes": geo_cubes,
        "roundtrip_import_ok": bool(rt_load.get("ok")),
        "roundtrip_check_model": rt_chk_model,
        "roundtrip_check_rig": rt_chk_rig,
        "roundtrip_animations": [{"name": a.get("name"), "length": a.get("length"), "loop": a.get("loop")} for a in rt_anims] if isinstance(rt_anims, list) else [],
        "sheets_count": len(sheets),
        "sheets": sheets,
        "videos_count": len(videos),
        "videos": videos,
    }
    (METRICS_V7_DIR / "v7_blockbench_live_results.json").write_text(json.dumps(bb_live, indent=2), encoding="utf-8")

    forge_res = run_v7_forge_qa()
    return {"hygiene": hygiene, "fk_rows": fk_rows, "obb_rows": obb_rows, "bb_live": bb_live, "forge_res": forge_res}


if __name__ == "__main__":
    res = run_all_v7_qa()
    print("V7 FULL BLOCKBENCH + TELEMETRY + FORGE QA COMPLETE:")
    print("  export bones/cubes:", res["bb_live"]["export_geo_bones"], res["bb_live"]["export_geo_cubes"])
    print("  roundtrip issues:", res["bb_live"]["roundtrip_check_model"].get("issue_count"), res["bb_live"]["roundtrip_check_rig"].get("issue_count"))
    print("  sheets:", res["bb_live"]["sheets_count"], "videos:", res["bb_live"]["videos_count"])
    print("  forge rc:", res["forge_res"]["run"]["returncode"], "frames:", res["forge_res"]["evidence"].get("captured_frames"))
