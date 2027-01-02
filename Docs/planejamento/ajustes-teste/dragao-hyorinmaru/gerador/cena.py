"""The whole technique by tick: who casts, who is hit, the ground, the bite and what is left."""
import sys; sys.path.insert(0, sys.path[0])
from dragao import *
import selada as A
from selada import soft, REST, FREST, BACK
END_ = 92
FOE = [(.12, 9.0), (-.22, 14.25)]                                # both on the line of the rule
def hit_tick(y): return math.ceil((y - .3 - .7 - START) / SPEED)  # box of the head, .7 around, against a body .3 wide
HITS = [hit_tick(y) for _, y in FOE]                             # 10 and 17
def castpose(t):
    q = keys([(-.4, REST), (.8, dict(armR=(.50, .86, .03), armL=(-.66, -.62, -.42), blade=(-.10, .99, .05), edge=(0, -.1, -1), twist=.55, lean=.27, legR=(.70, .10), legL=(-.80, .10), z=-.24, head=(-.05, .10), foot=.16), 'o'), (3.2, dict(lean=.34, z=-.27, armL=(-.80, -.52, -.28))), (9.5, dict(lean=.31)), (12, dict(blade=(-.06, .97, .22), lean=.26)), (18.5, dict(REST))], t); j = .018 * math.sin(t * 5.1) * (0 < t < 9) * math.exp(-t / 5); q['lean'] += j; return dict(q, sheathed=False)
def castfp(t):
    q = keys([(-.4, FREST), (.9, dict(h=(.27, .86, -.43), b=(-.20, .97, .10), e=(0, .1, -1)), 'o'), (3, dict(h=(.29, .78, -.44))), (9.5, dict(h=(.28, .82, -.43))), (12, dict(h=(.29, .80, -.42), b=(-.22, .94, .26))), (18.5, dict(FREST))], t); k = .012 * math.sin(t * 5.3) * (0 < t < 8) * math.exp(-t / 5); q['h'] = tuple(np.array(q['h']) + (k, 0, k)); return q
# ------------------------------------------------------------------ ground
def slabs():
    out = []; i = 0
    for y in np.arange(1.1, 16.2, .50):
        w = .95 + .55 * math.sin(y * .75 + .6) ** 2 + .95 * sm((y - 12.2) / 2.8); c = .30 * math.sin(y * .75 + 2.2) - 1.15 * (1 - sm((y - 1.5) / 6))
        for x in np.arange(-w, w + .01, .62):
            i += 1; e = abs(x) / (w + .1)
            if rnd(i * 37) > .90 - .34 * e: continue                # gaps: the floor still shows
            out.append((c + x + .30 * (rnd(i * 3) - .5), y + .34 * (rnd(i * 5) - .5), .28 + .34 * rnd(i * 7) ** 1.4, .016 + .040 * rnd(i * 9) ** 2, e, i))
    return out
