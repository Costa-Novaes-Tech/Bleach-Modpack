import csv
import ctypes
import ctypes.wintypes as wt
import gzip
import hashlib
import io
import json
import math
import shutil
import statistics
import struct
import subprocess
import sys
import threading
import time
import zipfile
from datetime import datetime
from pathlib import Path

WORKTREE = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab")
MC_RUNTIME = Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-teste-mods\build\visual-lab\minecraft")
PY_DEPS = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack\build\visual-lab\python-deps")
DOWNLOADS = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack\build\visual-lab\downloads")
JAVA = Path(r"C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\bin\java.exe")

PROFILE = WORKTREE / "build" / "g3-profile"
G2_SHADER_SRC = WORKTREE / "render-lab" / "g2" / "shaderpack"
COMP_ZIP = DOWNLOADS / "ComplementaryReimagined_r5.2.2.zip"

G3_DIR = WORKTREE / "render-lab" / "g3"
EVIDENCE = G3_DIR / "evidencias_g3"
SHOTS = EVIDENCE / "screenshots"
LOGS = EVIDENCE / "logs"
PROF_ZIPS = EVIDENCE / "profiling_zips"

sys.path.insert(0, str(PY_DEPS))
import minecraft_launcher_lib as mll  # noqa: E402

user32 = ctypes.WinDLL("user32", use_last_error=True)
kernel32 = ctypes.WinDLL("kernel32", use_last_error=True)
psapi = ctypes.WinDLL("psapi", use_last_error=True)

WM_KEYDOWN, WM_KEYUP, WM_CHAR, WM_CLOSE = 0x0100, 0x0101, 0x0102, 0x0010
EXT_VKS = {0x21, 0x22, 0x23, 0x24, 0x25, 0x26, 0x27, 0x28, 0x2D, 0x2E}
VK_T, VK_BACK, VK_RETURN, VK_F1, VK_F2, VK_F3, VK_L = 0x54, 0x08, 0x0D, 0x70, 0x71, 0x72, 0x4C


def sha256_file(p: Path) -> str:
    return hashlib.sha256(p.read_bytes()).hexdigest()


def find_window_for_pid(pid: int):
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


def verify_hwnd(hwnd, expected_pid: int):
    if not user32.IsWindow(hwnd):
        raise RuntimeError(f"Invalid hwnd={hwnd}")
    p = wt.DWORD()
    user32.GetWindowThreadProcessId(hwnd, ctypes.byref(p))
    if p.value != expected_pid:
        raise RuntimeError(f"hwnd={hwnd} belongs to pid={p.value}, expected={expected_pid}")


def send_key(hwnd, vk: int, expected_pid: int, hold: float = 0.05):
    verify_hwnd(hwnd, expected_pid)
    sc = user32.MapVirtualKeyW(vk, 0)
    ext = (1 << 24) if vk in EXT_VKS else 0
    lp_dn = ext | (sc << 16) | 1
    lp_up = ext | (sc << 16) | 0xC0000001
    user32.PostMessageW(hwnd, WM_KEYDOWN, vk, lp_dn)
    time.sleep(hold)
    user32.PostMessageW(hwnd, WM_KEYUP, vk, lp_up)
    time.sleep(0.06)


def send_f3_l(hwnd, expected_pid: int):
    verify_hwnd(hwnd, expected_pid)
    sc_f3 = user32.MapVirtualKeyW(VK_F3, 0)
    sc_l = user32.MapVirtualKeyW(VK_L, 0)
    user32.PostMessageW(hwnd, WM_KEYDOWN, VK_F3, (sc_f3 << 16) | 1)
    time.sleep(0.08)
    user32.PostMessageW(hwnd, WM_KEYDOWN, VK_L, (sc_l << 16) | 1)
    time.sleep(0.08)
    user32.PostMessageW(hwnd, WM_KEYUP, VK_L, (sc_l << 16) | 0xC0000001)
    time.sleep(0.05)
    user32.PostMessageW(hwnd, WM_KEYUP, VK_F3, (sc_f3 << 16) | 0xC0000001)


def send_text(hwnd, s: str, expected_pid: int):
    verify_hwnd(hwnd, expected_pid)
    for ch in s:
        user32.PostMessageW(hwnd, WM_CHAR, ord(ch), 1)
        time.sleep(0.008)


