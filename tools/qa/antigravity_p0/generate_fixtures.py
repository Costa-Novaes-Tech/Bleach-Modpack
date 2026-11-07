"""Gerador de fixtures sintéticas P0 para auditoria de persistência de MAIN-SUB-01."""
import json
import os
import uuid

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
FIXTURES_DIR = os.path.abspath(os.path.join(BASE_DIR, "..", "fixtures", "antigravity-p0"))

RUKIA_UUID = "e5b8d810-7e3f-42a1-b844-0c2d385bb120"
PLAYER_UUID = "f47ac10b-58cc-4372-a567-0e02b2c3d479"
ATTEMPT_1 = "11111111-2222-3333-4444-555555555555"
ATTEMPT_2 = "99999999-8888-7777-6666-555555555555"

def make_base_player(race="shinigami", zanpakuto="asauchi"):
    return {
        "schemaVersion": 9,
        "character": {
            "race": race,
            "zanpakutoIdentity": zanpakuto,
            "selectedFormGroup": "zanpakuto",
            "selectedForm": "sealed",
            "activeFormGroup": "zanpakuto",
            "activeForm": "sealed",
            "unlockedForms": ["sealed"],
            "unlockedTechniques": [],
            "formMasteries": {},
            "techniqueMasteries": {},
            "senbonBlade": 0,
            "iceArmorVisual": False,
            "carryState": 0
        },
        "resources": {
            "maxReiatsu": 100.0,
            "currentReiatsu": 100.0,
            "stamina": 100.0,
            "maxStamina": 100.0,
            "trainingPoints": 0
        },
        "skills": {
            "skills": {
                "zanpakuto": {
                    "level": 0,
                    "maxLevel": 2
                }
            }
        },
        "attributes": {
            "zanjutsu": 0,
            "hakuda": 0,
            "vitality": 0,
            "resistance": 0,
            "kidou": 0,
            "reserve": 0,
            "control": 0
        },
        "quincy": {
            "profileMastery": 0.0,
            "vollstandigLearned": False,
            "antithesisBound": False,
            "vollstandigActive": False,
            "vollstandigMastery": 0.0,
            "masteries": {},
            "advancedMasteries": {}
        },
        "guard": {
            "posture": 100.0,
            "broken": False
        },
        "status": {
            "hasCreatedCharacter": True
        },
        "appearance": {
            "skinType": "default",
            "slim": False,
            "pieces": {}
        },
        "playerQuestData": {
            "quests": {},
            "sagaUnlocks": {},
            "trackedQuestId": None,
            "waypoints": {}
        }
    }

