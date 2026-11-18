#!/usr/bin/env python3
"""Trilha A — Laboratorio isolado Forge 1.20.1: Shimmer 0.3.0 solo, Shimmer+Embeddium+Oculus+G2 e G2 sem Shimmer."""
from __future__ import annotations

import argparse
import gzip
import hashlib
import io
import json
import shutil
import struct
import subprocess
import sys
import threading
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import f2_photon2_runtime_capture as base  # noqa: E402

ROOT = base.ROOT
LAB = base.LAB
DOWNLOADS = LAB / "downloads"
PROFILE = LAB / "profiles" / "shimmer-g2"
MC_DIR = LAB / "minecraft"
JAVA17 = "C:/Program Files/Eclipse Adoptium/jdk-17.0.20.101-hotspot/bin/java.exe"
VERSION_ID = "1.20.1-forge-47.4.10"
WORLD = "F-Shimmer-Solo-20261116"
ROUND_BASE = ROOT / "Docs" / "poderes" / "qa" / "antigravity" / "f" / "rodada-20261116-shimmer-photon"
G2_SRC = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab\build\g2-profile\shaderpacks\BleachGraphicsLab-G2")

B, I, L, S, LST, C = 1, 3, 4, 8, 9, 10


def _p(t, v, o):
    if t == B:
        o.write(struct.pack(">b", v))
    elif t == I:
        o.write(struct.pack(">i", v))
    elif t == L:
        o.write(struct.pack(">q", v))
    elif t == S:
        b = v.encode("utf-8")
        o.write(struct.pack(">H", len(b)))
        o.write(b)
    elif t == C:
        for k, (tt, vv) in v.items():
            o.write(struct.pack(">b", tt))
            kb = k.encode("utf-8")
            o.write(struct.pack(">H", len(kb)))
            o.write(kb)
            _p(tt, vv, o)
        o.write(b"\x00")
    elif t == LST:
        et, items = v
        o.write(struct.pack(">bi", et, len(items)))
        for it in items:
            _p(et, it, o)


def create_world_1201(ev):
    d = PROFILE / "saves" / WORLD
    if (d / "level.dat").exists():
        ev("world_reuse", path=str(d))
        return
    d.mkdir(parents=True, exist_ok=True)
    flat = {
        "type": (S, "minecraft:flat"),
        "settings": (
            C,
            {
                "biome": (S, "minecraft:plains"),
                "features": (B, 0),
                "lakes": (B, 0),
                "layers": (
                    LST,
                    (
                        C,
                        [
                            {"block": (S, "minecraft:bedrock"), "height": (I, 1)},
                            {"block": (S, "minecraft:dirt"), "height": (I, 2)},
                            {"block": (S, "minecraft:grass_block"), "height": (I, 1)},
                        ],
                    ),
                ),
                "structure_overrides": (LST, (S, [])),
            },
        ),
    }
    dims = {
        "minecraft:overworld": (C, {"type": (S, "minecraft:overworld"), "generator": (C, flat)}),
        "minecraft:the_nether": (
            C,
            {
                "type": (S, "minecraft:the_nether"),
                "generator": (
                    C,
                    {
                        "type": (S, "minecraft:noise"),
                        "settings": (S, "minecraft:nether"),
                        "biome_source": (C, {"type": (S, "minecraft:multi_noise"), "preset": (S, "minecraft:nether")}),
                    },
                ),
            },
        ),
        "minecraft:the_end": (
            C,
            {
                "type": (S, "minecraft:the_end"),
                "generator": (C, {"type": (S, "minecraft:noise"), "settings": (S, "minecraft:end"), "biome_source": (C, {"type": (S, "minecraft:the_end")})}),
            },
        ),
    }
    rules = {k: (S, v) for k, v in {"doDaylightCycle": "false", "doWeatherCycle": "false", "doMobSpawning": "false", "announceAdvancements": "false", "sendCommandFeedback": "true"}.items()}
    data = {
        "DataVersion": (I, 3465),
        "version": (I, 19133),
        "LevelName": (S, WORLD),
        "GameType": (I, 1),
        "allowCommands": (B, 1),
        "hardcore": (B, 0),
        "Difficulty": (B, 0),
        "initialized": (B, 1),
        "SpawnX": (I, 0),
        "SpawnY": (I, -60),
        "SpawnZ": (I, 0),
        "Time": (L, 0),
        "DayTime": (L, 18000),
        "raining": (B, 0),
        "thundering": (B, 0),
        "rainTime": (I, 999999),
        "thunderTime": (I, 999999),
        "clearWeatherTime": (I, 999999),
        "GameRules": (C, rules),
        "Version": (C, {"Id": (I, 3465), "Name": (S, "1.20.1"), "Series": (S, "main"), "Snapshot": (B, 0)}),
        "WorldGenSettings": (C, {"seed": (L, 20261116), "generate_features": (B, 0), "bonus_chest": (B, 0), "dimensions": (C, dims)}),
    }
    raw = io.BytesIO()
    raw.write(b"\x0a\x00\x00")
    _p(C, {"Data": (C, data)}, raw)
    (d / "level.dat").write_bytes(gzip.compress(raw.getvalue()))
    ev("world_created", path=str(d))


