"""Sculpts the meshes of the sealed Benihime in Blender (no window, no render) and packs them in one small file.
x: ahead or along; y: up, or out of the flat side; z: across. Units are blocks where the drawing has a fixed size, 1 where the game scales it.
Channels per vertex: heat (colour), last (0 tears first, 255 tears last), flex (how much it trembles), ink (width of the outline there).
Use: python malhas.py <assets/bleachmod/kido/benihime.kdm> [previews.npz]"""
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
        fr = []; T = [Vector(p) for p in pts]; n = len(T); up = Vector((0, 1, 0)); u = 0
        for k in range(n):
            d = (T[min(n - 1, k + 1)] - T[max(0, k - 1)]).normalized(); a = d.cross(up if abs(d.y) < .9 else Vector((1, 0, 0))).normalized(); fr.append((a, d.cross(a)))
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
def strokes(name, list_, sides=3):  # lines of the pen: thin at both ends
    r = Raw()
    for pts, w in list_:
        n = len(pts); r.tube(pts, [w * math.sin(math.pi * min(1, max(0, (k + .0) / (n - 1)))) ** .7 for k in range(n)], sides, lambda k: (.02, .55, .3, 0))
    keep(name, r)

# ---- 1. the draw: one stroke of the brush in steel. A thin crescent of pressed air, edge ahead; its fibres run along the arc, as the blade ran. x is 0 in the middle of the edge; half span 1 ----
def cut(name, seed, n=27, rows=(0, .12, .26, .48, .74, 1)):
    r = Raw()
    def at(side):
        def f(i, j):
            v = j / (n - 1) * 2 - 1; a = abs(v + .10 * (1 - v * v)); prof = max(0, 1 - abs(v) ** 2.0) ** 1.05; u = rows[i]; L = .56 * prof * (1 + .10 * fbm((v * 3, seed, 0)) * u) + .004; thick = (0, .42, .85, 1, .66, 0)[i] * .085 * prof
            x = -.62 * v * v - .10 * v - L * u; y = v - .10 * v * u * prof; z = side * thick + .035 * math.sin(v * 3.1 + seed) * u * prof
            return (x, y, z), (v * 1.5, u * .5 + (.5 if side < 0 else 0)), ((1, 1, .90, .74, .52, .24)[i], (1, .95, .80, .52, .28, .05)[i] * (.62 + .38 * prof), u * .6, (1.3, 1.1, 1, 1, .8, .6)[i] * (.30 + .70 * prof))
        return f
    a = at(1); b = at(-1); r.grid(len(rows), n, a); r.grid(len(rows), n, lambda i, j: b(i, n - 1 - j)); keep(name, r)
cut('cut0', 1)

# ---- 2. Byakurai: a straight smooth bar. radius 1, four blocks a piece ----
def bar(name, sides, rings, seed):
    r = Raw()
    r.grid(rings, sides + 1, lambda i, j: ((4 * i / (rings - 1), *(math.cos(TAU * j / sides) * k for k in [1]), math.sin(TAU * j / sides)), (4 * i / (rings - 1), j / sides), (.42, .30 + .5 * rnd(i % (rings - 1), j % sides, seed), .35, 1)))
    keep(name, r)
bar('bar', 12, 5, 0); bar('bar_far', 6, 2, 0)
for q in range(3):  # its outline is many parallel strokes of the pen, long, broken, some of them loose from it (ch. 401)
    L = []
    for k in range(11):
        a = TAU * (k + rnd(k, q) * .7) / 11; x0 = 3.3 * rnd(k, q, 2); l = .45 + 1.5 * rnd(k, q, 3); rad = 1.0 + (.03 if k % 3 else .16 + .16 * rnd(k, 7)); L.append(([(x0 + l * s, math.cos(a + .05 * s) * rad, math.sin(a + .05 * s) * rad) for s in (0, .3, .7, 1)], .045 + .05 * rnd(k, q, 4)))
    strokes(f'bar_ink{q}', L)
