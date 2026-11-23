"""
D12 QA Suite (v6): Comparative Audit, Rigorous FK/OBB Evaluation,
Blockbench 5.2.2 Round-Trip, Non-Overlapping Contact Sheets & 20 FPS MP4s.
"""

from __future__ import annotations

import base64
import copy
import io
import json
import math
import subprocess
from pathlib import Path
from typing import Any

import numpy as np
from PIL import Image, ImageDraw

from d9_rig_and_weapons import (
    compute_sole_contact_y,
    fk_solve,
    sha256_file,
    call_bb,
)

REPO_ROOT = Path(__file__).resolve().parents[2]
from d10_qa_v4 import (
    evaluate_obb_collisions_for_clip,
    sample_anim_pose_full,
    verify_v4_geometry_hygiene,
)
from d12_rig_spear_v6 import (
    DESIGN_LAB_V6_DIR,
    F0_V6_DIR,
    F1_V6_DIR,
    F2_V6_DIR,
    F3_V6_DIR,
    F4_V6_DIR,
    METRICS_V6_DIR,
    ROUND_V6_DOCS,
    SPEAR_V6_BUTT_LOCAL,
    SPEAR_V6_LEAD_GRIP_LOCAL,
    SPEAR_V6_TIP_LOCAL,
    build_qa_target_stage_bbmodel,
    save_v6_spear_model,
)
from d12_motion_spear_v6 import generate_all_spear_animations_v6


def _compute_face_occluded(fk: dict[str, tuple[np.ndarray, np.ndarray]]) -> bool:
    """Check if front face (-Z ahead of head) is occluded by hands or weapon segment."""
    p_head, _ = fk["head"]
    p_soc_r, R_soc_r = fk["socket_weapon_right"]
    p_hand_r, _ = fk["hand_right"]
    p_hand_l, _ = fk["hand_left"]

    # Sample key points along weapon shaft & blade (-36.8 to +10.5)
    pts = [p_hand_r, p_hand_l]
    for z_off in (-36.0, -28.0, -20.0, -14.0, -8.0, -2.0, +4.0):
        pts.append(p_soc_r + R_soc_r @ np.array([0.0, 0.0, z_off]))

    for pt in pts:
        # Tight cone directly in front of face eyes/nose (|X - hx| < 2.8, |Y - hy| < 2.8, front Z < hz)
        if abs(pt[0] - p_head[0]) < 2.8 and abs(pt[1] - (p_head[1] + 2.5)) < 2.8 and pt[2] < p_head[2] - 1.5 and pt[2] > p_head[2] - 28.0:
            return True
    return False


def _compute_tip_and_butt(fk: dict[str, tuple[np.ndarray, np.ndarray]]) -> tuple[np.ndarray, np.ndarray, np.ndarray]:
    ps, Rs = fk["socket_weapon_right"]
    tip = ps + Rs @ np.array(SPEAR_V6_TIP_LOCAL)
    lead = ps + Rs @ np.array(SPEAR_V6_LEAD_GRIP_LOCAL)
    butt = ps + Rs @ np.array(SPEAR_V6_BUTT_LOCAL)
    return tip, lead, butt


def compute_spear_tip_trajectory_v6(
    anim_data: dict[str, Any],
    sample_dt: float = 0.05,
) -> list[dict[str, Any]]:
    duration = float(anim_data["animation_length"])
    n_steps = max(2, int(round(duration / sample_dt)) + 1)
    trajectory = []
    prev_pos = None

    for i in range(n_steps):
        t = round(min(duration, i * sample_dt), 4)
        rot, pos, _ = sample_anim_pose_full(anim_data, t)
        fk = fk_solve(rot, pos)
        tip, _, butt = _compute_tip_and_butt(fk)
        speed_blk_s = (float(np.linalg.norm(tip - prev_pos)) / 16.0) / sample_dt if prev_pos is not None else 0.0
        prev_pos = tip
        trajectory.append({
            "tick": int(round(t * 20.0)),
            "time_s": t,
            "tip_bb": [round(float(x), 3) for x in tip],
            "tip_blocks": [round(float(x) / 16.0, 4) for x in tip],
            "butt_bb": [round(float(x), 3) for x in butt],
            "speed_blocks_s": round(speed_blk_s, 3),
        })
    return trajectory


