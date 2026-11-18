#!/usr/bin/env python3
"""Isolated setup for Frente F2: Adoptium JDK 21 + MC 1.21.1 + NeoForge + official Photon 2 + KilaGraph."""
from __future__ import annotations

import hashlib
import json
import os
import shutil
import subprocess
import sys
import urllib.request
import zipfile
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
VISUAL_LAB = ROOT / "build" / "visual-lab"
PY_DEPS = VISUAL_LAB / "python-deps"
if str(PY_DEPS) not in sys.path:
    sys.path.insert(0, str(PY_DEPS))

import minecraft_launcher_lib

JDK21_URL = "https://github.com/adoptium/temurin21-binaries/releases/download/jdk-21.0.13%2B9/OpenJDK21U-jdk_x64_windows_hotspot_21.0.13_9.zip"
JDK21_SHA256 = "a4dbaa05fca4bd89d84584e58c459bd732efebb1722af80ab13c6516832004f9"
JDK21_ZIP_NAME = "OpenJDK21U-jdk_x64_windows_hotspot_21.0.13_9.zip"

MC_VERSION = "1.21.1"
NEOFORGE_VERSION = "21.1.265"

DOWNLOADS_DIR = VISUAL_LAB / "downloads" / "photon2"
JDK21_DIR = VISUAL_LAB / "jdk-21"
MC1211_DIR = VISUAL_LAB.parent / "m2"
PROFILE_DIR = VISUAL_LAB / "profiles" / "photon2"
MODS_DIR = PROFILE_DIR / "mods"

MODRINTH_PROJECTS = {
    "photon": {"id": "gzevkJbM", "version_hint": "2.2.11"},
    "kilagraph": {"id": "zZO0N3W6", "version_hint": "21.1.0.16"},
    "ldlib2": {"id": "B1CBVXHX", "version_hint": "2.2.46.a"},
}


def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def sha512_file(path: Path) -> str:
    h = hashlib.sha512()
    with path.open("rb") as fh:
        for chunk in iter(lambda: fh.read(1024 * 1024), b""):
            h.update(chunk)
    return h.hexdigest()


def fetch_json(url: str) -> object:
    req = urllib.request.Request(url, headers={"User-Agent": "BleachMod-VisualLab-F2/1.0"})
    with urllib.request.urlopen(req, timeout=60) as resp:
        return json.loads(resp.read().decode("utf-8"))


def download_file(url: str, dest: Path) -> None:
    dest.parent.mkdir(parents=True, exist_ok=True)
    tmp = dest.with_suffix(dest.suffix + ".part")
    req = urllib.request.Request(url, headers={"User-Agent": "BleachMod-VisualLab-F2/1.0"})
    with urllib.request.urlopen(req, timeout=300) as resp, tmp.open("wb") as out:
        shutil.copyfileobj(resp, out, length=1024 * 1024)
    tmp.replace(dest)


def ensure_jdk21() -> tuple[Path, dict]:
    DOWNLOADS_DIR.mkdir(parents=True, exist_ok=True)
    zip_path = DOWNLOADS_DIR / JDK21_ZIP_NAME
    if not zip_path.exists() or sha256_file(zip_path) != JDK21_SHA256:
        print(f"[F2] Downloading {JDK21_URL} ...", flush=True)
        download_file(JDK21_URL, zip_path)
    actual_sha256 = sha256_file(zip_path)
    if actual_sha256 != JDK21_SHA256:
        raise RuntimeError(f"JDK21 SHA-256 mismatch: {actual_sha256} != {JDK21_SHA256}")

    java_matches = list(JDK21_DIR.glob("*/bin/java.exe")) if JDK21_DIR.exists() else []
    if not java_matches:
        JDK21_DIR.mkdir(parents=True, exist_ok=True)
        print(f"[F2] Extracting JDK 21 to {JDK21_DIR} ...", flush=True)
        with zipfile.ZipFile(zip_path, "r") as zf:
            zf.extractall(JDK21_DIR)
        java_matches = list(JDK21_DIR.glob("*/bin/java.exe"))
    if not java_matches:
        raise RuntimeError(f"java.exe not found under {JDK21_DIR}")
    java_exe = java_matches[0]
    ver_out = subprocess.run([str(java_exe), "-version"], capture_output=True, text=True, check=True)
    ver_text = (ver_out.stderr or ver_out.stdout).strip()
    print(f"[F2] Isolated JDK 21 ready: {java_exe}\n{ver_text}", flush=True)
    return java_exe, {
        "url": JDK21_URL,
        "zip_path": str(zip_path),
        "zip_size": zip_path.stat().st_size,
        "zip_sha256": actual_sha256,
        "java_exe": str(java_exe),
        "version_output": ver_text,
    }


