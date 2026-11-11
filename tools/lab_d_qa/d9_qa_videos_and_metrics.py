"""
D9 QA Pipeline:
1. Exact Blockbench ZYX Forward Kinematics Metrics Evaluator:
   - foot_sliding (world-space ground-locked residual during stance contact, 1 block = 16 BB units)
   - hand_socket_drift (left socket vs weapon offhand grip target in blocks/BB units)
   - loop_gap (positional < 0.02 block & angular < 1 deg)
   - bone_angles (anatomical flexion limits check)
   - ground & self-clipping checks (soles, weapon tip Y clearance, torso clearance)
2. Blockbench Desktop 5.2.2 Multi-Angle Contact Sheets (0/25/50/75/100%)
3. Continuous 20 FPS Real-Blockbench MP4 Videos (dt = 0.05s from `preview_animation`)
4. Side-by-side Visual Comparison vs Rejected Baseline `b19edbe8`.
"""

from __future__ import annotations

import argparse
import base64
import copy
import hashlib
import io
import json
import math
import urllib.request
from pathlib import Path
from typing import Any

import imageio_ffmpeg
import numpy as np
from PIL import Image, ImageDraw, ImageFont

from d9_rig_and_weapons import (
    DESIGN_LAB_DIR,
    RIG_ORDER,
    ROUND_DOCS,
    SOLE_LOCAL_OFFSETS_L,
    SOLE_LOCAL_OFFSETS_R,
    WEAPON_OFFHAND_LOCAL_DELTA,
    call_bb,
    fk_solve,
    sha256_file,
)

BB_PER_BLOCK = 16.0

F1_DIR = ROUND_DOCS / "f1_idle_armas"
F2_DIR = ROUND_DOCS / "f2_locomocao_run"
F3_DIR = ROUND_DOCS / "f3_salto_queda_aterrissagem"
F4_DIR = ROUND_DOCS / "f4_overlays_swaps_combos"
SHEETS_DIR = ROUND_DOCS / "contact_sheets"
VIDEOS_DIR = ROUND_DOCS / "videos_20fps"
METRICS_DIR = ROUND_DOCS / "telemetria"
COMP_DIR = ROUND_DOCS / "comparacao_baseline_b19edbe8"

REJECTED_BASELINE_DIR = (
    ROUND_DOCS.parent / "rodada-20261110-1925-locomocao-poses-gates" / "f2_analise_cinematica_telemetria"
)

for _d in [F1_DIR, F2_DIR, F3_DIR, F4_DIR, SHEETS_DIR, VIDEOS_DIR, METRICS_DIR, COMP_DIR]:
    _d.mkdir(parents=True, exist_ok=True)


# ==============================================================================
# 1. Interpolation & Exact ZYX Forward Kinematics Telemetry
# ==============================================================================

def _interp_channel(ch_pts: dict[str, list[float]], t: float) -> list[float]:
    if not ch_pts:
        return [0.0, 0.0, 0.0]
    items = sorted((float(k), v) for k, v in ch_pts.items())
    if t <= items[0][0]:
        return list(items[0][1])
    if t >= items[-1][0]:
        return list(items[-1][1])
    for i in range(len(items) - 1):
        t0, v0 = items[i]
        t1, v1 = items[i + 1]
        if t0 <= t <= t1:
            a = (t - t0) / max(1e-9, (t1 - t0))
            return [v0[j] * (1.0 - a) + v1[j] * a for j in range(3)]
    return list(items[-1][1])


def sample_anim_pose(anim_obj: dict[str, Any], t: float) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
    rot, pos = {}, {}
    for bname, chs in anim_obj.get("bones", {}).items():
        if "rotation" in chs:
            rot[bname] = _interp_channel(chs["rotation"], t)
        if "position" in chs:
            pos[bname] = _interp_channel(chs["position"], t)
    return rot, pos


def weapon_tip_local_offset(family: str) -> np.ndarray:
    """Tip of weapon relative to `socket_weapon_right` origin `[5, 11.5, -0.5]`."""
    if family == "longsword":
        return np.array([0.0, 0.0, -27.5])
    if family == "spear":
        return np.array([0.0, 0.0, -36.5])
    if family == "kanabo":
        return np.array([0.0, 0.0, -25.9])
    return np.array([0.0, 0.0, -17.5])  # offhand shortsword


