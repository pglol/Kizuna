"""A place, laid out by hand, block by block. A plan's x runs along the street, z back from it (fronts face north, to z below 0), y up.
shot() draws it (Draw.java); save() writes it for the game to build (CityPlan reads it): both from the very same plan."""
import pathlib, struct, subprocess, sys, tempfile, json
import numpy as np
import kit
HERE = pathlib.Path(__file__).resolve().parent
JAVA = 'C:/Program Files/Java/jdk-21/bin/java'
TURN = {'north': 0, 'east': 1, 'south': 2, 'west': 3}; SIDES = ('north', 'east', 'south', 'west')
STEP = {'north': (0, -1), 'east': (1, 0), 'south': (0, 1), 'west': (-1, 0)}
# What every building keeps to, so they belong to one street. (Measures of the ground are in docs/KIZUNA_MAP.md.)
STOREY = 4           # floor to floor: three clear, and the floor above
DOOR = 2             # a door's height, and never less over a doorstep
SILL, HEAD = 2, 3    # a window stands on the second block over its floor and ends on the third
PITCH, EAVE = 2, 2   # tiled roofs rise one in two and stand two out
class Plan:
    def __init__(self, name): self.name, self.at, self.wins, self.doors = name, {}, [], []
    def set(self, x, y, z, n, f='north', half=None):
        if n is None: self.at.pop((x, y, z), None); return
        base = n[:-5] if n.endswith('_slab') else n[:-7] if n.endswith('_stairs') else n
        assert n in ('water', 'upper') or base in kit.BLOCKS, 'no such block: ' + n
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
                n = f'win_{frame}_{ends if ends and i in (a, b) else glass}' + ('_up' if y > y0 else '')
                self.set(*((i, y, at) if f in ('north', 'south') else (at, y, i)), n, f)
        self.wins.append((y0, y1, f, a, b, at, frame))
    def door(self, x, y, z, n, f='north', side='left'):
        """One block of door, `side`: the way it slides, or where it's hung. What's over it is held clear."""
        self.set(x, y, z, n, f, side); [self.set(x, y + i, z, 'upper') for i in range(1, 3 if n.startswith(('garage', 'shoji_wide')) else 2)]; self.doors.append((x, y, z, f))
    def stair(self, x, y, z, way, n, stuff, under=True):
        """n steps going up `way`, boxed in underneath."""
        dx, dz = STEP[way]
        for i in range(n): self.set(x + dx * i, y + i, z + dz * i, stuff + '_stairs', way, 'bottom'); [self.set(x + dx * i, k, z + dz * i, 'wood_amber') for k in range(y, y + i) if under]
    def tall(self, c):
        """How much of a block's space is filled, from its foot: 0 for what's walked through."""
        b = self.at.get(c)
        if not b or b[0] == 'upper' or b[0] == 'water': return 0
        k = kind(b[0])
        if k == 'slab': return 1 if b[2] == 'top' else .5
        if k in ('walk', *kit.MOVES): return 0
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
                    if dy > 0 and not clear((x, y + 2, z)) or dy < 0 and not all(clear((n[0], y + k, n[2])) for k in range(2 - dy) if k < y + 2 - n[1]): continue
                    seen.add(n); go.append(n); break
        return seen
    def check(self, floors=(0,), rooms=(), walks=()):
        """What's wrong with it: a gap into a room, something hung on nothing, a window off the line, a door walked into."""
        bad = []; at = self.at; xs, ys, zs = zip(*at); lo, hi = (min(xs) - 1, 0, min(zs) - 1), (max(xs) + 1, max(ys) + 1, max(zs) + 1)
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
        for a, b in walks:
            if tuple(b) not in self.reach(a): bad.append(f'no way on foot from {a} to {b}')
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
                for yy in range(y, y + i // 2 + (1 if half % 2 and i == half else 0)):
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
            self.at[(x + dx, y + dy, z + dz)] = (n, SIDES[(TURN[f] + turn) % 4], h)
    def save(self):
        """Names, then runs along x: `y z x n i` for n of name i from x."""
        names, runs = [], []; key = lambda c: c[0] + ('' if kind(c[0]) in ('cube', 'glass', 'clear', 'water', 'upper') else '[' + (c[1] if kind(c[0]) != 'slab' else '') + ('/' + c[2] if c[2] else '') + ']')
        for (y, z, x), c in sorted(((y, z, x), key(c)) for (x, y, z), c in self.at.items()):
            if c not in names: names.append(c)
            i = names.index(c)
            if runs and runs[-1][0] == y and runs[-1][1] == z and runs[-1][4] == i and runs[-1][2] + runs[-1][3] == x: runs[-1][3] += 1
            else: runs.append([y, z, x, 1, i])
        d = kit.RES / 'city'; d.mkdir(exist_ok=True); (d / (self.name + '.txt')).write_text('\n'.join(names) + '\n\n' + '\n'.join(' '.join(map(str, r)) for r in runs) + '\n', encoding='utf8', newline='\n')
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
            for _ in range(TURN[f] if kd not in ('cube', 'glass', 'clear', 'water') else 0): p = np.stack([1 - p[:, 2], p[:, 1], p[:, 0]], 1)
            uv = np.array([[u[0], u[1]], [u[2], u[1]], [u[2], u[3]], [u[0], u[3]]]) / 16
            shut = None
            if whole or n == 'water':
                shut = OUT[fc]
                for _ in range(TURN[f] if kd == 'turn' else 0): shut = (-shut[2], shut[1], shut[0])
            out.append((p, uv, tn, shut))
    _quads[k] = out; return out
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
        subprocess.run([JAVA, '-Xmx3g', str(HERE / 'Draw.java'), str(fp), str(out)], check=True)
TONES = set(kit.TONES)
def glows(n, t): return t not in ('metal_grey', 'concrete', 'concrete_dark', 'wood_amber', 'wood_charred') and (t != 'palette' or n in ('signal', 'lantern', 'toro', 'lantern_white')) and not (n.startswith('win_') and not t.endswith('glass'))
