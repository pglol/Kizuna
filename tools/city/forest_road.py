"""The forest road: the small drive road out to the Proving Forest, and the hills it goes through. x runs across (0..39), z along it (0, the city's end, to
149, the forest's), and at both ends the ground's at 1. South from the city: a drive-in that shut ten years ago (its udon machine never did) and a bus stop;
two lanes up between a tea hill and a wall of stone laid on its corner; one lane over a red bridge, carp streamers strung across the gorge beside it;
an old brick tunnel, open down one side to the west; then down past a shrine's hundred steps and through bamboo to the forest gate.
The shrine, Oboro Inari, stands on the very hill the tunnel goes under, and in between is a sake store nobody's unlocked in years: its well comes up in
the shrine's yard, its way in is under the bridge. Three runs: along the road, over the top, and through the inside of the hill."""
import math
from plan import Plan, STEP, LINES
from kit import H
N = 'forestroad_'; W, D = 39, 149
TOP, FOOT = 23, 4                       # the shrine's yard, and the foot of its steps
YARD = (14, 31, 75, 99)                 # the yard on the hill: x, z
GATES = range(121, 88, -4)              # the red gates up the gentler path
def ease(t): t = min(1, max(0, t)); return t * t * (3 - 2 * t)
def ramp(t, e=.12):
    """0 to 1, dead straight but for its two ends (never steeper than it has to be)."""
    t = min(1, max(0, t)); k = 1 / (1 - e); return k * t * t / (2 * e) if t < e else k * (t - e / 2) if t < 1 - e else 1 - k * (1 - t) ** 2 / (2 * e)
# ---- the road: how high (to the quarter, and never more than a quarter a block), where its middle is, its two edges
def rise(z): return round(4 * (1 + 7 * ramp((z - 17) / 33) if z <= 60 else 8 - 4 * ramp((z - 103) / 22) if z <= 127 else 4 - 3 * ramp((z - 131) / 16))) / 4
def mid(z): return round(20 - 7 * ease((z - 22) / 30) if z <= 60 else 13 - 2 * ease((z - 103) / 14) if z <= 117 else 11 + 9 * ease((z - 117) / 30))
def lanes(z): h = 3 if z < 44 else 2; return mid(z) - h, mid(z) + h
def steps(z):
    """The slope the hundred steps go up: three flights of six blocks with a landing between, and a last little one."""
    return TOP if z < 100 else 22 if z == 100 else 16 + (107 - z) if z < 107 else 16 if z < 109 else 10 + (115 - z) if z < 115 else 10 if z < 117 else 4 + (123 - z) if z < 123 else FOOT
def path(z): return min(TOP, FOOT + max(0, 125 - z) * .5)
def gorge(x, z):
    d = abs(z - 60 - 1.3 * math.sin(x * .33 + .6)) - 3; return 0 if d <= 0 else 1 if d < 1.3 else 1 + (d - 1.3) * (2.2 if z > 60 else 1.7)