def evaluate_spear_clip_v6(anim_obj: dict[str, Any], name: str) -> dict[str, Any]:
    """Rigorous phase-aware FK telemetry without tolerance hiding."""
    duration = float(anim_obj["animation_length"])
    loop = bool(anim_obj.get("loop", False))
    dt = 0.05
    n_steps = max(2, int(round(duration / dt)) + 1)

    rows = []
    for i in range(n_steps):
        t = round(min(duration, i * dt), 4)
        r, p, _ = sample_anim_pose_full(anim_obj, t)
        fk = fk_solve(r, p)
        tip, lead, butt = _compute_tip_and_butt(fk)
        pl = fk["socket_weapon_left"][0]
        grip_blk = float(np.linalg.norm(pl - lead)) / 16.0
        yr, yl = compute_sole_contact_y(r, p)
        min_sole = min(yr, yl)
        occ = _compute_face_occluded(fk)

        rows.append({
            "t": t,
            "tick": i,
            "grip_blk": grip_blk,
            "yr": yr,
            "yl": yl,
            "min_sole": min_sole,
            "tip": tip,
            "butt": butt,
            "hips_yaw": float(r["hips"][1]),
            "foot_r": fk["foot_right"][0],
            "foot_l": fk["foot_left"][0],
            "occ": occ,
        })

    # Compute ground-contact foot slide with velocity compensation for run_loop
    foot_slides = []
    is_run = name.endswith("run_loop")
    forward_bb_tick = 4.6 / 20.0 * 16.0 if is_run else 0.0
    for k in range(1, len(rows)):
        prev_r, curr_r = rows[k - 1], rows[k]
        # Right foot grounded?
        if curr_r["yr"] <= 0.15 and prev_r["yr"] <= 0.15:
            df = curr_r["foot_r"] - prev_r["foot_r"]
            df_xz = math.hypot(df[0], df[2] + (forward_bb_tick if is_run else 0.0))
            foot_slides.append(df_xz / 16.0)
        # Left foot grounded?
        if curr_r["yl"] <= 0.15 and prev_r["yl"] <= 0.15:
            df = curr_r["foot_l"] - prev_r["foot_l"]
            df_xz = math.hypot(df[0], df[2] + (forward_bb_tick if is_run else 0.0))
            foot_slides.append(df_xz / 16.0)

    # Loop gap
    loop_pos_gap = 0.0
    loop_rot_gap = 0.0
    if loop:
        r0, p0, _ = sample_anim_pose_full(anim_obj, 0.0)
        rL, pL, _ = sample_anim_pose_full(anim_obj, duration)
        for b in r0:
            if b in rL:
                loop_rot_gap = max(loop_rot_gap, *(abs(rL[b][j] - r0[b][j]) for j in range(3)))
        if "hips" in p0 and "hips" in pL:
            loop_pos_gap = float(np.linalg.norm(np.array(pL["hips"]) - np.array(p0["hips"]))) / 16.0

    # Phase breakdown for Attack 2 (1H free flourish vs regrip vs 2H locked cut)
    if "combo_2" in name:
        free_rows = [x for x in rows if x["t"] <= 0.60 + 1e-6]
        regrip_rows = [x for x in rows if 0.60 < x["t"] <= 0.85 + 1e-6]
        locked_rows = [x for x in rows if x["t"] >= 0.80 - 1e-6]
        grip_metric = max(x["grip_blk"] for x in locked_rows)
        phase_detail = {
            "free_min_tip_y_bb": round(min(x["tip"][1] for x in free_rows), 2),
            "regrip_grips_blk": [round(x["grip_blk"], 3) for x in regrip_rows],
            "locked_max_grip_blk": round(grip_metric, 4),
        }
    elif "combo_1_thrust" in name:
        grip_metric = 0.0  # intentionally 1H clip (left counterweight)
        phase_detail = {
            "mode": "1H_thrust",
            "max_tip_reach_z_bb": round(min(x["tip"][2] for x in rows), 2),
            "left_arm_max_sep_blk": round(max(x["grip_blk"] for x in rows), 3),
        }
    elif "combo_1_to_5_preview" in name:
        # Locked segments exclude Attack 1 (0..0.80) and Attack 2 free+regrip (0.80..1.60)
        locked_rows = [x for x in rows if x["t"] >= 1.60 - 1e-6]
        grip_metric = max(x["grip_blk"] for x in locked_rows)
        phase_detail = {
            "locked_segments_max_grip_blk": round(grip_metric, 4),
            "final_recovery_min_sole_bb": round(min(x["min_sole"] for x in rows if x["t"] >= 5.50), 3),
        }
    else:
        grip_metric = max(x["grip_blk"] for x in rows)
        phase_detail = {}

    yaws = [x["hips_yaw"] for x in rows]
    yaw_diffs = [yaws[k] - yaws[k - 1] for k in range(1, len(yaws))]

    return {
        "clip": name,
        "duration_s": round(duration, 2),
        "ticks": int(round(duration * 20)),
        "loop": loop,
        "locked_max_grip_blk": round(grip_metric, 4),
        "all_frames_max_grip_blk": round(max(x["grip_blk"] for x in rows), 4),
        "min_sole_bb": round(min(x["min_sole"] for x in rows), 3),
        "max_foot_slide_blk": round(max(foot_slides) if foot_slides else 0.0, 4),
        "min_tip_y_bb": round(min(float(x["tip"][1]) for x in rows), 2),
        "max_tip_y_bb": round(max(float(x["tip"][1]) for x in rows), 2),
        "min_tip_x_bb": round(min(float(x["tip"][0]) for x in rows), 2),
        "max_tip_x_bb": round(max(float(x["tip"][0]) for x in rows), 2),
        "min_tip_z_bb": round(min(float(x["tip"][2]) for x in rows), 2),
        "min_butt_y_bb": round(min(float(x["butt"][1]) for x in rows), 2),
        "yaw_range_deg": [round(min(yaws), 1), round(max(yaws), 1)],
        "max_step_yaw_jump_deg": round(max((abs(d) for d in yaw_diffs), default=0.0), 1),
        "face_occlusion_pct": round(100.0 * sum(1 for x in rows if x["occ"]) / len(rows), 1),
        "loop_pos_gap_blk": round(loop_pos_gap, 4),
        "loop_rot_gap_deg": round(loop_rot_gap, 2),
        "phase_detail": phase_detail,
    }


