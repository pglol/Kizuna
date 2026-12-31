"""Kanemi-zaka, the slope you see the bell from: cut stone steps climbing sixteen between wooden houses, a little more to the east at every landing, so you
never see where they end. Up the west side a sweet shop, a tea house, a house with its roof off, an inn; up the east an umbrella maker and his drying yard, a
sake shop and its white store, a home, and a house nobody's lived in for years; at the top a bare yard and the bell tower, all the city under it.
The street comes in at the foot (z 0, the pavement z -6..-1); a narrow back slope climbs behind the east side; steps go down the wall at the back (z 66..69).
Under it all: a dry well in the cats' yard, a brick drain, and the old brewery's cellar, where nobody's meant to be."""
from plan import Plan, STEP, SIDES
from kit import H

W3 = ('north', 'south', 'west', 'east')
FLIGHTS = ((3, 8, 0), (15, 22, 3), (30, 39, 7), (44, 51, 12)) # (first z, last z, the level it leaves: up a half in every block)
BACK = ((31, 36, 7), (40, 45, 10), (48, 53, 13))              # the back slope's
def level(z, flights=FLIGHTS):
    """The ground of the street at z, a landing or the block a step stands on."""
    h = 0
    for a, b, base in flights:
        if z < a: return base
        if z <= b: return base + (z - a) // 2
        h = base + (b - a + 1) // 2
    return h
def way(z): return (20, 26) if z < 9 else (21, 27) if z < 23 else (23, 29) if z < 40 else (24, 30)

WOOD = ('old_cedar', 'old_cedar_post', 'old_cedar_beam', 'old_cedar_cross'); BLACK = ('wood_charred', 'timber_wall', 'old_black_beam', 'old_black_cross')
WHITE = ('plaster_white', 'post_plaster_white', 'beam_plaster_white', 'cross_plaster_white'); OCHRE = ('old_ochre', 'old_post_ochre', 'old_beam_ochre', 'old_cross_ochre'); EARTH = ('old_earth', 'old_post_earth', 'old_beam_earth', 'old_cross_earth')
def clad(p, W, D, y0, y1, kind, every=5, sides=W3):
    """Walls y0..y1 on the sides said: a post every so many, a beam along the top course."""
    n, post, beam, cross = kind
    for y in range(y0, y1 + 1):
        a, b = (beam, cross) if y == y1 else (n, post)
        for f in sides:
            for i in range(0, (W if f in ('north', 'south') else D) + 1):
                if f in ('west', 'east') and i in (0, D): continue
                p.set(*((i, y, 0) if f == 'north' else (i, y, D) if f == 'south' else (0, y, i) if f == 'west' else (W, y, i)), b if i % every == 0 or f in ('north', 'south') and i == W else a, f)
def pent(p, x0, x1, y, k='grey', wide=2):
    """The little roof over the ground floor, two out from the front."""
    for x in range(x0, x1 + 1): p.set(x, y, -wide, 'roof_eave_' + k); wide == 2 and p.set(x, y, -1, 'roof_hi_' + k)
def lay(p, q, dx, dy, dz, turn=0):
    """A house stood on the slope, its people and rooms with it. Gives back where its own places have got to."""
    p.put(q, dx, dy, dz, turn)
    def at(x, y, z):
        for _ in range(turn): x, z = -z, x
        return x + dx, y + dy, z + dz
    for z, k, c, f, h, s in q.spots: p.spots.append([z, k, at(*c), SIDES[(SIDES.index(f) + turn) % 4], h, at(*s)])
    for n, x0, y0, z0, x1, y1, z1 in q.zones: a, b = at(x0, y0, z0), at(x1, y1, z1); p.zones.append((n, min(a[0], b[0]), a[1], min(a[2], b[2]), max(a[0], b[0]), b[1], max(a[2], b[2])))
    return at

def sweets():
    """Hiyodori: a window of sweets, a door under a persimmon curtain, and beside it the lattice you watch them being made through."""
    p = Plan('old_sweets'); W, D = 11, 8
    p.box(0, 0, 0, W, 0, D, 'old_slabs'); clad(p, W, D, 1, 4, WOOD); clad(p, W, D, 5, 7, WHITE); p.box(1, 4, 1, W - 1, 4, D - 1, 'old_floor')
    p.row(1, 1, 0, 'old_cedar old_cedar old_cedar'); p.row(1, 2, 0, ['shop_glass'] * 3); p.row(1, 3, 0, ['shop_glass_top'] * 3)
    p.box(4, 1, 0, 5, 3, 0, None); p.door(4, 1, 0, 'slide_wood'); p.door(5, 1, 0, 'slide_wood', side='right'); p.row(4, 3, 0, 'timber_beam timber_beam'); p.set(4, 3, -1, 'old_noren_kashi')
    for x in (6, 8, 9, 10): p.set(x, 1, 0, 'old_cedar'); p.set(x, 2, 0, 'old_koshi'); p.set(x, 3, 0, 'old_koshi_top')
    p.box(7, 1, 0, 7, 3, 0, 'old_cedar_post')
    for x in (2, 5, 9): p.set(x, 6, 0, 'old_mushiko'); p.set(x + (1 if x < 9 else -1), 6, 0, 'old_mushiko')
    for z in (3, 4): p.set(0, 2, z, 'old_koshi', 'west'); p.set(0, 3, z, 'old_koshi_top', 'west'); p.set(0, 6, z, 'old_mushiko', 'west'); p.set(W, 6, z, 'old_mushiko', 'east')
    pent(p, -1, W + 1, 5); p.set(3, 4, -1, 'old_sign_b_kashi'); p.set(7, 2, -1, 'old_sign_kashi'); p.set(6, 3, -1, 'old_walllamp'); p.set(1, 1, -1, 'old_bench', 'north'); p.set(2, 1, -1, 'old_bench_tray', 'north'); p.set(3, 1, -1, 'old_bench', 'north'); p.set(9, 1, -1, 'old_inuyarai'); p.set(10, 1, -1, 'old_inuyarai'); p.set(8, 1, -1, 'old_inuyarai'); p.set(11, 1, -1, 'plant_1')
    p.gable(0, W, 0, D, 8, 'grey', over=2, wall='plaster_white', side=1)
    # the shop: a case across it with a way round the end, boxes tied and waiting, what they're packed in along the back wall
    for x in (1, 2, 3, 4): p.set(x, 1, 4, 'old_case')
    p.set(5, 1, 4, 'old_counter'); p.set(5, 2, 4, 'old_wraps', 'south'); p.set(5, 1, 3, 'old_zabuton')
    p.set(5, 1, 3, None); p.row(1, 1, 7, 'old_counter old_shelf_tea old_shelf_paper old_shelf_tea old_counter'); p.set(1, 2, 7, 'old_wraps'); p.set(2, 2, 7, 'old_shelf_tea'); p.set(3, 2, 7, 'old_shelf_paper'); p.set(4, 2, 7, 'old_shelf_tea'); p.set(5, 2, 7, 'old_vase')
    p.set(1, 1, 1, 'old_byobu', 'west')
    p.set(1, 1, 1, 'old_bench', 'east'); p.set(1, 1, 2, 'old_bench', 'east'); p.set(3, 3, 2, 'lantern_white'); p.set(3, 3, 6, 'lantern_white')
    # the kitchen: stoves along the wall by the steps, a table in the middle, a doorway through behind the case
    for y in (1, 2, 3): p.box(7, y, 1, 7, y, 7, 'old_cedar', 'west')
    p.box(7, 1, 5, 7, 2, 6, None); p.set(7, 1, 5, None)
    for z in (2, 3, 4): p.set(10, 1, z, 'old_kamado', 'west')
    p.set(8, 1, 3, 'old_worktable', 'east'); p.set(8, 1, 2, 'old_worktable', 'east'); p.set(10, 1, 6, 'sink', 'west'); p.set(10, 1, 7, 'old_shelf_paper', 'west'); p.set(8, 1, 7, 'old_pickles'); p.set(9, 1, 7, 'fridge_home'); p.set(10, 1, 1, 'old_kegs' if 0 else 'old_pickles'); p.set(9, 3, 3, 'pendant'); p.set(9, 3, 6, 'pendant')
    p.spot('old_kashi', 'work', 2, 1, 5); p.spot('old_kashi', 'work', 4, 1, 5); p.spot('old_kashi', 'buy', 2, 1, 3, 'south'); p.spot('old_kashi', 'buy', 4, 1, 3, 'south'); p.spot('old_kashi', 'browse', 3, 1, 2, 'south'); p.spot('old_kashi', 'cook', 9, 1, 3, 'east'); p.spot('old_kashi', 'cook', 9, 1, 2, 'west'); p.zone('old_kashi', 1, 1, 6, 7, 1, 3); p.zone('old_street', 1, -1, 3, -1, 1, 1)
    p.check((0,), [(3, 2, 2), (9, 2, 5)], [((4, 1, -1), b) for b in ((3, 1, 5), (9, 1, 5))]); return p