def land(x, z):
    """How high the ground is off the road, and what it's covered in."""
    r = rise(z); lw, le = lanes(z); v, g = lw - 1, le + 1; west = x < lw; rough = 1.1 * (H(x // 2, z // 2, 5) - .5); gg = gorge(x, z)
    if x > 35 and 53 <= z <= 67: return 5, 'turf' # (over the dam)
    if z < 71 and gg < 1.01: return gg, 'gravel'
    if west and z < 71:
        if z < 20: return 1, 'asphalt' if x > 0 and z > 0 else 'turf'
        if z < 54: return 1, 'gravel' if 32 <= z <= 33 or 34 <= z <= 46 and 0 < x < 12 and H(x // 2, z // 2, 3) > .25 else 'turf'
        return max(1, min(gg, 1 + x * 2.2, TOP - (14 - x) * 1.35)) + (rough if z > 66 else 0), 'turf'
    if z < 71:
        if z < 21: return 1, 'turf'
        a = 1 + 12.4 * ease(1.12 - math.hypot((x - 29) / 10.5, (z - 41) / 13.5)); cut = r + min(3, (x - g) * 1.2) * ease((z - 24) / 5) * ease((52 - z) / 5)
        h = max(a, cut if x - g < 7 else a, r if x - g < 4 and z > 40 else 0)
        if x > 34: h = min(h, 1 + (39 - x) * 2.2)
        return (max(1, min(h, gg)) if z < 54 else max(1, min(gg, TOP - max(0, x - 31) * 3)) + rough), 'turf'
    if x > 31 and z >= 83 and z < 126: q = path(z); return (q if x < 36 else int(q) if x == 36 else 1 + (q - 1) * (39 - x) / 3.4), ('flagstone' if 33 <= x <= 35 else 'turf')
    if z <= 102: # the hill itself
        if YARD[0] <= x <= YARD[1] and YARD[2] <= z <= YARD[3]: return TOP, 'gravel'
        h = min(gg, TOP) if z < 75 else TOP if z < 100 else steps(z)
        if x < 14: h = min(h, TOP - (14 - x) * 1.35)
        if 72 <= z <= 101 and 4 <= x <= 8: return max(13, min(h, 15)), 'turf'
        if x < 4: return 1 + x * 2, 'turf'
        if z > 99 and x < 18: h = min(h, 16 + (102 - z) * 2.6)
        if x > 31: h = min(h, TOP - (x - 31) * 3)
        return max(1, h + rough), 'turf'
    if west: return max(1, 1 + (r - 1) * ease((x + 1.5) / max(1, v)) + rough * .8 * (0 < x < v - 1)), 'turf'
    if z < 123: return (min(steps(z), round(r) + 5) if x == g + 1 else steps(z)), 'turf'
    if z < 135: return (FOOT if x < 37 else FOOT - 1 - (x - 37) * 1.2), 'gravel' if x < 36 else 'turf'
    return max(1, 1 + (r - 1 + 2.4 * ease(1.1 - math.hypot((x - 31) / 6, (z - 141) / 6))) * min(1, (39 - x) / 4) + rough * .7 * (x > g + 1)), 'turf'

def lay(p, x, z, h, n, f='north'):
    """The top of the ground at h, to the quarter; what y it's at."""
    full, rest = divmod(round(h * 4), 4); y = full if rest else full - 1
    p.set(x, y, z, f'{n}_l{rest or 4}' if n.startswith(N) else f'{n}_l{rest}' if rest else n, f); return y
def paint(p, x, z, h):
    """One block of road: its lines, stepping over a block at a time where it bends."""
    lw, le = lanes(z); nx, bk = lanes(min(D, z + 1)), lanes(max(0, z - 1)); c, cn = mid(z), mid(min(D, z + 1)); n, f = 'asphalt', 'north'
    if x == lw: n, f = ('asphalt', 'north') if 4 <= z <= 15 else (N + 'skew', 'north') if nx[0] == lw + 1 else (N + 'skew', 'east') if bk[0] == lw + 1 else (N + 'edge', 'north')
    elif x == le: n, f = (N + 'skew', 'west') if nx[1] == le - 1 else (N + 'skew', 'south') if bk[1] == le - 1 else (N + 'edge', 'south')
    elif z < 42:
        if cn == c + 1 and x in (c, c + 1): n, f = N + 'skewmid', 'north' if x == c else 'south'
        elif cn == c - 1 and x in (c, c - 1): n, f = N + 'skewmid', 'west' if x == c else 'east'
        elif x == c: n, f = N + 'mid', 'north'
    return lay(p, x, z, h, n, f)

def ground(p):
    """The whole land, a column at a time: grass where it's gentle, rock where it's sheer; where it's been cut, stone laid on its corner, and by the south mouth of the tunnel a lattice."""
    top, what = {}, {}
    for z in range(D + 1):
        lw, le = lanes(z); r = rise(z)
        for x in range(W + 1):
            h, n = land(x, z)
            if 71 <= z <= 101: pass # (the hill, over the road)
            elif lw - 1 <= x <= le + 1 and 53 <= z <= 67 and gorge(x, z) < 8: h, n = round(gorge(x, z)), 'gravel' if gorge(x, z) < 1.01 else 'rock' # (under the bridge)
            elif lw <= x <= le: h, n = r, 'road'
            elif x == lw - 1 and z >= 19: h, n = r, 'turf'
            elif x == le + 1 and z >= 20: h, n = r, 'gutter'
            top[x, z], what[x, z] = h, n
    fall = lambda x, z: top[x, z] - min(top[c] for c in ((x + a, z + b) for a, b in STEP.values()) if c in top)
    for (x, z), h in list(top.items()):
        if what[x, z] == 'turf' and fall(x, z) > .8 and not (x == 36 and z > 82) and x != lanes(z)[0] - 1: top[x, z] = max(1, round(h) - (.25 if h > 2.4 else 0)) # (three quarters: so the step's green, not a raw edge of earth)
    for (x, z), h in top.items():
        n, (lw, le) = what[x, z], lanes(z)
        if h == 0: p.set(x, 0, z, 'water'); continue
        y = paint(p, x, z, h) if n == 'road' else lay(p, x, z, h, N + 'gutter' if n == 'gutter' else n)
        sides = sorted((top.get((x + a, z + b), h), f) for f, (a, b) in STEP.items()); low = sides[0][0]
        lattice = 103 <= z <= 122 and le + 2 <= x <= 17
        stone = n in ('road', 'gutter') or 19 <= z <= 52 and lw - 1 <= x <= le + 3 or x == 31 and z > 87 or x >= 36 and z > 82 or x < 4 and 71 <= z <= 102
        for k in range(y - 1, -1, -1):
            f = next((f for s, f in sides if s < k + .99), None) # (the side you'd see it from)
            if f and lattice: p.set(x, k, z, N + 'frame_' + 'abcd'[k % 2 * 1 + (z if f in ('east', 'west') else x) % 2 * 2 if False else {(0, 0): 0, (0, 1): 1, (1, 0): 2, (1, 1): 3}[k % 2, (z if f in ('east', 'west') else x) % 2]], f)
            elif f and stone: p.set(x, k, z, N + ('kenchi_moss' if k == y - 1 and n == 'turf' and H(x, z, 4) > .4 else 'kenchi'))
            else: p.set(x, k, z, 'rock' if f and h - low > 1.6 else 'soil')
        if n == 'turf' and h - low > 2.6 and H(x, z, 8) > .5 and not lattice and not stone: p.set(x, y, z, 'rock')
    # the guard rail down the outside of the road, at whatever quarter the road's at
    for z in [*range(20, 52), *range(103, 137)]:
        v = lanes(z)[0] - 1; full, rest = divmod(round(rise(z) * 4), 4); s = lanes(z + 1)[0] - 1 - v
        p.set(v, full, z, f'{N}railskew_{"a" if s > 0 else "b"}{rest}' if s else f'{N}rail_l{rest}', 'north' if s else 'east')
    return top

def high(p, x, z):
    """The first clear block over whatever's at x, z."""
    return max((y for y in range(0, 60) if (x, y, z) in p.at), default=-1) + 1

def tunnel(p):
    """Thirty-three long, seven wide, six high under its crown; and the gallery cut beside it for people on foot, open to the west."""
    for z in range(70, 103):
        for x in range(8, 19):
            for y in range(7, 15): p.set(x, y, z, N + ('brick' if y < 11 else 'brick_soot'))
            if 70 < z < 102: p.set(x, 14, z, N + 'brick_soot')
        p.box(10, 8, z, 16, 11, z, None); p.box(11, 12, z, 15, 12, z, None); p.box(12, 13, z, 14, 13, z, None)
        for x, y in ((10, 12), (11, 13)): p.set(x, y, z, N + 'haunch'); p.set(26 - x, y, z, N + 'haunch', 'south')
        for x in range(11, 16): paint(p, x, z, 8)
        p.set(10, 7, z, 'paving'); p.set(16, 7, z, N + 'gutter_l4')
        for x in (8, 18): p.box(x, 8, z, x, 13, z, 'soil')
        if 71 <= z <= 101: p.set(16, 10, z, N + 'tray', 'west')
    for z, o, f in ((70, 69, 'north'), (102, 103, 'south')): # its mouths
        p.box(7, 8, z, 19, 16, z, N + 'ashlar'); p.box(10, 8, z, 16, 11, z, None); p.box(11, 12, z, 15, 12, z, None); p.box(12, 13, z, 14, 13, z, None)
        for x, y in ((10, 12), (11, 13)): p.set(x, y, z, N + 'haunch_stone'); p.set(26 - x, y, z, N + 'haunch_stone', 'south')
        p.box(6, 17, z, 20, 17, z, 'coping', 'east'); p.set(13, 14, z, N + 'keystone', f); p.set(13, 15, o, N + 'sign_tunnel', f); p.set(10 if f == 'north' else 16, 14, o, N + 'sign_high', f)
        for x in (8, 18): p.box(x, 8, o, x, 14, o, N + 'ashlar'); p.set(x, 15, o, N + 'ashlar_slab', half='bottom')
    for z in range(72, 102, 6): p.set(10, 11, z, N + 'sodium', 'east')
    p.set(16, 8, 92, N + 'sos', 'west'); p.set(12, 8, 71, N + 'litter_2'); p.set(14, 8, 101, N + 'litter'); p.set(13, 8, 86, N + 'crack')
    # the gallery
    p.box(4, 7, 72, 9, 12, 100, N + 'brick'); p.box(5, 8, 73, 8, 11, 99, None); p.box(5, 7, 73, 8, 7, 99, 'flagstone'); p.box(4, 13, 72, 8, 13, 100, 'turf'); p.box(4, 8, 72, 4, 12, 100, N + 'ashlar', 'west')
    for a in (74, 79, 84, 89, 94): # (five arches out over the valley, and one through to the road behind each)
        p.box(4, 9, a, 4, 11, a + 3, None); p.set(4, 11, a, N + 'haunch_stone', 'east'); p.set(4, 11, a + 3, N + 'haunch_stone', 'west'); p.box(4, 8, a, 4, 8, a + 3, 'concrete')
        p.box(9, 8, a + 1, 9, 10, a + 2, None); p.set(9, 10, a + 1, N + 'haunch', 'east'); p.set(9, 10, a + 2, N + 'haunch', 'west'); p.box(9, 7, a + 1, 9, 7, a + 2, 'flagstone')
        p.set(8, 10, a - 1, 'walllamp', 'west')
    p.set(8, 10, 98, 'walllamp', 'west')
    p.set(7, 8, 78, 'bench', 'west'); p.set(7, 8, 88, 'bench', 'west'); p.set(7, 8, 98, N + 'jizo', 'west'); p.set(5, 8, 99, 'toro'); p.set(8, 8, 83, 'bike', 'north'); p.set(8, 8, 93, N + 'umbrellas', 'west'); p.set(8, 8, 73, N + 'broom', 'west'); p.set(5, 8, 73, 'plant_1'); p.set(5, 8, 83, 'plant_2'); p.set(5, 8, 88, 'plant_1', 'east'); p.set(8, 9, 88, 'posters', 'west')

def cellar(p):
    """Oboro Brewery kept its sake in an old digging under the shrine: cool all year. A vault twelve by fifteen, its own way in from the river, a door from the tunnel, a fan up through the roof, a well down."""
    p.box(19, 4, 74, 32, 12, 90, N + 'brick'); p.box(20, 4, 75, 31, 4, 89, 'flagstone'); p.box(20, 5, 75, 31, 10, 89, None); p.box(20, 11, 75, 31, 11, 89, N + 'brick_soot')
    for z in range(75, 90): p.set(20, 10, z, N + 'haunch'); p.set(31, 10, z, N + 'haunch', 'south')
    # the way in from the river, narrow rails still down it
    p.box(23, 4, 70, 27, 8, 74, N + 'brick'); p.box(24, 5, 70, 26, 7, 74, None); p.box(24, 4, 70, 26, 4, 74, 'flagstone'); p.set(24, 7, 70, None)
    for z in range(66, 70): p.box(21, 5, z, 29, 9, z, None)
    p.box(21, 1, 69, 29, 9, 69, N + 'ashlar'); p.box(21, 10, 69, 29, 10, 69, 'coping', 'east'); p.box(24, 5, 69, 26, 7, 69, None); p.set(24, 7, 69, N + 'haunch_stone'); p.set(26, 7, 69, N + 'haunch_stone', 'south'); p.box(24, 4, 69, 26, 4, 69, 'flagstone')
    for i, z in enumerate((65, 66, 67, 68)):
        for x in range(23, 28): p.box(x, 0, z, x, 8, z, None); p.box(x, 0, z, x, i, z, 'rock'); p.set(x, 1 + i, z, 'flagstone_stairs', 'south', 'bottom') if 24 <= x <= 26 else p.set(x, 1 + i, z, N + 'ashlar')
    p.set(24, 5, 69, N + 'irongate'); p.set(24, 6, 69, N + 'irongate'); p.set(26, 5, 69, N + 'irongate_open', 'south'); p.set(26, 6, 69, N + 'irongate_open', 'south'); p.set(25, 8, 68, N + 'kura'); p.set(28, 6, 68, N + 'keepout'); p.set(22, 6, 68, 'walllamp')
    for z in range(70, 82): p.set(25, 5, z, N + 'track')
    p.set(25, 5, 82, N + 'trolley', 'south'); p.set(24, 7, 72, 'walllamp', 'east')
    # the door from the tunnel, three steps down
    p.box(17, 8, 82, 19, 11, 84, N + 'brick'); p.box(18, 8, 83, 19, 10, 83, None); p.box(18, 7, 82, 19, 7, 84, N + 'brick'); p.door(17, 8, 83, 'steeldoor', 'west'); p.set(18, 7, 83, 'flagstone'); p.set(18, 10, 83, 'downlight'); p.set(16, 9, 84, N + 'keepout', 'west')
    p.set(19, 7, 83, 'flagstone_stairs', 'west', 'bottom'); p.set(20, 6, 83, 'flagstone_stairs', 'west', 'bottom'); p.set(21, 5, 83, 'flagstone_stairs', 'west', 'bottom'); p.set(20, 5, 83, 'flagstone')
    for z in (82, 84): p.set(20, 5, z, N + 'ashlar'); p.set(20, 6, z, N + 'ashlar_slab', half='bottom')
    # what they left
    for z in (76, 78, 80): p.set(21, 5, z, N + 'vat', 'east')
    for z, n in ((86, 3), (87, 2), (88, 3), (89, 2)): p.box(20, 5, z, 20, 4 + n, z, N + 'cask', 'east')
    for z, n in ((80, 1), (81, 2), (82, 3), (83, 3), (84, 2), (85, 1)): p.box(31, 5, z, 31, 4 + n, z, N + 'cask', 'west')
    p.box(22, 5, 89, 26, 7, 89, N + 'bottles'); p.set(21, 5, 89, N + 'cask'); p.set(30, 5, 89, 'crate_stack'); p.set(31, 5, 89, 'crate_y_stack'); p.set(31, 5, 88, 'crate_y')
    p.set(22, 5, 75, 'table', 'south'); p.set(22, 6, 75, 'trays', 'south'); p.set(23, 5, 76, 'stool'); p.set(24, 7, 89, 'posters')
    for x, z in ((23, 79), (28, 79), (23, 86), (28, 85)): p.set(x, 10, z, 'strip_light')
    p.set(26, 10, 82, N + 'tubeoff')
    for z in (81, 80, 79): p.set(30, 5, z, 'play_belt')
    # the old fan, and the shaft it blows up: one ledge halfway with another fan on it, and out under a louvred hut by the shrine
    p.box(28, 11, 74, 32, TOP - 1, 78, N + 'brick'); p.box(29, 11, 75, 31, TOP + 2, 77, None); p.set(31, 10, 77, None); p.set(31, 10, 76, None); p.set(31, 10, 75, None)
    p.set(30, 5, 76, 'play_fan'); p.box(29, 13, 75, 31, 13, 75, 'grate'); p.set(31, 14, 75, 'play_fan'); p.set(29, 16, 76, 'walllamp', 'east'); p.set(29, 21, 76, 'walllamp', 'east')
    for x in (28, 32):
        for z in range(74, 79): p.box(x, TOP, z, x, TOP + 2, z, 'metal_rust' if z % 2 else 'metal_grey')
    p.box(29, TOP, 74, 31, TOP + 2, 74, 'metal_rust'); p.set(29, TOP, 78, 'metal_rust'); p.box(29, TOP + 2, 78, 31, TOP + 2, 78, 'metal_grey'); p.set(29, TOP + 1, 78, 'metal_rust'); p.box(27, TOP + 3, 73, 33, TOP + 3, 79, 'metal_grey_slab', half='bottom'); p.set(30, TOP + 2, 79, 'walllamp', 'south'); p.set(28, TOP + 1, 79, N + 'keepout', 'south')
    # the well
    for x in (27, 28, 29):
        for z in (87, 88, 89): (x, z) != (28, 88) and p.set(x, TOP, z, N + 'curb')
    p.box(28, 11, 88, 28, TOP, 88, None)
    for y in range(12, TOP):
        for a, b in ((27, 88), (29, 88), (28, 87), (28, 89)): p.set(a, y, b, 'ishigaki')
    for x in (27, 29): p.box(x, TOP + 1, 88, x, TOP + 2, 88, 'timber')
    p.set(28, TOP + 2, 88, N + 'windlass'); [p.set(28, y, 88, 'line_rope', 'y') for y in range(7, TOP + 2)]
    p.box(26, TOP + 3, 87, 30, TOP + 3, 89, 'wood_charred_slab', half='bottom'); p.box(26, TOP + 4, 88, 30, TOP + 4, 88, 'coping_dark', 'east')

def bridge(p):
    """Tsuzura Bridge: fourteen long, a red arch under it with a walk along the middle for whoever paints it, a red rail on top."""
    for z in range(52, 70):
        for x in range(11, 16): paint(p, x, z, 8)
        if 53 <= z <= 67:
            for x in (10, 16): p.set(x, 7, z, 'concrete'); p.set(x, 6, z, N + 'girder', 'east'); p.set(x, 8, z, N + 'parapet', 'east' if x == 10 else 'west')
        else:
            for x in (10, 16): p.box(x, 1, z, x, 7, z, N + 'kenchi')
    for x, z, i, f in ((10, 52, 0, 'north'), (16, 52, 1, 'north'), (10, 68, 3, 'south'), (16, 68, 2, 'south')): p.set(x, 8, z, f'{N}bridgepost{i}', f)
    for z in range(53, 68):
        t = round(2 * (5 - 4 * ((z - 60) / 7) ** 2)) / 2; y = int(t) - (t == int(t))
        for x in (11, 15):
            for k in range(max(1, y - 1), y): p.set(x, k, z, N + 'redsteel')
            p.set(x, y, z, N + ('redsteel' if t == int(t) else 'redsteel_slab'), half=None if t == int(t) else 'bottom')
            if z in (54, 57, 60, 63, 66): p.box(x, y + 1, z, x, 6, z, 'bar_red', 'y')
            elif (x, 6, z) not in p.at and z % 3 != 0: p.set(x, 6, z, N + 'girder', 'east')
        if 56 <= z <= 64: p.set(13, 4, z, 'grate')
        if z in (57, 60, 63): p.set(12, 4, z, 'bar_red', 'x'); p.set(14, 4, z, 'bar_red', 'x')
    # the low bridge the old road had: no rails, so a flood goes over it
    for z in range(55, 66): p.box(5, 0, z, 6, 0, z, 'concrete' if z % 3 else 'concrete_dark')
    # up the stream a check dam, water over the lip of it
    for z in range(54, 67): p.box(36, 0, z, 36, 5 if not 57 <= z <= 62 else 4, z, 'concrete_dark' if z % 4 == 0 else 'concrete'); p.box(35, 0, z, 35, 0, z, 'concrete') if p.at.get((35, 0, z), ('',))[0] != 'water' else None
    for z in range(57, 63):
        for x in (37, 38): p.set(x, 4, z, 'water')
        p.set(36, 4, z, 'water'); [p.set(35, y, z, N + 'fall', 'west') for y in range(1, 5)]; p.set(34, 1, z, N + 'foam', 'east') if z % 2 else None
    for z in range(56, 64): p.set(35, 0, z, 'water'); p.set(35, 1, z, p.at.get((35, 1, z), (N + 'foam',))[0], 'west')
    # carp streamers over the gorge, from the tea hill to the rock
    p.box(28, high(p, 28, 50), 50, 28, 16, 50, 'timber'); p.set(28, 15, 71, 'rock'); p.set(28, 15, 70, 'rock')
    for z in range(51, 70): p.set(28, 15, z, 'line_cable', 'z')
    for z, c, n in ((55, 'k', 4), (60, 'r', 4), (65, 'b', 3)):
        p.set(28, 14, z, f'{N}koi_{c}_head', 'y'); [p.set(28, 14 - i, z, f'{N}koi_{c}', 'y') for i in range(1, n - 1)]; p.set(28, 15 - n, z, f'{N}koi_{c}_tail', 'y')

def shrine(p):
    """Oboro Inari: a small red hall under copper, a yard to fight in, a big camphor with a rope on it, and the two ways up, the hundred steps and the path of red gates."""
    Y = TOP
    p.box(21, Y - 1, 88, 23, Y - 1, 99, 'flagstone')
    # the hall
    p.box(17, Y, 79, 27, Y, 87, 'deck'); p.box(18, Y + 1, 79, 26, Y + 3, 85, None); p.walls(18, Y + 1, 79, 26, Y + 3, 85, 'plaster_white')
    for x in (18, 20, 24, 26): p.box(x, Y + 1, 85, x, Y + 3, 85, 'wood_red'); p.box(x, Y + 1, 87, x, Y + 3, 87, 'red_post')
    for x in (18, 26): p.box(x, Y + 1, 79, x, Y + 3, 79, 'wood_red'); p.box(x, Y + 1, 82, x, Y + 3, 82, 'wood_red')
    p.box(21, Y + 1, 85, 23, Y + 2, 85, 'lattice'); p.box(19, Y + 1, 85, 19, Y + 2, 85, 'shoji'); p.box(25, Y + 1, 85, 25, Y + 2, 85, 'shoji'); p.box(18, Y + 3, 85, 26, Y + 3, 85, 'wood_red')
    for x in range(18, 27): p.set(x, Y + 3, 86, 'bracket', 'south'); (x not in (18, 20, 24, 26)) and p.set(x, Y + 3, 87, 'timber_beam')
    p.gable(18, 26, 79, 85, Y + 4, 'teal', over=2, wall='plaster_white'); p.set(22, Y + 5, 84, 'wood_red')
    for x in (20, 21, 22, 23, 24): p.set(x, Y + 2, 87, N + 'shimenawa', 'south') if x != 20 and x != 24 else None
    for x in range(19, 26): # (a porch roof run on down over the bell)
        for z, y, n in ((88, Y + 3, 'roof_hi_'), (89, Y + 3, 'roof_lo_'), (90, Y + 2, 'roof_hi_'), (91, Y + 2, 'roof_eave_')): p.set(x, y, z, n + 'teal', 'south')
    for x in (19, 25): p.box(x, Y, 90, x, Y + 1, 90, 'red_post')
    p.set(22, Y, 88, N + 'saisen', 'south'); p.set(22, Y + 2, 89, N + 'suzu'); p.set(22, Y + 1, 89, N + 'suzuo', 'y'); p.set(22, Y, 89, N + 'suzuo_end', 'y'); p.set(19, Y + 1, 86, 'lantern_white'); p.set(20, Y + 2, 86, 'lantern_white'); p.set(24, Y + 2, 86, 'lantern_white')
    for x in (17, 27):
        for z in range(79, 88): p.set(x, Y + 1, z, 'rail_red', 'west' if x == 17 else 'east')
    for x, z in ((18, 88), (26, 88)): p.set(x, Y, z, 'deck_slab', half='bottom')
    for x in (19, 25): p.set(x, Y, 94, N + 'kitsune', 'south'); p.set(x, Y, 97, 'toro')
    # the gate at the head of the steps
    for x in (19, 25): p.set(x, Y, 98, 'gate_foot'); p.box(x, Y + 1, 98, x, Y + 4, 98, 'gate_post')
    p.box(18, Y + 3, 98, 26, Y + 3, 98, 'gate_beam'); p.box(18, Y + 5, 98, 26, Y + 5, 98, 'gate_beam'); p.set(17, Y + 5, 98, 'gate_tip'); p.set(27, Y + 5, 98, 'gate_tip', 'south'); p.set(22, Y + 4, 98, N + 'gaku', 'south')
    # where charms are sold: one window, one girl, one lamp
    p.box(14, Y, 86, 17, Y, 90, 'deck'); p.walls(14, Y, 86, 17, Y + 2, 90, 'wood_charred'); p.box(15, Y, 87, 16, Y + 2, 89, None); p.box(15, Y - 1, 87, 16, Y - 1, 89, 'deck'); p.box(17, Y + 1, 87, 17, Y + 2, 89, None)
    for z in (87, 88, 89): p.set(17, Y, z, 'counter', 'east'); p.set(17, Y + 1, z, N + 'charms', 'east')
    p.door(16, Y, 86, 'slide_wood'); p.set(16, Y + 2, 88, 'lantern_white'); p.box(15, Y, 89, 15, Y + 1, 89, 'shelf'); p.gable(14, 17, 86, 90, Y + 3, 'teal', over=1, wall='wood_charred', side=1); p.set(15, Y, 87, 'stool')
    # the basin, under a roof of its own
    for x in (27, 30):
        for z in (94, 96): p.box(x, Y, z, x, Y + 2, z, 'timber')
    p.box(27, Y - 1, 94, 30, Y - 1, 96, 'flagstone'); p.set(28, Y, 95, N + 'temizu', 'south'); p.gable(27, 30, 94, 96, Y + 3, 'teal', over=1, side=0); p.set(29, Y + 2, 95, 'lantern_white'); p.box(28, Y + 3, 95, 29, Y + 3, 95, 'wood_red')
    p.set(30, Y, 92, N + 'ema', 'west'); p.set(30, Y, 90, N + 'omikuji', 'west'); p.set(30, Y, 85, N + 'broom')
    # the camphor: sacred, so it's roped; and there's always a second rope, for swinging on
    for x in (15, 16):
        for z in (94, 95): p.box(x, Y - 1, z, x, Y + 9, z, 'bark')
    for x, z in ((14, 94), (17, 95), (15, 93), (16, 96)): p.set(x, Y, z, 'bark')
    for x in (15, 16): p.set(x, Y + 2, 93, N + 'shimenawa'); p.set(x, Y + 2, 96, N + 'shimenawa', 'south')
    for z in (94, 95): p.set(17, Y + 2, z, N + 'shimenawa', 'east'); p.set(14, Y + 2, z, N + 'shimenawa', 'west')
    p.box(17, Y + 8, 94, 21, Y + 8, 94, 'bark'); p.box(16, Y + 9, 90, 16, Y + 9, 93, 'bark'); [p.set(20, y, 94, 'line_rope', 'y') for y in range(Y + 3, Y + 8)]
    for x, y, z, r in ((15, Y + 11, 95, 4), (12, Y + 9, 93, 3), (17, Y + 12, 91, 3), (20, Y + 10, 96, 3), (15, Y + 14, 93, 3), (13, Y + 10, 98, 2.6)): p.blob(x, y, z, r, 'leaf_deep' if r != 3 else 'leaf_green', .7, x + z, .05)
    # the edge of the yard: stone posts, and to the north a place to look at the city from
    for z in range(75, 100):
        for x, f in ((14, 'west'), (31, 'east')):
            if (x, Y, z) not in p.at and not (x == 31 and 83 <= z <= 87) and not (x == 14 and z == 75): p.set(x, Y, z, N + ('tamagaki' if z % 6 else 'tamagaki_post'), f)
    for x in range(15, 28): p.set(x, Y, 75, N + ('tamagaki' if x % 5 else 'tamagaki_post'))
    for x in [*range(14, 19), *range(26, 32)]: p.set(x, Y, 99, N + ('tamagaki' if x not in (18, 26) else 'tamagaki_post'), 'south')
    p.set(18, Y, 76, N + 'scope'); p.set(24, Y, 76, N + 'scope'); p.set(21, Y, 77, 'bench'); p.set(22, Y, 77, 'bench'); p.set(26, Y, 77, 'toro'); p.set(16, Y, 78, 'toro')
    p.box(14, Y, 76, 14, Y + 1, 76, 'timber'); p.set(14, Y + 2, 76, 'play_zip') # (the pulley the drive-in's groceries used to come up on)
    # the hundred steps: thirty-two to a flight, four more, and one that's only there on the way down
    for z0, y0 in ((122, 4), (114, 10), (106, 16)):
        for i in range(6):
            for x in range(20, 25): p.set(x, y0 + i, z0 - i, f'{N}step_{"abc"[i % 3]}')
            for x in (19, 25): p.set(x, y0 + i, z0 - i, N + 'cheek')
            p.set(22, y0 + i + 1, z0 - i, N + 'handrail')
    for z, y in ((115, 9), (116, 9), (107, 15), (108, 15)):
        for x in range(19, 26): p.set(x, y, z, 'flagstone' if 19 < x < 25 else N + 'ashlar')
        p.set(22, y + 1, z, N + 'handrail_flat')
    for x in range(20, 25): p.set(x, 22, 100, N + 'step_d')
    for x in (19, 25): p.set(x, 22, 100, N + 'ashlar')
    for x, z, y in ((18, 116, 10), (26, 108, 16)): p.set(x, y, z, 'toro')
    # beside them a drain for the rain, and the one rail everything heavy comes up by
    for z in range(100, 123):
        y = steps(z) - 1; flat = z in (100, 107, 108, 115, 116)
        if z > 102: p.set(18, y, z, 'concrete' if flat else N + 'chute')
        p.set(27, y, z, 'turf' if flat else N + 'mono'); flat and p.set(27, y + 1, z, N + 'mono_flat')
    for z in (123, 124, 125, 126): p.set(27, FOOT, z, N + ('mono_flat' if z in (123, 126) else 'monocart' if z == 124 else 'monotruck'))
    # the foot: a stone gate, the tale on a board, foxes, banners
    F = FOOT
    p.box(21, F - 1, 123, 23, F - 1, 131, 'flagstone'); p.box(16, F - 1, 129, 23, F - 1, 131, 'flagstone')
    for x in (18, 26): p.set(x, F, 125, N + 'torii_foot'); p.box(x, F + 1, 125, x, F + 6, 125, N + 'torii_post')
    p.box(19, F + 5, 125, 25, F + 5, 125, N + 'torii_nuki'); p.box(18, F + 7, 125, 26, F + 7, 125, N + 'torii_beam'); p.set(17, F + 7, 125, N + 'torii_tip'); p.set(27, F + 7, 125, N + 'torii_tip', 'south'); p.set(22, F + 6, 125, N + 'gaku', 'south')
    for x in range(20, 25): p.set(x, F + 4, 125, N + 'shimenawa', 'south')
    for x in (17, 28): p.set(x, F, 128, N + 'kitsune', 'south')
    p.set(30, F, 124, N + 'legend', 'south'); p.set(32, F, 129, 'bench', 'west'); p.set(32, F, 130, 'bench', 'west'); p.set(33, F, 133, 'vend', 'north')
    # the path of red gates
    for z in GATES:
        y = int(path(z))
        for x in (32, 36): p.set(x, y, z, 'gate_foot', 'north'); p.box(x, y + 1, z, x, y + 2, z, 'gate_post')
        p.box(32, y + 3, z, 36, y + 3, z, 'gate_beam'); p.set(37, y + 3, z, 'gate_tip', 'south'); (31, y + 3, z) not in p.at and p.set(31, y + 3, z, 'gate_tip'); p.set(34, y + 2, z, 'lantern_white')
    for z in range(83, 126):
        y = high(p, 36, z)
        if z not in GATES: p.set(36, y, z, N + 'fence', 'east')

def drive_in(p):
    """Tsukimizaka Drive-in: boarded, shuttered, its sign gone at one letter; and in the corner, open day and night, the machines."""
    X0, X1, Z0, Z1 = 1, 14, 20, 31; R = 5
    p.box(X0, 0, Z0, X1, 0, Z1, 'floor_shop'); p.walls(X0, 1, Z0, X1, 4, Z1, 'plaster_cream'); p.walls(X0, 1, Z0, X1, 1, Z1, 'tile_brown'); p.walls(X0, 4, Z0, X1, 4, Z1, N + 'fascia'); p.box(X0, R, Z0, X1, R, Z1, 'concrete')
    p.box(0, 5, Z0 - 1, X1 + 1, 5, Z0 - 1, 'concrete_slab', half='bottom'); p.box(X0 + 1, 6, Z1, X1, 6, Z1, 'coping', 'east'); p.box(X0, 6, Z0 + 1, X0, 6, Z1, 'coping'); p.box(X1, 6, Z0 + 1, X1, 6, Z1 - 2, 'coping')
    # inside: the dining room, the kitchen across the back, the owner's own room in the corner
    p.box(9, 1, 21, 9, 4, 30, 'plaster_cream'); p.box(9, 1, 25, 13, 4, 25, 'plaster_cream'); p.box(2, 1, 27, 8, 4, 27, 'plaster_cream'); p.box(2, 0, 28, 8, 0, 30, 'tile_white')
    p.box(3, 2, 27, 6, 3, 27, None); p.box(3, 1, 27, 6, 1, 27, 'tile_brown'); [p.set(x, 2, 27, 'counter', 'north') for x in range(3, 7)]; p.box(8, 1, 27, 8, 2, 27, None)
    # the front: shutters, a notice, boards over the glass
    p.box(4, 1, Z0, 7, 3, Z0, 'shutter'); p.set(5, 2, Z0 - 1, N + 'closed')
    for x in (2, 3): p.set(x, 2, Z0, N + 'boarded'); p.set(x, 3, Z0, N + 'boarded')
    for z in (22, 23, 28, 29): p.set(X0, 2, z, N + 'boarded', 'west'); p.set(X0, 3, z, N + 'boarded', 'west')
    # the machines' corner, open at the front
    p.box(10, 1, Z0, 13, 3, Z0, None); p.box(10, 0, Z0, 13, 0, 24, 'floor_mall')
    for x, n in ((10, N + 'udon'), (11, N + 'toast'), (12, 'vend_blue'), (13, 'vend')): p.set(x, 1, 24, n)
    p.set(13, 1, 21, 'table', 'east'); p.set(13, 1, 22, 'stool'); p.set(10, 1, 22, 'bin', 'east'); p.set(10, 2, 21, 'posters', 'east'); p.set(13, 2, 23, N + 'enamel', 'west'); p.set(11, 4, 22, 'strip_light', 'east'); p.set(12, 4, 22, 'ceiling'); p.box(10, 4, 21, 13, 4, 24, None); p.set(11, 4, 23, 'strip_light', 'east'); p.set(11, 4, 21, N + 'tubeoff', 'east')
    # the dining room: chairs up, one table still where someone was sitting
    for x, z in ((2, 22), (2, 24), (5, 22)): p.set(x, 1, z, N + 'tableup')
    p.set(5, 1, 24, 'court_table_set'); p.set(4, 1, 24, 'court_chair', 'east'); p.set(6, 1, 24, 'court_chair', 'west'); p.set(8, 1, 21, N + 'gametable', 'west'); p.set(7, 1, 21, 'stool'); p.set(8, 2, 23, N + 'pennants', 'west'); p.set(4, 3, 26, N + 'strips'); p.set(2, 1, 26, 'counter', 'east'); p.set(2, 2, 26, N + 'bear', 'east'); p.set(8, 1, 25, 'plant_2')
    p.set(4, 3, 26, None); p.set(8, 3, 25, 'tv', 'west') if False else None; p.set(4, 4, 24, 'strip_light', 'east'); p.set(7, 4, 23, 'strip_light', 'east'); p.set(3, 4, 22, N + 'tubeoff', 'east'); p.set(8, 2, 26, 'posters', 'west')
    [p.set(x, 1, 26, 'stool') for x in (3, 5, 6)]
    # the kitchen
    p.row(2, 1, 30, ['fridge_home', 'sink', 'stove', 'stove', 'kitchen', 'kitchen']); p.set(4, 3, 30, 'hood'); p.set(5, 3, 30, 'hood'); p.set(3, 2, 30, N + 'strips') if False else None; p.set(6, 2, 30, 'trays'); p.set(2, 1, 28, 'crate_stack'); p.set(7, 2, 30, 'food_ramen'); p.set(6, 4, 28, 'strip_light', 'east'); p.door(8, 1, Z1, 'steeldoor', 'south')
    # the owner's room: somebody still sleeps here
    p.box(10, 0, 26, 13, 0, 30, 'tatami'); p.door(9, 1, 29, 'shoji_door', 'west'); p.set(12, 1, 28, 'kotatsu'); p.set(12, 1, 29, 'cushion'); p.set(12, 1, 27, 'cushion'); p.set(13, 1, 26, 'tv', 'south'); p.set(10, 1, 26, 'bookcase', 'south'); p.set(11, 1, 26, 'bookcase', 'south'); p.set(13, 1, 30, 'futon', 'north') if False else p.set(11, 1, 30, 'futon', 'east'); p.set(11, 3, 28, 'lantern_white'); p.set(11, 4, 28, 'wood_amber'); p.set(10, 2, 30, 'posters', 'south') if False else None; p.set(13, 1, 28, 'wardrobe', 'west')
    # the roof: letters a metre and a half high, one of them down; the tank; the hood's stack; and by the road the sign that turns
    for i, x in enumerate((12, 10, 8, 6, 4, 2)):
        if i == 4: p.set(5, 6, 23, N + 'let_fallen', 'east'); continue
        p.set(x, 6, 21, f'{N}let{i}'); p.set(x, 7, 21, N + 'let_up')
    p.set(3, 6, 28, 'tank'); p.set(7, 6, 28, 'vent', 'south'); p.set(10, 6, 24, 'aircon', 'south'); p.set(11, 6, 24, 'aircon', 'south'); p.set(9, 6, 29, 'duct_run'); p.set(8, 6, 29, 'duct_run')
    p.box(14, 6, 30, 14, 7, 30, 'timber'); p.set(14, 8, 30, 'play_zip', 'south')
    for x in (14, 16): p.box(x, 1, 17, x, 6, 17, 'timber_steel')
    p.box(14, 7, 17, 16, 7, 17, 'girder'); p.set(15, 8, 17, N + 'pylon'); p.set(15, 9, 17, N + 'pylon_up'); p.box(15, 10, 17, 15, 10, 17, 'timber_steel'); p.set(15, 11, 17, 'play_spin')
    # the forecourt, gone to weeds
    for x in range(3, 15, 3): p.box(x, 0, 2, x, 0, 6, N + 'edge_l4')
    for i in range(16): x, z = 1 + int(14 * H(i, 1, 31)), 2 + int(16 * H(i, 2, 31)); (x, 1, z) not in p.at and p.set(x, 1, z, N + 'crack', ('north', 'east', 'south', 'west')[i % 4])
    p.set(2, 1, 18, 'crate_stack'); p.set(1, 1, 18, 'crate_y'); p.set(8, 1, 18, 'menu_board'); p.set(9, 1, 19, 'plant_2'); p.set(3, 1, 19, 'plant_1'); p.set(1, 1, 8, 'cone'); p.set(1, 1, 12, 'tyres')
    # out the back: gas, bins, and the last bus
    p.set(11, 1, 32, N + 'gasbottles', 'south'); p.set(12, 1, 32, N + 'gasbottles', 'south'); p.set(6, 1, 32, 'trash', 'south'); p.set(4, 1, 32, 'aircon', 'south'); p.set(3, 1, 32, 'crate_stack'); p.set(8, 3, 32, 'walllamp', 'south'); p.set(13, 1, 32, 'drum')
    a, b, c, d = 2, 4, 36, 44
    for z in range(c, d + 1):
        for y, n in ((1, 'busside'), (2, 'buswin'), (3, 'bushead')):
            for x, f in ((a, 'west'), (b, 'east')):
                if c < z < d: p.set(x, y, z, N + ('bushole' if n == 'buswin' and (x + z) % 5 == 0 else n), f)
        for x in range(a, b + 1): p.set(x, 4, z, N + 'busroof', 'east')
    for y, n in ((1, 'busnose'), (2, 'buswin'), (3, 'bushead')):
        for x, z, f in ((a, c, 'north'), (b, c, 'east'), (b, d, 'south'), (a, d, 'west')): p.set(x, y, z, N + (n if z == c or n != 'busnose' else 'busside') + '_c', f)
        p.set(3, y, c, N + n); p.set(3, y, d, N + ('bushead' if y == 3 else 'busside' if y == 1 else 'bushole'), 'south')
    p.set(3, 3, c, N + 'busboard'); p.set(b, 1, 38, None); p.set(b, 2, 38, None); p.set(3, 4, 41, N + 'bushatch', 'south'); p.set(3, 1, d, None); p.set(3, 2, d, None)
    for z in (39, 40, 42): p.set(a, 1, z, N + 'busseat'); z != 40 and p.set(b, 1, z, N + 'busseat')
    for x, f in ((1, 'east'), (5, 'west')):
        for z in (38, 43): None
    for x, z, n in ((5, 37, 'fern'), (1, 41, 'shrub'), (1, 39, 'fern'), (5, 43, 'azalea'), (5, 41, 'fern'), (2, 35, 'fern'), (4, 34, 'shrub'), (3, 38, 'fern'), (1, 44, 'fern')): (x, 1, z) not in p.at and p.set(x, 1, z, n)

def bus_stop(p):
    """Tsukimizaka-shita: two buses a day, a shelter of old boards, a telephone box lit up in the middle of nowhere, and the rice behind."""
    p.box(24, 0, 3, 26, 0, 19, 'asphalt'); p.box(24, 0, 2, 26, 0, 2, 'asphalt')
    for z in range(3, 20): p.set(27, 0, z, 'kerb', 'west')
    p.box(28, 0, 3, 31, 0, 19, 'paving')
    s = Plan('shelter') # (drawn facing north, then turned to the road)
    s.box(0, 1, 2, 6, 3, 2, 'wood_charred'); s.box(0, 1, 0, 0, 3, 1, 'timber_jamb', 'east'); s.box(6, 1, 0, 6, 3, 1, 'timber_jamb', 'east')
    for x in (0, 6): s.box(x, 1, 1, x, 3, 1, 'wood_charred'); s.box(x, 1, 0, x, 3, 0, 'timber')
    for x in range(1, 6): s.set(x, 3, 0, 'timber_beam'); s.set(x, 1, 1, 'bench')
    s.gable(0, 6, 0, 2, 4, 'grey', over=1, wall='wood_charred', side=1); s.box(0, 4, 1, 6, 4, 1, 'wood_charred')
    s.set(2, 2, 1, N + 'enamel'); s.set(4, 2, 1, N + 'times'); s.set(5, 1, 0, N + 'umbrellas'); s.set(3, 3, 1, 'downlight')
    p.put(s, 28, 0, 13, 3)
    p.set(28, 1, 5, N + 'busstop', 'west'); p.set(29, 1, 16, N + 'phonebox', 'west'); p.set(30, 1, 5, N + 'jizo', 'west'); p.set(30, 1, 18, 'postbox', 'west')
    # the paddy: water to the ankle, rice in rows, a bank round it to walk on
    for x in range(33, 39):
        for z in range(3, 19): p.set(x, 0, z, 'water'); x % 2 and p.set(x, 1, z, N + 'rice')
    p.set(36, 0, 11, 'turf'); p.set(36, 1, 11, N + 'kakashi', 'west')

def trees(p):
    """Cedars on the shrine's hill, bamboo down both sides of the way to the forest, tea on the first hill in rows, a maple or two."""
    def cedar(x, z, h, s):
        y = high(p, x, z)
        if y < 1 or not p.at.get((x, y - 1, z), ('',))[0].startswith(('turf', 'rock', 'soil')): return
        p.box(x, y, z, x, y + h, z, 'bark')
        for k in range(4): p.blob(x, y + 3 + k * (h - 2) // 3, z, 2.7 - .5 * k, 'leaf_pine', .8, s * 7 + k, .06)
    for i, (x, z, h) in enumerate(((10, 74, 9), (12, 98, 8), (6, 86, 7), (10, 88, 8), (37, 78, 9), (34, 76, 8), (30, 112, 8), (29, 104, 8), (29, 118, 7), (2, 70, 8), (20, 72, 6), (7, 77, 7), (11, 81, 8), (7, 95, 7), (36, 70, 7), (33, 48, 7), (36, 27, 7), (33, 25, 6), (37, 33, 6), (34, 137, 9), (37, 143, 8), (30, 143, 8), (1, 26, 7), (0, 33, 6))): cedar(x, z, h, i)
    for x, z, s in ((8, 48, 1), (30, 121, 2)):
        y = high(p, x, z); p.box(x, y, z, x, y + 4, z, 'bark_pale'); [p.blob(x + a, y + 5 + b, z + c, 2.4, 'leaf_maple', .7, s * 5 + a, .08) for a, b, c in ((0, 1, 0), (2, 0, 1), (-1, 0, -2))]
    # tea: hedges along the hill, a step down from one to the next
    for z in range(29, 48):
        for x in range(21, 36, 2):
            y = high(p, x, z)
            if p.at.get((x, y - 1, z), ('',))[0].startswith('turf') and y > 2 and z not in (38, 39) and x > lanes(z)[1] + 3: p.set(x, y, z, N + 'tea', 'east')
    for x, z, f in ((25, 36, 'north'), (30, 43, 'north')): y = high(p, x, z); p.box(x, y, z, x, y + 5, z, 'pole'); p.set(x, y + 6, z, N + 'frostfan', f)
    # bamboo
    def bamboo(x, z, h, s):
        y = high(p, x, z)
        if not p.at.get((x, y - 1, z), ('',))[0].startswith('turf'): return
        p.box(x, y, z, x, y + h, z, 'bar_bamboo', 'y')
        for k, (a, b, c) in enumerate(((0, h + 1, 0), (1, h - 1, 0), (-1, h - 2, 0), (0, h - 3, 1), (0, h, -1), (1, h - 4, 0), (0, h - 5, -1))): (x + a, y + b, z + c) not in p.at and p.set(x + a, y + b, z + c, f'{N}sasa_{1 + (k + s) % 2}', ('north', 'east')[(k + s) % 2])
    n = 0
    for z in range(104, 147):
        for x in range(0, 38):
            lw, le = lanes(z); off = lw - 2 - x if x < lw else x - le - 2
            if off < 0 or x > 17 and z < 137 or (x + z * 2) % 5 or (z + x // 2) % 2 or H(x, z, 12) < .12: continue
            bamboo(x, z, 9 + int(5 * H(x, z, 13)), n); n += 1
    for i in range(420): # what grows low down
        x, z = int(40 * H(i, 1, 51)), 20 + int(129 * H(i, 2, 51)); y = high(p, x, z); g = p.at.get((x, y - 1, z), ('',))[0]
        if y < 30 and g in ('turf', 'turf_l3', 'turf_l2', 'turf_l1'): p.set(x, y, z, ('fern', 'fern', 'shrub', N + 'litter', 'azalea', 'hydrangea', 'fern')[i % 7] if z < 103 else ('fern', N + 'litter', N + 'litter', N + 'shoot', N + 'stub', 'fern', N + 'litter')[i % 7], ('north', 'east', 'south', 'west')[i % 4])

def roadside(p):
    """Signs, mirrors, lamps, poles."""
    def stand(x, z, *names, f='north'):
        y = high(p, x, z)
        for i, n in enumerate(names): p.set(x, y + i, z, n, 'y' if n in LINES else f)
        return y
    p.set(20, 1, 6, N + 'thirty'); p.set(13, 8, 67, N + 'slow')
    for x, z, f in ((25, 32, 'north'), (18, 50, 'north'), (8, 105, 'south')): stand(x, z, N + 'mirrorpole', N + 'mirrorpole', N + 'mirrors', f=f)
    stand(24, 21, N + 'warn_bends'); stand(24, 38, N + 'warn_narrow'); stand(17, 66, N + 'warn_rocks'); stand(9, 136, N + 'warn_tanuki', f='south')
    p.set(26, 1, 21, 'timber_steel'); 
    for z in range(46, 148, 7):
        if z < 52 or z > 104: x = lanes(z)[1] + 2; y = high(p, x, z); y < 9 and p.set(x, y, z, N + 'delineator')
    for x in (15, 25): p.box(x, 1, 147, x, 6, 147, 'timber')
    for x in (17, 20, 23): p.set(x, 5, 147, N + 'sign_forest') if x == 20 else None
    for x in range(16, 25): p.set(x, 6, 147, 'timber_beam')

def forest_road():
    p = Plan('forest_road'); p.top = ground(p); tunnel(p); cellar(p); bridge(p); shrine(p); drive_in(p); bus_stop(p); trees(p); roadside(p)
    return p

if __name__ == '__main__':
    import sys, concurrent.futures as cf, time
    from plan import shot
    S = sys.argv[1]; t = time.time(); p = forest_road(); print(len(p.at), 'blocks', round(time.time() - t, 1), 's')
    p.vines(); p.check((0,), [(5, 3, 23), (4, 3, 28), (12, 3, 28)])
    v = [('m1', (-30, 45, -20), (20, 5, 60), 55, False), ('m2', (75, 50, 170), (20, 8, 95), 50, False), ('m3', (-45, 40, 120), (16, 8, 90), 50, False), ('m4', (20, 3, -4), (20, 6, 60), 60, False)]
    with cf.ThreadPoolExecutor(4) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (900, 600), j[4]), v))
