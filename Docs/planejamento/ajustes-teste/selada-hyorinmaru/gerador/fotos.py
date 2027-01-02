import sys; sys.path.insert(0, sys.path[0]); from artes import *
O = '/tmp/claude-0/s/306187717434/scratchpad/selada-hyorinmaru/p/'; only = sys.argv[1:]; L = []
M = {1: [3.2, 5.5, 7.2, 20], 2: [3.4, 5.6, 7.2, 19], 3: [3.4, 11, 45.6, 115.5], 4: [3.6, 5.9, 8.2, 40]}
def a(n, te, t, v, w=760, h=480, **k): L.append((n, te, t, v, dict(w=w, h=h, **k)))
for te in M:
    for i, t in enumerate(M[te]):
        for v in ('fp', 'lado'): a(f'm{te}_{v}_{i}', te, t, v)
W1 = dict(eye=(-5.0, -.4, 2.3), at=(-.1, 3.0, .55), fov=48)
for o in 'ABC': a(f'op1_{o}', 1, 13, 'lado', 1000, 640, opt=o if o != 'A' else '', **W1); a(f'op1_{o}f', 1, 13, 'fp', 1000, 640, opt=o if o != 'A' else '')
F = dict(eye=(2.7, 2.7, 1.85), at=(.05, .5, 1.0), fov=50); a('op3_A', 3, 26 + 9, 'lado', 1000, 540, **F); a('op3_B', 3, 35, 'lado', 1000, 540, opt='light', **F); a('op3_Af', 3, 35, 'fp', 1000, 540); a('op3_Bf', 3, 35, 'fp', 1000, 540, opt='light')
G = dict(eye=(-4.6, 1.2, 2.0), at=(0, 2.2, 1.0), fov=48); a('op4_A', 4, 7.0, 'lado', 1000, 540, **G); a('op4_B', 4, 7.0, 'lado', 1000, 540, opt='thrust', **G); a('op4_Af', 4, 7, 'fp', 1000, 540); a('op4_Bf', 4, 7, 'fp', 1000, 540, opt='thrust')
B = dict(eye=(-1.9, -2.5, 1.75), at=(.05, 0, 1.0), fov=42); a('op2_A', 2, 0, 'lado', 1000, 540, opt='carry', **B); a('esp_c', 2, 0, 'lado', 900, 480, opt='carry', eye=(-.9, -1.9, 1.9), at=(.06, 0, 1.2), fov=36); a('esp_m', 2, 0, 'lado', 900, 480, eye=(1.35, 1.35, 1.35), at=(.36, .62, .72), fov=46); a('op2_Af', 1, 3.2, 'lado', 1000, 540, **B)
for te, t in ((1, 5.9), (2, 6.8), (3, 45.4), (4, 6.0)): a(f'alvo{te}', te, t, 'alvo')
for te, t in ((1, 7), (2, 7.4), (3, 20), (4, 8.5)): a(f'longe{te}', te, t, 'longe')
for te, t in ((1, 8), (2, 7.6), (3, 16), (4, 8.2)): a(f'red{te}', te, t, 'fp', reduced=True)
C = dict(eye=(-2.6, 2.6, 1.8), at=(0, .1, .95), fov=42); D = dict(eye=(2.7, 1.9, 1.8), at=(0, .05, .95), fov=42)
a('pos1a', 1, 3.2, 'lado', eye=(1.9, -2.6, 1.9), at=(0, 0, 1.05), fov=44); a('pos1b', 1, 5.35, 'lado', eye=(-2.9, 1.9, 1.7), at=(0, .0, 1.25), fov=52); a('pos1c', 1, 9, 'lado', **C); a('pos2a', 2, 3.8, 'lado', **C); a('pos2b', 2, 9.5, 'lado', eye=(2.4, 2.6, 1.8), at=(.15, .1, .9), fov=48); a('pos3', 3, 10, 'lado', eye=(1.9, 2.6, 1.7), at=(.25, .1, 1.05), fov=46); a('pos4a', 4, 3.8, 'lado', **D); a('pos4b', 4, 8, 'lado', eye=(-2.4, 2.9, 1.8), at=(0, .4, .95), fov=46)
N = [(f'noite{te}', te, t, 'lado', dict(w=760, h=480)) for te, t in ((1, 7.2), (2, 7.6), (3, 16), (4, 12))]
NV = [(f'neve{te}', te, t, 'lado', dict(w=760, h=480)) for te, t in ((1, 8.5), (2, 8.5), (3, 16), (4, 12))] + [(f'nevef{te}', te, t, 'fp', dict(w=760, h=480)) for te, t in ((1, 12), (2, 9))]
CI = [('op2_B', 2, 0, 'lado', dict(w=1000, h=540, opt='carry', **B)), ('op2_Bf', 1, 3.2, 'lado', dict(w=1000, h=540, **B))]
for LL, kw in ((L, {}), (N, dict(night=True)), (NV, dict(snow=True)), (CI, dict(back=False))):
    LL = [q for q in LL if not only or any(q[0].startswith(o) for o in only)]
    if LL:
        S = Stage(**kw)
        for n, te, t, v, k in LL: S.draw(te, t, v, O + n + '.png', spp=20, **k); print('F', n, S.faces, flush=True)