def compute_comparative_v3_v4_v5_v6(v6_anims: dict[str, Any]) -> dict[str, Any]:
    """Compare real stored artifacts across v3, v4, v5 and v6."""
    from d9_rig_and_weapons import DESIGN_LAB_DIR as DESIGN_LAB_V3_DIR
    from d10_rig_v4 import DESIGN_LAB_V4_DIR
    from d11_rig_spear import DESIGN_LAB_SPEAR_DIR

    results: dict[str, Any] = {}
    targets = [
        ("v3", DESIGN_LAB_V3_DIR / "ag_d_v3_spear.bbmodel", DESIGN_LAB_V3_DIR / "ag_d_v3_spear.animation.json"),
        ("v4", DESIGN_LAB_V4_DIR / "ag_d_v4_spear.bbmodel", DESIGN_LAB_V4_DIR / "ag_d_v4_spear.animation.json"),
        ("v5", DESIGN_LAB_SPEAR_DIR / "ag_d_v5_spear.bbmodel", DESIGN_LAB_SPEAR_DIR / "ag_d_v5_spear.animation.json"),
        ("v6", DESIGN_LAB_V6_DIR / "ag_d_v6_spear.bbmodel", DESIGN_LAB_V6_DIR / "ag_d_v6_spear.animation.json"),
    ]
    for ver, bb_p, anim_p in targets:
        bb_doc = json.loads(bb_p.read_text(encoding="utf-8"))
        anim_doc = json.loads(anim_p.read_text(encoding="utf-8"))
        cubes = len(bb_doc.get("elements", []))
        anims = list(anim_doc.get("animations", {}).keys())
        def _rel(p: Path) -> str:
            try:
                return str(p.relative_to(REPO_ROOT))
            except ValueError:
                return str(p)
        entry: dict[str, Any] = {
            "bbmodel_path": _rel(bb_p),
            "bbmodel_bytes": bb_p.stat().st_size,
            "bbmodel_sha256": sha256_file(bb_p),
            "anim_path": _rel(anim_p),
            "anim_bytes": anim_p.stat().st_size,
            "anim_sha256": sha256_file(anim_p),
            "cubes": cubes,
            "animation_count": len(anims),
            "clips": {},
        }
        for aname, aobj in anim_doc.get("animations", {}).items():
            # Measure tip, grip, sole & yaw snap using unified FK
            L = float(aobj["animation_length"])
            n = max(2, int(round(L / 0.05)) + 1)
            grips, soles, tips_y, yaws = [], [], [], []
            for i in range(n):
                t = round(min(L, i * 0.05), 4)
                r, p, _ = sample_anim_pose_full(aobj, t)
                fk = fk_solve(r, p)
                ps, Rs = fk["socket_weapon_right"]
                # Use matching v5 length (-50) for v5, -36.8 for v6, etc.
                tip_z = -50.0 if ver == "v5" else (-36.8 if ver == "v6" else -32.0)
                lead_z = -8.0 if ver == "v5" else (-7.8 if ver == "v6" else -8.0)
                tip = ps + Rs @ np.array([0.0, 0.0, tip_z])
                lead = ps + Rs @ np.array([0.0, 0.0, lead_z])
                pl = fk["socket_weapon_left"][0]
                grips.append(float(np.linalg.norm(pl - lead)) / 16.0)
                soles.append(min(compute_sole_contact_y(r, p)))
                tips_y.append(float(tip[1]))
                yaws.append(float(r.get("hips", [0.0, 0.0, 0.0])[1]))
            max_dyaw = max((abs(yaws[k] - yaws[k - 1]) for k in range(1, len(yaws))), default=0.0)
            entry["clips"][aname] = {
                "duration_s": round(L, 2),
                "max_grip_blk": round(max(grips), 3),
                "min_sole_bb": round(min(soles), 2),
                "tip_y_range_bb": [round(min(tips_y), 1), round(max(tips_y), 1)],
                "max_step_dyaw_deg": round(max_dyaw, 1),
            }
        results[ver] = entry
    return results


