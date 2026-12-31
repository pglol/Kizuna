"""Shiomi Harbour: a covered fish market on the street, its quay behind it, an ice plant that pours ice down a chute into the boats, a container yard
stacked into a maze under a gantry crane, a diner on posts over the water, and a lighthouse at the end of a mole walled in tetrapods.
x runs along the street, 0..95; the pavement is z -6..-1, the town side z 0..33, the edge of the quay z 33, the sea z 34..57 (its bed at y -4, its top two under the quay)."""
from plan import Plan, STEP
import kit
from kit import H
SEA = -2                    # the top layer of the sea
W, D = 95, 57
EDGE = 33                   # the last of the quay

# ---- small things done over and over
def stack(p, x, y, z, *names, f='north'):
    for i, n in enumerate(names): p.set(x, y + i, z, n, f)
def lamp(p, x, z, y=1, banner=None):
    """A harbour lamp, four high; a banner on some of them."""
    p.set(x, y, z, 'harbour_lamp_foot'); p.set(x, y + 1, z, 'harbour_lamp_post'); p.set(x, y + 2, z, 'harbour_banner' if banner else 'harbour_lamp_post', banner or 'north'); p.set(x, y + 3, z, 'harbour_lamp')
def zigzag(floors, top=True):
    """Steel stairs up a wall whose face is at z 0, x 0..5: a flight to a floor, out and back, landings two deep, rails wherever there's a drop. (After the shops' fire stair.)"""
    p = Plan('stair')
    for k in range(floors):
        y = 4 * k; out = k % 2 == 0; a, e = (1, 5) if out else (4, 0)
        for i in range(4): p.set(a + i if out else a - i, y + 1 + i, 1 if out else 2, 'grate_step', 'east' if out else 'west')
        for q in (1, 2): p.set(e, y + 4, q, 'grate')
        p.set(e, y + 5, 1, 'rail_steel', 'west' if out else 'east'); p.set(e, y + 5, 2, 'rail_steel_corner', 'north' if out else 'east')
    for x in (0, 5): p.box(x, 1, 3, x, 4 * floors + 1, 3, 'post_steel')
    return p
