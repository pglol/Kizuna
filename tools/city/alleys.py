"""What stands about in an alley, put away properly:  python alleys.py [NAME ...]   (after joins.py mend, before town.py)
An alley's anywhere outdoors with a wall close on both sides. Whatever's loose in one goes along ONE wall of it, its back to the wall, in stacks of two to four side by side
with a clear run (GAP) before the next: so there's always a way through that's as wide as it can be, and room to come down past anything you go over. What's climbed by, or hangs off
something, stays where it is, and the rest is put by that. What there's no room for is gone."""
import re, sys
import kit, plan
LOOSE = re.compile(r'(crate|home_crates|trash|bin|skip|bike|drum|tyres|plant_|vend|old_vend|home_umbrellas|neon_umbrellas|neon_keg|neon_gas|meters|neon_vent|neon_plush|cone|cardboard|old_pail|old_crate|stand$|canal_crate|harbour_crate|home_bin|neon_crate)')
WIDE, GAP, MOST = 8, 7, 4
def tidy(p):
    at = p.at; cube = lambda c: (b := at.get(c)) is not None and plan.kind(b[0]) in ('cube', 'turn') and not b[0].startswith(('leaf_', 'bark'))
    name = lambda c: at[c][0] if c in at else ''; xs, ys, zs = zip(*at); lo, hi = (min(xs), min(zs)), (max(xs), max(zs)); top = max(ys)
    face_ = lambda c: cube(c) or re.match(r'win_|lattice|shutter|shop_|upper|slide_|shoji|.*(door|glass|window)', name(c)) is not None # (a wall, and what's let into one)
    wall = lambda x, y, z: face_((x, y, z)) and face_((x, y + 1, z)) and (cube((x, y, z)) or cube((x, y + 2, z)) or cube((x, y + 3, z)))
    def sky(x, y, z): return not any(cube((x, k, z)) or plan.kind(name((x, k, z)) or 'upper') == 'slab' for k in range(y + 2, top + 1))
    moved = gone = 0; seen = set()
    for y in sorted({c[1] for c, b in at.items() if LOOSE.match(b[0])}):
        for ax in (0, 1):
            d = (1, 0) if ax == 0 else (0, 1); rows = {} # (line along, where the low wall is): how wide
            for x, z in [(c[0], c[2]) for c in at if c[1] == y]:
                if 1:
                    if not wall(x, y, z) or cube((x + d[0], y, z + d[1])): continue
                    w = next((k for k in range(1, WIDE + 2) if wall(x + d[0] * k, y, z + d[1] * k)), None)
                    if not w or w < 4 or not any(sky(x + d[0] * k, y, z + d[1] * k) for k in range(1, w)): continue
                    if not all((x + d[0] * k, y - 1, z + d[1] * k) in at for k in range(1, w)): continue
                    u, v = (z, x) if ax == 0 else (x, z); rows[u, v] = w - 1
            # one alley: lines next to one another whose walls are within a block of each other
            left = dict(rows)
            for (u, v), w in sorted(rows.items()):
                if left.pop((u, v), None) is None: continue
                run = [(u, v, w)]
                while True:
                    n = next(((run[-1][0] + o, run[-1][1] + e) for o in (1, 2, 3, 4) for e in (0, 1, -1) if (run[-1][0] + o, run[-1][1] + e) in left), None)
                    if n is None: break
                    run.append((*n, left.pop(n)))
                if len(run) < 7: continue
                def cell(r, k): u, v, w = r; return (v + k, y, u) if ax == 0 else (u, y, v + k)
                at_ = {r: i for i, r in enumerate(run)}
                def free(c): return c not in at and (c[0], c[1] + 1, c[2]) not in at
                def door(r, k, side): # (a way in through the wall there, or beside it)
                    i = at_[r]; return any(re.search('door|slide_|upper|shoji|noren', name((lambda c: (c[0], y + e, c[2]))(cell(run[j], q)))) or not wall(*cell(run[j], 0 if side == 0 else run[j][2] + 1)) for j in range(max(0, i - 1), min(len(run), i + 2)) for q in ((0, 1) if side == 0 else (run[j][2], run[j][2] + 1)) for e in (0, 1))
                loose, fast = [], [0, 0]
                for r in run:
                    for k in range(1, r[2] + 1):
                        c = cell(r, k); n = name(c); up = [name((c[0], c[1] + e, c[2])) for e in (1, 2, 3)]; s = 0 if k * 2 <= r[2] + 1 else 1
                        if not n or plan.kind(n) in ('cube', 'turn', 'walk', 'line', 'bar') or kit.BLOCKS.get(n, {}).get('edge'): continue
                        if LOOSE.match(n) and c not in seen:
                            stack = [(c, at[c])]; e = 1
                            while LOOSE.match(name((c[0], y + e, c[2]))) or name((c[0], y + e, c[2])).startswith('neon_steam'): stack.append(((c[0], y + e, c[2]), at[c[0], y + e, c[2]])); e += 1
                            if not any(re.match(r'(unit|ledge|aircon|duct|grate|metal)', q) for q in (name((c[0], y + e + j, c[2])) for j in range(2))): loose.append((r, k, s, stack)); continue
                        fast[s] += 1
                if not loose: continue
                side = 0 if (fast[0] + sum(q[2] == 0 for q in loose) * .6) >= (fast[1] + sum(q[2] == 1 for q in loose) * .6) else 1
                for *_, stack in loose: [(at.pop(c), seen.add(c)) for c, _ in stack]
                spot = lambda r: cell(r, 1 if side == 0 else r[2]); ok = [free(spot(r)) and not door(r, 0, side) for r in run]; near = [not free(spot(r)) and not ok[i] and not door(r, 0, side) for i, r in enumerate(run)]
                face = (('east', 'west') if ax == 0 else ('south', 'north'))[side]; i = 0; todo = [q[3] for q in loose]; here = 0
                while i < len(run) and todo:
                    if not ok[i] or any(near[max(0, i - 3):i]): i += 1; continue
                    n = 0
                    while n < min(MOST, 2 + int(3 * kit.H(*spot(run[i]), 91))) and i + n < len(run) and run[i + n][0] == run[i][0] + n and ok[i + n] and todo:
                        c = spot(run[i + n]); stack = todo.pop(0); moved += 1; n += 1
                        for e, (_, b) in enumerate(stack): at[c[0], y + e, c[2]] = (b[0], face if b[1] in plan.STEP else b[1], b[2]); seen.add((c[0], y + e, c[2]))
                    i += n + GAP
                gone += len(todo)
    return moved, gone
if __name__ == '__main__':
    for n in sys.argv[1:] or [f.stem for f in sorted((kit.RES / 'city').glob('*.txt')) if not f.stem.startswith('town') and '\n\n' in f.read_text(encoding='utf8')]:
        p = plan.load(n); a = tidy(p)
        if any(a): plan.Plan.write(p); print(n, 'put by the wall:', a[0], 'taken away:', a[1])