def _capture_bb_frames_clean(
    anim_name: str,
    times: list[float],
    views: list[str],
    width: int = 560,
    height: int = 440,
    chunk_size: int = 8,
) -> dict[tuple[float, str], Image.Image]:
    """Capture Blockbench viewport frames at >=520px width and strip BB's overlapping 26px top bar."""
    out: dict[tuple[float, str], Image.Image] = {}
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
            timeout=180,
        )
        assert res.get("ok"), f"preview_animation failed for {anim_name} {chunk}: {res}"
        for shot in res["result"]["shots"]:
            t_v = round(float(shot["time"]), 4)
            v_name = shot["view"]
            raw = base64.b64decode(shot["data_url"].split(",", 1)[1])
            im = Image.open(io.BytesIO(raw)).convert("RGB")
            # Crop top 28px of Blockbench HUD bar so we draw our own sharp non-overlapping banner above
            im_cropped = im.crop((0, 28, im.width, im.height))
            out[(t_v, v_name)] = im_cropped
    return out


def _draw_banner(im: Image.Image, label: str, bg: tuple[int, int, int] = (20, 25, 34), fg: tuple[int, int, int] = (240, 210, 95)) -> Image.Image:
    banner_h = 34
    out = Image.new("RGB", (im.width, im.height + banner_h), bg)
    out.paste(im, (0, banner_h))
    dr = ImageDraw.Draw(out)
    dr.rectangle((0, 0, im.width - 1, banner_h - 1), fill=bg, outline=(52, 64, 88))
    dr.text((10, 10), label, fill=fg)
    return out


def make_contact_sheet_v6(
    short_name: str,
    anim_name: str,
    length: float,
    out_png: Path,
    view: str = "front_right",
    n_samples: int = 8,
    cell_w: int = 560,
    cell_h: int = 440,
) -> Path:
    times = [round((i / max(1, n_samples - 1)) * length, 4) for i in range(n_samples)]
    frames = _capture_bb_frames_clean(anim_name, times, [view], width=cell_w, height=cell_h)
    sample_im = next(iter(frames.values()))
    cw = sample_im.width
    ch_body = sample_im.height
    cell_total_h = ch_body + 34

    cols = 4
    rows = (len(times) + cols - 1) // cols
    sheet_hdr = 44
    sheet = Image.new("RGB", (cols * cw, rows * cell_total_h + sheet_hdr), (15, 19, 27))
    dr = ImageDraw.Draw(sheet)
    total_ticks = int(round(length * 20))
    dr.text((16, 14), f"Frente D v6 | {short_name} ({total_ticks}t / {length:.2f}s) | Cam: {view} | Target Post Z=-44 BB", fill=(120, 220, 255))

    for idx, t in enumerate(times):
        r_idx = idx // cols
        c_idx = idx % cols
        im_raw = frames.get((t, view))
        if im_raw is None:
            cand = min((k for k in frames if k[1] == view), key=lambda k: abs(k[0] - t))
            im_raw = frames[cand]
        tick = int(round(t * 20))
        cell = _draw_banner(im_raw, f"v6 | {short_name} | tick {tick:03d}/{total_ticks:03d} | t={t:4.2f}s | {view}")
        sheet.paste(cell, (c_idx * cw, sheet_hdr + r_idx * cell_total_h))

    out_png.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_png)
    return out_png


