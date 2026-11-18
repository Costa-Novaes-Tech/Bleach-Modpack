import csv
import hashlib
import json
import math
import statistics
import sys
from collections import Counter, defaultdict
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
    with open(csv_path, "r", encoding="utf-8", errors="replace", newline="") as f:
        reader = csv.DictReader(f)
        total_rows = pid_mismatches = 0
        times_ms, presents_ms, gpu_ms, disp_ms = [], [], [], []
        modes, runtimes = Counter(), Counter()
        for row in reader:
            total_rows += 1
            try:
                if int(row["ProcessID"]) != expected_pid:
                    pid_mismatches += 1
            except Exception:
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
            modes[row.get("PresentMode", "UNKNOWN")] += 1
            runtimes[row.get("PresentRuntime", "UNKNOWN")] += 1

    dur_s = round((max(times_ms) - min(times_ms)) / 1000.0, 3) if len(times_ms) >= 2 else None
    sp, sg = sorted(presents_ms), sorted(gpu_ms)
    pres_mean = statistics.mean(presents_ms) if presents_ms else None
    return {
        "csv_sha256": sha256_file(csv_path),
        "total_rows": total_rows,
        "pid_mismatches": pid_mismatches,
        "duration_s": dur_s,
        "pres_valid_count": len(presents_ms),
        "pres_valid_pct": round(100.0 * len(presents_ms) / total_rows, 2) if total_rows else 0.0,
        "pres_mean_ms": round(pres_mean, 4) if pres_mean else None,
        "pres_p50_ms": round(percentile(sp, 50.0), 4) if sp else None,
        "pres_p95_ms": round(percentile(sp, 95.0), 4) if sp else None,
        "pres_p99_ms": round(percentile(sp, 99.0), 4) if sp else None,
        "pres_max_ms": round(max(sp), 4) if sp else None,
        "present_rate_hz": round(1000.0 / pres_mean, 2) if (pres_mean and pres_mean > 0) else None,
        "gpu_valid_count": len(gpu_ms),
        "gpu_valid_pct": round(100.0 * len(gpu_ms) / total_rows, 2) if total_rows else 0.0,
        "gpu_mean_ms": round(statistics.mean(gpu_ms), 4) if gpu_ms else None,
        "gpu_p50_ms": round(percentile(sg, 50.0), 4) if sg else None,
        "gpu_p95_ms": round(percentile(sg, 95.0), 4) if sg else None,
        "gpu_p99_ms": round(percentile(sg, 99.0), 4) if sg else None,
        "disp_valid_count": len(disp_ms),
        "disp_valid_pct": round(100.0 * len(disp_ms) / total_rows, 2) if total_rows else 0.0,
        "present_modes": dict(modes),
        "present_runtimes": dict(runtimes),
    }


