"""Sculpts the meshes of the sealed Nozarashi in Blender (no window, no render) and packs them in one small file, with the tools of the sealed Senbonzakura.
Only what is stone is sculpted: his power is light, and the game draws it dot by dot (shaders/include/zaraki_light.glsl).
Along a rail: x from 0 to 1, y across the piece, z towards who looks.
Channels per vertex: heat (colour), last (0 tears first, 1 tears last), flex (0), ink (width of the outline of what is solid).
Use: python malhas.py <assets/bleachmod/kido/nozarashi.kdm>"""
import os, sys
TOOLS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../../selada-senbonzakura/gerador/malhas.py'); SOURCE = open(TOOLS).read(); HEAD, TAIL = SOURCE.split('# ---- 1. the flat cut')[0], SOURCE.split("keep('blow', r)")[1]
exec(HEAD)
def n1(x, seed=0): i = math.floor(x); f = x - i; f = f * f * (3 - 2 * f); return rnd(i, seed) * (1 - f) + rnd(i + 1, seed) * f

def flat(name, n, width, heat, last, across=(-1, .25, 1), uv=(6, .12)):
    """One strip: width(s) gives both sides at each place, heat(s, y) its colour."""
    r = Raw()
    def at(i, j): s = i / (n - 1); y = across[j]; lo, hi = width(s); return (s, hi * y if y > 0 else lo * y, 0), (s * uv[0], y * uv[1]), (heat(s, y), last(s), 0, 0)
    r.grid(n, len(across), at); keep(name, r)
# ---- a crack in the floor: widest where it begins ----
def crack(s): w = lerp(1, .12, s) * min(1, .35 + s * 9); return w * (.6 + .6 * n1(s * 13, 2)), w * (.6 + .6 * n1(s * 12, 6))
flat('nz_crack', 18, crack, lambda s, y: 1 if abs(y) < .5 else .6, lambda s: .85 - .5 * s, across=(-1, 0, 1), uv=(4, .1))

# ---- a slab of the floor, with uneven corners: light on top, dark under ----
for q, C in enumerate((((-1, -.9), (.95, -1), (1, .86), (-.82, 1)), ((-.9, -1), (1, -.82), (.86, 1), (-1, .9)))):
    r = Raw()
    def at(i, j): inner = i in (1, 2); c = C[j % 4]; return ((c[0] * inner, (-1 if i < 2 else 1) * (1 + .12 * (j % 2)), c[1] * inner), (c[0] * .5 + i, c[1] * .5), ((.12, .35, .78, .96)[i], .5, 0, 1))
    r.grid(4, 5, at); keep(f'nz_slab{q}', r, flat=True)
sys.argv = sys.argv[:2]; exec(TAIL)
