"""Crescent Street (Mikazuki-dori), the night street: under a crescent moon of red bulbs lying on its back over the mouth, thirteen wide between buildings eight
floors high and one room wide, a sign to every floor; thirty back it opens on a square in front of the pachinko hall, with a batting cage lit up green on its roof.
Faded by day, everything on by night. The main road's pavement is z -6..-1, fronts are at z 0, the street is x 39..51, the square x 34..52, z 14..31.
Gone into: the drugstore, the standing bar, the arcade (with a crane game two floors high that you can be the prize of), the capsule hotel, the karaoke, the
pachinko hall, three bars the size of cupboards in Firefly Lane, a lift shaft whose lift is stuck. Behind the bars, a shrine. Everything else is shut, and says why.
The runs: `eight floors up` (the signs round the corner of the Kaguya Building, the window cleaner's cradle, a cable over the street, down the wire to the fire tower,
the top of the net), `last train` (quick: over the bars' roofs, the pachinko hall's ball conveyors, out by the square), `the prize` (hidden: capsules, exhaust, the beer
garden, through the arcade's skylight into the crane game, out of its chute, and by way of a photo booth to the room where the machines are mended)."""
from plan import Plan, STEP
from kit import H
import kit

def tall(p, x, y, z, n, f='north'): p.set(x, y, z, n, f); p.set(x, y + 1, z, n + '_up', f) # (a thing two blocks high)
def sign(p, x, y, z, k, f, h=3): [p.set(x, y + i, z, f'neon_{k}_{i}', f) for i in range(h)]
def signs(p, x, z, f, kinds, first=1, cap=True):
    """Up a wall, a sign to a floor with its number over it; None: that floor's is on the other wall ('' leaves a bare bracket)."""
    for k, s in enumerate(kinds, first):
        if s is None: continue
        if s == '': p.set(x, 4 * k + 2, z, 'neon_bracket', f); continue
        sign(p, x, 4 * k + 1, z, s, f); cap and p.set(x, 4 * k + 4, z, f'neon_f{k + 1}', f)
def shell(name, x0, z0, x1, z1, n, wall, roof='concrete', floor='concrete', band=None):
    """Four walls, a floor and a roof n storeys up; a band of something else at each floor's line."""
    p = Plan('neon_' + name); T = 4 * n; p.box(x0, 0, z0, x1, 0, z1, floor); p.walls(x0, 1, z0, x1, T, z1, wall); p.box(x0 + 1, T, z0 + 1, x1 - 1, T, z1 - 1, roof)
    for k in range(1, n + 1) if band else (): p.walls(x0, 4 * k, z0, x1, 4 * k, z1, band)
    return p
def face(p, f, at, spans, floors, full=False, frame='dark', lit=.55, seed=0, skip=()):
    """Windows in one wall, floor over floor: each span (from, how many wide)."""
    for k in floors:
        for a, w in spans:
            if (k, a) in skip: continue
            g = 'room' if H(k, a, seed, 3) < lit else 'sky'; p.win(a, 4 * k + (1 if full else 2), a + w - 1, 4 * k + 3, at, f, glass=g, frame=frame, ends='sky_c' if g == 'sky' and H(k, a, seed) > .5 else None)
def edge(p, x0, z0, x1, z1, y, n='coping', gaps=()):
    """What runs round a roof: a coping over the wall, or a rail on its outer side."""
    r = n not in ('coping', 'coping_dark')
    for x in range(x0, x1 + 1): (x, z0) in gaps or p.set(x, y, z0, n, 'south' if r else 'north'); (x, z1) in gaps or p.set(x, y, z1, n, 'north' if r else 'north')
    for z in range(z0 + 1, z1): (x0, z) in gaps or p.set(x0, y, z, n, 'east'); (x1, z) in gaps or p.set(x1, y, z, n, 'west' if r else 'east')
def zigzag(floors):
    """Steel stairs against a wall at z 0 (they stand z 1..2, x 0..5, their posts at z 3): a flight to a floor, a landing at each turn, rails on every open side."""
    p = Plan('neon_zigzag')
    for k in range(floors):
        y = 4 * k; out = k % 2 == 0; a, e = (1, 5) if out else (4, 0)
        for i in range(4): p.set(a + i if out else a - i, y + 1 + i, 1 if out else 2, 'grate_step', 'east' if out else 'west')
        for q in (1, 2): p.set(e, y + 4, q, 'grate')
        p.set(e, y + 5, 1, 'rail_steel', 'west' if out else 'east'); p.set(e, y + 5, 2, 'rail_steel_corner', 'north' if out else 'east')
    for x in (0, 5): p.box(x, 1, 3, x, 4 * floors + 1, 3, 'post_steel')
    p.set(5 if floors % 2 else 0, 4 * floors + 1, 1, None); return p

# ---- the ground, from the kerb of the main road to the back wall
X1, Z0, Z1 = 89, -6, 43
def ground(p):
    p.box(0, 0, Z0, X1, 0, -1, 'paving'); p.box(0, 0, 0, X1, 0, Z1, 'concrete')
    for x in range(X1 + 1): p.set(x, 0, -4, 'tactile'); (41 <= x <= 49) or p.set(x, 0, -6, 'kerb')
    # the street: paving either side, a gutter, asphalt between; then the square, brick in a border of paving
    p.box(39, 0, -3, 51, 0, 31, 'paving'); p.box(42, 0, -3, 48, 0, 13, 'asphalt'); p.box(34, 0, 14, 52, 0, 31, 'paving'); p.box(36, 0, 16, 50, 0, 30, 'paving_brick')
    for z in range(-3, 14): p.set(41, 0, z, 'drain_grate', 'east'); p.set(49, 0, z, 'drain_grate', 'east')
    for x, z in ((45, 6), (45, 23), (13, 20), (73, 8), (76, 22)): p.set(x, 0, z, 'manhole')
    # the alleys and lanes: asphalt with a gutter down the middle
    for a, b, c, e in ((12, 0, 15, 43), (28, 11, 38, 13), (16, 13, 27, 13), (17, 29, 33, 31), (71, 0, 74, 12), (53, 21, 89, 23), (60, 13, 89, 15), (53, 29, 89, 31), (60, 13, 61, 43), (72, 13, 74, 31), (56, 32, 59, 43)): p.box(a, 0, b, c, 0, e, 'asphalt')
    for z in range(0, 44): p.set(14, 0, z, 'drain_grate', 'east') if z != 20 else None
    for z in range(0, 13): p.set(72, 0, z, 'drain_grate', 'east')
    for x in range(53, 90): p.set(x, 0, 22, 'drain_grate') if x != 76 else None

def gate(p):
    """The crescent, fifteen across: x 38..52 at z -2. Its right half is the left one turned about."""
    Y = 6
    for i, r in kit_cells():
        p.set(38 + i, Y + r, -2, f'neon_gate_{i}_{r}'); i < 7 and p.set(52 - i, Y + r, -2, f'neon_gate_{i}_{r}', 'south')
    for x in (38, 52):
        p.set(x, 1, -2, 'neon_gate_foot'); y = 2
        while (x, y, -2) not in p.at: p.set(x, y, -2, 'neon_gate_post'); y += 1
    p.set(43, Y + 3, -2, 'neon_name_1'); p.set(46, Y + 3, -2, 'neon_name_0')
def kit_cells(): return sorted({tuple(map(int, n.split('_')[2:])) for n in kit.BLOCKS if n.startswith('neon_gate_') and n[10].isdigit() and '_m' not in n})

# ---- the west side
def kaguya():
    """The Kaguya Building, at the gate: eleven wide, eight floors, liver-red tile. The drugstore's open to both streets; its signs climb the corner, a floor on one wall, the next on the other."""
    a, c, b, d = 28, 0, 38, 10; p = shell('kaguya', a, c, b, d, 8, 'neon_brick', floor='floor_shop', band='concrete_dark'); T = 32
    face(p, 'north', c, ((29, 4),), range(1, 8), full=True, lit=.6, seed=3); face(p, 'east', b, ((2, 2), (6, 2)), range(1, 8), lit=.6, seed=5)
    for k, n in ((1, 'gyoza'), (2, 'eye'), (3, 'ballroom'), (4, 'boardcafe')): p.set(35, 4 * k + 1, c - 1, 'neon_' + n)
    for k in (5, 6, 7): p.set(35, 4 * k + 1, c - 1, 'unit'); p.set(36, 4 * k + 1, c - 1, 'unit') if k != 6 else None
    signs(p, b + 1, 0, 'east', ('snack', None, 'uranai', None, 'mahjong', None, 'pool')); signs(p, b, -1, 'north', (None, 'seitai', None, 'koshitsu', None, 'sauna', None)); signs(p, b + 1, 10, 'east', ('koshitsu', 'yaki', 'sauna', 'sake', '', 'manga', 'blank'))
    # the drugstore: glass to the ground on both sides of the corner, doors on each
    for x in range(29, 38): (x in (32, 33)) or [p.set(x, y, c, 'shop_glass' + ('_foot', '', '_top')[y - 1]) for y in (1, 2, 3)]
    for z in range(2, 10): (z in (5, 6)) or [p.set(b, y, z, 'shop_glass' + ('_foot', '', '_top')[y - 1], 'east') for y in (1, 2, 3)]
    for x, s in ((32, 'left'), (33, 'right')): p.set(x, 2, c, None); p.door(x, 1, c, 'autodoor', side=s); p.set(x, 3, c, 'shop_glass_top')
    for z, s in ((5, 'left'), (6, 'right')): p.set(b, 2, z, None); p.door(b, 1, z, 'autodoor', 'east', s); p.set(b, 3, z, 'shop_glass_top', 'east')
    p.set(33, 4, -1, 'neon_drug'); p.set(b + 1, 4, 5, 'neon_drug', 'east')
    p.box(a + 1, 4, c + 1, b - 1, 4, d - 1, 'concrete')
    for z in (3, 4, 5, 6): p.set(31, 1, z, 'counter', 'east')
    p.set(31, 2, 4, 'till', 'west'); [p.set(29, y, z, 'shelf', 'east') for y in (1, 2, 3) for z in range(2, 8)]
    for x, f in ((33, 'west'), (35, 'east')): [p.set(x, y, z, 'shelf', f) for y in (1, 2) for z in (3, 4)]; [p.set(x, 1, z, 'shelf', f) for z in (7,)]
    for x in range(32, 37): p.set(x, 1, 9, 'fridge'); p.set(x, 3, 9, 'neon_cove')
    p.set(30, 1, 9, 'neon_yukata'); p.set(37, 1, 1, 'plant_1'); p.set(31, 1, 1, 'crate_y')
    for x in (31, 34, 36): p.set(x, 3, 3, 'strip_light'); p.set(x, 3, 7, 'strip_light')
    # its back: a locked fire door off every landing (the stairs are joined on at the end)
    for k in range(1, 8): x = 33 if k % 2 else 28; tall(p, x, 4 * k + 1, d + 1, 'neon_firedoor', 'south')
    edge(p, a, c, b, d, T + 1, 'parapet', gaps={(28, 10), (38, 4), (38, 5), (38, 6), (36, 10), (38, 0)}); p.box(30, T + 1, 5, 31, T + 1, 6, 'girder'); p.box(30, T + 2, 5, 31, T + 2, 6, 'tank'); p.set(34, T + 1, 3, 'vent', 'south'); p.row(33, T + 1, 8, 'aircon aircon'); p.set(29, T + 1, 2, 'aerial')
    for z in (4, 6): p.set(b, T + 1, z, 'timber_steel'); p.set(b + 1, T + 1, z, 'bar_steel', 'x'); p.box(b + 1, 30, z, b + 1, T, z, 'line_rope', 'y') # (the window cleaner's cradle, hung out over the street from two arms)
    for z in (4, 5, 6): p.set(b + 1, 29, z, 'neon_cradle', 'east')
    p.check([4 * k for k in range(8)], [(31, 2, 5)], [((32, 1, 2), (32, 1, 6)), ((32, 1, 2), (30, 1, 4))]); return p

