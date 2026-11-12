"""Compose native-editor staging references from preserved solar and skull drafts.

The output is an editable laboratory scene. It provides composition references,
not evidence of playback in Forge or of the final smoke material.
"""
from copy import deepcopy
from pathlib import Path
import base64
import io
import json
import uuid

from PIL import Image

HERE = Path(__file__).resolve().parent
SOLAR = HERE.parent / "ryujin01/ryujin_bankai_continuous_sun_v13_lab.bbmodel"
SKULL = HERE / "codex_ryujin_skull_blockout_v17.bbmodel"
SCALE = 9.2
OFFSET = (0, 50, 145)


def point(vector):
    return [round(v * SCALE + OFFSET[i], 5) for i, v in enumerate(vector)]


def main():
    scene = json.loads(SOLAR.read_text(encoding="utf-8"))
    skull = json.loads(SKULL.read_text(encoding="utf-8"))
    scene["name"] = "codex_ryujin_skull_staging_v17"
    scene["model_identifier"] = scene["name"]
    texture = scene["textures"][0]
    solar_image = Image.open(io.BytesIO(base64.b64decode(texture["source"].split(",", 1)[1])))
    skull_image = Image.open(io.BytesIO(base64.b64decode(skull["textures"][0]["source"].split(",", 1)[1])))
    atlas = Image.new("RGBA", (256, 4352))
    atlas.paste(solar_image, (0, 0))
    atlas.paste(skull_image, (0, 4096))
    encoded = io.BytesIO()
    atlas.save(encoded, "PNG")
    texture.update(width=256, height=4352, uv_width=256, uv_height=4352,
                   source="data:image/png;base64," + base64.b64encode(encoded.getvalue()).decode(),
                   path="", saved=False)
    scene["resolution"]["height"] = 4352
    for element in skull["elements"]:
        for field in ("from", "to", "origin"):
            element[field] = point(element[field])
        element.setdefault("uv_offset", [0, 0])[1] += 4096
        element["box_uv"] = False
        for face in element["faces"].values():
            face["texture"] = 0
            face["uv"][1] += 4096
            face["uv"][3] += 4096
    for group in skull["groups"]:
        group["origin"] = point(group["origin"])
    scene["elements"].extend(skull["elements"])
    scene["groups"].extend(skull["groups"])
    scene["outliner"].extend(skull["outliner"])
    animation = deepcopy(skull["animations"][0])
    animation["name"] = "animation.ryujin.skull_staging_v17"
    for animator in animation["animators"].values():
        for key in animator.get("keyframes", []):
            if key["channel"] == "position":
                for data in key["data_points"]:
                    for axis in ("x", "y", "z"):
                        data[axis] = str(float(data[axis]) * SCALE)
                    data["y"] = str(float(data["y"]) * 2.4)
    solar_root = next(g for g in scene["groups"] if g["name"] == "sun_root")
    animator = {"name": "sun_root", "type": "bone", "keyframes": []}
    def key(channel, time, values):
        return {"channel": channel, "time": time, "interpolation": "linear",
                "uuid": str(uuid.uuid4()), "data_points": [dict(zip(("x", "y", "z"), map(str, values)))]}
    for time, value in [(0, 1), (9.94, 1), (9.95, 0), (16, 0)]:
        animator["keyframes"].append(key("scale", time, (value, value, value)))
    animator["keyframes"].append(key("position", 0, (0, 18, 18)))
    animation["animators"][solar_root["uuid"]] = animator

    actor_id = str(uuid.uuid5(uuid.NAMESPACE_URL, "ryujin-v17-reference-actor"))
    scene["groups"].append({"name": "reference_actor", "uuid": actor_id, "origin": [0, 0, 0],
                            "rotation": [0, 0, 0], "export": True, "visibility": True})
    children = []
    parts = [("head", [-4, 24, -4], [4, 32, 4]),
             ("torso", [-4, 12, -2], [4, 24, 2]),
             ("leg_left", [-4, 0, -2], [-.2, 12, 2]),
             ("leg_right", [.2, 0, -2], [4, 12, 2]),
             ("arm_left", [-8, 12, -2], [-4.1, 24, 2]),
             ("arm_right", [4.1, 12, -2], [8, 24, 2]),
             ("katana", [8, 12, -2], [33, 13, 0])]
    for name, low, high in parts:
        part_id = str(uuid.uuid5(uuid.NAMESPACE_URL, "ryujin-v17-reference-" + name))
        scene["elements"].append({"name": "reference_" + name, "uuid": part_id, "type": "cube",
            "from": low, "to": high, "origin": low, "box_uv": False,
            "faces": {face: {"texture": 0, "uv": [110, 4098, 118, 4106]}
                      for face in ("north", "south", "east", "west", "up", "down")}})
        children.append(part_id)
    scene["outliner"].append({"uuid": actor_id, "children": children, "isOpen": False})
    scene["animations"] = [animation]
    output = HERE / "codex_ryujin_skull_staging_v17_v2.bbmodel"
    output.write_text(json.dumps(scene, indent=2), encoding="utf-8")
    print(output)


if __name__ == "__main__":
    main()
