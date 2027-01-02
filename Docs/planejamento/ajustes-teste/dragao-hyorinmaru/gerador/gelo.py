"""Ice of the Shikai: the material and the builder of faceted pieces.
Every line of the material is a sum the game can do in kido_energy: a colour by heat, a noise that slides, how much the face looks at the eye. No refraction, no volume.
Axes: +x right, +y ahead, +z up. Study only: nothing here goes to the game."""
from base import *
import os
COR = {'obra': ('F1F9FA', 'BCD6DC', '94B7C2', '57819A', '35536A', '1B3346', 'A9D3E0', 'E4F3F6'), 'meio': ('F4FBFE', 'BBDEEA', '86BCD4', '4888AE', '24506F', '122E47', '8FD0EC', 'E2F6FC'), 'azul': ('F6FDFF', 'BFE9F5', '63BBE4', '2277B4', '0F3F6E', '0B2A4A', '49BDF2', 'DDF8FF')}[os.environ.get('COR', 'meio')]
SNOW, PALE, MID, DEEP, ABYSS = [hx(q) for q in COR[:5]]
EYE, EYE_HOT, INKB, GLOW = hx('FF2B58'), hx('FFD5DE'), hx(COR[5]), hx(COR[6])
LIGHT = np.array([-.42, -.30, .86]); LIGHT /= np.linalg.norm(LIGHT)
def nrm(v): v = np.asarray(v, float); return v / np.maximum(np.linalg.norm(v, axis=-1, keepdims=True), 1e-9)

class Nodes:
    """Small helper to write a node tree as sums."""
    def __init__(s, name):
        m = bpy.data.materials.get(name) or bpy.data.materials.new(name); m.use_nodes = True; s.m = m; s.t = m.node_tree; s.t.nodes.clear()
    def n(s, k, **kw):
        q = s.t.nodes.new('ShaderNode' + k)
        for a, b in kw.items(): setattr(q, a, b)
        return q
    def l(s, a, b):
        if hasattr(a, 'is_output'): s.t.links.new(a, b)
        else: b.default_value = a
    def op(s, o, a, b=0., c=0., clamp=False):
        q = s.n('Math', operation=o, use_clamp=clamp); s.l(a, q.inputs[0]); s.l(b, q.inputs[1]); s.l(c, q.inputs[2]); return q.outputs[0]
    def add(s, a, b): return s.op('ADD', a, b)
    def mul(s, a, b): return s.op('MULTIPLY', a, b)
    def sub(s, a, b): return s.op('SUBTRACT', a, b)
    def step(s, a, b, x):
        """smoothstep"""
        q = s.n('MapRange', interpolation_type='SMOOTHSTEP'); s.l(x, q.inputs[0]); q.inputs[1].default_value = a; q.inputs[2].default_value = b; return q.outputs[0]
    def dot(s, a, b, absolute=True):
        q = s.n('VectorMath', operation='DOT_PRODUCT'); s.l(a, q.inputs[0]); s.l(b, q.inputs[1]); return s.op('ABSOLUTE', q.outputs['Value']) if absolute else q.outputs['Value']
    def mix(s, k, a, b):
        q = s.n('Mix', data_type='RGBA'); s.l(k, q.inputs[0])
        for v, i in ((a, 6), (b, 7)):
            if hasattr(v, 'is_output'): s.t.links.new(v, q.inputs[i])
            else: q.inputs[i].default_value = (*v, 1)
        return q.outputs[2]
    def noise(s, vec, scale, shift, detail=2., dist=0.):
        """The noise picture of the Kido, stretched and slid along the first axis."""
        mp = s.n('Mapping'); s.t.links.new(vec, mp.inputs[0]); mp.inputs['Scale'].default_value = scale; s.shift.append((mp, shift)); q = s.n('TexNoise'); s.t.links.new(mp.outputs[0], q.inputs['Vector']); q.inputs['Scale'].default_value = 1; q.inputs['Detail'].default_value = detail; q.inputs['Distortion'].default_value = dist; return q.outputs[0]
    shift = None

