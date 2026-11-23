"""Complete Laboratory Scene Simulator & Continuous Video Renderer.

Renders high-fidelity 720p continuous frames, projects 3D courtyard and models,
applies dynamic point lighting, synchronizes multi-track laboratory audio stems,
and encodes to MP4 with FFmpeg.
"""
from __future__ import annotations
import argparse
import json
import math
from pathlib import Path
import struct
import subprocess
import wave
import numpy as np
from PIL import Image, ImageDraw, ImageFont

LAB_DIR = Path(__file__).resolve().parent
AUDIO_DIR = LAB_DIR / "audio"
MODELS_DIR = LAB_DIR / "models"
OUTPUT_DIR = LAB_DIR / "output"
OUTPUT_DIR.mkdir(parents=True, exist_ok=True)

WIDTH, HEIGHT = 1280, 720
FPS = 20
TOTAL_SECONDS = 8.0
TOTAL_FRAMES = int(TOTAL_SECONDS * FPS)  # 160 frames

def get_ffmpeg_exe() -> str:
    import imageio_ffmpeg
    return imageio_ffmpeg.get_ffmpeg_exe()

class Vec3:
    def __init__(self, x: float, y: float, z: float):
        self.x, self.y, self.z = float(x), float(y), float(z)

    def add(self, o: Vec3) -> Vec3:
        return Vec3(self.x + o.x, self.y + o.y, self.z + o.z)

    def sub(self, o: Vec3) -> Vec3:
        return Vec3(self.x - o.x, self.y - o.y, self.z - o.z)

    def scale(self, s: float) -> Vec3:
        return Vec3(self.x * s, self.y * s, self.z * s)

    def dot(self, o: Vec3) -> float:
        return self.x * o.x + self.y * o.y + self.z * o.z

    def norm(self) -> float:
        return math.sqrt(self.x * self.x + self.y * self.y + self.z * self.z)

    def normalize(self) -> Vec3:
        n = self.norm()
        return Vec3(self.x / n, self.y / n, self.z / n) if n > 1e-9 else Vec3(0, 0, 0)

class Camera:
    def __init__(self, eye: Vec3, target: Vec3, fov_deg: float = 60.0):
        self.eye = eye
        self.target = target
        self.forward = target.sub(eye).normalize()
        # Assume world up = (0, 1, 0)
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
        # Coordinates in camera space
        cz = rel.dot(self.forward)
        if cz <= 0.1:
            return None  # behind camera
        cx = rel.dot(self.right)
        cy = rel.dot(self.up)
        sx = (WIDTH / 2.0) + (cx / cz) * self.focal
        sy = (HEIGHT / 2.0) - (cy / cz) * self.focal
        return (sx, sy, cz)

