"""Textures and block models of the sewn floor (inner world of Benihime). Run from the root of the repository: python3 tools/models/sewn/build_sewn_floor.py"""
import json, math, os, random, re
from PIL import Image

A = 'src/main/resources/assets/bleachmod'
TEX, MODEL, STATE = f'{A}/textures/block', f'{A}/models/block', f'{A}/blockstates'
IVORY, JOINT = (0xE9, 0xDF, 0xD3), (0xA0, 0x8D, 0x83)

def rgb(h): return (h >> 16, h >> 8 & 255, h & 255)
def mix(a, b, k): return tuple(round(x + (y - x) * k) for x, y in zip(a, b))
def save(im, name): im.save(f'{TEX}/{name}.png')
def dump(path, data):
    with open(path, 'w', newline='\n') as f: json.dump(data, f, indent=2); f.write('\n')

def porcelain(seed):
    """Glazed: large soft clouds, hardly any grain."""
    r = random.Random(seed); grid = [[r.uniform(-1, 1) for _ in range(4)] for _ in range(4)]; im = Image.new('RGB', (16, 16))
    for y in range(16):
        for x in range(16):
            a, b, u, v = x // 4, y // 4, x % 4 / 4, y % 4 / 4
            n = (grid[b][a] * (1 - u) + grid[b][(a + 1) % 4] * u) * (1 - v) + (grid[(b + 1) % 4][a] * (1 - u) + grid[(b + 1) % 4][(a + 1) % 4] * u) * v
            im.putpixel((x, y), tuple(max(0, min(255, round(c + n * 4 + r.uniform(-1.5, 1.5)))) for c in IVORY))
    return im

def floor():
    for name, north, west in (('none', 0, 0), ('north', 1, 0), ('west', 0, 1), ('both', 1, 1)):
        im = porcelain(5)
        for i in range(16):
            for on, dark, lit in ((north, (i, 0), (i, 1)), (west, (0, i), (1, i))):
                if on: im.putpixel(lit, mix(im.getpixel(lit), (255, 252, 246), .45))
        for i in range(16):
            for on, dark in ((north, (i, 0)), (west, (0, i))):
                if on: im.putpixel(dark, JOINT)
        save(im, f'sewn_floor_{name}')
        dump(f'{MODEL}/sewn_floor_{name}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'bleachmod:block/sewn_floor_{name}'}})
    dump(f'{STATE}/sewn_floor.json', {'variants': {f'joint={n}': {'model': f'bleachmod:block/sewn_floor_{n}'} for n in ('none', 'north', 'west', 'both')}})

# Across the seam, in pixels from its middle: -24..23. Two hems pulled together by the stitches of SewnSeam.java, in a run of sixteen blocks.
RUN = 256
JAVA = open('src/main/java/com/bleachmod/client/world/sewn/SewnSeam.java').read()
STITCHES = [tuple(float(v) for v in m) for m in re.findall(r'\{([\d.]+), ([\d.]+), (-?[\d.]+), ([\d.]+)\}', JAVA)]
ENDS = [(24 + side * half * 16, (z + side * lean) * 16, side) for z, half, lean, _ in STITCHES for side in (-1, 1)]

def around(a, b): d = (a - b) % RUN; return min(d, RUN - d)
def wave(z, *parts): return sum(a * math.sin(2 * math.pi * n * z / RUN + p) for n, a, p in parts)
def pull(z, side): return max([math.exp(-(around(z, ez) / 3.6) ** 2) for ex, ez, s in ENDS if s == side])
def held(z): return max(math.exp(-(around(z, s[0] * 16) / 5.0) ** 2) for s in STITCHES)

def seam():
    r = random.Random(11); im = Image.new('RGB', (48, RUN)); ivory = porcelain(5); grain = [[r.uniform(-1, 1) for _ in range(48)] for _ in range(RUN)]
    for z in range(RUN):
        middle = wave(z, (3, .9, .4), (7, .7, 2.1)); gap = max(0, 2.5 * (1 - held(z)) * (.75 + .25 * math.sin(z * .19)) - .1)
        for px in range(48):
            x = px - 23.5 - middle; side = -1 if x < 0 else 1; d = abs(x); a = abs(px - 23.5)
            edge = 16.2 + wave(z, (2, .9, side), (5, .8, 2 * side + 1), (13, .5, side)) - 2.5 * pull(z, side); c = ivory.getpixel((px % 16, z % 16))
            if a >= edge: k = a - edge; c = mix(c, rgb(0x6B4E4A), .42 if k < 1 else .16 if k < 2 else 0)
            elif d < gap: c = rgb(0x080408) if d > .75 or gap < 1.5 else rgb(0xB8264A)
            else:
                k = d - gap; c = rgb(0x3E2438) if k < 1 else rgb(0x54344A) if k < 2 else rgb(0x38202F) if k < 3 else rgb(0x261623); out = edge - a
                if out < 1.2: c = rgb(0x452A3C)
                elif out < 2.2: c = rgb(0x180C16)
                # Folds that run from each hole towards the edge and the middle.
                for ex, ez, s in ENDS:
                    if s != side: continue
                    dx, dz = px + .5 - ex, (z - ez + RUN / 2) % RUN - RUN / 2; far = math.hypot(dx, dz)
                    if 1.2 < far < 7: ray = math.cos(5 * math.atan2(dz, dx) + ex); c = mix(c, rgb(0x6A4660) if ray > 0 else rgb(0x0E060D), abs(ray) ** 3 * .62 * (1 - far / 7))
            for ex, ez, s in ENDS:
                far = math.hypot(px + .5 - ex, (z - ez + RUN / 2) % RUN - RUN / 2)
                if far < 1.3: c = mix(c, rgb(0x080204), .85)
            im.putpixel((px, z), tuple(max(0, min(255, round(v + grain[z][px] * 2.2))) for v in c))
    for part in range(3):
        for run in range(16):
            save(im.crop((part * 16, run * 16, part * 16 + 16, run * 16 + 16)), f'sewn_seam_{part}_{run}')
            dump(f'{MODEL}/sewn_seam_{part}_{run}.json', {'parent': 'minecraft:block/cube_all', 'textures': {'all': f'bleachmod:block/sewn_seam_{part}_{run}'}})
    dump(f'{STATE}/sewn_seam.json', {'variants': {f'part={p},run={n}': {'model': f'bleachmod:block/sewn_seam_{p}_{n}'} for p in range(3) for n in range(16)}})
    return im

floor(); sheet = seam()
if os.environ.get('SEWN_SHEET'): sheet.crop((0, 0, 48, 112)).resize((480, 1120), 0).save(os.environ['SEWN_SHEET'])
