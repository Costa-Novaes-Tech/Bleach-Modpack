"""Makes textures/kido/flame.png, the one picture every flame of Ryujin Jakka is drawn from. It repeats both ways.
x is along the fire, y across it. R: how far the nearest vein is (long cells that fork). G: the same, twice finer. B: slow noise, for the width of a vein and how the drawing bends. A: long dry strokes."""
import sys, numpy as np
from PIL import Image
N = 512; R = np.random.default_rng(7)
x, y = np.meshgrid((np.arange(N) + .5) / N, (np.arange(N) + .5) / N)
def noise(fx, fy, octaves=2, seed=0):
    out, amp, total = np.zeros((N, N)), 1., 0.
    for o in range(octaves):
        gx, gy = fx << o, fy << o; a = np.random.default_rng(seed * 31 + o).uniform(0, 6.2832, (gy, gx)); px, py = x * gx, y * gy; ix, iy = np.floor(px).astype(int), np.floor(py).astype(int); dx, dy = px - ix, py - iy
        g = lambda i, j: np.cos(a[(iy + j) % gy, (ix + i) % gx]) * (dx - i) + np.sin(a[(iy + j) % gy, (ix + i) % gx]) * (dy - j); s = lambda t: t * t * t * (t * (t * 6 - 15) + 10)
        v = (g(0, 0) * (1 - s(dx)) + g(1, 0) * s(dx)) * (1 - s(dy)) + (g(0, 1) * (1 - s(dx)) + g(1, 1) * s(dx)) * s(dy); out += v * amp; total += amp; amp *= .5
    return out / total
def unit(a): lo, hi = np.percentile(a, (.5, 99.5)); return np.clip((a - lo) / (hi - lo), 0, 1)
def cells(cx, cy, warp, seed):
    """Distance to the border between two cells, as Voronoi has it, in cells."""
    q = np.random.default_rng(seed).uniform(.08, .92, (cy, cx, 2)); px, py = x * cx, y * cy + warp; ix, iy = np.floor(px).astype(int), np.floor(py).astype(int); fx, fy = px - ix, py - iy; best = np.full((N, N), 9.); bx = np.zeros((N, N)); by = np.zeros((N, N)); off = [(i, j) for i in range(-2, 3) for j in range(-2, 3)]; at = {}
    for i, j in off: c = q[(iy + j) % cy, (ix + i) % cx]; dx, dy = i + c[..., 0] - fx, j + c[..., 1] - fy; at[i, j] = (dx, dy); d = dx * dx + dy * dy; m = d < best; best = np.where(m, d, best); bx = np.where(m, dx, bx); by = np.where(m, dy, by)
    edge = np.full((N, N), 9.)
    for i, j in off: dx, dy = at[i, j]; rx, ry = dx - bx, dy - by; l = np.hypot(rx, ry); edge = np.where(l > 1e-4, np.minimum(edge, ((dx + bx) * rx + (dy + by) * ry) / 2 / np.maximum(l, 1e-4)), edge)
    return edge
warp = noise(5, 2, 2, 3) * 3.0 + noise(11, 3, 1, 5) * .9
r = np.clip(cells(6, 10, warp, 11) / .62, 0, 1); g = np.clip(cells(12, 22, warp * 2.1, 12) / .62, 0, 1); b = unit(noise(6, 5, 3, 21)); a = unit(noise(7, 34, 2, 33))
Image.fromarray((np.stack([r, g, b, a], -1) * 255 + .5).astype(np.uint8), 'RGBA').save(sys.argv[1], optimize=True)
if len(sys.argv) > 2: Image.fromarray((np.concatenate([np.tile(k, (1, 1)) for k in (r, g, b, a)], 1) * 255).astype(np.uint8)).save(sys.argv[2])
