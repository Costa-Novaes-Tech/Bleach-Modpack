"""
D18 Motion Engine v11 (`ag_d_v11_spear`):
Preserves ALL 13 passing clips from `ag_d_v10_spear` bit-exact (`guard_idle`, `C1..C4`, `2->4`,
`run_start`, `run_loop`, `run_stop`, `spear_run_chain_preview`, `jump_start`, `fall_loop`, `land`),
and fixes ONLY the 2 confirmed grounded foot-slide defects found in the Gate Visual 1 audit:
1. `spear_combo_5_overhead_slam` (ticks 16..18 forward lunge & ticks 22..24 recovery):
   Instead of dragging `ankle_l_base` along `y=1.5 BB` while grounded, cleanly lifts the stepping
   foot (`+1.45 BB` forward lunge, `+1.35 BB` recovery step back, `+0.95 BB` right settle step)
   while keeping the support foot firmly planted and preserving the exact `v9/v10` slam impact,
   torso/weapon poses, `0` OBB hits, and `C4->C5` / `C5->Guard` seams.
2. `spear_combo_1_to_5_preview` (return-to-guard segment `5.30..5.80s`, ticks 107..115):
   Replaces raw Euler-lerped legs (which slid the right sole up to `0.1013 blk/tk`) with alternating
   planted/lifted IK step recovery (`j=1..5` right steps cleanly onto `guard0`; `j=6..9` left steps
   cleanly onto `guard0`) matching exact `guard_idle[0]` at `5.80s`.
"""

from __future__ import annotations

import copy
import json
import math
from typing import Any

import numpy as np

from d9_rig_and_weapons import fk_solve, rot_zyx_matrix
from d10_motion_v4 import (
    inject_anims_into_bbmodel_v4,
    lerp_angle_dict,
    smoothstep01,
)
from d12_motion_spear_v6 import (
    _extract_frames_from_v4_dict,
    _solve_grounded_stance_v6,
    unwrap_frames,
)
from d13_motion_spear_v7 import (
    _frames_to_anim_dict_v7_exact,
    _solve_spear_2h_coupled_v7,
)
from d16_motion_spear_v10 import (
    GUARD_AIM_WORLD,
    _solve_legs_grounded_step_v10,
    build_spear_combo_1_thrust_v10,
    build_spear_guard_idle_v10,
)
from d18_rig_spear_v11 import (
    DESIGN_LAB_V11_DIR,
    V10_ANIM_PATH,
    V10_BBMODEL_PATH,
    build_spear_combatant_v11_bbmodel,
)

PRESERVED_V10_CLIPS = (
    "animation.combatant.spear_guard_idle",
    "animation.combatant.spear_combo_1_thrust",
    "animation.combatant.spear_combo_2_spin_downcut",
    "animation.combatant.spear_combo_3_rising_cut",
    "animation.combatant.spear_combo_4_tornado",
    "animation.combatant.spear_combo_2_to_4_preview",
    "animation.combatant.run_start",
    "animation.combatant.run_loop",
    "animation.combatant.run_stop",
    "animation.combatant.spear_run_chain_preview",
    "animation.combatant.jump_start",
    "animation.combatant.fall_loop",
    "animation.combatant.land",
)


