"""The Whale Bath (くじら湯, 1934) and Whale Park (くじら公園) beside it. x 0..63 along the street, z -6..49 back from it: the pavement's z -6..-1, the lots begin at z 0.
West, the bath-house: a black timber front with a curved copper gable over the way in and a big tiled one over that; shoe lockers, the attendant's box between the
two sides, two changing rooms, a hall of white tile with a mountain painted across its far wall (its men's third whitened, the painter's half way through it), then
the boiler, the firewood, the drying deck and a chimney 33 high with the name down it. It's the quiet hour before opening: the hall's being scrubbed, the painter's up his boards.
East, the park the bath's founder gave the ward: a concrete whale you walk into by its side, and leave by the tongue or, if you stand on the wrong grating, by the
blowhole (the boiler's waste air comes out there). Swings, pipes, tyres, a pond with a plank bridge, old trees, wisteria, a gateball court, a lavatory, and after dark a noodle cart.
Four runs: `dip` (through the bath, quick), `spout` (up the chimney and down a wire, high), `mountain` (over the bathers' heads to a door in the painting, hidden), `recess` (the park, all swings)."""
import math, re
from plan import Plan, STEP, TURN
import kit
from kit import H

C = 16                       # the middle of the bath-house: the wall between the two sides stands on it
X0, X1, Z0, ZM, Z1 = 4, 28, 4, 20, 34 # its outer walls; ZM between changing rooms and hall
F = 1                        # its floor (one up from the street), so feet are at 2
LOFT = 7                     # the floor over the changing rooms
CH = (23, 40)                # the chimney's middle
WHALE = 15                   # the line the whale lies along

def big(p, name, x, y, z, f='north'):
    """One of the kit's things larger than a block; x, z is its low north-west corner once it's turned."""
    cells = [tuple(map(int, m.groups())) + (n,) for n in kit.BLOCKS if (m := re.fullmatch(name + r'_(\d+)_(\d+)_(\d+)', n))]; out = []
    for a, b, c, n in cells:
        for _ in range(TURN[f]): a, c = -c, a
        out.append((a, b, c, n))
    ox, oz = min(q[0] for q in out), min(q[2] for q in out)
    for a, b, c, n in out: p.set(x + a - ox, y + b, z + c - oz, n, f)