def suzume():
    """Suzume's building, behind it along the main road: four floors of cream tile. A standing bar with no front at all, only a curtain; on the roof, its beer garden."""
    a, c, b, d = 16, 0, 27, 12; p = shell('suzume', a, c, b, d, 4, 'tile_cream', roof='deck', floor='concrete_dark'); T = 16
    face(p, 'north', c, ((17, 2), (21, 2), (25, 2)), range(1, 4), frame='chrome', lit=.4, seed=9); face(p, 'west', a, ((2, 2), (8, 2)), range(1, 4), frame='chrome', lit=.35, seed=4)
    p.box(18, 1, c, 25, 3, c, None); p.box(a, 4, c, b, 4, c, 'wood_charred'); p.row(18, 3, c, ['timber_beam'] * 8)
    for x in (16, 17, 26, 27): p.box(x, 1, c, x, 3, c, 'wood_charred')
    for x in (19, 21, 22, 24): p.set(x, 3, -1, 'neon_noren')
    p.set(20, 4, -1, 'neon_tachi')
    for x in (17, 18, 23, 25, 26): p.set(x, 4, -1, 'lantern')
    # inside: crates to stand round, the grill in the open front, a bar right across, bottles behind it to the ceiling
    p.box(a + 1, 4, 1, b - 1, 4, d - 1, 'wood_charred'); p.box(a + 1, 1, 8, b - 1, 3, 8, 'wood_charred'); [p.box(x, 1, 1, x, 3, 7, 'plaster_cream') for x in (a, b)]; p.box(a + 1, 0, 1, b - 1, 0, 7, 'neon_checker')
    for x in range(18, 26): p.set(x, 1, 5, ('neon_bartop', 'neon_bartop_set', 'neon_bartop', 'neon_bartop_tap')[x % 4])
    for x in range(18, 26): p.set(x, 1, 7, 'counter'); p.set(x, 2, 7, 'neon_bottles'); p.set(x, 3, 7, 'neon_bottles')
    p.set(25, 1, 1, 'neon_grill'); p.set(26, 1, 1, 'neon_grill'); p.set(26, 3, 1, 'hood'); p.set(26, 1, 5, 'fridge_home', 'west'); p.set(17, 1, 7, 'neon_keg')
    for x, z in ((19, 2), (22, 2)): p.set(x, 1, z, 'neon_cratetable')
    for z in (2, 4): p.set(17, 2, z, 'neon_strips', 'east')
    p.set(26, 2, 4, 'neon_strips', 'west'); p.set(17, 1, 3, 'crate_stack', 'east'); p.set(17, 1, 4, 'crate_y', 'east')
    for x in (19, 22, 25): p.set(x, 3, 3, 'lantern'); p.set(x, 3, 6, 'pendant')
    # the beer garden: boards underfoot, tables under parasols, bulbs strung over, the rail left out at the corner where the cooler stands
    edge(p, a, c, b, d, T + 1, 'parapet', gaps={(16, 2), (16, 3), (27, 11), (27, 12), (26, 12), (25, 12), (24, 12)})
    for x, z in ((19, 3), (24, 3), (19, 9), (24, 8)): p.set(x, T + 1, z, 'neon_parasol'); [p.set(x + i, T + 1, z + j, 'court_chair', f) for i, j, f in ((-2, 0, 'east'), (2, 0, 'west'))]
    for x, z in ((17, 1), (26, 1), (17, 11)): p.box(x, T + 1, z, x, T + 3, z, 'timber_steel'); 
    for x in range(18, 26): p.set(x, T + 3, 1, 'neon_festoon', 'x')
    for z in range(2, 11): p.set(17, T + 3, z, 'neon_festoon', 'z')
    p.row(20, T + 1, 11, 'neon_bartop_tap neon_bartop_set neon_bartop'); p.set(20, T + 1, 12, None); p.set(23, T + 1, 11, 'neon_keg'); p.set(18, T + 1, 11, 'planter'); p.set(26, T + 1, 5, 'planter'); p.set(26, T + 1, 6, 'planter'); p.set(26, T + 1, 10, 'crate_stack')
    p.check([4 * k for k in range(4)]); return p

def mayu():
    """Capsule Hotel Mayu, the Cocoon: white, few windows and small. A desk and shoe lockers below; above, a room two floors high with forty capsules up one wall and a steel gallery along them."""
    a, c, b, d = 0, 0, 11, 13; p = shell('mayu', a, c, b, d, 5, 'plaster_white', floor='floor_shop', band='plaster_grey'); T = 20
    for k in (1, 2): p.win(6, 4 * k + 2, 7, 4 * k + 3, c, glass='view', frame='dark')
    face(p, 'north', c, ((2, 2), (6, 2)), (3, 4), lit=.5, seed=2); p.win(2, 14, 3, 15, b, 'east', frame='dark', glass='room') ; p.win(2, 18, 3, 19, b, 'east', frame='dark')
    # the lobby
    for x in (1, 2, 3, 8, 9, 10): [p.set(x, y, c, 'shop_glass' + ('_foot', '', '_top')[y - 1]) for y in (1, 2, 3)]
    p.box(5, 1, c, 6, 3, c, None)
    for x, s in ((5, 'left'), (6, 'right')): p.door(x, 1, c, 'autodoor', side=s); p.set(x, 3, c, 'shop_glass_top')
    p.box(4, 1, c, 4, 3, c, 'wood_amber'); p.box(7, 1, c, 7, 3, c, 'wood_amber'); p.set(5, 4, -1, 'neon_mayu')
    for z in range(3, 8): tall(p, 1, 1, z, 'neon_lockers', 'east')
    p.set(1, 1, 2, 'neon_slippers', 'east'); p.box(1, 0, 1, 10, 0, 2, 'concrete_dark')
    for z in (4, 5, 6): p.set(8, 1, z, 'counter', 'west')
    p.set(8, 2, 5, 'till', 'east'); p.set(10, 2, 5, 'neon_keys', 'west'); p.set(10, 1, 7, 'neon_yukata', 'west'); p.set(10, 1, 3, 'neon_yukata', 'west'); p.set(8, 1, 3, 'plant_2')
    p.set(9, 1, 1, 'plant_1'); p.row(3, 1, 9, 'neon_sofa neon_sofa'); p.set(2, 1, 9, 'bookcase', 'north'); p.box(1, 1, 10, 5, 3, 10, 'plaster_cream'); p.box(7, 1, 10, 10, 3, 10, 'plaster_cream'); tall(p, 8, 1, 9, 'neon_vend'); tall(p, 9, 1, 9, 'neon_vend_red')
    for x, z in ((3, 4), (6, 4), (9, 5), (3, 7), (6, 8)): p.set(x, 3, z, 'strip_light')
    p.set(6, 3, 11, 'downlight'); p.set(9, 3, 11, 'downlight')
    # stairs, behind the wall: in by the gap in it, up to the west
    p.box(1, 4, 1, b - 1, 4, d - 1, 'neon_carpet'); p.box(2, 4, 12, 6, 4, 12, None); p.stair(6, 1, 12, 'west', 4, 'wood_amber', under='wood_amber'); p.box(3, 4, 12, 3, 4, 12, 'wood_amber_stairs', 'west', 'bottom'); p.set(2, 4, 12, 'neon_carpet')
    for x in (4, 5, 6): p.set(x, 5, 11, 'rail_steel', 'north')
    p.set(7, 5, 12, 'rail_steel', 'east')
    # the capsules: ten along, two and two; the gallery in front of the upper ones, a flight up to it at the north end
    for z in range(2, 11):
        for y in (5, 6, 9, 10):
            shut = H(y, z, 4) > .62; n = 'neon_pod_shut' if shut else 'neon_pod' if y in (5, 9) else 'neon_pod_up'; p.set(2, y, z, n, 'east')
        p.set(2, 7, z, 'panel_cream'); p.set(2, 8, z, 'panel_cream'); p.set(2, 11, z, 'panel_cream'); p.set(1, 7, z, 'panel_cream'); p.set(1, 8, z, 'panel_cream'); p.set(1, 11, z, 'panel_cream')
        p.set(3, 7, z, 'neon_cove', 'east'); p.set(3, 11, z, 'neon_cove', 'east')
        for x in (3, 4): p.set(x, 8, z, 'grate')
        z % 3 == 0 and [p.set(3, y, z, 'neon_podladder', 'east') for y in (5, 6, 9, 10)]
        z > 2 and p.set(4, 9, z, 'rail_steel', 'west')
    p.box(1, 5, 1, 2, 11, 1, 'panel_cream'); p.box(1, 5, 11, 2, 11, 11, 'panel_cream')
    for x in (3, 4): p.set(x, 8, 1, 'grate'); p.set(x, 8, 11, 'grate'); p.set(x, 9, 11, 'rail_steel', 'north')
    p.set(4, 9, 11, 'rail_steel_corner', 'north'); p.set(4, 9, 2, 'rail_steel', 'west')
    for i in range(4): p.set(8 - i, 5 + i, 1, 'grate_step', 'west')
    # the rest of that room: lockers, basins, a machine, a long bench, and the window that's never shut
    for z in range(3, 7): tall(p, 10, 5, z, 'neon_lockers', 'west')
    for z in (8, 9): p.set(10, 5, z, 'basin', 'west')
    p.set(8, 5, 12, 'neon_yukata'); p.set(9, 5, 12, 'neon_yukata'); tall(p, 10, 5, 12, 'neon_vend')
    for z in (5, 6, 7): p.set(7, 5, z, 'bench_round', 'east')
    p.set(9, 5, 1, 'plant_2'); p.box(b, 9, 7, b, 10, 8, None); [p.set(x, 8, z, 'grate') for z in (7, 8) for x in (b - 2, b - 1)]; p.set(b + 1, 8, 7, 'grate'); p.set(b + 1, 8, 8, 'grate')
    for z in (3, 7, 11): p.set(8, 11, z, 'strip_light'); p.set(6, 11, z, 'strip_light')
    p.box(1, 12, 1, b - 1, 12, d - 1, 'neon_dark')
    edge(p, a, c, b, d, T + 1); p.set(3, T + 1, 9, 'tank'); p.row(7, T + 1, 4, 'aircon aircon aircon'); p.set(9, T + 1, 10, 'vent', 'west'); p.set(2, T + 1, 3, 'aerial')
    p.check([0, 4, 8, 12, 16], (), [((5, 1, 3), q) for q in ((9, 1, 5), (6, 1, 11), (6, 5, 6), (3, 9, 6))]); return p