def build_spear_combo_5_overhead_slam_v11(
    duration: float = 1.40,
    n_frames: int = 29,
    yaw_offset: float = 0.0,
    c4_end_pose: tuple[float, dict[str, list[float]], dict[str, list[float]]] | None = None,
) -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    """
    Preserves exact v9/v10 Combo 5 torso, weapon trajectory, slam impact, and 0 OBB hits,
    with real single-foot stance + lifted step arcs eliminating grounded sole slide (`< 0.01 blk`).
    """
    if c4_end_pose is None:
        v10_anims = json.loads(V10_ANIM_PATH.read_text(encoding="utf-8"))["animations"]
        c4_end_pose = _extract_frames_from_v4_dict(v10_anims["animation.combatant.spear_combo_4_tornado"])[-1]

    frames = []
    # Fixed anchor coordinates matching C4 finish -> Slam stomp -> Balanced exit
    L_ANCHOR_WIDE = np.array([-3.8, 1.5, -3.8])
    R_ANCHOR_WIDE = np.array([+4.0, 1.5, +2.6])
    L_ANCHOR_LUNGE = np.array([-3.8, 1.5, -6.4])
    L_EXIT = np.array([-2.6, 1.5, -2.6])
    R_EXIT = np.array([+2.8, 1.5, +2.2])

    for i in range(n_frames):
        t = round(i * (duration / (n_frames - 1)), 4)

        if t <= 0.25 + 1e-6:
            # Beat 1 (ticks 0..5): Settle cleanly into wide overhead gather stance
            a = smoothstep01(t / 0.25)
            hips_dp_loc = np.array([0.0, -1.70 - 0.15 * a, -0.8 * a])
            hips_ry = yaw_offset - 6.0 * a
            chest_ry = -16.0 + 6.0 * a
            chest_rx = -4.0 + 2.0 * a
            # Right foot stays planted (+3.8 -> +4.0 only slight pivot); left lifts lightly 0.90 BB on settle step
            l_lift = 0.90 * math.sin(a * math.pi)
            ankle_l_base = np.array([-3.6 - 0.2 * a, 1.5 + l_lift, -3.2 - 0.6 * a])
            ankle_r_base = R_ANCHOR_WIDE.copy() if t >= 0.05 else np.array([+3.8, 1.5, +2.6])
            if 0 < i < 5:
                ankle_r_base = np.array([+3.8 + 0.2 * a, 1.5 + 0.55 * math.sin(a * math.pi), +2.6])
            palm_ch = np.array([6.2 - 0.8 * a, -1.3 + 1.7 * a, -3.2 + 0.3 * a])
            aim_yaw = np.array([-0.52 + 0.02 * a, 0.14 + 0.20 * a, -0.84 + 0.04 * a])
        elif t <= 0.60 + 1e-6:
            # Beat 2 (ticks 6..12): Planted lift overhead (`C5_apex_high`)
            a = smoothstep01((t - 0.25) / 0.35)
            hips_dp_loc = np.array([0.0, -1.85 + 0.65 * a, -0.8 - 0.8 * a])
            hips_ry = yaw_offset - 6.0
            chest_ry = -10.0
            chest_rx = -2.0 + 4.0 * a
            ankle_l_base = L_ANCHOR_WIDE.copy()
            ankle_r_base = R_ANCHOR_WIDE.copy()
            palm_ch = np.array([5.4, 0.4 + 1.4 * a, -2.9 - 0.1 * a])
            aim_yaw = np.array([-0.50, 0.34 + 0.20 * a, -0.80 + 0.13 * a])
        elif t <= 0.75 + 1e-6:
            # Beat 3 (ticks 13..15): Apex hold with both feet firmly planted
            a = smoothstep01((t - 0.60) / 0.15)
            hips_dp_loc = np.array([0.0, -1.20 - 0.20 * a, -1.6 - 0.2 * a])
            hips_ry = yaw_offset - 6.0 + 2.0 * a
            chest_ry = -10.0
            chest_rx = 2.0 - 2.0 * a
            ankle_l_base = L_ANCHOR_WIDE.copy()
            ankle_r_base = R_ANCHOR_WIDE.copy()
            palm_ch = np.array([5.4, 1.8, -3.0])
            aim_yaw = np.array([-0.50, 0.54 - 0.02 * a, -0.67 - 0.02 * a])
        elif t <= 1.05 + 1e-6:
            # Beat 4 (ticks 16..21): Forward lunge step (left foot LIFTS cleanly over floor!) -> stomp impact (`t=0.95s`)
            a = smoothstep01((t - 0.75) / 0.20) if t <= 0.95 + 1e-6 else 1.0
            shock = math.sin(((t - 0.95) / 0.10) * math.pi) if t >= 0.95 else 0.0
            hips_dp_loc = np.array([0.0, -1.40 - 0.85 * a - 0.10 * shock, -1.8 - 5.6 * a])
            hips_ry = yaw_offset - 4.0 + 2.0 * a
            chest_ry = -10.0
            chest_rx = -24.0 * a - 1.5 * shock
            l_lift = 1.45 * math.sin(a * math.pi) if t < 0.95 - 1e-6 else 0.0
            ankle_l_base = L_ANCHOR_LUNGE * a + L_ANCHOR_WIDE * (1.0 - a) + np.array([0.0, l_lift, 0.0])
            ankle_r_base = R_ANCHOR_WIDE.copy()
            palm_ch = np.array([5.4 + 0.4 * a, 1.8 - 2.8 * a, -3.0 + 0.6 * a])
            aim_yaw = np.array([-0.50 - 0.10 * a, 0.52 - 0.86 * a + 0.015 * shock, -0.69 - 0.03 * a])
        elif t <= 1.25 + 1e-6:
            # Beat 5a (ticks 22..25): Right foot stays planted at [+4.0, 2.6]; Left foot LIFTS (`+1.35 BB`) stepping back to [-2.6, -2.6]!
            a = smoothstep01((t - 1.05) / 0.20)
            ar = a ** 0.6
            hips_dp_loc = np.array([0.0, -2.25 + 0.45 * ar, -7.4 + 4.6 * a])
            hips_ry = yaw_offset - 2.0 - 2.0 * a
            chest_ry = -10.0 + 4.0 * a
            chest_rx = -24.0 + 14.0 * ar
            l_lift = 1.35 * math.sin(a * math.pi)
            ankle_l_base = L_ANCHOR_LUNGE * (1.0 - a) + L_EXIT * a + np.array([0.0, l_lift, 0.0])
            ankle_r_base = R_ANCHOR_WIDE.copy()
            palm_ch = np.array([5.8 - 0.4 * a, -1.0 - 0.4 * a, -2.4 - 0.2 * a])
            aim_yaw = np.array([-0.60 + 0.06 * a, -0.34 + 0.44 * ar, -0.72 - 0.12 * a])
        else:
            # Beat 5b (ticks 26..28): Left foot planted at [-2.6, -2.6]; Right foot takes crisp lifted step (+0.95 BB) to [+2.8, +2.2]!
            a = smoothstep01((t - 1.25) / 0.15)
            hips_dp_loc = np.array([0.0, -1.80 + 0.55 * a, -2.8 * (1.0 - a)])
            hips_ry = yaw_offset - 4.0 - 4.0 * a
            chest_ry = -6.0 - 4.0 * a
            chest_rx = -10.0 + 8.0 * a
            ankle_l_base = L_EXIT.copy()
            r_lift = 0.95 * math.sin(a * math.pi)
            ankle_r_base = R_ANCHOR_WIDE * (1.0 - a) + R_EXIT * a + np.array([0.0, r_lift, 0.0])
            palm_ch = np.array([5.4 + 0.2 * a, -1.4 - 0.2 * a, -2.6 - 0.2 * a])
            aim_yaw = np.array([-0.54 + 0.08 * a, 0.10 + 0.18 * a, -0.84 - 0.01 * a])

        R_off = rot_zyx_matrix(0.0, yaw_offset, 0.0)
        # Keep stationary foot world coords locked to yaw_offset (no micro yaw drag while feet are planted!)
        ankle_l_w = R_off @ ankle_l_base
        ankle_r_w = R_off @ ankle_r_base
        r, p = _solve_grounded_stance_v6(
            hips_rot=[-2.0, hips_ry, 0.0],
            hips_dp=R_off @ hips_dp_loc,
            ankle_l_world=ankle_l_w,
            ankle_r_world=ankle_r_w,
        )
        # Keep foot yaw flat along world facing so ball_center doesn't yaw-scrub while planted
        if i > 0:
            r["foot_left"][1] = round(float(-0.0 * hips_ry), 3)
            r["foot_right"][1] = round(float(-0.0 * hips_ry), 3)

        r["spine"] = [round(0.35 * chest_rx, 3), round(0.35 * chest_ry, 3), 0.0]
        r["chest"] = [round(chest_rx, 3), round(chest_ry, 3), 0.0]
        r["neck"] = [round(-0.35 * chest_rx, 3), round(-0.4 * chest_ry, 3), 0.0]
        r["head"] = [round(-0.55 * chest_rx, 3), round(-0.6 * chest_ry, 3), 0.0]
        r["shoulder_right"] = [2.0, 12.0, 4.0]
        r["shoulder_left"] = [1.0, -16.0, -4.0]
        fk0 = fk_solve(r, p)
        p_ch, R_ch = fk0["chest"]
        R_yaw = rot_zyx_matrix(0.0, hips_ry + 0.35 * chest_ry + chest_ry, 0.0)
        _solve_spear_2h_coupled_v7(r, p, p_ch + R_ch @ palm_ch, R_yaw @ aim_yaw, roll_deg=-10.0)
        frames.append((t, r, p))

    if abs(yaw_offset) < 1e-6:
        c4_start_r = copy.deepcopy(c4_end_pose[1])
        if c4_start_r["hips"][1] > 180.0:
            c4_start_r["hips"][1] -= 360.0
        frames[0] = (0.0, c4_start_r, copy.deepcopy(c4_end_pose[2]))
    return unwrap_frames(frames)