FLOW = []
def ice_material(plain=False):
    """plain: only what a colour by corner can say, for when a shader pack is on."""
    M = Nodes('ice'); M.shift = []; at = M.n('Attribute', attribute_name='a'); pp = M.n('Attribute', attribute_name='p'); sn = M.n('Attribute', attribute_name='n'); g = M.n('NewGeometry')
    sep = M.n('SeparateColor'); M.l(at.outputs['Color'], sep.inputs[0]); heat, torn, flash = sep.outputs; fib = at.outputs['Alpha']; pos = pp.outputs['Vector']
    lam = M.add(M.mul(M.dot(g.outputs['True Normal'], tuple(LIGHT), False), .5), .5); rim = M.sub(1., M.dot(sn.outputs['Vector'], g.outputs['Incoming']))
    cur = M.noise(pos, (.26, 2.5, 2.5), (-.040, 0, 0), 2.2); vein = M.noise(pos, (.24, 2.3, 2.3), (-.060, 0, .010), 1.5, .25); dash = M.noise(pos, (.34, 4.2, 4.2), (-.110, 0, 0), .6); dry = M.noise(pos, (.55, 15., 15.), (-.030, 0, 0), 1.); still = M.noise(pos, (3., 3., 3.), (0, 0, 0), 2.)
    if plain: cur = at.outputs['Fac'] if False else .5
    h = M.add(M.add(M.mul(heat, .62), M.mul(lam, .40)), M.mul(M.sub(cur, .5), 0. if plain else .95)); h = M.sub(h, .06)
    r = M.n('ValToRGB'); e = r.color_ramp.elements; e[0].position = 0.; e[0].color = (*lin(ABYSS), 1); e[1].position = 1.; e[1].color = (*lin(SNOW), 1) # three hard steps, short passages between them: planes, not gradient
    for p, c in ((.16, DEEP * .8), (.24, DEEP), (.37, DEEP * 1.12), (.43, MID), (.58, MID * 1.04), (.64, PALE), (.80, PALE * 1.03), (.86, SNOW)): q = e.new(p); q.color = (*lin(np.clip(c, 0, 1)), 1)
    M.l(h, r.inputs[0]); col = r.outputs[0]
    if not plain:
        hatch = M.mul(M.step(.57, .63, dry), M.mul(M.sub(1., M.step(.30, .62, lam)), fib)); col = M.mix(M.mul(hatch, .75), col, tuple(lin(ABYSS))) # dry strokes in the shade, as in the manga
        line = M.sub(1., M.step(.0, .030, M.op('ABSOLUTE', M.sub(vein, .5)))); stroke = M.mul(M.step(.60, .645, dash), M.step(.36, .60, lam)); wide = M.sub(1., M.step(.0, .085, M.op('ABSOLUTE', M.sub(vein, .5)))); col = M.mix(M.mul(wide, .30), col, tuple(lin(PALE))); col = M.mix(M.mul(line, .45), col, tuple(lin(SNOW))); col = M.mix(stroke, col, tuple(lin(SNOW))) # veins that run
    col = M.mix(M.mul(M.step(.52, .90, rim), .80), col, tuple(lin(hx(COR[7])))) # lit border
    col = M.mix(flash, col, (1, 1, 1)); left = M.sub(M.add(still, .25), torn); on = M.op('GREATER_THAN', left, .0); edge = M.mul(M.sub(1., M.step(.0, .07, left)), M.op('GREATER_THAN', torn, .001)); col = M.mix(edge, col, tuple(lin(SNOW)))
    em, tr, mx, o = M.n('Emission'), M.n('BsdfTransparent'), M.n('MixShader'), M.n('OutputMaterial'); val = M.n('Value'); val.name = 'light'; val.outputs[0].default_value = 1.; M.l(val.outputs[0], em.inputs[1]); M.l(col, em.inputs[0]); M.l(on, mx.inputs[0]); M.t.links.new(tr.outputs[0], mx.inputs[1]); M.t.links.new(em.outputs[0], mx.inputs[2]); M.t.links.new(mx.outputs[0], o.inputs[0]); FLOW[:] = M.shift; return M.m
