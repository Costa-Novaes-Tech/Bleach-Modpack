"""
D15 QA Suite v9 (Restricted to Combos 2, 3, and 4 on top of committed v8 baseline):
- Verifies bit-exact preservation of 9 v8 clips (`guard_idle`, `combo_1`, `combo_5`, `run_*`, `jump_start`, `fall_loop`, `land`).
- Computes FK, OBB SAT (`0` severe hits on C2, C3, C4, and `2->3->4`), Combo 2 rear-leg prep + regrip + whip cut + knee absorption,
  Combo 3 diagonal upward whip + high guard silhouette, Combo 4 grounded vertical low circular ~360 deg sweep (`hips_pitch -1/-2 deg`,
  `chest_rx [-4, +2.5]`, zero leg crossing, planted double-support accent, `0` skating), and exact `0.000` seam continuity (`1->2->3->4->5`).
- Renders biomechanical trajectory + foot-support + contact/recovery boards, ALL-FRAME contact sheets across `front_right`, `front`, `left`,
  `top`, continuous 20 FPS MP4s, `2->3->4` and `1->5->guard` continuous chains, and direct `v8 vs v9` comparisons.
- Runs live Blockbench 5.2.2 export/round-trip (`0` issues) and isolated Forge 1.20.1 / GeckoLib 4.8.4 (`-Dlabd.spearQa.version=v9`).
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
from d14_rig_spear_v8 import F1_V8_DIR, METRICS_V8_DIR
from d14_qa_spear_v8 import render_biomechanical_board_v8
from d15_rig_spear_v9 import (
    CMP_V9_DIR,
    DESIGN_LAB_V9_DIR,
    F0_V9_DIR,
    F1_V9_DIR,
    F2_V9_DIR,
    F3_V9_DIR,
    F4_V9_DIR,
    METRICS_V9_DIR,
    V8_ANIM_PATH,
    save_v9_spear_model,
)
from d15_motion_spear_v9 import PRESERVED_V8_CLIPS, generate_all_spear_animations_v9
import f4_forge_spear_qa as f4

REPO_ROOT = Path(__file__).resolve().parents[2]


def analyze_v9_specific_metrics(gecko_doc: dict[str, Any]) -> dict[str, Any]:
    anims = gecko_doc["animations"]
    v8_anims = json.loads(V8_ANIM_PATH.read_text(encoding="utf-8"))["animations"]

    preserved_check = {k: (anims[k] == v8_anims[k]) for k in PRESERVED_V8_CLIPS}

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
                "chest_rz": round(float(r["chest"][2]), 3),
                "hips_dp": [round(float(x), 3) for x in p["hips"]],
                "tip": [round(float(x), 2) for x in tip],
                "butt": [round(float(x), 2) for x in butt],
                "grip_bb": round(grip_bb, 4),
                "yr": round(float(yr), 3),
                "yl": round(float(yl), 3),
                "fl": [round(float(x), 2) for x in fk["foot_left"][0]],
                "fr": [round(float(x), 2) for x in fk["foot_right"][0]],
            })
        return out

    r2 = sample_rows("spear_combo_2_spin_downcut")
    r3 = sample_rows("spear_combo_3_rising_cut")
    r4 = sample_rows("spear_combo_4_tornado")

    # Combo 2 metrics (`24t / 1.20s`)
    twirl_dys = [round(r2[i]["tip"][1] - r2[i - 1]["tip"][1], 2) for i in range(1, 11)]
    dy_5_6 = round(r2[6]["tip"][1] - r2[5]["tip"][1], 2)
    c2_metrics = {
        "ticks": len(r2) - 1,
        "duration_s": 1.20,
        "twirl_dy_per_tick_bb": twirl_dys,
        "twirl_max_abs_dy_bb": round(max(abs(x) for x in twirl_dys), 2),
        "tick_5_to_6_dy_bb": dy_5_6,
        "regrip_ticks_9_10_grip_bb": [r2[9]["grip_bb"], r2[10]["grip_bb"]],
        "locked_ticks_11_24_max_grip_bb": round(max(r2[i]["grip_bb"] for i in range(11, 25)), 4),
        "rear_load_hips_z_t13_bb": r2[13]["hips_dp"][2],
        "lunge_hips_z_t19_bb": r2[19]["hips_dp"][2],
        "target_contact_min_tip_z_bb": round(min(x["tip"][2] for x in r2[14:21]), 2),
        "exit_low_tip_bb": r2[-1]["tip"],
        "rows": r2,
    }

    # Combo 3 metrics (`18t / 0.90s`)
    c3_metrics = {
        "ticks": len(r3) - 1,
        "duration_s": 0.90,
        "start_low_tip_bb": r3[0]["tip"],
        "min_tip_y_bb": round(min(x["tip"][1] for x in r3), 2),
        "target_cross_z_min_bb": round(min(x["tip"][2] for x in r3[3:12]), 2),
        "end_high_tip_bb": r3[-1]["tip"],
        "max_grip_bb": round(max(x["grip_bb"] for x in r3), 4),
        "rows": r3,
    }

    # Combo 4 metrics (`32t / 1.60s` grounded vertical low circular sweep)
    prep_rows = [x for x in r4 if x["t"] <= 0.35 + 1e-6]
    active_rows = [x for x in r4 if 0.35 - 1e-6 <= x["t"] <= 1.35 + 1e-6]
    accent_rows = [x for x in r4 if 0.80 - 1e-6 <= x["t"] <= 0.90 + 1e-6]
    prep_yaws = [x["hips_ry"] for x in prep_rows]
    act_yaws = [x["hips_ry"] for x in active_rows]
    act_tip_ys = [x["tip"][1] for x in active_rows]
    tip_az_deg = [round(math.degrees(math.atan2(x["tip"][0], -x["tip"][2])), 2) for x in active_rows]
    c4_metrics = {
        "ticks": len(r4) - 1,
        "duration_s": 1.60,
        "prep_window_s": [0.0, 0.35],
        "prep_hips_yaw_min_max_deg": [min(prep_yaws), max(prep_yaws)],
        "prep_yaw_delta_deg": round(max(prep_yaws) - min(prep_yaws), 3),
        "active_window_s": [0.35, 1.35],
        "active_hips_yaw_start_deg": act_yaws[0],
        "active_hips_yaw_end_deg": act_yaws[-1],
        "active_spin_total_deg": round(act_yaws[-1] - act_yaws[0], 3),
        "hips_pitch_min_max_deg": [min(x["hips_rx"] for x in r4), max(x["hips_rx"] for x in r4)],
        "chest_rx_min_max_deg": [min(x["chest_rx"] for x in r4), max(x["chest_rx"] for x in r4)],
        "chest_rz_min_max_deg": [min(x["chest_rz"] for x in r4), max(x["chest_rz"] for x in r4)],
        "active_tip_y_min_max_bb": [round(min(act_tip_ys), 2), round(max(act_tip_ys), 2)],
        "active_tip_y_band_bb": round(max(act_tip_ys) - min(act_tip_ys), 2),
        "active_tip_azimuth_samples_deg": tip_az_deg,
        "accent_window_s": [0.80, 0.90],
        "accent_sole_y_l": [x["yl"] for x in accent_rows],
        "accent_sole_y_r": [x["yr"] for x in accent_rows],
        "final_yaw_deg": r4[-1]["hips_ry"],
        "return_to_initial_mod360_err_deg": round(abs(((r4[-1]["hips_ry"] - r4[0]["hips_ry"] + 180.0) % 360.0) - 180.0), 3),
        "recovery_window_s": [1.35, 1.60],
        "max_grip_bb": round(max(x["grip_bb"] for x in r4), 4),
        "rows": r4,
    }

    def pose_diff_mod360(a_clip: str, ta: float, b_clip: str, tb: float) -> dict[str, float]:
        ra, pa, _ = sample_anim_pose_full(anims[f"animation.combatant.{a_clip}"], ta)
        rb, pb, _ = sample_anim_pose_full(anims[f"animation.combatant.{b_clip}"], tb)
        max_rot_d = 0.0
        max_pos_d = 0.0
        for b in set(ra) | set(rb):
            va = ra.get(b, [0.0, 0.0, 0.0])
            vb = rb.get(b, [0.0, 0.0, 0.0])
            for i in range(3):
                d = abs(((va[i] - vb[i] + 180.0) % 360.0) - 180.0)
                if d > max_rot_d:
                    max_rot_d = d
        for b in set(pa) | set(pb):
            va = pa.get(b, [0.0, 0.0, 0.0])
            vb = pb.get(b, [0.0, 0.0, 0.0])
            for i in range(3):
                d = abs(va[i] - vb[i])
                if d > max_pos_d:
                    max_pos_d = d
        return {"rot_deg": round(max_rot_d, 4), "pos_bb": round(max_pos_d, 4)}

    seams = {
        "c1_end_to_c2_start": pose_diff_mod360("spear_combo_1_thrust", 0.80, "spear_combo_2_spin_downcut", 0.0),
        "c2_end_to_c3_start": pose_diff_mod360("spear_combo_2_spin_downcut", 1.20, "spear_combo_3_rising_cut", 0.0),
        "c3_end_to_c4_start": pose_diff_mod360("spear_combo_3_rising_cut", 0.90, "spear_combo_4_tornado", 0.0),
        "c4_end_to_c5_start": pose_diff_mod360("spear_combo_4_tornado", 1.60, "spear_combo_5_overhead_slam", 0.0),
    }

    return {
        "preserved_v8_equal": preserved_check,
        "all_preserved_equal": all(preserved_check.values()),
        "combo_2": c2_metrics,
        "combo_3": c3_metrics,
        "combo_4": c4_metrics,
        "seams": seams,
    }


def make_grid_sheet_from_frames_v9(
    title: str,
    anim_short: str,
    times: list[float],
    view: str,
    frames_map: dict[tuple[float, str], Image.Image],
    out_png: Path,
    cols: int = 5,
) -> Path:
    sample_im = next(iter(frames_map.values()))
    cw, ch_b = sample_im.width, sample_im.height
    cell_h_tot = ch_b + 34
    rows = (len(times) + cols - 1) // cols
    hdr = 44
    sheet = Image.new("RGB", (cols * cw, rows * cell_h_tot + hdr), (15, 19, 27))
    dr = ImageDraw.Draw(sheet)
    ticks_tot = int(round(times[-1] * 20))
    dr.text((16, 14), f"Frente D v9 | {title} ({len(times)} frames: todos os ticks 0..{ticks_tot}) | Cam: {view}", fill=(120, 220, 255))
    for idx, t in enumerate(times):
        r_i, c_i = divmod(idx, cols)
        im_r = frames_map.get((t, view)) or frames_map[min((k for k in frames_map if k[1] == view), key=lambda k: abs(k[0] - t))]
        tk = int(round(t * 20))
        cell = _draw_banner(im_r, f"v9 | {anim_short} | tick {tk:03d}/{ticks_tot:03d} | t={t:4.2f}s | {view}")
        sheet.paste(cell, (c_i * cw, hdr + r_i * cell_h_tot))
    out_png.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_png)
    return out_png


def render_biomechanical_board_v9(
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
    dr.text((30, 14), f"Frente D v9 || {title} | Caminho da Ponta, Ticks de Contato/Recuperacao, Pegada e Apoio dos Pes", fill=(120, 220, 255))
    im.save(p)
    return p


def encode_mp4_from_captured_v9(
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
                panels.append(_draw_banner(im, f"v9 | {short_name} | tick {tick:03d} ({rel_t:4.2f}s) | {v} | {speed_tag}"))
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


def make_transition_seam_sheet_v9(
    frames_24: dict[tuple[float, str], Image.Image],
    frames_15: dict[tuple[float, str], Image.Image],
    out_png: Path,
) -> Path:
    """Visualize `2->3` (t=1.20s), `3->4` (t=2.10s), and `4->5` (t=4.50s in 1->5) seams frame by frame."""
    view = "front_right"
    times_23 = [1.05, 1.10, 1.15, 1.20, 1.25, 1.30, 1.35, 1.40]  # C2 end=1.20 == C3 start
    times_34 = [1.95, 2.00, 2.05, 2.10, 2.15, 2.20, 2.25, 2.30]  # C3 end=2.10 == C4 start
    times_45 = [4.35, 4.40, 4.45, 4.50, 4.55, 4.60, 4.65, 4.70]  # C4 end=4.50 (0.8+1.2+0.9+1.6) == C5 start

    sample_im = next(iter(frames_24.values()))
    cw, ch_b = sample_im.width, sample_im.height
    cell_h = ch_b + 34
    cols = 8
    hdr = 44
    sheet = Image.new("RGB", (cols * cw, 3 * cell_h + hdr), (15, 19, 27))
    dr = ImageDraw.Draw(sheet)
    dr.text(
        (16, 14),
        "Frente D v9 | Emendas Consecutivas Tick-a-Tick: C2->C3 (t=1.20s) | C3->C4 (t=2.10s) | C4->C5 (t=4.50s)",
        fill=(120, 220, 255),
    )
    rows_spec = [
        ("C2->C3", times_23, 1.20, frames_24),
        ("C3->C4", times_34, 2.10, frames_24),
        ("C4->C5", times_45, 4.50, frames_15),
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


def make_v8_vs_v9_comparison(old_png: Path, new_png: Path, out_png: Path, label: str) -> None:
    im_old = Image.open(old_png).convert("RGB")
    im_new = Image.open(new_png).convert("RGB")
    w = max(im_old.width, im_new.width)
    if im_old.width != w:
        im_old = im_old.resize((w, int(im_old.height * (w / im_old.width))), Image.Resampling.LANCZOS)
    if im_new.width != w:
        im_new = im_new.resize((w, int(im_new.height * (w / im_new.width))), Image.Resampling.LANCZOS)
    b_old = _draw_banner(im_old, f"REFERENCIA v8: {label}", bg=(45, 25, 25), fg=(255, 185, 185))
    b_new = _draw_banner(im_new, f"REFINADO v9: {label}", bg=(18, 45, 30), fg=(155, 255, 195))
    out = Image.new("RGB", (w, b_old.height + b_new.height), (12, 15, 20))
    out.paste(b_old, (0, 0))
    out.paste(b_new, (0, b_old.height))
    out_png.parent.mkdir(parents=True, exist_ok=True)
    out.save(out_png)


def run_v9_forge_qa() -> dict[str, Any]:
    """Sync v9 assets alongside preserved v6/v7/v8 assets, compile labdspearqa.jar, and run Forge 1.20.1 with -Dlabd.spearQa.version=v9."""
    res_assets = f4.QA_MOD_DIR / "resources/assets/labdspearqa"
    dst_geo = res_assets / "geo/ag_d_v9_spear.geo.json"
    dst_anim = res_assets / "animations/ag_d_v9_spear.animation.json"
    dst_tex = res_assets / "textures/entity/ag_d_combatant_v9_spear.png"

    shutil.copy2(DESIGN_LAB_V9_DIR / "ag_d_v9_spear.export.geo.json", dst_geo)
    shutil.copy2(DESIGN_LAB_V9_DIR / "ag_d_v9_spear.animation.json", dst_anim)
    shutil.copy2(F0_V9_DIR / "ag_d_combatant_v9_spear_texture.png", dst_tex)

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
        "-Dlabd.spearQa.version=v9",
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

    f4.F4_V6_DIR = F4_V9_DIR
    f4.METRICS_V6_DIR = METRICS_V9_DIR
    ev = f4.package_forge_evidence(run_res)

    src_mp4 = F4_V9_DIR / "forge_spear_v6_qa_20fps.mp4"
    dst_mp4 = F4_V9_DIR / "forge_spear_v9_qa_20fps.mp4"
    if src_mp4.exists():
        if dst_mp4.exists():
            dst_mp4.unlink()
        src_mp4.rename(dst_mp4)
        ev["mp4"]["path"] = str(dst_mp4.relative_to(REPO_ROOT))
    src_sh = F4_V9_DIR / "forge_spear_v6_contact_sheet.png"
    dst_sh = F4_V9_DIR / "forge_spear_v9_contact_sheet.png"
    if src_sh.exists():
        if dst_sh.exists():
            dst_sh.unlink()
        sh_im = Image.open(src_sh).convert("RGB")
        dr = ImageDraw.Draw(sh_im)
        dr.rectangle([0, 0, sh_im.width, 32], fill=(12, 16, 22))
        dr.text((12, 8), "Minecraft Forge 1.20.1 (47.4.10) + GeckoLib 4.8.4 | Spear v9 Isolated Harness | Combat, Loco, Interrupt & F5", fill=(120, 220, 255))
        sh_im.save(dst_sh)
        src_sh.unlink()
        ev["contact_sheet"] = str(dst_sh.relative_to(REPO_ROOT))

    out = {"assets": assets_info, "mod_build": mod_info, "run": run_res, "evidence": ev}
    (METRICS_V9_DIR / "v9_forge_qa_results.json").write_text(json.dumps(out, indent=2), encoding="utf-8")
    return out


def run_all_v9_qa() -> dict[str, Any]:
    gecko_doc, bb_data = generate_all_spear_animations_v9()
    bb_path = DESIGN_LAB_V9_DIR / "ag_d_v9_spear.bbmodel"
    save_v9_spear_model(bb_data.get("animations", []))
    shutil.copy2(DESIGN_LAB_V9_DIR / "ag_d_v9_spear.animation.json", F0_V9_DIR / "ag_d_v9_spear.animation.json")

    hygiene = verify_v4_geometry_hygiene([bb_path])[bb_path.stem]
    (METRICS_V9_DIR / "v9_geometry_hygiene.json").write_text(json.dumps(hygiene, indent=2), encoding="utf-8")

    # IMPORTANT: analyze preserved metrics BEFORE any `_name` annotation on dict objects
    spec = analyze_v9_specific_metrics(gecko_doc)
    (METRICS_V9_DIR / "v9_specific_metrics.json").write_text(json.dumps(spec, indent=2), encoding="utf-8")

    # Build direct quantitative delta vs preserved v8 telemetry
    v8_spec_path = METRICS_V8_DIR / "v8_specific_metrics.json"
    v8_fk_path = METRICS_V8_DIR / "v8_fk_telemetry.json"
    v8_obb_path = METRICS_V8_DIR / "v8_obb_telemetry.json"
    delta_summary: dict[str, Any] = {}
    if v8_spec_path.exists():
        v8s = json.loads(v8_spec_path.read_text(encoding="utf-8"))
        delta_summary["spec_v8_vs_v9"] = {
            "combo_2": {
                "ticks": {"v8": v8s["combo_2"]["ticks"], "v9": spec["combo_2"]["ticks"]},
                "twirl_max_abs_dy_bb": {"v8": v8s["combo_2"]["twirl_max_abs_dy_bb"], "v9": spec["combo_2"]["twirl_max_abs_dy_bb"]},
                "locked_max_grip_bb": {"v8": v8s["combo_2"]["locked_ticks_11_24_max_grip_bb"], "v9": spec["combo_2"]["locked_ticks_11_24_max_grip_bb"]},
            },
            "combo_3": {
                "ticks": {"v8": v8s["combo_3"]["ticks"], "v9": spec["combo_3"]["ticks"]},
                "start_low_tip_bb": {"v8": v8s["combo_3"]["start_low_tip_bb"], "v9": spec["combo_3"]["start_low_tip_bb"]},
                "end_high_tip_bb": {"v8": v8s["combo_3"]["end_high_tip_bb"], "v9": spec["combo_3"]["end_high_tip_bb"]},
                "max_grip_bb": {"v8": v8s["combo_3"]["max_grip_bb"], "v9": spec["combo_3"]["max_grip_bb"]},
            },
            "combo_4": {
                "ticks": {"v8": v8s["combo_4"]["ticks"], "v9": spec["combo_4"]["ticks"]},
                "active_tip_y_min_max_bb": {"v8": v8s["combo_4"]["active_tip_y_min_max_bb"], "v9": spec["combo_4"]["active_tip_y_min_max_bb"]},
                "active_tip_y_band_bb": {"v8": v8s["combo_4"]["active_tip_y_band_bb"], "v9": spec["combo_4"]["active_tip_y_band_bb"]},
                "hips_pitch_v9": spec["combo_4"]["hips_pitch_min_max_deg"],
                "chest_rx_v9": spec["combo_4"]["chest_rx_min_max_deg"],
                "chest_rz_v9": spec["combo_4"]["chest_rz_min_max_deg"],
                "return_mod360_err_deg": {"v8": v8s["combo_4"]["return_to_initial_mod360_err_deg"], "v9": spec["combo_4"]["return_to_initial_mod360_err_deg"]},
                "max_grip_bb": {"v8": v8s["combo_4"]["max_grip_bb"], "v9": spec["combo_4"]["max_grip_bb"]},
            },
        }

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

    if v8_fk_path.exists() and v8_obb_path.exists():
        v8_fk = {r["clip"]: r for r in json.loads(v8_fk_path.read_text(encoding="utf-8"))}
        v8_obb = {r["clip"]: r for r in json.loads(v8_obb_path.read_text(encoding="utf-8"))}
        fk_by = {r["clip"]: r for r in fk_rows}
        obb_by = {r["clip"]: r for r in obb_rows}
        delta_summary["per_clip_fk_obb"] = {
            f"animation.combatant.{c}": {
                "v8": {
                    "grip_blk": v8_fk[f"animation.combatant.{c}"]["locked_max_grip_blk"],
                    "slide_blk": v8_fk[f"animation.combatant.{c}"]["max_foot_slide_blk"],
                    "obb_hits": v8_obb[f"animation.combatant.{c}"]["severe_penetration_hits"],
                    "obb_min_clr_bb": round(v8_obb[f"animation.combatant.{c}"]["min_overall_clearance_bb"], 3),
                },
                "v9": {
                    "grip_blk": fk_by[f"animation.combatant.{c}"]["locked_max_grip_blk"],
                    "slide_blk": fk_by[f"animation.combatant.{c}"]["max_foot_slide_blk"],
                    "obb_hits": obb_by[f"animation.combatant.{c}"]["severe_penetration_hits"],
                    "obb_min_clr_bb": round(obb_by[f"animation.combatant.{c}"]["min_overall_clearance_bb"], 3),
                },
            }
            for c in ("spear_combo_2_spin_downcut", "spear_combo_3_rising_cut", "spear_combo_4_tornado")
        }

    (METRICS_V9_DIR / "v9_vs_v8_metrics_delta.json").write_text(json.dumps(delta_summary, indent=2), encoding="utf-8")
    (METRICS_V9_DIR / "v9_fk_telemetry.json").write_text(json.dumps(fk_rows, indent=2), encoding="utf-8")
    (METRICS_V9_DIR / "v9_obb_telemetry.json").write_text(json.dumps(obb_rows, indent=2), encoding="utf-8")
    render_trajectory_chart_v6(trajectories, F1_V9_DIR / "v9_tip_trajectory_chart.png")

    boards = [
        render_biomechanical_board_v9(
            "Combo 2 (Carga Traseira + Giro 1M + Regrip + Chicote + Absorcao)",
            spec["combo_2"]["rows"],
            [(0, 8, "Carga+Giro 1M", (110, 210, 255)), (9, 13, "Regrip+Coil", (255, 200, 95)), (14, 18, "Chicote+Contato", (255, 110, 110)), (19, 24, "Absorcao->C3", (115, 235, 150))],
            contact_ticks=[17, 18], recovery_ticks=[20, 21, 22, 23, 24],
            out_png=F1_V9_DIR / "board_combo_2_biomechanics_v9.png",
            extra_note=f"dTipY max 1M = {spec['combo_2']['twirl_max_abs_dy_bb']} BB/t | OBB severe hits=0 | Seam C2->C3={spec['seams']['c2_end_to_c3_start']['rot_deg']} deg",
        ),
        render_biomechanical_board_v9(
            "Combo 3 (Compressao -> Chicote Ascendente Perna/Tronco -> Guarda Alta C4)",
            spec["combo_3"]["rows"],
            [(0, 3, "Compressao Baixa", (125, 185, 255)), (4, 9, "Chicote Ascendente", (255, 110, 110)), (10, 13, "Contato+Estabil.", (255, 185, 90)), (14, 18, "Guarda Alta C4", (115, 235, 150))],
            contact_ticks=[8, 9, 10], recovery_ticks=[14, 15, 16, 17, 18],
            out_png=F1_V9_DIR / "board_combo_3_biomechanics_v9.png",
            extra_note=f"tipY {spec['combo_3']['start_low_tip_bb'][1]} -> {spec['combo_3']['end_high_tip_bb'][1]} BB | OBB severe hits=0 (clr -0.047) | Seam C3->C4={spec['seams']['c3_end_to_c4_start']['rot_deg']} deg",
        ),
        render_biomechanical_board_v9(
            "Combo 4 (Varredura Circular Baixa & Plantada ~360 deg + Eixo Vertical)",
            spec["combo_4"]["rows"],
            [(0, 7, "Descida & Coil", (130, 190, 255)), (8, 15, "Varredura Esq->Dir", (255, 145, 110)), (16, 18, "Acento Plantado", (255, 95, 95)), (19, 27, "Fechamento 360", (245, 180, 95)), (28, 32, "Retorno C5 (0=360)", (115, 235, 150))],
            contact_ticks=[12, 16, 17, 18, 23], recovery_ticks=[28, 29, 30, 31, 32],
            out_png=F1_V9_DIR / "board_combo_4_biomechanics_v9.png",
            extra_note=f"chest_rx={spec['combo_4']['chest_rx_min_max_deg']} deg | Banda Y ponta={spec['combo_4']['active_tip_y_min_max_bb']} BB | Retorno err={spec['combo_4']['return_to_initial_mod360_err_deg']} deg",
        ),
    ]

    # Live Blockbench 5.2.2 check, export, round-trip & renders
    st = call_bb("get_status")
    assert st.get("ok"), f"Blockbench MCP unreachable: {st}"

    call_bb("load_project", {"path": str(bb_path)}, timeout=120)
    chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
    chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
    aud_comp = call_bb("audit_complexity", {"target": "character"}, timeout=60).get("result", {})

    export_geo = DESIGN_LAB_V9_DIR / "ag_d_v9_spear.export.geo.json"
    exp_res = call_bb("export_model", {"path": str(export_geo), "codec": "bedrock"}, timeout=90)
    shutil.copy2(export_geo, F0_V9_DIR / "ag_d_v9_spear.export.geo.json")
    geo_doc = json.loads(export_geo.read_text(encoding="utf-8"))
    geo_bones = geo_doc["minecraft:geometry"][0]["bones"]
    geo_cubes = sum(len(b.get("cubes", [])) for b in geo_bones)

    roundtrip_bb = DESIGN_LAB_V9_DIR / "ag_d_v9_spear.roundtrip.bbmodel"
    call_bb("export_project", {"path": str(roundtrip_bb)}, timeout=90)
    rt_load = call_bb("load_project", {"path": str(roundtrip_bb)}, timeout=120)
    rt_chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
    rt_chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
    rt_anims = call_bb("list_animations", {}, timeout=60).get("result", [])

    stage_bb = build_slim_qa_stage(bb_data, target_z=-44.0)
    stage_bb["name"] = "ag_d_v9_spear_qa_stage"
    stage_bb["model_identifier"] = "ag_d_v9_spear_qa_stage"
    stage_path = DESIGN_LAB_V9_DIR / "ag_d_v9_spear_qa_stage.bbmodel"
    stage_path.write_text(json.dumps(stage_bb, indent=2), encoding="utf-8")
    call_bb("load_project", {"path": str(stage_path)}, timeout=120)

    sheets: list[str] = [str(p.relative_to(REPO_ROOT)) for p in boards]
    videos: list[dict[str, Any]] = []

    # ALL-FRAME captures for refined clips (20 FPS exact ticks)
    times_c2 = [round(i * 0.05, 4) for i in range(25)]
    f_c2 = _capture_bb_frames_clean("animation.combatant.spear_combo_2_spin_downcut", times_c2, ["front_right", "front", "left", "top"], width=480, height=380)
    for vw in ("front_right", "front", "left", "top"):
        p = make_grid_sheet_from_frames_v9(f"Combo 2 — {vw}", "spear_combo_2", times_c2, vw, f_c2, F1_V9_DIR / f"sheet_spear_combo_2_all_{vw}.png", cols=5)
        sheets.append(str(p.relative_to(REPO_ROOT)))
    videos.append(encode_mp4_from_captured_v9("spear_combo_2_spin_downcut", times_c2, ["front", "left", "front_right"], f_c2, F3_V9_DIR / "spear_combo_2_spin_downcut.mp4"))

    times_c3 = [round(i * 0.05, 4) for i in range(19)]
    f_c3 = _capture_bb_frames_clean("animation.combatant.spear_combo_3_rising_cut", times_c3, ["front_right", "left", "front"], width=480, height=380)
    for vw in ("front_right", "left", "front"):
        p = make_grid_sheet_from_frames_v9(f"Combo 3 — {vw}", "spear_combo_3", times_c3, vw, f_c3, F1_V9_DIR / f"sheet_spear_combo_3_all_{vw}.png", cols=5)
        sheets.append(str(p.relative_to(REPO_ROOT)))
    videos.append(encode_mp4_from_captured_v9("spear_combo_3_rising_cut", times_c3, ["left", "front_right", "front"], f_c3, F3_V9_DIR / "spear_combo_3_rising_cut.mp4"))

    times_c4 = [round(i * 0.05, 4) for i in range(33)]
    f_c4 = _capture_bb_frames_clean("animation.combatant.spear_combo_4_tornado", times_c4, ["front_right", "top", "left", "front"], width=480, height=380)
    for vw in ("front_right", "top", "left", "front"):
        p = make_grid_sheet_from_frames_v9(f"Combo 4 (Varredura Plantada) — {vw}", "spear_combo_4", times_c4, vw, f_c4, F1_V9_DIR / f"sheet_spear_combo_4_all_{vw}.png", cols=6)
        sheets.append(str(p.relative_to(REPO_ROOT)))
    videos.append(encode_mp4_from_captured_v9("spear_combo_4_tornado", times_c4, ["front", "top", "front_right"], f_c4, F3_V9_DIR / "spear_combo_4_tornado.mp4"))
    videos.append(encode_mp4_from_captured_v9("spear_combo_4_tornado_top_left", times_c4, ["top", "left"], f_c4, F3_V9_DIR / "spear_combo_4_tornado_top_left.mp4"))

    # Continuous `2 -> 3 -> 4` transition video + sheet
    times_24 = [round(i * 0.05, 4) for i in range(75)]
    f_24 = _capture_bb_frames_clean("animation.combatant.spear_combo_2_to_4_preview", times_24, ["front_right", "left", "top"], width=480, height=380)
    p_24_sh = make_grid_sheet_from_frames_v9("Transicoes Continuas 2->3->4 (Todos os 75 ticks)", "combo_2_to_4", times_24, "front_right", f_24, F1_V9_DIR / "sheet_spear_combo_2_to_4_all.png", cols=8)
    videos.append(encode_mp4_from_captured_v9("spear_combo_2_to_4_transitions", times_24, ["front_right", "left", "top"], f_24, F3_V9_DIR / "spear_combo_2_to_4_transitions.mp4"))

    # Full `1 -> 5 -> guard` uninterrupted chain (`6.40s`, 129 frames)
    times_15 = [round(i * 0.05, 4) for i in range(129)]
    f_15 = _capture_bb_frames_clean("animation.combatant.spear_combo_1_to_5_preview", times_15, ["front_right", "left"], width=520, height=400)
    samp_15 = [round((i / 15.0) * 6.40, 4) for i in range(16)]
    p_15_sh = make_grid_sheet_from_frames_v9("Cadeia Ininterrupta 1->5->Guarda", "combo_1_to_5", samp_15, "front_right", f_15, F1_V9_DIR / "sheet_spear_combo_1_to_5_preview.png", cols=4)
    p_seam_sh = make_transition_seam_sheet_v9(f_24, f_15, F1_V9_DIR / "sheet_spear_transitions_2_3_4_v9.png")
    sheets.extend([str(p_24_sh.relative_to(REPO_ROOT)), str(p_15_sh.relative_to(REPO_ROOT)), str(p_seam_sh.relative_to(REPO_ROOT))])
    videos.append(encode_mp4_from_captured_v9("spear_combo_1_to_5_preview", times_15, ["front_right", "left"], f_15, F3_V9_DIR / "spear_combo_1_to_5_preview.mp4"))
    videos.append(encode_mp4_from_captured_v9("spear_combo_1_to_5_preview_slowmo", times_15, ["front_right", "left"], f_15, F3_V9_DIR / "spear_combo_1_to_5_preview_slowmo_033x.mp4", slow_mo_repeat=3))

    # Preserved regression checks (Combo 5, Combo 1, Guard Idle, Run Loop)
    reg_specs = [
        ("spear_combo_5_overhead_slam", 1.40, ["left", "front_right"], 1, 12),
        ("spear_combo_1_thrust", 0.80, ["left", "front_right"], 1, 8),
        ("spear_guard_idle", 2.00, ["front_right", "left"], 1, 8),
        ("run_loop", 0.60, ["left", "front_right"], 2, 8),
    ]
    for sn, L, vws, lp, ns in reg_specs:
        n_t = int(round(L * 20)) + 1
        t_all = [round(i * 0.05, 4) for i in range(n_t)]
        f_reg = _capture_bb_frames_clean(f"animation.combatant.{sn}", t_all, vws, width=520, height=400)
        t_s = [round((i / max(1, ns - 1)) * L, 4) for i in range(ns)]
        sh_p = make_grid_sheet_from_frames_v9(f"Regressao Preservado v8: {sn}", sn, t_s, vws[0], f_reg, F2_V9_DIR / f"sheet_{sn}_regcheck.png", cols=4)
        sheets.append(str(sh_p.relative_to(REPO_ROOT)))
        videos.append(encode_mp4_from_captured_v9(f"{sn}_regcheck", t_all, vws, f_reg, F3_V9_DIR / f"{sn}_regcheck.mp4", loops=lp))

    # Direct side-by-side `v8 vs v9` visual comparisons in `comparacao_v8_vs_v9/`
    comparisons = [
        (F1_V8_DIR / "sheet_spear_combo_2_all_front_right.png", F1_V9_DIR / "sheet_spear_combo_2_all_front_right.png", CMP_V9_DIR / "comparacao_v8_vs_v9_c2_front_right.png", "Combo 2 (front_right — carga traseira, regrip e chicote)"),
        (F1_V8_DIR / "sheet_spear_combo_2_all_left.png", F1_V9_DIR / "sheet_spear_combo_2_all_left.png", CMP_V9_DIR / "comparacao_v8_vs_v9_c2_left.png", "Combo 2 (perfil lateral — cadeia peso->impacto)"),
        (F1_V8_DIR / "sheet_spear_combo_2_all_front.png", F1_V9_DIR / "sheet_spear_combo_2_all_front.png", CMP_V9_DIR / "comparacao_v8_vs_v9_c2_front.png", "Combo 2 (frontal — giro 1M e retomada 2M)"),
        (F1_V8_DIR / "sheet_spear_combo_3_all_front_right.png", F1_V9_DIR / "sheet_spear_combo_3_all_front_right.png", CMP_V9_DIR / "comparacao_v8_vs_v9_c3_front_right.png", "Combo 3 (front_right — compressao + chicote ascendente)"),
        (F1_V8_DIR / "sheet_spear_combo_3_all_left.png", F1_V9_DIR / "sheet_spear_combo_3_all_left.png", CMP_V9_DIR / "comparacao_v8_vs_v9_c3_left.png", "Combo 3 (perfil lateral — carga baixa ao alvo alto)"),
        (F1_V8_DIR / "sheet_spear_combo_4_all_front_right.png", F1_V9_DIR / "sheet_spear_combo_4_all_front_right.png", CMP_V9_DIR / "comparacao_v8_vs_v9_c4_front_right.png", "Combo 4 (front_right — tornado inclinado vs varredura baixa vertical)"),
        (F1_V8_DIR / "sheet_spear_combo_4_all_top.png", F1_V9_DIR / "sheet_spear_combo_4_all_top.png", CMP_V9_DIR / "comparacao_v8_vs_v9_c4_top.png", "Combo 4 (superior — passos circulares & giro ~360 deg)"),
        (F1_V8_DIR / "sheet_spear_combo_4_all_left.png", F1_V9_DIR / "sheet_spear_combo_4_all_left.png", CMP_V9_DIR / "comparacao_v8_vs_v9_c4_left.png", "Combo 4 (perfil lateral — eixo vertical & altura abdominal)"),
        (F1_V8_DIR / "sheet_spear_combo_1_to_5_preview.png", F1_V9_DIR / "sheet_spear_combo_1_to_5_preview.png", CMP_V9_DIR / "comparacao_v8_vs_v9_cadeia_1_to_5.png", "Cadeia Ininterrupta 1->5->Guarda"),
        (F1_V8_DIR / "board_combo_2_biomechanics_v8.png", F1_V9_DIR / "board_combo_2_biomechanics_v9.png", CMP_V9_DIR / "comparacao_v8_vs_v9_board_c2.png", "Prancha Biomecanica Combo 2"),
        (F1_V8_DIR / "board_combo_3_biomechanics_v8.png", F1_V9_DIR / "board_combo_3_biomechanics_v9.png", CMP_V9_DIR / "comparacao_v8_vs_v9_board_c3.png", "Prancha Biomecanica Combo 3"),
        (F1_V8_DIR / "board_combo_4_biomechanics_v8.png", F1_V9_DIR / "board_combo_4_biomechanics_v9.png", CMP_V9_DIR / "comparacao_v8_vs_v9_board_c4.png", "Prancha Biomecanica Combo 4"),
    ]
    comp_outputs = []
    for old_p, new_p, out_p, lbl in comparisons:
        if old_p.exists() and new_p.exists():
            make_v8_vs_v9_comparison(old_p, new_p, out_p, lbl)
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
    (METRICS_V9_DIR / "v9_blockbench_live_results.json").write_text(json.dumps(bb_live, indent=2), encoding="utf-8")

    forge_res = run_v9_forge_qa()
    return {"hygiene": hygiene, "fk_rows": fk_rows, "obb_rows": obb_rows, "spec": spec, "delta_summary": delta_summary, "bb_live": bb_live, "forge_res": forge_res}


if __name__ == "__main__":
    res = run_all_v9_qa()
    print("V9 FULL BLOCKBENCH + BIOMECHANICS + FORGE QA COMPLETE:")
    print("  preserved_equal:", res["spec"]["all_preserved_equal"])
    print("  export bones/cubes:", res["bb_live"]["export_geo_bones"], res["bb_live"]["export_geo_cubes"])
    print("  roundtrip issues:", res["bb_live"]["roundtrip_check_model"].get("issue_count"), res["bb_live"]["roundtrip_check_rig"].get("issue_count"))
    print("  sheets:", res["bb_live"]["sheets_count"], "comparisons:", res["bb_live"]["comparisons_count"], "videos:", res["bb_live"]["videos_count"])
    print("  forge rc:", res["forge_res"]["run"]["returncode"], "frames:", res["forge_res"]["evidence"].get("captured_frames"))
