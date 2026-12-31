"""Kizuna Academy, the special rooms: everything a school keeps away from its classrooms. Two blocks round a court (x along the front, z back from it).
West (x 1..19): the sick bay and the kitchen, over them the science lab and the computers, over those the studio and the music room, which stands up through the roof.
East (x 41..58): five clubs that have run out of room, along one corridor; over them the library, two storeys high, a loft at the back of it, and on its roof the old observatory.
Between them the stair tower (x 19..25) with the clock on it, a glazed corridor on legs with a glass roof (x 26..40), the broadcasting booth stood on one end of that.
The front (z 0) gives onto the school's own ground: no street here. People come in at the front of the court, by the doors at x 16..18 and x 48..51, and round the back (z 21..25)."""
from plan import Plan, TURN, STEP
import kit
F = (0, 4, 8, 12) # the floors: feet are one over
class Wing(Plan):
    def set(self, x, y, z, n, f='north', half=None): super().set(x, y, z, 'schoolwing' + n if n and n[0] == '_' else n, f, half) # ('_lab' is schoolwing_lab)
    def big(self, name, x, y, z, f='north'):
        """A thing cut along the blocks it stands in (kits: cutup), its first block at x y z."""
        for n in kit.BLOCKS:
            if n.startswith(f'schoolwing_{name}_') and (c := n.rsplit('_', 1)[1]).isdigit() and len(c) == 3:
                i, j, k = map(int, c)
                for _ in range(TURN[f]): i, k = -k, i
                self.set(x + i, y + j, z + k, n, f)
    def each(self, n, cs, f='north'): [self.set(*c[:3], n, c[3] if len(c) > 3 else f) for c in cs]
    def ribbon(self, lo, hi, y0, y1, at, f): [self.win(a, y0, a + 1, y1, at, f) for a in range(lo, hi, 2)]
    def paned(self, x, y, z, f, high=3):
        """Fixed glass, floor to head."""
        for i in range(high): self.set(x, y + i, z, 'shop_glass_foot' if i == 0 else 'shop_glass_top' if i == high - 1 else 'shop_glass', f)
    def way(self, x, y, z, f, n='slide_glass', side='left'): self.box(x, y, z, x, y + 2, z, None); self.door(x, y, z, n, f, side); self.set(x, y + 2, z, 'shop_glass_top' if n == 'slide_glass' else '_inwin_top', f)

