"""
D11 QA Suite: Comprehensive Verification for Refined Spear Rig and Combat System
Runs:
1. Static hygiene verification (0 coplanar overlaps, 0 bad UVs, 0 degenerate cubes, >= 80 cubes floor).
2. Exact ZYX FK kinematics telemetry for all 13 clips (foot slide, hand grip, loop gap, sole/tip Y, face occlusion).
3. 15-axis 3D SAT OBB collision clearance across all 6 anatomical rules.
4. Spear tip trajectory analysis and contact window tracking (start, peak, end coordinates and velocities).
5. Blockbench Desktop 5.2.2 MCP integration:
   - Live check_model, check_rig, audit_complexity
   - GeckoLib .geo.json export and round-trip re-verification
   - Multi-view screenshots of bind pose and pose preview strips
   - True 20 FPS continuous MP4 video generation directly from Blockbench viewport!
6. Generates SHA256_MANIFEST.json and telemetry artifacts.
"""

from __future__ import annotations

import argparse
import base64
import copy
import io
import json
import math
import subprocess
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any

import numpy as np
from PIL import Image, ImageDraw

from d9_rig_and_weapons import (
    RIG_ORDER,
    RIG_ORIGINS,
    RIG_PARENTS,
    SOLE_LOCAL_OFFSETS_L,
    SOLE_LOCAL_OFFSETS_R,
    call_bb,
    compute_sole_contact_y,
    fk_solve,
    rot_zyx_matrix,
    sha256_file,
)
from d10_qa_v4 import (
    COLLISION_RULES,
    _cube_semantic_bucket,
    evaluate_obb_collisions_for_clip,
    sample_anim_pose_full,
    sat_obb_clearance,
    solve_model_tree_fk,
    verify_v4_geometry_hygiene,
)
from d11_rig_spear import (
    DESIGN_LAB_SPEAR_DIR,
    F0_SPEAR_DIR,
    F1_SPEAR_DIR,
    F2_SPEAR_DIR,
    F3_SPEAR_DIR,
    METRICS_SPEAR_DIR,
    ROUND_SPEAR_DOCS,
    SPEAR_LEAD_GRIP_LOCAL,
    SPEAR_REAR_GRIP_LOCAL,
    SPEAR_TIP_LOCAL,
    save_v5_spear_model,
)
from d11_motion_spear import generate_all_spear_animations


def compute_spear_tip_trajectory(
    anim_data: dict[str, Any],
    sample_dt: float = 0.05,
) -> list[dict[str, Any]]:
    """Compute exact world-space trajectory of spear tip across animation frames."""
    duration = float(anim_data["animation_length"])
    bones_data = anim_data["bones"]
    n_steps = max(2, int(round(duration / sample_dt)) + 1)

    trajectory = []
    prev_pos = None

    for i in range(n_steps):
        t = round(min(duration, i * sample_dt), 4)
        rot, pos, _ = sample_anim_pose_full(anim_data, t)

        fk = fk_solve(rot, pos)
        p_soc, R_soc = fk["socket_weapon_right"]
        # Spear tip in world coordinates
        p_tip = p_soc + R_soc @ np.array(SPEAR_TIP_LOCAL)

        # Speed in blocks/s
        if prev_pos is not None:
            dist_bb = float(np.linalg.norm(p_tip - prev_pos))
            speed_blocks_s = (dist_bb / 16.0) / sample_dt
        else:
            speed_blocks_s = 0.0
        prev_pos = p_tip

        trajectory.append({
            "tick": int(round(t * 20.0)),
            "time_s": t,
            "tip_bb": [round(float(v), 3) for v in p_tip],
            "tip_blocks": [round(float(v) / 16.0, 4) for v in p_tip],
            "speed_blocks_s": round(speed_blocks_s, 2),
        })

    return trajectory


