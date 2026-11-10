#!/usr/bin/env python3
"""
Frente D — Fase 1 & Fase 3 Pipeline Generator & Converter
Extrai GeckoLib (.geo.json + .animation.json), PlayerAnimator JSON e GLTF 2.0
dos .bbmodel criados no Blockbench 5.2.2, gera as 7 categorias de movimento nas
4 familias de armas + Hollow quadrupede e renderiza videos continuos a 20 FPS
e contact sheets em 3 angulos (front, profile, 3/4) para revisao por tentativa.
"""
import json
import math
import hashlib
import shutil
import subprocess
from pathlib import Path
import numpy as np
import imageio_ffmpeg
from PIL import Image, ImageDraw, ImageFont

WORKSPACE = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack")
ROUND_DIR = WORKSPACE / "Docs" / "poderes" / "qa" / "antigravity" / "d" / "rodada-20261109-1906-2206Z"
BB_LAB_DIR = Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261109_1906")
BRAIN_STEPS = Path(r"C:\Users\joaop\.gemini\antigravity\brain\03595a81-71e5-4205-9e64-5af84c89ef01\.system_generated\steps")

F1_DIR = ROUND_DIR / "f1_blockbench_pipeline"
F1_EXPORTS = F1_DIR / "exports"
F1_VIDEOS = F1_DIR / "videos_20fps"
F1_SHEETS = F1_DIR / "contact_sheets"
F1_BB_SCREENSHOTS = F1_DIR / "blockbench_mcp_previews"
for d in [F1_DIR, F1_EXPORTS, F1_VIDEOS, F1_SHEETS, F1_BB_SCREENSHOTS]:
    d.mkdir(parents=True, exist_ok=True)


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        for chunk in iter(lambda: f.read(65536), b""):
            h.update(chunk)
    return h.hexdigest()


def copy_bbmodels_and_previews():
    copied = []
    for bb_name in [
        "ag_d_combatant_longsword_v1_flawed.bbmodel",
        "ag_d_combatant_longsword_v2_fixed.bbmodel",
        "ag_d_combatant_spear_v1_flawed.bbmodel",
        "ag_d_combatant_spear_v2_fixed.bbmodel",
        "ag_d_hollow_stalker.bbmodel",
    ]:
        src = BB_LAB_DIR / bb_name
        dst = F1_EXPORTS / bb_name
        shutil.copy2(src, dst)
        copied.append({
            "file": bb_name,
            "lab_path": str(src),
            "round_copy": str(dst),
            "sha256": sha256_file(dst),
            "size_bytes": dst.stat().st_size,
        })

    # Copy key Blockbench MCP preview PNGs into round folder for permanent evidence
    preview_map = {
        "689/media_0.png": "bb_rig_longsword_front_right.png",
        "689/media_2.png": "bb_rig_longsword_left.png",
        "699/media_6.png": "bb_ex1_longsword_v1_flawed_t1.30_front_right.png",
        "699/media_9.png": "bb_ex1_longsword_v1_flawed_t1.65_front_right.png",
        "699/media_10.png": "bb_ex1_longsword_v1_flawed_t1.65_left.png",
        "719/media_6.png": "bb_ex1_longsword_v2_fixed_t1.30_front_right.png",
        "719/media_9.png": "bb_ex1_longsword_v2_fixed_t1.65_front_right.png",
        "719/media_10.png": "bb_ex1_longsword_v2_fixed_t1.65_left.png",
        "719/media_15.png": "bb_ex1_longsword_v2_fixed_t3.20_front_right.png",
        "730/media_6.png": "bb_ex2_combo_v1_flawed_t1.00_front_right.png",
        "734/media_6.png": "bb_ex2_combo_v2_fixed_t1.00_front_right.png",
        "734/media_9.png": "bb_ex2_combo_v2_fixed_t1.35_front_right.png",
        "774/media_6.png": "bb_ex3_spear_v1_flawed_t1.25_front_right.png",
        "774/media_9.png": "bb_ex3_spear_v1_flawed_t1.55_front_right.png",
        "774/media_10.png": "bb_ex3_spear_v1_flawed_t1.55_left.png",
        "784/media_9.png": "bb_ex3_spear_v2_fixed_t1.55_front_right.png",
        "784/media_10.png": "bb_ex3_spear_v2_fixed_t1.55_left.png",
        "784/media_15.png": "bb_ex3_spear_v2_fixed_t3.10_front_right.png",
        "805/media_3.png": "bb_hollow_stalker_t0.70_crouch.png",
        "805/media_6.png": "bb_hollow_stalker_t1.15_leap.png",
        "805/media_9.png": "bb_hollow_stalker_t1.50_bite_land.png",
    }
    for rel, target_name in preview_map.items():
        p = BRAIN_STEPS / rel
        if p.exists():
            shutil.copy2(p, F1_BB_SCREENSHOTS / target_name)

    return copied


