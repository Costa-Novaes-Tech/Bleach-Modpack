from onde import *
import sys; sys.path.insert(0, sys.path[0]); from artes import *
O = T+'p/'; only = sys.argv[1:] ; L = []
M = {1: [5, 10.7, 13.4, 18], 2: [10.5, 13.6, 26.6, 37.8], 3: [5.2, 10.5, 11.9, 33.2], 4: [1.1, 12, 24.9, 62.2]}
def a(n, te, t, v, w=760, h=480, **k): L.append((n, te, t, v, dict(w=w, h=h, **k)))
for te in M:
    for i, t in enumerate(M[te]):
        for v in ('fp', 'lado'): a(f'm{te}_{v}_{i}', te, 13.2 if (te, i, v) == (2, 1, 'fp') else t, v)
F = dict(eye=(-2.7, 3.2, 2.0), at=(-.50, .55, 1.12), fov=58)
WD = dict(eye=(-6.6, 3.6, 2.2), at=(.2, 4.4, 1.), fov=48); a('op2_A', 2, 37.8, 'lado', 1000, 540, **WD); a('op2_B', 2, 37.8, 'lado', 1000, 540, opt='double', **WD); a('op2_Af', 2, 37.8, 'fp', 1000, 540); a('op2_Bf', 2, 37.8, 'fp', 1000, 540, opt='double')
a('op3_A', 3, 11.9, 'lado', 1000, 540); a('op3_B', 3, 13.4, 'lado', 1000, 540, opt='press'); a('op3_Af', 3, 33, 'fp', 1000, 540); a('op3_Bf', 3, 33, 'fp', 1000, 540, opt='press')
a('op4_A', 4, 24.9, 'lado', 1000, 540, **F); a('op4_B', 4, 24.9, 'lado', 1000, 540, opt='over', **F); a('op4_Af', 4, 12, 'fp', 1000, 540); a('op4_Bf', 4, 12, 'fp', 1000, 540, opt='over')
for te, t in ((1, 13), (2, 26.6), (3, 11.7), (4, 25)): a(f'alvo{te}', te, t, 'alvo')
for te, t in ((1, 13.6), (2, 37.8), (3, 11.8), (4, 25)): a(f'longe{te}', te, t, 'longe')
for te, t in ((1, 13), (3, 11.9), (4, 24.9)): a(f'red{te}', te, t, 'fp', reduced=True)
C = dict(eye=(-2.6, 2.6, 1.9), at=(0, .1, .95), fov=40)
D = dict(eye=(2.8, 1.7, 1.9), at=(0, .05, .95), fov=40); a('pos1a', 1, 5, 'lado', **D); a('pos1b', 1, 9.6, 'lado', **C); a('pos1c', 1, 18, 'lado', **C); a('pos2a', 2, 11, 'lado', **D); a('pos2b', 2, 20, 'lado', eye=(-2.6, 10.8, 1.9), at=(-.1, 8., .95), fov=44); a('pos3a', 3, 5.4, 'lado', eye=(2.8, 1.7, 1.9), at=(0, .05, 1.1), fov=46); a('pos3b', 3, 10, 'lado', eye=(-2.6, 2.6, 1.9), at=(0, .25, .8), fov=42); a('pos4', 4, 12, 'lado', eye=(-1.8, 3.0, 1.9), at=(0, .1, 1.05), fov=44)
N = [(f'noite{te}', te, t, 'lado', dict(w=760, h=480)) for te, t in ((1, 13.4), (2, 26.6), (3, 11.9), (4, 24.9))]
for LL, ng in ((L, False), (N, True)):
    LL = [q for q in LL if not only or any(q[0].startswith(o) for o in only)]
    if LL:
        S = Stage(ng)
        for n, te, t, v, k in LL: S.draw(te, t, v, O + n + '.png', spp=20, **k); print(n, S.faces, flush=True)
