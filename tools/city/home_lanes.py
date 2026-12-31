"""Asahina-cho, second block: the lanes behind the shops, where people live. Eight houses, no two alike, on a lane that bends (so you never see its end), a
cross lane, and a third that starts a little way along from the first. x 0..69, z -6..53. The street's on the north: its pavement is z -6..-1 (kerb at -6).
North side, west to east: the Kuratas' old tiled house behind its garden wall (home 1), a crack of an alley, Matsubaya the sweet shop on the corner, the lane
(x 31..36, then 33..38 past the bend), the Setos' narrow new house (home 2), the fire brigade's shed and its watch tower, a car park. Behind them the Tamakis'
white boards and ivy, a vegetable patch, the blue-roofed Wakuis. The cross lane is z 24..29. South of it: the park with its octopus, the Onishis with their
drying deck (home 3), old Mrs Sakai's one storey, the last lane (x 42..47), and the house nobody's lived in for nineteen years.
Ways on: the street (north), both ends of the cross lane (west, east), the last lane (south)."""
from plan import Plan, STEP, TURN, SIDES
import kit
from kit import H

# ---- things done more than once
def big(p, name, x, y, z, f='north'):
    """What the kit cut into blocks, put back together: its first block at x, y, z, the rest to its right and behind it, turned to face f."""
    for n in kit.BLOCKS:
        if n.startswith(name + '_') and n[len(name) + 1:].isdigit():
            i, j, k = map(int, n[-3:])
            for _ in range(TURN[f]): i, k = -k, i
            p.set(x + i, y + j, z + k, n, f)
def stand(p, h, dx, dy, dz, turn=0):
    """A house on its lot, with who's where in it."""
    p.put(h, dx, dy, dz, turn)
    def at(x, y, z):
        for _ in range(turn % 4): x, z = -z, x
        return x + dx, y + dy, z + dz
    for n, x0, y0, z0, x1, y1, z1 in h.zones: a, b = at(x0, y0, z0), at(x1, y1, z1); p.zones.append((n, *(min(a[i], b[i]) for i in range(3)), *(max(a[i], b[i]) for i in range(3))))
    for z, k, c, f, hh, s in h.spots: p.spots.append([z, k, at(*c), SIDES[(TURN[f] + turn) % 4], hh, at(*s)])
def glazed(p, xs, y, z, f='north', along='x'):
    """Panes from floor to head."""
    for i in xs:
        for k, n in enumerate(('shop_glass_foot', 'shop_glass', 'shop_glass_top')): p.set(*((i, y + k, z) if along == 'x' else (z, y + k, i)), n, f)
def sliders(p, xs, y, z, n='slide_glass', f='north', head='shop_glass_top', along='x'):
    for j, i in enumerate(xs): c = (i, y, z) if along == 'x' else (z, y, i); p.set(c[0], y + 2, c[2], head, f); p.door(*c, n, f, 'left' if j % 2 == 0 else 'right')
def timbered(p, x0, x1, z0, z1, y0, y1, P='plaster_cream', foot=True, nx=3, nz=4):
    """Plaster in a frame: boards to the knee, a post every few blocks, a beam along the top."""
    for y in range(y0, y1 + 1):
        a, b = ('dado_' + P,) * 2 if y == y0 and foot else ('cross_' + P, 'beam_' + P) if y == y1 else ('post_' + P, P)
        for x in range(x0, x1 + 1): p.set(x, y, z0, a if (x - x0) % nx == 0 or x == x1 else b); p.set(x, y, z1, a if (x - x0) % nx == 0 or x == x1 else b, 'south')
        for z in range(z0 + 1, z1): p.set(x0, y, z, a if (z - z0) % nz == 0 else b, 'west'); p.set(x1, y, z, a if (z - z0) % nz == 0 else b, 'east')
def wall(p, x0, z0, x1, z1, y=1, high=2, piers=5, pierced=(), foot='home_wall', top='home_wall_top', pier='home_pier', gaps=()):
    """A garden wall of concrete blocks, a pier at each end and every few along; `gaps`: where it's left open."""
    way = 'x' if z0 == z1 else 'z'; a, b = (x0, x1) if way == 'x' else (z0, z1)
    for i in range(a, b + 1):
        if i in gaps: continue
        c = (i, z0) if way == 'x' else (x0, i); post = i in (a, b) or (i - a) % piers == 0 or i + 1 in gaps or i - 1 in gaps
        for k in range(high): p.set(c[0], y + k, c[1], (pier + ('_top' if k == high - 1 else '')) if post else 'home_wall_pierced' if k == high - 1 and i in pierced else top if k == high - 1 else foot, 'north' if way == 'x' else 'east')
def earthen(p, x0, z0, x1, z1, y=1, piers=4, gaps=()):
    """The Kuratas': stone, boards and plaster, tiles along the top."""
    way = 'x' if z0 == z1 else 'z'; a, b = (x0, x1) if way == 'x' else (z0, z1)
    for i in range(a, b + 1):
        if i in gaps: continue
        c = (i, z0) if way == 'x' else (x0, i); f = 'north' if way == 'x' else 'east'; post = i in (a, b) or (i - a) % piers == 0 or i + 1 in gaps or i - 1 in gaps
        p.set(c[0], y, c[1], 'home_earth_corner' if post else 'home_earth_foot', f); p.set(c[0], y + 1, c[1], 'home_earth_post' if post else 'home_earth', f); p.set(c[0], y + 2, c[1], 'home_tilecap_post' if post else 'home_tilecap', f)

