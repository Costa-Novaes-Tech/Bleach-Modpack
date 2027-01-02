import sys; sys.path.insert(0, sys.path[0]); from artes import *
def an(d): r, f, u = (float(q) for q in np.array(d) / np.linalg.norm(d)); a = -math.acos(max(-1, min(1, -u))); return round(a, 2), round(math.atan2(-r, f), 2)
def bl(d): return [round(float(v), 2) for v in np.array(d, float) / np.linalg.norm(d)]
for nm, fn, ts in (('0', lambda t: REST, (0,)), ('1', drawpose, (3.2, 5.3, 6.3, 9)), ('2', widepose, (3.5, 6, 9)), ('3', coatpose, (3, 11)), ('4', shovepose, (3.6, 6, 10)), ('4B', lambda t: shovepose(t, True), (6,))):
    for t in ts: q = fn(t); print('A', nm, t, 'R', an(q['armR']), 'L', an(q['armL']), 'giro', round(q['twist'], 2), 'incl', round(q['lean'], 2), 'pernas', [round(q[k][0], 2) for k in ('legR', 'legL')], 'z', round(q['z'], 2), 'lam', bl(q['blade']))
for nm, fn, ts in (('0', lambda t: FREST, (0,)), ('1', drawfp, (3.2, 5.1, 6.3, 9)), ('2', widefp, (3.5, 6, 9)), ('3', coatfp, (3, 11, 40)), ('4', shovefp, (3.6, 6, 10))):
    for t in ts: q = fn(t); print('F', nm, t, [round(float(v), 2) for v in q['h']], bl(q['b']), [round(float(v), 2) for v in q.get('h2', ())])