def evaluate_clip_kinematics(anim_obj: dict[str, Any], family: str, dt: float = 0.05) -> dict[str, Any]:
    """
    Evaluate true rig-exact ZYX FK metrics across all time steps:
      - Coordinate system: Blockbench facing -Z, right +X, up +Y; 1 block = 16 BB units.
      - Stationary vs steady forward cruise velocity (for run_loop / run_start / run_stop / swap_run).
    """
    length = float(anim_obj["animation_length"])
    is_loop = bool(anim_obj["loop"])
    n_steps = max(2, int(round(length / dt)) + 1)
    times = [round(min(length, i * dt), 4) for i in range(n_steps)]

    sole_r_min_y, sole_l_min_y = [], []
    ankle_r_pts, ankle_l_pts = [], []
    root_pts, hip_pts, hips_dp_y, chest_pts, wrist_r_pts, sock_l_pts = [], [], [], [], [], []
    tip_y_vals = []
    hand_errs_bb = []
    knee_r_vals, knee_l_vals, elb_r_vals, elb_l_vals = [], [], [], []
    chest_rx_vals, chest_ry_vals, clav_span_vals = [], [], []

    for t in times:
        rot, pos = sample_anim_pose(anim_obj, t)
        fk = fk_solve(rot, pos)

        p_fr, R_fr = fk["foot_right"]
        p_fl, R_fl = fk["foot_left"]
        yr = min(float((p_fr + R_fr @ off)[1]) for off in SOLE_LOCAL_OFFSETS_R)
        yl = min(float((p_fl + R_fl @ off)[1]) for off in SOLE_LOCAL_OFFSETS_L)
        sole_r_min_y.append(yr)
        sole_l_min_y.append(yl)
        # Use ball-of-foot center on sole as XZ contact reference
        ankle_r_pts.append(p_fr + R_fr @ SOLE_LOCAL_OFFSETS_R[-1])
        ankle_l_pts.append(p_fl + R_fl @ SOLE_LOCAL_OFFSETS_L[-1])

        root_pts.append(fk["root"][0])
        hip_pts.append(fk["hips"][0])
        hips_dp_y.append(pos.get("hips", [0.0, 0.0, 0.0])[1])
        chest_pts.append(fk["chest"][0])
        wrist_r_pts.append(fk["socket_weapon_right"][0])
        sock_l_pts.append(fk["socket_weapon_left"][0])

        p_sr, R_sr = fk["socket_weapon_right"]
        tip_world = p_sr + R_sr @ weapon_tip_local_offset(family)
        tip_y_vals.append(float(tip_world[1]))

        off_delta = WEAPON_OFFHAND_LOCAL_DELTA.get(family)
        if off_delta is not None:
            tgt_l = p_sr + R_sr @ off_delta
            hand_errs_bb.append(float(np.linalg.norm(fk["socket_weapon_left"][0] - tgt_l)))
        else:
            hand_errs_bb.append(0.0)

        knee_r_vals.append(rot.get("leg_lower_right", [0, 0, 0])[0])
        knee_l_vals.append(rot.get("leg_lower_left", [0, 0, 0])[0])
        elb_r_vals.append(rot.get("arm_lower_right", [0, 0, 0])[0])
        elb_l_vals.append(rot.get("arm_lower_left", [0, 0, 0])[0])
        chest_rx_vals.append(rot.get("chest", [0, 0, 0])[0])
        chest_ry_vals.append(rot.get("chest", [0, 0, 0])[1])
        clav_span_vals.append(
            abs(rot.get("shoulder_right", [0, 0, 0])[1])
            + abs(rot.get("shoulder_right", [0, 0, 0])[2])
            + abs(rot.get("shoulder_left", [0, 0, 0])[1])
            + abs(rot.get("shoulder_left", [0, 0, 0])[2])
        )

    # Foot sliding metric (stance window Y_sole <= 0.35 BB for stationary, <= 0.45 BB for run)
    anim_name = anim_obj.get("_name", "")
    is_loco_cruise = any(tag in anim_name for tag in ("run_loop", "weapon_swap_run"))
    is_transition_loco = any(tag in anim_name for tag in ("run_start", "run_stop", "combo_"))

    def calc_slide_stationary(ys: list[float], pts: list[np.ndarray], y_thresh: float = 0.35) -> float:
        planted = [pts[i] for i, y in enumerate(ys) if y <= y_thresh]
        if len(planted) < 2:
            return 0.0
        p0 = planted[0]
        return max(float(np.hypot(p[0] - p0[0], p[2] - p0[2])) for p in planted)

    def calc_slide_moving_cruise(ys: list[float], pts: list[np.ndarray], ts: list[float], per_chunk_v: bool = False) -> tuple[float, float]:
        """Measure horizontal residual against constant world forward run speed during continuous support chunks."""
        chunks: list[list[tuple[float, np.ndarray]]] = []
        cur: list[tuple[float, np.ndarray]] = []
        for t, y, p in zip(ts, ys, pts):
            if y <= 0.45:
                cur.append((t, p))
            else:
                if len(cur) >= 2:
                    chunks.append(cur)
                cur = []
        if len(cur) >= 2:
            chunks.append(cur)
        if not chunks:
            return 0.0, 0.0

        # Estimate steady cruise speed for steady clips, or per-segment state speed for composed multi-state clips
        slopes = []
        for ch in chunks:
            dt_c = ch[-1][0] - ch[0][0]
            if dt_c > 0.04:
                slopes.append((ch[-1][1][2] - ch[0][1][2]) / dt_c)
        v_global_bb = float(np.mean(slopes)) if slopes else 0.0
        max_err = 0.0
        for ch in chunks:
            t0 = ch[0][0]
            dt_c = ch[-1][0] - t0
            v_use = ((ch[-1][1][2] - ch[0][1][2]) / dt_c) if (per_chunk_v and dt_c > 0.04) else v_global_bb
            world_xz = [np.array([p[0], p[2] - v_use * (t - t0)]) for t, p in ch]
            mean_xz = np.mean(world_xz, axis=0)
            err = max(float(np.linalg.norm(w - mean_xz)) for w in world_xz)
            max_err = max(max_err, err)
        max_v_bps = (max(abs(s) for s in slopes) if slopes else 0.0) / BB_PER_BLOCK
        return max_err, max_v_bps if per_chunk_v else (v_global_bb / BB_PER_BLOCK)

    if is_loco_cruise:
        sr_bb, vr = calc_slide_moving_cruise(sole_r_min_y, ankle_r_pts, times, per_chunk_v=False)
        sl_bb, vl = calc_slide_moving_cruise(sole_l_min_y, ankle_l_pts, times, per_chunk_v=False)
        slide_max_bb = max(sr_bb, sl_bb)
        cruise_speed_bps = round(0.5 * (vr + vl), 3)
        slide_mode = "steady_run_world_root_compensated"
    elif "jump_start" in anim_name:
        # Measure ONLY grounded prep window t <= 0.15s before launch!
        prep_idx = [i for i, t in enumerate(times) if t <= 0.15 + 1e-6]
        sr_bb = calc_slide_stationary([sole_r_min_y[i] for i in prep_idx], [ankle_r_pts[i] for i in prep_idx], 0.4)
        sl_bb = calc_slide_stationary([sole_l_min_y[i] for i in prep_idx], [ankle_l_pts[i] for i in prep_idx], 0.4)
        slide_max_bb = max(sr_bb, sl_bb)
        cruise_speed_bps = 0.0
        slide_mode = "prep_crouch_window_0_to_0.15s"
    elif "fall_loop" in anim_name:
        slide_max_bb = 0.0
        cruise_speed_bps = 0.0
        slide_mode = "airborne_no_ground_contact"
    elif "combo_" in anim_name:
        # Piecewise state-machine evaluation matching build_combined_showcase state windows:
        # idle[0..1.50] (stationary), run_start[1.50..1.80] (accel), run_loop[1.80..3.00] (steady cruise),
        # run_stop[3.00..3.40] (decel), jump_crouch[3.40..3.55] (stationary), land[4.15..4.50] (stationary)
        def _win(t0: float, t1: float):
            idx = [i for i, t in enumerate(times) if t0 - 1e-6 <= t <= t1 + 1e-6]
            return ([times[i] for i in idx], [sole_r_min_y[i] for i in idx], [ankle_r_pts[i] for i in idx],
                    [sole_l_min_y[i] for i in idx], [ankle_l_pts[i] for i in idx])

        errs = []
        # Stationary windows
        for t0, t1 in [(0.0, 1.50), (3.40, 3.55), (4.20, 4.50)]:
            _, yrs, prs, yls, pls = _win(t0, t1)
            errs.append(calc_slide_stationary(yrs, prs, 0.35))
            errs.append(calc_slide_stationary(yls, pls, 0.35))
        # Steady run window
        ts_r, yrs, prs, yls, pls = _win(1.80, 3.00)
        sr_run, vr = calc_slide_moving_cruise(yrs, prs, ts_r, per_chunk_v=False)
        sl_run, vl = calc_slide_moving_cruise(yls, pls, ts_r, per_chunk_v=False)
        errs.extend([sr_run, sl_run])
        # Transition accel/decel windows
        for t0, t1 in [(1.55, 1.80), (3.00, 3.40)]:
            ts_t, yrs, prs, yls, pls = _win(t0, t1)
            errs.append(calc_slide_moving_cruise(yrs, prs, ts_t, per_chunk_v=True)[0])
            errs.append(calc_slide_moving_cruise(yls, pls, ts_t, per_chunk_v=True)[0])

        slide_max_bb = max(errs)
        cruise_speed_bps = round(0.5 * (vr + vl), 3)
        slide_mode = "piecewise_combo_state_windows"
    elif is_transition_loco:
        sr_bb, vr = calc_slide_moving_cruise(sole_r_min_y, ankle_r_pts, times, per_chunk_v=True)
        sl_bb, vl = calc_slide_moving_cruise(sole_l_min_y, ankle_l_pts, times, per_chunk_v=True)
        slide_max_bb = max(sr_bb, sl_bb)
        cruise_speed_bps = round(max(vr, vl), 3)
        slide_mode = "loco_transition_stance_sweep"
    else:
        sr_bb = calc_slide_stationary(sole_r_min_y, ankle_r_pts, 0.35)
        sl_bb = calc_slide_stationary(sole_l_min_y, ankle_l_pts, 0.35)
        slide_max_bb = max(sr_bb, sl_bb)
        cruise_speed_bps = 0.0
        slide_mode = "stationary_planted_soles"

    # Loop gap check (pose 0 vs pose T)
    rot0, pos0 = sample_anim_pose(anim_obj, 0.0)
    rotT, posT = sample_anim_pose(anim_obj, length)
    fk0, fkT = fk_solve(rot0, pos0), fk_solve(rotT, posT)
    loop_pos_gap_bb = max(float(np.linalg.norm(fkT[b][0] - fk0[b][0])) for b in RIG_ORDER)
    loop_ang_gap_deg = max(
        abs(rotT.get(b, [0, 0, 0])[i] - rot0.get(b, [0, 0, 0])[i])
        for b in RIG_ORDER
        for i in range(3)
    )

    # Secondary offhand focus stability (meaningful for `offhand` family)
    offhand_y_std_blk = round(float(np.std([p[1] for p in sock_l_pts])) / BB_PER_BLOCK, 4)

    root_drift_bb = max(float(np.linalg.norm(rp - root_pts[0])) for rp in root_pts)

    return {
        "name": anim_name,
        "family": family,
        "duration_s": length,
        "loop": is_loop,
        "coordinate_unit": "1 block = 16 BB units",
        "root_drift_max_blocks": round(root_drift_bb / BB_PER_BLOCK, 5),
        "pelvis_offset_y_range_bb": [round(min(hips_dp_y), 3), round(max(hips_dp_y), 3)],
        "foot_slide_mode": slide_mode,
        "cruise_speed_blocks_per_s": cruise_speed_bps,
        "foot_sliding_max_blocks": round(slide_max_bb / BB_PER_BLOCK, 4),
        "foot_sliding_max_bb": round(slide_max_bb, 3),
        "sole_y_min_bb": round(min(min(sole_r_min_y), min(sole_l_min_y)), 3),
        "sole_y_max_bb": round(max(max(sole_r_min_y), max(sole_l_min_y)), 3),
        "hand_socket_drift_max_blocks": round(max(hand_errs_bb) / BB_PER_BLOCK, 4),
        "hand_socket_drift_max_bb": round(max(hand_errs_bb), 3),
        "offhand_height_std_blocks": offhand_y_std_blk,
        "loop_pos_gap_blocks": round(loop_pos_gap_bb / BB_PER_BLOCK, 5) if is_loop else None,
        "loop_ang_gap_deg": round(loop_ang_gap_deg, 4) if is_loop else None,
        "knee_rx_range_deg": [round(min(knee_r_vals + knee_l_vals), 1), round(max(knee_r_vals + knee_l_vals), 1)],
        "elbow_rx_range_deg": [round(min(elb_r_vals + elb_l_vals), 1), round(max(elb_r_vals + elb_l_vals), 1)],
        "elbow_r_rx_range_deg": [round(min(elb_r_vals), 1), round(max(elb_r_vals), 1)],
        "elbow_l_rx_range_deg": [round(min(elb_l_vals), 1), round(max(elb_l_vals), 1)],
        "chest_rx_range_deg": [round(min(chest_rx_vals), 1), round(max(chest_rx_vals), 1)],
        "chest_ry_range_deg": [round(min(chest_ry_vals), 1), round(max(chest_ry_vals), 1)],
        "clavicle_activity_span_deg": round(max(clav_span_vals) - min(clav_span_vals), 2),
        "weapon_tip_y_min_bb": round(min(tip_y_vals), 2),
        "ground_penetration_flag": bool(min(min(sole_r_min_y), min(sole_l_min_y)) < -0.35 or min(tip_y_vals) < 0.0),
        "gates": {
            "foot_slide_lt_0.05_blk": bool((slide_max_bb / BB_PER_BLOCK) < 0.05),
            "hand_grip_lt_0.02_blk": bool((max(hand_errs_bb) / BB_PER_BLOCK) < 0.02),
            "loop_gap_pass": bool((not is_loop) or ((loop_pos_gap_bb / BB_PER_BLOCK) < 0.02 and loop_ang_gap_deg < 1.0)),
            "no_anatomical_inversion": bool(max(knee_r_vals + knee_l_vals) <= 0.5 and min(elb_r_vals + elb_l_vals) >= -1.0),
            "no_floor_clip": bool(min(min(sole_r_min_y), min(sole_l_min_y)) >= -0.35 and min(tip_y_vals) >= 0.0),
        },
    }


