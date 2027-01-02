"""Bakes the two textures of the Kido material. Everything is our own, periodic, and always the same.
kido_noise.png  256x256  R: where it tears first  G: dry brush, fibres along u  B: what flows inside  (seamless both ways)
kido_ramp.png   256x8    rows 0-3: colour by heat of each art; rows 4-7: halo, ink, light of the edge, and the negative of the impact frame
Use: python texturas.py <assets/bleachmod/textures/kido>"""
import sys, numpy as np
from PIL import Image
out = sys.argv[1]; N = 256; rng = np.random.default_rng(4010)
fx = np.fft.fftfreq(N)[None, :] * N; fy = np.fft.fftfreq(N)[:, None] * N
def field(shape):  # periodic noise with that spectrum, flat histogram 0..1
    f = np.fft.ifft2(np.fft.fft2(rng.standard_normal((N, N))) * shape).real
    r = f.ravel().argsort().argsort().reshape(N, N) / (N * N - 1.0); return r
def soft(f, s):  # periodic gauss
    return np.fft.ifft2(np.fft.fft2(f) * np.exp(-(fx**2 + fy**2) * s * s * 2 * np.pi**2 / N / N)).real
def rank(f): return f.ravel().argsort().argsort().reshape(N, N) / (N * N - 1.0)
r = np.hypot(fx, fy)
# torn paper: big islands, cells with sharp borders and a little grain, all stretched along u
pts = rng.random((46, 2)) * N; Y, X = np.mgrid[0:N, 0:N]; d = []
for p in pts:
    dx = np.abs(X - p[0]); dy = np.abs(Y - p[1]); dx = np.minimum(dx, N - dx) * .55; dy = np.minimum(dy, N - dy); d.append(np.hypot(dx, dy))
d = np.sort(np.array(d), 0); cells = rank(d[1] - d[0])
big = field(np.exp(-((np.hypot(fx * 1.6, fy) - 3.0) / 2.2)**2)); grain = field(np.exp(-((np.hypot(fx * .5, fy) - 26) / 16)**2))
tear = rank(.54 * big + .36 * cells + .07 * grain)
# brush: long fibres, some of them thick, broken here and there
hair = field(np.exp(-(fx / 2.6)**2) * np.exp(-((np.abs(fy) - 34) / 26)**2)); locks = field(np.exp(-(fx / 1.7)**2) * np.exp(-((np.abs(fy) - 9) / 6)**2)); gaps = field(np.exp(-((np.hypot(fx, fy * .35) - 6) / 4)**2))
brush = rank(.52 * hair + .34 * locks + .22 * gaps)
# flow: warped streaks, as flame seen from the side
a = field(np.exp(-((np.hypot(fx * 1.0, fy * .42) - 4) / 2.6)**2)); warp = (field(np.exp(-(r / 4)**2)) - .5) * 26
ix = (X + warp).astype(int) % N; iy = (Y + np.roll(warp, 91, 0) * .6).astype(int) % N; flow = rank(soft(a[iy, ix], 1.2) + .28 * hair)
Image.fromarray((np.dstack([tear, brush, flow]) * 255 + .5).astype(np.uint8), 'RGB').save(out + '/kido_noise.png', optimize=True)

def h(s): return np.array([int(s[i:i + 2], 16) for i in (1, 3, 5)], float)
W = 256; x = (np.arange(W) + .5) / W
def ramp(stops, w=.012):  # hard bands; inside each one the colour still moves a little towards the next
    c = np.zeros((W, 3)); c[:] = h(stops[0][1])
    for i, (at, col) in enumerate(stops[1:], 1):
        k = np.clip((x - at) / w + .5, 0, 1)[:, None]; k = k * k * (3 - 2 * k); nxt = stops[i + 1] if i + 1 < len(stops) else None; tone = np.repeat(h(col)[None], W, 0)
        if nxt: g = np.clip((x - at) / (nxt[0] - at), 0, 1)[:, None]; tone = tone + (h(nxt[1]) - tone) * g**1.6 * .38
        c = c * (1 - k) + tone * k
    return c
rows = [
    ramp([(0, '#1B2230'), (.10, '#5E6D85'), (.26, '#8494AB'), (.46, '#C9D3E2'), (.72, '#F6F9FF')]),
    ramp([(0, '#3A0610'), (.10, '#8E0A1E'), (.22, '#C4142C'), (.40, '#F0384A'), (.62, '#FF7C82'), (.76, '#FFB3B4'), (.88, '#FFF4F0')]),
    ramp([(0, '#6E5A18'), (.10, '#C99C1C'), (.22, '#F4D24A'), (.44, '#FFF0A0'), (.70, '#FFFCE4')]),
    ramp([(0, '#4A0A2C'), (.10, '#A01C62'), (.22, '#E0348C'), (.42, '#F98FBC'), (.62, '#FFD9E6'), (.84, '#FFF6F9')])]
flat = lambda cols: np.repeat(np.array([h(c) for c in cols]), W // 4, 0)
rows += [flat(['#9FB0C8', '#FF2A3C', '#ECF59A', '#FF2F9C']), flat(['#1B2230', '#3A0610', '#6E5A18', '#4A0A2C']), flat(['#FFFFFF', '#FF6A70', '#FFE46A', '#FF5AAE']), flat(['#1B2230', '#2A0008', '#3C2C00', '#3A0022'])]
Image.fromarray((np.array(rows) + .5).clip(0, 255).astype(np.uint8), 'RGB').save(out + '/kido_ramp.png', optimize=True)