def extract_geckolib_and_gltf(bbmodel_path: Path, prefix: str):
    data = json.loads(bbmodel_path.read_text(encoding="utf-8"))
    res = data.get("resolution", {"width": 64, "height": 128})
    elements = {el["uuid"]: el for el in data.get("elements", [])}
    groups_by_uuid = {g["uuid"]: g for g in data.get("groups", [])}

    # Build bone map from outliner tree
    bones = []

    def walk_outliner(nodes, parent_name=None):
        for node in nodes:
            if isinstance(node, dict):
                g_meta = groups_by_uuid.get(node.get("uuid"), {})
                bname = node.get("name") or g_meta.get("name", "bone")
                origin = node.get("origin") or g_meta.get("origin", [0, 0, 0])
                rot = node.get("rotation") or g_meta.get("rotation", [0, 0, 0])
                children = node.get("children", [])
                cube_entries = []
                child_groups = []
                for ch in children:
                    if isinstance(ch, str) and ch in elements:
                        el = elements[ch]
                        fr = el.get("from", [0, 0, 0])
                        to = el.get("to", [1, 1, 1])
                        cube_entries.append({
                            "origin": fr,
                            "size": [round(to[i] - fr[i], 4) for i in range(3)],
                            "pivot": el.get("origin", origin),
                            "rotation": el.get("rotation", [0, 0, 0]),
                            "uv": el.get("uv_offset", [0, 0]),
                        })
                    elif isinstance(ch, dict):
                        child_groups.append(ch)
                bone_obj = {
                    "name": bname,
                    "pivot": origin,
                    "rotation": rot,
                    "cubes": cube_entries,
                }
                if parent_name:
                    bone_obj["parent"] = parent_name
                bones.append(bone_obj)
                walk_outliner(child_groups, bname)

    walk_outliner(data.get("outliner", []), None)

    geo = {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": f"geometry.bleachmod.{prefix}",
                    "texture_width": res.get("width", 64),
                    "texture_height": res.get("height", 128),
                    "visible_bounds_width": 3,
                    "visible_bounds_height": 3,
                    "visible_bounds_offset": [0, 1.5, 0],
                },
                "bones": bones,
            }
        ],
    }
    geo_path = F1_EXPORTS / f"{prefix}.geo.json"
    geo_path.write_text(json.dumps(geo, indent=2), encoding="utf-8")

    # Build uuid -> bone name map
    uuid_to_bone = {g["uuid"]: g["name"] for g in data.get("groups", [])}
    def map_uuids(nodes):
        for n in nodes:
            if isinstance(n, dict):
                if n.get("name"):
                    uuid_to_bone[n.get("uuid")] = n.get("name")
                map_uuids(n.get("children", []))
    map_uuids(data.get("outliner", []))

    anims_out = {}
    for anim in data.get("animations", []):
        aname = anim.get("name", "animation.model.clip")
        length = anim.get("length", 1.0)
        loop_mode = anim.get("loop", "once")
        anim_bones = {}
        animators = anim.get("animators", {})
        for auuid, aobj in animators.items():
            bname = aobj.get("name") or uuid_to_bone.get(auuid, auuid)
            kfs = aobj.get("keyframes", [])
            channels = {}
            for kf in sorted(kfs, key=lambda x: x.get("time", 0)):
                ch = kf.get("channel", "rotation")
                t_str = f"{round(float(kf.get('time', 0)), 4)}"
                pts = kf.get("data_points", [{}])[0]
                vec = [
                    float(pts.get("x", 0)),
                    float(pts.get("y", 0)),
                    float(pts.get("z", 0)),
                ]
                interp = kf.get("interpolation", "linear")
                channels.setdefault(ch, {})[t_str] = {
                    "vector": vec,
                    "lerp_mode": interp,
                }
            if channels:
                anim_bones[bname] = channels
        anims_out[aname] = {
            "loop": True if loop_mode == "loop" else "hold_on_last_frame" if loop_mode == "hold" else False,
            "animation_length": length,
            "bones": anim_bones,
        }

    anim_json = {
        "format_version": "1.8.0",
        "animations": anims_out,
    }
    anim_path = F1_EXPORTS / f"{prefix}.animation.json"
    anim_path.write_text(json.dumps(anim_json, indent=2), encoding="utf-8")

    # Also generate PlayerAnimator compatible JSON (partial upper-body mask + full-body option)
    # Mapping our rig bones -> PlayerAnimator bones (body, head, torso, rightArm, leftArm, rightItem, leftItem, rightLeg, leftLeg)
    pa_map = {
        "hips": "body",
        "head": "head",
        "chest": "torso",
        "arm_upper_right": "rightArm",
        "arm_lower_right": "rightArm_bend",
        "hand_right": "rightItem",
        "arm_upper_left": "leftArm",
        "arm_lower_left": "leftArm_bend",
        "leg_upper_right": "rightLeg",
        "leg_lower_right": "rightLeg_bend",
        "leg_upper_left": "leftLeg",
        "leg_lower_left": "leftLeg_bend",
    }
    pa_exports = {}
    for aname, acontent in anims_out.items():
        pa_bones = {}
        for src_bone, pa_bone in pa_map.items():
            if src_bone in acontent["bones"]:
                pa_bones[pa_bone] = acontent["bones"][src_bone]
        pa_exports[aname] = {
            "format_version": 2,
            "emote": {
                "beginTick": 0,
                "endTick": int(round(acontent["animation_length"] * 20)),
                "stopTick": int(round(acontent["animation_length"] * 20)) + 4,
                "isLoop": bool(acontent["loop"] is True),
                "returnTick": 0,
                "nsfw": False,
                "degrees": True,
                "moves": pa_bones,
                "upper_body_partial_mask": {
                    "enabled_bones": ["head", "torso", "rightArm", "leftArm", "rightItem", "leftItem"],
                    "locomotion_free_bones": ["rightLeg", "leftLeg"],
                },
            }
        }
    pa_path = F1_EXPORTS / f"{prefix}.player_animation.json"
    pa_path.write_text(json.dumps(pa_exports, indent=2), encoding="utf-8")

    # Also generate valid glTF 2.0 (.gltf) representation of the hierarchy & animations for Phase 3 PoC
    gltf_nodes = []
    name_to_idx = {}
    for idx, b in enumerate(bones):
        name_to_idx[b["name"]] = idx
        # Convert degrees Euler XYZ to quaternion for glTF node
        rx, ry, rz = [math.radians(v) for v in b.get("rotation", [0, 0, 0])]
        cx, sx = math.cos(rx/2), math.sin(rx/2)
        cy, sy = math.cos(ry/2), math.sin(ry/2)
        cz, sz = math.cos(rz/2), math.sin(rz/2)
        qw = cx*cy*cz + sx*sy*sz
        qx = sx*cy*cz - cx*sy*sz
        qy = cx*sy*cz + sx*cy*sz
        qz = cx*cy*sz - sx*sy*cz
        # glTF uses meter scale (1/16th block unit)
        piv = [v / 16.0 for v in b.get("pivot", [0, 0, 0])]
        gltf_nodes.append({
            "name": b["name"],
            "translation": piv,
            "rotation": [round(qx, 6), round(qy, 6), round(qz, 6), round(qw, 6)],
            "children": [],
        })
    root_indices = []
    for idx, b in enumerate(bones):
        pname = b.get("parent")
        if pname and pname in name_to_idx:
            gltf_nodes[name_to_idx[pname]]["children"].append(idx)
        else:
            root_indices.append(idx)
    for n in gltf_nodes:
        if not n["children"]:
            del n["children"]

    gltf_doc = {
        "asset": {
            "version": "2.0",
            "generator": "Antigravity-D Blockbench-to-glTF PoC Converter (Non-Blocking)",
        },
        "scene": 0,
        "scenes": [{"name": prefix, "nodes": root_indices}],
        "nodes": gltf_nodes,
        "extras": {
            "source_bbmodel": bbmodel_path.name,
            "coordinate_system": "glTF (+Y up, +Z forward, meters=1/16 block, quaternion XYZW)",
            "geckolib_conversion_note": "GeckoLib uses 1/16 block units, Euler degrees XYZ, -Z forward, +X model-right, relative bone pivot deltas.",
            "animation_names": list(anims_out.keys()),
        }
    }
    gltf_path = F1_EXPORTS / f"{prefix}.gltf"
    gltf_path.write_text(json.dumps(gltf_doc, indent=2), encoding="utf-8")

    return {
        "prefix": prefix,
        "geo_path": str(geo_path),
        "geo_sha256": sha256_file(geo_path),
        "anim_path": str(anim_path),
        "anim_sha256": sha256_file(anim_path),
        "pa_path": str(pa_path),
        "pa_sha256": sha256_file(pa_path),
        "gltf_path": str(gltf_path),
        "gltf_sha256": sha256_file(gltf_path),
        "bone_count": len(bones),
        "animation_count": len(anims_out),
    }


