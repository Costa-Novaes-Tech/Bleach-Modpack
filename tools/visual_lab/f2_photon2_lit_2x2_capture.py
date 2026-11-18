#!/usr/bin/env python3
"""Matriz causal 2x2 (litParticles x LightObject ciano) + calibracao de clipping ciano no NeoForge 1.21.1."""
from __future__ import annotations

import json
import shutil
import statistics
import subprocess
import sys
import threading
import time
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
import f2_photon2_runtime_capture as base  # noqa: E402
import trilha_b_photon2_matrix as tb  # noqa: E402

OUT_DIR = base.ROOT / "Docs" / "poderes" / "qa" / "antigravity" / "f" / "rodada-20261117-lit2x2" / "f2_lit_2x2"
WORLD_NAME = "F2-Photon2-Matrix-20261116"


def rois_2x2(png_path: Path) -> dict:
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
                "particle_core": box_stats(0.52, 0.40, 0.59, 0.50),
                "particle_halo": box_stats(0.47, 0.33, 0.64, 0.56),
                "source_center": box_stats(0.42, 0.35, 0.58, 0.65),
                "exposed_wall_right": box_stats(0.65, 0.25, 0.90, 0.65),
                "far_control_top": box_stats(0.05, 0.08, 0.25, 0.22),
            },
        }


