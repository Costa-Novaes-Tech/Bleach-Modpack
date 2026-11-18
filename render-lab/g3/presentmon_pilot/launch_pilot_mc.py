import ctypes
import ctypes.wintypes as wt
import json
import subprocess
import sys
import time
from pathlib import Path

WORKTREE = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab")
MC_RUNTIME = Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-teste-mods\build\visual-lab\minecraft")
PY_DEPS = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack\build\visual-lab\python-deps")
JAVA = Path(r"C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\bin\java.exe")

PROFILE = WORKTREE / "build" / "g3-presentmon-profile"
PILOT_DIR = WORKTREE / "render-lab" / "g3" / "presentmon_pilot"
RAW_DIR = PILOT_DIR / "raw"
PILOT_WAIT_TIMEOUT_S = 600.0

sys.path.insert(0, str(PY_DEPS))
import minecraft_launcher_lib as mll  # noqa: E402

user32 = ctypes.WinDLL("user32", use_last_error=True)
WM_KEYDOWN, WM_KEYUP, WM_CHAR, WM_CLOSE = 0x0100, 0x0101, 0x0102, 0x0010
EXT_VKS = {0x21, 0x22, 0x23, 0x24, 0x25, 0x26, 0x27, 0x28, 0x2D, 0x2E}
VK_T, VK_BACK, VK_RETURN = 0x54, 0x08, 0x0D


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
    time.sleep(0.22)
    send_key(hwnd, VK_BACK, expected_pid)
    time.sleep(0.06)
    for ch in command:
        user32.PostMessageW(hwnd, WM_CHAR, ord(ch), 1)
        time.sleep(0.008)
    time.sleep(0.10)
    send_key(hwnd, VK_RETURN, expected_pid)
    time.sleep(0.25)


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


def main():
    RAW_DIR.mkdir(parents=True, exist_ok=True)
    done_flag = PILOT_DIR / "pilot_done.flag"
    if done_flag.exists():
        done_flag.unlink()
    state_file = PILOT_DIR / "pilot_state.json"
    if state_file.exists():
        state_file.unlink()

    # Configure G2 LIGHT profile in isolated copy
    (PROFILE / "config" / "oculus.properties").write_text(
        "enableShaders=true\nshaderPack=BleachGraphicsLab-G2\n",
        encoding="utf-8",
    )
    (PROFILE / "shaderpacks" / "BleachGraphicsLab-G2.txt").write_text(
        "COLOR_EFFECT=true\nBLEACH_EXPOSURE=1.03\nBLEACH_SATURATION=1.06\nBLEACH_TINT_STRENGTH=0.15\n",
        encoding="utf-8",
    )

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
    launcher_status = "ERROR"
    error_detail = None

    try:
        proc = subprocess.Popen(cmd_args, cwd=str(PROFILE), stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

        joined = False
        deadline = time.time() + 180.0
        while time.time() < deadline:
            if proc.poll() is not None:
                raise RuntimeError(f"Minecraft exited prematurely ({proc.returncode})")
            if hwnd is None:
                hwnd, _ = find_window_for_pid(proc.pid)
            if latest_log.exists() and "joined the game" in latest_log.read_text(encoding="utf-8", errors="replace"):
                joined = True
                break
            time.sleep(0.5)

        if not joined or hwnd is None:
            raise TimeoutError("Timed out waiting for Minecraft window/world join")

        time.sleep(6.0)
        send_command(hwnd, "/tp @s 0.5 -57 0.5 0 8", proc.pid)
        send_command(hwnd, "/time set 6000", proc.pid)
        send_command(hwnd, "/weather clear", proc.pid)
        time.sleep(10.0)  # Warmup

        state = {
            "pid": proc.pid,
            "hwnd": hwnd,
            "game_dir": str(PROFILE),
            "profile": "04_g2_light",
            "scenario": "A_vila_dia",
            "ready_at": time.strftime("%Y-%m-%dT%H:%M:%S"),
        }
        state_file.write_text(json.dumps(state, indent=2), encoding="utf-8")
        print(f"MINECRAFT_READY pid={proc.pid} hwnd={hwnd}", flush=True)

        wait_deadline = time.time() + PILOT_WAIT_TIMEOUT_S
        while proc.poll() is None and not done_flag.exists():
            if time.time() >= wait_deadline:
                launcher_status = "TIMEOUT"
                raise TimeoutError(f"Timed out after {PILOT_WAIT_TIMEOUT_S}s waiting for pilot completion")
            time.sleep(1.0)

        if done_flag.exists():
            launcher_status = "SIGNALED_DONE"
        elif proc.poll() is not None:
            launcher_status = "MC_EXITED_EARLY"

    except Exception as exc:
        error_detail = f"{type(exc).__name__}: {exc}"
        if launcher_status == "ERROR":
            launcher_status = "FAILED"
        raise
    finally:
        close_owned_process(proc, hwnd)
        termination_signal_received = done_flag.exists()
        capture_result_status = "MISSING"
        result_file = PILOT_DIR / "pilot_result.json"
        if result_file.exists():
            try:
                capture_result_status = json.loads(result_file.read_text(encoding="utf-8-sig")).get("overall_status", "UNKNOWN")
            except Exception:
                capture_result_status = "UNREADABLE"
        summary = {
            "launcher_status": launcher_status,
            "termination_signal_received": termination_signal_received,
            "capture_result_status": capture_result_status,
            "pid": proc.pid if proc else None,
            "mc_exit_code": proc.poll() if proc else None,
            "error": error_detail,
            "finished_at": time.strftime("%Y-%m-%dT%H:%M:%S"),
        }
        (PILOT_DIR / "launcher_result.json").write_text(json.dumps(summary, indent=2), encoding="utf-8")
        print(
            f"PILOT_MC_EXITED launcher_status={launcher_status} signal={termination_signal_received} capture={capture_result_status} code={summary['mc_exit_code']}",
            flush=True,
        )


if __name__ == "__main__":
    main()
