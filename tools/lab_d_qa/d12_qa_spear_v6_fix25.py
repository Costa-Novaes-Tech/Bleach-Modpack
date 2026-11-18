"""
D12 QA Fix-25 Suite (v6 Animations 2-5 Refinements + Regression + Side-by-Side Comparison).
Preserves prior `rodada-20261116-spear-v6-audit-forge` as baseline and writes all updated
QA evidence to `Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix`.
"""

from __future__ import annotations

import base64
import copy
import io
import json
import subprocess
from pathlib import Path
from typing import Any

import numpy as np
from PIL import Image, ImageDraw

from d9_rig_and_weapons import call_bb, sha256_file
from d10_qa_v4 import evaluate_obb_collisions_for_clip, verify_v4_geometry_hygiene
from d12_rig_spear_v6 import (
    DESIGN_LAB_V6_DIR,
    F0_V6_DIR as BASE_F0_DIR,
    make_outliner_node,
    make_v5_cube,
    make_group_dict,
    save_v6_spear_model,
)
from d12_motion_spear_v6 import generate_all_spear_animations_v6
from d12_qa_spear_v6 import (
    _capture_bb_frames_clean,
    _draw_banner,
    compute_spear_tip_trajectory_v6,
    encode_20fps_mp4_v6,
    evaluate_spear_clip_v6,
    make_contact_sheet_v6,
    render_trajectory_chart_v6,
)

REPO_ROOT = Path(__file__).resolve().parents[2]
OLD_ROUND_DIR = REPO_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-audit-forge"
NEW_ROUND_DIR = REPO_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261116-spear-v6-combo25-fix"

F0_FIX_DIR = NEW_ROUND_DIR / "f0_rig_modelos"
F1_FIX_DIR = NEW_ROUND_DIR / "f1_animacoes_combate"
F2_FIX_DIR = NEW_ROUND_DIR / "f2_locomocao_e_regressao"
F3_FIX_DIR = NEW_ROUND_DIR / "f3_videos_20fps"
F4_FIX_DIR = NEW_ROUND_DIR / "f4_forge_qa_runtime"
CMP_FIX_DIR = NEW_ROUND_DIR / "comparacao_v6_anterior_vs_corrigido"
METRICS_FIX_DIR = NEW_ROUND_DIR / "telemetria"


def build_slim_qa_stage(clean_bb: dict[str, Any], target_z: float = -44.0) -> dict[str, Any]:
    """
    Temporary inspection stage (NEVER exported to runtime .geo.json) with a slim 1.6 BB wide
    target post at Z=-44 BB + floor floor-contact ring marker at Y=0.2 BB so front/back/side
    views see both target reach AND full body kinematics without pillar occlusion!
    """
    stage = copy.deepcopy(clean_bb)
    stage["name"] = "ag_d_v6_spear_qa_stage"
    stage["model_identifier"] = "ag_d_v6_spear_qa_stage"
    orig = [0.0, 0.0, target_z]
    tgt_uuid = "d12v6999-slim-target-0000-000000000002"
    cubes = [
        make_v5_cube("qa_target_base_ring", -4.5, 0.0, target_z - 4.5, 4.5, 0.5, target_z + 4.5, orig, 9, uid_salt="stgt"),
        make_v5_cube("qa_target_slim_pillar", -0.8, 0.5, target_z - 0.8, 0.8, 13.0, target_z + 0.8, orig, 14, uid_salt="stgt"),
        make_v5_cube("qa_target_slim_torso", -1.1, 13.0, target_z - 1.1, 1.1, 22.5, target_z + 1.1, orig, 12, uid_salt="stgt"),
        make_v5_cube("qa_target_slim_head", -1.4, 22.5, target_z - 1.4, 1.4, 28.5, target_z + 1.4, orig, 4, uid_salt="stgt"),
    ]
    grp = make_group_dict("qa_target_dummy_temp", orig, tgt_uuid)
    for cb in cubes:
        stage["elements"].append(cb)
        grp["children"].append(cb["uuid"])
    stage["groups"].append(grp)
    stage["outliner"].append(make_outliner_node(tgt_uuid, [cb["uuid"] for cb in cubes]))
    return stage


