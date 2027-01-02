import sys; sys.path.insert(0, sys.path[0]); from artes import *
O = '/tmp/claude-0/s/306187717434/scratchpad/selada-nozarashi/p/'; S = Stage(); FX(np.zeros(3)).build(S.fx)
for E in S.E: show(E, False)
for o in S.old.children: o.hide_render = True
j = json.load(open(R + 'models/item/nozarashi_shikai.json')); C = {}; e = bpy.data.objects.new('shk', None); bpy.context.collection.objects.link(e)
def col(t):
    for k, v in (('gold', 'D9B23C'), ('brass', 'D9B23C'), ('quartz', 'ECE6DF'), ('green', '4B6B2E'), ('wool', 'CFC8B8'), ('bone', 'DAD3BC'), ('black', '15171C'), ('deepslate', '3E3E44'), ('iron', 'C9CDD2')):
        if k in t: return v
    return '6A6A70'
for i, b in enumerate(j['elements']):
    t = j['textures'].get(next(iter(b['faces'].values()))['texture'][1:], ''); m = C.setdefault(t, mat_tex('s' + t, image('s' + t, 8, 8, lambda x, y, v=col(t): hx(v) * nz(x, y, 3)))); f = lambda p: tuple((np.array((p[0], p[2], p[1])) - (8, 8, 3.8)) * PX * 1.0)
    o = box(f's{i}', f(b['from']), f(b['to']), m); o.parent = e
S.P2 = shinigami('q'); FL = FX((0, 0, 0)); q = dict(REST)
pose(S.P, dict(q, at=(1.6, 0))); pose(S.P2, dict(q, at=(-2.2, 0), patch=True))
for o in S.P2['katana'].children: o.hide_render = True
for o in S.P2['sheath'].children: o.hide_render = True
e.matrix_world = S.P2['katana'].matrix_world @ Matrix.Translation((0, 0, -.55)) @ Matrix.Scale(2.05, 4)
S.cam_ = look(S.cam, (10.6, 3.4, 4.6), (-.6, 4.0, 1.15), 40); fx = FX(np.array(S.cam.matrix_world.translation), 1., 0)
for x, L, c in ((1.6, 4.5, WHT), (-2.2, 12., hx('E9C66A'))):
    P = np.array([(x, y, .02) for y in np.linspace(.6, L, 30)]); fx.strip(P, .10, (1, 0, 0), INK, 1); fx.strip(P + (0, 0, .012), .06, (1, 0, 0), c, 1)
    for y in range(1, int(L) + 1): Q = np.array([(x - .28, y, .03), (x + .28, y, .03)]); fx.strip(Q, .045, (0, 1, 0), INK, 1); fx.strip(Q + (0, 0, .01), .022, (0, 1, 0), c, 1)
    if L == 4.5: Q = np.array([(x - .28, L, .03), (x + .28, L, .03)]); fx.strip(Q, .045, (0, 1, 0), INK, 1); fx.strip(Q + (0, 0, .01), .022, (0, 1, 0), c, 1)
fx.build(S.fx); render(O + 'escala.png', 1912, 620, 20); print('T ok')
