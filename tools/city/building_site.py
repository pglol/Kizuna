"""Nakamura Construction's site on Asahina Street: ten storeys going up, and the Kaze Runners' own ground once the whistle's gone.
Along the front a white hoarding with a gate in it, the huts stacked two high, a pump truck with its arm folded out over the yard. Behind them the tower: a
concrete core and five floors poured (one being boarded out, one full of baths for the flats, one a forest of pipe supports, one with its bars half laid, and the
last, open to the sky, the runners' ring), then bare steel to forty up, and over it all the crane. At the back a pit that fills faster than the pump can empty it."""
import kit
from kit import H
from plan import Plan, STEP, SIDES
X0, X1, Z0, Z1 = 24, 48, 14, 34     # the tower
POUR, STEEL = (0, 4, 8, 12, 16, 20), (24, 28, 32, 36, 40)
MX, MZ, JIB = 17, 27, 52            # the crane's mast, and its jib's height

def stand(p, of, x, y, z, turn=0):
    """Something big (kits/building_site.py cuts it up), its first corner here, turned so many quarters."""
    for n, b in kit.BLOCKS.items():
        for i, j, k in b['at'] if b.get('of') == of else [c for o, c in b.get('parts', ()) if o == of]:
            for _ in range(turn): i, k = -k, i
            p.set(x + i, y + j, z + k, n, SIDES[turn])
BACK = dict(north='south', south='north', east='west', west='east')
def guard(p, y, out, *cells, n='building_guard'):
    """A rail along the outer edge of these blocks (x, z), `out`: the way you'd fall."""
    for x, z in cells: (x, y, z) in p.at or p.set(x, y, z, n, BACK[out])
def many(p, y, f, *what):
    for x, z, n in what: p.set(x, y, z, n, f)
