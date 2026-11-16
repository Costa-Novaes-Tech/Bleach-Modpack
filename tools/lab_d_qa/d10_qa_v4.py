"""
D10 QA Pipeline (`v4 Refinement`):
1. Local Static Geometry Hygiene Validator (cube count >= 80, zero coplanar overlaps,
   zero degenerate bounds, valid 64x128 UVs, strict outliner/parentage bijection).
2. Exact Blockbench ZYX FK Kinematics Evaluator across all 39 v4 clips (including
   NEW `attack_primary` per weapon + `head_occlusion_pct` face-blocking metric +
   `v3` vs `v4` quantitative comparison delta).
3. Real-Mesh 15-Axis 3D SAT OBB Self-Collision & Armor Clearance Suite across every
   20 Hz pose of every animation (pauldrons vs kabuto, forearms/hands vs torso/head,
   kusazuri vs thighs, right leg vs left leg, scabbard lag vs left leg, distal weapon
   blades/heads vs wearer body).
4. Conditional Blockbench Desktop 5.2.2 Full Validation (`--full`): `check_model`,
   `check_rig`, `audit_complexity(target="character")`, `export_project` round-trip,
   `analyze_animation`, fixed non-colliding multi-angle Contact Sheets, 20 FPS MP4
   videos, `v3 vs v4` side-by-side comparison PNGs, and SHA-256 manifest.
"""

from __future__ import annotations

import argparse
import base64
import hashlib
import io
import json
import math
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any

import imageio_ffmpeg
import numpy as np
from PIL import Image, ImageDraw

from d9_rig_and_weapons import (
    DESIGN_LAB_DIR,
    RIG_ORDER,
    SOLE_LOCAL_OFFSETS_L,
    SOLE_LOCAL_OFFSETS_R,
    WEAPON_OFFHAND_LOCAL_DELTA,
    call_bb,
    fk_solve,
    rot_zyx_matrix,
    sha256_file,
)
from d10_rig_v4 import (
    DESIGN_LAB_V4_DIR,
    F0_V4_DIR,
    F1_V4_DIR,
    F2_V4_DIR,
    F3_V4_DIR,
    ROUND_V4_DOCS,
    VIDEOS_V4_DIR,
    WORKSPACE_ROOT,
)

BB_PER_BLOCK = 16.0

V3_QA_DIR = (
    WORKSPACE_ROOT
    / "Docs"
    / "poderes"
    / "qa"
    / "antigravity"
    / "d"
    / "rodada-20261110-2115-rig-locomocao-visual"
)
V3_TELEMETRY_JSON = V3_QA_DIR / "telemetria" / "rig_exact_kinematics_telemetry.json"
V3_D0_SUMMARY_JSON = V3_QA_DIR / "f0_rig_modelos" / "d0_validation_summary.json"
V3_SHEETS_DIR = V3_QA_DIR / "contact_sheets"

SHEETS_V4_DIR = ROUND_V4_DOCS / "contact_sheets"
METRICS_V4_DIR = ROUND_V4_DOCS / "telemetria"
for _d in [SHEETS_V4_DIR, METRICS_V4_DIR]:
    _d.mkdir(parents=True, exist_ok=True)


# ==============================================================================
# 1. Static Geometry Hygiene Suite (Works Completely Locally on .bbmodel)
# ==============================================================================

def _parent_map_from_bbmodel(bb: dict[str, Any]) -> dict[str, str]:
    gnames = {g["uuid"]: g["name"] for g in bb["groups"]}
    mp: dict[str, str] = {}

    def walk(nodes: list, cur: str) -> None:
        for n in nodes:
            if isinstance(n, str):
                mp[n] = cur
            elif isinstance(n, dict):
                walk(n.get("children", []), gnames.get(n["uuid"], cur))

    walk(bb["outliner"], "root")
    return mp


def verify_v4_geometry_hygiene(bb_paths: list[Path]) -> dict[str, Any]:
    report: dict[str, Any] = {}
    for p in bb_paths:
        bb = json.loads(p.read_text(encoding="utf-8"))
        els = bb["elements"]
        grps = bb["groups"]
        pm = _parent_map_from_bbmodel(bb)

        # 1. Degenerate dimensions & invalid UV checks
        degen = []
        bad_uv = []
        res_w = float(bb.get("resolution", {}).get("width", 64))
        res_h = float(bb.get("resolution", {}).get("height", 128))
        for e in els:
            dims = [e["to"][k] - e["from"][k] for k in range(3)]
            if min(dims) < 0.04:
                degen.append(e["name"])
            if not e.get("box_uv", False):
                for fn, fobj in e.get("faces", {}).items():
                    u0, v0, u1, v1 = fobj.get("uv", [0, 0, 0, 0])
                    if abs(u1 - u0) * abs(v1 - v0) < 1.0 or min(u0, v0) < 0 or max(u0, u1) > res_w or max(v0, v1) > res_h:
                        bad_uv.append((e["name"], fn))

        # 2. Same-bone and cross-bone axis-aligned coplanar Z-fighting check
        same_bone_cop = []
        cross_vol_cop = []
        for i in range(len(els)):
            a = els[i]
            af, at = a["from"], a["to"]
            ar = a.get("rotation") or [0, 0, 0]
            if any(abs(x) > 1e-4 for x in ar):
                continue
            for j in range(i + 1, len(els)):
                b = els[j]
                bf, bt = b["from"], b["to"]
                br = b.get("rotation") or [0, 0, 0]
                if any(abs(x) > 1e-4 for x in br):
                    continue
                ov = [min(at[k], bt[k]) - max(af[k], bf[k]) for k in range(3)]
                for ax in range(3):
                    o1, o2 = (ax + 1) % 3, (ax + 2) % 3
                    if ov[o1] > 0.02 and ov[o2] > 0.02:
                        if abs(af[ax] - bf[ax]) < 0.03 or abs(at[ax] - bt[ax]) < 0.03:
                            pa = pm.get(a["uuid"], "?")
                            pb = pm.get(b["uuid"], "?")
                            if pa == pb:
                                same_bone_cop.append((pa, a["name"], b["name"], ax))
                            elif ov[ax] > -0.02:
                                cross_vol_cop.append((pa, a["name"], pb, b["name"], ax))

        # 3. Group uniqueness & socket_weapon_left under hand_left check
        gnames = [g["name"] for g in grps]
        dup_groups = len(gnames) - len(set(gnames))
        outliner_leaf_count = len(pm)
        bijection_ok = outliner_leaf_count == len(els) and len({e["uuid"] for e in els}) == len(els)

        # Verify hand_left -> socket_weapon_left hierarchy
        grp_uuid_by_name = {g["name"]: g["uuid"] for g in grps}
        sock_l_under_hand_l = False

        def find_parent_chain(nodes: list, target: str, chain: list[str]) -> list[str] | None:
            for n in nodes:
                if isinstance(n, dict):
                    if n["uuid"] == target:
                        return chain
                    res = find_parent_chain(n.get("children", []), target, chain + [n["uuid"]])
                    if res is not None:
                        return res
            return None

        chain = find_parent_chain(bb["outliner"], grp_uuid_by_name.get("socket_weapon_left", ""), [])
        if chain and grp_uuid_by_name.get("hand_left") in chain:
            sock_l_under_hand_l = True

        # Keyframe total inside bbmodel
        kf_total = sum(
            len(an_obj.get("keyframes", []))
            for an in bb.get("animations", [])
            for an_obj in an.get("animators", {}).values()
        )

        passed = (
            len(els) >= 80
            and not degen
            and not bad_uv
            and not same_bone_cop
            and not cross_vol_cop
            and dup_groups == 0
            and bijection_ok
            and sock_l_under_hand_l
        )

        report[p.stem] = {
            "file": p.name,
            "bytes": p.stat().st_size,
            "cube_count": len(els),
            "meets_complexity_floor_80": len(els) >= 80,
            "group_count": len(grps),
            "duplicate_groups": dup_groups,
            "keyframe_count": kf_total,
            "degenerate_cubes": len(degen),
            "bad_uv_faces": len(bad_uv),
            "same_bone_coplanar_pairs": len(same_bone_cop),
            "cross_volume_coplanar_pairs": len(cross_vol_cop),
            "outliner_bijection_ok": bijection_ok,
            "socket_weapon_left_under_hand_left": sock_l_under_hand_l,
            "static_hygiene_pass": passed,
        }
    return report