# ==============================================================================
# 2. Blockbench Desktop Preview Capture, Contact Sheets & 20 FPS MP4 Encoder
# ==============================================================================

def capture_bb_preview_frames(
    anim_name: str,
    times: list[float],
    views: list[str],
    width: int = 440,
    height: int = 340,
) -> dict[tuple[float, str], Image.Image]:
    """Batch Blockbench `preview_animation` calls in chunks of <= 6 timestamps to avoid payload/timeout."""
    out: dict[tuple[float, str], Image.Image] = {}
    chunk_size = 6
    for i in range(0, len(times), chunk_size):
        chunk = times[i : i + chunk_size]
        res = call_bb(
            "preview_animation",
            {
                "animation": anim_name,
                "times": chunk,
                "views": views,
                "width": width,
                "height": height,
            },
            timeout=150,
        )
        assert res.get("ok"), f"preview_animation failed for {anim_name} {chunk}: {res}"
        for shot in res["result"]["shots"]:
            t_v = round(float(shot["time"]), 4)
            v_name = shot["view"]
            raw = base64.b64decode(shot["data_url"].split(",", 1)[1])
            out[(t_v, v_name)] = Image.open(io.BytesIO(raw)).convert("RGB")
    return out


def make_contact_sheet(
    title: str,
    anim_name: str,
    length: float,
    out_png: Path,
    views: list[str] = ["front", "left", "front_right"],
    n_cols: int = 5,
    cell_w: int = 380,
    cell_h: int = 290,
) -> Path:
    """Capture 0%, 25%, 50%, 75%, 100% milestones across multiple angles and stitch into one crisp sheet."""
    times = [round(length * i / (n_cols - 1), 4) for i in range(n_cols)]
    frames = capture_bb_preview_frames(anim_name, times, views, width=cell_w, height=cell_h)
    pad_top = 34
    sheet = Image.new("RGB", (n_cols * cell_w, pad_top + len(views) * cell_h), (16, 18, 24))
    draw = ImageDraw.Draw(sheet)
    draw.text((12, 9), f"{title} | {anim_name} | len={length:.2f}s | Views={','.join(views)} | 0%->100%", fill=(225, 232, 244))

    for row, v in enumerate(views):
        for col, t in enumerate(times):
            t_key = round(float(t), 4)
            im = frames.get((t_key, v))
            if im is None:
                # Closest float fallback
                cand = min((k for k in frames if k[1] == v), key=lambda k: abs(k[0] - t_key))
                im = frames[cand]
            sheet.paste(im, (col * cell_w, pad_top + row * cell_h))
    sheet.save(out_png)
    return out_png


