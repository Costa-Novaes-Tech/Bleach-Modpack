"""The wide shapes of the sealed Senbonzakura: one shape where there were many thin lines. They are added to senbonzakura.kdm, and every piece that malhas.py sculpted stays byte by byte.
Channels per vertex: heat (colour, or how dense a veil is), last (0 tears first), flex, ink. Along a rail: x from 0 (behind) to 1 (ahead), y up, z to the side.
Use: python formas.py <assets/bleachmod/kido/senbonzakura.kdm>   (numpy only, no Blender)"""
import gzip, io, math, struct, sys, numpy as np
TAU = math.tau; NEW = {}
def rnd(*k): h = math.sin(sum(v * c for v, c in zip(k, (12.9898, 78.233, 37.719)))) * 43758.5453; return h - math.floor(h)
def sm(a, b, x): t = min(1, max(0, (x - a) / (b - a))); return t * t * (3 - 2 * t)
class Mesh:
    def __init__(s): s.P, s.N, s.U, s.C, s.Q = [], [], [], [], []
    def grid(s, n, m, at):  # at(i, j) -> place, normal, texture, (heat, last, flex, ink)
        b = len(s.P)
        for i in range(n):
            for j in range(m): p, q, t, c = at(i, j); s.P.append(p); s.N.append(q); s.U.append(t); s.C.append(c)
        for i in range(n - 1):
            for j in range(m - 1): s.Q.append((b + i * m + j, b + (i + 1) * m + j, b + (i + 1) * m + j + 1, b + i * m + j + 1))
    def keep(s, name):  # a name belongs to one sword only
        name = 'sb_' + name; NEW[name] = s; print(f'{name:10s} {len(s.P):5d} vertices {len(s.Q):4d} faces')

# ---- the step: one wide smear of his body, whole at the head and thinner behind (ep. 17, 323.6 s). Soft sheets side by side, so that it has a body from every side ----
def blur(name, sheets, n, rows):
    m = Mesh()
    for k in range(sheets):
        off = (k - (sheets - 1) / 2) / max(1, sheets - 1) * 2 if sheets > 1 else 0
        def at(i, j):
            x = i / (n - 1); v = j / (rows - 1) * 2 - 1; grow = .42 + .58 * sm(0, .80, x); front = 1 - .30 * sm(.93, 1, x); wave = .05 * math.sin(x * 7 + k * 2.1) * (1 - x)
            edge = (1 - abs(v) ** 1.7) ** .8 * (1 - .45 * off * off); return (x, v * grow * front * (1 - .14 * off * off) + wave, off * (.35 + .65 * grow)), (0, 0, 1), (x * 1.3 + k * .31, v * 4.6 + k * .7), (edge * sm(0, .62, x) * (1 - .35 * sm(.95, 1, x)), x, 0, 0)
        m.grid(n, rows, at)
    m.keep(name)
blur('blur', 3, 16, 9); blur('blur_far', 1, 8, 5)

# ---- one stroke of a loaded brush: round where it lands, a belly, and a dry end that splits ----
def brush(name, n, hairs):
    m = Mesh(); S = 7
    def belly(x): return (sm(0, .10, x) ** .6) * (1 - .55 * sm(.25, .8, x)) * (1 - sm(.80, 1, x) * .92)
    def at(i, j):
        x = i / (n - 1); a = TAU * j / S; r = max(.015, belly(x)) * (1 + .14 * math.sin(x * 23 + j * 2.4)); return (x, math.sin(a) * r, math.cos(a) * r), (0, math.sin(a), math.cos(a)), (x * 5, j / S), (.1, .95 - .55 * x + .10 * rnd(i, j), 0, .6)
    m.grid(n, S + 1, at)
    for k in range(hairs):  # the hairs that go on alone after the ink is spent
        y0 = (k / max(1, hairs - 1) * 2 - 1) * .38; x0 = .62 + .12 * rnd(k, 1); x1 = .90 + .10 * rnd(k, 2)
        def hair(i, j, y0=y0, x0=x0, x1=x1):
            s = i / 5; a = TAU * j / 3; r = .10 * math.sin(math.pi * min(.999, s * .9 + .08)) ** .7; return (x0 + (x1 - x0) * s, y0 * (1 + .5 * s) + math.sin(a) * r, math.cos(a) * r), (0, math.sin(a), math.cos(a)), (s * 2 + k, j / 3), (.1, .34 - .2 * s, 0, .5)
        m.grid(6, 4, hair)
    m.keep(name)
