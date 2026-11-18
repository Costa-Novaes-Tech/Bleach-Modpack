import argparse
import ctypes
import ctypes.wintypes as wt
import hashlib
import json
import os
import re
import shutil
import subprocess
import sys
import threading
import time
from pathlib import Path

WORKTREE = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab")
MC_RUNTIME = Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-teste-mods\build\visual-lab\minecraft")
PY_DEPS = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack\build\visual-lab\python-deps")
JAVA = Path(r"C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\bin\java.exe")
PROFILE = WORKTREE / "build" / "g3-presentmon-profile"

sys.path.insert(0, str(PY_DEPS))
import minecraft_launcher_lib as mll  # noqa: E402

user32 = ctypes.WinDLL("user32", use_last_error=True)
kernel32 = ctypes.WinDLL("kernel32", use_last_error=True)
psapi = ctypes.WinDLL("psapi", use_last_error=True)

WM_KEYDOWN, WM_KEYUP, WM_CHAR, WM_CLOSE = 0x0100, 0x0101, 0x0102, 0x0010
EXT_VKS = {0x21, 0x22, 0x23, 0x24, 0x25, 0x26, 0x27, 0x28, 0x2D, 0x2E}
VK_T, VK_BACK, VK_RETURN, VK_F1, VK_F2 = 0x54, 0x08, 0x0D, 0x70, 0x71

PROFILES = {
    "01_vanilla_oculus_off": {
        "enable_shaders": False,
        "shader_pack": "BleachGraphicsLab-G2",
        "txt_name": None,
        "txt_content": None,
        "expected_log_substr": "Shaders are disabled",
    },
    "02_complementary_potato": {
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
        "expected_log_substr": "Profile: POTATO",
    },
    "03_g2_minimum": {
        "enable_shaders": True,
        "shader_pack": "BleachGraphicsLab-G2",
        "txt_name": "BleachGraphicsLab-G2.txt",
        "txt_content": "COLOR_EFFECT=false\n",
        "expected_log_substr": "Profile: MINIMUM",
    },
    "04_g2_light": {
        "enable_shaders": True,
        "shader_pack": "BleachGraphicsLab-G2",
        "txt_name": "BleachGraphicsLab-G2.txt",
        "txt_content": "COLOR_EFFECT=true\nBLEACH_EXPOSURE=1.03\nBLEACH_SATURATION=1.06\nBLEACH_TINT_STRENGTH=0.15\n",
        "expected_log_substr": "Profile: LIGHT",
    },
}

# Scenario D uses 6 continuous vanilla campfires placed along the arena wall (plus 16 NoAI mobs)
# so particle load stays continuous across the entire 60s window without chat/HUD flashes.
SETUP_COMBAT_CAMPFIRES = [
    "/tp @s 600.5 -57 2.5 0 12",
    "/setblock 593 -60 22 minecraft:campfire[lit=true]",
    "/setblock 596 -60 22 minecraft:campfire[lit=true]",
    "/setblock 599 -60 22 minecraft:campfire[lit=true]",
    "/setblock 601 -60 22 minecraft:campfire[lit=true]",
    "/setblock 604 -60 22 minecraft:campfire[lit=true]",
    "/setblock 607 -60 22 minecraft:campfire[lit=true]",
]

SCENARIOS = [
    {"id": "A_vila_dia", "tp": "/tp @s 0.5 -57 0.5 0 8", "setup": ["/time set 6000", "/weather clear"]},
    {"id": "B_floresta_noite", "tp": "/tp @s 200.5 -58 2.5 0 6", "setup": ["/time set 18000", "/weather clear"]},
    {"id": "D_combate_comum", "tp": "/tp @s 600.5 -57 2.5 0 12", "setup": ["/time set 6000", "/weather clear"]},
    {"id": "C_agua_chuva", "tp": "/tp @s 400.5 -55 2.5 0 18", "setup": ["/time set 6000", "/weather rain"]},
]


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


def verify_hwnd(hwnd, expected_pid: int) -> bool:
    if not hwnd or not user32.IsWindow(hwnd):
        return False
    p = wt.DWORD()
    user32.GetWindowThreadProcessId(hwnd, ctypes.byref(p))
    return p.value == expected_pid


