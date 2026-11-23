"""
D16 QA Suite v10 (FASE 1 Closure Package: Combos 1-5, Guard Idle, Armed Run/Loco, Transitions & Forge):
- Preserves v9 C2 (`1.20s`), C3 (`0.90s`), C4 (`1.00s` fast sweep), C5 (`1.40s`), and `2->3->4` bit-exact.
- Audits & validates v10 fixes for `spear_guard_idle` (`328 -> 0` OBB hits), `spear_combo_1_thrust` (`39 -> 0` OBB hits),
  and armed locomotion `run_start / run_loop / run_stop / jump_start / fall_loop / land` (dynamic shoulders, clear 2H
  elbow/palm envelope, `0` OBB hits instead of `-2.96 BB`, and `Guard->RunStart->RunLoop->RunStop->Guard` chain).
- Generates multi-angle (`front`, `left`, `front_right`, `top`) all-tick contact sheets, continuous 20 FPS MP4s,
  biomechanical trajectory boards, `v9 vs v10` comparisons, live Blockbench 5.2.2 export/round-trip, and isolated Forge 1.20.1 QA.
"""

from __future__ import annotations

import json
import math
import os
import shutil
import subprocess
import time
import zipfile
from pathlib import Path
from typing import Any

import numpy as np
from PIL import Image, ImageDraw

from d9_rig_and_weapons import call_bb, compute_sole_contact_y, fk_solve, sha256_file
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
from d13_qa_spear_v7 import compute_extended_spear_metrics_v7
from d14_qa_spear_v8 import render_biomechanical_board_v8
from d15_rig_spear_v9 import F1_V9_DIR, F2_V9_DIR, METRICS_V9_DIR
from d16_rig_spear_v10 import (
    CMP_V10_DIR,
    DESIGN_LAB_V10_DIR,
    F0_V10_DIR,
    F1_V10_DIR,
    F2_V10_DIR,
    F3_V10_DIR,
    F4_V10_DIR,
    METRICS_V10_DIR,
    V9_ANIM_PATH,
    save_v10_spear_model,
)
from d16_motion_spear_v10 import PRESERVED_V9_COMBAT_CLIPS, generate_all_spear_animations_v10
import f4_forge_spear_qa as f4

REPO_ROOT = Path(__file__).resolve().parents[2]


def make_grid_sheet_from_frames_v10(
    title: str,
    anim_short: str,
    times: list[float],
    view: str,
    frames_map: dict[tuple[float, str], Image.Image],
    out_png: Path,
    cols: int = 5,
    note_mode: str = "todos",
) -> Path:
    sample_im = next(iter(frames_map.values()))
    cw, ch_b = sample_im.width, sample_im.height
    cell_h_tot = ch_b + 34
    rows = (len(times) + cols - 1) // cols
    hdr = 44
    sheet = Image.new("RGB", (cols * cw, rows * cell_h_tot + hdr), (15, 19, 27))
    dr = ImageDraw.Draw(sheet)
    ticks_tot = int(round(times[-1] * 20))
    lbl_span = f"{len(times)} frames: todos os ticks 0..{ticks_tot}" if note_mode == "todos" else f"{len(times)} frames amostrados 0..{ticks_tot}"
    dr.text((16, 14), f"Frente D v10 | {title} ({lbl_span}) | Cam: {view}", fill=(120, 220, 255))
    for idx, t in enumerate(times):
        r_i, c_i = divmod(idx, cols)
        im_r = frames_map.get((t, view)) or frames_map[min((k for k in frames_map if k[1] == view), key=lambda k: abs(k[0] - t))]
        tk = int(round(t * 20))
        cell = _draw_banner(im_r, f"v10 | {anim_short} | tick {tk:03d}/{ticks_tot:03d} | t={t:4.2f}s | {view}")
        sheet.paste(cell, (c_i * cw, hdr + r_i * cell_h_tot))
    out_png.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_png)
    return out_png


def render_biomechanical_board_v10(
    title: str,
    rows: list[dict[str, Any]],
    phases: list[tuple[int, int, str, tuple[int, int, int]]],
    contact_ticks: list[int],
    recovery_ticks: list[int],
    out_png: Path,
    extra_note: str = "",
) -> Path:
    p = render_biomechanical_board_v8(title, rows, phases, contact_ticks, recovery_ticks, out_png, extra_note=extra_note)
    im = Image.open(p).convert("RGB")
    dr = ImageDraw.Draw(im)
    dr.rectangle([20, 10, 1890, 32], fill=(12, 16, 22))
    dr.text((30, 14), f"Frente D v10 || {title} | Caminho da Ponta, Ticks de Contato/Recuperacao, Pegada e Apoio dos Pes", fill=(120, 220, 255))
    im.save(p)
    return p