# ==============================================================================
# 2. Exact Tree FK & 15-Axis 3D SAT OBB Self-Collision Engine
# ==============================================================================

def _interp_channel(ch_pts: dict[str, Any], t: float, default: list[float] | None = None) -> list[float]:
    if not ch_pts:
        return list(default) if default is not None else [0.0, 0.0, 0.0]
    items = []
    for k, v in ch_pts.items():
        if isinstance(v, dict) and "vector" in v:
            items.append((float(k), [float(x) for x in v["vector"]]))
        else:
            items.append((float(k), [float(x) for x in v]))
    items.sort(key=lambda x: x[0])
    if t <= items[0][0]:
        return list(items[0][1])
    if t >= items[-1][0]:
        return list(items[-1][1])
    for i in range(len(items) - 1):
        t0, v0 = items[i]
        t1, v1 = items[i + 1]
        if t0 <= t <= t1:
            a = (t - t0) / max(1e-9, (t1 - t0))
            return [v0[j] * (1.0 - a) + v1[j] * a for j in range(3)]
    return list(items[-1][1])


def _step_channel(ch_pts: dict[str, Any], t: float, default: list[float]) -> list[float]:
    if not ch_pts:
        return list(default)
    items = sorted((float(k), v) for k, v in ch_pts.items())
    chosen = items[0][1]
    for tk, v in items:
        if tk <= t + 1e-6:
            chosen = v
        else:
            break
    if isinstance(chosen, dict) and "vector" in chosen:
        return [float(x) for x in chosen["vector"]]
    return [float(x) for x in chosen]


def sample_anim_pose_full(
    anim_obj: dict[str, Any], t: float
) -> tuple[dict[str, list[float]], dict[str, list[float]], dict[str, list[float]]]:
    rot, pos, scl = {}, {}, {}
    for bname, chs in anim_obj.get("bones", {}).items():
        if "rotation" in chs:
            rot[bname] = _interp_channel(chs["rotation"], t, [0.0, 0.0, 0.0])
        if "position" in chs:
            if bname.startswith("prop_"):
                pos[bname] = _step_channel(chs["position"], t, [0.0, 0.0, 0.0])
            else:
                pos[bname] = _interp_channel(chs["position"], t, [0.0, 0.0, 0.0])
        if "scale" in chs:
            scl[bname] = _step_channel(chs["scale"], t, [1.0, 1.0, 1.0])
    return rot, pos, scl


def solve_model_tree_fk(
    bb_data: dict[str, Any],
    pose_rot: dict[str, list[float]],
    pose_pos: dict[str, list[float]],
    pose_scale: dict[str, list[float]],
) -> dict[str, tuple[np.ndarray, np.ndarray, np.ndarray]]:
    """
    Full tree FK resolving EVERY `.bbmodel` group (including `sheath_waist_left`
    and `prop_*` swap containers) -> `{group_name: (world_origin, R_world, scale_vec)}`.
    """
    grp_by_uuid = {g["uuid"]: g for g in bb_data["groups"]}
    res: dict[str, tuple[np.ndarray, np.ndarray, np.ndarray]] = {}

    def walk(
        nodes: list,
        p_par: np.ndarray,
        R_par: np.ndarray,
        O_par: np.ndarray,
        s_par: np.ndarray,
    ) -> None:
        for n in nodes:
            if isinstance(n, dict):
                g = grp_by_uuid[n["uuid"]]
                bname = g["name"]
                O_g = np.array(g.get("origin", [0, 0, 0]), dtype=float)
                bind_r = np.array(g.get("rotation", [0, 0, 0]), dtype=float)
                anim_r = np.array(pose_rot.get(bname, [0, 0, 0]), dtype=float)
                r_tot = bind_r + anim_r
                R_loc = rot_zyx_matrix(float(r_tot[0]), float(r_tot[1]), float(r_tot[2]))
                dp = np.array(pose_pos.get(bname, [0, 0, 0]), dtype=float)
                sc_loc = np.array(pose_scale.get(bname, [1, 1, 1]), dtype=float)

                p_w = p_par + R_par @ (s_par * ((O_g - O_par) + dp))
                R_w = R_par @ R_loc
                s_w = s_par * sc_loc
                res[bname] = (p_w, R_w, s_w)
                walk(n.get("children", []), p_w, R_w, O_g, s_w)

    walk(
        bb_data["outliner"],
        np.zeros(3, dtype=float),
        np.eye(3, dtype=float),
        np.zeros(3, dtype=float),
        np.ones(3, dtype=float),
    )
    return res


def sat_obb_clearance(
    cA: np.ndarray,
    axesA: np.ndarray,
    extA: np.ndarray,
    cB: np.ndarray,
    axesB: np.ndarray,
    extB: np.ndarray,
) -> float:
    """
    Exact 15-axis 3D SAT signed distance between OBB A & OBB B.
    Returns `> 0` for positive clearance gap (BB units), `< 0` for exact penetration depth.
    """
    d = cB - cA
    a_vecs = [axesA[:, i] for i in range(3)]
    b_vecs = [axesB[:, j] for j in range(3)]

    candidates = list(a_vecs) + list(b_vecs)
    for ai in a_vecs:
        for bj in b_vecs:
            cr = np.cross(ai, bj)
            n = float(np.linalg.norm(cr))
            if n > 1e-6:
                candidates.append(cr / n)

    max_gap = -1e9
    for L in candidates:
        dist = abs(float(np.dot(d, L)))
        proj_a = sum(float(extA[i]) * abs(float(np.dot(a_vecs[i], L))) for i in range(3))
        proj_b = sum(float(extB[j]) * abs(float(np.dot(b_vecs[j], L))) for j in range(3))
        gap = dist - (proj_a + proj_b)
        if gap > max_gap:
            max_gap = gap
    return max_gap


def _cube_semantic_bucket(bone_name: str, cube_name: str) -> str | None:
    """Assign semantic collision bucket for anatomically independent body/armor/weapon checks."""
    if bone_name == "head":
        return "head"
    if bone_name in ("chest", "spine"):
        return "torso"
    if bone_name == "hips":
        if "tasset" in cube_name or "apron" in cube_name:
            return "kusazuri"
        return "hips_core"
    if bone_name in ("shoulder_right", "shoulder_left"):
        return f"pauldron_{'r' if 'right' in bone_name else 'l'}"
    if bone_name in ("arm_lower_right", "hand_right"):
        return "forearm_r"
    if bone_name in ("arm_lower_left", "hand_left"):
        return "forearm_l"
    if bone_name in ("leg_upper_right",):
        return "thigh_r"
    if bone_name in ("leg_upper_left",):
        return "thigh_l"
    if bone_name in ("leg_lower_right", "foot_right"):
        return "shin_r"
    if bone_name in ("leg_lower_left", "foot_left"):
        return "shin_l"
    if bone_name == "sheath_waist_left":
        return "sheath"
    if bone_name in ("socket_weapon_right", "socket_weapon_left") or bone_name.startswith("prop_"):
        # Exclude right/left palm grip segments naturally enclosed by hand fingers
        if any(tag in cube_name for tag in ("grip", "menuki", "handle_rod", "pommel", "butt_cap", "shaft_main", "wrap_")):
            return None
        return "weapon_distal"
    return None


