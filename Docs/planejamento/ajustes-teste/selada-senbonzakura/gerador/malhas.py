"""Sculpts the meshes of the sealed Senbonzakura in Blender (no window, no render) and packs them in one small file, as those of the Benihime.
Along a rail: x from 0 (behind) to 1 (ahead), y up, z to the side. The others: x along, y up or out, z across; units are blocks.
Channels per vertex: heat (colour), last (0 tears first, 1 tears last), flex (how much it trembles), ink (width of the outline there).
Use: python malhas.py <assets/bleachmod/kido/senbonzakura.kdm> [previews.npz]"""
import bpy, bmesh, sys, struct, math, numpy as np
from mathutils import Vector, noise
TAU = math.tau; MESHES = {}
def rnd(*k): h = math.sin(sum(v * c for v, c in zip(k, (12.9898, 78.233, 37.719, 4.581)))) * 43758.5453; return h - math.floor(h)
def fbm(p, o=4): return noise.fractal(Vector(p), .9, 2.1, o)
def sm(a, b, x): t = min(1, max(0, (x - a) / (b - a))) if a != b else float(x >= a); return t * t * (3 - 2 * t)
def lerp(a, b, t): return a + (b - a) * t
class Raw:
    """Grids and tubes put together before they become a Blender object."""
    def __init__(s): s.v = []; s.uv = []; s.f = []; s.c = []
    def grid(s, n, m, at, wrap=False):  # at(i, j) -> pos, uv, (heat, last, flex, ink)
        b = len(s.v)
        for i in range(n):
            for j in range(m): p, t, c = at(i, j); s.v.append(tuple(p)); s.uv.append(t); s.c.append(c)
        for i in range(n - 1):
            for j in range(m - 1): s.f.append((b + i * m + j, b + (i + 1) * m + j, b + (i + 1) * m + j + 1, b + i * m + j + 1))
        return b
    def tube(s, pts, rad, sides, col, turn=0., uvs=1.):  # col(k) -> channels at that point; a point of radius 0 closes it
        fr = []; T = [Vector(p) for p in pts]; n = len(T); up = Vector((0, 1, 0)); a = None
        for k in range(n):  # the frame is carried along: it never flips where a splinter bends
            d = (T[min(n - 1, k + 1)] - T[max(0, k - 1)]).normalized(); a = d.cross(up if abs(d.y) < .9 else Vector((1, 0, 0))).normalized() if a is None else (a - d * a.dot(d)).normalized(); fr.append((a, d.cross(a)))
        lens = [0]
        for k in range(1, n): lens.append(lens[-1] + (T[k] - T[k - 1]).length)
        s.grid(n, sides + 1, lambda i, j: (T[i] + (fr[i][0] * math.cos(turn + TAU * j / sides) + fr[i][1] * math.sin(turn + TAU * j / sides)) * max(rad[i], 1e-4), (lens[i] * uvs, j / sides * .5), col(i)))
