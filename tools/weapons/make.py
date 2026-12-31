"""Kata Core's own weapons: their models and textures (found, never made: no recipes), out of a few lines each.
A weapon stands up along y, its grip at the middle (8, 8, 8). Rounded things are a box and the same box turned 45 degrees.
python make.py"""
import json, pathlib, random
from PIL import Image
RES = pathlib.Path(__file__).resolve().parents[2] / 'kata-core/src/main/resources'; A = RES / 'assets/kata_core'
S = 32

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

# ---- a bo: red oak gone dark with hands, the ends a touch finer and shod in worn cloth
t = Tex('bo_staff'); wood = t.strip((112, 74, 46), 9, seed=3); dark = t.strip((78, 50, 33), 7, seed=4); tape = t.strip((214, 203, 180), 5, lambda x, y: (176, 164, 140) if (y + x) % 4 == 0 else None, 5); t.save()
save('bo_staff', 'bo_staff', rod(-6.5, 22.5, 1.5, wood) + rod(4.6, 11.4, 1.66, tape) + rod(-8, -6.5, 1.3, dark) + rod(22.5, 24, 1.3, dark) + rod(-6.3, -5.5, 1.62, dark) + rod(21.5, 22.3, 1.62, dark), .44)

# ---- a bat: ash, scuffed, black tape on the grip coming away at the end
t = Tex('bat'); ash = t.strip((196, 154, 102), 8, lambda x, y: (150, 108, 70) if (x * 7 + y * 5) % 29 == 0 else (120, 52, 44) if y in (13, 14) else None, 7); tape = t.strip((44, 42, 46), 5, lambda x, y: (70, 68, 74) if (y * 2 + x) % 5 == 0 else None, 8); end = t.strip((168, 126, 82), 6, seed=9); t.save()
save('bat', 'bat', rod(4.2, 5.1, 2.3, tape) + rod(5.1, 11.6, 1.35, tape) + rod(11.6, 14, 1.5, ash, 20) + rod(14, 16.5, 1.9, ash, 16) + rod(16.5, 18.6, 2.35, ash, 12) + rod(18.6, 26.2, 2.75, ash) + rod(26.2, 26.9, 2.2, end), .5, lift=(-3, -3, 0))

# ---- knuckles: four rings across a fist and the bar in the palm (its y: down the arm, out past the hand)
t = Tex('brass_knuckles'); br = t.strip((203, 160, 70), 9, lambda x, y: (236, 204, 122) if y % 6 == 0 else None, 11); sh = t.strip((138, 100, 42), 7, seed=12); t.save()
els = []
for i in range(4):
    x = 5.85 + i * 1.1; els += [box(x, 7.9, 5.5, x + .95, 10.05, 6.1, br), box(x + .12, 9.4, 5.1, x + .83, 10.6, 6.4, br, 0, 4), box(x - .06, 9.55, 6.1, x + 1.01, 10.0, 7.0, sh)]
els += [box(5.75, 7.7, 5.55, 10.2, 8.3, 6.05, sh), box(5.8, 7.4, 9.7, 10.2, 8.9, 10.3, br, 0, 8), box(5.62, 7.6, 5.9, 5.95, 8.6, 10.2, br), box(10.05, 7.6, 5.9, 10.38, 8.6, 10.2, br)]
save('brass_knuckles', 'brass_knuckles', els, 1.9, (28, 205, 0), (0, -1.5, 0))

# ---- a bokken: one piece of red oak, the least curve in it, a groove down the blade
t = Tex('bokken'); wood = t.strip((134, 72, 44), 8, seed=21); edge = t.strip((164, 98, 62), 6, seed=22); grip = t.strip((104, 52, 34), 6, lambda x, y: (84, 40, 27) if (y + x) % 5 < 2 else None, 23); guard = t.strip((58, 34, 26), 4, seed=24); t.save()
els = [box(7.35, 4.4, 7.1, 8.65, 11.3, 8.95, grip), box(7.45, 4.0, 7.2, 8.55, 4.4, 8.85, guard), box(6.7, 11.3, 6.4, 9.3, 11.9, 9.7, guard)]
for i in range(7): # (up the blade a piece at a time, each set back a hair: that's the curve)
    y0, y1, back = 11.9 + i * 2.05, 11.9 + (i + 1) * 2.05 + .02, .035 * i * i; els += [box(7.5, y0, 7.15 - back, 8.5, y1, 8.35 - back, wood, 0, i * 3), box(7.72, y0, 8.35 - back, 8.28, y1, 8.95 - back, edge, 0, i * 3), box(7.42, y0, 7.5 - back, 8.58, y1, 7.72 - back, grip, 0, i * 3)]
els += [box(7.5, 26.2, 5.7, 8.5, 27.0, 7.0, wood), box(7.72, 26.2, 7.0, 8.28, 26.6, 7.4, edge)]
save('bokken', 'bokken', els, .56, (90, 45, -90), (-3.4, -3.4, 0))

# ---- nunchucks: two lengths of dark oak, steel at the ends the chain's between (the other half hangs from its own middle, along y)
t = Tex('nunchucks'); wood = t.strip((52, 36, 32), 5, seed=31); red = t.strip((150, 42, 34), 7, seed=32); steel = t.strip((150, 154, 162), 9, seed=33); t.save()
half = lambda y: rod(y, y + 7.6, 1.35, wood) + rod(y + 5.6, y + 6.1, 1.5, red) + rod(y + 1.4, y + 1.9, 1.5, red)
save('nunchucks', 'nunchucks', half(4.0) + rod(11.6, 12.1, 1.1, steel), 1, (0, 0, -40), (0, 0, 0))
save('nunchucks_end', 'nunchucks', rod(8.0, 8.5, 1.1, steel) + half(8.5), 1)

# ---- a kanabo: iron, eight-sided, studded; the example of something too big for one hand
t = Tex('kanabo'); iron = t.strip((70, 72, 80), 7, lambda x, y: (102, 74, 58) if (x * 11 + y * 7) % 37 == 0 else None, 41); stud = t.strip((122, 126, 136), 10, seed=42); wrap = t.strip((116, 34, 32), 6, lambda x, y: (78, 22, 24) if (y + x * 2) % 6 < 2 else None, 43); t.save()
els = rod(2.6, 3.6, 2.6, iron) + rod(3.6, 13, 1.5, wrap) + rod(13, 14, 2.6, iron) + rod(14, 17.5, 2.9, iron) + rod(17.5, 22.5, 3.5, iron, 6) + rod(22.5, 29.5, 4.1, iron, 12) + rod(29.5, 30.4, 3.2, stud)
for y, w in ((16, 2.9), (19, 3.5), (21.4, 3.5), (24, 4.1), (26.4, 4.1), (28.6, 4.1)):
    a = w / 2 + .45; els += [box(7.45, y - .55, 8 - a, 8.55, y + .55, 8 + a, stud), box(8 - a, y - .55, 7.45, 8 + a, y + .55, 8.55, stud)]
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