def ginga():
    """The Ginga game centre, on the square: its front is glass three floors high, and behind it stands a crane game two floors high and seven across. A mezzanine of racing seats looks into it;
    over that, the office. In the row of photo booths the last one's being mended, or so it says: it has no back, and the room behind is where the machines are put right."""
    a, c, b, d = 17, 14, 33, 28; p = shell('ginga', a, c, b, d, 3, 'neon_black', floor='neon_carpet', roof='concrete'); T = 12
    for z in range(15, 28): [p.set(b, y, z, 'neon_black' if y in (4, 8) else 'shop_glass' + ('_foot' if y % 4 == 1 else '_top' if y % 4 == 3 else ''), 'east') for y in range(1, 12)]
    for z in (15, 21, 27): p.box(b, 1, z, b, 11, z, 'neon_black')
    for z, s in ((23, 'left'), (24, 'right')): p.set(b, 2, z, None); p.door(b, 1, z, 'autodoor', 'east', s); p.set(b, 3, z, 'shop_glass_top', 'east')
    p.set(b + 1, 4, 24, 'neon_game', 'east'); p.set(b + 1, 4, 18, 'neon_game', 'east'); sign(p, b + 1, 5, 28, 'manga', 'east'); p.set(b + 1, 8, 28, 'neon_f3', 'east')
    # the mezzanine: x 18..22, a tongue of it at the head of the stairs; the office over it, its windows lit on the hall
    p.box(a + 1, 4, c + 1, 22, 4, d - 1, 'neon_carpet'); p.box(23, 4, 15, 23, 4, 16, 'neon_carpet'); p.box(a + 1, 8, c + 1, 22, 8, d - 1, 'neon_dark'); p.box(23, 8, c + 1, 23, 11, d - 1, 'neon_dark')
    for z in (17, 21, 25): p.win(z, 9 + 1, z + 1, 11, 23, 'east', glass='room', frame='dark')
    for i in range(4): p.set(23, 1 + i, 20 - i, 'grate_step', 'north'); [p.set(23, k, 20 - i, 'neon_dark') for k in range(1, 1 + i)]
    for z in list(range(17, 28)): z in (18,) or p.set(22, 5, z, 'rail_glass', 'west')
    p.set(23, 5, 15, 'rail_glass', 'west')
    # the great crane: seven by seven at the glass, glass round it to the height of a floor, the gantry over it, the claw on a chain from the roof; soft toys over a mat
    x0, z0, x1, z1 = 25, 15, 31, 21
    for x, z in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)): p.box(x, 1, z, x, 7, z, 'neon_claw_post')
    for y in range(1, 5):
        for i in range(1, 6): t = 'shop_glass' + ('_foot' if y == 1 else '_top' if y == 4 else ''); p.set(x0 + i, y, z0, t); p.set(x0 + i, y, z1, t, 'south'); p.set(x0, y, z0 + i, t, 'west'); p.set(x1, y, z0 + i, t, 'east')
    for i in range(1, 6): p.set(x0 + i, 7, z0, 'bar_steel', 'x'); p.set(x0 + i, 7, z1, 'bar_steel', 'x'); p.set(x0, 7, z0 + i, 'bar_steel', 'z'); p.set(x1, 7, z0 + i, 'bar_steel', 'z')
    p.set(28, 5, z1, 'neon_claw_name', 'south'); p.set(x1, 5, 18, 'neon_claw_name', 'east')
    p.box(26, 0, 16, 30, 0, 20, 'neon_dark'); p.box(26, 1, 16, 30, 1, 20, 'play_mat')
    for x in range(26, 31):
        for z in range(16, 21): (x, z) in ((26, 20), (27, 20)) or p.set(x, 2, z, 'neon_plush', ('north', 'east', 'south', 'west')[int(4 * H(x, z))])
    tall(p, 30, 2, 16, 'neon_plush_big', 'south'); tall(p, 26, 2, 16, 'neon_plush_big', 'south')
    p.set(28, 11, 18, 'neon_claw_trolley'); p.box(28, 6, 18, 28, 10, 18, 'line_chain', 'y'); p.set(28, 5, 18, 'neon_claw')
    # (its chute: a hatch at the foot of the front, over a tray)
    for y in (2, 3): p.set(26, y, z1, None)
    p.set(26, 1, z1, 'neon_dark'); p.set(26, 3, z1, 'neon_curtain', 'south'); p.set(26, 1, z1 + 1, 'play_mat')
    # under the mezzanine: two rows of cabinets, face to face across the players
    for z in range(15, 21): z != 18 and (tall(p, 18, 1, z, 'neon_cab_' + 'abc'[z % 3], 'east'), p.set(19, 1, z, 'neon_seat', 'west'))
    for z in range(15, 21): z != 18 and (tall(p, 22, 1, z, 'neon_cab_' + 'cab'[z % 3], 'west'), p.set(21, 1, z, 'neon_seat', 'east'))
    p.box(18, 1, 18, 18, 1, 18, 'plant_2'); p.set(22, 1, 18, 'neon_change', 'west'); p.set(22, 2, 18, 'neon_change_up', 'west')
    # along the back of the hall: change, dancing, drums, cranes. The photo booths, and the one that's a way through
    p.box(18, 1, 22, 21, 3, 22, 'neon_dark'); p.box(21, 1, 23, 21, 3, 27, 'neon_dark')
    for z in (23, 24, 25): tall(p, 22, 1, z, 'neon_booth', 'east')
    p.box(21, 1, 26, 21, 2, 26, None); p.set(22, 2, 26, 'neon_curtain', 'east'); p.set(22, 3, 26, 'neon_dark'); p.set(23, 3, 26, 'neon_note_fix', 'east'); tall(p, 22, 1, 27, 'neon_booth', 'east')
    tall(p, 25, 1, 27, 'neon_change'); [(tall(p, x, 1, 27, 'neon_dance'), p.set(x, 1, 26, 'neon_dance_pad')) for x in (27, 28)]; tall(p, 30, 1, 27, 'neon_drumgame'); tall(p, 31, 1, 27, 'neon_drumgame')
    # the menders' room: a bench, tools, a machine with its back off, an old one still lit that isn't in the hall; its own way out to the alley
    p.set(18, 1, 24, 'workbench', 'east'); p.set(18, 2, 24, 'tool_wall', 'east'); p.set(18, 1, 23, 'parts', 'east'); p.set(18, 2, 23, 'parts', 'east'); tall(p, 20, 1, 27, 'neon_cab_b'); p.set(20, 1, 26, 'neon_seat', 'south'); p.set(18, 1, 27, 'crate_stack'); tall(p, 20, 1, 23, 'neon_plush_big', 'south'); p.set(19, 1, 27, 'neon_balls')
    p.set(19, 3, 25, 'strip_light'); p.set(17, 2, 25, None); p.door(17, 1, 25, 'steeldoor', 'west'); p.set(16, 3, 25, 'neon_note_staff', 'west'); p.set(18, 2, 26, 'posters', 'east')
    # upstairs: racing seats along the wall, more cabinets, a bench by the machines
    for z in range(18, 25): z % 2 == 0 and (tall(p, 18, 5, z, 'neon_racer', 'east'), p.set(19, 5, z, 'neon_racer_seat', 'west'))
    p.set(18, 5, 21, 'plant_1')
    tall(p, 18, 5, 26, 'neon_vend', 'east'); tall(p, 18, 5, 27, 'neon_vend_red', 'east'); p.set(20, 5, 27, 'bench_round'); p.set(21, 5, 27, 'bench_round'); [tall(p, x, 5, 15, 'neon_crane_' + 'ab'[x % 2] + '_view', 'south') for x in (19, 20, 21)]; tall(p, 18, 5, 15, 'neon_change', 'south')
    # light: tubes under each floor, bowls hung in the hall
    for z in (16, 20): p.set(20, 3, z, 'strip_light')
    for z in (17, 21, 25): p.set(20, 7, z, 'strip_light')
    for x, z in ((26, 24), (30, 24), (25, 26), (24, 18)): p.set(x, 6, z, 'pendant'); p.box(x, 7, z, x, 11, z, 'cord')
    # the roof: a skylight over the hall with one pane left off, right over the crane; the soda board on its frame at the front
    p.box(25, T, 16, 31, T, 26, 'clear'); [p.box(x, T, 16, x, T, 26, 'neon_dark') for x in (28,)]; p.box(25, T, 21, 31, T, 21, 'neon_dark'); p.box(29, T, 19, 30, T, 20, None)
    edge(p, a, c, b, d, T + 1, 'coping_dark')
    for z in (18, 19, 20, 21, 22, 23): [p.set(32, y, z, 'neon_scaffold', 'east') for y in (T + 1, T + 2)]
    for i, z in ((1, 19), (0, 22)): p.set(33, T + 3, z, f'neon_ramune_{i}', 'east')
    for z in (18, 19, 22, 23): p.box(32, T + 3, z, 32, T + 4, z, 'neon_scaffold', 'east')
    p.set(20, T + 1, 17, 'unit', 'south'); p.set(21, T + 1, 17, 'unit', 'south'); p.set(20, T + 1, 24, 'duct'); p.set(20, T + 2, 24, 'vent', 'south')
    p.check((0, 4, 8), (), [((29, 1, 24), q) for q in ((20, 1, 17), (20, 5, 20), (26, 1, 24), (19, 1, 25))]); return p

