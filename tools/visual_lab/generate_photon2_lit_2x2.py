#!/usr/bin/env python3
"""Gerador de variantes Photon 2 para matriz causal 2x2 (litParticles x LightObject ciano) e ajuste de clipping."""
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
    TAG_STRING,
    NbtReader,
    make_light_object,
    make_particle_emitter,
    serialize_fx,
    serialize_fxproj,
)

OUT_LIT_REPO = ROOT / "tools" / "models" / "lab" / "photon2_lit_2x2"


def make_compact_particle(name: str, lit_enable: bool, hdr_intensity: float = 1.0, start_size: float = 0.10, emission_rate: int = 3, color_argb: int = 0xFF707070) -> tuple:
    em = make_particle_emitter(
        name,
        texture="photon:textures/kila/soft_circle.png",
        duration=80,
        looping=True,
        start_lifetime=20,
        start_speed=0.005,
        start_size=start_size,
        start_color=color_argb,
        emission_rate=emission_rate,
        burst_count=0,
        shape_type="circle",
        shape_scale=(0.30, 0.20, 0.30),
        pos=(0.0, 0.7, 0.0),
    )
    mat_payload = em["data"][1]["config"][1]["renderer"][1]["materials"][1]["payload"][1][1][0]
    mat_payload["blendMode"][1]["dstColorFactor"] = (TAG_STRING, "ONE_MINUS_SRC_ALPHA")
    mat_payload["material"][1]["data"][1]["hdr"][1]["intensity"] = (TAG_FLOAT, hdr_intensity)
    mat_payload["material"][1]["data"][1]["litParticles"] = (
        TAG_COMPOUND,
        {"enable": (TAG_BYTE, 1 if lit_enable else 0), "intensity": (TAG_FLOAT, 1.0)},
    )
    return em


def make_invisible_anchor(name: str) -> tuple:
    return make_particle_emitter(
        name,
        texture="photon:textures/kila/soft_circle.png",
        duration=80,
        looping=True,
        start_lifetime=10,
        start_speed=0.0,
        start_size=0.001,
        start_color=0x01000000,
        emission_rate=1,
        burst_count=0,
        shape_type="sphere",
        shape_scale=(0.01, 0.01, 0.01),
        pos=(0.0, 0.62, 0.0),
    )


def build_specs():
    return {
        "fx_f2l_unlit_particle": [
            make_compact_particle("unlit_compact", lit_enable=False, hdr_intensity=1.0),
        ],
        "fx_f2l_cyan_light_only": [
            make_invisible_anchor("anchor_cyan"),
            make_light_object(
                "cyan_light_12",
                color_argb=0xFF3CE8FF,
                intensity=12.0,
                range_blocks=11.0,
                lifetime=80,
                looping=True,
                cast_shadows=True,
                source_radius=0.14,
                volumetric_enable=True,
                volumetric_strength=0.40,
                pos=(0.0, 0.68, 0.0),
            ),
        ],
        "fx_f2l_cyan_light_int06": [
            make_invisible_anchor("anchor_cyan_06"),
            make_light_object(
                "cyan_light_06",
                color_argb=0xFF3CE8FF,
                intensity=6.0,
                range_blocks=11.0,
                lifetime=80,
                looping=True,
                cast_shadows=True,
                source_radius=0.14,
                volumetric_enable=True,
                volumetric_strength=0.30,
                pos=(0.0, 0.68, 0.0),
            ),
        ],
        "fx_f2l_cyan_combined_lowclip": [
            make_compact_particle(
                "core_cyan_lowclip",
                lit_enable=False,
                hdr_intensity=0.65,
                start_size=0.10,
                emission_rate=2,
                color_argb=0xCC3CE8FF,
            ),
            make_light_object(
                "cyan_light_08",
                color_argb=0xFF3CE8FF,
                intensity=8.0,
                range_blocks=11.0,
                lifetime=80,
                looping=True,
                cast_shadows=True,
                source_radius=0.14,
                volumetric_enable=True,
                volumetric_strength=0.35,
                pos=(0.0, 0.68, 0.0),
            ),
        ],
    }


def main():
    OUT_LIT_REPO.mkdir(parents=True, exist_ok=True)
    OUT_PROFILE_FX.mkdir(parents=True, exist_ok=True)
    specs = build_specs()
    manifest = {
        "format": "photon_2_nbt_gzip",
        "photon_target_version": "2.2.11",
        "mc_target_version": "1.21.1",
        "neoforge_target_version": "21.1.265",
        "repo_dir": str(OUT_LIT_REPO),
        "runtime_fx_dir": str(OUT_PROFILE_FX),
        "effects": {},
    }
    for name, objects in specs.items():
        fx_bytes = serialize_fx(objects)
        fxproj_bytes = serialize_fxproj(name, objects)
        _, _, rt_fx = NbtReader(fx_bytes).read_tag()
        _, _, rt_proj = NbtReader(fxproj_bytes).read_tag()
        assert len(rt_fx["fxData"]["fxObjects"]) == len(objects) == len(rt_proj["data"]["fx"]["fxData"]["fxObjects"])
        (OUT_LIT_REPO / f"{name}.fx").write_bytes(fx_bytes)
        (OUT_LIT_REPO / f"{name}.fxproj").write_bytes(fxproj_bytes)
        (OUT_PROFILE_FX / f"{name}.fx").write_bytes(fx_bytes)
        manifest["effects"][name] = {
            "resource_location": f"photon:{name}",
            "fx_bytes": len(fx_bytes),
            "fx_sha256": hashlib.sha256(fx_bytes).hexdigest(),
            "fxproj_bytes": len(fxproj_bytes),
            "fxproj_sha256": hashlib.sha256(fxproj_bytes).hexdigest(),
            "roundtrip_ok": True,
        }
    (OUT_LIT_REPO / "manifest_f2_lit_2x2.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"[F2-LIT-2X2-GEN] Generated and round-trip verified {len(specs)} FX -> {OUT_LIT_REPO / 'manifest_f2_lit_2x2.json'}")


if __name__ == "__main__":
    main()
