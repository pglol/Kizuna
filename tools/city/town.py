"""Kizuna, the whole of it: every place on one map, and everything between them as one piece of ground.  python town.py <picture folder>
x runs east, z south, y 0 the ground at the station. The heart of it's the rough bit: neon, offices, the building site and the works, back to back over
narrow alleys, right outside the station. It thins out from there: shops and the mall, then houses and the canal, then the school, the shrine, the dojo,
and hills. The land's low by the station and the sea and four up at the south end, and climbs into the hills west and south.
The ground's worked out all at once: streets first (level at their corners, a sixteenth a block between), then whatever height each place has at its edges,
then the smoothest land that meets all of those. What it's laid with runs across from one place into the next, never along a line.
Writes city/town_ground, city/town_seams, city/town.map (what stands where: /kata town), the lanes cars keep to, and city/town_roofs (roofs.py)."""
import math, re, sys
import numpy as np
import cv2
import kit, plan
from plan import Plan, load, SIDES, STEP, kind
H = kit.H
# name, where its own 0 0 stands, quarter turns, how high. A front faces north; turned once, east; twice, south; three times, west.
# real cars, left standing: model, colour, their middle on the ground, which way they look (0: south)
PARKED = [('van', 'olive', 216, 5, 170.5, 0), ('truck', 'white', 192, 5, 198.5, 0)]
PLACES = [
    # the railway
    ('border_rail', 63, -26, 2, 0), ('border_rail', 127, -26, 2, 0), ('station_yard', 227, -26, 2, 0), ('border_rail', 291, -26, 2, 0), ('border_rail', 355, -26, 2, 0),
    # the heart
    ('office_block', 100, 0, 0, 0), ('building_site', 188, 0, 0, 0), ('neon_gate', 189, 102, 2, 0), ('works_higashi', 251, 100, 2, 0),
    # the main street, and what's behind it, up the hill
    ('street_asahina', 110, 128, 0, 0), ('home_modern', 171, 133, 0, 0), ('home_tiled', 204, 134, 0, 0), ('dojo_kurogane', 230, 128, 0, 0), ('canal_side', 179, 204, 2, 4), ('home_lanes', 254, 204, 2, 4),
    # west: the slope and the baths, their backs to the hills
    ('old_slope', 74, 1, 1, 0), ('bath_park', 74, 66, 1, 0),
    # east: the mall, the shrine, the dojo; then the sea
    ('mall_hinata', 300, 0, 0, 0), ('festival', 280, 111, 3, 0), ('dojo_lake', 316, 159, 0, -2), ('border_sea', 383, 63, 3, 0), ('harbour', 383, 159, 3, 0), ('border_sea', 383, 223, 3, 0),
    # south: the school, houses all round it
    ('school_grounds', 102, 230, 0, 4), ('school_main', 111, 304, 0, 4), ('school_wing', 184, 304, 0, 4),
    ('home_ume', 69, 233, 1, 4), ('dojo_shirasagi', 67, 252, 1, 4), ('home_kaede', 69, 277, 1, 4), ('home_corner', 69, 299, 1, 4), ('home_fuji', 69, 319, 1, 4), ('home_tsuta', 69, 339, 1, 4),
    ('home_sora', 200, 235, 0, 4), ('home_matsu', 223, 235, 0, 4), ('school_corner', 196, 256, 0, 4),
    # up the hill lane: a dojo in the hillside, one at the very end, and the ridge between
    ('dojo_tengu', 72, 157, 1, 2), ('border_ridge', 74, 364, 1, 4), ('border_cliff', 74, 428, 1, 4), ('dojo_chikurin', 87, 502, 0, 4),
    # out of town
    ('forest_road', 247, 230, 0, 4), ('forest_arena', 203, 386, 0, 4)]
EW = [(81, 376, -13), (81, 273, 115), (81, 376, 217)]        # streets: from, to, the middle of it
NS = [(-19, 494, 87), (-19, 223, 267), (-19, 223, 370)]
NODES = [(87, -13), (267, -13), (370, -13), (87, 115), (267, 115), (87, 217), (267, 217), (370, 217)]
LINKS = [(0, 1), (1, 2), (0, 3), (3, 4), (1, 4), (3, 5), (4, 6), (5, 6), (6, 7), (2, 7)]
X0, Z0, X1, Z1 = -130, -150, 466, 610                        # all there is: past it, and in along the rim of it, the sea (Town.java has these too)
SOUTH, EAST = (133, 196), (284, 347)                         # where the streets climb: going south, and going back west from the sea
TOWN = [(94, -19, 280, 230), (274, -19, 383, 230), (94, 230, 246, 340), (48, 230, 82, 354)] # built up; everywhere else is hill
TRAILS = [[(94, 478), (118, 470), (134, 446), (150, 424), (172, 404), (190, 388), (206, 382)]]       # footpaths over the hill: from the end of the lane round to the forest's gate
HEART = (100, 0, 254, 108)
SEA = (421, -25, 465, 226)
CLIMBS = ('dojo_tengu', 'old_slope', 'dojo_lake', 'festival', 'border_ridge', 'border_cliff', 'border_rail')   # the ground isn't level at their edges
PLAIN = {'paving', 'paving_brick', 'concrete', 'concrete_dark', 'gravel', 'turf', 'soil', 'flagstone', 'bath_earth', 'canal_setts', 'canal_earth', 'festival_earth', 'festival_moss', 'home_dirt', 'harbour_quay', 'harbour_cobble', 'old_slabs', 'station_cinder', 'schoolgrounds_yard', 'office_paving', 'office_paving_dk', 'forestarena_earth', 'borders_cliff_moss'}
def rise(x, z):
    """How high a street is here."""
    return np.clip((z - SOUTH[0] + .5) / 16, 0, 4) * np.clip((EAST[1] - x + .5) / 64, 0, 1)