def send_command(hwnd, command: str, expected_pid: int):
    send_key(hwnd, VK_T, expected_pid)
    time.sleep(0.20)
    send_key(hwnd, VK_BACK, expected_pid)
    time.sleep(0.05)
    send_text(hwnd, command, expected_pid)
    time.sleep(0.08)
    send_key(hwnd, VK_RETURN, expected_pid)
    time.sleep(0.22)


class _PROCESS_MEMORY_COUNTERS_EX(ctypes.Structure):
    _fields_ = [
        ("cb", wt.DWORD), ("PageFaultCount", wt.DWORD),
        ("PeakWorkingSetSize", ctypes.c_size_t), ("WorkingSetSize", ctypes.c_size_t),
        ("QuotaPeakPagedPoolUsage", ctypes.c_size_t), ("QuotaPagedPoolUsage", ctypes.c_size_t),
        ("QuotaPeakNonPagedPoolUsage", ctypes.c_size_t), ("QuotaNonPagedPoolUsage", ctypes.c_size_t),
        ("PagefileUsage", ctypes.c_size_t), ("PeakPagefileUsage", ctypes.c_size_t),
        ("PrivateUsage", ctypes.c_size_t),
    ]


def start_pid_sampler(pid: int, records: list, stop_evt: threading.Event):
    PROCESS_QUERY_LIMITED_INFORMATION = 0x1000
    h = kernel32.OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, False, pid)
    ncpu = os.cpu_count() or 1

    def _ft(ft):
        return (ft.dwHighDateTime << 32) | ft.dwLowDateTime

    def run():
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
                records.append({"t": now, "cpu_pct": cpu_pct, "ws_mb": ws_mb, "priv_mb": priv_mb})
                prev_proc, prev_wall = cur_proc, now
        if h:
            kernel32.CloseHandle(h)

    th = threading.Thread(target=run, daemon=True)
    th.start()
    return th


import os  # noqa: E402


def build_flat_level_dat(dest: Path):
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

    flat = {
        "type": (S, "minecraft:flat"),
        "settings": (C, {
            "biome": (S, "minecraft:plains"),
            "features": (B, 0),
            "lakes": (B, 0),
            "layers": (LST, (C, [
                {"block": (S, "minecraft:bedrock"), "height": (I, 1)},
                {"block": (S, "minecraft:dirt"), "height": (I, 2)},
                {"block": (S, "minecraft:grass_block"), "height": (I, 1)},
            ])),
            "structure_overrides": (LST, (S, [])),
        }),
    }
    dims = {
        "minecraft:overworld": (C, {"type": (S, "minecraft:overworld"), "generator": (C, flat)}),
        "minecraft:the_nether": (C, {"type": (S, "minecraft:the_nether"), "generator": (C, {
            "type": (S, "minecraft:noise"),
            "settings": (S, "minecraft:nether"),
            "biome_source": (C, {"type": (S, "minecraft:multi_noise"), "preset": (S, "minecraft:nether")}),
        })}),
        "minecraft:the_end": (C, {"type": (S, "minecraft:the_end"), "generator": (C, {
            "type": (S, "minecraft:noise"),
            "settings": (S, "minecraft:end"),
            "biome_source": (C, {"type": (S, "minecraft:the_end")}),
        })}),
    }
    rules = {k: (S, v) for k, v in {
        "doDaylightCycle": "false",
        "doWeatherCycle": "false",
        "doMobSpawning": "false",
        "announceAdvancements": "false",
        "sendCommandFeedback": "false",
    }.items()}
    data = {
        "DataVersion": (I, 3465),
        "version": (I, 19133),
        "LevelName": (S, "g3_bench_world"),
        "GameType": (I, 1),
        "allowCommands": (B, 1),
        "hardcore": (B, 0),
        "Difficulty": (B, 1),
        "initialized": (B, 1),
        "SpawnX": (I, 0),
        "SpawnY": (I, -60),
        "SpawnZ": (I, 0),
        "Time": (L, 0),
        "DayTime": (L, 6000),
        "raining": (B, 0),
        "thundering": (B, 0),
        "rainTime": (I, 999999),
        "thunderTime": (I, 999999),
        "clearWeatherTime": (I, 999999),
        "DragonFight": (C, {}),
        "GameRules": (C, rules),
        "Version": (C, {"Id": (I, 3465), "Name": (S, "1.20.1"), "Series": (S, "main"), "Snapshot": (B, 0)}),
        "WorldGenSettings": (C, {
            "seed": (L, 20261116),
            "generate_features": (B, 0),
            "bonus_chest": (B, 0),
            "dimensions": (C, dims),
        }),
    }
    raw = io.BytesIO()
    raw.write(b"\x0a\x00\x00")
    _p(C, {"Data": (C, data)}, raw)
    dest.parent.mkdir(parents=True, exist_ok=True)
    dest.write_bytes(gzip.compress(raw.getvalue()))


