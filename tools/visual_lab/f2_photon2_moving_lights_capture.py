#!/usr/bin/env python3
"""Rodada Frente F — Luzes Dinamicas Locais em Movimento (Photon 2.2.11 / NeoForge 1.21.1):
1) Matriz causal (particula emissiva vs LightObject vs litParticles vs LightEmission)
2) Movimento em velocidades progressivas (lento 0.6 b/s, rapido 2.4 b/s, trail 1.6 b/s) + sombras OFF vs VOXEL + serie >=10s
3) A/B 3x30s (CPU, Memoria, /debug TPS; PresentMon ausente -> GPU/frametime marcado como NAO MEDIDO)
"""
from __future__ import annotations

import argparse
import json
import statistics
import sys
import threading
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import f2_photon2_runtime_capture as base  # noqa: E402
import f2_photon2_vanilla_shadow_env_capture as vse  # noqa: E402
import trilha_b_photon2_matrix as tb  # noqa: E402

ROUND_ROOT = base.ROOT / "Docs" / "poderes" / "qa" / "antigravity" / "f" / "rodada-20261117-moving-lights"
WORLD_NAME = "F2-Photon2-Matrix-20261116"

ROI_BOXES = {
    "particle_core": (0.45, 0.40, 0.56, 0.54),
    "particle_halo": (0.40, 0.33, 0.62, 0.60),
    "prev_pos_left": (0.18, 0.35, 0.38, 0.65),
    "curr_pos_right": (0.62, 0.35, 0.82, 0.65),
    "shadow_behind_pillar": (0.36, 0.30, 0.47, 0.56),
    "exposed_wall_right": (0.72, 0.25, 0.94, 0.62),
    "far_control_top": (0.05, 0.08, 0.22, 0.22),
}


def _summon_proj(hwnd, pid: int, ev, tag: str, x: float, y: float, z: float, mz: float = 0.0):
    base.cmd(hwnd, f"/kill @e[tag={tag}]", f"kill_{tag}", pid, ev)
    nbt = f'{{NoGravity:1b,Invisible:1b,Marker:1b,Tags:["{tag}"],Motion:[0.0d,0.0d,{mz}d]}}'
    base.cmd(hwnd, f"/summon minecraft:armor_stand {x} {y} {z} {nbt}", f"summon_{tag}", pid, ev)


