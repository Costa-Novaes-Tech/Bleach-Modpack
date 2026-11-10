"""Auditoria read-only dos hashes e manifestos da Frente F1."""
import hashlib, json
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
MANIFEST_FILE = ROOT / "tools/models/lab/photon/manifest_f1_effects.json"
PROFILE_MODS = ROOT / "build/visual-lab/profiles/photon/mods"
PROFILE_FX = ROOT / "build/visual-lab/profiles/photon/ldlib/assets/photon/fx"
LAB_FX = ROOT / "tools/models/lab/photon"

def run_audit():
    manifest = json.loads(MANIFEST_FILE.read_text(encoding="utf-8"))
    results = []
    all_ok = True
    
    for item in manifest:
        name = item["name"]
        lab_fx = LAB_FX / f"{name}.fx"
        lab_fxproj = LAB_FX / f"{name}.fxproj"
        prof_fx = PROFILE_FX / f"{name}.fx"
        prof_fxproj = PROFILE_FX / f"{name}.fxproj"
        
        lab_fx_h = hashlib.sha256(lab_fx.read_bytes()).hexdigest()
        lab_fxproj_h = hashlib.sha256(lab_fxproj.read_bytes()).hexdigest()
        prof_fx_h = hashlib.sha256(prof_fx.read_bytes()).hexdigest()
        prof_fxproj_h = hashlib.sha256(prof_fxproj.read_bytes()).hexdigest()
        
        fx_ok = (lab_fx_h == item["fx_sha256"] == prof_fx_h)
        fxproj_ok = (lab_fxproj_h == item["fxproj_sha256"] == prof_fxproj_h)
        
        entry = {
            "name": name,
            "fx_size": lab_fx.stat().st_size,
            "fx_sha256": lab_fx_h,
            "fx_match": fx_ok,
            "fxproj_size": lab_fxproj.stat().st_size,
            "fxproj_sha256": lab_fxproj_h,
            "fxproj_match": fxproj_ok
        }
        results.append(entry)
        if not fx_ok or not fxproj_ok:
            all_ok = False
            
    jar_photon = PROFILE_MODS / "photon-forge-1.20.1-1.1.17.jar"
    jar_ldlib = PROFILE_MODS / "ldlib-forge-1.20.1-1.0.42.jar"
    
    h_photon = hashlib.sha256(jar_photon.read_bytes()).hexdigest()
    h_ldlib = hashlib.sha256(jar_ldlib.read_bytes()).hexdigest()
    
    summary = {
        "effects_audit": results,
        "jars": {
            "photon": {
                "file": jar_photon.name,
                "size": jar_photon.stat().st_size,
                "sha256": h_photon,
                "expected": "3bd09a759744e9e3b3e7315eaafa9dcd27945ef13331148e8b8169950560e5fb",
                "match": (h_photon == "3bd09a759744e9e3b3e7315eaafa9dcd27945ef13331148e8b8169950560e5fb")
            },
            "ldlib": {
                "file": jar_ldlib.name,
                "size": jar_ldlib.stat().st_size,
                "sha256": h_ldlib,
                "expected": "b6cc3420f05bbfa9f5dec6782307cf556722697561cbc3faa494bd15b1d79fb5",
                "match": (h_ldlib == "b6cc3420f05bbfa9f5dec6782307cf556722697561cbc3faa494bd15b1d79fb5")
            }
        },
        "all_matched": all_ok and (h_photon == "3bd09a759744e9e3b3e7315eaafa9dcd27945ef13331148e8b8169950560e5fb") and (h_ldlib == "b6cc3420f05bbfa9f5dec6782307cf556722697561cbc3faa494bd15b1d79fb5")
    }
    print(json.dumps(summary, indent=2))
    return summary

if __name__ == "__main__":
    run_audit()
