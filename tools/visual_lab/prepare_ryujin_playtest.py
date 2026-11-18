"""Prepare the three local Ryujin resource packs for an interactive Forge run.

Keeps every unrelated pack selection and saves a copy of options.txt before editing.
"""

import argparse
import json
import shutil
import zipfile
from pathlib import Path


PACKS = (
    ("RyujinSunV16Full.zip", "assets/bleachmod/ryujin_solar_atlas_v16.json"),
    ("RyujinAudio15Local.zip", "assets/bleachmod/sounds.json"),
    ("RyujinAudio15HeavyMusicLocal.zip", "assets/bleachmod/sounds/ryujin_entrance_score.ogg"),
)


def prepare(project: Path, run_dir: Path, apply: bool) -> None:
    source = project / "run" / "resourcepacks"
    destination = run_dir / "resourcepacks"
    for name, required in PACKS:
        archive = source / name
        if not archive.is_file():
            raise FileNotFoundError(f"Missing local pack: {archive}")
        with zipfile.ZipFile(archive) as pack:
            if "pack.mcmeta" not in pack.namelist() or required not in pack.namelist():
                raise ValueError(f"Incomplete local pack: {archive}")

    options = run_dir / "options.txt"
    original = options.read_text(encoding="utf-8") if options.exists() else ""
    lines = original.splitlines()
    chosen = ["file/" + name for name, _ in PACKS]
    existing = []
    position = next((i for i, line in enumerate(lines) if line.startswith("resourcePacks:")), None)
    if position is not None:
        existing = json.loads(lines[position].partition(":")[2])
        if not isinstance(existing, list) or not all(isinstance(item, str) for item in existing):
            raise ValueError(f"Invalid resourcePacks entry in {options}")
    merged = [item for item in existing if item not in chosen] + chosen
    entry = "resourcePacks:" + json.dumps(merged, separators=(",", ":"))
    if position is None:
        lines.append(entry)
    else:
        lines[position] = entry
    updated = "\n".join(lines) + "\n"

    print("Ryujin packs, bottom to top:", ", ".join(chosen))
    print("Current selection:", existing)
    if not apply:
        print("Read-only check; pass --apply to prepare the run directory.")
        return

    destination.mkdir(parents=True, exist_ok=True)
    for name, _ in PACKS:
        archive = source / name
        target = destination / name
        if archive.resolve() != target.resolve():
            shutil.copy2(archive, target)
    if updated != original:
        backup = options.with_name("options.txt.before-ryujin-v21")
        if options.exists() and not backup.exists():
            shutil.copy2(options, backup)
        options.write_text(updated, encoding="utf-8")
        print("Updated", options)
    else:
        print("Already active in", options)


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--run-dir", type=Path)
    parser.add_argument("--apply", action="store_true")
    args = parser.parse_args()
    project = Path(__file__).resolve().parents[2]
    prepare(project, args.run_dir or project / "run", args.apply)


if __name__ == "__main__":
    main()
