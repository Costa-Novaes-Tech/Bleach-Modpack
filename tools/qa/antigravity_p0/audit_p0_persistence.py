"""Auditoria estática e validação estrita de contratos de fixtures P0 (Schema 9).

NOTA DE ESCOPO:
Este script realiza validação estática de contratos, schema e integridade estrutural
de fixtures NBT/JSON em disco. Ele detecta schemas incompatíveis, campos ausentes
e inconsistências de contrato de MAIN-SUB-01. Ele NÃO substitui a execução do
runtime Forge Java, auditada separadamente pelas suítes GameTest e de regressão.
"""
import hashlib
import json
import os
import sys

BASE_DIR = os.path.dirname(os.path.abspath(__file__))
DEFAULT_FIXTURES_DIR = os.path.abspath(os.path.join(BASE_DIR, "..", "fixtures", "antigravity-p0"))

REQUIRED_TOP_FIELDS = ["schemaVersion", "character", "resources", "playerQuestData"]
REQUIRED_CHARACTER_FIELDS = ["race", "zanpakutoIdentity"]
REQUIRED_RESOURCE_FIELDS = ["trainingPoints"]
REQUIRED_QUEST_FIELDS = ["status", "attemptId", "storyTargetUuid", "objectives", "starterAsauchiGranted"]

def sha256_file(filepath):
    hasher = hashlib.sha256()
    with open(filepath, "rb") as f:
        hasher.update(f.read())
    return hasher.hexdigest()

def validate_fixture_data(data, filename="<fixture>"):
    """Valida estritamente os contratos de uma fixture do Schema 9.
    Retorna (is_valid, report, error_messages).
    """
    errors = []
    
    # 1. Contrato de SchemaVersion
    schema_version = data.get("schemaVersion")
    if schema_version is None:
        errors.append("CONTRATO VIOLADO: Campo obrigatório 'schemaVersion' ausente.")
    elif schema_version != 9:
        errors.append(f"CONTRATO VIOLADO: 'schemaVersion' incompatível (esperado: 9, obtido: {schema_version}).")

    # 2. Contrato de Character
    char = data.get("character")
    if not isinstance(char, dict):
        errors.append("CONTRATO VIOLADO: Campo obrigatório 'character' ausente ou malformado.")
    else:
        for f in REQUIRED_CHARACTER_FIELDS:
            if f not in char or char[f] is None:
                errors.append(f"CONTRATO VIOLADO: Subcampo obrigatório 'character.{f}' ausente.")

    # 3. Contrato de Resources
    res = data.get("resources")
    if not isinstance(res, dict):
        errors.append("CONTRATO VIOLADO: Campo obrigatório 'resources' ausente ou malformado.")
    else:
        for f in REQUIRED_RESOURCE_FIELDS:
            if f not in res or res[f] is None:
                errors.append(f"CONTRATO VIOLADO: Subcampo obrigatório 'resources.{f}' ausente.")

    # 4. Contrato de PlayerQuestData
    pqd = data.get("playerQuestData")
    if not isinstance(pqd, dict) or "quests" not in pqd or not isinstance(pqd["quests"], dict):
        errors.append("CONTRATO VIOLADO: Campo obrigatório 'playerQuestData.quests' ausente ou malformado.")
    else:
        q = pqd["quests"].get("shinigami_substitute:1")
        if q is not None:
            if not isinstance(q, dict):
                errors.append("CONTRATO VIOLADO: Entrada 'shinigami_substitute:1' malformada.")
            else:
                for qf in REQUIRED_QUEST_FIELDS:
                    if qf not in q or q[f if (f := qf) else None] is None:
                        errors.append(f"CONTRATO VIOLADO: Quest 'shinigami_substitute:1' com subcampo obrigatório '{qf}' ausente.")

    report = {
        "file": filename,
        "schemaVersion": schema_version,
        "race": char.get("race") if isinstance(char, dict) else None,
        "zanpakuto": char.get("zanpakutoIdentity") if isinstance(char, dict) else None,
        "sp_trainingPoints": res.get("trainingPoints") if isinstance(res, dict) else None,
        "activeForm": char.get("activeForm") if isinstance(char, dict) else None,
        "quests_count": len(pqd.get("quests", {})) if isinstance(pqd, dict) and isinstance(pqd.get("quests"), dict) else 0,
    }

    if isinstance(pqd, dict) and isinstance(pqd.get("quests"), dict):
        q = pqd["quests"].get("shinigami_substitute:1")
        if isinstance(q, dict):
            objs = q.get("objectives", {})
            stage = 0 if objs.get("0", 0) == 0 else (1 if objs.get("1", 0) == 0 else 2)
            report["main_sub_01"] = {
                "status": q.get("status"),
                "encounterStarted": q.get("encounterStarted"),
                "starterAsauchiGranted": q.get("starterAsauchiGranted"),
                "attemptId": q.get("attemptId"),
                "storyTargetUuid": q.get("storyTargetUuid"),
                "stage": stage
            }
        else:
            report["main_sub_01"] = "NOT_PRESENT"
    else:
        report["main_sub_01"] = "NOT_PRESENT"

    is_valid = len(errors) == 0
    return is_valid, report, errors