def hull_material(name, glow):
    """Seen from inside, a little bigger than the piece: ink around it, or light that leaks."""
    M = Nodes(name); g = M.n('NewGeometry'); at = M.n('Attribute', attribute_name='a'); sn = M.n('Attribute', attribute_name='n'); tr, o = M.n('BsdfTransparent'), M.n('OutputMaterial'); em = M.n('Emission'); sep = M.n('SeparateColor'); M.l(at.outputs['Color'], sep.inputs[0])
    if glow:
        f = M.dot(sn.outputs['Vector'], g.outputs['Incoming']); p = M.mul(M.mul(M.mul(f, f), sep.outputs[0]), g.outputs['Backfacing']); em.inputs[0].default_value = (*lin(GLOW), 1); M.l(p, em.inputs[1]); ad = M.n('AddShader'); M.t.links.new(em.outputs[0], ad.inputs[0]); M.t.links.new(tr.outputs[0], ad.inputs[1]); M.t.links.new(ad.outputs[0], o.inputs[0])
    else: em.inputs[0].default_value = (*lin(INKB), 1); mx = M.n('MixShader'); M.l(M.mul(g.outputs['Backfacing'], M.op('LESS_THAN', sep.outputs[1], .5)), mx.inputs[0]); M.t.links.new(tr.outputs[0], mx.inputs[1]); M.t.links.new(em.outputs[0], mx.inputs[2]); M.t.links.new(mx.outputs[0], o.inputs[0])
    return M.m
def light_material():
    """Light that is only added: the stain on the ground, threads of light, the spark of the bite."""
    M = Nodes('add'); at = M.n('Attribute', attribute_name='a'); em, tr, ad, o = M.n('Emission'), M.n('BsdfTransparent'), M.n('AddShader'), M.n('OutputMaterial'); M.t.links.new(at.outputs['Color'], em.inputs[0]); M.l(at.outputs['Alpha'], em.inputs[1]); M.t.links.new(em.outputs[0], ad.inputs[0]); M.t.links.new(tr.outputs[0], ad.inputs[1]); M.t.links.new(ad.outputs[0], o.inputs[0]); return M.m

