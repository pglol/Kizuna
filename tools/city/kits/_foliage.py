# Everything with leaves on it: drawn leaf by leaf, lit from above and the left; and the sprays that stand out of a crown so it isn't boxes. (First of the kits: the others may use it.)
L64 = 64
def _shape(kind, x, y, r, a):
    """One leaf's outline, its stalk at (x, y), r long, pointing a."""
    ca, sa = np.cos(a), np.sin(a); at = lambda u, v: (x + (u * ca - v * sa) * r, y + (u * sa + v * ca) * r)
    if kind == 'maple': return [at(*q) for q in ((0, 0), (.1, -.16), (-.02, -.52), (.3, -.3), (.42, -.62), (.56, -.24), (1, 0), (.56, .24), (.42, .62), (.3, .3), (-.02, .52), (.1, .16))]
    w = dict(green=.27, deep=.2, tea=.23)[kind]; return [at(*q) for q in ((0, 0), (.22, -w * .8), (.5, -w), (.78, -w * .6), (1, 0), (.78, w * .6), (.5, w), (.22, w * .8))]
def _leaf(d, kind, x, y, r, a, c, seed):
    if kind == 'sakura': # (five petals, notched, and a warm heart)
        for i in range(5): b = a + i * 1.2566; px, py = x + np.cos(b) * r * .52, y + np.sin(b) * r * .52; q = r * .36; d.ellipse((px - q, py - q, px + q, py + q), lite(c, .22) if np.sin(b) < -.2 else c if np.sin(b) < .6 else dark(c, .1))
        d.ellipse((x - 1, y - 1, x + 1, y + 1), rgb('b8566e')); return
    if kind == 'pine': # (a tuft: needles from one point)
        for i in range(9): b = a + (i - 4) * .3; d.line((x, y, x + np.cos(b) * r, y + np.sin(b) * r), lite(c, .2) if i in (3, 5) else dark(c, .16) if i % 2 else c, 1)
        return
    p = _shape(kind, x, y, r, a); d.polygon(p, c); h = len(p) // 2; up = [p[0], *p[1:h], p[h]]; dn = [p[0], *p[h + 1:][::-1], p[h]]
    if np.cos(a) < 0: up, dn = dn, up
    d.polygon(up, lite(c, .17)); d.polygon(dn, c); d.line((*p[0], *p[h]), dark(c, .2), 1)
def leaves(name, kind, c, seed, n=150, r=(9, 14), holed=False, crown=None, extra=None):
    """A square of them, the deep ones first; `holed`: a ragged spray with nothing behind it."""
    c = rgb(c); im, d = tex(name, L64, L64, dark(c, .3) + (0,) if holed else dark(c, .52)); wrap = (0,) if holed else (-L64, 0, L64)
    for i in range(n):
        k = i / n; h = H(i, 3, seed); a = H(i, 4, seed) * 6.283; rr = r[0] + (r[1] - r[0]) * H(i, 5, seed)
        if holed: # (out from the middle, each pointing the way it grows)
            b, q = H(i, 1, seed) * 6.283, 25 * H(i, 2, seed) ** .55 * (1.05 - .25 * k) * (crown(b := H(i, 1, seed) * 6.283) if crown else 1); x, y = 32 + np.cos(b) * q, 32 + np.sin(b) * q; a = b + (H(i, 4, seed) - .5) * 1.5; x -= np.cos(a) * rr * .45; y -= np.sin(a) * rr * .45
        else: x, y = H(i, 1, seed) * L64, H(i, 2, seed) * L64
        t = dark(c, .4 - .5 * k) if k < .55 else mix(c, lite(c, .34), (k - .55) * 1.5 * h + .12 * h); cc = t if not extra or H(i, 9, seed) > extra[1] or k < .3 else rgb(extra[0])
        for ox in wrap:
            for oy in wrap:
                if -20 < x + ox < 84 and -20 < y + oy < 84: _leaf(d, 'sakura' if extra and cc == rgb(extra[0]) else kind, x + ox, y + oy, rr * (.55 if extra and cc == rgb(extra[0]) else 1), a, cc, seed)
    return im