def encode_20fps_times_slice(
    short_name: str,
    anim_name: str,
    t_start: float,
    t_end: float,
    out_mp4: Path,
    views: list[str],
    slow_mo_repeat: int = 1,
    cell_w: int = 560,
    cell_h: int = 440,
    dt: float = 0.05,
) -> dict[str, Any]:
    import imageio_ffmpeg

    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
    n_steps = max(2, int(round((t_end - t_start) / dt)) + 1)
    times = [round(min(t_end, t_start + i * dt), 4) for i in range(n_steps)]
    frames_map = _capture_bb_frames_clean(anim_name, times, views, width=cell_w, height=cell_h)
    composed: list[Image.Image] = []
    speed_tag = f"1/{slow_mo_repeat}x" if slow_mo_repeat > 1 else "1x (20 FPS)"

    for t in times:
        t_k = round(float(t), 4)
        tick = int(round((t_k - t_start) * 20))
        panels = []
        for v in views:
            im = frames_map.get((t_k, v))
            if im is None:
                cand = min((k for k in frames_map if k[1] == v), key=lambda k: abs(k[0] - t_k))
                im = frames_map[cand]
            panels.append(_draw_banner(im, f"v6-fix | {short_name} | tick {tick:03d} ({t_k - t_start:4.2f}s) | {v} | {speed_tag}"))
        row_img = Image.new("RGB", (sum(p.width for p in panels), panels[0].height))
        xo = 0
        for p_img in panels:
            row_img.paste(p_img, (xo, 0))
            xo += p_img.width
        for _ in range(slow_mo_repeat):
            composed.append(row_img)

    out_mp4.parent.mkdir(parents=True, exist_ok=True)
    w, h = composed[0].size
    w_e = w if w % 2 == 0 else w - 1
    h_e = h if h % 2 == 0 else h - 1
    cmd = [
        ffmpeg_exe, "-y", "-f", "rawvideo", "-vcodec", "rawvideo",
        "-s", f"{w_e}x{h_e}", "-pix_fmt", "rgb24", "-r", "20", "-i", "-",
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "17", str(out_mp4),
    ]
    proc = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    for fr in composed:
        proc.stdin.write((fr if (w == w_e and h == h_e) else fr.crop((0, 0, w_e, h_e))).tobytes())
    proc.stdin.close()
    rc = proc.wait()
    assert rc == 0 and out_mp4.exists(), f"ffmpeg failed rc={rc}"
    return {
        "file": out_mp4.name,
        "path": str(out_mp4.relative_to(REPO_ROOT)),
        "bytes": out_mp4.stat().st_size,
        "sha256": sha256_file(out_mp4),
        "frames": len(composed),
        "fps": 20,
        "duration_s": round(len(composed) / 20.0, 2),
        "views": views,
    }


def make_slice_contact_sheet(
    short_name: str,
    anim_name: str,
    t_start: float,
    t_end: float,
    out_png: Path,
    view: str = "front_right",
    n_samples: int = 16,
    cell_w: int = 560,
    cell_h: int = 440,
) -> Path:
    times = [round(t_start + (i / max(1, n_samples - 1)) * (t_end - t_start), 4) for i in range(n_samples)]
    frames = _capture_bb_frames_clean(anim_name, times, [view], width=cell_w, height=cell_h)
    sample_im = next(iter(frames.values()))
    cw, ch_b = sample_im.width, sample_im.height
    cell_h_tot = ch_b + 34
    cols = 4
    rows = (len(times) + cols - 1) // cols
    hdr = 44
    sheet = Image.new("RGB", (cols * cw, rows * cell_h_tot + hdr), (15, 19, 27))
    dr = ImageDraw.Draw(sheet)
    dr.text((16, 14), f"Frente D v6-fix | {short_name} ({t_start:.2f}s -> {t_end:.2f}s) | Cam: {view}", fill=(120, 220, 255))
    for idx, t in enumerate(times):
        r_i, c_i = divmod(idx, cols)
        im_r = frames.get((t, view))
        if im_r is None:
            cand = min((k for k in frames if k[1] == view), key=lambda k: abs(k[0] - t))
            im_r = frames[cand]
        rel_t = round(t - t_start, 2)
        tk = int(round(rel_t * 20))
        cell = _draw_banner(im_r, f"v6-fix | {short_name} | tick {tk:03d} (rel {rel_t:4.2f}s) | {view}")
        sheet.paste(cell, (c_i * cw, hdr + r_i * cell_h_tot))
    out_png.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_png)
    return out_png