def prepare_mods_and_shader(step: str) -> dict:
    mods_dir = PROFILE / "mods"
    mods_dir.mkdir(parents=True, exist_ok=True)
    for old in mods_dir.glob("*.jar"):
        old.unlink()

    mapping = {
        "solo": ["Shimmer-forge-1.20.1-0.3.0.jar"],
        "shimmer-oculus-g2": ["Shimmer-forge-1.20.1-0.3.0.jar", "embeddium-0.3.31+mc1.20.1.jar", "oculus-mc1.20.1-1.8.0.jar"],
        "shimmer-oculus170-g2": ["Shimmer-forge-1.20.1-0.3.0.jar", "embeddium-0.3.31+mc1.20.1.jar", "oculus-mc1.20.1-1.7.0.jar"],
        "g2-no-shimmer": ["embeddium-0.3.31+mc1.20.1.jar", "oculus-mc1.20.1-1.8.0.jar"],
    }
    jars = {}
    for name in mapping[step]:
        src = DOWNLOADS / name
        assert src.exists(), f"Missing local JAR: {src}"
        dst = mods_dir / name
        shutil.copy2(src, dst)
        jars[name] = hashlib.sha256(dst.read_bytes()).hexdigest()

    if "oculus" in step or "g2" in step:
        sp_dir = PROFILE / "shaderpacks"
        sp_dir.mkdir(parents=True, exist_ok=True)
        g2_copy = sp_dir / "BleachGraphicsLab-G2-F-Copy"
        if not g2_copy.exists():
            shutil.copytree(G2_SRC, g2_copy)
        cfg_dir = PROFILE / "config"
        cfg_dir.mkdir(parents=True, exist_ok=True)
        (cfg_dir / "oculus.properties").write_text(
            "enableShaders=true\nshaderPack=BleachGraphicsLab-G2-F-Copy\n",
            encoding="utf-8",
        )
    return jars