def shell(p):
    """Walls, floors, stairs, glass and roofs: what stands before anyone's moved in."""
    p.real = True; p.box(0, 0, 0, 59, 0, 25, 'paving')
    # west: thirteen by ten and thirteen by eleven to a floor, a corridor three wide down the court side
    p.walls(1, 1, 1, 19, 11, 24, '_wall')
    for y in F: p.box(2, y, 2, 18, y, 23, '_lino' if y < 12 else '_roof'); y and p.walls(1, y, 1, 19, y, 24, '_band')
    for y, a, b in ((0, '_parquet', '_kitchen'), (4, '_lino', '_carpet'), (8, '_studio', '_parquet')): p.box(2, y, 2, 14, y, 11, a); p.box(2, y, 13, 14, y, 23, b)
    for y in F[:3]:
        k = '_dado_mint' if y == 0 else '_dado'
        p.box(2, y + 1, 12, 14, y + 1, 12, k); p.box(2, y + 2, 12, 14, y + 3, 12, 'plaster_cream'); p.box(15, y + 1, 2, 15, y + 1, 23, k); p.box(15, y + 2, 2, 15, y + 3, 23, 'plaster_cream')
        for z in (4, 10, 14, 22): p.way(15, y + 1, z, 'east', '_door', 'left' if z in (4, 14) else 'right')
        for z in (*range(6, 9), *range(16, 21)): p.set(15, y + 3, z, '_inwin_top', 'east'); y != 8 and p.set(15, y + 2, z, '_inwin', 'east')
        # (ribbons of window: down the west side, and all along the court)
        for a, b in ((3, 10), (14, 21)): p.ribbon(a, b, y + 2, y + 3, 1, 'west') if (y, a) != (8, 14) else p.ribbon(14, 19, 10, 11, 1, 'west')
        p.ribbon(2, 15, y + 2, y + 3, 19, 'east')
        for x in (4, 10): p.win(x, y + 2, x + 1, y + 3, 24, 'south') if y < 8 else None
        p.win(16, y + 2, 17, y + 3, 24, 'south')
    for a in (3, 5, 10, 12): p.win(a, 2, a + 1, 3, 1); p.win(a, 9, a + 1, 11, 1)
    for a in (16,): p.win(a, 6, a + 1, 7, 1); p.win(a, 10, a + 1, 11, 1)
    p.box(16, 1, 1, 18, 3, 1, None); [p.way(x, 1, 1, 'north', side='left' if x < 18 else 'right') for x in (16, 17, 18)]
    # the music room, stood up through the roof
    p.box(2, 12, 13, 14, 12, 23, None); p.walls(1, 12, 12, 15, 14, 24, '_wall'); p.walls(1, 15, 12, 15, 15, 24, '_band'); p.box(2, 15, 13, 14, 15, 23, '_roof'); p.box(2, 9, 12, 14, 11, 12, '_perf'); p.box(15, 10, 13, 15, 10, 23, '_perf')
    for z in (14, 22): p.way(15, 9, z, 'east', '_door', 'left' if z == 14 else 'right')
    # the stair tower: a way through on each floor, two flights back to back behind it
    p.box(19, 1, 16, 25, 16, 24, '_wall'); p.box(20, 1, 17, 24, 16, 23, None); p.box(19, 17, 16, 25, 17, 24, '_band'); p.box(20, 0, 17, 24, 0, 23, '_lino')
    for y in F: y and (p.walls(19, y, 16, 25, y, 24, '_band'), p.box(20, y, 17, 24, y, 19, '_lino')); p.box(19, y + 1, 17, 19, y + 3, 19, None)
    for y in F[:3]:
        p.box(22, y + 1, 20, 22, y + 5, 21, '_dado' if y else '_dado_mint'); p.box(20, y + 2, 22, 24, y + 2, 23, '_tread')
        for x in (20, 21): p.set(x, y + 1, 20, '_tread_stairs', 'south', 'bottom'); p.set(x, y + 2, 21, '_tread_stairs', 'south', 'bottom')
        for x in (23, 24): p.set(x, y + 3, 21, '_tread_stairs', 'north', 'bottom'); p.set(x, y + 4, 20, '_tread_stairs', 'north', 'bottom')
        p.each('_handrail', ((20, y + 2, 20, 'south'), (20, y + 3, 21, 'south'))); p.each('_handrail', ((24, y + 4, 21), (24, y + 5, 20)))
        for x in (20, 23): p.win(x, y + 4, x + 1, y + 5, 24, 'south')
        p.set(20, y + 5, 23, 'strip_light', 'east'); p.set(23, y + 5, 23, 'strip_light', 'east'); p.set(22, y + 3, 18, 'strip_light', 'east')
        if y: p.win(21, y + 2, 22, y + 3, 16)
    p.box(20, 1, 21, 21, 1, 21, '_tread'); p.box(23, 1, 20, 24, 2, 20, 'plaster_cream'); p.box(23, 1, 21, 24, 2, 21, 'plaster_cream'); p.box(20, 1, 22, 24, 1, 23, 'plaster_cream'); p.box(23, 3, 20, 24, 3, 20, 'plaster_cream')
    p.box(20, 1, 16, 23, 3, 16, None); [p.way(x, 1, 16, 'north', side='left' if x == 21 else 'right') for x in (21, 22)]; [p.paned(x, 1, 16, 'north') for x in (20, 23)]
    p.box(19, 13, 17, 19, 15, 19, '_wall'); p.box(19, 13, 18, 19, 14, 18, None); p.door(19, 13, 18, 'steeldoor', 'west'); [p.set(x, 13, 20, 'rail_steel', 'south') for x in (20, 21)]; p.set(22, 16, 18, 'strip_light', 'east'); p.box(22, 13, 20, 22, 13, 21, '_dado')
    # the glazed corridor, on legs; the booth on the near end of it, glass over the rest
    p.box(26, 4, 16, 40, 4, 20, '_band'); p.box(26, 4, 17, 40, 4, 19, '_lino'); p.box(26, 5, 16, 40, 7, 16, '_wall'); p.box(26, 5, 20, 40, 7, 20, '_wall'); p.box(25, 5, 17, 25, 7, 19, None); p.box(41, 5, 17, 41, 7, 19, None)
    for z in (16, 20): p.ribbon(27, 40, 6, 7, z, 'north' if z == 16 else 'south'); p.box(26, 8, z, 40, 8, z, '_band'); [p.box(x, 1, z, x, 3, z, 'concrete') for x in (31, 36)]
    p.box(26, 8, 17, 30, 8, 19, '_carpet'); [p.set(x, 8, z, '_pane') for x in range(31, 41) for z in (17, 18, 19)]
    p.box(26, 9, 16, 30, 11, 20, '_wall'); p.box(26, 9, 17, 29, 11, 19, None); p.box(26, 12, 16, 30, 12, 20, '_band'); p.box(26, 12, 17, 29, 12, 19, '_roof')
    p.win(27, 10, 28, 11, 16); p.win(27, 10, 28, 11, 20, 'south'); p.win(18, 10, 19, 11, 30, 'east'); p.way(25, 9, 18, 'west', '_door')
    p.way(25, 1, 18, 'east'); [p.paned(25, 1, z, 'east') for z in (17, 19)]
    # east: the clubs' corridor four wide between rooms five wide; the library over it
    p.walls(41, 1, 1, 58, 11, 24, '_wall'); p.box(42, 0, 2, 57, 0, 23, '_lino')
    for y in (4, 8, 12): p.walls(41, y, 1, 58, y, 24, '_band')
    p.box(42, 4, 2, 57, 4, 23, '_parquet'); p.box(42, 8, 17, 57, 8, 23, '_parquet'); p.box(55, 8, 2, 57, 8, 16, '_parquet'); p.box(42, 12, 2, 57, 12, 23, '_roof')
    for a in (43, 48, 53):
        for y in (5, 9): p.win(a, y, a + 3, y + 2, 1)
        if a != 48: p.win(a, 1, a + 3, 3, 1)
    for x in (42, 47, 52, 57): p.box(x, 1, 0, x, 11, 0, '_wall')
    p.box(41, 12, 0, 58, 12, 0, '_band'); p.box(43, 8, 0, 56, 8, 0, '_ledge'); p.box(43, 4, 0, 56, 4, 0, '_ledge'); [p.set(x, y, 0, '_wall') for x in (47, 52) for y in (4, 8)]
    p.box(48, 1, 1, 51, 3, 1, None); [p.way(x, 1, 1, 'north', side='left' if x == 49 else 'right') for x in (49, 50)]; [p.paned(x, 1, 1, 'north') for x in (48, 51)]
    p.box(49, 1, 24, 50, 3, 24, None); [p.way(x, 1, 24, 'south', side='left' if x == 50 else 'right') for x in (49, 50)]
    for x in (47, 52): p.box(x, 1, 2, x, 1, 23, '_dado'); p.box(x, 2, 2, x, 3, 23, 'plaster_cream')
    for a, b, zs in ((42, 46, (9, 15)), (53, 57, (9, 15))): [(p.box(a, 1, z, b, 1, z, '_dado'), p.box(a, 2, z, b, 3, z, 'plaster_cream')) for z in zs]
    p.box(47, 1, 17, 47, 3, 19, None)
    for x, z, n, f in ((47, 6, '_clubdoor', 'east'), (47, 12, 'shoji_door', 'east'), (52, 6, '_clubdoor', 'west'), (52, 14, '_clubdoor', 'west'), (52, 18, '_clubdoor', 'west')): p.way(x, 1, z, f, n)
    for z in (17, 18, 19):
        for y in (1, 5, 9): p.way(41, y, z, 'west') if z == 18 else (p.box(41, y, z, 41, y + 2, z, None), p.paned(41, y, z, 'west'))
    p.win(3, 2, 4, 3, 41, 'west'); p.win(5, 2, 6, 3, 41, 'west'); p.win(11, 2, 12, 3, 41, 'west'); p.win(3, 2, 4, 3, 58, 'east'); p.win(6, 2, 7, 3, 58, 'east')
    for a in (3, 6, 11, 20): p.win(a, 10, a + 1, 11, 58, 'east')
    for a in (43, 46, 53, 55): p.win(a, 10, a + 1, 11, 24, 'south')
    for a in (43, 46): p.win(a, 6, a + 1, 7, 24, 'south')
    p.win(43, 2, 44, 3, 24, 'south')
    # the loft's stair, up the middle between two stacks
    for x in (49, 50): p.stair(x, 5, 13, 'south', 4, '_stage', '_stage')
    # up the outside of it: steel, from the back yard to the roof, with a door at each floor
    for y in F[:3]:
        p.set(38, y + 1, 22, 'grate_step', 'west'); p.set(37, y + 2, 22, 'grate_step', 'west'); p.box(35, y + 2, 22, 36, y + 2, 23, 'grate'); p.set(37, y + 3, 23, 'grate_step', 'east'); p.set(38, y + 4, 23, 'grate_step', 'east'); p.box(39, y + 4, 22, 40, y + 4, 23, 'grate')
        p.set(35, y + 3, 22, 'rail_steel_corner', 'south'); p.set(35, y + 3, 23, 'rail_steel_corner', 'east'); p.set(36, y + 3, 22, 'rail_steel', 'south'); p.set(36, y + 3, 23, 'rail_steel', 'north')
        [(p.set(x, y + 5, 22, 'rail_steel', 'south'), p.set(x, y + 5, 23, 'rail_steel', 'north')) for x in (39, 40)]; y < 8 and p.door(41, y + 5, 22, 'steeldoor', 'west')
    for x in (35, 40):
        for z in (22, 23): [p.set(x, y, z, 'timber_steel') for y in range(1, 12) if (x, y, z) not in p.at]
    # the observatory: a drum one high, the dome on it, a slit left open to the north
    p.box(47, 12, 15, 52, 12, 20, '_carpet')
    for n in [n for n in kit.BLOCKS if n.startswith('schoolwing_dome_')]:
        i, j, k = map(int, n[-3:])
        for x, z, f in ((50 + i, 18 + k, 'north'), (49 - k, 18 + i, 'east'), (49 - i, 17 - k, 'south'), (50 + k, 17 - i, 'west')):
            if not (x in (49, 50) and z < 18): p.set(x, 14 + j, z, n, f)
            if j == 0: p.set(x, 13, z, n, f)
    return p
