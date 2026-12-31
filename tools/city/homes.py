"""Homes, each laid out by hand. Fronts face north (z below 0)."""
from plan import Plan
import kit

def lot(p, x0, x1, z0, z1, top='soil'):
    p.box(x0, 0, z0, x1, 0, z1, top)

def tiled_home():
    """The Hayashi house: cream walls and dark posts, a tiled skirt between the floors, a room behind paper and glass above; the garden's the front of it."""
    p = Plan('home_tiled'); p.real = True; W, D = 12, 8
    lot(p, -4, 16, -6, 11, 'gravel'); p.box(0, 0, 0, W, 0, D, 'deck')
    # ground floor: boards to the knee, plaster over, a post every third block, the beam along the top
    for y in range(1, 5):
        k = 'dado_plaster_cream' if y == 1 else 'cross_plaster_cream' if y == 4 else 'post_plaster_cream'; n = 'dado_plaster_cream' if y == 1 else 'beam_plaster_cream' if y == 4 else 'plaster_cream'
        for x in range(W + 1): p.set(x, y, 0, k if x % 3 == 0 else n); p.set(x, y, D, k if x % 4 == 0 else n, 'south')
        for z in range(1, D): p.set(0, y, z, k if z % 4 == 0 else n, 'west'); p.set(W, y, z, k if z % 4 == 0 else n, 'east')
    # the door, level with the path: a lattice slid half across, the hall lit behind; a little roof of its own, and the noren
    p.box(5, 1, 0, 8, 3, 0, None)
    for x in (5, 8): p.box(x, 1, 0, x, 3, 0, 'timber')
    for x in (6, 7): p.door(x, 1, 0, 'slide_wood', side='left' if x == 6 else 'right')
    p.row(6, 3, 0, 'timber_beam timber_beam')
    p.set(6, 3, -1, 'noren_home'); p.row(4, 4, -1, 'roof_eave_teal roof_eave_teal roof_eave_teal roof_eave_teal roof_eave_teal roof_eave_teal')
    for x in (4, 9): p.box(x, 1, -1, x, 3, -1, 'timber')
    p.box(5, 0, -2, 8, 0, -1, 'flagstone'); p.set(9, 2, -2, 'home_name_hayashi')
    # inside the hall
    p.box(1, 0, 1, W - 1, 0, D - 1, 'deck'); p.box(1, 0, 4, 6, 0, 7, 'tatami'); p.row(1, 1, 3, 'shoji_panel shoji_panel shoji_panel . fusuma_panel fusuma_panel fusuma_panel fusuma_panel fusuma_panel fusuma_panel fusuma_panel'); p.row(1, 2, 3, 'shoji_panel shoji_panel shoji_panel . fusuma_panel fusuma_panel fusuma_panel fusuma_panel fusuma_panel fusuma_panel fusuma_panel')
    p.box(1, 4, 1, W - 1, 4, D - 1, 'ceiling'); p.set(3, 1, 6, 'table')
    # -- living: tatami with a kotatsu; the kitchen on boards beyond it; the stairs up along the back
    p.set(3, 1, 6, None); p.set(3, 1, 5, 'kotatsu'); p.set(2, 1, 5, 'cushion'); p.set(4, 1, 5, 'cushion'); p.set(3, 1, 7, 'tv'); p.set(1, 1, 7, 'wardrobe'); p.set(5, 1, 7, 'bookcase'); p.set(3, 3, 5, 'lantern_white')
    p.set(9, 1, 2, 'shoes'); p.set(2, 1, 1, 'plant_1'); p.set(6, 3, 2, 'lantern_white'); p.set(4, 1, 3, None); p.set(4, 2, 3, None)
    for z, n in ((4, 'fridge_home'), (5, 'sink'), (6, 'stove')): p.set(11, 1, z, n, 'west')
    p.set(10, 1, 4, 'kitchen', 'south'); p.set(9, 3, 5, 'lantern_white')
    # a barred window by the garden, a wide one to the lane, a small one round each side
    p.win(2, 2, 3, 3, 0, glass='room', frame='brown'); p.win(10, 2, 11, 3, 0, frame='brown')
    for z in (2, 5): p.win(z, 2, z + 1, 3, 0, 'west', frame='brown'); p.win(z, 2, z + 1, 3, W, 'east', frame='brown')
    # the skirt
    p.box(0, 5, 0, W, 5, D, 'plaster_cream'); p.skirt(0, W, 0, D, 5, 'grey')
    # upstairs: posts and beams on the face of it, one long window with its rail, the air conditioner beside
    for y in range(6, 9):
        k, n = ('cross_plaster_cream', 'beam_plaster_cream') if y == 8 else ('post_plaster_cream', 'plaster_cream')
        for x in range(W + 1): p.set(x, y, 0, k if x in (0, 1, 4, 5, 8, 9, W) else n); p.set(x, y, D, k if x % 4 == 0 else n, 'south')
        for z in range(1, D): p.set(0, y, z, k if z == 4 else n, 'west'); p.set(W, y, z, k if z == 4 else n, 'east')
    p.win(2, 6, 3, 8, 0, frame='brown', glass='sky_c'); p.win(6, 6, 7, 8, 0, frame='brown'); p.win(10, 6, 11, 8, 0, frame='brown')
    for x in range(1, 12): p.set(x, 6, -1, 'rail_wood')
    p.set(13, 6, 4, 'aircon', 'east'); p.set(12, 6, -1, 'drain'); p.set(12, 7, -1, 'drain')
    p.win(2, 7, 3, 8, W, 'east', frame='brown'); [p.win(z, 7, z + 1, 8, 0, 'west', frame='brown') for z in (2, 5)]
    p.wins = [w for w in p.wins if not (w[0] == 6 and w[3] in (6, 10))]; p.box(6, 6, 0, 11, 7, 0, None); p.box(6, 8, 0, 11, 8, 0, 'beam_plaster_cream'); p.box(6, 6, 2, 11, 8, 2, 'plaster_cream')
    for x in (6, 7, 10, 11):
        for k, n in enumerate(('shop_glass_foot', 'shop_glass', 'shop_glass_top')): p.set(x, 6 + k, 2, n)
    for x in (8, 9): p.door(x, 6, 2, 'slide_glass', side='left' if x == 8 else 'right'); p.set(x, 8, 2, 'shop_glass_top')
    p.set(9, 8, 1, 'downlight'); p.set(6, 6, 1, 'plant_2'); p.set(11, 6, 1, 'chair', 'north')
    p.box(1, 5, 1, W - 1, 5, D - 1, 'deck'); p.box(1, 5, 1, 5, 5, 6, 'tatami'); p.box(1, 9, 0, W - 1, 9, D, 'wood_amber'); p.box(6, 4, 7, 10, 5, 7, None); p.stair(10, 1, 7, 'west', 5, 'deck', rail='right')
    # a hall between the two rooms, a wall and a door to each: the children's on the left, the big bed on the right with the balcony to itself
    p.box(7, 6, 6, 11, 8, 6, 'plaster_cream'); p.box(7, 6, 3, 7, 8, 5, 'plaster_cream'); p.door(7, 6, 4, 'homedoor', 'west'); p.door(5, 6, 4, 'shoji_door', 'east')
    for z in range(1, 7): p.box(5, 6, z, 5, 7, z, 'fusuma_panel' if z != 4 else None, 'east'); p.set(5, 8, z, 'plaster_cream')
    p.set(1, 6, 3, 'futon', 'south'); p.set(3, 6, 3, 'futon', 'south'); p.set(1, 6, 6, 'wardrobe'); p.set(2, 6, 6, 'wardrobe'); p.set(4, 6, 6, 'bookcase'); p.set(3, 8, 4, 'lantern_white')
    [(p.set(10, 6, z, 'home_bed', 'west'), p.set(11, 6, z, 'home_bed_head', 'west')) for z in (4, 5)]; p.set(8, 6, 5, 'wardrobe'); p.set(9, 8, 4, 'lantern_white'); p.set(6, 8, 4, 'downlight')
    p.gable(0, W, 0, D, 9, 'grey', over=2, wall='plaster_cream', side=2); p.set(9, 12, 5, 'aerial')
    # the garden: a cloud pine over stones and ferns on the left; pots by the step on the right; a low wall to the neighbour
    p.box(-3, 0, -5, 3, 0, -2, 'turf'); p.box(-3, 1, -5, -3, 1, -1, 'ishigaki_slab', half='bottom'); p.box(-2, 1, -5, 3, 1, -5, 'ishigaki_slab', half='bottom')
    p.set(0, 1, -3, 'niwaki'); p.set(-2, 1, -3, 'shrub'); p.set(-1, 1, -4, 'fern'); p.set(1, 1, -4, 'azalea'); p.set(2, 1, -3, 'shrub', 'east'); p.set(3, 1, -4, 'fern'); p.set(-2, 1, -4, 'azalea', 'south'); p.set(-1, 1, -2, 'hydrangea'); p.set(3, 1, -2, 'shrub', 'south'); p.set(2, 1, -4, 'rock_slab', half='bottom'); p.set(1, 1, -2, 'fern', 'east')
    for z in (-3, -4, -5): p.row(5, 1, z, 'step_stone . . step_stone' if z % 2 else '. step_stone step_stone')
    p.set(4, 1, -2, 'toro'); p.set(9, 1, -2, 'plant_1'); p.set(10, 1, -2, 'plant_2'); p.set(11, 1, -2, 'hydrangea'); p.set(10, 1, -3, 'plant_1', 'south'); p.set(12, 1, -2, 'plant_2', 'east'); p.set(12, 1, -4, 'bike', 'west'); p.set(10, 1, -1, 'meters')
    p.box(-4, 1, -1, -4, 2, 10, 'garden_wall'); p.box(-4, 3, -1, -4, 3, 10, 'coping', 'east')
    p.box(15, 1, 0, 15, 2, 10, 'garden_wall'); p.box(15, 3, 0, 15, 3, 10, 'coping', 'east'); p.box(14, 1, 3, 14, 1, 8, 'hedge', 'east')
    return p

