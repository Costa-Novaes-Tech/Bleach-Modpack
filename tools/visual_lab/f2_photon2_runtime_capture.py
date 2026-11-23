#!/usr/bin/env python3
"""F2 — teste REAL dos 3 FX Photon 2 + iluminacao dinamica/sombra voxel no NeoForge 1.21.1."""
from __future__ import annotations

import argparse
import ctypes
import ctypes.wintypes as wt
import gzip
import hashlib
import io
import json
import os
import shutil
import struct
import subprocess
import sys
import threading
import time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
LAB = ROOT / "build" / "visual-lab"
MC_DIR = ROOT / "build" / "m2"
sys.path.insert(0, str(LAB / "python-deps"))
import minecraft_launcher_lib as mll  # noqa: E402

JAVA = str(LAB / "jdk-21" / "jdk-21.0.13+9" / "bin" / "java.exe")
PROFILE = LAB / "profiles" / "photon2"
VERSION_ID = "neoforge-21.1.265"
WORLD = "F2-Photon2-DarkRoom-20261110"
ROUND_DIR = ROOT / "Docs" / "poderes" / "qa" / "antigravity" / "f" / "rodada-20261110-2105-b19edbe8"

# Minimal NBT writer (same contract as F1, updated for MC 1.21.1 world_version 3955)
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


def create_world_1211(ev_fn):
    d = PROFILE / "saves" / WORLD
    if (d / "level.dat").exists():
        ev_fn("world_reuse", path=str(d))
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
                "generator": (
                    C,
                    {
                        "type": (S, "minecraft:noise"),
                        "settings": (S, "minecraft:end"),
                        "biome_source": (C, {"type": (S, "minecraft:the_end")}),
                    },
                ),
            },
        ),
    }
    rules = {
        k: (S, v)
        for k, v in {
            "doDaylightCycle": "false",
            "doWeatherCycle": "false",
            "doMobSpawning": "false",
            "announceAdvancements": "false",
            "sendCommandFeedback": "true",
        }.items()
    }
    data = {
        "DataVersion": (I, 3955),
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
        "Version": (C, {"Id": (I, 3955), "Name": (S, "1.21.1"), "Series": (S, "main"), "Snapshot": (B, 0)}),
        "WorldGenSettings": (
            C,
            {"seed": (L, 20261110), "generate_features": (B, 0), "bonus_chest": (B, 0), "dimensions": (C, dims)},
        ),
    }
    raw = io.BytesIO()
    raw.write(b"\x0a\x00\x00")
    _p(C, {"Data": (C, data)}, raw)
    (d / "level.dat").write_bytes(gzip.compress(raw.getvalue()))
    ev_fn("world_created", path=str(d), data_version=3955)


def ensure_options_txt():
    opt_path = PROFILE / "options.txt"
    desired = {
        "onboardAccessibility": "false",
        "pauseOnLostFocus": "false",
        "guiScale": "2",
        "renderDistance": "8",
        "fovEffectScale": "0.0",
        "screenEffectScale": "0.0",
        "tutorialStep": "none",
    }
    existing = {}
    if opt_path.exists():
        for line in opt_path.read_text(encoding="utf-8", errors="replace").splitlines():
            if ":" in line:
                k, v = line.split(":", 1)
                existing[k] = v
    existing.update(desired)
    opt_path.write_text("\n".join(f"{k}:{v}" for k, v in existing.items()) + "\n", encoding="utf-8")


# Win32 window + telemetry helpers
user32 = ctypes.WinDLL("user32", use_last_error=True)
kernel32 = ctypes.WinDLL("kernel32", use_last_error=True)
psapi = ctypes.WinDLL("psapi", use_last_error=True)
WM_KEYDOWN, WM_KEYUP, WM_CHAR, WM_CLOSE = 0x0100, 0x0101, 0x0102, 0x0010
EXT_VKS = {0x21, 0x22, 0x23, 0x24, 0x25, 0x26, 0x27, 0x28, 0x2D, 0x2E}
VK_T, VK_BACK, VK_RETURN, VK_F2, VK_ESC, VK_F3 = 0x54, 0x08, 0x0D, 0x71, 0x1B, 0x72


class Guard(Exception):
    pass


def find_window(pid: int):
    found = []

    @ctypes.WINFUNCTYPE(wt.BOOL, wt.HWND, wt.LPARAM)
    def cb(h, _):
        p = wt.DWORD()
        user32.GetWindowThreadProcessId(h, ctypes.byref(p))
        if p.value == pid and user32.IsWindowVisible(h):
            n = user32.GetWindowTextLengthW(h)
            if n:
                buf = ctypes.create_unicode_buffer(n + 1)
                user32.GetWindowTextW(h, buf, n + 1)
                found.append((h, buf.value))
        return True

    user32.EnumWindows(cb, 0)
    return found[0] if found else (None, None)


def verify_hwnd(hwnd: int, expected_pid: int):
    if not user32.IsWindow(hwnd):
        raise Guard(f"hwnd={hwnd} nao e janela valida; entrada abortada")
    p = wt.DWORD()
    user32.GetWindowThreadProcessId(hwnd, ctypes.byref(p))
    if p.value != expected_pid:
        raise Guard(f"hwnd={hwnd} pertence a pid={p.value}, esperado pid={expected_pid}; entrada abortada")


def key(hwnd: int, vk: int, hold: float = 0.05, pid: int | None = None):
    if pid is not None:
        verify_hwnd(hwnd, pid)
    sc = user32.MapVirtualKeyW(vk, 0)
    ext = (1 << 24) if vk in EXT_VKS else 0
    user32.PostMessageW(hwnd, WM_KEYDOWN, vk, ext | (sc << 16) | 1)
    time.sleep(hold)
    user32.PostMessageW(hwnd, WM_KEYUP, vk, ext | (sc << 16) | 0xC0000001)
    time.sleep(0.05)


def text(hwnd: int, s: str, pid: int | None = None, char_delay: float = 0.008):
    if pid is not None:
        verify_hwnd(hwnd, pid)
    for ch in s:
        user32.PostMessageW(hwnd, WM_CHAR, ord(ch), 1)
        time.sleep(char_delay)


def cmd(hwnd: int, c: str, label: str, pid: int, ev_fn):
    key(hwnd, VK_T, pid=pid)
    time.sleep(0.24)
    key(hwnd, VK_BACK, pid=pid)
    time.sleep(0.08)
    text(hwnd, c, pid=pid, char_delay=0.008)
    time.sleep(0.12)
    key(hwnd, VK_RETURN, pid=pid)
    time.sleep(0.32)
    ev_fn("command", label=label, command=c)


def fast_cmd(hwnd: int, c: str, label: str, pid: int, ev_fn):
    key(hwnd, VK_T, hold=0.03, pid=pid)
    time.sleep(0.12)
    key(hwnd, VK_BACK, hold=0.03, pid=pid)
    time.sleep(0.05)
    text(hwnd, c, pid=pid, char_delay=0.002)
    time.sleep(0.05)
    key(hwnd, VK_RETURN, hold=0.03, pid=pid)
    time.sleep(0.12)
    ev_fn("command", label=label, command=c, fast=True)


