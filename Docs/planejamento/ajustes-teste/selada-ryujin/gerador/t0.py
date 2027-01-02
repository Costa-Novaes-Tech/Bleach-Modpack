import sys; sys.path.insert(0, sys.path[0]); from base import *; import time
O = '/tmp/claude-0/s/306187717434/scratchpad/selada-senbonzakura/p/'
reset(); world(); P = shinigami('a'); E = hollow('e'); fxobject(); c = camera()
pose(P, dict(at=(0, 0), yaw=0, armR=(.3, .5, -.8), armL=(-.15, .05, -1), blade=(.2, .8, .5), edge=(0, .5, -.8), legR=(-.3, 0), legL=(.3, 0)))
pose(E, dict(at=(0, 3), yaw=math.pi, armR=(0, .9, -.3), armL=(0, .9, -.3)))
for i, (e, a, f) in enumerate((((-3.2, 2.6, 1.9), (0, 1, 1), 50), ((2.6, -1.8, 2), (0, .6, 1), 50))):
    look(c, e, a, f); t = time.time(); render(O + f't0_{i}.png', 760, 480, 12); print('T', time.time() - t)