def modern_home():
    """The Aoki house: three pale boxes set side by side, no two the same height or depth, bands of glass on the garden, and a strip of it running wild along the lane.
    Everything upstairs is on one floor: the study, the terrace over the kitchen, the bedroom, with glass doors between; a broad stair up to each end of it."""
    p = Plan('home_modern'); p.real = True; P = 'panel_cream'
    lot(p, -3, 21, -5, 12, 'gravel')
    p.walls(-1, 1, 0, 6, 8, 9, P); p.walls(7, 1, 2, 11, 4, 9, P); p.walls(12, 1, 3, 19, 5, 11, P); p.walls(12, 6, 4, 19, 9, 11, P)
    p.box(-1, 0, 0, 19, 0, 11, 'deck'); p.box(7, 0, 0, 11, 0, 1, 'gravel'); p.box(-1, 0, 10, 11, 0, 11, 'gravel'); p.box(12, 0, 0, 19, 0, 2, 'gravel')
    p.box(-1, 9, 0, 6, 9, 9, 'concrete_slab', half='bottom'); p.box(0, 9, 1, 5, 9, 8, 'concrete'); p.box(12, 6, 3, 19, 6, 3, 'concrete_slab', half='bottom'); p.box(12, 10, 4, 19, 10, 11, 'concrete_slab', half='bottom')
    # one long room downstairs through all three: the walls between are open to the beam. Over it, one floor
    p.box(6, 1, 3, 7, 3, 5, None); p.box(11, 1, 4, 12, 3, 8, None); p.set(12, 1, 3, None)
    p.box(0, 5, 1, 5, 5, 8, 'house_floor'); p.box(8, 4, 3, 10, 4, 8, P); p.box(7, 5, 2, 11, 5, 9, 'deck'); p.box(13, 5, 4, 18, 5, 10, 'house_floor')
    # glass on the garden, floor to beam: four panes to a floor, one lot right over the other, the same distance in from both ends
    p.win(1, 1, 4, 3, 0, frame='dark'); p.win(1, 6, 4, 8, 0, frame='dark'); p.win(14, 1, 17, 3, 3, frame='dark'); p.win(14, 6, 17, 8, 4, frame='dark'); p.win(4, 7, 5, 8, -1, 'west', frame='dark')
    for y, n in ((1, 'shop_glass_foot'), (2, 'shop_glass'), (3, 'shop_glass_top')): p.row(8, y, 2, [n] * 3)
    p.door(12, 1, 3, 'homedoor'); p.set(12, 3, 3, P); p.box(11, 4, 1, 19, 4, 2, 'metal_grey_slab', half='bottom')
    # the stair to the study: two wide up the west wall under the tall window, books built in beneath it, a rail on the room's side and round the opening
    p.box(0, 5, 1, 1, 5, 6, None); p.stair(0, 1, 2, 'south', 5, 'deck', under=P); p.stair(1, 1, 2, 'south', 5, 'deck', under=P, rail='left')
    for z, n in ((4, 1), (5, 2), (6, 3)): p.box(1, 1, z, 1, n, z, 'bookcase', 'east')
    p.box(2, 6, 1, 2, 6, 5, 'stair_guard', 'east'); p.set(0, 1, 8, 'wardrobe'); p.set(1, 1, 8, 'wardrobe')
    # and the one by the front door, up to the bedroom, cupboards under it
    p.box(17, 5, 5, 18, 5, 9, None); p.stair(18, 1, 5, 'south', 5, 'deck', under=P); p.stair(17, 1, 5, 'south', 5, 'deck', under=P, rail='right')
    p.set(17, 1, 7, 'shoes', 'west'); p.set(17, 2, 8, None); p.set(17, 1, 8, 'wardrobe', 'west'); p.set(17, 2, 9, None); p.set(17, 1, 9, 'wardrobe', 'west'); p.box(16, 6, 5, 16, 8, 10, P); p.door(16, 6, 10, 'homedoor', 'east')
    # downstairs: somewhere to sit by the books, the table, the kitchen along the back, the hall
    p.set(3, 1, 8, 'sofa'); p.set(4, 1, 8, 'sofa'); p.set(3, 1, 5, 'kotatsu'); p.set(4, 1, 5, 'cushion'); p.set(3, 1, 6, 'cushion'); p.set(5, 1, 1, 'plant_2'); p.set(5, 1, 8, 'bookcase'); p.set(5, 2, 8, 'bookcase')
    p.set(9, 1, 5, 'court_table'); p.set(9, 1, 4, 'chair', 'south'); p.set(9, 1, 6, 'chair', 'north'); p.row(8, 1, 8, 'fridge_home kitchen sink stove'); p.set(11, 3, 8, 'hood'); p.set(8, 1, 3, 'plant_1')
    p.set(13, 1, 4, 'plant_2'); p.set(13, 1, 10, 'basin'); p.set(14, 1, 10, 'bookcase'); p.set(14, 2, 10, 'bookcase')
    # upstairs: a desk at the window, more books; the big bed under the window, a wall between it and the stair, the wardrobes across the back
    p.set(3, 6, 1, 'desk', 'south'); p.set(3, 6, 2, 'chair'); p.box(5, 6, 1, 5, 7, 3, 'bookcase', 'west'); p.set(3, 6, 8, 'tv'); p.set(3, 6, 5, 'cushion'); p.set(4, 6, 5, 'cushion'); p.set(5, 6, 8, 'plant_2'); p.set(0, 6, 8, 'plant_1')
    [(p.set(x, 6, 6, 'home_bed', 'south'), p.set(x, 6, 5, 'home_bed_head', 'south')) for x in (14, 15)]; [p.set(x, 6, 10, 'wardrobe') for x in (13, 14)]; 
    # the terrace, level with both rooms: a wall of glass either side, doors in the middle of it, a rail front and back
    for x, f in ((6, 'east'), (12, 'west')):
        p.box(x, 6, 5, x, 8, 8, None); p.box(x, 5, 5, x, 5, 8, 'deck')
        for z in (5, 8): [p.set(x, 6 + k, z, n, f) for k, n in enumerate(('shop_glass_foot', 'shop_glass', 'shop_glass_top'))]
        for z in (6, 7): p.door(x, 6, z, 'slide_glass', f, side='left' if z == 6 else 'right'); p.set(x, 8, z, 'shop_glass_top', f)
    p.set(11, 6, 2, 'balcony_rail_corner', 'west'); p.set(11, 6, 3, 'balcony_rail', 'west')
    for x in range(7, 12): x < 11 and p.set(x, 6, 2, 'balcony_rail', 'south'); p.set(x, 6, 9, 'balcony_rail')
    p.set(9, 6, 4, 'court_table'); p.set(8, 6, 4, 'chair', 'east'); p.set(10, 6, 4, 'chair', 'west'); p.set(7, 6, 8, 'plant_1'); p.set(11, 6, 8, 'plant_2'); p.set(7, 8, 4, 'walllamp', 'east'); p.set(11, 8, 4, 'walllamp', 'west')
    # light: small lamps in the ceilings, a paper one over the table
    p.set(9, 3, 5, 'lantern_white'); [p.set(x, y, z, 'downlight') for x, y, z in ((3, 4, 3), (3, 4, 7), (0, 4, 8), (9, 3, 7), (14, 4, 5), (15, 4, 8), (14, 4, 10), (0, 8, 4), (3, 8, 3), (3, 8, 7), (14, 9, 6), (15, 9, 9), (18, 9, 7))]; p.set(13, 3, 2, 'walllamp')
    p.box(-1, 0, -3, 10, 0, -1, 'turf'); p.box(7, 0, 0, 10, 0, 1, 'turf'); p.box(-2, 0, -4, 20, 0, -4, 'drain_grate')
    # young trees, thin and many, and everything under them
    for x, z, h in ((8, 0, 5), (3, -2, 4), (0, -2, 6)):
        p.box(x, 1, z, x, h, z, 'trunk'); p.blob(x, h + 1, z, 1.7, 'leaf_green', 1.0, x, .28)
    for i, (x, z) in enumerate([(-1, -1), (1, -2), (2, -1), (4, -1), (5, -2), (6, -1), (7, -1), (9, -1), (9, 1), (1, -3), (4, -3), (6, -3), (8, -2), (10, 0), (7, 1), (10, -2), (5, -3)]): p.set(x, 1, z, ('fern', 'shrub', 'hydrangea', 'fern', 'azalea')[i % 5], ('north', 'east', 'south')[i % 3])
    p.box(11, 0, -3, 19, 0, 2, 'gravel')
    for z in range(-3, 3):
        for x in (12, 14, 16, 18): p.set(x - z % 2, 0, z, 'paving')
    p.set(15, 1, 1, 'bike', 'east'); p.set(18, 1, 1, 'bike_blue', 'east'); p.box(11, 1, 1, 11, 3, 1, 'drain'); p.set(13, 2, 2, 'home_name_aoki')
    return p

