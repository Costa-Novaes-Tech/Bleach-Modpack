#!/usr/bin/env python3
"""Trilha B — Matriz causal Photon 2.2.11 (NeoForge 1.21.1): emissividade vs luz vs particula lit vs cores vs sombras OFF/SCREEN/VOXEL."""
from __future__ import annotations

import argparse
import json
import re
import shutil
import subprocess
import sys
import threading
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import f2_photon2_runtime_capture as base  # noqa: E402
import trilha_a_shimmer_lab as ta  # noqa: E402

ROUND_BASE = base.ROOT / "Docs" / "poderes" / "qa" / "antigravity" / "f" / "rodada-20261116-shimmer-photon"
WORLD_NAME = "F2-Photon2-Matrix-20261116"


def set_shadow_mode(mode: str):
    cfg = base.PROFILE / "config" / "photon-client.toml"
    if cfg.exists():
        txt = cfg.read_text(encoding="utf-8")
        txt = re.sub(r'shadow_mode\s*=\s*"[^"]+"', f'shadow_mode = "{mode}"', txt)
        cfg.write_text(txt, encoding="utf-8")


def setup_matrix_chamber(hwnd, proc_pid, ev):
    cmds = [
        "/gamemode creative @p",
        "/time set 18000",
        "/weather clear",
        "/gamerule doDaylightCycle false",
        "/gamerule doMobSpawning false",
        "/kill @e[type=!minecraft:player]",
        "/fill -6 -61 -7 9 -52 7 minecraft:obsidian hollow",
        "/fill -5 -60 -6 8 -53 6 minecraft:air",
        "/fill -5 -61 -5 8 -61 5 minecraft:white_concrete",
        "/fill 8 -60 -5 8 -53 5 minecraft:stone_bricks",
        # Obstacle row at x=4: solid obsidian (z=-2), oak fence (z=0), oak leaves (z=1), glass (z=2), water basin (x=3..5, z=3)
        "/fill 4 -60 -2 4 -58 -2 minecraft:obsidian",
        "/fill 4 -60 0 4 -59 0 minecraft:oak_fence",
        "/setblock 4 -59 1 minecraft:oak_leaves[persistent=true]",
        "/fill 4 -60 2 4 -59 2 minecraft:glass",
        "/setblock 4 -61 3 minecraft:white_concrete",
        "/setblock 4 -60 3 minecraft:water",
        "/setblock -4 -60 -1 minecraft:obsidian",
        "/photon_client clear_client_fx_cache",
        "/tp @p -3.5 -59.0 -0.5 -88 10",
    ]
    for i, c in enumerate(cmds):
        base.cmd(hwnd, c, f"setup_{i:02d}", proc_pid, ev)


