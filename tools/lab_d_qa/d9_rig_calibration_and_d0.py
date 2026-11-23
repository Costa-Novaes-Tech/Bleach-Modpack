"""
D9 Step 1: Visual Axis-Sign Calibration, Outliner Hierarchy Fix & Texture Symmetry Check.

Builds a disposable calibration .bbmodel (`ag_d_v3_calib.bbmodel`) from
`ag_rt_combatant_longsword_source.bbmodel`, fixes:
1. `socket_weapon_left` nested properly inside `hand_left` in BOTH `groups` and `outliner`.
2. Clean, symmetrical 64x128 character/armor texture + extra bottom swatch band (y=120..127)
   for weapon variants (Longsword, Spear, Heavy Kanabo, Offhand Talisman + Short Blade).
3. Calibration animation (`animation.calib.axis_check`) to visually verify X/Y/Z rotation signs
   across spine, chest, clavicles (shoulder_L/R), arms, elbows, legs, knees, ankles, and hips
   directly in Blockbench Desktop 5.2.2.
"""

from __future__ import annotations

import base64
import copy
import io
import json
import urllib.request
import uuid
from pathlib import Path

from PIL import Image, ImageDraw

WORKSPACE_ROOT = Path(
    r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack"
)
DESIGN_LAB_DIR = Path(
    r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261110_2115"
)
SOURCE_BBMODEL = Path(
    r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261110_1615\ag_rt_combatant_longsword_source.bbmodel"
)
ROUND_DOCS = (
    WORKSPACE_ROOT
    / "Docs"
    / "poderes"
    / "qa"
    / "antigravity"
    / "d"
    / "rodada-20261110-2115-rig-locomocao-visual"
)
CALIB_DIR = ROUND_DOCS / "calib"

DESIGN_LAB_DIR.mkdir(parents=True, exist_ok=True)
CALIB_DIR.mkdir(parents=True, exist_ok=True)


def call_bb(action: str, params: dict | None = None, timeout: int = 60) -> dict:
    req = urllib.request.Request(
        "http://127.0.0.1:8787/command",
        data=json.dumps({"action": action, "params": params or {}}).encode("utf-8"),
        headers={"Content-Type": "application/json"},
    )
    with urllib.request.urlopen(req, timeout=timeout) as resp:
        return json.load(resp)


def find_outliner_node(nodes: list, target_uuid: str) -> dict | None:
    for node in nodes:
        if isinstance(node, dict):
            if node.get("uuid") == target_uuid:
                return node
            found = find_outliner_node(node.get("children", []), target_uuid)
            if found is not None:
                return found
    return None


