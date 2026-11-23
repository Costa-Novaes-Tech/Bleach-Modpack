"""Deterministic GeckoLib 4.8.4 exporter for Kannonbiraki Benihime Aratame (Pass 7).

Converts Blockbench 5.0 `ag_benihime_marionete_v7.bbmodel` + `benihime_v7_atlas.png` into
canonical GeckoLib runtime assets verified against the repo's own 5.0 exports:
  - src/main/resources/assets/bleachmod/geo/benihime_marionete.geo.json       (Bedrock 1.12.0)
  - src/main/resources/assets/bleachmod/animations/benihime_marionete.animation.json (Bedrock 1.8.0)
  - src/main/resources/assets/bleachmod/textures/entity/benihime_marionete.png (512x512 RGBA)

Coordinate & sign mapping (verified against Blockbench 5.0 -> GeckoLib 4.8.4):
  - Geometry:
      pivot  = [-x, y, z]
      origin = [-to.x, from.y, from.z]
      size   = [to.x - from.x, to.y - from.y, to.z - from.z]
      rot    = [-rx, -ry, rz]
      per-face UV: east <-> west swapped due to X mirror; uv=[u0,v0], uv_size=[u1-u0,v1-v0]
  - Animations:
      rotation = [-rx, -ry, rz]
      position = [-px, py, pz]
      scale    = [sx, sy, sz]
"""
import json
import os
import shutil
from pathlib import Path

LAB_DIR = Path(__file__).resolve().parent
REPO_ROOT = LAB_DIR.parents[4]  # .../Bleach-Modpack-design

IN_BBMODEL = LAB_DIR / "ag_benihime_marionete_v8.bbmodel"
IN_ATLAS = LAB_DIR / "benihime_v8_atlas.png"

ASSETS_ROOT = REPO_ROOT / "src" / "main" / "resources" / "assets" / "bleachmod"
OUT_GEO = ASSETS_ROOT / "geo" / "benihime_marionete.geo.json"
OUT_ANIM = ASSETS_ROOT / "animations" / "benihime_marionete.animation.json"
OUT_TEX = ASSETS_ROOT / "textures" / "entity" / "benihime_marionete.png"


def r3(v: float) -> float:
    val = round(float(v), 4)
    return 0.0 if val == -0.0 else val


def convert_uv(faces: dict) -> dict:
    # Mirror east <-> west because Bedrock negates X relative to Blockbench 5.0
    swap = {"north": "north", "south": "south", "east": "west", "west": "east", "up": "up", "down": "down"}
    out = {}
    for bb_dir, geo_dir in swap.items():
        if bb_dir not in faces:
            continue
        u0, v0, u1, v1 = faces[bb_dir]["uv"]
        if geo_dir in ("up", "down"):
            out[geo_dir] = {"uv": [r3(u1), r3(v1)], "uv_size": [r3(u0 - u1), r3(v0 - v1)]}
        else:
            out[geo_dir] = {"uv": [r3(u0), r3(v0)], "uv_size": [r3(u1 - u0), r3(v1 - v0)]}
    return out


