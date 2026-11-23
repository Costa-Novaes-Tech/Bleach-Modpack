import ctypes
import ctypes.wintypes as wt
import gzip
import hashlib
import io
import json
import shutil
import struct
import subprocess
import sys
import time
import zlib
from pathlib import Path

WORKTREE = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab")
MC_RUNTIME = Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-teste-mods\build\visual-lab\minecraft")
PY_DEPS = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack\build\visual-lab\python-deps")
DOWNLOADS = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack\build\visual-lab\downloads")
JAVA = Path(r"C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\bin\java.exe")

PROFILE = WORKTREE / "build" / "g2-profile"
SHADER_SRC = WORKTREE / "render-lab" / "g2" / "shaderpack"
EVIDENCE = WORKTREE / "render-lab" / "g2" / "evidencias_v2"
SHOTS = EVIDENCE / "screenshots"
LOGS = EVIDENCE / "logs"

sys.path.insert(0, str(PY_DEPS))
import minecraft_launcher_lib as mll  # noqa: E402

user32 = ctypes.WinDLL("user32", use_last_error=True)
WM_KEYDOWN, WM_KEYUP, WM_CHAR, WM_CLOSE = 0x0100, 0x0101, 0x0102, 0x0010
EXT_VKS = {0x21, 0x22, 0x23, 0x24, 0x25, 0x26, 0x27, 0x28, 0x2D, 0x2E}
VK_T, VK_BACK, VK_RETURN, VK_F2, VK_F1 = 0x54, 0x08, 0x0D, 0x71, 0x70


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


def send_text(hwnd, s: str, expected_pid: int):
    verify_hwnd(hwnd, expected_pid)
    for ch in s:
        user32.PostMessageW(hwnd, WM_CHAR, ord(ch), 1)
        time.sleep(0.008)


def send_command(hwnd, command: str, expected_pid: int):
    send_key(hwnd, VK_T, expected_pid)
    time.sleep(0.22)
    send_key(hwnd, VK_BACK, expected_pid)
    time.sleep(0.06)
    send_text(hwnd, command, expected_pid)
    time.sleep(0.10)
    send_key(hwnd, VK_RETURN, expected_pid)
    time.sleep(0.30)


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
        "LevelName": (S, "g2_lab_world"),
        "GameType": (I, 1),
        "allowCommands": (B, 1),
        "hardcore": (B, 0),
        "Difficulty": (B, 0),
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
            "seed": (L, 12345),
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
    shutil.copytree(SHADER_SRC, sp_dst)

    (PROFILE / "options.txt").write_text(
        "\n".join([
            "version:3465",
            "tutorialStep:none",
            "onboardAccessibility:false",
            "pauseOnLostFocus:false",
            "renderDistance:6",
            "guiScale:2",
            "enableVsync:false",
            "maxFps:120",
            "fov:0.0",
            "gamma:0.5",
            "soundCategory_master:0.0",
        ]) + "\n",
        encoding="utf-8",
    )

    world_dir = PROFILE / "saves" / "g2_lab_world"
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


def decode_png_rgb(path: Path):
    raw = path.read_bytes()
    assert raw[:8] == b"\x89PNG\r\n\x1a\n"
    pos = 8
    width = height = bit_depth = color_type = 0
    idat = bytearray()
    while pos < len(raw):
        length = struct.unpack(">I", raw[pos:pos + 4])[0]
        ctype = raw[pos + 4:pos + 8]
        cdata = raw[pos + 8:pos + 8 + length]
        pos += 12 + length
        if ctype == b"IHDR":
            width, height, bit_depth, color_type = struct.unpack(">IIBB", cdata[:10])
        elif ctype == b"IDAT":
            idat.extend(cdata)
        elif ctype == b"IEND":
            break
    bpp = 3 if color_type == 2 else 4
    stride = width * bpp
    decomp = zlib.decompress(bytes(idat))
    rows = []
    prev = bytearray(stride)
    idx = 0
    for _ in range(height):
        ftype = decomp[idx]
        idx += 1
        cur = bytearray(decomp[idx:idx + stride])
        idx += stride
        if ftype == 1:
            for i in range(bpp, stride):
                cur[i] = (cur[i] + cur[i - bpp]) & 0xFF
        elif ftype == 2:
            for i in range(stride):
                cur[i] = (cur[i] + prev[i]) & 0xFF
        elif ftype == 3:
            for i in range(stride):
                left = cur[i - bpp] if i >= bpp else 0
                cur[i] = (cur[i] + ((left + prev[i]) >> 1)) & 0xFF
        elif ftype == 4:
            for i in range(stride):
                a = cur[i - bpp] if i >= bpp else 0
                b = prev[i]
                c = prev[i - bpp] if i >= bpp else 0
                p = a + b - c
                pa, pb, pc = abs(p - a), abs(p - b), abs(p - c)
                pr = a if pa <= pb and pa <= pc else (b if pb <= pc else c)
                cur[i] = (cur[i] + pr) & 0xFF
        rows.append(cur)
        prev = cur
    return width, height, bpp, rows


