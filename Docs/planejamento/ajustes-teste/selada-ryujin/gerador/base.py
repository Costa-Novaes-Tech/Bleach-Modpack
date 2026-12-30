"""Own block world, bodies, katana and effect meshes, drawn with Blender by CPU. Study images only: nothing here goes to the game."""
import bpy, numpy as np, math, json, os, sys
from mathutils import Matrix, Vector, Quaternion
R = '/home/user/Bleach-Modpack/src/main/resources/assets/bleachmod/'
PX = .9375 / 16
def rnd(n): n = (int(n) * 1103515245 + 12345) & 0x7fffffff; n ^= n >> 11; n = (n * 1597334677) & 0x7fffffff; return (n % 100003) / 100003
def hx(h): return np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)]) / 255
def lin(c): c = np.asarray(c, float); return np.where(c <= .04045, c / 12.92, ((c + .055) / 1.055) ** 2.4)
def sm(x): x = max(0., min(1., x)); return x * x * (3 - 2 * x)
def cl(x, a=0., b=1.): return max(a, min(b, x))
def ph(t, a, b): return cl((t - a) / (b - a)) if b != a else float(t >= a)
# ------------------------------------------------------------------ scene
def reset():
    _steel.clear(); bpy.ops.wm.read_factory_settings(use_empty=True); s = bpy.context.scene
    s.render.engine = 'CYCLES'; s.cycles.device = 'CPU'; s.view_settings.view_transform = 'Standard'; s.cycles.max_bounces = 3; s.cycles.diffuse_bounces = 1; s.cycles.transparent_max_bounces = 24; s.cycles.glossy_bounces = 1
    s.cycles.use_adaptive_sampling = False; s.render.use_persistent_data = True; s.render.threads_mode = 'FIXED'; s.render.threads = 2; s.cycles.pixel_filter_type = 'BLACKMAN_HARRIS'; s.cycles.filter_width = 1.3
    return s
IMG = {}
def image(name, w, h, f):
    im = bpy.data.images.new(name, w, h, alpha=True); a = np.zeros((h, w, 4), np.float32); a[..., 3] = 1
    for y in range(h):
        for x in range(w):
            c = f(x, y)
            if c is None: a[h - 1 - y, x] = 0
            else: a[h - 1 - y, x, :3] = np.clip(c, 0, 1)
    im.pixels.foreach_set(a.ravel()); im.update(); return im
def loadimg(path): im = bpy.data.images.load(path); return im
def mat_tex(name, im, rough=1., scale=None):
    m = bpy.data.materials.new(name); m.use_nodes = True; n = m.node_tree.nodes; l = m.node_tree.links; n.clear()
    o = n.new('ShaderNodeOutputMaterial'); b = n.new('ShaderNodeBsdfDiffuse'); t = n.new('ShaderNodeTexImage'); t.image = im; t.interpolation = 'Closest'; l.new(t.outputs[0], b.inputs[0]); l.new(b.outputs[0], o.inputs[0]); return m
def mat_steel(name, c, metal=.35):
    m = bpy.data.materials.new(name); m.use_nodes = True; b = m.node_tree.nodes['Principled BSDF']; b.inputs['Base Color'].default_value = (*lin(c), 1); b.inputs['Metallic'].default_value = metal; b.inputs['Roughness'].default_value = .38; return m
def mat_fx():
    """Flat light with its own colour, eroded by noise: the same idea as kido_energy of the mod."""
    m = bpy.data.materials.new('fx'); m.use_nodes = True; T = m.node_tree; n, l = T.nodes, T.links; n.clear(); N = lambda k: n.new('ShaderNode' + k)
    col, dat = N('Attribute'), N('Attribute'); col.attribute_name = 'col'; dat.attribute_name = 'dat' # dat: alpha, torn, lit
    uv = N('UVMap'); uv.uv_map = 'uv'; noi = N('TexNoise'); noi.inputs['Scale'].default_value = 1; noi.inputs['Detail'].default_value = 2.5; l.new(uv.outputs[0], noi.inputs['Vector'])
    sep = N('SeparateColor'); l.new(dat.outputs['Color'], sep.inputs[0]); mr = N('MapRange'); mr.inputs[1].default_value = .28; mr.inputs[2].default_value = .72; l.new(noi.outputs[0], mr.inputs[0])
    gt = N('Math'); gt.operation = 'GREATER_THAN'; l.new(mr.outputs[0], gt.inputs[0]); l.new(sep.outputs[1], gt.inputs[1]); zero = N('Math'); zero.operation = 'LESS_THAN'; l.new(sep.outputs[1], zero.inputs[0]); zero.inputs[1].default_value = .004
    mx = N('Math'); mx.operation = 'MAXIMUM'; l.new(gt.outputs[0], mx.inputs[0]); l.new(zero.outputs[0], mx.inputs[1]); al = N('Math'); al.operation = 'MULTIPLY'; l.new(mx.outputs[0], al.inputs[0]); l.new(sep.outputs[0], al.inputs[1])
    e, tr, mix, o = N('Emission'), N('BsdfTransparent'), N('MixShader'), N('OutputMaterial'); l.new(col.outputs['Color'], e.inputs[0]); l.new(sep.outputs[2], e.inputs[1]); l.new(al.outputs[0], mix.inputs[0]); l.new(tr.outputs[0], mix.inputs[1]); l.new(e.outputs[0], mix.inputs[2]); l.new(mix.outputs[0], o.inputs[0]); return m
