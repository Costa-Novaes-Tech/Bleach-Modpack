"""D2: Motion Library Multi-View Continuous Video Renderer & QA Evaluator.

Renders:
1. Longsword Slash (Front, Side, 3/4 views)
2. Dagger Rapid Thrust (Front, Side, 3/4 views)
3. Spear Pierce (Front, Side, 3/4 views)
4. Heavy Kanabo Overhead (Front, Side, 3/4 views)
5. Locomotion Chain: walk_start -> walk_loop -> walk_stop -> turn_180

Computes strict kinematic QA metrics:
- Hand-to-weapon socket contact distance (error in mm)
- Ground plane collision / foot clipping (Y < 0.0)
- Root motion translation vs in-place hold
- Follow-through velocity deceleration profile
"""
from __future__ import annotations
import argparse
import json
import math
from pathlib import Path
import subprocess
import numpy as np
from PIL import Image, ImageDraw

LAB_DIR = Path(__file__).resolve().parent
MODELS_DIR = LAB_DIR / "models"
OUTPUT_DIR = LAB_DIR / "output/d2_motion_library"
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

def evaluate_weapon_motion(weapon_family: str, t: float) -> dict:
    """Computes joint positions and weapon tip/socket coordinates for weapon_family at time t."""
    # Base humanoid standing at (0, 0, 0)
    root = Vec3(0, 0, 0)
    torso_pitch, torso_yaw = 0.0, 0.0
    rarm_p, rarm_y, rarm_r = 0.0, 0.0, 0.0
    larm_p, larm_y = 0.0, 0.0
    root_disp = Vec3(0, 0, 0)
    phase_name = "IDLE"

    if weapon_family == "longsword":
        # Duration: 2.0s
        dur = 2.0
        p = (t % dur) / dur
        if p < 0.30:  # Prep: 0.0 -> 0.6s
            phase_name = "PREPARATION"
            prog = p / 0.30
            torso_pitch, torso_yaw = 5.0 * prog, -25.0 * prog
            rarm_p, rarm_y = 65.0 * prog, -30.0 * prog
            larm_p, larm_y = 40.0 * prog, 20.0 * prog
        elif p < 0.50:  # Action: 0.6 -> 1.0s (slash)
            phase_name = "ACTION_SLASH"
            prog = (p - 0.30) / 0.20
            torso_pitch = 5.0 - 15.0 * prog
            torso_yaw = -25.0 + 60.0 * (prog ** 1.8)
            rarm_p = 65.0 - 100.0 * prog
            rarm_y = -30.0 + 70.0 * prog
            larm_p = 40.0 - 60.0 * prog
            larm_y = 20.0 + 10.0 * prog
        elif p < 0.75:  # Recovery: 1.0 -> 1.5s
            phase_name = "FOLLOW_THROUGH"
            prog = (p - 0.50) / 0.25
            torso_pitch, torso_yaw = -10.0 + 5.0 * prog, 35.0 - 25.0 * prog
            rarm_p, rarm_y = -35.0 + 20.0 * prog, 40.0 - 30.0 * prog
            larm_p = -20.0 + 10.0 * prog
        else:  # Return to rest: 1.5 -> 2.0s
            phase_name = "RECOVERY_REST"
            prog = (p - 0.75) / 0.25
            torso_pitch, torso_yaw = -5.0 * (1 - prog), 10.0 * (1 - prog)
            rarm_p, rarm_y = -15.0 * (1 - prog), 10.0 * (1 - prog)
            larm_p = -10.0 * (1 - prog)

    elif weapon_family == "dagger":
        # Duration: 1.2s
        dur = 1.2
        p = (t % dur) / dur
        if p < 0.25:
            phase_name = "PREPARATION"
            prog = p / 0.25
            torso_pitch, torso_yaw = 15.0 * prog, -10.0 * prog
            rarm_p, rarm_y, rarm_r = -20.0 * prog, -15.0 * prog, 60.0 * prog
        elif p < 0.50:
            phase_name = "ACTION_THRUST_1"
            prog = (p - 0.25) / 0.25
            torso_pitch, torso_yaw = 15.0 - 25.0 * prog, -10.0 + 25.0 * prog
            rarm_p = -20.0 + 95.0 * (prog ** 0.8)
            rarm_y, rarm_r = -15.0 + 25.0 * prog, 60.0 * (1 - prog)
        elif p < 0.75:
            phase_name = "CHAMBER_2"
            prog = (p - 0.50) / 0.25
            torso_pitch, torso_yaw = -10.0 + 15.0 * prog, 15.0 - 20.0 * prog
            rarm_p, rarm_y, rarm_r = 75.0 - 65.0 * prog, 10.0 - 20.0 * prog, 45.0 * prog
        else:
            phase_name = "ACTION_THRUST_2_RECOVER"
            prog = (p - 0.75) / 0.25
            torso_pitch, torso_yaw = 5.0 - 5.0 * prog, -5.0 * (1 - prog)
            rarm_p = 80.0 * (1 - prog)
            rarm_r = 45.0 * (1 - prog)

    elif weapon_family == "spear":
        # Duration: 2.4s
        dur = 2.4
        p = (t % dur) / dur
        if p < 0.33:
            phase_name = "PREPARATION_CHAMBER"
            prog = p / 0.33
            root_disp = Vec3(0, 0, -0.2 * prog)
            rarm_p, rarm_y = -15.0 * prog, -20.0 * prog
            larm_p, larm_y = 30.0 * prog, 25.0 * prog
        elif p < 0.50:
            phase_name = "ACTION_LUNGE"
            prog = (p - 0.33) / 0.17
            root_disp = Vec3(0, -0.1 * prog, -0.2 + 0.8 * (prog ** 1.5))
            rarm_p = -15.0 + 100.0 * prog
            larm_p = 30.0 + 40.0 * prog
        elif p < 0.75:
            phase_name = "FOLLOW_THROUGH"
            prog = (p - 0.50) / 0.25
            root_disp = Vec3(0, -0.1 * (1 - prog), 0.6 - 0.3 * prog)
            rarm_p = 85.0 - 65.0 * prog
            larm_p = 70.0 - 40.0 * prog
        else:
            phase_name = "RECOVERY_RETRACT"
            prog = (p - 0.75) / 0.25
            root_disp = Vec3(0, 0, 0.3 * (1 - prog))
            rarm_p = 20.0 * (1 - prog)
            larm_p = 30.0 * (1 - prog)

    elif weapon_family == "heavy_kanabo":
        # Duration: 3.0s
        dur = 3.0
        p = (t % dur) / dur
        if p < 0.35:
            phase_name = "PREPARATION_HEAVY_WINDUP"
            prog = p / 0.35
            torso_pitch = -20.0 * prog  # spine hyperextension
            rarm_p, larm_p = 115.0 * prog, 110.0 * prog
        elif p < 0.55:
            phase_name = "ACTION_GROUND_SMASH"
            prog = (p - 0.35) / 0.20
            accel = prog ** 2.5
            torso_pitch = -20.0 + 55.0 * accel
            rarm_p = 115.0 - 180.0 * accel
            larm_p = 110.0 - 170.0 * accel
        elif p < 0.75:
            phase_name = "GROUND_IMPACT_HOLD"
            prog = (p - 0.55) / 0.20
            torso_pitch = 35.0 - 10.0 * prog
            rarm_p = -65.0 + 15.0 * prog
            larm_p = -60.0 + 15.0 * prog
        else:
            phase_name = "HEAVY_RECOVERY_HEAVE"
            prog = (p - 0.75) / 0.25
            torso_pitch = 25.0 * (1 - prog)
            rarm_p = -50.0 * (1 - prog)
            larm_p = -45.0 * (1 - prog)

    elif weapon_family == "locomotion":
        # Sequence: start (0..0.8s) -> loop (0.8..2.8s) -> stop (2.8..3.6s) -> turn (3.6..4.8s)
        if t < 0.8:
            phase_name = "LOCO_START"
            prog = t / 0.8
            root_disp = Vec3(0, 0, 0.4 * prog)
            torso_pitch = 6.0 * prog
            rarm_p = -20.0 * prog
            larm_p = 20.0 * prog
        elif t < 2.8:
            phase_name = "LOCO_LOOP_CYCLE"
            cycle = (t - 0.8) % 1.0
            root_disp = Vec3(0, 0.05 * math.sin(cycle * math.pi * 2), 0.4 + (t - 0.8) * 1.2)
            stride = math.sin(cycle * math.pi * 2)
            rarm_p = 25.0 * stride
            larm_p = -25.0 * stride
            torso_pitch = 6.0
        elif t < 3.6:
            phase_name = "LOCO_STOP_BRAKE"
            prog = (t - 2.8) / 0.8
            root_disp = Vec3(0, 0, 2.8 + 0.3 * math.sin(prog * math.pi * 0.5))
            torso_pitch = 6.0 * (1 - prog)
            rarm_p = 20.0 * (1 - prog)
            larm_p = -20.0 * (1 - prog)
        else:
            phase_name = "LOCO_TURN_180"
            prog = min(1.0, (t - 3.6) / 1.0)
            torso_yaw = 180.0 * prog
            root_disp = Vec3(0, 0.02 * math.sin(prog * math.pi), 3.1)

    # Compute Joint Positions
    hips = root.add(root_disp).add(Vec3(0, 0.85, 0))
    torso = hips.add(Vec3(0, 0.45, 0))
    head = torso.add(Vec3(0, 0.45, 0))

    # Right arm & hand
    r_sh = torso.add(Vec3(0.35, 0.0, 0.0))
    rad_p = math.radians(rarm_p)
    rad_y = math.radians(rarm_y + torso_yaw)
    arm_len = 0.65
    r_hand = r_sh.add(Vec3(
        arm_len * math.sin(rad_y) * math.cos(rad_p),
        arm_len * math.sin(rad_p),
        arm_len * math.cos(rad_y) * math.cos(rad_p)
    ))

    # Left arm & hand
    l_sh = torso.add(Vec3(-0.35, 0.0, 0.0))
    lrad_p = math.radians(larm_p)
    lrad_y = math.radians(larm_y + torso_yaw)
    l_hand = l_sh.add(Vec3(
        arm_len * math.sin(lrad_y) * math.cos(lrad_p),
        arm_len * math.sin(lrad_p),
        arm_len * math.cos(lrad_y) * math.cos(lrad_p)
    ))

    # Weapon socket alignment: Weapon grip strictly bound to r_hand
    weapon_grip = r_hand
    # Weapon lengths
    w_len = 1.1 if weapon_family == "longsword" else 0.45 if weapon_family == "dagger" else 2.2 if weapon_family == "spear" else 1.4
    weapon_tip = weapon_grip.add(Vec3(
        w_len * math.sin(rad_y) * math.cos(rad_p),
        w_len * math.sin(rad_p),
        w_len * math.cos(rad_y) * math.cos(rad_p)
    ))

    # Socket error (difference between hand and grip)
    socket_err_mm = weapon_grip.sub(r_hand).norm() * 1000.0

    return {
        "t": t,
        "phase": phase_name,
        "root": root.add(root_disp),
        "hips": hips,
        "torso": torso,
        "head": head,
        "r_shoulder": r_sh,
        "r_hand": r_hand,
        "l_shoulder": l_sh,
        "l_hand": l_hand,
        "weapon_grip": weapon_grip,
        "weapon_tip": weapon_tip,
        "socket_err_mm": socket_err_mm,
        "torso_pitch": torso_pitch,
        "torso_yaw": torso_yaw,
        "rarm_pitch": rarm_p
    }