def prepare_profile():
    (PROFILE / "mods").mkdir(parents=True, exist_ok=True)
    (PROFILE / "config").mkdir(parents=True, exist_ok=True)
    (PROFILE / "shaderpacks").mkdir(parents=True, exist_ok=True)
    (PROFILE / "screenshots").mkdir(parents=True, exist_ok=True)

    for old_jar in (PROFILE / "mods").glob("*.jar"):
        old_jar.unlink()
    for mod_name in ("embeddium-0.3.31+mc1.20.1.jar", "oculus-mc1.20.1-1.8.0.jar"):
        shutil.copy2(DOWNLOADS / mod_name, PROFILE / "mods" / mod_name)

    sp_dst = PROFILE / "shaderpacks" / "BleachGraphicsLab-G2"
    if sp_dst.exists():
        shutil.rmtree(sp_dst)
    shutil.copytree(G2_SHADER_SRC, sp_dst)
    shutil.copy2(COMP_ZIP, PROFILE / "shaderpacks" / COMP_ZIP.name)

    (PROFILE / "options.txt").write_text(
        "\n".join([
            "version:3465",
            "tutorialStep:none",
            "onboardAccessibility:false",
            "pauseOnLostFocus:false",
            "renderDistance:8",
            "guiScale:2",
            "enableVsync:false",
            "maxFps:260",
            "fov:0.0",
            "gamma:0.5",
            "soundCategory_master:0.0",
        ]) + "\n",
        encoding="utf-8",
    )

    world_dir = PROFILE / "saves" / "g3_bench_world"
    if world_dir.exists():
        shutil.rmtree(world_dir)
    build_flat_level_dat(world_dir / "level.dat")


def capture_f2_screenshot(hwnd, expected_pid: int, out_name: str) -> Path:
    sdir = PROFILE / "screenshots"
    before = set(sdir.glob("*.png"))
    send_key(hwnd, VK_F2, expected_pid)
    t0 = time.time()
    while time.time() - t0 < 10.0:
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
            dst = SHOTS / f"{out_name}.png"
            dst.write_bytes(data)
            return dst
        time.sleep(0.05)
    raise TimeoutError(f"F2 screenshot did not appear for {out_name}")


def capture_f3l_zip(hwnd, expected_pid: int, dest_name: str) -> Path:
    pdir = PROFILE / "debug" / "profiling"
    pdir.mkdir(parents=True, exist_ok=True)
    before = set(pdir.glob("*.zip"))
    send_f3_l(hwnd, expected_pid)
    t0 = time.time()
    while time.time() - t0 < 22.0:
        new = set(pdir.glob("*.zip")) - before
        if new:
            src = max(new, key=lambda p: p.stat().st_mtime)
            time.sleep(0.4)
            dst = PROF_ZIPS / f"{dest_name}.zip"
            shutil.copy2(src, dst)
            return dst
        time.sleep(0.3)
    raise TimeoutError(f"F3+L profiling zip did not appear for {dest_name}")


def percentile(sorted_vals: list[float], p: float) -> float:
    if not sorted_vals:
        return 0.0
    k = (len(sorted_vals) - 1) * (p / 100.0)
    f = math.floor(k)
    c = math.ceil(k)
    if f == c:
        return sorted_vals[int(k)]
    return sorted_vals[f] * (c - k) + sorted_vals[c] * (k - f)


