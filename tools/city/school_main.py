"""Kizuna Academy, the main building: three storeys of classrooms along one long corridor, a stair at each end, and a roof everyone's told to keep off.
A bar 72 long and 17 deep (z 4 to 20), corridor to the street and every classroom's windows to the courtyard, so the light's on the pupils' left. Two wings
reach back round the court: west, two floors (the staff room, and over it a room that was boarded up thirty years ago); east, the canteen, its roof a terrace.
Ground floor 1-A, the shoe lockers, 1-B; over them 2-A, 2-B, 2-C; over those 3-A, 3-B, 3-C. Each stair is an open well with a parapet you could run up.
Feet are at 1, 5, 9, and 13 on the roof."""
from plan import Plan
from kit import H
S = 'schoolmain_'
FL = (0, 4, 8); TOP = 12                                          # the floors, and the roof's
X = (0, 14, 28, 42, 56, 71)                                       # the walls across it: a stair, three rooms, a stair
ZF, ZP, ZB = 4, 9, 20                                             # the front wall, the wall between corridor and rooms, the back wall
LOOK = {0: (S + 'dado_wood', S + 'wall', 'wood'), 4: (S + 'dado_green', S + 'wall_green', 'green'), 8: (S + 'dado_green', S + 'wall', 'green')}

def window(p, a, y, at, f, k='view', n=2, ends=None):
    """A school window two wide, two high (n=3: a stair's, three), `k` the sort; `ends`: a sort for each half."""
    for i in (0, 1):
        q = ends[i] if ends else k; up = f in ('north', 'south')
        for j in range(n):
            nm = f'{S}win_{q}' + ('_up' if j == n - 1 else '_mid' if j else ''); p.set(*((a + i, y + j, at) if up else (at, y + j, a + i)), nm, f)
    p.wins.append((y, y + n - 1, f, a, a + 1, at, 'steel'))

def shell(p):
    """Ground, floors, outside walls, windows, and what gives the fronts their depth."""
    p.box(0, 0, 0, 71, 0, 33, 'paving'); p.box(0, 0, ZF, 71, 0, ZB, S + 'band')
    for F in (*FL, TOP):
        if F: p.box(0, F, ZF, 71, F, ZB, S + 'band')
        if F == TOP: p.box(0, F, ZF, 71, F, ZB, S + 'floor_roof'); continue
        p.box(1, F, 10, 70, F, 19, S + 'floor_class'); p.box(1, F, 5, 70, F, 8, S + 'floor_hall')
        for x in range(1, 71): p.set(x, F, 5, S + 'floor_edge'); p.set(x, F, 8, S + 'floor_edge', 'south'); p.set(x, F, 6, S + 'floor_line'); p.set(x, F, 7, S + 'floor_line2')
        p.box(1, F, 9, 13, F, 19, S + 'floor_hall'); p.box(57, F, 9, 70, F, 19, S + 'floor_hall')
        d, w, k = LOOK[F]
        p.walls(0, F + 1, ZF, 71, F + 3, ZB, S + 'wall')
        for x in range(1, 71): p.set(x, F + 1, ZF, S + 'sill_' + k, 'north'); p.set(x, F + 1, ZB, S + 'sill_' + k, 'south')
        if k == 'green' and F == 4: p.box(1, F + 2, ZF, 70, F + 3, ZF, S + 'pier_green', 'north'); p.box(1, F + 2, ZB, 70, F + 3, ZB, S + 'pier_green', 'south')
        for x in X[1:5]: p.box(x, F + 1, ZP, x, F + 1, 19, d); p.box(x, F + 2, ZP, x, F + 3, 19, w)
        p.box(14, F + 1, ZP, 56, F + 1, ZP, d); p.box(14, F + 2, ZP, 56, F + 3, ZP, w)
        for x0 in X[1:4]:
            for a in (1, 3, 5, 8, 10, 12):
                if not (F == 0 and x0 == 28): window(p, x0 + a, F + 2, ZF, 'north')
        for a in (59, 61, 64, 66, 68): window(p, a, F + 2, ZF, 'north') if a < 63 else None
        for a in (9, 11): window(p, a, F + 2, ZF, 'north')
    # the front: piers the height of it, a ledge at each floor between them and one along the top
    for x in X: p.box(x, 1, 3, x, 11, 3, S + 'band')
    for y in (4, 8, 12):
        for x in range(72):
            if (x, y, 3) not in p.at: p.set(x, y, 3, S + 'ledge', 'north')
    # the back: a ledge a block wide under each row of windows, with a gap in the top one where the rainwater pipe goes up
    for y in (4, 8):
        for x in range(15, 56):
            if not (y == 8 and 48 <= x <= 50): p.set(x, y, 21, S + 'ledge', 'south')
    for x in range(15, 56): p.set(x, 12, 21, S + 'ledge', 'south')
    for x in (28, 42):
        for y in (*range(1, 4), *range(5, 8), *range(9, 12)): p.set(x, y, 21, S + 'pilaster', 'south')