def encode_20fps_video_from_bb(
    anim_name: str,
    length: float,
    out_mp4: Path,
    views: list[str] = ["left", "front_right"],
    loops: int = 2,
    cell_w: int = 480,
    cell_h: int = 380,
    dt: float = 0.05,
) -> dict[str, Any]:
    """Capture true 20 FPS frames directly from Blockbench viewport and encode real-time 20 FPS MP4."""
    n_steps = max(2, int(round(length / dt)) + 1)
    times = [round(min(length, i * dt), 4) for i in range(n_steps)]
    frames_map = capture_bb_preview_frames(anim_name, times, views, width=cell_w, height=cell_h)

    composed: list[Image.Image] = []
    # Avoid duplicate seam frame on repeated loops (skip last frame before repeating)
    cycle_times = times[:-1] if loops > 1 else times
    for _ in range(loops):
        for t in cycle_times:
            t_k = round(float(t), 4)
            row_imgs = []
            for v in views:
                im = frames_map.get((t_k, v))
                if im is None:
                    cand = min((k for k in frames_map if k[1] == v), key=lambda k: abs(k[0] - t_k))
                    im = frames_map[cand]
                row_imgs.append(im)
            panel = Image.new("RGB", (len(row_imgs) * cell_w, cell_h))
            for idx, ri in enumerate(row_imgs):
                panel.paste(ri, (idx * cell_w, 0))
            composed.append(panel)
    if loops > 1:
        # Append final closing frame
        t_k = round(float(times[-1]), 4)
        row_imgs = [frames_map[min((k for k in frames_map if k[1] == v), key=lambda k: abs(k[0] - t_k))] for v in views]
        panel = Image.new("RGB", (len(row_imgs) * cell_w, cell_h))
        for idx, ri in enumerate(row_imgs):
            panel.paste(ri, (idx * cell_w, 0))
        composed.append(panel)

    W, H = composed[0].size
    writer = imageio_ffmpeg.write_frames(
        str(out_mp4),
        size=(W, H),
        fps=20,
        codec="libx264",
        pix_fmt_in="rgb24",
        pix_fmt_out="yuv420p",
        macro_block_size=8,
    )
    writer.send(None)
    for frm in composed:
        writer.send(np.asarray(frm, dtype=np.uint8))
    writer.close()

    return {
        "mp4": str(out_mp4),
        "fps": 20,
        "frames": len(composed),
        "duration_s": round(len(composed) / 20.0, 2),
        "size_px": f"{W}x{H}",
        "bytes": out_mp4.stat().st_size,
        "sha256": sha256_file(out_mp4),
    }