def beam(p, x0, y, z0, x1, z1):
    """Steel from here to there: stiffened every third block, bolted in the middle."""
    f = 'north' if z0 == z1 else 'east'; a = [(x, z) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)]
    for i, (x, z) in enumerate(a): p.set(x, y, z, 'building_beam_joint' if len(a) > 6 and i == len(a) // 2 else 'building_beam_rib' if i % 3 == 1 else 'building_beam', f)
def column(p, x, z, y0, y1, end=True):
    for y in range(y0, y1 + 1): p.set(x, y, z, 'building_column_end' if end and y == y1 else 'building_column_joint' if (y - y0) % 8 == 5 else 'building_column', 'east' if x in (X0, X1) else 'north')
def lamps(p, y, spots, f='north'):
    for x, z in spots: p.set(x, y, z, 'building_lamps', f)
def flight(p, x0, x1, y, z):
    """The core's stairs, a storey of them: two up going back, a landing, two up coming forward beside them; concrete under and a wall between."""
    m = (x0 + x1) // 2
    for x in range(x0, m): p.set(x, y, z, 'building_cast_stairs', 'south', 'bottom'); p.set(x, y, z + 1, 'building_cast'); p.set(x, y + 1, z + 1, 'building_cast_stairs', 'south', 'bottom')
    p.box(x0, y + 1, z + 2, x1, y + 1, z + 3, 'building_cast')
    for x in range(m + 1, x1 + 1): p.set(x, y + 2, z + 1, 'building_cast_stairs', 'north', 'bottom'); p.set(x, y + 3, z, 'building_cast_stairs', 'north', 'bottom'); p.set(x, y + 1, z + 1, 'building_cast_slab', half='top'); p.set(x, y + 2, z, 'building_cast_slab', half='top')
    p.box(m, y, z, m, y + 3, z + 1, 'building_cast')

def ground(p):
    for x in range(56):
        for z in range(50): p.set(x, 0, z, 'building_plate' if x < 21 and z < 20 or 7 <= z <= 13 or x > 48 and z > 13 or 46 <= x and z > 43 else 'gravel' if H(x // 2, z // 2, 4) + .5 * H(x, z, 6) > 1.12 else 'building_mud')
    p.box(0, 0, -5, 55, 0, -1, 'paving'); p.box(5, 0, -6, 14, 0, -1, 'asphalt')
    for x in range(56): p.set(x, 0, -6, 'kerb' if not 5 <= x <= 14 else 'asphalt')
    for x in range(5, 15): p.set(x, 0, 0, 'building_plate')
    for x in (2, 27, 50): p.box(x, 1, -5, x, 4, -5, 'pole'); p.set(x, 5, -5, 'street_lamp')
    for x, n in ((4, 'cone'), (15, 'cone'), (16, 'building_frog'), (17, 'building_frogbar'), (18, 'building_frog')): p.set(x, 1, -2 if n == 'cone' else -5, n)
def hoarding(p):
    """White sheet three high, a green band along the top; what has to be told to the street is told on it."""
    side = [(x, 0, 'north') for x in range(56) if not 5 <= x <= 14] + [(x, 49, 'south') for x in range(56) if not 49 <= x <= 51] + [(0, z, 'west') for z in range(1, 49)] + [(55, z, 'east') for z in range(1, 49)]
    for x, z, f in side:
        for y in (1, 2, 3): p.set(x, y, z, 'building_hoard_top' if y == 3 else 'building_hoard', f)
    for x in (20, 21, 22): # (three clear sheets, as there have to be, for whoever likes to watch)
        for y in (1, 2): p.set(x, y, 0, 'shop_glass_foot' if y == 1 else 'shop_glass')
    for x, y, n in ((18, 2, 'building_sign_sorry'), (25, 2, 'building_sign_plan'), (28, 2, 'building_sign_days'), (33, 2, 'building_sign_name'), (41, 2, 'building_sign_first'), (3, 2, 'building_sign_no')): p.set(x, y, -1, n)
    p.set(47, 2, -1, 'building_sign_name'); p.set(52, 2, 50, 'building_sign_no', 'south'); p.set(1, 2, 10, 'building_sign_first', 'east')
    # the gate: two posts and a beam with the name on it, folding gates run back to each side
    for x in (5, 14): p.box(x, 1, 0, x, 6, 0, 'building_column'); p.set(x, 7, 0, 'building_beacon')
    beam(p, 6, 6, 0, 13, 0); p.set(8, 5, 0, 'building_sign_name'); p.set(11, 5, 0, 'building_sign_first')
    for x in (6, 7, 12, 13): p.set(x, 1, 0, 'building_gate', 'east')
    # the guard's box, and the frogs that keep you off the pump truck
    p.walls(15, 1, 1, 17, 2, 3, 'building_prefab'); p.box(15, 3, 1, 17, 3, 3, 'metal_grey_slab', half='bottom'); p.set(16, 1, 2, 'building_chair', 'west'); p.set(15, 2, 2, 'shop_glass_top', 'west'); p.box(16, 1, 3, 16, 2, 3, None); p.set(16, 2, 2, 'building_lamps')
    p.set(14, 1, 2, 'building_beacon'); p.set(18, 1, 2, 'building_fire', 'east')

def tower(p):
    # five floors of concrete on columns; the core goes up with them: a lift shaft, a lobby, the stairs
    C = 'building_cast'
    for F in POUR[1:]:
        p.box(X0, F, Z0, X1, F, Z1, 'building_floor')
        for x in range(X0, X1 + 1): # (beams, half a block down)
            for z in (Z0, 24, Z1): x <= 42 and p.set(x, F - 1, z, C + '_slab', half='top')
        for z in range(Z0, Z1 + 1): [p.set(x, F - 1, z, C + '_slab', half='top') for x in (X0, 33, 42)]
        for x in range(43, 49): p.set(x, F - 1, Z0, C + '_slab', half='top')
    for y0 in POUR[:-1]:
        for x, z in ((24, 14), (33, 14), (42, 14), (48, 14), (24, 24), (33, 24), (24, 34), (33, 34)): p.box(x, y0 + 1, z, x, y0 + 3, z, C)
    p.box(X0, 0, Z0, X1, 0, Z1, 'building_floor')
    for F in POUR:
        t = F + 4 if F < 20 else F + 3
        p.walls(42, F + 1, 22, 48, t, 34, C); p.box(43, F + 1, 26, 47, t, 26, C); p.box(46, F + 1, 23, 47, t, 25, C)
        p.box(43, t, 23, 45, t, 25, None); p.box(43, F + 1, 27, 47, F + 3, 29, None); p.box(43, F + 1, 30, 47, F + 4, 33, None)
        if F < 20: p.box(43, F + 4, 27, 47, F + 4, 29, 'building_floor')
        flight(p, 43, 47, F + 1, 30); p.box(42, F + 1, 27, 42, F + 2, 28, None)        # (in from the floor to the lobby)
        p.box(42, F + 1, 23, 42, F + 2, 25, None)                                     # (where the lift doors will be)
        if F < 20: p.set(45, F + 3, 28, 'building_lamps'); p.set(45, F + 5, 33, 'walllamp')
        if F: p.box(44, F + 3, 34, 46, F + 4, 34, None); guard(p, F + 3, 'south', (44, 34), (45, 34), (46, 34)) # (a window to be, on the landing)
    p.box(43, 0, 23, 45, 0, 25, 'concrete_dark')
    # the steel over it
    for x, z, y1 in ((24, 14, 38), (24, 24, 43), (24, 34, 43), (33, 14, 36), (33, 34, 42), (42, 14, 36), (48, 14, 34)): column(p, x, z, 21, y1)
    for x, z, y1 in ((42, 22, 42), (48, 22, 42), (42, 34, 43), (48, 34, 42)): column(p, x, z, 24, y1)
    column(p, 33, 24, 33, 43)
    def L(y, *bs): [beam(p, a, y, b, c, d) for a, b, c, d in bs]
    L(24, (25, 14, 32, 14), (34, 14, 41, 14), (43, 14, 47, 14), (25, 34, 32, 34), (34, 34, 41, 34), (43, 34, 47, 34), (24, 15, 24, 23), (24, 25, 24, 33), (42, 15, 42, 21), (42, 23, 42, 33), (48, 15, 48, 21), (48, 23, 48, 33), (43, 22, 47, 22))
    L(28, (25, 14, 32, 14), (34, 14, 41, 14), (43, 14, 47, 14), (25, 34, 32, 34), (34, 34, 41, 34), (43, 34, 47, 34), (24, 15, 24, 23), (24, 25, 24, 33), (42, 15, 42, 21), (42, 23, 42, 33), (48, 15, 48, 21), (48, 23, 48, 33), (43, 22, 47, 22), (25, 24, 41, 24), (33, 15, 33, 23), (33, 25, 33, 33))
    L(32, (25, 14, 32, 14), (34, 14, 41, 14), (25, 34, 32, 34), (24, 15, 24, 23), (24, 25, 24, 33), (42, 23, 42, 33), (48, 23, 48, 33), (43, 22, 47, 22), (43, 34, 47, 34), (25, 24, 32, 24), (33, 15, 33, 23), (33, 25, 33, 33), (34, 24, 37, 24)); p.set(33, 32, 24, 'building_beam_joint')
    L(36, (42, 15, 42, 21), (25, 14, 32, 14), (25, 34, 32, 34), (24, 15, 24, 23), (24, 25, 24, 33), (33, 25, 33, 33), (25, 24, 32, 24), (42, 23, 42, 33), (48, 23, 48, 33), (43, 22, 47, 22), (43, 34, 47, 34))
    L(40, (25, 24, 32, 24), (25, 34, 32, 34), (24, 25, 24, 33), (33, 25, 33, 33), (42, 23, 42, 33), (48, 23, 48, 33), (43, 22, 47, 22), (43, 34, 47, 34))
    # floor deck where it's been laid, nets where it hasn't, and a steel stair as far as the deck goes
    D = 'building_deck'
    for y, x0, z0, x1, z1 in ((24, 43, 15, 47, 21), (24, 43, 23, 47, 29), (28, 43, 20, 47, 21), (28, 43, 23, 47, 33), (28, 25, 25, 32, 33), (32, 43, 23, 47, 33), (40, 43, 23, 47, 33)): p.box(x0, y, z0, x1, y, z1, D)
    p.box(25, 28, 15, 32, 28, 23, 'building_net'); p.box(25, 40, 25, 32, 40, 33, 'building_net')
    for i in range(4): p.set(47, 25 + i, 16 + i, 'grate_step', 'south'); p.set(43, 29 + i, 31 - i, 'grate_step', 'north')
    p.box(43, 32, 29, 43, 32, 31, None)
    p.box(34, 36, 14, 41, 36, 14, 'line_chain', 'x')                                  # (slung where the crane hasn't brought the beam yet)
    p.box(38, 32, 24, 41, 32, 24, 'play_loose')                                       # (and boards on past the end of one it has)
    p.box(25, 34, 34, 32, 34, 34, 'building_tora', 'x')
    for x, z in ((26, 25), (30, 25), (26, 33), (30, 33)): p.set(x, 27, z, 'building_lamps')
    p.set(26, 29, 32, 'building_gas'); p.set(27, 29, 32, 'tool_chest'); p.set(31, 29, 32, 'building_beams'); p.set(32, 29, 32, 'building_beams'); p.set(30, 29, 26, 'compressor', 'east')
    p.set(45, 33, 32, 'building_toilet'); p.set(45, 34, 32, 'building_toilet_top')     # (it goes up with them, a floor at a time)
    p.set(46, 25, 24, 'building_bars'); p.set(47, 25, 24, 'building_bars'); p.set(46, 29, 32, 'building_bars'); p.set(47, 29, 32, 'building_bars'); p.set(47, 33, 25, 'building_flood', 'west')
    for y, z0 in ((25, 23), (29, 23), (33, 23)): guard(p, y, 'east', *[(47, z) for z in range(z0, 34)])
    for x in (26, 27, 28): p.box(x, 41, 24, x, 43, 24, 'building_ply')                 # (three sheets of ply stood up at the very top, and what's on them)
    p.set(27, 42, 23, 'building_chalk_tag'); p.set(32, 41, 24, 'building_flood')

def crane(p):
    x, z = MX, MZ
    p.box(x - 3, 1, z - 3, x + 3, 1, z + 3, 'concrete')
    for y in range(2, 50):
        for (dx, dz), f in zip(((-1, -1), (1, -1), (1, 1), (-1, 1)), SIDES): p.set(x + dx, y, z + dz, 'building_mast_post', f)
        for (dx, dz), f in zip(((-1, 0), (0, -1), (1, 0), (0, 1)), SIDES): p.set(x + dx, y, z + dz, 'building_mast_h' if y % 2 else 'building_mast_x', f)
        p.set(x, y, z, 'building_ladder', 'y')
    p.box(x, 2, z - 1, x, 3, z - 1, None)                                             # (the way in to the ladder, at its foot)
    # on top: a floor round the ladder's head, the driver's cab beside the jib, the jib's own row of blocks right over it all
    p.box(x - 2, 50, z - 2, x + 2, 50, z + 2, 'building_checker'); p.set(x, 50, z, 'building_ladder', 'y')
    for a, b in ((-1, -1), (1, -1), (-1, 1), (1, 1)): p.set(x + a, 51, z + b, 'building_ochre')
    for a in range(4, 54): p.set(a, JIB, z, 'building_ochre' if a == x else 'building_jib', 'west' if a % 2 else 'east')
    for y in range(JIB + 1, 58): p.set(x, y, z, 'building_lattice')
    p.set(x, 58, z, 'building_beacon')
    guard(p, 51, 'south', *[(a, z + 2) for a in range(x - 2, x + 3)], n='rail_steel'); guard(p, 51, 'west', *[(x - 2, b) for b in range(z - 2, z + 2)], n='rail_steel'); guard(p, 51, 'north', *[(a, z - 2) for a in range(x - 1, x + 2)], n='rail_steel')
    p.box(x + 3, 50, z - 3, x + 5, 50, z - 1, 'building_checker'); p.set(x + 2, 50, z - 3, 'building_checker')
    p.box(x + 3, 51, z - 1, x + 5, 52, z - 1, 'building_ochre'); p.box(x + 2, 53, z - 4, x + 5, 53, z - 1, 'building_ochre')
    for y in (51, 52):
        for a in (x + 2, x + 3, x + 4): p.set(a, y, z - 4, 'shop_glass' if y == 52 else 'shop_glass_foot')
        for b in (z - 3, z - 2): p.set(x + 5, y, b, 'shop_glass' if y == 52 else 'shop_glass_foot', 'east')
        p.set(x + 5, y, z - 4, 'building_ochre')
    p.set(x + 4, 51, z - 3, 'building_seat', 'east')
    for n, b in kit.BLOCKS.items():
        if n.startswith('building_tie_'):
            for i, j in b['at']: p.set(x + 1 + i, JIB + 1 + j, z, n, 'west'); p.set(x - 1 - i, JIB + 1 + j, z, n, 'east')
    for a in (4, 5, 6): p.box(a, 50, z - 1, a, 51, z + 1, 'concrete')
    p.set(37, 51, z, 'building_trolley'); p.box(37, 44, z, 37, 50, z, 'line_cable', 'y'); p.set(37, 43, z, 'building_hook')
    for y in (20, 36): p.box(x + 2, y, z + 1, X0 - 1, y, z + 1, 'building_beam')               # (what ties the mast to the tower: and a way across)
    p.box(x + 2, 37, z + 1, x + 2, 50, z + 1, 'building_ladder', 'y')                 # (and up its side from there)

def trucks(p):
    """The pump truck in the lane, nose to the yard; its arm up over the yard, back over itself and along the tower's front, the hose hanging off the end.
    A mixer backed up to it."""
    stand(p, 'pumper', 22, 1, 11, 3); stand(p, 'mixer', 41, 1, 9, 1); z = 10
    p.set(24, 3, z, 'building_knuckle'); p.set(24, 4, z, 'building_knuckle'); p.set(24, 5, z, 'building_knuckle')
    for i in range(12): p.set(23 - i, 5 + i, z, 'building_boom', 'west'); i and p.set(23 - i, 4 + i, z, 'building_boom_pipe', 'west')
    p.box(11, 16, z, 11, 19, z, 'building_knuckle')
    for i in range(5): p.set(12 + i, 20 + i, z, 'building_boom', 'east'); p.set(12 + i, 19 + i, z, 'building_boom_pipe', 'east')
    for x in range(17, 35): p.set(x, 25, z, 'building_boom_flat', 'east')
    p.set(17, 24, z, 'building_knuckle'); p.set(35, 25, z, 'building_knuckle'); p.box(35, 18, z, 35, 24, z, 'building_hose', 'y')

def scaffold(p):
    """Steel tube up the west side, two wide, a stair in it from floor to floor; bamboo at the back, over the pit; sheets with the firm's name down the front."""
    for z in (14, 18, 22, 26, 30, 34):
        p.box(21, 1, z, 21, 22, z, 'bar_steel', 'y')
        for F in POUR[:-1]:                                                              # a cross in every bay, from pole to pole
            if z < 34 and (F or z > 18) and (F, z) != (12, 18): p.set(21, F + 3, z + 2, 'building_brace_mid'); [p.set(21, F + 3 + a, z + 2 + b, 'building_brace_' + ('u' if a > 0 else 'd') + ('f' if b > 0 else 'b')) for a in (1, -1) for b in (1, -1)]
    for k, F in enumerate(POUR):
        for z in range(15 if F else 23, 34): (21, F + 1, z) in p.at or F == 12 and 18 < z < 22 or p.set(21, F + 1, z, 'bar_steel', 'z')
        if not F: continue
        for z in range(15, 34): (21, F, z) in p.at or p.set(21, F, z, 'bar_steel', 'z')      # the rail the boards lie along
        p.box(22, F, 14, 23, F, 34, 'building_plank', 'east'); a, w = (18, 1) if k % 2 else (25, -1)    # (up it goes: south, then north)
        for i in range(4): p.set(23, F - 3 + i, a + w * i, 'grate_step', 'south' if w > 0 else 'north'); i < 3 and p.set(23, F, a + w * i, None)
    for y in range(9, 21):
        for z in range(27, 35): (21, y, z) in p.at or p.set(21, y, z, 'building_mesh', 'west')
    for x in (41, 44, 48): p.box(x, 1, 12, x, 22, 12, 'bar_steel', 'y')
    for F in POUR[1:]: p.box(41, F, 13, 48, F, 13, 'building_plank'); guard(p, F + 1, 'east', (48, 13))
    for F in (8, 16): p.box(46, F, 13, 47, F, 13, None)                                # (room to get up through; and by a ladder where there's none)
    for F in (4, 12): p.box(42, F + 1, 13, 42, F + 5, 13, 'building_ladder', 'y')
    for y in range(8, 22):
        for x in range(41, 49): (x, y, 12) in p.at or p.set(x, y, 12, 'building_mesh')
    for i in range(4): p.set(45, 18 - 3 * i, 12, f'building_banner_{i}')
    # a painter's cradle, down on its two wires from the fifth floor
    for x in (35, 38): p.box(x, 9, 13, x, 20, 13, 'line_cable', 'y'); p.set(x, 21, 13, 'building_beam', 'east'); p.set(x, 21, 14, 'building_beam', 'east'); p.set(x, 21, 15, 'building_cement')
    p.box(35, 8, 13, 38, 8, 13, 'building_plank'); [p.set(x, 9, 13, 'building_guard') for x in (36, 37)]
    # bamboo
    for x in (24, 27, 30): p.box(x, 1, 36, x, 19, 36, 'bar_bamboo', 'y')
    for F in (4, 8, 12, 16):
        p.box(24, F, 35, 30, F, 36, 'building_bamboo_deck')
        for x in (25, 26, 28, 29): p.set(x, F + 2, 36, 'bar_bamboo', 'x')
    for x, y, z in ((26, 4, 35), (28, 8, 36), (25, 8, 35), (29, 12, 35), (26, 12, 36), (28, 16, 35)): p.set(x, y, z, 'play_loose')
    for x, y in ((25, 4), (29, 8), (25, 12)): p.box(x, y + 1, 36, x, y + 5, 36, 'building_ladder', 'y')
    p.box(19, 10, 36, 23, 10, 36, 'building_plank'); p.set(24, 10, 36, 'building_bamboo_deck')                       # (a board run out over the water: nobody will say who by)

def hoist(p):
    """Up the east side: one mast, a cage of mesh that's stopped at the second floor."""
    p.box(49, 0, 18, 51, 0, 20, 'concrete_dark'); p.box(50, 1, 21, 50, 34, 21, 'building_lattice')
    for y in (12, 20, 28): p.set(49, y, 21, 'building_beam')
    p.box(49, 8, 18, 51, 8, 20, 'grate'); p.box(49, 11, 18, 51, 11, 20, 'grate')
    for y in (9, 10):
        for (x, z), f in zip(((49, 20), (49, 18), (51, 18), (51, 20)), SIDES): p.set(x, y, z, 'building_cage_post', f)
        p.set(50, y, 18, 'building_cage', 'south'); p.set(51, y, 19, 'building_cage', 'west')
    p.set(50, 9, 20, 'building_controls'); p.set(50, 10, 20, 'building_cage'); p.set(50, 10, 19, 'building_lamps', 'east'); p.box(50, 12, 20, 50, 13, 20, 'building_ram')
    for F in (4, 12, 16, 20): guard(p, F + 1, 'east', (48, 18), (48, 19), (48, 20), n='building_hoist_gate')
    for x in (49, 50, 51): p.set(x, 1, 17, 'building_hoist_gate' if x == 50 else 'building_cage')
    for z in (18, 19, 20): p.set(52, 1, z, 'building_cage', 'east')
    p.set(53, 1, 17, 'building_elec')

def huts(p):
    """Two storeys of site hut behind the hoarding: below, somewhere to eat and somewhere to change; above, the office and the boss's end of it."""
    W, M = 'building_prefab', 'metal_grey'; a, b, c, d = 32, 53, 1, 6
    p.walls(a, 1, c, b, 7, d, W); p.box(a, 0, c, b, 0, d, 'building_lino'); p.box(a, 4, c, b, 4, d, M); p.box(a + 1, 4, c + 1, b - 1, 4, d - 1, 'building_lino'); p.box(a, 8, c, b, 8, d, M)
    for x in (a, 43, b): p.box(x, 1, c, x, 7, c, M); p.box(x, 1, d, x, 7, d, M)
    p.box(43, 1, 2, 43, 3, 5, W); p.box(47, 5, 2, 47, 7, 5, W); p.box(47, 5, 4, 47, 6, 4, None)
    for x in (36, 40, 49): p.win(x, 2, x + 1, 3, d, 'south'); p.win(x, 6, x + 1, 7, d, 'south'); p.win(x, 6, x + 1, 7, c)
    for x, y in ((34, 1), (45, 1), (34, 5)): p.door(x, y, d, 'steeldoor', 'south')
    for x in (35, 39, 46, 50): p.set(x, 3, 3, 'strip_light')
    for x in (35, 39, 44, 50): p.set(x, 7, 3, 'strip_light')
    # to eat in: two folding tables, a kitchen corner, a raised end of tatami for lying down on after
    many(p, 1, 'south', (33, 2, 'fridge_home'), (34, 2, 'sink'), (35, 2, 'kitchen'), (37, 2, 'building_chair'), (38, 2, 'building_chair'), (40, 2, 'building_chair'))
    many(p, 1, 'north', (37, 3, 'building_table'), (40, 3, 'building_table'), (37, 4, 'building_chair'), (39, 4, 'building_chair'), (40, 4, 'building_chair'))
    many(p, 1, 'east', (33, 3, 'building_jug'), (33, 4, 'building_boots')); p.box(42, 0, 2, 42, 0, 5, 'tatami'); p.set(42, 1, 3, 'cushion', 'west'); p.set(42, 1, 5, 'cushion', 'west'); p.set(38, 2, 5, 'posters'); p.set(42, 2, 4, 'building_sign_days', 'west')
    # to change in
    many(p, 1, 'south', *[(x, 2, 'building_locker') for x in range(47, 52)], (52, 2, 'building_helmets'), (44, 2, 'basin')); many(p, 1, 'north', (47, 4, 'bench'), (48, 4, 'bench'), (50, 4, 'bench'))
    many(p, 2, 'west', (52, 4, 'building_harness'), (52, 5, 'building_harness')); many(p, 2, 'north', (47, 5, 'building_harness'), (48, 5, 'building_harness')); p.set(44, 1, 4, 'building_boots', 'east')
    # the office: desks along the window, the programme on the end wall, drawings on the table under it
    for x in (37, 38, 40, 41, 42): p.set(x, 5, 2, 'desk', 'south'); p.set(x, 5, 3, 'building_chair')
    p.set(39, 5, 2, 'parts', 'south'); p.set(36, 5, 2, 'bookcase', 'south'); p.set(38, 6, 5, 'posters'); p.set(39, 5, 5, 'fridge_home'); p.set(40, 5, 5, 'building_jug')
    many(p, 5, 'south', (33, 2, 'building_printer'), (34, 2, 'bookcase'), (35, 2, 'bookcase')); p.set(33, 5, 4, 'building_helmets', 'east'); p.set(45, 5, 3, 'building_table', 'east'); p.set(45, 6, 3, 'building_drawings', 'east'); p.set(46, 6, 3, 'building_sign_plan_wall', 'west'); p.set(44, 5, 5, 'plant_1')
    # the boss's end of it
    for z in (2, 3, 4): p.set(52, 5, z, 'sofa', 'west')
    p.set(51, 5, 3, 'table', 'east'); p.set(48, 5, 2, 'bookcase', 'east'); p.set(48, 5, 5, 'plant_2'); p.set(50, 5, 5, 'desk'); p.set(50, 5, 4, 'building_chair', 'south'); p.set(49, 5, 2, 'tv', 'south')
    # outside: a steel stair, a gallery, and machines under it with their backs to the wall
    for i in range(4): p.set(28 + i, 1 + i, 7, 'grate_step', 'east')
    p.box(32, 4, 7, 53, 4, 7, 'grate'); [p.set(x, 5, 7, 'rail_steel') for x in range(32, 53)]; p.set(53, 5, 7, 'rail_steel_corner')
    for x in (32, 38, 43, 48, 53): p.box(x, 1, 7, x, 3, 7, 'bar_steel', 'y')
    p.set(46, 1, 7, 'vend', 'south'); p.set(47, 1, 7, 'vend_blue', 'south'); p.set(42, 1, 7, 'bin', 'south')
    for x in (35, 44): p.set(x, 3, 7, 'walllamp', 'south'); p.set(x, 7, 7, 'walllamp', 'south')
    for x in (36, 45, 51): p.set(x, 9, 3, 'unit', 'south')
    p.set(48, 9, 2, 'tank'); p.set(49, 9, 2, 'aerial'); p.set(41, 9, 2, 'vent', 'south')
    # four toilets in a row, somewhere to wash, a skip for what's left of lunch
    for x in (24, 25, 26, 27): p.set(x, 1, 3, 'building_toilet', 'south'); p.set(x, 2, 3, 'building_toilet_top', 'south')
    p.set(28, 1, 3, 'building_prefab'); p.set(28, 1, 4, 'basin', 'south'); p.set(29, 1, 1, 'building_tubes'); p.set(30, 1, 1, 'building_tubes'); p.set(30, 1, 3, 'drum'); p.set(20, 1, 3, 'skip'); p.set(21, 1, 3, 'skip')

def pit(p):
    """Dug for the car stacker, filled by the river: sheet piles round it, struts across, a pump on a raft that isn't winning. The next lot's ground is three higher, held up by the piles."""
    S, M = 'building_sheetpile', 'building_mud'
    p.box(3, -3, 35, 20, -2, 46, 'concrete_dark'); p.box(3, -1, 35, 20, 0, 46, 'soil'); p.box(4, -1, 36, 19, 0, 45, 'water')
    for x, z in [(x, z) for x in range(1, 23) for z in range(33, 49) if x <= 2 or z >= 47]:
        p.box(x, 0, z, x, 2, z, 'soil'); p.set(x, 3, z, M); H(x, z, 2) > .72 and p.set(x, 4, z, 'fern' if H(x, z) > .3 else 'reeds')
    for i in range(6): [p.ground(x, 32 - i, 3.5 - .5 * i, M if i % 2 else 'soil') for x in (1, 2)]; [p.ground(23 + i, z, 3.5 - .5 * i, M if i % 2 else 'soil') for z in (47, 48)]
    for x in range(3, 21): p.set(x, 1, 35, S, 'south'); p.box(x, 1, 46, x, 3 if x < 20 else 1, 46, S)
    for z in range(36, 46): p.box(3, 1, z, 3, 3, z, S, 'east'); p.set(20, 1, z, S, 'west')
    p.box(3, 1, 35, 3, 3, 35, S, 'east')
    beam(p, 4, 1, 36, 19, 36); beam(p, 4, 1, 45, 19, 45); [beam(p, x, 1, 37, x, 44) for x in (4, 10, 15, 19)]; beam(p, 5, 1, 41, 9, 41); beam(p, 11, 1, 41, 14, 41)
    p.box(17, 0, 40, 18, 0, 41, 'building_raft'); p.set(17, 1, 40, 'building_pump'); p.set(18, 1, 41, 'drum')
    for x in range(11, 21): p.set(x, 1, 33, 'building_frog' if x % 3 == 0 else 'building_frogbar')
    # the digger at the edge of it with its arm over the water; what it's dug goes along a belt into a skip
    stand(p, 'digger', 9, 1, 33, 2)
    for i in range(4): p.set(7, 2 + i, 33 + i, 'building_boom', 'south'); i and p.set(7, 1 + i, 33 + i, 'building_boom_pipe', 'south')
    p.set(7, 6, 37, 'building_knuckle'); p.box(7, 3, 37, 7, 5, 37, 'building_ram'); p.set(7, 2, 37, 'building_bucket')
    p.box(11, 1, 31, 11, 1, 32, M); p.box(12, 1, 31, 17, 1, 31, 'play_belt', 'east'); p.set(18, 1, 31, 'skip', 'east')

def backyard(p):
    """Pipe big enough to run through, the chute and its skip, the tank the pump empties into, power and gas, the back gate."""
    for x in range(30, 40): stand(p, 'hume', x, 1, 43, 3); stand(p, 'hume', x + 2, 1, 47, 3)
    p.box(30, 16, 35, 31, 16, 36, 'building_plank')
    for i in range(13): p.set(32 + i, 16 - i, 36, 'building_chute', 'west'); p.set(32 + i, 15 - i, 36, 'building_chute_rib', 'west')
    for x, y in ((35, 11), (41, 5)): p.box(x, 1, 36, x, y, 36, 'bar_steel', 'y')
    p.walls(45, 1, 35, 48, 2, 38, 'metal_blue'); p.box(46, 1, 36, 47, 1, 37, 'building_bag_dark'); p.box(46, 2, 36, 47, 2, 37, 'play_mat')
    p.walls(22, 1, 41, 25, 2, 44, 'metal_blue'); p.box(23, 1, 42, 24, 1, 43, 'water'); p.set(21, 1, 42, 'building_drain'); p.set(26, 1, 42, 'building_drain'); p.set(27, 1, 42, 'building_drain')
    p.set(28, 1, 45, 'spool', 'east'); p.set(28, 1, 41, 'spool'); p.set(26, 1, 38, 'building_cement'); p.set(26, 2, 38, 'building_cement'); p.set(23, 1, 38, 'play_fan')   # (a blower, for the air down in the pit)
    stand(p, 'genset', 52, 1, 26); many(p, 1, 'west', (54, 30, 'building_gas'), (54, 31, 'building_gas'), (54, 33, 'building_fire'), (54, 24, 'drum'), (54, 25, 'drum'))
    for z in range(36, 42): p.set(54, 1, z, 'building_tubes', 'east'); z % 2 and p.set(54, 2, z, 'building_tubes', 'east')
    p.set(54, 1, 43, 'pallet_load'); p.set(54, 1, 44, 'pallet_load'); p.set(54, 2, 44, 'crate_stack'); p.set(49, 1, 49, 'building_gate', 'east'); p.set(53, 1, 48, 'building_flood')
    for y, z, n in ((3, 32, 'hands'), (3, 30, 'up'), (7, 31, 'up'), (3, 27, 'time2')): p.set(49, y, z, 'building_chalk_' + n, 'east')   # (the blank side of the core: run up it, run down it)

def yard(p):
    """Kept clear in the middle, and swept. What there is stands along the fence."""
    for z in range(4, 9): p.set(1, 1, z, 'building_tubes', 'east'); z < 8 and p.set(1, 2, z, 'building_tubes', 'east')
    for z in (12, 13, 14, 15): p.set(1, 1, z, 'building_beams', 'east'); z < 15 and p.set(1, 2, z, 'building_beams', 'east')
    p.set(1, 1, 2, 'building_flood', 'south'); p.set(19, 1, 2, 'building_flood', 'south'); p.set(20, 1, 19, 'building_flood', 'west')
    for z in range(7, 14): p.set(20, 1, z, 'building_frog' if z in (8, 12) else 'building_frogbar', 'west')
    p.box(8, 1, 21, 10, 1, 21, 'building_bars'); p.set(9, 2, 21, 'building_sign_morning'); p.set(12, 1, 21, 'building_fire'); p.set(6, 1, 21, 'building_elec')
    for x in range(3, 7): p.set(x, 1, 23, 'building_beams'); x < 6 and p.set(x, 2, 23, 'building_beams')
    p.box(8, 1, 25, 12, 1, 25, 'building_bars'); p.set(10, 1, 28, 'spool'); p.set(12, 1, 28, 'play_tip')
    for x, z, h in ((1, 23, 1), (2, 23, 1), (1, 24, 2), (2, 24, 2), (3, 24, 1), (1, 25, 2), (2, 25, 1), (3, 25, 1)): p.box(x, 1, z, x, h, z, 'building_tarp' if x < 3 else 'building_sand')
    p.set(4, 1, 25, 'building_barrow', 'west'); p.set(5, 1, 28, 'building_cement'); p.set(6, 1, 28, 'building_cement'); p.set(6, 1, 29, 'building_bag', 'east')
    p.box(1, 1, 20, 1, 8, 20, 'building_lattice'); p.set(1, 9, 20, 'play_zip', 'west'); p.set(2, 8, 20, 'grate'); p.set(2, 8, 21, 'grate'); p.set(3, 1, 20, 'building_bag'); p.set(3, 1, 21, 'building_bag', 'east')

def floors(p):
    """What's on each of the five."""
    grid = [(x, z) for x in (27, 31, 36, 40) for z in (17, 22, 27, 32)]; side = [(45, 17), (46, 20)]
    # ground: goods in; a wall being laid, stepped where the day ended
    lamps(p, 3, grid + side)
    for i, x in enumerate(range(25, 33)): p.box(x, 1, 28, x, 3 - i // 3, 28, 'garden_wall')
    many(p, 1, 'east', (30, 26, 'building_trestle'), (25, 30, 'building_sheets'), (26, 30, 'building_sheets'), (25, 31, 'building_sheets'), (26, 31, 'building_sheets')); many(p, 1, 'north', (28, 26, 'building_cement'), (25, 16, 'building_cement'), (26, 16, 'building_cement'), (25, 17, 'building_cement'), (35, 32, 'pallet_load'), (36, 32, 'pallet_load'), (37, 32, 'pallet_load'), (34, 25, 'building_fire'), (28, 32, 'pallet'), (29, 32, 'pallet_load'), (39, 33, 'building_flood'))
    p.set(29, 1, 27, 'building_barrow', 'south'); p.set(35, 2, 32, 'crate_stack'); p.set(36, 2, 32, 'pallet_load'); p.set(41, 1, 31, 'building_elec', 'west'); p.set(41, 1, 29, 'building_locker', 'west'); p.box(41, 0, 23, 41, 0, 25, 'hazard'); p.box(44, 1, 16, 46, 1, 16, 'building_sheets')
    p.set(33, 2, 23, 'building_chalk_time'); p.set(33, 2, 13, 'building_sign_head'); p.set(24, 2, 23, 'building_chalk_on')
    # first: being boarded out into flats. Studs, some of them boarded; a kitchen in, glass along the front
    lamps(p, 7, [q for q in grid if q[1] != 22] + [(x, 23) for x in (27, 31, 36, 40)] + side)
    for x in range(25, 42):
        for y in (5, 6, 7):
            if x not in (28, 29, 33, 37, 38): p.set(x, y, 22, 'building_drywall' if x < 28 else 'building_stud_foot' if y == 5 else 'building_stud_head' if y == 7 else 'building_stud')
            if x not in (30, 33) and y < 7 and not 34 < x < 40: p.set(x, y, 28, 'building_drywall' if x in (25, 26, 27, 28, 41) else 'building_stud_foot' if y == 5 else 'building_stud')
            if x != 33 and not 35 < x < 40: p.set(x, y, 14, 'shop_glass_foot' if y == 5 else 'shop_glass' if y == 6 else 'shop_glass_top')
    p.box(33, 5, 15, 33, 7, 21, 'building_drywall', 'east'); p.box(29, 5, 19, 29, 7, 21, 'building_stud', 'east')
    many(p, 5, 'east', (25, 16, 'fridge_home'), (25, 17, 'kitchen'), (25, 18, 'sink'), (25, 19, 'stove'), (36, 18, 'building_trestle'), (39, 18, 'building_trestle')); p.box(37, 5, 18, 38, 5, 18, 'building_plank'); p.set(25, 7, 19, 'hood', 'east')
    many(p, 5, 'north', (31, 17, 'building_trestle'), (31, 20, 'building_sheets'), (32, 20, 'building_sheets'), (35, 21, 'bath'), (40, 21, 'tool_chest'), (27, 32, 'building_sheets'), (28, 32, 'building_sheets'), (27, 31, 'building_sheets'), (28, 31, 'building_sheets'), (35, 33, 'drum'), (36, 33, 'building_bag_dark')); p.set(27, 6, 32, 'building_sheets'); p.set(28, 6, 32, 'building_sheets')
    many(p, 5, 'west', (41, 31, 'workbench'), (41, 32, 'workbench'), (41, 26, 'building_elec')); p.set(44, 5, 16, 'fitting', 'east'); p.set(46, 5, 16, 'pallet_load')
    # second: baths and lavatories for forty flats, in rows, waiting. And behind the stacked boards, somebody's den
    lamps(p, 11, [q for q in grid if q[0] > 32 or q[1] < 24] + side)
    for x in range(26, 32): p.set(x, 9, 17, 'bath', 'east' if x % 2 else 'west'); x % 3 and p.set(x, 9, 20, 'bath', 'east')
    for z in (17, 19, 21):
        for x in range(35, 42): (x + z) % 5 and p.set(x, 9, z, 'toilet')
    many(p, 9, 'north', (35, 32, 'pallet_load'), (36, 32, 'pallet_load'), (37, 32, 'pallet'), (39, 32, 'pallet_load'), (38, 27, 'basin'), (39, 27, 'basin'), (40, 27, 'basin'), (45, 16, 'wardrobe')); p.set(36, 10, 32, 'pallet_load'); p.box(38, 9, 28, 40, 9, 28, 'garden_wall')
    for z in (28, 29, 30): p.set(34, 9, z, 'building_sheets', 'east'); p.set(34, 10, z, 'building_sheets', 'east')
    # third: pipe supports in ranks under the floor just poured
    for x in range(25, 42):
        for z in range(15, 34):
            if x == 33 or z == 24: continue
            p.set(x, 15, z, 'building_joist')
            if x % 2 == 0 and z % 2 == 0: p.set(x, 13, z, 'building_shore_foot', 'y'); p.set(x, 14, z, 'building_shore', 'y')
    lamps(p, 14, [(x, z) for x in (27, 31, 35, 39) for z in (17, 21, 27, 31)]); lamps(p, 15, side)
    p.set(45, 13, 16, 'building_bars'); p.set(46, 13, 16, 'building_bars'); p.set(41, 13, 33, 'building_fire')
    # fourth: bars half laid, wall forms up, cages waiting to be columns
    lamps(p, 19, grid + side)
    p.box(25, 17, 15, 32, 17, 21, 'building_rebar_mat'); p.box(35, 17, 27, 40, 19, 27, 'building_form'); p.box(35, 17, 28, 40, 18, 28, 'building_rebar', 'y')
    many(p, 17, 'north', (35, 32, 'building_bars'), (36, 32, 'building_bars'), (37, 32, 'building_bars'), (36, 33, 'building_bars'), (37, 33, 'building_bars'), (39, 32, 'building_beams'), (40, 32, 'building_beams'), (26, 26, 'building_cement'), (45, 16, 'building_bag'), (46, 16, 'building_bag_dark'))
    p.box(26, 17, 23, 31, 17, 23, 'building_bars'); p.set(33, 18, 23, 'building_chalk_time2'); p.set(41, 18, 30, 'building_chalk_on', 'west')
    # the lift shaft: open, barred at every floor but one; what the fitters stand on makes a way up it
    for F in POUR: F == 8 or guard(p, F + 1, 'east', (42, 23), (42, 25) if F else (42, 23), n='building_hoist_gate'); p.set(41, F + 3, 24, 'building_sign_hole', 'west')
    for x, y, z in ((45, 2, 24), (43, 4, 23), (45, 6, 24), (43, 8, 24), (45, 10, 24), (43, 12, 23), (45, 14, 24), (43, 16, 24), (45, 18, 24), (43, 20, 24)): p.set(x, y, z, 'building_plank', 'east')
    p.box(44, 5, 25, 44, 22, 25, 'line_chain', 'y'); p.set(44, 23, 25, 'building_beam')
    for y in (3, 11, 19): p.set(43, y, 25, 'building_lamps', 'east')
    # the edges: a rail, but for where things come in or people go out
    for F in POUR[1:]:
        way = {4: (), 8: (35, 36, 37, 38), 12: (), 16: (34, 35, 36, 37), 20: (34, 35, 36, 37)}[F]
        guard(p, F + 1, 'north', *[(x, Z0) for x in range(X0 + 1, 42) if x not in way]); guard(p, F + 1, 'south', *[(x, Z1) for x in range(25, 42) if x > 31 or F == 20])
        guard(p, F + 1, 'west', *[(X0, z) for z in range(Z0 + 1, Z1) if (z not in (27, 28, 29) if F == 20 else z in (15, 16, 17, 31, 32, 33))]); guard(p, F + 1, 'east', (X1, 15), (X1, 16), (X1, 17), (X1, 21))

def den(p):
    """On the second floor, behind boards that nobody's come for: in through a blue sheet from the bamboo, or sideways past the stack."""
    p.box(25, 9, 26, 32, 11, 26, 'building_ply'); p.box(32, 9, 27, 32, 11, 33, 'building_ply'); p.box(25, 9, 34, 32, 11, 34, 'building_ply'); p.box(24, 9, 27, 24, 11, 33, 'building_ply')
    p.box(28, 9, 34, 28, 10, 34, 'building_curtain'); p.box(32, 9, 32, 32, 10, 32, 'building_curtain', 'east')
    lamps(p, 11, ((28, 28), (28, 32))); p.set(25, 9, 28, 'futon'); p.set(26, 9, 28, 'futon'); p.set(29, 9, 30, 'kotatsu'); p.set(28, 9, 30, 'cushion', 'east'); p.set(30, 9, 30, 'cushion', 'west'); p.set(29, 9, 29, 'cushion', 'south')
    p.set(25, 9, 33, 'crate_stack'); p.set(25, 10, 33, 'building_radio', 'east'); p.set(25, 9, 32, 'bookcase', 'east'); p.set(26, 9, 33, 'building_cooler'); p.set(31, 9, 28, 'building_shoes', 'west'); p.set(31, 9, 27, 'building_locker', 'west')
    p.set(28, 10, 27, 'building_chalk_tag', 'south'); p.set(31, 10, 30, 'building_chalk_time', 'west'); p.set(31, 10, 29, 'building_chalk_time2', 'west'); p.set(30, 10, 33, 'posters')

def ring(p):
    """The fifth floor: the last they've poured, open to the sky. Lit, swept, and talked about."""
    F = 21
    for x, z in ((25, 15), (25, 33), (41, 15), (41, 22)): p.set(x, F, z, 'building_balloon_foot'); p.set(x, F + 1, z, 'building_balloon')
    for z in (30, 31, 32): p.set(41, F, z, 'sofa', 'west')
    p.set(41, F + 1, 31, 'building_records', 'west'); p.set(41, F, 29, 'crate_stack', 'west'); p.set(41, F + 1, 29, 'building_radio', 'west'); p.set(41, F, 33, 'building_cooler', 'west'); p.set(40, F, 33, 'crate_y_stack'); p.set(39, F, 33, 'building_thermos'); p.set(41, F, 26, 'building_shoes', 'west')
    for x in (27, 30, 36, 39): p.set(x, 23, 14, 'building_lamps'); p.set(x, 23, 34, 'building_lamps')
    for z in (18, 21, 28, 31): p.set(24, 23, z, 'building_lamps', 'east')
    for x, z, f in ((25, 28, 'west'), (36, 15, 'north'), (40, 24, 'east'), (26, 15, 'north')): p.set(x, F, z, 'building_floor_arrow', f)
    p.set(23, 28, 20, 'building_beam'); p.set(23, 29, 20, 'play_zip', 'west')           # (a pulley, over the yard to the post by the fence)

def site():
    p = Plan('building_site'); p.real = True
    for part in (ground, hoarding, tower, crane, trucks, scaffold, hoist, huts, pit, backyard, yard, floors, den, ring): part(p)
    return p

if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = site(); st = (9, 1, -3)
    p.check((0, 4), [(35, 2, 4), (46, 2, 4), (36, 6, 4), (49, 6, 3)], [(st, b) for b in ((10, 1, 10), (30, 1, 20), (36, 1, 5), (46, 1, 4), (36, 5, 5), (49, 5, 3), (30, 5, 25), (36, 9, 25), (28, 9, 32), (36, 13, 23), (30, 17, 25), (33, 21, 24), (45, 25, 25), (45, 29, 25), (45, 33, 26), (50, 9, 19), (30, 1, 38), (50, 1, 40), (2, 4, 40))]); p.save()
    v = [('a_street', (-14, 6, -34), (24, 22, 12), 62, False), ('a_above', (-22, 52, -26), (26, 14, 22), 52, False), ('a_back', (6, 34, 74), (27, 12, 34), 58, False), ('a_yard', (2.5, 2.7, 2.5), (22, 6, 14), 80, False)]
    with cf.ThreadPoolExecutor(2) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (900, 640), j[4]), v))
