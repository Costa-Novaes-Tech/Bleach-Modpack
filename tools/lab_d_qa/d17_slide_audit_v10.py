"""
D17 Gate Visual 1 Audit — Foot-Slide Methodology, Sanity Suite & Reclassification (Read-Only on v10 Assets).
Does NOT modify any .bbmodel, .animation.json, .export.geo.json, rig, or gameplay file.
Writes audit artifacts strictly under `Docs/poderes/qa/antigravity/d/rodada-20261119-revisao-v10-gate1/`.
"""

from __future__ import annotations

import copy
import json
import math
import sys
from pathlib import Path
from typing import Any

import numpy as np

sys.path.insert(0, str(Path(__file__).resolve().parent))

from d9_rig_and_weapons import (
    SOLE_LOCAL_OFFSETS_L,
    SOLE_LOCAL_OFFSETS_R,
    compute_sole_contact_y,
    fk_solve,
    sha256_file,
)
from d10_motion_v4 import solve_leg_pose_to_foot_world
from d10_qa_v4 import sample_anim_pose_full
from d12_qa_spear_v6 import evaluate_spear_clip_v6

REPO_ROOT = Path(__file__).resolve().parents[2]
REV_DIR = REPO_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261119-revisao-v10-gate1"
REV_TELEM_DIR = REV_DIR / "telemetria"

V9_ANIM_PATH = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261117_spear_v9/ag_d_v9_spear.animation.json"
V10_ANIM_PATH = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261119_spear_v10/ag_d_v10_spear.animation.json"
V10_BB_PATH = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261119_spear_v10/ag_d_v10_spear.bbmodel"
V10_GEO_PATH = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261119_spear_v10/ag_d_v10_spear.export.geo.json"

BB_PER_BLOCK = 16.0
DT_SAMPLE = 0.05
SOLE_CONTACT_THRESH_BB = 0.15
SLIDE_LIMIT_BLK = 0.05


def _sole_contact_details(r: dict[str, list[float]], p: dict[str, list[float]]) -> dict[str, Any]:
    """Compute ankle pivot world pos, minimum sole Y, and world XZ of lowest sole point (toe/heel/ball)."""
    fk = fk_solve(r, p)
    pr, Rr = fk["foot_right"]
    pl, Rl = fk["foot_left"]

    pts_r = [pr + Rr @ off for off in SOLE_LOCAL_OFFSETS_R]
    pts_l = [pl + Rl @ off for off in SOLE_LOCAL_OFFSETS_L]
    idx_r = int(np.argmin([pt[1] for pt in pts_r]))
    idx_l = int(np.argmin([pt[1] for pt in pts_l]))
    ball_off = np.array([0.0, -1.5, -1.2])

    yr = float(pts_r[idx_r][1])
    yl = float(pts_l[idx_l][1])
    return {
        "yr_bb": yr,
        "yl_bb": yl,
        "ankle_r_world": pr,
        "ankle_l_world": pl,
        "ball_r_world": pr + Rr @ ball_off,
        "ball_l_world": pl + Rl @ ball_off,
        "lowest_sole_r_world": pts_r[idx_r],
        "lowest_sole_l_world": pts_l[idx_l],
        "contact_r": bool(yr <= SOLE_CONTACT_THRESH_BB),
        "contact_l": bool(yl <= SOLE_CONTACT_THRESH_BB),
    }


def _sample_clip_contact_rows(anim_obj: dict[str, Any], name: str) -> list[dict[str, Any]]:
    dur = float(anim_obj["animation_length"])
    n_steps = max(2, int(round(dur / DT_SAMPLE)) + 1)
    rows = []
    for i in range(n_steps):
        t = round(min(dur, i * DT_SAMPLE), 4)
        r, p, _ = sample_anim_pose_full(anim_obj, t)
        det = _sole_contact_details(r, p)
        det["tick"] = i
        det["t"] = t
        det["hips_yaw"] = round(float(r["hips"][1]), 3)
        det["foot_r_rx"] = round(float(r.get("foot_right", [0.0, 0.0, 0.0])[0]), 3)
        det["foot_l_rx"] = round(float(r.get("foot_left", [0.0, 0.0, 0.0])[0]), 3)
        rows.append(det)
    return rows