# ---- the east side
def kodama():
    """Karaoke Kodama, the other side of the gate: ochre tile, seven floors, its own sign on every one. A lobby; over it three rooms behind glass, so the street can see who's singing."""
    a, c, b, d = 52, 0, 62, 12; p = shell('kodama', a, c, b, d, 7, 'neon_ochre', floor='neon_checker', band='neon_brick'); T = 28
    face(p, 'north', c, ((53, 2), (60, 2)), range(2, 7), lit=.75, seed=11); face(p, 'north', c, ((56, 2),), (3, 5), lit=.75, seed=13); [p.set(57, 4 * k + 1, -1, 'neon_' + n) for k, n in ((2, 'drink'), (4, 'party'), (6, 'late'))]; p.win(60, 6, 61, 7, c, frame='dark', glass='room'); face(p, 'west', a, ((3, 2), (9, 2)), range(2, 7), lit=.7, seed=12)
    for k in range(1, 7): [p.set(a - 1, 4 * k + 1 + i, 1, f'neon_kara_{i}', 'west') for i in range(4)]
    p.set(a - 1, T + 1, 1, None)
    # the lobby: desk, what's to be sung this month, a bench, drinks; the stairs up the east wall
    for x in range(54, 58): [p.set(x, y, c, 'shop_glass' + ('_foot', '', '_top')[y - 1]) for y in (1, 2, 3)]
    for z, s in ((6, 'left'), (7, 'right')): p.box(a, 1, z, a, 3, z, None); p.door(a, 1, z, 'autodoor', 'west', s); p.set(a, 3, z, 'shop_glass_top', 'west')
    p.set(a - 1, 4, 7, 'neon_kodama', 'west') ; p.set(58, 4, -1, 'neon_kodama')
    p.box(a + 1, 4, c + 1, b - 1, 4, d - 1, 'neon_carpet')
    for x in (55, 56, 57): p.set(x, 1, 9, ('counter'))
    p.set(56, 2, 9, 'till', 'south'); p.set(56, 2, 11, 'posters'); p.set(54, 1, 11, 'fridge'); p.set(58, 1, 11, 'neon_bottles'); p.set(59, 1, 11, 'plant_2')
    p.row(54, 1, 1, 'neon_sofa neon_sofa neon_sofa', 'south'); p.set(57, 1, 1, 'plant_1'); p.set(55, 1, 3, 'neon_ktable'); tall(p, 53, 1, 10, 'neon_vend', 'east'); p.set(53, 1, 2, 'neon_umbrellas'); p.set(53, 2, 9, 'neon_tube_note', 'east')
    for x, z in ((55, 6), (59, 6), (56, 2), (56, 10), (60, 10)): p.set(x, 3, z, 'pendant')
    for i in range(4): p.set(61, 1 + i, 3 + i, 'grate_step', 'south'); [p.set(61, k, 3 + i, 'neon_brick') for k in range(1, 1 + i)]
    p.box(61, 4, 3, 61, 4, 5, None); p.set(61, 4, 6, 'grate_step', 'south')
    for z in (3, 4, 5, 6): p.set(60, 5, z, 'rail_steel', 'west')
    p.set(61, 5, 2, 'rail_steel', 'north')
    # the rooms: each its table, bench, screen; the glass at the end is four wide and full height
    p.box(59, 5, 1, 59, 7, d - 1, 'neon_wine'); [p.box(53, 5, z, 58, 7, z, 'neon_wine') for z in (4, 8)]; p.box(a + 1, 8, c + 1, b - 1, 8, d - 1, 'neon_dark')
    for i, z in enumerate((1, 5, 9)):
        p.win(z, 5, z + 1, 7, a, 'west', glass='view', frame='dark')
        p.set(59, 6, z, None); p.door(59, 5, z, 'homedoor', 'east'); p.set(59, 7, z, 'neon_wine')
        for x in (53, 54, 55, 56): p.set(x, 5, z + 2, 'neon_sofa')
        p.set(54, 5, z + 1, 'neon_ktable'); p.set(55, 5, z + 1, 'neon_ktable', 'south')
        p.set(58, 6, z + 1, 'neon_kscreen', 'west'); p.set(55, 7, z + 1, 'neon_mirrorball'); p.set(54, 7, z, 'neon_cove', 'south'); p.set(56, 7, z, 'neon_cove', 'south'); p.set(57, 7, z, 'neon_cove', 'south')
    for z in (2, 6, 10): p.set(60, 7, z, 'pendant')
    p.set(61, 5, 10, 'fridge', 'west'); p.set(61, 5, 11, 'counter', 'west'); p.set(60, 5, 11, 'plant_1')
    edge(p, a, c, b, d, T + 1, gaps={(62, 5), (62, 6)}); p.box(54, T + 1, 9, 55, T + 1, 10, 'girder'); p.box(54, T + 2, 9, 55, T + 2, 10, 'tank'); p.row(57, T + 1, 9, 'unit unit'); p.set(60, T + 1, 9, 'vent', 'north'); p.set(53, T + 1, 11, 'aerial')
    p.check([4 * k for k in range(7)], [(56, 2, 5)], [((55, 1, 6), q) for q in ((56, 1, 10), (60, 5, 6), (57, 5, 1), (57, 5, 5), (57, 5, 9))]); return p

def pencil():
    """The Third Ishizue Building: black tile, eight wide, eight floors, two lifts. One's been stuck between floors since spring; its doors are jammed open, and the shaft goes all the way up."""
    a, c, b, d = 63, 0, 70, 12; p = shell('pencil', a, c, b, d, 8, 'neon_black', floor='floor_shop', band='concrete_dark'); T = 32
    face(p, 'north', c, ((65, 4),), range(1, 8), full=True, lit=.55, seed=21); face(p, 'east', b, ((2, 2),), range(1, 8), lit=.4, seed=22)
    signs(p, a, -1, 'north', ('bar', 'seitai', 'uranai', 'pool', 'mahjong', 'koshitsu', 'snack'))
    p.box(65, 1, c, 68, 3, c, None)
    for x, s in ((66, 'left'), (67, 'right')): p.door(x, 1, c, 'autodoor', side=s); p.set(x, 3, c, 'shop_glass_top')
    for x in (65, 68): [p.set(x, y, c, 'shop_glass' + ('_foot', '', '_top')[y - 1]) for y in (1, 2, 3)]
    p.box(a + 1, 4, 1, b - 1, 4, 6, 'concrete'); p.box(a + 1, 1, 7, b - 1, T, 7, 'tile_slate'); tall(p, 64, 1, 4, 'neon_tenants', 'east'); p.set(69, 2, 3, 'mailboxes', 'west'); p.set(69, 2, 4, 'mailboxes', 'west'); p.set(64, 1, 1, 'neon_umbrellas'); p.set(69, 1, 1, 'plant_1'); p.set(64, 1, 6, 'bin', 'east')
    p.set(65, 1, 6, 'liftdoor'); p.box(67, 1, 7, 68, 2, 7, None); p.set(66, 2, 6, 'neon_note_broken'); p.set(69, 1, 6, 'cone'); p.set(65, 1, 5, 'cone')
    for z in (2, 5): p.set(66, 3, z, 'strip_light'); p.set(68, 3, z, 'strip_light')
    # the shaft, x 66..69, z 8..11: one car stuck at the fourth floor, its cable taut over it; the other's cable hangs free beside it. Rails to run up, a lamp every other floor
    p.box(65, 1, 8, 65, T, 11, 'concrete'); p.box(66, 0, 8, 69, 0, 11, 'concrete_dark')
    p.box(66, 13, 9, 67, 15, 11, 'metal_grey'); p.set(66, 14, 8, 'liftdoor'); p.set(67, 14, 8, 'liftdoor')
    p.box(66, T, 8, 69, T, 11, None)
    for x in (65, 70): p.set(x, T + 1, 10, 'girder'); p.set(x, T + 2, 10, 'girder')
    p.box(66, T + 2, 10, 69, T + 2, 10, 'girder'); p.box(69, 2, 10, 69, T + 1, 10, 'line_cable', 'y'); p.box(66, 16, 10, 66, T + 1, 10, 'line_cable', 'y')
    for k in range(4): p.set(66 if k > 1 else 67, 5 + 8 * k, 8, 'walllamp', 'south')
    for y in (9, 20, 28): p.set(69, y, 8, 'ledge', 'west')
    p.set(68, 3, 11, 'walllamp'); p.set(68, 1, 11, 'oil_stain'); p.set(66, 1, 11, 'trash')
    edge(p, a, c, b, d, T + 1, gaps={(63, 5), (63, 6), (63, 7), (65, 10), (70, 10)}); p.row(65, T + 1, 3, 'unit unit unit'); p.set(64, T + 1, 9, 'aerial')
    p.check([4 * k for k in range(8)], (), [((67, 1, 2), (68, 1, 9))]); return p

def hohoemi():
    """The corner by the alley: four floors of brown tile round a coffee house that opens at noon. Shutters down, chairs up; the roof's somebody's vegetable garden."""
    a, c, b, d = 75, 0, 89, 12; p = shell('hohoemi', a, c, b, d, 4, 'tile_brown', band='concrete'); T = 16
    face(p, 'north', c, ((76, 2), (79, 2), (84, 2), (87, 2)), range(1, 4), frame='brown', lit=.45, seed=31); face(p, 'west', a, ((3, 2), (8, 2)), range(1, 4), frame='brown', lit=.4, seed=33)
    p.win(76, 2, 77, 3, c, frame='brown', glass='sky'); p.win(79, 2, 80, 3, c, frame='brown', glass='sky'); p.set(82, 3, c, 'wood_amber'); tall(p, 82, 1, -1, 'neon_bardoor_b'); p.set(82, 3, -1, 'neon_note_junbi'); p.set(78, 4, -1, 'neon_kissa')
    p.box(84, 1, c, 88, 3, c, 'shutter_green')
    for x in (76, 77, 79, 80): p.set(x, 1, -1, 'planter')
    tall(p, 84, 1, -1, 'neon_vend'); tall(p, 85, 1, -1, 'neon_vend_red'); p.set(87, 1, -1, 'bike', 'east')
    signs(p, 82, -1, 'north', ('manga', 'yaki', 'blank'))
    edge(p, a, c, b, d, T + 1, gaps={(75, 9)})
    for z in (3, 5, 8, 10): [p.set(x, T + 1, z, 'planter') for x in (79, 80, 81, 82, 84, 85, 86, 87)]
    p.set(77, T + 1, 3, 'tank'); p.set(77, T + 1, 6, 'crate_stack'); p.set(77, T + 1, 10, 'chair', 'east')
    p.box(a - 1, 1, 9, a - 1, T + 1, 9, 'neon_ladder', 'y')
    p.check([4 * k for k in range(4)]); return p

