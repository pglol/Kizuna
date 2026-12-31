"""Mizukagami, the Water-Mirror Dojo: a hall stood out over the lake on a forest of posts, its whole far wall paper doors that open on the water.
Up to it from the road: a red gate, low wide steps between stone lanterns, a raked garden; beside it a pagoda of three roofs."""
from plan import Plan
from kit import H

DECK = 9 # the hall's floor, over the lake at 0

def shore(x):
    """Where the bluff ends and the water begins."""
    return 15 + round(2.2 * __import__('math').sin(x * .19) + 1.6 * __import__('math').sin(x * .43 + 1))

def rise(z):
    """The surface: level round the hall, then three down in sixteen on the way to the road, easing in and out of it."""
    t = min(1, max(0, (-11 - z) / 16)); return DECK - 3 * t * t * (3 - 2 * t)

def dojo():
    p = Plan('dojo_lake'); F = DECK
    # the land: a low bluff, down to the lake in broken rock, never more than a step at a time where anyone walks
    for x in range(-26, 40):
        for z in range(-30, 46):
            s = shore(x); far = z - s
            if far < -3: p.ground(x, z, rise(z), 'turf')
            elif far < 0: p.box(x, 0, z, x, F - 2, z, 'rock'); p.set(x, F - 1, z, 'turf')
            else:
                h = min(F - 2, round(max(-1, (F - 2) - far * 2.1 + 2.6 * H(x // 3, z // 2, 5))))
                p.set(x, 0, z, 'gravel')
                if h > 0: p.box(x, 1, z, x, h, z, 'rock')
                for y in range(h + 1 if h > 0 else 1, 3): p.set(x, y, z, 'water')
    G = F - 1 # (the ground up there)
    # the way in: one long smooth ramp from the road, seven wide, a kerb of stone either side
    for z in range(-30, 0):
        for x in range(4, 11): p.box(x, 0, z, x, F, z, None); p.ground(x, z, rise(z), 'flagstone')
        for x in (3, 11): p.box(x, 0, z, x, F, z, None); p.box(x, 0, z, x, round(rise(z) + .25) - 1, z, 'ishigaki')
    for z in (-26, -19, -8, -4):
        for x in (2, 12): t = round(rise(z) + .25); p.box(x, 0, z, x, F, z, None); p.box(x, 0, z, x, t - 1, z, 'ishigaki'); p.set(x, t, z, 'toro')
    # the gate
    g = int(rise(-15)) - 1
    for x in (3, 11): p.set(x, g + 1, -15, 'gate_foot'); p.box(x, g + 2, -15, x, g + 7, -15, 'gate_post')
    p.row(3, g + 6, -15, ['gate_beam'] * 9); p.row(2, g + 8, -15, ['gate_tip'] + ['gate_beam'] * 9); p.set(12, g + 8, -15, 'gate_tip', 'south'); p.set(7, g + 7, -15, 'dojo_name')
    # the garden: raked gravel, three stones in it, a maple, a cherry
    p.box(-10, G, -12, 1, G, -3, 'raked'); p.box(-11, G, -13, 2, G, -13, 'ishigaki'); p.box(-11, G, -13, -11, G, -2, 'ishigaki'); p.box(-11, G, -2, 2, G, -2, 'ishigaki'); p.box(2, G, -13, 2, G, -2, 'ishigaki')
    p.box(-7, G + 1, -8, -6, G + 1, -7, 'rock'); p.set(-6, G + 2, -7, 'rock_slab', half='bottom'); p.set(-5, G + 1, -7, 'rock_slab', half='bottom'); p.set(-2, G + 1, -10, 'rock'); p.set(-2, G + 1, -9, 'rock_slab', half='bottom'); p.set(-1, G + 1, -5, 'rock_slab', half='bottom')
    for x, z, n in ((-7, -9, 'fern'), (-8, -7, 'azalea'), (-3, -10, 'shrub'), (-1, -9, 'fern'), (-9, -4, 'niwaki')): p.set(x, G + 1, z, n)
    # the hall: 17 by 13, a deck run right round it, half of it over the water
    X0, X1, Z0, Z1 = -1, 15, 3, 15
    p.box(X0 - 3, F, Z0 - 3, X1 + 3, F, Z1 + 5, 'deck')
    for x in range(X0 - 3, X1 + 4, 3): # what holds it up
        for z in range(9, Z1 + 6, 3):
            p.at.pop((x, F - 1, z), None); y = F - 1
            while y > 0 and p.at.get((x, y, z), ('water',))[0] == 'water': p.set(x, y, z, 'pillar'); y -= 1
        for y in (3, 6):
            for z in range(9, Z1 + 4):
                if p.at.get((x, y, z), ('water',))[0] == 'water' and z % 3 and all(p.at.get((x, y, q), ('',))[0] == 'pillar' for q in (z - z % 3, z - z % 3 + 3)): p.set(x, y, z, 'tie', 'east')
    p.box(X0, F, Z0, X1, F, Z1, 'tatami'); p.box(X0 + 1, F, Z0, X1 - 1, F, Z0 + 1, 'deck')
    for x in (-3, 2, 7, 12, 17): p.set(x, F - 1, 20, 'lantern_white') # (under the deck's edge, on the water)
    # its front: a door of two leaves in the middle, plaster and posts either side, boards to the knee
    Y = F + 1
    for x in range(X0, X1 + 1):
        for y in range(Y, Y + 4): p.set(x, y, Z0, ('dado_plaster_white' if y == Y else 'cross_plaster_white' if y == Y + 3 and x % 4 == 3 else 'beam_plaster_white' if y == Y + 3 else 'post_plaster_white' if x % 4 == 3 else 'plaster_white'))
    p.box(5, Y, Z0, 9, Y + 2, Z0, None); p.door(6, Y, Z0, 'slide_wood'); p.door(7, Y, Z0, 'slide_wood'); p.door(8, Y, Z0, 'slide_wood', side='right'); p.box(5, Y, Z0, 5, Y + 2, Z0, 'timber'); p.box(9, Y, Z0, 9, Y + 2, Z0, 'timber'); p.row(6, Y + 2, Z0, ['timber_beam'] * 3)
    for a in (1, 12): p.win(a, Y + 1, a + 1, Y + 2, Z0, glass='room', frame='brown')
    # its sides: screens between posts. The far side: open in the middle, seven wide, on the lake
    for z in range(Z0 + 1, Z1 + 1):
        for x, f in ((X0, 'west'), (X1, 'east')):
            for y in range(Y, Y + 4): p.set(x, y, z, ('timber_jamb' if (z - Z0) % 4 == 0 and z < Z1 else 'timber' if z == Z1 else 'shoji_panel' if y > Y else 'fusuma_panel') if y < Y + 3 else 'beam_plaster_white', f)
    for x in range(X0 + 1, X1):
        for y in range(Y, Y + 4):
            if y == Y + 3: p.set(x, y, Z1, 'beam_plaster_white', 'south')
            elif x in (3, 11): p.set(x, y, Z1, 'timber_jamb', 'south')
            elif not 3 < x < 11: p.set(x, y, Z1, 'shoji_panel' if y > Y else 'fusuma_panel', 'south')
    # inside: the scroll, the drum, the racks; four round posts and nothing else in the way
    for x in range(4, 11): p.door(x, Y, Z1, 'shoji_wide', 'south') # (one door: it parts in the middle, and each half goes right behind the screens beside it)
    for x in (1, 13): p.set(x, Y + 1, Z0 + 1, 'scroll', 'south')
    p.set(X0 + 1, Y, 7, 'stand', 'east'); p.set(X0 + 1, Y, 10, 'stand', 'east'); p.set(X1 - 1, Y, 7, 'stand', 'west'); p.set(X1 - 1, Y, 12, 'drum_taiko', 'west')
    for x in (3, 11): p.box(x, Y, 9, x, Y + 3, 9, 'timber')
    p.box(X0 + 1, Y + 4, Z0 + 1, X1 - 1, Y + 4, Z1 - 1, 'wood_amber')
    for x in (3, 7, 11): p.set(x, Y + 3, 6, 'lantern_white'); p.set(x, Y + 3, 12, 'lantern_white')
    # round the deck, a red rail, with a way through at the front
    for x in range(X0 - 3, X1 + 4): p.set(x, Y, Z1 + 5, 'rail_red', 'south'); (not 4 <= x <= 10) and p.set(x, Y, Z0 - 3, 'rail_red')
    for z in range(Z0 - 2, Z1 + 5): p.set(X0 - 3, Y, z, 'rail_red', 'west'); p.set(X1 + 3, Y, z, 'rail_red', 'east')
    p.box(4, F, Z0 - 4, 10, F, Z0 - 4, 'flagstone_slab', half='bottom')
    # the roof: four slopes out over the deck, and a gable stood on them
    R = Y + 4
    p.box(X0, R, Z0, X1, R, Z0, 'wood_charred'); p.box(X0, R, Z1, X1, R, Z1, 'wood_charred'); p.box(X0, R, Z0, X0, R, Z1, 'wood_charred'); p.box(X1, R, Z0, X1, R, Z1, 'wood_charred')
    p.skirt(X0 + 3, X1 - 3, Z0 + 3, Z1 - 3, R, 'blue', wide=6); p.box(X0 + 3, R + 1, Z0 + 3, X1 - 3, R + 2, Z1 - 3, 'plaster_white'); p.gable(X0 + 3, X1 - 3, Z0 + 3, Z1 - 3, R + 3, 'blue', over=1, wall='plaster_white', side=1)
    # the pagoda, on its own stone foot, off to the east
    cx, cz = 28, -4; b = G + 1
    p.box(cx - 5, b, cz - 5, cx + 5, b, cz + 5, 'ishigaki'); p.row(cx - 1, b, cz - 6, ['ishigaki_slab'] * 3)
    for x in (-1, 0, 1): p.set(cx + x, b, cz - 6, 'ishigaki_slab', half='bottom')
    y = b + 1
    for t, r in enumerate((3, 3, 2)):
        for i in range(-r, r + 1):
            for yy in range(3):
                n = 'red_post' if abs(i) == r else 'wood_red'
                for x, z, f in ((cx + i, cz - r, 'north'), (cx + i, cz + r, 'south'), (cx - r, cz + i, 'west'), (cx + r, cz + i, 'east')):
                    if abs(i) == r: p.set(x, y + yy, z, 'wood_red')
                    elif i == 0 and yy < 2: p.set(x, y + yy, z, 'shoji')
                    elif yy == 2: p.set(x, y + yy, z, 'bracket', f)
                    else: p.set(x, y + yy, z, 'plaster_white')
        p.box(cx - r, y + 3, cz - r, cx + r, y + 3, cz + r, 'wood_red'); p.skirt(cx - r, cx + r, cz - r, cz + r, y + 3, 'blue', wide=3 if t < 2 else 3)
        if t < 2:
            q = r + 1
            p.box(cx - r, y + 4, cz - r, cx + r, y + 4, cz + r, 'wood_red')
            y += 5
        else:
            p.box(cx - 2, y + 4, cz - 2, cx + 2, y + 4, cz + 2, 'wood_red'); p.skirt(cx, cx, cz, cz, y + 5, 'blue', wide=2); p.set(cx, y + 5, cz, 'wood_red'); p.set(cx, y + 6, cz, 'ridge_blue'); p.set(cx, y + 7, cz, 'finial')
    # trees: cherries over the path and the water, a maple in the garden, pines behind
    def tree(x, z, h, r, n, bark='bark', seed=0):
        y = max((yy for (xx, yy, zz) in p.at if xx == x and zz == z), default=0) + 1
        p.box(x, y, z, x, y + h, z, bark)
        for k, (dx, dz, dy) in enumerate(((2, 1, -1), (-2, 1, 0), (0, -2, -1), (1, 2, 1), (-1, -1, 2))): p.set(x + dx // 2, y + h - 1, z + dz // 2, bark) if (dx // 2, dz // 2) != (0, 0) else None; p.blob(x + dx, y + h + dy, z + dz, r - .5 * (k % 2), n, .7, seed + k, .06)
    tree(17, -12, 5, 3, 'leaf_sakura', seed=1); tree(-7, -20, 5, 3, 'leaf_sakura', seed=2); 
    tree(-14, 4, 5, 3, 'leaf_sakura', seed=4); tree(-6, -10, 3, 2, 'leaf_maple', seed=5); tree(33, 8, 5, 3, 'leaf_maple', seed=6)
    for i, (x, z) in enumerate(((-22, -24), (-18, -14), (-23, -3), (-20, -28), (36, -22), (30, -26), (37, -12), (22, -24))):
        y = max(yy for (xx, yy, zz) in p.at if xx == x and zz == z) + 1; h = 9 + i % 4; p.box(x, y, z, x, y + h, z, 'bark')
        for k in range(4): p.blob(x, y + 3 + k * (h - 2) // 3, z, 3.4 - .7 * k, 'leaf_pine', .55, i * 7 + k, .05)
    for i in range(130):
        x, z = -26 + int(66 * H(i, 1, 77)), -30 + int(48 * H(i, 2, 77)); c = [yy for (xx, yy, zz) in ((x, y, z) for y in range(5, G + 1)) if p.at.get((xx, yy, zz), ('',))[0] == 'turf' and (xx, yy + 1, zz) not in p.at]
        if c: p.set(x, c[0] + 1, z, ('fern', 'fern', 'shrub', 'azalea', 'hydrangea')[i % 5], ('north', 'east', 'south')[i % 3])
    for i in range(60):
        x = -26 + int(66 * H(i, 4, 78)); z = shore(x) + 4 + int(3 * H(i, 5, 78))
        if p.at.get((x, 2, z), ('',))[0] == 'water' and (x, 3, z) not in p.at: p.set(x, 3, z, 'reeds', ('north', 'east')[i % 2])
    return p
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = dojo(); p.check((DECK,), [(7, DECK + 2, 7)]); p.save(); p.spot('dojo', 'work', 7, DECK + 1, 6, 'south'); [p.spot('dojo', 'train', x, DECK + 1, z, 'north') for z in (10, 12) for x in (5, 7, 9)]; p.people((7, DECK + 1, 6))
    v = [('d1', (34, 17, 50), (9, 10, 6), 55, False), ('d2', (1, 12, -38), (9, 11, 0), 58, False), ('d3', (7, 11.6, 4.6), (7.4, 10.6, 30), 74, False)]
    with cf.ThreadPoolExecutor(3) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (1300, 860), j[4], sun=(.55, .5, .6) if j[0] != 'd2' else (-.62, .62, -.72)), v))
