#!/usr/bin/env python3
"""Gerador e validador de efeitos e projetos nativos Photon 2.2.11 (NBT GZIP)."""
from __future__ import annotations

import gzip
import hashlib
import io
import json
import struct
import uuid
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
OUT_REPO = ROOT / "tools" / "models" / "lab" / "photon2"
OUT_PROFILE_FX = ROOT / "build" / "visual-lab" / "profiles" / "photon2" / "ldlib2" / "assets" / "photon" / "fx"

TAG_END = 0
TAG_BYTE = 1
TAG_SHORT = 2
TAG_INT = 3
TAG_LONG = 4
TAG_FLOAT = 5
TAG_DOUBLE = 6
TAG_BYTE_ARRAY = 7
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10
TAG_INT_ARRAY = 11
TAG_LONG_ARRAY = 12


class NbtWriter:
    def __init__(self):
        self.buf = io.BytesIO()

    def write_tag(self, tag_type, name, val):
        self.buf.write(struct.pack(">b", tag_type))
        nb = name.encode("utf-8")
        self.buf.write(struct.pack(">H", len(nb)))
        self.buf.write(nb)
        self._write_payload(tag_type, val)

    def _write_payload(self, tag_type, val):
        if tag_type == TAG_BYTE:
            self.buf.write(struct.pack(">b", int(val)))
        elif tag_type == TAG_SHORT:
            self.buf.write(struct.pack(">h", int(val)))
        elif tag_type == TAG_INT:
            self.buf.write(struct.pack(">i", int(val)))
        elif tag_type == TAG_LONG:
            self.buf.write(struct.pack(">q", int(val)))
        elif tag_type == TAG_FLOAT:
            self.buf.write(struct.pack(">f", float(val)))
        elif tag_type == TAG_DOUBLE:
            self.buf.write(struct.pack(">d", float(val)))
        elif tag_type == TAG_STRING:
            b = str(val).encode("utf-8")
            self.buf.write(struct.pack(">H", len(b)))
            self.buf.write(b)
        elif tag_type == TAG_COMPOUND:
            for k, (t, v) in val.items():
                self.write_tag(t, k, v)
            self.buf.write(struct.pack(">b", TAG_END))
        elif tag_type == TAG_LIST:
            elem_type, items = val
            self.buf.write(struct.pack(">b", elem_type))
            self.buf.write(struct.pack(">i", len(items)))
            for item in items:
                self._write_payload(elem_type, item)
        elif tag_type == TAG_INT_ARRAY:
            self.buf.write(struct.pack(">i", len(val)))
            for it in val:
                self.buf.write(struct.pack(">i", int(it)))
        else:
            raise NotImplementedError(f"Tag type {tag_type} not implemented")

    def to_gzip_bytes(self) -> bytes:
        raw = self.buf.getvalue()
        out = io.BytesIO()
        with gzip.GzipFile(fileobj=out, mode="wb", mtime=0) as gz:
            gz.write(raw)
        return out.getvalue()


class NbtReader:
    def __init__(self, data_bytes: bytes):
        if data_bytes[:2] == b"\x1f\x8b":
            data_bytes = gzip.decompress(data_bytes)
        self.buf = io.BytesIO(data_bytes)

    def read_tag(self):
        t_raw = self.buf.read(1)
        if not t_raw:
            return TAG_END, "", None
        t = struct.unpack(">b", t_raw)[0]
        if t == TAG_END:
            return TAG_END, "", None
        nlen = struct.unpack(">H", self.buf.read(2))[0]
        name = self.buf.read(nlen).decode("utf-8")
        return t, name, self._read_payload(t)

    def _read_payload(self, t):
        if t == TAG_BYTE:
            return struct.unpack(">b", self.buf.read(1))[0]
        if t == TAG_SHORT:
            return struct.unpack(">h", self.buf.read(2))[0]
        if t == TAG_INT:
            return struct.unpack(">i", self.buf.read(4))[0]
        if t == TAG_LONG:
            return struct.unpack(">q", self.buf.read(8))[0]
        if t == TAG_FLOAT:
            return struct.unpack(">f", self.buf.read(4))[0]
        if t == TAG_DOUBLE:
            return struct.unpack(">d", self.buf.read(8))[0]
        if t == TAG_STRING:
            l = struct.unpack(">H", self.buf.read(2))[0]
            return self.buf.read(l).decode("utf-8")
        if t == TAG_COMPOUND:
            out = {}
            while True:
                st, sn, sv = self.read_tag()
                if st == TAG_END:
                    break
                out[sn] = sv
            return out
        if t == TAG_LIST:
            et = struct.unpack(">b", self.buf.read(1))[0]
            cnt = struct.unpack(">i", self.buf.read(4))[0]
            return [self._read_payload(et) for _ in range(cnt)]
        if t == TAG_INT_ARRAY:
            cnt = struct.unpack(">i", self.buf.read(4))[0]
            return [struct.unpack(">i", self.buf.read(4))[0] for _ in range(cnt)]
        raise NotImplementedError(f"Unsupported NBT read tag {t}")