def grid(name, L, W, m, uvs, sub=1):
    me = bpy.data.meshes.new(name); me.from_pydata([(-L / 2, -W / 2, 0), (L / 2, -W / 2, 0), (L / 2, W / 2, 0), (-L / 2, W / 2, 0)], [], [(0, 1, 2, 3)]); u = me.uv_layers.new(name='UVMap'); u.data.foreach_set('uv', [0, 0, uvs[0], 0, uvs[0], uvs[1], 0, uvs[1]]); me.materials.append(m); o = bpy.data.objects.new(name, me); bpy.context.collection.objects.link(o); return o
def box(name, lo, hi, mats, uvt=None):
    """Faces: F(+y) B(-y) L(-x) R(+x) T D; mats: dict or one material. Each face shows its whole picture unless uvt=(s,t) per face."""
    (a, b, c), (d, e, f) = lo, hi; V = [(a, b, c), (d, b, c), (d, e, c), (a, e, c), (a, b, f), (d, b, f), (d, e, f), (a, e, f)]
    Fc = {'B': (0, 1, 5, 4), 'F': (2, 3, 7, 6), 'L': (3, 0, 4, 7), 'R': (1, 2, 6, 5), 'T': (4, 5, 6, 7), 'D': (3, 2, 1, 0)}; ks = list(Fc)
    me = bpy.data.meshes.new(name); me.from_pydata(V, [], [Fc[k] for k in ks]); u = me.uv_layers.new(name='UVMap'); q = []
    for k in ks: s, t = (uvt or {}).get(k, (1, 1)); q += [0, 0, s, 0, s, t, 0, t]
    u.data.foreach_set('uv', q); ms = mats if isinstance(mats, dict) else {k: mats for k in ks}; seen = []
    for i, k in enumerate(ks):
        if ms[k] not in seen: seen.append(ms[k]); me.materials.append(ms[k])
        me.polygons[i].material_index = seen.index(ms[k])
    o = bpy.data.objects.new(name, me); bpy.context.collection.objects.link(o); return o
