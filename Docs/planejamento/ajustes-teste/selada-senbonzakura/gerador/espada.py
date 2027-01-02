"""The colours of the sealed sword, from the present anime (Thousand-Year Blood War, eps. 4, 5 and 23): one 64 x 64 sheet and where each part of the model reads it.
Run from the root of the repository with a Python that has Pillow. The shape of the model is not touched.
Blade: 0-16 across (edge to back), 0-64 along. Edge and back sides: 16-24 and 24-32. Gold of guard and pommel: 32-48 x 0-16. Handle: 32-44 x 16-64."""
import json, random
from PIL import Image
R = random.Random(299); A = 'src/main/resources/assets/bleachmod/'
def c(h, k=0): return tuple(max(0, min(255, int(h[i:i + 2], 16) + k)) for i in (0, 2, 4)) + (255,)
im = Image.new('RGBA', (64, 64), c('141826')); px = im.load()
# Blade: white edge, pale steel, a steel blue temper line in slanted steps, and more than half of it almost black.
for y in range(64):
    step = (y % 16) / 16; line = 6.2 + (1.6 if y % 16 < 9 else 0) - (1.1 * step if y % 16 < 9 else 0)
    for x in range(16):
        k = R.randint(-3, 3)
        if x < 2: h = 'FFFFFF' if x == 0 else 'F4F8FF'
        elif x < line - 2: h = 'DCE7F7'
        elif x < line: h = '9DB7DE'
        elif x < line + 1.2: h = '4A6596'
        elif x < 11: h = '1B2136'
        elif x == 12: h = '2B3452'
        else: h = '131724'
        px[x, y] = c(h, k)
    for x in range(16, 24): px[x, y] = c('EEF4FD', R.randint(-4, 2))
    for x in range(24, 32): px[x, y] = c('1A2034' if x % 8 in (3, 4) else '121622', R.randint(-2, 2))
# Pale gold, a little green in its shade.
for y in range(16):
    for x in range(32, 64):
        u = x % 16; h = 'E3DAB0' if y == 0 or u == 0 else '7E7650' if y == 15 or u == 15 else 'C3B784'
        px[x, y] = c(h, R.randint(-6, 6))
# Handle: lilac cloth crossed over pale gold.
for y in range(16, 64):
    for x in range(32, 44):
        u = abs(x - 37.5) / 5.5; v = abs((y - 16) % 8 - 3.5) / 4; d = u * 1.5 + v  # the cloth crosses between the diamonds, lighter where it folds over
        h = 'D2C48C' if d < .45 else '8E8150' if d < .72 else '7C6CA6' if d < .95 else 'DCD0F4' if d < 1.5 else 'BFAEE4' if d < 2.0 else 'A391CE'
        px[x, y] = c(h, R.randint(-4, 4))
im.save(A + 'textures/item/zanpakuto/senbonzakura_sealed.png')

# ---- the shape: same length, same width and same grip as always ----
GOLD, WRAP, SIDES = [8, 0, 12, 4], [8, 4, 11, 16], ('north', 'south', 'east', 'west', 'up', 'down'); TURN = {'origin': [8, 8, 8], 'angle': -45, 'axis': 'z'}
def box(name, a, b, uv): return {'name': name, 'from': [round(v, 3) for v in a], 'to': [round(v, 3) for v in b], 'rotation': TURN, 'faces': {s: {'texture': '#sword', 'uv': uv(s) if callable(uv) else uv} for s in SIDES}}
def gold(name, x0, x1, z0, z1, y0=7, y1=7.5): return box(name, (x0, y0, z0), (x1, y1, z1), GOLD)
def both(name, x0, x1, z0, z1, **k): return [gold(name, x0, x1, z0, z1, **k), gold(name, 16 - x1, 16 - x0, 16 - z1, 16 - z0, **k)]  # the same again after half a turn
def hilt():
    """Cloth, pommel, and the guard of eps. 4, 5 and 198: a long frame, a bar from the blade to each end, and teeth that break the four windows in steps."""
    out = [box('wrapped_handle', (7.35, .45, 7.35), (8.65, 7, 8.65), lambda s: WRAP if s not in ('up', 'down') else [8, 4, 9, 5]), gold('pommel', 7.2, 8.8, 7.2, 8.8, 0, .7)]
    out += both('guard_end', 4.9, 5.42, 6, 10) + both('guard_side', 5.42, 10.58, 6, 6.5) + both('guard_bar', 5.42, 7.0, 7.76, 8.24, y0=7.05, y1=7.45) + [gold('guard_seat', 7.0, 9.0, 7.0, 9.0, 7.03, 7.47)] + both('guard_web', 7.72, 8.28, 6.5, 7.0, y0=7.05, y1=7.45)
    t = dict(y0=7.05, y1=7.45); out += both('guard_tooth', 6.02, 6.46, 6.5, 7.22, **t) + both('guard_step', 5.42, 6.0, 9.02, 9.5, **t) + both('guard_hook', 6.42, 7.0, 8.24, 8.72, **t)
    return out + [gold('habaki', 7.24, 8.76, 7.52, 8.48, 7.5, 9.1)]