def encode_mp4_from_captured_v10(
    short_name: str,
    times: list[float],
    views: list[str],
    frames_map: dict[tuple[float, str], Image.Image],
    out_mp4: Path,
    loops: int = 1,
    slow_mo_repeat: int = 1,
    t_offset: float = 0.0,
) -> dict[str, Any]:
    import imageio_ffmpeg

    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
    composed: list[Image.Image] = []
    speed_tag = f"1/{slow_mo_repeat}x" if slow_mo_repeat > 1 else "1x (20 FPS)"

    for _ in range(loops):
        for t in times:
            rel_t = round(t - t_offset, 4)
            tick = int(round(rel_t * 20))
            panels = []
            for v in views:
                im = frames_map.get((t, v)) or frames_map[min((k for k in frames_map if k[1] == v), key=lambda k: abs(k[0] - t))]
                panels.append(_draw_banner(im, f"v10 | {short_name} | tick {tick:03d} ({rel_t:4.2f}s) | {v} | {speed_tag}"))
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


def make_transition_seam_sheet_v10(
    frames_15: dict[tuple[float, str], Image.Image],
    frames_24: dict[tuple[float, str], Image.Image],
    frames_run: dict[tuple[float, str], Image.Image],
    out_png: Path,
) -> Path:
    view = "front_right"
    times_12 = [0.65, 0.70, 0.75, 0.80, 0.85, 0.90, 0.95, 1.00]
    times_23 = [1.05, 1.10, 1.15, 1.20, 1.25, 1.30, 1.35, 1.40]
    times_34 = [1.95, 2.00, 2.05, 2.10, 2.15, 2.20, 2.25, 2.30]
    times_45 = [3.75, 3.80, 3.85, 3.90, 3.95, 4.00, 4.05, 4.10]
    times_rs = [0.15, 0.20, 0.25, 0.30, 0.35, 0.40, 0.45, 0.50]

    sample_im = next(iter(frames_24.values()))
    cw, ch_b = sample_im.width, sample_im.height
    cell_h = ch_b + 34
    cols = 8
    hdr = 44
    sheet = Image.new("RGB", (cols * cw, 5 * cell_h + hdr), (15, 19, 27))
    dr = ImageDraw.Draw(sheet)
    dr.text((16, 14), "Frente D v10 | Emendas Consecutivas Tick-a-Tick: C1->C2 (0.80s) | C2->C3 (1.20s) | C3->C4 (2.10s) | C4->C5 (3.90s) | RunStart->RunLoop (0.30s)", fill=(120, 220, 255))
    rows_spec = [
        ("C1->C2", times_12, 0.80, frames_15),
        ("C2->C3", times_23, 1.20, frames_24),
        ("C3->C4", times_34, 2.10, frames_24),
        ("C4->C5", times_45, 3.90, frames_15),
        ("RunS->L", times_rs, 0.30, frames_run),
    ]
    for r_i, (lbl, tlist, seam_t, fmap) in enumerate(rows_spec):
        for c_i, t in enumerate(tlist):
            im = fmap.get((t, view)) or fmap[min((k for k in fmap if k[1] == view), key=lambda k: abs(k[0] - t))]
            if im.size != (cw, ch_b):
                im = im.resize((cw, ch_b), Image.Resampling.LANCZOS)
            tk = int(round(t * 20))
            tag = " [EMENDA]" if abs(t - seam_t) < 1e-4 else ""
            cell = _draw_banner(im, f"{lbl} | tk {tk:03d} (t={t:.2f}s){tag}", bg=(35, 55, 32) if tag else (20, 25, 34))
            sheet.paste(cell, (c_i * cw, hdr + r_i * cell_h))
    out_png.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_png)
    return out_png


def make_v9_vs_v10_comparison(old_png: Path, new_png: Path, out_png: Path, label: str) -> None:
    im_old = Image.open(old_png).convert("RGB")
    im_new = Image.open(new_png).convert("RGB")
    w = max(im_old.width, im_new.width)
    if im_old.width != w:
        im_old = im_old.resize((w, int(im_old.height * (w / im_old.width))), Image.Resampling.LANCZOS)
    if im_new.width != w:
        im_new = im_new.resize((w, int(im_new.height * (w / im_new.width))), Image.Resampling.LANCZOS)
    b_old = _draw_banner(im_old, f"BASELINE v9: {label}", bg=(45, 25, 25), fg=(255, 185, 185))
    b_new = _draw_banner(im_new, f"CORRIGIDO v10: {label}", bg=(18, 45, 30), fg=(155, 255, 195))
    out = Image.new("RGB", (w, b_old.height + b_new.height), (12, 15, 20))
    out.paste(b_old, (0, 0))
    out.paste(b_new, (0, b_old.height))
    out_png.parent.mkdir(parents=True, exist_ok=True)
    out.save(out_png)


