"""A place, laid out by hand, block by block. A plan's x runs along the street, z back from it (fronts face north, to z below 0), y up.
shot() draws it (Draw.java); save() writes it for the game to build (CityPlan reads it): both from the very same plan."""
import contextlib, json, math, msvcrt, pathlib, struct, subprocess, sys, tempfile, time
import numpy as np
import kit
HERE = pathlib.Path(__file__).resolve().parent
JAVA = 'C:/Program Files/Java/jdk-21/bin/java'
TURN = {'north': 0, 'east': 1, 'south': 2, 'west': 3}; SIDES = ('north', 'east', 'south', 'west')
ALONG = ('x', 'y', 'z') # (the way a line or a bar runs, in place of a facing)
STEP = {'north': (0, -1), 'east': (1, 0), 'south': (0, 1), 'west': (-1, 0)}
# What every building keeps to, so they belong to one street. (Measures of the ground are in docs/KIZUNA_MAP.md.)
STOREY = 4           # floor to floor: three clear, and the floor above
DOOR = 2             # a door's height, and never less over a doorstep
SILL, HEAD = 2, 3    # a window stands on the second block over its floor and ends on the third
PITCH, EAVE = 2, 2   # tiled roofs rise one in two and stand two out
class Plan:
    def __init__(self, name): self.name, self.at, self.wins, self.doors = name, {}, [], []; self.spots, self.zones, self.real, self.runs = [], [], False, {}; self.fits = None
    def set(self, x, y, z, n, f='north', half=None):
        if n is None: self.at.pop((x, y, z), None); return
        base = n[:-5] if n.endswith('_slab') else n[:-7] if n.endswith('_stairs') else n
        assert n in ('water', 'upper') or base in kit.BLOCKS, 'no such block: ' + n
        if f in STEP and base in kit.BLOCKS and kit.BLOCKS[base]['kind'] in ('line', 'bar'): f = 'y' # (a line with no way given hangs)
        self.at[(x, y, z)] = (n, f, half)
    def box(self, x0, y0, z0, x1, y1, z1, n, f='north', half=None):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1): self.set(x, y, z, n, f, half)
    def walls(self, x0, y0, z0, x1, y1, z1, n):
        self.box(x0, y0, z0, x1, y1, z0, n); self.box(x0, y0, z1, x1, y1, z1, n, 'south'); self.box(x0, y0, z0 + 1, x0, y1, z1 - 1, n, 'west'); self.box(x1, y0, z0 + 1, x1, y1, z1 - 1, n, 'east')
    def row(self, x, y, z, names, f='north', step=(1, 0)):
        """Names side by side ('.': leave it), from x on."""
        for i, n in enumerate(names.split() if isinstance(names, str) else names):
            if n != '.': self.set(x + i * step[0], y, z + i * step[1], n, f)
    def win(self, a, y0, b, y1, at, f='north', glass='sky', frame='chrome', ends=None):
        """One window, `a`..`b` along the wall that stands at `at`, `y0`..`y1` high; `ends`: other glass for its first and last panels."""
        for i in range(a, b + 1):
            for y in range(y0, y1 + 1):
                n = f'win_{frame}_{"view" if self.real else ends if ends and i in (a, b) else glass}' + ('_up' if y > y0 else '')
                self.set(*((i, y, at) if f in ('north', 'south') else (at, y, i)), n, f)
        self.wins.append((y0, y1, f, a, b, at, frame))
    def door(self, x, y, z, n, f='north', side='left'):
        """One block of door, `side`: the way it slides, or where it's hung. What's over it is held clear."""
        self.set(x, y, z, n, f, side); [self.set(x, y + i, z, 'upper') for i in range(1, 3 if n.startswith(('garage', 'shoji_wide')) else 2)]; self.doors.append((x, y, z, f))
    def stair(self, x, y, z, way, n, stuff, under='wood_amber', rail=None, kind=''):
        """n steps going up `way`, boxed in underneath; `rail`: 'left' or 'right' of them as you climb, a handrail that runs with them (`kind='_steel'`: a steel one)."""
        dx, dz = STEP[way]
        if rail: [self.set(x + dx * i, y + i + 1, z + dz * i, 'stair_rail' + kind + ('_l' if rail == 'left' else ''), way) for i in range(n)]
        for i in range(n): self.set(x + dx * i, y + i, z + dz * i, stuff + '_stairs', way, 'bottom'); [self.set(x + dx * i, k, z + dz * i, under) for k in range(y, y + i) if under]
    def tall(self, c):
        """How much of a block's space is filled, from its foot: 0 for what's walked through."""
        b = self.at.get(c)
        if not b or b[0] == 'upper' or b[0] == 'water': return 0
        k = kind(b[0])
        if k == 'slab': return 1 if b[2] == 'top' else .5
        if k in ('walk', 'line', 'bar', *kit.MOVES): return 0
        if k == 'prop' and kit.BLOCKS[b[0]].get('edge'): return 0
        return kit.BLOCKS[b[0]]['box'][4] / 16 if k == 'prop' else 1
    def reach(self, start):
        """Everywhere you can walk to from `start` (feet), doors and all, a block up at a time, never through anything."""
        clear = lambda c, h=0: self.tall(c) == 0
        def stands(x, y, z):
            """Feet in this block: on something, with room for a body."""
            t = self.tall((x, y, z)); under = self.tall((x, y - 1, z))
            return (t <= .55 and (t > 0 or under > .55)) and clear((x, y + 1, z))
        seen, go = {tuple(start)}, [tuple(start)]
        while go:
            x, y, z = go.pop()
            for dx, dz in STEP.values():
                for dy in (0, 1, -1, -2, -3):
                    n = (x + dx, y + dy, z + dz)
                    if n in seen or not stands(*n): continue
                    if self.fits and not self.fits((x, y, z), n): continue
                    if dy > 0 and not clear((x, y + 2, z)) or dy < 0 and not all(clear((n[0], y + k, n[2])) for k in range(2 - dy) if k < y + 2 - n[1]): continue
                    seen.add(n); go.append(n); break
        return seen
    def seal(self):
        """Closes what a bare post or beam leaves open at a door, and takes a drainpipe on up to the top of its wall."""
        at = self.at
        for (x, y, z), (n, f, _) in list(at.items()):
            if kind(n) in ('slide', 'auto', 'swing', 'part'):
                top = 3 if kind(n) == 'part' else 2; sx, sz = (1, 0) if f in ('north', 'south') else (0, 1)
                if at.get((x, y + top, z), ('',))[0] == 'timber_beam': at[(x, y + top, z)] = ('door_head', f, None)
                for s in (1, -1):
                    for h in range(top + 1):
                        c = (x + s * sx, y + h, z + s * sz)
                        if at.get(c, ('',))[0] == 'timber': at[c] = ('door_post', f, None)
            elif n == 'drain':
                dx, dz = STEP[f]; k = y + 1
                while (x, k, z) not in at and (b := at.get((x - dx, k, z - dz))) and kind(b[0]) in ('cube', 'turn'): at[(x, k, z)] = (n, f, None); k += 1
        # a tube that ends against another is joined to it
        base = lambda n: next((b for b in kit.ARMS if n == b or n.startswith(b + '_') and set(n[len(b) + 1:]) <= set('nesw')), None); arms = {}; ends = dict(x=('west', 'east'), y=('down', 'up'), z=('north', 'south')); far = dict(north='south', south='north', east='west', west='east', up='down', down='up')
        for (x, y, z), (n, f, _) in list(at.items()):
            if not (b := base(n)): continue
            for d in ends[f]:
                c = tuple(u + v for u, v in zip((x, y, z), OUT[d])); q = at.get(c)
                if q and q[0] == 'timber_steel' and b == 'bar_steel' and f != 'y': q = at[c] = ('bar_steel', 'y', None)
                if q and base(q[0]) == b and d not in ends[q[1]]: arms.setdefault(c, set()).add(far[d])
        for c, ds in arms.items():
            n, f, h = at[c]; turn = dict(y=dict(north='n', east='e', south='s', west='w'), x=dict(down='n', up='s', south='e', north='w'), z=dict(down='n', up='s', west='e', east='w'))[f]; at[c] = (base(n) + '_' + ''.join(w for w in 'nesw' if w in {turn[d] for d in ds}), f, h)
        # posts and beams that meet are one piece; a column of girder has its plates running up it
        for (x, y, z), (n, f, _) in list(at.items()):
            if n in BEAMS:
                if j := kit.JOINTS.get((at.get((x, y - 1, z), ('',))[0], n)): at[(x, y, z)] = (j, f, None)
                sx, sz = (1, 0) if f in ('north', 'south') else (0, 1)
                for s in (1, -1):
                    if j := kit.JOINTS.get((at.get(c := (x + s * sx, y, z + s * sz), ('',))[0], n)): at[c] = (j, f, None)
            elif n == 'girder' and any(at.get((x, y + s, z), ('',))[0] in ('girder', 'girder_post') for s in (1, -1)) and not any(at.get((x + a, y, z + b), ('',))[0] in ('girder', 'girder_post') for a, b in STEP.values()): at[(x, y, z)] = ('girder_post', f, None)
    def seen_past(self):
        """Doors with a strip open beside or over them."""
        out = []; full = lambda c: (b := self.at.get(c)) and (kind(b[0]) in ('cube', 'glass', 'clear', 'turn', 'stairs', 'upper', *kit.MOVES) or kind(b[0]) == 'prop' and kit.BLOCKS[b[0]]['box'][4] - kit.BLOCKS[b[0]]['box'][1] == 16 and kit.BLOCKS[b[0]]['box'][3] - kit.BLOCKS[b[0]]['box'][0] == 16)
        for (x, y, z), (n, f, _) in self.at.items():
            if kind(n) not in kit.MOVES: continue
            top = 3 if kind(n) in ('part', 'garage') else 2; sx, sz = (1, 0) if f in ('north', 'south') else (0, 1)
            for c in [(x, y + top, z)] + [(x + s * sx, y + h, z + s * sz) for s in (1, -1) for h in range(top)]:
                if not full(c): out.append(f"{n} {(x, y, z)}: {self.at.get(c, ('nothing',))[0]} at {c}")
        return out
    def check(self, floors=(0,), rooms=(), walks=()):
        """What's wrong with it: a gap into a room, something hung on nothing, a window off the line, a door walked into."""
        self.seal(); bad = []; at = self.at; xs, ys, zs = zip(*at); lo, hi = (min(xs) - 1, 0, min(zs) - 1), (max(xs) + 1, max(ys) + 1, max(zs) + 1)
        for x, y, z, f in self.doors: # (a step right at a door: nobody gets their head under it stood on that)
            for s in (1, -1):
                dx, dz = STEP[f]; c = (x + dx * s, y, z + dz * s)
                if .1 < self.tall(c) <= .6 and (self.tall((x, y + 2, z)) or self.tall((c[0], y + 2, c[2]))): bad.append(f'a step in the way of a door: {c} {at[c][0]}')
        seen, go = {lo}, [lo]
        while go:
            c = go.pop()
            for o in OUT.values():
                n = (c[0] + o[0], c[1] + o[1], c[2] + o[2])
                if n in seen or n in at or any(n[i] < lo[i] or n[i] > hi[i] for i in range(3)): continue
                seen.add(n); go.append(n)
        for r in rooms:
            if tuple(r) in at: bad.append(f'the middle of a room is filled: {r}')
            elif tuple(r) in seen: bad.append(f'open to the weather: the room at {r}')
        held, go = set(), [c for c in at if c[1] == 0]; held.update(go)
        while go:
            c = go.pop()
            for o in OUT.values():
                n = (c[0] + o[0], c[1] + o[1], c[2] + o[2])
                if n in at and n not in held: held.add(n); go.append(n)
            if not at[c][0].startswith(('roof_', 'ridge_', 'grate', 'rail_steel')): continue # (a course of tiles rests on the corner of the one under it)
            for a in (-1, 0, 1):
                for b in (-1, 0, 1):
                    for e in (-1, 1):
                        n = (c[0] + a, c[1] + b, c[2] + e) if a == 0 or b == 0 else (c[0] + a, c[1] + b, c[2])
                        if n in at and n not in held and at[n][0].startswith(('roof_', 'ridge_', 'grate', 'rail_steel')): held.add(n); go.append(n)
        for c in [c for c in set(at) - held if at[c][0].startswith('leaf_')]: del at[c]
        loose = sorted(set(at) - held)
        if loose: bad.append(f'{len(loose)} hung on nothing: ' + ', '.join(f'{at[c][0]} {c}' for c in loose[:4]))
        for c in loose: # (said, and then not built: nothing's left hanging in the air)
            if kind(at[c][0]) in ('prop', 'line', 'bar', 'walk'): del at[c]
        # (windows: two by two, or full height and two or four wide where you'd step out; one colour of frame; each right over the one below)
        if len({w[6] for w in self.wins}) > 1: bad.append(f'windows of {len({w[6] for w in self.wins})} colours')
        for y0, y1, f, a, b, z, _ in self.wins:
            wide = b - a + 1
            if not (wide == 2 and y1 - y0 == 1 or wide in (2, 4) and y1 - y0 == 2): bad.append(f'window out of size: {f} {a}..{b}, {y0}..{y1}')
            for w in self.wins:
                if w[2] == f and w[5] == z and w[3:5] != (a, b) and w[3] <= b and a <= w[4]: bad.append(f'windows out of line: {f} {a}..{b} and {w[3]}..{w[4]}')
            if not any(y0 - fl in (1, SILL) and y1 - fl == HEAD for fl in floors): bad.append(f'window off the line: {f} {a}..{b}, {y0}..{y1}')
        for x, y, z, f in self.doors:
            dx, dz = STEP[f]
            for h in (0, 1):
                if (c := at.get((x + dx, y + h, z + dz))) and kind(c[0]) in ('cube', 'glass', 'turn'): bad.append(f'door shut in by {c[0]} at {(x + dx, y + h, z + dz)}')
        for (x, y, z), (n, f, _) in at.items(): # (what has a front shows it; what stands against a wall stands against it)
            if not n.startswith(('vend', 'fridge', 'bookcase', 'wardrobe', 'tv', 'shelf')): continue
            dx, dz = STEP[f]; c = at.get((x + dx, y, z + dz)); b = at.get((x - dx, y, z - dz))
            if c and kind(c[0]) == 'cube': bad.append(f'{n} faces a wall: {(x, y, z)}')
            elif n.startswith('vend') and not (b and kind(b[0]) in ('cube', 'glass', 'turn', 'prop')): bad.append(f'{n} stands off its wall: {(x, y, z)}')
        for a, b in walks:
            if tuple(b) not in self.reach(a): bad.append(f'no way on foot from {a} to {b}')
        past = self.seen_past(); past and print(f'  {self.name}: you see past {len(past)} at its doors: ' + '; '.join(past[:6]))
        print(f'{self.name}: {len(at)} blocks,', 'sound' if not bad else 'WRONG\n  ' + '\n  '.join(bad)); return not bad
    def gable(self, x0, x1, z0, z1, y, k, over=2, wall=None, side=1):
        """A roof with its ridge along x over walls x0..x1, z0..z1 (an odd depth); `wall`: what the ends are filled with."""
        half = (z1 - z0) // 2 + over; mid = (z0 + z1) // 2
        for x in range(x0 - side, x1 + side + 1):
            for i in range(half):
                n = 'roof_eave_' if i == 0 else 'roof_lo_' if i % 2 == 0 else 'roof_hi_'
                self.set(x, y + i // 2, mid - half + i, n + k, 'north'); self.set(x, y + i // 2, mid + half - i, n + k, 'south')
            self.set(x, y + half // 2, mid, ('ridge_end_' if x in (x0 - side, x1 + side) else 'ridge_') + k, 'south' if x == x1 + side else 'north')
        if wall:
            for i in range(over, half + 1):
                for yy in range(y, y + i // 2):
                    for z in {mid - half + i, mid + half - i}: self.set(x0, yy, z, wall, 'west'); self.set(x1, yy, z, wall, 'east')
    def skirt(self, x0, x1, z0, z1, y, k, wide=2, up=0):
        """A roof run round the outside of walls x0..x1, z0..z1, its corners hipped."""
        for i in range(wide):
            r = wide - i; n = 'roof_eave_' if i == 0 else 'roof_lo_' if i % 2 == 0 else 'roof_hi_'; c = 'roof_eave_hip_' if i == 0 else 'roof_hip_lo_' if i % 2 == 0 else 'roof_hip_hi_'; yy = y + i // 2
            for x in range(x0 - r + 1, x1 + r): self.set(x, yy, z0 - r, n + k, 'north'); self.set(x, yy, z1 + r, n + k, 'south')
            for z in range(z0 - r + 1, z1 + r): self.set(x0 - r, yy, z, n + k, 'west'); self.set(x1 + r, yy, z, n + k, 'east')
            self.set(x0 - r, yy, z0 - r, c + k, 'north'); self.set(x1 + r, yy, z0 - r, c + k, 'east'); self.set(x1 + r, yy, z1 + r, c + k, 'south'); self.set(x0 - r, yy, z1 + r, c + k, 'west')
    def ground(self, x, z, h, top, under='soil'):
        """Ground whose surface is at height h, to the nearest quarter."""
        n = round(h * 4); full, rest = divmod(n, 4)
        if full > 1 or rest: self.box(x, 0, z, x, full - (1 if rest else 2), z, under)
        self.set(x, full if rest else full - 1, z, f'{top}_l{rest}' if rest else top)
    def blob(self, x, y, z, r, n, flat=.75, seed=0, thin=.0):
        """A crown of leaves, ragged at the edge."""
        R = int(r + 1); new = []
        for i in range(-R, R + 1):
            for j in range(-R, R + 1):
                for k in range(-R, R + 1):
                    if (i * i + k * k + (j / flat) ** 2) ** .5 + 1.3 * kit.H(i + x, j + y, k + z, seed) < r + .5 and (x + i, y + j, z + k) not in self.at and kit.H(i, j, k, seed + 9) >= thin: self.set(x + i, y + j, z + k, n); new.append((x + i, y + j, z + k))
        for c in list(new): # (nothing left hanging by itself)
            if not any((c[0] + o[0], c[1] + o[1], c[2] + o[2]) in self.at for o in OUT.values()): self.at.pop(c, None); new.remove(c)
        for c in new:
            if any((c[0] + o[0], c[1] + o[1], c[2] + o[2]) not in self.at for o in OUT.values()): self.set(*c, n + '_out', SIDES[int(4 * kit.H(*c, 3))])
    def put(self, other, dx, dy, dz, turn=0):
        """Another plan, stood there, turned so many quarters (clockwise from above)."""
        for (x, y, z), (n, f, h) in other.at.items():
            for _ in range(turn % 4): x, z = -z, x
            if f in ALONG: self.at[(x + dx, y + dy, z + dz)] = (n, f if f == 'y' or turn % 2 == 0 else 'xz'['zx'.index(f)], h); continue
            self.at[(x + dx, y + dy, z + dz)] = (n, SIDES[(TURN[f] + turn) % 4], h)
    def dark(self, start, least=7):
        """Where you can walk, under a roof, that lamps don't reach."""
        lit, go = {}, []
        for c, (n, *_) in self.at.items():
            k = kind(n) if n != 'water' else ''
            if k in ('', 'slab', 'stairs', 'upper'): continue
            if l := kit.BLOCKS[n]['light']: lit[c] = l; go.append(c)
        go.sort(key=lambda c: -lit[c]); stops = {c for c, b in self.at.items() if kind(b[0]) in ('cube', 'glass', 'turn')}
        while go:
            nx = []
            for c in go:
                for o in OUT.values():
                    n = (c[0] + o[0], c[1] + o[1], c[2] + o[2])
                    if n not in stops and lit[c] - 1 > lit.get(n, 0): lit[n] = lit[c] - 1; nx.append(n)
            go = nx
        roof = {}
        for x, y, z in stops:
            if self.at[(x, y, z)][0].startswith(('leaf_', 'trunk', 'bark', 'girder', 'cord')): continue
            roof[(x, z)] = max(roof.get((x, z), -99), y)
        bad = sorted(c for c in self.reach(start) if roof.get((c[0], c[2]), -99) > c[1] and max(lit.get(c, 0), lit.get((c[0], c[1] + 1, c[2]), 0)) < least)
        if bad: print(f'{self.name}: {len(bad)} DARK, such as', bad[::max(1, len(bad) // 6)][:7])
    # ---- where people go: seats and beds are found from what's there (by zone); the rest are said
    def zone(self, name, x0, z0, x1, z1, y0=0, y1=99): self.zones.append((name, x0, y0, z0, x1, y1, z1))
    def spot(self, zone, kind, x, y, z, f='north', h=0): self.spots.append([zone, kind, (x, y, z), f, h, (x, y, z)])
    def people(self, start):
        """Finds the seats and beds, and where you stand to get to each; what can't be got to is said."""
        self.dark(start); can = self.reach(start); bad = []
        for (x, y, z), (n, f, _) in sorted(self.at.items(), key=lambda q: (q[1][0] != 'home_bed', q[0])): # (the big bed first: whoever's down first in a family's list has it)
            if n not in SEATS: continue
            q = next((q[0] for q in self.zones if q[1] <= x <= q[4] and q[2] <= y <= q[5] and q[3] <= z <= q[6]), None)
            if not q: continue
            kind, h = SEATS[n]
            if kind == 'floor': # (a cushion: to whatever it's drawn up to)
                f = next((g for g, (dx, dz) in STEP.items() if self.at.get((x + dx, y, z + dz), ('',))[0] in ('kotatsu', 'table', 'court_table', 'court_table_set')), f)
            dx, dz = STEP[f]; near = [(x + dx, y, z + dz), (x + dz, y, z + dx), (x - dz, y, z - dx), (x + dx + dz, y, z + dz + dx), (x + dx - dz, y, z + dz - dx), (x - dx, y, z - dz), (x + 2 * dz, y, z + 2 * dx), (x - 2 * dz, y, z - 2 * dx)]
            s = next((c for c in near if c in can and self.tall(c) == 0), None)
            if s: self.spots.append([q, kind, (x, y, z), f, h, s])
            else: bad.append(f'{n} {(x, y, z)}')
        for zone, kind, c, f, h, s in self.spots:
            if s not in can: bad.append(f'{zone}.{kind} {c}')
        print(f'{self.name}: {len(self.spots)} spots', ('CAN\'T BE GOT TO: ' + ', '.join(bad)) if bad else '')
        d = kit.RES / 'city'; (d / (self.name + '.spots')).write_text('\n'.join(' '.join(map(str, (q, k, *c, f, h, *s))) for q, k, c, f, h, s in self.spots) + '\n', encoding='utf8', newline='\n')
    # ---- a run: from place to place, each got to by one move. (What a Kata body can do, with a little in hand)
    def course(self, name, start, legs):
        """legs: (how, (x, y, z)) with the block your feet end in. Says what can't be done; saved as city/NAME.course for the game."""
        at, bad = tuple(start), []; stands = lambda c: self.tall((c[0], c[1] - 1, c[2])) > .3 or 0 < self.tall(c) <= .6 or self.at.get((c[0], c[1] - 1, c[2]), ('',))[0] in LINES
        room = lambda c: self.tall(c) <= .6 and self.tall((c[0], c[1] + 1, c[2])) == 0
        for i, (how, to) in enumerate(legs):
            to = tuple(to); far = math.dist(at[::2], to[::2]); gap, up = max(0, far - 1), to[1] - at[1]; why = None
            if how not in MOVES: why = f'no such move ({", ".join(MOVES)})'
            elif how != 'swing' and not stands(to): why = 'nothing to stand on there'
            elif how != 'swing' and not room(to): why = 'no room to stand there'
            elif how == 'walk': why = None if to in self.reach(at) else 'no way on foot'
            else:
                g, u, d = MOVES[how]
                if gap > g + max(0, -up) * .35 * (how == 'jump'): why = f'gap {gap:.1f}, most is {g}'
                elif up > u: why = f'{up} up, most is {u}'
                elif -up > d: why = f'{-up} down, most is {d}'
                elif how in ('jump', 'drop'):
                    for k in range(1, int(far * 2)):
                        t = k / (far * 2); c = (math.floor(at[0] + .5 + (to[0] - at[0]) * t), math.floor(at[1] + up * t + 1.2 * math.sin(math.pi * t) + .6), math.floor(at[2] + .5 + (to[2] - at[2]) * t))
                        if c not in (at, to) and self.tall(c) > .6 and not c[1] < max(at[1], to[1]): why = f'{self.at[c][0]} in the way at {c}'; break
            if why: bad.append(f'leg {i + 1}, {how} {at} to {to}: {why}')
            at = to
        print(f'{self.name}: run "{name}", {len(legs)} moves,', 'can be done' if not bad else 'CAN\'T BE DONE\n  ' + '\n  '.join(bad)); self.runs[name] = [['start', *start]] + [[h, *t] for h, t in legs]
        (kit.RES / 'city' / (self.name + '.course')).write_text('\n\n'.join(n + '\n' + '\n'.join(' '.join(map(str, l)) for l in ls) for n, ls in self.runs.items()) + '\n', encoding='utf8', newline='\n'); return not bad
    def vines(self, gap=5, seed=0):
        """Vines from the undersides of the boughs, wherever there's room to swing on one: hanging from the leaves or the wood itself, to a hand's reach off the ground."""
        at = self.at; low = {}; got = []; hung = lambda n: n.startswith(('leaf_', 'bark')) or n.endswith(('bark', 'moss'))
        for (x, y, z), (n, *_) in at.items(): low.setdefault((x, z), []).append(y)
        for v in low.values(): v.sort()
        got += [c for c, b in at.items() if b[0].startswith('line_') and b[1] == 'y' and at.get((c[0], c[1] + 1, c[2]), ('',))[0] != b[0]]; was = len(got) # (never in the way of one hung on purpose)
        spots = []
        for (x, y, z), (n, f, h) in at.items():
            if not hung(n) or kind(n) not in ('cube', 'turn', 'glass', 'clear') or (x, y - 1, z) in at: continue
            under = max((q for q in low[x, z] if q < y), default=None)
            if under is None or y - under < 7 or at[x, under, z][0].startswith('leaf_'): continue
            spots.append((kit.H(x, z, y, seed), x, y, z, under))
        for _, x, y, z, u in sorted(spots):
            if any(abs(x - a) + abs(z - b) < gap and abs(y - c) < 14 for a, c, b in got): continue
            end = max(u + 3 + int(2 * kit.H(x, z, 7)), y - 13)
            if y - end < 4 or any((x + i, k, z + j) in at for k in range(end - 1, y - 1) for i in (-1, 0, 1) for j in (-1, 0, 1)): continue
            [self.set(x, k, z, 'line_vine', 'y') for k in range(end, y)]; got.append((x, y, z))
        print(self.name + ':', len(got) - was, 'vines to swing on'); return got[was:]
    def crest(self):
        """A ridge sits on the tiles that run up to it: half a block higher where the last course is a low one."""
        for (x, y, z), (n, f, h) in list(self.at.items()):
            if not n.startswith('ridge_') or '_hi_' in n: continue
            for s in (1, -1):
                q = self.at.get((x, y, z + s) if f in ('north', 'south') else (x + s, y, z))
                if q and q[0].startswith(('roof_lo_', 'roof_eave_')): self.at[x, y, z] = (n.replace('ridge_end_', 'ridge_end_hi_') if 'end' in n else n.replace('ridge_', 'ridge_hi_'), f, h); break
    def crowns(self):
        """What of a crown is seen has sprays standing out of it; what's inside is plain. (The hills round the town, half a million leaves, get a lighter one, and only at the ends of their boughs.)"""
        hid = lambda c: (b := self.at.get(c)) is not None and (b[0].startswith('leaf_') or kind(b[0]) in ('cube', 'turn'))
        for c, (n, f, h) in list(self.at.items()):
            if not n.startswith('leaf_') or n.split('_')[1] not in ('green', 'deep', 'sakura', 'maple', 'pine'): continue
            if self.name.startswith('town_') and n not in ('leaf_pine', 'leaf_pine_bough'): continue
            n0 = '_'.join(n.split('_')[:2]); bare = sum(not hid((c[0] + a, c[1] + b, c[2] + d)) for a, b, d in OUT.values())
            if self.name.startswith('town_'): self.at[c] = ('leaf_pine_bough', SIDES[int(4 * kit.H(*c, 3))], None) if bare >= 3 and kit.H(*c, 6) < .62 else ('leaf_pine', 'north', None)
            elif n in (n0, n0 + '_out'): self.at[c] = (n0 + '_out', SIDES[int(4 * kit.H(*c, 3))], None) if bare >= (3 if n0 == 'leaf_pine' and n == n0 else 1) else (n0, 'north', None)
    def ladders(self):
        """A ladder stands flat against the wall it goes up: turned to it and fixed to it, whichever way its place was set down."""
        at = self.at; done = set()
        for c in sorted(at):
            if c in done or at[c][0] not in kit.LADDERS: continue
            run = [c]
            while (q := (c[0], run[-1][1] + 1, c[2])) in at and at[q][0] in kit.LADDERS: run.append(q)
            done.update(run); n = len(run); best = None
            for s, (dx, dz) in STEP.items():
                by = [at.get((x + dx, y, z + dz)) for x, y, z in run]; off = [at.get((x - dx, y, z - dz)) for x, y, z in run]
                wall = sum(b is not None and (kind(b[0]) in ('cube', 'turn') and not b[0].startswith('leaf_')) for b in by) / n; near = sum(b is not None and self.tall((x + dx, y, z + dz)) >= .9 for b, (x, y, z) in zip(by, run)) / n; shut = sum(self.tall((x - dx, y, z - dz)) > .3 for x, y, z in run) / n
                k = (wall, near) if wall >= .5 else (0, near); v = k[0] * 2 + k[1] - shut
                if (wall >= .5 or near >= .6) and (best is None or v > best[0]): best = (v, s, wall >= .5)
            if best is None: continue
            f = SIDES[(TURN[best[1]] + 2) % 4]
            for q in run: at[q] = (kit.LADDERS[at[q][0]][0 if best[2] else 1], f, None)
    def save(self):
        """Names, then runs along x: `y z x n i` for n of name i from x."""
        self.crest(); self.seal(); self.crowns(); self.ladders(); self.write()
    def write(self):
        """Just as it is."""
        names, runs = [], []; key = lambda c: c[0] + ('' if kind(c[0]) in ('cube', 'glass', 'clear', 'water', 'upper') else '[' + (c[1] if kind(c[0]) != 'slab' else '') + ('/' + c[2] if c[2] else '') + ']')
        for (y, z, x), c in sorted(((y, z, x), key(c)) for (x, y, z), c in self.at.items()):
            if c not in names: names.append(c)
            i = names.index(c)
            if runs and runs[-1][0] == y and runs[-1][1] == z and runs[-1][4] == i and runs[-1][2] + runs[-1][3] == x: runs[-1][3] += 1
            else: runs.append([y, z, x, 1, i])
        d = kit.RES / 'city'; d.mkdir(exist_ok=True); (d / (self.name + '.txt')).write_text('\n'.join(names) + '\n\n' + '\n'.join(' '.join(map(str, r)) for r in runs) + '\n', encoding='utf8', newline='\n')
# a move: the widest gap (clear blocks between), how far up, how far down
MOVES = dict(walk=(0, 1, 3), jump=(4, 1, 7), charged=(2.5, 3, 7), vault=(2, 1.5, 3), climb=(1, 4, 0), wallrun=(9, 2, 4), kick=(4, 2, 4), drop=(3, 0, 12), swing=(6, 3, 5), rope=(24, 2, 2), ladder=(1, 30, 30), bounce=(5, 6, 9), zip=(48, 1, 30), slide=(30, 0, 20), fan=(4, 10, 2), play=(9, 6, 9))
BEAMS = {b for _, b in kit.JOINTS}
def load(name):
    """A place as it was saved."""
    p = Plan(name); a, b = (kit.RES / 'city' / (name + '.txt')).read_text(encoding='utf8').split('\n\n', 1); names = []
    for l in a.split('\n'):
        n, _, s = l.rstrip(']').partition('['); f, _, h = s.partition('/'); names.append((n, f or 'north', h or None))
    for l in b.split('\n'):
        if l.strip():
            y, z, x, k, i = map(int, l.split())
            for q in range(k): p.at[(x + q, y, z)] = names[i]
    return p
LINES = {n for n, b in kit.BLOCKS.items() if b['kind'] in ('line', 'bar')}
SEATS = dict(court_chair=('seat', .51), chair=('seat', .52), stool=('seat', .78), sofa=('seat', .59), bench=('seat', .46), bench_round=('seat', .5), cushion=('floor', .16), futon=('bed', .15))
SEATS.update({n: b['seat'] for n, b in kit.BLOCKS.items() if 'seat' in b}) # (a kit's own: BLOCKS[name]['seat'] = ('seat', height))
def kind(n): return n if n in ('water', 'upper') else 'slab' if n.endswith('_slab') else 'stairs' if n.endswith('_stairs') else kit.BLOCKS[n]['kind']
FACES = {'down': ((0, 0, 1), (1, 0, 1), (1, 0, 0), (0, 0, 0)), 'up': ((0, 1, 0), (1, 1, 0), (1, 1, 1), (0, 1, 1)), 'north': ((1, 1, 0), (0, 1, 0), (0, 0, 0), (1, 0, 0)), 'south': ((0, 1, 1), (1, 1, 1), (1, 0, 1), (0, 0, 1)), 'west': ((0, 1, 0), (0, 1, 1), (0, 0, 1), (0, 0, 0)), 'east': ((1, 1, 1), (1, 1, 0), (1, 0, 0), (1, 0, 1))}
OUT = {'down': (0, -1, 0), 'up': (0, 1, 0), 'north': (0, 0, -1), 'south': (0, 0, 1), 'west': (-1, 0, 0), 'east': (1, 0, 0)}
_quads = {}
def quads(n, f, h):
    """The faces of one block at the origin: (corners, uv, texture, which way it shuts against)."""
    k = (n, f, h)
    if k in _quads: return _quads[k]
    out = []; kd = kind(n)
    if n == 'upper': return []
    if n == 'water': els = [dict(a=(0, 0, 0), b=(16, 14, 16), t='water', f={})]; b = None
    elif kd in ('slab', 'stairs'):
        b = kit.BLOCKS[n[:-5] if kd == 'slab' else n[:-7]]; t = b['tex']; m = dict(up=t[0], down=t[1])
        els = [kit.el(0, 8 if h == 'top' else 0, 0, 16, 16 if h == 'top' else 8, 16, t[2], **m)]
        if kd == 'stairs': els.append(kit.el(0, 0 if h == 'top' else 8, 0, 16, 8 if h == 'top' else 16, 8, t[2], **m)) # (its back's to the way it faces, as the game has it)
    else:
        b = kit.BLOCKS[n]; els = b['els'] if 'els' in b else [kit.el(0, 0, 0, 16, 16, 16, b['tex'][2], up=b['tex'][0], down=b['tex'][1])]
    whole = kd in ('cube', 'glass', 'turn', 'clear')
    for e in els:
        for fc, cs in FACES.items():
            t = e['f'].get(fc, e['t'])
            if not t: continue
            tn, at = kit.refs(t) if t != 'water' else ('water', None); u = [0, 0, 16, 16] if t == 'water' else kit.uv(e, fc, tn, at) if not (whole) else [0, 0, 16, 16]
            p = np.array([[e['a'][i] + (e['b'][i] - e['a'][i]) * c[i] for i in range(3)] for c in cs], float) / 16
            if e.get('r'): w = np.radians(e['r'][0]); o = np.array(e['r'][1]) / 16; q = p - o; p = np.stack([q[:, 0], q[:, 1] * np.cos(w) - q[:, 2] * np.sin(w), q[:, 1] * np.sin(w) + q[:, 2] * np.cos(w)], 1) + o
            if e.get('ry'): w = np.radians(e['ry']); q = p - .5; p = np.stack([q[:, 0] * np.cos(w) + q[:, 2] * np.sin(w), q[:, 1], q[:, 2] * np.cos(w) - q[:, 0] * np.sin(w)], 1) + .5
            if f in ALONG: p = p if f == 'y' else p[:, [0, 2, 1]] if f == 'z' else p[:, [1, 0, 2]]
            for _ in range(0 if f in ALONG else TURN[f] if kd not in ('cube', 'glass', 'clear', 'water') else 0): p = np.stack([1 - p[:, 2], p[:, 1], p[:, 0]], 1)
            uv = np.array([[u[0], u[1]], [u[2], u[1]], [u[2], u[3]], [u[0], u[3]]]) / 16
            shut = None
            if whole or n == 'water':
                shut = OUT[fc]
                for _ in range(TURN[f] if kd == 'turn' else 0): shut = (-shut[2], shut[1], shut[0])
            out.append((p, uv, tn, shut))
    _quads[k] = out; return out
@contextlib.contextmanager
def turn_at(most=4):
    """Only so many pictures drawn at once on this PC, whoever's asking."""
    d = pathlib.Path(tempfile.gettempdir()) / 'kata_draw'; d.mkdir(exist_ok=True); f = None
    while f is None:
        for i in range(most):
            h = open(d / str(i), 'a+')
            try: h.seek(0); msvcrt.locking(h.fileno(), msvcrt.LK_NBLCK, 1); f = h; break
            except OSError: h.close()
        else: time.sleep(.4)
    try: yield
    finally: f.seek(0); msvcrt.locking(f.fileno(), msvcrt.LK_UNLCK, 1); f.close()
def shot(plan, out, eye, to, fov=50, size=(1600, 1000), night=False, sun=(-.62, .62, -.72)):
    names = sorted(kit.TEX); ix = {n: i for i, n in enumerate(names)}; ix['water'] = len(names); rows = []
    solid = {k for k, c in plan.at.items() if kind(c[0]) in ('cube', 'glass', 'turn')}; wet = {k for k, c in plan.at.items() if c[0] == 'water'}; clear = {k for k, c in plan.at.items() if kind(c[0]) == 'clear'}
    for (x, y, z), (n, f, h) in plan.at.items():
        if (x, y, z) in solid and all((x + a, y + b, z + c) in solid for a, b, c in OUT.values()): continue
        light = 0 if n in ('water', 'upper') or kind(n) in ('slab', 'stairs') else kit.BLOCKS[n]['light']
        tone = int(3 * kit.H(x, y, z, 21)) if n in TONES else 0
        for p, uv, t, shut in quads(n, f, h):
            if tone: t = kit.toned(t, tone)
            if shut:
                o = (x + shut[0], y + shut[1], z + shut[2])
                if o in solid or n == 'water' and o in wet or (x, y, z) in clear and o in clear: continue
            r = np.empty(22, np.float32); r[:12] = (p + (x, y, z)).ravel(); r[12:20] = uv.ravel(); r[20] = ix[t]; r[21] = light if light > 5 and glows(n, t) else 0; rows.append(r)
    with tempfile.TemporaryDirectory() as d:
        fp = pathlib.Path(d) / 'faces.bin'
        with open(fp, 'wb') as o:
            o.write(struct.pack('<iii', *size, int(night))); o.write(struct.pack('<10f', *eye, *to, fov, *sun)); o.write(struct.pack('<i', len(names) + 1))
            for n in names: a = np.asarray(kit.TEX[n].convert('RGBA')).astype(np.uint32); o.write(struct.pack('<ii', a.shape[1], a.shape[0])); o.write((a[..., 3] << 24 | a[..., 0] << 16 | a[..., 1] << 8 | a[..., 2]).astype('<u4').tobytes())
            o.write(struct.pack('<iiI', 1, 1, 235 << 24 | 0x4f9fc4)); o.write(struct.pack('<i', len(rows))); o.write(np.stack(rows).astype('<f4').tobytes())
        with turn_at(): subprocess.run([JAVA, '-Xmx3g', str(HERE / 'Draw.java'), str(fp), str(out)], check=True)
TONES = set(kit.TONES)
def glows(n, t): return t not in ('metal_grey', 'concrete', 'concrete_dark', 'wood_amber', 'wood_charred') and (t != 'palette' or n in ('signal', 'lantern', 'toro', 'lantern_white')) and not (n.startswith('win_') and not t.endswith('glass'))