def parse_profiling_zip(zip_path: Path) -> dict:
    with zipfile.ZipFile(zip_path) as zf:
        tick_lines = zf.read("client/metrics/ticking.csv").decode("utf-8", errors="replace").splitlines()[1:]
        frametimes_ms = [float(ln.split(",")[1]) / 1e6 for ln in tick_lines if "," in ln]

        gpu_vals = []
        if "client/metrics/gpu.csv" in zf.namelist():
            for ln in zf.read("client/metrics/gpu.csv").decode("utf-8", errors="replace").splitlines()[1:]:
                if "," in ln:
                    v = float(ln.split(",")[1])
                    if v > 0.0:
                        gpu_vals.append(v)

        heap_vals = []
        if "client/metrics/jvm.csv" in zf.namelist():
            for ln in zf.read("client/metrics/jvm.csv").decode("utf-8", errors="replace").splitlines()[1:]:
                if "," in ln:
                    heap_vals.append(float(ln.split(",")[1]))

        mspt_vals = []
        if "server/metrics/ticking.csv" in zf.namelist():
            for ln in zf.read("server/metrics/ticking.csv").decode("utf-8", errors="replace").splitlines()[1:]:
                if "," in ln:
                    mspt_vals.append(float(ln.split(",")[1]) / 1e6)

        dev_count = len([n for n in zf.namelist() if n.startswith("client/deviations/ticktime/") and n.endswith(".txt")])

    s = sorted(frametimes_ms)
    mean_ft = statistics.mean(frametimes_ms)
    fps_avg = 1000.0 / mean_ft if mean_ft > 0 else 0.0
    return {
        "frames": len(frametimes_ms),
        "fps_avg": round(fps_avg, 2),
        "ft_mean_ms": round(mean_ft, 3),
        "ft_median_ms": round(statistics.median(s), 3),
        "ft_p95_ms": round(percentile(s, 95.0), 3),
        "ft_p99_ms": round(percentile(s, 99.0), 3),
        "ft_max_ms": round(max(s), 3),
        "stutter_deviations": dev_count,
        "gpu_util_mean_pct": round(statistics.mean(gpu_vals), 2) if gpu_vals else None,
        "jvm_heap_mean_mib": round(statistics.mean(heap_vals), 2) if heap_vals else None,
        "server_mspt_mean": round(statistics.mean(mspt_vals), 3) if mspt_vals else None,
    }


BUILD_COMMANDS = [
    # Scenario A: Vila / Arquitetura, Dia (x=0, z=0)
    "/tp @s 0.5 -57 0.5 0 8",
    "/fill -16 -60 10 16 -50 40 minecraft:air",
    "/fill -14 -61 8 14 -61 38 minecraft:cobblestone",
    "/fill -10 -60 12 -4 -55 18 minecraft:oak_planks",
    "/fill -9 -59 13 -5 -56 17 minecraft:air",
    "/fill -8 -58 12 -6 -57 12 minecraft:glass",
    "/fill 4 -60 14 11 -54 21 minecraft:stone_bricks",
    "/fill 5 -59 15 10 -55 20 minecraft:air",
    "/fill 6 -58 14 9 -56 14 minecraft:glass",
    "/fill -3 -60 22 3 -53 29 minecraft:white_concrete",
    "/fill -2 -59 23 2 -54 28 minecraft:air",
    "/fill -13 -60 26 -13 -56 26 minecraft:oak_log",
    "/fill -15 -56 24 -11 -54 28 minecraft:oak_leaves[persistent=true]",
    "/fill 13 -60 26 13 -56 26 minecraft:oak_log",
    "/fill 11 -56 24 15 -54 28 minecraft:oak_leaves[persistent=true]",

    # Scenario B: Floresta, Noite (x=200, z=0)
    "/tp @s 200.5 -58 2.5 0 6",
    "/fill 185 -60 8 215 -50 38 minecraft:air",
    "/fill 188 -60 12 188 -55 12 minecraft:oak_log",
    "/fill 186 -55 10 190 -53 14 minecraft:oak_leaves[persistent=true]",
    "/fill 195 -60 15 195 -54 15 minecraft:oak_log",
    "/fill 193 -54 13 197 -52 17 minecraft:oak_leaves[persistent=true]",
    "/fill 205 -60 14 205 -55 14 minecraft:oak_log",
    "/fill 203 -55 12 207 -53 16 minecraft:oak_leaves[persistent=true]",
    "/fill 211 -60 18 211 -54 18 minecraft:oak_log",
    "/fill 209 -54 16 213 -52 20 minecraft:oak_leaves[persistent=true]",
    "/fill 199 -60 24 199 -54 24 minecraft:oak_log",
    "/fill 197 -54 22 201 -52 26 minecraft:oak_leaves[persistent=true]",
    "/setblock 192 -59 12 minecraft:lantern",
    "/setblock 208 -59 14 minecraft:lantern",
    "/setblock 200 -59 20 minecraft:lantern",

    # Scenario C: Agua e Chuva (x=400, z=0)
    "/tp @s 400.5 -55 2.5 0 18",
    "/fill 384 -61 8 416 -60 38 minecraft:stone_bricks",
    "/fill 386 -61 10 414 -60 36 minecraft:water",
    "/fill 398 -60 8 402 -60 18 minecraft:oak_planks",
    "/fill 397 -59 10 397 -57 14 minecraft:glass_pane",
    "/fill 403 -59 10 403 -57 14 minecraft:glass_pane",

    # Scenario D: Combate Comum (x=600, z=0)
    "/tp @s 600.5 -57 2.5 0 12",
    "/fill 590 -60 8 610 -54 24 minecraft:stone_bricks",
    "/fill 591 -60 9 609 -55 23 minecraft:air",
    "/fill 591 -60 8 609 -57 8 minecraft:air",
    "/kill @e[type=!minecraft:player]",
]

