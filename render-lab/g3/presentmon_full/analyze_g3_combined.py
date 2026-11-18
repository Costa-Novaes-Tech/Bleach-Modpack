import argparse
import csv
import hashlib
import json
import math
import statistics
from collections import Counter, defaultdict
from pathlib import Path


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


def analyze_csv(csv_path: Path, expected_pid: int | None) -> dict:
    with open(csv_path, "r", encoding="utf-8", errors="replace", newline="") as f:
        reader = csv.DictReader(f)
        total_rows = pid_mismatches = 0
        observed_pids = Counter()
        times_ms, presents_ms, gpu_ms, disp_ms = [], [], [], []
        modes, runtimes = Counter(), Counter()
        for row in reader:
            total_rows += 1
            try:
                pid_val = int(row["ProcessID"])
                observed_pids[pid_val] += 1
                if expected_pid is not None and pid_val != expected_pid:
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
        "observed_pids": dict(observed_pids),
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


def load_session(run_dir: Path, session_label: str) -> tuple[list[dict], list[dict], list[dict], dict]:
    main_rows: list[dict] = []
    preflight_rows: list[dict] = []
    invalid_rows: list[dict] = []
    valid_csv_paths: set[Path] = set()

    orch_path = run_dir / "suite_orchestrator_result.json"
    orch_meta = json.loads(orch_path.read_text(encoding="utf-8-sig")) if orch_path.exists() else {}

    for mf in sorted(run_dir.glob("profile_meta_*.json")):
        mdata = json.loads(mf.read_text(encoding="utf-8-sig"))
        pid = mdata.get("pid")
        for cap in mdata.get("captures", []):
            csv_p = Path(cap["csv_path"])
            if not csv_p.exists():
                invalid_rows.append({
                    "session_label": session_label,
                    "session_id": run_dir.name,
                    "csv_path": str(csv_p),
                    "reason": "CSV_MISSING",
                })
                continue

            stats = analyze_csv(csv_p, pid)
            timed_s = float(cap.get("timed_s") or 60)
            dur = stats["duration_s"]
            is_valid = (
                cap.get("status") == "SUCCESS"
                and stats["pid_mismatches"] == 0
                and len(stats["observed_pids"]) == 1
                and dur is not None
                and (timed_s - 5.0 <= dur <= timed_s + 5.0)
                and stats["pres_valid_pct"] >= 95.0
            )
            proc_s = cap.get("proc_samples", [])
            cpu_mean = round(statistics.mean([x["cpu_pct_total_cores"] for x in proc_s]), 2) if proc_s else None
            ws_mean = round(statistics.mean([x["ws_mib"] for x in proc_s]), 2) if proc_s else None
            row = {
                "session_label": session_label,
                "session_id": run_dir.name,
                "tag": cap.get("tag") or "main",
                "round": cap.get("round"),
                "execution_order": 0,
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
            if not is_valid:
                invalid_rows.append({**row, "invalidation_reason": f"FAILED_VALIDATION (status={cap.get('status')}, dur={dur}s, pid_mismatches={stats['pid_mismatches']})"})
                continue

            valid_csv_paths.add(csv_p.resolve())
            if row["tag"] == "preflight":
                preflight_rows.append(row)
            else:
                main_rows.append(row)

    # Detect orphaned/partial CSVs in raw/ that were not promoted into profile_meta captures (e.g. suspended capture)
    raw_dir = run_dir / "raw"
    if raw_dir.exists():
        for csv_p in sorted(raw_dir.glob("*.csv")):
            if csv_p.resolve() not in valid_csv_paths:
                stats = analyze_csv(csv_p, None)
                invalid_rows.append({
                    "session_label": session_label,
                    "session_id": run_dir.name,
                    "csv_name": csv_p.name,
                    "csv_path": str(csv_p),
                    "duration_s": stats["duration_s"],
                    "total_rows": stats["total_rows"],
                    "observed_pids": stats["observed_pids"],
                    "pres_p50_ms": stats["pres_p50_ms"],
                    "gpu_p50_ms": stats["gpu_p50_ms"],
                    "csv_sha256": stats["csv_sha256"],
                    "invalidation_reason": "ORPHAN_OR_PARTIAL_CSV_NOT_VALIDATED_AS_COMPLETE_CAPTURE",
                })

    main_rows.sort(key=lambda r: (r["started_at"] or "", r["round"] or 0, r["profile"], r["scenario"]))
    for idx, r in enumerate(main_rows, start=1):
        r["execution_order"] = idx

    preflight_rows.sort(key=lambda r: r["started_at"] or "")
    session_info = {
        "session_label": session_label,
        "session_id": run_dir.name,
        "run_dir": str(run_dir),
        "suite_status": orch_meta.get("suite_status"),
        "suite_error": orch_meta.get("suite_error"),
        "session_role": orch_meta.get("session_role"),
        "orchestrator_is_elevated": orch_meta.get("orchestrator_is_elevated"),
        "mc_launched_without_elevation": orch_meta.get("mc_launched_without_elevation"),
        "helper_closed_cleanly": orch_meta.get("helper_closed_cleanly"),
        "valid_main_captures": len(main_rows),
        "valid_preflight_captures": len(preflight_rows),
        "invalid_partial_captures": len(invalid_rows),
        "first_main_started_at": main_rows[0]["started_at"] if main_rows else None,
        "last_main_finished_at": main_rows[-1]["finished_at"] if main_rows else None,
        "finished_at": orch_meta.get("finished_at"),
    }
    return main_rows, preflight_rows, invalid_rows, session_info


def compute_delta(by_key: dict, scen: str, round_filter: int | None, p_high: str, p_low: str) -> float | None:
    def get_val(prof: str) -> float | None:
        if round_filter is None:
            vals = [v["pres_p50_ms"] for (sc, pr, rd), v in by_key.items() if sc == scen and pr == prof and v["pres_p50_ms"] is not None]
            return statistics.mean(vals) if vals else None
        rec = by_key.get((scen, prof, round_filter))
        return rec["pres_p50_ms"] if rec else None

    vh = get_val(p_high)
    vl = get_val(p_low)
    if vh is None or vl is None:
        return None
    return round(vh - vl, 4)


def main():
    ap = argparse.ArgumentParser(description="Analise combinada G3 multi-sessao (S1 R1 + S2 R2/R3) preservando separacao de sessoes.")
    ap.add_argument("--session1", required=True, help="Diretorio da Sessao 1 interrompida (ex.: g3_full_20261117_205330)")
    ap.add_argument("--session2", required=True, help="Diretorio da Sessao 2 retomada (ex.: g3_resume_...)")
    ap.add_argument("--out-dir", default="", help="Diretorio de saida (padrao: --session2, preservando --session1 intacto)")
    args = ap.parse_args()

    s1_dir = Path(args.session1)
    s2_dir = Path(args.session2)
    out_dir = Path(args.out_dir) if args.out_dir else s2_dir
    out_dir.mkdir(parents=True, exist_ok=True)

    s1_main, s1_pre, s1_inv, s1_info = load_session(s1_dir, "S1")
    s2_main, s2_pre, s2_inv, s2_info = load_session(s2_dir, "S2")

    all_main = s1_main + s2_main
    all_pre = s1_pre + s2_pre
    all_inv = s1_inv + s2_inv

    if all_main:
        csv_fields = [k for k in all_main[0].keys() if k != "observed_pids"]
        csv_out = out_dir / "METRICAS-G3-COMBINED.csv"
        with open(csv_out, "w", newline="", encoding="utf-8") as f:
            w = csv.DictWriter(f, fieldnames=csv_fields, extrasaction="ignore")
            w.writeheader()
            w.writerows(all_main)

    grp = defaultdict(list)
    by_scen_prof_round = {}
    for r in all_main:
        grp[(r["profile"], r["scenario"])].append(r)
        if r["round"] is not None:
            by_scen_prof_round[(r["scenario"], r["profile"], int(r["round"]))] = r

    summary_rows = []
    shift_flags = []
    for (prof, scen), items in sorted(grp.items()):
        items_sorted = sorted(items, key=lambda x: (x["round"] or 0, x["repetition"] or 0))
        s1_items = [x for x in items_sorted if x["session_label"] == "S1"]
        s2_items = [x for x in items_sorted if x["session_label"] == "S2"]

        p50_all = [x["pres_p50_ms"] for x in items_sorted if x["pres_p50_ms"] is not None]
        p95_all = [x["pres_p95_ms"] for x in items_sorted if x["pres_p95_ms"] is not None]
        p99_all = [x["pres_p99_ms"] for x in items_sorted if x["pres_p99_ms"] is not None]
        gp50_all = [x["gpu_p50_ms"] for x in items_sorted if x["gpu_p50_ms"] is not None]
        gp95_all = [x["gpu_p95_ms"] for x in items_sorted if x["gpu_p95_ms"] is not None]

        s1_p50 = s1_items[0]["pres_p50_ms"] if s1_items else None
        s2_p50s = [x["pres_p50_ms"] for x in s2_items if x["pres_p50_ms"] is not None]
        s2_p50_mean = round(statistics.mean(s2_p50s), 4) if s2_p50s else None
        s2_r2_to_r3_drift = round(s2_p50s[-1] - s2_p50s[0], 4) if len(s2_p50s) >= 2 else None
        s2_vs_s1_shift = round(s2_p50_mean - s1_p50, 4) if (s1_p50 is not None and s2_p50_mean is not None) else None

        rel_shift_pct = round(100.0 * abs(s2_vs_s1_shift) / s1_p50, 2) if (s2_vs_s1_shift is not None and s1_p50 and s1_p50 > 0) else None
        shift_flag = (
            s2_vs_s1_shift is not None
            and (abs(s2_vs_s1_shift) >= 0.25 and (rel_shift_pct is not None and rel_shift_pct >= 5.0))
        )
        if shift_flag:
            shift_flags.append({
                "profile": prof,
                "scenario": scen,
                "s1_p50_ms": s1_p50,
                "s2_p50_mean_ms": s2_p50_mean,
                "s2_vs_s1_shift_ms": s2_vs_s1_shift,
                "rel_shift_pct": rel_shift_pct,
            })

        summary_rows.append({
            "profile": prof,
            "scenario": scen,
            "reps_total": len(items_sorted),
            "sessions_present": sorted({x["session_label"] for x in items_sorted}),
            "s1_r1_p50_ms": s1_p50,
            "s2_r2_r3_p50s_ms": s2_p50s,
            "s2_p50_mean_ms": s2_p50_mean,
            "s2_r2_to_r3_drift_ms": s2_r2_to_r3_drift,
            "s2_vs_s1_shift_ms": s2_vs_s1_shift,
            "s2_vs_s1_rel_shift_pct": rel_shift_pct,
            "inter_session_shift_flag": shift_flag,
            "combined_p50_mean_ms": round(statistics.mean(p50_all), 3) if p50_all else None,
            "combined_p50_std_ms": round(statistics.stdev(p50_all), 3) if len(p50_all) > 1 else 0.0,
            "combined_p95_mean_ms": round(statistics.mean(p95_all), 3) if p95_all else None,
            "combined_p99_mean_ms": round(statistics.mean(p99_all), 3) if p99_all else None,
            "combined_gpu_p50_mean_ms": round(statistics.mean(gp50_all), 3) if gp50_all else None,
            "combined_gpu_p95_mean_ms": round(statistics.mean(gp95_all), 3) if gp95_all else None,
        })

    # Intra-session marginal cost checks (keep S1 R1 separate from S2 R2 and S2 R3!)
    marginal_comparisons = []
    scenarios = sorted({r["scenario"] for r in all_main})
    pairs = [
        ("oculus_pipeline", "03_g2_minimum", "01_vanilla_oculus_off"),
        ("g2_light_over_min", "04_g2_light", "03_g2_minimum"),
        ("potato_over_g2_light", "02_complementary_potato", "04_g2_light"),
    ]
    for scen in scenarios:
        for label, p_hi, p_lo in pairs:
            d_r1 = compute_delta(by_scen_prof_round, scen, 1, p_hi, p_lo)
            d_r2 = compute_delta(by_scen_prof_round, scen, 2, p_hi, p_lo)
            d_r3 = compute_delta(by_scen_prof_round, scen, 3, p_hi, p_lo)
            s2_deltas = [x for x in (d_r2, d_r3) if x is not None]
            d_s2_mean = round(statistics.mean(s2_deltas), 4) if s2_deltas else None
            signs = {("+" if d > 0 else ("-" if d < 0 else "0")) for d in (d_r1, d_r2, d_r3) if d is not None and abs(d) > 0.05}
            needs_repeat = len(signs) > 1
            marginal_comparisons.append({
                "scenario": scen,
                "comparison": f"{p_hi} - {p_lo}",
                "metric_tag": label,
                "s1_r1_delta_ms": d_r1,
                "s2_r2_delta_ms": d_r2,
                "s2_r3_delta_ms": d_r3,
                "s2_mean_delta_ms": d_s2_mean,
                "sign_conflict_gt_0_05ms": needs_repeat,
            })

    reliability = {
        "has_session_break": True,
        "inter_session_shift_flags": shift_flags,
        "sign_conflicts": [m for m in marginal_comparisons if m["sign_conflict_gt_0_05ms"]],
        "recommendation": (
            "REPETICAO_PAREADA_RECOMENDADA: detectar mudanca de baseline entre S1 e S2 ou inversao de sinal >0.05 ms nas comparacoes sinalizadas; executar bateria continua unica para o par/perfil afetado."
            if (shift_flags or any(m["sign_conflict_gt_0_05ms"] for m in marginal_comparisons))
            else "COMPARACAO_INTRA_SESSAO_CONSISTENTE: R2 e R3 ocorreram integralmente na Sessao 2 e nao houve conflito de sinal >0.05 ms nem deslocamento S1->S2 >=0.25 ms & >=5%."
        ),
    }

    summary_payload = {
        "methodology_notice": "Sessao 1 (R1) e Sessao 2 (R2/R3) ocorreram em sessoes distintas apos suspensao do SO. Nao tratar R1->R2->R3 como serie continua.",
        "sessions": [s1_info, s2_info],
        "preflight_s1": s1_pre,
        "preflight_s2": s2_pre,
        "invalid_or_partial_captures": all_inv,
        "by_profile_scenario": summary_rows,
        "paired_marginal_costs": marginal_comparisons,
        "reliability_assessment": reliability,
    }
    (out_dir / "g3_combined_summary.json").write_text(
        json.dumps(summary_payload, indent=2, ensure_ascii=False),
        encoding="utf-8",
    )

    md = [
        f"# Relatório Combinado G3 Multi-Sessão — `{s1_dir.name}` (R1) + `{s2_dir.name}` (R2/R3)",
        "",
        "> **Aviso metodológico obrigatório:** Esta análise combina duas sessões separadas por uma **suspensão do sistema operacional** em `2026-11-17T21:22:48` → `21:55:42-03:00`. `R1` pertence exclusivamente à **Sessão 1**; `R2` e `R3` pertencem à **Sessão 2** (após reaquecimento e novo pré-voo). **As três rodadas não são apresentadas como uma execução contínua.**",
        "",
        "## 1. Origem por Sessão e Integridade",
        "",
        f"- **Sessão 1 (`S1` — `{s1_dir.name}`):** `{s1_info['valid_main_captures']}` capturas principais válidas (`R1`), `{s1_info['valid_preflight_captures']}` pré-voos (`10 s`), `{s1_info['invalid_partial_captures']}` captura parcial invalidada. Status original: `{s1_info['suite_status']}`.",
        f"- **Sessão 2 (`S2` — `{s2_dir.name}`):** `{s2_info['valid_main_captures']}` capturas principais válidas (`R2/R3`), `{s2_info['valid_preflight_captures']}` pré-voos (`10 s`), `{s2_info['invalid_partial_captures']}` inválidas. Status: `{s2_info['suite_status']}`.",
        "- **Cenário D (`D_combate_comum`):** `16` entidades `NoAI` + `6` fogueiras (`minecraft:campfire[lit=true]`) contínuas durante toda a janela de `60 s`.",
        "- **Cenário E (Bankai Yamamoto):** `NÃO TESTADO` (requer modpack completo incompatível com o perfil isolado de shaders).",
        "- **Semântica:** `MsBetweenPresents` = intervalo entre chamadas `Present` (`Composed: Copy with GPU GDI` / `Other`); `MsGPUTime` = tempo de GPU reportado pelo PresentMon; `present_rate_hz` (`1000/mean`) é taxa de `Present`s, **não** FPS exibido; sem afirmação de `CPU-bound`/`GPU-bound` sem telemetria adicional; `ticktime` nunca é tratado como frametime.",
        "",
        "## 2. Capturas Inválidas / Parciais (Excluídas das Métricas)",
        "",
    ]
    if all_inv:
        md.extend([
            "| Sessão | Arquivo | Linhas | Duração (s) | Motivo | SHA-256 |",
            "| --- | --- | --- | --- | --- | --- |",
        ])
        for inv in all_inv:
            fn = inv.get("csv_name") or Path(inv["csv_path"]).name
            md.append(f"| `{inv['session_label']}` | `{fn}` | `{inv.get('total_rows')}` | `{inv.get('duration_s')}` | `{inv.get('invalidation_reason')}` | `{inv.get('csv_sha256')}` |")
    else:
        md.append("- Nenhuma captura inválida detectada.")

    md.extend([
        "",
        "## 3. Métricas por Perfil e Cenário (Separação S1 [R1] vs S2 [R2, R3])",
        "",
        "| Perfil | Cenário | Reps (Sessões) | S1 R1 p50 (ms) | S2 R2 / R3 p50 (ms) | Média S2 p50 (ms) | Desvio S2−S1 (ms) | Deriva S2 R2→R3 (ms) | Combinado p95 / p99 (ms) | `MsGPUTime` p50 (ms) |",
        "| --- | --- | --- | --- | --- | --- | --- | --- | --- | --- |",
    ])
    for s in summary_rows:
        s2_str = ", ".join(f"{x:.4f}" for x in s["s2_r2_r3_p50s_ms"]) if s["s2_r2_r3_p50s_ms"] else "—"
        md.append(
            f"| `{s['profile']}` | `{s['scenario']}` | {s['reps_total']} (`{'+'.join(s['sessions_present'])}`) | "
            f"`{s['s1_r1_p50_ms']}` | `{s2_str}` | `{s['s2_p50_mean_ms']}` | `{s['s2_vs_s1_shift_ms']}` | `{s['s2_r2_to_r3_drift_ms']}` | "
            f"`{s['combined_p95_mean_ms']} / {s['combined_p99_mean_ms']}` | `{s['combined_gpu_p50_mean_ms']}` |"
        )

    md.extend([
        "",
        "## 4. Comparações Pareadas Intra-Sessão (Custo Marginal em `MsBetweenPresents` p50)",
        "",
        "| Cenário | Comparação | S1 R1 (ms) | S2 R2 (ms) | S2 R3 (ms) | Média S2 (ms) | Conflito > 0.05 ms? |",
        "| --- | --- | --- | --- | --- | --- | --- |",
    ])
    for m in marginal_comparisons:
        md.append(
            f"| `{m['scenario']}` | `{m['comparison']}` | `{m['s1_r1_delta_ms']}` | `{m['s2_r2_delta_ms']}` | `{m['s2_r3_delta_ms']}` | `{m['s2_mean_delta_ms']}` | `{'SIM' if m['sign_conflict_gt_0_05ms'] else 'NAO'}` |"
        )

    md.extend([
        "",
        "## 5. Avaliação de Confiabilidade entre Sessões e Necessidade de Repetição",
        "",
        f"- **Veredito automático:** `{reliability['recommendation']}`",
        f"- **Deslocamentos S1→S2 sinalizados (`|Δ| >= 0.25 ms` e `>= 5%`):** `{len(shift_flags)}` combinações.",
        f"- **Conflitos de sinal entre rodadas (`> 0.05 ms`):** `{len(reliability['sign_conflicts'])}` comparações.",
    ])
    for sf in shift_flags:
        md.append(f"  - `{sf['profile']} / {sf['scenario']}`: S1=`{sf['s1_p50_ms']} ms` vs S2=`{sf['s2_p50_mean_ms']} ms` (`{sf['s2_vs_s1_shift_ms']} ms`, `{sf['rel_shift_pct']}%`).")

    (out_dir / "RELATORIO-G3-COMBINADO.md").write_text("\n".join(md) + "\n", encoding="utf-8")
    print(f"G3_COMBINED_ANALYSIS_DONE main={len(all_main)} s1={len(s1_main)} s2={len(s2_main)} invalid={len(all_inv)}", flush=True)


if __name__ == "__main__":
    main()
