import math
from pathlib import Path
import numpy as np
from PIL import Image, ImageFilter

TEX_DIR = Path(r"C:\Users\joaop\Downloads\Projeto_Programacao_BleachMod\Bleach-Modpack\src\main\resources\assets\bleachmod\textures\entity")
TEX_DIR.mkdir(parents=True, exist_ok=True)


def make_zanjitsu_flame_sheet():
    """
    256x256 organic anime solar flame cutout texture matching Yamamoto's Zanjitsu Gokui reference:
      - Smooth wavy S-curve flame silhouette with organic multi-tongue tips (zero straight polygon edges!)
      - Bright incandescent white-yellow outer rim (#FFFFDC -> #FFF070)
      - Rich molten solar gold body (#FFC628 -> #FF7E12)
      - Deep crimson-ember inner contrast licks (#C82A06 -> #7E1002)
    Vertical V = 0 (top tip) -> 1 (base); horizontal U = 0..1 wraps cleanly for cylindrical robe & wings!
    """
    W, H = 256, 256
    u = np.linspace(0.0, 1.0, W, endpoint=False)[None, :]  # (1, W)
    v = np.linspace(0.0, 1.0, H, endpoint=True)[:, None]   # (H, 1), 0=top tip, 1=bottom base

    # Multi-harmonic seamless horizontal wave for organic dancing tongues
    ang = 2.0 * math.pi * u
    # Wavy flame ridge height (where flame ends near top)
    ridge = (
        0.16
        + 0.14 * np.sin(ang * 2.0 + 0.4)
        + 0.11 * np.sin(ang * 3.0 - 1.1)
        + 0.08 * np.cos(ang * 5.0 + 0.7)
        + 0.05 * np.sin(ang * 7.0 - 2.0)
    )
    # Sway horizontal coordinate as flames curl upward
    u_sway = u + 0.045 * np.sin(v * math.pi * 2.6 + ang * 2.0) * (1.0 - v)
    ang_s = 2.0 * math.pi * u_sway

    # Flame density field (0 outside flame, >0 inside flame, smooth sharp anime edge!)
    # Near bottom (v->1) stays fuller so robe wraps continuously; near top splits into organic tongues!
    tongue_mod = (
        0.52
        + 0.24 * np.sin(ang_s * 3.0 + v * 3.2)
        + 0.16 * np.cos(ang_s * 5.0 - v * 4.8)
        + 0.10 * np.sin(ang_s * 7.0 + v * 6.0)
    )
    # Distance inside flame from top wavy edge
    d = (v - ridge) + (tongue_mod - 0.5) * (1.0 - v) * 0.62
    # Fade smoothly at very bottom edge (v > 0.94) so hem looks organic too
    hem_cut = np.clip((1.0 - v) / 0.08, 0.0, 1.0)
    base_fill = np.clip((v - 0.55) / 0.40, 0.0, 1.0) * 0.38
    density = np.clip(d * 2.3 + base_fill, 0.0, 1.25) * (0.35 + 0.65 * hem_cut)

    # Organic alpha mask (crisp graphic anime flame cutout!)
    alpha = np.clip((density - 0.12) / 0.14, 0.0, 1.0)
    # Taper top boundary cleanly to 0 at v=0
    alpha *= np.clip(v / 0.05, 0.0, 1.0)

    # Inner crimson-ember licks (swirling dark-orange/crimson veins inside the gold core, exact Yamamoto reference!)
    vein_wave = (
        0.5
        + 0.30 * np.sin(ang_s * 4.0 + v * 5.5 + 0.6 * np.sin(ang_s * 2.0))
        + 0.20 * np.cos(ang_s * 6.0 - v * 7.2)
    )
    # Veins appear strongly inside the mid/lower body (density > 0.42), never on the outer white-yellow rim!
    inner_mask = np.clip((density - 0.38) / 0.26, 0.0, 1.0)
    crimson_lick = np.clip((vein_wave - 0.58) / 0.24, 0.0, 1.0) * inner_mask

    # Bright incandescent white-yellow outer rim (exact glowing outline around Yamamoto's flames!)
    rim_mask = np.clip(1.0 - np.abs(density - 0.24) / 0.16, 0.0, 1.0)
    core_bright = np.clip(1.0 - (v - 0.15) * 0.4, 0.4, 1.0) * np.clip(1.0 - inner_mask * 0.55, 0.35, 1.0)

    # Color mixing:
    # Base molten gold (#FFC62A) -> warm amber-orange (#FF7A12)
    r = 255.0 * np.ones_like(density)
    g = 224.0 * core_bright + 138.0 * (1.0 - core_bright)
    b = 76.0 * core_bright + 16.0 * (1.0 - core_bright)

    # Blend deep crimson-ember contrast veins (#C22604)
    r = r * (1.0 - crimson_lick) + 196.0 * crimson_lick
    g = g * (1.0 - crimson_lick) + 34.0 * crimson_lick
    b = b * (1.0 - crimson_lick) + 4.0 * crimson_lick

    # Blend incandescent white-yellow rim (#FFFFDA)
    rim_s = np.clip(rim_mask * 0.92, 0.0, 1.0)
    r = r * (1.0 - rim_s) + 255.0 * rim_s
    g = g * (1.0 - rim_s) + 252.0 * rim_s
    b = b * (1.0 - rim_s) + 198.0 * rim_s

    rgba = np.zeros((H, W, 4), dtype=np.uint8)
    rgba[..., 0] = np.clip(r, 0, 255).astype(np.uint8)
    rgba[..., 1] = np.clip(g, 0, 255).astype(np.uint8)
    rgba[..., 2] = np.clip(b, 0, 255).astype(np.uint8)
    rgba[..., 3] = np.clip(alpha * 242.0, 0, 255).astype(np.uint8)

    img = Image.fromarray(rgba, mode="RGBA").filter(ImageFilter.GaussianBlur(radius=0.6))
    out = TEX_DIR / "zanjitsu_flame.png"
    img.save(out)
    print(f"Generated {out}")


