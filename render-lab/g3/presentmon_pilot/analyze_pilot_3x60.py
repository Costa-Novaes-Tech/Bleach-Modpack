import csv
import hashlib
import json
import math
import statistics
import sys
from collections import Counter
from pathlib import Path

WORKTREE = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack\antigravity-graphics-lab")


def sha256_file(p: Path) -> str:
    return hashlib.sha256(p.read_bytes()).hexdigest()


def percentile(sorted_vals: list[float], p: float) -> float | None:
    if not sorted_vals:
        return None
    k = (len(sorted_vals) - 1) * (p / 100.0)
    f = math.floor(k)
    c = math.ceil(k)
    if f == c:
        return sorted_vals[int(k)]
    return sorted_vals[f] * (c - k) + sorted_vals[c] * (k - f)


def parse_float(val: str) -> float | None:
    if val is None:
        return None
    s = val.strip()
    if not s or s.upper() == "NA":
        return None
    try:
        v = float(s)
        return v if math.isfinite(v) else None
    except ValueError:
        return None


def analyze_csv(csv_path: Path, expected_pid: int) -> dict:
    if not csv_path.exists() or csv_path.stat().st_size == 0:
        return {
            "csv_created": csv_path.exists(),
            "csv_bytes": csv_path.stat().st_size if csv_path.exists() else 0,
            "structurally_valid": False,
            "coverage_adequate": False,
            "percentiles_computed": False,
            "status": "FAILED",
            "reason": "CSV missing or empty",
        }

    with open(csv_path, "r", encoding="utf-8", errors="replace", newline="") as f:
        reader = csv.DictReader(f)
        fields = reader.fieldnames or []
        req = ["ProcessID", "TimeInMs", "MsBetweenPresents", "MsGPUTime"]
        missing_cols = [c for c in req if c not in fields]
        if missing_cols:
            return {
                "csv_created": True,
                "csv_bytes": csv_path.stat().st_size,
                "csv_sha256": sha256_file(csv_path),
                "structurally_valid": False,
                "coverage_adequate": False,
                "percentiles_computed": False,
                "status": "FAILED",
                "reason": f"Missing required columns: {missing_cols}",
            }

        total_rows = 0
        pid_mismatches = 0
        times_ms = []
        presents_ms = []
        gpu_ms = []
        disp_ms = []
        present_modes = Counter()
        present_runtimes = Counter()

        for row in reader:
            total_rows += 1
            try:
                rpid = int(row["ProcessID"])
            except Exception:
                rpid = -1
            if rpid != expected_pid:
                pid_mismatches += 1

            t = parse_float(row.get("TimeInMs"))
            if t is not None:
                times_ms.append(t)

            mp = parse_float(row.get("MsBetweenPresents"))
            if mp is not None:
                presents_ms.append(mp)

            mg = parse_float(row.get("MsGPUTime"))
            if mg is not None:
                gpu_ms.append(mg)

            md = parse_float(row.get("MsBetweenDisplayChange"))
            if md is not None:
                disp_ms.append(md)

            present_modes[row.get("PresentMode", "UNKNOWN")] += 1
            present_runtimes[row.get("PresentRuntime", "UNKNOWN")] += 1

    dur_s = round((max(times_ms) - min(times_ms)) / 1000.0, 3) if len(times_ms) >= 2 else None
    all_pid_match = (total_rows > 0) and (pid_mismatches == 0)
    structurally_valid = all_pid_match and (dur_s is not None) and (55.0 <= dur_s <= 65.0)

    pres_cov_pct = round(100.0 * len(presents_ms) / total_rows, 2) if total_rows else 0.0
    gpu_cov_pct = round(100.0 * len(gpu_ms) / total_rows, 2) if total_rows else 0.0
    disp_cov_pct = round(100.0 * len(disp_ms) / total_rows, 2) if total_rows else 0.0

    coverage_adequate = (len(presents_ms) >= 100) and (pres_cov_pct >= 95.0)

    sp = sorted(presents_ms)
    sg = sorted(gpu_ms)
    pres_mean = statistics.mean(presents_ms) if presents_ms else None
    fps_from_presents = round(1000.0 / pres_mean, 2) if (pres_mean and pres_mean > 0) else None

    stats_presents = {
        "valid_count": len(presents_ms),
        "valid_pct": pres_cov_pct,
        "mean_ms": round(pres_mean, 4) if pres_mean is not None else None,
        "p50_ms": round(percentile(sp, 50.0), 4) if sp else None,
        "p95_ms": round(percentile(sp, 95.0), 4) if sp else None,
        "p99_ms": round(percentile(sp, 99.0), 4) if sp else None,
        "max_ms": round(max(sp), 4) if sp else None,
        "fps_equiv_from_mean_presents": fps_from_presents,
    }
    stats_gpu = {
        "valid_count": len(gpu_ms),
        "valid_pct": gpu_cov_pct,
        "mean_ms": round(statistics.mean(gpu_ms), 4) if gpu_ms else None,
        "p50_ms": round(percentile(sg, 50.0), 4) if sg else None,
        "p95_ms": round(percentile(sg, 95.0), 4) if sg else None,
        "p99_ms": round(percentile(sg, 99.0), 4) if sg else None,
        "max_ms": round(max(sg), 4) if sg else None,
    }

    percentiles_computed = (stats_presents["p50_ms"] is not None) and coverage_adequate
    if not structurally_valid:
        status = "FAILED"
        reason = f"Structural/duration/PID check failed (pid_mismatches={pid_mismatches}, dur_s={dur_s})"
    elif not coverage_adequate:
        status = "INCONCLUSIVE"
        reason = f"Insufficient MsBetweenPresents coverage ({len(presents_ms)}/{total_rows}, {pres_cov_pct}%)"
    else:
        status = "SUCCESS"
        reason = None

    return {
        "csv_created": True,
        "csv_bytes": csv_path.stat().st_size,
        "csv_sha256": sha256_file(csv_path),
        "total_rows": total_rows,
        "all_pid_match": all_pid_match,
        "pid_mismatches": pid_mismatches,
        "time_start_ms": round(min(times_ms), 4) if times_ms else None,
        "time_end_ms": round(max(times_ms), 4) if times_ms else None,
        "duration_s": dur_s,
        "structurally_valid": structurally_valid,
        "coverage_adequate": coverage_adequate,
        "percentiles_computed": percentiles_computed,
        "present_modes": dict(present_modes),
        "present_runtimes": dict(present_runtimes),
        "MsBetweenPresents": stats_presents,
        "MsGPUTime": stats_gpu,
        "MsBetweenDisplayChange_valid_count": len(disp_ms),
        "MsBetweenDisplayChange_valid_pct": disp_cov_pct,
        "status": status,
        "reason": reason,
    }


