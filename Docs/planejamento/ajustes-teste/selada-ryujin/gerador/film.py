import sys; sys.path.insert(0, sys.path[0]); from artes import *; import time
O = '/tmp/claude-0/s/306187717434/scratchpad/selada-ryujin/film/'; os.makedirs(O, exist_ok=True); L = []
def seg(te, a, b, step): L.extend((te, round(a + i * step, 3)) for i in range(round((b - a) / step)))
T = 1 / 3
for te, a, b, e in ((1, 4, 10, 24), (2, 4, 10, 24), (3, 5.334, 14, 32), (4, 7.334, 16.667, 38)): seg(te, 0, a, 2 * T); seg(te, a, b, T); seg(te, b, e, 2 * T)
L = [(te, round(round(t * 3) / 3, 3)) for te, t in L]
S = Stage(); t0 = time.time(); n = 0
for te, t in L:
    for v in ('fp', 'lado'):
        f = f'{O}{te}_{v}_{round(t * 3):04d}.jpg'
        if os.path.exists(f): continue
        S.draw(te, t, v, f, w=640, h=416, spp=6); n += 1
        if n % 20 == 0: print(n, 2 * len(L), round((time.time() - t0) / n, 2), flush=True)
print('FIM', n, time.time() - t0)
