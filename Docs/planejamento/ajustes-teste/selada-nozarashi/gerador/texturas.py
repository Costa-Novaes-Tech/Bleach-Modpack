"""Pictures of the sealed Nozarashi for the game: the face of the pressure, the eyepatch, the sword, the scabbard and the four icons. Own drawing, from the same functions as the approved sheet.
Use: python texturas.py <assets/bleachmod>"""
import math, os, sys
import numpy as np
from PIL import Image
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); from caveira import skullmap
OUT = sys.argv[1]
def hx(h): return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)]) / 255.
def rnd(n): n = (int(n) * 1103515245 + 12345) & 0x7fffffff; n ^= n >> 11; n = (n * 1597334677) & 0x7fffffff; return (n % 100003) / 100003
def save(im, path): path = os.path.join(OUT, path); os.makedirs(os.path.dirname(path), exist_ok=True); im.save(path, optimize=True); print(path, im.size, os.path.getsize(path))

# ---- the face: twelve frames of strokes that run up and close on themselves. Alpha says how long each dot lasts when it leaves ----
S, ACROSS, DOWN, PERIOD = 128, 4, 3, 4
def noise(x, y, seed, period):
    i, j = np.floor(x), np.floor(y); f, g = x - i, y - j; f, g = f * f * (3 - 2 * f), g * g * (3 - 2 * g); h = lambda a, b: (np.sin(a * 127.1 + np.mod(b, period) * 311.7 + seed * 17.3) * 43758.5453) % 1
    return (h(i, j) * (1 - f) + h(i + 1, j) * f) * (1 - g) + (h(i, j + 1) * (1 - f) + h(i + 1, j + 1) * f) * g
Y = [hx(q) for q in ('FFFFE4', 'FBE94C', 'CFAE1E', '6E570A', '231C04')]
sheet = np.zeros((S * DOWN, S * ACROSS, 4))
U, V = np.meshgrid(-1.12 + 2.24 * (np.arange(S) + .5) / S, 1.12 - 1.16 * (np.arange(S) + .5) / S)
for k in range(ACROSS * DOWN):
    run = PERIOD * k / (ACROSS * DOWN); B, M, hole, dot = skullmap(U, V); L = U * (1 + .25 * (V - .5))
    st, st2, br = noise(L * 24, V * 3 - run, 3, PERIOD), noise(L * 60, V * 5 - run * 2, 8, PERIOD), noise(U * 9, V * 5 - run, 5, PERIOD)
    B = np.where(hole, B, np.clip(B * (.50 + .74 * st) + .34 * (st2 - .55), 0, 1)); C = np.zeros((S, S, 3)); steps = [(0, Y[4] * .7), (.20, Y[3] * .85), (.48, Y[2] * .50 + Y[0] * .20), (.74, Y[1] * .50 + Y[0] * .45), (1.01, Y[0])]
    for (a, p), (b, q) in zip(steps, steps[1:]): m = (B >= a) & (B < b); f = ((B - a) / (b - a))[..., None]; C = np.where(m[..., None], p * (1 - f) + q * f, C)
    C = C + dot[..., None] * (Y[1] - C) * .85; here = (M - .32 + .55 * (br - .5) > .06) | (hole & (M > .5)); edge = here & ~(np.roll(here, 1, 0) & np.roll(here, -1, 0) & np.roll(here, 1, 1) & np.roll(here, -1, 1)); C = np.where(edge[..., None], Y[4], C)
    stay = np.where(hole, .80 + .20 * (1 - br), 1 - br * .9); A = np.where(here, .14 + .86 * np.clip(stay, 0, 1), 0); y, x = k // ACROSS * S, k % ACROSS * S; sheet[y:y + S, x:x + S, :3] = C; sheet[y:y + S, x:x + S, 3] = A
flat = np.concatenate([np.round(np.clip(sheet[..., :3], 0, 1) * 15) / 15, np.round(sheet[..., 3:] * 15) / 15], -1) * (sheet[..., 3:] > 0)  # few tones: smaller, and nearer to the grain of the game
save(Image.fromarray((flat * 255).round().astype('uint8'), 'RGBA'), 'textures/kido/nozarashi_skull.png')