def tufts(k, r=20, y=8, sq=1, off=(0,)): # (upright, crossed: past the corners of its block, and out of the middle of its faces, they stand out by a leaf's length)
    return [dict(el(8 - r, y - r * sq, 8 + o, 8 + r, y + r * sq, 8.02 + o, None, north=k, south=k), ry=a) for a in (-45, 45) for o in off]
def flat(k, y, r=17, deg=22.5): return dict(el(8 - r, y, 8 - r, 8 + r, y + .02, 8 + r, None, up=k, down=k), r=(deg, (8, y, 8)))
for _k, _kind, _c, _n, _r in (('green', 'green', '5aa648', 170, (10, 15)), ('deep', 'deep', '2f7a52', 170, (12, 18)), ('sakura', 'sakura', 'f7a3c4', 190, (6, 9)), ('maple', 'maple', 'e0592f', 150, (12, 17)), ('pine', 'pine', '2c6650', 260, (9, 14))):
    _s = len(_k) * 7 + 3; _t = BLOCKS['leaf_' + _k]['title']; leaves('leaf_' + _k, _kind, _c, _s, _n, _r)
    for _i in (1, 2): leaves(f'fan_{_k}_{_i}', _kind, _c, _s + _i, int(_n * .62), _r, True, lambda b, i=_i: .8 + .3 * abs(np.sin(b * (1.5 + i) + i)))
    _core = lambda: [el(0, 0, 0, 16, 16, 16, 'leaf_' + _k)]
    BLOCKS[f'leaf_{_k}_out'].update(title=_t + ', Ragged', els=_core() + tufts(f'fan_{_k}_1', 17, off=(-6, 6)), alts=[_core() + tufts(f'fan_{_k}_2', 17, y=9, off=(-4, 7)) + [flat(f'fan_{_k}_1', 14)], _core() + tufts(f'fan_{_k}_1', 16, y=6, off=(-7, 5)) + [flat(f'fan_{_k}_2', 14, 16, -22.5)]])
prop('leaf_pine_bough', 'Pine Needles, Bough', [el(0, 0, 0, 16, 16, 16, 'leaf_pine')] + tufts('fan_pine_1', 20), light=0); BLOCKS['leaf_pine_bough']['alts'] = [[el(0, 0, 0, 16, 16, 16, 'leaf_pine')] + tufts('fan_pine_2', 21, y=6)]
# ---- bushes, hedges, ferns
for _k, _kind, _c, _x in (('bush', 'green', '4f8f45', None), ('azalea', 'green', '3f7a48', ('f08fb0', .5)), ('hydrangea', 'deep', '3b7a4e', ('8f9fe0', .42)), ('hedge', 'tea', '2f6f48', None)):
    leaves('leaf_' + _k, _kind, _c, 40 + len(_k), 210, (6, 10), extra=_x); leaves('fan_' + _k, _kind, _c, 50 + len(_k), 130, (7, 11), True, extra=_x)