def main():
    run_dir = Path(sys.argv[1])
    rows = []
    preflight = []

    for mf in sorted(run_dir.glob("profile_meta_*.json")):
        mdata = json.loads(mf.read_text(encoding="utf-8"))
        pid = mdata.get("pid")
        for cap in mdata.get("captures", []):
            csv_p = Path(cap["csv_path"])
            if not csv_p.exists():
                continue
            stats = analyze_csv(csv_p, pid)
            proc_s = cap.get("proc_samples", [])
            cpu_mean = round(statistics.mean([x["cpu_pct_total_cores"] for x in proc_s]), 2) if proc_s else None
            ws_mean = round(statistics.mean([x["ws_mib"] for x in proc_s]), 2) if proc_s else None
            row = {
                "tag": cap.get("tag") or "main",
                "round": cap.get("round"),
                "profile": cap["profile"],
                "scenario": cap["scenario"],
                "repetition": cap["repetition"],
                "pid": pid,
                "started_at": cap.get("started_at"),
                "finished_at": cap.get("finished_at"),
                "status": cap.get("status"),
                "proc_cpu_pct_12cores": cpu_mean,
                "proc_ws_mib": ws_mean,
                "screenshot": cap.get("screenshot"),
                "screenshot_sha256": cap.get("screenshot_sha256"),
                "csv_path": str(csv_p),
                **stats,
            }
            if row["tag"] == "preflight":
                preflight.append(row)
            else:
                rows.append(row)

    if rows:
        csv_out = run_dir / "METRICAS-G3-PRESENTMON.csv"
        with open(csv_out, "w", newline="", encoding="utf-8") as f:
            w = csv.DictWriter(f, fieldnames=list(rows[0].keys()))
            w.writeheader()
            w.writerows(rows)

    grp = defaultdict(list)
    by_scen_prof = {}
    for r in rows:
        grp[(r["profile"], r["scenario"])].append(r)

    summary_rows = []
    for (prof, scen), items in sorted(grp.items()):
        items_sorted = sorted(items, key=lambda x: (x["round"] or 0, x["repetition"] or 0))
        p50s = [x["pres_p50_ms"] for x in items_sorted if x["pres_p50_ms"] is not None]
        p95s = [x["pres_p95_ms"] for x in items_sorted if x["pres_p95_ms"] is not None]
        p99s = [x["pres_p99_ms"] for x in items_sorted if x["pres_p99_ms"] is not None]
        gp50 = [x["gpu_p50_ms"] for x in items_sorted if x["gpu_p50_ms"] is not None]
        gp95 = [x["gpu_p95_ms"] for x in items_sorted if x["gpu_p95_ms"] is not None]
        drift_r1_r3 = round(p50s[-1] - p50s[0], 4) if len(p50s) >= 2 else None
        entry = {
            "profile": prof,
            "scenario": scen,
            "reps": len(items_sorted),
            "pres_p50_by_round": p50s,
            "pres_p50_mean_ms": round(statistics.mean(p50s), 3) if p50s else None,
            "pres_p50_std_ms": round(statistics.stdev(p50s), 3) if len(p50s) > 1 else 0.0,
            "pres_p50_drift_r1_to_r3_ms": drift_r1_r3,
            "pres_p95_mean_ms": round(statistics.mean(p95s), 3) if p95s else None,
            "pres_p99_mean_ms": round(statistics.mean(p99s), 3) if p99s else None,
            "gpu_p50_mean_ms": round(statistics.mean(gp50), 3) if gp50 else None,
            "gpu_p95_mean_ms": round(statistics.mean(gp95), 3) if gp95 else None,
        }
        summary_rows.append(entry)
        by_scen_prof[(scen, prof)] = entry

    marginal_costs = []
    for scen in sorted({r["scenario"] for r in rows}):
        off = by_scen_prof.get((scen, "01_vanilla_oculus_off"))
        minp = by_scen_prof.get((scen, "03_g2_minimum"))
        lgt = by_scen_prof.get((scen, "04_g2_light"))
        oculus_delta = round(minp["pres_p50_mean_ms"] - off["pres_p50_mean_ms"], 3) if (off and minp) else None
        light_delta = round(lgt["pres_p50_mean_ms"] - minp["pres_p50_mean_ms"], 3) if (minp and lgt) else None
        marginal_costs.append({
            "scenario": scen,
            "delta_oculus_pipeline_p50_ms": oculus_delta,
            "delta_g2_light_over_minimum_p50_ms": light_delta,
            "note": "Comparar delta marginal contra desvio-padrao entre rodadas (pres_p50_std_ms) e deriva R1->R3.",
        })

    (run_dir / "g3_presentmon_summary.json").write_text(
        json.dumps({"preflight": preflight, "aggregated": summary_rows, "marginal_costs": marginal_costs, "raw_rows": rows}, indent=2, ensure_ascii=False),
        encoding="utf-8",
    )

    md = [
        f"# Bateria Completa G3 — PresentMon 2.6.0 (`{run_dir.name}`)",
        "",
        f"- **Combinações agregadas:** `{len(summary_rows)}` (`{len(rows)}` repetições principais de `60 s` em ordem balanceada `R1/R2/R3` + `{len(preflight)}` pré-voo de `10 s`).",
        "- **Cenário D (`D_combate_comum`):** `16` entidades `NoAI` + `6` fogueiras (`minecraft:campfire[lit=true]`) emitindo partículas contínuas durante toda a janela de `60 s`.",
        "- **Cenário E (Bankai Yamamoto):** `NÃO TESTADO` (requer modpack completo incompatível com o perfil isolado de shaders).",
        "- **Semântica:** `MsBetweenPresents` = intervalo entre chamadas `Present` (`Composed: Copy with GPU GDI` / `Other`); `MsGPUTime` = tempo de GPU reportado pelo PresentMon (não é frametime total); `present_rate_hz` (`1000/mean`) é taxa de `Present`s, **não** FPS exibido em tela. Não declaramos `CPU-bound`/`GPU-bound` sem telemetria adicional de clock/fila.",
        "",
        "## Tabela por Perfil e Cenário",
        "",
        "| Perfil | Cenário | Reps | `MsBetweenPresents` p50 ± DP (ms) | Deriva R1→R3 (ms) | p95 (ms) | p99 (ms) | `MsGPUTime` p50 (ms) | `MsGPUTime` p95 (ms) |",
        "| --- | --- | --- | --- | --- | --- | --- | --- | --- |",
    ]
    for s in summary_rows:
        md.append(
            f"| `{s['profile']}` | `{s['scenario']}` | {s['reps']} | `{s['pres_p50_mean_ms']} ± {s['pres_p50_std_ms']}` | "
            f"`{s['pres_p50_drift_r1_to_r3_ms']}` | `{s['pres_p95_mean_ms']}` | `{s['pres_p99_mean_ms']}` | `{s['gpu_p50_mean_ms']}` | `{s['gpu_p95_mean_ms']}` |"
        )
    md.extend(["", "## Custo Marginal e Limitações de Dispersão", ""])
    for m in marginal_costs:
        md.append(f"- `{m['scenario']}`: pipeline Oculus (`03_g2_minimum - 01_vanilla_oculus_off`) = `{m['delta_oculus_pipeline_p50_ms']} ms`; G2 LIGHT (`04_g2_light - 03_g2_minimum`) = `{m['delta_g2_light_over_minimum_p50_ms']} ms` (*{m['note']}*).")
    (run_dir / "RELATORIO-G3-PRESENTMON.md").write_text("\n".join(md) + "\n", encoding="utf-8")
    print(f"G3_FULL_ANALYSIS_DONE rows={len(rows)} summary={len(summary_rows)}", flush=True)


if __name__ == "__main__":
    main()