def nf_constant(val: float):
    return (
        TAG_COMPOUND,
        {
            "type": (TAG_STRING, "constant"),
            "data": (TAG_COMPOUND, {"number": (TAG_DOUBLE, float(val))}),
        },
    )


def nf_random_constant(a: float, b: float):
    return (
        TAG_COMPOUND,
        {
            "type": (TAG_STRING, "random_constant"),
            "data": (TAG_COMPOUND, {"a": (TAG_FLOAT, float(a)), "b": (TAG_FLOAT, float(b))}),
        },
    )


def nf_color(argb: int):
    signed = argb - 0x100000000 if argb >= 0x80000000 else argb
    return (
        TAG_COMPOUND,
        {
            "type": (TAG_STRING, "color"),
            "data": (TAG_COMPOUND, {"number": (TAG_INT, int(signed))}),
        },
    )


def nf_vec3_const(x: float, y: float, z: float):
    return (
        TAG_LIST,
        (TAG_COMPOUND, [nf_constant(x)[1], nf_constant(y)[1], nf_constant(z)[1]]),
    )


def nf_vec3_zero():
    return nf_vec3_const(0.0, 0.0, 0.0)


def make_transform(seed_name: str, pos=(0.0, 0.0, 0.0), scale=(1.0, 1.0, 1.0)):
    uid = str(uuid.uuid5(uuid.NAMESPACE_DNS, f"photon2.f2.{seed_name}"))
    return (
        TAG_COMPOUND,
        {
            "id": (TAG_STRING, uid),
            "_childrenId": (TAG_LIST, (TAG_STRING, [])),
            "localPosition": (TAG_LIST, (TAG_FLOAT, [float(pos[0]), float(pos[1]), float(pos[2])])),
            "localRotation": (TAG_LIST, (TAG_FLOAT, [0.0, 0.0, 0.0, 1.0])),
            "localScale": (TAG_LIST, (TAG_FLOAT, [float(scale[0]), float(scale[1]), float(scale[2])])),
        },
    )


def make_texture_material(texture_loc: str, *, additive: bool = True, cull: bool = True):
    dst_color = "ONE" if additive else "ONE_MINUS_SRC_ALPHA"
    dst_alpha = "ONE" if additive else "ONE_MINUS_SRC_ALPHA"
    mat_entry = {
        "cull": (TAG_BYTE, 1 if cull else 0),
        "depthMask": (TAG_BYTE, 0),
        "depthTest": (TAG_BYTE, 1),
        "renderStateSource": (TAG_STRING, "CUSTOM"),
        "blendMode": (
            TAG_COMPOUND,
            {
                "enableBlend": (TAG_BYTE, 1),
                "srcColorFactor": (TAG_STRING, "SRC_ALPHA"),
                "dstColorFactor": (TAG_STRING, dst_color),
                "srcAlphaFactor": (TAG_STRING, "SRC_ALPHA"),
                "dstAlphaFactor": (TAG_STRING, dst_alpha),
                "blendFunc": (TAG_STRING, "ADD"),
            },
        ),
        "material": (
            TAG_COMPOUND,
            {
                "type": (TAG_STRING, "texture"),
                "data": (
                    TAG_COMPOUND,
                    {
                        "texture": (TAG_STRING, texture_loc),
                        "discardThreshold": (TAG_FLOAT, 0.01),
                        "hdrMode": (TAG_STRING, "ADDITIVE"),
                        "hdr": (
                            TAG_COMPOUND,
                            {
                                "color": (TAG_LIST, (TAG_FLOAT, [1.0, 1.0, 1.0, 1.0])),
                                "intensity": (TAG_FLOAT, 1.35 if additive else 1.0),
                            },
                        ),
                        "pixelArt": (TAG_COMPOUND, {"enable": (TAG_BYTE, 0)}),
                    },
                ),
            },
        ),
    }
    return {
        "uid": (TAG_INT, 1),
        "payload": (TAG_LIST, (TAG_COMPOUND, [mat_entry])),
    }