def _bush(k, top=11): return [el(3, 0, 3, 13, top - 3, 13, 'leaf_' + k), el(4.5, top - 3, 4.5, 11.5, top - 1, 11.5, 'leaf_' + k)] + tufts('fan_' + k, 11, y=top * .5, sq=.75) + [el(-2, -2, 8, 18, top + 2, 8.02, None, north='fan_' + k, south='fan_' + k), el(8, -2, -2, 8.02, top + 2, 18, None, east='fan_' + k, west='fan_' + k), flat('fan_' + k, top - 2, 9)]
for _n, _k in (('shrub', 'bush'), ('azalea', 'azalea'), ('hydrangea', 'hydrangea')): BLOCKS[_n]['els'] = _bush(_k)
BLOCKS['hedge']['els'] = [el(0, 0, 3.5, 16, 13.5, 12.5, 'leaf_hedge')] + [el(-1, y, z, 17, y + 15, z + .02, None, north='fan_hedge', south='fan_hedge') for y, z in ((0, 2.6), (1, 13.4))] + [dict(el(-1, 13.8, 1, 17, 13.82, 15, None, up='fan_hedge', down='fan_hedge'))]
im, d = tex('fan_fern', 64, 64, dark(rgb('4f8a4a'), .3) + (0,)) # (fronds from one root, leaflets down both sides)
for _i in range(9):
    _a = -1.571 + (_i - 4) * .33; _n = 30 - abs(_i - 4) * 1.6; _c = rgb('5c9a50') if _i % 2 else rgb('447a46'); _x, _y = 32., 63.
    for _j in range(int(_n)):
        _b = _a + (_i - 4) * .018 * _j; _x += np.cos(_b) * 1.9; _y += np.sin(_b) * 1.9; _w = 7 * np.sin(np.pi * min(1, (_j + 3) / (_n + 2)) ** .8)
        if _j % 2 == 0: [d.line((_x, _y, _x + np.cos(_b + s * 1.1) * _w, _y + np.sin(_b + s * 1.1) * _w), lite(_c, .2) if s < 0 else _c, 1) for s in (-1, 1)]
        d.point((_x, _y), dark(_c, .25))
BLOCKS['fern']['els'] = [dict(el(-1, 0, 8, 17, 13, 8.02, None, north='fan_fern', south='fan_fern'), ry=a) for a in (-45, 0, 45)] + [el(8, 0, -1, 8.02, 13, 17, None, east='fan_fern', west='fan_fern')]
_pads = [el(-3, 13, 2, 7, 16.5, 13, 'leaf_pine'), el(8, 21, 3, 19, 24.5, 14, 'leaf_pine'), el(1, 26, 2, 13, 29.5, 14, 'leaf_pine')]
def _over(e, k='fan_pine_1', g=3): a, b = e['a'], e['b']; f = lambda v: max(-16, min(32, v)); return [e, el(f(a[0] - g), b[1] + .6, f(a[2] - g), f(b[0] + g), b[1] + .62, f(b[2] + g), None, up=k, down=k), el(f(a[0] - g), a[1] - 1, (a[2] + b[2]) / 2, f(b[0] + g), f(b[1] + 3), (a[2] + b[2]) / 2 + .02, None, north=k, south=k), el((a[0] + b[0]) / 2, a[1] - 1, f(a[2] - g), (a[0] + b[0]) / 2 + .02, f(b[1] + 3), f(b[2] + g), None, east=k, west=k)]
BLOCKS['niwaki']['els'] = [e for e in BLOCKS['niwaki']['els'] if e['t'] != 'leaf_pine'] + [q for e in _pads for q in _over(e)]
# ---- trunks: long plates of bark with cracks between; the cherry's, smooth and banded across
def _bark(name, c, seed, pale=False):
    c = rgb(c); im, d = tex(name, 64, 64, c); a = im.load()
    for x in range(64):
        for y in range(64):
            s = np.sin(y * .0982 + seed) * 1.3 + (H(x // 2, y // 3, seed) - .5) * 1.1; u = (x + s) % 64; k = int(u // 8); w = u % 8; j = (y + int(H(k, 1, seed) * 64)) % 64; cut = j % int(16 + 16 * (H(k, 2, seed) > .5)) < 2; h = H(k, y // (6 if not pale else 3), 3, seed)
            q = dark(c, .42) if (w < 1.5 or cut) and not pale else lite(c, .2 + .1 * h) if w < 3 and not pale else mix(dark(c, .16), lite(c, .1), h) if w < 6.4 else dark(c, .2)
            if pale: q = mix(dark(c, .1), lite(c, .14), .5 + .5 * np.sin(u * .55)) ; b = H(y // 2, 7, seed); q = dark(c, .34) if b > .8 and H(x // 9, y // 2, seed) > .35 else lite(c, .24) if b > .72 and H(x // 7, y // 2, seed + 1) > .5 else q
            if H(x, y, seed) > .93: q = dark(q, .14)
            a[x, y] = q + (255,)
_bark('bark', '6a4538', 5); _bark('bark_pale', '8c7263', 9, True)