def tsukito():
    """The Moon Hare, a bar on the street just past the karaoke: five stools, a window like a porthole's worth of light, four floors of other people's names over it."""
    a, c, b, d = 53, 13, 59, 20; p = shell('tsukito', a, c, b, d, 5, 'tile_teal', floor='deck', band='concrete_dark'); T = 20
    face(p, 'west', a, ((15, 2), (18, 2)), range(1, 5), lit=.65, seed=41)
    signs(p, a - 1, 13, 'west', ('bar', 'snack', 'manga', 'blank'))
    p.box(a, 1, 15, a, 2, 15, None); p.door(a, 1, 15, 'homedoor', 'west'); p.win(18, 2, 19, 3, a, 'west', glass='view', frame='dark'); p.set(a - 1, 1, 18, 'neon_keg', 'west'); p.set(a - 1, 1, 14, 'neon_stand_open', 'west'); p.set(a - 1, 3, 16, 'neon_mini_yoru', 'west'); p.set(a - 1, 2, 17, 'neon_tube_glass', 'west')
    p.box(a + 1, 4, c + 1, b - 1, 4, d - 1, 'neon_dark'); [p.box(a + 1, 1, z, b - 1, 3, z, 'neon_wine') for z in (c, d)]; p.box(b, 1, c + 1, b, 3, d - 1, 'neon_wine')
    for z in range(15, 19): p.set(56, 1, z, 'neon_bartop_set' if z % 2 else 'neon_bartop', 'west'); p.set(55, 1, z, 'neon_stool', 'east')
    for z in range(15, 20): p.set(58, 1, z, 'counter', 'west'); [p.set(58, y, z, 'neon_bottles', 'west') for y in (2, 3)]
    p.set(56, 1, 19, 'neon_bartop_tap', 'west'); p.set(55, 3, 16, 'neon_glasslamp'); p.set(55, 3, 18, 'neon_glasslamp'); p.set(57, 3, 15, 'downlight'); p.set(57, 3, 18, 'downlight'); p.set(54, 2, 19, 'posters', 'north'); p.set(54, 1, 19, 'plant_2')
    edge(p, a, c, b, d, T + 1, gaps={(59, 16), (59, 17), (56, 20)}); p.row(55, T + 1, 15, 'unit unit'); p.set(57, T + 1, 18, 'vent')
    p.check([4 * k for k in range(5)], [(54, 2, 17)], [((54, 1, 16), (57, 1, 16))]); return p

def ishida():
    """Six floors, seven by five: the thinnest building on the square, all of it shut since the owner died. White tile gone grey, a ladder up its back."""
    a, c, b, d = 53, 24, 59, 28; p = shell('ishida', a, c, b, d, 6, 'tile_white', band='plaster_grey'); T = 24
    face(p, 'west', a, ((25, 2),), range(1, 6), frame='chrome', lit=.35, seed=51); signs(p, a - 1, 28, 'west', ('sake', 'mahjong', '', 'yaki', 'blank'))
    p.box(a, 1, 25, a, 3, 27, 'shutter'); p.set(a - 1, 4, 26, 'store_blank', 'west'); p.set(a - 1, 2, 27, 'posters', 'west'); p.box(57, 1, d + 1, 57, T + 1, d + 1, 'neon_ladder', 'y')
    for i, (x, y) in enumerate(((54, 6), (57, 9), (54, 12), (57, 15))): p.set(x, y, c - 1, 'unit')
    edge(p, a, c, b, d, T + 1, gaps={(57, 28)}); p.set(55, T + 1, 26, 'tank'); p.set(57, T + 1, 25, 'aerial'); p.check([4 * k for k in range(6)]); return p

HOUSES = ( # Firefly Lane: x, z of the near corner, which way it faces, how high its walls, what of, its roof, its door, its name; open: it's gone into
    (62, 16, 'south', 6, 'wood_charred', 'metal_rust', 'a', 'ichi', 0), (67, 16, 'south', 7, 'plaster_cream', 'metal_blue', 'b', 'neko', 1), (75, 16, 'south', 7, 'siding', 'metal_grey', 'a', 'nami', 0), (80, 16, 'south', 6, 'wood_amber', 'metal_rust', 'b', 'ao', 0), (85, 16, 'south', 8, 'tile_brown', 'metal_grey', 'a', 'yoru', 0),
    (62, 24, 'north', 7, 'tile_cream', 'metal_grey', 'b', 'nami', 0), (67, 24, 'north', 6, 'metal_rust', 'metal_rust', 'a', 'yoru', 0), (75, 24, 'north', 6, 'wood_charred', 'metal_red', 'b', 'juu', 1), (80, 24, 'north', 8, 'plaster_grey', 'metal_grey', 'a', 'ichi', 0), (85, 24, 'north', 6, 'neon_ochre', 'metal_rust', 'b', 'neko', 0))
def house(p, x, z, f, h, wall, roof, leaf, name, live):
    """A bar five wide and five deep, with a room over it. Its front has a door, a window, a name; its back a unit, a drain, whatever wouldn't fit inside."""
    x1, z1 = x + 4, z + 4; fr, bk = (z1, z) if f == 'south' else (z, z1); o = 1 if f == 'south' else -1; back = 'north' if f == 'south' else 'south'
    p.box(x, 0, z, x1, 0, z1, 'deck'); p.walls(x, 1, z, x1, h, z1, wall); p.box(x + 1, 4, z + 1, x1 - 1, 4, z1 - 1, 'wood_charred'); p.box(x, h + 1, z, x1, h + 1, z1, roof + '_slab', half='bottom')
    q = Plan('neon_house'); q.win(x + 1, h - 1, x + 2, h, fr, f, glass='room' if H(x, z) > .4 else 'sky', frame='brown'); p.at.update(q.at)
    for i in range(5): p.set(x + i, 4, fr + o, roof + '_slab', half='top') # (a lip of tin over the door)
    if live:
        p.box(x + 1, 1, fr, x + 1, 2, fr, None); p.door(x + 1, 1, fr, 'slide_wood', f); q = Plan('neon_house'); q.win(x + 3, 2, x + 4, 3, fr, f, glass='view', frame='brown'); p.at.update({c: v for c, v in q.at.items() if c[0] < x1})
        for i in (1, 2, 3): p.set(x + i, 1, z + 2, 'neon_bartop' if i == 2 else 'neon_bartop_set', f)
        for i in (1, 2, 3): p.set(x + i, 1, z + 2 + o, 'neon_stool', back) if i > 1 else None; p.set(x + i, 2, bk, 'neon_bottles', f); p.set(x + i, 3, bk, 'neon_bottles', f)
        p.set(x + 2, 3, z + 2, 'neon_glasslamp'); p.set(x + 1, 3, bk + o, 'downlight'); p.set(x + 4, 2, z + 2, wall); p.set(x + 1, 1, z + 2, None)
    else: tall(p, x + 1, 1, fr + o, 'neon_bardoor_' + leaf, f); p.set(x + 3, 2, fr, 'lattice', f); p.set(x + 1, 3, fr + o, ('neon_note_junbi', 'neon_note_member', 'neon_note_kashikiri')[int(3 * H(x, z, 7))], f)
    p.set(x, 3, fr + o, 'neon_mini_' + name, f); p.set(x + 4, 1, fr + o, ('plant_1', 'crate_stack', 'neon_umbrellas', 'plant_2', 'neon_keg')[int(5 * H(x, z, 8))], f)
    p.set(x + 1, 2, bk - o, 'unit', back); p.set(x + 3, 1, bk - o, ('neon_gas', 'meters', 'crate_stack')[int(3 * H(x, z, 2))], back); [p.set(x + 4, y, bk - o, 'drain', back) for y in range(1, h + 1)]
def lane():
    """Firefly Lane and the one behind it: ten bars in two rows, back to back with nothing; tin roofs a jump apart, planks and poles between them."""
    p = Plan('neon_lane')
    for h in HOUSES: house(p, *h)
    # across the gaps: a plank from roof to roof, a pole with washing on it, the poles that hold up the lane's name and its lanterns
    for x in (60, 61): p.box(x, 0, 21, x, 0, 23, 'asphalt')
    p.box(60, 1, 21, 60, 5, 21, 'timber'); p.box(60, 1, 23, 60, 5, 23, 'timber'); p.box(60, 6, 21, 60, 6, 23, 'timber_beam', 'east'); p.set(60, 5, 22, 'neon_hotaru', 'west')
    p.check((0, 4)); return p

def daruma():
    """At the lane's end, the old public bar: two floors of black boards under grey tile, shojis lit, taken for a wedding tonight."""
    a, c, b, d = 62, 32, 71, 40; p = Plan('neon_daruma'); p.box(a, 0, c, b, 0, d, 'deck'); p.walls(a, 1, c, b, 8, d, 'wood_charred')
    for y in range(1, 9):
        for x in (62, 65, 68, 71): p.set(x, y, c, 'timber_wall')
    for x in (63, 64, 69, 70): p.set(x, 2, c, 'lattice'); p.set(x, 3, c, 'lattice')
    p.box(66, 1, c, 67, 3, c, 'wood_charred'); tall(p, 66, 1, c - 1, 'neon_bardoor_b'); tall(p, 67, 1, c - 1, 'neon_bardoor_b'); p.set(66, 3, c - 1, 'neon_note_kashikiri'); p.set(67, 3, c - 1, 'neon_noren')
    for x in (63, 66, 69): p.win(x, 6, x + 1, 7, c, frame='brown', glass='room')
    for x in range(62, 72): p.set(x, 5, c - 1, 'roof_eave_grey')
    for x in (62, 64, 69, 71): p.set(x, 4, c - 1, 'lantern')
    p.gable(a, b, c, d, 9, 'grey', over=1, wall='wood_charred', side=0); tall(p, 62, 1, c - 1, 'neon_tanuki'); tall(p, 70, 1, c - 1, 'neon_komodaru'); tall(p, 71, 1, c - 1, 'neon_komodaru'); p.set(64, 1, c - 1, 'menu_board')
    p.check((0, 4), ()); return p

def firetower():
    """The fire-watch tower from when all this was wood: four legs, a ladder, a floor with a bell; it still stands because nobody's sure whose it is."""
    p = Plan('neon_firetower'); T = 16
    for x in (59, 61):
        for z in (33, 35): p.box(x, 1, z, x, T + 3, z, 'timber_steel'); p.set(x, 0, z, 'concrete')
    for y in (5, 10): [p.set(60, y, z, 'bar_steel', 'x') for z in (33, 35)]; [p.set(x, y, 34, 'bar_steel', 'z') for x in (59, 61)]
    p.box(59, T, 33, 61, T, 35, 'grate'); p.box(60, 1, 35, 60, T, 35, 'neon_ladder', 'y'); p.set(60, 0, 35, 'concrete')
    [p.set(x, T + 4, z, 'metal_red_slab', half='bottom') for x in (59, 60, 61) for z in (33, 34, 35)]; p.set(60, T + 3, 34, 'neon_bell')
    return p

