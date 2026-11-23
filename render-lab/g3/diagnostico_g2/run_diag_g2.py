import ctypes
import ctypes.wintypes as wt
import hashlib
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
JAVA = Path(r"C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\bin\java.exe")

PROFILE = WORKTREE / "build" / "g3-profile"
DIAG_DIR = WORKTREE / "render-lab" / "g3" / "diagnostico_g2"
SHOTS = DIAG_DIR / "screenshots"
LOGS = DIAG_DIR / "logs"
PRE_BACKUP = DIAG_DIR / "pre_diag_backup"

sys.path.insert(0, str(PY_DEPS))
import minecraft_launcher_lib as mll  # noqa: E402

user32 = ctypes.WinDLL("user32", use_last_error=True)
WM_KEYDOWN, WM_KEYUP, WM_CHAR, WM_CLOSE = 0x0100, 0x0101, 0x0102, 0x0010
EXT_VKS = {0x21, 0x22, 0x23, 0x24, 0x25, 0x26, 0x27, 0x28, 0x2D, 0x2E}
VK_T, VK_BACK, VK_RETURN, VK_F1, VK_F2 = 0x54, 0x08, 0x0D, 0x70, 0x71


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


ROIS = {
    "full_frame": (0, 0, 1280, 720),
    "sky": (520, 20, 240, 70),
    "stone_house_left": (190, 110, 120, 80),
    "white_concrete_center": (580, 160, 120, 120),
    "wood_house_right": (900, 120, 120, 80),
    "cobblestone_path": (540, 355, 200, 35),
    "grass_foreground": (240, 520, 200, 120),
}


def compute_roi_and_diff(img_tuple, ref_off_tuple=None, ref_min_tuple=None):
    w, h, bpp, rows = img_tuple
    out = {}
    for rn, (x0, y0, rw, rh) in ROIS.items():
        sr = sg = sb = cnt = 0
        diff_off = diff_min = 0
        for y in range(y0, min(h, y0 + rh)):
            row = rows[y]
            ro_row = ref_off_tuple[3][y] if ref_off_tuple else None
            rm_row = ref_min_tuple[3][y] if ref_min_tuple else None
            for x in range(x0, min(w, x0 + rw)):
                o = x * bpp
                r, g, b = row[o], row[o + 1], row[o + 2]
                sr += r
                sg += g
                sb += b
                cnt += 1
                if ro_row is not None:
                    oo = x * ref_off_tuple[2]
                    diff_off += abs(r - ro_row[oo]) + abs(g - ro_row[oo + 1]) + abs(b - ro_row[oo + 2])
                if rm_row is not None:
                    om = x * ref_min_tuple[2]
                    diff_min += abs(r - rm_row[om]) + abs(g - rm_row[om + 1]) + abs(b - rm_row[om + 2])
        out[rn] = {
            "rect": [x0, y0, rw, rh],
            "mean_rgb": [round(sr / cnt, 2), round(sg / cnt, 2), round(sb / cnt, 2)],
            "mad_vs_off": round(diff_off / (cnt * 3), 3) if ref_off_tuple else None,
            "mad_vs_minimum": round(diff_min / (cnt * 3), 3) if ref_min_tuple else None,
        }
    return out


CONDITIONS = [
    {"label": "01_shaders_off", "enable_shaders": False, "txt": None},
    {"label": "02_MINIMUM", "enable_shaders": True, "txt": "COLOR_EFFECT=false\n"},
    {"label": "03_LIGHT", "enable_shaders": True, "txt": "COLOR_EFFECT=true\nBLEACH_EXPOSURE=1.03\nBLEACH_SATURATION=1.06\nBLEACH_TINT_STRENGTH=0.15\n"},
    {"label": "04_BALANCED", "enable_shaders": True, "txt": "COLOR_EFFECT=true\nBLEACH_EXPOSURE=1.08\nBLEACH_SATURATION=1.12\nBLEACH_TINT_STRENGTH=0.35\n"},
    {"label": "05_HIGH", "enable_shaders": True, "txt": "COLOR_EFFECT=true\nBLEACH_EXPOSURE=1.13\nBLEACH_SATURATION=1.18\nBLEACH_TINT_STRENGTH=0.55\n"},
]