def keep(name, raw, sculpt=None, paint=None, flat=False, weld=1e-5):
    """Through Blender: weld, modifiers, clean normals; then the channels are painted again if asked, and quads are kept."""
    me = bpy.data.meshes.new(name); me.from_pydata(raw.v, [], raw.f); ob = bpy.data.objects.new(name, me); bpy.context.collection.objects.link(ob)
    at = me.attributes.new('chan', 'FLOAT_COLOR', 'POINT'); at.data.foreach_set('color', np.array(raw.c, np.float32).ravel()); t = me.attributes.new('tex', 'FLOAT2', 'POINT'); t.data.foreach_set('vector', np.array(raw.uv, np.float32).ravel())
    if sculpt: sculpt(ob)
    ev = ob.evaluated_get(bpy.context.evaluated_depsgraph_get()); m = ev.to_mesh(); nv = len(m.vertices)
    P = np.empty(nv * 3, np.float32); m.vertices.foreach_get('co', P); P = P.reshape(-1, 3); C = np.empty(nv * 4, np.float32); m.attributes['chan'].data.foreach_get('color', C); C = C.reshape(-1, 4); U = np.empty(nv * 2, np.float32); m.attributes['tex'].data.foreach_get('vector', U); U = U.reshape(-1, 2)
    if paint: 
        for i in range(nv): C[i], U[i] = paint(P[i], C[i], U[i])
    faces = [tuple(f.vertices) for f in m.polygons]; Q = []
    for f in faces:
        if len(f) == 4: Q.append(f)
        elif len(f) == 3: Q.append(f + (f[2],))
        else:
            for k in range(1, len(f) - 1, 2): Q.append((f[0], f[k], f[k + 1], f[min(k + 2, len(f) - 1)]))
    root = {}; key0 = [tuple(k) for k in np.round(P * 2e4).astype(int)]  # every closed piece turns its faces out
    def find(k):
        while root.setdefault(k, k) != k: root[k] = root[root[k]]; k = root[k]
        return k
    for q in Q:
        for i in q[1:]: root[find(key0[i])] = find(key0[q[0]])
    parts = {}
    for n, q in enumerate(Q): parts.setdefault(find(key0[q[0]]), []).append(n)
    for part in parts.values():
        mid = np.mean([P[i] for n in part for i in Q[n]], 0); vol = sum(float(np.dot(np.cross(P[Q[n][2]] - P[Q[n][0]], P[Q[n][3]] - P[Q[n][1]]), P[list(Q[n])].mean(0) - mid)) for n in part)
        if vol < 0:
            for n in part: Q[n] = Q[n][::-1]
    def fn(q): a, b, c, d = (P[i] for i in q); n = np.cross(c - a, d - b); l = np.linalg.norm(n); return n / l if l > 1e-9 else n * 0
    if flat:
        V2, N2, U2, C2, Q2 = [], [], [], [], []
        for q in Q:
            n = fn(q); b = len(V2)
            for i in q: V2.append(P[i]); N2.append(n); U2.append(U[i]); C2.append(C[i])
            Q2.append((b, b + 1, b + 2, b + 3))
        P, N, U, C, Q = map(np.array, (V2, N2, U2, C2, Q2))
    else:  # one normal per place, so that the outline has no cracks where the texture closes
        key = np.round(P / max(weld, 1e-5)).astype(np.int64); _, same = np.unique(key, axis=0, return_inverse=True); same = same.ravel(); acc = np.zeros((same.max() + 1, 3))
        for q in Q:
            a, b, c, d = (P[i] for i in q); n = np.cross(c - a, d - b)
            for i in set(same[list(q)]): acc[i] += n
        N = acc[same]; l = np.linalg.norm(N, axis=1, keepdims=True); N = np.where(l > 1e-9, N / np.maximum(l, 1e-9), [1, 0, 0]); Q = np.array([q for q in Q if np.linalg.norm(np.cross(P[q[2]] - P[q[0]], P[q[3]] - P[q[1]])) > 1e-9])
    MESHES[name] = (P, N, U, np.clip(C, 0, 1), Q); ev.to_mesh_clear(); bpy.data.objects.remove(ob); print(f'{name:12s} {len(P):5d} vertices {len(Q):4d} faces  {np.round(P.min(0), 2)} {np.round(P.max(0), 2)}')
def modifier(kind, **k):
    def go(ob):
        m = ob.modifiers.new(kind, kind)
        for a, v in k.items(): setattr(m, a, v)
    return go
def strokes(name, list_, sides=3, heat=.02):  # lines of the pen: thin at both ends
    r = Raw()
    for pts, w in list_:
        n = len(pts); r.tube(pts, [w * math.sin(math.pi * min(1, max(0, (k + .0) / (n - 1)))) ** .7 for k in range(n)], sides, lambda k: (heat, .55, .3, .6))
    keep(name, r)


