import sys; sys.path.insert(0, sys.path[0]); from artes import *; import time
O = '/tmp/claude-0/s/306187717434/scratchpad/selada-nozarashi/t/'; os.makedirs(O, exist_ok=True); S = None
for n, te, t, v, *k in json.loads(sys.argv[1]):
    k = k[0] if k else {}; ng, sn = k.pop('night', False), k.pop('snow', False)
    if S is None or (S.night, S.snow) != (ng, sn): S = Stage(ng, sn)
    a = time.time(); S.draw(te, t, v, O + n + '.png', **{**dict(w=640, h=404, spp=8), **k}); print('T', n, S.faces, round(time.time() - a, 2), flush=True)
