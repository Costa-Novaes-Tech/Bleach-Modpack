"""Kannonbiraki Benihime Aratame — Pass 7 In-Game Audit & Full 8-Animation Rebuild.

Fixes EVERY real defect observed in the Minecraft Forge client screen recording
(Gravação de Tela 2026-11-22 160859.mp4) and matches the iconic manga reference close-up:

1. ZERO BACK-HAIR CHEST CLIPPING:
   - Splits rear hair into `hair_back_nape` (short nape wrap under hair_crown) and
     `hair_back_drape` (parented to `torso_upper` behind the back at Z=+9.4..+14.8)
     so it NEVER clips through the chest at any head/torso angle!
2. TRUE GROUNDED PALMS (Y=0) & LOW MANGA CLOSE-UP POSE:
   - Uses built-in 3D FK solver to place both palms & fingers flush at Y=0.0..1.0 in:
     * `entrance_560t` crawl (3 weight-shifted strides),
     * `entrance_560t` final manga pose (t=22.4..28.0s — low crouched behind player,
       arms framing player on both sides, head bowed serenely low, front locks resting on ground!),
     * `idle_living` (low grounded living idle, never standing upright!),
     * `crawl_walk` (dedicated 1.6s looping weight-shifted crawl gait when following the player!).
3. DELICATE CLOSE-RANGE SUTURE (t=16.8..22.4s):
   - Benihime crawls close behind the player and bows low to perform meticulous surgical stitching
     with thumb+index pinch and fine 3D crimson thread before settling into the manga pose.
4. ALL 8 AUTHORED ANIMATIONS (4 UNIQUE BANKAI SKILL ANIMATIONS + CRAWL_WALK):
   - animation.benihime.entrance_560t        (28.0s / 560 ticks)
   - animation.benihime.idle_living          (4.0s loop)
   - animation.benihime.crawl_walk           (1.6s loop — active locomotion when following player!)
   - animation.benihime.skill_dissection     (1.5s — Slot 1 diagonal surgical slash)
   - animation.benihime.skill_suture_heal    (2.0s — Slot 2 low meticulous healing suture)
   - animation.benihime.skill_open_path      (1.2s — Slot 3 imperial two-arm space parting)
   - animation.benihime.skill_final_stitch   (3.0s — Slot 4 two-phase grand dome weave + slam stitch)
   - animation.benihime.dismiss              (2.5s — graceful retraction behind dark curtain)
"""
import base64
import io
import json
import math
import os
import uuid
from PIL import Image, ImageDraw

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
OUT_BBMODEL = os.path.join(BASE_DIR, "ag_benihime_marionete_v8.bbmodel")
OUT_PNG = os.path.join(BASE_DIR, "benihime_v8_atlas.png")

TEX_W = 512
TEX_H = 512

# Temporary switch: disable entrance facial/body suture so entrance_560t settles directly
# from crawl into the faithful anime/manga pose behind the centered player.
ENTRANCE_SUTURE_ENABLED = False

UV = {
    "face_front":  [4,   4,   188, 188],
    "porcelain":   [198, 6,   314, 122],
    "joint":       [198, 134, 314, 250],
    "fingertip":   [324, 4,   380, 124],
    "hair":        [390, 6,   506, 250],
    "robe":        [6,   198, 186, 378],
    "robe_gold":   [6,   390, 250, 506],
    "juban":       [262, 262, 378, 378],
    "obi":         [262, 390, 378, 506],
    "curtain":     [390, 262, 506, 440],
    "thread":      [390, 452, 506, 506],
}


def det_uuid(key: str) -> str:
    return str(uuid.uuid5(uuid.NAMESPACE_DNS, f"bleachmod.benihime.v7.{key}"))


def lerp_rgb(c1, c2, t):
    t = max(0.0, min(1.0, t))
    return (
        int(c1[0] + (c2[0] - c1[0]) * t),
        int(c1[1] + (c2[1] - c1[1]) * t),
        int(c1[2] + (c2[2] - c1[2]) * t),
        255,
    )


def build_atlas() -> Image.Image:
    img = Image.new("RGBA", (TEX_W, TEX_H), (116, 18, 36, 255))
    px = img.load()

    # 1. Porcelain skin
    for y in range(0, 128):
        ty = y / 127.0
        for x in range(192, 320):
            tx = (x - 192) / 127.0
            cyl = abs(tx - 0.5) * 2.0
            shade = min(1.0, ty * 0.14 + (cyl ** 2.1) * 0.36)
            px[x, y] = lerp_rgb((238, 233, 225), (206, 198, 189), shade)

    # 2. Porcelain BJD ball joints
    for y in range(128, 256):
        ty = (y - 128) / 127.0
        for x in range(192, 320):
            tx = (x - 192) / 127.0
            r = math.hypot((tx - 0.46) * 1.32, (ty - 0.42) * 1.32)
            seam = 0.16 if 0.76 < r < 0.90 else 0.0
            px[x, y] = lerp_rgb((220, 213, 204), (156, 146, 138), min(1.0, r * 0.72 + seam))

    # 3. Fingertip dorsal face with delicate painted oval crimson nail
    ft_ss = Image.new("RGBA", (128, 256), (232, 227, 218, 255))
    ft_px = ft_ss.load()
    for y in range(256):
        ty = y / 255.0
        for x in range(128):
            tx = x / 127.0
            cyl = abs(tx - 0.5) * 2.0
            ft_px[x, y] = lerp_rgb((238, 233, 225), (204, 196, 187), ty * 0.14 + (cyl ** 2.0) * 0.38)
    ft_d = ImageDraw.Draw(ft_ss)
    ft_d.line([(20, 22), (108, 22)], fill=(176, 166, 158, 165), width=2)
    ft_d.rounded_rectangle([28, 148, 100, 244], radius=32, fill=(182, 20, 36, 255), outline=(112, 12, 22, 255), width=3)
    ft_d.ellipse([42, 162, 62, 216], fill=(228, 86, 100, 165))
    img.paste(ft_ss.resize((64, 128), Image.Resampling.LANCZOS), (320, 0))

    # 4. Raven-black silky hair with subtle plum-violet rim sheen
    for y in range(0, 256):
        ty = y / 255.0
        for x in range(384, 512):
            tx = (x - 384) / 127.0
            strand = 0.5 + 0.5 * math.sin(x * 0.55 + math.sin(y * 0.03) * 1.1)
            sheen = math.exp(-((ty - 0.24) ** 2) / 0.022) * 0.52 + math.exp(-((ty - 0.66) ** 2) / 0.035) * 0.20
            edge_plum = (abs(tx - 0.5) * 2.0) ** 3.0 * 0.22
            base = lerp_rgb((14, 10, 19), (44, 32, 56), min(1.0, strand * 0.14 + sheen * 0.62))
            px[x, y] = lerp_rgb(base[:3], (80, 36, 66), edge_plum)

    # 5. Heavy satin crimson kimono silk (rich broad folds, zero corduroy stripes)
    for y in range(192, 384):
        ty = (y - 192) / 191.0
        for x in range(0, 192):
            tx = x / 191.0
            broad_fold = 0.5 + 0.5 * math.sin(tx * math.pi * 2.2 + math.sin(ty * math.pi * 1.4) * 0.45)
            soft_sheen = math.exp(-((tx - 0.36) ** 2) / 0.08) * 0.20
            depth = min(1.0, ty * 0.32 + (1.0 - broad_fold) * 0.34)
            c = lerp_rgb((144, 22, 42), (76, 10, 24), depth)
            px[x, y] = lerp_rgb(c[:3], (172, 36, 58), soft_sheen)

    # 6. Satin crimson silk + refined antique gold brocade hem
    for y in range(384, 512):
        ty = (y - 384) / 127.0
        for x in range(0, 256):
            tx = x / 255.0
            if ty < 0.84:
                broad_fold = 0.5 + 0.5 * math.sin(tx * math.pi * 2.4 + ty * 0.5)
                px[x, y] = lerp_rgb((142, 22, 42), (74, 10, 22), ty * 0.26 + (1.0 - broad_fold) * 0.32)
            elif ty < 0.865 or ty > 0.975:
                px[x, y] = (86, 56, 20, 255)
            else:
                gy = (ty - 0.865) / 0.11
                motif = abs(((x % 20) / 19.0) - 0.5) + abs(gy - 0.5)
                shimmer = 0.5 + 0.5 * math.sin(tx * math.pi * 6.0)
                t = 0.14 if motif < 0.36 else (0.48 + shimmer * 0.28)
                px[x, y] = lerp_rgb((228, 188, 108), (148, 106, 40), t)

    # 7. Ivory inner juban collar
    for y in range(256, 384):
        ty = (y - 256) / 127.0
        for x in range(256, 384):
            tx = (x - 256) / 127.0
            fold = 0.5 + 0.5 * math.sin((tx + ty) * math.pi * 1.5)
            px[x, y] = lerp_rgb((244, 239, 232), (218, 211, 202), ty * 0.28 + (1.0 - fold) * 0.14)

    # 8. Deep burgundy obi + fine braided gold obijime cord
    for y in range(384, 512):
        ty = (y - 384) / 127.0
        for x in range(256, 384):
            if 0.45 <= ty <= 0.55:
                cord_t = abs(ty - 0.50) / 0.05
                braid = 0.5 + 0.5 * math.sin(x * 0.55 + y * 0.45)
                px[x, y] = lerp_rgb((232, 192, 112), (154, 110, 42), cord_t * 0.44 + braid * 0.28)
            else:
                weave = 0.5 + 0.5 * math.sin(x * 0.22) * math.cos(y * 0.22)
                px[x, y] = lerp_rgb((78, 13, 30), (38, 6, 15), abs(ty - 0.5) * 0.95 + weave * 0.16)

    # 9. Dark theater velvet curtain
    for y in range(256, 448):
        ty = (y - 256) / 191.0
        for x in range(384, 512):
            tx = (x - 384) / 127.0
            drape = 0.5 + 0.5 * math.sin(tx * math.pi * 5.0)
            px[x, y] = lerp_rgb((34, 33, 42), (10, 10, 14), drape * 0.68 + ty * 0.28)

    # 10. Delicate glowing crimson surgical thread
    for y in range(448, 512):
        for x in range(384, 512):
            glow = 0.5 + 0.5 * math.sin((x + y) * 0.35)
            px[x, y] = lerp_rgb((252, 68, 92), (182, 16, 38), glow * 0.42)

    # 11. Zone 0: Delicate Anime Porcelain Face (0..192, 0..192, 2x supersampled 384x384)
    face_ss = Image.new("RGBA", (384, 384), (236, 231, 223, 255))
    fpx = face_ss.load()
    for y in range(384):
        ny = (y - 188.0) / 188.0
        for x in range(384):
            nx = (x - 192.0) / 188.0
            oval_r = math.hypot(nx * (1.05 + max(0.0, ny) * 0.38), ny * 0.92)
            jaw_taper = max(0.0, (oval_r - 0.68) * 1.15)
            forehead_shade = max(0.0, (-ny - 0.72) * 0.55)
            base_c = lerp_rgb((240, 235, 227), (198, 190, 180), min(1.0, (oval_r ** 2.1) * 0.36 + jaw_taper * 0.55 + forehead_shade))
            blush_l = math.exp(-((nx + 0.38) ** 2 / 0.05 + (ny - 0.12) ** 2 / 0.036))
            blush_r = math.exp(-((nx - 0.38) ** 2 / 0.05 + (ny - 0.12) ** 2 / 0.036))
            fpx[x, y] = lerp_rgb(base_c[:3], (224, 184, 184), min(1.0, (blush_l + blush_r) * 0.17))

    fd = ImageDraw.Draw(face_ss)
    fd.polygon([(0, 0), (88, 0), (34, 88), (0, 132)], fill=(19, 14, 25, 255))
    fd.polygon([(384, 0), (296, 0), (350, 88), (384, 132)], fill=(19, 14, 25, 255))

    def draw_bezier(pts, color, width):
        samples = []
        p0, p1, p2, p3 = pts
        for i in range(45):
            t = i / 44.0
            mt = 1 - t
            bx = mt**3 * p0[0] + 3 * mt**2 * t * p1[0] + 3 * mt * t**2 * p2[0] + t**3 * p3[0]
            by = mt**3 * p0[1] + 3 * mt**2 * t * p1[1] + 3 * mt * t**2 * p2[1] + t**3 * p3[1]
            samples.append((bx, by))
        fd.line(samples, fill=color, width=width, joint="curve")

    # Serene melancholic eyebrows (matching manga close-up reference!)
    draw_bezier([(78, 166), (112, 158), (144, 160), (164, 168)], (44, 35, 50, 200), width=4)
    draw_bezier([(306, 166), (272, 158), (240, 160), (220, 168)], (44, 35, 50, 200), width=4)
    draw_bezier([(82, 192), (114, 185), (142, 190), (158, 197)], (166, 156, 148, 145), width=2)
    draw_bezier([(302, 192), (270, 185), (242, 190), (226, 197)], (166, 156, 148, 145), width=2)
    draw_bezier([(78, 210), (114, 224), (144, 218), (160, 207)], (188, 178, 170, 120), width=5)
    draw_bezier([(306, 210), (270, 224), (240, 218), (224, 207)], (188, 178, 170, 120), width=5)
    draw_bezier([(70, 204), (110, 223), (144, 218), (162, 205)], (18, 13, 22, 255), width=8)
    draw_bezier([(314, 204), (274, 223), (240, 218), (222, 205)], (18, 13, 22, 255), width=8)
    draw_bezier([(72, 206), (62, 212), (57, 214), (52, 216)], (22, 16, 26, 220), width=4)
    draw_bezier([(312, 206), (322, 212), (327, 214), (332, 216)], (22, 16, 26, 220), width=4)
    draw_bezier([(191, 212), (189, 236), (188, 254), (190, 265)], (186, 176, 168, 130), width=3)
    fd.line([(188, 266), (197, 266)], fill=(172, 162, 154, 155), width=3)
    fd.polygon([(166, 308), (180, 303), (192, 306), (204, 303), (218, 308), (205, 311), (192, 312), (179, 311)], fill=(170, 82, 94, 215))
    fd.polygon([(172, 311), (192, 312), (212, 311), (205, 320), (192, 323), (179, 320)], fill=(182, 94, 106, 200))
    fd.ellipse([183, 313, 201, 319], fill=(214, 134, 142, 140))
    draw_bezier([(166, 309), (181, 312), (203, 312), (218, 309)], (104, 42, 54, 205), width=2)

    img.paste(face_ss.resize((192, 192), Image.Resampling.LANCZOS), (0, 0))
    return img


