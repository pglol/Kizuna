"""What there is to do and where: a heat map of how much each part of town matters, and how far a player ever is from the next thing.  python heat.py <picture folder>
Reads where places stand from town.py, so it's always of the town as it is. POI: place, what, kind, weight, where in the place's own blocks."""
import collections, heapq, math, sys
import numpy as np
import cv2
import town
KINDS = dict(dojo=(60, 60, 220), fight=(30, 130, 255), parkour=(60, 200, 90), shop=(230, 180, 40), home=(200, 200, 200), school=(220, 110, 200), sight=(240, 230, 120), travel=(255, 255, 255), secret=(160, 60, 160))
POI = [
    ('dojo_lake', 'Lake dojo', 'dojo', 10, 7, 9), ('dojo_kurogane', 'Kurogane gym', 'dojo', 8, 9, 6), ('dojo_shirasagi', 'Shirasagi kendo hall', 'dojo', 8, 8, 5), ('dojo_tengu', 'Tengu Slope dojo', 'dojo', 8, 12, 20), ('dojo_chikurin', 'Chikurin grove', 'dojo', 8, 1, 18),
    ('forest_arena', 'Proving Forest', 'fight', 10, 64, 60), ('building_site', 'Building site', 'fight', 7, 28, 25), ('neon_gate', 'Neon back alleys', 'fight', 8, 45, 22), ('works_higashi', 'The works', 'fight', 6, 25, 20), ('harbour', 'Harbour sheds', 'fight', 7, 45, 25), ('school_grounds', 'School yard', 'fight', 5, 60, 50),
    ('neon_gate', 'Neon roofs', 'parkour', 7, 70, 30), ('office_block', 'Office roofs', 'parkour', 7, 55, 40), ('building_site', 'Scaffold and crane', 'parkour', 6, 22, 24), ('home_lanes', 'Lane roofs', 'parkour', 5, 35, 25), ('old_slope', 'Slope and bell tower', 'parkour', 7, 30, 50), ('border_ridge', 'Ridge climb', 'parkour', 5, 32, 15), ('border_cliff', 'Falls climb', 'parkour', 5, 32, 15), ('forest_arena', 'Vines and boughs', 'parkour', 7, 90, 70), ('canal_side', 'Canal hops', 'parkour', 5, 40, 14),
    ('mall_hinata', 'Mall', 'shop', 8, 23, 15), ('street_asahina', 'Main street', 'shop', 8, 20, 8), ('canal_side', 'Canal shops', 'shop', 5, 55, 28), ('bath_park', 'Bathhouse and park', 'shop', 5, 20, 20), ('festival', 'Festival stalls', 'shop', 6, 30, 20), ('neon_gate', 'Bars and arcade', 'shop', 5, 20, 10),
    ('school_main', 'School', 'school', 9, 35, 15), ('school_wing', 'Clubs', 'school', 5, 30, 12), ('home_lanes', 'Home lanes', 'home', 3, 50, 35), ('home_fuji', 'School row', 'home', 3, 5, 5), ('home_sora', 'East row', 'home', 3, 5, 5), ('home_modern', 'North row', 'home', 3, 9, 5),
    ('school_corner', 'Street court', 'fight', 5, 12, 20), ('school_corner', 'Sweet shop', 'shop', 4, 35, 8), ('station_yard', 'Station', 'travel', 8, 50, 10), ('festival', 'Shrine', 'sight', 5, 34, 52), ('border_sea', 'Beach', 'sight', 3, 32, 15), ('forest_road', 'Tea hills road', 'sight', 3, 20, 80), ('office_block', 'Office basement', 'secret', 3, 15, 28), ('works_higashi', 'Behind the works', 'secret', 2, 45, 35)]
def spots():
    out = []
    for place, what, k, w, a, b in POI:
        for n, x, z, t, y in town.PLACES:
            if n == place: c = town.turned(a, b, t); out.append((what, k, w, x + c[0], z + c[1]))
    return out
