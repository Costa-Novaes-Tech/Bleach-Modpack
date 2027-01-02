"""Painted skull of the pressure, our own drawing: brightness, presence and holes on U (-1..1) by V (0 chin .. 1 crown)."""
import numpy as np, math
def st(d, a, b): k = np.clip((d - a) / (b - a), 0, 1); return k * k * (3 - 2 * k)
def ell(U, V, x, y, a, b, r=0.): return np.hypot(((U - x) * math.cos(r) + (V - y) * math.sin(r)) / a, (-(U - x) * math.sin(r) + (V - y) * math.cos(r)) / b)
_g = np.linspace(-.3, 1.3, 1601)
def lerp1(v, X, Y): t = np.interp(_g, X, Y, -.3, -.3); w = np.hanning(75); return np.interp(v, _g, np.convolve(t, w / w.sum(), 'same'))
def skullmap(U, V):
    a = np.abs(U)
    # outline: half width at each height: narrow chin, hinge of the jaw, hollow, cheekbone, temple, dome
    hw = lerp1(V, [-.03, .0, .03, .10, .20, .285, .34, .40, .455, .50, .56, .66, .76, .85, .92, .97, 1.0, 1.02], [0, .24, .38, .49, .58, .60, .63, .78, .86, .80, .70, .75, .76, .70, .56, .38, .18, 0]); hw = hw + .012 * np.sin(V * 60) * (V < .5)
    M = 1 - st(a - hw, -.035, .03)
    B = .80 - .30 * (a / np.maximum(hw, .05)) ** 4
    B = B - .26 * np.exp(-((a - .60) / .10) ** 2) * np.exp(-((V - .33) / .075) ** 2)              # hollow under the cheek
    B = B - .34 * np.exp(-((a - .82) / .13) ** 2) * np.exp(-((V - .60) / .085) ** 2)              # temple
    B = B + .22 * np.exp(-((V - .605 - .15 * (a - .25)) / .024) ** 2) * (a < .72) * (a > .05)     # brow
    B = B - .22 * np.exp(-((V - .655 - .15 * (a - .25)) / .020) ** 2) * (a < .55)                 # shadow over it
    B = B + .16 * np.exp(-((V - .415 - .06 * a) / .022) ** 2) * (a > .30) * (a < .82)             # cheekbone
    B = B - .30 * np.exp(-(a / .035) ** 2) * np.exp(-((V - .62) / .05) ** 2)                      # frown
    eye = ell(a, V, .375, .515, .275, .104, .22); eye2 = ell(a, V, .37, .485, .235, .082, .05); e = np.minimum(eye, eye2)
    nz = (V - .325) / .135; nose = (nz > 0) & (nz < 1) & (a < .165 * np.clip(1 - nz, 0, 1) ** .62 + .010) & ~((a < .020 + .02 * (nz < .10)) & (nz < .34))
    tw = .130; k = np.floor(U / tw + .5); q = np.abs(U / tw + .5 - np.floor(U / tw + .5) - .5) * 2; line = .188 + .010 * np.sin(k * 2.7) + .022 * U ** 2; op = .024 * np.clip(1 - (a / .56) ** 2, 0, 1) + .006
    tz = (a < .555) & (V > .070 + .05 * U ** 2 + .008 * np.sin(k * 5)) & (V < .300 - .02 * U ** 2 + .010 * np.sin(k * 3.1)); d = np.abs(V - line); mouth = tz & (d < op * (.75 + .5 * q ** 2) + .012 * q ** 4); len_ = np.where(V > line, .115, .115); f = np.clip((d - op) / len_, 0, 1); bar = tz & (q > .74 + .16 * (1 - f)); B = np.where(tz, .99 - .36 * f ** 2 - .28 * q ** 3, B); B = np.where(bar, .10, B); B = np.where(mouth, .0, B); gum = np.exp(-((V - .308 + .02 * U ** 2) / .012) ** 2) * (a < .56); B = B - .30 * gum
    B = np.where(e < 1.3, B * (.04 + .96 * st(e, .90, 1.16)), B); B = np.where(nose, .02, B)
    for x0, y0, dx, dy, s in ((.18, .99, .10, -.20, 3), (-.52, .88, .16, -.12, 5)): # cracks of the dome
        t = np.clip(((V - y0) / dy), 0, 1); px = x0 + dx * t + .030 * np.sin(t * 17 + s); B = np.where((np.abs(U - px) < .010 * (1.2 - t)) & (V < y0) & (V > y0 + dy), .10, B)
    dot = np.exp(-((a - .335) / .040) ** 2 - ((V - .497) / .017) ** 2); return np.clip(B, 0, 1), M, (e < 1.0) | nose | mouth, dot
if __name__ == '__main__':
    from PIL import Image
    H = 460; W = 460; u = np.linspace(-1.15, 1.15, W); v = np.linspace(1.12, -.08, H); U, V = np.meshgrid(u, v); B, M, s, dot = skullmap(U, V)
    def n2(x, y, seed): 
        i, j = np.floor(x), np.floor(y); f, g = x - i, y - j; f, g = f * f * (3 - 2 * f), g * g * (3 - 2 * g); h = lambda a, b: ((np.sin(a * 127.1 + b * 311.7 + seed * 17.3) * 43758.5453) % 1 + 1) % 1
        return (h(i, j) * (1 - f) + h(i + 1, j) * f) * (1 - g) + (h(i, j + 1) * (1 - f) + h(i + 1, j + 1) * f) * g
    L = U * (1 + .25 * (V - .5)); S = n2(L * 24, V * 3, 3); S2 = n2(L * 60, V * 5, 8); B2 = np.where(s, B, np.clip(B * (.42 + .86 * S) + .30 * (S2 - .55), 0, 1)); hx = lambda h: np.array([int(h[i:i + 2], 16) for i in (0, 2, 4)]) / 255.
    stp = [(0, hx('1C1004')), (.16, hx('5C3606')), (.42, hx('C08A1C')), (.66, hx('F2CE48')), (1.01, hx('FFFBE0'))]; C = np.zeros((H, W, 3))
    for (a, p), (b, q) in zip(stp, stp[1:]): m = (B2 >= a) & (B2 < b); f = ((B2 - a) / (b - a))[..., None]; C = np.where(m[..., None], p * (1 - f) + q * f, C)
    C = C + dot[..., None] * (hx('FFE03A') - C) * .9; bg = np.array([.55, .68, .88]); I = C * M[..., None] + bg * (1 - M[..., None]); Image.fromarray((np.clip(I, 0, 1) * 255).astype('uint8')).save('../cav.png')
