"""Hinata Mall, as much of it as anyone needs: the doors, a shop either side of them, and the food court. The rest is there to be
seen and not gone into, each for a reason: wings behind shutters and builders' boards, an escalator waiting for its engineer, a gallery nobody's opened yet."""
from plan import Plan
W, D, H = 46, 34, 9 # (x 0..46, z 0..34; the hall's nine high)

def mall():
    p = Plan('mall_hinata'); M = 23
    p.box(-4, 0, -8, W + 4, 0, D + 3, 'paving'); p.box(0, 0, 0, W, 0, D, 'floor_mall'); p.walls(0, 1, 0, W, H + 1, D, 'panel_cream')
    for x in range(-4, W + 5): p.set(x, 0, -8, 'kerb')
    # the front: brick to the knee and pale panels over it, two great shop windows, the doors between under a canopy with the name on it
    p.box(0, 1, 0, W, 1, 0, 'paving_brick')
    for a, b in ((3, 14), (32, 43)):
        for x in range(a, b + 1):
            for y in (1, 2, 3, 4): p.set(x, y, 0, 'shop_glass_foot' if y == 1 else 'shop_glass_top' if y == 4 else 'shop_glass')
    p.box(19, 1, 0, 27, 5, 0, None)
    for x in range(19, 28):
        for y in range(1, 6):
            if 21 <= x <= 25 and y < 3: continue
            p.set(x, y, 0, 'shop_glass_top' if y in (3, 5) else 'shop_glass_foot' if y == 1 else 'shop_glass')
    for x in range(21, 26): p.door(x, 1, 0, 'autodoor', side='left' if x < 23 else 'right')
    p.box(17, 6, -3, 29, 6, 0, 'concrete_slab', half='bottom'); [p.box(x, 1, -3, x, 5, -3, 'pillar') for x in (17, 29)]
    for i, x in enumerate((21, 23, 25)): p.set(x, 7, -1, f'mall_{i}')
    for x in (7, 11, 33, 37):
        p.win(x + 1, 7, x + 2, 8, 0, frame='dark')
    for x in (19, 23, 27): p.set(x, 5, -2, 'downlight')
    # (piers of brown tile the height of it, a dark band along the top, a banner either side of the doors)
    for x in (1, 2, 15, 16, 30, 31, 44, 45): p.box(x, 1, -1, x, H, -1, 'tile_brown')
    p.box(0, H + 1, -1, W, H + 1, -1, 'concrete_dark'); p.box(3, 5, -1, 14, 5, -1, 'concrete_dark_slab', half='top'); p.box(32, 5, -1, 43, 5, -1, 'concrete_dark_slab', half='top')
    p.set(5, 6, -1, 'store_sora'); p.set(41, 6, -1, 'store_roku'); p.set(18, 1, -5, 'planter'); p.set(28, 1, -5, 'planter'); [p.set(x, 4, -1, 'downlight') for x in (5, 9, 13, 33, 37, 41)]; [p.set(x, 5, -1, 'walllamp') for x in (0, 46)]; p.set(33, 3, 11, 'walllamp', 'south'); p.set(35, 3, 11, 'walllamp', 'south')
    # two shops, each open wide to the way in: clothes on the left, shoes on the right
    p.box(16, 1, 1, 16, H, 10, 'panel_cream'); p.box(30, 1, 1, 30, H, 10, 'panel_cream'); p.box(1, 1, 10, 15, H, 10, 'panel_cream'); p.box(31, 1, 10, W - 1, H, 10, 'panel_cream')
    for x in (16, 30): p.box(x, 1, 3, x, 3, 8, None)
    p.set(17, 4, 5, 'store_sora', 'east'); p.set(29, 4, 5, 'store_roku', 'west')
    p.box(1, 0, 1, 15, 0, 9, 'deck'); p.box(1, 5, 1, 15, 5, 9, 'ceiling'); p.box(31, 5, 1, W - 1, 5, 9, 'ceiling')
    for x in (4, 7, 10, 13): p.set(x, 1, 1, 'mannequin')
    for x, z in ((4, 4), (5, 4), (8, 4), (9, 4), (4, 7), (5, 7), (8, 7), (9, 7), (12, 5)): p.set(x, 1, z, 'clothes_rack')
    for z in (3, 4, 6, 7): p.set(1, 1, z, 'clothes_rack', 'east'); p.set(1, 2, z, 'clothes_rack', 'east')
    p.set(12, 1, 8, 'counter', 'north'); p.set(13, 1, 8, 'counter', 'north'); p.set(3, 1, 9, 'fitting'); p.set(5, 1, 9, 'fitting'); p.set(7, 1, 9, 'fitting'); p.set(15, 1, 1, 'plant_1'); p.set(9, 1, 9, 'glass_mirror'); p.set(10, 1, 9, 'glass_mirror')
    for z in range(2, 9): p.set(W - 1, 1, z, 'shoe_wall', 'west'); p.set(W - 1, 2, z, 'shoe_wall', 'west')
    for x in range(34, 44): p.set(x, 1, 9, 'shoe_wall'); p.set(x, 2, 9, 'shoe_wall')
    for x in (35, 36, 39, 40): p.set(x, 1, 5, 'bench_round')
    for x in (34, 38, 42): p.set(x, 1, 1, 'mannequin')
    p.set(32, 1, 8, 'counter', 'east'); p.set(32, 1, 7, 'counter', 'east'); p.set(31, 1, 1, 'plant_2')
    # the way in, and a board that says where things are
    p.set(18, 1, 2, 'planter'); p.set(28, 1, 2, 'planter'); p.set(18, 1, 9, 'mall_map', 'east'); p.set(28, 1, 9, 'bench', 'west'); p.set(28, 1, 8, 'bench', 'west')
    # the hall: a long skylight over it, columns, and round the sides a gallery with its shutters down
    p.box(1, H + 1, 1, W - 1, H + 1, D - 1, 'panel_cream'); p.box(17, H + 1, 13, 29, H + 1, 26, 'clear')
    for x in range(17, 30, 4): p.box(x, H + 1, 13, x, H + 1, 26, 'metal_grey')
    for x in (3, 8, 13, 33, 38, 43):
        for z in (13, 18, 23): p.set(x, H, z, 'strip_light')
    for x in (12, 34):
        for z in (13, 26): p.box(x, 1, z, x, H, z, 'tile_cream')
    for a, b, wall, f in ((1, 6, 0, 'east'), (40, 45, W, 'west')):
        p.box(a, 5, 11, b, 5, 28, 'floor_mall'); e = b if a == 1 else a
        for z in range(11, 29): p.set(e, 6, z, 'rail_glass', 'west' if a == 1 else 'east'); (z % 6 != 4) and p.box(wall, 6, z, wall, 8, z, 'shutter')
        for z in range(12, 28, 3): p.set(3 if a == 1 else 41, 4, z, 'downlight'); a > 1 and p.set(44, 4, z, 'downlight'); p.set(3 if a == 1 else 43, 9, z, 'strip_light')
    # under it on the left: three units shut. On the right: the wing, boarded off for the builders
    for z in range(12, 28):
        if z % 5: p.box(0, 1, z, 0, 3, z, 'shutter_green' if 16 < z < 20 else 'shutter')
    p.set(1, 4, 13, 'store_blank', 'east'); p.set(1, 4, 18, 'store_blank', 'east'); p.set(1, 4, 23, 'store_blank', 'east')
    for z in range(12, 28): p.set(42, 1, z, 'hoarding' if z % 6 else 'hoarding_note', 'west'); p.set(42, 2, z, 'hoarding_top' , 'west'); p.set(42, 3, z, 'hoarding_top', 'west'); p.set(42, 4, z, 'hoarding_top', 'west')
    p.set(41, 1, 13, 'cone'); p.set(41, 1, 26, 'cone'); p.set(41, 1, 19, 'barrier', 'west'); p.set(41, 1, 20, 'barrier', 'west')
    # the escalator up to the gallery, roped off
    for i in range(5):
        for z in (24, 25): p.set(11 - i, 1 + i, z, 'escalator_r' if z == 24 else 'escalator', 'west'); [p.set(11 - i, k, z, 'metal_grey') for k in range(1, 1 + i)]
    for z in (24, 25): p.set(12, 1, z, 'barrier', 'east'); p.set(6, 6, z, None)
    p.set(13, 1, 25, 'cone')
    for x in (15, 19, 27, 31):
        for z in (15, 21, 27): p.set(x, 5, z, 'pendant'); p.box(x, 6, z, x, H, z, 'cord')
    for x, z in ((23, 12), (23, 18), (23, 24), (20, 4), (26, 4), (23, 8), (9, 14), (9, 21), (38, 14), (38, 21), (8, 27), (37, 27)): p.set(x, 5, z, 'pendant'); p.box(x, 6, z, x, H, z, 'cord')
    for x in (4, 8, 12, 34, 38, 42): p.set(x, 4, 3, 'strip_light'); p.set(x, 4, 7, 'strip_light')
    # the food court: five counters across the back, each its own kitchen; trays, tables, a row of planters down the middle
    p.box(1, 1, 29, W - 1, H, 29, 'panel_cream')
    for k, a in zip(('ramen', 'tako', 'curry', 'burger', 'crepe'), (3, 11, 19, 27, 35)):
        p.box(a, 1, 29, a + 6, 3, 29, None); p.box(a, 4, 30, a + 6, 4, D - 1, 'ceiling'); p.set(a + 2, 4, 28, 'stall_' + k); p.set(a + 5, 4, 28, 'stall_' + k)
        for x in range(a, a + 6): p.set(x, 1, 29, 'counter')
        p.set(a + 1, 2, 29, 'till'); p.set(a + 3, 2, 29, 'food_' + k); p.set(a + 4, 2, 29, 'trays')
        p.row(a, 1, 32, 'fridge_home stove stove kitchen sink parts shelf'); p.set(a + 3, 3, 32, 'hood'); p.set(a + 2, 3, 32, 'hood'); p.box(a, 1, 33, a + 6, 4, 33, 'tile_white'); p.box(a + 7, 1, 30, a + 7, 4, D - 1, 'tile_white'); p.box(a - 1, 1, 30, a - 1, 4, D - 1, 'tile_white')
    n = 0
    for z in (14, 17, 20, 23, 26):
        for x in (15, 19, 27, 31, 36) if z < 24 else (16, 20, 27, 31, 36):
            n += 1; p.set(x, 1, z, 'court_table_set' if n % 3 == 0 else 'court_table'); p.set(x - 1, 1, z, 'court_chair', 'east'); p.set(x + 1, 1, z, 'court_chair', 'west')
    for z in range(14, 25): (z % 4 != 1) and p.set(23, 1, z, 'planter')
    p.set(10, 1, 27, 'bin', 'east'); p.set(38, 1, 28, 'bin'); p.set(39, 1, 28, 'bin'); [p.set(x, 1, 11, n, 'south') for x, n in ((7, 'vend'), (8, 'vend_blue'), (9, 'vend'))]; p.set(10, 1, 11, 'bin', 'south')
    for x, z in ((2, 28), (39, 12), (14, 11), (32, 11)): p.set(x, 1, z, 'planter')
    # the roof, and what's outside it
    for x in range(W + 1): p.set(x, H + 2, 0, 'coping', 'east'); p.set(x, H + 2, D, 'coping', 'east')
    for z in range(1, D): p.set(0, H + 2, z, 'coping'); p.set(W, H + 2, z, 'coping')
    for x in (4, 5, 8, 9, 38, 39, 42): p.set(x, H + 2, 20, 'unit'); p.set(x, H + 2, 6, 'duct')
    for x in (2, 8, 38, 44): p.set(x, 1, -6, 'planter')
    for x in (12, 13, 33, 34): p.set(x, 1, -6, 'bench', 'south')
    for x, k in ((3, 'bike'), (4, 'bike_blue'), (5, 'bike_sport'), (6, 'bike')): p.set(x + 26 + 8, 1, -2, k)
    return p
