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
    # the door, up two steps: a lattice slid half across, the hall lit behind; a little roof of its own, and the noren
    p.box(5, 1, 0, 8, 3, 0, None)
    for x in (5, 8): p.box(x, 1, 0, x, 3, 0, 'timber')
    for x in (6, 7): p.door(x, 1, 0, 'slide_wood', side='left' if x == 6 else 'right')
    p.row(6, 3, 0, 'timber_beam timber_beam')
    p.set(6, 3, -1, 'noren_home'); p.row(4, 4, -1, 'roof_eave_teal roof_eave_teal roof_eave_teal roof_eave_teal roof_eave_teal roof_eave_teal')
    for x in (4, 9): p.box(x, 1, -1, x, 3, -1, 'timber')
    p.box(5, 1, -1, 8, 1, -1, 'flagstone_slab', half='bottom'); p.box(5, 0, -2, 8, 0, -2, 'flagstone')
    # inside the hall
    p.box(1, 0, 1, W - 1, 0, D - 1, 'deck'); p.box(1, 0, 4, 6, 0, 7, 'tatami'); p.row(1, 1, 3, 'shoji_panel shoji_panel shoji_panel . fusuma_panel fusuma_panel fusuma_panel fusuma_panel fusuma_panel fusuma_panel fusuma_panel'); p.row(1, 2, 3, 'shoji_panel shoji_panel shoji_panel . fusuma_panel fusuma_panel fusuma_panel fusuma_panel fusuma_panel fusuma_panel fusuma_panel')
    p.box(1, 4, 1, W - 1, 4, D - 1, 'ceiling'); p.set(3, 1, 6, 'table')
    # -- living: tatami with a kotatsu; the kitchen on boards beyond it; the stairs up along the back
    p.set(3, 1, 6, None); p.set(3, 1, 5, 'kotatsu'); p.set(2, 1, 5, 'cushion'); p.set(4, 1, 5, 'cushion'); p.set(3, 1, 7, 'tv'); p.set(1, 1, 7, 'wardrobe'); p.set(5, 1, 7, 'bookcase'); p.set(3, 3, 5, 'lantern_white')
    p.set(9, 1, 2, 'shoes'); p.set(2, 1, 1, 'plant_1'); p.set(6, 3, 2, 'lantern_white'); p.set(4, 1, 3, None); p.set(4, 2, 3, None)
    for z, n in ((4, 'kitchen'), (5, 'sink'), (6, 'stove')): p.set(11, 1, z, n, 'west')
    p.set(8, 1, 4, 'fridge_home', 'south'); p.set(9, 3, 5, 'lantern_white')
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
    for z in (2, 5): p.win(z, 7, z + 1, 8, W, 'east', frame='brown'); p.win(z, 7, z + 1, 8, 0, 'west', frame='brown')
    p.wins = [w for w in p.wins if not (w[0] == 6 and w[3] in (6, 10))]; p.box(6, 6, 0, 11, 7, 0, None); p.box(6, 8, 0, 11, 8, 0, 'beam_plaster_cream'); p.box(6, 6, 2, 11, 8, 2, 'plaster_cream')
    for x in (6, 7, 10, 11):
        for k, n in enumerate(('shop_glass_foot', 'shop_glass', 'shop_glass_top')): p.set(x, 6 + k, 2, n)
    for x in (8, 9): p.door(x, 6, 2, 'slide_glass', side='left' if x == 8 else 'right'); p.set(x, 8, 2, 'shop_glass_top')
    p.set(9, 8, 1, 'downlight'); p.set(6, 6, 1, 'plant_2'); p.set(11, 6, 1, 'chair', 'north')
    p.box(1, 5, 1, W - 1, 5, D - 1, 'deck'); p.box(1, 5, 1, 5, 5, 6, 'tatami'); p.box(1, 9, 0, W - 1, 9, D, 'wood_amber'); p.box(6, 4, 7, 10, 5, 7, None); p.stair(10, 1, 7, 'west', 5, 'deck')
    for x in range(6, 11): p.set(x, 6, 6, 'rail_wood', 'south')
    for z in range(1, 7): p.box(5, 6, z, 5, 7, z, 'fusuma_panel' if z != 4 else None, 'east'); p.set(5, 8, z, 'plaster_cream')
    p.set(1, 6, 3, 'futon', 'south'); p.set(3, 6, 3, 'futon', 'south'); p.set(1, 6, 6, 'wardrobe'); p.set(2, 6, 6, 'wardrobe'); p.set(4, 6, 6, 'bookcase'); p.set(3, 8, 4, 'lantern_white')
    p.set(11, 6, 4, 'desk', 'west'); p.set(10, 6, 4, 'chair', 'east'); p.set(7, 6, 5, 'futon', 'south'); p.set(11, 6, 5, 'bookcase', 'west'); p.set(9, 8, 4, 'lantern_white')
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
    """The Aoki house: pale boxes, one set on another and turned from each other, glass at the corners, and a strip of wild garden along the lane."""
    p = Plan('home_modern'); p.real = True; C = 'tile_cream'
    lot(p, -3, 21, -5, 11, 'gravel'); P = 'panel_cream'
    p.walls(0, 1, 0, 6, 7, 8, P); p.walls(7, 1, 2, 11, 4, 9, P); p.walls(12, 1, 3, 18, 5, 10, P); p.walls(12, 6, 5, 17, 9, 10, P)
    p.box(0, 0, 0, 18, 0, 10, 'deck'); p.box(1, 4, 1, 5, 4, 7, 'ceiling'); p.box(8, 4, 3, 10, 4, 8, 'ceiling'); p.box(11, 1, 3, 11, 3, 8, None); p.box(12, 1, 4, 12, 3, 9, P); p.box(13, 5, 4, 17, 5, 9, 'ceiling')
    p.box(0, 8, 0, 6, 8, 8, 'concrete_slab', half='bottom'); p.box(7, 5, 2, 11, 5, 9, 'concrete_slab', half='bottom'); p.box(12, 6, 3, 18, 6, 4, 'concrete_slab', half='bottom'); p.box(12, 10, 5, 17, 10, 10, 'concrete_slab', half='bottom')
    # a long low band of windows upstairs; whole corners of glass on the garden
    p.win(1, 6, 2, 7, 0, frame='dark', glass='sky_c'); p.win(4, 6, 5, 7, 0, frame='dark')
    for y in (1, 2, 3): p.row(7, y, 2, 'shop_glass shop_glass shop_glass'); p.row(7, y, 2, 'shop_glass_foot shop_glass_foot shop_glass_foot') if y == 1 else None
    p.win(12, 7, 15, 9, 5, frame='dark', ends='sky_c')
    p.box(12, 1, 3, 13, 3, 3, None); p.door(12, 1, 3, 'homedoor'); p.box(12, 3, 3, 12, 3, 3, P); p.box(13, 1, 3, 13, 3, 3, P); p.box(11, 4, 1, 18, 4, 2, 'metal_grey_slab', half='bottom')
    p.win(15, 2, 16, 3, 3, glass='room', frame='dark'); p.win(6, 2, 7, 3, 18, 'east', frame='dark'); p.win(4, 2, 5, 3, 0, 'west', frame='dark'); p.win(4, 6, 5, 7, 0, 'west', 'room', 'dark')
    # inside: one long room through all three boxes; two stairs, one to the study over the garden, one to the bedroom
    p.box(12, 1, 4, 12, 3, 8, None); p.box(6, 1, 3, 7, 2, 5, None); p.box(6, 3, 3, 7, 3, 5, 'wood_amber')
    p.box(1, 4, 2, 1, 4, 5, None); p.stair(1, 1, 2, 'south', 4, 'deck'); p.box(16, 5, 5, 16, 5, 8, None); p.box(16, 4, 5, 16, 4, 8, None); p.stair(16, 1, 4, 'south', 5, 'deck')
    p.set(9, 1, 5, 'court_table'); p.set(9, 1, 4, 'chair', 'south'); p.set(9, 1, 6, 'chair', 'north'); p.set(8, 1, 8, 'plant_2'); p.row(9, 1, 8, 'kitchen sink stove'); p.set(10, 3, 5, 'lantern_white')
    p.set(4, 1, 6, 'sofa'); p.set(5, 1, 6, 'sofa'); p.set(4, 1, 1, 'tv', 'south'); p.set(3, 1, 7, 'bookcase'); p.set(3, 2, 7, 'bookcase'); p.set(13, 1, 7, 'shoes', 'south'); p.set(13, 1, 9, 'fridge_home'); p.set(14, 1, 9, 'basin')
    p.set(4, 5, 7, 'desk'); p.set(4, 5, 6, 'chair', 'south'); p.set(5, 5, 7, 'bookcase'); p.set(5, 6, 7, 'bookcase'); p.set(4, 5, 2, 'sofa', 'south'); p.box(2, 5, 2, 2, 5, 5, 'rail_wood', 'east'); p.set(13, 6, 7, 'futon'); p.set(15, 6, 7, 'futon'); p.set(14, 6, 9, 'wardrobe'); p.set(14, 6, 6, 'plant_1'); p.box(1, 8, 1, 5, 8, 7, 'concrete')
    p.box(7, 5, 2, 11, 5, 9, 'deck'); p.box(6, 6, 4, 6, 8, 5, None); p.door(6, 6, 4, 'slide_glass', 'east'); p.door(6, 6, 5, 'slide_glass', 'east', 'right'); p.set(6, 8, 4, P); p.set(6, 8, 5, P)
    for x in range(8, 11): p.set(x, 6, 2, 'balcony_rail', 'south'); p.set(x, 6, 9, 'balcony_rail', 'north')
    p.set(7, 6, 2, 'balcony_rail', 'south'); p.set(7, 6, 9, 'balcony_rail', 'north'); p.set(11, 6, 2, 'balcony_rail', 'south'); p.set(11, 6, 9, 'balcony_rail', 'north')
    p.set(9, 6, 7, 'court_table'); p.set(8, 6, 7, 'chair', 'east'); p.set(10, 6, 7, 'chair', 'west'); p.set(11, 6, 3, 'plant_1'); p.set(11, 6, 4, 'plant_2'); p.set(7, 7, 3, 'walllamp', 'east')
    p.box(-1, 0, -3, 10, 0, -1, 'turf'); p.box(7, 0, 0, 10, 0, 1, 'turf'); p.box(-2, 0, -4, 20, 0, -4, 'drain_grate')
    # young trees, thin and many, and everything under them
    for x, z, h in ((8, 0, 5), (3, -2, 4), (0, -2, 6)):
        p.box(x, 1, z, x, h, z, 'trunk'); p.blob(x, h + 1, z, 1.7, 'leaf_green', 1.0, x, .28)
    for i, (x, z) in enumerate([(-1, -1), (1, -2), (2, -1), (4, -1), (5, -2), (6, -1), (7, -1), (9, -1), (9, 1), (1, -3), (4, -3), (6, -3), (8, -2), (10, 0), (7, 1), (10, -2), (5, -3)]): p.set(x, 1, z, ('fern', 'shrub', 'hydrangea', 'fern', 'azalea')[i % 5], ('north', 'east', 'south')[i % 3])
    p.box(11, 0, -3, 18, 0, 2, 'gravel')
    for z in range(-3, 3):
        for x in (12, 14, 16, 18): p.set(x - z % 2, 0, z, 'paving')
    p.set(15, 1, 1, 'bike', 'east'); p.set(18, 1, 1, 'bike_blue', 'east'); p.set(11, 1, 2, 'drain'); p.set(13, 2, 2, 'plate')
    return p