SPAWN_D_ENTITIES = [
    f"/summon minecraft:zombie {594 + (i % 6) * 2} -60 {12 + (i // 6) * 4} {{NoAI:1b,PersistenceRequired:1b,Invulnerable:1b}}"
    for i in range(12)
] + [
    f"/summon minecraft:skeleton {595 + i * 3} -60 20 {{NoAI:1b,PersistenceRequired:1b,Invulnerable:1b}}"
    for i in range(4)
]

SCENARIOS = [
    {
        "id": "A_vila_dia",
        "tp": "/tp @s 0.5 -57 0.5 0 8",
        "setup": ["/time set 6000", "/weather clear"],
        "particle": None,
    },
    {
        "id": "B_floresta_noite",
        "tp": "/tp @s 200.5 -58 2.5 0 6",
        "setup": ["/time set 18000", "/weather clear"],
        "particle": None,
    },
    {
        "id": "D_combate_comum",
        "tp": "/tp @s 600.5 -57 2.5 0 12",
        "setup": ["/time set 6000", "/weather clear"],
        "particle": "/particle minecraft:flame 600 -59 15 3.5 0.6 2.5 0.01 80 force",
    },
    {
        "id": "C_agua_chuva",
        "tp": "/tp @s 400.5 -55 2.5 0 18",
        "setup": ["/time set 6000", "/weather rain"],
        "particle": None,
    },
]

PROFILES = [
    {
        "id": "01_vanilla_oculus_off",
        "enable_shaders": False,
        "shader_pack": "BleachGraphicsLab-G2",
        "txt_name": None,
        "txt_content": None,
    },
    {
        "id": "02_complementary_potato",
        "enable_shaders": True,
        "shader_pack": "ComplementaryReimagined_r5.2.2.zip",
        "txt_name": "ComplementaryReimagined_r5.2.2.zip.txt",
        "txt_content": "\n".join([
            "SHADOW_QUALITY=-1",
            "shadowDistance=64.0",
            "ENTITY_SHADOWS_DEFINE=-1",
            "WATER_REFLECT_QUALITY=1",
            "BLOCK_REFLECT_QUALITY=0",
            "LIGHTSHAFT_QUALI_DEFINE=0",
            "SSAO_QUALI_DEFINE=2",
            "FXAA_DEFINE=-1",
            "DETAIL_QUALITY=0",
            "CLOUD_QUALITY=1",
            "ANISOTROPIC_FILTER=0",
            "COLORED_LIGHTING=0",
        ]) + "\n",
    },
    {
        "id": "03_g2_minimum",
        "enable_shaders": True,
        "shader_pack": "BleachGraphicsLab-G2",
        "txt_name": "BleachGraphicsLab-G2.txt",
        "txt_content": "COLOR_EFFECT=false\n",
    },
    {
        "id": "04_g2_light",
        "enable_shaders": True,
        "shader_pack": "BleachGraphicsLab-G2",
        "txt_name": "BleachGraphicsLab-G2.txt",
        "txt_content": "COLOR_EFFECT=true\nBLEACH_EXPOSURE=1.03\nBLEACH_SATURATION=1.06\nBLEACH_TINT_STRENGTH=0.15\n",
    },
]


