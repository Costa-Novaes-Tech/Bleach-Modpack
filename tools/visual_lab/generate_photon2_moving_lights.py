#!/usr/bin/env python3
"""Gerador de FX Photon 2 (IDs novos fx_f2dyn_*) para prototipos de luzes dinamicas locais em movimento."""
from __future__ import annotations

import hashlib
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_photon2_effects import (  # noqa: E402
    OUT_PROFILE_FX,
    ROOT,
    TAG_BYTE,
    TAG_COMPOUND,
    TAG_FLOAT,
    TAG_INT,
    TAG_STRING,
    NbtReader,
    make_light_object,
    make_particle_emitter,
    make_trail_emitter,
    nf_color,
    nf_constant,
    serialize_fx,
    serialize_fxproj,
)

OUT_REPO = ROOT / "tools" / "models" / "lab" / "photon2_moving_lights"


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


def make_orb_emitter(
    name: str,
    *,
    color_argb: int = 0xCC3CE8FF,
    hdr_intensity: float = 0.85,
    start_size: float = 0.22,
    emission_rate: float = 6.0,
    lit_enable: bool = False,
    linear_vel: tuple[float, float, float] = (0.0, 0.0, 0.0),
    light_emission_enable: bool = False,
    light_intensity: float = 8.0,
    light_range: float = 9.0,
    cast_shadows: bool = True,
) -> dict:
    em = make_particle_emitter(
        name,
        texture="photon:textures/kila/soft_circle.png",
        duration=120,
        looping=True,
        start_lifetime=16,
        start_speed=0.01,
        start_size=start_size,
        start_color=color_argb,
        emission_rate=emission_rate,
        burst_count=0,
        shape_type="sphere",
        shape_scale=(0.08, 0.08, 0.08),
        linear_vel=linear_vel,
        pos=(0.0, 0.5, 0.0),
    )
    cfg = em["data"][1]["config"][1]
    mat_payload = cfg["renderer"][1]["materials"][1]["payload"][1][1][0]
    mat_payload["blendMode"][1]["dstColorFactor"] = (TAG_STRING, "ONE_MINUS_SRC_ALPHA")
    mat_payload["material"][1]["data"][1]["hdr"][1]["intensity"] = (TAG_FLOAT, hdr_intensity)
    mat_payload["material"][1]["data"][1]["litParticles"] = (
        TAG_COMPOUND,
        {"enable": (TAG_BYTE, 1 if lit_enable else 0), "intensity": (TAG_FLOAT, 1.0)},
    )
    if light_emission_enable:
        cfg["lightEmission"] = (
            TAG_COMPOUND,
            {
                "enable": (TAG_BYTE, 1),
                "ratio": (TAG_FLOAT, 1.0),
                "maxLights": (TAG_INT, 4),
                "useParticleColor": (TAG_BYTE, 1),
                "color": nf_color(color_argb),
                "intensity": nf_constant(light_intensity),
                "range": nf_constant(light_range),
                "alphaAffectsIntensity": (TAG_BYTE, 1),
                "sizeAffectsRange": (TAG_BYTE, 0),
                "castShadows": (TAG_BYTE, 1 if cast_shadows else 0),
                "sourceRadius": (TAG_FLOAT, 0.14),
            },
        )
    return em