STANDS = {'ramen': (6, 31), 'tako': (14, 31), 'curry': (22, 31), 'burger': (30, 31), 'crepe': (38, 31)}
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = mall(); st = (23, 1, -4); p.check((0, 5), [(23, 2, 12)], [(st, b) for b in ((23, 1, 12), (7, 1, 6), (36, 1, 7), (14, 1, 22), (34, 1, 27), (6, 1, 28), (38, 1, 27))]); p.save()
    p.zone('front', -4, -8, 50, -1); p.zone('roku', 31, 1, 45, 9); p.zone('hall', 26, 1, 29, 10); p.zone('court', 12, 12, 38, 28)
    for k, (x, _) in STANDS.items(): x -= 1; k = 'noodles' if k == 'ramen' else k; p.spot(k, 'work', x, 1, 30, 'north'); p.spot(k, 'buy', x, 1, 28, 'south')
    p.spot('sora', 'work', 12, 1, 9); p.spot('sora', 'buy', 12, 1, 7, 'south'); p.spot('roku', 'work', 31, 1, 8, 'east'); p.spot('roku', 'buy', 33, 1, 8, 'west')
    for x, z, f in ((4, 5, 'north'), (8, 5, 'north'), (5, 6, 'south'), (9, 6, 'south'), (2, 4, 'west'), (2, 7, 'west'), (10, 8, 'south')): p.spot('sora', 'browse', x, 1, z, f)
    for x, z, f in ((44, 3, 'east'), (44, 6, 'east'), (36, 8, 'south'), (40, 8, 'south'), (43, 8, 'south')): p.spot('roku', 'browse', x, 1, z, f)
    for x, z, f in ((19, 9, 'west'), (22, 12, 'south'), (8, 12, 'north'), (12, 20, 'north'), (39, 16, 'east')): p.spot('hall', 'browse', x, 1, z, f)
    p.spot('gate', 'edge', -3, 1, -7, 'east'); p.spot('gate', 'edge', 49, 1, -7, 'west'); p.people(st)
    v = [('m1', (6, 9, -22), (24, 5, 2), 62, False), ('m2', (23, 7.6, 11.5), (22, 2.6, 28), 82, False)]
    with cf.ThreadPoolExecutor(2) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (1300, 860), j[4]), v))
