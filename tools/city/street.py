"""Asahina Street, the first of the shops: its south side, four fronts, each a building of its own. x runs along the street; the
pavement is z -6..-1, the road -19..-7, the other pavement -25..-20 (docs/KIZUNA_MAP.md). Nothing stands further out than two blocks from a front,
so there's always four clear to run and fight on."""
from plan import Plan

def tower():
    """Eleven wide, nine floors: dark glass between slate piers, a sign to a floor up its corner, the corner shop at its foot."""
    p = Plan('shop_tower'); W, D, N = 10, 12, 9; T = 4 * N
    p.box(0, 0, 0, W, 0, D, 'floor_shop'); p.walls(0, 1, 0, W, T, D, 'tile_slate')
    for f in range(1, N): p.box(1, 4 * f, 1, W - 1, 4 * f, D - 1, 'ceiling' if f == 1 else 'concrete'); p.box(0, 4 * f, 0, W, 4 * f, 0, 'concrete_dark')
    for f in range(1, N): # three panes between piers, the lit ones where someone's working late
        for a, b in ((1, 4), (6, 9)): p.win(a, 4 * f + 1, b, 4 * f + 3, 0, glass='room' if (f * 5 + a) % 7 in (1, 4) else 'sky', frame='dark')
        if f % 2: p.win(8, 4 * f + 2, 9, 4 * f + 3, W, 'east', frame='dark')
    # the shop: glass from pier to pier, doors that open for you, light all over the pavement
    for x in list(range(1, 5)) + list(range(7, 10)):
        for y in (1, 2, 3): p.set(x, y, 0, ('shop_glass_foot', 'shop_glass', 'shop_glass_top')[y - 1])
    p.box(5, 1, 0, 6, 3, 0, None); p.door(5, 1, 0, 'autodoor'); p.door(6, 1, 0, 'autodoor', side='right'); p.row(5, 3, 0, 'shop_glass_top shop_glass_top')
    for x in (2, 5, 8): p.set(x, 4, -1, 'board_konbini')
    p.box(1, 1, 8, W - 1, 3, 8, 'plaster_white')
    for x in range(1, W): p.set(x, 1, 7, 'fridge')
    for x in (2, 3): p.box(x, 1, 3, x, 2, 5, 'shelf', 'west')
    for z in (3, 4, 5): p.set(9, 1, z, 'counter', 'west')
    for x in (6, 7): p.box(x, 1, 5, x, 2, 5, 'shelf')
    # up the corner, what's on each floor
    for f, s in enumerate(('dental', 'books', 'coffee', 'karaoke', 'mahjong', 'sento'), 1): p.set(0, 4 * f + 1, -1, 'sign_' + s); 
    p.set(5, 4 * 6 + 2, -1, 'screen')
    # the roof: a rail, the plant, the tank
    p.box(1, T, 1, W - 1, T, D - 1, 'concrete')
    for x in range(W + 1): p.set(x, T + 1, 0, 'parapet', 'south'); p.set(x, T + 1, D, 'parapet')
    for z in range(1, D): p.set(0, T + 1, z, 'parapet', 'east'); p.set(W, T + 1, z, 'parapet', 'west')
    p.box(3, T + 1, 8, 5, T + 3, 10, 'metal_grey'); p.door(4, T + 1, 8, 'steeldoor'); p.box(7, T + 1, 8, 8, T + 1, 9, 'girder'); p.box(7, T + 2, 8, 8, T + 2, 9, 'tank'); p.row(7, T + 1, 4, 'aircon aircon'); p.row(2, T + 1, 5, 'aircon aircon'); p.set(4, T + 4, 9, 'aerial')
    p.set(1, 1, -1, 'postbox'); p.set(9, 1, -1, 'plant_1'); p.check([4 * f for f in range(N)], [(4, 2, 2), (5, 6, 5), (5, 34, 5)]); return p

