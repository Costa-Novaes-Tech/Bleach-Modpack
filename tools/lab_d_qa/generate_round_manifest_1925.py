"""
Gera o manifesto geral SHA-256 e tamanhos em bytes para a rodada 20261110-1925.
"""
from __future__ import annotations
import os
import json
import hashlib
from pathlib import Path

WORKSPACE_ROOT = Path(r"C:\Users\joaop\.gemini\antigravity\worktrees\Bleach-Modpack-design\antigravity_lab_qa_modpack")
ROUND_DIR = WORKSPACE_ROOT / "Docs/poderes/qa/antigravity/d/rodada-20261110-1925-locomocao-poses-gates"

def sha256_file(p: Path) -> str:
    h = hashlib.sha256()
    with open(p, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()

def main():
    manifest = {
        "round": "rodada-20261110-1925-locomocao-poses-gates",
        "timestamp": "2026-11-10T19:38:00-03:00",
        "branch": "antigravity_lab_qa_modpack",
        "files_count": 0,
        "total_bytes": 0,
        "files": {}
    }

    all_files = sorted([p for p in ROUND_DIR.rglob("*") if p.is_file()])

    for p in all_files:
        rel_path = str(p.relative_to(WORKSPACE_ROOT)).replace("\\", "/")
        size = p.stat().st_size
        h = sha256_file(p)
        manifest["files"][rel_path] = {
            "size": size,
            "sha256": h
        }
        manifest["files_count"] += 1
        manifest["total_bytes"] += size

    out_file = ROUND_DIR / "manifesto_geral_rodada.json"
    with open(out_file, "w", encoding="utf-8") as f:
        json.dump(manifest, f, indent=2)

    print(f"Manifesto gerado: {out_file}")
    print(f"Total de arquivos: {manifest['files_count']}")
    print(f"Total de bytes:    {manifest['total_bytes']:,} bytes")

if __name__ == "__main__":
    main()