def toggle_f3(hwnd: int, pid: int, ev_fn, label: str):
    key(hwnd, VK_F3, hold=0.05, pid=pid)
    time.sleep(0.25)
    ev_fn("toggle_f3", label=label)


def shot(hwnd: int, shots_dir: Path, label: str, pid: int, ev_fn):
    sdir = PROFILE / "screenshots"
    sdir.mkdir(exist_ok=True)
    before = set(sdir.glob("*.png"))
    key(hwnd, VK_F2, pid=pid)
    t0 = time.time()
    while time.time() - t0 < 6.0:
        new = set(sdir.glob("*.png")) - before
        if new:
            src = max(new, key=lambda p: p.stat().st_mtime)
            w0 = time.time()
            data = b""
            while time.time() - w0 < 5.0:
                try:
                    cur = src.read_bytes()
                    if len(cur) > 1000 and cur.endswith(b"IEND\xaeB`\x82"):
                        data = cur
                        break
                except OSError:
                    pass
                time.sleep(0.05)
            if not data:
                data = src.read_bytes()
            dst = shots_dir / f"{len(list(shots_dir.glob('*.png'))):02d}_{label}.png"
            dst.write_bytes(data)
            ev_fn(
                "framebuffer_screenshot",
                label=label,
                source=src.name,
                file=dst.name,
                bytes=len(data),
                sha256=hashlib.sha256(data).hexdigest(),
            )
            return dst
        time.sleep(0.05)
    ev_fn("screenshot_missing", label=label)
    return None


class _PROCESS_MEMORY_COUNTERS_EX(ctypes.Structure):
    _fields_ = [
        ("cb", wt.DWORD),
        ("PageFaultCount", wt.DWORD),
        ("PeakWorkingSetSize", ctypes.c_size_t),
        ("WorkingSetSize", ctypes.c_size_t),
        ("QuotaPeakPagedPoolUsage", ctypes.c_size_t),
        ("QuotaPagedPoolUsage", ctypes.c_size_t),
        ("QuotaPeakNonPagedPoolUsage", ctypes.c_size_t),
        ("QuotaNonPagedPoolUsage", ctypes.c_size_t),
        ("PagefileUsage", ctypes.c_size_t),
        ("PeakPagefileUsage", ctypes.c_size_t),
        ("PrivateUsage", ctypes.c_size_t),
    ]


def start_pid_sampler(pid: int, out_csv: Path, stop_evt: threading.Event):
    PROCESS_QUERY_LIMITED_INFORMATION = 0x1000
    h = kernel32.OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, False, pid)
    ncpu = os.cpu_count() or 1

    def _ft(ft):
        return (ft.dwHighDateTime << 32) | ft.dwLowDateTime

    def run():
        rows = ["t_wall,elapsed_s,pid,cpu_pct_total_cores,working_set_mb,private_mb"]
        t_start = time.time()
        c_t, e_t, k_t, u_t = wt.FILETIME(), wt.FILETIME(), wt.FILETIME(), wt.FILETIME()
        prev_proc = None
        prev_wall = None
        if h and kernel32.GetProcessTimes(h, ctypes.byref(c_t), ctypes.byref(e_t), ctypes.byref(k_t), ctypes.byref(u_t)):
            prev_proc = (_ft(k_t) + _ft(u_t)) / 1e7
            prev_wall = time.time()
        while not stop_evt.is_set():
            time.sleep(1.0)
            if stop_evt.is_set() or not h:
                break
            now = time.time()
            pmc = _PROCESS_MEMORY_COUNTERS_EX()
            pmc.cb = ctypes.sizeof(pmc)
            ok_m = psapi.GetProcessMemoryInfo(h, ctypes.byref(pmc), pmc.cb)
            ok_t = kernel32.GetProcessTimes(h, ctypes.byref(c_t), ctypes.byref(e_t), ctypes.byref(k_t), ctypes.byref(u_t))
            if ok_m and ok_t:
                cur_proc = (_ft(k_t) + _ft(u_t)) / 1e7
                dt = max(now - prev_wall, 1e-6) if prev_wall else 1.0
                dp = (cur_proc - prev_proc) if prev_proc is not None else 0.0
                cpu_pct = round(100.0 * dp / (dt * ncpu), 2)
                ws_mb = round(pmc.WorkingSetSize / (1024 * 1024), 2)
                priv_mb = round(pmc.PrivateUsage / (1024 * 1024), 2)
                rows.append(f"{now:.3f},{now - t_start:.2f},{pid},{cpu_pct},{ws_mb},{priv_mb}")
                prev_proc, prev_wall = cur_proc, now
        if h:
            kernel32.CloseHandle(h)
        out_csv.write_text("\n".join(rows) + "\n", encoding="utf-8")

    th = threading.Thread(target=run, daemon=True)
    th.start()
    return th


def launch_mc():
    opts = mll.utils.generate_test_options()
    opts.update(
        {
            "username": "PhotonLabQA",
            "uuid": "91854967b654458899875257ec7292bd",
            "gameDirectory": str(PROFILE),
            "executablePath": JAVA,
            "customResolution": True,
            "resolutionWidth": "1280",
            "resolutionHeight": "720",
            "launcherName": "PhotonRuntimeF2",
            "quickPlaySingleplayer": WORLD,
            "jvmArguments": ["-Xms1G", "-Xmx4G"],
        }
    )
    return mll.command.get_minecraft_command(VERSION_ID, str(MC_DIR), opts)