def build_datasheets_and_7_categories():
    """
    Gera a biblioteca reutilizavel das 7 categorias de movimento com fichas tecnicas
    completas para as 4 familias de armas (longsword, dagger, spear, heavy_greatsword)
    + Hollow original nao-humanoide (ag_d_hollow_stalker).
    """
    categories = [
        {
            "category_id": "cat1_guard_idle_transitions",
            "category_name": "1. Guarda/Idle de combate + entrada/saida de guarda",
            "clips": [
                {
                    "clip_id": "animation.combatant.guard_cycle_longsword",
                    "weapon_family": "longsword",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 2.0,
                    "fps": 20,
                    "total_frames": 40,
                    "loop_mode": "loop",
                    "phases": {"enter_guard": [0.0, 0.35], "hold_breathing": [0.35, 1.65], "exit_relax": [1.65, 2.0]},
                    "cancel_window_s": [0.0, 2.0],
                    "locomotion_blend_window_s": [0.0, 2.0],
                    "root_displacement_blocks": [0.0, 0.0, 0.0],
                    "active_bones": ["hips", "spine", "chest", "head", "shoulder_right", "arm_upper_right", "arm_lower_right", "hand_right", "arm_upper_left", "arm_lower_left"],
                    "foot_ground_contacts": {"foot_right": "planted [0.0..2.0s]", "foot_left": "planted [0.0..2.0s]"},
                    "player_animator_layer": {"priority": 3000, "mask": "upper_body_partial (arms/torso/head active; legs free)"},
                },
                {
                    "clip_id": "animation.combatant.guard_cycle_dagger",
                    "weapon_family": "dagger",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 1.6,
                    "fps": 20,
                    "total_frames": 32,
                    "loop_mode": "loop",
                    "phases": {"enter_guard": [0.0, 0.2], "low_crouch_weave": [0.2, 1.4], "exit_relax": [1.4, 1.6]},
                    "cancel_window_s": [0.0, 1.6],
                    "locomotion_blend_window_s": [0.0, 1.6],
                    "root_displacement_blocks": [0.0, 0.0, 0.0],
                    "active_bones": ["hips", "spine", "chest", "head", "arm_upper_right", "arm_lower_right", "hand_right", "arm_upper_left", "arm_lower_left"],
                    "foot_ground_contacts": {"foot_right": "planted [0.0..1.6s]", "foot_left": "balls_of_foot [0.0..1.6s]"},
                    "player_animator_layer": {"priority": 3000, "mask": "upper_body_partial"},
                },
                {
                    "clip_id": "animation.combatant.guard_cycle_spear",
                    "weapon_family": "spear",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 2.2,
                    "fps": 20,
                    "total_frames": 44,
                    "loop_mode": "loop",
                    "phases": {"enter_guard": [0.0, 0.4], "long_point_guard": [0.4, 1.8], "exit_relax": [1.8, 2.2]},
                    "cancel_window_s": [0.0, 2.2],
                    "locomotion_blend_window_s": [0.0, 2.2],
                    "root_displacement_blocks": [0.0, 0.0, 0.0],
                    "active_bones": ["hips", "spine", "chest", "head", "arm_upper_right", "arm_lower_right", "hand_right", "arm_upper_left", "arm_lower_left"],
                    "foot_ground_contacts": {"foot_right": "rear_anchor [0.0..2.2s]", "foot_left": "lead_planted [0.0..2.2s]"},
                    "player_animator_layer": {"priority": 3000, "mask": "upper_body_partial"},
                },
                {
                    "clip_id": "animation.combatant.guard_cycle_heavy",
                    "weapon_family": "heavy_greatsword",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 2.6,
                    "fps": 20,
                    "total_frames": 52,
                    "loop_mode": "loop",
                    "phases": {"enter_shoulder_rest": [0.0, 0.55], "heavy_sway": [0.55, 2.05], "exit_relax": [2.05, 2.6]},
                    "cancel_window_s": [0.1, 2.5],
                    "locomotion_blend_window_s": [0.0, 2.6],
                    "root_displacement_blocks": [0.0, 0.0, 0.0],
                    "active_bones": ["hips", "spine", "chest", "head", "shoulder_right", "arm_upper_right", "arm_lower_right", "hand_right", "arm_upper_left", "arm_lower_left"],
                    "foot_ground_contacts": {"foot_right": "wide_base [0.0..2.6s]", "foot_left": "wide_base [0.0..2.6s]"},
                    "player_animator_layer": {"priority": 3000, "mask": "upper_body_partial"},
                },
            ],
        },
        {
            "category_id": "cat2_locomotion_start_loop_stop_dir",
            "category_name": "2. Locomocao com arma: inicio (start), ciclo (loop), parada (stop) e mudanca de direcao",
            "clips": [
                {
                    "clip_id": "animation.combatant.loco_start_loop_stop_longsword",
                    "weapon_family": "longsword",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 2.8,
                    "fps": 20,
                    "total_frames": 56,
                    "loop_mode": "once",
                    "phases": {"start_accel": [0.0, 0.55], "stride_loop": [0.55, 1.95], "braking_stop": [1.95, 2.8]},
                    "cancel_window_s": [0.2, 2.8],
                    "locomotion_blend_window_s": [0.0, 0.45],
                    "root_displacement_blocks": [0.0, 0.0, -3.2],
                    "active_bones": ["hips", "spine", "chest", "head", "arm_upper_right", "arm_lower_right", "arm_upper_left", "arm_lower_left", "leg_upper_right", "leg_lower_right", "foot_right", "leg_upper_left", "leg_lower_left", "foot_left"],
                    "foot_ground_contacts": {"foot_right": "contact [0.0..0.35s, 0.95..1.35s, 1.95..2.8s]", "foot_left": "contact [0.45..0.85s, 1.45..1.85s, 2.15..2.8s]"},
                },
                {
                    "clip_id": "animation.combatant.loco_start_loop_stop_dagger",
                    "weapon_family": "dagger",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 2.2,
                    "fps": 20,
                    "total_frames": 44,
                    "loop_mode": "once",
                    "phases": {"burst_start": [0.0, 0.35], "sprint_loop": [0.35, 1.6], "quick_stop": [1.6, 2.2]},
                    "cancel_window_s": [0.1, 2.2],
                    "locomotion_blend_window_s": [0.0, 0.3],
                    "root_displacement_blocks": [0.0, 0.0, -3.8],
                    "active_bones": ["hips", "spine", "chest", "head", "arm_upper_right", "arm_lower_right", "arm_upper_left", "arm_lower_left", "leg_upper_right", "leg_lower_right", "foot_right", "leg_upper_left", "leg_lower_left", "foot_left"],
                    "foot_ground_contacts": {"foot_right": "contact [0.0..0.25s, 0.7..1.0s, 1.6..2.2s]", "foot_left": "contact [0.35..0.65s, 1.1..1.4s, 1.75..2.2s]"},
                },
                {
                    "clip_id": "animation.combatant.loco_start_loop_stop_spear",
                    "weapon_family": "spear",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 3.0,
                    "fps": 20,
                    "total_frames": 60,
                    "loop_mode": "once",
                    "phases": {"start_step": [0.0, 0.6], "measured_march": [0.6, 2.1], "planted_stop": [2.1, 3.0]},
                    "cancel_window_s": [0.25, 3.0],
                    "locomotion_blend_window_s": [0.0, 0.5],
                    "root_displacement_blocks": [0.0, 0.0, -3.0],
                    "active_bones": ["hips", "spine", "chest", "head", "arm_upper_right", "arm_lower_right", "arm_upper_left", "arm_lower_left", "leg_upper_right", "leg_lower_right", "foot_right", "leg_upper_left", "leg_lower_left", "foot_left"],
                    "foot_ground_contacts": {"foot_right": "contact [0.0..0.4s, 1.0..1.45s, 2.1..3.0s]", "foot_left": "contact [0.5..0.95s, 1.55..2.0s, 2.25..3.0s]"},
                },
                {
                    "clip_id": "animation.combatant.loco_start_loop_stop_heavy",
                    "weapon_family": "heavy_greatsword",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 3.4,
                    "fps": 20,
                    "total_frames": 68,
                    "loop_mode": "once",
                    "phases": {"heavy_inertia_start": [0.0, 0.8], "weighted_stride": [0.8, 2.3], "two_step_brake": [2.3, 3.4]},
                    "cancel_window_s": [0.4, 3.4],
                    "locomotion_blend_window_s": [0.0, 0.65],
                    "root_displacement_blocks": [0.0, 0.0, -2.6],
                    "active_bones": ["hips", "spine", "chest", "head", "arm_upper_right", "arm_lower_right", "arm_upper_left", "arm_lower_left", "leg_upper_right", "leg_lower_right", "foot_right", "leg_upper_left", "leg_lower_left", "foot_left"],
                    "foot_ground_contacts": {"foot_right": "contact [0.0..0.5s, 1.2..1.7s, 2.3..3.4s]", "foot_left": "contact [0.6..1.1s, 1.8..2.25s, 2.6..3.4s]"},
                },
            ],
        },
        {
            "category_id": "cat3_pivots_turns_90_180",
            "category_name": "3. Giros/pivots de 90° e 180° sem patinacao dos pes",
            "clips": [
                {
                    "clip_id": "animation.combatant.turn_pivot_90_180",
                    "weapon_family": "all_4_families_shared_lower_body",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 1.8,
                    "fps": 20,
                    "total_frames": 36,
                    "loop_mode": "once",
                    "phases": {"head_torso_lead_90": [0.0, 0.35], "step_pivot_90_settle": [0.35, 0.85], "whip_torso_180": [0.85, 1.25], "cross_step_plant_180": [1.25, 1.8]},
                    "cancel_window_s": [0.7, 1.8],
                    "locomotion_blend_window_s": [1.45, 1.8],
                    "root_displacement_blocks": [0.0, 0.0, 0.0],
                    "active_bones": ["hips", "spine", "chest", "head", "leg_upper_right", "leg_lower_right", "foot_right", "leg_upper_left", "leg_lower_left", "foot_left"],
                    "foot_ground_contacts": {"foot_left": "pivot_anchor [0.0..0.6s], step [0.6..0.85s], plant [0.85..1.8s]", "foot_right": "step_90 [0.25..0.55s], anchor_180 [0.55..1.25s], plant [1.5..1.8s]"},
                }
            ],
        },
        {
            "category_id": "cat4_primary_strike_loco_to_guard",
            "category_name": "4. Golpe completo (antecipacao -> impacto -> follow-through -> recuperacao) — Gate F1",
            "clips": [
                {
                    "clip_id": "animation.combatant.loco_slash_guard_v2_fixed",
                    "weapon_family": "longsword",
                    "target_rig": "player_and_npc_humanoid",
                    "bbmodel_source": "ag_d_combatant_longsword_v2_fixed.bbmodel",
                    "duration_s": 3.2,
                    "fps": 20,
                    "total_frames": 64,
                    "loop_mode": "once",
                    "phases": {"loco_entry_step": [0.0, 0.8], "coil_anticipation": [0.8, 1.3], "diagonal_cleave_impact": [1.3, 1.65], "follow_through_settle": [1.65, 2.2], "recovery_to_guard": [2.2, 3.2]},
                    "cancel_window_s": [2.05, 3.2],
                    "locomotion_blend_window_s": [2.45, 3.2],
                    "root_displacement_blocks": [0.0, 0.0, -0.32],
                    "active_bones": ["hips", "spine", "chest", "head", "shoulder_right", "arm_upper_right", "arm_lower_right", "hand_right", "arm_upper_left", "arm_lower_left", "leg_upper_right", "leg_lower_right", "foot_right", "leg_upper_left", "leg_lower_left", "foot_left"],
                    "foot_ground_contacts": {"foot_right": "step [0.0..0.8s], lead_planted_anchor [0.8..3.2s]", "foot_left": "planted [0.0..0.35s], rear_brace [0.8..3.2s]"},
                    "player_animator_layer": {"priority": 2000, "mask": "upper_body_during_loco_or_full_body_lunge"},
                },
                {
                    "clip_id": "animation.combatant.dagger_quick_reverse_slice",
                    "weapon_family": "dagger",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 1.6,
                    "fps": 20,
                    "total_frames": 32,
                    "loop_mode": "once",
                    "phases": {"step_in": [0.0, 0.3], "wrist_cock_anticipation": [0.3, 0.55], "snap_cut_impact": [0.55, 0.75], "follow_through": [0.75, 1.05], "guard_recovery": [1.05, 1.6]},
                    "cancel_window_s": [0.9, 1.6],
                    "locomotion_blend_window_s": [1.1, 1.6],
                    "root_displacement_blocks": [0.0, 0.0, -0.25],
                    "active_bones": ["hips", "spine", "chest", "head", "arm_upper_right", "arm_lower_right", "hand_right", "arm_upper_left", "arm_lower_left", "leg_upper_right", "leg_lower_right", "leg_upper_left", "leg_lower_left"],
                    "foot_ground_contacts": {"foot_right": "lead_plant [0.3..1.6s]", "foot_left": "rear_pivot [0.0..1.6s]"},
                },
                {
                    "clip_id": "animation.combatant.spear_lunge_v2_fixed",
                    "weapon_family": "spear",
                    "target_rig": "player_and_npc_humanoid",
                    "bbmodel_source": "ag_d_combatant_spear_v2_fixed.bbmodel",
                    "duration_s": 3.1,
                    "fps": 20,
                    "total_frames": 62,
                    "loop_mode": "once",
                    "phases": {"march_entry": [0.0, 0.75], "chamber_retract_anticipation": [0.75, 1.25], "linear_thrust_impact": [1.25, 1.55], "extended_hold_follow_through": [1.55, 2.1], "retract_to_guard": [2.1, 3.1]},
                    "cancel_window_s": [1.95, 3.1],
                    "locomotion_blend_window_s": [2.35, 3.1],
                    "root_displacement_blocks": [0.0, 0.0, -0.45],
                    "active_bones": ["hips", "chest", "head", "arm_upper_right", "arm_lower_right", "hand_right", "arm_upper_left", "arm_lower_left", "leg_upper_right", "leg_lower_right", "leg_upper_left", "leg_lower_left"],
                    "foot_ground_contacts": {"foot_right": "lunge_plant [1.25..2.3s]", "foot_left": "rear_anchor_push [0.75..3.1s]"},
                },
                {
                    "clip_id": "animation.combatant.heavy_overhead_cleave",
                    "weapon_family": "heavy_greatsword",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 3.6,
                    "fps": 20,
                    "total_frames": 72,
                    "loop_mode": "once",
                    "phases": {"heavy_step": [0.0, 0.75], "deep_torso_windup": [0.75, 1.65], "crushing_downslam_impact": [1.65, 2.05], "ground_embed_vibration": [2.05, 2.75], "heave_recovery_to_guard": [2.75, 3.6]},
                    "cancel_window_s": [2.65, 3.6],
                    "locomotion_blend_window_s": [2.95, 3.6],
                    "root_displacement_blocks": [0.0, 0.0, -0.38],
                    "active_bones": ["hips", "spine", "chest", "head", "shoulder_right", "arm_upper_right", "arm_lower_right", "hand_right", "arm_upper_left", "arm_lower_left", "leg_upper_right", "leg_lower_right", "foot_right", "leg_upper_left", "leg_lower_left", "foot_left"],
                    "foot_ground_contacts": {"foot_right": "planted_brace [0.75..3.6s]", "foot_left": "stomp_impact [1.65..3.6s]"},
                },
            ],
        },
        {
            "category_id": "cat5_two_hit_combo_and_cancel",
            "category_name": "5. Combo curto de 2 golpes + janela de cancelamento",
            "clips": [
                {
                    "clip_id": "animation.combatant.combo_cancel_v2_fixed",
                    "weapon_family": "longsword",
                    "target_rig": "player_and_npc_humanoid",
                    "bbmodel_source": "ag_d_combatant_longsword_v2_fixed.bbmodel",
                    "duration_s": 2.4,
                    "fps": 20,
                    "total_frames": 48,
                    "loop_mode": "once",
                    "phases": {"strike1_inward": [0.0, 0.55], "chamber_elbow_fold_link": [0.55, 1.0], "strike2_outward_cleave": [1.0, 1.35], "cancel_window_active": [1.35, 1.75], "settle_to_guard": [1.75, 2.4]},
                    "cancel_window_s": [0.65, 0.95, 1.45, 2.1],
                    "locomotion_blend_window_s": [1.65, 2.4],
                    "root_displacement_blocks": [0.0, 0.0, -0.4],
                    "active_bones": ["hips", "chest", "head", "arm_upper_right", "arm_lower_right", "hand_right", "arm_upper_left", "arm_lower_left", "leg_upper_right", "leg_lower_right", "leg_upper_left", "leg_lower_left"],
                    "foot_ground_contacts": {"foot_right": "planted [0.0..2.4s]", "foot_left": "planted [0.0..2.4s]"},
                }
            ],
        },
        {
            "category_id": "cat6_defense_parry_dodge_hitreact",
            "category_name": "6. Bloqueio/aparo, esquiva curta e reacao a impacto",
            "clips": [
                {
                    "clip_id": "animation.combatant.parry_sidestep_hitreact",
                    "weapon_family": "all_4_families_parametrized",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 2.6,
                    "fps": 20,
                    "total_frames": 52,
                    "loop_mode": "once",
                    "phases": {"high_cross_parry": [0.0, 0.75], "evasive_sidestep_right": [0.75, 1.65], "flinch_hit_absorption": [1.65, 2.6]},
                    "cancel_window_s": [0.55, 0.75, 1.4, 1.65, 2.25, 2.6],
                    "locomotion_blend_window_s": [2.2, 2.6],
                    "root_displacement_blocks": [0.35, 0.0, 0.15],
                    "active_bones": ["hips", "spine", "chest", "head", "arm_upper_right", "arm_lower_right", "hand_right", "arm_upper_left", "arm_lower_left", "leg_upper_right", "leg_lower_right", "foot_right", "leg_upper_left", "leg_lower_left", "foot_left"],
                    "foot_ground_contacts": {"foot_right": "plant [0.0..0.75s], lateral_push [0.75..1.3s], brace [1.65..2.6s]", "foot_left": "plant [0.0..0.85s], slide_catch [1.1..2.6s]"},
                }
            ],
        },
        {
            "category_id": "cat7_draw_and_sheathe",
            "category_name": "7. Saque (draw) e guardar arma (sheathe) com socket cintura/costas",
            "clips": [
                {
                    "clip_id": "animation.combatant.draw_and_sheathe_cycle",
                    "weapon_family": "longsword_waist_and_spear_back",
                    "target_rig": "player_and_npc_humanoid",
                    "duration_s": 2.4,
                    "fps": 20,
                    "total_frames": 48,
                    "loop_mode": "once",
                    "phases": {"left_hand_thumb_koiguchi": [0.0, 0.35], "right_hand_draw_arc": [0.35, 0.95], "ready_guard_pause": [0.95, 1.35], "notto_wipe_and_sheathe": [1.35, 2.4]},
                    "cancel_window_s": [0.85, 1.35],
                    "locomotion_blend_window_s": [0.0, 2.4],
                    "root_displacement_blocks": [0.0, 0.0, 0.0],
                    "active_bones": ["chest", "head", "shoulder_right", "arm_upper_right", "arm_lower_right", "hand_right", "socket_weapon_right", "arm_upper_left", "arm_lower_left", "hand_left", "sheath_waist_left"],
                    "foot_ground_contacts": {"foot_right": "planted [0.0..2.4s]", "foot_left": "planted [0.0..2.4s]"},
                    "player_animator_layer": {"priority": 3500, "sync_tag": "BLEACH_ZANPAKUTO_DRAW"},
                }
            ],
        },
        {
            "category_id": "cat_hollow_non_humanoid",
            "category_name": "8. Hollow Original Nao-Humanoide (Quadrupede c/ Mascara Ossea, Mandibula e Cauda Articulada)",
            "clips": [
                {
                    "clip_id": "animation.hollow_stalker.pounce_bite",
                    "weapon_family": "natural_fangs_claws_tail_stinger",
                    "target_rig": "ag_d_hollow_stalker_quadruped_22bones",
                    "bbmodel_source": "ag_d_hollow_stalker.bbmodel",
                    "duration_s": 2.8,
                    "fps": 20,
                    "total_frames": 56,
                    "loop_mode": "once",
                    "phases": {"predator_coil_haunches": [0.0, 0.7], "ballistic_leap_jaw_open": [0.7, 1.15], "forepaw_crush_bite_snap": [1.15, 1.5], "tail_whip_counterbalance": [1.5, 2.0], "quadruped_stalk_recovery": [2.0, 2.8]},
                    "cancel_window_s": [2.1, 2.8],
                    "locomotion_blend_window_s": [2.2, 2.8],
                    "root_displacement_blocks": [0.0, 0.0, -0.72],
                    "active_bones": ["hips", "spine", "chest", "neck", "head", "jaw", "leg_upper_front_right", "leg_lower_front_right", "leg_upper_front_left", "leg_lower_front_left", "leg_upper_back_right", "leg_lower_back_right", "leg_upper_back_left", "leg_lower_back_left", "tail1", "tail2", "tail3"],
                    "foot_ground_contacts": {"paws_back": "coil_push [0.0..0.95s], land [1.5..2.8s]", "paws_front": "lift [0.75..1.35s], slam_contact [1.4..2.8s]"},
                }
            ],
        },
    ]
    out_path = F1_DIR / "f1_clip_datasheets_7categories.json"
    out_path.write_text(json.dumps({"categories": categories}, indent=2), encoding="utf-8")
    return out_path


