# Everything with leaves on it, in one hand: solid clumps, never a flat card. Each leaf's a dab of three tones; tops are lighter and undersides darker, painted in. (First of the kits: the others may use it.)
DABS = dict( # what a leaf looks like, a character to a pixel: l lit, m its own colour, d its shaded edge
    round=('.lm.', 'lmmm', 'mmmd', '.dd.'), long=('..lm', '.lmm', 'lmmd', 'mmd.', 'dd..'), small=('lm.', 'mmd', '.d.'), blossom=('.ll.', 'lmml', 'lmmm', '.mm.'),
    star=('..l..', '.lm..', 'lmmmd', '.mmd.', '.d.d.'), needle=('l.l.', 'm.m.', 'mlm.', 'mmm.', 'dmd.', '.d..'), pointed=('.lm.', 'lmmm', 'mmmd', '.md.'))
def dabs(name, kind, c, seed, n=74, up=0., extra=None):
    """A square of leaves that meets itself on every side, the deep ones first. `up`: how far towards the sky (1) or the ground (-1) it looks; `extra`: (colour, how many of them, their shape) for flowers."""
    c = rgb(c); base = dark(c, .46 - .14 * up); im, d = tex(name, 32, 32, base); a = im.load()
    for i in range(n):
        k = i / n; x, y = int(32 * H(i, 1, seed)), int(32 * H(i, 2, seed)); bloom = extra and k > .45 and H(i, 9, seed) < extra[1]; m = rgb(extra[0]) if bloom else mix(dark(c, .3 - .1 * up), lite(c, .1 + .1 * up), min(1, k * 1.15) * (.75 + .25 * H(i, 5, seed)))
        rows = DABS[extra[2] if bloom else kind]; flip = H(i, 4, seed) > .5
        for v, r in enumerate(rows):
            for u, q in enumerate(r[::-1] if flip and kind != 'needle' else r):
                if q != '.': a[(x + u) % 32, (y + v) % 32] = (lite(m, .16 + .1 * k) if q == 'l' else m if q == 'm' else dark(m, .2)) + (255,)
def foliage(k, kind, c, seed, n=74, extra=None):
    """The three squares of one sort of leaf: its sides, its top and its underside."""
    for s, up in (('', 0), ('_up', .8), ('_dn', -1)): dabs(f'leaf_{k}{s}', kind, c, seed + int(up * 3), n, up, extra)
def lump(k, x0, y0, z0, x1, y1, z1, cull=None, hide=None, ry=None):
    """A solid piece of leaves. `hide`: the side of it that's always buried; `cull`: the side it stands out of its block by."""
    e = el(x0, y0, z0, x1, y1, z1, None, **{f: 'leaf_' + k + dict(up='_up', down='_dn').get(f, '') for f in ('north', 'south', 'east', 'west', 'up', 'down') if f != hide})
    if cull: e['cull'] = cull
    if ry: e['ry'] = ry
    return e
_BACK = dict(north='south', south='north', east='west', west='east', up='down', down='up')
def bump(k, side, u, v, w, h, o):
    """A clump standing `o` out of one side of a whole block, `w` by `h` of it from (u, v)."""
    lo, hi = {'north': ((u, v, -o), (u + w, v + h, 0)), 'south': ((u, v, 16), (u + w, v + h, 16 + o)), 'west': ((-o, v, u), (0, v + h, u + w)), 'east': ((16, v, u), (16 + o, v + h, u + w)), 'up': ((u, 16, v), (u + w, 16 + o, v + h)), 'down': ((u, -o, v), (u + w, 0, v + h))}[side]
    return lump(k, *lo, *hi, cull=side, hide=_BACK[side])
def crown(k, *bumps): return [lump(k, 0, 0, 0, 16, 16, 16, cull='own')] + [bump(k, *b) for b in bumps]
for _k, _kind, _c, _n in (('green', 'round', '6cb04f', 78), ('deep', 'long', '3c8a58', 72), ('sakura', 'blossom', 'f7a3c4', 76), ('maple', 'star', 'e0592f', 64), ('pine', 'needle', '35745a', 70)):
    _l = 'leaf_' + _k; _t = BLOCKS[_l]['title']; foliage(_k, _kind, _c, len(_k) * 7 + 3, _n); BLOCKS[_l]['tex'] = (_l + '_up', _l + '_dn', _l)
    BLOCKS[_l + '_out'].update(title=_t + ', Ragged', els=crown(_k, ('north', 1, 3, 9, 10, 2.6), ('east', 5, 5, 10, 9, 2.2), ('south', 6, 1, 9, 9, 2), ('west', 2, 6, 10, 9, 2.6), ('up', 3, 4, 10, 9, 2.2)),
        alts=[crown(_k, ('north', 5, 5, 10, 10, 2), ('east', 1, 1, 9, 9, 2.8), ('south', 1, 6, 10, 9, 2.6), ('west', 6, 2, 9, 10, 2), ('up', 1, 1, 10, 11, 2.8)), crown(_k, ('north', 0, 0, 10, 9, 3), ('east', 7, 4, 9, 11, 2), ('south', 4, 4, 11, 10, 2.4), ('west', 1, 1, 11, 9, 3), ('up', 6, 5, 9, 10, 1.8))])