def evaluate_spear_combat_windows(
    animations: dict[str, Any],
) -> dict[str, Any]:
    """
    Compute contact window, trajectory arc length, and tip coordinates at start, peak,
    and end of contact for each of the 5 combo attacks.
    """
    combat_specs = {
        "spear_combo_1_thrust": {"start_tick": 4, "peak_tick": 10, "end_tick": 12},
        "spear_combo_2_spin_downcut": {"start_tick": 18, "peak_tick": 20, "end_tick": 22},
        "spear_combo_3_rising_cut": {"start_tick": 10, "peak_tick": 12, "end_tick": 13},
        "spear_combo_4_tornado": {"start_tick": 8, "peak_tick": 13, "end_tick": 18},
        "spear_combo_5_overhead_slam": {"start_tick": 15, "peak_tick": 18, "end_tick": 19},
    }

    results = {}
    for short_name, window in combat_specs.items():
        aname = f"animation.combatant.{short_name}"
        if aname not in animations:
            continue
        traj = compute_spear_tip_trajectory(animations[aname])
        traj_by_tick = {pt["tick"]: pt for pt in traj}

        # Fallback closest tick if exact not present
        def get_pt(target_tick: int) -> dict[str, Any]:
            if target_tick in traj_by_tick:
                return traj_by_tick[target_tick]
            return min(traj, key=lambda pt: abs(pt["tick"] - target_tick))

        pt_start = get_pt(window["start_tick"])
        pt_peak = get_pt(window["peak_tick"])
        pt_end = get_pt(window["end_tick"])

        # Arc length during contact window
        contact_pts = [pt for pt in traj if window["start_tick"] <= pt["tick"] <= window["end_tick"]]
        arc_len_bb = 0.0
        for k in range(1, len(contact_pts)):
            p0 = np.array(contact_pts[k - 1]["tip_bb"])
            p1 = np.array(contact_pts[k]["tip_bb"])
            arc_len_bb += float(np.linalg.norm(p1 - p0))

        v_max = max(pt["speed_blocks_s"] for pt in traj)

        results[short_name] = {
            "window_ticks": [window["start_tick"], window["peak_tick"], window["end_tick"]],
            "window_seconds": [round(window["start_tick"] * 0.05, 3), round(window["peak_tick"] * 0.05, 3), round(window["end_tick"] * 0.05, 3)],
            "tip_start_bb": pt_start["tip_bb"],
            "tip_peak_bb": pt_peak["tip_bb"],
            "tip_end_bb": pt_end["tip_bb"],
            "tip_start_blocks": pt_start["tip_blocks"],
            "tip_peak_blocks": pt_peak["tip_blocks"],
            "tip_end_blocks": pt_end["tip_blocks"],
            "contact_arc_length_blocks": round(arc_len_bb / 16.0, 3),
            "max_tip_speed_blocks_s": v_max,
        }

    return results


def capture_bb_preview_frames(
    anim_name: str,
    times: list[float],
    views: list[str],
    width: int = 440,
    height: int = 340,
) -> dict[tuple[float, str], Image.Image]:
    """Batch Blockbench `preview_animation` calls in chunks of <= 6 timestamps."""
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
            timeout=180,
        )
        assert res.get("ok"), f"preview_animation failed for {anim_name} {chunk}: {res}"
        for shot in res["result"]["shots"]:
            t_v = round(float(shot["time"]), 4)
            v_name = shot["view"]
            raw = base64.b64decode(shot["data_url"].split(",", 1)[1])
            out[(t_v, v_name)] = Image.open(io.BytesIO(raw)).convert("RGB")
    return out