class ModelBuilder:
    def __init__(self):
        self.groups = {}
        self.parent_map = {}
        self.root_children = []
        self.elements = []
        self.animations = []

    def add_group(self, name: str, origin, parent=None, rotation=None):
        g = {
            "name": name,
            "origin": [round(v, 3) for v in origin],
            "rotation": [round(v, 3) for v in (rotation if rotation else [0, 0, 0])],
            "color": 0,
            "uuid": det_uuid(f"grp.{name}"),
            "export": True,
            "mirror_uv": False,
            "isOpen": False,
            "locked": False,
            "visibility": True,
            "autouv": 0,
            "children": [],
        }
        self.groups[name] = g
        self.parent_map[name] = parent
        if parent is None:
            self.root_children.append(g)
        else:
            self.groups[parent]["children"].append(g)
        return name

    def add_cube(self, name: str, fr, to, parent: str, mat: str, origin=None, rotation=None, face_mats=None, inflate=0.0):
        c_uuid = det_uuid(f"cube.{name}")
        faces = {}
        for fdir in ("north", "east", "south", "west", "up", "down"):
            m = face_mats.get(fdir, mat) if face_mats else mat
            faces[fdir] = {"uv": list(UV[m]), "texture": 0}
        cube = {
            "name": name,
            "box_uv": False,
            "render_order": "default",
            "locked": False,
            "export": True,
            "scope": 0,
            "allow_mirror_modeling": True,
            "from": [round(v, 3) for v in fr],
            "to": [round(v, 3) for v in to],
            "inflate": inflate,
            "autouv": 0,
            "color": 0,
            "origin": [round(v, 3) for v in (origin if origin else [(fr[0]+to[0])/2, (fr[1]+to[1])/2, (fr[2]+to[2])/2])],
            "rotation": [round(v, 3) for v in (rotation if rotation else [0, 0, 0])],
            "faces": faces,
            "type": "cube",
            "uuid": c_uuid,
        }
        self.elements.append(cube)
        self.groups[parent]["children"].append(c_uuid)
        return c_uuid

    def add_bjd_sphere(self, prefix: str, cx: float, cy: float, cz: float, r: float, parent: str, mat: str = "joint"):
        if r < 1.1:
            self.add_cube(f"{prefix}_c", [cx - r, cy - r*0.82, cz - r], [cx + r, cy + r*0.82, cz + r], parent, mat)
            return
        s1 = max(0.2, r * 0.85)
        sx_y = max(0.2, r * 0.62)
        sx_z = max(0.2, r * 0.62)
        sy_x = max(0.2, r * 0.62 - 0.16)
        sy_z = max(0.2, r * 0.62 - 0.16)
        sz_x = max(0.2, r * 0.62 - 0.32)
        sz_y = max(0.2, r * 0.62 - 0.32)
        self.add_cube(f"{prefix}_c", [cx - s1, cy - s1, cz - s1], [cx + s1, cy + s1, cz + s1], parent, mat)
        self.add_cube(f"{prefix}_x", [cx - r, cy - sx_y, cz - sx_z], [cx + r, cy + sx_y, cz + sx_z], parent, mat)
        self.add_cube(f"{prefix}_y", [cx - sy_x, cy - r, cz - sy_z], [cx + sy_x, cy + r, cz + sy_z], parent, mat)
        self.add_cube(f"{prefix}_z", [cx - sz_x, cy - sz_y, cz - r], [cx + sz_x, cy + sz_y, cz + r], parent, mat)

    def add_smooth_segment(self, prefix: str, cx: float, y0: float, y1: float, cz: float, rx: float, rz: float, parent: str, mat: str, y_inset: float = 0.15):
        self.add_cube(f"{prefix}_core", [cx - rx*0.86, y0, cz - rz*0.86], [cx + rx*0.86, y1, cz + rz*0.86], parent, mat)
        self.add_cube(f"{prefix}_rx", [cx - rx, y0 + y_inset, cz - rz*0.58], [cx + rx, y1 - y_inset, cz + rz*0.58], parent, mat)
        self.add_cube(f"{prefix}_rz", [cx - rx*0.58, y0 + y_inset * 2.1, cz - rz], [cx + rx*0.58, y1 - y_inset * 2.1, cz + rz], parent, mat)

    def add_animation(self, name: str, length: float, loop: str, tracks: dict):
        animators = {}
        for bone_name, channels in tracks.items():
            g = self.groups[bone_name]
            kfs = []
            for ch, pts in channels.items():
                for t, val, interp in pts:
                    kfs.append({
                        "channel": ch,
                        "data_points": [{"x": str(round(val[0], 2)), "y": str(round(val[1], 2)), "z": str(round(val[2], 2))}],
                        "uuid": det_uuid(f"kf.{name}.{bone_name}.{ch}.{t}"),
                        "time": float(t),
                        "color": -1,
                        "interpolation": interp,
                    })
            animators[g["uuid"]] = {"name": bone_name, "type": "bone", "keyframes": kfs}
        self.animations.append({
            "uuid": det_uuid(f"anim.{name}"),
            "name": name,
            "loop": loop,
            "override": False,
            "length": float(length),
            "snapping": 20,
            "selected": False,
            "saved": True,
            "path": "",
            "anim_time_update": "",
            "blend_weight": "",
            "start_delay": "",
            "loop_delay": "",
            "animators": animators,
        })

    def eval_track(self, anim_tracks, bone, ch, t, default=(0.0, 0.0, 0.0)):
        pts = anim_tracks.get(bone, {}).get(ch)
        if not pts:
            return list(default)
        pts = sorted(pts, key=lambda p: p[0])
        if t <= pts[0][0]:
            return list(pts[0][1])
        if t >= pts[-1][0]:
            return list(pts[-1][1])
        for i in range(len(pts) - 1):
            t0, v0, _ = pts[i]
            t1, v1, _ = pts[i + 1]
            if t0 <= t <= t1:
                u = (t - t0) / max(1e-6, t1 - t0)
                return [v0[k] + (v1[k] - v0[k]) * u for k in range(3)]
        return list(default)

    def world_pos_of(self, bone_name: str, anim_tracks: dict, t: float, local_pt=None):
        chain = []
        cur = bone_name
        while cur is not None:
            chain.append(cur)
            cur = self.parent_map.get(cur)
        chain.reverse()
        pt = list(local_pt if local_pt is not None else self.groups[bone_name]["origin"])

        def rot_xyz(v, rx_d, ry_d, rz_d):
            x, y, z = v
            rx, ry, rz = math.radians(rx_d), math.radians(ry_d), math.radians(rz_d)
            y, z = y * math.cos(rx) - z * math.sin(rx), y * math.sin(rx) + z * math.cos(rx)
            x, z = x * math.cos(ry) + z * math.sin(ry), -x * math.sin(ry) + z * math.cos(ry)
            x, y = x * math.cos(rz) - y * math.sin(rz), x * math.sin(rz) + y * math.cos(rz)
            return [x, y, z]

        for bname in reversed(chain):
            g = self.groups[bname]
            org = g["origin"]
            rest_r = g["rotation"]
            anim_r = self.eval_track(anim_tracks, bname, "rotation", t, (0, 0, 0))
            anim_p = self.eval_track(anim_tracks, bname, "position", t, (0, 0, 0))
            rel = [pt[k] - org[k] for k in range(3)]
            rel = rot_xyz(rel, rest_r[0] + anim_r[0], rest_r[1] + anim_r[1], rest_r[2] + anim_r[2])
            pt = [org[k] + rel[k] + anim_p[k] for k in range(3)]
        return pt


