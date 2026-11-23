#!/usr/bin/env python3
"""F2 Cenarios Extras — fontes dinamicas (tocha/lanterna Photon 2), conflitos com luz vanilla, dia e chuva."""
from __future__ import annotations

import json
import shutil
import subprocess
import sys
import threading
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import f2_photon2_runtime_capture as base  # noqa: E402

OUT_DIR = base.ROUND_DIR.parent / "rodada-20261116-f2cenarios" / "f2_cenarios"
WORLD_NAME = "F2-Photon2-Scenarios-20261116"


def _mean_luma_and_rgb(png_path: Path) -> dict:
    from PIL import Image

    with Image.open(png_path) as im:
        rgb = im.convert("RGB")
        px = list(rgb.getdata())
        n = max(len(px), 1)
        lumas = [0.299 * r + 0.587 * g + 0.114 * b for r, g, b in px]
        return {
            "mean_luma": round(sum(lumas) / n, 3),
            "mean_rgb": [
                round(sum(r for r, _, _ in px) / n, 2),
                round(sum(g for _, g, _ in px) / n, 2),
                round(sum(b for _, _, b in px) / n, 2),
            ],
        }


def run_scenarios() -> int:
    shots = OUT_DIR / "framebuffer"
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    shots.mkdir(parents=True, exist_ok=True)
    for old in shots.glob("*.png"):
        old.unlink()

    events = []

    def ev(kind, **kw):
        rec = {"t_wall": round(time.time(), 3), "kind": kind, **kw}
        events.append(rec)
        print("[F2-SCENARIOS]", json.dumps(rec, ensure_ascii=False), flush=True)

    base.WORLD = WORLD_NAME
    base.PROFILE.mkdir(parents=True, exist_ok=True)
    base.ensure_options_txt()
    base.create_world_1211(ev)

    command = base.launch_mc()
    log_path = OUT_DIR / "client_console.log"
    logf = open(log_path, "w", encoding="utf-8")
    proc = subprocess.Popen(command, cwd=str(base.PROFILE), stdout=logf, stderr=subprocess.STDOUT)
    ev("client_launched", pid=proc.pid, java=base.JAVA, version=base.VERSION_ID, mc_dir=str(base.MC_DIR), world=WORLD_NAME)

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
        sampler_th = base.start_pid_sampler(proc.pid, OUT_DIR / "process_metrics.csv", stop_sampler)

        # Build Scene A (Dark Hall) + Scene B/C (Open-Sky Courtyard)
        setup_cmds = [
            "/gamemode creative @p",
            "/time set 18000",
            "/weather clear",
            "/gamerule doDaylightCycle false",
            "/gamerule doMobSpawning false",
            "/kill @e[type=!minecraft:player]",
            # Scene A: Dark enclosed hall (-6..-7 to 9..7)
            "/fill -6 -61 -7 9 -52 7 minecraft:obsidian hollow",
            "/fill -5 -60 -6 8 -53 6 minecraft:air",
            "/fill -5 -61 -5 8 -61 5 minecraft:white_concrete",
            "/fill 8 -60 -5 8 -53 5 minecraft:stone_bricks",
            "/fill 4 -60 -1 4 -58 -1 minecraft:obsidian",
            "/setblock 2 -60 -3 minecraft:oak_fence",
            "/setblock 2 -60 1 minecraft:oak_fence",
            "/setblock 5 -60 -1 minecraft:oak_fence",
            "/setblock -4 -60 -1 minecraft:obsidian",
            '/summon minecraft:armor_stand 1.5 -59.3 -2.0 {NoGravity:1b,Invulnerable:1b,ShowArms:1b,Tags:["f2_slash"]}',
            # Scene B/C: Open-sky courtyard at x=20..34, z=-6..6
            "/fill 20 -61 -6 34 -61 6 minecraft:stone_bricks",
            "/fill 20 -60 -6 34 -50 6 minecraft:air",
            "/fill 32 -60 -5 32 -55 5 minecraft:white_concrete",
            "/fill 28 -60 0 28 -58 0 minecraft:obsidian",
            "/setblock 27 -60 -2 minecraft:oak_fence",
            "/setblock 27 -60 2 minecraft:oak_fence",
            "/setblock 22 -60 0 minecraft:obsidian",
            '/summon minecraft:armor_stand 29.0 -60.0 0.0 {NoGravity:1b,Invulnerable:1b,ShowArms:1b,Tags:["f2_day_dummy"]}',
            "/photon_client clear_client_fx_cache",
        ]
        for idx, c in enumerate(setup_cmds):
            base.cmd(hwnd, c, f"setup_{idx:02d}", proc.pid, ev)

        def cam_hall():
            base.cmd(hwnd, "/tp @p -3.5 -59.0 -0.5 -88 10", "cam_hall", proc.pid, ev)

        def cam_yard():
            base.cmd(hwnd, "/tp @p 22.5 -59.0 0.5 -88 10", "cam_yard", proc.pid, ev)

        # Scene A: Dark Hall + Vanilla Torch/Lantern vs Photon Props + Conflict
        cam_hall()
        time.sleep(0.5)
        base.shot(hwnd, shots, "hall_dark_off", proc.pid, ev)

        base.cmd(hwnd, "/setblock 2 -59 -3 minecraft:torch", "vanilla_torch_set", proc.pid, ev)
        base.cmd(hwnd, "/setblock 2 -59 1 minecraft:soul_lantern", "vanilla_soul_lantern_set", proc.pid, ev)
        time.sleep(0.6)
        base.shot(hwnd, shots, "vanilla_torch_lantern_only", proc.pid, ev)
        base.toggle_f3(hwnd, proc.pid, ev, "f3_on_vanilla")
        base.shot(hwnd, shots, "f3_vanilla_torch_lantern", proc.pid, ev)
        base.toggle_f3(hwnd, proc.pid, ev, "f3_off_vanilla")

        # Remove vanilla lights -> test Photon 2 dynamic props individually & combined
        base.cmd(hwnd, "/setblock 2 -59 -3 minecraft:air", "vanilla_torch_clear", proc.pid, ev)
        base.cmd(hwnd, "/setblock 2 -59 1 minecraft:air", "vanilla_soul_lantern_clear", proc.pid, ev)
        time.sleep(0.4)

        base.cmd(hwnd, "/photon fx photon:fx_f2_prop_torch_light block 2 -59 -3", "photon_torch_on", proc.pid, ev)
        time.sleep(0.8)
        base.shot(hwnd, shots, "photon_torch_prop_only", proc.pid, ev)
        base.cmd(hwnd, "/photon fx remove block 2 -59 -3 true", "photon_torch_off", proc.pid, ev)
        time.sleep(0.6)

        base.cmd(hwnd, "/photon fx photon:fx_f2_prop_soul_lantern_light block 2 -59 1", "photon_soul_lantern_on", proc.pid, ev)
        time.sleep(0.8)
        base.shot(hwnd, shots, "photon_soul_lantern_prop_only", proc.pid, ev)

        base.cmd(hwnd, "/photon fx photon:fx_f2_prop_torch_light block 2 -59 -3", "photon_torch_plus_on", proc.pid, ev)
        time.sleep(0.8)
        base.shot(hwnd, shots, "photon_torch_plus_soul_lantern", proc.pid, ev)

        # Conflict test: 2 vanilla lights + 3 Photon prop lights + moving sword trail light
        base.cmd(hwnd, "/setblock 0 -59 -4 minecraft:torch", "conflict_vanilla_torch", proc.pid, ev)
        base.cmd(hwnd, "/setblock 0 -59 2 minecraft:lantern", "conflict_vanilla_lantern", proc.pid, ev)
        base.cmd(hwnd, "/photon fx photon:fx_f2_prop_lantern_light block 5 -59 -1", "conflict_photon_lantern", proc.pid, ev)
        base.cmd(hwnd, "/tp @e[tag=f2_slash,limit=1] 1.5 -59.3 -2.0", "conflict_slash_rst", proc.pid, ev)
        base.fast_cmd(hwnd, "/photon fx photon:fx_f2_sword_trail_light entity @e[tag=f2_slash,limit=1]", "conflict_trail_on", proc.pid, ev)
        base.fast_cmd(hwnd, '/data merge entity @e[tag=f2_slash,limit=1] {Motion:[0.35d,0.06d,0.12d]}', "conflict_trail_move", proc.pid, ev)
        time.sleep(0.6)
        base.shot(hwnd, shots, "conflict_vanilla_plus_photon_props_plus_trail", proc.pid, ev)
        base.toggle_f3(hwnd, proc.pid, ev, "f3_on_conflict")
        base.shot(hwnd, shots, "f3_conflict_multi_light", proc.pid, ev)
        base.toggle_f3(hwnd, proc.pid, ev, "f3_off_conflict")

        # Cleanup Scene A vanilla & photon
        for c, lbl in [
            ("/setblock 0 -59 -4 minecraft:air", "clean_v_torch"),
            ("/setblock 0 -59 2 minecraft:air", "clean_v_lantern"),
            ("/photon fx remove block 2 -59 -3 true", "clean_p_torch"),
            ("/photon fx remove block 2 -59 1 true", "clean_p_soul"),
            ("/photon fx remove block 5 -59 -1 true", "clean_p_lantern"),
            ("/photon fx remove entity @e[tag=f2_slash] true", "clean_p_trail"),
        ]:
            base.cmd(hwnd, c, lbl, proc.pid, ev)

        # Scene B: Daylight (time=6000, open sky)
        base.cmd(hwnd, "/time set 6000", "daylight_time", proc.pid, ev)
        cam_yard()
        time.sleep(0.6)
        base.shot(hwnd, shots, "daylight_off", proc.pid, ev)

        base.cmd(hwnd, "/photon fx photon:fx_f2_prop_torch_light block 27 -59 -2", "day_torch_on", proc.pid, ev)
        base.cmd(hwnd, "/photon fx photon:fx_f2_prop_soul_lantern_light block 27 -59 2", "day_soul_on", proc.pid, ev)
        base.cmd(hwnd, "/photon fx photon:fx_f2_transformation_aura_light entity @e[tag=f2_day_dummy,limit=1]", "day_aura_on", proc.pid, ev)
        time.sleep(1.0)
        base.shot(hwnd, shots, "daylight_photon_props_and_aura_on", proc.pid, ev)
        base.toggle_f3(hwnd, proc.pid, ev, "f3_on_day")
        base.shot(hwnd, shots, "f3_daylight_photon_on", proc.pid, ev)
        base.toggle_f3(hwnd, proc.pid, ev, "f3_off_day")

        base.cmd(hwnd, "/photon fx remove entity @e[tag=f2_day_dummy] true", "day_aura_off", proc.pid, ev)

        # Scene C: Dusk + Rain (time=12500, weather rain)
        base.cmd(hwnd, "/photon fx remove block 27 -59 -2 true", "dusk_pre_clean1", proc.pid, ev)
        base.cmd(hwnd, "/photon fx remove block 27 -59 2 true", "dusk_pre_clean2", proc.pid, ev)
        base.cmd(hwnd, "/time set 12500", "dusk_time", proc.pid, ev)
        base.cmd(hwnd, "/weather rain", "dusk_rain", proc.pid, ev)
        time.sleep(1.2)
        base.shot(hwnd, shots, "dusk_rain_off", proc.pid, ev)

        base.cmd(hwnd, "/photon fx photon:fx_f2_prop_torch_light block 27 -59 -2", "dusk_torch_on", proc.pid, ev)
        base.cmd(hwnd, "/photon fx photon:fx_f2_prop_soul_lantern_light block 27 -59 2", "dusk_soul_on", proc.pid, ev)
        time.sleep(1.0)
        base.shot(hwnd, shots, "dusk_rain_photon_props_on", proc.pid, ev)

        # Final cleanup -> back to Dark Hall
        for c, lbl in [
            ("/photon fx remove block 27 -59 -2 true", "final_clean_1"),
            ("/photon fx remove block 27 -59 2 true", "final_clean_2"),
            ("/weather clear", "final_weather_clear"),
            ("/time set 18000", "final_night"),
        ]:
            base.cmd(hwnd, c, lbl, proc.pid, ev)
        cam_hall()
        time.sleep(1.0)
        base.shot(hwnd, shots, "post_cleanup_dark_off", proc.pid, ev)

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
            shutil.copy2(latest, OUT_DIR / "mc_latest.log")
        cfg = base.PROFILE / "config" / "photon-client.toml"
        if cfg.exists():
            shutil.copy2(cfg, OUT_DIR / "photon-client.toml")
        (OUT_DIR / "events.json").write_text(json.dumps(events, indent=2, ensure_ascii=False), encoding="utf-8")

    # Analyze logs & PNGs
    log_txt = (OUT_DIR / "mc_latest.log").read_text(encoding="utf-8", errors="replace") if (OUT_DIR / "mc_latest.log").exists() else ""
    fx_errors = [ln for ln in log_txt.splitlines() if "Failed to load fx" in ln]
    png_stats = {p.name: _mean_luma_and_rgb(p) for p in sorted(shots.glob("*.png"))}
    summary = {
        "out_dir": str(OUT_DIR),
        "world": WORLD_NAME,
        "fx_load_errors_count": len(fx_errors),
        "fx_load_errors": fx_errors,
        "screenshots": png_stats,
    }
    (OUT_DIR / "f2_scenarios_summary.json").write_text(json.dumps(summary, indent=2, ensure_ascii=False), encoding="utf-8")
    print("[F2-SCENARIOS-DONE]", json.dumps({"fx_load_errors_count": len(fx_errors), "shots": len(png_stats)}), flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(run_scenarios())