def umbrellas():
    """Amane: the maker works where you can see him, his half-made ones about him and the finished hung open from the ceiling."""
    p = Plan('old_kasaya'); W, D = 11, 8
    p.box(0, 0, 0, W, 0, D, 'old_slabs'); p.box(1, 0, 4, W - 1, 0, 7, 'tatami'); clad(p, W, D, 1, 4, BLACK); clad(p, W, D, 5, 8, OCHRE); p.box(1, 4, 1, W - 1, 4, D - 1, 'old_floor')
    for x in (1, 2, 3, 8, 9, 10): p.set(x, 1, 0, 'old_koshi_red'); p.set(x, 2, 0, 'old_koshi_red'); p.set(x, 3, 0, 'old_koshi_red_top')
    p.box(4, 1, 0, 7, 3, 0, None)
    for x in (4, 5, 6, 7): p.door(x, 1, 0, 'slide_wood', side='left' if x < 6 else 'right'); p.set(x, 3, 0, 'timber_beam')
    p.set(4, 3, -1, 'old_noren_kasa'); p.set(6, 3, -1, 'old_noren_kasa'); pent(p, -1, W + 1, 5, 'blue'); p.set(8, 4, -1, 'old_sign_b_kasa'); p.set(3, 2, -1, 'old_sign_kasa'); p.set(2, 3, -1, 'old_walllamp')
    for x in (2, 3, 7, 8): p.set(x, 6, 0, 'old_koshi_lit'); p.set(x, 7, 0, 'old_koshi_lit_top'); 
    p.set(9, 1, -1, 'old_kasa_rack'); p.set(10, 1, -1, 'old_kasa_rack'); p.set(2, 1, -1, 'old_kasa_rack'); p.set(1, 1, -1, 'hydrangea'); p.set(11, 1, -1, 'plant_2')
    p.gable(0, W, 0, D, 9, 'blue', over=2, wall='old_ochre', side=1)
    p.box(W, 1, 3, W, 2, 3, None); p.door(W, 1, 3, 'slide_wood', 'east'); p.set(W + 1, 3, 3, 'old_walllamp', 'east')
    for x, z, n in ((2, 5, 'old_kasa_ribs'), (4, 6, 'old_kasa_ribs'), (7, 5, 'old_kasa_ribs')): p.set(x, 1, z, n)
    p.set(3, 1, 5, 'old_zabuton', 'west'); p.set(8, 1, 5, 'old_zabuton', 'west'); p.set(5, 1, 6, 'old_zabuton', 'west')
    p.row(1, 1, 7, 'old_shelf_paper old_shelf_paper old_kasa_rack old_kasa_rack old_kasa_rack old_kasa_rack old_shelf_paper old_shelf_paper workbench workbench'); p.row(1, 2, 7, 'old_shelf_paper old_shelf_paper . . . . old_shelf_paper old_shelf_paper'); p.set(10, 2, 7, 'tool_wall')
    p.set(1, 1, 2, 'old_kasa_rack', 'east'); p.set(1, 1, 1, 'old_kasa_rack', 'east'); p.set(9, 1, 1, 'old_counter', 'west'); p.set(9, 1, 2, 'old_counter', 'west'); p.set(9, 2, 2, 'old_wraps', 'west')
    for x, z, c in ((2, 2, 'red'), (5, 2, 'navy'), (8, 3, 'cream'), (5, 5, 'plum'), (9, 5, 'green')): p.set(x, 3, z, 'old_kasa_' + c)
    p.set(3, 3, 4, 'lantern_white'); p.set(7, 3, 2, 'lantern_white'); p.set(7, 3, 6, 'lantern_white')
    p.spot('old_kasaya', 'work', 10, 1, 1, 'west'); p.spot('old_kasaya', 'buy', 8, 1, 1, 'east'); p.spot('old_kasaya', 'browse', 2, 1, 2, 'west'); p.spot('old_kasaya', 'browse', 5, 1, 2, 'south'); p.zone('old_kasaya', 1, 1, 10, 7, 1, 3)
    p.check((0,), [(5, 2, 3)], [((5, 1, -1), (6, 1, 5))]); return p

def teahouse():
    """Ishidatami: a hearth to sit round, a stair of drawers, and upstairs a room of straw mats that opens on the steps, blinds half down."""
    p = Plan('old_chaya'); W, D = 9, 10
    p.box(0, 0, 0, W, 0, D, 'old_floor'); p.box(4, 0, 1, 7, 0, 2, 'old_slabs'); p.box(1, 0, 3, 5, 0, 6, 'tatami'); clad(p, W, D, 1, 4, WOOD, 3); clad(p, W, D, 5, 8, WHITE, 3)
    for x in (1, 2, 3, 8): p.set(x, 1, 0, 'old_koshi_red'); p.set(x, 2, 0, 'old_koshi_red'); p.set(x, 3, 0, 'old_koshi_red_top')
    p.box(5, 1, 0, 6, 3, 0, None); p.door(5, 1, 0, 'slide_wood'); p.door(6, 1, 0, 'slide_wood', side='right'); p.row(5, 3, 0, 'timber_beam timber_beam'); p.set(5, 3, -1, 'old_noren_cha'); p.set(4, 3, -1, 'old_walllamp')
    pent(p, -1, 8, 5); p.set(2, 4, -1, 'old_sign_b_cha'); p.set(7, 2, -1, 'old_sign_cha')
    # the back: paper doors on the garden
    p.box(3, 1, D, 6, 2, D, None); [p.door(x, 1, D, 'shoji_door', 'south', 'left' if x < 5 else 'right') for x in (3, 4, 5, 6)]
    # upstairs: boards out to a rail at the front, under the eave; paper doors behind
    p.box(1, 4, 1, W - 1, 4, D - 1, 'old_floor'); p.box(1, 4, 3, W - 1, 4, D - 1, 'tatami'); p.box(1, 5, 0, W - 1, 7, 1, None); p.box(1, 5, 2, W - 1, 7, 2, None); p.box(1, 8, 1, W - 1, 8, 2, 'beam_plaster_white')
    for x in (3, 6): p.box(x, 5, 0, x, 7, 0, 'timber')
    for x in range(1, W): p.set(x, 5, 0, 'rail_wood') if x not in (3, 6) else None; p.set(x, 7, 2, 'shoji_panel'); p.door(x, 5, 2, 'shoji_door', side='left' if x % 2 else 'right') if 2 < x < 7 else [p.set(x, y, 2, 'fusuma_panel' if y == 5 else 'shoji_panel') for y in (5, 6)]
    for x in (1, 2, 7, 8): p.set(x, 7, 0, 'old_sudare'); p.set(x, 6, 0, 'old_sudare_end')
    p.set(4, 7, 1, 'old_chimes'); p.set(5, 7, 1, 'old_chimes'); p.set(2, 5, 1, 'old_bench', 'north'); p.set(8, 5, 1, 'plant_2')
    for z in (4, 5): p.set(0, 6, z, 'old_koshi_red', 'west'); p.set(0, 7, z, 'old_koshi_red_top', 'west')
    for x in (3, 4, 5, 6): p.set(x, 6, D, 'old_koshi_red', 'south'); p.set(x, 7, D, 'old_koshi_red_top', 'south')
    p.box(0, 8, 0, W, 8, D, 'wood_amber'); clad(p, W, D, 8, 8, WHITE, 3); p.gable(0, W, 0, D, 9, 'grey', over=2, wall='plaster_white', side=1)
    # downstairs: the hearth with its kettle, two tables, the stove and the cups along the back of the stair
    p.set(3, 1, 4, 'old_irori'); p.set(3, 2, 4, 'old_kettle'); p.set(2, 1, 4, 'old_zabuton', 'east'); p.set(4, 1, 4, 'old_zabuton', 'west'); p.set(3, 1, 5, 'old_zabuton', 'north')
    p.set(1, 1, 8, 'old_kamado', 'east'); p.set(1, 1, 7, 'sink', 'east'); p.set(1, 1, 9, 'old_shelf_tea', 'east'); p.set(2, 1, 9, 'old_shelf_tea'); p.set(2, 2, 9, 'old_shelf_tea'); p.set(1, 2, 9, 'old_shelf_tea'); p.set(3, 1, 7, 'old_counter', 'north'); p.set(4, 1, 7, 'old_case', 'north'); p.set(4, 1, 9, None)
    p.set(1, 1, 1, 'old_bench', 'east'); p.set(1, 1, 2, 'old_bench', 'east'); p.set(3, 1, 1, 'plant_1')
    for i in range(4): p.set(8, 1 + i, 4 + i, 'old_tansu_step', 'south'); p.box(8, 1, 4 + i, 8, i, 4 + i, 'old_tansu') if i else None; p.set(8, 4, 4 + i, None) if i < 3 else None
    p.box(8, 5, 4, 8, 5, 7, None); [p.set(8, 2 + i, 4 + i, 'stair_rail', 'south') for i in range(4)]; [p.set(7, 5, z, 'stair_guard', 'west') for z in (4, 5, 6)]; p.set(8, 5, 3, 'stair_guard', 'north')
    p.set(6, 1, 8, 'old_andon'); p.set(7, 1, 1, 'shoes'); p.set(2, 3, 2, 'lantern_white'); p.set(6, 3, 5, 'lantern_white'); p.set(3, 3, 8, 'lantern_white'); p.set(1, 3, 5, 'old_scroll', 'east')
    # upstairs: two low tables, an alcove at the end of the room, floor lamps
    p.set(3, 5, 5, 'old_chabudai'); p.set(2, 5, 5, 'old_zabuton', 'east'); p.set(4, 5, 5, 'old_zabuton', 'west'); p.set(4, 5, 8, 'old_chabudai'); p.set(3, 5, 8, 'old_zabuton', 'east'); p.set(5, 5, 8, 'old_zabuton', 'west'); p.set(1, 5, 7, 'old_vase', 'east'); p.set(1, 6, 7, 'old_scroll', 'east'); p.set(1, 5, 9, 'old_byobu', 'south'); p.set(1, 5, 3, 'old_andon'); p.set(7, 5, 9, 'old_andon'); p.set(4, 7, 6, 'lantern_white'); p.set(6, 7, 1, 'old_bulb')
    p.spot('old_chaya', 'work', 3, 1, 8); p.spot('old_chaya', 'cook', 2, 1, 8, 'west'); p.spot('old_chaya', 'buy', 4, 1, 6, 'south'); p.spot('old_chaya_up', 'stand', 5, 5, 1); p.zone('old_chaya', 1, 1, 8, 9, 1, 3); p.zone('old_chaya_up', 1, 1, 8, 9, 5, 7)
    p.check((0, 4), [(6, 2, 4), (5, 6, 6)], [((5, 1, 1), b) for b in ((4, 1, 9), (6, 5, 6), (4, 5, 1), (2, 1, 8))]); return p