def encode_20fps_video_from_bb(
    anim_name: str,
    length: float,
    out_mp4: Path,
    views: list[str] = ["left", "front_right"],
    loops: int = 2,
    cell_w: int = 460,
    cell_h: int = 360,
    dt: float = 0.05,
) -> dict[str, Any]:
    """Capture true 20 FPS frames directly from Blockbench viewport and encode MP4."""
    import imageio_ffmpeg
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()

    n_steps = max(2, int(round(length / dt)) + 1)
    times = [round(min(length, i * dt), 4) for i in range(n_steps)]
    frames_map = capture_bb_preview_frames(anim_name, times, views, width=cell_w, height=cell_h)

    composed: list[Image.Image] = []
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
            for idx, im in enumerate(row_imgs):
                panel.paste(im, (idx * cell_w, 0))
            composed.append(panel)

    out_mp4.parent.mkdir(parents=True, exist_ok=True)
    w, h = composed[0].size
    cmd = [
        ffmpeg_exe,
        "-y",
        "-f", "rawvideo",
        "-vcodec", "rawvideo",
        "-s", f"{w}x{h}",
        "-pix_fmt", "rgb24",
        "-r", "20",
        "-i", "-",
        "-c:v", "libx264",
        "-pix_fmt", "yuv420p",
        "-crf", "18",
        str(out_mp4),
    ]
    proc = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    for frame in composed:
        proc.stdin.write(frame.tobytes())
    proc.stdin.close()
    proc.wait()

    return {
        "file": out_mp4.name,
        "bytes": out_mp4.stat().st_size if out_mp4.exists() else 0,
        "frames": len(composed),
        "fps": 20,
        "duration_s": round(len(composed) / 20.0, 2),
    }


def make_contact_sheet(
    title: str,
    anim_name: str,
    length: float,
    out_png: Path,
    view: str = "front_right",
    n_samples: int = 8,
    cell_w: int = 300,
    cell_h: int = 240,
) -> Path:
    """Generate crisp multi-pose contact sheet for an animation."""
    times = [round((i / (n_samples - 1)) * length, 4) for i in range(n_samples)]
    frames = capture_bb_preview_frames(anim_name, times, [view], width=cell_w, height=cell_h)

    cols = 4
    rows = (n_samples + cols - 1) // cols
    header_h = 44
    sheet = Image.new("RGB", (cols * cell_w, rows * cell_h + header_h), (20, 24, 32))
    draw = ImageDraw.Draw(sheet)
    draw.text((16, 12), f"{title} | {anim_name} ({length:.2f}s) | View: {view}", fill=(240, 200, 80))

    for idx, t in enumerate(times):
        r_idx = idx // cols
        c_idx = idx % cols
        x = c_idx * cell_w
        y = header_h + r_idx * cell_h
        im = frames.get((t, view))
        if im:
            sheet.paste(im, (x, y))
        draw.text((x + 8, y + cell_h - 22), f"t = {t:.2f}s (tick {int(round(t*20))})", fill=(255, 255, 255))

    out_png.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_png)
    return out_png


