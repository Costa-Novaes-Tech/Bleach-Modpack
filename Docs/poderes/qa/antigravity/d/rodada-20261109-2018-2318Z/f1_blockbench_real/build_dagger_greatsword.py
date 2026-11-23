#!/usr/bin/env python3
"""
Builds two additional real .bbmodel weapon rigs:
1. ag_d_combatant_dagger (Dual Daggers, rapid low-profile flurry)
2. ag_d_combatant_heavy_greatsword (Massive Greatsword, two-handed overhead slam)
Derived cleanly from the verified 22-bone bendable humanoid rig.
"""
import copy
import json
import pathlib
import uuid

LAB_DIR = pathlib.Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261109_2018")
LAB_DIR.mkdir(parents=True, exist_ok=True)

BASE_FILE = pathlib.Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\models\lab\antigravity\rodada_20261109_1906\ag_d_combatant_longsword_v2_fixed.bbmodel")
base_data = json.loads(BASE_FILE.read_text(encoding="utf-8"))

def new_uuid():
    return str(uuid.uuid4())

def get_group_uuid(data, name):
    for g in data.get("groups", []):
        if g.get("name") == name:
            return g.get("uuid")
    return None

def find_outliner_node(nodes, target_uuid):
    for n in nodes:
        if isinstance(n, dict):
            if n.get("uuid") == target_uuid:
                return n
            res = find_outliner_node(n.get("children", []), target_uuid)
            if res:
                return res
    return None

def strip_weapon_cubes(data):
    """Remove sword elements and return cleaned model data"""
    clean_data = copy.deepcopy(data)
    sword_uuids = set()
    cleaned_elements = []
    for el in clean_data["elements"]:
        if "sword" in el.get("name", "").lower():
            sword_uuids.add(el["uuid"])
        else:
            cleaned_elements.append(el)
    clean_data["elements"] = cleaned_elements

    def clean_outliner(nodes):
        for n in nodes:
            if isinstance(n, dict):
                n["children"] = [c for c in n.get("children", []) if (isinstance(c, dict) or c not in sword_uuids)]
                clean_outliner([c for c in n.get("children", []) if isinstance(c, dict)])
    clean_outliner(clean_data["outliner"])
    return clean_data

