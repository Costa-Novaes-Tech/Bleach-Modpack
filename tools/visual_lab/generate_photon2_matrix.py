#!/usr/bin/env python3
"""Gerador de variantes isoladas Photon 2.2.11 para matriz causal (Trilha B)."""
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

OUT_MATRIX_REPO = ROOT / "tools" / "models" / "lab" / "photon2_matrix"


def make_lit_particle_emitter(name: str, color_argb: int) -> tuple:
    em = make_particle_emitter(
        name,
        texture="photon:textures/kila/soft_circle.png",
        duration=80,
        looping=True,
        start_lifetime=30,
        start_speed=0.005,
        start_size=0.35,
        start_color=color_argb,
        emission_rate=10,
        burst_count=0,
        shape_type="circle",
        shape_scale=(0.35, 0.25, 0.35),
        pos=(0.0, 0.7, 0.0),
    )
    # Set TextureMaterial.litParticles = {enable: 1, intensity: 1.0}
    mat_payload = em["data"][1]["config"][1]["renderer"][1]["materials"][1]["payload"][1][1][0]
    mat_payload["material"][1]["data"][1]["litParticles"] = (
        TAG_COMPOUND,
        {"enable": (TAG_BYTE, 1), "intensity": (TAG_FLOAT, 1.0)},
    )
    return em


def make_lit_particle_compact(name: str, color_argb: int) -> tuple:
    em = make_particle_emitter(
        name,
        texture="photon:textures/kila/soft_circle.png",
        duration=80,
        looping=True,
        start_lifetime=20,
        start_speed=0.005,
        start_size=0.10,
        start_color=color_argb,
        emission_rate=3,
        burst_count=0,
        shape_type="circle",
        shape_scale=(0.30, 0.20, 0.30),
        pos=(0.0, 0.7, 0.0),
    )
    mat_payload = em["data"][1]["config"][1]["renderer"][1]["materials"][1]["payload"][1][1][0]
    mat_payload["blendMode"][1]["dstColorFactor"] = (TAG_STRING, "ONE_MINUS_SRC_ALPHA")
    mat_payload["material"][1]["data"][1]["hdr"][1]["intensity"] = (TAG_FLOAT, 1.0)
    mat_payload["material"][1]["data"][1]["litParticles"] = (
        TAG_COMPOUND,
        {"enable": (TAG_BYTE, 1), "intensity": (TAG_FLOAT, 1.0)},
    )
    return em


def build_matrix_specs():
    specs = {
        "fx_f2m_sprite_only_amber": [
            make_particle_emitter(
                "sprite_amber",
                texture="photon:textures/kila/soft_circle.png",
                duration=80,
                looping=True,
                start_lifetime=12,
                start_speed=0.01,
                start_size=0.12,
                start_color=0xEEFF9E3A,
                emission_rate=3,
                burst_count=0,
                shape_type="sphere",
                shape_scale=(0.05, 0.05, 0.05),
                pos=(0.0, 0.62, 0.0),
            ),
        ],
        "fx_f2m_light_only_amber": [
            make_particle_emitter(
                "anchor_invisible",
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
            ),
            make_light_object(
                "light_only_amber",
                color_argb=0xFFFF9E3A,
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
        "fx_f2m_lit_particle_nolight": [
            make_lit_particle_emitter("lit_cloud", 0xFF888888),
        ],
        "fx_f2m_lit_particle_compact": [
            make_lit_particle_compact("lit_compact", 0xFF707070),
        ],
    }
    colors = {
        "amber": 0xFFFF9E3A,
        "gold": 0xFFFFD878,
        "cyan": 0xFF3CE8FF,
        "neutral": 0xFFF4F8FF,
        "red": 0xFFFF3A24,
        "violet": 0xFF7B4DFF,
    }
    for cname, argb in colors.items():
        specs[f"fx_f2m_combined_{cname}"] = [
            make_particle_emitter(
                f"core_{cname}",
                texture="photon:textures/kila/soft_circle.png",
                duration=80,
                looping=True,
                start_lifetime=12,
                start_speed=0.01,
                start_size=0.12,
                start_color=(0xEE000000 | (argb & 0x00FFFFFF)),
                emission_rate=3,
                burst_count=0,
                shape_type="sphere",
                shape_scale=(0.05, 0.05, 0.05),
                pos=(0.0, 0.62, 0.0),
            ),
            make_light_object(
                f"light_{cname}",
                color_argb=argb,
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
        ]
    return specs


def main():
    OUT_MATRIX_REPO.mkdir(parents=True, exist_ok=True)
    OUT_PROFILE_FX.mkdir(parents=True, exist_ok=True)
    specs = build_matrix_specs()
    manifest = {
        "format": "photon_2_nbt_gzip",
        "photon_target_version": "2.2.11",
        "mc_target_version": "1.21.1",
        "neoforge_target_version": "21.1.265",
        "repo_dir": str(OUT_MATRIX_REPO),
        "runtime_fx_dir": str(OUT_PROFILE_FX),
        "effects": {},
    }
    for name, objects in specs.items():
        fx_bytes = serialize_fx(objects)
        fxproj_bytes = serialize_fxproj(name, objects)
        _, _, rt_fx = NbtReader(fx_bytes).read_tag()
        _, _, rt_proj = NbtReader(fxproj_bytes).read_tag()
        assert len(rt_fx["fxData"]["fxObjects"]) == len(objects) == len(rt_proj["data"]["fx"]["fxData"]["fxObjects"])
        (OUT_MATRIX_REPO / f"{name}.fx").write_bytes(fx_bytes)
        (OUT_MATRIX_REPO / f"{name}.fxproj").write_bytes(fxproj_bytes)
        (OUT_PROFILE_FX / f"{name}.fx").write_bytes(fx_bytes)
        manifest["effects"][name] = {
            "resource_location": f"photon:{name}",
            "fx_bytes": len(fx_bytes),
            "fx_sha256": hashlib.sha256(fx_bytes).hexdigest(),
            "fxproj_bytes": len(fxproj_bytes),
            "fxproj_sha256": hashlib.sha256(fxproj_bytes).hexdigest(),
            "roundtrip_ok": True,
        }
    (OUT_MATRIX_REPO / "manifest_f2_matrix.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"[F2-MATRIX-GEN] Generated and round-trip verified {len(specs)} FX -> {OUT_MATRIX_REPO / 'manifest_f2_matrix.json'}")


if __name__ == "__main__":
    main()