def send_key(hwnd, vk: int, expected_pid: int):
    if not verify_hwnd(hwnd, expected_pid):
        raise RuntimeError(f"Window handle {hwnd} does not match expected PID {expected_pid}")
    sc = user32.MapVirtualKeyW(vk, 0)
    ext = (1 << 24) if vk in EXT_VKS else 0
    user32.PostMessageW(hwnd, WM_KEYDOWN, vk, ext | (sc << 16) | 1)
    time.sleep(0.05)
    user32.PostMessageW(hwnd, WM_KEYUP, vk, ext | (sc << 16) | 0xC0000001)
    time.sleep(0.06)


def send_command(hwnd, command: str, expected_pid: int):
    send_key(hwnd, VK_T, expected_pid)
    time.sleep(0.20)
    send_key(hwnd, VK_BACK, expected_pid)
    time.sleep(0.05)
    for ch in command:
        user32.PostMessageW(hwnd, WM_CHAR, ord(ch), 1)
        time.sleep(0.008)
    time.sleep(0.08)
    send_key(hwnd, VK_RETURN, expected_pid)
    time.sleep(0.22)


def capture_f2_screenshot(hwnd, expected_pid: int, dst_path: Path) -> Path:
    sdir = PROFILE / "screenshots"
    sdir.mkdir(exist_ok=True)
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
            dst_path.parent.mkdir(parents=True, exist_ok=True)
            dst_path.write_bytes(data)
            return dst_path
        time.sleep(0.05)
    raise TimeoutError(f"F2 screenshot did not appear for {dst_path.name}")


def close_owned_process(proc: subprocess.Popen | None, hwnd):
    if proc is None or proc.poll() is not None:
        return
    if verify_hwnd(hwnd, proc.pid):
        user32.PostMessageW(hwnd, WM_CLOSE, 0, 0)
        try:
            proc.wait(timeout=15)
            return
        except subprocess.TimeoutExpired:
            pass
    proc.terminate()
    try:
        proc.wait(timeout=10)
    except subprocess.TimeoutExpired:
        proc.kill()
        proc.wait(timeout=5)


class _PMC_EX(ctypes.Structure):
    _fields_ = [
        ("cb", wt.DWORD), ("PageFaultCount", wt.DWORD),
        ("PeakWorkingSetSize", ctypes.c_size_t), ("WorkingSetSize", ctypes.c_size_t),
        ("QuotaPeakPagedPoolUsage", ctypes.c_size_t), ("QuotaPagedPoolUsage", ctypes.c_size_t),
        ("QuotaPeakNonPagedPoolUsage", ctypes.c_size_t), ("QuotaNonPagedPoolUsage", ctypes.c_size_t),
        ("PagefileUsage", ctypes.c_size_t), ("PeakPagefileUsage", ctypes.c_size_t),
        ("PrivateUsage", ctypes.c_size_t),
    ]


def start_pid_sampler(pid: int, records: list, stop_evt: threading.Event):
    h = kernel32.OpenProcess(0x1000, False, pid)
    ncpu = os.cpu_count() or 1

    def _ft(ft):
        return (ft.dwHighDateTime << 32) | ft.dwLowDateTime

    def run():
        c_t, e_t, k_t, u_t = wt.FILETIME(), wt.FILETIME(), wt.FILETIME(), wt.FILETIME()
        prev_proc = prev_wall = None
        if h and kernel32.GetProcessTimes(h, ctypes.byref(c_t), ctypes.byref(e_t), ctypes.byref(k_t), ctypes.byref(u_t)):
            prev_proc = (_ft(k_t) + _ft(u_t)) / 1e7
            prev_wall = time.time()
        while not stop_evt.is_set():
            time.sleep(1.0)
            if stop_evt.is_set() or not h:
                break
            now = time.time()
            pmc = _PMC_EX()
            pmc.cb = ctypes.sizeof(pmc)
            if psapi.GetProcessMemoryInfo(h, ctypes.byref(pmc), pmc.cb) and kernel32.GetProcessTimes(h, ctypes.byref(c_t), ctypes.byref(e_t), ctypes.byref(k_t), ctypes.byref(u_t)):
                cur_proc = (_ft(k_t) + _ft(u_t)) / 1e7
                dt = max(now - prev_wall, 1e-6) if prev_wall else 1.0
                dp = (cur_proc - prev_proc) if prev_proc is not None else 0.0
                records.append({
                    "t": now,
                    "cpu_pct_total_cores": round(100.0 * dp / (dt * ncpu), 2),
                    "ws_mib": round(pmc.WorkingSetSize / (1024 * 1024), 2),
                    "priv_mib": round(pmc.PrivateUsage / (1024 * 1024), 2),
                })
                prev_proc, prev_wall = cur_proc, now
        if h:
            kernel32.CloseHandle(h)

    th = threading.Thread(target=run, daemon=True)
    th.start()
    return th