def run_smoke():
    out = ROUND_DIR / "f2_smoke"
    shots = out / "framebuffer"
    out.mkdir(parents=True, exist_ok=True)
    shots.mkdir(parents=True, exist_ok=True)
    for old_png in shots.glob("*.png"):
        old_png.unlink()
    events = []

    def ev(kind, **kw):
        rec = {"t_wall": round(time.time(), 3), "kind": kind, **kw}
        events.append(rec)
        print("[F2-SMOKE]", json.dumps(rec, ensure_ascii=False), flush=True)

    PROFILE.mkdir(parents=True, exist_ok=True)
    ensure_options_txt()
    create_world_1211(ev)
    command = launch_mc()
    log_path = out / "client_console.log"
    logf = open(log_path, "w", encoding="utf-8")
    proc = subprocess.Popen(command, cwd=str(PROFILE), stdout=logf, stderr=subprocess.STDOUT)
    ev("client_launched", pid=proc.pid, java=JAVA, version=VERSION_ID, mc_dir=str(MC_DIR))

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
        hwnd, title = find_window(proc.pid)
        ev("window", hwnd=hwnd, title=title, pid=proc.pid)
        if not hwnd:
            return 1
        verify_hwnd(hwnd, proc.pid)
        sampler_th = start_pid_sampler(proc.pid, out / "process_metrics.csv", stop_sampler)

        cmd(hwnd, "/time set 18000", "smoke_night", proc.pid, ev)
        time.sleep(0.4)
        cmd(hwnd, "/weather clear", "smoke_weather", proc.pid, ev)
        time.sleep(0.4)
        cmd(hwnd, "/photon_client clear_client_fx_cache", "smoke_clear_cache", proc.pid, ev)
        time.sleep(0.5)
        cmd(hwnd, "/photonlight stats", "smoke_photonlight_stats", proc.pid, ev)
        time.sleep(0.5)
        shot(hwnd, shots, "smoke_dark_baseline", proc.pid, ev)
        time.sleep(0.3)
        cmd(hwnd, "/photonlight demo", "smoke_photonlight_demo", proc.pid, ev)
        time.sleep(1.5)
        shot(hwnd, shots, "smoke_photonlight_demo", proc.pid, ev)
        time.sleep(0.3)
        cmd(hwnd, "/photonlight clear", "smoke_photonlight_clear", proc.pid, ev)
        time.sleep(0.5)
        cmd(hwnd, "/kill @e[type=!minecraft:player]", "smoke_cleanup_entities", proc.pid, ev)
        time.sleep(0.4)
    except Guard as g:
        ev("input_aborted", reason=str(g))
        return 1
    finally:
        stop_sampler.set()
        if sampler_th is not None:
            sampler_th.join(timeout=3)
        if hwnd and proc.poll() is None:
            try:
                verify_hwnd(hwnd, proc.pid)
                user32.PostMessageW(hwnd, WM_CLOSE, 0, 0)
                proc.wait(timeout=20)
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
            shutil.copy2(latest, out / "mc_smoke_latest.log")
        cfg = PROFILE / "config" / "photon-client.toml"
        if cfg.exists():
            shutil.copy2(cfg, out / "photon-client.toml")
        ldlib_dir = PROFILE / "ldlib2"
        ev("ldlib2_dirs", exists=ldlib_dir.exists(), entries=sorted(str(p.relative_to(PROFILE)) for p in ldlib_dir.rglob("*")) if ldlib_dir.exists() else [])
        (out / "smoke_events.json").write_text(json.dumps(events, indent=2, ensure_ascii=False), encoding="utf-8")
    return 0


ACCEPTANCE_CRITERIA = {
    "runtime_zero_fx_load_errors": {"op": "==", "target": 0, "desc": "Zero 'Failed to load fx' errors for F2 effects in client log"},
    "fx_cache_reload_confirmed": {"op": ">=", "target": 1, "desc": "clear_client_fx_cache confirmation logged"},
    "dark_baseline_chamber_luma_max": {"op": "<=", "target": 14.0, "desc": "Enclosed dark chamber baseline mean luma <= 14.0"},
    "vanilla_glowstone_chamber_delta_min": {"op": ">=", "target": 8.0, "desc": "Vanilla glowstone positive control lifts chamber mean luma >= +8.0"},
    "fx_light_vs_off_chamber_delta_min": {"op": ">=", "target": 2.0, "desc": "Each _light FX lifts chamber mean luma >= +2.0 vs OFF"},
    "fx_light_vs_nolight_wall_delta_min": {"op": ">=", "target": 1.2, "desc": "Dynamic light illuminates unoccluded wall/floor more than particles-only (_nolight)"},
    "voxel_shadow_occluder_or_bleed_reduction_min": {"op": ">=", "target": 0.35, "desc": "VOXEL castShadows reduces behind-wall/pillar bleed delta by >= 35% vs _noshadow"},
    "cleanup_residual_delta_max": {"op": "<=", "target": 1.5, "desc": "Post-cleanup chamber mean luma returns within <= 1.5 of dark baseline"},
    "perf_windows_off_count": {"op": "==", "target": 3, "desc": "3 consecutive ~30s OFF measurement windows recorded"},
    "perf_windows_on_count": {"op": "==", "target": 3, "desc": "3 consecutive ~30s ON active load measurement windows recorded"},
    "perf_windows_duration_match": {"min": 28.0, "max": 32.0, "desc": "All 3 OFF and 3 ON perf windows have real duration within [28.0, 32.0] s"},
    "perf_telemetry_non_constant": {"op": ">", "target": 0.0, "desc": "WorkingSetMB / CPU% show real non-zero variance across samples"},
}


def _img_luma_stats(png_path: Path) -> dict:
    from PIL import Image

    with Image.open(png_path) as im:
        rgb = im.convert("RGB")
        w, h = rgb.size

        def roi_stats(rx0: float, ry0: float, rx1: float, ry1: float) -> dict:
            box = (int(w * rx0), int(h * ry0), int(w * rx1), int(h * ry1))
            crop = rgb.crop(box)
            px = list(crop.getdata())
            n = max(len(px), 1)
            lumas = [0.299 * r + 0.587 * g + 0.114 * b for r, g, b in px]
            lumas_sorted = sorted(lumas)
            r_mean = sum(r for r, _, _ in px) / n
            g_mean = sum(g for _, g, _ in px) / n
            b_mean = sum(b for _, _, b in px) / n
            mean_l = sum(lumas) / n
            p95_l = lumas_sorted[min(n - 1, int(0.95 * (n - 1)))]
            max_l = lumas_sorted[-1]
            bright_px = sum(1 for v in lumas if v >= 35.0) / n
            return {
                "mean_luma": round(mean_l, 3),
                "p95_luma": round(p95_l, 3),
                "max_luma": round(max_l, 3),
                "bright_frac_ge35": round(bright_px, 4),
                "mean_rgb": [round(r_mean, 2), round(g_mean, 2), round(b_mean, 2)],
            }

        return {
            "width": w,
            "height": h,
            "full": roi_stats(0.0, 0.0, 1.0, 1.0),
            # Center & right chamber clear of bottom-left chat text (x>=0.30, y<=0.74)
            "chamber": roi_stats(0.30, 0.14, 0.94, 0.74),
            # Left/center-left back wall behind obsidian pillar shadow ray
            "shadow_wall": roi_stats(0.31, 0.22, 0.46, 0.54),
            # Center-right unoccluded floor & dividing wall near emitter
            "lit_wall": roi_stats(0.52, 0.26, 0.88, 0.70),
            # Rear room white concrete view (clear of bottom-left chat)
            "rear_room": roi_stats(0.28, 0.18, 0.90, 0.72),
        }


