#!/usr/bin/env python3
"""Rodada controlada Frente F (NeoForge 1.21.1 + Photon 2.2.11):
1) Fontes vanilla (10) vs LightObject Photon isolado + particulas vanilla separadas
2) Matriz de sombra OFF / SCREEN / VOXEL em 3 angulos documentados + serie temporal 10 s
3) Condicoes ambientais (dia claro, entardecer, noite, chuva)
"""
from __future__ import annotations

import argparse
import hashlib
import json
import shutil
import statistics
import subprocess
import sys
import threading
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import f2_photon2_runtime_capture as base  # noqa: E402
import trilha_b_photon2_matrix as tb  # noqa: E402

ROUND_ROOT = base.ROOT / "Docs" / "poderes" / "qa" / "antigravity" / "f" / "rodada-20261117-vanilla-shadow-env"
WORLD_NAME = "F2-Photon2-Matrix-20261116"

VANILLA_SOURCES = [
    ("01_torch", "minecraft:torch", "photon:fx_f2v_light_torch", "pedestal"),
    ("02_soul_torch", "minecraft:soul_torch", "photon:fx_f2v_light_soul", "pedestal"),
    ("03_lantern", "minecraft:lantern", "photon:fx_f2v_light_torch", "pedestal"),
    ("04_soul_lantern", "minecraft:soul_lantern", "photon:fx_f2v_light_soul", "pedestal"),
    ("05_redstone_torch", "minecraft:redstone_torch", "photon:fx_f2v_light_redstone", "pedestal"),
    ("06_glowstone", "minecraft:glowstone", "photon:fx_f2v_light_glowstone", "pedestal"),
    ("07_sea_lantern", "minecraft:sea_lantern", "photon:fx_f2v_light_sealantern", "pedestal"),
    ("08_shroomlight", "minecraft:shroomlight", "photon:fx_f2v_light_glowstone", "pedestal"),
    ("09_campfire", "minecraft:campfire[lit=true]", "photon:fx_f2v_light_lava", "pedestal"),
    ("10_lava", "minecraft:lava", "photon:fx_f2v_light_lava", "floor_basin"),
]


