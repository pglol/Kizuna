"""Higashi Station, the end of the line, and the yard behind it. A plaster-and-timber hall with an old clock over its door; gates onto platform 1;
a footbridge over to the island; a new train and an old one stood with their doors open; then the crossing, the signal box, a turntable decked over
level with the ground (that's the ring), Number Seven asleep in her shed, the tunnel shut for inspection, and a covered wagon in the last siding
that Sabi have made themselves at home in. Tracks lie along x: T1 z 14..18, T2 z 24..28, T3 z 30..34. The street's to the north."""
from plan import Plan
from kit import H
T1, T2, T3 = 16, 26, 32
X1, Z0, Z1 = 99, -6, 37      # (x 0..99, z -6..37, the pavement with it)
BR = 51                      # the footbridge, x 51..53; its floor at 9
CAR = 'NCBDDSSSDDSSSDDPE'    # a carriage, front to back: nose, cab, cab wall, doors, seats, the end

def ground(p):
    p.box(0, 0, 0, X1, 0, Z1, 'station_cinder'); p.box(0, 0, 0, 56, 0, 8, 'paving'); p.box(0, 0, 14, X1, 0, 18, 'station_ballast'); p.box(0, 0, 24, X1, 0, 34, 'station_ballast')
    p.box(0, 0, Z0, X1, 0, -1, 'paving')
    for x in range(X1 + 1): p.set(x, 0, Z0, 'kerb')
    p.box(63, 0, 1, 87, 0, 7, 'concrete'); p.box(0, 0, 9, 55, 0, 13, 'concrete_dark'); p.box(0, 0, 19, 55, 0, 23, 'concrete_dark')
    for c, a, b in ((T1, 4, 69), (T2, 4, 98), (T3, 2, 98)):
        for x in range(a, b + 1): p.set(x, 0, c - 1, 'station_track'); p.set(x, 0, c, 'station_track_mid'); p.set(x, 0, c + 1, 'station_track')
    # points: a line off T2 over to T3, a quarter of a block across for every block along
    for i in range(24):
        x = 66 + i; a = 8 + 4 * i # (sixteenths, from the middle of the north rail's block)
        for k, r in enumerate((T2 - 1, T2 + 1)):
            z, o = r + a // 16, a % 16 // 4; n = p.at.get((x, 0, z), ('',))[0]
            p.set(x, 0, z, f'station_points_x{o}' if n == 'station_track' and i not in (0, 23) else f'station_points_{o}')
        for z in range(T2 - 1 + a // 16, T2 + 2 + a // 16):
            if p.at[(x, 0, z)][0] == 'station_ballast': p.set(x, 0, z, 'station_track_mid')

def turntable(p, cx=79, cz=T1):
    """Seventeen across and level with the ground: plate, with the track over it."""
    import kit
    for i in range(-8, 9):
        for j in range(-8, 9):
            if i * i + j * j <= 72: p.set(cx + i, 0, cz + j, 'station_plate')
    for (i, j) in ((int(n[12]), int(n[13])) for n in kit.BLOCKS if n.startswith('station_rim_')):
        for t, f in enumerate(('north', 'east', 'south', 'west')):
            x, z = i, j
            for _ in range(t): x, z = -z, x
            p.set(cx + x, 0, cz + z, f'station_rim_{i}{j}', f)
    for x in range(cx - 8, cx + 9):
        for z in (cz - 1, cz + 1): p.set(x, 0, z, 'station_deck')
        p.set(x, 0, cz, 'deck')

def train(p, k, x0, c, north, south, panto=9):
    """Two carriages of `k`, coupled, from x0 on along the line at z=c; `north`, `south`: which doors stand open (0..5)."""
    q, n = 'station_' + k + '_', len(CAR); L = 2 * n + 1
    row = CAR + 'G' + CAR[::-1]; d = -1
    for i, t in enumerate(row):
        x = x0 + i; first = i < n; j = i if first else L - 1 - i; front, back = ('east', 'west') if first else ('west', 'east') # (`front`: turned to look out of its own nose; `back`: into the carriage from its far end)
        if t == 'D' and (i == 0 or row[i - 1] != 'D'): d += 1
        if t == 'G':
            for z in (c - 1, c, c + 1): p.set(x, 1, z, 'station_gangway'); p.set(x, 4, z, 'station_bellows_top')
            for y in (2, 3): p.set(x, y, c - 1, 'station_bellows', 'south'); p.set(x, y, c + 1, 'station_bellows')
            continue
        wheel, mid = j in (3, 5, 12, 14), j in (4, 13)
        for z, f in ((c - 2, 'south'), (c + 2, 'north')): p.set(x, 1, z, q + ('bogie' if wheel else 'bogie_mid' if mid else 'floor_gear' if 7 <= j <= 10 else 'floor_side'), f)
        for z, f in ((c - 1, 'west'), (c + 1, 'east')): p.set(x, 1, z, ('station_wheels_b' if k == 'b' else 'station_wheels') if wheel else q + 'floor', f if wheel else 'north')
        p.set(x, 1, c, q + 'floor')
        for z in (c - 1, c, c + 1): p.set(x, 5, z, q + ('roof_lamp' if z != c and t != 'N' else 'roof'), 'east')
        p.set(x, 5, c - 2, q + 'roof_side', 'south'); p.set(x, 5, c + 2, q + 'roof_side')
        if t == 'N': [p.set(x, 5, c - 2 + m if first else c + 2 - m, q + ('roof_corner_r' if m == 0 else 'roof_corner_l' if m == 4 else 'roof_side'), front) for m in range(5)]
        for z, f, on in ((c - 2, 'south', north), (c + 2, 'north', south)):
            if t in 'SP': p.set(x, 2, z, q + ('seat_kept' if t == 'P' else 'seat'), f); p.set(x, 3, z, q + 'win', f); p.set(x, 4, z, q + f'rack_{(i + (z > c)) % 3}', f)
            elif t in 'DC':
                if t == 'C' or d not in on: p.set(x, 2, z, q + 'door', f); p.set(x, 3, z, q + 'doorup', f)
                p.set(x, 4, z, q + 'over', f)
            elif t == 'B': [p.set(x, y, z, q + 'pillar_' + u, f) for y, u in ((2, 'low'), (3, 'mid'), (4, 'top'))]
            elif t == 'E': [p.set(x, y, z, q + 'end_' + u, back) for y, u in ((2, 'low'), (3, 'mid'), (4, 'top'))]
        if t == 'E':
            for z in (c - 1, c + 1): [p.set(x, y, z, q + 'end_' + u, back) for y, u in ((2, 'low'), (3, 'mid'), (4, 'top'))]
            p.set(x, 4, c, q + 'end_top', back)
        if t == 'B':
            for z in (c - 1, c + 1): p.set(x, 2, z, q + 'bulkhead', back); p.set(x, 3, z, q + 'bulkhead_win', back)
            for z in (c - 1, c, c + 1): p.set(x, 4, z, q + 'bulkhead_top', 'east' if first else 'west')
            p.door(x, 2, c, 'steeldoor', 'east' if first else 'west')
        if t == 'C': p.set(x, 2, c + 1 if first else c - 1, 'stool')
        if t == 'N':
            for m in range(5): [p.set(x, y, c - 2 + m if first else c + 2 - m, f'station_{k}_face_{m}{u}', front) for y, u in ((2, 'low'), (3, 'mid'), (4, 'top'))]; p.set(x, 1, c - 2 + m, q + 'floor_side', front)
            p.set(x + (-1 if first else 1), 1, c, 'station_coupler', front)
        if t in 'DSP' and 3 <= j <= 15: # (the rail the straps hang from runs unbroken from one end to the other)
            for z in (c - 1, c + 1): p.set(x, 4, z, 'bar_steel', 'x'); t in 'SP' and p.set(x, 3, z, 'station_straps')
            if j in (6, 11): p.set(x, 4, c, 'station_hang' if k == 'a' or j == 11 else 'station_fan', 'east')
            if j == 8: [p.set(x, y, c, 'bar_steel', 'y') for y in (2, 3, 4)]
        if k == 'a' and j in (5, 6, 11, 12): [p.set(x, 6, z, 'station_cooler') for z in (c - 1, c, c + 1)]
        if k == 'b' and j in (4, 7, 11, 14): p.set(x, 6, c, 'station_vent')
        if first and i == panto: p.set(x, 6, c, 'station_pantograph', 'east')

def wagon(p, x0, n, c=T3):
    for i in range(n):
        x = x0 + i; j = min(i, n - 1 - i); wheel, frame = j in (1, 3), 1 <= j <= 3
        for z, f in ((c - 2, 'south'), (c + 2, 'north')): p.set(x, 1, z, 'station_wagon_frame' if frame else 'station_wagon_side', f)
        for z, f in ((c - 1, 'west'), (c + 1, 'east')): p.set(x, 1, z, 'station_wagon_wheels' if wheel else 'station_wagon', f if wheel else 'north')
        p.set(x, 1, c, 'station_wagon')

def box(p, x0, n, k, c=T3, through=False):
    """A freight container, `n` long; `through`: its doors are open at both ends."""
    for y, u in ((2, 'foot_'), (3, ''), (4, ''), (5, 'top_')): p.box(x0, y, c - 2, x0 + n - 1, y, c + 2, f'station_ctn_{u}{k}')
    if through: p.box(x0, 2, c - 1, x0 + n - 1, 4, c + 1, None); p.box(x0, 1, c - 1, x0 + n - 1, 1, c + 1, 'station_wagon')

def goods(p):
    # the west half, behind platform 2: a brake van, two flats of containers, a tank wagon
    wagon(p, 5, 7); wagon(p, 13, 13); wagon(p, 27, 13); wagon(p, 41, 11)
    for x in range(6, 11):
        for z, f in ((T3 - 2, 'south'), (T3 + 2, 'north')): [p.set(x, y, z, 'station_van_win' if y == 3 and x in (7, 9) else 'station_van_side', f) for y in (2, 3, 4)]
    for x0, k in ((13, 'a'), (17, 'b'), (21, 'a')): box(p, x0, 4, k)
    box(p, 27, 6, 'c', through=True); box(p, 34, 5, 'b')
    for x in range(41, 52):
        p.set(x, 2, T3 - 2, 'station_oil_low', 'south'); p.set(x, 2, T3 + 2, 'station_oil_low'); p.box(x, 2, T3 - 1, x, 5, T3 + 1, 'station_oil'); p.box(x, 3, T3 - 2, x, 4, T3 + 2, 'station_oil'); p.set(x, 5, T3 - 2, 'station_oil_up', 'south'); p.set(x, 5, T3 + 2, 'station_oil_up')

def platforms(p):
    for z0, z1 in ((9, 13), (19, 23)): p.box(1, 1, z0, 55, 1, z1, 'station_wall')
    p.box(1, 1, 9, 3, 1, 23, 'station_wall'); p.box(41, 1, 4, 55, 1, 8, 'station_wall')
    for x in range(4, 56): p.set(x, 1, 13, 'station_edge', 'south'); p.set(x, 1, 19, 'station_edge'); p.set(x, 1, 23, 'station_edge', 'south'); p.set(x, 1, 12, 'tactile'); x < 42 and p.set(x, 1, 20, 'tactile') and None
    # platform 1's roof, in under the hall's eaves; platform 2's, two wings on a row of posts
    for x in range(12, 41): p.set(x, 5, 11, 'station_canopy'); p.set(x, 5, 12, 'station_canopy_lamp' if x % 4 == 1 else 'station_canopy'); p.set(x, 5, 13, 'station_canopy_edge', 'south')
    for x in (13, 20, 32, 39): p.set(x, 2, 11, 'station_post_foot'); p.set(x, 3, 11, 'station_post'); p.set(x, 4, 11, 'station_post_top')
    for x in range(6, 41):
        p.set(x, 6, 19, 'station_wing_out'); p.set(x, 6, 20, 'station_wing_in'); p.set(x, 6, 21, 'station_wing_lamp' if x % 4 == 2 else 'station_wing_mid', 'east'); p.set(x, 6, 22, 'station_wing_in', 'south'); p.set(x, 6, 23, 'station_wing_out', 'south')
    for x in (10, 17, 24, 31, 38): p.set(x, 2, 21, 'station_post_foot'); p.box(x, 3, 21, x, 4, 21, 'station_post'); p.set(x, 5, 21, 'station_post_top')

def bridge(p):
    """The footbridge: up from each platform, over the wires; and the old footway on from it over the goods line, shut because its boards have gone."""
    for z in (5, 20):
        for i in range(8):
            x, y = 43 + i, 2 + i
            for j, u in ((0, '_l'), (1, ''), (2, '_r')):
                p.set(x, y, z + j, 'station_step' + u, 'east'); p.set(x, y + 4, z + j, 'station_slope_lamp' if j == 1 and i % 3 == 1 else 'station_slope', 'east')
                if y > 2: p.box(x, 2, z + j, x, y - 1, z + j, 'plaster_cream')
            for j, f in ((0, 'south'), (2, 'north')): [p.set(x, y + h, z + j, n, f) for h, n in ((1, 'station_clad'), (2, 'station_clad_glass'), (3, 'station_clad_top'))]
    for z in range(4, 24):
        for x in range(BR, BR + 3): p.set(x, 9, z, 'station_girder'); p.set(x, 13, z, 'station_canopy_lamp' if x == BR + 1 and z % 4 == 2 else 'station_canopy_edge' if x != BR + 1 else 'station_canopy', 'west' if x == BR else 'east' if x == BR + 2 else 'north')
        for x, f in ((BR, 'east'), (BR + 2, 'west')):
            if x == BR and (5 <= z <= 7 or 20 <= z <= 22): continue
            for y, n in ((10, 'station_clad'), (11, 'station_clad_glass'), (12, 'station_clad_top')): p.set(x, y, z, n, f)
    for x in (BR, BR + 2): p.box(x, 1, 23, x, 8, 23, 'station_post'); p.box(x, 2, 4, x, 8, 4, 'station_post')

def hall(p):
    """The booking hall between a waiting room and the ticket office; a kiosk built on to the end of it; a loft behind the clock that nobody but the runners knows is lived in."""
    A, B = 12, 40; C = 'plaster_cream'
    p.box(A, 0, 0, B, 0, 8, 'station_floor'); p.box(13, 0, 1, 19, 0, 7, 'deck'); p.box(33, 0, 1, 39, 0, 7, 'deck')
    for y in range(1, 6):
        for x in range(A, B + 1):
            n = 'dado_' + C if y == 1 else ('cross_' if x % 4 == 0 else 'beam_') + C if y == 4 else 'post_' + C if x % 4 == 0 else C
            p.set(x, y, 0, n); p.set(x, y, 8, n, 'south')
        for z in range(1, 8): n = 'dado_' + C if y == 1 else 'cross_' + C if y == 4 and z == 4 else 'beam_' + C if y == 4 else 'post_' + C if z == 4 else C; p.set(A, y, z, n, 'west'); p.set(B, y, z, n, 'east')
    p.box(A + 1, 5, 1, B - 1, 5, 7, 'wood_amber')
    for x in (20, 32): p.box(x, 1, 1, x, 1, 7, 'timber_wall', 'east' if x == 20 else 'west'); p.box(x, 2, 1, x, 4, 7, C)
    for a in (14, 17, 34, 37): p.win(a, 2, a + 1, 3, 0, glass='view', frame='brown'); p.win(a, 2, a + 1, 3, 8, 'south', glass='view', frame='brown')
    p.gable(A, B, 0, 8, 5, 'grey', over=2, wall=C, side=1)
    # the way in: five leaves of glass and lattice between two lights, a tin canopy on brackets over them with the name standing on it
    p.box(22, 1, 0, 30, 3, 0, None)
    for x in (22, 23, 29, 30): p.set(x, 1, 0, 'shop_glass_foot'); p.set(x, 2, 0, 'shop_glass'); p.set(x, 3, 0, 'shop_glass_top')
    for x in range(24, 29): p.door(x, 1, 0, 'slide_glass', side='left' if x < 26 else 'right'); p.set(x, 3, 0, 'shop_glass_top')
    for x in range(21, 32): p.set(x, 5, -2, None); p.set(x, 5, -1, None); p.set(x, 4, -2, 'station_canopy_edge'); p.set(x, 4, -1, 'station_canopy_lamp' if x in (23, 26, 29) else 'station_canopy')
    for i in range(3): p.set(28 - 2 * i, 5, -2, f'station_main_{i}')
    # the gable over it, and the clock
    g = Plan('gable'); g.gable(0, 4, 0, 6, 8, 'grey', over=1, wall=C, side=1)
    for x in range(22, 31): p.box(x, 6, 0, x, 8, 4, None)
    p.box(22, 6, 0, 22, 6, 1, 'roof_lo_grey'); p.box(30, 6, 0, 30, 6, 1, 'roof_lo_grey'); [p.set(x, 7, z, 'roof_lo_grey' if z == 2 else 'roof_hi_grey') for x in (22, 30) for z in (2, 3)]; [p.set(x, 6, 1, 'roof_hi_grey') for x in (22, 30)]; [p.set(x, 8, 4, 'ridge_grey') for x in (22, 30)]
    p.put(g, 29, 0, 0, 1); p.box(23, 6, 0, 29, 7, 0, C); p.box(23, 6, 1, 23, 7, 5, C, 'west'); p.box(29, 6, 1, 29, 7, 5, C, 'east'); p.box(24, 8, 4, 28, 9, 4, None); [p.set(x, 8, 4, C) for x in ()]
    for x in (23, 26, 29): p.set(x, 6, 0, 'post_' + C); x != 26 and p.set(x, 7, 0, 'post_' + C)
    p.set(26, 7, -1, 'station_clock')
    # the loft behind it: in from the back slope, where the tiles have been taken up
    p.box(24, 6, 5, 28, 8, 5, C, 'south'); p.box(25, 9, 5, 27, 9, 5, C, 'south'); p.box(24, 6, 6, 28, 7, 8, None); p.box(24, 5, 6, 28, 5, 8, 'station_flat_lead'); p.box(24, 5, 9, 28, 5, 10, None)
    for z, y in ((6, 7), (7, 6)): p.box(23, 6, z, 23, y, z, C); p.box(29, 6, z, 29, y, z, C)
    for x in range(24, 29): p.set(x, 5, 9, 'station_canopy'); p.set(x, 5, 10, 'station_canopy_edge', 'south')
    p.door(26, 6, 5, 'slide_wood', 'south'); p.set(26, 6, 1, 'station_works', 'south'); p.set(24, 6, 1, 'sofa', 'east'); p.set(24, 6, 2, 'sofa', 'east'); p.set(28, 6, 1, 'crate_stack'); p.set(28, 6, 2, 'tv', 'west'); p.set(28, 6, 4, 'bookcase', 'west'); p.set(24, 6, 4, 'station_bedroll', 'east'); p.set(26, 8, 3, 'lantern_white'); p.set(25, 6, 1, 'cushion'); p.set(27, 7, 1, 'station_poster_hill', 'south')
    # inside: gates to the platform, machines and the fare map on the right, the timetable by the waiting room
    p.box(22, 1, 8, 30, 3, 8, None); p.box(22, 1, 8, 30, 1, 8, 'station_plat_slab', half='bottom')
    for x in (23, 25, 27, 29): p.set(x, 1, 7, 'station_gate')
    for x in (24, 26, 28): p.set(x, 1, 7, 'station_flap')
    for x in (22, 30): p.set(x, 1, 7, 'rail_wood')
    p.set(26, 4, 6, 'station_flaps'); p.set(31, 1, 2, 'station_tvm', 'west'); p.set(31, 1, 3, 'station_tvm', 'west'); p.set(31, 3, 3, 'station_fares', 'west')
    p.box(32, 2, 5, 32, 3, 6, None); p.set(32, 2, 5, 'station_ticketwin', 'west'); p.set(33, 1, 5, 'counter', 'east'); p.set(33, 1, 6, 'counter', 'east'); p.set(32, 1, 1, None); p.set(32, 2, 1, None); p.door(32, 1, 1, 'steeldoor', 'west')
    p.set(21, 2, 6, 'station_times', 'east'); p.set(21, 1, 1, 'station_phone', 'east'); p.set(21, 2, 1, 'station_poster_lost', 'east'); p.set(21, 1, 5, 'station_stamp', 'east'); p.set(21, 1, 7, 'bin', 'east')
    for x, z in ((23, 3), (29, 3), (26, 4)): p.set(x, 4, z, 'pendant')
    for z in range(1, 7): p.set(26, 0, z, 'tactile')
    # the waiting room: a stove with a kettle on it, benches round, books to borrow, forty-seven umbrellas
    p.box(20, 1, 2, 20, 3, 4, None); p.box(20, 3, 2, 20, 3, 4, 'timber_beam', 'east')
    for z in (3, 4, 5): p.set(13, 1, z, 'bench', 'east')
    for x in (15, 16, 17, 18): p.set(x, 1, 7, 'bench')
    p.set(16, 1, 4, 'station_stove', 'east'); p.set(13, 1, 7, 'bookcase', 'east'); p.set(13, 1, 6, 'bookcase', 'east'); p.set(19, 1, 6, 'station_brollies', 'west'); p.set(13, 1, 1, 'station_lockers', 'east'); p.set(13, 1, 2, 'station_lockers', 'east'); p.set(16, 2, 1, 'station_poster_sea', 'south'); p.set(13, 2, 4, 'station_poster_hill', 'east'); p.set(19, 1, 7, 'plant_1'); p.set(19, 2, 1, 'station_poster_rush', 'west')
    for x in (15, 18): p.set(x, 4, 3, 'pendant')
    # the ticket office: the window, the microphone looking out on the platform, safe, keys, tea
    p.set(33, 1, 7, 'fridge_home'); p.set(34, 1, 5, 'chair', 'west'); p.set(36, 1, 7, 'station_mike'); p.set(36, 1, 6, 'chair', 'south'); p.set(37, 1, 7, 'desk'); p.set(38, 1, 7, 'station_bells'); p.set(39, 1, 6, 'station_safe', 'west'); p.set(39, 2, 4, 'station_keys', 'west'); p.set(39, 1, 3, 'bookcase', 'west'); p.set(39, 1, 2, 'bookcase', 'west'); p.set(39, 1, 1, 'station_brollies', 'west'); p.set(35, 1, 1, 'kitchen', 'south'); p.set(36, 1, 1, 'sink', 'south'); p.set(33, 1, 3, 'shoes', 'east'); p.set(39, 1, 4, 'plant_2'); p.set(33, 2, 3, 'posters', 'east')
    p.set(36, 1, 3, 'court_table'); p.set(35, 1, 3, 'court_chair', 'east'); p.set(37, 1, 3, 'court_chair', 'west')
    for x in (35, 38): p.set(x, 4, 4, 'pendant')
    # the kiosk: its counter on the street, its awning good and tight
    p.walls(6, 1, 0, 10, 4, 5, 'wood_charred'); p.box(6, 0, 0, 10, 0, 5, 'station_floor'); p.box(7, 1, 0, 9, 3, 0, None)
    for x in (7, 8, 9): p.set(x, 1, 0, 'station_snacks'); p.set(x, 3, -1, 'play_awning')
    for x in range(5, 12): [p.set(x, 5, z, 'station_canopy_edge' if z == -1 else 'station_canopy') for z in range(-1, 7)]
    p.box(6, 4, 0, 10, 4, 0, 'panel_cream'); p.set(8, 4, -1, 'station_kiosk')
    for x, n in ((7, 'station_shelf'), (8, 'station_shelf'), (9, 'fridge')): p.set(x, 1, 4, n)
    p.set(7, 1, 1, 'station_mags', 'east'); p.set(7, 1, 2, 'station_mags', 'east'); p.set(9, 1, 1, 'till', 'west'); p.set(9, 1, 1, 'station_mags', 'west'); p.set(8, 4, 2, 'downlight'); p.box(6, 1, 3, 6, 2, 3, None); p.door(6, 1, 3, 'steeldoor', 'west'); p.set(11, 1, 1, 'meters'); p.set(11, 1, 0, 'drain'); p.box(11, 1, 0, 11, 4, 0, 'drain'); p.set(10, 1, -1, 'station_banner', 'east')

def street(p):
    """The pavement, the bicycles, the bit of garden under the footbridge, the fence along the yard."""
    for x in (3, 19, 34, 47, 71, 87):
        p.set(x, 0, -5, 'soil'); p.box(x, 1, -5, x, 4, -5, 'trunk'); p.blob(x, 6, -5, 2, 'leaf_green', 1.0, x, .1)
    for x in (12, 41, 64, 94): p.box(x, 1, -5, x, 4, -5, 'pole'); p.set(x, 5, -5, 'street_lamp', 'south')
    p.set(38, 1, -5, 'postbox', 'south'); p.set(29, 1, -5, 'bench'); p.set(30, 1, -5, 'bench'); p.set(24, 1, -5, 'mall_map', 'south'); p.set(24, 1, -5, None)
    for x, n in ((0, 'bike'), (1, 'bike_blue'), (2, 'bike_sport'), (3, 'bike'), (4, 'bike_blue')): p.set(x, 1, 2, n); x % 2 == 0 and p.set(x, 1, 5, ('bike_sport', 'bike', 'bike')[x // 2])
    for x in (0, 4):
        for z in (1, 4): p.box(x, 1, z, x, 2, z, 'timber_steel') if False else None
    p.box(0, 1, 7, 5, 1, 7, 'garden_wall'); p.box(0, 2, 7, 5, 2, 7, 'station_mesh'); p.set(3, 1, 6, 'station_note_bikes')
    # the garden: a cherry, hydrangeas, a stone or two, behind a hedge
    p.box(41, 0, 0, 55, 0, 3, 'turf'); p.box(42, 1, 0, 55, 1, 0, 'hedge')
    p.box(46, 1, 2, 46, 4, 2, 'bark'); [p.blob(46 + a, 6 + b, 1 + c, 2.2, 'leaf_sakura', .7, 5 + a, .06) for a, b, c in ((-2, 0, 0), (1, 1, 0), (2, 0, -1))]
    for x, z, n in ((43, 1, 'hydrangea'), (44, 2, 'fern'), (48, 1, 'azalea'), (49, 2, 'hydrangea'), (51, 1, 'shrub'), (53, 2, 'azalea'), (54, 1, 'hydrangea'), (52, 3, 'fern'), (45, 3, 'shrub')): p.set(x, 1, z, n)
    p.set(50, 1, 1, 'rock_slab', half='bottom'); p.set(41, 1, 1, 'station_banner', 'west') if False else None
    for x in range(41, 56): p.set(x, 2, 4, 'station_fence') if x not in (BR, BR + 2) else None
    for x in range(63, 100):
        if not 84 <= x <= 90: p.set(x, 1, 0, 'station_fence'); p.set(x, 2, 0, 'station_mesh') if x > 90 else None
    for x in (83, 91): p.box(x, 1, 0, x, 3, 0, 'station_mast')
    p.set(82, 1, -1, 'station_note_keep') if False else None

def overhead(p):
    """Masts, the beams between them, the wires. (Down the platforms one post does for both lines; the wire's dead: they're at work on it.)"""
    M, Y = 'station_mast', 10
    def beam(x, a, b): [p.set(x, Y, z, 'station_truss') for z in range(a, b + 1)]
    for x in (3, 17, 31): p.set(x, 2, 21, M + '_foot'); p.box(x, 3, 21, x, Y, 21, M); beam(x, 15, 27); p.set(x, Y, 21, 'station_truss')
    for x, a, b in ((45, 8, 29), (56, 8, 36), (70, 23, 29), (88, 23, 29)):
        beam(x, a, b)
        for z in ((a, b) if x != 56 else (8, 21, 29, 36)) if x != 88 else (23,):
            y = next((y for y in range(8, 0, -1) if (x, y, z) in p.at), 0) + 1; p.set(x, y, z, M + '_foot'); p.box(x, y + 1, z, x, Y - 1, z, M)
    for c, ms in ((T1, (3, 17, 31, 45, 56)), (T2, (3, 17, 31, 45, 56, 70, 88, 94))):
        for x in ms[:-1] if c == T2 else ms: p.set(x, 9, c, 'station_insulator')
        for a, b in zip(ms, ms[1:]):
            for x in range(a if a != 3 else a + 1, b + 1):
                l, r = x - a, b - x; k = min(6, int(min(l, r) / ((b - a) / 2) * 7)); p.set(x, 8, c, f'station_wire_{k}', 'north' if l <= r else 'south')
    for x, z in ((56, 14), (56, 24)): p.set(x, 9, z, 'station_signal', 'west')
    p.set(56, 9, 34, 'station_signal', 'west')

def crossing(p):
    p.box(57, 0, 0, 62, 0, Z1, 'asphalt')
    for z in range(0, Z1 + 1): p.set(57, 0, z, 'road_edge', 'east'); p.set(62, 0, z, 'road_edge', 'west')
    for c in (T1, T2, T3):
        for x in range(57, 63): p.set(x, 0, c - 1, 'station_track_road'); p.set(x, 0, c + 1, 'station_track_road')
    for x, z, f in ((56, 11, 'north'), (63, 11, 'north'), (56, 37, 'south'), (63, 36, 'south')):
        p.set(x, 1, z, 'station_xing_post'); p.set(x, 2, z, 'station_xing_sign' if x == 56 else 'station_xing_post', f); p.set(x, 3, z, 'station_xing_lamps', f); p.set(x, 4, z, 'station_xing_cross', 'east')
    for x, z, f in ((63, 12, 'north'), (63, 35, 'south')): p.set(x, 1, z, 'station_xing_motor', f); [p.set(x, y, z, 'station_arm', 'y') for y in range(2, 8)]

def goods_yard(p):
    # the end of the line: buffers, a wall with somebody's idea of advertising on it
    for c in (T1, T2): p.set(4, 1, c, 'station_buffer', 'east')
    for c in (T1, T2): [p.set(4, 1, z, 'station_heap') for z in (c - 2, c + 2)]
    p.set(3, 1, T3, 'station_buffer', 'east'); p.set(3, 1, T3 - 1, 'station_heap'); p.set(3, 1, T3 + 1, 'station_heap')
    for z in range(8, Z1 + 1): p.set(0, 1, z, 'station_wall'); p.box(0, 2, z, 0, 4, z, 'station_brick'); p.set(0, 5, z, 'coping_dark')
    for z, n in ((11, 'board_clinic'), (16, 'board_sushi'), (21, 'board_cycle')): p.set(1, 3, z, n, 'east')
    # the back of the lot: a block wall patched with sheet, open where the lane goes through
    for x in range(1, X1 + 1):
        if 57 <= x <= 62: continue
        p.set(x, 1, Z1, 'garden_wall', 'south'); p.box(x, 2, Z1, x, 3, Z1, ('metal_rust', 'metal_grey', 'metal_rust', 'siding')[x // 9 % 4])
    for z in range(1, 10): p.set(X1, 1, z, 'garden_wall'); p.set(X1, 2, z, 'coping', 'north')

def signal_box(p):
    """Higashi Signals: relays below, the levers above with glass on three sides."""
    a, b, c, d = 64, 69, 19, 23; W = 'wood_charred'
    p.walls(a, 1, c, b, 3, d, 'station_brick'); p.box(a, 0, c, b, 0, d, 'concrete'); p.box(a, 4, c, b, 4, d, 'deck'); p.walls(a, 5, c, b, 7, d, W)
    for x in (65, 67): p.win(x, 6, x + 1, 7, c, glass='view', frame='brown'); p.win(x, 6, x + 1, 7, d, 'south', glass='view', frame='brown')
    p.gable(a, b, c, d, 8, 'grey', over=1, wall=W); p.box(a + 1, 8, c + 1, b - 1, 8, d - 1, 'wood_amber')
    p.box(a, 5, 20, a, 6, 20, None); p.door(a, 5, 20, 'homedoor', 'west')
    for i, z in enumerate((23, 22, 21, 20)): p.set(63, 1 + i, z, 'grate_step', 'north')
    for y in (1, 2, 3): p.set(63, y, 20, 'timber_steel') if y < 4 else None
    p.box(a, 1, 22, a, 2, 22, None) if False else None
    p.box(66, 1, d, 66, 2, d, None); p.door(66, 1, d, 'steeldoor', 'south'); p.set(68, 1, 24, 'station_note_keep', 'south') if False else None
    for x in (65, 67, 68): p.set(x, 1, 20, 'station_relay', 'south')
    p.set(68, 1, 22, 'tool_chest', 'west'); p.set(65, 1, 22, 'parts', 'east'); p.set(67, 3, 21, 'strip_light', 'east')
    for x in (65, 66, 67, 68): p.set(x, 5, 22, 'station_levers', 'south')
    p.set(68, 6, 21, 'station_panel', 'west'); p.set(68, 5, 20, 'desk'); p.set(67, 5, 20, 'station_bells', 'south'); p.set(66, 5, 20, 'chair', 'east'); p.set(65, 7, 21, 'station_clock_hung', 'east') if False else None; p.set(67, 7, 21, 'pendant')

def tower(p):
    """The water tower the engines used to drink from, and the crane by the line."""
    p.box(64, 0, 1, 68, 0, 5, 'concrete'); p.box(64, 1, 1, 68, 6, 5, 'station_brick')
    for y in (3, 4): [p.set(*c) for c in ((66, y, 1, 'win_bars' + ('_up' if y == 4 else ''), 'north'), (66, y, 5, 'win_bars' + ('_up' if y == 4 else ''), 'south'), (68, y, 3, 'win_bars' + ('_up' if y == 4 else ''), 'east'))]
    for x in range(63, 70):
        for z in range(0, 7): p.set(x, 7, z, 'grate') if x in (63, 69) or z in (0, 6) else p.set(x, 7, z, 'concrete')
    for x in range(64, 69): p.set(x, 8, 0, 'rail_steel', 'south'); p.set(x, 8, 6, 'rail_steel')
    for z in range(1, 6): p.set(63, 8, z, 'rail_steel', 'east'); z != 3 and p.set(69, 8, z, 'rail_steel', 'west')
    for x, z, f in ((63, 0, 'east'), (69, 0, 'south'), (69, 6, 'west'), (63, 6, 'north')): p.set(x, 8, z, 'rail_steel_corner', f)
    for y in range(8, 12):
        for x in range(64, 69):
            for z in range(1, 6):
                if (x in (64, 68)) and (z in (1, 5)): continue
                p.set(x, y, z, 'station_staves')
    for x in range(64, 69):
        for z in range(1, 6): p.set(x, 12, z, 'metal_rust_slab', half='bottom')
    p.set(66, 12, 3, 'metal_rust'); p.set(66, 10, 0, 'station_tank_name')
    for y in range(1, 8): p.set(70, y, 3, 'station_rungs_z', 'y')
    p.set(69, 5, 3, 'timber_steel') if False else None
    p.set(69, 12, 3, 'station_rungs_z', 'y') if False else None
    # the crane: a post by the branch, its arm out over the rails, the leather still on it
    p.set(70, 1, 11, 'station_spout'); p.box(70, 2, 11, 70, 5, 11, 'station_spout'); [p.set(70, 6, z, 'station_spout_arm', 'z') for z in range(11, 17)]; p.set(70, 5, 16, 'station_hose')

def shed(p):
    a, b, c, d = 88, 99, 10, 22; K = 'station_brick'
    p.box(a, 0, c, b, 0, d, 'concrete_dark'); p.walls(a, 1, c, b, 7, d, K); p.box(a, 1, 13, a, 6, 19, None)
    for x in range(a, b + 1): p.set(x, 0, 15, 'station_track_road'); p.set(x, 0, 17, 'station_track_road')
    for x in (90, 93, 96):
        for z, f in ((c, 'north'), (d, 'south')): p.win(x, 2, x + 1, 3, z, f, glass='view', frame='brown'); p.win(x, 6, x + 1, 7, z, f, glass='view', frame='brown')
    for i in range(6): # (the roof: up half a block for every one in, its gable ends of brick under it)
        for z in (c + i, d - i):
            for x in range(a, b + 1): p.set(x, 8 + i // 2, z, 'metal_grey_slab' if (x * 7 + i) % 11 else 'metal_rust_slab', half='top' if i % 2 else 'bottom')
            for x in (a, b): p.box(x, 8, z, x, 7 + i // 2, z, K) if i > 1 else None
    for x in (a, b): p.box(x, 8, 16, x, 10, 16, K)
    # the smoke vent along the ridge, one fan in it still drawing
    for x in range(a, b + 1): p.box(x, 11, 15, x, 11, 17, 'metal_grey'); 90 <= x <= 97 and (p.set(x, 12, 15, 'shutter'), p.set(x, 12, 17, 'shutter'), p.set(x, 13, 16, 'metal_grey_slab', half='bottom'), p.set(x, 13, 15, 'metal_grey_slab', half='bottom'), p.set(x, 13, 17, 'metal_grey_slab', half='bottom'))
    for z in (15, 16, 17): p.set(90, 12, z, 'shutter'); p.set(97, 12, z, 'shutter')
    p.set(95, 13, 16, 'play_fan'); p.set(95, 12, 16, 'metal_grey')
    for z in (12, 20): p.box(a, 1, z, a, 6, z, 'station_brick')
    for z, f in ((13, 'north'), (19, 'south')): [p.set(a, y, z, 'station_wood_leaf', f) for y in (1, 3, 5)] if False else None
    for x in (91, 94, 97):
        p.box(x, 7, c + 1, x, 7, d - 1, 'girder')
        for z in (12, 16, 20): p.set(x, 6, z, 'pendant')
    engine(p, 89, T1)
    # round her: bench, tools, wheels waiting their turn
    p.row(90, 1, 11, 'workbench workbench parts parts workbench tool_chest', 'south'); p.set(91, 2, 11, 'tool_wall', 'south'); p.set(97, 1, 11, 'lathe', 'south'); p.set(98, 1, 12, 'compressor', 'west')
    p.set(90, 1, 20, 'station_wheel', 'west'); p.set(92, 1, 21, 'station_sleepers'); p.set(93, 1, 21, 'station_sleepers'); p.set(95, 1, 21, 'station_jack'); p.set(96, 1, 21, 'station_jack'); p.set(98, 1, 21, 'press', 'west'); p.set(98, 1, 20, 'drum'); p.set(94, 1, 20, 'station_wheel', 'east')
    for x in (91, 92, 93): p.set(x, 1, 19, 'station_scaffold')

def engine(p, x, c):
    """Number Seven, her chimney to the door."""
    I = 'station_iron'
    for i in range(10):
        for z, f in ((c - 2, 'south'), (c + 2, 'north')): p.set(x + i, 1, z, 'station_e_foot', f)
        for z, f in ((c - 1, 'west'), (c + 1, 'east')):
            p.set(x + i, 1, z, 'station_e_wheel' if i in (3, 5, 7) else I, f if i in (3, 5, 7) else 'north')
        p.set(x + i, 1, c, I)
    for z in range(c - 2, c + 3): p.set(x, 1, z, 'station_e_beam'); p.set(x + 9, 1, z, 'station_e_beam', 'south')
    p.set(x + 1, 3, c, 'station_e_smokebox'); p.set(x + 1, 5, c, 'station_e_chimney'); p.set(x + 1, 4, c, 'station_e_crown')
    for i in (2, 3, 4, 5): p.set(x + i, 3, c, 'station_e_barrel'); p.set(x + i, 4, c, 'station_e_crown')
    p.set(x + 3, 5, c, 'station_e_dome'); p.set(x + 1, 2, c, I); p.box(x + 2, 2, c, x + 5, 2, c, I)
    for z, f in ((c - 1, 'south'), (c + 1, 'north')): p.set(x + 1, 3, z, 'station_e_rail', 'north' if z > c else 'south'); p.set(x + 2, 3, z, 'station_e_rail', 'north' if z > c else 'south')
    p.box(x + 3, 2, c - 2, x + 5, 3, c - 2, I); p.box(x + 3, 2, c + 2, x + 5, 3, c + 2, I)
    p.set(x + 6, 2, c, 'station_e_backhead', 'south'); p.box(x + 6, 2, c - 2, x + 6, 2, c + 2, I) if False else None
    for z, f in ((c - 2, 'south'), (c + 2, 'north')): p.set(x + 6, 2, z, I); p.set(x + 6, 3, z, 'station_e_cabwin', f); p.set(x + 6, 4, z, I); p.set(x + 7, 4, z, 'station_iron_slab', half='top')
    for z in (c - 1, c + 1): p.set(x + 6, 2, z, I); p.set(x + 6, 3, z, I); p.set(x + 6, 4, z, 'station_e_cabwin', 'east')
    p.set(x + 6, 3, c, I); p.set(x + 6, 4, c, I); p.set(x + 6, 2, c, 'station_e_backhead', 'south')
    p.box(x + 6, 5, c - 2, x + 8, 5, c + 2, 'station_iron_slab', half='bottom'); p.box(x + 8, 2, c - 2, x + 8, 3, c + 2, I); p.box(x + 8, 4, c - 1, x + 8, 4, c + 1, 'station_coal'); [p.set(x + 8, 4, z, I) for z in (c - 2, c + 2)]

def tunnel(p):
    """Where the lines go under the town. Shut: they're looking at the roof of it. On top, the gangers' own terrace."""
    K = 'station_brick'; p.box(94, 1, 23, 99, 10, 36, K)
    for c in (T2, T3):
        p.box(94, 1, c - 2, 98, 6, c + 2, None); p.box(98, 1, c - 2, 98, 6, c + 2, 'station_dark')
        for x in range(94, 98):
            p.set(x, 6, c - 2, 'station_arch', 'south'); p.set(x, 6, c + 2, 'station_arch'); p.box(x, 7, c - 2, x, 7, c + 2, 'station_soot'); x < 98 and (p.box(x, 1, c - 3, x, 5, c - 3, 'station_soot'), p.box(x, 1, c + 3, x, 5, c + 3, 'station_soot'))
        p.box(94, 7, c - 2, 94, 7, c + 2, 'ishigaki'); [p.box(94, 1, z, 94, 6, z, 'ishigaki') for z in (c - 3, c + 3)]
        for z in range(c - 2, c + 3): [p.set(95, y, z, 'station_mesh', 'east') for y in (1, 2, 3)]
        p.set(94, 2, c - 1, 'station_note_tunnel', 'west') if False else None; p.set(96, 5, c, 'walllamp', 'west') if False else None; p.set(96, 6, c, 'downlight')
    p.box(94, 8, 23, 94, 10, 36, K); p.box(94, 10, 23, 99, 10, 36, 'flagstone')
    for z in range(23, 37): p.set(94, 11, z, 'parapet', 'east'); p.set(99, 11, z, 'parapet', 'west')
    for x in range(95, 99): p.set(x, 11, 36, 'parapet', 'north')
    p.set(97, 11, 25, 'bench', 'west'); p.set(97, 11, 26, 'bench', 'west'); p.set(98, 11, 28, 'plant_1'); p.set(98, 11, 29, 'plant_2'); p.set(98, 11, 24, 'bin', 'west'); p.set(98, 11, 33, 'toro')

def sabi(p):
    """The last siding. A covered wagon with its street side shut and its back open, and a yard at the end of it with a fire going."""
    x0 = 76; n = 11; wagon(p, x0, n)
    for x in range(x0, x0 + n):
        end = x in (x0, x0 + n - 1)
        for y in (2, 3, 4):
            for z, f in ((T3 - 2, 'south'), (T3 + 2, 'north')):
                if end: p.set(x, y, z, 'station_van_corner', ('south' if x == x0 else 'west') if z < T3 else ('east' if x == x0 else 'north'))
                else: p.set(x, y, z, 'station_van_win' if y == 4 and x in (78, 84) else 'station_van_side', f)
            if end: [p.set(x, y, z, 'station_van_side', 'east' if x == x0 else 'west') for z in (T3 - 1, T3, T3 + 1)]
        for z in range(T3 - 1, T3 + 2): p.set(x, 5, z, 'station_van_roof', 'east')
        p.set(x, 5, T3 - 2, 'station_van_roof_side', 'south'); p.set(x, 5, T3 + 2, 'station_van_roof_side')
    p.box(80, 2, T3 + 2, 82, 4, T3 + 2, None); p.set(84, 2, T3 + 2, 'station_van_door'); p.set(84, 4, T3 + 2, 'station_van_side')
    for x, z, n, f in ((77, 31, 'sofa', 'east'), (77, 32, 'sofa', 'east'), (77, 30, 'station_firedrum', 'north'), (79, 32, 'station_table', 'north'), (79, 30, 'court_chair', 'south'), (80, 32, 'crate_y', 'west'), (85, 32, 'tv', 'west'), (85, 30, 'fridge', 'west'), (85, 34, 'crate_stack', 'west'), (83, 30, 'station_gate', 'east'), (77, 34, 'tyres', 'north'), (82, 30, 'bike_sport', 'east')): p.set(x, 2, z, n, f)
    p.set(77, 2, 30, 'plant_2'); p.set(79, 4, 32, 'lantern'); p.set(83, 4, 32, 'pendant'); p.set(80, 3, 30, 'station_tag', 'south')
    p.set(79, 3, 29, 'station_tag', 'north')

def shunter(p, x0=64):
    """The yard's own engine, stood at the crossing with her lamps lit."""
    c = T3; wagon(p, x0, 11)
    p.box(x0 + 1, 2, c - 1, x0 + 5, 3, c + 1, 'station_loco_side'); p.box(x0 + 9, 2, c - 1, x0 + 9, 3, c + 1, 'station_loco_side')
    for x in (x0 + 2, x0 + 4): [p.set(x, 3, z, 'station_loco_grille') for z in (c - 1, c + 1)]
    p.box(x0 + 1, 2, c - 1, x0 + 1, 3, c + 1, 'station_loco_nose'); p.box(x0 + 9, 2, c - 1, x0 + 9, 3, c + 1, 'station_loco_nose')
    for x in range(x0 + 6, x0 + 9):
        for z, f in ((c - 2, 'south'), (c + 2, 'north')):
            for y in (2, 3, 4): p.set(x, y, z, 'station_loco_win' if y == 3 and x == x0 + 7 else 'station_loco_panel', f)
        p.box(x, 5, c - 2, x, 5, c + 2, 'concrete_dark_slab', half='bottom')

def yard():
    p = Plan('station_yard'); p.real = True
    ground(p); turntable(p); platforms(p); hall(p); bridge(p); train(p, 'a', 6, T1, {1, 2, 4}, {0, 3, 5}); train(p, 'b', 12, T2, {0, 2, 3, 5}, {4}); goods(p)
    goods_yard(p); crossing(p); overhead(p); signal_box(p); tower(p); shed(p); tunnel(p); sabi(p); shunter(p); street(p)
    return p
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; only = sys.argv[2].split(',') if len(sys.argv) > 2 else None
    p = yard(); st = (26, 1, -3); p.check((0, 4))
    v = [('above', (50, 44, -40), (50, 0, 18), 62, False), ('street', (30, 2.7, -17), (34, 4, 8), 75, False), ('yard', (62, 14, -14), (78, 2, 18), 70, False), ('p1', (8, 3.6, 11), (40, 3.2, 14), 75, False), ('inside', (14, 3.6, 16.4), (40, 3.2, 16.5), 80, False), ('hall', (30.4, 2.7, 1.4), (22, 2.2, 8), 85, False)]
    with cf.ThreadPoolExecutor(3) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (1000, 640), j[4]), [j for j in v if not only or j[0] in only]))