def pointed(name, sides, stops, prongs, seed, length, close=True, heat=lambda u: .5):
    """A bar whose end is torn in long points."""
    r = Raw(); n = len(stops); tip = [lerp(.62, 1, rnd(p, seed)) for p in range(prongs)]
    def f(i, j):
        a = TAU * j / sides; p = (j % sides) / sides * prongs; k = int(p); w = abs(p - k - .5) * 2; u, rad = stops[i]; end = tip[k % prongs] * (1 - .55 * w ** 1.2)
        if i == n - 1: u = lerp(stops[-2][0] + .04, 1, end); rad = rad * (1 - .75 * (1 - w)) * lerp(.8, 1.3, rnd(k, seed, 5))
        return (u * length, math.cos(a) * rad, math.sin(a) * rad), (u * length, j / sides), (heat(u), 1 - u * .8, .4 * u, lerp(1, .5, u))
    r.grid(n, sides + 1, f); keep(name, r)
pointed('bar_end', 15, [(0, 1), (.18, .96), (.40, .80), (.58, .56), (1, .62)], 5, 3, 3.0, heat=lambda u: .46 - .22 * u)
def head():  # what the target sees coming (ep. 297): a white ball with a hard red ring, and flames swept back
    r = Raw(); S = 14; prof = [(1.25, 0), (1.12, .52), (.78, .96), (.30, 1.22), (-.35, 1.26), (-1.1, 1.08), (-2.6, .55)]; n = len(prof)
    def f(i, j):
        a = TAU * j / S; x, rad = prof[i]; k = j % S
        if i == n - 1: x = -1.35 - (2.3 if k % 2 else .5) * (.45 + .55 * rnd(k, 8)); rad = .62 if k % 2 else .98
        return (x, math.cos(a) * rad, math.sin(a) * rad), (x, j / S), ((1, 1, .95, .82, .52, .34, .12)[i], sm(-3, 1, x), .5 * (i > 3), 1 if i else .6)
    r.grid(n, S + 1, f); keep('head', r)
head()
def crown(name, horns, seed):  # the bar tears what it enters: horns of light that open around the wound
    r = Raw()
    for k in range(horns):
        a = TAU * (k + .5 * (rnd(k, seed) - .5)) / horns; l = lerp(.7, 1.75, rnd(k, seed, 1)) if k % 2 else lerp(.45, .85, rnd(k, seed, 2)); at = lambda rad, x: (x, math.cos(a) * rad, math.sin(a) * rad)
        r.tube([at(.55, .12), at(.95 + .25 * l, .02), at(1.05 + .75 * l, -.22 * l), at(1.0 + 1.05 * l, -.62 * l)], [.30, .27, .14, 0], 4, lambda q: ((1, .80, .50, .16)[q], (.9, .7, .4, .1)[q], q * .25, (1, 1, .8, .5)[q]), turn=k)
    keep(name, r)
crown('crown', 13, 2)
def hole():
    r = Raw(); S = 18
    def f(i, j): a = TAU * j / S; k = j % S; rad = (0, .62 + .20 * rnd(k, 3), 1.0 + (.45 * rnd(k, 5) if k % 2 else -.12))[i]; return ((.0, .004, 0)[i], math.cos(a) * rad, math.sin(a) * rad), (rad, j / S), ((.0, .02, .20)[i], (1, .8, .2)[i], 0, 0)
    r.grid(3, S + 1, f); keep('hole', r)
hole()
for q in range(3):  # what is left when it breaks: threads that come loose and curl
    r = Raw()
    for k in range(4):
        n = 9; a0 = TAU * k / 4 + q; x0 = -.3 + rnd(k, q) * 1.1; l = 2.8 + 1.1 * rnd(k, q, 2); pts = [(x0 + l * s, (.55 + .35 * s) * math.cos(a0 + 2.2 * s * (1 if k % 2 else -1) + .5 * math.sin(6 * s + k)), (.55 + .35 * s) * math.sin(a0 + 2.2 * s * (1 if k % 2 else -1))) for s in np.linspace(0, 1, n)]
        r.tube(pts, [(.17 + .10 * rnd(k, q, 4)) * math.sin(math.pi * (s * .94 + .03)) ** .6 for s in np.linspace(0, 1, n)], 4, lambda i: (.30 + .15 * (k % 2), .25 + .6 * abs(i / (n - 1) - .5) * 2, .8, .8))
    keep(f'thread{q}', r)