def world(night=False, snow=False):
    s = bpy.context.scene; W = bpy.data.worlds.new('w'); s.world = W; W.use_nodes = True; n, l = W.node_tree.nodes, W.node_tree.links; n.clear(); N = lambda k: n.new('ShaderNode' + k)
    o, mix, lp, amb, sky, g, sx, r = N('OutputWorld'), N('MixShader'), N('LightPath'), N('Background'), N('Background'), N('TexCoord'), N('SeparateXYZ'), N('ValToRGB')
    amb.inputs[0].default_value = (*((.62, .68, .84) if not night else (.10, .12, .22)), 1); amb.inputs[1].default_value = .82 if not night else .55
    l.new(g.outputs['Generated'], sx.inputs[0]); l.new(sx.outputs[2], r.inputs[0]); e = r.color_ramp.elements; e[0].position = 0.0; e[1].position = .55
    e[0].color = (*lin(hx('C4DBFA' if not night else '10131F')), 1); e[1].color = (*lin(hx('6FA4F2' if not night else '05060C')), 1); l.new(r.outputs[0], sky.inputs[0])
    l.new(lp.outputs['Is Camera Ray'], mix.inputs[0]); l.new(amb.outputs[0], mix.inputs[1]); l.new(sky.outputs[0], mix.inputs[2]); l.new(mix.outputs[0], o.inputs[0])
    L = bpy.data.lights.new('sun', 'SUN'); L.energy = 2.9 if not night else .22; L.color = (1, .95, .86) if not night else (.6, .7, 1); L.angle = .012; so = bpy.data.objects.new('sun', L); so.rotation_euler = (math.radians(42), 0, math.radians(-128)); s.collection.objects.link(so)
    st = hx('8E8D95')
    def floor(x, y):
        if snow: return hx('EEF2F8') * (.95 + .05 * rnd(x * 131 + y * 977))
        row = y >> 4; off = 16 if row % 2 else 0; cx = (x + off) & 31; cy = y & 15; i = ((x + off) >> 5 & 3) + row * 4; k = .86 + .17 * rnd(i * 7 + 3) + (rnd(x * 131 + y * 977) - .5) * .11
        if cx == 0 or cy == 0: k *= .60
        elif cx == 1 or cy == 1: k *= 1.12
        elif cx == 31 or cy == 15: k *= .86
        return st * k
    grid('floor', 96, 96, mat_tex('floor', image('floor', 128, 128, floor)), (12, 12))
    def plaster(x, y):
        k = 1 + (rnd(x * 31 + y * 717) - .5) * .07
        if y < 5 or y > 44 or x < 4: return hx('4A3325') * k * (.85 if x % 5 == 0 else 1)
        return hx('CBB9A4') * k
    pm, rm = mat_tex('plaster', image('plaster', 32, 48, plaster)), mat_tex('roof', image('roof', 16, 16, lambda x, y: hx('3D4250') * (.6 if y % 8 == 0 else 1) * (.75 if x % 8 == 0 else 1)))
    for i, (x, y, rz, L) in enumerate(((0, 32, 0, 90), (0, -32, 0, 90), (-30, 0, math.pi / 2, 90), (32, 0, math.pi / 2, 90))):
        a = box(f'wall{i}', (-L / 2, -.3, 0), (L / 2, .3, 4), pm, {'F': (L / 4, 1), 'B': (L / 4, 1)}); b = box(f'roof{i}', (-L / 2, -.8, 4), (L / 2, .8, 4.5), rm, {'F': (L, 1), 'B': (L, 1), 'T': (L, 1), 'D': (L, 1)})
        for q in (a, b): q.matrix_world = Matrix.Translation((x, y, 0)) @ Matrix.Rotation(rz, 4, 'Z')
    lm, bm = mat_tex('leaf', image('leaf', 16, 16, lambda x, y: (hx('4B7D3E') if rnd(x * 17 + y * 311) > .45 else hx('335C2D')) * (.85 + .3 * rnd(x + y * 37)))), mat_tex('bark', image('bark', 16, 16, lambda x, y: hx('4B3626') * (.8 + .35 * rnd((x >> 1) * 7 + (y >> 3)))))
    for k, (x, y, h) in enumerate(((-15, 37, 7), (-6, 39, 9), (4, 38, 6), (13, 40, 8), (23, 37, 7), (-35, 20, 8), (-36, 8, 6), (-35, -4, 9), (-36, -17, 7), (36, 18, 8), (37, 5, 7), (36, -8, 9), (-28, 38, 8), (-12, -38, 8), (3, -37, 7), (16, -39, 9))):
        for i in range(3): q = 5 - i * 1.4; o = box(f'leaf{k}_{i}', (-q / 2, -q / 2, 0), (q / 2, q / 2, 1.7), lm, {f: (4, 1.4) if f in 'FBLR' else (4, 4) for f in 'FBLRTD'}); o.location = (x, y, h - 2.8 + i * 1.6)
        o = box(f'bark{k}', (-.5, -.5, 0), (.5, .5, h - 2), bm, {f: (1, h) for f in 'FBLR'}); o.location = (x, y, 0)
    cm = bpy.data.materials.new('cloud'); cm.use_nodes = True; nn = cm.node_tree.nodes; nn.clear(); em, ou = nn.new('ShaderNodeEmission'), nn.new('ShaderNodeOutputMaterial'); em.inputs[0].default_value = (*lin(hx('F4F8FF' if not night else '1A1E2C')), 1); cm.node_tree.links.new(em.outputs[0], ou.inputs[0])
    for i in range(22): a, b = 8 + int(rnd(i) * 14), 6 + int(rnd(i + 50) * 8); o = box(f'cloud{i}', (-a / 2, -b / 2, 0), (a / 2, b / 2, 2), cm); an = rnd(i + 9) * 6.28; d = 60 + rnd(i + 77) * 90; o.location = (math.cos(an) * d, math.sin(an) * d, 42 + rnd(i + 3) * 8); o.visible_shadow = False
# ------------------------------------------------------------------ bodies
def nz(x, y, s): return .92 + .15 * rnd(x * 13 + y * 59 + s * 7)
def part(name, w, h, d, paint, infl=0., off=(0, 0, 0)):
    """Box of w,h,d pixels whose origin is the pivot; off is its centre in pixels."""
    ms = {}
    for k, (W, H) in {'F': (w, h), 'B': (w, h), 'L': (d, h), 'R': (d, h), 'T': (w, d), 'D': (w, d)}.items():
        cs = [[paint(k, x, y) for x in range(W)] for y in range(H)]
        if all(c is None for r in cs for c in r): cs[0][0] = None
        im = image(f'{name}{k}', W, H, lambda x, y: cs[y][x]); m = mat_tex(f'{name}{k}', im)
        if any(c is None for r in cs for c in r):
            T = m.node_tree; n, l = T.nodes, T.links; tx = [q for q in n if q.type == 'TEX_IMAGE'][0]; di = [q for q in n if q.type == 'BSDF_DIFFUSE'][0]; o = [q for q in n if q.type == 'OUTPUT_MATERIAL'][0]; tr, mi = n.new('ShaderNodeBsdfTransparent'), n.new('ShaderNodeMixShader'); l.new(tx.outputs[1], mi.inputs[0]); l.new(tr.outputs[0], mi.inputs[1]); l.new(di.outputs[0], mi.inputs[2]); l.new(mi.outputs[0], o.inputs[0])
        ms[k] = m
    a = np.array((w, d, h)) / 2 + infl; c = np.array(off, float); return box(name, tuple((c - a) * PX), tuple((c + a) * PX), ms)