def run_causal() -> int:
    out_dir = ROUND_ROOT / "causal_matrix"
    shots, events, ev, log_path, logf, proc = vse._launch_session(out_dir, "VOXEL", "F2-DYN-CAUSAL")
    stop_sampler = threading.Event()
    hwnd, sampler_th = vse._wait_ready(log_path, proc, ev, out_dir, stop_sampler)
    group_names = []
    try:
        if not hwnd:
            return 1
        tb.setup_matrix_chamber(hwnd, proc.pid, ev)
        base.cmd(hwnd, "/fill 4 -60 0 4 -58 3 minecraft:air", "clear_side_props", proc.pid, ev)
        time.sleep(0.5)

        idx = 0

        def cap3(gname: str):
            nonlocal idx
            group_names.append(gname)
            for r in range(3):
                time.sleep(0.45)
                base.shot(hwnd, shots, f"{idx:03d}_{gname}_r{r}", proc.pid, ev)
                idx += 1

        cap3("00_baseline_off")

        # 1. Emissive particle without LightObject
        base.cmd(hwnd, "/photon fx photon:fx_f2dyn_proj_emissive_only block 2 -59 0", "c1_on", proc.pid, ev)
        time.sleep(0.7)
        cap3("01_emissive_only")
        base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "c1_off", proc.pid, ev)
        time.sleep(0.4)

        # 2. LightObject without emissive particle
        base.cmd(hwnd, "/photon fx photon:fx_f2dyn_proj_light_only block 2 -59 0", "c2_on", proc.pid, ev)
        time.sleep(0.7)
        cap3("02_light_only")
        base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "c2_off", proc.pid, ev)
        time.sleep(0.4)

        # 3. litParticles OFF vs ON under same LightObject
        base.cmd(hwnd, "/photon fx photon:fx_f2dyn_proj_light_only block 2 -59 -1", "c3_light_on", proc.pid, ev)
        base.cmd(hwnd, "/photon fx photon:fx_f2dyn_lit_receiver_off block 2 -59 0", "c3_recv_off_on", proc.pid, ev)
        time.sleep(0.8)
        cap3("03_lit_recv_off_under_light")
        base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "c3_recv_off_rm", proc.pid, ev)
        time.sleep(0.3)

        base.cmd(hwnd, "/photon fx photon:fx_f2dyn_lit_receiver_on block 2 -59 0", "c4_recv_on_on", proc.pid, ev)
        time.sleep(0.8)
        cap3("04_lit_recv_on_under_light")
        base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "c4_recv_on_rm", proc.pid, ev)
        base.cmd(hwnd, "/photon fx remove block 2 -59 -1 true", "c4_light_rm", proc.pid, ev)
        time.sleep(0.4)

        # 4. Particle Emitter Light Emission OFF vs ON
        base.cmd(hwnd, "/photon fx photon:fx_f2dyn_emitter_light_emission_off block 2 -59 0", "c5_le_off_on", proc.pid, ev)
        time.sleep(0.9)
        cap3("05_light_emission_off")
        base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "c5_le_off_rm", proc.pid, ev)
        time.sleep(0.4)

        base.cmd(hwnd, "/photon fx photon:fx_f2dyn_emitter_light_emission_on block 2 -59 0", "c6_le_on_on", proc.pid, ev)
        time.sleep(0.9)
        cap3("06_light_emission_on")
        base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "c6_le_on_rm", proc.pid, ev)
        time.sleep(0.4)

        # 5. Static Prototype A (attached shadow VOXEL) near pillar
        base.cmd(hwnd, "/photon fx photon:fx_f2dyn_proj_attached_shadow block 2 -59 -2", "c7_static_on", proc.pid, ev)
        time.sleep(0.8)
        cap3("07_static_attached_shadow_voxel")
        base.cmd(hwnd, "/photon fx remove block 2 -59 -2 true", "c7_static_rm", proc.pid, ev)
        time.sleep(0.4)

        cap3("08_cleanup_post_causal")
    finally:
        tb.set_shadow_mode("VOXEL")
        return vse._finalize_session(
            out_dir, shots, ROI_BOXES, group_names, events, ev, hwnd, proc, logf, stop_sampler, sampler_th,
            {"part": "causal_matrix", "shadow_mode": "VOXEL", "world": WORLD_NAME},
        )