def build_specs() -> dict[str, list]:
    return {
        # 1. Emissive particle without LightObject
        "fx_f2dyn_proj_emissive_only": [
            make_orb_emitter("orb_emissive_only", color_argb=0xCC3CE8FF, hdr_intensity=0.85),
        ],
        # 2. LightObject without emissive particle
        "fx_f2dyn_proj_light_only": [
            make_invisible_anchor("anchor_proj_light"),
            make_light_object(
                "proj_light_only",
                color_argb=0xFF3CE8FF,
                intensity=12.0,
                range_blocks=11.0,
                lifetime=120,
                looping=True,
                cast_shadows=True,
                source_radius=0.14,
                volumetric_enable=True,
                volumetric_strength=0.35,
                pos=(0.0, 0.5, 0.0),
            ),
        ],
        # A. Attached LightObject + orb (shadow ON)
        "fx_f2dyn_proj_attached_shadow": [
            make_orb_emitter("orb_attached_shadow", color_argb=0xCC3CE8FF, hdr_intensity=0.85),
            make_light_object(
                "proj_attached_shadow_light",
                color_argb=0xFF3CE8FF,
                intensity=12.0,
                range_blocks=11.0,
                lifetime=120,
                looping=True,
                cast_shadows=True,
                source_radius=0.14,
                volumetric_enable=True,
                volumetric_strength=0.35,
                pos=(0.0, 0.5, 0.0),
            ),
        ],
        # A-noshadow. Attached LightObject + orb (shadow OFF)
        "fx_f2dyn_proj_attached_noshadow": [
            make_orb_emitter("orb_attached_noshadow", color_argb=0xCC3CE8FF, hdr_intensity=0.85),
            make_light_object(
                "proj_attached_noshadow_light",
                color_argb=0xFF3CE8FF,
                intensity=12.0,
                range_blocks=11.0,
                lifetime=120,
                looping=True,
                cast_shadows=False,
                source_radius=0.14,
                volumetric_enable=True,
                volumetric_strength=0.35,
                pos=(0.0, 0.5, 0.0),
            ),
        ],
        # B. Particle Emitter with Light Emission ON
        "fx_f2dyn_emitter_light_emission_on": [
            make_orb_emitter(
                "emitter_le_on",
                color_argb=0xFFFFA84C,
                hdr_intensity=0.85,
                start_size=0.18,
                emission_rate=4.0,
                linear_vel=(0.08, 0.0, 0.0),
                light_emission_enable=True,
                light_intensity=8.0,
                light_range=9.0,
                cast_shadows=True,
            ),
        ],
        # B-off. Identical Particle Emitter with Light Emission OFF
        "fx_f2dyn_emitter_light_emission_off": [
            make_orb_emitter(
                "emitter_le_off",
                color_argb=0xFFFFA84C,
                hdr_intensity=0.85,
                start_size=0.18,
                emission_rate=4.0,
                linear_vel=(0.08, 0.0, 0.0),
                light_emission_enable=False,
            ),
        ],
        # C. Lit receiver ON / OFF
        "fx_f2dyn_lit_receiver_on": [
            make_orb_emitter("lit_recv_on", color_argb=0xFF707070, hdr_intensity=0.80, start_size=0.18, emission_rate=4.0, lit_enable=True),
        ],
        "fx_f2dyn_lit_receiver_off": [
            make_orb_emitter("lit_recv_off", color_argb=0xFF707070, hdr_intensity=0.80, start_size=0.18, emission_rate=4.0, lit_enable=False),
        ],
        # D. Visual Trail + separate local LightObject
        "fx_f2dyn_trail_visual": [
            make_trail_emitter(
                "trail_ribbon",
                texture="photon:textures/kila/soft_circle.png",
                duration=120,
                looping=True,
                time_ticks=18,
                width=0.28,
                color_argb=0xCC3CE8FF,
                pos=(0.0, 0.5, 0.0),
            ),
            make_light_object(
                "trail_sep_light",
                color_argb=0xFF3CE8FF,
                intensity=10.0,
                range_blocks=10.0,
                lifetime=120,
                looping=True,
                cast_shadows=True,
                source_radius=0.14,
                volumetric_enable=True,
                volumetric_strength=0.30,
                pos=(0.0, 0.5, 0.0),
            ),
        ],
    }


def main() -> int:
    OUT_REPO.mkdir(parents=True, exist_ok=True)
    OUT_PROFILE_FX.mkdir(parents=True, exist_ok=True)
    specs = build_specs()
    manifest = {
        "format": "photon_2_nbt_gzip",
        "photon_target_version": "2.2.11",
        "mc_target_version": "1.21.1",
        "neoforge_target_version": "21.1.265",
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
    out_m = OUT_REPO / "manifest_f2_moving_lights.json"
    out_m.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"[F2-DYN-GEN] Generated and round-trip verified {len(specs)} FX -> {out_m}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
