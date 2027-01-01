"""The Proving Forest (試しの森), the school's seventh practice wood: a hundred and twenty-eight across, shut in by a wall, a fence and eight numbered gates.
A yard at the first gate, with the first-aid hut and the reception tent; behind it old cedars, a gorge right across with a river at the bottom, and in the middle the watch tower, where a
wooden tag has to be hung before sundown. South of that: a drowned clearing, a great ring of roots, and the stump of the mother tree, twenty across. She came down in a typhoon and lies
where she fell, hollow, from the stump to the far side of the gorge.
Three layers: the ground (y 1 to 14), the boughs (19 to 22), the crowns (37 to 42); trail tape says which is which: pink, yellow, blue. North is the street's side; the river's at 1, the gate's sill at 1, the tower's at 14."""
import math
import numpy as np
from plan import Plan, SIDES, STEP, kind
from kit import H

X1, Z0, Z1 = 127, -6, 121
SKIN = 'forestarena_' # (our own blocks, for short)
def own(n): return SKIN + n

# ---- the lie of the land
def noise(x, z, s, seed):
    """Smooth, 0 to 1."""
    i, j = math.floor(x / s), math.floor(z / s); u, v = x / s - i, z / s - j; u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    return (H(i, j, seed) * (1 - u) + H(i + 1, j, seed) * u) * (1 - v) + (H(i, j + 1, seed) * (1 - u) + H(i + 1, j + 1, seed) * u) * v
def ease(t): t = min(1, max(0, t)); return t * t * (3 - 2 * t)
_mid = np.interp(np.arange(-8, 136), (-8, 0, 20, 42, 62, 80, 96, 112, 127, 135), (31, 31, 36, 40, 37, 38, 43, 41, 36, 36)); _mid = np.convolve(np.pad(_mid, 6, 'edge'), np.ones(13) / 13, 'valid')
def mid(x): return _mid[x + 8]                                  # the river's line
def half(x): return 4.5 + 5.8 * math.exp(-((x - 96) / 8.5) ** 2) # half the gorge's floor: it widens to the flat stones
# where it's level: middle, how far, how far it takes to ease off, height
FLATS = ((64, 62, 9.5, 17, 14), (24, 84, 12, 18, 10), (98, 94, 13.5, 20, 10), (62, 98, 16, 21, 10), (112, 60, 4, 10, 11), (47, 66, 3, 7, 10.5), (44, 50, 3, 7, 10.5))
# paths: x, z, height. (Down into the gorge along its north wall, over on two logs, up along the south one)
TRAILS = dict(main=((64, 14, 1), (65, 20, 3.6), (69, 26, 7.4), (66, 29, 7), (60, 31, 4.6), (55, 34, 2), (54, 38, 2), (55, 43, 2), (61, 43.6, 5), (68, 46.5, 9), (67, 50.5, 12.4), (64, 54, 14)),
    back=((64, 68, 14), (63, 74, 13), (62, 81, 10.5), (60, 86, 10)), west=((60, 86, 10), (50, 87, 10), (42, 86, 10), (35, 84, 10)), east=((60, 86, 10), (74, 88, 10), (86, 94, 10)),
    south=((98, 104, 10), (98, 108, 8.6), (98, 117, 1), (98, 121, 1)), out=((108, 92, 10), (113, 84, 9.4), (114, 76, 7.4), (123, 74, 1), (127, 74, 1)))
LAND = None # (the ground, once it's laid)
STREAM = ((57, 91), (51, 85), (48, 76), (46, 66), (44, 56), (44, 46.5)) # out of the drowned clearing and over the edge
def wall_top(x, z):
    """How high the wall round it stands: the fence is on top of it."""
    if z <= 2: return 1 if 34 <= x <= 95 else 3
    return 3 if z < 9 else 4 if z < 15 else 5 if z < 21 else 6
def near(line, x, z):
    """How far off a line, and the height there."""
    best = (1e9, 0)
    for a, b in zip(line, line[1:]):
        dx, dz = b[0] - a[0], b[1] - a[1]; t = min(1, max(0, ((x - a[0]) * dx + (z - a[1]) * dz) / (dx * dx + dz * dz))); d = math.hypot(x - a[0] - dx * t, z - a[1] - dz * t)
        if d < best[0]: best = (d, a[2] + (b[2] - a[2]) * t if len(a) > 2 else 0)
    return best