def run_profile(prof: dict, csv_rows: list) -> dict:
    pid_label = prof["id"]
    print(f"=== G3 Profile: {pid_label} ===", flush=True)

    (PROFILE / "config" / "oculus.properties").write_text(
        f"enableShaders={'true' if prof['enable_shaders'] else 'false'}\nshaderPack={prof['shader_pack']}\n",
        encoding="utf-8",
    )
    for fn in ("BleachGraphicsLab-G2.txt", "ComplementaryReimagined_r5.2.2.zip.txt"):
        p = PROFILE / "shaderpacks" / fn
        if p.exists():
            p.unlink()
    if prof["txt_name"]:
        txt_p = PROFILE / "shaderpacks" / prof["txt_name"]
        txt_p.write_text(prof["txt_content"], encoding="utf-8")
        shutil.copy2(txt_p, LOGS / f"{pid_label}.{prof['txt_name']}")

    latest_log = PROFILE / "logs" / "latest.log"
    if latest_log.exists():
        latest_log.unlink()

    options = {
        "username": "GraphicsLabG3",
        "uuid": "00000000-0000-0000-0000-000000000003",
        "token": "0",
        "executablePath": str(JAVA),
        "gameDirectory": str(PROFILE),
        "customResolution": True,
        "resolutionWidth": "1280",
        "resolutionHeight": "720",
        "quickPlaySingleplayer": "g3_bench_world",
    }
    cmd_args = mll.command.get_minecraft_command("1.20.1-forge-47.4.10", str(MC_RUNTIME), options)

    proc = subprocess.Popen(cmd_args, cwd=str(PROFILE), stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    hwnd = None
    joined = False
    deadline = time.time() + 180.0
    while time.time() < deadline:
        if proc.poll() is not None:
            raise RuntimeError(f"Minecraft exited prematurely ({proc.returncode}) in {pid_label}")
        if hwnd is None:
            hwnd, _ = find_window_for_pid(proc.pid)
        if latest_log.exists() and "joined the game" in latest_log.read_text(encoding="utf-8", errors="replace"):
            joined = True
            break
        time.sleep(0.5)

    if not joined or hwnd is None:
        proc.terminate()
        raise TimeoutError(f"Timeout waiting for join in {pid_label}")

    pid_samples = []
    stop_evt = threading.Event()
    sampler_th = start_pid_sampler(proc.pid, pid_samples, stop_evt)

    # Warmup & scene construction (wait 1.5s after each /tp so target chunks load)
    time.sleep(8.0)
    for c in BUILD_COMMANDS + SPAWN_D_ENTITIES:
        send_command(hwnd, c, proc.pid)
        if c.startswith("/tp "):
            time.sleep(1.8)

    # Explicit warmup pass across all 4 scenarios before any measured repetition
    for sc in SCENARIOS:
        send_command(hwnd, sc["tp"], proc.pid)
        for s_cmd in sc["setup"]:
            send_command(hwnd, s_cmd, proc.pid)
        time.sleep(4.0)

    # Hide HUD once for paired screenshots
    send_key(hwnd, VK_F1, proc.pid)
    time.sleep(0.6)

    scen_results = {}
    for sc in SCENARIOS:
        sc_id = sc["id"]
        send_command(hwnd, sc["tp"], proc.pid)
        for s_cmd in sc["setup"]:
            send_command(hwnd, s_cmd, proc.pid)
        time.sleep(3.5)

        shot_p = capture_f2_screenshot(hwnd, proc.pid, f"{pid_label}__{sc_id}")
        reps = []
        for rep_idx in (1, 2, 3):
            if sc["particle"]:
                send_command(hwnd, sc["particle"], proc.pid)
                time.sleep(0.2)
            t0_rep = time.time()
            z_p = capture_f3l_zip(hwnd, proc.pid, f"{pid_label}__{sc_id}__rep{rep_idx}")
            t1_rep = time.time()
            parsed = parse_profiling_zip(z_p)

            # Slice Win32 PID samples during [t0_rep, t1_rep]
            win_s = [s for s in pid_samples if t0_rep <= s["t"] <= t1_rep]
            cpu_mean = round(statistics.mean([s["cpu_pct"] for s in win_s]), 2) if win_s else None
            ws_mean = round(statistics.mean([s["ws_mb"] for s in win_s]), 2) if win_s else None
            priv_mean = round(statistics.mean([s["priv_mb"] for s in win_s]), 2) if win_s else None

            row = {
                "timestamp": datetime.now().isoformat(timespec="seconds"),
                "profile": pid_label,
                "scenario": sc_id,
                "repetition": rep_idx,
                "cache_state": "quente",
                "duration_s": 10.0,
                "resolution": "1280x720",
                "render_distance": 8,
                **parsed,
                "proc_cpu_pct": cpu_mean,
                "proc_ws_mib": ws_mean,
                "proc_priv_mib": priv_mean,
                "vram_mib": "INDISPONIVEL",
                "source_frametime": "Minecraft F3+L MetricsRecorder (client/metrics/ticking.csv)",
                "source_gpu": "Minecraft F3+L MetricsRecorder (client/metrics/gpu.csv)",
                "source_proc": "Win32 GetProcessTimes + GetProcessMemoryInfo",
                "zip_file": str(z_p.relative_to(WORKTREE)).replace("\\", "/"),
                "zip_sha256": sha256_file(z_p),
            }
            csv_rows.append(row)
            reps.append(row)
            print(f"  {pid_label} | {sc_id} | rep{rep_idx}: fps={row['fps_avg']} med={row['ft_median_ms']}ms p95={row['ft_p95_ms']}ms p99={row['ft_p99_ms']}ms gpu={row['gpu_util_mean_pct']}% cpu={cpu_mean}%", flush=True)

        scen_results[sc_id] = {
            "screenshot": str(shot_p.relative_to(WORKTREE)).replace("\\", "/"),
            "screenshot_sha256": sha256_file(shot_p),
            "reps": reps,
        }

    stop_evt.set()
    sampler_th.join(timeout=5)
    user32.PostMessageW(hwnd, WM_CLOSE, 0, 0)
    try:
        exit_code = proc.wait(timeout=20)
    except subprocess.TimeoutExpired:
        proc.terminate()
        exit_code = proc.wait(timeout=10)

    log_copy = LOGS / f"{pid_label}.latest.log"
    shutil.copy2(latest_log, log_copy)
    log_lines = log_copy.read_text(encoding="utf-8", errors="replace").splitlines()
    oculus_hl = [
        ln for ln in log_lines
        if any(k in ln for k in ("Profile:", "Using shaderpack:", "Shaders are disabled", "ERROR", "GLSL"))
    ]

    return {
        "profile": pid_label,
        "exit_code": exit_code,
        "log": str(log_copy.relative_to(WORKTREE)).replace("\\", "/"),
        "log_sha256": sha256_file(log_copy),
        "oculus_highlights": oculus_hl[-25:],
        "scenarios": scen_results,
    }


def main():
    SHOTS.mkdir(parents=True, exist_ok=True)
    LOGS.mkdir(parents=True, exist_ok=True)
    PROF_ZIPS.mkdir(parents=True, exist_ok=True)
    prepare_profile()

    csv_rows = []
    results = []
    for prof in PROFILES:
        results.append(run_profile(prof, csv_rows))

    csv_path = G3_DIR / "METRICAS-G3.csv"
    if csv_rows:
        with open(csv_path, "w", newline="", encoding="utf-8") as f:
            writer = csv.DictWriter(f, fieldnames=list(csv_rows[0].keys()))
            writer.writeheader()
            writer.writerows(csv_rows)

    summary_path = EVIDENCE / "g3_summary.json"
    summary_path.write_text(json.dumps(results, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"Saved {csv_path} ({len(csv_rows)} rows) and {summary_path}", flush=True)


if __name__ == "__main__":
    main()