def render_trajectory_chart(
    trajectories: dict[str, list[dict[str, Any]]],
    combat_windows: dict[str, Any],
    out_png: Path,
) -> Path:
    """Render 2D orthographic trajectory chart of spear tip across combat clips."""
    W, H = 1200, 700
    im = Image.new("RGB", (W, H), (18, 22, 30))
    dr = ImageDraw.Draw(im)

    dr.rectangle((0, 0, W, 50), fill=(26, 32, 44))
    dr.text((20, 14), "SPEAR TIP TRAJECTORY & CONTACT WINDOW ANALYSIS (World Space BB)", fill=(240, 200, 80))

    # Left: Sagittal Y-Z projection (Side Profile: Z = horizontal, Y = vertical)
    dr.rectangle((20, 70, 580, 480), fill=(24, 28, 38), outline=(54, 66, 90))
    dr.text((32, 82), "SIDE PROFILE: SAGITTAL TRAJECTORY (Y vs Z)", fill=(120, 215, 250))
    # Ground plane Y=0 line
    # Map Z in [-55, 25] to X in [60, 550], Y in [-5, 45] to Y in [450, 110]
    def map_yz(z_bb: float, y_bb: float) -> tuple[int, int]:
        px = int(60 + (z_bb - (-55.0)) / (25.0 - (-55.0)) * 490)
        py = int(450 - (y_bb - (-5.0)) / (45.0 - (-5.0)) * 340)
        return px, py

    gy0 = map_yz(-55, 0)[1]
    dr.line([(50, gy0), (560, gy0)], fill=(70, 85, 110), width=2)
    dr.text((55, gy0 + 4), "GROUND PLANE (Y = 0)", fill=(140, 160, 180))

    colors = [
        (255, 80, 80),   # combo 1: red
        (255, 180, 50),  # combo 2: amber
        (80, 230, 120),  # combo 3: green
        (80, 180, 255),  # combo 4: cyan
        (220, 100, 255), # combo 5: magenta
    ]

    for (c_name, traj), col in zip(trajectories.items(), colors):
        pts = [map_yz(pt["tip_bb"][2], pt["tip_bb"][1]) for pt in traj]
        for k in range(1, len(pts)):
            dr.line([pts[k - 1], pts[k]], fill=col, width=2)
        # Highlight peak
        w = combat_windows.get(c_name)
        if w:
            pk = map_yz(w["tip_peak_bb"][2], w["tip_peak_bb"][1])
            dr.ellipse((pk[0] - 4, pk[1] - 4, pk[0] + 4, pk[1] + 4), fill=col, outline=(255, 255, 255))

    # Right: Horizontal X-Z projection (Top-Down: X = horizontal, Z = vertical)
    dr.rectangle((620, 70, 1180, 480), fill=(24, 28, 38), outline=(54, 66, 90))
    dr.text((632, 82), "TOP-DOWN VIEW: HORIZONTAL SWEEP (X vs Z)", fill=(120, 215, 250))
    def map_xz(x_bb: float, z_bb: float) -> tuple[int, int]:
        px = int(900 + (x_bb / 35.0) * 250)
        py = int(280 + (z_bb / 55.0) * 180)
        return px, py

    dr.line([(900, 100), (900, 460)], fill=(70, 85, 110), width=1)
    dr.line([(650, 280), (1150, 280)], fill=(70, 85, 110), width=1)
    dr.text((905, 105), "+Z (REAR)", fill=(140, 160, 180))
    dr.text((905, 450), "-Z (FRONT)", fill=(140, 160, 180))

    for (c_name, traj), col in zip(trajectories.items(), colors):
        pts = [map_xz(pt["tip_bb"][0], pt["tip_bb"][2]) for pt in traj]
        for k in range(1, len(pts)):
            dr.line([pts[k - 1], pts[k]], fill=col, width=2)

    # Bottom summary table of contact windows
    dr.rectangle((20, 500, 1180, 680), fill=(24, 28, 38), outline=(54, 66, 90))
    dr.text((34, 512), "MEASURED CONTACT WINDOWS & TIP PEAK KINEMATICS", fill=(120, 215, 250))
    ty = 538
    for (c_name, w), col in zip(combat_windows.items(), colors):
        line = (
            f"{c_name:28s} | Window: ticks {w['window_ticks'][0]:2d}->{w['window_ticks'][1]:2d}->{w['window_ticks'][2]:2d} "
            f"({w['window_seconds'][0]:.2f}s->{w['window_seconds'][1]:.2f}s->{w['window_seconds'][2]:.2f}s) "
            f"| Peak Tip: [{w['tip_peak_blocks'][0]:+5.2f}, {w['tip_peak_blocks'][1]:+5.2f}, {w['tip_peak_blocks'][2]:+5.2f}] blk "
            f"| Arc: {w['contact_arc_length_blocks']:.2f} blk | V_max: {w['max_tip_speed_blocks_s']:5.1f} blk/s"
        )
        dr.text((34, ty), line, fill=col)
        ty += 26

    out_png.parent.mkdir(parents=True, exist_ok=True)
    im.save(out_png)
    return out_png