def audit_file(filepath):
    filename = os.path.basename(filepath)
    try:
        with open(filepath, "r", encoding="utf-8") as f:
            data = json.load(f)
    except Exception as e:
        return False, {"file": filename, "sha256": "N/A"}, [f"ERRO DE PARSE JSON: {e}"]

    file_sha = sha256_file(filepath)
    is_valid, report, errors = validate_fixture_data(data, filename)
    report["sha256"] = file_sha
    return is_valid, report, errors

def main():
    target_path = sys.argv[1] if len(sys.argv) > 1 else DEFAULT_FIXTURES_DIR
    print("=== AUDITORIA ESTATICA DE FIXTURES P0 (SCHEMA 9) ===")
    print(f"Alvo analisado: {target_path}")

    files_to_check = []
    if os.path.isfile(target_path):
        files_to_check = [target_path]
    elif os.path.isdir(target_path):
        files_to_check = [os.path.join(target_path, f) for f in sorted(os.listdir(target_path)) if f.endswith(".json")]
    else:
        print(f"ERRO: Caminho inexistente: {target_path}")
        sys.exit(1)

    if not files_to_check:
        print("ERRO: Nenhuma fixture JSON encontrada no alvo.")
        sys.exit(1)

    total_files = len(files_to_check)
    valid_count = 0
    invalid_count = 0

    for fp in files_to_check:
        fname = os.path.basename(fp)
        is_valid, rep, errors = audit_file(fp)
        print(f"\n--- Fixture: {fname} ---")
        print(f"  SHA-256: {rep.get('sha256', 'N/A')}")
        print(f"  Schema: {rep.get('schemaVersion')} | Raça: {rep.get('race')} | Zanpakuto: {rep.get('zanpakuto')}")
        
        if rep.get("main_sub_01") != "NOT_PRESENT":
            m = rep.get("main_sub_01", {})
            print(f"  MAIN-SUB-01: Status={m.get('status')} Stage={m.get('stage')} EncounterStarted={m.get('encounterStarted')} AsauchiGranted={m.get('starterAsauchiGranted')}")
            print(f"  AttemptId: {m.get('attemptId')} | TargetRukia: {m.get('storyTargetUuid')}")
        else:
            print("  MAIN-SUB-01: Não iniciada")

        if is_valid:
            print("  STATUS: [PASS] Integridade e contratos aprovados.")
            valid_count += 1
        else:
            print("  STATUS: [FAIL] Violações detectadas:")
            for err in errors:
                print(f"    - {err}")
            invalid_count += 1

    print(f"\n====================================================")
    print(f"Resumo da Execução:")
    print(f"  Total de arquivos verificados: {total_files}")
    print(f"  Válidos: {valid_count}")
    print(f"  Inválidos: {invalid_count}")
    print(f"====================================================")

    if invalid_count > 0:
        print("Resultado: FALHA na validação de uma ou mais fixtures.")
        sys.exit(1)
    else:
        print("Resultado: SUCESSO. Todas as fixtures atendem estritamente aos contratos do Schema 9.")
        sys.exit(0)

if __name__ == "__main__":
    main()
