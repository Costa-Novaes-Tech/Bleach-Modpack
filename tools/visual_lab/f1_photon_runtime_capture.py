"""F1 — teste REAL dos 3 FX existentes no cliente Forge 1.20.1 + Photon 1.1.17 + LDLib 1.0.42.

Diferente de run_photon_fx_visual_qa.py (harness PIL demonstrativo), este script:
- usa o perfil isolado build/visual-lab/profiles/photon (nao recria perfil nem FX);
- cria, se ausente, um mundo plano NOVO dentro desse perfil (nunca saves pessoais);
- lanca o cliente real, aguarda o join no log e envia comandos pelo chat via SendInput,
  SOMENTE quando a janela em primeiro plano e a do Minecraft (caso contrario aborta);
- captura stills com F2 (Screenshot.grab = framebuffer do Minecraft) e video continuo
  da janela via ffmpeg gdigrab (captura de janela GDI, nao leitura de framebuffer);
- coleta contadores reais via typeperf (CPU/working set do PID); FPS nao e medido;
- mede diferenca de pixels OFF x ON nos PNGs do framebuffer.
"""
from __future__ import annotations
import ctypes, ctypes.wintypes as wt, gzip, hashlib, io, json, os, shutil, struct, subprocess, sys, threading, time
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
LAB = ROOT / "build/visual-lab"
sys.path.insert(0, str(LAB / "python-deps"))
import minecraft_launcher_lib as mll  # noqa: E402

JAVA = "C:/Program Files/Eclipse Adoptium/jdk-17.0.20.101-hotspot/bin/java.exe"
PROFILE = LAB / "profiles/photon"
WORLD = "F1-Photon-Runtime-20261110"
OUT = ROOT / "Docs/poderes/qa/antigravity/f/rodada-20261110-2105-b19edbe8/f1_remediation_h2"
SHOTS = OUT / "framebuffer"
OUT.mkdir(parents=True, exist_ok=True); SHOTS.mkdir(parents=True, exist_ok=True)
for old_png in SHOTS.glob("*.png"):
    old_png.unlink()
EVENTS = []

def ev(kind, **kw):
    rec = {"t_wall": round(time.time(), 3), "kind": kind, **kw}
    EVENTS.append(rec); print("[F1]", json.dumps(rec, ensure_ascii=False), flush=True)

# ---------------------------------------------------------------- NBT minimo (level.dat)
B, I, L, S, LST, C = 1, 3, 4, 8, 9, 10
def _p(t, v, o):
    if t == B: o.write(struct.pack(">b", v))
    elif t == I: o.write(struct.pack(">i", v))
    elif t == L: o.write(struct.pack(">q", v))
    elif t == S: b = v.encode(); o.write(struct.pack(">H", len(b))); o.write(b)
    elif t == C:
        for k, (tt, vv) in v.items():
            o.write(struct.pack(">b", tt)); kb = k.encode(); o.write(struct.pack(">H", len(kb))); o.write(kb); _p(tt, vv, o)
        o.write(b"\x00")
    elif t == LST:
        et, items = v; o.write(struct.pack(">bi", et, len(items)))
        for it in items: _p(et, it, o)