def resolve_modrinth_file(project_slug: str, project_id: str, version_hint: str) -> dict:
    proj_meta = fetch_json(f"https://api.modrinth.com/v2/project/{project_id}")
    versions = fetch_json(
        f"https://api.modrinth.com/v2/project/{project_id}/version"
        f"?game_versions=%5B%22{MC_VERSION}%22%5D&loaders=%5B%22neoforge%22%5D"
    )
    chosen = None
    for v in versions:
        if version_hint in v.get("version_number", "") or any(version_hint in f.get("filename", "") for f in v.get("files", [])):
            chosen = v
            break
    if chosen is None and versions:
        chosen = versions[0]
    if chosen is None:
        raise RuntimeError(f"No Modrinth version found for {project_slug} ({project_id}) on {MC_VERSION} neoforge")

    primary_file = next((f for f in chosen["files"] if f.get("primary")), chosen["files"][0])
    dest = DOWNLOADS_DIR / primary_file["filename"]
    expected_sha512 = primary_file["hashes"]["sha512"]
    if not dest.exists() or sha512_file(dest) != expected_sha512:
        print(f"[F2] Downloading {primary_file['filename']} ...", flush=True)
        download_file(primary_file["url"], dest)
    actual_sha512 = sha512_file(dest)
    actual_sha256 = sha256_file(dest)
    if actual_sha512 != expected_sha512:
        raise RuntimeError(f"SHA-512 mismatch for {dest.name}: {actual_sha512} != {expected_sha512}")

    jar_meta = {}
    with zipfile.ZipFile(dest, "r") as zf:
        names = zf.namelist()
        if "META-INF/neoforge.mods.toml" in names:
            jar_meta["neoforge_mods_toml"] = zf.read("META-INF/neoforge.mods.toml").decode("utf-8", errors="replace")
        jar_meta["jarjar_entries"] = [n for n in names if n.startswith("META-INF/jarjar/") and n.endswith(".jar")]
        license_files = [n for n in names if "LICENSE" in n.upper()]
        jar_meta["license_files"] = license_files[:5]

    return {
        "slug": project_slug,
        "project_id": project_id,
        "project_license": proj_meta.get("license"),
        "source_url": proj_meta.get("source_url"),
        "version_id": chosen["id"],
        "version_number": chosen["version_number"],
        "dependencies": chosen.get("dependencies", []),
        "filename": primary_file["filename"],
        "url": primary_file["url"],
        "size": dest.stat().st_size,
        "sha512": actual_sha512,
        "sha256": actual_sha256,
        "local_path": str(dest),
        "jar_meta": jar_meta,
    }