SK, HA, BK, WH, DK = hx('E6BA96'), hx('2A2830'), hx('26242E'), hx('ECE9E3'), hx('17161D')
def shinigami(tag):
    P = {}
    def head(f, x, y):
        if f == 'T': return HA * nz(x, y, 1) * 1.1
        if f == 'D': return SK * .8
        hair = y < 7 if f == 'B' else (y < 2 or (y == 2 and x % 3 != 1) or (x in (0, 7) and y < 6)) if f == 'F' else (y < 4 or ((x > 2 if f == 'L' else x < 5) and y < 7))
        # L/R pictures run from the back or from the front, whichever side
        if hair: return HA * nz(x, y, 2) * (.88 if y % 3 == 2 else 1.05)
        if f == 'F' and y == 4: 
            if x in (1, 6): return hx('F4F1EA')
            if x in (2, 5): return hx('5B6B86')
        if f == 'F' and y == 6 and 2 < x < 5: return SK * .8
        return SK * nz(x, y, 3)
    P['head'] = part(tag + 'head', 8, 8, 8, head, 0, (0, 0, 4))
    def hair(f, x, y):
        if f == 'T': return HA * nz(x, y, 6) * 1.15 if (x + y * 3) % 7 else None
        if f == 'D': return None
        lim = {'B': 7 + (x * 5 % 3 > 0), 'F': 2 if x % 3 else 3, 'L': 5 + (x % 2), 'R': 5 + (x % 2)}[f]
        if f in 'LR': lim = lim if (x > 2 if f == 'L' else x < 5) else 3
        return HA * nz(x, y, 7) * (.9 if (x + y) % 4 == 0 else 1.12) if y < lim else None
    P['hair'] = part(tag + 'hair', 8, 8, 8, hair, .55, (0, 0, 4))
    def body(f, x, y):
        if f == 'F':
            if y < 6 and abs(x - 3.5) <= 2.6 - y * .45: return SK * nz(x, y, 4) if y < 5 and abs(x - 3.5) <= 1.7 - y * .4 else WH
        if y in (9, 10) and f not in 'TD': return WH * nz(x, y, 5) * (.86 if (x + y) % 3 == 0 else 1)
        return BK * nz(x, y, 6)
    P['body'] = part(tag + 'body', 8, 12, 4, body, .12, (0, 0, 6))
    def arm(f, x, y):
        if f == 'D' or y >= 10: return SK * nz(x, y, 8)
        if y == 9: return WH
        return BK * nz(x, y, 9)
    for s, n in ((1, 'armR'), (-1, 'armL')): P[n] = part(tag + n, 4, 12, 4, arm, 0, (0, 0, -4)); P[n + 's'] = part(tag + n + 's', 4, 8, 4, lambda f, x, y: BK * .55 if f == 'D' else WH * .95 if y == 7 and f != 'T' else BK * nz(x, y, 12) * 1.05, .55, (0, 0, -2))
    for n in ('legR', 'legL'): P[n] = part(tag + n, 4, 12, 4, lambda f, x, y: hx('B08A5C') * .8 if f == 'D' or y == 11 else WH if y == 10 else BK * nz(x, y, 10), 0, (0, 0, -6)); P[n + 's'] = part(tag + n + 's', 4, 10, 4, lambda f, x, y: None if f == 'D' else BK * nz(x, y, 14) * (.72 if x == 1 else 1.05), .6, (0, 0, -5))
    P['sheath'] = sheath(tag); P['katana'] = katana(tag); P['cane'] = cane(tag); return P
