"""Executa o cliente Forge 1.20.1 isolado com Photon Editor 1.1.17 + LDLib 1.0.42.
Sem dependências de outros mods ou saves pessoais.
"""
import os, sys, time, json, subprocess, hashlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[2]
LAB = ROOT / "build/visual-lab"
sys.path.insert(0, str(LAB / "python-deps"))
import minecraft_launcher_lib as mll

JAVA = "C:/Program Files/Eclipse Adoptium/jdk-17.0.20.101-hotspot/bin/java.exe"
PROFILE = LAB / "profiles/photon"
MINECRAFT = LAB / "minecraft"

def prepare_options():
    options = mll.utils.generate_test_options()
    options.update({
        "username": "PhotonLabQA",
        "uuid": "91854967b654458899875257ec7292bd",
        "gameDirectory": str(PROFILE),
        "executablePath": JAVA,
        "customResolution": True,
        "resolutionWidth": "1280",
        "resolutionHeight": "720",
        "launcherName": "PhotonVisualLab",
        "jvmArguments": [
            "-Xms1G",
            "-Xmx4G",
            "-Dforge.logging.console.level=info",
            "-Dforge.logging.markers=SCAN,REGISTRIES,REGISTRYDUMP"
        ]
    })
    return options

def run_test_session(timeout_seconds=45):
    options = prepare_options()
    cmd = mll.command.get_minecraft_command("1.20.1-forge-47.4.10", str(MINECRAFT), options)
    
    log_path = PROFILE / "console.log"
    print(f"[F1-LAB] Iniciando Minecraft Forge 1.20.1 com Photon 1.1.17...", flush=True)
    print(f"[F1-LAB] Log de console: {log_path}", flush=True)
    
    with open(log_path, "w", encoding="utf-8") as log_file:
        proc = subprocess.Popen(
            cmd,
            cwd=str(PROFILE),
            stdout=log_file,
            stderr=subprocess.STDOUT,
            creationflags=subprocess.CREATE_NO_WINDOW if os.name == 'nt' else 0
        )
        
        start_time = time.time()
        print(f"[F1-LAB] Processo PID {proc.pid} iniciado. Monitorando log por {timeout_seconds}s...", flush=True)
        
        photon_initialized = False
        ldlib_initialized = False
        opengl_initialized = False
        client_ready = False
        
        while time.time() - start_time < timeout_seconds:
            time.sleep(2)
            if proc.poll() is not None:
                print(f"[F1-LAB] Processo terminou prematuramente com codigo: {proc.returncode}", flush=True)
                break
                
            if log_path.exists():
                try:
                    content = log_path.read_text(encoding="utf-8", errors="replace")
                    if not ldlib_initialized and ("LowDragLib" in content or "ldlib" in content):
                        ldlib_initialized = True
                        print("[F1-LAB] -> LDLib detectado no log!", flush=True)
                    if not photon_initialized and ("Photon" in content or "photon" in content):
                        photon_initialized = True
                        print("[F1-LAB] -> Photon detectado no log!", flush=True)
                    if not opengl_initialized and ("OpenGL" in content or "Backend library: LWJGL" in content or "GL info" in content):
                        opengl_initialized = True
                        print("[F1-LAB] -> Backend gráfico LWJGL/OpenGL inicializado!", flush=True)
                    if "Reloading ResourceManager" in content or "OpenAL initialized" in content:
                        client_ready = True
                        print("[F1-LAB] -> Audio e ResourceManager prontos! Cliente ativo.", flush=True)
                        break
                except Exception as e:
                    pass
                    
        elapsed = time.time() - start_time
        print(f"[F1-LAB] Monitoramento concluido aos {elapsed:.1f}s.", flush=True)
        
        # Encerramento gracioso do processo de teste após registrar o carregamento
        if proc.poll() is None:
            print("[F1-LAB] Encerrando processo de teste...", flush=True)
            proc.terminate()
            try:
                proc.wait(timeout=5)
            except subprocess.TimeoutExpired:
                proc.kill()
                
    result = {
        "pid": proc.pid,
        "elapsed_seconds": elapsed,
        "ldlib_initialized": ldlib_initialized,
        "photon_initialized": photon_initialized,
        "opengl_initialized": opengl_initialized,
        "client_ready": client_ready,
        "exit_code": proc.returncode
    }
    (PROFILE / "session_result.json").write_text(json.dumps(result, indent=2), encoding="utf-8")
    return result

if __name__ == "__main__":
    timeout = int(sys.argv[1]) if len(sys.argv) > 1 else 60
    res = run_test_session(timeout)
    print("SESSION RESULT:", json.dumps(res, indent=2))