def _analyze_rois(png_path: Path, roi_boxes: dict[str, tuple[float, float, float, float]]) -> dict:
    from PIL import Image

    with Image.open(png_path) as im:
        rgb = im.convert("RGB")
        w, h = rgb.size
        rois = {}
        for name, (rx0, ry0, rx1, ry1) in roi_boxes.items():
            crop = rgb.crop((int(w * rx0), int(h * ry0), int(w * rx1), int(h * ry1)))
            px = list(crop.getdata())
            n = max(len(px), 1)
            lumas = sorted(0.299 * r + 0.587 * g + 0.114 * b for r, g, b in px)
            clipped = sum(1 for r, g, b in px if max(r, g, b) >= 245) / n
            rois[name] = {
                "mean_luma": round(sum(lumas) / n, 3),
                "median_luma": round(lumas[n // 2], 3),
                "mean_rgb": [
                    round(sum(r for r, _, _ in px) / n, 2),
                    round(sum(g for _, g, _ in px) / n, 2),
                    round(sum(b for _, _, b in px) / n, 2),
                ],
                "clipped_frac_ge245": round(clipped, 4),
            }
        return {"width": w, "height": h, "rois": rois}


def _aggregate_groups(shots_meta: dict, group_names: list[str], roi_names: list[str]) -> dict:
    agg = {}
    for gname in group_names:
        matched = [v for k, v in shots_meta.items() if f"_{gname}_r" in k or f"_{gname}_t" in k]
        if not matched:
            continue
        agg[gname] = {"n": len(matched), "rois": {}}
        for rname in roi_names:
            lumas = [m["rois"][rname]["mean_luma"] for m in matched]
            clips = [m["rois"][rname]["clipped_frac_ge245"] for m in matched]
            rgbs = [m["rois"][rname]["mean_rgb"] for m in matched]
            agg[gname]["rois"][rname] = {
                "mean_luma_avg": round(sum(lumas) / len(lumas), 3),
                "mean_luma_stdev": round(statistics.stdev(lumas), 4) if len(lumas) > 1 else 0.0,
                "mean_rgb_avg": [round(sum(x[i] for x in rgbs) / len(rgbs), 2) for i in range(3)],
                "clipped_avg": round(sum(clips) / len(clips), 4),
            }
    return agg


def _launch_session(out_dir: Path, shadow_mode: str, ev_prefix: str):
    shots = out_dir / "framebuffer"
    out_dir.mkdir(parents=True, exist_ok=True)
    shots.mkdir(parents=True, exist_ok=True)
    for old in shots.glob("*.png"):
        old.unlink()

    events = []

    def ev(kind, **kw):
        rec = {"t_wall": round(time.time(), 3), "kind": kind, **kw}
        events.append(rec)
        print(f"[{ev_prefix}]", json.dumps(rec, ensure_ascii=False), flush=True)

    base.WORLD = WORLD_NAME
    base.PROFILE.mkdir(parents=True, exist_ok=True)
    base.ensure_options_txt()
    tb.set_shadow_mode(shadow_mode)
    base.create_world_1211(ev)

    command = base.launch_mc()
    log_path = out_dir / "client_console.log"
    logf = open(log_path, "w", encoding="utf-8")
    proc = subprocess.Popen(command, cwd=str(base.PROFILE), stdout=logf, stderr=subprocess.STDOUT)
    ev("client_launched", pid=proc.pid, shadow_mode=shadow_mode, world=WORLD_NAME)
    return shots, events, ev, log_path, logf, proc


def _wait_ready(log_path: Path, proc, ev, out_dir: Path, stop_sampler: threading.Event):
    t0 = time.time()
    joined = False
    while time.time() - t0 < 240:
        time.sleep(2)
        if proc.poll() is not None:
            ev("client_exited_early", code=proc.returncode)
            return None, None
        txt = log_path.read_text(encoding="utf-8", errors="replace")
        if "joined the game" in txt:
            joined = True
            break
    if not joined:
        ev("join_timeout")
        return None, None
    ev("world_joined", seconds=round(time.time() - t0, 1))
    time.sleep(6)
    hwnd, title = base.find_window(proc.pid)
    ev("window", hwnd=hwnd, title=title, pid=proc.pid)
    if not hwnd:
        return None, None
    base.verify_hwnd(hwnd, proc.pid)
    sampler_th = base.start_pid_sampler(proc.pid, out_dir / "process_metrics.csv", stop_sampler)
    return hwnd, sampler_th


def _finalize_session(out_dir: Path, shots: Path, roi_boxes: dict, group_names: list[str], events: list, ev, hwnd, proc, logf, stop_sampler, sampler_th, extra_meta: dict) -> int:
    try:
        stop_sampler.set()
        if sampler_th:
            sampler_th.join(timeout=5)
        if hwnd and proc.poll() is None:
            try:
                base.verify_hwnd(hwnd, proc.pid)
                base.user32.PostMessageW(hwnd, base.WM_CLOSE, 0, 0)
                proc.wait(timeout=25)
            except Exception:
                if proc.poll() is None:
                    proc.terminate()
                    try:
                        proc.wait(timeout=15)
                    except subprocess.TimeoutExpired:
                        proc.kill()
        elif proc.poll() is None:
            proc.terminate()
            try:
                proc.wait(timeout=15)
            except subprocess.TimeoutExpired:
                proc.kill()
    finally:
        ev("client_stopped", code=proc.returncode)
        logf.close()

    mc_log = base.PROFILE / "logs" / "latest.log"
    if mc_log.exists():
        shutil.copy2(mc_log, out_dir / "mc_latest.log")
    cfg = base.PROFILE / "config" / "photon-client.toml"
    if cfg.exists():
        shutil.copy2(cfg, out_dir / "photon-client.toml")

    fx_errs = []
    if mc_log.exists():
        for line in mc_log.read_text(encoding="utf-8", errors="replace").splitlines():
            if "Failed to load fx" in line or "fx_f2v_" in line and ("ERROR" in line or "Exception" in line):
                fx_errs.append(line)

    shots_meta = {}
    for p in sorted(shots.glob("*.png")):
        stats = _analyze_rois(p, roi_boxes)
        shots_meta[p.name] = {
            "path": str(p.relative_to(base.ROOT)),
            "sha256": hashlib.sha256(p.read_bytes()).hexdigest(),
            "bytes": p.stat().st_size,
            **stats,
        }

    aggregate = _aggregate_groups(shots_meta, group_names, list(roi_boxes.keys()))
    manifest = {
        **extra_meta,
        "fx_load_errors_count": len(fx_errs),
        "fx_load_errors": fx_errs,
        "aggregate": aggregate,
        "screenshots": shots_meta,
    }
    (out_dir / "events.json").write_text(json.dumps(events, indent=2), encoding="utf-8")
    (out_dir / "manifest.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    ev("done", shots=len(shots_meta), fx_err=len(fx_errs))
    return 0 if len(fx_errs) == 0 else 1


def run_vanilla_sources() -> int:
    out_dir = ROUND_ROOT / "vanilla_sources"
    roi_boxes = {
        "source_center": (0.44, 0.36, 0.60, 0.66),
        "exposed_wall_right": (0.65, 0.25, 0.90, 0.65),
        "floor_front": (0.35, 0.68, 0.65, 0.85),
        "far_control_top": (0.05, 0.08, 0.25, 0.22),
    }
    shots, events, ev, log_path, logf, proc = _launch_session(out_dir, "VOXEL", "F2-VANILLA")
    stop_sampler = threading.Event()
    hwnd, sampler_th = _wait_ready(log_path, proc, ev, out_dir, stop_sampler)
    group_names = ["00_baseline_off"]
    try:
        if not hwnd:
            return 1
        tb.setup_matrix_chamber(hwnd, proc.pid, ev)
        # Clear previous obstacles near x=2..4 z=0 so source has clean floor & wall view, keep obsidian pedestal at 2 -60 0
        for c_idx, c in enumerate([
            "/fill 4 -60 0 4 -58 2 minecraft:air",
            "/setblock 2 -62 0 minecraft:obsidian",
            "/setblock 2 -61 0 minecraft:white_concrete",
            "/setblock 2 -60 0 minecraft:obsidian",
            "/setblock 2 -59 0 minecraft:air",
        ]):
            base.cmd(hwnd, c, f"prep_{c_idx}", proc.pid, ev)
        time.sleep(0.5)

        idx = 0

        def cap3(gname: str, pre_fn=None):
            nonlocal idx
            group_names.append(gname) if gname not in group_names else None
            for r in range(3):
                if pre_fn:
                    pre_fn(r)
                time.sleep(0.45)
                base.shot(hwnd, shots, f"{idx:03d}_{gname}_r{r}", proc.pid, ev)
                idx += 1

        cap3("00_baseline_off")

        for tag, block_id, fx_id, mode in VANILLA_SOURCES:
            if mode == "pedestal":
                base.cmd(hwnd, f"/setblock 2 -59 0 {block_id}", f"{tag}_van_on", proc.pid, ev)
                time.sleep(0.7)
                cap3(f"{tag}_vanilla")
                base.cmd(hwnd, "/setblock 2 -59 0 minecraft:air", f"{tag}_van_off", proc.pid, ev)
                time.sleep(0.4)

                base.cmd(hwnd, f"/photon fx {fx_id} block 2 -59 0", f"{tag}_pho_on", proc.pid, ev)
                time.sleep(0.7)
                cap3(f"{tag}_photon")
                base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", f"{tag}_pho_off", proc.pid, ev)
                time.sleep(0.4)
            else:
                base.cmd(hwnd, "/setblock 2 -60 0 minecraft:air", f"{tag}_ped_rm", proc.pid, ev)
                base.cmd(hwnd, f"/setblock 2 -61 0 {block_id}", f"{tag}_van_on", proc.pid, ev)
                time.sleep(0.8)
                cap3(f"{tag}_vanilla")
                base.cmd(hwnd, "/setblock 2 -61 0 minecraft:white_concrete", f"{tag}_van_off", proc.pid, ev)
                time.sleep(0.4)

                base.cmd(hwnd, f"/photon fx {fx_id} block 2 -60 0", f"{tag}_pho_on", proc.pid, ev)
                time.sleep(0.7)
                cap3(f"{tag}_photon")
                base.cmd(hwnd, "/photon fx remove block 2 -60 0 true", f"{tag}_pho_off", proc.pid, ev)
                base.cmd(hwnd, "/setblock 2 -60 0 minecraft:obsidian", f"{tag}_ped_restore", proc.pid, ev)
                time.sleep(0.4)

        # Vanilla particles separately
        def _spawn_flame(_r):
            base.cmd(hwnd, "/particle minecraft:flame 2.0 -58.5 0.0 0.04 0.04 0.04 0.002 25 force", "p_flame", proc.pid, ev)

        cap3("11_particle_flame", pre_fn=_spawn_flame)
        time.sleep(1.5)

        def _spawn_soul(_r):
            base.cmd(hwnd, "/particle minecraft:soul_fire_flame 2.0 -58.5 0.0 0.04 0.04 0.04 0.002 25 force", "p_soul", proc.pid, ev)

        cap3("12_particle_soul_flame", pre_fn=_spawn_soul)
        time.sleep(1.5)

        cap3("99_final_cleanup_off")
    finally:
        return _finalize_session(
            out_dir, shots, roi_boxes, group_names, events, ev, hwnd, proc, logf, stop_sampler, sampler_th,
            {"part": "vanilla_sources", "shadow_mode": "VOXEL", "world": WORLD_NAME, "camera": "-3.5 -59.0 -0.5 -88 10"},
        )


def run_shadow_mode(shadow_mode: str) -> int:
    out_dir = ROUND_ROOT / f"shadow_{shadow_mode.lower()}"
    roi_boxes = {
        "shadow_behind_pillar": (0.38, 0.30, 0.48, 0.58),
        "lit_wall_adjacent": (0.65, 0.25, 0.90, 0.65),
        "emitter_zone": (0.25, 0.35, 0.55, 0.65),
        "far_control_top": (0.05, 0.08, 0.25, 0.22),
    }
    shots, events, ev, log_path, logf, proc = _launch_session(out_dir, shadow_mode, f"F2-SH-{shadow_mode}")
    stop_sampler = threading.Event()
    hwnd, sampler_th = _wait_ready(log_path, proc, ev, out_dir, stop_sampler)
    group_names = []
    try:
        if not hwnd:
            return 1
        tb.setup_matrix_chamber(hwnd, proc.pid, ev)
        # Keep only the 1x3 obsidian pillar at (4, -60..-58, -2) for clean shadow measurement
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

        angles = [
            ("01_angle_000_front", "2 -59 -2", "dx=-2, dz=0, d=2.0"),
            ("02_angle_090_right", "4 -59 0", "dx=0, dz=+2, d=2.0"),
            ("03_angle_270_left", "4 -59 -4", "dx=0, dz=-2, d=2.0"),
        ]
        for gname, pos_str, _desc in angles:
            base.cmd(hwnd, f"/photon fx photon:fx_f2v_shadow_probe block {pos_str}", f"{gname}_on", proc.pid, ev)
            time.sleep(0.7)
            cap3(gname)
            base.cmd(hwnd, f"/photon fx remove block {pos_str} true", f"{gname}_off", proc.pid, ev)
            time.sleep(0.4)

        # 10s temporal sequence on angle_000 to verify flicker/ghosting
        group_names.append("04_temporal_angle_000_10s")
        base.cmd(hwnd, "/photon fx photon:fx_f2v_shadow_probe block 2 -59 -2", "temp_on", proc.pid, ev)
        time.sleep(0.7)
        for t_i in range(10):
            base.shot(hwnd, shots, f"{idx:03d}_04_temporal_angle_000_10s_t{t_i}", proc.pid, ev)
            idx += 1
            if t_i < 9:
                time.sleep(1.0)
        base.cmd(hwnd, "/photon fx remove block 2 -59 -2 true", "temp_off", proc.pid, ev)
        time.sleep(0.5)

        cap3("05_cleanup_off")
    finally:
        return _finalize_session(
            out_dir, shots, roi_boxes, group_names, events, ev, hwnd, proc, logf, stop_sampler, sampler_th,
            {
                "part": f"shadow_{shadow_mode.lower()}",
                "shadow_mode": shadow_mode,
                "pillar_pos": [4, -59, -2],
                "probe_fx": "photon:fx_f2v_shadow_probe",
                "intensity": 12.0,
                "range_blocks": 11.0,
                "distance_blocks": 2.0,
                "world": WORLD_NAME,
            },
        )


def run_env_conditions() -> int:
    out_dir = ROUND_ROOT / "env_conditions"
    roi_boxes = {
        "sky_top": (0.30, 0.05, 0.70, 0.22),
        "courtyard_wall": (0.55, 0.28, 0.85, 0.62),
        "courtyard_floor": (0.35, 0.66, 0.65, 0.85),
        "probe_zone": (0.42, 0.35, 0.58, 0.65),
    }
    shots, events, ev, log_path, logf, proc = _launch_session(out_dir, "VOXEL", "F2-ENV")
    stop_sampler = threading.Event()
    hwnd, sampler_th = _wait_ready(log_path, proc, ev, out_dir, stop_sampler)
    group_names = []
    try:
        if not hwnd:
            return 1
        setup_cmds = [
            "/gamemode creative @p",
            "/gamerule doDaylightCycle false",
            "/gamerule doMobSpawning false",
            "/kill @e[type=!minecraft:player]",
            "/fill 20 -61 -6 34 -61 6 minecraft:stone_bricks",
            "/fill 20 -60 -6 34 -50 6 minecraft:air",
            "/fill 32 -60 -5 32 -55 5 minecraft:white_concrete",
            "/fill 28 -60 0 28 -58 0 minecraft:obsidian",
            "/photon_client clear_client_fx_cache",
            "/tp @p 22.5 -59.0 0.5 -88 10",
        ]
        for s_i, c in enumerate(setup_cmds):
            base.cmd(hwnd, c, f"env_setup_{s_i}", proc.pid, ev)
        time.sleep(0.5)

        idx = 0

        def cap3(gname: str):
            nonlocal idx
            group_names.append(gname)
            for r in range(3):
                time.sleep(0.45)
                base.shot(hwnd, shots, f"{idx:03d}_{gname}_r{r}", proc.pid, ev)
                idx += 1

        envs = [
            ("01_daylight", "/time set 6000", "/weather clear", 0.6),
            ("02_dusk", "/time set 12500", "/weather clear", 0.6),
            ("03_night", "/time set 18000", "/weather clear", 0.6),
            ("04_rain_day", "/time set 6000", "/weather rain", 2.5),
        ]
        for env_name, time_cmd, weather_cmd, wait_s in envs:
            base.cmd(hwnd, time_cmd, f"{env_name}_time", proc.pid, ev)
            base.cmd(hwnd, weather_cmd, f"{env_name}_weather", proc.pid, ev)
            time.sleep(wait_s)
            cap3(f"{env_name}_off")
            base.cmd(hwnd, "/photon fx photon:fx_f2v_env_probe block 26 -59 0", f"{env_name}_fx_on", proc.pid, ev)
            time.sleep(0.7)
            cap3(f"{env_name}_photon")
            base.cmd(hwnd, "/photon fx remove block 26 -59 0 true", f"{env_name}_fx_off", proc.pid, ev)
            time.sleep(0.4)

        base.cmd(hwnd, "/weather clear", "cleanup_clear", proc.pid, ev)
        base.cmd(hwnd, "/time set 18000", "cleanup_night", proc.pid, ev)
        time.sleep(0.6)
        cap3("05_cleanup_night_off")
    finally:
        return _finalize_session(
            out_dir, shots, roi_boxes, group_names, events, ev, hwnd, proc, logf, stop_sampler, sampler_th,
            {"part": "env_conditions", "shadow_mode": "VOXEL", "probe_fx": "photon:fx_f2v_env_probe", "world": WORLD_NAME},
        )


def main() -> int:
    parser = argparse.ArgumentParser()
    parser.add_argument("--part", choices=["all", "vanilla", "shadow-off", "shadow-screen", "shadow-voxel", "env"], default="all")
    args = parser.parse_args()
    rc = 0
    try:
        if args.part in ("all", "vanilla"):
            rc |= run_vanilla_sources()
        if args.part in ("all", "shadow-off"):
            rc |= run_shadow_mode("OFF")
        if args.part in ("all", "shadow-screen"):
            rc |= run_shadow_mode("SCREEN")
        if args.part in ("all", "shadow-voxel"):
            rc |= run_shadow_mode("VOXEL")
        if args.part in ("all", "env"):
            rc |= run_env_conditions()
    finally:
        tb.set_shadow_mode("VOXEL")
    return rc


if __name__ == "__main__":
    raise SystemExit(main())
