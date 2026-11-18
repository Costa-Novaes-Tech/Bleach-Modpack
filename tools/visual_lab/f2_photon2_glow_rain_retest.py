#!/usr/bin/env python3
"""Focused F2 rainy-scene visibility retest; uses existing isolated FX and a new world/output."""
from __future__ import annotations
import hashlib,json,shutil,subprocess,threading,time,sys
from pathlib import Path
sys.path.insert(0,str(Path(__file__).resolve().parent))
import f2_photon2_runtime_capture as base
OUT=base.ROOT/"Docs"/"poderes"/"qa"/"antigravity"/"f"/"rodada-20261116-glow-rain-retest"/"capture"
SHOTS=OUT/"framebuffer"
WORLD="F2-Photon2-GlowRainRetest-20261116"

def run():
 OUT.mkdir(parents=True,exist_ok=True); SHOTS.mkdir(parents=True,exist_ok=True)
 if any(SHOTS.glob("*.png")): raise RuntimeError(f"Refusing to overwrite {SHOTS}")
 events=[]
 def ev(kind,**kw):
  row={"t_wall":round(time.time(),3),"kind":kind,**kw};events.append(row);print("[F2-RAIN-RETEST]",json.dumps(row,ensure_ascii=False),flush=True)
 base.WORLD=WORLD;base.PROFILE.mkdir(parents=True,exist_ok=True);base.ensure_options_txt();base.create_world_1211(ev)
 logf=open(OUT/"client_console.log","w",encoding="utf-8");proc=subprocess.Popen(base.launch_mc(),cwd=str(base.PROFILE),stdout=logf,stderr=subprocess.STDOUT)
 ev("client_launched",pid=proc.pid,world=WORLD,profile=str(base.PROFILE),version=base.VERSION_ID)
 stop=threading.Event();sampler=None;hwnd=None
 def cmd(c,l):base.cmd(hwnd,c,l,proc.pid,ev)
 def shot(l):base.shot(hwnd,SHOTS,l,proc.pid,ev)
 def fx(style,source,action,pos):
  if action=="on":cmd(f"/photon fx photon:fx_f2_glow_{style}_{source} block {pos}",f"{action}_{style}_{source}")
  else:cmd(f"/photon fx remove block {pos} true",f"{action}_{style}_{source}")
 try:
  t=time.time();joined=False
  while time.time()-t<240:
   time.sleep(2)
   if proc.poll() is not None:ev("early_exit",code=proc.returncode);return 1
   if "joined the game" in (OUT/"client_console.log").read_text(encoding="utf-8",errors="replace"):joined=True;break
  if not joined:ev("join_timeout");return 1
  time.sleep(6);hwnd,title=base.find_window(proc.pid);ev("window",hwnd=hwnd,title=title)
  if not hwnd:return 1
  base.verify_hwnd(hwnd,proc.pid);sampler=base.start_pid_sampler(proc.pid,OUT/"process_metrics.csv",stop)
  setup=["/gamemode creative @p","/time set 12500","/weather rain","/gamerule doDaylightCycle false","/gamerule doWeatherCycle false","/gamerule doMobSpawning false","/kill @e[type=!minecraft:player]","/fill 20 -61 -6 34 -61 6 minecraft:stone_bricks","/fill 20 -60 -6 34 -50 6 minecraft:air","/fill 32 -60 -5 32 -55 5 minecraft:white_concrete","/setblock 27 -60 -2 minecraft:oak_fence","/setblock 27 -60 2 minecraft:oak_fence","/photon_client clear_client_fx_cache","/tp @p 22.5 -59.0 0.5 -88 10"]
  for i,c in enumerate(setup):cmd(c,f"setup_{i:02d}")
  time.sleep(1.5);shot("rain_baseline_off")
  cmd("/setblock 27 -59 -2 minecraft:torch","vanilla_torch_on");cmd("/setblock 27 -59 2 minecraft:soul_lantern","vanilla_lantern_on");time.sleep(1.5);shot("rain_vanilla_reference")
  cmd("/setblock 27 -59 -2 minecraft:air","vanilla_torch_off");cmd("/setblock 27 -59 2 minecraft:air","vanilla_lantern_off")
  for style in ("restrained","cinematic"):
   fx(style,"torch","on","27 -59 -2");fx(style,"soul_lantern","on","27 -59 2");time.sleep(2.0);shot(f"rain_{style}_photon_pair")
   fx(style,"torch","off","27 -59 -2");fx(style,"soul_lantern","off","27 -59 2");time.sleep(1.0);shot(f"rain_{style}_after_cleanup")
 except base.Guard as g:ev("input_aborted",reason=str(g));return 1
 finally:
  stop.set()
  if sampler is not None:sampler.join(timeout=3)
  if hwnd and proc.poll() is None:
   try:base.verify_hwnd(hwnd,proc.pid);base.user32.PostMessageW(hwnd,base.WM_CLOSE,0,0);proc.wait(timeout=25)
   except Exception:
    if proc.poll() is None:proc.terminate()
  elif proc.poll() is None:proc.terminate()
  if proc.poll() is None:
   try:proc.wait(timeout=15)
   except subprocess.TimeoutExpired:proc.kill()
  ev("client_stopped",code=proc.returncode);logf.close()
  latest=base.PROFILE/"logs"/"latest.log"
  if latest.exists():shutil.copy2(latest,OUT/"mc_latest.log")
  (OUT/"events.json").write_text(json.dumps(events,indent=2,ensure_ascii=False),encoding="utf-8")
 log=(OUT/"mc_latest.log").read_text(encoding="utf-8",errors="replace") if (OUT/"mc_latest.log").exists() else ""
 errors=[x for x in log.splitlines() if "Failed to load fx" in x or "Exception while loading" in x]
 from PIL import Image
 shots={}
 for p in sorted(SHOTS.glob("*.png")):
  with Image.open(p) as im:shots[p.name]={"sha256":hashlib.sha256(p.read_bytes()).hexdigest(),"size":list(im.size)}
 result={"world":WORLD,"profile":str(base.PROFILE),"process_exit_code":proc.returncode,"fx_load_errors_count":len(errors),"fx_load_errors":errors,"screenshots":shots,"fps_or_frametime_measured":False}
 (OUT/"rain_retest_summary.json").write_text(json.dumps(result,indent=2,ensure_ascii=False),encoding="utf-8")
 print("[F2-RAIN-RETEST-DONE]",json.dumps({"exit":proc.returncode,"errors":len(errors),"shots":len(shots)}),flush=True)
 return 0 if proc.returncode==0 and not errors and len(shots)>=5 else 1
if __name__=="__main__":raise SystemExit(run())