def make_renderer(texture_loc: str, *, additive: bool = True, cull: bool = True, render_mode: str | None = None):
    d = {
        "layer": (TAG_STRING, "Translucent"),
        "cull": (
            TAG_COMPOUND,
            {
                "enable": (TAG_BYTE, 0),
            },
        ),
        "materials": (TAG_COMPOUND, make_texture_material(texture_loc, additive=additive, cull=cull)),
        "orderInLayer": (TAG_INT, 0),
        "useGPUInstance": (TAG_BYTE, 0),
        "vertexSortingMode": (TAG_STRING, "NONE"),
        "modelPivot": (TAG_LIST, (TAG_FLOAT, [0.0, 0.0, 0.0])),
    }
    if render_mode is not None:
        d["renderMode"] = (TAG_STRING, render_mode)
    return (TAG_COMPOUND, d)


def make_light_object(
    obj_name: str,
    *,
    color_argb: int,
    intensity: float,
    range_blocks: float,
    lifetime: int,
    looping: bool,
    cast_shadows: bool,
    source_radius: float = 0.24,
    volumetric_enable: bool = True,
    volumetric_strength: float = 0.45,
    pos=(0.0, 1.0, 0.0),
):
    cfg = {
        "type": (TAG_STRING, "Point"),
        "lifetime": (TAG_INT, int(lifetime)),
        "looping": (TAG_BYTE, 1 if looping else 0),
        "color": nf_color(color_argb),
        "intensity": nf_constant(intensity),
        "range": nf_constant(range_blocks),
        "innerAngle": (TAG_FLOAT, 20.0),
        "outerAngle": (TAG_FLOAT, 35.0),
        "sourceRadius": (TAG_FLOAT, float(source_radius)),
        "castShadows": (TAG_BYTE, 1 if cast_shadows else 0),
        "flicker": (TAG_FLOAT, 0.0),
        "flickerSpeed": (TAG_FLOAT, 8.0),
        "volumetric": (
            TAG_COMPOUND,
            {
                "enable": (TAG_BYTE, 1 if volumetric_enable else 0),
                "strength": nf_constant(volumetric_strength),
            },
        ),
    }
    return {
        "type": (TAG_STRING, "light"),
        "data": (
            TAG_COMPOUND,
            {
                "name": (TAG_STRING, obj_name),
                "enabled": (TAG_BYTE, 1),
                "transform": make_transform(obj_name, pos=pos),
                "config": (TAG_COMPOUND, cfg),
            },
        ),
    }


def make_trail_emitter(
    obj_name: str,
    *,
    texture: str,
    duration: int,
    looping: bool,
    time_ticks: int,
    width: float,
    color_argb: int,
    min_vertex_distance: float = 0.05,
    pos=(0.0, 0.0, 0.0),
):
    cfg = {
        "duration": (TAG_INT, int(duration)),
        "looping": (TAG_BYTE, 1 if looping else 0),
        "startDelay": (TAG_INT, 0),
        "time": (TAG_INT, int(time_ticks)),
        "minVertexDistance": (TAG_FLOAT, float(min_vertex_distance)),
        "smoothInterpolation": (TAG_BYTE, 1),
        "calculateSmoothByShader": (TAG_BYTE, 1),
        "uvMode": (TAG_STRING, "Stretch"),
        "widthOverTrail": nf_constant(width),
        "colorOverTrail": nf_color(color_argb),
        "renderer": make_renderer(texture, additive=True, cull=False),
        "lights": (
            TAG_COMPOUND,
            {
                "enable": (TAG_BYTE, 1),
                "blockLight": nf_constant(15),
                "skyLight": nf_constant(15),
            },
        ),
    }
    return {
        "type": (TAG_STRING, "trail_emitter"),
        "data": (
            TAG_COMPOUND,
            {
                "name": (TAG_STRING, obj_name),
                "enabled": (TAG_BYTE, 1),
                "transform": make_transform(obj_name, pos=pos),
                "config": (TAG_COMPOUND, cfg),
            },
        ),
    }