def main() -> int:
    jdk_java, jdk_info = ensure_jdk21()

    resolved_mods = {}
    for slug, spec in MODRINTH_PROJECTS.items():
        resolved_mods[slug] = resolve_modrinth_file(slug, spec["id"], spec["version_hint"])

    print("[F2] Checking photon neoforge.mods.toml & jarjar...", flush=True)
    photon_toml = resolved_mods["photon"]["jar_meta"].get("neoforge_mods_toml", "")
    photon_jarjar = resolved_mods["photon"]["jar_meta"].get("jarjar_entries", [])
    print(photon_toml, flush=True)
    print("photon jarjar:", photon_jarjar, flush=True)
    print("[F2] Checking kilagraph neoforge.mods.toml & jarjar...", flush=True)
    print(resolved_mods["kilagraph"]["jar_meta"].get("neoforge_mods_toml", ""), flush=True)
    print("kilagraph jarjar:", resolved_mods["kilagraph"]["jar_meta"].get("jarjar_entries", []), flush=True)

    ldlib_in_jarjar = any("ldlib" in e.lower() for e in photon_jarjar)
    ldlib_req_in_toml = "ldlib" in photon_toml.lower()
    use_external_ldlib2 = ldlib_req_in_toml and not ldlib_in_jarjar
    print(f"[F2] ldlib_in_jarjar={ldlib_in_jarjar}, ldlib_req_in_toml={ldlib_req_in_toml}, use_external_ldlib2={use_external_ldlib2}", flush=True)

    MC1211_DIR.mkdir(parents=True, exist_ok=True)
    installed_versions = [v["id"] for v in minecraft_launcher_lib.utils.get_installed_versions(str(MC1211_DIR))]
    nf_version_id = f"neoforge-{NEOFORGE_VERSION}"
    if nf_version_id not in installed_versions:
        print(f"[F2] Installing Minecraft {MC_VERSION} + NeoForge {NEOFORGE_VERSION} into {MC1211_DIR} ...", flush=True)
        callbacks = {
            "setStatus": lambda s: print(f"[MLL] {s}", flush=True),
        }
        nf_loader = minecraft_launcher_lib.mod_loader.get_mod_loader("neoforge")
        last_err = None
        for attempt in range(1, 5):
            try:
                nf_version_id = nf_loader.install(
                    MC_VERSION,
                    str(MC1211_DIR),
                    loader_version=NEOFORGE_VERSION,
                    callback=callbacks,
                    java=str(jdk_java),
                )
                last_err = None
                break
            except Exception as exc:
                last_err = exc
                print(f"[F2] NeoForge/MC install attempt {attempt}/4 failed: {exc}", flush=True)
        if last_err is not None:
            raise last_err
    print(f"[F2] NeoForge installed version id: {nf_version_id}", flush=True)

    PROFILE_DIR.mkdir(parents=True, exist_ok=True)
    MODS_DIR.mkdir(parents=True, exist_ok=True)
    installed_jars = []
    for slug in ("photon", "kilagraph"):
        src = Path(resolved_mods[slug]["local_path"])
        dst = MODS_DIR / src.name
        if not dst.exists() or sha256_file(dst) != resolved_mods[slug]["sha256"]:
            shutil.copy2(src, dst)
        installed_jars.append(str(dst))

    if use_external_ldlib2:
        src = Path(resolved_mods["ldlib2"]["local_path"])
        dst = MODS_DIR / src.name
        if not dst.exists() or sha256_file(dst) != resolved_mods["ldlib2"]["sha256"]:
            shutil.copy2(src, dst)
        installed_jars.append(str(dst))

    provenance = {
        "mc_version": MC_VERSION,
        "neoforge_version": NEOFORGE_VERSION,
        "installed_version_id": nf_version_id,
        "minecraft_dir": str(MC1211_DIR),
        "profile_dir": str(PROFILE_DIR),
        "jdk21": jdk_info,
        "ldlib_in_jarjar": ldlib_in_jarjar,
        "use_external_ldlib2": use_external_ldlib2,
        "mods": resolved_mods,
        "installed_mod_jars": installed_jars,
    }
    prov_path = PROFILE_DIR / "f2_provenance.json"
    prov_path.write_text(json.dumps(provenance, indent=2), encoding="utf-8")
    print(f"[F2] Wrote provenance: {prov_path}", flush=True)
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
