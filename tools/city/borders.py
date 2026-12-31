"""The edge of the map, five ways, each 64 along and 40 deep (z -6..33, the pavement in front counted in). Whatever goes out at one end of a piece
comes in at the other (Edge.set turns x round), so any number of them stand side by side and no seam shows.
  border_ridge  a hill behind its retaining wall: mandarin terraces with their monorail, a slope held in a grid of concrete, a pylon in its clearing
  border_cliff  jointed rock round a waterfall; the walkway round it is shut by a rockfall, the hanging bridge with it
  border_sea    a sea wall with its tide gate, a beach out of season, a jetty, and a breakwater of tetrapods across the way out
  border_wood   rice, scarecrows and drying racks; then a boar fence, and cedars too thick to see into
  border_rail   a brick embankment with the line along it, every arch under it shut for a reason of its own
What stops you is always in sight: a fence and a notice, water, rock, a wall beside the line. The last three blocks are the edge itself (z 31 on)."""
import math
from plan import Plan, OUT, SIDES
from kit import H, BLOCKS
B, L = 'borders_', 64
smooth = lambda t: (t := min(1, max(0, t))) * t * (3 - 2 * t)
def noise(x, z, cell, seed):
    """Soft rises and falls, -1 to 1, the same at both ends of a piece (cell goes into 64)."""
    n = L // cell; u, v = (x % L) / cell, z / cell; i, j = int(u), math.floor(v); a, b = smooth(u - i), smooth(v - j); g = lambda p, q: H(p % n, q + 50, seed)
    return 2 * ((g(i, j) * (1 - a) + g(i + 1, j) * a) * (1 - b) + (g(i, j + 1) * (1 - a) + g(i + 1, j + 1) * a) * b) - 1
class Edge(Plan):
    def __init__(self, name): super().__init__(name); self.leaves = {}
    def set(self, x, y, z, *a, **k): super().set(x % L, y, z, *a, **k)
    def get(self, x, y, z): return self.at.get((x % L, y, z), ('',))[0]
    def b(self, x, y, z, n, f='north', half=None): self.set(x, y, z, B + n, f, half)
    def land(self, x, z, h, top, under='soil', deep=5, foot=0, layer=True):
        """Ground whose surface is `h` up, to the nearest quarter; under it only as much as could ever show."""
        n = round(h * 4) if layer else round(h) * 4; full, rest = divmod(n, 4); y = full if rest else full - 1
        for yy in range(max(foot, y - deep), y): self.set(x, yy, z, under)
        self.set(x, foot, z, under); self.set(x, y, z, f'{top}_l{rest}' if rest else top)
        if top == 'turf' and under == 'soil' and y > foot: self.set(x, y - 1, z, 'turf') # (a step down shows grass hanging over it, not bare earth)
        return y
    def surface(self, x, z, y=60):
        """The first clear block over the ground."""
        while y > -9 and self.get(x, y, z) in ('', 'water') : y -= 1
        return y + 1
    # ---- what grows: crowns are gathered first and put up together, so they close over one another and there's nothing inside them
    def crown(self, x, y, z, r, n, flat=.75, seed=0, thin=.05):
        R = int(r + 1)
        for i in range(-R, R + 1):
            for j in range(-R, R + 1):
                for k in range(-R, R + 1):
                    c = ((x + i) % L, y + j, z + k)
                    if z + k <= 33 and (i * i + k * k + (j / flat) ** 2) ** .5 + 1.2 * H(i + x, j + y, k + z, seed) < r + .5 and H(i, j, k, seed + 9) >= thin: self.leaves.setdefault(c, n)
    def broad(self, x, z, h, r, n, seed=0, bark='bark'):
        y = self.surface(x, z); self.box(x, y, z, x, y + h, z, bark)
        for k, (dx, dz, dy) in enumerate(((0, 0, 1), (2, 1, -1), (-2, 1, 0), (0, -2, -1), (1, 2, 0), (-1, -1, 1))): self.crown(x + dx, y + h + dy, z + dz, r - .5 * (k % 2), n, .7, seed + k)
    def cedar(self, x, z, h, seed=0, bare=.42, n='leaf_pine', wide=2.7):
        """Straight up, bare below, a spire of leaves over that."""
        y = self.surface(x, z); self.box(x, y, z, x, y + h, z, B + 'cedar'); b = int(h * bare)
        for j in range(b, h + 3):
            t = (j - b) / (h + 3 - b); r = wide * (1 - t) ** .8 * (.72 + .28 * ((j + seed) % 3)) + .35
            for i in range(-3, 4):
                for k in range(-3, 4):
                    if math.hypot(i, k) + .5 * H(x + i, j, z + k, seed) < r + .3 and z + k <= 33: self.leaves.setdefault(((x + i) % L, y + j, z + k), n)
    def bamboo(self, x, z, h, seed=0):
        y = self.surface(x, z); self.box(x, y, z, x, y + h, z, 'bar_bamboo', 'y')
        for j in range(int(h * .5), h + 2):
            for i, k in ((0, 0), (1, 0), (-1, 0), (0, 1), (0, -1), (1, 1), (-1, -1)):
                if H(x + i, j, z + k, seed) < (.16 if (i, k) == (0, 0) else .5 - .22 * abs(j / h - .85)) and self.get(x + i, y + j, z + k) == '' and z + k <= 33: self.b(x + i, y + j, z + k, 'sasa', SIDES[int(4 * H(x, j, k))])
    def leaf(self):
        """Puts the crowns up: ragged where they're seen, hollow inside, nothing hanging by itself."""
        new = {c: n for c, n in self.leaves.items() if c not in self.at}; near = lambda c: (((c[0] + a) % L, c[1] + b, c[2] + d) for a, b, d in OUT.values())
        held = {c for c in new if any(q in self.at and q not in new for q in near(c))}; go = list(held)
        while go:
            for q in near(go.pop()):
                if q in new and q not in held: held.add(q); go.append(q)
        for c in held:
            if all(q in held or q in self.at for q in near(c)):
                if all(q in held for q in near(c)): continue
                self.set(*c, new[c])
            else: self.set(*c, new[c] + '_out', SIDES[int(4 * H(*c, 3))])
        self.leaves = {}
    def tidy(self, what):
        """Takes away any `what` that isn't joined, face to face, to something that stands."""
        near = lambda c: (((c[0] + a) % L, c[1] + b, c[2] + d) for a, b, d in OUT.values()); loose = {c for c, b in self.at.items() if b[0].startswith(what)}; go = [c for c in loose if any(q in self.at and q not in loose for q in near(c))]; loose.difference_update(go)
        while go:
            for q in near(go.pop()):
                if q in loose: loose.discard(q); go.append(q)
        for c in loose: del self.at[c]
    def scatter(self, n, x0, z0, x1, z1, on, what, seed):
        for i in range(n):
            x, z = x0 + int((x1 - x0 + 1) * H(i, 1, seed)), z0 + int((z1 - z0 + 1) * H(i, 2, seed)); y = self.surface(x, z)
            if self.get(x, y - 1, z).startswith(on) and self.get(x, y, z) == '' and not self.get(x, y - 1, z).startswith(B + 'mikan'): self.set(x, y, z, what[int(len(what) * H(i, 3, seed))], SIDES[i % 4])
    def street(self, top='paving', drain=True):
        """The pavement every piece has: a kerb at -6, a strip for poles, four clear, a covered gutter at the foot of whatever stands behind."""
        self.box(0, 0, -5, L - 1, 0, -1, top); self.box(0, 0, -6, L - 1, 0, -6, 'kerb')
        if drain: self.box(0, 0, -1, L - 1, 0, -1, 'drain_grate')
    def poles(self, wires=True, z=-5):
        """Every 32 a pole with its lamp and its wires (they run on into the next piece); a lamp alone between."""
        for i, x in enumerate((8, 40)):
            self.box(x, 1, z, x, 9, z, 'pole'); self.set(x, 5, z, 'street_lamp'); self.set(x, 2, z, 'pole_ad'); self.set(x, 10, z, 'pole_arms', 'east'); i or self.set(x, 8, z, 'pole_box')
        for x in range(L) if wires else ():
            if x not in (8, 40): e = min((x - q for q in (8, 40, 72, -24)), key=abs); self.set(x, 10, z, 'wire' if abs(e) < 5 else 'wire_fall' if abs(e) == 5 else 'wire_low', 'north' if e > 0 else 'south')
        for x in (24, 56): self.box(x, 1, z, x, 4, z, 'pole'); self.set(x, 5, z, 'street_lamp')