# ------------------------------------------------------------------------------
# 1. BUILD DAGGER RIG & ANIMATION
# ------------------------------------------------------------------------------
def build_dagger():
    d = strip_weapon_cubes(base_data)
    d["name"] = "ag_d_combatant_dagger"
    d["meta"]["format_version"] = "4.10"
    
    tex_uuid = d["textures"][0]["uuid"] if d.get("textures") else new_uuid()

    # Dagger Right
    d_grip_r_uuid = new_uuid()
    d_blade_r_uuid = new_uuid()
    # Dagger Left
    d_grip_l_uuid = new_uuid()
    d_blade_l_uuid = new_uuid()

    dagger_elements = [
        # Right Dagger
        {
            "name": "dagger_grip_right",
            "box_uv": True, "rescale": False, "locked": False, "light_emission": 0, "render_order": "default", "allow_mirror_modeling": True,
            "from": [4.5, 11.2, -1.0], "to": [5.5, 12.2, 2.5], "autouv": 0, "color": 0, "origin": [5.0, 11.7, 0.5],
            "faces": {
                "north": {"uv": [32, 0, 33, 1], "texture": tex_uuid}, "east":  {"uv": [33, 0, 36, 1], "texture": tex_uuid},
                "south": {"uv": [36, 0, 37, 1], "texture": tex_uuid}, "west":  {"uv": [37, 0, 40, 1], "texture": tex_uuid},
                "up":    {"uv": [33, 1, 32, 4], "texture": tex_uuid}, "down":  {"uv": [34, 1, 33, 4], "texture": tex_uuid}
            },
            "type": "cube", "uuid": d_grip_r_uuid
        },
        {
            "name": "dagger_blade_right",
            "box_uv": True, "rescale": False, "locked": False, "light_emission": 0, "render_order": "default", "allow_mirror_modeling": True,
            "from": [4.6, 11.4, -9.0], "to": [5.4, 12.0, -1.0], "autouv": 0, "color": 0, "origin": [5.0, 11.7, -1.0],
            "faces": {
                "north": {"uv": [40, 0, 41, 1], "texture": tex_uuid}, "east":  {"uv": [41, 0, 49, 1], "texture": tex_uuid},
                "south": {"uv": [49, 0, 50, 1], "texture": tex_uuid}, "west":  {"uv": [50, 0, 58, 1], "texture": tex_uuid},
                "up":    {"uv": [41, 1, 40, 9], "texture": tex_uuid}, "down":  {"uv": [42, 1, 41, 9], "texture": tex_uuid}
            },
            "type": "cube", "uuid": d_blade_r_uuid
        },
        # Left Dagger
        {
            "name": "dagger_grip_left",
            "box_uv": True, "rescale": False, "locked": False, "light_emission": 0, "render_order": "default", "allow_mirror_modeling": True,
            "from": [-5.5, 11.2, -1.0], "to": [-4.5, 12.2, 2.5], "autouv": 0, "color": 0, "origin": [-5.0, 11.7, 0.5],
            "faces": {
                "north": {"uv": [32, 0, 33, 1], "texture": tex_uuid}, "east":  {"uv": [33, 0, 36, 1], "texture": tex_uuid},
                "south": {"uv": [36, 0, 37, 1], "texture": tex_uuid}, "west":  {"uv": [37, 0, 40, 1], "texture": tex_uuid},
                "up":    {"uv": [33, 1, 32, 4], "texture": tex_uuid}, "down":  {"uv": [34, 1, 33, 4], "texture": tex_uuid}
            },
            "type": "cube", "uuid": d_grip_l_uuid
        },
        {
            "name": "dagger_blade_left",
            "box_uv": True, "rescale": False, "locked": False, "light_emission": 0, "render_order": "default", "allow_mirror_modeling": True,
            "from": [-5.4, 11.4, -9.0], "to": [-4.6, 12.0, -1.0], "autouv": 0, "color": 0, "origin": [-5.0, 11.7, -1.0],
            "faces": {
                "north": {"uv": [40, 0, 41, 1], "texture": tex_uuid}, "east":  {"uv": [41, 0, 49, 1], "texture": tex_uuid},
                "south": {"uv": [49, 0, 50, 1], "texture": tex_uuid}, "west":  {"uv": [50, 0, 58, 1], "texture": tex_uuid},
                "up":    {"uv": [41, 1, 40, 9], "texture": tex_uuid}, "down":  {"uv": [42, 1, 41, 9], "texture": tex_uuid}
            },
            "type": "cube", "uuid": d_blade_l_uuid
        }
    ]
    d["elements"].extend(dagger_elements)

    # Attach to socket_weapon_right in outliner
    sock_r_uuid = get_group_uuid(d, "socket_weapon_right")
    node_sock_r = find_outliner_node(d["outliner"], sock_r_uuid)
    if node_sock_r:
        node_sock_r["children"].extend([d_grip_r_uuid, d_blade_r_uuid])

    # Ensure socket_weapon_left exists in groups and outliner
    sock_l_uuid = get_group_uuid(d, "socket_weapon_left")
    if not sock_l_uuid:
        sock_l_uuid = new_uuid()
        d["groups"].append({
            "name": "socket_weapon_left",
            "uuid": sock_l_uuid,
            "export": True,
            "origin": [-5.0, 11.7, 0.0],
            "rotation": [0, 0, 0],
            "color": 0,
            "children": [],
            "reset": False, "shade": True, "mirror_uv": False, "autouv": 0, "isOpen": False
        })
        hand_l_uuid = get_group_uuid(d, "hand_left")
        node_hand_l = find_outliner_node(d["outliner"], hand_l_uuid)
        node_sock_l = {
            "uuid": sock_l_uuid,
            "isOpen": False,
            "children": [d_grip_l_uuid, d_blade_l_uuid]
        }
        node_hand_l["children"].append(node_sock_l)
    else:
        node_sock_l = find_outliner_node(d["outliner"], sock_l_uuid)
        node_sock_l["children"].extend([d_grip_l_uuid, d_blade_l_uuid])

    # Add Dagger Flurry Animation (1.4s loop: coil -> right stab -> left stab -> recovery)
    hips_uuid = get_group_uuid(d, "hips")
    ru_uuid = get_group_uuid(d, "arm_upper_right")
    rl_uuid = get_group_uuid(d, "arm_lower_right")
    rh_uuid = get_group_uuid(d, "hand_right")
    lu_uuid = get_group_uuid(d, "arm_upper_left")
    ll_uuid = get_group_uuid(d, "arm_lower_left")
    lh_uuid = get_group_uuid(d, "hand_left")

    d["animations"] = [
        {
            "uuid": new_uuid(),
            "name": "animation.combatant.dagger_flurry",
            "loop": "once",
            "length": 1.4,
            "snapping": 24,
            "animators": {
                hips_uuid: {
                    "name": "hips",
                    "type": "bone",
                    "rotation": [
                        {"time": 0.0, "data": [0, 0, 0], "interpolation": "linear"},
                        {"time": 0.2, "data": [8, -12, 0], "interpolation": "linear"},
                        {"time": 0.5, "data": [4, 18, 0], "interpolation": "linear"},
                        {"time": 0.8, "data": [6, -15, 0], "interpolation": "linear"},
                        {"time": 1.4, "data": [0, 0, 0], "interpolation": "linear"}
                    ],
                    "position": [
                        {"time": 0.0, "data": [0, 0, 0], "interpolation": "linear"},
                        {"time": 0.2, "data": [0, -0.8, 1.2], "interpolation": "linear"},
                        {"time": 0.5, "data": [0, -0.4, 3.5], "interpolation": "linear"},
                        {"time": 0.8, "data": [0, -0.4, 4.2], "interpolation": "linear"},
                        {"time": 1.4, "data": [0, 0, 0], "interpolation": "linear"}
                    ]
                },
                ru_uuid: {
                    "name": "arm_upper_right",
                    "type": "bone",
                    "rotation": [
                        {"time": 0.0, "data": [15, 0, 10], "interpolation": "linear"},
                        {"time": 0.2, "data": [-25, 15, 20], "interpolation": "linear"},
                        {"time": 0.5, "data": [72, -18, -10], "interpolation": "linear"},
                        {"time": 0.8, "data": [10, 5, 12], "interpolation": "linear"},
                        {"time": 1.4, "data": [15, 0, 10], "interpolation": "linear"}
                    ]
                },
                rl_uuid: {
                    "name": "arm_lower_right",
                    "type": "bone",
                    "rotation": [
                        {"time": 0.0, "data": [45, 0, 0], "interpolation": "linear"},
                        {"time": 0.2, "data": [85, 0, 0], "interpolation": "linear"},
                        {"time": 0.5, "data": [18, 0, 0], "interpolation": "linear"},
                        {"time": 0.8, "data": [60, 0, 0], "interpolation": "linear"},
                        {"time": 1.4, "data": [45, 0, 0], "interpolation": "linear"}
                    ]
                },
                lu_uuid: {
                    "name": "arm_upper_left",
                    "type": "bone",
                    "rotation": [
                        {"time": 0.0, "data": [15, 0, -10], "interpolation": "linear"},
                        {"time": 0.2, "data": [5, -5, -12], "interpolation": "linear"},
                        {"time": 0.5, "data": [-20, -15, -18], "interpolation": "linear"},
                        {"time": 0.8, "data": [74, 16, 8], "interpolation": "linear"},
                        {"time": 1.4, "data": [15, 0, -10], "interpolation": "linear"}
                    ]
                },
                ll_uuid: {
                    "name": "arm_lower_left",
                    "type": "bone",
                    "rotation": [
                        {"time": 0.0, "data": [45, 0, 0], "interpolation": "linear"},
                        {"time": 0.2, "data": [55, 0, 0], "interpolation": "linear"},
                        {"time": 0.5, "data": [88, 0, 0], "interpolation": "linear"},
                        {"time": 0.8, "data": [20, 0, 0], "interpolation": "linear"},
                        {"time": 1.4, "data": [45, 0, 0], "interpolation": "linear"}
                    ]
                }
            }
        }
    ]

    out_p = LAB_DIR / "ag_d_combatant_dagger.bbmodel"
    out_p.write_text(json.dumps(d, indent=2), encoding="utf-8")
    print("Created:", out_p, "elements:", len(d["elements"]))
    return out_p