def evaluate_stationary_slide(rows: list[dict[str, Any]], use_ball: bool = False) -> dict[str, Any]:
    """
    Stationary-world-frame foot slide metric:
    Measures horizontal displacement XZ (blocks = BB / 16) between consecutive 0.05s ticks
    ONLY when the SAME foot stays in continuous ground contact (sole_y <= 0.15 BB at k-1 and k).
    """
    key_r = "ball_r_world" if use_ball else "ankle_r_world"
    key_l = "ball_l_world" if use_ball else "ankle_l_world"

    events = []
    for k in range(1, len(rows)):
        pr, cr = rows[k - 1], rows[k]
        if pr["contact_r"] and cr["contact_r"]:
            d = cr[key_r] - pr[key_r]
            d_blk = math.hypot(float(d[0]), float(d[2])) / BB_PER_BLOCK
            events.append({
                "foot": "right",
                "tick_prev": pr["tick"],
                "tick_curr": cr["tick"],
                "t_prev": pr["t"],
                "t_curr": cr["t"],
                "dxz_blk": round(d_blk, 4),
                "yr_prev_bb": round(pr["yr_bb"], 3),
                "yr_curr_bb": round(cr["yr_bb"], 3),
            })
        if pr["contact_l"] and cr["contact_l"]:
            d = cr[key_l] - pr[key_l]
            d_blk = math.hypot(float(d[0]), float(d[2])) / BB_PER_BLOCK
            events.append({
                "foot": "left",
                "tick_prev": pr["tick"],
                "tick_curr": cr["tick"],
                "t_prev": pr["t"],
                "t_curr": cr["t"],
                "dxz_blk": round(d_blk, 4),
                "yl_prev_bb": round(pr["yl_bb"], 3),
                "yl_curr_bb": round(cr["yl_bb"], 3),
            })

    max_slide = max((e["dxz_blk"] for e in events), default=0.0)
    worst = max(events, key=lambda e: e["dxz_blk"]) if events else None
    flagged = [e for e in events if e["dxz_blk"] >= SLIDE_LIMIT_BLK]
    return {
        "grounded_pair_count": len(events),
        "max_slide_blk": round(max_slide, 4),
        "worst_event": worst,
        "flagged_ge_0_05_count": len(flagged),
        "flagged_events": flagged,
    }


def _find_chunks(rows: list[dict[str, Any]], contact_key: str) -> list[list[dict[str, Any]]]:
    chunks: list[list[dict[str, Any]]] = []
    cur: list[dict[str, Any]] = []
    for row in rows:
        if row[contact_key]:
            cur.append(row)
        else:
            if len(cur) >= 2:
                chunks.append(cur)
            cur = []
    if len(cur) >= 2:
        chunks.append(cur)
    return chunks


def evaluate_translating_run_slide(rows: list[dict[str, Any]], use_ball: bool = False) -> dict[str, Any]:
    """
    World-root-compensated foot slide metric for translating locomotion (`run_loop` / cruise segment):
    1. Identifies continuous ground-contact chunks (sole_y <= 0.15 BB across >= 2 consecutive ticks).
    2. Estimates a single root stance velocity `v_stance` (BB/s along Z) across stance chunks of the cycle
       (so world motion v_world = -v_stance is discounted ONCE, never double-counted).
    3. Reconstructs world foot position `world_xz(t) = foot_xz(t) - [0, v_stance * (t - t_chunk_0)]`
       and measures both max tick-step world residual and max chunk-mean deviation in blocks.
    """
    pos_keys = (("ball_r_world", "contact_r", "right"), ("ball_l_world", "contact_l", "left")) if use_ball else (("ankle_r_world", "contact_r", "right"), ("ankle_l_world", "contact_l", "left"))

    all_chunks: list[tuple[str, list[dict[str, Any]]]] = []
    slopes_bb_s: list[float] = []
    for pk, ck, side in pos_keys:
        for ch in _find_chunks(rows, ck):
            dt_c = ch[-1]["t"] - ch[0]["t"]
            if dt_c > 0.04:
                slopes_bb_s.append((float(ch[-1][pk][2]) - float(ch[0][pk][2])) / dt_c)
                all_chunks.append((side, pk, ch))  # type: ignore[arg-type]

    if not slopes_bb_s:
        return {"stance_speed_bps": 0.0, "max_tick_step_world_blk": 0.0, "max_chunk_dev_blk": 0.0, "chunks": []}

    v_stance_bb_s = float(np.mean(slopes_bb_s))
    max_step_blk = 0.0
    max_dev_blk = 0.0
    chunk_summaries = []

    for side, pk, ch in all_chunks:  # type: ignore[misc]
        t0 = ch[0]["t"]
        world_pts = [np.array([float(r[pk][0]), float(r[pk][2]) - v_stance_bb_s * (r["t"] - t0)]) for r in ch]
        mean_w = np.mean(world_pts, axis=0)
        dev_blk = max(float(np.linalg.norm(w - mean_w)) for w in world_pts) / BB_PER_BLOCK
        step_blk = max(
            (float(np.linalg.norm(world_pts[k] - world_pts[k - 1])) / BB_PER_BLOCK for k in range(1, len(world_pts))),
            default=0.0,
        )
        max_dev_blk = max(max_dev_blk, dev_blk)
        max_step_blk = max(max_step_blk, step_blk)
        chunk_summaries.append({
            "foot": side,
            "ticks": [r["tick"] for r in ch],
            "t_span": [ch[0]["t"], ch[-1]["t"]],
            "max_step_world_blk": round(step_blk, 4),
            "max_chunk_dev_blk": round(dev_blk, 4),
        })

    return {
        "stance_speed_bps": round(abs(v_stance_bb_s) / BB_PER_BLOCK, 4),
        "v_stance_bb_s": round(v_stance_bb_s, 3),
        "max_tick_step_world_blk": round(max_step_blk, 4),
        "max_chunk_dev_blk": round(max_dev_blk, 4),
        "chunks": chunk_summaries,
    }