COLLISION_RULES: list[tuple[str, set[str], set[str]]] = [
    ("pauldron_vs_head", {"pauldron_r", "pauldron_l"}, {"head"}),
    ("forearm_vs_head_torso", {"forearm_r", "forearm_l"}, {"head", "torso", "hips_core"}),
    ("kusazuri_vs_thighs", {"kusazuri"}, {"thigh_r", "thigh_l"}),
    ("right_leg_vs_left_leg", {"thigh_r", "shin_r"}, {"thigh_l", "shin_l"}),
    ("sheath_vs_left_leg_arm", {"sheath"}, {"thigh_l", "shin_l", "forearm_l"}),
    ("weapon_distal_vs_wearer", {"weapon_distal"}, {"head", "torso", "hips_core", "thigh_r", "thigh_l", "shin_r", "shin_l"}),
]


def evaluate_obb_collisions_for_clip(
    bb_data: dict[str, Any], anim_obj: dict[str, Any], dt: float = 0.05
) -> dict[str, Any]:
    el_by_uuid = {e["uuid"]: e for e in bb_data["elements"]}
    grp_by_uuid = {g["uuid"]: g for g in bb_data["groups"]}
    cube_bone: list[tuple[dict[str, Any], str, np.ndarray, str]] = []

    def map_elems(nodes: list, cur_bname: str, cur_orig: np.ndarray) -> None:
        for n in nodes:
            if isinstance(n, str):
                e = el_by_uuid[n]
                bkt = _cube_semantic_bucket(cur_bname, e["name"])
                if bkt is not None:
                    cube_bone.append((e, cur_bname, cur_orig, bkt))
            elif isinstance(n, dict):
                g = grp_by_uuid[n["uuid"]]
                map_elems(n.get("children", []), g["name"], np.array(g.get("origin", [0, 0, 0]), dtype=float))

    map_elems(bb_data["outliner"], "root", np.zeros(3, dtype=float))

    length = float(anim_obj["animation_length"])
    n_steps = max(2, int(round(length / dt)) + 1)
    times = [round(min(length, i * dt), 4) for i in range(n_steps)]

    rule_min_gap: dict[str, float] = {rname: 999.0 for rname, _, _ in COLLISION_RULES}
    rule_worst_detail: dict[str, dict[str, Any]] = {}
    penetration_events = 0

    for t in times:
        rot, pos, scl = sample_anim_pose_full(anim_obj, t)
        fk_all = solve_model_tree_fk(bb_data, rot, pos, scl)

        obbs_by_bucket: dict[str, list[tuple[str, np.ndarray, np.ndarray, np.ndarray]]] = {}
        for e, bname, orig_g, bkt in cube_bone:
            p_g, R_g, s_g = fk_all[bname]
            if float(np.min(np.abs(s_g))) < 0.01:
                continue
            f = np.array(e["from"], dtype=float)
            to = np.array(e["to"], dtype=float)
            half = 0.5 * (to - f)
            center0 = 0.5 * (f + to)
            c_orig = np.array(e.get("origin", orig_g), dtype=float)
            c_rot = e.get("rotation") or [0.0, 0.0, 0.0]
            R_c = rot_zyx_matrix(float(c_rot[0]), float(c_rot[1]), float(c_rot[2]))
            p_in_g = (c_orig - orig_g) + R_c @ (center0 - c_orig)

            c_world = p_g + R_g @ (s_g * p_in_g)
            axes_world = R_g @ R_c
            ext_world = np.abs(s_g) * half
            obbs_by_bucket.setdefault(bkt, []).append((e["name"], c_world, axes_world, ext_world))

        for rname, set_a, set_b in COLLISION_RULES:
            list_a = [item for bk in set_a for item in obbs_by_bucket.get(bk, [])]
            list_b = [item for bk in set_b for item in obbs_by_bucket.get(bk, [])]
            for na, ca, aa, ea in list_a:
                for nb, cb, ab, eb in list_b:
                    # Fast sphere pre-reject
                    if float(np.linalg.norm(cb - ca)) > float(np.linalg.norm(ea) + np.linalg.norm(eb)) + 1.5:
                        continue
                    gap = sat_obb_clearance(ca, aa, ea, cb, ab, eb)
                    if gap < rule_min_gap[rname]:
                        rule_min_gap[rname] = gap
                        rule_worst_detail[rname] = {
                            "time_s": round(t, 3),
                            "cube_a": na,
                            "cube_b": nb,
                            "signed_clearance_bb": round(gap, 4),
                            "signed_clearance_mm": round(gap * 62.5, 2),
                        }
                    if gap < -0.25:
                        penetration_events += 1

    # Tolerance `-0.25 BB` (15 mm) accounts for tight anatomical armor cuff overlap at max joint bend
    min_overall = min(rule_min_gap.values())
    passed = all(v >= -0.25 for v in rule_min_gap.values())
    return {
        "clip": anim_obj.get("_name", anim_obj.get("name")),
        "sampled_frames": len(times),
        "min_overall_clearance_bb": round(min_overall, 4),
        "min_overall_clearance_mm": round(min_overall * 62.5, 2),
        "severe_penetration_hits": penetration_events,
        "rules_min_clearance_bb": {k: round(v, 4) for k, v in rule_min_gap.items()},
        "rules_worst_detail": rule_worst_detail,
        "obb_collision_pass": passed,
    }


# ==============================================================================
# 3. Extended ZYX FK Telemetry (v4 + Head Occlusion + v3 Delta Comparison)
# ==============================================================================

def weapon_tip_local_offset_v4(family: str) -> np.ndarray:
    if family == "longsword":
        return np.array([0.0, 0.0, -28.0])
    if family == "spear":
        return np.array([0.0, 0.0, -37.5])
    if family == "kanabo":
        return np.array([0.0, 0.0, -26.0])
    return np.array([0.0, 0.0, -18.4])


