import sys; sys.path.insert(0, sys.path[0]); from artes import *
O = '/tmp/claude-0/s/306187717434/scratchpad/selada-nozarashi/p/'; os.makedirs(O, exist_ok=True); only = sys.argv[1:]; L = []
M = {1: [(3.2, ''), (5.35, ''), (7.2, ''), (13, '')], 2: [(1.2, ''), (3.2, ''), (10, ''), (31, '')], 3: [(3.4, ''), (6, ''), (44, ''), (3.8, 'volta')], 4: [(10, ''), (12.35, ''), (14.6, ''), (24, '')]}
def a(n, te, t, v, w=760, h=480, **k): L.append((n, te, t, v, dict(w=w, h=h, **k)))
for te in M:
    for i, (t, o) in enumerate(M[te]):
        for v in ('fp', 'lado'): a(f'm{te}_{v}_{i}', te, t, v, opt=o)
W = dict(eye=(-5.6, 7.6, 2.5), at=(-.2, .8, 2.25), fov=50)
for k, o in (('A', ''), ('B', 'roxo')): a('op1_' + k, 2, 10, 'lado', 1000, 540, opt=o, **W); a(f'op1_{k}f', 2, 10, 'fp', 1000, 540, opt=o)
for k, o in (('A', ''), ('B', 'peso')): a('op2_' + k, 2, 10, 'alvo', 1000, 540, opt=o); a(f'op2_{k}f', 2, 10, 'fp', 1000, 540, opt=o)
for k, o in (('A', ''), ('B', 'borda')): a('op3_' + k, 3, 44, 'fp', 1000, 540, opt=o); a(f'op3_{k}f', 3, 44, 'fp', 1000, 540, opt=o, level=.2)
for k, o in (('A', 'solto'), ('B', '')): a('op4_' + k, 4, 13, 'lado', 1000, 540, opt=o); a(f'op4_{k}f', 1, 6, 'fp', 1000, 540, opt=o)
for te, t in ((1, 6), (2, 10), (3, 9), (4, 12.7)): a(f'alvo{te}', te, t, 'alvo'); a(f'longe{te}', te, {1: 6.6, 4: 13}.get(te, t), 'longe')
for te, t in ((1, 7), (2, 10), (4, 13.5)): a(f'red{te}', te, t, 'fp', reduced=True)
C = dict(eye=(2.2, 3.0, 2.0), at=(0, 0, 1.12), fov=46); D = dict(eye=(-2.6, 2.6, 1.9), at=(0, 0, 1.02), fov=46); FC = dict(eye=(1.0, 1.7, 1.75), at=(.02, 0, 1.60), fov=30)
a('pos1a', 1, 0, 'lado', **C); a('pos1b', 1, 3.4, 'lado', **C); a('pos1c', 1, 12, 'lado', **D); a('pos2', 2, 24, 'lado', eye=(2.4, 2.9, 1.7), at=(0, 0, 1.05), fov=46, reduced=True, opt='peso'); a('pos3a', 3, 0, 'lado', **FC); a('pos3b', 3, 3.2, 'lado', **C); a('pos3c', 3, 5.0, 'lado', **C); a('pos3d', 3, 44, 'lado', **C); a('pos4a', 4, 3.4, 'lado', **C); a('pos4b', 4, 10, 'lado', **D); a('pos4c', 4, 20, 'lado', **D); a('pos4d', 4, 23.5, 'lado', **C)
for te, t in ((1, 7), (2, 10), (3, 44), (4, 14)): a(f'neve{te}', te, t, 'fp', snow=True); a(f'noite{te}', te, {1: 6.4, 4: 13.4}.get(te, t), 'lado', night=True)
L.sort(key=lambda q: (q[4].get('night', False), q[4].get('snow', False))); S = None
for n, te, t, v, k in L:
    if os.path.exists(O + n + '.png'): continue
    if only and not any(n.startswith(o) for o in only): continue
    ng, sn = k.pop('night', False), k.pop('snow', False)
    if S is None or (S.night, S.snow) != (ng, sn): S = Stage(ng, sn)
    S.draw(te, t, v, O + n + '.png', spp=20, **k); print('T', n, S.faces, flush=True)