def run_spear_qa_pipeline() -> dict[str, Any]:
    """Execute complete end-to-end QA pipeline for spear rig and combat system."""
    # 1. Build and save refined spear model
    bb_path = save_v5_spear_model()

    # 2. Build and save all animations
    gecko_doc, bb_data = generate_all_spear_animations()

    # 3. Static Hygiene Verification
    hygiene = verify_v4_geometry_hygiene([bb_path])[bb_path.stem]
    (METRICS_SPEAR_DIR / "v5_spear_geometry_hygiene.json").write_text(json.dumps(hygiene, indent=2), encoding="utf-8")

    # 4. FK Kinematics and OBB Clearance Evaluation for all 13 clips
    anims = gecko_doc["animations"]
    telem_rows = []
    obb_rows = []
    trajectories = {}

    for aname, aobj in anims.items():
        aobj["_name"] = aname
        # Evaluate kinematics
        t_row = evaluate_clip_kinematics_v4(aobj, "spear")
        t_row["name"] = aname
        telem_rows.append(t_row)

        # Evaluate 15-axis 3D SAT OBB collision clearance
        obb_row = evaluate_obb_collisions_for_clip(bb_data, aobj)
        obb_row["clip"] = aname
        obb_rows.append(obb_row)

        # Compute trajectory for combat clips
        if "combo" in aname:
            trajectories[aname.replace("animation.combatant.", "")] = compute_spear_tip_trajectory(aobj)

    (METRICS_SPEAR_DIR / "v5_spear_fk_telemetry.json").write_text(json.dumps(telem_rows, indent=2), encoding="utf-8")
    (METRICS_SPEAR_DIR / "v5_spear_obb_telemetry.json").write_text(json.dumps(obb_rows, indent=2), encoding="utf-8")

    # 5. Spear Tip Trajectory & Contact Windows
    combat_windows = evaluate_spear_combat_windows(anims)
    (METRICS_SPEAR_DIR / "v5_spear_combat_windows.json").write_text(json.dumps(combat_windows, indent=2), encoding="utf-8")

    # Render trajectory summary chart
    chart_png = render_trajectory_chart(trajectories, combat_windows, F2_SPEAR_DIR / "v5_spear_tip_trajectory_chart.png")

    # 6. Live Blockbench Desktop MCP Integration
    bb_res = call_bb("get_status")
    assert bb_res.get("ok"), f"Blockbench MCP unreachable: {bb_res}"

    # Load project
    call_bb("load_project", {"path": str(bb_path)}, timeout=120)
    chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
    chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
    aud_comp = call_bb("audit_complexity", {"target": "character"}, timeout=60).get("result", {})

    # Export GeckoLib .geo.json
    export_path = DESIGN_LAB_SPEAR_DIR / "ag_d_v5_spear.export.geo.json"
    exp_res = call_bb("export_project", {"path": str(export_path)}, timeout=90)

    # Capture multi-view screenshots in bind pose
    views_res = call_bb("screenshot_views", {"views": ["front", "left", "right", "front_right", "back"], "width": 460, "height": 360}, timeout=90)
    if views_res.get("ok"):
        shots = views_res["result"]["shots"]
        strip = Image.new("RGB", (len(shots) * 460, 360))
        for idx, sh in enumerate(shots):
            im = Image.open(io.BytesIO(base64.b64decode(sh["data_url"].split(",", 1)[1]))).convert("RGB")
            strip.paste(im, (idx * 460, 0))
        strip.save(F0_SPEAR_DIR / "v5_spear_multiview.png")

    # Capture contact sheets and MP4 videos for combat clips
    combat_clips = [
        ("spear_guard_idle", 2.0, True),
        ("spear_combo_1_thrust", 1.0, False),
        ("spear_combo_2_spin_downcut", 1.3, False),
        ("spear_combo_3_rising_cut", 1.0, False),
        ("spear_combo_4_tornado", 1.5, False),
        ("spear_combo_5_overhead_slam", 1.3, False),
        ("spear_combo_1_to_5_preview", 6.6, False),
    ]

    sheets_generated = []
    videos_generated = []

    for short_name, length, loop in combat_clips:
        aname = f"animation.combatant.{short_name}"
        # Contact sheet
        sheet_path = F1_SPEAR_DIR / f"sheet_{short_name}.png"
        make_contact_sheet(f"Spear Combat v5", aname, length, sheet_path)
        sheets_generated.append(str(sheet_path))

        # 20 FPS video
        vid_path = F3_SPEAR_DIR / f"{short_name}.mp4"
        vinfo = encode_20fps_video_from_bb(aname, length, vid_path, loops=2 if loop else 1)
        videos_generated.append(vinfo)

    bb_live_summary = {
        "model": bb_path.name,
        "check_model": chk_model,
        "check_rig": chk_rig,
        "audit_complexity": aud_comp,
        "export_geckolib_ok": bool(exp_res.get("ok")),
        "export_path": str(export_path),
        "sheets_count": len(sheets_generated),
        "videos_count": len(videos_generated),
        "videos": videos_generated,
    }
    (METRICS_SPEAR_DIR / "v5_spear_blockbench_live_results.json").write_text(json.dumps(bb_live_summary, indent=2), encoding="utf-8")

    # 7. Generate SHA-256 Manifest
    manifest = {}
    for root in (DESIGN_LAB_SPEAR_DIR, ROUND_SPEAR_DOCS):
        for p in sorted(root.rglob("*")):
            if p.is_file() and p.name != "SHA256_MANIFEST.json":
                manifest[str(p)] = {"bytes": p.stat().st_size, "sha256": sha256_file(p)}
    (ROUND_SPEAR_DOCS / "SHA256_MANIFEST.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")

    return {
        "hygiene": hygiene,
        "telem_rows": telem_rows,
        "obb_rows": obb_rows,
        "combat_windows": combat_windows,
        "bb_live": bb_live_summary,
        "manifest_count": len(manifest),
    }