def west(p):
    """The sick bay, the kitchen, the lab, the computers, the studio, the music room, and the corridors past them."""
    # -- sick bay: three beds, their curtains on rails you could swing along; a stove with the kettle on
    for x in (4, 7, 10): p.set(x, 1, 10, '_bed'); p.set(x, 1, 11, '_bed_head')
    p.box(2, 3, 8, 12, 3, 8, 'bar_steel', 'x'); [p.box(x, 3, 9, x, 3, 11, 'bar_steel', 'z') for x in (5, 8, 11)]
    p.each('_drape', ((5, 1, 10, 'east'), (5, 1, 11, 'east'), (8, 1, 10, 'east'), (8, 1, 11, 'east'), (8, 1, 9, 'east'), (11, 1, 11, 'east'), (6, 1, 8), (7, 1, 8), (3, 1, 8), (11, 1, 8)))
    p.set(14, 1, 6, 'desk', 'west'); p.set(13, 1, 6, '_pcchair', 'east'); p.set(12, 1, 7, '_stool'); p.each('_medcab', ((14, 1, 7), (14, 1, 8), (14, 1, 2)), 'west'); p.set(14, 2, 6, '_quiet', 'west')
    p.set(8, 1, 2, '_stadiometer', 'south'); p.set(9, 2, 2, '_eyechart', 'south'); p.set(9, 1, 2, '_scale', 'south'); p.set(5, 1, 4, '_oilstove', 'south'); p.each('sofa', ((2, 1, 4), (2, 1, 5)), 'east'); p.set(2, 1, 6, 'plant_1'); p.set(12, 1, 2, '_washbowl', 'south'); p.set(11, 1, 2, 'fridge_home', 'south'); p.set(2, 1, 2, 'plant_2'); p.set(3, 1, 2, 'bookcase', 'south'); p.set(2, 1, 11, 'basin', 'north'); p.set(13, 1, 11, 'wardrobe')
    p.each('strip_light', ((4, 3, 5), (8, 3, 5), (12, 3, 5), (6, 3, 10), (9, 3, 10), (3, 3, 10), (13, 3, 10)))
    # -- the kitchen: a bench to show it on under a tipped mirror, four to do it on, pans over them
    p.set(5, 2, 13, '_board_cook', 'south'); p.row(6, 1, 15, '_cook_board _cook _cook_sink'); p.set(7, 3, 15, '_teachmirror', 'south')
    for x in (5, 9):
        for z in (18, 21): p.set(x, 1, z, '_cook' if x == 5 else '_cook_board'); p.set(x + 1, 1, z, '_cook_sink'); p.set(x, 1, z + 1, '_cook_board' if x == 5 else '_cook', 'south'); p.set(x + 1, 1, z + 1, '_cook', 'south'); p.set(x, 3, z, '_pots'); p.set(x + 1, 3, z, '_pots')
    p.each('_stool', ((4, 1, 18), (4, 1, 19), (7, 1, 18), (7, 1, 19), (8, 1, 18), (8, 1, 19), (11, 1, 18), (11, 1, 19), (4, 1, 21), (4, 1, 22), (7, 1, 22), (8, 1, 21), (11, 1, 21), (11, 1, 22), (3, 1, 15), (3, 1, 17), (3, 1, 20)))
    p.each('_sewing', ((2, 1, 15), (2, 1, 17), (2, 1, 20)), 'east'); p.set(2, 1, 16, 'bookcase', 'east'); p.set(2, 1, 18, 'mannequin', 'east'); p.set(2, 1, 13, 'plant_1'); p.set(2, 1, 21, 'wardrobe', 'east')
    p.each('_crockery', ((14, 1, 16), (14, 1, 17), (14, 1, 19), (14, 1, 20)), 'west'); p.set(14, 1, 18, 'sink', 'west'); p.set(14, 2, 18, '_quiet', 'west'); p.set(12, 2, 13, '_aprons', 'south'); p.set(10, 1, 13, 'shelf', 'south'); p.set(9, 1, 13, 'crate_y_stack', 'south'); p.set(11, 1, 13, 'bin', 'south')
    p.row(8, 1, 23, 'kitchen kitchen fridge_home fridge_home'); p.set(8, 2, 23, '_teaset'); p.set(9, 2, 23, 'trays'); p.set(2, 1, 23, 'crate_stack'); p.set(3, 1, 23, 'crate')
    p.each('strip_light', [(x, 3, z) for x in (4, 7, 12) for z in (14, 20, 23)]); p.set(8, 3, 17, 'strip_light', 'east')
    # -- the lab: a wall of glassware, black benches, planets on strings, and Old Bones-san by the board
    p.set(6, 6, 2, '_board_sci', 'south'); p.set(10, 6, 2, '_periodic', 'south'); p.row(5, 5, 4, '_lab_glass _lab _lab_burner _lab_sink'); p.set(13, 5, 2, '_skeleton', 'south'); p.set(12, 5, 2, '_torso', 'south'); p.set(3, 5, 2, '_fume', 'south'); p.set(3, 7, 2, '_duct_up', 'south')
    for x in (4, 9):
        for z, r in ((7, '_lab_sink _lab_burner _lab_glass'), (10, '_lab_glass _lab _lab_sink')):
            p.row(x, 5, z, r)
            for i in range(3): p.set(x + i, 5, z - 1, '_stool', 'south'); p.set(x + i, 5, z + 1, '_stool')
    p.each('_cabinet', ((14, 5, 6), (14, 5, 7), (14, 5, 8), (14, 5, 5)), 'west'); p.each('_cabinet_top', ((14, 7, 5), (14, 7, 7)), 'west'); p.set(2, 5, 9, '_fishtank', 'east'); p.set(2, 5, 8, 'parts', 'east'); p.set(2, 5, 7, 'bookcase', 'east'); p.set(2, 5, 6, 'parts', 'east'); p.set(2, 6, 6, '_globe', 'east'); p.set(2, 6, 7, 'plant_2'); p.set(2, 5, 11, '_brooms'); p.set(13, 5, 11, 'fridge_home'); p.set(8, 7, 9, '_planets')
    p.each('strip_light', [(x, 7, z) for x in (5, 10) for z in (4, 8, 11)]); p.set(13, 7, 6, 'strip_light'); p.set(8, 7, 5, 'strip_light', 'east')
    # -- the computers: four rows, all looking the one way
    p.set(6, 6, 13, '_board_white', 'south'); p.set(10, 5, 14, '_pc_2', 'north'); p.set(10, 5, 13, '_pcchair', 'south'); p.set(12, 5, 13, '_rack', 'south'); p.set(13, 5, 13, '_rack', 'south')
    for r, z in enumerate((16, 19, 22)):
        for i, x in enumerate((3, 4, 5, 6, 9, 10, 11, 12)): p.set(x, 5, z, '_pc_2' if (i * 3 + r) % 5 == 0 else '_pc', 'south'); p.set(x, 5, z + 1, '_pcchair', 'north')
    p.set(14, 5, 18, '_printer', 'west'); p.set(14, 5, 19, 'bookcase', 'west'); p.set(14, 6, 19, 'plant_1'); p.set(14, 5, 17, 'bin', 'west'); p.set(2, 5, 13, 'plant_2'); p.set(3, 6, 13, '_poster', 'south'); p.set(9, 6, 13, '_poster', 'south')
    for z in (13, 22): p.each('_linen', ((2, 6, z, 'east'),))
    p.each('strip_light', [(x, 7, z) for x in (4, 7, 11) for z in (15, 18, 21)])
    # -- the studio, in north light: easels round a still life, a row of plaster heads with nothing nice to say
    p.set(8, 9, 6, '_plinth')
    for x, z, k, f, (a, b, g) in ((6, 8, 0, 'south', (6, 9, 'north')), (9, 8, 2, 'south', (9, 9, 'north')), (5, 5, 1, 'west', (4, 5, 'east')), (11, 6, 0, 'east', (12, 6, 'west')), (7, 4, 2, 'north', (7, 3, 'south'))): p.set(x, 9, z, f'_easel_{k}', f); p.set(a, 9, b, '_stool', g)
    p.row(9, 9, 2, '_worktable _worktable_lino _worktable'); p.set(13, 9, 2, '_potwheel', 'south'); p.each('_stool', ((10, 9, 3), (11, 9, 3)), 'north'); p.each('_sinks', ((14, 9, 6), (14, 9, 7)), 'west'); p.set(14, 9, 8, '_drying', 'west'); p.set(14, 9, 5, '_canvases', 'west'); p.set(14, 9, 2, '_drying', 'west')
    for i, x in enumerate(range(3, 14)): p.set(x, 9, 11, 'bookcase' if x % 3 else 'parts'); x != 8 and p.set(x, 10, 11, '_head_' + 'abcbacbacab'[i])
    p.set(2, 9, 11, '_canvases'); p.set(2, 9, 10, 'crate_stack', 'east'); p.set(2, 9, 2, '_canvases', 'south'); p.set(3, 9, 2, 'crate_y', 'south'); p.each('strip_light', [(x, 11, z) for x in (4, 8, 12) for z in (4, 9)])
    # -- the music room: four steps up to the drums, five old gentlemen over the board, sound boards hung in the roof
    for i, z in enumerate((18, 20, 22)): p.box(2, 9, z, 14, 9 + i, z + 1, '_stage')
    for y, z in ((9, 17), (10, 19), (11, 21)): p.set(8, y, z, '_stage_slab', half='bottom'); p.set(14, y, z, '_stage_slab', half='bottom')
    p.set(14, 9, 17, None); p.box(14, 9, 18, 14, 11, 23, None); p.box(13, 9, 21, 14, 9, 23, None)
    p.set(5, 10, 13, '_board_music', 'south'); [p.set(x, 12, 13, f'_maestro_{i}', 'south') for i, x in enumerate((3, 5, 7, 9, 11))]; p.big('piano', 11, 9, 14, 'south'); p.set(12, 9, 14, '_pianostool', 'west'); p.set(6, 9, 14, '_podium'); p.set(6, 9, 15, '_musicstand')
    for x in (3, 4, 5, 6, 10, 11, 12): p.set(x, 9, 17, '_chair'); p.set(x, 10, 19, '_chair'); (x + 1) % 5 and p.set(x, 11, 21, '_chair'); p.set(x, 9, 16, '_musicstand', 'north') if x in (4, 11) else None
    p.set(3, 12, 23, '_timpani'); p.set(4, 12, 23, '_timpani'); p.set(6, 12, 23, '_marimba'); p.set(9, 12, 23, '_drumkit'); p.set(12, 12, 23, '_doublebass'); p.set(11, 12, 23, '_guitars')
    for z in (13, 23): p.set(2, 12 if z == 23 else 9, z, '_velvet', 'east'); p.set(2, 14 if z == 23 else 11, z, '_velvet', 'east')
    p.each('_cloud', [(x, 12, z) for x in (4, 7, 10) for z in (16, 18)]); p.each('_cloud', ((4, 13, 20), (10, 13, 20))); [p.box(x, y, z, x, 14, z, '_wires') for x, y, z in [(x, 13, z) for x in (4, 7, 10) for z in (16, 18)] + [(4, 14, 20), (10, 14, 20)]]
    for x in (6, 12): [p.set(x, 14, z, 'strip_light') for z in (14, 17, 20, 23)]
    # -- the corridors: shoes at the door, basins, lockers, somebody's sculpture
    for z in (2, 3, 4, 5): p.set(16, 1, z, '_shoebox', 'east'); p.set(16, 2, z, '_shoebox', 'east')
    p.each('_sunoko', ((17, 1, 2), (18, 1, 2), (17, 1, 3), (18, 1, 3))); p.set(18, 1, 4, '_umbrellas', 'west')
    p.each('_handsink', ((18, 1, 12), (18, 1, 13), (18, 5, 9), (18, 5, 10), (18, 9, 9), (18, 9, 10)), 'west'); p.each('_lockers', ((16, 1, 8), (16, 1, 7), (16, 5, 7), (16, 5, 8), (16, 9, 16), (16, 9, 17)), 'east'); p.each('_lockers_top', ((16, 3, 8), (16, 7, 7)), 'east'); p.each('_hydrant', ((16, 1, 12), (16, 5, 12), (16, 9, 12)), 'east'); p.set(16, 1, 23, '_brooms'); p.set(18, 1, 23, '_trophies'); p.set(17, 5, 23, 'bench'); p.set(18, 5, 23, 'plant_1'); p.set(16, 9, 23, '_canvases'); p.set(18, 9, 23, '_statue'); p.set(18, 10, 23, '_head_b'); p.set(16, 2, 18, '_notices', 'east'); p.set(16, 6, 18, '_poster', 'east'); p.set(16, 6, 6, '_poster', 'east'); p.set(16, 10, 7, '_poster', 'east'); p.set(17, 9, 2, 'bench', 'south'); p.set(18, 5, 2, 'plant_2')
    for y, a, b in ((1, 'nurse', 'cook'), (5, 'lab', 'pc'), (9, 'art', 'music')): p.set(16, y + 2, 11, '_name_' + a, 'east'); p.set(16, y + 2, 13, '_name_' + b, 'east'); p.each('strip_light', [(17, y + 2, z) for z in (3, 7, 11, 15, 19, 22)])
    # -- the booth: a desk to talk from, one to mix at, records, and a red light so nobody coughs
    p.set(27, 9, 17, '_mic', 'south'); p.set(28, 9, 17, '_mixer', 'south'); p.set(28, 9, 18, '_pcchair', 'north'); p.set(27, 9, 18, '_pcchair', 'north'); p.set(29, 9, 17, '_decks', 'south'); p.set(28, 9, 19, '_records'); p.set(27, 9, 19, '_records'); p.set(29, 9, 19, 'crate'); p.set(27, 11, 18, 'strip_light', 'east'); p.set(24, 11, 18, '_onair', 'west'); p.set(24, 11, 19, '_name_booth', 'west')
