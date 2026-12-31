"""Higashi Works, down by the tracks: a machine shop with a saw-tooth roof, a store on legs of steel, tanks, a gantry crane, and a yard big enough
for forty people to fall out in. Every roof can be got onto, and from one to the next."""
from plan import Plan
def works():
    p = Plan('works_higashi'); p.real = True; X, Z = 52, 40
    p.box(-2, 0, -2, X, 0, Z, 'concrete')
    for x in range(-2, X + 1):
        for z in (6, 14): p.set(x, 0, z, 'drain_grate' if z == 14 else 'road_edge', 'east')
    for x in range(2, 20, 4): p.box(x, 0, 16, x, 0, 20, 'road_yellow')
    # the wall round it: sheet metal on a block footing, a rolling gate, the name over it
    for x in range(-2, X + 1):
        for z in (-2, Z): p.set(x, 1, z, 'garden_wall'); p.box(x, 2, z, x, 3, z, 'metal_blue' if (x // 7) % 3 else 'metal_rust')
    for z in range(-1, Z): p.set(X, 1, z, 'garden_wall'); p.box(X, 2, z, X, 3, z, 'metal_grey'); p.set(-2, 1, z, 'garden_wall'); p.box(-2, 2, z, -2, 3, z, 'metal_grey')
    p.box(20, 1, -2, 29, 3, -2, None); [p.box(x, 1, -2, x, 5, -2, 'girder') for x in (19, 30)]; p.box(19, 6, -2, 30, 6, -2, 'girder'); p.set(23, 5, -2, 'board_works'); p.set(26, 5, -2, 'board_works')
    # the machine shop: 24 by 16, ribbed blue sheet on concrete, its roof three teeth with glass in every upright
    a, b, c, d = 1, 22, 20, 37
    p.walls(a, 1, c, b, 2, d, 'concrete'); p.walls(a, 3, c, b, 7, d, 'metal_blue'); p.box(a, 0, c, b, 0, d, 'concrete_dark')
    p.box(6, 1, c, 11, 3, c, None); [p.door(x, 1, c, 'garage') for x in range(6, 12)]; p.door(15, 1, c, 'steeldoor'); p.set(15, 3, c - 1, 'walllamp')
    p.win(2, 2, 3, 3, c, frame='dark'); p.win(18, 2, 19, 3, c, frame='dark')
    for z in (23, 28, 33): p.win(z, 2, z + 1, 3, a, 'west', frame='dark'); p.win(z, 2, z + 1, 3, b, 'east', frame='dark')
    for t in range(3): # (each tooth: up a step at a time going back, then straight down a wall of windows)
        z0 = c + 6 * t
        for i in range(6):
            y = 8 + i // 2
            for x in range(a, b + 1): p.set(x, y, z0 + i, 'metal_rust_slab' if (x + t) % 9 == 0 else 'metal_grey_slab', half='bottom' if i % 2 == 0 else 'top')
            for y2 in range(8, y): p.set(a, y2, z0 + i, 'metal_blue', 'west'); p.set(b, y2, z0 + i, 'metal_blue', 'east')
        if t < 2: p.box(a + 1, 8, z0 + 5, b - 1, 9, z0 + 5, 'clear')
    p.box(a, 8, d, b, 9, d, 'metal_blue')
    for z in (26, 32): p.set(11, 8, z, 'metal_grey'); p.box(12, 8, z, 12, 9, z, 'metal_grey') # (vents: and the way from one tooth over to the next)
    for x in (6, 16):
        for z in (24, 31): p.box(x, 1, z, x, 7, z, 'girder')
        for z in range(c + 1, d): p.set(x, 7, z, 'girder')
    for x, z in ((3, 23), (3, 28), (3, 33)): p.set(x, 1, z, 'lathe', 'east'); p.set(x + 1, 0, z, 'hazard')
    p.row(9, 1, 36, 'workbench workbench parts parts workbench'); p.set(10, 2, 36, 'tool_wall'); p.set(20, 1, 24, 'press', 'west'); p.set(20, 1, 29, 'press', 'west'); p.set(14, 1, 36, 'compressor'); p.set(18, 1, 35, 'tool_chest'); p.set(12, 1, 28, 'pallet'); p.set(12, 1, 29, 'pallet_load'); p.set(13, 1, 28, 'pallet_load')
    for x in (6, 16):
        for z in (22, 28, 34): p.set(x, 6, z, 'strip_light')
    for x in (8, 11): p.set(x, 5, c - 1, 'walllamp')
    for z in (24, 31): p.box(7, 7, z, 15, 7, z, 'girder'); p.set(9, 6, z, 'pendant'); p.set(13, 6, z, 'pendant')
    for z in (23, 28, 33): p.box(2, 7, z, 5, 7, z, 'girder'); p.box(17, 7, z, 21, 7, z, 'girder'); p.set(4, 5, z, 'pendant'); p.set(4, 6, z, 'cord'); p.set(19, 5, z, 'pendant'); p.set(19, 6, z, 'cord')
    # the store: two floors, raw concrete frame and rust-red sheet, a loading dock along it, steel stairs up the side to the roof
    a, b, c, d = 32, 48, 22, 36
    p.walls(a, 1, c, b, 8, d, 'metal_red'); p.box(a, 4, c, b, 4, d, 'concrete'); p.box(a, 8, c, b, 8, d, 'concrete'); p.box(a, 0, c, b, 0, d, 'concrete_dark')
    for x in (a, 40, b): p.box(x, 1, c, x, 8, c, 'concrete')
    p.box(34, 1, c, 38, 3, c, None); [p.door(x, 1, c, 'garage') for x in range(34, 39)]; p.box(42, 1, c, 46, 3, c, 'shutter'); p.set(36, 5, c - 1, 'board_soko'); p.set(44, 5, c - 1, 'board_soko')
    p.win(34, 6, 35, 7, c, frame='dark')
    p.win(42, 6, 43, 7, c, frame='dark')
    for x in range(34, 48, 3):
        for z in (27, 31): p.set(x, 1, z, 'pallet_load'); p.set(x + 1, 1, z, 'pallet_load'); (x + z) % 2 and p.set(x, 2, z, 'crate_stack')
    for x in (36, 44): p.set(x, 3, 25, 'strip_light'); p.set(x, 3, 32, 'strip_light')
    for x in (34, 40, 46): p.set(x, 3, 28, 'strip_light'); p.set(x, 7, 29, 'strip_light')
    for x in range(a, b + 1): p.set(x, 9, c, 'parapet', 'south'); p.set(x, 9, d, 'parapet')
    for z in range(c + 1, d): p.set(a, 9, z, 'parapet', 'east'); p.set(b, 9, z, 'parapet', 'west')
    # (it climbs to the end of the bridge, and the bridge is its landing: nothing's laid across the way up)
    for i in range(8): z = 21 + i; p.set(31, 1 + i, z, 'grate_step_l', 'south'); p.set(30, 1 + i, z, 'grate_step_r', 'south'); [p.set(30, k, z, 'timber_steel') for k in range(1, 1 + i) if i in (4, 7)]
    p.set(a, 9, 29, None); p.set(40, 9, 30, 'tank'); p.set(43, 9, 26, 'vent'); p.set(45, 9, 26, 'unit')
    # between them, a pipe bridge you can run along: from the store's roof over to the shop's
    p.box(23, 8, 29, 30, 8, 29, 'grate'); [p.set(x, 7, 29, 'pipe') for x in range(23, 32)]; p.box(26, 1, 29, 26, 7, 29, 'girder')
    for x in range(23, 31): p.set(x, 9, 30, 'rail_steel', 'north'); p.set(x, 8, 30, 'grate')
    p.set(31, 8, 29, 'grate') if (31, 8, 29) not in p.at else None
    # tanks by the west wall, ringed in ladder and pipe; the gantry over the yard; what lies about
    for cz in (4, 10):
        for x in range(1, 6):
            for z in range(cz - 2, cz + 3):
                if (x - 3) ** 2 + (z - cz) ** 2 <= 5: p.box(x, 1, z, x, 6, z, 'metal_white')
        p.box(2, 7, cz - 1, 4, 7, cz + 1, 'metal_grey_slab', half='bottom')
    p.box(3, 5, 7, 3, 5, 7, 'pipe', 'east'); [p.set(6, y, 4, 'drain', 'east') for y in range(1, 6)]
    for z in (3, 17): [p.box(x, 1, z, x, 9, z, 'girder') for x in (34, 46)]; p.box(34, 10, z, 46, 10, z, 'girder')
    for x in (34, 46): p.box(x, 10, 3, x, 10, 17, 'girder')
    for x, z in ((36, 3), (40, 3), (44, 3), (36, 17), (40, 17), (44, 17), (34, 7), (34, 13), (46, 7), (46, 13), (37, 10), (43, 10)): p.set(x, 9, z, 'pendant')
    p.box(34, 10, 9, 46, 10, 10, 'hazard'); [(p.box(x, 5, 9, x, 9, 9, 'chain_hoist', 'y'), p.set(x, 4, 9, 'hook', 'y')) for x in (35, 40, 45)] # (three hoists on the one beam: from hook to hook across the yard)
    for y, x0 in ((1, 36), (2, 37)): [p.box(x, y, 6, x, y, 9, 'metal_blue') for x in range(x0, x0 + 3)]
    for k, (x, z) in enumerate(((8, 2), (9, 2), (9, 3), (12, 3), (13, 3), (24, 34), (25, 35), (50, 20), (49, 19), (28, 24))): p.set(x, 1, z, ('drum', 'drum', 'pallet_load', 'pallet', 'crate_stack')[k % 5], ('north', 'east')[k % 2])
    for x, z in ((14, 8), (18, 10), (31, 12)): p.set(x, 1, z, 'cone')
    for i in range(3): p.set(24, 1 + i, 37 - i, 'metal_rust'); p.box(24, 1, 37 - i, 24, 1 + i, 37 - i, 'metal_rust')
    p.set(42, 1, 10, 'spool'); p.set(44, 1, 13, 'spool', 'east')
    # up onto the machine shop from the yard: skip, crates, unit, duct
    for i, n in enumerate(('skip', 'crate_stack', 'ledge', 'unit', 'ledge', 'duct_run', 'ledge', 'ledge')): p.set(23, 1 + i, 21 + i, n, 'east'); (n == 'crate_stack') and p.set(23, i, 21 + i, 'crate_stack', 'east')
    return p
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = works(); st = (25, 1, -1); p.check((0, 4), [], [(st, b) for b in ((9, 1, 26), (36, 1, 25), (40, 9, 25), (26, 9, 29), (10, 9, 21), (10, 9, 27), (10, 1, 30))]); p.save()
    for x, z, f in ((4, 23, 'west'), (4, 28, 'west'), (4, 33, 'west'), (19, 24, 'east'), (19, 29, 'east'), (10, 35, 'south')): p.spot('works', 'work', x, 1, z, f)
    p.spot('soko', 'work', 36, 1, 29, 'west'); p.spot('soko', 'work', 39, 1, 25, 'south'); p.spot('soko', 'work', 42, 1, 29, 'east')
    for x, z, f in ((28, 6, 'south'), (30, 6, 'west'), (22, 12, 'south'), (15, 18, 'south')): p.spot('yard', 'stand', x, 1, z, f)
    p.spot('gate', 'edge', 25, 1, -1); p.people(st)
    v = [('w1', (10, 16, -20), (27, 5, 18), 60, False), ('w2', (27, 5, 3), (30, 6, 28), 78, False)]
    with cf.ThreadPoolExecutor(2) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (1300, 860), j[4]), v))