def main():
    os.makedirs(FIXTURES_DIR, exist_ok=True)

    # 1. Primeiro Acesso
    f1 = make_base_player()
    with open(os.path.join(FIXTURES_DIR, "01_primeiro_acesso.json"), "w", encoding="utf-8") as f:
        json.dump(f1, f, indent=2)

    # 2. Quest Aceita (Stage 0)
    f2 = make_base_player()
    f2["playerQuestData"]["trackedQuestId"] = "shinigami_substitute:1"
    f2["playerQuestData"]["quests"]["shinigami_substitute:1"] = {
        "questId": "shinigami_substitute:1",
        "status": "ACCEPTED",
        "encounterStarted": False,
        "starterAsauchiGranted": False,
        "failureCount": 0,
        "definition": "",
        "objectives": {"0": 0, "1": 0, "2": 0},
        "objectiveRequirements": {"0": 1, "1": 1, "2": 1},
        "rewards": {},
        "attemptId": ATTEMPT_1,
        "storyTargetUuid": RUKIA_UUID
    }
    f2["playerQuestData"]["waypoints"]["shinigami_substitute:1"] = {
        "entityId": RUKIA_UUID,
        "context": "karakura_inicio",
        "dimension": "minecraft:overworld",
        "x": 100, "y": 64, "z": 200
    }
    with open(os.path.join(FIXTURES_DIR, "02_quest_aceita.json"), "w", encoding="utf-8") as f:
        json.dump(f2, f, indent=2)

    # 3. Alvo Ativo (Stage 1)
    f3 = make_base_player()
    f3["playerQuestData"]["trackedQuestId"] = "shinigami_substitute:1"
    f3["playerQuestData"]["quests"]["shinigami_substitute:1"] = {
        "questId": "shinigami_substitute:1",
        "status": "ACCEPTED",
        "encounterStarted": True,
        "starterAsauchiGranted": False,
        "failureCount": 0,
        "definition": "",
        "objectives": {"0": 1, "1": 0, "2": 0},
        "objectiveRequirements": {"0": 1, "1": 1, "2": 1},
        "rewards": {},
        "attemptId": ATTEMPT_1,
        "storyTargetUuid": RUKIA_UUID
    }
    with open(os.path.join(FIXTURES_DIR, "03_alvo_ativo.json"), "w", encoding="utf-8") as f:
        json.dump(f3, f, indent=2)

    # 4. Vitória Sem Retorno (Stage 2)
    f4 = make_base_player()
    f4["playerQuestData"]["trackedQuestId"] = "shinigami_substitute:1"
    f4["playerQuestData"]["quests"]["shinigami_substitute:1"] = {
        "questId": "shinigami_substitute:1",
        "status": "ACCEPTED",
        "encounterStarted": True,
        "starterAsauchiGranted": False,
        "failureCount": 0,
        "definition": "",
        "objectives": {"0": 1, "1": 1, "2": 0},
        "objectiveRequirements": {"0": 1, "1": 1, "2": 1},
        "rewards": {},
        "attemptId": ATTEMPT_1,
        "storyTargetUuid": RUKIA_UUID
    }
    with open(os.path.join(FIXTURES_DIR, "04_vitoria_sem_retorno.json"), "w", encoding="utf-8") as f:
        json.dump(f4, f, indent=2)

    # 5. Diálogo Final / Asauchi Entregue (Stage 2 concluído -> SUCCESS)
    f5 = make_base_player()
    f5["playerQuestData"]["trackedQuestId"] = "shinigami_substitute:2"
    f5["playerQuestData"]["quests"]["shinigami_substitute:1"] = {
        "questId": "shinigami_substitute:1",
        "status": "SUCCESS",
        "encounterStarted": True,
        "starterAsauchiGranted": True,
        "failureCount": 0,
        "definition": "",
        "objectives": {"0": 1, "1": 1, "2": 1},
        "objectiveRequirements": {"0": 1, "1": 1, "2": 1},
        "rewards": {},
        "attemptId": ATTEMPT_1,
        "storyTargetUuid": RUKIA_UUID
    }
    with open(os.path.join(FIXTURES_DIR, "05_dialogo_final_asauchi_entregue.json"), "w", encoding="utf-8") as f:
        json.dump(f5, f, indent=2)

    # 6. Tentativa Falhada (Retry Pending)
    f6 = make_base_player()
    f6["playerQuestData"]["trackedQuestId"] = "shinigami_substitute:1"
    f6["playerQuestData"]["quests"]["shinigami_substitute:1"] = {
        "questId": "shinigami_substitute:1",
        "status": "ACCEPTED",
        "encounterStarted": False,
        "starterAsauchiGranted": False,
        "failureCount": 1,
        "definition": "",
        "objectives": {"0": 1, "1": 0, "2": 0},
        "objectiveRequirements": {"0": 1, "1": 1, "2": 1},
        "rewards": {},
        "attemptId": ATTEMPT_2,
        "storyTargetUuid": RUKIA_UUID
    }
    with open(os.path.join(FIXTURES_DIR, "06_tentativa_falhada_retry.json"), "w", encoding="utf-8") as f:
        json.dump(f6, f, indent=2)

    print("Geradas 6 fixtures sintéticas em", FIXTURES_DIR)

if __name__ == "__main__":
    main()