def make_side_by_side_comparison(old_png: Path, new_png: Path, out_png: Path, label: str) -> None:
    if not old_png.exists() or not new_png.exists():
        return
    im_old = Image.open(old_png).convert("RGB")
    im_new = Image.open(new_png).convert("RGB")
    w = max(im_old.width, im_new.width)
    if im_old.width != w:
        im_old = im_old.resize((w, int(im_old.height * w / im_old.width)), Image.Resampling.LANCZOS)
    if im_new.width != w:
        im_new = im_new.resize((w, int(im_new.height * w / im_new.width)), Image.Resampling.LANCZOS)

    b_old = _draw_banner(im_old, f"ANTERIOR (v6 baseline): {label}", bg=(45, 22, 22), fg=(255, 175, 175))
    b_new = _draw_banner(im_new, f"CORRIGIDO (v6 fix 2-5): {label}", bg=(18, 42, 28), fg=(155, 255, 185))
    out = Image.new("RGB", (w, b_old.height + b_new.height), (12, 15, 20))
    out.paste(b_old, (0, 0))
    out.paste(b_new, (0, b_old.height))
    out_png.parent.mkdir(parents=True, exist_ok=True)
    out.save(out_png)


def run_fix25_qa() -> dict[str, Any]:
    for d in (F0_FIX_DIR, F1_FIX_DIR, F2_FIX_DIR, F3_FIX_DIR, F4_FIX_DIR, CMP_FIX_DIR, METRICS_FIX_DIR):
        d.mkdir(parents=True, exist_ok=True)

    bb_path = save_v6_spear_model()
    gecko_doc, bb_data = generate_all_spear_animations_v6()

    # Save exact copy of updated .bbmodel inside F0_FIX_DIR
    import shutil
    shutil.copy2(bb_path, F0_FIX_DIR / "ag_d_v6_spear.bbmodel")
    tex_src = BASE_F0_DIR / "ag_d_combatant_v6_spear_texture.png"
    if tex_src.exists():
        shutil.copy2(tex_src, F0_FIX_DIR / "ag_d_combatant_v6_spear_texture.png")

    hygiene = verify_v4_geometry_hygiene([bb_path])[bb_path.stem]
    (METRICS_FIX_DIR / "v6_fix25_geometry_hygiene.json").write_text(json.dumps(hygiene, indent=2), encoding="utf-8")

    fk_rows, obb_rows = [], []
    trajectories = {}
    for aname, aobj in gecko_doc["animations"].items():
        aobj["_name"] = aname
        fk_rows.append(evaluate_spear_clip_v6(aobj, aname))
        obb_row = evaluate_obb_collisions_for_clip(bb_data, aobj)
        obb_row["clip"] = aname
        obb_rows.append(obb_row)
        if "combo" in aname:
            trajectories[aname.replace("animation.combatant.", "")] = compute_spear_tip_trajectory_v6(aobj)

    (METRICS_FIX_DIR / "v6_fix25_fk_telemetry.json").write_text(json.dumps(fk_rows, indent=2), encoding="utf-8")
    (METRICS_FIX_DIR / "v6_fix25_obb_telemetry.json").write_text(json.dumps(obb_rows, indent=2), encoding="utf-8")
    render_trajectory_chart_v6(trajectories, F1_FIX_DIR / "v6_fix25_tip_trajectory_chart.png")

    # Live Blockbench 5.2.2 validation, export, round-trip & multi-angle renders
    st = call_bb("get_status")
    assert st.get("ok"), f"Blockbench MCP unreachable: {st}"

    call_bb("load_project", {"path": str(bb_path)}, timeout=120)
    chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
    chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
    aud_comp = call_bb("audit_complexity", {"target": "character"}, timeout=60).get("result", {})

    export_geo = DESIGN_LAB_V6_DIR / "ag_d_v6_spear.export.geo.json"
    exp_res = call_bb("export_model", {"path": str(export_geo), "codec": "bedrock"}, timeout=90)
    geo_doc = json.loads(export_geo.read_text(encoding="utf-8"))
    geo_bones = geo_doc["minecraft:geometry"][0]["bones"]
    geo_cubes = sum(len(b.get("cubes", [])) for b in geo_bones)

    roundtrip_bb = DESIGN_LAB_V6_DIR / "ag_d_v6_spear.roundtrip.bbmodel"
    call_bb("export_project", {"path": str(roundtrip_bb)}, timeout=90)
    rt_load = call_bb("load_project", {"path": str(roundtrip_bb)}, timeout=120)
    rt_chk_model = call_bb("check_model", {}, timeout=60).get("result", {})
    rt_chk_rig = call_bb("check_rig", {}, timeout=60).get("result", {})
    rt_anims = call_bb("list_animations", {}, timeout=60).get("result", [])

    # Load clean slim-target stage
    stage_bb = build_slim_qa_stage(bb_data, target_z=-44.0)
    stage_path = DESIGN_LAB_V6_DIR / "ag_d_v6_spear_qa_stage.bbmodel"
    stage_path.write_text(json.dumps(stage_bb, indent=2), encoding="utf-8")
    call_bb("load_project", {"path": str(stage_path)}, timeout=120)

    sheets: list[str] = []
    videos: list[dict[str, Any]] = []

    # Required Combo 2-5 Contact Sheets in multiple requested views
    sheet_specs = [
        ("spear_combo_2_spin_downcut", 1.20, "front", 12, F1_FIX_DIR / "sheet_spear_combo_2_front.png"),
        ("spear_combo_2_spin_downcut", 1.20, "left", 12, F1_FIX_DIR / "sheet_spear_combo_2_left.png"),
        ("spear_combo_2_spin_downcut", 1.20, "front_right", 12, F1_FIX_DIR / "sheet_spear_combo_2_spin_downcut.png"),
        ("spear_combo_3_rising_cut", 0.80, "left", 8, F1_FIX_DIR / "sheet_spear_combo_3_left.png"),
        ("spear_combo_3_rising_cut", 0.80, "front_right", 8, F1_FIX_DIR / "sheet_spear_combo_3_rising_cut.png"),
        ("spear_combo_4_tornado", 1.30, "front", 12, F1_FIX_DIR / "sheet_spear_combo_4_front.png"),
        ("spear_combo_4_tornado", 1.30, "back", 12, F1_FIX_DIR / "sheet_spear_combo_4_back.png"),
        ("spear_combo_4_tornado", 1.30, "front_right", 12, F1_FIX_DIR / "sheet_spear_combo_4_tornado.png"),
        ("spear_combo_5_overhead_slam", 1.40, "left", 12, F1_FIX_DIR / "sheet_spear_combo_5_left.png"),
        ("spear_combo_5_overhead_slam", 1.40, "front_right", 12, F1_FIX_DIR / "sheet_spear_combo_5_overhead_slam.png"),
        ("spear_combo_1_to_5_preview", 6.00, "front_right", 16, F1_FIX_DIR / "sheet_spear_combo_1_to_5_preview.png"),
        # Regression checks on preserved clips
        ("spear_guard_idle", 2.00, "front_right", 8, F2_FIX_DIR / "sheet_spear_guard_idle_regcheck.png"),
        ("spear_combo_1_thrust", 0.80, "left", 8, F2_FIX_DIR / "sheet_spear_combo_1_thrust_regcheck.png"),
        ("run_loop", 0.60, "left", 8, F2_FIX_DIR / "sheet_run_loop_regcheck.png"),
    ]
    for sn, L, vw, ns, outp in sheet_specs:
        make_contact_sheet_v6(sn, f"animation.combatant.{sn}", L, outp, view=vw, n_samples=ns)
        sheets.append(str(outp.relative_to(REPO_ROOT)))

    # 2 -> 3 -> 4 -> 5 -> guard continuous slice contact sheet & 20 FPS MP4
    s25 = F1_FIX_DIR / "sheet_spear_combo_2_to_5_guard.png"
    make_slice_contact_sheet("spear_combo_2_to_5_guard", "animation.combatant.spear_combo_1_to_5_preview", 0.80, 6.00, s25, view="front_right", n_samples=16)
    sheets.append(str(s25.relative_to(REPO_ROOT)))

    # 20 FPS Continuous MP4 Videos
    mp4_specs = [
        ("spear_combo_2_spin_downcut", 1.20, 1, 1, ["front", "left", "front_right"], "spear_combo_2_spin_downcut.mp4"),
        ("spear_combo_3_rising_cut", 0.80, 1, 1, ["left", "front_right"], "spear_combo_3_rising_cut.mp4"),
        ("spear_combo_4_tornado", 1.30, 1, 1, ["front", "back", "front_right"], "spear_combo_4_tornado.mp4"),
        ("spear_combo_5_overhead_slam", 1.40, 1, 1, ["left", "front_right"], "spear_combo_5_overhead_slam.mp4"),
        ("spear_combo_1_to_5_preview", 6.00, 1, 1, ["front_right", "left"], "spear_combo_1_to_5_preview.mp4"),
        ("spear_combo_1_to_5_preview", 6.00, 1, 3, ["front_right", "left"], "spear_combo_1_to_5_preview_slowmo_033x.mp4"),
        ("spear_guard_idle", 2.00, 1, 1, ["front_right", "left"], "spear_guard_idle_regcheck.mp4"),
        ("spear_combo_1_thrust", 0.80, 1, 1, ["left", "front_right"], "spear_combo_1_thrust_regcheck.mp4"),
        ("run_loop", 0.60, 2, 1, ["left", "front_right"], "run_loop_regcheck.mp4"),
    ]
    for sn, L, lp, sr, vws, fn in mp4_specs:
        videos.append(encode_20fps_mp4_v6(sn, f"animation.combatant.{sn}", L, F3_FIX_DIR / fn, views=vws, loops=lp, slow_mo_repeat=sr))

    videos.append(encode_20fps_times_slice(
        "spear_combo_2_to_5_guard",
        "animation.combatant.spear_combo_1_to_5_preview",
        0.80, 6.00,
        F3_FIX_DIR / "spear_combo_2_to_5_guard.mp4",
        views=["front_right", "left"],
        slow_mo_repeat=1,
    ))

    # Build Side-by-Side Comparison PNGs (Anterior v6 vs Corrigido v6-fix25)
    comparisons = [
        (OLD_ROUND_DIR / "f1_animacoes_combate/sheet_spear_combo_2_spin_downcut.png", F1_FIX_DIR / "sheet_spear_combo_2_spin_downcut.png", CMP_FIX_DIR / "comparacao_v6_c2_downcut.png", "Combo 2 (front_right)"),
        (OLD_ROUND_DIR / "f1_animacoes_combate/sheet_spear_combo_2_profile.png", F1_FIX_DIR / "sheet_spear_combo_2_left.png", CMP_FIX_DIR / "comparacao_v6_c2_left.png", "Combo 2 (perfil lateral)"),
        (OLD_ROUND_DIR / "f1_animacoes_combate/sheet_spear_combo_3_rising_cut.png", F1_FIX_DIR / "sheet_spear_combo_3_rising_cut.png", CMP_FIX_DIR / "comparacao_v6_c3_rising.png", "Combo 3 (front_right)"),
        (OLD_ROUND_DIR / "f1_animacoes_combate/sheet_spear_combo_4_tornado.png", F1_FIX_DIR / "sheet_spear_combo_4_tornado.png", CMP_FIX_DIR / "comparacao_v6_c4_tornado.png", "Combo 4 (front_right)"),
        (OLD_ROUND_DIR / "f1_animacoes_combate/sheet_spear_combo_5_overhead_slam.png", F1_FIX_DIR / "sheet_spear_combo_5_left.png", CMP_FIX_DIR / "comparacao_v6_c5_slam.png", "Combo 5 (perfil lateral)"),
        (OLD_ROUND_DIR / "f1_animacoes_combate/sheet_spear_combo_1_to_5_preview.png", F1_FIX_DIR / "sheet_spear_combo_1_to_5_preview.png", CMP_FIX_DIR / "comparacao_v6_combo_chain.png", "Combo 1->5 Encadeado"),
    ]
    for old_p, new_p, out_p, lbl in comparisons:
        make_side_by_side_comparison(old_p, new_p, out_p, lbl)

    bb_live = {
        "blockbench_version": "5.2.2",
        "check_model": chk_model,
        "check_rig": chk_rig,
        "audit_complexity": aud_comp,
        "export_geckolib_ok": bool(exp_res.get("ok")),
        "export_geo_bytes": export_geo.stat().st_size,
        "export_geo_sha256": sha256_file(export_geo),
        "export_geo_bones": len(geo_bones),
        "export_geo_cubes": geo_cubes,
        "roundtrip_import_ok": bool(rt_load.get("ok")),
        "roundtrip_check_model": rt_chk_model,
        "roundtrip_check_rig": rt_chk_rig,
        "roundtrip_animations": [{"name": a.get("name"), "length": a.get("length"), "loop": a.get("loop")} for a in rt_anims] if isinstance(rt_anims, list) else [],
        "sheets_count": len(sheets),
        "sheets": sheets,
        "videos_count": len(videos),
        "videos": videos,
    }
    (METRICS_FIX_DIR / "v6_fix25_blockbench_live_results.json").write_text(json.dumps(bb_live, indent=2), encoding="utf-8")
    return {"hygiene": hygiene, "fk_rows": fk_rows, "obb_rows": obb_rows, "bb_live": bb_live}


if __name__ == "__main__":
    res = run_fix25_qa()
    print("FIX-25 BLOCKBENCH & TELEMETRY COMPLETE:")
    print("  export bones/cubes:", res["bb_live"]["export_geo_bones"], res["bb_live"]["export_geo_cubes"])
    print("  roundtrip issues:", res["bb_live"]["roundtrip_check_model"].get("issue_count"), res["bb_live"]["roundtrip_check_rig"].get("issue_count"))
    print("  sheets:", res["bb_live"]["sheets_count"], "videos:", res["bb_live"]["videos_count"])
