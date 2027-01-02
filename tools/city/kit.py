"""The city's own blocks: draws every texture, writes every model, blockstate and name, and the list CityKit registers from.  python kit.py
Flat colour in two or three tones, clean edges, shade that leans blue: drawn, not photographed. Every shop and maker here is made up."""
import json, pathlib, re, shutil
import numpy as np
from PIL import Image, ImageDraw, ImageFont
RES = pathlib.Path(__file__).resolve().parents[2] / 'kata-mod/src/main/resources'
ASSETS = RES / 'assets/kata'
S = 32
TEX, BLOCKS = {}, {}                       # name -> image; name -> dict(kind, els, light, name, glass)
def rgb(h): return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))
def mix(a, b, k): return tuple(int(a[i] + (b[i] - a[i]) * k) for i in range(3))
INK, SKY = (38, 34, 58), (255, 250, 236)
def dark(c, k=.25): return mix(c, INK, k)
def lite(c, k=.25): return mix(c, SKY, k)
def H(*n):
    v = 2166136261
    for i in n: v = ((v ^ (int(i) & 0xffffffff)) * 16777619) & 0xffffffff
    v ^= v >> 13; v = v * 0x5bd1e995 & 0xffffffff
    return ((v ^ v >> 15) & 0xffff) / 65536
def tex(name, w=S, h=S, bg=(0, 0, 0, 0)):
    im = Image.new('RGBA', (w, h), bg if len(bg) == 4 else bg + (255,)); TEX[name] = im; return im, ImageDraw.Draw(im)