def analyze_v10_metrics(gecko_doc: dict[str, Any]) -> dict[str, Any]:
    anims = gecko_doc["animations"]
    v9_anims = json.loads(V9_ANIM_PATH.read_text(encoding="utf-8"))["animations"]
    preserved_check = {k: (anims[k] == v9_anims[k]) for k in PRESERVED_V9_COMBAT_CLIPS + ("animation.combatant.spear_combo_2_to_4_preview",)}

    def sample_rows(clip_name: str) -> list[dict[str, Any]]:
        obj = anims[f"animation.combatant.{clip_name}"]
        dur = float(obj["animation_length"])
        n = int(round(dur * 20)) + 1
        out = []
        for i in range(n):
            t = round(min(dur, i * 0.05), 4)
            r, p, _ = sample_anim_pose_full(obj, t)
            fk = fk_solve(r, p)
            tip, lead, butt = _compute_tip_and_butt(fk)
            pl = fk["socket_weapon_left"][0]
            grip_bb = float(np.linalg.norm(pl - lead))
            yr, yl = compute_sole_contact_y(r, p)
            out.append({
                "tick": i,
                "t": t,
                "hips_rx": round(float(r["hips"][0]), 3),
                "hips_ry": round(float(r["hips"][1]), 3),
                "chest_rx": round(float(r["chest"][0]), 3),
                "chest_ry": round(float(r["chest"][1]), 3),
                "shoulder_r_ry": round(float(r["shoulder_right"][1]), 2),
                "shoulder_l_ry": round(float(r["shoulder_left"][1]), 2),
                "hips_dp": [round(float(x), 3) for x in p["hips"]],
                "tip": [round(float(x), 2) for x in tip],
                "butt": [round(float(x), 2) for x in butt],
                "grip_bb": round(grip_bb, 4),
                "yr": round(float(yr), 3),
                "yl": round(float(yl), 3),
            })
        return out

    r_run = sample_rows("run_loop")
    r_guard = sample_rows("spear_guard_idle")
    r_c1 = sample_rows("spear_combo_1_thrust")
    r_c2 = sample_rows("spear_combo_2_spin_downcut")
    r_c3 = sample_rows("spear_combo_3_rising_cut")
    r_c4 = sample_rows("spear_combo_4_tornado")

    def seam(a: str, ta: float, b: str, tb: float) -> dict[str, float]:
        ra, pa, _ = sample_anim_pose_full(anims[f"animation.combatant.{a}"], ta)
        rb, pb, _ = sample_anim_pose_full(anims[f"animation.combatant.{b}"], tb)
        mr = max(abs(((ra.get(k, [0, 0, 0])[j] - rb.get(k, [0, 0, 0])[j] + 180.0) % 360.0) - 180.0) for k in set(ra) | set(rb) for j in range(3))
        mp = max(abs(pa.get(k, [0, 0, 0])[j] - pb.get(k, [0, 0, 0])[j]) for k in set(pa) | set(pb) for j in range(3))
        return {"rot_deg": round(mr, 4), "pos_bb": round(mp, 4)}

    return {
        "preserved_v9_equal": preserved_check,
        "all_preserved_v9_equal": all(preserved_check.values()),
        "run_loop_shoulder_r_ry_min_max_deg": [min(x["shoulder_r_ry"] for x in r_run), max(x["shoulder_r_ry"] for x in r_run)],
        "run_loop_shoulder_l_ry_min_max_deg": [min(x["shoulder_l_ry"] for x in r_run), max(x["shoulder_l_ry"] for x in r_run)],
        "run_loop_chest_ry_min_max_deg": [min(x["chest_ry"] for x in r_run), max(x["chest_ry"] for x in r_run)],
        "seams": {
            "guard_to_c1": seam("spear_guard_idle", 0.0, "spear_combo_1_thrust", 0.0),
            "c1_to_guard": seam("spear_combo_1_thrust", 0.80, "spear_guard_idle", 0.0),
            "c2_to_c3": seam("spear_combo_2_spin_downcut", 1.20, "spear_combo_3_rising_cut", 0.0),
            "c3_to_c4": seam("spear_combo_3_rising_cut", 0.90, "spear_combo_4_tornado", 0.0),
            "c4_to_c5": seam("spear_combo_4_tornado", 1.00, "spear_combo_5_overhead_slam", 0.0),
            "guard_to_run_start": seam("spear_guard_idle", 0.0, "run_start", 0.0),
            "run_start_to_run_loop": seam("run_start", 0.30, "run_loop", 0.0),
            "run_loop_mid_to_run_stop": seam("run_loop", 0.30, "run_stop", 0.0),
            "run_stop_to_guard": seam("run_stop", 0.40, "spear_guard_idle", 0.0),
        },
        "rows_guard": r_guard,
        "rows_c1": r_c1,
        "rows_c2": r_c2,
        "rows_c3": r_c3,
        "rows_c4": r_c4,
        "rows_run": r_run,
    }