def publish_atomic_json(target: Path, payload: dict):
    tmp = target.parent / f"{target.name}.tmp.{os.getpid()}"
    tmp.write_text(json.dumps(payload, indent=2), encoding="utf-8")
    os.replace(tmp, target)


def request_presentmon_capture(queue_dir: Path, capture_id: str, pid: int, timed_s: int, timeout_s: float = 110.0) -> dict:
    if not re.fullmatch(r"[A-Za-z0-9_]{3,80}", capture_id):
        raise ValueError(f"Unsafe capture_id: {capture_id}")
    req_id = f"{capture_id}_{int(time.time() * 1000)}"
    session_name = f"{capture_id}_{pid}"

    req_file = queue_dir / "capture_request.json"
    resp_file = queue_dir / "capture_response.json"
    if resp_file.exists():
        resp_file.unlink()

    publish_atomic_json(req_file, {
        "request_id": req_id,
        "capture_id": capture_id,
        "session_name": session_name,
        "pid": pid,
        "timed_s": timed_s,
    })

    deadline = time.time() + timeout_s
    while time.time() < deadline:
        if resp_file.exists():
            data = json.loads(resp_file.read_text(encoding="utf-8-sig"))
            resp_file.unlink()
            # Strict response-to-request correlation validation
            if data.get("request_id") != req_id:
                raise RuntimeError(f"IPC request_id mismatch: expected {req_id}, got {data.get('request_id')}")
            if data.get("capture_id") != capture_id:
                raise RuntimeError(f"IPC capture_id mismatch: expected {capture_id}, got {data.get('capture_id')}")
            if int(data.get("pid", -1)) != pid:
                raise RuntimeError(f"IPC pid mismatch: expected {pid}, got {data.get('pid')}")
            if int(data.get("timed_s", -1)) != timed_s:
                raise RuntimeError(f"IPC timed_s mismatch: expected {timed_s}, got {data.get('timed_s')}")
            dur = data.get("duration_s")
            if data.get("status") != "SUCCESS" or not data.get("all_pid_match") or dur is None or not (timed_s - 5.0 <= float(dur) <= timed_s + 5.0):
                raise RuntimeError(f"Capture validation failed for {capture_id}: status={data.get('status')} dur={dur}s reason={data.get('reason')}")
            return data
        time.sleep(0.35)
    raise TimeoutError(f"Timed out waiting for PresentMon helper response for {req_id}")