def roi_stats(w, h, bpp, rows, rect):
    x0, y0, rw, rh = rect
    sr = sg = sb = cnt = 0
    clip_low = [0, 0, 0]
    clip_high = [0, 0, 0]
    for y in range(y0, min(h, y0 + rh)):
        row = rows[y]
        for x in range(x0, min(w, x0 + rw)):
            o = x * bpp
            r, g, b = row[o], row[o + 1], row[o + 2]
            sr += r
            sg += g
            sb += b
            cnt += 1
            if r <= 2: clip_low[0] += 1
            if g <= 2: clip_low[1] += 1
            if b <= 2: clip_low[2] += 1
            if r >= 253: clip_high[0] += 1
            if g >= 253: clip_high[1] += 1
            if b >= 253: clip_high[2] += 1
    return {
        "rect": [x0, y0, rw, rh],
        "pixels": cnt,
        "mean_rgb": [round(sr / cnt, 2), round(sg / cnt, 2), round(sb / cnt, 2)],
        "clip_low_pct": [round(100.0 * c / cnt, 2) for c in clip_low],
        "clip_high_pct": [round(100.0 * c / cnt, 2) for c in clip_high],
    }


# Fixed ROIs (x, y, w, h) in 1280x720 (aligned to actual block positions)
SCENE_ROIS = {
    "scene1_outdoor": {
        "full_frame": (0, 0, 1280, 720),
        "sky": (520, 40, 240, 100),
        "snow_white": (215, 220, 65, 160),
        "white_concrete": (340, 220, 110, 160),
        "stone": (530, 220, 120, 160),
        "wood": (710, 220, 120, 160),
        "leaves": (900, 220, 120, 160),
        "grass": (240, 560, 160, 100),
    },
    "scene2_dark_interior": {
        "full_frame": (0, 0, 1280, 720),
        "lit_wall_left": (100, 220, 120, 120),
        "midtone_center": (560, 220, 120, 120),
        "shadow_right": (1040, 220, 120, 120),
        "floor_wood": (540, 500, 200, 120),
    },
    "scene3_emissive_colors": {
        "full_frame": (0, 0, 1280, 720),
        "sea_lantern": (420, 240, 60, 160),
        "glowstone": (510, 240, 60, 160),
        "emerald": (605, 240, 60, 160),
        "yellow_concrete": (700, 240, 60, 160),
        "blue_concrete": (795, 240, 60, 160),
        "red_concrete": (890, 240, 60, 160),
    },
}


BUILD_COMMANDS = [
    # Scene 1: Outdoor clear day at (0, -60, 0) looking +Z
    "/fill -5 -60 6 5 -56 8 minecraft:air",
    "/fill -4 -60 6 -3 -58 7 minecraft:oak_leaves[persistent=true]",
    "/fill -2 -60 6 -1 -58 6 minecraft:oak_planks",
    "/fill 0 -60 6 1 -58 6 minecraft:stone",
    "/fill 2 -60 6 3 -58 6 minecraft:white_concrete",
    "/fill 4 -60 6 4 -58 6 minecraft:snow_block",

    # Scene 2: Dark enclosed interior at (20, -60, 0) looking +Z
    "/fill 15 -61 -3 25 -53 9 minecraft:deepslate_bricks",
    "/fill 16 -60 -2 24 -54 8 minecraft:air",
    "/fill 16 -61 -2 24 -61 8 minecraft:oak_planks",
    "/setblock 23 -58 6 minecraft:soul_lantern",
    "/setblock 23 -57 6 minecraft:deepslate_bricks",

    # Scene 3: Strong colors + existing emissive blocks at (40, -60, 0) looking +Z
    "/fill 35 -60 5 45 -56 8 minecraft:air",
    "/fill 36 -60 7 44 -57 7 minecraft:gray_concrete",
    "/fill 37 -60 6 37 -58 6 minecraft:red_concrete",
    "/fill 38 -60 6 38 -58 6 minecraft:blue_concrete",
    "/fill 39 -60 6 39 -58 6 minecraft:yellow_concrete",
    "/fill 40 -60 6 40 -58 6 minecraft:emerald_block",
    "/fill 41 -60 6 41 -58 6 minecraft:glowstone",
    "/fill 42 -60 6 42 -58 6 minecraft:sea_lantern",
    "/fill 43 -60 6 43 -58 6 minecraft:magma_block",
]


