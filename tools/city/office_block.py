"""Asahina Central: two office towers and a long low bank round a plaza that's raised a storey over the street, with a round court cut down through it.
The west tower (A) is at work: a lobby with gates, one whole floor of Tsukinowa Trading, plant above it, a garden cut into its brow and a heliport on
its head. The east tower (B) is being done over by the builders, one floor stripped to the slab; a glass bridge joins the two. The low house (C) is a
bank, shut since three, with a farm and a shrine on its roof.  x runs along the street (z -6..-1 is its pavement); the plaza is at 4, the court at 0.
A x 1..24, z 18..41, roof 56, deck for helicopters 61.  B x 57..78, z 0..25, roof 44.  C x 32..78, z 37..53, roof 20.  The bridge z 19..25 at 36."""
import math
from plan import Plan, STEP
from kit import H
import kit

CX, CZ, R = 41, 12, 9.45           # the court: its middle, and how far its floor goes
PIER = {0, 1, 6, 11, 12, 17, 22, 23} # (of a tower's 24: stone here, glass between, four panes at a time)
AROOF, BROOF, CROOF = 56, 44, 20

def board(p, k, w, h, x, y, z, f='north'):
    """A long sign on a wall: x, y, z is its bottom left as it's read."""
    dx, dz = {'north': (-1, 0), 'south': (1, 0), 'east': (0, -1), 'west': (0, 1)}[f]
    for i in range(w):
        for j in range(h): p.set(x + dx * i, y + j, z + dz * i, f'office_{k}_{i}_{j}', f)
def pick(*n): return 'aaaaaaddabbacab'[int(15 * H(*n))]
def shaft(p, x, z, m0, m1, wall, lamp=True):
    """A closed stair, a storey to a flight: x..x+2 by z..z+7 inside, a wall down its middle. Even floors land at its north end, odd at its south."""
    for y in range(4 * m0 + 1, 4 * m1 + 4): p.box(x + 1, y, z + 2, x + 1, y, z + 5, wall)
    for m in range(m0, m1 + 1):
        a = z if m % 2 == 0 else z + 6; p.box(x, 4 * m, a, x + 2, 4 * m, a + 1, 'concrete')
        if lamp: p.set(x + 1, 4 * m + 3, a if m % 2 == 0 else a + 1, 'walllamp', 'south' if m % 2 == 0 else 'north')
        if m < m1: p.stair(x + (0 if m % 2 == 0 else 2), 4 * m + 1, z + 2 if m % 2 == 0 else z + 5, 'south' if m % 2 == 0 else 'north', 4, 'concrete', under='concrete' if m == m0 else None)

# ---- the ground: how high it is everywhere, then whatever wall that needs
def land(p):
    top = {}
    for x in range(80):
        for z in range(-6, 54):
            d = math.hypot(x - CX, z - CZ); s = z > CZ and abs(x - CX) <= (z - CZ) * .95
            if z < 0: h, n = 0, 'kerb' if z == -6 else 'tactile' if z == -4 else 'paving'
            elif d <= R: h, n = 0, 'office_court'
            elif 38 <= x <= 44 and z < CZ: h, n = 0, 'office_paving'
            elif s and d <= 12.9: h = 1 if d <= 10.6 else 2 if d <= 11.75 else 3; n = 'office_granite'
            elif z <= 36 or 29 <= x and z > 36: h, n = 4, 'office_paving_dk' if z in (0, 4, 26, 36) or x in (25, 31, 50, 56) and z > 3 else 'office_paving'
            else: h, n = 0, 'office_paving_dk' if (x + z) % 9 == 0 else 'concrete'
            top[(x, z)] = [h, n, None]
    for x in range(40, 43): # the way up the middle of the tiers
        for i in range(4): top[(x, 22 + i)] = [1 + i, 'office_granite_dk_stairs', 'south']
    for a, b in ((7, 18), (51, 55)): # the ways up from the pavement
        for x in range(a, b + 1):
            for i in range(4): top[(x, i)] = [1 + i, 'office_granite_stairs', 'south']
    for x in range(25, 29): # and down behind, to the yard
        for i in range(4): top[(x, 37 + i)] = [4 - i, 'office_granite_stairs', 'north']
    for (x, z), (h, n, f) in top.items():
        p.set(x, h, z, n, f or 'north', 'bottom' if f else None); lo = min([top[c][0] for c in ((x + 1, z), (x - 1, z), (x, z + 1), (x, z - 1)) if c in top] + ([0] if x in (0, 79) or z == 53 else []))
        for y in range(1 if h < 4 or f else max(1, lo + 1), h): p.set(x, y, z, 'office_granite')
        if h and (x, 0, z) not in p.at: p.set(x, 0, z, 'concrete_dark')
    # the court's floor, its rings drawn on it a quarter at a time
    for i in range(10):
        for j in range(10):
            if (n := f'office_arc_{i}_{j}') in kit.BLOCKS:
                for x, z, f in ((i, j, 'north'), (-j, i, 'east'), (-i, -j, 'south'), (j, -i, 'west')):
                    if math.hypot(x, z) <= R: p.set(CX + x, 0, CZ + z, n, f)
    return top

# ---- the west tower
def tower_a(p):
    G, D = 'office_granite', 'office_granite_dk'
    p.box(2, 1, 19, 23, 4, 40, None); p.box(1, 0, 18, 24, 0, 41, 'concrete'); p.walls(1, 1, 18, 24, 3, 41, D)
    for i in range(24):
        for y in range(4, 57):
            m, r = divmod(y, 4); hi = y > 48 # (over the garden the front stands three further back)
            for x, z, f, k in ((1 + i, 21 if hi else 19, 'north', 0), (1 + i, 41, 'south', 1), (24, 18 + i, 'east', 2), (1, 18 + i, 'west', 3)):
                if k > 1 and (i == 0 and i not in PIER or z < 21 and hi): continue
                core = k == 3 and 3 <= i <= 20
                if core: n = 'office_slit' if i in (7, 8) and r else D if i in (11, 12) else G
                elif i in PIER: n = G
                elif y < 12: n = 'office_spandrel' if y == 4 and k else 'office_marble_dk' if y == 4 else 'office_view_foot' if y == 5 else 'office_view_head' if y == 11 else 'office_view'
                elif r == 0: n = 'office_spandrel'
                elif m == 9: n = ('office_view_foot', 'office_view', 'office_view_head')[r - 1]
                elif m == 10: n = 'office_louvre'
                else: n = f'office_g{pick(m, i // 6, k, 4)}{r - 1}'
                p.set(x, y, z, n, f)
            if i in PIER and y <= 48: p.set(1 + i, y, 18, G)
    # the shelves across its front, one storey in three; the garden's edge
    for y in (16, 28, 40):
        for i in range(24): i not in PIER and p.set(1 + i, y, 18, 'office_shade')
    p.box(1, 48, 18, 24, 48, 20, 'office_paving'); p.box(1, 48, 18, 24, 48, 18, D)
    # floors, where there's a floor to be on: the rest is other people's
    p.box(2, 4, 20, 23, 4, 40, 'office_marble'); p.box(2, 12, 20, 23, 12, 40, 'office_raw_tiled'); p.box(2, 36, 20, 23, 36, 40, 'office_carpet'); p.box(2, 40, 20, 23, 40, 40, 'office_raw_tiled'); p.box(2, 44, 20, 23, 44, 40, 'office_raw'); p.box(1, AROOF, 21, 24, AROOF, 41, 'office_paving_dk')
    # its core: a stair, a lift that works, one that's waiting for its engineer
    p.box(5, 1, 21, 5, AROOF - 1, 38, 'concrete'); [p.box(2, 1, z, 4, AROOF - 1, z, 'concrete') for z in (21, 30, 34, 38)]
    for y in range(1, AROOF): p.box(2, y, 22, 4, y, 29, None); p.box(2, y, 31, 4, y, 33, None); p.box(2, y, 35, 4, y, 37, None)
    p.walls(1, AROOF + 1, 21, 5, AROOF + 3, 30, G); p.box(1, AROOF + 4, 21, 5, AROOF + 4, 30, D); p.box(2, AROOF, 22, 4, AROOF, 29, None); shaft(p, 2, 22, 0, 14, 'concrete'); p.box(2, AROOF, 24, 2, AROOF, 27, 'concrete')