class Ice:
    """One frame of pieces. Closed pieces get ink and light around them."""
    plain = None; k_ = 1.; halo_ = 1.; white_ = 1.
    def __init__(s, cam): s.cam = np.asarray(cam, float); s.V, s.F, s.A, s.P, s.N = [], [], [], [], []; s.k = 0; s.H = {'ink': [[], [], [], 0], 'halo': [[], [], [], 0]}; s.LV, s.LF, s.LA, s.lk = [], [], [], 0; s.near = 0.
    def add(s, V, F, heat=.6, P=None, torn=0., flash=0., fib=1., ink=.014, halo=0., power=.5, closed=True, smooth=None):
        """heat: one, one by face or one by corner. smooth: normals for the border; by default the ones of the piece. A list of pairs (by face, by corner) is added."""
        flash = min(flash, s.white_); V = np.asarray(V, float) * s.k_; ink *= 1 + .45 * (s.k_ - 1); halo *= .8 * s.halo_; far = float(np.linalg.norm(V - s.cam, axis=1).min())
        if far < s.near: return # in the eyes of who is hit nothing is drawn: he feels it by what is around
        ink *= min(1., max(.12, (far - .2) / 2.6)) * max(0., 1 - 1.35 * flash); F = [tuple(f) for f in F]; c = V.mean(0); P = V if P is None else np.asarray(P, float) * (1.25 if s.k_ > 1 else 1.); G = []
        for f in F:
            q = V[list(f)]; n = np.cross(q[1] - q[0], q[2] - q[0]) + (np.cross(q[2] - q[0], q[3] - q[0]) if len(f) > 3 else 0); l = np.linalg.norm(n); n = n / l if l > 1e-12 else np.array([0, 0, 1.]);
            if closed is True and n @ (q.mean(0) - c) < 0: n = -n; f = f[::-1]
            G.append((f, n))
        root = None
        if isinstance(heat, tuple): heat, root = heat
        if s.plain is not None: # no program: each face takes its own turn of light, so something still runs
            hh = np.broadcast_to(np.asarray(heat, float), (len(F),)) if np.ndim(heat) == 0 or len(heat) == len(F) else np.array([np.asarray(heat, float)[list(f)].mean() for f in F]); heat = np.array([h + .50 * max(0., math.sin(P[list(f)][:, 0].mean() * 2.3 + P[list(f)][:, 1].mean() * 2.1 + s.plain * .85)) ** 5 - .06 for h, f in zip(hh, F)])
        S = np.zeros_like(V)
        for f, n in G: S[list(f)] += n
        S = nrm(S) if smooth is None else np.asarray(smooth, float); hv = np.ndim(heat) > 0 and len(heat) == len(V) and len(heat) != len(F)
        for i, (f, n) in enumerate(G):
            f = list(f); s.V.append(V[f]); s.P.append(P[f]); s.N.append(S[f] * .6 + n * .4); h = np.asarray(heat, float)[f] if hv else np.full(len(f), heat if np.ndim(heat) == 0 else heat[i]); h = h if root is None else h + np.asarray(root, float)[f]; s.A.append(np.column_stack([h, np.full(len(f), torn), np.full(len(f), flash), np.full(len(f), fib)])); s.F.append(tuple(range(s.k, s.k + len(f)))); s.k += len(f)
        for nm, w, a in (('ink', ink, 0.), ('halo', halo, power)):
            if w <= 0 or closed is False or torn > .3 and nm == 'ink': continue
            B = s.H[nm]; B[0].append(V + S * w); B[1] += [tuple(j + B[3] for j in f) for f, _ in G]; B[2].append(np.column_stack([np.full(len(V), a * .62), np.full(len(V), torn), np.zeros(len(V)), np.ones(len(V)), S])); B[3] += len(V)
    def light(s, V, F, C, A):
        V = np.asarray(V, float) * s.k_; m = len(V); C = np.tile(np.asarray(C, float), (m, 1)) if np.ndim(C) == 1 else np.asarray(C, float); s.LV.append(V); s.LF += [tuple(i + s.lk for i in f) for f in F]; s.LA.append(np.column_stack([lin(np.clip(C, 0, 1)), np.full(m, A) if np.ndim(A) == 0 else A])); s.lk += m
    def thread(s, P, W, C, A):
        """Ribbon of light that faces the eye, brighter in its middle."""
        P = np.asarray(P, float); n = len(P); T = np.gradient(P, axis=0); S = nrm(np.cross(T, P - s.cam / s.k_)); W = np.broadcast_to(np.asarray(W, float), (n,)); A = np.broadcast_to(np.asarray(A, float), (n,)) * np.clip((np.linalg.norm(P * s.k_ - s.cam, axis=1) - 2.2) / 4., 0, 1); V = np.concatenate([P - S * W[:, None], P, P + S * W[:, None]]); s.light(V, [(i + a * n, i + 1 + a * n, i + 1 + (a + 1) * n, i + (a + 1) * n) for a in (0, 1) for i in range(n - 1)], C, np.concatenate([A * 0, A, A * 0]))
    def stain(s, c, rx, ry, C, A, z=.022, yaw=0.):
        """Light of the dragon on the ground: it dies before its border, so it is never a ring."""
        k = 18; V, al = [(c[0], c[1], z)], [A]
        for q, a in ((.35, .72), (.68, .27), (1., 0.)):
            for i in range(k): t = 6.2832 * i / k; x, y = math.cos(t) * rx * q, math.sin(t) * ry * q; V.append((c[0] + x * math.cos(yaw) - y * math.sin(yaw), c[1] + x * math.sin(yaw) + y * math.cos(yaw), z)); al.append(A * a)
        s.light(V, [(0, i + 1, (i + 1) % k + 1) for i in range(k)] + [(j * k + i + 1, (j + 1) * k + i + 1, (j + 1) * k + (i + 1) % k + 1, j * k + (i + 1) % k + 1) for j in (0, 1) for i in range(k)], C, np.array(al))
    def shard(s, at, d, L, w, heat, seed=0, thick=.5, P0=0., back=.32, roll=0., ink=.012, root=0., **k):
        """Long splinter of ice: two points, six uneven sides. d: where it points."""
        at, d = np.asarray(at, float), nrm(d); x = np.cross(d, (.13, .22, .97)); x = nrm(x if np.linalg.norm(x) > .1 else np.cross(d, (1, 0, 0))); y = np.cross(d, x); x, y = x * math.cos(roll) + y * math.sin(roll), y * math.cos(roll) - x * math.sin(roll); V = [at - d * L * back]; m = 5
        for i in range(m): a = 6.2832 * i / m + .5 * rnd(seed * 7 + i); q = w * (.72 + .5 * rnd(seed * 3 + i)); V.append(at + (x * math.cos(a) + y * math.sin(a) * thick) * q + d * L * .12 * (rnd(seed * 5 + i) - .5))
        V.append(at + d * L * (1 - back)); V = np.array(V); F = [(0, i + 1, (i + 1) % m + 1) for i in range(m)] + [(m + 1, i + 1, (i + 1) % m + 1) for i in range(m)]; h = np.clip(np.array([heat + .30 * (rnd(seed * 11 + i) - .5) for i in range(len(F))]), 0, 1.2); s.add(V, F, (h, [-root] + [-root * .35] * m + [root * .4]) if root else h, (V - at) + (P0, seed * .37, 0), ink=ink, **k)
    def crystal(s, at, d, L, w, heat, seed=0, sides=5, sharp=.30, ink=.016, cut=None, **k):
        """Standing crystal: irregular prism with an off-centre point. cut: broken there, 0 to 1."""
        at, d = np.asarray(at, float), nrm(d); x = np.cross(d, (.11, .97, .2)); x = nrm(x if np.linalg.norm(x) > .1 else np.cross(d, (1, 0, 0))); y = np.cross(d, x); V = []; R = [(0., 1.), (.45, .92), (1 - sharp, .74)] if cut is None else [(0., 1.), (cut * .6, .95), (cut, .84)]
        for j, (h, q) in enumerate(R):
            for i in range(sides): a = 6.2832 * (i + .35 * rnd(seed * 7 + i)) / sides; u = w * q * (.74 + .5 * rnd(seed * 3 + i)); V.append(at + (x * math.cos(a) + y * math.sin(a)) * u + d * L * (h + (.10 * (rnd(seed * 5 + i + j * 9) - .5) if j else 0)))
        V.append(at + d * L * (1. if cut is None else cut + .02) + x * w * .3 * (rnd(seed) - .5)); n = sides; F = [(j * n + i, j * n + (i + 1) % n, (j + 1) * n + (i + 1) % n, (j + 1) * n + i) for j in (0, 1) for i in range(n)] + [(2 * n + i, 2 * n + (i + 1) % n, 3 * n) for i in range(n)] + [tuple(range(n))]; V = np.array(V); s.add(V, F, np.clip(np.array([heat + (.10 if j == 2 else -.12 * (j == 0)) + .34 * (rnd(seed * 13 + i * 3) - .5) for j in range(3) for i in range(n)] + [heat]), 0, 1.2), np.column_stack([(V - at) @ d, (V - at) @ x, (V - at) @ y]) + (seed * 1.3, seed * .7, 0), ink=ink, **k)
    def build(s, O, t, light=1.):
        for mp, sh in FLOW: mp.inputs['Location'].default_value = tuple(q * t for q in sh)
        bpy.data.materials['ice'].node_tree.nodes['light'].outputs[0].default_value = light
        def put(o, V, F, A, extra=()):
            me = o.data; me.clear_geometry()
            if not F: return
            me.from_pydata(np.asarray(V).tolist(), [], F)
            q = (me.attributes.get('a') or me.attributes.new('a', 'FLOAT_COLOR', 'POINT')); q.data.foreach_set('color', np.asarray(A, np.float32).ravel())
            for nm, X in extra: q = (me.attributes.get(nm) or me.attributes.new(nm, 'FLOAT_VECTOR', 'POINT')); q.data.foreach_set('vector', np.asarray(X, np.float32).ravel())
            me.update()
        c = np.concatenate if s.V else None
        put(O['ice'], c(s.V) if c else [], s.F, c(s.A) if c else [], (('p', c(s.P)), ('n', c(s.N))) if c else ())
        for nm in ('ink', 'halo'): B = s.H[nm]; put(O[nm], np.concatenate(B[0]) if B[0] else [], B[1], np.concatenate(B[2])[:, :4] if B[0] else [], (('n', np.concatenate(B[2])[:, 4:]),) if B[0] else ())
        put(O['add'], np.concatenate(s.LV) if s.LV else [], s.LF, np.concatenate(s.LA) if s.LV else []); s.faces = len(s.F); s.total = s.faces + len(s.H['ink'][1]) + len(s.H['halo'][1]) + len(s.LF)
def ice_objects(plain=False):
    O = {}
    for nm, m in (('ice', ice_material(plain)), ('ink', hull_material('ink', False)), ('halo', hull_material('halo', True)), ('add', light_material())):
        o = bpy.data.objects.new(nm, bpy.data.meshes.new(nm)); bpy.context.collection.objects.link(o); o.data.materials.append(m); o.visible_shadow = o.visible_diffuse = o.visible_glossy = False; O[nm] = o
    return O