SCENES = [
    ("scene1_outdoor", "/tp @s 0.5 -59 0.5 0 6"),
    ("scene2_dark_interior", "/tp @s 20.5 -59 0.5 0 6"),
    ("scene3_emissive_colors", "/tp @s 40.5 -59 0.5 0 6"),
]


CONFIGS = [
    {"label": "01_vanilla_oculus_off", "enable_shaders": False, "options_txt": None},
    {"label": "02_profile_MINIMUM", "enable_shaders": True, "options_txt": "COLOR_EFFECT=false\n"},
    {"label": "03_profile_LIGHT", "enable_shaders": True, "options_txt": "COLOR_EFFECT=true\nBLEACH_EXPOSURE=1.03\nBLEACH_SATURATION=1.06\nBLEACH_TINT_STRENGTH=0.15\n"},
    {"label": "04_profile_BALANCED", "enable_shaders": True, "options_txt": "COLOR_EFFECT=true\nBLEACH_EXPOSURE=1.08\nBLEACH_SATURATION=1.12\nBLEACH_TINT_STRENGTH=0.35\n"},
    {"label": "05_profile_HIGH", "enable_shaders": True, "options_txt": "COLOR_EFFECT=true\nBLEACH_EXPOSURE=1.13\nBLEACH_SATURATION=1.18\nBLEACH_TINT_STRENGTH=0.55\n"},
]


def verify_math_bounds():
    """Verify mathematical bounds, monotonicity, and absence of div-by-zero in final.fsh."""
    samples = [0.0, 0.001, 0.02, 0.18, 0.5, 0.9, 1.0]
    exposures = [1.00, 1.04, 1.10, 1.16, 1.20]
    results = {}
    for E in exposures:
        vals = []
        safe_exp = max(E, 0.01)
        white_norm = (safe_exp * (1.0 + 0.25 * safe_exp)) / (1.0 + safe_exp)
        for srgb in samples:
            lin = pow(srgb, 2.2)
            u = lin * safe_exp
            mapped_raw = (u * (1.0 + 0.25 * u)) / (1.0 + u)
            mapped = mapped_raw / max(white_norm, 1e-5)
            out_srgb = pow(max(0.0, min(1.0, mapped)), 1.0 / 2.2)
            vals.append(round(out_srgb, 6))
        monotonic = all(vals[i] < vals[i + 1] for i in range(len(vals) - 1))
        results[f"E={E:.2f}"] = {
            "samples_srgb_in": samples,
            "srgb_out": vals,
            "strictly_monotonic": monotonic,
            "zero_maps_to_zero": vals[0] == 0.0,
            "one_maps_to_one": abs(vals[-1] - 1.0) < 1e-5,
        }
    return results