def miyako():
    """Miyako Hall, across the end of the square: pachinko below, four rows of machines back to back with the balls going round over them on conveyors; on the roof, the batting cage."""
    a, c, b, d = 33, 32, 55, 43; p = shell('miyako', a, c, b, d, 3, 'panel_cream', floor='neon_carpet', band='neon_wine'); T = 12
    # the front: red to the height of the hall, six doors, its name over them in bulbs; above, a wall of lit glass and the screen
    p.box(a, 1, c, b, 5, c, 'metal_red'); p.box(a, 6, c, b, 6, c, 'neon_wine'); p.box(a, 7, c, b, T - 1, c, 'panel_cream')
    p.box(41, 1, c, 48, 3, c, None)
    for x in range(41, 49):
        if 42 < x < 47: p.door(x, 1, c, 'autodoor', side='left' if x < 45 else 'right'); p.set(x, 3, c, 'shop_glass_top')
        else: [p.set(x, y, c, 'shop_glass' + ('_foot', '', '_top')[y - 1]) for y in (1, 2, 3)]
    p.box(40, 4, c - 2, 49, 4, c - 1, 'neon_wine'); p.set(43, 5, c - 1, 'neon_pachi'); p.set(46, 5, c - 1, 'neon_pachi'); [p.set(x, 3, c - 2, 'neon_cove', 'south') for x in range(40, 50)]; [p.set(x, 5, c - 1, 'neon_cove', 'north') for x in list(range(33, 41)) + list(range(49, 56))]; p.set(b, 2, 34, None); p.door(b, 1, 34, 'steeldoor', 'east')
    for i, x in ((1, 43), (0, 46)): p.set(x, 8, c - 1, f'neon_vision_{i}')
    for x in (34, 37, 50, 53): p.win(x, 9, x + 1, 11, c, frame='dark', glass='room' if x != 37 else 'sky')
    for x in (35, 38, 51, 53): p.set(x, 1, c - 1, 'planter')
    p.set(40, 1, c - 1, 'neon_stand_open'); p.set(49, 1, c - 1, 'neon_stand_open')
    # the hall: five clear, papered in wine over a dado of black tile
    p.box(a + 1, 6, c + 1, b - 1, 6, d - 1, 'neon_dark'); [p.box(a, y, c + 1, a, y, d - 1, w) or p.box(b, y, c + 1, b, y, d - 1, w) or p.box(a, y, d, b, y, d, w) for y, w in ((1, 'neon_black'), (2, 'neon_wine'), (3, 'neon_wine'), (4, 'neon_wine'), (5, 'neon_wine'))]
    for i, x in enumerate((37, 42, 47, 52)):
        tall(p, x, 1, 34, 'neon_pachi_end', 'east'); tall(p, x, 1, 39, 'neon_pachi_end', 'east')
        for z in range(35, 39): tall(p, x, 1, z, 'neon_pachi_' + 'ab'[(i + z // 2) % 2], 'east'); p.set(x - 1, 1, z, 'neon_seat', 'east'); p.set(x + 1, 1, z, 'neon_seat', 'west')
        for z in range(34, 40): p.set(x, 3, z, 'play_belt', 'south' if i % 2 == 0 else 'north')
    for x, z in ((39, 36), (50, 37), (34, 38), (45, 38)): p.set(x, 1, z, 'neon_balls', 'east')
    for x in (34, 39, 44, 45, 50, 54):
        for z in (35, 39): p.set(x, 5, z, 'strip_light')
    # the prize desk across the back
    for x in range(40, 50): p.set(x, 1, 41, 'counter')
    p.set(42, 2, 41, 'till', 'south'); p.set(47, 2, 41, 'till', 'south'); p.set(44, 2, 41, 'neon_balls')
    for x in (38, 39, 50, 51): [p.set(x, y, 42, 'shelf') for y in (1, 2)]
    for x in range(41, 49): p.set(x, 3, 42, 'shelf')
    p.set(35, 1, 42, 'neon_change'); p.set(35, 2, 42, 'neon_change_up'); tall(p, 53, 1, 42, 'neon_vend'); tall(p, 54, 1, 42, 'neon_vend_red')
    [p.set(x, 5, 41, 'strip_light', 'east') for x in (37, 41, 45, 49, 52)]
    # the roof: the cage, z 33..42, hung from ten posts; three lanes, the machines at the west end, plates at the east, then a booth to wait in
    p.box(a, T, c, b, T, d, 'concrete'); edge(p, a, c, b, d, T + 1, 'parapet', gaps={(55, 37), (55, 38)} | {(x, 32) for x in range(37, 51)})
    x0, x1, z0, z1, H1 = 37, 50, 33, 42, T + 8
    p.box(x0, T, z0, x1, T, z1, 'turf')
    for x in range(x0, x1 + 1):
        for y in range(T + 1, H1): p.set(x, y, z0, 'neon_net'); p.set(x, y, z1, 'neon_net')
        for z in range(z0, z1 + 1): p.set(x, H1, z, 'neon_net_top')
    for z in range(z0 + 1, z1):
        for y in range(T + 1, H1): p.set(x0, y, z, 'neon_net', 'east'); y > T + 3 and p.set(x1, y, z, 'neon_net', 'east')
    for x in (x0, 41, 46, x1):
        for z in (z0, z1): p.box(x, T + 1, z, x, H1, z, 'neon_net_pole')
        for z in range(z0 + 1, z1): p.set(x, H1, z, 'neon_net_beam', 'east')
    for x in range(x0 + 1, x1): (x, z0) and [p.set(x, H1, z, 'neon_net_beam') for z in (z0, z1) if x not in (41, 46)]
    for z in (36, 39): # (between lanes, a net to the shoulder; between plates, a rail)
        p.set(x1, T + 1, z, 'rail_steel', 'north'); [p.set(x, y, z, 'neon_net') for x in (48, 49, 50) for y in (T + 1, T + 2, T + 3)]; p.box(x1, T + 1, z, x1, H1 - 1, z, 'neon_net_pole')
    for z in (34, 37, 40):
        tall(p, 38, T + 1, z + (z < 40), 'neon_pitcher', 'east'); p.set(49, T + 1, z + (z < 40), 'neon_plate', 'west'); p.set(51, T + 1, z, 'neon_coinbox', 'east')
    for z in (34, 35, 37, 38, 40, 41): p.set(x1, T + 1, z, None)
    p.set(x0 + 1, T + 6, 36, 'neon_homer', 'east'); p.set(x0 + 1, T + 5, 40, 'neon_homer', 'east'); [p.box(x0 + 1, T + 1, z, x0 + 1, T + 1, z, 'play_mat') for z in (34, 36, 37, 39, 41) if (x0 + 1, T + 1, z) not in p.at]
    p.set(43, H1 + 1, 35, 'play_mat'); p.set(44, H1 + 1, 35, 'play_mat') ; p.set(43, H1 + 1, 36, 'play_mat'); p.set(44, H1 + 1, 36, 'play_mat')
    for x in (x0, x1): [p.set(x, H1 + 1, z, 'neon_flood', 'east' if x == x0 else 'west') for z in (z0, z1)]
    # the booth: bench, bats, a machine; a clear roof on four posts
    for z in range(33, 43): p.set(54, T + 4, z, 'clear_roof'); p.set(53, T + 4, z, 'clear_roof'); p.set(52, T + 4, z, 'clear_roof')
    for x in (52, 54):
        for z in (33, 42): p.box(x, T + 1, z, x, T + 3, z, 'timber_steel')
    p.set(54, T + 1, 40, 'bench', 'west'); p.set(54, T + 1, 41, 'bench', 'west'); p.set(54, T + 1, 35, 'neon_bats', 'west'); p.set(54, T + 1, 36, 'neon_bats', 'west'); p.box(54, T + 1, 34, 54, T + 2, 34, 'panel_cream') ; tall(p, 53, T + 1, 34, 'neon_vend', 'west')
    for z in (35, 39): p.set(53, T + 3, z, 'downlight'); 
    p.box(51, T + 1, 36, 51, H1, 36, 'neon_ladder', 'y'); p.set(53, T + 1, 31, 'neon_bat')
    p.check((0, 4, 8), [(45, 3, 37)], [((45, 1, 33), q) for q in ((45, 1, 40), (54, 1, 40), (35, 1, 34), (45, 1, 42))]); return p

def sakaki():
    """Sakaki Mansions: pink tile, five floors, people living over the noise. Balconies cut back into the front with their bedding out; planters and a greenhouse on the roof."""
    a, c, b, d = 17, 32, 32, 43; p = shell('sakaki', a, c, b, d, 5, 'tile_pink'); T = 20
    for k in range(1, 5):
        y = 4 * k + 1
        for x0 in (18, 26): # two flats to a floor
            p.box(x0, y, c, x0 + 5, y + 2, c + 1, None); p.box(x0 - 1, y, c + 1, x0 - 1, y + 2, c + 2, 'tile_pink'); p.box(x0 + 6, y, c + 1, x0 + 6, y + 2, c + 2, 'tile_pink'); p.box(x0, y - 1, c - 1, x0 + 5, y - 1, c + 1, 'concrete'); p.box(x0, y, c + 2, x0 + 5, y + 2, c + 2, 'tile_white')
            q = Plan('neon_flat'); lit = H(x0, k, 6) > .4; q.win(x0 + 1, y, x0 + 4, y + 2, c + 2, frame='dark', glass='room' if lit else 'sky', ends='room' if lit else 'sky_c'); p.at.update(q.at)
            for x in range(x0 + 1, x0 + 5): p.set(x, y, c - 1, 'balcony_rail' if k % 2 else 'balcony', 'south')
            for x, f in ((x0, 'south'), (x0 + 5, 'west')): p.set(x, y, c - 1, ('balcony_rail' if k % 2 else 'balcony') + '_corner', f)
            for z in (c,): p.set(x0, y, z, 'aircon', 'east') if H(x0, k) > .4 else p.set(x0, y, z, 'plant_1')
            H(x0, k, 2) > .5 and p.set(x0 + 2 + k % 2, y + 1, c - 1, 'laundry', 'south'); p.set(x0 + 5, y, c, ('plant_2', 'neon_cart', 'hydrangea', 'crate_y')[k % 4])
            p.box(x0, T, c, x0 + 5, T, c + 1, 'tile_pink') if k == 4 else None
    p.box(a, 4, c, b, 4, c, 'tile_teal'); p.box(18, 1, c, 22, 3, c, 'shutter'); p.set(20, 4, c - 1, 'store_blank'); tall(p, 25, 1, c - 1, 'neon_bardoor_b'); p.set(26, 2, c - 1, 'mailboxes'); p.set(27, 1, c - 1, 'meters'); p.set(28, 1, c - 1, 'plant_1'); p.set(29, 1, c - 1, 'plant_2'); p.set(30, 1, c - 1, 'hydrangea'); p.set(25, 3, c - 1, 'neon_cove')
    face(p, 'west', a, ((36, 2), (40, 2)), range(1, 5), lit=.4, seed=61); p.box(a - 1, 1, 38, a - 1, T + 1, 38, 'neon_ladder', 'y')
    edge(p, a, c, b, d, T + 1, gaps={(17, 38), (32, 42), (32, 41)})
    for x in (19, 20, 21, 24, 25, 26): p.set(x, T + 1, 36, 'planter'); p.set(x, T + 1, 39, 'planter')
    p.box(28, T + 1, 34, 31, T + 2, 37, 'clear'); p.box(29, T + 1, 35, 30, T + 2, 36, None); p.box(28, T + 3, 34, 31, T + 3, 37, 'clear_roof'); [p.box(x, T + 1, z, x, T + 2, z, 'timber_steel') for x in (28, 31) for z in (34, 37)]; p.set(29, T + 1, 36, 'planter'); p.set(30, T + 1, 36, 'azalea'); p.set(28, T + 1, 35, None); p.set(28, T + 2, 35, None); p.set(30, T + 1, 35, 'hydrangea')
    p.set(19, T + 1, 42, 'tank'); p.set(22, T + 1, 42, 'chair', 'north'); p.set(18, T + 1, 34, 'aerial'); p.check([4 * k for k in range(5)]); return p

def tower():
    """A parking tower: twelve square, seven floors of plain sheet, no windows at all; the cars go round inside it like a wheel. Full today."""
    a, c, b, d = 0, 15, 11, 27; p = shell('parking', a, c, b, d, 7, 'metal_grey', band=None); T = 28
    p.walls(a, 1, c, b, 4, d, 'concrete'); p.walls(a, T - 1, c, b, T, d, 'metal_blue'); p.box(b, 1, 19, b, 3, 23, 'shutter'); p.box(b, 4, 18, b, 4, 24, 'hazard'); p.set(b + 1, 2, 21, 'neon_note_full', 'east')
    p.set(b + 1, 5, 21, 'walllamp', 'east'); p.box(12, 0, 19, 12, 0, 23, 'road_yellow'); sign(p, b + 1, 6, 15, 'park', 'east'); p.set(b + 1, 1, 18, 'cone'); p.set(b + 1, 1, 24, 'cone')
    p.box(b + 1, 1, 27, b + 1, T + 1, 27, 'neon_ladder', 'y')
    edge(p, a, c, b, d, T + 1, 'coping_dark'); p.set(5, T + 1, 20, 'vent'); p.set(6, T + 1, 20, 'vent'); p.check(()); return p

def shirotae():
    """Shirotae Linen: every bar's hot towels and every capsule's sheets are done here, and it steams all night. Shutters, ducts, and a roof hung with washing."""
    a, c, b, d = 0, 29, 11, 43; p = shell('shirotae', a, c, b, d, 2, 'siding', roof='concrete', band='metal_rust'); T = 8
    p.box(b, 1, 31, b, 3, 34, 'shutter'); p.set(b + 1, 4, 32, 'neon_linen', 'east'); tall(p, b + 1, 1, 37, 'neon_firedoor', 'east'); face(p, 'east', b, ((37, 2), (41, 2)), (1,), frame='chrome', lit=.9); p.set(b + 1, 3, 37, 'walllamp', 'east')
    for z in (35, 36, 39): p.set(b + 1, 1, z, 'neon_cart', 'east')
    for y in range(4, 10): p.set(b + 1, y, 40, 'duct', 'east')
    edge(p, a, c, b, d, T + 1, 'coping', gaps={(11, 40)})
    for z in (31, 34, 37, 40): # lines of sheets
        for x in (1, 9): p.box(x, T + 1, z, x, T + 3, z, 'timber_steel')
        for x in range(2, 9): (x + z) % 5 != 1 and p.set(x, T + 2, z, 'neon_sheet') ; [p.set(x, T + 3, z, 'bar_steel', 'x') for x in range(2, 9)]
    p.set(4, T + 1, 42, 'neon_cart'); p.set(8, T + 1, 42, 'neon_cart'); p.set(10, T + 1, 36, 'vent', 'east'); p.set(10, T + 1, 32, 'vent', 'east'); p.check((0, 4)); return p

def shrine(p):
    """Behind the bars, through a red gate: an Inari shrine the size of a tennis court, gravel and stone, two foxes, a cherry tree older than the street."""
    p.box(73, 0, 32, 89, 0, 43, 'gravel'); p.box(79, 0, 32, 81, 0, 39, 'flagstone'); [p.box(72, 1, z, 72, 2, z, 'garden_wall') or p.set(72, 3, z, 'coping', 'east') for z in range(32, 44)]
    for x in range(73, 90): (77 < x < 83) or (p.box(x, 1, 32, x, 2, 32, 'garden_wall'), p.set(x, 3, 32, 'coping'))
    for z in (32, 34, 36): # three gates, one after another
        g = z == 32; [p.set(x, 1, z, 'gate_foot') or p.box(x, 2, z, x, 4 + g, z, 'gate_post') for x in (78, 82)]; p.row(77, 5 + g, z, ['gate_tip'] + ['gate_beam'] * 4); p.set(82, 5 + g, z, 'gate_beam'); p.set(83, 5 + g, z, 'gate_tip', 'south'); g and p.row(78, 4, z, ['gate_beam'] * 5)
    for x in (79, 80, 81): p.set(x, 1, 41, 'ishigaki')
    p.box(78, 1, 40, 82, 1, 42, 'ishigaki'); p.box(79, 1, 39, 81, 1, 39, 'flagstone_slab', half='bottom'); tall(p, 80, 2, 41, 'neon_hokora'); p.set(80, 1, 38, 'neon_saisen'); p.set(80, 1, 39, 'flagstone_slab', half='bottom')
    tall(p, 78, 2, 40, 'neon_fox'); tall(p, 82, 2, 40, 'neon_fox')
    for x, z in ((77, 38), (83, 38), (77, 34), (83, 34)): p.set(x, 1, z, 'toro')
    p.set(75, 1, 36, 'neon_ema', 'east'); p.set(75, 1, 37, 'neon_ema', 'east'); p.set(85, 1, 34, 'bench', 'south'); p.set(86, 1, 34, 'bench', 'south'); p.set(74, 1, 42, 'hedge'); p.set(75, 1, 42, 'hedge'); p.set(76, 1, 42, 'azalea'); [p.set(x, 1, 43, 'hedge') for x in range(73, 90)]; [p.set(89, 1, z, 'hedge', 'east') for z in range(33, 43)]; p.set(84, 1, 41, 'niwaki'); p.set(74, 1, 34, 'fern'); p.set(88, 1, 34, 'hydrangea'); p.set(84, 1, 36, 'step_stone')
    p.box(86, 1, 39, 86, 7, 39, 'bark'); p.set(87, 5, 39, 'bark'); p.set(85, 6, 39, 'bark'); p.set(86, 6, 38, 'bark'); p.set(86, 0, 39, 'soil')
    for x, y, z, r in ((86, 9, 39, 3.0), (84, 8, 40, 2.1), (87, 8, 37, 2.2)): p.blob(x, y, z, r, 'leaf_sakura', seed=x)

BUILT = (kaguya, suzume, mayu, ginga, kodama, pencil, hohoemi, tsukito, ishida, lane, daruma, firetower, miyako, sakaki, tower, shirotae)
def street():
    p = Plan('neon_gate'); ground(p); gate(p)
    for f in BUILT: p.put(f(), 0, 0, 0)
    shrine(p)
    for a, b, c, t, n in ((28, 0, 10, 0, 8), (55, 0, 42, 3, 3)): p.put(zigzag(n), a, b, c, t) # (up the back of the Kaguya Building; up the side of Miyako Hall to the batting cage)
    alleys(p); dress(p); return wider(p)

WIDER = lambda x: ((14, 2), (22, 2), (30, 2)) if x >= 52 else ((29, 6),) if x > 16 else ((30, 6),) # (east of the square: each of the three lanes; west of it, the lane south of the square)
def wider(p):
    """The lanes as they were drawn are three across: too tight to run, with anything stood in them at all. Each is let out by two, along its middle line, and all that's
    south of it moves down. What ran on across the line (a floor, a wall, a wire) runs on; nothing else is doubled."""
    q = {}; at = p.at; ONE = {}
    for (x, y, z), b in at.items():
        cuts = WIDER(x); q[x, y, z + sum(n for c, n in cuts if z > c)] = b
        for c, n in cuts:
            if z == c and (y <= 0 or at.get((x, y, z + 1)) == b):
                o = z + sum(m for d, m in cuts if d < c)
                for k in range(1, n + 1): q[x, y, o + k] = b if y > 0 or b[0] not in ('manhole',) else ('asphalt', *b[1:])
    # (roof to roof's further now: a tin lip built out over each lane, where it's leapt)
    for x in (68, 69, 70):
        for z in (26, 27): q[x, 7, z] = ('metal_rust_slab', 'north', 'bottom')
    for x in (74, 75, 76):
        for z in (16, 17): q[x, 8, z] = ('metal_grey_slab', 'north', 'bottom')
    p.at.clear(); p.at.update(q); move = lambda x, z: z + sum(n for c, n in WIDER(x) if z > c)
    p.doors[:] = [(d[0], d[1], move(d[0], d[2]), *d[3:]) for d in p.doors]; return p

def alleys(p):
    """Steam Alley (x 12..15, all the way through), the gap behind the Kaguya Building, the lanes: what's kept there, what drips there, and what you climb."""
    # the standing bar's exhaust: along its wall over the alley, and out by a fan blowing straight up
    for z in range(3, 9): p.set(15, 8, z, 'duct_run', 'west')
    p.set(15, 8, 2, 'play_fan'); p.box(15, 1, 8, 15, 7, 8, 'duct', 'west')
    for z in (1, 6, 11): p.set(12, 4, z, 'walllamp', 'east')
    for z in (18, 24, 34, 41): p.set(16 if 13 <= z < 29 else 15, 4, z, 'walllamp', 'west') if z < 29 else p.set(16, 4, z, 'walllamp', 'west')
    for x, y, z, n, f in ((15, 1, 3, 'crate_stack', 'west'), (15, 2, 3, 'crate_y', 'west'), (15, 1, 4, 'crate', 'west'), (15, 1, 6, 'neon_keg', 'west'), (15, 1, 11, 'trash', 'west'), (12, 1, 3, 'skip', 'east'), (12, 1, 4, 'skip', 'east'), (12, 1, 8, 'neon_gas', 'east'), (12, 1, 9, 'meters', 'east'), (12, 1, 12, 'trash', 'east'),
        (16, 1, 15, 'neon_vent', 'west'), (16, 1, 18, 'crate_stack', 'west'), (16, 1, 19, 'neon_plush_big', 'west'), (16, 2, 19, 'neon_plush_big_up', 'west'), (16, 1, 21, 'skip', 'west'), (16, 1, 22, 'cardboard_', 'west'), (16, 1, 27, 'drum', 'west'), (12, 1, 29, 'neon_vent', 'east'), (12, 1, 42, 'neon_vent', 'east'), (16, 1, 33, 'neon_umbrellas', 'west'), (16, 1, 35, 'bike', 'north'), (16, 1, 41, 'trash', 'west')): n != 'cardboard_' and p.set(x, y, z, n, f)
    for x, y, z in ((16, 2, 15), (12, 2, 29), (12, 2, 42), (12, 3, 29), (16, 3, 15)): p.set(x, y, z, 'neon_steam_view')
    for y, z in ((6, 4), (10, 12), (14, 4)): p.set(12, y, z, 'unit', 'east')
    for y in range(1, 21): p.set(12, y, 13, 'drain', 'east')
    for y in range(1, 12): p.set(16, y, 14, 'drain', 'west'); p.set(16, y, 28, 'drain', 'west')
    for y, z in ((5, 17), (9, 20), (5, 23)): p.set(16, y, z, 'unit', 'west')
    # what's strung over it: cables in a bundle, bar towels, and a pipe
    for x in range(12, 16): p.set(x, 12, 10, 'line_cable', 'x'); p.set(x, 7, 12, 'neon_festoon', 'x'); p.set(x, 7, 34, 'neon_festoon', 'x') if x < 16 else None
    p.set(16, 7, 34, 'neon_festoon', 'x')
    for x in range(12, 17): p.set(x, 9, 25, 'pipe'); p.set(x, 6, 41, 'neon_festoon', 'x')
    p.box(0, 1, 14, 11, 2, 14, 'metal_rust'); p.box(0, 1, 28, 11, 2, 28, 'metal_rust') # (the slots between buildings, boarded up)
    # behind the Kaguya Building, and the lane south of the arcade
    for x, y, z, n, f in ((36, 1, 13, 'neon_gas', 'north'), (37, 1, 13, 'crate_stack', 'north'), (35, 1, 11, 'trash', 'south'), (18, 1, 13, 'crate_stack', 'south'), (24, 1, 13, 'trash', 'south'), (18, 1, 29, 'bike', 'east'), (20, 1, 29, 'bike_blue', 'east'), (22, 1, 29, 'bike_sport', 'east'), (27, 1, 29, 'neon_vent', 'south'), (31, 1, 29, 'cone', 'south')): p.set(x, y, z, n, f)
    p.set(27, 2, 29, 'neon_steam_view'); p.set(34, 4, 11, 'walllamp', 'south'); p.set(25, 5, 29, 'walllamp', 'south'); p.set(19, 5, 29, 'walllamp', 'south')
    for y in (5, 9): p.set(24, y, 29, 'unit', 'south'); p.set(29, y, 29, 'unit', 'south')
    # the alley to the bars, x 71..74: a way up it, from side to side
    for x, y, z, n, f in ((74, 1, 5, 'skip', 'west'), (74, 1, 6, 'skip', 'west'), (71, 1, 2, 'neon_umbrellas', 'east'), (71, 1, 9, 'crate_stack', 'east'), (71, 1, 10, 'trash', 'east'), (71, 3, 8, 'unit', 'east'), (74, 5, 12, 'unit', 'west'), (71, 7, 5, 'unit', 'east'), (71, 11, 9, 'unit', 'east'), (74, 11, 5, 'unit', 'west'), (74, 1, 11, 'neon_vent', 'west')): p.set(x, y, z, n, f)
    p.set(74, 2, 11, 'neon_steam_view')
    for z in (3, 10): p.set(71, 4, z, 'walllamp', 'east')
    for x in range(71, 75): p.set(x, 9, 11, 'neon_festoon', 'x')
    # Firefly Lane: lamps on the poles, wires over it, a sign that goes round, planks someone left from roof to roof
    for x, z in ((74, 21), (89, 21), (61, 24)): p.box(x, 1, z, x, 9, z, 'pole'); p.set(x, 5, z, 'street_lamp', 'south' if z == 21 else 'west'); p.set(x, 10, z, 'pole_arms', 'east')
    p.set(74, 8, 21, 'pole_box'); p.set(89, 2, 21, 'pole_ad')
    for a, b in ((74, 89),): [p.set(x, 10, 21, 'wire' if x in (a + 1, b - 1) else 'wire_low') for x in range(a + 1, b)]
    p.box(71, 8, 17, 71, 8, 17, 'metal_blue_slab', half='bottom'); p.set(71, 9, 17, 'play_spin') if (71, 8, 17) in p.at else None
    for z in (21, 22, 23): p.set(77, 7, z, 'play_loose', 'east')
    for x, z in ((62, 29), (70, 29), (76, 29), (84, 29), (64, 15), (69, 15), (78, 15), (87, 15)): p.set(x, 4, z, 'walllamp', 'south' if z == 29 else 'north')
    for x, z in ((60, 14), (86, 14), (88, 30), (73, 30)): p.set(x, 1, z, 'neon_vent' if x != 73 else 'cone')
    p.set(86, 2, 14, 'neon_steam_view'); p.set(88, 2, 30, 'neon_steam_view')
    # the noodle cart at the foot of the fire tower, under the only awning in the place that's worth falling on
    p.box(60, 3, 38, 61, 3, 40, 'play_awning', 'west'); [p.box(x, 1, z, x, 2, z, 'timber') for x, z in ((61, 38), (61, 40))]; p.set(60, 1, 38, 'neon_bartop', 'west'); p.set(60, 1, 39, 'neon_bartop_set', 'west'); p.set(60, 1, 40, 'stove', 'west'); p.set(60, 2, 38, 'lantern'); p.set(59, 3, 39, 'neon_noren', 'west'); p.set(59, 1, 39, 'stool', 'east'); p.set(59, 1, 40, 'stool', 'east'); p.set(61, 1, 41, 'neon_gas', 'west')
    p.set(56, 4, 34, 'walllamp', 'east')

def lamp(p, x, z): p.set(x, 1, z, 'neon_lamp_foot'); p.box(x, 2, z, x, 3, z, 'neon_lamp_post'); p.set(x, 4, z, 'neon_lamp_head')
def dress(p):
    """The street itself: lamps, machines, lit stands, bulbs from one side to the other."""
    for x in (4, 20, 34, 56, 69, 86): lamp(p, x, -5)
    for x, z in ((40, 11), (50, 11), (36, 30), (51, 30), (36, 15)): lamp(p, x, z)
    for z in (7, 8): tall(p, 39, 1, z, 'neon_vend' if z == 8 else 'neon_vend_red', 'east')
    for z in (2, 3): p.set(39, 4, z, 'play_awning', 'east')
    for z, k in ((16, 'a'), (17, 'b'), (19, 'b'), (20, 'a')): tall(p, 34, 1, z, f'neon_crane_{k}_view', 'east')
    for x, z, n, f in ((34, 26, 'neon_stand_open', 'east'), (51, 5, 'neon_stand_sing', 'west'), (51, 8, 'neon_umbrellas', 'west'), (17, -1, 'neon_stand_beer', 'north'), (26, -1, 'crate_stack', 'north'), (27, -1, 'neon_keg', 'north'), (7, -1, 'plant_1', 'north'), (3, -1, 'neon_stand_open', 'north'), (30, -1, 'shelf', 'north'), (36, -1, 'bin', 'north'), (62, -1, 'bike', 'east'), (63, -1, 'cone', 'north'), (39, 1, 'plant_2', 'east'), (34, 22, 'planter', 'east'), (34, 21, 'planter', 'east'), (52, 17, 'planter', 'west'), (52, 24, 'bench', 'west'), (52, 25, 'bench', 'west')): p.set(x, 1, z, n, f)
    tall(p, 59, 1, -1, 'neon_vend'); tall(p, 60, 1, -1, 'neon_vend_red')
    # bulbs over the street, from wall to wall; and the high one, that nobody's supposed to walk on
    for x in range(39, 52): p.set(x, 12, 9, 'neon_festoon', 'x'); p.set(x, 28, 5, 'neon_festoon', 'x')
    for x in range(34, 53): p.set(x, 11, 15, 'neon_festoon', 'x'); p.set(x, 10, 27, 'neon_festoon', 'x')
    # the wire from the karaoke's roof to the fire tower
    p.set(61, 29, 12, 'timber_steel'); p.set(61, 30, 12, 'play_zip', 'south'); p.set(61, 19, 32, 'play_zip', 'south')

LIPS = {('eight floors up', (44, 5, 30)): [('jump', (44, 1, 33))], ('last train', (69, 7, 25)): [('walk', (69, 7, 26))], ('last train', (75, 8, 16)): [('walk', (75, 8, 16))]}
def runs(p):
    mv = lambda c: (c[0], c[1], c[2] + sum(n for z, n in WIDER(c[0]) if c[2] > z)); course = p.course; p.course = lambda name, start, legs: course(name, mv(start), [q for how, c in legs for q in [(how, mv(c))] + LIPS.get((name, c), [])]) # (as drawn, before the lanes were let out)
    p.course('eight floors up', (41, 1, 8), [('climb', (39, 3, 7)), ('charged', (39, 5, 5)), ('jump', (39, 5, 3)), ('bounce', (39, 9, 0)), ('climb', (38, 13, -1)), ('climb', (39, 17, 0)), ('climb', (38, 21, -1)), ('climb', (39, 25, 0)), ('climb', (38, 29, -1)), ('climb', (39, 33, 0)), ('walk', (37, 33, 5)),
        ('drop', (39, 29, 5)), ('rope', (52, 29, 5)), ('walk', (61, 29, 11)), ('zip', (60, 17, 33)), ('walk', (59, 17, 34)), ('jump', (54, 16, 34)), ('walk', (52, 16, 36)), ('ladder', (50, 21, 36)), ('walk', (44, 22, 35)), ('drop', (44, 13, 32)), ('drop', (44, 5, 30)), ('walk', (44, 1, 27))])
    p.course('last train', (45, 1, 24), [('walk', (45, 1, 36)), ('climb', (47, 3, 36)), ('jump', (52, 3, 36)), ('drop', (54, 1, 35)), ('walk', (59, 1, 38)), ('climb', (60, 4, 39)), ('bounce', (63, 10, 39)), ('walk', (66, 12, 36)), ('slide', (66, 9, 31)), ('jump', (66, 8, 28)), ('walk', (69, 7, 25)), ('jump', (69, 8, 20)), ('walk', (70, 8, 17)), ('play', (76, 8, 18)), ('walk', (75, 8, 16)), ('jump', (74, 6, 12)), ('kick', (71, 4, 8)), ('jump', (74, 2, 5)), ('jump', (72, 1, 1)), ('walk', (72, 1, -3))])
    p.course('the prize', (5, 1, -3), [('walk', (6, 1, 11)), ('walk', (5, 5, 6)), ('climb', (4, 9, 7)), ('jump', (9, 9, 7)), ('walk', (12, 9, 7)), ('jump', (15, 9, 5)), ('walk', (15, 9, 2)), ('fan', (16, 17, 2)), ('walk', (21, 17, 10)), ('vault', (21, 18, 11)), ('jump', (24, 17, 12)), ('jump', (24, 13, 15)), ('walk', (28, 13, 21)), ('drop', (29, 2, 19)), ('walk', (26, 1, 23)), ('walk', (20, 1, 25))])

if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = street(); p.check((), (), []); print(len(p.at)); runs(p)
    if S == 'save': p.save(); sys.exit() # (then joins.py mend neon_gate, and alleys.py)
    v = [('n1', (45, 2.7, -17), (45, 9, 6), 62, True), ('n2', (45, 2.7, -17), (45, 9, 6), 62, False), ('o1', (110, 62, -50), (45, 6, 18), 40, False), ('o2', (-25, 60, 85), (45, 5, 20), 42, False)]
    with cf.ThreadPoolExecutor(3) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (900, 600), j[4]), v))