def core(p, side):
    """A stair round an open well, at one end (the other's its mirror): in from the corridor, half a storey to a landing under tall windows, half a storey back."""
    m = (lambda x: x) if side == 0 else (lambda x: 71 - x); E, W = ('east', 'west') if side == 0 else ('west', 'east')
    def st(x, y, z, n, f='north'): p.set(m(x), y, z, S + n, {'east': E, 'west': W}.get(f, f))
    def par(x, z, y, s):
        """The parapet beside a step whose top is s over floor y: up to a block above it, with the rail on."""
        f = 'north' if z == 7 else 'south'; full, half = int(s), s % 1 > 0; b = y + 1 + int(s - .5) if s > 1 else y + 1
        for q in range(b, y + 1 + full + 1): st(x, q, z, 'balus' if half or q < y + 1 + full else 'balus_cap', f)
        if half: st(x, y + 2 + full, z, 'balus_half', f)
    for F in FL:
        U = F + 4; d, w, k = LOOK[F]
        p.box(m(1), U, 5, m(7), U, 13, None)
        for x in range(1, 4): p.box(m(x), F + 2, 5, m(x), F + 2, 13, S + 'floor_hall')
        for i, (n, dy) in enumerate((('step_half', 1), ('step', 1), ('step_half', 2), ('step', 2))):
            for z in (5, 6):
                st(7 - i, F + dy, z, n, 'west')
                if i == 2: st(5, F + 1, z, 'step', 'west')
            for z in (12, 13):
                st(4 + i, F + 2 + dy, z, n, 'east')
                if i == 2: st(6, F + 3, z, 'step', 'east')
            par(7 - i, 7, F, .5 * (i + 1)); par(4 + i, 11, F, 2 + .5 * (i + 1))
        for z in range(7, 12): st(3, F + 3, z, 'balus_cap', 'east') # (the landing's own, along the well)
        for z in range(7, 12): st(8, U + 1, z, 'balus_cap', 'west')
        for z in (7, 10): window(p, z, F + 3, m(0), W, n=3)
        # the wall behind the stair, and the way through beside it to whatever's in the wing
        p.box(m(1), F + 1, 14, m(10), F + 1, 14, d); p.box(m(1), F + 2, 14, m(10), F + 3, 14, w); p.box(m(10), F + 1, 15, m(10), F + 1, 19, d); p.box(m(10), F + 2, 15, m(10), F + 3, 19, w)
        for x, z in ((10, 6), (10, 11), (12, 17)): st(x, F + 3, z, 'panel')
        [st(2, F + 5 if F < 8 else 15, z, 'panel') for z in ((9,) if F < 8 else (6, 12))]
    p.box(m(1), 0, 5, m(7), 0, 13, S + 'floor_hall'); st(10, 15, 7, 'panel'); st(10, 15, 12, 'panel')

def classroom(p, x0, F, key, desk, pin=('week', 'brush'), motto='try', tubes=True, wins=None, chair=None, cols=(18, 17, 15, 14, 12, 11)):
    """One room, board to the west: platform, the teacher's desk, four rows of three pairs, cubby holes and lockers at the back."""
    d, w, k = LOOK[F]; Y = F + 1; f = 'west'
    # the wall to the corridor: a sliding door front and back, windows, the name out over the passage
    for a in (2, 11):
        for i in (0, 1): p.door(x0 + a + i, Y, ZP, S + 'door_class', side='left' if i == 0 else 'right'); p.set(x0 + a + i, Y + 2, ZP, S + 'fanlight_view')
    for a in (4, 5, 9, 10): p.set(x0 + a, Y + 1, ZP, S + 'hallwin_view'); p.set(x0 + a, Y + 2, ZP, S + 'hallwin_view_up')
    for a in (1, 13): p.set(x0 + a, Y + 2, 8, 'bar_steel', 'z'); p.set(x0 + a, Y + 2, 7, S + 'plate_' + key)
    for i, a in enumerate((6, 7, 8)): p.set(x0 + a, Y + 1, 8, S + f'hooks_{1 + (i + x0 // 14 + F) % 3}')
    # windows to the court, the curtains tied back
    for i, a in enumerate((1, 3, 5, 8, 10, 12)): window(p, x0 + a, F + 2, ZB, 'south', ends=(wins or {}).get(i, ('view_cr', 'view_cl')))
    # the front of the room
    for z in range(11, 19):
        for a in (1, 2): p.set(x0 + a, Y, z, S + 'platform', 'east')
    p.set(x0 + 2, Y, 15, S + 'podium_l', 'east'); p.set(x0 + 2, Y, 14, S + 'podium_r', 'east')
    p.set(x0 + 1, Y + 1, 16, S + f'board_{key}_l', 'east'); p.set(x0 + 1, Y + 1, 13, S + f'board_{key}_r', 'east')
    p.set(x0 + 1, Y + 2, 15, S + 'clock', 'east'); p.set(x0 + 1, Y + 2, 13, S + 'speaker', 'east'); p.set(x0 + 1, Y + 2, 19, S + 'fan', 'east')
    p.set(x0 + 1, Y, 19, S + 'tvcart', 'east')
    # the pupils'
    for r in range(4):
        for c, z in enumerate(cols):
            n = desk(r, c)
            if n: p.set(x0 + 4 + 2 * r, Y, z, S + n, f); n != 'desk_up' and p.set(x0 + 5 + 2 * r, Y, z, S + (chair(r, c) if chair else 'chair'), f)
    # the back: holes for their things, a locker at either end, the board over it
    for z in range(11, 19): p.set(x0 + 13, Y, z, S + f'cubby_{1 + (z * 2 + x0 + F) % 3}', 'west')
    p.set(x0 + 13, Y, 10, S + 'locker_brooms', 'west'); p.set(x0 + 13, Y, 19, S + 'locker', 'west')
    p.set(x0 + 13, Y + 1, 12, S + 'pin_' + pin[0], 'west'); p.set(x0 + 13, Y + 1, 17, S + 'pin_' + pin[1], 'west'); p.set(x0 + 13, Y + 1, 15, S + 'motto_' + motto, 'west')
    if tubes:
        for a in (4, 8, 12):
            for z in (12, 17): p.set(x0 + a, Y + 2, z, S + 'tube')
    # who's here
    q = 'school_' + key[1] + key[0]; p.zone(q, x0 + 1, 10, x0 + 13, 19, Y, Y + 2); p.spot(q, 'teach', x0 + 1, Y, 13, 'west', .19); p.spot(q, 'podium', x0 + 1, Y, 15, 'east', .19)

