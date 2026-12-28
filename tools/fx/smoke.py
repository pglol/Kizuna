"""Makes Kata's smoke: python smoke.py [preview.png]   ->  assets/kata_core/textures/fx/smoke.png

Eight puffs, a row each (five billows, three drawn-out wisps), sixteen frames of each from thrown out to torn away.
Drawn the way it is in an anime: a head of round lobes swelling out of each other, lit from up and to the left in three
flat tones inside an ink line. It goes from its shaded side: the dark is eaten away first and the lit edges are left as
thin crescents, curling round and drawn out by the air."""
import sys
from multiprocessing import Pool
from pathlib import Path
import numpy as np
from PIL import Image
from scipy.ndimage import distance_transform_edt, gaussian_filter, map_coordinates
N, CELL, F, ROWS = 384, 128, 16, 8

def noise(rng, cells):
    g = rng.standard_normal((cells + 3, cells + 3)); u = np.linspace(1, cells + 1, N)
    return map_coordinates(g, np.meshgrid(u, u, indexing='ij'), order=3)
cut = lambda v, e, w: np.clip((v - e) / w + .5, 0, 1)

def puff(row):
    rng = np.random.default_rng(400 + row); wisp = row >= 5
    yy, xx = np.mgrid[0:N, 0:N] / (N - 1) * 2 - 1
    big = [(.34 * np.sin(i * .95 + row * 2) * (.5 + .1 * i), .4 - .16 * i, .23 - .022 * i, 0.) for i in range(6)] if wisp else \
          [(a, b, q, 0.) for a, b, q in ((0, .1, .3), (-.3, .16, .22), (.3, .14, .23), (-.14, -.14, .24), (.17, -.12, .22), (.02, -.3, .15))]
    big = [(a + rng.uniform(-.06, .06), b + rng.uniform(-.05, .05), q * rng.uniform(.88, 1.12), z) for a, b, q, z in big]
    lobes = list(big)
    for a, b, q, _ in big:  # smaller ones budding off the tops and sides of the big
        for _ in range(3 if wisp else 4):
            w = rng.uniform(-np.pi * 1.05, .05); s = q * rng.uniform(.34, .58); lobes.append((a + np.cos(w) * q * .86, b + np.sin(w) * q * .86, s, rng.uniform(.0, .12)))
    born = rng.uniform(0, .5, len(lobes)); n1, n2 = noise(rng, 5), noise(rng, 11); turn = 1 if row % 2 else -1; out = []
    for f in range(F):
        t = f / (F - 1); grow = .92 + .46 * (1 - np.exp(-3.5 * t)); r = np.hypot(xx, yy)
        # The air: the whole of it wound round a little, and pulled about more the longer it's been there.
        w = turn * (.15 + 1.25 * t ** 1.3) * np.exp(-r * r * 2.2); c, s = np.cos(w), np.sin(w); X, Y = xx * c - yy * s, xx * s + yy * c
        X = X + (.015 + .11 * t) * n1; Y = Y + (.015 + .11 * t) * np.roll(n1, 97, 1) + .1 * t * n2 * .5
        h = np.full((N, N), -1.)
        for (a, b, q, z), o in zip(lobes, born):
            q = q * grow * np.clip(.7 + (t * 6 - o) * .6, .84, 1); d = ((X - a * grow) ** 2 + (Y - b * grow) ** 2) / q ** 2
            h = np.maximum(h, np.where(d < 1, z * .5 + q * np.sqrt(np.clip(1 - d, 0, 1)), -1))
        body = h > -.5; hh = gaussian_filter(np.where(body, h, 0), 1.5); gy, gx = np.gradient(hh, 2 / N); m = np.sqrt(1 + gx * gx + gy * gy)
        lit = (.5 * gx + .66 * gy + .56) / m; lit = gaussian_filter(np.where(body, lit, 0), 2.2) / np.maximum(gaussian_filter(body * 1., 2.2), 1e-3)
        low = np.clip(.5 - (yy / (.55 * grow)) * .5, 0, 1); lit = lit * .72 + low * .34  # (darker underneath as a whole: one cloud, not a bag of balls)
        inside = np.minimum(distance_transform_edt(body) / N * 2 / .16, 1)
        keep = .62 * lit + .3 * inside + .1 * n2 - .8 * np.clip((t - .16) / .84, 0, 1) ** .95
        A = np.where(body, cut(keep, -.02 if t < .16 else .05, .02), 0) if t >= .16 else body * 1.
        A = (gaussian_filter(A, 1.6) > .5) * 1.
        rim = distance_transform_edt(A > 0); line = 4.2 * (1 - .6 * t)
        tone = .5 + .25 * cut(lit, .4, .02) + .25 * cut(lit, .63, .02); tone = np.where(rim < line, .17 + .35 * t, tone)
        # (a crease of ink where a lobe folds behind another)
        fold = np.clip(gaussian_filter(np.maximum(0, np.hypot(gx, gy) - 2.6), 1) * 1.5, 0, 1) * (1 - t); tone = tone * (1 - .45 * fold)
        k = lambda z: z.reshape(CELL, N // CELL, CELL, N // CELL).mean((1, 3)); al = k(A)
        out.append(np.stack([np.where(al > 0, k(tone * A) / np.maximum(al, 1e-4), .8), al * (1 - .2 * t)], -1))
    return np.concatenate(out, 1)

if __name__ == '__main__':
    with Pool(8) as p: sheet = np.concatenate(p.map(puff, range(ROWS)), 0)
    sheet = np.clip(sheet * 255, 0, 255).astype(np.uint8)
    im = Image.fromarray(np.dstack([sheet[..., 0]] * 3 + [sheet[..., 1]]))
    to = Path(__file__).parents[2] / 'kata-core/src/main/resources/assets/kata_core/textures/fx/smoke.png'
    im.save(to, optimize=True); print(to.stat().st_size)
    if sys.argv[1:]: bg = Image.new('RGBA', im.size, (150, 185, 235, 255)); bg.alpha_composite(im); bg.convert('RGB').save(sys.argv[1])