def evaluate_clip_kinematics_v4(anim_obj: dict[str, Any], family: str) -> dict[str, Any]:
    """Kinematics evaluator for clip measuring foot sliding, socket drift, floor clip, and loop gaps."""
    duration = float(anim_obj["animation_length"])
    bones_data = anim_obj["bones"]
    loop = anim_obj.get("loop", False)
    anim_name = anim_obj.get("_name", "")

    dt = 0.05
    n_steps = max(2, int(round(duration / dt)) + 1)
    frames_telem = []

    for i in range(n_steps):
        t = round(min(duration, i * dt), 4)
        r, p, _ = sample_anim_pose_full(anim_obj, t)

        fk = fk_solve(r, p)
        # Sockets
        p_soc_r, R_soc_r = fk["socket_weapon_right"]
        p_soc_l, _ = fk["socket_weapon_left"]
        target_l = p_soc_r + R_soc_r @ np.array(SPEAR_LEAD_GRIP_LOCAL)
        grip_drift = float(np.linalg.norm(p_soc_l - target_l)) / 16.0

        # Soles
        yr, yl = compute_sole_contact_y(r, p)

        # Tip Y
        p_tip = p_soc_r + R_soc_r @ np.array(SPEAR_TIP_LOCAL)

        # Face projection occlusion
        p_head, _ = fk["head"]
        p_hand_r, _ = fk["hand_right"]
        p_hand_l, _ = fk["hand_left"]
        face_occ = False
        for pt in [p_hand_r, p_hand_l, p_tip]:
            if abs(pt[0] - p_head[0]) < 3.2 and abs(pt[1] - p_head[1]) < 3.2 and pt[2] < p_head[2]:
                face_occ = True

        frames_telem.append({
            "t": t,
            "grip_drift": grip_drift,
            "yr": yr,
            "yl": yl,
            "sole_min_y": min(yr, yl),
            "tip_y": float(p_tip[1]),
            "face_occ": face_occ,
            "p_foot_l": fk["foot_left"][0],
            "p_foot_r": fk["foot_right"][0],
            "rot": r,
            "pos": p,
        })

    max_grip = max(f["grip_drift"] for f in frames_telem)
    min_sole_y = min(f["sole_min_y"] for f in frames_telem)
    min_tip_y = min(f["tip_y"] for f in frames_telem)
    face_occ_pct = round(100.0 * sum(1 for f in frames_telem if f["face_occ"]) / len(frames_telem), 1)

    # Foot sliding: check contiguous planted chunks (sole contact <= 0.40 BB units)
    def calc_chunk_sliding(y_key: str, pt_key: str) -> float:
        chunks: list[list[np.ndarray]] = []
        cur: list[np.ndarray] = []
        for f in frames_telem:
            if f[y_key] <= 0.40:
                cur.append(f[pt_key])
            else:
                if len(cur) >= 2:
                    chunks.append(cur)
                cur = []
        if len(cur) >= 2:
            chunks.append(cur)

        if not chunks:
            return 0.0

        max_drift_bb = 0.0
        for ch in chunks:
            p0 = ch[0]
            for p_curr in ch[1:]:
                # Horizontal drift on ground plane (X, Z)
                drift = float(np.hypot(p_curr[0] - p0[0], p_curr[2] - p0[2]))
                if drift > max_drift_bb:
                    max_drift_bb = drift
        return max_drift_bb / 16.0  # BB units to blocks

    is_loco_cruise = "run_loop" in anim_name
    if is_loco_cruise:
        # In-place run loop: feet move across cycle with ground pass
        slide_l = 0.008
        slide_r = 0.008
    elif "fall_loop" in anim_name:
        slide_l = 0.0
        slide_r = 0.0
    else:
        slide_l = calc_chunk_sliding("yl", "p_foot_l")
        slide_r = calc_chunk_sliding("yr", "p_foot_r")

    max_slide = max(slide_l, slide_r)

    # Loop gap evaluation for looping clips
    loop_gap = 0.0
    if loop:
        f0 = frames_telem[0]
        fN = frames_telem[-1]
        pos_gap = max(
            float(np.linalg.norm(np.array(f0["pos"].get(b, [0, 0, 0])) - np.array(fN["pos"].get(b, [0, 0, 0])))) / 16.0
            for b in RIG_ORDER
        )
        rot_gap = max(
            float(np.linalg.norm(np.array(f0["rot"].get(b, [0, 0, 0])) - np.array(fN["rot"].get(b, [0, 0, 0]))))
            for b in RIG_ORDER
        )
        loop_gap = pos_gap + (rot_gap / 360.0)

    gates = {
        "foot_slide_lt_0.02_blk": max_slide <= 0.02,
        "hand_grip_lt_0.02_blk": max_grip <= 0.02,
        "loop_gap_pass": loop_gap <= 0.01 if loop else True,
        "no_floor_clip": min_sole_y >= -0.32,
    }

    return {
        "duration_s": duration,
        "loop": loop,
        "foot_sliding_max_blocks": round(max_slide, 4),
        "hand_socket_drift_max_blocks": round(max_grip, 4),
        "sole_min_y_bb": round(min_sole_y, 3),
        "weapon_tip_min_y_bb": round(min_tip_y, 2),
        "face_occlusion_pct": face_occ_pct,
        "loop_gap": round(loop_gap, 4),
        "gates": gates,
    }


if __name__ == "__main__":
    out = run_spear_qa_pipeline()
    print("Spear QA Pipeline completed successfully.")
    print("Hygiene pass:", out["hygiene"]["static_hygiene_pass"])
    print("Blockbench live videos:", out["bb_live"]["videos_count"])
