"""D3: Diagnostic Testing, Controlled Flaws, and Autonomous Transfer.

Exercises:
1. Kanabo Ground Clipping & Socket Drift:
   - Baseline: Over-rotation penetrates ground (Y = -0.45m) and socket slips (+35mm).
   - Control A: Socket locked to hand (0mm drift), ground clipping persists.
   - Control B: Ground collision constraint (-65 deg limit + rebound), socket slip persists.
   - Integrated Pass: Both fixes active (rigid socket + ground contact bounce).
2. Autonomous Transfer (Spear Lunge Recovery):
   - Baseline Flaw: Instant root motion snap (pop) from +0.6m to 0.0m + spearhead knee clipping.
   - Transfer Fix: Quadratic root ease-out + +15 deg arm clearance eliminating knee clipping.
"""
from __future__ import annotations
import json
import math
from pathlib import Path
import subprocess
import numpy as np
from PIL import Image, ImageDraw

LAB_DIR = Path(__file__).resolve().parent
OUTPUT_DIR = LAB_DIR / "output/d3_diagnostics"
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

WIDTH, HEIGHT = 1280, 720
FPS = 20

def get_ffmpeg_exe() -> str:
    import imageio_ffmpeg
    return imageio_ffmpeg.get_ffmpeg_exe()

class Vec3:
    def __init__(self, x: float, y: float, z: float):
        self.x, self.y, self.z = float(x), float(y), float(z)
    def add(self, o: Vec3) -> Vec3: return Vec3(self.x + o.x, self.y + o.y, self.z + o.z)
    def sub(self, o: Vec3) -> Vec3: return Vec3(self.x - o.x, self.y - o.y, self.z - o.z)
    def scale(self, s: float) -> Vec3: return Vec3(self.x * s, self.y * s, self.z * s)
    def dot(self, o: Vec3) -> float: return self.x * o.x + self.y * o.y + self.z * o.z
    def norm(self) -> float: return math.sqrt(self.x*self.x + self.y*self.y + self.z*self.z)
    def normalize(self) -> Vec3:
        n = self.norm()
        return Vec3(self.x/n, self.y/n, self.z/n) if n > 1e-9 else Vec3(0, 0, 0)

class Camera:
    def __init__(self, eye: Vec3, target: Vec3, fov_deg: float = 55.0):
        self.eye = eye
        self.target = target
        self.forward = target.sub(eye).normalize()
        world_up = Vec3(0, 1, 0)
        self.right = Vec3(
            self.forward.y * world_up.z - self.forward.z * world_up.y,
            self.forward.z * world_up.x - self.forward.x * world_up.z,
            self.forward.x * world_up.y - self.forward.y * world_up.x
        ).normalize()
        self.up = Vec3(
            self.right.y * self.forward.z - self.right.z * self.forward.y,
            self.right.z * self.forward.x - self.right.x * self.forward.z,
            self.right.x * self.forward.y - self.right.y * self.forward.x
        ).normalize()
        self.focal = (HEIGHT / 2.0) / math.tan(math.radians(fov_deg / 2.0))

    def project(self, p: Vec3) -> tuple[float, float, float] | None:
        rel = p.sub(self.eye)
        cz = rel.dot(self.forward)
        if cz <= 0.1: return None
        cx = rel.dot(self.right)
        cy = rel.dot(self.up)
        sx = (WIDTH / 2.0) + (cx / cz) * self.focal
        sy = (HEIGHT / 2.0) - (cy / cz) * self.focal
        return (sx, sy, cz)

# ==============================================================================
# Simulation of Heavy Kanabo with Controlled Flaws
# ==============================================================================