def evaluate_strike_motion(t: float, pivot_y_flaw: float = 2.0) -> dict:
    """Computes kinematics for NPC arm and Bokken prop at time t."""
    # Preparation phase: 0.0 -> 2.5s
    # Action phase: 2.5 -> 3.5s (impact at t=3.0)
    # Recovery phase: 3.5 -> 5.0s
    # Rest: 5.0 -> 8.0s
    if t < 2.5:
        p = t / 2.5
        prep_curve = math.sin(p * math.pi * 0.5)
        arm_pitch = 20.0 + 65.0 * prep_curve     # arm raises from 20 to 85 deg
        arm_yaw = -10.0 - 25.0 * prep_curve
        bokken_angle = 15.0 + 70.0 * prep_curve  # blade points back/up
    elif t < 3.0:
        p = (t - 2.5) / 0.5
        swing_curve = p ** 2.2  # accelerate downward
        arm_pitch = 85.0 - 125.0 * swing_curve   # drops sharply to -40 deg
        arm_yaw = -35.0 + 35.0 * swing_curve     # centers
        bokken_angle = 85.0 - 135.0 * swing_curve # cuts forward/down (-50 deg)
    elif t < 3.5:
        p = (t - 3.0) / 0.5
        follow_curve = math.sin(p * math.pi * 0.5)
        arm_pitch = -40.0 - 5.0 * follow_curve   # slight follow-through
        arm_yaw = 0.0
        bokken_angle = -50.0 - 5.0 * follow_curve
    elif t < 5.0:
        p = (t - 3.5) / 1.5
        rec_curve = math.sin(p * math.pi * 0.5)
        arm_pitch = -45.0 + 45.0 * rec_curve     # returns to 0
        arm_yaw = 0.0
        bokken_angle = -55.0 + 55.0 * rec_curve  # returns to rest
    else:
        arm_pitch = 0.0
        arm_yaw = 0.0
        bokken_angle = 0.0

    # Hand socket in world coordinates (NPC standing at 0, 0, 0, height 1.8m)
    # Right shoulder at (0.35, 1.45, 0)
    shoulder = Vec3(0.35, 1.45, 0.0)
    arm_rad_p = math.radians(arm_pitch)
    arm_rad_y = math.radians(arm_yaw)
    arm_len = 0.65
    hand = Vec3(
        shoulder.x + arm_len * math.sin(arm_rad_y) * math.cos(arm_rad_p),
        shoulder.y + arm_len * math.sin(arm_rad_p),
        shoulder.z + arm_len * math.cos(arm_rad_y) * math.cos(arm_rad_p)
    )

    # Prop pivot calculation:
    # Proper pivot is pivot_y = 2.0 (scaled to meters: 2/16 = 0.125m)
    # Flawed pivot is pivot_y = 14.0 (scaled to meters: 14/16 = 0.875m, floating +0.75m above hand!)
    pivot_offset = (pivot_y_flaw - 2.0) / 16.0
    prop_grip = hand.add(Vec3(0, pivot_offset, 0))

    # Bokken tip (length ~ 0.95m from grip)
    blade_rad = math.radians(bokken_angle)
    prop_tip = prop_grip.add(Vec3(
        0.05 * math.sin(arm_rad_y),
        0.95 * math.sin(blade_rad),
        0.95 * math.cos(blade_rad)
    ))

    return {
        "t": t,
        "arm_pitch": arm_pitch,
        "arm_yaw": arm_yaw,
        "bokken_angle": bokken_angle,
        "shoulder": shoulder,
        "hand": hand,
        "prop_grip": prop_grip,
        "prop_tip": prop_tip,
        "pivot_error": pivot_offset
    }

def evaluate_light_intensity(t: float, enable_light: bool = True) -> float:
    """Computes temporary golden Reiatsu light intensity (0.0 to 1.0)."""
    if not enable_light:
        return 0.0
    # Active between t = 2.4s and t = 4.2s (peak at impact t = 3.0s)
    if 2.4 <= t <= 4.2:
        if t <= 3.0:
            p = (t - 2.4) / 0.6
            return p ** 1.5
        else:
            p = (t - 3.0) / 1.2
            return (1.0 - p) ** 2.0
    return 0.0

