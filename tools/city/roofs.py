"""The ways over the top: every roof in town looked at, and joined to the ones round it by a move a Kata body can do (plan.MOVES).
What's there already is used first (a gap is jumped, a wall climbed). Where nothing reaches, something a roof would really have is put there: a plank, pipes
to swing from, a cable, chains off a gantry, a drainpipe. Then the big roofs get things in the way: units, tanks, low walls.
Every roof is made to have a way on: none is a dead end, and from each you can get to all the rest."""
import collections, heapq, math
import numpy as np
import kit, plan
from plan import Plan, kind, MOVES
H = kit.H
SOFT = ('leaf_', 'trunk', 'bark', 'borders_', 'turf', 'soil', 'cloud')
OUT4 = ((1, 0), (0, 1), (-1, 0), (0, -1)); FACE = {(1, 0): 'east', (0, 1): 'south', (-1, 0): 'west', (0, -1): 'north'}
SKIP = ('forest_arena', 'forest_road', 'border_ridge', 'border_cliff', 'border_sea', 'border_wood', 'border_rail', 'town_ground')
def build(T, PLACES, road, pave):
    at = T.at; helper = Plan('_'); helper.at = at; memo = {}
    def tall(c):
        b = at.get(c)
        if not b: return 0
        if b not in memo: helper.at = {(0, 0, 0): b}; memo[b] = helper.tall((0, 0, 0)); helper.at = at
        return memo[b]
    p = Plan('town_roofs'); X0, Z0 = min(c[0] for c in at), min(c[2] for c in at)
    named = {i: q[0] for i, q in enumerate(PLACES)}; import town
    of = lambda x, z: named.get(int(T.of[x - town.X0, z - town.Z0]), '')
    gh = lambda x, z: float(T.gh[x - town.X0, z - town.Z0])                              # (how high the ground is just there)
    # ---- where you can stand up there: solid under you, three clear, and nothing but sky
    sky = {}
    for (x, y, z), (n, *_) in at.items():
        if tall((x, y, z)) > .05 or n in plan.LINES: sky[x, z] = max(sky.get((x, z), -99), y)
    spot = {}
    for (x, z), y in sky.items():
        n = at[x, y, z][0]; t = tall((x, y, z))
        if y - gh(x, z) < 4 or n.startswith(SOFT) or 'leaf' in n or n in plan.LINES or of(x, z) in SKIP or not of(x, z) or t < .3 and tall((x, y - 1, z)) < .9: continue
        if kind(n) == 'prop' and t < 1 and tall((x, y - 1, z)) < .9: continue
        spot[x, z] = y + 1 if t > .6 else y
    # ---- roofs: what you can walk over without leaving it
    roof = {}; R = []
    for c in sorted(spot):
        if c in roof: continue
        q = [c]; roof[c] = len(R); got = []
        while q:
            a = q.pop(); got.append(a)
            for d in OUT4:
                b = (a[0] + d[0], a[1] + d[1])
                if b in spot and b not in roof and abs(spot[b] - spot[a]) <= 1: roof[b] = len(R); q.append(b)
        R.append(got)
    keep = {i for i, g in enumerate(R) if len(g) >= 6}; print('roofs:', len(keep), 'of six blocks or more;', sum(len(R[i]) for i in keep), 'blocks to run on')
    solid = lambda x, y, z: tall((x, y, z)) > .05 or at.get((x, y, z), ('',))[0] in plan.LINES
    clear = lambda x, y, z, h=3: not any(solid(x, y + k, z) for k in range(h))
    put = lambda x, y, z, n, f='north', half=None: (p.set(x, y, z, n, f, half), at.__setitem__((x, y, z), p.at[x, y, z]))
    frames = []; ways = collections.defaultdict(dict); used = collections.Counter(); taken = set()
    def join(a, b, how, back=None):
        if a != b: ways[a].setdefault(b, how); back and ways[b].setdefault(a, back)
    # ---- straight across from every edge: what's there, how far, how much higher
    across = []
    for (x, z), i in roof.items():
        if i not in keep: continue
        y = spot[x, z]
        for d in OUT4:
            if roof.get((x + d[0], z + d[1])) == i: continue
            for k in range(1, 27):
                c = (x + d[0] * k, z + d[1] * k); j = roof.get(c)
                if j is not None and j != i and j in keep and spot[c] - y <= 4: # (a wall's in the way of anything further)
                    if y - spot[c] <= 12: across.append((k - 1, i, j, (x, z), c, d))
                    if spot[c] >= y - 1: break
                if any(solid(c[0], y + h, c[1]) for h in (0, 1, 2)): break
    across.sort(key=lambda a: (a[0], a[1], a[2], a[3])); print('places it can be crossed:', len(across))
    # as it stands
    for gap, i, j, a, b, d in across:
        up = spot[b] - spot[a]
        how = 'climb' if gap <= 1 and 1 < up <= 4 else 'jump' if gap <= 4 and -7 <= up <= 1 else 'charged' if gap <= 2 and up <= 3 else 'drop' if gap <= 3 and -12 <= up < 0 else None
        if how and j not in ways[i]: join(i, j, how); used[how + ' (there already)'] += 1; taken.update((a, b))
    def groups():
        """Which roofs can all be got to from one another (Tarjan, without going deep)."""
        num, low, on, st, out, n = {}, {}, set(), [], {}, 0
        for s in keep:
            if s in num: continue
            work = [(s, iter(ways[s]))]; num[s] = low[s] = n; n += 1; st.append(s); on.add(s)
            while work:
                v, it = work[-1]
                for w in it:
                    if w not in num: num[w] = low[w] = n; n += 1; st.append(w); on.add(w); work.append((w, iter(ways[w]))); break
                    elif w in on: low[v] = min(low[v], num[w])
                else:
                    work.pop(); work and low.__setitem__(work[-1][0], min(low[work[-1][0]], low[v]))
                    if low[v] == num[v]:
                        while True:
                            w = st.pop(); on.discard(w); out[w] = v
                            if w == v: break
        return out
    def frame(x, y, z, d, h, n='post_steel'):
        for k in range(h): put(x, y + k, z, n, FACE[(-d[0], -d[1])] if n == 'post_steel' else 'north')
    def make(gap, i, j, a, b, d, seed):
        """Something to get across by; what it's called, or None if there's no room for it."""
        ya, yb = spot[a], spot[b]; up = yb - ya; ax = 'x' if d[0] else 'z'; mid = [(a[0] + d[0] * k, a[1] + d[1] * k) for k in range(1, gap + 1)]; s = (abs(d[1]), abs(d[0]))
        over = any(0 <= x - town.X0 < road.shape[0] and road[x - town.X0, z - town.Z0] for x, z in mid); free = lambda lo, hi, side=0: all(not solid(x + s[0] * side, y, z + s[1] * side) for x, z in mid for y in range(lo, hi))
        if any(abs(a[0] - q[0]) + abs(a[1] - q[1]) < 4 for q in taken) and seed % 5: return None
        kinds = []
        if gap <= 7 and abs(up) <= 1 and free(min(ya, yb), ya + 5): kinds.append('swing')
        foot = lambda c, base: spot.get((c[0] + s[0] * 2, c[1] + s[1] * 2)) is not None and abs(spot[c[0] + s[0] * 2, c[1] + s[1] * 2] - base) <= 2 # (a gantry's leg has a roof under it)
        if 7 <= gap <= 18 and abs(up) <= 2 and foot(a, ya) and foot(b, yb) and free(ya - 1, ya + 9): kinds.append('chains')
        if gap <= 24 and abs(up) <= 2 and free(min(ya, yb) - 1, max(ya, yb) + 3): kinds.append('rope')
        if gap <= 14 and abs(up) <= 1 and not over and free(min(ya, yb) - 1, max(ya, yb) + 3): kinds.append('plank')
        if not kinds: return None
        k = min(kinds, key=lambda q: (used[q] * {'rope': 1.6, 'plank': 1.4}.get(q, 1), q)); e1 = (a[0] + d[0], a[1] + d[1]); e2 = (b[0] - d[0], b[1] - d[1])
        if k == 'swing': # a frame of tube that stands on both roofs: two rails, a leg at each end of each, and pipes across to swing from
            top = min(ya, yb) + 3; cell = lambda m, q: (a[0] + d[0] * m + s[0] * q, a[1] + d[1] * m + s[1] * q); parts = {}
            for q in (-1, 1):
                for m in range(gap + 2): parts[cell(m, q) + (top,)] = ax
                for m, y in ((0, ya), (gap + 1, yb)):
                    for h in range(y, top): parts[cell(m, q) + (h,)] = 'y'
            for m in {0, gap + 1} | set(range(2, gap + 1, 3)): parts[cell(m, 0) + (top,)] = 'z' if ax == 'x' else 'x'
            stands_ = all(tall((*(c := cell(m, q)),)[:1] + (y - 1,) + c[1:]) >= .4 for q in (-1, 1) for m, y in ((0, ya), (gap + 1, yb)))
            if not stands_ or any(solid(x, h, z) for x, z, h in parts) or any(abs(a[0] - q[0]) + abs(a[1] - q[1]) < 7 for q in frames):
                kinds.remove('swing')
                if not kinds: return None
                k = min(kinds, key=lambda q: (used[q], q))
            else: [put(x, h, z, 'bar_steel', f) for (x, z, h), f in parts.items()]; frames.append(a)
        if k == 'swing': pass
        elif k == 'chains': # a gantry, and chains down from it
            y = ya + 8
            for m in range(0, gap + 2): put(a[0] + d[0] * m, y, a[1] + d[1] * m, 'girder') if not solid(a[0] + d[0] * m, y, a[1] + d[1] * m) else None
            for (x, z), base in ((a, ya), (b, yb)): # (its legs stand to one side, out of the way)
                x += s[0] * 2; z += s[1] * 2; g = spot.get((x, z))
                for q in (1, 2): put(x - s[0] * (2 - q), y, z - s[1] * (2 - q), 'girder')
                for h in range(g if g is not None and abs(g - base) <= 2 else base, y): solid(x, h, z) or put(x, h, z, 'girder')
            n = max(1, round(gap / 5)); 
            for m in range(n): f = round((m + 1) * (gap + 1) / (n + 1)); [put(a[0] + d[0] * f, h, a[1] + d[1] * f, 'line_chain', 'y') for h in range(ya + 1, y)]
        elif k == 'rope':
            y = min(ya, yb) - 1; [put(x, y, z, 'line_cable' if seed % 3 else 'line_rope', ax) for x, z in mid]
        else: [put(x, min(ya, yb) - 1, z, 'building_plank', 'north' if ax == 'x' else 'east') for x, z in mid]
        used[k] += 1; taken.update((a, b)); join(i, j, k, k); return k
    # ---- roofs that can't get to one another are joined; then more of it, so there's always another way to go
    order = [q for q in across if q[0] >= 2]
    for pas in range(3):
        g = groups(); was = len(set(g.values()))
        for n, (gap, i, j, a, b, d) in enumerate(order):
            if g[i] != g[j] and j not in ways[i] or g[i] != g[j] and i not in ways[j]:
                if make(gap, i, j, a, b, d, n): old, new = g[j], g[i]; g = {k: new if v == old else v for k, v in g.items()}
        if len(set(groups().values())) == was: break
    pairs = collections.Counter()
    for n, (gap, i, j, a, b, d) in enumerate(order):
        if gap >= 3 and pairs[min(i, j), max(i, j)] < 2 and H(n, gap, 7) < .5 and make(gap, i, j, a, b, d, n * 5 + 1): pairs[min(i, j), max(i, j)] += 1
    # ---- up from the street, and up from one roof to a higher one: a drainpipe on the wall; where the wall won't take one, a service pole beside it
    pipes = collections.Counter(); foot = sorted((c for c in roof if roof[c] in keep), key=lambda c: H(*c, 31)); near = {}
    def reached():
        up = {'street'}; q = ['street']
        while q:
            for w in ways[q.pop()]:
                if w not in up: up.add(w); q.append(w)
        return up
    def climbs(most, wall, only=None):
        for x, z in foot:
            i = roof[x, z]; y = spot[x, z]
            if only is not None and i in only: continue
            for d, k in [(d, 1) for d in OUT4] + ([] if wall else [(d, 2) for d in OUT4]): # (two out, past the eaves: a hop from the top of it)
                c = (x + d[0] * k, z + d[1] * k)
                if c in spot and spot[c] > y - 4 or c in taken or (x, z) in taken: continue
                low = next((h for h in range(y - 1, -1, -1) if solid(c[0], h, c[1])), None)
                if low is None or at[c[0], low, c[1]][0] == 'water' or tall((c[0], low, c[1])) < .4: continue
                base = low + 1; to = roof.get(c); to = to if to in keep and spot.get(c) == base else 'street' if base - gh(*c) <= 2 else None
                if to is None or pipes[to, i] >= most or y - base < 4 or only is not None and to != 'street' and to not in only: continue
                if to == 'street' and road[c[0] - town.X0, c[1] - town.Z0]: continue
                if any(abs(c[0] - q[0]) + abs(c[1] - q[1]) < 9 for q in near.get(i, ())): continue
                if wall and not all(tall((x, h, z)) >= .9 and kind(at[x, h, z][0]) in ('cube', 'turn') and 'win' not in at[x, h, z][0] for h in range(base, y - 1)): continue
                if any(solid(c[0], h, c[1]) for h in range(base, y + 2)) or not clear(c[0] + d[0], base, c[1] + d[1], 2): continue
                for h in range(base, y + k - 1): put(c[0], h, c[1], 'drain' if wall else 'pole', FACE[d])
                near.setdefault(i, []).append(c); pipes[to, i] += 1; used['pipe' if wall else 'pole'] += 1; join(to, i, 'ladder', 'ladder'); taken.add(c)
                if only is not None: only.add(i)
                break
    climbs(2, True)
    for _ in range(4): climbs(1, False, reached())
    g = {i for i in keep if i in reached()}
    for n, (gap, i, j, a, b, d) in enumerate(order): # (whatever's left: across to it from a roof that can be got to)
        if (i in g) != (j in g) and make(gap, i, j, a, b, d, n * 5): g = reached()
    for _ in range(3): climbs(1, False, reached())
    # ---- hooks, out past the edges of the tall ones: a post on the edge, an arm out from the top of it and along (so the post's never in the way of the jump), a chain and a hook. A jump out from the roof, and
    # one throws you on to the next, along the front of the building and round it
    hooks = []; where = []; tallest = sorted((i for i in keep if len(R[i]) >= 24), key=lambda i: -max(spot[c] - gh(*c) for c in R[i]))
    def davit(x, z, d, base):
        s = (abs(d[1]), abs(d[0])); c = (x + d[0] * 4, z + d[1] * 4); top = base + 6
        if tall((x, base - 1, z)) < .9 or any(not clear(x - d[0] * k, base, z - d[1] * k, 3) for k in range(3) if (x - d[0] * k, z - d[1] * k) in spot): return None
        for o in (2, -2, 3, -3): # (where the post stands, to one side)
            q = (x + s[0] * o, z + s[1] * o); g = 1 if o > 0 else -1
            arm = [(q[0] + d[0] * k, q[1] + d[1] * k) for k in range(5)] + [(c[0] + s[0] * k * g, c[1] + s[1] * k * g) for k in range(abs(o) - 1, -1, -1)]
            if spot.get(q) == base and q not in taken and tall((q[0], base - 1, q[1])) >= .9 and clear(*(q[0], base, q[1]), 7) and not any(solid(a, top, b) for a, b in arm): break
        else: return None
        floor = next((h for h in range(base + 5, -9, -1) if solid(c[0], h, c[1]) or at.get((c[0], h, c[1]), ('',))[0] == 'water'), -9); low = max(base - 6, floor + 6)
        if top - low < 7: return None
        near = [(a, b) for a in range(-2, 3) for b in range(-2, 3)]                                        # room for a body on it, and along the front to swing
        if any(solid(c[0] + a, h, c[1] + b) for a, b in near for h in range(low - 2, top)): return None
        if any(solid(c[0] + s[0] * k, h, c[1] + s[1] * k) for k in (-6, -5, -4, -3, 3, 4, 5, 6) for h in range(low - 1, top - 2)): return None
        return c, top, low, q, arm
    for i in tallest:
        if len(hooks) >= 72: break
        mine = []; edge = [(c, d) for c in sorted(R[i]) for d in OUT4 if spot[c] - gh(*c) >= 11 and (c[0] + d[0], c[1] + d[1]) not in spot]
        edge = [q for q in edge if not any(max(abs(q[0][0] - t[0]), abs(q[0][1] - t[1])) < 2 for t in taken)]
        while edge and len(mine) < 6:
            far = lambda q, o: math.hypot(q[0][0] + q[1][0] * 4 - o[0], q[0][1] + q[1][1] * 4 - o[1])
            edge = [q for q in edge if all(far(q, o) >= 9 for o in hooks)]
            edge.sort(key=lambda q: (min((far(q, o) for o in mine), default=0), H(*q[0], 51)))             # (the nearest to one there is that's far enough from it)
            for n, ((x, z), d) in enumerate(edge):
                g = davit(x, z, d, spot[x, z])
                if g: break
            else: break
            c, top, low, q, arm = g; base = spot[x, z]; edge = edge[n + 1:]
            for h in range(base, top): put(q[0], h, q[1], 'post_steel', FACE[d])
            for k, (a, b) in enumerate(arm): put(a, top, b, 'hazard' if (a, b) == c else 'girder')
            for h in range(low + 1, top): put(c[0], h, c[1], 'chain_hoist', 'y')
            put(c[0], low, c[1], 'hook', 'y'); mine.append(c); hooks.append(c); where.append((c, (x, z), base, low)); taken.add((x, z)); taken.add(q)
    nextto = sum(any(8 < math.hypot(a[0] - b[0], a[1] - b[1]) <= 14 for b in hooks if b != a) for a in hooks)
    print('hooks:', len(hooks), 'of them', nextto, 'with another in reach of a swing;', dict(collections.Counter(of(*c) or 'over the street' for c in hooks)))
    for c, f, b, l in where: print('  hook', c, 'from the edge', f, 'feet at', b, 'its end at', l)
    # ---- things in the way, on roofs with room for them; never two close together, never at an edge that's jumped from
    things = 0
    for i in keep:
        g = set(R[i]); flat = [c for c in g if all((c[0] + a, c[1] + b) in g and spot[c[0] + a, c[1] + b] == spot[c] and not solid(c[0] + a, spot[c], c[1] + b) for a in (-2, -1, 0, 1, 2) for b in (-2, -1, 0, 1, 2)) and kind(at[c[0], spot[c] - 1, c[1]][0]) in ('cube', 'turn')]; done = []
        for c in sorted(flat, key=lambda c: H(*c, 41)):
            if any(max(abs(c[0] - q[0]), abs(c[1] - q[1])) < 5 for q in done) or any(max(abs(c[0] - q[0]), abs(c[1] - q[1])) < 3 for q in taken): continue
            x, z = c; y = spot[c]; w = int(5 * H(x, z, 42)); t = H(x, z, 43) < .5; e = (1, 0) if t else (0, 1); f = 'north' if t else 'east'; done.append(c); things += 1
            if w == 0: [put(x + e[0] * q, y, z + e[1] * q, 'unit', f) for q in (0, 1)]                                                                     # to vault
            elif w == 1: put(x, y, z, 'tank'); put(x, y + 1, z, 'tank')                                                                                   # to climb
            elif w == 2: [put(x + e[0] * q, y, z + e[1] * q, 'concrete') for q in (-1, 0, 1)]                                                              # a low wall
            elif w == 3: [[put(x + e[0] * q, y + h, z + e[1] * q, 'bar_steel', 'y') for h in (0, 1, 2)] for q in (-1, 1)]; put(x, y + 2, z, 'bar_steel', 'x' if t else 'z') # a laundry pole to swing off
            else: [put(x + e[0] * q, y, z + e[1] * q, 'pipe', f) for q in (-1, 0, 1)]
    # ---- what it comes to
    keep.add('street'); g = groups(); big = collections.Counter(g.values()).most_common(1)[0]; main = {k for k, v in g.items() if v == big[0]}
    dead = [i for i in keep if i != 'street' and not ways[i]]; one = [i for i in main if i != 'street' and len(ways[i]) < 2]
    # (you can always drop to the street; what matters is what can't be got UP to)
    up = {'street'}; q = ['street']
    while q:
        for b in ways[q.pop()]:
            if b not in up: up.add(b); q.append(b)
    lost = [i for i in keep if i not in up]
    print('ways across:', sum(len(v) for v in ways.values()), dict(used)); print('things in the way:', things)
    print(f'{big[1]} of {len(keep)} roofs all reach one another; {len(lost)} can\'t be got up to ({sum(len(R[i]) for i in lost)} blocks), {len(dead)} lead nowhere, {len(one)} have one way on')
    for i in sorted(lost, key=lambda i: -len(R[i]))[:8]: x, z = R[i][0]; print('  not reached:', of(x, z), (x, spot[x, z], z), len(R[i]), 'blocks')
    by = collections.Counter(of(*R[i][0]) for i in keep if i != 'street'); print(dict(by))
    import joins # whatever was put up there's held at both ends
    sub = {(x + a, y + b, z + c): at[x + a, y + b, z + c] for x, y, z in p.at for a in (-2, -1, 0, 1, 2) for b in (-2, -1, 0, 1, 2) for c in (-2, -1, 0, 1, 2) if (x + a, y + b, z + c) in at}
    q = Plan('town_roofs'); q.at = dict(sub); left = joins.mend(q, lambda c: c not in p.at); [p.at.__setitem__(c, b) for c, b in q.at.items() if sub.get(c) != b or c in p.at]
    for g in left: [p.at.pop(c, None) for c in g if c in p.at] # (what nothing holds isn't there)
    joins.keep('town_roofs', p); print('held:', len(left), 'taken away'); p.save(); print('town_roofs:', len(p.at), 'blocks')
