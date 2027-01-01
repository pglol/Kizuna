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

# ---- a kanabo: two eight-sided heads of dark iron, studded, one above the other, copper between them; a long thin shaft banded in copper, and a claw at the foot of it
t = Sheet('kanabo'); iron = t.grain(((58, 62, 68), (78, 84, 90), (104, 111, 117), (146, 153, 158)), (70, 75, 81), 41, 9, (14, 40)); dark = t.grain(((34, 37, 41), (41, 45, 49), (50, 55, 59), (60, 65, 70)), (38, 41, 45), 42, 10); stud = t.plain((116, 121, 128)); cop = t.grain(((122, 68, 38), (150, 86, 50), (178, 108, 66), (198, 130, 84)), (132, 76, 44), 43, 8); red = t.wrap((70, 72, 76), (44, 45, 49), (92, 94, 98)); cap = t.plain((92, 50, 28)); t.save()
els = oct(1.2, 15.2, 1.05, red, red) + [e for y0, y1, w in ((1.0, 2.2, 1.5), (5.2, 5.7, 1.45), (5.7, 7.0, 1.3), (7.0, 7.5, 1.45), (13.4, 13.9, 1.5), (13.9, 15.0, 1.75), (15.0, 15.4, 1.5)) for e in oct(y0, y1, w, cop, cap)]
els += [cub(x - .28, -1.1, z - .28, x + .28, 1.3, z + .28, dark, cop) for x, z in ((6.9, 8), (9.1, 8), (8, 6.9), (8, 9.1))] + [cub(7.4, -1.5, 7.4, 8.6, -.7, 8.6, cop, cap)] # (the claw)
for y0, y1, w in ((15.6, 22.0, 2.5), (23.6, 30.8, 2.9)):
    els += oct(y0, y0 + .5, w - .5, dark, dark) + oct(y1 - .5, y1, w - .5, dark, dark); a, c = w / 2, w / 2 * .4142 # bright on the flats, dark on the corners between
    els += [cub(8 - a, y0 + .5, 8 - c, 8 + a, y1 - .5, 8 + c, iron, dark), cub(8 - c, y0 + .506, 8 - a, 8 + c, y1 - .506, 8 + a, iron, dark)]
    for e in (cub(8 - a, y0 + .512, 8 - c, 8 + a, y1 - .512, 8 + c, dark, dark), cub(8 - c, y0 + .518, 8 - a, 8 + c, y1 - .518, 8 + a, dark, dark)): e['rotation'] = {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45}; els.append(e)
    for i in range(4):
        y = y0 + 1.2 + i * (y1 - y0 - 2.4) / 3; r = w / 2 + .38; q = .3
        for turn in (0, 45):
            for e in (cub(8 - q, y - q, 8 - r, 8 + q, y + q, 8 + r, stud, stud), cub(8 - r, y - q + .01, 8 - q, 8 + r, y + q - .01, 8 + q, stud, stud)):
                if turn: e['rotation'] = {'origin': [8, 8, 8], 'axis': 'y', 'angle': 45}
                if turn or i % 2 == 0: els.append(e)
els += oct(22.0, 23.6, 1.7, cop, cap) + oct(22.5, 23.1, 1.95, cop, cap) + oct(30.8, 31.9, 2.0, cop, cap)
save('kanabo', 'kanabo', els, .44, lift=(-3.6, -3.6, 0))

def blade(y0, y1, bend, wide, thick, steel, edge, end, tip=2.2, step=1.0, swell=0):
    """A blade with an edge to it: the back of it dull, the edge bright and half as thick, bending back (bend, by the end of it) a hair at a time, and a point cut on the slant."""
    out = []; n = round((y1 - y0) / step)
    for i in range(n):
        a = y0 + i * step; u = (a + step / 2 - y0) / (y1 - y0); b = bend * u * u; w = wide * (1 - .18 * u) + swell * math.sin(math.pi * min(1, u * 1.15)); back = 8 - w / 2 - b; front = 8 + w / 2 - b; left = (y1 - a - step / 2) / tip
        if left < 1: front = back + max(.3, w * left)
        mid = back + (front - back) * .58; h = thick / 2; out += [cub(8 - h, a, back, 8 + h, a + step + .015, mid, steel, end, i * .6 % 9), cub(8 - h * .55, a, mid, 8 + h * .55, a + step + .01, front, edge, end, i * .6 % 9)]
    return out
def sheath(y0, y1, bend, wide, thick, u, end, step=1.0, swell=0, tip=None, v=0):
    out = []; n = round((y1 - y0) / step)
    for i in range(n): a = y0 + i * step; q = (a + step / 2 - y0) / (y1 - y0); b = bend * q * q; w = wide * (1 - .1 * q) + swell * math.sin(math.pi * min(1, q * 1.15)); m = tip if tip is not None and a > y1 - 2.2 else u; out.append(cub(8 - thick / 2, a, 8 - w / 2 - b, 8 + thick / 2, a + step + .012, 8 + w / 2 - b, m, end, i * .7 % 9))
    return out
