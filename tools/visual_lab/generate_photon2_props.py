#!/usr/bin/env python3
"""Gerador de fontes de iluminacao dinamicas Photon 2 (tocha, lanterna e lanterna das almas)."""
from __future__ import annotations

import hashlib
import json
import sys
from pathlib import Path

sys.path.insert(0, str(Path(__file__).resolve().parent))
from generate_photon2_effects import (  # noqa: E402
    OUT_PROFILE_FX,
    ROOT,
    NbtReader,
    make_light_object,
    make_particle_emitter,
    serialize_fx,
    serialize_fxproj,
)

def sha256_bytes(data: bytes) -> str:
    return hashlib.sha256(data).hexdigest()

OUT_PROPS_REPO = ROOT / "tools" / "models" / "lab" / "photon2_props"


def build_prop_specs():
    return {
        "fx_f2_prop_torch_light": [
            make_particle_emitter(
                "torch_flame_core",
                texture="photon:textures/kila/soft_circle.png",
                duration=80,
                looping=True,
                start_lifetime=12,
                start_speed=0.01,
                start_size=0.38,
                start_color=0xEEFF9A2E,
                emission_rate=10,
                burst_count=0,
                shape_type="sphere",
                shape_scale=(0.06, 0.08, 0.06),
                linear_vel=(0.0, 0.03, 0.0),
                pos=(0.0, 0.62, 0.0),
            ),
            make_particle_emitter(
                "torch_embers",
                texture="photon:textures/kila/spark.png",
                duration=80,
                looping=True,
                start_lifetime=18,
                start_speed=0.03,
                start_size=0.14,
                start_color=0xFFFFC857,
                emission_rate=8,
                burst_count=0,
                shape_type="circle",
                shape_scale=(0.12, 0.05, 0.12),
                linear_vel=(0.0, 0.05, 0.0),
                pos=(0.0, 0.65, 0.0),
            ),
            make_light_object(
                "torch_dynamic_light",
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
        "fx_f2_prop_lantern_light": [
            make_particle_emitter(
                "lantern_core",
                texture="photon:textures/kila/soft_circle.png",
                duration=80,
                looping=True,
                start_lifetime=16,
                start_speed=0.005,
                start_size=0.45,
                start_color=0xEEFFD97A,
                emission_rate=8,
                burst_count=0,
                shape_type="sphere",
                shape_scale=(0.05, 0.05, 0.05),
                pos=(0.0, 0.45, 0.0),
            ),
            make_light_object(
                "lantern_dynamic_light",
                color_argb=0xFFFFD878,
                intensity=13.5,
                range_blocks=12.5,
                lifetime=80,
                looping=True,
                cast_shadows=True,
                source_radius=0.18,
                volumetric_enable=True,
                volumetric_strength=0.45,
                pos=(0.0, 0.45, 0.0),
            ),
        ],
        "fx_f2_prop_soul_lantern_light": [
            make_particle_emitter(
                "soul_lantern_core",
                texture="photon:textures/kila/soft_circle.png",
                duration=80,
                looping=True,
                start_lifetime=16,
                start_speed=0.005,
                start_size=0.45,
                start_color=0xEE44EEFF,
                emission_rate=8,
                burst_count=0,
                shape_type="sphere",
                shape_scale=(0.05, 0.05, 0.05),
                pos=(0.0, 0.45, 0.0),
            ),
            make_particle_emitter(
                "soul_lantern_wisps",
                texture="photon:textures/kila/spark.png",
                duration=80,
                looping=True,
                start_lifetime=20,
                start_speed=0.02,
                start_size=0.14,
                start_color=0xFF70F5FF,
                emission_rate=6,
                burst_count=0,
                shape_type="circle",
                shape_scale=(0.14, 0.08, 0.14),
                linear_vel=(0.0, 0.03, 0.0),
                pos=(0.0, 0.50, 0.0),
            ),
            make_light_object(
                "soul_lantern_dynamic_light",
                color_argb=0xFF3CE8FF,
                intensity=13.0,
                range_blocks=12.0,
                lifetime=80,
                looping=True,
                cast_shadows=True,
                source_radius=0.18,
                volumetric_enable=True,
                volumetric_strength=0.45,
                pos=(0.0, 0.45, 0.0),
            ),
        ],
    }


def main():
    OUT_PROPS_REPO.mkdir(parents=True, exist_ok=True)
    OUT_PROFILE_FX.mkdir(parents=True, exist_ok=True)
    specs = build_prop_specs()
    manifest = {
        "format": "photon_2_nbt_gzip",
        "photon_target_version": "2.2.11",
        "mc_target_version": "1.21.1",
        "neoforge_target_version": "21.1.265",
        "repo_dir": str(OUT_PROPS_REPO),
        "runtime_fx_dir": str(OUT_PROFILE_FX),
        "effects": {},
    }
    for name, objects in specs.items():
        fx_bytes = serialize_fx(objects)
        fxproj_bytes = serialize_fxproj(name, objects)
        _, _, rt_fx = NbtReader(fx_bytes).read_tag()
        _, _, rt_proj = NbtReader(fxproj_bytes).read_tag()
        assert len(rt_fx["fxData"]["fxObjects"]) == len(objects) == len(rt_proj["data"]["fx"]["fxData"]["fxObjects"])
        (OUT_PROPS_REPO / f"{name}.fx").write_bytes(fx_bytes)
        (OUT_PROPS_REPO / f"{name}.fxproj").write_bytes(fxproj_bytes)
        (OUT_PROFILE_FX / f"{name}.fx").write_bytes(fx_bytes)
        manifest["effects"][name] = {
            "resource_location": f"photon:{name}",
            "fx_bytes": len(fx_bytes),
            "fx_sha256": sha256_bytes(fx_bytes),
            "fxproj_bytes": len(fxproj_bytes),
            "fxproj_sha256": sha256_bytes(fxproj_bytes),
            "roundtrip_ok": True,
        }
    (OUT_PROPS_REPO / "manifest_f2_props.json").write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"[F2-PROPS-GEN] Generated and round-trip verified {len(specs)} Photon 2 prop FX -> {OUT_PROPS_REPO / 'manifest_f2_props.json'}")


if __name__ == "__main__":
    main()