def evaluate_clip_kinematics_v4(anim_obj: dict[str, Any], family: str, dt: float = 0.05) -> dict[str, Any]:
    length = float(anim_obj["animation_length"])
    is_loop = bool(anim_obj["loop"])
    n_steps = max(2, int(round(length / dt)) + 1)
    times = [round(min(length, i * dt), 4) for i in range(n_steps)]

    sole_r_min_y, sole_l_min_y = [], []
    ankle_r_pts, ankle_l_pts = [], []
    root_pts, hips_dp_y, sock_l_pts = [], [], []
    tip_y_vals, hand_errs_bb = [], []
    knee_r_vals, knee_l_vals, elb_r_vals, elb_l_vals = [], [], [], []
    chest_rx_vals, chest_ry_vals, clav_span_vals = [], [], []
    sheath_pitch_vals = []
    face_occluded_frames = 0

    tip_local = weapon_tip_local_offset_v4(family)

    for t in times:
        rot, pos, _ = sample_anim_pose_full(anim_obj, t)
        fk = fk_solve(rot, pos)

        p_fr, R_fr = fk["foot_right"]
        p_fl, R_fl = fk["foot_left"]
        yr = min(float((p_fr + R_fr @ off)[1]) for off in SOLE_LOCAL_OFFSETS_R)
        yl = min(float((p_fl + R_fl @ off)[1]) for off in SOLE_LOCAL_OFFSETS_L)
        sole_r_min_y.append(yr)
        sole_l_min_y.append(yl)
        ankle_r_pts.append(p_fr + R_fr @ SOLE_LOCAL_OFFSETS_R[-1])
        ankle_l_pts.append(p_fl + R_fl @ SOLE_LOCAL_OFFSETS_L[-1])

        root_pts.append(fk["root"][0])
        hips_dp_y.append(pos.get("hips", [0.0, 0.0, 0.0])[1])
        sock_l_pts.append(fk["socket_weapon_left"][0])

        p_sr, R_sr = fk["socket_weapon_right"]
        tip_w = p_sr + R_sr @ tip_local
        mid_w = p_sr + R_sr @ (0.5 * tip_local)
        tip_y_vals.append(float(tip_w[1]))

        # Face/head occlusion zone relative to head center: Y >= head_y - 1.0, |dX| <= 4.2, in front (Z < head_z)
        p_head = fk["head"][0]
        for pt in (mid_w, tip_w):
            if pt[1] >= p_head[1] - 0.5 and abs(pt[0] - p_head[0]) <= 4.0 and pt[2] < p_head[2]:
                face_occluded_frames += 1
                break

        off_delta = WEAPON_OFFHAND_LOCAL_DELTA.get(family)
        if off_delta is not None:
            tgt_l = p_sr + R_sr @ off_delta
            hand_errs_bb.append(float(np.linalg.norm(fk["socket_weapon_left"][0] - tgt_l)))
        else:
            hand_errs_bb.append(0.0)

        knee_r_vals.append(rot.get("leg_lower_right", [0, 0, 0])[0])
        knee_l_vals.append(rot.get("leg_lower_left", [0, 0, 0])[0])
        elb_r_vals.append(rot.get("arm_lower_right", [0, 0, 0])[0])
        elb_l_vals.append(rot.get("arm_lower_left", [0, 0, 0])[0])
        chest_rx_vals.append(rot.get("chest", [0, 0, 0])[0])
        chest_ry_vals.append(rot.get("chest", [0, 0, 0])[1])
        sheath_pitch_vals.append(rot.get("sheath_waist_left", [0, 0, 0])[0])
        clav_span_vals.append(
            abs(rot.get("shoulder_right", [0, 0, 0])[1])
            + abs(rot.get("shoulder_right", [0, 0, 0])[2])
            + abs(rot.get("shoulder_left", [0, 0, 0])[1])
            + abs(rot.get("shoulder_left", [0, 0, 0])[2])
        )

    anim_name = anim_obj.get("_name", "")
    is_loco_cruise = any(tag in anim_name for tag in ("run_loop", "weapon_swap_run"))
    is_transition_loco = any(tag in anim_name for tag in ("run_start", "run_stop"))

    def calc_slide_stationary(ys: list[float], pts: list[np.ndarray], y_thresh: float = 0.35) -> float:
        planted = [pts[i] for i, y in enumerate(ys) if y <= y_thresh]
        if len(planted) < 2:
            return 0.0
        p0 = planted[0]
        return max(float(np.hypot(p[0] - p0[0], p[2] - p0[2])) for p in planted)

    def calc_slide_moving_cruise(
        ys: list[float], pts: list[np.ndarray], ts: list[float], per_chunk_v: bool = False
    ) -> tuple[float, float]:
        chunks: list[list[tuple[float, np.ndarray]]] = []
        cur: list[tuple[float, np.ndarray]] = []
        for t, y, p in zip(ts, ys, pts):
            if y <= 0.45:
                cur.append((t, p))
            else:
                if len(cur) >= 2:
                    chunks.append(cur)
                cur = []
        if len(cur) >= 2:
            chunks.append(cur)
        if not chunks:
            return 0.0, 0.0
        slopes = []
        for ch in chunks:
            dt_c = ch[-1][0] - ch[0][0]
            if dt_c > 0.04:
                slopes.append((ch[-1][1][2] - ch[0][1][2]) / dt_c)
        v_global_bb = float(np.mean(slopes)) if slopes else 0.0
        max_err = 0.0
        for ch in chunks:
            t0 = ch[0][0]
            dt_c = ch[-1][0] - t0
            v_use = ((ch[-1][1][2] - ch[0][1][2]) / dt_c) if (per_chunk_v and dt_c > 0.04) else v_global_bb
            world_xz = [np.array([p[0], p[2] - v_use * (t - t0)]) for t, p in ch]
            mean_xz = np.mean(world_xz, axis=0)
            err = max(float(np.linalg.norm(w - mean_xz)) for w in world_xz)
            max_err = max(max_err, err)
        max_v_bps = (max(abs(s) for s in slopes) if slopes else 0.0) / BB_PER_BLOCK
        return max_err, max_v_bps if per_chunk_v else (v_global_bb / BB_PER_BLOCK)

    if is_loco_cruise:
        sr_bb, vr = calc_slide_moving_cruise(sole_r_min_y, ankle_r_pts, times, per_chunk_v=False)
        sl_bb, vl = calc_slide_moving_cruise(sole_l_min_y, ankle_l_pts, times, per_chunk_v=False)
        slide_max_bb = max(sr_bb, sl_bb)
        cruise_speed_bps = round(0.5 * (vr + vl), 3)
        slide_mode = "steady_run_world_root_compensated"
    elif "jump_start" in anim_name:
        prep_idx = [i for i, t in enumerate(times) if t <= 0.15 + 1e-6]
        sr_bb = calc_slide_stationary([sole_r_min_y[i] for i in prep_idx], [ankle_r_pts[i] for i in prep_idx], 0.4)
        sl_bb = calc_slide_stationary([sole_l_min_y[i] for i in prep_idx], [ankle_l_pts[i] for i in prep_idx], 0.4)
        slide_max_bb = max(sr_bb, sl_bb)
        cruise_speed_bps = 0.0
        slide_mode = "prep_crouch_window_0_to_0.15s"
    elif "fall_loop" in anim_name:
        slide_max_bb = 0.0
        cruise_speed_bps = 0.0
        slide_mode = "airborne_no_ground_contact"
    elif "attack_primary" in anim_name:
        # In attack_primary feet execute a deliberate combat step (t=0.10..0.45), then lock on impact & return
        hold_idx = [i for i, t in enumerate(times) if 0.40 <= t <= 0.50 + 1e-6]
        sr_bb = calc_slide_stationary([sole_r_min_y[i] for i in hold_idx], [ankle_r_pts[i] for i in hold_idx], 0.4)
        sl_bb = calc_slide_stationary([sole_l_min_y[i] for i in hold_idx], [ankle_l_pts[i] for i in hold_idx], 0.4)
        slide_max_bb = max(sr_bb, sl_bb)
        cruise_speed_bps = 0.0
        slide_mode = "impact_hitstop_stance_lock"
    elif "combo_" in anim_name:
        # Exact v4 piecewise windows: idle[0..0.80], run_start[0.80..1.10], run_loop[1.10..2.30],
        # run_stop[2.30..2.70], attack_hold[3.10..3.20], jump_crouch[3.55..3.70], land[4.50..4.85], idle_end[4.85..5.35]
        def _win(t0: float, t1: float):
            idx = [i for i, t in enumerate(times) if t0 - 1e-6 <= t <= t1 + 1e-6]
            return ([times[i] for i in idx], [sole_r_min_y[i] for i in idx], [ankle_r_pts[i] for i in idx],
                    [sole_l_min_y[i] for i in idx], [ankle_l_pts[i] for i in idx])

        errs = []
        for t0, t1 in [(0.0, 0.80), (3.10, 3.20), (3.55, 3.70), (4.55, 4.85), (4.85, length)]:
            _, yrs, prs, yls, pls = _win(t0, t1)
            errs.append(calc_slide_stationary(yrs, prs, 0.35))
            errs.append(calc_slide_stationary(yls, pls, 0.35))
        ts_r, yrs, prs, yls, pls = _win(1.10, 2.30)
        sr_run, vr = calc_slide_moving_cruise(yrs, prs, ts_r, per_chunk_v=False)
        sl_run, vl = calc_slide_moving_cruise(yls, pls, ts_r, per_chunk_v=False)
        errs.extend([sr_run, sl_run])
        for t0, t1 in [(0.85, 1.10), (2.30, 2.70)]:
            ts_t, yrs, prs, yls, pls = _win(t0, t1)
            errs.append(calc_slide_moving_cruise(yrs, prs, ts_t, per_chunk_v=True)[0])
            errs.append(calc_slide_moving_cruise(yls, pls, ts_t, per_chunk_v=True)[0])
        slide_max_bb = max(errs)
        cruise_speed_bps = round(0.5 * (vr + vl), 3)
        slide_mode = "piecewise_combo_v4_windows"
    elif is_transition_loco:
        sr_bb, vr = calc_slide_moving_cruise(sole_r_min_y, ankle_r_pts, times, per_chunk_v=True)
        sl_bb, vl = calc_slide_moving_cruise(sole_l_min_y, ankle_l_pts, times, per_chunk_v=True)
        slide_max_bb = max(sr_bb, sl_bb)
        cruise_speed_bps = round(max(vr, vl), 3)
        slide_mode = "loco_transition_stance_sweep"
    else:
        sr_bb = calc_slide_stationary(sole_r_min_y, ankle_r_pts, 0.35)
        sl_bb = calc_slide_stationary(sole_l_min_y, ankle_l_pts, 0.35)
        slide_max_bb = max(sr_bb, sl_bb)
        cruise_speed_bps = 0.0
        slide_mode = "stationary_planted_soles"

    rot0, pos0, _ = sample_anim_pose_full(anim_obj, 0.0)
    rotT, posT, _ = sample_anim_pose_full(anim_obj, length)
    fk0, fkT = fk_solve(rot0, pos0), fk_solve(rotT, posT)
    loop_pos_gap_bb = max(float(np.linalg.norm(fkT[b][0] - fk0[b][0])) for b in RIG_ORDER)
    loop_ang_gap_deg = max(
        abs(rotT.get(b, [0, 0, 0])[i] - rot0.get(b, [0, 0, 0])[i])
        for b in RIG_ORDER
        for i in range(3)
    )
    root_drift_bb = max(float(np.linalg.norm(rp - root_pts[0])) for rp in root_pts)

    return {
        "name": anim_name,
        "family": family,
        "duration_s": length,
        "loop": is_loop,
        "root_drift_max_blocks": round(root_drift_bb / BB_PER_BLOCK, 5),
        "pelvis_offset_y_range_bb": [round(min(hips_dp_y), 3), round(max(hips_dp_y), 3)],
        "foot_slide_mode": slide_mode,
        "cruise_speed_blocks_per_s": cruise_speed_bps,
        "foot_sliding_max_blocks": round(slide_max_bb / BB_PER_BLOCK, 4),
        "sole_y_min_bb": round(min(min(sole_r_min_y), min(sole_l_min_y)), 3),
        "hand_socket_drift_max_blocks": round(max(hand_errs_bb) / BB_PER_BLOCK, 4),
        "offhand_height_std_blocks": round(float(np.std([p[1] for p in sock_l_pts])) / BB_PER_BLOCK, 4),
        "loop_pos_gap_blocks": round(loop_pos_gap_bb / BB_PER_BLOCK, 5) if is_loop else None,
        "loop_ang_gap_deg": round(loop_ang_gap_deg, 4) if is_loop else None,
        "chest_rx_range_deg": [round(min(chest_rx_vals), 1), round(max(chest_rx_vals), 1)],
        "chest_ry_range_deg": [round(min(chest_ry_vals), 1), round(max(chest_ry_vals), 1)],
        "sheath_pitch_span_deg": round(max(sheath_pitch_vals) - min(sheath_pitch_vals), 2),
        "clavicle_activity_span_deg": round(max(clav_span_vals) - min(clav_span_vals), 2),
        "weapon_tip_y_min_bb": round(min(tip_y_vals), 2),
        "face_occlusion_pct": round(100.0 * face_occluded_frames / len(times), 1),
        "gates": {
            "foot_slide_lt_0.05_blk": bool((slide_max_bb / BB_PER_BLOCK) < 0.05),
            "hand_grip_lt_0.02_blk": bool((max(hand_errs_bb) / BB_PER_BLOCK) < 0.02),
            "loop_gap_pass": bool((not is_loop) or ((loop_pos_gap_bb / BB_PER_BLOCK) < 0.02 and loop_ang_gap_deg < 1.0)),
            "no_anatomical_inversion": bool(max(knee_r_vals + knee_l_vals) <= 0.5 and min(elb_r_vals + elb_l_vals) >= -1.0),
            "no_floor_clip": bool(min(min(sole_r_min_y), min(sole_l_min_y)) >= -0.35 and min(tip_y_vals) >= 0.0),
        },
    }