def rooms(p):
    def mix(*names):
        """Bags hang on the side with the gangway: left of a pair, or right of it."""
        L, R = [n for n in names if not n.endswith('r')], [n for n in names if not n.endswith('l') or n == 'desk']
        return lambda r, c: (L if c % 2 == 0 else R)[int(H(r, c, len(names)) * len(L if c % 2 == 0 else R))]
    coat = lambda k: (lambda r, c: 'chair_coat' if H(r, c, k) > .8 else 'chair')
    # 1-A, the new ones: a sum on the board, everything where it should be
    classroom(p, 14, 0, 'a1', mix('desk_bl', 'desk_br', 'desk_l', 'desk_r', 'desk_nl', 'desk_nr'), motto='smile'); p.set(17, 1, 19, S + 'globe', 'north')
    # 1-B, left to get on by themselves, and how that went: a chair over, a desk shoved round, somebody gone out of the window
    classroom(p, 42, 0, 'b1', mix('desk_bl', 'desk_br', 'desk_l', 'desk_r', 'desk'), ('fest', 'week'), 'bond', wins={1: ('open_view', 'view_cl'), 4: ('view_cr', 'open_view')}, chair=coat(3))
    p.set(49, 1, 14, S + 'chair_down', 'south'); p.set(53, 1, 17, S + 'chair_down', 'east'); p.set(48, 1, 14, S + 'desk', 'south'); p.set(54, 1, 13, S + 'boxes', 'west'); p.set(45, 1, 11, S + 'notebooks'); p.set(51, 1, 11, None); p.set(50, 1, 11, S + 'desk_up', 'west')
    # 2-A, three days to the festival: lessons at the front, a haunted house going up at the back
    classroom(p, 14, 4, 'a2', lambda r, c: None if r == 3 else mix('desk_l', 'desk_r', 'desk_art')(r, c), ('fest', 'clubs'), 'bond', wins={3: ('view_cr', 'fly_view')})
    for z in (14, 15, 16, 17, 18): p.set(24, 5, z, S + 'blackout', 'west'); p.set(24, 6, z, 'upper')
    for x in (25, 26): p.set(x, 5, 13, S + 'blackout', 'north'); p.set(x, 6, 13, 'upper')
    p.set(23, 5, 16, S + 'obake', 'west'); p.set(23, 5, 18, S + 'ghost', 'west'); p.set(25, 5, 18, S + 'boxes', 'west'); p.set(26, 5, 15, S + 'boxes', 'south'); p.set(26, 5, 17, S + 'ghost', 'north'); p.set(24, 5, 11, S + 'paint', 'west'); p.set(25, 5, 10, S + 'boxes', 'south'); p.set(22, 5, 12, S + 'paint', 'south')
    for x in range(15, 28): p.set(x, 7, 14, S + ('garland' if x % 3 else 'garland_deep')); p.set(x, 7, 11, S + 'garland') if x > 17 else None
    for z in range(10, 20): p.set(20, 7, z, S + 'garland', 'east') if (20, 7, z) not in p.at else None
    # 2-B: English, a warm afternoon, one curtain got loose
    classroom(p, 28, 4, 'b2', mix('desk_bl', 'desk_br', 'desk_nl', 'desk_nr'), ('brush', 'week'), 'try', wins={2: ('view_cr', 'fly_view'), 5: ('fly_view', 'view_cl')}, chair=coat(5))
    # 2-C: the second day of examinations, desks drawn apart, not a bag in sight
    classroom(p, 42, 4, 'c2', lambda r, c: 'desk_test', ('rank', 'week'), 'try', cols=(18, 16, 13, 11), wins={1: ('open_view', 'view_cl'), 3: ('view_drawn', 'view_drawn')})
    # 3-A: history, and too many books
    classroom(p, 14, 8, 'a3', mix('desk_bl', 'desk_br', 'desk_nl', 'desk_nr'), ('paths', 'rank'), 'dream', wins={4: ('open_view', 'view_cl')}); p.set(17, 9, 10, S + 'globe', 'south'); p.set(26, 9, 10, S + 'model', 'west'); p.set(26, 9, 19, 'bookcase', 'north'); p.set(25, 9, 19, 'bookcase', 'north')
    # 3-B: seventy-eight days left. The seat by the window, one from the back, is whose you'd think
    classroom(p, 28, 8, 'b3', lambda r, c: 'desk_lunch' if (r, c) in ((3, 0), (1, 4)) else mix('desk_l', 'desk_r', 'desk_bl', 'desk_br')(r, c), ('paths', 'brush'), 'smile', wins={1: ('view_cr', 'open_view'), 5: ('open_view', 'view_cl')}, chair=coat(11))
    for z in (10,): p.set(35, 10, z, S + 'cranes', 'south'); p.set(34, 10, z, S + 'cranes', 'south'); p.set(36, 10, z, S + 'cranes', 'south')
    # 3-C: nobody's room this year. The film on its windows has gone amber, and it's always evening in there
    classroom(p, 42, 8, 'c3', lambda r, c: 'desk_up' if c > 3 else 'desk_vase' if (r, c) == (2, 0) else 'desk', ('brush', 'week'), 'dream', tubes=False, wins={i: ('dusk', 'open_view') if i == 1 else ('dusk', 'dusk') for i in range(6)})
    for z in (12, 17): p.set(46, 11, z, S + 'tube_dead'); p.set(54, 11, z, S + 'tube_dead')
    p.set(50, 11, 11, S + 'tube') # (one still working)