def inn():
    """Kasane, eight mats to a room and two rooms in all: shoes off on the stone, the hearth, the desk with its bell, a bath, a breakfast room on the garden;
    up the stair of drawers the two rooms, side by side behind paper on one long veranda, and two chairs at the back window as every inn has."""
    p = Plan('old_yado'); W, D = 13, 12
    p.box(0, 0, 0, W, 0, D, 'old_floor'); p.box(4, 0, 1, 7, 0, 2, 'old_slabs'); p.box(1, 0, 3, 5, 0, 6, 'tatami'); p.box(8, 0, 9, 12, 0, 11, 'tile_slate'); p.box(1, 0, 9, 6, 0, 11, 'tatami'); clad(p, W, D, 1, 4, BLACK, 4); clad(p, W, D, 5, 8, WHITE, 4)
    for x in (1, 2, 3, 8, 9): p.set(x, 1, 0, 'wood_charred'); p.set(x, 2, 0, 'old_koshi'); p.set(x, 3, 0, 'old_koshi_top')
    p.box(5, 1, 0, 6, 3, 0, None); p.door(5, 1, 0, 'slide_wood'); p.door(6, 1, 0, 'slide_wood', side='right'); p.row(5, 3, 0, 'timber_beam timber_beam'); p.set(5, 3, -1, 'old_noren_yado'); p.set(4, 3, -1, 'old_walllamp'); p.set(7, 3, -1, 'old_walllamp')
    pent(p, -1, 9, 5); p.set(2, 4, -1, 'old_sign_b_yado'); p.set(8, 2, -1, 'old_sign_yado'); p.box(1, 4, 1, W - 1, 4, D - 1, 'old_floor')
    # -- upstairs shell: the veranda is open at its lower end too, so you look out over the roofs and the city
    p.box(1, 5, 0, W - 1, 7, 2, None); p.box(0, 5, 0, 0, 7, 1, None); p.box(1, 8, 1, W - 1, 8, 2, 'wood_amber'); p.box(1, 4, 3, W - 1, 4, 6, 'tatami')
    for x in (0, 4, 8): p.box(x, 5, 0, x, 7, 0, 'timber')
    for x in range(1, W): x not in (4, 8) and p.set(x, 5, 0, 'rail_wood'); p.set(x, 7, 2, 'shoji_panel'); (p.door(x, 5, 2, 'shoji_door', side='left' if x % 2 else 'right') if x in (2, 3, 4, 8, 9, 10) else [p.set(x, y, 2, 'fusuma_panel' if y == 5 else 'shoji_panel') for y in (5, 6)])
    p.set(0, 5, 1, 'rail_wood', 'west')
    for x in (1, 2, 11, 12): p.set(x, 7, 0, 'old_sudare'); p.set(x, 6, 0, 'old_sudare_end')
    for y in (5, 6, 7): p.box(6, y, 2, 6, y, 6, 'plaster_cream'); [p.set(x, y, 7, 'fusuma_panel' if y < 7 else 'plaster_cream') for x in range(1, W)]
    for x in (5, 8): p.box(x, 5, 7, x, 6, 7, None); p.door(x, 5, 7, 'shoji_door', 'south')
    p.box(0, 8, 0, W, 8, D, 'wood_amber'); clad(p, W, D, 8, 8, WHITE, 4); p.gable(0, W, 0, D, 9, 'grey', over=2, wall='plaster_white', side=1)
    # -- the stair of drawers, along the passage; what's round the hole at the top
    for i in range(4): p.set(2 + i, 1 + i, 8, 'old_tansu_step', 'east'); i and p.box(2 + i, 1, 8, 2 + i, i, 8, 'old_tansu')
    p.box(2, 4, 8, 4, 4, 8, None); [p.set(2 + i, 2 + i, 8, 'stair_rail', 'east') for i in range(4)]; p.box(1, 1, 7, 5, 3, 7, 'plaster_cream'); [p.set(x, 5, 9, 'stair_guard', 'south') for x in (2, 3, 4, 5)]; p.set(1, 5, 8, 'stair_guard', 'west')
    # -- the hall: shoes, the hearth with three cushions, the desk and its keys
    p.set(4, 1, 1, 'shoes', 'east'); p.set(7, 1, 1, 'old_kasa_rack', 'west'); p.set(2, 1, 4, 'old_irori'); p.set(2, 2, 4, 'old_kettle'); p.set(1, 1, 4, 'old_zabuton', 'east'); p.set(3, 1, 4, 'old_zabuton', 'west'); p.set(2, 1, 5, 'old_zabuton', 'north'); p.set(1, 1, 1, 'old_byobu', 'south'); p.set(1, 1, 6, 'old_andon')
    p.box(9, 1, 1, 9, 3, 6, 'plaster_cream'); p.set(7, 1, 4, 'old_reception', 'west'); p.set(7, 1, 5, 'old_counter', 'west'); p.set(7, 2, 5, 'old_vase', 'west'); p.set(8, 3, 4, 'old_keys', 'west'); p.set(8, 3, 5, 'old_keys', 'west'); p.set(4, 3, 4, 'lantern_white'); p.set(6, 3, 2, 'lantern_white'); p.set(8, 3, 6, 'lantern_white')
    # -- the kitchen, by a door off the passage
    p.box(9, 1, 7, W - 1, 3, 7, None); p.row(10, 1, 1, 'sink kitchen stove', 'south'); p.set(12, 1, 3, 'old_kamado', 'west'); p.set(12, 1, 4, 'fridge_home', 'west'); p.set(12, 1, 5, 'old_shelf_tea', 'west'); p.set(12, 2, 5, 'old_shelf_tea', 'west'); p.set(10, 1, 4, 'old_worktable', 'east'); p.set(11, 3, 3, 'pendant'); [p.box(x, 1, 6, x, 3, 6, 'plaster_cream') for x in (10, 12)]; p.set(11, 3, 6, 'timber_beam'); p.set(10, 1, 6, 'plaster_cream')
    # -- the bath: two of cypress, stools and pails, a window of paper; the breakfast room on the garden
    p.box(7, 1, 8, 7, 3, D - 1, 'plaster_cream'); p.box(8, 1, 8, W - 1, 3, 8, 'plaster_cream'); p.box(9, 1, 8, 9, 2, 8, None); p.door(9, 1, 8, 'shoji_door'); p.set(9, 3, 7, 'old_noren_yado', 'north')
    p.set(11, 1, 10, 'old_bath_end', 'west'); p.set(12, 1, 10, 'old_bath_end', 'east'); p.set(11, 1, 11, None); p.set(8, 1, 11, 'old_pail'); p.set(10, 1, 11, 'old_pail'); p.set(8, 1, 10, 'basin', 'east'); p.set(10, 3, 10, 'lantern_white')
    for x in (10, 11): p.set(x, 2, D, 'shoji_panel', 'south'); p.set(x, 3, D, 'shoji_panel', 'south')
    p.box(2, 1, D, 5, 2, D, None); [p.door(x, 1, D, 'shoji_door', 'south', 'left' if x < 4 else 'right') for x in (2, 3, 4, 5)]
    p.set(2, 1, 10, 'old_chabudai'); p.set(1, 1, 10, 'old_zabuton', 'east'); p.set(3, 1, 10, 'old_zabuton', 'west'); p.set(5, 1, 10, 'old_chabudai'); p.set(6, 1, 10, 'old_zabuton', 'west'); p.set(4, 1, 10, 'old_zabuton', 'east'); p.set(3, 3, 10, 'lantern_white'); p.set(1, 3, 9, 'lantern_white'); p.set(3, 2, 6, 'old_scroll')
    # -- the rooms: beds down in one, tea laid in the other
    p.set(2, 5, 4, 'futon', 'south'); p.set(4, 5, 4, 'futon', 'south'); p.set(1, 5, 6, 'old_andon'); p.set(5, 5, 3, 'old_vase', 'west'); p.set(5, 6, 3, 'old_scroll', 'west'); p.set(3, 7, 4, 'lantern_white')
    p.set(9, 5, 4, 'old_chabudai'); p.set(8, 5, 4, 'old_zabuton', 'east'); p.set(10, 5, 4, 'old_zabuton', 'west'); p.set(12, 5, 5, 'old_vase', 'west'); p.set(12, 6, 5, 'old_scroll', 'west'); p.set(12, 5, 3, 'old_andon'); p.set(12, 5, 6, 'wardrobe', 'west'); p.set(9, 7, 4, 'lantern_white'); p.set(7, 5, 6, 'old_byobu', 'north')
    # -- the back of upstairs: the two chairs, the linen
    p.set(8, 5, 11, 'chair', 'west'); p.set(6, 5, 11, 'chair', 'east'); p.set(7, 5, 11, 'table'); [(p.set(x, 6, D, 'old_koshi', 'south'), p.set(x, 7, D, 'old_koshi_top', 'south')) for x in (5, 6, 7, 8)]; p.set(12, 5, 11, 'wardrobe', 'west'); p.set(12, 5, 10, 'wardrobe', 'west'); p.set(11, 5, 11, 'old_tansu'); p.set(1, 5, 11, 'old_byobu', 'south'); p.set(2, 5, 11, 'old_andon'); p.set(4, 7, 10, 'lantern_white'); p.set(9, 7, 9, 'lantern_white'); p.set(3, 7, 1, 'old_bulb'); p.set(10, 7, 1, 'old_bulb')
    p.spot('old_yado', 'work', 8, 1, 4, 'west'); p.spot('old_yado', 'buy', 6, 1, 4, 'east'); p.spot('old_yado', 'cook', 11, 1, 2); p.spot('old_yado', 'cook', 11, 1, 4, 'west'); p.spot('old_yado_up', 'stand', 6, 5, 1); p.spot('old_yado_up', 'clean', 10, 5, 9, 'east'); p.zone('old_yado', 1, 1, 12, 11, 1, 3); p.zone('old_yado_up', 1, 0, 12, 11, 5, 7)
    p.check((0, 4), [(5, 2, 4), (11, 2, 4), (10, 2, 9), (4, 2, 11), (3, 6, 5), (10, 6, 5), (9, 6, 10)], [((5, 1, 1), b) for b in ((11, 1, 5), (10, 1, 9), (3, 1, 11), (3, 5, 6), (9, 5, 3), (6, 5, 1), (1, 5, 0 + 1), (7, 5, 10))]); return p

