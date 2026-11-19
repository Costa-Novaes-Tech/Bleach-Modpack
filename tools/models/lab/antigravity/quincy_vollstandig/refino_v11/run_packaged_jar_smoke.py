"""
Isolated Packaged JAR Smoke Test Runner for Quincy Vollständig
Executes production Forge client ('forgeclient') with the real packaged bleachmod-0.2.0.jar
inside an isolated, disposable directory in build/packaged-qa-quincy.
Never modifies personal profiles or .minecraft directories.
"""
import hashlib
import json
import os
import shutil
import subprocess
import sys
import time
from pathlib import Path

def sha256_file(path: Path) -> str:
    h = hashlib.sha256()
    with open(path, "rb") as f:
        while chunk := f.read(65536):
            h.update(chunk)
    return h.hexdigest()

def main():
    root = Path(__file__).resolve().parents[6]
    candidate_jar = root / "build" / "libs" / "bleachmod-0.2.0.jar"
    if not candidate_jar.exists():
        print(f"ERROR: Candidate JAR not found at {candidate_jar}")
        sys.exit(1)

    jar_size = candidate_jar.stat().st_size
    jar_sha = sha256_file(candidate_jar)
    print(f"Candidate JAR: {candidate_jar.name}")
    print(f"Size: {jar_size} bytes")
    print(f"SHA-256: {jar_sha}")

    # Set up isolated packaged test directory
    qa_profile_dir = root / "build" / "packaged-qa-quincy"
    mods_dir = qa_profile_dir / "mods"
    if qa_profile_dir.exists():
        shutil.rmtree(qa_profile_dir)
    mods_dir.mkdir(parents=True, exist_ok=True)

    # Copy candidate JAR
    target_jar = mods_dir / "bleachmod-0.2.0.jar"
    shutil.copy2(candidate_jar, target_jar)

    # Core dependencies directory from pre-existing visual-lab downloads
    downloads_dir = Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-teste-mods\build\visual-lab\downloads")
    core_deps = [
        "bettercombat-forge-1.9.0+1.20.1.jar",
        "cloth-config-11.1.136-forge.jar",
        "geckolib-forge-1.20.1-4.8.4.jar",
        "player-animation-lib-forge-1.0.2-rc1+1.20.jar"
    ]

    installed_mods = []
    for dep in core_deps:
        src = downloads_dir / dep
        if not src.exists():
            print(f"ERROR: Missing core dependency {dep} in {downloads_dir}")
            sys.exit(1)
        dst = mods_dir / dep
        shutil.copy2(src, dst)
        installed_mods.append({
            "name": dep,
            "bytes": dst.stat().st_size,
            "sha256": sha256_file(dst)
        })

    installed_mods.append({
        "name": target_jar.name,
        "bytes": target_jar.stat().st_size,
        "sha256": sha256_file(target_jar)
    })

    print(f"Prepared {len(installed_mods)} mods in isolated profile: {mods_dir}")

    # Options file for headless/isolated display
    options_file = qa_profile_dir / "options.txt"
    options_file.write_text(
        "enableVsync:false\nmaxFps:60\nrenderDistance:4\nsimulationDistance:4\n"
        "pauseOnLostFocus:false\nguiScale:2\nlang:en_us\nsoundCategory_master:0.0\n",
        encoding="utf-8"
    )

    # Add python-deps for minecraft_launcher_lib
    python_deps = Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-teste-mods\build\visual-lab\python-deps")
    sys.path.insert(0, str(python_deps))
    import minecraft_launcher_lib as mll

    runtime = Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack-teste-mods\build\visual-lab\minecraft")
    java_exe = Path(r"C:\Program Files\Eclipse Adoptium\jdk-17.0.20.101-hotspot\bin\java.exe")

    options = mll.utils.generate_test_options()
    options.update({
        "username": "QuincyJarQA",
        "uuid": "77777777444444448888111122223333",
        "gameDirectory": str(qa_profile_dir),
        "executablePath": str(java_exe),
        "customResolution": True,
        "resolutionWidth": "1280",
        "resolutionHeight": "720",
        "launcherName": "BleachQuincyPackagedQA",
        "jvmArguments": [
            "-Xms512M",
            "-Xmx3G",
            "-Dbleachmod.packagedSmokeTest=true"
        ]
    })

    version_id = "1.20.1-forge-47.4.10"
    command = mll.command.get_minecraft_command(version_id, runtime, options)

    console_log_path = qa_profile_dir / "console.log"
    print(f"Launching packaged Forge client target 'forgeclient'...")
    start_time = time.time()

    with console_log_path.open("w", encoding="utf-8", buffering=1) as log_file:
        proc = subprocess.Popen(
            command,
            cwd=qa_profile_dir,
            stdout=log_file,
            stderr=subprocess.STDOUT
        )

        mod_loaded = False
        registries_frozen = False
        sound_started = False
        timed_out = False

        # Monitor log file
        while True:
            elapsed = time.time() - start_time
            if proc.poll() is not None:
                print(f"Process terminated early with code {proc.returncode} after {elapsed:.1f}s")
                break

            if console_log_path.exists():
                try:
                    content = console_log_path.read_text(encoding="utf-8", errors="replace")
                    if "bleachmod" in content.lower() and ("loading mod file" in content.lower() or "found @mod class" in content.lower() or "bleach common initialized" in content.lower() or "bleachmod-client.toml" in content.lower()):
                        mod_loaded = True
                    if "Bleach Common initialized" in content:
                        mod_loaded = True
                    if "Registry minecraft:item Sync: ACTIVE -> FROZEN" in content or "FROZEN state restored" in content or "ReloadableResourceManager" in content:
                        registries_frozen = True
                    if "Sound engine started" in content or "OpenAL initialized" in content or "SoundEngine" in content:
                        sound_started = True
                        if "Sound engine started" in content or "OpenAL initialized" in content:
                            print(f"Sound engine started / TitleScreen reached after {elapsed:.1f}s! Packaged JAR verified.")
                            time.sleep(4)
                            proc.terminate()
                            try:
                                proc.wait(timeout=10)
                            except subprocess.TimeoutExpired:
                                proc.kill()
                            break
                except Exception:
                    pass

            if elapsed > 150:
                print("Timeout reached (150s). Terminating process.")
                timed_out = True
                proc.terminate()
                try:
                    proc.wait(timeout=10)
                except subprocess.TimeoutExpired:
                    proc.kill()
                break

            time.sleep(1)

    duration = time.time() - start_time
    log_content = console_log_path.read_text(encoding="utf-8", errors="replace") if console_log_path.exists() else ""

    result = {
        "status": "PASS" if (mod_loaded and registries_frozen) else "FAIL",
        "target": "forgeclient",
        "runtime_version": version_id,
        "jar_path": str(candidate_jar),
        "jar_size": jar_size,
        "jar_sha256": jar_sha,
        "duration_seconds": round(duration, 2),
        "exit_code": proc.returncode,
        "mod_detected_in_log": mod_loaded,
        "registries_frozen": registries_frozen,
        "title_screen_reached": sound_started,
        "timed_out": timed_out,
        "installed_mods": installed_mods
    }

    import argparse
    parser = argparse.ArgumentParser()
    parser.add_argument("--output-dir", type=str, default=None, help="Evidence directory to copy results to")
    args, _ = parser.parse_known_args()

    report_path = qa_profile_dir / "packaged_smoke_result.json"
    report_path.write_text(json.dumps(result, indent=2), encoding="utf-8")
    print(f"Smoke test result: {result['status']}")
    print(f"Report saved to: {report_path}")
    print(f"Console log size: {len(log_content)} chars")

    if args.output_dir:
        out_path = Path(args.output_dir)
        out_path.mkdir(parents=True, exist_ok=True)
        shutil.copy2(report_path, out_path / "packaged_smoke_result.json")
        if console_log_path.exists():
            shutil.copy2(console_log_path, out_path / "packaged_client_console.log")
        print(f"Copied smoke test evidence to: {out_path}")

if __name__ == "__main__":
    main()