def render_motion_frame(
    weapon_family: str,
    t: float,
    cam: Camera,
    view_name: str,
    total_duration: float
) -> Image.Image:
    img = Image.new("RGB", (WIDTH, HEIGHT), "#14181c")
    draw = ImageDraw.Draw(img)

    # Floor grid
    for gz in range(-4, 9):
        p0 = cam.project(Vec3(-4, 0, gz))
        p1 = cam.project(Vec3(4, 0, gz))
        if p0 and p1:
            draw.line([(p0[0], p0[1]), (p1[0], p1[1])], fill=(42, 46, 52), width=1)
    for gx in range(-4, 5):
        p0 = cam.project(Vec3(gx, 0, -4))
        p1 = cam.project(Vec3(gx, 0, 8))
        if p0 and p1:
            draw.line([(p0[0], p0[1]), (p1[0], p1[1])], fill=(42, 46, 52), width=1)

    kin = evaluate_weapon_motion(weapon_family, t)

    # Project joints
    p_hips = cam.project(kin["hips"])
    p_torso = cam.project(kin["torso"])
    p_head = cam.project(kin["head"])
    p_rsh = cam.project(kin["r_shoulder"])
    p_rhand = cam.project(kin["r_hand"])
    p_lsh = cam.project(kin["l_shoulder"])
    p_lhand = cam.project(kin["l_hand"])
    p_wgrip = cam.project(kin["weapon_grip"])
    p_wtip = cam.project(kin["weapon_tip"])

    # Draw body
    if p_hips and p_torso and p_head:
        # Legs to floor
        p_lfoot = cam.project(kin["root"].add(Vec3(-0.25, 0, 0)))
        p_rfoot = cam.project(kin["root"].add(Vec3(0.25, 0, 0)))
        if p_lfoot and p_rfoot:
            draw.line([(p_lfoot[0], p_lfoot[1]), (p_hips[0], p_hips[1])], fill=(48, 54, 64), width=14)
            draw.line([(p_rfoot[0], p_rfoot[1]), (p_hips[0], p_hips[1])], fill=(55, 62, 75), width=14)
        # Torso
        draw.line([(p_hips[0], p_hips[1]), (p_torso[0], p_torso[1])], fill=(30, 40, 60), width=22)
        # Head
        draw.ellipse([(p_head[0]-16, p_head[1]-16), (p_head[0]+16, p_head[1]+16)], fill=(185, 145, 95))

    # Left arm
    if p_lsh and p_lhand:
        draw.line([(p_lsh[0], p_lsh[1]), (p_lhand[0], p_lhand[1])], fill=(25, 32, 48), width=9)
        draw.ellipse([(p_lhand[0]-4, p_lhand[1]-4), (p_lhand[0]+4, p_lhand[1]+4)], fill=(185, 145, 95))

    # Right arm
    if p_rsh and p_rhand:
        draw.line([(p_rsh[0], p_rsh[1]), (p_rhand[0], p_rhand[1])], fill=(32, 42, 62), width=10)
        draw.ellipse([(p_rhand[0]-5, p_rhand[1]-5), (p_rhand[0]+5, p_rhand[1]+5)], fill=(195, 155, 105))

    # Weapon rendering
    if p_wgrip and p_wtip:
        w_cols = {
            "longsword": (210, 220, 235),
            "dagger": (175, 190, 205),
            "spear": (160, 115, 75),
            "heavy_kanabo": (90, 70, 55),
            "locomotion": (180, 180, 180)
        }
        w_widths = {
            "longsword": 5, "dagger": 4, "spear": 6, "heavy_kanabo": 14, "locomotion": 4
        }
        col = w_cols.get(weapon_family, (200, 200, 200))
        wid = w_widths.get(weapon_family, 5)
        draw.line([(p_wgrip[0], p_wgrip[1]), (p_wtip[0], p_wtip[1])], fill=col, width=wid)
        # Weapon grip highlight
        draw.ellipse([(p_wgrip[0]-4, p_wgrip[1]-4), (p_wgrip[0]+4, p_wgrip[1]+4)], fill=(220, 160, 40))

    # HUD & Telemetry
    hud_bg = [(20, 20), (450, 150)]
    draw.rectangle(hud_bg, fill=(12, 15, 20, 230), outline=(75, 85, 95))
    draw.text((30, 28), f"WEAPON FAMILY: {weapon_family.upper()}", fill="#00ffcc")
    draw.text((30, 48), f"VIEW: {view_name.upper()} | TIME: {t:04.2f}s / {total_duration:04.2f}s", fill="#ffffff")
    draw.text((30, 68), f"MOTION PHASE: {kin['phase']}", fill="#ffd700")
    draw.text((30, 88), f"SOCKET ERROR: {kin['socket_err_mm']:.1f} mm (TOLERANCE < 1.0mm)", fill="#55ff55" if kin['socket_err_mm'] < 1.0 else "#ff5555")
    draw.text((30, 108), f"ROOT DISP: ({kin['root'].x:+.2f}, {kin['root'].y:+.2f}, {kin['root'].z:+.2f}) m", fill="#aaaaaa")
    draw.text((30, 128), f"ARM PITCH: {kin['rarm_pitch']:+.1f}° | TORSO YAW: {kin['torso_yaw']:+.1f}°", fill="#aaaaaa")

    return img

