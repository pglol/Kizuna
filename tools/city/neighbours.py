"""What fills the neighbourhoods round the school: four more dojos, no two alike, and six family houses.  python neighbours.py
Kurogane, a hard gym behind steel shutters in the rough end of town; Shirasagi, a white kendo hall among the houses by the school; Tengu Slope, open-sided and
red, up a flight of stone steps in the hill; Chikurin, a thatch-brown hermitage in a bamboo grove at the very end of the lane."""
from plan import Plan
from kit import H

def kurogane():
    p = Plan('dojo_kurogane'); p.real = True; W, D, T = 17, 12, 8
    p.box(-1, 0, 0, W + 1, 0, D + 1, 'concrete'); p.box(0, 0, 0, W, 0, D, 'concrete_dark')
    p.walls(0, 1, 0, W, 2, D, 'tile_slate'); p.walls(0, 3, 0, W, T, D, 'concrete'); p.walls(0, T, 0, W, T, D, 'metal_rust')
    # the front: two steel shutters you go in under, a steel door, the name over them
    p.box(2, 1, 0, 9, 3, 0, None); [p.door(x, 1, 0, 'garage') for x in range(2, 6)]; [p.door(x, 1, 0, 'garage') for x in range(6, 10)]; p.door(12, 1, 0, 'steeldoor'); p.box(1, 4, 0, 10, 4, 0, 'girder')
    for a in (3, 8, 13): p.win(a, 6, a + 1, 7, 0, frame='dark')
    p.set(6, 5, -1, 'dojo_name_kurogane'); p.set(12, 3, -1, 'walllamp'); p.set(1, 3, -1, 'walllamp'); p.set(14, 1, -1, 'vend'); p.set(15, 1, -1, 'vend_blue'); p.set(16, 1, -1, 'trash')
    for a in (3, 8, 13): p.win(a, 6, a + 1, 7, D, 'south', frame='dark')
    for a in (3, 8): p.win(a, 6, a + 1, 7, 0, 'west', frame='dark'); p.win(a, 6, a + 1, 7, W, 'east', frame='dark')
    # the ring: a block up, padded, three ropes round it, a way in at the corner
    p.box(9, 1, 4, 15, 1, 10, 'schoolmain_floor_mat')
    for x, z in ((9, 4), (15, 4), (9, 10), (15, 10)): p.box(x, 2, z, x, 4, z, 'bar_red', 'y')
    for y in (2, 3):
        for i in range(10, 15): p.set(i, y, 10, 'bar_red', 'x'); i > 11 and p.set(i, y, 4, 'bar_red', 'x')
        for i in range(5, 10): p.set(9, y, i, 'bar_red', 'z'); p.set(15, y, i, 'bar_red', 'z')
    p.set(11, 1, 3, 'concrete_slab', half='bottom'); p.set(10, 1, 3, 'concrete_slab', half='bottom')
    # bags off the beams, a bar to pull up on, everything along the walls
    for x in (2, 4, 6): p.box(x, T - 1, 1, x, T - 1, D - 1, 'girder', 'east')
    for x, z in ((2, 5), (4, 7), (6, 5), (2, 9)): p.set(x, 2, z, 'schoolmain_punchbag'); p.box(x, 3, z, x, T - 2, z, 'line_chain', 'y')
    for x in (4, 7): p.box(x, 1, 10, x, 4, 10, 'bar_steel', 'y')
    for x in (5, 6): p.set(x, 4, 10, 'bar_steel', 'x')
    p.row(1, 1, D - 1, 'schoolmain_locker schoolmain_locker schoolmain_locker'); [p.set(16, 1, z, 'bench', 'west') for z in (2, 3)]; p.set(1, 1, 3, 'bench', 'east'); p.set(1, 1, 4, 'bench', 'east'); p.set(16, 1, 11, 'drum'); p.set(1, 1, 7, 'stand', 'east'); p.set(16, 2, 7, 'posters', 'west'); p.set(1, 2, 9, 'posters', 'east')
    for x, z in ((4, 3), (11, 2), (4, 9), (12, 7)): p.set(x, T - 1, z, 'strip_light')
    # the roof, flat, to be run over
    p.box(1, T, 1, W - 1, T, D - 1, 'concrete'); [p.set(x, T + 1, z, 'metal_grey_slab', half='bottom') for x in range(W + 1) for z in (0, D)]; p.set(13, T + 1, 9, 'tank'); p.set(5, T + 1, 3, 'unit'); p.set(6, T + 1, 3, 'unit')
    for y in range(1, T + 1): p.set(-1, y, 3, 'drain', 'west'); p.set(W + 1, y, 9, 'drain', 'east')
    p.set(-1, 1, 6, 'crate_stack', 'west'); p.set(-1, 1, 8, 'tyres', 'west'); p.set(W + 1, 1, 4, 'aircon', 'east')
    p.check((0,), [(5, 2, 4)]); return p