def evaluate_run_chain_piecewise(rows: list[dict[str, Any]], use_ball: bool = False) -> dict[str, Any]:
    """
    Piecewise evaluation of `spear_run_chain_preview` (`0.00..1.60 s`):
    - Segment 1 (`0.00..0.30 s`, ticks 0..6): `run_start` -> stationary frame
    - Segment 2 (`0.30..1.20 s`, ticks 6..24): `run_loop` 1.5x -> world-translating frame
    - Segment 3 (`1.20..1.60 s`, ticks 24..32): `run_stop` -> stationary frame
    """
    seg1 = [r for r in rows if r["t"] <= 0.30 + 1e-6]
    seg2 = [r for r in rows if 0.30 - 1e-6 <= r["t"] <= 1.20 + 1e-6]
    seg3 = [r for r in rows if r["t"] >= 1.20 - 1e-6]

    r1 = evaluate_stationary_slide(seg1, use_ball=use_ball)
    r2 = evaluate_translating_run_slide(seg2, use_ball=use_ball)
    r3 = evaluate_stationary_slide(seg3, use_ball=use_ball)

    overall_max = max(r1["max_slide_blk"], r2["max_tick_step_world_blk"], r2["max_chunk_dev_blk"], r3["max_slide_blk"])
    return {
        "segment_1_run_start_stationary": r1,
        "segment_2_run_loop_translating": r2,
        "segment_3_run_stop_stationary": r3,
        "piecewise_max_slide_blk": round(overall_max, 4),
    }