def run_one(cfg: dict) -> dict:
    label = cfg["label"]
    print(f"=== Running {label} ===", flush=True)

    oculus_props = (
        f"enableShaders={'true' if cfg['enable_shaders'] else 'false'}\n"
        f"shaderPack=BleachGraphicsLab-G2\n"
    )
    (PROFILE / "config" / "oculus.properties").write_text(oculus_props, encoding="utf-8")
    shutil.copy2(PROFILE / "config" / "oculus.properties", LOGS / f"{label}.oculus.properties")

    sp_txt = PROFILE / "shaderpacks" / "BleachGraphicsLab-G2.txt"
    if cfg["options_txt"] is not None:
        sp_txt.write_text(cfg["options_txt"], encoding="utf-8")
        shutil.copy2(sp_txt, LOGS / f"{label}.BleachGraphicsLab-G2.txt")
    elif sp_txt.exists():
        sp_txt.unlink()

    latest_log = PROFILE / "logs" / "latest.log"
    if latest_log.exists():
        latest_log.unlink()

    options = {
        "username": "GraphicsLabG2",
        "uuid": "00000000-0000-0000-0000-000000000002",
        "token": "0",
        "executablePath": str(JAVA),
        "gameDirectory": str(PROFILE),
        "customResolution": True,
        "resolutionWidth": "1280",
        "resolutionHeight": "720",
        "quickPlaySingleplayer": "g2_lab_world",
    }
    cmd_args = mll.command.get_minecraft_command("1.20.1-forge-47.4.10", str(MC_RUNTIME), options)

    t_start = time.time()
    proc = subprocess.Popen(
        cmd_args,
        cwd=str(PROFILE),
        stdout=subprocess.DEVNULL,
        stderr=subprocess.DEVNULL,
    )

    hwnd = None
    joined = False
    deadline = time.time() + 180.0
    while time.time() < deadline:
        if proc.poll() is not None:
            raise RuntimeError(f"Minecraft exited prematurely with code {proc.returncode} during {label}")
        if hwnd is None:
            hwnd, _ = find_window_for_pid(proc.pid)
        if latest_log.exists():
            txt = latest_log.read_text(encoding="utf-8", errors="replace")
            if "joined the game" in txt:
                joined = True
                break
        time.sleep(0.5)

    if not joined or hwnd is None:
        proc.terminate()
        raise TimeoutError(f"Timed out waiting for world join / window in {label}")

    time.sleep(7.0)
    for bcmd in BUILD_COMMANDS:
        send_command(hwnd, bcmd, proc.pid)
    time.sleep(1.5)
    # Hide HUD with F1 after world/commands settle
    send_key(hwnd, VK_F1, proc.pid)
    time.sleep(0.8)

    scene_outputs = {}
    for scene_name, tp_cmd in SCENES:
        send_command(hwnd, tp_cmd, proc.pid)
        time.sleep(2.2)
        shot_path = capture_f2_screenshot(hwnd, proc.pid, f"{label}__{scene_name}")
        w, h, bpp, rows = decode_png_rgb(shot_path)
        rois = {
            rname: roi_stats(w, h, bpp, rows, rect)
            for rname, rect in SCENE_ROIS[scene_name].items()
        }
        scene_outputs[scene_name] = {
            "screenshot": str(shot_path.relative_to(WORKTREE)).replace("\\", "/"),
            "sha256": sha256_file(shot_path),
            "rois": rois,
        }
        print(f"  Captured {label}__{scene_name}", flush=True)

    user32.PostMessageW(hwnd, WM_CLOSE, 0, 0)
    try:
        exit_code = proc.wait(timeout=20)
    except subprocess.TimeoutExpired:
        proc.terminate()
        exit_code = proc.wait(timeout=10)

    log_copy = LOGS / f"{label}.latest.log"
    shutil.copy2(latest_log, log_copy)

    log_lines = log_copy.read_text(encoding="utf-8", errors="replace").splitlines()
    oculus_lines = [
        ln for ln in log_lines
        if any(k in ln for k in ("Profile:", "Using shaderpack:", "Shaders are disabled", "Creating pipeline", "ERROR", "GLSL", "OpenGL"))
    ]

    return {
        "label": label,
        "enable_shaders": cfg["enable_shaders"],
        "exit_code": exit_code,
        "elapsed_s": round(time.time() - t_start, 2),
        "log": str(log_copy.relative_to(WORKTREE)).replace("\\", "/"),
        "log_sha256": sha256_file(log_copy),
        "oculus_log_highlights": oculus_lines[-25:],
        "scenes": scene_outputs,
    }


def main():
    SHOTS.mkdir(parents=True, exist_ok=True)
    LOGS.mkdir(parents=True, exist_ok=True)
    prepare_profile()

    only = set(sys.argv[1:])
    math_check = verify_math_bounds()
    out_json = EVIDENCE / "g2_v2_summary.json"
    existing_runs = {}
    if only and out_json.exists():
        prev = json.loads(out_json.read_text(encoding="utf-8"))
        existing_runs = {r["label"]: r for r in prev.get("runs", [])}

    runs = []
    for cfg in CONFIGS:
        if only and cfg["label"] not in only:
            if cfg["label"] in existing_runs:
                runs.append(existing_runs[cfg["label"]])
            continue
        runs.append(run_one(cfg))

    summary = {
        "math_verification": math_check,
        "runs": runs,
    }
    out_json.write_text(json.dumps(summary, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"Saved v2 summary to {out_json}", flush=True)


if __name__ == "__main__":
    main()