def build_model():
    b = ModelBuilder()

    # =========================================================================
    # 1. CANONICAL SKELETON (facing -Z; RIGHT=+X, LEFT=-X)
    # =========================================================================
    b.add_group("root", [0, 0, 0])
    b.add_group("pelvis", [0, 24, 0], "root")
    b.add_group("robe_base", [0, 24, 0], "pelvis")
    b.add_group("robe_skirt_front", [0, 21, -10], "robe_base")
    b.add_group("robe_skirt_left", [-15, 19, 0], "robe_base")
    b.add_group("robe_skirt_right", [15, 19, 0], "robe_base")
    b.add_group("robe_train_back", [0, 17, 14], "robe_base")

    b.add_group("torso_lower", [0, 26, 0], "pelvis")
    b.add_group("torso_upper", [0, 48, 0], "torso_lower")
    # BUG #1 FIX: Lower rear hair drape parented cleanly to `torso_upper` behind the back (Z=+9.8..+14.8)!
    # Can NEVER swing forward through the chest when the head looks forward!
    b.add_group("hair_back_flow", [0, 72, 10.5], "torso_upper")

    b.add_group("neck", [0, 74, -1], "torso_upper")
    b.add_group("head", [0, 84, -2], "neck")
    b.add_group("hair_crown", [0, 98, 0], "head")

    # 3-segment curved front hair locks framing face & resting softly near ground in low pose!
    b.add_group("hair_lock_front_left", [-8.0, 95, -7.2], "hair_crown")
    b.add_group("hair_lock_front_left_mid", [-8.6, 72, -8.8], "hair_lock_front_left")
    b.add_group("hair_lock_front_left_tip", [-9.2, 52, -9.8], "hair_lock_front_left_mid")

    b.add_group("hair_lock_front_right", [8.0, 95, -7.2], "hair_crown")
    b.add_group("hair_lock_front_right_mid", [8.6, 72, -8.8], "hair_lock_front_right")
    b.add_group("hair_lock_front_right_tip", [9.2, 52, -9.8], "hair_lock_front_right_mid")

    for side, sgn in (("right", 1), ("left", -1)):
        b.add_group(f"clavicle_{side}", [sgn * 7.8, 71.5, 0], "torso_upper")
        b.add_group(f"shoulder_{side}", [sgn * 17.5, 69.5, 0], f"clavicle_{side}", rotation=[0, 0, sgn * 16])
        b.add_group(f"elbow_{side}", [sgn * 18.2, 44.5, 0], f"shoulder_{side}")
        b.add_group(f"wrist_{side}", [sgn * 18.2, 22.5, 0], f"elbow_{side}")
        b.add_group(f"hand_{side}", [sgn * 18.2, 19.0, 0], f"wrist_{side}")

        b.add_group(f"thumb_{side}_1", [sgn * 17.8, 16.6, -2.9], f"hand_{side}")
        b.add_group(f"thumb_{side}_2", [sgn * 17.4, 13.5, -4.5], f"thumb_{side}_1")

        fspecs = [
            ("index",  -2.4, 12.2, 3.6, 3.1, 2.7),
            ("middle", -0.8, 12.0, 4.1, 3.5, 3.0),
            ("ring",    0.8, 12.2, 3.7, 3.1, 2.7),
            ("pinky",   2.3, 12.8, 2.9, 2.4, 2.1),
        ]
        for fname, fz, fy0, l1, l2, l3 in fspecs:
            b.add_group(f"{fname}_{side}_1", [sgn * 18.2, fy0, fz], f"hand_{side}")
            b.add_group(f"{fname}_{side}_2", [sgn * 18.2, fy0 - l1, fz], f"{fname}_{side}_1")
            b.add_group(f"{fname}_{side}_3", [sgn * 18.2, fy0 - l1 - l2, fz], f"{fname}_{side}_2")

    # Delicate surgical suture thread rig positioned right in front of her low suture hands!
    b.add_group("suture_thread_rig", [0, 32.0, -76.0], "pelvis")
    b.add_group("suture_stitch_1", [-7.5, 32.0, -76.0], "suture_thread_rig")
    b.add_group("suture_stitch_2", [-2.5, 32.0, -76.0], "suture_thread_rig")
    b.add_group("suture_stitch_3", [2.5, 32.0, -76.0], "suture_thread_rig")
    b.add_group("suture_stitch_4", [7.5, 32.0, -76.0], "suture_thread_rig")
    b.add_group("suture_thread_needle", [0, 32.0, -76.0], "suture_thread_rig")

    # Dark velvet stage curtain (overlapping center hem, zero gap, left hem grabbed by LEFT hand!)
    b.add_group("curtain_stage", [0, 0, -56])
    b.add_group("curtain_left_panel", [-76, 138, -56], "curtain_stage")
    b.add_group("curtain_left_hem", [-3.5, 34, -56], "curtain_left_panel")
    b.add_group("curtain_left_fold", [-3.5, 34, -56], "curtain_left_hem")
    b.add_group("curtain_right_panel", [76, 138, -56], "curtain_stage")
    b.add_group("curtain_right_hem", [3.5, 34, -56], "curtain_right_panel")

    # =========================================================================
    # 2. SCULPTED 3D GEOMETRY (ZERO Z-FIGHTING, ZERO CHEST HAIR CLIPPING!)
    # =========================================================================
    # --- A. DELICATE OVAL PORCELAIN HEAD & SMOOTH NECK ---
    b.add_cube("head_face_oval", [-6.5, 84.8, -9.2], [6.5, 102.6, -5.8], "head", "porcelain", face_mats={"north": "face_front"})
    for side, sgn in (("right", 1), ("left", -1)):
        b.add_cube(
            f"head_cheek_bevel_{side}",
            [sgn * 5.0 if sgn > 0 else -7.7, 85.4, -8.4],
            [7.7 if sgn > 0 else sgn * 5.0, 102.0, -2.0],
            "head", "porcelain",
            origin=[sgn * 6.4, 94.0, -6.2], rotation=[0, -sgn * 22, 0],
        )
    b.add_cube("head_cranium_core", [-7.2, 85.6, -5.6], [7.2, 103.5, 4.8], "head", "porcelain")

    b.add_cube("neck_core", [-2.75, 72.2, -4.15], [2.75, 85.4, 1.15], "neck", "porcelain")
    b.add_cube("neck_side_soft", [-3.05, 72.4, -3.45], [3.05, 85.1, 0.45], "neck", "porcelain")
    b.add_cube("neck_front_soft", [-2.15, 72.6, -4.45], [2.15, 84.8, 1.45], "neck", "porcelain")

    # --- B. SCULPTED OIRAN SHIMADA HAIR (BUG #1 FIXED: BACK HAIR STAYS BEHIND BACK!) ---
    b.add_cube("hair_crown_top", [-8.4, 102.1, -8.8], [8.4, 108.4, 7.2], "hair_crown", "hair")
    b.add_cube("hair_crown_dome", [-6.6, 107.8, -7.0], [6.6, 111.2, 6.0], "hair_crown", "hair")
    b.add_cube("hair_skull_back_wrap", [-8.8, 81.2, -2.8], [8.8, 104.8, 8.2], "hair_crown", "hair")
    # Short nape wrap attached to head (stops at Y=75.0 so it NEVER crosses the chest!)
    b.add_cube("hair_nape_short", [-8.4, 75.0, 2.2], [8.4, 83.2, 8.8], "hair_crown", "hair", origin=[0, 82.0, 5.5], rotation=[10, 0, 0])
    for side, sgn in (("right", 1), ("left", -1)):
        b.add_cube(
            f"hair_temple_{side}",
            [sgn * 6.3 if sgn > 0 else -10.8, 80.5, -8.4],
            [10.8 if sgn > 0 else sgn * 6.3, 104.2, 6.8],
            "hair_crown", "hair",
            origin=[sgn * 8.2, 97.0, -1.2], rotation=[0, 0, sgn * 5],
        )
        b.add_cube(
            f"hair_loop_top_{side}",
            [sgn * 3.8 if sgn > 0 else -14.8, 107.6, -3.4],
            [14.8 if sgn > 0 else sgn * 3.8, 115.6, 7.2],
            "hair_crown", "hair",
            origin=[sgn * 9.2, 111.6, 1.8], rotation=[8, sgn * 8, sgn * 16],
        )
        b.add_cube(
            f"hair_loop_side_{side}",
            [sgn * 9.2 if sgn > 0 else -18.2, 98.2, -2.4],
            [18.2 if sgn > 0 else sgn * 9.2, 108.8, 7.0],
            "hair_crown", "hair",
            origin=[sgn * 13.5, 103.5, 2.2], rotation=[4, sgn * 12, sgn * 28],
        )
        b.add_cube(
            f"hair_loop_curl_{side}",
            [sgn * 8.6 if sgn > 0 else -14.8, 91.4, -5.8],
            [14.8 if sgn > 0 else sgn * 8.6, 100.6, 4.2],
            "hair_crown", "hair",
            origin=[sgn * 11.4, 96.0, -1.0], rotation=[-8, -sgn * 10, sgn * 18],
        )
    b.add_cube("hair_bun_center", [-6.4, 109.4, -1.8], [6.4, 118.0, 8.2], "hair_crown", "hair", origin=[0, 113.5, 3.2], rotation=[6, 0, 0])
    b.add_cube("hair_bun_cap", [-4.6, 117.4, -0.4], [4.6, 120.2, 6.8], "hair_crown", "hair")

    # 3-segment curved front hair locks
    for side, sgn in (("right", 1), ("left", -1)):
        b.add_smooth_segment(f"hair_fl1_{side}", sgn * 8.1, 72.2, 103.0, -8.3, 2.0, 1.7, f"hair_lock_front_{side}", "hair", y_inset=0.20)
        b.add_smooth_segment(f"hair_fl2_{side}", sgn * 8.6, 52.2, 72.6, -9.4, 1.65, 1.4, f"hair_lock_front_{side}_mid", "hair", y_inset=0.20)
        b.add_smooth_segment(f"hair_fl3_{side}", sgn * 9.3, 35.0, 52.6, -10.3, 1.2, 1.0, f"hair_lock_front_{side}_tip", "hair", y_inset=0.20)

    # BUG #1 FIX: Back hair cascade strictly BEHIND torso_upper (Z=+9.2..+14.8, parent=hair_back_flow -> torso_upper!)
    b.add_cube("hair_back_upper", [-10.2, 54.0, 9.2], [10.2, 74.0, 13.6], "hair_back_flow", "hair", origin=[0, 73.0, 10.5], rotation=[6, 0, 0])
    b.add_cube("hair_back_lower", [-11.4, 34.0, 10.6], [11.4, 55.2, 14.8], "hair_back_flow", "hair", origin=[0, 54.5, 12.0], rotation=[10, 0, 0])

    # --- C. FEMININE TORSO, CROSSED V-COLLAR & LAYERED OBI ---
    b.add_smooth_segment("waist_body", 0.0, 24.4, 48.6, 0.2, 10.6, 8.1, "torso_lower", "robe", y_inset=0.22)
    b.add_smooth_segment("obi_sash", 0.0, 29.2, 42.2, 0.2, 11.8, 9.2, "torso_lower", "obi", y_inset=0.22)
    b.add_cube("obi_knot_core", [-7.6, 30.2, 9.4], [7.6, 42.6, 14.8], "torso_lower", "obi")
    b.add_cube("obi_knot_band", [-2.6, 29.6, 10.2], [2.6, 43.2, 16.0], "torso_lower", "robe_gold")
    for side, sgn in (("right", 1), ("left", -1)):
        b.add_cube(
            f"obi_wing_{side}",
            [sgn * 2.2 if sgn > 0 else -11.4, 32.0, 10.6],
            [11.4 if sgn > 0 else sgn * 2.2, 41.2, 15.6],
            "torso_lower", "obi",
            origin=[sgn * 6.5, 36.6, 13.0], rotation=[6, -sgn * 14, sgn * 10],
        )
        b.add_cube(
            f"obi_tail_{side}",
            [sgn * 3.0 if sgn > 0 else -10.2, 18.2, 11.4],
            [10.2 if sgn > 0 else sgn * 3.0, 32.0, 14.8],
            "torso_lower", "obi",
            origin=[sgn * 6.6, 31.6, 13.0], rotation=[14, 0, -sgn * 10],
        )

    b.add_smooth_segment("chest_body", 0.0, 48.0, 73.6, -0.4, 12.4, 8.6, "torso_upper", "robe", y_inset=0.24)
    for side, sgn in (("right", 1), ("left", -1)):
        b.add_cube(
            f"shoulder_drape_{side}",
            [sgn * 4.5 if sgn > 0 else -14.2, 67.2, -7.8],
            [14.2 if sgn > 0 else sgn * 4.5, 75.4, 7.6],
            "torso_upper", "robe",
            origin=[sgn * 11.0, 73.5, 0.0], rotation=[0, 0, sgn * 13],
        )

    b.add_cube("chest_neck_skin", [-3.2, 65.2, -9.15], [3.2, 74.2, -7.2], "torso_upper", "porcelain")
    b.add_cube("juban_v_right", [2.6, 56.5, -9.55], [5.2, 74.0, -8.55], "torso_upper", "juban", origin=[4.0, 73.6, -9.05], rotation=[0, 0, -20])
    b.add_cube("kimono_lapel_right", [4.8, 52.5, -9.85], [8.6, 74.0, -8.45], "torso_upper", "robe", origin=[6.6, 73.6, -9.15], rotation=[0, 0, -18])
    b.add_cube("juban_v_left", [-5.2, 56.2, -9.85], [-2.6, 74.0, -8.85], "torso_upper", "juban", origin=[-4.0, 73.6, -9.35], rotation=[0, 0, 21])
    b.add_cube("kimono_lapel_left", [-8.6, 52.0, -10.2], [-4.8, 74.0, -8.75], "torso_upper", "robe", origin=[-6.6, 73.6, -9.45], rotation=[0, 0, 19])
    b.add_cube("lapel_trim_left", [-5.1, 52.6, -10.38], [-4.1, 73.6, -9.88], "torso_upper", "robe_gold", origin=[-4.6, 73.6, -10.1], rotation=[0, 0, 19])

    # --- D. ORGANIC LAYERED DRAPED CRIMSON KIMONO SKIRT & TRAIN ---
    b.add_smooth_segment("robe_tier_top", 0.0, 15.8, 25.8, 1.2, 13.8, 12.6, "robe_base", "robe", y_inset=0.22)
    b.add_smooth_segment("robe_tier_mid", 0.0, 7.2,  16.8, 3.8, 18.4, 17.2, "robe_base", "robe", y_inset=0.22)
    b.add_smooth_segment("robe_tier_bot", 0.0, 0.0,   8.6, 7.2, 23.6, 22.0, "robe_base", "robe_gold", y_inset=0.22)

    b.add_cube("robe_front_pleat_c", [-7.8, 0.0, -18.5], [7.8, 21.0, -10.2], "robe_skirt_front", "robe_gold", origin=[0, 21, -10.2], rotation=[-16, 0, 0])
    for side, sgn in (("right", 1), ("left", -1)):
        b.add_cube(
            f"robe_front_pleat_{side}",
            [sgn * 5.2 if sgn > 0 else -15.6, 0.0, -16.8],
            [15.6 if sgn > 0 else sgn * 5.2, 20.2, -8.2],
            "robe_skirt_front", "robe",
            origin=[sgn * 9.5, 20.2, -9.0], rotation=[-14, sgn * 16, -sgn * 8],
        )
        b.add_cube(
            f"robe_side_fold_hi_{side}",
            [sgn * 11.2 if sgn > 0 else -22.8, 3.5, -7.5],
            [22.8 if sgn > 0 else sgn * 11.2, 16.5, 12.5],
            f"robe_skirt_{side}", "robe",
            origin=[sgn * 13.0, 16.5, 2.5], rotation=[4, sgn * 10, -sgn * 26],
        )
        b.add_cube(
            f"robe_side_fold_lo_{side}",
            [sgn * 15.5 if sgn > 0 else -31.5, 0.0, -5.0],
            [31.5 if sgn > 0 else sgn * 15.5, 10.0, 21.5],
            f"robe_skirt_{side}", "robe_gold",
            origin=[sgn * 17.5, 10.0, 8.0], rotation=[6, sgn * 16, -sgn * 18],
        )
        b.add_cube(
            f"robe_side_puddle_{side}",
            [sgn * 20.0 if sgn > 0 else -36.5, 0.0, 4.0],
            [36.5 if sgn > 0 else sgn * 20.0, 5.2, 32.0],
            f"robe_skirt_{side}", "robe",
            origin=[sgn * 22.0, 5.2, 18.0], rotation=[4, sgn * 22, -sgn * 10],
        )

    b.add_cube("robe_train_center_1", [-12.5, 0.0, 14.2], [12.5, 13.2, 34.0], "robe_train_back", "robe", origin=[0, 13.2, 14.2], rotation=[26, 0, 0])
    b.add_cube("robe_train_center_2", [-15.0, 0.0, 28.0], [15.0, 7.6, 48.0], "robe_train_back", "robe_gold", origin=[0, 7.6, 28.0], rotation=[14, 0, 0])
    b.add_cube("robe_train_tail_tip", [-18.0, 0.0, 42.0], [18.0, 3.8, 56.0], "robe_train_back", "robe", origin=[0, 3.8, 42.0], rotation=[8, 0, 0])
    for side, sgn in (("right", 1), ("left", -1)):
        b.add_cube(
            f"robe_train_wing_{side}",
            [sgn * 9.0 if sgn > 0 else -26.0, 0.0, 18.0],
            [26.0 if sgn > 0 else sgn * 9.0, 9.8, 44.0],
            "robe_train_back", "robe",
            origin=[sgn * 16.0, 9.8, 18.0], rotation=[16, -sgn * 16, -sgn * 8],
        )

    # --- E. CLEAN PORCELAIN ARMS & SLENDER ANATOMICAL HANDS ---
    for side, sgn in (("right", 1), ("left", -1)):
        sx = sgn * 17.5
        ax = sgn * 18.2
        nail_face = "east" if sgn > 0 else "west"

        # No sleeves: in the manga and the anime her arms are bare porcelain from the shoulder down.
        b.add_bjd_sphere(f"j_sh_{side}", sx, 69.5, 0.0, 3.6, f"shoulder_{side}", "porcelain")
        # Two caps round the shoulder off above and outside.
        b.add_cube(f"j_sh_cap_top_{side}", [sx - 2.1, 72.5, -2.1], [sx + 2.1, 74.0, 2.1], f"shoulder_{side}", "porcelain")
        b.add_cube(f"j_sh_cap_out_{side}", [min(sx + sgn * 3.0, sx + sgn * 4.4), 67.4, -2.1], [max(sx + sgn * 3.0, sx + sgn * 4.4), 71.6, 2.1], f"shoulder_{side}", "porcelain")
        b.add_smooth_segment(f"uarm_{side}", ax, 46.8, 68.4, 0.0, 3.1, 3.1, f"shoulder_{side}", "porcelain", y_inset=0.20)

        b.add_bjd_sphere(f"j_el_{side}", ax, 44.5, 0.0, 2.9, f"elbow_{side}", "joint")
        b.add_smooth_segment(f"farm_hi_{side}", ax, 32.8, 43.2, 0.0, 2.30, 2.30, f"elbow_{side}", "porcelain", y_inset=0.18)
        b.add_smooth_segment(f"farm_lo_{side}", ax, 22.8, 32.4, 0.0, 1.98, 1.98, f"elbow_{side}", "porcelain", y_inset=0.18)
        b.add_cube(f"farm_ring_{side}", [ax - 2.18, 32.1, -2.18], [ax + 2.18, 33.1, 2.18], f"elbow_{side}", "joint")

        b.add_bjd_sphere(f"j_wr_{side}", ax, 20.7, 0.0, 1.8, f"wrist_{side}", "joint")
        b.add_cube(f"palm_hi_{side}", [ax - 0.88, 15.6, -2.5], [ax + 0.88, 19.1, 2.5], f"hand_{side}", "porcelain")
        b.add_cube(f"palm_lo_{side}", [ax - 0.94, 12.1, -3.22], [ax + 0.94, 15.4, 3.05], f"hand_{side}", "porcelain")

        b.add_bjd_sphere(f"kn_th1_{side}", sgn * 17.8, 16.6, -2.9, 0.68, f"thumb_{side}_1", "joint")
        b.add_cube(f"th1_{side}", [sgn * 17.8 - 0.54, 13.7, -4.2], [sgn * 17.8 + 0.54, 16.2, -3.0], f"thumb_{side}_1", "porcelain", origin=[sgn * 17.8, 16.6, -2.9], rotation=[22, 0, sgn * 10])
        b.add_bjd_sphere(f"kn_th2_{side}", sgn * 17.4, 13.5, -4.5, 0.56, f"thumb_{side}_2", "joint")
        b.add_cube(f"th2_{side}", [sgn * 17.4 - 0.42, 10.6, -5.0], [sgn * 17.4 + 0.42, 13.1, -4.1], f"thumb_{side}_2", "porcelain", origin=[sgn * 17.4, 13.5, -4.5], rotation=[16, 0, sgn * 14], face_mats={nail_face: "fingertip"})

        fspecs = [
            ("index",  -2.4, 12.2, 3.6, 3.1, 2.7, 0.50, 0.42, 0.34),
            ("middle", -0.8, 12.0, 4.1, 3.5, 3.0, 0.53, 0.44, 0.36),
            ("ring",    0.8, 12.2, 3.7, 3.1, 2.7, 0.49, 0.41, 0.33),
            ("pinky",   2.3, 12.8, 2.9, 2.4, 2.1, 0.43, 0.36, 0.29),
        ]
        for fname, fz, fy0, l1, l2, l3, r1, r2, r3 in fspecs:
            b.add_bjd_sphere(f"kn_{fname}_{side}_1", ax, fy0, fz, r1 + 0.14, f"{fname}_{side}_1", "joint")
            b.add_cube(f"{fname}_{side}_p1", [ax - r1, fy0 - l1 + 0.18, fz - r1], [ax + r1, fy0 - 0.18, fz + r1], f"{fname}_{side}_1", "porcelain")
            fy1 = fy0 - l1
            b.add_bjd_sphere(f"kn_{fname}_{side}_2", ax, fy1, fz, r1 + 0.13, f"{fname}_{side}_2", "joint")
            b.add_cube(f"{fname}_{side}_p2", [ax - r2, fy1 - l2 + 0.18, fz - r2], [ax + r2, fy1 - 0.18, fz + r2], f"{fname}_{side}_2", "porcelain")
            fy2 = fy1 - l2
            b.add_bjd_sphere(f"kn_{fname}_{side}_3", ax, fy2, fz, r2 + 0.13, f"{fname}_{side}_3", "joint")
            b.add_cube(f"{fname}_{side}_p3", [ax - r3, fy2 - l3, fz - r3], [ax + r3, fy2 - 0.18, fz + r3], f"{fname}_{side}_3", "porcelain", face_mats={nail_face: "fingertip"})

    # --- F. DELICATE THIN 3D SURGICAL SUTURE THREAD (0.34u fine crimson strands) ---
    b.add_cube("suture_seam_base", [-10.5, 31.83, -76.17], [10.5, 32.17, -75.83], "suture_thread_rig", "thread")
    for idx, sx_st in enumerate((-7.5, -2.5, 2.5, 7.5), start=1):
        b.add_cube(f"stitch_a_{idx}", [sx_st - 0.18, 29.9, -76.38], [sx_st + 0.18, 34.1, -76.04], f"suture_stitch_{idx}", "thread", origin=[sx_st, 32.0, -76.21], rotation=[0, 0, 28])
        b.add_cube(f"stitch_b_{idx}", [sx_st - 0.18, 29.9, -75.92], [sx_st + 0.18, 34.1, -75.58], f"suture_stitch_{idx}", "thread", origin=[sx_st, 32.0, -75.75], rotation=[0, 0, -28])
    b.add_cube("suture_needle_strand", [-0.16, 32.0, -76.16], [0.16, 38.2, -75.84], "suture_thread_needle", "thread", origin=[0, 32.0, -76.0], rotation=[0, 0, -22])

    # --- G. OVERLAPPING VELVET STAGE CURTAINS ---
    for side, sgn in (("left", -1), ("right", 1)):
        panel = f"curtain_{side}_panel"
        hem = f"curtain_{side}_hem"
        if side == "left":
            b.add_cube("curtain_left_hem_strip", [-6.3, 0.0, -57.4], [0.5, 138.0, -55.6], hem, "curtain")
        else:
            b.add_cube("curtain_right_hem_strip", [-0.5, 0.0, -55.4], [6.3, 138.0, -53.8], hem, "curtain")
        for pi in range(4):
            xa = sgn * (6.5 + pi * 18.0)
            xb = sgn * (24.3 + pi * 18.0)
            z_off = -0.7 if pi % 2 == 0 else 0.7
            xs = sorted([xa, xb])
            b.add_cube(f"curtain_{side}_pleat_{pi}", [xs[0], 0.15 * (pi + 1), -57.2 + z_off], [xs[1], 138.0 - 0.15 * (pi + 1), -54.8 + z_off], panel, "curtain")
    b.add_cube("curtain_left_pinch_fold", [-5.4, 22.0, -59.2], [-0.4, 48.0, -54.4], "curtain_left_fold", "curtain")

    # =========================================================================
    # 3. ALL 8 ANATOMICALLY VERIFIED ANIMATIONS
    # =========================================================================
    def make_finger_tracks(side, key_poses):
        sgn = 1 if side == "right" else -1
        cs = -sgn
        tr = {}
        for fn in ("index", "middle", "ring", "pinky"):
            for seg in (1, 2, 3):
                tr[f"{fn}_{side}_{seg}"] = {"rotation": []}
        tr[f"thumb_{side}_1"] = {"rotation": []}
        tr[f"thumb_{side}_2"] = {"rotation": []}
        for t, ci, cm, cr, cp, cth in key_poses:
            for fn, c in (("index", ci), ("middle", cm), ("ring", cr), ("pinky", cp)):
                tr[f"{fn}_{side}_1"]["rotation"].append((t, [0, 0, cs * c * 0.88], "catmullrom"))
                tr[f"{fn}_{side}_2"]["rotation"].append((t, [0, 0, cs * c * 1.05], "catmullrom"))
                tr[f"{fn}_{side}_3"]["rotation"].append((t, [0, 0, cs * c * 0.78], "catmullrom"))
            tr[f"thumb_{side}_1"]["rotation"].append((t, [-cth * 0.22, sgn * cth * 0.34, cs * cth * 0.62], "catmullrom"))
            tr[f"thumb_{side}_2"]["rotation"].append((t, [0, 0, cs * cth * 0.68], "catmullrom"))
        return tr

    def hide_track(length):
        return {"scale": [
            (0.0, [0, 0, 0], "linear"),
            (round(length * 0.33, 2), [0, 0, 0], "linear"),
            (round(length * 0.66, 2), [0, 0, 0], "linear"),
            (length, [0, 0, 0], "linear"),
        ]}

    # -------------------------------------------------------------------------
    # CALIBRATED LOW GROUNDED MANGA POSE ANGLES (verified by FK solver below!):
    # - torso_lower = [-46, 0, 0], torso_upper = [-20, 0, 0] (total -66 deg low bow!)
    # - neck = [18, 0, 0], head = [26, 0, 0] (head bowed low gazing serenely downward!)
    # - shoulder = [56, 0, +-6], elbow = [14, 0, 0], wrist = [0, +-90, +-76]
    #   -> arms descend cleanly straight down framing the player, PALMS 100% FLAT AT Y=0!
    # -------------------------------------------------------------------------

    # 1) animation.benihime.idle_living (4.0s loop — DEEP LOW MANGA POSTURE, NATURAL PALM-BEARING ARMS!)
    idle_tr = {
        "curtain_stage": hide_track(4.0),
        "suture_thread_rig": hide_track(4.0),
        "pelvis": {"position": [
            (0.0, [0, 0.0, 0], "catmullrom"), (1.0, [0, 0.0, -0.2], "catmullrom"),
            (2.0, [0, 0.0, -0.4], "catmullrom"), (3.0, [0, 0.0, -0.2], "catmullrom"), (4.0, [0, 0.0, 0], "catmullrom"),
        ]},
        "torso_lower": {"rotation": [
            (0.0, [-51.5, 0, 0], "catmullrom"), (1.0, [-50.8, 0.7, 0.4], "catmullrom"),
            (2.0, [-50.2, 0, 0], "catmullrom"), (3.0, [-50.8, -0.7, -0.4], "catmullrom"), (4.0, [-51.5, 0, 0], "catmullrom"),
        ]},
        "torso_upper": {"rotation": [
            (0.0, [-22.0, 0, 0], "catmullrom"), (1.0, [-21.5, 0.8, 0.5], "catmullrom"),
            (2.0, [-21.0, 0, 0], "catmullrom"), (3.0, [-21.5, -0.8, -0.5], "catmullrom"), (4.0, [-22.0, 0, 0], "catmullrom"),
        ]},
        "hair_back_flow": {"rotation": [
            (0.0, [14, 0, 0], "catmullrom"), (2.0, [11, 0, 1.5], "catmullrom"), (4.0, [14, 0, 0], "catmullrom"),
        ]},
        "neck": {"rotation": [
            (0.0, [22, 0, 0.5], "catmullrom"), (1.1, [21.0, 1.5, 1.4], "catmullrom"),
            (2.1, [20.0, 0, -0.5], "catmullrom"), (3.1, [21.0, -1.5, -1.4], "catmullrom"), (4.0, [22, 0, 0.5], "catmullrom"),
        ]},
        "head": {"rotation": [
            (0.0, [30, 0, 1.5], "catmullrom"), (1.2, [28.5, 2.0, 2.5], "catmullrom"),
            (2.2, [27.0, 0, -1.5], "catmullrom"), (3.2, [28.5, -2.0, -2.5], "catmullrom"), (4.0, [30, 0, 1.5], "catmullrom"),
        ]},
        "hair_crown": {"rotation": [(0, [0, 0, 0], "catmullrom"), (2.0, [-1.5, 0, 1.0], "catmullrom"), (4, [0, 0, 0], "catmullrom")]},
        "hair_lock_front_left":     {"rotation": [(0, [24, 0, -5], "catmullrom"), (1.1, [22, 0, -7], "catmullrom"), (2.1, [20, 0, -4], "catmullrom"), (3.1, [22, 0, -6], "catmullrom"), (4, [24, 0, -5], "catmullrom")]},
        "hair_lock_front_left_mid": {"rotation": [(0, [8, 0, -5], "catmullrom"), (1.3, [10, 0, -7], "catmullrom"), (2.3, [6, 0, -3], "catmullrom"), (3.3, [9, 0, -6], "catmullrom"), (4, [8, 0, -5], "catmullrom")]},
        "hair_lock_front_left_tip": {"rotation": [(0, [-20, 0, -22], "catmullrom"), (1.5, [-18, 0, -24], "catmullrom"), (2.5, [-22, 0, -20], "catmullrom"), (4, [-20, 0, -22], "catmullrom")]},
        "hair_lock_front_right":     {"rotation": [(0, [24, 0, 5], "catmullrom"), (1.1, [22, 0, 4], "catmullrom"), (2.1, [20, 0, 7], "catmullrom"), (3.1, [22, 0, 5], "catmullrom"), (4, [24, 0, 5], "catmullrom")]},
        "hair_lock_front_right_mid": {"rotation": [(0, [8, 0, 5], "catmullrom"), (1.3, [6, 0, 3], "catmullrom"), (2.3, [10, 0, 7], "catmullrom"), (3.3, [7, 0, 4], "catmullrom"), (4, [8, 0, 5], "catmullrom")]},
        "hair_lock_front_right_tip": {"rotation": [(0, [-20, 0, 22], "catmullrom"), (1.5, [-22, 0, 20], "catmullrom"), (2.5, [-18, 0, 24], "catmullrom"), (4, [-20, 0, 22], "catmullrom")]},
        "clavicle_right": {"rotation": [(0, [0, 0, -4], "catmullrom"), (2.0, [2, 0, -5], "catmullrom"), (4, [0, 0, -4], "catmullrom")]},
        "clavicle_left":  {"rotation": [(0, [0, 0,  4], "catmullrom"), (2.0, [2, 0,  5], "catmullrom"), (4, [0, 0,  4], "catmullrom")]},
        # Natural forward-angled arms framing wider around the kneeling player, PALMS flat at Y=0 (soft 70 deg wrist, NO 90 deg L-bracket!)
        "shoulder_right": {"rotation": [(0, [76, 0, -18], "catmullrom"), (2.0, [73, 0, -18], "catmullrom"), (4, [76, 0, -18], "catmullrom")]},
        "elbow_right":    {"rotation": [(0, [28, 0, 0], "catmullrom"), (2.0, [25, 0, 0], "catmullrom"), (4, [28, 0, 0], "catmullrom")]},
        "wrist_right":    {"rotation": [(0, [108.0, 22.0, 94.0], "catmullrom"), (2.0, [106.0, 20.0, 94.0], "catmullrom"), (4, [108.0, 22.0, 94.0], "catmullrom")]},
        "shoulder_left":  {"rotation": [(0, [76, 0,  18], "catmullrom"), (2.0, [73, 0,  18], "catmullrom"), (4, [76, 0,  18], "catmullrom")]},
        "elbow_left":     {"rotation": [(0, [28, 0, 0], "catmullrom"), (2.0, [25, 0, 0], "catmullrom"), (4, [28, 0, 0], "catmullrom")]},
        "wrist_left":     {"rotation": [(0, [108.0, -22.0, -94.0], "catmullrom"), (2.0, [106.0, -20.0, -94.0], "catmullrom"), (4, [108.0, -22.0, -94.0], "catmullrom")]},
        "robe_skirt_front": {"rotation": [(0, [-6, 0, 0], "catmullrom"), (2.0, [-8, 0, 0], "catmullrom"), (4, [-6, 0, 0], "catmullrom")]},
        "robe_skirt_right": {"rotation": [(0, [0, 0, -2], "catmullrom"), (2.0, [0, 0, -4], "catmullrom"), (4, [0, 0, -2], "catmullrom")]},
        "robe_skirt_left":  {"rotation": [(0, [0, 0,  2], "catmullrom"), (2.0, [0, 0,  4], "catmullrom"), (4, [0, 0,  2], "catmullrom")]},
        "robe_train_back":  {"rotation": [(0, [2, 0, 0], "catmullrom"), (2.0, [4, 0, 0], "catmullrom"), (4, [2, 0, 0], "catmullrom")]},
    }
    idle_tr.update(make_finger_tracks("right", [
        (0.0,  2,  4,  6,  8,  2),
        (0.8, 12,  6,  4,  6,  6),
        (1.6,  6, 14,  8,  4,  4),
        (2.4,  4,  8, 14, 10,  2),
        (3.2,  2,  4,  8, 16,  4),
        (4.0,  2,  4,  6,  8,  2),
    ]))
    idle_tr.update(make_finger_tracks("left", [
        (0.0,  6,  8,  4,  2,  4),
        (0.8,  2,  4, 12, 14,  2),
        (1.6, 10,  4,  2,  6,  6),
        (2.4, 14, 12,  6,  2,  8),
        (3.2,  4,  8, 12,  8,  4),
        (4.0,  6,  8,  4,  2,  4),
    ]))
    b.add_animation("animation.benihime.idle_living", 4.0, "loop", idle_tr)

    # -------------------------------------------------------------------------
    # 2) animation.benihime.crawl_walk (1.6s loop — PALM-LED NATURAL GROUNDED CRAWL!)
    #    Forearms lean organically forward (~15 deg), wrists stay smooth (+72 -> +24 -> +72,
    #    ZERO backward twist!), alternating flat palm plants at Y=0 with real torso weight roll!
    # -------------------------------------------------------------------------
    crawl_tr = {
        "curtain_stage": hide_track(1.6),
        "suture_thread_rig": hide_track(1.6),
        "pelvis": {"position": [
            (0.0, [ 0.0, 0.0,  0.0], "catmullrom"),
            (0.4, [-2.2, 0.2, -1.6], "catmullrom"),
            (0.8, [ 0.0, 0.0,  0.0], "catmullrom"),
            (1.2, [ 2.2, 0.2, -1.6], "catmullrom"),
            (1.6, [ 0.0, 0.0,  0.0], "catmullrom"),
        ]},
        "torso_lower": {"rotation": [
            (0.0, [-51.5,  0,  0], "catmullrom"),
            (0.4, [-52.5, -6,  4], "catmullrom"),   # Right arm reaches -> weight shifts LEFT (+Z) onto flat left palm!
            (0.8, [-51.5,  0,  0], "catmullrom"),
            (1.2, [-52.5,  6, -4], "catmullrom"),   # Left arm reaches -> weight shifts RIGHT (-Z) onto flat right palm!
            (1.6, [-51.5,  0,  0], "catmullrom"),
        ]},
        "torso_upper": {"rotation": [
            (0.0, [-22.0,  0,  0], "catmullrom"),
            (0.4, [-22.5, -5,  3], "catmullrom"),
            (0.8, [-22.0,  0,  0], "catmullrom"),
            (1.2, [-22.5,  5, -3], "catmullrom"),
            (1.6, [-22.0,  0,  0], "catmullrom"),
        ]},
        "hair_back_flow": {"rotation": [
            (0.0, [14, 0,  0], "catmullrom"), (0.4, [18, 0, -4], "catmullrom"),
            (0.8, [14, 0,  0], "catmullrom"), (1.2, [18, 0,  4], "catmullrom"), (1.6, [14, 0, 0], "catmullrom"),
        ]},
        "neck": {"rotation": [
            (0.0, [22, 0,  0], "catmullrom"), (0.4, [23,  4, -3], "catmullrom"),
            (0.8, [22, 0,  0], "catmullrom"), (1.2, [23, -4,  3], "catmullrom"), (1.6, [22, 0, 0], "catmullrom"),
        ]},
        "head": {"rotation": [
            (0.0, [30, 0,  0], "catmullrom"), (0.4, [31,  5, -3], "catmullrom"),
            (0.8, [30, 0,  0], "catmullrom"), (1.2, [31, -5,  3], "catmullrom"), (1.6, [30, 0, 0], "catmullrom"),
        ]},
        "hair_crown": {"rotation": [(0, [0, 0, 0], "catmullrom"), (0.4, [2, 0, -2], "catmullrom"), (1.2, [2, 0, 2], "catmullrom"), (1.6, [0, 0, 0], "catmullrom")]},
        "hair_lock_front_left":     {"rotation": [(0, [24, 0, -5], "catmullrom"), (0.5, [28, 0, -9], "catmullrom"), (1.3, [20, 0, -3], "catmullrom"), (1.6, [24, 0, -5], "catmullrom")]},
        "hair_lock_front_left_mid": {"rotation": [(0, [8, 0, -5], "catmullrom"), (0.6, [12, 0, -8], "catmullrom"), (1.4, [4, 0, -3], "catmullrom"), (1.6, [8, 0, -5], "catmullrom")]},
        "hair_lock_front_left_tip": {"rotation": [(0, [-20, 0, -20], "catmullrom"), (0.7, [-14, 0, -24], "catmullrom"), (1.5, [-24, 0, -16], "catmullrom"), (1.6, [-20, 0, -20], "catmullrom")]},
        "hair_lock_front_right":     {"rotation": [(0, [24, 0, 5], "catmullrom"), (0.5, [20, 0, 3], "catmullrom"), (1.3, [28, 0, 9], "catmullrom"), (1.6, [24, 0, 5], "catmullrom")]},
        "hair_lock_front_right_mid": {"rotation": [(0, [8, 0, 5], "catmullrom"), (0.6, [4, 0, 3], "catmullrom"), (1.4, [12, 0, 8], "catmullrom"), (1.6, [8, 0, 5], "catmullrom")]},
        "hair_lock_front_right_tip": {"rotation": [(0, [-20, 0, 20], "catmullrom"), (0.7, [-24, 0, 16], "catmullrom"), (1.5, [-14, 0, 24], "catmullrom"), (1.6, [-20, 0, 20], "catmullrom")]},
        # RIGHT ARM: 0.4 lifts smoothly leading with palm (+26 wrist) -> 0.8 plants flat palm at Y=0 -> 1.2 pushes body forward!
        "clavicle_right": {"rotation": [(0.0, [0, 0, -4], "catmullrom"), (0.4, [8, 4, -10], "catmullrom"), (0.8, [2, 0, -4], "catmullrom"), (1.2, [-2, -2, -4], "catmullrom"), (1.6, [0, 0, -4], "catmullrom")]},
        "shoulder_right": {"rotation": [(0.0, [76, 0, -18], "catmullrom"), (0.4, [96, -8, -16], "catmullrom"), (0.8, [78, 0, -18], "catmullrom"), (1.2, [68, 0, -18], "catmullrom"), (1.6, [76, 0, -18], "catmullrom")]},
        "elbow_right":    {"rotation": [(0.0, [28, 0, 0], "catmullrom"), (0.4, [42, 0, 0], "catmullrom"), (0.8, [26, 0, 0], "catmullrom"), (1.2, [28, 0, 0], "catmullrom"), (1.6, [28, 0, 0], "catmullrom")]},
        "wrist_right":    {"rotation": [(0.0, [108.0, 22.0, 94.0], "catmullrom"), (0.4, [26, 0, 90], "catmullrom"), (0.8, [108.0, 22.0, 94.0], "catmullrom"), (1.2, [110.0, 22.0, 94.0], "catmullrom"), (1.6, [108.0, 22.0, 94.0], "catmullrom")]},
        # LEFT ARM: opposite phase! 0.0..0.4 pushes body forward on flat palm -> 1.2 lifts smoothly -> 1.6 plants flat palm at Y=0!
        "clavicle_left": {"rotation": [(0.0, [0, 0, 4], "catmullrom"), (0.4, [-2, 2, 4], "catmullrom"), (0.8, [0, 0, 4], "catmullrom"), (1.2, [8, -4, 10], "catmullrom"), (1.6, [0, 0, 4], "catmullrom")]},
        "shoulder_left": {"rotation": [(0.0, [78, 0, 18], "catmullrom"), (0.4, [68, 0, 18], "catmullrom"), (0.8, [76, 0, 18], "catmullrom"), (1.2, [96, 8, 16], "catmullrom"), (1.6, [78, 0, 18], "catmullrom")]},
        "elbow_left":    {"rotation": [(0.0, [26, 0, 0], "catmullrom"), (0.4, [28, 0, 0], "catmullrom"), (0.8, [28, 0, 0], "catmullrom"), (1.2, [42, 0, 0], "catmullrom"), (1.6, [26, 0, 0], "catmullrom")]},
        "wrist_left":    {"rotation": [(0.0, [108.0, -22.0, -94.0], "catmullrom"), (0.4, [110.0, -22.0, -94.0], "catmullrom"), (0.8, [108.0, -22.0, -94.0], "catmullrom"), (1.2, [26, 0, -90], "catmullrom"), (1.6, [108.0, -22.0, -94.0], "catmullrom")]},
        "robe_skirt_front": {"rotation": [(0, [-6, 0, 0], "catmullrom"), (0.4, [-12, 0, 0], "catmullrom"), (0.8, [-6, 0, 0], "catmullrom"), (1.2, [-12, 0, 0], "catmullrom"), (1.6, [-6, 0, 0], "catmullrom")]},
        "robe_skirt_right": {"rotation": [(0, [0, 0, -2], "catmullrom"), (0.4, [4, 0, -6], "catmullrom"), (1.2, [-4, 0, 2], "catmullrom"), (1.6, [0, 0, -2], "catmullrom")]},
        "robe_skirt_left":  {"rotation": [(0, [0, 0,  2], "catmullrom"), (0.4, [-4, 0, -2], "catmullrom"), (1.2, [4, 0, 6], "catmullrom"), (1.6, [0, 0, 2], "catmullrom")]},
        "robe_train_back":  {"rotation": [(0, [4, 0, 0], "catmullrom"), (0.4, [8, 5, 0], "catmullrom"), (0.8, [4, 0, 0], "catmullrom"), (1.2, [8, -5, 0], "catmullrom"), (1.6, [4, 0, 0], "catmullrom")]},
    }
    crawl_tr.update(make_finger_tracks("right", [
        (0.0,  2,  4,  6,  8,  2),
        (0.4, 18, 22, 26, 30, 10),  # Soft poised doll fingers while reaching forward
        (0.8,  0,  2,  4,  6,  2),  # Splayed flat pressing palm into floor!
        (1.2,  4,  6,  8, 10,  4),
        (1.6,  2,  4,  6,  8,  2),
    ]))
    crawl_tr.update(make_finger_tracks("left", [
        (0.0,  0,  2,  4,  6,  2),
        (0.4,  4,  6,  8, 10,  4),
        (0.8,  2,  4,  6,  8,  2),
        (1.2, 18, 22, 26, 30, 10),
        (1.6,  0,  2,  4,  6,  2),
    ]))
    b.add_animation("animation.benihime.crawl_walk", 1.6, "loop", crawl_tr)

    # -------------------------------------------------------------------------
    # 3) animation.benihime.entrance_560t (28.0s / 560 ticks — LONG 9.5-BLOCK CRAWL + EXACT MANGA CLOSE-UP!)
    #    - 0.0..5.8s : crouched behind closed curtain (Z_behind_curtain = +9.1 blocks!)
    #    - 5.8..10.8s: LEFT HAND emerges palm open thumb UP -> calm wrist twist -> pinch -> FK-locked curtain pull!
    #    - 10.8..17.6s: 4 FULL HEAVY PALM-PLANTED CRAWL STRIDES (+14 -> -108 px = 9.53 blocks!) clearing curtain completely!
    #    - 17.6..22.4s: LOW meticulous surgical suture right behind player!
    #    - 22.4..28.0s: DEEP LOW FINAL MANGA CLOSE-UP POSE (chin at ~2.4 blocks right above kneeling player!)
    # -------------------------------------------------------------------------
    ent_tr = {
        "pelvis": {"position": [
            (0.0,  [ 0.0, 0.0,   14.0], "catmullrom"),
            (6.0,  [ 0.0, 0.0,   14.0], "catmullrom"),
            (8.6,  [ 0.0, 0.0,   12.5], "catmullrom"),
            (10.8, [ 0.0, 0.0,    7.5], "catmullrom"),
            # 4 full heavy grounded crawl strides covering 122 px (~9.53 blocks) completely clear of the curtain!
            (12.2, [-2.2, 0.5,  -16.0], "catmullrom"),   # Stride 1 (Right reach)
            (13.6, [ 2.2, 0.5,  -46.0], "catmullrom"),   # Stride 2 (Left reach — passes through curtain!)
            (15.0, [-2.2, 0.5,  -76.0], "catmullrom"),   # Stride 3 (Right reach — completely clear of curtain!)
            (16.4, [ 2.0, 0.4,  -98.0], "catmullrom"),   # Stride 4 (Left reach — closes in behind player!)
            (17.4, [ 0.0, 0.0, -106.0], "catmullrom"),   # Arrives right behind player for delicate suture!
            (22.4, [ 0.0, 0.0, -107.0], "catmullrom"),
            (23.6, [ 0.0, 0.0, -108.0], "catmullrom"),   # Exact final manga pose (Z_behind = +5.06 -> seamless handoff!)
            (28.0, [ 0.0, 0.0, -108.0], "catmullrom"),
        ]},
        "torso_lower": {"rotation": [
            (0.0,  [-38.0,  0,  0], "catmullrom"),
            (6.0,  [-38.0,  0,  0], "catmullrom"),
            (8.6,  [-38.0,  0,  0], "catmullrom"),
            (9.8,  [-38.0,  6,  2], "catmullrom"),
            (10.8, [-39.0, 10,  3], "catmullrom"),
            # Drops deeply into 4 heavy alternating crawl strides!
            (11.6, [-51.5,  0,  0], "catmullrom"),
            (12.4, [-52.5, -6,  4], "catmullrom"),
            (13.8, [-52.5,  6, -4], "catmullrom"),
            (15.2, [-52.5, -6,  4], "catmullrom"),
            (16.6, [-52.5,  5, -3], "catmullrom"),
            # Low delicate suture right behind player!
            (17.6, [-48.0,  2,  0], "catmullrom"),
            (19.8, [-47.0, -3,  0], "catmullrom"),
            (21.8, [-48.0,  2,  0], "catmullrom"),
            # FINAL MANGA POSE (23.2..28.0s): deep low bow framing kneeling player!
            (23.4, [-51.5,  0,  0], "catmullrom"),
            (25.8, [-50.5,  0,  0], "catmullrom"),
            (28.0, [-51.5,  0,  0], "catmullrom"),
        ]},
        "torso_upper": {"rotation": [
            (0.0,  [-18.0,  0,  0], "catmullrom"),
            (6.0,  [-18.0,  0,  0], "catmullrom"),
            (8.6,  [-18.0,  0,  0], "catmullrom"),
            (9.8,  [-18.0,  5,  2], "catmullrom"),
            (10.8, [-19.0,  9,  3], "catmullrom"),
            (11.6, [-22.0,  0,  0], "catmullrom"),
            (12.4, [-22.5, -5,  3], "catmullrom"),
            (13.8, [-22.5,  5, -3], "catmullrom"),
            (15.2, [-22.5, -5,  3], "catmullrom"),
            (16.6, [-22.5,  4, -2], "catmullrom"),
            (17.6, [-19.5,  3,  0], "catmullrom"),
            (19.8, [-19.5, -3,  0], "catmullrom"),
            (21.8, [-19.5,  2,  0], "catmullrom"),
            (23.4, [-22.0,  0,  0], "catmullrom"),
            (25.8, [-21.0,  0,  0], "catmullrom"),
            (28.0, [-22.0,  0,  0], "catmullrom"),
        ]},
        "hair_back_flow": {"rotation": [
            (0.0, [10, 0, 0], "catmullrom"), (12.4, [18, 0, -4], "catmullrom"),
            (13.8, [18, 0, 4], "catmullrom"), (15.2, [18, 0, -4], "catmullrom"),
            (17.6, [14, 0, 0], "catmullrom"), (23.4, [15, 0, 0], "catmullrom"), (28.0, [14, 0, 0], "catmullrom"),
        ]},
        "neck": {"rotation": [
            (0.0,  [10, 0, 0], "catmullrom"), (8.6, [10, -4, 0], "catmullrom"),
            (10.8, [12, 4, 0], "catmullrom"), (12.4, [23, 4, -3], "catmullrom"),
            (13.8, [23, -4, 3], "catmullrom"), (15.2, [23, 4, -3], "catmullrom"),
            (17.6, [16, 0, 0], "catmullrom"), (20.0, [14, -3, 2], "catmullrom"),
            (23.4, [28, 0, 0], "catmullrom"), (28.0, [28, 0, 0], "catmullrom"),
        ]},
        "head": {"rotation": [
            (0.0,  [28,  0,  0], "catmullrom"),
            (8.4,  [26, -8,  2], "catmullrom"),
            (10.8, [28,  4, -2], "catmullrom"),
            (12.4, [31,  5, -3], "catmullrom"),
            (13.8, [31, -5,  3], "catmullrom"),
            (15.2, [31,  5, -3], "catmullrom"),
            (16.6, [31, -4,  2], "catmullrom"),
            (17.8, [24, -4,  3], "catmullrom"),    # Watches surgical stitching closely
            (20.4, [24,  4, -3], "catmullrom"),
            # FINAL MANGA POSE: serene downward gaze directly over kneeling player!
            (23.4, [30,  0,  0], "catmullrom"),
            (25.8, [28,  0,  1], "catmullrom"),
            (28.0, [30,  0,  0], "catmullrom"),
        ]},
        "hair_crown": {"rotation": [(0, [0, 0, 0], "catmullrom"), (12.4, [2, 0, -2], "catmullrom"), (13.8, [2, 0, 2], "catmullrom"), (23.4, [0, 0, 0], "catmullrom"), (28, [0, 0, 0], "catmullrom")]},
        "hair_lock_front_left":     {"rotation": [(0, [26, 0, -4], "catmullrom"), (12.4, [28, 0, -8], "catmullrom"), (17.6, [24, 0, -5], "catmullrom"), (23.4, [24, 0, -5], "catmullrom"), (28, [24, 0, -5], "catmullrom")]},
        "hair_lock_front_left_mid": {"rotation": [(0, [8, 0, -2], "catmullrom"), (12.8, [12, 0, -6], "catmullrom"), (17.8, [8, 0, -5], "catmullrom"), (23.8, [8, 0, -5], "catmullrom"), (28, [8, 0, -5], "catmullrom")]},
        "hair_lock_front_left_tip": {"rotation": [(0, [4, 0, -2], "catmullrom"), (13.2, [-10, 0, -16], "catmullrom"), (23.8, [-20, 0, -22], "catmullrom"), (28, [-20, 0, -22], "catmullrom")]},
        "hair_lock_front_right":     {"rotation": [(0, [26, 0, 4], "catmullrom"), (13.8, [28, 0, 8], "catmullrom"), (17.6, [24, 0, 5], "catmullrom"), (23.4, [24, 0, 5], "catmullrom"), (28, [24, 0, 5], "catmullrom")]},
        "hair_lock_front_right_mid": {"rotation": [(0, [8, 0, 2], "catmullrom"), (14.2, [12, 0, 6], "catmullrom"), (17.8, [8, 0, 5], "catmullrom"), (23.8, [8, 0, 5], "catmullrom"), (28, [8, 0, 5], "catmullrom")]},
        "hair_lock_front_right_tip": {"rotation": [(0, [4, 0, 2], "catmullrom"), (14.6, [-10, 0, 16], "catmullrom"), (23.8, [-20, 0, 22], "catmullrom"), (28, [-20, 0, 22], "catmullrom")]},
        "robe_skirt_front": {"rotation": [(0, [0, 0, 0], "catmullrom"), (12.4, [-10, 0, 0], "catmullrom"), (15.2, [-10, 0, 0], "catmullrom"), (23.4, [-6, 0, 0], "catmullrom"), (28, [-6, 0, 0], "catmullrom")]},
        "robe_skirt_left":  {"rotation": [(0, [0, 0, 0], "catmullrom"), (12.4, [-3, 0, 0], "catmullrom"), (13.8, [4, 0, 6], "catmullrom"), (23.4, [0, 0, 2], "catmullrom"), (28, [0, 0, 2], "catmullrom")]},
        "robe_skirt_right": {"rotation": [(0, [0, 0, 0], "catmullrom"), (12.4, [4, 0, -6], "catmullrom"), (13.8, [-3, 0, 0], "catmullrom"), (23.4, [0, 0, -2], "catmullrom"), (28, [0, 0, -2], "catmullrom")]},
        "robe_train_back":  {"rotation": [(0, [0, 0, 0], "catmullrom"), (12.4, [8, 4, 0], "catmullrom"), (13.8, [8, -4, 0], "catmullrom"), (23.4, [2, 0, 0], "catmullrom"), (28, [2, 0, 0], "catmullrom")]},

        # LEFT ARM: Exact User Video Curtain Grip (6.2..10.8s) -> 4-Stride Grounded Crawl -> Low Suture -> Final Manga Pose!
        "clavicle_left": {"rotation": [
            (0.0, [0, 0, 4], "catmullrom"), (6.0, [0, 0, 4], "catmullrom"),
            (7.0, [8, -6, 6], "catmullrom"), (8.6, [10, -8, 8], "catmullrom"),
            (9.8, [6, 8, 12], "catmullrom"), (10.8, [4, 16, 16], "catmullrom"),
            (11.6, [0, 0, 4], "catmullrom"), (13.8, [8, -4, 10], "catmullrom"),
            (16.6, [8, -4, 10], "catmullrom"), (17.4, [0, 0, 4], "catmullrom"),
            (18.6, [6, -4, 4], "catmullrom"), (23.4, [0, 0, 4], "catmullrom"), (28.0, [0, 0, 4], "catmullrom"),
        ]},
        "shoulder_left": {"rotation": [
            (0.0,  [48,  0,  14], "catmullrom"),
            (6.0,  [64, -4,  -6], "catmullrom"),
            (6.8,  [101, -10, -4], "catmullrom"),  # Video 00:00-00:02: hand emerges through slit, palm open, thumb UP!
            (7.8,  [103, -10, -4], "catmullrom"),  # Video 00:02-00:03: calm wrist twist in place
            (8.6,  [103, -10, -4], "catmullrom"),  # Video 00:03-00:04: fingers lock calmly around left curtain hem!
            (9.6,  [97,    4,  8], "catmullrom"),  # Video 00:04-00:05: pulling curtain smoothly outward (-X)!
            (10.8, [87,   24, 18], "catmullrom"),  # Video 00:05-00:06: wide open sustained grip!
            (11.6, [76,    0, 18], "catmullrom"),  # Plants flat palm at Y=0!
            (12.8, [68,    0, 18], "catmullrom"),  # Pushes body forward (Stride 1 support)
            (13.8, [96,    8, 16], "catmullrom"),  # Stride 2: lifts left arm forward!
            (14.5, [78,    0, 18], "catmullrom"),  # Stride 2: plants flat palm at Y=0!
            (15.6, [68,    0, 18], "catmullrom"),  # Pushes body forward (Stride 3 support)
            (16.6, [94,    8, 16], "catmullrom"),  # Stride 4: lifts left arm forward!
            (17.3, [76,    0, 18], "catmullrom"),  # Stride 4: plants flat palm close behind player!
            # Delicate low suture (17.8..22.2s — non-crossing left anchor at X≈-6!)
            (18.0, [86,  -8,   6], "catmullrom"),
            (19.8, [88, -10,   5], "catmullrom"),
            (21.8, [86,  -8,   6], "catmullrom"),
            # FINAL MANGA POSE (23.4..28.0s): wide grounded arms framing kneeling player!
            (23.4, [76,   0,  18], "catmullrom"),
            (28.0, [76,   0,  18], "catmullrom"),
        ]},
        "elbow_left": {"rotation": [
            (0.0,  [14, 0, 0], "catmullrom"), (6.0, [28, 0, 0], "catmullrom"),
            (6.8,  [18, 0, 0], "catmullrom"), (8.6, [26, 0, 0], "catmullrom"),
            (9.6,  [26, 0, 0], "catmullrom"), (10.8, [32, 0, 0], "catmullrom"),
            (11.6, [28, 0, 0], "catmullrom"), (12.8, [28, 0, 0], "catmullrom"),
            (13.8, [42, 0, 0], "catmullrom"), (14.5, [26, 0, 0], "catmullrom"),
            (15.6, [28, 0, 0], "catmullrom"), (16.6, [42, 0, 0], "catmullrom"),
            (17.3, [28, 0, 0], "catmullrom"),
            (18.0, [34, 0, 0], "catmullrom"), (19.8, [38, 0, 0], "catmullrom"), (21.8, [34, 0, 0], "catmullrom"),
            (23.4, [28, 0, 0], "catmullrom"), (28.0, [28, 0, 0], "catmullrom"),
        ]},
        "wrist_left": {"rotation": [
            (0.0,  [108.0, -22.0, -94.0], "catmullrom"), (6.0, [0, -40, -10], "catmullrom"),
            (6.8,  [0,  -8,   4], "catmullrom"),   # Video 00:00-00:02: PALM OPEN, THUMB UP!
            (7.4,  [0, -86,  -2], "catmullrom"),   # Video 00:02.5: calm mid-rotation
            (8.0,  [0, -158, -6], "catmullrom"),   # Video 00:03: THUMB DOWN, fingers around hem!
            (8.6,  [0, -162,  6], "catmullrom"),   # Video 00:04: firm gentle pinch
            (10.8, [0, -142,  8], "catmullrom"),   # Holding curtain wide open
            (11.6, [108.0, -22.0, -94.0], "catmullrom"),    # Flat palm planted at Y=0!
            (12.8, [110.0, -22.0, -94.0], "catmullrom"),    # HOLD flat palm bearing weight!
            (13.8, [26, 0, -90], "catmullrom"),    # Stride 2 aerial: smooth palm-led wrist (ZERO twist!)
            (14.5, [108.0, -22.0, -94.0], "catmullrom"),    # Flat palm planted at Y=0!
            (15.6, [110.0, -22.0, -94.0], "catmullrom"),    # HOLD flat palm bearing weight!
            (16.6, [26, 0, -90], "catmullrom"),    # Stride 4 aerial: smooth palm-led wrist!
            (17.3, [108.0, -22.0, -94.0], "catmullrom"),    # Flat palm planted at Y=0!
            (18.0, [10, -24, 14], "catmullrom"), (19.8, [14, -30, 16], "catmullrom"), (21.8, [10, -24, 14], "catmullrom"),
            (23.4, [108.0, -22.0, -94.0], "catmullrom"), (28.0, [108.0, -22.0, -94.0], "catmullrom"),
        ]},

        # RIGHT ARM: Planted during curtain -> Strides 1 & 3 -> Delicate Surgical Stitching -> Final Manga Pose!
        "clavicle_right": {"rotation": [
            (0.0, [0, 0, -4], "catmullrom"), (11.6, [0, 0, -4], "catmullrom"),
            (12.4, [8, 4, -10], "catmullrom"), (13.8, [-2, -2, -4], "catmullrom"),
            (15.2, [8, 4, -10], "catmullrom"), (16.6, [-2, -2, -4], "catmullrom"),
            (17.4, [0, 0, -4], "catmullrom"), (18.8, [8, 4, -6], "catmullrom"),
            (20.0, [4, -6, -10], "catmullrom"), (21.2, [8, 4, -6], "catmullrom"),
            (23.4, [0, 0, -4], "catmullrom"), (28.0, [0, 0, -4], "catmullrom"),
        ]},
        "shoulder_right": {"rotation": [
            (0.0,  [48,  0, -14], "catmullrom"),
            (10.8, [49,  0, -14], "catmullrom"),   # Planted firmly on floor while left hand opens curtain!
            (11.6, [76,  0, -18], "catmullrom"),
            (12.4, [96, -8, -16], "catmullrom"),   # Stride 1: lifts right arm forward!
            (13.1, [78,  0, -18], "catmullrom"),   # Stride 1: plants flat palm at Y=0!
            (14.3, [68,  0, -18], "catmullrom"),   # Pushes body forward (Stride 2 support)
            (15.2, [96, -8, -16], "catmullrom"),   # Stride 3: lifts right arm forward!
            (15.9, [78,  0, -18], "catmullrom"),   # Stride 3: plants flat palm at Y=0!
            (17.2, [76,  0, -18], "catmullrom"),   # Grounded close behind player
            # Delicate 4-stitch meticulous surgical passes right behind player!
            (18.0, [82,  8,  -4], "catmullrom"),
            (18.8, [88, 10,  -2], "catmullrom"),   # Stitch 1 pierce
            (19.8, [76, -10, -12], "catmullrom"),  # Stitch 1 draw thread taut gently
            (20.8, [88, 10,  -2], "catmullrom"),   # Stitch 2 pierce
            (21.8, [76, -12, -12], "catmullrom"),  # Stitch 2 draw taut
            # FINAL MANGA POSE (23.4..28.0s): wide grounded arms framing kneeling player!
            (23.4, [76,  0, -18], "catmullrom"),
            (28.0, [76,  0, -18], "catmullrom"),
        ]},
        "elbow_right": {"rotation": [
            (0.0,  [14, 0, 0], "catmullrom"), (10.8, [14, 0, 0], "catmullrom"),
            (11.6, [28, 0, 0], "catmullrom"), (12.4, [42, 0, 0], "catmullrom"),
            (13.1, [26, 0, 0], "catmullrom"), (14.3, [28, 0, 0], "catmullrom"),
            (15.2, [42, 0, 0], "catmullrom"), (15.9, [26, 0, 0], "catmullrom"),
            (17.2, [28, 0, 0], "catmullrom"),
            (18.0, [32, 0, 0], "catmullrom"), (18.8, [40, 0, 0], "catmullrom"),
            (19.8, [28, 0, 0], "catmullrom"), (20.8, [40, 0, 0], "catmullrom"), (21.8, [28, 0, 0], "catmullrom"),
            (23.4, [28, 0, 0], "catmullrom"), (28.0, [28, 0, 0], "catmullrom"),
        ]},
        "wrist_right": {"rotation": [
            (0.0,  [108.0, 22.0, 94.0], "catmullrom"), (10.8, [108.0, 22.0, 94.0], "catmullrom"),
            (11.6, [108.0, 22.0, 94.0], "catmullrom"), (12.4, [26, 0, 90], "catmullrom"),
            (13.1, [108.0, 22.0, 94.0], "catmullrom"), (14.3, [110.0, 22.0, 94.0], "catmullrom"),
            (15.2, [26, 0, 90], "catmullrom"), (15.9, [108.0, 22.0, 94.0], "catmullrom"),
            (17.2, [108.0, 22.0, 94.0], "catmullrom"),
            (18.0, [10, 20, -10], "catmullrom"), (18.8, [18, -20, -14], "catmullrom"),
            (19.8, [-8, 34,  14], "catmullrom"), (20.8, [18, -20, -14], "catmullrom"), (21.8, [-8, 34, 14], "catmullrom"),
            (23.4, [108.0, 22.0, 94.0], "catmullrom"), (28.0, [108.0, 22.0, 94.0], "catmullrom"),
        ]},
    }

    # FK-locked curtain pull for LEFT hand (t=8.6..10.8s)!
    pull_times = [8.6, 9.1, 9.6, 10.2, 10.8]
    left_hem_base_x = -3.5
    curt_left_pts = [(0.0, [0, 0, 0], "linear"), (8.4, [0, 0, 0], "catmullrom")]
    curt_right_pts = [(0.0, [0, 0, 0], "linear"), (8.8, [0, 0, 0], "catmullrom")]
    for pt in pull_times:
        p_hand = b.world_pos_of("hand_left", ent_tr, pt)
        dx = min(0.0, p_hand[0] - left_hem_base_x)
        dz = max(0.0, (p_hand[2] - (-52.5)) * 0.25)
        curt_left_pts.append((pt, [round(dx, 2), 0.0, round(dz, 2)], "catmullrom"))
        curt_right_pts.append((pt, [round(abs(dx) * 0.92, 2), 0.0, round(dz, 2)], "catmullrom"))
    last_dx = curt_left_pts[-1][1][0]
    curt_left_pts.extend([(11.8, [round(min(last_dx - 14.0, -58.0), 2), 0, 8], "catmullrom"), (28.0, [round(min(last_dx - 16.0, -60.0), 2), 0, 8], "catmullrom")])
    curt_right_pts.extend([(11.8, [round(max(abs(last_dx) + 14.0, 58.0), 2), 0, 8], "catmullrom"), (28.0, [round(max(abs(last_dx) + 16.0, 60.0), 2), 0, 8], "catmullrom")])
    ent_tr["curtain_left_panel"] = {"position": curt_left_pts}
    ent_tr["curtain_right_panel"] = {"position": curt_right_pts}
    ent_tr["curtain_left_fold"] = {"rotation": [
        (0.0, [0, 0, 0], "linear"), (7.8, [0, 0, 0], "catmullrom"),
        (8.3, [0, -32, 0], "catmullrom"), (8.6, [0, -40, 0], "catmullrom"),
        (10.8, [0, -36, 0], "catmullrom"), (11.6, [0, -4, 0], "catmullrom"),
    ]}

    if ENTRANCE_SUTURE_ENABLED:
        ent_tr["suture_thread_rig"] = {"scale": [
            (0.0, [0, 0, 0], "linear"), (17.2, [0, 0, 0], "linear"),
            (17.6, [1, 1, 1], "catmullrom"), (22.0, [1, 1, 1], "catmullrom"), (22.6, [0, 0, 0], "catmullrom"),
        ]}
        ent_tr["suture_stitch_1"] = {"scale": [(0.0, [0, 0, 0], "linear"), (18.2, [0, 0, 0], "linear"), (18.7, [1, 1, 1], "catmullrom"), (22.5, [1, 1, 1], "linear")]}
        ent_tr["suture_stitch_2"] = {"scale": [(0.0, [0, 0, 0], "linear"), (19.2, [0, 0, 0], "linear"), (19.7, [1, 1, 1], "catmullrom"), (22.5, [1, 1, 1], "linear")]}
        ent_tr["suture_stitch_3"] = {"scale": [(0.0, [0, 0, 0], "linear"), (20.2, [0, 0, 0], "linear"), (20.7, [1, 1, 1], "catmullrom"), (22.5, [1, 1, 1], "linear")]}
        ent_tr["suture_stitch_4"] = {"scale": [(0.0, [0, 0, 0], "linear"), (21.2, [0, 0, 0], "linear"), (21.7, [1, 1, 1], "catmullrom"), (22.5, [1, 1, 1], "linear")]}
        ent_tr["suture_thread_needle"] = {"position": [
            (17.6, [-4, 1, 0], "catmullrom"), (18.6, [-6, 0, -1], "catmullrom"),
            (19.6, [ 4, 4, 1], "catmullrom"), (20.6, [-2, 0, -1], "catmullrom"), (21.6, [ 6, 4, 1], "catmullrom"),
        ]}
    else:
        # Entrance suture temporarily removed: settle smoothly from crawl (17.4s) straight into
        # the faithful anime/manga grounded pose behind the centered player (18.6..28.0s).
        ent_tr["pelvis"] = {"position": [
            (0.0,  [ 0.0, 0.0,   14.0], "catmullrom"),
            (6.0,  [ 0.0, 0.0,   14.0], "catmullrom"),
            (8.6,  [ 0.0, 0.0,   12.5], "catmullrom"),
            (10.8, [ 0.0, 0.0,    7.5], "catmullrom"),
            (12.2, [-2.2, 0.5,  -16.0], "catmullrom"),
            (13.6, [ 2.2, 0.5,  -46.0], "catmullrom"),
            (15.0, [-2.2, 0.5,  -76.0], "catmullrom"),
            (16.4, [ 2.0, 0.4,  -98.0], "catmullrom"),
            (17.4, [ 0.0, 0.0, -106.0], "catmullrom"),
            (19.2, [ 0.0, 0.0, -108.0], "catmullrom"),
            (28.0, [ 0.0, 0.0, -108.0], "catmullrom"),
        ]}
        ent_tr["torso_lower"] = {"rotation": [
            (0.0,  [-38.0,  0,  0], "catmullrom"), (6.0,  [-38.0,  0,  0], "catmullrom"),
            (8.6,  [-38.0,  0,  0], "catmullrom"), (9.8,  [-38.0,  6,  2], "catmullrom"),
            (10.8, [-39.0, 10,  3], "catmullrom"), (11.6, [-51.5,  0,  0], "catmullrom"),
            (12.4, [-52.5, -6,  4], "catmullrom"), (13.8, [-52.5,  6, -4], "catmullrom"),
            (15.2, [-52.5, -6,  4], "catmullrom"), (16.6, [-52.5,  5, -3], "catmullrom"),
            (18.4, [-51.5,  0,  0], "catmullrom"), (22.0, [-50.5,  0,  0], "catmullrom"),
            (25.2, [-51.5,  0,  0], "catmullrom"), (28.0, [-51.5,  0,  0], "catmullrom"),
        ]}
        ent_tr["torso_upper"] = {"rotation": [
            (0.0,  [-18.0,  0,  0], "catmullrom"), (6.0,  [-18.0,  0,  0], "catmullrom"),
            (8.6,  [-18.0,  0,  0], "catmullrom"), (9.8,  [-18.0,  5,  2], "catmullrom"),
            (10.8, [-19.0,  9,  3], "catmullrom"), (11.6, [-22.0,  0,  0], "catmullrom"),
            (12.4, [-22.5, -5,  3], "catmullrom"), (13.8, [-22.5,  5, -3], "catmullrom"),
            (15.2, [-22.5, -5,  3], "catmullrom"), (16.6, [-22.5,  4, -2], "catmullrom"),
            (18.4, [-22.0,  0,  0], "catmullrom"), (22.0, [-21.0,  0,  0], "catmullrom"),
            (25.2, [-22.0,  0,  0], "catmullrom"), (28.0, [-22.0,  0,  0], "catmullrom"),
        ]}
        ent_tr["neck"] = {"rotation": [
            (0.0,  [10, 0, 0], "catmullrom"), (8.6, [10, -4, 0], "catmullrom"),
            (10.8, [12, 4, 0], "catmullrom"), (12.4, [23, 4, -3], "catmullrom"),
            (13.8, [23, -4, 3], "catmullrom"), (15.2, [23, 4, -3], "catmullrom"),
            (18.4, [28, 0, 0], "catmullrom"), (28.0, [28, 0, 0], "catmullrom"),
        ]}
        ent_tr["head"] = {"rotation": [
            (0.0,  [28,  0,  0], "catmullrom"), (8.4,  [26, -8,  2], "catmullrom"),
            (10.8, [28,  4, -2], "catmullrom"), (12.4, [31,  5, -3], "catmullrom"),
            (13.8, [31, -5,  3], "catmullrom"), (15.2, [31,  5, -3], "catmullrom"),
            (16.6, [31, -4,  2], "catmullrom"), (18.4, [30,  0,  0], "catmullrom"),
            (22.0, [28,  0,  1], "catmullrom"), (25.2, [30,  0, -1], "catmullrom"),
            (28.0, [30,  0,  0], "catmullrom"),
        ]}
        ent_tr["clavicle_left"] = {"rotation": [
            (0.0, [0, 0, 4], "catmullrom"), (6.0, [0, 0, 4], "catmullrom"),
            (7.0, [8, -6, 6], "catmullrom"), (8.6, [10, -8, 8], "catmullrom"),
            (9.8, [6, 8, 12], "catmullrom"), (10.8, [4, 16, 16], "catmullrom"),
            (11.6, [0, 0, 4], "catmullrom"), (13.8, [8, -4, 10], "catmullrom"),
            (16.6, [8, -4, 10], "catmullrom"), (17.4, [0, 0, 4], "catmullrom"),
            (28.0, [0, 0, 4], "catmullrom"),
        ]}
        ent_tr["shoulder_left"] = {"rotation": [
            (0.0,  [48,  0,  14], "catmullrom"), (6.0,  [64, -4,  -6], "catmullrom"),
            (6.8,  [101, -10, -4], "catmullrom"), (7.8,  [103, -10, -4], "catmullrom"),
            (8.6,  [103, -10, -4], "catmullrom"), (9.6,  [97,    4,  8], "catmullrom"),
            (10.8, [87,   24, 18], "catmullrom"), (11.6, [76,    0, 18], "catmullrom"),
            (12.8, [68,    0, 18], "catmullrom"), (13.8, [96,    8, 16], "catmullrom"),
            (14.5, [78,    0, 18], "catmullrom"), (15.6, [68,    0, 18], "catmullrom"),
            (16.6, [94,    8, 16], "catmullrom"), (17.3, [76,    0, 18], "catmullrom"),
            (28.0, [76,    0, 18], "catmullrom"),
        ]}
        ent_tr["elbow_left"] = {"rotation": [
            (0.0,  [14, 0, 0], "catmullrom"), (6.0, [28, 0, 0], "catmullrom"),
            (6.8,  [18, 0, 0], "catmullrom"), (8.6, [26, 0, 0], "catmullrom"),
            (9.6,  [26, 0, 0], "catmullrom"), (10.8, [32, 0, 0], "catmullrom"),
            (11.6, [28, 0, 0], "catmullrom"), (12.8, [28, 0, 0], "catmullrom"),
            (13.8, [42, 0, 0], "catmullrom"), (14.5, [26, 0, 0], "catmullrom"),
            (15.6, [28, 0, 0], "catmullrom"), (16.6, [42, 0, 0], "catmullrom"),
            (17.3, [28, 0, 0], "catmullrom"), (28.0, [28, 0, 0], "catmullrom"),
        ]}
        ent_tr["wrist_left"] = {"rotation": [
            (0.0,  [108.0, -22.0, -94.0], "catmullrom"), (6.0, [0, -40, -10], "catmullrom"),
            (6.8,  [0,  -8,   4], "catmullrom"), (7.4,  [0, -86,  -2], "catmullrom"),
            (8.0,  [0, -158, -6], "catmullrom"), (8.6,  [0, -162,  6], "catmullrom"),
            (10.8, [0, -142,  8], "catmullrom"), (11.6, [108.0, -22.0, -94.0], "catmullrom"),
            (12.8, [110.0, -22.0, -94.0], "catmullrom"), (13.8, [26, 0, -90], "catmullrom"),
            (14.5, [108.0, -22.0, -94.0], "catmullrom"), (15.6, [110.0, -22.0, -94.0], "catmullrom"),
            (16.6, [26, 0, -90], "catmullrom"), (17.3, [108.0, -22.0, -94.0], "catmullrom"),
            (28.0, [108.0, -22.0, -94.0], "catmullrom"),
        ]}
        ent_tr["clavicle_right"] = {"rotation": [
            (0.0, [0, 0, -4], "catmullrom"), (11.6, [0, 0, -4], "catmullrom"),
            (12.4, [8, 4, -10], "catmullrom"), (13.8, [-2, -2, -4], "catmullrom"),
            (15.2, [8, 4, -10], "catmullrom"), (16.6, [-2, -2, -4], "catmullrom"),
            (17.4, [0, 0, -4], "catmullrom"), (28.0, [0, 0, -4], "catmullrom"),
        ]}
        ent_tr["shoulder_right"] = {"rotation": [
            (0.0,  [48,  0, -14], "catmullrom"), (10.8, [49,  0, -14], "catmullrom"),
            (11.6, [76,  0, -18], "catmullrom"), (12.4, [96, -8, -16], "catmullrom"),
            (13.1, [78,  0, -18], "catmullrom"), (14.3, [68,  0, -18], "catmullrom"),
            (15.2, [96, -8, -16], "catmullrom"), (15.9, [78,  0, -18], "catmullrom"),
            (17.2, [76,  0, -18], "catmullrom"), (28.0, [76,  0, -18], "catmullrom"),
        ]}
        ent_tr["elbow_right"] = {"rotation": [
            (0.0,  [14, 0, 0], "catmullrom"), (10.8, [14, 0, 0], "catmullrom"),
            (11.6, [28, 0, 0], "catmullrom"), (12.4, [42, 0, 0], "catmullrom"),
            (13.1, [26, 0, 0], "catmullrom"), (14.3, [28, 0, 0], "catmullrom"),
            (15.2, [42, 0, 0], "catmullrom"), (15.9, [26, 0, 0], "catmullrom"),
            (17.2, [28, 0, 0], "catmullrom"), (28.0, [28, 0, 0], "catmullrom"),
        ]}
        ent_tr["wrist_right"] = {"rotation": [
            (0.0,  [108.0, 22.0, 94.0], "catmullrom"), (10.8, [108.0, 22.0, 94.0], "catmullrom"),
            (11.6, [108.0, 22.0, 94.0], "catmullrom"), (12.4, [26, 0, 90], "catmullrom"),
            (13.1, [108.0, 22.0, 94.0], "catmullrom"), (14.3, [110.0, 22.0, 94.0], "catmullrom"),
            (15.2, [26, 0, 90], "catmullrom"), (15.9, [108.0, 22.0, 94.0], "catmullrom"),
            (17.2, [108.0, 22.0, 94.0], "catmullrom"), (28.0, [108.0, 22.0, 94.0], "catmullrom"),
        ]}
        ent_tr["suture_thread_rig"] = hide_track(28.0)

    ent_tr.update(make_finger_tracks("left", [
        (0.0,   4,  6,  8, 10,  4),
        (6.0,   4,  6,  8, 10,  4),
        (6.8,  -4, -4, -4, -2, -4),   # Palm open, thumb UP!
        (8.0,   4,  6,  8, 10,  6),   # Rotated around hem
        (8.2,  52, 22, 12,  8, 46),   # Staggered gentle closure!
        (8.35, 62, 58, 28, 14, 52),
        (8.5,  64, 64, 62, 34, 54),
        (8.65, 66, 66, 66, 66, 56),   # Calm firm grip!
        (10.8, 66, 66, 66, 66, 56),
        (11.6,  2,  4,  6,  8,  2),
        (12.2,  0,  2,  4,  6,  2),   # Flat on floor!
        (14.3, 26, 30, 34, 38, 14),   # Aerial crawl
        (15.2,  0,  2,  4,  6,  2),   # Flat on floor!
        *([(17.8, 52, 18, 22, 26, 50), (21.6, 54, 18, 22, 26, 52)] if ENTRANCE_SUTURE_ENABLED else [(17.3, 2, 4, 6, 8, 2)]),
        (23.4,  2,  4,  6,  8,  2),   # Final manga pose flat splayed on floor!
        (28.0,  2,  4,  6,  8,  2),
    ]))
    ent_tr.update(make_finger_tracks("right", [
        (0.0,   2,  4,  6,  8,  2),
        (10.8,  2,  4,  6,  8,  2),
        (12.8, 26, 30, 34, 38, 14),   # Aerial crawl
        (13.6,  0,  2,  4,  6,  2),   # Flat on floor!
        (15.8, 26, 30, 34, 38, 14),
        (16.6,  0,  2,  4,  6,  2),
        *([(17.6, 58, 16, 20, 24, 56), (18.6, 64, 18, 22, 26, 60), (19.6, 54, 14, 18, 22, 52), (20.6, 64, 18, 22, 26, 60), (21.6, 54, 14, 18, 22, 52)] if ENTRANCE_SUTURE_ENABLED else [(17.2, 2, 4, 6, 8, 2)]),
        (23.4,  2,  4,  6,  8,  2),   # Final manga pose flat splayed on floor!
        (28.0,  2,  4,  6,  8,  2),
    ]))
    b.add_animation("animation.benihime.entrance_560t", 28.0, "once", ent_tr)

    # -------------------------------------------------------------------------
    # 4) animation.benihime.skill_dissection (1.5s — SLOT 1: Diagonal Surgical Slash!)
    # -------------------------------------------------------------------------
    dissect_tr = {
        "curtain_stage": hide_track(1.5),
        "suture_thread_rig": hide_track(1.5),
        "pelvis": {"position": [(0, [0, 0, 0], "catmullrom"), (0.4, [0, 1.5, 2], "catmullrom"), (0.85, [0, 0.5, -4], "catmullrom"), (1.5, [0, 0, 0], "catmullrom")]},
        "torso_lower": {"rotation": [(0, [-44, 0, 0], "catmullrom"), (0.4, [-22, -16, -6], "catmullrom"), (0.85, [-34, 18, 8], "catmullrom"), (1.5, [-44, 0, 0], "catmullrom")]},
        "torso_upper": {"rotation": [(0, [-19, 0, 0], "catmullrom"), (0.4, [-8, -18, -6], "catmullrom"), (0.85, [-14, 22, 8], "catmullrom"), (1.5, [-19, 0, 0], "catmullrom")]},
        "hair_back_flow": {"rotation": [(0, [14, 0, 0], "catmullrom"), (0.5, [22, -8, -4], "catmullrom"), (1.0, [16, 10, 6], "catmullrom"), (1.5, [14, 0, 0], "catmullrom")]},
        "neck": {"rotation": [(0, [16, 0, 0], "catmullrom"), (0.4, [6, 12, 4], "catmullrom"), (0.85, [10, -14, -4], "catmullrom"), (1.5, [16, 0, 0], "catmullrom")]},
        "head": {"rotation": [(0, [24, 0, 0], "catmullrom"), (0.4, [10, 14, 5], "catmullrom"), (0.85, [14, -14, -6], "catmullrom"), (1.5, [24, 0, 0], "catmullrom")]},
        "hair_lock_front_left":     {"rotation": [(0, [22, 0, 4], "catmullrom"), (0.5, [12, 0, -10], "catmullrom"), (1.0, [24, 0, -4], "catmullrom"), (1.5, [22, 0, 4], "catmullrom")]},
        "hair_lock_front_left_mid": {"rotation": [(0, [6, 0, 2], "catmullrom"), (0.6, [2, 0, -8], "catmullrom"), (1.5, [6, 0, 2], "catmullrom")]},
        "hair_lock_front_left_tip": {"rotation": [(0, [-18, 0, 10], "catmullrom"), (0.7, [-8, 0, -10], "catmullrom"), (1.5, [-18, 0, 10], "catmullrom")]},
        "hair_lock_front_right":     {"rotation": [(0, [22, 0, -4], "catmullrom"), (0.5, [12, 0, 10], "catmullrom"), (1.0, [24, 0, 4], "catmullrom"), (1.5, [22, 0, -4], "catmullrom")]},
        "hair_lock_front_right_mid": {"rotation": [(0, [6, 0, -2], "catmullrom"), (0.6, [2, 0, 8], "catmullrom"), (1.5, [6, 0, -2], "catmullrom")]},
        "hair_lock_front_right_tip": {"rotation": [(0, [-18, 0, -10], "catmullrom"), (0.7, [-8, 0, 10], "catmullrom"), (1.5, [-18, 0, -10], "catmullrom")]},
        # RIGHT ARM: winds up high right -> slashes diagonally down-left across the target like a scalpel!
        "clavicle_right": {"rotation": [(0, [0, 0, -2], "catmullrom"), (0.4, [16, -14, -16], "catmullrom"), (0.85, [8, 16, -4], "catmullrom"), (1.5, [0, 0, -2], "catmullrom")]},
        "shoulder_right": {"rotation": [(0, [56, 0, -10], "catmullrom"), (0.4, [132, -28, -32], "catmullrom"), (0.85, [92, 34, 18], "catmullrom"), (1.5, [56, 0, -10], "catmullrom")]},
        "elbow_right":    {"rotation": [(0, [11, 0, 0], "catmullrom"), (0.4, [48, 0, 0], "catmullrom"), (0.85, [18, 0, 0], "catmullrom"), (1.5, [11, 0, 0], "catmullrom")]},
        "wrist_right":    {"rotation": [(0, [88, 0, 90], "catmullrom"), (0.4, [12, -10, -18], "catmullrom"), (0.85, [-16, 44, 16], "catmullrom"), (1.5, [88, 0, 90], "catmullrom")]},
        # LEFT ARM: anchors firmly on ground/flank countering the diagonal slash!
        "clavicle_left": {"rotation": [(0, [0, 0, 2], "catmullrom"), (0.4, [4, 6, 4], "catmullrom"), (0.85, [-4, -6, 2], "catmullrom"), (1.5, [0, 0, 2], "catmullrom")]},
        "shoulder_left": {"rotation": [(0, [53, 0, 10], "catmullrom"), (0.4, [60, 8, 12], "catmullrom"), (0.85, [48, -6, 10], "catmullrom"), (1.5, [53, 0, 10], "catmullrom")]},
        "elbow_left":    {"rotation": [(0, [11, 0, 0], "catmullrom"), (0.4, [16, 0, 0], "catmullrom"), (0.85, [14, 0, 0], "catmullrom"), (1.5, [11, 0, 0], "catmullrom")]},
        "wrist_left":    {"rotation": [(0, [88, 0, -90], "catmullrom"), (0.4, [84, 0, -90], "catmullrom"), (0.85, [88, 0, -90], "catmullrom"), (1.5, [88, 0, -90], "catmullrom")]},
    }
    dissect_tr.update(make_finger_tracks("right", [
        (0.0,  2,  4,  6,  8,  2),
        (0.4,  0,  0, 14, 22, 18),   # Index + middle extended straight like a scalpel blade!
        (0.85, -4, -4, 18, 26, 20),
        (1.5,  2,  4,  6,  8,  2),
    ]))
    dissect_tr.update(make_finger_tracks("left", [
        (0.0,  2,  4,  6,  8,  2),
        (0.85, 8, 10, 12, 14,  8),
        (1.5,  2,  4,  6,  8,  2),
    ]))
    b.add_animation("animation.benihime.skill_dissection", 1.5, "once", dissect_tr)

    # -------------------------------------------------------------------------
    # 5) animation.benihime.skill_suture_heal (2.0s — SLOT 2: Low Meticulous Healing Suture!)
    # -------------------------------------------------------------------------
    sut_tr = {
        "curtain_stage": hide_track(2.0),
        "suture_thread_rig": {"scale": [(0.0, [0, 0, 0], "linear"), (0.2, [1, 1, 1], "catmullrom"), (1.7, [1, 1, 1], "catmullrom"), (2.0, [0, 0, 0], "catmullrom")]},
        "suture_stitch_1": {"scale": [(0.0, [0, 0, 0], "linear"), (0.4, [0, 0, 0], "linear"), (0.65, [1, 1, 1], "catmullrom"), (1.9, [1, 1, 1], "linear")]},
        "suture_stitch_2": {"scale": [(0.0, [0, 0, 0], "linear"), (0.75, [0, 0, 0], "linear"), (1.0, [1, 1, 1], "catmullrom"), (1.9, [1, 1, 1], "linear")]},
        "suture_stitch_3": {"scale": [(0.0, [0, 0, 0], "linear"), (1.1, [0, 0, 0], "linear"), (1.35, [1, 1, 1], "catmullrom"), (1.9, [1, 1, 1], "linear")]},
        "suture_stitch_4": {"scale": [(0.0, [0, 0, 0], "linear"), (1.4, [0, 0, 0], "linear"), (1.65, [1, 1, 1], "catmullrom"), (1.9, [1, 1, 1], "linear")]},
        "suture_thread_needle": {"position": [(0.2, [-5, 1, 0], "catmullrom"), (0.65, [-4, 0, -1], "catmullrom"), (1.0, [5, 4, 1], "catmullrom"), (1.35, [-1, 0, -1], "catmullrom"), (1.65, [6, 4, 1], "catmullrom")]},
        "pelvis": {"position": [(0, [0, 0, 0], "catmullrom"), (0.7, [0, 0.3, -2], "catmullrom"), (1.4, [0, 0.3, -2], "catmullrom"), (2.0, [0, 0, 0], "catmullrom")]},
        "torso_lower": {"rotation": [(0, [-44, 0, 0], "catmullrom"), (0.65, [-42, 3, 1], "catmullrom"), (1.35, [-42, -3, -1], "catmullrom"), (2.0, [-44, 0, 0], "catmullrom")]},
        "torso_upper": {"rotation": [(0, [-19, 0, 0], "catmullrom"), (0.65, [-18, 4, 1], "catmullrom"), (1.35, [-18, -4, -1], "catmullrom"), (2.0, [-19, 0, 0], "catmullrom")]},
        "hair_back_flow": {"rotation": [(0, [14, 0, 0], "catmullrom"), (1.0, [16, 0, 2], "catmullrom"), (2.0, [14, 0, 0], "catmullrom")]},
        "neck": {"rotation": [(0, [16, 0, 0], "catmullrom"), (0.7, [12, -3, 2], "catmullrom"), (1.4, [12, 3, -2], "catmullrom"), (2.0, [16, 0, 0], "catmullrom")]},
        "head": {"rotation": [(0, [24, 0, 0], "catmullrom"), (0.7, [18, -5, 4], "catmullrom"), (1.4, [18, 5, -4], "catmullrom"), (2.0, [24, 0, 0], "catmullrom")]},
        "hair_lock_front_left":     {"rotation": [(0, [22, 0, 4], "catmullrom"), (0.8, [20, 0, 6], "catmullrom"), (1.5, [21, 0, 2], "catmullrom"), (2.0, [22, 0, 4], "catmullrom")]},
        "hair_lock_front_left_mid": {"rotation": [(0, [6, 0, 2], "catmullrom"), (1.0, [9, 0, 4], "catmullrom"), (2.0, [6, 0, 2], "catmullrom")]},
        "hair_lock_front_left_tip": {"rotation": [(0, [-18, 0, 10], "catmullrom"), (1.1, [-14, 0, 12], "catmullrom"), (2.0, [-18, 0, 10], "catmullrom")]},
        "hair_lock_front_right":     {"rotation": [(0, [22, 0, -4], "catmullrom"), (0.8, [21, 0, -2], "catmullrom"), (1.5, [20, 0, -6], "catmullrom"), (2.0, [22, 0, -4], "catmullrom")]},
        "hair_lock_front_right_mid": {"rotation": [(0, [6, 0, -2], "catmullrom"), (1.0, [9, 0, -4], "catmullrom"), (2.0, [6, 0, -2], "catmullrom")]},
        "hair_lock_front_right_tip": {"rotation": [(0, [-18, 0, -10], "catmullrom"), (1.1, [-14, 0, -12], "catmullrom"), (2.0, [-18, 0, -10], "catmullrom")]},
        "clavicle_right": {"rotation": [(0, [0, 0, -2], "catmullrom"), (0.65, [8, 4, -6], "catmullrom"), (1.0, [4, -6, -10], "catmullrom"), (1.35, [8, 4, -6], "catmullrom"), (2.0, [0, 0, -2], "catmullrom")]},
        "clavicle_left":  {"rotation": [(0, [0, 0, 2], "catmullrom"), (0.65, [6, -4, 4], "catmullrom"), (1.35, [7, -6, 5], "catmullrom"), (2.0, [0, 0, 2], "catmullrom")]},
        "shoulder_right": {"rotation": [(0, [53, 0, -10], "catmullrom"), (0.3, [78, 8, -4], "catmullrom"), (0.65, [84, 10, -2], "catmullrom"), (1.0, [72, -10, -12], "catmullrom"), (1.35, [84, 10, -2], "catmullrom"), (1.65, [72, -12, -12], "catmullrom"), (2.0, [53, 0, -10], "catmullrom")]},
        "elbow_right":    {"rotation": [(0, [11, 0, 0], "catmullrom"), (0.3, [32, 0, 0], "catmullrom"), (0.65, [40, 0, 0], "catmullrom"), (1.0, [28, 0, 0], "catmullrom"), (1.35, [40, 0, 0], "catmullrom"), (1.65, [28, 0, 0], "catmullrom"), (2.0, [11, 0, 0], "catmullrom")]},
        "wrist_right":    {"rotation": [(0, [88, 0, 90], "catmullrom"), (0.3, [10, 20, -10], "catmullrom"), (0.65, [18, -20, -14], "catmullrom"), (1.0, [-8, 34, 14], "catmullrom"), (1.35, [18, -20, -14], "catmullrom"), (1.65, [-8, 34, 14], "catmullrom"), (2.0, [88, 0, 90], "catmullrom")]},
        "shoulder_left":  {"rotation": [(0, [53, 0, 10], "catmullrom"), (0.3, [82, -8, 6], "catmullrom"), (1.0, [84, -10, 5], "catmullrom"), (1.65, [82, -8, 6], "catmullrom"), (2.0, [53, 0, 10], "catmullrom")]},
        "elbow_left":     {"rotation": [(0, [11, 0, 0], "catmullrom"), (0.3, [34, 0, 0], "catmullrom"), (1.0, [38, 0, 0], "catmullrom"), (1.65, [34, 0, 0], "catmullrom"), (2.0, [11, 0, 0], "catmullrom")]},
        "wrist_left":     {"rotation": [(0, [88, 0, -90], "catmullrom"), (0.3, [10, -24, 14], "catmullrom"), (1.0, [14, -30, 16], "catmullrom"), (1.65, [10, -24, 14], "catmullrom"), (2.0, [88, 0, -90], "catmullrom")]},
    }
    sut_tr.update(make_finger_tracks("right", [
        (0.0,  2,  4,  6,  8,  2), (0.3, 58, 16, 20, 24, 56), (0.65, 64, 18, 22, 26, 60),
        (1.0, 54, 14, 18, 22, 52), (1.35, 64, 18, 22, 26, 60), (1.65, 54, 14, 18, 22, 52), (2.0, 2, 4, 6, 8, 2),
    ]))
    sut_tr.update(make_finger_tracks("left", [
        (0.0,  2,  4,  6,  8,  2), (0.3, 52, 18, 22, 26, 50), (1.0, 56, 20, 24, 28, 54), (1.65, 52, 18, 22, 26, 50), (2.0, 2, 4, 6, 8, 2),
    ]))
    b.add_animation("animation.benihime.skill_suture_heal", 2.0, "once", sut_tr)

    # -------------------------------------------------------------------------
    # 6) animation.benihime.skill_open_path (1.2s — SLOT 3: Imperial Two-Arm Space Parting!)
    # -------------------------------------------------------------------------
    path_tr = {
        "curtain_stage": hide_track(1.2),
        "suture_thread_rig": hide_track(1.2),
        "pelvis": {"position": [(0, [0, 0, 0], "catmullrom"), (0.4, [0, 1.5, 2], "catmullrom"), (0.75, [0, 2.0, 3], "catmullrom"), (1.2, [0, 0, 0], "catmullrom")]},
        "torso_lower": {"rotation": [(0, [-44, 0, 0], "catmullrom"), (0.35, [-20, 0, 0], "catmullrom"), (0.7, [-8, 0, 0], "catmullrom"), (1.2, [-44, 0, 0], "catmullrom")]},
        "torso_upper": {"rotation": [(0, [-19, 0, 0], "catmullrom"), (0.35, [-6, 0, 0], "catmullrom"), (0.7, [4, 0, 0], "catmullrom"), (1.2, [-19, 0, 0], "catmullrom")]},
        "hair_back_flow": {"rotation": [(0, [14, 0, 0], "catmullrom"), (0.7, [24, 0, 0], "catmullrom"), (1.2, [14, 0, 0], "catmullrom")]},
        "neck": {"rotation": [(0, [16, 0, 0], "catmullrom"), (0.4, [4, 0, 0], "catmullrom"), (0.75, [-4, 0, 0], "catmullrom"), (1.2, [16, 0, 0], "catmullrom")]},
        "head": {"rotation": [(0, [24, 0, 0], "catmullrom"), (0.4, [6, 0, 0], "catmullrom"), (0.75, [-4, 0, 0], "catmullrom"), (1.2, [24, 0, 0], "catmullrom")]},
        "hair_lock_front_left":     {"rotation": [(0, [22, 0, -4], "catmullrom"), (0.6, [6, 0, -14], "catmullrom"), (1.2, [22, 0, -4], "catmullrom")]},
        "hair_lock_front_left_mid": {"rotation": [(0, [6, 0, -2], "catmullrom"), (0.7, [-2, 0, -10], "catmullrom"), (1.2, [6, 0, -2], "catmullrom")]},
        "hair_lock_front_left_tip": {"rotation": [(0, [-18, 0, -10], "catmullrom"), (0.8, [-6, 0, -14], "catmullrom"), (1.2, [-18, 0, -10], "catmullrom")]},
        "hair_lock_front_right":     {"rotation": [(0, [22, 0, 4], "catmullrom"), (0.6, [6, 0, 14], "catmullrom"), (1.2, [22, 0, 4], "catmullrom")]},
        "hair_lock_front_right_mid": {"rotation": [(0, [6, 0, 2], "catmullrom"), (0.7, [-2, 0, 10], "catmullrom"), (1.2, [6, 0, 2], "catmullrom")]},
        "hair_lock_front_right_tip": {"rotation": [(0, [-18, 0, 10], "catmullrom"), (0.8, [-6, 0, 14], "catmullrom"), (1.2, [-18, 0, 10], "catmullrom")]},
        # Both hands meet at center (0.35s) then TEAR OPEN wide laterally (0.70s) parting space!
        "clavicle_right": {"rotation": [(0, [0, 0, -2], "catmullrom"), (0.35, [8, 12, -8], "catmullrom"), (0.7, [14, -18, -16], "catmullrom"), (1.2, [0, 0, -2], "catmullrom")]},
        "clavicle_left":  {"rotation": [(0, [0, 0,  2], "catmullrom"), (0.35, [8, -12, 8], "catmullrom"), (0.7, [14,  18,  16], "catmullrom"), (1.2, [0, 0,  2], "catmullrom")]},
        "shoulder_right": {"rotation": [(0, [53, 0, -10], "catmullrom"), (0.35, [88, 16, 10], "catmullrom"), (0.7, [68, -42, -38], "catmullrom"), (1.2, [53, 0, -10], "catmullrom")]},
        "shoulder_left":  {"rotation": [(0, [53, 0,  10], "catmullrom"), (0.35, [88, -16, -10], "catmullrom"), (0.7, [68, 42, 38], "catmullrom"), (1.2, [53, 0, 10], "catmullrom")]},
        "elbow_right":    {"rotation": [(0, [11, 0, 0], "catmullrom"), (0.35, [48, 0, 0], "catmullrom"), (0.7, [24, 0, 0], "catmullrom"), (1.2, [11, 0, 0], "catmullrom")]},
        "elbow_left":     {"rotation": [(0, [11, 0, 0], "catmullrom"), (0.35, [48, 0, 0], "catmullrom"), (0.7, [24, 0, 0], "catmullrom"), (1.2, [11, 0, 0], "catmullrom")]},
        "wrist_right":    {"rotation": [(0, [88, 0, 90], "catmullrom"), (0.35, [10, 10, -12], "catmullrom"), (0.7, [-12, -40, 22], "catmullrom"), (1.2, [88, 0, 90], "catmullrom")]},
        "wrist_left":     {"rotation": [(0, [88, 0, -90], "catmullrom"), (0.35, [10, -10, 12], "catmullrom"), (0.7, [-12, 40, -22], "catmullrom"), (1.2, [88, 0, -90], "catmullrom")]},
        "robe_skirt_front": {"rotation": [(0, [-6, 0, 0], "catmullrom"), (0.7, [12, 0, 0], "catmullrom"), (1.2, [-6, 0, 0], "catmullrom")]},
    }
    path_tr.update(make_finger_tracks("right", [(0, 2, 4, 6, 8, 2), (0.35, 58, 60, 62, 64, 52), (0.7, 0, 4, 12, 20, 2), (1.2, 2, 4, 6, 8, 2)]))
    path_tr.update(make_finger_tracks("left",  [(0, 2, 4, 6, 8, 2), (0.35, 58, 60, 62, 64, 52), (0.7, 0, 4, 12, 20, 2), (1.2, 2, 4, 6, 8, 2)]))
    b.add_animation("animation.benihime.skill_open_path", 1.2, "once", path_tr)

    # -------------------------------------------------------------------------
    # 7) animation.benihime.skill_final_stitch (3.0s — SLOT 4: Grand Dome Weave -> Slam Stitch!)
    # -------------------------------------------------------------------------
    final_tr = {
        "curtain_stage": hide_track(3.0),
        "suture_thread_rig": {"scale": [(0.0, [0, 0, 0], "linear"), (0.6, [1.3, 1.3, 1.3], "catmullrom"), (2.4, [1.5, 1.5, 1.5], "catmullrom"), (2.9, [0, 0, 0], "catmullrom")]},
        "suture_stitch_1": {"scale": [(0.0, [0, 0, 0], "linear"), (0.7, [1, 1, 1], "catmullrom"), (2.5, [1.4, 1.4, 1.4], "catmullrom"), (2.9, [0, 0, 0], "linear")]},
        "suture_stitch_2": {"scale": [(0.0, [0, 0, 0], "linear"), (1.0, [1, 1, 1], "catmullrom"), (2.5, [1.4, 1.4, 1.4], "catmullrom"), (2.9, [0, 0, 0], "linear")]},
        "suture_stitch_3": {"scale": [(0.0, [0, 0, 0], "linear"), (1.3, [1, 1, 1], "catmullrom"), (2.5, [1.4, 1.4, 1.4], "catmullrom"), (2.9, [0, 0, 0], "linear")]},
        "suture_stitch_4": {"scale": [(0.0, [0, 0, 0], "linear"), (1.6, [1, 1, 1], "catmullrom"), (2.5, [1.4, 1.4, 1.4], "catmullrom"), (2.9, [0, 0, 0], "linear")]},
        "suture_thread_needle": {"position": [(0.6, [-6, 4, 0], "catmullrom"), (1.2, [6, 8, -2], "catmullrom"), (1.8, [-6, 2, -2], "catmullrom"), (2.3, [0, -8, -4], "catmullrom")]},
        "pelvis": {"position": [(0, [0, 0, 0], "catmullrom"), (0.9, [0, 2.5, 4], "catmullrom"), (1.8, [0, 2.0, 2], "catmullrom"), (2.3, [0, 0.0, -5], "catmullrom"), (3.0, [0, 0, 0], "catmullrom")]},
        "torso_lower": {"rotation": [(0, [-44, 0, 0], "catmullrom"), (0.9, [-6, 0, 0], "catmullrom"), (1.7, [-12, 8, 0], "catmullrom"), (2.3, [-46, 0, 0], "catmullrom"), (3.0, [-44, 0, 0], "catmullrom")]},
        "torso_upper": {"rotation": [(0, [-19, 0, 0], "catmullrom"), (0.9, [8, 0, 0], "catmullrom"), (1.7, [2, -8, 0], "catmullrom"), (2.3, [-20, 0, 0], "catmullrom"), (3.0, [-19, 0, 0], "catmullrom")]},
        "hair_back_flow": {"rotation": [(0, [14, 0, 0], "catmullrom"), (0.9, [26, 0, 0], "catmullrom"), (2.3, [12, 0, 0], "catmullrom"), (3.0, [14, 0, 0], "catmullrom")]},
        "neck": {"rotation": [(0, [16, 0, 0], "catmullrom"), (0.9, [-6, 0, 0], "catmullrom"), (2.3, [18, 0, 0], "catmullrom"), (3.0, [16, 0, 0], "catmullrom")]},
        "head": {"rotation": [(0, [24, 0, 0], "catmullrom"), (0.9, [-10, 0, 0], "catmullrom"), (1.7, [6, -6, 4], "catmullrom"), (2.3, [26, 0, 0], "catmullrom"), (3.0, [24, 0, 0], "catmullrom")]},
        "hair_lock_front_left":     {"rotation": [(0, [22, 0, -4], "catmullrom"), (0.9, [2, 0, -14], "catmullrom"), (2.3, [28, 0, -4], "catmullrom"), (3.0, [22, 0, -4], "catmullrom")]},
        "hair_lock_front_left_mid": {"rotation": [(0, [6, 0, -4], "catmullrom"), (1.1, [-6, 0, -10], "catmullrom"), (2.5, [10, 0, -4], "catmullrom"), (3.0, [6, 0, -4], "catmullrom")]},
        "hair_lock_front_left_tip": {"rotation": [(0, [-18, 0, -18], "catmullrom"), (1.2, [-8, 0, -14], "catmullrom"), (3.0, [-18, 0, -18], "catmullrom")]},
        "hair_lock_front_right":     {"rotation": [(0, [22, 0, 4], "catmullrom"), (0.9, [2, 0, 14], "catmullrom"), (2.3, [28, 0, 4], "catmullrom"), (3.0, [22, 0, 4], "catmullrom")]},
        "hair_lock_front_right_mid": {"rotation": [(0, [6, 0, 4], "catmullrom"), (1.1, [-6, 0, 10], "catmullrom"), (2.5, [10, 0, 4], "catmullrom"), (3.0, [6, 0, 4], "catmullrom")]},
        "hair_lock_front_right_tip": {"rotation": [(0, [-18, 0, 18], "catmullrom"), (1.2, [-8, 0, 14], "catmullrom"), (3.0, [-18, 0, 18], "catmullrom")]},
        # Phase 1 (0.9s): raises both arms high weaving the grand arena threads; Phase 2 (1.6s): crisscross pull; Phase 3 (2.3s): heavy floor slam sealing surgery!
        "clavicle_right": {"rotation": [(0, [0, 0, -2], "catmullrom"), (0.9, [16, -12, -18], "catmullrom"), (1.7, [10, 10, -8], "catmullrom"), (2.3, [4, 0, -4], "catmullrom"), (3.0, [0, 0, -2], "catmullrom")]},
        "clavicle_left":  {"rotation": [(0, [0, 0,  2], "catmullrom"), (0.9, [16,  12,  18], "catmullrom"), (1.7, [10, -10, 8], "catmullrom"), (2.3, [4, 0,  4], "catmullrom"), (3.0, [0, 0,  2], "catmullrom")]},
        "shoulder_right": {"rotation": [(0, [53, 0, -10], "catmullrom"), (0.9, [128, -26, -32], "catmullrom"), (1.7, [92, 16, 10], "catmullrom"), (2.3, [56, 0, -10], "catmullrom"), (3.0, [53, 0, -10], "catmullrom")]},
        "shoulder_left":  {"rotation": [(0, [53, 0,  10], "catmullrom"), (0.9, [128,  26,  32], "catmullrom"), (1.7, [92, -16, -10], "catmullrom"), (2.3, [56, 0, 10], "catmullrom"), (3.0, [53, 0, 10], "catmullrom")]},
        "elbow_right":    {"rotation": [(0, [11, 0, 0], "catmullrom"), (0.9, [36, 0, 0], "catmullrom"), (1.7, [44, 0, 0], "catmullrom"), (2.3, [12, 0, 0], "catmullrom"), (3.0, [11, 0, 0], "catmullrom")]},
        "elbow_left":     {"rotation": [(0, [11, 0, 0], "catmullrom"), (0.9, [36, 0, 0], "catmullrom"), (1.7, [44, 0, 0], "catmullrom"), (2.3, [12, 0, 0], "catmullrom"), (3.0, [11, 0, 0], "catmullrom")]},
        "wrist_right":    {"rotation": [(0, [88, 0, 90], "catmullrom"), (0.9, [-14, -24, 18], "catmullrom"), (1.7, [18, 22, -14], "catmullrom"), (2.3, [88, 0, 90], "catmullrom"), (3.0, [88, 0, 90], "catmullrom")]},
        "wrist_left":     {"rotation": [(0, [88, 0, -90], "catmullrom"), (0.9, [-14, 24, -18], "catmullrom"), (1.7, [18, -22, 14], "catmullrom"), (2.3, [88, 0, -90], "catmullrom"), (3.0, [88, 0, -90], "catmullrom")]},
        "robe_skirt_front": {"rotation": [(0, [-6, 0, 0], "catmullrom"), (0.9, [14, 0, 0], "catmullrom"), (2.3, [-10, 0, 0], "catmullrom"), (3.0, [-6, 0, 0], "catmullrom")]},
    }
    final_tr.update(make_finger_tracks("right", [(0, 2, 4, 6, 8, 2), (0.9, 6, 12, 18, 24, 8), (1.7, 62, 64, 66, 66, 56), (2.3, 0, 2, 4, 6, 2), (3.0, 2, 4, 6, 8, 2)]))
    final_tr.update(make_finger_tracks("left",  [(0, 2, 4, 6, 8, 2), (0.9, 6, 12, 18, 24, 8), (1.7, 62, 64, 66, 66, 56), (2.3, 0, 2, 4, 6, 2), (3.0, 2, 4, 6, 8, 2)]))
    b.add_animation("animation.benihime.skill_final_stitch", 3.0, "once", final_tr)

    # -------------------------------------------------------------------------
    # 8) animation.benihime.dismiss (2.5s — Graceful retraction behind closing dark curtain)
    # -------------------------------------------------------------------------
    dis_tr = {
        "suture_thread_rig": hide_track(2.5),
        "curtain_left_panel": {"position": [(0.0, [-60, 0, 8], "catmullrom"), (0.7, [-42, 0, 5], "catmullrom"), (1.6, [-14, 0, 2], "catmullrom"), (2.5, [0, 0, 0], "catmullrom")]},
        "curtain_right_panel": {"position": [(0.0, [60, 0, 8], "catmullrom"), (0.7, [42, 0, 5], "catmullrom"), (1.6, [14, 0, 2], "catmullrom"), (2.5, [0, 0, 0], "catmullrom")]},
        "pelvis": {"position": [(0.0, [0, 0.0, -24], "catmullrom"), (0.7, [0, -1.5, -8], "catmullrom"), (1.6, [0, -4.0, 12], "catmullrom"), (2.5, [0, -10.0, 28], "catmullrom")]},
        "torso_lower": {"rotation": [(0.0, [-44, 0, 0], "catmullrom"), (0.8, [-42, -2, 0], "catmullrom"), (1.6, [-40, 0, 0], "catmullrom"), (2.5, [-38, 0, 0], "catmullrom")]},
        "torso_upper": {"rotation": [(0.0, [-19, 0, 0], "catmullrom"), (0.8, [-20, -2, 0], "catmullrom"), (1.6, [-20, 0, 0], "catmullrom"), (2.5, [-20, 0, 0], "catmullrom")]},
        "hair_back_flow": {"rotation": [(0, [14, 0, 0], "catmullrom"), (1.2, [8, 0, 0], "catmullrom"), (2.5, [4, 0, 0], "catmullrom")]},
        "neck": {"rotation": [(0, [16, 0, 0], "catmullrom"), (1.0, [8, 0, 0], "catmullrom"), (2.5, [0, 0, 0], "catmullrom")]},
        "head": {"rotation": [(0.0, [24, 0, 0], "catmullrom"), (0.8, [16, 0, 4], "catmullrom"), (1.6, [6, 0, -2], "catmullrom"), (2.5, [-4, 0, 0], "catmullrom")]},
        "hair_lock_front_left":     {"rotation": [(0, [22, 0, 4], "catmullrom"), (1.0, [32, 0, 5], "catmullrom"), (2.5, [40, 0, 2], "catmullrom")]},
        "hair_lock_front_left_mid": {"rotation": [(0, [6, 0, 2], "catmullrom"), (1.2, [14, 0, 3], "catmullrom"), (2.5, [18, 0, 1], "catmullrom")]},
        "hair_lock_front_left_tip": {"rotation": [(0, [-18, 0, 10], "catmullrom"), (1.4, [6, 0, 3], "catmullrom"), (2.5, [14, 0, 0], "catmullrom")]},
        "hair_lock_front_right":     {"rotation": [(0, [22, 0, -4], "catmullrom"), (1.0, [32, 0, -5], "catmullrom"), (2.5, [40, 0, -2], "catmullrom")]},
        "hair_lock_front_right_mid": {"rotation": [(0, [6, 0, -2], "catmullrom"), (1.2, [14, 0, -3], "catmullrom"), (2.5, [18, 0, -1], "catmullrom")]},
        "hair_lock_front_right_tip": {"rotation": [(0, [-18, 0, -10], "catmullrom"), (1.4, [6, 0, -3], "catmullrom"), (2.5, [14, 0, 0], "catmullrom")]},
        "clavicle_right": {"rotation": [(0, [0, 0, -2], "catmullrom"), (1.0, [-4, 6, 4], "catmullrom"), (2.5, [-8, 10, 8], "catmullrom")]},
        "clavicle_left":  {"rotation": [(0, [0, 0,  2], "catmullrom"), (1.0, [-4, -6, -4], "catmullrom"), (2.5, [-8, -10, -8], "catmullrom")]},
        "shoulder_right": {"rotation": [(0, [53, 0, -10], "catmullrom"), (0.8, [36, 6, 8], "catmullrom"), (1.6, [24, 10, 10], "catmullrom"), (2.5, [14, 12, 8], "catmullrom")]},
        "elbow_right":    {"rotation": [(0, [11, 0, 0], "catmullrom"), (0.8, [44, 0, 0], "catmullrom"), (1.6, [58, 0, 0], "catmullrom"), (2.5, [68, 0, 0], "catmullrom")]},
        "wrist_right":    {"rotation": [(0, [88, 0, 90], "catmullrom"), (0.8, [0, 72, 10], "catmullrom"), (1.6, [0, 42, -16], "catmullrom"), (2.5, [0, 20, -24], "catmullrom")]},
        "shoulder_left":  {"rotation": [(0, [53, 0,  10], "catmullrom"), (0.8, [36, -6, -8], "catmullrom"), (1.6, [24, -10, -10], "catmullrom"), (2.5, [14, -12, -8], "catmullrom")]},
        "elbow_left":     {"rotation": [(0, [11, 0, 0], "catmullrom"), (0.8, [44, 0, 0], "catmullrom"), (1.6, [58, 0, 0], "catmullrom"), (2.5, [68, 0, 0], "catmullrom")]},
        "wrist_left":     {"rotation": [(0, [88, 0, -90], "catmullrom"), (0.8, [0, -72, -10], "catmullrom"), (1.6, [0, -42, 16], "catmullrom"), (2.5, [0, -20, 24], "catmullrom")]},
        "robe_skirt_front": {"rotation": [(0, [-6, 0, 0], "catmullrom"), (1.2, [-10, 0, 0], "catmullrom"), (2.5, [-14, 0, 0], "catmullrom")]},
        "robe_train_back":  {"rotation": [(0, [2, 0, 0], "catmullrom"), (1.2, [6, 0, 0], "catmullrom"), (2.5, [12, 0, 0], "catmullrom")]},
    }
    dis_tr.update(make_finger_tracks("right", [(0, 2, 4, 6, 8, 2), (0.8, 22, 26, 30, 34, 16), (1.6, 38, 44, 48, 52, 28), (2.5, 48, 54, 58, 62, 36)]))
    dis_tr.update(make_finger_tracks("left",  [(0, 2, 4, 6, 8, 2), (0.8, 22, 26, 30, 34, 16), (1.6, 38, 44, 48, 52, 28), (2.5, 48, 54, 58, 62, 36)]))
    b.add_animation("animation.benihime.dismiss", 2.5, "once", dis_tr)

    # =========================================================================
    # 4. FK CONTACT VERIFICATION (CURTAIN, CRAWL FLOOR PLANT, SUTURE & MANGA POSE!)
    # =========================================================================
    print("=== PASS 7 3D FK CONTACT VERIFICATION ===")
    for label, tr, times in [
        ("IDLE", idle_tr, [0.0, 2.0]),
        ("CRAWL", crawl_tr, [0.0, 0.4, 0.8, 1.2]),
        ("ENTRANCE", ent_tr, [6.8, 8.0, 8.6, 9.6, 10.8, 13.6, 15.2, 18.6, 24.0]),
    ]:
        for t_chk in times:
            hd = b.world_pos_of("head", tr, t_chk)
            lh = b.world_pos_of("hand_left", tr, t_chk)
            rh = b.world_pos_of("hand_right", tr, t_chk)
            ltip = b.world_pos_of("middle_left_3", tr, t_chk, [-18.2, 1.4, -0.8])
            rtip = b.world_pos_of("middle_right_3", tr, t_chk, [18.2, 1.4, -0.8])
            print(
                f"{label:8s} t={t_chk:4.1f}s | head=({hd[0]:5.1f},{hd[1]:5.1f},{hd[2]:5.1f}) "
                f"| L_hand=({lh[0]:5.1f},{lh[1]:5.1f},{lh[2]:5.1f}) L_tipY={ltip[1]:5.1f} "
                f"| R_hand=({rh[0]:5.1f},{rh[1]:5.1f},{rh[2]:5.1f}) R_tipY={rtip[1]:5.1f}"
            )

    atlas = build_atlas()
    atlas.save(OUT_PNG)
    buf = io.BytesIO()
    atlas.save(buf, format="PNG")
    tex_b64 = "data:image/png;base64," + base64.b64encode(buf.getvalue()).decode("ascii")

    bbmodel = {
        "meta": {"format_version": "5.0", "model_format": "geckolib_model", "box_uv": False},
        "name": "ag_benihime_marionete_v8",
        "model_identifier": "geometry.benihime_marionete",
        "visible_box": [1, 1, 0],
        "variable_placeholders": "",
        "variable_placeholder_buttons": [],
        "timeline_setups": [],
        "unhandled_root_fields": {},
        "resolution": {"width": TEX_W, "height": TEX_H},
        "elements": b.elements,
        "outliner": b.root_children,
        "textures": [{
            "path": OUT_PNG,
            "name": "benihime_v8_atlas.png",
            "folder": "",
            "namespace": "",
            "id": "0",
            "group": "",
            "width": TEX_W,
            "height": TEX_H,
            "uv_width": TEX_W,
            "uv_height": TEX_H,
            "particle": False,
            "use_as_default": True,
            "layers_enabled": False,
            "sync_to_project": "",
            "render_mode": "default",
            "render_sides": "auto",
            "frame_time": 1,
            "frame_order_type": "loop",
            "frame_order": "",
            "frame_interpolate": False,
            "visible": True,
            "internal": True,
            "saved": True,
            "uuid": det_uuid("tex.atlas"),
            "source": tex_b64,
        }],
        "animations": b.animations,
    }
    with open(OUT_BBMODEL, "w", encoding="utf-8") as f:
        json.dump(bbmodel, f, indent=2)

    tot_kf = sum(len(k["keyframes"]) for a in b.animations for k in a["animators"].values())
    print(f"Built {OUT_BBMODEL}")
    print(f"  Cubes={len(b.elements)}, Bones={len(b.groups)}, Anims={len(b.animations)}, TotalKeyframes={tot_kf}")


if __name__ == "__main__":
    build_model()