# ---- the east tower
def tower_b(p):
    P = 'office_panel'; w, d = {0, 1, 10, 11, 20, 21}, {0, 1, 12, 13, 24, 25}
    p.box(57, 0, 0, 78, 0, 25, 'concrete')
    for y in range(1, BROOF + 1):
        m, r = divmod(y, 4)
        for i in range(26):
            for x, z, f, piers, k in ((57 + i, 0, 'north', w, 0), (57 + i, 25, 'south', w, 1), (78, i, 'east', d, 2), (57, i, 'west', d, 3)):
                if i > 21 and k < 2 or k > 1 and i in (0, 25): continue
                foot = 'office_granite_dk' if y < 2 or i in piers else 'office_spandrel' if r < 2 else f'office_hd{r - 2}'; n = foot if m < 2 and k in (0, 3) and i not in (0, 25) else P if i in piers or r < 2 or m < 2 or y == BROOF or k == 2 and i > 12 else f'office_view{"_foot" if r == 2 else "_head"}' if m == 9 else f'office_h{pick(m, (i - 1) // 5, k, 9)}{r - 2}'.replace('hd', 'ha' if m % 2 else 'hd'); p.set(x, y, z, n, f)
    for m in range(2, 11): # a shelf over each long window, on the two sides that get looked at
        for i in range(26):
            if i < 22 and i not in w: p.set(57 + i, 4 * m + 4, -1, 'office_shade')
            if i not in d and not (m in (8, 9) and i > 17): p.set(56, 4 * m + 4, i, 'office_shade', 'west')
    p.box(58, 36, 1, 77, 36, 24, 'office_raw'); p.box(58, 40, 1, 77, 40, 24, 'office_raw'); p.box(58, BROOF, 1, 77, BROOF, 24, 'office_paving_dk')
    p.box(74, 4, 17, 74, BROOF - 1, 24, 'concrete'); p.box(74, 4, 16, 77, BROOF - 1, 16, 'concrete')
    for y in range(4, BROOF + 1): p.box(75, y, 17, 77, y, 24, None)
    p.walls(74, BROOF + 1, 16, 78, BROOF + 3, 25, P); p.box(74, BROOF + 4, 16, 78, BROOF + 4, 25, 'concrete_dark'); shaft(p, 75, 17, 1, 11, 'concrete'); p.box(75, BROOF, 19, 75, BROOF, 22, 'concrete')

# ---- the bridge: glass, a moving pavement each way, and its belly being painted
def bridge(p):
    S = 'office_spandrel'
    p.box(25, 36, 19, 56, 36, 25, S); p.box(25, 40, 19, 56, 40, 25, 'metal_grey'); p.box(25, 36, 20, 56, 36, 24, 'office_marble_dk')
    for x in range(25, 57):
        for y, n in ((37, '_foot'), (38, ''), (39, '_head')): p.set(x, y, 19, 'office_view' + n); p.set(x, y, 25, 'office_view' + n, 'south')
        p.set(x, 40, 19, S); p.set(x, 40, 25, S)
        if x % 6 == 2: p.box(x, 35, 19, x, 35, 25, S)
    p.box(25, 35, 20, 56, 35, 20, S); p.box(25, 35, 24, 56, 35, 24, S)
    for x in range(28, 54): p.set(x, 37, 21, 'play_belt', 'west'); p.set(x, 37, 23, 'play_belt', 'east') # (keep left: this is Japan)
    for x in range(27, 56, 4): p.set(x, 39, 22, 'office_led')