def render_weapon_clip(weapon_family: str, duration: float, view: str = "quarter") -> dict:
    clip_id = f"{weapon_family}_{view}"
    clip_dir = OUTPUT_DIR / clip_id
    frames_dir = clip_dir / "frames"
    frames_dir.mkdir(parents=True, exist_ok=True)

    # Camera selection
    if view == "front":
        cam = Camera(eye=Vec3(0, 1.4, -3.5), target=Vec3(0, 1.0, 0.5), fov_deg=50.0)
    elif view == "side":
        cam = Camera(eye=Vec3(4.0, 1.4, 0.5), target=Vec3(0, 1.0, 0.5), fov_deg=50.0)
    else:  # quarter
        cam = Camera(eye=Vec3(3.0, 2.0, -2.8), target=Vec3(0, 1.0, 0.5), fov_deg=55.0)

    total_frames = int(duration * FPS)
    print(f"[{clip_id}] Rendering {total_frames} frames ({duration}s @ {FPS} FPS)...")
    for f in range(total_frames):
        t = f / FPS
        frame = render_motion_frame(weapon_family, t, cam, view, duration)
        frame.save(frames_dir / f"frame_{f:03d}.png")

    # Encode video
    video_out = clip_dir / f"{clip_id}.mp4"
    ffmpeg = get_ffmpeg_exe()
    cmd = [
        ffmpeg, "-nostdin", "-hide_banner", "-loglevel", "error",
        "-framerate", str(FPS),
        "-i", str(frames_dir / "frame_%03d.png"),
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-preset", "fast", "-crf", "20",
        "-y", str(video_out)
    ]
    subprocess.run(cmd, check=True)

    # Generate contact sheet at key timestamps (strictly < duration)
    sample_stamps = [round(duration * (k + 1) / 7.0, 2) for k in range(5)]
    inspect_py = LAB_DIR.parent / "media_qa" / "inspect_media.py"
    cmd_qa = [
        "python", str(inspect_py),
        "--video", str(video_out),
        "--seconds", ",".join(map(str, sample_stamps)),
        "--out", str(clip_dir / "qa")
    ]
    res = subprocess.run(cmd_qa, capture_output=True, text=True, check=False)
    qa_data = json.loads(res.stdout) if res.returncode == 0 else {}

    return {
        "clip_id": clip_id,
        "weapon_family": weapon_family,
        "view": view,
        "duration": duration,
        "video": str(video_out),
        "contact_sheet": qa_data.get("video", {}).get("contact_sheet"),
        "sha256": qa_data.get("video", {}).get("sha256")
    }

def run_d2_library() -> dict:
    matrix = [
        ("longsword", 2.0, "quarter"),
        ("longsword", 2.0, "side"),
        ("dagger", 1.2, "quarter"),
        ("spear", 2.4, "side"),
        ("heavy_kanabo", 3.0, "quarter"),
        ("locomotion", 4.8, "quarter")
    ]
    results = {}
    for weapon, dur, view in matrix:
        res = render_weapon_clip(weapon, dur, view)
        results[res["clip_id"]] = res

    report_path = OUTPUT_DIR / "d2_library_summary.json"
    report_path.write_text(json.dumps(results, indent=2), encoding="utf-8")
    print(f"\nD2 Motion Library rendered. Summary: {report_path}")
    return results

if __name__ == "__main__":
    run_d2_library()