def container(p, x, y, z, n, c, way='x', doors='', open='', mark=None, ply=True):
    """A container `n` long and three by three, its foot at y. `doors`: which ends show their doors; `open`: which ends stand open (then it's hollow, a block wide and two high). mark: a line's name on its sides."""
    k = 'harbour_box_' + c; ends = 'we' if way == 'x' else 'ns'; at = lambda i, j: (x + i, z + j) if way == 'x' else (x + j, z + i)
    for i in range(n):
        for j in range(3):
            X, Z = at(i, j)
            for h in range(3):
                if open and j == 1 and h < 2 and (i > 0 or ends[0] in open) and (i < n - 1 or ends[1] in open): p.set(X, y + h, Z, None)
                else: p.set(X, y + h, Z, k + ('_lo', '', '_hi')[h])
            if open and ply and j == 1: p.set(X, y - 1, Z, 'harbour_ply')
    face = dict(w='west', e='east', n='north', s='south')
    for q, i in ((ends[0], -1), (ends[1], n)):
        X, Z = at(i, 1)
        if q in doors and (X, y + 1, Z) not in p.at: p.set(X, y + 1, Z, 'harbour_end_' + c, face[q])
        if q in open: # (its doors folded right back along the sides)
            for j, f in ((-1, 'north' if way == 'x' else 'west'), (3, 'south' if way == 'x' else 'east')):
                X, Z = at(0 if i < 0 else n - 1, j); (X, y + 1, Z) not in p.at and p.set(X, y + 1, Z, 'harbour_leaf_' + c, f)
    if mark:
        for j, f in ((-1, 'north' if way == 'x' else 'west'), (3, 'south' if way == 'x' else 'east')):
            X, Z = at(n // 2, j); (X, y + 1, Z) not in p.at and p.set(X, y + 1, Z, 'harbour_side_' + mark, f)
def hole(p, x, y, z, *more):
    """A way cut through: two high."""
    for a, b in ((x, z), *more): p.set(a, y, b, None); p.set(a, y + 1, b, None)

# ---- the ground, the quay, the sea
def ground(p):
    p.box(0, 0, -6, W, 0, -1, 'paving'); p.box(0, 0, -4, W, 0, -4, 'tactile'); p.box(0, 0, 0, W, 0, EDGE - 1, 'harbour_quay'); p.box(0, 0, 22, 31, 0, EDGE - 1, 'harbour_cobble')
    for x in range(W + 1): p.set(x, 0, -6, 'kerb'); p.set(x, 0, EDGE, 'harbour_edge', 'south'); p.set(x, -1, EDGE, 'harbour_quay'); p.box(x, -3, EDGE, x, -2, EDGE, 'harbour_quay_low')
    p.box(0, -4, EDGE, W, -4, D, 'gravel'); p.box(0, -3, EDGE + 1, W, SEA, D, 'water')
    for x in range(43, 62): x % 2 and p.set(x, 0, 12, 'drain_grate')

# ---- the market
def market():
    """Forty by twenty-one under one sheet roof with a louvred top light: bidders' stands along its west wall, rows of tuna before them, the clear way through the middle, belts and tanks to the
    east, the office on a floor of its own over the cold store, looking down on all of it."""
    p = Plan('harbour_market'); p.real = True; A, B, Z = 3, 42, 20
    p.box(A, 0, 0, B, 0, Z + 1, 'harbour_wet')
    p.box(A, 1, 0, B, 1, 0, 'harbour_dado'); p.box(A, 2, 0, B, 8, 0, 'harbour_sheet')
    for x in (A, B): p.box(x, 1, 1, x, 1, Z, 'harbour_dado'); p.box(x, 2, 1, x, 8, Z, 'harbour_sheet')
    p.box(A, 8, Z, B, 8, Z, 'harbour_sheet')
    # the roof: up a half at a time from either side, clear sheets let in; along the top of it a second, louvred, that lets the smell out
    clear = lambda x: x in (7, 8, 15, 16, 22, 23, 29, 30, 37, 38); sheet = lambda x, i, f: ('roof', 'roof', 'roofnew', 'roof', 'roofold')[int(5 * H(x // 3, i // 4, f == 'north', 3))] # (it's been mended, a sheet here and a sheet there)
    for i in range(12):
        n = 'eave' if i == 0 else 'lo' if i % 2 == 0 else 'hi'
        for x in range(A - 1, B + 2):
            [p.set(x, 8 + i // 2, z, f'harbour_{"sky" if clear(x) and 4 <= i <= 9 else "roof" if i == 0 else sheet(x, i, f)}_{n}', f) for z, f in ((i - 2, 'north'), (22 - i, 'south'))]
        for z in (i - 2, 22 - i):
            if 0 <= z <= Z:
                for x in (A, B): p.box(x, 9, z, x, 7 + i // 2, z, 'harbour_sheet') if i > 3 else None
    for x in range(A - 1, B + 2): p.set(x, 14, 10, 'harbour_roof_ridge')
    for x in (A, B): p.box(x, 9, 10, x, 13, 10, 'harbour_sheet')
    p.box(10, 13, 8, 35, 14, 12, None)
    for z, f in ((8, 'north'), (12, 'south')): p.box(10, 13, z, 35, 13, z, 'harbour_sheet'); p.box(10, 14, z, 35, 15, z, 'harbour_louvre', f)
    for x in (10, 35): p.box(x, 13, 8, x, 16, 12, 'harbour_sheet')
    for i in range(4):
        for x in range(9, 37): n = 'harbour_roof_' + ('eave' if i == 0 else 'lo' if i == 2 else 'hi'); p.set(x, 15 + i // 2, 6 + i, n, 'north'); p.set(x, 15 + i // 2, 14 - i, n, 'south')
    for x in range(9, 37): p.set(x, 17, 10, 'harbour_roof_ridge')
    # the steel under it
    for x in (11, 19, 26, 34):
        p.set(x, 1, Z, 'harbour_column_foot'); p.box(x, 2, Z, x, 7, Z, 'harbour_column'); p.box(x, 8, 1, x, 8, Z - 1, 'harbour_truss')
        for z in range(3, 18): i = min(z + 2, 22 - z); p.set(x, 12 if 8 <= z <= 12 else 7 + i // 2, z, 'harbour_rafter')
        for z in (5, 15): p.set(x, 9, z, 'timber_steel')
        p.box(x, 9, 10, x, 11, 10, 'timber_steel')
    # the front: a stall that sells to the street, the great door with its name over it, a bay with its shutter stuck half down, the cold store's blank side
    p.box(5, 1, 0, 9, 3, 0, None); p.box(19, 1, 0, 25, 4, 0, None); p.box(28, 1, 0, 32, 2, 0, None); p.box(28, 3, 0, 32, 4, 0, 'shutter')
    for i, k in enumerate(('tai', 'aji', 'ika', 'kani', 'tako')): p.set(5 + i, 1, 0, 'harbour_stall_' + k); p.set(5 + i, 4, -1, 'awning')
    p.set(7, 5, -1, 'harbour_sign_stall'); [p.set(20 + 2 * i, 5, -1, f'harbour_market_{i}') for i in range(3)]; [p.set(x, 4, 0, 'harbour_strips') for x in range(19, 26)]
    for x in range(28, 33): p.set(x, 5, -1, 'harbour_shutter_box')
    for x in (17, 27, 34): p.set(x, 5, -1, 'walllamp')
    for x in (3, 11, 18, 26, 34, 42): p.box(x, 1, -1, x, 7, -1, 'harbour_pilaster')
    for x in range(12, 42): (x, 4, -1) not in p.at and not 19 <= x <= 25 and p.set(x, 4, -1, 'harbour_girt')
    for a in (29, 33, 38): p.win(a, 6, a + 1, 7, 0, frame='dark')
    # the stall: what's behind the counter
    p.box(4, 1, 4, 10, 1, 4, 'harbour_dado'); p.box(4, 2, 4, 10, 3, 4, 'plaster_white'); p.box(11, 1, 1, 11, 1, 4, 'harbour_dado'); p.box(11, 2, 1, 11, 3, 4, 'plaster_white'); hole(p, 10, 1, 4)
    p.row(4, 1, 3, 'harbour_foam_stack . harbour_filleting sink harbour_filleting'); p.set(4, 2, 3, 'harbour_foam_stack'); p.set(9, 2, 3, 'harbour_menu'); p.set(4, 1, 1, 'harbour_buckets'); p.set(6, 3, 2, 'strip_light', 'east'); p.set(9, 3, 2, 'strip_light', 'east'); [p.set(x, 3, 3, 'harbour_beam', 'east') for x in range(5, 11)][:0]
    p.box(4, 4, 1, 10, 4, 4, 'harbour_ply'); p.set(8, 3, 3, 'harbour_menu')
    # the auction: three steps to stand on, tuna in rows, the stand and its bell, the board
    for k, x in enumerate((6, 5, 4)): p.box(x, 1, 7, x, 1 + k, 18, 'harbour_tier')
    for z in (7, 9, 11, 13):
        for x in (10, 14): p.set(x, 1, z, 'harbour_tuna_frost' if (x + z) % 4 else 'harbour_tuna')
    p.set(10, 1, 17, 'harbour_tuna_frost'); p.set(14, 1, 18, 'harbour_scale', 'north'); p.set(17, 1, 11, 'harbour_podium', 'west'); p.set(19, 6, 10, 'harbour_auction', 'west'); p.set(19, 7, 11, 'chain_hoist'); p.set(19, 7, 9, 'chain_hoist'); p.set(19, 6, 11, 'chain_hoist'); p.set(19, 6, 9, 'chain_hoist')
    for x, z in ((8, 5), (13, 5), (17, 5)): p.set(x, 1, z, 'harbour_case_stack' if x != 13 else 'harbour_foam_stack'); p.set(x + 1, 1, z, 'harbour_foam_stack'); p.set(x, 2, z, 'harbour_case_y' if x != 13 else 'harbour_foam_ika')
    p.set(12, 1, 1, 'harbour_boots', 'south'); p.set(13, 1, 1, 'harbour_boots', 'south'); p.set(15, 2, 1, 'harbour_catch', 'south'); p.set(17, 1, 1, 'harbour_hose', 'south')
    # overhead, the hoist: a rail right along the hall, and what hangs on it
    for x in range(4, 42): p.set(x, 8, 15, 'harbour_hoist_trolley' if x in TUNA else 'harbour_hoist_rail', 'east')
    for x in TUNA: p.set(x, 7, 15, 'harbour_line_hook', 'y'); p.set(x, 6, 15, 'harbour_line_tail', 'y'); p.set(x, 5, 15, 'harbour_line_body', 'y'); p.set(x, 4, 15, 'harbour_line_head', 'y')
    # the way through, and the trucks that use it
    p.set(18, 1, 17, 'harbour_turret', 'north'); p.set(27, 1, 9, 'harbour_turret_load', 'south')
    # the belts in from the boats, and the tables they end at
    for z in range(13, 32): p.set(30, 1, z, 'play_belt', 'north')
    for x in (29, 30, 31, 32): p.set(x, 1, 12, 'harbour_sorter')
    for x, z, n in ((28, 13, 'harbour_case_stack'), (28, 14, 'harbour_case'), (33, 12, 'harbour_foam_stack'), (33, 13, 'harbour_foam_tai'), (28, 12, 'harbour_buckets')): p.set(x, 1, z, n, 'west')
    # the tanks: one long row against the wall, an island before it
    for z in range(9, 20): p.set(41, 1, z, 'harbour_tank', 'west')
    for z in (10, 11, 12, 13): p.set(37, 1, z, 'harbour_tank', 'east'); p.set(38, 1, z, 'harbour_tank', 'west')
    p.set(37, 1, 17, 'harbour_foam_kani'); p.set(38, 1, 17, 'harbour_foam_tako'); p.set(37, 1, 18, 'harbour_case_stack'); p.set(38, 1, 18, 'harbour_scale', 'west'); p.set(41, 3, 9, 'harbour_hose', 'west')
    # under the office: knives and saws on one side, the cold store on the other
    p.box(27, 4, 1, 41, 4, 7, 'harbour_ply'); p.box(35, 1, 1, 35, 3, 7, 'harbour_frost'); p.box(35, 1, 7, 41, 3, 7, 'harbour_frost'); p.box(36, 0, 1, 41, 0, 6, 'harbour_frost')
    p.door(38, 1, 7, 'harbour_colddoor', 'south')
    for z in (1, 2, 3, 4, 5): p.set(41, 1, z, 'harbour_frost_rack', 'west'); p.set(41, 2, z, 'harbour_frost_rack', 'west')
    for z in (2, 4): p.set(37, 1, z, 'harbour_tuna_bare', 'north')
    p.set(36, 1, 6, 'harbour_foam_stack'); p.set(38, 3, 3, 'harbour_coldlamp'); p.set(40, 1, 6, 'harbour_iceblock')
    p.set(29, 1, 4, 'harbour_bandsaw', 'south'); p.row(27, 1, 1, 'harbour_filleting harbour_hose', 'south'); p.set(33, 1, 2, 'harbour_filleting', 'south'); p.set(34, 1, 2, 'harbour_filleting', 'south'); p.set(33, 1, 5, 'harbour_case_stack'); p.set(34, 1, 5, 'harbour_foam_stack'); p.set(34, 2, 5, 'harbour_foam_sanma'); p.set(34, 1, 6, 'harbour_foam_aji')
    for x in (29, 33): p.set(x, 3, 3, 'strip_light'); p.set(x, 3, 6, 'strip_light', 'east')
    for z in (1, 4, 7): p.set(27, 3, z, 'harbour_beam') if z == 99 else None
    p.box(27, 1, 7, 27, 3, 7, 'harbour_column')
    # up to the office
    for i in range(4): p.set(29 + i, 1 + i, 8, 'grate_step', 'east')
    p.set(33, 4, 8, 'grate'); p.set(34, 4, 8, 'grate'); p.set(33, 5, 8, 'rail_steel'); p.set(34, 5, 8, 'rail_steel_corner'); p.box(34, 1, 8, 34, 3, 8, 'timber_steel')
    p.box(27, 5, 1, 27, 7, 7, 'panel_cream'); p.box(27, 5, 7, 41, 5, 7, 'panel_cream'); p.box(27, 8, 1, 41, 8, 7, 'panel_cream')
    for x in range(28, 42): p.set(x, 6, 7, 'shop_glass', 'south'); p.set(x, 7, 7, 'shop_glass_top', 'south')
    p.door(34, 5, 7, 'steeldoor', 'south'); p.box(33, 5, 7, 33, 7, 7, 'panel_cream'); p.box(35, 5, 7, 35, 7, 7, 'panel_cream'); p.set(34, 7, 7, 'panel_cream'); p.box(27, 4, 1, 41, 4, 7, 'harbour_ply')
    for x in (29, 31, 37, 39): p.set(x, 5, 6, 'desk'); p.set(x, 5, 5, 'chair', 'south')
    p.set(41, 5, 4, 'harbour_radio', 'west'); p.set(41, 6, 2, 'harbour_tide', 'west'); p.set(40, 5, 4, 'chair', 'east'); p.set(28, 5, 3, 'bookcase', 'east'); p.set(28, 5, 2, 'bookcase', 'east'); p.set(28, 5, 5, 'parts', 'east'); p.set(28, 6, 5, 'harbour_note_hours', 'east') if False else None
    p.set(35, 5, 2, 'sofa', 'south'); p.set(36, 5, 2, 'sofa', 'south'); p.set(35, 5, 4, 'table'); p.set(32, 5, 1, 'kitchen', 'south'); p.set(31, 5, 1, 'fridge_home', 'south'); p.set(41, 5, 1, 'plant_1'); p.set(28, 5, 1, 'plant_2'); p.set(28, 6, 5, 'harbour_rack_float', 'east')
    for x in (30, 34, 38): p.set(x, 7, 4, 'strip_light')
    # light all through the hall
    for x in (8, 14, 22, 30, 38):
        for z in (10, 17) if x != 8 else (6, 10, 17): p.set(x, 8, z, 'harbour_work_light') if (x, 8, z) not in p.at else None
    for x in (11, 19, 26, 34):
        for z in (3, 9, 13, 18): (x, 7, z) not in p.at and not (x > 26 and z < 8) and p.set(x, 7, z, 'pendant')
    for x in (22, 8, 38, 30, 14): # (each of those hangs on a cord from the sheet over it)
        for z in (6, 10, 17):
            if p.at.get((x, 8, z), ('',))[0] == 'harbour_work_light':
                y = 9
                while (x, y, z) not in p.at and y < 18: p.set(x, y, z, 'cord'); y += 1
    # the side to the quay: its own name for the boats to read, lamps under the edge
    for i, x in enumerate((22, 24, 26)): p.set(x - 1, 9, 23, f'harbour_market_{i}', 'south') if False else None
    for x in (7, 15, 22, 30, 38): p.set(x, 7, 21, 'harbour_floodwall', 'south') if False else p.set(x, 7, Z, 'downlight')
    p.check((0, 4), [(38, 2, 3), (33, 6, 4)], [((22, 1, 3), (33, 5, 3)), ((22, 1, 3), (38, 1, 6)), ((22, 1, 3), (8, 1, 2)), ((22, 1, 3), (4, 4, 12))]); return p
TUNA = (9, 15, 22, 28, 34)

# ---- the ice plant
def iceplant():
    """Four floors' worth of pale sheet on a concrete foot: cans and saws below, compressors over them, the ice itself at the top, let down to the boats by a chute half the length of the quay."""
    p = Plan('harbour_ice'); p.real = True; A, B, Z = 48, 57, 11
    p.box(A, 0, 0, B, 0, Z, 'harbour_wet'); p.walls(A, 1, 0, B, 3, Z, 'harbour_dado'); p.walls(A, 4, 0, B, 16, Z, 'harbour_icepanel')
    for y in (8, 12): p.box(A, y, 0, B, y, Z, 'concrete')
    p.box(A, 16, 0, B, 16, Z, 'concrete')
    for x in (A, B):
        for z in (0, Z): p.box(x, 1, z, x, 16, z, 'concrete')
    # the front: a door, two windows a floor, the word for ice as big as a room
    p.door(50, 1, 0, 'steeldoor'); p.win(53, 2, 54, 3, 0, frame='dark'); p.set(50, 4, -1, 'harbour_sign_ice'); p.set(52, 3, -1, 'walllamp'); p.set(48, 3, -1, 'harbour_koriflag', 'east'); p.set(53, 14, -1, 'harbour_kori'); p.win(53, 10, 54, 11, 0, frame='dark'); p.set(56, 1, -1, 'harbour_foam_stack'); p.set(57, 1, -1, 'harbour_case_stack')
    p.set(53, 14, 12, 'harbour_kori', 'south'); p.set(56, 1, 12, 'harbour_case_stack', 'south'); p.set(55, 1, 12, 'harbour_cart', 'south')
    # below: cans in rows, the hoist that lifts them, the saw, blocks waiting, a heap swept to the wall
    p.box(50, 1, Z, 53, 3, Z, None); [p.door(x, 1, Z, 'garage', 'south') for x in range(50, 54)]; [p.set(x, 4, 12, 'harbour_shutter_box', 'south') for x in range(50, 54)]
    for z in (2, 3, 4, 5): p.set(49, 1, z, 'harbour_icecans', 'east'); p.set(50, 1, z, 'harbour_icecans', 'east')
    for z in range(1, Z): p.set(51, 7, z, 'harbour_hoist_trolley' if z == 4 else 'harbour_hoist_rail')
    p.set(51, 6, 4, 'harbour_line_hook', 'y'); p.set(53, 1, 4, 'harbour_icesaw', 'west'); p.set(56, 1, 2, 'harbour_iceblock', 'west'); p.set(56, 1, 3, 'harbour_iceblock', 'west'); p.set(56, 2, 2, 'harbour_iceblock', 'west'); p.set(55, 1, 2, 'harbour_iceblock', 'west')
    p.box(55, 1, 7, 56, 1, 9, 'harbour_ice'); p.box(56, 2, 7, 56, 2, 8, 'harbour_ice'); p.set(56, 2, 9, 'harbour_ice_slab', half='bottom'); p.set(55, 2, 8, 'harbour_ice_slab', half='bottom'); p.set(54, 1, 8, 'harbour_ice_slab', half='bottom'); p.set(49, 1, 8, 'harbour_boots', 'east'); p.set(49, 2, 7, 'harbour_hose', 'east') if False else p.set(49, 1, 7, 'harbour_hose', 'east')
    for x, z in ((50, 9), (54, 9), (54, 2), (54, 5)): p.set(x, 7, z, 'strip_light', 'east')
    for z in (1, 10): p.box(49, 1, z, 49, 7, z, 'harbour_frostpipe') if z == 1 else None
    # over it: two compressors, their pipes, the board that runs them
    p.set(52, 9, 3, 'harbour_chiller'); p.set(52, 9, 7, 'harbour_chiller'); [p.box(x, 9, 1, x, 11, 1, 'harbour_frostpipe') for x in (49, 50)]; p.box(49, 11, 2, 49, 11, 9, 'harbour_frostpipe_flat', 'east'); p.set(56, 9, 4, 'tool_wall', 'west') if False else None
    p.set(56, 9, 5, 'parts', 'west'); p.set(56, 9, 6, 'parts', 'west'); p.set(55, 9, 10, 'workbench'); p.set(54, 9, 10, 'tool_chest'); p.set(55, 10, 10, 'tool_wall'); p.set(53, 11, 5, 'strip_light', 'east'); p.set(53, 11, 9, 'strip_light', 'east'); p.set(52, 11, 1, 'strip_light', 'east')
    # the top: ice to the knees, a screw that draws it to the chute's mouth, a window over the boats
    p.box(52, 13, 1, 56, 13, 5, 'harbour_ice'); p.box(54, 14, 1, 56, 14, 3, 'harbour_ice'); p.box(52, 14, 1, 53, 14, 3, 'harbour_ice_slab', half='bottom'); p.box(52, 13, 6, 55, 13, 6, 'harbour_ice_slab', half='bottom'); p.set(53, 14, 4, 'harbour_ice_slab', half='bottom'); p.set(56, 14, 4, 'harbour_ice_slab', half='bottom'); p.box(56, 13, 1, 56, 15, 5, 'harbour_ice_slab', half='bottom') if False else None
    for z in (2, 3, 4, 5, 6): p.set(50, 13, z, 'harbour_auger', 'east')
    p.box(50, 13, Z, 50, 14, Z, None); p.set(50, 14, Z, 'harbour_strips', 'south'); p.win(53, 14, 54, 15, Z, 'south', frame='dark')
    for x, z in ((51, 4), (54, 8), (50, 9)): p.set(x, 15, z, 'harbour_coldlamp', 'east')
    p.set(56, 13, 9, 'harbour_boots', 'west'); p.set(55, 13, 10, 'cone') if False else None
    # doors onto the stair at every floor; the roof: tanks, a cooling tower, a rail with a gap at the stair and one by the chute
    p.set(57, 5, 5, 'harbour_icepanel'); p.door(57, 9, 8, 'steeldoor', 'east'); p.door(57, 13, 3, 'steeldoor', 'east')
    p.put(zigzag(4), B, 0, 8, 3)
    for x in range(A, B + 1): p.set(x, 17, 0, 'parapet', 'south'); p.set(x, 17, Z, 'parapet')
    for z in range(1, Z): p.set(A, 17, z, 'parapet', 'east'); z not in (5, 8) and p.set(B, 17, z, 'parapet', 'west')
    p.box(49, 17, 2, 51, 17, 4, 'girder'); p.box(49, 18, 2, 51, 19, 4, 'tank'); p.set(54, 17, 3, 'unit'); p.set(55, 17, 3, 'unit'); p.set(54, 17, 9, 'vent'); p.set(52, 17, 9, 'duct_run', 'east'); p.set(50, 17, 8, 'aerial')
    p.check((0, 8, 12), [(52, 4, 6), (54, 10, 5)], [((52, 1, 7), (50, 1, 0))]); return p
def chute(p):
    """From the plant's top floor to over the squid boat's hold: down one in two, on a pair of steel legs at the quay's edge."""
    for k in range(22): p.set(50, 12 - k // 2, 12 + k, 'harbour_chute_hi' if k % 2 == 0 else 'harbour_chute_lo', 'south'); k % 2 and p.set(50, 11 - k // 2, 12 + k, 'harbour_rafter')
    p.set(50, 1, 34, 'harbour_chute_end'); p.set(50, 2, 34, None)
    for x in (49, 51): p.set(x, 1, 31, 'harbour_column_foot'); p.set(x, 2, 31, 'harbour_column'); p.set(x, 3, 31, 'harbour_column')
    p.set(50, 2, 31, 'harbour_beam', 'east')

# ---- the container yard
def yard(p):
    """Two rows by three of stacks, three wide lanes between, and lanes stopped with boxes you go through. In the middle, four boxes that only look like four."""
    X0, X1 = 62, W
    for x in range(X0, X1 + 1):
        for z in (2, 30): p.set(x, 1, z, 'harbour_crane_rail') if x not in GATE else None
    p.box(X0 - 0, 0, 1, X1, 0, 32, 'harbour_quay')
    # the fence: mesh on a footing; its gate on the street stands open a body's width
    for x in range(X0, X1 + 1):
        if x not in GATE: p.set(x, 1, 0, 'harbour_dado'); p.set(x, 2, 0, 'harbour_fence'); p.set(x, 3, 0, 'harbour_fence_top')
    for z in range(1, 28): p.set(X0 - 1, 1, z, 'harbour_dado'); p.set(X0 - 1, 2, z, 'harbour_fence', 'east'); p.set(X0 - 1, 3, z, 'harbour_fence_top', 'east')
    p.box(X0 - 1, 1, 0, X0 - 1, 3, 0, 'harbour_dado'); p.set(66, 2, -1, 'harbour_sign_yard'); p.set(82, 1, -1, 'harbour_note_keep'); p.set(76, 1, -1, 'cone')
    for x in (GATE[0] - 1, GATE[-1] + 1): p.box(x, 1, 0, x, 3, 0, 'harbour_dado'); p.set(x, 4, 0, 'harbour_work_light') if False else None
    c = lambda *a, **k: container(p, *a, **k)
    # the bottom of it. (cols 65, 71 | lane 77..79 | 80, 86; rows 5, 8 | lane 11..13 | 14, 17 | lane 20..22 | 23, 26)
    c(65, 1, 5, 12, 'red', doors='w', mark='kairo'); c(65, 1, 8, 12, 'blue', open='w', mark='hoshio'); c(80, 1, 5, 6, 'green', doors='w'); c(86, 1, 5, 6, 'grey', doors='e', mark='setoumi'); c(80, 1, 8, 12, 'ochre', open='we', mark='nagi')
    c(80, 1, 14, 12, 'red', open='w', mark='kairo'); c(80, 1, 17, 6, 'grey', doors='w', mark='setoumi'); c(86, 1, 17, 6, 'blue', doors='e')
    c(65, 1, 23, 6, 'green', doors='w'); c(71, 1, 23, 6, 'ochre', open='e', mark='nagi'); c(65, 1, 26, 12, 'grey', doors='w', mark='setoumi'); c(80, 1, 23, 12, 'green', open='w', mark='towa'); c(80, 1, 26, 6, 'red', doors='w'); c(86, 1, 26, 6, 'blue', doors='e', mark='hoshio')
    # boxes set down in the lanes
    c(65, 1, 11, 6, 'ochre', open='we'); c(77, 1, 14, 6, 'blue', way='z', open='ns'); c(77, 1, 23, 6, 'red', way='z', open='ns'); c(83, 1, 20, 6, 'ochre', open='we')
    # the ones on top
    c(71, 4, 5, 6, 'grey', doors='e', mark='setoumi'); c(65, 4, 8, 6, 'green', doors='w'); c(71, 4, 8, 6, 'red', open='e'); c(71, 7, 5, 6, 'blue', doors='w')
    c(80, 4, 5, 12, 'blue', doors='w', mark='hoshio'); c(86, 7, 5, 6, 'red', doors='w', mark='kairo'); c(86, 10, 5, 6, 'ochre', doors='w', mark='nagi'); c(86, 4, 8, 6, 'green', doors='e'); c(80, 7, 5, 6, 'green', doors='w')
    c(80, 4, 14, 6, 'green', open='w', mark='towa'); c(86, 4, 14, 6, 'ochre', doors='e'); c(86, 4, 17, 6, 'red', doors='w', mark='kairo'); c(86, 7, 15, 6, 'grey', doors='w', mark='setoumi')
    c(65, 4, 26, 6, 'blue', doors='w'); c(71, 4, 24, 6, 'red', doors='e', mark='kairo'); c(80, 4, 25, 12, 'grey', doors='w', mark='setoumi'); c(86, 7, 25, 6, 'green', doors='e', mark='towa')
    c(77, 4, 8, 6, 'grey', way='z', open='ns') # (across the lane, one box to the next)
    den(p, c)
    # ways cut in their sides, and hatches
    hole(p, 74, 1, 10); hole(p, 74, 1, 11) if (74, 1, 11) in p.at else None
    hole(p, 82, 1, 10); hole(p, 90, 1, 14); hole(p, 88, 1, 23); hole(p, 73, 1, 23)
    p.set(75, 3, 9, None); p.set(75, 4, 9, None)              # up out of the blue box into the red one over it
    for x, y, z in ((70, 2, 9), (75, 5, 9), (84, 2, 9), (89, 2, 9), (84, 2, 15), (89, 2, 15), (84, 2, 24), (88, 2, 24), (74, 2, 24), (68, 2, 12), (86, 2, 21), (82, 5, 15)): p.set(x, y, z, 'harbour_led')
    for x, y, z in ((78, 2, 17), (78, 2, 26), (78, 5, 11)): p.set(x, y, z, 'harbour_led', 'east')
    # what's left about
    for x, z, n, f in ((63, 6, 'pallet', 'north'), (63, 8, 'pallet_load', 'east'), (63, 21, 'harbour_trap', 'north'), (63, 22, 'harbour_trap', 'north'), (92, 12, 'spool', 'east'), (92, 21, 'drum', 'north'), (91, 21, 'drum', 'north'), (72, 12, 'pallet_load', 'north'), (75, 21, 'crate_stack', 'west'), (70, 21, 'cone', 'north'), (64, 31, 'harbour_forklift', 'east'), (94, 3, 'skip', 'west'), (94, 5, 'skip', 'west'), (81, 12, 'harbour_cat', 'west')): p.set(x, 1, z, n, f)
GATE = range(77, 81)
def den(p, c):
    """Rows 14 and 17, columns 65 and 71, two high: eight boxes from outside. Inside there's one room, ten by four and five high: somebody's cut the walls out, run a light in, and dragged down a sofa."""
    for y in (1, 4):
        for z, a, b in ((14, 'grey', 'green'), (17, 'blue', 'ochre')) if y == 1 else ((14, 'red', 'blue'), (17, 'green', 'grey')): c(65, y, z, 6, a, doors='w', mark=('towa' if y == 4 and z == 17 else None)); c(71, y, z, 6, b, doors='e')
    p.box(66, 1, 15, 75, 5, 18, None); p.box(66, 0, 15, 75, 0, 18, 'harbour_ply')
    c(71, 7, 14, 6, 'ochre', open='w', ply=False); p.set(75, 6, 15, None); p.box(71, 6, 15, 74, 6, 15, 'harbour_ply')      # the box on top: its doors ajar, and a hole in its floor
    p.set(75, 1, 15, 'play_mat'); p.set(75, 1, 16, 'play_mat')
    p.door(65, 1, 18, 'steeldoor', 'west') # (the way they carry things in, round the back between the boxes and the fence)
    p.at.pop((64, 2, 18), None); p.set(64, 2, 18, None)
    p.set(66, 1, 15, 'sofa', 'east'); p.set(66, 1, 16, 'sofa', 'east'); p.set(68, 1, 15, 'crate_stack'); p.set(66, 1, 17, 'crate'); p.set(67, 3, 15, 'harbour_spray', 'south') if False else None
    p.set(70, 3, 15, 'harbour_spray', 'south'); p.set(72, 1, 18, 'tyres'); p.set(73, 1, 18, 'tyres'); p.set(74, 1, 18, 'harbour_case_stack'); p.set(75, 1, 18, 'bench', 'west') if False else p.set(75, 1, 18, 'crate_y')
    p.set(71, 5, 16, 'harbour_line_hook', 'y'); p.set(71, 4, 16, 'line_chain', 'y'); p.set(71, 3, 16, 'harbour_line_bag', 'y'); p.set(71, 2, 16, 'harbour_line_bag', 'y')
    for x, z in ((68, 17), (73, 17), (74, 15)): p.set(x, 5, z, 'harbour_work_light')
    p.set(69, 1, 18, 'tv') if False else None; p.set(68, 1, 18, 'fridge_home', 'north'); p.set(70, 1, 18, 'harbour_case', 'north')

# ---- the crane
def crane(p):
    """It straddles the yard on four legs and reaches out over the barge: two girders with a trolley between them, a box on its hook left hanging, the cab slung under, a walk with a rail all along it."""
    C = 'harbour_crane'; P = 'harbour_crane_pale'
    for x in (68, 88):
        for z in (2, 30):
            for a in (-1, 1): p.set(x + a, 1, z, 'harbour_bogie')
            p.set(x, 1, z, C); p.box(x - 1, 2, z, x + 1, 2, z, C); p.box(x, 3, z, x, 18, z, C); p.box(x, 13, z, x, 14, z, P)
        p.box(x, 19, 2, x, 19, 30, C); p.box(x, 15, 3, x, 15, 29, 'harbour_beam') # (a tie from leg to leg)
    for z in (2, 30): p.box(68, 19, z, 88, 19, z, C)
    for x in (77, 79):
        for z in range(0, 48): p.set(x, 20, z, P if z // 6 % 2 else C)
    p.box(77, 20, 0, 79, 20, 0, C); p.box(77, 20, 47, 79, 20, 47, C)
    for z in range(1, 47): p.set(76, 20, z, 'grate'); p.set(76, 21, z, 'rail_steel', 'east'); (z % 6 == 0) and p.set(76, 19, z, 'post_steel') if False else None
    # its engine house, on the shore end; the trolley; four falls of wire, and the box they've got hold of
    p.box(77, 21, 2, 79, 23, 6, P); p.box(77, 24, 2, 79, 24, 6, 'harbour_plate_slab', half='bottom'); [p.set(80, 22, z, 'harbour_louvre', 'east') for z in (3, 5)]; p.set(78, 22, 1, 'harbour_sign_crane'); p.set(78, 22, 7, 'vent', 'south')
    p.set(78, 21, 40, 'harbour_trolley')
    for y in range(12, 21): p.set(78, y, 40, 'line_cable', 'y')
    p.set(78, 11, 40, 'harbour_spreader'); container(p, 75, 8, 39, 6, 'red', doors='we', mark='kairo')
    # the cab: glass on three sides, hung from the east girder
    p.box(80, 16, 32, 83, 16, 35, 'harbour_plate'); p.box(80, 19, 32, 83, 19, 35, P)
    for y in (17, 18):
        for x in range(80, 84): p.set(x, y, 35, 'harbour_cab_win', 'south'); p.set(x, y, 32, P)
        for z in (33, 34): p.set(83, y, z, 'harbour_cab_win', 'east'); p.set(80, y, z, 'harbour_cab_win', 'west')
    p.set(81, 17, 34, 'harbour_cab_seat', 'south'); p.set(82, 18, 33, 'harbour_led'); p.set(80, 20, 32, C); p.set(80, 20, 34, 'grate'); p.set(80, 20, 33, 'grate')
    # up a leg: a ladder from its foot to the girder
    for y in range(3, 20): p.set(69, y, 2, 'harbour_ladder_z', 'y')

# ---- the barge under it
def barge(p):
    p.box(70, -2, 35, 92, -1, 45, 'harbour_plate'); p.box(70, 0, 35, 92, 0, 45, 'harbour_plate')
    c = lambda *a, **k: container(p, *a, **k)
    c(83, 1, 36, 6, 'blue', doors='w', mark='hoshio'); c(83, 1, 39, 6, 'ochre', open='w', mark='nagi'); c(83, 4, 36, 6, 'green', doors='w', mark='towa')
    p.set(87, 2, 40, 'harbour_led')
    for x, z in ((71, 36), (71, 44), (91, 36), (91, 44)): p.set(x, 1, z, 'harbour_bollard')
    p.set(72, 1, 37, 'harbour_winch', 'east'); p.set(72, 1, 43, 'harbour_winch', 'east'); p.set(91, 1, 40, 'harbour_lifering', 'east'); p.set(80, 1, 44, 'spool', 'east'); p.set(90, 1, 42, 'drum')
    for x in range(72, 91, 4): p.set(x, 0, 34, 'harbour_fender', 'north'); p.set(x, 0, 46, 'harbour_fender', 'south')
    for x in (75, 76): p.set(x, 0, 34, 'harbour_plate_slab', half='top'); p.set(x, 1, 34, 'harbour_plate_slab', half='bottom') if False else None

# ---- boats
def boat(name, L, half, tag, bow):
    """A hull `L` long, its stem at x 0 and its middle at z 0; deck at y -1, so you stand at y 0; round it a bulwark to the height of the quay."""
    p = Plan(name); J = half
    for l in range(3):
        for i in range(bow):
            have = {j for j in range(-J, J + 1) if f'harbour_bow_{tag}_{i}_{j}_{l}'.replace('-', 'm') in kit.BLOCKS}
            for j in range(-J, J + 1):
                n = f'harbour_bow_{tag}_{i}_{j}_{l}'.replace('-', 'm')
                if j in have: p.set(i, l - 2, j, n)
                elif l < 2 and (i > 1 or have) and (not have or min(have) < j < max(have)): p.set(i, l - 2, j, ('harbour_hull_low', 'harbour_hull')[l])
        for i in range(bow, L):
            for j in range(-J, J + 1):
                if l < 2: p.set(i, l - 2, j, ('harbour_hull_low', 'harbour_hull')[l])
                elif abs(j) == J: p.set(i, 0, j, 'harbour_bulwark', 'north' if j < 0 else 'south')
                elif i == L - 1: p.set(i, 0, j, 'harbour_bulwark', 'east')
    return p
def squid():
    """The Dai-hachi Shiomi Maru, twenty-four long: reels down both rails, a wheelhouse amidships, her lamps strung in two rows from mast to mast."""
    p = boat('harbour_squid', 24, 3, 'a', 7)
    for f, z in (('north', -4), ('south', 4)): p.set(8, -1, z, 'harbour_sign_boat', f)
    # the wheelhouse: glass all round, a wheel, two screens, a chair
    for y in (0, 1):
        for i in range(10, 15):
            for j in range(-2, 3):
                if i in (10, 14) or abs(j) == 2: p.set(i, y, j, 'harbour_cabin' if y == 0 or (i in (10, 14) and abs(j) == 2) else 'harbour_cabin_win', 'west' if i == 10 else 'east' if i == 14 else 'north' if j < 0 else 'south')
    p.box(9, 2, -2, 14, 2, 2, 'harbour_cabin_slab', half='bottom'); p.box(10, 2, -2, 14, 2, 2, 'harbour_cabin'); p.door(14, 0, 0, 'steeldoor', 'east'); p.set(11, 0, 0, 'harbour_helm', 'east'); p.set(12, 0, 0, 'chair', 'west'); p.set(12, 0, -1, 'harbour_radio', 'south'); p.set(13, 1, 0, 'harbour_led', 'east')
    p.set(11, 3, 0, 'harbour_radar', 'west'); p.set(13, 3, -1, 'harbour_rack_float'); p.set(13, 3, 1, 'harbour_foam_stack')
    for j in (-2, 2): p.set(12, 3, j, 'rail_steel', 'south' if j < 0 else 'north'); p.set(11, 3, j, 'rail_steel', 'south' if j < 0 else 'north'); p.set(13, 3, j, 'rail_steel', 'south' if j < 0 else 'north')
    # masts with arms, and the lamps between them
    for i, top in ((6, 7), (12, 7), (20, 7)):
        p.box(i, 3 if i == 12 else 0, 0, i, top, 0, 'bar_steel', 'y')
        for j in (-2, -1, 1, 2): p.set(i, 5, j, 'bar_steel', 'z')
    for a, b in ((7, 11), (13, 19)):
        for i in range(a, b + 1): p.set(i, 5, -2, 'harbour_bulbs', 'x'); p.set(i, 5, 2, 'harbour_bulbs', 'x')
        for i in range(a, b + 1): p.set(i, 7, 0, 'harbour_flags', 'x')
    # the deck: reels along both rails, the hold open under the chute with a sheet drawn over it, cases, floats
    for i in (8, 21): p.set(i, 0, -2, 'harbour_jigger'); p.set(i, 0, 2, 'harbour_jigger', 'south')
    for i in (16, 17, 18):
        for j in (-1, 0, 1): p.set(i, 0, j, 'play_mat')
    p.set(16, 0, 2, 'harbour_case_stack', 'south'); p.set(17, 0, 2, 'harbour_foam_ika', 'south'); p.set(15, 0, -2, 'harbour_foam_stack'); p.set(22, 0, 0, 'harbour_netpile'); p.set(3, 0, 0, 'harbour_winch', 'east'); p.set(22, 0, 1, 'harbour_buoy') if False else None
    p.set(22, 0, -2, 'harbour_lifering', 'west'); p.set(1, 0, 0, 'harbour_gull', 'west') if False else None
    return p
def netter():
    """The little one: a doghouse, a hauler, a net in a heap."""
    p = boat('harbour_netter', 14, 2, 'b', 5)
    for j in (-1, 0, 1): p.set(6, 0, j, 'harbour_cabin'); p.set(6, 1, j, 'harbour_cabin_win', 'west'); p.set(8, 0, j, 'harbour_cabin') if j else None; p.set(8, 1, j, 'harbour_cabin_win', 'east') if j else None
    for j in (-1, 1): p.set(7, 0, j, 'harbour_cabin'); p.set(7, 1, j, 'harbour_cabin_win', 'north' if j < 0 else 'south')
    p.box(5, 2, -1, 8, 2, 1, 'harbour_cabin_slab', half='bottom'); p.set(7, 1, 0, 'harbour_led', 'east'); p.set(7, 3, 0, 'harbour_radar', 'west'); p.set(7, 2, 0, 'harbour_cabin')
    p.set(10, 0, 0, 'harbour_netpile'); p.set(11, 0, 0, 'harbour_netpile', 'east'); p.set(9, 0, 1, 'harbour_case_stack', 'south'); p.set(12, 0, 0, 'harbour_winch', 'east')
    for j in (-1, 1): p.box(12, 0, j, 12, 4, j, 'bar_steel', 'y')
    p.set(12, 5, 0, 'bar_steel', 'z'); p.set(12, 5, -1, 'bar_steel', 'z'); p.set(12, 5, 1, 'bar_steel', 'z'); p.set(11, 0, 1, 'harbour_buoy') if False else None
    return p

# ---- what floats
def water(p):
    # the jetty: a plate down to it from the quay, planks on drums
    p.box(58, 0, 34, 60, 0, 34, 'harbour_plate_slab', half='bottom'); p.box(58, -1, 35, 60, -1, 47, 'harbour_pontoon', 'east')
    for z in (37, 42, 47): p.set(58, 0, z, 'harbour_bollard') if z != 42 else None
    p.set(60, 0, 40, 'harbour_lifering', 'east') if False else None; p.set(58, 0, 45, 'harbour_trap'); p.set(58, 0, 44, 'harbour_case'); p.set(60, 0, 47, 'harbour_solar')
    # the fish pen: a square of planks round a net, out in the basin
    for x in range(36, 49):
        for z in range(46, 55):
            if x < 38 or x > 46 or z < 48 or z > 52: p.set(x, -1, z, 'harbour_pontoon', 'east')
    for x, z in ((36, 46), (48, 46), (36, 54), (48, 54)): p.box(x, 0, z, x, 1, z, 'timber_steel'); p.set(x, 2, z, 'harbour_solar')
    p.set(37, 0, 53, 'harbour_case_stack'); p.set(38, 0, 54, 'harbour_foam_stack'); p.set(46, 0, 47, 'harbour_netpile'); p.set(40, 0, 47, 'harbour_buckets')
    for x, z in ((52, 46), (54, 50), (33, 48), (31, 44), (53, 54), (34, 53)): p.set(x, -1, z, 'harbour_buoy')
    # plank boats, tied up where there's room
    for x, z in ((10, 37), (31, 36)): p.row(x, -1, z, 'harbour_skiff_bow harbour_skiff_mid harbour_skiff_stern') if x == 31 else None
    for i, k in enumerate(('bow', 'mid', 'stern')): p.set(11, -1, 38 + i, 'harbour_skiff_' + k, 'east')

# ---- the mole and the light
def mole(p):
    for z in range(34, 56):
        a, b = (3, 9) if z < 46 else (2, 13)
        p.box(a, -3, z, b, -2, z, 'harbour_quay_low'); p.box(a, -1, z, b, 0, z, 'harbour_quay'); p.set(b, 0, z, 'harbour_edge', 'east')
        p.box(a, 1, z, a, 2, z, 'harbour_quay')
    for x in range(10, 14): p.set(x, 0, 46, 'harbour_edge')
    p.box(2, 1, 55, 13, 2, 55, 'harbour_quay')
    # the sea side of it: tetrapods, thrown down anyhow, each a hop from the next
    for x in range(0, 14):
        for z in range(33, 58):
            out = 3 - x if z < 46 else max(2 - x, z - 55 if z > 55 else -9)
            if x >= (3 if z < 46 else 2) and z < 56 or out <= 0: continue
            if (x + z) % 2 == 0: p.set(x, 1 - out + int(1.4 * H(x, z, 5)), z, f'harbour_tetra_{int(2 * H(x, z, 6))}', ('north', 'east', 'south', 'west')[int(4 * H(x, z, 7))])
            y = p.at.get((x, 0, z)) and 0 or -1
            for y in range(-3, 2):
                if p.at.get((x, y, z), ('water',))[0] == 'water' and any(p.at.get((x, k, z), ('',))[0].startswith('harbour_tetra') for k in range(y, 3)): p.set(x, y, z, 'harbour_quay_low' if y < -1 else 'rock')
    lighthouse(p, 8, 51)
    p.set(4, 1, 35, 'harbour_note_waves', 'east') if False else p.set(5, 1, 34, 'harbour_note_waves')
    for z in (37, 43): p.set(9, 1, z, 'harbour_bollard')
    lamp(p, 4, 40); p.set(13, 1, 47, 'harbour_solar'); p.set(9, 1, 40, 'harbour_lifering', 'west')
def lighthouse(p, cx, cz):
    """Seven across and twenty high. Steps let into the wall wind up round an open well with the clockwork's weight hanging in it; over them the watch room, the lens, and a gallery right round."""
    S = lambda dx, y, dz, n, f='north', h=None: p.set(cx + dx, y, cz + dz, n, f, h); T = 'harbour_tower'; F, G = 13, 17 # (the watch room's floor, the gallery's)
    side = lambda dx, dz, r: 'north' if dz == -r else 'south' if dz == r else 'west' if dx == -r else 'east'; corner = {(-1, -1): 'north', (1, -1): 'east', (1, 1): 'south', (-1, 1): 'west'}; rest = dict(north='south', south='north', east='west', west='east')
    for dx in range(-3, 4):
        for dz in range(-3, 4):
            r = max(abs(dx), abs(dz)); S(dx, 0, dz, 'harbour_cobble')
            for y in range(1, G):
                band = '_red' if y in (10, 11, 12) else ''
                if abs(dx) == abs(dz) == 3: S(dx, y, dz, T + band + '_round', corner[(dx // 3, dz // 3)])
                elif r == 3: S(dx, y, dz, T + band)
            if r < 3: S(dx, F, dz, 'harbour_ply')
    for dx in range(-4, 5):
        for dz in range(-4, 5):
            a, b = sorted((abs(dx), abs(dz)))
            if a + b < 8: S(dx, G, dz, 'harbour_plate')
            if b == 4 and a + b < 8: S(dx, G + 1, dz, 'rail_steel_corner' if a == 3 else 'rail_steel', {(1, 1): 'north', (-1, 1): 'east', (-1, -1): 'south', (1, -1): 'west'}[(dx // abs(dx), dz // abs(dz))] if a == 3 else rest[side(dx, dz, 4)])
            if b == 4 and a in (0, 2): S(dx, G - 1, dz, 'harbour_corbel', side(dx, dz, 4))
            if b == 4 and a < 4 and dz != -4 or b == 4 and a == 2: S(dx, 1, dz, 'harbour_quay_slab', 'north', 'bottom') # (its foot)
    # the steps: twelve, each a stone out of the wall, a rail on the side of the well
    way = [(1, -2), (2, -2), (2, -1), (2, 0), (2, 1), (2, 2), (1, 2), (0, 2), (-1, 2), (-2, 2), (-2, 1), (-2, 0), (-2, -1)]
    for k, (dx, dz) in enumerate(way[:-1]):
        nx, nz = way[k + 1]; f = next(q for q, s in STEP.items() if s == (nx - dx, nz - dz)); S(dx, 1 + k, dz, 'harbour_quay_stairs', f, 'bottom')
        if not abs(dx) == abs(dz) == 2 and k not in (0, 10): S(dx, 2 + k, dz, 'rail_steel', side(dx, dz, 2))
        if k > 8: S(dx, F, dz, None)
    for y in range(4, F): S(0, y, 0, 'line_cable', 'y')
    S(0, 3, 0, 'harbour_weight')
    p.door(cx, 1, cz - 3, 'steeldoor'); S(0, 3, -4, 'walllamp'); S(1, 2, -4, 'plate')
    for y, dx, dz in ((5, 3, 0), (8, 0, 3), (7, -3, 0), (F + 2, 3, 0), (F + 2, -3, 0), (F + 2, 0, -3), (F + 2, 0, 3)): S(dx, y, dz, 'harbour_porthole', side(dx, dz, 3))
    S(-2, 3, 0, 'walllamp', 'east'); S(-2, 8, 0, 'walllamp', 'east'); S(2, 8, 0, 'walllamp', 'west'); S(-2, 1, 1, 'harbour_buckets'); S(-2, 1, 0, 'harbour_rack_float', 'east'); S(-2, 1, 2, 'spool')
    for z in (0, 1): S(-2, F + 1, z, 'rail_steel', 'west') if False else S(-1, F + 1, z, 'rail_steel', 'east')
    # the watch room: the log on its desk under the window, books, floats; three steps on up
    for k, (dx, dz) in enumerate(((1, 0), (1, 1), (0, 1))): S(dx, F + 1 + k, dz, 'harbour_quay_stairs', ('south', 'west', 'west')[k], 'bottom'); S(dx, G, dz, None); [S(dx, y, dz, 'harbour_quay') for y in range(F + 1, F + 1 + k)]
    S(0, F + 1, -2, 'desk', 'south'); S(0, F + 1, -1, 'chair', 'north'); S(2, F + 1, -2, 'bookcase', 'west'); S(-2, F + 1, -2, 'harbour_rack_float'); S(-1, G - 1, -1, 'pendant'); S(2, F + 1, 2, 'plant_1')
    # the lantern: glass on four sides, the lens in the middle of it, a way out on the west; its roof, in four quarters
    for dx in range(-2, 3):
        for dz in range(-2, 3):
            r = max(abs(dx), abs(dz))
            for y in (G + 1, G + 2):
                if abs(dx) == abs(dz) == 2: S(dx, y, dz, 'harbour_lantern_post')
                elif r == 2 and (dx, dz) != (-2, 0): S(dx, y, dz, 'harbour_lantern_glass', side(dx, dz, 2))
            if abs(dx) != 1 or abs(dz) != 1: S(dx, G + 3, dz, 'harbour_soffit')
    S(0, G + 1, 0, 'harbour_lens'); [S(a, G + 3, b, 'harbour_dome', f) for (a, b), f in corner.items()]; S(0, G + 4, 0, 'harbour_vane'); S(0, G + 3, 0, 'harbour_tower_red')

# ---- the diner on its posts
def diner():
    """Shiosai: a counter and three tables under a red awning, a room of mats upstairs with its windows on the sea, a deck round three sides."""
    p = Plan('harbour_diner'); p.real = True; A, B, F, Z = 15, 27, 36, 44
    p.box(12, 0, 34, 30, 0, 49, 'deck')
    for x in (12, 16, 21, 26, 30):
        for z in (35, 39, 44, 49): p.box(x, -3, z, x, -1, z, 'pillar')
    p.walls(A, 1, F, B, 4, Z, 'plaster_cream'); p.box(A, 1, F, B, 1, F, 'dado_plaster_cream')
    for x in range(A, B + 1): p.set(x, 1, Z, 'dado_plaster_cream', 'south'); p.set(x, 4, F, 'beam_plaster_cream'); p.set(x, 4, Z, 'beam_plaster_cream', 'south')
    for z in range(F, Z + 1): p.set(A, 1, z, 'dado_plaster_cream', 'west'); p.set(B, 1, z, 'dado_plaster_cream', 'east'); p.set(A, 4, z, 'beam_plaster_cream', 'west'); p.set(B, 4, z, 'beam_plaster_cream', 'east')
    for x in (A, B):
        for z in (F, Z): p.box(x, 1, z, x, 4, z, 'wood_charred')
    for z in (F, Z): p.box(21 if z == F else 24, 1, z, 21 if z == F else 24, 4, z, 'wood_charred')
    # the front: two shop windows, the lattice door between, the awning, the board over it, lanterns
    glass = lambda xs, z, f: [p.set(x, y, z, ('shop_glass_foot', 'shop_glass', 'shop_glass_top')[y - 1], f) for x in xs for y in (1, 2, 3)]
    glass((16, 17, 18), F, 'north'); glass((23, 24, 25, 26), F, 'north'); p.box(19, 1, F, 20, 3, F, None); p.box(22, 1, F, 22, 3, F, 'wood_charred')
    p.door(19, 1, F, 'slide_wood'); p.door(20, 1, F, 'slide_wood', side='right'); p.row(19, 3, F, 'timber_beam timber_beam'); p.set(19, 3, F - 1, 'noren')
    for x in range(A, B + 1): p.set(x, 4, F - 1, 'play_awning' if 22 < x < 27 else 'awning')
    p.box(A, 5, F, B, 5, F, 'wood_amber'); p.set(18, 5, F - 1, 'harbour_sign_diner'); p.set(21, 5, F - 1, 'harbour_sign_diner') if False else None
    # the south side, all glass, with a door out to the deck
    glass((16, 17, 18, 19), Z, 'south'); glass((22, 23), Z, 'south'); p.box(20, 1, Z, 21, 3, Z, None); p.door(20, 1, Z, 'slide_glass', 'south'); p.door(21, 1, Z, 'slide_glass', 'south', side='right'); p.row(20, 3, Z, 'shop_glass_top shop_glass_top', 'south')
    # inside: the cook's side to the west, six stools, three tables, everything they do on strips of paper
    p.box(16, 0, 37, 26, 0, 43, 'deck'); p.box(16, 0, 37, 17, 0, 43, 'floor_shop')
    for z in range(38, 43): p.set(18, 1, z, 'counter', 'east'); p.set(19, 1, z, 'stool')
    for z, n in ((37, 'fridge_home'), (38, 'sink'), (39, 'kitchen'), (40, 'stove'), (41, 'stove'), (42, 'kitchen'), (43, 'fridge_home')): p.set(16, 1, z, n, 'east')
    p.set(16, 3, 40, 'hood', 'east'); p.set(16, 3, 41, 'hood', 'east'); p.set(16, 2, 38, 'harbour_menu', 'east') if False else None; p.set(18, 2, 38, 'trays', 'east'); p.set(18, 2, 42, 'harbour_koriflag', 'east') if False else None
    for x, z in ((22, 38), (22, 41), (24, 41)): p.set(x, 1, z, 'harbour_teishoku' if x == 22 and z == 41 else 'harbour_table');
    for x, z, f in ((22, 37, 'south'), (22, 39, 'north'), (22, 40, 'south'), (22, 42, 'north'), (24, 40, 'south'), (24, 42, 'north')): p.set(x, 1, z, 'harbour_seat', f)
    p.box(4 + 20, 1, 37, 24, 1, 37, 'plant_1')
    for x, z in ((17, 39), (20, 38), (20, 42), (23, 39), (23, 42)): p.set(x, 3, z, 'harbour_floatlamp')
    # upstairs: the steps along the east wall, boxed in below; five mats by six, two low tables
    for x in range(A, B + 1): p.box(x, 4, F + 1, x, 4, Z - 1, 'deck')
    for z in range(F, Z + 1): [p.set(x, 4, z, p.at[(x, 4, z)][0], p.at[(x, 4, z)][1]) for x in (A, B)]
    p.stair(26, 1, 39, 'south', 4, 'deck', under='wood_amber'); p.box(26, 4, 39, 26, 4, 41, None); p.set(26, 4, 42, 'deck_stairs', 'south', 'bottom')
    p.box(25, 1, 39, 25, 3, 42, None); [p.box(25, 1, z, 25, min(3, 1 + z - 39), z, 'wood_amber') for z in (40, 41, 42)]
    u = 5; p.walls(19, u, 38, B, u + 2, Z, 'plaster_cream'); p.box(20, 4, 39, 25, 4, 43, 'tatami')
    for x in range(19, B + 1): p.set(x, u + 2, 38, 'beam_plaster_cream'); p.set(x, u + 2, Z, 'beam_plaster_cream', 'south'); p.set(x, u, 38, 'dado_plaster_cream'); p.set(x, u, Z, 'dado_plaster_cream', 'south')
    for z in range(38, Z + 1): p.set(19, u + 2, z, 'beam_plaster_cream', 'west'); p.set(B, u + 2, z, 'beam_plaster_cream', 'east'); p.set(19, u, z, 'dado_plaster_cream', 'west'); p.set(B, u, z, 'dado_plaster_cream', 'east')
    for x in (19, B):
        for z in (38, Z): p.box(x, u, z, x, u + 2, z, 'wood_charred')
    for a in (20, 24): p.win(a, u + 1, a + 1, u + 2, Z, 'south', frame='brown'); p.win(a, u + 1, a + 1, u + 2, 38, frame='brown')
    p.win(40, u + 1, 41, u + 2, B, 'east', frame='brown'); p.door(19, u, 41, 'slide_glass', 'west'); p.set(19, u + 2, 41, 'timber_beam', 'west'); p.set(19, u + 2, 41, 'plaster_cream')
    for x, z in ((21, 41), (23, 41)): p.set(x, u, z, 'kotatsu'); p.set(x, u, z - 1, 'cushion'); p.set(x, u, z + 1, 'cushion')
    for z in (39, 40, 41): p.set(25, u, z, 'rail_wood', 'east')
    p.set(22, u + 2, 41, 'lantern_white'); p.set(25, u + 2, 43, 'lantern_white'); p.set(20, u + 1, 39, 'scroll', 'south'); p.set(24, u, 39, 'harbour_rack_float', 'south'); p.set(20, u, 43, 'cushion') if False else None
    p.box(19, 8, 38, B, 8, Z, 'wood_amber'); p.gable(19, B, 38, Z, 8, 'grey', over=1, wall='plaster_cream', side=1)
    # the flat roof before it: planks, a low rail, washing-up drying, somewhere for the cook to smoke
    for x in range(A, 19): p.box(x, 4, F, x, 4, Z, 'deck')
    for x in range(A, 19): p.set(x, 4, F, 'beam_plaster_cream'); p.set(x, 4, Z, 'beam_plaster_cream', 'south'); p.set(x, 5, Z, 'rail_wood')
    for z in range(F + 1, Z): p.set(A, 5, z, 'rail_wood', 'west') if z not in (39, 40) else None
    p.set(17, 5, 43, 'bench'); p.set(16, 5, 38, 'vent'); p.set(16, 5, 42, 'plant_2'); p.set(18, 5, 37, 'unit') if False else None; [p.set(x, 5, 37, 'coping_dark') for x in range(19, B + 1)] if False else None
    p.box(19, 5, F + 1, B, 5, F + 1, None); p.set(27, 5, 37, 'unit')
    # the deck: tables under parasols, a rail with ways through it, lamps on strings from post to post
    gap = {(20, 49), (21, 49), (30, 46), (30, 47), (12, 41), (12, 42)}
    for x in range(12, 31): (x, 49) not in gap and p.set(x, 1, 49, 'rail_wood')
    for z in range(36, 49): (30, z) not in gap and p.set(30, 1, z, 'rail_wood', 'east'); (12, z) not in gap and p.set(12, 1, z, 'rail_wood', 'east')
    for x, z in ((15, 47), (25, 47)): p.set(x, 1, z, 'harbour_table'); p.set(x, 2, z, 'harbour_parasol'); p.set(x - 1, 1, z, 'harbour_seat', 'east'); p.set(x + 1, 1, z, 'harbour_seat', 'west')
    for x in (12, 18, 24, 30): p.box(x, 1, 49, x, 4, 49, 'timber')
    for a in (13, 19, 25):
        for x in range(a, a + 5): p.set(x, 4, 49, 'harbour_string', 'x')
    p.set(29, 1, 38, 'harbour_dryrack', 'east'); p.set(29, 1, 39, 'harbour_dryrack', 'east'); p.set(29, 1, 43, 'crate_stack', 'west'); p.set(13, 1, 37, 'crate_stack', 'east'); p.set(13, 1, 38, 'crate_y', 'east'); p.set(13, 1, 43, 'aircon', 'west') if False else p.set(14, 1, 43, 'aircon', 'west'); p.set(28, 1, 41, 'harbour_cat_black', 'east')
    for z in (39, 42): p.set(14, 3, z, 'walllamp', 'west'); p.set(28, 3, z, 'walllamp', 'east')
    for x in (17, 23): p.set(x, 3, 45, 'walllamp', 'south')
    # by the door: the board, pots, a flag, somewhere to wait
    p.set(18, 1, 35, 'menu_board'); p.set(21, 1, 35, 'hydrangea'); p.set(22, 1, 35, 'plant_1'); p.set(15, 1, 35, 'plant_2'); p.set(27, 1, 35, 'harbour_nobori_meshi'); p.set(24, 1, 35, 'bench'); p.set(25, 1, 35, 'bench'); p.set(16, 1, 35, 'azalea'); [p.set(x, 3, 35, 'lantern') for x in (18, 22)]
    p.check((0, 4), [(22, 2, 39), (17, 2, 40), (22, 6, 40)], [((20, 1, 34), (22, 5, 40)), ((20, 1, 34), (20, 1, 46)), ((20, 1, 34), (17, 5, 40))]); return p

# ---- the tackle shop. (Laid out facing the street, and turned to face the water)
def tackle():
    p = Plan('harbour_tackle'); p.real = True; X, Z = 6, 7
    p.box(0, 0, 0, X, 0, Z, 'deck'); p.walls(0, 1, 0, X, 4, Z, 'wood_amber'); [p.box(x, 1, z, x, 4, z, 'wood_charred') for x in (0, X) for z in (0, Z)]
    for x in (1, 2, 5): [p.set(x, y, 0, ('shop_glass_foot', 'shop_glass', 'shop_glass_top')[y - 1]) for y in (1, 2, 3)]
    p.box(3, 1, 0, 4, 3, 0, None); p.door(3, 1, 0, 'autodoor'); p.door(4, 1, 0, 'autodoor', side='right'); p.row(3, 3, 0, 'shop_glass_top shop_glass_top')
    p.set(3, 4, -1, 'harbour_sign_tackle'); p.box(1, 4, 1, X - 1, 4, Z - 1, 'panel_cream'); p.box(0, 5, 0, X, 5, Z, 'panel_cream')
    for x in range(-1, X + 2): p.set(x, 5, -1, 'roof_eave_teal'); 0 <= x <= X and p.set(x, 5, 0, 'roof_hi_teal'); 0 <= x <= X and p.set(x, 6, 1, 'coping_dark', 'east')
    for x in (0, X): [p.set(x, 6, z, 'coping_dark') for z in range(2, Z)]
    for x in range(0, X + 1): p.set(x, 6, Z, 'coping_dark', 'east')
    for z in (2, 3, 4): p.set(1, 1, z, 'harbour_rods', 'east')
    for z in (2, 3, 4, 5): p.set(5, 1, z, 'shelf', 'west') if z % 2 else p.set(5, 1, z, 'harbour_lures', 'west'); p.set(5, 2, z, 'harbour_lures', 'west')
    p.row(1, 1, 6, 'harbour_freezer harbour_freezer'); p.set(3, 1, 6, 'harbour_rack_float') if False else None; p.set(3, 2, 6, 'harbour_lures'); p.set(2, 2, 6, 'harbour_lures'); p.set(1, 2, 6, 'harbour_lures'); p.set(4, 1, 5, 'counter', 'west') if False else p.set(3, 1, 4, 'counter'); p.set(2, 1, 4, None); p.set(4, 1, 4, 'counter'); p.set(4, 2, 4, 'till', 'south')
    p.set(3, 3, 2, 'strip_light', 'east'); p.set(3, 3, 5, 'strip_light', 'east'); p.set(3, 6, 5, 'unit'); p.set(5, 6, 4, 'vent') if False else None
    p.set(1, 1, -1, 'harbour_nobori_esa'); p.set(5, 1, -1, 'harbour_buckets'); p.set(6, 1, -1, 'harbour_rods') if False else None; p.set(6, 3, -1, 'walllamp'); p.set(0, 3, -1, 'walllamp')
    p.check((0,), [(3, 2, 3)]); return p

# ---- all of it together
def harbour():
    p = Plan('harbour'); p.real = True; ground(p); mole(p)
    p.put(market(), 0, 0, 0); p.put(iceplant(), 0, 0, 0); chute(p); yard(p); crane(p); barge(p)
    p.put(squid(), 33, 0, 38); p.put(netter(), 64, 0, 36, 1); water(p); p.put(diner(), 0, 0, 0); p.put(tackle(), 8, 0, 23, 1)
    return p
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = harbour(); p.check(); p.save()
    v = dict(top=((48, 62, 92), (48, 0, 24), 52, False), street=((22, 5, -24), (24, 5, 4), 66, False), quay=((44, 6, 60), (40, 4, 24), 66, False), sea=((104, 26, 74), (50, 4, 24), 50, False),
        hall=((40, 3.2, 19.5), (12, 3, 8), 74, False), hall2=((7, 5.6, 14), (34, 2.6, 9), 74, False), auction=((21, 2.6, 5), (8, 2.6, 13), 78, False), ground=((46, 2.7, 13), (62, 4, 40), 74, False), diner=((21, 2.7, 24), (21, 3.4, 40), 66, False), dinerin=((26.5, 2.7, 37.6), (18, 2, 42.5), 78, False), light=((20, 8, 62), (8, 9, 50), 62, False),
        maze=((78.5, 2.7, 1), (78.5, 2.6, 20), 74, False), den=((75.4, 3.4, 18.4), (68, 2, 15.6), 82, False), crane=((60, 9, 50), (80, 12, 24), 66, False), night=((44, 7, 62), (40, 5, 24), 66, True))
    want = sys.argv[2:] or list(v)
    with cf.ThreadPoolExecutor(2) as ex: list(ex.map(lambda k: shot(p, f'{S}/{k}.png', *v[k][:3], (900, 600), v[k][3]), want))