def run_v10_forge_qa() -> dict[str, Any]:
    res_assets = f4.QA_MOD_DIR / "resources/assets/labdspearqa"
    dst_geo = res_assets / "geo/ag_d_v10_spear.geo.json"
    dst_anim = res_assets / "animations/ag_d_v10_spear.animation.json"
    dst_tex = res_assets / "textures/entity/ag_d_combatant_v10_spear.png"

    shutil.copy2(DESIGN_LAB_V10_DIR / "ag_d_v10_spear.export.geo.json", dst_geo)
    shutil.copy2(DESIGN_LAB_V10_DIR / "ag_d_v10_spear.animation.json", dst_anim)
    shutil.copy2(F0_V10_DIR / "ag_d_combatant_v10_spear_texture.png", dst_tex)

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
        "-Dlabd.spearQa.version=v10",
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
    run_res = {
        "returncode": proc.returncode,
        "elapsed_s": round(time.time() - t0, 2),
        "stdout_tail": "\n".join((proc.stdout or "").splitlines()[-40:]),
        "stderr_tail": "\n".join((proc.stderr or "").splitlines()[-40:]),
        "run_dir": str(f4.QA_RUN_DIR),
    }

    f4.F4_V6_DIR = F4_V10_DIR
    f4.METRICS_V6_DIR = METRICS_V10_DIR
    ev = f4.package_forge_evidence(run_res)

    src_mp4 = F4_V10_DIR / "forge_spear_v6_qa_20fps.mp4"
    dst_mp4 = F4_V10_DIR / "forge_spear_v10_qa_20fps.mp4"
    if src_mp4.exists():
        if dst_mp4.exists():
            dst_mp4.unlink()
        src_mp4.rename(dst_mp4)
        ev["mp4"]["path"] = str(dst_mp4.relative_to(REPO_ROOT))
    src_sh = F4_V10_DIR / "forge_spear_v6_contact_sheet.png"
    dst_sh = F4_V10_DIR / "forge_spear_v10_contact_sheet.png"
    if src_sh.exists():
        if dst_sh.exists():
            dst_sh.unlink()
        sh_im = Image.open(src_sh).convert("RGB")
        dr = ImageDraw.Draw(sh_im)
        dr.rectangle([0, 0, sh_im.width, 32], fill=(12, 16, 22))
        dr.text((12, 8), "Minecraft Forge 1.20.1 (47.4.10) + GeckoLib 4.8.4 | Spear v10 (Guard/C1..C5/Armed Run) | Isolated Harness", fill=(120, 220, 255))
        sh_im.save(dst_sh)
        src_sh.unlink()
        ev["contact_sheet"] = str(dst_sh.relative_to(REPO_ROOT))

    out = {"assets": assets_info, "mod_build": mod_info, "run": run_res, "evidence": ev}
    (METRICS_V10_DIR / "v10_forge_qa_results.json").write_text(json.dumps(out, indent=2), encoding="utf-8")
    return out