def shirasagi():
    p = Plan('dojo_shirasagi'); p.real = True; W, D = 15, 10
    p.box(-3, 0, -7, W + 3, 0, D + 3, 'gravel'); p.box(0, 0, 0, W, 0, D, 'deck')
    for x in range(-3, W + 4): # its wall to the lane, and the gate in it
        if not 6 <= x <= 9: p.box(x, 1, -7, x, 2, -7, 'garden_wall'); p.set(x, 3, -7, 'coping')
    for z in range(-6, D + 4): [(p.box(x, 1, z, x, 2, z, 'garden_wall'), p.set(x, 3, z, 'coping', 'east')) for x in (-3, W + 3)]
    for x in (5, 10): p.box(x, 1, -7, x, 4, -7, 'timber')
    p.row(5, 4, -7, ['timber_beam'] * 6); p.gable(5, 10, -8, -6, 5, 'blue', over=1, side=1); p.box(5, 5, -7, 10, 5, -7, 'wood_charred')
    p.box(6, 0, -7, 9, 0, -1, 'flagstone'); [p.set(x, 1, z, 'toro') for x, z in ((4, -4), (11, -4))]; p.set(0, 1, -4, 'niwaki'); p.set(14, 1, -4, 'niwaki'); p.box(-2, 0, -6, 3, 0, -2, 'raked'); p.box(12, 0, -6, W + 2, 0, -2, 'raked'); p.set(-2, 1, -2, 'azalea'); p.set(2, 1, -5, 'fern'); p.set(16, 1, -2, 'hydrangea'); p.set(13, 1, -5, 'shrub')
    # the hall: tile to the knee, white plaster, posts every third
    for y in range(1, 6):
        for x in range(W + 1):
            n = 'old_namako' if y == 1 else 'cross_plaster_white' if y == 5 and x % 3 == 0 else 'beam_plaster_white' if y == 5 else 'post_plaster_white' if x % 3 == 0 else 'plaster_white'
            p.set(x, y, 0, n); p.set(x, y, D, n, 'south')
        for z in range(1, D):
            n = 'old_namako' if y == 1 else 'cross_plaster_white' if y == 5 and z % 5 == 0 else 'beam_plaster_white' if y == 5 else 'post_plaster_white' if z % 5 == 0 else 'plaster_white'
            p.set(0, y, z, n, 'west'); p.set(W, y, z, n, 'east')
    p.box(5, 1, 0, 10, 3, 0, None); [p.box(x, 1, 0, x, 3, 0, 'timber') for x in (5, 10)]; p.row(6, 3, 0, ['timber_beam'] * 4); [p.door(x, 1, 0, 'slide_wood', side='left' if x < 8 else 'right') for x in range(6, 10)]
    p.set(7, 4, -1, 'dojo_name_shirasagi')
    for a in (1, 12): p.win(a, 2, a + 1, 3, 0, frame='brown')
    for a in (2, 7): p.win(a, 2, a + 1, 3, 0, 'west', frame='brown'); p.win(a, 2, a + 1, 3, W, 'east', frame='brown')
    p.box(1, 5, 1, W - 1, 5, D - 1, 'wood_amber')
    p.set(7, 2, D - 1, 'scroll'); p.set(8, 2, D - 1, 'scroll'); p.set(5, 1, D - 1, 'schoolwing_bogu'); p.set(10, 1, D - 1, 'schoolwing_bogu'); p.set(12, 1, D - 1, 'drum_taiko'); p.set(3, 1, D - 1, 'schoolwing_shinai'); p.set(2, 1, D - 1, 'schoolwing_shinai'); p.set(1, 1, 5, 'stand', 'east'); p.set(W - 1, 1, 5, 'stand', 'west')
    for x in (3, 6, 9, 12): p.set(x, 1, 8, 'cushion')
    for x in (4, 11): [p.set(x, 4, z, 'lantern_white') for z in (3, 7)]
    p.box(0, 6, 0, W, 6, D, 'wood_charred'); p.gable(0, W, 0, D, 6, 'blue', over=2, wall='plaster_white', side=2)
    p.set(-1, 1, 11, 'schoolgrounds_makiwara'); p.set(3, 1, 12, 'schoolgrounds_makiwara'); p.set(8, 1, 12, 'plant_1'); p.set(14, 1, 12, 'hydrangea')
    p.check((0,), [(7, 1, 4)]); return p

