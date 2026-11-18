import ctypes
import ctypes.wintypes as wt
import subprocess
import sys
import time
from pathlib import Path

WORKTREE = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab")
MC_RUNTIME = Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-teste-mods\build\visual-lab\minecraft")
PY_DEPS = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack\build\visual-lab\python-deps")
JAVA = Path(r"C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\bin\java.exe")
PROFILE = WORKTREE / "build" / "g2-profile"

sys.path.insert(0, str(PY_DEPS))
import minecraft_launcher_lib as mll

user32 = ctypes.WinDLL("user32", use_last_error=True)
WM_KEYDOWN, WM_KEYUP, WM_CLOSE = 0x0100, 0x0101, 0x0010
VK_F3, VK_L = 0x72, 0x4C

def find_window_for_pid(pid):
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

def send_f3_l(hwnd):
    sc_f3 = user32.MapVirtualKeyW(VK_F3, 0)
    sc_l = user32.MapVirtualKeyW(VK_L, 0)
    user32.PostMessageW(hwnd, WM_KEYDOWN, VK_F3, (sc_f3 << 16) | 1)
    time.sleep(0.08)
    user32.PostMessageW(hwnd, WM_KEYDOWN, VK_L, (sc_l << 16) | 1)
    time.sleep(0.08)
    user32.PostMessageW(hwnd, WM_KEYUP, VK_L, (sc_l << 16) | 0xC0000001)
    time.sleep(0.05)
    user32.PostMessageW(hwnd, WM_KEYUP, VK_F3, (sc_f3 << 16) | 0xC0000001)

options = {
    "username": "GraphicsLabG3",
    "uuid": "00000000-0000-0000-0000-000000000003",
    "token": "0",
    "executablePath": str(JAVA),
    "gameDirectory": str(PROFILE),
    "customResolution": True,
    "resolutionWidth": "1280",
    "resolutionHeight": "720",
    "quickPlaySingleplayer": "g2_lab_world",
}
cmd = mll.command.get_minecraft_command("1.20.1-forge-47.4.10", str(MC_RUNTIME), options)
latest_log = PROFILE / "logs" / "latest.log"
if latest_log.exists(): latest_log.unlink()

proc = subprocess.Popen(cmd, cwd=str(PROFILE), stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
hwnd = None
t0 = time.time()
while time.time() - t0 < 120:
    if hwnd is None:
        hwnd, _ = find_window_for_pid(proc.pid)
    if latest_log.exists() and "joined the game" in latest_log.read_text(encoding="utf-8", errors="replace"):
        break
    time.sleep(0.5)

time.sleep(4)
send_f3_l(hwnd)
print("Sent F3+L, waiting 13s...", flush=True)
time.sleep(13)
user32.PostMessageW(hwnd, WM_CLOSE, 0, 0)
proc.wait(timeout=15)

for p in sorted((PROFILE / "debug").glob("**/*")):
    print("DEBUG_FILE:", p)
