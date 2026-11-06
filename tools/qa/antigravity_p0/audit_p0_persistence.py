"""Audit script for P0 Rukia persistence, save schemas, and progression invariants."""
import hashlib
import json
import os
import sys

FIXTURES_DIR = r"c:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-design\tools\qa\fixtures\antigravity-p0"

def sha256_file(filepath):
    hasher = hashlib.sha256()
    with open(filepath, "rb") as f:
        hasher.update(f.read())
    return hasher.hexdigest()

def audit_fixture(filename):
    filepath = os.path.join(FIXTURES_DIR, filename)
    with open(filepath, "r", encoding="utf-8") as f:
        data = json.load(f)

    report = {
        "file": filename,
        "sha256": sha256_file(filepath),
        "schemaVersion": data.get("schemaVersion"),
        "race": data.get("character", {}).get("race"),
        "zanpakuto": data.get("character", {}).get("zanpakutoIdentity"),
        "sp_trainingPoints": data.get("resources", {}).get("trainingPoints"),
        "activeForm": data.get("character", {}).get("activeForm"),
        "quests_count": len(data.get("playerQuestData", {}).get("quests", {})),
    }

    q = data.get("playerQuestData", {}).get("quests", {}).get("shinigami_substitute:1")
    if q:
        report["main_sub_01"] = {
            "status": q.get("status"),
            "encounterStarted": q.get("encounterStarted"),
            "starterAsauchiGranted": q.get("starterAsauchiGranted"),
            "attemptId": q.get("attemptId"),
            "storyTargetUuid": q.get("storyTargetUuid"),
            "objectives": q.get("objectives"),
            "stage": 0 if q.get("objectives", {}).get("0", 0) == 0 else (1 if q.get("objectives", {}).get("1", 0) == 0 else 2)
        }
    else:
        report["main_sub_01"] = "NOT_PRESENT"

    return report

def audit_quincy_relog_normalization():
    """Simulate ProgressionService.normalize and CapabilityEvents.clone for Quincy."""
    quincy_data = {
        "race": "quincy",
        "activeFormGroup": "quincy",
        "activeForm": "vollstandig",
        "selectedFormGroup": "quincy",
        "selectedForm": "vollstandig",
        "quincy": {
            "vollstandigActive": True,
            "vollstandigLearned": True,
            "antithesisBound": True
        }
    }

    # Simulate Clone event:
    clone_result = {
        "activeFormGroup": "zanpakuto",
        "activeForm": "sealed",
        "vollstandigActive": False # resetTransientState
    }

    # Simulate ProgressionService.normalize:
    # FormRegistry.getGroup("quincy", "zanpakuto") returns null -> isUnlocked and isSelectable return false
    # Thus: setActiveForm("zanpakuto", "sealed"), setSelectedForm("zanpakuto", "sealed")
    normalize_result = {
        "activeFormGroup": "zanpakuto",
        "activeForm": "sealed",
        "selectedFormGroup": "zanpakuto",
        "selectedForm": "sealed",
        "actionCharge": 0
    }

    return {
        "initial": quincy_data,
        "after_clone": clone_result,
        "after_normalize": normalize_result,
        "anomaly": "Quincy form overwritten with Shinigami zanpakuto.sealed due to FormRegistry shinigami-only restriction"
    }

def main():
    print("=== AUDITORIA P0: PERSISTENCIA E FIXTURES SINTETICAS ===")
    fixtures = sorted([f for f in os.listdir(FIXTURES_DIR) if f.endswith(".json")])
    for f in fixtures:
        rep = audit_fixture(f)
        print(f"\n--- Fixture: {f} ---")
        print(f"  SHA-256: {rep['sha256']}")
        print(f"  Schema: {rep['schemaVersion']} | Race: {rep['race']} | Zanpakuto: {rep['zanpakuto']}")
        if rep['main_sub_01'] != "NOT_PRESENT":
            m = rep['main_sub_01']
            print(f"  MAIN-SUB-01: Status={m['status']} Stage={m['stage']} EncounterStarted={m['encounterStarted']} AsauchiGranted={m['starterAsauchiGranted']}")
            print(f"  AttemptId: {m['attemptId']} | TargetRukia: {m['storyTargetUuid']}")
        else:
            print("  MAIN-SUB-01: Não iniciada")

    print("\n=== SUSPEITA P0: NORMALIZACAO QUINCY / SEALED EM RELOG/CLONE ===")
    qn = audit_quincy_relog_normalization()
    print("  Antes:", json.dumps(qn["initial"]))
    print("  Apos Clone:", json.dumps(qn["after_clone"]))
    print("  Apos Normalize:", json.dumps(qn["after_normalize"]))
    print("  Diagnostico:", qn["anomaly"])

if __name__ == "__main__":
    main()
