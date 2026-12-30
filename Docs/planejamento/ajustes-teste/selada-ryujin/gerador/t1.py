import sys; sys.path.insert(0, sys.path[0]); from artes import *; import time
O = '/tmp/claude-0/s/306187717434/scratchpad/selada-ryujin/p/'; os.makedirs(O, exist_ok=True); L = json.loads(sys.argv[1]); S = Stage(len(sys.argv) > 2)
for n, te, t, v, *k in L: a = time.time(); S.draw(te, t, v, O + n + '.png', **(k[0] if k else {})); print('T', n, S.faces, round(time.time() - a, 2), flush=True)