def polish_character_texture(src_data_url: str) -> str:
    """Fix left/right asymmetries, unify armor/blade tones, and add clean y=120..127 swatches."""
    b64 = src_data_url.split(",", 1)[1]
    im = Image.open(io.BytesIO(base64.b64decode(b64))).convert("RGBA")
    draw = ImageDraw.Draw(im)

    # Copy symmetric UV patches from right limb -> left limb where source was mismatched:
    # 1. arm_upper_right [0..16, 59..68] -> arm_upper_left [34..50, 59..68]
    patch_arm_r = im.crop((0, 59, 16, 68))
    im.paste(patch_arm_r, (34, 59))

    # 2. hand_right [0..14, 91..97] -> hand_left [36..50, 91..97]
    patch_hand_r = im.crop((0, 91, 14, 97))
    im.paste(patch_hand_r, (36, 91))

    # 3. pauldron_right [17..35, 70..78] -> pauldron_left [40..58, 70..78]
    patch_pauld_r = im.crop((17, 70, 35, 78))
    im.paste(patch_pauld_r, (40, 70))

    # 4. foot_right [17..33, 91..97] -> make both boots crisp dark armor w/ gold toe cap
    # Paint symmetrical dark leather/steel boots on both foot_right (17..33, 91..97) and foot_left (0..16, 99..105)
    dark_boot = (34, 42, 56, 255)
    boot_trim = (186, 146, 64, 255)
    draw.rectangle((17, 91, 33, 97), fill=dark_boot)
    draw.rectangle((22, 95, 25, 96), fill=boot_trim)  # north toe trim on foot_right
    draw.rectangle((0, 99, 16, 105), fill=dark_boot)
    draw.rectangle((5, 103, 8, 104), fill=boot_trim)  # north toe trim on foot_left

    # 5. Unify upper gi torso (body_chest [27..51, 35..44]) with body_lower ([0..24, 35..44]) dark slate-indigo
    patch_body_low = im.crop((0, 35, 24, 44))
    im.paste(patch_body_low, (27, 35))

    # 6. Cohesive cuirass front [19..37, 99..105] and back [0..18, 107..113]: dark graphite armor + gold & cyan emblem
    cuirass_steel = (46, 56, 74, 255)
    cuirass_edge = (82, 96, 122, 255)
    gold = (190, 150, 68, 255)
    cyan = (56, 189, 248, 255)
    draw.rectangle((19, 99, 36, 105), fill=cuirass_steel)
    draw.rectangle((20, 100, 27, 104), fill=cuirass_edge)
    draw.line((20, 100, 27, 100), fill=gold)
    draw.point((23, 102), fill=cyan)
    draw.point((24, 102), fill=cyan)

    draw.rectangle((0, 107, 17, 113), fill=cuirass_steel)
    draw.rectangle((1, 108, 8, 112), fill=cuirass_edge)
    draw.line((1, 108, 8, 108), fill=gold)

    # 7. Crisp uniform honed steel for all longsword blade sections
    blade_steel = (212, 224, 238, 255)
    draw.rectangle((33, 18, 54, 29), fill=blade_steel)
    draw.rectangle((34, 47, 51, 56), fill=blade_steel)
    draw.rectangle((23, 107, 34, 113), fill=blade_steel)
    # Dark leather grip
    draw.rectangle((38, 107, 47, 112), fill=(42, 46, 58, 255))
    # Brass guard
    draw.rectangle((32, 115, 41, 118), fill=gold)

    # 8. Dedicated 8x8 material swatches in bottom row y=120..127 (completely unused in source)
    swatches = [
        (0, (132, 92, 54, 255), (112, 76, 44, 255)),     # 0..7   ash wood shaft (spear)
        (8, (60, 44, 36, 255), (48, 34, 28, 255)),      # 8..15  charred oak (kanabo)
        (16, (90, 100, 116, 255), (125, 138, 156, 255)), # 16..23 forged iron/studs
        (24, (216, 228, 240, 255), (174, 190, 208, 255)),# 24..31 honed steel blade
        (32, (192, 152, 68, 255), (156, 118, 46, 255)),  # 32..39 brass / antique gold
        (40, (138, 46, 52, 255), (104, 34, 38, 255)),    # 40..47 crimson wrap
        (48, (238, 228, 204, 255), (210, 198, 170, 255)),# 48..55 parchment talisman
        (56, (56, 204, 244, 255), (26, 128, 168, 255)),  # 56..63 spirit cyan seal
    ]
    for x0, col, alt in swatches:
        draw.rectangle((x0, 120, x0 + 7, 127), fill=col)
        draw.line((x0, 120, x0 + 7, 120), fill=alt)
        draw.point((x0 + 3, 123), fill=alt)
        draw.point((x0 + 4, 124), fill=alt)

    out_buf = io.BytesIO()
    im.save(out_buf, format="PNG")
    # Also save texture preview PNG for direct inspection
    im.save(CALIB_DIR / "ag_d_combatant_v3_texture.png")
    return "data:image/png;base64," + base64.b64encode(out_buf.getvalue()).decode("ascii")


def inject_socket_weapon_left(data: dict) -> str:
    """Add socket_weapon_left cleanly inside hand_left in BOTH groups and outliner tree."""
    sock_uuid = "d7010001-aaaa-bbbb-cccc-000000000001"
    grp_by_name = {g["name"]: g for g in data["groups"]}

    if "socket_weapon_left" not in grp_by_name:
        sock_grp = {
            "name": "socket_weapon_left",
            "origin": [-5, 11.5, -0.5],
            "color": 0,
            "uuid": sock_uuid,
            "export": True,
            "mirror_uv": False,
            "isOpen": False,
            "locked": False,
            "visibility": True,
            "autouv": 0,
            "children": [],
        }
        data["groups"].append(sock_grp)
        grp_by_name["socket_weapon_left"] = sock_grp
    else:
        sock_uuid = grp_by_name["socket_weapon_left"]["uuid"]

    hand_left_uuid = grp_by_name["hand_left"]["uuid"]
    out_hand_left = find_outliner_node(data["outliner"], hand_left_uuid)
    assert out_hand_left is not None, "hand_left not found in outliner!"
    if not find_outliner_node(out_hand_left["children"], sock_uuid):
        out_hand_left["children"].append(
            {
                "uuid": sock_uuid,
                "isOpen": False,
                "export": True,
                "visibility": True,
                "children": [],
            }
        )
    return sock_uuid


