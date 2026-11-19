"""
D17 Gate Visual 1 Revision Suite — Clean Framing, Unobstructed Blockbench & Forge Recapture + Manifest Validation.
Does NOT modify any .bbmodel, .animation.json, .export.geo.json, rig, texture, or gameplay file.
All outputs go strictly under `Docs/poderes/qa/antigravity/d/rodada-20261119-revisao-v10-gate1/`.
"""

from __future__ import annotations

import hashlib
import json
import shutil
import subprocess
import sys
from pathlib import Path
from typing import Any

from PIL import Image, ImageDraw

sys.path.insert(0, str(Path(__file__).resolve().parent))

from d9_rig_and_weapons import call_bb, sha256_file
from d12_qa_spear_v6 import _capture_bb_frames_clean, _draw_banner
import f4_forge_spear_qa as f4

REPO_ROOT = Path(__file__).resolve().parents[2]
REV_DIR = REPO_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261119-revisao-v10-gate1"
F1_DIR = REV_DIR / "f1_pranchas_padronizadas"
F2_DIR = REV_DIR / "f2_locomocao_revisada"
F3_DIR = REV_DIR / "f3_videos_20fps"
F4_DIR = REV_DIR / "f4_forge_revisado"
TELEM_DIR = REV_DIR / "telemetria"

CLEAN_BB = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261119_spear_v10/ag_d_v10_spear.bbmodel"
STAGE_BB = REPO_ROOT / "tools/models/lab/antigravity/rodada_20261119_spear_v10/ag_d_v10_spear_qa_stage.bbmodel"

CELL_W = 480
CELL_H = 380

# Exact phase annotations per clip tick (20 TPS)
def _phase_for_tick(clip: str, tick: int) -> tuple[str, tuple[int, int, int]]:
    if clip == "guard_idle":
        return "GUARDA", (20, 42, 32)
    if clip == "combo_1":
        if tick <= 3: return "ANTECIPACAO", (24, 38, 60)
        if tick <= 6: return "ACAO", (58, 28, 22)
        if tick <= 9: return "CONTATO", (88, 24, 24)
        if tick <= 12: return "ACOMPANHAMENTO", (56, 44, 20)
        return "RECUPERACAO", (22, 50, 34)
    if clip == "combo_2":
        if tick <= 5: return "ANTECIPACAO_1M", (24, 38, 60)
        if tick <= 9: return "GIRO_1M", (44, 34, 62)
        if tick <= 13: return "REGRIP_2M", (66, 52, 18)
        if tick <= 16: return "ACAO", (58, 28, 22)
        if tick <= 18: return "CONTATO", (88, 24, 24)
        if tick <= 21: return "ACOMPANHAMENTO", (56, 44, 20)
        return "RECUPERACAO->C3", (22, 50, 34)
    if clip == "combo_3":
        if tick <= 3: return "ANTECIPACAO", (24, 38, 60)
        if tick <= 7: return "ACAO_ASC", (58, 28, 22)
        if tick <= 10: return "CONTATO", (88, 24, 24)
        if tick <= 13: return "ACOMPANHAMENTO", (56, 44, 20)
        return "RECUPERACAO->C4", (22, 50, 34)
    if clip == "combo_4":
        if tick <= 4: return "ANTECIPACAO", (24, 38, 60)
        if tick in (6, 8, 10, 12, 14): return "ACAO+CONTATO_360", (88, 24, 24)
        if tick <= 14: return "ACAO_VARREDURA", (58, 28, 22)
        if tick <= 16: return "ACOMPANHAMENTO", (56, 44, 20)
        return "RECUPERACAO->C5", (22, 50, 34)
    if clip == "combo_5":
        if tick <= 6: return "ANTECIPACAO", (24, 38, 60)
        if tick <= 14: return "ACAO_VERTICAL", (58, 28, 22)
        if tick <= 18: return "CONTATO+SOLO [SLIDE]", (88, 24, 24)
        if tick <= 21: return "ACOMPANHAMENTO", (56, 44, 20)
        if tick <= 24: return "RECUPERACAO [SLIDE]", (76, 38, 20)
        return "RECUPERACAO", (22, 50, 34)
    if clip == "run_start":
        if tick == 0: return "GUARDA_0", (20, 42, 32)
        if tick <= 3: return "IMPULSO_APOIO_L", (24, 38, 60)
        return "TROCA_PASSO->RUN0", (22, 50, 34)
    if clip == "run_loop":
        return ("APOIO_D_PASSADA" if tick <= 3 or tick >= 10 else "APOIO_E_PASSADA"), (26, 44, 52)
    if clip == "run_stop":
        if tick <= 3: return "FREIO_APOIO_L", (56, 44, 20)
        if tick <= 5: return "MICROPASSO_L", (24, 38, 60)
        return "ASSENTAMENTO_GUARDA", (22, 50, 34)
    return "FRAME", (20, 25, 34)


