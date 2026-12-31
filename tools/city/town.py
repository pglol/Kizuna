"""Kizuna, the whole of it: every place on one map, with the streets between them.  python town.py <picture folder>
x runs east, z south, y 0 the ground. The railway's along the north, the sea along the east, hills west and south; the Proving Forest is out past the
hills to the south-east, by its own small road. Writes city/town_ground (streets, squares, hills), city/town.map (what stands where: /kata town), the lanes
cars keep to, and city/town_roofs (roofs.py: the ways over the top)."""
import math, sys
import numpy as np
import cv2
import kit, plan
from plan import Plan, load, SIDES, STEP, kind
H = kit.H
# name, where its own 0 0 stands, quarter turns. A front faces north; turned twice, south.
PLACES = [
    # the railway side
    ('border_rail', 63, -26, 2), ('station_yard', 163, -26, 2), ('border_rail', 227, -26, 2), ('border_rail', 291, -26, 2),
    # the hills, west
    ('border_ridge', -26, 0, 1), ('border_cliff', -26, 64, 1), ('border_ridge', -26, 128, 1),
    # the sea, east
    ('border_sea', 352, 63, 3), ('harbour', 352, 159, 3), ('border_sea', 352, 223, 3),
    # north ward: offices and the baths on the ring road, the neon quarter and a building site behind them on First Street
    ('bath_park', 0, 0, 0), ('office_block', 72, 0, 0), ('neon_gate', 89, 108, 2), ('building_site', 151, 108, 2),
    # north-east: the works and the dojo's lake; homes on First Street
    ('works_higashi', 181, 0, 0), ('dojo_lake', 284, 31, 0), ('home_lanes', 246, 108, 2), ('home_tiled', 269, 102, 2), ('home_modern', 298, 102, 2), ('home_corner', 318, 102, 2),
    # west ward: the main street and the mall, the canal behind them on Second Street
    ('street_asahina', 10, 134, 0), ('mall_hinata', 100, 134, 0), ('canal_side', 79, 205, 2),
    # east ward: the shrine and the slope
    ('festival', 181, 134, 0), ('old_slope', 264, 134, 0),
    # the school, south of Second Street
    ('school_grounds', 0, 231, 0), ('school_main', 9, 305, 0), ('school_wing', 82, 305, 0),
    # out of town
    ('forest_road', 230, 231, 0), ('forest_arena', 186, 387, 0)]
EW = [(-19, 345, -13), (-19, 345, 121), (-19, 345, 218)]     # streets: from, to, the middle of it
NS = [(-19, 224, -13), (-19, 224, 164), (-19, 224, 339)]
X0, Z0, X1, Z1 = -70, -66, 430, 556                          # all there is
WILD = [(-70, -66, -26, 556), (-70, -66, 430, -26), (-26, 339, 430, 556), (142, 231, 430, 556), (346, -66, 430, 0), (346, 224, 430, 556)] # hills, where nothing else stands
SEA = (386, -25, 429, 226)
def turned(x, z, t):
    for _ in range(t): x, z = -z, x
    return x, z
class Town:
    """All of it together: how much of each block's space is filled (sixteenths), and what's there."""
    def __init__(self):
        self.lo = -8; self.f = np.zeros((X1 - X0, 80, Z1 - Z0), np.uint8); self.of = np.full((X1 - X0, Z1 - Z0), -1, np.int16); self.at = {}
    def add(self, p, x0, z0, t, i=None):
        for (x, y, z), (n, f, h) in p.at.items():
            a, b = turned(x, z, t); a += x0; b += z0
            f2 = f if f == 'y' else (f if t % 2 == 0 else 'xz'['zx'.index(f)]) if f in plan.ALONG else SIDES[(plan.TURN[f] + t) % 4]
            self.at[a, y, b] = (n, f2, h)
            if i is not None: self.of[a - X0, b - Z0] = i