def roofs(p, x0, x1, z0, z1, y, k, rows, hip=0):
    """Tiles falling east and west from a ridge that runs back from the street, `rows` in from each eave (all the way: a ridge on top); `hip`: the front hipped that deep, its gable stood on it."""
    mid = (x0 + x1) // 2; name = lambda i: ('roof_eave_' if i == 0 else 'roof_lo_' if i % 2 == 0 else 'roof_hi_') + k
    for z in range(z0, z1 + 1):
        for x in range(x0, x1 + 1):
            ex, ez = min(x - x0, x1 - x), z - z0; side = 'west' if x < mid else 'east'
            if hip and ez < hip and ez <= ex:
                if ez == ex: p.set(x, y + ez // 2, z, ('roof_eave_hip_' if ez == 0 else 'roof_hip_lo_' if ez % 2 == 0 else 'roof_hip_hi_') + k, 'north' if side == 'west' else 'east')
                else: p.set(x, y + ez // 2, z, name(ez), 'north')
                if ez < hip - 1 or ex <= hip: continue # (the gable's own roof comes a block forward over the hip)
            if x == mid and rows > mid - x0: p.set(x, y + (mid - x0) // 2, z, ('ridge_end_' if z in (z0 + max(0, hip - 1), z1) else 'ridge_') + k, 'west' if z == z1 else 'east')
            elif ex < rows: p.set(x, y + ex // 2, z, name(ex), side)
    return lambda x: y + min(x - x0, x1 - x) // 2 # (how high the tiles stand over x)

def frost(p, a, y, b, at, f):
    """Frosted panes, a pair of blocks wide and two high."""
    for i in range(a, b + 1):
        for k in (0, 1): p.set(*((i, y + k, at) if f in ('north', 'south') else (at, y + k, i)), 'bath_win' + ('_up' if k else ''), f)
    p.wins.append((y, y + 1, f, a, b, at, 'brown'))

def ground(p):
    for x in range(64):
        p.box(x, 0, -5, x, 0, -1, 'paving'); p.set(x, 0, -6, 'kerb'); p.set(x, 0, -4, 'tactile')
        for z in range(0, 50): p.set(x, 0, z, 'bath_earth' if x > 30 else 'gravel' if z < 4 or x > 28 else 'concrete')
    p.box(0, 0, 35, 30, 0, 49, 'gravel')
    for z in range(1, 34): p.set(2, 0, z, 'drain_grate' if z % 9 else 'manhole', 'east')
    p.box(14, 0, 0, 18, 0, 3, 'flagstone')
    # along the pavement, on its strip: poles and wires, two trees, a lamp
    for x in (7, 25, 43, 61): p.box(x, 1, -5, x, 9, -5, 'pole'); p.set(x, 5, -5, 'street_lamp', 'south'); p.set(x, 10, -5, 'pole_arms', 'east')
    p.set(25, 2, -5, 'pole_ad'); p.set(43, 8, -5, 'pole_box'); p.set(61, 2, -5, 'pole_ad')
    for a, b in ((7, 25), (25, 43), (43, 61)):
        for x in range(a + 1, b): p.set(x, 10, -5, 'wire' if x in (a + 1, b - 1) else 'wire_low')

def shell(p):
    """What stands of the bath-house before anyone moves in."""
    p.box(X0, 0, Z0, X1, 0, Z1, 'concrete'); p.box(X0, F, Z0, X1, F, Z1, 'ishigaki')
    p.box(X0 + 1, F, Z0 + 1, X1 - 1, F, ZM, 'bath_hinoki'); p.box(11, F, 4, 21, F, 8, 'flagstone'); p.box(X0 + 1, F, ZM + 1, X1 - 1, F, Z1 - 1, 'bath_floor')
    # the front half: black boards to the shoulder, white plaster over them, posts every third block, a beam along the top
    def skin(x, y, z, f, post):
        n = ('timber_wall' if post else 'wood_charred') if y < 4 else ('post_plaster_white' if post else 'dado_plaster_white') if y == 4 else ('cross_plaster_white' if post else 'beam_plaster_white') if y == 8 else ('post_plaster_white' if post else 'plaster_white')
        p.set(x, y, z, n, f)
    for y in range(2, 9):
        for x in range(X0, X1 + 1): skin(x, y, Z0, 'north', x % 3 == 1)
        for z in range(Z0 + 1, ZM + 1): skin(X0, y, z, 'west', z % 3 == 1 or z == ZM); skin(X1, y, z, 'east', z % 3 == 1 or z == ZM)
    for a in (5, 8, 23, 26): frost(p, a, 5, a + 1, Z0, 'north')
    for a in (8, 14): frost(p, a, 5, a + 1, X0, 'west'); frost(p, a, 5, a + 1, X1, 'east')
    # its roof: hipped to the street with a gable stood on it, plain behind; the gable's face latticed
    top = roofs(p, X0 - 2, X1 + 2, Z0 - 2, ZM + 1, 9, 'grey', 99, hip=6)
    for x in range(10, 23):
        for y in range(12, top(x)): p.set(x, y, 8, 'bath_gable' if (x, y) not in ((15, 13), (16, 13), (17, 13)) else 'bath_louvre')
    for x in range(X0 + 1, X1):
        for y in range(8, top(x)): p.set(x, y, ZM, 'post_plaster_white' if x % 3 == 1 else 'dado_plaster_white' if y == 8 else 'plaster_white', 'south')
    # the hall behind it: white glazed tile, copper roof half way up the other, and a lantern on top to let the steam go
    for y in range(2, 7):
        for z in range(ZM + 1, Z1 + 1): [p.set(x, y, z, 'bath_wallband' if y == 3 else 'bath_wall') for x in (X0, X1)]
    top = roofs(p, X0 - 2, X1 + 2, ZM + 1, Z1 + 1, 6, 'teal', 11); p.box(13, 11, ZM + 1, 19, 11, Z1 + 1, 'metal_grey')
    for x in range(X0, X1 + 1):
        for y in range(2, 11 if 13 <= x <= 19 else top(x)): p.set(x, y, Z1, 'bath_wall' if y < 9 else 'bath_sky')
    for x in range(X0 + 1, X1): # (boarded under the tiles, pale blue, as they always are)
        for z in range(ZM + 1, Z1): p.set(x, (11 if 13 <= x <= 19 else top(x)) - 1, z, 'bath_sky_slab', half='top')
    for z in range(23, 36, 4): z < Z1 and [p.set(x, y, z, 'bath_win' if y == 4 else 'bath_win_up', f) for x, f in ((X0, 'west'), (X1, 'east')) for y in (4, 5)] and [p.set(x, y, z + 1, 'bath_win' if y == 4 else 'bath_win_up', f) for x, f in ((X0, 'west'), (X1, 'east')) for y in (4, 5)] and [p.wins.append((4, 5, f, z, z + 1, x, 'brown')) for x, f in ((X0, 'west'), (X1, 'east'))]
    p.box(15, 10, 25, 17, 11, 31, None); p.box(14, 10, 25, 14, 10, 31, None); p.box(18, 10, 25, 18, 10, 31, None); p.box(14, 11, 25, 14, 11, 31, 'bath_hinoki_slab', half='top'); p.box(18, 11, 25, 18, 11, 31, 'bath_hinoki_slab', half='top')
    for y in (12, 13):
        for x in range(13, 20): [p.set(x, y, z, 'wood_charred' if x in (13, 19) else 'bath_louvre', f) for z, f in ((24, 'north'), (32, 'south'))]
        for z in range(25, 32): [p.set(x, y, z, 'bath_louvre' if z % 3 else 'wood_charred', f) for x, f in ((13, 'west'), (19, 'east'))]
    for x, f in ((13, 'west'), (19, 'east')): p.box(x, 12, 28, x, 13, 28, None); p.door(x, 12, 28, 'bath_sash', f)
    roofs(p, 12, 20, 23, 33, 14, 'teal', 99); [p.set(x, 14, z, 'wood_charred') for z in (24, 32) for x in (14, 15, 16, 17, 18)]; [p.set(C, 15, z, 'wood_charred') for z in (24, 32)]

def way_in(p):
    """The porch, its curved gable, and the hall where shoes come off."""
    p.box(14, 2, Z0, 18, 6, Z0, None); p.box(14, 5, Z0, 18, 6, Z0, 'bath_lattice'); p.box(13, 2, Z0, 13, 6, Z0, 'timber_wall'); p.box(19, 2, Z0, 19, 6, Z0, 'timber_wall')
    p.box(13, F, 1, 19, F, 3, 'flagstone'); p.box(14, F, 0, 18, F, 0, 'flagstone_slab', half='bottom'); p.set(13, F, 0, None); p.box(14, F, 4, 18, F, 4, 'flagstone')
    for i, up in kit_kara():
        for z in range(-1, 4): p.set(11 + i, 6 + up, z, f'bath_kara{"f" if z == -1 else ""}_{i}')
    for x in (12, 20): p.set(x, 1, 0, 'bath_porch_foot'); p.box(x, 2, 0, x, 4, 0, 'bath_porch_post'); [p.set(x, 5, z, 'bath_porch_beam', 'east') for z in (1, 2, 3)]
    for x in range(11, 22): p.set(x, 5, 0, 'bath_porch_beam')
    p.set(16, 6, 0, 'bath_relief'); p.box(14, 6, 0, 14, 6, 0, 'bath_porch_post'); p.box(18, 6, 0, 18, 6, 0, 'bath_porch_post'); p.set(16, 7, 0, 'bath_porch_post')
    p.set(17, 4, 3, 'bath_yu_0'); p.set(15, 4, 3, 'bath_yu_1'); p.row(13, 5, 3, ['timber_beam'] * 7) # (the left half as you come up to it is the higher x)
    for x in (13, 19): p.set(x, 5, 2, 'lantern_white')
    p.set(13, 3, 3, 'bath_hours'); p.set(X0 + 1, 5, 3, 'sign_sento')
    # shoes: lockers down both sides, two high, a stand for umbrellas, the doors either side of the board that says what it costs
    for y in range(2, 7):
        for z in range(5, 10): [p.set(x, y, z, 'wood_charred' if y < 4 else 'plaster_white') for x in (10, 22)]
        for x in range(11, 22): p.set(x, y, 9, 'timber_wall' if y < 4 and x in (11, 14, 18, 21) else 'wood_charred' if y < 4 else 'beam_plaster_white' if y == 6 else 'post_plaster_white' if x in (11, 14, 18, 21) else 'plaster_white')
    for z in (5, 6, 7): [p.set(x, y, z, f'bath_shoes_{(z + y + x) % 3}', f) for x, f in ((11, 'east'), (21, 'west')) for y in (2, 3)]
    p.set(11, 2, 8, 'bath_brollies', 'east'); p.set(21, 2, 8, 'plant_2')
    for x, k in ((12, 'm'), (19, 'w')): p.box(x, 2, 9, x + 1, 3, 9, None); [p.door(x + i, 2, 9, 'slide_wood', side='left' if i == 0 else 'right') for i in (0, 1)]; p.set(x, 4, 8, 'bath_noren_' + k)
    p.set(16, 4, 8, 'bath_prices'); p.set(16, 2, 8, 'bath_bench'); p.set(15, 2, 8, 'bath_bench'); p.set(17, 2, 8, 'bath_bench')
    p.set(13, 6, 6, 'bath_lamp'); p.set(19, 6, 6, 'bath_lamp')

def kit_kara():
    """Each slice of the curved gable, and how many blocks up it sits."""
    kara = lambda x: 4 + 32 * (1 + math.cos(math.pi * min(1, abs(x - 88) / 88))) / 2 + (0 if abs(x - 88) / 88 < .86 else (abs(x - 88) / 88 - .86) * 22)
    return [(i, math.floor((max(kara(16 * i + 4 * k + 2) for k in range(4)) - .01) / 16)) for i in range(11)]

def changing(p):
    """The two changing rooms: the same, turned over, but for what men and women each wait about on. The floor over them is the loft's."""
    p.box(X0 + 1, LOFT, Z0 + 1, X1 - 1, LOFT, ZM - 1, 'bath_gotenjo'); p.box(X0 + 1, LOFT, ZM, X1 - 1, LOFT, ZM, 'wood_charred')
    # the attendant's box, astride the wall: up a step, a ledge to each side for the money
    p.box(15, 2, 10, 17, 2, 11, 'bath_tansu'); p.set(15, 3, 10, 'bath_bandai', 'west'); p.set(17, 3, 10, 'bath_bandai', 'east'); p.set(15, 3, 11, 'bath_bandai_end', 'west'); p.set(17, 3, 11, 'bath_bandai_end', 'east'); p.set(16, 3, 11, 'cushion')
    p.set(16, 5, 10, 'bath_clock', 'south')
    # the wall between: boards, mirrors on both faces
    for z in range(12, ZM): p.box(C, 2, z, C, 3, z, 'bath_hinoki'); p.set(C, 4, z, 'bath_hinoki')
    for z in range(13, 18):
        for x, f in ((15, 'west'), (17, 'east')): p.set(x, 3, z, 'bath_mirror' + ('2' if z % 2 else ''), f); p.set(x, 2, z, 'bath_vanity', f)
    for x, f in ((15, 'west'), (17, 'east')): p.set(x, 2, 18, 'bath_lockers_1', f); p.set(x, 3, 18, 'bath_lockers_2', f); p.set(x, 2, 19, 'bath_lockers_0', f); p.set(x, 3, 19, 'bath_lockers_0', f)
    # the wall to the hall: glass over boards, two doors to a side; a flap over the wall, so the attendant can shout through to both
    for x in range(X0 + 1, X1):
        for y in range(2, 7): p.set(x, y, ZM, 'timber' if x == C or x in (11, 14, 18, 21) else 'bath_wall' if y == 2 else 'wood_charred' if y == 6 else 'bath_clearwin')
    for x in (12, 19): p.box(x, 2, ZM, x + 1, 3, ZM, None); [p.door(x + i, 2, ZM, 'bath_sash', side='left' if i == 0 else 'right') for i in (0, 1)]; [p.set(x + i, 2, ZM - 1, 'bath_mat') for i in (0, 1)]
    p.box(C, 2, ZM, C, 4, ZM, 'bath_wall'); p.box(C, 5, ZM, C, 6, ZM, None); p.door(C, 5, ZM, 'bath_sash')
    for side in (-1, 1): # (men to the west, -1; women to the east)
        X = lambda d: C + side * d; out, ins = ('east', 'west') if side < 0 else ('west', 'east') # what stands on the outer wall faces in: `out`
        for z in range(11, 19):
            if z == 15: p.set(X(11), 2, z, 'bath_goldfish' if side < 0 else 'plant_1', out); continue
            p.set(X(11), 2, z, f'bath_lockers_{z % 3}' if z != 13 else 'bath_lockers_open', out); z != 13 and p.set(X(11), 3, z, f'bath_lockers_{(z + 1) % 3}', out)
        for z in (13, 14, 15): p.set(X(6), 2, z, f'bath_lockers_{z % 3}', out if z != 14 else out); p.set(X(5), 2, z, f'bath_lockers_{(z + 2) % 3}', ins)
        p.set(X(6), 3, 14, 'bath_baskets'); p.set(X(6), 2, 16, 'bath_rattan', 'south'); p.set(X(5), 2, 16, 'bath_rattan', 'south'); p.set(X(6), 2, 12, 'bath_rattan'); p.set(X(5), 2, 12, 'bath_rattan')
        p.set(X(8), 2, 19, 'bath_scales'); p.set(X(9), 2, 19, 'bath_milk'); p.set(X(10), 2, 19, 'bath_milk'); p.set(X(11), 2, 19, 'bath_basket')
        p.set(X(5), 6, 14, 'bath_ceilfan'); [p.set(X(d), 6, z, 'bath_lamp') for d, z in ((9, 11), (9, 17), (3, 17), (3, 12))]
        p.set(X(9), 6, 6, 'bath_lamp'); p.set(X(5), 3, 10, 'bath_rules', 'south'); p.set(X(3), 5, 10, 'bath_study_' + ('snow' if side < 0 else 'dawn'), 'south'); p.set(X(5), 5, 10, 'bath_film', 'south'); p.set(X(2), 3, 10, 'posters' if side < 0 else 'bath_film', 'south')
    # the men's corner: two old massage chairs and the television; and the step-chest, drawers all the way up to the loft
    p.set(5, 2, 6, 'bath_massage', 'east'); p.set(5, 2, 8, 'bath_massage', 'east'); p.set(7, 2, 5, 'tv', 'south'); p.set(5, 2, 5, 'plant_1'); p.set(5, 2, 10, 'bookcase', 'east')
    p.stair(9, 2, 5, 'south', 6, 'bath_hinoki', under='bath_tansu'); p.box(9, LOFT, 7, 9, LOFT, 9, None)
    for z in range(5, 10): p.set(9, z - 2, z, 'stair_rail', 'south') # (its open side)
    # the women's: the hood dryers, a bench by them
    p.set(27, 2, 6, 'bath_dryer', 'west'); p.set(27, 2, 7, 'bath_dryer', 'west'); p.set(27, 2, 8, 'bath_dryer', 'west'); p.set(24, 2, 5, 'bath_rattan', 'south'); p.set(25, 2, 5, 'bath_rattan', 'south'); p.set(27, 2, 5, 'plant_2'); p.set(23, 2, 7, 'bookcase', 'east'); p.set(23, 2, 8, 'bath_baskets'); p.set(23, 4, 7, 'bath_film', 'east'); p.set(9, 3, 11, None)
    p.set(27, 2, 10, 'basin', 'west')

def hall(p):
    """The hall: the wall down the middle, taps, two tubs a side let into the floor, the mountain; round logs across it overhead."""
    for z in range(ZM + 1, Z1): p.box(C, 2, z, C, 3, z, 'bath_wall'); p.set(C, 3, z, 'bath_wallband'); p.set(C, 4, z, 'bath_wall');
    for z in (22, 25, 28, 31): # (a beam every three; the last but two short of the painting)
        for x in range(6, 27): p.set(x, 6, z, 'bath_beam')
    for z, xs in ((22, (10, 22)), (28, (10, 22))):
        for x in xs: p.box(x, 7, z, x, 8, z, 'timber')
    for side in (-1, 1):
        X = lambda d: C + side * d; out, ins = ('east', 'west') if side < 0 else ('west', 'east')
        for z in range(22, 28):
            p.set(X(11), 2, z, 'bath_wash', out); p.set(X(5), 2, z, 'bath_island', 'east'); z > 22 and p.set(X(1), 2, z, 'bath_wash', ins)
            z not in (23, 24, 27, 28) and p.set(X(11), 3, z, 'bath_shower', out); z > 22 and p.set(X(1), 3, z, 'bath_shower', ins)
        for d, z, n in ((10, 23, 'bath_stool_set'), (10, 25, 'bath_stool'), (10, 26, 'bath_stool_set'), (7, 22, 'bath_stool_set'), (7, 25, 'bath_stool'), (3, 24, 'bath_stool_set'), (2, 26, 'bath_stool')): p.set(X(d), 2, z, n, 'south' if n == 'bath_stool' else 'north')
        p.set(X(7), 2, 21, 'bath_buckets'); p.set(X(8), 2, 21, 'bath_buckets', 'south'); p.set(X(9), 2, 21, 'bath_stool')
        # tubs: the big one by the middle, a small hot one by the wall; granite round them
        for x0, x1 in ((1, 6), (8, 11)):
            for d in range(x0, x1 + 1):
                for z in range(30, Z1): p.set(X(d), 0, z, 'bath_tub'); p.set(X(d), 1, z, 'water')
        for z in range(29, Z1): p.set(X(7), F, z, 'bath_rim'); p.set(X(7), 2, z, 'bath_rim_slab', half='bottom')
        for d in range(1, 12): p.set(X(d), F, 29, 'bath_rim'); d != 4 and p.set(X(d), 2, 29, 'bath_rim_slab', half='bottom')
        p.set(X(3), 2, 33, 'bath_spout'); p.set(X(9), 2, 33, 'bath_spout')
        p.set(X(7), 3, 29, 'bath_grab', 'north'); p.set(X(7), 2, 28, 'bath_bucket'); p.set(X(11), 4, 32, 'bath_temp_hot' if side < 0 else 'bath_temp_herb', out); p.set(X(1), 4, 31, 'bath_temp_mild', ins)
        for d, z in ((8, 23), (3, 23), (8, 30), (3, 30)): p.set(X(d), 5, z - 1 if z == 23 else 31, 'bath_lamp')
        for d, z in ((8, 26), (3, 26)): p.set(X(d), 5, 25, 'bath_lamp')
        p.set(X(9), 1, 21, 'drain_grate'); [p.set(X(8), F, z, 'drain_grate', 'east') for z in range(22, 29)]; [p.set(X(3), F, z, 'drain_grate', 'east') for z in range(22, 29)]
    # the mountain, across both sides over the tubs; its middle, at the snow, is a door
    for i in range(7): p.set(26 - 3 * i, 4, 33, f'bath_mural_a{i}')
    p.set(5, 4, 33, 'bath_mural_a7')
    for n, x in (('b0', 21), ('b1', 18), ('b2', 14), ('b3', 11)): p.set(x, 7, 33, 'bath_mural_' + n)
    p.set(C, 8, 33, 'bath_mural_c0'); p.box(C, 6, Z1, C, 7, Z1, None); p.door(C, 6, Z1, 'bath_hatch')
    # the men's big tub is dry today: boards over it, the painter's trestles and planks up to where the white begins
    for x in range(10, 16):
        for z in range(30, Z1): p.set(x, 1, z, 'bath_hinoki') if (x, z) != (10, 30) else p.set(x, 1, z, 'bath_hinoki')
    p.set(13, 2, 33, None); p.set(15, 4, 31, None); p.set(12, 2, 31, 'bath_paints'); p.set(15, 2, 30, 'bath_scroll_rack'); p.set(14, 2, 30, 'bath_paints', 'south')
    for x in (8, 11): p.box(x, 2, 32, x, 3, 32, 'bath_trestle')
    p.box(7, 4, 32, 12, 4, 32, 'bath_hinoki_slab', half='top'); p.set(9, 4, 32, 'play_loose'); p.set(12, 5, 32, 'bath_paints', 'east')
    p.set(13, 2, 32, 'crate_stack'); p.set(13, 3, 32, 'crate_y_stack'); p.set(14, 2, 32, 'crate_stack', 'south')
    p.set(18, 2, 22, 'bath_scrub', 'south')

def loft(p):
    """Over the changing rooms, the length of the roof: where the bath keeps what it can't throw away. Clear down the middle."""
    for z in range(6, ZM): [p.box(x, 8, z, x, 9, z, 'bath_hinoki') for x in (6, 26)]
    p.box(7, 8, 5, 25, 9, 5, 'bath_hinoki')
    for x, f in ((8, 'east'),): [p.set(x, 8, z, 'stair_guard', 'west') for z in (7, 8, 9)]
    for z in (7, 8, 9): p.set(10, 8, z, 'stair_guard', 'east')
    p.set(9, 8, 6, 'stair_guard', 'north')
    for z in (9, 14, 19): # (ties across, with the lamps on them)
        if z < 19: [p.set(x, 12, z, 'bath_beam') for x in range(9, 24)]; [p.set(x, 11, z, 'bath_lamp') for x in (11, 21)]; p.box(C, 13, z, C, 15, z, 'timber')
    p.stair(C, 8, 16, 'south', 4, 'bath_hinoki', under='bath_tansu'); p.box(C, 12, ZM, C, 13, ZM, None); p.door(C, 12, ZM, 'bath_sash', 'south')
    for i, z in enumerate(range(16, 20)): p.set(C, 9 + i, z, 'stair_rail', 'south')
    p.box(20, 8, ZM, 20, 9, ZM, None); p.door(20, 8, ZM, 'bath_sash', 'south') # (a low sash out over the hall: the first beam's a step away)
    for x, k in ((9, 'dawn'), (12, 'night'), (15, 'rust')): p.set(x, 8, 6, 'bath_lean_' + k, 'south')
    p.set(22, 8, 6, 'bath_lean_snow', 'south')
    for x, z, n, f in ((7, 11, 'bath_baskets', 'east'), (7, 12, 'bath_baskets', 'south'), (7, 13, 'bath_buckets', 'east'), (7, 15, 'bath_scroll_rack', 'east'), (7, 17, 'drum_taiko', 'east'), (7, 19, 'crate_stack', 'east'), (8, 19, 'crate', 'east'), (25, 7, 'bath_shoes_1', 'west'), (25, 8, 'bath_shoes_2', 'west'), (25, 10, 'bath_scales', 'west'), (25, 12, 'bath_dryer', 'west'), (25, 14, 'bath_stool', 'west'), (25, 15, 'bath_buckets', 'west'), (25, 18, 'crate_y_stack', 'north'), (24, 19, 'crate_stack', 'north'), (19, 6, 'bath_paints', 'south')): p.set(x, 8, z, n, f)
    p.box(12, LOFT, 9, 20, LOFT, 14, 'tatami'); p.set(14, 9, 19, 'scroll')

def back(p):
    """Behind: the boiler room with the drying deck on it, the painter's room between, the chimney, the wood, the truck that brings it."""
    a, b, d = 5, 19, 43
    p.box(a, 0, 35, b, 0, d, 'concrete_dark')
    for y in range(1, 5):
        w = 'bath_brick' if y < 3 else 'metal_rust'
        p.box(a, y, 35, a, y, d, w); p.box(b, y, 35, b, y, d, w); p.box(a, y, d, b, y, d, w)
    p.box(a, 5, 35, b, 5, d, 'bath_conc'); p.box(13, 1, d, 16, 3, d, None); [p.door(x, 1, d, 'garage', 'south') for x in range(13, 17)]; p.box(b, 1, 37, b, 2, 37, None); p.door(b, 1, 37, 'steeldoor', 'east')
    for x in (7, 9): p.set(x, 3, d, 'bath_win', 'south'); p.set(x + 1, 3, d, 'bath_win', 'south')
    big(p, 'bath_boiler', 8, 1, 35, 'south'); p.set(9, 2, 39, 'bath_firedoor', 'south'); p.box(8, 0, 39, 10, 0, 40, 'bath_iron')
    for x in (6, 12, 14, 16): p.set(x, 3, 35, 'bath_pipes' if x != 14 else 'bath_valve', 'south')
    p.set(13, 3, 35, 'bath_pipes', 'south'); p.set(15, 3, 35, 'bath_pipes', 'south'); p.set(7, 3, 35, 'bath_pipes', 'south')
    for x, z, n, f in ((6, 38, 'bath_shovel', 'east'), (6, 40, 'bath_logs', 'east'), (6, 41, 'bath_logs', 'east'), (6, 42, 'bath_logs', 'east'), (7, 42, 'bath_logs', 'north'), (18, 40, 'chair', 'west'), (18, 41, 'table', 'west'), (18, 42, 'bath_goldfish', 'west'), (12, 42, 'drum', 'north'), (14, 36, 'bath_massage', 'south'), (17, 35, 'parts', 'south'), (16, 35, 'workbench', 'south'), (18, 39, 'bookcase', 'west')): p.set(x, 1, z, n, f)
    p.set(6, 2, 41, 'bath_logs', 'east'); p.set(6, 2, 42, 'bath_logs', 'east'); p.set(6, 3, 42, 'bath_logs_top', 'east'); p.set(6, 2, 40, 'bath_logs_top', 'east'); p.set(7, 2, 42, 'bath_logs_top')
    for z in (40, 41): p.set(12, 1, z, 'play_belt', 'north');
    for x, z in ((8, 41), (15, 39), (15, 41)): p.set(x, 4, z, 'bath_tubelight')
    p.set(18, 3, 40, 'posters', 'west')
    # the flue: up out of the boiler, along over the roof on saddles, into the chimney
    p.box(9, 5, 37, 9, 6, 37, 'bath_iron'); p.box(9, 6, 38, 9, 6, 40, 'bath_iron'); p.box(10, 6, 40, 21, 6, 40, 'bath_iron')
    # the chimney
    cx, cz = CH; T = 33
    for y in range(1, T + 1):
        band = y % 6 == 1
        for (dx, dz), f in zip(((-1, -1), (1, -1), (1, 1), (-1, 1)), ('north', 'east', 'south', 'west')): p.set(cx + dx, y, cz + dz, 'bath_chimney_band' if band else 'bath_chimney', f)
        for (dx, dz), f in zip(((0, -1), (1, 0), (0, 1), (-1, 0)), ('north', 'east', 'south', 'west')): p.set(cx + dx, y, cz + dz, 'bath_chimney_face' if band else 'bath_conc', f)
        if y < 6: p.set(cx, y, cz, 'bath_brick')
    p.box(cx - 1, 1, cz - 1, cx + 1, 2, cz + 1, 'bath_brick'); p.set(cx, T, cz, 'grate')
    for i in range(4): p.set(cx, 30 - 3 * i, cz - 2, f'bath_ch{i}')
    for y in range(7, T + 1): p.set(cx - 2, y, cz, 'bath_rungs', 'y')
    P = 18 # (half way: a ring to stand on)
    for x in range(cx - 2, cx + 3):
        for z in range(cz - 2, cz + 3):
            if max(abs(x - cx), abs(z - cz)) == 2 and (x, z) != (cx - 2, cz):
                p.set(x, P, z, 'grate'); dx, dz = x - cx, z - cz
                f = ('north' if dz == -2 else 'south' if dz == 2 else 'west' if dx == -2 else 'east'); g = {(-2, -2): 'west', (2, -2): 'north', (2, 2): 'east', (-2, 2): 'south'}.get((dx, dz)) # (a rail stands along the back edge of its block, so it's turned to face in)
                p.set(x, P + 1, z, 'rail_steel_corner' if g else 'rail_steel', {'north': 'south', 'south': 'north', 'east': 'west', 'west': 'east'}[f] if not g else {'west': 'south', 'north': 'west', 'east': 'north', 'south': 'east'}[g])
    p.set(cx + 2, T, cz, 'grate'); p.set(cx + 2, T + 1, cz, 'play_zip', 'east'); p.box(cx, T + 1, cz, cx, T + 4, cz, 'bar_steel', 'y')
    # the drying deck: three poles of towels, a rail round it, steel steps up from the yard; the exhaust fan by the hall's gable
    for z in (39, 42):
        for x in (6, 10) if z == 39 else (11, 15, 18): p.set(x, 6, z, 'bath_pole_foot'); p.set(x, 7, z, 'bath_pole_fork')
    for x in range(6, 11): p.set(x, 8, 39, 'bar_bamboo', 'x'); x % 4 != 2 and p.set(x, 7, 39, f'bath_towels_{x % 3}')
    for x in range(11, 19): p.set(x, 8, 42, 'bar_bamboo', 'x'); x not in (11, 15, 18) and p.set(x, 7, 42, f'bath_towels_{(x + 1) % 3}')
    for x in range(a, b + 1): p.set(x, 6, d, 'rail_steel', 'north') if x not in (a, b) else p.set(x, 6, d, 'rail_steel_corner', 'north' if x == b else 'east')
    for z in range(36, d): p.set(a, 6, z, 'rail_steel', 'east'); z not in (39, 40, 41) and p.set(b, 6, z, 'rail_steel', 'west')
    p.set(7, 6, 36, 'bath_bench', 'south'); p.set(6, 6, 36, 'plant_1'); p.set(12, 6, 39, 'bath_basket'); p.set(17, 6, 39, 'bath_cat_a', 'east'); p.set(11, 6, 37, 'play_fan')
    for i in range(5): p.set(4, 1 + i, 42 - i, 'grate_step', 'north'); i > 1 and i % 2 == 0 and p.box(4, 1, 42 - i, 4, i, 42 - i, 'timber_steel')
    p.set(4, 5, 37, 'grate'); p.set(4, 6, 37, 'rail_steel', 'south'); p.set(a, 6, 37, None); p.box(4, 1, 37, 4, 4, 37, 'timber_steel')
    # the painter's room, let in under the hall's back eave: nothing shows it from the yard but one small window
    p.box(13, 6, 35, 19, 9, 38, 'siding'); p.box(14, 6, 35, 18, 8, 37, None); p.box(14, 5, 35, 18, 5, 37, 'tatami'); p.box(13, 10, 36, 19, 10, 38, 'metal_grey_slab', half='bottom'); p.box(14, 9, 35, 18, 9, 37, 'wood_amber')
    p.box(18, 6, 38, 18, 7, 38, None); p.door(18, 6, 38, 'steeldoor', 'south'); p.set(15, 7, 38, 'bath_win', 'south'); p.set(16, 7, 38, 'bath_win', 'south')
    p.set(16, 8, 36, 'bath_lamp'); p.set(14, 6, 37, 'desk', 'east'); p.set(14, 6, 36, 'bath_scroll_rack', 'east'); p.set(14, 6, 35, 'bookcase', 'east'); p.set(18, 6, 35, 'futon', 'south'); p.set(17, 6, 37, 'bath_paints'); p.set(16, 6, 37, 'cushion'); p.set(14, 7, 36, 'bath_study_dawn', 'east'); p.set(18, 8, 36, 'bath_study_night', 'west'); p.set(15, 6, 37, 'bath_cat_b', 'north')
    for x, k in ((14, 'snow'), (18, 'rust')): p.set(x, 7, 35, 'bath_study_' + k, 'south')
    # the yard: wood stacked down the back wall under a lean-to, the truck, a heap of sawdust under blue sheet, a tank on legs
    p.box(0, 1, 49, 30, 2, 49, 'garden_wall'); p.box(0, 3, 49, 30, 3, 49, 'coping', 'east')
    for x in range(6, 18):
        for y in range(1, 4 - (x % 5 == 2)): p.set(x, y, 48, 'bath_logs')
        p.set(x, 3 if x % 5 == 2 else 4, 48, 'bath_logs_top') if x % 3 else None
    for x in (5, 11, 18): p.box(x, 1, 47, x, 4, 47, 'timber')
    p.box(4, 5, 46, 19, 5, 48, 'metal_rust_slab', half='bottom')
    big(p, 'bath_truck', 22, 1, 44, 'west')
    for x in (24, 25): [p.set(x, 2, z, 'bath_scrap', 'east') for z in (44, 45)]
    p.set(20, 1, 47, 'bath_block'); p.set(20, 1, 48, 'crate_y_stack', 'east')
    for x in (26, 27, 28): [p.set(x, 1, z, 'play_mat') for z in (47, 48)]
    p.set(27, 2, 48, 'play_mat')
    for x in (26, 28):
        for z in (36, 38): p.box(x, 1, z, x, 7, z, 'timber_steel')
    p.box(26, 8, 36, 28, 8, 38, 'grate'); p.box(27, 1, 37, 27, 7, 37, 'duct'); p.box(26, 9, 36, 27, 10, 37, 'tank')

def alley(p):
    """West of the bath: too narrow for the truck by a hand, wide enough for two to fight in single file."""
    p.box(0, 1, 0, 0, 2, 48, 'garden_wall'); p.box(0, 3, 0, 0, 3, 48, 'coping')
    for z, n in ((11, 'meters'), (12, 'meters')): p.set(3, 1, z, n, 'west')
    for z in (17, 18): p.set(3, 1, z, 'aircon', 'west')
    p.set(3, 1, 22, 'crate_stack', 'west'); p.set(3, 1, 23, 'crate_y_stack', 'west'); p.set(3, 2, 23, 'crate', 'west'); p.set(1, 1, 24, 'crate_stack', 'east'); p.set(1, 1, 25, 'crate_y', 'east'); p.set(3, 1, 27, 'bike', 'north'); p.set(3, 1, 30, 'trash', 'west'); p.set(1, 1, 14, 'plant_1'); p.set(1, 1, 15, 'plant_2'); p.set(1, 1, 16, 'hydrangea')
    p.set(3, 4, 10, 'walllamp', 'west'); p.set(3, 4, 21, 'walllamp', 'west'); p.set(3, 4, 32, 'walllamp', 'west')
    for y in range(1, 6): p.set(3, y, 33, 'drain', 'west')

def forecourt(p):
    """In front: a garden the width of a bench one side; the machine, the buckets and a game nobody's finished the other."""
    for x in range(0, 12): p.set(x, 1, 0, 'bath_fence') if x not in (1, 2, 3) else None
    p.set(0, 1, 0, 'garden_wall'); p.box(5, 0, 1, 11, 0, 3, 'turf'); p.set(6, 1, 2, 'niwaki'); p.set(9, 1, 1, 'toro')
    for x, z, n in ((5, 1, 'azalea'), (7, 1, 'fern'), (8, 2, 'shrub'), (10, 2, 'fern'), (5, 3, 'hydrangea'), (8, 3, 'azalea'), (10, 1, 'azalea'), (11, 2, 'shrub'), (10, 3, 'hydrangea'), (7, 3, 'fern')): p.set(x, 1, z, n)
    p.set(23, 1, 3, 'vend_blue'); p.set(24, 1, 3, 'vend'); p.set(26, 3, 3, 'bath_firepails'); p.set(26, 1, 3, 'bath_shogi'); p.set(25, 1, 3, 'bath_bench'); p.set(27, 1, 3, 'bath_bench'); p.set(28, 1, 3, 'plant_1')
    for x, n in ((22, 'bike'), (23, 'bike_blue'), (24, 'bike')): p.set(x + 4, 1, 0, n, 'south')

def tree(p, x, z, h, r, n, bark='bark', seed=0, wide=0, y=1):
    """Trunk, five limbs, a ragged crown to each."""
    for dx in range(-wide, wide + 1):
        for dz in range(-wide, wide + 1):
            if abs(dx) + abs(dz) <= wide + (wide > 0) - (wide > 0): p.box(x + dx, y, z + dz, x + dx, y + h, z + dz, bark)
    for k, (dx, dz, dy) in enumerate(((2, 1, -1), (-2, 1, 0), (0, -2, -1), (1, 2, 1), (-1, -1, 2))):
        if (dx // 2, dz // 2) != (0, 0): p.set(x + dx // 2, y + h - 1, z + dz // 2, bark)
        p.blob(x + dx, y + h + dy, z + dz, r - .5 * (k % 2), n, .7, seed + k, .06)

def whale(p):
    """Thirteen of concrete, blue over white: high at the head, down to a tail you can walk up. Hollow: in by the side, up two steps to the mouth, out on the tongue."""
    tall = {42: 5.6, 43: 6.2, 44: 6.5, 45: 6.6, 46: 6.6, 47: 6.5, 48: 6.3, 49: 5.9, 50: 5.4, 51: 4.7, 52: 4.0, 53: 3.3, 54: 2.6, 55: 2.0}; wide = {42: 3.6, 43: 4.3, 44: 4.5, 45: 4.5, 46: 4.5, 47: 4.5, 48: 4.4, 49: 4.1, 50: 3.8, 51: 3.3, 52: 2.9, 53: 2.4, 54: 2.0, 55: 1.5}
    p.box(35, 0, 10, 41, 0, 20, 'bath_sand')
    for x, h0 in tall.items():
        for z in range(10, 21):
            dz = abs(z - WHALE); w = wide[x]
            if dz > w: continue
            h = max(1.25, h0 * max(0, 1 - (dz / (w + .4)) ** 3) ** .5); p.ground(x, z, h, 'bath_whale', under='bath_whale'); h >= 2 and p.set(x, 1, z, 'bath_belly')
    p.box(44, 2, 14, 50, 4, 16, None); p.box(44, 1, 14, 50, 1, 16, 'bath_belly'); p.box(42, 3, 14, 43, 4, 16, None); p.box(42, 1, 14, 43, 2, 16, 'bath_terrazzo') # (belly, mouth)
    p.box(49, 1, 17, 49, 3, 20, None); p.box(49, 0, 17, 49, 0, 19, 'bath_belly') # (the way in, under its fin)
    p.box(48, 5, WHALE, 48, 7, WHALE, None); p.set(48, 1, WHALE, 'play_fan'); [p.set(48 + a, 6, WHALE + b, 'bath_whale_l2') for a, b in ((-1, 0), (1, 0), (0, -1), (0, 1)) if False]
    for x in (45, 47): [p.set(x, y, z, 'bath_belly') for y, z in ((2, 14), (2, 16))] if False else None
    for x in (46, 50): p.box(x, 3, 10, x, 3, 13, None) # (portholes: light in, and a look out)
    p.set(46, 4, 14, 'walllamp', 'south'); p.set(44, 2, 16, 'crate'); p.set(45, 2, 16, 'cushion'); p.set(50, 2, 14, 'bookcase', 'south'); p.set(50, 2, 16, 'cushion')
    # the lower jaw, and the tongue down over it into the sand, a rail to slide on either side
    for x, h in ((41, 2.5), (40, 2.0), (39, 1.5), (38, 1.25)):
        for z in (14, 15, 16): p.ground(x, z, h, 'bath_terrazzo', under='bath_terrazzo')
        for z in (13, 17): p.ground(x, z, h + .5, 'bath_belly', under='bath_belly')
    for z, f in ((10, 'north'), (20, 'south')): p.set(44, 3, z, 'bath_eye', f); p.set(47, 1, z, 'bath_fin', f)
    big(p, 'bath_fluke', 56, 1, 13)
    for x, z, n in ((36, 12, 'bath_castle'), (37, 18, 'bath_bucket')): p.set(x, 1, z, n)
    for x in range(35, 42): p.set(x, 1, 9, 'bath_hinoki_slab', half='bottom'); p.set(x, 1, 21, 'bath_hinoki_slab', half='bottom')
    for z in range(9, 22): z not in (14, 15, 16) and p.set(34, 1, z, 'bath_hinoki_slab', half='bottom')

def pipes(p):
    """Swings, the climbing frame, bars and tyres: iron pipe, four colours, every one of them faded."""
    for x in (51, 56, 61): p.box(x, 1, 5, x, 6, 5, 'bath_bar_b', 'y'); p.set(x, 6, 5, 'bath_knot_b', 'y')
    for x in range(52, 61): x != 56 and p.set(x, 6, 5, 'bath_bar_b', 'x')
    for x in (53, 54, 58, 59): p.box(x, 3, 5, x, 5, 5, 'bath_swing', 'y'); p.set(x, 2, 5, 'bath_swing_seat', 'y')
    for x in (52, 53, 55, 57, 59, 60): [p.set(x, 1, z, 'bath_hoopbar') for z in (2, 8)]
    for ix, x in enumerate((58, 60, 62)):
        for iz, z in enumerate((13, 15, 17)):
            for y in range(1, 7): p.set(x, y, z, 'bath_knot_' + 'yrb'[y // 2 - 1] if y % 2 == 0 else 'bath_bar_' + 'yrb'[y // 2], 'y')
    for y, c in ((2, 'y'), (4, 'r'), (6, 'b')):
        for a in (13, 15, 17): [p.set(x, y, a, 'bath_bar_' + c, 'x') for x in (59, 61)]
        for a in (58, 60, 62): [p.set(a, y, z, 'bath_bar_' + c, 'z') for z in (14, 16)]
    for i, x in enumerate((45, 47, 49, 51, 53)): p.set(x, 1, 24, 'bath_tyre_' + 'bryg'[i % 4])
    for x, h in ((49, 0), (51, 2), (53, 3), (55, 3)): p.box(x, 1, 27, x, max(2, h), 27, 'bath_bar_g', 'y')
    p.set(50, 2, 27, 'bath_bar_g', 'x'); p.set(52, 2, 27, 'bath_bar_g', 'x'); p.set(54, 3, 27, 'bath_bar_g', 'x')
    p.set(37, 1, 6, 'bath_rider', 'south'); p.set(40, 1, 7, 'bath_rider', 'west')

def pond(p):
    """A pond the shape it was found, a bridge of planks set crooked across it (evil can't turn corners), stone turtles, irises, and a sign saying keep out."""
    inside = lambda x, z: ((x - 36.8) / (5.0 + .7 * math.sin(z * .9))) ** 2 + ((z - 27.4) / 5.2) ** 2 < 1
    cells = {(x, z) for x in range(31, 43) for z in range(21, 34) if inside(x, z)}
    for x, z in cells: p.set(x, 0, z, 'water')
    for x in range(31, 44):
        for z in range(21, 35):
            if (x, z) in cells or not any((x + a, z + b) in cells for a in (-1, 0, 1) for b in (-1, 0, 1)): continue
            p.set(x, 0, z, 'rock' if H(x, z, 5) > .35 else 'turf'); k = H(x, z, 6)
            if k > .72: p.set(x, 1, z, 'rock_slab', half='bottom')
            elif k > .5: p.set(x, 1, z, 'bath_iris', ('north', 'east')[x % 2])
            elif k > .42: p.set(x, 1, z, 'fern')
    way = [(41, 26), (40, 26), (39, 26), (39, 27), (38, 27), (37, 27), (37, 28), (36, 28), (35, 28), (35, 29), (34, 29), (33, 29), (32, 29)]
    for i, (x, z) in enumerate(way):
        for q in (0, 1): p.set(x, 1, z + q, 'deck_slab', half='bottom')
    for x, z in ((42, 26), (42, 27), (31, 29), (31, 30)): p.set(x, 1, z, None); p.set(x, 0, z, 'flagstone')
    for x, z in ((36, 24), (34, 26), (38, 31)): p.set(x, 0, z, 'rock'); p.set(x, 1, z, 'bath_turtle', ('west', 'south', 'east')[x % 3])
    for x, z in ((35, 24), (38, 24), (33, 27), (36, 31), (39, 30)): (x, z) in cells and (x, 1, z) not in p.at and p.set(x, 1, z, 'bath_lily', ('north', 'east')[x % 2])
    for x, z in ((40, 29), (40, 30), (32, 26), (33, 25)): (x, z) in cells and (x, 1, z) not in p.at and p.set(x, 1, z, 'bath_iris')

def grove(p):
    """The old trees, there before the bath: a camphor with a straw rope round it, its longest limb held up on props and just clear of the ground at the end."""
    for x in range(31, 43):
        for z in range(35, 49):
            if (x - 36.5) ** 2 / 40 + (z - 42) ** 2 / 50 < 1.02: p.set(x, 0, z, 'turf')
    p.box(35, 1, 40, 37, 9, 42, 'bark'); [p.set(x, y, z, None) for x, z in ((35, 40), (37, 40), (35, 42), (37, 42)) for y in range(5, 10)]
    for x, z in ((34, 41), (38, 41), (36, 39), (36, 43)): p.set(x, 1, z, 'bark')
    for f, x, z in (('north', 36, 39), ('west', 34, 41), ('east', 38, 41)): p.set(x, 3, z, 'bath_shime', f)
    for i, x in enumerate(range(38, 45)): p.set(x, 7, 41, 'bark') # (the limb east, out toward the court)
    for x in range(30, 35): p.set(x, 8, 41, 'bark')       # (and west, toward the bath's yard)
    for z in range(34, 40): p.set(36, 8, z, 'bark')        # (and north, out over the pond)
    for x in (41, 44): p.box(x, 1, 41, x, 6, 41, 'bath_stay')
    for k, (x, y, z, r) in enumerate(((36, 13, 41, 5), (32, 12, 40, 3.6), (41, 11, 42, 3.8), (36, 12, 36, 3.6), (36, 12, 46, 3.6), (39, 14, 38, 3.4), (33, 14, 44, 3.4))): p.blob(x, y, z, r, 'leaf_deep' if k % 3 else 'leaf_green', .62, 40 + k, .05)
    for a in range(4, 8): p.set(36, a, 34, 'line_rope', 'y'); p.set(42, a - 1, 41, 'line_vine', 'y')
    p.set(36, 3, 34, 'line_rope', 'y'); p.set(42, 7, 41, 'bark')
    tree(p, 32, 47, 6, 2.6, 'leaf_maple', seed=11); tree(p, 41, 47, 7, 2.8, 'leaf_green', seed=12); tree(p, 41, 36, 6, 2.4, 'leaf_green', 'bark_pale', seed=13)
    p.set(39, 1, 44, 'bath_hokora', 'north'); p.set(38, 1, 44, 'toro'); p.set(33, 1, 38, 'bath_bench', 'east')
    for i in range(34):
        x, z = 31 + int(12 * H(i, 1, 55)), 35 + int(13 * H(i, 2, 55))
        if p.at.get((x, 0, z), ('',))[0] == 'turf' and (x, 1, z) not in p.at and not (37 < x < 41 and 41 < z < 44): p.set(x, 1, z, ('fern', 'shrub', 'fern', 'azalea', 'hydrangea')[i % 5], ('north', 'east', 'south')[i % 3])

def court(p):
    """A gateball court fifteen by fifteen, dead flat, nothing on it; the old men's end, with a tent, a trellis, a shed and the ward's loudspeaker mast."""
    p.box(43, 0, 29, 57, 0, 45, 'bath_earth')
    for x in range(44, 57): p.set(x, 0, 30, 'bath_tape', 'east'); p.set(x, 0, 44, 'bath_tape', 'east')
    for z in range(31, 44): p.set(43, 0, z, 'bath_tape'); p.set(57, 0, z, 'bath_tape')
    for x, z, f in ((43, 30, 'north'), (57, 30, 'east'), (57, 44, 'south'), (43, 44, 'west')): p.set(x, 0, z, 'bath_tapex', f)
    for x, z in ((46, 34), (54, 37), (47, 41)): p.set(x, 1, z, 'bath_wicket')
    p.set(50, 1, 37, 'bath_goalpin')
    # the mast: horns, floodlights, a platform to mend them from, where the wire from the chimney comes down
    p.box(60, 1, 40, 60, 14, 40, 'pole'); p.set(60, 15, 40, 'bath_horns'); p.set(60, 13, 40, 'pole_box')
    for x in (59, 60, 61):
        for z in (39, 40, 41): (x, z) != (60, 40) and p.set(x, 10, z, 'grate')
    for z in (39, 41): p.set(61, 11, z, 'rail_steel_corner', 'west' if z == 39 else 'north')
    p.set(60, 11, 41, 'rail_steel', 'north'); p.set(61, 12, 40, 'bath_flood', 'west'); p.set(61, 11, 40, 'timber_steel'); p.set(59, 11, 40, 'play_zip', 'east')
    for y in range(1, 10): p.set(60, y, 41, None)
    for y in range(1, 11): p.set(59, y, 40, 'bath_rungs', 'y') if y < 10 else None
    # the tent, striped, its canvas tight as a drum
    for x in (58, 62):
        for z in (34, 36): p.box(x, 1, z, x, 2, z, 'timber_steel')
    p.box(58, 3, 34, 62, 3, 36, 'play_awning'); p.set(59, 1, 35, 'table'); p.set(60, 1, 35, 'table'); p.set(61, 1, 35, 'chair', 'west'); p.set(60, 1, 36, 'chair', 'north'); p.set(62, 1, 35, 'bath_mallets', 'west'); p.set(58, 1, 38, 'bath_score', 'west')
    for z in (31, 32, 42, 43): p.set(58, 1, z, 'bench', 'west')
    # the trellis
    for x in (59, 62):
        for z in (27, 30, 33): p.box(x, 1, z, x, 3, z, 'timber')
    for x in (59, 62): [p.set(x, 4, z, 'bath_beam', 'east') for z in range(26, 34)]
    for z in range(26, 34): [p.set(x, 4, z, 'tie' if z % 2 else 'leaf_green' if H(x, z, 8) > .4 else 'tie') for x in (60, 61)]
    for x in (60, 61):
        for z in range(26, 34): H(x, z, 9) > .3 and p.set(x, 3, z, 'bath_wisteria', ('north', 'east', 'south', 'west')[(x + z) % 4])
    p.set(61, 1, 29, 'bath_bench', 'west'); p.set(61, 1, 28, 'bath_bench', 'west'); p.set(61, 1, 31, 'bath_shogi', 'west'); p.set(61, 1, 32, 'bath_bench', 'west')
    # the shed: mallets, lines and the roller. It's locked: the old men have the key
    p.walls(58, 1, 45, 62, 3, 48, 'metal_grey'); p.box(59, 1, 46, 61, 3, 47, 'metal_grey'); p.box(59, 1, 45, 61, 2, 45, 'shutter_green'); p.box(57, 4, 44, 62, 4, 48, 'metal_grey_slab', half='bottom'); p.set(58, 2, 44, 'posters')

def lavatory(p):
    """Cream tile, a flat lid for a roof; men to the north, women to the south."""
    p.box(57, 0, 19, 62, 0, 25, 'floor_shop'); p.walls(57, 1, 19, 62, 3, 25, 'tile_cream'); p.box(58, 1, 22, 61, 3, 22, 'tile_cream'); p.box(56, 4, 19, 62, 4, 25, 'concrete')
    for z in (21, 23): p.box(57, 1, z, 57, 2, z, None)
    p.set(56, 2, 20, 'bath_wc_m', 'west'); p.set(56, 2, 24, 'bath_wc_w', 'west'); p.box(57, 3, 19, 57, 3, 25, 'tile_brown')
    p.set(59, 1, 20, 'bath_urinal', 'south'); p.set(60, 1, 20, 'bath_urinal', 'south'); p.set(61, 1, 21, 'toilet', 'west'); p.set(58, 1, 20, 'basin', 'south')
    p.set(61, 1, 23, 'toilet', 'west'); p.set(59, 1, 24, 'toilet', 'north'); p.set(60, 1, 24, 'hoarding_top', 'east'); p.set(58, 1, 24, 'basin', 'north')
    for z in (20, 24): p.set(60, 3, z if z == 24 else 21, 'downlight')
    p.set(58, 5, 24, 'vent'); p.set(61, 5, 20, 'aircon', 'east')

def cart(p):
    """Wheels itself in at dusk, just inside the park's corner: steam, a red curtain, room for three."""
    x, z = 33, 1; big(p, 'bath_cart', x, 1, z); p.set(x + 1, 2, z, 'bath_cartcloth'); p.set(x - 1, 2, z + 1, 'lantern'); p.set(x + 3, 2, z + 1, 'lantern')
    for i in range(3): p.set(x + i, 1, z - 1, 'bath_bench', 'south')
    p.set(x + 4, 1, z + 2, 'crate_stack'); p.set(x - 1, 1, z + 2, 'drum'); p.set(x + 4, 1, z + 1, 'crate_y'); p.set(x + 1, 3, z + 3, None)

def edges(p):
    """The park's bounds, its gate, what's stood about in it."""
    for x in list(range(38, 44)) + list(range(50, 63)): p.set(x, 1, 0, 'hedge')
    p.box(63, 1, 0, 63, 2, 49, 'garden_wall'); p.box(63, 3, 0, 63, 3, 49, 'coping'); p.box(31, 1, 49, 62, 2, 49, 'garden_wall'); p.box(31, 3, 49, 62, 3, 49, 'coping', 'east')
    for z in list(range(5, 22)) + list(range(33, 44)): p.set(31, 1, z, 'hedge', 'east') if (31, 1, z) not in p.at else None
    p.set(44, 1, 0, 'ishigaki'); p.set(44, 2, 0, 'ishigaki_slab', half='bottom'); p.set(49, 1, 0, 'ishigaki'); p.set(49, 2, 0, 'ishigaki_slab', half='bottom'); p.set(41, 1, 0, None); p.set(40, 1, 0, None); p.set(42, 1, 0, None); p.set(41, 1, 0, 'bath_parkstone')
    for x in (46, 47): p.set(x, 1, 1, 'bath_hoopbar')
    p.set(39, 1, 1, 'bath_board'); p.set(38, 1, 0, None); p.set(39, 1, 0, None); p.box(44, 0, 0, 49, 0, 3, 'paving_brick')
    p.set(46, 1, 20, 'bath_post_foot'); p.box(46, 2, 20, 46, 3, 20, 'bath_post'); p.set(46, 4, 20, 'bath_timepiece')
    p.set(44, 1, 21, 'bath_fount', 'north')
    for x, z in ((50, 9), (33, 21), (43, 34), (55, 22), (44, 46)): p.set(x, 1, z, 'bath_post_foot'); p.box(x, 2, z, x, 3, z, 'bath_post'); p.set(x, 4, z, 'bath_lamp_post')
    for x, z, f in ((41, 9 - 5, 'south'), (42, 4, 'south'), (48, 22, 'south'), (49, 22, 'south'), (33, 7, 'east'), (33, 8, 'east')): p.set(x, 1, z, 'bench', f)
    tree(p, 47, 47, 6, 2.6, 'leaf_green', seed=21); tree(p, 53, 47, 7, 2.8, 'leaf_deep', seed=22); tree(p, 49, 4, 9, 2.6, 'leaf_green', 'bark_pale', seed=23)
    p.set(29, 1, 33, 'plant_1'); p.set(30, 1, 20, 'bin', 'west')

def bath_park():
    p = Plan('bath_park'); p.real = True
    ground(p); shell(p); way_in(p); changing(p); hall(p); loft(p); back(p); alley(p); forecourt(p); pond(p); whale(p); pipes(p); court(p); lavatory(p); cart(p); edges(p); grove(p)
    for c in [c for c, b in p.at.items() if (c[2] > 49 or c[0] < 0 or c[0] > 63) and b[0].startswith('leaf_')]: del p.at[c] # (nothing over the bounds)
    return p

if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; only = sys.argv[2].split(',') if len(sys.argv) > 2 else None; p = bath_park(); st = (16, 1, -3)
    p.check((1, 2, 3, 7), [(8, 3, 14), (24, 3, 14), (12, 4, 25), (22, 4, 25), (16, 9, 12), (12, 2, 39), (16, 7, 36)], [(st, b) for b in ((10, 2, 11), (22, 2, 11), (8, 2, 28), (24, 2, 28), (16, 3, 10), (12, 8, 12), (16, 12, 22), (14, 1, 41), (17, 6, 41), (16, 6, 36), (46, 2, 15), (59, 1, 21), (59, 1, 23), (50, 1, 37), (2, 1, 30))]); p.save(); p.people(st)
    xs, ys, zs = zip(*p.at); print(min(xs), max(xs), min(ys), max(ys), min(zs), max(zs))
    v = [('a1_street', (30, 6, -24), (24, 6, 6), 60, False), ('a2_above', (70, 44, -26), (30, 4, 22), 46, False), ('a3_men', (13.5, 3.7, 10.6), (8, 3, 19), 78, False), ('a4_hall', (24.5, 4.4, 21.6), (14, 4.6, 33), 82, False)]
    v = [j for j in v if not only or j[0].split('_')[0] in only]
    with cf.ThreadPoolExecutor(4) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (900, 600), j[4]), v))