import math
STEEL = ((120, 130, 142), (134, 145, 157), (148, 159, 170), (160, 171, 181)); BRIGHT = ((206, 214, 220), (218, 225, 230), (228, 234, 238), (236, 241, 244))

# ---- a nodachi: taller than whoever has it. Pale cloth and dark diamonds to hold, a heavy round guard with claws to it, characters cut down the blade; its scabbard bone-white, a row of brass studs up it
t = Sheet('nodachi'); st = t.grain(STEEL, (128, 138, 150), 61, 6, (12, 34)); ed_ = t.grain(BRIGHT, (196, 205, 213), 62, 5, (4, 14)); grip = t.put(lambda x, y: (52, 50, 48) if abs((y % 8) - 3.5) + abs(x - 3.5) < 2.6 else (222, 216, 198) if (x + y) % 8 else (196, 188, 168)); brass = t.grain(((120, 90, 44), (148, 114, 58), (176, 140, 78), (198, 164, 98)), (132, 100, 50), 63, 7); dark = t.plain((48, 47, 46)); bone = t.grain(((196, 190, 170), (208, 202, 183), (219, 214, 196), (228, 223, 207)), (186, 179, 158), 64, 9, (8, 26)); cloth = t.wrap((206, 190, 172), (162, 140, 120), (226, 214, 198)); ink = t.plain((44, 42, 44)); t.save()
guard = oct(11.5, 12.0, 3.3, dark, dark) + oct(11.35, 11.5, 2.6, brass, brass) + oct(12.0, 12.15, 2.6, brass, brass)
claws = [cub(7.8, 12.0, 8 + s * 1.55 - .2, 8.2, 13.0, 8 + s * 1.55 + .2, brass, brass) for s in (-1, 1)] + [cub(7.8, 12.9, 8 + s * 1.85 - .18, 8.2, 13.7, 8 + s * 1.85 + .18, brass, brass) for s in (-1, 1)]
marks = []
for i in range(6): # (too small to read, and that they're writing is all they need to say)
    y = 14.0 + i * 1.15; z = 7.83 - 1.9 * ((y - 12) / 19.6) ** 2
    for a, b, c, d in ((-.3, .0, .3, .13), (-.06, -.28, .07, .36), ((-.3, .26, .1, .37), (-.28, -.26, -.14, .1), (.1, -.3, .3, -.18))[i % 3]): marks.append(cub(7.69, y + b, z + a, 8.31, y + d, z + c, ink, ink))
save('nodachi', 'nodachi', [cub(7.4, .9, 7.2, 8.6, 1.9, 8.8, brass, brass), cub(7.45, 1.9, 7.25, 8.55, 11.35, 8.75, grip, grip)] + guard + claws + [cub(7.62, 12.1, 7.2, 8.38, 12.9, 8.8, brass, brass)] + blade(12.0, 31.6, 1.9, 1.5, .6, st, ed_, ed_, 2.0, .98) + marks, .42, (90, 45, -90), (-3.6, -3.6, 0))
els = sheath(12.3, 31.9, 1.92, 2.0, 1.1, bone, bone, .98, tip=brass) + [cub(7.35, 12.3, 6.85, 8.65, 15.0, 9.15, cloth, cloth), cub(7.4, 15.6, 6.8, 8.6, 15.9, 9.1, brass, brass)]
for i in range(11): y = 17 + i * 1.18; z = 8 - 1.92 * ((y - 12.3) / 19.7) ** 2; els.append(cub(7.3, y - .2, z - .2, 8.7, y + .2, z + .2, brass, brass))
save('nodachi_sheath', 'nodachi', els, .42)

# ---- a nagamaki: as much to hold as there is blade. Black cord over white, red in the middle of it, a small black guard, a brass collar, a long bright blade
t = Sheet('nagamaki'); st = t.grain(((178, 186, 194), (190, 198, 205), (200, 208, 214), (210, 217, 222)), (184, 192, 199), 71, 5, (12, 34)); ed_ = t.grain(BRIGHT, (222, 229, 233), 72, 4, (6, 18)); cord = t.put(lambda x, y: (196, 192, 182) if y % 4 == 2 and 2 <= x <= 5 else (30, 30, 34) if y % 4 != 3 else (44, 44, 49)); red = t.wrap((142, 30, 28), (104, 20, 20), (166, 46, 40)); black = t.plain((32, 32, 36)); brass = t.plain((198, 160, 72)); lac = t.grain(((30, 29, 33), (36, 35, 40), (43, 42, 47), (54, 53, 58)), (34, 33, 37), 73, 5, (10, 30)); t.save()
save('nagamaki', 'nagamaki', [cub(7.4, -5.2, 7.25, 8.6, -4.6, 8.75, red, red), cub(7.45, -4.6, 7.3, 8.55, .6, 8.7, cord, cord), cub(7.43, .6, 7.28, 8.57, 5.8, 8.72, red, red), cub(7.45, 5.8, 7.3, 8.55, 11.4, 8.7, cord, cord), cub(6.9, 11.4, 6.5, 9.1, 11.8, 9.5, black, black), cub(7.6, 11.8, 7.2, 8.4, 12.9, 8.8, brass, brass)] + blade(12.0, 31.2, 1.7, 1.42, .56, st, ed_, ed_, 2.2, .96), .4, (90, 45, -90), (-2.6, -2.6, 0))
els = sheath(12.0, 31.8, 1.72, 1.9, 1.05, lac, lac, .99, tip=brass) + [cub(7.38, 12.0, 6.95, 8.62, 12.6, 9.05, brass, brass), cub(7.36, 14.2, 6.85, 8.64, 16.0, 9.05, red, red), cub(8.5, 13.2, 7.7, 8.8, 15.0, 8.3, red, red)]
save('nagamaki_sheath', 'nagamaki', els, .4)