def corridors(p):
    """Lamps, washing troughs under the windows, hoses, notices nobody's read, and the way out lit up at each end."""
    for F in FL:
        Y = F + 1
        for x in range(16, 56, 4):
            if F or not 28 < x < 42: p.set(x, F + 3, 6, S + 'panel')
        for x0 in X[1:4]:
            if F == 0 and x0 == 28: continue
            for i in range(4): p.set(x0 + 8 + i, Y, 5, S + ('trough' if i % 2 else 'trough_2'), 'south')
            p.set(x0 + 3, Y, 5, S + 'umbrellas_%d' % (1 + F // 4 % 2), 'south'); p.set(x0 + 7, Y, 5, S + 'extinguisher', 'south')
        for i, x in enumerate((28, 42)):
            if F: p.set(x, Y + 1, 8, S + 'pin_' + ('run', 'clubs', 'rank', 'run')[(F // 4 - 1) * 2 + i], 'north'); p.set(x, Y, 5, S + 'hydrant', 'south')
        for x, f in ((14, 'east'), (56, 'east')): p.set(x, F + 3, 7, S + 'exit', f)
        for x, f in ((13, 'west'), (58, 'east')): p.set(x, Y, 9, S + 'hydrant', 'north') if 0 else None

def hall(p):
    """The way in: glass doors under the canopy, tiles for outdoor shoes, three rows of shoe lockers, duckboards, and the school's silver."""
    p.box(29, 1, 9, 41, 3, 9, None); p.box(31, 1, ZF, 39, 3, ZF, None); p.box(31, 0, 4, 39, 0, 12, S + 'floor_genkan'); p.box(29, 0, 9, 30, 0, 19, S + 'floor_hall'); p.box(40, 0, 9, 41, 0, 19, S + 'floor_hall'); p.box(31, 0, 13, 39, 0, 19, S + 'floor_hall')
    for x in range(31, 40):
        if x == 35: p.box(x, 1, ZF, x, 3, ZF, S + 'band'); continue
        p.set(x, 3, ZF, S + 'fanlight_view')
        if x in (33, 34, 36, 37): p.door(x, 1, ZF, S + 'door_front', side='left' if x in (33, 36) else 'right')
        else: p.set(x, 1, ZF, 'shop_glass_foot'); p.set(x, 2, ZF, 'shop_glass')
    for a in (29, 40): window(p, a, 2, ZF, 'north')
    for a in (29, 31, 38, 40): window(p, a, 2, ZB, 'south')
    p.box(33, 1, ZB, 37, 3, ZB, None); p.box(35, 1, ZB, 35, 3, ZB, S + 'wall')
    for x in (33, 34, 36, 37): p.door(x, 1, ZB, S + 'door_front', 'south', 'right' if x in (33, 36) else 'left'); p.set(x, 3, ZB, S + 'fanlight_view', 'south')
    for x in (31, 35, 39):
        for z in range(6, 13): p.set(x, 1, z, S + 'shoelocker' + ('2' if (x, z) == (35, 9) else '3' if (x, z) == (31, 11) else ''), 'east'); p.set(x, 2, z, S + 'shoetop', 'east')
        p.set(x, 1, 5, S + 'umbrellas_%d' % (1 + x % 2), 'south')
    for x in (32, 33, 34, 36, 37, 38): p.set(x, 1, 13, S + 'sunoko')
    for z in range(14, 18): p.set(29, 1, z, S + 'trophies_view', 'east'); p.set(29, 2, z, 'upper')
    for z, n in ((14, 'vend'), (15, 'vend_blue'), (16, 'vend')): p.set(41, 1, z, n, 'west'); p.set(41, 2, z, 'upper') # (their backs to the wall)
    p.set(41, 1, 18, 'trash', 'west'); p.set(35, 1, 19, S + 'bust', 'north'); p.set(29, 2, 11, S + 'pin_run', 'east'); p.set(41, 2, 11, S + 'pin_clubs', 'west'); p.set(29, 1, 19, 'plant_1'); p.set(41, 1, 19, 'plant_2'); p.set(35, 1, 13, S + 'umbrellas_1', 'south')
    for x, z in ((38, 17), (38, 18)): p.set(x, 1, z, 'bench', 'west')
    for x, z in ((33, 7), (37, 7), (33, 11), (37, 11), (30, 7), (40, 7), (30, 12), (40, 12), (32, 16), (38, 16), (35, 15)): p.set(x, 3, z, S + 'panel')
    p.set(35, 3, 18, S + 'exit')

def washroom(p, F, who):
    """Five deep behind the stair. At its far end a boxed-in shaft for the pipes, one through all three floors."""
    Y = F + 1; k = LOOK[F][2]; up = S + ('wc_wallg' if F == 4 else 'wc_wall'); p.box(1, F, 15, 9, F, 19, S + 'floor_wet')
    for x in range(1, 11): p.set(x, Y, 14, S + 'wc_' + k); p.box(x, Y + 1, 14, x, Y + 2, 14, up)
    for z in range(15, 20): p.set(10, Y, z, S + 'wc_' + k, 'east'); p.box(10, Y + 1, z, 10, Y + 2, z, up, 'east'); p.set(0, Y, z, S + 'sill_wet', 'west')
    for x in range(1, 10): p.set(x, Y, 20, S + 'sill_wet', 'south')
    p.door(10, Y, 16, S + 'door_room', 'east'); p.set(11, Y + 2, 17, S + 'plate_' + who, 'east'); window(p, 15, F + 2, 0, 'west', 'view_frost')
    p.box(1, Y, 17, 3, Y + 2, 17, S + 'wctile'); p.box(3, Y, 18, 3, Y + 2, 19, S + 'wctile')
    for x in (4, 6, 8): p.set(x, Y, 19, 'toilet', 'north'); p.door(x, Y, 18, S + 'door_stall', 'south')
    p.set(9, Y, 19, S + 'locker_brooms', 'north')
    for x in (5, 7, 9):
        if x < 9: p.set(x, Y, 19, S + 'stallwall', 'east'); p.set(x, Y + 1, 19, 'upper')
        p.set(x, Y, 18, S + 'stallfront', 'south') if x < 9 else p.set(x, Y, 18, S + 'stallwall', 'east')
        p.set(x, Y + 1, 18, 'upper')
    for x in (7, 8, 9): p.set(x, Y, 15, S + 'trough_2', 'south'); p.set(x, Y + 1, 15, S + 'mirror', 'south')
    for x in (3, 4, 5): p.set(x, Y, 15, S + 'urinal' if who == 'men' else S + ('locker_open' if x == 3 else 'mirror'), 'south')
    p.set(8, Y + 2, 17, S + 'panel'); p.set(4, Y + 2, 16, S + 'panel')

def shaft(p):
    """From the last cubicle on the top floor, down over the ducts behind the wall, to the room that was shut."""
    p.box(1, 5, 18, 2, 11, 19, None); p.box(1, 1, 18, 2, 3, 19, S + 'wctile')
    p.box(3, 9, 18, 3, 10, 18, None); p.set(3, 9, 18, S + 'hatch', 'north'); p.set(3, 10, 18, 'upper')
    p.set(2, 7, 18, 'grate'); p.set(1, 6, 18, 'duct_run', 'west'); p.set(1, 5, 18, 'duct_run', 'west'); p.set(1, 5, 19, 'duct_run', 'west'); p.box(2, 5, 18, 2, 6, 18, S + 'pipes', 'south') # (each a step down from the last)
    for y in range(7, 12): p.set(2, y, 19, S + 'pipes', 'north')
    for y in range(9, 12): p.set(1, y, 19, S + 'pipes', 'north')
    p.box(2, 5, 20, 2, 6, 20, None); p.set(2, 5, 20, S + 'hatch', 'west'); p.set(2, 6, 20, 'upper'); p.set(1, 11, 18, S + 'panel')

def passages(p):
    """Beside each stair, through to the wing."""
    # west: the staff room's doors; the chained ones; out on the terrace
    p.box(11, 1, 20, 12, 3, 20, None); [p.door(x, 1, 20, S + 'door_room', side='left' if x == 11 else 'right') for x in (11, 12)]; [p.set(x, 3, 20, S + 'fanlight_view') for x in (11, 12)]; p.set(13, 3, 19, S + 'plate_staff', 'north')
    [(p.set(x, 5, 20, S + 'door_chained'), p.set(x, 6, 20, 'upper')) for x in (11, 12)]
    p.box(11, 9, 20, 12, 11, 20, None); [(p.door(x, 9, 20, S + 'door_front', 'south', 'right' if x == 11 else 'left'), p.set(x, 11, 20, S + 'fanlight_view', 'south')) for x in (11, 12)]
    p.set(13, 5, 19, S + 'boxes', 'north'); p.set(13, 5, 18, S + 'desk_up', 'west'); p.set(11, 5, 19, 'cone'); p.set(13, 2, 16, S + 'pin_run', 'west'); p.set(13, 1, 18, S + 'extinguisher', 'west'); p.set(13, 9, 17, S + 'locker', 'west'); p.set(13, 9, 16, S + 'locker', 'west'); p.set(13, 6, 15, S + 'pin_clubs', 'west')
    # east: the canteen; a way out on its roof; a window at the top
    p.box(58, 1, 20, 59, 3, 20, None); [(p.door(x, 1, 20, S + 'door_front', side='left' if x == 58 else 'right'), p.set(x, 3, 20, S + 'fanlight_view')) for x in (58, 59)]; p.set(57, 3, 19, S + 'plate_food', 'north')
    p.box(58, 5, 20, 59, 7, 20, None); [(p.door(x, 5, 20, S + 'door_front', 'south', 'right' if x == 58 else 'left'), p.set(x, 7, 20, S + 'fanlight_view', 'south')) for x in (58, 59)]; window(p, 58, 10, 20, 'south')
    p.set(57, 2, 16, S + 'pin_fest', 'east'); p.set(57, 6, 16, S + 'pin_run', 'east'); p.set(57, 10, 16, S + 'pin_clubs', 'east'); p.set(57, 1, 18, S + 'extinguisher', 'east'); p.set(57, 9, 19, S + 'boxes', 'east'); p.set(57, 5, 18, 'plant_1')
    for F, (k, n) in zip(FL, ((17, 'care'), (17, 'radio'), (17, 'council'))): p.door(61, F + 1, k, S + 'door_room', 'west'); p.set(60, F + 3, k - 1, S + 'plate_' + n, 'west')

def offices(p):
    """East, behind the stair, nine by five each: the caretaker's, the announcers', the council's."""
    # the caretaker: half of it tatami, a kettle, a television nobody watches, everybody's lost things
    p.box(65, 0, 15, 70, 0, 19, S + 'floor_mat'); p.set(68, 1, 17, 'kotatsu'); p.set(67, 1, 17, 'cushion'); p.set(69, 1, 17, 'cushion'); p.set(68, 1, 15, 'tv', 'south'); p.set(70, 1, 19, 'wardrobe', 'north'); p.set(70, 1, 15, 'bookcase', 'west'); p.set(66, 1, 19, S + 'crt', 'north'); p.set(68, 2, 19, 'posters', 'north')
    p.row(62, 1, 19, 'workbench sink kitchen'); p.set(63, 2, 19, 'tool_wall', 'north') if 0 else None; p.set(62, 1, 15, 'tool_chest', 'south'); p.set(63, 1, 15, S + 'locker_open', 'south'); p.set(64, 1, 15, S + 'boxes', 'south'); p.set(63, 2, 19, S + 'keybox', 'north'); p.set(64, 3, 17, S + 'panel'); p.set(68, 3, 17, 'lantern_white')
    # broadcasting: the desk this side of the glass, the microphone the other
    d, w, _ = LOOK[4]; p.box(66, 5, 15, 66, 5, 19, d); p.box(66, 6, 15, 66, 7, 19, w)
    for z in (17, 18): p.set(66, 6, z, S + 'hallwin_view', 'west'); p.set(66, 7, z, S + 'hallwin_view_up', 'west')
    p.box(66, 5, 16, 66, 6, 16, None); p.door(66, 5, 16, S + 'door_room', 'west'); p.set(65, 7, 16, S + 'onair', 'west')
    for z in (17, 18): p.set(65, 5, z, S + 'mixer', 'east'); p.set(64, 5, z, S + 'swivel', 'east')
    p.set(62, 5, 19, S + 'rack', 'north'); p.set(63, 5, 19, S + 'rack', 'north'); p.set(62, 5, 15, S + 'cabinet', 'south'); p.set(63, 5, 15, S + 'cabinet', 'south'); p.set(68, 5, 17, S + 'mic', 'west'); p.set(69, 5, 17, S + 'swivel', 'west'); p.set(70, 5, 19, 'plant_2'); p.set(63, 7, 17, S + 'panel'); p.set(68, 7, 17, S + 'panel')
    for z in range(15, 20):
        for y in (5, 6, 7): (p.set(70, y, z, S + 'foam', 'west') if (70, y, z) not in p.at else None)
    for x in (67, 68, 69):
        for y in (6, 7): p.set(x, y, 15, S + 'foam', 'south')
    # the council: a table too long for the room, the festival on the board, the budget gone
    for x in (64, 65, 66, 67): p.set(x, 9, 17, S + ('meeting_set' if x % 2 else 'meeting'), 'north' if x % 3 else 'south'); p.set(x, 9, 18, S + 'folding', 'north'); p.set(x, 9, 16, S + 'folding', 'south')
    p.set(69, 9, 17, S + 'staffdesk_a', 'west'); p.set(70, 9, 17, S + 'swivel', 'west'); p.set(66, 10, 15, S + 'pin_council', 'south'); p.set(62, 9, 15, S + 'cabinet', 'south'); p.set(63, 9, 15, S + 'cabinet', 'south'); p.set(69, 9, 15, S + 'trophies_view', 'south'); p.set(70, 9, 15, S + 'trophies_view', 'south'); p.set(62, 9, 19, S + 'boxes', 'north'); p.set(70, 9, 19, S + 'copier', 'west'); p.set(64, 11, 17, S + 'panel'); p.set(68, 11, 17, S + 'panel')
    for a in (64, 67): window(p, a, 6, 20, 'south', ends=('view_cr', 'view_cl')); window(p, a, 10, 20, 'south', ends=('view_cr', 'view_cl'))

def west_wing(p):
    """The staff room; over it, behind chained doors and boarded windows, what was class nought."""
    p.box(1, 0, 21, 13, 0, 32, S + 'floor_hall'); p.box(0, 0, 21, 14, 0, 33, S + 'band') if 0 else None
    for y0, k in ((1, 'wood'), (5, 'old')):
        p.box(0, y0, 21, 0, y0 + 2, 33, S + 'wall'); p.box(14, y0, 21, 14, y0 + 2, 33, S + 'wall'); p.box(0, y0, 33, 14, y0 + 2, 33, S + 'wall')
        n = S + ('foot_wood' if k == 'wood' else 'sill_old')
        for z in range(21, 33): p.set(0, y0, z, n, 'west'); p.set(14, y0, z, n, 'east')
        for x in range(1, 14): p.set(x, y0, 33, n, 'south')
        for z, x, f in [(z, 0, 'west') for z in (22, 25, 28, 31)] + [(z, 14, 'east') for z in (22, 25, 28, 31)]:
            if k == 'wood' and (z, x) == (22, 14): continue
            window(p, z, y0 + 1, x, f, 'boarded_view') if k == 'old' else window(p, z, y0 + 1, x, f, ends=('view_cl', 'view_cr') if x else ('view_cr', 'view_cl'))
        for a in (2, 5, 8, 11): window(p, a, y0 + 1, 33, 'south', 'boarded_view') if k == 'old' else window(p, a, y0 + 1, 33, 'south')
    for y, n in ((4, 'floor_old'), (8, 'floor_roof')): p.box(0, y, 21, 14, y, 33, S + 'band'); p.box(1, y, 21, 13, y, 32, S + n)
    p.box(14, 1, 22, 14, 3, 23, None); [(p.door(14, 1, z, S + 'door_front', 'east', 'left' if z == 22 else 'right'), p.set(14, 3, z, S + 'fanlight_view', 'east')) for z in (22, 23)]
    # the staff room: two islands of desks nose to nose, the deputy's across the end where everyone can be seen
    for i, z in enumerate(range(24, 29)):
        for a, b in ((3, 0), (8, 1)):
            p.set(a, 1, z, S + 'swivel', 'east'); p.set(a + 1, 1, z, S + 'staffdesk_' + 'abc'[(i + b) % 3], 'east'); p.set(a + 2, 1, z, S + 'staffdesk_' + 'abc'[(i * 2 + b + 1) % 3], 'west'); p.set(a + 3, 1, z, S + 'swivel', 'west')
    p.set(7, 1, 31, S + 'swivel', 'north'); p.set(7, 1, 30, S + 'staffdesk_b', 'north'); p.set(6, 1, 30, S + 'staffdesk_a', 'north'); p.set(8, 1, 30, S + 'staffdesk_c', 'north')
    for z in (24, 27, 30): p.set(1, 1, z, S + 'cabinet', 'east'); p.set(1, 1, z + (1 if z < 30 else -1), S + 'cubby_1', 'east') if 0 else None
    p.set(4, 2, 21, S + 'pin_planner', 'south'); p.set(7, 2, 21, S + 'keybox', 'south'); p.set(8, 3, 21, S + 'clock', 'south'); p.set(9, 3, 21, S + 'speaker', 'south'); p.set(8, 1, 21, S + 'copier', 'south'); p.set(9, 1, 21, S + 'cabinet', 'south'); p.set(1, 1, 21, 'fridge_home', 'south'); p.set(2, 1, 21, 'sink', 'south')
    p.set(1, 1, 32, 'plant_1'); p.set(13, 1, 32, 'plant_2'); p.set(11, 1, 32, 'sofa', 'north'); p.set(12, 1, 32, 'sofa', 'north'); p.set(12, 1, 30, 'court_table') if 0 else p.set(11, 1, 30, S + 'meeting', 'north'); p.set(13, 1, 26, S + 'boxes', 'west'); p.set(13, 1, 27, S + 'cubby_2', 'west'); p.set(13, 1, 28, S + 'cubby_3', 'west')
    for x in (5, 10):
        for z in (23, 26, 29): p.set(x, 3, z, S + 'tube', 'east')
    # class nought. Everything's as it was left, only pushed to the walls; what's in the middle is tape
    for z in range(22, 33): p.set(13, 5, z, S + 'pile', 'west') if z not in (30, 31) else None; (p.set(13, 6, z, S + 'pile_top', 'west') if z % 3 else None) if z not in (30, 31) else None
    for x in range(4, 13):
        p.set(x, 5, 32, S + 'pile', 'north')
        if x % 4 != 1: p.set(x, 6, 32, S + 'pile_top', 'north')
    p.set(1, 6, 28, S + 'board_zero_l', 'east'); p.set(1, 6, 25, S + 'board_zero_r', 'east'); p.set(1, 5, 32, S + 'crt', 'north'); p.set(2, 5, 32, 'crate', 'north'); p.set(3, 5, 32, 'crate_y_stack', 'north')
    for x in range(4, 11):
        for z in (23, 29): p.set(x, 5, z, S + 'ringline')
    for z in range(24, 29): p.set(3, 5, z, S + 'ringline', 'east'); p.set(11, 5, z, S + 'ringline', 'east')
    p.set(3, 5, 23, S + 'corner_red'); p.set(11, 5, 29, S + 'corner_blue'); p.set(11, 6, 31, S + 'punchbag')
    for x in (5, 6, 8, 9): p.set(x, 5, 21, S + 'oldchair', 'south')
    for z in (24, 25, 27, 28): p.set(12, 5, z, S + 'oldchair', 'west')
    p.set(12, 5, 21, S + 'oldchair', 'west') if 0 else None
    p.set(7, 7, 26, 'pendant'); p.set(4, 7, 23, 'pendant'); p.set(10, 7, 23, 'pendant'); p.set(4, 7, 29, 'pendant'); p.set(10, 7, 29, 'pendant'); p.set(2, 7, 21, S + 'tube_dead', 'east')
    for j in (0, 1): p.set(14, 6 + j, 30, None)
    p.wins = [q for q in p.wins if q[:6] != (6, 7, 'east', 31, 32, 14)]
    for j in (0, 1): p.box(14, 6 + j, 30, 14, 6 + j, 32, S + 'wall')
    window(p, 31, 6, 14, 'east', ends=('open_view', 'boarded_view')) # (one that isn't nailed any more: the way out, on to the mats)

def east_wing(p):
    """The canteen: one storey, glass to the court, a hatch where the bread's sold, a kitchen down the far side."""
    p.box(57, 0, 21, 70, 0, 32, S + 'floor_food'); p.box(56, 1, 21, 56, 3, 33, S + 'wall'); p.box(71, 1, 21, 71, 3, 33, S + 'wall'); p.box(56, 1, 33, 71, 3, 33, S + 'wall'); p.box(56, 4, 21, 71, 4, 33, S + 'band'); p.box(57, 4, 21, 70, 4, 32, S + 'floor_roof')
    for z in range(21, 33): p.set(56, 1, z, S + 'sill_wood', 'west'); p.set(71, 1, z, S + 'sill_wet', 'east')
    for x in range(57, 71): p.set(x, 1, 33, S + 'foot_wood', 'south')
    window(p, 22, 2, 56, 'west', 'open_view'); window(p, 28, 2, 56, 'west'); window(p, 31, 2, 56, 'west')
    p.box(56, 1, 25, 56, 3, 26, None); [(p.door(56, 1, z, S + 'door_front', 'west', 'right' if z == 25 else 'left'), p.set(56, 3, z, S + 'fanlight_view', 'west')) for z in (25, 26)]
    for a in (58, 61, 64): window(p, a, 2, 33, 'south')
    for z in (24, 28): window(p, z, 2, 71, 'east', 'view_frost')
    for z in (23, 27, 31):
        for x in range(59, 64): p.set(x, 1, z, S + ('mealtable_a' if (x + z) % 3 == 0 else 'mealtable_b' if x == 61 else 'mealtable'), 'north'); p.set(x, 1, z - 1, S + 'roundstool'); p.set(x, 1, z + 1, S + 'roundstool')
    for z in range(22, 31): p.set(66, 1, z, 'counter', 'west')
    for z, n in ((23, 'food_curry'), (24, 'till'), (26, 'food_ramen'), (28, 'trays'), (29, 'food_curry')): p.set(66, 2, z, n, 'west')
    p.set(66, 1, 31, 'counter', 'west'); p.set(66, 3, 24, 'stall_curry', 'west') if 0 else None
    for z, n in enumerate(('fridge_home', 'kitchen', 'sink', 'kitchen', 'stove', 'stove', 'kitchen', 'sink', 'parts', 'shelf')): p.set(70, 1, 22 + z, n, 'west')
    for z in (26, 27): p.set(70, 3, z, 'hood', 'west')
    p.set(57, 1, 22, S + 'breads', 'west'); p.set(57, 1, 23, S + 'breads', 'west'); p.set(57, 1, 21, S + 'boxes', 'south'); p.set(64, 1, 21, S + 'ticket', 'south'); p.set(65, 1, 21, S + 'ticket', 'south'); p.set(62, 1, 21, 'trash', 'south'); p.set(57, 1, 32, 'plant_1'); p.set(70, 1, 32, S + 'locker_brooms', 'north')
    p.set(55, 4, 23, S + 'lunchsign', 'west') if 0 else None
    for x in (59, 63):
        for z in (23, 27, 31): p.set(x, 3, z, S + 'tube', 'east')
    for z in (23, 28, 31): p.set(68, 3, z, S + 'tube')
    for z in (21, 22, 23, 24): p.set(55, 4, z, 'play_awning', 'west')
    p.set(55, 3, 22, S + 'lunchsign', 'west') if 0 else None

def roof(p):
    """Two huts over the stairs, a tank on one of them, the clock at the front, a high green fence, and forty by fifteen of nothing."""
    for a, b, door, f in ((0, 13, 13, 'east'), (58, 71, 58, 'west')):
        p.walls(a, 13, 4, b, 15, 14, S + 'wall'); p.box(a, 16, 4, b, 16, 14, S + 'floor_roof'); [p.set(x, 16, z, S + 'band') for x in range(a, b + 1) for z in (4, 14)]; [p.set(x, 16, z, S + 'band') for x in (a, b) for z in range(5, 14)]
        p.box(door, 13, 9, door, 14, 10, None); [p.door(door, 13, z, 'steeldoor', f, ('left' if z == 9 else 'right') if f == 'east' else ('right' if z == 9 else 'left')) for z in (9, 10)]; p.set(door + (1 if f == 'east' else -1), 15, 8, 'walllamp', f); p.set(door + (-1 if f == 'east' else 1), 15, 11, S + 'exit', 'east')
    for x in range(72):
        for z in (4, 20):
            if z == 4 and not 13 < x < 58: continue
            p.set(x, 13, z, S + 'wall'); tower = z == 4 and 33 <= x <= 37
            if not tower: p.set(x, 14, z, S + 'fence', 'north'); p.set(x, 15, z, S + 'fence_top', 'north')
    for z in range(15, 20):
        for x in (0, 71): p.set(x, 13, z, S + 'wall'); p.set(x, 14, z, S + 'fence', 'east'); p.set(x, 15, z, S + 'fence_top', 'east')
    p.box(33, 13, 4, 37, 17, 5, S + 'wall'); p.box(33, 18, 4, 37, 18, 5, 'concrete_slab', half='bottom'); p.set(35, 15, 3, S + 'bigclock', 'north')

def front(p):
    """To the street: a canopy with the name on it, bicycles under a clear roof, a clipped hedge, two banners down the piers."""
    p.box(29, 4, 1, 41, 4, 3, S + 'band'); [p.box(x, 1, 1, x, 3, 1, S + 'band') for x in (30, 40)]; [p.set(x, 4, 0, S + f'name_{i}') for i, x in enumerate((38, 35, 32))]; [p.set(x, 3, 2, S + 'panel') for x in (32, 35, 38)]
    p.set(35, 10, 3, S + 'crest', 'north')

def court(p): pass
def terraces(p): pass
def life(p): pass

def school():
    p = Plan('school_main'); p.real = True
    shell(p); roof(p); core(p, 0); core(p, 1); rooms(p); corridors(p); hall(p)
    for F, w in zip(FL, ('men', 'women', 'men')): washroom(p, F, w)
    passages(p); offices(p); west_wing(p); east_wing(p); shaft(p); front(p); court(p); terraces(p); life(p)
    return p
if __name__ == '__main__':
    import sys
    p = school(); st = (35, 1, 2)
    p.check((*FL, TOP, 2, 6, 10), [(21, 3, 13), (49, 3, 13), (21, 7, 13), (35, 7, 13), (49, 7, 13), (21, 11, 13), (35, 11, 13), (49, 11, 13), (7, 3, 26), (7, 6, 26), (6, 3, 17), (65, 3, 17), (64, 7, 17), (68, 6, 16), (66, 11, 18), (32, 3, 10)], [(st, b) for b in ((16, 1, 10), (45, 1, 10), (16, 5, 10), (33, 5, 10), (45, 5, 10), (16, 9, 10), (33, 9, 10), (45, 9, 10), (4, 1, 22), (64, 1, 25), (68, 1, 25), (63, 1, 17), (67, 5, 16), (68, 9, 17), (35, 13, 12), (6, 13, 17), (8, 9, 24), (62, 5, 26), (30, 1, 28), (7, 5, 26))]); p.people(st)
