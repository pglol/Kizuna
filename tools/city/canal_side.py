"""Willow Canal (Yanagi-bori), through the oldest part of town: a street in front, and behind its houses the water, three down from the paving, that everything here once came in by.
North bank, west to east: a pocket garden with a Jizo in it, the sluice, a noodle shop whose own wheel grinds its flour, the arched Yanagi bridge, a tea house with its tables out over the water, the
storehouse with a hoist and something under it, a family's house. South bank: the quay under its willows, a dango shop, an umbrella maker, an eel shop, and the dyers', with their yard and the tower they hang cloth from.
x runs along the street, east; the street's pavement is z -6..-1, the north houses 0..8, the canal 9..20, the quay 21..26, the shops 27..35, the back lane to 37. Street and quay stand on y 0; the water's top block is
-3 below the sluice and -2 above it, its bed -7 (deep enough to dive in, and too deep to walk in). Boats and landings: feet at -2. NOTHING IS LAID FOR AIR: x 2..77, z 9..20, y -2..-1, and under the storehouse,
must be cleared before it's stood on solid ground."""
from plan import Plan, STEP
from kit import H
import kit
BED, LOW = -7, -3 # the canal's bed, and the block its water ends in
X1, NORTH, SOUTH = 79, 8, 21 # the banks' own blocks
WHEEL = sorted((int(n[-2]) - 4, int(n[-1]) - 4) for n in kit.BLOCKS if n.startswith('canal_wheel_'))

def fronted(p, W, D, top, wall, foot='wood_charred', every=3):
    """Four walls of a timber house, `top` high: boards to the knee, a post every third block, a beam along the head of each floor."""
    for y in range(1, top + 1):
        head = y == top or y == 4; post, plain = (f'cross_{wall}', f'beam_{wall}') if head else (f'dado_{wall}',) * 2 if y == 1 else (f'post_{wall}', wall)
        for x in range(W + 1): p.set(x, y, 0, post if x % every == 0 or x == W else plain); p.set(x, y, D, post if x % every == 0 or x == W else plain, 'south')
        for z in range(1, D): p.set(0, y, z, post if z % 4 == 0 else plain, 'west'); p.set(W, y, z, post if z % 4 == 0 else plain, 'east')
def pent(p, a, b, y, at, k, out='north', deep=1):
    """A little tiled roof along a wall, a block or two deep."""
    s = -1 if out == 'north' else 1
    for x in range(a, b + 1):
        p.set(x, y, at + s * deep, 'roof_eave_' + k, out)
        if deep > 1: p.set(x, y, at + s, 'roof_hi_' + k, out)