def build_bb_keyframes(data: dict, anim_name: str, length: float, loop: str, tracks: dict) -> dict:
    grp_by_name = {g["name"]: g for g in data["groups"]}
    animators = {}
    for bone_name, ch_map in tracks.items():
        grp = grp_by_name.get(bone_name)
        if not grp:
            raise KeyError(f"Unknown bone {bone_name}")
        kfs = []
        for ch_name, pts in ch_map.items():
            for t_val, vec in pts.items():
                kfs.append(
                    {
                        "channel": ch_name,
                        "data_points": [{"x": str(vec[0]), "y": str(vec[1]), "z": str(vec[2])}],
                        "uuid": str(uuid.uuid4()),
                        "time": float(t_val),
                        "color": -1,
                        "interpolation": "linear",
                    }
                )
        animators[grp["uuid"]] = {
            "name": bone_name,
            "type": "bone",
            "keyframes": kfs,
        }
    return {
        "name": anim_name,
        "uuid": str(uuid.uuid5(uuid.NAMESPACE_DNS, anim_name)),
        "loop": loop,
        "length": length,
        "snapping": 20,
        "animators": animators,
    }


def main():
    with open(SOURCE_BBMODEL, "r", encoding="utf-8") as f:
        data = copy.deepcopy(json.load(f))

    data["name"] = "ag_d_v3_calib"
    data["model_identifier"] = "ag_d_v3_calib"
    data["textures"][0]["name"] = "ag_d_combatant_v3.png"
    data["textures"][0]["source"] = polish_character_texture(data["textures"][0]["source"])

    inject_socket_weapon_left(data)

    # Distinct keyframe poses every 0.5s to visually verify every axis sign in Blockbench
    calib_tracks = {
        "hips": {
            "position": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [0, 0, 0],
                1.5: [0, 0, 0],
                2.0: [0, -4, 0],
                2.5: [0, 0, 0],
            },
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [0, 0, 0],
                1.5: [0, 0, 0],
                2.0: [-10, -25, 10],
                2.5: [0, 0, 0],
            },
        },
        "spine": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [-18, 0, 0],
                1.0: [0, 0, 0],
                1.5: [0, 0, 0],
                2.0: [-10, 0, 0],
                2.5: [0, 0, 0],
            }
        },
        "chest": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [-18, 25, 12],
                1.0: [0, 0, 0],
                1.5: [0, 0, 0],
                2.0: [0, 35, 0],
                2.5: [0, 0, 0],
            }
        },
        "head": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [28, -15, 0],
                1.0: [0, 0, 0],
                1.5: [0, 0, 0],
                2.0: [12, 0, 0],
                2.5: [0, 0, 0],
            }
        },
        "shoulder_right": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [0, 25, -20],
                1.5: [0, 0, 0],
                2.0: [0, 0, 0],
                2.5: [15, -20, 20],
            }
        },
        "arm_upper_right": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [55, 0, -15],
                1.5: [-25, 0, 0],
                2.0: [0, 0, 0],
                2.5: [0, 0, 30],
            }
        },
        "arm_lower_right": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [85, 0, 0],
                1.5: [45, 0, 0],
                2.0: [0, 0, 0],
                2.5: [0, 0, 0],
            }
        },
        "shoulder_left": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [0, -25, 20],
                1.5: [0, 0, 0],
                2.0: [0, 0, 0],
                2.5: [15, 20, -20],
            }
        },
        "arm_upper_left": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [35, 0, 15],
                1.5: [40, 0, 0],
                2.0: [0, 0, 0],
                2.5: [0, 0, -30],
            }
        },
        "arm_lower_left": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [85, 0, 0],
                1.5: [80, 0, 0],
                2.0: [0, 0, 0],
                2.5: [0, 0, 0],
            }
        },
        "leg_upper_right": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [0, 0, 0],
                1.5: [45, 0, 0],
                2.0: [20, 0, 0],
                2.5: [0, 0, 0],
            }
        },
        "leg_lower_right": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [0, 0, 0],
                1.5: [-65, 0, 0],
                2.0: [-40, 0, 0],
                2.5: [0, 0, 0],
            }
        },
        "foot_right": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [0, 0, 0],
                1.5: [20, 0, 0],
                2.0: [20, 0, 0],
                2.5: [0, 0, 0],
            }
        },
        "leg_upper_left": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [0, 0, 0],
                1.5: [-30, 0, 0],
                2.0: [20, 0, 0],
                2.5: [0, 0, 0],
            }
        },
        "leg_lower_left": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [0, 0, 0],
                1.5: [-35, 0, 0],
                2.0: [-40, 0, 0],
                2.5: [0, 0, 0],
            }
        },
        "foot_left": {
            "rotation": {
                0.0: [0, 0, 0],
                0.5: [0, 0, 0],
                1.0: [0, 0, 0],
                1.5: [45, 0, 0],
                2.0: [20, 0, 0],
                2.5: [0, 0, 0],
            }
        },
    }

    data["animations"] = [
        build_bb_keyframes(data, "animation.calib.axis_check", 2.5, "once", calib_tracks)
    ]

    calib_bb = DESIGN_LAB_DIR / "ag_d_v3_calib.bbmodel"
    with open(calib_bb, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2)
    print(f"[CALIB] Saved {calib_bb}")

    # Load in Blockbench Desktop 5.2.2 and run checks + preview captures
    res_load = call_bb("load_project", {"path": str(calib_bb).replace("\\", "/")})
    print("[CALIB] load_project:", res_load.get("ok"))

    res_model = call_bb("check_model")
    res_rig = call_bb("check_rig")
    print("[CALIB] check_model issues:", res_model["result"]["issue_count"], res_model["result"]["issues"])
    print("[CALIB] check_rig issues:", res_rig["result"]["issue_count"], res_rig["result"]["verdict"])
    print("[CALIB] arms left bones:", res_rig["result"]["rig"]["arms"]["left"]["bones"])
    print("[CALIB] arms right bones:", res_rig["result"]["rig"]["arms"]["right"]["bones"])

    # Export test GeckoLib .geo.json & .animation.json round-trip
    calib_geo = DESIGN_LAB_DIR / "ag_d_v3_calib.geo.json"
    res_exp = call_bb("export_project", {"path": str(calib_geo).replace("\\", "/")})
    print("[CALIB] export_project:", res_exp.get("ok"), calib_geo.stat().st_size if calib_geo.exists() else 0)

    # Neutral multi-view screenshot_views (fixing result['shots'] key!)
    res_views = call_bb(
        "screenshot_views",
        {"views": ["front", "left", "front_right", "back"], "width": 560, "height": 420},
    )
    shots = res_views.get("result", {}).get("shots", [])
    print(f"[CALIB] screenshot_views captured {len(shots)} shots")
    for i, s in enumerate(shots):
        v = s.get("view", f"v{i}")
        raw = base64.b64decode(s["data_url"].split(",", 1)[1])
        out_p = CALIB_DIR / f"calib_neutral_{v}.png"
        out_p.write_bytes(raw)

    # Pose sign verification preview across t = [0.5, 1.0, 1.5, 2.0, 2.5] in front_right and left views
    res_prev = call_bb(
        "preview_animation",
        {
            "animation": "animation.calib.axis_check",
            "times": [0.5, 1.0, 1.5, 2.0, 2.5],
            "views": ["front", "left", "front_right"],
            "width": 440,
            "height": 340,
        },
        timeout=90,
    )
    pshots = res_prev.get("result", {}).get("shots", [])
    print(f"[CALIB] preview_animation captured {len(pshots)} shots")

    # Save each calibration pose as a combined 3-angle strip per timestamp
    by_time = {}
    for s in pshots:
        t = s.get("time")
        v = s.get("view")
        raw = base64.b64decode(s["data_url"].split(",", 1)[1])
        by_time.setdefault(t, {})[v] = Image.open(io.BytesIO(raw)).convert("RGB")

    for t_val, vmap in sorted(by_time.items()):
        imgs = [vmap[v] for v in ["front", "left", "front_right"] if v in vmap]
        if imgs:
            w_tot = sum(im.width for im in imgs)
            h_max = max(im.height for im in imgs)
            strip = Image.new("RGB", (w_tot, h_max))
            x = 0
            for im in imgs:
                strip.paste(im, (x, 0))
                x += im.width
            strip.save(CALIB_DIR / f"calib_pose_t{int(round(t_val*10)):02d}.png")
    print("[CALIB] Done!")


if __name__ == "__main__":
    main()