def make_particle_emitter(
    obj_name: str,
    *,
    texture: str,
    duration: int,
    looping: bool,
    start_lifetime: float,
    start_speed: float,
    start_size: float,
    start_color: int,
    emission_rate: float = 0.0,
    burst_count: int = 0,
    shape_type: str = "sphere",
    shape_scale=(0.35, 0.35, 0.35),
    linear_vel=(0.0, 0.0, 0.0),
    pos=(0.0, 0.5, 0.0),
    gravity: float = 0.0,
):
    bursts = []
    if burst_count > 0:
        bursts.append(
            {
                "time": (TAG_INT, 0),
                "count": nf_constant(burst_count),
                "cycles": (TAG_INT, 1),
                "interval": (TAG_INT, 1),
                "probability": (TAG_FLOAT, 1.0),
            }
        )
    emission = {
        "emissionRate": nf_constant(emission_rate),
        "distanceRate": nf_constant(0),
        "emissionMode": (TAG_STRING, "Exacting"),
        "bursts": (
            TAG_COMPOUND,
            {
                "uid": (TAG_INT, len(bursts)),
                "payload": (TAG_LIST, (TAG_COMPOUND, bursts)),
            },
        ),
    }
    shape = {
        "position": nf_vec3_zero(),
        "rotation": nf_vec3_zero(),
        "scale": nf_vec3_const(*shape_scale),
        "shape": (TAG_COMPOUND, {"type": (TAG_STRING, shape_type), "data": (TAG_COMPOUND, {})}),
    }
    cfg = {
        "duration": (TAG_INT, int(duration)),
        "looping": (TAG_BYTE, 1 if looping else 0),
        "prewarm": (TAG_INT, 0),
        "startDelay": nf_constant(0),
        "startLifetime": nf_constant(start_lifetime),
        "lifetimeMode": (TAG_STRING, "AGE"),
        "startSpeed": nf_constant(start_speed),
        "startSize": nf_vec3_const(start_size, start_size, start_size),
        "startRotation": nf_vec3_zero(),
        "startColor": nf_color(start_color),
        "simulationSpace": (TAG_STRING, "World"),
        "maxParticles": (TAG_INT, 512),
        "parallelUpdate": (TAG_BYTE, 1),
        "emission": (TAG_COMPOUND, emission),
        "shape": (TAG_COMPOUND, shape),
        "renderer": make_renderer(texture, additive=True, cull=True, render_mode="Billboard"),
        "lights": (
            TAG_COMPOUND,
            {
                "enable": (TAG_BYTE, 1),
                "blockLight": nf_constant(15),
                "skyLight": nf_constant(15),
            },
        ),
        "lightEmission": (
            TAG_COMPOUND,
            {"enable": (TAG_BYTE, 0)},
        ),
    }
    if any(abs(v) > 1e-6 for v in linear_vel):
        cfg["velocityOverLifetime"] = (
            TAG_COMPOUND,
            {
                "enable": (TAG_BYTE, 1),
                "linear": nf_vec3_const(*linear_vel),
                "orbital": nf_vec3_zero(),
                "offset": nf_vec3_zero(),
                "radial": nf_constant(0.0),
            },
        )
    if abs(gravity) > 1e-6:
        cfg["physics"] = (
            TAG_COMPOUND,
            {
                "enable": (TAG_BYTE, 1),
                "hasCollision": (TAG_BYTE, 0),
                "removedWhenCollided": (TAG_BYTE, 0),
                "friction": nf_constant(0.0),
                "gravity": nf_constant(gravity),
                "bounceChance": nf_constant(0.0),
                "bounceRate": nf_constant(0.0),
                "bounceSpreadRate": nf_constant(0.0),
            },
        )
    return {
        "type": (TAG_STRING, "particle_emitter"),
        "data": (
            TAG_COMPOUND,
            {
                "name": (TAG_STRING, obj_name),
                "enabled": (TAG_BYTE, 1),
                "transform": make_transform(obj_name, pos=pos),
                "config": (TAG_COMPOUND, cfg),
            },
        ),
    }