def run_motion() -> int:
    out_dir = ROUND_ROOT / "motion_matrix"
    shots, events, ev, log_path, logf, proc = vse._launch_session(out_dir, "VOXEL", "F2-DYN-MOTION")
    stop_sampler = threading.Event()
    hwnd, sampler_th = vse._wait_ready(log_path, proc, ev, out_dir, stop_sampler)
    group_names = []
    try:
        if not hwnd:
            return 1
        tb.setup_matrix_chamber(hwnd, proc.pid, ev)
        base.cmd(hwnd, "/fill 4 -60 0 4 -58 3 minecraft:air", "clear_side_props", proc.pid, ev)
        time.sleep(0.5)

        idx = 0

        def cap3(gname: str):
            nonlocal idx
            group_names.append(gname)
            for r in range(3):
                time.sleep(0.45)
                base.shot(hwnd, shots, f"{idx:03d}_{gname}_r{r}", proc.pid, ev)
                idx += 1

        cap3("00_baseline_off")

        # Slow motion (0.65 b/s via deterministic /tp) with VOXEL shadow (10s temporal)
        group_names.append("01_slow_voxel_10s")
        _summon_proj(hwnd, proc.pid, ev, "f2_dyn_proj", 2.0, -59.0, -3.5, mz=0.0)
        base.cmd(hwnd, "/photon fx photon:fx_f2dyn_proj_attached_shadow entity @e[tag=f2_dyn_proj,limit=1]", "m1_on", proc.pid, ev)
        time.sleep(0.4)
        for t_i in range(11):
            z_cur = round(-3.5 + 0.65 * t_i, 2)
            base.cmd(hwnd, f"/tp @e[tag=f2_dyn_proj,limit=1] 2.0 -59.0 {z_cur}", f"m1_tp_{t_i}", proc.pid, ev)
            time.sleep(0.15)
            base.shot(hwnd, shots, f"{idx:03d}_01_slow_voxel_10s_t{t_i}", proc.pid, ev)
            idx += 1
            if t_i < 10:
                time.sleep(0.85)
        base.cmd(hwnd, "/photon fx remove entity @e[tag=f2_dyn_proj,limit=1] true", "m1_off", proc.pid, ev)
        base.cmd(hwnd, "/kill @e[tag=f2_dyn_proj]", "m1_kill", proc.pid, ev)
        time.sleep(0.5)

        # Fast motion (3.5 b/step ping-pong over 10s) with VOXEL shadow
        group_names.append("02_fast_voxel_10s")
        _summon_proj(hwnd, proc.pid, ev, "f2_dyn_proj", 2.0, -59.0, -3.5, mz=0.0)
        base.cmd(hwnd, "/photon fx photon:fx_f2dyn_proj_attached_shadow entity @e[tag=f2_dyn_proj,limit=1]", "m2_on", proc.pid, ev)
        time.sleep(0.3)
        fast_zs = [-3.5, 0.0, 3.5, 0.0, -3.5, 0.0, 3.5, 0.0, -3.5, 0.0, 3.5]
        for t_i, z_cur in enumerate(fast_zs):
            base.cmd(hwnd, f"/tp @e[tag=f2_dyn_proj,limit=1] 2.0 -59.0 {z_cur}", f"m2_tp_{t_i}", proc.pid, ev)
            time.sleep(0.15)
            base.shot(hwnd, shots, f"{idx:03d}_02_fast_voxel_10s_t{t_i}", proc.pid, ev)
            idx += 1
            if t_i < 10:
                time.sleep(0.85)
        base.cmd(hwnd, "/photon fx remove entity @e[tag=f2_dyn_proj,limit=1] true", "m2_off", proc.pid, ev)
        base.cmd(hwnd, "/kill @e[tag=f2_dyn_proj]", "m2_kill", proc.pid, ev)
        time.sleep(0.5)

        # Slow motion (0.65 b/s) with shadow OFF (castShadows=false) for OFF vs VOXEL moving comparison
        group_names.append("03_slow_noshadow_10s")
        _summon_proj(hwnd, proc.pid, ev, "f2_dyn_proj", 2.0, -59.0, -3.5, mz=0.0)
        base.cmd(hwnd, "/photon fx photon:fx_f2dyn_proj_attached_noshadow entity @e[tag=f2_dyn_proj,limit=1]", "m3_on", proc.pid, ev)
        time.sleep(0.4)
        for t_i in range(11):
            z_cur = round(-3.5 + 0.65 * t_i, 2)
            base.cmd(hwnd, f"/tp @e[tag=f2_dyn_proj,limit=1] 2.0 -59.0 {z_cur}", f"m3_tp_{t_i}", proc.pid, ev)
            time.sleep(0.15)
            base.shot(hwnd, shots, f"{idx:03d}_03_slow_noshadow_10s_t{t_i}", proc.pid, ev)
            idx += 1
            if t_i < 10:
                time.sleep(0.85)
        base.cmd(hwnd, "/photon fx remove entity @e[tag=f2_dyn_proj,limit=1] true", "m3_off", proc.pid, ev)
        base.cmd(hwnd, "/kill @e[tag=f2_dyn_proj]", "m3_kill", proc.pid, ev)
        time.sleep(0.5)

        # Prototype D: Trail visual + separate local LightObject moving at 0.65 b/s
        group_names.append("04_trail_plus_light_10s")
        _summon_proj(hwnd, proc.pid, ev, "f2_dyn_proj", 2.0, -59.0, -3.5, mz=0.0)
        base.cmd(hwnd, "/photon fx photon:fx_f2dyn_trail_visual entity @e[tag=f2_dyn_proj,limit=1]", "m4_on", proc.pid, ev)
        time.sleep(0.3)
        for t_i in range(11):
            z_cur = round(-3.5 + 0.65 * t_i, 2)
            base.cmd(hwnd, f"/tp @e[tag=f2_dyn_proj,limit=1] 2.0 -59.0 {z_cur}", f"m4_tp_{t_i}", proc.pid, ev)
            time.sleep(0.15)
            base.shot(hwnd, shots, f"{idx:03d}_04_trail_plus_light_10s_t{t_i}", proc.pid, ev)
            idx += 1
            if t_i < 10:
                time.sleep(0.85)
        base.cmd(hwnd, "/photon fx remove entity @e[tag=f2_dyn_proj,limit=1] true", "m4_off", proc.pid, ev)
        base.cmd(hwnd, "/kill @e[tag=f2_dyn_proj]", "m4_kill", proc.pid, ev)
        time.sleep(0.5)

        cap3("05_cleanup_post_motion")
    finally:
        tb.set_shadow_mode("VOXEL")
        return vse._finalize_session(
            out_dir, shots, ROI_BOXES, group_names, events, ev, hwnd, proc, logf, stop_sampler, sampler_th,
            {"part": "motion_matrix", "shadow_mode": "VOXEL", "world": WORLD_NAME},
        )