def ramen():
    """Seven wide, five floors of white tile gone grey at the joints; the shop's a counter, six stools and a curtain."""
    p = Plan('shop_ramen'); W, D, N = 6, 10, 5; T = 4 * N
    p.box(0, 0, 0, W, 0, D, 'floor_shop'); p.walls(0, 1, 0, W, T, D, 'tile_white')
    for f in range(1, N): p.box(1, 4 * f, 1, W - 1, 4 * f, D - 1, 'ceiling' if f == 1 else 'concrete')
    for f in range(1, N): p.win(1, 4 * f + 2, 2, 4 * f + 3, 0, ends='sky_c'); p.win(4, 4 * f + 2, 5, 4 * f + 3, 0, glass='room' if f in (2, 3) else 'sky'); p.set(3, 4 * f + 1, -1, 'aircon'); None
    p.box(0, 1, 0, W, 3, 0, 'wood_amber'); p.box(1, 1, 0, 5, 3, 0, None)
    for x in (1, 2, 3): p.set(x, 1, 0, 'wood_charred'); p.set(x, 2, 0, 'shop_glass'); p.set(x, 3, 0, 'shop_glass_top')
    p.door(4, 1, 0, 'slide_wood'); p.door(5, 1, 0, 'slide_wood', side='left'); p.row(4, 3, 0, 'timber_beam timber_beam'); p.set(4, 3, -1, 'noren')
    p.set(3, 4, -1, 'board_gyoza')
    for x in (0, 1, 5, 6): p.set(x, 4, -1, 'lantern' if x in (0, 6) else None)
    p.set(6, 5, -1, 'sign_ramen'); p.set(0, 1, -1, 'menu_board'); p.set(1, 1, -1, 'crate_stack'); p.set(2, 1, -1, 'crate_y')
    for z in range(2, 8): p.set(3, 1, z, 'counter', 'east'); p.set(4, 1, z, 'stool'); 
    for z in (2, 4, 6): p.set(1, 2, z, 'shelf', 'east'); p.set(1, 1, z, 'counter', 'east')
    for y in range(1, T): p.set(0, y, -1, p.at.get((0, y, -1), ('drain',))[0])
    p.box(1, T, 1, W - 1, T, D - 1, 'concrete'); p.box(0, T + 1, 0, W, T + 1, 0, 'coping', 'east'); p.box(0, T + 1, D, W, T + 1, D, 'coping', 'east'); p.box(0, T + 1, 1, 0, T + 1, D - 1, 'coping'); p.box(W, T + 1, 1, W, T + 1, D - 1, 'coping')
    p.set(3, T + 1, 6, 'tank'); p.set(2, T + 1, 3, 'aircon'); p.set(5, T + 1, 8, 'aerial'); p.check([4 * f for f in range(N)], [(5, 2, 5), (3, 6, 5)]); return p