# ---- a spear nagamaki: a short broad blade on a long red shaft, brass wherever one thing meets another, a ring at the foot of it
t = Sheet('spear_nagamaki'); st = t.grain(((112, 118, 126), (124, 131, 139), (136, 143, 151), (148, 155, 162)), (118, 124, 132), 81, 7, (8, 24)); ed_ = t.grain(BRIGHT, (200, 208, 215), 82, 5, (4, 14)); red = t.grain(((116, 20, 28), (140, 28, 36), (164, 38, 46), (186, 56, 62)), (126, 23, 31), 83, 7, (12, 36)); brass = t.grain(((150, 112, 38), (178, 138, 52), (204, 164, 72), (224, 188, 98)), (164, 124, 44), 84, 6); dark = t.plain((110, 80, 28)); silk = t.put(lambda x, y: (152, 44, 54) if (x + y) % 4 and (x - y) % 4 else (124, 32, 42)); t.save()
ring = [cub(7.72, -14.9, 7.0, 8.28, -14.4, 9.0, brass, brass), cub(7.72, -12.5, 7.0, 8.28, -12.0, 9.0, brass, brass)] + [cub(7.72, -14.5, z - .25, 8.28, -12.4, z + .25, brass, brass) for z in (6.85, 9.15)]
els = ring + oct(-12.1, -11.2, 1.0, brass, dark) + oct(-11.2, -9.0, 1.5, brass, dark) + oct(-9.0, 16.4, 1.15, red, red) + oct(1.4, 2.0, 1.5, brass, dark) + oct(2.0, 3.6, 1.35, brass, dark) + oct(3.6, 4.2, 1.5, brass, dark) + oct(15.4, 16.2, 1.5, brass, dark) + oct(16.2, 18.6, 1.75, brass, dark) + oct(18.6, 19.2, 2.1, brass, dark)
save('spear_nagamaki', 'spear_nagamaki', els + [cub(7.1, 19.2, 6.3, 8.9, 19.6, 9.7, brass, dark)] + blade(19.6, 31.7, 2.2, 1.7, .6, st, ed_, ed_, 2.6, .9308, 1.0), .36, (90, 45, -90), (-.9, -.9, 0))
save('spear_nagamaki_sheath', 'spear_nagamaki', sheath(19.7, 31.95, 2.2, 2.2, 1.15, silk, silk, .9423, 1.05, tip=brass) + [cub(7.35, 19.7, 6.6, 8.65, 20.7, 9.45, brass, dark)], .36)

# ---- a roll of bandage, a tail of it loose; and the cloth as it goes on
t = Tex('bandage_roll'); cloth = t.strip((232, 224, 206), 4, lambda x, y: (206, 196, 176) if y % 5 == 0 else None, 51); core = t.strip((196, 184, 162), 5, seed=52); t.save()
save('bandage', 'bandage_roll', rod(5.8, 10.2, 3.6, cloth) + rod(5.7, 10.3, 1.4, core) + [box(8, 6, 6.1, 11.4, 10, 6.35, cloth), box(11.2, 6, 5.6, 11.5, 10, 6.3, cloth)], 1.7, (28, 35, 0))
m = json.loads((A / 'models/item/bandage.json').read_text()); m['display']['thirdperson_righthand'] = m['display']['thirdperson_lefthand'] = dict(rotation=[0, 0, 90], translation=[0, 2, 0], scale=[.8] * 3); (A / 'models/item/bandage.json').write_text(json.dumps(m, separators=(',', ':')))
im = Image.new('RGBA', (16, 16)); r = random.Random(5)
for y in range(16):
    for x in range(16): k = r.randint(-4, 4); c = (201, 190, 168) if (y * 2 + x // 4) % 5 == 0 else (233, 225, 208); im.putpixel((x, y), tuple(v + k for v in c) + (255,))
im.save(A / 'textures/entity/bandage.png')

s, p, i, st, l, c, g = 'minecraft:stick', '#minecraft:planks', 'minecraft:iron_ingot', 'minecraft:string', 'minecraft:leather', 'minecraft:chain', 'minecraft:gold_ingot'
print('made')