def _csv_window_stats(rows: list[dict], t0: float, t1: float) -> dict:
    import statistics

    sub = [r for r in rows if t0 <= r["t_wall"] <= t1]
    if not sub:
        return {"samples": 0, "duration_s": round(max(0.0, t1 - t0), 2)}
    cpus = [r["cpu_pct"] for r in sub]
    wss = [r["ws_mb"] for r in sub]
    privs = [r["priv_mb"] for r in sub]
    return {
        "samples": len(sub),
        "duration_s": round(t1 - t0, 2),
        "cpu_pct_mean": round(statistics.mean(cpus), 2),
        "cpu_pct_max": round(max(cpus), 2),
        "ws_mb_mean": round(statistics.mean(wss), 2),
        "ws_mb_min": round(min(wss), 2),
        "ws_mb_max": round(max(wss), 2),
        "ws_mb_stdev": round(statistics.pstdev(wss), 3) if len(wss) > 1 else 0.0,
        "priv_mb_mean": round(statistics.mean(privs), 2),
        "priv_mb_min": round(min(privs), 2),
        "priv_mb_max": round(max(privs), 2),
        "priv_mb_stdev": round(statistics.pstdev(privs), 3) if len(privs) > 1 else 0.0,
    }


def analyze_run(out_dir: Path) -> dict:
    import csv
    import statistics

    shots_dir = out_dir / "framebuffer"
    png_stats = {}
    by_label = {}
    for png in sorted(shots_dir.glob("*.png")):
        st = _img_luma_stats(png)
        png_stats[png.name] = st
        # Strip leading NN_ prefix
        lbl = png.stem.split("_", 1)[1] if "_" in png.stem and png.stem.split("_", 1)[0].isdigit() else png.stem
        by_label[lbl] = st

    log_file = out_dir / "mc_latest.log"
    log_text = log_file.read_text(encoding="utf-8", errors="replace") if log_file.exists() else ""
    load_errors = [
        ln
        for ln in log_text.splitlines()
        if ("Failed to load fx" in ln or "Error loading fx" in ln) and "nao_existe_f2" not in ln
    ]
    cache_clears = [ln for ln in log_text.splitlines() if "clear client cache fx:" in ln]
    missing_cmd_err = [ln for ln in log_text.splitlines() if "nao_existe_f2" in ln or "Unknown" in ln]

    events = json.loads((out_dir / "events.json").read_text(encoding="utf-8")) if (out_dir / "events.json").exists() else []

    csv_rows = []
    csv_path = out_dir / "process_metrics.csv"
    if csv_path.exists():
        with open(csv_path, encoding="utf-8") as fh:
            for row in csv.DictReader(fh):
                csv_rows.append(
                    {
                        "t_wall": float(row["t_wall"]),
                        "elapsed_s": float(row["elapsed_s"]),
                        "pid": int(row["pid"]),
                        "cpu_pct": float(row["cpu_pct_total_cores"]),
                        "ws_mb": float(row["working_set_mb"]),
                        "priv_mb": float(row["private_mb"]),
                    }
                )

    perf_windows = {"off": [], "on": []}
    for ev in events:
        if ev.get("kind") == "perf_window":
            wtype = ev["mode"]
            st = _csv_window_stats(csv_rows, ev["t_start"], ev["t_end"])
            st["window_index"] = ev["window_index"]
            st["f3_screenshot"] = ev.get("f3_screenshot")
            perf_windows[wtype].append(st)

    def _agg_windows(wl: list[dict]) -> dict:
        valid = [w for w in wl if w.get("samples", 0) > 0]
        if not valid:
            return {"windows": 0}
        return {
            "windows": len(valid),
            "cpu_pct_mean_across_windows": round(statistics.mean(w["cpu_pct_mean"] for w in valid), 2),
            "ws_mb_mean_across_windows": round(statistics.mean(w["ws_mb_mean"] for w in valid), 2),
            "ws_mb_max_across_windows": round(max(w["ws_mb_max"] for w in valid), 2),
            "priv_mb_mean_across_windows": round(statistics.mean(w["priv_mb_mean"] for w in valid), 2),
            "priv_mb_max_across_windows": round(max(w["priv_mb_max"] for w in valid), 2),
            "total_samples": sum(w["samples"] for w in valid),
        }

    off_agg = _agg_windows(perf_windows["off"])
    on_agg = _agg_windows(perf_windows["on"])
    all_ws_stdev = round(statistics.pstdev([r["ws_mb"] for r in csv_rows]), 3) if len(csv_rows) > 1 else 0.0
    all_cpu_stdev = round(statistics.pstdev([r["cpu_pct"] for r in csv_rows]), 3) if len(csv_rows) > 1 else 0.0

    def _luma(lbl: str, roi: str = "chamber") -> float | None:
        return by_label[lbl][roi]["mean_luma"] if lbl in by_label else None

    base_off = _luma("chamber_dark_off")
    glow_luma = _luma("vanilla_glowstone_on")
    cleanup_luma = _luma("post_cleanup_off")

    comparisons = {}
    for fx_short in ("sword_trail", "projectile_impact", "transformation_aura"):
        lbl_light = f"{fx_short}_light"
        lbl_nolight = f"{fx_short}_nolight"
        lbl_noshadow = f"{fx_short}_noshadow"
        c = {
            "off_chamber_luma": base_off,
            "light_chamber_luma": _luma(lbl_light, "chamber"),
            "nolight_chamber_luma": _luma(lbl_nolight, "chamber"),
            "noshadow_chamber_luma": _luma(lbl_noshadow, "chamber"),
            "light_lit_wall_luma": _luma(lbl_light, "lit_wall"),
            "nolight_lit_wall_luma": _luma(lbl_nolight, "lit_wall"),
            "noshadow_lit_wall_luma": _luma(lbl_noshadow, "lit_wall"),
            "light_shadow_wall_luma": _luma(lbl_light, "shadow_wall"),
            "noshadow_shadow_wall_luma": _luma(lbl_noshadow, "shadow_wall"),
        }
        if c["light_chamber_luma"] is not None and base_off is not None:
            c["delta_light_vs_off_chamber"] = round(c["light_chamber_luma"] - base_off, 3)
        if c["light_lit_wall_luma"] is not None and c["nolight_lit_wall_luma"] is not None:
            c["delta_light_vs_nolight_wall"] = round(c["light_lit_wall_luma"] - c["nolight_lit_wall_luma"], 3)
        if c["light_shadow_wall_luma"] is not None and c["noshadow_shadow_wall_luma"] is not None and base_off is not None:
            base_sh = _luma("chamber_dark_off", "shadow_wall")
            if base_sh is not None:
                ns_delta = max(0.0, c["noshadow_shadow_wall_luma"] - base_sh)
                lt_delta = max(0.0, c["light_shadow_wall_luma"] - base_sh)
                c["pillar_shadow_bleed_reduction_ratio"] = round((ns_delta - lt_delta) / ns_delta, 4) if ns_delta > 0.5 else None
        comparisons[fx_short] = c

    rear_off = _luma("rear_room_dark_off", "rear_room")
    rear_ns = _luma("rear_room_noshadow_bleed", "rear_room")
    rear_vs = _luma("rear_room_voxel_shadow", "rear_room")
    rear_bleed = {
        "rear_off_luma": rear_off,
        "rear_noshadow_luma": rear_ns,
        "rear_voxel_shadow_luma": rear_vs,
        "noshadow_bleed_delta": round(rear_ns - rear_off, 3) if (rear_ns is not None and rear_off is not None) else None,
        "voxel_shadow_bleed_delta": round(rear_vs - rear_off, 3) if (rear_vs is not None and rear_off is not None) else None,
        "behind_wall_bleed_reduction_ratio": (
            round(((rear_ns - rear_off) - (rear_vs - rear_off)) / (rear_ns - rear_off), 4)
            if (rear_ns is not None and rear_vs is not None and rear_off is not None and (rear_ns - rear_off) > 0.5)
            else None
        ),
    }

    best_shadow_reduction = max(
        [
            v
            for v in [
                rear_bleed.get("behind_wall_bleed_reduction_ratio"),
                comparisons.get("projectile_impact", {}).get("pillar_shadow_bleed_reduction_ratio"),
                comparisons.get("transformation_aura", {}).get("pillar_shadow_bleed_reduction_ratio"),
            ]
            if v is not None
        ],
        default=None,
    )

    off_durations = [w.get("duration_s", 0.0) for w in perf_windows["off"]]
    on_durations = [w.get("duration_s", 0.0) for w in perf_windows["on"]]
    dur_min = ACCEPTANCE_CRITERIA["perf_windows_duration_match"]["min"]
    dur_max = ACCEPTANCE_CRITERIA["perf_windows_duration_match"]["max"]
    perf_duration_ok = (
        len(off_durations) == 3
        and len(on_durations) == 3
        and all(dur_min <= d <= dur_max for d in off_durations + on_durations)
    )

    perf_only_mode = not (out_dir / "framebuffer" / "00_chamber_dark_off.png").exists()
    checks = {
        "runtime_zero_fx_load_errors": len(load_errors) == 0,
        "fx_cache_reload_confirmed": len(cache_clears) >= 1,
        "perf_windows_off_count": len(perf_windows["off"]) == 3,
        "perf_windows_on_count": len(perf_windows["on"]) == 3,
        "perf_windows_duration_match": perf_duration_ok,
        "perf_telemetry_non_constant": (all_ws_stdev > 0.0 and all_cpu_stdev > 0.0),
    }
    if not perf_only_mode:
        checks.update({
            "dark_baseline_chamber_luma_max": (base_off is not None and base_off <= ACCEPTANCE_CRITERIA["dark_baseline_chamber_luma_max"]["target"]),
            "vanilla_glowstone_chamber_delta_min": (
                glow_luma is not None and base_off is not None and (glow_luma - base_off) >= ACCEPTANCE_CRITERIA["vanilla_glowstone_chamber_delta_min"]["target"]
            ),
            "fx_light_vs_off_chamber_delta_min": all(
                comparisons[k].get("delta_light_vs_off_chamber", -999) >= ACCEPTANCE_CRITERIA["fx_light_vs_off_chamber_delta_min"]["target"]
                for k in ("sword_trail", "projectile_impact", "transformation_aura")
            ),
            "fx_light_vs_nolight_wall_delta_min": all(
                comparisons[k].get("delta_light_vs_nolight_wall", -999) >= ACCEPTANCE_CRITERIA["fx_light_vs_nolight_wall_delta_min"]["target"]
                for k in ("sword_trail", "projectile_impact", "transformation_aura")
            ),
            "voxel_shadow_occluder_or_bleed_reduction_min": (
                best_shadow_reduction is not None
                and best_shadow_reduction >= ACCEPTANCE_CRITERIA["voxel_shadow_occluder_or_bleed_reduction_min"]["target"]
            ),
            "cleanup_residual_delta_max": (
                cleanup_luma is not None and base_off is not None and abs(cleanup_luma - base_off) <= ACCEPTANCE_CRITERIA["cleanup_residual_delta_max"]["target"]
            ),
        })

    summary = {
        "out_dir": str(out_dir),
        "mode": "perf_only" if perf_only_mode else "full",
        "acceptance_criteria": ACCEPTANCE_CRITERIA,
        "checks": checks,
        "all_checks_passed": all(checks.values()),
        "log_diagnostics": {
            "fx_load_errors_count": len(load_errors),
            "fx_load_errors": load_errors[:10],
            "cache_clear_lines": cache_clears,
            "missing_or_negative_ctrl_lines": [ln for ln in missing_cmd_err if "nao_existe_f2" in ln][:5],
        },
        "controls": {
            "chamber_dark_off_luma": base_off,
            "vanilla_glowstone_chamber_luma": glow_luma,
            "vanilla_glowstone_delta": round(glow_luma - base_off, 3) if (glow_luma is not None and base_off is not None) else None,
            "post_cleanup_chamber_luma": cleanup_luma,
            "cleanup_residual_delta": round(cleanup_luma - base_off, 3) if (cleanup_luma is not None and base_off is not None) else None,
        },
        "fx_comparisons": comparisons,
        "behind_wall_bleed_test": rear_bleed,
        "best_shadow_reduction_ratio": best_shadow_reduction,
        "performance": {
            "off_windows": perf_windows["off"],
            "on_windows": perf_windows["on"],
            "off_aggregate": off_agg,
            "on_aggregate": on_agg,
            "process_csv_total_samples": len(csv_rows),
            "process_csv_ws_mb_stdev": all_ws_stdev,
            "process_csv_cpu_pct_stdev": all_cpu_stdev,
        },
        "screenshots_roi_metrics": png_stats,
    }
    (out_dir / "f2_summary.json").write_text(json.dumps(summary, indent=2, ensure_ascii=False), encoding="utf-8")
    return summary


