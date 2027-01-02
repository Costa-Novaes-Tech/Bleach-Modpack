import sys; sys.path.insert(0, sys.path[0]); from artes import *; import time
O = '/tmp/claude-0/s/306187717434/scratchpad/selada-nozarashi/film/'; os.makedirs(O, exist_ok=True); L = []
def seg(name, te, a, b, step, opt=''): L.extend((name, te, round(a + i * step, 3), opt) for i in range(round((b - a) / step)))
T = 1 / 3
seg('1', 1, -2, 12, T); seg('1', 1, 12, 22, 2 * T); seg('2', 2, -2, 12, T); seg('2', 2, 12, 40, 2 * T); seg('3', 3, -2, 12, T); seg('3', 3, 12, 42, 2 * T); seg('3v', 3, 0, 10, 2 * T, 'volta'); seg('4', 4, 0, 8, 2 * T); seg('4', 4, 8, 18, T); seg('4', 4, 18, 36, 2 * T); seg('1g', 1, 0, 14, 2 * T, 'solto'); seg('4g', 4, 8, 24, 2 * T, 'solto')
S = Stage(); t0 = time.time(); n = 0; print(len(L) * 2)
for nm, te, t, opt in L:
    for v in ('fp', 'lado'):
        f = f'{O}{nm}_{v}_{round(t * 3) + 30:04d}.jpg'
        if os.path.exists(f): continue
        S.draw(te, t, v, f, w=640, h=416, spp=6, opt=opt); n += 1
        if n % 40 == 0: print('N', n, round((time.time() - t0) / n, 2), flush=True)
print('FIM', n, time.time() - t0)