def hollow(tag):
    P = {}; RB, BO, IN = hx('4D5A52'), hx('E7E2D4'), hx('14121A')
    def head(f, x, y):
        if f == 'F':
            if y in (3, 4) and x in (1, 2, 5, 6): return hx('FFC24A') if y == 4 and x in (2, 5) else IN
            if y == 6: return IN if x % 2 else BO
            return BO * nz(x, y, 1) * (.86 if (x, y) in ((3, 1), (3, 2), (4, 0)) else 1)
        if f in 'LR' and (x > 4 if f == 'R' else x < 3): return BO * .92 * nz(x, y, 2)
        return RB * .75 * nz(x, y, 3)
    P['head'] = part(tag + 'head', 8, 8, 8, head, 0, (0, 0, 4))
    P['body'] = part(tag + 'body', 8, 12, 4, lambda f, x, y: IN if f in 'FB' and 3 <= x <= 4 and 3 <= y <= 4 else (hx('2B322E') if f in 'FB' and 2 <= x <= 5 and 2 <= y <= 5 else RB * nz(x, y, 4)), .1, (0, 0, 6))
    for n in ('armR', 'armL'): P[n] = part(tag + n, 4, 12, 4, lambda f, x, y: BO * nz(x, y, 5) if y > 8 or f == 'D' else RB * nz(x, y, 6), 0, (0, 0, -4))
    for n in ('legR', 'legL'): P[n] = part(tag + n, 4, 12, 4, lambda f, x, y: RB * .85 * nz(x, y, 7), 0, (0, 0, -6))
    return P
# katana: the very boxes of models/item/ryujin_jakka.json, painted as in the work (155, ep. 55, ep. 187): purple wrap, gold diamonds, bronze guard
_steel = {}
OLD = False # True: the colours the mod has today
def katana(tag):
    if '#wrap' not in _steel:
        pu, go, br = hx('43296B'), hx('B9A35A'), hx('8E7B3E')
        def wrap(x, y): d = abs((x % 8) - 3.5) + abs((y % 8) - 3.5); return go * (.95 + .1 * rnd(x + y * 9)) if d < 2.2 else pu * (.75 if d < 3.2 else 1) * nz(x, y, 1)
        _steel.update({'wrap': mat_tex('wrap', image('wrap', 8, 40, wrap)), '#wrap': 1, 'bronze': mat_tex('bronze', image('bronze', 8, 8, lambda x, y: br * (1.25 if x in (0, 7) or y in (0, 7) else .92) * nz(x, y, 4))), 'blade': mat_steel('bl', hx('D3DBE7'), .15), 'white': mat_steel('ed', hx('FFFFFF'), .0), 'spine': mat_steel('sp', hx('6E7688'), .2),
            'ogrip': mat_steel('og', hx('150D15'), 0), 'ored': mat_steel('or', hx('560307'), 0), 'ogray': mat_steel('ogr', hx('58545C'), .2)})
    j = json.load(open(R + 'models/item/ryujin_jakka.json')); e = bpy.data.objects.new(tag + 'katana', None); bpy.context.collection.objects.link(e); n = 0
    for i, b in enumerate(j['elements']):
        f = lambda p: tuple((np.array((p[0], p[2], p[1])) - (8, 8, 3.8)) * PX * .85 * 1.0667); lo, hi = list(b['from']), list(b['to'])
        if i in (3, 4, 5, 6, 7) and not OLD: continue # the bands: the wrap already has them
        if i == 2 and not OLD: lo, hi = [5.9, 7, 6.6], [10.1, 7.6, 9.4]
        u = b['faces']['north']['uv'][0]; m = ('ogrip' if i == 0 else 'ogray' if i < 3 else 'ored' if i < 8 else 'blade' if u == 7.1 else 'white' if u == 9.1 else 'spine') if OLD else ('wrap' if i == 0 else 'bronze' if i < 3 else 'blade' if u == 7.1 else 'white' if u == 9.1 else 'spine')
        o = box(f'{tag}k{i}', f(lo), f(hi), _steel[m]); o.parent = e
        if i == 2 and not OLD: # oval guard: two more steps
            for q, (dx, dz) in enumerate(((1.0, -.5), (-.9, .45))): o = box(f'{tag}k2{"ab"[q]}', f([lo[0] + dx, 7.02, lo[2] + dz]), f([hi[0] - dx, 7.58, hi[2] - dz]), _steel['bronze']); o.parent = e
    return e
def sheath(tag):
    if 'saya' not in _steel: _steel['saya'] = mat_tex('saya', image('saya', 4, 32, lambda x, y: hx('21140F' if OLD else '7C4231') * (1.25 if x == 1 else 1) * (.8 if y % 5 == 0 and y < 11 else 1) * nz(x, y, 3)))
    e = bpy.data.objects.new(tag + 'sheath', None); bpy.context.collection.objects.link(e); z = 0
    for i, (dx, ln) in enumerate(((0, 6), (-.15, 5), (-.4, 5), (-.8, 4.4))): o = box(f'{tag}s{i}', ((-.85 + dx) * PX * .9, -.6 * PX, z * PX * .9), ((.85 + dx) * PX * .9, .6 * PX, (z + ln) * PX * .9), _steel['saya']); o.parent = e; z += ln
    return e