def run_trilha_b(mode: str, shadow_mode: str) -> int:
    if mode == "matrix":
        sub = "trilha_b_photon2_matrix"
    elif mode == "lit-compact":
        sub = "trilha_b_lit_compact"
    else:
        sub = f"trilha_b_shadow_{shadow_mode.lower()}"
    out = ROUND_BASE / sub
    shots = out / "framebuffer"
    out.mkdir(parents=True, exist_ok=True)
    shots.mkdir(parents=True, exist_ok=True)
    for old in shots.glob("*.png"):
        old.unlink()

    events = []

    def ev(kind, **kw):
        rec = {"t_wall": round(time.time(), 3), "kind": kind, **kw}
        events.append(rec)
        print(f"[TRILHA-B:{sub}]", json.dumps(rec, ensure_ascii=False), flush=True)

    base.WORLD = WORLD_NAME
    base.PROFILE.mkdir(parents=True, exist_ok=True)
    base.ensure_options_txt()
    set_shadow_mode(shadow_mode)
    base.create_world_1211(ev)

    command = base.launch_mc()
    log_path = out / "client_console.log"
    logf = open(log_path, "w", encoding="utf-8")
    proc = subprocess.Popen(command, cwd=str(base.PROFILE), stdout=logf, stderr=subprocess.STDOUT)
    ev("client_launched", pid=proc.pid, java=base.JAVA, version=base.VERSION_ID, mode=mode, shadow_mode=shadow_mode)

    stop_sampler = threading.Event()
    sampler_th = None
    hwnd = None
    try:
        t0 = time.time()
        joined = False
        while time.time() - t0 < 240:
            time.sleep(2)
            if proc.poll() is not None:
                ev("client_exited_early", code=proc.returncode)
                return 1
            txt = log_path.read_text(encoding="utf-8", errors="replace")
            if "joined the game" in txt:
                joined = True
                break
        if not joined:
            ev("join_timeout")
            return 1
        ev("world_joined", seconds=round(time.time() - t0, 1))
        time.sleep(6)
        hwnd, title = base.find_window(proc.pid)
        ev("window", hwnd=hwnd, title=title, pid=proc.pid)
        if not hwnd:
            return 1
        base.verify_hwnd(hwnd, proc.pid)
        sampler_th = base.start_pid_sampler(proc.pid, out / "process_metrics.csv", stop_sampler)

        setup_matrix_chamber(hwnd, proc.pid, ev)
        time.sleep(0.5)
        base.shot(hwnd, shots, "00_dark_off", proc.pid, ev)

        if mode == "lit-compact":
            base.cmd(hwnd, "/photon fx photon:fx_f2m_lit_particle_compact block 2 -59 0", "lit_c_dark_on", proc.pid, ev)
            time.sleep(0.9)
            base.shot(hwnd, shots, "01_lit_compact_dark", proc.pid, ev)
            base.cmd(hwnd, "/photon fx photon:fx_f2m_light_only_amber block 2 -59 -1", "lit_c_amber_on", proc.pid, ev)
            time.sleep(0.9)
            base.shot(hwnd, shots, "02_lit_compact_under_amber_light", proc.pid, ev)
            base.cmd(hwnd, "/photon fx remove block 2 -59 -1 true", "lit_c_amber_off", proc.pid, ev)
            base.cmd(hwnd, "/photon fx photon:fx_f2m_combined_cyan block 2 -59 -1", "lit_c_cyan_on", proc.pid, ev)
            time.sleep(0.9)
            base.shot(hwnd, shots, "03_lit_compact_under_cyan_light", proc.pid, ev)
            base.cmd(hwnd, "/photon fx remove block 2 -59 -1 true", "lit_c_cyan_off", proc.pid, ev)
            base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "lit_c_dark_off", proc.pid, ev)
            time.sleep(0.7)
            base.shot(hwnd, shots, "04_post_cleanup_off", proc.pid, ev)
        elif mode == "shadow-ab":
            base.cmd(hwnd, "/photon fx photon:fx_f2m_light_only_amber block 2 -59 -1", "shadow_light_on", proc.pid, ev)
            time.sleep(0.9)
            base.shot(hwnd, shots, f"01_shadow_{shadow_mode.lower()}_light_only", proc.pid, ev)
            base.toggle_f3(hwnd, proc.pid, ev, "f3_on")
            base.shot(hwnd, shots, f"02_f3_shadow_{shadow_mode.lower()}", proc.pid, ev)
            base.toggle_f3(hwnd, proc.pid, ev, "f3_off")
            base.cmd(hwnd, "/photon fx remove block 2 -59 -1 true", "shadow_light_off", proc.pid, ev)
            time.sleep(0.6)
            base.shot(hwnd, shots, "03_post_cleanup_off", proc.pid, ev)
        else:
            # A. Causal isolation: sprite-only, light-only, lit-particle, lit+light, vanilla flame+light, combined
            for lbl, fx_id in [
                ("01_sprite_only_amber", "photon:fx_f2m_sprite_only_amber"),
                ("02_light_only_invisible", "photon:fx_f2m_light_only_amber"),
                ("03_lit_particle_dark", "photon:fx_f2m_lit_particle_nolight"),
            ]:
                base.cmd(hwnd, f"/photon fx {fx_id} block 2 -59 -1", f"{lbl}_on", proc.pid, ev)
                time.sleep(0.9)
                base.shot(hwnd, shots, lbl, proc.pid, ev)
                base.cmd(hwnd, "/photon fx remove block 2 -59 -1 true", f"{lbl}_off", proc.pid, ev)
                time.sleep(0.5)

            # Lit particle + light at adjacent blocks
            base.cmd(hwnd, "/photon fx photon:fx_f2m_lit_particle_nolight block 2 -59 0", "lit_p_on", proc.pid, ev)
            base.cmd(hwnd, "/photon fx photon:fx_f2m_light_only_amber block 2 -59 -1", "lit_l_on", proc.pid, ev)
            time.sleep(0.9)
            base.shot(hwnd, shots, "04_lit_particle_under_light", proc.pid, ev)
            base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "lit_p_off", proc.pid, ev)

            # Vanilla flame particles under Photon light_only
            base.cmd(hwnd, "/particle minecraft:flame 2.0 -58.5 0.0 0.2 0.2 0.2 0.01 40 force", "vanilla_flame", proc.pid, ev)
            time.sleep(0.25)
            base.shot(hwnd, shots, "05_vanilla_flame_under_light", proc.pid, ev)
            base.cmd(hwnd, "/photon fx remove block 2 -59 -1 true", "lit_l_off", proc.pid, ev)
            time.sleep(0.5)

            # B. 6 distinct colors (restrained core + light)
            for idx, cname in enumerate(["amber", "gold", "cyan", "neutral", "red", "violet"], start=6):
                base.cmd(hwnd, f"/photon fx photon:fx_f2m_combined_{cname} block 2 -59 -1", f"col_{cname}_on", proc.pid, ev)
                time.sleep(0.9)
                base.shot(hwnd, shots, f"{idx:02d}_color_{cname}", proc.pid, ev)
                base.cmd(hwnd, "/photon fx remove block 2 -59 -1 true", f"col_{cname}_off", proc.pid, ev)
                time.sleep(0.45)

            # Vanilla controls
            for idx, (lbl, cmd_s) in enumerate([
                ("vanilla_sea_lantern", "/setblock 2 -59 -1 minecraft:sea_lantern"),
                ("vanilla_redstone_lamp_on", "/setblock 2 -59 -1 minecraft:redstone_lamp[lit=true]"),
            ], start=12):
                base.cmd(hwnd, cmd_s, f"{lbl}_on", proc.pid, ev)
                time.sleep(0.6)
                base.shot(hwnd, shots, f"{idx:02d}_{lbl}", proc.pid, ev)
                base.cmd(hwnd, "/setblock 2 -59 -1 minecraft:air", f"{lbl}_off", proc.pid, ev)
                time.sleep(0.4)

            # D. 10s temporal series on combined_cyan
            base.cmd(hwnd, "/photon fx photon:fx_f2m_combined_cyan block 2 -59 -1", "temporal_on", proc.pid, ev)
            for t_i in range(10):
                time.sleep(1.0)
                base.shot(hwnd, shots, f"temporal_t{t_i:02d}", proc.pid, ev)
            base.cmd(hwnd, "/photon fx remove block 2 -59 -1 true", "temporal_off", proc.pid, ev)
            time.sleep(0.8)
            base.shot(hwnd, shots, "post_cleanup_off", proc.pid, ev)

    except base.Guard as g:
        ev("input_aborted", reason=str(g))
        return 1
    finally:
        stop_sampler.set()
        if sampler_th is not None:
            sampler_th.join(timeout=3)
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
        ev("client_stopped", code=proc.returncode)
        logf.close()
        latest = base.PROFILE / "logs" / "latest.log"
        if latest.exists():
            shutil.copy2(latest, out / "mc_latest.log")
        cfg = base.PROFILE / "config" / "photon-client.toml"
        if cfg.exists():
            shutil.copy2(cfg, out / "photon-client.toml")
        set_shadow_mode("VOXEL")
        (out / "events.json").write_text(json.dumps(events, indent=2, ensure_ascii=False), encoding="utf-8")

    manifest_shots = {}
    for s in [e for e in events if e["kind"] == "framebuffer_screenshot"]:
        fp = shots / s["file"]
        if fp.exists():
            manifest_shots[s["file"]] = {
                "path": str(fp.relative_to(base.ROOT)),
                "sha256": s["sha256"],
                "bytes": s["bytes"],
                **ta.roi_metrics(fp),
            }
    log_txt = (out / "mc_latest.log").read_text(encoding="utf-8", errors="replace") if (out / "mc_latest.log").exists() else ""
    fx_err = [ln for ln in log_txt.splitlines() if "Failed to load fx" in ln]
    (out / "manifest.json").write_text(
        json.dumps(
            {
                "mode": mode,
                "shadow_mode": shadow_mode,
                "fx_load_errors_count": len(fx_err),
                "fx_load_errors": fx_err,
                "screenshots": manifest_shots,
            },
            indent=2,
            ensure_ascii=False,
        ),
        encoding="utf-8",
    )
    print(f"[TRILHA-B:{sub}] Done -> {out} (shots={len(manifest_shots)}, fx_err={len(fx_err)})", flush=True)
    return 0


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--mode", required=True, choices=["matrix", "shadow-ab", "lit-compact"])
    ap.add_argument("--shadow-mode", default="VOXEL", choices=["VOXEL", "SCREEN", "OFF"])
    args = ap.parse_args()
    raise SystemExit(run_trilha_b(args.mode, args.shadow_mode))


if __name__ == "__main__":
    raise SystemExit(main())
