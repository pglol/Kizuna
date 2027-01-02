"""Where people can be, all over town: every seat and bed there's a way to, a stove to stand at, somewhere to stop and look; the pavements to walk, the alleys
to wait in, and the ways over the roofs a body on its own can take. For the town as town.py laid it (run after it): city/town_ground.spots and .runs.
Then who lives in the new houses, sits in the classrooms and works in the offices: kata_people_more.txt (kata_people.txt is written by hand and comes first)."""
import sys, math, random, collections
import numpy as np
import kit, plan
from plan import Plan, load, SEATS, STEP, kind
H = kit.H
# ---- whose house each one is. One family to a house, one house to a family, and nobody else in town has the name (kata_people.txt: Hayashi, Aoki, Morita)
# (home_matsu, 2 Playground Lane, is the player's own: see story.Waking. Nobody from here lives in it.)
FAMILIES = dict(home_tiled=('Hayashi', 'Asahina Street, the tiled house behind the shops'), home_modern=('Aoki', 'Asahina Street, the pale one with the long windows'),
    home_ume=('Kubo', '1 School Road'), home_kaede=('Ichikawa', '2 School Road'), home_corner=('Morita', '3 School Road'), home_fuji=('Maeda', '4 School Road'), home_tsuta=('Sugawara', '5 School Road'),
    home_sora=('Taguchi', '1 Playground Lane'), home_kurata=('Kurata', 'the Lanes, the old timber house'), home_seto=('Seto', 'the Lanes, the white house'), home_onishi=('Onishi', 'the Lanes, the tin house at the bend'),
    canal_kojima=('Kojima', 'the canal side, over the kitchen'), old_slope=('Ono', 'the old slope'))
PARTS = dict(home_lanes=(('home_kurata', 2, 9, 15, 19), ('home_seto', 38, 1, 47, 12), ('home_onishi', 22, 31, 35, 41)), canal_side=(('canal_kojima', 69, 1, 82, 7),))
part = lambda n, x, z: next((q[0] for q in PARTS.get(n, ()) if q[1] <= x <= q[3] and q[2] <= z <= q[4]), n)
def standing():
    """The town as it stands in the game: town.map, laid."""
    import town
    T = town.Town(); own = {}
    for l in (kit.RES / 'city/town.map').read_text(encoding='utf8').split('\n'):
        a = l.split()
        if not a: continue
        if a[0] == 'clear':
            lo, hi = [int(v) for v in a[1:4]], [int(v) for v in a[4:7]]
            for c in [(x, y, z) for x in range(lo[0], hi[0] + 1) for y in range(lo[1], hi[1] + 1) for z in range(lo[2], hi[2] + 1)]: T.at.pop(c, None)
        if a[0] == 'place':
            p = load(a[1]); x0, z0, t, y0 = int(a[2]), int(a[3]), int(a[4]), int(a[5]) if len(a) > 5 else 0; T.add(p, x0, z0, t, None, y0)
            if not a[1].startswith('town_'):
                for x, _, z in p.at: u, v = town.turned(x, z, t); own[u + x0, v + z0] = part(a[1], x, z)
    return T.at, own, town
at, own, town = standing()
P = Plan('_'); memo = {}
def tall(c):
    b = at.get(c)
    if not b: return 0
    if b not in memo: P.at = {(0, 0, 0): b}; memo[b] = Plan.tall(P, (0, 0, 0))
    return memo[b]