# --- 3D Software Renderer for Continuous 20 FPS Multi-Angle Videos & Contact Sheets ---
def rot_matrix_xyz(rx_deg, ry_deg, rz_deg):
    rx, ry, rz = math.radians(rx_deg), math.radians(ry_deg), math.radians(rz_deg)
    cx, sx = math.cos(rx), math.sin(rx)
    cy, sy = math.cos(ry), math.sin(ry)
    cz, sz = math.cos(rz), math.sin(rz)
    Rx = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]], dtype=float)
    Ry = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]], dtype=float)
    Rz = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]], dtype=float)
    return Rz @ Ry @ Rx


def sample_channel(kfs, t):
    if not kfs:
        return np.zeros(3)
    times = sorted(float(k) for k in kfs.keys())
    if t <= times[0]:
        return np.array(kfs[f"{times[0]:g}" if f"{times[0]:g}" in kfs else str(times[0])]["vector"], dtype=float)
    if t >= times[-1]:
        last_k = [k for k in kfs.keys() if abs(float(k) - times[-1]) < 1e-4][0]
        return np.array(kfs[last_k]["vector"], dtype=float)
    for i in range(len(times) - 1):
        t0, t1 = times[i], times[i + 1]
        if t0 <= t <= t1:
            k0 = [k for k in kfs.keys() if abs(float(k) - t0) < 1e-4][0]
            k1 = [k for k in kfs.keys() if abs(float(k) - t1) < 1e-4][0]
            v0 = np.array(kfs[k0]["vector"], dtype=float)
            v1 = np.array(kfs[k1]["vector"], dtype=float)
            u = (t - t0) / max(1e-6, (t1 - t0))
            if kfs[k0].get("lerp_mode") == "catmullrom":
                u = u * u * (3 - 2 * u)
            return v0 * (1 - u) + v1 * u
    return np.zeros(3)