# ---- what walls are faced with
def tiles(name, c, w=4, h=4, off=False, vary=.07):
    im, d = tex(name, bg=dark(c, .2)); n = 0
    for j, y in enumerate(range(0, S, h)):
        for x in range(-w if off and j % 2 else 0, S, w):
            x0 = x + (w // 2 if off and j % 2 else 0); k = H(x0 % S, y, len(name)); t = mix(c, lite(c, .5) if k > .5 else dark(c, .5), abs(k - .5) * 2 * vary)
            d.rectangle((x0, y, x0 + w - 2, y + h - 2), t); d.line((x0, y, x0 + w - 2, y), lite(t, .22))
def plaster(name, c, seams=False):
    im, d = tex(name, bg=c)
    for k in range(9): x, y, l = (int(H(k, i, 7) * S) for i in range(3)); d.line((x, y, x + 2 + l // 6, y), mix(c, dark(c), .22) if k % 2 else lite(c, .3))
    if seams: d.line((0, 31, 31, 31), dark(c, .28)); d.line((0, 0, 31, 0), lite(c, .3)); d.line((31, 0, 31, 31), dark(c, .2))
def boards(name, c, w=8, across=False):
    im, d = tex(name, bg=c)
    for x in range(0, S, w):
        t = mix(c, dark(c, .5), .25 * H(x, 3, len(name))); d.rectangle((x, 0, x + w - 1, 31), t); d.line((x, 0, x, 31), lite(t, .18)); d.line((x + w - 1, 0, x + w - 1, 31), dark(t, .5))
        for k in range(2): a = x + 2 + int(H(x, k) * (w - 4)); y = int(H(x, k, 5) * 20); d.line((a, y, a, y + 8), dark(t, .18))
    if across: TEX[name] = im.rotate(90)
def ribs(name, c, w=4, rust=False):
    im, d = tex(name, bg=c)
    for x in range(0, S, w): d.line((x, 0, x, 31), lite(c, .35)); d.line((x + w - 1, 0, x + w - 1, 31), dark(c, .35)); d.line((x + w - 2, 0, x + w - 2, 31), dark(c, .15))
    if rust:
        for x in range(S):
            n = int(3 + 9 * H(x // 3, 9) ** 2); d.line((x, 31 - n, x, 31), (164, 88, 52)); d.line((x, 31 - n // 2, x, 31), (120, 58, 42))
def kawara(name, c):
    im, d = tex(name, bg=dark(c, .55))
    for y in range(0, S, 8):
        for x in range(0, S, 8):
            d.rectangle((x, y, x + 6, y + 6), c); d.line((x + 1, y, x + 1, y + 5), lite(c, .5)); d.line((x + 2, y, x + 2, y + 5), lite(c, .2)); d.line((x + 6, y, x + 6, y + 6), dark(c, .35)); d.line((x, y + 6, x + 6, y + 6), dark(c, .3)); d.point((x, y + 6), dark(c, .55))
def cube(name, title, light=0, top=None, side=None, bottom=None, glass=False, shapes=False):
    side = side or name; BLOCKS[name] = dict(kind='glass' if glass else 'cube', title=title, light=light, tex=(top or side, bottom or top or side, side), shapes=shapes)

W = dict(tile_white='f2f0ea White Tile', tile_pink='e8b9ae Pink Tile', tile_cream='ecdcb4 Cream Tile', tile_brown='a5654c Brown Tile', tile_slate='6a7088 Slate Tile', tile_teal='7fb3b0 Teal Tile')
for i, (k, v) in enumerate(W.items()): c, t = v.split(' ', 1); tiles(k, rgb(c), 8 if i % 2 else 4, 4, i % 2 == 1); cube(k, t, shapes=True)
for k, c, t in (('plaster_white', 'f6f3ea', 'White Plaster'), ('plaster_cream', 'f3e3c0', 'Cream Plaster'), ('plaster_grey', 'b9bcc8', 'Grey Plaster')): plaster(k, rgb(c)); cube(k, t, shapes=True)
for k, c, t in (('concrete', 'c3c5cc', 'City Concrete'), ('concrete_dark', '5c6076', 'Dark Concrete')): plaster(k, rgb(c), True); cube(k, t, shapes=True)
boards('wood_charred', rgb('4a3b3c')); cube('wood_charred', 'Charred Cedar', shapes=True)
boards('wood_amber', rgb('c98a4b')); cube('wood_amber', 'Amber Boards', shapes=True)
boards('siding', rgb('8f97a8'), 8, True); cube('siding', 'Grey Siding', shapes=True)
for k, c, t in (('metal_grey', 'aab0bd', 'Grey Sheet Metal'), ('metal_blue', '3f7fb5', 'Blue Sheet Metal'), ('metal_red', 'c94f45', 'Red Sheet Metal')): ribs(k, rgb(c)); cube(k, t, shapes=True)
ribs('metal_rust', rgb('9aa0ac'), rust=True); cube('metal_rust', 'Rusting Sheet Metal')
for k, c, t in (('kawara_blue', '3d62ad', 'Blue Roof Tiles'), ('kawara_grey', '5d6478', 'Grey Roof Tiles'), ('kawara_brown', '94584a', 'Brown Roof Tiles')): kawara(k, rgb(c)); cube(k, t, shapes=True)
im, d = tex('garden_wall', bg=rgb('8d8a94'))
for y in range(0, S, 16):
    for x in range(-16, S, 32): X = x + (16 if y else 0); d.rectangle((X, y, X + 30, y + 14), rgb('d9d2c4')); d.line((X, y, X + 30, y), rgb('f2ecde')); d.line((X, y + 14, X + 30, y + 14), rgb('b5adab'))
cube('garden_wall', 'Garden Wall', shapes=True)
im, d = tex('girder', bg=rgb('e2703a')); d.rectangle((0, 0, 31, 4), rgb('f59a5c')); d.rectangle((0, 27, 31, 31), rgb('a84838')); [d.line((a, 5, a + 22, 26), rgb('b8512f'), 4) for a in (-16, 16)]; [d.line((a + 22, 5, a, 26), rgb('b8512f'), 4) for a in (-16, 16)]; [d.ellipse((x, y, x + 2, y + 2), rgb('ffd0a0')) for x in (3, 14, 25) for y in (1, 28)]
cube('girder', 'Girder'); TEX['girder_post'] = TEX['girder'].rotate(90); cube('girder_post', 'Girder Column', top='girder', side='girder_post') # (its plates run up it)
im, d = tex('hazard', bg=rgb('ffcc2e')); [d.polygon([(x, 0), (x + 8, 0), (x - 24, 32), (x - 32, 32)], rgb('35304a')) for x in range(0, 72, 16)]; cube('hazard', 'Hazard Stripes', shapes=True)

# ---- glass and openings
def pane(name, top, low, frame, kind, lit=False):
    im, d = tex(name)
    for y in range(S): d.line((0, y, 31, y), mix(top, low, y / 31))
    if not lit: d.polygon([(4, 31), (14, 0), (21, 0), (11, 31)], mix(top, SKY, .45)); d.line((15, 31, 25, 0), mix(top, SKY, .35))
    else: d.rectangle((0, 0, 31, 3), lite(top, .6)); [d.rectangle((x, 24 - int(8 * H(x, len(name)))), 0) if False else d.rectangle((x, 20 + int(6 * H(x, len(name))), x + 3, 31), dark(low, .3)) for x in range(2, 30, 6)]
    f, l = frame, lite(frame, .35)
    if kind == 'slide': d.rectangle((0, 0, 31, 31), None, f, 2); d.rectangle((15, 0, 17, 31), f); d.line((15, 2, 15, 29), l); d.line((2, 29, 29, 29), l); d.line((1, 0, 1, 31), l)
    if kind == 'wall': d.line((0, 0, 0, 31), l); d.line((31, 0, 31, 31), dark(f)); d.rectangle((0, 29, 31, 31), f); d.line((0, 28, 31, 28), l)
    if kind == 'shop': d.rectangle((0, 0, 31, 1), f); d.rectangle((0, 28, 31, 31), dark(f, .2)); d.line((0, 0, 0, 31), f)
pane('window', rgb('7db8dd'), rgb('b9e2ee'), rgb('5a5f73'), 'slide'); cube('window', 'Sliding Window', top='concrete')
pane('window_lit', rgb('ffd98a'), rgb('ffb765'), rgb('5a4a52'), 'slide', True); cube('window_lit', 'Lit Window', light=9, top='concrete')
pane('curtain', rgb('3f74b8'), rgb('7cc0e4'), rgb('2f3c5c'), 'wall'); cube('curtain', 'Curtain Wall', top='concrete_dark')
pane('curtain_lit', rgb('ffe3a6'), rgb('ffc37c'), rgb('3a3248'), 'wall', True); cube('curtain_lit', 'Lit Curtain Wall', light=10, top='concrete_dark')
pane('shopfront', rgb('fff3cf'), rgb('ffd596'), rgb('4a4258'), 'shop', True); cube('shopfront', 'Shop Window', light=13, top='concrete_dark')
im, d = tex('shutter', bg=rgb('b3b9ab')); [(d.line((0, y, 31, y), rgb('d5dacb')), d.line((0, y + 3, 31, y + 3), rgb('84897f'))) for y in range(0, S, 4)]; cube('shutter', 'Roller Shutter', top='metal_grey')
im, d = tex('shutter_green', bg=rgb('5f9a83')); [(d.line((0, y, 31, y), rgb('8cc4a8')), d.line((0, y + 3, 31, y + 3), rgb('3f6d64'))) for y in range(0, S, 4)]; cube('shutter_green', 'Green Shutter', top='metal_grey')
im, d = tex('shoji', bg=rgb('fff6df')); [(d.line((x, 0, x, 31), rgb('6d4638')),) for x in (0, 10, 21, 31)]; [d.line((0, y, 31, y), rgb('6d4638')) for y in (0, 10, 21, 31)]; cube('shoji', 'Shoji', light=8, top='wood_amber')
im, d = tex('lattice', bg=rgb('ffdca0')); [d.rectangle((x, 0, x + 1, 31), rgb('5b3a36')) for x in range(0, S, 4)]; d.rectangle((0, 0, 31, 2), rgb('5b3a36')); d.rectangle((0, 28, 31, 31), rgb('45292b')); cube('lattice', 'Lattice Front', light=7, top='wood_charred')

# ---- the ground
A = rgb('595d70')
def road(name, base=A):
    im, d = tex(name, bg=base)
    for k in range(34): x, y = int(H(k, 1) * S), int(H(k, 2) * S); d.point((x, y), lite(base, .13) if k % 2 else dark(base, .2))
    return d
PAINT = rgb('f4f1e6')
road('asphalt'); cube('asphalt', 'Asphalt'); road('asphalt_red', rgb('9c4d4b')); cube('asphalt_red', 'Red Asphalt'); road('lane_green', rgb('3f8f69')); cube('lane_green', 'Green Lane')
d = road('road_line'); d.rectangle((12, 0, 19, 31), PAINT); BLOCKS['road_line'] = dict(kind='turn', title='Road Line', light=0, tex=('road_line', 'asphalt', 'asphalt'))
d = road('road_edge'); d.rectangle((0, 0, 5, 31), PAINT); BLOCKS['road_edge'] = dict(kind='turn', title='Road Edge Line', light=0, tex=('road_edge', 'asphalt', 'asphalt'))
d = road('road_yellow'); d.rectangle((12, 0, 19, 31), rgb('ffb52e')); BLOCKS['road_yellow'] = dict(kind='turn', title='Yellow Road Line', light=0, tex=('road_yellow', 'asphalt', 'asphalt'))
d = road('crosswalk'); d.rectangle((0, 0, 31, 15), PAINT); BLOCKS['crosswalk'] = dict(kind='turn', title='Crosswalk', light=0, tex=('crosswalk', 'asphalt', 'asphalt'))
d = road('manhole'); d.ellipse((3, 3, 28, 28), rgb('7d8399'), dark(A, .5)); [d.arc((15 - r, 15 - r, 16 + r, 16 + r), 0, 360, rgb('5a5f75')) for r in (3, 6, 9)]; [d.line((15.5 + 4 * np.cos(a), 15.5 + 4 * np.sin(a), 15.5 + 11 * np.cos(a), 15.5 + 11 * np.sin(a)), rgb('a2a8bb')) for a in np.arange(0, 6.2, 1.047)]; cube('manhole', 'Manhole', top='manhole', side='asphalt')
tiles('paving', rgb('cfc9c0'), 16, 16, False, .1); cube('paving', 'Paving', shapes=True)
im, d = tex('paving_brick', bg=rgb('8a7c80'))
for y in range(0, S, 8):
    for x in range(0, S, 8): v = (x // 8 + y // 8) % 2; t = mix(rgb('c9a08c'), rgb('b58878'), H(x, y)); d.rectangle((x, y, x + 6, y + 2) if v else (x, y, x + 2, y + 6), t); d.rectangle((x, y + 4, x + 6, y + 6) if v else (x + 4, y, x + 6, y + 6), lite(t, .1))
cube('paving_brick', 'Brick Paving')
im, d = tex('tactile', bg=rgb('f4b62c')); [(d.ellipse((x, y, x + 4, y + 4), rgb('ffdc6a')), d.arc((x, y, x + 4, y + 4), 0, 100, rgb('b97a24'))) for x in range(1, S, 8) for y in range(1, S, 8)]; cube('tactile', 'Tactile Paving')

# ---- flat colours, for the models: a tile each, a shade darker to the foot
PAL = {}
im, d = tex('palette', 64, 64)
for i, (k, c) in enumerate(dict(white='f7f5ee', cream='f3e3c0', red='e2403b', deepred='a92a37', yellow='ffc93a', orange='f2803a', green='36a272', leaf='72935a', deepleaf='4a6b4a', blue='2f74c8', navy='2b355e', sky='8fd0ee', grey='b4b8c4', midgrey='858b9d', dark='4a4d62', ink='2a2840', brown='7a4c3c', wood='c08a55', clay='c96f4c', pink='f79ab8', chrome='dfe6ee', glow='fff2c0', lampred='ff4a3d', lampgreen='3df0a0', amber='ffae2b', purple='8a5cd0', pole='a7a6a6', cup='fffdf5').items()):
    x, y = i % 8 * 8, i // 8 * 8; PAL[k] = (x, y); c = rgb(c)
    for j in range(8): d.line((x, y + j, x + 7, y + j), mix(lite(c, .16), dark(c, .12), j / 7))
def el(x0, y0, z0, x1, y1, z1, t, **f): return dict(a=(x0, y0, z0), b=(x1, y1, z1), t=t, f=f)
def prop(name, title, els, light=0, box=None, mats='palette', wall=False, more=(), edge=False): BLOCKS[name] = dict(kind='prop', title=title, light=light, els=els, box=box or (0, 0, 0, 16, 16, 16), wall=wall, more=more, edge=edge)

FONT = '/c/Windows/Fonts/' if pathlib.Path('/c/Windows').exists() else 'C:/Windows/Fonts/'
def font(n): return ImageFont.truetype(FONT + 'YuGothB.ttc', n)
def words(d, text, box, c, down=False, edge=None):
    x0, y0, x1, y1 = box; n = len(text)
    if down:
        z = min(x1 - x0, (y1 - y0) / n)
        for i, ch in enumerate(text): d.text(((x0 + x1) / 2, y0 + (y1 - y0) * (i + .5) / n), '｜' if ch == 'ー' else ch, c, font(int(z * .98)), 'mm', stroke_width=1 if edge else 0, stroke_fill=edge)
    else:
        z = y1 - y0
        while z > 6 and font(int(z)).getlength(text) > x1 - x0: z -= 1
        d.text(((x0 + x1) / 2, (y0 + y1) / 2), text, c, font(int(z)), 'mm', stroke_width=1 if edge else 0, stroke_fill=edge)
UP = [('izakaya', '居酒屋', 'd8322f', 'fff6df'), ('karaoke', 'カラオケ', '5a37b8', 'ffe75a'), ('ramen', 'ラーメン', 'ffd23c', 'd0282c'), ('dental', 'はれ歯科', 'f7fbff', '2b78c9'), ('books', '本と漫画', '2fa36c', 'ffffff'), ('mahjong', '麻雀', '23304f', '7df0c0'), ('coffee', '珈琲', '6b3f34', 'ffe9c4'), ('sento', '湯', '2c69b5', 'ffffff')]
for k, t, bg, fg in UP:
    im, d = tex('sign_' + k, 64, 192, rgb(bg)); d.rectangle((0, 0, 63, 191), None, dark(rgb(bg), .45), 3); d.rectangle((4, 4, 59, 187), None, lite(rgb(bg), .4), 1); words(d, t, (7, 10, 57, 182), rgb(fg), True)
    prop('sign_' + k, t + ' Sign', [el(6.5, 0, 0, 9.5, 32, 11, 'c:dark', east='sign_' + k, west='sign_' + k), el(7, 4, 11, 9, 6, 16, 'c:midgrey'), el(7, 26, 11, 9, 28, 16, 'c:midgrey')], 14, (6, 0, 0, 10, 16, 16))
WIDE = [('cycle', 'もり自転車', '5b6b52', 'f4ecd8'), ('gyoza', '名物 ギョーザ', 'ffd338', 'cf2a2c'), ('konbini', 'ヒナタマート', 'ffffff', '1f9a6d'), ('clinic', 'みなと医院', 'eef6ff', '26406f'), ('game', 'ゲームセンター', '3a1f7a', 'ff7ad0'), ('sushi', '寿司 しお', '1f2c4c', 'ffffff'), ('bento', 'お弁当 まる', 'f0652f', 'fffbe6'), ('works', '小野田製作所', 'dfe4ea', '2d4e86'), ('soko', '第三倉庫', '3f7fb5', 'ffffff')]
for k, t, bg, fg in WIDE:
    im, d = tex('board_' + k, 192, 64, rgb(bg)); d.rectangle((0, 0, 191, 63), None, dark(rgb(bg), .4), 3)
    if k == 'konbini': d.rectangle((0, 0, 191, 9), rgb('f08a2c')); d.rectangle((0, 54, 191, 63), rgb('1f9a6d')); d.ellipse((10, 16, 40, 46), rgb('ffb52e')); words(d, t, (44, 14, 186, 50), rgb(fg))
    else: words(d, t, (9, 9, 183, 55), rgb(fg))
    prop('board_' + k, t + ' Board', [el(-16, 1, 12, 32, 15, 16, 'c:dark', north='board_' + k)], 13, (0, 1, 12, 16, 15, 16))

# ---- what stands about
im, d = tex('vend', 64, 128, rgb('e2403b')); d.rectangle((0, 0, 63, 127), None, rgb('8c2030'), 2); d.rectangle((5, 6, 58, 70), rgb('eaf6fb')); d.rectangle((5, 6, 58, 11), rgb('fffbe0'))
for r in range(3):
    y = 14 + r * 19; d.line((6, y + 15, 57, y + 15), rgb('97a3b8'))
    for i in range(6): c = ['36a272', 'ffc93a', '2f74c8', 'f2803a', '6b3f34', 'f79ab8', 'ffffff'][(i * 3 + r * 2) % 7]; d.rectangle((8 + i * 8, y, 13 + i * 8, y + 13), rgb(c)); d.line((9 + i * 8, y, 9 + i * 8, y + 13), lite(rgb(c), .5)); d.rectangle((9 + i * 8, y + 17, 12 + i * 8, y + 17), rgb('e2403b'))
d.rectangle((44, 76, 57, 96), rgb('2a2840')); d.rectangle((47, 79, 54, 83), rgb('3df0a0')); d.rectangle((6, 104, 42, 118), rgb('4a1a2a')); words(d, 'つめた〜い', (5, 76, 41, 90), rgb('ffffff'))
TEX['vend_blue'] = Image.fromarray(np.asarray(im).copy()); a = np.asarray(TEX['vend_blue']).copy(); m = (a[..., 0] == 226) & (a[..., 1] == 64); a[m, :3] = rgb('3b7fd0'); TEX['vend_blue'] = Image.fromarray(a)
for k, c, t in (('vend', 'deepred', 'Red Vending Machine'), ('vend_blue', 'blue', 'Blue Vending Machine')): prop(k, t, [el(1, 0, 4, 15, 30, 16, 'c:' + c, north=k)], 12, (1, 0, 4, 15, 16, 16))
im, d = tex('acfan', bg=rgb('eceae2')); d.ellipse((2, 2, 29, 29), rgb('6f768c')); [d.arc((15 - r, 15 - r, 16 + r, 16 + r), 0, 360, rgb('b9bfcc')) for r in (4, 8, 12)]; d.ellipse((13, 13, 18, 18), rgb('eceae2')); d.rectangle((0, 0, 31, 31), None, rgb('a9a9ae'))
prop('aircon', 'Air Conditioner', [el(1, 1, 6, 15, 12, 15, 'c:white', north='acfan'), el(2, 0, 7, 4, 1, 15, 'c:dark'), el(12, 0, 7, 14, 1, 15, 'c:dark')], box=(1, 0, 6, 15, 12, 15))
im, d = tex('crate', bg=(0, 0, 0, 0)); d.rectangle((0, 0, 31, 31), rgb('d8362f')); d.rectangle((0, 0, 31, 5), rgb('f0584a')); [d.rectangle((x, 9, x + 4, 26), rgb('7d1c28')) for x in (3, 11, 19, 27)]; d.rectangle((0, 28, 31, 31), rgb('a8252c'))
a = np.asarray(im).copy(); TEX['crate_y'] = Image.fromarray(np.dstack([np.clip(a[..., 0] * 1.12, 0, 255), np.clip(a[..., 1] * 1.2 + a[..., 0] * .55, 0, 255), a[..., 2] * .7, a[..., 3]]).astype('uint8'))
for k, t in (('crate', 'Red Bottle Crate'), ('crate_y', 'Yellow Bottle Crate')):
    prop(k, t, [el(1, 0, 2, 15, 9, 14, k, up='c:dark')], box=(1, 0, 2, 15, 9, 14)); prop(k + '_stack', t + 's, Stacked', [el(1, 0, 2, 15, 8, 14, k), el(1.4, 8, 1.6, 15.4, 16, 13.6, k, up='c:dark')], box=(1, 0, 2, 15, 16, 14))
def plant(seed, n=9, h=9):
    o = [el(4, 0, 4, 12, 6, 12, 'c:clay', up='c:brown'), el(3.5, 5, 3.5, 12.5, 7, 12.5, 'c:clay', up='c:brown')]
    for k in range(n): x, z, y, s = 2 + 9 * H(seed, k, 1), 2 + 9 * H(seed, k, 2), 7 + h * H(seed, k, 3) * .7, 3 + 2 * H(seed, k, 4); o.append(el(x, y, z, x + s, y + s, z + s, 'c:leaf' if k % 3 else 'c:deepleaf'))
    return o + [el(5 + 5 * H(seed, 40 + k), 13 + 3 * H(seed, 50 + k), 3 + 7 * H(seed, 60 + k), 6.3 + 5 * H(seed, 40 + k), 14.3 + 3 * H(seed, 50 + k), 4.3 + 7 * H(seed, 60 + k), 'c:pink' if seed % 2 else 'c:yellow') for k in range(3)]
for s in (1, 2): prop(f'plant_{s}', 'Potted Plant', plant(s), box=(3, 0, 3, 13, 14, 13))
prop('hedge', 'Hedge', [el(0, 0, 3, 16, 14, 13, 'c:deepleaf')] + [el(x, 9 + 3 * H(x, 1), 2 + 6 * H(x, 2), x + 5, 13 + 3 * H(x, 1), 7 + 7 * H(x, 2), 'c:leaf') for x in (0, 4, 8, 11)] + [el(x, 3 + 4 * H(x, 5), 2, x + 4, 7 + 4 * H(x, 5), 4, 'c:leaf') for x in (1, 6, 11)], box=(0, 0, 3, 16, 15, 13))
prop('pole', 'Utility Pole', [el(5, 0, 5, 11, 16, 11, 'c:pole')], box=(5, 0, 5, 11, 16, 11))
prop('pole_arms', 'Utility Pole Arms', [el(5, 0, 5, 11, 16, 11, 'c:pole'), el(-14, 11, 7, 30, 13, 9, 'c:midgrey'), el(-8, 3, 7, 24, 5, 9, 'c:midgrey')] + [el(x, 13, 6.5, x + 3, 17, 9.5, 'c:white') for x in (-13, -5, 18, 26)] + [el(x, 5, 6.8, x + 2.4, 8, 9.2, 'c:brown') for x in (-7, 21)], box=(5, 0, 5, 11, 16, 11))
prop('pole_box', 'Pole Transformer', [el(5, 0, 5, 11, 16, 11, 'c:pole'), el(-7, 2, 3, 4, 15, 13, 'c:grey'), el(-6, 15, 6, -4, 18, 8, 'c:brown'), el(0, 15, 6, 2, 18, 8, 'c:brown'), el(11, 6, 7, 13, 16, 9, 'c:ink')], box=(5, 0, 5, 11, 16, 11))
im, d = tex('polead', 32, 64, rgb('fffbe8')); d.rectangle((0, 0, 31, 12), rgb('2f74c8')); words(d, 'よしだ質店', (4, 14, 28, 62), rgb('2b355e'), True)
prop('pole_ad', 'Utility Pole Notice', [el(5, 0, 5, 11, 16, 11, 'c:pole'), el(4.4, 1, 4.4, 11.6, 15, 11.6, 'polead', up='c:pole', down='c:pole')], box=(5, 0, 5, 11, 16, 11))
prop('street_lamp', 'Street Lamp Arm', [el(5, 0, 5, 11, 16, 11, 'c:pole'), el(7, 11, -6, 9, 13, 6, 'c:midgrey'), el(5.5, 9.5, -15, 10.5, 13, -5, 'c:grey', down='c:glow')], 15, (5, 0, 5, 11, 16, 11))
prop('mirror', 'Street Mirror', [el(7, 0, 9, 9, 16, 11, 'c:orange'), el(1, 6, 7, 15, 20, 9, 'c:orange', north='mirrorface')], box=(6, 0, 7, 10, 16, 11))
im, d = tex('mirrorface', bg=rgb('f2803a')); d.ellipse((2, 2, 29, 29), rgb('8fd0ee')); d.chord((2, 2, 29, 29), 10, 170, rgb('6f7a90')); d.polygon([(12, 28), (15, 15), (17, 15), (22, 28)], rgb('4a4d62')); d.arc((5, 5, 26, 26), 190, 260, rgb('ffffff'), 2)
prop('rail', 'Guard Rail', [el(0, 5, 6, 16, 12, 9, 'c:white', north='railface', south='railface'), el(6.5, 0, 9, 9.5, 11, 12, 'c:grey')], box=(0, 0, 6, 16, 14, 11))
im, d = tex('railface', 32, 16, rgb('f7f5ee')); d.rectangle((0, 4, 31, 6), rgb('c4c8d2')); d.rectangle((0, 10, 31, 12), rgb('c4c8d2')); d.rectangle((0, 0, 31, 1), rgb('ffffff'))
im, d = tex('lamp_paper', 32, 32); [d.line((0, y, 31, y), mix(rgb('fff8e2'), rgb('ffd591'), abs(y - 15.5) / 15.5)) for y in range(32)]; [d.line((0, y, 31, y), rgb('f0c888')) for y in range(3, 32, 5)]
prop('lantern', 'Red Lantern', [el(4, 2, 4, 12, 13, 12, 'akachochin', up='c:ink', down='c:ink'), el(5, 1, 5, 11, 2, 11, 'c:ink'), el(5, 13, 5, 11, 14, 11, 'c:ink'), el(7.5, 14, 7.5, 8.5, 16, 8.5, 'c:ink')], 15, (4, 1, 4, 12, 16, 12))
im, d = tex('akachochin', 32, 44, rgb('ff5340')); [d.line((0, y, 31, y), rgb('c22f35')) for y in range(3, 44, 5)]; words(d, '祭', (4, 8, 28, 36), rgb('fff3d0'))
im, d = tex('norenface', 96, 40, (0, 0, 0, 0))
for i, ch in enumerate('めし処'): d.rectangle((i * 32 + 1, 0, i * 32 + 30, 39), rgb('27468f')); d.line((i * 32 + 2, 0, i * 32 + 2, 39), rgb('4a70c0')); words(d, ch, (i * 32 + 3, 5, i * 32 + 29, 36), rgb('fffaf0'))
prop('noren', 'Noren', [el(-8, 15, 13, 24, 16, 14, 'c:wood'), el(-7, 4, 13.4, 23, 15, 13.6, None, north='norenface', south='norenface')], box=(0, 4, 13, 16, 16, 14))
im, d = tex('awn', bg=rgb('fffaf0')); [d.rectangle((x, 0, x + 7, 31), rgb('e2403b')) for x in range(0, S, 16)]
prop('awning', 'Striped Awning', [el(0, 10 - i * 2, 12 - i * 4, 16, 12 - i * 2, 16 - i * 4, 'awn') for i in range(4)], box=(0, 3, 0, 16, 12, 16))
im, d = tex('menu', 48, 80, rgb('35304a')); d.rectangle((0, 0, 47, 79), None, rgb('c08a55'), 4); words(d, '本日', (8, 8, 40, 26), rgb('ffd75a')); [d.line((9, y, 38 - (y * 7) % 13, y), rgb('f4f1e6'), 2) for y in range(33, 72, 8)]
prop('menu_board', 'Menu Board', [el(3, 0, 6, 13, 15, 7.5, 'c:wood', north='menu'), el(3, 0, 10, 13, 13, 11, 'c:wood')], box=(3, 0, 5, 13, 15, 11))
prop('signal', 'Traffic Light', [el(-14, 3, 6, 16, 12, 10, 'c:chrome'), el(-15, 12, 2, 16, 13, 10, 'c:chrome')] + [el(x, 4.5, 5.4, x + 6, 10.5, 6, 'c:' + c) for x, c in ((-12, 'lampgreen'), (-2, 'dark'), (8, 'dark'))], 8, (0, 3, 6, 16, 12, 10))
prop('meters', 'Gas Meters', [el(x, 4, 10, x + 5, 11, 15, 'c:cream') for x in (1, 9)] + [el(x + 1, 7, 9.6, x + 4, 10, 10, 'c:ink') for x in (1, 9)] + [el(x + 2, a, 12, x + 3, b, 13, 'c:midgrey') for x in (1, 9) for a, b in ((0, 4), (11, 16))], box=(1, 0, 10, 14, 16, 15))
front = [el(0, 0, 13, 16, 13, 15, 'c:cream', north='balface', south='balface'), el(0, 13, 12.5, 16, 15, 15.5, 'c:midgrey')]; aside = [el(13, 0, 0, 15, 13, 16, 'c:cream', east='balface', west='balface'), el(12.5, 13, 0, 15.5, 15, 16, 'c:midgrey')]
prop('balcony', 'Balcony Front', front, box=(0, 0, 13, 16, 16, 16), edge=True); prop('balcony_corner', 'Balcony Front, Corner', front + aside, box=(0, 0, 13, 16, 16, 16), more=((13, 0, 0, 16, 16, 16),), edge=True)
im, d = tex('balface', bg=rgb('e9dfcd')); [d.line((x, 0, x, 31), rgb('c5b9b2')) for x in range(7, S, 8)]; d.rectangle((0, 0, 31, 2), rgb('fff8e8')); d.rectangle((0, 29, 31, 31), rgb('b5a8a8'))
bars = [el(x, 0, 13.5, x + 1, 14, 14.5, 'c:dark') for x in range(0, 16, 3)] + [el(0, 14, 13, 16, 15.5, 15, 'c:dark'), el(0, 0, 13.2, 16, 1, 14.8, 'c:dark')]; bars_e = [el(e['a'][2], e['a'][1], e['a'][0], e['b'][2], e['b'][1], e['b'][0], e['t']) for e in bars]
prop('balcony_rail', 'Balcony Rail', bars, box=(0, 0, 13, 16, 16, 15), edge=True); prop('balcony_rail_corner', 'Balcony Rail, Corner', bars + bars_e, box=(0, 0, 13, 16, 16, 15), more=((13, 0, 0, 15, 16, 16),), edge=True)
prop('laundry', 'Bedding Out to Air', [el(1, -13, 15.6, 15, .6, 17, 'futon'), el(1, -9, 11, 15, .6, 12.4, 'futon'), el(1, -.8, 11, 15, .6, 17, 'futon')] + [e for x in (3, 11) for e in (el(x, -3.4, 17, x + 2, 1.2, 17.6, 'c:blue'), el(x, -3.4, 10.4, x + 2, 1.2, 11, 'c:blue'), el(x, .6, 10.4, x + 2, 1.2, 17.6, 'c:blue'))], box=(1, 0, 10, 15, 1, 16), edge=True) # (set in the block over a balcony's front or rail, facing as it does: it hangs down both sides of it, pegged)
im, d = tex('futon', bg=rgb('fff6ee')); [d.rectangle((x, y, x + 3, y + 3), rgb('f7a8bf') if (x + y) % 16 else rgb('8fc7ee')) for x in range(2, S, 8) for y in range(2, S, 8)]
prop('pipe', 'Pipe Run', [el(0, 9, 8, 16, 13, 12, 'c:orange'), el(0, 2, 7, 16, 7, 12, 'c:chrome'), el(6, 1, 6.4, 9, 8, 12.6, 'c:midgrey'), el(12, 8.4, 7.4, 14, 13.6, 12.6, 'c:clay'), el(6, 0, 12, 9, 16, 16, 'c:dark')], box=(0, 1, 6, 16, 14, 16))
prop('drum', 'Oil Drum', [el(3, 0, 3, 13, 15, 13, 'c:blue', up='c:navy'), el(2, 4, 4, 14, 5, 12, 'c:navy'), el(4, 4, 2, 12, 5, 14, 'c:navy'), el(2, 10, 4, 14, 11, 12, 'c:navy'), el(4, 10, 2, 12, 11, 14, 'c:navy'), el(2, 0, 4, 14, 14.6, 12, 'c:blue'), el(4, 0, 2, 12, 14.6, 14, 'c:blue')], box=(2, 0, 2, 14, 15, 14))
prop('cone', 'Traffic Cone', [el(2, 0, 2, 14, 1.5, 14, 'c:deepred'), el(4, 1.5, 4, 12, 5, 12, 'c:red'), el(5, 5, 5, 11, 9, 11, 'c:white'), el(6, 9, 6, 10, 13, 10, 'c:red'), el(7, 13, 7, 9, 16, 9, 'c:red')], box=(3, 0, 3, 13, 15, 13))
prop('postbox', 'Post Box', [el(3, 0, 4, 13, 3, 13, 'c:midgrey'), el(2, 3, 3, 14, 19, 14, 'c:red'), el(1.5, 19, 2.5, 14.5, 21, 14.5, 'c:deepred'), el(4, 14, 2.6, 12, 16, 3, 'c:ink'), el(5, 6, 2.7, 11, 11, 3, 'c:white')], box=(2, 0, 3, 14, 16, 14))
im, d = tex('bulbs', bg=rgb('c8232d')); d.rectangle((0, 0, 31, 3), rgb('ff6a55')); d.rectangle((0, 28, 31, 31), rgb('7d1526')); [(d.ellipse((x, y, x + 7, y + 7), rgb('ff7a50')), d.ellipse((x + 2, y + 2, x + 5, y + 5), rgb('fff6c8'))) for x in (4, 20) for y in (4, 20)]; cube('bulbs', 'Bulb Arch', light=14)

# ---- openings with depth: the glass sits back in the wall, the frame stands in it, the sill sticks out
def look(name, top, low, w=32, h=32, curtain=None, lit=False):
    """What's seen in a window: sky in it by day, or the room behind it lit."""
    im, d = tex(name, w, h)
    for y in range(h): d.line((0, y, w, y), mix(top, low, y / (h - 1)))
    if lit: d.rectangle((0, h * 2 // 3, w, h), mix(low, rgb('a8643c'), .35)); d.rectangle((w // 6, h // 2, w // 3, h), mix(low, rgb('6d3f3c'), .5)); d.rectangle((w * 3 // 5, h // 4, w * 4 // 5, h // 2), mix(top, rgb('ffffff'), .5))
    else: d.polygon([(w // 8, h), (w // 2, 0), (w * 3 // 4, 0), (w * 3 // 8, h)], mix(top, SKY, .38)); d.line((w * 5 // 8, h, w - 1, h // 5), mix(top, SKY, .3))
    if curtain:
        c = rgb(curtain)
        for x in range(0, w // 3): d.line((x, 0, x, h), mix(c, dark(c), (x % 4) / 5))
look('sky_glass', rgb('5f9fd0'), rgb('bfe6f2')); look('sky_glass_c', rgb('5f9fd0'), rgb('bfe6f2'), curtain='fff3df'); look('room_glass', rgb('fff0bd'), rgb('ffc87e'), lit=True); look('dusk_glass', rgb('2c4a78'), rgb('6fa3c9'))
def window(name, title, glass, frame, light=0, bars=False, upper=False, sill='c:white'):
    """A whole block of opening: panels side by side run on into one long window. The sill's on the lowest row only."""
    e = [el(0, 0, 6, 16, 16, 16, 'c:dark', north=glass), el(0, 0, 4, 1, 16, 6, frame), el(15, 0, 4, 16, 16, 6, frame), el(1, 15, 4, 15, 16, 6, frame), el(1, 0, 4, 15, 1, 6, frame)]
    if not upper: e += [el(0, 0, -1.5, 16, 1.4, 5, sill)]
    if bars: e += [el(x, 1, .4, x + .8, 16, 1.2, frame) for x in (1, 4.3, 7.6, 10.9, 14.2)] + [el(0, y, .2, 16, y + .9, 1.4, frame) for y in (4, 12)]
    prop(name, title, e, light)
for fr, ft, sl in (('chrome', 'Aluminium', 'c:white'), ('dark', 'Dark', 'c:dark'), ('brown', 'Timber', 'c:brown')):
    for g, gt, l in (('sky', '', 0), ('sky_c', ', Curtained', 0), ('room', ', Lit', 8)):
        for u in (False, True): window(f'win_{fr}_{g}' + ('_up' if u else ''), ft + ' Window' + gt + (', Upper' if u else ''), {'sky': 'sky_glass', 'sky_c': 'sky_glass_c', 'room': 'room_glass'}[g], 'c:' + fr, l, upper=u, sill=sl)
for u in (False, True): window('win_bars' + ('_up' if u else ''), 'Barred Window' + (', Upper' if u else ''), 'dusk_glass', 'c:chrome', bars=True, upper=u)
im, d = tex('clear', bg=(190, 228, 240, 46)); d.line((3, 31, 14, 0), (255, 255, 255, 110)); d.line((5, 31, 16, 0), (255, 255, 255, 70))
BLOCKS['clear'] = dict(kind='clear', title='Clear Glass', light=0, tex=('clear', 'clear', 'clear'), shapes=False)
def sheet(z=7.5, frame='c:dark', mull=True, head=False):
    e = [el(0, 0, z, 16, 16, z + 1, None, north='clear', south='clear')]
    if mull: e += [el(0, 0, z - .7, .8, 16, z + 1.7, frame), el(15.2, 0, z - .7, 16, 16, z + 1.7, frame)]
    if head: e.append(el(0, 14.5, z - .7, 16, 16, z + 1.7, frame))
    return e
prop('shop_glass', 'Shop Glass', sheet(), box=(0, 0, 7, 16, 16, 9)); prop('shop_glass_top', 'Shop Glass, Head', sheet(head=True), box=(0, 0, 7, 16, 16, 9))
prop('shop_glass_foot', 'Shop Glass, Foot', sheet() + [el(0, 0, 6, 16, 3, 10, 'c:midgrey')], box=(0, 0, 7, 16, 16, 9))
im, d = tex('autodoor', 32, 64, (190, 228, 240, 60)); d.rectangle((0, 0, 31, 63), None, rgb('c9d2dc'), 2); d.rectangle((0, 30, 31, 33), rgb('f0862c')); d.rectangle((0, 34, 31, 35), rgb('1f9a6d')); d.ellipse((11, 12, 21, 22), rgb('fff6e0'))
for fr, ft in (('chrome', 'Aluminium'), ('dark', 'Dark'), ('brown', 'Timber')): # (a window with nothing painted on it: a room behind, and a view from the room)
    for u in (False, True): prop(f'win_{fr}_view' + ('_up' if u else ''), ft + ' Window, Clear' + (', Upper' if u else ''), [el(0, 0, 5, 1, 16, 12, 'c:' + fr), el(15, 0, 5, 16, 16, 12, 'c:' + fr), el(1, 15, 5, 15, 16, 12, 'c:' + fr), el(1, 0, 5, 15, 1, 12, 'c:' + fr), el(1, 1, 8, 15, 15, 8.8, None, north='clear', south='clear')] + ([] if u else [el(0, 0, -1.5, 16, 1.4, 5, 'c:' + fr), el(0, 0, 12, 16, 1.4, 16, 'c:' + fr)]), box=(0, 0, 5, 16, 16, 12))
    # (and one left open: the sash slid most of the way back, a curtain in the draught. Nothing in the way of anyone who climbs up to it)
    for u in (False, True):
        y0, y1 = (0, 15) if u else (1, 16); n = f'win_{fr}_open' + ('_up' if u else '')
        prop(n, ft + ' Window, Open' + (', Upper' if u else ''), [el(0, 0, 5, 1, 16, 12, 'c:' + fr), el(15, 0, 5, 16, 16, 12, 'c:' + fr), el(11.6, y0, 9.6, 12.8, y1, 10.8, 'c:' + fr), el(12.8, y0, 10, 15, y1, 10.4, None, north='clear', south='clear'), el(1, y0, 12.6, 2.6, y1, 14.6, 'c:cream'), el(2.6, y0, 13.2, 4, y1, 15.4, 'c:cream')]
            + ([el(1, 15, 5, 15, 16, 12, 'c:' + fr)] if u else [el(1, 0, 5, 15, 1, 12, 'c:' + fr), el(0, 0, -1.5, 16, 1.4, 5, 'c:' + fr), el(0, 0, 12, 16, 1.4, 16, 'c:' + fr)]), box=(0, 0, 5, 16, 16, 12)); BLOCKS[n]['kind'] = 'walk'
def door(name, title, how, frame, leaf, light=0, box=(0, 0, 0, 16, 16, 16), high=2):
    """how: slide, auto (slides by itself), swing or garage. `leaf`: what moves; a garage's is one slat, drawn over and over."""
    BLOCKS[name] = dict(kind=how, title=title, light=light, frame=frame, leaf=leaf, els=frame + ([dict(e, a=(e['a'][0], e['a'][1] + 4 * i, e['a'][2]), b=(e['b'][0], e['b'][1] + 4 * i, e['b'][2])) for i in range(12) for e in leaf] if how == 'garage' else leaf), box=box, wall=False)
door('autodoor', 'Sliding Glass Door', 'auto', [el(0, 31, 8.4, 16, 32, 10.4, 'c:chrome')], [el(0, 0, 9, 16, 31, 9.8, None, north='autodoor', south='autodoor')], box=(0, 0, 8, 16, 16, 10))
im, d = tex('slideglass', 32, 64, (190, 228, 240, 46)); d.rectangle((0, 0, 31, 63), None, rgb('3a3f4a'), 3); d.line((8, 60, 22, 4), (255, 255, 255, 90)); d.line((11, 60, 25, 4), (255, 255, 255, 60)); d.rectangle((26, 28, 28, 38), rgb('c9ced6'))
door('slide_glass', 'Balcony Door', 'slide', [el(0, 31, 7, 16, 32, 10, 'c:dark')], [el(0, 0, 7.6, 16, 31, 8.4, None, north='slideglass', south='slideglass')], box=(0, 0, 7, 16, 16, 9))
im, d = tex('steeldoor', 32, 64, rgb('8b93a6')); d.rectangle((1, 1, 30, 63), rgb('9fa8ba')); d.rectangle((5, 6, 26, 28), None, rgb('7c8498')); d.rectangle((5, 34, 26, 58), None, rgb('7c8498')); d.rectangle((24, 31, 27, 36), rgb('e8edf2')); d.rectangle((13, 12, 18, 18), rgb('5d667c')); d.line((1, 1, 1, 63), rgb('c3cad6'))
im, d = tex('homedoor', 32, 64, rgb('7a4c3c')); [d.rectangle((x, 2, x + 4, 62), rgb('8f5c46')) for x in (3, 10, 17, 24)]; d.rectangle((12, 6, 19, 40), rgb('ffe0a0')); d.rectangle((25, 28, 27, 42), rgb('e8d9b0'))
for k, t in (('steeldoor', 'Steel Door'), ('homedoor', 'Front Door')): door(k, t, 'swing', [el(-1, 0, 11, 0, 32, 16, 'c:chrome'), el(16, 0, 11, 17, 32, 16, 'c:chrome'), el(0, 31, 11, 16, 32, 16, 'c:chrome')], [el(0, 0, 12, 16, 31, 14, 'c:dark', north=k, south=k), el(13, 14, 11, 14, 19, 12, 'c:chrome'), el(13, 14, 14, 14, 19, 15, 'c:chrome')], box=(0, 0, 11, 16, 16, 16))
im, d = tex('slat', 32, 8, rgb('d3d8dc')); d.line((0, 0, 31, 0), rgb('f6f8f8')); d.line((0, 1, 31, 1), rgb('e8ecee')); d.line((0, 6, 31, 6), rgb('a4abb5')); d.line((0, 7, 31, 7), rgb('6f7685'))
im, d = tex('slat_wood', 32, 8, rgb('9a6447')); d.line((0, 0, 31, 0), rgb('c48b63')); d.line((0, 7, 31, 7), rgb('4f302b')); [d.line((x, 3, x + 5, 3), rgb('855339')) for x in (2, 13, 23)]
for k, t in (('slat', 'Garage Door'), ('slat_wood', 'Timber Garage Door')): door('garage' + k[4:], t, 'garage', [], [el(0, 0, 10, 16, 4, 11.2, 'c:midgrey', north=k, south=k)], box=(0, 0, 10, 16, 16, 12))
im, d = tex('slide_wood', 32, 64, rgb('ffdf9e')); [d.rectangle((x, 0, x + 1, 63), rgb('5b3a36')) for x in range(0, 32, 5)]; [d.rectangle((0, y, 31, y + 2), rgb('5b3a36')) for y in (0, 20, 40, 60)]; d.rectangle((0, 44, 31, 63), rgb('6b4540')); d.rectangle((2, 30, 4, 37), rgb('2a2030'))
door('slide_wood', 'Lattice Door', 'slide', [], [el(0, 0, 10, 16, 32, 11.4, 'c:brown', north='slide_wood', south='slide_wood')], 6, (0, 0, 10, 16, 16, 12))
# lines overhead: three wires, hung lower toward the middle of a span
for k, a, b in (('wire', 9, 9), ('wire_low', 6, 6)):
    BLOCKS[k] = dict(kind='walk', title='Overhead Wires' + (', Slack' if b < 9 else ''), light=0, wall=False, box=(0, 5, 4, 16, 12, 12), els=[el(0, a + dy, z, 16, a + dy + .7, z + .7, 'c:ink') for dy, z in ((0, 4), (2.5, 8), (-1.5, 11.5))])
BLOCKS['wire_fall'] = dict(kind='walk', title='Overhead Wires, Falling', light=0, wall=False, box=(0, 5, 4, 16, 12, 12), els=[el(x, 9 - i * .75 + dy, z, x + 4.2, 9.7 - i * .75 + dy, z + .7, 'c:ink') for i, x in enumerate((0, 4, 8, 11.8)) for dy, z in ((0, 4), (2.5, 8), (-1.5, 11.5))])
# on the roof, and on the walls
prop('tank', 'Water Tank', [el(0, 4, 0, 16, 15, 16, 'metal_grey', up='c:white'), el(-1, 15, -1, 17, 16, 17, 'c:chrome')] + [el(x, 0, z, x + 2, 4, z + 2, 'c:midgrey') for x in (1, 13) for z in (1, 13)])
prop('duct', 'Duct', [el(3, 0, 8, 13, 16, 16, 'metal_grey'), el(2, 0, 7.5, 14, 1.5, 16, 'c:grey')], box=(2, 0, 7, 14, 16, 16)); prop('vent', 'Vent Hood', [el(3, 0, 8, 13, 9, 16, 'metal_grey'), el(1, 7, 2, 15, 14, 16, 'c:grey', north='c:ink'), el(1, 14, 1, 15, 15, 16, 'c:chrome')], box=(1, 0, 2, 15, 15, 16))
prop('drain', 'Drainpipe', [el(6, 0, 13, 9, 16, 16, 'c:cream'), el(5.4, 11, 12.4, 9.6, 12.5, 16, 'c:midgrey')], box=(5, 0, 12, 10, 16, 16)); prop('aerial', 'Aerial', [el(7.6, 0, 7.6, 8.4, 30, 8.4, 'c:chrome')] + [el(8 - w, y, 7.7, 8 + w, y + .6, 8.3, 'c:chrome') for y, w in ((28, 5), (25, 6), (22, 7), (19, 7.5))], box=(7, 0, 7, 9, 16, 9))
prop('parapet', 'Parapet Rail', [el(0, 0, 13, 16, 2, 16, 'c:grey'), el(0, 14, 14, 16, 15.4, 15.4, 'c:chrome'), el(0, 8, 14.2, 16, 9, 15.2, 'c:chrome')] + [el(x, 2, 14.2, x + 1, 14, 15.2, 'c:chrome') for x in (0, 8, 15)], box=(0, 0, 13, 16, 16, 16))
prop('coping', 'Coping', [el(0, 0, -1, 16, 2.5, 17, 'c:white')], box=(0, 0, 0, 16, 3, 16)); prop('coping_dark', 'Dark Coping', [el(0, 0, -1, 16, 2.5, 17, 'c:dark')], box=(0, 0, 0, 16, 3, 16))
prop('kerb', 'Kerb', [el(0, 0, 0, 16, 16, 5, 'c:grey', up='c:white'), el(0, 0, 5, 16, 16, 16, 'paving')]); prop('drain_grate', 'Gutter', [el(0, 0, 0, 16, 16, 16, 'asphalt', up='grate')])
im, d = tex('grate', bg=rgb('8d92a2')); [d.rectangle((x, 3, x + 2, 28), rgb('34384a')) for x in range(2, 30, 5)]
prop('stool', 'Counter Stool', [el(4, 10, 4, 12, 12.5, 12, 'c:red'), el(7, 1, 7, 9, 10, 9, 'c:chrome'), el(4.5, 0, 4.5, 11.5, 1, 11.5, 'c:midgrey')], box=(4, 0, 4, 12, 13, 12)); prop('table', 'Wooden Table', [el(0, 11, 1, 16, 12.5, 15, 'wood_amber')] + [el(x, 0, z, x + 1.6, 11, z + 1.6, 'c:wood') for x in (1, 13.4) for z in (2, 12.4)], box=(0, 0, 1, 16, 13, 15))
prop('counter', 'Counter', [el(0, 0, 3, 16, 15, 16, 'wood_amber'), el(0, 15, 0, 16, 16.5, 16, 'c:wood')], box=(0, 0, 0, 16, 16, 16))
im, d = tex('goods', 32, 32, rgb('dfe6ee'))
for r in range(3):
    d.rectangle((0, r * 11 + 9, 31, r * 11 + 10), rgb('9aa3b5')); x = 0
    while x < 31: w = 3 + int(3 * H(x, r)); c = rgb(['e2403b', 'ffc93a', '36a272', '2f74c8', 'f2803a', 'f79ab8', 'fffaf0', '8a5cd0'][int(H(x, r, 4) * 8)]); y = r * 11 + 2 + int(3 * H(x, r, 8)); d.rectangle((x, y, x + w - 1, r * 11 + 8), c); d.line((x, y, x, r * 11 + 8), lite(c, .45)); d.line((x + 1, r * 11 + 6, x + w - 1, r * 11 + 6), lite(c, .7)); x += w + 1
prop('shelf', 'Stocked Shelf', [el(0, 0, 4, 16, 16, 12, 'c:chrome', north='goods', south='goods')], 6, (0, 0, 4, 16, 16, 12)); prop('fridge', 'Drinks Fridge', [el(0, 0, 4, 16, 32, 16, 'c:white', north='vendface'), el(0, 0, 3, .8, 32, 4, 'c:chrome'), el(15.2, 0, 3, 16, 32, 4, 'c:chrome')], 11, (0, 0, 3, 16, 16, 16))
im, d = tex('vendface', 32, 64, rgb('f2fbff')); [(d.rectangle((0, y + 13, 31, y + 14), rgb('8fa0b8')), [d.rectangle((x, y + 3, x + 3, y + 12), rgb(['36a272', '2f74c8', 'f2803a', 'ffc93a', 'e2403b', 'fffaf0'][int(H(x, y) * 6)])) for x in range(1, 30, 5)]) for y in range(0, 60, 15)]
cube('ceiling', 'Lit Ceiling', light=14, top='concrete', side='concrete', bottom='ceilingface'); im, d = tex('ceilingface', bg=rgb('f1f0ea')); d.rectangle((3, 11, 28, 20), rgb('fffdf0')); d.rectangle((3, 11, 28, 20), None, rgb('c9ccd6')); tiles('floor_shop', rgb('eceff2'), 16, 16, False, .06); cube('floor_shop', 'Shop Floor')
im, d = tex('screen', 192, 128, rgb('10142e')); d.rectangle((0, 0, 191, 127), None, rgb('2a2840'), 4); d.ellipse((58, 18, 134, 94), rgb('ff5a4a')); d.polygon([(0, 124), (50, 66), (86, 104), (120, 58), (188, 124)], rgb('2b3f8c')); d.polygon([(120, 58), (108, 73), (120, 78), (133, 74)], rgb('ffffff')); words(d, 'KIZUNA', (14, 96, 178, 122), rgb('ffe27a'))
prop('screen', 'Street Screen', [el(-16, -8, 12, 32, 24, 16, 'c:ink', north='screen')], 15, (0, 0, 12, 16, 16, 16))

# ---- roofs of real tile: a rise of one in two, course over course, round ends along the eave
for k, c, t in (('blue', '3d62ad', 'Blue'), ('grey', '59617a', 'Grey'), ('brown', '8f5346', 'Brown'), ('teal', '2f8177', 'Copper')):
    c = rgb(c); im, d = tex('course_' + k, bg=dark(c, .4))
    for x in range(0, S, 8): d.rectangle((x, 0, x + 6, 31), c); d.line((x + 1, 0, x + 1, 31), lite(c, .55)); d.line((x + 2, 0, x + 2, 31), lite(c, .28)); d.line((x + 5, 0, x + 5, 31), dark(c, .22)); d.line((x + 6, 0, x + 6, 31), dark(c, .4))
    im, d = tex('eave_' + k, bg=dark(c, .6))
    for x in range(0, S, 8): d.rectangle((x, 4, x + 6, 31), dark(c, .25)); d.ellipse((x, 6, x + 6, 26), lite(c, .3), dark(c, .45)); d.ellipse((x + 2, 12, x + 4, 20), c)
    top, end = 'course_' + k, 'eave_' + k
    def slope(base, corner=False, hollow=False):
        o = []
        for i in range(4):
            y, z = base + 2 * i, 4 * i
            if corner: o.append(el(z, y, z, 16, y + 3, 16, top, north=end, west=end, south='c:brown', east='c:brown', down='c:brown'))
            else: o.append(el(0, y, z, 16, y + 3, min(16, z + 5), top, north=end, south='c:brown', east=end, west=end, down='c:brown'))
        if base and not corner: o.append(el(0, 0, 8, 16, base + 6, 16, 'c:brown'))
        if base and corner: o.append(el(8, 0, 8, 16, base + 6, 16, 'c:brown'))
        return o
    prop('roof_lo_' + k, t + ' Roof, Low', slope(0), box=(0, 0, 0, 16, 5, 16)); prop('roof_hi_' + k, t + ' Roof, High', slope(8), box=(0, 0, 0, 16, 13, 16))
    prop('roof_hip_lo_' + k, t + ' Roof Corner, Low', slope(0, True) + [el(z, 2 * z / 4 + 3, z, z + 5, 2 * z / 4 + 5, z + 5, 'c:' + ('sky' if k == 'blue' else 'grey')) for z in (0, 4, 8, 11)], box=(0, 0, 0, 16, 5, 16)); prop('roof_hip_hi_' + k, t + ' Roof Corner, High', slope(8, True) + [el(z, 11 + z / 2, z, z + 5, 13 + z / 2, z + 5, 'c:' + ('sky' if k == 'blue' else 'grey')) for z in (0, 4, 8, 11)], box=(0, 0, 0, 16, 13, 16))
    # (the eave: rafters under it, a gutter along it; its corner lifts)
    raf = [el(x, -2.4, .5, x + 2, 0, 16, 'c:wood') for x in (1, 6.3, 11.6)]
    prop('roof_eave_' + k, t + ' Roof, Eave', slope(0) + raf + [el(0, -1.2, -1.6, 16, .6, .2, 'c:brown')], box=(0, 0, 0, 16, 5, 16))
    prop('roof_eave_hip_' + k, t + ' Roof, Eave Corner', slope(0, True) + [el(-1.6, -1.2, -1.6, 16, .6, .2, 'c:brown'), el(-1.6, -1.2, .2, .2, .6, 16, 'c:brown'), el(-2, 3, -2, 5, 5, 5, 'c:grey'), el(-4, 5, -4, 0, 7.5, 0, 'c:grey')], box=(0, 0, 0, 16, 5, 16))
    prop('ridge_' + k, t + ' Ridge', [el(0, -1, 2, 16, 3, 14, end, up=top), el(0, 3, 4, 16, 6, 12, 'c:grey', up=top), el(0, 6, 5.5, 16, 9, 10.5, end, up=top)], box=(0, 0, 3, 16, 9, 13))
    prop('ridge_end_' + k, t + ' Ridge End', [el(0, -1, 2, 16, 3, 14, end, up=top), el(0, 3, 4, 16, 6, 12, 'c:grey'), el(0, 6, 5.5, 16, 9, 10.5, end, up=top), el(-2, -2, 1, 0, 9, 15, 'c:dark'), el(-2.6, 0, 4, -2, 7, 12, 'c:grey'), el(-2, 9, 4, 1, 13, 12, 'c:dark'), el(-3, 12, 6.5, 0, 16, 9.5, 'c:grey')], box=(0, 0, 3, 16, 9, 13))
    for _n, _t in (('ridge_', ' Ridge, High'), ('ridge_end_', ' Ridge End, High')): prop(_n + 'hi_' + k, t + _t, [el(0, 0, 0, 16, 7, 16, 'c:brown')] + [dict(e, a=(e['a'][0], e['a'][1] + 8, e['a'][2]), b=(e['b'][0], e['b'][1] + 8, e['b'][2])) for e in BLOCKS[_n + k]['els']], box=(0, 0, 0, 16, 14, 16)) # (over a low course of tiles)
# ---- what grows, and what it grows in
for k, c, t, light in (('leaf_green', '5aa648', 'Leaves', 0), ('leaf_deep', '2f7a52', 'Deep Leaves', 0), ('leaf_sakura', 'f7a3c4', 'Blossom', 0), ('leaf_maple', 'e0592f', 'Maple Leaves', 0), ('leaf_pine', '2c6650', 'Pine Needles', 0)):
    cube(k, t); prop(k + '_out', t + ', Ragged', []) # (drawn in kits/_foliage.py)
boards('bark', rgb('6a4538'), 6); cube('bark', 'Bark'); boards('bark_pale', rgb('8c7263'), 5); cube('bark_pale', 'Pale Bark')
def turf(name, c):
    im, d = tex(name, bg=c)
    for i in range(70): x, y, h = int(H(i, 1, 5) * 32), int(H(i, 2, 5) * 32), H(i, 3, 5); d.line((x, y, x, y + 1 + int(2 * h)), lite(c, .25) if h > .6 else dark(c, .22))
turf('turf', rgb('79b84f')); im, d = tex('turf_side', bg=rgb('8a5f45')); [d.rectangle((int(H(i, 8) * 31), 10 + int(H(i, 9) * 20), int(H(i, 8) * 31) + 2, 11 + int(H(i, 9) * 20)), rgb('6f4a3a' if i % 2 else 'a6775a')) for i in range(22)]; [d.line((x, 0, x, 5 + int(5 * H(x // 2, 6))), rgb('79b84f') if x % 3 else rgb('5e983f')) for x in range(32)]
cube('turf', 'Turf', top='turf', side='turf_side', bottom='soil'); tex('soil')[1].rectangle((0, 0, 31, 31), rgb('8a5f45')); [TEX['soil'].putpixel((int(H(i, 1, 2) * 32), int(H(i, 2, 2) * 32)), rgb('6f4a3a' if i % 2 else 'a6775a') + (255,)) for i in range(60)]; cube('soil', 'Soil')
def stones(name, c, seed, grout):
    """Fitted stones of all sizes: every pixel belongs to the nearest of them."""
    pts = [(H(i, 1, seed) * 32, H(i, 2, seed) * 32) for i in range(9)]; im, d = tex(name); a = im.load()
    for y in range(32):
        for x in range(32):
            ds = sorted((min(abs(x - px), 32 - abs(x - px)) ** 2 + (min(abs(y - py), 32 - abs(y - py)) * 1.25) ** 2, i, y - py) for i, (px, py) in enumerate(pts)); e = ds[1][0] ** .5 - ds[0][0] ** .5; k = H(ds[0][1], 5, seed); cc = mix(c, lite(c, .5) if k > .5 else dark(c, .5), abs(k - .5) * .7)
            dy = ds[0][2] if abs(ds[0][2]) < 16 else -np.sign(ds[0][2]) * (32 - abs(ds[0][2])); a[x, y] = (grout if e < 1.1 else lite(cc, .28) if e < 2.6 and dy < 0 else dark(cc, .22) if e < 2.6 else cc) + (255,)
stones('ishigaki', rgb('8e8d92'), 3, rgb('45434f')); cube('ishigaki', 'Fitted Stone Wall', shapes=True); stones('rock', rgb('7f7c86'), 11, rgb('5b5966')); cube('rock', 'Rock', shapes=True); stones('flagstone', rgb('aaa49b'), 7, rgb('6f6a68')); cube('flagstone', 'Flagstones', shapes=True)
im, d = tex('raked', bg=rgb('ece6d6')); [(d.line((0, y, 31, y), rgb('cfc7b4')), d.line((0, y + 1, 31, y + 1), rgb('faf6ea'))) for y in range(1, 32, 4)]; cube('raked', 'Raked Gravel'); im, d = tex('gravel', bg=rgb('b9b4aa')); [d.rectangle((int(H(i, 1, 4) * 31), int(H(i, 2, 4) * 31), int(H(i, 1, 4) * 31) + 1, int(H(i, 2, 4) * 31) + 1), rgb(('d8d3c8', '918c86', 'a7a199')[i % 3])) for i in range(90)]; cube('gravel', 'Gravel')
im, d = tex('tatami', bg=rgb('c9bf7e')); [d.line((0, y, 31, y), rgb('b7ab68')) for y in range(0, 32, 2)]; d.rectangle((0, 0, 1, 31), rgb('2f4a3c')); d.rectangle((30, 0, 31, 31), rgb('2f4a3c')); BLOCKS['tatami'] = dict(kind='turn', title='Tatami', light=0, tex=('tatami', 'plaster_white', 'plaster_white'))
boards('deck', rgb('8a573c'), 8, True); cube('deck', 'Polished Deck', shapes=True); boards('wood_red', rgb('c23b2c')); cube('wood_red', 'Vermilion Timber', shapes=True)
im, d = tex('shojiface', 32, 32, rgb('fff6df')); [d.line((x, 0, x, 31), rgb('5b3a36')) for x in (0, 8, 16, 24, 31)]; [d.line((0, y, 31, y), rgb('5b3a36')) for y in (0, 10, 21, 31)]
im, d = tex('fusuma', 32, 32, rgb('9fb08a')); d.rectangle((0, 0, 31, 31), None, rgb('4a2f2c'), 2); d.line((3, 24, 9, 17, 13, 21, 20, 11, 28, 20), rgb('4f6b5c'), 2); d.ellipse((20, 4, 25, 9), rgb('f3e6b8'))
im, d = tex('shojidoor', 32, 64, rgb('fff6df')); d.rectangle((0, 46, 31, 63), rgb('9fb08a')); [d.line((x, 0, x, 46), rgb('5b3a36')) for x in (8, 16, 24)]; [d.line((0, y, 31, y), rgb('5b3a36')) for y in (11, 22, 33)]; d.rectangle((0, 0, 31, 63), None, rgb('4a2f2c'), 2); d.rectangle((0, 45, 31, 46), rgb('4a2f2c')); d.rectangle((26, 34, 28, 40), rgb('2a2030'))
door('shoji_door', 'Shoji Door', 'slide', [], [el(0, 0, 7.4, 16, 32, 8.6, 'c:brown', north='shojidoor', south='shojidoor')], 6, (0, 0, 7, 16, 16, 9))
im, d = tex('shojihalf', 16, 96, rgb('fff6df')); d.rectangle((0, 78, 15, 95), rgb('9fb08a')); [d.line((x, 0, x, 77), rgb('6b4a40')) for x in (0, 8)]; [d.line((0, y, 15, y), rgb('6b4a40')) for y in range(12, 78, 13)]; d.rectangle((0, 0, 15, 2), rgb('4a2f2c')); d.rectangle((0, 76, 15, 78), rgb('4a2f2c')); d.rectangle((0, 93, 15, 95), rgb('4a2f2c'))
door('shoji_wide', 'Great Shoji Doors', 'part', [], [el(0, -16, 7.4, 8, 32, 8.6, 'c:brown', north='shojihalf', south='shojihalf')], 6, (0, 0, 7, 16, 16, 9))
BLOCKS['shoji_wide'].update(els=[el(x, 0, 7.4, x + 8, 48, 8.6, 'c:brown', north='shojihalf', south='shojihalf') for x in (0, 8)], stile=[el(0, -16, 7.2, 1.4, 32, 8.8, 'c:brown')])
prop('timber_jamb', 'Post between Screens', [el(4, 0, 4, 12, 16, 12, 'c:brown'), el(0, 0, 6.8, 16, 16, 9.2, 'c:brown')], box=(0, 0, 4, 16, 16, 12))
prop('shoji_panel', 'Shoji Screen', [el(0, 0, 7, 16, 16, 9, 'shojiface', east='c:brown', west='c:brown', up='c:brown', down='c:brown')], 7, (0, 0, 7, 16, 16, 9)); prop('fusuma_panel', 'Painted Screen', [el(0, 0, 7, 16, 16, 9, 'fusuma', east='c:brown', west='c:brown', up='c:brown', down='c:brown')], box=(0, 0, 7, 16, 16, 9))
for w, t in (('plaster_cream', 'Cream'), ('plaster_white', 'White')):
    prop('post_' + w, t + ' Plaster, Post', [el(0, 0, 0, 16, 16, 16, w), el(5, 0, -1, 11, 16, 0, 'c:brown')]); prop('beam_' + w, t + ' Plaster, Beam', [el(0, 0, 0, 16, 16, 16, w), el(0, 10, -1.2, 16, 16, 0, 'c:brown')]); prop('cross_' + w, t + ' Plaster, Post and Beam', [el(0, 0, 0, 16, 16, 16, w), el(0, 10, -1.2, 16, 16, 0, 'c:brown'), el(5, 0, -1, 11, 10, 0, 'c:brown')])
    prop('dado_' + w, t + ' Plaster over Boards', [el(0, 9, 0, 16, 16, 16, w), el(0, 0, 0, 16, 9, 16, 'wood_charred'), el(0, 8, -1, 16, 9.5, 0, 'c:brown')])
prop('timber', 'Timber Post', [el(4, 0, 4, 12, 16, 12, 'c:brown')], box=(4, 0, 4, 12, 16, 12)); prop('timber_beam', 'Timber Beam', [el(0, 9, 5, 16, 16, 11, 'c:brown')], box=(0, 9, 5, 16, 16, 11)); prop('red_post', 'Vermilion Post', [el(3, 0, 3, 13, 16, 13, 'c:red')], box=(3, 0, 3, 13, 16, 13))
prop('rail_wood', 'Veranda Rail', [el(0, 12, 6.5, 16, 14, 9.5, 'c:brown'), el(0, 6, 7.3, 16, 7.4, 8.7, 'c:brown'), el(7, 0, 7, 9, 12, 9, 'c:brown')], box=(0, 0, 6, 16, 14, 10)); prop('rail_red', 'Vermilion Rail', [el(-1, 12, 6.5, 17, 14, 9.5, 'c:red'), el(0, 6, 7.3, 16, 7.4, 8.7, 'c:red'), el(6.5, 0, 6.5, 9.5, 15.5, 9.5, 'c:red'), el(6.5, 15.5, 6.5, 9.5, 17, 9.5, 'c:yellow')], box=(0, 0, 6, 16, 14, 10))
prop('step_stone', 'Stepping Stone', [el(2, 0, 3, 14, 1.6, 13, 'c:grey', up='c:white'), el(4, 0, 1.5, 12, 1.4, 14.5, 'c:grey')], box=(2, 0, 2, 14, 2, 14))
prop('toro', 'Stone Lantern', [el(3, 0, 3, 13, 2.5, 13, 'c:midgrey'), el(6, 2.5, 6, 10, 12, 10, 'c:grey'), el(3.5, 12, 3.5, 12.5, 14, 12.5, 'c:grey'), el(5, 14, 5, 11, 20, 11, 'lamp_paper'), el(2, 20, 2, 14, 22, 14, 'c:midgrey'), el(4, 22, 4, 12, 24, 12, 'c:grey'), el(7, 24, 7, 9, 27, 9, 'c:grey')], 14, (3, 0, 3, 13, 16, 13))
def bush(seed, cols, n=13, r=7, tall=11): return [el(8 + r * (H(seed, k, 1) - .5) * 1.7 - 2.5, tall * .62 * H(seed, k, 2), 8 + r * (H(seed, k, 3) - .5) * 1.7 - 2.5, 8 + r * (H(seed, k, 1) - .5) * 1.7 + 2.5, tall * .62 * H(seed, k, 2) + 4.5, 8 + r * (H(seed, k, 3) - .5) * 1.7 + 2.5, cols[k % len(cols)]) for k in range(n)]
prop('shrub', 'Shrub', bush(3, ['c:leaf', 'c:deepleaf', 'c:leaf']), box=(2, 0, 2, 14, 11, 14)); prop('azalea', 'Azalea', bush(5, ['c:deepleaf', 'c:leaf', 'c:pink'], 15), box=(2, 0, 2, 14, 11, 14)); prop('hydrangea', 'Hydrangea', bush(8, ['c:deepleaf', 'c:sky', 'c:deepleaf', 'c:purple'], 15), box=(2, 0, 2, 14, 11, 14))
BLOCKS['fern'] = dict(kind='walk', title='Ferns', light=0, wall=False, box=(2, 0, 2, 14, 8, 14), els=[el(8 + 6 * np.cos(a) * u - .8, 1 + 7 * u * (1.4 - u), 8 + 6 * np.sin(a) * u - .8, 8 + 6 * np.cos(a) * u + 1, 2 + 7 * u * (1.4 - u), 8 + 6 * np.sin(a) * u + 1, 'c:leaf' if u < .6 else 'c:deepleaf') for a in np.arange(0, 6.2, .9) for u in (.25, .5, .75, 1)])
prop('niwaki', 'Cloud Pine', [el(7, 0, 7, 10, 12, 10, 'c:brown'), el(4, 11, 6.5, 9, 13.5, 9, 'c:brown'), el(9, 16, 7, 12, 22, 9.5, 'c:brown'), el(6, 13, 7, 9.5, 24, 9.5, 'c:brown'), el(-3, 13, 2, 7, 17, 13, 'leaf_pine'), el(-1, 17, 4, 5, 18.5, 11, 'leaf_pine'), el(8, 21, 3, 19, 25, 14, 'leaf_pine'), el(10, 25, 5, 17, 26.5, 12, 'leaf_pine'), el(1, 24, 2, 13, 28, 14, 'leaf_pine'), el(3, 28, 4, 11, 30, 12, 'leaf_pine')], box=(4, 0, 4, 12, 16, 12))
def turned(e, deg, y, z): return dict(e, r=(deg, (8, y, z))) # (about x: the only angles the game takes are 22.5 and 45, either way)
def tube(y, z, n, deg, t, x=8, w=1.1):
    """From y, z, n long, leaning `deg` back from upright."""
    return turned(el(x - w / 2, y, z - w / 2, x + w / 2, y + n, z + w / 2, t), deg, y, z)
def wheel(y, z, R=5.6, w=1.5, x=8):
    """A tyre with a round to it, a rim in it, a hub and sixteen spokes."""
    o = []
    for r, thick, ww, c in ((R, 1.3, w, 'c:ink'), (R - 1.0, .6, w * .72, 'c:chrome'), (R + .32, .5, w * .55, 'c:dark')):
        n = (r + thick / 2) * .1989 + .04
        for a in (-22.5, 0, 22.5, 45):
            for s in (-1, 1): o += [turned(el(x - ww / 2, y + s * r - thick / 2, z - n, x + ww / 2, y + s * r + thick / 2, z + n, c), a, y, z), turned(el(x - ww / 2, y - n, z + s * r - thick / 2, x + ww / 2, y + n, z + s * r + thick / 2, c), a, y, z)]
    for k, a in enumerate((-22.5, 0, 22.5, 45)): d = .28 if k % 2 else -.28; o += [turned(el(x + d - .1, y - R + 1, z - .1, x + d + .1, y + R - 1, z + .1, 'c:grey'), a, y, z), turned(el(x - d - .1, y - .1, z - R + 1, x - d + .1, y + .1, z + R - 1, 'c:grey'), a, y, z)]
    return o + [el(x - 1.1, y - .7, z - .7, x + 1.1, y + .7, z + .7, 'c:chrome'), turned(el(x - .9, y - .7, z - .7, x + .9, y + .7, z + .7, 'c:midgrey'), 45, y, z)]
def bicycle(c, lift=0, basket=True, wheels=True):
    y = 6.4 + lift; f, b = -3, 16
    o = (wheel(y, f) + wheel(y, b) if wheels else []) + [tube(y - .4, 8.4, 10, 22.5, c), tube(y - .4, 8.4, 10.6, -45, c, w=1.4), tube(y, f, 12.4, 22.5, c, w=1.3), el(7.5, y + 7.4, 1, 8.5, y + 8.5, 12, c)]
    for x in (6.7, 9.3): o += [el(x - .3, y - .5, 8.4, x + .3, y + .3, b, c), tube(y, b, 9.2, -22.5, c, x, .6), tube(y, f, 6.6, 22.5, 'c:chrome', x, .6)]
    o += [el(6.2, y + 9.8, 9.6, 9.8, y + 11, 15.2, 'c:ink'), el(7.3, y + 10, 7.6, 8.7, y + 10.9, 9.6, 'c:ink'), el(2.6, y + 11.6, 1.4, 13.4, y + 12.4, 2.3, 'c:chrome'), el(2.4, y + 11.5, 2.2, 3.6, y + 12.6, 5.4, 'c:ink'), el(12.4, y + 11.5, 2.2, 13.6, y + 12.6, 5.4, 'c:ink'), el(7.2, y + 7.2, -2.6, 8.8, y + 8.8, -.6, 'c:chrome', north='c:glow')]
    for a in (0, 45): o.append(turned(el(9, y - 2, 6.4, 9.4, y + 1.4, 10.4, 'c:midgrey'), a, y - .4, 8.4)) # the chainring
    o += [el(9.4, y - 3.4, 8, 10, y, 8.8, 'c:chrome'), el(10, y - 3.8, 7, 12.4, y - 3, 9.8, 'c:ink'), el(6, y - .8, 8, 6.6, y + 2.6, 8.8, 'c:chrome'), el(3.6, y + 2.2, 7, 6, y + 3, 9.8, 'c:ink'), el(9, y - .2, 9, 9.2, y + .1, b, 'c:dark'), el(9, y - 1, 9, 9.2, y - .7, b, 'c:dark')]
    if basket: o += [el(4, y + 7, -8, 12, y + 7.4, -2.4, 'c:chrome')] + [q for h in (8.4, 10, 11.6) for q in (el(4, y + h, -8, 12, y + h + .4, -7.7, 'c:chrome'), el(4, y + h, -2.7, 12, y + h + .4, -2.4, 'c:chrome'), el(4, y + h, -8, 4.3, y + h + .4, -2.4, 'c:chrome'), el(11.7, y + h, -8, 12, y + h + .4, -2.4, 'c:chrome'))] + [el(x, y + 7, z, x + .3, y + 12, z + .3, 'c:chrome') for x in (4, 6.6, 9.2, 11.7) for z in (-8, -2.7)]
    else: o += [el(6, y + 8, b - 5, 10, y + 8.5, b + 4, 'c:midgrey')]
    return o
for k, c, t, bk in (('bike', 'c:deepred', 'Town Bicycle', True), ('bike_blue', 'c:navy', 'Blue Bicycle', True), ('bike_sport', 'c:dark', 'Sports Bicycle', False)): prop(k, t, bicycle(c, basket=bk), box=(5, 0, 0, 11, 16, 16))
# ---- the bicycle shop's
prop('bike_stand', 'Bicycle on a Work Stand', bicycle('c:green', 8, False) + [el(12.6, 0, 7.4, 13.8, 24, 8.6, 'c:midgrey'), el(8, 22, 7.6, 13, 23, 8.4, 'c:midgrey'), el(9, 0, 3, 16, 1, 13, 'c:dark')], box=(5, 0, 0, 14, 16, 16))
prop('bike_frame', 'Hanging Frame', bicycle('c:orange', 2, False, False), box=(5, 2, 0, 11, 16, 16)); prop('wheels_wall', 'Wheels on the Wall', [dict(e, a=(e['a'][0] + 5, *e['a'][1:]), b=(e['b'][0] + 5, *e['b'][1:]), r=e.get('r') and (e['r'][0], (13, *e['r'][1][1:]))) if e.get('r') else dict(e, a=(e['a'][0] + 5, *e['a'][1:]), b=(e['b'][0] + 5, *e['b'][1:])) for z in (1.5, 14.5) for e in wheel(8, z)], box=(11, 1, 0, 16, 15, 16))
prop('tyres', 'Stacked Tyres', [q for k in range(5) for q in (el(2, k * 3, 3.6, 14, k * 3 + 2.7, 12.4, 'c:ink'), el(3.6, k * 3, 2, 12.4, k * 3 + 2.7, 14, 'c:ink'))] + [el(5, 14.8, 5, 11, 15, 11, 'c:dark')], box=(2, 0, 2, 14, 15, 14))
im, d = tex('tools', 64, 48, rgb('8f7f66')); [d.point((x, y), rgb('5e5241')) for x in range(3, 64, 5) for y in range(3, 48, 5)]
for i in range(6): x = 4 + i * 6; d.line((x, 6, x, 18 + i), rgb('c4c9d0'), 2); d.ellipse((x - 2, 3, x + 2, 7), rgb('aab0ba'))
for i, c in enumerate(('a4433a', 'c69a3e', '3f5f80', 'a4433a')): x = 44 + i * 5; d.rectangle((x, 5, x + 2, 12), rgb(c)); d.line((x + 1, 12, x + 1, 22), rgb('d2d6da'))
d.arc((6, 27, 24, 45), 30, 330, rgb('2a2a30'), 3); d.polygon([(30, 30), (46, 30), (46, 34), (36, 34), (36, 44), (30, 44)], rgb('b9bec6')); d.rectangle((50, 28, 60, 44), rgb('d8cfb8')); d.line((52, 33, 58, 33), rgb('6a5a4a')); d.line((52, 37, 58, 37), rgb('6a5a4a'))
prop('tool_wall', 'Tool Board', [el(-8, 2, 14.6, 24, 26, 15.6, 'c:wood', north='tools')], box=(0, 2, 14, 16, 16, 16)); im, d = tex('drawers', 32, 32, rgb('5f6d7c')); [(d.rectangle((x, y, x + 6, y + 5), rgb(('9fb0bd', 'c9b98f', 'a9b6a2')[(x + y) % 3]), rgb('3e4854')), d.line((x + 2, y + 3, x + 4, y + 3), rgb('30343c'))) for x in (1, 9, 17, 25) for y in range(1, 30, 7)]
prop('parts', 'Parts Drawers', [el(0, 0, 8, 16, 16, 16, 'c:midgrey', north='drawers')], box=(0, 0, 8, 16, 16, 16)); prop('workbench', 'Workbench', [el(0, 11, 2, 16, 13, 16, 'wood_amber'), el(0, 0, 3, 2, 11, 15, 'c:brown'), el(14, 0, 3, 16, 11, 15, 'c:brown'), el(2, 3, 4, 14, 4, 15, 'c:brown'), el(2, 13, 5, 6, 16, 9, 'c:navy'), el(3.4, 14, 3, 4.6, 15, 5, 'c:chrome'), el(9, 13, 8, 15, 13.6, 9, 'c:chrome'), el(9, 13, 11, 13, 15.4, 14, 'c:deepred')], box=(0, 0, 2, 16, 13, 16))
prop('tool_chest', 'Rolling Tool Chest', [el(1, 2, 4, 15, 15, 15, 'c:deepred')] + [el(2, y, 3.6, 14, y + .6, 4, 'c:chrome') for y in (5, 8, 11, 14)] + [el(x, 0, z, x + 2, 2, z + 2, 'c:ink') for x in (2, 12) for z in (5, 12)] + [el(3, 15, 6, 8, 16.4, 8, 'c:chrome')], box=(1, 0, 4, 15, 15, 15)); prop('compressor', 'Air Compressor', [el(2, 3, 1, 14, 10, 15, 'c:orange'), el(3, 2, 2, 13, 11, 14, 'c:orange'), el(4, 11, 3, 9, 16, 8, 'c:dark'), el(10, 11, 8, 12, 14, 10, 'c:chrome'), el(3, 0, 2, 5, 3, 4, 'c:ink'), el(11, 0, 12, 13, 3, 14, 'c:ink')], box=(2, 0, 1, 14, 14, 15))
prop('pendant', 'Hanging Lamp', [el(3, 0, 3, 13, 5, 13, 'c:dark', down='c:glow'), el(5, 5, 5, 11, 8, 11, 'c:dark'), el(7.8, 8, 7.8, 8.2, 16, 8.2, 'c:ink'), el(5, -1.4, 5, 11, 0, 11, 'lamp_paper')], 15, (3, 0, 3, 13, 8, 13)); prop('cord', 'Lamp Cord', [el(7.8, 0, 7.8, 8.2, 16, 8.2, 'c:ink')], box=(7, 0, 7, 9, 16, 9))
prop('strip_light', 'Strip Light', [el(6, 14, -4, 10, 16, 20, 'c:white'), el(6.6, 13, -3.4, 9.4, 14, 19.4, 'c:glow')], 15, (6, 13, 0, 10, 16, 16)); im, d = tex('stainface', 32, 32, (0, 0, 0, 0)); d.ellipse((4, 8, 24, 24), rgb('4a4744')); d.ellipse((16, 4, 28, 14), rgb('57534e')); d.ellipse((9, 12, 18, 20), rgb('3c3a3a')); BLOCKS['oil_stain'] = dict(kind='walk', title='Oil Stain', light=0, wall=False, box=(0, 0, 0, 16, 1, 16), els=[el(0, .1, 0, 16, .2, 16, None, up='stainface')])
im, d = tex('postersface', 64, 48, (0, 0, 0, 0)); d.rectangle((2, 2, 28, 40), rgb('d9c9a4')); d.ellipse((6, 22, 14, 30), None, rgb('30343c'), 2); d.ellipse((17, 22, 25, 30), None, rgb('30343c'), 2); d.line((10, 26, 15, 18, 21, 26), rgb('a4433a'), 2); words(d, '点検', (5, 4, 25, 15), rgb('4a3a34')); d.rectangle((34, 6, 60, 44), rgb('f0ece0')); d.rectangle((34, 6, 60, 13), rgb('a4433a')); [d.point((37 + (i % 7) * 3, 18 + i // 7 * 5), rgb('3a3a40')) for i in range(31)]
prop('posters', 'Posters and Calendar', [el(-8, 0, 15.6, 24, 24, 15.9, None, north='postersface')], box=(0, 2, 15, 16, 16, 16)); im, d = tex('liftface', 32, 64, rgb('8f959e')); d.rectangle((3, 4, 28, 63), rgb('b4b9c0')); d.line((15, 4, 15, 63), rgb('5a6068')); d.line((16, 4, 16, 63), rgb('d8dce0')); d.rectangle((11, 0, 20, 3), rgb('e0a24a')); prop('liftdoor', 'Lift Door', [el(0, 0, 13, 16, 32, 16, 'c:midgrey', north='liftface')], box=(0, 0, 13, 16, 16, 16)); prop('mailboxes', 'Letter Boxes', [el(0, 4, 13, 16, 16, 16, 'c:grey')] + [el(x + .4, y + .3, 12.6, x + 7.6, y + 3.5, 13, 'c:chrome') for x in (0, 8) for y in (4.2, 8.2, 12.2)], box=(0, 4, 12, 16, 16, 16))

# ---- a few for one house or another
im, d = tex('panel_cream', bg=rgb('e6dac4')); d.line((0, 31, 31, 31), rgb('b9aa92')); d.line((31, 0, 31, 31), rgb('b9aa92')); d.line((0, 0, 30, 0), rgb('f4ecdc')); [d.point(q, rgb('c8b9a0')) for q in ((3, 3), (27, 3), (3, 27), (27, 27))]; cube('panel_cream', 'Pale Panel', shapes=True)
prop('trunk', 'Young Trunk', [el(6.4, 0, 6.4, 9.6, 16, 9.6, 'bark_pale')], box=(6, 0, 6, 10, 16, 10)); prop('plate', 'Name Plate', [el(5, 3, 15, 11, 7, 16, 'c:white'), el(6, 4.5, 14.8, 10, 5.4, 15, 'c:ink')], box=(5, 3, 15, 11, 7, 16))
prop('balcony_white', 'White Balcony', [el(0, 0, 0, 16, 16, 4, 'plaster_white'), el(0, 0, 4, 16, 3, 16, 'plaster_white')], box=(0, 0, 0, 16, 16, 5))
BLOCKS['clear_roof'] = dict(kind='prop', title='Clear Canopy', light=0, wall=False, box=(0, 0, 0, 16, 3, 16), els=[el(0, 1, 0, 16, 1.6, 16, 'clear'), el(0, 0, 0, 16, 2, 1.4, 'c:dark'), el(0, 0, 7.3, 16, 1, 8.7, 'c:dark'), el(7.3, 0, 0, 8.7, 1, 16, 'c:dark')])
for u in (0, 1): prop('bay' + ('_up' if u else ''), 'Bay Window' + (', Upper' if u else ''), [el(0, 0, 0, 16, 16, 16, 'plaster_white'), el(0, 0, -4, 16, 16, 0, 'c:dark', north='sky_glass')] + [el(x, 0, -4.8, x + 1, 16, -4, 'c:dark') for x in (0, 7.5, 15)] + [el(0, 0 if u else 15, -4.8, 16, 1 if u else 16, -4, 'c:dark')] + ([el(0, 16, -6, 16, 18, 0, 'c:dark')] if u else [el(0, -2, -5.4, 16, 0, 0, 'c:dark')]))

# ---- the dojo's
im, d = tex('dojo_name', 160, 48, rgb('5a3530')); d.rectangle((0, 0, 159, 47), None, rgb('c9973f'), 3); words(d, '水鏡道場', (10, 6, 150, 42), rgb('ffe9b0')); prop('dojo_name', 'Dojo Name Board', [el(-14, 1, 13, 30, 14, 15, 'c:brown', north='dojo_name')], box=(0, 1, 13, 16, 14, 15))
im, d = tex('scroll', 32, 64, rgb('fff8e6')); d.rectangle((0, 0, 31, 5), rgb('5b3a36')); d.rectangle((0, 58, 31, 63), rgb('5b3a36')); words(d, '不動', (5, 9, 27, 55), rgb('1c1626'), True); prop('scroll', 'Hanging Scroll', [el(3, -12, 15, 13, 14, 15.7, 'c:brown', north='scroll')], box=(3, 0, 15, 13, 14, 16))
prop('finial', 'Pagoda Spire', [el(5, 0, 5, 11, 4, 11, 'c:yellow'), el(7.2, 4, 7.2, 8.8, 32, 8.8, 'c:yellow')] + [el(8 - w, y, 8 - w, 8 + w, y + 1.4, 8 + w, 'c:yellow') for y, w in ((6, 4.5), (9, 4.1), (12, 3.7), (15, 3.3), (18, 2.9), (21, 2.5))] + [el(6.4, 26, 6.4, 9.6, 29, 9.6, 'c:orange')], box=(5, 0, 5, 11, 16, 11))
prop('bracket', 'Eave Brackets', [el(2, 0, 8, 14, 4, 16, 'c:red'), el(0, 4, 4, 16, 8, 16, 'c:red'), el(-1, 8, 0, 17, 12, 16, 'c:red'), el(1, 4, 3.6, 4, 8, 4, 'c:yellow'), el(12, 4, 3.6, 15, 8, 4, 'c:yellow'), el(0, 12, -2, 16, 16, 16, 'c:brown')], box=(0, 0, 4, 16, 16, 16))
prop('gate_beam', 'Gate Beam', [el(0, 2, 3, 16, 11, 13, 'c:red'), el(0, 11, 1, 16, 15, 15, 'c:ink')], box=(0, 2, 3, 16, 15, 13)); prop('gate_tip', 'Gate Beam End', [el(0, 2, 3, 16, 11, 13, 'c:red'), el(-6, 11, 1, 16, 15, 15, 'c:ink'), el(-9, 14, 1, 2, 18, 15, 'c:ink')], box=(0, 2, 3, 16, 15, 13)); prop('gate_post', 'Gate Post', [el(2, 0, 2, 14, 16, 14, 'c:red')], box=(2, 0, 2, 14, 16, 14)); prop('gate_foot', 'Gate Foot', [el(2, 0, 2, 14, 16, 14, 'c:red'), el(1, 0, 1, 15, 7, 15, 'c:ink')], box=(1, 0, 1, 15, 16, 15))
def sword(y, x0, x1, scab, wrap, z=9.4):
    """Lying in its scabbard, hilt to the right."""
    n = 6; hilt = x1 - (x1 - x0) * .27; o = []
    for i in range(n): a = x0 + (hilt - x0) * i / n; b = x0 + (hilt - x0) * (i + 1) / n; k = (i + .5) / n; h = y + 1.5 * (1 - (2 * k - 1) ** 2) * -.8 + .9; o.append(el(a, h, z, b + .05, h + 1.5, z + 1, scab))
    o += [el(x0 - .3, y + .6, z - .1, x0 + .7, y + 2.3, z + 1.1, 'c:chrome'), el(hilt - 1.4, y + .6, z - .1, hilt - .3, y + 2.4, z + 1.1, 'c:chrome'), el(hilt - .3, y - .2, z - .8, hilt + .3, y + 3.2, z + 1.8, 'c:orange'), el(hilt + (0 - 6), y + 2.2, z - .5, hilt - 4.6, y + 3, z + 1.4, wrap)]
    for i in range(5): a = hilt + .3 + (x1 - hilt - .8) * i / 5; b = hilt + .3 + (x1 - hilt - .8) * (i + 1) / 5; o += [el(a, y + .9 + .1 * i, z, b, y + 2.4 + .1 * i, z + 1, wrap), el(a + .3, y + 1.3 + .1 * i, z - .08, a + .9, y + 2 + .1 * i, z + 1.08, 'c:cream')]
    return o + [el(x1 - .5, y + 1.1, z - .1, x1, y + 2.9, z + 1.1, 'c:chrome')]
prop('stand', 'Sword Rack', [e for x in (.4, 13.6) for e in (el(x, 0, 11, x + 2, 16, 13.4, 'c:brown'), el(x - .8, 0, 7, x + 2.8, 1.6, 15.4, 'c:brown'), *[q for y in (3, 8, 13) for q in (el(x + .3, y, 8.6, x + 1.7, y + 1, 11, 'c:brown'), el(x + .3, y, 8.2, x + 1.7, y + 2.6, 9, 'c:brown'))])] + [el(1, 5.6, 11.6, 15, 6.8, 12.8, 'c:brown')]
    + sword(13.4, -6.5, 21, 'c:ink', 'c:navy') + sword(8.4, -2, 18, 'c:ink', 'c:navy') + sword(3.4, -6, 20.5, 'c:deepred', 'c:ink'), box=(0, 0, 8, 16, 16, 15)); prop('drum_taiko', 'Great Drum', [el(1, 0, 3, 3, 8, 13, 'c:brown'), el(13, 0, 3, 15, 8, 13, 'c:brown'), el(1, 6, 1, 15, 20, 15, 'c:deepred', north='c:cream', south='c:cream'), el(3, 4, 1.4, 13, 22, 14.6, 'c:deepred', north='c:cream', south='c:cream')], box=(1, 0, 1, 15, 16, 15))
prop('pillar', 'Great Post', [el(3, 0, 3, 13, 16, 13, 'wood_amber', up='c:wood', down='c:wood')], box=(3, 0, 3, 13, 16, 13)); prop('tie', 'Tie Beam', [el(0, 5, 6, 16, 11, 10, 'wood_amber')], box=(0, 5, 6, 16, 11, 10)); prop('lantern_white', 'Paper Lantern', [el(3, 3, 3, 13, 14, 13, 'lamp_paper', up='c:ink', down='c:glow'), el(2.8, 3, 2.8, 13.2, 3.8, 13.2, 'c:ink', down='c:glow'), el(2.8, 13.4, 2.8, 13.2, 14.2, 13.2, 'c:ink'), el(2.8, 6, 2.8, 13.2, 6.6, 13.2, 'c:wood'), el(2.8, 10, 2.8, 13.2, 10.6, 13.2, 'c:wood'), el(7.5, 14, 7.5, 8.5, 16, 8.5, 'c:ink')], 15, (3, 3, 3, 13, 16, 13))
prop('reeds', 'Reeds', [el(2 + 12 * H(i, 1), 0, 2 + 12 * H(i, 2), 2.9 + 12 * H(i, 1), 9 + 10 * H(i, 3), 2.9 + 12 * H(i, 2), 'c:leaf' if i % 3 else 'c:wood') for i in range(12)], box=(2, 0, 2, 14, 16, 14))

# ---- ground that rises a quarter at a time: a road or a lawn goes up as smoothly as it can
for k in ('asphalt', 'turf', 'soil', 'paving', 'flagstone', 'gravel', 'deck', 'concrete', 'concrete_dark'):
    top, bottom, side = BLOCKS[k]['tex']
    for i in (1, 2, 3): prop(f'{k}_l{i}', BLOCKS[k]['title'] + f', {i} of 4', [el(0, 0, 0, 16, 4 * i, 16, 'turf' if k == 'turf' else side, up=top, down=bottom)], box=(0, 0, 0, 16, 4 * i, 16))
# ---- a street uphill: one sixteenth up to every block, drawn as the slope it is (RampView tilts the top of each); it faces the way that's up
TEX['grate_r'] = TEX['grate'].rotate(90)
for h in range(16):
    for k, title, els in (('asphalt', 'Asphalt', [el(0, 0, 0, 16, h + 1, 16, 'asphalt')]), ('paving', 'Paving', [el(0, 0, 0, 16, h + 1, 16, 'paving')]), ('road_line', 'Road Line', [el(0, 0, 0, 16, h + 1, 16, 'asphalt', up='road_line')]),
        ('drain_grate', 'Gutter', [el(0, 0, 0, 16, h + 1, 16, 'asphalt', up='grate_r')]), ('kerb_a', 'Kerb', [el(0, 0, 0, 5, h + 1, 16, 'c:grey', up='c:white'), el(5, 0, 0, 16, h + 1, 16, 'paving')]), ('kerb_b', 'Kerb', [el(11, 0, 0, 16, h + 1, 16, 'c:grey', up='c:white'), el(0, 0, 0, 11, h + 1, 16, 'paving')])):
        prop(f'{k}_u{h}', f'{title}, Uphill {h + 1} of 16', els, box=(0, 0, 0, 16, h + 1, 16)); BLOCKS[f'{k}_u{h}']['even'] = True
im, d = tex('arch_all', 384, 64, rgb('a82028')); d.rectangle((0, 0, 383, 63), None, rgb('ffcf6a'), 4); words(d, '朝比奈通り', (82, 8, 302, 56), rgb('fff3cf')); [d.ellipse((x, 25, x + 13, 38), rgb('fff0b0')) for x in (14, 38, 60, 312, 336, 358)]
for i in range(3): TEX[f'arch_{i}'] = im.crop((i * 128, 0, i * 128 + 128, 64)); prop(f'arch_{i}', 'Street Gate Board', [el(-8, 0, 6, 24, 16, 10, 'c:dark', north=f'arch_{i}', south=f'arch_{2 - i}')], 13, (0, 0, 6, 16, 16, 10))
del TEX['arch_all']
prop('timber_wall', 'Boards and Post', [el(0, 0, 0, 16, 16, 16, 'wood_charred'), el(5, 0, -1, 11, 16, 0, 'c:brown')])
prop('bench', 'Bench', [el(0, 6, 4, 16, 7.4, 7.6, 'deck'), el(0, 6, 8.2, 16, 7.4, 11.8, 'deck'), el(0, 10, 12, 16, 14, 13, 'deck'), el(2, 0, 5, 3.4, 13, 13, 'c:dark'), el(12.6, 0, 5, 14, 13, 13, 'c:dark')], box=(0, 0, 4, 16, 14, 13))
prop('downlight', 'Eave Light', [el(4, 13, 4, 12, 16, 12, 'c:dark', down='c:glow')], 15, (4, 13, 4, 12, 16, 12))
# ---- indoors
im, d = tex('noren_home', 96, 40, (0, 0, 0, 0)); [(d.rectangle((i * 32 + 1, 0, i * 32 + 30, 39), rgb('d9cfb8')), d.rectangle((i * 32 + 1, 28, i * 32 + 30, 33), rgb('6c7f8f'))) for i in range(3)]; d.ellipse((38, 6, 57, 25), None, rgb('6c7f8f'), 3)
prop('noren_home', 'House Noren', [el(-8, 15, 13, 24, 16, 14, 'c:wood'), el(-7, 4, 13.4, 23, 15, 13.6, None, north='noren_home', south='noren_home')], box=(0, 4, 13, 16, 16, 14))
im, d = tex('tvface', 64, 36, rgb('1a2438')); d.rectangle((0, 0, 63, 35), None, rgb('0c0e16'), 2); d.polygon([(2, 33), (20, 14), (32, 26), (46, 10), (61, 33)], rgb('3f6a58')); d.ellipse((42, 4, 52, 14), rgb('f0c070')); im, d = tex('quilt', 32, 32, rgb('6f86a0')); [d.line((x, 0, x, 31), rgb('8ea3b8')) for x in range(0, 32, 8)]; [d.line((0, y, 31, y), rgb('5c7288')) for y in range(0, 32, 8)]
im, d = tex('books', 32, 32, rgb('5a3c2e')); [d.rectangle((x, r * 11 + 2 + int(3 * H(x, r)), x + 2, r * 11 + 9), rgb(['8a3b34', '3d5a78', 'c9b178', '4d6b50', 'd8d2c4', '6b4a6e'][int(H(x, r, 3) * 6)])) for r in range(3) for x in range(1, 30, 3)]
prop('sofa', 'Sofa', [el(0, 2, 2, 16, 8, 14, 'c:grey'), el(0, 8, 11, 16, 16, 15, 'c:midgrey'), el(.6, 7.6, 2.4, 15.4, 9.4, 11, 'c:grey')], box=(0, 0, 2, 16, 9, 15)); prop('tv', 'Television', [el(-6, 4, 8, 22, 20, 9.4, 'c:ink', north='tvface'), el(-4, 0, 5, 20, 4, 13, 'wood_charred')], 5, (0, 0, 5, 16, 16, 13))
prop('kotatsu', 'Kotatsu', [el(1, 5.4, 1, 15, 6.6, 15, 'wood_amber'), el(-1, 0, -1, 17, 5.4, 17, 'quilt')], box=(0, 0, 0, 16, 7, 16)); prop('cushion', 'Floor Cushion', [el(2, 0, 2, 14, 2, 14, 'c:navy'), el(3, 2, 3, 13, 2.6, 13, 'c:blue')], box=(2, 0, 2, 14, 2, 14))
prop('futon', 'Futon', [el(0, 0, 0, 16, 2.4, 30, 'c:white'), el(-.5, 2.4, 0, 16.5, 4.6, 22, 'quilt'), el(2, 2.4, 23.5, 14, 5, 29, 'c:cream')], box=(0, 0, 0, 16, 4, 16)); prop('bookcase', 'Bookcase', [el(0, 0, 8, 16, 16, 16, 'wood_amber', north='books')], box=(0, 0, 8, 16, 16, 16)); prop('wardrobe', 'Wardrobe', [el(0, 0, 6, 16, 30, 16, 'wood_amber'), el(7.7, 1, 5.7, 8.3, 29, 6, 'c:brown'), el(6, 14, 5.2, 7, 18, 6, 'c:dark'), el(9, 14, 5.2, 10, 18, 6, 'c:dark')], box=(0, 0, 6, 16, 16, 16))
prop('kitchen', 'Kitchen Counter', [el(0, 0, 3, 16, 14, 16, 'panel_cream'), el(0, 14, 2, 16, 15.4, 16, 'c:grey'), el(2, 11, 2.4, 14, 12, 3, 'c:chrome')], box=(0, 0, 2, 16, 15, 16)); prop('sink', 'Kitchen Sink', [el(0, 0, 3, 16, 14, 16, 'panel_cream'), el(0, 14, 2, 16, 15.4, 16, 'c:grey'), el(3, 14.6, 5, 13, 15.6, 12, 'c:midgrey'), el(7.4, 15.4, 13, 8.6, 21, 14.2, 'c:chrome'), el(7.4, 20, 9, 8.6, 21, 13, 'c:chrome')], box=(0, 0, 2, 16, 15, 16)); prop('stove', 'Stove', [el(0, 0, 3, 16, 14, 16, 'panel_cream'), el(0, 14, 2, 16, 15.4, 16, 'c:ink')] + [el(x, 15.4, 6, x + 5, 16, 11, 'c:dark') for x in (2, 9)] + [el(9.5, 16, 6.5, 13.5, 20, 10.5, 'c:midgrey')], box=(0, 0, 2, 16, 16, 16))
prop('fridge_home', 'Refrigerator', [el(0, 0, 3, 16, 30, 16, 'c:white'), el(0, 18, 2.6, 16, 18.6, 3, 'c:midgrey'), el(3, 20, 2, 4, 27, 3, 'c:midgrey'), el(3, 9, 2, 4, 16, 3, 'c:midgrey')], box=(0, 0, 3, 16, 16, 16)); prop('basin', 'Wash Basin', [el(1, 0, 6, 15, 12, 16, 'c:white'), el(1, 12, 4, 15, 14, 16, 'c:cream'), el(7.4, 14, 13, 8.6, 18, 14, 'c:chrome'), el(1, 18, 15, 15, 32, 16, 'c:grey', north='sky_glass')], box=(1, 0, 4, 15, 14, 16)); prop('bath', 'Bath', [el(0, 0, 0, 16, 11, 2, 'c:white'), el(0, 0, 14, 16, 11, 16, 'c:white'), el(0, 0, 2, 16, 8, 14, 'c:white', up='sky_glass')], box=(0, 0, 0, 16, 11, 16)); prop('toilet', 'Toilet', [el(5, 0, 5, 11, 6, 13, 'c:white'), el(4, 6, 2, 12, 8.4, 12, 'c:white'), el(4, 6, 12, 12, 15, 16, 'c:white')], box=(4, 0, 2, 12, 15, 16))
prop('desk', 'Desk', [el(0, 11, 3, 16, 12.4, 16, 'wood_amber'), el(0, 0, 4, 1.4, 11, 15, 'wood_amber'), el(11, 3, 5, 16, 11, 15, 'wood_amber'), el(3, 12.4, 11, 9, 13, 14, 'c:cream'), el(12, 12.4, 12, 14, 19, 14, 'c:dark')], box=(0, 0, 3, 16, 12, 16)); prop('chair', 'Chair', [el(3, 7, 3, 13, 8.4, 13, 'wood_amber'), el(3, 8.4, 11.6, 13, 17, 13, 'wood_amber')] + [el(x, 0, z, x + 1.2, 7, z + 1.2, 'c:brown') for x in (3, 11.8) for z in (3, 11.8)], box=(3, 0, 3, 13, 9, 13)); prop('shoes', 'Shoe Cupboard', [el(0, 0, 9, 16, 15, 16, 'wood_amber')] + [el(1, y, 8.8, 15, y + .5, 9, 'c:brown') for y in (4, 8, 12)] + [el(4, 0, 3, 6, 1.6, 7, 'c:dark'), el(7, 0, 3, 9, 1.6, 7, 'c:dark')], box=(0, 0, 9, 16, 15, 16))
im, d = tex('fitface', 32, 64, rgb('b9a98e')); [d.line((x, 0, x, 63), rgb('9c8b70')) for x in range(2, 32, 5)]; d.rectangle((0, 0, 31, 3), rgb('5a4a3c')); prop('fitting', 'Fitting Room', [el(0, 0, 0, 1, 32, 16, 'wood_amber'), el(15, 0, 0, 16, 32, 16, 'wood_amber'), el(1, 1, 2, 15, 31, 2.6, 'c:cream', north='fitface')], box=(0, 0, 0, 16, 16, 16)); prop('glass_mirror', 'Tall Mirror', [el(1, 0, 13, 15, 30, 15, 'c:brown', north='sky_glass')], box=(1, 0, 13, 15, 16, 15))
prop('bench_round', 'Fitting Bench', [el(1, 0, 3, 15, 5, 13, 'c:brown'), el(0, 5, 2, 16, 8, 14, 'c:cream')], box=(0, 0, 2, 16, 8, 14)); im, d = tex('mapface', 48, 64, rgb('e9e4d8')); d.rectangle((0, 0, 47, 11), rgb('b86a4b')); words(d, '館内案内', (3, 1, 45, 11), rgb('fff6e8')); [d.rectangle(q, rgb(c), rgb('8a8278')) for q, c in (((5, 16, 18, 26), 'a9bac2'), ((29, 16, 42, 26), 'd3b9a2'), ((5, 30, 42, 44), 'c6cda8'), ((5, 47, 42, 54), 'd9a58a'))]; d.ellipse((21, 24, 26, 29), rgb('c0392b')); prop('mall_map', 'Mall Map', [el(1, 2, 6, 15, 30, 9, 'c:dark', north='mapface'), el(4, 0, 4, 12, 2, 11, 'c:dark')], 7, (1, 0, 5, 15, 16, 10))
im, d = tex('blankface', 192, 32, rgb('cfc8ba')); d.rectangle((0, 0, 191, 31), None, rgb('9d9586'), 2); [d.rectangle((40 + i * 22, 10, 54 + i * 22, 22), rgb('bfb7a7')) for i in range(5)]; prop('store_blank', 'Sign, Taken Down', [el(-16, 3, 14, 32, 13, 15.6, 'c:grey', north='blankface')], box=(0, 3, 13, 16, 13, 16)); prop('hoarding_top', 'Hoarding, Plain', [el(0, 0, 6, 16, 16, 8, 'panel_cream')], box=(0, 0, 6, 16, 16, 8))
RISE = dict(box=(0, 0, 0, 16, 16, 8), more=((0, 0, 8, 16, 8, 16),))
for k, l, r in (('escalator', 1, 0), ('escalator_r', 0, 1)): # (two abreast, a glass side and a black handrail to each)
    prop(k, 'Escalator' + (', Right' if r else ''), [e for z, y in ((8, 8), (0, 16)) for e in (el(0, 0, z, 16, y, z + 8, 'c:midgrey', up='shutter', north='shutter', south='shutter'), el(0, y - .6, z + 7.4, 16, y + .1, z + 8.1, 'c:yellow'))] + [q for x, on in ((-.4, l), (14.6, r)) if on for q in (dict(el(x, 2, -3.4, x + 1.8, 13, 19.4, 'c:grey'), r=(45, (8, 7.5, 8))), dict(el(x + .5, 13, -3.4, x + 1.3, 23, 19.4, None, east='clear', west='clear'), r=(45, (8, 18, 8))), dict(el(x - .2, 23, -3.4, x + 2, 25, 19.4, 'c:ink'), r=(45, (8, 24, 8))))], **RISE)
prop('till', 'Till', [el(3, 0, 5, 13, 3, 13, 'c:dark'), el(4, 3, 9, 12, 10, 11, 'c:ink', south='tvface'), el(6, 3, 6, 10, 6, 7, 'c:grey')], box=(3, 0, 5, 13, 10, 13)); prop('trays', 'Trays', [el(1, i * 1.3, 2, 15, i * 1.3 + 1, 13, 'c:brown' if i % 2 else 'c:wood') for i in range(6)], box=(1, 0, 2, 15, 8, 13)); prop('hood', 'Cooker Hood', [el(0, 0, 3, 16, 6, 16, 'c:grey'), el(3, 6, 6, 13, 16, 16, 'metal_grey')], box=(0, 0, 3, 16, 16, 16))
for k, q in dict(ramen=[(3, 'c:cream', 'c:orange'), (10, 'c:deepred', 'c:yellow')], tako=[(3, 'c:wood', 'c:brown'), (10, 'c:wood', 'c:brown')], curry=[(3, 'c:white', 'c:wood'), (10, 'c:white', 'c:clay')], burger=[(3, 'c:deepred', 'c:wood'), (10, 'c:white', 'c:yellow')], crepe=[(3, 'c:cream', 'c:pink'), (10, 'c:pink', 'c:cream')]).items(): prop('food_' + k, 'Plates of Food', [e for x, dish, top in q for e in (el(x, 0, 4, x + 5, 2.4, 9, dish), el(x + .6, 2.4, 4.6, x + 4.4, 3.6, 8.4, top), el(x + 1.4, 3.6, 5.6, x + 3, 4.2, 7, 'c:leaf'))] + [el(0, 8, 2, 16, 9, 12, None, up='clear', down='clear'), el(0, 0, 2, .6, 9, 12, 'c:chrome'), el(15.4, 0, 2, 16, 9, 12, 'c:chrome')], box=(0, 0, 2, 16, 9, 12))
# ---- the works'
sheet_c = rgb('c9c8c0'); im, d = tex('metal_white', bg=sheet_c); [(d.line((x, 0, x, 31), lite(sheet_c, .4)), d.line((x + 3, 0, x + 3, 31), dark(sheet_c, .25))) for x in range(0, 32, 8)]; d.line((0, 31, 31, 31), rgb('8f8a80')); [d.line((x, 20 + int(8 * H(x, 3)), x, 31), rgb('a5704c')) for x in (5, 13, 22)]; cube('metal_white', 'Tank Plate')
for k in ('metal_grey', 'metal_rust'): BLOCKS[k]['shapes'] = True
prop('lathe', 'Lathe', [el(-6, 0, 4, 22, 7, 14, 'c:green'), el(-6, 7, 5, 22, 9, 13, 'c:midgrey'), el(-6, 9, 4, 2, 17, 14, 'c:green'), el(2, 11, 7.4, 16, 12.4, 8.8, 'c:chrome'), el(15, 9, 6, 20, 14, 12, 'c:grey'), el(7, 9, 3, 11, 13, 7, 'c:midgrey'), el(-4, 13, 3.6, 0, 16, 4, 'c:ink')], box=(0, 0, 3, 16, 16, 14)); prop('press', 'Drill Press', [el(2, 0, 2, 14, 2, 16, 'c:dark'), el(6.4, 2, 11, 9.6, 30, 14, 'c:chrome'), el(3, 11, 3, 13, 13, 12, 'c:midgrey'), el(4, 21, 2, 12, 29, 15, 'c:navy'), el(7.2, 14, 5.4, 8.8, 21, 7, 'c:chrome'), el(12, 23, 6, 16, 24, 7, 'c:ink')], box=(2, 0, 2, 14, 16, 16))
prop('pallet', 'Pallet', [el(0, 3, z, 16, 4, z + 3.4, 'c:wood') for z in (0, 4.2, 8.4, 12.6)] + [el(x, 0, 0, x + 2, 3, 16, 'c:brown') for x in (0, 7, 14)], box=(0, 0, 0, 16, 4, 16)); im, d = tex('cardboard', bg=rgb('b98f62')); d.rectangle((14, 0, 17, 31), rgb('cfae80')); d.rectangle((3, 20, 10, 27), None, rgb('7a5a3c')); d.line((0, 31, 31, 31), rgb('8a6644')); d.line((0, 0, 31, 0), rgb('d2ab7c')); prop('pallet_load', 'Loaded Pallet', [el(0, 3, 0, 16, 4, 16, 'c:wood')] + [el(x, 0, 0, x + 2, 3, 16, 'c:brown') for x in (0, 7, 14)] + [el(.5, 4, .5, 8, 11, 8, 'cardboard'), el(8.2, 4, .8, 15.6, 10, 8, 'cardboard'), el(.6, 4, 8.3, 7.6, 10.4, 15.6, 'cardboard'), el(8, 4, 8.2, 15.4, 12, 15.5, 'cardboard'), el(1, 11, 1, 7.4, 16, 7.4, 'cardboard')], box=(0, 0, 0, 16, 16, 16))
prop('spool', 'Cable Drum', [q for z in (1, 13) for q in (el(0, 3, z, 16, 13, z + 2, 'c:wood'), el(3, 0, z, 13, 16, z + 2, 'c:wood'), el(1.4, 1.4, z + .1, 14.6, 14.6, z + 1.9, 'c:brown'))] + [el(3, 3, 3, 13, 13, 13, 'c:ink')], box=(0, 0, 1, 16, 16, 15))
# ---- alleys: what's kept there, and what you climb
prop('skip', 'Dumpster', [el(0, 1.5, 1, 16, 13, 15, 'metal_blue'), el(-.6, 13, .4, 16.6, 15.4, 15.6, 'c:dark'), el(1, 0, 3, 3, 1.5, 5, 'c:ink'), el(13, 0, 11, 15, 1.5, 13, 'c:ink')], box=(0, 0, 1, 16, 16, 15)); prop('ledge', 'Steel Ledge', [el(0, 13, 0, 16, 16, 16, 'girder'), el(1, 6, 13, 3, 13, 16, 'c:midgrey'), el(13, 6, 13, 15, 13, 16, 'c:midgrey')], box=(0, 13, 0, 16, 16, 16)); prop('unit', 'Outdoor Unit on Brackets', [el(.5, 2, 3, 15.5, 16, 15, 'c:white', north='acfan'), el(1, 0, 2, 3, 2, 16, 'c:dark'), el(13, 0, 2, 15, 2, 16, 'c:dark')], box=(0, 2, 3, 16, 16, 16)); prop('duct_run', 'Duct Run', [el(0, 5, 3, 16, 16, 16, 'metal_grey'), el(7, 4.4, 2.4, 9, 16, 16, 'c:grey')], box=(0, 5, 3, 16, 16, 16))
prop('grate', 'Steel Grating', [el(0, 13, 0, 16, 16, 16, 'c:midgrey', up='gridface', down='gridface')], box=(0, 13, 0, 16, 16, 16)); im, d = tex('gridface', bg=rgb('4c515c')); [(d.line((x, 0, x, 31), rgb('9aa0ab')), d.line((0, x, 31, x), rgb('858b96'))) for x in range(0, 32, 4)]
prop('timber_steel', 'Steel Post', [el(6.5, 0, 6.5, 9.5, 16, 9.5, 'c:midgrey')], box=(6, 0, 6, 10, 16, 10)); prop('walllamp', 'Wall Lamp', [el(6, 6, 12, 10, 10, 16, 'c:dark'), el(4, 8, 4, 12, 10, 13, 'c:dark', down='c:glow')], 14, (4, 6, 4, 12, 10, 16))
stairway = lambda tread, side, rail, l=True, r=True: [e for z, y in ((8, 8), (0, 16)) for e in (el(0, y - 1.6, z - 1, 16, y, z + 8, tread, up='gridface', down='gridface'), el(0, y - 1.7, z - 1.2, 16, y + .1, z - .2, 'c:yellow'))] + [q for x, on in ((-.3, l), (15.1, r)) if on for q in (
    dict(el(x, 3.4, -3.4, x + 1.2, 8.6, 19.4, side), r=(45, (8, 6, 8))), dict(el(x, 21.6, -3.4, x + 1.2, 23.2, 19.4, rail), r=(45, (8, 22.4, 8))), dict(el(x + .2, 14, -3.4, x + 1, 14.9, 19.4, rail), r=(45, (8, 14.4, 8))), el(x + .1, 7, 11.5, x + 1.1, 19, 12.5, rail), el(x + .1, 15, 3.5, x + 1.1, 27, 4.5, rail))]
[prop('grate_step' + k, 'Steel Steps' + t, stairway('c:midgrey', 'c:dark', 'c:midgrey', l, r), **RISE) for k, t, l, r in (('', '', True, True), ('_l', ', Left Side', True, False), ('_r', ', Right Side', False, True), ('_m', ', Middle', False, False))] # (a stringer and a handrail each side, running on unbroken from step to step; a flight wider than one: _l, then _m, then _r, left to right as you climb)
side_rail = [el(0, 13.4, 14.2, 16, 15, 15.6, 'c:midgrey'), el(0, 6.4, 14.5, 16, 7.3, 15.3, 'c:midgrey'), el(0, 0, 14, 16, 1.6, 15.8, 'c:dark')] + [el(x, 0, 14.4, x + 1, 14, 15.4, 'c:midgrey') for x in (0, 7.5, 15)]
turn_e = lambda es: [el(e['a'][2], e['a'][1], e['a'][0], e['b'][2], e['b'][1], e['b'][0], e['t']) for e in es]
prop('rail_steel', 'Steel Rail', side_rail, box=(0, 0, 14, 16, 16, 16), edge=True); prop('rail_steel_corner', 'Steel Rail, Corner', side_rail + turn_e(side_rail), box=(0, 0, 14, 16, 16, 16), more=((14, 0, 0, 16, 16, 16),), edge=True)
prop('post_steel', 'Steel Post, against a Landing', [el(6, 0, 0, 10, 16, 3, 'c:dark')], box=(6, 0, 0, 10, 16, 3)); prop('trash', 'Rubbish Bags', [el(1, 0, 4, 9, 7, 12, 'c:cream'), el(8, 0, 2, 15, 6, 9, 'c:grey'), el(6, 0, 9, 14, 8, 15, 'c:cream'), el(4, 7, 7, 6, 9, 9, 'c:cream'), el(9.4, 8, 11.4, 11, 10, 13, 'c:cream')], box=(1, 0, 2, 15, 8, 15))
# ---- the mall
im, d = tex('mall_all', 384, 64, rgb('efe9dc')); d.rectangle((0, 58, 383, 63), rgb('b86a4b')); d.ellipse((12, 8, 56, 52), rgb('c9824f')); d.ellipse((24, 14, 56, 46), rgb('efe9dc')); words(d, 'ヒナタモール', (70, 6, 290, 54), rgb('4a3a34')); words(d, 'HINATA', (300, 18, 376, 42), rgb('8a6a55'))
for i in range(3): TEX[f'mall_{i}'] = im.crop((i * 128, 0, i * 128 + 128, 64)); prop(f'mall_{i}', 'Mall Name', [el(-8, 0, 12, 24, 16, 15, 'c:white', north=f'mall_{2 - i}')], 11, (0, 0, 12, 16, 16, 15))
del TEX['mall_all']
for k, t, bg, fg, dish in (('ramen', '麺や ひのき', '8a3a2c', 'fff0cf', 'e0a860'), ('tako', 'たこ焼き まる', 'b5502f', 'fff3d6', 'a86434'), ('curry', 'カレーの森', '5a5a34', 'f6e6b0', '9a5f2a'), ('burger', 'BURGER 85', '34404f', 'ffd98a', 'c08248'), ('crepe', 'クレープ花', 'b77f86', 'fff6ee', 'ecd2a6')):
    im, d = tex('stall_' + k, 192, 64, rgb(bg)); d.rectangle((0, 0, 191, 63), None, dark(rgb(bg), .35), 3); words(d, t, (8, 8, 184, 32), rgb(fg)); d.rectangle((6, 36, 185, 58), lite(rgb(bg), .72))
    for i in range(6): x = 14 + i * 30; d.ellipse((x, 39, x + 16, 54), rgb('f5efe2'), rgb('8a8078')); d.ellipse((x + 3, 42, x + 13, 51), mix(rgb(dish), rgb('7a4a30'), H(i, 5) * .5)); d.line((x + 19, 46, x + 25, 46), rgb('5a4a44'), 2)
    prop('stall_' + k, t + ' Menu', [el(-16, 1, 12, 32, 15, 15, 'c:dark', north='stall_' + k)], 12, (0, 1, 12, 16, 15, 15))
for k, t, bg, fg in (('sora', 'SORA THREADS', '2f3a44', 'f2ede2'), ('roku', '六 ROKU 靴', 'd8d0c0', '6b2f2a')): im, d = tex('store_' + k, 192, 48, rgb(bg)); words(d, t, (14, 8, 178, 40), rgb(fg)); prop('store_' + k, t + ' Sign', [el(-16, 2, 13, 32, 14, 15, 'c:dark', north='store_' + k)], 11, (0, 2, 13, 16, 14, 15))
im, d = tex('hoarding', 64, 64, rgb('e4e0d6')); d.rectangle((0, 50, 63, 63), rgb('c2b79f')); [d.polygon([(x, 63), (x + 8, 50), (x + 14, 50), (x + 6, 63)], rgb('8a8274')) for x in range(-8, 64, 16)]; d.line((63, 0, 63, 63), rgb('b5afa2')); im, d = tex('hoarding_note', 64, 64); im.paste(TEX['hoarding']); words(d, '改装中', (8, 8, 56, 26), rgb('4a4540')); words(d, 'OPEN SOON', (8, 30, 56, 42), rgb('9a5b3c'))
for k, t in (('hoarding', 'Hoarding'), ('hoarding_note', 'Hoarding, Notice')): prop(k, t, [el(0, 0, 6, 16, 16, 8, 'c:grey', north=k)], box=(0, 0, 6, 16, 16, 8))
prop('court_table', 'Food Court Table', [el(-3, 11, -3, 19, 12.4, 19, 'c:cream'), el(7, 1, 7, 9, 11, 9, 'c:dark'), el(4, 0, 4, 12, 1, 12, 'c:dark')], box=(0, 0, 0, 16, 12, 16)); prop('court_table_set', 'Food Court Table, Laid', [el(-3, 11, -3, 19, 12.4, 19, 'c:cream'), el(7, 1, 7, 9, 11, 9, 'c:dark'), el(4, 0, 4, 12, 1, 12, 'c:dark'), el(-1, 12.4, 2, 7, 13, 12, 'c:brown'), el(1, 13, 5, 5, 15, 9, 'c:white', up='c:orange'), el(11, 12.4, 6, 13, 16, 8, 'c:red'), el(10, 12.4, 11, 16, 13, 16, 'c:brown')], box=(0, 0, 0, 16, 12, 16)); prop('court_chair', 'Food Court Chair', [el(3, 7, 3, 13, 8.2, 13, 'c:midgrey'), el(3, 8.2, 12, 13, 16, 13, 'c:midgrey'), el(4, 0, 4, 5, 7, 5, 'c:chrome'), el(11, 0, 4, 12, 7, 5, 'c:chrome'), el(4, 0, 11, 5, 7, 12, 'c:chrome'), el(11, 0, 11, 12, 7, 12, 'c:chrome')], box=(3, 0, 3, 13, 9, 13))
prop('mannequin', 'Mannequin', [el(4, 0, 4, 12, 1, 12, 'c:dark'), el(5, 1, 6.5, 7.6, 12, 9.5, 'c:navy'), el(8.4, 1, 6.5, 11, 12, 9.5, 'c:navy'), el(4.6, 12, 6, 11.4, 23, 10, 'c:deepleaf'), el(2.4, 14, 6.6, 4.6, 22.6, 9.4, 'c:deepleaf'), el(11.4, 14, 6.6, 13.6, 22.6, 9.4, 'c:deepleaf'), el(2.6, 11, 6.8, 4.4, 14, 9.2, 'c:cream'), el(11.6, 11, 6.8, 13.4, 14, 9.2, 'c:cream'), el(5.4, 23.4, 5.6, 10.6, 29, 10.4, 'c:cream')], box=(3, 0, 4, 13, 16, 12)); im, d = tex('clothes', 32, 32, (0, 0, 0, 0)); [(d.rectangle((x, 6, x + 4, 24 + int(5 * H(x))), rgb(['4a5a6c', '8c4a3c', 'd2c7ae', '5d6a50', '2f3038', 'a88a5e'][i])), d.line((x + 2, 2, x + 2, 6), rgb('9aa0a8'))) for i, x in enumerate(range(1, 31, 5))]
prop('clothes_rack', 'Clothes Rack', [el(0, 14.4, 7.5, 16, 15.2, 8.5, 'c:chrome'), el(0, 0, 7.4, 1, 15, 8.6, 'c:chrome'), el(15, 0, 7.4, 16, 15, 8.6, 'c:chrome')] + [el(.5, 1, z, 15.5, 15.4, z + .3, None, north='clothes', south='clothes') for z in (6, 8, 10)], box=(0, 0, 5, 16, 16, 11)); im, d = tex('shoewall', 32, 32, rgb('ded6c6')); [(d.rectangle((0, r * 16 + 13, 31, r * 16 + 14), rgb('8d8373')), [(d.rectangle((x, r * 16 + 8, x + 8, r * 16 + 12), rgb(c)), d.rectangle((x, r * 16 + 5, x + 3, r * 16 + 8), rgb(c)), d.line((x, r * 16 + 12, x + 8, r * 16 + 12), rgb('f6f2e8'))) for x, c in zip((1, 12, 22), (('8c3a34', '33404e', 'c9b48a'), ('4f6350', 'e8e2d4', '2b2b32'))[r])]) for r in (0, 1)]; prop('shoe_wall', 'Shoe Wall', [el(0, 0, 10, 16, 16, 16, 'c:cream', north='shoewall')], 4, (0, 0, 10, 16, 16, 16))
prop('rail_glass', 'Glass Rail', [el(0, 1, 7.6, 16, 14, 8.4, None, north='clear', south='clear'), el(0, 14, 6.8, 16, 15.6, 9.2, 'c:chrome'), el(0, 0, 6.8, 16, 1, 9.2, 'c:midgrey')], box=(0, 0, 6, 16, 16, 10)); prop('planter', 'Mall Planter', [el(0, 0, 0, 16, 9, 16, 'panel_cream', up='soil')] + bush(12, ['c:leaf', 'c:deepleaf'], 12, 7, 10)[:0] + [el(e['a'][0], e['a'][1] + 8, e['a'][2], e['b'][0], e['b'][1] + 8, e['b'][2], e['t']) for e in bush(12, ['c:leaf', 'c:deepleaf'], 12, 7, 11)], box=(0, 0, 0, 16, 12, 16)); prop('barrier', 'Folding Barrier', [el(0, 9, 7, 16, 13, 8.4, 'hazard'), el(0, 3, 7, 16, 6, 8.4, 'c:white'), el(1, 0, 5, 2.4, 14, 10.4, 'c:midgrey'), el(13.6, 0, 5, 15, 14, 10.4, 'c:midgrey')], box=(0, 0, 5, 16, 14, 10)); prop('bin', 'Tray Return', [el(1, 0, 3, 15, 15, 15, 'wood_amber'), el(3, 9, 2.8, 13, 13, 3, 'c:ink'), el(2, 15, 4, 14, 16, 14, 'c:cream')], box=(1, 0, 3, 15, 16, 15))
tiles('floor_mall', rgb('d9d0c0'), 32, 32, False, .05); cube('floor_mall', 'Mall Floor')
BLOCKS['upper'] = dict(kind='upper', title='Upper Half of a Door', light=0, els=[], box=(0, 0, 0, 16, 16, 16), wall=False)

# ---- the whole kit through one eye: colours you'd meet outdoors, worn a little, nothing shouting. (What's printed or lit keeps more of itself.)
def mottle(w, h, cell, seed):
    """Soft blotches that meet themselves at the edges."""
    a, b = max(1, w // cell), max(1, h // cell); g = np.array([[H(i, j, seed) for i in range(a)] for j in range(b)]); y, x = np.mgrid[0:h, 0:w]; fx, fy = x * a / w, y * b / h; x0, y0 = fx.astype(int), fy.astype(int); u, v = fx - x0, fy - y0; u, v = u * u * (3 - 2 * u), v * v * (3 - 2 * v)
    return (g[y0, x0] * (1 - u) + g[y0, (x0 + 1) % a] * u) * (1 - v) + (g[(y0 + 1) % b, x0] * (1 - u) + g[(y0 + 1) % b, (x0 + 1) % a] * u) * v - .5
NATURE = ('leaf_', 'turf', 'soil', 'rock', 'bark', 'gravel', 'ishigaki', 'flagstone', 'raked')
PRINTED = ('mall_', 'stall_', 'store_', 'hoarding', 'tvface', 'sign', 'board', 'screen', 'vend', 'goods', 'dojo_name', 'scroll', 'arch', 'poster', 'menu', 'noren')
SHIFT = dict(leaf_green=('6f8f4e', .55), leaf_deep=('4a6b4a', .5), leaf_sakura=('d9b9bf', .6), leaf_maple=('94583c', .78), leaf_pine=('3f5a4a', .5), turf=('72894f', .6), course_blue=('4a5870', .62), course_teal=('4d7268', .5), eave_blue=('465268', .55), wood_red=('8f4034', .55), wood_amber=('8a6a4c', .5), deck=('745543', .4), girder=('80604e', .62), metal_blue=('62788a', .5), metal_red=('8a4f42', .45), hazard=('8a7a48', .3))
def grade(name, im, seed):
    a = np.asarray(im).astype(float); c, al = a[..., :3], a[..., 3:]; h, w = c.shape[:2]; printed = name.startswith(PRINTED) or 'sign' in name; lum = lambda q: (q * (.3, .59, .11)).sum(-1, keepdims=True)
    sky = 1.2 if name.startswith('leaf_') and name.endswith('_up') else .7 if name.startswith('leaf_') and name.endswith('_dn') else 1; name = re.sub(r'^(leaf_\w+)_(up|dn)$', r'\1', name) # (a crown's one colour, lighter on top and darker beneath)
    if name in SHIFT: # (its own tone: the drawing stays, the paint changes)
        t, k = SHIFT[name]; t = np.array(rgb(t), float); l = lum(c); m = l / max(1, l.mean()); c = c * (1 - k) + np.clip(t * m, 0, 255) * k
    if not printed and name != 'palette' and 'glass' not in name:
        if min(h, w) >= 8: s = sum(np.roll(c, d, ax) for ax in (0, 1) for d in (1, -1)) / 4; c = c * .74 + s * .26
        c = c * (1 + .13 * mottle(w, h, 8, seed) + .07 * mottle(w, h, 3, seed + 1))[..., None]
    c = c * sky
    l = lum(c); sat = .82 if printed else .74 if name == 'palette' else .8 if name.startswith(NATURE) else .72
    c = l + (c - l) * sat; c = c * (1.0, .985, .955); c = np.where(c > 200, 200 + (c - 200) * .62, c) if not printed else c # (no pure white but what's lit)
    return Image.fromarray(np.concatenate([np.clip(c, 0, 255), al], -1).astype(np.uint8), 'RGBA')
# ---- strung and stood: `line` hangs or is strung (it gives, and can be swung on, climbed, walked along), `bar` is stiff. Drawn upright; set in a plan with 'x', 'y' or 'z' for the way it runs
def strung(name, title, els, stiff=False, light=0): BLOCKS[name] = dict(kind='bar' if stiff else 'line', title=title, light=light, els=els)
strung('chain_hoist', 'Hoist Chain', [el(7.2, y, 7.2 + (y // 2 % 2) * .4, 8.8, y + 1.8, 8.8 - (y // 2 % 2) * .4, 'c:midgrey') for y in range(0, 16, 2)]); strung('hook', 'Hoist Hook', [el(5, 10, 6, 11, 16, 10, 'c:yellow'), el(7, 5, 7, 9, 10, 9, 'c:dark'), el(4, 3, 7, 9, 5, 9, 'c:dark'), el(4, 5, 7, 6, 8, 9, 'c:dark')])
HELD = {'drain', 'pole', 'pole_ad', 'post_steel', 'timber_steel'} # (upright things climbed as a chain is, hand over hand, wherever they stand; add yours: HELD.add(name))
_OWN = set(TEX)
# ---- more of it, a file to a place (kits/NAME.py: everything above is there to be used; its names begin with its own). One that's broken is left out, and said
for _f in sorted((pathlib.Path(__file__).resolve().parent / 'kits').glob('*.py')):
    _g = dict(globals()); _had = set(BLOCKS), set(TEX)
    try: exec(compile(_f.read_text(encoding='utf8'), str(_f), 'exec'), _g); globals().update({_k: _g[_k] for _k in ('dabs', 'foliage', 'lump', 'crown', 'fronds', 'creeper')} if _f.name == '_foliage.py' else {}) # (its leaves are for all of them)
    except Exception as _e:
        import traceback; print(f'KIT {_f.name} IS BROKEN and left out:', ''.join(traceback.format_exception_only(type(_e), _e)).strip(), 'line', next((q.lineno for q in reversed(traceback.extract_tb(_e.__traceback__)) if q.filename == str(_f)), '?'))
        for _k in set(BLOCKS) - _had[0]: del BLOCKS[_k]
        for _k in set(TEX) - _had[1]: del TEX[_k]
# a post in the line of a wall: the wall goes through, and it stands out of both sides (a bare post there lets the daylight in either side of it)
prop('wallpost_earth', 'Clay Wall, Post', [el(0, 0, 0, 16, 16, 16, 'old_earth'), el(4, 0, -1, 12, 16, 0, 'c:brown'), el(4, 0, 16, 12, 16, 17, 'c:brown')]); prop('wallpost_red', 'Red Wall, Post', [el(0, 0, 0, 16, 16, 16, 'wood_red'), el(4, 0, -1, 12, 16, 0, 'c:red'), el(4, 0, 16, 12, 16, 17, 'c:red')])
# ---- a block put against what it's near, or given the bracket, cord or foot that holds it to it (joins.py finds which; mends/PLACE.json lists them)
# (pots, boxes and vines have the same leaves as the trees)
for _k in ('plant_1', 'plant_2', 'planter', 'line_vine', 'reeds'): BLOCKS[_k]['els'] = [dict(e, t={'c:leaf': 'leaf_bush', 'c:deepleaf': 'leaf_hedge'}.get(e['t'], e['t'])) for e in BLOCKS[_k]['els']]
MENDS = {}
def mend(k):
    """What MENDS says of k, made: moved so far (sixteenths), or a box more in the stuff of one it has."""
    if k in BLOCKS: return
    n, hows = MENDS[k]; b = dict(BLOCKS[n]); els = [dict(e) for e in b['els']]; box = b.get('box')
    for how in hows:
        if how[0] == 'move':
            v = [max(-16 - min(e['a'][i] for e in els), min(32 - max(e['b'][i] for e in els), how[1 + i])) for i in range(3)]; mv = lambda q: tuple(q[i] + v[i] for i in range(3))
            els = [dict(e, a=mv(e['a']), b=mv(e['b']), **({'r': (e['r'][0], mv(e['r'][1]))} if e.get('r') else {})) for e in els]; box = box and tuple(q + v[i % 3] for i, q in enumerate(box))
            if box and min(box[3 + i] - max(0, box[i]) for i in range(3)) <= 0: box = tuple(b['box'])
        else: e = els[min(how[7], len(els) - 1)]; els.append(dict(a=tuple(how[1:4]), b=tuple(how[4:7]), t=e['t'] or next((t for t in e['f'].values() if t), 'c:grey'), f={}))
    b.update(els=els, title=b['title'] + ', Fixed'); box and b.update(box=box); BLOCKS[k] = b; n in HELD and HELD.add(k)
for _f in sorted((pathlib.Path(__file__).resolve().parent / 'mends').glob('*.json')): MENDS.update(json.loads(_f.read_text(encoding='utf8')))
# ---- a ladder against a wall (_wall: on its brackets, off it by a boot's length) or beside something it's turned to (_by): Plan.ladders puts them in. As drawn, the wall is behind, to the south
LADDERS = {}
for _n in [n for n, b in BLOCKS.items() if re.search(r'_(ladder|ropeladder|centipede|fire_ladder)(_[xzew])?(_m[0-9a-f]{5})?$', n) and b['kind'] in ('bar', 'line')]:
    _b = BLOCKS[_n]; _es = [dict(e) for e in _b['els']]
    if re.search(r'_ladder_[xzew](_|$)', _n): _es = [dict(e, a=(e['a'][2], e['a'][1], e['a'][0]), b=(e['b'][2], e['b'][1], e['b'][0])) for e in _es]
    _rails = [e for e in _es if e['b'][1] - e['a'][1] > 15]; _z = max(e['b'][2] for e in _rails or _es); LADDERS[_n] = (_n + '_wall', _n + '_by')
    for _k, _to, _t in (('_wall', 13.4, ', on a Wall'), ('_by', 10, ', Turned')):
        _q = [dict(e, a=(*e['a'][:2], e['a'][2] + _to - _z), b=(*e['b'][:2], e['b'][2] + _to - _z)) for e in _es]
        if _k == '_wall': _q += [el((e['a'][0] + e['b'][0]) / 2 - .5, 7, _to - .3, (e['a'][0] + e['b'][0]) / 2 + .5, 8, 16, e['t']) for e in _rails]
        prop(_n + _k, _b['title'] + _t, _q, box=(max(0, min(e['a'][0] for e in _q)), 0, _to - 2, min(16, max(e['b'][0] for e in _q)), 16, _to)); HELD.add(_n + _k); BLOCKS[_n + _k]['even'] = True
HELD.update(n for n in BLOCKS if re.match(r'(borders_poleladder|station_ladder|neon_podladder)(_m[0-9a-f]{5})?$', n))
# ---- a tube run into another: the one it meets has an arm out to it (Plan.seal puts them in). The letters are the ways the arms go, with the tube stood upright
ARMS = ('bar_steel', 'bar_bamboo', 'office_pipe', 'office_pipe_hot', 'bar_red')
for _n in ARMS:
    if _n not in BLOCKS: continue
    _e = BLOCKS[_n]['els'][0]; _a, _b = _e['a'][0], _e['b'][0]
    for _m in range(1, 16):
        _w = [w for i, w in enumerate('nesw') if _m >> i & 1]
        BLOCKS[f'{_n}_{"".join(_w)}'] = dict(BLOCKS[_n], title=BLOCKS[_n]['title'] + ', Joined', els=BLOCKS[_n]['els'] + [el(_a - .4, _a - .8, _a - .4, _b + .4, _b + .8, _b + .4, _e['t'])] + [dict(n=el(_a, _a, 0, _b, _b, 8, _e['t']), e=el(8, _a, _a, 16, _b, _b, _e['t']), s=el(_a, _a, 8, _b, _b, 16, _e['t']), w=el(0, _a, _a, 8, _b, _b, _e['t']))[w] for w in _w])
# ---- a beam over a post, or run into the side of one: the two as one piece, so nothing's left open between them (Plan.seal puts them in)
JOINTS = {}
for _b, _ps in dict(timber_beam='timber pillar red_post festival_lac_post canal_pile forestarena_bridge_post borders_post_gate', neon_net_beam='neon_net_pole', festival_old_beam='festival_old_post', harbour_beam='harbour_column').items():
    for _p in _ps.split():
        if _p in BLOCKS and _b in BLOCKS:
            JOINTS[_p, _b] = _j = f'{_p}_{_b}'; BLOCKS[_j] = dict(BLOCKS[_b], title=BLOCKS[_p]['title'] + ' and Beam', els=BLOCKS[_p]['els'] + BLOCKS[_b]['els'], more=[BLOCKS[_p]['box']])
for _n, _k in BLOCKS.items(): # (thin things are lit evenly, or every block of a post is a band of its own)
    if _k['kind'] in ('line', 'bar') or _n in HELD or _n in JOINTS.values() or _k['kind'] == 'prop' and 'box' in _k and sum(b - a <= 12 for a, b in zip(_k['box'][:3], _k['box'][3:6])) >= 2 and 16 in (_k['box'][3] - _k['box'][0], _k['box'][4] - _k['box'][1]): _k['even'] = True
for i, n in enumerate(list(TEX)): TEX[n] = grade(n, TEX[n], i * 7 if n in _OWN else int(9999 * H(*map(ord, n))))
# (a wall or a lawn isn't one tile over and over: three tones of each, taken at random)
TONES = [k for k, b in BLOCKS.items() if b['kind'] == 'cube' and not b['light']]
def toned(n, i): return n if i == 0 else f'{n}__{i}'
for n in sorted({t for k in TONES for t in BLOCKS[k]['tex']}):
    for i, (k, warm) in enumerate(((.955, 1.012), (1.035, .99)), 1):
        a = np.asarray(TEX[n]).astype(float); v = .4 if n.startswith(('plaster', 'panel', 'tile', 'floor', 'concrete', 'paving', 'metal')) else 1; a[..., :3] *= (1 + (k * warm - 1) * v, 1 + (k - 1) * v, 1 + (k / warm - 1) * v); TEX[toned(n, i)] = Image.fromarray(np.clip(a, 0, 255).astype(np.uint8), 'RGBA')

def refs(t): return ('palette', PAL[t[2:]]) if t.startswith('c:') else (t, None)
TILED = set()
def uv(e, f, n, at):
    if at: return [at[0] / 4 + .05, at[1] / 4 + .05, at[0] / 4 + 1.95, at[1] / 4 + 1.95]
    if not TILED: TILED.update(t for b in BLOCKS.values() if 'tex' in b for t in b['tex']); TILED.update(t for t in TEX if t.startswith(('course_', 'eave_')) or t in ('awn', 'balface', 'clear', 'goods', 'soil')); TILED.difference_update({'crate'})
    if n not in TILED and not n.startswith('leaf_'): return [0, 0, 16, 16]
    (x0, y0, z0), (x1, y1, z1) = e['a'], e['b']
    r = {'north': (16 - x1, 16 - y1, 16 - x0, 16 - y0), 'south': (x0, 16 - y1, x1, 16 - y0), 'west': (z0, 16 - y1, z1, 16 - y0), 'east': (16 - z1, 16 - y1, 16 - z0, 16 - y0), 'up': (x0, z0, x1, z1), 'down': (x0, 16 - z1, x1, 16 - z0)}[f]
    if n.startswith('leaf_'): # (slid along to stay on the square, never squeezed: leaves are one size wherever they grow)
        du, dv = (max(0, -r[i]) - max(0, r[i + 2] - 16) for i in (0, 1)); r = (r[0] + du, r[1] + dv, r[2] + du, r[3] + dv)
    return [max(0, min(16, v)) for v in r]
MOVES = ('part', 'slide', 'auto', 'swing', 'garage')
LAMPS = ('c:glow', 'lamp_paper', 'akachochin', 'lamp_stone')
def model(b, part='els'):
    """Its elements as the game wants them."""
    used, out = {}, []
    for e in b[part]:
        assert all(-16 <= v <= 32 for v in e['a'] + e['b']), (b['title'], e['a'], e['b']) # (the game won't load it)
        fs = {}
        for f in ('down', 'up', 'north', 'south', 'west', 'east'):
            t = e['f'].get(f, e['t'])
            if not t: continue
            n, at = refs(t); used[n] = f'kata:block/{n}'; fs[f] = dict(texture='#' + n, uv=uv(e, f, n, at), **({'cullface': f if e['cull'] == 'own' else e['cull']} if e.get('cull') else {}))
        if not fs: continue # (nothing of it to be seen: the game won't load a box with no faces)
        if all(v['texture'].startswith('#leaf_') for v in fs.values()): out.append({'shade': False, 'from': list(e['a']), 'to': list(e['b']), 'faces': fs} | (dict(rotation=dict(angle=e['r'][0], axis='x', origin=list(e['r'][1]))) if e.get('r') else dict(rotation=dict(angle=e['ry'], axis='y', origin=[8, 8, 8])) if e.get('ry') else {})); continue # (lit the same whichever way it's turned)
        lit = any(v['uv'] and (e['f'].get(f, e['t']) or '') in LAMPS for f, v in fs.items())
        out.append(({'shade': False} if lit else {}) | {'from': list(e['a']), 'to': list(e['b']), 'faces': fs} | ({'rotation': dict(angle=e['r'][0], axis='x', origin=list(e['r'][1]))} if e.get('r') else dict(rotation=dict(angle=e['ry'], axis='y', origin=[8, 8, 8])) if e.get('ry') else {}))
    return dict(parent='minecraft:block/block', **({'ambientocclusion': False} if b.get('even') else {}), textures=dict(used, particle=next(iter(used.values()), 'kata:block/palette')), elements=out)
def write():
    for p in ('textures/block', 'models/block', 'models/item', 'blockstates'):
        shutil.rmtree(ASSETS / p, True); (ASSETS / p).mkdir(parents=True)
    for n, im in TEX.items():
        w, h = (max(16, -(-v // 16) * 16) for v in im.size) # (one odd size, and nothing in the game has a smaller picture of itself for far off: it all shimmers)
        if (w, h) != im.size: im = im.resize((w, h), Image.NEAREST)
        im.save(ASSETS / f'textures/block/{n}.png', optimize=True)
    def j(p, o): (ASSETS / f'{p}.json').write_text(json.dumps(o, default=lambda v: v.item(), separators=(',', ':')), encoding='utf8')
    (ASSETS / 'models/item/cash.json').write_text(json.dumps(dict(parent='minecraft:item/generated', textures=dict(layer0='kata:item/cash'))), encoding='utf8') # (the one thing that isn't a block)
    lang = {k: v for k, v in json.loads((ASSETS / 'lang/en_us.json').read_text(encoding='utf8')).items() if not k.startswith('block.kata.')}; rows = []
    turn = {'north': 0, 'east': 90, 'south': 180, 'west': 270}; j('models/block/nothing', dict(textures=dict(particle='kata:block/palette'))) # (what hangs is drawn swinging: see Hung)
    for n, b in BLOCKS.items():
        lang['block.kata.' + n] = b['title']; k = b['kind']; M = 'kata:block/' + n; rows.append(' '.join(map(str, [n, 'hold' if n in HELD else 'bag' if re.search(r'punchbag(_m\w+)?$', n) else k, b['light'], *(max(0, min(16, q)) for x in (b.get('box', ()), *b.get('more', ())) for q in x)])))
        if k in MOVES: j('models/block/' + n, model(b, 'frame')); j(f'models/block/{n}_leaf', model(b, 'leaf')); 'stile' in b and j(f'models/block/{n}_stile', model(b, 'stile'))
        elif k in ('prop', 'walk', 'upper', 'line', 'bar'): j('models/block/' + n, model(b)); [j(f'models/block/{n}__{i}', model(dict(b, els=q))) for i, q in enumerate(b.get('alts', ()), 1)]
        else:
            t = dict(zip(('top', 'bottom', 'side'), ('kata:block/' + x for x in b['tex']))); j('models/block/' + n, dict(parent='minecraft:block/cube_bottom_top', textures=t))
        j('models/item/' + n, dict(parent=M + '_leaf' if k in MOVES else M))
        if n in TONES:
            for i in (1, 2): j(f'models/block/{n}__{i}', dict(parent='minecraft:block/cube_bottom_top', textures={q: v + f'__{i}' for q, v in t.items()}))
            spin = (0, 90, 180, 270) if n in ('turf', 'soil', 'gravel', 'rock') else (0,)
            j('blockstates/' + n, dict(variants={'': [dict(model=toned(M, i), y=y) for i in range(3) for y in spin]}))
        elif k == 'line': j('blockstates/' + n, dict(variants={'axis=y,hang=false': dict(model=M), 'axis=y,hang=true': dict(model='kata:block/nothing'), 'axis=z': dict(model=M, x=90), 'axis=x': dict(model=M, x=90, y=90)}))
        elif k == 'bar': j('blockstates/' + n, dict(variants={'facing=up': dict(model=M), 'facing=down': dict(model=M, x=180), 'facing=north': dict(model=M, x=90), 'facing=south': dict(model=M, x=90, y=180), 'facing=east': dict(model=M, x=90, y=90), 'facing=west': dict(model=M, x=90, y=270)}))
        elif b.get('alts'): j('blockstates/' + n, dict(variants={f'facing={f}': [dict(model=toned(M, i), y=y) for i in range(len(b['alts']) + 1)] for f, y in turn.items()})) # (one of several, by where it stands)
        else: j('blockstates/' + n, dict(variants={f'facing={f}': dict(model=M, y=y) for f, y in turn.items()} if k in ('prop', 'walk', 'turn', *MOVES) else {'': dict(model=M)}))
        if b.get('shapes'):
            rows += [f'{n}_slab slab {n}', f'{n}_stairs stairs {n}']; lang[f'block.kata.{n}_slab'] = b['title'] + ' Slab'; lang[f'block.kata.{n}_stairs'] = b['title'] + ' Stairs'
            for s, p in (('_slab', 'slab'), ('_slab_top', 'slab_top'), ('_stairs', 'stairs'), ('_stairs_inner', 'inner_stairs'), ('_stairs_outer', 'outer_stairs')): j(f'models/block/{n}{s}', dict(parent='minecraft:block/' + p, textures=t))
            j(f'models/item/{n}_slab', dict(parent=M + '_slab')); j(f'models/item/{n}_stairs', dict(parent=M + '_stairs')); j(f'blockstates/{n}_slab', dict(variants={'type=bottom': dict(model=M + '_slab'), 'type=top': dict(model=M + '_slab_top'), 'type=double': dict(model=M)}))
            v = {}
            for f, y in (('east', 0), ('south', 90), ('west', 180), ('north', 270)):
                for h in ('bottom', 'top'):
                    for s, q, a in (('straight', '', 0), ('inner_right', '_inner', 0), ('inner_left', '_inner', -90), ('outer_right', '_outer', 0), ('outer_left', '_outer', -90)):
                        yy = (y + a + (90 if h == 'top' and s != 'straight' else 0)) % 360; o = dict(model=M + '_stairs' + q)
                        if h == 'top': o['x'] = 180
                        if yy: o['y'] = yy
                        if h == 'top' or yy: o['uvlock'] = True
                        v[f'facing={f},half={h},shape={s}'] = o
            j(f'blockstates/{n}_stairs', dict(variants=v))
    (ASSETS / 'lang/en_us.json').write_text(json.dumps(lang, ensure_ascii=False, indent=2) + '\n', encoding='utf8'); (RES / 'kata_city.txt').write_text('\n'.join(rows) + '\n', encoding='utf8')
    import plan; (RES / 'kata_seats.txt').write_text('\n'.join(f'{n} {h}' for n, (_, h) in sorted(plan.SEATS.items())) + '\ntoilet 0.52\n', encoding='utf8')
    (RES / 'city/index.txt').write_text('\n'.join(sorted(f.stem for f in (RES / 'city').glob('*.txt') if f.stem != 'index')) + '\n', encoding='utf8')
    print(len(rows), 'blocks,', len(TEX), 'textures')
for _k in list(MENDS): MENDS[_k][0] in BLOCKS and mend(_k)
if __name__ == '__main__': write()