def sake():
    """Matsukage: a cedar ball over the door, bottles to the ceiling, a counter to stand at."""
    p = Plan('old_sakaya'); W, D = 10, 10
    p.box(0, 0, 0, W, 0, D, 'old_slabs'); clad(p, W, D, 1, 4, BLACK, 5); clad(p, W, D, 5, 7, WHITE, 5); p.box(1, 4, 1, W - 1, 4, D - 1, 'old_floor')
    for x in (1, 2, 6, 7, 8, 9): p.set(x, 1, 0, 'wood_charred'); p.set(x, 2, 0, 'old_koshi'); p.set(x, 3, 0, 'old_koshi_top')
    p.box(3, 1, 0, 4, 3, 0, None); p.door(3, 1, 0, 'slide_wood'); p.door(4, 1, 0, 'slide_wood', side='right'); p.row(3, 3, 0, 'timber_beam timber_beam'); p.set(3, 3, -1, 'old_noren_sake')
    for x in (1, 2, 4, 6, 8, 9): p.set(x, 6, 0, 'old_mushiko')
    pent(p, -1, W + 1, 5); p.set(5, 4, -1, 'old_sugidama'); p.set(5, 3, -1, 'old_walllamp'); p.set(8, 4, -1, 'old_sign_b_sake'); p.set(2, 2, -1, 'old_sign_sake'); p.gable(0, W, 0, D, 8, 'grey', over=2, wall='plaster_white', side=1)
    for z in range(1, 9): p.set(9, 1, z, 'old_shelf_sake', 'west'); p.set(9, 2, z, 'old_shelf_sake', 'west'); p.set(9, 3, z, 'old_shelf_sake', 'west')
    for x in range(1, 7): p.set(x, 1, 9, 'old_shelf_sake'); p.set(x, 2, 9, 'old_shelf_sake')
    for x in range(2, 7): p.set(x, 1, 6, 'old_counter')
    p.set(3, 2, 6, 'old_wraps'); p.set(6, 2, 6, 'till', 'south')
    for x, y, z in ((1, 1, 2), (1, 1, 3), (1, 1, 4), (1, 2, 2), (1, 2, 3)): p.set(x, y, z, 'old_keg', 'east')
    p.set(6, 1, 2, 'old_keg'); p.set(6, 2, 2, 'old_sugidama'); p.at.pop((6, 2, 2)); p.set(6, 1, 3, 'old_pickles', 'west')
    p.box(8, 1, D, 8, 2, D, None); p.door(8, 1, D, 'slide_wood', 'south'); p.set(3, 3, 3, 'lantern_white'); p.set(6, 3, 4, 'lantern_white'); p.set(4, 3, 7, 'lantern_white'); p.set(8, 3, 8, 'lantern_white')
    p.spot('old_sakaya', 'work', 4, 1, 7); p.spot('old_sakaya', 'buy', 4, 1, 5, 'south'); p.spot('old_sakaya', 'buy', 5, 1, 5, 'south'); p.spot('old_sakaya', 'browse', 8, 1, 3, 'east'); p.spot('old_sakaya', 'browse', 8, 1, 6, 'east'); p.spot('old_sakaya', 'stand', 3, 1, 3, 'south')
    p.check((0,), [(4, 2, 3)], [((3, 1, 1), (4, 1, 8)), ((3, 1, 1), (8, 1, 9))]); return p

def store():
    """The brewer's white store: tile to the shoulder, clay as thick as your arm, a door like a safe's, padlocked."""
    p = Plan('old_kura'); W, D = 6, 8
    p.box(0, 0, 0, W, 0, D, 'old_slabs'); p.walls(0, 1, 0, W, 3, D, 'old_namako'); p.walls(0, 4, 0, W, 8, D, 'plaster_white')
    for y in (1, 2, 3): [p.set(x, y, 0, 'plaster_white') for x in (2, 4)]; p.set(3, y, 0, 'old_amado')
    p.set(3, 3, 0, 'plaster_white'); p.set(3, 2, -1, 'old_note_keep'); p.row(1, 4, -1, ['roof_eave_grey'] * 5); p.set(3, 6, 0, 'old_mushiko'); p.gable(0, W, 0, D, 9, 'grey', over=1, wall='plaster_white', side=1)
    return p

def mending():
    """The Kitamura house, its roof half off: bamboo lashed up the front, new tiles waiting on the boards, a blue sheet over what's open. Shut till it's done."""
    p = Plan('old_mending'); W, D = 10, 10
    p.box(0, 0, 0, W, 0, D, 'old_floor'); clad(p, W, D, 1, 4, WOOD, 5); clad(p, W, D, 5, 7, EARTH, 5); p.box(1, 4, 1, W - 1, 4, D - 1, 'old_floor'); p.box(1, 7, 1, W - 1, 7, D - 1, 'old_floor')
    for x in (1, 2, 3, 6, 7, 8, 9): p.set(x, 1, 0, 'old_cedar'); p.set(x, 2, 0, 'old_koshi_dark'); p.set(x, 3, 0, 'old_koshi_dark_top')
    for x in (4, 5): p.set(x, 1, 0, 'old_amado'); p.set(x, 2, 0, 'old_amado'); p.set(x, 3, 0, 'old_cedar_beam')
    for x in (2, 3, 7, 8): p.set(x, 6, 0, 'old_mushiko')
    p.set(5, 2, -1, 'old_note_works'); p.gable(0, W, 0, D, 8, 'grey', over=2, wall='old_earth', side=1)
    for x in range(4, 9): # (the sheet, over the front slope from the third course up; bare boards beside it where they've got to)
        for i, y, n in ((3, 9, 'hi'), (4, 10, 'lo'), (5, 10, 'hi')): p.set(x, y, i - 2, 'old_tarp_' + n)
    for i, y in ((3, 9), (4, 10), (5, 10)): p.set(9, y, i - 2, 'old_grey_slab', half='bottom' if i == 4 else 'top'); p.set(10, y, i - 2, 'old_grey_slab', half='bottom' if i == 4 else 'top')
    return p

def home():
    """The Ueda house: ochre and dark posts, storm shutters drawn; they're at work."""
    p = Plan('old_home'); W, D = 8, 10
    p.box(0, 0, 0, W, 0, D, 'old_floor'); clad(p, W, D, 1, 4, WOOD, 4); clad(p, W, D, 5, 8, OCHRE, 4); p.box(1, 4, 1, W - 1, 4, D - 1, 'old_floor'); p.box(1, 8, 1, W - 1, 8, D - 1, 'old_floor')
    for x in (1, 2, 6, 7): p.set(x, 1, 0, 'old_cedar'); p.set(x, 2, 0, 'old_koshi_dark'); p.set(x, 3, 0, 'old_koshi_dark_top')
    for x in (4, 5): p.set(x, 1, 0, 'old_amado'); p.set(x, 2, 0, 'old_amado'); p.set(x, 3, 0, 'old_cedar_beam')
    for x in (2, 3, 5, 6): p.set(x, 6, 0, 'old_koshi_dark'); p.set(x, 7, 0, 'old_koshi_dark_top')
    for z in (4, 5, 6): p.set(W, 6, z, 'old_koshi_dark', 'east'); p.set(W, 7, z, 'old_koshi_dark_top', 'east')
    pent(p, 0, W, 5, 'grey'); p.set(3, 2, -1, 'plate'); p.set(3, 3, -1, 'old_walllamp'); p.gable(0, W, 0, D, 9, 'blue', over=2, wall='old_ochre', side=1); return p

