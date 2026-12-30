from onde import *
import sys; sys.path.insert(0, sys.path[0]); from artes import *; import time
O = T+'film/'; os.makedirs(O, exist_ok=True); L = []
def seg(name, te, a, b, step, sp, opt=''): n = round((b - a) / step); L.extend((name, te, round(a + i * step, 3), sp, opt) for i in range(n))
T = 1 / 3
seg('1', 1, -1, 29, T, 2); seg('2', 2, 5, 50, T, 2); seg('3', 3, 0, 36, T, 2); seg('3', 3, 36, 78, 2 * T, 1); seg('4', 4, 0, 14, 2 * T, 1); seg('4', 4, 14, 36, T, 2); seg('4', 4, 36, 66, 2 * T, 1); seg('2b', 2, 7, 50, 2 * T, 1, 'double')
json.dump(L, open(O + 'lista.json', 'w')); S = Stage(); t0 = time.time(); n = 0
for nm, te, t, sp, opt in L:
    for v in ('fp', 'lado'):
        f = f'{O}{nm}_{v}_{round(t * 3) + 30:04d}.jpg'
        if os.path.exists(f): continue
        S.draw(te, t, v, f, w=640, h=416, spp=8, opt=opt); n += 1
        if n % 40 == 0: print(n, round((time.time() - t0) / n, 2), flush=True)
print('FIM', n, time.time() - t0)
