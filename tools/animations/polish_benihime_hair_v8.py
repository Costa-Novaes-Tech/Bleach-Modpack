"""
Polishes Benihime Marionette v8 5-segment front hair locks across all clips in benihime_marionete.animation.json.
Fixes:
  1. Animates ALL 5 segments per lock (root, upper, mid, lower, tip) — previously upper & lower were missing!
  2. Removes the aggressive -24 deg forward root pitch that drove the hair straight through her white forearms/hands.
  3. Adds outward lateral flare (Z = +/-15..20 deg) + graceful backward/S-wave curve + traveling phase lag across all 5 joints.
"""

import json
import math
from pathlib import Path

ANIM_PATH = Path(
    r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack\src\main\resources\assets\bleachmod\animations\benihime_marionete.animation.json"
)

SEGMENTS = ["", "_upper", "_mid", "_lower", "_tip"]

# Empirically verified on Benihime Marionette v8 (audit_v2_11):
# Positive rollZ on LEFT lock flares the braid OUTWARD (+X) cleanly OUTSIDE her white forearms/hands!
# Negative rollZ on RIGHT lock mirrors symmetrically outward (-X)!
# Negative pitchX at root/upper sweeps the hair slightly BACK toward her red kimono shoulders, keeping palms 100% clear!
BASE_CURVE = [
    # (base_rx, base_ry, base_rz_left, amp_rx, amp_rz, phase_lag)
    ( -10.0,  0.0,  22.0, 2.5, 2.5, 0.00),  # root: flares cleanly outward over shoulder
    (  -6.0,  0.0,  14.0, 3.5, 3.5, 0.55),  # upper: arcs wide outside upper arm
    (   4.0,  0.0,  -4.0, 4.5, 4.5, 1.15),  # mid: graceful inward S-drape outside elbow
    (   8.0,  0.0,  -8.0, 5.5, 5.5, 1.80),  # lower: flowing ribbon taper
    (  12.0,  0.0,  -6.0, 7.0, 6.5, 2.50),  # tip: silky floating curl clear of hands
]


def make_hair_track(length: float, cycles: float, speed_mul: float, side: str, seg_idx: int):
    base_rx, base_ry, base_rz_l, amp_rx, amp_rz, lag = BASE_CURVE[seg_idx]
    sign = 1.0 if side == "left" else -1.0
    n_steps = max(8, int(round(length * 4)))
    kf = {}
    for i in range(n_steps + 1):
        t = round(length * (i / n_steps), 3)
        ts = "0" if i == 0 else f"{t:.3f}".rstrip("0").rstrip(".")
        ph = 2.0 * math.pi * cycles * (i / n_steps) - lag
        rx = base_rx + amp_rx * speed_mul * math.sin(ph)
        rz = sign * (base_rz_l + amp_rz * speed_mul * math.cos(ph * 0.9))
        ry = sign * base_ry
        kf[ts] = {"post": {"vector": [round(rx, 2), round(ry, 2), round(rz, 2)]}, "lerp_mode": "catmullrom"}
    return {"rotation": kf}


def main():
    data = json.loads(ANIM_PATH.read_text(encoding="utf-8"))
    for cname, clip in data["animations"].items():
        length = float(clip.get("animation_length", 2.0))
        is_walk = "crawl" in cname or "walk" in cname
        is_skill = "skill" in cname
        cycles = max(1.0, round(length / (1.8 if is_walk else 3.2)))
        speed_mul = 1.65 if is_walk else (1.35 if is_skill else 1.0)
        bones = clip.setdefault("bones", {})
        for side in ("left", "right"):
            for idx, suf in enumerate(SEGMENTS):
                bname = f"hair_lock_front_{side}{suf}"
                bones[bname] = make_hair_track(length, cycles, speed_mul, side, idx)
    ANIM_PATH.write_text(json.dumps(data, indent=2), encoding="utf-8")
    print(f"Polished 5-segment front hair across all {len(data['animations'])} clips in {ANIM_PATH.name}")


if __name__ == "__main__":
    main()