def export_all():
    bb = json.loads(IN_BBMODEL.read_text(encoding="utf-8"))
    el_by_uuid = {e["uuid"]: e for e in bb["elements"]}

    # Support both inline outliner groups (v6 script output) and top-level groups[] (BB 5.0 save)
    groups_by_uuid = {g["uuid"]: g for g in bb.get("groups", [])}
    bones = []

    def walk_outliner(nodes, parent_name=None):
        for node in nodes:
            if not isinstance(node, dict):
                continue
            g = groups_by_uuid.get(node.get("uuid"), node)
            name = g["name"]
            org = g.get("origin", [0, 0, 0])
            rot = g.get("rotation", [0, 0, 0])

            bone = {
                "name": name,
                "pivot": [r3(-org[0]), r3(org[1]), r3(org[2])],
            }
            if parent_name is not None:
                bone["parent"] = parent_name
            if any(abs(v) > 1e-5 for v in rot):
                bone["rotation"] = [r3(-rot[0]), r3(-rot[1]), r3(rot[2])]

            cubes = []
            child_nodes = node.get("children", [])
            for ch in child_nodes:
                if isinstance(ch, str) and ch in el_by_uuid:
                    e = el_by_uuid[ch]
                    fr = e["from"]
                    to = e["to"]
                    cube = {
                        "origin": [r3(-to[0]), r3(fr[1]), r3(fr[2])],
                        "size": [r3(to[0] - fr[0]), r3(to[1] - fr[1]), r3(to[2] - fr[2])],
                        "uv": convert_uv(e["faces"]),
                    }
                    c_rot = e.get("rotation", [0, 0, 0])
                    if any(abs(v) > 1e-5 for v in c_rot):
                        c_org = e.get("origin", [0, 0, 0])
                        cube["pivot"] = [r3(-c_org[0]), r3(c_org[1]), r3(c_org[2])]
                        cube["rotation"] = [r3(-c_rot[0]), r3(-c_rot[1]), r3(c_rot[2])]
                    if e.get("inflate", 0):
                        cube["inflate"] = r3(e["inflate"])
                    cubes.append(cube)

            if cubes:
                bone["cubes"] = cubes
            bones.append(bone)

            # Recurse child groups
            walk_outliner([ch for ch in child_nodes if isinstance(ch, dict)], parent_name=name)

    walk_outliner(bb["outliner"])

    geo_doc = {
        "format_version": "1.12.0",
        "minecraft:geometry": [
            {
                "description": {
                    "identifier": bb.get("model_identifier", "geometry.benihime_marionete"),
                    "texture_width": bb["resolution"]["width"],
                    "texture_height": bb["resolution"]["height"],
                    "visible_bounds_width": 16,
                    "visible_bounds_height": 12,
                    "visible_bounds_offset": [0, 4, 0],
                },
                "bones": bones,
            }
        ],
    }

    OUT_GEO.parent.mkdir(parents=True, exist_ok=True)
    OUT_GEO.write_text(json.dumps(geo_doc, indent=2), encoding="utf-8")

    # Export animations (Bedrock 1.8.0 for GeckoLib 4.8.4)
    anim_out = {}
    for a in bb.get("animations", []):
        a_name = a["name"]
        loop_mode = a.get("loop", "once")
        anim_entry = {
            "animation_length": r3(a["length"]),
            "bones": {},
        }
        if loop_mode == "loop":
            anim_entry["loop"] = True
        elif loop_mode == "hold":
            anim_entry["loop"] = "hold_on_last_frame"

        for _, am in a.get("animators", {}).items():
            bname = am.get("name")
            if not bname:
                continue
            by_ch = {}
            for kf in am.get("keyframes", []):
                ch = kf["channel"]
                t = r3(kf["time"])
                dp = kf["data_points"][0]
                vx = float(dp["x"])
                vy = float(dp["y"])
                vz = float(dp["z"])
                if ch == "rotation":
                    vec = [r3(-vx), r3(-vy), r3(vz)]
                elif ch == "position":
                    vec = [r3(-vx), r3(vy), r3(vz)]
                else:
                    vec = [r3(vx), r3(vy), r3(vz)]
                interp = kf.get("interpolation", "linear")
                by_ch.setdefault(ch, []).append((t, vec, interp))

            bone_anim = {}
            for ch, pts in by_ch.items():
                pts.sort(key=lambda item: item[0])
                ch_map = {}
                for t, vec, interp in pts:
                    t_key = str(t)
                    if interp == "catmullrom":
                        ch_map[t_key] = {"post": {"vector": vec}, "lerp_mode": "catmullrom"}
                    else:
                        ch_map[t_key] = {"vector": vec}
                bone_anim[ch] = ch_map

            if bone_anim:
                anim_entry["bones"][bname] = bone_anim

        anim_out[a_name] = anim_entry

    anim_doc = {
        "format_version": "1.8.0",
        "animations": anim_out,
    }
    OUT_ANIM.parent.mkdir(parents=True, exist_ok=True)
    OUT_ANIM.write_text(json.dumps(anim_doc, indent=2), encoding="utf-8")

    # Copy 512x512 atlas PNG
    OUT_TEX.parent.mkdir(parents=True, exist_ok=True)
    shutil.copy2(IN_ATLAS, OUT_TEX)

    total_cubes = sum(len(b.get("cubes", [])) for b in bones)
    print(f"Exported GEO : {OUT_GEO} ({len(bones)} bones, {total_cubes} cubes)")
    print(f"Exported ANIM: {OUT_ANIM} ({len(anim_out)} animations: {list(anim_out.keys())})")
    print(f"Exported TEX : {OUT_TEX} ({OUT_TEX.stat().st_size} bytes)")


if __name__ == "__main__":
    export_all()