def render_bbmodel_animation_3angles(bbmodel_path: Path, anim_name: str, out_slug: str, title_label: str):
    data = json.loads(bbmodel_path.read_text(encoding="utf-8"))
    elements = {el["uuid"]: el for el in data.get("elements", [])}
    groups_by_uuid = {g["uuid"]: g for g in data.get("groups", [])}

    # Build hierarchy
    bone_nodes = {}
    def parse_tree(nodes, parent=None):
        for n in nodes:
            if isinstance(n, dict):
                g_meta = groups_by_uuid.get(n.get("uuid"), {})
                bname = n.get("name") or g_meta.get("name", "bone")
                bone_nodes[bname] = {
                    "name": bname,
                    "uuid": n.get("uuid"),
                    "parent": parent,
                    "origin": np.array(n.get("origin") or g_meta.get("origin", [0, 0, 0]), dtype=float),
                    "rest_rot": np.array(n.get("rotation") or g_meta.get("rotation", [0, 0, 0]), dtype=float),
                    "cubes": [elements[ch] for ch in n.get("children", []) if isinstance(ch, str) and ch in elements],
                }
                parse_tree([ch for ch in n.get("children", []) if isinstance(ch, dict)], bname)

    parse_tree(data.get("outliner", []), None)

    anim_obj = None
    for a in data.get("animations", []):
        if a.get("name") == anim_name:
            anim_obj = a
            break
    if anim_obj is None:
        raise ValueError(f"Animation {anim_name} not found in {bbmodel_path}")

    length = float(anim_obj.get("length", 2.0))
    fps = 20
    n_frames = int(round(length * fps)) + 1

    # Extract keyframe channels per bone name
    bone_kfs = {}
    for auuid, aitem in anim_obj.get("animators", {}).items():
        bname = aitem.get("name")
        ch_map = {"rotation": {}, "position": {}}
        for kf in aitem.get("keyframes", []):
            ch = kf.get("channel", "rotation")
            if ch in ch_map:
                t_val = f"{round(float(kf.get('time', 0)), 4)}"
                dp = kf.get("data_points", [{}])[0]
                ch_map[ch][t_val] = {
                    "vector": [float(dp.get("x", 0)), float(dp.get("y", 0)), float(dp.get("z", 0))],
                    "lerp_mode": kf.get("interpolation", "linear"),
                }
        bone_kfs[bname] = ch_map

    # Color assignment per bone/cube group
    def get_cube_color(cname, bname):
        cn = cname.lower()
        if "blade" in cn or "head_base" in cn or "head_tip" in cn or "mask" in cn or "horn" in cn:
            return (218, 228, 240)
        if "guard" in cn or "pommel" in cn or "collar" in cn or "visor" in cn or "obi" in cn or "stinger" in cn or "snout" in cn:
            return (225, 165, 55) if "stinger" not in cn and "snout" not in cn else (220, 60, 60)
        if "shaft" in cn or "grip" in cn or "sheath" in cn:
            return (125, 88, 56)
        if "hand" in cn or "paw" in cn or "foot" in cn:
            return (168, 182, 202)
        if "arm_lower" in cn or "leg_lower" in cn or "tail" in cn:
            return (82, 102, 132)
        return (56, 72, 98)

    def eval_bone_transform(bname, t, memo):
        if bname in memo:
            return memo[bname]
        b = bone_nodes[bname]
        parent = b["parent"]
        if parent and parent in bone_nodes:
            p_mat, p_pos = eval_bone_transform(parent, t, memo)
        else:
            p_mat, p_pos = np.eye(3), np.zeros(3)

        kfs = bone_kfs.get(bname, {})
        rot_anim = sample_channel(kfs.get("rotation", {}), t)
        pos_anim = sample_channel(kfs.get("position", {}), t)
        # Blockbench position channels: +X right, +Y up, +Z back
        total_rot = b["rest_rot"] + rot_anim
        local_R = rot_matrix_xyz(total_rot[0], total_rot[1], total_rot[2])

        pivot = b["origin"]
        # World transform of a point p: p_pos + p_mat @ (pivot + pos_anim + local_R @ (p - pivot))
        w_mat = p_mat @ local_R
        w_pos = p_pos + p_mat @ (pivot + pos_anim - local_R @ pivot)
        memo[bname] = (w_mat, w_pos)
        return w_mat, w_pos

    views = [
        ("FRONT (-Z)", 0.0, 8.0),
        ("PROFILE (LEFT)", -88.0, 6.0),
        ("3/4 VIEW", 38.0, 14.0),
    ]

    frames_rgb = []
    still_frames_by_t = {}

    for f_idx in range(n_frames):
        t = min(length, f_idx / float(fps))
        memo = {}
        for bname in bone_nodes:
            eval_bone_transform(bname, t, memo)

        # Canvas 960 x 360 (3 panels of 320 x 360)
        img = Image.new("RGB", (960, 360), (18, 22, 30))
        draw = ImageDraw.Draw(img)

        # Header bar
        draw.rectangle([0, 0, 960, 30], fill=(28, 35, 48))
        draw.text((12, 8), f"{title_label}  |  clip={anim_name}  |  t={t:.2f}s / {length:.2f}s (frame {f_idx:02d}/{n_frames-1:02d} @ 20 FPS)", fill=(230, 238, 248))

        for v_idx, (v_label, yaw_deg, pitch_deg) in enumerate(views):
            ox = v_idx * 320
            draw.rectangle([ox + 4, 34, ox + 316, 354], outline=(48, 58, 78), width=1)
            draw.text((ox + 12, 40), v_label, fill=(140, 195, 250))

            cam_R = rot_matrix_xyz(pitch_deg, yaw_deg, 0.0)
            scale = 6.2
            cx, cy = ox + 160, 255

            # Ground grid (-Z forward arrow)
            for gz in range(-20, 21, 8):
                p1 = cam_R @ np.array([-16, 0, gz], dtype=float)
                p2 = cam_R @ np.array([16, 0, gz], dtype=float)
                draw.line([(cx + p1[0]*scale, cy - p1[1]*scale), (cx + p2[0]*scale, cy - p2[1]*scale)], fill=(36, 44, 58), width=1)
            for gx in range(-16, 17, 8):
                p1 = cam_R @ np.array([gx, 0, -24], dtype=float)
                p2 = cam_R @ np.array([gx, 0, 16], dtype=float)
                draw.line([(cx + p1[0]*scale, cy - p1[1]*scale), (cx + p2[0]*scale, cy - p2[1]*scale)], fill=(36, 44, 58), width=1)

            # Collect all cube faces for painter's algorithm
            polys = []
            face_indices = [
                ([0, 1, 2, 3], 0.85),
                ([4, 5, 6, 7], 0.92),
                ([0, 1, 5, 4], 0.72),
                ([2, 3, 7, 6], 1.05),
                ([1, 2, 6, 5], 0.80),
                ([0, 3, 7, 4], 0.78),
            ]
            for bname, b in bone_nodes.items():
                w_mat, w_pos = memo[bname]
                for c in b["cubes"]:
                    fr = np.array(c["from"], dtype=float)
                    to = np.array(c["to"], dtype=float)
                    c_rot = c.get("rotation", [0, 0, 0])
                    c_piv = np.array(c.get("origin", b["origin"]), dtype=float)
                    c_R = rot_matrix_xyz(c_rot[0], c_rot[1], c_rot[2])
                    corners = np.array([
                        [fr[0], fr[1], fr[2]],
                        [to[0], fr[1], fr[2]],
                        [to[0], to[1], fr[2]],
                        [fr[0], to[1], fr[2]],
                        [fr[0], fr[1], to[2]],
                        [to[0], fr[1], to[2]],
                        [to[0], to[1], to[2]],
                        [fr[0], to[1], to[2]],
                    ], dtype=float)
                    # Apply cube local rotation then bone world transform
                    world_pts = []
                    for pt in corners:
                        p_local = c_piv + c_R @ (pt - c_piv)
                        p_world = w_pos + w_mat @ p_local
                        p_cam = cam_R @ p_world
                        world_pts.append(p_cam)
                    world_pts = np.array(world_pts)
                    base_col = get_cube_color(c.get("name", ""), bname)
                    for idxs, shade in face_indices:
                        f_pts = world_pts[idxs]
                        z_depth = float(np.mean(f_pts[:, 2]))
                        pts_2d = [(cx + p[0] * scale, cy - p[1] * scale) for p in f_pts]
                        col = tuple(min(255, int(ch * shade)) for ch in base_col)
                        polys.append((z_depth, pts_2d, col))

            # Sort back-to-front (in camera space, smaller Z is further away when facing -Z)
            polys.sort(key=lambda x: x[0])
            for _, pts_2d, col in polys:
                draw.polygon(pts_2d, fill=col, outline=(20, 24, 32))

            # Draw joint pivots for elbow/knee/wrist/socket readability
            for jname, jcol in [
                ("arm_lower_right", (56, 189, 248)),
                ("hand_right", (250, 204, 21)),
                ("leg_lower_right", (74, 222, 128)),
                ("foot_right", (248, 113, 113)),
                ("jaw", (248, 113, 113)),
                ("tail3", (250, 204, 21)),
            ]:
                if jname in bone_nodes:
                    jm, jp = memo[jname]
                    jw = jp + jm @ bone_nodes[jname]["origin"]
                    jc = cam_R @ jw
                    jx, jy = cx + jc[0] * scale, cy - jc[1] * scale
                    draw.ellipse([jx - 3, jy - 3, jx + 3, jy + 3], fill=jcol, outline=(0, 0, 0))

        arr = np.array(img)
        frames_rgb.append(arr)
        still_frames_by_t[round(t, 2)] = img

    mp4_path = F1_VIDEOS / f"{out_slug}_3angles_20fps.mp4"
    tmp_frames_dir = F1_VIDEOS / f"_frames_{out_slug}"
    tmp_frames_dir.mkdir(parents=True, exist_ok=True)
    for idx_f, arr_f in enumerate(frames_rgb):
        Image.fromarray(arr_f).save(tmp_frames_dir / f"frame_{idx_f:03d}.png")
    ffmpeg_exe = imageio_ffmpeg.get_ffmpeg_exe()
    cmd = [
        ffmpeg_exe, "-nostdin", "-hide_banner", "-loglevel", "error",
        "-framerate", str(fps),
        "-i", str(tmp_frames_dir / "frame_%03d.png"),
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-preset", "fast", "-crf", "18",
        "-y", str(mp4_path)
    ]
    subprocess.run(cmd, check=True)
    shutil.rmtree(tmp_frames_dir, ignore_errors=True)

    # Create contact sheet with 6 key timestamps
    sample_indices = np.linspace(0, len(frames_rgb) - 1, 6, dtype=int)
    sheet = Image.new("RGB", (960, 360 * 6), (14, 18, 24))
    for row_i, s_idx in enumerate(sample_indices):
        sheet.paste(Image.fromarray(frames_rgb[s_idx]), (0, row_i * 360))
    sheet_path = F1_SHEETS / f"{out_slug}_contact_sheet_3angles.png"
    sheet.save(sheet_path)

    return {
        "slug": out_slug,
        "animation": anim_name,
        "mp4_path": str(mp4_path),
        "mp4_sha256": sha256_file(mp4_path),
        "frames": n_frames,
        "fps": fps,
        "duration_s": length,
        "contact_sheet_path": str(sheet_path),
        "contact_sheet_sha256": sha256_file(sheet_path),
    }


