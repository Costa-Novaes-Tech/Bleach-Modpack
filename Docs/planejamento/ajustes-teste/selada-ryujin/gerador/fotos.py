import sys; sys.path.insert(0, sys.path[0]); from artes import *
O = '/tmp/claude-0/s/306187717434/scratchpad/selada-ryujin/p/'; only = sys.argv[1:]; L = []
import base
M = {1: [4.2, 6.2, 8.2, 14], 2: [4, 6, 8.2, 13.5], 3: [5.6, 8.6, 11.5, 19], 4: [6.8, 12.8, 15.8, 22]}
def a(n, te, t, v, w=760, h=480, **k): L.append((n, te, t, v, dict(w=w, h=h, **k)))
for te in M:
    for i, t in enumerate(M[te]):
        for v in ('fp', 'lado'): a(f'm{te}_{v}_{i}', te, t, v)
WP = dict(eye=(-7.6, 1.2, 2.5), at=(0, 3.6, .9), fov=48); a('op3_A', 3, 11.6, 'lado', 1000, 540); a('op3_B', 3, 16, 'lado', 1000, 540, opt='peso', **WP); a('op3_Af', 3, 11.2, 'fp', 1000, 540); a('op3_Bf', 3, 16, 'fp', 1000, 540, opt='peso')
WS = dict(eye=(-4.9, 1.2, 1.95), at=(0, 2.7, 1.0), fov=46); a('op4_A', 4, 15.8, 'lado', 1000, 540, **WS); a('op4_B', 4, 21.4, 'lado', 1000, 540, opt='mao', eye=(-4.6, .6, 1.9), at=(0, 1.3, .8), fov=46); a('op4_Af', 4, 12.8, 'fp', 1000, 540); a('op4_Bf', 4, 13, 'fp', 1000, 540, opt='mao')
WR = dict(eye=(-7.4, .3, 3.5), at=(-.2, 3.1, .6), fov=50); a('op2_A', 2, 9.6, 'lado', 1000, 540, **WR); a('op2_B', 2, 9.6, 'lado', 1000, 540, push=True, **WR); a('op2_Af', 2, 9.6, 'fp', 1000, 540); a('op2_Bf', 2, 9.6, 'fp', 1000, 540, push=True)
for te, t in ((1, 7.6), (2, 6.4), (3, 7.9), (4, 12)): a(f'alvo{te}', te, t, 'alvo')
for te, t in ((1, 8), (2, 7.4), (3, 11.5), (4, 15.8)): a(f'longe{te}', te, t, 'longe')
for te, t in ((1, 8.2), (2, 6.2), (3, 11.5), (4, 15)): a(f'red{te}', te, t, 'fp', reduced=True)
C = dict(eye=(-2.6, 3.0, 1.9), at=(0, .1, .95), fov=42)
a('pos1a', 1, 4.4, 'lado', eye=(-2.7, 2.6, 1.8), at=(0, .1, 1.25), fov=52); a('pos1b', 1, 13, 'lado', eye=(-2.7, 2.6, 1.8), at=(0, .3, .95), fov=44)
a('pos2a', 2, 4.2, 'lado', **C); a('pos2b', 2, 12, 'lado', eye=(-.4, 3.8, 1.5), at=(-.0, 0, .95), fov=44)
a('pos3a', 3, 5.8, 'lado', eye=(-2.6, 2.2, 1.8), at=(0, .15, .95), fov=44); a('pos3b', 3, 13, 'lado', eye=(1.05, 4.35, 1.05), at=(-.05, 2.0, 1.02), fov=54)
a('pos4a', 4, 7.4, 'lado', eye=(2.4, 2.4, 1.7), at=(0, .1, .95), fov=46); a('pos4b', 4, 12.8, 'lado', eye=(2.5, 2.7, 1.8), at=(0, 2.35, 1.05), fov=46)
Z = dict(eye=(-1.7, 2.4, 1.6), at=(0, .25, .95), fov=46); a('esp_obra', 6, 0, 'lado', eye=(-1.9, 1.9, 1.4), at=(-.1, .1, .8), fov=46); a('esp_beng', 5, 0, 'lado', **Z); a('esp_tiras', 5, 1.8, 'lado', opt='peel', **Z)
N = [(f'noite{te}', te, t, 'lado', dict(w=760, h=480)) for te, t in ((1, 8), (2, 7.4), (3, 11.5), (4, 15.8))]
V = [(f'neve{te}', te, t, 'lado', dict(w=760, h=480)) for te, t in ((1, 8), (2, 7.4), (3, 11.5), (4, 15.8))]
H = [('esp_hoje', 6, 0, 'lado', dict(w=760, h=480, eye=(-1.9, 1.9, 1.4), at=(-.1, .1, .8), fov=46))]
for LL, ng, old in ((L, False, False), (N, True, False), (V, False, False), (H, False, True)):
    LL = [q for q in LL if not only or any(q[0].startswith(o) for o in only)]
    if LL:
        base.OLD = old; S = Stage(ng, LL[0][0].startswith('neve'))
        for n, te, t, v, k in LL: S.draw(te, t, v, O + n + '.png', spp=20, **k); print(n, S.faces, flush=True)
print('FIM')
