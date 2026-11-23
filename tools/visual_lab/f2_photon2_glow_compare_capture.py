#!/usr/bin/env python3
"""Capture controlled Photon 2 glow comparisons in an isolated NeoForge profile/world."""
from __future__ import annotations
import hashlib, json, shutil, subprocess, threading, time, sys
from pathlib import Path
sys.path.insert(0, str(Path(__file__).resolve().parent))
import f2_photon2_runtime_capture as base

ROUND = base.ROOT / "Docs" / "poderes" / "qa" / "antigravity" / "f" / "rodada-20261116-glow-compare"
OUT = ROUND / "f2_glow_compare"
SHOTS = OUT / "framebuffer"
WORLD = "F2-Photon2-GlowCompare-20261116"
STYLES = ("restrained", "cinematic")
SOURCES = ("torch", "lantern", "soul_lantern")

def fxid(style, source):
    return f"photon:fx_f2_glow_{style}_{source}"

def run():
    OUT.mkdir(parents=True, exist_ok=True); SHOTS.mkdir(parents=True, exist_ok=True)
    # This is a new output directory; refuse to erase evidence if rerun.
    if any(SHOTS.glob("*.png")):
        raise RuntimeError(f"Refusing to overwrite captures in {SHOTS}; archive/move the prior run first.")
    events=[]
    def ev(kind, **kw):
        rec={"t_wall":round(time.time(),3),"kind":kind,**kw}; events.append(rec)
        print("[F2-GLOW-COMPARE]",json.dumps(rec,ensure_ascii=False),flush=True)
    base.WORLD=WORLD; base.PROFILE.mkdir(parents=True,exist_ok=True); base.ensure_options_txt(); base.create_world_1211(ev)
    cmd=base.launch_mc(); console=OUT/"client_console.log"
    logf=open(console,"w",encoding="utf-8")
    proc=subprocess.Popen(cmd,cwd=str(base.PROFILE),stdout=logf,stderr=subprocess.STDOUT)
    ev("client_launched",pid=proc.pid,java=base.JAVA,version=base.VERSION_ID,profile=str(base.PROFILE),world=WORLD)
    stop=threading.Event(); sampler=None; hwnd=None
    def command(text,label): base.cmd(hwnd,text,label,proc.pid,ev)
    def shot(label):
        p=base.shot(hwnd,SHOTS,label,proc.pid,ev)
        return p
    def activate(style, source, pos):
        command(f"/photon fx {fxid(style,source)} block {pos}",f"on_{style}_{source}")
    def remove(style, source, pos):
        command(f"/photon fx remove block {pos} true",f"off_{style}_{source}")
    try:
        start=time.time(); joined=False
        while time.time()-start<240:
            time.sleep(2)
            if proc.poll() is not None: ev("client_exited_early",code=proc.returncode); return 1
            if "joined the game" in console.read_text(encoding="utf-8",errors="replace"):
                joined=True; break
        if not joined: ev("join_timeout"); return 1
        ev("world_joined",seconds=round(time.time()-start,1))
        time.sleep(6); hwnd,title=base.find_window(proc.pid); ev("window",hwnd=hwnd,title=title,pid=proc.pid)
        if not hwnd: return 1
        base.verify_hwnd(hwnd,proc.pid); sampler=base.start_pid_sampler(proc.pid,OUT/"process_metrics.csv",stop)
        setup=["/gamemode creative @p","/time set 18000","/weather clear","/gamerule doDaylightCycle false","/gamerule doMobSpawning false","/kill @e[type=!minecraft:player]","/fill -6 -61 -7 9 -52 7 minecraft:obsidian hollow","/fill -5 -60 -6 8 -53 6 minecraft:air","/fill -5 -61 -5 8 -61 5 minecraft:white_concrete","/fill 8 -60 -5 8 -53 5 minecraft:stone_bricks","/setblock 2 -60 -3 minecraft:oak_fence","/setblock 2 -60 1 minecraft:oak_fence","/setblock 5 -60 -1 minecraft:oak_fence","/fill 20 -61 -6 34 -61 6 minecraft:stone_bricks","/fill 20 -60 -6 34 -50 6 minecraft:air","/fill 32 -60 -5 32 -55 5 minecraft:white_concrete","/setblock 27 -60 -2 minecraft:oak_fence","/setblock 27 -60 2 minecraft:oak_fence","/photon_client clear_client_fx_cache"]
        for i,c in enumerate(setup): command(c,f"setup_{i:02d}")
        def hall(): command("/tp @p -3.5 -59.0 -0.5 -88 10","camera_hall")
        def yard(): command("/tp @p 22.5 -59.0 0.5 -88 10","camera_yard")
        hall(); time.sleep(0.7); shot("hall_dark_baseline")
        pos={"torch":"2 -59 -3","lantern":"2 -59 1","soul_lantern":"5 -59 -1"}
        # Individual and combined comparisons; each pair uses the same camera, world and conditions.
        for style in STYLES:
            activate(style,"torch",pos["torch"]); time.sleep(1.0); shot(f"hall_{style}_torch_only"); remove(style,"torch",pos["torch"]); time.sleep(0.4)
            activate(style,"soul_lantern",pos["soul_lantern"]); time.sleep(1.0); shot(f"hall_{style}_soul_lantern_only"); remove(style,"soul_lantern",pos["soul_lantern"]); time.sleep(0.4)
            for source in SOURCES: activate(style,source,pos[source])
            time.sleep(1.2); shot(f"hall_{style}_three_props_combined")
            # A bounded multi-light stress composition mirrors F2 scenarios (vanilla + props + trail).
            command("/setblock 0 -59 -4 minecraft:torch","multi_vanilla_torch")
            command("/setblock 0 -59 2 minecraft:lantern","multi_vanilla_lantern")
            command("/summon minecraft:armor_stand 1.5 -59.3 -2.0 {NoGravity:1b,Invulnerable:1b,ShowArms:1b,Tags:[\"f2_glow_trail\"]}","multi_trail_dummy")
            command("/photon fx photon:fx_f2_sword_trail_light entity @e[tag=f2_glow_trail,limit=1]","multi_trail_on")
            command('/data merge entity @e[tag=f2_glow_trail,limit=1] {Motion:[0.35d,0.06d,0.12d]}',"multi_trail_move")
            time.sleep(0.7); shot(f"hall_{style}_multi_light_conflict")
            command("/photon fx remove entity @e[tag=f2_glow_trail] true","multi_trail_off")
            command("/kill @e[tag=f2_glow_trail]","multi_trail_dummy_clear")
            command("/setblock 0 -59 -4 minecraft:air","multi_torch_clear"); command("/setblock 0 -59 2 minecraft:air","multi_lantern_clear")
            for source in SOURCES: remove(style,source,pos[source])
            time.sleep(0.8); shot(f"hall_{style}_post_cleanup")
        # Same paired prop set under daylight and dusk/rain to expose halo contrast against brighter backgrounds.
        for style in STYLES:
            command("/time set 6000","day_time"); command("/weather clear","day_weather"); yard()
            for source,at in (("torch","27 -59 -2"),("soul_lantern","27 -59 2")): activate(style,source,at)
            time.sleep(1.0); shot(f"day_{style}_two_props")
            remove(style,"torch","27 -59 -2"); remove(style,"soul_lantern","27 -59 2")
            command("/time set 12500","dusk_time"); command("/weather rain","dusk_rain")
            time.sleep(1.0); shot(f"dusk_rain_{style}_two_props")
            remove(style,"torch","27 -59 -2"); remove(style,"soul_lantern","27 -59 2")
        command("/weather clear","cleanup_weather"); command("/time set 18000","cleanup_night"); hall(); time.sleep(1.0); shot("hall_final_cleanup_baseline")
    except base.Guard as exc:
        ev("input_aborted",reason=str(exc)); return 1
    finally:
        stop.set()
        if sampler is not None: sampler.join(timeout=3)
        if hwnd and proc.poll() is None:
            try: base.verify_hwnd(hwnd,proc.pid); base.user32.PostMessageW(hwnd,base.WM_CLOSE,0,0); proc.wait(timeout=25)
            except Exception:
                if proc.poll() is None: proc.terminate()
        elif proc.poll() is None: proc.terminate()
        if proc.poll() is None:
            try: proc.wait(timeout=15)
            except subprocess.TimeoutExpired: proc.kill()
        ev("client_stopped",code=proc.returncode); logf.close()
        latest=base.PROFILE/"logs"/"latest.log"
        if latest.exists(): shutil.copy2(latest,OUT/"mc_latest.log")
        cfg=base.PROFILE/"config"/"photon-client.toml"
        if cfg.exists(): shutil.copy2(cfg,OUT/"photon-client.toml")
        (OUT/"events.json").write_text(json.dumps(events,indent=2,ensure_ascii=False),encoding="utf-8")
    log=(OUT/"mc_latest.log").read_text(encoding="utf-8",errors="replace") if (OUT/"mc_latest.log").exists() else ""
    errors=[ln for ln in log.splitlines() if "Failed to load fx" in ln or "Exception while loading" in ln]
    screenshots={}
    try:
        from PIL import Image
        for p in sorted(SHOTS.glob("*.png")):
            with Image.open(p) as im:
                rgb=im.convert("RGB"); px=list(rgb.getdata()); n=max(len(px),1)
                screenshots[p.name]={"sha256":hashlib.sha256(p.read_bytes()).hexdigest(),"bytes":p.stat().st_size,"size":list(im.size),"mean_rgb":[round(sum(c[i] for c in px)/n,2) for i in range(3)],"mean_luma":round(sum(.299*r+.587*g+.114*b for r,g,b in px)/n,3)}
    except Exception as exc: ev("image_analysis_error",error=repr(exc))
    summary={"scope":"NeoForge 1.21.1 + Photon 2.2.11 isolated profile; not evidence of Forge 1.20.1 compatibility", "out_dir":str(OUT),"world":WORLD,"process_exit_code":proc.returncode,"fx_load_errors_count":len(errors),"fx_load_errors":errors,"screenshot_count":len(screenshots),"screenshots":screenshots,"mean_rgb_luma_are_descriptive_only":True,"fps_or_frametime_measured":False,"flicker_assessment":"not verified by still images; requires time-series/video capture"}
    (OUT/"f2_glow_compare_summary.json").write_text(json.dumps(summary,indent=2,ensure_ascii=False),encoding="utf-8")
    print("[F2-GLOW-DONE]",json.dumps({"exit":proc.returncode,"fx_errors":len(errors),"shots":len(screenshots)},ensure_ascii=False),flush=True)
    return 0 if proc.returncode==0 and not errors and len(screenshots)>=13 else 1
if __name__=="__main__": raise SystemExit(run())