def run_sanity_tests() -> dict[str, Any]:
    """
    Four mandatory sanity tests requested in Section 3.5:
    1) Planted foot without horizontal motion -> ~0.0000 blk
    2) Translating cruise run with planted world-space stance (0 real slip) -> ~0.0000 blk
    3) Swing foot off ground (large arc, y_sole > 0.15 BB) -> 0 grounded pairs, not flagged
    4) Negative synthetic slip control (+0.12 blk/tick while grounded) -> catches 0.1200 blk FAIL
    """
    # Helper synthetic pose with planted foot at target world XZ
    def _pose_at(rx_tgt: np.ndarray, lx_tgt: np.ndarray) -> tuple[dict[str, list[float]], dict[str, list[float]]]:
        r = {
            "hips": [0.0, 0.0, 0.0],
            "leg_upper_right": [0.0, 0.0, 0.0], "leg_lower_right": [0.0, 0.0, 0.0], "foot_right": [0.0, 0.0, 0.0],
            "leg_upper_left": [0.0, 0.0, 0.0], "leg_lower_left": [0.0, 0.0, 0.0], "foot_left": [0.0, 0.0, 0.0],
        }
        p = {"hips": [0.0, 0.0, 0.0]}
        fk = fk_solve(r, p)
        lu_r, ll_r, ft_r = solve_leg_pose_to_foot_world(fk["leg_upper_right"][0], rx_tgt, (0.0, 0.0, 0.0))
        lu_l, ll_l, ft_l = solve_leg_pose_to_foot_world(fk["leg_upper_left"][0], lx_tgt, (0.0, 0.0, 0.0))
        r["leg_upper_right"], r["leg_lower_right"], r["foot_right"] = lu_r, ll_r, ft_r
        r["leg_upper_left"], r["leg_lower_left"], r["foot_left"] = lu_l, ll_l, ft_l
        return r, p

    # Test 1: Planted stationary foot across 5 ticks
    rows1 = []
    r_stat, p_stat = _pose_at(np.array([2.0, 1.5, -1.0]), np.array([-2.0, 1.5, 1.0]))
    for i in range(5):
        det = _sole_contact_details(r_stat, p_stat)
        det["tick"], det["t"] = i, round(i * 0.05, 4)
        rows1.append(det)
    res1 = evaluate_stationary_slide(rows1)

    # Test 2: Translating run stance moving backward smoothly at +36 BB/s (2.25 blk/s) while sole grounded
    rows2 = []
    for i in range(4):
        t = round(i * 0.05, 4)
        z_r = -2.5 + 36.0 * t
        rr, pp = _pose_at(np.array([2.0, 1.5, z_r]), np.array([-2.0, 4.5, 0.0]))
        det = _sole_contact_details(rr, pp)
        det["tick"], det["t"] = i, t
        rows2.append(det)
    res2 = evaluate_translating_run_slide(rows2)

    # Test 3: Swing leg moving horizontally off ground (right planted, left airborne y_sole > 1.5 BB moving Z = +4 -> -4)
    rows3 = []
    for i in range(5):
        t = round(i * 0.05, 4)
        z_l = 3.0 - 1.5 * i
        rr, pp = _pose_at(np.array([2.0, 1.5, 0.0]), np.array([-2.0, 3.8, z_l]))
        det = _sole_contact_details(rr, pp)
        det["tick"], det["t"] = i, t
        rows3.append(det)
    res3 = evaluate_stationary_slide(rows3)

    # Test 4: Negative control — right foot grounded (`y_sole == 0.0`) sliding +1.92 BB (+0.12 blk) per tick
    rows4 = []
    for i in range(5):
        t = round(i * 0.05, 4)
        rr, pp = _pose_at(np.array([2.0, 1.5, -3.5 + 1.92 * i]), np.array([-2.0, 4.5, 0.0]))
        yr0, _ = compute_sole_contact_y(rr, pp)
        pp["hips"][1] -= yr0
        rr, _ = _pose_at(np.array([2.0, 1.5 + yr0, -3.5 + 1.92 * i]), np.array([-2.0, 4.5, 0.0]))
        # Keep right foot level (`foot_rx = -(hip_rx + knee_rx)`) & clamp hips Y to keep sole flat on y=0.0
        rr["hips"] = [0.0, 0.0, 0.0]
        rr["foot_right"] = [round(-(rr["leg_upper_right"][0] + rr["leg_lower_right"][0]), 3), 0.0, 0.0]
        yr1, _ = compute_sole_contact_y(rr, pp)
        pp["hips"][1] -= yr1
        det = _sole_contact_details(rr, pp)
        det["tick"], det["t"] = i, t
        rows4.append(det)
    res4 = evaluate_stationary_slide(rows4)

    return {
        "test_1_planted_stationary": {
            "expected": "max_slide_blk <= 0.005 (PASS)",
            "observed_max_slide_blk": res1["max_slide_blk"],
            "grounded_pairs": res1["grounded_pair_count"],
            "pass": res1["max_slide_blk"] <= 0.005,
        },
        "test_2_translating_run_zero_world_slip": {
            "expected": "max_tick_step_world_blk <= 0.005 @ 2.250 blk/s (PASS)",
            "observed_max_step_blk": res2["max_tick_step_world_blk"],
            "observed_chunk_dev_blk": res2["max_chunk_dev_blk"],
            "observed_stance_bps": res2["stance_speed_bps"],
            "pass": res2["max_tick_step_world_blk"] <= 0.005 and abs(res2["stance_speed_bps"] - 2.25) < 0.05,
        },
        "test_3_swing_leg_off_ground": {
            "expected": "left foot never counted; right planted slide <= 0.005 (PASS)",
            "observed_max_slide_blk": res3["max_slide_blk"],
            "left_events_count": sum(1 for e in res3["flagged_events"] if e["foot"] == "left"),
            "min_left_sole_bb": round(min(r["yl_bb"] for r in rows3), 3),
            "pass": res3["max_slide_blk"] <= 0.005 and min(r["yl_bb"] for r in rows3) > SOLE_CONTACT_THRESH_BB,
        },
        "test_4_negative_synthetic_slip_0_12_blk": {
            "expected": "detects ~0.1200 blk > 0.05 blk (FLAGGED = True)",
            "observed_max_slide_blk": res4["max_slide_blk"],
            "flagged_count": res4["flagged_ge_0_05_count"],
            "pass": res4["max_slide_blk"] >= 0.115 and res4["flagged_ge_0_05_count"] >= 3,
        },
    }