def tengu():
    """Out of the hill: the lane's at 0, the yard at 5."""
    p = Plan('dojo_tengu'); p.real = True; Y = 5; F = Y + 1
    for x in range(0, 24): # the terrace, and the bank down in front of it
        for z in range(0, 30):
            if 9 <= x <= 14 and z < 11: h = min(Y, z // 2); p.box(x, 0, z, x, h, z, 'flagstone'); z % 2 and z < 2 * Y and p.set(x, h + 1, z, 'flagstone_slab', half='bottom')
            elif x in (8, 15) and z < 11: p.box(x, 0, z, x, min(Y, (z + 1) // 2) + (z < 10), z, 'ishigaki')
            elif z < 10: p.ground(x, z, min(Y + 1, 1 + z * .5 + .3 * H(x // 3, z // 3)), 'turf')
            else: p.box(x, 0, z, x, Y - 1, z, 'ishigaki' if z == 10 else 'soil'); p.set(x, Y, z, 'gravel' if z < 14 else 'turf')
    for x, z in ((8, 1), (15, 1), (8, 9), (15, 9)): p.set(x, max(y for (a, y, b) in p.at if (a, b) == (x, z)) + 1, z, 'toro')
    for x in (8, 15): b = max(y for (a, y, c) in p.at if (a, c) == (x, 5)); p.set(x, b + 1, 5, 'gate_foot'); p.box(x, b + 2, 5, x, 8, 5, 'gate_post')
    p.row(8, 8, 5, ['gate_beam'] * 8); p.row(7, 9, 5, ['gate_tip'] + ['gate_beam'] * 8); p.set(16, 9, 5, 'gate_tip', 'south')
    # the hall, red posts and nothing between them but the wind; the far wall's the hill's
    p.box(4, F, 15, 19, F, 26, 'deck'); p.box(6, F, 17, 17, F, 25, 'tatami'); [p.set(x, F, 14, 'flagstone_slab', half='bottom') for x in range(8, 16)]
    for x in (4, 9, 14, 19):
        for z in (15, 26) if x not in (4, 19) else (15, 19, 22, 26): p.box(x, F + 1, z, x, F + 4, z, 'wallpost_red' if z == 26 and x in (9, 14) else 'red_post')
    for x in range(5, 19): x in (9, 14) or p.box(x, F + 1, 26, x, F + 4, 26, 'wood_red')
    for x in range(4, 20): [p.set(x, F + 5, z, 'wood_red') for z in (15, 26)]
    for z in range(16, 26): [p.set(x, F + 5, z, 'wood_red') for x in (4, 19)]
    p.box(5, F + 5, 16, 18, F + 5, 25, 'wood_amber'); p.set(11, F + 5, 14, 'dojo_name_tengu')
    for z in (16, 17, 18, 20, 21, 23, 24, 25): p.set(4, F + 1, z, 'rail_red', 'west'); p.set(19, F + 1, z, 'rail_red', 'east')
    for x in (5, 6, 7, 8, 15, 16, 17, 18): p.set(x, F + 1, 15, 'rail_red')
    p.set(11, F + 2, 25, 'scroll'); p.set(12, F + 2, 25, 'scroll'); p.set(9, F + 1, 25, 'stand'); p.set(15, F + 1, 25, 'drum_taiko'); p.set(7, F + 1, 25, 'stand')
    for x in (7, 16): [p.set(x, F + 4, z, 'lantern_white') for z in (18, 23)]
    p.skirt(7, 16, 18, 23, F + 6, 'brown', wide=6); p.box(7, F + 7, 18, 16, F + 8, 23, 'wood_red'); p.box(7, F + 9, 18, 16, F + 9, 23, 'wood_red'); p.gable(7, 16, 18, 24, F + 9, 'brown', over=1, wall='wood_red', side=1)
    # posts to train on, up one side of the yard, each a jump from the last; a rope to climb off a pine
    for i, (x, z, h) in enumerate(((1, 13, 1), (3, 12, 2), (1, 16, 3), (1, 20, 4), (2, 24, 5))): p.box(x, Y + 1, z, x, Y + h, z, 'pillar')
    for x, z, h in ((21, 13, 7), (22, 20, 8), (21, 27, 7), (1, 28, 8)):
        p.box(x, Y + 1, z, x, Y + h, z, 'bark'); [p.blob(x + a, Y + h + b, z + c, 2.2, 'leaf_pine' if z != 13 else 'leaf_maple', seed=x + a) for a, b, c in ((0, 1, 0), (1, 0, 1), (-1, 0, -1))]
    p.set(17, Y + 1, 12, 'schoolgrounds_makiwara'); p.set(19, Y + 1, 12, 'schoolgrounds_makiwara'); p.set(6, Y + 1, 12, 'bench')
    p.check((0,), []); return p

def chikurin():
    p = Plan('dojo_chikurin'); p.real = True
    p.box(-14, 0, 0, 15, 0, 32, 'turf'); p.box(-1, 0, 0, 2, 0, 11, 'flagstone')
    for x in range(-1, 3):
        for z in range(0, 11): H(x, z, 3) < .3 and p.set(x, 0, z, 'gravel')
    for x in range(-14, 16):
        if not -2 <= x <= 3: p.set(x, 1, 3, 'old_bamboo_fence')
    for x in (-2, 3): p.box(x, 1, 3, x, 4, 3, 'timber')
    p.row(-2, 4, 3, ['timber_beam'] * 6); p.gable(-2, 3, 2, 4, 5, 'brown', over=1, side=1); p.box(-2, 5, 3, 3, 5, 3, 'wood_charred')
    # the house: mud walls, deep eaves, a veranda along the front of it and one side
    X0, X1, Z0, Z1 = -6, 8, 14, 24; p.box(X0 - 2, 0, Z0 - 2, X1, 0, Z1, 'gravel'); p.box(X0 - 2, 1, Z0 - 2, X1, 1, Z1, 'old_floor'); p.box(X0 + 1, 1, Z0 + 1, X1 - 1, 1, Z1 - 1, 'tatami'); [p.set(x, 1, Z0 - 3, 'flagstone_slab', half='bottom') for x in range(-1, 3)]
    p.walls(X0, 2, Z0, X1, 5, Z1, 'old_earth')
    for x in (X0, -2, 3, X1): k = 'timber' if x in (X0, X1) else 'wallpost_earth'; p.box(x, 2, Z0, x, 5, Z0, k); p.box(x, 2, Z1, x, 5, Z1, k)
    for z in (Z0 + 5,): p.box(X0, 2, z, X0, 5, z, 'wallpost_earth', 'west'); p.box(X1, 2, z, X1, 5, z, 'wallpost_earth', 'west')
    p.box(-1, 2, Z0, 2, 4, Z0, None); [p.door(x, 2, Z0, 'shoji_wide') for x in range(-1, 3)]
    for a in (-5, 4): p.win(a + 1, 3, a + 2, 4, Z0, frame='brown')
    for z in (Z0 + 2, Z0 + 7): p.win(z, 3, z + 1, 4, X0, 'west', frame='brown'); p.win(z, 3, z + 1, 4, X1, 'east', frame='brown')
    p.set(0, 5, Z0 - 1, 'dojo_name_chikurin'); p.box(X0 + 1, 6, Z0 + 1, X1 - 1, 6, Z1 - 1, 'old_cedar'); p.box(X0, 6, Z0, X1, 6, Z0, 'wood_charred'); p.box(X0, 6, Z1, X1, 6, Z1, 'wood_charred'); p.box(X0, 6, Z0, X0, 6, Z1, 'wood_charred'); p.box(X1, 6, Z0, X1, 6, Z1, 'wood_charred')
    p.skirt(X0 + 1, X1 - 1, Z0 + 1, Z1 - 1, 6, 'brown', wide=4); p.box(X0 + 1, 7, Z0 + 1, X1 - 1, 7, Z1 - 1, 'old_earth'); p.gable(X0 + 1, X1 - 1, Z0 + 1, Z1 - 1, 8, 'brown', over=1, wall='old_earth', side=1)
    p.set(1, 3, Z1 - 1, 'scroll'); p.set(-1, 2, Z1 - 1, 'stand'); p.set(3, 2, Z1 - 1, 'stand'); p.set(-5, 2, Z1 - 1, 'bookcase'); p.set(6, 2, Z1 - 2, 'kotatsu'); p.set(5, 2, Z1 - 2, 'cushion'); p.set(6, 2, Z1 - 3, 'cushion')
    for x, z in ((-3, 18), (4, 18)): p.set(x, 5, z, 'lantern_white')
    # stakes to go across, over raked gravel: a post, a step, a longer step, higher as they go
    p.box(9, 0, 6, 14, 0, 22, 'raked')
    for i, (x, z) in enumerate(((10, 7), (13, 8), (11, 10), (14, 12), (11, 14), (13, 16), (10, 18), (13, 20))): p.box(x, 1, z, x, 1 + i // 2, z, 'pillar')
    for x, z in ((-12, 6), (-10, 9)): p.set(x, 1, z, 'schoolgrounds_makiwara')
    p.set(-4, 1, 9, 'toro'); p.set(5, 1, 9, 'toro'); p.set(-8, 1, 6, 'old_bench')
    # the grove: stems thick enough to go up, crowns over the lot
    k = 0
    for x in range(-14, 16):
        for z in range(5, 33):
            if (x, 1, z) in p.at or -3 <= x <= 4 and z < 13 or X0 - 5 <= x <= X1 + 4 and Z0 - 5 <= z <= Z1 + 4 or 8 <= x <= 14 and z < 24 or H(x, z, 9) > .45: continue
            if any((x + a, 1, z + b) in p.at for a in (-1, 0, 1) for b in (-1, 0, 1)): continue
            h = 9 + int(5 * H(x, z, 10)); p.box(x, 1, z, x, h, z, 'bar_bamboo', 'y'); k += 1
            for a, y, b in ((0, h + 1, 0), (1, h + 1, 0), (-1, h + 1, 0), (0, h + 1, 1), (0, h + 1, -1), (0, h + 2, 0), (1, h, 0), (0, h, -1)): (x + a, y, z + b) not in p.at and p.set(x + a, y, z + b, 'leaf_green')
    print('grove:', k, 'stems'); p.check((0,), []); return p

def corner():
    """Where everyone goes after school: a caged court with its lights on, and the old sweet shop beside it."""
    p = Plan('school_corner'); p.real = True; p.box(0, 0, 0, 45, 0, 32, 'paving'); p.box(1, 0, 10, 25, 0, 30, 'asphalt_red')
    for x in range(1, 26): [p.set(x, 0, z, 'road_edge', f) for z, f in ((11, 'east'), (29, 'west'))]; p.set(x, 0, 20, 'road_line', 'east')
    for z in range(12, 29): [p.set(x, 0, z, 'road_edge', f) for x, f in ((2, 'north'), (24, 'south'))]
    for x in range(1, 26): # the cage round it, open at two corners
        for z, f in ((10, 'north'), (30, 'south')):
            if not (z == 10 and 11 <= x <= 14): p.set(x, 1, z, 'schoolgrounds_fence', f); p.set(x, 2, z, 'schoolgrounds_fence', f); p.set(x, 3, z, 'schoolgrounds_fence_top', f)
    for z in range(11, 30):
        for x, f in ((1, 'west'), (25, 'east')):
            if not (x == 25 and 18 <= z <= 21): p.set(x, 1, z, 'schoolgrounds_fence', f); p.set(x, 2, z, 'schoolgrounds_fence', f); p.set(x, 3, z, 'schoolgrounds_fence_top', f)
    for x, z in ((1, 10), (25, 10), (1, 30), (25, 30)): p.box(x, 1, z, x, 6, z, 'pole'); p.set(x, 7, z, 'street_lamp', 'south' if z == 10 else 'north')
    for x in (1, 25): p.box(x, 1, 20, x, 4, 20, 'post_steel') if x == 1 else None
    p.box(8, 1, 13, 8, 3, 13, 'bar_steel', 'y'); p.box(13, 1, 13, 13, 3, 13, 'bar_steel', 'y'); [p.set(x, 3, 13, 'bar_steel', 'x') for x in range(9, 13)]; p.box(18, 1, 13, 18, 4, 13, 'bar_steel', 'y'); p.box(22, 1, 13, 22, 4, 13, 'bar_steel', 'y'); [p.set(x, 4, 13, 'bar_steel', 'x') for x in range(19, 22)]
    [p.set(x, 1, 28, 'bench', 'north') for x in (6, 7, 17, 18)]; p.set(4, 1, 27, 'crate_stack'); p.set(22, 1, 28, 'tyres')
    # the shop: dark boards, a tiled roof low over a wide open front, sweets to the ceiling
    a, b, c, d = 29, 42, 2, 12; p.box(a, 0, c, b, 0, d, 'old_floor'); p.walls(a, 1, c, b, 4, d, 'old_cedar'); p.box(a + 2, 1, c, b - 2, 3, c, None)
    for x in (a + 2, b - 2): p.box(x, 1, c, x, 3, c, 'timber')
    p.row(a + 2, 4, c, ['timber_beam'] * (b - a - 3)); [p.set(x, 3, c, 'noren_home') for x in (a + 5, a + 8)]
    for z in range(c + 1, d): p.set(a + 1, 1, z, 'shelf', 'east'); p.set(a + 1, 2, z, 'shelf', 'east'); z < 9 and p.set(b - 1, 1, z, 'shelf', 'west')
    p.set(a + 5, 1, 6, 'table'); p.set(a + 6, 1, 6, 'table'); p.set(a + 5, 1, 9, 'table'); p.set(a + 6, 1, 9, 'table'); p.set(a + 10, 1, 9, 'desk', 'north'); p.set(a + 10, 1, 10, 'chair', 'north'); p.set(b - 2, 1, d - 1, 'fridge_home'); p.set(a + 4, 1, d - 1, 'bookcase'); p.set(a + 5, 1, d - 1, 'bookcase')
    for x in (a + 4, a + 9): p.set(x, 3, 7, 'lantern_white')
    p.box(a, 4, c + 1, b, 4, d - 1, 'wood_amber'); p.box(a, 5, c, b, 5, d, 'wood_charred'); p.gable(a, b, c, d, 5, 'brown', over=2, wall='old_cedar', side=1)
    p.set(a + 3, 1, 0, 'bench', 'north'); p.set(a + 4, 1, 0, 'bench', 'north'); p.set(b - 1, 1, 1, 'vend', 'north'); p.set(b, 1, 1, 'vend_blue', 'north'); p.set(a, 1, 1, 'trash'); p.set(a + 8, 1, 0, 'bike'); p.set(a + 10, 1, 0, 'bike_blue')
    # a big tree to sit under, and climb
    p.box(34, 0, 18, 42, 0, 28, 'turf'); p.box(37, 1, 22, 38, 7, 23, 'bark'); [p.blob(37 + x, 8 + y, 22 + z, r, 'leaf_sakura', seed=x) for x, y, z, r in ((0, 1, 0, 3.6), (3, 0, 2, 2.8), (-3, 0, -2, 2.8), (2, 1, -3, 2.6), (-2, 0, 3, 2.6))]; [p.set(x, 1, 19, 'bench', 'north') for x in (36, 37, 39, 40)]; [p.set(29, 1, z, 'bike', 'east') for z in (22, 24, 26)]
    p.check((0,), [(35, 1, 4)]); return p

def rug(p, x0, z0, x1, z1, y, n='room_rug'):
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (x, y, z) in p.at: continue
            w, e, u, d = x == x0, x == x1, z == z0, z == z1
            k, f = ('_corner', 'north' if w and u else 'east' if u else 'south' if e else 'west') if (w or e) and (u or d) else ('_edge', 'north' if u else 'south' if d else 'west' if w else 'east') if w or e or u or d else ('', 'north')
            p.set(x, y, z, n + k, f)

def house(name, family, W, D, wall, low, roof, frame='brown', door='slide_wood', porch='roof', flip=False, yard='niwaki', yours=False):
    """A family's house. Room to walk about in: each storey's four clear and a floor, one long room below, and over it a landing wide enough to pass on with two
    bedrooms off it, each as deep as the house will let it be and nothing standing in the middle of either. `yours`: the player's (door in the middle of the front)."""
    F = 6; p = Plan(name); p.real = True; m = (lambda x: W - x) if flip else (lambda x: x); f_ = (lambda f: {'east': 'west', 'west': 'east'}.get(f, f)) if flip else (lambda f: f)
    s = lambda x, y, z, n, f='north', h=None: p.set(m(x), y, z, n, f_(f), h); b = lambda x0, y0, z0, x1, y1, z1, n, f='north', half=None: p.box(min(m(x0), m(x1)), y0, z0, max(m(x0), m(x1)), y1, z1, n, f_(f), half)
    w = lambda a, y0, e, y1, at, f='north': p.win(min(m(a), m(e)), y0, max(m(a), m(e)), y1, at, f, frame=frame) if f in ('north', 'south') else p.win(a, y0, e, y1, m(at), f_(f), frame=frame)
    b(-2, 0, -5, W + 2, 0, D + 2, 'gravel'); b(0, 0, 0, W, 0, D, 'deck'); p.walls(0, 1, 0, W, 5, D, low); p.walls(0, 6, 0, W, 10, D, wall)
    b(1, 5, 1, W - 1, 5, D - 1, 'house_floor'); b(1, 10, 1, W - 1, 10, D - 1, 'plaster_white')
    # the way in; a roof over it
    g = 6 if yours else 2; b(g, 1, 0, g + 1, 2, 0, None)
    if door == 'slide_wood': [p.door(x, 1, 0, door, side='left' if x == min(m(g), m(g + 1)) else 'right') for x in (m(g), m(g + 1))]
    else: p.door(m(g), 1, 0, door); b(g + 1, 1, 0, g + 1, 3, 0, low)
    if porch == 'roof': [s(x, 4, -1, 'roof_eave_' + roof) for x in range(g - 1, g + 3)]
    else: b(g - 1, 4, -2, g + 2, 4, -1, 'concrete_slab', half='top'); p.box(m(g - 1), 1, -2, m(g - 1), 3, -2, 'timber')
    b(g, 0, -1, g + 1, 0, -1, 'flagstone'); s(g - 2 if yours else g + 2, 3, -1, 'walllamp'); s(g - 2 if yours else g + 2, 2, -1, 'home_name_' + family); [s(g + z % 2, 1, z, 'step_stone') for z in (-2, -3, -4)]
    # windows, one over another, the same from both ends of the wall
    pairs = [2, 6, W - 7, W - 3] if W > 15 else [2, W - 3] if W < 12 else [2, W - 3]
    for a in pairs: w(a, 7, a + 1, 8, 0); a == g or w(a, 2, a + 1, 3, 0)
    for y in (2, 7): w(3, y, 4, y + 1, 0, 'west'); w(3, y, 4, y + 1, W, 'east')
    w(2, 7, 3, 8, D, 'south'); w(W - 3, 7, W - 2, 8, D, 'south')
    # the stair, two wide, up along the back; you come to the foot of it with room to turn
    S = W - 4; p.box(min(m(S), m(S - 4)), 5, D - 2, max(m(S), m(S - 4)), 5, D - 1, None)
    for z in (D - 2, D - 1): p.stair(m(S), 1, z, f_('west'), 5, 'deck', under='plaster_cream', rail=('right' if not flip else 'left') if z == D - 2 else None)
    [s(x, F, D - 3, 'stair_guard', 'north') for x in range(S - 4, S + 1)]
    b(S + 1, F, D - 2, S + 1, F, D - 1, 'stair_guard', 'east')
    # below: one long room. The kitchen's along a wall, the table by it, and the other end's for sitting down
    lamp = lambda y, *q: [s(x, y, z, 'downlight') for x, z in q]
    if yours:
        s(8, 1, 1, 'shoes', 'south'); s(5, 1, 1, 'plant_1')
        s(1, 1, 8, 'tv', 'east'); [s(6, 1, z, 'sofa', 'west') for z in (7, 8, 9)]; s(4, 1, 8, 'kotatsu'); s(1, 1, 6, 'plant_2'); s(6, 1, 10, 'room_lamp'); [s(x, 1, D - 1, 'room_low') for x in (1, 2, 4, 5)]; s(3, 1, D - 1, 'bookcase'); s(3, 2, D - 1, 'bookcase'); [s(x, 1, 5, 'sofa', 'south') for x in (3, 4)]; [s(1, 3, z, 'room_ledge', 'east') for z in (6, 10)]; s(3, 1, 7, 'cushion'); s(3, 1, 9, 'cushion'); rug(p, 2, 6, 5, 10, 1, 'room_rug_warm'); rug(p, 10, 2, 13, 6, 1); rug(p, 6, 2, 7, 4, 1); s(W - 1, 3, 11, 'room_ledge', 'west'); s(3, 3, 1, 'home_curtain', 'south')
        for z, n in ((5, 'fridge_home'), (6, 'kitchen'), (7, 'stove'), (8, 'sink'), (9, 'kitchen')): s(W - 1, 1, z, n, 'west')
        [s(x, 1, 4, 'court_table') for x in (11, 12)]; [s(x, 1, 3, 'chair', 'south') for x in (11, 12)]; [s(x, 1, 5, 'chair', 'north') for x in (11, 12)]; s(W - 1, 1, 1, 'plant_2'); s(11, 4, 4, 'lantern_white'); s(W - 1, 1, D - 1, 'room_low', 'west')
        lamp(4, (3, 3), (7, 2), (7, 6), (3, 8), (13, 8), (8, 9), (14, 2), (14, 11))
    else:
        s(1, 1, 2, 'shoes', 'east'); K = D - 4
        for i, n in enumerate(('fridge_home', 'kitchen', 'stove', 'sink', 'kitchen')): s(1, 1, 5 + i, n, 'east')
        s(4, 1, 8, 'court_table'); s(4, 1, 7, 'chair', 'south'); s(4, 1, 9, 'chair', 'north'); s(4, 4, 8, 'lantern_white')
        [s(x, 1, 7, 'sofa', 'north') for x in (W - 5, W - 4)]; s(W - 4, 1, 5, 'kotatsu'); s(W - 3, 1, 5, 'cushion'); s(W - 4, 1, 1, 'tv', 'south'); s(W - 1, 1, 1, 'plant_2'); s(W - 1, 1, 7, 'room_lamp'); [s(W - 1, 1, z, 'room_low', 'west') for z in (5, 6)]; rug(p, W - 6, 3, W - 2, 6, 1, 'room_rug_warm')
        s(1, 1, D - 1, 'plant_1'); [s(x, 1, D - 1, 'bookcase') for x in (2, 3)]; lamp(4, (2, 2), (W - 4, 3), (W - 2, 7), (2, 6), (W - 5, 9), (W - 2, D - 2))
    # above: the landing along the back, and two rooms off it with a wall and a door each
    c = W // 2; e = D - 5; b(1, F, e, W - 1, 9, e, 'plaster_cream'); b(c, F, 1, c, 9, e - 1, 'plaster_cream')
    one, two = (c - 3 if yours else 2), c + 2
    for x in (one, two): p.door(m(x), F, e, 'homedoor')
    lamp(9, (c - 1, e + 2), (2, e + 2), (W - 2, e + 2), (W - 1, D - 1)); s(1, F, D - 1, 'plant_2'); s(2, F, D - 1, 'room_low'); s(3, F, D - 1, 'room_low'); rug(p, 2, e + 1, S - 5, e + 2, F)
    # the corner desk, turned to the window and down the side wall: nothing behind the chair but floor
    s(1, F, 1, 'room_desk_turn', 'south'); s(2, F, 1, 'room_desk', 'south'); s(3, F, 1, 'room_desk_pc', 'south'); s(4, F, 1, 'room_desk_end', 'south'); s(1, F, 2, 'room_desk_stand', 'east'); s(3, F, 2, 'room_chair', 'north')
    if yours:
        for z in (3, 4): s(c - 2, F, z, 'home_bed', 'west'); s(c - 1, F, z, 'home_bed_head', 'west')
        s(c - 1, F, 2, 'room_side', 'west'); s(c - 1, F, 5, 'room_side', 'west'); [s(x, F, e - 1, 'room_closet') for x in (c - 1, c - 2)]; [s(1, F, z, 'room_low', 'east') for z in (5, 6)]; s(1, F, 7, 'plant_1'); s(1, F + 2, 6, 'posters', 'east'); s(2, F + 2, e - 1, 'posters'); s(4, F + 2, e - 1, 'room_ledge'); rug(p, 2, 3, 4, 6, F); s(6, F + 2, 1, 'home_curtain', 'south'); lamp(9, (3, 3), (4, 6))
    else: # (theirs: two beds made up on the floor at night, the desk shared)
        for x in ((c - 1, c - 2) if c > 5 else (c - 1,)): s(x, F, 4, 'futon', 'south')
        s(1, F, e - 1, 'room_low', 'east'); s(c - 1, F, e - 1, 'room_closet'); s(c - 2, F, e - 1, 'room_closet') if c > 5 else None; lamp(9, (3, 3), (3, 6))
    a = (c + W) // 2 - (1 if (c + W) % 2 == 0 else 0)
    for x in (a, a + 1): s(x, F, 1, 'home_bed_head', 'south'); s(x, F, 2, 'home_bed', 'south')
    s(a - 1, F, 1, 'room_side', 'south'); s(a + 2, F, 1, 'room_side', 'south') if a + 2 < W else None; [s(x, F, e - 1, 'room_closet') for x in (W - 1, W - 2)]; rug(p, a - 1, 2, min(a + 2, W - 1), 4, F, 'room_rug_warm'); s(W - 1, F, 5, 'sofa', 'west'); s(c + 1, F, 5, 'room_low', 'east'); s(W - 1, F, 1, 'plant_1') if a + 2 < W - 1 else None; lamp(9, (a, 4), (W - 2, 5))
    b(0, 11, 0, W, 11, D, 'wood_charred')
    if roof == 'flat': p.box(0, 11, 0, W, 11, D, 'concrete'); [p.set(x, 12, z, 'concrete_slab', half='bottom') for x in range(W + 1) for z in range(D + 1) if x in (0, W) or z in (0, D)]; s(3, 12, 3, 'tank')
    else: p.gable(0, W, 0, D, 11, roof, over=2, wall=wall, side=1)
    # outside: the yard, its wall, what's leant on the house
    for x in range(-2, W + 3): (g - 1 <= x <= g + 2) or (s(x, 1, -5, 'garden_wall'), s(x, 2, -5, 'coping'))
    for z in range(-4, D + 3): [(s(x, 1, z, 'garden_wall'), s(x, 2, z, 'coping', 'east')) for x in (-2, W + 2)]
    q = g + 3; b(q, 0, -4, W + 1, 0, -2, 'turf'); s(q + 3, 1, -3, yard); s(q + 1, 1, -3, 'azalea'); s(W, 1, -4, 'hydrangea'); s(q, 1, -2, 'fern'); s(W - 1, 1, -2, 'shrub'); s(0, 1, -2, 'bike'); s(q, 1, -1, 'plant_1'); s(0, 1, -1, 'plant_2'); s(W + 1, 1, 3, 'aircon', 'east'); s(-1, 1, 6, 'meters', 'west')
    for y in range(1, 11): s(-1, y, 1, 'drain', 'west')
    print(name, 'widest clear floor upstairs:', c - 1, 'by', e - 1); p.check((0, 5), [(m(g + 3), 1, 2), (m(c - 2), F, e - 2), (m(c + 2), F, e - 2)], [((m(g), 1, 1), (m(one), F, e - 1)), ((m(g), 1, 1), (m(two), F, e - 1))]); return p

if __name__ == '__main__':
    import sys
    if "homes" not in sys.argv: [f().save() for f in (kurogane, shirasagi, tengu, chikurin, corner)]
    house('home_ume', 'kubo', 12, 13, 'plaster_cream', 'siding', 'grey').save()
    house('home_kaede', 'ichikawa', 14, 13, 'home_clap', 'tile_brown', 'brown', door='homedoor', flip=True, yard='shrub').save()
    house('home_fuji', 'maeda', 13, 13, 'plaster_white', 'old_namako', 'blue').save()
    house('home_matsu', 'yokota', 16, 13, 'home_mortar', 'home_mortar', 'teal', yours=True).save()
    house('home_sora', 'taguchi', 12, 13, 'panel_cream', 'tile_slate', 'flat', frame='dark', door='homedoor', porch='slab', yard='hydrangea').save()
    house('home_tsuta', 'sugawara', 13, 13, 'home_sage', 'home_tin', 'grey', frame='dark', flip=True, yard='shrub').save()