# ---- the low house
def low(p):
    B, D = 'tile_brown', 'office_granite_dk'
    p.walls(32, 5, 37, 78, CROOF, 53, B); p.box(33, CROOF, 38, 77, CROOF, 52, 'office_paving'); p.box(32, 4, 37, 78, 4, 53, D)
    for x in range(32, 79):
        p.set(x, 8, 37, D); p.set(x, CROOF, 37, D); p.set(x, 5, 37, D)
    for y in (12, 16):
        for x in range(32, 79): p.set(x, y, 37, 'office_panel'); p.set(x, y, 53, 'office_panel')
        for z in range(38, 53): p.set(32, y, z, 'office_panel'); p.set(78, y, z, 'office_panel')
    for x in range(34, 77, 4):
        for f in (2, 3, 4): p.win(x, 4 * f + 2, x + 1, 4 * f + 3, 37, frame='dark', glass='room' if (x * 5 + f) % 7 == 1 else 'sky', ends='sky_c' if (x + f) % 3 == 0 else None); p.win(x, 4 * f + 2, x + 1, 4 * f + 3, 53, 'south', frame='dark', glass='room' if (x * 3 + f) % 8 == 1 else 'sky')
    for x in range(32, 79): p.set(x, CROOF + 1, 37, 'coping_dark', 'east'); p.set(x, CROOF + 1, 53, 'coping_dark', 'east')
    for z in range(38, 53): p.set(32, CROOF + 1, z, 'coping_dark'); p.set(78, CROOF + 1, z, 'coping_dark')

    # the ground floor. From the west: the cash corner, open late; the bank with its shutters down; upstairs' own door; a noodle shop on its day off; the goods door
    p.box(34, 5, 37, 40, 7, 37, None); p.box(34, 5, 42, 40, 7, 42, 'office_wall'); [p.box(x, 5, 38, x, 7, 41, 'office_wall') for x in (34, 40)]; p.box(35, 4, 38, 39, 4, 41, 'office_marble'); p.box(34, 8, 38, 40, 8, 42, 'office_raw_tiled')
    for x in (34, 35, 36, 38, 39, 40): [p.set(x, y, 37, 'shop_glass' + ('_foot' if y == 5 else '_top' if y == 7 else '')) for y in (5, 6, 7)]
    p.door(37, 5, 37, 'autodoor'); p.set(37, 7, 37, 'shop_glass_top'); board(p, 'atm_name', 3, 1, 38, 8, 36); [p.set(x, 5, 41, 'office_atm') for x in (35, 37, 39)]; [p.set(x, 7, 39, 'office_led') for x in (36, 38)]; p.set(39, 5, 38, 'plant_2'); p.set(35, 5, 38, 'office_ash')
    p.box(43, 5, 37, 53, 7, 37, 'shutter'); board(p, 'bank', 7, 1, 51, 8, 36); p.set(42, 6, 36, 'office_bank_hours'); p.box(48, 5, 37, 48, 7, 37, D)
    board(p, 'firedoor', 1, 2, 57, 5, 37); p.set(58, 6, 36, 'mailboxes'); p.set(56, 7, 36, 'walllamp')
    p.box(62, 5, 37, 67, 7, 37, 'shutter_green'); board(p, 'kitchen_shut', 4, 1, 66, 8, 36); p.set(64, 6, 36, 'office_closed'); p.set(61, 5, 36, 'office_bamboo'); p.set(61, 6, 36, 'office_bamboo_top'); [p.set(x, 7, 36, 'play_awning') for x in (62, 63, 65, 66)]; p.set(64, 7, 36, 'play_awning'); p.set(68, 5, 36, 'crate_stack'); p.set(69, 5, 36, 'crate_y')
    p.box(71, 5, 37, 76, 7, 37, 'shutter'); p.set(73, 6, 36, 'office_keepout'); p.set(70, 7, 36, 'walllamp'); [p.set(x, 8, 36, 'walllamp') for x in (43, 53, 72)]
    for x in range(33, 78): p.set(x, 12, 36, 'office_shade') # (a shelf the length of it, over the first floor)
    # a window's been opened up on the second floor for the fire drill, and the chute's out of it, down to the plaza
    p.box(50, 13, 37, 53, 15, 40, None); p.wins = [w for w in p.wins if not (w[0] == 14 and w[3] == 50 and w[5] == 37)]; p.box(50, 12, 37, 53, 12, 40, 'office_marble_dk'); p.box(49, 13, 38, 49, 15, 41, 'office_wall'); p.box(54, 13, 38, 54, 15, 41, 'office_wall'); p.box(50, 13, 41, 53, 15, 41, 'office_wall'); p.box(49, 16, 38, 54, 16, 41, 'office_raw_tiled'); p.set(50, 15, 39, 'office_led'); p.set(53, 13, 40, 'office_locker'); p.set(52, 13, 40, 'office_locker'); p.set(50, 13, 37, 'rail_steel', 'south'); p.set(53, 13, 37, 'rail_steel', 'south'); p.set(50, 13, 40, 'office_boxes')
    p.set(52, 12, 36, None)
    for i in range(8): p.set(52, 12 - i, 36 - i, 'office_slide', 'south'); i < 7 and p.set(52, 11 - i, 36 - i, 'office_slide_under', 'south')
    board(p, 'drill', 4, 1, 53, 16, 36); p.set(52, 5, 28, 'play_mat'); [p.set(x, 5, z, 'cone') for x, z in ((50, 28), (54, 28), (50, 32), (54, 32))]; p.set(48, 5, 27, 'office_assembly')
    # its fire stair, up the west end: the way to the farm
    for k in range(4):
        y = 4 + 4 * k; out = k % 2 == 0
        for i in range(4): p.set(31 if out else 30, y + 1 + i, 42 + i if out else 45 - i, 'grate_step', 'south' if out else 'north')
        for x in (30, 31):
            for z in ((46, 47) if out else (40, 41)): p.set(x, y + 4, z, 'grate')
        if k < 3: p.set(30, y + 5, 47 if out else 40, 'rail_steel_corner', 'east' if not out else 'north'); p.set(31, y + 5, 47 if out else 40, 'rail_steel', 'north' if out else 'south'); p.set(30, y + 5, 46 if out else 41, 'rail_steel', 'east')
    p.set(30, CROOF + 1, 40, 'rail_steel_corner', 'east'); p.set(30, CROOF + 1, 41, 'rail_steel', 'east'); p.set(31, CROOF + 1, 40, 'rail_steel', 'south'); p.box(32, CROOF + 1, 40, 32, CROOF + 1, 41, None)
    for z in (39, 48): p.box(30, 5, z, 30, CROOF, z, 'timber_steel')
    p.set(31, 8, 39, 'walllamp', 'north'); [p.set(31, y, 49, 'walllamp', 'west') for y in (7, 15)]
    # the roof: beds the bank's people dig at lunch, panels, a shrine for luck with money, and the sign that turns
    for x in (36, 39, 42, 45):
        for z in range(42, 50): p.set(x, 21, z, 'office_beans' if (x + z // 3) % 3 == 0 else 'office_bed', 'east')
    p.box(34, CROOF, 40, 47, CROOF, 51, 'deck'); p.set(34, 21, 50, 'office_boxes'); p.set(34, 21, 51, 'sink', 'east'); p.set(48, 21, 40, 'office_bench', 'north'); p.set(49, 21, 40, 'office_bench', 'north'); p.set(35, 21, 39, 'crate'); p.set(36, 21, 39, 'crate_y')
    for x in range(52, 66, 2):
        for z in (45, 47, 49, 51): p.set(x, 21, z, 'office_solar')
    p.box(70, CROOF, 44, 76, CROOF, 51, 'gravel'); p.set(73, 21, 50, 'office_hokora'); p.set(73, 21, 46, 'office_torii'); [p.set(x, 21, 50, 'office_bamboo') for x in (70, 71, 75, 76)]; [p.set(x, 22, 50, 'office_bamboo_top') for x in (70, 71, 75, 76)]; p.set(71, 21, 48, 'toro'); p.set(75, 21, 48, 'toro'); [p.set(73, CROOF, z, 'flagstone') for z in range(44, 50)]; p.set(76, 21, 45, 'azalea')
    p.box(68, 21, 39, 70, 21, 40, 'office_chiller'); p.set(75, 21, 40, 'tank'); p.set(76, 21, 40, 'tank'); p.box(34, 21, 38, 34, 22, 38, 'office_post'); p.set(34, 23, 38, 'play_spin'); p.set(60, 21, 40, 'duct'); p.set(62, 21, 40, 'vent'); p.set(66, 21, 40, 'office_skylight'); p.set(58, 21, 41, 'plant_1')

# ---- the plaza
def tree(p, x, y, z, h, r, seed, cz=0):
    p.box(x, y, z, x, y + h, z, 'office_trunk')
    for i, (a, b, c) in enumerate(((0, 1, 0), (1, 0, 1), (-1, 0, 0), (0, 1, -1), (0, 2, 0))): p.blob(x + a, y + h + b, z + (b if cz else c) * (1 if cz else 1), r - (.7 if i else 0), 'leaf_green', .62, seed + i, .1)
def plaza(p):
    G, D = 'office_granite', 'office_granite_dk'
    for x in range(80):
        for z in range(37): # (a low kerb round the court's rim, to sit on; it's all that's between you and the drop)
            d = math.hypot(x - CX, z - CZ)
            if R < d <= 10.45 and p.at.get((x, 4, z), ('',))[0].startswith('office_paving') and not (z > CZ and abs(x - CX) <= (z - CZ) * .95): p.set(x, 5, z, D + '_slab', half='bottom')
    # over the way in, a bridge from one side to the other; the tower's name along the wall
    p.box(37, 4, 0, 45, 4, 1, D); p.set(39, 3, 1, 'office_led'); p.set(43, 3, 1, 'office_led'); board(p, 'name', 8, 1, 33, 2, -1); [p.set(x, 1, 0, 'office_upl') for x in (24, 28, 32, 36, 46, 49)]
    for a, b in ((1, 5), (20, 35), (46, 49)): [p.set(x, 5, 0, 'planter') for x in range(a, b + 1)]
    for x in (6, 19, 50, 56): [p.set(x, 5, z, 'office_bollard') for z in (0, 3)]
    for i in range(4): p.set(13, 2 + i, i, 'office_handrail', 'south'); p.set(12, 2 + i, i, 'office_handrail', 'south')
    for i in range(1, 4): p.set(43, 1 + i, 21 + i, None)
    # trees in kerbs you can sit on
    for i, (x, z) in enumerate(((3, 7), (3, 13), (22, 7), (22, 13), (28, 9), (34, 26), (62, 33), (70, 33))):
        for a in (-1, 0, 1):
            for b in (-1, 0, 1): p.set(x + a, 5, z + b, D + '_slab', half='bottom')
        p.set(x, 5, z, 'soil'); tree(p, x, 6, z, 4, 2.5, i * 3)
    for x, z in ((6, 6), (19, 6), (6, 14), (19, 14), (26, 4), (31, 23), (51, 23), (37, 34), (47, 34), (58, 30), (66, 35), (77, 30)): p.box(x, 5, z, x, 7, z, 'office_post'); p.set(x, 8, z, 'office_lamp')
    for x, z, f in ((9, 4, 'south'), (10, 4, 'south'), (15, 4, 'south'), (16, 4, 'south'), (26, 13, 'east'), (26, 14, 'east'), (38, 35, 'north'), (39, 35, 'north'), (43, 35, 'north'), (44, 35, 'north')): p.set(x, 5, z, 'office_bench', f)
    # Musubi: two steel rings, the small one hung on the great one's crown
    for n in kit.BLOCKS:
        if n.startswith('office_ring_'): y, z = map(int, n.split('_')[2:]); p.set(CX - (z - 8), 5 + y, 30, n, 'east')
        if n.startswith('office_link_'): y, z = map(int, n.split('_')[2:]); p.set(CX, 5 + y, 30 + z - 8, n)
    p.box(35, 4, 28, 47, 4, 32, D); p.set(45, 5, 28, 'office_plaque'); [p.set(x, 4, 28, 'office_upl', 'north') for x in ()]
    # Hitoiki, "a breather": the coffee stand by the tower's side door
    W = 'office_walnut'; p.box(28, 4, 29, 33, 4, 33, 'deck'); p.box(27, 8, 29, 34, 8, 34, 'office_marble_dk'); p.box(28, 5, 33, 33, 7, 33, W); p.box(33, 5, 30, 33, 7, 32, W); p.box(28, 5, 31, 28, 7, 32, W)
    for x in (28, 33): p.box(x, 5, 29, x, 7, 29, 'timber')
    for x in (29, 30, 31, 32): p.set(x, 5, 29, 'office_bar'); p.set(x, 7, 28, 'play_awning')
    p.box(28, 5, 30, 28, 7, 30, None); p.set(32, 6, 29, 'office_espresso', 'south'); p.set(29, 6, 29, 'till', 'south'); p.row(29, 5, 32, 'fridge_home office_pantry sink kitchen'); p.set(30, 7, 32, 'shelf'); p.set(31, 7, 32, 'shelf'); p.set(32, 7, 30, 'office_led'); p.set(30, 7, 30, 'office_led'); p.set(31, 8, 28, 'office_cafe'); p.set(33, 6, 28, 'office_brew'); p.set(34, 5, 28, 'menu_board')
    for x, z in ((36, 24 + 9), (47, 29), (44, 27)):
        p.set(x, 5, z, 'office_parasol'); p.set(x, 6, z, 'office_parasol_pole'); p.set(x, 7, z, 'office_parasol_top'); p.set(x - 1, 5, z, 'court_chair', 'east'); p.set(x + 1, 5, z, 'court_chair', 'west')
    p.set(35, 5, 30, 'office_bench', 'west') if (35, 5, 30) not in p.at else None
    # the smokers' box, sent as far off as it would go
    for x in range(74, 79):
        for y, n in ((5, '_foot'), (6, '_mid'), (7, '_head')): p.set(x, y, 36, None); p.set(x, y, 35, 'office_part' + n)
    for z in (33, 34):
        for y, n in ((5, '_foot'), (6, '_mid'), (7, '_head')): p.set(78, y, z, 'office_part' + n, 'east'); p.set(74, y, z, 'office_part' + n, 'west')
    p.box(74, 8, 32, 78, 8, 35, 'metal_grey_slab', half='bottom'); [p.box(x, 5, 32, x, 7, 32, 'office_post') for x in (74, 78)]; p.set(76, 5, 34, 'office_ash'); p.set(76, 8, 31, 'office_smoke_sign'); p.set(76, 7, 33, 'office_tube')
    # the court: water down its west side, bamboo up its east
    for x in range(30, 34):
        for z in range(7, 16):
            if R < math.hypot(x - CX, z - CZ) <= 10.8 and (x, 3, z) in p.at: [p.set(x, y, z, 'office_fall', 'east') for y in (1, 2, 3)]; p.set(x, 4, z, 'office_fall_lip', 'east'); p.set(x, 5, z, None)
            if 8.4 < math.hypot(x - CX, z - CZ) <= R: p.set(x, 0, z, 'water'); p.set(x, -1, z, D)
    for z in range(6, 18):
        for x in range(48, 52):
            if 8.5 < math.hypot(x - CX, z - CZ) <= R: p.set(x, 0, z, 'gravel'); h = 4 + int(4 * H(x, z, 8)); p.box(x, 1, z, x, h, z, 'office_bamboo', ('north', 'east', 'south', 'west')[(x + z) % 4]); p.set(x, h + 1, z, 'office_bamboo_top', ('north', 'south')[z % 2]); H(x, z) > .4 and p.set(x, h, z, 'office_bamboo_top', 'east')
    for x, z in ((34, 6), (48, 5), (36, 18), (46, 18), (37, 4), (45, 4)): p.set(x, 1, z, 'office_bollard') if (x, 1, z) not in p.at and (x, 0, z) in p.at else None
    # the pavement: trees, lamps, bicycles
    for i, x in enumerate((4, 24, 34, 48, 62, 74)): p.set(x, 0, -5, 'soil'); tree(p, x, 1, -5, 5, 1.7, 40 + i * 5, 1)
    for x in (14, 41, 56, 69): p.box(x, 1, -6, x, 4, -6, 'pole'); p.set(x, 5, -6, 'street_lamp')
    for i, x in enumerate((64, 65, 66, 67, 68)): p.set(x, 1, -5, 'office_rack' if i == 2 else ('bike', 'bike_blue', '', 'bike_sport', 'bike')[i], 'north' if i == 2 else 'east' if i % 2 else 'west') if i != 2 else p.set(x, 1, -5, 'office_rack')
    p.set(28, 1, -5, 'office_bench', 'south'); p.set(29, 1, -5, 'office_bench', 'south'); p.set(8, 1, -5, 'postbox', 'south')
    # the builders' front, and their yard round the back
    board(p, 'refit', 4, 2, 69, 5, -1); board(p, 'firedoor', 1, 2, 62, 1, 0); p.set(63, 2, -1, 'office_keepout'); p.set(61, 3, -1, 'walllamp'); [p.set(x, 1, -1, 'cone') for x in (60, 64)]

def ring_wall(p, inside, y, wall, foot=None, high=3):
    """Walls round a room that's been cut out of the solid: inside, its cells; whatever's there already stays."""
    for x, z in inside:
        for dx, dz in ((1, 0), (-1, 0), (0, 1), (0, -1)):
            for k in range(high):
                c = (x + dx, y + k, z + dz)
                if (x + dx, z + dz) not in inside and c not in p.at: p.set(*c, foot if foot and k == 0 else wall)
def glass(p, x0, z0, x1, z1, y, f):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1): p.set(x, y, z, 'office_part_foot', f); p.set(x, y + 1, z, 'office_part_mid', f); p.set(x, y + 2, z, 'office_part_head', f)
def partition(p, x0, z0, x1, z1, y): p.box(x0, y, z0, x1, y, z1, 'office_wall_foot'); p.box(x0, y + 1, z0, x1, y + 2, z1, 'office_wall')
def leaf(p, x, y, z, n, f):
    """A door in a wall, and what's over it."""
    p.door(x, y, z, n, f); p.set(x, y + 2, z, 'office_part_head' if n == 'office_glassdoor' else 'office_wall', f)

# ---- in at the front: gates, a desk with two people at it, and past them the lifts
def lobby(p):
    W, K, E = 'office_walnut', 'office_marble_dk', 5
    for x in (9, 10, 15, 16): p.door(x, E, 19, 'autodoor', side='left' if x in (9, 15) else 'right'); p.set(x, 7, 19, 'office_view')
    for z in (26, 27): p.door(24, E, z, 'autodoor', 'east', 'right' if z == 26 else 'left'); p.set(24, 7, z, 'office_view', 'east')
    p.box(6, 8, 13, 19, 8, 17, 'office_spandrel'); [p.box(x, 5, 13, x, 7, 13, 'office_post') for x in (6, 19)]; [p.set(x, 7, 15, 'office_led') for x in (8, 11, 14, 17)]
    p.box(8, 4, 20, 11, 4, 28, K); p.box(14, 4, 20, 17, 4, 24, K); p.box(8, 4, 25, 17, 4, 26, K); p.box(6, 4, 30, 10, 4, 40, K); p.box(18, 4, 20, 23, 4, 24, 'office_carpet_c')
    p.box(11, E, 31, 20, 11, 31, W); p.box(11, E, 29, 11, 7, 30, W); p.box(11, E, 32, 11, 11, 40, 'office_granite'); board(p, 'name', 8, 1, 19, 8, 30)
    for x in range(12, 19): p.set(x, E, 28, 'office_reception')
    p.set(13, 6, 28, 'till', 'south'); p.set(18, 6, 28, 'plant_2'); [p.set(x, E, 30, 'office_cabinet') for x in (13, 14, 17, 18)]; p.set(20, E, 27, 'office_tablet'); p.set(11, E, 27, 'office_tablet')
    for x in (6, 8, 10): p.set(x, E, 29, 'office_gate')
    # the lifts, and what's on each floor (but one)
    for z in (33, 37): board(p, 'lift', 3, 2, 5, E, z, 'east')
    p.box(5, 7, 31, 5, 11, 37, 'office_granite'); p.box(5, 8, 21, 5, 11, 30, 'office_granite'); p.box(5, E, 21, 5, 11, 27, W); p.box(5, E, 34, 5, 7, 34, 'office_granite'); p.box(5, E, 38, 5, 11, 38, 'office_granite'); p.box(5, E, 29, 5, 11, 30, W); p.box(5, 7, 28, 5, 11, 28, W); p.box(2, E, 21, 4, 11, 21, W); p.box(2, E, 38, 4, 11, 38, 'office_granite')
    board(p, 'floors', 3, 4, 6, E, 26, 'east'); p.set(6, 7, 32, 'office_lifttime', 'east'); p.set(6, 7, 36, 'office_lifttime_no', 'east'); p.set(6, 5, 34, 'office_lift_btn', 'east'); p.set(6, 6, 36, 'office_inspect', 'east'); p.set(7, E, 35, 'office_rope', 'east'); p.set(7, E, 36, 'office_rope', 'east'); p.set(7, E, 37, 'office_rope', 'east')
    p.door(5, E, 28, 'steeldoor', 'east'); p.set(3, E, 20, 'office_pachira'); p.set(5, E, 20, 'office_pachira'); p.set(3, E, 39, 'office_pachira'); p.set(10, E, 40, 'office_pachira')
    p.set(12, E, 20, 'office_umbrellas', 'south'); p.set(13, E, 20, 'office_umbrellas', 'south'); p.set(7, E, 20, 'office_bagger', 'south'); p.set(18, E, 20, 'office_bagger', 'south')
    for x in (20, 21, 22): p.set(x, E, 21, 'office_lounge', 'south'); p.set(x, E, 22, 'office_lowtable', 'south' if x % 2 else 'north'); p.set(x, E, 23, 'office_lounge', 'north')
    p.set(23, E, 20, 'office_pachira'); p.set(23, E, 24, 'office_pachira')
    for x, z in ((9, 22), (15, 22), (21, 22), (9, 26), (15, 26), (21, 27), (8, 32), (8, 36), (15, 35), (20, 35), (8, 39), (17, 39)): p.set(x, 8, z, 'office_bar_light'); p.box(x, 9, z, x, 11, z, 'office_bar_cords')
    # behind the wall: the post, and somewhere to eat a rice ball
    partition(p, 21, 31, 23, 31, E); leaf(p, 22, E, 31, 'office_glassdoor', 'north'); leaf(p, 11, E, 39, 'office_glassdoor', 'west')
    for x in range(12, 20): p.set(x, E, 32, 'office_parcel', 'south'); p.set(x, 6, 32, 'office_parcel', 'south')
    for z, n in ((34, 'vend'), (35, 'vend_blue'), (36, 'vend')): p.set(12, E, z, n, 'east')
    p.set(12, E, 37, 'bin', 'east'); p.set(20, E, 33, 'office_parcels', 'south'); p.set(23, E, 32, 'office_boxes', 'west'); p.set(23, E, 33, 'office_boxes', 'west')
    for x, z in ((16, 36), (20, 38), (16, 39)): p.set(x, E, z, 'court_table_set' if x == 20 else 'court_table'); p.set(x - 1, E, z, 'court_chair', 'east'); p.set(x + 1, E, z, 'court_chair', 'west')
    p.set(23, E, 40, 'office_pachira'); p.set(22, E, 36, 'office_water', 'west')

# ---- under it all: the guards' room beside the court, the plant, and the pit of the lift that's waiting
def under(p):
    room = {(x, z) for x in range(25, 31) for z in range(15, 23)} | {(31, 17), (31, 18)}
    for x, z in room: [p.set(x, y, z, None) for y in (1, 2, 3)]; p.set(x, 0, z, 'floor_shop')
    ring_wall(p, room, 1, 'office_wall', 'office_wall_foot'); p.door(32, 1, 17, 'steeldoor', 'east'); p.set(32, 3, 17, 'office_granite'); p.set(33, 3, 17, 'walllamp', 'east'); p.set(33, 2, 16, 'office_keepout', 'east') if (32, 2, 16) in p.at and (33, 2, 16) not in p.at else None
    p.door(24, 1, 21, 'steeldoor', 'east'); p.set(24, 3, 21, 'office_wall')
    for z in (16, 17, 18): p.set(25, 1, z, ('office_desk', 'office_desk_c', 'office_desk')[z - 16], 'east')
    p.set(26, 1, 16, 'office_chair', 'west'); p.set(26, 1, 18, 'office_chair_jacket', 'west'); p.set(25, 2, 17, 'office_cctv', 'east'); p.set(29, 1, 15, 'office_locker', 'south'); p.set(30, 1, 15, 'office_locker', 'south'); p.set(28, 1, 15, 'office_files', 'south'); p.set(28, 2, 15, 'office_boxes', 'south'); p.set(30, 1, 22, 'office_pantry'); p.set(29, 1, 22, 'fridge_home'); p.set(27, 2, 22, 'office_helmets'); p.set(30, 1, 20, 'office_lounge', 'west'); p.set(28, 2, 22, 'posters') if False else None
    for x, z in ((27, 17), (28, 20), (30, 17)): p.set(x, 3, z, 'office_led')
    # the plant room
    for x in (6, 23):
        for z in range(19, 41): p.set(x, 0, z, 'concrete_dark')
    for z in range(24, 32): p.set(23, 1, z, 'office_switch', 'west'); p.set(22, 0, z, 'hazard')
    for x, z in ((9, 23), (12, 23), (15, 23), (9, 29), (12, 29)): p.set(x, 0, z, 'hazard'); p.set(x, 1, z, 'office_pump'); p.set(x + 1, 1, z, 'office_valve'); p.set(x, 2, z, 'office_pipe', 'y')
    for x in range(7, 24): p.set(x, 3, 23, 'office_pipe', 'x'); p.set(x, 3, 26, 'office_pipe_hot', 'x'); p.set(x, 3, 29, 'office_pipe', 'x')
    for z in (23, 26, 29): p.set(6, 3, z, 'office_pipe_hot' if z == 26 else 'office_pipe', 'x')                            # (wall to wall)
    for x in (12, 19): [p.set(x, 3, z, 'office_pipe', 'z') for z in range(30, 34)]                                       # on to the chillers and the tank
    p.set(12, 3, 34, 'office_pipe', 'y')
    for x, z in ((22, 23), (7, 26), (18, 26), (7, 29)): p.box(x, 1, z, x, 2, z, 'office_pipe' if z != 26 else 'office_pipe_hot', 'y') # down to the floor, and through it
    p.box(17, 1, 34, 21, 2, 38, 'metal_white'); p.box(17, 3, 34, 21, 3, 38, 'metal_grey_slab', half='bottom'); p.box(8, 1, 34, 12, 1, 36, 'office_chiller'); p.box(8, 2, 34, 12, 2, 35, 'office_chiller'); p.set(16, 1, 36, 'office_valve'); p.box(9, 3, 34, 9, 3, 40, 'office_bigduct', 'east'); p.set(13, 1, 33, 'drum'); p.set(14, 1, 33, 'drum'); p.set(6, 1, 39, 'tool_chest', 'east'); p.set(6, 1, 40, 'workbench'); p.set(7, 1, 40, 'workbench'); p.set(8, 1, 40, 'parts'); p.set(6, 2, 40, 'tool_wall')
    for x in range(14, 18): p.door(x, 1, 41, 'garage', 'south')
    for x, z in ((8, 21), (13, 21), (19, 21), (10, 25), (16, 25), (20, 27), (10, 31), (15, 31), (20, 32), (7, 32), (7, 37), (14, 36), (15, 39), (20, 40), (11, 39), (22, 36), (4, 19), (3, 40)): p.set(x, 3, z, 'office_tube')
    p.door(5, 1, 22, 'steeldoor', 'east'); p.set(5, 3, 22, 'concrete'); p.door(5, 1, 36, 'steeldoor', 'east'); p.set(5, 3, 36, 'concrete'); p.set(6, 3, 36, 'office_keepout', 'east') if (6, 3, 36) not in p.at else None
    p.set(2, 1, 39, 'pallet_load'); p.set(2, 1, 40, 'office_boxes'); p.set(3, 1, 19, 'office_paint'); p.set(2, 1, 19, 'crate_stack')
    # the shaft: sills on the one side, brackets on the other, two up from one to the next; the weight; the ropes; the car stuck at eleven
    p.box(2, 0, 35, 4, 0, 37, 'concrete_dark'); p.set(3, 1, 35, 'office_buffer'); p.set(3, 1, 37, 'office_buffer')
    for y in range(4, 45, 4): p.set(4, y, 36, 'office_sill', 'west'); y in (4, 12, 20, 28, 36, 44) and p.set(3, y + 2, 37, 'walllamp', 'north')
    for y in (6, 10, 14, 26, 30, 34, 38, 42): p.set(2, y, 36, 'office_sill', 'east')
    for y in range(1, 45): p.set(3, y, 35, 'office_guide', 'south') if (3, y, 35) not in p.at else None
    for y in (18, 19, 20, 21): p.set(2, y, 36, 'office_weight', 'east')
    for y in range(22, 46): (2, y, 36) not in p.at and p.set(2, y, 35, 'line_cable', 'y')
    p.box(2, 46, 35, 4, 48, 37, 'office_car'); p.box(2, 49, 35, 4, 49, 37, 'office_car_top')

# ---- eight: nobody's name's on the board, the lift doesn't stop, and the door on the stairs says it's a cupboard
def eighth(p):
    Y = 33; hall = {(x, z) for x in range(6, 24) for z in (21, 22, 23)}; den = {(x, z) for x in range(6, 17) for z in range(25, 39)}
    for x, z in hall: p.set(x, 32, z, 'office_carpet_b')
    for x, z in den: p.set(x, 32, z, 'office_carpet_c' if 9 <= x <= 14 and 27 <= z <= 32 else 'office_carpet')
    ring_wall(p, hall, Y, 'office_wall', 'office_wall_foot'); ring_wall(p, den, Y, 'office_wall', 'office_wall_foot')
    for z in (21, 22, 23): [p.set(24, y, z, 'office_view' + ('_foot' if y == Y else '_head' if y == 35 else ''), 'east') for y in (33, 34, 35)]
    p.set(24, Y, 22, None); p.set(24, 34, 22, None) # (a pane that doesn't shut)
    p.door(5, Y, 22, 'steeldoor', 'east'); p.set(4, 35, 23, 'office_store_sign', 'west'); p.box(8, Y, 24, 9, 34, 24, None); p.set(8, 34, 24, 'office_uniforms'); p.set(9, 34, 24, 'office_uniforms')
    p.box(5, Y, 36, 5, 34, 36, None); p.set(5, 35, 36, 'concrete')
    for x, z, n, f in ((13, 21, 'office_boxes', 'south'), (14, 21, 'office_boxes', 'south'), (17, 21, 'office_locker', 'south'), (18, 21, 'office_locker', 'south'), (21, 23, 'office_whiteboard', 'north'), (11, 21, 'office_steps', 'east'), (6, 21, 'office_cabinet', 'south'), (12, 23, 'office_chair_meet', 'north'), (15, 23, 'trash', 'north')): p.set(x, Y, z, n, f)
    p.set(9, 35, 22, 'office_tube'); p.set(20, 35, 22, 'office_tube'); p.set(14, 35, 22, 'office_tube')
    for z in (26, 28, 30): p.set(16, Y, z, 'office_nap', 'east')
    for z in (26, 28): p.set(6, Y, z, 'office_nap', 'west')
    p.set(12, Y, 29, 'kotatsu'); p.set(11, Y, 29, 'cushion'); p.set(13, Y, 29, 'cushion'); p.set(12, Y, 30, 'cushion'); p.set(12, Y, 26, 'tv', 'south'); p.set(11, Y, 25, 'office_manga', 'south'); p.set(13, Y, 25, 'office_manga', 'south'); p.set(14, Y, 25, 'bookcase', 'south'); p.set(15, Y, 25, 'bookcase', 'south'); p.set(14, 34, 25, 'office_manga', 'south'); p.set(10, Y, 32, 'office_manga'); p.set(9, Y, 29, 'office_manga', 'east')
    p.row(9, Y, 38, 'fridge_home office_pantry sink shelf'); p.set(13, Y, 38, 'office_water'); p.set(14, 34, 38, 'office_motto'); p.set(16, Y, 34, 'sofa', 'west'); p.set(16, Y, 35, 'sofa', 'west'); p.set(15, Y, 33, 'office_pachira'); p.set(16, Y, 37, 'laundry', 'west') if False else None; p.set(6, Y, 31, 'office_locker', 'east'); p.set(6, Y, 32, 'office_locker', 'east'); p.set(6, 34, 34, 'office_schedule', 'east')
    p.set(12, 35, 29, 'pendant'); p.set(8, 35, 26, 'office_tube'); p.set(8, 35, 35, 'office_led'); p.set(14, 35, 35, 'office_led'); p.set(14, 35, 27, 'lantern_white'); p.set(8, 35, 31, 'lantern_white')
    p.box(15, Y, 38, 15, 36, 38, 'office_ladder', 'y')

# ---- nine: Tsukinowa Trading, thirty-odd desks' worth of a Tuesday
def nine(p):
    Y = 37; A, B = 'office_carpet', 'office_carpet_b'
    p.box(6, 36, 24, 23, 36, 25, B); p.box(9, 36, 25, 10, 36, 40, B); p.box(20, 36, 20, 22, 36, 34, B); p.box(6, 36, 30, 8, 36, 38, 'office_marble'); p.box(18, 36, 36, 23, 36, 40, 'office_carpet_c'); p.set(15, 36, 38, None)
    partition(p, 5, 21, 5, 38, Y); partition(p, 2, 21, 4, 21, Y); partition(p, 2, 38, 4, 38, Y); board(p, 'lift', 3, 2, 5, Y, 33, 'east'); p.box(5, Y, 36, 5, 38, 36, None); [p.set(5, Y + j, z, f'office_lift_{i}_{j}', 'east') for i, z in ((0, 37), (2, 35)) for j in (0, 1)]
    p.set(6, 39, 32, 'office_lifttime', 'east'); p.set(6, 39, 36, 'office_lifttime_no', 'east'); p.set(6, Y, 36, 'barrier', 'east'); p.set(6, Y, 34, 'office_lift_btn', 'east'); leaf(p, 5, Y, 28, 'steeldoor', 'east')
    p.box(9, Y, 30, 9, 39, 38, 'office_walnut'); board(p, 'tsukinowa', 5, 2, 8, 38, 32, 'west'); p.set(8, Y, 38, 'office_pachira'); p.set(8, Y, 30, 'office_pachira')
    # two meeting rooms along the front, and the way in off the bridge
    glass(p, 6, 24, 18, 24, Y, 'south'); partition(p, 12, 20, 12, 23, Y); partition(p, 19, 20, 19, 24, Y); leaf(p, 11, Y, 24, 'office_glassdoor', 'south'); leaf(p, 13, Y, 24, 'office_glassdoor', 'south')
    for x0, k in ((8, 'a'), (15, 'b')):
        for x in (x0, x0 + 1):
            for z in (21, 22): p.set(x, Y, z, 'office_meeting_set' if (x + z) % 2 else 'office_meeting')
            p.set(x, Y, 20, 'office_chair_meet', 'south'); p.set(x, Y, 23, 'office_chair_meet', 'north')
        p.set(x0 + 2, Y, 21, 'office_chair_meet', 'west'); p.set(x0 + 2, Y, 22, 'office_chair_meet', 'west'); p.set(x0 - 2 if k == 'a' else x0 - 2, 38, 22, 'office_talk', 'east'); p.set(x0 + 1, 39, 22, 'office_led'); p.set(x0 - 1, 39, 22, 'office_led'); p.set(x0 + 4 if k == 'a' else 14, 39, 25, f'office_meet_{k}', 'south') if False else None
    p.set(18, Y, 20, 'office_whiteboard', 'west'); p.set(11, Y, 20, 'office_pachira'); p.set(6, Y, 20, 'office_cabinet', 'east'); p.set(10, 39, 25, 'office_meet_a', 'south') if False else None
    for z in (21, 22, 23): p.door(24, Y, z, 'autodoor', 'east', 'left' if z == 23 else 'right'); p.set(24, 39, z, 'office_view_head', 'east')
    p.set(20, Y, 20, 'office_lounge', 'south'); p.set(21, Y, 20, 'office_lounge', 'south'); p.set(23, Y, 20, 'office_pachira'); p.set(20, Y, 21, 'office_tablet', 'south') if False else None; p.set(22, Y, 20, 'office_umbrellas', 'south')
    # the floor itself: a section to an island, whoever runs it at the end of it looking down the row
    n = 0
    for z, s in ((27, 'one'), (32, 'two')):
        for x in range(11, 17):
            for zz, f, c, g in ((z, 'north', z - 1, 'south'), (z + 1, 'south', z + 2, 'north')): n += 1; p.set(x, Y, zz, ('office_desk', 'office_desk_b', 'office_desk_c', 'office_desk', 'office_desk_b')[n * 3 % 5], f); p.set(x, Y, c, 'office_chair_jacket' if n % 4 == 1 else 'office_chair', g)
        p.set(17, Y, z, 'office_files', 'west'); p.set(17, Y, z + 1, 'office_files', 'west'); p.set(18, Y, z, 'office_desk_c', 'east'); p.set(18, Y, z + 1, 'office_desk', 'east'); p.set(19, Y, z, 'office_chair_jacket', 'west'); p.set(14, 39, z, 'office_hang_' + s, 'south')
    for x in (8, 12, 16, 21):
        for z in (25, 30, 35): p.set(x, 39, z, 'office_led')
    for x, z in ((7, 28), (7, 32), (7, 37), (12, 39), (16, 38), (20, 37), (22, 39), (22, 21), (3, 40), (3, 20)): p.set(x, 39, z, 'office_led')
    for z in (25, 28, 31, 34): p.set(23, Y, z, 'office_cabinet', 'west')
    for z in (26, 27, 32, 33): p.set(23, Y, z, 'office_files', 'west')
    p.set(23, Y, 29, 'office_pachira'); p.set(23, 38, 32, 'plant_1'); p.set(23, 38, 26, 'office_boxes', 'west')
    p.set(10, 38, 31, 'office_schedule', 'east'); p.set(10, 38, 34, 'posters', 'east'); p.set(10, Y, 36, 'office_water', 'east'); p.set(10, Y, 37, 'office_pantry', 'east'); p.set(10, Y, 38, 'fridge_home', 'east')
    p.set(11, Y, 40, 'office_copier'); p.set(12, Y, 40, 'office_shredder'); p.set(13, Y, 40, 'office_cabinet'); p.set(14, Y, 40, 'office_files'); p.set(15, Y, 40, 'office_files'); p.set(16, Y, 40, 'office_boxes'); p.set(16, Y, 38, 'office_steps', 'east') if False else None; p.set(14, Y, 38, 'barrier', 'east'); p.set(16, Y, 36, 'office_parcels'); p.set(13, 39, 37, 'office_hang_general')
    for x in (2, 3, 4): p.set(x, Y, 39, 'office_locker', 'south')
    p.set(6, Y, 40, 'office_uniforms'); p.set(7, Y, 40, 'office_uniforms'); p.set(2, Y, 20, 'office_boxes', 'south'); p.set(4, Y, 20, 'plant_2')
    # Mr Kito's corner: he can see the plaza, the bank, and who's leaving early
    glass(p, 17, 35, 23, 35, Y, 'north'); partition(p, 17, 36, 17, 40, Y); leaf(p, 19, Y, 35, 'office_glassdoor', 'north')
    p.set(21, Y, 38, 'office_bossdesk', 'south'); p.set(21, Y, 39, 'office_chair_boss', 'north'); p.set(21, Y, 36, 'office_chair_meet', 'south'); p.set(23, Y, 40, 'office_pachira'); p.set(18, Y, 40, 'office_trophies'); p.set(19, Y, 40, 'bookcase'); p.set(18, 38, 38, 'office_motto', 'east'); p.set(18, Y, 38, 'office_golf')
    # the ceiling's open where the electrician's at it: his steps, his cone, and a loom of cable hanging down from the floor above
    p.box(20, 40, 30, 21, 40, 30, None); p.set(20, Y, 30, 'office_steps', 'east'); p.set(22, Y, 30, 'cone'); p.set(21, 39, 30, None); p.box(21, 38, 30, 21, 43, 30, 'office_loom', 'y')

# ---- ten: air, water and cable for everyone else, louvres all round
def ten(p):
    Y = 41
    leaf(p, 5, Y, 22, 'steeldoor', 'east'); p.set(5, 43, 22, 'concrete'); p.box(5, Y, 36, 5, 42, 36, None); leaf(p, 24, Y, 22, 'steeldoor', 'east'); p.set(24, 43, 22, 'office_louvre', 'east')
    for x0 in (8, 14):
        p.box(x0, Y, 26, x0 + 2, 42, 33, 'office_ahu'); [p.set(x0 + i, Y + j, 26, 'office_ahu_fan') for i in range(3) for j in (0, 1)]
        for z in range(27, 33): p.set(x0 + 1, 43, z, 'office_bigduct', 'east')
        for z in range(34, 41): p.set(x0 + 1, 43, z, 'office_bigduct', 'east')
        p.set(x0 + 1, 43, 33, 'office_bigduct', 'east')
    for x in range(6, 24): p.set(x, 43, 24, 'office_pipe', 'x'); (x not in (9, 15)) and p.set(x, 43, 35, 'office_pipe_hot', 'x')
    for z in range(20, 41): p.set(23, 43, z, 'office_tray', 'east') if (23, 43, z) not in p.at else None
    for x in range(12, 14): p.set(x, Y, 29, 'office_bigduct'); 
    for x in (18, 19): p.set(x, Y, 36, 'office_bigduct')
    p.set(17, Y, 36, 'office_bigduct'); p.set(20, Y, 36, 'office_valve'); p.set(22, Y, 40, 'office_switch'); p.set(21, Y, 40, 'office_switch'); p.set(7, Y, 40, 'tool_chest'); p.set(8, Y, 40, 'office_boxes'); p.set(20, Y, 28, 'tool_chest', 'east'); p.set(22, Y, 29, 'spool'); p.set(19, Y, 30, 'cone'); p.set(6, Y, 21, 'office_paint')
    for x, z in ((8, 22), (14, 22), (20, 22), (7, 28), (12, 27), (12, 32), (19, 27), (19, 32), (7, 37), (13, 38), (19, 38), (22, 34), (3, 20), (3, 40), (7, 33)): p.set(x, 43, z, 'office_tube') if (x, 43, z) not in p.at else None

def office_block():
    p = Plan('office_block'); land(p); tower_a(p); tower_b(p); bridge(p); low(p); plaza(p); lobby(p); under(p); eighth(p); nine(p); ten(p)
    return p

if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = office_block(); p.check((0, 4, 8, 12, 16)); print(len(p.at))
    v = [('t0', (62, 9, -52), (38, 24, 14), 72, False), ('t2', (41, 3, -14), (41, 9, 30), 66, False), ('t3', (68, 13, 40), (30, 6, 24), 74, False), ('t4', (20, 14, 2), (46, 6, 32), 70, False)]
    v = [q for q in v if len(sys.argv) < 3 or q[0] in sys.argv[2:]]
    with cf.ThreadPoolExecutor(3) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (1000, 700), j[4]), v))