def encode_20fps_mp4_v6(
    short_name: str,
    anim_name: str,
    length: float,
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
    n_steps = max(2, int(round(length / dt)) + 1)
    times = [round(min(length, i * dt), 4) for i in range(n_steps)]
    frames_map = _capture_bb_frames_clean(anim_name, times, views, width=cell_w, height=cell_h)
    total_ticks = int(round(length * 20))

    composed: list[Image.Image] = []
    cycle_times = times[:-1] if loops > 1 else times
    speed_tag = f"1/{slow_mo_repeat}x ({20 // slow_mo_repeat} TPS equiv)" if slow_mo_repeat > 1 else "1x (20 FPS real-time)"
    for lp in range(loops):
        for t in cycle_times:
            t_k = round(float(t), 4)
            tick = int(round(t_k * 20))
            panels = []
            for v in views:
                im = frames_map.get((t_k, v))
                if im is None:
                    cand = min((k for k in frames_map if k[1] == v), key=lambda k: abs(k[0] - t_k))
                    im = frames_map[cand]
                panels.append(_draw_banner(im, f"v6 | {short_name} | tick {tick:03d}/{total_ticks:03d} ({t_k:4.2f}s) | {v} | {speed_tag}"))
            row_img = Image.new("RGB", (sum(p.width for p in panels), panels[0].height))
            xo = 0
            for p_img in panels:
                row_img.paste(p_img, (xo, 0))
                xo += p_img.width
            for _ in range(slow_mo_repeat):
                composed.append(row_img)

    out_mp4.parent.mkdir(parents=True, exist_ok=True)
    w, h = composed[0].size
    # Ensure even width/height for yuv420p
    w_even = w if w % 2 == 0 else w - 1
    h_even = h if h % 2 == 0 else h - 1
    cmd = [
        ffmpeg_exe, "-y",
        "-f", "rawvideo", "-vcodec", "rawvideo",
        "-s", f"{w_even}x{h_even}", "-pix_fmt", "rgb24",
        "-r", "20", "-i", "-",
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "17",
        str(out_mp4),
    ]
    proc = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    for frame in composed:
        fr = frame if (w == w_even and h == h_even) else frame.crop((0, 0, w_even, h_even))
        proc.stdin.write(fr.tobytes())
    proc.stdin.close()
    rc = proc.wait()
    assert rc == 0 and out_mp4.exists(), f"ffmpeg failed rc={rc} for {out_mp4}"

    return {
        "file": out_mp4.name,
        "path": str(out_mp4.relative_to(REPO_ROOT)),
        "bytes": out_mp4.stat().st_size,
        "sha256": sha256_file(out_mp4),
        "frames": len(composed),
        "fps": 20,
        "playback_rate": f"1/{slow_mo_repeat}x",
        "duration_s": round(len(composed) / 20.0, 2),
        "views": views,
        "resolution": f"{w_even}x{h_even}",
    }


def render_trajectory_chart_v6(
    trajectories: dict[str, list[dict[str, Any]]],
    out_png: Path,
) -> Path:
    im = Image.new("RGB", (1280, 720), (16, 20, 28))
    dr = ImageDraw.Draw(im)
    dr.rectangle((0, 0, 1279, 54), fill=(26, 32, 46))
    dr.text((22, 18), "Frente D v6 — Spear Tip Arcs: Side Profile (Y vs Z) & Top-Down Ring (X vs Z)", fill=(240, 205, 85))

    dr.rectangle((22, 74, 620, 500), fill=(22, 27, 38), outline=(56, 68, 92))
    dr.text((34, 84), "SIDE PROFILE (Y height vs Z forward, Target Post @ Z=-44 BB)", fill=(120, 215, 250))
    # Draw ground line & target post line
    def map_zy(z_bb: float, y_bb: float) -> tuple[int, int]:
        px = int(420 + (z_bb / 55.0) * 320)
        py = int(460 - (y_bb / 55.0) * 330)
        return px, py

    gy = map_zy(0, 0)[1]
    dr.line([(36, gy), (605, gy)], fill=(95, 115, 140), width=2)
    dr.text((40, gy + 4), "FLOOR Y=0.0 BB", fill=(150, 170, 195))
    tx_p, _ = map_zy(-44.0, 0)
    dr.line([(tx_p, 115), (tx_p, gy)], fill=(210, 90, 90), width=2)
    dr.text((tx_p - 28, 102), "TARGET", fill=(235, 120, 120))

    dr.rectangle((640, 74, 1256, 500), fill=(22, 27, 38), outline=(56, 68, 92))
    dr.text((654, 84), "TOP-DOWN SWEEP (X width vs Z depth)", fill=(120, 215, 250))
    def map_xz(x_bb: float, z_bb: float) -> tuple[int, int]:
        px = int(950 + (x_bb / 48.0) * 260)
        py = int(295 + (z_bb / 55.0) * 175)
        return px, py

    dr.line([(950, 110), (950, 485)], fill=(70, 85, 110), width=1)
    dr.line([(665, 295), (1235, 295)], fill=(70, 85, 110), width=1)

    palette = [
        (80, 220, 140),
        (250, 185, 70),
        (110, 180, 255),
        (235, 110, 240),
        (255, 95, 105),
    ]
    summary_y = 520
    dr.rectangle((22, 512, 1256, 700), fill=(22, 27, 38), outline=(56, 68, 92))
    for idx, (cname, traj) in enumerate(trajectories.items()):
        if "preview" in cname or "idle" in cname:
            continue
        col = palette[idx % len(palette)]
        p_zy = [map_zy(pt["tip_bb"][2], pt["tip_bb"][1]) for pt in traj]
        p_xz = [map_xz(pt["tip_bb"][0], pt["tip_bb"][2]) for pt in traj]
        for k in range(1, len(p_zy)):
            dr.line([p_zy[k - 1], p_zy[k]], fill=col, width=3)
            dr.line([p_xz[k - 1], p_xz[k]], fill=col, width=3)
        ys = [pt["tip_bb"][1] for pt in traj]
        xs = [pt["tip_bb"][0] for pt in traj]
        zs = [pt["tip_bb"][2] for pt in traj]
        vmax = max(pt["speed_blocks_s"] for pt in traj)
        dr.text(
            (36, summary_y + idx * 32),
            f"{cname:30s} | tipY=[{min(ys):5.1f}, {max(ys):5.1f}] BB | tipX=[{min(xs):5.1f}, {max(xs):5.1f}] BB | minZ={min(zs):6.1f} BB | V_max={vmax:5.1f} blk/s",
            fill=col,
        )

    out_png.parent.mkdir(parents=True, exist_ok=True)
    im.save(out_png)
    return out_png


def run_spear_v6_qa_pipeline(capture_bb_visuals: bool = True) -> dict[str, Any]:
    """Run complete v6 rig, animations, comparative audit, Blockbench round-trip & renders."""
    bb_path = save_v6_spear_model()
    clean_bb = json.loads(bb_path.read_text(encoding="utf-8"))
    gecko_doc, bb_data = generate_all_spear_animations_v6()

    # 1. Static geometry hygiene
    hygiene = verify_v4_geometry_hygiene([bb_path])[bb_path.stem]
    METRICS_V6_DIR.mkdir(parents=True, exist_ok=True)
    (METRICS_V6_DIR / "v6_spear_geometry_hygiene.json").write_text(json.dumps(hygiene, indent=2), encoding="utf-8")

    # 2. Comparative v3 vs v4 vs v5 vs v6
    comp = compute_comparative_v3_v4_v5_v6(gecko_doc)
    (METRICS_V6_DIR / "v6_comparative_audit.json").write_text(json.dumps(comp, indent=2), encoding="utf-8")

    # 3. FK kinematics & SAT OBB collisions across all 13 v6 clips
    fk_rows = []
    obb_rows = []
    trajectories = {}
    for aname, aobj in gecko_doc["animations"].items():
        aobj["_name"] = aname
        fk_rows.append(evaluate_spear_clip_v6(aobj, aname))
        obb_row = evaluate_obb_collisions_for_clip(bb_data, aobj)
        obb_row["clip"] = aname
        obb_rows.append(obb_row)
        if "combo" in aname:
            trajectories[aname.replace("animation.combatant.", "")] = compute_spear_tip_trajectory_v6(aobj)

    (METRICS_V6_DIR / "v6_spear_fk_telemetry.json").write_text(json.dumps(fk_rows, indent=2), encoding="utf-8")
    (METRICS_V6_DIR / "v6_spear_obb_telemetry.json").write_text(json.dumps(obb_rows, indent=2), encoding="utf-8")
    render_trajectory_chart_v6(trajectories, F2_V6_DIR / "v6_spear_tip_trajectory_chart.png")

    bb_live_summary: dict[str, Any] = {"skipped": not capture_bb_visuals}
    if capture_bb_visuals:
        bb_st = call_bb("get_status")
        assert bb_st.get("ok"), f"Blockbench MCP unreachable: {bb_st}"

        # Load clean v6 model, lint, export, and round-trip re-import
        call_bb("load_project", {"path": str(bb_path)}, timeout=120)
        chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
        chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
        aud_comp = call_bb("audit_complexity", {"target": "character"}, timeout=60).get("result", {})

        export_geo = DESIGN_LAB_V6_DIR / "ag_d_v6_spear.export.geo.json"
        exp_res = call_bb("export_model", {"path": str(export_geo), "codec": "bedrock"}, timeout=90)
        geo_doc = json.loads(export_geo.read_text(encoding="utf-8"))
        geo_bones = geo_doc["minecraft:geometry"][0]["bones"]
        geo_cubes = sum(len(b.get("cubes", [])) for b in geo_bones)

        # Real round-trip: save via export_project, re-open via load_project in Blockbench & run linters
        roundtrip_bb = DESIGN_LAB_V6_DIR / "ag_d_v6_spear.roundtrip.bbmodel"
        rt_exp = call_bb("export_project", {"path": str(roundtrip_bb)}, timeout=90)
        rt_load = call_bb("load_project", {"path": str(roundtrip_bb)}, timeout=120)
        rt_chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
        rt_chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
        rt_outliner = call_bb("list_outliner", {}, timeout=60).get("result", {})

        # Load temporary stage (with target post at Z=-44 BB, NEVER exported) for visual inspection renders
        stage_bb = copy.deepcopy(bb_data)
        stage_bb = build_qa_target_stage_bbmodel(stage_bb, target_z=-44.0)
        stage_path = DESIGN_LAB_V6_DIR / "ag_d_v6_spear_qa_stage.bbmodel"
        stage_path.write_text(json.dumps(stage_bb, indent=2), encoding="utf-8")
        call_bb("load_project", {"path": str(stage_path)}, timeout=120)

        # Multi-view bind pose capture
        views_res = call_bb(
            "screenshot_views",
            {"views": ["front", "left", "right", "front_right", "back", "top"], "width": 520, "height": 420},
            timeout=90,
        )
        if views_res.get("ok"):
            shots = views_res["result"]["shots"]
            panels = []
            for sh in shots:
                im_s = Image.open(io.BytesIO(base64.b64decode(sh["data_url"].split(",", 1)[1]))).convert("RGB")
                im_s = im_s.crop((0, 28, im_s.width, im_s.height))
                panels.append(_draw_banner(im_s, f"v6 Rig Bind Pose | View: {sh['view']} | Target Z=-44 BB"))
            strip = Image.new("RGB", (3 * panels[0].width, 2 * panels[0].height))
            for idx, p_im in enumerate(panels):
                r_i, c_i = divmod(idx, 3)
                strip.paste(p_im, (c_i * p_im.width, r_i * p_im.height))
            F0_V6_DIR.mkdir(parents=True, exist_ok=True)
            strip.save(F0_V6_DIR / "v6_spear_multiview.png")

        # Contact sheets + 20 FPS MP4 videos
        combat_specs = [
            ("spear_guard_idle", 2.00, 2, 1, ["front_right", "left"], "front_right", 8),
            ("spear_combo_1_thrust", 0.80, 1, 1, ["left", "front_right"], "left", 8),
            ("spear_combo_2_spin_downcut", 1.20, 1, 1, ["front_right", "left"], "front_right", 12),
            ("spear_combo_3_rising_cut", 0.80, 1, 1, ["front_right", "left"], "front_right", 8),
            ("spear_combo_4_tornado", 1.30, 1, 1, ["front_right", "top"], "front_right", 12),
            ("spear_combo_5_overhead_slam", 1.40, 1, 1, ["left", "front_right"], "left", 12),
            ("spear_combo_1_to_5_preview", 6.00, 1, 1, ["front_right", "left"], "front_right", 16),
        ]
        loco_specs = [
            ("run_start", 0.30, 1, 1, ["left", "front_right"], "left", 7),
            ("run_loop", 0.60, 2, 1, ["left", "front_right"], "left", 8),
            ("run_stop", 0.40, 1, 1, ["left", "front_right"], "left", 8),
            ("jump_start", 0.35, 1, 1, ["left", "front_right"], "left", 8),
            ("fall_loop", 0.60, 2, 1, ["left", "front_right"], "left", 8),
            ("land", 0.35, 1, 1, ["left", "front_right"], "left", 8),
        ]

        sheets = []
        videos = []

        for short_n, L, lp, sr, vviews, sview, n_samp in combat_specs:
            aname = f"animation.combatant.{short_n}"
            sp = F1_V6_DIR / f"sheet_{short_n}.png"
            make_contact_sheet_v6(short_n, aname, L, sp, view=sview, n_samples=n_samp)
            sheets.append(str(sp.relative_to(REPO_ROOT)))
            mp4 = F3_V6_DIR / f"{short_n}.mp4"
            videos.append(encode_20fps_mp4_v6(short_n, aname, L, mp4, views=vviews, loops=lp, slow_mo_repeat=sr))

        # Additional diagnostic sheets & slow-mo MP4 requested by audit:
        # 1) Attack 2 side/front sheet & 0.25x regrip diagnostic MP4
        make_contact_sheet_v6("spear_combo_2_regrip_profile", "animation.combatant.spear_combo_2_spin_downcut", 1.20, F1_V6_DIR / "sheet_spear_combo_2_profile.png", view="left", n_samples=12)
        sheets.append(str((F1_V6_DIR / "sheet_spear_combo_2_profile.png").relative_to(REPO_ROOT)))
        # 2) Continuous 1-to-5 combo slow-motion 0.25x diagnostic MP4
        videos.append(encode_20fps_mp4_v6(
            "spear_combo_1_to_5_preview_slowmo",
            "animation.combatant.spear_combo_1_to_5_preview",
            6.00,
            F3_V6_DIR / "spear_combo_1_to_5_preview_slowmo_025x.mp4",
            views=["front_right", "left"],
            loops=1,
            slow_mo_repeat=4,
        ))

        for short_n, L, lp, sr, vviews, sview, n_samp in loco_specs:
            aname = f"animation.combatant.{short_n}"
            sp = F2_V6_DIR / f"sheet_{short_n}.png"
            make_contact_sheet_v6(short_n, aname, L, sp, view=sview, n_samples=n_samp)
            sheets.append(str(sp.relative_to(REPO_ROOT)))
            mp4 = F3_V6_DIR / f"{short_n}.mp4"
            videos.append(encode_20fps_mp4_v6(short_n, aname, L, mp4, views=vviews, loops=lp, slow_mo_repeat=sr))

        bb_live_summary = {
            "blockbench_version": "5.2.2",
            "model": bb_path.name,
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
            "roundtrip_outliner_groups": len(rt_outliner.get("groups", [])) if isinstance(rt_outliner, dict) else 0,
            "sheets_count": len(sheets),
            "sheets": sheets,
            "videos_count": len(videos),
            "videos": videos,
        }
        (METRICS_V6_DIR / "v6_spear_blockbench_live_results.json").write_text(json.dumps(bb_live_summary, indent=2), encoding="utf-8")

    return {
        "hygiene": hygiene,
        "fk_rows": fk_rows,
        "obb_rows": obb_rows,
        "bb_live": bb_live_summary,
    }


if __name__ == "__main__":
    summary = run_spear_v6_qa_pipeline(capture_bb_visuals=True)
    print("V6 QA PIPELINE COMPLETE:")
    print(f"  hygiene={summary['hygiene']}")
    print(f"  bb_live ok: check_model={summary['bb_live'].get('check_model')}, roundtrip={summary['bb_live'].get('roundtrip_import_ok')}, sheets={summary['bb_live'].get('sheets_count')}, videos={summary['bb_live'].get('videos_count')}")
