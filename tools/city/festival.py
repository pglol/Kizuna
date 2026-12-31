"""Yuizuna Shrine (the shrine of the tied rope) on the night of its summer festival. The way in runs straight back from the street, x 37..43, through a
great gate and six more, each pair a little taller, eight stalls down its sides; it opens on the festival ground: the drum tower with its ring to dance
round on the west, a clear floor of trodden earth in the middle (15 across, and nothing on it), the float and the stage on the east, and at the back,
up nine steps in all, the hall. West of everything a wood climbs to a hilltop as high as the hall's own floor, and on it stands the shrine that was here
first, its gates down and its floor rotten: the road to it begins at the street, behind a rope with a notice on. Under it, the old float store; from
there, a stone passage in under the hall, to the thing the place is named for. x 0..69, z -6 (the kerb) to 63: seventy each way, pavement and all."""
from plan import Plan, STEP, SIDES
from kit import H, BLOCKS
E = 69                                   # the east edge
GATES = ((5, 6), (9, 6), (13, 7), (17, 7), (21, 8), (25, 8)) # where each small gate stands, and how high its lintel is
TX, TZ = 22, 36                          # the drum tower's middle
ease = lambda t: (lambda t: t * t * (3 - 2 * t))(min(1, max(0, t)))
def rise(z): return 1 + 5 * ease((z - 5) / 33) # the wood's floor along its west side: level with the street, and five up by z 38

def land(p):
    """The ground: pavement, trodden earth, the granite way, and the hill."""
    p.box(0, 0, -5, E, 0, -1, 'paving'); [p.set(x, 0, -6, 'kerb') for x in range(E + 1)]
    for x in range(E + 1):
        for z in range(64):
            if z >= 47 and x <= 28: h = 6
            elif x <= 11: h = rise(z)
            elif z < 27 and x <= 25: h = 1 + (rise(z) - 1) * ease((25 - x) / 13) * ease((27 - z) / 8)
            else: h = 1
            if h > 1.12: p.ground(x, z, h, 'turf')
            else: p.set(x, 0, z, 'festival_sando' if 37 <= x <= 43 and z < 45 else 'gravel' if 34 <= x <= 46 and z < 27 else 'turf' if x > 64 or x < 26 and z < 27 or x < 13 else 'festival_earth')
    for x in range(12, 33): # where they've danced, and danced
        for z in range(27, 47): r = ((x - TX) ** 2 + (z - TZ) ** 2) ** .5; 5.2 < r < 8.8 and p.set(x, 0, z, 'festival_earth_worn')
    # the hill's edge over the festival ground: fitted stone, a wall you can run along
    for z in range(27, 47): p.box(12, 1, z, 12, round(rise(z)) - 1, z, 'ishigaki')
    p.box(12, 1, 47, 28, 5, 47, 'ishigaki'); p.box(28, 1, 48, 28, 5, 63, 'ishigaki')

def cable(p, x0, x1, z0, z1, y, every=3, first=1, lamps=('festival_lantern', 'festival_lantern_w')):
    """A cable strung level from one end to the other, a lantern under every so many blocks of it."""
    along = 'x' if x0 != x1 else 'z'; n = 0
    for i, (x, z) in enumerate([(x, z0) for x in range(x0, x1 + 1)] if along == 'x' else [(x0, z) for z in range(z0, z1 + 1)]):
        p.set(x, y, z, 'line_cable', along)
        if i % every == first: p.set(x, y - 1, z, lamps[n % len(lamps)], 'north' if along == 'x' else 'east'); n += 1