def make_vollstandig_reishi_feather():
    """
    256x256 sleek luminous anime Reishi energy wing feather (pure white-to-cyan/crimson tintable!).
    V = 0 (wing base/root) -> 1 (razor-sharp tapered tip), U = 0..1 (feather width).
    Zero blocky pixels — smooth radiant energy plume with glowing inner spine and soft wispy energy edges!
    """
    W, H = 256, 256
    u = np.linspace(-1.0, 1.0, W)[None, :]   # -1..+1 across width
    v = np.linspace(0.0, 1.0, H)[:, None]    # 0=base -> 1=tip

    # Gentle angelic S-curve centerline along feather length
    center_u = 0.14 * np.sin(v * math.pi * 1.15)
    du = np.abs(u - center_u)

    # Graceful anime energy feather profile: swells near v=0.28, tapers to a razor-sharp light tip at v=1.0!
    half_w = np.where(
        v < 0.25,
        0.18 + 0.62 * np.sin((v / 0.25) * math.pi * 0.5),
        0.80 * np.power(np.clip(1.0 - (v - 0.25) / 0.75, 0.0, 1.0), 1.15),
    )
    # Subtle feathered energy notches along outer silhouette
    notch = 1.0 - 0.09 * np.abs(np.sin(v * math.pi * 7.0)) * np.clip(v * 1.4, 0.0, 1.0)
    half_w = np.maximum(0.015, half_w * notch)

    norm_d = du / half_w
    # Soft outer ethereal glow + crisp luminous body + white-hot inner Reishi spine!
    outer_alpha = np.clip(1.0 - np.power(norm_d, 1.65), 0.0, 1.0)
    # Smooth fade at root (v < 0.06) and sharp tip (v > 0.96)
    root_fade = np.clip(v / 0.06, 0.0, 1.0)
    tip_fade = np.clip((1.0 - v) / 0.04, 0.0, 1.0)
    alpha = outer_alpha * root_fade * tip_fade

    # Bright inner spine & crystalline chevron veins (pure white core, softly tinted outer body via vertex color!)
    spine = np.exp(-np.power(du / 0.11, 2.0)) * (1.0 - 0.45 * v)
    chevron = 0.18 * np.clip(np.sin((v * 10.0 - du * 4.5) * math.pi), 0.0, 1.0) * (1.0 - norm_d)
    lum = np.clip(0.68 + 0.32 * spine + chevron, 0.0, 1.0)

    rgba = np.zeros((H, W, 4), dtype=np.uint8)
    # Neutral white/bright-silver texture so vertex color tints cleanly to Cyan OR Crimson without dark mud!
    rgba[..., 0] = np.clip(225.0 + 30.0 * lum, 0, 255).astype(np.uint8)
    rgba[..., 1] = np.clip(225.0 + 30.0 * lum, 0, 255).astype(np.uint8)
    rgba[..., 2] = np.clip(230.0 + 25.0 * lum, 0, 255).astype(np.uint8)
    rgba[..., 3] = np.clip(alpha * 238.0, 0, 255).astype(np.uint8)

    img = Image.fromarray(rgba, mode="RGBA").filter(ImageFilter.GaussianBlur(radius=0.8))
    out = TEX_DIR / "vollstandig_reishi_feather.png"
    img.save(out)
    print(f"Generated {out}")


if __name__ == "__main__":
    make_zanjitsu_flame_sheet()
    make_vollstandig_reishi_feather()