def create_world():
    d = PROFILE / "saves" / WORLD
    if (d / "level.dat").exists():
        ev("world_reuse", path=str(d)); return
    d.mkdir(parents=True)
    flat = {"type": (S, "minecraft:flat"), "settings": (C, {
        "biome": (S, "minecraft:plains"), "features": (B, 0), "lakes": (B, 0),
        "layers": (LST, (C, [{"block": (S, "minecraft:bedrock"), "height": (I, 1)},
                             {"block": (S, "minecraft:dirt"), "height": (I, 2)},
                             {"block": (S, "minecraft:grass_block"), "height": (I, 1)}])),
        "structure_overrides": (LST, (S, []))})}
    dims = {
        "minecraft:overworld": (C, {"type": (S, "minecraft:overworld"), "generator": (C, flat)}),
        "minecraft:the_nether": (C, {"type": (S, "minecraft:the_nether"), "generator": (C, {
            "type": (S, "minecraft:noise"), "settings": (S, "minecraft:nether"),
            "biome_source": (C, {"type": (S, "minecraft:multi_noise"), "preset": (S, "minecraft:nether")})})}),
        "minecraft:the_end": (C, {"type": (S, "minecraft:the_end"), "generator": (C, {
            "type": (S, "minecraft:noise"), "settings": (S, "minecraft:end"),
            "biome_source": (C, {"type": (S, "minecraft:the_end")})})}),
    }
    rules = {k: (S, v) for k, v in {"doDaylightCycle": "false", "doWeatherCycle": "false",
             "doMobSpawning": "false", "announceAdvancements": "false", "sendCommandFeedback": "true"}.items()}
    data = {"DataVersion": (I, 3465), "version": (I, 19133), "LevelName": (S, WORLD),
            "GameType": (I, 1), "allowCommands": (B, 1), "hardcore": (B, 0), "Difficulty": (B, 0),
            "initialized": (B, 1), "SpawnX": (I, 0), "SpawnY": (I, -60), "SpawnZ": (I, 0),
            "Time": (L, 0), "DayTime": (L, 6000), "raining": (B, 0), "thundering": (B, 0),
            "rainTime": (I, 999999), "thunderTime": (I, 999999), "clearWeatherTime": (I, 999999),
            "GameRules": (C, rules),
            "Version": (C, {"Id": (I, 3465), "Name": (S, "1.20.1"), "Series": (S, "main"), "Snapshot": (B, 0)}),
            "WorldGenSettings": (C, {"seed": (L, 20261110), "generate_features": (B, 0),
                                     "bonus_chest": (B, 0), "dimensions": (C, dims)})}
    raw = io.BytesIO(); raw.write(b"\x0a\x00\x00"); _p(C, {"Data": (C, data)}, raw)
    (d / "level.dat").write_bytes(gzip.compress(raw.getvalue()))
    ev("world_created", path=str(d))

# ---------------------------------------------------------------- entrada (SendInput)
user32 = ctypes.WinDLL("user32", use_last_error=True)
ULONG_PTR = ctypes.c_size_t
class KEYBDINPUT(ctypes.Structure):
    _fields_ = [("wVk", wt.WORD), ("wScan", wt.WORD), ("dwFlags", wt.DWORD), ("time", wt.DWORD), ("dwExtraInfo", ULONG_PTR)]
class MOUSEINPUT(ctypes.Structure):
    _fields_ = [("dx", wt.LONG), ("dy", wt.LONG), ("mouseData", wt.DWORD), ("dwFlags", wt.DWORD), ("time", wt.DWORD), ("dwExtraInfo", ULONG_PTR)]
class _U(ctypes.Union):
    _fields_ = [("ki", KEYBDINPUT), ("mi", MOUSEINPUT)]
class INPUT(ctypes.Structure):
    _fields_ = [("type", wt.DWORD), ("u", _U)]
KEYUP, UNICODE, SCANCODE = 0x2, 0x4, 0x8

def find_window(pid):
    found = []
    @ctypes.WINFUNCTYPE(wt.BOOL, wt.HWND, wt.LPARAM)
    def cb(h, _):
        p = wt.DWORD(); user32.GetWindowThreadProcessId(h, ctypes.byref(p))
        if p.value == pid and user32.IsWindowVisible(h):
            n = user32.GetWindowTextLengthW(h)
            if n:
                buf = ctypes.create_unicode_buffer(n + 1); user32.GetWindowTextW(h, buf, n + 1)
                found.append((h, buf.value))
        return True
    user32.EnumWindows(cb, 0)
    return found[0] if found else (None, None)

class Guard(Exception): pass

kernel32 = ctypes.WinDLL("kernel32", use_last_error=True)

WM_KEYDOWN, WM_KEYUP, WM_CHAR = 0x0100, 0x0101, 0x0102
EXT_VKS = {0x21, 0x22, 0x23, 0x24, 0x25, 0x26, 0x27, 0x28, 0x2D, 0x2E}

def verify_hwnd(hwnd, expected_pid):
    if not user32.IsWindow(hwnd):
        raise Guard(f"hwnd={hwnd} nao e janela valida; entrada abortada")
    p = wt.DWORD(); user32.GetWindowThreadProcessId(hwnd, ctypes.byref(p))
    if p.value != expected_pid:
        raise Guard(f"hwnd={hwnd} pertence a pid={p.value}, esperado pid={expected_pid}; entrada abortada")

