#!/usr/bin/env python3
"""Gerador de FX Photon 2 (IDs novos fx_f2v_sun_spot_*) para ensaio de raio solar simulado."""
from __future__ import annotations

import hashlib
import json
import math
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_photon2_effects import (  # noqa: E402
    OUT_PROFILE_FX,
    ROOT,
    TAG_BYTE,
    TAG_COMPOUND,
    TAG_FLOAT,
    TAG_LIST,
    TAG_STRING,
    NbtReader,
    make_light_object,
    make_particle_emitter,
    serialize_fx,
    serialize_fxproj,
)

OUT_REPO = ROOT / "tools" / "models" / "lab" / "photon2_sunbeam"


def quat_from_neg_y_to(dx: float, dy: float, dz: float) -> tuple[float, float, float, float]:
    """Return (x, y, z, w) quaternion rotating local (0, -1, 0) to normalized (dx, dy, dz)."""
    length = math.sqrt(dx * dx + dy * dy + dz * dz)
    tx, ty, tz = dx / length, dy / length, dz / length
    # cross((0, -1, 0), (tx, ty, tz)) = (-tz, 0, tx)
    # dot((0, -1, 0), (tx, ty, tz)) = -ty
    cx, cy, cz = -tz, 0.0, tx
    w = 1.0 - ty
    qn = math.sqrt(cx * cx + cy * cy + cz * cz + w * w)
    if qn < 1e-6:
        return (1.0, 0.0, 0.0, 0.0)
    return (round(cx / qn, 6), round(cy / qn, 6), round(cz / qn, 6), round(w / qn, 6))


def make_invisible_anchor(name: str) -> tuple:
    return make_particle_emitter(
        name,
        texture="photon:textures/kila/soft_circle.png",
        duration=120,
        looping=True,
        start_lifetime=10,
        start_speed=0.0,
        start_size=0.001,
        start_color=0x01000000,
        emission_rate=1,
        burst_count=0,
        shape_type="sphere",
        shape_scale=(0.01, 0.01, 0.01),
        pos=(0.0, 0.5, 0.0),
    )


def make_sun_spot(name: str, volumetric_enable: bool, volumetric_strength: float) -> dict:
    obj = make_light_object(
        name,
        color_argb=0xFFFFC675,
        intensity=24.0,
        range_blocks=28.0,
        lifetime=120,
        looping=True,
        cast_shadows=True,
        source_radius=0.25,
        volumetric_enable=volumetric_enable,
        volumetric_strength=volumetric_strength,
        pos=(0.0, 0.5, 0.0),
    )
    cfg = obj["data"][1]["config"][1]
    cfg["type"] = (TAG_STRING, "Spot")
    cfg["innerAngle"] = (TAG_FLOAT, 14.0)
    cfg["outerAngle"] = (TAG_FLOAT, 28.0)
    qx, qy, qz, qw = quat_from_neg_y_to(-14.0, -7.0, -1.0)
    obj["data"][1]["transform"][1]["localRotation"] = (TAG_LIST, (TAG_FLOAT, [qx, qy, qz, qw]))
    return obj


def main() -> int:
    OUT_REPO.mkdir(parents=True, exist_ok=True)
    OUT_PROFILE_FX.mkdir(parents=True, exist_ok=True)
    specs = {
        "fx_f2v_sun_spot_shadow": [
            make_invisible_anchor("anchor_sun_shadow"),
            make_sun_spot("sun_spot_shadow", volumetric_enable=False, volumetric_strength=0.0),
        ],
        "fx_f2v_sun_spot_volumetric": [
            make_invisible_anchor("anchor_sun_vol"),
            make_sun_spot("sun_spot_vol", volumetric_enable=True, volumetric_strength=0.95),
        ],
    }
    manifest = {
        "format": "photon_2_nbt_gzip",
        "photon_target_version": "2.2.11",
        "mc_target_version": "1.21.1",
        "neoforge_target_version": "21.1.265",
        "direction_target": [-14.0, -7.0, -1.0],
        "quat_xyzw": list(quat_from_neg_y_to(-14.0, -7.0, -1.0)),
        "effects": {},
    }
    for name, mods in specs.items():
        fx_bytes = serialize_fx(mods)
        fxproj_bytes = serialize_fxproj(name, mods)
        _, _, rt_fx = NbtReader(fx_bytes).read_tag()
        _, _, rt_proj = NbtReader(fxproj_bytes).read_tag()
        assert len(rt_fx["fxData"]["fxObjects"]) == len(mods) == len(rt_proj["data"]["fx"]["fxData"]["fxObjects"])
        (OUT_REPO / f"{name}.fx").write_bytes(fx_bytes)
        (OUT_REPO / f"{name}.fxproj").write_bytes(fxproj_bytes)
        (OUT_PROFILE_FX / f"{name}.fx").write_bytes(fx_bytes)
        manifest["effects"][name] = {
            "resource_location": f"photon:{name}",
            "fx_bytes": len(fx_bytes),
            "fx_sha256": hashlib.sha256(fx_bytes).hexdigest(),
            "fxproj_bytes": len(fxproj_bytes),
            "fxproj_sha256": hashlib.sha256(fxproj_bytes).hexdigest(),
            "roundtrip_ok": True,
        }
    out_m = OUT_REPO / "manifest_f2_sunbeam.json"
    out_m.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"[F2-SUN-GEN] Generated {len(specs)} FX -> {out_m}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