def LAMP(p, x, z, f):
    [p.set(x, y, z, 'pole') for y in range(1, 5)]; p.set(x, 5, z, 'street_lamp', f)
def ground(own):
    """Streets, squares and hills: everything between the places. own[x, z]: a place is there."""
    p = Plan('town_ground'); W, D = X1 - X0, Z1 - Z0; road = np.zeros((W, D), bool); I = lambda x, z: (x - X0, z - Z0)
    for a, b, c in EW: road[a - X0:b + 1 - X0, c - 6 - Z0:c + 7 - Z0] = True
    for a, b, c in NS: road[c - 6 - X0:c + 7 - X0, a - Z0:b + 1 - Z0] = True
    pave = cv2.dilate(road.astype(np.uint8), np.ones((13, 13), np.uint8)).astype(bool) & ~road
    # the streets
    for i, j in zip(*np.nonzero(road)):
        x, z = i + X0, j + Z0; ew = next((c for a, b, c in EW if a <= x <= b and abs(z - c) <= 6), None); ns = next((c for a, b, c in NS if a <= z <= b and abs(x - c) <= 6), None); n, f = 'asphalt', 'north'
        if ns is None and ew is not None:
            near = min(abs(x - c) for _, _, c in NS)
            if 8 <= near <= 11: n, f = ('crosswalk', 'east') if abs(z - ew) <= 5 else ('asphalt', f)
            elif abs(z - ew) == 6: n = 'drain_grate'
            elif z == ew and x % 5 < 3: n, f = 'road_line', 'east'
        elif ew is None:
            near = min(abs(z - c) for _, _, c in EW)
            if 8 <= near <= 11: n, f = ('crosswalk', 'north') if abs(x - ns) <= 5 else ('asphalt', f)
            elif abs(x - ns) == 6: n, f = 'drain_grate', 'east'
            elif x == ns and z % 5 < 3: n, f = 'road_line', 'north'
        p.set(x, 0, z, n, f)
    for i, j in zip(*np.nonzero(pave)):
        x, z = i + X0, j + Z0; f = next((s for s, (a, b) in STEP.items() if 0 <= i + a < W and 0 <= j + b < D and road[i + a, j + b]), None)
        p.set(x, 0, z, 'kerb' if f else 'paving', f or 'north')
    # the forest road comes through the pavement
    for x in range(247, 254):
        for z in range(225, 231): p.set(x, 0, z, 'asphalt')
    # hills: nothing at the edge of a place, and rising away from it
    wild = np.zeros((W, D), bool)
    for a, b, c, d in WILD: wild[a - X0:c - X0, b - Z0:d - Z0] = True
    sea = np.zeros((W, D), bool); sea[SEA[0] - X0:SEA[2] + 1 - X0, SEA[1] - Z0:SEA[3] - Z0] = True
    wild &= ~(own | road | pave | sea); far = cv2.distanceTransform(wild.astype(np.uint8), cv2.DIST_L2, 5)
    grain = lambda s, k: cv2.resize(np.random.default_rng(k).random((W // s + 2, D // s + 2)).astype(np.float32), (D, W), interpolation=cv2.INTER_CUBIC)
    high = np.where(wild, np.clip(far - 1.5, 0, 34) * .62 * (.55 + .75 * grain(23, 1)) + np.clip(far - 3, 0, 1) * 1.6 * grain(7, 2), 0); high = np.clip(high, 0, 24)
    q = np.round(high * 4).astype(int); full = 1 + q // 4; rest = q % 4; top = np.where(rest > 0, full, full - 1); pad = np.pad(top, 1, mode='edge'); low = np.minimum.reduce([pad[:-2, 1:-1], pad[2:, 1:-1], pad[1:-1, :-2], pad[1:-1, 2:]])
    trees = 0
    for i, j in zip(*np.nonzero(wild)):
        x, z, t = i + X0, j + Z0, int(top[i, j]); r = int(rest[i, j])
        for y in range(max(0, min(t - 1, int(low[i, j]) - 1)), t): p.set(x, y, z, 'soil' if y < t - 1 or not r else 'turf')
        p.set(x, t, z, f'turf_l{r}' if r else 'turf')
    for i in range(4, W - 8, 5):
        for j in range(4, D - 8, 5):
            a, b = i + int(3 * H(i, j, 1)), j + int(3 * H(i, j, 2))
            if not wild[a, b] or far[a, b] < 6 or H(i, j, 3) < .25: continue
            x, z, y = a + X0, b + Z0, int(top[a, b]); h = 9 + int(7 * H(i, j, 4)); trees += 1; p.box(x, y, z, x, y + h, z, 'borders_cedar'); k0 = int(h * .4)
            for y1 in range(k0, h + 3):
                u = (y1 - k0) / (h + 3 - k0); r = 2.6 * (1 - u) ** .8 * (.72 + .28 * (y1 % 3)) + .35
                for c in range(-3, 4):
                    for d in range(-3, 4):
                        g = math.hypot(c, d) + .5 * H(x + c, y1, z + d)
                        if r - 1.4 < g < r + .3 and own[min(W - 1, max(0, a + c)), min(D - 1, max(0, b + d))] == False and (x + c, y + y1, z + d) not in p.at: p.set(x + c, y + y1, z + d, 'leaf_pine')
    # the sea goes on
    for i, j in zip(*np.nonzero(sea & ~own)): x, z = i + X0, j + Z0; p.set(x, -4, z, 'borders_sand_wet'); p.set(x, -3, z, 'water'); p.set(x, -2, z, 'water')
    # between buildings: paved close to them, a garden where there's room
    rest_ = ~(own | road | pave | wild | sea); near = cv2.distanceTransform((~own).astype(np.uint8), cv2.DIST_L2, 5); open_ = cv2.distanceTransform(rest_.astype(np.uint8), cv2.DIST_L2, 5)
    for i, j in zip(*np.nonzero(rest_)):
        x, z = i + X0, j + Z0
        if x >= 340: p.set(x, 0, z, 'turf'); continue
        green = near[i, j] > 4 and open_[i, j] > 3; p.set(x, 0, z, 'turf' if green else 'paving' if near[i, j] > 2.5 else 'concrete')
        if green and open_[i, j] >= 5 and i % 9 == 4 and j % 9 == 4:
            h = 4 + int(3 * H(i, j)); p.box(x, 1, z, x, h, z, 'bark'); [p.blob(x + a, h + b, z + c, 2.4, 'leaf_sakura' if H(i, j, 5) < .4 else 'leaf_green', seed=i + a) for a, b, c in ((0, 1, 0), (1, 0, 1), (-1, 0, -1))]
        elif not green and 3.5 < near[i, j] <= 4.6 and open_[i, j] > 3 and (i + 2 * j) % 11 == 0: p.set(x, 1, z, 'bench' if H(i, j, 8) < .5 else 'plant_1', SIDES[int(4 * H(i, j, 9))])
    # light, all the way along: a lamp every fourteen, on the kerb side of the pavement
    lamps = 0
    for i, j in zip(*np.nonzero(pave & ~own)):
        x, z = i + X0, j + Z0; f = next((k for k, (a, b) in STEP.items() if 0 <= i + a < W and 0 <= j + b < D and road[i + a, j + b]), None)
        if f and (x if f in ('north', 'south') else z) % 14 == 5: LAMP(p, x, z, f); lamps += 1
    print('town_ground:', len(p.at), 'blocks,', trees, 'cedars,', lamps, 'street lamps'); return p, road, pave
def lanes():
    """Driven on the left. Each street in pieces from crossing to crossing, and the ways across each."""
    out = ['# every street in town (town.py writes this): driven on the left', 'instead street_asahina']; V = .3; n = 0; add = lambda name, pts: out.append(f'lane {name} {V} ' + ' '.join(f'{x:.1f},1,{z:.1f}' for x, z in pts))
    ways = {'e': (1, 0), 'w': (-1, 0), 's': (0, 1), 'n': (0, -1)}; left = lambda d: (d[1], -d[0]); R = 8
    edge = lambda cx, cz, d, side: (cx + .5 + d[0] * R * side + left(d)[0] * 3, cz + .5 + d[1] * R * side + left(d)[1] * 3)
    xs = [c for _, _, c in NS]; zs = [c for _, _, c in EW]
    arms = lambda i, j: {k for k, (a, b) in ways.items() if 0 <= i + a < len(xs) and 0 <= j + b < len(zs)}
    for i, x in enumerate(xs):
        for j, z in enumerate(zs):
            for k in arms(i, j): # away along k, to the next crossing
                d = ways[k]; add(f'{k}{i}{j}', [edge(x, z, d, 1), edge(xs[i + d[0]], zs[j + d[1]], d, -1)])
            for k in ways: # coming in, headed k
                back = {'e': 'w', 'w': 'e', 'n': 's', 's': 'n'}[k]
                if back not in arms(i, j): continue
                for o in arms(i, j) - {back}:
                    a, b = edge(x, z, ways[k], -1), edge(x, z, ways[o], 1); d, e = ways[k], ways[o]
                    if o == k: add(f'x{k}{o}{i}{j}', [a, b]); continue
                    c = (b[0], a[1]) if d[0] else (a[0], b[1]); add(f'x{k}{o}{i}{j}', [(a[0] * (1 - t) ** 2 + 2 * c[0] * t * (1 - t) + b[0] * t * t, a[1] * (1 - t) ** 2 + 2 * c[1] * t * (1 - t) + b[1] * t * t) for t in (0, .1, .25, .4, .55, .7, .85, .95, 1)])
            for k in arms(i, j):
                d = ways[k]; u = sorted((x + d[0] * 8, x + d[0] * 11)) if d[0] else (x - 6, x + 6); v = sorted((z + d[1] * 8, z + d[1] * 11)) if d[1] else (z - 6, z + 6); out.append(f'cross {u[0]} {v[0]} {u[1] + 1} {v[1] + 1} 1')
    (kit.RES / 'city/town_ground.lanes').write_text('\n'.join(out) + '\n', encoding='utf8', newline='\n'); print('lanes:', sum(l.startswith('lane') for l in out))
def assemble():
    T = Town(); own = np.zeros((X1 - X0, Z1 - Z0), bool); P = {n: load(n) for n in {q[0] for q in PLACES}}; seen = {}
    for i, (n, x, z, t) in enumerate(PLACES):
        for c in {turned(a, b, t) for a, y, b in P[n].at}:
            c = (c[0] + x, c[1] + z)
            if c in seen and seen[c] != i: seen.setdefault(('hit', PLACES[seen[c]][0], n), []).append(c)
            else: seen[c] = i
            if not (X0 <= c[0] < X1 and Z0 <= c[1] < Z1): raise SystemExit(f'{n} runs off the map at {c}')
            own[c[0] - X0, c[1] - Z0] = True
    for k, v in seen.items():
        if k[0] == 'hit': print('OVERLAP', k[1], k[2], len(v), min(v), max(v))
    return T, own, P
if __name__ == '__main__':
    T, own, P = assemble(); g, road, pave = ground(own); g.save(); lanes(); T.add(g, 0, 0, 0)
    for i, (n, x, z, t) in enumerate(PLACES): T.add(P[n], x, z, t, i)
    rows = ['clear 386 -1 -25 429 0 226', 'place town_ground 0 0 0'] + [f'clear {min(a, b)} {l} {min(c, d)} {max(a, b)} {h} {max(c, d)}' for a, b, c, d, l, h in ((2, 77, 185, 196, -2, 0), (386, 409, 63, 160, -1, 0))] + [f'place {n} {x} {z} {t}' for n, x, z, t in PLACES] + ['place town_roofs 0 0 0']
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