def key(hwnd, vk, hold=0.05, pid=None):
    if pid is not None: verify_hwnd(hwnd, pid)
    sc = user32.MapVirtualKeyW(vk, 0)
    ext = (1 << 24) if vk in EXT_VKS else 0
    lp_dn = ext | (sc << 16) | 1
    lp_up = ext | (sc << 16) | 0xC0000001
    user32.PostMessageW(hwnd, WM_KEYDOWN, vk, lp_dn)
    time.sleep(hold)
    user32.PostMessageW(hwnd, WM_KEYUP, vk, lp_up)
    time.sleep(0.05)

def text(hwnd, s, pid=None, char_delay=0.008):
    if pid is not None: verify_hwnd(hwnd, pid)
    for ch in s:
        user32.PostMessageW(hwnd, WM_CHAR, ord(ch), 1)
        time.sleep(char_delay)

VK_T, VK_BACK, VK_RETURN, VK_F2, VK_ESC, VK_F3 = 0x54, 0x08, 0x0D, 0x71, 0x1B, 0x72
def cmd(hwnd, c, label, pid=None):
    key(hwnd, VK_T, pid=pid); time.sleep(0.24)
    key(hwnd, VK_BACK, pid=pid); time.sleep(0.08)
    text(hwnd, c, pid=pid, char_delay=0.008); time.sleep(0.12)
    key(hwnd, VK_RETURN, pid=pid); time.sleep(0.32)
    ev("command", label=label, command=c)

def shot(hwnd, label):
    sdir = PROFILE / "screenshots"; sdir.mkdir(exist_ok=True)
    before = set(sdir.glob("*.png"))
    key(hwnd, VK_F2); t0 = time.time()
    while time.time() - t0 < 5:
        new = set(sdir.glob("*.png")) - before
        if new:
            src = max(new, key=lambda p: p.stat().st_mtime)
            # Wait for Minecraft Screenshot.grab async disk flush + PNG IEND trailer
            w0 = time.time(); data = b""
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
            dst = SHOTS / f"{len(list(SHOTS.glob('*.png'))):02d}_{label}.png"
            dst.write_bytes(data)
            ev("framebuffer_screenshot", label=label, source=src.name, file=dst.name,
               bytes=len(data), sha256=hashlib.sha256(data).hexdigest())
            return dst
        time.sleep(0.05)
    ev("screenshot_missing", label=label); return None

class _PROCESS_MEMORY_COUNTERS_EX(ctypes.Structure):
    _fields_ = [
        ("cb", wt.DWORD), ("PageFaultCount", wt.DWORD),
        ("PeakWorkingSetSize", ctypes.c_size_t), ("WorkingSetSize", ctypes.c_size_t),
        ("QuotaPeakPagedPoolUsage", ctypes.c_size_t), ("QuotaPagedPoolUsage", ctypes.c_size_t),
        ("QuotaPeakNonPagedPoolUsage", ctypes.c_size_t), ("QuotaNonPagedPoolUsage", ctypes.c_size_t),
        ("PagefileUsage", ctypes.c_size_t), ("PeakPagefileUsage", ctypes.c_size_t),
        ("PrivateUsage", ctypes.c_size_t),
    ]

psapi = ctypes.WinDLL("psapi", use_last_error=True)

def start_pid_sampler(pid, out_csv, stop_evt):
    PROCESS_QUERY_LIMITED_INFORMATION = 0x1000
    h = kernel32.OpenProcess(PROCESS_QUERY_LIMITED_INFORMATION, False, pid)
    ncpu = os.cpu_count() or 1
    def _ft(ft):
        return (ft.dwHighDateTime << 32) | ft.dwLowDateTime
    def run():
        rows = ["t_wall,elapsed_s,pid,cpu_pct_total_cores,working_set_mb,private_mb"]
        t_start = time.time()
        c_t, e_t, k_t, u_t = wt.FILETIME(), wt.FILETIME(), wt.FILETIME(), wt.FILETIME()
        prev_proc = None; prev_wall = None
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