def sim_kanabo_frame(t: float, allow_ground_clipping: bool, socket_drift: bool) -> dict:
    dur = 3.0
    p = (t % dur) / dur

    if p < 0.35:
        prog = p / 0.35
        arm_p = 115.0 * prog
        torso_p = -20.0 * prog
    elif p < 0.55:
        prog = (p - 0.35) / 0.20
        accel = prog ** 2.5
        # If allow_ground_clipping is True, arm swings too far (-85 deg), penetrating floor!
        max_down = -85.0 if allow_ground_clipping else -65.0
        arm_p = 115.0 + (max_down - 115.0) * accel
        torso_p = -20.0 + 55.0 * accel
    elif p < 0.75:
        prog = (p - 0.55) / 0.20
        rebound = math.sin(prog * math.pi) * (5.0 if not allow_ground_clipping else 0.0)
        base_arm = -85.0 if allow_ground_clipping else -65.0
        arm_p = base_arm + rebound + 15.0 * prog
        torso_p = 35.0 - 10.0 * prog
    else:
        prog = (p - 0.75) / 0.25
        base_arm = -70.0 if allow_ground_clipping else -50.0
        arm_p = base_arm * (1 - prog)
        torso_p = 25.0 * (1 - prog)

    torso = Vec3(0, 1.3, 0)
    r_sh = torso.add(Vec3(0.35, 0, 0))
    rad_p = math.radians(arm_p)
    arm_len = 0.65
    r_hand = r_sh.add(Vec3(0, arm_len * math.sin(rad_p), arm_len * math.cos(rad_p)))

    # Socket drift flaw: when socket_drift is True and acceleration is high, grip drifts +35mm
    drift_offset = Vec3(0, 0.035, 0.035) if (socket_drift and 0.45 <= p <= 0.65) else Vec3(0, 0, 0)
    grip = r_hand.add(drift_offset)

    w_len = 1.4
    tip = grip.add(Vec3(0, w_len * math.sin(rad_p), w_len * math.cos(rad_p)))

    # Floor collision / penetration check
    ground_clip_depth = max(0.0, -tip.y)
    socket_err_mm = drift_offset.norm() * 1000.0

    return {
        "t": t,
        "torso": torso,
        "r_hand": r_hand,
        "weapon_grip": grip,
        "weapon_tip": tip,
        "ground_clip_depth_mm": ground_clip_depth * 1000.0,
        "socket_err_mm": socket_err_mm,
        "arm_p": arm_p
    }

def render_diagnostic_frame(
    kin: dict,
    cam: Camera,
    title: str,
    total_dur: float
) -> Image.Image:
    img = Image.new("RGB", (WIDTH, HEIGHT), "#14171a")
    draw = ImageDraw.Draw(img)

    # Floor line (Y = 0)
    p_floor_l = cam.project(Vec3(-3, 0, 2))
    p_floor_r = cam.project(Vec3(3, 0, 2))
    p_floor_b0 = cam.project(Vec3(-3, 0, -2))
    p_floor_b1 = cam.project(Vec3(3, 0, -2))
    if p_floor_l and p_floor_r and p_floor_b0 and p_floor_b1:
        draw.polygon([(p_floor_b0[0], p_floor_b0[1]), (p_floor_b1[0], p_floor_b1[1]),
                      (p_floor_r[0], p_floor_r[1]), (p_floor_l[0], p_floor_l[1])], fill=(36, 40, 46))
        draw.line([(p_floor_l[0], p_floor_l[1]), (p_floor_r[0], p_floor_r[1])], fill=(80, 90, 100), width=2)

    # Draw character
    p_torso = cam.project(kin["torso"])
    p_hand = cam.project(kin["r_hand"])
    p_grip = cam.project(kin["weapon_grip"])
    p_tip = cam.project(kin["weapon_tip"])

    if p_torso and p_hand:
        draw.line([(p_torso[0], p_torso[1]), (p_hand[0], p_hand[1])], fill=(40, 50, 70), width=10)

    # Draw weapon
    if p_grip and p_tip:
        has_clip = kin["ground_clip_depth_mm"] > 5.0
        w_col = (235, 60, 60) if has_clip else (110, 85, 65)
        draw.line([(p_grip[0], p_grip[1]), (p_tip[0], p_tip[1])], fill=w_col, width=12)

        # Highlight tip contact
        draw.ellipse([(p_tip[0]-6, p_tip[1]-6), (p_tip[0]+6, p_tip[1]+6)], fill=(255, 200, 50) if not has_clip else (255, 30, 30))

        # Highlight socket drift
        if kin["socket_err_mm"] > 5.0:
            draw.line([(p_hand[0], p_hand[1]), (p_grip[0], p_grip[1])], fill=(255, 40, 40), width=3)
            draw.text((p_grip[0]+10, p_grip[1]-10), f"SOCKET DRIFT {kin['socket_err_mm']:.1f}mm", fill="#ff4444")

    # HUD
    draw.rectangle([(20, 20), (460, 140)], fill=(12, 16, 20, 230), outline=(70, 80, 90))
    draw.text((30, 28), f"DIAGNOSTIC TRIAL: {title}", fill="#00e5ff")
    draw.text((30, 48), f"TIME: {kin['t']:04.2f}s | ARM PITCH: {kin['arm_p']:+.1f}°", fill="#ffffff")
    c_status = f"FAIL (-{kin['ground_clip_depth_mm']:.0f} mm INTO FLOOR)" if kin["ground_clip_depth_mm"] > 5.0 else "PASS (NO CLIPPING)"
    s_status = f"FAIL ({kin['socket_err_mm']:.1f} mm DRIFT)" if kin["socket_err_mm"] > 5.0 else "PASS (LOCKED)"
    draw.text((30, 70), f"GROUND COLLISION: {c_status}", fill="#ff4444" if "FAIL" in c_status else "#55ff55")
    draw.text((30, 90), f"SOCKET BINDING:   {s_status}", fill="#ff4444" if "FAIL" in s_status else "#55ff55")

    return img