def pool(x, z): return math.hypot((x - 62) / 14, (z - 99) / 9.5) + .16 * (noise(x, z, 4, 71) - .5) # (under 1: water)
class Land:
    """The height of the ground, what it's made of, and where there's water, column by column."""
    def __init__(s):
        s.h, s.top, s.wet, s.trail = {}, {}, {}, {}
        for x in range(2, 126):
            for z in range(2, 120): s.one(x, z)
        for (x, z), y in list(s.wet.items()): # (banks to every pool)
            for dx in (-1, 0, 1):
                for dz in (-1, 0, 1):
                    n = (x + dx, z + dz)
                    if n in s.h and n not in s.wet and s.h[n] < y + 1: s.h[n] = y + 1; s.top[n] = 'rock'
    def one(s, x, z):
        g = z - mid(x); d = abs(g) - half(x); edge = min(x - 2, 125 - x, 119 - z); trail, th = min((near(l, x, z) for l in TRAILS.values()), key=lambda q: q[0]); s.trail[(x, z)] = trail
        if g < 0: # (north: the yard, then up to the lip)
            side = ease((abs(x - 64.5) - 25) / 8); start = 17 - 13 * side; lip = mid(x) - half(x) - 4
            h = 1 + 2 * side + (6.6 - 1.4 * side + 2 * noise(x, z, 13, 1)) * ease((z - start) / max(6, lip - start)) + .8 * side * noise(x, z, 6, 2)
        else: h = 10.6 + 1.8 * (noise(x, z, 14, 3) - .4) + .9 * (noise(x, z, 6, 4) - .5)
        for cx, cz, r, far, y in FLATS:
            q = math.hypot(x - cx, z - cz)
            if q < far: k = 1 - ease((q - r) / (far - r)); h += (y - h) * k
        w = wall_top(x, z); h += (w - h) * (1 - ease((edge - 1) / 9)) if g > 0 or edge < 10 else 0
        top = 'moss' if noise(x, z, 7, 5) + .3 * noise(x, z, 3, 6) > .74 else 'litter'
        if d < 5:
            if d <= 0: h, top = 2, 'gravel'
            else: # (the cliff: rock in shelves, three at a time)
                step = 2 + 2.7 * d + 3.4 * (noise(x, z, 6, 7) - .5); step = 3 * math.floor((step - (x // 9) % 3) / 3) + (x // 9) % 3
                if step < h - .6 or d < 1: h, top = max(3, min(round(h), step)), 'rockmoss' if noise(x, z, 4, 8) > .42 else 'rock'
                elif d < 3.4: h, top = round(h), 'rockmoss'
        if trail < 5 and not (d <= 0 and trail > 1.7): # (paths: cut level across, and eased into what's beside them)
            if trail <= 1.7: h, top = th, 'trod' if d > 0 else 'gravel'
            elif d > 4: h += (th - h) * (1 - ease((trail - 1.7) / 3.3))
        if z <= 17 and 38 <= x <= 91: top = 'trod' if noise(x, z, 5, 9) < .72 else 'gravel'
        if d <= 0: # (the river: one channel, but between the flat stones, where it's many)
            bowl = math.hypot(x - 96, (z - 43) * 1.05)
            if bowl < 10.5:
                a = sorted((math.hypot(x - i * 5 - 4 * H(i, j, 31), z - j * 5 - 4 * H(i, j, 32)), i, j) for i in range(x // 5 - 2, x // 5 + 3) for j in range(z // 5 - 2, z // 5 + 3)); top = 'worn'
                if a[1][0] - a[0][0] < .85 and trail > 1.7: s.wet[(x, z)] = 1
            elif abs(z - mid(x) - 1.7 * math.sin(x * .21)) < 1.9: s.wet[(x, z)] = 1
        if g > 0 and abs(x - 44) < 4 and z < 49: # (under the fall: sheer, and a pool)
            if z < 45: h, top = 2, 'gravel'; z > 41 and abs(x - 44) < 2.5 and s.wet.__setitem__((x, z), 1)
            else: h, top = 10, 'rockmoss'
        q, _ = near(STREAM, x, z)
        if pool(x, z) < 1 or q < 1.1 and z > 45: s.wet[(x, z)] = 9
        elif pool(x, z) < 1.22 or q < 2.4 and d > 1 and z > 45: h = max(h, 10); h = min(h, 10.5) if trail > 1.7 or pool(x, z) < 1.22 else h; top = 'moss'
        s.h[(x, z)] = h if top not in ('rock', 'rockmoss') else round(h); s.top[(x, z)] = top
    def at(s, x, z): return s.h.get((x, z), 1)
    def feet(s, x, z):
        """The block your feet are in, stood there."""
        n = round(s.at(x, z) * 4); return n // 4 + (1 if n % 4 == 3 else 0)
KIT = dict(moss='moss', litter='litter', trod='trod', worn='worn', rockmoss='rockmoss')
def lay(p, L):
    """The ground, two or three thick and no more: under that there's nothing anyone will see."""
    low = lambda c: L.wet[c] if c in L.wet else round(L.h[c] * 4) // 4 if c in L.h else 1
    for (x, z), h in L.h.items():
        top = L.top[(x, z)]; n = own(top) if top in KIT else top; under = 'rock' if top in ('rock', 'rockmoss', 'worn', 'gravel') or -1 < abs(z - mid(x)) - half(x) < 6.5 else own('earth')
        lo = max(0, min(low((x + a, z + b)) for a, b in STEP.values()) - 2)
        if (x, z) in L.wet: y = L.wet[(x, z)]; p.set(x, y, z, 'water'); p.box(x, max(0, min(lo, y - 1)), z, x, y - 1, z, 'gravel' if y == 1 else own('earth')); continue
        q = round(h * 4); full, rest = divmod(q, 4)
        for y in range(lo, full - (0 if rest else 1)): p.set(x, y, z, under)
        p.set(x, full if rest else full - 1, z, f'{n}_l{rest}' if rest else n)
def fence(p, L):
    """The wall, the path along the outside of it, and three of mesh with wire over."""
    for x in range(0, X1 + 1):
        for z in range(3, Z1 + 1):
            if x < 2 or x > 125 or z > 119: p.set(x, 0, z, 'gravel' if x in (0, X1) or z == Z1 else 'drain_grate', 'north')
    ring = [(x, 2, 'north') for x in range(2, 126)] + [(x, 119, 'south') for x in range(2, 126)] + [(2, z, 'west') for z in range(3, 119)] + [(125, z, 'east') for z in range(3, 119)]
    for i, (x, z, f) in enumerate(ring):
        w = wall_top(x, z)
        p.box(x, 0, z, x, w - 1, z, 'concrete' if w > 1 else 'concrete_dark'); w > 1 and p.set(x, w - 1, z, 'garden_wall')
        corner = x in (2, 125) and z in (2, 119); a = x if f in ('north', 'south') else z
        for k in range(3): p.set(x, w + k, z, own('mesh_corner' if corner else 'mesh_post' if a % 4 == 0 else 'mesh_ivy' if k == 0 and noise(x, z, 5, 12) > .55 else 'mesh'), {(2, 2): 'north', (125, 2): 'east', (125, 119): 'south', (2, 119): 'west'}[(x, z)] if corner else f)
        p.set(x, w + 3, z, own('barb'), f)
    for x, f in ((3, 'east'), (124, 'west')): # (the river's way in and out: a grille in the wall)
        c = round(mid(x)); X = 2 if x == 3 else 125
        for z in range(c - 2, c + 3):
            for y in (1, 2, 3): p.set(X, y, z, own('grille') if abs(z - c) < 2 and y < 3 else 'concrete_dark', f)

# ---- the trees. x, z, thick (half), top, where its boughs leave it, its crown's floor
OLD = dict(N1=(12, 14, 3.0, 43, 19, 37), N2=(36, 16, 3.2, 47, 19, 38), N3=(51, 24, 3.0, 43, 19, 37), N4=(78, 25, 3.4, 51, 20, 40), N5=(94, 14, 3.0, 46, 20, 39), N6=(112, 24, 3.6, 49, 21, 40),
    B1=(8, 54, 3.0, 45, 19, 38), B2=(52, 53, 2.8, 37, 20, 0), B3=(80, 53, 3.2, 51, 20, 40), B4=(112, 60, 3.6, 52, 22, 41), B5=(94, 68, 3.0, 47, 21, 40),
    S1=(38, 68, 3.2, 49, 20, 39), S3=(40, 100, 3.6, 51, 20, 39), S4=(12, 106, 3.0, 45, 19, 38), R1=(87, 83, 3.0, 48, 20, 40), R2=(109, 83, 3.0, 50, 21, 41), R3=(109, 105, 3.0, 48, 20, 40), R4=(87, 105, 3.0, 46, 20, 39))
HOLLOW = ('N6', 'S3') # (a door at the foot, a way up inside)
TIPS = {}             # (tree, tree or what it's called, 'bough' or 'crown') -> where the bough ends (feet)
WAYS = []             # what's walked on up there: nothing grows over it
def girth(T, y, L):
    x, z, r, top, *_ = T; g = L.at(x, z); t = min(1, max(0, (y - g) / (top - g))); return r * (1 - .55 * t ** 1.3) + r * .8 * math.exp(-max(0, y - g) / 1.7)
def inside(T, dx, dz, y, L, by=0):
    a = math.atan2(dz, dx); s = T[0] * 7 + T[1]; return math.hypot(dx, dz) < girth(T, y, L) * (1 + .09 * math.sin(5 * a + s) + .06 * math.sin(9 * a + 2 * s)) + .25 + by
def limb(p, pts, w0, w1, thick=2, walk=True, moss=.7, seed=0, n='bark'):
    """A bough or a root along these points, flat on top, narrowing from w0 to w1 (half its width)."""
    tops = {}; long = sum(math.dist(a, b) for a, b in zip(pts, pts[1:])); done = 0
    for a, b in zip(pts, pts[1:]):
        l = math.dist(a, b); k = max(1, int(l * 2.5))
        for i in range(k + 1):
            t = i / k; c = [a[j] + (b[j] - a[j]) * t for j in range(3)]; w = w0 + (w1 - w0) * (done + l * t) / long; R = int(w + 1)
            for dx in range(-R, R + 1):
                for dz in range(-R, R + 1):
                    x, z = round(c[0]) + dx, round(c[2]) + dz; q = math.hypot(x - c[0], z - c[2])
                    if q <= w + .2: k2 = (x, z); y = round(c[1]); o = tops.get(k2); tops[k2] = (y, min(q / max(w, .5), o[1] if o else 9)) if not o or y >= o[0] else (o[0], min(o[1], q / max(w, .5)))
        done += l
    for (x, z), (y, q) in tops.items():
        deep = thick if q < .62 else max(1, thick - 1); deep = max(deep, 2 if any(tops.get((x + a, z + b), (y,))[0] < y for a, b in STEP.values()) else 1)
        for k in range(deep):
            if y - k >= 0 and p.at.get((x, y - k, z), ('leaf_',))[0].startswith(('leaf_', own('spray'), own('cap'))): p.set(x, y - k, z, n if y - deep - LAND.at(x, z) > .8 or y - LAND.at(x, z) > 7 else own('bark_moss' if H(x, y, z, 77) > .86 else 'bark'))
        if moss and H(x, z, seed, 5) < moss and (x, y + 1, z) not in p.at: p.set(x, y + 1, z, own(f'cap_{1 + int(3 * H(x, z, 6) ** 2.2)}'), SIDES[int(4 * H(x, z, 7))])
        if walk: WAYS.append((x, y, z))
    return tops
def pad(p, x, y, z, r, seed, flat=False):
    """A cedar's leaves lie in shelves, a ragged round one at the end of every bough: deep green under, lighter where the sun gets."""
    R = int(r + 1)
    for dx in range(-R, R + 1):
        for dz in range(-R, R + 1):
            X, Z = x + dx, z + dz; q = math.hypot(dx, dz) + 1.5 * (noise(X, Z, 3, seed) - .5) + .7 * H(X, Z, seed)
            if q > r or not (0 <= X <= X1 and Z0 <= Z <= Z1): continue
            up = y + (0 if flat else int(1.9 * (1 - (q / r) ** 2) + .8 * H(X, Z, seed + 1))); dn = y - (1 if q < r - 1.6 and H(X, Z, seed + 2) > .72 else 0)
            for Y in range(dn, up + 1):
                if (X, Y, Z) in p.at: continue
                p.set(X, Y, Z, ('leaf_deep' if Y == up and H(X, Y, Z, 4) > .25 else 'leaf_pine') + ('_out' if q > r - 1.1 and H(X, Z, seed + 3) > .55 else ''), SIDES[int(4 * H(X, Y, Z, 3))])
            if q > r - 2.4 and H(X, Z, seed + 5) > .82 and (X, dn - 1, Z) not in p.at: p.set(X, dn - 1, Z, own('spray'), SIDES[int(2 * H(X, Z, 9))])
def old(p, L, name):
    """One of the great cedars: a fluted trunk, hollow where nobody can look, on roots that lift off the ground; crowns in shelves."""
    T = OLD[name]; x, z, r, top, bl, cl = T; g = int(L.at(x, z)); s = x * 31 + z; foot = int(min(L.at(x + a, z + b) for a in range(-6, 7) for b in range(-6, 7) if math.hypot(a, b) < 6.5 and (x + a, z + b) in L.h)) - 1 # (it may stand on a slope)
    lay_ = {y: {(dx, dz) for dx in range(-8, 9) for dz in range(-8, 9) if inside(T, dx, dz, y, L)} for y in range(max(0, foot), top + 1)}
    for y, cells in lay_.items():
        for dx, dz in cells:
            if all((dx + a, dz + b) in cells for a, b in STEP.values()) and (dx, dz) in lay_.get(y + 1, ()) and (dx, dz) in lay_.get(y - 1, cells): continue
            a = math.atan2(dz, dx); m = noise(a * 3 + 9, y, 4, s) + .35 * (dz < 0) - (y - g) * .035 # (moss keeps to the north side, and low)
            p.set(x + dx, y, z + dz, own('bark_moss') if m > .72 else own('bark'))
    # roots: they leave high, go out over the ground and in at the far end; under the big ones there's room to run
    for i in range(7):
        a = i * .9 + s % 7 * .4 + .3 * H(s, i); far = r + 4.5 + 4 * H(s, i, 1); up = (4.6 if i % 2 else 2.4) + 1.2 * H(s, i, 2); pts = []
        for k in range(8):
            t = k / 7; q = r * .7 + (far - r * .7) * t; b = a + .5 * t * (H(s, i, 3) - .5) * 2; X, Z = x + math.cos(b) * q, z + math.sin(b) * q; pts.append((X, L.at(round(X), round(Z)) - 1 + up * (1 - t ** 1.7) * (1 if t < .9 else .2), Z))
        if all((L.trail.get((round(q[0]), round(q[2])), 9) > 2.6 or q[1] > L.at(round(q[0]), round(q[2])) + 3) and (round(q[0]), round(q[2])) not in L.wet for q in pts) and all(3 < q[0] < 124 and 3 < q[2] < 118 for q in pts): limb(p, pts, 1.5, .6, 2, False, .5, s + i)
    # shelves of leaves, turning as they go up, each on its own limb
    n = 9 + s % 3; lowest = bl + 9
    for i in range(n):
        t = i / (n - 1); a = i * 2.4 + s; y = round(lowest + (top - lowest - 1) * t); q = girth(T, y, L) + (6.2 - 3.6 * t) + 1.5 * H(s, i, 7); X, Z = x + math.cos(a) * q, z + math.sin(a) * q
        limb(p, [(x + math.cos(a), y - 2, z + math.sin(a)), (X, y, Z)], .5, .5, 1, False, 0, s, 'bark'); pad(p, round(X), y, round(Z), 5.4 - 1.7 * t + .8 * H(s, i, 8), s + i)
    pad(p, x, top, z, 3.6, s + 50); p.set(x, top + 1, z, 'leaf_deep')
    # the collar the boughs leave from: a way right round the trunk
    if cl:
        for y, w in ((bl, 2.0), (bl - 1, 1.1), (cl, 2.6)):
            for dx in range(-8, 9):
                for dz in range(-8, 9):
                    if inside(T, dx, dz, y, L, w) and (dx, dz) not in lay_[y]: p.set(x + dx, y, z + dz, 'bark'); y != bl - 1 and WAYS.append((x + dx, y, z + dz)); y == bl and H(x + dx, z + dz, 5) < .55 and p.set(x + dx, y + 1, z + dz, own(f'cap_{1 + int(3 * H(dx, dz, 6) ** 2.2)}'), SIDES[int(4 * H(dx, dz, 7))])
def bough(p, L, a, b, long, level='bough', to=None, width=(1.7, 1.1), rise=0):
    """A bough as wide as a path, from one tree toward another (or toward a spot): where it ends is kept in TIPS."""
    T = OLD[a]; x, z = T[:2]; y = T[4] if level == 'bough' else T[5]; X, Z = to or OLD[b][:2]; q = math.hypot(X - x, Z - z); u, v = (X - x) / q, (Z - z) / q; r = girth(T, y, L); s = x + z
    pts = [(x + u * (r - 1 + t * (long + 1)) - v * .7 * math.sin(t * 3 + s), y + rise * t, z + v * (r - 1 + t * (long + 1)) + u * .7 * math.sin(t * 3 + s)) for t in (0, .33, .66, 1)]
    limb(p, pts, *width, 2, True, .65, s); e = pts[-1]; TIPS[(a, b, level)] = (round(e[0]), round(e[1]) + 1, round(e[2]))
    for i, k in enumerate((.55, .95)): # (leaves to one side, then the other, never on the path)
        c = 1 if (i + s) % 2 else -1; w = 4.2 if level == 'bough' else 3.6; X, Z = x + u * (r + long * k) - v * c * (w + .6), z + v * (r + long * k) + u * c * (w + .6); limb(p, [(x + u * (r + long * k * .8), y, z + v * (r + long * k * .8)), (X, y + 1, Z)], .5, .5, 1, False, 0, s); pad(p, round(X), y + (1 if level == 'bough' else 0), round(Z), w - .9, s + i + 70)
def pair(p, L, a, b, level='bough', gap=5):
    """Two trees whose boughs all but meet: `gap` from one end to the other (4 of it air)."""
    A, B = OLD[a], OLD[b]; y = 4 if level == 'bough' else 5; q = math.dist(A[:2], B[:2]); r = q - girth(A, A[y], L) - girth(B, B[y], L) - gap; bough(p, L, a, b, r / 2, level); bough(p, L, b, a, r / 2, level)
def young(p, L, x, z, h, seed):
    """A planted cedar: a straight stem, bare below, a narrow crown."""
    g = L.feet(x, z); p.box(x, g - 1, z, x, g + h, z, 'bark'); n = int(h * .55)
    for i in range(n + 1):
        y = g + h - n + i; r = 2.7 * (1 - i / (n + 1)) ** .75 + (.35 if i % 2 else -.25)
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                q = math.hypot(dx, dz) + .5 * H(x + dx, y, z + dz, seed)
                if 0 < q <= r + .25 and (q > r - 1.3 or i % 3 == 0) and (x + dx, y, z + dz) not in p.at: p.set(x + dx, y, z + dz, 'leaf_pine' if H(dx, y, dz, seed) > .35 else 'leaf_deep')
    p.set(x, g + h + 1, z, 'leaf_deep')

# ---- the mother tree: her stump, and the length of her lying over the gorge
STUMP = (24, 84, 10.4, 15) # middle, half across, the block its rings are on
def girth_down(z): t = (71 - z) / 55; return 23 + 2.4 * t + .5 * math.sin(z * .12), 14 - 2.7 * t, 4.4 - .75 * t # (its heart there, x and y, and how thick)
def log_floor(z): x, y, r = girth_down(z); return round(y - r + 1.7)
def mother(p, L):
    x, z, r, Y = STUMP; lean = lambda a: 1 + .035 * math.sin(6 * a) + .03 * math.sin(11 * a + 2)
    for dx in range(-14, 15):
        for dz in range(-14, 15):
            q = math.hypot(dx, dz) / lean(math.atan2(dz, dx)); a = math.atan2(dz, dx)
            for y in range(9, Y + 1):
                out = r + 2.2 * math.exp(-(y - 9) / 1.6)
                if y == Y and q < r - .9: # (the rings)
                    t = math.degrees(math.atan2(dx, -dz)) % 180; k, f = divmod(t, 90); j = min(range(5), key=lambda i: abs((0, 26.6, 45, 63.4, 90)[i] - f)); k = (int(k) + j // 4) % 4; p.set(x + dx, y, z + dz, own(f'r{j % 4}'), SIDES[k])
                elif q < r - 1.7: p.set(x + dx, y, z + dz, own('trod') if y == 9 else None)
                elif q < out: p.set(x + dx, y, z + dz, own('bark_moss') if noise(a * 4 + 9, y, 3, 21) + (dz < 0) * .3 > .72 else own('bark'))
            if r - .9 <= q < r: # (the edge stands up in splinters where she broke, to the north; elsewhere it's worn to nothing much)
                h = max(0, int(4.4 * math.cos(a + math.pi / 2 - .25) + 1.6 * H(dx // 2, dz // 2, 22) - .6))
                for k in range(h): p.set(x + dx, Y + 1 + k, z + dz, own('heart') if k else own('bark'))
                h == 0 and H(dx, dz, 23) > .5 and p.set(x + dx, Y + 1, z + dz, own('cap_1'))
    for i, (dx, dz, l) in enumerate(((1, 0, 8), (0, 1, 6), (-1, 0, 5), (0, -1, 7))): # (splits, out from the heart)
        for k in range(2, l): p.set(x + dx * k + (k > 5) * dz, Y + 1, z + dz * k + (k > 5) * dx, own('split'), 'east' if dx else 'north')
    limb(p, [(x + 12.5, 9, z + 9), (x + 12.4, 10.6, z + 3), (x + 11.2, 13, z - 3), (x + 8, 15, z - 7.4)], 1.7, 1.2, 4, True, .5, 5) # (a root to walk up to the top by)
    for a, h in ((.9, 3), (1.9, 4), (2.8, 3), (3.5, 5), (4.2, 3)): limb(p, [(x + math.cos(a) * 9.6, 9 + h, z + math.sin(a) * 9.6), (x + math.cos(a + .1) * 13, 9 + h * .6, z + math.sin(a + .1) * 13), (x + math.cos(a + .25) * 17, 9, z + math.sin(a + .25) * 17)], 1.5, .6, 3, False, .5, int(a * 9))
    # the length of her: hollow, open at both ends, holed where she's over the river
    for k in range(16, 73):
        cx, cy, r = girth_down(k); fl = log_floor(k)
        for i in range(-6, 7):
            for j in range(-6, 7):
                X, y = round(cx) + i, round(cy) + j; a = math.atan2(y - cy, X - cx); q = math.hypot(X - cx, y - cy) * (1 + .04 * math.sin(7 * a + k * .1)); torn = k + 3.4 * H(i, j, 24)
                if q > r + .35 or torn > 73 or k < 16 + 3.5 * H(i, j, 25): continue
                if q > r - .85: p.set(X, y, k, own('bark_moss') if y - cy > r * (.45 + .5 * H(X // 2, k // 3, 26)) else own('bark'))
                elif y <= fl: p.set(X, y, k, own('heart') if y < fl or H(X, k, 27) < .8 else own('moss'))
                else: p.set(X, y, k, None)
        for i in range(-3, 4): # (moss and seedlings along her back)
            X = round(cx) + i; y = max((yy for yy in range(8, 22) if p.at.get((X, yy, k), ('',))[0].startswith(own('bark'))), default=None)
            if y and H(X, k, 28) < .6 and (X, y + 1, k) not in p.at: p.set(X, y + 1, k, own(f'cap_{1 + int(3 * H(X, k, 6) ** 1.6)}'), SIDES[int(4 * H(X, k, 7))])
            if y and abs(i) < 3: WAYS.append((X, y, k))
    for z0, z1, side in ((32, 35, 1), (40, 42, 1), (37, 39, -1), (52, 54, 1)): # (windows)
        for k in range(z0, z1 + 1):
            cx, cy, r = girth_down(k)
            for y in range(log_floor(k) + 1, log_floor(k) + 4 - (k in (z0, z1))):
                for i in range(1, 7): (X := round(cx) + side * i, abs(X - cx) > r - 1.6 and p.set(X, y, k, None))
    for k in (36, 37): # (and a hole in the floor of it, boarded over once)
        for i in (-1, 0, 1): X = round(girth_down(k)[0]) + i; [p.set(X, y, k, None) for y in range(6, log_floor(k) + 1)]; p.set(X, log_floor(k), k, 'play_loose', 'east')

def ring_of_roots(p, L):
    """Four old cedars round a clearing, and between them their roots, thick as a man's tall, up over your head and down: run round on top of them, or under."""
    x, z = 98, 94
    for i, (a, b) in enumerate((('R2', 'R1'), ('R1', 'R4'), ('R4', 'R3'), ('R3', 'R2'))):
        A, B = OLD[a], OLD[b]; t0 = math.atan2(A[1] - z, A[0] - x); t1 = math.atan2(B[1] - z, B[0] - x); t1 = t1 - 2 * math.pi if t1 > t0 else t1; pts = []
        for k in range(25):
            t = k / 24; q = 13.6 - 1.2 * math.sin(math.pi * t) + .5 * math.sin(t * 9 + i); y = 9.6 + abs(4.4 * math.cos(math.pi * 1.5 * t)) ** 1 + .9 * math.sin(t * 7 + i); w = t0 + (t1 - t0) * t; pts.append((x + math.cos(w) * q, max(10, y), z + math.sin(w) * q))
        limb(p, pts, 1.6, 1.5, 3, True, .7, 40 + i)
        for u, h in ((.2, 6), (.52, 4), (.8, 6)): # (thinner ones off it, outward)
            c = pts[int(24 * u)]; w = math.atan2(c[2] - z, c[0] - x) + .5 * (i % 2 - .5); X, Z = c[0] + math.cos(w) * h, c[2] + math.sin(w) * h
            if (round(X), round(Z)) in L.h and L.trail.get((round(X), round(Z)), 9) > 2.5: limb(p, [(c[0], c[1] - 1, c[2]), ((c[0] + X) / 2, c[1] * .4 + 6.6, (c[2] + Z) / 2), (X, L.at(round(X), round(Z)) - 1, Z)], 1, .6, 2, False, .5, i)

# ---- hung between
def bridge(p, axis, at, a, b, ya, yb, sag=1.6, loose=()):
    """Boards three wide on ropes from a to b along x or z, the middle of it at `at`; its ends' surfaces at ya and yb."""
    for k in range(a, b + 1):
        t = (k - a + .5) / (b - a + 1); q = round((ya + (yb - ya) * t - sag * 4 * t * (1 - t)) * 4); full, rest = divmod(q, 4); y = full if rest else full - 1; i = rest or 4
        if k > a and abs(y - was) == 1: [p.set(*((at + s, min(y, was), k - (y < was)) if axis == 'z' else (k - (y < was), min(y, was), at + s)), 'line_rope', axis) for s in (-1, 0, 1)] # (the ropes it's laid on, where it steps)
        was = y
        for s in (-1, 0, 1):
            c = (at + s, y, k) if axis == 'z' else (k, y, at + s); n = own(f'span_{i}') if s == 0 else own(f'span_side_{i}'); p.set(*c, 'play_loose' if s == 0 and k in loose else n, ({-1: 'north', 1: 'south', 0: 'north'} if axis == 'z' else {-1: 'east', 1: 'west', 0: 'east'})[s]); WAYS.append(c)
def line(p, x, z, top, long, n='line_vine'):
    for y in range(top - long + 1, top + 1): p.set(x, y, z, n, 'y')

# ---- the watch tower. Its floors (the block you stand on): 13, 17, 21, 25, then steps up through the frame to 40
F0, FB, FC, FD, FT = 13, 17, 21, 25, 40
def tower(p, L):
    X0, X1_, Z0_, Z1_ = 59, 69, 57, 67; cx, cz = 64, 62
    p.box(X0 - 3, 14, Z0_ - 3, X1_ + 3, FT + 12, Z1_ + 3, None)
    p.box(X0 - 2, F0, Z0_ - 2, X1_ + 2, F0, Z1_ + 2, 'flagstone'); p.box(X0 - 2, F0 - 1, Z0_ - 2, X1_ + 2, F0 - 1, Z1_ + 2, 'ishigaki'); p.box(X0, F0, Z0_, X1_, F0, Z1_, 'deck')
    # ground floor: a stone foot, charred boards over, a pair of lattice doors to north and south
    for x in range(X0, X1_ + 1):
        for z in range(Z0_, Z1_ + 1):
            f = 'north' if z == Z0_ else 'south' if z == Z1_ else 'west' if x == X0 else 'east' if x == X1_ else None
            if not f: continue
            a = x - X0 if f in ('north', 'south') else z - Z0_; p.set(x, 14, z, 'ishigaki'); [p.set(x, y, z, 'timber_wall' if a in (0, 3, 7, 10) else 'wood_charred', f) for y in (15, 16)]
    for z, f in ((Z0_, 'north'), (Z1_, 'south')):
        p.box(63, 14, z, 65, 16, z, None); p.door(63, 14, z, 'slide_wood', f); p.door(65, 14, z, 'slide_wood', f, 'right'); p.box(64, 14, z, 64, 15, z, 'timber'); p.row(63, 16, z, ['timber_beam'] * 3)
        for a in (60, 67): p.win(a, 15, a + 1, 16, z, f, 'room', 'brown')
    for x, f in ((X0, 'west'), (X1_, 'east')): p.win(61, 15, 62, 16, x, f, 'room', 'brown')
    # the floor over it runs out two all round: a veranda, on posts; the boughs come in at its edge
    p.box(X0 - 2, FB, Z0_ - 2, X1_ + 2, FB, Z1_ + 2, 'deck')
    for x in (57, 61, 67, 71):
        for z in (55, 69): p.box(x, 14, z, x, 16, z, 'pillar')
    for x in (57, 71):
        for z in (60, 64): p.box(x, 14, z, x, 16, z, 'pillar')
    def storey(r, y, n, top):
        """Walls of plaster and post, 2r+1 across, on the floor at y; `top`: the floor over."""
        for i in range(-r, r + 1):
            for k in range(1, top - y):
                m = n if k > 1 else ''
                for x, z, f in ((cx + i, cz - r, 'north'), (cx + i, cz + r, 'south'), (cx - r, cz + i, 'west'), (cx + r, cz + i, 'east')):
                    post = abs(i) == r or abs(i) == 1 and r == 4 and False; b = 'plaster_white'; p.set(x, y + k, z, ('dado_' if k == 1 else 'cross_' if k == top - y - 1 and post else 'beam_' if k == top - y - 1 else 'post_' if post else '') + b, f)
        p.box(cx - r, top, cz - r, cx + r, top, cz + r, 'deck')
    storey(4, FB, '', FC); storey(3, FC, '', FD)
    for x, f in ((60, 'west'), (68, 'east')): # (out to the veranda, where the bridge and the boughs come in)
        p.box(x, 18, 61, x, 20, 63, None); p.door(x, 18, 61, 'slide_wood', f); p.door(x, 18, 63, 'slide_wood', f, 'right'); p.box(x, 18, 62, x, 19, 62, 'timber'); [p.set(x, 20, z, 'timber_beam', f) for z in (61, 62, 63)]
    for z, f in ((58, 'north'), (66, 'south')):
        for a in (61, 66): p.win(a, 19, a + 1, 20, z, f, 'room', 'brown')
    for z, f in ((59, 'north'), (65, 'south')): p.win(63, 23, 64, 24, z, f, 'room', 'brown')
    for x, f in ((61, 'west'), (67, 'east')): p.win(61, 23, 62, 24, x, f, 'sky', 'brown')
    for i in range(59, 70): [p.set(x, FC, z, 'wood_charred') for x, z in ((i, 57), (i, 67), (59, i - 2), (69, i - 2))] # (boards under the eaves)
    p.skirt(60, 68, 58, 66, FC, 'grey', wide=3); p.skirt(61, 67, 59, 65, FD, 'grey', wide=2)
    # steps between the floors, each boxed in on its wall side
    def steps(x, z, y, way, n, holes):
        dx, dz = STEP[way]
        for i in range(n): p.set(x + dx * i, y + i, z + dz * i, own('step'), way); i and p.box(x + dx * i, y, z + dz * i, x + dx * i, y + i - 1, z + dz * i, 'wood_charred')
        for c in holes: p.set(*c, None)
    steps(61, 65, 14, 'north', 4, [(61, FB, z) for z in (63, 64, 65)]); steps(66, 60, 18, 'south', 4, [(66, FC, z) for z in (60, 61, 62)])
    steps(62, 63, 22, 'north', 4, [(62, FD, z) for z in (61, 62, 63)])
    # over the roofs: four posts, tied and braced, and steps going up inside them round an open well
    for x in (61, 67):
        for z in (59, 65): p.box(x, FD + 1, z, x, FT + 3, z, 'pillar')
    for y in (29, 33, 37):
        for i in range(1, 6): p.set(61 + i, y, 59, 'tie'); p.set(61 + i, y, 65, 'tie', 'south'); p.set(61, y, 59 + i, 'tie', 'west'); p.set(67, y, 59 + i, 'tie', 'east')
    c, y, way = [62, 60], FD, 'east'
    for i in range(5): # (each three up, then a landing)
        dx, dz = STEP[way]
        for k in range(3): c[0] += dx; c[1] += dz; y += 1; p.set(c[0], y, c[1], own('step'), way); p.set(c[0], y - 1, c[1], 'timber_beam', way) # (a bearer under each)
        c[0] += dx; c[1] += dz; p.set(c[0], y, c[1], 'deck'); LANDINGS.append((c[0], y + 1, c[1]))
        out = {(66, 60): ((67, 60, 'east'), (66, 59, 'north')), (66, 64): ((67, 64, 'east'), (66, 65, 'south')), (62, 64): ((61, 64, 'west'), (62, 65, 'south')), (62, 60): ((61, 60, 'west'), (62, 59, 'north'))}[tuple(c)]
        for x, z, f in out: i < 4 and p.set(x, y + 1, z, 'rail_wood', f); i < 4 and p.at.get((x, y, z)) is None and p.set(x, y, z, 'tie', f)
        way = SIDES[(SIDES.index(way) + 1) % 4]
    # the lookout: a deck nine across with a rail, a bell under the roof and its rope down the well
    p.box(60, FT, 58, 68, FT, 66, 'deck'); [p.set(x, FT, 60, None) for x in (64, 65)]; p.set(66, FT, 60, 'deck'); p.set(65, FT, 60, own('step'), 'east'); [p.set(x, FT, 60, None) for x in (62, 63, 64)]
    for x in (62, 63, 64, 65): p.set(x, FT + 1, 61, 'rail_wood', 'south')
    for x in (62, 63, 64): p.set(x, FT + 1, 59, 'rail_wood')
    for i in range(60, 69):
        for x, z, f in ((i, 58, 'north'), (i, 66, 'south'), (60, 58 + i - 60, 'west'), (68, 58 + i - 60, 'east')): p.set(x, FT + 1, z, 'rail_wood', f)
    for x, z, f in ((60, 58, 'north'), (68, 58, 'north'), (60, 66, 'south'), (68, 66, 'south')): p.box(x, FT + 1, z, x, FT + 1, z, 'timber')
    for x in range(61, 68): p.set(x, FT + 4, 59, 'wood_charred'); p.set(x, FT + 4, 65, 'wood_charred')
    for z in range(59, 66): p.set(61, FT + 4, z, 'wood_charred'); p.set(67, FT + 4, z, 'wood_charred'); p.set(64, FT + 4, z, 'wood_charred')
    p.skirt(63, 65, 61, 63, FT + 4, 'grey', wide=4); p.box(62, FT + 5, 60, 66, FT + 5, 64, 'wood_charred'); p.skirt(64, 64, 62, 62, FT + 6, 'grey', wide=2); p.set(64, FT + 6, 62, 'wood_charred'); p.set(64, FT + 7, 62, 'ridge_grey'); p.set(64, FT + 8, 62, 'finial')
    p.set(64, FT, 62, None); p.set(64, FT + 3, 62, own('bell')); line(p, 64, 62, FT + 2, 15, 'line_rope')
LANDINGS = []
def lit(p, x, y, z, n='lantern_hung', f='north'):
    """A lamp, if there's nothing there but air or moss."""
    if p.at.get((x, y, z), ('leaf_',))[0].startswith(('leaf_', own('cap'), own('spray'))): p.set(x, y, z, own(n), f); return True
def lights(p, L):
    """Everything with a roof over it that somebody walks under."""
    for x, z in ((58, 56), (64, 55), (70, 56), (58, 62), (70, 62), (58, 68), (64, 69), (70, 68)): lit(p, x, FB - 1, z)
    for x in (62, 66):
        for z in (59, 65): lit(p, x, FT + 3, z)
    for y in (29, 33, 37): lit(p, 64, y - 1, 59); lit(p, 64, y - 1, 65)
    for k in (20, 28, 48, 57, 66): # (inside the mother tree)
        x, cy, r = girth_down(k); y = next((yy for yy in range(int(cy), int(cy) + 6) if (round(x), yy + 1, k) in p.at), None); y and lit(p, round(x), y, k)
    for x, z in ((20, 36), (27, 34), (19, 42), (28, 42), (21, 30)): lit(p, x, L.feet(x, z), z, 'lamppost')
    x, z, r, Y = STUMP
    for a in range(8): lit(p, x + round(6 * math.cos(a * .785 + .4)), Y - 1, z + round(6 * math.sin(a * .785 + .4)))
    for t in HOLLOW:
        T = OLD[t]; g = L.feet(*T[:2])
        for y in (g + 5, g + 9): f = 'south' if t == 'S3' else 'north'; dx, dz = STEP[f]; k = 0; [k := k + 1 for _ in range(6) if (T[0], y, T[1] + dz * (k + 1)) not in p.at]; lit(p, T[0], y, T[1] + dz * k, 'mooncap', SIDES[(SIDES.index(f) + 2) % 4])
        for y in (g + 7, g + 3): lit(p, T[0], y, T[1] + (1 if t == 'S3' else -1), 'lantern_hung')
    for x, z in ((5, 12), (5, 17), (117, 58), (118, 63), (7, 103), (7, 109), (58, 109), (65, 109), (123, 76), (100, 116)): lit(p, x, L.feet(x, z), z, 'lamppost')

# ---- the yard, the gates
def gates(p, L):
    """The first gate stands open under its number. Two more are open at the back; the other five are shut, chained, and say where to go."""
    for x in (60, 68): p.box(x, 0, 2, x, 0, 2, 'concrete'); p.box(x, 1, 2, x, 8, 2, own('girder'))
    p.box(61, 1, 2, 67, 6, 2, None); p.box(61, 0, 2, 67, 0, 2, 'concrete')
    for x in range(60, 69): p.set(x, 7, 2, own('lintel'))
    p.set(64, 9, 2, own('no1')); p.set(64, 6, 1, None); p.set(64, 7, 1, own('name')); p.set(60, 3, 1, own('plate'))
    for x, f in ((61, 'west'), (67, 'east')):
        for z in (3, 4, 5):
            for y in range(1, 6): p.set(x, y, z, own('leaf_brace' if z == 4 else 'leaf'), f)
    for n, x, z, f in ((2, 108, 2, 'north'), (4, 125, 104, 'east'), (6, 30, 119, 'south'), (7, 2, 92, 'west'), (8, 2, 20, 'west')):
        dx, dz = STEP[f]; ax, az = abs(dz), abs(dx); w = wall_top(x, z); h = min(4, w)
        for i in range(-2, 3):
            for y in range(1, h): p.set(x + ax * i, y, z + az * i, own('girder') if abs(i) == 2 and False else own('steel') if abs(i) < 2 else 'concrete_dark', f)
        p.set(x + dx, 2, z + dz, own('chain'), f); p.set(x + dx, h + 1 if w > h else h, z + dz, own(f'no{n}'), f)
        if w <= h: [p.set(x + ax * i, h, z + az * i, own('lintel'), f) for i in range(-2, 3)]
    for n, x, z, f in ((3, 125, 74, 'east'), (5, 98, 119, 'south')):
        dx, dz = STEP[f]; ax, az = abs(dz), abs(dx)
        for i in range(-1, 2): p.box(x + ax * i, 1, z + az * i, x + ax * i, 3, z + az * i, None); p.set(x + ax * i, 0, z + az * i, 'concrete'); p.set(x + ax * i, 4, z + az * i, own('lintel'), f)
        for i in (-2, 2): p.box(x + ax * i, 1, z + az * i, x + ax * i, 4, z + az * i, own('girder'), f)
        for k in (1, 2, 3): # (its leaf stood open against the side of the cutting)
            for y in (1, 2): p.set(x - dx * k + ax * 2, y, z - dz * k + az * 2, own('leaf_brace' if k == 2 else 'leaf'), 'east' if ax else 'north')
        p.set(x + dx, 5, z + dz, own(f'no{n}'), f)
def hut(p):
    """The first-aid hut: a site cabin, 9 by 7, its door to the yard."""
    X0, X1_, Z0_, Z1_ = 78, 86, 4, 10
    p.box(X0 - 1, 1, Z0_ - 1, X1_ + 1, 6, Z1_ + 1, None); p.box(X0, 0, Z0_, X1_, 0, Z1_, 'floor_shop'); p.walls(X0, 1, Z0_, X1_, 3, Z1_, 'panel_cream'); p.walls(X0, 1, Z0_, X1_, 1, Z1_, 'wood_charred'); p.box(X0, 4, Z0_, X1_, 4, Z1_, 'metal_grey')
    for x in range(X0 - 1, X1_ + 2):
        for z in range(Z0_ - 1, Z1_ + 2):
            if not (X0 <= x <= X1_ and Z0_ <= z <= Z1_): p.set(x, 4, z, 'metal_grey_slab', half='bottom')
    p.box(X0, 1, 7, X0, 2, 7, None); p.door(X0, 1, 7, 'steeldoor', 'west')
    for a in (79, 84): p.win(a, 2, a + 1, 3, Z0_, frame='brown'); p.win(a, 2, a + 1, 3, Z1_, 'south', frame='brown')
    p.win(6, 2, 7, 3, X1_, 'east', frame='brown')
    for x in (80, 84): p.set(x, 3, 7, 'strip_light', 'east')
    p.set(85, 1, 5, own('cot'), 'south'); p.set(85, 1, 8, own('cot'), 'south'); p.set(83, 1, 5, own('cot'), 'south')
    p.set(84, 1, 9, 'stool'); p.set(82, 1, 9, own('meds')); p.set(81, 1, 9, 'basin'); p.set(79, 1, 9, own('stretcher')); p.set(80, 1, 5, 'desk', 'south'); p.set(80, 1, 6, 'chair'); p.set(79, 1, 5, 'bookcase', 'south'); p.set(82, 1, 7, 'stool'); p.set(79, 2, 8, own('eyechart'), 'east'); p.set(83, 1, 9, 'bench_round')
    p.set(X0 - 1, 3, 7, own('aid'), 'west'); p.set(X0 - 1, 1, 9, 'bench', 'west'); p.set(X0 - 1, 1, 10, 'bench', 'west'); p.set(X0 - 1, 1, 5, 'vend_blue', 'west'); p.set(X0 - 1, 1, 4, 'vend', 'west')
def tent(p):
    """Where you're signed in: the school's own tent, three tables, a striped awning let down at the back of it."""
    for x in (46, 53):
        for z in (11, 14): p.box(x, 1, z, x, 3, z, 'timber_steel')
    for x in range(46, 54): p.set(x, 4, 11, own('tent_lo')); p.set(x, 4, 12, own('tent_hi')); p.set(x, 4, 13, own('tent_hi'), 'south'); p.set(x, 4, 14, own('tent_lo'), 'south')
    p.set(49, 4, 11, own('tent_name'))
    for x in (48, 49, 50, 51): p.set(x, 4, 15, 'play_awning', 'south')
    for x in (48, 50, 52): p.set(x, 1, 12, own('fold_table')); p.set(x, 1, 13, 'chair')
    p.set(47, 1, 12, own('tagbox')); p.set(47, 3, 12, own('lantern_hung')); p.set(51, 3, 13, own('lantern_hung')); p.set(47, 1, 13, 'crate_stack')
def yard(p, L):
    for x in range(0, X1 + 1): # the street's side: pavement, kerb, a strip of green under the fence
        for z in range(-6, 0): p.set(x, 0, z, 'kerb' if z == -6 else 'paving')
        for z in (0, 1): p.set(x, 0, z, 'paving' if 59 <= x <= 69 or 18 <= x <= 25 or x < 2 or x > 125 else 'turf')
    p.box(18, 1, 2, 25, 1, 2, 'concrete')
    p.set(20, 1, 1, own('busstop')); p.set(22, 1, 1, 'bench'); p.set(23, 1, 1, 'bench')

# ---- ways up, and across
def face(T, y, f, off=0):
    """The block of air against a trunk on that side, `off` along it."""
    dx, dz = STEP[f]; k = 0
    while inside(T, *((off, dz * k) if dz else (dx * k, off)), y, LAND): k += 1
    return (T[0] + (off if dz else dx * k), y, T[1] + (dz * k if dz else off))
HOLDS = {} # (what's climbed) -> the blocks your feet are in, bottom to top
def holds(p, name, T, y0, y1, f, n, every=3, spread=1):
    """Things on a trunk to go up by, left and right of each other, one a bit over a man's reach above the last."""
    out = []
    for i, y in enumerate(range(y0, y1, every)):
        c = face(T, y, f, spread * (1 if i % 2 else -1)); b = (c[0] - STEP[f][0], y, c[2] - STEP[f][1])
        for q in [(c[0], y + k, c[2]) for k in (0, 1, 2)]:
            if p.at.get(q, ('leaf_',))[0].startswith(('leaf_', own('cap'), own('spray'))): p.set(*q, None)
        p.set(*c, n, f); out.append((c[0], y + 1, c[2]))
        if b not in p.at: p.set(*b, own('bark'))
    HOLDS[name] = out
def pole(p, name, x, z, y0, y1, n):
    for y in range(y0, y1 + 1): p.set(x, y, z, n, 'y')
    HOLDS[name] = [(x, y0, z), (x, y1 + 1, z)]
VINES = {} # (from, to, level) -> where you catch hold of each
def swing(p, L, a, b, level, arms, n, high=8, long=6):
    """Two trees too far apart to jump: short boughs, and between them creepers hung from longer ones overhead."""
    A, B = OLD[a], OLD[b]; bough(p, L, a, b, arms, level); bough(p, L, b, a, arms, level); s, e = TIPS[(a, b, level)], TIPS[(b, a, level)]; y = max(s[1], e[1]); got = []
    for i in range(n):
        t = (i + 1) / (n + 1); x, z = round(s[0] + (e[0] - s[0]) * t), round(s[2] + (e[2] - s[2]) * t); T = A if t <= .5 else B; g = girth(T, y + high, L) - .5; q = math.hypot(x - T[0], z - T[1]); u, v = (x - T[0]) / q, (z - T[1]) / q
        limb(p, [(T[0] + u * g, y + high - 3, T[1] + v * g), (T[0] + u * q * .5, y + high - 1, T[1] + v * q * .5), (x, y + high, z), (x + u * 1.6, y + high, z + v * 1.6)], 1.2, .6, 2, False, .5, i)
        for yy in range(y + high, y + 1, -1): # (cut clear, then hung)
            if p.at.get((x, yy, z), ('leaf_',))[0].startswith(('leaf_', own('cap'), own('spray'))): p.set(x, yy, z, None)
        top = next(yy for yy in range(y + high, y, -1) if (x, yy, z) not in p.at); line(p, x, z, top, top - y + 3); got.append((x, y + 2, z)); CLEAR.append((x, y - 3, z, 2.4, top - 1))
    for (x0, _, z0), (x1, _, z1) in zip([s] + got, got + [e]): # (and the way through the air from each to the next)
        for k in (1, 2, 3): CLEAR.append((round(x0 + (x1 - x0) * k / 4), y, round(z0 + (z1 - z0) * k / 4), 2, y + 4))
    VINES[(a, b, level)] = got
CLEAR = [] # (x, y, z, how far round, up to) kept free of leaves
def crown(p, L, t):
    """Leaves grown so thick you can run on them, level round the trunk."""
    T = OLD[t]; pad(p, T[0], T[5], T[1], 6.4, T[0] + T[1], True); WAYS.extend((x, T[5], z) for x in range(T[0] - 6, T[0] + 7) for z in range(T[1] - 6, T[1] + 7) if p.at.get((x, T[5], z), ('',))[0].startswith('leaf_'))
def hollow(p, L, t, f):
    """A trunk you can go up inside: a split at the foot, brackets of fungus to left and right, a split at the boughs."""
    T = OLD[t]; x, z, r, top, bl, cl = T; g = L.feet(x, z)
    for y in range(g, bl + 5):
        for dx in range(-7, 8):
            for dz in range(-7, 8):
                if inside(T, dx, dz, y, L) and all(inside(T, dx + a, dz + b, y, L) for a in (-1, 0, 1) for b in (-1, 0, 1)): p.set(x + dx, y, z + dz, None)
    for dx in range(-7, 8): # (its floor)
        for dz in range(-7, 8):
            if inside(T, dx, dz, g, L): p.set(x + dx, g - 1, z + dz, own('trod')); (x + dx, g, z + dz) not in p.at and None
    dx, dz = STEP[f]
    for y0, n in ((g, 3), (bl + 1, 2)):
        for y in range(y0, y0 + n):
            for k in range(1, 9):
                for o in (0, 1):
                    c = (x + dx * k + (o if dz else 0), y, z + dz * k + (o if dx else 0)); p.at.get(c, ('',))[0].startswith((own('bark'), own('cap'), 'bark')) and p.set(*c, None)
    out = []; side = 'east' if dz else 'north'
    for i, y in enumerate(range(g + 2, bl, 3)): # (left, right, left)
        w = side if i % 2 else SIDES[(SIDES.index(side) + 2) % 4]; a, b = STEP[w]; k = 0
        while (x + a * k, y, z + b * k) not in p.at and k < 6: k += 1
        k -= 1; back = SIDES[(SIDES.index(w) + 2) % 4]; p.set(x + a * k, y, z + b * k, own('shelf'), back); out.append((x + a * k, y + 1, z + b * k))
        if i % 2: m = SIDES[(SIDES.index(f) + 2) % 4]; u, v = STEP[m]; j = 0
        else: continue
        while (x + u * j, y + 1, z + v * j) not in p.at and j < 6: j += 1
        p.set(x + u * (j - 1), y + 1, z + v * (j - 1), own('mooncap'), f)
    p.set(x - dx, g + 3, z - dz, None); HOLDS['in ' + t] = [(x, g, z)] + out + [(x, bl + 1, z)]
    for q in ((x, bl, z),): # (a floor to climb out onto, half across)
        for a in range(-3, 4):
            for b in range(-3, 4):
                if (x + a, bl, z + b) not in p.at and (a * dx + b * dz) >= 0 and inside(T, a, b, bl, L): p.set(x + a, bl, z + b, own('heart'))
    p.set(x, bl - 1, z + 0, own('lantern_hung')); p.set(x - (dz != 0), g, z - (dx != 0), own('mooncap_floor'))
def lookout(p, L, t, f, name, y=None):
    """A platform of boards built out from a collar, with a rail, a seat, a lantern: somewhere to watch from."""
    T = OLD[t]; y = y or T[4]; dx, dz = STEP[f]; r = girth(T, y, L); k0 = int(r + 1); spots = []
    for k in range(k0, k0 + 5):
        for o in range(-3, 4):
            c = (T[0] + dx * k + (o if dz else 0), T[1] + dz * k + (o if dx else 0)); edge = abs(o) == 3 or k == k0 + 4
            if inside(T, c[0] - T[0], c[1] - T[1], y, L): continue
            p.set(c[0], y, c[1], 'deck'); WAYS.append((c[0], y, c[1])); p.set(c[0], y + 1, c[1], None)
            if edge and k > k0 + 1: p.set(c[0], y + 1, c[1], 'rail_wood', f if k == k0 + 4 else (SIDES[(SIDES.index(f) + (1 if (o > 0) == (f in ('north', 'west')) else 3)) % 4] if False else ('east' if o > 0 else 'west') if dz else ('south' if o > 0 else 'north')))
    for o in (-2, 2): # (what holds it up)
        for k in range(4): c = (T[0] + dx * (k0 + 3 - k) + (o if dz else 0), y - 1 - k, T[1] + dz * (k0 + 3 - k) + (o if dx else 0)); p.at.get(c, ('leaf_',))[0].startswith('leaf_') and p.set(*c, 'pillar'); d = (c[0] - dx, c[1], c[2] - dz); p.at.get(d, ('leaf_',))[0].startswith('leaf_') and p.set(*d, 'tie', f if not dz else 'east')
    c = lambda k, o: (T[0] + dx * k + (o if dz else 0), y + 1, T[1] + dz * k + (o if dx else 0))
    p.set(*c(k0 + 3, 0), own('scope'), f); p.set(*c(k0 + 2, 2), 'stool'); p.set(*c(k0 + 3, -2), own('lantern')); LOOK[name] = (c(k0 + 2, 0), f)
LOOK = {}
def leaning(p, L):
    """One that fell and hung up in the next: the way from the ring's edge to the boughs without climbing."""
    a, b = (100, 10.2, 78.5), (110.4, 22, 63.2); u = [(b[i] - a[i]) / 6 for i in range(3)]; limb(p, [tuple(a[i] + u[i] * k for i in range(3)) for k in range(-1, 7)], 1.9, 1.5, 3, True, .6, 3)
    for i in range(9): w = i * .7; limb(p, [(98, 11, 80.6), (98 + 3.4 * math.cos(w), 11 + 3.2 * math.sin(w) + 1, 80.6 + 1.4 * math.cos(w))], .7, .5, 2, False, .2, i) # (its roots in the air, and the earth still on them)
    p.set(103, L.feet(103, 81), 81, own('w_throw'), 'south')
def scaffold(p, L):
    """The botanists' tower, thin steel to the top of N5: a pole up the middle, a landing every four."""
    X, Z = 102, 14; g = min(L.feet(x, z) for x in (101, 103) for z in (13, 15)); top = OLD['N5'][5]
    for x in (101, 103):
        for z in (13, 15): p.box(x, g - 1, z, x, top + 1, z, None); [p.set(x, y, z, 'bar_steel', 'y') for y in range(g - 1, top + 2)]
    p.box(X - 1, g, Z - 1, X + 1, top + 4, Z + 1, None); lv = [y for y in range(g + 3, top + 1) if (top - y) % 4 == 0]
    for x in (101, 103):
        for z in (13, 15): [p.set(x, y, z, 'bar_steel', 'y') for y in range(g - 1, top + 2)]; L.at(x, z) and p.box(x, max(0, int(L.at(x, z)) - 2), z, x, g - 1, z, 'concrete')
    for y in lv:
        for q in (13, 15): p.set(102, y, q, 'bar_steel', 'x')
        for q in (101, 103): p.set(q, y, 14, 'bar_steel', 'z')
        i = lv.index(y); p.set(102, y, 13 if i % 2 else 15, 'grate')
        if i % 3 == 1: [p.set(x, y, 15 if i % 2 else 13, 'bar_steel', 'x') for x in (104, 105, 106)] # (tubes left sticking out)
    for y in range(g, top + 1): p.set(X, y, Z, 'bar_steel', 'y')
    for y in (OLD['N5'][4], top):
        for x in range(97, 102): (x, y, 14) not in p.at and p.set(x, y, 14, 'grate')
        WAYS.extend((x, y, 14) for x in range(97, 104)); p.set(102, y, 13, 'grate'); p.set(102, y, 15, 'grate')
    HOLDS['scaffold'] = [(X, g, Z), (102, OLD['N5'][4] + 1, 13), (102, top + 1, 13)]; p.set(104, L.feet(104, 13), 13, 'play_mat'); p.set(104, L.feet(104, 14), 14, 'play_mat'); p.set(100, L.feet(100, 11), 11, own('w_keep'))
def twins(p, L):
    """The married cedars: two trunks a jump apart with a sacred rope between them. Up the gap by kicking from one to the other."""
    for x, s in ((58, 1), (65, 4)):
        T = (x, 113, 2.2, 42, 0, 0); g = int(L.at(x, 113)); OLD[f'T{s}'] = T
        for y in range(g - 2, 43):
            for dx in range(-5, 6):
                for dz in range(-5, 6):
                    if inside(T, dx, dz, y, L) and not (all(inside(T, dx + a, dz + b, y, L) for a, b in STEP.values()) and y < 42): p.set(x + dx, y, 113 + dz, own('bark_moss') if noise(x + dx * 3, y, 4, 5) - (y - g) * .03 > .6 else own('bark'))
        for i in range(8): a = i * 2.4 + s; y = 27 + i * 2; q = 5.6 - .4 * i; X, Z = x + math.cos(a) * q, 113 + math.sin(a) * q; limb(p, [(x, y - 2, 113), (X, y, Z)], .5, .5, 1, False, 0, i); pad(p, round(X), y, round(Z), 4.4 - .3 * i, i + s * 9)
        pad(p, x, 43, 113, 3, s)
        for i in range(5): a = i * 1.25 + s; X, Z = x + math.cos(a) * 7, 113 + math.sin(a) * 6; Z < 117 and (round(X), round(Z)) not in L.wet and abs(X - 61.5) > 2 and limb(p, [(x + math.cos(a) * 2, g + 2, 113 + math.sin(a) * 2), (X, L.at(round(X), round(Z)) - 1, Z)], 1.2, .6, 2, False, .5, i)
    g = L.feet(61, 113); out = []
    for i, y in enumerate(range(g + 1, 20, 2)):
        f = 'east' if i % 2 == 0 else 'west'; c = face(OLD['T1'], y, 'east') if i % 2 == 0 else face(OLD['T4'], y, 'west'); p.set(*c, own('shelf'), f); out.append((c[0], y + 1, c[2]))
    HOLDS['twins'] = [(61, g, 112)] + out
    for x in range(55, 69): # (a stage on the pool's side of them, over the water)
        for z in range(108, 113):
            if not any(inside(OLD[t], x - OLD[t][0], z - 113, 20, L) for t in ('T1', 'T4')) and not (60 <= x <= 63 and z == 112 and False): p.set(x, 20, z, 'deck'); WAYS.append((x, 20, z))
    for x in range(55, 69): x not in (61, 62) and p.set(x, 21, 108, 'rail_wood')
    for z in range(109, 112): p.set(55, 21, z, 'rail_wood', 'west') if z != 110 else None; p.set(68, 21, z, 'rail_wood', 'east') if z != 110 else None
    for x in (57, 66): [p.set(x, 19 - k, 109 + k, 'pillar') for k in range(3)]; [p.set(x, 19 - k, 110 + k, 'tie', 'east') for k in range(3)]
    for t in ('T1', 'T4'): # the rope round each, and across
        T = OLD[t]
        for f in SIDES:
            for o in (-1, 0, 1): c = face(T, 14, f, o); c not in p.at and p.set(*c, own('shimenawa'), f)
    for x in range(61, 63): p.set(x, 14, 110, own('shimenawa'))
    for x in range(56, 68): (x, 14, 110) not in p.at and p.set(x, 14, 110, own('shimenawa'))
    p.set(62, L.feet(62, 116), 116, own('hokora')); p.set(60, L.feet(60, 116), 116, 'toro'); p.set(64, L.feet(64, 116), 116, 'toro')

# ---- what's behind the fall, and under the stump
CAVE = [(44, 45.4, 2), (43, 50, 2), (39, 53, 2.2), (35, 58, 3), (31, 63, 4.5), (28, 69, 5.6), (25.5, 74, 6), (25.5, 77.4, 6)]
def cave(p, L):
    """In behind the falling water: a dry place the examiners don't know of, and a way on up under the roots, into the stump from below."""
    air, floor = {}, {}
    for x in range(20, 54):
        for z in range(45, 81):
            d, h = near(CAVE, x, z); big = 3.6 * math.exp(-((x - 43) ** 2 + (z - 50) ** 2) / 14); w = 1.35 + big + .5 * noise(x, z, 3, 61)
            if d < w: f = round(h); up = (3 if big < .8 else 4) - (d > w - .7); floor[(x, z)] = f; [air.__setitem__((x, y, z), f) for y in range(f, f + up)]
    for c in air: p.at.pop(c, None)
    for (x, y, z), f in air.items():
        for a in (-1, 0, 1):
            for b in (-1, 0, 1):
                for e in (-1, 0, 1):
                    n = (x + a, y + b, z + e)
                    if n in air or n in p.at or n[2] < 45: continue
                    p.set(*n, own('trod') if b < 0 and (x, z) in floor and n[1] == floor.get((n[0], n[2]), -9) - 1 else own('earth') if z > 55 and H(*n, 5) < .8 else 'rock')
    for (x, z), f in floor.items(): p.set(x, f - 1, z, own('trod') if H(x, z, 62) < .8 else 'gravel')
    for i, (x, z) in enumerate(((36, 56), (32, 61), (29, 66), (26, 72))): # (roots come through)
        for q in (-2, -1, 0, 1, 2):
            for y in range(0, 9):
                c = (x + q, y, z + q // 2)
                if c not in air and p.at.get(c, ('',))[0] in (own('earth'), 'rock'): p.set(*c, own('bark'))
    for x, z in ((39, 53), (33, 60), (28, 69), (25, 75)): f = floor[(x, z)]; y = max(yy for (a, yy, b) in air if a == x and b == z); p.set(x, y, z, own('lantern_hung'))
    p.set(43, 5, 49, own('lantern_hung')); f = 2
    for x, z, n, g in ((40, 49, own('jizo'), 'east'), (40, 50, own('jizo'), 'east'), (40, 51, own('jizo'), 'east'), (45, 52, 'crate_stack', 'west'), (46, 51, 'crate_y', 'west'), (46, 50, own('mooncap_floor'), 'west'), (41, 48, own('mooncap_floor'), 'west'), (44, 53, own('makiwara'), 'north'), (46, 48, 'stool', 'north')):
        if (x, 2, z) in air: p.set(x, 2, z, n, g)
    for x, z in ((42, 53), (43, 53)): (x, 3, z) in air and (x, 3, z + 1) in p.at and p.set(x, 3, z, own('tagboard')) if x == 42 else None
    # the water: over the lip in three, down the face, into its pool
    for x in (43, 44, 45): p.set(x, 9, 45, own('lip')); [p.set(x, y, 44, own('fall')) for y in range(2, 10)]; p.set(x, 2, 43, own('foam'))
    # up through the den's floor
    x, z = 25, 77; p.at.pop((x, 9, z), None); [p.set(x, y, z, own('centipede'), 'y') for y in range(6, 12)]; HOLDS['hatch'] = [(x, 6, z), (x + 1, 10, z)]
def den(p, L):
    """Inside the stump: a room sixteen across that somebody's been training in, and sleeping in."""
    x, z, r, Y = STUMP; F = 10
    for dx, dz in ((-4, -4), (4, -4), (-4, 4), (4, 4)): p.box(x + dx, F, z + dz, x + dx, Y - 1, z + dz, 'pillar')
    for dx in (-4, 4): [p.set(x + dx, Y - 1, z + k, 'timber_beam', 'east') for k in range(-7, 8) if abs(k) != 4 and (x + dx, Y - 1, z + k) not in p.at]
    p.box(x - 2, 9, z - 2, x + 2, 9, z + 2, 'tatami'); p.set(x, F, z, own('irori')); [p.set(x, y, z, 'chain_hoist') for y in (12, 13, 14)]
    for dx, dz, f in ((0, -2, 'south'), (0, 2, 'north'), (-2, 0, 'east'), (2, 0, 'west')): p.set(x + dx, F, z + dz, 'cushion', f)
    for dx, dz in ((-4, 0), (4, 0), (0, 4), (-1, -5)): p.set(x + dx, Y - 1, z + dz, own('lantern_hung'))
    back = lambda dx, dz, n, f: p.set(x + dx, F, z + dz, n, f)
    back(-7, -2, 'futon', 'east'); back(-7, 0, 'futon', 'east'); back(-6, 3, 'bookcase', 'east'); back(-6, -4, own('radio'), 'east'); back(-2, 7, 'workbench', 'north'); back(-1, 7, 'workbench', 'north'); back(0, 7, own('chainsaw'), 'north'); back(-1, 7, 'workbench', 'north')
    p.set(x - 2, F + 1, z + 7, 'tool_wall'); back(4, -6, own('makiwara'), 'south'); back(6, -4, own('makiwara'), 'west'); back(2, 7, own('poles'), 'north'); back(3, 6, 'crate_stack', 'north'); back(-4, 6, 'drum', 'north'); back(6, 4, 'stand', 'west'); back(-3, -6, own('stretcher'), 'south')
    for k in range(6, 14): # the way out to the trail: a cleft with a cloth over it
        for o in (0, 1):
            for y in (10, 11, 12): c = (x + k, y, z + o); p.at.get(c, ('',))[0].startswith((own('bark'), 'bark', own('heart'), own('cap'))) and p.set(*c, None)
            p.set(x + k, 9, z + o, own('trod'))
    p.set(x + 10, 12, z, 'noren_home', 'east'); p.set(x + 10, 12, z + 1, None)
    c = (x - 8, z + 2); [p.at.pop((c[0], y, c[1]), None) for y in range(10, 17)]; [p.set(c[0], y, c[1], own('ropeladder'), 'y') for y in range(10, 16)]; p.set(c[0], 9, c[1], own('trod')); HOLDS['knot'] = [(c[0], 10, c[1]), (c[0] + 1, 16, c[1])]

# ---- water
def river(p, L):
    """Two logs over it where the path crosses; an old timber cable down the middle of the gorge, and the creepers that have come down from it."""
    for z in range(34, 43):
        for x in (54, 55):
            if (x, z) in L.wet: p.set(x, 1, z, own('log'), 'north')
    for z in range(83, 91):
        for x in range(44, 58):
            if (x, z) in L.wet and L.trail.get((x, z), 9) < 1.8 and pool(x, z) >= .97: p.set(x, 9, z, own('log'), 'east')
    y = 13
    for x, f in ((58, 'east'), (91, 'west')):
        z = 39; b = L.feet(x, z); p.box(x, b - 1, z, x, b - 1, z, 'rock'); p.box(x, b, z, x, y, z, own('bridge_post'))
        for s in (-1, 1): p.set(x, b, z + s, own('stone')); p.set(x, b + 1, z + s, 'rock_slab', half='bottom')
        p.set(x, y + 1, z, 'play_zip', f) if False else None
    for x in range(59, 91): p.set(x, y, 39, 'line_cable', 'x')
    for x in (63, 68, 79, 84, 89): line(p, x, 39, y - 1, 7); CLEAR.append((x, 4, 39, 2.4, y))
    line(p, 74, 39, y - 1, 5); VINES['cable'] = [(x, 7 if x != 74 else 9, 39) for x in (89, 84, 79, 74, 68, 63)]
def pond(p, L):
    """The drowned clearing: dead cedars stood in it, stones across, logs afloat, and the foresters' truck, which somebody didn't put the brake on."""
    for i, (x, z, h) in enumerate(((54, 97, 9), (59, 103, 13), (69, 101, 11), (66, 93, 7), (73, 97, 8), (51, 101, 6))):
        if (x, z) not in L.wet: continue
        p.box(x, 8, z, x, 9 + h, z, 'bark_pale'); a = i * 2.1
        for k, (y, l) in enumerate(((h * .5, 2), (h * .75, 2), (h * .95, 1))):
            dx, dz = list(STEP.values())[(i + k) % 4]; [p.set(x + dx * j, 9 + int(y) + (j > 1), z + dz * j, 'bark_pale') for j in range(1, l + 1)]; l > 1 and p.set(x + dx * 2, 9 + int(y), z + dz * 2, 'bark_pale')
        p.set(x, 10 + h, z, own('cap_1'))
    for c in STONES: c in L.wet and p.set(c[0], 9, c[1], own('stone'), SIDES[(c[0] + c[1]) % 4])
    for x, z, n, f in ((57, 95, 3, 'east'), (64, 104, 4, 'east'), (70, 105, 3, 'north')): # (afloat)
        for i in range(n): c = (x + (i if f == 'east' else 0), z + (i if f != 'east' else 0)); c in L.wet and p.set(c[0], 9, c[1], own('log_low'), f)
    for i, n in enumerate(('cab', 'bed', 'tail')): p.set(72, 9, 92 + i, own('truck_' + n))
    for (x, z), y in L.wet.items():
        if y == 9 and p.at.get((x, 9, z), ('',))[0] == 'water' and (x, 10, z) not in p.at and noise(x, z, 4, 72) > .62 and z > 85: p.set(x, 10, z, own('weed'), SIDES[int(4 * H(x, z, 73))])
    for (x, z), h in L.h.items():
        if (x, z) not in L.wet and 1 <= pool(x, z) < 1.16 and H(x, z, 74) < .34 and L.trail[(x, z)] > 2: c = (x, L.feet(x, z), z); c not in p.at and p.set(*c, 'reeds', SIDES[int(4 * H(x, z, 75))])
STONES = [(49, 98), (52, 99), (56, 100), (60, 98), (63, 99), (63, 96), (67, 97), (70, 98), (73, 101), (75, 99)]

# ---- what foresters and examiners left about
RAIL = [(73, y, z) for z, y in ((57, 14), (56, 14), (55, 14), (54, 14), (53, 13), (52, 13), (51, 12), (50, 12), (49, 11), (48, 11), (47, 10), (46, 9), (45, 8), (44, 7), (43, 6), (42, 5), (41, 4), (40, 3), (39, 3), (38, 3), (37, 3), (36, 3), (35, 3), (34, 3))]
def works(p, L):
    # the slope car's rail: from the tower's side down to the river, on posts; the car's at the top of it
    for i, (x, y, z) in enumerate(RAIL):
        for k in range(3): p.at.get((x, y + k, z), ('',))[0] and p.at.pop((x, y + k, z), None)
        p.set(x, y, z, 'play_slick'); b = y - 1; n = 0
        while (x, b, z) not in p.at or p.at[(x, b, z)][0] == 'water' or kind(p.at[(x, b, z)][0]) in ('walk',): p.set(x, b, z, 'timber_steel'); b -= 1
    p.set(73, 14, 59, own('monorack')); p.set(73, 13, 58, 'flagstone'); p.set(73, 14, 58, 'play_slick') if (73, 14, 58) not in p.at else None; p.set(75, L.feet(75, 57), 57, 'drum'); p.set(75, L.feet(75, 58), 58, 'crate_y')
    # the landing in the yard: logs piled and chocked, thinnings, a saw left where it was put down
    for r, xs in enumerate(((40, 41, 42, 43), (40.5, 41.5, 42.5), (41, 42))):
        for a in xs: [p.set(int(a), 1 + r, z, own('log')) for z in range(5, 11)] if r % 2 == 0 or True else None
    for x in (39, 44): p.set(x, 1, 6, 'timber'); p.set(x, 1, 9, 'timber')
    for z in (4, 5, 6): p.set(46, 1, z, own('poles'), 'east')
    p.set(46, 2, 5, own('poles'), 'east'); p.set(48, 1, 4, own('sawhorse')); p.set(50, 1, 5, own('chainsaw')); p.set(51, 1, 4, 'drum'); p.set(39, 1, 12, 'pallet'); p.set(39, 1, 13, 'pallet_load')
    # the cable's near end: a mast of cedar with a stage on it, and up it the pruners' pole
    p.box(60, 1, 15, 60, 11, 15, own('bridge_post')); p.box(59, 12, 14, 61, 12, 16, 'deck'); p.set(60, 13, 14, 'play_zip', 'south'); pole(p, 'mast', 60, 17, L.feet(60, 17), 12, own('centipede')); p.set(60, L.feet(60, 16), 16, 'play_mat') if False else None
    for x in (59, 61): p.set(x, 13, 14, 'rail_wood'); p.set(x, 11, 15, 'timber_beam')
    p.set(60, FT + 1, 58, 'play_zip')
    # shiitake logs in rows, under the cedars west of the yard and by the pond
    for x0, z0, n, f in ((27, 10, 5, 0), (27, 13, 5, 0), (77, 104, 4, 1), (76, 101, 0, 1), (34, 76, 4, 1), (38, 77, 4, 1)):
        for i in range(n): x, z = (x0 + i, z0) if not f else (x0, z0 + i); c = (x, L.feet(x, z), z); c not in p.at and p.set(*c, own('hodagi_end' if i in (0, n - 1) else 'hodagi'), ('north' if i else 'south') if not f else ('east' if i else 'west'))
    # by the gate: rules, the map, tags to take, bells and horns, the weather box, bicycles
    p.set(58, 1, 4, own('rules'), 'north'); p.set(54, 1, 4, own('map'), 'north')
    for x, z, n, f in ((70, 1, own('w_bear'), 'north'), (74, 1, own('w_keep'), 'north'), (40, 1, own('w_bear'), 'north'), (100, 1, own('w_keep'), 'north'), (12, 1, own('w_keep'), 'north'), (59, 18, own('w_throw'), 'north'), (57, 33, own('w_flood'), 'east'), (102, 34, own('w_flood'), 'north')): c = (x, L.feet(x, z) if z > 1 else 1, z); p.set(*c, n, f)
    p.set(69, 1, 4, own('tagbox'), 'north'); p.box(72, 1, 4, 72, 5, 4, 'pole'); p.set(72, 6, 4, own('speakers')); p.set(76, 1, 13, own('weather')); [p.set(x, 1, z, 'turf_l1') for x in (75, 77) for z in (12, 13, 14)]
    for x, n in ((70, 'bike'), (71, 'bike_sport'), (73, 'bike_blue'), (74, 'bike')): p.set(x, 1, 4, n, 'south')
    for x in (88, 90): p.set(x, 1, 5, own('makiwara'), 'west'); p.set(x, 1, 8, own('makiwara'), 'west')
    for x, z, n, f in ((66, 24, 'tower', 'north'), (57, 42, 'river', 'north'), (62, 84, 'back', 'north'), (110, 82, 'river', 'west')): p.set(x, L.feet(x, z), z, own('way_' + n), f)
def lamps(p, L):
    """Storm lanterns on stakes down every path, never so many that it's not a wood."""
    done = []
    for name, l in TRAILS.items():
        for a, b in zip(l, l[1:]):
            n = max(1, round(math.dist(a[:2], b[:2]) / 7.5))
            for i in range(n):
                t = (i + .5) / n; dx, dz = b[0] - a[0], b[1] - a[1]; q = math.hypot(dx, dz); s = 1 if len(done) % 2 else -1; x, z = round(a[0] + dx * t - dz / q * 2.4 * s), round(a[1] + dz * t + dx / q * 2.4 * s); c = (x, L.feet(x, z), z)
                if (x, z) in L.wet or min((math.dist((x, z), d) for d in done), default=9) < 6 or not 3 < x < 124 or not 4 < z < 117 or any(p.at.get((x, c[1] + k, z), ('',))[0] not in ('', own('cap_1'), own('cap_2'), own('cap_3')) for k in (0, 1)): continue
                p.set(*c, own('lamppost'), 'west' if abs(dz) > abs(dx) and s > 0 else 'east' if abs(dz) > abs(dx) else 'north' if s > 0 else 'south'); done.append((x, z))
    for x, z, f in ((42, 14, 'north'), (57, 9, 'west'), (76, 10, 'west'), (90, 12, 'west'), (62, 17, 'north'), (98, 83, 'north'), (108, 94, 'east'), (98, 105, 'south'), (87, 94, 'west'), (90, 36, 'north'), (101, 52, 'south'), (84, 41, 'west'), (46, 95, 'west'), (77, 98, 'east'), (12, 70, 'east'), (30, 48, 'west'), (108, 44, 'east'), (12, 34, 'west'), (112, 110, 'east'), (30, 108, 'west')):
        c = (x, L.feet(x, z), z); all(p.at.get((x, c[1] + k, z), ('forestarena_cap',))[0].startswith(own('cap')) for k in (0, 1)) and (x, z) not in L.wet and p.set(*c, own('lamppost'), f)
def bare(x, z, L):
    """Ground that's kept open: the yard, the ring, the flat stones, round the tower."""
    return z <= 18 and 38 <= x <= 91 or math.hypot(x - 98, z - 94) < 11.2 or math.hypot(x - 64, z - 62) < 10.5 or math.hypot(x - 96, z - 43) < 11 or math.hypot(x - 24, z - 84) < 11
def undergrowth(p, L):
    planted = []
    for i in range(420): # planted cedars, in the gaps between the old ones
        x, z = 4 + int(119 * H(i, 1, 91)), 5 + int(112 * H(i, 2, 91)); d = abs(z - mid(x)) - half(x)
        if len(planted) > 46 or bare(x, z, L) or d < 5 or (x, z) in L.wet or L.trail[(x, z)] < 4 or any(math.dist((x, z), T[:2]) < 7.5 for T in OLD.values()) or any(math.dist((x, z), q) < 4.6 for q in planted) or abs(x - 23) < 6 and 14 < z < 74 or math.dist((x, z), (24, 84)) < 16 or abs(x - 73) < 4 and 40 < z < 62 or any(math.dist((x, z), c[:1] + c[2:3]) < 4 for c in CLEAR) or abs(x - 105) < 7 and 60 < z < 82 or abs(x - 60) < 4 and z < 60: continue
        if any((x, L.feet(x, z) + k, z) in p.at and not p.at[(x, L.feet(x, z) + k, z)][0].startswith(own('cap')) for k in range(5)): continue
        planted.append((x, z)); young(p, L, x, z, 10 + int(9 * H(i, 3, 91)), i)
    for i in range(60): # boulders
        x, z = 5 + int(117 * H(i, 1, 92)), 5 + int(111 * H(i, 2, 92))
        if bare(x, z, L) or (x, z) in L.wet or L.trail[(x, z)] < 4.5 or any(math.dist((x, z), T[:2]) < 6.5 for T in OLD.values()) or any(math.dist((x, z), q) < 3 for q in planted) or -1 < abs(z - mid(x)) - half(x) < 4 or i % 3 == 0: continue
        r = 1.2 + 1.7 * H(i, 3, 92); g = L.at(x, z)
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                for y in range(int(g) - 1, int(g + r) + 1):
                    if ((dx * dx + dz * dz) / r ** 2 + ((y - g + .4) / (r * .85)) ** 2) + .3 * H(x + dx, y, z + dz) < 1.1 and (x + dx, z + dz) not in L.wet and p.at.get((x + dx, y, z + dz), ('cap',))[0] in ('cap',): p.set(x + dx, y, z + dz, own('rockmoss') if H(x + dx, z + dz, 93) < .75 and not ((dx * dx + dz * dz) / r ** 2 + ((y + 1 - g + .4) / (r * .85)) ** 2 < .8) else 'rock')
    for (x, z), h in L.h.items(): # and everything lower
        if (x, z) in L.wet or L.trail[(x, z)] < 2.1 or L.top[(x, z)] in ('gravel', 'worn') or bare(x, z, L) and not (H(x, z, 96) < .03 and z > 30): continue
        c = (x, L.feet(x, z), z)
        if c in p.at or p.tall((x, c[1] - 1, z)) == 0 and p.tall(c) == 0 and round(h * 4) % 4 == 0 and (x, c[1] - 1, z) not in p.at: continue
        d = abs(z - mid(x)) - half(x); q = noise(x, z, 9, 94); k = H(x, z, 95); f = SIDES[int(4 * H(x, z, 97))]
        n = own('sasa') if q > .6 and k < .5 else own('fern') if k < .055 + .1 * (q < .3) else 'fern' if k < .15 else 'shrub' if k > .985 else 'hydrangea' if k > .977 and h < 11 and noise(x, z, 12, 98) > .55 else own('mooncap_floor') if k > .972 and q < .4 else None
        if n and h * 4 % 4 in (0, 1, 2, 3): p.at.get(c) or p.set(*c, n, f)
    for x, z in ((99, 34), (90, 53), (104, 51), (88, 34), (20, 32), (60, 45), (34, 44)): # (maples lean out over the river, where there's sun)
        if (x, z) in L.wet or L.trail[(x, z)] < 2.5: continue
        g = L.feet(x, z); s = 1 if z < mid(x) else -1; limb(p, [(x, g - 1, z), (x, g + 3, z + s), (x + 1, g + 5, z + 2 * s)], .5, .5, 1, False, 0, x, 'bark'); [pad(p, x + a, g + y, z + b * s, r, x + a) for a, y, b, r in ((0, 5, 1, 2.8), (2, 6, 3, 2.4), (-2, 6, 2, 2.2))]
        for c in [c for c, b in p.at.items() if abs(c[0] - x) < 7 and abs(c[2] - z - 2 * s) < 6 and g + 3 <= c[1] <= g + 9 and b[0].startswith(('leaf_pine', 'leaf_deep')) and math.hypot(c[0] - x, c[2] - z - 2 * s) < 5.6]: p.at[c] = ('leaf_maple' + ('_out' if p.at[c][0].endswith('_out') else ''), *p.at[c][1:])
def trails(p):
    """Tape on the trunks: pink low down, yellow along the boughs, blue in the crowns."""
    for t, T in OLD.items():
        for y, c, on in ((LAND.feet(*T[:2]) + 2, 'pink', True), (T[4] + 2, 'yellow', T[4]), (T[5] + 2, 'blue', T[5])):
            if not on: continue
            for f in ('north', 'south') if t[0] in 'NB' else ('east', 'west'):
                q = face(T, y, f)
                if p.at.get(q, ('leaf_',))[0].startswith(('leaf_', own('spray'))): p.set(*q, own('tape_' + c), f)
def tidy(p):
    """Nothing in the way of a path or a swing; nothing that grows left hanging by itself."""
    soft = ('leaf_', own('spray'), own('cap'), own('fern'), own('sasa'), 'fern')
    for x, y, z in WAYS:
        for k in (1, 2, 3):
            if p.at.get((x, y + k, z), ('',))[0].startswith(('leaf_', own('spray'))): p.at.pop((x, y + k, z))
    for x, y, z, r, top in CLEAR:
        for dx in range(-3, 4):
            for dz in range(-3, 4):
                for yy in range(y - 2, top + 1):
                    if math.hypot(dx, dz) <= r and p.at.get((x + dx, yy, z + dz), ('',))[0].startswith(('leaf_', own('spray'))): p.at.pop((x + dx, yy, z + dz))
    a, b = (60, FT + 2, 57), (60, 14, 15) # (the line down from the tower)
    for i in range(200):
        t = i / 199; c = [a[j] + (b[j] - a[j]) * t for j in range(3)]
        for dx in (-1, 0, 1):
            for dy in (-3, -2, -1, 0, 1): q = (60 + dx, round(c[1]) + dy, round(c[2])); p.at.get(q, ('',))[0].startswith(soft) and p.at.pop(q)
    for c in [c for c in p.at if not (0 <= c[0] <= X1 and Z0 <= c[2] <= Z1)]: del p.at[c]
    held, go = set(), [c for c in p.at if c[1] == 0]; held.update(go)
    while go:
        x, y, z = go.pop()
        for n in ((x + 1, y, z), (x - 1, y, z), (x, y + 1, z), (x, y - 1, z), (x, y, z + 1), (x, y, z - 1)):
            if n in p.at and n not in held: held.add(n); go.append(n)
    for c in set(p.at) - held:
        if p.at[c][0].startswith((*soft, 'bark', own('bark'), own('heart'), own('mooncap'), own('tape'))): del p.at[c]
def build():
    global LAND
    for d in (TIPS, HOLDS, VINES, LOOK): d.clear()
    WAYS.clear(); CLEAR.clear(); p = Plan('forest_arena'); L = LAND = Land(); lay(p, L); fence(p, L)
    for t in list(OLD): t[0] != 'T' and old(p, L, t)
    twins(p, L); mother(p, L); ring_of_roots(p, L); leaning(p, L)
    # who's joined to whom: the boughs, then the crowns
    for a, b in (('N1', 'N2'), ('N2', 'N3'), ('N4', 'N5'), ('N5', 'N6'), ('B3', 'B5'), ('B5', 'B4'), ('B5', 'R1'), ('B4', 'R2'), ('R1', 'R2'), ('R2', 'R3'), ('R3', 'R4'), ('R4', 'R1'), ('B2', 'S1')): pair(p, L, a, b)
    for t in OLD: OLD[t][5] and crown(p, L, t)
    for a, b in (('N1', 'N2'), ('N2', 'N3'), ('N5', 'N4'), ('N5', 'N6'), ('B3', 'B5'), ('B5', 'B4'), ('B4', 'R2'), ('R1', 'R2'), ('R2', 'R3'), ('R3', 'R4'), ('R4', 'R1'), ('B5', 'R1')): pair(p, L, a, b, 'crown')
    swing(p, L, 'N4', 'B3', 'bough', 4.5, 2); swing(p, L, 'N4', 'B3', 'crown', 6, 2); swing(p, L, 'S4', 'S3', 'bough', 6, 1); swing(p, L, 'S1', 'S3', 'bough', 5, 2)
    # what makes one way of it, tree to tree without coming down: across the gap up north, down the west side along the crowns, over the ring, and a short cut to it
    swing(p, L, 'N4', 'N3', 'crown', 6, 1); swing(p, L, 'S1', 'S3', 'crown', 5, 2); swing(p, L, 'S3', 'S4', 'crown', 6, 1); swing(p, L, 'R1', 'R3', 'bough', 5, 2); swing(p, L, 'B5', 'R2', 'bough', 3.5, 1)
    for a, b, l, to in (('N3', 'B2', 4, (51, 60)), ('B2', 'N3', 3.5, (51, 10)), ('N6', 'B4', 5, (112, 60)), ('B4', 'N6', 5, (112, 24))): bough(p, L, a, b, l, to=to, width=(1.8, 1.6))
    bough(p, L, 'N3', 'tent', 3.4, to=(51, 0), rise=0) if False else None
    bough(p, L, 'B2', 'tower', 2.4, to=(64, 60)); bough(p, L, 'B3', 'tower', 3.4, to=(70, 60)); bough(p, L, 'B3', 'top', 4, 'crown', to=(70, 58)); bough(p, L, 'S1', 'top', 7, 'crown', to=(60, 63)); bough(p, L, 'B1', 'log', 7, to=(24, 52)); bough(p, L, 'S3', 'twins', 7, to=(56, 110)); bough(p, L, 'R4', 'twins', 7, to=(68, 110)); bough(p, L, 'B5', 'tower', 6, to=(72, 62)); bough(p, L, 'N3', 'yard', 5, to=(51, 0)); bough(p, L, 'S4', 'stump', 6, to=(18, 88))
    a, b = TIPS[('N3', 'B2', 'bough')], TIPS[('B2', 'N3', 'bough')]; bridge(p, 'z', 51, a[2] + 1, b[2] - 1, a[1], b[1], 1.6, (36, 41)); a, b = TIPS[('N6', 'B4', 'bough')], TIPS[('B4', 'N6', 'bough')]; bridge(p, 'z', 112, a[2] + 1, b[2] - 1, a[1], b[1], 2, (38, 39, 44))
    tower(p, L); cave(p, L); den(p, L); river(p, L); pond(p, L)
    a = TIPS[('B5', 'tower', 'bough')]; bridge(p, 'x', 62, 72, a[0] - 1, FB + 1, a[1], .9)
    for t, z, f in (('B3', None, 1), ('S1', None, -1)): # (a rope to the lookout from each side)
        x, y, zz = TIPS[(t, 'top', 'crown')]; r = range(69, x) if t == 'B3' else range(x + 1, 60); [p.set(q, FT, zz, 'line_rope', 'x') for q in r]
        for e in (min(r), max(r)): CLEAR.append((e, FT, zz, 2, FT + 3))
        p.set(68 if t == 'B3' else 60, FT + 1, zz, None)
    for t, f in (('N6', 'south'), ('S3', 'north')): hollow(p, L, t, f)
    gates(p, L); hut(p); tent(p); yard(p, L); works(p, L); scaffold(p, L)
    holds(p, 'nest boxes', OLD['N3'], L.feet(51, 19) + 2, 19, 'north', own('nestbox')); holds(p, 'brackets', OLD['B5'], 24, 40, 'south', own('shelf')); holds(p, 'S1', OLD['S1'], L.feet(38, 73) + 2, 20, 'south', own('shelf')); holds(p, 'S1 up', OLD['S1'], 23, 39, 'east', own('nestbox')); holds(p, 'R3', OLD['R3'], L.feet(105, 105) + 3, 20, 'west', own('shelf')); holds(p, 'N2 up', OLD['N2'], 22, 38, 'north', own('shelf'))
    for t, f, y0, y1, n in (('N4', 'west', None, 19, 'centipede'), ('B3', 'south', None, 19, 'ropeladder'), ('N4', 'south', 21, 39, 'centipede'), ('B3', 'west', 21, 39, 'ropeladder'), ('R1', 'west', None, 19, 'centipede'), ('R2', 'east', 22, 40, 'ropeladder'), ('B4', 'north', None, 21, 'centipede'), ('S4', 'east', None, 18, 'ropeladder'), ('N1', 'east', None, 18, 'centipede'), ('B1', 'east', None, 18, 'ropeladder')):
        T = OLD[t]; c = face(T, y1, f); c = (c[0] + STEP[f][0], c[1], c[2] + STEP[f][1]) if n == 'ropeladder' else c; lo = y0 or L.feet(c[0], c[2])
        for y in range(lo, y1 + 1): b = p.at.get((c[0], y, c[2]), ('leaf_',))[0]; b.startswith(('leaf_', 'bark', own('bark'), own('cap'), own('spray'))) and p.set(c[0], y, c[2], None)
        for y in range(y1 + 1, y1 + 4): p.at.get((c[0], y, c[2]), ('leaf_',))[0].startswith(('leaf_', own('cap'), 'bark')) and p.set(c[0], y, c[2], None)
        pole(p, f'{t} {"up" if y0 else "foot"}', c[0], c[2], lo, y1 + 1, own(n))
    lookout(p, L, 'N1', 'west', 'street'); lookout(p, L, 'B4', 'east', 'east'); lookout(p, L, 'S4', 'west', 'west')
    for t in ('N2', 'N4', 'N6', 'B1', 'B2', 'B3', 'B5', 'S1', 'S3', 'R1', 'R2', 'R3', 'R4'): # (a lantern where the boughs leave each)
        T = OLD[t]; f = ('north', 'south', 'east', 'west')[(T[0] + T[1]) % 4]; c = face(T, T[4] + 1, f); (c not in p.at or p.at[c][0].startswith(('leaf_', own('cap')))) and p.set(*c, own('lantern'), f)
    lights(p, L); lamps(p, L); undergrowth(p, L); trails(p); tidy(p)
    return p, L
forest = build

if __name__ == '__main__':
    p, L = build(); p.vines(); line(p, 29, 71, 34, 13); p.check(); # (that one's what joins the swinging in the north half to the south's)
    [p.course(n, *c) for n, c in globals().get('RUNS', {}).items()]; p.save()
    from plan import shot
    S = __import__('sys').argv[1]; shot(p, f'{S}/wood.png', (40, 26, 20), (64, 14, 62), 74, (1200, 800), False); shot(p, f'{S}/vines.png', (60, 5, 30), (89, 5, 42), 74, (1200, 800), False)