def corner_home():
    """The Morita house: grey tile to the first floor and white over it, two balconies cut out of the corner, dark eaves, the drying poles, and a doorstep nobody could fit another pot on."""
    p = Plan('home_corner'); p.real = True; W, D = 8, 12
    lot(p, -3, 12, -5, 14, 'gravel'); p.box(0, 0, 0, W, 0, D, 'floor_shop')
    p.walls(0, 1, 0, W, 4, D, 'tile_slate'); p.walls(0, 5, 0, W, 11, D, 'plaster_white'); p.box(1, 4, 1, W - 1, 4, D - 1, 'ceiling'); p.box(1, 8, 1, W - 1, 8, D - 1, 'concrete')
    p.box(1, 4, 0, W - 1, 4, D, 'ceiling'); p.box(0, 4, 0, W, 4, 0, 'tile_slate'); p.box(0, 4, 0, 0, 4, D, 'tile_slate'); p.box(W, 4, 0, W, 4, D, 'tile_slate')
    # the porch, cut back into the corner, its slab roof stepped twice
    p.box(3, 1, 0, 6, 3, 0, None); p.box(3, 1, 1, 6, 3, 1, 'tile_slate'); p.door(4, 1, 1, 'slide_wood'); p.door(5, 1, 1, 'slide_wood', side='right'); p.set(4, 3, 1, 'timber_beam'); p.set(5, 3, 1, 'timber_beam')
    p.box(3, 0, -1, 6, 0, 0, 'flagstone'); p.set(2, 2, -1, 'home_name_morita'); p.set(4, 3, 0, 'lantern_white')
    p.box(1, 4, -1, 7, 4, -1, 'concrete_dark_slab', half='top'); p.box(0, 5, -2, 8, 5, -1, 'concrete_dark_slab', half='bottom')
    # the first balcony, over the porch: solid front, dark rail on it, poles for the washing under a clear roof
    def out(y, z0, back, n, d=4):
        """A balcony: open from the rail at z0 to a wall of glass at `back`."""
        p.box(1, y, 0, 7, y + 2, back - 1, None); p.box(1, y, back, 7, y + 2, back, 'plaster_white'); p.box(1, y - 1, z0, 7, y - 1, back, 'concrete')
        for x in (x for x in (2, 3, 4, 5, 6) if x not in (d, d + 1)):
            for k, g in enumerate(('shop_glass_foot', 'shop_glass', 'shop_glass_top')): p.set(x, y + k, back, g)
        for x in (d, d + 1): p.door(x, y, back, 'slide_glass', side='left' if x == d else 'right'); p.set(x, y + 2, back, 'shop_glass_top')
        p.set(4, y + 2, back - 1, 'downlight'); p.set(7, y, back - 1, 'aircon', 'west'); p.set(1, y, back - 1, n); p.set(2, y, back - 1, 'chair', 'north')
    out(5, -1, 3, 'plant_1'); p.set(1, 5, -1, 'balcony_rail_corner', 'south'); p.set(7, 5, -1, 'balcony_rail_corner', 'west'); [p.set(x, 5, -1, 'balcony_rail', 'south') for x in range(2, 7)]
    p.box(0, 8, -1, 8, 8, -1, 'clear_roof'); p.set(5, 6, -1, 'laundry', 'south')
    # the second, narrower, under the roof
    out(9, 0, 3, 'hydrangea', 3); [p.set(x, 9, 0, 'balcony_rail', 'south') for x in range(1, 8)]
    # bay windows down the lane, each in its dark frame
    for z in (4, 5, 8, 9):
        for y in (6, 10): p.set(0, y, z, 'bay', 'west'); p.set(0, y + 1, z, 'bay_up', 'west')
        p.set(0, 2, z, 'win_bars', 'west'); p.set(0, 3, z, 'win_bars_up', 'west')
    p.set(-1, 2, 11, 'vent', 'west'); [p.set(-1, y, 2, 'drain', 'west') for y in range(1, 11)]
    for f in (0, 4, 8):
        for z in (4, 8): p.win(z, f + 2, z + 1, f + 3, W, 'east', frame='dark')
    # inside: the hall and kitchen, the living room over them, the bedroom over that, a stair above a stair at the back
    p.box(1, 8, 4, 7, 8, D - 1, 'house_floor'); p.box(1, 4, 4, 7, 4, D - 1, 'house_floor')
    for y in (1, 5): p.box(7, y + 3, 7, 7, y + 3, 10, None); p.stair(7, y, 10, 'north', 4, 'deck', under='wood_amber' if y == 1 else None, rail='left')
    p.set(2, 1, 1, 'shoes', 'south'); p.row(1, 1, 11, 'fridge_home kitchen sink stove'); p.set(3, 1, 8, 'court_table'); p.set(3, 1, 7, 'chair', 'south'); p.set(3, 1, 9, 'chair', 'north'); p.box(3, 1, 4, 3, 3, 5, 'plaster_white'); p.box(1, 1, 6, 3, 3, 6, 'plaster_white'); p.box(1, 1, 3, 3, 3, 3, 'plaster_white'); p.door(3, 1, 4, 'homedoor', 'east'); p.set(1, 1, 4, 'basin', 'east'); p.set(1, 1, 5, 'toilet', 'east')
    p.set(3, 5, 9, 'sofa'); p.set(4, 5, 9, 'sofa'); p.set(3, 5, 7, 'kotatsu'); p.set(2, 5, 5, 'tv', 'south'); p.set(1, 5, 8, 'bookcase', 'east'); p.set(1, 5, 10, 'plant_2')
    # (the top: a hall past the stair, the big bed in the front room with the balcony, the boy's room behind it)
    p.box(5, 9, 4, 5, 11, 11, 'plaster_white'); p.box(1, 9, 7, 4, 11, 7, 'plaster_white'); [p.door(5, 9, z, 'homedoor', 'east') for z in (5, 9)]
    for z in (5, 6): p.set(2, 9, z, 'home_bed', 'east'); p.set(1, 9, z, 'home_bed_head', 'east')
    p.set(1, 9, 4, 'bookcase', 'east'); p.set(3, 9, 6, 'wardrobe'); p.set(4, 9, 6, 'wardrobe'); p.set(2, 9, 9, 'futon', 'south'); p.set(1, 9, 11, 'wardrobe'); p.set(4, 9, 11, 'desk'); p.set(4, 9, 10, 'chair', 'south'); p.set(2, 9, 11, 'bookcase'); p.set(1, 9, 8, 'plant_1')
    for y in (3, 7): p.set(4, y, 6, 'lantern_white'); p.set(3, y, 10, 'strip_light')
    p.set(3, 11, 5, 'lantern_white'); p.set(3, 11, 9, 'lantern_white'); p.set(6, 11, 5, 'downlight')
    for z in (8, 9, 10): z < 10 and p.set(6, 5, z, 'stair_guard', 'west'); p.set(6, 9, z, 'stair_guard', 'west')
    # one slope of roof, falling to the back, its eaves dark
    p.box(-1, 12, -1, W + 1, 12, D + 1, 'concrete_dark_slab', half='bottom')
    p.box(0, 12, 1, W, 12, D, 'concrete_dark'); p.box(-1, 13, -1, W + 1, 13, D + 1, 'coping_dark')
    for i, (x, z, n) in enumerate([(-1, -1, 'shrub'), (0, -2, 'plant_1'), (1, -1, 'azalea'), (2, -2, 'plant_2'), (2, -1, 'hydrangea'), (7, -1, 'plant_1'), (7, -2, 'fern'), (8, -1, 'shrub'), (9, -1, 'azalea'), (9, -2, 'hydrangea'), (8, -2, 'plant_2'), (9, 0, 'shrub'), (-1, 0, 'plant_2'), (-1, 1, 'hydrangea'), (-1, 3, 'plant_1'), (-1, 5, 'fern'), (9, 1, 'fern')]): p.set(x, 1, z, n, ('north', 'west', 'east', 'south')[i % 4])
    p.set(-1, 1, 10, 'bike', 'north')
    return p
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]
    jobs = [(tiled_home(), 'h1', (-6, 7, -17), (5.6, 5.4, 1)), (modern_home(), 'h2', (22, 7, -17), (9, 4, 2)), (corner_home(), 'h3', (-11, 8, -14), (4, 6, 2))]
    ok = [jobs[0][0].check((0, 5), [(4, 2, 4), (4, 7, 4)], [((6, 1, 1), (5, 6, 7)), ((6, 1, 1), (3, 6, 2)), ((6, 1, 1), (9, 6, 4)), ((6, 1, 1), (8, 6, 0))]), jobs[1][0].check((0, 5), [(3, 2, 4), (9, 2, 4), (15, 7, 8), (3, 7, 5)], [((13, 1, 5), (3, 6, 5)), ((13, 1, 5), (15, 6, 9)), ((13, 1, 5), (9, 6, 6)), ((3, 6, 5), (15, 6, 9))]), jobs[2][0].check((0, 4, 8), [(4, 2, 6), (4, 6, 6), (3, 10, 4)], [((4, 1, 2), (5, 5, 6)), ((4, 1, 2), (3, 9, 5)), ((4, 1, 2), (3, 9, 9)), ((4, 1, 2), (3, 5, 0)), ((4, 1, 2), (3, 9, 1))])]
    [j[0].save() for j in jobs]
    for (p, *_), cook, gate, home in ((jobs[0], ((10, 1, 5, 'east'), (10, 1, 6, 'east')), (6, 1, -4), 'hayashi'), (jobs[1], ((10, 1, 7, 'south'), (11, 1, 7, 'south')), (12, 1, 0), 'aoki'), (jobs[2], ((3, 1, 10, 'south'), (4, 1, 10, 'south')), (4, 1, -3), 'morita')):
        p.zone(home, -4, -6, 22, 14); [p.spot(home, 'cook', *c) for c in cook]; p.spot('gate', 'edge', *gate); p.people(gate)
    if 'in' in sys.argv: # (inside the Aoki house: up the stair, from the head of it, the terrace, the hall, the bedroom)
        m = jobs[1][0]; jobs = [(m, 'i1', (5.6, 2.7, 1.4), (.8, 2.6, 6)), (m, 'i2', (5.4, 7.8, 7.8), (1, 6, 2)), (m, 'i3', (5.2, 7.7, 5), (12, 6.6, 6.6)), (m, 'i4', (12.6, 2.7, 4.6), (18.4, 2.6, 8)), (m, 'i5', (13.4, 7.8, 9.4), (17.6, 6.2, 5.4)), (m, 'i6', (9.5, 11, -5), (9, 5.6, 6)), (m, 'i7', (13.6, 2.7, -2.4), (11.8, 2, 3))]; [m.at.pop(c, None) for c in ()]
    with cf.ThreadPoolExecutor(3) as ex: list(ex.map(lambda j: shot(j[0], f'{S}/{j[1]}.png', j[2], j[3], 78 if j[1][0] == 'i' else 52, (1100, 900)), jobs))
