"""
Gera o manifesto geral de integridade da rodada rodada-20261110-1615-roundtrip-hollow-combat.
Calcula SHA-256 e bytes de todos os arquivos.
"""

import hashlib
import json
from pathlib import Path

WORKSPACE_ROOT = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack")
RODADA_DIR = WORKSPACE_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261110-1615-roundtrip-hollow-combat"

def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()

files_manifest = []

for p in RODADA_DIR.rglob("*"):
    if p.is_file() and p.name != "manifesto_geral_rodada.json":
        rel = p.relative_to(RODADA_DIR)
        category = rel.parts[0] if len(rel.parts) > 1 else "root"
        files_manifest.append({
            "path": str(rel),
            "size_bytes": p.stat().st_size,
            "sha256": sha256_file(p),
            "category": category
        })

files_manifest.sort(key=lambda x: x["path"])

manifest_data = {
    "round_id": "rodada-20261110-1615-roundtrip-hollow-combat",
    "worktree": "antigravity_lab_qa_modpack",
    "branch": "antigravity_lab_qa_modpack",
    "head_commit": "db7ee037907cbcc7581493f05045d68689aef773",
    "timestamp": "2026-11-10T16:33:00-03:00",
    "total_files": len(files_manifest),
    "total_bytes": sum(f["size_bytes"] for f in files_manifest),
    "files": files_manifest
}

manifest_file = RODADA_DIR / "manifesto_geral_rodada.json"
manifest_file.write_text(json.dumps(manifest_data, indent=2), encoding="utf-8")
print(f"[Manifesto] Concluido: {len(files_manifest)} arquivos indexados ({manifest_data['total_bytes']} bytes total).")