brush('brush', 22, 5); brush('brush_far', 9, 0)

# ---- the fan that hangs from the blade: x from where it was to where it is, y from the guard to the point (the Thousand-Year Blood War, ep. 4, 80.6 s) ----
m = Mesh(); N, M = 16, 8
def fan(i, j):
    x = i / (N - 1); y = j / (M - 1); long_ = 1 - .16 * (1 - x) ** 2; return (x, y * long_, 0), (0, 0, 1), (x * 1.1, y * 2.6), (sm(0, .75, x) ** 1.2 * (.30 + .70 * sm(.02, .55, y)) * (1 - .18 * sm(.95, 1, y)) * (.55 + .45 * sm(.5, 1, x)), x, 0, 0)
m.grid(N, M, fan); m.keep('fan')

# ---- the spark of a clash: four thick points, two of them long, white in the middle (ep. 23 of the same, 171.0 s). Flat, seen from the front ----
def star(name, long_, neck):
    m = Mesh(); K = 8; R = 7; tips = long_
    def at(i, j):
        a = TAU * j / K / 1; u = i / (R - 1); k = j % K; r = tips[k // 2] if k % 2 == 0 else neck; rr = r * (u ** (.9 if k % 2 == 0 else 1)); return (math.cos(a) * rr, math.sin(a) * rr, 0), (0, 0, 1), (u, j / K), (1 - .95 * sm(.10, 1, u) * (1 if k % 2 == 0 else .75), 1 - .8 * u, 0, .8 if 0 < i else .3)
    m.grid(R, K + 1, at); m.keep(name)
star('star', (1, .52, .80, .60), .15); star('cross', (1, .46, 1, .46), .055)

# ---- the air that bursts from a blade that holds: one soft white cloud whose border runs out in points (eps. 54 and 58, 30.0 s). Flat, seen from the front, and a single sheet: nothing lies over anything ----
def gust(q, points):
    m = Mesh(); K = points * 6; R = 7
    def reach(j):
        k = j % K; p = k // 6; u = abs(k % 6 - 3) / 3; top = .66 + .34 * rnd(p, q); return .40 + .06 * rnd(p, q, 1) + (top - .42) * (1 - u) ** 1.7
    def at(i, j):
        a = TAU * j / K + .10 * (i / (R - 1)) ** 2; s = i / (R - 1); r = reach(j) * s; return (math.cos(a) * r, math.sin(a) * r, 0), (0, 0, 1), (math.cos(a) * r * 1.7 + q * .4, math.sin(a) * r * 1.7), (.62 * (1 - s) ** .75, .9 - .8 * s, 0, 0)
    m.grid(R, K + 1, at); m.keep(f'gust{q}')
gust(0, 11); gust(1, 8)

path = sys.argv[1]; raw = io.BytesIO(gzip.decompress(open(path, 'rb').read())); assert raw.read(4) == b'KDM1'; old = []; OURS = {'blur', 'blur_far', 'brush', 'brush_far', 'fan', 'star', 'cross', 'gust0', 'gust1'}  # what this script once wrote without the prefix
for _ in range(struct.unpack('>H', raw.read(2))[0]):
    start = raw.tell(); name = raw.read(raw.read(1)[0]).decode(); nv, nq = struct.unpack('>HH', raw.read(4)); raw.read(24 + nv * (6 + 4 + 3 + 4) + nq * 8); end = raw.tell(); raw.seek(start); data = raw.read(end - start)
    if name not in NEW and name not in OURS: old.append(data)
out = struct.pack('>4sH', b'KDM1', len(old) + len(NEW)) + b''.join(old)
for name, m in NEW.items():
    P, N_, U, C, Q = (np.array(a, np.float64) for a in (m.P, m.N, m.U, m.C, m.Q)); lo = P.min(0); size = np.maximum(P.max(0) - lo, 1e-6); b = name.encode(); assert len(P) < 65536
    out += struct.pack('>B', len(b)) + b + struct.pack('>HH6f', len(P), len(Q), *lo, *size) + np.round((P - lo) / size * 65535).astype('>u2').tobytes() + np.round(np.clip(U, -31, 31) * 1024).astype('>i2').tobytes() + np.round(np.clip(N_, -1, 1) * 127).astype('i1').tobytes() + np.round(np.clip(C, 0, 1) * 255).astype('u1').tobytes() + Q.astype('>u2').tobytes()
open(path, 'wb').write(gzip.compress(out, 9, mtime=0)); print('kept', len(old), 'new', len(NEW), 'packed', len(gzip.compress(out, 9)))