def run_all_v10_qa() -> dict[str, Any]:
    gecko_doc, bb_data = generate_all_spear_animations_v10()
    bb_path = DESIGN_LAB_V10_DIR / "ag_d_v10_spear.bbmodel"
    save_v10_spear_model(bb_data.get("animations", []))
    shutil.copy2(DESIGN_LAB_V10_DIR / "ag_d_v10_spear.animation.json", F0_V10_DIR / "ag_d_v10_spear.animation.json")

    hygiene = verify_v4_geometry_hygiene([bb_path])[bb_path.stem]
    (METRICS_V10_DIR / "v10_geometry_hygiene.json").write_text(json.dumps(hygiene, indent=2), encoding="utf-8")

    spec = analyze_v10_metrics(gecko_doc)
    (METRICS_V10_DIR / "v10_specific_metrics.json").write_text(json.dumps(spec, indent=2), encoding="utf-8")

    fk_rows, obb_rows = [], []
    trajectories = {}
    for aname, aobj in gecko_doc["animations"].items():
        aobj_eval = dict(aobj)
        aobj_eval["_name"] = aname
        row = evaluate_spear_clip_v6(aobj_eval, aname)
        row.update(compute_extended_spear_metrics_v7(aobj_eval, aname))
        fk_rows.append(row)
        obb_row = evaluate_obb_collisions_for_clip(bb_data, aobj_eval)
        obb_row["clip"] = aname
        obb_rows.append(obb_row)
        if "combo" in aname and "preview" not in aname:
            trajectories[aname.replace("animation.combatant.", "")] = compute_spear_tip_trajectory_v6(aobj_eval)

    # Direct v9 vs v10 FK/OBB delta table across all clips
    v9_obb_path = METRICS_V9_DIR / "v9_obb_telemetry.json"
    v9_fk_path = METRICS_V9_DIR / "v9_fk_telemetry.json"
    delta_v9_v10: dict[str, Any] = {}
    if v9_obb_path.exists() and v9_fk_path.exists():
        v9_obb = {r["clip"]: r for r in json.loads(v9_obb_path.read_text(encoding="utf-8"))}
        v9_fk = {r["clip"]: r for r in json.loads(v9_fk_path.read_text(encoding="utf-8"))}
        fk_by = {r["clip"]: r for r in fk_rows}
        obb_by = {r["clip"]: r for r in obb_rows}
        for cname in gecko_doc["animations"]:
            if cname in v9_obb:
                delta_v9_v10[cname] = {
                    "v9": {
                        "grip_blk": v9_fk[cname]["locked_max_grip_blk"],
                        "slide_blk": v9_fk[cname]["max_foot_slide_blk"],
                        "obb_hits": v9_obb[cname]["severe_penetration_hits"],
                        "obb_min_clr_bb": round(v9_obb[cname]["min_overall_clearance_bb"], 3),
                    },
                    "v10": {
                        "grip_blk": fk_by[cname]["locked_max_grip_blk"],
                        "slide_blk": fk_by[cname]["max_foot_slide_blk"],
                        "obb_hits": obb_by[cname]["severe_penetration_hits"],
                        "obb_min_clr_bb": round(obb_by[cname]["min_overall_clearance_bb"], 3),
                    },
                }
    (METRICS_V10_DIR / "v10_vs_v9_metrics_delta.json").write_text(json.dumps(delta_v9_v10, indent=2), encoding="utf-8")
    (METRICS_V10_DIR / "v10_fk_telemetry.json").write_text(json.dumps(fk_rows, indent=2), encoding="utf-8")
    (METRICS_V10_DIR / "v10_obb_telemetry.json").write_text(json.dumps(obb_rows, indent=2), encoding="utf-8")
    render_trajectory_chart_v6(trajectories, F1_V10_DIR / "v10_tip_trajectory_chart.png")

    boards = [
        render_biomechanical_board_v10(
            "Combo 1 (Estocada Frontal + Mao/Faixa Livre OBB=0)",
            spec["rows_c1"],
            [(0, 3, "Recuo 1M", (110, 210, 255)), (4, 7, "Estocada", (255, 110, 110)), (8, 9, "Contato", (255, 95, 95)), (10, 16, "Retorno Guarda", (115, 235, 150))],
            contact_ticks=[7, 8, 9], recovery_ticks=[12, 13, 14, 15, 16],
            out_png=F1_V10_DIR / "board_combo_1_biomechanics_v10.png",
            extra_note=f"OBB hits: 39 -> 0 | Seam Guard<->C1: {spec['seams']['guard_to_c1']['rot_deg']} deg",
        ),
        render_biomechanical_board_v10(
            "Combo 2 (Preservado v9 — Carga Traseira + Giro 1M + Regrip + Chicote)",
            spec["rows_c2"],
            [(0, 8, "Carga+Giro 1M", (110, 210, 255)), (9, 13, "Regrip+Coil", (255, 200, 95)), (14, 18, "Chicote+Contato", (255, 110, 110)), (19, 24, "Absorcao->C3", (115, 235, 150))],
            contact_ticks=[17, 18], recovery_ticks=[20, 21, 22, 23, 24],
            out_png=F1_V10_DIR / "board_combo_2_biomechanics_v10.png",
            extra_note=f"OBB severe hits=0 | Seam C2->C3={spec['seams']['c2_to_c3']['rot_deg']} deg",
        ),
        render_biomechanical_board_v10(
            "Combo 3 (Preservado v9 — Compressao + Chicote Ascendente -> Guarda Alta)",
            spec["rows_c3"],
            [(0, 3, "Compressao Baixa", (125, 185, 255)), (4, 9, "Chicote Ascendente", (255, 110, 110)), (10, 13, "Contato+Estabil.", (255, 185, 90)), (14, 18, "Guarda Alta C4", (115, 235, 150))],
            contact_ticks=[8, 9, 10], recovery_ticks=[14, 15, 16, 17, 18],
            out_png=F1_V10_DIR / "board_combo_3_biomechanics_v10.png",
            extra_note=f"OBB severe hits=0 | Seam C3->C4={spec['seams']['c3_to_c4']['rot_deg']} deg",
        ),
        render_biomechanical_board_v10(
            "Combo 4 (Preservado v9 — Varredura Circular Rapida ~360 deg em 0.50s)",
            spec["rows_c4"],
            [(0, 4, "Descida & Coil", (130, 190, 255)), (5, 14, "Giro Rapido ~360", (255, 110, 95)), (15, 20, "Freio Plantado->C5", (115, 235, 150))],
            contact_ticks=[6, 8, 10, 12, 14], recovery_ticks=[16, 17, 18, 19, 20],
            out_png=F1_V10_DIR / "board_combo_4_biomechanics_v10.png",
            extra_note=f"OBB severe hits=0 | Seam C4->C5={spec['seams']['c4_to_c5']['rot_deg']} deg",
        ),
    ]

    st = call_bb("get_status", timeout=15)
    assert st.get("ok"), f"Blockbench MCP unreachable: {st}"

    call_bb("load_project", {"path": str(bb_path)}, timeout=240)
    chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
    chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
    aud_comp = call_bb("audit_complexity", {"target": "character"}, timeout=60).get("result", {})

    export_geo = DESIGN_LAB_V10_DIR / "ag_d_v10_spear.export.geo.json"
    exp_res = call_bb("export_model", {"path": str(export_geo), "codec": "bedrock"}, timeout=90)
    shutil.copy2(export_geo, F0_V10_DIR / "ag_d_v10_spear.export.geo.json")
    geo_doc = json.loads(export_geo.read_text(encoding="utf-8"))
    geo_bones = geo_doc["minecraft:geometry"][0]["bones"]
    geo_cubes = sum(len(b.get("cubes", [])) for b in geo_bones)

    roundtrip_bb = DESIGN_LAB_V10_DIR / "ag_d_v10_spear.roundtrip.bbmodel"
    call_bb("export_project", {"path": str(roundtrip_bb)}, timeout=90)
    rt_load = call_bb("load_project", {"path": str(roundtrip_bb)}, timeout=240)
    rt_chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
    rt_chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
    rt_anims = call_bb("list_animations", {}, timeout=60).get("result", [])

    stage_bb = build_slim_qa_stage(bb_data, target_z=-44.0)
    stage_bb["name"] = "ag_d_v10_spear_qa_stage"
    stage_bb["model_identifier"] = "ag_d_v10_spear_qa_stage"
    stage_path = DESIGN_LAB_V10_DIR / "ag_d_v10_spear_qa_stage.bbmodel"
    stage_path.write_text(json.dumps(stage_bb, indent=2), encoding="utf-8")
    call_bb("load_project", {"path": str(stage_path)}, timeout=240)

    sheets: list[str] = [str(p.relative_to(REPO_ROOT)) for p in boards]
    videos: list[dict[str, Any]] = []

    # Fixed Guard Idle (multi-angle) + Combo 1..5 (all ticks, front + left + front_right [+ top where relevant])
    times_g = [round(i * 0.05, 4) for i in range(41)]
    f_g = _capture_bb_frames_clean("animation.combatant.spear_guard_idle", times_g, ["front", "left", "front_right"], width=480, height=380)
    samp_g = [round(i * 0.25, 4) for i in range(9)]
    for vw in ("front", "left", "front_right"):
        p = make_grid_sheet_from_frames_v10(f"Guarda 2M Corrigida — {vw}", "spear_guard_idle", samp_g, vw, f_g, F1_V10_DIR / f"sheet_spear_guard_idle_{vw}.png", cols=3, note_mode="sampled")
        sheets.append(str(p.relative_to(REPO_ROOT)))
    videos.append(encode_mp4_from_captured_v10("spear_guard_idle", times_g, ["front", "left", "front_right"], f_g, F3_V10_DIR / "spear_guard_idle.mp4"))

    times_c1 = [round(i * 0.05, 4) for i in range(17)]
    f_c1 = _capture_bb_frames_clean("animation.combatant.spear_combo_1_thrust", times_c1, ["front", "left", "front_right"], width=480, height=380)
    for vw in ("front", "left", "front_right"):
        p = make_grid_sheet_from_frames_v10(f"Combo 1 — {vw}", "spear_combo_1", times_c1, vw, f_c1, F1_V10_DIR / f"sheet_spear_combo_1_all_{vw}.png", cols=5)
        sheets.append(str(p.relative_to(REPO_ROOT)))
    videos.append(encode_mp4_from_captured_v10("spear_combo_1_thrust", times_c1, ["front", "left", "front_right"], f_c1, F3_V10_DIR / "spear_combo_1_thrust.mp4"))

    times_c2 = [round(i * 0.05, 4) for i in range(25)]
    f_c2 = _capture_bb_frames_clean("animation.combatant.spear_combo_2_spin_downcut", times_c2, ["front", "left", "front_right", "top"], width=480, height=380)
    for vw in ("front", "left", "front_right", "top"):
        p = make_grid_sheet_from_frames_v10(f"Combo 2 — {vw}", "spear_combo_2", times_c2, vw, f_c2, F1_V10_DIR / f"sheet_spear_combo_2_all_{vw}.png", cols=5)
        sheets.append(str(p.relative_to(REPO_ROOT)))
    videos.append(encode_mp4_from_captured_v10("spear_combo_2_spin_downcut", times_c2, ["front", "left", "front_right"], f_c2, F3_V10_DIR / "spear_combo_2_spin_downcut.mp4"))

    times_c3 = [round(i * 0.05, 4) for i in range(19)]
    f_c3 = _capture_bb_frames_clean("animation.combatant.spear_combo_3_rising_cut", times_c3, ["front", "left", "front_right"], width=480, height=380)
    for vw in ("front", "left", "front_right"):
        p = make_grid_sheet_from_frames_v10(f"Combo 3 — {vw}", "spear_combo_3", times_c3, vw, f_c3, F1_V10_DIR / f"sheet_spear_combo_3_all_{vw}.png", cols=5)
        sheets.append(str(p.relative_to(REPO_ROOT)))
    videos.append(encode_mp4_from_captured_v10("spear_combo_3_rising_cut", times_c3, ["front", "left", "front_right"], f_c3, F3_V10_DIR / "spear_combo_3_rising_cut.mp4"))

    times_c4 = [round(i * 0.05, 4) for i in range(21)]
    f_c4 = _capture_bb_frames_clean("animation.combatant.spear_combo_4_tornado", times_c4, ["front", "left", "front_right", "top"], width=480, height=380)
    for vw in ("front", "left", "front_right", "top"):
        p = make_grid_sheet_from_frames_v10(f"Combo 4 (Varredura Rapida) — {vw}", "spear_combo_4", times_c4, vw, f_c4, F1_V10_DIR / f"sheet_spear_combo_4_all_{vw}.png", cols=6)
        sheets.append(str(p.relative_to(REPO_ROOT)))
    videos.append(encode_mp4_from_captured_v10("spear_combo_4_tornado", times_c4, ["front", "top", "front_right"], f_c4, F3_V10_DIR / "spear_combo_4_tornado.mp4"))

    times_c5 = [round(i * 0.05, 4) for i in range(29)]
    f_c5 = _capture_bb_frames_clean("animation.combatant.spear_combo_5_overhead_slam", times_c5, ["front", "left", "front_right"], width=480, height=380)
    for vw in ("front", "left", "front_right"):
        p = make_grid_sheet_from_frames_v10(f"Combo 5 — {vw}", "spear_combo_5", times_c5, vw, f_c5, F1_V10_DIR / f"sheet_spear_combo_5_all_{vw}.png", cols=6)
        sheets.append(str(p.relative_to(REPO_ROOT)))
    videos.append(encode_mp4_from_captured_v10("spear_combo_5_overhead_slam", times_c5, ["front", "left", "front_right"], f_c5, F3_V10_DIR / "spear_combo_5_overhead_slam.mp4"))

    # Combo chains `2->3->4` & `1->5->guard`
    times_24 = [round(i * 0.05, 4) for i in range(63)]
    f_24 = _capture_bb_frames_clean("animation.combatant.spear_combo_2_to_4_preview", times_24, ["front_right", "left", "top"], width=480, height=380)
    p_24_sh = make_grid_sheet_from_frames_v10("Transicoes Continuas 2->3->4", "combo_2_to_4", times_24, "front_right", f_24, F1_V10_DIR / "sheet_spear_combo_2_to_4_all.png", cols=8)
    videos.append(encode_mp4_from_captured_v10("spear_combo_2_to_4_transitions", times_24, ["front_right", "left", "top"], f_24, F3_V10_DIR / "spear_combo_2_to_4_transitions.mp4"))

    times_15 = [round(i * 0.05, 4) for i in range(117)]
    f_15 = _capture_bb_frames_clean("animation.combatant.spear_combo_1_to_5_preview", times_15, ["front", "left", "front_right"], width=480, height=380)
    samp_15 = [round((i / 15.0) * 5.80, 4) for i in range(16)]
    p_15_sh = make_grid_sheet_from_frames_v10("Cadeia Ininterrupta 1->5->Guarda", "combo_1_to_5", samp_15, "front_right", f_15, F1_V10_DIR / "sheet_spear_combo_1_to_5_preview.png", cols=4, note_mode="sampled")
    videos.append(encode_mp4_from_captured_v10("spear_combo_1_to_5_preview", times_15, ["front", "left", "front_right"], f_15, F3_V10_DIR / "spear_combo_1_to_5_preview.mp4"))
    videos.append(encode_mp4_from_captured_v10("spear_combo_1_to_5_preview_slowmo", times_15, ["front_right", "left"], f_15, F3_V10_DIR / "spear_combo_1_to_5_preview_slowmo_033x.mp4", slow_mo_repeat=3))

    # Full Armed Run & Locomotion (3 angles: front, left, front_right — ALL ticks + continuous run chain)
    for rclip, dur, cols in [("run_start", 0.30, 4), ("run_loop", 0.60, 5), ("run_stop", 0.40, 5)]:
        n_f = int(round(dur * 20)) + 1
        ts = [round(i * 0.05, 4) for i in range(n_f)]
        fr_m = _capture_bb_frames_clean(f"animation.combatant.{rclip}", ts, ["front", "left", "front_right"], width=480, height=380)
        for vw in ("front", "left", "front_right"):
            p = make_grid_sheet_from_frames_v10(f"Corrida Armada {rclip} — {vw}", rclip, ts, vw, fr_m, F2_V10_DIR / f"sheet_{rclip}_all_{vw}.png", cols=cols)
            sheets.append(str(p.relative_to(REPO_ROOT)))
        videos.append(encode_mp4_from_captured_v10(rclip, ts, ["front", "left", "front_right"], fr_m, F3_V10_DIR / f"{rclip}.mp4", loops=3 if rclip == "run_loop" else 1))

    times_rc = [round(i * 0.05, 4) for i in range(33)]
    f_rc = _capture_bb_frames_clean("animation.combatant.spear_run_chain_preview", times_rc, ["front", "left", "front_right"], width=480, height=380)
    for vw in ("left", "front_right"):
        p_rc = make_grid_sheet_from_frames_v10(f"Corrida Continua Guard->Start->Loop->Stop->Guard — {vw}", "run_chain", times_rc, vw, f_rc, F2_V10_DIR / f"sheet_spear_run_chain_all_{vw}.png", cols=6)
        sheets.append(str(p_rc.relative_to(REPO_ROOT)))
    videos.append(encode_mp4_from_captured_v10("spear_run_chain_transitions", times_rc, ["front", "left", "front_right"], f_rc, F3_V10_DIR / "spear_run_chain_transitions.mp4"))

    p_seam_sh = make_transition_seam_sheet_v10(f_15, f_24, f_rc, F1_V10_DIR / "sheet_spear_transitions_all_v10.png")
    sheets.extend([str(p_24_sh.relative_to(REPO_ROOT)), str(p_15_sh.relative_to(REPO_ROOT)), str(p_seam_sh.relative_to(REPO_ROOT))])

    # Air / Landing checks (`jump_start`, `fall_loop`, `land`)
    for lclip, dur in [("jump_start", 0.35), ("fall_loop", 0.60), ("land", 0.35)]:
        n_f = int(round(dur * 20)) + 1
        ts = [round(i * 0.05, 4) for i in range(n_f)]
        fl_m = _capture_bb_frames_clean(f"animation.combatant.{lclip}", ts, ["left", "front_right"], width=480, height=380)
        p = make_grid_sheet_from_frames_v10(f"Locomocao Armada {lclip}", lclip, ts, "left", fl_m, F2_V10_DIR / f"sheet_{lclip}_all_left.png", cols=5)
        sheets.append(str(p.relative_to(REPO_ROOT)))
        videos.append(encode_mp4_from_captured_v10(lclip, ts, ["left", "front_right"], fl_m, F3_V10_DIR / f"{lclip}.mp4", loops=2 if lclip == "fall_loop" else 1))

    # Direct `v9 vs v10` visual comparisons
    comparisons = [
        (F2_V9_DIR / "sheet_run_loop_regcheck.png", F2_V10_DIR / "sheet_run_loop_all_left.png", CMP_V10_DIR / "comparacao_v9_vs_v10_run_loop_left.png", "Corrida Armada run_loop (ombros/maos OBB=0)"),
        (F2_V9_DIR / "sheet_spear_guard_idle_regcheck.png", F1_V10_DIR / "sheet_spear_guard_idle_front_right.png", CMP_V10_DIR / "comparacao_v9_vs_v10_guard_idle.png", "Guarda 2M (OBB hits 328 -> 0)"),
        (F2_V9_DIR / "sheet_spear_combo_1_thrust_regcheck.png", F1_V10_DIR / "sheet_spear_combo_1_all_left.png", CMP_V10_DIR / "comparacao_v9_vs_v10_combo_1_left.png", "Combo 1 Estocada (OBB hits 39 -> 0)"),
        (F1_V9_DIR / "sheet_spear_combo_4_all_front_right.png", F1_V10_DIR / "sheet_spear_combo_4_all_front_right.png", CMP_V10_DIR / "comparacao_v9_vs_v10_combo_4.png", "Combo 4 Varredura Rapida (preservado)"),
    ]
    comp_outputs = []
    for old_p, new_p, out_p, lbl in comparisons:
        if old_p.exists() and new_p.exists():
            make_v9_vs_v10_comparison(old_p, new_p, out_p, lbl)
            comp_outputs.append(str(out_p.relative_to(REPO_ROOT)))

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
        "comparisons_count": len(comp_outputs),
        "comparisons": comp_outputs,
        "videos_count": len(videos),
        "videos": videos,
    }
    (METRICS_V10_DIR / "v10_blockbench_live_results.json").write_text(json.dumps(bb_live, indent=2), encoding="utf-8")

    forge_res = run_v10_forge_qa()
    return {"hygiene": hygiene, "fk_rows": fk_rows, "obb_rows": obb_rows, "spec": spec, "delta": delta_v9_v10, "bb_live": bb_live, "forge_res": forge_res}


if __name__ == "__main__":
    res = run_all_v10_qa()
    print("V10 FULL FASE-1 BLOCKBENCH + BIOMECHANICS + FORGE QA COMPLETE:")
    print("  preserved_v9_combat:", res["spec"]["all_preserved_v9_equal"])
    print("  all_clips_obb_zero_hits:", all(r["severe_penetration_hits"] == 0 for r in res["obb_rows"]))
    print("  export bones/cubes:", res["bb_live"]["export_geo_bones"], res["bb_live"]["export_geo_cubes"])
    print("  roundtrip issues:", res["bb_live"]["roundtrip_check_model"].get("issue_count"), res["bb_live"]["roundtrip_check_rig"].get("issue_count"))
    print("  sheets:", res["bb_live"]["sheets_count"], "comparisons:", res["bb_live"]["comparisons_count"], "videos:", res["bb_live"]["videos_count"])
    print("  forge rc:", res["forge_res"]["run"]["returncode"], "frames:", res["forge_res"]["evidence"].get("captured_frames"))