# ---- 3. Rikujokoro: a plank of solid light. x from .30 to about 2.1, wider outside, its end torn like cloth or feathers ----
def plank(seed, name='plank', cols=13, rows=(0, .24, .62, .86, 1)):
    r = Raw(); half = lambda x: lerp(.17, .385, min(1, (x - .30) / 1.7))
    ends = []
    notch = {2 + int(4 * rnd(seed, 1)): .20 + .14 * rnd(seed, 2), 7 + int(4 * rnd(seed, 3)): .10 + .16 * rnd(seed, 4)}
    for j in range(cols):  # a cloth torn by hand: uneven all along, with one or two deep tears, and never two alike
        ends.append(2.09 - notch.get(j, .10 * rnd(j, seed) ** 1.3 + (.055 if j % 2 else 0)) + .06 * abs(j / (cols - 1) * 2 - 1) ** 6 * rnd(seed, j, 5))
    def f(i, j):
        v = j / (cols - 1) * 2 - 1; u = rows[i]; x = .30 + (ends[j] - .30) * u if i >= len(rows) - 3 else .30 + 1.8 * u * .97; x = min(x, ends[j] - (len(rows) - 1 - i) * .02); w = half(x); edge = (.012 * fbm((x * 5, seed, v)) + .010 * fbm((x * 14, seed + 4, v))) * abs(v) ** 6
        return (x, 0, v * (w + edge * 2)), (x, v * w), (0, 0, 0, 0)
    r.grid(len(rows), cols, f)
    def sculpt(ob):
        for v in ob.data.vertices:  # it is not a board: it swells along its middle, and light runs in shallow veins from the body to the tears
            x, y, z = v.co; w = half(x); q = abs(z) / w; v.co.y += .030 * (1 - q ** 2.2) + .010 * math.sin(z / w * 9.5 + seed * 2 + .5 * math.sin(x * 3)) * (1 - q ** 4) + .014 * math.sin(x * 2.6 + seed)
        modifier('SOLIDIFY', thickness=.072, offset=0., use_even_offset=False)(ob)
    def paint(p, c, u):
        x, y, z = p; w = half(x); q = abs(z) / w; end = np.interp(z / w, np.linspace(-1, 1, cols), ends); left = end - x; vein = .5 + .5 * math.sin(z / w * 9.5 + seed * 2 + .5 * math.sin(x * 3)); heat = .80 - .46 * sm(.60, 1, q) - .36 * (1 - sm(.0, .17, left)) - .20 * (1 - sm(.30, .62, x)) + .12 * (vein - .5) * sm(.3, 1.4, x)
        return (heat, 1 - .85 * sm(.35, 2.05, x) + .05 * rnd(x, z), .5 * sm(.6, 2.1, x), lerp(1, .55, 1 - sm(0, .1, left))), (x, z)
    keep(f'{name}{seed}', r, sculpt, paint)
    if name != 'plank': return
    L = []  # hair along the torn end and the sides, and hatching where they bite (ch. 142 and 266)
    for k in range(14):
        v = -.92 + 1.84 * k / 13 + .06 * rnd(k, seed); e = np.interp(v, np.linspace(-1, 1, cols), ends); w = half(e); a = .08 + .20 * rnd(k, seed, 2); y = .050 * (1 if k % 2 else -1); L.append(([(e - a, y, v * w * .97), (e - a * .4, y * .9, v * w), (e + .02 + .07 * rnd(k, seed, 3), y * .2, v * w * 1.02)], .0055 + .004 * rnd(k, 6)))
    for k in range(6): v = -.8 + 1.6 * k / 5; a = .16 + .30 * rnd(k, seed, 7); L.append(([(.32, .062 * (1 if k % 2 else -1), v * .17), (.32 + a * .5, .064 * (1 if k % 2 else -1), v * .185), (.32 + a, .062 * (1 if k % 2 else -1), v * .20)], .0065))
    for k in range(4): s = 1 if k % 2 else -1; x = .7 + 1.1 * rnd(k, seed, 8); L.append(([(x, .0, s * half(x) * 1.03), (x + .16, 0, s * half(x + .16) * 1.05), (x + .34, 0, s * (half(x + .34) + .035))], .006))
    strokes(f'plank_ink{seed}', L)
for q in range(3): plank(q)
plank(0, 'plank_far', 5, (0, .5, 1))