def _run_perf_windows(hwnd, proc_pid, ev, shots, window_s: float = 30.0):
    """Run 3x30s OFF followed by 3x30s ON with equal wall-clock durations and F3 outside [t_ws, t_we]."""
    # 3x30s OFF baseline performance telemetry
    cmd(hwnd, "/debug start", "perf_off_debug_start", proc_pid, ev)
    for w_idx in (1, 2, 3):
        t_ws = time.time()
        deadline = time.monotonic() + window_s
        rem = deadline - time.monotonic()
        if rem > 0:
            time.sleep(rem)
        t_we = time.time()
        toggle_f3(hwnd, proc_pid, ev, f"perf_off_w{w_idx}_f3_on")
        f3_p = shot(hwnd, shots, f"perf_off_w{w_idx}_f3", proc_pid, ev)
        toggle_f3(hwnd, proc_pid, ev, f"perf_off_w{w_idx}_f3_off")
        ev("perf_window", mode="off", window_index=w_idx, t_start=t_ws, t_end=t_we, f3_screenshot=f3_p.name if f3_p else None)
    cmd(hwnd, "/debug stop", "perf_off_debug_stop", proc_pid, ev)
    time.sleep(0.5)

    # 3x30s ON active load performance telemetry (FX scheduled inside [t_ws, deadline])
    cmd(hwnd, "/debug start", "perf_on_debug_start", proc_pid, ev)
    cmd(hwnd, "/photon fx photon:fx_f2_transformation_aura_light entity @e[tag=f2_dummy,limit=1]", "perf_on_aura_start", proc_pid, ev)
    for w_idx in (1, 2, 3):
        t_ws = time.time()
        deadline = time.monotonic() + window_s
        step = 0
        while time.monotonic() < deadline - 4.5:
            cmd(hwnd, "/photon fx photon:fx_f2_projectile_impact_light block 2 -59 -1", f"perf_on_w{w_idx}_imp_{step}", proc_pid, ev)
            if time.monotonic() >= deadline - 3.0:
                step += 1
                break
            cmd(hwnd, "/tp @e[tag=f2_slash,limit=1] 1.0 -59.3 -2.8", f"perf_on_w{w_idx}_rst_{step}", proc_pid, ev)
            fast_cmd(hwnd, "/photon fx photon:fx_f2_sword_trail_light entity @e[tag=f2_slash,limit=1]", f"perf_on_w{w_idx}_trl_{step}", proc_pid, ev)
            fast_cmd(hwnd, '/data merge entity @e[tag=f2_slash,limit=1] {Motion:[0.40d,0.08d,0.12d]}', f"perf_on_w{w_idx}_swp_{step}", proc_pid, ev)
            step += 1
            sleep_left = deadline - time.monotonic()
            if sleep_left > 1.5:
                time.sleep(min(1.5, sleep_left))
        rem = deadline - time.monotonic()
        if rem > 0:
            time.sleep(rem)
        t_we = time.time()
        toggle_f3(hwnd, proc_pid, ev, f"perf_on_w{w_idx}_f3_on")
        f3_p = shot(hwnd, shots, f"perf_on_w{w_idx}_f3", proc_pid, ev)
        toggle_f3(hwnd, proc_pid, ev, f"perf_on_w{w_idx}_f3_off")
        ev("perf_window", mode="on", window_index=w_idx, t_start=t_ws, t_end=t_we, steps_executed=step, f3_screenshot=f3_p.name if f3_p else None)
    cmd(hwnd, "/debug stop", "perf_on_debug_stop", proc_pid, ev)
    cmd(hwnd, "/photon fx remove entity @e[tag=f2_dummy] true", "perf_on_aura_stop", proc_pid, ev)
    cmd(hwnd, "/photon fx remove entity @e[tag=f2_slash] true", "perf_on_slash_stop", proc_pid, ev)
    cmd(hwnd, "/photon fx remove block 2 -59 -1 true", "perf_on_block_stop", proc_pid, ev)
    time.sleep(1.5)
    shot(hwnd, shots, "post_perf_restored_off", proc_pid, ev)