def cane(tag):
    """The gnarled staff: thin foot, crooked shaft, big knotted head with its whorl. Z up, origin at the hand (below the head)."""
    wd = lambda x, y: hx('86592F') * (.72 if (x * 3 + y) % 7 == 0 else 1.12 if (x + y * 2) % 5 == 0 else 1) * nz(x, y, 5); m = mat_tex('wood', image('wood', 8, 24, wd)); mk = mat_tex('knot', image('knot', 8, 8, lambda x, y: hx('86592F') * (.55 if int(math.hypot(x - 3.5, y - 3.5) * 1.1) % 2 else 1.15)))
    e = bpy.data.objects.new(tag + 'cane', None); bpy.context.collection.objects.link(e)
    for i, (x, y, z0, z1, a, b, r) in enumerate(((.1, 0, -17.5, -11, .55, .5, .05), (-.15, .1, -11.3, -5.5, .7, .65, -.04), (.1, -.1, -5.8, -.5, .85, .8, .05), (0, 0, -.8, 1.4, 1.15, 1.05, 0), (.2, 0, 1.2, 3.2, 1.7, 1.45, .10), (.3, 0, 2.9, 5.3, 1.95, 1.6, .06), (.1, 0, 5.1, 6.4, 1.45, 1.25, -.05), (.95, 0, 1.0, 2.2, .7, .9, .3))):
        o = box(f'{tag}c{i}', ((-a) * PX, -b * PX, 0), (a * PX, b * PX, (z1 - z0) * PX), {**{f: m for f in 'LRTD'}, 'F': mk if i == 5 else m, 'B': mk if i == 5 else m}); o.parent = e; o.location = (x * PX, y * PX, z0 * PX); o.rotation_euler = (0, r, 0)
    return e
def euler(p, y, r): return Matrix.Rotation(y, 4, 'Z') @ Matrix.Rotation(p, 4, 'X') @ Matrix.Rotation(r, 4, 'Y')
def frame(z, x):
    """Matrix whose Z goes along z and whose X is as close as it can to x."""
    z = Vector(z).normalized(); x = Vector(x); x = (x - z * x.dot(z)); x = x.normalized() if x.length > 1e-4 else z.orthogonal().normalized(); y = z.cross(x); return Matrix((x, y, z)).transposed().to_4x4()
def armframe(d, hint): z = -Vector(d).normalized(); return frame(z, hint)
def show(P, on):
    for k, o in P.items():
        for q in (o, *o.children): q.hide_render = not on
def pose(P, q):
    """q: at (x,y), z, yaw (0 looks to +y, positive to the left), lean (forward), side, twist (torso yaw), head (yaw,pitch) in the world of the hips, armR/armL direction (right, forward, up) in the torso, legR/legL (pitch forward, splay), blade & edge directions in the hips frame, or sheathed."""
    show(P, q.get('on', True))
    if not q.get('on', True): return
    base = Matrix.Translation((*q.get('at', (0, 0)), q.get('z', 0))) @ Matrix.Rotation(q.get('yaw', 0), 4, 'Z') @ Matrix.Rotation(-q.get('fall', 0), 4, 'X'); hip = base @ Matrix.Translation((0, 0, 12 * PX))
    tor = hip @ euler(-q.get('lean', 0), q.get('twist', 0), q.get('side', 0)); P['body'].matrix_world = tor
    hy, hp = q.get('head', (0, 0)); H = Matrix.Translation((tor @ Vector((0, 0, 12 * PX)))) @ (hip.to_3x3().to_4x4() @ euler(-hp, hy, 0)); P['head'].matrix_world = H
    if 'hair' in P: P['hair'].matrix_world = H
    for n, s in (('armR', 1), ('armL', -1)):
        d = Vector(q.get(n, (0, 0, -1))); A = tor @ Matrix.Translation((s * 6 * PX, 0, 10 * PX)) @ armframe(d, (1, 0, 0)); P[n].matrix_world = A
        if n + 's' in P: P[n + 's'].matrix_world = A
        q['_' + n] = A
    for n, s in (('legR', 1), ('legL', -1)):
        p, sp = q.get(n, (0, 0)); A = hip @ Matrix.Translation((s * 2 * PX, 0, 0)) @ Matrix.Rotation(-s * sp, 4, 'Y') @ Matrix.Rotation(p, 4, 'X') @ Matrix.Rotation(-s * q.get('foot', 0), 4, 'Z'); P[n].matrix_world = A
        if n + 's' in P: P[n + 's'].matrix_world = A
    if 'katana' in P:
        S = base @ Matrix.Translation(q['stand']) @ Matrix.Rotation(math.pi, 4, 'X') if q.get('stand') else tor @ Matrix.Translation((-4.9 * PX, .8 * PX, -.6 * PX)) @ frame((-.34, -.86, -.34), (0, .3, -1)); P['sheath'].matrix_world = S
        for o in P['katana'].children: k = o.name.split('k')[-1]; o.hide_render = bool(q.get('nosword')) or bool(q.get('sheathed')) and k.isdigit() and int(k) >= 8
        for o in P['cane'].children: o.hide_render = not q.get('cane') or bool(q.get('stand')) and int(o.name.split('c')[-1]) > 1
        for o in P['sheath'].children: o.hide_render = bool(q.get('nosheath'))
        if q.get('cane'): P['cane'].matrix_world = base @ Matrix.Translation(q['cane']) @ Matrix.Rotation(q.get('canetilt', 0), 4, 'X')
        if q.get('sheathed'): K = S @ Matrix.Translation((0, 0, -3.4 * PX))
        else:
            hand = q['_armR'] @ Vector((0, 0, -9 * PX)); m3 = hip.to_3x3(); K = Matrix.Translation(hand) @ frame(m3 @ Vector(q.get('blade', (0, 1, 0))), m3 @ -Vector(q.get('edge', (0, 0, -1))))
        P['katana'].matrix_world = K; q['_tip'] = K @ Vector((.05, 0, 23.5 * PX * .907)); q['_guard'] = K @ Vector((0, 0, 3.6 * PX))