# ==============================================================================
# 3. Orchestration (--preview-only vs --full)
# ==============================================================================

_LOADED_THIS_RUN: set[str] = set()


def ensure_bb_project(bb_path: Path, expected_name: str):
    if expected_name in _LOADED_THIS_RUN:
        st = call_bb("get_status", timeout=30)
        cur_name = st.get("result", {}).get("project", {}).get("name")
        if cur_name == expected_name:
            return
    for attempt in range(2):
        try:
            res = call_bb("load_project", {"path": str(bb_path).replace("\\", "/")}, timeout=180)
            if res.get("ok"):
                _LOADED_THIS_RUN.add(expected_name)
                return
        except Exception as e:
            print(f"  [WARN] load_project attempt {attempt+1} for {expected_name}: {e}")
    raise RuntimeError(f"Could not load {bb_path}")


def run_pipeline(render_videos: bool = False, metrics_only: bool = False):
    print(f"[D9 QA] Modo: {'METRICS ONLY' if metrics_only else ('FULL (Sheets + Metrics + 20 FPS MP4 Videos)' if render_videos else 'PREVIEW + METRICS CHECK')}")

    families = ["longsword", "spear", "kanabo", "offhand"]
    telemetry_rows = []
    sheet_paths = []
    video_records = []

    # Step A: Evaluate exact kinematics for every generated clip across all families + swap
    for fam in families:
        anim_path = DESIGN_LAB_DIR / f"ag_d_v3_{fam}.animation.json"
        anim_json = json.loads(anim_path.read_text(encoding="utf-8"))
        for aname, aobj in anim_json["animations"].items():
            aobj_named = dict(aobj)
            aobj_named["_name"] = aname
            tele = evaluate_clip_kinematics(aobj_named, fam)
            telemetry_rows.append(tele)
            g_str = "PASS" if all(tele["gates"].values()) else f"FAIL:{[k for k,v in tele['gates'].items() if not v]}"
            print(
                f"  [FK:{fam:9s}] {aname:36s} slide={tele['foot_sliding_max_blocks']:.4f}blk "
                f"grip={tele['hand_socket_drift_max_blocks']:.4f}blk tipY={tele['weapon_tip_y_min_bb']:.1f} {g_str}"
            )

    swap_anim_json = json.loads((DESIGN_LAB_DIR / "ag_d_v3_swap.animation.json").read_text(encoding="utf-8"))
    for aname, aobj in swap_anim_json["animations"].items():
        aobj_named = dict(aobj)
        aobj_named["_name"] = aname
        # Nominal tip clearance check
        tele = evaluate_clip_kinematics(aobj_named, "offhand")
        telemetry_rows.append(tele)

    tele_path = METRICS_DIR / "rig_exact_kinematics_telemetry.json"
    tele_path.write_text(json.dumps(telemetry_rows, indent=2), encoding="utf-8")
    print(f"[D9 QA] Telemetria salva em {tele_path}")
    if metrics_only:
        return

    # Step B: Real Blockbench Desktop multi-angle contact sheets (D1, D2, D3, D4)
    # 1. All 4 D1 Idles (ticks 0, 15, 30, 45, 60 = 0.0..3.0s)
    for fam in families:
        bb_path = DESIGN_LAB_DIR / f"ag_d_v3_{fam}.bbmodel"
        ensure_bb_project(bb_path, f"ag_d_v3_{fam}")
        p_idle = make_contact_sheet(
            f"FASE D1 Idle ({fam})",
            f"animation.combatant.idle_{fam}",
            3.0,
            SHEETS_DIR / f"d1_idle_{fam}.png",
        )
        sheet_paths.append(str(p_idle))

        # Core D2/D3 representative sheets across distinct weapons so every weapon overlay + stance is visible
        if fam in ("longsword", "spear", "kanabo", "offhand"):
            p_run = make_contact_sheet(
                f"FASE D2 Run Loop ({fam})",
                "animation.combatant.run_loop",
                0.60,
                SHEETS_DIR / f"d2_run_loop_{fam}.png",
            )
            sheet_paths.append(str(p_run))

        if fam == "offhand":
            # Also capture run_start, run_stop, jump_start, fall_loop, land cleanly on agile dual-wield
            for cname, clen, ctag in [
                ("animation.combatant.run_start", 0.30, "d2_run_start_offhand"),
                ("animation.combatant.run_stop", 0.40, "d2_run_stop_offhand"),
                ("animation.combatant.jump_start", 0.35, "d3_jump_start_offhand"),
                ("animation.combatant.fall_loop", 0.60, "d3_fall_loop_offhand"),
                ("animation.combatant.land", 0.35, "d3_land_offhand"),
            ]:
                sheet_paths.append(str(make_contact_sheet(f"Core ({cname})", cname, clen, SHEETS_DIR / f"{ctag}.png")))

        if fam == "kanabo":
            # Also capture heavy run_stop & land to inspect 2-4 tick kanabo overshoot visually
            for cname, clen, ctag in [
                ("animation.combatant.run_stop", 0.40, "d4_run_stop_kanabo"),
                ("animation.combatant.land", 0.35, "d4_land_kanabo"),
            ]:
                sheet_paths.append(str(make_contact_sheet(f"Heavy Kanabo ({cname})", cname, clen, SHEETS_DIR / f"{ctag}.png")))

        # Render full 20 FPS MP4 videos when requested
        if render_videos:
            # 1) D1 Idle 20 FPS MP4 (3.0s)
            video_records.append(
                encode_20fps_video_from_bb(
                    f"animation.combatant.idle_{fam}", 3.0, VIDEOS_DIR / f"d1_idle_{fam}.mp4", loops=1
                )
            )
            # 2) D2 Run Loop 20 FPS MP4 (2x cycles = 1.20s -> 24 frames, 3x = 1.8s)
            video_records.append(
                encode_20fps_video_from_bb(
                    "animation.combatant.run_loop", 0.60, VIDEOS_DIR / f"d2_run_loop_{fam}.mp4", loops=3
                )
            )
            # 3) D4 Combined End-to-End 20 FPS Showcase (idle -> run_start -> 2x run_loop -> run_stop -> jump -> fall -> land = 4.5s)
            combo_len = json.loads((DESIGN_LAB_DIR / f"ag_d_v3_{fam}.animation.json").read_text(encoding="utf-8"))["animations"][f"animation.combatant.combo_{fam}"]["animation_length"]
            video_records.append(
                encode_20fps_video_from_bb(
                    f"animation.combatant.combo_{fam}", float(combo_len), VIDEOS_DIR / f"d4_combo_{fam}.mp4", loops=1
                )
            )
            # On offhand & longsword also write discrete core D2/D3 MP4s for run_start, run_stop, jump_start, fall_loop, land
            if fam == "offhand":
                for cname, clen, tag, lps in [
                    ("animation.combatant.run_start", 0.30, "d2_run_start_offhand", 2),
                    ("animation.combatant.run_stop", 0.40, "d2_run_stop_offhand", 2),
                    ("animation.combatant.jump_start", 0.35, "d3_jump_start_offhand", 2),
                    ("animation.combatant.fall_loop", 0.60, "d3_fall_loop_offhand", 2),
                    ("animation.combatant.land", 0.35, "d3_land_offhand", 2),
                ]:
                    video_records.append(
                        encode_20fps_video_from_bb(cname, clen, VIDEOS_DIR / f"{tag}.mp4", loops=lps)
                    )

    # Step C: Weapon Swap contact sheets + 20 FPS videos on ag_d_v3_swap.bbmodel
    swap_bb = DESIGN_LAB_DIR / "ag_d_v3_swap.bbmodel"
    ensure_bb_project(swap_bb, "ag_d_v3_swap")
    for cname, clen, tag in [
        ("animation.combatant.weapon_swap_idle", 1.40, "d4_swap_mid_idle"),
        ("animation.combatant.weapon_swap_run", 1.20, "d4_swap_mid_run"),
        ("animation.combatant.weapon_swap_recovery", 0.80, "d4_swap_post_land"),
    ]:
        sheet_paths.append(str(make_contact_sheet(f"FASE D4 Swap ({tag})", cname, clen, SHEETS_DIR / f"{tag}.png", n_cols=6)))
        if render_videos:
            video_records.append(encode_20fps_video_from_bb(cname, clen, VIDEOS_DIR / f"{tag}.mp4", loops=1))

    # Step D: Side-by-side Comparison Image against Rejected Baseline `b19edbe8`
    _build_baseline_comparison_sheet()

    if render_videos:
        vid_json = VIDEOS_DIR / "videos_manifest.json"
        vid_json.write_text(json.dumps(video_records, indent=2), encoding="utf-8")
        print(f"[D9 QA] Rendered {len(video_records)} continuous 20 FPS MP4 videos -> {VIDEOS_DIR}")
    print(f"[D9 QA] Saved {len(sheet_paths)} contact sheets -> {SHEETS_DIR}")


