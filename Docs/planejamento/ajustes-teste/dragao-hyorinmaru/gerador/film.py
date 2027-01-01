"""Frames of the preview. film.py day|night first last. Half a tick each; what exists is kept."""
from cena import *; import time
kind, a, b = sys.argv[1], int(sys.argv[2]), int(sys.argv[3]); O = os.path.expanduser('~/bleach-rascunho/dragao/film2/'); os.makedirs(O, exist_ok=True); night = kind == 'night'; C = Cena(night, False, False); t0 = time.time(); n = 0
SZ = {'fp': (768, 480), 'alvo': (512, 480), 'lado': (1280, 420)}
for k in range(a, b):
    for v, (w, h) in SZ.items():
        f = f'{O}{kind}_{v}_{k + 20:04d}.jpg'
        if os.path.exists(f): continue
        C.draw(k / 2, v, f, w=w, h=h, spp=10, mask=f[:-4] + '_m.png' if night else None); n += 1
        if n % 60 == 0: print(n, round((time.time() - t0) / n, 2), flush=True)
print('FIM', kind, a, b, n, round(time.time() - t0), flush=True)