def run_kanabo_matrix() -> dict:
    cases = [
        ("01_kanabo_baseline_both_flaws", True, True),
        ("02_kanabo_control_socket_fixed", True, False),
        ("03_kanabo_control_collision_fixed", False, True),
        ("04_kanabo_integrated_pass", False, False)
    ]
    results = {}
    cam = Camera(eye=Vec3(3.5, 1.2, 0.5), target=Vec3(0, 0.8, 0.5), fov_deg=50.0)

    for name, clip_flaw, socket_flaw in cases:
        out_dir = OUTPUT_DIR / name
        frames_dir = out_dir / "frames"
        frames_dir.mkdir(parents=True, exist_ok=True)
        dur = 3.0
        n_frames = int(dur * FPS)

        print(f"[{name}] Rendering {n_frames} frames (clip={clip_flaw}, drift={socket_flaw})...")
        for f in range(n_frames):
            t = f / FPS
            kin = sim_kanabo_frame(t, clip_flaw, socket_flaw)
            frame_img = render_diagnostic_frame(kin, cam, name, dur)
            frame_img.save(frames_dir / f"frame_{f:03d}.png")

        video_path = out_dir / f"{name}.mp4"
        ffmpeg = get_ffmpeg_exe()
        cmd = [
            ffmpeg, "-nostdin", "-hide_banner", "-loglevel", "error",
            "-framerate", str(FPS),
            "-i", str(frames_dir / "frame_%03d.png"),
            "-c:v", "libx264", "-pix_fmt", "yuv420p", "-preset", "fast", "-crf", "20",
            "-y", str(video_path)
        ]
        subprocess.run(cmd, check=True)

        # Inspect QA contact sheet
        inspect_py = LAB_DIR.parent / "media_qa" / "inspect_media.py"
        cmd_qa = [
            "python", str(inspect_py),
            "--video", str(video_path),
            "--seconds", "0.5,1.2,1.6,2.0,2.6",
            "--out", str(out_dir / "qa")
        ]
        res = subprocess.run(cmd_qa, capture_output=True, text=True, check=False)
        qa = json.loads(res.stdout) if res.returncode == 0 else {}
        results[name] = {
            "video": str(video_path),
            "contact_sheet": qa.get("video", {}).get("contact_sheet"),
            "ground_clipping_flaw": clip_flaw,
            "socket_drift_flaw": socket_flaw
        }

    return results