def build_spear_combo_1_to_5_preview_v11() -> list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]:
    """
    Continuous `1->5->Guarda` preview (116 ticks = 5.80s):
    Uses v10 C1..C4 + fixed v11 C5 (`yaw_offset=+360`) + anchored alternating step recovery (`5.30..5.80s`)
    so BOTH `combo_5` AND return-to-guard keep foot slide `< 0.03 blk` (`0` OBB hits).
    """
    v10_anims = json.loads(V10_ANIM_PATH.read_text(encoding="utf-8"))["animations"]
    c1 = build_spear_combo_1_thrust_v10(0.80, 17, end_to_attack2_gather=True)
    c2 = _extract_frames_from_v4_dict(v10_anims["animation.combatant.spear_combo_2_spin_downcut"])
    c3 = _extract_frames_from_v4_dict(v10_anims["animation.combatant.spear_combo_3_rising_cut"])
    c4 = _extract_frames_from_v4_dict(v10_anims["animation.combatant.spear_combo_4_tornado"])
    c5 = build_spear_combo_5_overhead_slam_v11(1.40, 29, yaw_offset=360.0, c4_end_pose=c4[-1])
    guard0 = build_spear_guard_idle_v10(2.00, 41)[0]

    combined: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]] = []
    t_off = 0.0
    for seg, seg_len in [(c1, 0.80), (c2, 1.20), (c3, 0.90), (c4, 1.00), (c5, 1.40)]:
        for idx, (lt, r, p) in enumerate(seg):
            if idx == 0 and combined:
                continue
            combined.append((round(t_off + lt, 4), copy.deepcopy(r), copy.deepcopy(p)))
        t_off = round(t_off + seg_len, 4)

    # Clean 0.50s return (`j=1..10`, `5.35..5.80s`) with anchored/lifted alternating feet!
    last_r, last_p = copy.deepcopy(c5[-1][1]), copy.deepcopy(c5[-1][2])
    tgt_r = copy.deepcopy(guard0[1])
    tgt_r["hips"][1] = float(guard0[1]["hips"][1]) + 360.0
    tgt_p = copy.deepcopy(guard0[2])

    fk_last = fk_solve(last_r, last_p)
    fk_tgt = fk_solve(tgt_r, tgt_p)
    ank_l_start = fk_last["foot_left"][0].copy(); ank_l_start[1] = 1.5
    ank_r_start = fk_last["foot_right"][0].copy(); ank_r_start[1] = 1.5
    ank_l_end = fk_tgt["foot_left"][0].copy(); ank_l_end[1] = 1.5
    ank_r_end = fk_tgt["foot_right"][0].copy(); ank_r_end[1] = 1.5

    for j in range(1, 11):
        lt = round(t_off + j * 0.05, 4)
        if j == 10:
            combined.append((lt, copy.deepcopy(tgt_r), copy.deepcopy(tgt_p)))
            continue

        a = smoothstep01(j / 10.0)
        rr = lerp_angle_dict(last_r, tgt_r, a)
        pp = {"hips": [last_p["hips"][k] * (1.0 - a) + tgt_p["hips"][k] * a for k in range(3)]}

        if j <= 5:
            # Half 1 (j=1..5): Left stays firmly anchored at C5 exit; Right lifts (`+0.95 BB`) into exact guard0 R!
            s_r = smoothstep01(j / 5.0)
            lift_r = 0.95 * math.sin((j / 5.0) * math.pi)
            cur_ank_l = ank_l_start
            cur_ank_r = ank_r_start * (1.0 - s_r) + ank_r_end * s_r + np.array([0.0, lift_r, 0.0])
        else:
            # Half 2 (j=6..9): Right stays firmly anchored at guard0 R; Left lifts (`+0.95 BB`) into exact guard0 L!
            s_l = smoothstep01((j - 5) / 5.0)
            lift_l = 0.95 * math.sin(((j - 5) / 5.0) * math.pi)
            cur_ank_l = ank_l_start * (1.0 - s_l) + ank_l_end * s_l + np.array([0.0, lift_l, 0.0])
            cur_ank_r = ank_r_end

        _solve_legs_grounded_step_v10(rr, pp, ankle_l_tgt=cur_ank_l, ankle_r_tgt=cur_ank_r)

        fk_b = fk_solve(rr, pp)
        p_ch, R_ch = fk_b["chest"]
        palm_loc = np.array([5.65 - 0.10 * a, -1.30 + 0.25 * a, -3.20 + 0.10 * a])
        _solve_spear_2h_coupled_v7(rr, pp, p_ch + R_ch @ palm_loc, GUARD_AIM_WORLD.copy(), roll_deg=-10.0)
        combined.append((lt, rr, pp))

    return unwrap_frames(combined)