def classify_clip(name: str, anim_obj: dict[str, Any]) -> dict[str, Any]:
    rows = _sample_clip_contact_rows(anim_obj, name)
    legacy_d12 = evaluate_spear_clip_v6(anim_obj, name)
    d12_slide = float(legacy_d12["max_foot_slide_blk"])

    if name == "animation.combatant.run_loop":
        aud = evaluate_translating_run_slide(rows, use_ball=False)
        aud_ball = evaluate_translating_run_slide(rows, use_ball=True)
        corrected_val = max(aud["max_tick_step_world_blk"], aud["max_chunk_dev_blk"])
        ball_val = max(aud_ball["max_tick_step_world_blk"], aud_ball["max_chunk_dev_blk"])
        method = "world_root_compensated_cruise"
        verdict = "PASS" if (corrected_val < SLIDE_LIMIT_BLK and ball_val < SLIDE_LIMIT_BLK) else "FAIL"
        rationale = (
            f"d12 antigo somou +3.68 BB/tk ao passo positivo (+1.80 BB/tk), contando o avanco 2x ({d12_slide:.4f} blk). "
            f"Com desconto unico da velocidade de apoio ({aud['stance_speed_bps']} blk/s) nos trechos em contato "
            f"({len(aud['chunks'])} janelas), o deslizamento real relativo ao mundo e ankle={corrected_val:.4f} blk "
            f"/ ball_center={ball_val:.4f} blk (< 0.05 blk)."
        )
        detail = {"ankle": aud, "ball_center": aud_ball}
    elif name == "animation.combatant.spear_run_chain_preview":
        aud = evaluate_run_chain_piecewise(rows, use_ball=False)
        aud_ball = evaluate_run_chain_piecewise(rows, use_ball=True)
        corrected_val = aud["piecewise_max_slide_blk"]
        ball_val = aud_ball["piecewise_max_slide_blk"]
        method = "piecewise_stationary_plus_cruise_run"
        verdict = "PASS" if (corrected_val < SLIDE_LIMIT_BLK and ball_val < SLIDE_LIMIT_BLK) else "FAIL"
        rationale = (
            f"d12 antigo aplicou referencial estacionario ao trecho interno de corrida 0.30..1.20s ({d12_slide:.4f} blk). "
            f"Por trechos (run_start estacionario={aud['segment_1_run_start_stationary']['max_slide_blk']:.4f}, "
            f"run_loop mundo={aud['segment_2_run_loop_translating']['max_tick_step_world_blk']:.4f}, "
            f"run_stop estacionario={aud['segment_3_run_stop_stationary']['max_slide_blk']:.4f}), "
            f"o maximo real e ankle={corrected_val:.4f} blk / ball_center={ball_val:.4f} blk (< 0.05 blk)."
        )
        detail = {"ankle": aud, "ball_center": aud_ball}
    else:
        aud = evaluate_stationary_slide(rows, use_ball=False)
        aud_ball = evaluate_stationary_slide(rows, use_ball=True)
        corrected_val = aud["max_slide_blk"]
        ball_val = aud_ball["max_slide_blk"]
        method = "stationary_grounded_consecutive_ticks"
        if corrected_val < SLIDE_LIMIT_BLK and ball_val < SLIDE_LIMIT_BLK:
            verdict = "PASS"
            rationale = f"Referencial estacionario direto ({aud['grounded_pair_count']} pares em contato): ankle={corrected_val:.4f} blk, ball_center={ball_val:.4f} blk (< 0.05 blk)."
        else:
            verdict = "FAIL"
            w = aud["worst_event"] or aud_ball["worst_event"]
            wb = aud_ball["worst_event"]
            rationale = (
                f"VIOLACAO CONFIRMADA (> 0.05 blk) no referencial estacionario: ankle max={corrected_val:.4f} blk, "
                f"ball_center max={ball_val:.4f} blk. Pior trecho: pe {wb['foot']} tick {wb['tick_prev']}->{wb['tick_curr']} "
                f"(t={wb['t_prev']:.2f}->{wb['t_curr']:.2f}s) mantendo sola em contato (y={wb.get('yr_prev_bb', wb.get('yl_prev_bb'))}->{wb.get('yr_curr_bb', wb.get('yl_curr_bb'))} BB). "
                f"Mantido intacto nesta revisao para decisao humana no Gate Visual 1."
            )
        detail = {"ankle": aud, "ball_center": aud_ball}

    contact_ticks_r = [r["tick"] for r in rows if r["contact_r"]]
    contact_ticks_l = [r["tick"] for r in rows if r["contact_l"]]
    return {
        "clip": name,
        "duration_s": round(float(anim_obj["animation_length"]), 2),
        "ticks_total": len(rows) - 1,
        "method": method,
        "d12_legacy_slide_blk": round(d12_slide, 4),
        "audited_ankle_slide_blk": round(corrected_val, 4),
        "audited_ball_slide_blk": round(ball_val, 4),
        "limit_blk": SLIDE_LIMIT_BLK,
        "verdict": verdict,
        "rationale": rationale,
        "contact_ticks_right": contact_ticks_r,
        "contact_ticks_left": contact_ticks_l,
        "detail": detail,
    }