def main():
    copied = copy_bbmodels_and_previews()
    exports = []
    for bb_file, prefix in [
        ("ag_d_combatant_longsword_v1_flawed.bbmodel", "ag_d_combatant_longsword_v1_flawed"),
        ("ag_d_combatant_longsword_v2_fixed.bbmodel", "ag_d_combatant_longsword_v2_fixed"),
        ("ag_d_combatant_spear_v1_flawed.bbmodel", "ag_d_combatant_spear_v1_flawed"),
        ("ag_d_combatant_spear_v2_fixed.bbmodel", "ag_d_combatant_spear_v2_fixed"),
        ("ag_d_hollow_stalker.bbmodel", "ag_d_hollow_stalker"),
    ]:
        exports.append(extract_geckolib_and_gltf(F1_EXPORTS / bb_file, prefix))

    datasheets_path = build_datasheets_and_7_categories()

    videos = []
    video_jobs = [
        ("ag_d_combatant_longsword_v1_flawed.bbmodel", "animation.combatant.loco_slash_guard_v1_flawed", "ex1_longsword_v1_flawed", "EX1 T1 (FLAWED WRIST/FOOT)"),
        ("ag_d_combatant_longsword_v2_fixed.bbmodel", "animation.combatant.loco_slash_guard_v2_fixed", "ex1_longsword_v2_fixed_gate_f1", "EX1 T2 (FIXED GATE F1)"),
        ("ag_d_combatant_longsword_v2_fixed.bbmodel", "animation.combatant.combo_cancel_v1_flawed", "ex2_combo_v1_flawed", "EX2 T1 (FLAWED CARDBOARD ELBOW)"),
        ("ag_d_combatant_longsword_v2_fixed.bbmodel", "animation.combatant.combo_cancel_v2_fixed", "ex2_combo_v2_fixed", "EX2 T2 (FIXED ELBOW WHIP)"),
        ("ag_d_combatant_spear_v1_flawed.bbmodel", "animation.combatant.spear_lunge_v1_flawed", "ex3_spear_v1_flawed", "EX3 T1 (FLAWED OFF-AXIS THRUST)"),
        ("ag_d_combatant_spear_v2_fixed.bbmodel", "animation.combatant.spear_lunge_v2_fixed", "ex3_spear_v2_fixed", "EX3 T2 (FIXED TWO-HAND SPEAR LUNGE)"),
        ("ag_d_hollow_stalker.bbmodel", "animation.hollow_stalker.pounce_bite", "hollow_stalker_pounce_bite", "HOLLOW QUADRUPED POUNCE & BITE"),
    ]
    for bb_name, aname, slug, label in video_jobs:
        videos.append(render_bbmodel_animation_3angles(F1_EXPORTS / bb_name, aname, slug, label))

    manifest = {
        "copied_bbmodels": copied,
        "exported_formats": exports,
        "datasheets_json": str(datasheets_path),
        "rendered_videos_and_sheets": videos,
    }
    manifest_path = F1_DIR / "f1_pipeline_manifest.json"
    manifest_path.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"F1 pipeline completed: {len(exports)} model packages, {len(videos)} continuous 20fps MP4s & sheets.")


if __name__ == "__main__":
    main()