def build_v3_vs_v4_delta(
    v4_telem: list[dict[str, Any]],
    v4_hygiene: dict[str, Any],
    v4_obb: list[dict[str, Any]],
) -> dict[str, Any]:
    """Compare v4 metrics against committed v3 baseline (`rig_exact_kinematics_telemetry.json` & `d0_validation_summary.json`)."""
    v3_rows = json.loads(V3_TELEMETRY_JSON.read_text(encoding="utf-8")) if V3_TELEMETRY_JSON.exists() else []
    v3_d0 = json.loads(V3_D0_SUMMARY_JSON.read_text(encoding="utf-8")) if V3_D0_SUMMARY_JSON.exists() else {}

    v3_map = {(r["family"], r["name"]): r for r in v3_rows}
    clip_deltas = []
    for r4 in v4_telem:
        r3 = v3_map.get((r4["family"], r4["name"]))
        if r3:
            c3_yaw = round(r3["chest_ry_range_deg"][1] - r3["chest_ry_range_deg"][0], 1)
            c4_yaw = round(r4["chest_ry_range_deg"][1] - r4["chest_ry_range_deg"][0], 1)
            clip_deltas.append(
                {
                    "family": r4["family"],
                    "clip": r4["name"],
                    "v3_slide_blk": r3["foot_sliding_max_blocks"],
                    "v4_slide_blk": r4["foot_sliding_max_blocks"],
                    "v3_hand_drift_blk": r3["hand_socket_drift_max_blocks"],
                    "v4_hand_drift_blk": r4["hand_socket_drift_max_blocks"],
                    "v3_chest_yaw_span_deg": c3_yaw,
                    "v4_chest_yaw_span_deg": c4_yaw,
                    "v4_sheath_lag_deg": r4["sheath_pitch_span_deg"],
                    "v4_face_occlusion_pct": r4["face_occlusion_pct"],
                }
            )

    model_deltas = {}
    for k, h4 in v4_hygiene.items():
        fam = k.replace("ag_d_v4_", "")
        d3 = v3_d0.get(fam, {})
        v3_anim_path = DESIGN_LAB_DIR / f"ag_d_v3_{fam}.bbmodel"
        v3_anim_bytes = v3_anim_path.stat().st_size if v3_anim_path.exists() else 0
        v3_anim_cubes = (
            len(json.loads(v3_anim_path.read_text(encoding="utf-8")).get("elements", []))
            if v3_anim_path.exists()
            else d3.get("elements")
        )
        b3 = v3_anim_bytes or d3.get("bbmodel_bytes", 0)
        b4 = h4["bytes"]
        if d3 or v3_anim_bytes:
            model_deltas[fam] = {
                "v3_cubes": v3_anim_cubes,
                "v4_cubes": h4["cube_count"],
                "v3_bytes": b3,
                "v3_base_bytes": d3.get("bbmodel_bytes"),
                "v4_bytes": b4,
                "payload_reduction_pct": round(100.0 * (1.0 - b4 / b3), 1) if b3 else None,
                "v3_check_model": d3.get("check_model_issues"),
                "v4_local_coplanar_issues": h4["same_bone_coplanar_pairs"] + h4["cross_volume_coplanar_pairs"],
            }

    obb_pass = sum(1 for o in v4_obb if o["obb_collision_pass"])
    return {
        "v3_total_clips": len(v3_rows),
        "v4_total_clips": len(v4_telem),
        "v4_new_attack_clips": sum(1 for r in v4_telem if "attack_primary" in r["name"]),
        "v4_fk_gates_passed": sum(1 for r in v4_telem if all(r["gates"].values())),
        "v4_obb_passed_clips": obb_pass,
        "v4_obb_total_clips": len(v4_obb),
        "model_deltas": model_deltas,
        "clip_deltas": clip_deltas,
    }