def taper(s, lo=.02, k=.7): return max(lo, math.sin(math.pi * min(1, max(0, s)))) ** k

# ---- 1. the flat cut: only its edge. A thin standing blade of air, bent as a bracket, white where it cuts; behind, it comes apart in hairs ----
LOOP = [(0, .17), (.50, -.02), (.40, -.15), (0, -.09), (-.40, -.15), (-.50, -.02)]; HOT = [1, 1, .66, .44, .34, .86]
def tall(x): return (min(1, x / .74) ** 1.5) * (1 - max(0, (x - .74) / .26) ** 2.4) ** .85 + .012
def edge(name, n, hairs):
    r = Raw(); m = len(LOOP)
    def f(i, j):
        u = i / (n - 1); x = .16 + .84 * (1 - (1 - u) ** 1.25); y, z = LOOP[j % m]; h = tall(x); wob = .05 * fbm((x * 9, 3, 0)) * h
        return (x, y * h * (1 - .10 * (y < 0)) + wob, z * (.35 + .65 * h)), (x * 10, j / m), (HOT[j % m], .10 + .88 * x, .3, (.35 + .65 * h) * (1.15 if j % m in (1, 5) else .8))
    r.grid(n, m + 1, f)
    for k in range(hairs):
        x0 = .02 + .16 * rnd(k, 1); x1 = .36 + .24 * rnd(k, 2); y = lerp(-.34, .36, (k + .5) / hairs) ; q = 9
        r.tube([(lerp(x0, x1, s), y * tall(lerp(x0, x1, s) + .22) * (1.15 - .35 * s) + .02 * math.sin(s * 5 + k), -.05 - .30 * rnd(k, 3) * (1 - s)) for s in np.linspace(0, 1, q)], [(.030 + .022 * rnd(k, 4)) * taper(s * .97 + .015, .01, .8) for s in np.linspace(0, 1, q)], 4, lambda i: (.95 if k % 2 else .55, .06 + .45 * i / (q - 1), .8, .6))
    keep(name, r)
edge('edge', 34, 7); edge('edge_far', 12, 0)
strokes('edge_pen', [([(x + l * s, .10 * (rnd(k, 5) - .5), z - .05 * math.sin(3.14 * s)) for s in np.linspace(0, 1, 6)], .010 + .009 * rnd(k, 4)) for k in range(13) for x, l, z in [(.40 + .50 * rnd(k, 1), .05 + .10 * rnd(k, 2), -.10 - .62 * rnd(k, 3) ** 1.6)]])  # the pencil, close to the edge and nowhere else

# ---- a line: what stays in the air, the edge of the still blade, a thread of air. Radius 1 in its middle ----
def line(name, n, sides, full=.6):
    r = Raw(); r.tube([(s, 0, 0) for s in np.linspace(0, 1, n)], [taper(s, .02, full) for s in np.linspace(0, 1, n)], sides, lambda k: (1, .15 + .75 * abs(.5 - k / (n - 1)) * 2 if name == 'line' else .5, .4, .35 + .65 * taper(k / (n - 1))), turn=.785, uvs=6); keep(name, r)
line('line', 25, 4); line('line_far', 9, 3); line('air', 14, 3)