# ---- the eyepatch on the head, twice the grain of the skin: the map of a box of 8, as the head of a skin; and, below, what flies: front, back and strap ----
K, AU = hx('17151B'), hx('C99A3A')
def face(f, x, y):  # x runs from his right on the front, from the back on his right side and from the front on his left
    if f == 'F':
        L = {5: (1, 7), 6: (0, 7), 7: (0, 7), 8: (0, 7), 9: (0, 6), 10: (1, 5), 11: (2, 4)}
        if y in L and L[y][0] <= x <= L[y][1]: a, b = L[y]; return AU if y == 11 or x == b or y == 5 or (y == 10 and x in (a, b)) else K
        return K if 7 <= x <= 15 and y in (5 - (x - 6) // 2, 5 - (x - 6) // 2 - x % 2) else None
    if f == 'R': return K if y in (7 + x // 5, 8 + x // 5) else None
    if f == 'L': return K if y in (1 + (15 - x) // 5, 2) else None
    return K if f == 'B' and y in (3 + x // 2, 4 + x // 2) else None
im = Image.new('RGBA', (64, 64)); put = lambda x, y, c: c is not None and im.putpixel((x, y), tuple(int(round(v * 255)) for v in c) + (255,))
for f, ox in (('R', 0), ('F', 16), ('L', 32), ('B', 48)):
    for y in range(16):
        for x in range(16): put(ox + x, 16 + y, face(f, x, y))
# where the strap reaches the crown on one side and the nape on the other, it goes on
for x in range(16): c = face('F', x, 0); put(16 + x, 15, c)
def inner(x, y):
    if x < y - 6 or 11 - x < y - 5: return None
    if x in (0, 11) or y in (0, 8) or x == y - 6 or 11 - x == y - 5: return AU
    return hx('F1ECDF') if (x, y) in ((3, 2), (7, 3), (5, 5), (9, 2)) else hx('9C3030') if (x, y) in ((5, 2), (6, 2), (3, 4), (8, 5), (9, 5)) else hx('D8D2C4') if (x, y) in ((4, 2), (7, 2), (2, 4), (7, 5)) else K
for y in range(9):
    for x in range(12): c = inner(x, y); put(x, 36 + y, c); put(16 + x, 36 + y, None if c is None else AU if c is AU else K * (1.25 if (x + y) % 5 == 0 else 1))
for y in range(4):
    for x in range(32): put(x, 48 + y, K * (1.3 if y == 0 else 1))
save(im, 'textures/entity/nozarashi_eyepatch.png')

# ---- the sword (8 dots for each sixteenth of the model): bandage, brass, blade, edge, spine ----
im = Image.new('RGBA', (64, 64)); grain = lambda x, y, s: .94 + .11 * rnd(x * 13 + y * 59 + s * 7)
def area(x0, y0, w, h, f):
    for y in range(h):
        for x in range(w): put(x0 + x, y0 + y, np.clip(f(x, y), 0, 1))
area(0, 0, 16, 64, lambda x, y: hx('E6E1D3') * (.62 if (y + x // 2) % 8 < 1 else .84 if (y + x // 2) % 8 == 7 else 1) * grain(x, y, 2))  # turns of cloth, each over the one before
area(16, 0, 32, 16, lambda x, y: hx('A08A50') * (.58 if x % 4 == 0 else 1.14 if x % 4 == 2 else .95) * grain(x, y, 5))                       # ribs of the guard (310)
area(16, 16, 32, 8, lambda x, y: hx('5E4F2C') * grain(x, y, 6))
area(48, 0, 16, 64, lambda x, y: (hx('AEB6C4') if x < 11 else hx('8E97A8')) * (1.10 if x == 2 or x == 3 else .97) * (.90 if rnd(x // 3 + y // 5 * 31) > .88 else 1) * grain(x, y, 3))  # worn steel, a few dull places
area(16, 24, 16, 40, lambda x, y: hx('F6F8FC') * (.90 if (y * 7 + x * 3) % 11 == 0 else 1) * grain(x, y, 4)); area(32, 24, 16, 40, lambda x, y: hx('6A7082') * (1.12 if x < 2 else .97) * grain(x, y, 8))
save(im, 'textures/item/zanpakuto/nozarashi_sealed.png')
# ---- the scabbard: white cloth wound over the wood (104, 105, 113) ----
im = Image.new('RGBA', (64, 64)); area(0, 0, 64, 64, lambda x, y: hx('DAD5C6') * (.60 if (y * 2 + x) % 12 < 1 else .82 if (y * 2 + x) % 12 == 11 else 1.02 if (y * 2 + x) % 12 < 6 else .95) * grain(x, y, 3)); save(im, 'textures/entity/nozarashi_scabbard.png')

# ---- icons: the ones of the approved sheet ----
src = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'icones.py')).read(); src = src.replace("B='/tmp/claude-0/s/306187717434/scratchpad/selada-nozarashi/ic/'", "B=ICONS").split("s=Image.new('RGB'")[0]
ICONS = os.path.join(OUT, 'textures/gui/technique/nozarashi/'); exec(src); print('icons', list(I))