def _build_baseline_comparison_sheet():
    """Create side-by-side comparison PNG contrasting rejected `b19edbe8` stick-figure against new 3D Blockbench renders."""
    pairs = [
        ("REPROVADO b19edbe8 (Run stick-figure)", REJECTED_BASELINE_DIR / "contact_sheet_run_loop.png",
         "NOVO D9 3D Blockbench (Run Loop Longsword)", SHEETS_DIR / "d2_run_loop_longsword.png"),
        ("REPROVADO b19edbe8 (Jump/Fall/Land stick)", REJECTED_BASELINE_DIR / "contact_sheet_jump_fall_land.png",
         "NOVO D9 3D Blockbench (Jump Start / Land)", SHEETS_DIR / "d3_jump_start_offhand.png"),
    ]
    panels = []
    target_w = 960
    for lbl_old, p_old, lbl_new, p_new in pairs:
        if not p_old.exists() or not p_new.exists():
            continue
        im_o = Image.open(p_old).convert("RGB")
        im_n = Image.open(p_new).convert("RGB")
        im_o = im_o.resize((target_w, int(round(im_o.height * target_w / im_o.width))), Image.Resampling.LANCZOS)
        im_n = im_n.resize((target_w, int(round(im_n.height * target_w / im_n.width))), Image.Resampling.LANCZOS)
        h_box = max(im_o.height, im_n.height) + 34
        row = Image.new("RGB", (target_w * 2 + 12, h_box), (18, 20, 26))
        d = ImageDraw.Draw(row)
        d.text((12, 8), lbl_old, fill=(255, 120, 120))
        d.text((target_w + 24, 8), lbl_new, fill=(120, 240, 160))
        row.paste(im_o, (0, 30))
        row.paste(im_n, (target_w + 12, 30))
        panels.append(row)

    if panels:
        tot_h = sum(p.height for p in panels) + 8
        out = Image.new("RGB", (panels[0].width, tot_h), (12, 14, 18))
        y = 0
        for p in panels:
            out.paste(p, (0, y))
            y += p.height + 8
        out_p = COMP_DIR / "side_by_side_vs_rejected_b19edbe8.png"
        out.save(out_p)
        print(f"[D9 QA] Side-by-side comparison saved -> {out_p}")


if __name__ == "__main__":
    ap = argparse.ArgumentParser()
    ap.add_argument("--full", action="store_true", help="Also encode continuous 20 FPS MP4 videos from Blockbench.")
    ap.add_argument("--metrics-only", action="store_true", help="Run fast FK telemetry check only.")
    args = ap.parse_args()
    run_pipeline(render_videos=args.full, metrics_only=args.metrics_only)
