"""Textures and block models of the sewn floor (inner world of Benihime). Run from the root of the repository: python3 tools/models/sewn/build_sewn_floor.py"""
import json, os, random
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

# Across the seam, in pixels from its middle: -24..23. The hems are folded back on the porcelain and the under-cloth shows between them.
HEM, ROLL, STITCHES = 19, 8, {0: 0, 2: 1}
def edge(z, side): return HEM + (0, 0, 1, 1, 1, 0, 0, -1, -1, 0, 0, 0, 1, 1, 0, 0)[(z // 2 + side * 5) % 16]

def seam():
    r = random.Random(11); im = Image.new('RGB', (48, 64)); ivory = porcelain(5)
    for z in range(64):
        for px in range(48):
            x = px - 24; side = 0 if x < 0 else 1; d = -x - 1 if x < 0 else x; e = edge(z, side); c = ivory.getpixel((px % 16, z % 16))
            if d == e: c = mix(c, rgb(0x6B4E4A), .55)
            elif d == e + 1: c = mix(c, rgb(0x6B4E4A), .18)
            elif ROLL <= d < e:
                k = d - ROLL; c = rgb(0x6E2438) if k == 1 else rgb(0x541A2B) if k in (0, 2) else rgb(0x3A111D) if k < 5 else rgb(0x2D0D17)
                if d == e - 1: c = rgb(0x4B1726)
                if (z + 3 * side) % 9 == 0 and k > 2: c = mix(c, rgb(0x14050A), .45)
                if d == e - 3 and z % 4 < 2: c = rgb(0xB01B38)
            elif d < ROLL:
                c = rgb(0x12050A) if d > 5 else mix(rgb(0x4A0D1E), rgb(0x1E0810), d / 5); fold = (px * 3 + z // 7) % 5
                if fold == 0 and d > 1: c = mix(c, rgb(0x5A1626), .35)
                if d == 0: c = rgb(0xB5183A) if (z // 3 + side) % 5 else rgb(0xE8677F)
            c = tuple(max(0, min(255, v + r.randint(-2, 2))) for v in c); im.putpixel((px, z), c)
    # Where the thread goes in, the cloth is pulled together.
    for run, lean in STITCHES.items():
        for side in (0, 1):
            z = run * 16 + 7 + (1 if (side == 1) == (lean == 0) else -1)
            for dx in range(-1, 2):
                for dz in range(-2, 3): px = 24 + (14 + dx if side else -15 - dx); im.putpixel((px, z + dz), mix(im.getpixel((px, z + dz)), rgb(0x0B0306), .75 if abs(dz) < 2 and dx < 1 else .35))
    for part in range(3):
        for run in range(4): save(im.crop((part * 16, run * 16, part * 16 + 16, run * 16 + 16)), f'sewn_seam_{part}_{run}')
    thread = Image.new('RGB', (16, 16), rgb(0xD21A3C))
    for x in range(16):
        for y, c in ((0, 0xFFD0D8), (1, 0xE3143F), (2, 0x9A0E2C), (3, 0x6A0A20)):
            thread.putpixel((x, y), mix(rgb(c), rgb(0x8E0A2A), .35 if (x + y) % 4 == 0 else 0))
    save(thread, 'sewn_thread')

    for part in range(3):
        for run in range(4):
            top = '#top'; boxes = [{'from': [0, 0, 0], 'to': [16, 16, 16], 'faces': {'up': {'texture': top, 'cullface': 'up'}, 'down': {'texture': top, 'cullface': 'down'}}}]
            def raised(x0, x1, z0, z1, y0, y1, texture=None, core=False):
                faces = {}
                for f, uv in (('up', [x0, z0, x1, z1]), ('north', [x0, z0, x1, z0 + 1]), ('south', [x0, z1 - 1, x1, z1]), ('west', [x0, z0, x0 + 1, z1]), ('east', [x1 - 1, z0, x1, z1])):
                    if texture: uv = [0, 0, 16, 2] if f == 'up' else [0, 2, 16, 4]
                    faces[f] = {'uv': uv, 'texture': texture or top}
                boxes.append({'from': [x0, y0, z0], 'to': [x1, y1, z1], 'shade': bool(texture) is False, 'faces': faces})
            if part != 1:
                a, b = (24 - HEM + 1, 16 - 0) if part == 0 else (0, HEM - 8 - 1)  # cloth on this block, in its own pixels
                raised(a, b, 0, 16, 16, 16.6); raised(*((13, 16) if part == 0 else (0, 3)), 0, 16, 16.6, 17.2)
            if run in STITCHES:
                way = 1 if STITCHES[run] == 0 else -1
                if part == 0: raised(9, 16, 7 - way, 9 - way, 16.6, 17.9, '#thread')
                if part == 1: raised(0, 8, 7, 9, 17.0, 17.9, '#thread'); raised(8, 16, 7, 9, 17.0, 17.9, '#thread')
                if part == 2: raised(0, 7, 7 + way, 9 + way, 16.6, 17.9, '#thread')
            dump(f'{MODEL}/sewn_seam_{part}_{run}.json', {'parent': 'minecraft:block/block', 'ambientocclusion': False, 'textures': {'top': f'bleachmod:block/sewn_seam_{part}_{run}', 'thread': 'bleachmod:block/sewn_thread', 'particle': f'bleachmod:block/sewn_seam_1_{run}'}, 'elements': boxes})
    dump(f'{STATE}/sewn_seam.json', {'variants': {f'part={p},run={n}': {'model': f'bleachmod:block/sewn_seam_{p}_{n}'} for p in range(3) for n in range(4)}})
    return im

floor(); sheet = seam()
if os.environ.get('SEWN_SHEET'): sheet.resize((480, 640), 0).save(os.environ['SEWN_SHEET'])