SLABS = slabs()
def ground(ice, t, fine=1., ink=.010):
    """Ice that runs under the dragon and only as far as it went: plates that lean on one another, thin at the border."""
    for x, y, r, h, e, i in SLABS:
        if fine < 1 and i % 2: continue
        a = t - (y - START) / SPEED - .6 - 1.3 * e
        if a < 0: continue
        g = EASE['o'](cl(a / 2.4)); gone = ph(t, 46 + 22 * (1 - e) + 6 * rnd(i * 11), 60 + 24 * (1 - e) + 6 * rnd(i * 11))
        if gone >= 1: continue
        r2 = r * (.3 + .7 * g) * (1.35 if fine < 1 else 1); h2 = h * g * (1 - .8 * gone); m = 6; V = []; tl = (rnd(i * 13) - .5) * .16, (rnd(i * 15) - .5) * .16
        for z, k in ((0, 1.12), (1, .84)):
            for j in range(m): an = 6.2832 * j / m + .8 * rnd(i * 17 + j); u = r2 * k * (.62 + .66 * rnd(i * 19 + j)); px, py = math.cos(an) * u, math.sin(an) * u * 1.45; V.append((x + px, y + py, .004 + z * max(.008, h2 + px * tl[0] + py * tl[1])))
        V.append((x, y, .006 + h2 * 1.10)); new = .85 * math.exp(-a / 1.6); ice.add(V, [(j, (j + 1) % m, m + (j + 1) % m, m + j) for j in range(m)] + [(m + j, m + (j + 1) % m, 2 * m) for j in range(m)], [.62] * m + [(-.10 if rnd(i * 29) > .45 else .14) + .30 * rnd(i * 21 + j) for j in range(m)], np.array(V) * (1.1, 1.1, 1) , torn=1.2 * gone, flash=new, fib=.0, ink=ink)
        if e > .58 and i % 5 < 3 and a > .8: # it breaks upward at the border, leaning the way he went
            sg = 1 if x > 0 else -1; g2 = EASE['o'](cl((a - .8) / 2)) * (1 - gone); ice.crystal((x + sg * .10, y, 0), nrm((sg * (.55 + .4 * rnd(i * 23)), .85, .9)), (.34 + .85 * rnd(i * 25) ** 1.6) * g2 + .001, .085 + .065 * rnd(i * 27), .8, i + 900, 4, .4, .009, torn=1.1 * gone, flash=new)
# ------------------------------------------------------------------ end: the stream opens into points (ch. 132) and they branch
def crown():
    out = []; C = np.array((0, 15.05, 0.))
    for i in range(34):
        a = 6.2832 * (i * .381966) ; f = math.cos(a); s = math.sin(a); k = .5 + .5 * f; rad = .75 + 1.05 * rnd(i * 3); p = C + (s * rad, f * rad * .9 + .1, -.05); lean = .62 + .75 * rnd(i * 5); L = (1.5 + 2.3 * rnd(i * 7) ** 1.3) * (1 + .85 * k ** 1.5); out.append((p, nrm((s * lean, f * lean + .30, 1.0)), L, .23 + .19 * rnd(i * 9) + .10 * k, .9 * rnd(i * 11), 44 + 17 * rnd(i * 13), i))
    return out
CROWN = crown()
def burst(ice, t, fine=1., keep=1.):
    if t < BREAK: return
    for p, d, L, w, dl, end, i in CROWN:
        if fine < 1 and i % 3 == 2: continue
        a = t - BREAK - dl
        if a < 0: continue
        g = min(1, a / 1.5); g = (1 - (1 - g) ** 3) * (1 + .12 * math.sin(math.pi * cl((a - 1) / 2.5))); fl = .95 * math.exp(-a / 1.7); cut = .34 + .28 * rnd(i * 15); br = [(j, .30 + .22 * j + .1 * rnd(i * 17 + j), 6.28 * rnd(i * 19 + j)) for j in range(2 if L > 2.4 else 1 if i % 2 else 0)]; pulse = .35 * math.exp(-((t - end + 1.2) / .7) ** 2)
        x = nrm(np.cross(d, (.2, .1, 1))); y = np.cross(d, x)
        if t < end:
            ice.crystal(p, d, L * g, w, .70, i + 300, 6, .32, .016, halo=.10, power=.40, flash=max(fl, pulse))
            for j, h, an in br: b = nrm(d * .75 + (x * math.cos(an) + y * math.sin(an)) * .8); ice.crystal(p + d * L * g * h, b, L * (.40 - .07 * j) * EASE['o'](cl((a - .9 - .4 * j) / 1.8)) + .001, w * .48, .86, i * 7 + j + 400, 5, .36, .011, flash=max(fl, pulse))
        else: # it cracks where it is thin: the top falls in pieces, the foot goes last
            b = t - end; gone = ph(b, 5 + 6 * rnd(i * 21), 17 + 8 * rnd(i * 21))
            if gone < 1: ice.crystal(p, d, L, w * (1 - .25 * gone), .70, i + 300, 6, .32, .014, cut, torn=1.2 * gone)
            for j in range(5):
                if keep < 1 and j > 1: break
                life = 11 + 7 * rnd(i * 23 + j)
                if b > life: continue
                q = p + d * L * (cut + (1 - cut) * (j + .5) / 5); v = np.array(((rnd(i * 25 + j) - .5) * .06, .02 + (rnd(i * 27 + j) - .5) * .05, .01)) + d * .012; z = q + v * b - (0, 0, .017 * b * b); lie = z[2] < .05; z[2] = max(.05, z[2]); r = Quaternion(Vector(nrm((rnd(i + j) - .5, rnd(i * 2 + j) - .5, .2))), .13 * min(b, 9)) @ Vector(d); gg = 1 - sm(ph(b, life - 5, life)); ice.shard(z, (r[0], r[1], r[2] * (.15 if lie else 1)), L * (1 - cut) * .34 * (.5 + .5 * gg), w * .72 * gg + .001, .85, i * 9 + j + 600, .6, 0, .5, torn=.5 * (1 - gg), fib=0)