def flats():
    """Nine wide, four floors of small pink tile with a strip of teal: a lock-up below with its door half the week down, balconies above, bedding out on two."""
    p = Plan('shop_flats'); W, D, N = 8, 11, 4; T = 4 * N
    p.box(0, 0, 0, W, 0, D, 'concrete'); p.walls(0, 1, 0, W, T, D, 'tile_pink'); p.box(0, 1, 0, 2, T, 0, 'tile_teal')
    for f in range(1, N): p.box(1, 4 * f, 1, W - 1, 4 * f, D - 1, 'ceiling' if f == 1 else 'concrete')
    for f in range(1, N): # each balcony is cut back two into the front
        y = 4 * f + 1; p.box(3, y, 0, 7, y + 2, 1, None); p.box(3, y, 2, 7, y + 2, 2, 'plaster_cream'); p.box(3, 4 * f, 0, 7, 4 * f, 1, 'concrete'); p.box(2, y, 1, 2, y + 2, 1, 'tile_pink')
        for x in range(3, 8): p.set(x, y, 0, 'balcony', 'south')
        p.win(3, y, 6, y + 2, 2, glass='room' if f == 2 else 'sky', ends='sky_c'); p.set(7, y, 1, 'aircon'); p.win(1, y + 1, 2, y + 2, 0, glass='room' if f == 3 else 'sky')
        if f != 2: p.set(4 + f % 3, y + 1, 0, 'laundry', 'south')
        for z in (4, 8): p.win(z, y + 1, z + 1, y + 2, W, 'east')
    p.box(4, 1, 0, 7, 3, 0, None); [p.door(x, 1, 0, 'garage') for x in range(4, 8)]
    p.door(1, 1, 0, 'steeldoor'); p.set(2, 1, -1, 'vend_blue'); p.set(3, 1, -1, 'vend')
    # Mori Cycles, in the lock-up: a bike on the stand under the light, more waiting along the wall, wheels hung over them, the bench and its tools
    # across the back; beside it, through the steel door, the flats' own hall with the letter boxes and a lift
    p.box(3, 1, 0, 3, 3, D - 1, 'plaster_grey'); p.set(5, 4, -1, 'board_cycle')
    p.set(5, 1, 5, 'bike_stand'); p.set(5, 3, 4, 'strip_light'); p.set(5, 3, 8, 'strip_light'); p.set(6, 1, 3, 'oil_stain'); p.set(5, 1, 3, 'oil_stain', 'east')
    p.row(4, 1, 10, 'workbench workbench parts parts'); p.set(4, 2, 10, 'tool_wall'); p.row(6, 2, 10, 'parts parts'); p.set(4, 1, 8, 'tool_chest', 'east'); p.set(7, 1, 8, 'compressor'); p.set(7, 1, 7, 'tyres'); p.set(7, 2, 7, 'tyres')
    p.set(7, 1, 1, 'bike'); p.set(7, 1, 3, 'bike_blue', 'south'); p.set(7, 1, 5, 'bike_sport'); [p.set(7, 3, z, 'wheels_wall') for z in (2, 4, 6)]; p.set(4, 2, 6, 'posters', 'east'); p.set(4, 1, 1, 'tyres'); p.set(4, 3, 3, 'bike_frame'); p.set(4, 1, 6, 'stool')
    p.box(1, 1, 5, 2, 3, 5, 'plaster_grey'); p.set(2, 2, 2, 'mailboxes', 'west'); p.set(2, 1, 4, 'plant_1'); p.set(1, 1, 4, 'liftdoor'); p.set(1, 3, 2, 'downlight')
    p.set(0, 5, -1, 'sign_coffee')
    for y in range(1, T): p.set(8, y, -1, 'drain')
    p.box(1, T, 1, W - 1, T, D - 1, 'concrete')
    for x in range(W + 1): p.set(x, T + 1, 0, 'parapet', 'south'); p.set(x, T + 1, D, 'parapet')
    for z in range(1, D): p.set(0, T + 1, z, 'parapet', 'east'); p.set(W, T + 1, z, 'parapet', 'west')
    p.set(2, T + 1, 8, 'tank'); p.row(4, T + 1, 5, 'aircon aircon'); p.set(6, T + 1, 9, 'aerial'); p.check([4 * f for f in range(N)], [(6, 2, 6), (4, 6, 6)]); return p

def izakaya():
    """Ten wide, two floors of black boards under grey tile: lattice, lanterns under the eave, crates to sit on outside."""
    p = Plan('shop_izakaya'); W, D = 9, 8
    p.box(0, 0, 0, W, 0, D, 'deck'); p.walls(0, 1, 0, W, 8, D, 'wood_charred')
    p.box(1, 4, 1, W - 1, 4, D - 1, 'ceiling')
    for y in range(1, 9):
        for x in (0, 3, 6, 9): p.set(x, y, 0, 'timber_wall')
    p.box(4, 1, 0, 5, 3, 0, None); p.door(4, 1, 0, 'slide_wood'); p.door(5, 1, 0, 'slide_wood', side='right'); p.row(4, 3, 0, 'timber_beam timber_beam'); p.set(4, 3, -1, 'noren')
    p.win(1, 2, 2, 3, 0, glass='room', frame='brown'); p.win(7, 2, 8, 3, 0, glass='room', frame='brown')
    p.skirt(0, W, 0, D, 5, 'grey', wide=1); p.box(0, 5, 0, W, 5, D, 'wood_charred')
    for z in (D + 1,):
        for x in range(-1, W + 2): p.set(x, 5, z, None)
    for y in (5,):
        for z in range(-1, D + 2): p.set(-1, y, z, None); p.set(W + 1, y, z, None)
    for a in (1, 7): p.win(a, 6, a + 1, 8, 0, frame='brown', glass='sky_c' if a == 1 else 'sky')
    p.win(4, 6, 5, 8, 0, frame='brown', glass='room')
    for x in range(1, 9): p.set(x, 6, -1, 'rail_wood')
    p.gable(0, W, 0, D, 9, 'grey', over=1, wall='wood_charred', side=0)
    for x in (1, 2, 7, 8): p.set(x, 4, -1, 'lantern')
    p.set(9, 3, -1, 'sign_izakaya'); p.set(7, 1, -1, 'crate_y'); p.set(8, 1, -1, 'table'); p.set(9, 1, -1, 'crate'); p.set(1, 1, -1, 'menu_board'); p.set(0, 1, -1, 'crate_stack'); p.set(2, 1, -1, 'plant_2')
    for x in range(2, 8): p.set(x, 1, 5, 'counter'); p.set(x, 1, 4, 'stool')
    p.row(2, 2, 7, 'shelf shelf shelf shelf shelf shelf'); p.row(2, 1, 7, 'counter counter counter counter counter counter'); p.set(3, 3, 3, 'lantern'); p.set(6, 3, 3, 'lantern')
    p.check((0, 5), [(4, 2, 2), (5, 6, 4)]); return p