def roof(p, x0, x1, z0, z1, y, k, over=2, end=None, side=1):
    """plan's gable, its ridge run out over the ends."""
    p.gable(x0, x1, z0, z1, y, k, over, end, side); h = (z1 - z0) // 2 + over
    for x in (x0, x1): p.set(x, y + h // 2, (z0 + z1) // 2, 'ridge_' + k)

# ---- the houses, each on its own ground: front to the north, turned when it's put on its lot
def kurata():
    """Home 1. Four generations: black boards over cream plaster, a room of mats behind paper and glass, a step chest for a staircase; the bath's by the door."""
    p = Plan('home_kurata'); p.real = True; W, D = 13, 10; Z = 'lanes_home1'
    p.box(0, 0, 0, W, 0, D, 'deck'); p.walls(0, 0, 0, W, 0, D, 'ishigaki'); timbered(p, 0, W, 0, D, 1, 4)
    p.walls(0, 5, 0, W, 7, D, 'wood_charred')
    for y in (5, 6, 7):
        for x in (0, 1, 4, 6, 11, W): p.set(x, y, 0, 'timber_wall'); p.set(x, y, D, 'timber_wall', 'south')
        for z in (3, 7): p.set(0, y, z, 'timber_wall', 'west'); p.set(W, y, z, 'timber_wall', 'east')
    p.box(0, 8, 0, W, 8, D, 'wood_amber'); p.box(1, 4, 1, W - 1, 4, D - 1, 'deck')
    # the front: a veranda on the garden, glass then paper; the door in its porch, a lattice slid across it, the drying balcony over
    p.box(1, 1, 0, 5, 3, 0, None); glazed(p, (1, 3, 5), 1, 0); sliders(p, (2, 4), 1, 0); p.box(0, 0, -1, 5, 0, -1, 'deck')
    for x in (1, 3, 5): p.set(x, 1, 2, 'shoji_panel'); p.set(x, 2, 2, 'shoji_panel')
    p.row(1, 3, 2, ['shoji_panel'] * 5); p.door(2, 1, 2, 'shoji_door'); p.door(4, 1, 2, 'shoji_door', side='right')
    p.box(7, 1, 0, 8, 3, 0, None); p.door(7, 1, 0, 'slide_wood'); p.door(8, 1, 0, 'slide_wood', side='right'); p.row(7, 3, 0, 'timber_beam timber_beam'); p.set(7, 3, -1, 'noren_home')
    p.box(6, 0, -2, 11, 0, -1, 'flagstone'); p.row(7, 0, -3, ['flagstone_slab'] * 3); p.set(3, 0, -2, 'rock_slab')
    # inside, below. The mat room
    p.box(1, 0, 3, 5, 0, 9, 'tatami'); p.box(6, 1, 1, 6, 3, 9, 'plaster_cream')
    for z in (3, 4, 6, 7, 9): p.box(6, 1, z, 6, 2, z, 'fusuma_panel', 'east')
    p.door(6, 1, 5, 'shoji_door', 'east'); p.door(6, 1, 8, 'shoji_door', 'east', 'right')
    p.set(3, 1, 6, 'home_supper'); [p.set(x, 1, z, 'cushion', f) for x, z, f in ((3, 5, 'south'), (3, 7, 'north'), (2, 6, 'east'), (4, 6, 'west'))]
    p.set(1, 1, 9, 'home_ikebana'); p.set(1, 2, 9, 'home_scroll'); p.set(2, 1, 9, 'home_altar'); p.set(1, 1, 4, 'tv', 'east'); p.set(5, 1, 9, 'home_paraffin'); p.set(3, 3, 6, 'home_ceil'); p.set(3, 3, 1, 'lantern_white')
    p.win(4, 2, 5, 3, D, 'south', frame='brown'); p.win(5, 2, 6, 3, 0, 'west', frame='brown')
    # the way in, a step down; coats, shoes, umbrellas; the bath to the right of it
    p.box(7, 0, 1, 8, 0, 2, 'flagstone_l3'); p.box(9, 1, 1, 9, 3, 2, 'plaster_cream'); p.box(9, 1, 3, 12, 3, 3, 'plaster_cream'); p.set(8, 1, 1, 'shoes', 'west'); p.set(8, 3, 2, 'home_ceil'); p.set(9, 2, 4, 'home_coats', 'south'); p.set(12, 1, 4, 'home_washer', 'west'); p.set(10, 3, 4, 'home_ceil')
    p.box(10, 0, 1, 12, 0, 2, 'home_bathtile'); sliders(p, (11,), 1, 3, head='plaster_cream'); p.set(11, 1, 1, 'home_furo'); p.set(12, 1, 1, 'home_furo_lid'); p.set(10, 1, 1, 'home_shower', 'south'); p.set(12, 1, 2, 'basin', 'west'); p.set(11, 3, 2, 'home_ceil')
    p.win(11, 2, 12, 3, 0, frame='brown')
    # the step chest, up along the hall; the kitchen behind it, and out at the back
    p.box(9, 4, 5, 11, 4, 5, None); p.stair(11, 1, 5, 'west', 4, 'home_tansu', 'home_tansu'); p.box(7, 1, 6, 12, 3, 6, 'plaster_cream'); p.door(7, 1, 6, 'shoji_door'); p.set(12, 3, 5, 'walllamp', 'west')
    p.row(7, 1, 9, 'fridge_home home_board sink stove home_rice'); p.set(10, 3, 9, 'hood'); p.set(12, 1, 7, 'home_cupboard', 'west'); p.win(8, 2, 9, 3, D, 'south', frame='brown'); p.box(12, 1, D, 12, 2, D, None); p.door(12, 1, D, 'homedoor', 'south'); p.set(9, 3, 7, 'home_ceil'); p.set(11, 1, 7, 'crate_y', 'south')
    # upstairs: the landing's a reading corner with the balcony before it; the boy's room; the parents'
    p.box(6, 5, 1, 6, 7, 5, 'plaster_cream'); p.box(1, 5, 6, 12, 7, 6, 'plaster_cream'); p.box(10, 5, 7, 10, 7, 9, 'plaster_cream'); p.box(1, 4, 7, 9, 4, 9, 'tatami'); p.door(6, 5, 4, 'shoji_door', 'east'); p.door(7, 5, 6, 'shoji_door'); p.door(12, 5, 6, 'homedoor')
    p.box(7, 5, 0, 10, 7, 0, None); glazed(p, (7, 10), 5, 0); sliders(p, (8, 9), 5, 0); [p.set(x, 5, 4, 'rail_wood') for x in (9, 10, 11)]
    p.set(12, 5, 1, 'bookcase', 'west'); p.set(12, 6, 1, 'bookcase', 'west'); p.set(12, 5, 2, 'bookcase', 'west'); p.set(12, 6, 2, 'bookcase', 'west'); p.set(11, 5, 2, 'chair', 'west'); p.set(10, 5, 2, 'cushion', 'east'); p.set(7, 5, 1, 'home_nanten'); p.set(9, 7, 3, 'home_ceil')
    p.set(1, 5, 1, 'home_bunk'); p.set(1, 5, 2, 'home_bunk_foot'); p.set(3, 5, 5, 'home_kiddesk'); p.set(3, 5, 4, 'chair', 'south'); p.set(5, 6, 2, 'home_satchel', 'west'); p.set(4, 5, 2, 'home_toytrain'); p.set(5, 5, 1, 'bookcase', 'west'); p.set(1, 5, 5, 'wardrobe', 'east'); p.set(5, 6, 5, 'home_drawings'); p.set(3, 7, 3, 'home_ceil'); p.win(2, 6, 3, 7, 0, frame='brown'); p.win(3, 6, 4, 7, 0, 'west', frame='brown')
    p.set(2, 5, 7, 'futon'); p.set(4, 5, 7, 'futon'); p.set(6, 5, 9, 'home_oshiire'); p.set(8, 5, 9, 'wardrobe'); p.set(9, 5, 9, 'wardrobe'); p.set(1, 5, 9, 'desk', 'east'); p.set(4, 7, 8, 'lantern_white'); p.set(8, 7, 7, 'lantern_white'); p.win(4, 6, 5, 7, D, 'south', frame='brown')
    p.set(11, 5, 9, 'toilet'); p.set(12, 5, 9, 'basin'); p.set(11, 7, 8, 'home_ceil'); p.win(11, 6, 12, 7, D, 'south', frame='brown'); p.win(3, 6, 4, 7, W, 'east', frame='brown')
    # the skirt of tiles between the floors, cut for the balcony; the balcony's posts carry the bamboo the washing hangs from
    p.skirt(0, W, 0, D, 5, 'grey'); p.box(6, 5, -2, 11, 5, -1, None); p.box(6, 4, -2, 11, 4, -1, 'deck')
    for x in (6, 11): p.box(x, 1, -2, x, 3, -2, 'timber'); p.box(x, 5, -2, x, 7, -2, 'timber')
    for x in range(7, 11): p.set(x, 5, -2, 'home_rail_quilt' if x == 9 else 'rail_wood'); p.set(x, 7, -2, 'bar_bamboo', 'x')
    for x, f in ((6, 'west'), (11, 'east')): p.set(x, 5, -1, 'rail_wood', f)
    p.set(7, 6, -2, 'home_wash_shirts'); p.set(8, 6, -2, 'home_wash_towels'); p.set(10, 6, -2, 'home_wash_school'); p.set(9, 3, -1, 'downlight')
    roof(p, 0, W, 0, D, 8, 'grey', end='wood_charred'); p.set(10, 11, 7, 'aerial')
    p.set(5, 1, D + 1, 'unit', 'south'); p.set(6, 1, D + 1, 'home_gas', 'south'); p.set(3, 1, D + 1, 'home_heater', 'south')
    p.box(3, 0, D + 1, 6, 0, D + 1, 'concrete'); p.set(12, 0, D + 1, 'flagstone'); p.set(12, 0, D + 2, 'flagstone_slab')
    p.set(9, 2, -1, 'home_name_kurata'); p.set(10, 1, -1, 'home_nanten'); p.set(6, 1, -1, 'home_milk'); p.set(10, 1, -2, 'home_umbrellas')
    p.zone(Z, 0, -2, W, D, 0, 9); [p.spot(Z, 'cook', x, 1, 8, 'south') for x in (8, 10)]; p.spot(Z, 'stand', 8, 5, -1); p.spot(Z, 'stand', 2, 1, -1)
    p.check((0, 4), [(3, 2, 5), (9, 2, 8), (3, 6, 3), (5, 6, 8), (11, 2, 2)], [((7, 1, -1), c) for c in ((3, 1, 4), (9, 1, 8), (11, 1, 2), (12, 1, 11), (4, 5, 3), (6, 5, 7), (12, 5, 8), (8, 5, -1))]); return p

def matsubaya():
    """The sweet shop: penny sweets in trays, toys on cards, ice cream; the tobacco window on its corner. The old lady's room's behind the paper screen."""
    p = Plan('home_matsubaya'); p.real = True; W, D = 8, 8; Z = 'lanes_shop'
    p.box(0, 0, 0, W, 0, D, 'home_porch'); p.walls(0, 1, 0, W, 3, D, 'wood_charred'); p.walls(0, 4, 0, W, 7, D, 'home_sage'); p.box(1, 4, 1, 7, 4, 7, 'deck'); p.box(0, 8, 0, W, 8, D, 'wood_amber')
    for y in (1, 2, 3):
        for x in (0, 6, W): p.set(x, y, 0, 'timber_wall'); p.set(x, y, D, 'timber_wall', 'south')
        for z in (4, 7): p.set(W, y, z, 'timber_wall', 'east')
    p.box(1, 1, 0, 5, 3, 0, None); glazed(p, (1, 2, 5), 1, 0); sliders(p, (3, 4), 1, 0); p.set(7, 2, 0, 'home_kiosk'); p.box(W, 1, 2, W, 3, 3, None); glazed(p, (2, 3), 1, W, 'east', 'z')
    for x in range(1, 7): p.set(x, 3, -1, 'play_awning')
    p.set(4, 4, -1, 'home_shop'); p.set(8, 3, -1, 'home_tobacco')
    for z in (2, 3, 4): p.set(1, 1, z, 'home_sweets', 'east'); p.set(1, 3, z, 'home_toys', 'east')
    p.set(4, 1, 3, 'home_sweets'); p.set(5, 1, 3, 'home_sweets'); p.set(4, 1, 4, 'home_sweets', 'south'); p.set(5, 1, 4, 'home_sweets', 'south'); p.set(7, 1, 1, 'home_icebox', 'west'); p.set(7, 1, 4, 'fridge', 'west'); p.set(1, 1, 6, 'shelf', 'east'); p.set(1, 2, 6, 'shelf', 'east')
    p.set(4, 1, 6, 'counter'); p.set(5, 1, 6, 'counter'); p.set(6, 1, 6, 'counter'); p.set(6, 2, 6, 'till', 'south'); p.row(2, 1, 7, 'shoji_panel shoji_panel'); p.row(2, 2, 7, 'shoji_panel shoji_panel'); p.set(4, 1, 7, 'home_paraffin')
    for x, z in ((3, 2), (6, 3), (3, 5), (5, 7)): p.set(x, 3, z, 'pendant')
    p.real = False; p.win(1, 6, 2, 7, 0, glass='sky_c', frame='brown'); p.win(5, 6, 6, 7, 0, frame='brown', glass='room'); p.win(5, 6, 6, 7, W, 'east', frame='brown', glass='sky_c'); p.win(3, 6, 4, 7, D, 'south', frame='brown'); roof(p, 0, W, 0, D, 8, 'brown', 1, 'home_sage')
    p.set(3, 6, -1, 'unit'); p.set(8, 6, -1, 'drain'); [p.set(8, y, -1, 'drain') for y in (4, 5, 7)]
    p.zone(Z, 0, 0, W, D, 1, 3); p.spot(Z, 'work', 5, 1, 7); p.spot(Z, 'buy', 5, 1, 5, 'south')
    for x, z, f in ((2, 2, 'west'), (2, 4, 'west'), (4, 2, 'south'), (4, 5, 'north'), (6, 1, 'east')): p.spot(Z, 'browse', x, 1, z, f)
    p.check((0, 4), [(3, 2, 3)], [((3, 1, -1), c) for c in ((5, 1, 7), (5, 1, 5), (2, 1, 2))]); return p

def tamaki():
    """White boards, three floors under one steep roof, ivy over the half that never gets the sun. (Gable to the lane: it's drawn the way it stands, facing east.)
    Nobody's in: the parcel man's been, and left a slip and the parcel."""
    p = Plan('home_tamakis'); W, D = 10, 10
    p.box(0, 0, 0, W, 0, D, 'concrete'); p.walls(0, 1, 0, W, 9, D, 'home_clap'); p.walls(0, 1, 0, W, 1, D, 'tile_slate'); p.walls(0, 4, 0, W, 4, D, 'siding')
    p.set(W, 1, 2, 'home_out', 'east'); p.set(W, 2, 2, 'home_out_up', 'east'); p.box(W + 1, 3, 1, W + 1, 3, 3, 'concrete_dark_slab', half='top'); p.set(W + 1, 2, 3, 'home_name_tamaki', 'east')
    for y in (2, 6): p.win(5, y, 6, y + 1, W, 'east', glass='sky_c')
    p.win(2, 6, 3, 7, W, 'east'); p.set(W + 1, 11, 5, 'vent', 'east')
    for z in (4, 5, 6, 7): p.set(W + 1, 5, z, 'ledge', 'west'); p.set(W + 1, 6, z, 'balcony_rail_corner' if z in (4, 7) else 'balcony_rail', 'west' if z != 7 else 'north')
    for y in (2, 6): p.win(6, y, 7, y + 1, D, 'south')
    p.win(3, 6, 4, 7, 0, 'west'); p.win(7, 6, 8, 7, 0, glass='sky_c')
    p.box(0, 10, 0, W, 10, D, 'wood_amber'); p.walls(0, 9, 0, W, 10, D, 'home_clap'); roof(p, 0, W, 0, D, 10, 'grey', 1, 'home_clap')
    p.set(3, 14, 5, 'aerial')
    # the ivy: up the corner by the cross lane, thick at its foot, thinner as it goes, trailing back down over the boards from under the eave
    for i in range(11):
        for f, c in (('east', lambda y: (W + 1, y, D - i)), ('south', lambda y: (W - i, y, D + 1))):
            top = 10.5 - i * i * (.16 if f == 'east' else .3) + 2.4 * H(i, 7, ord(f[0]))
            for y in range(1, 11):
                if y < top and c(y) not in p.at and not p.at.get((c(y)[0] - (f == 'east'), y, c(y)[2] - (f == 'south')), ('',))[0].startswith('win_'): p.set(*c(y), 'home_ivy' if y < top - 2 and i < 5 else 'home_ivy_b' if y < top - 1 else 'home_ivy_end', f)
    p.check((0, 4)); return p

def seto():
    """Home 2. Nine wide and three floors: a garage and the bath at the foot, one long room over them with a balcony cut into the front, bedrooms over that, and the
    roof, which is theirs too: chairs, tomatoes, the washing and all the sky there is."""
    p = Plan('home_seto'); p.real = True; W, D = 9, 11; Z = 'lanes_home2'; P = 'plaster_white'
    p.box(0, 0, 0, W, 0, D, 'concrete'); p.walls(0, 1, 0, W, 4, D, 'tile_slate'); p.walls(0, 5, 0, W, 12, D, P); p.box(1, 4, 1, W - 1, 4, D - 1, 'deck'); p.box(1, 8, 1, W - 1, 8, D - 1, 'deck'); p.box(1, 12, 1, W - 1, 12, D - 1, 'home_porch')
    p.box(6, 5, 0, W, 12, 0, 'wood_amber'); p.box(W, 5, 1, W, 12, 1, 'wood_amber')
    # the foot: the garage, and the door in a corner cut out beside it
    p.box(1, 1, 0, 4, 3, 0, None); [p.door(x, 1, 0, 'garage_wood') for x in range(1, 5)]; p.box(5, 1, 1, 5, 3, 10, P); p.box(1, 1, 7, 4, 3, 7, P)
    p.box(6, 1, 0, 8, 3, 0, None); p.box(6, 1, 1, 8, 3, 1, 'wood_amber'); p.door(7, 1, 1, 'homedoor'); p.set(8, 2, 0, 'home_name_seto'); p.set(6, 1, 0, 'plant_2'); p.set(7, 3, 0, 'downlight'); p.box(6, 0, 2, 8, 0, 10, 'deck'); p.box(6, 0, 2, 8, 0, 2, 'flagstone_l3')
    p.set(6, 1, 3, 'shoes', 'east'); p.set(6, 2, 5, 'home_coats', 'east'); p.set(6, 1, 10, 'plant_1'); p.set(7, 3, 3, 'home_ceil'); p.set(7, 3, 9, 'home_ceil')
    p.set(1, 1, 2, 'bike', 'south'); p.set(1, 1, 5, 'home_bike_kid', 'south'); p.set(4, 1, 5, 'workbench', 'west'); p.set(4, 2, 5, 'tool_wall', 'west'); p.set(2, 1, 6, 'home_crates'); p.set(3, 1, 6, 'home_crates'); p.set(2, 2, 6, 'home_crates'); p.set(4, 1, 3, 'tyres'); p.set(3, 1, 3, 'oil_stain'); p.set(2, 3, 3, 'strip_light'); p.set(3, 3, 5, 'strip_light')
    p.box(1, 0, 8, 4, 0, 10, 'home_bathtile'); p.door(5, 1, 9, 'homedoor', 'east'); p.box(5, 3, 9, 5, 3, 9, P); p.set(1, 1, 10, 'home_furo'); p.set(2, 1, 10, 'home_furo_lid'); p.set(3, 1, 10, 'home_shower'); p.set(4, 1, 10, 'toilet'); p.set(1, 1, 8, 'home_washer', 'south'); p.set(2, 1, 8, 'basin', 'south'); p.set(3, 3, 9, 'home_ceil'); p.win(3, 2, 4, 3, D, 'south', frame='dark')
    # the stairs, one flight over another up the east wall
    for y in (1, 5, 9): p.box(8, y + 3, 4, 8, y + 3, 6, None); p.stair(8, y, 4, 'south', 4, 'deck', 'wood_amber' if y == 1 else None)
    for y in (5, 9): [p.set(7, y, z, 'balcony_rail', 'west') for z in (4, 5, 6)]
    # over the garage: one room from the balcony to the kitchen
    p.box(1, 5, 0, 5, 7, 1, None); p.box(6, 5, 1, 6, 7, 2, P); glazed(p, (1, 2, 5), 5, 2); sliders(p, (3, 4), 5, 2); [p.set(x, 5, 0, 'balcony_rail_corner' if x in (1, 5) else 'home_rail_futon' if x == 4 else 'balcony_rail', 'south' if x < 5 else 'west') for x in range(1, 6)]; p.set(1, 5, 1, 'aircon', 'east'); p.set(3, 7, 1, 'downlight')
    p.row(1, 5, 10, 'fridge_home home_board sink stove home_rice home_cupboard'); p.set(4, 7, 10, 'hood'); p.set(3, 5, 7, 'court_table_set'); [p.set(x, 5, z, 'chair', f) for x, z, f in ((2, 7, 'east'), (4, 7, 'west'), (3, 6, 'south'))]; p.set(1, 5, 4, 'tv', 'east'); p.set(5, 5, 4, 'sofa', 'west'); p.set(5, 5, 5, 'sofa', 'west'); p.set(1, 5, 6, 'bookcase', 'east'); p.set(1, 5, 3, 'plant_2'); p.set(3, 5, 4, 'home_toytrain'); p.set(8, 5, 1, 'desk', 'south'); p.set(8, 5, 2, 'chair', 'north'); p.set(7, 5, 10, 'bookcase'); p.set(8, 5, 10, 'home_nanten')
    p.set(3, 7, 7, 'pendant'); p.set(3, 7, 4, 'home_ceil'); p.set(6, 7, 4, 'home_ceil'); p.set(6, 7, 9, 'home_ceil'); p.win(7, 6, 8, 7, 0, 'west', frame='dark'); p.win(7, 6, 8, 7, 0, frame='dark'); p.win(3, 6, 4, 7, D, 'south', frame='dark')
    # the bedrooms: hers to the street, theirs behind
    p.box(6, 9, 1, 6, 11, 10, P); p.box(1, 9, 6, 5, 11, 6, P); p.door(6, 9, 4, 'homedoor', 'east'); p.door(6, 9, 8, 'homedoor', 'east')
    p.set(1, 9, 1, 'home_bed'); p.set(1, 9, 2, 'home_bed_head'); p.set(3, 9, 5, 'home_kiddesk'); p.set(3, 9, 4, 'chair', 'south'); p.set(5, 10, 2, 'home_satchel', 'west'); p.set(5, 9, 5, 'bookcase'); p.set(1, 9, 5, 'wardrobe', 'east'); p.set(5, 9, 1, 'cushion'); p.set(3, 9, 2, 'home_toytrain'); p.set(1, 10, 4, 'home_drawings', 'east'); p.set(3, 11, 3, 'home_ceil')
    p.set(2, 9, 9, 'home_bed'); p.set(3, 9, 9, 'home_bed'); p.set(2, 9, 10, 'home_bed_head'); p.set(3, 9, 10, 'home_bed_head'); p.set(5, 9, 10, 'wardrobe'); p.set(1, 9, 7, 'home_oshiire', 'south'); p.set(3, 9, 7, 'glass_mirror', 'south'); p.set(1, 10, 10, 'walllamp'); p.set(3, 11, 8, 'home_ceil')
    p.set(8, 9, 1, 'chair', 'north'); p.set(7, 9, 10, 'home_nanten'); p.set(7, 11, 2, 'home_ceil'); p.set(7, 11, 9, 'home_ceil')
    p.win(1, 10, 2, 11, 0, frame='dark'); p.win(4, 10, 5, 11, 0, frame='dark'); p.win(7, 10, 8, 11, 0, frame='dark'); p.win(7, 10, 8, 11, 0, 'west', frame='dark'); p.win(3, 10, 4, 11, D, 'south', frame='dark')
    # the roof: up through a box of its own; glass round it, and what they do up there
    p.walls(6, 13, 3, 9, 15, 9, P); p.box(6, 16, 3, 9, 16, 9, 'concrete_dark_slab', half='bottom'); p.door(6, 13, 8, 'homedoor', 'west'); p.set(7, 15, 7, 'home_ceil'); [p.set(7, 13, z, 'balcony_rail', 'west') for z in (4, 5, 6)]
    for x in range(W + 1): p.set(x, 13, 0, 'parapet', 'south'); p.set(x, 13, D, 'parapet')
    for z in range(1, D): p.set(0, 13, z, 'parapet', 'east'); (z < 3 or z > 9) and p.set(W, 13, z, 'parapet', 'west')
    p.set(2, 13, 3, 'court_table'); p.set(1, 13, 3, 'chair', 'east'); p.set(3, 13, 3, 'chair', 'west'); p.set(2, 13, 2, 'chair', 'south'); p.set(1, 13, 1, 'planter'); p.set(2, 13, 1, 'planter'); p.set(8, 13, 1, 'planter'); p.set(5, 15, 5, 'walllamp', 'west'); p.set(8, 17, 5, 'home_dish', 'south')
    for z in (6, 10): p.set(3, 13, z, 'home_drypost'); p.set(3, 14, z, 'home_drypost_mid'); p.set(3, 15, z, 'home_drypost_top', 'east')
    for z in (7, 8, 9): p.set(3, 15, z, 'bar_steel', 'z')
    p.set(3, 14, 7, 'home_wash_sheet', 'east'); p.set(3, 14, 9, 'home_wash_socks', 'east')
    [p.set(W + 1, y, 10, 'drain', 'east') for y in range(1, 13)]
    p.zone(Z, 0, 0, W, D, 0, 16); [p.spot(Z, 'cook', x, 5, 9, 'south') for x in (2, 4)]; p.spot(Z, 'work', 3, 1, 5, 'east'); p.spot(Z, 'stand', 3, 5, 1); p.spot(Z, 'stand', 1, 13, 5, 'west')
    p.check((0, 4, 8), [(3, 2, 5), (3, 2, 9), (3, 6, 5), (3, 10, 3), (3, 10, 8), (7, 14, 7)], [((7, 1, 0), c) for c in ((3, 1, 9), (3, 5, 1), (4, 5, 9), (4, 9, 3), (4, 9, 9), (5, 13, 8))]); return p

def onishi():
    """Home 3. Sprayed mortar and brown tin, 1978: the bath and the rest of the plumbing in a lean-to, and on the lean-to's roof the drying deck, which has its own
    steel stair from the back yard as well as the door from the landing."""
    p = Plan('home_onishi'); p.real = True; W, D = 13, 10; Z = 'lanes_home3'; M = 'home_mortar'; T = 'home_tin'
    p.box(0, 0, 2, 3, 0, D, 'home_bathtile'); p.box(4, 0, 0, W, 0, D, 'deck'); p.walls(0, 1, 2, 4, 3, D, T); p.walls(4, 1, 0, W, 7, D, M); p.walls(4, 1, 0, W, 1, D, 'home_cb'); p.box(4, 1, 3, 4, 3, D - 1, M); p.box(5, 4, 1, W - 1, 4, D - 1, 'deck'); p.box(0, 4, 2, 3, 4, D, 'concrete'); p.box(4, 8, 0, W, 8, D, 'wood_amber')
    # in at the front: hall, stairs, and one long room to the right with the family in it
    p.box(6, 1, 0, 6, 2, 0, None); p.door(6, 1, 0, 'homedoor'); p.box(5, 0, 1, 7, 0, 1, 'paving_l3'); p.set(7, 1, 1, 'shoes', 'west'); p.set(5, 1, 1, 'home_umbrellas'); p.set(5, 2, 3, 'home_coats', 'east'); p.box(8, 1, 1, 8, 3, 9, 'plaster_cream'); p.door(8, 1, 8, 'shoji_door', 'west')
    p.box(7, 4, 4, 7, 4, 5, None); p.box(7, 4, 3, 7, 4, 5, None); p.stair(7, 1, 3, 'south', 4, 'deck'); p.set(6, 3, 2, 'home_ceil'); p.set(5, 3, 8, 'home_ceil')
    p.set(12, 1, 3, 'tv', 'west'); p.set(10, 1, 3, 'kotatsu'); p.set(10, 1, 2, 'cushion', 'south'); p.set(10, 1, 4, 'cushion', 'north'); p.set(9, 1, 3, 'sofa', 'east'); p.set(9, 1, 1, 'bookcase', 'east'); p.set(12, 1, 1, 'plant_1'); p.set(11, 3, 3, 'home_ceil'); p.set(9, 2, 5, 'posters', 'east')
    for z, n in ((5, 'home_cupboard'), (6, 'fridge_home'), (7, 'sink'), (8, 'stove'), (9, 'home_board')): p.set(12, 1, z, n, 'west')
    p.set(12, 3, 8, 'hood', 'west'); p.set(10, 1, 6, 'table'); p.set(9, 1, 6, 'chair', 'east'); p.set(10, 1, 7, 'chair', 'north'); p.set(10, 3, 7, 'home_ceil'); p.box(9, 1, D, 10, 3, D, None); sliders(p, (9, 10), 1, D, f='south'); p.win(10, 2, 11, 3, 0, frame='brown'); p.win(7, 2, 8, 3, W, 'east', frame='brown')
    # the lean-to: the bath and the machine, then the smallest room
    p.box(1, 1, 7, 3, 3, 7, 'plaster_white'); p.door(4, 1, 5, 'homedoor', 'east'); p.door(4, 1, 8, 'homedoor', 'east'); p.set(1, 1, 3, 'home_furo'); p.set(2, 1, 3, 'home_furo_lid'); p.set(3, 1, 3, 'home_shower', 'south'); p.set(1, 1, 6, 'home_washer'); p.set(2, 1, 6, 'basin'); p.set(2, 3, 5, 'home_ceil'); p.set(1, 1, 8, 'toilet', 'east'); p.set(1, 1, 9, 'home_crates'); p.set(2, 1, 9, 'home_crates'); p.set(2, 3, 8, 'home_ceil'); p.win(1, 2, 2, 3, 2, frame='brown')
    # upstairs: a landing with a desk under the window, the children's room, the parents'
    p.box(8, 5, 1, 8, 7, 9, 'plaster_cream'); p.box(9, 5, 5, 12, 7, 5, 'plaster_cream'); p.door(8, 5, 2, 'homedoor', 'west'); p.door(8, 5, 8, 'shoji_door', 'west'); [p.set(6, 5, z, 'balcony_rail', 'west') for z in (3, 4, 5)]
    p.set(5, 5, 1, 'desk', 'south'); p.set(5, 5, 2, 'chair', 'north'); p.set(7, 5, 9, 'bookcase'); p.set(6, 5, 9, 'bookcase'); p.set(6, 6, 9, 'bookcase'); p.set(6, 7, 7, 'home_ceil'); p.set(6, 7, 2, 'home_ceil'); p.win(6, 6, 7, 7, 0, frame='brown')
    p.set(9, 5, 3, 'home_bunk'); p.set(9, 5, 4, 'home_bunk_foot'); p.set(12, 5, 3, 'home_kiddesk', 'west'); p.set(11, 5, 3, 'chair', 'east'); p.set(12, 5, 4, 'bookcase', 'west'); p.set(12, 5, 1, 'wardrobe', 'west'); p.set(11, 6, 4, 'home_drawings'); p.set(12, 6, 2, 'home_satchel', 'west'); p.set(10, 5, 2, 'home_toytrain'); p.set(11, 7, 2, 'home_ceil'); p.win(10, 6, 11, 7, 0, frame='brown')
    p.box(9, 4, 6, 12, 4, 9, 'tatami'); p.set(10, 5, 6, 'futon'); p.set(12, 5, 6, 'futon'); p.set(9, 5, 9, 'home_oshiire'); p.set(12, 5, 9, 'wardrobe', 'west'); p.set(11, 7, 7, 'lantern_white'); p.win(10, 6, 11, 7, D, 'south', frame='brown'); p.win(7, 6, 8, 7, W, 'east', frame='brown')
    # the drying deck: a clear roof over half of it, a pole down the middle, bedding along the rail
    p.box(4, 5, 7, 4, 7, 8, None); sliders(p, (7, 8), 5, 4, f='west', along='z')
    for x in range(1, 4): p.set(x, 5, 2, 'balcony_rail', 'south'); p.set(x, 5, D, 'balcony_rail')
    for z in range(3, D): p.set(0, 5, z, 'home_rail_futon' if z in (4, 5, 8) else 'balcony_rail', 'east')
    p.set(0, 5, 2, 'balcony_rail_corner', 'south')
    for z in range(2, 7): [p.set(x, 7, z, 'clear_roof') for x in (0, 1, 2, 3)]
    p.set(3, 7, 9, 'walllamp', 'west')
    for z in (3, 9): p.set(2, 5, z, 'home_drypost'); p.set(2, 6, z, 'home_drypost_top', 'east')
    [p.set(2, 6, z, 'bar_steel', 'z') for z in range(4, 9)]
    p.set(2, 5, 4, 'home_wash_towels', 'east'); p.set(2, 5, 6, 'home_wash_shirts', 'east'); p.set(2, 5, 7, 'home_wash_socks', 'east'); p.set(3, 5, 3, 'home_asagao')
    # its stair: up the back wall, a landing on two posts
    for i in range(4): p.set(4 - i, 1 + i, D + 1, 'grate_step', 'west')
    p.set(0, 4, D + 1, 'grate'); p.set(0, 5, D + 1, 'rail_steel_corner', 'east'); p.set(0, 5, D, None); p.box(0, 1, D + 2, 0, 5, D + 2, 'post_steel'); p.set(-1, 1, D + 1, None)
    roof(p, 4, W, 0, D, 8, 'blue', end=M); p.set(11, 12, 4, 'aerial')
    p.set(5, 5, -1, 'unit'); p.set(12, 1, D + 1, 'home_gas', 'south'); p.set(11, 1, D + 1, 'home_heater', 'south'); p.set(5, 2, -1, 'home_name_onishi'); p.set(7, 1, -1, 'home_post')
    p.box(5, 3, -1, 7, 3, -1, 'concrete_dark_slab', half='top'); p.box(5, 0, -1, 7, 0, -1, 'home_porch'); [p.set(14, y, 1, 'drain', 'east') for y in range(1, 8)]
    p.zone(Z, 0, 0, W, D, 0, 9); [p.spot(Z, 'cook', 11, 1, z, 'east') for z in (7, 9)]; p.spot(Z, 'stand', 1, 5, 6, 'west'); p.spot(Z, 'stand', 3, 5, 5, 'west')
    p.check((0, 4), [(9, 2, 4), (6, 2, 6), (2, 2, 4), (11, 6, 2), (11, 6, 7), (5, 6, 5)], [((6, 1, -1), c) for c in ((11, 1, 9), (3, 1, 5), (3, 1, 8), (10, 5, 1), (11, 5, 7), (1, 5, 6), (5, 5, 3))] + [((5, 1, D + 1), (1, 5, 9))]); return p

def sakai():
    """Old Mrs Sakai's: one storey, wide eaves, a veranda she's always on; the paper screens behind it lit from noon because she can't see to sew."""
    p = Plan('home_sakai'); W, D = 7, 8; P = 'plaster_white'
    p.box(0, 0, 0, W, 0, D, 'deck'); timbered(p, 0, W, 0, D, 1, 3, P); p.box(0, 4, 0, W, 4, D, 'wood_amber'); p.box(1, 1, 0, 4, 3, 0, None); p.box(0, 0, -1, 5, 0, -1, 'deck')
    for x in range(1, 5):
        for y in (1, 2, 3): p.set(x, y, 1, 'shoji_panel' if y > 1 else 'fusuma_panel')
    p.box(5, 1, 0, 5, 3, 0, 'timber_wall'); p.set(6, 1, 0, 'home_lattdoor'); p.set(6, 2, 0, 'home_lattdoor_up'); p.set(0, 1, -1, 'timber'); p.set(0, 2, -1, 'timber'); p.set(0, 3, -1, 'timber')
    p.win(3, 2, 4, 3, D, 'south', glass='room', frame='brown'); p.win(5, 2, 6, 3, W, 'east', glass='sky_c', frame='brown'); roof(p, 0, W, 0, D, 4, 'grey', end=P)
    p.set(3, 1, 0, 'cushion'); p.set(2, 1, -1, 'home_cat_loaf'); p.set(4, 1, 0, 'home_ikebana'); p.set(1, 1, 0, 'cushion'); p.set(4, 3, 0, 'lantern_white'); p.set(W + 1, 1, 3, 'home_gas', 'east'); p.set(W + 1, 1, 2, 'home_heater', 'east')
    p.zone('lanes_sakai', 0, -2, W, 0, 0, 3); p.check(); return p

def wakui():
    """The Wakuis are at her mother's while the roof's done: tiles off, a blue sheet over the hole, papers on the step; the scaffold's up one side of the house."""
    p = Plan('home_wakui'); W, D = 11, 8
    p.box(0, 0, 0, W, 0, D, 'concrete'); p.walls(0, 1, 0, W, 3, D, 'tile_cream'); p.walls(0, 4, 0, W, 4, D, 'concrete_dark'); p.walls(0, 5, 0, W, 7, D, 'plaster_white'); p.box(0, 8, 0, W, 8, D, 'wood_amber')
    p.set(3, 1, 0, 'home_lattdoor'); p.set(3, 2, 0, 'home_lattdoor_up'); p.box(2, 3, -1, 4, 3, -1, 'concrete_dark_slab', half='top'); p.box(2, 0, -1, 4, 0, -1, 'home_porch'); p.set(2, 1, -1, 'home_papers'); p.set(4, 1, -1, 'plant_1')
    for y in (2, 6): p.win(7, y, 8, y + 1, 0, glass='sky_c')
    p.win(2, 6, 3, 7, 0); p.win(7, 6, 8, 7, D, 'south'); p.win(7, 2, 8, 3, D, 'south'); p.win(3, 6, 4, 7, 0, 'west', glass='sky_c')
    for x, w in ((6, 1), (9, 1)): p.set(x, 2, 0, 'home_amado'); p.set(x, 3, 0, 'home_amado'); p.set(x, 6, 0, 'home_amado'); p.set(x, 7, 0, 'home_amado')
    roof(p, 0, W, 0, D, 8, 'blue', end='plaster_white')
    for c, (n, f, h) in list(p.at.items()): # (the half of it nearest the scaffold)
        if n in ('roof_lo_blue', 'roof_hi_blue') and c[0] >= 5: p.at[c] = (('home_tarp' if c[2] < 4 and 6 <= c[0] <= 10 else 'home_batten') + n[4:7], f, h)
    # the scaffold: tubes and boards, two lifts, a ladder through each; one board not tied down
    for z in (-1, 3, 7):
        for x in (13, 15): p.box(x, 1, z, x, 10, z, 'bar_steel', 'y')
    for y in (4, 8):
        for z in range(-1, 8):
            if z in (-1, 3, 7): p.set(14, y, z, 'home_plank'); continue
            for x in (13, 14, 15): p.set(x, y, z, 'home_plank' if x < 15 else 'bar_steel', 'north' if x < 15 else 'z')
            p.set(15, y + 1, z, 'bar_steel', 'z')
        for z in (-1, 7): p.set(14, y + 1, z, 'bar_steel', 'x')
    p.set(14, 4, 5, 'play_loose'); p.set(14, 8, 1, 'play_loose')
    p.set(13, 4, 6, None); p.box(13, 1, 6, 13, 5, 6, 'home_ladder', 'y'); p.set(13, 8, 0, None); p.box(13, 5, 0, 13, 9, 0, 'home_ladder', 'y')
    for z in (1, 5): p.box(12, 4, z, 12, 4, z, 'bar_steel', 'x')
    p.box(12, 0, -1, 15, 0, 8, 'gravel'); p.set(13, 1, 1, 'home_tilestack'); p.set(14, 1, 2, 'home_tilestack', 'east'); p.set(13, 1, 4, 'home_tilestack'); p.set(12, 1, 8, 'home_gas', 'north')
    p.set(1, 1, D + 1, 'unit', 'south'); p.set(4, 1, D + 1, 'unit', 'south'); [p.set(-1, y, 7, 'drain', 'west') for y in range(1, 8)]
    p.check((0, 4)); return p

def kawabe():
    """Nobody's lived here for nineteen years, yet a lamp's lit. The dolls were set out on their red steps one March and never put away; the ceiling's come down over
    them. Up the dolls' steps, through it, and a rope goes up again, to where someone about nine years old has a camp under the ridge."""
    p = Plan('home_kawabe'); W, D = 11, 10; P = 'home_oldwall'; C = 'wood_charred'
    p.box(0, 0, 0, W, 0, D, C); p.walls(0, 1, 0, W, 3, D, P); p.walls(0, 1, 0, W, 1, D, C); p.walls(0, 4, 0, W, 7, D, C); p.box(1, 4, 1, W - 1, 4, D - 1, C)
    for y in range(1, 8):
        for x in (0, 4, 8, W): p.set(x, y, 0, 'timber_wall'); p.set(x, y, D, 'timber_wall', 'south')
        for z in (3, 7): p.set(W, y, z, 'timber_wall', 'east')
    p.set(6, 1, 0, 'home_condemn'); p.set(6, 2, 0, 'home_condemn_up'); p.row(5, 3, -1, ['roof_eave_brown'] * 3)
    for x, y, z, f in ((2, 2, 0, 'north'), (3, 2, 0, 'north'), (2, 6, 0, 'north'), (3, 6, 0, 'north'), (9, 6, 0, 'north'), (10, 6, 0, 'north'), (2, 6, D, 'south'), (3, 6, D, 'south'), (6, 2, D, 'south'), (7, 2, D, 'south')):
        for k in (0, 1): p.set(x, y + k, z, 'home_boarded' if H(x, y, z) < .7 or k == 0 else 'home_amado', f)
    p.box(9, 1, 0, 10, 3, 0, 'home_amado')
    p.box(0, 1, 2, 0, 2, 2, None); p.set(0, 1, 2, 'home_loose_board', 'west'); # (someone's prised two boards off, a child's width)
    # the room of the dolls
    p.box(1, 0, 1, 6, 0, 9, 'home_oldmat'); p.box(7, 1, 1, 7, 3, 9, P); p.box(7, 1, 4, 7, 2, 4, None)
    p.box(2, 4, 5, 4, 4, 8, None)
    for x in (2, 3, 4): p.set(x, 1, 5, 'home_hina1', 'south'); p.set(x, 2, 6, 'home_hina1', 'south'); p.set(x, 3, 7, 'home_hina', 'south'); p.set(x, 1, 6, 'home_felt'); p.box(x, 1, 7, x, 2, 7, 'home_felt'); p.box(x, 1, 8, x, 3, 8, 'home_felt'); p.set(x, 4, 8, 'home_hina_top')
    for x in (1, 5): p.set(x, 1, 6, 'home_bonbori')
    p.set(6, 1, 9, 'home_sheeted'); p.set(1, 1, 9, 'wardrobe'); p.set(5, 1, 2, 'home_rubble'); p.set(1, 1, 4, 'home_rubble', 'east'); p.set(6, 3, 9, 'home_web'); p.set(1, 3, 1, 'home_web', 'south'); p.set(6, 1, 1, 'home_papers'); p.set(6, 2, 6, 'posters', 'west')
    p.set(9, 1, 9, 'home_sheeted'); p.set(10, 1, 9, 'home_sheeted'); p.set(10, 1, 3, 'fridge_home', 'west'); p.set(10, 1, 5, 'sink', 'west'); p.set(10, 1, 6, 'stove', 'west'); p.set(8, 1, 8, 'home_rubble'); p.set(9, 3, 5, 'home_web', 'west'); p.set(8, 1, 2, 'chair', 'east'); p.set(9, 3, 4, 'home_ceil')
    # over it: half a floor
    for x, z in ((6, 2), (7, 2), (6, 3), (8, 7), (9, 7), (9, 8)): p.set(x, 4, z, None)
    for x, z in ((5, 7), (6, 7), (7, 3), (8, 6)): p.set(x, 4, z, 'play_loose')
    p.set(10, 5, 9, 'wardrobe'); p.set(1, 5, 1, 'home_sheeted', 'south'); p.set(3, 5, 2, 'home_rubble'); p.set(9, 5, 3, 'home_rubble', 'east'); p.set(10, 7, 1, 'home_web', 'south'); p.set(1, 5, 4, 'bookcase', 'east'); p.set(6, 5, 4, 'home_camplamp')
    # the camp under the ridge
    roof(p, 0, W, 0, D, 8, 'brown', end=C); p.box(6, 8, 3, 10, 8, 7, 'wood_amber'); p.box(4, 6, 5, 4, 10, 5, 'line_rope', 'y'); p.set(4, 5, 5, None)
    p.set(10, 9, 5, 'home_plan', 'west'); p.set(10, 9, 6, 'home_comics', 'west'); p.set(10, 9, 4, 'home_camplamp'); p.set(9, 9, 6, 'cushion'); p.set(7, 9, 6, 'cushion', 'east'); p.set(8, 9, 6, 'crate_y'); p.set(7, 9, 4, 'home_cat_black', 'south')
    for x in (1, 2, 3): p.box(x, 9, 2, x, 11, 4, None) # (where the roof's gone, and the light comes in)
    p.set(1, 9, 1, 'home_batten_hi'); p.set(2, 9, 1, 'home_batten_hi'); p.set(3, 10, 3, 'home_batten_hi')
    p.box(8, 10, 3, 8, 11, 4, None)
    for i in range(9):
        for y in range(1, 9):
            if y < 8.5 - i * .8 + 2 * H(i, 5): p.set(W + 1, y, D - i, 'home_ivy' if H(i, y, 6) < .7 else 'home_ivy_b', 'east')
        if i < 5: [(W - i, y, D + 1) not in p.at and p.set(W - i, y, D + 1, 'home_ivy' if y < 6 - i else 'home_ivy_end', 'south') for y in range(1, 8 - i)]
    p.check(walks=[((-1, 1, 2), c) for c in ((5, 1, 4), (9, 1, 4), (3, 4, 7), (5, 5, 6), (8, 5, 5))]); return p

# ---- the ground they stand on, and what's between them
def ground(p):
    """Asphalt where it's a lane, with a gutter down the middle that bends when the lane does; concrete, gravel or lawn everywhere else."""
    p.box(0, 0, 0, 69, 0, 53, 'gravel'); p.box(0, 0, -6, 69, 0, -1, 'paving')
    for x in range(70): p.set(x, 0, -6, 'kerb'); p.set(x, 0, -4, 'tactile')
    p.box(31, 0, 0, 36, 0, 12, 'asphalt'); p.box(33, 0, 11, 38, 0, 23, 'asphalt'); p.box(32, 0, 11, 32, 0, 13, 'asphalt'); p.box(0, 0, 24, 69, 0, 29, 'asphalt'); p.box(42, 0, 30, 47, 0, 53, 'asphalt')
    for z in range(0, 11): p.set(33, 0, z, 'drain_grate')
    p.set(33, 0, 11, 'drain_grate', 'east'); p.set(34, 0, 11, 'drain_grate', 'east'); p.set(35, 0, 11, 'drain_grate', 'east')
    for z in range(12, 24): p.set(35, 0, z, 'drain_grate')
    for x in range(0, 70): p.set(x, 0, 24, 'drain_grate', 'east') if not 33 <= x <= 38 else None
    for z in range(30, 54): p.set(47, 0, z, 'drain_grate')
    p.box(33, 0, 24, 47, 0, 29, 'asphalt_red'); [p.set(x, 0, z, 'manhole') for x, z in ((34, 5), (36, 18), (10, 26), (58, 27), (44, 40))]
    for x in range(34, 39): p.set(x, 0, 23, 'crosswalk') # (where you stop: the bar, and the word)
    for x in range(42, 47): p.set(x, 0, 30, 'crosswalk', 'south')
    for k, z in (('to', 16), ('ma', 18), ('re', 20)): p.set(37, 1, z, 'home_mark_' + k, 'south')
    for k, z in (('to', 37), ('ma', 35), ('re', 33)): p.set(43, 1, z, 'home_mark_' + k)
    for z in range(0, 11): p.set(36, 0, z, 'road_edge', 'south')
    for x in range(48, 70): p.set(x, 0, 29, 'road_edge', 'west')
def pole(p, x, z, lamp='north', arms='east', low=('home_pole_guard', 'pole', 'home_pole_plate'), h=10, box=False):
    """A utility pole: guarded at the foot, its address, bolts to climb by, a lamp, a knot of wires, the arms."""
    for y, n in enumerate(low, 1): p.set(x, y, z, n, lamp)
    p.box(x, len(low) + 1, z, x, h - 1, z, 'home_pole_bolts', arms); p.set(x, 6, z, 'street_lamp', lamp); p.set(x, h - 1, z, 'home_pole_tangle', lamp); p.set(x, h, z, 'pole_arms', arms)
    if box: p.set(x, h - 2, z, 'pole_box', arms)
def wires(p, a, b, y, fixed, way='x'):
    for i in range(a + 1, b): p.set(*((i, y, fixed) if way == 'x' else (fixed, y, i)), 'wire' if i in (a + 1, b - 1) else 'wire_low', 'north' if way == 'x' else 'east')

def tree(p, x, z, h, r, leaf, fruit=0, bark='bark', seed=1):
    p.box(x, 1, z, x, h, z, bark); p.blob(x, h + 1, z, r, leaf, .75, seed, .06)
    if fruit:
        for c, b in list(p.at.items()):
            if b[0] == leaf + '_out' and abs(c[0] - x) <= r + 1 and abs(c[2] - z) <= r + 1 and H(*c, 77) < fruit: p.set(*c, 'home_fruit', b[1])

def lanes():
    p = Plan('home_lanes'); ground(p)
    stand(p, kurata(), 2, 1, 9); stand(p, matsubaya(), 21, 0, 0); stand(p, tamaki(), 21, 0, 12); stand(p, seto(), 38, 0, 1); stand(p, onishi(), 22, 0, 31); stand(p, sakai(), 38, 0, 45, 1); stand(p, wakui(), 68, 0, 21, 2); stand(p, kawabe(), 52, 0, 36)
    kurata_garden(p); alley(p); shop_corner(p); patch(p); brigade(p); park(p); back_lots(p); street(p)
    return p

def kurata_garden(p):
    """Behind the tiled wall: a gate with a roof of its own, stones to the door, a cloud pine, a maple over the lane."""
    p.box(1, 0, 1, 16, 0, 8, 'turf'); p.box(1, 0, 20, 16, 0, 22, 'gravel'); p.box(1, 0, 9, 1, 0, 19, 'gravel'); p.box(16, 0, 9, 16, 0, 19, 'gravel')
    earthen(p, 0, 0, 16, 0, gaps=(9, 10)); earthen(p, 0, 0, 0, 23); earthen(p, 17, 0, 17, 23); earthen(p, 0, 23, 17, 23, gaps=(13, 14))
    for x in (8, 11): p.box(x, 1, 0, x, 3, 0, 'timber')
    p.row(9, 3, 0, 'timber_beam timber_beam'); p.set(8, 2, -1, 'home_name_kurata'); p.set(11, 2, -1, 'home_post')
    for x in range(7, 13): p.set(x, 4, -1, 'roof_eave_grey'); p.set(x, 4, 1, 'roof_eave_grey', 'south'); p.set(x, 4, 0, 'ridge_end_grey' if x in (7, 12) else 'ridge_grey', 'south' if x == 12 else 'north')
    p.set(9, 3, 1, 'downlight'); p.set(9, 3, 1, None)
    for z in range(1, 6): p.row(9, 1, z, 'step_stone .' if z % 2 else '. step_stone')
    p.box(4, 1, 2, 5, 1, 3, 'rock'); p.set(5, 2, 3, 'rock_slab'); p.set(6, 1, 3, 'rock_slab'); p.set(3, 1, 4, 'niwaki'); p.set(7, 1, 1, 'toro')
    for x, z, n, f in ((1, 1, 'shrub', 'north'), (2, 1, 'azalea', 'east'), (3, 1, 'fern', 'north'), (2, 3, 'fern', 'south'), (1, 4, 'azalea', 'west'), (6, 1, 'fern', 'east'), (7, 3, 'shrub', 'south'), (1, 6, 'home_nanten', 'north'), (4, 5, 'fern', 'west'), (12, 1, 'hydrangea', 'north'), (13, 1, 'shrub', 'east'), (16, 1, 'fern', 'south'), (12, 3, 'azalea', 'west'), (16, 5, 'hydrangea', 'south'), (15, 6, 'shrub', 'north'), (16, 7, 'fern', 'north')): p.set(x, 1, z, n, f)
    tree(p, 14, 3, 5, 2.4, 'leaf_maple', seed=4)
    p.set(2, 1, 21, 'home_pots', 'south'); p.set(4, 1, 22, 'home_foam'); p.set(5, 1, 22, 'home_foam'); p.set(15, 1, 21, 'bike_blue', 'south'); p.set(11, 1, 22, 'home_broom'); p.set(8, 1, 22, 'home_hose'); p.set(1, 1, 12, 'home_crates', 'east'); p.set(16, 1, 16, 'home_kero', 'west')
    p.box(15, 1, 7, 15, 4, 7, 'home_rainchain', 'y'); p.set(15, 1, 7, 'home_rainchain', 'y')

def alley(p):
    """Three wide between the Kuratas' wall and the shop: everybody's back door, and nobody's in particular."""
    p.box(18, 0, 0, 20, 0, 23, 'concrete'); [p.set(19, 0, z, 'drain_grate') for z in range(0, 24)]
    for x, y, z, n, f in ((20, 1, 2, 'home_gas', 'west'), (20, 1, 4, 'home_foam', 'west'), (20, 1, 5, 'home_foam', 'west'), (20, 1, 7, 'crate_stack', 'west'), (20, 2, 7, 'crate_y', 'west'), (20, 1, 9, 'home_pots', 'west'), (20, 4, 6, 'unit', 'west'), (20, 6, 3, 'unit', 'west'), (20, 1, 13, 'aircon', 'west'), (20, 1, 16, 'home_kero', 'west'), (20, 1, 18, 'bike_sport', 'north'), (20, 1, 21, 'home_nanten', 'north'), (20, 5, 14, 'unit', 'west'), (20, 7, 18, 'unit', 'west'), (20, 4, 10, 'walllamp', 'west')): p.set(x, y, z, n, f)
    p.box(21, 0, 9, 30, 0, 11, 'concrete'); p.set(20, 4, 10, None)

def shop_corner(p):
    """Matsubaya's side on the lane: the bench, the capsule machines, the notice board. Then the bend, and round it the machine under its lamp."""
    p.box(30, 0, 0, 30, 0, 11, 'concrete')
    for x, y, z, n, f in ((30, 1, 1, 'home_gacha', 'east'), (30, 1, 5, 'bench', 'east'), (30, 1, 6, 'bench', 'east'), (30, 1, 4, 'home_cat', 'east'), (30, 1, 8, 'home_nanten', 'east'), (22, 1, -1, 'crate_stack', 'north'), (21, 1, -1, 'crate_y', 'north'), (28, 1, -1, 'home_icebox', 'north'), (22, 1, 9, 'home_gas', 'south'), (23, 1, 9, 'home_heater', 'south'), (25, 1, 9, 'crate_stack', 'south'), (26, 1, 9, 'crate_y_stack', 'south'), (25, 2, 9, 'crate', 'south'), (24, 1, 11, 'home_bike_kid', 'east'), (28, 1, 10, 'trash', 'south')): p.set(x, y, z, n, f)
    for z in (9, 10, 11): p.set(30, 1, z, 'home_bamboo', 'east') if z != 10 else None
    # round the bend, against the Tamakis' south wall: two machines with their backs to it and the light over them
    p.box(21, 0, 23, 32, 0, 23, 'concrete'); p.set(24, 1, 23, 'vend', 'south'); p.set(25, 1, 23, 'vend_blue', 'south'); p.set(24, 3, 23, 'walllamp', 'south'); p.set(26, 1, 23, 'bin', 'south'); p.set(22, 1, 23, 'home_exting', 'south'); p.set(22, 5, 23, 'unit', 'south')
    p.box(32, 0, 14, 32, 0, 22, 'concrete')
    for z, n, f in ((13, 'home_papers', 'east'), (16, 'home_pots', 'east'), (17, 'home_foam', 'east'), (18, 'home_foam', 'east'), (20, 'bike', 'south')): p.set(32, 1, z, n, f)
    p.set(32, 1, 13, None)

def patch(p):
    """Two dozen cabbages, a row of radishes, and a frame two storeys high where the persimmons hang from October."""
    p.box(39, 0, 13, 52, 0, 22, 'soil'); p.box(39, 0, 13, 52, 0, 13, 'gravel'); p.box(46, 0, 14, 47, 0, 23, 'gravel')
    wall(p, 39, 13, 39, 23, high=2, pierced=(15, 16, 20)); wall(p, 39, 23, 52, 23, high=2, pierced=(43, 44, 50), gaps=(46, 47))
    for z in (15, 19, 21): [p.set(x, 1, z, 'home_cabbages') for x in (*range(41, 45), *range(49, 52))]
    for x in (*range(41, 46), *range(48, 52)): p.set(x, 1, 20 if x > 46 else 14, 'home_leeks') if (x, 1, 20 if x > 46 else 14) not in p.at else None
    p.set(43, 1, 22, 'home_scarecrow', 'north')
    for x in (41, 47, 53): p.box(x, 1, 17, x, 10, 17, 'timber')
    for x in (*range(42, 47), *range(48, 53)): p.set(x, 9, 17, 'bar_bamboo', 'x'); p.set(x, 4, 17, 'bar_bamboo', 'x') if x > 47 else None
    for x in range(40, 55):
        p.set(x, 10, 17, 'timber_beam'); p.set(x, 11, 17, 'home_tin_slab'); p.set(x, 11, 16, 'home_tin_slab'); p.set(x, 11, 18, 'home_tin_slab')
    for x in (44, 50): p.box(x, 5, 17, x, 8, 17, 'home_kaki', 'y')
    for x in (49, 51, 52): p.set(x, 3, 17, 'home_daikon')

def brigade(p):
    """The volunteers' shed, its shutter down, and the old watch tower beside it: a ladder up the middle, a rail, a bell, and the whole town."""
    p.box(48, 0, 0, 60, 0, 12, 'concrete'); p.box(50, 1, 0, 54, 4, 6, 'siding'); p.box(51, 1, 1, 53, 3, 5, None); p.box(51, 1, 0, 53, 3, 0, 'shutter'); p.box(49, 5, -1, 55, 5, 7, 'metal_red_slab', half='bottom')
    p.set(52, 4, -1, 'home_brigade'); p.set(50, 3, -1, 'home_firesign'); p.set(54, 3, -1, 'lantern'); p.set(54, 1, -1, 'home_exting'); p.set(49, 1, 5, 'home_crates', 'west'); p.set(49, 1, 3, 'drum'); p.set(55, 1, 5, 'home_gas', 'east')
    X, Z = 57, 3
    for x in (X - 1, X + 1):
        for z in (Z - 1, Z + 1): p.box(x, 1, z, x, 17, z, 'home_leg'); p.box(x, 19, z, x, 20, z, 'timber_steel')
    for y in range(4, 17):
        for a in (-1, 1): p.set(X + a, y, Z, 'home_brace'); p.set(X, y, Z + a, 'home_brace', 'east')
    p.box(X - 2, 17, Z - 2, X + 2, 17, Z + 2, 'grate'); p.box(X, 1, Z, X, 18, Z, 'home_ladder', 'y')
    for i in range(-1, 2): p.set(X + i, 18, Z - 2, 'rail_steel', 'south'); p.set(X + i, 18, Z + 2, 'rail_steel'); p.set(X - 2, 18, Z + i, 'rail_steel', 'east'); p.set(X + 2, 18, Z + i, 'rail_steel', 'west')
    for x, z, f in ((-2, -2, 'south'), (2, -2, 'west'), (2, 2, 'north'), (-2, 2, 'east')): p.set(X + x, 18, Z + z, 'rail_steel_corner', f)
    for a in (-1, 1):
        for b in (-1, 1): p.set(X + a, 18, Z + b, 'timber_steel')
    p.skirt(X, X, Z, Z, 21, 'brown'); p.set(X, 21, Z, 'timber_beam'); p.set(X, 22, Z, 'home_tilecap_post'); p.set(X - 1, 20, Z, 'home_bell'); p.set(X + 1, 20, Z, 'home_siren'); p.set(X, 20, Z + 1, 'downlight')

def park(p):
    """Fifteen across of trodden sand, clear, for whatever needs settling; a climbing frame, swings, bars; and the octopus, older than anyone who plays on it."""
    T = 'home_tako'; p.box(0, 0, 30, 19, 0, 53, 'home_dirt')
    for z in range(30, 54): p.set(0, 1, z, 'home_net', 'east'); p.set(0, 2, z, 'home_net', 'east'); p.set(19, 1, z, 'hedge', 'east')
    for x in range(1, 19): p.set(x, 1, 53, 'home_net'); p.set(x, 2, 53, 'home_net')
    p.box(1, 1, 53, 1, 2, 53, 'home_net'); p.set(9, 1, 30, 'home_parksign'); [p.set(x, 1, 30, 'hedge') for x in (*range(1, 7), 12, 13)]; p.set(15, 1, 30, 'home_tyre'); p.set(17, 1, 30, 'home_tyre_y'); p.set(7, 1, 30, None)
    # the octopus: a drum you can crawl through, a hollow head swelling out over it with doors in it, one arm a slide, one a stair, the rest lying about
    X, Z = 6, 35; r2 = lambda x, z: x * x + z * z; doors = {(d * k, 0) for d in (-1, 1) for k in (2, 3)} | {(0, d * k) for d in (-1, 1) for k in (2, 3)}
    for x in range(-3, 4):
        for z in range(-3, 4):
            q = r2(x, z)
            for y, lo, hi in ((1, 0, 13), (2, 0, 10), (3, 0, 8), (4, 4, 8), (5, 5, 10), (6, 5, 10), (7, 0, 8)):
                if lo <= q <= hi and not (y in (4, 5) and (x, z) in doors): p.set(X + x, y, Z + z, T)
            if 8 < q <= 10: p.set(X + x, 7, Z + z, T + '_slab', half='bottom')
            if q <= 5: p.set(X + x, 8, Z + z, T + '_slab', half='bottom')
    p.box(X - 1, 1, Z - 3, X - 1, 2, Z + 3, None); p.set(X, 6, Z, 'downlight'); p.set(X - 2, 2, Z, 'walllamp', 'east')
    for i, n in enumerate(('hi', 'lo') * 3): x, y = X + 3 + i, 3 - i // 2; p.set(x, y, Z, 'home_chute_' + n, 'east'); y > 1 and p.box(x, 1, Z, x, y - 1, Z, T)
    p.set(X + 9, 1, Z, 'home_chute_end', 'east')
    for i in range(3): p.set(X, 1 + i, Z + 5 - i, T + '_stairs', 'north', 'bottom'); i and p.box(X, 1, Z + 5 - i, X, i, Z + 5 - i, T)
    for x in (1, -1): p.set(X + x, 6, Z + 4, 'home_eye', 'south')
    for q in (((3, 2, 1.5), (3, 3, 1.5), (4, 4, 1), (5, 4, 1), (6, 3, .5), (7, 4, .5)), ((-3, 2, 1.5), (-4, 3, 1), (-4, 4, 1), (-3, 5, .5)), ((-3, -2, 1.5), (-4, -2, 1), (-5, -1, 1), (-5, 0, .5)), ((3, -2, 1.5), (4, -3, 1), (5, -3, 1), (6, -4, .5), (7, -3, .5)), ((1, 4, 1.5), (2, 5, 1), (2, 6, .5), (3, 7, .5))):
        for x, z, k in q:
            if k >= 1: p.set(X + x, 1, Z + z, T)
            if k % 1: p.set(X + x, int(k) + 1, Z + z, T + '_slab', half='bottom')
    # the sandpit it slides into, the panda, the bars, water, the clock
    p.box(13, 0, 32, 17, 0, 37, 'home_sand'); p.set(17, 1, 36, 'home_sandtoys'); p.set(18, 1, 37, 'home_panda', 'west'); p.set(18, 1, 35, 'bench', 'west'); p.set(18, 1, 34, 'bench', 'west'); p.set(14, 1, 39, 'home_tap', 'south')
    pole_ = lambda x, z, h: p.box(x, 1, z, x, h, z, 'timber_steel'); pole_(18, 32, 5); p.set(18, 6, 32, 'home_clock', 'south'); p.set(18, 5, 32, 'street_lamp', 'west'); p.set(18, 7, 32, 'timber_steel'); p.set(18, 8, 32, 'home_siren')
    # the frame: three by seven, painted once
    for x in (16, 18):
        for z in (39, 41, 43, 45):
            for y in range(1, 7 if z < 44 else 5): p.set(x, y, z, 'home_knot' if y % 2 == 0 else 'home_bar_blue', 'y')
    for y in (2, 4, 6):
        for z in (39, 41, 43, 45):
            if y < 6 or z < 44: p.set(17, y, z, 'home_bar_yellow', 'x')
        for x in (16, 18):
            for z in (40, 42, 44):
                if y < 6 or z < 43: p.set(x, y, z, 'home_bar_yellow', 'z')
    # swings, going out over the open ground
    for z in (47, 50, 52): p.box(17, 1, z, 17, 5, z, 'home_bar_blue', 'y')
    for z in (48, 49, 51): p.set(17, 5, z, 'home_bar_blue', 'z')
    for z in (48, 49, 51): p.box(17, 2, z, 17, 4, z, 'home_swing_z', 'y'); p.set(17, 1, z, 'home_swing_seat_z', 'y')
    p.set(3, 1, 51, 'home_ball')

def back_lots(p):
    """The Onishis' carport and yard, Mrs Sakai's garden, the jungle round the empty house."""
    # the carport, its roof strong enough if you're quick; the van under it
    p.box(36, 0, 30, 41, 0, 40, 'concrete'); p.box(22, 0, 30, 35, 0, 30, 'concrete')
    for x in (37, 41):
        for z in (32, 38): p.box(x, 1, z, x, 3, z, 'timber_steel')
    p.box(37, 4, 31, 41, 4, 39, 'clear_roof'); big(p, 'home_van', 38, 1, 33); p.set(36, 1, 38, 'home_crates', 'east'); p.set(36, 1, 32, 'home_asagao')
    p.set(26, 1, 30, 'home_pots'); p.set(25, 1, 30, 'home_foam'); p.set(24, 1, 30, 'home_foam'); p.set(31, 1, 30, 'home_bike_kid', 'east'); p.set(33, 1, 30, 'home_kid'); p.set(22, 1, 30, 'home_cat_black', 'north')
    wall(p, 36, 41, 41, 41, high=2, pierced=(38, 39)); p.set(30, 1, 43, 'home_hose', 'south'); p.set(33, 1, 43, 'home_kero', 'south')
    # Mrs Sakai: moss, a low bamboo fence, a persimmon that's older than her
    p.box(39, 0, 44, 41, 0, 53, 'turf')
    for z in range(44, 54): p.set(41, 1, z, 'home_bamboo', 'east') if z not in (50, 51) else None
    for z, n, f in ((44, 'home_nanten', 'east'), (47, 'fern', 'east'), (49, 'azalea', 'north'), (53, 'hydrangea', 'south')): p.set(40, 1, z, n, f)
    p.set(40, 1, 46, 'toro'); p.row(39, 0, 50, 'flagstone flagstone flagstone')
    # the empty lot
    p.box(48, 0, 30, 69, 0, 53, 'turf'); wall(p, 49, 31, 69, 31, high=2, pierced=(53, 54, 63, 64), gaps=(58, 59)); wall(p, 49, 31, 49, 53, high=2, pierced=(36, 45, 46), gaps=(41,)); wall(p, 69, 32, 69, 53, high=2); wall(p, 50, 53, 69, 53, high=2)
    for x in range(50, 69):
        for z in range(32, 53):
            if (x, 1, z) in p.at or 51 < x < 64 and 35 < z < 47: continue
            k = H(x, z, 13); k < .42 and p.set(x, 1, z, 'home_weeds', SIDES[int(4 * H(x, z, 14))]); .42 < k < .47 and p.set(x, 1, z, 'shrub')
    tree(p, 66, 40, 5, 3, 'leaf_green', .16, seed=3); tree(p, 67, 50, 4, 2.4, 'leaf_deep', seed=5)

def street(p):
    """The pavement out front, the car park, and the poles and wires that tie it all together."""
    p.box(61, 0, 0, 69, 0, 11, 'asphalt'); [p.set(x, 0, z, 'road_line') for x in (61, 64, 67) for z in range(3, 10)]; p.set(65, 1, 0, 'home_parking'); big(p, 'home_truck', 62, 1, 5, 'north'); [p.set(x, 1, 9, 'home_wheelstop') for x in (62, 63, 65, 66)]
    wall(p, 69, 0, 69, 23, high=2); wall(p, 61, 11, 69, 11, high=2, pierced=(64, 65))
    pole(p, 32, -5, 'north', 'east', box=True); pole(p, 32, 11, 'east', 'east'); pole(p, 32, 23, 'south', 'east', box=True); pole(p, 41, 23, 'south', 'north'); pole(p, 41, 30, 'north', 'north', box=True); pole(p, 20, 30, 'north', 'north'); pole(p, 62, 30, 'north', 'north'); pole(p, 41, 43, 'east', 'east')
    wires(p, -5, 11, 10, 32, 'z'); wires(p, 11, 23, 10, 32, 'z'); wires(p, 32, 41, 10, 23); wires(p, 23, 30, 10, 41, 'z'); wires(p, 20, 41, 10, 30); wires(p, 41, 62, 10, 30); wires(p, 30, 43, 10, 41, 'z')
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = lanes(); p.check(); xs, ys, zs = zip(*p.at); print(min(xs), max(xs), min(ys), max(ys), min(zs), max(zs))
    V = dict(a1=((-14, 34, -34), (34, 0, 26), 52), a2=((86, 32, 84), (36, 2, 22), 50), a3=((34.5, 2.7, -4), (35.5, 4.5, 20), 70), a4=((20, 14, 52), (4, 2, 32), 60))
    with cf.ThreadPoolExecutor(4) as ex: list(ex.map(lambda k: shot(p, f'{S}/{k}.png', *V[k], (1100, 720)), V))