def serialize_fx(fx_objects: list[dict]) -> bytes:
    fx_tag = {
        "fxData": (
            TAG_COMPOUND,
            {
                "fxObjects": (TAG_LIST, (TAG_COMPOUND, fx_objects)),
            },
        )
    }
    w = NbtWriter()
    w.write_tag(TAG_COMPOUND, "", fx_tag)
    return w.to_gzip_bytes()


def serialize_fxproj(fx_name: str, fx_objects: list[dict]) -> bytes:
    proj_tag = {
        "meta": (TAG_COMPOUND, {"version_num": (TAG_INT, 100)}),
        "data": (
            TAG_COMPOUND,
            {
                "fx": (
                    TAG_COMPOUND,
                    {
                        "fxData": (
                            TAG_COMPOUND,
                            {"fxObjects": (TAG_LIST, (TAG_COMPOUND, fx_objects))},
                        )
                    },
                ),
                "knownAs": (TAG_LIST, (TAG_STRING, [f"photon:{fx_name}"])),
            },
        ),
    }
    w = NbtWriter()
    w.write_tag(TAG_COMPOUND, "", proj_tag)
    return w.to_gzip_bytes()


def build_effect_specs():
    def sword_objects(with_light: bool, cast_shadows: bool):
        objs = [
            make_trail_emitter(
                "sword_trail_core",
                texture="photon:textures/kila/trail.png",
                duration=30,
                looping=False,
                time_ticks=20,
                width=0.70,
                color_argb=0xFF3CE8FF,
                min_vertex_distance=0.05,
                pos=(0.0, 0.0, 0.0),
            ),
            make_particle_emitter(
                "sword_sparks",
                texture="photon:textures/kila/spark.png",
                duration=26,
                looping=False,
                start_lifetime=14,
                start_speed=0.06,
                start_size=0.28,
                start_color=0xFFA8F6FF,
                emission_rate=18,
                shape_type="sphere",
                shape_scale=(0.15, 0.15, 0.15),
                pos=(0.0, 0.0, 0.0),
            ),
        ]
        if with_light:
            objs.append(
                make_light_object(
                    "sword_trail_light",
                    color_argb=0xFF3CE8FF,
                    intensity=16.0,
                    range_blocks=14.0,
                    lifetime=30,
                    looping=False,
                    cast_shadows=cast_shadows,
                    source_radius=0.22,
                    volumetric_enable=True,
                    volumetric_strength=0.50,
                    pos=(0.0, 0.6, 0.0),
                )
            )
        return objs

    def impact_objects(with_light: bool, cast_shadows: bool):
        objs = [
            make_particle_emitter(
                "impact_burst",
                texture="photon:textures/kila/glow.png",
                duration=30,
                looping=False,
                start_lifetime=22,
                start_speed=0.18,
                start_size=0.55,
                start_color=0xFFFF7A18,
                emission_rate=0,
                burst_count=26,
                shape_type="sphere",
                shape_scale=(0.25, 0.25, 0.25),
                pos=(0.0, 0.8, 0.0),
                gravity=0.015,
            ),
            make_particle_emitter(
                "impact_ring",
                texture="photon:textures/kila/ring.png",
                duration=24,
                looping=False,
                start_lifetime=18,
                start_speed=0.01,
                start_size=1.45,
                start_color=0xFFFFC14D,
                emission_rate=0,
                burst_count=4,
                shape_type="circle",
                shape_scale=(0.1, 0.1, 0.1),
                pos=(0.0, 0.8, 0.0),
            ),
        ]
        if with_light:
            objs.append(
                make_light_object(
                    "impact_light",
                    color_argb=0xFFFF7A18,
                    intensity=16.0,
                    range_blocks=14.0,
                    lifetime=30,
                    looping=False,
                    cast_shadows=cast_shadows,
                    source_radius=0.25,
                    volumetric_enable=True,
                    volumetric_strength=0.55,
                    pos=(0.0, 1.0, 0.0),
                )
            )
        return objs

    def aura_objects(with_light: bool, cast_shadows: bool):
        objs = [
            make_particle_emitter(
                "aura_sparks",
                texture="photon:textures/kila/spark.png",
                duration=40,
                looping=True,
                start_lifetime=24,
                start_speed=0.05,
                start_size=0.38,
                start_color=0xFFFFCC38,
                emission_rate=30,
                burst_count=0,
                shape_type="circle",
                shape_scale=(0.75, 0.2, 0.75),
                linear_vel=(0.0, 0.09, 0.0),
                pos=(0.0, 0.2, 0.0),
            ),
            make_particle_emitter(
                "aura_core_glow",
                texture="photon:textures/kila/soft_circle.png",
                duration=40,
                looping=True,
                start_lifetime=20,
                start_speed=0.01,
                start_size=1.25,
                start_color=0xAAFF9A18,
                emission_rate=8,
                burst_count=0,
                shape_type="sphere",
                shape_scale=(0.25, 0.25, 0.25),
                pos=(0.0, 1.0, 0.0),
            ),
        ]
        if with_light:
            objs.append(
                make_light_object(
                    "aura_light",
                    color_argb=0xFFFFC840,
                    intensity=15.0,
                    range_blocks=14.0,
                    lifetime=40,
                    looping=True,
                    cast_shadows=cast_shadows,
                    source_radius=0.25,
                    volumetric_enable=True,
                    volumetric_strength=0.55,
                    pos=(0.0, 1.1, 0.0),
                )
            )
        return objs

    return {
        "fx_f2_sword_trail_light": ("primary", sword_objects(True, True)),
        "fx_f2_sword_trail_nolight": ("ablation_nolight", sword_objects(False, False)),
        "fx_f2_projectile_impact_light": ("primary", impact_objects(True, True)),
        "fx_f2_projectile_impact_nolight": ("ablation_nolight", impact_objects(False, False)),
        "fx_f2_projectile_impact_noshadow": ("ablation_noshadow", impact_objects(True, False)),
        "fx_f2_transformation_aura_light": ("primary", aura_objects(True, True)),
        "fx_f2_transformation_aura_nolight": ("ablation_nolight", aura_objects(False, False)),
        "fx_f2_transformation_aura_noshadow": ("ablation_noshadow", aura_objects(True, False)),
    }