def east(p):
    """The clubs' corridor and their rooms, the library over them, the observatory over that."""
    # -- light music: purple curtains, everything as loud as it goes
    p.box(42, 0, 2, 46, 0, 8, '_carpet'); p.set(44, 1, 4, '_drumkit', 'south'); p.set(42, 1, 3, '_amp', 'east'); p.set(46, 1, 3, '_amp', 'west'); p.set(46, 1, 4, '_amp', 'west'); p.set(42, 1, 6, '_guitars', 'east'); p.set(45, 1, 6, '_musicstand', 'south'); p.set(42, 1, 8, 'sofa'); p.set(43, 1, 8, 'sofa'); p.set(45, 1, 8, 'crate_stack'); p.set(46, 1, 8, '_amp'); p.set(44, 2, 8, '_poster')
    p.each('_purple', ((43, 1, 2), (46, 1, 2))); p.each('strip_light', ((44, 3, 3), (44, 3, 7)))
    # -- tea: tatami, a scroll, a kettle that's always just gone off the boil
    p.box(42, 0, 10, 46, 0, 14, 'tatami'); p.set(44, 1, 12, '_kettle'); p.set(43, 1, 12, '_teaset', 'east'); p.each('cushion', ((44, 1, 11, 'south'), (44, 1, 13), (45, 1, 11, 'south'), (45, 1, 13))); p.set(43, 2, 14, 'scroll'); p.set(42, 1, 14, 'plant_2'); p.set(45, 1, 14, 'wardrobe'); p.set(42, 1, 10, 'bookcase', 'south'); p.set(44, 3, 12, 'lantern_white'); p.set(48, 3, 12, 'noren_home', 'east'); p.set(44, 3, 10, 'lantern_white')
    # -- the way in from the court: two machines with their backs to the wall, a bench, the cups
    p.set(44, 1, 23, 'vend'); p.set(45, 1, 23, 'vend_blue'); p.set(43, 1, 23, 'bin'); p.each('bench', ((42, 1, 21), (42, 1, 22)), 'east'); p.set(46, 1, 21, '_trophies', 'west'); p.set(46, 1, 22, '_trophies', 'west'); p.set(44, 2, 16, '_notices', 'south'); p.set(42, 1, 16, 'plant_1'); p.set(46, 1, 16, '_umbrellas', 'south'); p.each('strip_light', ((44, 3, 17), (44, 3, 21)))
    # -- kendo: a bare boarded floor, armour along the back
    p.box(53, 0, 2, 57, 0, 8, 'deck'); [p.set(x, 1, 8, '_bogu') for x in (54, 55, 56)]; p.set(53, 1, 8, '_shinai'); p.set(57, 1, 5, 'drum_taiko', 'west'); p.set(57, 1, 8, '_mats'); p.set(53, 2, 4, '_moto', 'east'); p.each('strip_light', ((55, 3, 3), (55, 3, 7)))
    # -- the occult: chalk on the floor, candles, a skull that came with the room
    p.set(56, 1, 11, '_seance'); p.set(54, 1, 12, '_circle'); p.each('cushion', ((55, 1, 11, 'east'), (56, 1, 12), (57, 1, 11, 'west'))); p.each('_purple', ((53, 1, 10, 'east'), (53, 1, 11, 'east'), (57, 1, 13, 'east'), (57, 1, 14, 'east'))); p.set(53, 1, 12, '_skull', 'east'); p.set(55, 1, 14, '_case_2'); p.set(56, 1, 14, '_case_0'); p.set(55, 2, 14, '_skull'); p.set(56, 2, 14, '_pile'); p.set(57, 1, 10, '_torso', 'south'); p.set(54, 3, 12, 'lantern'); p.set(56, 3, 13, 'lantern')
    # -- the mountaineers: a wall to climb, and where it's gone on up through the ceiling nobody's told the library
    for z in range(17, 24): p.box(57, 1, z, 57, 3, z, f'_holds_{z % 2}', 'west'); z % 3 == 0 and p.set(57, 2, z, '_holds_0', 'west')
    p.box(56, 4, 22, 57, 4, 23, None); p.box(57, 4, 22, 57, 4, 23, '_holds_1', 'west'); p.set(56, 1, 23, 'play_mat'); p.box(55, 1, 21, 56, 1, 22, 'play_mat'); p.set(54, 2, 16, '_coils', 'south'); p.set(53, 1, 23, '_packs'); p.set(54, 1, 23, '_packs'); p.set(53, 1, 21, 'bench', 'east'); p.set(56, 1, 16, '_lockers', 'south'); p.set(57, 1, 16, '_lockers', 'south'); p.each('strip_light', ((55, 3, 18), (54, 3, 21)))
    # -- the corridor itself: all that wouldn't go in. A boat, a paper daruma, amplifiers, gloves on a pole
    for z, n, f in ((7, '_shell_tip', 'north'), (8, '_shell_leg', 'north'), (9, '_shell', 'north'), (10, '_shell', 'north'), (11, '_shell_leg', 'north'), (12, '_shell_tip', 'south')): p.set(51, 1, z, n, f)
    p.set(49, 1, 15, '_daruma'); p.set(49, 2, 15, '_daruma_top'); p.set(48, 1, 4, '_amp', 'east'); p.set(48, 1, 3, 'crate_stack'); p.set(48, 1, 2, '_brooms', 'east'); p.each('_lockers', ((51, 1, 2), (51, 1, 3), (51, 1, 4)), 'west'); p.each('_lockers_top', ((51, 3, 3), (51, 3, 4)), 'west')
    for z in (5, 9, 13): p.box(48, 3, z, 51, 3, z, 'bar_bamboo', 'x')
    p.each('_kote', ((48, 2, 5), (51, 2, 5), (48, 2, 9), (51, 2, 13))); p.set(48, 2, 8, '_notices', 'east'); p.set(48, 1, 8, 'crate'); p.set(48, 1, 10, 'crate_y_stack', 'east'); p.set(51, 1, 16, '_packs', 'west'); p.set(51, 1, 20, '_mats'); p.set(51, 1, 21, '_mats'); p.set(51, 1, 22, 'play_mat'); p.set(48, 1, 21, 'pallet_load'); p.set(48, 1, 22, 'spool', 'east'); p.set(48, 1, 23, 'cone'); p.each('_oars', ((51, 1, 15),), 'west'); p.set(48, 2, 20, '_poster', 'east'); p.set(51, 1, 23, '_hydrant', 'west')
    for z, n, f in ((5, 'band', 'east'), (11, 'tea', 'east'), (7, 'kendo', 'west'), (15, 'occult', 'west'), (19, 'climb', 'west')): p.set(48 if f == 'east' else 51, 3, z, '_name_' + n, f)
    p.each('strip_light', [(x, 3, z) for x, z in ((49, 3), (50, 7), (49, 11), (50, 15), (49, 18), (50, 22))])
    # -- the library floor: two long tables under the windows, two tall stacks either side of the stair, and to the west a row of cases that's gone over like dominoes
    for x0 in (43, 51):
        for i in range(4):
            for z in (4, 5): p.set(x0 + i, 5, z, '_readtable_end' if i in (0, 3) else '_readtable', 'south' if i == 3 else 'north')
            (x0 + i) not in (45, 52) and p.set(x0 + i, 5, 3, '_readchair', 'south'); (x0 + i) != 44 and p.set(x0 + i, 5, 6, '_readchair')
        p.set(x0 + 1, 6, 4, '_readlamp'); p.set(x0 + 3, 6, 5, '_readlamp'); p.set(x0, 6, 5, '_openbook', 'south'); p.set(x0 + 2, 6, 4, '_openbook'); p.set(x0 + 2, 6, 5, '_pile')
    for x in (48, 51):
        for z in range(9, 17): [p.set(x, y, z, '_stack_end' if z == 9 else f'_stack_{(z + y * 2 + x) % 3}', 'east') for y in (5, 6, 7)]; p.set(x, 8, z, '_cornice', 'east') if z < 16 else None
    for x, z, n in ((47, 13, '_ladder_e'), (52, 11, '_ladder_w')): p.box(x, 6, z, x, 8, z, n, 'y'); p.set(x, 5, z, '_ladder_foot', 'west' if x == 47 else 'east')
    for x in (42, 43, 44):
        for y in (5, 6): p.set(x, y, 16, f'_stack_{(x + y) % 3}')
        p.set(x, 7, 16, '_cornice'); [(p.set(x, 5, z, '_lean'), p.set(x, 6, z, '_lean_top')) for z in (12, 14)]; p.set(x, 5, 9, '_flat'); p.set(x, 5, 10, '_flat')
    p.each('_spill', ((45, 5, 11), (43, 5, 8), (45, 5, 13, 'east'), (42, 5, 7, 'south'))); p.set(45, 5, 8, '_stand_shut'); p.set(45, 5, 15, '_pile'); p.set(45, 5, 16, '_trolley', 'east')
    for z in range(5, 17): p.set(57, 5, z, f'_case_{z % 3}', 'west'); p.set(57, 6, z, f'_case_{(z + 1) % 3}', 'west'); p.set(57, 7, z, f'_case_{(z + 2) % 3}', 'west')
    p.set(57, 5, 3, '_papers', 'west'); p.set(57, 5, 4, '_papers', 'west'); p.set(42, 5, 2, 'plant_1'); p.set(57, 5, 2, 'plant_2'); p.set(42, 7, 11, '_moto', 'east'); p.set(42, 5, 3, '_case_2', 'east'); p.set(42, 5, 4, '_case_0', 'east'); p.set(42, 5, 5, '_case_1', 'east'); p.set(42, 6, 4, '_globe', 'east'); p.set(42, 6, 5, 'plant_2'); p.set(54, 5, 9, '_armchair', 'east'); p.set(54, 5, 12, '_armchair', 'east'); p.set(54, 5, 15, '_trolley', 'east'); p.set(54, 5, 11, '_pile')
    for x in (45, 53):
        for z in (6, 11): p.set(x, 10, z, '_bigpendant'); p.set(x, 11, z, 'cord')
    p.set(49, 10, 8, '_bigpendant'); p.set(49, 11, 8, 'cord'); p.each('downlight', [(56, 7, z) for z in (3, 7, 11, 15)]); p.each('strip_light', [(56, 11, z) for z in (4, 9, 14)])
    # -- under the loft: the desk, the cards, and the closed stacks, shut (a chain, a notice), where the climbing wall comes out
    p.row(45, 5, 20, '_lending _lending _lending'); p.set(46, 6, 20, '_scanner'); p.set(45, 6, 20, '_openbook'); p.set(47, 6, 20, '_pile'); p.set(46, 5, 21, '_pcchair'); p.set(48, 5, 20, '_lending', 'east'); p.set(48, 5, 21, '_lending', 'east'); p.set(48, 6, 21, 'plant_1'); p.each('_case_1', ((44, 5, 23), (45, 5, 23))); p.set(46, 5, 23, 'desk'); p.set(47, 5, 23, '_cards'); p.set(48, 5, 23, '_brooms'); p.set(49, 5, 23, '_trolley'); p.set(50, 5, 22, '_trolley', 'west')
    p.box(51, 5, 18, 51, 5, 23, '_dado'); p.box(51, 6, 18, 51, 7, 23, 'plaster_cream'); p.box(51, 5, 18, 57, 5, 18, '_dado'); p.box(51, 6, 18, 57, 7, 18, 'plaster_cream'); p.box(54, 5, 18, 54, 6, 18, None); p.door(54, 5, 18, 'steeldoor'); p.set(54, 5, 17, 'barrier'); p.set(55, 7, 17, '_name_stacks'); p.row(52, 5, 17, '_cards _cards'); p.set(56, 5, 17, '_cards'); p.set(56, 6, 17, '_quiet'); p.set(57, 5, 17, 'plant_1')
    for z in (19, 21):
        for y in (5, 6): p.set(53, y, z, '_compact_end' if y == 5 else '_compact_plate'); p.set(54, y, z, '_compact'); p.set(55, y, z, '_compact')
    p.set(52, 5, 23, '_booklift', 'east'); p.box(52, 8, 23, 52, 8, 23, None); p.box(52, 6, 23, 52, 10, 23, 'line_chain', 'y'); p.set(52, 5, 21, '_pile'); p.set(57, 5, 19, '_pile'); p.set(57, 5, 20, 'crate_stack'); p.set(54, 5, 23, '_spill'); p.each('strip_light', ((54, 7, 20), (55, 7, 23, 'east'))); p.each('strip_light', ((43, 7, 18), (47, 7, 18), (46, 7, 22), (43, 7, 22), (50, 7, 20), (53, 7, 17, 'east'), (56, 7, 17, 'east')))
    # -- the loft: armchairs, a corner of tatami for the ones who fall asleep, the ladder to the roof
    [p.set(x, 9, 17, '_rail', 'south') for x in (*range(43, 49), 51, 52, 53, 54)]; [p.set(55, 9, z, '_rail', 'east') for z in range(2, 17)]
    p.box(44, 8, 20, 47, 8, 23, 'tatami'); p.set(45, 9, 21, 'kotatsu'); p.each('cushion', ((44, 9, 21, 'east'), (46, 9, 21, 'west'), (45, 9, 22))); p.set(47, 9, 22, '_pile'); p.each('_case_0', ((43, 9, 23), (47, 9, 23), (50, 9, 23), (53, 9, 23))); p.each('_case_2', ((48, 9, 23), (49, 9, 23), (54, 9, 23), (55, 9, 23))); p.set(48, 10, 23, '_globe'); p.set(54, 10, 23, 'plant_2'); p.set(56, 9, 23, '_case_1'); p.set(57, 9, 23, '_case_1'); p.set(57, 9, 22, '_case_2', 'west')
    p.each('_armchair', ((54, 9, 19, 'south'), (56, 9, 19, 'south'), (54, 9, 21), (56, 9, 8, 'west'), (56, 9, 13, 'west'))); p.set(55, 9, 20, 'table'); p.set(55, 10, 20, '_openbook')
    for z in (5, 8, 9, 10, 13, 14, 15, 16, 2, 3, 4): p.set(57, 9, z, f'_case_{(z * 2) % 3}', 'west'); z in (8, 9, 10, 13, 14, 15, 16) and p.set(57, 10, z, f'_case_{z % 3}', 'west')
    p.set(50, 12, 20, None); p.box(50, 9, 20, 50, 12, 20, '_ladder', 'y'); p.set(50, 13, 20, '_hatch'); p.each('strip_light', ((45, 11, 21), (49, 11, 21), (53, 11, 21), (44, 11, 18, 'east'), (48, 11, 18, 'east'), (53, 11, 18, 'east')))
    # -- inside the dome: the old refractor, a lamp with holes in it for stars, and whoever's skipping class
    p.set(49, 13, 17, '_telescope'); p.set(51, 13, 18, '_starlamp'); p.set(47, 13, 18, '_armchair', 'east'); p.set(48, 13, 20, '_pile'); p.set(52, 13, 17, 'cushion', 'west'); p.set(51, 13, 16, 'crate', 'north')
def outside(p):
    """The court, the back yard, the roofs, and what's on the walls."""
    return p
ST = (30, 1, 4); ROOMS = [(8, 2, 6), (8, 6, 6), (8, 11, 6), (8, 12, 15), (47, 6, 6)]
WALKS = [(8, 1, 6), (12, 1, 19), (8, 5, 6), (8, 5, 18), (8, 9, 8), (8, 9, 15), (17, 13, 8), (26, 9, 18), (49, 1, 12), (46, 5, 12), (45, 9, 19), (45, 13, 5)]
def build(): p = shell(Wing('school_wing')); west(p); east(p); outside(p); return p
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = build(); p.check((0, 2, 4, 6, 8, 10, 12), ROOMS, [(ST, b) for b in WALKS])
    v = [('a1', (-6, 13, -26), (30, 5, 10), 60, False), ('a2', (31, 2.6, -13), (30, 7, 10), 78, False), ('a3', (66, 24, 40), (30, 6, 12), 55, False)]
    with cf.ThreadPoolExecutor(3) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (900, 600), j[4]), v))