P.tall = tall; P.at = at
can = P.reach((150, 1, -4)); can = {c for c in can if c[1] < 90}; print('on foot from the street:', len(can), 'places')
road = {(x, z) for (x, y, z), b in at.items() if b[0].startswith(('asphalt', 'crosswalk', 'road_', 'drain_grate'))}
solid = lambda x, y, z: tall((x, y, z)) > .6
has = {l.split()[0] for f in (kit.RES / 'city').glob('*.spots') if f.stem != 'town_ground' for l in f.read_text(encoding='utf8').split('\n') if l.strip()}
spotted = {f.stem for f in (kit.RES / 'city').glob('*.spots') if f.stem not in ('town_ground', 'bath_park')}
roofed = lambda c: any(tall((c[0], y, c[2])) > .3 for y in range(c[1] + 2, c[1] + 9))
# (on top of a train, a wagon or a box of freight: nowhere to be sent)
atop = lambda c: any(at.get((c[0], c[1] - d, c[2]), ('',))[0].startswith(('station_a_', 'station_b_', 'station_vent', 'station_panto', 'station_ctn', 'station_wagon', 'station_van', 'station_bellows')) for d in (0, 1)) and not roofed(c)
aboard = lambda n: n.startswith(('station_a_seat', 'station_b_seat'))
out = []; bad = 0; add = lambda zone, kd, c, f, h, s: out.append((zone, kd, *c, f, h, *s))
# ---- seats, beds, stoves
for (x, y, z), (n, f, _) in sorted(at.items(), key=lambda q: (q[1][0] != 'home_bed', q[0])):
    q = own.get((x, z))
    if not q or q in spotted: continue
    if n in SEATS:
        kd, h = SEATS[n]; f = f if f in STEP else 'north'
        if kd == 'floor': f = next((g for g, (dx, dz) in STEP.items() if at.get((x + dx, y, z + dz), ('',))[0] in ('kotatsu', 'table', 'court_table', 'court_table_set')), f)
        dx, dz = STEP[f]; near = [(x + dx, y, z + dz), (x + dz, y, z + dx), (x - dz, y, z - dx), (x + dx + dz, y, z + dz + dx), (x + dx - dz, y, z + dz - dx), (x - dx, y, z - dz), (x + 2 * dz, y, z + 2 * dx), (x - 2 * dz, y, z - 2 * dx)]
        s = next((c for c in near if c in can and tall(c) == 0), None)
        if s and solid(x, y + 1, z) and not aboard(n): s = None # (a train's window is behind them, not over them)
        if s: add('train' if aboard(n) else q, kd, (x, y, z), f, h, s)
        else: bad += 1
    elif n in ('stove', 'sink') and f in STEP:
        s = (x + STEP[f][0], y, z + STEP[f][1])
        if s in can and tall(s) == 0: add(q, 'cook', s, plan.SIDES[(plan.TURN[f] + 2) % 4] if hasattr(plan, 'TURN') and f in plan.TURN else f, 0, s)
print('seats and beds nobody can get to:', bad)
# ---- somewhere to stop: in front of something worth a look, or just out of the way
seen = collections.defaultdict(list)
for c in sorted(can, key=lambda c: H(c[0], c[2], 61)):
    x, y, z = c; q = own.get((x, z))
    if not q or q in ('mall_hinata', 'street_asahina') or tall(c) or q.startswith('border'): continue
    if (gh := y) > 12 and q != 'office_block' or atop(c): continue
    if any(abs(x - a) + abs(z - b) + 2 * abs(y - e) < 9 for a, e, b in seen[q]): continue
    if not all((x + a, y, z + b) in can or tall((x + a, y, z + b)) > .3 for a, b in STEP.values()): continue
    f = next((g for g, (a, b) in STEP.items() if (d := at.get((x + a, y, z + b))) and kind(d[0]) == 'prop' and tall((x + a, y, z + b)) > .3), None)
    if not f: # (its back to a wall, looking out; or nothing near)
        w = next((g for g, (a, b) in STEP.items() if solid(x + a, y, z + b)), None)
        if not w or sum((x + a * k, y, z + b * k) in can for a, b in STEP.values() for k in (1, 2)) < 4: continue
        f = next(g for g, d in STEP.items() if d == (-STEP[w][0], -STEP[w][1])); kd = 'stand'
    else: kd = 'browse'
    seen[q].append((x, y, z)); add(q, kd, c, f, 0, c)