def main() -> int:
    OUT_REPO.mkdir(parents=True, exist_ok=True)
    OUT_PROFILE_FX.mkdir(parents=True, exist_ok=True)
    specs = build_effect_specs()
    manifest = {
        "format": "photon_2_nbt_gzip",
        "photon_target_version": "2.2.11",
        "mc_target_version": "1.21.1",
        "neoforge_target_version": "21.1.265",
        "repo_dir": str(OUT_REPO),
        "runtime_fx_dir": str(OUT_PROFILE_FX),
        "effects": {},
    }
    for name, (role, objs) in specs.items():
        fx_bytes = serialize_fx(objs)
        proj_bytes = serialize_fxproj(name, objs)

        repo_fx = OUT_REPO / f"{name}.fx"
        repo_proj = OUT_REPO / f"{name}.fxproj"
        prof_fx = OUT_PROFILE_FX / f"{name}.fx"

        repo_fx.write_bytes(fx_bytes)
        repo_proj.write_bytes(proj_bytes)
        prof_fx.write_bytes(fx_bytes)

        # Round-trip deserialize validation
        _, _, rt_fx = NbtReader(repo_fx.read_bytes()).read_tag()
        _, _, rt_proj = NbtReader(repo_proj.read_bytes()).read_tag()
        fx_objs = rt_fx["fxData"]["fxObjects"]
        proj_objs = rt_proj["data"]["fx"]["fxData"]["fxObjects"]
        assert len(fx_objs) == len(objs) == len(proj_objs), f"Object count mismatch on {name}"

        manifest["effects"][name] = {
            "role": role,
            "resource_location": f"photon:{name}",
            "object_types": [o["type"] for o in fx_objs],
            "has_light": any(o["type"] == "light" for o in fx_objs),
            "cast_shadows": any(o["type"] == "light" and o["data"]["config"]["castShadows"] == 1 for o in fx_objs),
            "fx_bytes": len(fx_bytes),
            "fx_sha256": hashlib.sha256(fx_bytes).hexdigest(),
            "fxproj_bytes": len(proj_bytes),
            "fxproj_sha256": hashlib.sha256(proj_bytes).hexdigest(),
            "roundtrip_ok": True,
        }

    mpath = OUT_REPO / "manifest_f2_effects.json"
    mpath.write_text(json.dumps(manifest, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"[F2-GEN] Generated and round-trip verified {len(specs)} Photon 2 FX -> {mpath}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
