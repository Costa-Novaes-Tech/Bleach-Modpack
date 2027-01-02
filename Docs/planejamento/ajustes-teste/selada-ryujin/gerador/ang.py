import sys; sys.path.insert(0, sys.path[0]); from artes import *
def an(d): r, f, u = (float(q) for q in np.array(d) / np.linalg.norm(d)); a = -math.acos(max(-1, min(1, -u))); b = math.atan2(-r, f) if abs(math.sin(a)) > .05 else 0; return round(a, 2), round(-b if 0 else b, 2)
# Minecraft: x negative lifts ahead; y positive turns the lifted arm to the left of the body
for nm, fn, ts in (('1', nadpose, (3.4, 4.7, 6.3, 7.2)), ('2', recpose, (3.4, 4.4, 5.8, 7.2, 8.4)), ('3', ikpose, (2.2, 5.4, 8)), ('4', sopose, (6, 7.8, 10, 14.6))):
    for t in ts:
        q = fn(t); print(nm, t, 'R', an(q['armR']), 'L', an(q['armL']), 'giro', round(q['twist'], 2), 'incl', round(q['lean'], 2), 'pernas', [round(q[k][0], 2) for k in ('legR', 'legL')], 'abre', [round(q[k][1], 2) for k in ('legR', 'legL')], 'z', round(q['z'], 2), 'lam', [round(float(v), 2) for v in np.array(q['blade']) / np.linalg.norm(q['blade'])])