# ------------------------------------------------------------------------------
# 2. BUILD HEAVY GREATSWORD RIG & ANIMATION
# ------------------------------------------------------------------------------
def build_greatsword():
    d = strip_weapon_cubes(base_data)
    d["name"] = "ag_d_combatant_heavy_greatsword"
    d["meta"]["format_version"] = "4.10"
    tex_uuid = d["textures"][0]["uuid"] if d.get("textures") else new_uuid()

    gw_pommel_uuid = new_uuid()
    gw_grip_uuid = new_uuid()
    gw_guard_uuid = new_uuid()
    gw_blade_base_uuid = new_uuid()
    gw_blade_mid_uuid = new_uuid()
    gw_blade_tip_uuid = new_uuid()

    greatsword_elements = [
        {
            "name": "greatsword_pommel",
            "box_uv": True, "rescale": False, "locked": False, "light_emission": 0, "render_order": "default", "allow_mirror_modeling": True,
            "from": [4.0, 10.0, 4.0], "to": [6.0, 12.0, 6.0], "autouv": 0, "color": 0, "origin": [5.0, 11.0, 5.0],
            "faces": {
                "north": {"uv": [28, 0, 30, 2], "texture": tex_uuid}, "east":  {"uv": [30, 0, 32, 2], "texture": tex_uuid},
                "south": {"uv": [32, 0, 34, 2], "texture": tex_uuid}, "west":  {"uv": [34, 0, 36, 2], "texture": tex_uuid},
                "up":    {"uv": [30, 2, 28, 4], "texture": tex_uuid}, "down":  {"uv": [32, 2, 30, 4], "texture": tex_uuid}
            },
            "type": "cube", "uuid": gw_pommel_uuid
        },
        {
            "name": "greatsword_grip",
            "box_uv": True, "rescale": False, "locked": False, "light_emission": 0, "render_order": "default", "allow_mirror_modeling": True,
            "from": [4.2, 10.2, -3.0], "to": [5.8, 11.8, 4.0], "autouv": 0, "color": 0, "origin": [5.0, 11.0, 0.5],
            "faces": {
                "north": {"uv": [28, 4, 30, 5], "texture": tex_uuid}, "east":  {"uv": [30, 4, 37, 5], "texture": tex_uuid},
                "south": {"uv": [37, 4, 39, 5], "texture": tex_uuid}, "west":  {"uv": [39, 4, 46, 5], "texture": tex_uuid},
                "up":    {"uv": [30, 5, 28, 12], "texture": tex_uuid}, "down":  {"uv": [32, 5, 30, 12], "texture": tex_uuid}
            },
            "type": "cube", "uuid": gw_grip_uuid
        },
        {
            "name": "greatsword_crossguard",
            "box_uv": True, "rescale": False, "locked": False, "light_emission": 0, "render_order": "default", "allow_mirror_modeling": True,
            "from": [1.5, 9.8, -4.5], "to": [8.5, 12.2, -3.0], "autouv": 0, "color": 0, "origin": [5.0, 11.0, -3.7],
            "faces": {
                "north": {"uv": [20, 12, 27, 14], "texture": tex_uuid}, "east":  {"uv": [27, 12, 28, 14], "texture": tex_uuid},
                "south": {"uv": [28, 12, 35, 14], "texture": tex_uuid}, "west":  {"uv": [35, 12, 36, 14], "texture": tex_uuid},
                "up":    {"uv": [27, 14, 20, 15], "texture": tex_uuid}, "down":  {"uv": [34, 14, 27, 15], "texture": tex_uuid}
            },
            "type": "cube", "uuid": gw_guard_uuid
        },
        {
            "name": "greatsword_blade_base",
            "box_uv": True, "rescale": False, "locked": False, "light_emission": 0, "render_order": "default", "allow_mirror_modeling": True,
            "from": [3.5, 10.4, -14.5], "to": [6.5, 11.6, -4.5], "autouv": 0, "color": 0, "origin": [5.0, 11.0, -4.5],
            "faces": {
                "north": {"uv": [0, 16, 3, 17], "texture": tex_uuid}, "east":  {"uv": [3, 16, 13, 17], "texture": tex_uuid},
                "south": {"uv": [13, 16, 16, 17], "texture": tex_uuid}, "west":  {"uv": [16, 16, 26, 17], "texture": tex_uuid},
                "up":    {"uv": [3, 17, 0, 27], "texture": tex_uuid}, "down":  {"uv": [6, 17, 3, 27], "texture": tex_uuid}
            },
            "type": "cube", "uuid": gw_blade_base_uuid
        },
        {
            "name": "greatsword_blade_mid",
            "box_uv": True, "rescale": False, "locked": False, "light_emission": 0, "render_order": "default", "allow_mirror_modeling": True,
            "from": [3.4, 10.3, -24.5], "to": [6.6, 11.7, -14.5], "autouv": 0, "color": 0, "origin": [5.0, 11.0, -14.5],
            "faces": {
                "north": {"uv": [0, 28, 3, 29], "texture": tex_uuid}, "east":  {"uv": [3, 28, 13, 29], "texture": tex_uuid},
                "south": {"uv": [13, 28, 16, 29], "texture": tex_uuid}, "west":  {"uv": [16, 28, 26, 29], "texture": tex_uuid},
                "up":    {"uv": [3, 29, 0, 39], "texture": tex_uuid}, "down":  {"uv": [6, 29, 3, 39], "texture": tex_uuid}
            },
            "type": "cube", "uuid": gw_blade_mid_uuid
        },
        {
            "name": "greatsword_blade_tip",
            "box_uv": True, "rescale": False, "locked": False, "light_emission": 0, "render_order": "default", "allow_mirror_modeling": True,
            "from": [3.8, 10.5, -31.0], "to": [6.2, 11.5, -24.5], "autouv": 0, "color": 0, "origin": [5.0, 11.0, -24.5],
            "faces": {
                "north": {"uv": [0, 40, 2, 41], "texture": tex_uuid}, "east":  {"uv": [2, 40, 8, 41], "texture": tex_uuid},
                "south": {"uv": [8, 40, 10, 41], "texture": tex_uuid}, "west":  {"uv": [10, 40, 16, 41], "texture": tex_uuid},
                "up":    {"uv": [2, 41, 0, 47], "texture": tex_uuid}, "down":  {"uv": [4, 41, 2, 47], "texture": tex_uuid}
            },
            "type": "cube", "uuid": gw_blade_tip_uuid
        }
    ]
    d["elements"].extend(greatsword_elements)

    sock_r_uuid = get_group_uuid(d, "socket_weapon_right")
    node_sock_r = find_outliner_node(d["outliner"], sock_r_uuid)
    gw_uuids = [gw_pommel_uuid, gw_grip_uuid, gw_guard_uuid, gw_blade_base_uuid, gw_blade_mid_uuid, gw_blade_tip_uuid]
    if node_sock_r:
        node_sock_r["children"].extend(gw_uuids)

    # Add Heavy Overhead Slam Animation (2.6s: heave lift -> charged windup -> slam impact -> deep recovery)
    hips_uuid = get_group_uuid(d, "hips")
    ru_uuid = get_group_uuid(d, "arm_upper_right")
    rl_uuid = get_group_uuid(d, "arm_lower_right")
    lu_uuid = get_group_uuid(d, "arm_upper_left")
    ll_uuid = get_group_uuid(d, "arm_lower_left")
    leg_ur_uuid = get_group_uuid(d, "leg_upper_right")
    leg_lr_uuid = get_group_uuid(d, "leg_lower_right")

    d["animations"] = [
        {
            "uuid": new_uuid(),
            "name": "animation.combatant.heavy_overhead_smash",
            "loop": "once",
            "length": 2.6,
            "snapping": 24,
            "animators": {
                hips_uuid: {
                    "name": "hips",
                    "type": "bone",
                    "rotation": [
                        {"time": 0.0, "data": [0, 0, 0], "interpolation": "linear"},
                        {"time": 0.9, "data": [-14, -8, 0], "interpolation": "linear"},
                        {"time": 1.6, "data": [26, 0, 0], "interpolation": "linear"},
                        {"time": 2.1, "data": [18, 0, 0], "interpolation": "linear"},
                        {"time": 2.6, "data": [0, 0, 0], "interpolation": "linear"}
                    ],
                    "position": [
                        {"time": 0.0, "data": [0, 0, 0], "interpolation": "linear"},
                        {"time": 0.9, "data": [0, 0.5, -1.0], "interpolation": "linear"},
                        {"time": 1.6, "data": [0, -2.4, 4.0], "interpolation": "linear"},
                        {"time": 2.1, "data": [0, -1.6, 3.2], "interpolation": "linear"},
                        {"time": 2.6, "data": [0, 0, 0], "interpolation": "linear"}
                    ]
                },
                ru_uuid: {
                    "name": "arm_upper_right",
                    "type": "bone",
                    "rotation": [
                        {"time": 0.0, "data": [15, 0, 5], "interpolation": "linear"},
                        {"time": 0.9, "data": [-125, -20, 15], "interpolation": "linear"},
                        {"time": 1.6, "data": [65, 5, 0], "interpolation": "linear"},
                        {"time": 2.1, "data": [45, 5, 5], "interpolation": "linear"},
                        {"time": 2.6, "data": [15, 0, 5], "interpolation": "linear"}
                    ]
                },
                rl_uuid: {
                    "name": "arm_lower_right",
                    "type": "bone",
                    "rotation": [
                        {"time": 0.0, "data": [35, 0, 0], "interpolation": "linear"},
                        {"time": 0.9, "data": [75, 0, 0], "interpolation": "linear"},
                        {"time": 1.6, "data": [15, 0, 0], "interpolation": "linear"},
                        {"time": 2.1, "data": [30, 0, 0], "interpolation": "linear"},
                        {"time": 2.6, "data": [35, 0, 0], "interpolation": "linear"}
                    ]
                },
                lu_uuid: {
                    "name": "arm_upper_left",
                    "type": "bone",
                    "rotation": [
                        {"time": 0.0, "data": [15, 0, -5], "interpolation": "linear"},
                        {"time": 0.9, "data": [-120, 20, -15], "interpolation": "linear"},
                        {"time": 1.6, "data": [62, -5, 0], "interpolation": "linear"},
                        {"time": 2.1, "data": [42, -5, -5], "interpolation": "linear"},
                        {"time": 2.6, "data": [15, 0, -5], "interpolation": "linear"}
                    ]
                },
                ll_uuid: {
                    "name": "arm_lower_left",
                    "type": "bone",
                    "rotation": [
                        {"time": 0.0, "data": [35, 0, 0], "interpolation": "linear"},
                        {"time": 0.9, "data": [78, 0, 0], "interpolation": "linear"},
                        {"time": 1.6, "data": [18, 0, 0], "interpolation": "linear"},
                        {"time": 2.1, "data": [32, 0, 0], "interpolation": "linear"},
                        {"time": 2.6, "data": [35, 0, 0], "interpolation": "linear"}
                    ]
                },
                leg_ur_uuid: {
                    "name": "leg_upper_right",
                    "type": "bone",
                    "rotation": [
                        {"time": 0.0, "data": [0, 0, 0], "interpolation": "linear"},
                        {"time": 0.9, "data": [-10, 0, 0], "interpolation": "linear"},
                        {"time": 1.6, "data": [35, 0, 0], "interpolation": "linear"},
                        {"time": 2.1, "data": [25, 0, 0], "interpolation": "linear"},
                        {"time": 2.6, "data": [0, 0, 0], "interpolation": "linear"}
                    ]
                },
                leg_lr_uuid: {
                    "name": "leg_lower_right",
                    "type": "bone",
                    "rotation": [
                        {"time": 0.0, "data": [0, 0, 0], "interpolation": "linear"},
                        {"time": 0.9, "data": [15, 0, 0], "interpolation": "linear"},
                        {"time": 1.6, "data": [45, 0, 0], "interpolation": "linear"},
                        {"time": 2.1, "data": [30, 0, 0], "interpolation": "linear"},
                        {"time": 2.6, "data": [0, 0, 0], "interpolation": "linear"}
                    ]
                }
            }
        }
    ]

    out_p = LAB_DIR / "ag_d_combatant_heavy_greatsword.bbmodel"
    out_p.write_text(json.dumps(d, indent=2), encoding="utf-8")
    print("Created:", out_p, "elements:", len(d["elements"]))
    return out_p

if __name__ == "__main__":
    p_dag = build_dagger()
    p_gw = build_greatsword()
    print("FINISHED BUILDING DAGGER & GREATSWORD BBMODELS")