def bite(ice, t, x, y, T0, seed, view, fine=1.):
    """Where the head passes through someone: ice grabs him (Izuru, ch. 132) and pieces of the dragon stay."""
    a = t - T0 - .2
    if a < 0: return
    out = 1 - ph(t, T0 + 40, T0 + 58)
    for i in range(9 if fine >= 1 else 5):
        an = 6.2832 * i / 9 + rnd(seed + i); z = .55 + .75 * rnd(seed * 3 + i); s = 1 if i % 2 else -1; p = np.array((x + s * (.18 + .16 * rnd(seed * 5 + i)), y + .16 * math.sin(an) - .05, z)); d = nrm((s * (.7 + .5 * rnd(seed * 7 + i)), .15 + .5 * math.sin(an), .45 * (rnd(seed * 9 + i) - .25))); g = EASE['o'](cl((a - .25 * rnd(i)) / 1.5)); e = T0 + 40 + 16 * rnd(seed * 11 + i)
        if t < e: ice.crystal(p, d, (.30 + .34 * rnd(seed * 13 + i)) * g + .001, .075, .85, seed + i + 700, 5, .36, .011, flash=.9 * math.exp(-a / 2))
        elif t < e + 10: b = t - e; ice.shard(p + d * .2 - (0, 0, min(p[2] - .05, .017 * b * b)), d, .26 * (1 - b / 14), .06 * (1 - b / 10.5), .85, seed + i, torn=b / 22)
    for i in range(22 if fine >= 1 else 8): # chips thrown forward
        life = 7 + 7 * rnd(seed * 15 + i)
        if a > life: continue
        v = np.array(((rnd(seed * 17 + i) - .5) * .34, .04 + .20 * rnd(seed * 19 + i), .02 + .20 * rnd(seed * 21 + i))); g = (1 - math.exp(-a * .25)) / .25; p = np.array((x, y, 1.15)) + v * g - (0, 0, .013 * a * a); p[2] = max(.05, p[2]); ice.shard(p, nrm(v + (0, 0, -.02 * a)), .13 + .20 * rnd(seed * 23 + i), .035 * (1 - (a / life) ** 3) + .001, .95, seed + i, ink=.008, flash=.8 * math.exp(-a / 2), fib=0)
def spark(ice, p, r, A):
    """Small cross of light on the ice (ep. 104)."""
    p = np.array(p, float); A = A * float(np.clip((np.linalg.norm(p - ice.cam) - 2.5) / 5, 0, 1)); v = nrm(p - ice.cam); x = nrm(np.cross(v, (0, 0, 1))); y = np.cross(x, v); V = [p - v * .15]; al = [A]
    for i in range(8): an = math.pi * i / 4; q = r if i % 2 == 0 else r * .12; V.append(p - v * .15 + (x * math.cos(an) + y * math.sin(an)) * q); al.append(0.)
    ice.light(V, [(0, i + 1, (i + 1) % 8 + 1) for i in range(8)], SNOW, np.array(al))
