"""Does everything touch what it stands on, hangs from or runs into?  python joins.py [place ...]
Each model's own boxes are measured where they stand (turned, tilted); whatever isn't joined, box to box, to something that goes down to the ground is
floating, and is listed. Plan.save doesn't call this: it's run over all the places by hand, and by town.py over the whole town."""
import collections, json, pathlib, re, sys, zlib
import numpy as np
import kit, plan
EPS = .7
def boxes(b):
    """A block's boxes (sixteenths, in its own cell) as it stands: name, facing or axis, half."""
    n, f, h = b; B = kit.BLOCKS.get(n)
    if B is None:
        if n.endswith('_slab'): return [(0, 8, 0, 16, 16, 16)] if h == 'top' else [(0, 0, 0, 16, 16, 16)] if h == 'double' else [(0, 0, 0, 16, 8, 16)]
        return [(0, 0, 0, 16, 16, 16)]
    if n == 'water' or not B.get('els'): return [(0, 0, 0, 16, 16, 16)]
    out = []
    for e in B['els']:
        lo, hi = np.array(e['a'], float), np.array(e['b'], float)
        if e.get('r'):
            a = np.radians(e['r'][0]); o = np.array(e['r'][1], float); c = np.array([[x, y, z] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])]) - o
            y, z = c[:, 1] * np.cos(a) - c[:, 2] * np.sin(a), c[:, 1] * np.sin(a) + c[:, 2] * np.cos(a); c = np.stack([c[:, 0], y, z], 1) + o; lo, hi = c.min(0), c.max(0)
        c = np.array([lo, hi]) - 8
        if f in ('x', 'z'): c = np.stack([c[:, 0], -c[:, 2], c[:, 1]], 1)       # laid over
        k = plan.TURN.get(f, 0) if f not in ('x', 'y', 'z') else 1 if f == 'x' else 0
        for _ in range(k): c = np.stack([-c[:, 2], c[:, 1], c[:, 0]], 1)
        c += 8; out.append((*c.min(0), *c.max(0)))
    return out
def loose(at, ground=lambda c: False, most=400):
    """Groups of blocks joined to one another and to nothing else."""
    memo = {}; full = {}
    def of(b):
        if b not in memo: q = boxes(b); memo[b] = q; full[b] = len(q) == 1 and q[0] == (0, 0, 0, 16, 16, 16)
        return memo[b]
    for b in set(at.values()): of(b)
    near = [(i, j, k) for i in (-1, 0, 1) for j in (-1, 0, 1) for k in (-1, 0, 1) if (i, j, k) != (0, 0, 0)]; pair = {}
    def touch(a, b, d):
        q = pair.get((a, b, d))
        if q is None:
            o = [16 * v for v in d]
            q = pair[a, b, d] = any(all(p[i] <= r[i + 3] + o[i] + EPS and r[i] + o[i] <= p[i + 3] + EPS for i in range(3)) for p in memo[a] for r in memo[b])
        return q
    up = {}
    def root(c):
        while up.get(c, c) != c: up[c] = up.get(up[c], up[c]); c = up[c]
        return c
    lo = min(c[1] for c in at)
    for c, b in at.items():
        for d in near:
            if d < (0, 0, 0): continue
            q = (c[0] + d[0], c[1] + d[1], c[2] + d[2]); r = at.get(q)
            if r is None or full[b] and full[r] and sum(map(abs, d)) > 1: continue
            if touch(b, r, d):
                x, y = root(c), root(q)
                if x != y: up[x] = y
    g = collections.defaultdict(list)
    for c in at: g[root(c)].append(c)
    return [v for v in g.values() if len(v) < most and not any(c[1] <= 0 or ground(c) for c in v)]
# ---- mending: a thing that nearly touches is put against what's nearest, or given the bracket, cord or foot that holds it there
kind = plan.kind; FILES = pathlib.Path(__file__).resolve().parent / 'mends'; plain = lambda n: re.sub(r'_m[0-9a-f]{5}$', '', n)
SOFTSET = ('fern', 'shrub', 'litter', 'plush', 'kettle', 'flower', 'grass', 'weeds', 'mush')
def home(f, lo, hi, d):
    """A box or a way, from the world's directions back to the model's own (which faces north, or stands upright)."""
    c = np.array([lo, hi], float) - 8; v = np.array([d], float)
    def undo(c):
        k = plan.TURN.get(f, 0) if f not in ('x', 'y', 'z') else 1 if f == 'x' else 0
        for _ in range(k): c = np.stack([c[:, 2], c[:, 1], -c[:, 0]], 1)
        return np.stack([c[:, 0], c[:, 2], -c[:, 1]], 1) if f in ('x', 'z') else c
    c = undo(c) + 8; return c.min(0), c.max(0), undo(v)[0]