# ---- 2. the step: strokes of his own colours pulled along the way: black of the clothes, white of the scarf and the coat (ch. 140, ep. 17 and 52). y in blocks from the ground ----
BLACK = [(1.79, .030), (1.70, .040), (1.62, .022), (1.33, .034), (1.22, .042), (1.10, .034), (.98, .038), (.80, .040), (.66, .046), (.54, .030), (.42, .040), (.29, .034), (.17, .018)]; PALE = [(1.50, .026), (1.43, .018), (1.56, .012), (1.04, .016), (.86, .014), (.60, .012), (.22, .013)]
def smear(name, bands, many, seed, sides=4, n=9):
    r = Raw()
    for k in range(many):
        y, w = bands[k % len(bands)]; y += .09 * (rnd(k, seed) - .5); w *= .55 + .7 * rnd(k, seed, 6); a = .42 * rnd(k, seed, 1) ** 1.3; b = 1 - .16 * rnd(k, seed, 2) ** 2; z = (rnd(k, seed, 3) - .5) * .50; b0 = len(r.v)
        r.tube([(lerp(a, b, s), y + .025 * math.sin(s * 5 + k) * (1 - s), z * (1.25 - .35 * s)) for s in np.linspace(0, 1, n)], [w * (s ** .75) * max(0, 1 - max(0, (s - .82) / .18) ** 2) ** .6 + .0012 for s in np.linspace(0, 1, n)], sides, lambda i: ((1 if k % 3 else .62), min(1, .04 + .74 * lerp(a, b, i / (n - 1)) + .20 * rnd(k, seed, 4)), .3, .8), uvs=7)
        for i in range(b0, len(r.v)): x, yy, zz = r.v[i]; c = z * (1.25 - .35 * ((x - a) / max(.01, b - a))); r.v[i] = (x, yy, c + (zz - c) * .35)  # flat, as pulled cloth
    keep(name, r)
smear('smear_ink', BLACK, 34, 1); smear('smear_white', PALE, 13, 2); smear('smear_far', BLACK, 9, 3, 3, 5)
def rise(name, seed, many, heat):
    strokes(name, [([(z, lerp(y0, y1, s), (rnd(k, seed, 3) - .5) * .34) for s in (0, .33, .66, 1)], .007 + .010 * rnd(k, seed, 4) ** 2) for k in range(many) for z, y0, y1 in [((k + .15 + .8 * rnd(k, seed, 5)) / many * .80 - .40, .02 + .80 * rnd(k, seed) ** 1.6, 1.15 + .78 * rnd(k, seed, 1))]], 3, heat)
rise('rise_ink', 1, 9, .02); rise('rise_white', 2, 8, 1)

# ---- the cut that opens: a lens with needle points; and the splinters of air that leave through it, to one side more than the other (ep. 17; white, never blood) ----
def slit():
    r = Raw(); n = 17; r.tube([(s - .5, 0, 0) for s in np.linspace(0, 1, n)], [math.sin(math.pi * s) ** 1.7 + .012 for s in np.linspace(0, 1, n)], 6, lambda k: (1, .1 + .5 * math.sin(math.pi * k / (n - 1)), .2, .3 + .7 * math.sin(math.pi * k / (n - 1))), turn=.52, uvs=2)
    r.v = [(x, y, z * .45) for x, y, z in r.v]; keep('slit', r)
slit()
def lasca(r, root, d, l, w, bend, k, n=7):
    d = Vector(d).normalized(); pts = [Vector(root) + d * (l * s) + Vector(bend) * (l * s * s) for s in np.linspace(0, 1, n)]
    r.tube(pts, [w * (.35, .85, 1, .86, .62, .34, 0)[i] for i in range(n)], 4, lambda i: ((.62, .9, 1, 1, .96, .8, .5)[i], .10 + .80 * i / (n - 1) + .08 * rnd(k, 9), .5 * i / (n - 1), (.7, 1, 1, 1, .8, .6, .3)[i]), turn=k, uvs=1.6)
def spray(q, many=13):
    r = Raw()
    for k in range(many):
        main = k % 4 != 3; x = (k + .5 * rnd(k, q)) / many - .5; x *= .86; l = (.28 + 1.15 * rnd(k, q, 1) ** 2) * (1 if main else .45) * (1.15 - 1.0 * abs(x)); s = 1 if main else -1
        lasca(r, (x, .02 * s, .10 * (rnd(k, q, 2) - .5)), (x * 2.5 + .40, s * (1 + .3 * rnd(k, q, 3)), (rnd(k, q, 4) - .5) * 1.7), l, .013 + .026 * rnd(k, q, 5) ** 1.6 * (1 if main else .7), (.34 * (1 if k % 2 else -.4), -.22 * s * rnd(k, q, 6), .1), k)
    keep(f'spray{q}', r)