def fog(fx, t, night, fine=1., reduced=False):
    """Cold air that stays low on the way it went."""
    L = .55 if night else 1.
    for i in range(30):
        if (fine < 1 or reduced) and i % 2: continue
        y = 1.2 + 14.2 * (i + .5) / 30; a = t - (y - START) / SPEED - 1.5; life = 44 + 26 * rnd(i * 3) + (10 if y > 12 else 0)
        if not 0 < a < life: continue
        f = a / life; soft(fx, ((rnd(i * 5) - .5) * 2.8 + (rnd(i * 7) - .5) * .8 * f, y + .5 * f, .20 + .16 * rnd(i * 9)), (.60 + .75 * rnd(i * 11)) * (.6 + .8 * f ** .5), hx('E9F6FC') * L, .34 * min(1, a / 5) * (1 - f ** 1.6), i, .42)
    if t > BREAK:
        for i in range(16 if not reduced else 7): a = t - BREAK - 1.2 * rnd(i); life = 26 + 24 * rnd(i * 13); f = a / life; an = 6.28 * rnd(i * 15); r = (.6 + 1.5 * rnd(i * 17)) * (1 - math.exp(-max(0, a) * .28)); 0 < f < 1 and soft(fx, (math.cos(an) * r, 14.9 + math.sin(an) * r * .8, .25 + .45 * rnd(i * 19) * (1 - f)), (.45 + .6 * f ** .5), hx('EFF9FD') * L, .40 * min(1, a / 2) * (1 - f ** 1.5), i + 50, .55)
def chain(fx, K, t):
    """The chain of the Shikai, with its crescent, that leaves the pommel (ch. 132). Ours is only the sway."""
    o = np.array(K @ Vector((0, 0, -3.9 * PX))); u = sm(ph(t, 0, 3)) * (1 - sm(ph(t, 12, 20))); n = 26; s = np.linspace(0, 1, n); back = np.array((-.10 - .25 * u, -1.0 - .3 * u, .10 + .50 * u)); P = o + back * (s * 1.15)[:, None] + np.column_stack([.10 * np.sin(s * 6 + t * .5) * s, 0 * s, -.95 * s ** 2 * (1 - .55 * u) + .05 * np.sin(s * 9 - t * .7) * s]); P[:, 2] = np.maximum(P[:, 2], .06)
    for i in range(n - 1): q = P[i:i + 2]; side = nrm(np.cross(P[i + 1] - P[i], (0, 0, 1) if i % 2 else (1, .2, 0))); fx.strip(q, .020, side, hx('3B4250') if i % 2 else hx('8E9BAE'), lit=fx.lit)
    e = P[-1]; d = nrm(P[-1] - P[-3]); w = nrm(np.cross(d, (0, 0, 1))); a = np.linspace(-2.2, 2.2, 13); fx.strip(e + d * .17 + (np.outer(np.cos(a), -d) + np.outer(np.sin(a), w)) * .16, .030 * np.cos(a / 2.35), np.outer(np.cos(a), -d) + np.outer(np.sin(a), w), hx('D6DEE8'), lit=fx.lit)
