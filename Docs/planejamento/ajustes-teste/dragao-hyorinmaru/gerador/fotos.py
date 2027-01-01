"""Pictures of the board. fotos.py [day|night|snow|plain ...]"""
from cena import *; import time
B = os.path.expanduser('~/bleach-rascunho/dragao/p2/'); W_ = dict(w=960, h=600, spp=40)
M = [(1.5, 3.2), (6, 4.6), (10.6, 7.6), (21, 11.8), (23.8, 12.4), (44, 12.6)]; SIDE = lambda y: dict(eye=[11.5, y - 1.2, 3.2], at=[-.2, y - 1.6, 1.55], fov=64)
CLOSE = {'cab': (6, [4.6, 9.6, 2.3], [-.1, 5.0, 1.6], 52), 'frente': (13, [1.7, 14.6, 1.7], [0, 10., 1.6], 60), 'corpo': (9, [6.4, 5.6, 2.9], [-.8, 3.4, 1.25], 58), 'ventre': (14, [5.6, 11.2, .6], [-.2, 8.0, 1.7], 56), 'nasce': (3.2, [7.6, -4.2, 4.2], [-.2, 1.2, 1.1], 54), 'coroa': (27, [9.4, 10.6, 3.2], [0, 14.4, 1.7], 56)}
def go(k):
    C = Cena(k in ('night', 'plainnight'), k == 'snow', k in ('plain', 'plainnight')); L = []
    if k == 'day':
        for i, (t, y) in enumerate(M): L += [(f'm{i}_fp', t, 'fp', {}), (f'm{i}_lado', t, 'lado', SIDE(y)), (f'm{i}_alvo', t, 'alvo', {})]
        for n, (t, e, a, f) in CLOSE.items(): L.append((n, t, 'lado', dict(eye=e, at=a, fov=f, w=1280, h=800, spp=48)))
        L += [('longe0', 11, 'longe', dict(far=True)), ('longe1', 25, 'longe', dict(far=True)), ('red0', 9, 'lado', dict(SIDE(6.4), reduced=True)), ('red1', 26, 'lado', dict(SIDE(12.4), reduced=True)), ('prog', 7, 'lado', dict(eye=[9.0, 5.0, 3.0], at=[-.2, 3.6, 1.4], fov=62)), ('branco', 22.3, 'lado', dict(eye=[12.5, 9.2, 3.2], at=[0, 9.2, 1.7], fov=70, w=1280, h=720, mask=B + 'branco_m.png'))]
    elif k == 'plain': L += [('liso', 7, 'lado', dict(eye=[9.0, 5.0, 3.0], at=[-.2, 3.6, 1.4], fov=62, mask=B + 'liso_m.png'))]
    elif k == 'plainnight': L += [('noiteb0', 7, 'lado', dict(eye=[9.0, 5.0, 3.0], at=[-.2, 3.6, 1.4], fov=62, mask=B + 'noiteb0_m.png')), ('noiteb1', 26, 'lado', dict(SIDE(12.4), mask=B + 'noiteb1_m.png'))]
    elif k == 'night': L += [('noite0', 7, 'lado', dict(eye=[9.0, 5.0, 3.0], at=[-.2, 3.6, 1.4], fov=62, mask=B + 'noite0_m.png')), ('noite1', 26, 'lado', dict(SIDE(12.4), mask=B + 'noite1_m.png')), ('noitecab', 6, 'lado', dict(eye=[4.6, 9.6, 2.3], at=[-.1, 5.0, 1.6], fov=52, mask=B + 'noitecab_m.png'))]
    elif k == 'snow': L += [('neve0', 9, 'lado', SIDE(6.4)), ('neve1', 26, 'lado', SIDE(12.4))]
    elif k == 'corobra' or k == 'corazul': L += [(k, 6, 'lado', dict(eye=[4.6, 9.6, 2.3], at=[-.1, 5.0, 1.6], fov=52))]
    elif k == 'escala': # the hydra of the Bankai as grey tubes, from HydraMotion: only its size
        J = [(0, 16.6), (1, 13.7), (-1, 13.7)]; import cena; fx0 = cena.fog
        def tubes(fx, *a, **q):
            fx0(fx, *a, **q)
            for s, top in J:
                P = np.array([(s * 2.6, 0, .15), (-s * 3, -4, 6.2), (s * 12, -5, 15.3), (s * 5, 3.5, top)], float); u = np.linspace(0, 1, 26)[:, None]; c = P[0] * (1 - u) ** 3 + 3 * P[1] * (1 - u) ** 2 * u + 3 * P[2] * (1 - u) * u * u + P[3] * u ** 3; c = c + (-3.5, 3, 0); fx.strip(c, 1.05, None, hx('8FA0B6'), .55)
        cena.fog = tubes; L += [('escala', 17, 'lado', dict(eye=[27, 5.6, 6.0], at=[0, 6.4, 7.2], fov=41, w=1280, h=800))]
    for n, t, v, o in L: a = time.time(); C.draw(t, v, B + n + '.png', **dict(W_, **o)); print('T', n, C.faces, C.total, round(time.time() - a, 2), flush=True)
for k in sys.argv[1:]: go(k)