for q in range(3): spray(q)
def low(q, many=9):  # at the ankle everything stays low and goes to the sides
    r = Raw()
    for k in range(many): s = 1 if k % 2 else -1; lasca(r, (s * (.05 + .20 * rnd(k, q)), .01, .05 * (rnd(k, q, 2) - .5)), (s, .12 + .34 * rnd(k, q, 3), (rnd(k, q, 4) - .5) * 1.5), .26 + .42 * rnd(k, q, 1), .016 + .018 * rnd(k, q, 5), (0, .16 * rnd(k, q, 6), 0), k)
    keep(f'low{q}', r)
for q in range(2): low(q)

# ---- his image, when only the image goes: a man standing, drawn in strokes. x ahead of him, y up, z to his right ----
def figure():
    B = []; W = []; ring = lambda a, rx, rz: (math.cos(a) * rx, math.sin(a) * rz)
    def fall(L, a, y0, y1, r0, r1, w, off=0., n=5, wave=.012): L.append(([((ring(a, *r0)[0] * (1 - s) + ring(a, *r1)[0] * s) + wave * math.sin(s * 7 + a * 3), lerp(y0, y1, s), off + ring(a, *r0)[1] * (1 - s) + ring(a, *r1)[1] * s) for s in np.linspace(0, 1, n)], w))
    for k in range(26): a = TAU * (k + .5 * rnd(k, 1)) / 26; fall(B, a, .80 + .05 * rnd(k, 2), .04 + .10 * rnd(k, 3), (.13, .21), (.19, .29), .013 + .013 * rnd(k, 4))  # the wide trousers
    for k in range(18): a = TAU * (k + .4 * rnd(k, 5)) / 18; fall(B, a, 1.40 - .04 * rnd(k, 6), .74 + .10 * rnd(k, 7), (.12, .22), (.13, .20), .012 + .012 * rnd(k, 8))
    for side in (-1, 1):
        for k in range(8): a = TAU * k / 8; fall(B, a, 1.40, .72 + .10 * rnd(k, 9, side), (.06, .07), (.11, .10), .011 + .010 * rnd(k, 10), side * .32)  # sleeves
        for k in range(2): fall(W, 2 + k * 2, .74, .62, (.05, .05), (.04, .05), .014, side * .32, 3, 0)
    for k in range(30):  # hair: from the crown over a round head; long only behind, to the shoulders; the face stays open
        a = TAU * (k + .5 * rnd(k, 11)) / 30; c = math.cos(a); y1 = 1.33 + .10 * rnd(k, 12) if c < -.45 else 1.56 + .06 * rnd(k, 12) if c < .30 else 1.735 - .05 * rnd(k, 12); q = [(1.885, .04), (1.87, .13), (1.80, .205), (1.68, .225), (1.56, .215), (1.45, .20)]; q = [p for p in q if p[0] > y1 + .02] + [(y1, .20)]; B.append(([(math.cos(a) * r0 * 1.02, y, math.sin(a) * r0) for y, r0 in q], .010 + .010 * rnd(k, 13)))
    for side in (-1, 1): B.append(([(.10, 1.60, side * .17), (.17, 1.52, side * .13), (.20, 1.47, side * .05)], .008))  # the jaw
    for k in range(5): a = -.9 + .45 * k; B.append(([(math.cos(a) * .19, y, math.sin(a) * .20) for y in (1.66, 1.58, 1.50)], .006))  # the face, only hinted
    for side in (-1, 1):
        for k in range(3): B.append(([(.02 - .05 * k, 1.44 - .02 * s, side * (.12 + .26 * s)) for s in (0, .5, 1)], .014))  # shoulders
    for k in range(6): y = 1.395 + .024 * k; W.append(([(math.cos(a) * .17, y + .02 * math.sin(a * 2 + k), math.sin(a) * .19) for a in np.linspace(k, k + 5.2, 9)], .019))  # the scarf
    for k in range(3): W.append(([(.10 - .07 * k, 1.875, -.10), (.09 - .07 * k, 1.90, .02), (.10 - .07 * k, 1.84, .15)], .013))  # what holds his hair
    for k in range(9): a = .5 + k * .7; fall(W, a, 1.34, .22 + .2 * rnd(k, 15), (.15, .245), (.215, .315), .010 + .006 * rnd(k, 16))  # the white coat over it
    W.append(([(math.cos(a) * .15, .80, math.sin(a) * .225) for a in np.linspace(-2.2, 2.2, 8)], .020))  # the sash
    strokes('figure_ink', B); strokes('figure_white', W, 3, 1)