def main() -> None:
    REV_TELEM_DIR.mkdir(parents=True, exist_ok=True)

    sanity = run_sanity_tests()
    assert all(v["pass"] for v in sanity.values()), f"Sanity suite failed: {sanity}"

    v9_doc = json.loads(V9_ANIM_PATH.read_text(encoding="utf-8"))["animations"]
    v10_doc = json.loads(V10_ANIM_PATH.read_text(encoding="utf-8"))["animations"]

    v10_results = []
    v9_summary = {}
    for name, aobj in v10_doc.items():
        res10 = classify_clip(name, aobj)
        if name in v9_doc:
            res9 = classify_clip(name, v9_doc[name])
            v9_summary[name] = {
                "d12_legacy_slide_blk": res9["d12_legacy_slide_blk"],
                "audited_ankle_slide_blk": res9["audited_ankle_slide_blk"],
                "verdict": res9["verdict"],
            }
            res10["v9_comparison"] = v9_summary[name]
        v10_results.append(res10)

    out = {
        "methodology": {
            "sole_offsets_r_bb": SOLE_LOCAL_OFFSETS_R.tolist(),
            "sole_offsets_l_bb": SOLE_LOCAL_OFFSETS_L.tolist(),
            "bb_per_block": BB_PER_BLOCK,
            "sample_dt_s": DT_SAMPLE,
            "contact_rule": f"min_sole_y <= {SOLE_CONTACT_THRESH_BB} BB at consecutive ticks k-1 and k",
            "acceptance_limit_blk": SLIDE_LIMIT_BLK,
            "d12_defect_root_cause": "d12_qa_spear_v6.py line 142/148 sets forward_bb_tick = +3.68 BB/tick and evaluates hypot(df[0], df[2] + forward_bb_tick) on run_loop where df[2] is already +1.80 BB/tick backward, double-counting displacement (+5.48 BB = 0.3427 blk) instead of subtracting stance speed.",
        },
        "sanity_tests": sanity,
        "clips": v10_results,
    }
    (REV_TELEM_DIR / "audit_slide_methodology_and_results.json").write_text(json.dumps(out, indent=2), encoding="utf-8")

    print("SANITY_TESTS_ALL_PASS:", all(v["pass"] for v in sanity.values()))
    for k, v in sanity.items():
        print(" ", k, "->", v)
    print("\nCLIP AUDIT SUMMARY:")
    for r in v10_results:
        print(f"  {r['clip'].replace('animation.combatant.', ''):28s} | d12={r['d12_legacy_slide_blk']:.4f} | ankle={r['audited_ankle_slide_blk']:.4f} | ball={r['audited_ball_slide_blk']:.4f} | {r['verdict']} | {r['method']}")


if __name__ == "__main__":
    main()
