"""
D31 Gate E.2 Forge Runner — 3D Head/Face Diversity Accessories (Horns, Face Bangs, Spiky Hair, Beard, Eyepatch + Combos)
  - Appends `prancha_03_acessorios_diversidade_rosto.png` & `gate_e2_acessorios_diversidade_025x.mp4`
    to `Docs/poderes/qa/antigravity/d/rodada-20261122-gate-e-skinlayers3d-v1/` and revalidates SHA256_MANIFEST.json!
"""

from __future__ import annotations

import json
import os
import shutil
import subprocess
import sys
import time
import zipfile
from pathlib import Path

from PIL import Image

sys.path.insert(0, str(Path(__file__).resolve().parent))
from d28_run_gate_d_forge_qa import _annotate_frame, _build_grid_sheet, _load_font
from d30_run_gate_e_forge_qa import OUT_DIR, validate_manifest
import f4_forge_spear_qa as f4

REPO_ROOT = Path(__file__).resolve().parents[2]
RUN_ACC = REPO_ROOT / "run/gate-e2-accessories-qa"


def main() -> None:
    mod_info = f4.compile_qa_mod()
    if RUN_ACC.exists():
        shutil.rmtree(RUN_ACC)
    (RUN_ACC / "mods").mkdir(parents=True, exist_ok=True)
    shutil.copy2(f4.GECKO_MAPPED_JAR, RUN_ACC / "mods" / f4.GECKO_MAPPED_JAR.name)
    (RUN_ACC / "options.txt").write_text(
        "onboardAccessibility:false\ntutorialStep:none\nnarrator:0\nsoundCategory_master:0.0\n"
        "renderDistance:6\nsimulationDistance:6\ngraphicsMode:1\nrenderClouds:\"false\"\n"
        "fov:0.0\nmaxFps:260\nenableVsync:false\npauseOnLostFocus:false\nfullscreen:false\n"
        "overrideWidth:1280\noverrideHeight:720\n",
        encoding="utf-8",
    )
    cp_entries = [p.strip() for p in f4.BASE_CP_FILE.read_text(encoding="utf-8").splitlines() if p.strip()]
    module_prefixes = ("bootstraplauncher", "securejarhandler", "asm-commons", "asm-util", "asm-analysis", "asm-tree", "asm-", "JarJarFileSystems")
    module_jars = [p for p in cp_entries if Path(p).name.startswith(module_prefixes)]
    legacy_cp_file = RUN_ACC / "qa_legacy_classpath.txt"
    legacy_cp_file.write_text("\n".join(cp_entries) + "\n", encoding="utf-8")

    with zipfile.ZipFile(f4.FORGE_USERDEV_JAR) as zf:
        cfg = json.loads(zf.read("config.json"))["runs"]["client"]

    jvm_args = [(";".join(module_jars) if a == "{modules}" else a) for a in cfg["jvmArgs"]]
    java_exe = shutil.which("java") or "java"
    cmd = [
        java_exe, "-Xms512m", "-Xmx2G", "-XX:+UseG1GC", *jvm_args,
        f"-DlegacyClassPath.file={legacy_cp_file}",
        f"-DignoreList={cfg['props']['ignoreList']}",
        f"-DmergeModules={cfg['props']['mergeModules']}",
        "-Dforge.enableGameTest=false", "-Dmixin.env.remapRefMap=true",
        f"-Dmixin.env.refMapRemappingFile={(REPO_ROOT / 'build/createSrgToMcp/output.srg').as_posix()}",
        "-Dlabd.spearQa.auto=false", "-Dlabd.spearQa.slowCapture=false",
        "-Dlabd.humanoidQa.enabled=false", "-Dlabd.humanoidQa.gateC=false",
        "-Dlabd.humanoidQa.gateC2=false", "-Dlabd.humanoidQa.gateC3=false",
        "-Dlabd.humanoidQa.gateC4=false", "-Dlabd.humanoidQa.gateC5=false",
        "-Dlabd.humanoidQa.gateC6=false", "-Dlabd.humanoidQa.gateD=false",
        "-Dlabd.humanoidQa.gateE=true",
        "-Dlabd.humanoidQa.accessories=true",
        "-Dlabd.humanoidQa.slim=false",
        "-Dlabd.humanoidQa.version=gate_c6_humanoid_v7",
        "-Dlabd.humanoidQa.animSpeed=0.25",
        "-cp", ";".join(cp_entries), cfg["main"],
        "--launchTarget", "forgeclientuserdev", "--version", "MOD_DEV",
        "--assetIndex", "5", "--assetsDir", str(f4.ASSETS_DIR),
        "--gameDir", str(RUN_ACC),
        "--fml.forgeVersion", "47.4.10", "--fml.mcVersion", "1.20.1",
        "--fml.forgeGroup", "net.minecraftforge", "--fml.mcpVersion", "20230612.114412",
        "--width", "1280", "--height", "720",
    ]
    env = os.environ.copy()
    env["MOD_CLASSES"] = f"labdspearqa%%{mod_info['classes_dir']};labdspearqa%%{mod_info['resources_dir']}"
    env["MCP_MAPPINGS"] = "official_1.20.1"
    proc = subprocess.run(cmd, cwd=str(RUN_ACC), env=env, capture_output=True, text=True, encoding="utf-8", errors="replace", timeout=360)
    if proc.returncode != 0:
        raise RuntimeError(f"Gate E.2 Accessories run failed: rc={proc.returncode}")

    frames_dir = RUN_ACC / "gatee-qa-frames"
    rows = [json.loads(ln) for ln in (RUN_ACC / "gatee_qa_telemetry.jsonl").read_text(encoding="utf-8").splitlines() if ln.strip()]
    sample = Image.open(frames_dir / rows[0]["file"]).convert("RGB")
    w_e, h_e = sample.size[0] & ~1, sample.size[1] & ~1
    font_hud, font_sm = _load_font(18), _load_font(14)

    import imageio_ffmpeg
    mp4_p = OUT_DIR / "gate_e2_acessorios_diversidade_025x.mp4"
    ff = subprocess.Popen(
        [imageio_ffmpeg.get_ffmpeg_exe(), "-y", "-f", "rawvideo", "-vcodec", "rawvideo", "-s", f"{w_e}x{h_e}",
         "-pix_fmt", "rgb24", "-r", "20", "-i", "-", "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", "17",
         "-movflags", "+faststart", str(mp4_p)],
        stdin=subprocess.PIPE, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL,
    )
    for r in rows:
        fp = frames_dir / r["file"]
        if fp.exists() and fp.stat().st_size >= 1024:
            im = Image.open(fp).convert("RGB").crop((0, 0, w_e, h_e))
            ff.stdin.write(_annotate_frame(im, r, font_hud, font_sm).tobytes())
    ff.stdin.close(); ff.wait()

    def pick(sm, frac=0.5):
        m = [r for r in rows if r["skin_mode"] == sm and (frames_dir / r["file"]).exists()]
        return m[min(len(m) - 1, int(len(m) * frac))] if m else None

    sh3 = OUT_DIR / "prancha_03_acessorios_diversidade_rosto.png"
    _build_grid_sheet(
        "Gate E.2 - Diversidade de Acessorios 3D (Chifres, Franja no Rosto, Cabelo Espetado, Barba, Tapa-Olho & Combos)",
        [
            ("Chifres 3D (Hollow/Arrancar)", pick("acc_horns")),
            ("Cabelo na Frente do Rosto", pick("acc_bangs")),
            ("Cabelo Espetado 3D", pick("acc_spiky")),
            ("Barba 3D (Capitao)", pick("acc_beard")),
            ("Tapa-Olho 3D (Zaraki/Shunsui)", pick("acc_eyepatch")),
            ("Combo: Capitao Barbudo+Tapa-Olho", pick("acc_captain")),
            ("Combo: Arrancar Chifres+Franja", pick("acc_arrancar")),
            ("Combo: Chifres+Espetado (Corrida)", pick("acc_hollow_run", 0.35)),
        ],
        cols=4, crop=(260, 45, 1020, 695), tw=400, th=342, frames_dir=frames_dir, font_hud=font_hud, font_sm=font_sm, out_path=sh3,
    )

    val = validate_manifest()
    print("GATE_E2_ACCESSORIES_DONE:", json.dumps({"frames": len(rows), "mp4_bytes": mp4_p.stat().st_size, "manifest": val}, indent=2))


if __name__ == "__main__":
    main()