# ---- 4. Senju Koten Taiho: a spindle, sharp ahead, torn behind in a few hooks. x from +.5 to -.5, radius 1 ----
def bolt(seed, sides=13):
    r = Raw(); prof = [(.5, 0), (.445, .13), (.36, .36), (.23, .66), (.06, .91), (-.12, 1), (-.29, .96), (-.40, .86)]; n = len(prof) + 3; hooks = 3 + seed % 2; turn = seed * 1.3
    def f(i, j):
        k = j % sides; a = TAU * k / sides; p = (a + turn) / TAU * hooks; near = 1 - abs((p % 1) - .5) * 2; which = int(p) % hooks; tall = .55 + .45 * rnd(which, seed); lump = 1 + .05 * fbm((math.cos(a) * 1.4, math.sin(a) * 1.4, seed + i * .3))
        if i < len(prof): x, rad = prof[i]; rad *= lump; x -= .0 if i < 6 else .03 * near * (i - 5)
        elif i == n - 1: return (-.13, 0, 0), (1.9, j / sides * 1.5), (.95, .30, 0, .2)
        elif i == n - 2: return (-.30, math.cos(a) * .56, math.sin(a) * .56), (2.4, j / sides * 1.5), (.70, .14, .5, .2)
        else: hook = near ** 2.6 * tall; x = -.36 - .16 * hook + .06 * (1 - near); rad = lerp(.70, .60 + .25 * tall, near) * lump
        return (x, math.cos(a) * rad, math.sin(a) * rad), ((.5 - x) * 3, j / sides * 1.5), ((.30, .40, .60, .74, .82, .84, .78, .66, .26)[i], sm(-.55, .45, x), sm(.1, -.5, x) * .8, (.7, .9, 1, 1, 1, 1, 1, .9, .55)[i])
    r.grid(n, sides + 1, f); keep(f'bolt{seed}', r)
    L = []
    for k in range(11):  # the pen goes past the shape at its back, and hatches under its nose (ch. 402)
        a = TAU * (k + .5 * rnd(k, seed)) / 11; x = -.16 - .20 * rnd(k, seed, 1); l = .16 + .24 * rnd(k, seed, 2); L.append(([(x - l * s, math.cos(a) * (1.02 + .05 * s), math.sin(a) * (1.02 + .05 * s)) for s in (0, .4, 1)], .040 + .030 * rnd(k, 3)))
    for k in range(7): a = TAU * k / 7 + seed; L.append(([(.40 - .20 * s, math.cos(a) * lerp(.30, .78, s), math.sin(a) * lerp(.30, .78, s)) for s in (0, .5, 1)], .035))
    strokes(f'bolt_ink{seed}', L)
for q in range(3): bolt(q)
def bolt_far():
    r = Raw(); prof = [(.5, 0), (.25, .62), (-.12, 1), (-.45, .7)]; r.grid(4, 7, lambda i, j: ((prof[i][0] - (.12 if i == 3 and j % 2 else 0), math.cos(TAU * j / 6) * prof[i][1], math.sin(TAU * j / 6) * prof[i][1]), ((.5 - prof[i][0]) * 3, j / 6), ((.3, .7, .85, .3)[i], (1, .7, .4, .1)[i], 0, 1))); keep('bolt_far', r)
bolt_far()

# ---- the star: four clean points, white almost to its border, and only the border toothed, up and down (ch. 402, ep. 300). Blocks, from its middle, 2.2 over the ground; turned to who looks ----
UP, DOWN, WIDE, HOLLOW = 5.1, 2.2, 4.0, .60
def edge(a):  # where the clean shape ends in that direction
    c, s_ = abs(math.cos(a)) + 1e-6, abs(math.sin(a)) + 1e-6; return ((c / WIDE) ** HOLLOW + (s_ / (UP if math.sin(a) > 0 else DOWN)) ** HOLLOW) ** (-1 / HOLLOW)
