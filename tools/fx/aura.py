"""Makes Kata's auras: python aura.py [preview.png]   ->  kata-mod's assets/kata/textures/fx/aura.png

Drawn in pixels the size of a skin's (64 to 3.75 blocks), so it burns round a Minecraft body as if it were made of the
same stuff, but cut the way anime draws it: flat shapes, a hard edge, torn tongues breaking off. Sixteen frames across,
going round for ever. Down: each style twice, first its body, then its bright edge (each is given its colour in game):
blaze (broad ragged flame), shroud (still air, thin, close to the skin), night (tall black blades), cinder (squares), storm (spikes
and lightning)."""
import sys
from pathlib import Path
import numpy as np
from PIL import Image
from scipy.ndimage import distance_transform_edt, label
N, F = 64, 16
STYLES = ('blaze', 'shroud', 'night', 'cinder', 'storm')

def field(seed, cx, cy, soft=1.0):
    """Smooth noise that joins up with itself, cx by cy humps to the cell."""
    r = np.random.default_rng(seed); g = r.standard_normal((cy, cx)); u = np.arange(N * 2) / (N * 2)
    fx, fy = u * cx, u * cy; x0, y0 = fx.astype(int), fy.astype(int); s = lambda t: t * t * (3 - 2 * t); tx, ty = s(fx - x0), s(fy - y0)[:, None]
    G = lambda a, b: g[np.ix_(a % cy, b % cx)]
    return ((G(y0, x0) * (1 - tx) + G(y0, x0 + 1) * tx) * (1 - ty) + (G(y0 + 1, x0) * (1 - tx) + G(y0 + 1, x0 + 1) * tx) * ty) * soft

def take(f, x, y): return f[(np.round(y * 2).astype(int)) % (N * 2), (np.round(x * 2).astype(int)) % (N * 2)]
X, Y = np.meshgrid(np.arange(N) + .5, np.arange(N) + .5); Y = N - Y  # (Y: up from the ground)
CX = N / 2

def tongues(t, seed, n, spread, tall, fat, lean, sway, curl=1.0, sharp=1.5):
    """Tongues of flame along the ground, one after another: each climbs to a point, tears loose from under itself and goes."""
    r = np.random.default_rng(seed); v = np.full((N, N), -9.)
    for i in range(n):
        q = (t + i * .618) % 1; o = (i + .5) / n * 2 - 1 + r.uniform(-.08, .08); mid = 1 - .42 * abs(o) ** 1.6; h = tall * mid * r.uniform(.78, 1.15) * (.35 + .65 * min(1, q * 2.1)); foot = max(0, q - .5) ** 1.3 * 2.4 * tall * .8
        w0 = fat * r.uniform(.8, 1.25) * (1 - max(0, q - .6) / .4) ** .7; u = np.clip((Y - foot) / max(h - foot * .55, 4), 0, 1.0); a = r.uniform(0, 6.28); top = foot + max(h - foot * .55, 4)
        x0 = CX + o * spread + o * lean * (Y / 30) ** 1.25 * 10 + sway * (Y / 40) * np.sin(2 * np.pi * (t * r.integers(1, 3) - Y / 46) + a) - curl * np.sign(o) * 4 * u ** 3
        w = w0 * (1 - u) ** (1 / sharp) * (1 + .5 * np.sin(np.pi * np.clip(u * 1.3, 0, 1))); w = np.where((Y < foot) & (foot > .1), w0 * .9 * (1 - (foot - Y) / 5), w)
        v = np.maximum(v, np.where((Y > top) | (Y < foot - 5), -9, w - np.abs(X - x0)))
    return v