def run_condition(cond: dict) -> dict:
    label = cond["label"]
    print(f"=== Diagnostic: {label} ===", flush=True)

    (PROFILE / "config" / "oculus.properties").write_text(
        f"enableShaders={'true' if cond['enable_shaders'] else 'false'}\nshaderPack=BleachGraphicsLab-G2\n",
        encoding="utf-8",
    )
    sp_txt = PROFILE / "shaderpacks" / "BleachGraphicsLab-G2.txt"
    if cond["txt"] is not None:
        sp_txt.write_text(cond["txt"], encoding="utf-8")
        shutil.copy2(sp_txt, LOGS / f"{label}.BleachGraphicsLab-G2.txt")
    elif sp_txt.exists():
        sp_txt.unlink()

    shutil.copy2(PROFILE / "config" / "oculus.properties", LOGS / f"{label}.oculus.properties")
    shutil.copy2(PROFILE / "options.txt", LOGS / f"{label}.options.txt")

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
            raise RuntimeError(f"Minecraft exited ({proc.returncode}) in {label}")
        if hwnd is None:
            hwnd, _ = find_window_for_pid(proc.pid)
        if latest_log.exists() and "joined the game" in latest_log.read_text(encoding="utf-8", errors="replace"):
            joined = True
            break
        time.sleep(0.5)

    if not joined or hwnd is None:
        proc.terminate()
        raise TimeoutError(f"Timeout waiting for join in {label}")

    time.sleep(6.0)
    send_command(hwnd, "/tp @s 0.5 -57 0.5 0 8", proc.pid)
    send_command(hwnd, "/time set 6000", proc.pid)
    send_command(hwnd, "/weather clear", proc.pid)
    time.sleep(2.0)
    send_key(hwnd, VK_F1, proc.pid)
    time.sleep(0.8)

    shot_path = capture_f2_screenshot(hwnd, proc.pid, label)
    time.sleep(0.4)

    user32.PostMessageW(hwnd, WM_CLOSE, 0, 0)
    try:
        exit_code = proc.wait(timeout=20)
    except subprocess.TimeoutExpired:
        proc.terminate()
        exit_code = proc.wait(timeout=10)

    log_copy = LOGS / f"{label}.latest.log"
    shutil.copy2(latest_log, log_copy)
    lines = log_copy.read_text(encoding="utf-8", errors="replace").splitlines()
    oculus_hl = [
        ln for ln in lines
        if any(k in ln for k in ("Profile:", "Using shaderpack:", "Shaders are disabled", "ERROR", "GLSL"))
    ]

    return {
        "label": label,
        "enable_shaders": cond["enable_shaders"],
        "exit_code": exit_code,
        "screenshot": str(shot_path.relative_to(WORKTREE)).replace("\\", "/"),
        "screenshot_sha256": sha256_file(shot_path),
        "log": str(log_copy.relative_to(WORKTREE)).replace("\\", "/"),
        "log_sha256": sha256_file(log_copy),
        "oculus_highlights": oculus_hl[-20:],
    }


def main():
    SHOTS.mkdir(parents=True, exist_ok=True)
    LOGS.mkdir(parents=True, exist_ok=True)

    results = []
    decoded = {}
    for cond in CONDITIONS:
        res = run_condition(cond)
        decoded[cond["label"]] = decode_png_rgb(WORKTREE / res["screenshot"])
        ref_off = decoded.get("01_shaders_off") if cond["label"] != "01_shaders_off" else None
        ref_min = decoded.get("02_MINIMUM") if cond["label"] not in ("01_shaders_off", "02_MINIMUM") else None
        res["rois"] = compute_roi_and_diff(decoded[cond["label"]], ref_off, ref_min)
        results.append(res)
        print(f"  {cond['label']}: full_frame={res['rois']['full_frame']}", flush=True)

    # Restore pre-diagnostic config files
    if (PRE_BACKUP / "oculus.properties").exists():
        shutil.copy2(PRE_BACKUP / "oculus.properties", PROFILE / "config" / "oculus.properties")
    if (PRE_BACKUP / "BleachGraphicsLab-G2.txt").exists():
        shutil.copy2(PRE_BACKUP / "BleachGraphicsLab-G2.txt", PROFILE / "shaderpacks" / "BleachGraphicsLab-G2.txt")

    out_json = DIAG_DIR / "diagnostico_g2_summary.json"
    out_json.write_text(json.dumps(results, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"Saved diagnostic summary to {out_json}", flush=True)


if __name__ == "__main__":
    main()