def run_perf30() -> int:
    """3x30s A/B for CPU, Working Set, Private Memory, and /debug TPS (GPU/PresentMon = NAO MEDIDO)."""
    out_dir = ROUND_ROOT / "perf30_moving"
    out_dir.mkdir(parents=True, exist_ok=True)
    shots = out_dir / "framebuffer"
    shots.mkdir(parents=True, exist_ok=True)
    shots_dummy, events, ev, log_path, logf, proc = vse._launch_session(out_dir, "VOXEL", "F2-DYN-PERF30")
    stop_sampler = threading.Event()
    hwnd, sampler_th = vse._wait_ready(log_path, proc, ev, out_dir, stop_sampler)
    perf_rows = []
    try:
        if not hwnd:
            return 1
        tb.setup_matrix_chamber(hwnd, proc.pid, ev)
        base.cmd(hwnd, "/fill 4 -60 0 4 -58 3 minecraft:air", "clear_side_props", proc.pid, ev)
        time.sleep(2.0)  # warm-up

        def measure_window(cond: str, w_idx: int):
            t0 = time.time()
            time.sleep(30.0)
            t1 = time.time()
            perf_rows.append({"condition": cond, "window": w_idx, "t_start": round(t0, 3), "t_end": round(t1, 3), "duration_s": round(t1 - t0, 3)})

        def run_cond(cond: str, count: int, fx_id: str | None):
            if fx_id and count > 0:
                for i in range(count):
                    tag = f"f2_p_{i}"
                    z0 = -3.0 + (i % 4) * 1.5
                    _summon_proj(hwnd, proc.pid, ev, tag, 2.0, -59.0, z0, mz=0.04)
                    base.cmd(hwnd, f"/photon fx {fx_id} entity @e[tag={tag},limit=1]", f"{cond}_on_{i}", proc.pid, ev)
            time.sleep(1.5)
            base.cmd(hwnd, "/debug start", f"{cond}_dbg_start", proc.pid, ev)
            for w in range(3):
                if fx_id and count > 0:
                    for i in range(count):
                        tag = f"f2_p_{i}"
                        z0 = -3.0 + (i % 4) * 1.5
                        base.cmd(hwnd, f"/tp @e[tag={tag},limit=1] 2.0 -59.0 {z0}", f"{cond}_rst_{w}_{i}", proc.pid, ev)
                        base.cmd(hwnd, f"/data merge entity @e[tag={tag},limit=1] {{Motion:[0.0d,0.0d,0.04d]}}", f"{cond}_mot_{w}_{i}", proc.pid, ev)
                measure_window(cond, w)
            base.cmd(hwnd, "/debug stop", f"{cond}_dbg_stop", proc.pid, ev)
            base.shot(hwnd, shots, f"{cond}_end", proc.pid, ev)
            if fx_id and count > 0:
                for i in range(count):
                    tag = f"f2_p_{i}"
                    base.cmd(hwnd, f"/photon fx remove entity @e[tag={tag},limit=1] true", f"{cond}_off_{i}", proc.pid, ev)
                    base.cmd(hwnd, f"/kill @e[tag={tag}]", f"{cond}_kill_{i}", proc.pid, ev)
            time.sleep(1.0)

        run_cond("00_baseline_off", 0, None)
        run_cond("01_1_moving_noshadow", 1, "photon:fx_f2dyn_proj_attached_noshadow")
        run_cond("02_1_moving_voxel_shadow", 1, "photon:fx_f2dyn_proj_attached_shadow")
        run_cond("03_4_moving_voxel_shadow", 4, "photon:fx_f2dyn_proj_attached_shadow")
        run_cond("04_8_moving_voxel_shadow", 8, "photon:fx_f2dyn_proj_attached_shadow")
    finally:
        tb.set_shadow_mode("VOXEL")
        rc = vse._finalize_session(
            out_dir, shots_dummy, ROI_BOXES, [], events, ev, hwnd, proc, logf, stop_sampler, sampler_th,
            {
                "part": "perf30_moving",
                "shadow_mode": "VOXEL",
                "presentmon": "NOT_INSTALLED_NAO_MEDIDO",
                "windows": perf_rows,
                "world": WORLD_NAME,
            },
        )
        # Compute per-condition CPU/Mem averages from process_metrics.csv
        csv_path = out_dir / "process_metrics.csv"
        if csv_path.exists():
            import csv
            samples = list(csv.DictReader(csv_path.open(encoding="utf-8")))
            summary = {}
            for cond in sorted({r["condition"] for r in perf_rows}):
                wins = [r for r in perf_rows if r["condition"] == cond]
                cpus, wss, privs = [], [], []
                for w in wins:
                    for s in samples:
                        ts = float(s.get("t_wall") or s.get("timestamp") or 0)
                        if w["t_start"] <= ts <= w["t_end"]:
                            cpus.append(float(s["cpu_pct_total_cores"]))
                            wss.append(float(s["working_set_mb"]))
                            privs.append(float(s["private_mb"]))
                summary[cond] = {
                    "samples": len(cpus),
                    "cpu_avg_pct": round(sum(cpus) / len(cpus), 2) if cpus else None,
                    "ws_avg_mb": round(sum(wss) / len(wss), 2) if wss else None,
                    "private_avg_mb": round(sum(privs) / len(privs), 2) if privs else None,
                }
            (out_dir / "perf_summary.json").write_text(json.dumps({"windows": perf_rows, "summary": summary, "presentmon_ms_between_presents": "NAO_MEDIDO", "gpu_time": "NAO_MEDIDO"}, indent=2), encoding="utf-8")
        return rc


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--part", choices=["all", "causal", "motion", "perf30"], default="all")
    args = parser.parse_args()
    rc = 0
    if args.part in ("all", "causal"):
        rc |= run_causal()
    if args.part in ("all", "motion"):
        rc |= run_motion()
    if args.part in ("all", "perf30"):
        rc |= run_perf30()
    return rc


if __name__ == "__main__":
    raise SystemExit(main())