def draw(style, f):
    t = f / F; up = t * N  # (once round the noise in the sixteen frames)
    side = np.abs(X - CX); sg = np.sign(X - CX)
    if style == 'blaze':
        n = field(2, 9, 7); n = take(n, X, Y - up)
        v = np.maximum(tongues(t, 5, 10, 14, 47, 4.7, .28, 2.6, -.5, 1.35), tongues(t + .3, 6, 8, 16, 27, 4.4, 1.05, 2.2, -.6, 1.3)); v = np.maximum(v, 12.5 - np.hypot((X - CX) * .95, (Y - 14) * .62)) + 1.1 * n
        for i in range(6):  # pieces torn off to either side, going up and out
            q = (t + i / 6) % 1; sd = -1 if i % 2 else 1; px, py = CX + sd * (17 + 11 * q ** .7 + (i % 3)), 5 + 8 * (i % 3) + 20 * q; r = 4.6 * (1 - q) ** .6; al, ac = (X - px) * sd * .5 + (Y - py) * .87, (X - px) * .87 - sd * (Y - py) * .5
            v = np.maximum(v, r * (1 - np.clip(al / 9, -.2, 1)) ** 1.0 * (np.abs(al) < 9) * (al > -r) - np.abs(ac) * 1.3 - .6 + .8 * n)
        A = v > 0; line = 2.1
    elif style == 'shroud':
        a, b = field(11, 5, 3), field(12, 9, 4)
        x = X + 1.4 * take(a, X, Y * .5 - up); n = take(b, x, Y * .5 - up)
        wide = 6.6 + 3.2 * np.exp(-((Y - 21) / 8) ** 2) - np.maximum(0, Y - 30) * .5; e = (wide - side) / 3
        v = e + n * (.4 + .018 * Y); v = np.minimum(v, (44 - Y) / 6 + n)
        for i in range(5):  # threads of it let go off the shoulders and the head
            q = (t + i / 5) % 1; px = CX + (i - 2) * 4.6 + 2.2 * np.sin((Y + up * 1) * 2 * np.pi / N * 3 + i * 2); py = 28 + 24 * q; h = 8 * np.sin(np.pi * q)
            v = np.maximum(v, np.where(np.abs(Y - py) < h, (1.3 * (1 - np.abs(Y - py) / np.maximum(h, .1)) - np.abs(X - px) * .75), -9))
        A = v > 0; line = 1.3
    elif style == 'night':
        n = field(22, 13, 5); n = take(n, X, Y * .6 - up)
        v = np.maximum(tongues(t, 25, 13, 16, 60, 3.6, .12, 3.0, .1, 1.1), tongues(t + .4, 26, 10, 18, 33, 3.2, .85, 2.4, -.4, 1.1)); v = np.maximum(v, 11 - np.hypot((X - CX) * .85, (Y - 11) * .6)) + .9 * n
        A = v > 0; line = 1.4
    elif style == 'cinder':
        a, b = field(31, 6, 4), field(32, 11, 8); K = 4; bx, by = np.floor(X / K) * K + K / 2, np.floor((Y - (up % K)) / K) * K + K / 2 + (up % K)
        n = .7 * take(a, bx, by * .8 - up) + .45 * take(b, bx, by - up); sd = np.abs(bx - CX); r = np.random.default_rng(77); die = r.random((64, 64))[(np.floor(X / K)).astype(int), (np.floor((Y - (up % K)) / K) - np.floor(up / K)).astype(int) % 16]
        wide = 12 + 6 * np.exp(-((by - 12) / 11) ** 2) - np.maximum(0, by - 24) * .33; v = np.minimum((wide - sd) / 6, (54 - by) / 15) + n * (.3 + .012 * by)
        # (whole squares near the body; further out fewer of them, and smaller, till they're out)
        z = np.clip(1.1 + v * 2.2, 0, 2.1); A = (die < np.clip(.55 + v * 1.1, .0, 1)) & (v > -.45) & (np.maximum(np.abs(X - bx), np.abs(Y - by)) < np.maximum(.6, z)); line = 1.1
    else:
        a, b = field(41, 11, 2), field(42, 5, 5); beat = f // 2
        r = np.random.default_rng(400 + beat); ang = np.arctan2(Y - 18, X - CX); d = np.hypot((X - CX) * 1.25, (Y - 18) * .8)
        v = np.full((N, N), -9.)
        for _ in range(15):  # blades of it struck out from the body, up more than down, no two the same
            w = np.pi / 2 + r.normal(0, .85); ln = r.uniform(12, 27) * (1.05 if np.sin(w) > .5 else .7); wd = r.uniform(1.6, 3.4); ox, oy = CX + np.cos(w) * 5, 17 + np.sin(w) * 9
            al, ac = (X - ox) * np.cos(w) + (Y - oy) * np.sin(w), np.abs(-(X - ox) * np.sin(w) + (Y - oy) * np.cos(w)); v = np.maximum(v, np.where((al > 0) & (al < ln), wd * np.clip(1 - al / ln, 0, 1) ** .8 - ac, -9))
        v = np.maximum(v, 8.6 - np.hypot((X - CX) * .95, (Y - 17) * .5)); A = v > 0; line = 1.3
        for j in range(5):  # a fork of it jumping off
            px, py = CX + r.choice([-1, 1]) * r.uniform(9, 15), r.uniform(8, 36); w = r.uniform(-.6, .6) + (0 if px > CX else np.pi)
            for _ in range(7):
                w2 = w + r.uniform(-1, 1); qx, qy = px + np.cos(w2) * 4.2, py + np.sin(w2) * 4.2 + .8
                for m in np.linspace(0, 1, 9):
                    ix, iy = int(px + (qx - px) * m), int(N - (py + (qy - py) * m))
                    if 0 <= ix < N and 0 <= iy < N: A[iy, ix] = True
                px, py = qx, qy
    A = A & (Y > 0) & (X > 1) & (X < N - 1) & (Y < N - 1)
    L, k = label(A)  # (no lone specks, but cinders are)
    if style != 'cinder':
        for i, c in enumerate(np.bincount(L.ravel())[1:], 1):
            if c < 4: A[L == i] = False
    P = np.pad(A, 1, constant_values=True); dist = distance_transform_edt(P)[1:-1, 1:-1]
    # The edge: all round, thicker up the tongues; the ground side has none.
    edge = A & (dist <= line + (.6 * (Y / N) if style in ('blaze', 'storm') else 0)); body = A & ~edge
    if style == 'cinder': edge = A & (die > .5) & (v < .75); body = A & ~edge
    return body, edge