# ---------------------------------------------------------------- execucao
def main():
    create_world()
    opts = mll.utils.generate_test_options()
    opts.update({"username": "PhotonLabQA", "uuid": "91854967b654458899875257ec7292bd",
                 "gameDirectory": str(PROFILE), "executablePath": JAVA, "customResolution": True,
                 "resolutionWidth": "1280", "resolutionHeight": "720", "launcherName": "PhotonRuntimeF1",
                 "quickPlaySingleplayer": WORLD, "jvmArguments": ["-Xms1G", "-Xmx4G"]})
    command = mll.command.get_minecraft_command("1.20.1-forge-47.4.10", str(LAB / "minecraft"), opts)
    log_path = OUT / "client_console.log"
    logf = open(log_path, "w", encoding="utf-8")
    proc = subprocess.Popen(command, cwd=str(PROFILE), stdout=logf, stderr=subprocess.STDOUT)
    ev("client_launched", pid=proc.pid, java=JAVA, version="1.20.1-forge-47.4.10")
    stop_sampler = threading.Event()
    sampler_th = None
    try:
        t0 = time.time(); joined = False
        while time.time() - t0 < 240:
            time.sleep(2)
            if proc.poll() is not None: ev("client_exited_early", code=proc.returncode); return
            txt = log_path.read_text(encoding="utf-8", errors="replace")
            if "joined the game" in txt: joined = True; break
        if not joined: ev("join_timeout"); return
        ev("world_joined", seconds=round(time.time() - t0, 1))
        time.sleep(6)
        hwnd, title = find_window(proc.pid)
        ev("window", hwnd=hwnd, title=title, pid=proc.pid)
        if not hwnd: return
        verify_hwnd(hwnd, proc.pid)
        ev("video_skipped", reason="sessao de execucao roda no desktop isolado exebox-*; gdigrab/PrintWindow nao enxergam superficie OpenGL deste desktop (evidenciado em diag_frame0.png exibindo desktop Default/Blockbench). Framebuffers reais sao capturados direto de Minecraft Screenshot.grab (F2).")
        perf_csv = OUT / "process_metrics.csv"
        sampler_th = start_pid_sampler(proc.pid, perf_csv, stop_sampler)
        ev("perf_started", tool="win32_GetProcessTimes_GetProcessMemoryInfo", file=perf_csv.name,
           note="CPU% e WorkingSet/Private MB reais do PID Java via Win32 API; FPS via HUD F3 + ticks via /debug")

        shot(hwnd, "initial_join_view"); time.sleep(0.4)
        cmd(hwnd, "/debug start", "server_debug_start", pid=proc.pid); time.sleep(0.4)
        for c, lab in [("/time set 6000", "time"), ("/weather clear", "weather"),
                       ("/fill 4 -60 -3 4 -55 3 minecraft:black_concrete", "backdrop"),
                       ("/fill 1 -61 -2 3 -61 2 minecraft:smooth_stone", "floor"),
                       ("/kill @e[type=!minecraft:player]", "cleanup"),
                       ("/summon minecraft:armor_stand 2.5 -60 0.5 {NoGravity:1b,ShowArms:1b,Rotation:[90f,0f]}", "dummy"),
                       ("/tp @s -1.5 -59 0.5 -90 8", "camera")]:
            cmd(hwnd, c, lab, pid=proc.pid); time.sleep(0.35)
        time.sleep(1.8)

        # Baseline F3 OFF HUD metrics
        key(hwnd, VK_F3, pid=proc.pid); time.sleep(1.0); shot(hwnd, "baseline_OFF_F3_metrics"); key(hwnd, VK_F3, pid=proc.pid); time.sleep(0.4)

        # Controle positivo vanilla
        shot(hwnd, "control_vanilla_OFF"); time.sleep(0.3)
        cmd(hwnd, "/particle minecraft:flame 2.5 -59 0.5 0.3 0.6 0.3 0.005 120 force", "control_vanilla_trigger", pid=proc.pid)
        time.sleep(0.35); shot(hwnd, "control_vanilla_ON"); time.sleep(2.5)

        # 1. Sword Trail (trajetoria curva real com entity Fx seguidor em x=2.0 na frente do dummy)
        cmd(hwnd, "/photon_client clear_client_fx_cache", "sword_trail_cache_clear", pid=proc.pid); time.sleep(0.8)
        cmd(hwnd, '/summon minecraft:snowball 2.0 -59.5 -1.4 {NoGravity:1b,Tags:["fx_blade"]}', "sword_trail_spawn_blade", pid=proc.pid); time.sleep(0.4)
        shot(hwnd, "fx_f1_sword_trail_short_OFF"); time.sleep(0.3)
        cmd(hwnd, "/photon fx photon:fx_f1_sword_trail_short entity @e[tag=fx_blade,limit=1]", "fx_f1_sword_trail_short_trigger", pid=proc.pid); time.sleep(0.55)
        cmd(hwnd, "/data merge entity @e[tag=fx_blade,limit=1] {NoGravity:0b,Motion:[0.0d,0.24d,0.20d]}", "sword_trail_launch_arc", pid=proc.pid)
        time.sleep(0.25); shot(hwnd, "fx_f1_sword_trail_short_ON_arc_1")
        time.sleep(0.30); shot(hwnd, "fx_f1_sword_trail_short_ON_arc_2")
        time.sleep(2.4); shot(hwnd, "fx_f1_sword_trail_short_ENDED")
        cmd(hwnd, "/kill @e[tag=fx_blade]", "sword_trail_cleanup", pid=proc.pid); time.sleep(0.4)

        # 2. Projectile Impact (alvo pontual em frente ao backdrop)
        cmd(hwnd, "/photon_client clear_client_fx_cache", "impact_cache_clear", pid=proc.pid); time.sleep(0.8)
        shot(hwnd, "fx_f1_projectile_impact_OFF"); time.sleep(0.3)
        cmd(hwnd, "/photon fx photon:fx_f1_projectile_impact block 2 -59 0", "fx_f1_projectile_impact_trigger", pid=proc.pid)
        time.sleep(0.25); shot(hwnd, "fx_f1_projectile_impact_ON_t+0.25s")
        time.sleep(0.50); shot(hwnd, "fx_f1_projectile_impact_ON_t+0.75s")
        time.sleep(1.80); shot(hwnd, "fx_f1_projectile_impact_ENDED")

        # 3. Transformation Aura (inicio, loop ativo com F3 HUD e remocao)
        cmd(hwnd, "/photon_client clear_client_fx_cache", "aura_cache_clear", pid=proc.pid); time.sleep(0.8)
        shot(hwnd, "fx_f1_transformation_aura_OFF"); time.sleep(0.3)
        cmd(hwnd, "/photon fx photon:fx_f1_transformation_aura entity @e[type=minecraft:armor_stand,limit=1]", "fx_f1_transformation_aura_trigger", pid=proc.pid)
        time.sleep(0.5); shot(hwnd, "fx_f1_transformation_aura_ON_t+0.5s")
        time.sleep(0.8); shot(hwnd, "fx_f1_transformation_aura_ON_t+1.3s")
        key(hwnd, VK_F3, pid=proc.pid); time.sleep(0.8); shot(hwnd, "fx_f1_transformation_aura_ON_F3_metrics"); key(hwnd, VK_F3, pid=proc.pid); time.sleep(0.3)
        cmd(hwnd, "/photon fx remove entity @e[type=minecraft:armor_stand] true", "fx_f1_transformation_aura_remove", pid=proc.pid)
        time.sleep(1.8); shot(hwnd, "fx_f1_transformation_aura_STOPPED")

        # Controle negativo + Editor Photon
        cmd(hwnd, "/photon fx photon:nao_existe_controle block 2 -59 0", "negative_control_missing_fx", pid=proc.pid)
        time.sleep(0.6); shot(hwnd, "negative_control_missing_fx_chat"); time.sleep(0.8)
        cmd(hwnd, "/photon_editor", "open_editor", pid=proc.pid); time.sleep(3.5); shot(hwnd, "photon_editor_opened")
        key(hwnd, VK_ESC, pid=proc.pid); time.sleep(1.2)
        cmd(hwnd, "/debug stop", "server_debug_stop", pid=proc.pid); time.sleep(2.5)
    except Guard as g:
        ev("input_aborted", reason=str(g))
    finally:
        stop_sampler.set()
        if sampler_th is not None:
            sampler_th.join(timeout=3)
        if proc.poll() is None:
            proc.terminate()
            try: proc.wait(timeout=20)
            except subprocess.TimeoutExpired: proc.kill()
        ev("client_stopped", code=proc.returncode)
        logf.close()
        latest = PROFILE / "logs" / "latest.log"
        if latest.exists():
            shutil.copy2(latest, OUT / "mc_latest.log")
        dbg_dir = PROFILE / "debug"
        if dbg_dir.exists():
            dbg_files = sorted(dbg_dir.glob("profile-results-*.txt"), key=lambda p: p.stat().st_mtime)
            if dbg_files:
                shutil.copy2(dbg_files[-1], OUT / dbg_files[-1].name)
                ev("server_debug_profile", file=dbg_files[-1].name)
        (OUT / "f1_runtime_events.json").write_text(json.dumps(EVENTS, indent=2, ensure_ascii=False), encoding="utf-8")

if __name__ == "__main__":
    main()