LOTS = ((tower, 0), (ramen, 17), (flats, 24), (izakaya, 39)) # (alleys, six wide, at 11..16 and 33..38; a lane, seven wide, behind the lot)
X0, X1 = -10, 52
def climb(p, x, f, start, things, way):
    """Up a wall a block at a time: things someone put there, each a step along from the last."""
    y, z = start
    for n in things:
        if n == 'crates': p.set(x, y - 1, z, 'crate_stack', f); p.set(x, y, z, 'crate_stack', f)
        else: p.set(x, y, z, n, f)
        y += 1; z += way

def firestair(p, x0, z, floors, f='south'):
    """Steel stairs down a back wall whose face is at z: a flight to a floor, a landing at each end, a rail outside."""
    for k in range(floors):
        y = 4 * k; along = 'east' if k % 2 == 0 else 'west'; a = x0 + 1 if k % 2 == 0 else x0 + 4
        for i in range(4): x = a + i if k % 2 == 0 else a - i; p.set(x, y + 1 + i, z + 1 + k % 2, 'grate_step', along); p.set(x, y + 2 + i, z + 3, 'rail_steel', 'north') if k % 2 else None
        e = x0 + 5 if k % 2 == 0 else x0
        for q in (1, 2): p.set(e, y + 4, z + q, 'grate'); p.set(e, y + 5, z + 3, 'rail_steel', 'north')
    for x in (x0, x0 + 5):
        for y in range(1, 4 * floors + 1):
            if (x, y, z + 3) not in p.at: p.set(x, y, z + 3, 'timber_steel')

def back(p):
    """The alleys and the lane behind: where the bins go, where the fights go, and three ways up."""
    for x0 in (11, 33):
        for z in range(0, 14): p.set(x0 + 2, 0, z, 'drain_grate' if z % 7 else 'manhole')
    # up the izakaya's side to its eave, and on to the ridge
    climb(p, 38, 'west', (1, 0), ('skip', 'crates', 'ledge', 'unit', 'ledge', 'unit', 'duct_run', 'ledge'), 1)
    # up the ramen shop's back by the fire stair, five floors to the roof; from there a step to the flats
    firestair(p, 17, 10, 5)
    # behind: a wall to the next street, bins, crates, bicycles, a cat's worth of light
    p.box(X0, 1, 22, X1, 3, 22, 'garden_wall'); p.box(X0, 4, 22, X1, 4, 22, 'coping', 'east')
    for x, y, z, n, f in ((14, 1, 13, 'skip', 'west'), (12, 1, 4, 'trash', 'east'), (12, 1, 9, 'crate_stack', 'east'), (12, 1, 10, 'crate_y', 'east'), (15, 1, 2, 'cone', 'north'), (27, 1, 13, 'skip', 'south'), (28, 1, 13, 'skip', 'south'), (30, 1, 13, 'trash', 'south'), (34, 1, 5, 'vend_blue', 'east'), (34, 1, 8, 'trash', 'east'), (34, 1, 11, 'drum', 'north'), (5, 1, 14, 'aircon', 'south'), (7, 1, 14, 'aircon', 'south'), (8, 1, 21, 'bike', 'east'), (44, 1, 10, 'crate_stack', 'south'), (45, 1, 10, 'crate_stack', 'south'), (47, 1, 10, 'trash', 'south'), (12, 1, 21, 'crate_stack', 'north'), (13, 1, 21, 'crate', 'north'), (40, 1, 21, 'skip', 'north'), (41, 1, 21, 'crate_stack', 'north')): p.set(x, y, z, n, f)
    for x, z in ((11, 6), (33, 7)): p.set(x, 4, z, 'walllamp', 'east')
    for y in range(1, 13): p.set(11, y, 11, 'drain', 'east'); p.set(33, y, 3, 'drain', 'east')
    for y in (2, 6, 10): p.set(16, y, 5, 'aircon', 'west')