def _setup_chamber_and_entities(hwnd, proc_pid, ev):
    setup_cmds = [
        "/gamemode creative @p",
        "/time set 18000",
        "/weather clear",
        "/gamerule doDaylightCycle false",
        "/gamerule doMobSpawning false",
        "/kill @e[type=!minecraft:player]",
        "/fill -6 -61 -7 9 -52 7 minecraft:obsidian hollow",
        "/fill -5 -60 -6 8 -53 6 minecraft:air",
        "/fill -5 -60 -6 8 -53 -6 minecraft:black_concrete",
        "/fill -5 -61 -5 8 -61 -3 minecraft:deepslate_tiles",
        "/fill -5 -61 -2 8 -61 0 minecraft:white_concrete",
        "/fill 8 -60 -5 8 -53 0 minecraft:white_concrete",
        "/fill -5 -60 1 8 -53 1 minecraft:stone_bricks",
        "/fill 4 -60 -2 4 -58 -2 minecraft:obsidian",
        "/fill -5 -61 2 8 -61 6 minecraft:white_concrete",
        "/fill 8 -60 2 8 -53 6 minecraft:white_concrete",
        "/setblock -4 -60 -3 minecraft:obsidian",
        "/setblock -1 -60 3 minecraft:obsidian",
        '/summon minecraft:armor_stand 2.5 -60.0 -0.5 {NoGravity:1b,Invulnerable:1b,ShowArms:1b,Tags:["f2_dummy"]}',
        '/summon minecraft:armor_stand 1.0 -59.3 -2.8 {NoGravity:1b,Invulnerable:1b,ShowArms:1b,Tags:["f2_slash"]}',
        "/photon_client clear_client_fx_cache",
    ]
    for idx, c in enumerate(setup_cmds):
        cmd(hwnd, c, f"setup_{idx:02d}", proc_pid, ev)
    cmd(hwnd, "/tp @p -3.5 -59.0 -2.5 -82 12", "cam_front", proc_pid, ev)
    time.sleep(0.5)


def run_perf_only(sub_dir_name: str = "f2_perf30", round_dir: Path | None = None):
    out = (round_dir or ROUND_DIR) / sub_dir_name
    shots = out / "framebuffer"
    out.mkdir(parents=True, exist_ok=True)
    shots.mkdir(parents=True, exist_ok=True)
    for old_png in shots.glob("*.png"):
        old_png.unlink()
    events = []

    def ev(kind, **kw):
        rec = {"t_wall": round(time.time(), 3), "kind": kind, **kw}
        events.append(rec)
        print("[F2-PERF30]", json.dumps(rec, ensure_ascii=False), flush=True)

    PROFILE.mkdir(parents=True, exist_ok=True)
    ensure_options_txt()
    create_world_1211(ev)
    command = launch_mc()
    log_path = out / "client_console.log"
    logf = open(log_path, "w", encoding="utf-8")
    proc = subprocess.Popen(command, cwd=str(PROFILE), stdout=logf, stderr=subprocess.STDOUT)
    ev("client_launched", pid=proc.pid, java=JAVA, version=VERSION_ID, mc_dir=str(MC_DIR), sub_dir=sub_dir_name, mode="perf_only")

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
        hwnd, title = find_window(proc.pid)
        ev("window", hwnd=hwnd, title=title, pid=proc.pid)
        if not hwnd:
            return 1
        verify_hwnd(hwnd, proc.pid)
        sampler_th = start_pid_sampler(proc.pid, out / "process_metrics.csv", stop_sampler)
        _setup_chamber_and_entities(hwnd, proc.pid, ev)
        _run_perf_windows(hwnd, proc.pid, ev, shots, window_s=30.0)
    except Guard as g:
        ev("input_aborted", reason=str(g))
        return 1
    finally:
        stop_sampler.set()
        if sampler_th is not None:
            sampler_th.join(timeout=3)
        if hwnd and proc.poll() is None:
            try:
                verify_hwnd(hwnd, proc.pid)
                user32.PostMessageW(hwnd, WM_CLOSE, 0, 0)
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
        cfg = PROFILE / "config" / "photon-client.toml"
        if cfg.exists():
            shutil.copy2(cfg, out / "photon-client.toml")
        (out / "events.json").write_text(json.dumps(events, indent=2, ensure_ascii=False), encoding="utf-8")

    summary = analyze_run(out)
    print("[F2-SUMMARY]", json.dumps(summary["checks"], ensure_ascii=False), flush=True)
    return 0 if summary["all_checks_passed"] else 1


