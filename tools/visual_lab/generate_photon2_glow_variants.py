#!/usr/bin/env python3
"""Generate isolated, round-trip checked F2 glow variants without changing baseline FX."""
from __future__ import annotations
import copy, hashlib, json, sys
from pathlib import Path
HERE = Path(__file__).resolve().parent
sys.path.insert(0, str(HERE))
import generate_photon2_props as base_props
import generate_photon2_effects as fx

ROOT = fx.ROOT
REPO_OUT = ROOT / "tools" / "models" / "lab" / "photon2_props_glow_compare"
RUNTIME_OUT = fx.OUT_PROFILE_FX
VARIANTS = {"restrained": {"size": 0.12, "rate": 3.0}, "cinematic": {"size": 0.18, "rate": 4.0}}
SOURCES = ("torch", "lantern", "soul_lantern")

def compound(tagged):
    tag, value = tagged
    if tag != fx.TAG_COMPOUND:
        raise ValueError(f"expected compound tag, got {tag}")
    return value

def tune_core(emitter, size, rate):
    obj_data = compound(emitter["data"])
    cfg = compound(obj_data["config"])
    # Keep every field other than the emissive billboard size/rate identical.
    cfg["startSize"] = fx.nf_vec3_const(size, size, size)
    emission = compound(cfg["emission"])
    emission["emissionRate"] = fx.nf_constant(rate)

def find_core_size_rate(objects):
    found = []
    for obj in objects:
        if obj.get("type") != "particle_emitter":
            continue
        data = obj["data"]
        name = data.get("name", "")
        if not name.endswith("_core"):
            continue
        cfg = data["config"]
        size = [item["data"]["number"] for item in cfg["startSize"]]
        rate_value = cfg["emission"]["emissionRate"]["data"]["number"]
        found.append((name, size, rate_value))
    return found

def main():
    REPO_OUT.mkdir(parents=True, exist_ok=True)
    RUNTIME_OUT.mkdir(parents=True, exist_ok=True)
    source_specs = base_props.build_prop_specs()
    manifest = {"format":"photon_2_nbt_gzip", "purpose":"F2 restrained-vs-cinematic glow comparison", "photon_target_version":"2.2.11", "mc_target_version":"1.21.1", "neoforge_target_version":"21.1.265", "baseline_preserved":True, "variants":{}, "effects":{}}
    for style, params in VARIANTS.items():
        manifest["variants"][style] = {"core_start_size":params["size"], "core_emission_rate":params["rate"], "changed_fields":["soft_circle core emitter startSize", "soft_circle core emitter emissionRate"], "all_other_fx_parameters":"copied from generate_photon2_props.build_prop_specs()"}
        for source in SOURCES:
            base_name = "fx_f2_prop_" + source + "_light"
            name = f"fx_f2_glow_{style}_{source}"
            objects = copy.deepcopy(source_specs[base_name])
            cores = []
            for obj in objects:
                if obj.get("type", (None,None))[1] != "particle_emitter":
                    continue
                nested = compound(obj["data"])
                objname = nested.get("name", (None,""))[1]
                if objname.endswith("_core"):
                    tune_core(obj, params["size"], params["rate"])
                    cores.append(objname)
            if len(cores) != 1:
                raise AssertionError(f"{base_name}: expected one core emitter, got {cores}")
            raw = fx.serialize_fx(objects)
            proj = fx.serialize_fxproj(name, objects)
            _, _, round_fx = base_props.NbtReader(raw).read_tag()
            _, _, round_proj = base_props.NbtReader(proj).read_tag()
            fx_objects = round_fx["fxData"]["fxObjects"]
            proj_objects = round_proj["data"]["fx"]["fxData"]["fxObjects"]
            if len(fx_objects) != len(objects) or len(proj_objects) != len(objects):
                raise AssertionError(f"roundtrip object count mismatch: {name}")
            # Verify serialized core config values after re-open.
            checks = find_core_size_rate(fx_objects)
            if len(checks) != 1 or any(abs(float(x)-params["size"]) > 1e-6 for x in checks[0][1]) or abs(checks[0][2]-params["rate"]) > 1e-6:
                raise AssertionError(f"serialized core values mismatch: {name} {checks}")
            outfx, outproj = REPO_OUT/f"{name}.fx", REPO_OUT/f"{name}.fxproj"
            runfx = RUNTIME_OUT/f"{name}.fx"
            outfx.write_bytes(raw); outproj.write_bytes(proj); runfx.write_bytes(raw)
            manifest["effects"][name] = {"resource_location":f"photon:{name}", "source_effect":base_name, "core_emitter":cores[0], "roundtrip_ok":True, "fx_bytes":len(raw), "fx_sha256":hashlib.sha256(raw).hexdigest(), "fxproj_bytes":len(proj), "fxproj_sha256":hashlib.sha256(proj).hexdigest(), "runtime_copy_sha256":hashlib.sha256(runfx.read_bytes()).hexdigest(), "object_count":len(objects)}
    mpath = REPO_OUT/"manifest_f2_glow_compare.json"
    mpath.write_text(json.dumps(manifest, indent=2, ensure_ascii=False), encoding="utf-8")
    print(f"Generated and round-trip verified {len(manifest['effects'])} isolated variants: {mpath}")
if __name__ == "__main__":
    main()