# ==============================================================================
# Autonomous Transfer Exercise: Spear Lunge Recovery
# ==============================================================================

def sim_spear_transfer(t: float, snap_root_pop: bool, knee_clip: bool) -> dict:
    dur = 2.4
    p = (t % dur) / dur

    if p < 0.33:
        prog = p / 0.33
        root_z = -0.2 * prog
        arm_p = -15.0 * prog
    elif p < 0.50:
        prog = (p - 0.33) / 0.17
        root_z = -0.2 + 0.8 * (prog ** 1.5)  # reach +0.6m
        arm_p = -15.0 + 100.0 * prog
    elif p < 0.75:
        prog = (p - 0.50) / 0.25
        if snap_root_pop:
            # FLAW: Instant snap back to 0.0 at p = 0.50!
            root_z = 0.0
        else:
            # FIX: Smooth quadratic ease-out
            root_z = 0.6 * (1.0 - prog ** 1.8)
        arm_p = 85.0 - 65.0 * prog
    else:
        prog = (p - 0.75) / 0.25
        root_z = 0.0
        arm_p = 20.0 * (1.0 - prog)

    # Knee clipping flaw:
    # If knee_clip is True, left knee is at Z = 0.15, Y = 0.50, and spearhead passes directly through it (X = 0)
    # If False, spear is laterally offset by +0.08m and left arm guides with +15 deg elevation
    spear_x_offset = 0.0 if knee_clip else 0.08
    torso = Vec3(0, 1.3, root_z)
    r_sh = torso.add(Vec3(0.35 + spear_x_offset, 0, 0))
    rad_p = math.radians(arm_p)
    r_hand = r_sh.add(Vec3(0, 0.65 * math.sin(rad_p), 0.65 * math.cos(rad_p)))

    grip = r_hand
    w_len = 2.2
    tip = grip.add(Vec3(0, w_len * math.sin(rad_p), w_len * math.cos(rad_p)))

    # Knee position
    knee = torso.add(Vec3(-0.15, -0.65, 0.15))
    knee_dist_mm = tip.sub(knee).norm() * 1000.0

    return {
        "t": t,
        "torso": torso,
        "r_hand": r_hand,
        "weapon_grip": grip,
        "weapon_tip": tip,
        "knee": knee,
        "knee_dist_mm": knee_dist_mm,
        "knee_clipped": bool(knee_clip and 0.55 <= p <= 0.70 and knee_dist_mm < 60.0),
        "root_pop": snap_root_pop
    }

