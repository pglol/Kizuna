"""Kata Core's own weapons: their models and textures (found, never made: no recipes), out of a few lines each.
A weapon stands up along y, its grip at the middle (8, 8, 8). Rounded things are a box and the same box turned 45 degrees.
python make.py"""
import json, pathlib, random
from PIL import Image
RES = pathlib.Path(__file__).resolve().parents[2] / 'kata-core/src/main/resources'; A = RES / 'assets/kata_core'
S = 32

class Sheet:
    """One 64x64 sheet, the way the staff's own is painted (given/bo_staff.png): strips eight across, wood in four flat tones side by side with darker flecks
    along the grain, cloth wound round on the slant, plain dark for a cap, the end of the wood. No noise and no rounding: straight boxes, aligned."""
    def __init__(s, name): s.name, s.im, s.n = name, Image.new('RGBA', (64, 64)), 0
    def put(s, f):
        x0 = s.n * 8; s.n += 1
        for y in range(64):
            for x in range(8): s.im.putpixel((x0 + x, y), tuple(f(x, y)) + (255,))
        return x0 // 4
    def grain(s, tones, fleck, seed, n=16, long=(3, 12)):
        r = random.Random(seed); m = [[tones[x // 2] for x in range(8)] for _ in range(64)]
        for _ in range(n):
            x, y, h = r.randrange(8), r.randrange(62), r.randint(*long)
            for k in range(y, min(64, y + h)): m[k][x] = fleck
        return s.put(lambda x, y: m[y][x])
    def wrap(s, base, under, over, step=8):
        def f(x, y): k = (y + x // 3) % step; return under if k == step - 2 else over if k == step - 1 else base
        return s.put(f)
    def plain(s, c): return s.put(lambda x, y: c)
    def end(s, base, ring): return s.put(lambda x, y: ring if y % 16 in (0, 1, 14, 15) or x in (0, 7) or x in (3, 4) and 5 < y % 16 < 10 else base)
    def save(s): s.im.save(A / f'textures/item/{s.name}.png')

def cub(x0, y0, z0, x1, y1, z1, u, cap=None, v=0):
    """A straight box: a strip of the sheet up each side of it (as many to the pixel as the staff has), and what its ends show."""
    h = min(16 - v, max(.6, (y1 - y0) / 3)); uv = [u, v, u + 2, round(v + h, 3)]; e = [cap if cap is not None else u, 0, (cap if cap is not None else u) + 2, 4]
    return {'from': [round(q, 3) for q in (x0, y0, z0)], 'to': [round(q, 3) for q in (x1, y1, z1)], 'faces': {k: {'uv': uv if k not in ('up', 'down') else e, 'texture': '#t'} for k in ('north', 'south', 'east', 'west', 'up', 'down')}}
def sq(y0, y1, w, u, cap=None, v=0, x=8, z=8): return [cub(x - w / 2, y0, z - w / 2, x + w / 2, y1, z + w / 2, u, cap, v)]

def oct(y0, y1, w, u, cap=None, v=0):
    """Round, near enough: eight-sided, two boxes and the same two turned an eighth (each a hair shorter, so no two ends lie in one another)."""
    a = w / 2; b = a * .4142; out = []
    for t in (0, 45):
        d = t / 45 * .012
        for e in (cub(8 - a, y0 + d, 8 - b, 8 + a, y1 - d, 8 + b, u, cap, v), cub(8 - b, y0 + d + .006, 8 - a, 8 + b, y1 - d - .006, 8 + a, u, cap, v)):
            if t: e['rotation'] = {'origin': [8, 8, 8], 'axis': 'y', 'angle': t}
            out.append(e)
    return out

OAK = ((99, 54, 27), (125, 72, 36), (151, 92, 46), (173, 112, 58)); OAK_F = (110, 64, 30); RED = ((82, 18, 15), (110, 27, 20), (138, 37, 26), (162, 50, 32)); RED_F = (94, 23, 18)
CREAM = ((225, 219, 200), (174, 168, 148), (243, 237, 219)); BLACK = (39, 37, 32)

class Tex:
    """One 32x32 sheet in strips 4 wide, each a stuff: how light it is down its length and the grain in it."""
    def __init__(s, name): s.name, s.im, s.n = name, Image.new('RGBA', (S, S)), 0
    def strip(s, rgb, grain=8, bands=None, seed=1):
        r = random.Random(seed); x0 = s.n * 4; s.n += 1; lines = [r.uniform(-1, 1) for _ in range(4)]
        for y in range(S):
            for x in range(4):
                k = lines[x] * grain + r.uniform(-1, 1) * grain * .45; c = bands(x, y) if bands else None; c = c or rgb
                s.im.putpixel((x0 + x, y), tuple(max(0, min(255, round(v + k))) for v in c) + (255,))
        return x0
    def save(s): (A / 'textures/item').mkdir(parents=True, exist_ok=True); s.im.save(A / f'textures/item/{s.name}.png')

def box(x0, y0, z0, x1, y1, z1, u, turn=0, v=0):
    h = min(y1 - y0, 31.9); f = S / 16; uv = [u / f + .02, v / f, (u + 4) / f - .02, min(16, (v + h) / f)]; cap = [u / f + .1, v / f, (u + 4) / f - .1, v / f + 1.4]
    e = {'from': [x0, y0, z0], 'to': [x1, y1, z1], 'faces': {k: {'uv': uv if k not in ('up', 'down') else cap, 'texture': '#t'} for k in ('north', 'south', 'east', 'west', 'up', 'down')}}
    if turn: e['rotation'] = {'origin': [8, 8, 8], 'axis': 'y', 'angle': turn}
    e['from'] = [round(a, 3) for a in e['from']]; e['to'] = [round(a, 3) for a in e['to']]
    return e
def rod(y0, y1, w, u, v=0, x=8, z=8):
    """Round, near enough: w across."""
    a = w / 2; b = a * .98
    l = [box(x - a, y0, z - a, x + a, y1, z + a, u, 0, v)]
    t = box(x - b, y0 + .01, z - b, x + b, y1 - .01, z + b, u, 45, v); t['rotation'] = {'origin': [x, 8, z], 'axis': 'y', 'angle': 45}; k = .92
    t['from'][0], t['to'][0], t['from'][2], t['to'][2] = x - b * k, x + b * k, z - b * k, z + b * k
    return l + [t]

def save(name, tex, els, gui=.5, turn=(0, 0, -45), lift=(0, 0, 0)):
    d = dict(gui=dict(rotation=list(turn), translation=list(lift), scale=[gui] * 3), ground=dict(rotation=[90, 0, 35], translation=[0, 1, 0], scale=[.6] * 3), fixed=dict(rotation=[0, 180, 45], scale=[gui * 1.1] * 3),
        thirdperson_righthand=dict(rotation=[0, 0, 0], scale=[.8] * 3), firstperson_righthand=dict(rotation=[-60, 0, 0], translation=[1, 3, 0], scale=[.7] * 3))
    (A / 'models/item').mkdir(parents=True, exist_ok=True)
    (A / f'models/item/{name}.json').write_text(json.dumps({'textures': {'t': f'kata_core:item/{tex}', 'particle': f'kata_core:item/{tex}'}, 'gui_light': 'front', 'display': d, 'elements': els}, separators=(',', ':')), encoding='utf8')

# ---- a bo: the one that was given (given/), as it is: 48 long, a cream wrap in the middle
g = json.loads((RES.parents[3] / 'tools/weapons/given/bo_staff_wrapped.json').read_text()); Image.open(RES.parents[3] / 'tools/weapons/given/bo_staff.png').save(A / 'textures/item/bo_staff.png')
for e in g['elements']:
    for f in e['faces'].values(): f['texture'] = '#t'
save('bo_staff', 'bo_staff', g['elements'], .3)

# ---- a bat: dull aluminium, long and slim, no thicker than a fist at the end of it; the one swelling run up in short steps; dark ribbed rubber to hold
t = Sheet('bat'); al = t.grain(((96, 106, 118), (112, 123, 136), (126, 138, 151), (140, 152, 165)), (118, 129, 142), 7, 5, (10, 30)); rub = t.put(lambda x, y: (44, 45, 49) if y % 4 < 1 else (74, 76, 82) if y % 4 == 2 else (60, 62, 67)); cap = t.plain((52, 54, 58)); end = t.plain((108, 118, 130)); t.save()
els = oct(4.0, 4.35, 1.75, cap, cap) + oct(4.35, 4.7, 1.45, cap, cap) + oct(4.7, 11.6, 1.02, rub, cap) + oct(11.6, 12.0, 1.2, cap, cap)
for i, (y, w) in enumerate(((12.0, .98), (13.6, 1.06), (14.8, 1.18), (15.8, 1.32), (16.8, 1.46), (17.8, 1.6), (18.8, 1.72), (19.9, 1.82), (21.2, 1.9))): els += oct(y, (13.6, 14.8, 15.8, 16.8, 17.8, 18.8, 19.9, 21.2, 27.4)[i], w, al, end, i)
save('bat', 'bat', els + oct(27.4, 27.75, 1.66, al, end), .52, lift=(-3, -3, 0))

# ---- knuckles: a bar across the end of the fist, four studs along it, a side down each edge, and the grip in the palm wound in cloth (its y: down the arm, out past the hand)
t = Sheet('brass_knuckles'); br = t.grain(((122, 88, 38), (152, 114, 52), (180, 140, 70), (204, 168, 94)), (138, 102, 44), 11, 8); lit = t.plain((214, 180, 106)); sh = t.plain((112, 80, 36)); cloth = t.wrap(*CREAM); t.save()
els = [cub(5.6, 9.9, 5.6, 10.4, 10.7, 8.2, br, br)] + [cub(5.7 + i * 1.2, 10.7, 5.9, 6.7 + i * 1.2, 11.4, 7.9, br, lit) for i in range(4)]
els += [cub(x, 9.0, 5.6, x + .5, 9.9, 10.6, sh, sh) for x in (5.6, 9.9)] + [cub(6.1, 9.0, 5.6, 9.9, 9.9, 6.1, sh, sh), cub(5.6, 9.0, 10.05, 10.4, 10.1, 10.75, cloth, cloth)]
save('brass_knuckles', 'brass_knuckles', els, 1.9, (28, 205, 0), (0, -3.6, 0))

# ---- a bokken: one piece of red hardwood, the least curve to it, a dark guard, the grip in cream cloth
t = Sheet('bokken'); wood = t.grain(RED, RED_F, 21); cloth = t.wrap(*CREAM); cap = t.plain(BLACK); end = t.end((150, 46, 30), (104, 26, 19)); t.save()
els = [cub(7.4, 4.0, 7.15, 8.6, 4.6, 8.85, cap, cap), cub(7.35, 4.6, 7.1, 8.65, 11.3, 8.9, cloth, cloth), cub(6.6, 11.3, 6.35, 9.4, 11.9, 9.65, cap, cap)]
for i in range(16): y0 = 11.9 + i; b = 1.5 * (i / 15) ** 2; els += [cub(7.5, y0, 7.25 - b, 8.5, y0 + 1.02, 8.75 - b, wood, end, i * .8)] # (a hair at a time: the curve reads as one line)
els += [cub(7.5, 27.9, 5.75, 8.5, 28.4, 6.75, wood, end)]
save('bokken', 'bokken', els, .54, (90, 45, -90), (-3.4, -3.4, 0))

# ---- nunchucks: two lengths of red hardwood, dark at the ends, cloth where they're held (the other half hangs from its own middle, along y)
t = Sheet('nunchucks'); wood = t.grain(RED, RED_F, 31); cloth = t.wrap(*CREAM); cap = t.plain(BLACK); steel = t.plain((142, 146, 152)); end = t.end((150, 46, 30), (104, 26, 19)); t.save()
half = lambda y, up: sq(y, y + 7.6, 1.45, wood, end) + sq(y + (1.4 if up else 3.4), y + (4.2 if up else 6.2), 1.65, cloth, cloth) + sq(y + (7.1 if up else 0) - .02, y + (7.6 if up else .5) + .02, 1.6, cap, cap)
save('nunchucks', 'nunchucks', half(4.0, True) + sq(11.6, 12.1, .9, steel, steel), 1, (0, 0, -40), (0, 0, 0))
save('nunchucks_end', 'nunchucks', sq(8.0, 8.5, .9, steel, steel) + half(8.5, False), 1)

# ---- a kanabo: dark iron in three steps, square studs in rows on every side, the grip in red cloth; the example of something too big for one hand
t = Sheet('kanabo'); iron = t.grain(((46, 47, 53), (58, 60, 67), (70, 72, 80), (84, 87, 95)), (52, 53, 59), 41, 12); stud = t.plain((132, 136, 144)); red = t.wrap((126, 38, 30), (78, 22, 19), (156, 58, 44)); cap = t.plain(BLACK); t.save()
els = oct(2.8, 3.5, 1.9, iron, iron) + oct(3.5, 13.2, 1.15, red, red) + oct(13.2, 13.8, 1.8, cap, cap)
for i, (y0, y1, w) in enumerate(((13.8, 16.4, 1.6), (16.4, 19.0, 1.85), (19.0, 21.8, 2.1), (21.8, 24.8, 2.35), (24.8, 30.0, 2.6))): els += oct(y0, y1, w, iron, iron, i * 2)
els += oct(30.0, 30.5, 2.1, cap, cap)
for i, (y, w) in enumerate(((17.7, 1.85), (20.4, 2.1), (23.3, 2.35), (25.7, 2.6), (27.4, 2.6), (29.1, 2.6))): a = w / 2 + .28; c = .34; els += [cub(8 - c, y - c, 8 - a, 8 + c, y + c, 8 + a, stud, stud), cub(8 - a, y - c, 8 - c, 8 + a, y + c, 8 + c, stud, stud)]
save('kanabo', 'kanabo', els, .44, lift=(-3.4, -3.4, 0))

# ---- a roll of bandage, a tail of it loose; and the cloth as it goes on
t = Tex('bandage_roll'); cloth = t.strip((232, 224, 206), 4, lambda x, y: (206, 196, 176) if y % 5 == 0 else None, 51); core = t.strip((196, 184, 162), 5, seed=52); t.save()
save('bandage', 'bandage_roll', rod(5.8, 10.2, 3.6, cloth) + rod(5.7, 10.3, 1.4, core) + [box(8, 6, 6.1, 11.4, 10, 6.35, cloth), box(11.2, 6, 5.6, 11.5, 10, 6.3, cloth)], 1.7, (28, 35, 0))
m = json.loads((A / 'models/item/bandage.json').read_text()); m['display']['thirdperson_righthand'] = m['display']['thirdperson_lefthand'] = dict(rotation=[0, 0, 90], translation=[0, 2, 0], scale=[.42] * 3); (A / 'models/item/bandage.json').write_text(json.dumps(m, separators=(',', ':')))
im = Image.new('RGBA', (16, 16)); r = random.Random(5)
for y in range(16):
    for x in range(16): k = r.randint(-4, 4); c = (201, 190, 168) if (y * 2 + x // 4) % 5 == 0 else (233, 225, 208); im.putpixel((x, y), tuple(v + k for v in c) + (255,))
im.save(A / 'textures/entity/bandage.png')

s, p, i, st, l, c, g = 'minecraft:stick', '#minecraft:planks', 'minecraft:iron_ingot', 'minecraft:string', 'minecraft:leather', 'minecraft:chain', 'minecraft:gold_ingot'
print('made')