def mix(a, b, k):
    if isinstance(a, bool) or a is None or isinstance(a, str): return b if k >= 1 else a
    if isinstance(a, (tuple, list, Vector)): return tuple(x + (y - x) * k for x, y in zip(a, b))
    return a + (b - a) * k
EASE = {'s': sm, 'o': lambda k: 1 - (1 - k) ** 3, 'i': lambda k: k ** 3, 'l': lambda k: k}
def keys(K, t, base=None):
    """K: list of (tick, dict[, ease into it]); what a row does not say is what the row before said."""
    full = []; cur = dict(base or {})
    for r in K: cur = {**cur, **r[1]}; full.append((r[0], cur, r[2] if len(r) > 2 else 's'))
    if t <= full[0][0]: return dict(full[0][1])
    for (a, p, _), (b, q, e) in zip(full, full[1:]):
        if t < b: k = EASE[e]((t - a) / (b - a)); return {n: mix(p.get(n, q[n]), q[n], k) for n in q}
    return dict(full[-1][1])
# ------------------------------------------------------------------ effects: one mesh rebuilt per frame
class FX:
    def __init__(s, cam=(0, 0, 0), lit=1., near=0.): s.V, s.F, s.C, s.D, s.U = [], [], [], [], []; s.n = 0; s.cam = np.array(cam, float); s.lit = lit; s.near = near
    def add(s, V, F, C, A=1., torn=0., uv=None, lit=None):
        V = np.asarray(V, float); m = len(V); C = np.asarray(C, float); C = np.tile(C, (m, 1)) if C.ndim == 1 else C; A = np.full(m, A) if np.ndim(A) == 0 else np.asarray(A); torn = np.full(m, torn) if np.ndim(torn) == 0 else np.asarray(torn)
        s.V.append(V); s.F += [tuple(i + s.n for i in f) for f in F]; s.C.append(lin(np.clip(C, 0, 1))); s.D.append(np.column_stack([A, torn, np.full(m, s.lit if lit is None else lit)])); s.U.append(np.zeros((m, 2)) if uv is None else np.asarray(uv, float)); s.n += m
    def strip(s, P, W, side, C, A=1., torn=0., cols=2, prof=None, uvs=(1, 1), seed=0, lit=None):
        """Strip along the points P, W wide to both sides of `side` (vector, one per point, or None to face the camera)."""
        P = np.asarray(P, float); n = len(P); W = np.full(n, W) if np.ndim(W) == 0 else np.asarray(W)
        if s.near: W = W * np.clip(np.linalg.norm(P - s.cam, axis=1) / s.near, .12, 1) # first person: thinner beside the eye
        if side is None: T = np.gradient(P, axis=0); S = np.cross(T, P - s.cam); S /= np.maximum(np.linalg.norm(S, axis=1, keepdims=True), 1e-9)
        else: S = np.asarray(side, float); S = np.tile(S, (n, 1)) if S.ndim == 1 else S
        w = np.linspace(-1, 1, cols) if prof is None else np.asarray(prof, float); c = len(w); V = (P[:, None] + S[:, None] * (W[:, None, None] * w[None, :, None])).reshape(-1, 3)
        F = [(i * c + j, i * c + j + 1, (i + 1) * c + j + 1, (i + 1) * c + j) for i in range(n - 1) for j in range(c - 1)]
        def full(a, d):
            a = np.asarray(a, float)
            if d: return a if a.ndim == 1 else (np.repeat(a, c, 0) if len(a) == n and len(a) != c else np.tile(a, (n, 1)) if len(a) == c else a)
            return np.full(n * c, float(a)) if a.ndim == 0 else np.repeat(a, c) if len(a) == n else np.tile(a, n) if len(a) == c else a
        L = np.concatenate([[0], np.cumsum(np.linalg.norm(np.diff(P, axis=0), axis=1))]); uv = np.column_stack([np.repeat(L * uvs[0], c) + seed * 7.13, np.tile(w * uvs[1], n) + seed * 3.7]); s.add(V, F, full(C, 1), full(A, 0), full(torn, 0), uv, lit); return s
    def star(s, at, r, C, A=1., pts=4, inner=.12, rot=0., push=0., long=None, lit=None):
        at = np.array(at, float); v = at - s.cam; v /= np.linalg.norm(v); at = at + v * push; x = np.cross(v, (0, 0, 1)); x /= np.linalg.norm(x); y = np.cross(x, v); V = [at]
        for i in range(pts * 2): a = rot + math.pi * i / pts; q = (r if long is None or i % 4 == 0 else r * long) if i % 2 == 0 else r * inner; V.append(at + (x * math.cos(a) + y * math.sin(a)) * q)
        s.add(V, [(0, i + 1, (i + 1) % (pts * 2) + 1) for i in range(pts * 2)], C, A, 0, None, lit)
    def puff(s, at, r, C, A, torn, seed):
        at = np.array(at, float); v = at - s.cam; v /= np.linalg.norm(v); x = np.cross(v, (0, 0, 1)); x /= np.linalg.norm(x); y = np.cross(x, v); k = 9; V = [at]; 
        for i in range(k): a = 2 * math.pi * i / k; q = r * (.78 + .34 * rnd(seed * 31 + i)); V.append(at + (x * math.cos(a) + y * math.sin(a) * .8) * q)
        ed = [torn] + [min(1, torn + .42)] * k; al = [A] + [A] * k; s.add(V, [(0, i + 1, (i + 1) % k + 1) for i in range(k)], C, al, ed, [(seed * 1.7, 0)] + [(seed * 1.7 + math.cos(6.283 * i / k) * 1.6, math.sin(6.283 * i / k) * 1.6) for i in range(k)])
    def cube(s, at, r, C, spin, A=1.):
        q = Quaternion((.4, .7, .59), spin).to_matrix(); L = np.array([[.62, .62, .62]] * 4 + [[1, 1, 1]] * 4)
        V = [tuple(np.array(at) + np.array(q @ Vector((x * r, y * r, z * r * .7)))) for z in (-1, 1) for x, y in ((-1, -1), (1, -1), (1, 1), (-1, 1))]; s.add(V, [(0, 1, 2, 3), (4, 5, 6, 7), (0, 1, 5, 4), (1, 2, 6, 5), (2, 3, 7, 6), (3, 0, 4, 7)], np.asarray(C) * L, A)
    def build(s, ob):
        me = ob.data; me.clear_geometry()
        if not s.F: return
        V, C, D, U = (np.concatenate(k) for k in (s.V, s.C, s.D, s.U)); me.from_pydata(V.tolist(), [], s.F); n = len(V)
        for nm, a in (('col', C), ('dat', D)):
            at = me.attributes.get(nm) or me.attributes.new(nm, 'FLOAT_COLOR', 'POINT'); at.data.foreach_set('color', np.column_stack([a, np.ones(n)]).astype(np.float32).ravel())
        u = me.uv_layers.get('uv') or me.uv_layers.new(name='uv'); li = np.zeros(len(me.loops), np.int32); me.loops.foreach_get('vertex_index', li); u.data.foreach_set('uv', U[li].astype(np.float32).ravel())
        if not me.materials: me.materials.append(bpy.data.materials['fx'])
        me.update()
