#!/usr/bin/env python3
"""Ensaio de viabilidade Frente F: Raio solar simulado com Spot + Sombra + Volumetria (Photon 2.2.11 / NeoForge 1.21.1)."""
from __future__ import annotations

import json
import sys
import threading
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import f2_photon2_runtime_capture as base  # noqa: E402
import f2_photon2_vanilla_shadow_env_capture as vse  # noqa: E402
import trilha_b_photon2_matrix as tb  # noqa: E402

OUT_DIR = base.ROOT / "Docs" / "poderes" / "qa" / "antigravity" / "f" / "rodada-20261117-sunbeam" / "sunbeam_probe"
WORLD_NAME = "F2-Photon2-Matrix-20261116"


def run_sunbeam() -> int:
    roi_boxes = {
        "horizon_beam": (0.42, 0.30, 0.62, 0.56),
        "shaded_wall": (0.72, 0.25, 0.94, 0.62),
        "oak_leaves": (0.26, 0.28, 0.46, 0.52),
        "water_surface": (0.35, 0.68, 0.72, 0.88),
        "far_control_top": (0.05, 0.05, 0.22, 0.20),
    }
    shots, events, ev, log_path, logf, proc = vse._launch_session(OUT_DIR, "VOXEL", "F2-SUNBEAM")
    stop_sampler = threading.Event()
    hwnd, sampler_th = vse._wait_ready(log_path, proc, ev, OUT_DIR, stop_sampler)
    group_names = []
    try:
        if not hwnd:
            return 1
        setup_cmds = [
            "/gamemode creative @p",
            "/gamerule doDaylightCycle false",
            "/gamerule doMobSpawning false",
            "/weather clear",
            "/time set 23200",
            "/kill @e[type=!minecraft:player]",
            # Base terrain
            "/fill 50 -62 -12 76 -62 12 minecraft:obsidian",
            "/fill 50 -61 -12 76 -61 12 minecraft:stone_bricks",
            "/fill 50 -60 -12 76 -40 12 minecraft:air",
            # Water pool in foreground/midground
            "/fill 58 -61 -2 68 -61 4 minecraft:water",
            # Mountain horizon wall with narrow gap at z=-1..1
            "/fill 74 -60 -12 75 -42 12 minecraft:deepslate",
            "/fill 74 -58 -1 75 -42 1 minecraft:air",
            # Foreground oak tree
            "/fill 65 -60 -2 65 -56 -2 minecraft:oak_log",
            "/fill 63 -56 -4 67 -54 0 minecraft:oak_leaves[persistent=true]",
            "/fill 64 -53 -3 66 -53 -1 minecraft:oak_leaves[persistent=true]",
            "/photon_client clear_client_fx_cache",
            "/tp @p 53.5 -57.5 1.5 -86 2",
        ]
        for s_i, c in enumerate(setup_cmds):
            base.cmd(hwnd, c, f"sun_setup_{s_i:02d}", proc.pid, ev)
        time.sleep(1.0)

        idx = 0

        def cap3(gname: str):
            nonlocal idx
            group_names.append(gname)
            for r in range(3):
                time.sleep(0.45)
                base.shot(hwnd, shots, f"{idx:03d}_{gname}_r{r}", proc.pid, ev)
                idx += 1

        # A: Vanilla sunrise without Photon FX
        cap3("A_sunrise_vanilla_off")

        # B: Vanilla sunrise + Spot Photon with shadow (volumetric OFF)
        base.cmd(hwnd, "/photon fx photon:fx_f2v_sun_spot_shadow block 74 -53 0", "spot_b_on", proc.pid, ev)
        time.sleep(0.9)
        cap3("B_sunrise_spot_shadow")
        base.cmd(hwnd, "/photon fx remove block 74 -53 0 true", "spot_b_off", proc.pid, ev)
        time.sleep(0.5)

        # C: Vanilla sunrise + Spot Photon with shadow + volumetric
        base.cmd(hwnd, "/photon fx photon:fx_f2v_sun_spot_volumetric block 74 -53 0", "spot_c_on", proc.pid, ev)
        time.sleep(0.9)
        cap3("C_sunrise_spot_volumetric")

        # 10s temporal sequence on C
        group_names.append("C_temporal_10s")
        for t_i in range(10):
            base.shot(hwnd, shots, f"{idx:03d}_C_temporal_10s_t{t_i}", proc.pid, ev)
            idx += 1
            if t_i < 9:
                time.sleep(1.0)

        base.cmd(hwnd, "/photon fx remove block 74 -53 0 true", "spot_c_off", proc.pid, ev)
        time.sleep(0.6)

        # D: Cleanup without FX
        cap3("D_cleanup_off")
    finally:
        tb.set_shadow_mode("VOXEL")
        return vse._finalize_session(
            OUT_DIR,
            shots,
            roi_boxes,
            group_names,
            events,
            ev,
            hwnd,
            proc,
            logf,
            stop_sampler,
            sampler_th,
            {
                "part": "sunbeam_probe",
                "shadow_mode": "VOXEL",
                "world": WORLD_NAME,
                "world_time": 23200,
                "camera": "53.5 -57.5 1.5 -86 2",
                "spot_block_pos": [74, -53, 0],
                "spot_direction": [-14.0, -7.0, -1.0],
                "spot_inner_angle": 14.0,
                "spot_outer_angle": 28.0,
                "spot_intensity": 24.0,
                "spot_range_blocks": 28.0,
                "spot_volumetric_strength": 0.95,
            },
        )


if __name__ == "__main__":
    raise SystemExit(run_sunbeam())