def angles(n):  # closer together at the four points, so that they stay sharp
    out = []
    for q in range(4):
        for k in range(n // 4): t = k / (n // 4); out.append(TAU / 4 * (q + t - .115 * math.sin(TAU * t) * 1.0))
    return out
def star(name, n, rows, teeth, seed=5):
    r = Raw(); A = angles(n); jag = []
    for j, a in enumerate(A):
        tip = j % (n // 4) == 0; side = abs(math.sin(2 * a)); R = edge(a); jag.append(R if tip else R * (1 + teeth * side ** .5 * ((.03 + .17 * rnd(j, seed) ** 1.5) if j % 2 else -.05 - .06 * rnd(j, seed))))
    def at(side):
        def f(i, j):
            j %= n; a = A[j]; u = rows[i]; R = edge(a); out = u * R if u < .93 else jag[j]; x, y = math.cos(a) * out, math.sin(a) * out
            if u == 1 and j % 2 and teeth: y += math.copysign(.12 * abs(math.sin(2 * a)) * R * rnd(j, 7), math.sin(a))  # the teeth are pulled up and down, never sideways
            y = max(-DOWN, y); near = math.hypot(x / 1.7, y / 1.9); z = side * (.80 * math.exp(-near * near * 1.3) + .13 * (1 - u) + (.05 if u < 1 else 0)) * (0 if u == 1 else 1)
            heat = 1.0 if u < .78 else .90 if u < .85 else .46 if u < .95 else .24; far = math.hypot(x, y) / (WIDE if abs(math.cos(a)) > .7 else UP)
            return (x, y, z), (y * .5 + 3, x * .5 + 3), (heat, min(.95, .04 + .78 * min(1, math.hypot(x / 2.3, y / 2.5)) ** 1.1 + .13 * far), .25 * u, (1 if u < 1 else .75))
        return f
    f, g = at(1), at(-1); m = n + 1; r.grid(len(rows), m, f); r.grid(len(rows), m, lambda i, j: g(i, n - j)); keep(name, r)
star('star', 88, (0, .42, .80, .915, 1), 1); star('star_far', 40, (0, .80, .90, 1), .8)
L = []
for k in range(34):  # loose strokes that leave its border, as if it had been pulled with the pen
    a = TAU * (k + .5 * rnd(k, 1)) / 34; q = abs(math.sin(2 * a)); R = edge(a) * (1.02 + .10 * rnd(k, 2)); x, y = math.cos(a) * R, math.sin(a) * R; l = math.copysign((.25 + .65 * rnd(k, 3)) * q, y)
    if q > .25: y1 = max(-DOWN + .03, y + l); L.append(([(x, y, 0), (x * 1.01, (y + y1) / 2, .02), (x * 1.02, y1, 0)], .018 + .016 * rnd(k, 6)))
strokes('star_ink', L)
def ring(name, S, seed):  # the shock that runs on the ground: a wave with a torn crest. radius 1; nothing goes past it
    r = Raw()
    def f(i, j):
        k = j % S; a = TAU * k / S; tall = (.35 + .65 * rnd(k, seed)) if k % 2 else .26 * rnd(k, seed, 1); rad = (.80 - .05 * (k % 2), .925 + .06 * tall, .965, .80 - .05 * (k % 2))[i]; y = (.004, .025 + .13 * tall, .004, .004)[i]
        return (math.cos(a) * rad, y, math.sin(a) * rad), (rad * 4, j / S * 8), ((.50, .98, .40, .5)[i], (.30, .8, .25, .3)[i], (0, .8, 0, 0)[i], (.6, .7, 1, .6)[i])
    r.grid(4, S + 1, f); keep(name, r); r = Raw()
    def g(i, j): k = j % S; a = TAU * k / S; rad = (.40 + .30 * rnd(k, 4) if k % 2 else .74, .86)[i]; return (math.cos(a) * rad, .006, math.sin(a) * rad), (rad * 4, j / S * 8), ((.20, .62)[i], (.05, .6)[i], 0, 0)
    r.grid(2, S + 1, g); keep(name + '_foam', r)
ring('ring', 56, 3)

# ---- small things ----
for q in range(3):  # splinters: long, bent, never the same
    r = Raw(); b = .16 * (rnd(q, 1) - .5) + .08; r.tube([(-.5, 0, 0), (-.18, b * .7, .04), (.14, b, 0), (.5, 0, 0)], [0, .13, .11, 0], 4, lambda k: ((.25, .8, .9, .3)[k], .5, 0, .8), turn=q * .5); keep(f'shard{q}', r)
def orb():  # the light gathered on the fingers; it is alive: its skin moves
    r = Raw(); n, m = 8, 13; r.grid(n, m, lambda i, j: ((math.cos(math.pi * i / (n - 1)), math.sin(math.pi * i / (n - 1)) * math.cos(TAU * (j % (m - 1)) / (m - 1)), math.sin(math.pi * i / (n - 1)) * math.sin(TAU * (j % (m - 1)) / (m - 1))), (i / (n - 1) * 1.5, j / (m - 1)), (.42, .5, .6, 1))); keep('orb', r)
orb()
def spark(name, arms):  # a glint: four thin arms, faces the camera. x to the right, y up
    r = Raw(); n = len(arms) * 2; f = lambda i, j: (((0 if i == 0 else math.cos(TAU * j / n)) * (0 if i == 0 else (arms[(j % n) // 2] if j % 2 == 0 else .075)), (0 if i == 0 else math.sin(TAU * j / n)) * (0 if i == 0 else (arms[(j % n) // 2] if j % 2 == 0 else .075)), 0), (0, 0), (1 if i == 0 else .75 if j % 2 else .45, .5, 0, 0)); r.grid(2, n + 1, f); keep(name, r)
def mist():  # soft light around a plank and behind a blow: only heat, that falls to nothing at its border
    r = Raw(); r.grid(6, 7, lambda i, j: ((-.05 + 2.75 * i / 5, 0, (j / 3 - 1) * lerp(.55, .92, i / 5)), (i, j), (min(1, 1.25 * math.sin(math.pi * (.08 + .92 * i / 5)) * (1 - abs(j / 3 - 1) ** 1.6)) * (.45 if i == 4 else .85 if i == 3 else 1) if 0 < i < 5 and 0 < j < 6 else 0, 1, 0, 0))); keep('plank_glow', r)
    r = Raw(); r.grid(5, 21, lambda i, j: ((math.cos(TAU * j / 20) * i / 4, math.sin(TAU * j / 20) * i / 4, 0), (math.cos(TAU * j / 20) * i / 4, math.sin(TAU * j / 20) * i / 4), (1 - i / 4, 1, 0, 0))); keep('glow', r)
mist()
spark('glint', (1, .55, 1, .55)); spark('flare', (1, .16, .34, .20, 1, .16, .34, .20))
for q in range(3):  # stone broken by the draw: a cube of the ground with its corners knocked off
    bm = bmesh.new(); bmesh.ops.create_cube(bm, size=1.); r = Raw(); bm.verts.ensure_lookup_table()
    for v in bm.verts: v.co += Vector([(rnd(v.index, q, k) - .5) * .42 for k in range(3)])
    bmesh.ops.bevel(bm, geom=[v for v in bm.verts if rnd(v.index, q, 9) < .55], offset=.26, segments=1, affect='VERTICES'); bm.verts.index_update(); r.v = [tuple(v.co) for v in bm.verts]; r.f = [tuple(v.index for v in f.verts) for f in bm.faces]; r.uv = [(0, 0)] * len(r.v); r.c = [(.5, .5, 0, 0)] * len(r.v); bm.free(); keep(f'rock{q}', r, flat=True)
def lips():  # the ground opened by the point: raised lips on both sides, cracked. x 0..1 is one block, z in blocks
    r = Raw(); n = 9
    for s in (-1, 1):
        def f(i, j):
            x = i / (n - 1); k = rnd(i % (n - 1), s, 3); z = (.030 + .025 * k, .075 + .06 * k, .16 + .10 * rnd(i % (n - 1), s, 5))[j]; y = (.012, .035 + .055 * k, .003)[j]; return (x, y, s * z), (x, .5 + s * z), (.5, .5, 0, 0)
        r.grid(n, 3, f if s < 0 else (lambda i, j, f=f: f(n - 1 - i, j)))
    keep('lips', r, flat=True); r = Raw(); r.grid(n, 2, lambda i, j: ((i / (n - 1), .014, (1 if j else -1) * (.045 + .03 * rnd(i % (n - 1), 1 if j else -1, 3))), (i / (n - 1), j), (0, .3 + .6 * rnd(i, 4), 0, 0))); keep('rift', r)
lips()

names = list(MESHES); data = struct.pack('>4sH', b'KDM1', len(names))
for n in names:
    P, N, U, C, Q = MESHES[n]; assert len(P) < 65536; lo = P.min(0); size = np.maximum(P.max(0) - lo, 1e-6); b = n.encode(); data += struct.pack('>B', len(b)) + b + struct.pack('>HH6f', len(P), len(Q), *lo, *size)
    data += np.round((P - lo) / size * 65535).astype('>u2').tobytes() + np.round(np.clip(U, -31, 31) * 1024).astype('>i2').tobytes() + np.round(N * 127).astype('i1').tobytes() + np.round(C * 255).astype('u1').tobytes() + Q.astype('>u2').tobytes()
import gzip; open(sys.argv[1], 'wb').write(gzip.compress(data, 9, mtime=0)); print('bytes', len(data), 'packed', len(gzip.compress(data, 9)))
if len(sys.argv) > 2: np.savez(sys.argv[2], **{f'{n}/{k}': a for n in names for k, a in zip('PNUCQ', MESHES[n])})