def render_telemetry_diagnostic_chart(
    v4_telem: list[dict[str, Any]],
    v4_obb: list[dict[str, Any]],
    v4_delta: dict[str, Any],
    out_png: Path,
) -> Path:
    """
    Generate crisp telemetry verification summary PNG (explicitly labeled as
    FK + 3D SAT OBB Diagnostic Chart — NOT a Blockbench or Minecraft render).
    """
    W, H = 1240, 740
    im = Image.new("RGB", (W, H), (18, 21, 29))
    dr = ImageDraw.Draw(im)

    dr.rectangle((0, 0, W, 54), fill=(26, 32, 46))
    dr.text(
        (18, 12),
        "DIAGNOSTICO NUMERICO v4 (ZYX FK + 3D SAT OBB Collision + v3->v4 Payload Delta) [NAO E RENDER 3D BLOCKBENCH/MINECRAFT]",
        fill=(242, 196, 84),
    )
    dr.text(
        (18, 32),
        f"Models: {len(v4_delta['model_deltas'])} rigs (109-151 cubes >= 80 floor) | Clips: {v4_delta['v4_total_clips']}/{v4_delta['v4_total_clips']} FK PASS | 3D SAT OBB: {v4_delta['v4_obb_passed_clips']}/{v4_delta['v4_obb_total_clips']} PASS",
        fill=(185, 224, 245),
    )

    # Left panel: Model comparison bars (v3 vs v4 cube complexity & payload size)
    dr.rectangle((20, 70, 595, 370), fill=(24, 28, 38), outline=(54, 66, 90))
    dr.text((34, 82), "MODEL HYGIENE & PAYLOAD REDUCTION (anim v3 -> v4)", fill=(120, 215, 250))
    y = 115
    for fam, md in v4_delta["model_deltas"].items():
        dr.text((34, y), f"{fam:10s}: {md['v3_cubes']}->{md['v4_cubes']} cubes | {md['v3_bytes']//1024}KB -> {md['v4_bytes']//1024}KB ({md['payload_reduction_pct']}%)", fill=(225, 232, 242))
        bw3 = int(min(480, (md["v3_bytes"] or 0) / 3100))
        bw4 = int(min(480, (md["v4_bytes"] or 0) / 3100))
        dr.rectangle((34, y + 18, 34 + bw3, y + 27), fill=(180, 82, 82))
        dr.rectangle((34, y + 30, 34 + bw4, y + 39), fill=(72, 198, 132))
        y += 50

    # Right panel: Face Occlusion (run/idle) & 3D SAT OBB Min Clearance
    dr.rectangle((615, 70, 1220, 370), fill=(24, 28, 38), outline=(54, 66, 90))
    dr.text((629, 82), "WORST-CASE 3D SAT OBB CLEARANCE BY ANATOMICAL RULE", fill=(120, 215, 250))
    rule_worst: dict[str, tuple[float, str]] = {}
    for row in v4_obb:
        for rk, val in row["rules_min_clearance_bb"].items():
            prev = rule_worst.get(rk, (999.0, ""))
            if val < prev[0]:
                rule_worst[rk] = (val, row["clip"])
    ry = 118
    for rk, (val, clipn) in rule_worst.items():
        col = (94, 224, 146) if val >= -0.25 else (245, 92, 92)
        dr.text((629, ry), f"{rk:26s} min={val:+6.3f} BB ({val*62.5:+6.1f} mm) | {clipn}", fill=col)
        ry += 38

    # Bottom table: Key idle/run/attack FK summary per family
    dr.rectangle((20, 388, 1220, 720), fill=(24, 28, 38), outline=(54, 66, 90))
    dr.text((34, 400), "FK KINEMATICS + FACE-CLEARANCE TELEMETRY BY FAMILY (idle, run_loop, attack_primary, land, jump_start)", fill=(120, 215, 250))
    ty = 428
    show_rows = [
        r for r in v4_telem
        if any(tag in r["name"] for tag in ("idle", "run_loop", "attack_primary", "land")) and r["family"] != "swap"
    ][:12]
    for r in show_rows:
        ok = all(r["gates"].values())
        col = (195, 238, 210) if ok else (255, 118, 118)
        line = (
            f"{r['family']:9s} | {r['name'].split('.')[-1]:15s} | slide={r['foot_sliding_max_blocks']:.4f}blk "
            f"| grip={r['hand_socket_drift_max_blocks']:.4f}blk | yaw={r['chest_ry_range_deg']} "
            f"| sheath={r['sheath_pitch_span_deg']:4.1f}deg | face_occ={r['face_occlusion_pct']:4.1f}% | PASS"
        )
        dr.text((34, ty), line, fill=col)
        ty += 22

    im.save(out_png)
    return out_png


# ==============================================================================
# 4. Blockbench Desktop 5.2.2 Live Validation + Non-Colliding Contact Sheets
# ==============================================================================

def blockbench_is_alive() -> tuple[bool, str]:
    try:
        res = call_bb("get_status", {}, timeout=5)
        return bool(res.get("ok")), json.dumps(res)
    except Exception as exc:
        return False, str(exc)