prop('leaf_pine_bough', 'Pine Needles, Bough', crown('pine', ('north', 2, 0, 11, 9, 3), ('east', 4, 2, 11, 9, 2.6), ('south', 3, 1, 10, 9, 3), ('west', 1, 0, 11, 10, 2.6)), light=0)
BLOCKS['leaf_pine_bough']['alts'] = [crown('pine', ('north', 5, 3, 10, 9, 2.4), ('east', 1, 0, 10, 9, 3.2), ('south', 1, 3, 11, 9, 2.6), ('west', 5, 2, 10, 9, 3.2))]
# ---- bushes, hedges, ferns: the same dabs, smaller
foliage('bush', 'small', '5f9d4b', 41, 120); foliage('azalea', 'small', '4a8650', 46, 120, ('f08fb0', .42, 'small')); foliage('hydrangea', 'small', '44835a', 49, 120, ('8f9fe0', .5, 'round')); foliage('hedge', 'small', '3d7a54', 45, 130); foliage('fern', 'small', '5c9a50', 52, 120); foliage('ivy', 'pointed', '5a8a4c', 61, 80)
def _bush(k, t=0): return [lump(k, 2, 0, 3, 13.4, 8, 13.2), lump(k, 4, 8, 4.6, 11.6, 11, 12, hide='down'), lump(k, .4, 1, 6, 5, 6.4, 14.6), lump(k, 8.6, 1.6, 1, 15.4, 7, 7.6), lump(k, 9.6, 3, 8.4, 15, 9.4, 14.2), lump(k, 3, 4, .8, 8.4, 9.2, 6)]
for _n, _k in (('shrub', 'bush'), ('azalea', 'azalea'), ('hydrangea', 'hydrangea')): BLOCKS[_n]['els'] = _bush(_k)
BLOCKS['hedge']['els'] = [lump('hedge', 0, 0, 3.4, 16, 13, 12.6), lump('hedge', 1, 3, 2.2, 8, 11, 3.4, hide='south'), lump('hedge', 9, 1, 2.4, 15, 8, 3.4, hide='south'), lump('hedge', 2, 2, 12.6, 9, 9, 13.8, hide='north'), lump('hedge', 9, 5, 12.6, 15, 12, 13.6, hide='north'), lump('hedge', .6, 13, 4.4, 8, 14.4, 11.4, hide='down'), lump('hedge', 8.6, 13, 5, 15.6, 14, 11.8, hide='down')]
def fronds(k, long=1., tall=1.):
    """Ferns: eight blades that rise from one root, arch and dip at the tip, each a run of solid pieces."""
    out = [lump(k, 6.8, 0, 6.8, 9.2, 2.2, 9.2)]
    for ry in (None, 45):
        s = long * (1 if ry is None else .84); q = tall * (1 if ry is None else 1.3)
        for a, b, y, w, t in ((1, 3.4, 1.4, 1.1, 2.2), (3.2, 5.8, 3.2, 1.8, 1.4), (5.6, 7.8, 3.8, 1.5, 1.2), (7.6, 9.4, 2.8, .9, 1.2)):
            a, b, y = a * s, b * s, y * q; out += [lump(k, *p, ry=ry) for p in ((8 + a, y, 8 - w, 8 + b, y + t, 8 + w), (8 - b, y, 8 - w, 8 - a, y + t, 8 + w), (8 - w, y, 8 + a, 8 + w, y + t, 8 + b), (8 - w, y, 8 - b, 8 + w, y + t, 8 - a))]
    return out
BLOCKS['fern']['els'] = fronds('fern')
_pads = ((-3, 13, 2, 7, 16.5, 13), (8, 21, 3, 19, 24.5, 14), (1, 26, 2, 13, 29.5, 14))
BLOCKS['niwaki']['els'] = [e for e in BLOCKS['niwaki']['els'] if e['t'] != 'leaf_pine'] + [q for a, b, c, d_, e_, f_ in _pads for q in (lump('pine', a, b, c, d_, e_, f_), lump('pine', a + 2, e_, c + 2, d_ - 2, e_ + 1.6, f_ - 2, hide='down'), lump('pine', a - 1.4, b + .6, c + 2.6, d_ + 1.4, e_ - .8, f_ - 2.6))]
def creeper(pads, back=()): return [lump('ivy', *b, 16) for b in back] + [lump('ivy', x, y, 16 - o, x + w, y + h, 16, hide='south') for x, y, w, h, o in pads] # (ivy: leaves in thick pads, flat to the wall behind)
# ---- trunks: long plates of bark with cracks between; the cherry's, smooth and banded across
def _bark(name, c, seed, pale=False):
    c = rgb(c); im, d = tex(name, 32, 32, c); a = im.load()
    for x in range(32):
        for y in range(32):
            k = ((x + (H(y // 6, seed) > .5)) % 32) // 4; w = ((x + (H(y // 6, seed) > .5)) % 32) % 4; j = (y + int(32 * H(k, 1, seed))) % 32; h = H(k, j // 8, seed)
            q = dark(c, .36) if w == 0 or j % 16 == 0 else lite(c, .13) if w == 1 else mix(dark(c, .1), lite(c, .07), h)
            if pale: b = H(y // 2, 7, seed); q = dark(c, .3) if b > .8 and H(x // 5, y // 2, seed) > .4 else lite(c, .18) if b > .66 and H(x // 4, y // 2, seed + 1) > .5 else mix(dark(c, .06), lite(c, .1), .5 + .5 * np.sin(x * .39))
            a[x, y] = q + (255,)
_bark('bark', '6a4538', 5); _bark('bark_pale', '8c7263', 9, True)