def render_frame(
    t: float,
    camera: Camera,
    pivot_y_flaw: float,
    enable_light: bool,
    subtitle_text: str = ""
) -> Image.Image:
    img = Image.new("RGB", (WIDTH, HEIGHT), "#1c2024")
    draw = ImageDraw.Draw(img)

    # Ground courtyard plane (grid from x: -5..5, z: -2..6)
    light_val = evaluate_light_intensity(t, enable_light)
    base_ground_col = (55, 60, 65)
    lit_ground_col = (
        min(255, int(base_ground_col[0] + 90 * light_val)),
        min(255, int(base_ground_col[1] + 75 * light_val)),
        min(255, int(base_ground_col[2] + 25 * light_val))
    )

    # Draw courtyard stones
    for gz in range(-2, 7):
        for gx in range(-4, 5):
            p0 = camera.project(Vec3(gx, 0, gz))
            p1 = camera.project(Vec3(gx + 1, 0, gz))
            p2 = camera.project(Vec3(gx + 1, 0, gz + 1))
            p3 = camera.project(Vec3(gx, 0, gz + 1))
            if p0 and p1 and p2 and p3:
                # Distance to light source at prop impact zone (0, 1.2, 2.2)
                tile_center = Vec3(gx + 0.5, 0, gz + 0.5)
                dist_light = tile_center.sub(Vec3(0, 1.2, 2.2)).norm()
                atten = max(0.0, 1.0 - dist_light / 4.0) if enable_light else 0.0
                tile_r = min(255, int(base_ground_col[0] + 120 * light_val * atten))
                tile_g = min(255, int(base_ground_col[1] + 95 * light_val * atten))
                tile_b = min(255, int(base_ground_col[2] + 35 * light_val * atten))
                draw.polygon([
                    (p0[0], p0[1]), (p1[0], p1[1]), (p2[0], p2[1]), (p3[0], p3[1])
                ], fill=(tile_r, tile_g, tile_b), outline=(35, 38, 42))

    # Training dummy at (0, 0, 3.0)
    dummy_base = Vec3(0, 0, 3.0)
    dummy_head = Vec3(0, 1.8, 3.0)
    d_b = camera.project(dummy_base)
    d_h = camera.project(dummy_head)
    d_c1 = camera.project(Vec3(-0.4, 1.3, 3.0))
    d_c2 = camera.project(Vec3(0.4, 1.3, 3.0))
    if d_b and d_h:
        # Dummy pole
        draw.line([(d_b[0], d_b[1]), (d_h[0], d_h[1])], fill=(120, 85, 50), width=10)
        # Dummy straw torso
        if d_c1 and d_c2:
            draw.line([(d_c1[0], d_c1[1]), (d_c2[0], d_c2[1])], fill=(180, 150, 90), width=16)
        # Dummy head
        draw.ellipse([(d_h[0] - 12, d_h[1] - 12), (d_h[0] + 12, d_h[1] + 12)], fill=(160, 130, 80))

    # NPC Instructor at (0, 0, 0)
    kin = evaluate_strike_motion(t, pivot_y_flaw)
    npc_feet = camera.project(Vec3(0, 0, 0))
    npc_hips = camera.project(Vec3(0, 0.9, 0))
    npc_head = camera.project(Vec3(0, 1.7, 0))
    npc_lsh = camera.project(Vec3(-0.35, 1.45, 0))
    npc_rsh = camera.project(kin["shoulder"])
    npc_rhand = camera.project(kin["hand"])
    prop_grip = camera.project(kin["prop_grip"])
    prop_tip = camera.project(kin["prop_tip"])

    # Draw NPC body
    if npc_feet and npc_hips and npc_head:
        # Legs
        draw.line([(npc_feet[0], npc_feet[1]), (npc_hips[0], npc_hips[1])], fill=(35, 40, 50), width=12)
        # Torso (Shihakusho)
        draw.line([(npc_hips[0], npc_hips[1]), (npc_head[0], npc_head[1])], fill=(22, 24, 28), width=18)
        # Head
        draw.ellipse([(npc_head[0] - 14, npc_head[1] - 14), (npc_head[0] + 14, npc_head[1] + 14)], fill=(210, 180, 150))
        # Left arm (resting)
        if npc_lsh:
            lhand = camera.project(Vec3(-0.35, 0.9, 0.1))
            if lhand:
                draw.line([(npc_lsh[0], npc_lsh[1]), (lhand[0], lhand[1])], fill=(20, 22, 26), width=7)

    # Right arm (acting)
    if npc_rsh and npc_rhand:
        draw.line([(npc_rsh[0], npc_rsh[1]), (npc_rhand[0], npc_rhand[1])], fill=(24, 26, 30), width=8)
        draw.ellipse([(npc_rhand[0] - 4, npc_rhand[1] - 4), (npc_rhand[0] + 4, npc_rhand[1] + 4)], fill=(210, 180, 150))

    # Prop contact indicator & Bokken blade
    if prop_grip and prop_tip:
        # Bokken blade line
        blade_col = (205, 160, 110)
        draw.line([(prop_grip[0], prop_grip[1]), (prop_tip[0], prop_tip[1])], fill=blade_col, width=6)
        # Tsuba guard circle
        draw.ellipse([(prop_grip[0] - 5, prop_grip[1] - 5), (prop_grip[0] + 5, prop_grip[1] + 5)], fill=(110, 55, 30))

        # Check contact with hand
        if npc_rhand:
            contact_dist_px = math.hypot(npc_rhand[0] - prop_grip[0], npc_rhand[1] - prop_grip[1])
            if contact_dist_px > 12.0:
                # Visual warning: prop disconnected from hand!
                draw.line([(npc_rhand[0], npc_rhand[1]), (prop_grip[0], prop_grip[1])], fill=(255, 60, 60), width=2)
                draw.text((prop_grip[0] + 8, prop_grip[1] - 8), f"FLAW: GAP {kin['pivot_error']*100:.1f}cm", fill="#ff5555")

    # Dynamic Reiatsu light aura on blade during strike
    if light_val > 0.01 and prop_tip and prop_grip:
        blade_mid_x = (prop_grip[0] + prop_tip[0]) * 0.5
        blade_mid_y = (prop_grip[1] + prop_tip[1]) * 0.5
        radius = int(35 * light_val)
        draw.ellipse([
            (blade_mid_x - radius, blade_mid_y - radius),
            (blade_mid_x + radius, blade_mid_y + radius)
        ], outline=(255, 215, 0), width=2)

    # Telemetry HUD overlay
    hud_bg = [(20, 20), (380, 140)]
    draw.rectangle(hud_bg, fill=(15, 18, 22, 220), outline=(80, 90, 100))
    draw.text((30, 28), f"TIME: {t:05.2f}s (frame {int(t*FPS):03d}/{TOTAL_FRAMES})", fill="#00ffcc")
    draw.text((30, 48), f"PHASE: {'PREP' if t < 2.5 else 'ACTION' if t < 3.5 else 'RECOVERY' if t < 5.0 else 'EVAL'}", fill="#ffffff")
    draw.text((30, 68), f"LIGHT: {'ON' if enable_light else 'OFF'} (intensity {light_val:.2f})", fill="#ffd700")
    grip_status = "FAIL (FLOATING)" if abs(kin['pivot_error']) > 0.05 else "PASS (ALIGNED)"
    draw.text((30, 88), f"PROP SOCKET: {grip_status}", fill="#ff5555" if "FAIL" in grip_status else "#55ff55")
    draw.text((30, 108), f"ARM PITCH: {kin['arm_pitch']:+.1f}° | BLADE: {kin['bokken_angle']:+.1f}°", fill="#aaaaaa")

    # Subtitles
    if subtitle_text:
        sub_box = [(WIDTH//2 - 380, HEIGHT - 70), (WIDTH//2 + 380, HEIGHT - 25)]
        draw.rectangle(sub_box, fill=(10, 12, 16, 230), outline=(120, 130, 140))
        draw.text((WIDTH//2 - 360, HEIGHT - 58), subtitle_text, fill="#ffffdd")

    return img

def mix_audio_track(
    impact_timestamp: float,
    output_wav: Path,
    include_rejection: bool = False
) -> None:
    """Mixes cue_prep, cue_impact, cue_recovery, and NPC speech into a single 48kHz audio track."""
    total_samples = int(TOTAL_SECONDS * 48000)
    master = np.zeros(total_samples, dtype=np.float32)

    def overlay(wav_path: Path, start_sec: float, gain: float = 1.0):
        with wave.open(str(wav_path), "rb") as wf:
            frames = wf.readframes(wf.getnframes())
            data = np.frombuffer(frames, dtype=np.int16).astype(np.float32) / 32767.0
        start_idx = int(start_sec * 48000)
        end_idx = min(total_samples, start_idx + len(data))
        length = end_idx - start_idx
        if length > 0:
            master[start_idx:end_idx] += data[:length] * gain

    # 1. NPC speech intro at t = 0.2s
    overlay(AUDIO_DIR / "npc_speech_intro.wav", 0.2, gain=0.90)

    # 2. Preparation cue at t = 2.0s
    overlay(AUDIO_DIR / "cue_prep.wav", 2.0, gain=0.85)

    # 3. Impact cue at specified timestamp (intentional flaw test vs corrected)
    overlay(AUDIO_DIR / "cue_impact.wav", impact_timestamp, gain=1.0)

    # 4. Recovery cue at t = 3.6s
    overlay(AUDIO_DIR / "cue_recovery.wav", 3.6, gain=0.80)

    # 5. NPC evaluation speech at t = 5.2s
    if include_rejection:
        overlay(AUDIO_DIR / "npc_speech_rejection.wav", 5.2, gain=0.95)
    else:
        overlay(AUDIO_DIR / "npc_speech_success.wav", 5.2, gain=0.95)

    # Clamp and write
    master = np.clip(master, -1.0, 1.0)
    write_wav_master(output_wav, master)

def write_wav_master(path: Path, samples: np.ndarray) -> None:
    with wave.open(str(path), "wb") as wf:
        wf.setnchannels(1)
        wf.setsampwidth(2)
        wf.setframerate(48000)
        raw = (samples * 32767.0).astype(np.int16).tobytes()
        wf.writeframes(raw)

def compile_scene_video(
    trial_name: str,
    pivot_y_flaw: float,
    impact_timestamp: float,
    enable_light: bool,
    camera_view: str = "quarter",
    subtitle: str = ""
) -> dict:
    trial_dir = OUTPUT_DIR / trial_name
    frames_dir = trial_dir / "frames"
    frames_dir.mkdir(parents=True, exist_ok=True)

    # Choose camera
    if camera_view == "side":
        cam = Camera(eye=Vec3(4.5, 1.6, 1.5), target=Vec3(0, 1.2, 1.5), fov_deg=55.0)
    else:  # quarter
        cam = Camera(eye=Vec3(3.2, 2.2, -2.5), target=Vec3(0, 1.2, 1.5), fov_deg=62.0)

    print(f"[{trial_name}] Rendering {TOTAL_FRAMES} frames (pivot_y={pivot_y_flaw}, impact={impact_timestamp}s, light={enable_light})...")
    for f in range(TOTAL_FRAMES):
        t = f / FPS
        # Subtitle selection based on time
        sub = ""
        if t < 2.5:
            sub = "Instrutor: 'Alinhe o pulso com a respiracao; nao golpeie com o ombro.'"
        elif 2.8 <= t <= 3.3:
            sub = "* Gesto de Corte Descendente *"
        elif t >= 5.2:
            sub = subtitle or ("Instrutor: 'Corte limpo. O foco permaneceu na ponta da lamina.'" if impact_timestamp == 3.0 and pivot_y_flaw == 2.0 else "Instrutor: 'Muito apressado. Voce perdeu o equilibrio antes do impacto.'")

        frame_img = render_frame(t, cam, pivot_y_flaw, enable_light, sub)
        frame_img.save(frames_dir / f"frame_{f:03d}.png")

    # Generate soundtrack
    audio_wav = trial_dir / "soundtrack.wav"
    is_rejected = (impact_timestamp != 3.0 or pivot_y_flaw != 2.0)
    mix_audio_track(impact_timestamp, audio_wav, include_rejection=is_rejected)

    # Encode continuous video with FFmpeg
    video_out = trial_dir / f"{trial_name}.mp4"
    ffmpeg = get_ffmpeg_exe()
    cmd = [
        ffmpeg, "-nostdin", "-hide_banner", "-loglevel", "error",
        "-framerate", str(FPS),
        "-i", str(frames_dir / "frame_%03d.png"),
        "-i", str(audio_wav),
        "-c:v", "libx264", "-pix_fmt", "yuv420p", "-preset", "medium", "-crf", "19",
        "-c:a", "aac", "-b:a", "192k",
        "-y", str(video_out)
    ]
    res = subprocess.run(cmd, capture_output=True, check=False)
    if res.returncode != 0:
        raise RuntimeError(f"FFmpeg render failed: {res.stderr.decode(errors='replace')}")

    print(f"[{trial_name}] Rendered video: {video_out}")
    return {
        "trial": trial_name,
        "video": str(video_out),
        "soundtrack": str(audio_wav),
        "frames": TOTAL_FRAMES,
        "fps": FPS,
        "duration": TOTAL_SECONDS,
        "pivot_y_flaw": pivot_y_flaw,
        "impact_timestamp": impact_timestamp,
        "enable_light": enable_light,
        "camera_view": camera_view
    }

if __name__ == "__main__":
    parser = argparse.ArgumentParser()
    parser.add_argument("--trial", default="test_run")
    parser.add_argument("--pivot-y", type=float, default=2.0)
    parser.add_argument("--impact", type=float, default=3.0)
    parser.add_argument("--light", action="store_true", default=True)
    parser.add_argument("--no-light", action="store_false", dest="light")
    parser.add_argument("--camera", choices=["quarter", "side"], default="quarter")
    args = parser.parse_args()

    compile_scene_video(args.trial, args.pivot_y, args.impact, args.light, args.camera)
