"""Kizuna Academy out of doors, in the first week of April: the cherries are out, the new pupils are in, and every club has a table by the avenue.
x 0..89, z -6 (the kerb) to 73. The gate's at x 41..49 and the avenue runs straight back from it. West of it: bicycle sheds, the gym (the ceremony's just
over in it), a covered way south from its side door, and behind it the yard with the dead incinerator, where things are settled, and the kyudo range.
East of it: the pool, a storey up on its own changing rooms, the stand built against its back, the ball net twelve high along the field, and the courtyard.
THE MAIN BUILDING (72 by 34, not here) is expected right behind: its front wall on z 74, x 9..80, its doors at the avenue's end (x 41..49); the covered way
(x 31..35, its roof 5 up) runs into its ground floor, and the playing field starts at x 90."""
from plan import Plan, STEP, SIDES, TURN
import kit
from kit import H
G = 'schoolgrounds_'; X, Z = 89, 73

class Grounds(Plan):
    def own(self, x, y, z, n, f='north', half=None): self.set(x, y, z, G + n, f, half)
    def owns(self, x0, y0, z0, x1, y1, z1, n, f='north', half=None): self.box(x0, y0, z0, x1, y1, z1, G + n, f, half)
    def pair(self, x, y, z, n, f, apart=1):
        """Two halves, with their middle between them: x, z is the half on the lower side."""
        d = (apart, 0) if f in ('north', 'south') else (0, apart); a, b = ('_lo', '_hi') if f in ('north', 'east') else ('_hi', '_lo')
        self.own(x, y, z, n + a, f); self.own(x + d[0], y, z + d[1], n + b, f)
    def whole(self, x, y, z, n, f='north'):
        """A thing that was cut into blocks, put together again."""
        for i, j, k in kit.BLOCKS[G + 'floor']['cut'][n]:
            a, b = i, k
            for _ in range(TURN[f]): a, b = -b, a
            self.own(x + a, y + j, z + b, f'{n}_{i}{j}{k}', f)
    def tree(self, x, z, h, r, n='leaf_sakura', seed=0, arms=((2, 1, -1), (-2, 1, 0), (0, -2, -1), (1, 2, 1), (-1, -1, 2)), bark='bark', thin=.06):
        """A trunk that forks, and a crown to each arm."""
        y = 1; self.box(x, y, z, x, y + h, z, bark)
        for dx, dz, _ in arms: (dx // 2 or dz // 2) and (x + dx // 2, y + h - 1, z + dz // 2) not in self.at and self.set(x + dx // 2, y + h - 1, z + dz // 2, bark)
        for k, (dx, dz, dy) in enumerate(arms): self.blob(x + dx, y + h + dy, z + dz, r - .5 * (k % 2), n, .7, seed + k, thin)

def ground(p):
    """The yard's pale sand, the avenue's paving, turf under the trees."""
    p.owns(0, 0, 1, X, 0, Z, 'yard'); p.box(0, 0, -5, X, 0, 0, 'paving'); p.box(0, 0, -4, X, 0, -4, 'tactile')
    for x in range(X + 1): p.set(x, 0, -6, 'kerb')
    p.box(41, 0, 0, 49, 0, Z, 'paving'); [p.box(x, 0, 2, x, 0, Z, 'paving_brick') for x in (41, 49)]
    p.box(37, 0, 2, 40, 0, Z, 'turf'); p.box(50, 0, 7, 53, 0, Z, 'turf'); p.box(1, 0, 1, 38, 0, 3, 'turf'); p.box(57, 0, 2, 87, 0, 6, 'turf'); p.box(50, 0, 1, 56, 0, 6, 'paving')
    p.box(1, 0, 4, 40, 0, 10, 'concrete'); p.box(1, 0, 11, 3, 0, 40, 'concrete'); p.box(4, 0, 38, 36, 0, 40, 'concrete'); p.box(37, 0, 20, 40, 0, 29, 'paving')
    for x in range(1, 37): p.set(x, 0, 11, 'drain_grate')
    p.box(50, 0, 31, 87, 0, 34, 'paving'); p.box(50, 0, 31, 87, 0, 31, 'concrete')

def front(p):
    """The wall along the street, low enough to see the trees over; the gate; the porter's box."""
    for x in range(X + 1):
        if 39 <= x <= 51: continue
        if x % 8 == 0 or x == X: p.owns(x, 1, 0, x, 2, 0, 'brick'); p.set(x, 3, 0, 'coping_dark')
        else: p.own(x, 1, 0, 'brick'); p.own(x, 2, 0, 'picket')
    for a, b in ((40, 39), (50, 51)): p.owns(a, 1, 0, a, 4, 0, 'brick'); p.own(a, 5, 0, 'gatelamp'); p.owns(b, 1, 0, b, 3, 0, 'brick'); p.set(b, 4, 0, 'coping_dark')
    p.own(40, 2, -1, 'sign_name'); p.own(51, 1, -1, 'sign_entry'); p.owns(41, 0, 1, 59, 0, 1, 'gaterail')
    for x in range(52, 59): p.own(x, 1, 1, 'gate')
    p.own(51, 1, 1, 'gate_end')
    p.own(30, 1, -5, 'sign_zone'); p.own(31, 1, -5, 'flags'); p.own(70, 1, -5, 'sign_zone')
    for x in range(33, 39): p.set(x, 1, -5, 'rail')
    for x in range(53, 59): p.set(x, 1, -5, 'rail')
    for x in (12, 26, 62, 78): p.box(x, 1, -5, x, 4, -5, 'pole'); p.set(x, 5, -5, 'street_lamp')
    # the porter's box: four by four, a window on the gate and one on the street
    p.owns(51, 1, 3, 54, 3, 6, 'wall'); p.box(52, 1, 4, 53, 3, 5, None); p.box(51, 0, 3, 54, 0, 6, 'concrete'); p.box(51, 1, 3, 54, 1, 6, 'tile_brown'); p.box(52, 1, 4, 53, 1, 5, None); p.owns(51, 4, 3, 54, 4, 6, 'roof')
    p.win(4, 2, 5, 3, 51, 'west'); p.win(52, 2, 53, 3, 3); p.box(53, 1, 6, 53, 2, 6, None); p.door(53, 1, 6, 'steeldoor', 'south')
    p.set(52, 1, 4, 'desk', 'west'); p.set(53, 1, 4, 'chair', 'west'); p.set(52, 1, 5, 'plant_1'); p.set(53, 3, 5, 'downlight'); p.own(52, 3, 7, 'speaker', 'south')

def sheds(p):
    """Where thirty bicycles stand nose to the gym."""
    for x in range(2, 34):
        p.owns(x, 3, 7, x, 3, 10, 'shedroof'); p.own(x, 1, 9, 'rack', 'south')
        if H(x, 41) > .22: p.set(x, 1, 8, ('bike', 'bike_blue', 'bike_sport', 'bike')[int(4 * H(x, 42))], 'south')
    for x in range(2, 34, 4): p.box(x, 1, 10, x, 2, 10, 'timber_steel')
    for x in (6, 14, 22, 30): p.own(x, 2, 9, 'tube', 'east')
    p.own(18, 2, 7, 'sign_bikes')

def gym(p):
    """33 by 26 outside. A wooden floor marked for basketball under a long skylight, a gallery round three sides of it and a stage across the fourth."""
    x0, x1, z0, z1 = 4, 36, 12, 37
    p.box(x0, 0, z0, x1, 0, z1, 'concrete'); p.owns(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, 'floor')
    for (i, j), (n, f) in kit.BLOCKS[G + 'floor']['court'].items(): p.set(13 + i, 0, 17 + j, n, f)
    p.walls(x0, 1, z0, x1, 1, z1, G + 'skin_brick'); p.walls(x0, 2, z0, x1, 3, z1, G + 'skin_slat'); p.walls(x0, 4, z0, x1, 4, z1, G + 'wall'); p.walls(x0, 5, z0, x1, 11, z1, G + 'skin_board')
    for x, z in ((x0, z0), (x1, z0), (x0, z1), (x1, z1)): p.owns(x, 1, z, x, 11, z, 'wall')
    # the roof: seamed sheet on a curve, a strip of it glass; on its back the hut the ladder comes up into
    rise = lambda z: 4 if abs(z - 24.5) < 5 else round(8 * (1 - ((z - 24.5) / 13) ** 2)) / 2
    for z in range(z0, z1 + 1):
        h = rise(z); full = int(h)
        for x in range(x0, x1 + 1):
            glass = h == 4 and 13 < x < 34 and x % 5 != 3
            if full: p.set(x, 11 + full, z, 'clear' if glass else G + 'roof')
            if h % 1: p.own(x, 12 + full, z, 'roof_slab', half='bottom')
        for x in (x0, x1):
            for y in range(12, 11 + full): p.own(x, y, z, 'wall')
        for x in (x0 - 1, x1 + 1): p.own(x, 11 + full if h % 1 == 0 else 12 + full, z, 'roof_slab', half='top' if h % 1 == 0 else 'bottom')
    for x in range(x0 - 1, x1 + 2): p.own(x, 11, z0 - 1, 'roof_slab', half='top'); 21 < x < 28 or p.own(x, 11, z1 + 1, 'roof_slab', half='top')
    p.owns(28, 16, 23, 31, 18, 26, 'wall'); p.box(29, 16, 24, 30, 18, 25, None); p.owns(28, 19, 23, 31, 19, 26, 'roof'); p.door(31, 16, 25, 'steeldoor', 'east'); p.owns(29, 15, 24, 30, 15, 25, 'roof'); p.box(29, 11, 24, 29, 16, 24, 'bar_steel', 'y'); p.set(30, 18, 24, 'downlight')
    # piers and windows, five to a bay: tall ones on the gallery, short ones over them, and by the floor the low ones for sweeping out through
    for x in (x0, 8, 13, 18, 23, 28, 33, x1): p.owns(x, 1, z0 - 1, x, 10, z0 - 1, 'brick'); x in (23, 28, 33) or p.owns(x, 1, z1 + 1, x, 10, z1 + 1, 'brick')
    for a in (15, 20, 25, 30):
        p.win(a, 5, a + 1, 7, z0); p.win(a, 10, a + 1, 11, z0); p.win(a, 10, a + 1, 11, z1, 'south')
        if a != 25: p.win(a, 5, a + 1, 7, z1, 'south')
    for x in (15, 16, 30, 31): p.own(x, 1, z0, 'lowwin_view')
    # its face to the avenue: doors under a porch, the long window over it, its name, the clock, and this year's glories let down either side
    for z in (z0, 21, 28, z1): p.owns(x1 + 1, 1, z, x1 + 1, 10, z, 'brick', 'east')
    p.box(x1, 1, 23, x1, 2, 26, None); [p.door(x1, 1, z, 'steeldoor', 'east', 'left' if z % 2 else 'right') for z in range(23, 27)]
    p.box(37, 4, 21, 39, 4, 28, 'concrete'); [p.owns(39, 1, z, 39, 3, z, 'brick') for z in (21, 28)]; [p.set(38, 3, z, 'downlight') for z in (22, 24, 25, 27)]; p.own(37, 3, 23, 'sign_shoes', 'east')
    p.win(23, 5, 26, 7, x1, 'east'); p.pair(37, 8, 24, 'sign_gym', 'east'); p.own(37, 10, 24, 'clock_mid', 'east')
    for a in (18, 30): p.win(a, 5, a + 1, 7, x1, 'east'); p.win(a, 10, a + 1, 11, x1, 'east')
    for z, k in ((15, 'a'), (34, 'b')): p.own(37, 9, z, f'sign_drop_{k}0', 'east'); p.own(37, 6, z, f'sign_drop_{k}1', 'east')
    for z in (23, 24, 25, 26): p.own(37, 13, z, 'louvre', 'east')
    # out at the side to the covered way; the store's own door to the sheds
    p.box(32, 1, z1, 33, 2, z1, None); p.door(32, 1, z1, 'steeldoor', 'south'); p.door(33, 1, z1, 'steeldoor', 'south', 'right'); p.box(7, 1, z0, 7, 2, z0, None); p.door(7, 1, z0, 'steeldoor')
    # the gallery, three deep, a storey up: north, east and south
    for a, b, c, d in ((12, 35, 13, 15), (12, 35, 34, 36), (33, 35, 16, 33)): p.owns(a, 4, c, b, 4, d, 'gallery')
    for x in range(12, 33): p.set(x, 5, 15, 'balcony_rail'); p.set(x, 5, 34, 'balcony_rail', 'south')
    for z in range(16, 34): p.set(33, 5, z, 'balcony_rail', 'east')
    # the stage, a wing either side of it (store and sound desk), a loft over each, and the wall with the opening
    p.owns(5, 1, 18, 11, 1, 31, 'stage'); p.owns(5, 1, 17, 11, 11, 17, 'board'); p.owns(5, 1, 32, 11, 11, 32, 'board')
    for a, b in ((13, 16), (33, 36)): p.owns(5, 4, a, 11, 4, b, 'gallery'); p.owns(11, 1, a, 11, 3, b, 'slat'); p.owns(11, 5, a, 11, 10, b, 'board'); [p.own(11, y, z, 'board') for z in range(a, b + 1) for y in range(11, 11 + int(rise(z)))]
    p.owns(11, 9, 17, 11, 10, 32, 'board'); p.owns(11, 1, 17, 11, 8, 17, 'slat'); p.owns(11, 1, 32, 11, 8, 32, 'slat')
    p.box(11, 1, 14, 11, 2, 16, None); p.own(12, 3, 15, 'sign_store', 'east'); p.box(9, 2, 17, 9, 3, 17, None); p.box(9, 2, 32, 9, 3, 32, None); p.own(9, 1, 16, 'stage'); p.own(9, 1, 33, 'stage')
    p.box(11, 1, 34, 11, 2, 34, None); p.door(11, 1, 34, 'steeldoor', 'east'); p.own(12, 3, 34, 'sign_booth', 'east')
    p.box(11, 5, 14, 11, 6, 14, None); p.box(11, 5, 35, 11, 6, 35, None)
    p.box(7, 4, 36, 10, 4, 36, None); p.stair(10, 1, 36, 'west', 4, 'deck', under='wood_amber')
    for z in (17, 32): p.box(8, 5, z, 8, 9, z, None)
    # over the court: five trusses, four apart
    for x in (13, 18, 23, 28, 33):
        for z in range(z0 + 1, z1): p.own(x, 10, z, 'truss')
    # steel stairs up its back wall, a floor at a time: the gallery's way out in a fire, and everybody's way onto the roof
    for k in range(3):
        y = 4 * k; out = k % 2 == 0; a, e = (23, 27) if out else (26, 22)
        for i in range(4): p.set(a + i if out else a - i, y + 1 + i, z1 + (1 if out else 2), 'grate_step', 'east' if out else 'west')
        for q in (1, 2): p.set(e, y + 4, z1 + q, 'grate')
        p.set(e, y + 5, z1 + 1, 'rail_steel', 'west' if out else 'east'); p.set(e, y + 5, z1 + 2, 'rail_steel_corner', 'north' if out else 'east')
    for x in (22, 27): p.box(x, 1, z1 + 3, x, 13, z1 + 3, 'post_steel')
    p.box(27, 5, z1, 27, 6, z1, None); p.door(27, 5, z1, 'steeldoor', 'south')

def walkway(p):
    """The covered way: a tin roof on posts, duckboards under it, from the gym's side door to the main building."""
    p.box(31, 0, 38, 35, 0, Z, 'concrete')
    for z in range(38, Z + 1):
        for x in range(31, 36): p.own(x, 4, z, 'roof_slab', half='top')
        p.own(33, 1, z, 'duckboard', 'east'); p.own(32, 1, z, 'duckboard', 'east')
    for z in range(40, Z + 1, 5): [p.box(x, 1, z, x, 3, z, 'timber_steel') for x in (31, 35)]; p.set(34, 3, z, 'downlight')

def pool(p):
    """Twenty by fifteen of water, its deck a storey up: under the near side of that the changing rooms and the shower, round the other two the pipes."""
    x0, x1, z0, z1 = 54, 81, 7, 30
    p.box(x0, 0, z0, x1, 0, z1, 'concrete'); p.walls(x0, 1, z0, x1, 3, z1, G + 'wall'); p.box(55, 1, 8, 80, 3, 8, 'concrete'); p.box(55, 1, 9, 56, 3, 25, 'concrete')
    p.owns(x0, 4, z0, x1, 4, z1, 'pooldeck'); p.owns(57, 1, 9, 78, 3, 25, 'pooltile'); p.owns(56, 4, 8, 79, 4, 26, 'poolmat')
    for x in range(57, 79): p.own(x, 4, 9, 'coping', 'south'); p.own(x, 4, 25, 'coping')
    for z in range(9, 26): p.own(57, 4, z, 'coping', 'east'); p.own(78, 4, z, 'coping', 'west')
    p.box(58, 2, 10, 77, 4, 24, 'water')
    for i, z in enumerate((11, 14, 17, 20, 23)): p.owns(59, 1, z, 76, 1, z, 'poolline', 'east'); p.own(57, 5, z, f'block_{i + 1}', 'east')
    for z in (13, 16, 19, 22): p.owns(58, 5, z, 77, 5, z, 'lanerope', 'x')
    # wire round the deck, a gate in it at the stand's top step
    for y, t in ((5, ''), (6, '_top')):
        for x in range(x0 + 1, x1): p.own(x, y, z0, 'fence' + t); p.own(x, y, z1, 'fence' + t)
        for z in range(z0 + 1, z1): p.own(x0, y, z, 'fence' + t, 'east'); z in (18, 19) or p.own(x1, y, z, 'fence' + t, 'east')
        for x, z, f in ((x0, z0, 'north'), (x1, z0, 'east'), (x1, z1, 'south'), (x0, z1, 'west')): p.own(x, y, z, 'fence_corner' + t, f)
    # beneath: boys', the way in and up through the shower, girls', the pump room, and the crawl round the end of the basin
    p.box(55, 1, 26, 80, 3, 29, None); p.box(55, 0, 26, 74, 0, 29, 'floor_shop'); p.box(76, 0, 9, 80, 0, 29, 'concrete_dark'); p.box(79, 1, 8, 80, 3, 25, None); p.box(79, 0, 8, 80, 0, 25, 'concrete_dark')
    for x in (61, 70, 75): p.box(x, 1, 26, x, 3, 29, 'tile_white')
    p.box(65, 1, 26, 69, 3, 26, 'tile_white'); p.box(65, 1, 29, 69, 3, 29, 'tile_white'); p.box(69, 1, 27, 69, 3, 28, 'tile_white')
    for z in (27, 28): p.stair(65, 1, z, 'east', 4, 'concrete', under='concrete'); p.box(65, 4, z, 67, 4, z, None)
    for x in (58, 72, 79): p.box(x, 1, z1, x, 2, z1, None); p.door(x, 1, z1, 'steeldoor', 'south')
    p.box(62, 1, z1, 64, 3, z1, None); p.own(62, 3, z1, 'wall'); p.own(63, 3, z1, 'wall'); p.own(64, 3, z1, 'wall')
    for x in (56, 57, 59, 60, 71, 73, 74): p.own(x, 3, z1, 'frost')
    for z in (12, 17, 22): p.own(78, 2, z, 'porthole', 'east')
    p.box(80, 1, 8, 80, 4, 8, 'bar_steel', 'y')

def stand(p):
    """Three rows and a gangway along the top, against the pool's back wall, looking over the field; the net between, on poles of twelve."""
    for x, h in ((82, 4), (83, 3), (84, 2), (85, 1)): p.box(x, 1, 7, x, h, 30, 'concrete'); p.box(x, 0, 7, x, 0, 30, 'concrete')
    for z in range(8, 30):
        aisle = z in (12, 18, 19, 25)
        for x, y in ((83, 4), (84, 3), (85, 2)): p.set(x, y, z, 'concrete_stairs', 'west', 'bottom') if aisle else p.own(x, y, z, 'plank', 'east')
        if aisle: p.set(86, 1, z, 'concrete_stairs', 'west', 'bottom')
    for z in range(1, Z + 1):
        if z % 9 == 1: p.own(88, 1, z, 'netpole_foot', 'east'); p.owns(88, 2, z, 88, 11, z, 'netpole', 'east'); p.own(88, 12, z, 'netpole_top', 'east')
        else: (z in (32, 33, 34)) or p.own(88, 1, z, 'net_hem', 'east'); p.owns(88, 4 if z in (32, 33, 34) else 2, z, 88, 11, z, 'net', 'east'); p.set(88, 12, z, 'line_cable', 'z')
    for z in range(1, Z + 1): p.own(89, 0, z, 'yard_line' if z else 'yard')

def kyudo():
    """Drawn looking up the range (the hall at z 0..6, the targets at z -19): fourteen wide. It's stood in the grounds turned to the west."""
    p = Grounds('range'); W = 13
    p.box(0, 0, -21, W, 0, 7, 'turf'); p.box(0, 0, 0, W, 0, 6, 'concrete'); p.box(0, 1, 0, W, 1, 6, 'deck')
    for y in (2, 3, 4):
        k, n = ('dado_plaster_white',) * 2 if y == 2 else ('cross_plaster_white', 'beam_plaster_white') if y == 4 else ('post_plaster_white', 'plaster_white')
        for x in range(W + 1): p.set(x, y, 6, k if x in (0, 4, 9, W) else n, 'south')
        for z in range(1, 6): p.set(0, y, z, k if z == 3 else n, 'west'); p.set(W, y, z, k if z == 3 else n, 'east')
        for x in (0, W): p.set(x, y, 0, 'timber')
    p.box(0, 5, 0, W, 5, 6, 'wood_amber'); p.gable(0, W, 0, 6, 5, 'grey', over=1, wall='plaster_white', side=0)
    for x in range(1, W): p.set(x, 4, 0, 'timber_beam')
    p.box(6, 2, 6, 7, 3, 6, None); p.door(6, 2, 6, 'slide_wood', 'south'); p.door(7, 2, 6, 'slide_wood', 'south', 'right')
    # the bank of sand, and the little roof that keeps the rain off it
    p.box(0, 1, -21, W, 3, -21, 'plaster_white', 'north'); [p.box(x, 1, -20, x, 3, -18, 'plaster_white', 'west') for x in (0, W)]
    p.owns(1, 1, -20, W - 1, 2, -20, 'sand'); p.owns(1, 1, -19, W - 1, 1, -19, 'sand'); p.owns(1, 2, -19, W - 1, 2, -19, 'sand_slab', half='bottom'); p.owns(1, 3, -20, W - 1, 3, -20, 'sand_slab', half='bottom')
    for i, x in enumerate((2, 5, 8, 11)): p.own(x, 1, -18, f'target_{(i + 1) % 3}', 'south')
    for x in range(1, W): p.own(x, 3, -18, 'maku')
    for x in (0, W):
        for z in range(-17, 0): p.box(x, 1, z, x, 2, z, 'siding', 'west' if x == 0 else 'east'); p.set(x, 3, z, 'coping_dark')
    p.box(12, 0, -17, 12, 0, -1, 'flagstone'); p.own(12, 1, -2, 'redflag', 'west'); p.own(1, 1, -2, 'rakes', 'east')
    # in the hall: bows on the wall, arrows, a straw drum to loosen up on, cushions for those waiting their turn
    p.own(1, 2, 5, 'bows'); p.own(2, 2, 5, 'bows'); p.own(3, 2, 5, 'arrows'); p.own(1, 2, 2, 'makiwara', 'east'); p.set(12, 3, 3, 'scroll', 'west'); [p.set(x, 2, 5, 'cushion') for x in (9, 10, 11)]; p.set(5, 2, 5, 'shoes')
    for x in (3, 10): p.set(x, 4, 3, 'lantern_white')
    p.box(6, 1, 7, 7, 1, 7, 'flagstone_slab', half='bottom'); p.own(8, 3, 7, 'sign_range', 'south')
    p.box(0, 4, -21, W, 4, -18, 'wood_charred'); p.gable(0, W, -21, -19, 4, 'grey', over=1, wall='wood_charred', side=0)
    for x in range(W + 1): p.set(x, 5, -18, None); p.set(x, 4, -18, 'roof_eave_grey', 'south')
    return p

def in_gym(p):
    """What's in it: this morning's ceremony half cleared away, and the hoops already half let down."""
    o = p.own
    # the stage: the crest, the curtain drawn back, the head's lectern, the piano; over it a lighting bar slung wall to wall
    p.pair(5, 6, 24, 'sign_crest', 'east'); p.pair(12, 9, 23, 'sign_stage', 'east', 3); o(12, 7, 15, 'sign_motto', 'east'); o(12, 7, 34, 'sign_song', 'east')
    for z in range(18, 32):
        o(11, 8, z, 'valance', 'east')
        if z in (18, 19, 30, 31): p.owns(11, 3, z, 11, 7, z, 'curtain', 'east'); o(11, 2, z, 'curtain_hem', 'east')
    o(9, 2, 24, 'lectern', 'east'); p.whole(7, 2, 28, 'piano'); p.set(7, 2, 27, 'bench_round', 'south')
    p.owns(8, 7, 18, 8, 7, 31, 'batten', 'z'); [p.box(8, 8, z, 8, 14, z, 'line_cable', 'y') for z in (21, 28)]; [o(8, 6, z, 'spot', 'west') for z in (19, 22, 25, 28, 30)]
    for z in (20, 29): p.set(12, 1, z, 'concrete_stairs', 'west', 'bottom')
    for z in (22, 23, 26, 27): p.set(12, 1, z, 'play_drawer', 'east') # (the long drawers under a school stage, where the folding chairs go)
    # the store: vaulting boxes, mats, balls, hurdles; its door slid back
    o(12, 1, 13, 'storedoor', 'east'); o(5, 1, 16, 'tobi', 'west'); o(5, 2, 16, 'tobi_top', 'west'); o(6, 1, 16, 'tobi', 'west'); o(5, 1, 13, 'mats', 'east'); o(5, 1, 14, 'mats', 'east'); o(5, 2, 13, 'mats', 'east'); o(9, 1, 13, 'ballcart'); o(10, 1, 13, 'ballcart'); o(5, 1, 15, 'hurdle', 'east'); o(8, 3, 15, 'tube')
    # the loft over it: sports day's things, waiting for May. Over the other wing, a rail round the stairhead
    p.whole(5, 5, 13, 'bigball'); o(9, 5, 13, 'basket'); o(9, 6, 13, 'basket_pole'); o(9, 7, 13, 'basket_top'); o(10, 5, 16, 'chairs', 'west'); p.set(7, 8, 16, 'walllamp', 'north'); p.set(7, 8, 33, 'walllamp', 'south'); o(5, 5, 33, 'score', 'east'); o(5, 5, 35, 'chairs', 'east')
    for x in range(7, 11): p.set(x, 5, 35, 'rail_steel')
    o(5, 1, 33, 'desk_sound', 'east'); o(5, 1, 34, 'desk_sound', 'east'); p.set(6, 1, 34, 'court_chair', 'west'); o(7, 3, 34, 'tube'); o(5, 1, 35, 'speaker', 'east')
    # hoops: one down at the far end, one wound up over the stage; two out along one side, two folded back along the other
    p.pair(32, 4, 24, 'hoop', 'west'); p.pair(13, 9, 24, 'hoop_shut', 'east')
    for x in (17, 26): p.pair(x, 4, 33, 'hoop', 'north'); p.pair(x, 4, 16, 'hoop_shut', 'south')
    # ropes on four of the trusses, tied up clear of the floor; lamps between; and what's been thrown up there and never come down
    for x in (13, 18, 23, 28): p.box(x, 5, 20, x, 9, 20, 'line_rope', 'y'); o(x, 4, 20, 'ropeend', 'y')
    for x in (13, 18, 23, 28, 33):
        for z in (15, 25, 29, 34): (x == 13 and z == 25) or o(x, 9, z, 'gymlamp')
    for x, z, n in ((18, 27, 'strayball'), (23, 18, 'strayball_b'), (28, 29, 'strayball'), (33, 22, 'strayball_b'), (13, 30, 'strayball')): o(x, 11, z, n)
    # under the gallery: wall bars and crash mats, benches, the red and white curtain still up along the other side, shoes by the door
    p.owns(19, 1, 13, 26, 3, 13, 'wallbars', 'south'); p.box(20, 1, 14, 23, 1, 15, 'play_mat'); o(25, 1, 15, 'springboard', 'east')
    for x in (13, 14, 28, 29): p.set(x, 1, 13, 'bench', 'south')
    for x in range(13, 31): o(x, 3, 36, 'kohaku_top'); o(x, 2, 36, 'kohaku'); o(x, 1, 36, 'kohaku_low')
    o(28, 1, 35, 'score'); o(13, 1, 34, 'chairs', 'east'); o(13, 1, 35, 'chairs', 'east'); o(35, 1, 14, 'hydrant', 'west'); o(12, 8, 17, 'speaker', 'east'); o(12, 8, 32, 'speaker', 'east')
    for z in (17, 18, 19, 20, 21, 28, 29, 30, 31, 32): o(35, 1, z, 'pigeonholes', 'west'); o(35, 2, z, 'pigeonholes', 'west')
    for z in (23, 26): o(35, 3, z, 'sign_exit', 'west')
    o(35, 9, 24, 'clock_mid', 'west'); o(32, 3, 36, 'sign_exit'); o(27, 7, 36, 'sign_exit')
    for x in (15, 19, 23, 27, 31): o(x, 3, 14, 'tube', 'east'); o(x, 3, 35, 'tube', 'east')
    for z in (18, 22, 27, 31): o(34, 3, z, 'tube')
    for x in (13, 18, 23, 28, 33): p.set(x, 8, 13, 'walllamp', 'south'); p.set(x, 8, 36, 'walllamp', 'north')
    for z in (21, 28): p.set(35, 8, z, 'walllamp', 'west')
    # outside: pipes, bottles and units down the blind side; the yard's loudspeakers
    for z in (20, 29): [p.set(3, y, z, 'drain', 'west') for y in range(1, 11)]
    for z in (23, 25): p.set(3, 1, z, 'unit', 'west')
    o(3, 1, 32, 'gas', 'west'); o(3, 1, 33, 'gas', 'west'); o(37, 10, 19, 'horns', 'east'); o(16, 9, 38, 'horns', 'south')

def avenue(p):
    """The cherries, and between them the clubs: five tables under striped canopies, first one side and then the other."""
    o = p.own
    for k, (z, east, club) in enumerate(((8, 0, 'kendo'), (13, 1, 'swim'), (18, 0, 'kyudo'), (24, 1, 'yakyu'), (30, 0, 'brass'))):
        t, b, f = (47, 48, 'west') if east else (43, 42, 'east'); a, c = (z + 1, z + 3) if k % 2 else (z + 3, z + 1)
        p.box(min(t, b), 3, z, max(t, b), 3, z + 4, 'play_awning', f); [p.box(x, 1, q, x, 2, q, 'timber_steel') for x in (t, b) for q in (z, z + 4)]
        o(t, 1, z + 2, 'stall_' + club, f); o(t, 1, a, 'table', f); o(t, 1, c, 'table_forms', f); o(44 if not east else 46, 1, z + (4 if k % 2 else 0), f'sign_hand_{k % 3}', f)
        for q in (z + 1, z + 3): p.spot(G + 'clubs', 'work', b, 1, q, f)
        p.spot(G + 'clubs', 'buy', 44 if not east else 46, 1, z + 2, SIDES[(TURN[f] + 2) % 4]); p.spot(G + 'clubs', 'browse', 44 if not east else 46, 1, z + 3 if k % 2 == 0 else z + 1, SIDES[(TURN[f] + 2) % 4])
    for x, z, f in ((40, 14, 'east'), (40, 42, 'east'), (40, 60, 'east'), (50, 33, 'west'), (50, 51, 'west'), (50, 69, 'west')): p.box(x, 1, z, x, 3, z, 'pole'); p.set(x, 4, z, 'street_lamp', f)
    for x, z, f in ((40, 49, 'east'), (40, 50, 'east'), (50, 60, 'west'), (50, 61, 'west')): p.set(x, 1, z, 'bench', f)
    for i in range(4): o(53, 2, 11 + 3 * i, f'sign_mural_{i}', 'west')
    for x, z, n in ((38, 6, 'azalea'), (37, 14, 'shrub'), (40, 31, 'azalea'), (37, 42, 'shrub'), (38, 50, 'azalea'), (37, 60, 'shrub'), (38, 68, 'azalea'), (52, 9, 'shrub'), (53, 24, 'azalea'), (52, 28, 'shrub'), (52, 44, 'azalea'), (53, 60, 'shrub'), (52, 70, 'azalea'), (59, 2, 'shrub'), (66, 3, 'azalea'), (73, 3, 'shrub'), (81, 3, 'azalea'), (9, 2, 'azalea'), (17, 2, 'shrub'), (25, 2, 'azalea'), (34, 2, 'shrub')): p.set(x, 1, z, n)
    # blossom underfoot, thick under the trees, thin on the paving
    for x in range(1, 54):
        for z in range(-5, Z + 1):
            if H(x, z, 51) < (.34 if x > 36 and z > 0 else .16) and (x, 1, z) not in p.at and kit.BLOCKS.get(p.at.get((x, 0, z), ('',))[0], {}).get('kind') in ('cube', 'turn') and (x > 36 or z < 7): o(x, 1, z, 'petals', SIDES[int(4 * H(x, z, 52))])

def in_pool(p):
    """On the deck, in the rooms under it, and along the crawl where you can look into the water."""
    o = p.own
    for x in (62, 73): [p.box(x, 5, z, x, 8, z, 'timber_steel') for z in (8, 26)]; p.owns(x, 8, 9, x, 8, 25, 'pennants', 'z')
    o(69, 5, 26, 'guard_leg'); o(69, 6, 26, 'guard_leg'); o(69, 7, 26, 'guard_seat')
    p.owns(71, 7, 27, 79, 7, 29, 'shedroof'); [p.box(x, 5, z, x, 6, z, 'timber_steel') for x in (71, 75, 79) for z in (27, 29)]
    for x in (72, 73, 74, 76, 77, 78): p.set(x, 5, 28, 'bench')
    o(56, 5, 28, 'boards'); o(57, 5, 28, 'boards'); o(59, 5, 28, 'eyewash'); o(60, 5, 28, 'eyewash'); o(61, 5, 26, 'sign_temp'); o(75, 6, 26, 'clock_two'); p.set(75, 5, 26, 'timber_steel')
    for x, z, f in ((59, 25, 'north'), (76, 25, 'north'), (59, 9, 'south'), (76, 9, 'south')): o(x, 5, z, 'ladder', f)
    for x in range(65, 69): p.set(x, 5, 26, 'rail_steel'); p.set(x, 5, 29, 'rail_steel', 'south')
    for z in (27, 28): p.set(64, 5, z, 'rail_steel', 'west')
    p.set(79, 5, 8, 'rail_steel', 'west')
    p.set(57, 5, 8, 'bench', 'south'); p.set(58, 5, 8, 'bench', 'south'); o(66, 7, 8, 'parasol'); p.set(66, 6, 8, 'timber_steel'); p.set(66, 5, 8, 'timber_steel'); p.set(65, 5, 8, 'bench', 'south'); p.set(67, 5, 8, 'bench', 'south')
    for x in range(58, 78):
        for z in range(10, 25): H(x, z, 61) < .2 and (x, 5, z) not in p.at and o(x, 5, z, 'petals_afloat', SIDES[int(4 * H(x, z, 62))])
    # changing rooms: shelves of baskets, a bench down the middle, a basin
    for a, b in ((55, 60), (71, 74)):
        for x in range(a, b + 1): o(x, 1, 26, 'cubby', 'south'); o(x, 2, 26, 'cubby', 'south')
        p.set(b, 1, 28, 'basin', 'west'); p.set(b, 2, 28, 'glass_mirror', 'west') if False else None
        [o(x, 3, 28, 'tube') for x in ((a + 1, b - 1) if b - a > 4 else (a + 1,))]; p.set(a + 1, 1, 28, 'bench_round'); b - a > 4 and p.set(a + 2, 1, 28, 'bench_round')
    # the way in: under the cold shower and up
    for z in (27, 28): o(64, 3, z, 'shower'); o(64, 1, z, 'shower_fall'); o(64, 2, z, 'shower_fall')
    o(62, 1, 26, 'eyewash', 'south'); o(63, 2, 26, 'sign_rules', 'south'); o(62, 3, 28, 'tube'); p.set(69, 3, 28, None); p.box(69, 1, 27, 69, 3, 28, 'tile_white')
    # the pumps
    p.whole(76, 1, 26, 'filter'); p.whole(77, 1, 26, 'filter'); o(76, 1, 28, 'pump', 'east'); o(76, 2, 29, 'fuses'); p.set(78, 1, 26, 'drum'); o(78, 3, 28, 'tube')
    for z in range(9, 25): p.set(80, 3, z, 'pipe', 'west')
    p.set(79, 3, 25, 'walllamp', 'north') if (79, 3, 24) in p.at else None; o(79, 3, 14, 'tube'); o(79, 3, 24, 'tube')
    # along the front of it
    for x, n in ((66, 'vend'), (67, 'vend_blue'), (68, 'vend')): p.set(x, 1, 31, n, 'south')
    p.box(65, 3, 31, 69, 3, 31, 'play_awning', 'south'); p.set(69, 1, 31, 'bin', 'south'); p.set(65, 1, 31, 'bin', 'south')
    o(58, 3, 31, 'sign_boys', 'south'); o(72, 3, 31, 'sign_girls', 'south'); o(79, 3, 31, 'sign_keepout', 'south'); p.set(55, 1, 31, 'hydrangea'); p.set(56, 1, 31, 'shrub'); p.set(76, 1, 31, 'shrub'); p.set(77, 1, 31, 'hydrangea')

def courtyard(p):
    """Where the school's lined up on a Monday: a square of raked sand nineteen across, the platform before it, a garden and a pond, one great camphor tree."""
    o = p.own
    p.box(54, 0, 49, 74, 0, 69, 'paving_brick'); p.owns(55, 0, 50, 73, 0, 68, 'yard'); [p.box(x, 0, 35, x, 0, Z, 'paving') for x in (75, 76)]; p.box(50, 0, 70, 87, 0, Z, 'paving'); p.box(54, 0, 47, 76, 0, 48, 'paving')
    for z in (54, 59, 64):
        for x in range(57, 72, 2): o(x, 0, z, 'yard_line')
    p.owns(62, 1, 70, 64, 1, 71, 'podium'); o(61, 1, 70, 'podium_step', 'east'); o(65, 1, 70, 'podium_step', 'west')
    for x in (57, 59): o(x, 1, 71, 'flagpole_foot'); p.owns(x, 2, 71, x, 9, 71, 'flagpole'); o(x, 10, 71, 'flagpole_top')
    o(57, 9, 71, 'flag', 'south')
    for x in (56, 57, 61, 62, 66, 67, 71, 72): p.set(x, 1, 48, 'bench', 'south')
    for x in (59, 64, 69): p.set(x, 1, 48, 'planter')
    # the garden: a founder nobody can name with his nose in a book; the box the weather's read from; tulips
    p.box(54, 0, 35, 64, 0, 46, 'turf'); p.box(54, 0, 41, 56, 0, 41, 'flagstone'); o(58, 1, 41, 'plinth', 'west'); p.whole(58, 2, 41, 'statue', 'west')
    for x, z in ((57, 39), (57, 40), (57, 42), (57, 43), (58, 39), (58, 43), (59, 39), (59, 40), (59, 42), (59, 43), (59, 41), (58, 40), (58, 42)): o(x, 1, z, 'tulips', SIDES[(x + z) % 4])
    o(62, 1, 38, 'weather_legs', 'north'); o(62, 2, 38, 'weather', 'north'); p.set(62, 0, 39, 'flagstone'); p.set(62, 0, 40, 'flagstone'); p.set(63, 1, 45, 'niwaki'); p.set(55, 1, 45, 'azalea'); p.set(56, 1, 46, 'shrub'); p.set(64, 1, 36, 'azalea'); p.set(61, 1, 45, 'shrub'); p.set(55, 1, 37, 'shrub')
    for x in range(54, 65): x in (59, 60) or p.set(x, 1, 35, 'hedge')
    o(52, 1, 40, 'notice', 'west'); p.box(51, 1, 43, 51, 4, 43, 'timber_steel'); o(51, 5, 43, 'clock_two')
    # the pond: an edge of rock, stones across it that everybody crosses by, a sign that nobody reads
    for x in range(65, 75):
        for z in range(35, 47): p.set(x, 0, z, 'turf')
    wet = {(x, z) for x in range(66, 75) for z in range(37, 46) if ((x - 70) / 4.6) ** 2 + ((z - 41) / 4.2) ** 2 < 1}
    for x, z in wet: p.set(x, 0, z, 'water')
    for x, z in sorted({(x + a, z + b) for x, z in wet for a in (-1, 0, 1) for b in (-1, 0, 1)} - wet):
        p.set(x, 0, z, 'rock'); k = H(x, z, 71)
        if x not in (69, 70, 71): p.set(x, 1, z, *(('rock_slab', 'north', 'bottom') if k < .45 else ('shrub',) if k < .56 else ('fern',) if k < .7 else ('azalea',) if k < .76 else (None,)))
    for x, z in ((70, 44), (69, 42), (71, 40), (70, 38)): p.set(x, 0, z, 'rock'); p.set(x, 1, z, 'step_stone')
    for i, (x, z) in enumerate(((68, 39), (72, 42), (67, 41), (72, 38), (71, 43), (68, 43))): o(x, 1, z, 'lily' if i % 2 else 'carp', SIDES[i % 4])
    p.set(73, 0, 40, 'rock'); o(73, 1, 40, 'turtle', 'west'); o(70, 1, 35, 'sign_pond'); p.set(66, 1, 46, 'toro')
    # the camphor: a trunk two by two, a ring of benches, and out along one bough the rope that somebody tied
    p.box(76, 0, 49, 84, 0, 57, 'turf'); p.box(80, 1, 52, 81, 9, 53, 'bark')
    for x, z, n in ((80, 50, 'north'), (81, 50, 'north'), (80, 55, 'south'), (81, 55, 'south'), (78, 52, 'west'), (78, 53, 'west'), (83, 52, 'east'), (83, 53, 'east')): p.set(x, 1, z, 'bench', n)
    for i, (dx, dz, dy, r) in enumerate(((-3, -2, 2, 3.4), (3, 1, 1, 3.2), (0, 4, 2, 3.2), (1, -4, 1, 3), (0, 0, 4, 3.6), (4, -3, 3, 2.6), (-4, 3, 3, 2.8))):
        for k in range(1, 4): p.set(80 + dx * k // 3, 9 + dy * k // 3, 52 + dz * k // 3, 'bark')
        p.blob(80 + dx, 10 + dy, 52 + dz, r, 'leaf_deep', .65, 90 + i, .05)
    p.box(74, 9, 52, 79, 9, 52, 'bark'); p.box(74, 5, 52, 74, 8, 52, 'line_rope', 'y'); o(74, 4, 52, 'ropeend', 'y')
    p.box(60, 1, 72, 60, 1, 72, None); [p.set(x, 1, 72, 'planter') for x in (53, 67, 69, 71)]
    for x, z, f in ((54, 70, 'south'), (75, 47, 'west'), (77, 62, 'west')): p.box(x, 1, z, x, 3, z, 'pole'); p.set(x, 4, z, 'street_lamp', f)

def field(p):
    """What's kept at the side of a playing field: somewhere to wash, bars to turn over, hurdles left out, tyres to drag."""
    o = p.own
    p.box(77, 0, 35, 77, 0, 48, 'paving'); p.owns(83, 1, 37, 86, 1, 37, 'brick'); [p.set(x, 2, 37, 'coping', 'east') for x in range(83, 87)]; [o(x, 1, 36, 'taps') for x in range(83, 87)]; [o(x, 0, 35, 'pooldeck') for x in range(83, 87)]
    for z, h in ((41, 2), (44, 3), (47, 4), (50, 4)): p.box(86, 1, z, 86, h, z, 'timber_steel')
    for a, y in ((42, 2), (45, 3), (48, 4)): p.box(86, y, a, 86, y, a + 1, 'bar_steel', 'z')
    p.owns(85, 0, 41, 87, 0, 50, 'sand')
    for z in (56, 60, 64, 68): [o(x, 1, z, 'hurdle') for x in (85, 86, 87)]
    o(84, 1, 38, 'bats', 'south'); o(85, 1, 38, 'rakes', 'south'); o(83, 1, 40, 'liner'); o(83, 1, 41, 'chalk'); p.set(83, 1, 46, 'tyres'); p.set(83, 1, 47, 'tyres'); p.set(84, 1, 59, 'tyres'); p.set(83, 1, 60, 'crate_y')
    for z in (16, 43, 61): o(87, 3, z, 'sign_fly', 'west')
    p.set(87, 12, 37, 'play_zip', 'west'); p.box(40, 1, 37, 40, 5, 37, 'timber_steel'); p.set(40, 6, 37, 'play_zip', 'west') # (sports day's flag line: a pulley at the net, a pulley by the covered way)

def behind(p):
    """Behind the gym. Nobody's burnt anything here since 1997, and nobody comes here by accident."""
    o = p.own
    p.owns(1, 0, 50, 7, 0, 59, 'yard_scorched'); p.owns(2, 1, 54, 4, 3, 56, 'firebrick'); o(4, 1, 55, 'kiln', 'east'); o(4, 2, 55, 'kiln', 'east'); p.owns(2, 4, 54, 4, 4, 56, 'firebrick_slab', half='bottom'); p.own(3, 4, 55, 'firebrick'); p.owns(3, 5, 55, 3, 9, 55, 'flue'); o(3, 10, 55, 'flue_cap'); o(5, 2, 56, 'sign_noburn', 'east')
    p.set(5, 1, 53, 'trash', 'east'); p.set(3, 1, 57, 'trash'); p.set(2, 1, 58, 'drum'); p.set(1, 1, 57, 'crate_stack'); o(1, 1, 52, 'brooms', 'east')
    # last year's desks: three high against the wall, and lower toward the yard
    for x in range(1, 5):
        for z in range(42, 50):
            h = max(0, (3, 3, 2, 1)[x - 1] - (z in (42, 49)) - (z == 49 and x > 2) - (H(x, z, 81) < .16))
            for y in range(1, h + 1): o(x, y, z, ('desk_stack' if y < h else ('desk', 'chair_up', 'desk', 'desk_stack')[int(4 * H(x, z, y))]), SIDES[int(4 * H(x, y, z))])
    # things to sit on round the edge, for those who only came to look
    for x, z, n, f in ((27, 45, 'crate_stack', 'west'), (28, 46, 'crate_y_stack', 'west'), (28, 50, 'bench', 'west'), (28, 51, 'bench', 'west'), (12, 59, 'crate_stack', 'north'), (21, 59, 'bench', 'north'), (22, 59, 'bench', 'north'), (9, 59, 'tyres', 'north')): p.set(x, 1, z, n, f)
    o(10, 1, 59, 'tobi'); o(15, 1, 59, 'chair'); o(16, 1, 59, 'chair'); o(17, 1, 59, 'sign_tag_b'); o(1, 2, 51, 'sign_tag_a', 'east'); p.set(27, 1, 57, 'skip', 'west')
    p.tree(28, 54, 7, 3, 'leaf_green', 70); p.set(13, 4, 38, 'walllamp', 'south'); p.set(19, 4, 38, 'walllamp', 'south'); p.box(29, 1, 42, 29, 5, 42, 'timber_steel'); o(29, 6, 42, 'floodlight', 'west')

def grounds():
    p = Grounds('school_grounds'); p.real = True
    ground(p); front(p); sheds(p); gym(p); walkway(p); pool(p); stand(p)
    p.put(kyudo(), 23, 0, Z, 3)
    p.box(0, 1, 1, 0, 3, Z, 'garden_wall'); p.box(0, 4, 1, 0, 4, Z, 'coping')
    in_gym(p); in_pool(p); courtyard(p); field(p); behind(p)
    for i, (x, z) in enumerate(((5, 3), (13, 3), (21, 3), (29, 3), (61, 4), (69, 4), (77, 4), (39, 9), (39, 17), (39, 31), (39, 46), (39, 55), (39, 64), (51, 13), (51, 21), (51, 47), (51, 56), (51, 65))): p.tree(x, z, 5 + i % 2, 3, seed=11 * i)
    avenue(p)
    return p

if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = grounds(); st = (45, 1, -3)
    p.check((0, 4, 8), [(22, 3, 24), (52, 2, 5), (58, 2, 27), (72, 2, 27)], [])
    p.save()
    v = [('gym', (33.5, 6.7, 33.5), (12, 4, 22), 80, False), ('stage', (29, 2.7, 25), (8, 4.4, 24.6), 66, False), ('avenue', (45.4, 2.7, 1.6), (45, 2.6, 30), 74, False), ('pool', (56, 9, 29.5), (70, 4.4, 14), 72, False), ('court', (62.5, 4.2, 72.4), (68, 2, 44), 78, False), ('behind', (24.5, 4.6, 57.5), (5, 1.8, 47), 74, False), ('kyudo', (24.6, 3.9, 66), (6, 2, 66.6), 70, False), ('store', (12.6, 2.7, 15.2), (5, 1.8, 14.4), 80, False), ('stand', (87.4, 2.6, 34), (80, 3.6, 14), 74, False), ('a_above', (100, 62, -44), (44, 0, 34), 52, False), ('a_back', (-14, 52, 112), (42, 2, 36), 54, False), ('a_gate', (45, 2.6, -14), (45, 4, 20), 70, False), ('a_gym', (34.4, 6.6, 34.4), (12, 4, 22), 80, False)]
    only = sys.argv[2:]; v = [j for j in v if not only or j[0] in only]
    with cf.ThreadPoolExecutor(3) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (900, 600), j[4]), v))