def generate_all_spear_animations_v11() -> tuple[dict[str, Any], dict[str, Any]]:
    v10_doc = json.loads(V10_ANIM_PATH.read_text(encoding="utf-8"))
    v10_anims = v10_doc["animations"]
    v10_bb = json.loads(V10_BBMODEL_PATH.read_text(encoding="utf-8"))
    v10_bb_by_name = {a["name"]: a for a in v10_bb.get("animations", [])}

    def _preserved(full_name: str) -> tuple[dict[str, Any], dict[str, Any]]:
        return copy.deepcopy(v10_anims[full_name]), copy.deepcopy(v10_bb_by_name[full_name])

    def _built(full_name: str, length: float, loop: bool, frames: list[tuple[float, dict[str, list[float]], dict[str, list[float]]]]) -> tuple[dict[str, Any], dict[str, Any]]:
        ad = _frames_to_anim_dict_v7_exact(full_name, length, loop, frames)
        g = {"animation_length": length, "loop": loop, "bones": ad["bones"]}
        return g, ad

    c5_frames = build_spear_combo_5_overhead_slam_v11(1.40, 29)
    c1_5_frames = build_spear_combo_1_to_5_preview_v11()

    ordered_names = [
        "animation.combatant.spear_guard_idle",
        "animation.combatant.spear_combo_1_thrust",
        "animation.combatant.spear_combo_2_spin_downcut",
        "animation.combatant.spear_combo_3_rising_cut",
        "animation.combatant.spear_combo_4_tornado",
        "animation.combatant.spear_combo_5_overhead_slam",
        "animation.combatant.spear_combo_2_to_4_preview",
        "animation.combatant.spear_combo_1_to_5_preview",
        "animation.combatant.run_start",
        "animation.combatant.run_loop",
        "animation.combatant.run_stop",
        "animation.combatant.spear_run_chain_preview",
        "animation.combatant.jump_start",
        "animation.combatant.fall_loop",
        "animation.combatant.land",
    ]

    entries = []
    for name in ordered_names:
        if name == "animation.combatant.spear_combo_5_overhead_slam":
            entries.append((name, *_built(name, 1.40, False, c5_frames)))
        elif name == "animation.combatant.spear_combo_1_to_5_preview":
            entries.append((name, *_built(name, 5.80, False, c1_5_frames)))
        else:
            entries.append((name, *_preserved(name)))

    gecko_anims = {name: g for name, g, _ in entries}
    gecko_doc = {"format_version": "1.8.0", "animations": gecko_anims}

    DESIGN_LAB_V11_DIR.mkdir(parents=True, exist_ok=True)
    anim_out = DESIGN_LAB_V11_DIR / "ag_d_v11_spear.animation.json"
    anim_out.write_text(json.dumps(gecko_doc, indent=2), encoding="utf-8")

    bb_base, _ = build_spear_combatant_v11_bbmodel()
    updated_dicts = [ad for name, _, ad in entries if name not in PRESERVED_V10_CLIPS]
    updated_bb = inject_anims_into_bbmodel_v4(copy.deepcopy(bb_base), updated_dicts)
    upd_by_name = {a["name"]: a for a in updated_bb["animations"]}
    final_bb_anims = []
    for name, _, _ in entries:
        if name in PRESERVED_V10_CLIPS:
            final_bb_anims.append(copy.deepcopy(v10_bb_by_name[name]))
        else:
            final_bb_anims.append(upd_by_name[name])
    bb_base["animations"] = final_bb_anims

    bb_out = DESIGN_LAB_V11_DIR / "ag_d_v11_spear.bbmodel"
    bb_out.write_text(json.dumps(bb_base, indent=2), encoding="utf-8")
    return gecko_doc, bb_base
