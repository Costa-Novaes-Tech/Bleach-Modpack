import sys; sys.path.insert(0, sys.path[0]); from artes import *; import time
O = '/tmp/claude-0/s/306187717434/scratchpad/selada-hyorinmaru/film/'; os.makedirs(O, exist_ok=True); L = []
def seg(name, te, a, b, step, opt=''): n = round((b - a) / step); L.extend((name, te, round(a + i * step, 3), opt) for i in range(n))
T = 1 / 3
D = 2 * T; Q = 4 * T; seg('1', 1, -1, 3, D); seg('1', 1, 3, 9, T); seg('1', 1, 9, 20, D); seg('1', 1, 20, 46, Q); seg('2', 2, -1, 3, D); seg('2', 2, 3, 9, T); seg('2', 2, 9, 20, D); seg('2', 2, 20, 43, Q); seg('4', 4, -1, 3, D); seg('4', 4, 3, 10, T); seg('4', 4, 10, 20, D); seg('4', 4, 20, 66, Q); seg('3', 3, -1, 13, D); seg('3', 3, 13, 40, Q); seg('3', 3, 40, 54, D); seg('3', 3, 54, 126, Q); L = [q for q in L if not sys.argv[1:] or q[0] in sys.argv[1:]]
S = Stage(); t0 = time.time(); n = 0
for nm, te, t, opt in L:
    for v in ('fp', 'lado'):
        f = f'{O}{nm}_{v}_{round(t * 3) + 30:04d}.jpg'
        if os.path.exists(f): continue
        S.draw(te, t, v, f, w=576, h=374, spp=5, opt=opt); n += 1
        if n % 40 == 0: print('N', n, round((time.time() - t0) / n, 2), flush=True)
print('FIM', n, time.time() - t0)