def empty():
    """Nobody's: boards across the front, a notice gone yellow. Round the side one plank's off. Inside, the stair of drawers still stands; the floor over it mostly
    does; and where the roof fell in there's a square of sky."""
    p = Plan('old_empty'); W, D = 9, 10; G = ('old_grey',) * 4
    p.box(0, 0, 0, W, 0, D, 'old_floor'); p.box(3, 0, 3, 6, 0, 6, 'soil'); clad(p, W, D, 1, 4, G); clad(p, W, D, 5, 7, EARTH, 3); p.box(1, 4, 1, W - 1, 4, D - 1, 'old_floor')
    for x in (1, 2, 3, 6, 7, 8): p.set(x, 2, 0, 'old_boarded'); p.set(x, 3, 0, 'old_boarded')
    for x in (4, 5): p.set(x, 1, 0, 'old_boarded'); p.set(x, 2, 0, 'old_boarded')
    p.set(4, 3, -1, 'old_note_shut'); pent(p, 4, W + 1, 5); [p.set(x, 6, 0, 'old_koshi_dark') for x in (2, 3, 6, 7)]
    p.gable(0, W, 0, D, 8, 'grey', over=2, wall='old_earth', side=1)
    # the plank that's off (its lower end), and the way up: drawers, a floor with holes in it, the hole in the roof
    p.box(W, 1, 2, W, 2, 2, None); p.box(W, 4, 2, W, 4, 2, 'old_grey')
    for i in range(4): p.set(1, 1 + i, 3 + i, 'old_tansu_step', 'south'); i and p.box(1, 1, 3 + i, 1, i, 3 + i, 'old_tansu'); i < 2 and p.set(1, 2 + i, 3 + i, 'stair_rail_l', 'south')
    p.box(1, 4, 3, 1, 4, 5, None); p.box(4, 4, 4, 6, 4, 6, None); p.set(4, 4, 5, 'play_loose'); p.set(6, 4, 5, 'play_loose'); p.set(5, 4, 6, 'play_loose')
    for x in (5, 6): # (the back slope, fallen in)
        for z in (7, 8, 9): [p.set(x, y, z, None) for y in range(8, 12)]
    for x, z, n in ((5, 5, 'old_rubble'), (6, 3, 'old_rubble'), (4, 8, 'old_rubble'), (7, 7, 'old_rubble'), (5, 4, 'fern'), (3, 6, 'fern'), (6, 6, 'fern'), (4, 3, 'fern'), (1, 9, 'old_pickles'), (7, 1, 'old_buckets')): p.set(x, 1, z, n)
    p.set(8, 1, 9, 'wardrobe', 'west'); p.set(1, 1, 1, 'old_broom', 'south'); p.set(3, 1, 9, 'old_shelf_paper'); p.set(8, 5, 2, 'old_byobu', 'west'); p.set(7, 5, 2, 'old_rubble'); p.set(1, 5, 9, 'old_rubble'); p.set(3, 5, 3, 'old_wraps'); p.set(8, 5, 8, 'old_tansu'); p.set(8, 6, 8, 'old_tansu'); p.set(3, 5, 9, 'old_kasa_ribs')
    p.set(4, 3, 2, 'old_bulb'); p.set(6, 3, 8, 'old_bulb'); p.set(3, 5, 7, 'old_andon'); p.set(7, 5, 6, 'old_andon'); p.set(2, 5, 1, 'futon', 'east'); p.set(2, 1, 8, 'old_andon')
    return p

