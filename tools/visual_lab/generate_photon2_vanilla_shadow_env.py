#!/usr/bin/env python3
"""Gerador de FX Photon 2 (IDs novos fx_f2v_*) para rodada de fontes vanilla, matriz de sombra e ambiente."""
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

OUT_REPO = ROOT / "tools" / "models" / "lab" / "photon2_vanilla_shadow_env"


def make_invisible_anchor(name: str, y: float = 0.5) -> tuple:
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
        pos=(0.0, y, 0.0),
    )


def _light_only_spec(fx_name: str, color_argb: int, intensity: float, range_blocks: float, y: float) -> list:
    return [
        make_invisible_anchor(f"anchor_{fx_name}", y=y),
        make_light_object(
            f"light_{fx_name}",
            color_argb=color_argb,
            intensity=intensity,
            range_blocks=range_blocks,
            lifetime=80,
            looping=True,
            cast_shadows=True,
            source_radius=0.14,
            volumetric_enable=True,
            volumetric_strength=0.35,
            pos=(0.0, y, 0.0),
        ),
    ]


def build_specs() -> dict[str, list]:
    return {
        "fx_f2v_light_torch": _light_only_spec("torch", 0xFFFFA048, 10.0, 10.0, 0.55),
        "fx_f2v_light_soul": _light_only_spec("soul", 0xFF3CE8FF, 7.0, 8.5, 0.55),
        "fx_f2v_light_redstone": _light_only_spec("redstone", 0xFFFF2A1E, 4.5, 6.5, 0.55),
        "fx_f2v_light_glowstone": _light_only_spec("glowstone", 0xFFFFCF70, 12.0, 12.0, 0.50),
        "fx_f2v_light_sealantern": _light_only_spec("sealantern", 0xFFDDF7FF, 12.0, 12.0, 0.50),
        "fx_f2v_light_lava": _light_only_spec("lava", 0xFFFF5A14, 12.0, 12.0, 0.45),
        "fx_f2v_shadow_probe": _light_only_spec("shadow_probe", 0xFFFFA84C, 12.0, 11.0, 0.85),
        "fx_f2v_env_probe": _light_only_spec("env_probe", 0xFF3CE8FF, 12.0, 11.0, 0.85),
    }


def main() -> int:
    OUT_REPO.mkdir(parents=True, exist_ok=True)
    OUT_PROFILE_FX.mkdir(parents=True, exist_ok=True)
    manifest = {
        "format": "photon_2_nbt_gzip",
        "photon_target_version": "2.2.11",
        "mc_target_version": "1.21.1",
        "neoforge_target_version": "21.1.265",
        "repo_dir": str(OUT_REPO),
        "runtime_fx_dir": str(OUT_PROFILE_FX),
        "effects": {},
    }
    specs = build_specs()
    for name, mods in specs.items():
        fx_bytes = serialize_fx(mods)
        fxproj_bytes = serialize_fxproj(name, mods)
        _, _, rt_fx = NbtReader(fx_bytes).read_tag()
        _, _, rt_proj = NbtReader(fxproj_bytes).read_tag()
        mod_count = len(rt_fx["fxData"]["fxObjects"])
        assert mod_count == len(mods) == len(rt_proj["data"]["fx"]["fxData"]["fxObjects"])
        for target_dir in (OUT_REPO, OUT_PROFILE_FX):
            (target_dir / f"{name}.fx").write_bytes(fx_bytes)
            if target_dir == OUT_REPO:
                (target_dir / f"{name}.fxproj").write_bytes(fxproj_bytes)
        manifest["effects"][name] = {
            "resource_location": f"photon:{name}",
            "fx_bytes": len(fx_bytes),
            "fx_sha256": hashlib.sha256(fx_bytes).hexdigest(),
            "fxproj_bytes": len(fxproj_bytes),
            "fxproj_sha256": hashlib.sha256(fxproj_bytes).hexdigest(),
            "roundtrip_ok": mod_count == len(mods),
            "module_count": mod_count,
        }
    out_manifest = OUT_REPO / "manifest_f2_vanilla_shadow_env.json"
    out_manifest.write_text(json.dumps(manifest, indent=2), encoding="utf-8")
    print(f"[F2-VSE-GEN] Generated and round-trip verified {len(specs)} FX -> {out_manifest}")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
