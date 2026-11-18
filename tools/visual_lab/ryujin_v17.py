"""Run v17 in a fresh sandbox, borrowing pinned runtime libraries read-only.

Never launches or changes the user's saves or the sibling graphics lab profile.
The sibling lab must already exist; this script installs/downloads nothing.
"""
import argparse
import hashlib
import json
import os
from pathlib import Path
import shutil
import subprocess
import sys
import time

ROOT=Path(__file__).resolve().parents[2]
LIBRARY=ROOT.parent/'Bleach-Modpack-teste-mods/build/visual-lab'
sys.path.insert(0,str(LIBRARY/'python-deps'))
import minecraft_launcher_lib as mll


def digest(path):
    return hashlib.sha256(path.read_bytes()).hexdigest()


def main():
    parser=argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--manual',action='store_true',help='Open the menu for free play; persistent isolated profile, no QA automation or timeout')
    parser.add_argument('--prepare-only',action='store_true',help='Prepare and validate the profile without starting Minecraft')
    parser.add_argument('--profile',choices=['integrado','shimmer'],default='shimmer')
    parser.add_argument('--case',type=int,choices=range(-1,15),default=1)
    parser.add_argument('--record',action='store_true')
    parser.add_argument('--no-screenshots',action='store_true')
    parser.add_argument('--legacy-skull',action='store_true',help='Control: v18 rig with the same fire and camera')
    parser.add_argument('--no-skull-flow',action='store_true',help='Control: v19 static face material and geometry')
    parser.add_argument('--no-skull-veil',action='store_true',help='Control: v19 smoke billboards instead of curved bands')
    parser.add_argument('--reload',action='store_true')
    parser.add_argument('--angle',type=int,choices=[0,35,90],default=0)
    parser.add_argument('--observer-distance',type=int,choices=[0,18,28,36],default=0)
    parser.add_argument('--cancel-tick',type=int,choices=range(61,211),default=76)
    args=parser.parse_args()
    if args.manual and args.record:
        parser.error('--manual does not use the QA audio/video recorder')
    source=LIBRARY/'profiles'/args.profile
    source_manifest=json.loads((source/'profile-manifest.json').read_text(encoding='utf-8'))
    expected=source_manifest.get('mods') or {Path(a['path']).name:a['sha256'] for a in source_manifest['artifacts']}
    for name,sha in expected.items():
        if name.startswith('bleachmod-'):continue
        if digest(source/'mods'/name)!=sha:raise ValueError(f'Changed source mod: {name}')
    folder=(ROOT/'run'/f'manual-{args.profile}' if args.manual else
            ROOT/'build/visual-lab/run-benihime-qa'/f'v17-{args.profile}-{args.case}-{time.time_ns()}')
    folder.mkdir(parents=True,exist_ok=args.manual)
    for name in ['mods','config','defaultconfigs','resourcepacks','shaderpacks']:
        if (source/name).exists() and (name=='mods' or not (folder/name).exists()):
            shutil.copytree(source/name,folder/name,dirs_exist_ok=args.manual)
    jar=ROOT/'build/libs/bleachmod-0.2.0.jar'
    shutil.copy2(jar,folder/'mods'/jar.name)
    if not (folder/'options.txt').exists():shutil.copy2(source/'options.txt',folder/'options.txt')
    flags={'packagedRyujinQa':True,'ryujinBankaiQa':True,'benihimeQa':True,
           'cinematicQaFast':True,'qaAutoExit':True,'ryujinV14Pilot':True,
           'ryujinContinuousSolar':True,'ryujinShaderComposite':args.profile=='integrado',
           'ryujinBankaiQaCase':args.case,'ryujinFireDetail':'HIGH','ryujinQaVideo':args.record,
           'ryujinQaReload':args.reload,'ryujinQaMusicProbe':True,'ryujinQaAngle':args.angle,
           'ryujinQaObserverDistance':args.observer_distance,
           'ryujinQaCancelTick':args.cancel_tick}
    flags.update(qaNoScreenshots=args.no_screenshots,ryujinLegacySkull=args.legacy_skull)
    flags.update(ryujinSkullFlowOff=args.no_skull_flow,ryujinSkullVeilOff=args.no_skull_veil)
    if args.manual:
        # These are presentation pilots, not test/bootstrap/automatic release flags.
        flags={'ryujinV14Pilot':True,'ryujinContinuousSolar':True,
               'ryujinShaderComposite':args.profile=='integrado','ryujinFireDetail':'HIGH'}
    env=os.environ.copy()
    if args.record:
        from imageio_ffmpeg import get_ffmpeg_exe
        flags['qaFfmpeg']=get_ffmpeg_exe()
        config=folder/'alsoft.ini'
        config.write_text('[general]\ndrivers = wave\n[wave]\nfile = '+(folder/'engine.wav').as_posix()+'\n',encoding='utf-8')
        env.update(ALSOFT_DRIVERS='wave',ALSOFT_CONF=str(config))
    java=Path('C:/Program Files/Eclipse Adoptium/jdk-17.0.20.101-hotspot/bin/java.exe')
    options=mll.utils.generate_test_options()
    options.update(username='VisualLabQA',uuid='91854967b654458899875257ec7292bd',
        gameDirectory=str(folder),executablePath=str(java),customResolution=True,
        resolutionWidth='1280',resolutionHeight='720',launcherName='BleachVisualLab',
        jvmArguments=['-Xms512M','-Xmx4G',*(f'-Dbleachmod.{k}={str(v).lower() if isinstance(v,bool) else v}' for k,v in flags.items())])
    command=mll.command.get_minecraft_command('1.20.1-forge-47.4.10',LIBRARY/'minecraft',options)
    manifest={'profile':args.profile,'mode':'manual' if args.manual else 'automated','case':None if args.manual else args.case,'source':str(source),
              'runtime_library':str(LIBRARY/'minecraft'),'jar_sha256':digest(jar),'flags':flags,
              'mods':{p.name:digest(p) for p in (folder/'mods').glob('*.jar')}}
    path=folder/'profile-manifest.json'
    path.write_text(json.dumps(manifest,indent=2),encoding='utf-8')
    print(f'{"Manual profile" if args.manual else "QA sandbox"}: {folder}',flush=True)
    if args.prepare_only:
        print('Profile prepared; Minecraft was not started.',flush=True)
        return 0
    started=time.monotonic()
    with (folder/'console.log').open('w',encoding='utf-8') as output:
        result=subprocess.run(command,cwd=folder,env=env,stdout=output,stderr=subprocess.STDOUT,
                              creationflags=subprocess.CREATE_NO_WINDOW,
                              timeout=None if args.manual else (850 if args.case==-1 else 240))
    if args.manual:
        manifest.update(exit=result.returncode,seconds=round(time.monotonic()-started,2))
        path.write_text(json.dumps(manifest,indent=2),encoding='utf-8')
        return result.returncode
    log=(folder/'console.log').read_text(encoding='utf-8',errors='replace')
    manifest.update(exit=result.returncode,seconds=round(time.monotonic()-started,2),
                    completed=log.count('Ryujin Bankai QA completed'),
                    sound_engine_started='Sound engine started' in log,
                    sound_failed='Failed to open OpenAL device' in log,
                    audio_captured=(folder/'engine.wav').exists() and (folder/'engine.wav').stat().st_size>44)
    path.write_text(json.dumps(manifest,indent=2),encoding='utf-8')
    print(json.dumps({k:manifest[k] for k in ['exit','seconds','completed']}),flush=True)
    return 0 if result.returncode==0 and manifest['completed']==(15 if args.case==-1 else 1) and not manifest['sound_failed'] and (not args.record or manifest['audio_captured']) else 1


if __name__=='__main__':raise SystemExit(main())