def main():
    ap = argparse.ArgumentParser()
    ap.add_argument("--run-dir", required=True)
    ap.add_argument("--profile", required=True, choices=list(PROFILES.keys()))
    ap.add_argument("--round", type=int, default=1)
    ap.add_argument("--timed", type=int, default=60)
    ap.add_argument("--scenarios", nargs="*", default=[s["id"] for s in SCENARIOS])
    ap.add_argument("--reps", type=int, default=1)
    ap.add_argument("--rep-start", type=int, default=1)
    ap.add_argument("--tag", default="")
    ap.add_argument("--setup-campfires", action="store_true")
    args = ap.parse_args()

    run_dir = Path(args.run_dir)
    queue_dir = run_dir / "ipc"
    logs_dir = run_dir / "logs"
    shots_dir = run_dir / "screenshots"
    prof = PROFILES[args.profile]
    label_prefix = f"{args.tag}_{args.profile}" if args.tag else f"r{args.round}_{args.profile}"

    (PROFILE / "config" / "oculus.properties").write_text(
        f"enableShaders={'true' if prof['enable_shaders'] else 'false'}\nshaderPack={prof['shader_pack']}\n",
        encoding="utf-8",
    )
    for fn in ("BleachGraphicsLab-G2.txt", "ComplementaryReimagined_r5.2.2.zip.txt"):
        p = PROFILE / "shaderpacks" / fn
        if p.exists():
            p.unlink()
    if prof["txt_name"]:
        (PROFILE / "shaderpacks" / prof["txt_name"]).write_text(prof["txt_content"], encoding="utf-8")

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

    proc = None
    hwnd = None
    stop_evt = threading.Event()
    pid_samples = []
    captures = []

    try:
        proc = subprocess.Popen(cmd_args, cwd=str(PROFILE), stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        joined = False
        deadline = time.time() + 180.0
        log_txt = ""
        while time.time() < deadline:
            if proc.poll() is not None:
                raise RuntimeError(f"Minecraft exited prematurely ({proc.returncode}) in {label_prefix}")
            if hwnd is None:
                hwnd, _ = find_window_for_pid(proc.pid)
            if latest_log.exists():
                log_txt = latest_log.read_text(encoding="utf-8", errors="replace")
                if "joined the game" in log_txt:
                    joined = True
                    break
            time.sleep(0.5)

        if not joined or hwnd is None:
            raise TimeoutError(f"Timed out waiting for join/window in {label_prefix}")

        if prof["expected_log_substr"] not in log_txt:
            raise RuntimeError(f"Expected '{prof['expected_log_substr']}' not found in latest.log for {label_prefix}")

        start_pid_sampler(proc.pid, pid_samples, stop_evt)
        time.sleep(6.0)

        if args.setup_campfires:
            for ccmd in SETUP_COMBAT_CAMPFIRES:
                send_command(hwnd, ccmd, proc.pid)
            time.sleep(1.5)

        active_scenarios = [s for s in SCENARIOS if s["id"] in args.scenarios]
        for sc in active_scenarios:
            send_command(hwnd, sc["tp"], proc.pid)
            for scmd in sc["setup"]:
                send_command(hwnd, scmd, proc.pid)
            time.sleep(4.0)

        send_key(hwnd, VK_F1, proc.pid)
        time.sleep(0.8)

        for sc in active_scenarios:
            sc_id = sc["id"]
            send_command(hwnd, sc["tp"], proc.pid)
            for scmd in sc["setup"]:
                send_command(hwnd, scmd, proc.pid)
            time.sleep(4.0)

            shot_p = capture_f2_screenshot(hwnd, proc.pid, shots_dir / f"{label_prefix}__{sc_id}.png")
            for offset in range(args.reps):
                rep_num = args.rep_start + offset
                capture_id = f"{args.tag or f'r{args.round}'}_{args.profile}_{sc_id}_rep{rep_num}"
                t0 = time.time()
                resp = request_presentmon_capture(
                    queue_dir,
                    capture_id=capture_id,
                    pid=proc.pid,
                    timed_s=args.timed,
                    timeout_s=args.timed + 50.0,
                )
                t1 = time.time()
                win_s = [x for x in pid_samples if t0 <= x["t"] <= t1]
                resp["round"] = args.round
                resp["profile"] = args.profile
                resp["scenario"] = sc_id
                resp["repetition"] = rep_num
                resp["tag"] = args.tag or "main"
                resp["screenshot"] = str(shot_p.relative_to(WORKTREE)).replace("\\", "/")
                resp["screenshot_sha256"] = sha256_file(shot_p)
                resp["proc_samples"] = win_s
                captures.append(resp)
                print(f"  [{capture_id}] status={resp.get('status')} rows={resp.get('total_rows')} dur={resp.get('duration_s')}s", flush=True)
                if offset + 1 < args.reps:
                    time.sleep(3.0)
    finally:
        stop_evt.set()
        close_owned_process(proc, hwnd)
        logs_dir.mkdir(parents=True, exist_ok=True)
        if latest_log.exists():
            shutil.copy2(latest_log, logs_dir / f"{label_prefix}.latest.log")
        shutil.copy2(PROFILE / "config" / "oculus.properties", logs_dir / f"{label_prefix}.oculus.properties")
        shutil.copy2(PROFILE / "options.txt", logs_dir / f"{label_prefix}.options.txt")
        if prof["txt_name"] and (PROFILE / "shaderpacks" / prof["txt_name"]).exists():
            shutil.copy2(PROFILE / "shaderpacks" / prof["txt_name"], logs_dir / f"{label_prefix}.{prof['txt_name']}")

        meta_out = run_dir / f"profile_meta_{label_prefix}.json"
        meta_out.write_text(json.dumps({
            "label": label_prefix,
            "round": args.round,
            "profile": args.profile,
            "pid": proc.pid if proc else None,
            "mc_exit_code": proc.poll() if proc else None,
            "expected_log_substr": prof["expected_log_substr"],
            "captures": captures,
        }, indent=2), encoding="utf-8")


if __name__ == "__main__":
    main()