def _encode_mp4(frames: list[Image.Image], out_mp4: Path, views: list[str], note: str) -> dict[str, Any]:
    import imageio_ffmpeg

    out_mp4.parent.mkdir(parents=True, exist_ok=True)
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
    w, h = frames[0].size
    w_e, h_e = (w if w % 2 == 0 else w - 1), (h if h % 2 == 0 else h - 1)
    cmd = [
        ffmpeg_exe, "-y", "-f", "rawvideo", "-vcodec", "rawvideo",
        "-s", f"{w_e}x{h_e}", "-pix_fmt", "rgb24", "-r", "20", "-i", "-",
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "17", str(out_mp4),
    ]
    proc = subprocess.Popen(cmd, stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    for fr in frames:
        proc.stdin.write((fr if (w == w_e and h == h_e) else fr.crop((0, 0, w_e, h_e))).tobytes())
    proc.stdin.close()
    rc = proc.wait()
    assert rc == 0 and out_mp4.exists(), f"ffmpeg failed rc={rc}"
    return {
        "file": out_mp4.name,
        "path": str(out_mp4.relative_to(REPO_ROOT)),
        "bytes": out_mp4.stat().st_size,
        "sha256": sha256_file(out_mp4),
        "frames": len(frames),
        "fps": 20,
        "duration_s": round(len(frames) / 20.0, 2),
        "views": views,
        "note": note,
    }


def _make_phase_sheet(
    title: str,
    clip_id: str,
    anim_short: str,
    times: list[float],
    view: str,
    frames_map: dict[tuple[float, str], Image.Image],
    out_png: Path,
    cols: int = 5,
) -> str:
    sample_im = next(iter(frames_map.values()))
    cw, ch_b = sample_im.width, sample_im.height
    cell_h = ch_b + 34
    rows = (len(times) + cols - 1) // cols
    hdr = 44
    sheet = Image.new("RGB", (cols * cw, rows * cell_h + hdr), (14, 18, 26))
    dr = ImageDraw.Draw(sheet)
    ticks_tot = int(round(times[-1] * 20))
    dr.text((14, 14), f"Revisao Gate 1 v10 | {title} | Cam: {view} (escala fixa {cw}x{ch_b}, sem obstrucao)", fill=(120, 220, 255))
    for idx, t in enumerate(times):
        r_i, c_i = divmod(idx, cols)
        im_r = frames_map.get((t, view)) or frames_map[min((k for k in frames_map if k[1] == view), key=lambda k: abs(k[0] - t))]
        tk = int(round(t * 20))
        phase_lbl, bg_col = _phase_for_tick(clip_id, tk)
        cell = _draw_banner(im_r, f"{anim_short} | tk {tk:03d}/{ticks_tot:03d} ({t:.2f}s) | {view} | [{phase_lbl}]", bg=bg_col)
        sheet.paste(cell, (c_i * cw, hdr + r_i * cell_h))
    out_png.parent.mkdir(parents=True, exist_ok=True)
    sheet.save(out_png)
    return str(out_png.relative_to(REPO_ROOT))


def _make_multi_angle_sync_video(
    clip_id: str,
    anim_short: str,
    times: list[float],
    front_clean_map: dict[tuple[float, str], Image.Image],
    stage_side_map: dict[tuple[float, str], Image.Image],
    out_mp4: Path,
    slow_mo: int = 1,
) -> dict[str, Any]:
    composed: list[Image.Image] = []
    speed_tag = f"1/{slow_mo}x" if slow_mo > 1 else "20 FPS (1x)"
    for t in times:
        tk = int(round(t * 20))
        phase_lbl, bg_col = _phase_for_tick(clip_id, tk) if clip_id else ("SEQUENCIA", (22, 30, 44))
        im_fr = front_clean_map[(t, "front")]
        im_lf = stage_side_map[(t, "left")]
        im_34 = stage_side_map[(t, "front_right")]
        panels = [
            _draw_banner(im_fr, f"{anim_short} | tk {tk:03d} ({t:.2f}s) | front (limpa) | [{phase_lbl}] | {speed_tag}", bg=bg_col),
            _draw_banner(im_lf, f"{anim_short} | tk {tk:03d} ({t:.2f}s) | left | [{phase_lbl}] | {speed_tag}", bg=bg_col),
            _draw_banner(im_34, f"{anim_short} | tk {tk:03d} ({t:.2f}s) | front_right | [{phase_lbl}] | {speed_tag}", bg=bg_col),
        ]
        row_im = Image.new("RGB", (sum(p.width for p in panels), panels[0].height))
        xo = 0
        for p in panels:
            row_im.paste(p, (xo, 0))
            xo += p.width
        for _ in range(slow_mo):
            composed.append(row_im)
    return _encode_mp4(composed, out_mp4, ["front(unobstructed)", "left", "front_right"], "Synchronized constant camera angles per frame, 20 FPS")


def run_blockbench_clean_recaptures() -> dict[str, Any]:
    for d in (F1_DIR, F2_DIR, F3_DIR, F4_DIR, TELEM_DIR):
        d.mkdir(parents=True, exist_ok=True)

    # Phase A: Load CLEAN model (NO dummy post!) -> capture unobstructed `front` for all clips + full 3-angle locomotion
    call_bb("load_project", {"path": str(CLEAN_BB)}, timeout=240)
    st_clean = call_bb("get_status", timeout=30)
    assert st_clean.get("ok"), f"Clean BB status error: {st_clean}"

    times_guard = [round(i * 0.25, 4) for i in range(9)]
    times_guard_all = [round(i * 0.05, 4) for i in range(41)]
    times_c1 = [round(i * 0.05, 4) for i in range(17)]
    times_c2 = [round(i * 0.05, 4) for i in range(25)]
    times_c3 = [round(i * 0.05, 4) for i in range(19)]
    times_c4 = [round(i * 0.05, 4) for i in range(21)]
    times_c5 = [round(i * 0.05, 4) for i in range(29)]
    times_24 = [round(i * 0.05, 4) for i in range(63)]
    times_15 = [round(i * 0.05, 4) for i in range(117)]
    times_rs = [round(i * 0.05, 4) for i in range(7)]
    times_rl = [round(i * 0.05, 4) for i in range(13)]
    times_rst = [round(i * 0.05, 4) for i in range(9)]
    times_rc = [round(i * 0.05, 4) for i in range(33)]

    cl_guard_all = _capture_bb_frames_clean("animation.combatant.spear_guard_idle", times_guard_all, ["front", "left", "front_right"], CELL_W, CELL_H)
    cl_c1_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_1_thrust", times_c1, ["front"], CELL_W, CELL_H)
    cl_c2_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_2_spin_downcut", times_c2, ["front"], CELL_W, CELL_H)
    cl_c3_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_3_rising_cut", times_c3, ["front"], CELL_W, CELL_H)
    cl_c4_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_4_tornado", times_c4, ["front"], CELL_W, CELL_H)
    cl_c5_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_5_overhead_slam", times_c5, ["front"], CELL_W, CELL_H)
    cl_24_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_2_to_4_preview", times_24, ["front"], CELL_W, CELL_H)
    cl_15_fr = _capture_bb_frames_clean("animation.combatant.spear_combo_1_to_5_preview", times_15, ["front"], CELL_W, CELL_H)

    cl_rs = _capture_bb_frames_clean("animation.combatant.run_start", times_rs, ["front", "left", "front_right"], CELL_W, CELL_H)
    cl_rl = _capture_bb_frames_clean("animation.combatant.run_loop", times_rl, ["front", "left", "front_right"], CELL_W, CELL_H)
    cl_rst = _capture_bb_frames_clean("animation.combatant.run_stop", times_rst, ["front", "left", "front_right"], CELL_W, CELL_H)
    cl_rc = _capture_bb_frames_clean("animation.combatant.spear_run_chain_preview", times_rc, ["front", "left", "front_right"], CELL_W, CELL_H)

    # Phase B: Load QA STAGE (with slim target post) ONLY for lateral / 3-4 / top combat reach views (post does NOT occlude character in left/front_right/top!)
    call_bb("load_project", {"path": str(STAGE_BB)}, timeout=240)
    st_c1 = _capture_bb_frames_clean("animation.combatant.spear_combo_1_thrust", times_c1, ["left", "front_right"], CELL_W, CELL_H)
    st_c2 = _capture_bb_frames_clean("animation.combatant.spear_combo_2_spin_downcut", times_c2, ["left", "front_right", "top"], CELL_W, CELL_H)
    st_c3 = _capture_bb_frames_clean("animation.combatant.spear_combo_3_rising_cut", times_c3, ["left", "front_right"], CELL_W, CELL_H)
    st_c4 = _capture_bb_frames_clean("animation.combatant.spear_combo_4_tornado", times_c4, ["left", "front_right", "top"], CELL_W, CELL_H)
    st_c5 = _capture_bb_frames_clean("animation.combatant.spear_combo_5_overhead_slam", times_c5, ["left", "front_right"], CELL_W, CELL_H)
    st_24 = _capture_bb_frames_clean("animation.combatant.spear_combo_2_to_4_preview", times_24, ["left", "front_right"], CELL_W, CELL_H)
    st_15 = _capture_bb_frames_clean("animation.combatant.spear_combo_1_to_5_preview", times_15, ["left", "front_right"], CELL_W, CELL_H)

    # Compose standardized phase-labeled sheets (zero obstruction!)
    sheets = []
    sheets.append(_make_phase_sheet("Guarda 2M — Frontal (Sem Obstrucao)", "guard_idle", "guard_idle", times_guard, "front", cl_guard_all, F1_DIR / "sheet_rev_guard_idle_front_limpa.png", cols=3))
    sheets.append(_make_phase_sheet("Guarda 2M — Lateral Left", "guard_idle", "guard_idle", times_guard, "left", cl_guard_all, F1_DIR / "sheet_rev_guard_idle_left.png", cols=3))
    sheets.append(_make_phase_sheet("Guarda 2M — 3/4 Front-Right", "guard_idle", "guard_idle", times_guard, "front_right", cl_guard_all, F1_DIR / "sheet_rev_guard_idle_front_right.png", cols=3))

    for cid, cname, ts, fr_m, st_m, has_top, cols in [
        ("combo_1", "Combo 1 Estocada", times_c1, cl_c1_fr, st_c1, False, 5),
        ("combo_2", "Combo 2 Giro+Regrip+Corte", times_c2, cl_c2_fr, st_c2, True, 5),
        ("combo_3", "Combo 3 Corte Ascendente", times_c3, cl_c3_fr, st_c3, False, 5),
        ("combo_4", "Combo 4 Varredura ~360", times_c4, cl_c4_fr, st_c4, True, 6),
        ("combo_5", "Combo 5 Slam Vertical (Slide tk16..18/22..24)", times_c5, cl_c5_fr, st_c5, False, 6),
    ]:
        sheets.append(_make_phase_sheet(f"{cname} — Frontal (Sem Obstrucao)", cid, cid, ts, "front", fr_m, F1_DIR / f"sheet_rev_{cid}_front_limpa.png", cols=cols))
        sheets.append(_make_phase_sheet(f"{cname} — Lateral Left", cid, cid, ts, "left", st_m, F1_DIR / f"sheet_rev_{cid}_left.png", cols=cols))
        sheets.append(_make_phase_sheet(f"{cname} — 3/4 Front-Right", cid, cid, ts, "front_right", st_m, F1_DIR / f"sheet_rev_{cid}_front_right.png", cols=cols))
        if has_top:
            sheets.append(_make_phase_sheet(f"{cname} — Superior Top", cid, cid, ts, "top", st_m, F1_DIR / f"sheet_rev_{cid}_top.png", cols=cols))

    # Full 1->5->Guarda sheet focusing on contacts + seams + final recovery slide (`ticks 94..116`)
    cw, ch_b = next(iter(st_15.values())).size
    seam_rows = [
        ("C1->C2 (tk 13..20, emenda tk 16/0.80s)", [round(0.65 + k * 0.05, 4) for k in range(8)], 0.80, st_15, "front_right"),
        ("C2->C3 (tk 37..44, emenda tk 40/2.00s)", [round(1.85 + k * 0.05, 4) for k in range(8)], 2.00, st_15, "front_right"),
        ("C3->C4 (tk 55..62, emenda tk 58/2.90s)", [round(2.75 + k * 0.05, 4) for k in range(8)], 2.90, st_15, "front_right"),
        ("C4->C5 (tk 75..82, emenda tk 78/3.90s)", [round(3.75 + k * 0.05, 4) for k in range(8)], 3.90, st_15, "front_right"),
        ("C5+Retorno Guarda (tk 94..101 + 108..116, slide real)", [4.70, 4.75, 4.80, 5.05, 5.10, 5.45, 5.55, 5.80], 5.30, st_15, "left"),
    ]
    sh_tr = Image.new("RGB", (8 * cw, 5 * (ch_b + 34) + 44), (14, 18, 26))
    dr_tr = ImageDraw.Draw(sh_tr)
    dr_tr.text((14, 14), "Revisao Gate 1 v10 | Contatos & Emendas Tick-a-Tick C1->C2->C3->C4->C5->Guarda (+ C5/Retorno Slide Observado)", fill=(120, 220, 255))
    for r_i, (r_lbl, tlist, mark_t, fmap, vw) in enumerate(seam_rows):
        for c_i, t in enumerate(tlist):
            im = fmap[(t, vw)]
            tk = int(round(t * 20))
            is_seam = abs(t - mark_t) < 1e-4
            cell = _draw_banner(im, f"{r_lbl.split(' ')[0]} | tk {tk:03d} ({t:.2f}s) | {vw}" + (" [EMENDA]" if is_seam else ""), bg=(26, 56, 32) if is_seam else (20, 25, 34))
            sh_tr.paste(cell, (c_i * cw, 44 + r_i * (ch_b + 34)))
    tr_p = F1_DIR / "sheet_rev_sequencia_1_a_5_contatos_e_costuras.png"
    sh_tr.save(tr_p)
    sheets.append(str(tr_p.relative_to(REPO_ROOT)))

    # Locomotion sheets (unobstructed clean model)
    for lid, lname, ts, lmap, cols in [
        ("run_start", "Corrida Run Start", times_rs, cl_rs, 4),
        ("run_loop", "Corrida Run Loop", times_rl, cl_rl, 5),
        ("run_stop", "Corrida Run Stop", times_rst, cl_rst, 5),
    ]:
        sheets.append(_make_phase_sheet(f"{lname} — Frontal (Sem Obstrucao)", lid, lid, ts, "front", lmap, F2_DIR / f"sheet_rev_{lid}_front_limpa.png", cols=cols))
        sheets.append(_make_phase_sheet(f"{lname} — Lateral Left", lid, lid, ts, "left", lmap, F2_DIR / f"sheet_rev_{lid}_left.png", cols=cols))
        sheets.append(_make_phase_sheet(f"{lname} — 3/4 Front-Right", lid, lid, ts, "front_right", lmap, F2_DIR / f"sheet_rev_{lid}_front_right.png", cols=cols))
    sheets.append(_make_phase_sheet("Cadeia Corrida Guard->Start->Loop->Stop->Guard — Left", "run_loop", "run_chain", times_rc, "left", cl_rc, F2_DIR / "sheet_rev_run_chain_left.png", cols=6))

    # Continuous 20 FPS synchronized videos (constant camera layout, zero cuts)
    videos = [
        _make_multi_angle_sync_video("guard_idle", "spear_guard_idle", times_guard_all, cl_guard_all, cl_guard_all, F3_DIR / "rev_spear_guard_idle_20fps.mp4"),
        _make_multi_angle_sync_video("", "spear_combo_1_to_5", times_15, cl_15_fr, st_15, F3_DIR / "rev_spear_combo_1_a_5_sequencia_20fps.mp4"),
        _make_multi_angle_sync_video("", "spear_combo_2_to_4", times_24, cl_24_fr, st_24, F3_DIR / "rev_spear_combo_2_3_4_transicoes_20fps.mp4"),
        _make_multi_angle_sync_video("combo_5", "spear_combo_5_slam", times_c5, cl_c5_fr, st_c5, F3_DIR / "rev_spear_combo_5_overhead_slam_20fps.mp4"),
        _make_multi_angle_sync_video("run_loop", "spear_run_chain", times_rc, cl_rc, cl_rc, F3_DIR / "rev_locomocao_run_chain_20fps.mp4"),
    ]

    return {"sheets": sheets, "videos": videos}


def run_forge_clean_recapture() -> dict[str, Any]:
    mod_info = f4.compile_qa_mod()

    if f4.QA_RUN_DIR.exists():
        shutil.rmtree(f4.QA_RUN_DIR)
    (f4.QA_RUN_DIR / "mods").mkdir(parents=True, exist_ok=True)
    shutil.copy2(f4.GECKO_MAPPED_JAR, f4.QA_RUN_DIR / "mods" / f4.GECKO_MAPPED_JAR.name)
    (f4.QA_RUN_DIR / "options.txt").write_text(
        "\n".join([
            "onboardAccessibility:false", "tutorialStep:none", "narrator:0",
            "soundCategory_master:0.0", "renderDistance:6", "simulationDistance:6",
            "fov:0.0", "maxFps:60", "pauseOnLostFocus:false", "fullscreen:false",
            "overrideWidth:1280", "overrideHeight:720",
        ]) + "\n",
        encoding="utf-8",
    )

    cp_entries = [p.strip() for p in f4.BASE_CP_FILE.read_text(encoding="utf-8").splitlines() if p.strip()]
    module_prefixes = ("bootstraplauncher", "securejarhandler", "asm-commons", "asm-util", "asm-analysis", "asm-tree", "asm-", "JarJarFileSystems")
    module_jars = [p for p in cp_entries if Path(p).name.startswith(module_prefixes)]
    legacy_cp_file = f4.QA_RUN_DIR / "qa_legacy_classpath.txt"
    legacy_cp_file.write_text("\n".join(cp_entries) + "\n", encoding="utf-8")

    import zipfile, os, time
    with zipfile.ZipFile(f4.FORGE_USERDEV_JAR) as zf:
        cfg = json.loads(zf.read("config.json"))["runs"]["client"]

    jvm_args = [(";".join(module_jars) if a == "{modules}" else a) for a in cfg["jvmArgs"]]
    java_exe = shutil.which("java") or "java"
    cmd = [
        java_exe, "-Xms512m", "-Xmx2G", "-XX:+UseG1GC", *jvm_args,
        f"-DlegacyClassPath.file={legacy_cp_file}",
        f"-DignoreList={cfg['props']['ignoreList']}",
        f"-DmergeModules={cfg['props']['mergeModules']}",
        "-Dforge.enableGameTest=false", "-Dmixin.env.remapRefMap=true",
        f"-Dmixin.env.refMapRemappingFile={(REPO_ROOT / 'build/createSrgToMcp/output.srg').as_posix()}",
        "-Dlabd.spearQa.auto=true",
        "-Dlabd.spearQa.version=v10",
        "-cp", ";".join(cp_entries), cfg["main"],
        "--launchTarget", "forgeclientuserdev", "--version", "MOD_DEV",
        "--assetIndex", "5", "--assetsDir", str(f4.ASSETS_DIR),
        "--gameDir", str(f4.QA_RUN_DIR),
        "--fml.forgeVersion", "47.4.10", "--fml.mcVersion", "1.20.1",
        "--fml.forgeGroup", "net.minecraftforge", "--fml.mcpVersion", "20230612.114412",
        "--width", "1280", "--height", "720",
    ]
    env = os.environ.copy()
    env["MOD_CLASSES"] = f"labdspearqa%%{mod_info['classes_dir']};labdspearqa%%{mod_info['resources_dir']}"
    env["MCP_MAPPINGS"] = "official_1.20.1"

    t0 = time.time()
    proc = subprocess.run(cmd, cwd=str(f4.QA_RUN_DIR), env=env, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=150)
    elapsed = round(time.time() - t0, 2)

    frames_dir = f4.QA_RUN_DIR / "spear-qa-frames"
    telem_file = f4.QA_RUN_DIR / "forge_qa_telemetry.jsonl"
    log_file = f4.QA_RUN_DIR / "logs/latest.log"
    F4_DIR.mkdir(parents=True, exist_ok=True)
    shutil.copy2(log_file, F4_DIR / "forge_latest.log")
    shutil.copy2(telem_file, F4_DIR / "forge_qa_telemetry.jsonl")

    telem_rows = [json.loads(line) for line in telem_file.read_text(encoding="utf-8").splitlines() if line.strip()]
    telem_by_file = {r["file"]: r for r in telem_rows}
    frame_paths = sorted(frames_dir.glob("frame_*.png"))

    # Continuous MP4 (all captured frames at 20 FPS)
    import imageio_ffmpeg
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
    out_mp4 = F4_DIR / "rev_forge_v10_isolado_20fps.mp4"
    sample = Image.open(frame_paths[0]).convert("RGB")
    w, h = sample.size
    w_e, h_e = (w if w % 2 == 0 else w - 1), (h if h % 2 == 0 else h - 1)
    ff = subprocess.Popen([ffmpeg_exe, "-y", "-f", "rawvideo", "-vcodec", "rawvideo", "-s", f"{w_e}x{h_e}", "-pix_fmt", "rgb24", "-r", "20", "-i", "-", "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "18", str(out_mp4)], stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    for fp in frame_paths:
        im = Image.open(fp).convert("RGB")
        if im.size != (w_e, h_e):
            im = im.crop((0, 0, w_e, h_e))
        dr = ImageDraw.Draw(im)
        info = telem_by_file.get(fp.name, {})
        dr.rectangle((0, 0, w_e, 30), fill=(14, 18, 26))
        dr.text((12, 8), f"Forge 1.20.1 / GeckoLib 4.8.4 (Isolated Harness) | tick {info.get('tick')} | {info.get('phase')} | {info.get('gecko_anim')} | cam={info.get('cam')}", fill=(240, 210, 95))
        ff.stdin.write(im.tobytes())
    ff.stdin.close(); ff.wait()

    # Standardized full-body sheet (STRICTLY excludes f5_third_person_*, uniform FOV=50 R=3.80m, 0% pillar obstruction!)
    std_rows = [r for r in telem_rows if not str(r.get("cam", "")).startswith("f5_")]
    std_targets = [14, 24, 34, 48, 62, 74, 88, 102, 114, 132, 144, 178, 198, 210, 238, 250]
    std_picks = []
    for wt in std_targets:
        best = min(std_rows, key=lambda r: abs(int(r["tick"]) - wt))
        fp = frames_dir / best["file"]
        if fp.exists() and fp not in std_picks:
            std_picks.append((fp, best))

    cw, ch = 560, 315
    sh_std = Image.new("RGB", (4 * cw, 4 * (ch + 34) + 44), (14, 18, 26))
    dr_std = ImageDraw.Draw(sh_std)
    dr_std.text((14, 14), "Forge 1.20.1 + GeckoLib 4.8.4 (Harness Isolado) | Vistas Padronizadas Corpo Inteiro (FOV=50, R=3.80m, Sem Obstrucao)", fill=(120, 220, 255))
    for idx, (fp, info) in enumerate(std_picks[:16]):
        ri, ci = divmod(idx, 4)
        im = Image.open(fp).convert("RGB").resize((cw, ch), Image.Resampling.LANCZOS)
        tile = _draw_banner(im, f"tk {info['tick']:03d} | {info['phase']} | {info['cam']} | anim={info['gecko_anim'].split('.')[-1]}")
        sh_std.paste(tile, (ci * cw, 44 + ri * (ch + 34)))
    std_sheet_p = F4_DIR / "forge_v10_vistas_padronizadas_sem_obstrucao.png"
    sh_std.save(std_sheet_p)

    # Separate F5 Third-Person sheet (NOT mixed into standardized sheet!)
    f5_rows = [r for r in telem_rows if str(r.get("cam", "")).startswith("f5_")]
    f5_picks = []
    if f5_rows:
        for wt in (260, 264, 268, 274):
            best = min(f5_rows, key=lambda r: abs(int(r["tick"]) - wt))
            fp = frames_dir / best["file"]
            if fp.exists() and all(fp != x[0] for x in f5_picks):
                f5_picks.append((fp, best))
    sh_f5 = Image.new("RGB", (2 * cw, 2 * (ch + 34) + 44), (14, 18, 26))
    dr_f5 = ImageDraw.Draw(sh_f5)
    dr_f5.text((14, 14), "Forge 1.20.1 (Harness Isolado) | Vista F5 Terceira Pessoa (Enquadramento Proprio — Separado das Vistas Padronizadas)", fill=(255, 210, 120))
    for idx, (fp, info) in enumerate(f5_picks[:4]):
        ri, ci = divmod(idx, 2)
        im = Image.open(fp).convert("RGB").resize((cw, ch), Image.Resampling.LANCZOS)
        tile = _draw_banner(im, f"F5 PROPRIO | tk {info['tick']:03d} | {info['cam']} | anim={info['gecko_anim'].split('.')[-1]}", bg=(48, 36, 18))
        sh_f5.paste(tile, (ci * cw, 44 + ri * (ch + 34)))
    f5_sheet_p = F4_DIR / "forge_v10_f5_terceira_pessoa_separada.png"
    sh_f5.save(f5_sheet_p)

    # Summarize actually played clips with observed tick ranges
    played_summary: dict[str, dict[str, Any]] = {}
    for row in telem_rows:
        ga = row["gecko_anim"]
        ent = played_summary.setdefault(ga, {"ticks": [], "count": 0, "cams": set()})
        ent["ticks"].append(int(row["tick"]))
        ent["count"] += 1
        ent["cams"].add(row["cam"])
    played_clean = {
        k: {"captured_frames": v["count"], "tick_min": min(v["ticks"]), "tick_max": max(v["ticks"]), "cams": sorted(v["cams"])}
        for k, v in sorted(played_summary.items())
    }

    log_txt = log_file.read_text(encoding="utf-8", errors="replace")
    return {
        "classification": "Isolated Harness ONLY (labdspearqa — NOT full mod integration)",
        "minecraft_version": "1.20.1",
        "forge_version": "47.4.10",
        "geckolib_version": "4.8.4",
        "mod_jar_path": str((REPO_ROOT / mod_info["jar_path"]).relative_to(REPO_ROOT)),
        "mod_jar_bytes": mod_info["jar_bytes"],
        "mod_jar_sha256": mod_info["jar_sha256"],
        "cmd_summary": f"{java_exe} ... -Dlabd.spearQa.auto=true -Dlabd.spearQa.version=v10 --launchTarget forgeclientuserdev --fml.forgeVersion 47.4.10 --fml.mcVersion 1.20.1",
        "returncode": proc.returncode,
        "elapsed_s": elapsed,
        "captured_frames": len(frame_paths),
        "telemetry_rows": len(telem_rows),
        "had_exception_in_log": ("Exception" in log_txt or "FATAL" in log_txt),
        "completed_marker_in_log": ("Completed all 281 ticks cleanly" in log_txt),
        "played_clips": played_clean,
        "mp4": {
            "path": str(out_mp4.relative_to(REPO_ROOT)),
            "bytes": out_mp4.stat().st_size,
            "sha256": sha256_file(out_mp4),
            "frames": len(frame_paths),
            "fps": 20,
            "duration_s": round(len(frame_paths) / 20.0, 2),
        },
        "standardized_sheet": str(std_sheet_p.relative_to(REPO_ROOT)),
        "f5_separate_sheet": str(f5_sheet_p.relative_to(REPO_ROOT)),
    }


def verify_asset_hashes_unchanged_and_manifest() -> dict[str, Any]:
    before_path = TELEM_DIR / "hashes_antes_revisao.json"
    before = json.loads(before_path.read_text(encoding="utf-8"))
    cmp_rows = {}
    all_unchanged = True
    for rel, info in before.items():
        p = REPO_ROOT / rel
        cur_bytes = p.stat().st_size
        cur_sha = sha256_file(p)
        same = (cur_bytes == info["bytes"] and cur_sha == info["sha256"])
        if not same:
            all_unchanged = False
        cmp_rows[rel] = {
            "before_bytes": info["bytes"], "after_bytes": cur_bytes,
            "before_sha256": info["sha256"], "after_sha256": cur_sha,
            "unchanged": same,
        }
    (TELEM_DIR / "hashes_antes_vs_depois.json").write_text(
        json.dumps({"all_unchanged": all_unchanged, "files": cmp_rows}, indent=2), encoding="utf-8"
    )

    # Build SHA256_MANIFEST.json for ALL files inside REV_DIR
    all_files = sorted(p for p in REV_DIR.rglob("*") if p.is_file() and p.name != "SHA256_MANIFEST.json" and p.name != "manifest_validation.json")
    manifest = {}
    for p in all_files:
        rel = str(p.relative_to(REV_DIR)).replace("\\", "/")
        manifest[rel] = {"bytes": p.stat().st_size, "sha256": sha256_file(p)}
    manifest_p = REV_DIR / "SHA256_MANIFEST.json"
    manifest_p.write_text(json.dumps(manifest, indent=2), encoding="utf-8")

    # Independent real verification reading back from disk
    loaded_manifest = json.loads(manifest_p.read_text(encoding="utf-8"))
    val_errors = []
    verified_count = 0
    for rel, exp in loaded_manifest.items():
        p = REV_DIR / rel
        if not p.exists():
            val_errors.append({"file": rel, "error": "missing"})
            continue
        actual_bytes = p.stat().st_size
        actual_sha = hashlib.sha256(p.read_bytes()).hexdigest()
        if actual_bytes != exp["bytes"] or actual_sha != exp["sha256"]:
            val_errors.append({"file": rel, "error": "mismatch", "actual_bytes": actual_bytes, "actual_sha256": actual_sha})
        else:
            verified_count += 1
    validation = {
        "manifest_entries": len(loaded_manifest),
        "verified_ok": verified_count,
        "error_count": len(val_errors),
        "errors": val_errors,
        "all_valid": (verified_count == len(loaded_manifest) and len(val_errors) == 0),
    }
    (TELEM_DIR / "manifest_validation.json").write_text(json.dumps(validation, indent=2), encoding="utf-8")
    return {"asset_hash_comparison_all_unchanged": all_unchanged, "manifest_validation": validation}


def main() -> None:
    bb_res = run_blockbench_clean_recaptures()
    forge_res = run_forge_clean_recapture()
    val_res = verify_asset_hashes_unchanged_and_manifest()
    out = {"blockbench_recapture": bb_res, "forge_recapture": forge_res, "verification": val_res}
    (TELEM_DIR / "revisao_gate1_summary.json").write_text(json.dumps(out, indent=2), encoding="utf-8")
    print("GATE1 REVISION RECAPTURE COMPLETE:")
    print("  sheets:", len(bb_res["sheets"]), "videos:", len(bb_res["videos"]))
    print("  forge rc:", forge_res["returncode"], "frames:", forge_res["captured_frames"], "exceptions:", forge_res["had_exception_in_log"])
    print("  immutable assets unchanged:", val_res["asset_hash_comparison_all_unchanged"])
    print("  manifest verified:", val_res["manifest_validation"]["verified_ok"], "/", val_res["manifest_validation"]["manifest_entries"], "errors:", val_res["manifest_validation"]["error_count"])


if __name__ == "__main__":
    main()