if __name__ == '__main__':
    rows = []
    for s in STYLES:
        fr = [draw(s, f) for f in range(F)]
        for k in (0, 1): rows.append(np.concatenate([q[k] for q in fr], 1))
    al = (np.concatenate(rows, 0) * 255).astype(np.uint8); im = Image.fromarray(np.dstack([np.full_like(al, 255)] * 3 + [al]))
    to = Path(__file__).parents[2] / 'kata-mod/src/main/resources/assets/kata/textures/fx/aura.png'; im.save(to, optimize=True); print(to.stat().st_size)
    if len(sys.argv) > 1:
        C = {'blaze': ((190, 170, 20), (255, 255, 150)), 'shroud': ((120, 200, 255), (235, 250, 255)), 'night': ((14, 12, 20), (225, 235, 255)), 'cinder': ((235, 80, 40), (255, 220, 130)), 'storm': ((90, 60, 220), (235, 225, 255))}
        out = []
        for i, s in enumerate(STYLES):
            line = []
            for f in range(0, F, 3):
                c = np.full((N, N, 3), (74, 78, 88), np.uint8); c[N - 3:] = (110, 110, 112)
                for k in (0, 1):
                    m = al[(i * 2 + k) * N:(i * 2 + k + 1) * N, f * N:(f + 1) * N] > 0; op = .85 if k == 0 and s != 'shroud' else .45 if k == 0 else 1
                    c[m] = (c[m] * (1 - op) + np.array(C[s][k]) * op).astype(np.uint8)
                for x, y, w, h, q in ((28, 0, 8, 12, (50, 60, 140)), (24, 12, 16, 12, (60, 160, 160)), (28, 24, 8, 8, (190, 140, 110))): c[N - y - h:N - y, x:x + w] = q
                line.append(c)
            out.append(np.concatenate(line, 1))
        p = np.concatenate(out, 0); Image.fromarray(p).resize((p.shape[1] * 3, p.shape[0] * 3), 0).save(sys.argv[1])
