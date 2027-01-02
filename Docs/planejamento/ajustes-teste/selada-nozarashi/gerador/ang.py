import sys; sys.path.insert(0, sys.path[0]); from artes import *
def an(d): r, f, u = (float(q) for q in np.array(d) / np.linalg.norm(d)); a = -math.acos(max(-1, min(1, -u))); b = math.atan2(-r, f) if abs(math.sin(a)) > .05 else 0; return round(a, 2), round(-b if 0 else b, 2)
for nm, fn, ts in (('1', cutpose, (0, 3, 5, 6, 11)), ('2', presspose, (3.4, 6.5)), ('3', patchpose, (2.6, 5.2, 8.5)), ('4', kendopose, (3.4, 7.4, 10.8, 12.5, 22))):
    for t in ts:
        q = fn(t); print(nm, t, 'armR', an(q['armR']), 'armL', an(q['armL']), 'giro', round(q['twist'], 2), 'incl', round(q['lean'], 2), 'cab', [round(v, 2) for v in q['head']], 'pernas', [round(q[k][0], 2) for k in ('legR', 'legL')], 'z', round(q['z'], 2), 'lamina', [round(float(v), 2) for v in np.array(q['blade']) / np.linalg.norm(q['blade'])])