def run_full(sub_dir_name: str = "f2_full", round_dir: Path | None = None):
    out = (round_dir or ROUND_DIR) / sub_dir_name
    shots = out / "framebuffer"
    out.mkdir(parents=True, exist_ok=True)
    shots.mkdir(parents=True, exist_ok=True)
    for old_png in shots.glob("*.png"):
        old_png.unlink()
    events = []

    def ev(kind, **kw):
        rec = {"t_wall": round(time.time(), 3), "kind": kind, **kw}
        events.append(rec)
        print("[F2-FULL]", json.dumps(rec, ensure_ascii=False), flush=True)

    PROFILE.mkdir(parents=True, exist_ok=True)
    ensure_options_txt()
    create_world_1211(ev)
    command = launch_mc()
    log_path = out / "client_console.log"
    logf = open(log_path, "w", encoding="utf-8")
    proc = subprocess.Popen(command, cwd=str(PROFILE), stdout=logf, stderr=subprocess.STDOUT)
    ev("client_launched", pid=proc.pid, java=JAVA, version=VERSION_ID, mc_dir=str(MC_DIR), sub_dir=sub_dir_name)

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
        hwnd, title = find_window(proc.pid)
        ev("window", hwnd=hwnd, title=title, pid=proc.pid)
        if not hwnd:
            return 1
        verify_hwnd(hwnd, proc.pid)
        sampler_th = start_pid_sampler(proc.pid, out / "process_metrics.csv", stop_sampler)

        # World rules + enclosed dark chamber + rear sealed bleed test room
        setup_cmds = [
            "/gamemode creative @p",
            "/time set 18000",
            "/weather clear",
            "/gamerule doDaylightCycle false",
            "/gamerule doMobSpawning false",
            "/kill @e[type=!minecraft:player]",
            # Sealed obsidian outer shell (-6..-7 to 9..7, -61..-52)
            "/fill -6 -61 -7 9 -52 7 minecraft:obsidian hollow",
            # Clear interior space completely
            "/fill -5 -60 -6 8 -53 6 minecraft:air",
            # Left wall dark contrast (z=-6)
            "/fill -5 -60 -6 8 -53 -6 minecraft:black_concrete",
            # Front chamber floor: dark tiles on left, bright white on center/right
            "/fill -5 -61 -5 8 -61 -3 minecraft:deepslate_tiles",
            "/fill -5 -61 -2 8 -61 0 minecraft:white_concrete",
            # Front chamber white back wall (x=8, z=-5..0) to reveal dynamic light + shadow
            "/fill 8 -60 -5 8 -53 0 minecraft:white_concrete",
            # Sealed opaque dividing wall at z=1 separating front lit room (z<=0) from rear dark room (z>=2)
            "/fill -5 -60 1 8 -53 1 minecraft:stone_bricks",
            # Pillar occluder inside front chamber casting shadow diagonally onto left white wall (x=8, z=-5..-3)
            "/fill 4 -60 -2 4 -58 -2 minecraft:obsidian",
            # Rear sealed dark room: white concrete walls & floor so ANY bleed shows up sharply
            "/fill -5 -61 2 8 -61 6 minecraft:white_concrete",
            "/fill 8 -60 2 8 -53 6 minecraft:white_concrete",
            # Front camera plinth (-4, -60, -3) -> player stands at foot y=-59, eye y=-57.38
            "/setblock -4 -60 -3 minecraft:obsidian",
            # Rear camera plinth (-1, -60, 3) -> close to dividing wall z=1 (distance ~3.5b to light)
            "/setblock -1 -60 3 minecraft:obsidian",
            # Persistent target dummy at (2.5, -60.0, -0.5) near dividing wall z=1 & right of pillar
            '/summon minecraft:armor_stand 2.5 -60.0 -0.5 {NoGravity:1b,Invulnerable:1b,ShowArms:1b,Tags:["f2_dummy"]}',
            # Persistent slash carrier for sword_trail motion sweep
            '/summon minecraft:armor_stand 1.0 -59.3 -2.8 {NoGravity:1b,Invulnerable:1b,ShowArms:1b,Tags:["f2_slash"]}',
            "/photon_client clear_client_fx_cache",
        ]
        for idx, c in enumerate(setup_cmds):
            cmd(hwnd, c, f"setup_{idx:02d}", proc.pid, ev)
        time.sleep(1.0)

        FRONT_CAM = "/tp @p -3.5 -59.0 -2.5 -82 12"
        REAR_CAM = "/tp @p -0.5 -59.0 3.5 -65 15"

        def go_front():
            cmd(hwnd, FRONT_CAM, "cam_front", proc.pid, ev)
            time.sleep(0.35)

        def go_rear():
            cmd(hwnd, REAR_CAM, "cam_rear", proc.pid, ev)
            time.sleep(0.35)

        # 1. Clean Dark Chamber OFF baseline + F3 render-only HUD baseline
        go_front()
        time.sleep(0.4)
        shot(hwnd, shots, "chamber_dark_off", proc.pid, ev)
        toggle_f3(hwnd, proc.pid, ev, "f3_on_baseline")
        shot(hwnd, shots, "f3_dark_baseline", proc.pid, ev)
        toggle_f3(hwnd, proc.pid, ev, "f3_off_baseline")

        # 2. Vanilla Glowstone positive control (real MC block light -> verify room responds + cleanup)
        cmd(hwnd, "/setblock 2 -59 -1 minecraft:glowstone", "vanilla_glowstone_set", proc.pid, ev)
        time.sleep(0.5)
        shot(hwnd, shots, "vanilla_glowstone_on", proc.pid, ev)
        toggle_f3(hwnd, proc.pid, ev, "f3_on_glowstone")
        shot(hwnd, shots, "f3_vanilla_glowstone", proc.pid, ev)
        toggle_f3(hwnd, proc.pid, ev, "f3_off_glowstone")
        cmd(hwnd, "/setblock 2 -59 -1 minecraft:air", "vanilla_glowstone_clear", proc.pid, ev)
        time.sleep(0.5)

        # 3. Missing FX negative control
        cmd(hwnd, "/photon fx photon:nao_existe_f2 block 2 -59 -1", "negative_ctrl_missing_fx", proc.pid, ev)
        time.sleep(0.4)
        shot(hwnd, shots, "negative_ctrl_missing_fx", proc.pid, ev)

        # 4. FX 1: Sword Trail (_nolight vs _light with smooth NoGravity motion)
        for variant in ("nolight", "light"):
            fx_loc = f"photon:fx_f2_sword_trail_{variant}"
            cmd(hwnd, "/tp @e[tag=f2_slash,limit=1] 1.0 -59.3 -2.8", f"slash_reset_{variant}", proc.pid, ev)
            cmd(hwnd, '/data merge entity @e[tag=f2_slash,limit=1] {Motion:[0.0d,0.0d,0.0d]}', f"slash_halt_{variant}", proc.pid, ev)
            time.sleep(0.25)
            fast_cmd(hwnd, f"/photon fx {fx_loc} entity @e[tag=f2_slash,limit=1]", f"trigger_sword_trail_{variant}", proc.pid, ev)
            fast_cmd(hwnd, '/data merge entity @e[tag=f2_slash,limit=1] {Motion:[0.40d,0.08d,0.12d]}', f"slash_sweep_{variant}", proc.pid, ev)
            time.sleep(0.42)
            shot(hwnd, shots, f"sword_trail_{variant}", proc.pid, ev)
            cmd(hwnd, "/photon fx remove entity @e[tag=f2_slash] true", f"remove_sword_trail_{variant}", proc.pid, ev)
            time.sleep(1.0)

        # 5. FX 2: Projectile Impact (_nolight, _noshadow, _light)
        for variant in ("nolight", "noshadow", "light"):
            fx_loc = f"photon:fx_f2_projectile_impact_{variant}"
            cmd(hwnd, f"/photon fx {fx_loc} block 2 -59 -1", f"trigger_impact_{variant}", proc.pid, ev)
            time.sleep(0.40)
            shot(hwnd, shots, f"projectile_impact_{variant}", proc.pid, ev)
            cmd(hwnd, "/photon fx remove block 2 -59 -1 true", f"remove_impact_{variant}", proc.pid, ev)
            time.sleep(1.1)

        # 6. FX 3: Transformation Aura (_nolight, _noshadow, _light) + F3 active light render-only proof
        for variant in ("nolight", "noshadow", "light"):
            fx_loc = f"photon:fx_f2_transformation_aura_{variant}"
            cmd(hwnd, f"/photon fx {fx_loc} entity @e[tag=f2_dummy,limit=1]", f"trigger_aura_{variant}", proc.pid, ev)
            time.sleep(1.0)
            shot(hwnd, shots, f"transformation_aura_{variant}", proc.pid, ev)
            if variant == "light":
                toggle_f3(hwnd, proc.pid, ev, "f3_on_aura_light")
                shot(hwnd, shots, "f3_transformation_aura_light", proc.pid, ev)
                toggle_f3(hwnd, proc.pid, ev, "f3_off_aura_light")
            cmd(hwnd, "/photon fx remove entity @e[tag=f2_dummy] true", f"remove_aura_{variant}", proc.pid, ev)
            time.sleep(1.1)

        # 7. Behind-Wall Bleed Test (sealed rear room z>=2 while FX shines at (2.5,-60,-0.5) across z=1 wall)
        go_rear()
        time.sleep(0.4)
        shot(hwnd, shots, "rear_room_dark_off", proc.pid, ev)
        cmd(hwnd, "/photon fx photon:fx_f2_transformation_aura_noshadow entity @e[tag=f2_dummy,limit=1]", "rear_aura_noshadow", proc.pid, ev)
        time.sleep(1.1)
        shot(hwnd, shots, "rear_room_noshadow_bleed", proc.pid, ev)
        cmd(hwnd, "/photon fx remove entity @e[tag=f2_dummy] true", "rear_remove_noshadow", proc.pid, ev)
        time.sleep(1.1)
        cmd(hwnd, "/photon fx photon:fx_f2_transformation_aura_light entity @e[tag=f2_dummy,limit=1]", "rear_aura_light", proc.pid, ev)
        time.sleep(1.1)
        shot(hwnd, shots, "rear_room_voxel_shadow", proc.pid, ev)
        cmd(hwnd, "/photon fx remove entity @e[tag=f2_dummy] true", "rear_remove_light", proc.pid, ev)
        time.sleep(1.2)

        # 8. Return to front chamber -> verify complete cleanup/restoration to dark baseline
        go_front()
        cmd(hwnd, "/photon fx remove block 2 -59 -1 true", "cleanup_final_block", proc.pid, ev)
        cmd(hwnd, "/photon fx remove entity @e[tag=f2_dummy] true", "cleanup_final_dummy", proc.pid, ev)
        cmd(hwnd, "/photon fx remove entity @e[tag=f2_slash] true", "cleanup_final_slash", proc.pid, ev)
        time.sleep(1.8)
        shot(hwnd, shots, "post_cleanup_off", proc.pid, ev)

        # 9-10. 3x30s OFF vs 3x30s ON performance telemetry (equal wall-clock windows, F3 outside window)
        _run_perf_windows(hwnd, proc.pid, ev, shots, window_s=30.0)

    except Guard as g:
        ev("input_aborted", reason=str(g))
        return 1
    finally:
        stop_sampler.set()
        if sampler_th is not None:
            sampler_th.join(timeout=3)
        if hwnd and proc.poll() is None:
            try:
                verify_hwnd(hwnd, proc.pid)
                user32.PostMessageW(hwnd, WM_CLOSE, 0, 0)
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
        cfg = PROFILE / "config" / "photon-client.toml"
        if cfg.exists():
            shutil.copy2(cfg, out / "photon-client.toml")
        dbg_dir = PROFILE / "debug"
        if dbg_dir.exists():
            out_dbg = out / "mc_debug_profiles"
            out_dbg.mkdir(exist_ok=True)
            for p in sorted(dbg_dir.glob("profile-results-*.txt"))[-4:]:
                shutil.copy2(p, out_dbg / p.name)
        (out / "events.json").write_text(json.dumps(events, indent=2, ensure_ascii=False), encoding="utf-8")

    summary = analyze_run(out)
    print("[F2-SUMMARY]", json.dumps(summary["checks"], ensure_ascii=False), flush=True)
    return 0


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--smoke", action="store_true", help="Run F2 isolated smoke boot & inspect config/ldlib2/photonlight.")
    ap.add_argument("--full", action="store_true", help="Run full F2 dark-room, dynamic-light/shadow, bleed & 3x30s perf capture.")
    ap.add_argument("--perf-only", action="store_true", help="Run isolated 3x30s OFF vs ON perf telemetry only (no visual tests).")
    ap.add_argument("--subdir", default="f2_full", help="Output subdirectory under ROUND_DIR for --full, --perf-only, or --analyze-only.")
    ap.add_argument("--round-id", default=None, help="Optional round directory name under Docs/poderes/qa/antigravity/f/.")
    ap.add_argument("--analyze-only", action="store_true", help="Re-run ROI/CSV analysis on existing ROUND_DIR/subdir without launching MC.")
    args = ap.parse_args()
    target_round = (ROUND_DIR.parent / args.round_id) if args.round_id else ROUND_DIR
    if args.analyze_only:
        summary = analyze_run(target_round / args.subdir)
        print(json.dumps({"checks": summary["checks"], "all_checks_passed": summary["all_checks_passed"]}, indent=2))
        return 0
    if args.perf_only:
        return run_perf_only(args.subdir, target_round)
    if args.full:
        return run_full(args.subdir, target_round)
    if args.smoke:
        return run_smoke()
    raise SystemExit("Pass --smoke, --full, or --analyze-only.")


if __name__ == "__main__":
    raise SystemExit(main())