def hill(p):
    """The land: a step up for every house, faced with fitted stone wherever it shows, the street and the back slope cut through it."""
    top = {}; h = {}
    def lot(x0, x1, z0, z1, y, n): [(h.__setitem__((x, z), y), top.__setitem__((x, z), n)) for x in range(x0, x1 + 1) for z in range(z0, z1 + 1)]
    lot(0, 47, 0, 8, 0, 'old_slabs'); lot(39, 47, 0, 8, 0, 'gravel')
    lot(0, 19, 9, 9, 3, 'gravel'); lot(0, 20, 10, 22, 4, 'turf'); lot(10, 20, 20, 22, 4, 'gravel'); lot(0, 22, 23, 34, 7, 'gravel'); lot(0, 23, 35, 49, 12, 'gravel'); lot(0, 23, 50, 65, 16, 'gravel')
    lot(28, 47, 9, 10, 3, 'gravel'); lot(28, 47, 11, 22, 5, 'gravel'); lot(30, 47, 23, 30, 7, 'old_slabs'); lot(30, 41, 31, 39, 10, 'gravel'); lot(31, 41, 40, 50, 12, 'gravel'); lot(31, 41, 51, 51, 16, 'old_slabs'); lot(28, 38, 22, 22, 7, 'old_slabs'); lot(24, 47, 52, 65, 16, 'old_slabs')
    lot(0, 47, 66, 69, 0, 'gravel')
    for z in range(31, 54): # (the back slope, three wide, a bank along its outer side)
        y = level(z, BACK); lot(42, 44, z, z, y, 'old_slabs'); lot(45, 47, z, z, min(16, y + 2), 'turf')
    for z in range(0, 52):
        a, b = way(z)
        if z in (9,): a = 20
        lot(a, b, z, z, level(z), 'old_slabs')
    lot(21, 29, 23, 29, 7, 'old_slabs'); lot(23, 30, 40, 43, 12, 'old_slabs')
    for (x, z), y in h.items():
        low = min(h.get((x + a, z + b), 0) for a, b in STEP.values())
        for q in range(0, y): p.set(x, q, z, ('old_mossy' if H(x // 2, q, z // 2, 5) > .72 else 'ishigaki') if q > low else 'soil')
        n = top[(x, z)]; p.set(x, y, z, 'old_mossy' if n in ('gravel', 'turf') and low < y - 1 else n)
    for fl, cols in ((FLIGHTS, None), (BACK, (42, 44))):
        for a, b, base in fl:
            for z in range(a, b + 1):
                x0, x1 = cols or way(z); i = z - a; k = 'hi' if i % 2 else 'lo'
                for x in range(x0, x1 + 1): p.set(x, base + 1 + i // 2, z, ('old_kerb_' if x in (x0, x1) else 'old_step_') + k, 'south')
    for x in range(1, 4): # the side steps, from the pavement to the tea garden
        for i in range(8): p.box(x, 1, 1 + i, x, i // 2, 1 + i, 'ishigaki') if i > 1 else None; p.set(x, 1 + i // 2, 1 + i, ('old_kerb_' if x in (1, 3) else 'old_step_') + ('hi' if i % 2 else 'lo'), 'south')
    p.box(1, 4, 9, 3, 4, 9, 'old_slabs')
    return h

def tower(p):
    """The bell: a stage of boards you walk through, one of lattice, one of crossed braces, and over them the open floor it hangs in, under a great hipped roof."""
    X0, X1, Z0, Z1 = 24, 30, 57, 63; cx, cz = 27, 60; F = (21, 25, 29) # (its floors)
    p.box(X0, 16, Z0, X1, 16, Z1, 'old_slabs')
    for y in range(17, 29):
        for i in range(7):
            for x, z, f in ((X0 + i, Z0, 'north'), (X0 + i, Z1, 'south'), (X0, Z0 + i, 'west'), (X1, Z0 + i, 'east')):
                if i in (0, 6): p.set(x, y, z, 'old_pillar'); continue
                if y < 20: n = None if 2 <= i <= 4 and f in ('north', 'south') else 'wood_charred'
                elif y in (20, 21, 25): n = 'wood_charred'
                elif y < 25: n = 'wood_charred' if i in (1, 5) else 'old_koshi_top' if y == 24 else 'old_koshi'
                else: n, f = 'old_brace', 'east' if f in ('north', 'south') else 'north'
                p.set(x, y, z, n, f)
    for z in (Z0, Z1): [p.set(x, 20, z, 'old_girt') for x in range(X0 + 2, X1 - 1)]
    for y in F[:2]: p.box(X0 + 1, y, Z0 + 1, X1 - 1, y, Z1 - 1, 'old_floor')
    p.box(X0 - 1, F[2], Z0 - 1, X1 + 1, F[2], Z1 + 1, 'old_floor'); p.skirt(X0, X1, Z0, Z1, 21, 'grey', wide=3)
    for x in range(X0, X1 + 1): p.set(x, 25, Z0 - 1, 'old_girt'); p.set(x, 25, Z1 + 1, 'old_girt')
    for z in range(Z0, Z1 + 1): p.set(X0 - 1, 25, z, 'old_girt', 'east'); p.set(X1 + 1, 25, z, 'old_girt', 'east')
    # up the inside: a flight to a stage, against one wall and then the other
    for x, y0, z0, way, n, top in ((25, 17, 58, 'south', 5, 21), (29, 22, 62, 'north', 4, 25), (25, 26, 58, 'south', 4, 29)):
        d = STEP[way][1]
        for i in range(n):
            z = z0 + d * i; p.set(x, y0 + i, z, 'old_floor_stairs', way, 'bottom'); p.set(x, y0 + 1 + i, z, 'stair_rail_l', way); i and p.box(x, y0, z, x, y0 + i - 1, z, 'old_cedar')
            if 0 < i < n - 1: p.set(x, top, z, None); p.set(x + (1 if x < cx else -1), top + 1, z, 'stair_guard', 'east' if x < cx else 'west')
    # the rail round the top, open where the pull-rope and the cable go off
    for x in range(X0, X1 + 1):
        for z, f in ((Z0 - 1, 'north'), (Z1 + 1, 'south')): (z > cz or x != 27) and p.set(x, 30, z, 'rail_wood', f)
    for z in range(Z0, Z1 + 1): z != 58 and p.set(X0 - 1, 30, z, 'rail_wood', 'west'); p.set(X1 + 1, 30, z, 'rail_wood', 'east')
    for x in (X0 - 1, X1 + 1):
        for z in (Z0 - 1, Z1 + 1): p.set(x, 30, z, 'timber')
    for x in (X0, X1):
        for z in (Z0, Z1): p.box(x, 30, z, x, 34, z, 'old_pillar')
    for x in range(X0 + 1, X1): p.set(x, 34, Z0, 'old_girt'); p.set(x, 34, Z1, 'old_girt')
    for z in range(Z0 + 1, Z1): p.set(X0, 34, z, 'old_girt', 'east'); p.set(X1, 34, z, 'old_girt', 'east'); p.set(cx, 34, z, 'old_girt', 'east')
    p.set(cx, 33, cz, 'old_bell'); p.set(cx, 32, 58, 'old_striker'); [p.box(cx, 32, z, cx, 33, z, 'line_rope', 'y') for z in (57, 59)]
    p.box(X0, 35, Z0, X1, 35, Z1, 'wood_amber'); p.skirt(cx - 1, cx + 1, cz - 1, cz + 1, 35, 'grey', wide=5); p.box(cx - 1, 36, cz - 1, cx + 1, 37, cz + 1, 'plaster_white'); p.gable(cx - 1, cx + 1, cz - 1, cz + 1, 38, 'grey', over=1, wall='plaster_white', side=1)
    for x, z in ((25, 58), (29, 62), (25, 62), (29, 58)): p.set(x, 34, z, 'lantern_white')
    for x, y, z in ((27, 20, 60), (27, 24, 61), (27, 28, 60)): p.set(x, y, z, 'lantern_white')
    p.set(26, 19, 56, 'old_walllamp') if 0 else None; p.set(25, 19, 56, 'old_walllamp'); p.set(29, 19, 56, 'old_walllamp'); p.set(29, 19, 64, 'old_walllamp', 'south')
    # the rope it's rung by from below, out over the edge and down through the skirt; the roofers' cable, off to the fire ladder by the sake shop
    p.set(cx, 30, 55, 'timber_beam', 'east'); p.set(cx, 30, 56, 'timber_beam', 'east'); p.box(cx, 22, 55, cx, 29, 55, 'line_rope', 'y'); p.set(cx, 30, 56, None); p.set(cx, 30, 55, 'old_girt', 'east')
    [p.set(x, 29, 58, 'old_girt') for x in (20, 21, 22)]; p.box(20, 30, 58, 20, 32, 58, 'timber'); p.set(20, 32, 57, 'play_zip', 'north'); p.set(21, 32, 58, 'timber_beam'); p.set(22, 32, 58, 'timber_beam'); p.set(23, 32, 58, 'timber_beam'); p.box(23, 31, 58, 23, 31, 58, None); p.box(24, 32, 58, 24, 32, 58, 'timber_beam')

def tree(p, x, z, y, tall, blobs, leaf, bark='bark', seed=0):
    p.box(x, y, z, x, y + tall, z, bark)
    for k, (dx, dy, dz, r) in enumerate(blobs): p.blob(x + dx, y + tall + dy, z + dz, r, leaf, .72, seed + k, .05)

def below(p):
    """Under the hill: the well, the drain it lets into, and the cellar the brewery gave up: earth floor, vats pushed back to the walls, light down one shaft."""
    x0, x1, z0, z1 = 2, 20, 47, 64
    p.box(x0 - 1, 1, z0 - 1, x1 + 1, 7, z1, 'ishigaki'); p.box(x0, 1, z0, x1, 6, z1, None); p.box(x0, 0, z0, x1, 0, z1, 'soil'); p.box(x0 - 1, 7, z0 - 1, x1 + 1, 7, z1, 'old_floor')
    for z in range(z0 + 2, z1, 5): [p.set(x, 6, z, 'old_girt') for x in range(x0, x1 + 1)]; p.box(x0, 1, z, x0, 5, z, 'old_pillar'); p.box(x1, 1, z, x1, 5, z, 'old_pillar')
    def vat(x, z, tall, y=1):
        for i, (a, b, f) in enumerate(((0, 0, 'north'), (1, 0, 'east'), (1, 1, 'south'), (0, 1, 'west'))): [p.set(x + a, y + k, z + b, 'old_vat' if k < tall - 1 else 'old_vat_top', f) for k in range(tall)]
    for x, z, t in ((2, 50, 3), (2, 55, 3), (2, 60, 2), (19, 50, 2), (19, 55, 3), (19, 60, 3), (9, 63, 3), (14, 63, 2)): vat(x, z, t)
    for x, y, z in ((12, 1, 64), (12, 2, 64), (11, 1, 64), (18, 1, 64), (17, 1, 64), (17, 2, 64), (4, 1, 48), (3, 1, 48), (3, 2, 48)): p.set(x, y, z, 'old_keg')
    p.set(18, 1, 47, 'old_shelf_sake', 'south'); p.set(17, 1, 47, 'old_shelf_sake', 'south'); p.set(16, 1, 47, 'old_rubble'); p.set(2, 1, 53, 'old_buckets', 'east'); p.set(12, 1, 47, 'old_bench', 'south'); p.set(13, 1, 47, 'old_bench', 'south'); p.set(20, 1, 53, 'old_broom', 'west')
    p.box(11, 7, 55, 12, 15, 56, None); p.box(11, 16, 55, 12, 16, 56, 'grate') # (the shaft: a grating in the yard over it)
    for x, z in ((6, 49), (16, 49), (11, 52), (6, 54), (16, 54), (6, 59), (16, 59), (11, 59), (11, 63)): p.set(x, 5, z, 'cord'); p.set(x, 6, z, 'cord') if (z - z0 - 2) % 5 else None; p.set(x, 4, z, 'old_bulb')
    p.box(4, 1, 65, 4, 2, 65, None); p.door(4, 1, 65, 'steeldoor', 'south'); p.set(5, 2, 66, 'old_note_keep', 'south'); p.set(3, 3, 66, 'old_walllamp', 'south')
    # the well in the cats' yard, seven down, dry; the drain from its foot
    p.box(5, 0, 28, 8, 4, 46, 'old_mossy'); p.box(6, 1, 29, 7, 3, 46, None); p.box(5, 5, 28, 8, 7, 31, 'old_mossy'); p.box(6, 1, 29, 7, 8, 30, None)
    for x in range(5, 9):
        for z in range(28, 32): (x in (5, 8) or z in (28, 31)) and p.set(x, 8, z, 'old_mossy_slab' if x == 8 and z in (29, 30) else 'old_mossy', half='bottom')
    p.box(6, 1, 29, 6, 8, 29, 'old_ladder', 'y')
    for z in (33, 39, 45): p.set(7, 3, z, 'old_bulb')

def dress(p):
    """What's outside: on the steps, in the yards, over the street."""
    lamp = lambda x, y, z: (p.set(x, y, z, 'old_lamp_foot'), p.set(x, y + 1, z, 'old_lamp_post'), p.set(x, y + 2, z, 'old_lamp'))
    cap = lambda cells, y, f: [p.set(x, y, z, 'old_cap', f) for x, z in cells]
    def fence(x0, z0, x1, z1, y, high=2, n='old_fence', top=True):
        f = 'north' if z0 == z1 else 'east'
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1): [p.set(x, y + k, z, n, f) for k in range(high)]; top and p.set(x, y + high, z, 'old_cap', f)
    # -- a step to every door that opens off a flight
    for x, z0, z1, y in ((21, 14, 16, 4), (27, 16, 18, 5), (29, 34, 35, 10)): p.box(x, y, z0, x, y + 1, z1, None); p.box(x, y - 1, z0, x, y, z1, 'old_doorstep')
    # -- the foot: the stone with the name on, lamps, the slatted machine with its back to the shop's wall, its awning, bicycles
    p.set(21, 1, 1, 'old_marker'); lamp(26, 1, 1); lamp(18, 1, -5); lamp(37, 1, -5); p.set(7, 1, 3, 'old_vend', 'west'); p.set(7, 1, 2, 'crate_y_stack', 'west'); p.set(7, 1, 5, 'old_pickles', 'west'); p.set(7, 1, 7, 'bike', 'south'); p.set(5, 1, 7, 'bike_blue', 'south')
    for z in (2, 3, 4): p.set(7, 4, z, 'play_awning', 'west'); p.set(6, 4, z, 'play_awning', 'west')
    for x, z in ((5, -5), (10, -5), (32, -5), (43, -5)): p.set(x, 1, z, 'plant_1' if x % 2 else 'plant_2')
    p.set(4, 1, 4, 'hydrangea'); p.set(4, 1, 6, 'fern'); p.set(4, 1, 2, 'shrub'); p.set(0, 1, 2, 'azalea'); p.set(0, 1, 5, 'fern'); p.set(0, 1, 7, 'shrub')
    # -- landing one: the fire watch's ladder and its bell, buckets, kegs outside the sake shop
    p.box(19, 8, 9, 21, 24, 9, None); p.box(20, 4, 9, 20, 23, 9, 'old_fire_ladder', 'y'); [p.set(x, 18, 10, 'grate') for x in (19, 20, 21)]; p.set(19, 22, 9, 'old_fire_bell'); p.set(20, 21, 10, 'play_zip', 'south'); p.set(21, 4, 9, 'old_buckets', 'west'); p.set(19, 4, 9, 'old_buckets', 'east')
    for x, y, z in ((27, 4, 13), (27, 4, 14), (27, 5, 13), (27, 4, 12), (27, 5, 12), (27, 6, 12)): p.set(x, y, z, 'old_keg', 'west')
    lamp(27, 4, 10); p.set(21, 4, 12, 'plant_2'); p.set(21, 4, 11, 'hydrangea'); p.set(27, 6, 19, 'plant_1'); p.set(21, 5, 17, None); p.set(21, 6, 18, 'plant_1') if 0 else None
    for z in (13, 16): [p.set(x, 11, z, 'line_cable', 'x') for x in range(21, 28)]; [p.set(x, 10, z, 'lantern_white') for x in (23, 25)]
    # -- landing two: the bamboo up the front of the house being mended, its boards, its ladders, tiles waiting
    for z, t in ((23, 17), (26, 14), (29, 17)): p.box(25, 8, z, 25, t, z, 'old_cane', 'y')
    for z in range(23, 30): p.set(23, 11, z, 'old_scaffold'); p.set(24, 11, z, 'old_scaffold'); (25, 11, z) in p.at or p.set(25, 11, z, 'old_scaffold'); (25, 15, z) in p.at or z == 24 or p.set(25, 15, z, 'old_scaffold')
    for z in (24, 25, 26, 27, 28): p.set(25, 17, z, 'old_cane', 'z')
    p.box(25, 12, 24, 25, 16, 24, 'old_ladder', 'y'); p.box(24, 8, 22, 24, 12, 22, 'old_ladder', 'y'); p.set(23, 12, 28, 'old_tile_stack', 'east'); p.set(23, 12, 27, 'old_tile_stack', 'east'); p.set(25, 16, 28, 'old_tile_stack', 'east'); p.set(23, 8, 26, 'old_tile_stack', 'east'); p.set(23, 8, 27, 'old_tile_stack', 'east'); p.set(24, 8, 29, 'cone'); p.set(23, 8, 24, 'old_broom', 'east')
    # -- the willow, its branches down over the steps; stone saints under the bank; a seat round about
    x, z = 33, 26; p.box(x, 8, z, x, 15, z, 'bark'); p.set(x + 1, 8, z, 'bark'); p.set(x, 8, z + 1, 'bark'); p.set(x - 1, 14, z, 'bark'); p.set(x + 1, 15, z, 'bark')
    for k, (a, b, c, r) in enumerate(((33, 17, 26, 3.6), (30, 17, 26, 3), (36, 16, 26, 3), (33, 16, 28, 2.6), (34, 17, 24, 2.6))): p.blob(a, b, c, r, 'leaf_green', .7, 40 + k, .04)
    p.box(29, 11, 25, 29, 15, 25, 'old_willow', 'y'); p.set(29, 16, 25, 'leaf_green'); p.set(30, 16, 25, 'leaf_green')
    for a in range(26, 40):
        for c in range(22, 31):
            col = [y for y in range(12, 20) if p.at.get((a, y, c), ('',))[0].startswith('leaf_')]
            if not col or abs(a - 29) < 3 and abs(c - 25) < 3 or H(a, c, 71) < .42: continue
            n = 1 + int(5 * H(a, c, 72)); y = min(col) - 1
            for k in range(n):
                if y - k < (10 if a > 30 else 12) or (a, y - k, c) in p.at: break
                p.set(a, y - k, c, 'old_willow_leaf' if k < n - 1 else 'old_willow_tip', SIDES[int(4 * H(a, c, 73))])
    for a, f in ((31, 'west'),): p.set(a, 8, 27, 'old_bench', f); p.set(a, 8, 28, 'old_bench', f)
    p.set(36, 8, 30, 'old_jizo'); p.set(37, 8, 30, 'old_jizo'); p.set(38, 8, 30, 'old_jizo'); p.set(40, 8, 30, 'old_hokora'); p.set(35, 8, 30, 'fern'); p.set(39, 8, 30, 'azalea'); lamp(30, 8, 23); p.set(36, 8, 27, 'old_cat_ginger', 'west'); p.set(34, 8, 24, 'fern'); p.set(32, 8, 25, 'fern'); p.set(35, 8, 25, 'shrub'); p.set(30, 8, 30, 'hydrangea'); p.set(31, 8, 30, 'fern'); p.set(32, 8, 30, 'shrub'); p.set(33, 8, 30, 'azalea')
    # -- landing three, and the last flight
    lamp(24, 13, 40); p.set(24, 13, 39, 'plant_1') if 0 else None; p.set(24, 13, 43, 'plant_1'); p.set(30, 13, 40, 'plant_2'); p.set(30, 13, 43, 'old_buckets', 'west')
    # -- the umbrella maker's yard: a low fence, a gate, umbrellas open to the sun on the gravel and up on canes
    for x in range(39, 48): x not in (43, 44) and p.set(x, 1, 0, 'old_bamboo_fence')
    fence(47, 1, 47, 8, 1)
    for x, y, z, c in ((41, 1, 2, 'red'), (45, 1, 2, 'cream'), (43, 2, 4, 'navy'), (46, 1, 5, 'plum'), (41, 3, 6, 'cream'), (45, 2, 7, 'red'), (42, 4, 8, 'green'), (39, 1, 7, 'red')): p.set(x, y, z, 'old_kasa_' + c); y > 1 and p.box(x, 1, z, x, y - 1, z, 'old_cane', 'y')
    p.set(40, 1, 8, 'old_kasa_rack', 'north'); p.set(44, 1, 8, 'crate_stack'); p.set(39, 1, 5, 'hydrangea', 'east')
    # -- behind the shops on that side: the brewer's yard, vats out to dry
    def vat(x, z, tall, y): [p.set(x + a, y + k, z + b, 'old_vat' if k < tall - 1 else 'old_vat_top', f) for a, b, f in ((0, 0, 'north'), (1, 0, 'east'), (1, 1, 'south'), (0, 1, 'west')) for k in range(tall)]
    vat(41, 21, 3, 6); vat(45, 21, 1, 6); p.set(39, 6, 22, 'old_keg'); p.set(38, 4, 10, 'old_pickles') ; p.set(31, 4, 10, 'aircon'); p.set(34, 4, 10, 'crate_stack'); p.set(29, 4, 10, 'old_cat_asleep')
    fence(47, 11, 47, 22, 6); fence(47, 23, 47, 30, 8); p.box(47, 4, 9, 47, 4, 10, 'old_mossy')
    # -- the back slope: boards along the houses, bamboo on the bank
    for z in range(31, 54):
        y = min(16, level(z, BACK) + 2) + 1; p.set(47, y, z, 'old_bamboo_fence', 'east'); H(z, 81) > .35 and p.set(45, y, z, ('fern', 'shrub', 'fern', 'azalea')[z % 4], SIDES[z % 4])
        if z % 2 and z < 52:
            n = 6 + int(4 * H(z, 82)); p.box(46, y, z, 46, y + n, z, 'old_stalk', 'y'); p.blob(46, y + n, z, 1.6, 'leaf_deep', 1.2, z, .25)
    for z in range(31, 40): p.set(41, 11, z, 'old_fence', 'east'); p.set(41, 12, z, 'old_cap', 'east')
    p.set(41, 13, 40, None); [p.set(x, 14, 36, 'old_cane', 'x') for x in (42, 43, 44)]; p.set(45, 14, 36, 'old_mossy'); p.set(41, 13, 36, 'old_fence', 'east'); p.set(41, 14, 36, 'old_cap', 'east'); p.set(43, 13, 36, 'old_sudare_end') if 0 else None
    # -- the tea garden: stones to walk on, a maple, benches under a red parasol
    for x, z in ((8, 14), (7, 15), (6, 15), (5, 14), (4, 13), (3, 12), (2, 11), (9, 14)): p.set(x, 5, z, 'step_stone', SIDES[(x + z) % 4])
    p.set(5, 5, 18, 'old_parasol_foot'); p.set(5, 6, 18, 'old_parasol_pole'); p.set(5, 7, 18, 'old_parasol'); p.set(4, 5, 17, 'old_bench', 'north'); p.set(5, 5, 17, 'old_bench_tray', 'north'); p.set(6, 5, 17, 'old_bench', 'north')
    tree(p, 2, 19, 5, 4, ((0, 0, 0, 2.6), (1, -1, -2, 2), (2, 0, 1, 1.8)), 'leaf_maple', seed=3); p.set(8, 5, 12, 'toro'); p.set(7, 5, 11, 'niwaki'); p.set(9, 5, 17, 'hydrangea'); p.set(8, 5, 19, 'azalea'); p.set(3, 5, 16, 'fern'); p.set(1, 5, 14, 'shrub'); p.set(1, 5, 16, 'azalea'); p.set(7, 5, 20, 'fern'); p.set(5, 5, 11, 'fern'); p.set(6, 5, 21, 'shrub'); p.set(4, 5, 21, 'rock_slab', half='bottom'); p.set(8, 5, 21, 'fern')
    for x in range(4, 10): p.set(x, 5, 10, 'old_bamboo_fence')
    for z in range(9, 23): p.set(0, 5, z, 'old_bamboo_fence', 'east')
    # -- the ways only cats use: a wall's top between the tea house and the next, a strip behind the sweet shop, the slit under the inn
    fence(11, 21, 19, 21, 5); p.set(20, 5, 21, 'old_fence', 'north'); p.set(20, 6, 21, 'old_cap', 'north'); fence(0, 23, 10, 23, 8, 1); fence(0, 24, 0, 34, 8, 1); p.set(11, 8, 23, 'old_fence'); p.set(11, 9, 23, 'old_cap'); p.set(23, 10, 34, 'old_fence', 'east') if 0 else None
    p.set(14, 7, 21, 'old_cat_walk', 'east'); p.set(15, 4, 9, 'old_cat_black', 'west'); p.set(12, 4, 9, 'crate'); p.set(17, 4, 9, 'old_broom', 'south')
    # -- their yard: supper, a shrine somebody keeps, persimmons, the well
    p.set(2, 8, 33, 'old_hokora', 'north'); p.set(3, 8, 32, 'old_bowls'); p.set(4, 8, 33, 'old_cat_calico', 'west'); p.set(1, 8, 31, 'old_cat_ginger', 'east'); p.set(3, 8, 29, 'old_cat_asleep', 'south'); p.set(5, 9, 28, 'old_cat_black', 'south'); p.set(10, 8, 33, 'crate_stack', 'west'); p.set(10, 9, 33, 'old_cat_asleep', 'west'); p.set(11, 8, 26, 'old_pickles', 'west'); p.set(11, 8, 28, 'old_tub' if 0 else 'old_buckets', 'west'); p.set(11, 8, 31, 'old_shelf_paper', 'west'); lamp(1, 8, 25)
    tree(p, 3, 26, 8, 3, ((0, 1, 0, 2.3), (1, 0, 1, 1.7)), 'leaf_green', seed=9); p.set(4, 9, 25, 'old_persimmons') if 0 else None
    for x, z in ((1, 28), (2, 31), (9, 25), (10, 30), (9, 32), (6, 33)): p.set(x, 8, z, ('fern', 'azalea', 'shrub')[(x + z) % 3])
    # -- the inn's garden: a pool in the rocks under a pine, a lantern, boards along the house to sit on
    p.box(9, 12, 37, 10, 12, 48, 'old_floor')
    for x in range(2, 8):
        for z in range(38, 45):
            d = ((x - 4.5) / 2.9) ** 2 + ((z - 41) / 3.3) ** 2
            if d < .72: p.set(x, 12, z, 'water'); p.set(x, 11, z, 'rock')
            elif d < 1.35: p.set(x, 12, z, 'rock'); H(x, z, 91) > .45 and p.set(x, 13, z, 'rock_slab' if H(x, z, 92) > .3 else 'rock', half='bottom')
    p.set(8, 13, 45, 'toro'); p.set(1, 13, 45, 'niwaki'); p.set(1, 13, 37, 'shrub'); p.set(2, 13, 46, 'fern'); p.set(7, 13, 37, 'azalea'); p.set(1, 13, 41, 'fern'); p.set(8, 13, 38, 'old_pail'); p.set(3, 13, 47, 'hydrangea'); p.set(5, 13, 47, 'step_stone'); p.set(7, 13, 46, 'step_stone'); p.set(6, 13, 47, 'step_stone')
    tree(p, 1, 47, 13, 6, ((0, 0, 0, 2.2), (2, -2, -1, 1.8), (0, 2, 0, 1.6)), 'leaf_pine', seed=14)
    fence(0, 35, 10, 35, 13, 1); fence(0, 36, 0, 49, 13, 1)
    # -- the yard at the top: bare in the middle; a great old tree in the corner, somewhere to sit and look out, a machine against the empty house, a rickshaw waiting
    p.box(0, 16, 50, 22, 16, 50, 'old_slabs'); p.box(0, 16, 65, 23, 16, 65, 'old_slabs'); p.box(0, 16, 50, 1, 16, 65, 'old_slabs'); p.box(21, 16, 50, 23, 16, 65, 'old_slabs')
    tree(p, 2, 62, 17, 6, ((0, 0, 0, 3.4), (2, 1, -2, 2.8), (3, -1, 1, 2.4), (-1, 1, -2, 2.4)), 'leaf_green', seed=21); p.set(3, 17, 62, 'bark'); p.set(2, 17, 61, 'bark')
    for x in range(0, 11): p.set(x, 17, 50, 'rail_wood')
    for z in range(51, 65): p.set(0, 17, z, 'rail_wood', 'west')
    for x in range(48): x not in (26, 27, 28) and p.set(x, 17, 65, 'rail_wood', 'south')
    for z in range(54, 65): p.set(47, 17, z, 'rail_wood', 'east')
    for x in (4, 5, 7, 8): p.set(x, 17, 51, 'old_bench', 'north')
    for z in (54, 55, 57, 58): p.set(1, 17, z, 'old_bench', 'west')
    p.set(36, 17, 51, 'old_vend', 'south'); p.set(37, 17, 51, 'old_vend', 'south'); p.set(38, 17, 51, 'crate_y_stack', 'south'); p.set(33, 17, 52, 'old_rickshaw', 'west') ; lamp(23, 17, 52); lamp(31, 17, 53) if 0 else lamp(32, 17, 65 - 1); lamp(22, 17, 64); lamp(45, 17, 55)
    p.set(40, 17, 60, 'old_parasol_foot'); p.set(40, 18, 60, 'old_parasol_pole'); p.set(40, 19, 60, 'old_parasol')
    for x, z, f in ((39, 59, 'north'), (40, 59, 'north'), (41, 59, 'north'), (39, 61, 'south'), (41, 61, 'south'), (46, 58, 'east'), (46, 59, 'east'), (46, 61, 'east'), (46, 62, 'east')): p.set(x, 17, z, 'old_bench', f)
    p.set(40, 17, 61, 'old_bench_tray', 'south'); p.set(35, 17, 64, 'plant_1'); p.set(43, 17, 64, 'hydrangea'); p.set(44, 17, 64, 'fern'); p.set(20, 17, 64, 'old_marker', 'north'); p.set(35, 17, 58, 'toro'); p.set(35, 17, 62, 'toro')
    # -- up on the roofs: vents over the hearths, drying floors with the washing out, an aerial, a cat
    for x, y, z, f in ((12, 11, 4, 'east'), (15, 16, 17, 'north'), (17, 25, 39, 'north'), (34, 12, 4, 'east')): p.set(x, y, z, 'old_smoke_vent', f)
    def drying(x0, x1, z0, z1, y, wash, rails):
        for x in range(x0, x1 + 1):
            for z in range(z0, z1 + 1):
                p.set(x, y, z, 'old_scaffold', 'east' if x1 - x0 > z1 - z0 else 'north')
                if x in (x0, x1) and z in (z0, z1):
                    q = y - 1
                    while (x, q, z) not in p.at and q > y - 6: p.set(x, q, z, 'timber'); q -= 1
        for x, z, f in rails: p.set(x, y + 1, z, 'rail_wood', f)
        for x, z, f in wash: p.box(x, y + 1, z, x, y + 2, z, 'timber') if f == 'post' else p.set(x, y + 2, z, 'old_wash', f)
    drying(29, 33, 5, 8, 12, ((29, 7, 'post'), (31, 7, 'north'), (33, 7, 'post')), [(x, 8, 'south') for x in range(30, 33)])
    drying(10, 13, 11, 15, 16, ((11, 11, 'post'), (11, 13, 'east'), (11, 15, 'post')), [(10, z, 'west') for z in range(12, 15)])
    p.set(36, 23, 34, 'aerial'); p.set(33, 17, 14, 'old_cat_asleep', 'west'); p.set(18, 19, 24, 'old_cat_walk', 'south') if 0 else None; p.set(9, 9, 3, 'fern') if 0 else None
    # -- down the back: a stair along the wall, a landing half-way, the lane
    p.box(26, 1, 66, 28, 15, 67, 'ishigaki'); p.box(26, 16, 66, 28, 16, 67, 'old_slabs'); p.box(15, 1, 66, 17, 7, 67, 'ishigaki'); p.box(15, 8, 66, 17, 8, 67, 'old_slabs')
    for x0, y0 in ((25, 16), (14, 8)):
        for i in range(8):
            for z in (66, 67): p.set(x0 - i, y0 - i, z, 'old_slabs_stairs', 'east', 'bottom'); p.box(x0 - i, 1, z, x0 - i, y0 - i - 1, z, 'ishigaki') if y0 - i > 1 else None
            p.set(x0 - i, y0 - i + 1, 67, 'stair_rail_steel', 'east')
    [p.set(x, y, 67, 'rail_steel', 'north') for x, y in ((26, 17), (27, 17), (15, 9), (16, 9), (17, 9))]; p.set(28, 17, 67, 'rail_steel_corner', 'north'); p.set(28, 17, 66, 'rail_steel', 'west')
    for x, z, n in ((9, 68, 'fern'), (20, 68, 'shrub'), (31, 67, 'fern'), (33, 66, 'fern'), (37, 66, 'hydrangea'), (38, 66, 'fern'), (44, 66, 'shrub'), (1, 66, 'fern'), (46, 67, 'fern')): p.set(x, 1, z, n)
    p.set(40, 1, 66, 'crate_stack', 'south'); p.set(41, 1, 66, 'trash', 'south'); p.set(16, 11, 66, 'old_walllamp', 'south') ; p.set(34, 4, 66, 'old_walllamp', 'south')
    for x, y, n in ((35, 16, 9), (42, 16, 12), (12, 16, 5)): p.box(x, y - n, 66, x, y - 1, 66, 'line_vine', 'y')

def slope():
    p = Plan('old_slope'); h = hill(p)
    p.box(0, 0, -6, 47, 0, -1, 'paving'); [p.set(x, 0, -6, 'kerb') for x in range(48)]
    at = dict(sweets=lay(p, sweets(), 8, 0, 0), kasa=lay(p, umbrellas(), 27, 0, 0), tea=lay(p, teahouse(), 20, 4, 10, 1), inn=lay(p, inn(), 23, 12, 36, 1), sake=lay(p, sake(), 28, 5, 21, 3), kura=lay(p, store(), 46, 5, 19, 2), mending=lay(p, mending(), 22, 7, 23, 1), home=lay(p, home(), 30, 10, 39, 3), empty=lay(p, empty(), 31, 12, 50, 3))
    tower(p); below(p); dress(p)
    return p, at
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; S2 = ''; p, at = slope(); p.check()
    v = dict(a=((24, 3.2, -9), (24, 9, 20), 62), b=((-22, 34, -26), (24, 8, 32), 52), c=((70, 40, -14), (24, 8, 34), 52), d=((23.5, 2.7, 1), (24.5, 8, 30), 70), e=((25, 14, 47), (24, 6, 0), 70), f=((24, 40, 96), (24, 10, 40), 55), g=((26, 5.7, 9.5), (24, 9, 28), 72), h=((27.5, 9.7, 24), (25.5, 16, 50), 72), i=((36, 9.7, 24), (22, 11, 27), 74), j=((8, 19, 60), (30, 24, 57), 66), k=((27.5, 31.7, 56.5), (22, 8, 0), 72), l=((11, 3.4, 48), (11, 2.6, 62), 80), m=((8.8, 2.7, 1.3), (17, 1.6, 6.6), 84), n=((37, 2.7, 1.4), (29, 1.7, 7), 84), o=((11.4, 7, 11.2), (18, 5.4, 17), 86), q=((11.5, 11, 18.5), (20, 9.6, 11.5), 84), r=((21.5, 14.8, 43), (12, 13.2, 38), 86), s=((22.4, 18.7, 48), (21, 17.6, 36), 80), t=((20, 18.7, 47.6), (13, 17, 43), 86), u=((14, 10.4, 62), (30, 3, 72), 70), v=((29, 7.7, 20), (36, 6.4, 12), 84), w=((36, 13.7, 49), (33, 13, 42), 86), x=((8.6, 10.2, 24.4), (2.6, 8.4, 33.6), 80), y=((46, 3, -3), (41, 2.4, 8), 70), z=((45, 6, 86), (18, 8, 60), 60))
    pick = sys.argv[2:] or list(v)
    with cf.ThreadPoolExecutor(3) as ex: list(ex.map(lambda k: shot(p, f'{S}/{k}.png', v[k][0], v[k][1], v[k][2], (900, 600), 'N' in S2 or len(v[k]) > 3), pick))