def roi_metrics(png_path: Path) -> dict:
    from PIL import Image

    with Image.open(png_path) as im:
        rgb = im.convert("RGB")
        w, h = rgb.size

        def box_stats(rx0: float, ry0: float, rx1: float, ry1: float) -> dict:
            crop = rgb.crop((int(w * rx0), int(h * ry0), int(w * rx1), int(h * ry1)))
            px = list(crop.getdata())
            n = max(len(px), 1)
            lumas = sorted(0.299 * r + 0.587 * g + 0.114 * b for r, g, b in px)
            clipped = sum(1 for r, g, b in px if max(r, g, b) >= 245) / n
            return {
                "mean_luma": round(sum(lumas) / n, 3),
                "median_luma": round(lumas[n // 2], 3),
                "mean_rgb": [
                    round(sum(r for r, _, _ in px) / n, 2),
                    round(sum(g for _, g, _ in px) / n, 2),
                    round(sum(b for _, _, b in px) / n, 2),
                ],
                "clipped_frac_ge245": round(clipped, 4),
            }

        return {
            "width": w,
            "height": h,
            "rois": {
                "source_center": box_stats(0.42, 0.35, 0.58, 0.65),
                "exposed_wall_right": box_stats(0.65, 0.25, 0.90, 0.65),
                "behind_pillar_left": box_stats(0.20, 0.25, 0.38, 0.60),
                "far_control_top": box_stats(0.05, 0.08, 0.25, 0.22),
            },
        }


def run_step(step: str) -> int:
    sub_map = {
        "solo": "trilha_a_shimmer_solo",
        "shimmer-oculus-g2": "trilha_a_shimmer_oculus_g2",
        "shimmer-oculus170-g2": "trilha_a_shimmer_oculus170_g2",
        "g2-no-shimmer": "trilha_a_g2_sem_shimmer",
    }
    out = ROUND_BASE / sub_map[step]
    shots = out / "framebuffer"
    out.mkdir(parents=True, exist_ok=True)
    shots.mkdir(parents=True, exist_ok=True)
    for old in shots.glob("*.png"):
        old.unlink()

    events = []

    def ev(kind, **kw):
        rec = {"t_wall": round(time.time(), 3), "kind": kind, **kw}
        events.append(rec)
        print(f"[TRILHA-A:{step}]", json.dumps(rec, ensure_ascii=False), flush=True)

    # Redirect base.PROFILE so base.shot() reads from shimmer-g2/screenshots
    base.PROFILE = PROFILE
    PROFILE.mkdir(parents=True, exist_ok=True)
    jars = prepare_mods_and_shader(step)
    base.ensure_options_txt()
    create_world_1201(ev)

    opts = base.mll.utils.generate_test_options()
    opts.update(
        {
            "username": "PhotonLabQA",
            "uuid": "91854967b654458899875257ec7292bd",
            "gameDirectory": str(PROFILE),
            "executablePath": JAVA17,
            "customResolution": True,
            "resolutionWidth": "1280",
            "resolutionHeight": "720",
            "launcherName": "FrenteAShimmerLab",
            "quickPlaySingleplayer": WORLD,
            "jvmArguments": ["-Xms1G", "-Xmx4G"],
        }
    )
    command = base.mll.command.get_minecraft_command(VERSION_ID, str(MC_DIR), opts)
    log_path = out / "client_console.log"
    logf = open(log_path, "w", encoding="utf-8")
    proc = subprocess.Popen(command, cwd=str(PROFILE), stdout=logf, stderr=subprocess.STDOUT)
    ev("client_launched", pid=proc.pid, java=JAVA17, version=VERSION_ID, step=step, jars=jars)

    stop_sampler = threading.Event()
    sampler_th = None
    hwnd = None
    early_exit = False
    try:
        t0 = time.time()
        joined = False
        while time.time() - t0 < 180:
            time.sleep(2)
            if proc.poll() is not None:
                ev("client_exited_early", code=proc.returncode)
                early_exit = True
                break
            txt = log_path.read_text(encoding="utf-8", errors="replace")
            if "joined the game" in txt:
                joined = True
                break
        if early_exit or not joined:
            if not early_exit:
                ev("join_timeout")
            return 1

        ev("world_joined", seconds=round(time.time() - t0, 1))
        time.sleep(5)
        hwnd, title = base.find_window(proc.pid)
        ev("window", hwnd=hwnd, title=title, pid=proc.pid)
        if not hwnd:
            return 1
        base.verify_hwnd(hwnd, proc.pid)
        sampler_th = base.start_pid_sampler(proc.pid, out / "process_metrics.csv", stop_sampler)

        # Enclosed test chamber (-6..-7 to 9..7)
        setup_cmds = [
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
            "/fill 4 -60 -2 4 -58 -2 minecraft:obsidian",
            "/setblock -4 -60 -1 minecraft:obsidian",
            "/tp @p -3.5 -59.0 -0.5 -88 10",
        ]
        for idx, c in enumerate(setup_cmds):
            base.cmd(hwnd, c, f"setup_{idx:02d}", proc.pid, ev)

        time.sleep(0.6)
        base.shot(hwnd, shots, "00_dark_off", proc.pid, ev)
        base.toggle_f3(hwnd, proc.pid, ev, "f3_on_off")
        base.shot(hwnd, shots, "01_f3_dark_off", proc.pid, ev)
        base.toggle_f3(hwnd, proc.pid, ev, "f3_off_off")

        sources = [
            ("torch", "/setblock 2 -59 -1 minecraft:torch"),
            ("soul_torch", "/setblock 2 -59 -1 minecraft:soul_torch"),
            ("lantern", "/setblock 2 -59 -1 minecraft:lantern"),
            ("soul_lantern", "/setblock 2 -59 -1 minecraft:soul_lantern"),
            ("redstone_lamp_off", "/setblock 2 -59 -1 minecraft:redstone_lamp[lit=false]"),
            ("redstone_lamp_on", "/setblock 2 -59 -1 minecraft:redstone_lamp[lit=true]"),
            ("glowstone", "/setblock 2 -59 -1 minecraft:glowstone"),
            ("sea_lantern", "/setblock 2 -59 -1 minecraft:sea_lantern"),
            ("campfire", "/setblock 2 -59 -1 minecraft:campfire"),
        ]
        for lbl, set_cmd in sources:
            base.cmd(hwnd, set_cmd, f"src_{lbl}_on", proc.pid, ev)
            time.sleep(0.8)
            base.shot(hwnd, shots, f"src_{lbl}", proc.pid, ev)
            if lbl in ("torch", "soul_lantern", "sea_lantern"):
                base.toggle_f3(hwnd, proc.pid, ev, f"f3_on_{lbl}")
                base.shot(hwnd, shots, f"f3_{lbl}", proc.pid, ev)
                base.toggle_f3(hwnd, proc.pid, ev, f"f3_off_{lbl}")
            base.cmd(hwnd, "/setblock 2 -59 -1 minecraft:air", f"src_{lbl}_off", proc.pid, ev)
            time.sleep(0.4)

        # Vanilla flame particle check without light block
        base.cmd(hwnd, "/particle minecraft:flame 2.0 -58.5 -1.0 0.2 0.2 0.2 0.01 40 force", "vanilla_flame_particles", proc.pid, ev)
        time.sleep(0.25)
        base.shot(hwnd, shots, "vanilla_particles_flame", proc.pid, ev)

        # 10s temporal series on soul_lantern (10 samples @ 1s)
        base.cmd(hwnd, "/setblock 2 -59 -1 minecraft:soul_lantern", "temporal_soul_on", proc.pid, ev)
        for t_i in range(10):
            time.sleep(1.0)
            base.shot(hwnd, shots, f"temporal_t{t_i:02d}", proc.pid, ev)
        base.cmd(hwnd, "/setblock 2 -59 -1 minecraft:air", "temporal_soul_off", proc.pid, ev)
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
        latest = PROFILE / "logs" / "latest.log"
        if latest.exists():
            shutil.copy2(latest, out / "mc_latest.log")
        crash_dir = PROFILE / "crash-reports"
        if crash_dir.exists():
            out_crash = out / "crash-reports"
            out_crash.mkdir(exist_ok=True)
            for cr in sorted(crash_dir.glob("*.txt"))[-3:]:
                shutil.copy2(cr, out_crash / cr.name)
        (out / "events.json").write_text(json.dumps(events, indent=2, ensure_ascii=False), encoding="utf-8")

    manifest_shots = {}
    for s in [e for e in events if e["kind"] == "framebuffer_screenshot"]:
        fp = shots / s["file"]
        if fp.exists():
            manifest_shots[s["file"]] = {
                "path": str(fp.relative_to(ROOT)),
                "sha256": s["sha256"],
                "bytes": s["bytes"],
                **roi_metrics(fp),
            }
    (out / "manifest.json").write_text(
        json.dumps({"step": step, "version": VERSION_ID, "jars": jars, "screenshots": manifest_shots}, indent=2, ensure_ascii=False),
        encoding="utf-8",
    )
    print(f"[TRILHA-A:{step}] Done -> {out} (shots={len(manifest_shots)})", flush=True)
    return 0


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--step", required=True, choices=["solo", "shimmer-oculus-g2", "shimmer-oculus170-g2", "g2-no-shimmer"])
    args = ap.parse_args()
    raise SystemExit(run_step(args.step))


if __name__ == "__main__":
    raise SystemExit(main())