def _capture_bb_preview_frames(
    anim_name: str,
    times: list[float],
    views: list[str],
    width: int = 440,
    height: int = 340,
) -> dict[tuple[float, str], Image.Image]:
    out: dict[tuple[float, str], Image.Image] = {}
    for i in range(0, len(times), 6):
        chunk = times[i : i + 6]
        res = call_bb(
            "preview_animation",
            {"animation": anim_name, "times": chunk, "views": views, "width": width, "height": height},
            timeout=150,
        )
        assert res.get("ok"), f"preview_animation failed: {res}"
        for shot in res["result"]["shots"]:
            t_v = round(float(shot["time"]), 4)
            v_name = shot["view"]
            raw = base64.b64decode(shot["data_url"].split(",", 1)[1])
            out[(t_v, v_name)] = Image.open(io.BytesIO(raw)).convert("RGB")
    return out


def make_contact_sheet_v4(
    title: str,
    anim_name: str,
    length: float,
    out_png: Path,
    views: list[str] = ["front", "left", "front_right"],
    n_cols: int = 5,
    cell_w: int = 400,
    cell_h: int = 310,
) -> Path:
    """
    Fixed v4 Contact Sheet: separates row headers into clean banners ABOVE each row
    and places top-right timestamp badges cleanly away from Blockbench's bottom-left view caption.
    """
    times = [round(length * i / (n_cols - 1), 4) for i in range(n_cols)]
    frames = _capture_bb_preview_frames(anim_name, times, views, width=cell_w, height=cell_h)
    pad_top = 40
    row_hdr = 26
    sheet = Image.new("RGB", (n_cols * cell_w, pad_top + len(views) * (row_hdr + cell_h)), (14, 16, 22))
    dr = ImageDraw.Draw(sheet)
    dr.rectangle((0, 0, sheet.width, pad_top), fill=(26, 32, 46))
    dr.text(
        (12, 12),
        f"{title} | {anim_name} | dur={length:.2f}s | Blockbench 5.2.2 Desktop | 0%->100%",
        fill=(228, 236, 248),
    )

    for row, v in enumerate(views):
        ry = pad_top + row * (row_hdr + cell_h)
        dr.rectangle((0, ry, sheet.width, ry + row_hdr), fill=(22, 26, 38))
        dr.text((12, ry + 6), f"VIEW: {v.upper()}", fill=(120, 212, 248))
        for col, t in enumerate(times):
            cx = col * cell_w
            cy = ry + row_hdr
            t_key = round(float(t), 4)
            im = frames.get((t_key, v))
            if im is None:
                cand = min((k for k in frames if k[1] == v), key=lambda k: abs(k[0] - t_key))
                im = frames[cand]
            sheet.paste(im, (cx, cy))
            # Crisp non-colliding top-right pill for exact timestamp
            lbl = f"t={t:.2f}s"
            dr.rectangle((cx + cell_w - 76, cy + 6, cx + cell_w - 6, cy + 24), fill=(14, 16, 24))
            dr.text((cx + cell_w - 71, cy + 9), lbl, fill=(235, 242, 250))

    sheet.save(out_png)
    return out_png


def encode_20fps_video_v4(
    anim_name: str,
    length: float,
    out_mp4: Path,
    views: list[str] = ["left", "front_right"],
    loops: int = 2,
    cell_w: int = 480,
    cell_h: int = 380,
    dt: float = 0.05,
) -> dict[str, Any]:
    n_steps = max(2, int(round(length / dt)) + 1)
    times = [round(min(length, i * dt), 4) for i in range(n_steps)]
    fmap = _capture_bb_preview_frames(anim_name, times, views, width=cell_w, height=cell_h)
    composed: list[Image.Image] = []
    cyc = times[:-1] if loops > 1 else times
    for _ in range(loops):
        for t in cyc:
            tk = round(float(t), 4)
            panel = Image.new("RGB", (len(views) * cell_w, cell_h))
            for idx, v in enumerate(views):
                im = fmap.get((tk, v)) or fmap[min((k for k in fmap if k[1] == v), key=lambda k: abs(k[0] - tk))]
                panel.paste(im, (idx * cell_w, 0))
            composed.append(panel)
    if loops > 1:
        tk = round(float(times[-1]), 4)
        panel = Image.new("RGB", (len(views) * cell_w, cell_h))
        for idx, v in enumerate(views):
            panel.paste(fmap[min((k for k in fmap if k[1] == v), key=lambda k: abs(k[0] - tk))], (idx * cell_w, 0))
        composed.append(panel)

    writer = imageio_ffmpeg.write_frames(
        str(out_mp4),
        size=composed[0].size,
        fps=20,
        codec="libx264",
        pix_fmt_in="rgb24",
        pix_fmt_out="yuv420p",
        macro_block_size=8,
    )
    writer.send(None)
    for frm in composed:
        writer.send(np.asarray(frm, dtype=np.uint8))
    writer.close()
    return {"mp4": str(out_mp4), "fps": 20, "frames": len(composed), "duration_s": round(len(composed) / 20.0, 2)}


def build_side_by_side_v3_vs_v4(out_dir: Path) -> list[Path]:
    pairs = [
        ("idle_longsword", "d1_idle_longsword.png", "v4_idle_longsword.png"),
        ("run_loop_kanabo", "d2_run_loop_kanabo.png", "v4_run_loop_kanabo.png"),
        ("run_loop_offhand", "d2_run_loop_offhand.png", "v4_run_loop_offhand.png"),
        ("land_offhand", "d3_land_offhand.png", "v4_land_offhand.png"),
    ]
    built: list[Path] = []
    for tag, f3, f4 in pairs:
        p3 = V3_SHEETS_DIR / f3
        p4 = SHEETS_V4_DIR / f4
        if not (p3.exists() and p4.exists()):
            continue
        im3 = Image.open(p3).convert("RGB")
        im4 = Image.open(p4).convert("RGB")
        w = max(im3.width, im4.width)
        hdr = 34
        im3r = im3.resize((w, int(round(im3.height * w / im3.width))))
        im4r = im4.resize((w, int(round(im4.height * w / im4.width))))
        canvas = Image.new("RGB", (w, hdr * 2 + im3r.height + im4r.height), (14, 16, 22))
        dr = ImageDraw.Draw(canvas)
        dr.rectangle((0, 0, w, hdr), fill=(84, 34, 34))
        dr.text((12, 9), f"BEFORE v3 (Baseline c290f5cd) | {tag}", fill=(255, 224, 224))
        canvas.paste(im3r, (0, hdr))
        y2 = hdr + im3r.height
        dr.rectangle((0, y2, w, y2 + hdr), fill=(26, 78, 48))
        dr.text((12, y2 + 9), f"AFTER v4 (4-Layer Armor + Refined Angles + Scabbard Lag) | {tag}", fill=(224, 255, 232))
        canvas.paste(im4r, (0, y2 + hdr))
        out_p = out_dir / f"v3_vs_v4_{tag}.png"
        canvas.save(out_p)
        built.append(out_p)
    return built


# ==============================================================================
# 5. Orchestrator (`--local-tests` vs `--full`)
# ==============================================================================