def walk(S):
    """Seconds, at a run (6 a second), along the streets from one thing to the next nearest; and from any bit of street to the nearest."""
    got = []
    for i, (n, k, w, x, z) in enumerate(S): d = sorted((math.hypot(x - q[3], z - q[4]) * 1.25 / 6, q[0]) for j, q in enumerate(S) if j != i and q[0] != n); got.append((n, k, w, d[0], d[2]))
    return got
def main(out):
    S = spots(); W, D = town.X1 - town.X0, town.Z1 - town.Z0; XX, ZZ = np.meshgrid(np.arange(town.X0, town.X1), np.arange(town.Z0, town.Z1), indexing='ij'); heat = np.zeros((W, D))
    for _, k, w, x, z in S: heat += w * np.exp(-((XX - x) ** 2 + (ZZ - z) ** 2) / (2 * 24 ** 2))
    base = cv2.imread(out + '/town.png'); h = cv2.resize((np.clip(heat / 22, 0, 1).T * 255).astype(np.uint8), (base.shape[1], base.shape[0])); im = cv2.addWeighted(cv2.cvtColor(cv2.cvtColor(base, cv2.COLOR_BGR2GRAY), cv2.COLOR_GRAY2BGR), .45, cv2.applyColorMap(h, cv2.COLORMAP_INFERNO), .75, 0)
    for n, k, w, x, z in S:
        c = (int((x - town.X0) * 3), int((z - town.Z0) * 3)); cv2.circle(im, c, 6 + w, KINDS[k], -1, cv2.LINE_AA); cv2.circle(im, c, 6 + w, (20, 20, 20), 2, cv2.LINE_AA); cv2.putText(im, n, (c[0] + 10 + w, c[1] + 5), cv2.FONT_HERSHEY_SIMPLEX, .5, (0, 0, 0), 4, cv2.LINE_AA); cv2.putText(im, n, (c[0] + 10 + w, c[1] + 5), cv2.FONT_HERSHEY_SIMPLEX, .5, (255, 255, 255), 1, cv2.LINE_AA)
    for i, (k, c) in enumerate(KINDS.items()): cv2.circle(im, (24, 24 + 26 * i), 9, c, -1, cv2.LINE_AA); cv2.putText(im, k, (42, 29 + 26 * i), cv2.FONT_HERSHEY_SIMPLEX, .55, (255, 255, 255), 1, cv2.LINE_AA)
    cv2.imwrite(out + '/heat.png', im)
    print('weight by kind', dict(sum((collections.Counter({k: w}) for _, k, w, *_ in S), collections.Counter())))
    zones = dict(station_heart=(94, -30, 262, 112), high_street=(94, 112, 262, 217), west=(-40, -30, 94, 217), east=(262, -30, 364, 217), sea=(364, -30, 466, 230), school=(40, 217, 250, 360), hill_lane=(20, 360, 140, 560), forest=(200, 230, 340, 520))
    for n, (a, b, c, d) in zones.items(): v = [q for q in S if a <= q[3] < c and b <= q[4] < d]; print(f'{n:14} {sum(q[2] for q in v):4}', dict(collections.Counter(q[1] for q in v)))
    for k in ('dojo', 'fight', 'parkour', 'shop'):
        v = [q for q in S if q[1] == k]; print(k, 'furthest from another:', max((min(math.hypot(a[3] - b[3], a[4] - b[4]) for b in v if b is not a), a[0]) for a in v))
    bare = [(x, z) for a, b, c in town.EW for x in range(a, b, 4) for z in (c,)] + [(c, z) for a, b, c in town.NS for z in range(a, b, 4)]; far = [(min(math.hypot(x - q[3], z - q[4]) for q in S if q[1] != 'home'), x, z) for x, z in bare]; print('emptiest streets:', [(round(d), x, z) for d, x, z in sorted(far, reverse=True)[::3][:8]], 'mean', round(np.mean([d for d, *_ in far]), 1))
if __name__ == '__main__': main(sys.argv[1])