def main():
    run_dir = Path(sys.argv[1])
    helper_meta = json.loads((run_dir / "helper_meta.json").read_text(encoding="utf-8-sig"))
    orch_meta = json.loads((run_dir / "orchestrator_meta.json").read_text(encoding="utf-8-sig"))
    target_pid = int(helper_meta["target_pid"])

    rep_results = []
    for rmeta in helper_meta.get("repetitions", []):
        csv_p = Path(rmeta["csv_path"])
        analysis = analyze_csv(csv_p, target_pid)
        if rmeta.get("exit_code") != 0:
            analysis["status"] = "FAILED"
            analysis["reason"] = f"PresentMon exit_code={rmeta.get('exit_code')}"
        rep_results.append({**rmeta, **analysis})

    if len(rep_results) < 3 or any(r["status"] == "FAILED" for r in rep_results):
        overall = "FAILED"
    elif any(r["status"] == "INCONCLUSIVE" for r in rep_results):
        overall = "INCONCLUSIVE"
    else:
        overall = "SUCCESS"

    # Hash logs & scripts
    logs_dir = run_dir / "logs"
    log_hashes = {}
    if logs_dir.exists():
        for lp in sorted(logs_dir.iterdir()):
            if lp.is_file():
                log_hashes[lp.name] = sha256_file(lp)

    pilot_dir = WORKTREE / "render-lab" / "g3" / "presentmon_pilot"
    script_hashes = {}
    for sn in ("launch_pilot_mc.py", "run_pilot_3x60.ps1", "presentmon_helper_3x60.ps1", "analyze_pilot_3x60.py"):
        sp = pilot_dir / sn
        if sp.exists():
            script_hashes[sn] = sha256_file(sp)

    summary = {
        "run_id": helper_meta["run_id"],
        "overall_status": overall,
        "profile": "04_g2_light",
        "scenario": "A_vila_dia",
        "target_pid": target_pid,
        "orchestrator_is_elevated": orch_meta.get("orchestrator_is_elevated"),
        "mc_launched_without_elevation": orch_meta.get("mc_launched_without_elevation"),
        "mc_closed_cleanly": orch_meta.get("mc_closed_cleanly"),
        "mc_exit_code": orch_meta.get("mc_exit_code"),
        "repetitions": rep_results,
        "log_hashes": log_hashes,
        "script_hashes": script_hashes,
    }

    (run_dir / "pilot_3x60_result.json").write_text(json.dumps(summary, indent=2, ensure_ascii=False), encoding="utf-8")

    # Write markdown report
    lines = [
        f"# Piloto PresentMon 2.6.0 (3 × 60 s) — `{helper_meta['run_id']}`",
        "",
        f"- **Conclusão Geral:** **`{overall}`** *(piloto de instrumentação no cenário `A_vila_dia` / `04_g2_light`; não aprova G3 nem autoriza G4)*",
        f"- **PID Alvo:** `{target_pid}` | **Orquestrador elevado?** `{orch_meta.get('orchestrator_is_elevated')}` | **Minecraft sem elevação?** `{orch_meta.get('mc_launched_without_elevation')}` | **Encerrado pelo launcher?** `{orch_meta.get('mc_closed_cleanly')}` (`mc_exit_code={orch_meta.get('mc_exit_code')}`)",
        "",
        "## Resultados por Repetição",
        "",
        "| Rep | Status | Exit | Linhas | Duração (s) | `MsBetweenPresents` válidos | `p50 / p95 / p99` Presents (ms) | FPS equiv. (`1000/mean`) | `MsGPUTime` válidos | `p50 / p95 / p99` GPU (ms) | `MsBetweenDisplayChange` válidos |",
        "| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |",
    ]
    for r in rep_results:
        mp = r.get("MsBetweenPresents", {})
        mg = r.get("MsGPUTime", {})
        lines.append(
            f"| {r['repetition']} | `{r['status']}` | `{r['exit_code']}` | `{r.get('total_rows', 0)}` | `{r.get('duration_s')}` | "
            f"`{mp.get('valid_count')}` ({mp.get('valid_pct')}%) | `{mp.get('p50_ms')} / {mp.get('p95_ms')} / {mp.get('p99_ms')}` | `{mp.get('fps_equiv_from_mean_presents')}` | "
            f"`{mg.get('valid_count')}` ({mg.get('valid_pct')}%) | `{mg.get('p50_ms')} / {mg.get('p95_ms')} / {mg.get('p99_ms')}` | "
            f"`{r.get('MsBetweenDisplayChange_valid_count')}` ({r.get('MsBetweenDisplayChange_valid_pct')}%) |"
        )
    lines.extend([
        "",
        "> **Nota metodológica:** `MsBetweenPresents` mede o intervalo entre chamadas `Present` no caminho OpenGL (`PresentMode=Composed: Copy with GPU GDI`, `PresentRuntime=Other`); `MsGPUTime` mede o tempo de GPU reportado pelo PresentMon para o trabalho do frame (não é o frametime total); `MsBetweenDisplayChange` possui amostras `NA` no modo composto e não é tratado como cobertura completa.",
        "",
        "## Hashes SHA-256 dos CSVs",
        "",
    ])
    for r in rep_results:
        lines.append(f"- Rep {r['repetition']}: `{r['csv_path']}` -> `{r.get('csv_sha256')}`")

    (run_dir / "RELATORIO-PILOTO-3X60.md").write_text("\n".join(lines) + "\n", encoding="utf-8")
    print(f"PILOT_3X60_ANALYSIS overall={overall} json={run_dir / 'pilot_3x60_result.json'}", flush=True)


if __name__ == "__main__":
    main()