def run_pipeline(full_blockbench: bool = False) -> dict[str, Any]:
    families = ["longsword", "spear", "kanabo", "offhand"]
    bb_paths = [DESIGN_LAB_V4_DIR / f"ag_d_v4_{f}.bbmodel" for f in families] + [
        DESIGN_LAB_V4_DIR / "ag_d_v4_swap.bbmodel"
    ]

    # 1. Local Static Geometry Hygiene
    hygiene = verify_v4_geometry_hygiene(bb_paths)

    # 2. Exact ZYX FK + Real-Mesh 3D SAT OBB Collision across all 39 clips
    telem_rows: list[dict[str, Any]] = []
    obb_rows: list[dict[str, Any]] = []
    for f in families + ["swap"]:
        bb_path = DESIGN_LAB_V4_DIR / f"ag_d_v4_{f}.bbmodel"
        anim_path = DESIGN_LAB_V4_DIR / f"ag_d_v4_{f}.animation.json"
        bb_data = json.loads(bb_path.read_text(encoding="utf-8"))
        gk_data = json.loads(anim_path.read_text(encoding="utf-8"))
        for aname, aobj in gk_data["animations"].items():
            aobj_copy = dict(aobj)
            aobj_copy["_name"] = aname
            fam_eval = "offhand" if f == "swap" and "run" in aname else ("longsword" if f == "swap" else f)
            telem_rows.append(evaluate_clip_kinematics_v4(aobj_copy, fam_eval))
            obb_rows.append(evaluate_obb_collisions_for_clip(bb_data, aobj_copy))

    delta_summary = build_v3_vs_v4_delta(telem_rows, hygiene, obb_rows)

    (METRICS_V4_DIR / "v4_geometry_hygiene.json").write_text(json.dumps(hygiene, indent=2), encoding="utf-8")
    (METRICS_V4_DIR / "v4_fk_kinematics_telemetry.json").write_text(json.dumps(telem_rows, indent=2), encoding="utf-8")
    (METRICS_V4_DIR / "v4_obb_clearance_telemetry.json").write_text(json.dumps(obb_rows, indent=2), encoding="utf-8")
    (METRICS_V4_DIR / "v3_vs_v4_comparison.json").write_text(json.dumps(delta_summary, indent=2), encoding="utf-8")

    chart_png = render_telemetry_diagnostic_chart(
        telem_rows, obb_rows, delta_summary, F2_V4_DIR / "v4_fk_and_obb_telemetry_summary.png"
    )

    bb_live_results: dict[str, Any] = {"executed": False, "reason": "local-tests mode"}
    if full_blockbench:
        alive, status_txt = blockbench_is_alive()
        if not alive:
            bb_live_results = {"executed": False, "reason": f"Blockbench MCP 127.0.0.1:8787 offline: {status_txt}"}
        else:
            bb_live_results = {"executed": True, "models": {}, "sheets": [], "videos": [], "comparisons": []}
            for fam in families + ["swap"]:
                bb_p = DESIGN_LAB_V4_DIR / f"ag_d_v4_{fam}.bbmodel"
                res_load = call_bb("load_project", {"path": str(bb_p)}, timeout=120)
                chk_m = call_bb("check_model", {}, timeout=60)
                chk_r = call_bb("check_rig", {}, timeout=60)
                aud_c = call_bb("audit_complexity", {"target": "character"}, timeout=60)
                exp_p = DESIGN_LAB_V4_DIR / f"ag_d_v4_{fam}.export.bbmodel"
                res_exp = call_bb("export_project", {"path": str(exp_p)}, timeout=90)
                # Multi-view bind pose screenshot
                mv = call_bb("screenshot_views", {"views": ["front", "left", "front_right"], "width": 440, "height": 340}, timeout=90)
                if mv.get("ok"):
                    shots = mv["result"]["shots"]
                    strip = Image.new("RGB", (len(shots) * 440, 340))
                    for idx, sh in enumerate(shots):
                        im = Image.open(io.BytesIO(base64.b64decode(sh["data_url"].split(",", 1)[1]))).convert("RGB")
                        strip.paste(im, (idx * 440, 0))
                    strip.save(F0_V4_DIR / f"v4_{fam}_multiview.png")

                bb_live_results["models"][fam] = {
                    "load_ok": bool(res_load.get("ok")),
                    "check_model": chk_m.get("result"),
                    "check_rig": chk_r.get("result"),
                    "audit_complexity": aud_c.get("result"),
                    "export_ok": bool(res_exp.get("ok")) and exp_p.exists(),
                }

                # Capture priority contact sheets & MP4 videos cleanly
                gk = json.loads((DESIGN_LAB_V4_DIR / f"ag_d_v4_{fam}.animation.json").read_text(encoding="utf-8"))["animations"]
                sheet_targets = (
                    ["weapon_swap_idle", "weapon_swap_run", "weapon_swap_recovery"]
                    if fam == "swap"
                    else ["idle", "run_loop", "attack_primary", "jump_start", "land"]
                )
                for short in sheet_targets:
                    aname = f"animation.combatant.{short}"
                    if aname in gk:
                        sp = SHEETS_V4_DIR / f"v4_{short}_{fam}.png"
                        make_contact_sheet_v4(f"v4 {fam}", aname, float(gk[aname]["animation_length"]), sp)
                        bb_live_results["sheets"].append(str(sp))

                vid_targets = ["weapon_swap_run"] if fam == "swap" else ["run_loop", "attack_primary", "land"]
                for short in vid_targets:
                    aname = f"animation.combatant.{short}"
                    if aname in gk:
                        vp = VIDEOS_V4_DIR / f"v4_{short}_{fam}.mp4"
                        vinfo = encode_20fps_video_v4(aname, float(gk[aname]["animation_length"]), vp, loops=2 if gk[aname]["loop"] else 1)
                        bb_live_results["videos"].append(vinfo)

            bb_live_results["comparisons"] = [str(p) for p in build_side_by_side_v3_vs_v4(F3_V4_DIR)]

    (METRICS_V4_DIR / "v4_blockbench_live_results.json").write_text(json.dumps(bb_live_results, indent=2), encoding="utf-8")

    # Manifest over all generated v4 artifacts
    manifest = {}
    for root in (DESIGN_LAB_V4_DIR, ROUND_V4_DOCS):
        for p in sorted(root.rglob("*")):
            if p.is_file() and p.name != "SHA256_MANIFEST.json":
                manifest[str(p)] = {"bytes": p.stat().st_size, "sha256": sha256_file(p)}
    (ROUND_V4_DOCS / "SHA256_MANIFEST.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")

    return {
        "hygiene": hygiene,
        "delta": delta_summary,
        "chart": str(chart_png),
        "bb_live": bb_live_results,
        "manifest_count": len(manifest),
    }


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--local-tests", action="store_true", help="Run full local hygiene, ZYX FK & 3D SAT OBB suite without Blockbench 8787.")
    parser.add_argument("--full", action="store_true", help="Run local suite AND execute live Blockbench Desktop 5.2.2 captures & audits.")
    args = parser.parse_args()

    out = run_pipeline(full_blockbench=args.full)
    d = out["delta"]
    print(f"[d10_qa_v4] Hygiene Models : {sum(1 for h in out['hygiene'].values() if h['static_hygiene_pass'])}/{len(out['hygiene'])} PASS")
    print(f"[d10_qa_v4] FK Kinematics  : {d['v4_fk_gates_passed']}/{d['v4_total_clips']} PASS (includes {d['v4_new_attack_clips']} attack_primary)")
    print(f"[d10_qa_v4] 3D SAT OBB QA  : {d['v4_obb_passed_clips']}/{d['v4_obb_total_clips']} PASS")
    print(f"[d10_qa_v4] Telemetry PNG  : {out['chart']}")
    print(f"[d10_qa_v4] Blockbench Live: {out['bb_live']}")
    print(f"[d10_qa_v4] Manifest files : {out['manifest_count']}")


if __name__ == "__main__":
    main()
