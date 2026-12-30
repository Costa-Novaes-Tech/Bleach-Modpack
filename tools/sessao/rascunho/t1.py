from onde import *
import sys; sys.path.insert(0, sys.path[0]); from artes import *; import time
O = T+'p/'; os.makedirs(O, exist_ok=True); S = Stage(); L = json.loads(sys.argv[1])
for n, te, t, v, *k in L: a = time.time(); S.draw(te, t, v, O + n + '.png', **(k[0] if k else {})); print('T', n, S.faces, round(time.time() - a, 2), flush=True)