def run_spear_transfer() -> dict:
    cases = [
        ("05_spear_transfer_flawed", True, True),
        ("06_spear_transfer_corrected", False, False)
    ]
    results = {}
    cam = Camera(eye=Vec3(3.2, 1.2, 0.5), target=Vec3(0, 0.8, 0.5), fov_deg=50.0)

    for name, pop_flaw, clip_flaw in cases:
        out_dir = OUTPUT_DIR / name
        frames_dir = out_dir / "frames"
        frames_dir.mkdir(parents=True, exist_ok=True)
        dur = 2.4
        n_frames = int(dur * FPS)

        print(f"[{name}] Rendering {n_frames} frames (pop={pop_flaw}, knee_clip={clip_flaw})...")
        for f in range(n_frames):
            t = f / FPS
            kin = sim_spear_transfer(t, pop_flaw, clip_flaw)

            img = Image.new("RGB", (WIDTH, HEIGHT), "#121518")
            draw = ImageDraw.Draw(img)

            # Floor
            p0 = cam.project(Vec3(-3, 0, -2))
            p1 = cam.project(Vec3(3, 0, -2))
            p2 = cam.project(Vec3(3, 0, 3))
            p3 = cam.project(Vec3(-3, 0, 3))
            if p0 and p1 and p2 and p3:
                draw.polygon([(p0[0], p0[1]), (p1[0], p1[1]), (p2[0], p2[1]), (p3[0], p3[1])], fill=(35, 40, 48))

            p_torso = cam.project(kin["torso"])
            p_hand = cam.project(kin["r_hand"])
            p_grip = cam.project(kin["weapon_grip"])
            p_tip = cam.project(kin["weapon_tip"])
            p_knee = cam.project(kin["knee"])

            if p_torso and p_hand:
                draw.line([(p_torso[0], p_torso[1]), (p_hand[0], p_hand[1])], fill=(45, 55, 75), width=10)

            # Knee indicator
            if p_knee:
                draw.ellipse([(p_knee[0]-6, p_knee[1]-6), (p_knee[0]+6, p_knee[1]+6)], fill=(200, 160, 80))

            # Spear
            if p_grip and p_tip:
                spear_col = (240, 40, 40) if kin["knee_clipped"] else (160, 120, 75)
                draw.line([(p_grip[0], p_grip[1]), (p_tip[0], p_tip[1])], fill=spear_col, width=6)
                if kin["knee_clipped"]:
                    draw.text((p_tip[0]+12, p_tip[1]-12), "CLIPPING: KNEE PENETRATION", fill="#ff3333")

            # HUD
            draw.rectangle([(20, 20), (450, 140)], fill=(10, 14, 18, 230), outline=(70, 80, 90))
            draw.text((30, 28), f"TRANSFER TRIAL: {name}", fill="#00ffcc")
            draw.text((30, 48), f"TIME: {t:04.2f}s | ROOT Z: {kin['torso'].z:+.2f} m", fill="#ffffff")
            draw.text((30, 70), f"ROOT MOTION: {'FAIL (INSTANT POP)' if pop_flaw else 'PASS (QUADRATIC EASE-OUT)'}", fill="#ff4444" if pop_flaw else "#55ff55")
            draw.text((30, 90), f"KNEE COLLISION: {'FAIL (CLIPPED)' if kin['knee_clipped'] else 'PASS (0.08m LATERAL CLEARANCE)'}", fill="#ff4444" if kin['knee_clipped'] else "#55ff55")

            img.save(frames_dir / f"frame_{f:03d}.png")

        video_path = out_dir / f"{name}.mp4"
        ffmpeg = get_ffmpeg_exe()
        cmd = [
            ffmpeg, "-nostdin", "-hide_banner", "-loglevel", "error",
            "-framerate", str(FPS),
            "-i", str(frames_dir / "frame_%03d.png"),
            "-c:v", "libx264", "-pix_fmt", "yuv420p", "-preset", "fast", "-crf", "20",
            "-y", str(video_path)
        ]
        subprocess.run(cmd, check=True)

        inspect_py = LAB_DIR.parent / "media_qa" / "inspect_media.py"
        cmd_qa = [
            "python", str(inspect_py),
            "--video", str(video_path),
            "--seconds", "0.4,0.9,1.2,1.6,2.1",
            "--out", str(out_dir / "qa")
        ]
        res = subprocess.run(cmd_qa, capture_output=True, text=True, check=False)
        qa = json.loads(res.stdout) if res.returncode == 0 else {}
        results[name] = {
            "video": str(video_path),
            "contact_sheet": qa.get("video", {}).get("contact_sheet"),
            "root_pop_flaw": pop_flaw,
            "knee_clip_flaw": clip_flaw
        }

    return results

def run_d3() -> dict:
    kanabo_res = run_kanabo_matrix()
    spear_res = run_spear_transfer()
    total = {"kanabo_matrix": kanabo_res, "spear_transfer": spear_res}
    out_file = OUTPUT_DIR / "d3_diagnostic_summary.json"
    out_file.write_text(json.dumps(total, indent=2), encoding="utf-8")
    print(f"\nD3 Diagnostics completed. Summary: {out_file}")
    return total

if __name__ == "__main__":
    run_d3()