def run_2x2() -> int:
    shots = OUT_DIR / "framebuffer"
    OUT_DIR.mkdir(parents=True, exist_ok=True)
    shots.mkdir(parents=True, exist_ok=True)
    for old in shots.glob("*.png"):
        old.unlink()

    events = []

    def ev(kind, **kw):
        rec = {"t_wall": round(time.time(), 3), "kind": kind, **kw}
        events.append(rec)
        print("[F2-LIT-2X2]", json.dumps(rec, ensure_ascii=False), flush=True)

    base.WORLD = WORLD_NAME
    base.PROFILE.mkdir(parents=True, exist_ok=True)
    base.ensure_options_txt()
    tb.set_shadow_mode("VOXEL")
    base.create_world_1211(ev)

    command = base.launch_mc()
    log_path = OUT_DIR / "client_console.log"
    logf = open(log_path, "w", encoding="utf-8")
    proc = subprocess.Popen(command, cwd=str(base.PROFILE), stdout=logf, stderr=subprocess.STDOUT)
    ev("client_launched", pid=proc.pid, java=base.JAVA, version=base.VERSION_ID, world=WORLD_NAME)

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

        tb.setup_matrix_chamber(hwnd, proc.pid, ev)
        time.sleep(0.5)

        def cap3(prefix: str):
            for i in range(3):
                time.sleep(0.45)
                base.shot(hwnd, shots, f"{prefix}_r{i}", proc.pid, ev)

        # Etapa 1: Baseline (3 captures)
        cap3("00_baseline_off")

        # Etapa 2: 2x2 matrix (3 captures each)
        # Case A: litParticles=OFF, LightObject=OFF
        base.cmd(hwnd, "/photon fx photon:fx_f2l_unlit_particle block 2 -59 0", "caseA_on", proc.pid, ev)
        time.sleep(0.9)
        cap3("01_caseA_litOFF_lightOFF")
        base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "caseA_off", proc.pid, ev)
        time.sleep(0.5)

        # Case B: litParticles=ON, LightObject=OFF (untouched fx_f2m_lit_particle_compact)
        base.cmd(hwnd, "/photon fx photon:fx_f2m_lit_particle_compact block 2 -59 0", "caseB_on", proc.pid, ev)
        time.sleep(0.9)
        cap3("02_caseB_litON_lightOFF")
        base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "caseB_off", proc.pid, ev)
        time.sleep(0.5)

        # Case C: litParticles=OFF, LightObject=ON (cyan)
        base.cmd(hwnd, "/photon fx photon:fx_f2l_unlit_particle block 2 -59 0", "caseC_p_on", proc.pid, ev)
        base.cmd(hwnd, "/photon fx photon:fx_f2l_cyan_light_only block 2 -59 -1", "caseC_l_on", proc.pid, ev)
        time.sleep(0.9)
        cap3("03_caseC_litOFF_lightON")
        base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "caseC_p_off", proc.pid, ev)
        base.cmd(hwnd, "/photon fx remove block 2 -59 -1 true", "caseC_l_off", proc.pid, ev)
        time.sleep(0.5)

        # Case D: litParticles=ON, LightObject=ON (cyan)
        base.cmd(hwnd, "/photon fx photon:fx_f2m_lit_particle_compact block 2 -59 0", "caseD_p_on", proc.pid, ev)
        base.cmd(hwnd, "/photon fx photon:fx_f2l_cyan_light_only block 2 -59 -1", "caseD_l_on", proc.pid, ev)
        time.sleep(0.9)
        cap3("04_caseD_litON_lightON")

        # 10s temporal check on Case D
        for t_i in range(10):
            time.sleep(1.0)
            base.shot(hwnd, shots, f"05_temporal_caseD_t{t_i:02d}", proc.pid, ev)

        base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "caseD_p_off", proc.pid, ev)
        base.cmd(hwnd, "/photon fx remove block 2 -59 -1 true", "caseD_l_off", proc.pid, ev)
        time.sleep(0.7)
        cap3("06_cleanup_post_2x2")

        # Etapa 4: Cyan clipping adjustment (single-parameter variants)
        # Variant 1: fx_f2m_lit_particle_compact + fx_f2l_cyan_light_int06 (light intensity 12 -> 6)
        base.cmd(hwnd, "/photon fx photon:fx_f2m_lit_particle_compact block 2 -59 0", "cal1_p_on", proc.pid, ev)
        base.cmd(hwnd, "/photon fx photon:fx_f2l_cyan_light_int06 block 2 -59 -1", "cal1_l_on", proc.pid, ev)
        time.sleep(0.9)
        cap3("07_cal_cyan_light_int06")
        base.cmd(hwnd, "/photon fx remove block 2 -59 0 true", "cal1_p_off", proc.pid, ev)
        base.cmd(hwnd, "/photon fx remove block 2 -59 -1 true", "cal1_l_off", proc.pid, ev)
        time.sleep(0.5)

        # Variant 2: fx_f2l_cyan_combined_lowclip (hdr 0.65, rate 2, light 8)
        base.cmd(hwnd, "/photon fx photon:fx_f2l_cyan_combined_lowclip block 2 -59 -1", "cal2_on", proc.pid, ev)
        time.sleep(0.9)
        cap3("08_cal_cyan_combined_lowclip")
        base.cmd(hwnd, "/photon fx remove block 2 -59 -1 true", "cal2_off", proc.pid, ev)
        time.sleep(0.7)
        cap3("09_final_cleanup_off")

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

    # Aggregate 3-rep stats per condition + 10s temporal stats
    shot_metrics = {}
    for s in [e for e in events if e["kind"] == "framebuffer_screenshot"]:
        fp = shots / s["file"]
        if fp.exists():
            shot_metrics[s["file"]] = {"path": str(fp.relative_to(base.ROOT)), "sha256": s["sha256"], "bytes": s["bytes"], **rois_2x2(fp)}

    groups = {}
    for fname, m in sorted(shot_metrics.items()):
        # strip leading NN_ and trailing _rN.png
        parts = fname.split("_", 1)[1].rsplit("_r", 1)[0]
        if "_temporal_" in fname:
            parts = "05_temporal_caseD"
        groups.setdefault(parts, []).append(m)

    agg = {}
    for gname, items in groups.items():
        agg[gname] = {"n": len(items), "rois": {}}
        for rname in ("particle_core", "particle_halo", "source_center", "exposed_wall_right", "far_control_top"):
            lumas = [it["rois"][rname]["mean_luma"] for it in items]
            clips = [it["rois"][rname]["clipped_frac_ge245"] for it in items]
            rgbs = [it["rois"][rname]["mean_rgb"] for it in items]
            agg[gname]["rois"][rname] = {
                "mean_luma_avg": round(statistics.mean(lumas), 3),
                "mean_luma_stdev": round(statistics.stdev(lumas), 4) if len(lumas) > 1 else 0.0,
                "mean_rgb_avg": [round(statistics.mean(r[i] for r in rgbs), 2) for i in range(3)],
                "clipped_avg": round(statistics.mean(clips), 4),
            }

    log_txt = (OUT_DIR / "mc_latest.log").read_text(encoding="utf-8", errors="replace") if (OUT_DIR / "mc_latest.log").exists() else ""
    fx_err = [ln for ln in log_txt.splitlines() if "Failed to load fx" in ln]
    (OUT_DIR / "manifest.json").write_text(
        json.dumps({"fx_load_errors_count": len(fx_err), "fx_load_errors": fx_err, "aggregate": agg, "screenshots": shot_metrics}, indent=2, ensure_ascii=False),
        encoding="utf-8",
    )
    print(f"[F2-LIT-2X2] Done -> {OUT_DIR} (shots={len(shot_metrics)}, fx_err={len(fx_err)})", flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(run_2x2())