# ---- floors with room to train on
for q in ('dojo_kurogane', 'dojo_shirasagi', 'dojo_tengu', 'dojo_chikurin'):
    room = [c for c in can if own.get((c[0], c[2])) == q and roofed(c) and all((c[0] + a, c[1], c[2] + b) in can and not tall((c[0] + a, c[1], c[2] + b)) for a in (-1, 0, 1) for b in (-1, 0, 1))]; got = []
    for c in sorted(room, key=lambda c: (c[2], c[0])):
        if len(got) < 8 and all(max(abs(c[0] - g[0]), abs(c[2] - g[2]), 9 * abs(c[1] - g[1])) >= 2 for g in got): got.append(c); add(q, 'train', c, ('north', 'south')[len(got) % 2], 0, c)
# ---- the pavements, the ways between, and the footpaths out of town
walks = []; grid = collections.defaultdict(list)
def pave(x, z): # (the pavement of a street, 6 wide either side of it, whatever leans out over it)
    return any(a <= x <= b and 6 < abs(z - c) <= 12 for a, b, c in town.EW) or any(a <= z <= b and 6 < abs(x - c) <= 12 for a, b, c in town.NS)
for c in sorted(can, key=lambda c: H(c[0], c[2], 66)):
    x, y, z = c
    if not pave(x, z) or y > 6 or (x, z) in road or tall(c) > .6 or not all((x + a, z + b) not in road and any((x + a, y + e, z + b) in can for e in (0, 1, -1)) for a in (-1, 0, 1) for b in (-1, 0, 1)): continue
    if any(max(abs(x - a), abs(z - b)) < 5 for u in range(-1, 2) for v in range(-1, 2) for a, b in grid[x // 7 + u, z // 7 + v]): continue
    grid[x // 7, z // 7].append((x, z)); walks.append(c); add('town', 'pave', c, 'north', 0, c)
for c in sorted(can, key=lambda c: H(c[0], c[2], 62)):
    x, y, z = c; n = at.get((x, y - 1, z), at.get(c, ('',)))[0]
    if (x, z) in own and own[x, z] not in ('forest_road', 'station_yard') or n.startswith(('turf', 'soil', 'borders', 'rock', 'leaf')) or (x, z) in road or tall(c) > .6 or roofed(c) or atop(c): continue
    if not all((x + a, z + b) not in road and any((x + a, y + e, z + b) in can for e in (0, 1, -1)) for a in (-1, 0, 1) for b in (-1, 0, 1)): continue
    if any((abs(x - a) + abs(z - b)) < 7 for u in range(-1, 2) for v in range(-1, 2) for a, b in grid[x // 7 + u, z // 7 + v]): continue
    grid[x // 7, z // 7].append((x, z)); walks.append(c); add('town', 'walk', c, 'north', 0, c)
# ---- down an alley: a wall close on both sides, off the street, somewhere to lean
alleys = []
for c in sorted(can, key=lambda c: H(c[0], c[2], 63)):
    x, y, z = c
    if tall(c) or y > 9 or (x, z) in road or any((x + a, z + b) in road for a in range(-8, 9) for b in range(-8, 9)): continue
    if own.get((x, z), 'neon_gate') not in ('neon_gate', 'old_slope', 'canal_side', 'home_lanes', 'street_asahina', 'works_higashi', 'harbour', 'station_yard') or roofed(c) or atop(c): continue
    for (a, b), f in (((1, 0), 'west'), ((-1, 0), 'east'), ((0, 1), 'north'), ((0, -1), 'south')):
        if not all(solid(x + a, y + k, z + b) for k in (0, 1, 2)): continue
        w = next((k for k in range(1, 8) if solid(x - a * k, y + 1, z - b * k)), None)
        if not w or w < 3 or not all((x - a * k, y, z - b * k) in can for k in range(1, 3)): continue
        if all(abs(x - q[0]) + abs(z - q[2]) > 20 for q in alleys): alleys.append(c); add('town', 'alley', c, f, 0, c)
        break
# ---- where crowds hang about: open ground, four or five round a middle
knots = []
def knot(q, kd, n=4, k=1):
    room = [c for c in can if own.get((c[0], c[2])) == q and not roofed(c) and not atop(c) and all((c[0] + a, c[1], c[2] + b) in can and not tall((c[0] + a, c[1], c[2] + b)) for a in range(-2, 3) for b in range(-2, 3))]; got = []
    for c in sorted(room, key=lambda c: H(c[0], c[2], 64)):
        if len(got) < k and all(math.dist(c, g) > 25 for g in knots):
            got.append(c); knots.append(c)
            for i, (a, b, f) in enumerate(((0, -2, 'south'), (2, 0, 'west'), (0, 2, 'north'), (-2, 0, 'east'))[:n]): add(kd, 'knot', (c[0] + a, c[1], c[2] + b), f, 0, (c[0] + a, c[1], c[2] + b))
    print(kd, q, got or 'NO ROOM')
for q, kd, n, k in (('works_higashi', 'tetsu', 4, 1), ('harbour', 'sabi', 4, 2), ('building_site', 'kaze', 4, 1), ('bath_park', 'lilies', 4, 1), ('neon_gate', 'sabi', 3, 2), ('station_yard', 'tetsu', 3, 1), ('canal_side', 'kaze', 3, 1), ('forest_arena', 'kaze', 4, 2), ('forest_arena', 'tetsu', 4, 1), ('school_grounds', 'yard', 4, 3), ('forest_road', 'lilies', 3, 2)): knot(q, kd, n, k)
# ---- the roofs, for a body on its own: a wall it can go up from the ground, and an edge it can leave
top = {}
for x, y, z in at:
    if tall((x, y, z)) > .3: top[x, z] = max(top.get((x, z), -99), y)
stand = {(x, z): y + (1 if tall((x, y, z)) > .6 else 0) for (x, z), y in top.items() if (x, z) in own and not at[x, y, z][0].startswith(('leaf', 'bark', 'borders', 'turf', 'soil')) and not own[x, z].startswith(('border', 'forest'))}
low = {}
for c in can: low[c[0], c[2]] = min(low.get((c[0], c[2]), 99), c[1])
roof, R = {}, []
for c in sorted(stand):
    if c in roof or stand[c] - low.get(c, 0) < 4 and c in low or stand[c] < 4: continue
    roof[c] = len(R); q = [c]; got = []
    while q:
        a = q.pop(); got.append(a)
        for d in STEP.values():
            b = a[0] + d[0], a[1] + d[1]
            if b in stand and b not in roof and abs(stand[b] - stand[a]) <= .1: roof[b] = len(R); q.append(b)
    R.append(got)
big = {i for i, g in enumerate(R) if len(g) >= 8}; runs = []; kept = collections.Counter(); clear = lambda x, y, z: not any(tall((x, y + k, z)) > .05 or at.get((x, y + k, z), ('',))[0] in plan.LINES for k in range(3))
for (x, z), i in sorted(roof.items(), key=lambda q: H(*q[0], 65)):
    if i not in big: continue
    y = stand[x, z]
    for a, b in STEP.values():
        c = x + a, z + b
        if c in roof and roof[c] == i or not clear(x, y, z): continue
        if c in low and 3 <= y - low[c] <= 11 and kept['up', i] < 2 and (c not in road) and all(clear(c[0], h, c[1]) for h in range(low[c], y)) and all(tall((x, h, z)) >= .9 for h in range(low[c], y)) and (c[0], low[c], c[1]) in can:
            runs.append(('up', c[0], low[c], c[1], x, y, z, -1, i)); kept['up', i] += 1; continue
        for k in range(1, 6):
            c = x + a * k, z + b * k; j = roof.get(c)
            if j is not None and j != i and j in big:
                up = stand[c] - y
                if -5 <= up <= (1 if k > 1 else 4) and k <= 4 and kept[i, j] < 2 and clear(c[0], stand[c], c[1]): runs.append(('hop', x, y, z, *(c[0], stand[c], c[1]), i, j)); kept[i, j] += 1
                break
            if any(tall((c[0], y + h, c[1])) > .05 for h in range(3)): break
(kit.RES / 'city/town_ground.spots').write_text('\n'.join(' '.join(map(str, s)) for s in out) + '\n', encoding='utf8', newline='\n')
(kit.RES / 'city/town_ground.runs').write_text('\n'.join(' '.join(map(str, s)) for s in runs) + '\n', encoding='utf8', newline='\n')
print('spots:', dict(collections.Counter(s[1] for s in out)), '| runs:', dict(collections.Counter(r[0] for r in runs)))
by = collections.defaultdict(collections.Counter)
for s in out: by[s[0]][s[1]] += 1
for k, v in sorted(by.items()): print(' ', k, dict(v))

# ---- who they are
rnd = random.Random(20261230); names = set(l.split(';')[0] for l in (kit.RES / 'kata_people.txt').read_text(encoding='utf8').split('\n') if ';' in l and l[0] not in ' #')
FAMILY = 'Arai Endo Fukuda Harada Hirano Ichikawa Imai Iwata Kaneko Kikuchi Kojima Kubo Maeda Maruyama Miyazaki Murata Nagata Nishida Noguchi Nomura Oda Ono Otsuka Sakai Sakamoto Sugawara Sugiyama Taguchi Takeda Taniguchi Tsuchiya Uchida Ueda Wada Yokota Yoshikawa'.split()
GIVEN = 'Asami Ayumu Chika Daigo Eiji Fumi Genta Haruto Hikari Ibuki Izumi Kaho Kana Kazu Kohei Koji Kota Kyo Mai Mana Masato Michi Miku Minato Misaki Mitsu Momo Nagi Natsu Noa Reo Rika Ruka Ryota Saki Satsuki Shiori Shota Suzu Taiga Tamaki Tatsu Toma Tsubasa Yamato Yori Yua Yusuke'.split()
FAMILY = [f for f in FAMILY if f not in {q[0] for q in FAMILIES.values()}]
LINES = dict(
    pupil=["Is it lunch? It's gotta be lunch.", "I HAD the homework. I had it. I'm so cooked.", "Don't cut by the canal. Just don't.", "Window seat. I've learned nothing. I know every bird.", "We race home over the walls. Loser buys.", "Exams next week. Don't say the word.", "Somebody on a roof waved at me. I waved back. Was that bad?"],
    work=["Ten-minute break. Eight now. ...Seven.", "Lift's out. Ninth floor. Don't make me talk.", "Do I look like I slept?", "One more form, then I'm free. I said that Tuesday.", "Nice view. That's the whole job. Nice view.", "You from the fourth floor? No? Good. Hi."],
    hand=["Hat on or step back, kid.", "Watch the ropes. Watch the edge. Never trust a gull.", "Done by spring. Never said which one.", "We start before the birds. The birds complain.", "\"Lift with your legs.\" The guy who says that? Never lifted."],
    out=["Wall table. Always. Nobody's behind you.", "One drink, I said. That was three ago.", "Front pocket, kid. Your money. Front pocket.", "They got my buddy right there. Broad daylight. Nobody saw. Sure.", "You eat yet? Get the skewers. Trust me.", "They're late. They're always late. ...I'd wait longer. Don't tell them.", "Used to be quiet here. I hated it, actually."],
    park=["The pigeons know me. That one's Kenji.", "Shh. Hear that? They're filling the baths.", "Warm today. ...My wife liked it warm.", "Rain tonight. The knees don't lie.", "You lot and your roofs. We used the gate. ...Mostly."],
    home=["Just got the washing in. Now watch it not rain.", "Step! ...Everyone. Every single time.", "It's a quiet street. Keep it that way, hm?", "You've gotten thin. Here, take some oranges.", "Hill people keep chickens. Five a.m. You'll see."],
    train=["Again. That's the secret. Just, again.", "Can't feel my arms. It's kinda great.", "Sensei says I drop my left. I got hit saying \"no I don't\".", "Come watch. Shoes off. SHOES."])
def who(family=None):
    while (n := f'{family or rnd.choice(FAMILY)} {rnd.choice(GIVEN)}') in names: family = family if rnd.random() < .9 else None
    names.add(n); return n
import re
L = {k: int(v) for k, v in re.findall(r'\b([A-Z_]+) = (\d+)', (kit.RES.parents[3] / 'kata-core/src/main/java/net/pglol/kata/Looks.java').read_text(encoding='utf8'))}
def look(clothes, accent=None):
    o = L[rnd.choice(clothes)]; old = clothes == OLD; hair = rnd.choice([L[k] for k in (('LONG', 'BOB', 'FRINGE') if o in (L['SAILOR'], L['BLOUSE'], L['DRESS']) else ('SHORT', 'SPIKY', 'SWEPT', 'UNDERCUT', 'FRINGE', 'BOB')) if k in L])
    return f"{rnd.choice((0, 0, 1, 1, 2, 3))} {hair} {L['GREY'] if old else rnd.choice((0, 0, 0, 1, 2, 2, 3))} {rnd.choice((0, 0, 0, 1))} {o} {rnd.randrange(12) if accent is None else accent}"
KID, OFFICE, HAND, CASUAL, OLD, FIGHT = ('GAKURAN', 'SAILOR', 'BLAZER', 'SAILOR'), ('SUIT', 'SUIT', 'BLOUSE'), ('OVERALLS', 'OVERALLS', 'HOODIE'), ('HOODIE', 'TEE', 'DRESS', 'CARDIGAN', 'TRACKSUIT', 'BLOUSE', 'TEE'), ('CARDIGAN', 'CARDIGAN', 'BLOUSE'), ('GI',)
rows = ['# Written by tools/city/people.py: who lives in the new houses, sits in the classrooms, works and goes about. (kata_people.txt has the ones written by hand.)']; count = collections.Counter()
def person(line, clothes, home, week, family=None, size=None, accent=None):
    rows.append(f"{who(family)}; {look(clothes, accent)}; {size or round(rnd.uniform(.94, 1.08), 2)}; {home}; {rnd.choice(LINES[line])}"); rows.extend(' ' + w for w in week); count[line] += 1
def trip(days, a, b, places):
    """An evening, or an afternoon: one place and then another."""
    p, q = rnd.sample(places, 2); m = round((a + b) / 2, 1); return [f'{days} {a}-{m} visit {p}', f'{days} {m}-{b} visit {q}']
EVENING, DAY = ['neon_gate', 'festival', 'old_slope', 'neon_gate', 'canal_side'], ['bath_park', 'festival', 'canal_side', 'neon_gate', 'old_slope', 'harbour']
CLASSES = ['school_1a', 'school_1b', 'school_2a', 'school_2b', 'school_2c', 'school_3a', 'school_3b', 'school_3c']; seats = collections.Counter({c: 11 for c in CLASSES}); two = lambda: ','.join(sorted(rnd.sample(['mon', 'tue', 'wed', 'thu', 'fri', 'sat', 'sun'], 2), key='mon tue wed thu fri sat sun'.split().index))
def pupil(home, family=None):
    c = max(CLASSES, key=lambda k: seats[k]); seats[c] -= 1; after = rnd.choice([[f'mon-fri 15.5-17.5 drill {rnd.choice(DOJOS)}'], [f'mon-fri 15.5-17 visit school_grounds'], trip('mon-fri', 15.5, 18, DAY), []])
    person('pupil', KID, home, [f'mon-fri 8.2-15.5 class {c}'] + after + trip('sat,sun', rnd.choice((11, 13)), rnd.choice((16, 18)), DAY), family, round(rnd.uniform(.86, .98), 2), L['RED'])
DOJOS = ['dojo_kurogane', 'dojo_shirasagi', 'dojo_tengu', 'dojo_chikurin']; JOBS = [('work', OFFICE, 'mon-fri 9-18 desk office_block'), ('hand', HAND, 'mon-sat 7-16 visit harbour'), ('hand', HAND, 'mon-sat 7.5-16.5 visit building_site'), ('work', OFFICE, 'mon-fri 8-17 desk school_wing'), ('hand', HAND, 'mon-fri 8-17 visit station_yard')]
beds = lambda q: by[q]['bed']; j = 0
for home in [h for h in FAMILIES if h not in ('home_modern', 'home_tiled', 'home_corner')] + ['canal_side']:
    fam = FAMILIES[home][0] if home in FAMILIES else rnd.choice(FAMILY)
    for i in range(home == 'home_onishi', beds(home)): # (two grown up, then the children; old Gen of the Onishis is in kata_people.txt)
        if home == 'old_slope': person('park', OLD, home, trip('mon-sun', 9, 12, ['bath_park', 'old_slope', 'canal_side']) + ['mon-sun 14-17 visit bath_park'], fam, .93)
        elif i >= 2: pupil(home, fam)
        else: k = JOBS[j % len(JOBS)]; j += 1; person('home', k[1], home, [k[2]] + trip('tue,fri', 18.5, 21.5, EVENING) + trip('sun', 11, 15, DAY), fam)
while sum(seats.values()) > 0: pupil('out')
for c in CLASSES: person('work', OFFICE, 'out', [f'mon-fri 8-15.6 teach {c}', 'mon-fri 15.6-17 desk school_wing'])
for _ in range(30): t = rnd.choice((11.5, 12, 12.5, 13)); person('work', OFFICE, 'out', [f'mon-fri {t}-{t + 1} visit {rnd.choice(["neon_gate", "bath_park", "festival"])}', f'mon-fri {rnd.choice((8.5, 9))}-{rnd.choice((17, 18, 19))} desk office_block'] + (trip(two(), 19, 22.5, EVENING) if rnd.random() < .6 else []))
for q, n in (('harbour', 12), ('building_site', 10), ('station_yard', 7)):
    for _ in range(n): person('hand', HAND, 'out', [f'mon-sat {rnd.choice((6.5, 7, 7.5))}-{rnd.choice((15.5, 16, 17))} visit {q}'] + (trip(two(), 18, 21, EVENING) if rnd.random() < .5 else []))
for _ in range(14): person('park', OLD, 'out', trip('mon-sun', rnd.choice((8, 9, 10)), rnd.choice((13, 15, 17)), ['bath_park', 'canal_side', 'old_slope', 'school_corner', 'festival']))
for _ in range(56): a = rnd.choice((15, 16, 17, 18, 19)); d = ','.join(sorted({*two().split(','), *two().split(',')}, key='mon tue wed thu fri sat sun'.split().index)); person('out', CASUAL, 'out', trip(d, a, min(24, a + rnd.choice((3, 4, 5))), EVENING))
for _ in range(34): a = rnd.choice((9, 10, 11, 12)); d = ','.join(sorted({*two().split(','), *two().split(',')}, key='mon tue wed thu fri sat sun'.split().index)); person('out', CASUAL, 'out', trip(d, a, a + rnd.choice((3, 4, 6)), DAY))
for q in DOJOS:
    person('train', FIGHT, 'out', [f'mon-sat 9-20 hold {q}'], size=1.05)
    for _ in range(7): a = rnd.choice((9, 10, 14, 16, 17)); person('train', FIGHT, 'out', [f'{rnd.choice(("mon,wed,fri", "tue,thu,sat", "mon-sat"))} {a}-{a + 3} drill {q}'])
(kit.RES / 'kata_people_more.txt').write_text('\n'.join(rows) + '\n', encoding='utf8', newline='\n'); print('people:', sum(count.values()), dict(count))
# ---- and where to find each family: name; the zone it lives in; where you'd stand at the door; the address as you'd say it
plates = {}
for c, (n, f, _) in at.items():
    if n.startswith('home_name_'): plates.setdefault(n.split('_')[2], []).append((c, f))
where = []
for home, (fam, address) in FAMILIES.items():
    got = sorted(plates.get(fam.lower(), ()))
    if got: (x, y, z), f = got[-1]; dx, dz = STEP[f]; c = next(q for q in ((x + dx * k, y - d, z + dz * k) for k in (0, 1, 2, 3) for d in (1, 2, 0, 3)) if q in can)
    else: c = next(tuple(s[8:11]) if len(s) > 10 else tuple(s[-3:]) for s in out if s[0] == home and s[1] == 'bed')
    zone = dict(home_tiled='hayashi', home_modern='aoki', home_corner='morita').get(home, home); where.append(f"{fam}; {zone}; {' '.join(map(str, c))}; {address}")
(kit.RES / 'city/homes.txt').write_text('\n'.join(where) + '\n', encoding='utf8', newline='\n'); print('families:', len(where))
import finds; finds.find(at, own, can, tall, roofed)