LOW, NECK, TIP, N = 7.7, 26.5, 28.2, 18
def bend(y): return .00224 * (y - LOW) ** 2  # the old four steps of the blade, as one curve
def blade():
    out = []
    for i in range(N):
        y0, y1 = (LOW + (NECK - LOW) * k / N for k in (i, i + 1)); b = bend((y0 + y1) / 2); v = i % 4 * 4
        flat = lambda s, v=v: {'south': [0, v, 4, v + 4], 'north': [4, v, 0, v + 4], 'west': [4, 0, 6, 4], 'east': [6, 0, 8, 4]}.get(s, [.5, 0, 2, 1])
        out += [box('blade_surface', (7.47 + b, y0, 7.8), (8.43 + b, y1, 8.2), flat), box('single_cutting_edge', (7.35 + b, y0, 7.97), (7.49 + b, y1, 8.03), [4, 0, 6, 4]), box('blunt_spine', (8.41 + b, y0, 7.75), (8.55 + b, y1, 8.25), [6, 0, 8, 4])]
    M = 7; back = 8.55 + bend(NECK)  # the point closes towards the back
    for i in range(M):
        y0, y1 = (NECK + (TIP - NECK) * k / M for k in (i, i + 1)); u = (i + .5) / M; x0 = lerp(7.40 + bend(NECK), back + .06, u ** 1.7); x1 = back + .12 * u; thin = .2 - .09 * u
        out.append(box('kissaki', (x0, y0, 8 - thin), (max(x0 + .12, x1), y1, 8 + thin), lambda s, u=u: [0, 1, 4 * (1 - u) + .4, 2] if s == 'south' else [4 * (1 - u) + .4, 1, 0, 2] if s == 'north' else [6, 0, 8, 2] if s == 'east' else [4, 0, 6, 2]))
    return out
def lerp(a, b, t): return a + (b - a) * t
def write(f, m):  # one piece of the sword per line
    head = {k: v for k, v in m.items() if k != 'elements'}; open(f, 'w').write(json.dumps(head, indent=2)[:-2] + ',\n  "elements": [\n' + ',\n'.join('    ' + json.dumps(e) for e in m['elements']) + '\n  ]\n}\n')
OLD = {'wrapped_handle', 'steel_pommel', 'pommel', 'window_guard', 'window_cross', 'guard_washer', 'habaki'}
for form in ('', '_shikai', '_bankai', '_senkei'):  # one sword: cloth and guard are the same in every form, and the one he takes from the Senkei is steel again
    f = A + f'models/item/senbonzakura{form}.json'; m = json.load(open(f)); steel = form in ('', '_senkei'); rest = [] if steel else [e for e in m['elements'] if e['name'] not in OLD and not e['name'].startswith('guard')]
    t = {k: v for k, v in m['textures'].items() if k in ('ghost', 'ghost_edge', 'particle')}; t['sword'] = 'bleachmod:item/zanpakuto/senbonzakura_sealed'; m['textures'] = t; m['elements'] = hilt() + (blade() if steel else rest); write(f, m)