# ------------------------------------------------------------------ stage
VIEWS = {'lado': ((17.5, 5.4, 3.4), (0, 7.3, 1.85), 33), 'tras': ((3.6, -5.4, 3.0), (-.4, 6.0, 1.0), 58), 'longe': ((23.4, 2.0, 3.0), (0, 8.0, 1.2), 40)}
class Cena:
    def __init__(s, night=False, snow=False, plain=False):
        BACK[0] = True; reset(); world(night, snow); s.night, s.snow, s.plain = night, snow, plain; s.P = shinigami('a'); s.E = [hollow('e0'), hollow('e1')]; [coat(E, ['head', 'body', 'armR', 'armL', 'legR', 'legL']) for E in s.E]; s.O = ice_objects(plain); s.fo = fxobject(); s.cam = camera(); s.vm = A.Stage.viewmodel; s.lamps = []
        for i in range(6): L = bpy.data.lights.new(f'dr{i}', 'POINT'); L.color = tuple(lin(GLOW)); L.shadow_soft_size = .8; L.use_shadow = False; o = bpy.data.objects.new(f'dr{i}', L); bpy.context.collection.objects.link(o); s.lamps.append(o)
    def draw(s, t, view, path, w=640, h=400, spp=10, eye=None, at=None, fov=None, reduced=False, far=False, den=True, mask=None):
        q0, f0 = castpose(t), castfp(t)
        for i, (E, (x, y)) in enumerate(zip(s.E, FOE)):
            a = t - HITS[i]; k = (a > 0) * math.exp(-max(0, a) / 5); c = sm(cl(a / 3)) * (1 - sm(ph(a, 48, 62))); b = t - BREAK if i else -1; k2 = (b > 0) * math.exp(-max(0, b) / 4) * .5; pose(E, dict(at=(x, y + .0), yaw=math.pi, fall=-.34 * k - .10 * c - .2 * k2, side=.10 * k, armR=mix((.1, .75, -.5), (.42, .30, -.62), c), armL=mix((-.1, .75, -.5), (-.55, .12, -.62), c), head=(0, -.25 * c), legR=(-.18 * c, .05), legL=(.16 * c, .05))); rime(E, dict(body=.62 * c, armR=.50 * c, armL=.66 * c, legR=.46 * c, legL=.40 * c, head=.22 * c))
        if view == 'fp': e = Vector((0, 0, 1.62)); look(s.cam, e, e + Vector((0, 1, 0)), 70.); s.vm(s, f0)
        else:
            pose(s.P, q0)
            if view == 'alvo': show(s.E[1], False); [setattr(o, 'hide_render', True) for o in s.E[1]['coat'].values()]; look(s.cam, (FOE[1][0], FOE[1][1] - .1, 1.62), (0, 0, 1.35), 70)
            else: a_, b_, c_ = VIEWS.get(view, VIEWS['lado']); look(s.cam, eye or a_, at or b_, fov or c_)
        e = np.array(s.cam.matrix_world.translation); fine = .5 if far else 1.; ice = Ice(e); ice.eyes = []; ice.near = 1.2 if view == 'alvo' else 0.; ice.plain = (t if s.plain else None); ice.halo_ = 0. if s.night else 1.; ice.white_ = .42 if view == 'alvo' else 1.; fp = view == 'fp'; hits = [z for z in HITS]; g = 1. if s.night else .55
        W_ = (190. if s.night else 60.) * float(os.environ.get('LUZ', 1)); [setattr(o.data, 'energy', 0.) for o in s.lamps]
        if 0 <= t < BREAK:
            q_ = Pose(t); gl_ = max(glow(t, 0)[0], 0.)
            for i, o in enumerate(s.lamps):
                b = .2 + i * 1.75
                if b < q_.L: c = q_.at(b)[0] * BIG; o.location = (c[0], c[1], c[2] + .15); o.data.energy = W_ * (1.25 if i == 0 else .75) * min(1, t / 2 + .3) * (1 + 1.3 * gl_)
        elif t >= BREAK: o = s.lamps[0]; o.location = (0, 14.6, 1.7); o.data.energy = W_ * 7.5 * math.exp(-(t - BREAK) / 4.5) + W_ * .9 * (1 - ph(t, 40, 70)); o = s.lamps[1]; o.location = (0, 9, 1.0); o.data.energy = W_ * 1.6 * math.exp(-(t - BREAK) / 9)
        if t >= 0:
            ground(ice, t, fine)
            if t < BREAK:
                q = Pose(t, e if view == 'fp' else None); ice.k_ = BIG; body(ice, q, fine); nr = ice.near; ice.near = min(nr, .6) if t < 15.6 else nr; head(ice, q, hits, fine, g + .2, short=float(np.clip((np.linalg.norm(head_at(t) - e) - 1.2) / 6.5, .28, 1)) if fp else 1.); ice.near = nr; [filament(ice, q, z, .6 if reduced else 1) for z in (-1, 1) if fine >= 1]; ice.k_ = 1.; ice.eyes[:] = [([p * BIG for p in ring], c_, a_) for ring, c_, a_ in ice.eyes]; ys = START + head_s(t); gl = max(glow(t, 0)[0], .0)
                for b, r, A_ in ((.1, 2.6, .34), (1.7, 2.6, .30), (3.4, 2.4, .26), (5.2, 2.1, .20), (7., 1.7, .14)):
                    if b < q.L: c, *_ = q.at(b); c = c * BIG; ice.stain((c[0], c[1]), r, r * 1.35, GLOW, (A_ + .30 * gl * (b < 3)) * g * min(1, t / 1.5 + .4))
                M = Matrix.Scale(BIG, 4) @ headframe(q); ms = nrm(np.array(M @ Vector((0, -.25, -.12))) - e); c = np.array(M @ Vector((0, -.12, -.16))); x = nrm(np.cross(ms, (0, 0, 1))); y = np.cross(x, ms); ice.light([c] + [c + (x * math.cos(z) + y * math.sin(z)) * .62 for z in np.linspace(0, 6.2832, 13)[:-1]], [(0, i + 1, (i + 1) % 12 + 1) for i in range(12)], PALE, np.array([.45 + .5 * gl] + [0] * 12))
            else:
                ice.k_ = BIG; shatter(ice, t, .45 if reduced or far else 1.); ice.k_ = 1.; a = t - BREAK; ice.stain((0, 14.7), 4.6, 4.3, GLOW, .62 * g * math.exp(-a / 5)); burst(ice, t, fine, .5 if reduced else 1.)
                if not reduced: [spark(ice, BIG * PIECES[(i * 23) % len(PIECES)][0] + np.array(PIECES[(i * 23) % len(PIECES)][2]) * .2, .42 + .3 * rnd(i), .9 * math.exp(-((a - 1.6 - 5 * rnd(i * 3)) / 1.1) ** 2)) for i in range(12)]
            for i, (x, y) in enumerate(FOE):
                if not (view == 'alvo' and i == 1): bite(ice, t, x, y, HITS[i], 31 + i * 40, view, fine)
                a = t - HITS[i] - .2
                if 0 <= a < 3: spark(ice, (x, y - .3, 1.25), .85 * (1 - a / 3.4), .75 * (1 - a / 3))
        fx = FX(e, .62 if s.night else 1., 0); [fx.add(r, [tuple(range(len(r)))], c * (1. if a or not s.night else .7), 1., 0., None, 1.) for r, c, a in ice.eyes if np.linalg.norm(np.array(r[0]) - e) > ice.near]
        if not fp: chain(fx, s.P['katana'].matrix_world, t)
        if t >= 0: fog(fx, t, s.night, fine, reduced)
        ice.build(s.O, t, .80 + .25 * (max(glow(t, 0)[0] / .74, 0.) if WHITE < t < BREAK else math.exp(-(t - BREAK) / 1.6) if t >= BREAK else 0.) if s.night else 1.); fx.build(s.fo); s.faces, s.total = ice.faces, ice.total + len(fx.F); render(path, w, h, spp, den)
        if mask: # only what shines, hidden by what stands before it: food for the glow of the pack
            S = bpy.context.scene; keep = set(s.O.values()); H = [o for o in S.objects if o.type == 'MESH' and o not in keep and not o.hide_render]; [setattr(o, 'is_holdout', True) for o in H]; S.render.film_transparent = True; S.render.image_settings.file_format = 'PNG'; S.render.image_settings.color_mode = 'RGBA'; hid = s.fo.hide_render; s.fo.hide_render = True; s.O['ink'].hide_render = True; render(mask, w // 2, h // 2, max(4, spp // 2), den); s.fo.hide_render = hid; s.O['ink'].hide_render = False; [setattr(o, 'is_holdout', False) for o in H]; S.render.film_transparent = False; S.render.image_settings.color_mode = 'RGB'
        return s