def corner_home():
    """The Morita house: grey tile to the first floor and white over it, two balconies cut out of the corner, dark eaves, the drying poles, and a doorstep nobody could fit another pot on."""
    p = Plan('home_corner'); p.real = True; W, D = 8, 12
    lot(p, -3, 12, -5, 14, 'gravel'); p.box(0, 0, 0, W, 0, D, 'floor_shop')
    p.walls(0, 1, 0, W, 4, D, 'tile_slate'); p.walls(0, 5, 0, W, 11, D, 'plaster_white'); p.box(1, 4, 1, W - 1, 4, D - 1, 'ceiling'); p.box(1, 8, 1, W - 1, 8, D - 1, 'concrete')
    p.box(1, 4, 0, W - 1, 4, D, 'ceiling'); p.box(0, 4, 0, W, 4, 0, 'tile_slate'); p.box(0, 4, 0, 0, 4, D, 'tile_slate'); p.box(W, 4, 0, W, 4, D, 'tile_slate')
    # the porch, cut back into the corner, its slab roof stepped twice
    p.box(3, 1, 0, 6, 3, 0, None); p.box(3, 1, 1, 6, 3, 1, 'tile_slate'); p.door(4, 1, 1, 'slide_wood'); p.door(5, 1, 1, 'slide_wood', side='right'); p.set(4, 3, 1, 'timber_beam'); p.set(5, 3, 1, 'timber_beam')
    p.box(3, 1, 0, 6, 1, 0, 'flagstone_slab', half='bottom'); p.set(4, 3, 0, 'lantern_white')
    p.box(1, 4, -1, 7, 4, -1, 'concrete_dark_slab', half='top'); p.box(0, 5, -2, 8, 5, -1, 'concrete_dark_slab', half='bottom')
    # the first balcony, over the porch: solid front, dark rail on it, poles for the washing under a clear roof
    def out(y, z0, back, n):
        """A balcony: open from the rail at z0 to a wall of glass at `back`."""
        p.box(1, y, 0, 7, y + 2, back - 1, None); p.box(1, y, back, 7, y + 2, back, 'plaster_white'); p.box(1, y - 1, z0, 7, y - 1, back, 'concrete')
        for x in (2, 3, 6):
            for k, g in enumerate(('shop_glass_foot', 'shop_glass', 'shop_glass_top')): p.set(x, y + k, back, g)
        for x in (4, 5): p.door(x, y, back, 'slide_glass', side='left' if x == 4 else 'right'); p.set(x, y + 2, back, 'shop_glass_top')
        p.set(4, y + 2, back - 1, 'downlight'); p.set(7, y, back - 1, 'aircon', 'west'); p.set(1, y, back - 1, n); p.set(2, y, back - 1, 'chair', 'north')
    out(5, -1, 3, 'plant_1'); p.set(1, 5, -1, 'balcony_rail_corner', 'south'); p.set(7, 5, -1, 'balcony_rail_corner', 'west'); [p.set(x, 5, -1, 'balcony_rail', 'south') for x in range(2, 7)]
    p.box(0, 8, -1, 8, 8, -1, 'clear_roof'); p.set(5, 6, -1, 'laundry', 'south')
    # the second, narrower, under the roof
    out(9, 0, 3, 'hydrangea'); [p.set(x, 9, 0, 'balcony_rail', 'south') for x in range(1, 8)]
    # bay windows down the lane, each in its dark frame
    for z in (4, 5, 8, 9):
        for y in (6, 10): p.set(0, y, z, 'bay', 'west'); p.set(0, y + 1, z, 'bay_up', 'west')
        p.set(0, 2, z, 'win_bars', 'west'); p.set(0, 3, z, 'win_bars_up', 'west')
    p.set(-1, 2, 11, 'vent', 'west'); [p.set(-1, y, 2, 'drain', 'west') for y in range(1, 11)]
    for f in (0, 4, 8):
        for z in (4, 8): p.win(z, f + 2, z + 1, f + 3, W, 'east', frame='dark')
    # inside: the hall and kitchen, the living room over them, the bedroom over that, a stair above a stair at the back
    for y in (1, 5): p.box(7, y + 3, 7, 7, y + 3, 10, None); p.stair(7, y, 10, 'north', 4, 'deck', under='wood_amber' if y == 1 else None)
    p.box(1, 8, 4, 6, 8, D - 1, 'deck'); p.box(1, 4, 4, 6, 4, D - 1, 'deck')
    p.set(2, 1, 1, 'shoes', 'south'); p.row(1, 1, 11, 'kitchen sink stove fridge_home'); p.set(3, 1, 7, 'court_table'); p.set(3, 1, 6, 'chair', 'south'); p.set(3, 1, 8, 'chair', 'north'); p.set(1, 1, 4, 'basin', 'east'); p.set(1, 1, 5, 'toilet', 'east')
    p.set(3, 5, 9, 'sofa'); p.set(4, 5, 9, 'sofa'); p.set(3, 5, 7, 'kotatsu'); p.set(2, 5, 5, 'tv', 'south'); p.set(1, 5, 8, 'bookcase', 'east'); p.set(1, 5, 10, 'plant_2')
    [p.set(x, 9, 8, 'futon', 'south') for x in (1, 3, 5)]; p.set(1, 9, 11, 'wardrobe'); p.set(2, 9, 11, 'wardrobe'); p.set(4, 9, 11, 'desk'); p.set(4, 9, 10, 'chair', 'south'); p.set(1, 9, 5, 'bookcase', 'east')
    for y in (3, 7, 11): p.set(4, y, 6, 'lantern_white'); p.set(3, y, 10, 'strip_light')
    for z in (7, 8, 9): p.set(6, 5, z, 'rail_wood', 'east'); p.set(6, 9, z, 'rail_wood', 'east')
    # one slope of roof, falling to the back, its eaves dark
    p.box(-1, 12, -1, W + 1, 12, D + 1, 'concrete_dark_slab', half='bottom')
    p.box(0, 12, 1, W, 12, D, 'concrete_dark'); p.box(-1, 13, -1, W + 1, 13, D + 1, 'coping_dark')
    for i, (x, z, n) in enumerate([(-1, -1, 'shrub'), (0, -2, 'plant_1'), (1, -1, 'azalea'), (2, -2, 'plant_2'), (2, -1, 'hydrangea'), (7, -1, 'plant_1'), (7, -2, 'fern'), (8, -1, 'shrub'), (9, -1, 'azalea'), (9, -2, 'hydrangea'), (8, -2, 'plant_2'), (9, 0, 'shrub'), (-1, 0, 'plant_2'), (-1, 1, 'hydrangea'), (-1, 3, 'plant_1'), (-1, 5, 'fern'), (9, 1, 'fern')]): p.set(x, 1, z, n, ('north', 'west', 'east', 'south')[i % 4])
    p.box(3, 1, -1, 6, 1, -1, 'flagstone_slab', half='bottom'); p.set(-1, 1, 10, 'bike', 'north')
    return p
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]
    jobs = [(tiled_home(), 'h1', (-6, 7, -17), (5.6, 5.4, 1)), (modern_home(), 'h2', (22, 7, -17), (9, 4, 2)), (corner_home(), 'h3', (-11, 8, -14), (4, 6, 2))]
    ok = [jobs[0][0].check((0, 5), [(4, 2, 4), (4, 7, 4)], [((6, 1, 1), (5, 6, 7)), ((6, 1, 1), (3, 6, 2)), ((6, 1, 1), (9, 6, 4)), ((6, 1, 1), (8, 6, 0))]), jobs[1][0].check((0, 4, 6), [(3, 2, 4), (9, 3, 5), (15, 7, 7)], [((13, 1, 4), (4, 5, 4)), ((13, 1, 4), (15, 6, 9)), ((13, 1, 4), (9, 6, 5))]), jobs[2][0].check((0, 4, 8), [(4, 2, 6), (4, 6, 6), (4, 10, 6)], [((4, 1, 2), (5, 5, 6)), ((4, 1, 2), (5, 9, 6)), ((4, 1, 2), (3, 5, 0)), ((4, 1, 2), (3, 9, 1))])]
    [j[0].save() for j in jobs]
    for (p, *_), cook, gate, home in ((jobs[0], ((10, 1, 5, 'east'), (10, 1, 6, 'east')), (6, 1, -4), 'hayashi'), (jobs[1], ((10, 1, 7, 'south'), (11, 1, 7, 'south')), (12, 1, 0), 'aoki'), (jobs[2], ((2, 1, 10, 'south'), (3, 1, 10, 'south')), (4, 1, -3), 'morita')):
        p.zone(home, -4, -6, 22, 14); [p.spot(home, 'cook', *c) for c in cook]; p.spot('gate', 'edge', *gate); p.people(gate)
    with cf.ThreadPoolExecutor(3) as ex: list(ex.map(lambda j: shot(j[0], f'{S}/{j[1]}.png', j[2], j[3], 52, (1100, 900)), jobs))