figure()

# ---- a scratch on the ground: a thin line cut by hand, in pieces with points. x along the rail, z across (1 to each side), flat ----
def scratch(name, pieces, seed):
    r = Raw()
    for k in range(pieces):
        a = max(0, (k - .22 - .2 * rnd(k, seed)) / pieces) if k else .0; b = min(1, (k + 1.12 + .25 * rnd(k, seed, 1)) / pieces) if k < pieces - 1 else 1; n = 14; o = .9 * (rnd(k, seed, 2) - .5) * (pieces > 1); w = .55 + .45 * rnd(k, seed, 4)
        r.grid(n, 2, lambda i, j: ((lerp(a, b, i / (n - 1)), 0, o * (1 - i / (n - 1)) + .25 * (rnd(k, i, seed) - .5) + (1 if j else -1) * w * taper(i / (n - 1), .03, .55) * (.75 + .5 * rnd(k, i, seed + 1))), (lerp(a, b, i / (n - 1)) * 9, j * .3), (1 if j else .85, .5, 0, 1)))
    keep(name, r)
scratch('scratch', 3, 1); scratch('scratch_one', 1, 2)
# ---- dust: one ring is enough, since everything in it falls evenly to its border ----
r = Raw(); r.grid(2, 11, lambda i, j: ((math.cos(TAU * j / 10) * i, math.sin(TAU * j / 10) * i, 0), (math.cos(TAU * j / 10) * i, math.sin(TAU * j / 10) * i), (1 - i, 1, 0, 0))); keep('cloud', r)
# ---- the blow that comes, and goes on in two: three strokes side by side ----
r = Raw()
for k in range(3): r.tube([(s, (k - 1) * .15 * (1 + .2 * s), .05 * math.sin(s * 3 + k)) for s in np.linspace(.06 * k, 1 - .05 * k, 10)], [.042 * taper(s, .02, .8) for s in np.linspace(0, 1, 10)], 4, lambda i: (.95, .15 + .7 * i / 9, .4, .4 + .6 * taper(i / 9)), turn=.785, uvs=3)
keep('blow', r)

names = list(MESHES); data = struct.pack('>4sH', b'KDM1', len(names))
for n in names:
    P, N, U, C, Q = MESHES[n]; assert len(P) < 65536; lo = P.min(0); size = np.maximum(P.max(0) - lo, 1e-6); b = n.encode(); data += struct.pack('>B', len(b)) + b + struct.pack('>HH6f', len(P), len(Q), *lo, *size)
    data += np.round((P - lo) / size * 65535).astype('>u2').tobytes() + np.round(np.clip(U, -31, 31) * 1024).astype('>i2').tobytes() + np.round(N * 127).astype('i1').tobytes() + np.round(C * 255).astype('u1').tobytes() + Q.astype('>u2').tobytes()
import gzip; open(sys.argv[1], 'wb').write(gzip.compress(data, 9, mtime=0)); print('bytes', len(data), 'packed', len(gzip.compress(data, 9)))
if len(sys.argv) > 2: np.savez(sys.argv[2], **{f'{n}/{k}': a for n in names for k, a in zip('PNUCQ', MESHES[n])})