def variant(n, how):
    """The name of this block with that done to it (kit.py makes them, from the list)."""
    base, was = (kit.MENDS[n][0], kit.MENDS[n][1]) if n in kit.MENDS else (n, [])
    key = [base, was + [how]]
    k = f'{base}_m{zlib.crc32(json.dumps(key).encode()) & 0xfffff:05x}'; kit.MENDS[k] = key; kit.mend(k); return k
def mend(p, ground=lambda c: False, passes=4):
    at = p.at; memo = {}; left = []
    def of(b):
        if b not in memo: memo[b] = boxes(b)
        return memo[b]
    for turn in range(passes):
        L = loose(at, ground); left = []
        if not L: break
        done = 0
        for g in sorted(L, key=len):
            G = set(g); best = None
            for c in g:
                b = at[c]
                if b[0] not in kit.BLOCKS or kit.BLOCKS[b[0]]['kind'] not in ('prop', 'walk', 'line', 'bar', 'cube', 'turn'): continue
                for i in range(-2, 3):
                    for j in range(-2, 3):
                        for k in range(-2, 3):
                            q = (c[0] + i, c[1] + j, c[2] + k)
                            if q in G or q not in at: continue
                            o = (16 * i, 16 * j, 16 * k)
                            for m, u in enumerate(of(b)):
                                for w in of(at[q]):
                                    w = [w[t] + o[t % 3] for t in range(6)]; over = [min(u[t + 3], w[t + 3]) - max(u[t], w[t]) for t in range(3)]
                                    ax = [t for t in range(3) if over[t] < .3]
                                    if len(ax) != 1: continue
                                    t = ax[0]; gap = -over[t]; sign = 1 if w[t] >= u[t + 3] - 1e-6 else -1
                                    if gap > 17: continue
                                    cost = gap + (0 if t == 1 else 1.5) + (3 if at[q][0].startswith(('wire', 'leaf_', 'line_')) else 0)
                                    if best is None or cost < best[0]: best = (cost, gap, t, sign, c, m, u, w, q)
            names = {at[c][0] for c in g}; n0 = at[g[0]][0]; kd = kit.BLOCKS.get(n0, {}).get('kind')
            # a run of rope, tube or post that stops short goes on till it meets something
            if (best is None or best[1] > 6) and len(names) == 1 and (kd in ('line', 'bar') or plain(n0) in ('pillar', 'timber', 'pole', 'gate_post', 'timber_steel', 'tie', 'timber_beam', 'rail_wood')):
                f = at[g[0]][1]; f = f if f in ('x', 'y', 'z') else 'y' if n0 in ('pillar', 'timber', 'pole', 'gate_post', 'timber_steel') else 'x' if f in ('north', 'south') else 'z'
                step = dict(x=(1, 0, 0), y=(0, 1, 0), z=(0, 0, 1))[f]; ends = []
                for s in (1, -1):
                    c = max(g, key=lambda c: s * sum(c[t] * step[t] for t in range(3)))
                    for m in range(1, 13):
                        q = tuple(c[t] + s * m * step[t] for t in range(3))
                        if q in at or q[1] <= 0: ends.append((m + (4 if s > 0 and kd == 'bar' and f == 'y' else 0), m, s, c)); break
                if ends:
                    _, m, s, c = min(ends)
                    if m > 1:
                        for i in range(1, m): at[tuple(c[t] + s * i * step[t] for t in range(3))] = at[c]
                        done += 1; continue
            if best is None: left.append(g); continue
            _, gap, t, sign, c, m, u, w, q = best; n, f, h = at[c]; d = [0, 0, 0]; d[t] = sign * gap; whole = of(at[c])[m] == (0, 0, 0, 16, 16, 16)
            if n.startswith('play_') or n not in kit.BLOCKS: left.append(g); continue
            if whole and t == 1 and sign < 0 and q[1] == c[1] - 1: at[q] = at[c]; done += 1; continue      # (a trunk goes down into the ground)
            soft = plain(n).endswith(SOFTSET) or any(k in n for k in SOFTSET)
            if len(g) == 1 and kit.BLOCKS[n]['kind'] in ('prop', 'walk') and (gap <= 5 or t == 1 and sign < 0 and (soft or gap <= 9)) or soft and len(g) == 1:
                _, _, v = home(f, u[:3], u[3:], d); how = ['move', *[round(float(x) * 2) / 2 for x in v]]
                if not any(how[1:]): how = ['move', *[float(np.sign(x)) for x in v]]
            else:
                lo, hi = [0] * 3, [0] * 3
                for k in range(3):
                    if k == t: lo[k], hi[k] = (u[k + 3] - .5, w[k] + .5) if sign > 0 else (w[k + 3] - .5, u[k] + .5)
                    else:
                        a, b = max(u[k], w[k]), min(u[k + 3], w[k + 3]); wide = min(b - a, 1.6 if t == 1 and sign > 0 else 3); mid = (a + b) / 2; lo[k], hi[k] = mid - wide / 2, mid + wide / 2
                lo, hi, _ = home(f, lo, hi, d); lo, hi = np.maximum(lo, -16), np.minimum(hi, 32); how = ['add', *[round(float(x) * 4) / 4 for x in (*lo, *hi)], m]
            if kit.BLOCKS[n]['kind'] in ('cube', 'turn'): left.append(g); continue
            at[c] = (variant(n, how), f, h); done += 1
        if not done: break
    # a rail runs right up to the post or the wall at its end
    for c, (n, f, h) in list(at.items()):
        if not re.match(r'(.*_)?(rail|guard|handrail|railing)(_|$)', plain(n)) or n not in kit.BLOCKS or f not in plan.STEP or kit.BLOCKS[n]['kind'] != 'prop' or 'stair_rail' in n: continue # (one that climbs with the stairs has no end to run on)
        t = 0 if f in ('north', 'south') else 2
        for sign in (1, -1):
            q = tuple(c[k] + (sign if k == t else 0) for k in range(3)); r = at.get(q)
            if r is None or kind(r[0]) in ('water', 'line', 'bar') or plain(r[0]) == plain(n) and r[1] == f: continue
            bs = of(at[c]); top = max(bs, key=lambda u: (u[t + 3] - u[t] > 8, u[4])); m = bs.index(top); end = top[t + 3] if sign > 0 else top[t]; best = 99
            for w in of(r):
                w = [w[k] + (16 * sign if k % 3 == t else 0) for k in range(6)]
                if all(min(top[k + 3], w[k + 3]) - max(top[k], w[k]) > .3 for k in range(3) if k != t): best = min(best, w[t] - end if sign > 0 else end - w[t + 3])
            if .7 < best < 15:
                lo, hi = list(top[:3]), list(top[3:]); lo[t], hi[t] = (end - .5, end + best + .5) if sign > 0 else (end - best - .5, end + .5); lo, hi, _ = home(at[c][1], lo, hi, (0, 0, 0))
                at[c] = (variant(at[c][0], ['add', *[round(float(x) * 4) / 4 for x in (*np.maximum(lo, -16), *np.minimum(hi, 32))], m]), f, h)
    return left
def keep(n, p):
    use = {re.sub(r'_(wall|by)$', '', b[0]) if b[0] not in kit.MENDS else b[0] for b in p.at.values()} & set(kit.MENDS); FILES.mkdir(exist_ok=True); (FILES / f'{n}.json').write_text(json.dumps({k: kit.MENDS[k] for k in sorted(use)}, indent=0), encoding='utf8', newline='\n')
def told(at, L): return collections.Counter(' '.join(f'{k}*{m}' if m > 1 else k for k, m in collections.Counter(at[c][0] for c in v).most_common(3)) for v in L)
if __name__ == '__main__':
    names = [a for a in sys.argv[1:] if a != 'mend'] or [f.stem for f in sorted((kit.RES / 'city').glob('*.txt')) if f.stem not in ('index', 'town_ground', 'town_roofs')]
    for n in names:
        p = plan.load(n)
        if 'mend' in sys.argv:
            L = mend(p); p.save(); keep(n, p)
        else: L = loose(p.at)
        print(f'{n}: {len(L)} loose', '; '.join(f'{m}x [{k}]' for k, m in told(p.at, L).most_common(12)), flush=True)