def street(near=True):
    p = Plan('street_asahina')
    p.box(X0, 0, -25, X1, 0, -20, 'paving'); p.box(X0, 0, -19, X1, 0, -7, 'asphalt'); p.box(X0, 0, -6, X1, 0, -1, 'paving'); p.box(X0, 0, 0, X1, 0, 24, 'concrete')
    p.box(X0, 0, -4, X1, 0, -4, 'tactile'); p.box(X0, 0, -22, X1, 0, -22, 'tactile')
    for x in range(X0, X1 + 1): p.set(x, 0, -6, 'kerb'); p.set(x, 0, -20, 'kerb', 'south'); p.set(x, 0, -7, 'drain_grate'); p.set(x, 0, -19, 'drain_grate'); (x % 5 < 3) and p.set(x, 0, -13, 'road_line', 'east')
    for x in range(-7, -2):
        for z in range(-18, -7): p.set(x, 0, z, 'crosswalk', 'east')
    p.set(17, 0, -10, 'manhole'); p.set(33, 0, -15, 'manhole')
    for f, x in LOTS: p.put(f(), x, 0, 0)
    back(p)
    # poles and their wires, down the kerb; a lamp on every one, another across the way between
    for i, x in enumerate((-2, 14, 30, 46)):
        p.box(x, 1, -6, x, 9, -6, 'pole'); p.set(x, 2, -6, 'pole_ad'); p.set(x, 5, -6, 'street_lamp'); p.set(x, 10, -6, 'pole_arms', 'east'); (i % 2) and p.set(x, 8, -6, 'pole_box')
    for a, b in ((-2, 14), (14, 30), (30, 46)):
        for x in range(a + 1, b): p.set(x, 10, -6, 'wire' if x in (a + 1, b - 1) else 'wire_low')
    for x in (6, 22, 38): p.box(x, 1, -20, x, 4, -20, 'pole'); p.set(x, 5, -20, 'street_lamp', 'south')
    # the way in: a gate of bulbs over the road, the street's name on it both ways
    for z in (-21, -5): p.box(-9, 1, z, -9, 8, z, 'bulbs')
    p.box(-9, 9, -21, -9, 9, -5, 'bulbs'); p.box(-9, 7, -20, -9, 7, -6, 'bulbs')
    for z in range(-20, -5): p.set(-9, 8, z, 'metal_red')
    for z, i in ((-15, 0), (-13, 1), (-11, 2)): p.set(-10, 8, z, f'arch_{i}', 'west')
    p.set(42, 1, -6, 'bench'); p.set(43, 1, -6, 'bench'); p.set(18, 1, -6, 'bike', 'east'); p.set(20, 1, -6, 'bike_sport', 'east'); p.set(22, 1, -6, 'rail'); p.set(23, 1, -6, 'rail'); p.set(24, 1, -6, 'rail'); p.set(7, 1, -6, 'plant_2'); p.set(31, 1, -6, 'plant_1')
    return p
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = street(); p.check(walks=[((4, 1, -3), b) for b in ((14, 1, 6), (36, 1, 18), (6, 1, 4), (22, 1, 3), (43, 1, 2), (30, 1, 6), (44, 10, 0), (20, 21, 5), (27, 17, 3))]); p.save()
    for x in range(28, 32): p.at.pop((x, 1, 0), None) # (its door up, for the picture)
    v = [('s1', (3, 9, -30), (18, 9, 0), 66, False), ('s2', (14, 3, -9), (14.5, 6, 6), 74, False), ('s3', (30, 14, 34), (24, 7, 12), 66, False), ('s4', (31.2, 2.9, 1.2), (28.6, 1.7, 9), 84, True), ('s5', (22, 2.2, -8.6), (19.6, 1.4, -5.6), 50, False)]
    with cf.ThreadPoolExecutor(3) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (1300, 860), j[4]), v))