def grain(W, D, s, k): return cv2.resize(np.random.default_rng(k).random((W // s + 3, D // s + 3)).astype(np.float32), (D, W), interpolation=cv2.INTER_CUBIC)
def smooth(known, val):
    """The smoothest land through every height that's known."""
    if min(known.shape) > 24:
        a, b = known.shape; A, B = (a + 1) // 2, (b + 1) // 2; k = np.zeros((A * 2, B * 2)); v = np.zeros((A * 2, B * 2)); k[:a, :b] = known; v[:a, :b] = val * known
        n = k.reshape(A, 2, B, 2).sum((1, 3)); m = v.reshape(A, 2, B, 2).sum((1, 3)); u = np.repeat(np.repeat(smooth(n > 0, np.where(n > 0, m / np.maximum(n, 1), 0)), 2, 0), 2, 1)[:a, :b]
    else: u = np.full(known.shape, val[known].mean() if known.any() else 0.)
    u = np.where(known, val, u)
    for _ in range(60): q = np.pad(u, 1, mode='edge'); u = np.where(known, val, (q[:-2, 1:-1] + q[2:, 1:-1] + q[1:-1, :-2] + q[1:-1, 2:]) / 4)
    return u
def lowest(p):
    """Each column of a place: the lowest block of it, and how high it's solid up from there."""
    h = Plan('_'); memo = {}; out = {}; cols = {}
    def tall(b):
        if b not in memo: h.at = {(0, 0, 0): b}; memo[b] = .8 if b[0] == 'water' else 0 if b[0].startswith(('leaf_', 'bark')) else h.tall((0, 0, 0))
        return memo[b]
    for (x, y, z), b in p.at.items(): cols.setdefault((x, z), {})[y] = b
    for c, col in cols.items():
        y = min(col); lo = y
        while y in col and tall(col[y]) > .9: y += 1
        out[c] = lo, min(32, y - 1 + (tall(col[y]) if y in col and tall(col[y]) > .2 and kind(col[y][0]) == 'prop' and '_l' in col[y][0] else 0))
    return out
def turned(x, z, t):
    for _ in range(t): x, z = -z, x
    return x, z
ARMED = re.compile('(' + '|'.join(sorted(kit.ARMS, key=len, reverse=True)) + ')_([nesw]+)$'); REAL = dict(y='nesw', x='dsun', z='dwue')
def arms(n, f, t):
    """A tube others run into, turned with its building: its arms are in its name, so the name changes (CityPlan.turnArms does the same)."""
    m = ARMED.match(n) if t and f in REAL else None
    if not m: return n
    now = REAL[f if t % 2 == 0 or f == 'y' else 'xz'['zx'.index(f)]]; on = {now.index(w if w in 'du' else 'nesw'[('nesw'.index(w) + t) % 4]) for w in (REAL[f]['nesw'.index(c)] for c in m[2])}
    return f'{m[1]}_' + ''.join('nesw'[i] for i in sorted(on))
class Town:
    """All of it together: how much of each block's space is filled (sixteenths), and what's there."""
    def __init__(self):
        self.lo = -8; self.f = np.zeros((X1 - X0, 80, Z1 - Z0), np.uint8); self.of = np.full((X1 - X0, Z1 - Z0), -1, np.int16); self.at = {}
    def add(self, p, x0, z0, t, i=None, y0=0):
        for (x, y, z), (n, f, h) in p.at.items():
            a, b = turned(x, z, t); a += x0; b += z0
            f2 = f if f == 'y' else (f if t % 2 == 0 else 'xz'['zx'.index(f)]) if f in plan.ALONG else SIDES[(plan.TURN[f] + t) % 4]
            self.at[a, y + y0, b] = (arms(n, f, t), f2, h)
            if i is not None: self.of[a - X0, b - Z0] = i
def LAMP(p, x, z, f, g):
    [p.set(x, y + g, z, 'pole') for y in range(1, 5)]; p.set(x, 5 + g, z, 'street_lamp', f)
def layer(p, x, z, h, n, f='north'):
    """The top of the ground here, to the nearest quarter: n if it comes in quarters, or whole."""
    q = int(round(h * 4)); y, r = q // 4, q % 4
    if r and f'{n}_l{r}' in kit.BLOCKS: p.set(x, y + 1, z, f'{n}_l{r}'); return y
    if r: y = int(round(h))
    p.set(x, y, z, n, f); return y
LOW = ('dojo_lake',) # (water, well below the road: the pavement stays up where it is, on its wall)
dry = [] # (strips of what lies lower than the bare ground: x, from, to)
def meet(road, pave, own, L, flat, top):
    """The pavement's own lie: worked out at the corners of its blocks, so it's all one piece. At the kerb a corner is as high as the street, where a place begins
    it's as high as the place's ground, and in between it's the smoothest there is. Something stood on that ground (a barrel, a post) is still ground under it: as
    high as what's either side. Where what's beyond is a wall, or a whole storey off, it's left alone. Gives how much each block is off its street, and the corners."""
    walk = pave & ~own; W, D = L.shape; wide = lambda m, n: cv2.dilate(m.astype(np.uint8), np.ones((n, n), np.uint8)).astype(bool)
    rim = own & wide(walk, 3); hold = flat & rim & (np.abs(top - L) <= 2.3); high = np.where(hold, top, 0.); known = hold.astype(float)
    for _ in range(3): # along the edge, over whatever's stood on it
        a, b = cv2.blur(known, (3, 3)) * 9, cv2.blur(high * known, (3, 3)) * 9; new = rim & (known == 0) & (a > 0) & (np.abs(b / np.maximum(a, 1) - L) <= 2.3) & (wide(hold, 7)) & (top >= b / np.maximum(a, 1) - .3); high = np.where(new, b / np.maximum(a, 1), high); known = np.where(new, 1., known)
    near = road | wide(road, 3) & walk; cells = lambda m: np.stack([np.pad(m, 1)[:-1, :-1], np.pad(m, 1)[1:, :-1], np.pad(m, 1)[:-1, 1:], np.pad(m, 1)[1:, 1:]]) # (the four blocks round each corner)
    mean = lambda v, m: (cells(v * m).sum(0) / np.maximum(cells(m.astype(float)).sum(0), 1), cells(m.astype(float)).sum(0) > 0)
    at_kerb = mean(L, near)[1]; place, at_place = mean(high, known > 0); own_L, free = mean(L, walk); fixed = (at_kerb | at_place) & free
    lift = np.where(at_place & ~at_kerb & free, place - own_L, 0.); c = lift.copy(); M = free.astype(float)
    for _ in range(700):
        q, m = np.pad(c * M, 1), np.pad(M, 1); n = m[:-2, 1:-1] + m[2:, 1:-1] + m[1:-1, :-2] + m[1:-1, 2:]
        c = np.where(fixed, lift, np.where(free, (q[:-2, 1:-1] + q[2:, 1:-1] + q[1:-1, :-2] + q[1:-1, 2:]) / np.maximum(n, 1), 0))
    loose = free & ~fixed
    for _ in range(12): # nowhere steeper than two in five: where a yard starts all at once beside a post, the rise to it begins sooner, and isn't a lump
        q = np.pad(np.where(free, c, -99), 1, constant_values=-99); up = np.maximum.reduce([q[:-2, 1:-1], q[2:, 1:-1], q[1:-1, :-2], q[1:-1, 2:]]); c = np.where(loose & (c > .02), np.maximum(c, up - .4), c)
    for _ in range(4): q, m = np.pad(c * M, 1), np.pad(M, 1); n = m[:-2, 1:-1] + m[2:, 1:-1] + m[1:-1, :-2] + m[1:-1, 2:]; c = np.where(loose & (c > .02), .5 * c + .5 * (q[:-2, 1:-1] + q[2:, 1:-1] + q[1:-1, :-2] + q[1:-1, 2:]) / np.maximum(n, 1), c)
    four = np.stack([c[:-1, :-1], c[:-1, 1:], c[1:, 1:], c[1:, :-1]]); C = four.mean(0); return np.where(walk & (np.abs(four).max(0) > .03), np.where(C == 0, 1e-6, C), 0.), c + own_L
def slopes(road, pave, own, C, corner):
    """How high each corner of every tilted piece of pavement is, so that it's seen as one smooth slope (client.SlopeView)."""
    out = [f'{i + X0} {j + Z0} ' + ' '.join(str(int(round(float(corner[i + a, j + b]) * 100))) for a, b in ((0, 0), (0, 1), (1, 1), (1, 0))) for i, j in zip(*np.nonzero(pave & ~own & (C != 0)))]
    (kit.RES / 'city/town_slopes.txt').write_text('\n'.join(out) + '\n', encoding='utf8', newline='\n'); print('slopes:', len(out))
def ground(own, base, edge, bare, flat, top):
    """Streets, yards and hills: everything between the places."""
    p = Plan('town_ground'); W, D = X1 - X0, Z1 - Z0; road = np.zeros((W, D), bool); XX, ZZ = np.meshgrid(np.arange(X0, X1), np.arange(Z0, Z1), indexing='ij')
    for a, b, c in EW: road[a - X0:b + 1 - X0, c - 6 - Z0:c + 7 - Z0] = True
    for a, b, c in NS: road[c - 6 - X0:c + 7 - X0, a - Z0:b + 1 - Z0] = True
    pave = cv2.dilate(road.astype(np.uint8), np.ones((13, 13), np.uint8)).astype(bool) & ~road; L = rise(XX, ZZ); C, corner = meet(road, pave, own, L, flat, top); tilt = C != 0; slopes(road, pave, own, C, corner)
    pad = np.pad(np.where(own, np.minimum(top, base + 9), np.where(road | pave, L + C, 99)), 1, constant_values=99); beside = np.minimum.reduce([pad[:-2, 1:-1], pad[2:, 1:-1], pad[1:-1, :-2], pad[1:-1, 2:]]) # (the lowest thing next to each block)
    def under(x, z, y):
        """What holds a street up where there's a drop beside it: stone, all the way down."""
        lo = beside[x - X0, z - Z0]
        if lo < y - .6: [p.set(x, k, z, 'ishigaki') for k in range(max(-6, int(math.floor(lo))), y)]
    def slope(x, z):
        """Which way's up along a street here, and the sixteenth it starts from; or nothing, where it's level."""
        if SOUTH[0] <= z <= SOUTH[1] and x < EAST[0]: return 'south', z - SOUTH[0]
        if EAST[0] <= x <= EAST[1] and z > SOUTH[1]: return 'west', EAST[1] - x
    def street(x, z, n, f, side=None):
        s = slope(x, z)
        if not s: y = int(round(float(rise(x, z)))); p.set(x, y, z, n, f); under(x, z, y); return
        up, k = s; n = {'kerb': 'kerb_a' if side == {'south': 'east', 'west': 'south'}[up] else 'kerb_b'}.get(n, n)
        [p.set(x, y, z, 'soil') for y in range(max(0, k // 16 - 1), k // 16 + 1)]; p.set(x, k // 16 + 1, z, f'{n}_u{k % 16}', up); under(x, z, k // 16 + 1)
    for i, j in zip(*np.nonzero(road)):
        x, z = i + X0, j + Z0; ew = next((c for a, b, c in EW if a <= x <= b and abs(z - c) <= 6), None); ns = next((c for a, b, c in NS if a <= z <= b and abs(x - c) <= 6), None); n, f = 'asphalt', 'north'
        if ns is None and ew is not None:
            near = min(abs(x - c) for c, q in NODES if q == ew)
            if 8 <= near <= 11: n, f = ('crosswalk', 'east') if abs(z - ew) <= 5 else ('asphalt', f)
            elif abs(z - ew) == 6: n = 'drain_grate'
            elif z == ew and x % 5 < 3: n, f = 'road_line', 'east'
        elif ew is None:
            near = min(abs(z - c) for q, c in NODES if q == ns)
            if 8 <= near <= 11: n, f = ('crosswalk', 'north') if abs(x - ns) <= 5 else ('asphalt', f)
            elif abs(x - ns) == 6: n, f = 'drain_grate', 'east'
            elif x == ns and z % 5 < 3: n, f = 'road_line', 'north'
        street(x, z, n, f)
    dist = np.hypot(np.maximum(0, np.maximum(HEART[0] - XX, XX - HEART[2])), np.maximum(0, np.maximum(HEART[1] - ZZ, ZZ - HEART[3]))); heat = np.clip(1 - dist / 55, 0, 1); worn = heat + .7 * (grain(W, D, 11, 3) - .5) + .3 * (grain(W, D, 4, 4) - .5)
    side = lambda i, j: next((s for s, (a, b) in STEP.items() if 0 <= i + a < W and 0 <= j + b < D and road[i + a, j + b]), None)
    for i, j in zip(*np.nonzero(pave & ~own)):
        x, z = i + X0, j + Z0; f = side(i, j)
        if tilt[i, j]: y = layer(p, x, z, float(L[i, j] + C[i, j]), 'paving'); e = y + ((x, y + 1, z) in p.at); [p.set(x, k, z, 'soil') for k in range(y - 1, e)]; under(x, z, e); e > y and corner[i:i + 2, j:j + 2].min() < y and p.set(x, y, z, 'paving'); continue # (what holds a piece of it up, where a corner of that dips lower: of the same, so it's cut to the slope too)
        n = 'kerb' if f else 'concrete' if worn[i, j] > .78 and not slope(x, z) else 'paving'; street(x, z, n, f or 'north', f)
    for x in range(264, 271): # the forest road comes through the pavement
        for z in range(224, 230): p.set(x, 4, z, 'asphalt')
    # the lie of the land
    built = np.zeros((W, D), bool)
    for a, b, c, d in TOWN: built[a - X0:c - X0, b - Z0:d - Z0] = True
    sea = np.zeros((W, D), bool); sea[SEA[0] - X0:SEA[2] + 1 - X0, SEA[1] - Z0:SEA[3] - Z0] = True; street_ = road | pave
    rest = ~(own | street_ | sea); trail = np.zeros((D, W), np.uint8); [cv2.polylines(trail, [np.array([(a - X0, b - Z0) for a, b in t], np.int32)], False, 1, 4) for t in TRAILS]; trail = trail.T.astype(bool) & rest; wild = rest & ~built & ~trail; known = ~rest; val = np.where(own, edge, np.where(street_, L + C, 0.)); path = np.zeros((W, D), bool); path[280 - X0:336 - X0, 117 - Z0:124 - Z0] = True; path &= rest
    land = smooth(known, val); far = cv2.distanceTransform(wild.astype(np.uint8), cv2.DIST_L2, 5)
    land += np.where(wild, np.clip(far - 2, 0, 40) * .5 * (.5 + .8 * grain(W, D, 23, 1)) + np.clip((far - 3) / 6, 0, 1) * 1.8 * grain(W, D, 7, 2), 0); land = np.clip(np.where(rest, land, val), -3, 34)
    # and it ends: hills come down to a shore, in and out, and the sea goes on from there
    shore = cv2.distanceTransform(np.pad((~sea).astype(np.uint8), 1), cv2.DIST_L2, 5)[1:-1, 1:-1]; t = np.clip((shore - 5 + 22 * (grain(W, D, 29, 41) - .5) + 7 * (grain(W, D, 9, 42) - .5)) / 34, 0, 1); t = 1 - (1 - t * t * (3 - 2 * t)) * np.clip(far / 7, 0, 1)
    land = np.where(wild, np.maximum(-3.4, land * t - 3.4 * (1 - t) + 1.2 * (grain(W, D, 5, 43) - .5) * (1 - t)), land); wet = wild & (land < -1.6); land = np.where(wet, np.round(np.minimum(land, -3)), land)
    q = np.round(land * 4) / 4; pad = np.pad(np.where(own, base, q), 1, mode='edge'); low = np.minimum.reduce([pad[:-2, 1:-1], pad[2:, 1:-1], pad[1:-1, :-2], pad[1:-1, 2:]]); steep = q - low
    near = cv2.distanceTransform((~own).astype(np.uint8), cv2.DIST_L2, 5); room = cv2.distanceTransform((rest & ~path).astype(np.uint8), cv2.DIST_L2, 5); n1, n2 = grain(W, D, 5, 6), grain(W, D, 13, 8); seaside = np.clip((XX - 372) / 14, 0, 1)
    for x in range(X0, X1): # (the bare ground there is before any of this is cleared from over what lies lower)
        for j in np.nonzero(wild[x - X0] & (q[x - X0] < 0))[0]:
            if not dry or dry[-1][0] != x or dry[-1][2] != j - 1: dry.append([x, j, j])
            else: dry[-1][2] = j
    for i, j in zip(*np.nonzero(rest)):
        if wet[i, j]:
            x, z, y = i + X0, j + Z0, int(q[i, j]); p.set(x, y, z, 'borders_sand_wet' if H(x // 3, z // 3, 44) < .7 else 'borders_sand'); [p.set(x, k, z, 'water') for k in range(y + 1, -1)]; continue
        x, z, h = i + X0, j + Z0, float(q[i, j]); v = worn[i, j]; w = n1[i, j] - .5
        if wild[i, j] and h < 1.4 + 1.6 * w and t[i, j] < .75: n = 'borders_sand_wet' if h < -1 else 'borders_sand'
        elif trail[i, j]: n = 'soil' if w > .12 else 'gravel'
        elif path[i, j]: n = 'flagstone' if 118 <= z <= 122 or w > .1 else 'gravel'
        elif wild[i, j]: n = 'gravel' if far[i, j] < 2.5 + 3 * w and heat[i, j] > .2 else 'soil' if n2[i, j] + .4 * w > .92 else 'turf'
        elif v > .72: n = 'concrete_dark' if n2[i, j] + .8 * w > .8 else 'concrete'
        elif v > .42: n = 'concrete' if n2[i, j] + .5 * w > .6 else 'paving'
        elif room[i, j] > 3.2 + 2 * w: n = 'turf'
        else: n = 'gravel' if n2[i, j] + .5 * w > .42 else 'paving'
        if steep[i, j] > 1.6 and n != 'turf': n = 'gravel'
        y = layer(p, x, z, h, n); body = 'ishigaki' if steep[i, j] > .9 and not wild[i, j] else 'rock' if steep[i, j] > 2.2 else 'soil'
        for k in range(max(-2, int(math.floor(low[i, j])) - 1), y + (1 if (x, y + 1, z) in p.at else 0)): p.set(x, k, z, 'borders_cliff_moss' if body == 'rock' and H(x, k, z) < .4 else body)
    # what a place stands on, where it's above the ground beside it
    for i, j in zip(*np.nonzero(own & (base > 0))):
        x, z = i + X0, j + Z0; out = not own[max(0, i - 1):i + 2, max(0, j - 1):j + 2].all()
        for y in range(0, int(base[i, j])): p.set(x, y, z, 'ishigaki' if out else 'soil')
    # and under whatever only leans out from one, a lamp or a machine by the wall: the ground beside it, carried on
    for (x, z), y in bare.items(): p.set(x, y, z, 'paving')
    # what grows
    trees = 0; top = lambda i, j: int(math.floor(q[i, j])) + (1 if q[i, j] % 1 else 0)
    for i in range(4, W - 8, 5):
        for j in range(4, D - 8, 5):
            a, b = i + int(3 * H(i, j, 1)), j + int(3 * H(i, j, 2))
            if not wild[a, b] or far[a, b] < 4.5 or H(i, j, 3) < .2 or q[a, b] < 2.2: continue
            x, z, y = a + X0, b + Z0, top(a, b); trees += 1
            if far[a, b] < 9 and H(i, j, 6) < .55: # broad-leaved at the edge of the wood, cedars further in
                h = 4 + int(3 * H(i, j, 4)); p.box(x, y, z, x, y + h, z, 'bark'); [p.blob(x + c, y + h + d, z + e, 2.4, 'leaf_sakura' if H(i, j, 5) < .25 else 'leaf_green', seed=i + c) for c, d, e in ((0, 1, 0), (1, 0, 1), (-1, 0, -1))]; continue
            h = 9 + int(7 * H(i, j, 4)); p.box(x, y, z, x, y + h, z, 'borders_cedar'); k0 = int(h * .4)
            for y1 in range(k0, h + 3):
                u = (y1 - k0) / (h + 3 - k0); r = 2.6 * (1 - u) ** .8 * (.72 + .28 * (y1 % 3)) + .35
                for c in range(-3, 4):
                    for d in range(-3, 4):
                        g = math.hypot(c, d) + .5 * H(x + c, y1, z + d); I, J = min(W - 1, max(0, a + c)), min(D - 1, max(0, b + d))
                        if r - 1.4 < g < r + .3 and not own[I, J] and y + y1 > q[I, J] + 1 and (x + c, y + y1, z + d) not in p.at: p.set(x + c, y + y1, z + d, 'leaf_pine')
    for i in range(3, W - 3):
        for j in range(3, D - 3):
            if not rest[i, j] or wild[i, j] or trail[i, j] or path[i, j] or room[i, j] < 3.6 or worn[i, j] > .42 or H(i, j, 11) < .5 or i % 6 != int(3 * H(j // 6, 1)) or j % 6 != int(3 * H(i // 6, 2)): continue
            x, z, y = i + X0, j + Z0, top(i, j); h = 4 + int(3 * H(i, j)); p.box(x, y, z, x, y + h, z, 'bark'); [p.blob(x + a, y + h + b, z + c, 2.2, 'leaf_sakura' if H(i, j, 5) < .4 else 'leaf_green', seed=i + a) for a, b, c in ((0, 1, 0), (1, 0, 1), (-1, 0, -1))]
    # the sea goes on
    for i, j in zip(*np.nonzero(sea & ~own)): x, z = i + X0, j + Z0; p.set(x, -4, z, 'borders_sand_wet'); p.set(x, -3, z, 'water'); p.set(x, -2, z, 'water')
    # rocks off the shore, and along it
    for k in range(70):
        i, j = 6 + int((W - 12) * H(k, 1, 45)), 6 + int((D - 12) * H(k, 2, 45)); r = 1.2 + 2.6 * H(k, 3, 45) ** 2
        if not (wet[i, j] or wild[i, j] and q[i, j] < 1) or far[i, j] < 9: continue
        for a in range(-4, 5):
            for b in range(-4, 5):
                h = r * 1.5 * (1 - math.hypot(a, b) / (r + .4)) + .8 * H(i + a, j + b, 46)
                if math.hypot(a, b) < r and wild[i + a, j + b]: [p.set(i + a + X0, y, j + b + Z0, 'borders_cliff_moss' if H(a, y, b, k) < .3 and y > -1 else 'rock') for y in range(int(q[i, j]), int(round(-1 + h)))]
    # light all the way along, every fourteen, on the kerb side of the pavement
    lamps = 0; up = []
    for i, j in zip(*np.nonzero(pave & ~own)):
        x, z = i + X0, j + Z0; f = side(i, j)
        if not f or tilt[i, j]: continue
        s = slope(x, z); g = int(round(L[i, j])) if s else int(math.floor(L[i, j]))
        if s: # (on a climb, only where the pavement's level with a whole block: anywhere else its foot would be in a hole)
            if abs(L[i, j] - g) > .04 or any(abs(a - x) + abs(b - z) < 8 for a, b in up): continue
            up.append((x, z)); p.at.pop((x, g + 1, z), None); p.set(x, g, z, 'paving')
        elif (x if f in ('north', 'south') else z) % 14 != 5: continue
        LAMP(p, x, z, f, g); lamps += 1
    print('town_ground:', len(p.at), 'blocks,', trees, 'trees,', lamps, 'street lamps; the land from', float(q[rest].min()), 'to', float(q[rest].max())); return p, road, pave, dict(q=np.where(own, edge, q), rest=rest & ~path & ~trail, wild=wild, worn=worn, room=room)
STUFF = ('vend', 'vend_blue', 'old_vend', 'crate_stack', 'crate_y_stack', 'trash', 'trash', 'bin', 'bike', 'bike_blue', 'drum', 'tyres', 'plant_2', 'home_crates', 'home_umbrellas', 'bin', 'crate', 'meters')
def alleys(T, p, G, own):
    """What gathers down a back alley, along the walls of it, thick in the heart of town and thin further out; and pipes across overhead, to swing along."""
    full = lambda c: (b := T.at.get(c)) is not None and kind(b[0]) in ('cube', 'turn') and not b[0].startswith(('leaf_', 'bark')); n = m = 0; q = G['q']; W, D = q.shape; hung = []
    def stack(x, z, a, b, v):
        """In stacks, three side by side and then a clear run of six, down one wall of the way and never both: always a way through, and room to come down past anything gone over."""
        u, o = (z, x) if a else (x, z); return u % 9 < 3 and H(u // 9, o, 22) < .85 * v and (a + b > 0) == (H(u // 45, o // 12 if not a else x // 12, 26) < .5)
    for i, j in sorted(zip(*np.nonzero(G['rest'] & ~G['wild'])), key=lambda c: H(*c, 21)):
        x, z = i + X0, j + Z0
        if not (2 < i < W - 12 and 2 < j < D - 12) or q[i, j] % 1: continue
        y = int(q[i, j]) + 1; v = G['worn'][i, j]
        for f, (a, b) in STEP.items(): # its back to a wall, room to get by in front
            if own[i - a, j - b] and full((x - a, y, z - b)) and full((x - a, y + 1, z - b)) and all((x + a * k, y + e, z + b * k) not in p.at and (x + a * k, y + e, z + b * k) not in T.at for k in range(5) for e in (0, 1)) and stack(x, z, a, b, v):
                p.set(x, y, z, STUFF[int(len(STUFF) * H(x, z, 23))], f); n += 1; break
        for (a, b), ax in (((1, 0), 'x'), ((0, 1), 'z')):
            if v < .45 or not own[i - a, j - b] or H(x, z, 24) < .4: continue
            w = next((k for k in range(1, 12) if own[i + a * k, j + b * k]), None); h = y + 4 + int(4 * H(x // 9, z // 9, 25))
            if w and 3 <= w <= 9 and full((x - a, h, z - b)) and full((x + a * w, h, z + b * w)) and all((x + a * k, h + e, z + b * k) not in T.at for k in range(w) for e in (-1, 0, 1)) and not any(abs(x - c) + abs(z - d) < 6 for c, d in hung):
                hung.append((x, z)); m += 1; [p.set(x + a * k, h, z + b * k, 'bar_steel', ax) for k in range(w)]
    print('alleys:', n, 'things along them,', m, 'pipes across')
def seams(T, G, own, road):
    """What the ground's laid with, carried over from each place into the next (and into the land between) by a few blocks, so there's never a line."""
    p = Plan('town_seams'); q = G['q']; W, D = q.shape; ident = np.where(own, T.of, -1); s = {}
    def top(i, j):
        if (i, j) not in s:
            x, z = i + X0, j + Z0; y = int(math.ceil(q[i, j] - 1e-6)); r = None
            for k in (y + 1, y, y - 1):
                b = T.at.get((x, k, z)); n = b and (b[0][:-3] if b[0][-3:-1] == '_l' else b[0])
                if n in PLAIN and not any((c := T.at.get((x, k + e, z))) and kind(c[0]) != 'prop' for e in range(1, 9)): r = k, n, b[0][len(n):]; break
            s[i, j] = r
        return s[i, j]
    edge = np.zeros((W, D), np.uint8); edge[1:] |= ident[1:] != ident[:-1]; edge[:, 1:] |= ident[:, 1:] != ident[:, :-1]; close = cv2.distanceTransform((1 - edge).astype(np.uint8), cv2.DIST_L2, 5); a1, a2, b1, b2 = (grain(W, D, g, k) - .5 for g, k in ((6, 31), (6, 32), (2, 33), (2, 34)))
    for i, j in zip(*np.nonzero(close < 7)):
        if road[i, j] or not 9 < i < W - 9 or not 9 < j < D - 9: continue
        k = 1 - close[i, j] / 8; c = (int(round(i + (a1[i, j] * 16 + b1[i, j] * 6) * k)), int(round(j + (a2[i, j] * 16 + b2[i, j] * 6) * k)))
        if abs(c[0] - i) > 8 or abs(c[1] - j) > 8 or road[c]: continue
        here, there = top(i, j), top(*c)
        if not here or not there or here[1] == there[1]: continue
        n = there[1] + here[2]
        if n in kit.BLOCKS: p.set(i + X0, here[0], j + Z0, n)
    # where the railway's bank is cut across beside the station: faced with brick, not left as earth
    full = lambda c: (b := T.at.get(c)) is not None and (kind(b[0]) in ('cube', 'turn'))
    for x, o in ((127, 128), (228, 227)):
        for z in range(-62, -26):
            top = max((y for y in range(0, 12) if full((x, y, z))), default=0)
            for y in range(0, top): # (what's on the very top stays what it is)
                if full((x, y, z)) and not full((o, y, z)): p.set(x, y, z, 'borders_brick' if y < 7 else 'borders_frame')
    print('town_seams:', len(p.at), 'blocks of one place in the next'); return p
def lanes():
    """Driven on the left. Each street in pieces from crossing to crossing, and the ways across each."""
    up = lambda x, z: 1 + float(rise(math.floor(x), math.floor(z)))
    out = ['# every street in town (town.py writes this): driven on the left', 'instead street_asahina']; V = .3; add = lambda name, pts: out.append(f'lane {name} {V} ' + ' '.join(f'{x:.1f},{up(x, z):.2f},{z:.1f}' for x, z in pts))
    ways = {'e': (1, 0), 'w': (-1, 0), 's': (0, 1), 'n': (0, -1)}; left = lambda d: (d[1], -d[0]); R = 8; arms = {i: {} for i in range(len(NODES))}
    edge = lambda cx, cz, d, side: (cx + .5 + d[0] * R * side + left(d)[0] * 3, cz + .5 + d[1] * R * side + left(d)[1] * 3)
    for a, b in LINKS:
        k = 'e' if NODES[a][1] == NODES[b][1] else 's'; arms[a][k] = b; arms[b]['w' if k == 'e' else 'n'] = a
    for i, (x, z) in enumerate(NODES):
        for k, to in arms[i].items(): # away along k, to the next crossing
            d = ways[k]; a, b = edge(x, z, d, 1), edge(*NODES[to], d, -1); n = max(1, int(math.dist(a, b) // 8)); add(f'{k}{i}', [(a[0] + (b[0] - a[0]) * t / n, a[1] + (b[1] - a[1]) * t / n) for t in range(n + 1)])
        for k in ways: # coming in, headed k
            back = {'e': 'w', 'w': 'e', 'n': 's', 's': 'n'}[k]
            if back not in arms[i]: continue
            for o in set(arms[i]) - {back}:
                a, b = edge(x, z, ways[k], -1), edge(x, z, ways[o], 1); d = ways[k]
                if o == k: add(f'x{k}{o}{i}', [a, b]); continue
                c = (b[0], a[1]) if d[0] else (a[0], b[1]); add(f'x{k}{o}{i}', [(a[0] * (1 - t) ** 2 + 2 * c[0] * t * (1 - t) + b[0] * t * t, a[1] * (1 - t) ** 2 + 2 * c[1] * t * (1 - t) + b[1] * t * t) for t in (0, .1, .25, .4, .55, .7, .85, .95, 1)])
        for k in arms[i]:
            d = ways[k]; u = sorted((x + d[0] * 8, x + d[0] * 11)) if d[0] else (x - 6, x + 6); v = sorted((z + d[1] * 8, z + d[1] * 11)) if d[1] else (z - 6, z + 6); out.append(f'cross {u[0]} {v[0]} {u[1] + 1} {v[1] + 1} {up(x, z):.0f}')
    (kit.RES / 'city/town_ground.lanes').write_text('\n'.join(out) + '\n', encoding='utf8', newline='\n'); print('lanes:', sum(l.startswith('lane') for l in out))
def open_(p, a, b, hi):
    """Walked on, and not the foot of something."""
    y = int(math.ceil(hi)); c = p.at.get((a, y, b)) or p.at.get((a, y - 1, b)); return c is not None and re.sub(r'_(l|u)\d+$', '', c[0]) in PLAIN
def assemble():
    T = Town(); W, D = X1 - X0, Z1 - Z0; own = np.zeros((W, D), bool); base = np.zeros((W, D)); edge = np.zeros((W, D)); P = {n: load(n) for n in {q[0] for q in PLACES}}; low = {n: lowest(p) for n, p in P.items()}; hit = {}; clear = []; bare = {}; flat = np.zeros((W, D), bool); top = np.zeros((W, D))
    for i, (n, x, z, t, y) in enumerate(PLACES):
        tops = np.full((W, D), np.nan, np.float32); deep = []
        for (a, b), (lo, hi) in low[n].items():
            c = turned(a, b, t); u, v = c[0] + x - X0, c[1] + z - Z0
            if not (0 <= u < W and 0 <= v < D): raise SystemExit(f'{n} runs off the map at {c}')
            if own[u, v]: hit.setdefault((PLACES[int(T.of[u, v])][0], n), []).append((u + X0, v + Z0)); continue
            own[u, v] = True; T.of[u, v] = i; top[u, v] = y + hi; flat[u, v] = lo <= 0 and abs(hi) < .3 if n not in CLIMBS else lo <= 0 and open_(P[n], a, b, hi); base[u, v] = y + min(lo, 0); tops[u, v] = y + (hi if n in CLIMBS else 0)
            if lo > 0: bare[u + X0, v + Z0] = y
            if y + hi < 0: deep.append((u + X0, v + Z0, y + lo))
        m = ~np.isnan(tops); k = np.where(m, tops, 0).astype(np.float32)
        if n in CLIMBS: u, v = np.nonzero(m); s = (slice(u.min(), u.max() + 1), slice(v.min(), v.max() + 1)); k[s] = cv2.medianBlur(k[s].copy(), 5)
        edge[m] = k[m]
        if deep: clear.append(f'clear {min(c[0] for c in deep)} {min(c[2] for c in deep)} {min(c[1] for c in deep)} {max(c[0] for c in deep)} 0 {max(c[1] for c in deep)}')
    for k, v in hit.items(): print('OVERLAP', *k, len(v), min(v), max(v))
    edge[128 - X0:134 - X0, -62 - Z0:-48 - Z0] = 11 # (the hill comes up behind the tunnel's mouth and over it)
    T.gh = edge; return T, own, P, base, edge, clear, bare, flat, top
if __name__ == '__main__':
    T, own, P, base, edge, clear, bare, flat, top = assemble(); flat &= ~np.isin(T.of, [i for i, q in enumerate(PLACES) if q[0] in LOW]); g, road, pave, G = ground(own, base, edge, bare, flat, top); lanes(); T.gh = G['q']
    for i, (n, x, z, t, y) in enumerate(PLACES): T.add(P[n], x, z, t, i, y)
    alleys(T, g, G, own); g.save(); T.add(g, 0, 0, 0); s = seams(T, G, own, road | pave & ~own); s.save(); T.add(s, 0, 0, 0)
    rows = [f'clear {SEA[0]} -1 {SEA[1]} {SEA[2]} 0 {SEA[3]}'] + [f'clear {x} -3 {a + Z0} {x} 0 {b + Z0}' for x, a, b in dry] + ['place town_ground 0 0 0'] + clear + [f'place {n} {x} {z} {t} {y}' for n, x, z, t, y in PLACES] + [f'car {m} {c} {x} {y} {z} {yaw}' for m, c, x, y, z, yaw in PARKED] + ['place town_seams 0 0 0', 'place town_roofs 0 0 0']
    import roofs; roofs.build(T, PLACES, road, pave)
    (kit.RES / 'city/town.map').write_text('\n'.join(rows) + '\n', encoding='utf8', newline='\n')
    # from above
    top = np.full((X1 - X0, Z1 - Z0), -99); col = np.zeros((X1 - X0, Z1 - Z0, 3), np.uint8); mean = {}
    def tone(n):
        if n not in mean:
            b = kit.BLOCKS.get(n.replace('_slab', '').replace('_stairs', '')); t = b and (b['tex'][0] if 'tex' in b else (b['els'][0]['f'].get('up') or b['els'][0]['t'] or 'c:grey') if b.get('els') else None)
            if n == 'water': mean[n] = (70, 120, 170)
            elif not t: mean[n] = (128, 128, 128)
            else: a = np.asarray(kit.TEX['palette' if t.startswith('c:') else t]).astype(float); mean[n] = tuple(kit.rgb('8a7a70')) if t.startswith('c:') else tuple(a[a[..., 3] > 0][:, :3].mean(0))
        return mean[n]
    for (x, y, z), (n, *_) in T.at.items():
        if y > top[x - X0, z - Z0] and n != 'upper': top[x - X0, z - Z0] = y; col[x - X0, z - Z0] = tone(n)
    s = np.clip(1 + (top - np.roll(np.roll(top, 1, 0), 1, 1)) * .06, .6, 1.3)[..., None] * (.75 + np.clip(top, 0, 50)[..., None] * .008); im = np.clip(col * s, 0, 255).astype(np.uint8).transpose(1, 0, 2)[..., ::-1].copy()
    im = cv2.resize(im, None, fx=3, fy=3, interpolation=cv2.INTER_NEAREST); cv2.imwrite(sys.argv[1] + '/town.png', im)