def gable_z(p, x0, x1, z0, z1, y, k, over=1, wall=None, side=1):
    """As Plan.gable, its ridge running back from the street: an odd width."""
    half = (x1 - x0) // 2 + over; mid = (x0 + x1) // 2
    for z in range(z0 - side, z1 + side + 1):
        for i in range(half): n = 'roof_eave_' if i == 0 else 'roof_lo_' if i % 2 == 0 else 'roof_hi_'; p.set(mid - half + i, y + i // 2, z, n + k, 'west'); p.set(mid + half - i, y + i // 2, z, n + k, 'east')
        p.set(mid, y + half // 2, z, ('ridge_end_' if z in (z0 - side, z1 + side) else 'ridge_') + k, 'west' if z == z1 + side else 'east')
    for i in range(over, half + 1):
        for yy in range(y, y + i // 2 + (1 if half % 2 and i == half else 0)):
            for x in {mid - half + i, mid + half - i}: p.set(x, yy, z0, wall); p.set(x, yy, z1, wall, 'south')

# ---- the houses, each a plan of its own, its front wall at z 0
def mill():
    """Matsukaze, noodles from its own flour: twelve wide. They're cut in the window; behind the counter the wheel's shaft comes through the back wall to a pit wheel, two stamps and a stone."""
    p = Plan('canal_mill'); W, D = 11, 8; C = 'plaster_cream'
    p.box(0, 0, 0, W, 0, D, 'canal_earth'); p.box(6, 0, 1, W - 1, 0, D - 1, 'deck'); fronted(p, W, D, 7, C); p.box(1, 4, 1, W - 1, 4, D - 1, 'canal_plank')
    # the front: glass where the noodles are cut, slats beside it, the door
    for x in (1, 2, 3, 4):
        for y, n in ((1, 'shop_glass_foot'), (2, 'shop_glass'), (3, 'shop_glass_top')): p.set(x, y, 0, n)
    for x in (5, 6): p.set(x, 1, 0, 'canal_koshi'); p.set(x, 2, 0, 'canal_koshi'); p.set(x, 3, 0, 'canal_koshi_up')
    p.box(8, 1, 0, 9, 3, 0, None); p.door(8, 1, 0, 'slide_wood'); p.door(9, 1, 0, 'slide_wood', side='right'); p.row(8, 3, 0, 'timber_beam timber_beam'); p.set(8, 3, -1, 'canal_noren_soba')
    pent(p, 0, W, 4, 0, 'grey'); p.set(3, 5, -1, 'canal_board_soba')
    for x in (2, 3, 4, 7, 8, 9): p.set(x, 6, 0, 'canal_mushiko')
    # the back: the shaft goes in at 5; a door out to the landing stage
    p.box(10, 1, D, 10, 3, D, None); p.door(10, 1, D, 'homedoor', 'south'); p.set(10, 3, D, C); p.box(5, 1, D, 5, 1, D, 'wood_charred'); p.win(2, 6, 3, 7, D, 'south', frame='brown'); p.win(7, 6, 8, 7, D, 'south', 'room', 'brown')
    p.set(5, 1, 7, 'canal_gear', 'east'); p.set(3, 1, 7, 'canal_mortar'); p.set(2, 1, 7, 'canal_mortar'); p.set(7, 1, 7, 'canal_quern'); p.set(1, 1, 7, 'canal_flour', 'east'); p.set(1, 1, 6, 'canal_flour', 'east'); p.row(1, 3, 7, ['timber_beam'] * 7)
    # the kitchen: the board they roll on in the window, trays, the stove and the water; the counter and its stools; a table against the far wall
    p.row(2, 1, 1, 'table table'); p.set(2, 2, 1, 'canal_noodles'); p.set(3, 2, 1, 'canal_noodles', 'south'); p.set(1, 1, 4, 'canal_kamado', 'east'); p.set(1, 1, 5, 'sink', 'east'); p.set(1, 1, 3, 'fridge_home', 'east')
    for z in (2, 3, 4, 5): p.set(5, 1, z, 'counter', 'east'); p.set(6, 1, z, 'stool')
    p.set(5, 2, 4, 'canal_noodles', 'east'); p.set(5, 2, 2, 'till', 'west')
    for z in (3, 5): p.set(10, 1, z, 'table', 'west'); p.set(10, 1, z - 1, 'chair', 'south'); p.set(10, 1, z + 1, 'chair', 'north')
    p.set(10, 2, 3, 'food_ramen')
    p.set(3, 3, 4, 'pendant'); p.set(8, 3, 3, 'pendant'); p.set(8, 3, 6, 'pendant'); p.set(6, 3, 1, 'lantern_white'); p.set(10, 3, 4, 'canal_menu_soba', 'west'); p.set(3, 3, 6, 'canal_menu_soba')
    p.gable(0, W, 0, D, 8, 'grey', over=1, wall=C, side=1)
    p.set(0, 1, -1, 'canal_buckets'); p.set(1, 1, -1, 'canal_flour'); p.set(6, 1, -1, 'menu_board'); p.set(10, 1, -1, 'plant_1'); p.set(10, 3, -1, 'canal_lamp_yanagi')
    p.set(11, 1, -1, 'canal_skirt'); p.check((0, 4), [(8, 2, 3), (3, 2, 4)]); return p

def tea():
    """Migiwa, the water's edge: twelve wide, two floors. An earth-floored passage right through from street to water, as old houses have; matting beside it, open all along the back; tables out over the canal.
    Upstairs one long room with its shutters off. The stair's a chest of drawers."""
    p = Plan('canal_tea'); W, D = 11, 8; C = 'plaster_cream'
    p.box(0, 0, 0, W, 0, D, 'deck'); p.box(1, 0, 0, 3, 0, D, 'canal_earth'); p.box(5, 0, 1, 10, 0, 7, 'canal_mat'); fronted(p, W, D, 7, C)
    p.box(1, 4, 1, W - 1, 4, D - 1, 'deck'); p.box(2, 4, 2, 9, 4, 6, 'canal_mat'); p.box(4, 4, 3, 4, 4, 6, None)
    # the front: door to the passage, slats to the pavement, plaster grilles over
    p.box(2, 1, 0, 3, 3, 0, None); p.door(2, 1, 0, 'slide_wood'); p.door(3, 1, 0, 'slide_wood', side='right'); p.row(2, 3, 0, 'timber_beam timber_beam'); p.set(2, 3, -1, 'canal_noren_tea')
    for x in (5, 6, 7, 8, 9): p.set(x, 1, 0, 'canal_koshi'); p.set(x, 2, 0, 'canal_koshi'); p.set(x, 3, 0, 'canal_koshi_up')
    for x in range(5, 10): p.set(x, 1, -1, 'canal_skirt')
    pent(p, 0, W, 4, 0, 'grey'); p.set(7, 5, -1, 'canal_board_tea')
    for x in (2, 3, 7, 8, 9): p.set(x, 6, 0, 'canal_mushiko')
    # the back: wide open below, screens slid to the ends; above, a sill to lean on, and blinds rolled up over it
    p.box(2, 1, D, 3, 3, D, None); p.row(2, 3, D, 'timber_beam timber_beam', 'south'); p.box(5, 1, D, 10, 3, D, None); p.row(5, 3, D, ['timber_beam'] * 6, 'south')
    for x in (5, 10): p.set(x, 1, D, 'fusuma_panel', 'south'); p.set(x, 2, D, 'shoji_panel', 'south')
    p.box(3, 5, D, 8, 6, D, None); [p.set(x, 5, D, 'rail_wood') for x in (3, 4, 7, 8)]; [p.set(x, 7, D, 'canal_blind_up', 'south') for x in range(3, 9)]; [p.set(x, y, D, 'shoji_panel', 'south') for x in (3, 8) for y in (6,)]
    # the passage: clay stove, sink, shelves; the drawers climb the side of it
    p.set(1, 1, 2, 'canal_kamado', 'east'); p.set(1, 1, 3, 'canal_kamado', 'east'); p.set(1, 1, 4, 'sink', 'east'); p.set(1, 1, 5, 'kitchen', 'east'); p.set(1, 1, 6, 'canal_tub'); p.set(1, 1, 7, 'canal_taru'); p.set(1, 2, 7, 'canal_taru', 'east')
    for i, z in enumerate((6, 5, 4, 3)): p.set(4, 1 + i, z, 'canal_hako', 'north'); [p.set(4, y, z, 'canal_drawer') for y in range(1, 1 + i)]
    p.set(4, 1, 2, 'shoes', 'west'); p.set(4, 1, 7, 'timber'); p.box(4, 2, 7, 4, 3, 7, 'timber')
    # the matting: two low tables, the alcove with its scroll; screens to the drawers
    for z in range(2, 7): (z < 6) and p.box(5, 1, z, 5, 3, z, 'fusuma_panel' if z % 2 else 'shoji_panel', 'east')
    for x, z in ((8, 3), (7, 6)): p.set(x, 1, z, 'canal_lowtable_set'); p.set(x - 1, 1, z, 'cushion', 'east'); p.set(x + 1, 1, z, 'cushion', 'west')
    p.set(10, 2, 3, 'scroll', 'west'); p.set(10, 1, 1, 'canal_floorlamp'); p.set(10, 1, 5, 'canal_floorlamp'); p.set(2, 3, 4, 'lantern_white'); p.set(3, 3, 7, 'lantern_white'); p.set(7, 3, 4, 'lantern_white')
    # upstairs
    for x in (6, 9): p.set(x, 5, 3, 'canal_lowtable_set', 'east'); p.set(x, 5, 2, 'cushion', 'south'); p.set(x, 5, 4, 'cushion', 'north')
    p.set(7, 5, 6, 'canal_lowtable_set'); p.set(6, 5, 6, 'cushion', 'east'); p.set(8, 5, 6, 'cushion', 'west'); p.set(10, 5, 1, 'canal_floorlamp'); p.set(10, 5, 7, 'canal_floorlamp'); p.set(1, 5, 1, 'canal_floorlamp'); p.set(10, 6, 4, 'scroll', 'west'); p.set(1, 5, 7, 'canal_floorlamp'); p.row(1, 5, 4, 'wardrobe', 'east'); p.set(1, 5, 5, 'wardrobe', 'east')
    for z in (3, 4, 5, 6): p.set(5, 5, z, 'rail_wood', 'east'); p.set(3, 5, z, 'rail_wood', 'east')
    p.set(4, 5, 7, 'rail_wood'); p.box(1, 8, 1, W - 1, 8, D - 1, 'wood_amber'); p.set(6, 7, 5, 'lantern_white'); p.set(3, 7, 2, 'lantern_white')
    p.gable(0, W, 0, D, 8, 'grey', over=2, wall=C, side=1)
    p.set(4, 3, -1, 'canal_lamp_tea'); p.set(1, 3, -1, 'canal_lamp_tea'); p.set(4, 1, -1, 'menu_board'); p.set(0, 1, -1, 'hydrangea'); p.set(10, 1, -1, 'plant_2'); p.set(11, 1, -1, 'canal_buckets')
    p.check((0, 4), [], [((2, 1, 2), (2, 5, 2)), ((2, 1, 2), (7, 1, 4))]); return p

def kura():
    """Marusan's storehouse, eleven wide, three floors: thick white walls on a stone foot, black tiles laid on the slant to shoulder height, small windows with shutters like safe doors, and its gable end to the water with a
    beam out over it. Cloth and sake below, chests over that; a well up through the floors for the rope."""
    p = Plan('canal_kura'); W, D = 10, 8; C = 'plaster_white'
    p.box(0, 0, 0, W, 1, D, 'canal_stone'); p.box(1, 1, 1, W - 1, 1, D - 1, 'deck'); p.walls(0, 2, 0, W, 9, D, C); p.walls(0, 2, 0, W, 3, D, 'canal_namako'); p.box(0, 4, 0, W, 4, 0, C); p.box(1, 5, 1, W - 1, 5, D - 1, 'canal_plank'); p.box(1, 9, 1, W - 1, 9, D - 1, 'canal_plank')
    # the street end: the doors thrown open, a tiled hood, the mark of the house, two windows
    p.box(4, 2, 0, 6, 4, 0, None); [p.door(x, 2, 0, 'slide_wood', side='left' if x < 6 else 'right') for x in (4, 5, 6)]; p.row(4, 4, 0, ['timber_beam'] * 3); p.set(3, 2, -1, 'canal_leaf'); p.set(7, 2, -1, 'canal_leaf'); p.box(3, 1, -1, 7, 1, -1, 'canal_stone'); p.box(4, 1, -2, 6, 1, -2, 'canal_stone_slab', half='bottom')
    pent(p, 3, 7, 5, 0, 'grey'); p.set(5, 7, -1, 'canal_crest'); p.set(2, 7, 0, 'canal_shutters'); p.set(8, 7, 0, 'canal_shutters')
    # its roof, the ridge running out to the water; the loft's door under it, the beam through the wall
    gable_z(p, 0, W, 0, D, 10, 'grey', over=1, wall=C, side=1)
    p.box(5, 10, D, 5, 11, D, None); p.set(5, 12, D, None)
    p.box(3, 12, 1, 7, 12, 7, 'canal_plank'); p.box(4, 13, 1, 6, 13, 7, 'canal_plank')
    for z in range(8, 13): p.set(5, 12, z, 'timber_beam', 'east')
    p.set(5, 11, 12, 'canal_block'); p.set(2, 7, D, 'canal_shutters', 'south'); p.set(8, 7, D, 'canal_shutters', 'south'); p.set(5, 7, D + 1, 'canal_crest', 'south')
    # the well for the goods, up through both floors; the stair-chest to the second
    p.box(5, 5, 4, 5, 5, 5, None); p.box(5, 9, 4, 5, 9, 5, None); p.set(5, 11, 4, 'canal_block', 'east'); [p.set(5, y, 4, 'line_rope', 'y') for y in range(3, 11)]
    p.box(1, 5, 3, 1, 5, 6, None)
    for i, z in enumerate((3, 4, 5, 6)): p.set(1, 2 + i, z, 'canal_hako', 'south'); [p.set(1, y, z, 'canal_drawer') for y in range(2, 2 + i)]
    # below: cloth by the shelf, sake, rice, a desk with the accounts. (A stair goes down behind the casks at 9, 4..6: cellar())
    p.box(9, 2, 1, 9, 3, 2, 'canal_rolls', 'west'); p.row(7, 2, 1, 'canal_rolls canal_rolls', 'south'); p.row(7, 3, 1, 'canal_rolls canal_rolls', 'south'); p.set(2, 2, 1, 'canal_tawara', 'east'); p.set(1, 2, 1, 'canal_tawara', 'east'); p.set(1, 3, 1, 'canal_tawara', 'east'); p.set(1, 2, 2, 'canal_tawara')
    p.row(3, 2, 7, 'canal_taru canal_taru', 'north'); p.set(3, 3, 7, 'canal_taru'); p.set(7, 2, 7, 'canal_taru'); p.set(8, 2, 5, 'canal_taru', 'west'); p.set(8, 2, 6, 'canal_taru', 'west'); p.set(8, 3, 6, 'canal_taru', 'west'); p.set(8, 2, 7, 'canal_taru'); p.set(5, 2, 7, 'canal_lowtable'); p.set(5, 2, 6, 'cushion', 'south'); p.set(6, 2, 7, 'canal_floorlamp'); p.set(4, 4, 3, 'lantern_white'); p.set(7, 4, 3, 'lantern_white'); p.set(2, 4, 6, 'lantern_white')
    # chests over it; and under the roof, where nobody's been for a while but the children, a place to lie and look out
    for x, z, f in ((8, 1, 'south'), (7, 1, 'south'), (9, 3, 'west'), (9, 4, 'west')): p.set(x, 6, z, 'wardrobe', f); p.set(x, 7, z, 'canal_rolls', f)
    p.set(9, 6, 6, 'canal_tawara', 'west'); p.set(9, 6, 7, 'canal_nets', 'west'); p.set(3, 6, 1, 'canal_buckets', 'south'); p.set(4, 6, 1, 'canal_kasa_ochre', 'south'); p.set(2, 6, 7, 'canal_kimono_beni'); p.set(8, 6, 7, 'canal_kimono_ai'); p.set(5, 6, 7, 'canal_quern'); p.set(3, 8, 3, 'lantern_white'); p.set(7, 8, 5, 'lantern_white'); [p.set(x, 6, z, 'rail_wood', f) for x, z, f in ((4, 4, 'east'), (6, 4, 'east'), (4, 5, 'east'), (6, 5, 'east'))]
    p.set(4, 10, 1, 'futon', 'south'); p.set(6, 10, 1, 'bookcase', 'south'); p.set(3, 10, 3, 'canal_nets'); p.set(7, 10, 3, 'canal_kasa_blue', 'west'); p.set(3, 10, 6, 'canal_floorlamp'); p.set(7, 10, 6, 'canal_lowtable'); p.set(6, 10, 6, 'cushion', 'east'); p.set(5, 10, 1, 'canal_floorlamp')
    p.check((1, 5), [], [((5, 2, 2), (3, 6, 5))]); return p

def home():
    """The Hayases', dyers for five generations: twelve wide. A hall and a stair on the left; the kitchen in front, the room where they eat behind it, its screens open to a boarded edge with the canal under your feet;
    over that a deck, the poles for the washing, and the room the children sleep in."""
    p = Plan('canal_home'); p.real = True; W, D = 11, 8; C = 'plaster_white'
    p.box(0, 0, 0, W, 0, D, 'deck'); fronted(p, W, D, 7, C); p.box(1, 4, 1, W - 1, 4, D - 1, 'deck'); p.box(6, 4, 2, 9, 4, 6, 'canal_mat'); p.box(5, 0, 4, 10, 0, 7, 'canal_mat')
    p.box(2, 1, 0, 3, 3, 0, None); p.door(2, 1, 0, 'slide_wood'); p.door(3, 1, 0, 'slide_wood', side='right'); p.row(2, 3, 0, 'timber_beam timber_beam')
    p.win(6, 2, 7, 3, 0, glass='room', frame='brown'); p.win(9, 2, 10, 3, 0, glass='room', frame='brown'); p.win(6, 6, 7, 7, 0, frame='brown'); p.win(9, 6, 10, 7, 0, frame='brown'); p.win(2, 6, 3, 7, 0, frame='brown'); pent(p, 0, W, 4, 0, 'blue')
    # the hall: shoes, the stair with a rail to it
    p.box(4, 1, 1, 4, 3, 7, C); p.box(4, 1, 5, 4, 2, 6, None); p.set(1, 1, 1, 'shoes', 'east'); p.set(3, 1, 7, 'plant_2'); p.box(1, 4, 3, 1, 4, 6, None); p.stair(1, 1, 3, 'south', 4, 'deck', rail='left'); [p.set(2, 5, z, 'rail_wood', 'east') for z in (3, 4, 5, 6)]
    p.set(2, 3, 2, 'lantern_white'); p.set(3, 3, 6, 'lantern_white'); p.set(2, 7, 2, 'lantern_white'); p.set(2, 7, 7, 'lantern_white')
    # the kitchen along the front, the low table with supper on it, the television in the corner
    p.set(5, 1, 1, 'fridge_home', 'east'); p.row(6, 1, 1, 'kitchen sink stove kitchen', 'south'); p.set(10, 1, 1, 'bookcase', 'west'); p.set(8, 3, 2, 'lantern_white')
    p.set(8, 1, 5, 'canal_lowtable_set'); p.set(7, 1, 5, 'cushion', 'east'); p.set(9, 1, 5, 'cushion', 'west'); p.set(8, 1, 4, 'cushion', 'south'); p.set(5, 1, 4, 'tv', 'east'); p.set(5, 1, 3, 'bookcase', 'east'); p.set(10, 1, 4, 'canal_floorlamp'); p.set(10, 2, 6, 'scroll', 'west'); p.set(8, 3, 6, 'lantern_white')
    p.box(5, 1, D, 10, 2, D, None)
    for x in (5, 10): p.set(x, 1, D, 'fusuma_panel', 'south'); p.set(x, 2, D, 'shoji_panel', 'south')
    # up: glass on the deck; two beds, a desk with homework, the drum kit nobody asked for (no: a wardrobe)
    p.box(4, 5, 1, 4, 7, 7, C); p.box(4, 5, 7, 4, 6, 7, None); p.box(5, 5, D, 10, 7, D, None)
    for x in (5, 6, 9, 10):
        for k, n in enumerate(('shop_glass_foot', 'shop_glass', 'shop_glass_top')): p.set(x, 5 + k, D, n, 'south')
    for x in (7, 8): p.door(x, 5, D, 'slide_glass', 'south', 'left' if x == 7 else 'right'); p.set(x, 7, D, 'shop_glass_top', 'south')
    p.set(6, 5, 2, 'futon', 'south'); p.set(8, 5, 2, 'futon', 'south'); p.set(10, 5, 3, 'desk', 'west'); p.set(10, 5, 5, 'bookcase', 'west'); p.set(5, 5, 4, 'wardrobe', 'east'); p.set(5, 5, 3, 'wardrobe', 'east'); p.set(5, 6, 6, 'posters', 'east'); p.set(7, 7, 4, 'lantern_white'); p.box(1, 8, 1, W - 1, 8, D - 1, 'wood_amber')
    p.gable(0, W, 0, D, 8, 'blue', over=1, wall=C, side=1); p.set(3, 11, 4, 'aerial')
    for x, n in ((0, 'plant_1'), (1, 'hydrangea'), (4, 'plant_2'), (6, 'canal_skirt'), (7, 'canal_skirt'), (9, 'canal_skirt'), (10, 'canal_skirt')): p.set(x, 1, -1, n)
    p.set(4, 3, -1, 'canal_lamp_yanagi'); p.set(1, 2, -1, 'mailboxes'); p.set(11, 1, -1, 'meters'); p.set(8, 6, -1, 'aircon')
    p.check((0, 4), [], [((2, 1, 2), (7, 5, 5)), ((2, 1, 2), (9, 1, 6))]); return p

def dango():
    """Tsuyukusa: ten wide, one floor, open all across the front, a counter to sit up at and a stove behind it."""
    p = Plan('canal_dango_shop'); W, D = 9, 6; C = 'plaster_cream'
    p.box(0, 0, 0, W, 0, D, 'canal_earth'); fronted(p, W, D, 4, C); p.box(1, 1, 0, W - 1, 3, 0, None); p.row(1, 4, 0, ['beam_' + C] * (W - 1)); p.box(5, 1, 0, 5, 3, 0, 'timber'); p.box(1, 5, 1, W - 1, 5, D - 1, 'wood_amber')
    p.row(1, 1, 1, 'counter counter counter counter'); p.row(1, 2, 1, 'canal_dango canal_dango trays canal_dango'); p.row(1, 3, 0, 'canal_blind_up canal_blind_up canal_blind_up canal_blind_up')
    p.set(1, 1, 5, 'canal_kamado'); p.set(2, 1, 5, 'canal_kamado'); p.set(3, 1, 5, 'sink'); p.set(4, 1, 5, 'fridge_home'); p.set(8, 1, 5, 'bookcase'); p.set(5, 1, 5, 'canal_tawara'); p.set(6, 1, 3, 'table'); p.set(6, 1, 2, 'chair', 'south'); p.set(6, 1, 4, 'chair', 'north'); p.set(6, 2, 3, 'canal_dango'); p.set(8, 1, 3, 'canal_endai', 'west'); p.set(8, 1, 2, 'canal_endai', 'west'); p.set(3, 4, 3, 'pendant'); p.set(7, 4, 3, 'pendant'); p.set(3, 3, 5, 'canal_menu_dango'); p.set(8, 3, 3, 'canal_menu_dango', 'west')
    p.gable(0, W, 0, D, 5, 'brown', over=1, wall=C, side=1)
    for x in range(1, W): p.set(x, 4, -1, 'play_awning')
    p.set(6, 3, -1, 'canal_noren_dango'); p.set(0, 3, -1, 'canal_ice'); p.set(9, 3, -1, 'lantern'); p.set(0, 1, -1, 'canal_flag_dango'); p.set(9, 1, -1, 'canal_taru'); p.set(2, 5, -1, None)
    p.check((0,), [], [((6, 1, -1), (3, 1, 3))]); return p

def kasa():
    """Amayadori, a roof to wait out the rain under, and what to walk home with: ten wide, two floors. Umbrellas made on the bench, hung from every beam, set out to dry wherever there's room."""
    p = Plan('canal_kasa_shop'); W, D = 9, 6; C = 'plaster_white'
    p.box(0, 0, 0, W, 0, D, 'deck'); fronted(p, W, D, 7, C); p.box(1, 4, 1, W - 1, 4, D - 1, 'canal_plank')
    for x in (1, 2, 3, 4):
        for y, n in ((1, 'shop_glass_foot'), (2, 'shop_glass'), (3, 'shop_glass_top')): p.set(x, y, 0, n)
    p.box(6, 1, 0, 7, 3, 0, None); p.door(6, 1, 0, 'slide_wood'); p.door(7, 1, 0, 'slide_wood', side='right'); p.row(6, 3, 0, 'timber_beam timber_beam'); p.set(6, 3, -1, 'canal_noren_kasa')
    for i, x in enumerate((1, 3)): p.set(x, 1, 1, 'canal_kasa_' + ('red', 'blue')[i]); p.set(x + 1, 1, 2, 'canal_kasa_' + ('ochre', 'sage')[i])
    for i, (x, z) in enumerate(((1, 2), (3, 3), (5, 2), (8, 3), (6, 4), (2, 5))): p.set(x, 3, z, 'canal_kasa_hung_' + ('red', 'sage', 'ochre', 'blue')[i % 4])
    p.set(8, 1, 1, 'canal_kasa_sage', 'west'); p.set(4, 1, 4, 'canal_ribs', 'south'); p.set(3, 1, 4, 'canal_ribs', 'south'); p.set(3, 1, 5, 'cushion'); p.set(4, 1, 5, 'chair'); p.set(1, 1, 5, 'canal_rolls'); p.set(8, 1, 5, 'counter', 'west'); p.set(8, 2, 5, 'till', 'east'); p.set(8, 1, 4, 'counter', 'west'); p.set(4, 3, 2, 'pendant'); p.set(7, 3, 4, 'pendant'); p.set(3, 3, 5, 'pendant')
    pent(p, 0, W, 4, 0, 'grey'); p.set(3, 5, -1, 'canal_board_kasa'); [p.set(x, 6, 0, 'canal_koshi_up') for x in (1, 2, 7, 8)]
    for x in (4, 5): p.set(x, 6, 0, 'canal_mushiko')
    p.win(3, 6, 4, 7, D, 'south', frame='brown'); p.gable(0, W, 0, D, 8, 'grey', over=1, wall=C, side=1)
    for x, k in ((1, 'red'), (8, 'ochre')): p.set(x, 5, -1, 'canal_kasa_' + k)
    p.set(5, 1, -1, 'canal_kasa_blue', 'north'); p.set(0, 1, -1, 'plant_1'); p.set(9, 1, -1, 'canal_kasa_red', 'north'); p.set(8, 3, -1, 'canal_lamp_yanagi'); p.check((0, 4), [(5, 2, 3)]); return p

def unagi():
    """Kawase, river fish: ten wide, two floors black with fifty years of smoke. The grill's in the window; the fan that clears it is on the lean-to behind, and strong."""
    p = Plan('canal_unagi'); W, D = 9, 6; C = 'plaster_cream'
    p.box(0, 0, 0, W, 0, D, 'floor_shop'); fronted(p, W, D, 7, C); p.walls(0, 1, 0, W, 3, D, 'wood_charred'); p.box(0, 4, 0, W, 4, 0, 'wood_charred'); p.box(1, 4, 1, W - 1, 4, D - 1, 'canal_plank')
    p.box(1, 1, 0, 8, 3, 0, None); p.row(1, 1, 0, 'wood_charred wood_charred wood_charred'); p.row(1, 3, 0, 'canal_blind_up canal_blind_up canal_blind_up'); p.box(4, 1, 0, 4, 3, 0, 'timber'); p.door(5, 1, 0, 'slide_wood'); p.door(6, 1, 0, 'slide_wood', side='right'); p.row(5, 3, 0, 'timber_beam timber_beam'); p.set(5, 3, -1, 'canal_noren_unagi')
    for x in (7, 8): p.set(x, 1, 0, 'canal_koshi'); p.set(x, 2, 0, 'canal_koshi'); p.set(x, 3, 0, 'canal_koshi_up')
    p.row(1, 1, 1, 'canal_grill canal_grill counter', 'south'); p.set(3, 1, 2, 'canal_eeltub'); p.set(1, 1, 4, 'canal_eeltub'); p.set(1, 1, 5, 'sink'); p.set(2, 1, 5, 'fridge_home'); p.set(1, 3, 1, 'hood', 'south'); p.set(2, 3, 1, 'hood', 'south')
    for z in (2, 3, 4): p.set(4, 1, z, 'counter', 'east'); p.set(5, 1, z, 'stool')
    p.set(4, 2, 3, 'food_curry', 'east'); p.set(8, 1, 3, 'table'); p.set(8, 1, 2, 'chair', 'south'); p.set(8, 1, 4, 'chair', 'north'); p.set(8, 2, 3, 'food_curry'); p.set(2, 3, 3, 'pendant'); p.set(6, 3, 3, 'pendant'); p.set(4, 1, 5, 'shelf'); p.set(4, 2, 5, 'shelf'); p.set(7, 3, 5, 'canal_menu_unagi'); p.set(1, 3, 3, 'canal_menu_unagi', 'east')
    pent(p, 0, W, 4, 0, 'grey'); p.set(3, 5, -1, 'canal_board_unagi'); p.set(8, 3, -1, 'canal_lamp_unagi'); p.set(0, 3, -1, 'canal_lamp_unagi') ; p.set(0, 1, -1, 'canal_nets'); p.set(9, 1, -1, 'canal_eeltub')
    for x in (2, 3, 6, 7): p.set(x, 6, 0, 'canal_koshi_up')
    p.win(6, 6, 7, 7, D, 'south', frame='brown'); p.gable(0, W, 0, D, 8, 'brown', over=1, wall=C, side=1)
    p.check((0, 4), [], [((6, 1, 1), (7, 1, 4))]); return p

def dyers():
    """The dye-house: eleven wide, nine deep, one tall room black to the rafters, sixteen vats let into its floor (one lid in four's off), skeins on the poles over them, steam going out through a little roof on the roof."""
    p = Plan('canal_dyers'); W, D = 10, 8; C = 'plaster_cream'
    p.box(0, 0, 0, W, 0, D, 'canal_earth'); p.walls(0, 1, 0, W, 5, D, 'wood_charred'); p.box(0, 5, 0, W, 5, 0, C); p.box(0, 5, D, W, 5, D, C)
    for x in (0, 5, W): p.box(x, 1, 0, x, 5, 0, 'timber_wall'); p.box(x, 1, D, x, 5, D, 'timber_wall', 'south')
    p.box(6, 1, 0, 8, 3, 0, None); p.set(7, 3, 0, 'canal_noren_ai'); p.row(6, 4, 0, ['timber_wall'] * 3)
    for x in (1, 2, 3, 4): p.set(x, 1, 0, 'canal_koshi'); p.set(x, 2, 0, 'canal_koshi'); p.set(x, 3, 0, 'canal_koshi_up')
    p.box(W, 1, 2, W, 3, 6, None); p.box(W, 1, 4, W, 3, 4, 'timber'); p.set(W, 3, 4, 'timber') # (the yard side: two wide openings)
    for i, x in enumerate((2, 3, 5, 6)):
        for j, z in enumerate((3, 4, 6, 7)): p.set(x, 0, z, 'canal_vat' if (i * 3 + j * 5) % 4 < 2 else 'canal_vat_lid')
    for z in (3, 6):
        for x in range(1, W): p.set(x, 4, z, 'bar_bamboo', 'x')
        for x in (2, 3, 5, 6, 8): p.set(x, 3, z, 'canal_skeins')
    p.set(1, 1, 1, 'canal_rolls', 'east'); p.set(1, 2, 1, 'canal_rolls', 'east'); p.set(1, 1, 2, 'canal_rolls', 'east'); p.set(1, 2, 2, 'canal_rolls', 'east'); p.set(3, 1, 1, 'canal_dyebench', 'south'); p.set(4, 1, 1, 'canal_dyebench', 'south'); p.set(8, 1, 7, 'canal_kamado'); p.set(9, 1, 7, 'canal_tub'); p.set(1, 1, 7, 'canal_buckets', 'east')
    p.set(4, 3, 2, 'pendant'); p.set(4, 4, 2, 'cord'); p.set(8, 3, 5, 'pendant'); p.set(8, 4, 5, 'cord'); p.set(4, 3, 5, 'pendant'); p.set(4, 4, 5, 'cord')
    p.gable(0, W, 0, D, 6, 'grey', over=1, wall='wood_charred', side=1)
    p.box(1, 5, 1, W - 1, 5, D - 1, 'wood_amber') # (its ceiling: boards, with the smoke hole over the vats)
    p.box(3, 8, 3, 7, 8, 5, 'timber_wall'); [p.set(x, 8, 5, 'timber_wall', 'south') for x in range(3, 8)]; p.gable(3, 7, 3, 5, 9, 'teal', over=1, wall='wood_charred', side=1)
    p.set(2, 4, -1, 'canal_board_ai'); p.set(0, 1, -1, 'canal_tub'); p.set(5, 3, -1, 'canal_lamp_yanagi'); p.set(5, 1, -1, 'canal_buckets')
    p.check((0,), [], [((7, 1, 1), (9, 1, 4))]); return p

# ---- the ground, the banks and the water
def ground(p):
    for x in range(X1 + 1):
        p.set(x, 0, -6, 'kerb'); p.box(x, 0, -5, x, 0, -2, 'paving'); p.set(x, 0, -1, 'canal_setts'); p.box(x, 0, 0, x, 0, NORTH - 1, 'canal_setts'); p.box(x, 0, SOUTH + 1, x, 0, 37, 'canal_setts')
        for z in (NORTH, SOUTH): p.box(x, BED, z, x, LOW - 1, z, 'ishigaki'); p.box(x, LOW, z, x, LOW + 1, z, 'canal_wet'); p.set(x, -1, z, 'ishigaki'); p.set(x, 0, z, 'canal_stone')
        p.box(x, BED, 9, x, BED, 20, 'gravel')
        up = 2 <= x <= 13
        if 2 <= x <= 77: p.box(x, BED + 1, 9, x, LOW + up, 20, 'water')
    # where it comes out from under the next street, and goes in again: an arch in cut stone, barred, with a way over it
    for a, b, f in ((0, 1, 'east'), (78, 79, 'west')):
        p.box(a, BED, 9, b, 0, 20, 'canal_stone'); face = b if a == 0 else a
        for z in range(11, 19): p.box(face, BED + 1, z, face, -2 if z in (11, 18) else -1, z, 'canal_grille', f); p.box(a if a == 0 else b, BED + 1, z, a if a == 0 else b, -1, z, 'canal_void')
        for z in range(9, 21): p.set(face, 1, z, 'canal_parapet', f)
    # low stone landings along the foot of the quay, at the water's own height, and treads built out of the wall to get up from them
    p.box(17, BED, 20, 26, LOW, 20, 'canal_wet'); p.box(35, BED, 20, 47, LOW, 20, 'canal_wet'); p.box(66, BED, 20, 77, LOW, 20, 'canal_wet')
    for x, y in ((44, -2), (46, -1), (70, -2), (72, -1)): p.set(x, y, 20, 'canal_jut', 'north')

def steps(p):
    """The three ways down to the water."""
    # the wide one, from the quay: where boats put in and cloth was rinsed
    for x in range(19, 25):
        for i, z in enumerate((21, 20, 19)): p.set(x, -i, z, 'canal_stone_stairs', 'south', 'bottom'); p.box(x, BED, z, x, -i - 1, z, 'canal_stone' if i < 2 else 'canal_wet')
        p.box(x, BED, 18, x, LOW, 18, 'canal_wet')
    # the narrow one, down the alley between the tea house and the storehouse
    for x in range(47, 51):
        for i, z in enumerate((6, 7, 8)): p.set(x, -i, z, 'canal_stone_stairs', 'north', 'bottom'); p.box(x, LOW, z, x, -i - 1, z, 'canal_stone')
        p.box(x, BED, 9, x, LOW, 10, 'canal_wet')
    for x in (46, 51): p.box(x, LOW, 5, x, 0, 8, 'ishigaki')
    # and to the planks: two down each side
    for x in range(62, 66):
        for i, z in enumerate((7, 8)): p.set(x, -i, z, 'canal_stone_stairs', 'north', 'bottom'); p.box(x, LOW, z, x, -i - 1, z, 'canal_stone')
        for i, z in enumerate((21, 20)): p.set(x, -i, z, 'canal_stone_stairs', 'south', 'bottom'); p.box(x, BED, z, x, -i - 1, z, 'canal_stone')
    for x in (61, 66): p.box(x, LOW, 6, x, 0, 8, 'ishigaki')

def bridges(p):
    # Yanagi bridge: five wide, up in half steps and quarter to its crown and down again, a boat's height over the water
    lie = ((9, 'lo', 1), (10, 'hi', 1), (11, 'lo', 2), (12, 'hi', 2), (13, 'cap', 3), (14, 'flat', 3))
    for x in range(29, 34):
        for z in (9, 20): p.box(x, BED, z, x, 0, z, 'canal_stone')
        for z, k, y in lie: p.set(x, y, z, 'canal_arch_' + k, 'north'); p.set(x, y, 29 - z, 'canal_arch_' + k, 'south')
    for z, k, y in lie:
        u, d = ('u', 'd') if k != 'flat' else ('u', 'u')
        p.set(29, y + 1, z, f'canal_rail_{k}_{u}', 'east'); p.set(33, y + 1, z, f'canal_rail_{k}_{d}', 'west'); p.set(29, y + 1, 29 - z, f'canal_rail_{k}_{d}', 'east'); p.set(33, y + 1, 29 - z, f'canal_rail_{k}_{u}', 'west')
    for x in (29, 33):
        for z in (8, 21): p.set(x, 1, z, 'canal_newel')
    p.set(28, 1, 8, 'canal_bridgename', 'north'); p.set(34, 1, 21, 'canal_bridgename', 'south')
    for x in (30, 32): p.set(x, 0, 10, 'timber_beam', 'east'); p.set(x, 0, 19, 'timber_beam', 'east')
    # the planks: laid in three lengths that don't meet end to end, a hand over the water
    for a, z0, z1 in ((62, 9, 12), (64, 12, 16), (62, 16, 19)):
        for z in range(z0, z1 + 1):
            for x in (a, a + 1): p.set(x, -2, z, 'canal_gangway_leg' if z in (z0, z1) else 'canal_gangway', 'east')
        for z in (z0, z1):
            for x in (a, a + 1): p.box(x, BED + 1, z, x, LOW, z, 'canal_pile')
    for x, z in ((63, 11), (64, 14), (65, 14), (62, 18)): p.set(x, -2, z, 'play_loose', 'east')

def sluice(p):
    """Brick piers and iron leaves. The wide one's down and the narrow one on the far side; the one along the houses is up, and what comes under it turns the wheel."""
    for z in (11, 18): p.box(12, BED, z, 14, 0, z, 'canal_brick'); p.box(14, 1, z, 14, 4, z, 'canal_brick')
    for z in (8, 21): p.box(14, 1, z, 14, 4, z, 'canal_brick'); p.box(12, 0, z, 14, 0, z, 'canal_stone')
    p.box(12, 0, 9, 13, 0, 20, 'canal_plank'); [p.set(x, 0, z, 'canal_stone') for x in (12, 13) for z in (11, 18)]
    p.box(14, 5, 8, 14, 5, 21, 'canal_stone')
    for z in (*range(12, 18), 19, 20): p.box(14, BED + 1, z, 14, -1, z, 'canal_gate', 'east')
    for z in (9, 10): p.box(14, -2, z, 14, 0, z, 'canal_gate', 'east')
    for z, y in ((14, 0), (16, 0), (19, 0), (10, 1)): p.box(14, y, z, 14, 4, z, 'canal_screw'); p.set(14, 6, z, 'canal_winch')
    for z in range(9, 21): p.set(12, 1, z, 'rail_steel', 'east'); p.set(13, 1, z, 'rail_steel', 'west')
    for y in range(1, 6): p.set(13, y, 21, 'canal_rung', 'west')
    p.set(13, 2, 8, 'canal_keepout', 'west'); p.set(11, 1, 7, 'canal_notice'); p.set(11, 1, 22, 'canal_notice', 'south'); p.set(14, 3, 7, 'walllamp') ; p.set(14, 3, 22, 'walllamp', 'south')
    # the race: a wall a block wide beside the wheel, white water either side of it
    p.box(15, BED, 11, 26, LOW, 11, 'canal_wet')
    for x in range(15, 28):
        for z in (9, 10): (not 20 <= x <= 22 and (x < 20 or z == 9 or x % 2)) and p.set(x, -2, z, 'canal_foam', 'east')
    for i, j in WHEEL: p.set(21 - i, 1 + j, 9, f'canal_wheel_{i + 4}{j + 4}', 'east'); p.set(21 + i, 1 + j, 10, f'canal_wheel_{i + 4}{j + 4}', 'west')
    for x, y in ((25, 1), (17, 1), (24, 4), (18, 4), (21, 5), (24, -2), (18, -2)): p.set(x, y, 11, 'canal_handle', 'z')

def cellar(p):
    """Under the storehouse, at the water: a dock you'd have to lie flat in the boat to get into. A dyer's grandfather had things to land that the toll-keeper by the sluice needn't see."""
    p.box(51, BED, 0, 61, 0, 8, 'ishigaki'); p.box(52, LOW + 1, 1, 60, 0, 7, None); p.box(52, LOW, 1, 60, LOW, 7, 'canal_wet'); p.box(54, BED, 3, 57, BED, 8, 'gravel'); p.box(54, BED + 1, 3, 57, LOW, 8, 'water'); p.box(54, LOW + 1, 8, 57, -1, 8, None); p.box(53, 0, 8, 58, 0, 8, 'canal_stone')
    p.box(60, 1, 4, 60, 1, 6, None); p.stair(60, LOW + 1, 6, 'north', 4, 'canal_stone', under='canal_stone')
    p.box(56, LOW, 4, 56, LOW, 7, None)
    for z, n in ((4, 'canal_boat_stern'), (5, 'canal_boat'), (6, 'canal_boat_seat'), (7, 'canal_boat_bow')): p.set(56, LOW, z, n, 'south')
    for x, y, z, n, f in ((53, -2, 2, 'canal_lowtable_set', 'north'), (52, -2, 2, 'cushion', 'east'), (54, -2, 2, 'cushion', 'west'), (53, -2, 1, 'cushion', 'south'), (56, -2, 1, 'canal_taru', 'south'), (57, -2, 1, 'canal_taru', 'south'), (57, -1, 1, 'canal_taru', 'south'), (58, -2, 1, 'canal_drawer', 'south'), (58, -1, 1, 'canal_floorlamp', 'north'), (52, -2, 6, 'canal_tawara', 'north'), (52, -2, 7, 'canal_tawara', 'north'), (52, -1, 7, 'canal_nets', 'east'), (53, -2, 7, 'canal_bollard', 'north'), (59, -2, 7, 'canal_rolls', 'north') , (55, 0, 2, 'canal_lamp_yanagi', 'north'), (59, 0, 3, 'canal_lamp_yanagi', 'north'), (53, 0, 5, 'canal_lamp_yanagi', 'north')): p.set(x, y, z, n, f)

def boat(p, x, z, n, way='west'):
    """A punt `n` long in the water, its bow `way`, x its westmost block."""
    for i in range(n): k = i if way == 'west' else n - 1 - i; p.set(x + i, LOW, z, 'canal_boat_bow' if k == 0 else 'canal_boat_stern' if k == n - 1 else 'canal_boat_seat' if k == n - 2 else 'canal_boat', way)

def afloat(p):
    boat(p, 19, 17, 5); boat(p, 27, 15, 5, 'east'); boat(p, 68, 13, 5, 'east')
    # the barge, under the hoist: rice and sake aboard, canvas over what's just been let down, a straw cabin at the stern
    for x in range(51, 61):
        for z in range(11, 15): e = x in (51, 60); s = z in (11, 14); f = ('north' if z == 11 else 'south') if s else ('west' if x == 51 else 'east'); p.set(x, LOW, z, ('canal_barge_corner' + ('' if (x == 51) == (z == 11) else '_r') if e else 'canal_barge_side') if s else 'canal_barge_end' if e else 'canal_barge', f)
    for x, z, n, f in ((52, 12, 'canal_tawara', 'north'), (52, 13, 'canal_tawara', 'north'), (53, 13, 'canal_tawara', 'north'), (57, 13, 'canal_taru', 'south'), (57, 14, 'canal_taru', 'south')): p.set(x, -2, z, n, f)
    p.set(52, -1, 13, 'canal_tawara'); p.box(55, -2, 12, 56, -2, 13, 'play_mat'); p.box(58, -2, 12, 59, -2, 13, 'canal_toma', 'east')
    # turtles of stone across the pool; the stumps of the bridge that was here before; the eel man's boxes, awash; a duck and hers
    for x, z, f in ((6, 10, 'west'), (7, 13, 'east'), (6, 16, 'west'), (7, 19, 'east')): p.set(x, -2, z, 'canal_turtle', f)
    for x, z, y in ((42, 14, -2), (44, 17, -2)): p.box(x, BED + 1, z, x, LOW, z, 'canal_pile'); p.set(x, y, z, 'canal_pile_wet')
    for x, z in ((36, 18), (38, 17), (40, 18)): p.set(x, LOW, z, 'canal_livebox', 'north' if x % 4 else 'east')
    p.set(9, -1, 15, 'canal_duck', 'west'); p.set(10, -1, 15, 'canal_ducklings', 'west'); p.set(4, -1, 11, 'canal_duck', 'south')
    for z, k, a in ((17, 'ai', 67), (15, 'nami', 70), (19, 'beni', 72)):
        for x in range(a, a + 6): p.set(x, -2, z, 'canal_afloat_' + k)

def verandas(p):
    """What the houses hang out over the water behind."""
    # the tea house's floor, four deep on piles, a low rail with a way through it; under it a ledge nobody remembers
    p.box(35, 0, 9, 46, 0, 12, 'deck'); p.box(35, BED, 9, 46, LOW, 9, 'canal_wet'); pent(p, 34, 47, 4, 8, 'grey', 'south', 2)
    for x in (35, 39, 42, 46): p.box(x, BED + 1, 12, x, LOW, 12, 'canal_pile_wet'); p.box(x, LOW + 1, 12, x, -1, 12, 'canal_pile')
    for x in range(36, 46): x not in (39, 42) and p.set(x, -1, 12, 'tie')
    for x in range(35, 47): x not in (40, 41) and p.set(x, 1, 12, 'rail_wood')
    for z in (10, 11): p.set(35, 1, z, 'rail_wood', 'west'); p.set(46, 1, z, 'rail_wood', 'east')
    for x in (37, 44): p.set(x, 1, 10, 'canal_lowtable_set'); p.set(x - 1, 1, 10, 'cushion', 'east'); p.set(x + 1, 1, 10, 'cushion', 'west'); p.set(x, 1, 11, 'canal_floorlamp')
    for x in (36, 40, 44): p.set(x, 3, 10, 'canal_lamp_tea')
    for x in (37, 43): p.set(x, -1, 10, 'lantern_white')
    # the mill's landing stage
    p.box(26, 0, 9, 28, 0, 10, 'canal_plank'); p.box(26, BED + 1, 10, 26, -1, 10, 'canal_pile'); p.box(28, BED + 1, 10, 28, -1, 10, 'canal_pile'); p.set(26, 1, 10, 'canal_tub'); p.set(26, 3, 9, 'walllamp', 'south')
    # the Hayases': a boarded edge to sit along, a deck over it for the washing, persimmons strung under that
    p.box(66, 0, 9, 77, 0, 10, 'deck'); p.box(66, 4, 9, 77, 4, 11, 'canal_plank')
    for x in (66, 70, 74, 77): p.box(x, BED + 1, 11, x, LOW, 11, 'canal_pile_wet'); p.box(x, LOW + 1, 11, x, 3, 11, 'canal_pile'); p.box(x, LOW + 1, 10, x, -1, 10, 'canal_pile')
    for x in range(66, 78): p.set(x, 5, 11, 'balcony_rail_corner' if x in (66, 77) else 'balcony_rail', 'west' if x == 77 else 'south') if x not in (74, 75) else None
    for x, a, b in ((66, 9, 10), (77, 9, 10)):
        for z in (a, b): p.set(x, 5, z, 'balcony_rail', 'east' if x == 66 else 'west')
    for x in (67, 73): p.box(x, 5, 10, x, 6, 10, 'canal_washpost')
    for x in range(68, 73): p.set(x, 6, 10, 'canal_wash_1' if x % 2 else 'canal_wash_2')
    for x, l in ((67, 2), (68, 1), (69, 2), (72, 2), (73, 1), (75, 2), (76, 1)): p.box(x, 4 - l, 11, x, 3, 11, 'canal_kaki', 'y')
    p.set(68, 1, 10, 'cushion', 'south'); p.set(75, 1, 10, 'cushion', 'south'); p.set(69, 1, 10, 'canal_lowtable_set'); p.set(76, 3, 9, 'canal_lamp_yanagi'); p.set(70, 3, 9, 'canal_lamp_yanagi'); p.set(67, 5, 9, 'plant_1'); p.set(68, 7, 9, 'walllamp', 'south')

def frames(p):
    """Where the dyers hang their work: masts in the water and on the quay, a bamboo laid across from one to the other, two bolts to each, six long. And the tower: four floors of poles, the longest bolts of all down its face."""
    for i, x in enumerate((61, 67, 73)):
        p.box(x, BED + 1, 12, x, LOW, 12, 'canal_pile_wet'); p.box(x, LOW + 1, 12, x, 8, 12, 'canal_pile'); p.box(x, 1, 21, x, 8, 21, 'canal_pile'); p.set(x, 8, 12, 'canal_masthead_z'); p.set(x, 8, 21, 'canal_masthead'); [p.set(x, 8, z, 'bar_bamboo', 'z') for z in range(13, 21)]
        for z, k in ((14, ('ai', 'nami', 'kaki')[i]), (18, ('asagi', 'beni', 'ai')[i])): p.box(x, 3, z, x, 7, z, 'canal_bolt_' + k, 'y'); p.set(x, 2, z, f'canal_bolt_{k}_end', 'y')
    for a, b in ((61, 67), (67, 73)): p.box(a + 1, 8, 21, b - 1, 8, 21, 'line_rope', 'x')
    # the tower: stairs up its east side, a floor every four, open all round
    for x, z in ((74, 22), (74, 26), (78, 22), (78, 26)): p.box(x, 1, z, x, 15, z, 'canal_pile')
    for k in range(3):
        y = 4 * k; p.box(74, y + 4, 22, 76, y + 4, 26, 'canal_plank'); p.set(77, y + 4, 26, 'canal_plank'); p.set(77, y + 4, 22, 'canal_plank'); p.stair(77, y + 1, 25, 'north', 4, 'canal_plank', under=None, rail='left')
        for x in (74, 78):
            for z in (22, 26): p.set(x, y + 4, z, 'canal_pile')
        for x in (75, 76): p.set(x, y + 5, 26, 'rail_wood', 'south')
        for z in (23, 24, 25): p.set(74, y + 5, z, 'rail_wood', 'west') if z != 24 or k != 2 else None
        for z in range(22, 27): p.set(78, y + 5, z, 'rail_wood', 'east') if z not in (22, 26) else None
    p.gable(74, 78, 22, 26, 16, 'grey', over=1, side=1); p.box(74, 16, 22, 78, 16, 26, 'canal_plank')
    for x, z in ((75, 22), (76, 24)): p.set(x, 15, z, 'canal_lamp_yanagi')
    for y in (3, 7, 11): p.set(75, y, 24, 'canal_lamp_yanagi')
    for x in (74, 78): p.set(x, 12, 21, 'timber_beam', 'east')
    p.box(74, 12, 20, 78, 12, 20, 'bar_bamboo', 'x')
    for x, k in ((75, 'ai'), (76, 'nami'), (77, 'asagi')): p.box(x, 3, 20, x, 11, 20, 'canal_sheet_' + k, 'y'); p.set(x, 2, 20, f'canal_sheet_{k}_end', 'y')
    p.set(75, 14, 21, 'play_zip', 'north'); p.set(75, 15, 21, 'timber_beam', 'east'); p.set(75, 7, 11, 'play_zip', 'south'); p.box(75, 5, 11, 75, 6, 11, 'canal_washpost')

def yard(p):
    """Beaten earth, fifteen by fifteen, nothing on it: where the cloth's steamed on a dry day and the boys of three schools settle things on the others."""
    p.box(59, 0, 22, X1, 0, 36, 'canal_earth'); p.box(74, 0, 27, X1, 0, 36, 'gravel')
    for x in range(X1 + 1): # the back wall of it all, plaster under a cap of tiles; a way out to the lane, and one for the cart
        if 29 <= x <= 33 or 76 <= x <= 78: continue
        p.box(x, 1, 37, x, 2, 37, 'plaster_cream'); p.set(x, 3, 37, 'ridge_grey')
    for x in (28, 34, 75, 79): p.box(x, 1, 37, x, 3, 37, 'timber_wall')
    for x in (60, 64, 68, 72): p.box(x, 1, 36, x, 3, 36, 'canal_pile'); p.set(x, 4, 36, 'canal_masthead_x')
    for x in range(61, 72): x % 4 and p.set(x, 4, 36, 'bar_bamboo', 'x')
    for x, k in ((61, 'ai'), (62, 'ai'), (63, 'asagi'), (65, 'kaki'), (66, 'nami'), (67, 'nami'), (69, 'beni'), (70, 'ai'), (71, 'asagi')): p.box(x, 2, 36, x, 3, 36, 'canal_sheet_' + k, 'y'); p.set(x, 1, 36, f'canal_sheet_{k}_end', 'y')
    p.set(77, 1, 30, 'canal_well'); p.set(76, 1, 31, 'canal_tub'); p.set(78, 1, 31, 'canal_tub'); p.set(79, 1, 33, 'canal_tawara', 'west'); p.set(79, 1, 34, 'canal_tawara', 'west'); p.set(79, 2, 34, 'canal_tawara', 'west'); p.set(75, 1, 35, 'canal_buckets'); p.set(75, 1, 36, 'hydrangea'); p.set(79, 1, 28, 'canal_taru', 'west'); p.set(79, 1, 29, 'canal_taru', 'west')

def tree(p, x, z, h, lean, seed=0, over=-1, floor=3):
    """A willow: a trunk that leans over the water, a small loose crown, and fronds let down from all round it, long on the water's side."""
    y = 1
    for k in range(h): zz = z + lean * (1 if k > h // 2 else 0); p.set(x, y + k, zz, 'bark'); k == h // 2 + 1 and p.set(x, y + k - 1, zz, 'bark')
    cx, cy, cz = x, y + h, z + lean * 2; p.box(x, y + h - 1, min(z, cz), x, y + h - 1, max(z, cz), 'bark'); p.blob(cx, cy + 1, cz, 2.9, 'leaf_green', .62, seed, .04); p.blob(cx + (1 if seed % 2 else -1), cy, cz + lean, 2.3, 'leaf_green', .6, seed + 5, .04)
    low = {}
    for (a, b, c), (n, *_) in p.at.items():
        if n.startswith('leaf_green') and abs(a - x) < 6 and abs(c - cz) < 7: low[(a, c)] = min(b, low.get((a, c), 99))
    for (a, c), b in sorted(low.items()):
        if H(a, c, seed, 7) < .42: continue
        foot = over if 9 <= c <= 20 else floor; l = 2 + int(6 * H(a, c, seed, 8))
        for k in range(1, l + 1):
            if b - k < foot or (a, b - k, c) in p.at: break
            last = k == l or b - k - 1 < foot or (a, b - k - 1, c) in p.at; p.set(a, b - k, c, 'canal_willow' + ('_tip' if last else ''), 'y')

def dress(p):
    # the pocket garden
    for x in range(0, 11):
        for z in range(1, 8): (x < 4 or x > 8) and p.set(x, 0, z, 'turf')
    for x in range(0, 12): x not in (5, 6, 7) and p.set(x, 1, 8, 'canal_parapet')
    p.set(1, 1, 5, 'canal_jizo', 'east'); p.set(1, 1, 3, 'hydrangea'); p.set(1, 1, 7, 'hydrangea'); p.set(2, 1, 7, 'fern'); p.set(0, 1, 6, 'azalea'); p.set(0, 1, 2, 'shrub'); p.set(3, 1, 1, 'fern'); p.set(10, 1, 6, 'fern'); p.set(10, 1, 2, 'azalea'); p.set(9, 1, 1, 'shrub'); p.set(3, 1, 4, 'bench', 'east'); p.set(3, 1, 5, 'bench', 'east'); p.set(4, 1, 1, 'canal_andon'); p.set(8, 1, 7, 'canal_lifering')
    # the gatekeeper's hut, five square, brick to the sill
    p.box(2, 0, 28, 6, 0, 32, 'deck'); p.walls(2, 1, 28, 6, 3, 32, 'plaster_cream'); p.walls(2, 1, 28, 6, 1, 32, 'canal_brick'); p.box(4, 1, 28, 4, 2, 28, None); p.door(4, 1, 28, 'homedoor'); p.set(3, 2, 28, 'canal_koshi_up'); p.set(5, 2, 28, 'canal_koshi_up'); p.box(2, 4, 28, 6, 4, 32, 'canal_plank'); p.gable(2, 6, 28, 32, 5, 'grey', over=1, wall='plaster_cream', side=1)
    p.set(3, 1, 31, 'desk'); p.set(3, 1, 30, 'chair', 'south'); p.set(5, 1, 31, 'canal_kamado'); p.set(4, 3, 30, 'lantern_white'); p.set(5, 3, 27, 'walllamp'); p.set(6, 1, 27, 'canal_nets'); p.set(2, 1, 27, 'canal_buckets')
    p.set(1, 1, 24, 'bench', 'north'); p.set(2, 1, 24, 'bench', 'north'); p.set(4, 1, 22, 'canal_lifering', 'south')
    # the quay: willows and lamps along the water, benches under red paper, a banner for the boats
    for x, z, h, s in ((9, 22, 6, 1), (27, 22, 6, 2), (37, 22, 6, 3), (47, 22, 5, 4)): p.set(x, 0, z, 'soil'); tree(p, x, z, h, -1, s)
    p.set(8, 0, 4, 'soil'); tree(p, 8, 4, 6, 1, 6)
    for x in (16, 33, 42, 53): p.set(x, 1, 22, 'canal_andon')
    for x in (18, 25): p.set(x, 1, 21, 'canal_bollard')
    for x in (35, 45, 55, 58): p.set(x, 1, 21, 'canal_bollard')
    p.set(17, 1, 22, 'canal_flag_boat'); p.set(26, 1, 22, 'canal_flag_boat')
    for x in (11, 12, 15): p.set(x, 1, 23, 'canal_endai', 'south')
    p.set(14, 1, 23, 'canal_parasol_pole'); p.box(14, 2, 23, 14, 2, 23, 'canal_parasol_pole'); p.set(14, 3, 23, 'canal_parasol')
    # the lanes behind: what's kept there; the eel shop's wood store and the fan over it
    for x in (38, 42): p.box(x, 1, 35, x, 2, 35, 'canal_pile')
    for x, z, n, f in ((9, 34, 'aircon', 'south'), (12, 34, 'canal_tawara', 'south'), (15, 34, 'meters', 'south'), (20, 34, 'canal_kasa_ochre', 'south'), (22, 34, 'canal_kasa_sage', 'south'), (25, 34, 'bike', 'east'), (3, 36, 'canal_buckets', 'north'), (12, 36, 'plant_1', 'north'), (18, 36, 'plant_2', 'north'), (24, 36, 'hydrangea', 'north'), (37, 36, 'plant_2', 'north'), (45, 36, 'trash', 'north'), (46, 36, 'canal_tub', 'north')): p.set(x, 1, z, n, f)
    for x, z, f in ((13, 34, 'south'), (23, 34, 'south'), (41, 34, 'south') , (4, 33, 'south')): p.set(x, 3, z, 'walllamp', f) if (x, 3, z) not in p.at else None
    # between the bridge and the houses: what the street puts there
    p.set(34, 1, 3, 'vend_blue', 'west'); p.set(34, 1, 4, 'vend', 'west'); p.set(28, 1, 2, 'canal_andon'); p.set(28, 1, 30, 'bike_blue', 'south'); p.set(28, 3, 29, 'walllamp', 'east'); p.set(34, 3, 32, 'walllamp', 'west'); p.set(28, 1, 33, 'plant_1'); p.set(34, 1, 29, 'hydrangea'); p.set(34, 1, 30, 'plant_2')
    p.set(47, 3, 4, 'walllamp', 'east'); p.set(65, 3, 3, 'walllamp', 'west'); p.set(62, 1, 2, 'canal_buckets', 'east'); p.set(65, 1, 1, 'bike', 'north'); p.set(78, 1, 2, 'plant_1', 'east') ; p.set(78, 3, 5, 'walllamp', 'east')
    # the street: poles and their wires along the kerb, a lamp on each
    ps = (3, 19, 33, 48, 63, 77)
    for i, x in enumerate(ps): p.box(x, 1, -6, x, 9, -6, 'pole'); p.set(x, 5, -6, 'street_lamp', 'south'); p.set(x, 10, -6, 'pole_arms', 'east'); (i % 3 == 1) and p.set(x, 8, -6, 'pole_box')
    for a, b in zip(ps, ps[1:]):
        for x in range(a + 1, b): p.set(x, 10, -6, 'wire' if x in (a + 1, b - 1) else 'wire_low')
    p.set(11, 1, -6, 'bench', 'south'); p.set(12, 1, -6, 'bench', 'south'); p.set(41, 1, -6, 'postbox', 'south'); p.set(70, 1, -6, 'bike_sport', 'east'); p.set(26, 1, -6, 'plant_1'); p.set(56, 1, -6, 'plant_2')

def canal():
    p = Plan('canal_side'); ground(p); steps(p)
    for f, x, z in ((mill, 16, 0), (tea, 35, 0), (kura, 51, 0), (home, 66, 0), (dango, 8, 27), (kasa, 18, 27), (unagi, 35, 27), (dyers, 48, 27)): p.put(f(), x, 0, z)
    cellar(p); verandas(p); bridges(p); sluice(p); afloat(p); frames(p); yard(p); dress(p)
    p.box(56, 3, 12, 56, 10, 12, 'line_rope', 'y'); p.set(55, 12, 13, 'play_zip', 'west'); p.set(56, 12, 13, 'timber_beam', 'east'); p.set(15, 6, 13, 'play_zip', 'east'); p.set(14, 6, 13, 'canal_washpost')
    return p
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = canal(); p.check()