# ------------------------------------------------------------------------------------------------ the hill
def ridge():
    """Street level is 1. Terraces at 6, 10, 14 and 18; the pylon's clearing at 18; the crest at 26, a boar fence along it from end to end."""
    p = Edge('border_ridge'); p.street(); K, F = B + 'kenchi', B + 'frame'
    hill = lambda x, z: 6 + 20 * smooth((z - 1) / 27) + 1.5 * noise(x, z, 16, 3) * min(1, z / 5) - max(0, z - 28) * .8
    steps = ((1, 6), (6, 10), (11, 14), (16, 18)); farm = lambda x, z: next(h for q, h in reversed(steps) if z >= q)
    # the lie of the land: each column says how high, what of, and what shows where it's cut
    for x in range(L):
        for z in range(1, 34):
            h, top, under, layer = hill(x, z), 'turf', 'soil', True
            if 12 < x < 35 and z < 21: h, top, under, layer = farm(x, z), 'turf', 'ishigaki', False
            elif 35 <= x <= 60 and z < 30:
                q = 6 if z < 3 else 4 + z if z < 15 else 18; k = smooth(max(0, 38 - x, x - 58) / 3 if z > 14 or x > 58 else 0); h = q * (1 - k) + hill(x, z) * k; under = B + 'cliff_moss'
                if z < 3: h, top, layer = 6, B + 'path', False
            elif z > 14 and noise(x, z, 8, 9) > -.1 or x < 12: top = B + 'litter'
            if (12 < x < 35 or 33 < x < 62) and z >= 21 and h > 19: under = B + 'cliff_moss'
            p.land(x, z, h, top, under, layer=layer)
    # the wall along the street: blocks laid on their corners, a cap of concrete, pipes to let the water out
    p.box(0, 0, 0, L - 1, 4, 0, K); p.box(0, 5, 0, L - 1, 5, 0, F)
    for i, x in enumerate(range(1, L, 4)):
        if not (12 < x < 42 or 57 < x < 63): p.b(x, 3 + i % 2, -1, 'weep')
    for x, n in ((3, 3), (4, 2), (11, 2), (63, 2)): [p.set(x, 5 - i, -1, 'line_vine', 'y') for i in range(n)]
    # two ways up through it, five steps each between walls: the farmer's to the west, the pylon men's to the east
    def slot(x0, way):
        s = 1 if way == 'east' else -1; p.box(x0, 1, 0, x0, 6, 1, None); p.set(x0, 0, 0, 'flagstone'); p.set(x0, 0, 1, 'flagstone')
        for i in range(1, 6): p.box(x0 + s * i, 1, 1, x0 + s * i, 8, 1, None); p.box(x0 + s * i, 1, 0, x0 + s * i, 6, 0, None); p.box(x0 + s * i, 1, 0, x0 + s * i, min(5, i + 1), 0, K); p.set(x0 + s * i, min(6, i + 2), 0, F + '_slab', half='bottom')
        p.stair(x0 + s, 1, 1, way, 5, 'flagstone', K)
        for i in range(0, 7): [p.set(x0 + s * i, y, 2, K) for y in range(1, 5)]; p.set(x0 + s * i, 5, 2, F)
        p.box(x0 - s, 1, 1, x0 - s, 5, 1, K)
    slot(20, 'west'); slot(35, 'east')
    # ---- the orchard: field walls four high, stones left jutting from them for a way up, trees in rows
    for q, h in steps[1:]:
        for x in range(13, 35): p.box(x, h - 5, q, x, h - 2, q, 'ishigaki'); p.set(x, h - 1, q, 'ishigaki' if H(x, q) > .3 else 'rock')
    for x0, y, z in ((14, 6, 5), (24, 10, 10), (14, 14, 15)): [p.set(x0 + i, y + i, z, 'ishigaki_slab', half='top') for i in range(3)]
    for q, h, a in ((3, 6, 14), (8, 10, 15), (13, 14, 14), (18, 18, 15)):
        for x in range(a, 35, 3):
            if h == 6 and 21 < x < 31 or abs(x - 31) < 2 or p.get(x, h, q): continue
            p.b(x, h, q, 'mikan_1' if H(x, q, 4) > .5 else 'mikan_2', SIDES[int(4 * H(x, q, 6))])
    for x, y, z, n in ((20, 10, 7, 'crate'), (19, 10, 9, 'crates'), (30, 14, 12, 'crates'), (29, 14, 12, 'crate'), (28, 18, 17, 'crate'), (30, 18, 19, 'crates'), (33, 18, 19, 'crates')): p.b(x, y, z, n, SIDES[x % 4])
    p.set(22, 14, 12, 'bin', 'north'); p.b(33, 10, 9, 'sluice', 'east')
    # the monorail: a cart and its tractor at the top of the wall, one rail straight up over the lot at forty-five
    p.b(31, 6, 0, 'mono_cart', 'south'); p.b(31, 6, 1, 'mono_engine', 'south'); [p.set(x, 5, z, 'deck') for x in (30, 31, 32) for z in (0, 1)]
    for i in range(13):
        y, z = 6 + i, 2 + i; p.b(31, y, z, 'mono_up', 'south'); g = p.surface(31, z, y - 1)
        for yy in range(g, y): p.b(31, yy, z, 'mono_leg')
    for z in range(15, 21):
        p.b(31, 18, z, 'mono' if z != 19 else 'mono_cart')
        if z == 15: [p.b(31, y, z, 'mono_leg') for y in range(14, 18)]
    # the packing shed, cut in under the bottom terrace: its roof's on a level with the grass
    p.box(22, 1, 0, 29, 5, 5, None); p.box(22, 0, 0, 29, 0, 5, 'concrete'); p.box(22, 5, 0, 29, 5, 5, 'metal_rust')
    p.box(21, 1, 1, 21, 5, 5, 'wood_charred'); p.box(30, 1, 1, 30, 4, 5, 'wood_charred'); p.box(22, 1, 5, 29, 4, 5, 'wood_charred'); p.box(21, 1, 0, 21, 5, 0, K); p.box(30, 1, 0, 30, 4, 0, K)
    p.row(22, 4, 0, ['timber_beam'] * 8); [p.box(x, 1, 0, x, 4, 0, 'timber') for x in (22, 29)]; p.row(22, 4, 3, ['timber_beam'] * 8)
    for x in (24, 27): p.set(x, 4, 2, 'strip_light'); p.set(x, 4, 4, 'strip_light')
    p.b(23, 1, 1, 'stand'); [p.b(x, 1, 4, 'trays') for x in (22, 23, 24)]; [p.b(x, 2, 4, 'trays') for x in (22, 23, 24)]; p.set(25, 1, 4, 'workbench'); p.set(26, 1, 4, 'workbench'); p.b(26, 2, 4, 'radio'); p.b(28, 1, 4, 'scales'); p.b(29, 1, 4, 'crates', 'west'); p.b(29, 2, 4, 'crate', 'west'); p.b(29, 1, 3, 'crates', 'west'); p.b(29, 1, 2, 'crate', 'west'); p.set(28, 1, 1, 'pallet'); p.b(28, 2, 1, 'crates'); p.set(27, 2, 4, 'posters'); p.set(27, 1, 4, 'stool')
    for x in (23, 24, 25, 26): p.set(x, 4, -1, 'play_awning')
    p.set(27, 4, -1, 'play_awning'); p.set(28, 4, -1, 'play_awning')
    # the cellar they keep them in through the winter: in by a drain mouth in the third wall, or down its air shaft; and someone's moved in
    p.box(22, 9, 16, 30, 13, 20, 'ishigaki'); p.box(23, 10, 17, 29, 12, 19, None); p.box(23, 9, 17, 29, 9, 19, B + 'path'); p.box(23, 13, 17, 29, 13, 19, 'wood_charred')
    p.box(20, 9, 12, 22, 12, 18, 'ishigaki'); p.box(21, 10, 11, 21, 11, 18, None); p.box(22, 10, 18, 22, 11, 18, None); p.box(21, 9, 11, 21, 9, 18, 'gravel'); p.set(21, 12, 11, 'flagstone')
    p.set(21, 12, 10, 'line_vine', 'y')
    p.box(26, 9, 17, 28, 9, 19, 'tatami'); p.b(27, 10, 18, 'kotatsu_mikan'); [p.set(x, 10, z, 'cushion') for x, z in ((26, 18), (28, 18), (27, 17), (27, 19))]
    p.set(27, 12, 18, 'lantern_white'); p.set(24, 12, 18, 'lantern_white'); p.b(21, 11, 14, 'bulkhead', 'west')
    p.set(29, 10, 17, 'bookcase', 'west'); p.set(29, 10, 19, 'bookcase', 'west'); p.set(29, 11, 17, 'bookcase', 'west'); p.b(29, 10, 18, 'radio', 'west'); [p.b(x, y, 19, 'trays') for x in (24, 25) for y in (10, 11)]; p.b(26, 10, 19, 'crates'); p.set(28, 11, 19, 'posters'); p.set(25, 10, 17, 'plant_2')
    p.box(23, 13, 17, 23, 18, 17, None); p.set(23, 10, 17, 'play_mat'); [p.set(x, 18, z, 'rock_slab', half='bottom') for x, z in ((22, 16), (22, 17), (22, 18), (24, 16), (24, 17), (24, 18), (23, 18))]
    # ---- the slope that's held: beams of sprayed concrete, four by four, grass in the squares; the steel steps up it
    for x in range(42, 59):
        for z in range(3, 15):
            y = 3 + z
            if x in (42, 46, 50, 54, 58) and z not in (3, 7, 11, 14): p.set(x, y, z, F + '_stairs', 'south', 'bottom'); p.set(x, y - 1, z, F)
            elif x in (42, 46, 50, 54, 58) or z in (3, 7, 11, 14): p.set(x, y, z, F); p.set(x, y - 1, z, F)
            else: p.set(x, y, z, None); p.set(x, y - 1, z, 'turf'); p.set(x, y, z, 'turf_l1' if H(x, z, 12) > .45 else 'turf_l2')
        p.set(x, 5, 2, B + 'path')
    for x in range(35, 42):
        for z in range(3, 15): p.land(x, z, min(18, max(6, 4 + z + .6 * noise(x, z, 4, 2))), 'turf', B + 'cliff_moss')
    for z in range(3, 15): p.set(56, 3 + z, z, 'grate_step', 'south'); p.set(56, 2 + z, z, F)
    for x in range(41, 58): p.set(x, 6, 0, 'rail_steel', 'south')
    p.b(47, 6, 1, 'sign_slope'); p.b(36, 1, -5, 'sign_route')
    # ---- the pylon, in the clearing kept for it: a line sagging away each side to the next one along
    cx, cz, y0 = 41, 21, 18
    for x in range(38, 59):
        for z in range(15, 30): p.land(x, z, 18, 'turf' if (x + z) % 7 or H(x, z) > .5 else 'gravel', B + 'cliff_moss')
    for r, a, b in ((2, 0, 10), (1, 10, 30)):
        for y in range(y0 + a, y0 + b):
            for sx in (-r, r):
                for sz in (-r, r): p.b(cx + sx, y, cz + sz, 'pylon_leg')
            for i in range(1 - r, r):
                if r == 2 and y - y0 < 2: continue # (room to walk in under it)
                [p.b(cx + i, y, cz + s, 'pylon_x', 'east') for s in (-r, r)]; [p.b(cx + s, y, cz + i, 'pylon_x') for s in (-r, r)]
    p.box(cx - 2, y0 + 10, cz - 2, cx + 2, y0 + 10, cz + 2, 'grate'); p.box(cx - 1, y0 + 30, cz - 1, cx + 1, y0 + 30, cz + 1, 'grate')
    p.box(cx, y0 + 31, cz, cx, y0 + 33, cz, B + 'pylon_leg'); p.b(cx - 1, y0 + 2, cz - 2, 'pylon_plate')
    # rails at the clearing's edge, a bench on the view, the fence along the back of everything
    for x in range(43, 59):
        if x not in (55, 56, 57, 50): p.set(x, 18, 15, 'rail_steel', 'south')
    for x in (45, 46, 52, 53): p.set(x, 18, 16, 'bench', 'north')
    for x in range(13, 35): (x == 31) or p.b(x, 18, 20, 'deerfence_wired')
    p.b(19, 18, 19, 'sign_fence'); p.b(28, 18, 19, 'sign_fence')
    for x in range(L): y = p.surface(x, 30); p.b(x, y, 30, 'deerfence'); (p.surface(x + 1, 30) != y or p.surface(x - 1, 30) != y) and p.b(x, y + 1, 30, 'deerfence')
    for x in (12, 30, 48, 60): y = p.surface(x, 30) - 1; p.b(x, y, 29, 'sign_keep') if p.get(x, y, 29) == '' else None
    # three stone Jizo in a niche of the wall
    p.box(59, 1, 0, 61, 2, 0, None); p.box(59, 3, 0, 61, 3, 0, 'flagstone'); [p.b(x, 1, 0, 'jizo') for x in (59, 60, 61)]; p.box(59, 1, 1, 61, 2, 1, 'ishigaki')
    # ---- the woods: bamboo down to the wall at the west, broad crowns up the hill, cedars behind the fence
    for i in range(46):
        x, z = 1 + int(11 * H(i, 1, 90)), 2 + int(12 * H(i, 2, 90))
        if all(p.get(x + a, p.surface(x + a, z + b) - 1, z + b) != 'bar_bamboo' for a in (-1, 0, 1) for b in (-1, 0, 1)): p.bamboo(x, z, 10 + int(5 * H(i, 3, 90)), i)
    for i, (x, z, h, r, n) in enumerate(((4, 17, 5, 3.2, 'leaf_deep'), (11, 18, 4, 2.8, 'leaf_green'), (63, 6, 4, 3, 'leaf_green'), (61, 12, 5, 3.2, 'leaf_deep'), (0, 23, 4, 3.2, 'leaf_green'), (8, 24, 4, 3, 'leaf_deep'), (15, 25, 4, 3.1, 'leaf_green'), (22, 24, 4, 3, 'leaf_maple'), (28, 26, 4, 3.2, 'leaf_deep'), (35, 24, 4, 2.8, 'leaf_green'), (62, 20, 5, 3.2, 'leaf_green'), (37, 8, 4, 2.6, 'leaf_green'), (60, 27, 5, 3, 'leaf_deep'), (4, 27, 4, 3.2, 'leaf_green'), (19, 28, 4, 3, 'leaf_deep'), (12, 22, 4, 3, 'leaf_green'), (2, 20, 5, 3, 'leaf_deep'), (6, 21, 4, 2.8, 'leaf_maple'), (9, 28, 4, 3.2, 'leaf_deep'), (26, 23, 3, 2.6, 'leaf_green'), (18, 23, 3, 2.6, 'leaf_deep'), (32, 27, 4, 3, 'leaf_green'), (0, 11, 4, 2.8, 'leaf_deep'), (0, 28, 5, 3.2, 'leaf_green'), (14, 28, 4, 2.8, 'leaf_green'))): p.broad(x, z, h, r, n, i * 9)
    for i in range(24): p.cedar(int(1 + i * 2.67), 31 + i % 3, 9 + (i * 5) % 5, i, .15, wide=2.8)
    p.leaf(); p.tidy(B + 'sasa')
    p.scatter(190, 0, 1, 63, 29, ('turf', B + 'litter'), ('fern', 'fern', 'shrub', 'azalea', 'hydrangea', 'fern'), 33)
    # (the wires last, so nothing's planted on them)
    for y in (39, 43, 47):
        for s in (-1, 1):
            for i in range(2, 6): p.b(cx, y, cz + s * i, 'pylon_arm', 'north')
            p.b(cx, y, cz + s, 'pylon_arm'); p.b(cx, y - 1, cz + s * 5, 'insulator'); p.b(cx, y - 2, cz + s * 5, 'power_tie')
            for d in range(1, L): # (a chain between two hooks, near enough: down three and a half at the middle)
                sag = lambda t: round(-13.6 * (1 - (2 * t / L - 1) ** 2)); a, e = 4 * (y - 1) + sag(d), max(-1, min(1, sag(d + 1) - sag(d))); q = a if e >= 0 else a - 1; X, Z = cx + d, cz + s * 5
                p.b(X, q // 4, Z, f'power_{("dn", "lv", "up")[e + 1]}_{q % 4}'); w = p.get(X - 1, q // 4, Z)
                if d > 1 and not w.startswith(B + 'power'): hi = X if p.get(X - 1, q // 4 - 1, Z).startswith(B + 'power') else X - 1; p.b(hi, q // 4 - (hi == X), Z, 'power_tie')
    p.poles(); return p

# ------------------------------------------------------------------------------------------------ the cliff
def cliff():
    """A bay in the rock with a pool in it, open to the street. The walkway round it is at 9, the ledges the ropeway runs between at 20 and 17, the top at 25."""
    p = Edge('border_cliff'); p.street(); C, M, W = B + 'cliff', B + 'cliff_moss', B + 'cliff_wet'
    rim = lambda x: 2 + 16 * math.sqrt(1 - ((x - 32.5) / 17.6) ** 2) if abs(x - 32.5) < 17.6 else 2
    def post(x, z):
        """Which of the rock's standing pieces this is part of, and where its middle is."""
        i, j = x // 4, z // 4; best = None
        for a in (-1, 0, 1):
            for b in (-1, 0, 1):
                u, v = i + a, j + b; px, pz = 4 * u + 3.4 * H(u % 16, v, 1), 4 * v + 3.4 * H(u % 16, v, 2); d = (px - x) ** 2 + (pz - z) ** 2
                if best is None or d < best[0]: best = (d, u % 16, v, px, pz)
        return best[1:]
    top = {}
    for x in range(L):
        for z in range(0, 34):
            if z < rim(x): continue
            u, v, px, pz = post(x, z); d = max(0, pz - rim(px % L if 0 <= px else px + L)); h = 11 + 14 * (1 - math.exp(-d / 2.8)) + 4.4 * (H(u, v, 3) - .5) * (1 if d < 9 else .4)
            if 47 <= x and z >= 9 and z < 25 and x < 63: h = 25
            if 11 <= x <= 16 and 9 <= z <= 12: h = 20
            if 47 <= x <= 50 and 8 <= z <= 11: h = 17
            if 28 <= x <= 37: h = 13 if z < 22 else 25 if z > 22 or not 31 <= x <= 34 else 13
            top[x, z] = max(6, round(h))
    wet = lambda x, z: 27 <= x <= 38 and z < 25
    for (x, z), h in top.items():
        n = min([top.get(((x + a) % L, z + b), h) for a, b in ((1, 0), (-1, 0), (0, 1), (0, -1))] + ([1] if z < 20 and any(z + b < rim((x + a) % L) for a, b in ((1, 0), (-1, 0), (0, -1))) else []))
        for y in range(max(0, min(n - 1, h - 3)), h): p.set(x, y, z, W if wet(x, z) else M if H(x // 2, y // 2, z // 2, 8) > .78 or y == h - 1 and H(x, z, 6) > .5 else C)
        p.set(x, 0, z, C)
        if h >= 20 and z > rim(x) + 4 and not wet(x, z): p.set(x, h - 1, z, 'turf' if noise(x, z, 8, 5) > -.35 else M)
    # the floor of the bay: flagstones to the street, gravel, a pool under the fall that drains away beneath them
    pool = lambda x, z: ((x - 32.5) / 10.4) ** 2 + ((z - 14) / 4.7) ** 2 < 1
    for x in range(L):
        for z in range(0, 20):
            if (x, z) in top: continue
            if pool(x, z) and not (x < 31 and z > rim(x) - 2.6): [p.set(x, y, z, 'water') for y in (0, -1)]; p.set(x, -2, z, W)
            else: p.set(x, 0, z, W if pool(x, z) or z > 13 else 'flagstone' if z < 8 + noise(x, z, 4, 1) else 'gravel')
    for x in range(20, 46):
        for z in range(8, 19):
            if p.get(x, 0, z) == 'gravel' and any(p.get(x + a, 0, z + b) == 'water' for a, b in ((1, 0), (-1, 0), (0, 1))) and H(x, z, 4) > .35: p.set(x, 1, z, W + '_slab' if H(x, z) > .4 else 'rock_slab', half='bottom')
    for z in range(0, 10): [p.set(x, 0, z, 'drain_grate', 'east') for x in (32, 33)]
    # the fall: over the top, onto a shelf half way, over that, and into the pool; behind the lower half, a hollow
    for x in range(31, 35):
        for z in range(23, 34): p.set(x, 24, z, 'water'); p.set(x, 25, z, None); p.set(x, 23, z, W)
        p.set(x, 24, 22, B + 'fall_lip'); [p.b(x, y, 22, 'fall') for y in range(13, 24)]
        for z in (19, 20, 21): p.set(x, 12, z, 'water'); p.set(x, 11, z, W)
        p.set(x, 12, 22, 'water'); p.set(x, 11, 22, W)
        p.b(x, 12, 18, 'fall_lip'); [p.b(x, y, 18, 'fall') for y in range(1, 12)]; p.b(x, 1, 17, 'foam'); p.b(x, 13, 21, 'foam'); p.set(x, 0, 18, 'water'); p.set(x, -1, 18, W)
    p.b(30, 1, 17, 'foam'); p.b(35, 1, 17, 'foam'); [p.set(x, 0, z, W) for x in (28, 29, 30) for z in (17, 18)]
    p.box(29, 1, 19, 36, 4, 25, None); p.box(29, 0, 19, 36, 0, 25, 'flagstone'); p.box(28, 0, 19, 28, 7, 26, W); p.box(37, 0, 19, 37, 7, 26, W); p.box(28, 0, 26, 37, 7, 26, W); p.box(29, 5, 19, 36, 6, 25, W)
    for x, y, z in ((29, 1, 19), (29, 2, 19), (36, 1, 19), (36, 2, 19), (36, 3, 19), (36, 1, 20), (36, 4, 20), (29, 4, 20), (29, 4, 19), (36, 4, 19), (36, 1, 25), (29, 1, 25), (29, 2, 25), (36, 2, 25)): p.set(x, y, z, W)
    p.box(29, 1, 18, 30, 4, 19, None) ; p.set(30, 1, 19, None)
    p.b(32, 1, 25, 'fudo'); p.b(31, 1, 25, 'candles'); p.b(33, 1, 25, 'candles'); p.set(34, 1, 25, 'toro'); p.set(30, 1, 25, 'toro'); p.box(30, 4, 21, 35, 4, 21, 'line_rope', 'x')
    p.box(29, 5, 23, 29, 12, 23, None); p.box(29, 5, 23, 29, 13, 23, 'line_chain', 'y'); p.box(28, 7, 22, 28, 13, 24, W); p.box(29, 5, 24, 29, 13, 24, W)
    # ---- the path: a gate on the street, steps cut in the rock, then planks on brackets all round the bay, and the bridge back across
    p.box(5, 1, 2, 14, 12, 2, None)
    for i in range(8): p.set(5 + i, 1 + i, 2, 'flagstone_stairs', 'east', 'bottom'); [p.set(5 + i, y, 2, C) for y in range(1, 1 + i)]; [p.set(5 + i, y, 1, 'ishigaki') for y in range(1, min(8, i + 2) + 1)]; p.set(5 + i, min(9, i + 3), 1, 'ishigaki_slab', half='bottom')
    for x in (13, 14): [p.set(x, y, 2, C) for y in range(1, 9)]; [p.set(x, y, 1, 'ishigaki') for y in range(1, 9)]; p.set(x, 9, 1, 'ishigaki_slab', half='bottom')
    for x in range(3, 16): # (the rock's only drawn a few deep: made whole behind what's cut away)
        for y in range(0, 13): [p.set(x, y, z, C) for z in (3, 4) if p.get(x, y, z) == '' and z >= rim(x) and top.get((x, z), 0) > y]
    p.box(3, 0, 0, 4, 0, 2, 'flagstone'); p.box(3, 1, 1, 4, 5, 2, None); p.box(3, 1, 2, 4, 5, 2, None)
    ring = [(x, z) for x in range(14, 52) for z in range(2, 19) if (x, z) not in top and any((x + a, z + b) in top for a, b in ((1, 0), (-1, 0), (0, 1)))]
    for x, z in ring:
        if 31 <= x <= 34: continue
        f = 'north' if (x, z + 1) in top else 'east' if (x - 1, z) in top else 'west'
        if z > 2 or x > 40: p.b(x, 8, z, 'walkway', f)
    # (what the rock did to it)
    for x, z in ring:
        if 20 <= x <= 22 or 41 <= x <= 42: p.at.pop((x, 8, z), None)
    p.b(19, 8, 13, 'walkway_bust', 'north') if p.get(19, 8, 13) else None
    for x, y, z, n in ((20, 1, 12, C), (21, 1, 12, C), (21, 1, 11, M), (20, 2, 12, M), (22, 1, 13, C), (21, 2, 12, C + '_slab'), (19, 1, 11, C + '_slab'), (42, 1, 11, C), (43, 1, 11, M), (43, 1, 10, C + '_slab'), (42, 2, 11, C + '_slab'), (22, 1, 10, 'walkway_bust')): p.set(x, y, z, n if n != 'walkway_bust' else B + n, 'east', 'bottom' if n.endswith('_slab') else None)
    # ---- the hanging bridge, a wire each side, its planks not all there
    for x in range(17, 49):
        e = min(x - 17, 48 - x); y, n = (8, 'span') if e < 3 else (8, 'span_lo') if e < 9 else (7, 'span')
        for z in (5, 6):
            if (x, z) in top: continue
            if x in (27, 28, 38): pass
            elif x in (30, 31, 35): p.set(x, y, z, 'play_loose', 'east')
            else: p.b(x, y, z, n)
            r = 'span_rope_lo' if n == 'span_lo' else 'span_rope'; p.b(x, y + 1, z, r, 'south' if z == 5 else 'north')
    for x in (16, 49):
        for z in (4, 7): [p.b(x, y, z, 'post_gate') for y in range(9, 12)] if (x, z) not in top else None
    # ---- up again: chains let down the rock for climbing by; a ledge; the ropeway's two ends; more chain to the top
    for x, z, a, b in ((47, 7, 9, 17), (48, 11, 17, 25)): p.box(x, a, z, x, b, z, 'line_chain', 'y')
    for x0, x1, y, zx, zy, f in ((13, 16, 19, 17, 22, 'east'), (47, 50, 16, 46, 19, 'west')):
        p.box(x0, y, 9, x1, y, 11, 'wood_amber'); p.box(x0, y + 1, 9, x1, y + 4, 11, None); [p.b(x1 if f == 'east' else x0, yy, z, 'post_gate') for yy in range(y + 1, zy + 1) for z in (9, 11)]; p.set(x1 if f == 'east' else x0, zy, 10, 'play_zip', f)
    p.b(14, 20, 10, 'yaen', 'east')
    # ---- the top: a hut to look at the city from, open all round, and the path on, chained off
    p.box(47, 25, 9, 62, 30, 24, None)
    for x in range(47, 63): p.set(x, 25, 12 if x < 51 else 9, 'rail_wood') if x not in (48, 49) else None
    for x in (56, 60):
        for z in (11, 15): p.box(x, 25, z, x, 27, z, 'timber')
    p.gable(56, 60, 11, 15, 28, 'grey', over=1); [p.set(x, 25, 15, 'bench', 'north') for x in (57, 58, 59)]
    for z in range(16, 31): p.set(54, 24, z, B + 'path') if p.get(54, 24, z) else None; p.set(55, 24, z, B + 'path') if p.get(55, 24, z) else None
    for x in range(L):
        if 31 <= x <= 34: continue
        y = p.surface(x, 30)
        if x in (54, 55): p.b(x, y, 30, 'chain_gate')
        elif x % 4 == 1: p.b(x, y, 30, 'post_gate')
        else: p.set(x, y, 30, 'rail_wood')
    p.b(53, 25, 29, 'sign_rockfall')
    # the street's side: a low wall to catch what falls, steel net over the worst of it, the gate and what's written on it
    for x in list(range(0, 3)) + list(range(5, 15)) + list(range(50, 64)): p.box(x, 1, 0, x, 2, 0, B + 'frame') if not 5 <= x <= 14 else p.set(x, 1, 0, B + 'frame')
    for x in range(51, 62):
        for y in range(1, 16):
            z = next((z for z in range(1, 12) if p.get(x, y, z)), None)
            if z and z > 1 and p.get(x, y, z - 1) == '': p.b(x, y, z - 1, 'net')
    for x in (1, 57, 61): p.set(x, 1, 1, C + '_slab', half='bottom'); p.set(x + 1, 1, 1, M)
    p.box(2, 1, 0, 2, 4, 0, B + 'post_gate'); p.box(5, 1, 0, 5, 4, 0, B + 'post_gate'); p.row(2, 5, 0, ['timber_beam'] * 4); p.b(3, 1, 0, 'chain_gate'); p.b(4, 1, 0, 'chain_gate'); p.b(4, 1, -2, 'frog'); p.b(6, 1, -1, 'sign_rockfall'); p.b(19, 1, -5, 'sign_fall')
    # what's in the bay to sit on and by; trees
    for x in (24, 25, 39, 40): p.set(x, 1, 6, 'bench', 'south')
    for x, z in ((20, 6), (45, 6), (24, 11), (42, 9)): p.set(x, 1, z, 'toro') if p.get(x, 1, z) == '' else None
    for x, z, h, r, n in ((18, 3, 5, 3, 'leaf_maple'), (47, 3, 4, 2.8, 'leaf_green'), (8, 8, 3, 2.4, 'leaf_green'), (4, 14, 4, 3, 'leaf_deep'), (24, 24, 4, 3, 'leaf_maple'), (40, 25, 4, 3, 'leaf_green'), (44, 16, 3, 2.4, 'leaf_maple'), (22, 28, 4, 3, 'leaf_deep'), (12, 18, 4, 3, 'leaf_green'), (61, 27, 4, 3, 'leaf_deep'), (50, 28, 4, 3, 'leaf_green')): p.broad(x, z, h, r, n, x)
    for i in range(26): p.cedar(int(1 + i * 2.5), 32 + i % 2, 9 + i * 3 % 5, i, .2, wide=2.7) if not 30 <= int(1 + i * 2.5) <= 35 else None
    for i, (x, z) in enumerate(((2, 5), (10, 5), (17, 14), (26, 21), (38, 20), (59, 5), (46, 20), (6, 21), (16, 22), (20, 19))): y = p.surface(x, z); p.set(x, y, z, 'niwaki', SIDES[i % 4])
    p.leaf(); p.scatter(150, 0, 1, 63, 29, ('turf', M), ('fern', 'fern', 'shrub', 'azalea', 'fern'), 12); p.poles(); return p

# ------------------------------------------------------------------------------------------------ the sea
def sea():
    """The road's at 1, the top of the wall at 5, the sand from 2 1/2 down to 1, the water just under that."""
    p = Edge('border_sea'); p.street('paving', False); S = B + 'seawall'
    line = lambda x: 19.5 + 1.6 * math.sin(x * math.pi / 16) + math.sin(x * math.pi / 8 + 1)
    for x in range(L):
        for z in range(4, 34):
            if z < line(x): h = 2 - max(0, z - 12) / (line(x) - 12); p.land(x, z, h, B + 'sand', B + 'sand') if h > 1.2 else p.set(x, 0, z, B + 'sand_wet')
            else:
                bed = max(-5, round(-1 - .5 * (z - line(x)))); p.set(x, bed - 1, z, B + 'sand_wet')
                for y in range(bed, 1): p.set(x, y, z, 'water')
    # the wall: its face, the walk along the top, broad steps down to the sand
    p.box(0, 0, 0, L - 1, 4, 2, S); p.box(0, 0, 3, L - 1, 2, 3, S)
    for x in range(L): p.set(x, 3, 3, S + '_stairs', 'north', 'bottom'); p.set(x, 2, 4, S + '_stairs', 'north', 'bottom'); p.set(x, 1, 4, S); p.set(x, 0, 4, S)
    for x in range(L): p.set(x, 4, 1, 'paving')
    # the tide gate, slid back along the wall: the road runs down through it to the beach
    p.box(22, 1, 0, 27, 5, 4, None); p.box(22, 0, 0, 27, 0, 5, 'concrete'); [p.set(x, 0, 0, 'drain_grate') for x in range(22, 34)]
    for x in range(22, 28):
        for z, n in ((2, 'paving_l1'), (3, 'paving_l2'), (4, 'paving_l3')): p.set(x, 1, z, n)
        p.set(x, 1, 5, B + 'sand'); p.set(x, 4, 1, 'grate'); p.set(x, 5, 1, None)
    for x in range(28, 34): p.box(x, 1, 0, x, 3, 0, 'metal_blue'); p.set(x, 4, 0, 'hazard')
    p.b(34, 5, 0, 'gatewheel', 'north'); p.b(20, 3, -1, 'sign_level'); p.b(42, 3, -1, 'sign_level')
    # stairs up to it from the road, each in a slot of the wall
    for x0, way in ((9, 'west'), (55, 'east')):
        s = -1 if way == 'west' else 1; p.box(x0, 1, 0, x0, 5, 1, None)
        for i in range(1, 5): p.box(x0 + s * i, 1, 0, x0 + s * i, 5, 0, None); p.box(x0 + s * i, 1, 0, x0 + s * i, i, 0, S); p.set(x0 + s * i, i + 1, 0, S + '_slab', half='bottom'); p.box(x0 + s * i, i, 1, x0 + s * i, 6, 1, None)
        p.stair(x0 + s, 1, 1, way, 4, S, S)
    for x in range(L):
        if p.get(x, 4, 0) == S and p.get(x, 5, 0) == '': p.set(x, 5, 0, 'rail_steel', 'south')
    [p.set(x, 5, 2, 'bench', 'south') for x in (12, 13, 36, 37, 41, 42)]; p.box(39, 1, 0, 40, 2, 0, None); p.set(39, 1, 0, 'vend_blue'); p.set(40, 1, 0, 'vend') # (in a niche of the wall, their backs to it)
    # ---- the beach hut, boarded up till summer: on posts, its tin roof a stride from the top of the wall
    for x in (6, 10, 14, 17):
        for z in (6, 9, 12): p.set(x, 1, z, B + 'sand')
    p.box(6, 2, 6, 17, 2, 14, 'deck'); p.walls(6, 3, 6, 17, 5, 12, 'wood_amber')
    for x in range(7, 17):
        if x not in (9, 13): p.box(x, 3, 12, x, 4, 12, 'wood_charred' if x % 3 else 'wood_amber'); p.b(x, 3, 13, 'yoshizu', 'south') if x % 5 != 4 else None; p.b(x, 4, 13, 'yoshizu', 'south') if x % 5 != 4 else None
    p.box(5, 6, 5, 18, 6, 14, 'metal_rust_slab', half='bottom'); p.box(6, 5, 13, 17, 5, 13, None); [p.box(x, 3, 14, x, 5, 14, 'timber') for x in (6, 10, 13, 17)]
    p.box(8, 6, 7, 15, 6, 7, 'metal_rust'); p.box(8, 7, 7, 15, 7, 7, 'wood_amber'); p.b(11, 7, 6, 'sign_hut'); p.b(9, 4, 13, 'sign_summer', 'south'); p.b(9, 4, 5, 'sign_summer', 'north'); p.b(18, 2, 8, 'iceflag'); p.b(6, 3, 13, 'glassfloats', 'south'); p.set(15, 3, 13, 'crate_stack', 'south'); p.set(16, 3, 13, 'crate_y_stack', 'south'); p.set(12, 3, 13, 'table'); p.set(18, 2, 11, 'trash'); p.set(18, 2, 10, 'drum')
    p.set(11, 2, 15, 'deck_slab', half='bottom')
    # ---- the look-out's tower, the boats, squid going round and round to dry, nets over poles
    for x in (1, 3):
        for z in (13, 15): p.box(x, 1, z, x, 5, z, 'timber')
    for x in range(0, 5):
        for z in range(12, 17): p.land(x, z, 2, B + 'sand', B + 'sand')
    for x in (1, 3):
        for z in (13, 15): p.box(x, 2, z, x, 5, z, 'timber')
    p.box(1, 6, 13, 3, 6, 15, 'deck'); p.set(2, 7, 14, 'chair', 'south'); [p.set(x, 7, 15, 'rail_wood') for x in (1, 2, 3)]; p.set(3, 7, 14, 'rail_wood', 'east'); p.b(20, 2, 14, 'sign_swim', 'north')
    [p.b(2, y, 12, 'poleladder', 'north') for y in range(2, 7)]; [p.set(2, y, 13, 'tie', 'north') for y in (3, 5)]
    for x in range(51, 62):
        for z in range(11, 14): p.land(x, z, 2, B + 'sand', B + 'sand')
    for x0, z in ((52, 12), (57, 13)): p.b(x0, 2, z, 'boat_bow'); p.b(x0 + 1, 2, z, 'boat_mid'); p.b(x0 + 2, 2, z, 'boat_mid'); p.b(x0 + 3, 2, z, 'boat_stern')
    for x in (53, 57, 61): p.b(x, 2, 6, 'squid_motor'); p.b(x, 3, 6, 'squid')
    for x in (52, 56, 60): p.box(x, 2, 9, x, 5, 9, 'bar_steel', 'y')
    for x in range(53, 60):
        if x != 56: p.set(x, 5, 9, 'bar_steel', 'x'); p.b(x, 4, 9, 'netdry'); p.b(x, 3, 9, 'netdry')
    p.b(51, 2, 7, 'glassfloats'); p.set(55, 2, 5, 'crate_y'); p.set(59, 2, 5, 'crate')
    # ---- the jetty, tyres down its sides, a red light at the end of it
    p.box(46, 0, 3, 49, 3, 27, S)
    for z in range(19, 28):
        for x in range(46, 50): p.box(x, -5, z, x, -1, z, S)
    p.box(46, 4, 0, 49, 4, 2, S); p.box(46, 5, 0, 49, 5, 0, None); [p.set(x, 5, 0, 'rail_steel', 'south') for x in range(46, 50)]; [p.set(x, 4, 3, S + '_slab', half='bottom') for x in range(46, 50)]
    for z in (8, 13, 18, 23): p.b(46, 4, z, 'bollard', 'west'); p.b(49, 4, z, 'bollard', 'east')
    for z in (20, 22, 25): p.b(45, 2, z, 'tyre', 'west') ; p.b(50, 2, z, 'tyre', 'east')
    [p.b(48, y, 26, 'beacon') for y in range(4, 8)]; p.b(48, 8, 26, 'beacon_top'); p.set(47, 4, 25, 'crate_y'); p.set(46, 4, 26, 'crate')
    def block(x, y, z): p.b(x, y, z, 'tetra_b' if H(x, y, z, 5) > .45 else 'tetra_a', SIDES[int(4 * H(x, y, z, 6))])
    for z in range(21, 29): block(51, 0, z); H(z, 1) > .4 and block(51, 1, z); block(45, 0, z) if z > 26 else None
    for x in range(45, 52): block(x, 0, 28); H(x, 2) > .5 and block(x, 1, 28)
    # ---- out across the bay, the breakwater: a bank of tetrapods; inside it, where nobody'd look, it's hollow
    p.box(5, -5, 28, 37, 1, 31, 'concrete_dark')
    for x in range(4, 39):
        for z in (27, 32): block(x, 0, z); H(x, z, 9) > .5 and block(x, 1, z)
        for z in range(28, 32): block(x, 2, z) if 5 <= x <= 37 else block(x, 1, z)
        if 6 <= x <= 36:
            for z in (29, 30): H(x // 2, z, 11) > .3 and block(x, 3, z)
    p.box(13, 1, 29, 20, 2, 30, None); p.box(13, 0, 29, 20, 0, 30, B + 'sand'); [block(x, 3, z) for x in range(12, 21) for z in (29, 30)]; p.box(21, 1, 29, 21, 4, 29, None); p.set(21, 0, 29, B + 'sand'); [block(x, y, z) for x, y, z in ((21, 2, 30), (22, 2, 29), (22, 2, 30))]; p.set(22, 1, 29, 'concrete_dark'); p.set(21, 1, 30, 'concrete_dark')
    p.b(14, 1, 30, 'bottles'); p.b(13, 1, 30, 'glassfloats'); p.b(15, 1, 30, 'cat'); p.b(18, 1, 30, 'radio'); p.set(17, 1, 30, 'cushion'); p.set(16, 1, 30, 'cushion'); p.b(19, 1, 30, 'driftwood'); p.set(13, 2, 30, 'lantern_white'); p.set(20, 1, 30, 'crate_y'); p.b(20, 2, 30, 'glassfloats')
    # the swimming line, buoy after buoy: from the jetty to the breakwater, from that to the sand, and right across the way out
    for x in range(39, 45): p.b(x, 1, 26, 'buoy' if x in (40, 43) else 'floats')
    for z in range(20, 27): p.b(2, 1, z, 'buoy' if z in (20, 23, 26) else 'floats', 'east') if p.get(2, 0, z) == 'water' else None
    for x in range(39, 69): p.b(x, 1, 31, 'buoy' if x % 4 == 0 else 'floats')
    for i in range(34): x, z = int(64 * H(i, 1, 61)), 5 + int(14 * H(i, 2, 61)); y = p.surface(x, z); p.get(x, y - 1, z) in (B + 'sand', B + 'sand_wet') and p.get(x, y, z) == '' and p.b(x, y, z, 'shells' if i % 5 else 'driftwood', SIDES[i % 4])
    p.poles(False); return p

# ------------------------------------------------------------------------------------------------ the rice and the wood
def wood():
    """The road and the fields at 1; a farm track; a boar fence; then planted cedars on ground that climbs to 6."""
    p = Edge('border_wood'); p.street(drain=False)
    up = lambda x, z: 3 if 10 <= x <= 23 and 23 <= z <= 28 else 1 + 8 * smooth((z - 19) / 14) + .7 * noise(x, z, 8, 4) * min(1, (z - 19) / 4)
    for x in range(L):
        p.set(x, 0, 0, 'water'); p.set(x, -1, 0, 'concrete_dark'); p.set(x, -1, -1, 'concrete'); p.set(x, 0, -1, 'concrete')
        for z in range(1, 34):
            if z in (1, 16): p.b(x, 0, z, 'path')
            elif z < 16:
                bund = x in (0, 21, 44); wet = 44 < x < 64; p.b(x, 0, z, 'path' if bund else 'mud') if bund or not wet else p.set(x, 0, z, 'water')
                if wet: p.b(x, -1, z, 'mud')
                if bund: p.b(x, 1, z, 'path_l1') if H(x, z, 3) > .35 else p.b(x, 1, z, 'lily')
                elif x < 21: p.b(x, 1, z, 'rice', SIDES[int(4 * H(x, z))])
                elif H(x, z, 7) > .12: p.b(x, 1, z, 'stubble') if not wet else None
            elif z < 20: p.set(x, 0, z, B + 'path' if z > 16 and z < 19 else 'turf')
            else: p.land(x, z, up(x, z), B + 'litter')
    for x in range(L):
        if x % 21 not in (5, 6): p.b(x, 1, 16, 'lily') if H(x, 5) > .72 else p.b(x, 1, 16, 'path_l1') if H(x, 9) > .5 else None
        if 1 < x % 32 < 30 and x not in (9, 10, 11, 25, 26, 27, 28, 51, 52, 53): p.b(x, 1, 1, 'lily') if H(x, 6) > .8 else p.b(x, 1, 1, 'path_l1')
    for a, b in ((9, 10), (25, 28), (52, 53)): p.box(a, 0, 0, b, 0, 0, 'deck')
    for x in (5, 33, 57): p.b(x, 1, 1, 'sluice')
    # ---- rice hung up to dry: walls of it, five poles high; a class of scarecrows straight across, standing to attention
    for x in (23, 42):
        for z in (4, 8, 13): p.box(x, 1, z, x, 6, z, 'timber')
        for z in range(4, 14):
            if z in (4, 8, 13): continue
            for y in (2, 3, 4, 5):
                if not (x == 23 and z in (10, 11) and y in (2, 3) or x == 42 and z == 6 and y < 4): p.b(x, y, z, 'sheaf', 'east')
            p.set(x, 6, z, 'bar_bamboo', 'z')
    for i, x in enumerate((2, 5, 9, 12, 16, 19, 47, 50, 53, 57, 60)):
        if x > 44: p.b(x, 0, 8, 'kakashi_leg')
        p.b(x, 1, 8, 'kakashi_leg'); p.b(x, 2, 8, 'kakashi_' + 'cabcacbacab'[i])
    p.b(26, 1, 14, 'cannon', 'north')
    # the tool shed on the bank: tin and burnt boards, a tiller in it, sacks, somebody's lunch
    for x in range(46, 53):
        for z in range(12, 17): p.box(x, 0, z, x, 0, z, B + 'path'); p.set(x, -1, z, 'soil'); p.set(x, 1, z, None)
    p.walls(47, 1, 12, 52, 3, 16, 'wood_charred'); p.box(48, 1, 16, 50, 3, 16, None); p.box(48, 3, 16, 50, 3, 16, 'timber_beam')
    for z in range(11, 19): p.box(46, 4 + (z < 14), z, 53, 4 + (z < 14), z, 'metal_rust_slab', half='bottom')
    p.box(47, 4, 12, 52, 4, 13, 'wood_charred'); p.b(49, 1, 14, 'tiller', 'south'); p.b(51, 1, 13, 'sacks', 'south'); p.b(50, 1, 13, 'sacks', 'south'); p.b(51, 2, 13, 'sacks', 'south'); p.set(48, 1, 13, 'crate_y_stack'); p.b(51, 1, 15, 'crates', 'west'); p.b(49, 3, 14, 'lamp'); p.set(51, 2, 14, 'tool_wall', 'west')
    # ---- the track: logs brought down and stacked, tarps over straw, six stone Jizo looking on; the fence
    for x in range(2, 9):
        for y, z in ((1, 18), (1, 19), (2, 18), (2, 19), (3, 19)): p.b(x, y, z, 'log')
    for x in (3, 7): p.box(x, 1, 17, x, 2, 17, B + 'stack_logs')
    for x in range(28, 34): p.b(x, 1, 19, 'jizo', 'north')
    for x in (12, 13): p.set(x, 1, 18, 'play_mat'); p.b(x, 1, 19, 'straw'); p.b(x, 2, 19, 'straw')
    for x in range(L):
        y = p.surface(x, 20)
        if x in (14, 15): continue
        if x in (39, 40, 41): p.b(x, y, 20, 'chain_gate'); continue
        p.b(x, y, 20, 'deerfence_wired'); p.b(x, y + 1, 20, 'deerfence')
    [p.b(x, 2, 19, 'sign_fence') for x in (36, 58)]
    # ---- the wood: planted in rows, bare to half way, shut overhead; a ride cut through it for the cable
    for i, z in enumerate((22, 25, 28, 31, 33)):
        for x in range(i % 2 * 2, L, 4):
            X = x + int(2 * H(x, z, 1)); Z = z - (H(x, z, 2) > .5 and z < 33)
            if 38 <= X <= 42 and Z < 27 or 10 <= X <= 23 and 22 <= Z <= 28 or (X, Z) == (40, 27): continue
            p.cedar(X, Z, 15 + int(6 * H(x, z, 3)) + i, x + z, .5 if z < 28 else .12, wide=2.7)
    for i in range(110):
        x, z = int(64 * H(i, 1, 44)), 21 + int(12.9 * H(i, 2, 44) ** .6)
        if not (37 <= x <= 43 or 9 <= x <= 24 and z < 30) and p.get(x, p.surface(x, z) - 1, z).startswith(B + 'litter'): p.cedar(x, z, 4 + i % 4, i, .1, wide=1.9)
    for x, z in ((38, 22), (42, 24), (39, 24), (41, 22)): y = p.surface(x, z); p.land(x, z, y, B + 'litter'); p.b(x, y, z, 'stump')
    # the spar: a tall one left standing, a stage round it, the line running from there out over the fields to a frame by the road
    g = p.surface(40, 27); p.box(40, g, 27, 40, 24, 27, B + 'cedar'); p.box(39, 15, 26, 41, 15, 28, 'wood_amber'); p.b(40, 15, 27, 'cedar'); [p.set(x, 14, z, 'timber_beam') for x in (39, 41) for z in (26, 28)]
    for y in range(g, 15): p.b(40, y, 28, 'poleladder', 'south')
    p.set(40, 15, 28, None); p.b(40, 15, 28, 'poleladder', 'south'); p.set(40, 18, 26, 'play_zip', 'north')
    for x in (39, 41): p.box(x, 1, 2, x, 8, 2, B + 'stack_logs')
    p.row(39, 9, 2, ['timber_beam'] * 3); p.set(40, 8, 2, 'play_zip', 'south'); [p.set(x, 1, z, 'play_mat') for x in (39, 40, 41) for z in (3, 4)]
    # ---- the bus: how it got here nobody says. Through the gap in the fence behind the logs
    b = 3; p.box(12, b - 1, 24, 20, b - 1, 27, B + 'bus_floor')
    for x in range(12, 21):
        for z, f in ((24, 'north'), (27, 'south')):
            if (x, z) in ((13, 24),): continue
            p.b(x, b, z, 'bus_wheel' if x in (14, 18) else 'bus_side', f); p.b(x, b + 1, z, 'bus_frame', f)
        for z in range(24, 28): p.b(x, b + 2, z, 'bus_roof') if (x, z) not in ((18, 25), (18, 26)) else None
    for z, k in ((25, 'r'), (26, 'l')): p.b(11, b, z, 'bus_nose_' + k, 'west'); p.b(21, b, z, 'bus_side', 'east'); p.b(11, b + 1, z, 'bus_frame', 'west'); p.b(21, b + 1, z, 'bus_frame', 'east')
    p.b(11, b + 2, 25, 'bus_board', 'west')
    for x in (15, 16, 17, 19): p.b(x, b, 26, 'bus_seat', 'west')
    p.set(20, b, 26, 'bookcase', 'west'); p.b(20, b, 25, 'candles', 'west'); p.b(14, b, 26, 'radio', 'north'); p.set(12, b, 26, 'plant_1'); p.set(13, b + 2, 23, None); p.b(16, b + 3, 25, 'litter_l1'); p.b(14, b + 3, 26, 'litter_l1'); [p.set(15, y, 23, 'line_vine', 'y') for y in (b, b + 1)]; p.set(22, b, 24, 'shrub'); p.set(19, b, 23, 'fern'); p.set(17, b, 23, 'fern'); p.set(9, 1, 21, None)
    p.leaf(); p.scatter(120, 0, 20, 63, 33, (B + 'litter', 'turf'), ('fern', 'fern', 'shrub', 'fern'), 20); p.poles(); return p

# ------------------------------------------------------------------------------------------------ the railway
def rail():
    """A brick front with eight arches in it, four either way to a pole; the line's bed at 8, the wagons' floors at 9, their loads' tops at 11 1/2."""
    p = Edge('border_rail'); p.street(); K, S = B + 'brick', B + 'frame'
    for x in range(L):
        for z in range(0, 10): p.set(x, 0, z, 'asphalt')
        p.set(x, 0, 9, 'drain_grate')
        for z in range(10, 25): p.set(x, 0, z, 'concrete')
        for z in range(20, 34): p.land(x, z, 8 if z < 25 else 8 - 6.4 * smooth((z - 24) / 9) + .5 * noise(x, z, 8, 2), B + 'ballast' if z < 25 else 'turf', 'soil', layer=z > 24)
        for z in range(10, 20): p.set(x, 7, z, B + 'ballast' if z > 11 else 'concrete'); p.set(x, 6, z, K)
    # the front: piers stood out from it, arches turned between them, a band of stone, a low parapet
    for x in range(L):
        k = x % 8; pier = k in (7, 0); p.box(x, 1, 10, x, 6, 10, K); p.set(x, 7, 10, S); p.set(x, 8, 10, K); p.set(x, 9, 10, 'coping_dark', 'east')
        if pier: p.box(x, 1, 9, x, 6, 9, K); p.set(x, 7, 9, S); p.box(x, 1, 11, x, 5, 19, K)
        else:
            p.box(x, 1, 10, x, 5, 10, None); p.set(x, 6, 10, B + 'voussoir')
            if k in (1, 6): p.set(x, 5, 10, K + '_stairs', 'west' if k == 1 else 'east', 'top')
            p.box(x, 1, 16, x, 5, 16, K)
        p.box(x, 1, 20, x, 5, 20, K)
    # each arch: 1 a shop shut for good, 2 one to let, 3 and 4 behind the builders, 5 bicycles behind a locked gate, 6 the way under, 7 a station's bricked-up doors, 8 blocks, and two machines set against them
    A = lambda i: 8 * i + 1
    p.box(A(0), 1, 11, A(0) + 5, 4, 11, 'shutter'); p.box(A(0), 5, 11, A(0) + 5, 5, 11, 'metal_grey'); p.set(A(0) + 2, 5, 10, 'store_blank'); p.b(A(0) + 1, 2, 10, 'sign_closed'); p.set(A(0) + 4, 1, 10, 'crate_stack'); p.set(A(0) + 5, 1, 10, 'crate_y')
    p.box(A(1), 1, 11, A(1) + 5, 4, 11, 'shutter_green'); p.box(A(1), 5, 11, A(1) + 5, 5, 11, 'metal_grey'); p.set(A(1) + 3, 5, 10, 'store_blank'); p.b(A(1) + 2, 3, 10, 'sign_rent'); p.set(A(1), 1, 10, 'plant_1'); p.set(A(1) + 5, 1, 10, 'trash')
    for i in (2, 3): p.box(A(i), 1, 11, A(i) + 5, 5, 11, 'siding')
    p.box(A(4), 1, 11, A(4) + 5, 5, 15, None); [p.b(x, y, 10, 'link_lock' if (x, y) == (A(4) + 2, 1) else 'link') for x in range(A(4), A(4) + 6) for y in range(1, 5)]
    for i, (x, z) in enumerate(((33, 12), (34, 12), (35, 12), (36, 12), (37, 12), (38, 12), (33, 14), (35, 14), (37, 14))): p.set(x, 1, z, ('bike', 'bike_blue', 'bike_sport', 'bike_blue', 'bike')[i % 5])
    for x in (34, 37): p.set(x, 5, 13, 'strip_light')
    p.b(A(4) + 4, 3, 9, 'sign_keep')
    # the way under: tiled to the shoulder, wet, one tube still going; shut half way with a gate
    x0 = A(5); p.box(x0, 1, 10, x0 + 5, 5, 25, None); p.set(x0, 5, 10, K + '_stairs', 'west', 'top'); p.set(x0 + 5, 5, 10, K + '_stairs', 'east', 'top')
    for z in range(11, 25): p.box(x0 - 1, 1, z, x0 - 1, 5, z, K); p.box(x0 + 6, 1, z, x0 + 6, 5, z, K); p.box(x0, 6, z, x0 + 5, 6, z, 'concrete_dark'); [p.set(x, y, z, B + ('greentile' if y < 3 else 'oldtile')) for x in (x0 - 1, x0 + 6) for y in (1, 2, 3)]
    for x in range(x0, x0 + 6): p.box(x, 1, 18, x, 4, 18, B + 'link'); p.set(x, 5, 18, 'metal_grey'); p.box(x, 1, 25, x, 5, 25, K); p.box(x, 1, 24, x, 5, 24, 'concrete_dark')
    p.b(x0 + 2, 1, 18, 'link_lock'); p.b(x0 + 2, 3, 17, 'sign_deadend'); p.set(x0 + 1, 5, 13, 'strip_light'); p.set(x0 + 4, 5, 16, 'strip_light'); p.set(x0 + 2, 5, 22, 'strip_light'); p.set(x0 + 5, 1, 20, 'barrier'); p.set(x0 + 4, 1, 20, 'barrier'); p.set(x0, 1, 21, 'trash'); p.set(x0 + 3, 1, 14, 'oil_stain')
    # the station that was here: its doors bricked up from outside; inside, everything where they left it
    p.box(48, 1, 11, 62, 5, 19, None); p.box(48, 0, 11, 62, 0, 19, 'flagstone'); p.box(47, 1, 11, 48, 5, 20, K) ; p.box(48, 6, 11, 62, 6, 19, 'concrete')
    for i, n in ((6, 'cb'), (7, 'cb')): p.box(A(i), 1, 11, A(i) + 5, 5, 11, B + n)
    for x in (55, 56): p.box(x, 1, 11, x, 5, 11, K)
    p.box(50, 1, 11, 53, 3, 11, 'plaster_grey'); p.b(51, 4, 10, 'stationname'); p.b(54, 4, 10, 'clock'); [p.set(x, y, 10, 'hoarding_top') for x in (51, 52) for y in (1, 2)]
    p.set(58, 1, 10, 'vend'); p.set(59, 1, 10, 'vend_blue'); p.set(61, 1, 10, 'bench'); p.set(57, 1, 10, 'plant_2')
    for z in range(12, 20):
        for x in (48, 63): [p.set(x, y, z, B + ('greentile' if y < 3 else 'oldtile')) for y in range(1, 6)]
    for x in range(49, 63): [p.set(x, y, 20, B + ('greentile' if y < 3 else 'oldtile')) for y in range(1, 6)]
    p.box(47, 1, 14, 48, 2, 14, None); p.door(47, 1, 14, 'steeldoor', 'west')
    for z in (12, 14, 16): p.b(53, 1, z, 'wicket')
    p.box(53, 1, 18, 53, 5, 19, 'wood_amber'); p.b(53, 2, 18, 'ticketwindow', 'west'); p.b(53, 2, 19, 'ticketwindow', 'west'); p.b(49, 2, 19, 'timetable', 'north'); p.set(50, 1, 19, 'bench', 'north'); p.set(51, 1, 19, 'bench', 'north'); p.b(51, 4, 19, 'clock', 'north'); p.set(49, 1, 12, 'postbox', 'south'); p.set(50, 1, 12, 'menu_board', 'south'); p.set(51, 2, 12, 'posters', 'south')
    for x, z in ((50, 15), (57, 14)): p.b(x, 5, z, 'oldlamp')
    p.b(61, 5, 13, 'oldlamp'); [p.set(62, 1, z, 'bench', 'west') for z in (13, 14)]; p.b(57, 3, 12, 'stationname', 'south'); p.set(61, 1, 12, 'plant_2')
    # stairs up from it, to a platform the trains go by
    p.box(54, 6, 17, 60, 7, 18, None); [p.stair(54 + 0, 1, z, 'east', 7, 'flagstone', K) for z in (17, 18)]; p.box(54, 1, 19, 61, 5, 19, K); [p.set(54 + i, i + 1, 16, 'rail_wood') for i in range(4)]
    p.box(46, 8, 17, 62, 8, 21, 'concrete'); p.box(55, 8, 17, 60, 8, 18, None)
    p.stair(61, 8, 17, 'east', 1, 'flagstone', None); p.stair(61, 8, 18, 'east', 1, 'flagstone', None); p.set(61, 7, 17, 'flagstone'); p.set(61, 7, 18, 'flagstone')
    # ---- up top: one line working, one with its wagons left on it; wires over the first; the wall that keeps the noise in
    for x in range(L): p.b(x, 8, 14, 'track'); p.b(x, 13, 14, 'catwire')
    for x in range(4, 45): p.b(x, 8, 19, 'track_old')
    p.b(45, 8, 19, 'stopblock', 'north')
    for x0, load in ((5, 'azuki ai . azuki'), (25, 'koke . azuki ai')):
        for x in range(x0, x0 + 17):
            p.b(x, 8, 19, 'bogie' if x - x0 in (2, 5, 11, 14) else 'wagon'); [p.b(x, 8, z, 'wagon_edge', f) for z, f in ((18, 'north'), (20, 'south'))]
        for i, n in enumerate(load.split()):
            if n == '.': continue
            a = x0 + 4 * i + (i > 1); p.box(a, 9, 18, a + 3, 10, 20, B + 'cont_' + n); p.box(a, 11, 18, a + 3, 11, 20, B + 'cont_' + n + '_slab', half='bottom'); p.b(a + 1, 10, 17, 'contname'); [p.b(a - 1, y, z, 'contdoor', 'west') for y in (9, 10) for z in (18, 19, 20) if p.get(a - 1, y, z) == '']
    for x in (22, 23, 24): p.b(x, 8, 19, 'buffer')
    for x in (16, 48): p.box(x, 8, 11, x, 14, 11, 'pole'); p.b(x, 13, 12, 'catarm', 'north'); p.set(x, 13, 13, 'bar_steel', 'z')
    for x in range(L):
        for y in (8, 9, 10): p.b(x, y, 24, 'noise_post' if x % 4 == 0 else 'noise')
    p.b(33, 8, 16, 'sigpost', 'west'); p.b(12, 8, 12, 'kmpost'); p.b(20, 8, 11, 'trough'); 
    for x in range(L): p.b(x, 8, 12, 'trough') if x not in (12, 16, 48) and p.get(x, 8, 12) == '' else None
    p.box(50, 9, 21, 50, 10, 21, 'timber_steel'); p.box(53, 9, 21, 53, 10, 21, 'timber_steel'); p.b(51, 10, 21, 'stationname', 'north'); p.set(56, 9, 20, 'bench', 'north'); p.set(57, 9, 20, 'bench', 'north')
    for i, (x, z, h, r, n) in enumerate(((3, 28, 9, 3.4, 'leaf_green'), (10, 30, 10, 3.6, 'leaf_deep'), (17, 28, 8, 3.2, 'leaf_green'), (24, 30, 10, 3.6, 'leaf_deep'), (31, 28, 9, 3.2, 'leaf_green'), (38, 30, 10, 3.6, 'leaf_green'), (45, 28, 9, 3.4, 'leaf_deep'), (52, 30, 9, 3.4, 'leaf_maple'), (58, 28, 9, 3.4, 'leaf_green'), (63, 31, 11, 3.4, 'leaf_deep'))): p.broad(x, z, h, r, n, i * 5, 'bark' if i % 3 else 'bark_pale')
    for i in range(22): p.cedar(int(1 + i * 2.9), 32 + i % 2, 13 + i * 3 % 6, i, .15, wide=2.8)
    p.leaf(); p.scatter(90, 0, 25, 63, 33, ('turf',), ('fern', 'shrub', 'fern', 'azalea'), 8)
    # ---- the builders: scaffold up the front of two arches, steps inside it, sheets hung over the half they've done
    for x in (17, 20, 24, 27, 30):
        for z in (6, 8): p.box(x, 1, z, x, 9, z, 'bar_steel', 'y')
    for y in (3, 7):
        for x in range(17, 31):
            for z in (7, 8): p.b(x, y, z, 'scaffold_post' if z == 8 and x in (17, 20, 24, 27, 30) else 'scaffold') if not (y == 3 and 18 <= x <= 20 and z == 7) else None
            if x not in (17, 20, 24, 27, 30): p.set(x, y + 2, 6, 'bar_steel', 'x')
    p.poles(); return p

PIECES = dict(ridge=ridge, cliff=cliff, sea=sea, wood=wood, rail=rail)
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; only = sys.argv[2].split(',') if len(sys.argv) > 2 else list(PIECES)
    for n in only:
        p = PIECES[n](); p.check(); print(len(p.at))
        for i, (e, t, f, nt) in enumerate((((6, 30, -46), (34, 12, 12), 56, False), ((32, 2.7, -17), (30, 9, 8), 80, False))): shot(p, f'{S}/{n}_{i}.png', e, t, f, (1000, 640), nt)