def fxobject():
    mat_fx(); o = bpy.data.objects.new('fx', bpy.data.meshes.new('fx')); bpy.context.collection.objects.link(o); o.data.materials.append(bpy.data.materials['fx']); o.visible_shadow = o.visible_diffuse = o.visible_glossy = False; return o
def camera():
    c = bpy.data.cameras.new('cam'); c.sensor_fit = 'VERTICAL'; c.clip_start = .03; c.clip_end = 400; o = bpy.data.objects.new('cam', c); bpy.context.collection.objects.link(o); bpy.context.scene.camera = o; return o
def look(cam, eye, at, fov): cam.data.angle = math.radians(fov); d = Vector(at) - Vector(eye); cam.matrix_world = Matrix.Translation(eye) @ d.to_track_quat('-Z', 'Y').to_matrix().to_4x4()
def render(path, w, h, spp, den=True):
    s = bpy.context.scene; s.render.resolution_x, s.render.resolution_y, s.render.resolution_percentage = w, h, 100; s.cycles.samples = spp; s.cycles.use_denoising = den
    if den: s.cycles.denoiser = 'OPENIMAGEDENOISE'; s.cycles.denoising_prefilter = 'FAST'
    s.render.image_settings.file_format = 'PNG' if path.endswith('png') else 'JPEG'; s.render.image_settings.quality = 95; s.render.filepath = path; bpy.ops.render.render(write_still=True)
