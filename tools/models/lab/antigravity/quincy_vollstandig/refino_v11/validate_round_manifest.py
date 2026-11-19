import os
import sys
import json
import hashlib

def validate_manifest(target_dir):
    manifest_path = os.path.join(target_dir, "manifest.json")
    if not os.path.exists(manifest_path):
        print("ERROR: manifest.json not found in " + target_dir)
        return 1

    with open(manifest_path, "r", encoding="utf-8") as f:
        manifest = json.load(f)

    print("Validating " + str(len(manifest)) + " items in " + target_dir + " against manifest.json...")
    mismatches = 0
    for rel, meta in manifest.items():
        fp = os.path.join(target_dir, rel)
        if not os.path.exists(fp):
            print("MISSING: " + rel)
            mismatches += 1
            continue
        sz = os.path.getsize(fp)
        if sz != meta["bytes"]:
            print("SIZE MISMATCH: " + rel + " expected " + str(meta["bytes"]) + " got " + str(sz))
            mismatches += 1
            continue
        with open(fp, "rb") as f:
            sha = hashlib.sha256(f.read()).hexdigest()
        if sha.lower() != meta["sha256"].lower():
            print("HASH MISMATCH: " + rel + " expected " + meta["sha256"] + " got " + sha)
            mismatches += 1

    print("Validation finished. Total mismatches: " + str(mismatches))
    if mismatches > 0:
        return 1
    print("ALL " + str(len(manifest)) + " ITEMS VERIFIED PASS!")
    return 0

if __name__ == "__main__":
    dir_to_check = sys.argv[1] if len(sys.argv) > 1 else "Docs/poderes/qa/antigravity/quincy-qa-20261110-1530"
    code = validate_manifest(dir_to_check)
    sys.exit(code)