def swag(p, x, z, y, dx, dz, n):
    """The same cornerwise, a stair of blocks with a straight cable drawn through them; its last block's where a pole may stand."""
    a, b = {(1, -1): ('east', 'west'), (1, 1): ('north', 'south'), (-1, -1): ('south', 'north'), (-1, 1): ('west', 'east')}[dx, dz]
    for i in range(n): p.set(x + dx * ((i + 1) // 2), y, z + dz * (i // 2), 'festival_swag' if i % 2 == 0 else ('festival_swag_red', 'festival_swag_w')[i // 2 % 2], a if i % 2 == 0 else b)
def fence(p, x0, z0, x1, z1, y, k, gaps=()):
    """A rail round the edge of a deck, standing on the edge itself."""
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if (x, z) in gaps: continue
            n, s, w, e = z == z0, z == z1, x == x0, x == x1
            if (n or s) and (w or e): p.set(x, y, z, 'festival_rail_corner_' + k, 'north' if n and w else 'east' if n else 'south' if e else 'west')
            elif n or s or w or e: p.set(x, y, z, 'festival_rail_' + k, 'north' if n else 'south' if s else 'west' if w else 'east')
def tree(p, x, z, h, r, leaf='leaf_green', bark='bark', seed=0, y=None):
    """A broad tree: a trunk, a few limbs, a crown in lumps."""
    y = top(p, x, z) if y is None else y; p.box(x, y, z, x, y + h, z, bark)
    for k, (dx, dz, dy) in enumerate(((2, 1, 0), (-2, 1, 1), (0, -2, 0), (1, 2, 1), (-1, -1, 2))): p.blob(x + dx, y + h + dy, z + dz, r - .5 * (k % 2), leaf, .68, seed + k, .05)
def cedar(p, x, z, h, seed=0, r=3.2):
    """A tall straight one, its first boughs well over your head."""
    y = top(p, x, z); p.box(x, y, z, x, y + h, z, 'bark'); p.blob(x, y + h + 1, z, 1.6, 'leaf_pine', 1.1, seed, 0)
    for k in range(5): p.blob(x, y + round(h * .4 + k * h * .16), z, r - .5 * k, 'leaf_pine', .7, seed * 7 + k, .04)
def top(p, x, z):
    """The first free block over the ground there."""
    y = 0
    while (x, y, z) in p.at and p.at[(x, y, z)][0].startswith(('turf', 'soil', 'festival_earth', 'gravel', 'paving', 'festival_moss', 'ishigaki', 'festival_dohyo')) and p.tall((x, y, z)) >= .7: y += 1
    return y

def gate(p, z, L, x0=36, x1=44, name=None):
    """A red gate over the way: posts, a tie, a lintel that lifts at its ends; who gave it goes down its back."""
    for x, given in ((x0, ('ho', 'no', 'sho', 'ten', 'gai')), (x1, ('ho', 'no', 'sho', 'ten', 'kai'))):
        p.set(x, 1, z, 'festival_gate_foot')
        for y in range(2, L): p.set(x, y, z, 'festival_gate_post_' + given[L - 3 - y] if 0 <= L - 3 - y < 5 else 'festival_gate_post')
        p.set(x, L - 2, z, 'festival_gate_tie_post', 'north' if x == x0 else 'south')
    p.box(x0 + 1, L - 2, z, x1 - 1, L - 2, z, 'festival_gate_tie'); p.box(x0, L, z, x1, L, z, 'festival_gate_top'); p.set(x0 - 1, L, z, 'festival_gate_tip', 'south'); p.set(x1 + 1, L, z, 'festival_gate_tip', 'north')

def front(p):
    """The street side: the givers' fence, two banks of votive lanterns, the great gate."""
    for x in list(range(9, 33)) + list(range(48, 65)): p.set(x, 0, 0, 'ishigaki'); p.set(x, 1, 0, 'festival_fence')
    for x in (0, 1, 2): p.set(x, 1, 0, 'festival_fence')
    for x in (3, 8, 33, 47, 65, 69): p.set(x, 1, 0, 'festival_fence_post')
    for a, b in ((15, 31), (49, 63)):
        p.box(a, 1, 1, b, 1, 1, 'ishigaki'); p.box(a, 5, 1, b, 5, 1, 'festival_votive_cap')
        for x in range(a, b + 1):
            for y in (2, 3, 4): p.set(x, y, 1, f'festival_votive_{1 + (x * 5 + y * 7) % 6}')
    # the great gate: main posts, and four little ones to steady them
    L = 9; z = 1
    for x in (34, 46):
        p.set(x, 1, z, 'festival_gate_foot'); p.box(x, 2, z, x, L - 1, z, 'festival_gate_post'); p.set(x, 6, z, 'festival_gate_tie_post', 'north' if x == 34 else 'south')
        for q in (-1, 3): p.set(x, 1, q, 'festival_gate_foot'); p.box(x, 2, q, x, 4, q, 'festival_gate_post'); p.set(x, 5, q, 'festival_votive_cap')
        p.set(x, 3, 0, 'festival_gate_tie', 'east'); p.set(x, 3, 2, 'festival_gate_tie', 'east')
    p.box(35, 6, z, 45, 6, z, 'festival_gate_tie'); p.box(33, L, z, 47, L, z, 'festival_gate_top'); p.set(48, L, z, 'festival_gate_tip', 'north'); p.set(32, L, z, 'festival_gate_tip', 'south')
    p.set(40, 8, z, 'festival_name'); p.set(40, 7, z, 'festival_gate_post')
    for z, L in GATES: gate(p, z, L)
    # garlands from gate to gate, down both sides; paper streamers under every other one
    zs = [1] + [z for z, _ in GATES]
    for x, X in ((36, 36), (44, 44)):
        for a, b in zip(zs[1:], zs[2:]): cable(p, x, x, a + 1, b - 1, 5, 2, 0 if a % 8 == 1 else 0)
    for i, (z, L) in enumerate(GATES):
        if i % 2: p.set(38, L - 3, z, f'festival_streamer_{1 + i % 3}'); p.set(42, L - 3, z, f'festival_streamer_{1 + (i + 1) % 3}')

def stall(p, west, z0, n, k, title, deep=4, counter=True):
    """Canvas on four poles (or eight), its name along the front, a cloth each side and behind. Gives back at(u, y, z, block, facing): u is how far in from the
    counter, facing 'out' to whoever's buying, 'in', or one of the four."""
    X = (lambda u: 33 - u) if west else (lambda u: 47 + u); F, B = ('east', 'west') if west else ('west', 'east'); z1 = z0 + n - 1
    def at(u, y, z, b, f='out'): p.set(X(u), y, z, b, dict(out=F, back=B).get(f, f))
    for u in range(deep):
        for z in range(z0, z1 + 1): at(u, 4, z, f'festival_tent_{("lo", "hi", "hi", "lo")[u % 4]}_{k}', 'out' if u % 4 < 2 else 'back')
    for u in range(0, deep, 4):
        for uu, f in ((u, 'out'), (u + 3, 'back')):
            for z in (z0, z1): lr = 'l' if (z == z0) == (west == (f == 'out')) else 'r'; [at(uu, y, z, 'festival_pole_' + lr, f) for y in (1, 2, 3) if not (uu == 0 and counter and y == 1)]
    for u in range(1, deep):
        if u % 4 in (1, 2): [(at(u, y, z0, 'festival_side_' + k, 'north'), at(u, y, z1, 'festival_side_' + k, 'south')) for y in (2, 3)]
    if counter: [at(0, 1, z, 'festival_counter_' + k) for z in range(z0, z1 + 1)]
    at(0, 3, (z0 + z1) // 2, 'festival_title_' + title); at(1, 3, z0 + 1, 'festival_bulb'); at(1, 3, z1 - 1, 'festival_bulb')
    return at

def stalls(p):
    # fried noodles: two irons side by side, the packs, the gas behind
    at = stall(p, True, 3, 5, 'ochre', 'soba')
    for z in (5, 6): at(0, 1, z, 'festival_griddle', 'back')
    at(0, 2, 4, 'festival_packs'); at(3, 1, 4, 'crate_y_stack', 'out'); at(3, 1, 5, 'festival_cooler', 'out'); at(3, 1, 6, 'shelf', 'out')
    # goldfish: six vats, low, to crouch at; the bags over them
    at = stall(p, True, 9, 5, 'indigo', 'fish', counter=False)
    for z in (10, 11, 12): at(0, 1, z, 'festival_vat', 'out' if z % 2 else 'back'); at(1, 1, z, 'festival_vat', 'north' if z % 2 else 'south')
    at(1, 3, 11, 'festival_fishbags'); at(2, 3, 11, 'festival_fishbags'); at(3, 1, 10, 'compressor', 'out'); at(3, 1, 11, 'crate_stack', 'out')
    # masks: a wall of them
    at = stall(p, True, 15, 5, 'red', 'men')
    for z in range(15, 20):
        for y in (1, 2, 3): (z, y) not in ((19, 1), (19, 2)) and at(3, y, z, f'festival_masks_{1 + (z + y) % 2}')
    at(0, 2, 16, 'festival_pinwheels'); at(0, 2, 18, 'festival_pinwheels', 'back')
    # candy floss: the drum on the counter, bags in rows
    at = stall(p, True, 21, 5, 'white', 'floss')
    at(0, 2, 22, 'festival_flossdrum'); [at(1, 3, z, 'festival_flossbags') for z in (23,)]; [at(3, y, z, 'festival_flossbags') for z in (22, 23, 24) for y in (2, 3)]; at(3, 1, 22, 'crate', 'out'); at(3, 1, 23, 'festival_cooler', 'out'); at(0, 2, 24, 'till')
    # shaved ice: the shaver, the syrups, the flag, a block waiting on straw
    at = stall(p, False, 2, 5, 'indigo', 'ice')
    at(0, 2, 3, 'festival_shaver', 'back'); at(0, 2, 5, 'festival_syrups'); at(0, 3, 2, 'festival_iceflag'); at(3, 1, 3, 'festival_iceblock', 'out'); at(3, 1, 4, 'festival_iceblock', 'out'); at(3, 1, 5, 'fridge', 'out')
    # the shooting gallery, twice as deep: guns, four of floor, then prizes, a belt with ducks on, more prizes
    at = stall(p, False, 8, 7, 'red', 'gun', 8)
    for z in (9, 10, 12, 13): at(0, 2, z, 'festival_guns')
    for z in range(8, 15):
        at(5, 1, z, 'festival_tier'); at(5, 2, z, f'festival_prizes_{1 + z % 3}'); at(6, 1, z, 'festival_tier'); p.set(53, 2, z, 'play_belt', 'south'); p.set(53, 3, z, 'festival_ducks', 'west' if z % 2 else 'west')
        at(7, 1, z, 'festival_tier'); at(7, 2, z, 'festival_tier'); at(7, 3, z, f'festival_prizes_{1 + (z + 1) % 3}')
    at(4, 3, 9, 'festival_bulb'); at(4, 3, 13, 'festival_bulb'); at(5, 3, 11, 'festival_bulb')
    # candied apples
    at = stall(p, False, 16, 5, 'ochre', 'apple')
    [at(0, 2, z, 'festival_apples') for z in (17, 18, 19)]; at(3, 1, 17, 'shelf', 'out'); at(3, 1, 18, 'crate_stack', 'out'); at(2, 1, 19, 'stool')
    # water balloons to hook, and drinks in a tub of ice
    at = stall(p, False, 22, 5, 'green', 'yoyo', counter=False)
    at(0, 1, 23, 'festival_yoyo'); at(1, 1, 23, 'festival_yoyo', 'back'); at(0, 1, 24, 'festival_yoyo', 'north'); at(1, 1, 24, 'festival_yoyo', 'south'); at(0, 1, 25, 'festival_ramune'); at(3, 1, 23, 'festival_cooler', 'out'); at(3, 1, 24, 'crate_y_stack', 'out')

def tower(p):
    """The drum tower: under it the crew's den, behind the curtain; a deck for whoever leads the dance; the drum over that, and every string of lanterns in the place tied to it."""
    x0, x1, z0, z1 = TX - 4, TX + 4, TZ - 4, TZ + 4
    p.box(x0, 3, z0, x1, 3, z1, 'deck')
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) and z in (z0, TZ, z1) or z in (z0, z1) and x in (x0, TX, x1): p.box(x, 1, z, x, 2, z, 'timber')
            elif x in (x0, x1) or z in (z0, z1): f = 'west' if x == x0 else 'east' if x == x1 else 'north' if z == z0 else 'south'; p.set(x, 1, z, 'festival_curtain', f); p.set(x, 2, z, 'festival_curtain_top', f)
    # steps let into its south side
    p.box(TX - 1, 1, z1 - 1, TX + 1, 3, z1, None)
    for x in (TX - 1, TX, TX + 1): p.set(x, 1, z1, 'deck_stairs', 'north', 'bottom'); p.set(x, 1, z1 - 1, 'wood_charred'); p.set(x, 2, z1 - 1, 'deck_stairs', 'north', 'bottom'); p.set(x, 1, z1 - 2, 'wood_charred'); p.set(x, 2, z1 - 2, 'wood_charred')
    for x in (TX - 2, TX + 2): p.box(x, 1, z1 - 1, x, 2, z1, 'wood_charred')
    fence(p, x0, z0, x1, z1, 4, 'red', {(x, z) for x in (TX - 1, TX, TX + 1) for z in (z1,)})
    for x, f in ((TX - 2, 'east'), (TX + 2, 'west')): p.set(x, 4, z1 - 1, 'festival_rail_red', f); p.set(x, 4, z1, 'festival_rail_corner_red', 'south' if f == 'east' else 'west')
    # the drum's own floor, up a flight that hugs the posts
    a0, a1, b0, b1 = TX - 2, TX + 2, TZ - 2, TZ + 2
    for x in (a0, a1):
        for z in (b0, b1): p.box(x, 1, z, x, 2, z, 'pillar'); p.box(x, 4, z, x, 10, z, 'pillar')
    p.box(a0, 7, b0, a1, 7, b1, 'deck'); p.set(a1 + 1, 7, TZ - 1, 'deck'); p.set(a1 + 1, 7, TZ - 2, 'deck')
    for i, z in enumerate((TZ + 2, TZ + 1, TZ)): p.set(a1 + 1, 4 + i, z, 'deck_stairs', 'north', 'bottom'); [p.set(a1 + 1, y, z, 'wood_charred') for y in range(4, 4 + i)]
    for x in range(a0 + 1, a1): p.set(x, 10, b0, 'timber_beam'); p.set(x, 10, b1, 'timber_beam'); p.set(x, 6, b0, 'festival_curtain_top'); p.set(x, 6, b1, 'festival_curtain_top', 'south')
    for z in range(b0 + 1, b1): p.set(a0, 10, z, 'timber_beam', 'east'); p.set(a1, 10, z, 'timber_beam', 'east'); p.set(a0, 6, z, 'festival_curtain_top', 'west')
    for x in range(a0 + 1, a1): p.set(x, 8, b0, 'festival_rail_red'); p.set(x, 8, b1, 'festival_rail_red', 'south')
    for z in range(b0 + 1, b1): p.set(a0, 8, z, 'festival_rail_red', 'west'); z != TZ - 1 and p.set(a1, 8, z, 'festival_rail_red', 'east')
    p.set(a1 + 1, 8, TZ - 2, 'festival_rail_corner_red', 'east'); p.set(a1 + 1, 8, TZ - 1, 'festival_rail_red', 'east')
    p.set(TX, 8, TZ, 'festival_drum', 'east'); p.set(TX - 1, 8, TZ + 1, 'festival_drum_flat'); p.set(TX, 10, TZ, 'timber_beam'); p.set(TX, 9, TZ - 1, 'lantern_white'); p.set(TX, 10, TZ - 1, 'timber_beam'); p.set(TX, 10, TZ + 1, 'timber_beam')
    p.skirt(TX, TX, TZ, TZ, 11, 'grey', wide=3); p.set(TX, 12, TZ, 'kawara_grey'); p.set(TX, 11, TZ, 'wood_charred')
    for x in (x0 + 1, TX - 1, TX + 1, x1 - 1): p.set(x, 5, z0 + 1, None)
    # the den: cushions, a bed roll, cards on a crate, somebody's supper
    for x, z, n, f in ((19, 33, 'futon', 'south'), (20, 36, 'festival_andon_1', 'north'), (25, 34, 'festival_andon_2', 'west'), (22, 34, 'crate_y', 'north'), (21, 34, 'cushion', 'east'), (23, 34, 'cushion', 'west'), (22, 33, 'cushion', 'south'), (25, 37, 'festival_cooler', 'west'), (19, 38, 'festival_drum_flat', 'north'), (25, 38, 'crate_stack', 'west'), (19, 37, 'festival_ramune', 'east')): p.set(x, 1, z, n, f)
    p.set(22, 2, 34, None)
    # the strings: four along, four across, each to its own bamboo
    for x, z in ((TX, 25), (TX, 46), (13, TZ), (29, 29), (29, 43), (15, 29), (15, 43), (52, TZ)): p.box(x, top(p, x, z), z, x, 10, z, 'bar_bamboo', 'y')
    cable(p, TX, TX, 26, b0 - 1, 10, 3, 1); cable(p, TX, TX, b1 + 1, 45, 10, 3, 1); cable(p, 14, a0 - 1, TZ, TZ, 10, 3, 1); cable(p, a1 + 1, 51, TZ, TZ, 10, 3, 2)
    for dx, dz in ((1, -1), (1, 1), (-1, -1), (-1, 1)): swag(p, TX + 3 * dx, TZ + 2 * dz, 10, dx, dz, 9)

def hall(p):
    """The hall on its terrace: copper roof, a porch over the steps, the great rope across it, the bell and its pull, the altar."""
    p.box(29, 1, 47, 51, 2, 63, 'ishigaki'); p.box(29, 3, 47, 51, 3, 63, 'flagstone')
    for x in list(range(29, 36)) + list(range(45, 52)): p.set(x, 3, 47, 'festival_sando')
    for x in range(37, 44): p.stair(x, 1, 44, 'south', 3, 'festival_sando', 'ishigaki'); p.box(x, 3, 47, x, 3, 49, 'festival_sando')
    for x in (36, 44): p.box(x, 1, 44, x, 1, 46, 'ishigaki'); p.box(x, 2, 45, x, 2, 46, 'ishigaki'); p.set(x, 3, 46, 'ishigaki')
    F = 5; Y = F + 1; X0, X1, Z0, Z1 = 34, 46, 51, 59
    p.box(32, F, 49, 48, F, 61, 'deck'); p.box(X0, F, Z0, X1, F, Z1, 'tatami')
    for x in range(32, 49): # what holds it off the stone: posts, and a lattice between
        for z in (49, 61): p.set(x, 4, z, 'pillar' if x % 4 == 0 else 'festival_lath', 'north' if z == 49 else 'south')
    for z in range(50, 61): p.set(32, 4, z, 'pillar' if z % 4 == 1 else 'festival_lath', 'west'); p.set(48, 4, z, 'pillar' if z % 4 == 1 else 'festival_lath', 'east')
    for x in range(37, 44): p.set(x, 4, 48, 'deck_stairs', 'south', 'bottom')
    fence(p, 32, 49, 48, 61, Y, 'wood', {(x, 49) for x in range(37, 44)})
    # walls: white between posts, boards to the knee, lattice where light should come through; open wide in the middle
    for x in range(X0, X1 + 1):
        for y in range(Y, Y + 4):
            c = 'post_plaster_white' if x % 4 == 2 else 'plaster_white'
            p.set(x, y, Z1, 'beam_plaster_white' if y == Y + 3 else 'dado_plaster_white' if y == Y else c, 'south')
            if 39 <= x <= 41: y == Y + 3 and p.set(x, y, Z0, 'beam_plaster_white')
            elif x % 4 == 2: p.set(x, y, Z0, 'timber' if y < Y + 3 else 'cross_plaster_white')
            else: p.set(x, y, Z0, 'dado_plaster_white' if y == Y else 'lattice' if y < Y + 3 else 'beam_plaster_white')
    for z in range(Z0 + 1, Z1):
        for x, f in ((X0, 'west'), (X1, 'east')):
            for y in range(Y, Y + 4): p.set(x, y, z, 'beam_plaster_white' if y == Y + 3 else 'post_plaster_white' if z % 4 == 3 else 'dado_plaster_white' if y == Y else 'lattice' if y == Y + 1 and z % 4 != 3 and z < 58 else 'plaster_white', f)
    p.door(X1, Y, 57, 'slide_wood', 'east')
    p.box(X0 + 1, Y + 4, Z0 + 1, X1 - 1, Y + 4, Z1 - 1, 'wood_amber')
    for x in (37, 40, 43): p.set(x, Y + 3, 53, 'lantern_white'); p.set(x, Y + 3, 57, 'lantern_white')
    p.set(40, Y, 58, 'festival_altar'); p.set(37, Y, 57, 'festival_wand'); p.set(43, Y, 57, 'festival_wand'); p.set(44, Y, 54, 'festival_drum', 'west'); p.set(36, Y + 1, 58, 'scroll'); p.set(44, Y + 1, 58, 'scroll')
    for x in (37, 39, 41, 43): p.set(x, Y, 54, 'cushion', 'south')
    for x in (35, 45): p.set(x, Y, 52, 'festival_andon_1', 'south')
    # the roof: copper gone green, a gable stood on four slopes; horns and billets on its ridge
    R = Y + 4
    for a, b, c, d in ((X0, X1, Z0, Z0), (X0, X1, Z1, Z1), (X0, X0, Z0, Z1), (X1, X1, Z0, Z1)): p.box(a, R, c, b, R, d, 'wood_charred')
    p.skirt(X0 + 3, X1 - 3, Z0 + 3, Z1 - 3, R, 'teal', wide=6); p.box(X0 + 3, R + 1, Z0 + 3, X1 - 3, R + 2, Z1 - 3, 'plaster_white'); p.gable(X0 + 3, X1 - 3, Z0 + 3, Z1 - 3, R + 3, 'teal', over=1, wall='plaster_white', side=1)
    for x in (X0 + 2, X1 - 2): p.set(x, R + 5, 55, 'festival_horns')
    # its porch: the slope carried on down over the steps on two posts, the rope slung under
    for x in range(34, 47): p.set(x, R, 48, 'roof_lo_teal'); p.set(x, R - 1, 47, 'roof_hi_teal'); p.set(x, R - 1, 46, 'roof_eave_teal')
    for x in (34, 46):
        p.box(x, 4, 47, x, 8, 47, 'pillar'); p.set(x, 8, 48, 'tie', 'east'); p.set(x, 8, 49, 'pillar'); p.set(x, 9, 48, 'tie', 'east'); p.set(x, 9, 49, 'pillar'); p.set(x, 9, 50, 'tie', 'east'); p.box(x, 6, 49, x, 7, 49, 'pillar')
    p.box(35, 8, 47, 45, 8, 47, 'timber_beam')
    for i, n in enumerate((1, 2, 3, 4, 4, 4, 4, 4, 3, 2, 1)): p.set(35 + i, 7, 47, f'festival_rope_{n}', 'north' if i < 6 else 'south')
    for x in (37, 40, 43): p.set(x, 6, 47, 'festival_tassel')
    for x in (36, 38, 39, 41, 42, 44): p.set(x, 6, 47, 'festival_shide')
    p.set(40, 9, 49, 'festival_bell'); p.box(40, 6, 49, 40, 8, 49, 'festival_bellrope', 'y'); p.box(35, 10, 49, 45, 10, 49, 'wood_charred'); p.set(40, Y, 50, 'festival_coinbox')
    for x in (36, 44): p.set(x, 8, 48, 'lantern_white'); p.set(x, 9, 48, 'cord')
    # either side: guardians, casks given for the night, fire
    for x, n in ((45, 'a'), (35, 'un')): p.set(x, 1, 44, 'ishigaki'); p.set(x, 2, 44, 'festival_sando'); p.set(x, 3, 44, 'festival_dog_' + n)
    for x in range(30, 34):
        for y in (1, 2, 3): p.set(x, y, 46, f'festival_sake_{1 + (x + 2 * y) % 3}')
        p.set(x, 4, 46, 'festival_votive_cap')
    p.set(36, 1, 43, 'festival_brazier'); p.set(44, 1, 43, 'festival_brazier')
    for x in (47, 48, 49): p.set(x, 1, 46, 'festival_ema'); p.set(x, 2, 46, 'festival_ema_roof')
    p.set(50, 1, 46, 'festival_fortunes'); p.set(51, 1, 46, 'festival_fortunes')
    for x in (30, 50): p.set(x, 4, 48, 'toro')

def under(p):
    """What nobody's shown: the old float store in the hill, the passage, and the room with the rope in it."""
    M = 'festival_moss'
    p.box(4, 1, 49, 17, 3, 60, None); p.box(4, 0, 49, 17, 0, 60, 'festival_earth'); p.box(4, 4, 49, 17, 4, 60, 'festival_greywood'); p.walls(3, 1, 48, 18, 4, 61, M)
    p.box(18, 3, 56, 36, 3, 57, M); p.box(18, 1, 55, 36, 3, 55, M); p.box(18, 1, 58, 36, 3, 58, M); p.box(18, 1, 56, 36, 2, 57, None); p.box(18, 0, 56, 51, 0, 57, 'flagstone')
    p.box(44, 1, 56, 51, 2, 57, None); p.set(51, 1, 56, 'festival_lath', 'east'); p.set(51, 2, 56, 'festival_lath', 'east')
    p.box(37, 1, 53, 43, 4, 59, None); p.box(37, 0, 53, 43, 0, 59, 'flagstone'); p.walls(36, 1, 52, 44, 4, 60, M); p.box(36, 1, 56, 36, 2, 57, None); p.box(44, 1, 56, 44, 2, 57, None)

def washing(p):
    """Where you rinse your hands before you go further: a stone trough with ladles over it, a little roof on four posts."""
    for x in (30, 34):
        for z in (27, 29): p.box(x, 1, z, x, 3, z, 'timber')
    p.box(30, 0, 27, 34, 0, 29, 'festival_sando'); p.set(31, 1, 28, 'festival_basin_end'); p.set(32, 1, 28, 'festival_basin'); p.set(33, 1, 28, 'festival_basin_end', 'south')
    for x in (31, 32, 33): p.set(x, 3, 27, 'timber_beam'); p.set(x, 3, 29, 'timber_beam')
    p.gable(30, 34, 27, 29, 4, 'brown', over=1); p.set(32, 4, 28, 'timber_beam'); [p.set(x, 4, 28, 'timber_beam') for x in range(30, 35)]; p.set(32, 3, 28, 'lantern_white')

def stage(p):
    """The stage, open to the ground on its west side: a painted pine behind, steps for the players at its south end, a bank of red benches before it."""
    X0, X1, Z0, Z1 = 55, 63, 37, 45
    p.box(X0, 2, Z0, X1, 2, Z1, 'deck')
    for x in range(X0, X1 + 1):
        for z in range(Z0, Z1 + 1):
            if x in (X0, X1) or z in (Z0, Z1): p.set(x, 1, z, 'pillar' if (x - X0) % 4 == 0 and (z - Z0) % 4 == 0 else 'festival_lath', 'west' if x == X0 else 'east' if x == X1 else 'north' if z == Z0 else 'south')
    for z in (40, 41, 42): p.set(54, 1, z, 'deck_stairs', 'east', 'bottom')
    for x in (X0, X1):
        for z in (Z0, Z1): p.box(x, 3, z, x, 6, z, 'pillar')
    for z in range(Z0 + 1, Z1): p.set(X0, 6, z, 'timber_beam', 'east')
    for x in range(X0 + 1, X1): p.set(x, 6, Z0, 'timber_beam'); p.set(x, 6, Z1, 'timber_beam')
    # behind, boards and the pine; on the south side a wall with the curtain the players come through
    p.box(X1 + 1, 1, Z0, X1 + 1, 6, Z1, 'wood_charred'); p.set(X1, 6, 41, 'tie', 'east'); [p.set(X1, 4, z, f'festival_pine_{i}', 'west') for i, z in enumerate((38, 41, 44))]; [p.set(X1, 6, z, 'tie', 'east') for z in range(Z0 + 1, Z1)]
    p.box(60, 3, Z1, 60, 5, Z1, 'timber'); p.set(61, 5, Z1, 'timber_beam'); p.set(62, 5, Z1, 'timber_beam')
    for x in (61, 62): p.set(x, 3, Z1, 'festival_fivecolour'); p.set(x, 4, Z1, 'festival_fivecolour'); p.set(x, 1, Z1 + 1, 'deck_stairs', 'north', 'bottom')
    p.box(X0, 7, Z0, X1, 7, Z1, 'wood_amber'); p.skirt(58, 60, 40, 42, 7, 'brown', wide=5); p.box(58, 8, 40, 60, 9, 42, 'wood_charred'); p.gable(58, 60, 40, 42, 10, 'brown', over=1, wall='plaster_white', side=1)
    for x in (57, 61):
        for z in (39, 43): p.set(x, 6, z, 'lantern_white')
    p.set(54, 6, 41, 'festival_board_stage', 'west'); p.set(62, 3, 39, 'festival_drum', 'west'); p.set(62, 3, 42, 'festival_drum_flat', 'west'); p.set(60, 3, 38, 'cushion', 'south'); p.set(58, 3, 38, 'cushion', 'south'); p.set(62, 3, 41, 'cushion', 'west')
    p.set(53, 1, 38, 'festival_brazier'); p.set(53, 1, 44, 'festival_brazier')
    for z in (38, 39, 40, 42, 43, 44): p.set(49, 1, z, 'festival_seat', 'east'); p.set(51, 1, z, 'festival_seat', 'east')

def float_(p):
    """The float, two storeys of black lacquer and gilt on four wheels, its ropes laid out ready: a band below, the clockwork boy above."""
    X0, X1, Z0, Z1 = 52, 58, 27, 31; edge = [(x, z, f) for x in range(X0, X1 + 1) for z, f in ((Z0, 'north'), (Z1, 'south'))] + [(x, z, f) for z in range(Z0, Z1 + 1) for x, f in ((X0, 'west'), (X1, 'east'))]; corners = {(X0, Z0): 'north', (X1, Z0): 'east', (X1, Z1): 'south', (X0, Z1): 'west'}
    for x in (53, 57):
        for z in range(Z0, Z1 + 1): p.set(x, 1, z, 'tie', 'east')
        p.set(x, 1, Z0 - 1, 'festival_wheel', 'east'); p.set(x, 1, Z1 + 1, 'festival_wheel', 'east')
    for x, z, f in edge:
        if x not in (53, 57) and (x, 1, z) not in p.at and x != X1: p.set(x, 1, z, 'festival_floatcloth', f)
    p.box(X0, 2, Z0, X1, 2, Z1, 'festival_lacquer')
    for x, z, f in edge: p.set(x, 2, z, 'festival_carved'); p.set(x, 6, z, 'festival_carved')
    p.box(X0 + 1, 6, Z0 + 1, X1 - 1, 6, Z1 - 1, 'festival_lacquer')
    for x, z, f in edge:
        if (x, z) in corners or x == 55 and z in (Z0, Z1): p.box(x, 3, z, x, 5, z, 'festival_lac_post')
        else:
            if not (x == X1 and z in (28, 29, 30)): p.set(x, 3, z, 'festival_floatrail', f)
            p.set(x, 5, z, 'festival_floatcloth', f)
        if (x, z) not in corners: p.set(x, 7, z, 'festival_floatrail', f)
    for (x, z), f in corners.items(): p.set(x, 7, z, 'festival_floatrail', f)
    for z in (28, 29, 30): p.set(X1 + 1, 1, z, 'festival_lacquer_stairs', 'west', 'bottom')
    for x in (53, 57):
        for z in (28, 30): p.box(x, 7, z, x, 9, z, 'festival_lac_post')
    # its roof, and lanterns all along the eaves
    for x in range(X0 - 1, X1 + 2):
        for i, (n, y) in enumerate((('lo', 10), ('hi', 10), ('lo', 11))): p.set(x, y, 26 + i, 'festival_lac_' + n, 'north'); p.set(x, y, 32 - i, 'festival_lac_' + n, 'south')
        p.set(x, 11, 29, 'festival_lac_end' if x in (X0 - 1, X1 + 1) else 'festival_lac_ridge', 'south' if x == X1 + 1 else 'north')
    p.box(X0, 10, 28, X1, 10, 30, 'festival_lacquer'); [p.box(x, 10, 28, x, 10, 30, 'festival_carved') for x in (X0, X1)]
    for x in range(X0, X1 + 1, 2): p.set(x, 9, 26, 'festival_lantern', 'north'); p.set(x, 9, 32, 'festival_lantern', 'south')
    p.set(57, 12, 29, 'festival_spear')
    p.set(53, 3, 29, 'festival_drum', 'west'); p.set(55, 3, 28, 'cushion', 'west'); p.set(55, 3, 30, 'cushion', 'west'); p.set(56, 3, 29, 'festival_drum_flat', 'west'); p.set(55, 5, 29, 'lantern_white'); p.set(53, 7, 29, 'festival_doll', 'west'); p.set(56, 7, 29, 'niwaki', 'north'); p.set(55, 9, 29, 'lantern_white')
    # the shaft, and two ropes to haul on
    for z in range(Z0, Z1 + 1): p.set(51, 1, z, 'tie', 'east')
    for x in range(44, 51): p.set(x, 1, 28, 'festival_haul'); p.set(x, 1, 30, 'festival_haul')

def tent(p):
    """The tent where the portable shrine rests on its trestles, with the casks people have sent, and the two who are running the whole thing."""
    x0, x1 = 58, 66
    for x in range(x0, x1 + 1):
        for z in range(10, 18): i = (z - 10) % 4; p.set(x, 4, z, f'festival_tent_{("lo", "hi", "hi", "lo")[i]}_white', 'north' if i < 2 else 'south')
    for x in (x0, 62, x1):
        for z, f in ((10, 'north'), (17, 'south')): [p.set(x, y, z, 'festival_pole_' + ('l' if f == 'north' else 'r') if x != x1 else 'festival_pole_' + ('r' if f == 'north' else 'l'), f) for y in (1, 2, 3)]
    for x in range(x0, x1 + 1):
        for y in (1, 2, 3): (x, y, 17) not in p.at and p.set(x, y, 17, 'festival_curtain' + ('_top' if y == 3 else ''), 'south')
    for z in range(10, 18):
        for y in (1, 2, 3): (x1, y, z) not in p.at and p.set(x1, y, z, 'festival_curtain' + ('_top' if y == 3 else ''), 'east')
    p.set(62, 3, 10, 'festival_title_miki')
    for x in range(59, 66): p.set(x, 1, 12, 'festival_trestle' if x in (60, 64) else 'festival_mikopole')
    p.set(62, 2, 12, 'festival_mikoshi')
    for x in range(61, 66): p.set(x, 1, 16, f'festival_sake_{1 + x % 3}'); (x % 4 != 1) and p.set(x, 2, 16, f'festival_sake_{1 + (x + 1) % 3}')
    p.set(59, 1, 15, 'table'); p.set(59, 1, 16, 'table'); p.set(59, 2, 15, 'festival_packs', 'west'); p.set(60, 1, 15, 'court_chair', 'west'); p.set(60, 1, 16, 'court_chair', 'west'); p.set(59, 2, 16, 'till', 'east')
    for x, z in ((60, 11), (64, 11), (60, 15), (64, 15)): p.set(x, 3, z, 'festival_bulb')

def chimes(p):
    """A way hung with wind chimes, bamboo over it to hang them from."""
    p.box(61, 0, 18, 63, 0, 34, 'gravel')
    for z in range(19, 35, 3):
        for x in (60, 64): p.box(x, 1, z, x, 4, z, 'bar_bamboo', 'y')
        for x in range(61, 64): p.set(x, 5, z, 'bar_bamboo', 'x'); p.set(x, 4, z, 'festival_chimes')
    for x in (60, 64): [p.set(x, 5, z, 'bar_bamboo', 'z') for z in range(19, 35)]
    for z in (20, 26, 32): p.set(64, 1, z + 1, 'festival_andon_2', 'west'); z != 26 and p.set(60, 1, z + 1, 'festival_andon_1', 'east')

def office(p):
    """Where the shrine sells its charms: one room, a counter open to the path, the drinks machines against its north wall."""
    X0, X1, Z0, Z1 = 55, 61, 50, 56
    p.box(X0, 0, Z0, X1, 0, Z1, 'deck')
    for x in range(X0, X1 + 1):
        for z, f in ((Z0, 'north'), (Z1, 'south')):
            for y in range(1, 5): p.set(x, y, z, 'beam_plaster_white' if y == 4 else 'dado_plaster_white' if y == 1 else 'post_plaster_white' if x in (X0, 58, X1) else 'plaster_white', f)
    for z in range(Z0 + 1, Z1):
        for y in range(1, 5): p.set(X1, y, z, 'beam_plaster_white' if y == 4 else 'dado_plaster_white' if y == 1 else 'post_plaster_white' if z == 53 else 'plaster_white', 'east')
        p.set(X0, 1, z, 'counter', 'west'); p.set(X0, 4, z, 'beam_plaster_white', 'west')
    p.door(59, 1, Z1, 'slide_wood', 'south')
    p.box(X0, 5, Z0, X1, 5, Z1, 'wood_amber'); p.gable(X0, X1, Z0, Z1, 5, 'grey', over=2, wall='plaster_white', side=1)
    p.box(X0 + 1, 5, Z0, X1 - 1, 5, Z1, 'wood_amber')
    p.set(54, 4, 53, 'festival_board_office', 'west')
    for z in (52, 54): p.set(X0, 2, z, 'festival_charmtray', 'west')
    p.set(X0, 2, 55, 'till', 'east'); p.set(X0, 2, 51, 'festival_wand')
    for z in (51, 52, 53, 54, 55): p.set(60, 1, z, 'bookcase', 'west'); p.set(60, 2, z, 'festival_charms', 'west'); z in (52, 54) and p.set(60, 3, z, 'festival_charms', 'west')
    p.set(57, 1, 51, 'desk', 'south'); p.set(57, 1, 52, 'chair', 'north'); p.set(59, 1, 51, 'festival_ema', 'south'); p.set(57, 1, 55, 'crate_stack', 'north')
    for z in (52, 54): p.set(57, 4, z, 'lantern_white')
    p.set(56, 1, 49, 'vend'); p.set(57, 1, 49, 'vend_blue'); p.set(58, 1, 49, 'bin'); p.set(59, 1, 49, 'bin')
    for z in (62, 63): p.stair(54, 1, z, 'west', 3, 'festival_sando', 'ishigaki') # (and up on to the back of the terrace)

def greattree(p):
    """The tree the place was built round: twice as old as the hall, a rope about its waist, planks in it where the crew string their lanterns from."""
    X, Z, Y = 9, 31, 4
    p.box(X - 1, Y, Z - 1, X + 1, 16, Z + 1, 'bark')
    for x, z, h in ((7, 31, 6), (11, 30, 7), (9, 29, 6), (9, 33, 7), (11, 32, 5), (7, 32, 5), (8, 29, 5), (10, 33, 5)): p.box(x, Y - 1, z, x, h, z, 'bark') # (roots)
    for a in range(-1, 2): p.set(X + a, 9, Z - 2, 'festival_rope_4'); p.set(X + a, 9, Z + 2, 'festival_rope_4', 'south'); p.set(X - 2, 9, Z + a, 'festival_rope_4', 'east'); p.set(X + 2, 9, Z + a, 'festival_rope_4', 'east')
    for a in (-1, 1): p.set(X + a, 8, Z - 2, 'festival_shide'); p.set(X + 2, 8, Z + a, 'festival_shide', 'east')
    # limbs: the way up it
    for q in ((11, 11, 31, 12, 11, 31), (6, 12, 31, 7, 12, 31), (9, 13, 27, 9, 13, 29), (11, 15, 32, 14, 15, 32), (5, 15, 30, 7, 15, 30), (9, 16, 33, 9, 16, 35)): p.box(*q, 'bark')
    p.box(10, 13, 28, 12, 13, 29, 'festival_greywood'); p.set(11, 12, 29, 'timber'); p.set(11, 12, 30, 'bark'); p.set(11, 13, 30, 'bark')
    p.box(14, 9, 32, 14, 14, 32, 'line_rope', 'y')
    for x, y, z, r in ((9, 19, 31, 5), (5, 18, 28, 4), (13, 19, 34, 4.2), (4, 18, 34, 4), (11, 20, 27, 3.6), (9, 22, 32, 4)): p.blob(x, y, z, r, 'leaf_green', .62, int(x * 3 + z), .03)

def hilltop(p):
    """The shrine that was here first. The road up to it, then a ring where they used to wrestle before the god, then the thing itself, its boards gone soft."""
    M, G = 'festival_moss', 'festival_greywood'
    # the road: stone steps, half swallowed
    was = 1
    for z in range(1, 48):
        h = max(was, int(rise(z) + .5)); step = h > was
        for x in range(4, 8):
            for y in range(h - 1 if h > 1 else 0, 9): p.at.pop((x, y, z), None)
            p.box(x, 0, z, x, h - 1, z, 'soil'); p.set(x, h - 1, z, M if H(x, z, 6) < .86 or step else 'turf')
            if step: p.set(x, h - 1, z, M + '_stairs', 'south', 'bottom')
        was = h
    for x in range(4, 8): p.set(x, 1, 1, 'festival_stop')
    for x in (3, 8): p.set(x, 1, 1, 'festival_fence_post')
    def old(z, broken=False):
        y = top(p, 3, z), top(p, 8, z); t = max(y) + 4
        p.box(3, y[0], z, 3, t - 1, z, 'festival_old_post')
        if not broken: p.box(8, y[1], z, 8, t - 1, z, 'festival_old_post'); p.box(3, t, z, 8, t, z, 'festival_old_top'); p.set(2, t, z, 'festival_old_tip', 'north'); p.set(9, t, z, 'festival_old_tip', 'south'); p.box(4, t - 2, z, 7, t - 2, z, 'festival_old_beam')
        else: p.box(8, y[1], z, 8, y[1] + 1, z, 'festival_old_post'); p.set(3, t, z, 'festival_old_top'); p.set(4, t, z, 'festival_old_tip', 'south'); p.set(2, t, z, 'festival_old_tip')
    old(5); old(17, True); old(26); old(44, True)
    for z in (19, 45): y = top(p, 6, z); [p.set(x, y, z, 'festival_old_beam') for x in range(4, 9)]
    # the ring: clay, straw bales sunk round it, two lines to start from
    for x in range(10, 27):
        for z in range(48, 63):
            r = ((x - 18) ** 2 + (z - 55) ** 2) ** .5
            if r < 5.7: p.set(x, 5, z, 'festival_dohyo')
    B, T = 'festival_bale', 'festival_bale_turn'
    for i in range(-2, 3): p.set(18 + i, 6, 50, B); p.set(18 + i, 6, 60, B); p.set(23, 6, 55 + i, B, 'east'); p.set(13, 6, 55 + i, B, 'east')
    for cells, (a, b) in ((((21, 50), (21, 51), (22, 51), (22, 52), (23, 52)), ('north', 'south')), (((23, 58), (22, 58), (22, 59), (21, 59), (21, 60)), ('east', 'west')), (((15, 60), (15, 59), (14, 59), (14, 58), (13, 58)), ('south', 'north')), (((13, 52), (14, 52), (14, 51), (15, 51), (15, 50)), ('west', 'east'))):
        for i, (x, z) in enumerate(cells): (i, x) != (3, 14) and p.set(x, 6, z, T, b if i % 2 else a)
    p.set(17, 6, 55, 'festival_ringline', 'east'); p.set(19, 6, 55, 'festival_ringline', 'east')
    # the old shrine: five across, on a step of stone, facing the ring; one door's still sealed, the other's gone in
    x0, x1, z0, z1 = 4, 8, 53, 57
    p.box(x0 - 1, 6, z0 - 1, x1 + 1, 6, z1 + 1, M); p.box(x0, 6, z0, x1, 6, z1, G); [p.set(10, 6, z, M + '_stairs', 'west', 'bottom') for z in (54, 55, 56)]
    for x in range(x0, x1 + 1):
        for z in range(z0, z1 + 1):
            if x in (x0, x1) and z in (z0, z1): p.box(x, 7, z, x, 9, z, 'festival_old_post')
            elif x == x0 or z in (z0, z1): p.box(x, 7, z, x, 9, z, G)
    for y in (7, 8): p.set(x1, y, 54, 'festival_old_doors', 'east')
    p.set(x1, 9, 54, G + '_slab', half='top'); p.set(x1, 9, 55, G + '_slab', half='top'); p.set(x1, 9, 56, G + '_slab', half='top'); p.set(x1, 7, 56, G + '_slab', half='bottom')
    p.skirt(6, 6, 55, 55, 10, 'brown', wide=4); p.set(6, 12, 55, 'ridge_brown', 'east'); [p.set(x, y, z, None) for x, y, z in ((5, 11, 53), (9, 10, 52), (3, 10, 58), (6, 11, 53), (4, 10, 51))]
    p.set(8, 11, 55, 'fern') if (8, 11, 55) not in p.at else None
    p.set(5, 7, 54, 'festival_fox'); p.set(5, 7, 56, 'festival_fox_old', 'east'); p.set(5, 7, 55, 'festival_candles'); p.set(5, 8, 55, 'festival_ofuda', 'east'); p.set(9, 8, 55, 'festival_lantern_torn') if False else None
    for z in (54, 55, 56): p.set(6, 6, z, 'play_loose', 'north'); p.set(6, 5, z, None); p.set(6, 4, z, None)
    for x in (5, 7):
        for z in (54, 55, 56): p.set(x, 5, z, 'soil')
    p.set(5, 7, 54, 'festival_fox', 'east')
    # foxes, some with their bibs still changed by somebody
    for x, z, n, f in ((10, 52, 'fox', 'east'), (10, 58, 'fox_old', 'east'), (11, 50, 'fox_old', 'south'), (25, 50, 'fox', 'west'), (25, 60, 'fox_old', 'west'), (9, 49, 'fox', 'east'), (9, 40, 'fox', 'west'), (3, 33, 'fox_old', 'east'), (8, 23, 'fox', 'west'), (3, 11, 'fox', 'east')):
        y = top(p, x, z); p.set(x, y, z, M); p.set(x, y + 1, z, 'festival_' + n, f)
    # up from the back of the terrace: two steps, and the same rope with the same notice
    for z in (62, 63):
        p.set(28, 5, z, None); p.set(28, 4, z, M + '_stairs', 'west', 'bottom'); p.set(27, 5, z, M + '_stairs', 'west', 'bottom'); p.set(29, 4, z, 'festival_stop', 'east')

def store(p):
    """What's been put away in the hill: the last float but one, and everything that went with it."""
    for x, z in ((8, 50), (13, 50), (8, 59), (13, 59), (16, 53), (16, 59)): p.box(x, 1, z, x, 3, z, 'timber')
    for x in range(13, 18): p.box(x, 1, 48, x, 3, 48, None); p.box(x, 1, 47, x, 3, 47, None); [p.set(x, y, 47, 'festival_planks') for y in (1, 2, 3)]; p.set(x, 4, 48, 'festival_greywood')
    for x in (12, 18): p.box(x, 1, 46, x, 4, 46, 'festival_old_post')
    p.box(13, 4, 46, 17, 4, 46, 'festival_old_beam'); p.set(15, 5, 46, 'festival_board_store'); p.set(15, 1, 46, 'festival_stop'); p.set(14, 1, 46, 'festival_stop'); p.set(16, 1, 46, 'festival_stop'); p.set(13, 1, 46, 'festival_stop'); p.set(17, 1, 46, 'festival_stop')
    # the float's carcass, on two wheels and its knees
    for x in (12, 16):
        for z in (54, 57): p.box(x, 1, z, x, 2, z, 'festival_lac_post')
    for x in range(12, 17):
        for z in (54, 57): p.set(x, 3, z, 'timber_beam')
    p.box(13, 1, 55, 15, 1, 56, 'festival_lacquer'); p.set(13, 1, 53, 'festival_wheel', 'east'); p.set(11, 1, 56, 'festival_wheel', 'north'); p.set(15, 1, 53, 'festival_haul')
    # straw to land on, under the floor that gives
    for x in (5, 6, 7):
        for z in (54, 55, 56): p.set(x, 1, z, 'festival_straw' if x == 6 else 'play_mat')
    for x, y, z, n, f in ((4, 1, 50, 'festival_sake_1', 'south'), (5, 1, 50, 'festival_sake_2', 'south'), (4, 2, 50, 'festival_sake_3', 'south'), (4, 1, 52, 'spool', 'east'), (4, 1, 59, 'festival_drum', 'east'), (6, 1, 60, 'festival_drum_flat', 'north'), (7, 1, 60, 'crate_stack', 'north'), (10, 1, 60, 'shelf', 'north'), (11, 1, 60, 'bookcase', 'north'), (12, 1, 60, 'bookcase', 'north'), (10, 2, 60, 'festival_masks_2', 'north'), (11, 2, 60, 'festival_masks_1', 'north'), (12, 2, 60, 'festival_masks_2', 'north'), (17, 1, 60, 'festival_mikoshi', 'west'), (10, 1, 49, 'festival_old_beam', 'north'), (11, 1, 49, 'festival_old_beam', 'north'), (9, 1, 49, 'festival_old_beam', 'north'), (15, 1, 50, 'pallet_load', 'north'), (4, 2, 57, 'festival_board_bank', 'east')): (x, y, z) not in p.at and p.set(x, y, z, n, f)
    for x, z in ((9, 53), (11, 58), (9, 57), (14, 58)): p.set(x, 3, z, 'festival_lantern_torn')
    for x, z in ((8, 53), (14, 59), (17, 55), (5, 59), (16, 50), (9, 51)): p.set(x, 1, z, 'festival_candles', 'north') if (x, 1, z) not in p.at else None
    p.set(10, 3, 55, 'strip_light', 'east'); p.set(11, 3, 52, 'strip_light')
    # the passage: a lamp in the wall every six, and in the room at the end of it two ropes as thick as a man, tied round a stone
    for x in (20, 26, 32, 47): p.set(x, 1, 55, 'festival_andon_2', 'south')
    for x in (37, 43):
        for z in (53, 59): p.box(x, 1, z, x, 4, z, 'pillar')
    p.box(39, 1, 55, 41, 1, 57, 'rock'); p.set(40, 2, 56, 'rock'); p.set(40, 3, 56, 'rock_slab', half='bottom')
    for x in (39, 40, 41): p.set(x, 2, 55, 'festival_rope_4'); p.set(x, 2, 57, 'festival_rope_4', 'south')
    p.set(39, 2, 56, 'festival_rope_4', 'east'); p.set(41, 2, 56, 'festival_rope_4', 'east'); p.set(38, 1, 54, 'festival_rope_3', 'west') if False else None
    for x, z in ((38, 54), (42, 54), (38, 58), (42, 58)): p.set(x, 1, z, 'festival_candles')
    for x in (38, 39, 41, 42): p.set(x, 1, 59, 'festival_sake_1' if x % 2 else 'festival_sake_3')
    p.set(40, 1, 59, 'festival_dog_a'); p.set(40, 4, 54, 'lantern_white'); p.set(40, 4, 58, 'lantern_white')

def backs(p):
    """Behind the stalls and round the edges: what makes it all go, and what's been left."""
    for x, z, n, f in ((27, 4, 'festival_genset', 'east'), (28, 7, 'festival_gas', 'east'), (28, 5, 'festival_gas', 'east'), (29, 8, 'trash', 'east'), (27, 12, 'crate_stack', 'east'), (27, 13, 'crate_y_stack', 'east'), (28, 14, 'festival_cooler', 'north'), (27, 18, 'festival_genset', 'east'), (28, 20, 'crate', 'west'), (27, 21, 'pallet', 'north'), (27, 22, 'pallet_load', 'north'), (29, 14, 'tyres', 'north'), (30, 20, 'drum', 'north'),
                       (55, 3, 'festival_genset', 'west'), (51, 7, 'festival_gas', 'west'), (55, 8, 'crate_stack', 'west'), (55, 9, 'crate_y', 'west'), (51, 15, 'trash', 'west'), (55, 14, 'festival_iceblock', 'west'), (52, 18, 'festival_genset', 'west'), (52, 21, 'crate_stack', 'west'), (52, 20, 'crate', 'west'), (53, 24, 'spool', 'north'), (56, 24, 'cone', 'north'), (57, 19, 'bin', 'west'), (57, 20, 'bin', 'west'), (57, 21, 'bin', 'west')): (x, 1, z) not in p.at and p.set(x, 1, z, n, f)
    for x, z in ((27, 5), (27, 6), (27, 17), (27, 19), (55, 4), (55, 5), (52, 17), (52, 19)): (x, 1, z) not in p.at and p.set(x, 1, z, 'festival_lead', 'east')
    for i, x in enumerate(range(53, 63)): i % 4 != 3 and p.set(x, 1, 3, ('bike', 'bike_blue', 'bike_sport')[i % 3], 'south')
    # a red umbrella over a red bench, twice; the ladder the firemen's club performs on
    for x, z in ((49, 34), (14, 45)): p.set(x, 1, z, 'festival_parasol_foot'); p.set(x, 3, z, 'festival_parasol'); p.set(x, 2, z, 'festival_parasol_foot'); [p.set(x + d, 1, z, 'festival_seat', 'north' if z == 45 else 'south') for d in (-1, 1)]
    p.box(48, 1, 32, 48, 8, 32, 'festival_ladder', 'y')
    # the ring of reeds you walk through for luck, on the hall's top step
    p.set(40, 1, 27, 'festival_reedring_foot', 'east'); p.set(40, 2, 27, 'festival_reedring', 'east')
    # the street: banners along the strip, two lamps, the board that says what's on
    for i, x in enumerate((12, 16, 20, 24, 51, 55, 59, 63)): p.set(x, 1, -5, 'festival_nobori_foot', 'south'); p.set(x, 2, -5, f'festival_nobori_{1 + i % 3}', 'south')
    for x in (7, 67): p.box(x, 1, -5, x, 4, -5, 'pole'); p.set(x, 5, -5, 'street_lamp', 'south')
    p.set(29, 1, -5, 'festival_plan', 'south')

def wood(p):
    """Cedars, a few broad trees among them, fern and shrub under; nothing in the road, nothing over the ring."""
    for i, (x, z, h) in enumerate(((1, 3, 13), (11, 5, 12), (2, 10, 15), (12, 11, 14), (18, 7, 12), (22, 13, 11), (15, 17, 14), (1, 19, 15), (11, 20, 13), (20, 21, 10), (1, 25, 13), (1, 39, 14), (2, 44, 15), (1, 50, 14), (1, 56, 16), (2, 62, 13), (8, 62, 14), (14, 63, 12), (21, 63, 13), (10, 46, 12), (26, 48, 11), (67, 8, 12), (68, 14, 14), (67, 21, 12), (68, 28, 13), (67, 35, 12), (68, 42, 14), (67, 49, 12), (68, 56, 14), (64, 60, 13), (57, 61, 11), (68, 62, 12))): cedar(p, x, z, h, i, 3.4 if x < 60 else 2.8)
    for i, (x, z, h, r, n) in enumerate(((16, 12, 5, 3, 'leaf_green'), (22, 18, 4, 2.6, 'leaf_green'), (22, 5, 5, 3, 'leaf_deep'), (15, 23, 4, 2.6, 'leaf_deep'), (64, 6, 4, 2.4, 'leaf_green'), (65, 53, 5, 2.6, 'leaf_green'))): tree(p, x, z, h, r, n, seed=i * 9)
    for i in range(420):
        x, z = int(27 * H(i, 1, 91)), 1 + int(62 * H(i, 2, 91)); z = z if x < 12 or z < 26 or z > 47 else 0
        if i % 5 == 0: x, z = 64 + int(6 * H(i, 3, 91)), 4 + int(59 * H(i, 4, 91))
        if not z or 4 <= x <= 7 and z < 48 or 10 <= x <= 26 and 48 <= z <= 62: continue
        y = top(p, x, z); g = p.at.get((x, y - 1, z), ('',))[0] if (x, y, z) not in p.at else ''
        if g.startswith('turf'): p.set(x, y, z, ('fern', 'fern', 'shrub', 'fern', 'azalea', 'fern', 'hydrangea')[i % 7], SIDES[i % 4])

def build():
    p = Plan('festival'); land(p); front(p); stalls(p); tower(p); hall(p); under(p); washing(p); stage(p); float_(p); tent(p); chimes(p); office(p); greattree(p); hilltop(p); store(p); backs(p); wood(p)
    for c in [c for c, b in p.at.items() if b[0].startswith('leaf_') and not (0 <= c[0] <= E and -6 <= c[2] <= 63)]: del p.at[c] # (nothing over next door's)
    return p
if __name__ == '__main__':
    import sys, concurrent.futures as cf
    from plan import shot
    S = sys.argv[1]; p = build(); p.check((0,)); p.save()
    v = [('v1', (40, 2.7, -9), (40, 5, 10), 70, True), ('v2', (-16, 34, -30), (36, 2, 30), 50, False), ('v3', (40, 7, 27.5), (30, 5, 48), 75, False), ('v4', (40, 60, 20), (40, 0, 31), 60, False)]
    with cf.ThreadPoolExecutor(4) as ex: list(ex.map(lambda j: shot(p, f'{S}/{j[0]}.png', j[1], j[2], j[3], (900, 600), j[4]), v))
