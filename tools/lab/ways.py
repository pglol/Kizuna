"""Films ways of moving, the camera running alongside: python ways.py <run> <way> [way ...]   (python ways.py list)
Out: runs/<run>/<way>.png, frames from the other player's screen, and the biggest jumps of any joint from frame to frame."""
import json, sys
import cv2, numpy as np
import lab, session
say = session.say
PACK = lab.LAB / 'server/world/datapacks/lab'

def pack():
    """The camera goes where LabA goes, on every tick (and a display glides between them)."""
    f = PACK / 'data/lab/function/cam.mcfunction'; f.parent.mkdir(parents=True, exist_ok=True)
    f.write_text('execute as @e[tag=cam,tag=!far] at LabA run tp @s ~-2 ~1.1 ~0.6 -90 4\nexecute as @e[tag=cam,tag=far] at LabA run tp @s ~-6 ~1.6 ~0.4 -90 6\nexecute as @e[tag=cam,tag=far] at @e[tag=npc,limit=1] run tp @s ~-6 ~1.6 ~0.4 -90 6\n')
    t = PACK / 'data/minecraft/tags/function/tick.json'; t.parent.mkdir(parents=True, exist_ok=True)
    t.write_text('{"values":["lab:cam"]}'); (PACK / 'pack.mcmeta').write_text('{"pack":{"pack_format":48,"description":"lab"}}')
    say('reload', 'datapack enable "file/lab"')

def lane(*boxes):
    """A clean lane, then boxes of (z from, z to, height from the floor, thickness down) on it."""
    say('fill -1 -60 -4 3 -44 60 air')
    for b in boxes:
        if isinstance(b, str): say(b); continue
        z0, z1, top, *low = b; say(f'fill 0 {-60 + (low[0] if low else 0)} {z0} 2 {-61 + top} {z1} minecraft:light_gray_concrete')
def at(z=0.5, y=0, yaw=0): say(f'tp LabA 0.5 {-60 + y} {z} {yaw} 0')

def gaits(a):
    a.down('w'); a.wait(1.3); a.up('w'); a.wait(0.5)
    a.tap('w', s=0.05, then=0.06); a.down('w'); a.wait(1.3); a.up('w'); a.wait(0.5)
    a.down('shift', 'w'); a.wait(2.0); a.up('w', 'shift'); a.wait(0.9)
def sides(a):
    for k in 'ads': a.down(k); a.wait(0.8); a.up(k); a.wait(0.35)
    a.down('w'); a.wait(0.4); a.down('d'); a.wait(0.6); a.up('w', 'd'); a.wait(0.4)
def strafe(a):
    """Side to side facing the camera, free and then locked on to someone (across the picture)."""
    at(0.5, 0, 90); a.wait(0.4)
    for k in ('a', 'd'): a.down(k); a.wait(1.1); a.up(k); a.wait(0.4)
    say('summon husk -3.4 -60 0.5 {NoAI:1b,Silent:1b,Tags:["mark"]}'); a.wait(0.4); a.tap('r', then=0.5)
    for k in ('a', 'd'): a.down(k); a.wait(1.1); a.up(k); a.wait(0.4)
    a.tap('r', then=0.2); say('kill @e[tag=mark]')
def dashes(a):
    """Locked on: each key tapped twice, then two diagonals, then a strike out of one."""
    say('summon husk 0.5 -60 5.5 {NoAI:1b,Silent:1b,Tags:["mark"]}'); a.wait(0.3); a.tap('r', then=0.5)
    def twice(k, *held):
        for h in held: a.down(h)
        a.tap(k, s=0.05, then=0.05); a.tap(k, s=0.06, then=0); [a.up(h) for h in held]; a.wait(0.62)
    for k in 'sswadwads': p = last(); twice(k); q = last(); print(f'dash {k}: {((q[0] - p[0]) ** 2 + (q[2] - p[2]) ** 2) ** .5:.1f} blocks')
    at(0.5); a.wait(0.4); twice('w', 'a'); twice('s', 'd')
    a.tap('w', s=0.05, then=0.05); a.tap('w', s=0.05, then=0.1); a.tap('left', then=1.0); a.tap('r', then=0.1); say('kill @e[tag=mark]')
def along(a):
    """Along a wall, off it to the open side; then to its end and off that."""
    for turn, pitch in ((32, -14), (0, -10)):
        at(0.5); a.wait(0.5); a.down('shift', 'w'); until(a, 5); p = last(); a.tap('space', s=0.06); a.wait(0.85); a.turn(turn, pitch, s=0.1); q = last(); print(f'wall: {q[2] - p[2]:.1f} along, {q[1] - p[1]:+.1f} up')
        a.tap('space', then=1.5); a.up('w', 'shift'); a.wait(0.5)
def kickoff(a):
    """The same, kicked off half way."""
    down(a, (1,))
def down(a, kicks=(0,)):
    """Over the edge of a tower looking down: down its face to the ground."""
    for kick in kicks:
        at(-1.5, 15); a.wait(0.6); a.turn(0, 48, s=0.1); a.down('shift', 'w'); until(a, 3.0)
        if kick: height(a, 9); a.turn(0, -40, s=0.05); a.tap('space', s=0.06)
        else: height(a, 0.6)
        a.wait(1.2); a.up('w', 'shift'); a.wait(0.5); print('down, ended at', [round(x, 1) for x in last()])
def chase(a):
    """A sparring partner after LabA: up a wall to get to them, then down off it (the camera on the partner)."""
    at(12.5, 13); a.wait(0.5); say('execute as LabA at LabA run kata spar 1 3'); a.wait(0.1)
    say(f'tp @e[type=kata_core:dummy,limit=1] 1.5 -60 2.5 0 0', 'tag @e[type=kata_core:dummy] add npc'); a.wait(5.5)
    say('tp LabA 0.5 -60 28 180 0'); a.wait(4); say('kata spar stop')
def jumped(a):
    """Three on one: LabA jumped, taking it, then dashing clear."""
    say('execute as LabA at LabA run kata spar 3 2'); a.wait(6.5)
    a.down('s'); a.wait(0.05); a.up('s'); a.wait(0.08); a.down('s'); a.wait(0.05); a.up('s'); a.wait(1.2); say('kata spar stop')
def turns(a):
    a.down('shift', 'w'); a.wait(0.9); a.turn(180, s=0.15); a.wait(0.9); a.turn(90, s=0.12); a.wait(0.5); a.turn(-90, s=0.12); a.wait(0.6); a.up('w', 'shift'); a.wait(0.7)
def jumps(a):
    a.tap('space', then=1.0); a.down('w'); a.wait(0.4); a.tap('space', then=0.9); a.up('w'); a.wait(0.3)
    a.down('shift', 'w'); a.wait(0.8); a.tap('space', then=1.0); a.tap('space', then=0.32); a.tap('space', then=1.2); a.up('w', 'shift'); a.wait(0.6)
    a.down('s'); a.wait(0.3); a.tap('space', then=0.8); a.up('s'); a.wait(0.3)
def low(a):
    a.tap('ctrl', then=0.5); a.down('w'); a.wait(0.9); a.up('w'); a.wait(0.2); a.tap('ctrl', then=0.5)
    a.down('shift', 'w'); a.wait(0.9); a.down('ctrl'); a.wait(0.8); a.up('ctrl'); a.wait(0.8); a.up('w', 'shift'); a.wait(0.4)
def hurdles(a):
    a.down('shift', 'w')
    for z in (8, 17, 27): until(a, z - 1.9); a.tap('space', s=0.06)
    a.wait(1.3); a.up('w', 'shift'); a.wait(0.4)
def climbs(a):
    for z in (6, 20, 36):
        at(z - 5); a.wait(0.5); a.down('shift', 'w'); until(a, z - 1.6); a.down('space'); a.wait(1.7); a.up('space', 'w', 'shift'); a.wait(0.5)
def drops(a):
    for z, y, catch in ((0, 3, 0), (10, 5, 0), (20, 5, 1), (30, 10, 1)):
        at(z + 0.5, y); a.wait(0.6); a.down('w'); until(a, z + 2.6)
        if catch: height(a, 1.7); a.down('ctrl'); a.wait(0.3); a.up('ctrl')
        a.wait(1.0); a.up('w'); a.wait(0.9)
def stops(a):
    for _ in range(2): a.down('shift', 'w'); a.wait(0.9); a.up('w', 'shift'); a.wait(0.8)
    at(20.5, 5); a.wait(0.6); a.down('w'); until(a, 22.6); a.up('w'); a.wait(1.5)
    at(30); a.wait(0.5); a.down('shift', 'w'); a.wait(1.6); a.up('w', 'shift'); a.wait(0.5)
def hangs(a):
    at(6.2); a.wait(0.5); a.down('w'); a.wait(0.15); a.up('w'); a.tap('space', then=1.2)
    for k in 'da': a.down(k); a.wait(0.9); a.up(k); a.wait(0.3)
    a.down('space'); a.wait(1.3); a.up('space'); a.wait(0.5)
def deep(a):
    a.down('shift', 'w')
    for z in (8, 18, 30): until(a, z - 1.9); a.tap('space', s=0.06)
    a.wait(1.5); a.up('w', 'shift'); a.wait(0.4)
def rails(a):
    a.down('shift', 'w'); until(a, 39); a.up('w', 'shift'); a.wait(0.5)
def moved(a, what, act, t=1.0):
    p = last(); act(); a.wait(t); q = last(); print(f'{what}: x {q[0] - p[0]:+.1f}  y {q[1] - p[1]:+.1f}  z {q[2] - p[2]:+.1f}')
def grab(a, z=6):
    for _ in range(3):
        at(z - 1.5); a.wait(0.7); a.down('w'); a.wait(0.08); a.tap('space', then=0.9)
        if last()[1] > -59.3: break
        a.up('w'); a.wait(0.3)
    a.wait(0.5); a.up('w'); a.wait(0.35)
def off(a, k, what):
    for x in k: a.down(x)
    moved(a, what, lambda: a.tap('space', s=0.06)); [a.up(x) for x in k]; a.wait(0.3)
def column(a):
    for k, what in (('a', 'chain, left'), ('d', 'chain, right'), ('s', 'chain, back'), ('w', 'chain, up'), ('', 'chain, no key')): grab(a); off(a, k, what)
def under(a):
    for _ in range(3):
        at(6.5); a.wait(0.7); a.tap('space', then=0.7)
        if last()[1] > -59.3: return
def upon(a):
    for wait in (0.5, 0):
        under(a); a.wait(wait); a.turn(0, -35); a.down('w'); moved(a, 'up onto it, 0.4 s', lambda: None, 0.4); moved(a, 'then 0.8 s', lambda: None, 0.8); a.up('w'); a.wait(0.4)
def spar(a):
    say('summon minecraft:husk 0.5 -56.9 7.7 {NoAI:1b,Silent:1b,Tags:["mark"],attributes:[{id:"minecraft:generic.max_health",base:500}],Health:500f,NoGravity:1b}')
    grab(a)
    for _ in range(4): a.tap('left', then=0.45)
    a.down('left'); a.wait(0.8); a.up('left'); a.wait(0.9); say('data get entity @e[tag=mark,limit=1] Health', 'kill @e[tag=mark]')
    a.tap('ctrl', then=0.6)
def hung(a):
    for k, what in (('', 'hanging, no key'), ('a', 'hanging, left'), ('d', 'hanging, right'), ('s', 'hanging, back'), ('w', 'hanging, forward')):
        under(a); off(a, k, what)
def tight(a):
    for k, what in (('w', 'rope, run and jump'), ('a', 'rope, left'), ('d', 'rope, right')):
        at(6.5, 3.8); a.wait(0.7); a.down('shift', 'w'); a.wait(0.7); a.up('w') if k != 'w' else None; off(a, k, what); a.up('w', 'shift')
def gaps(a):
    at(0.5, 3); a.wait(0.6); a.down('shift', 'w')
    for z in (6, 14, 23): until(a, z - 0.2); a.tap('space', s=0.08)
    a.wait(1.2); a.up('w', 'shift'); a.wait(0.6)

FAR = {'kickoff', 'jumped', 'chase', 'dashes', 'along', 'down'}
WAYS = {'jumped': (jumped, ()), 'chase': (chase, ((8, 18, 13),)), 'dashes': (dashes, ()), 'along': (along, ('fill 1 -60 4 3 -46 24 light_gray_concrete',)), 'down': (down, ((-4, 2, 15),)), 'kickoff': (kickoff, ((-4, 2, 15),)),
        'strafe': (strafe, ()), 'gaits': (gaits, ()), 'sides': (sides, ()), 'turns': (turns, ()), 'jumps': (jumps, ()), 'low': (low, ()), 'hurdles': (hurdles, ((8, 8, 1), (17, 18, 1), (27, 27, 1))),
        'climbs': (climbs, ((6, 9, 2), (20, 23, 3), (36, 39, 4))), 'drops': (drops, ((-1, 2, 3), (9, 12, 5), (19, 22, 5), (29, 32, 10))), 'deep': (deep, ((8, 9, 1), (18, 18, 1), (20, 20, 1), (30, 32, 1))), 'rails': (rails, ((8, 9, 1), (16, 16, 1), (18, 18, 1), (26, 27, 1), (34, 35, 1))),
        'column': (column, ('fill 0 -60 6 0 -50 6 minecraft:chain[axis=y]',)), 'hung': (hung, ('fill -1 -57 6 2 -57 6 minecraft:chain[axis=x]',)),
        'spar': (spar, ('fill 0 -60 6 0 -50 6 minecraft:chain[axis=y]',)), 'upon': (upon, ('fill -1 -57 6 2 -57 6 minecraft:chain[axis=x]',)), 'tight': (tight, ('fill 0 -57 4 0 -57 20 minecraft:chain[axis=z]',)), 'stops': (stops, ((19, 22, 5),)), 'hangs': (hangs, ((7, 10, 3),)),
        'gaps': (gaps, ((-1, 6, 3), (10, 14, 3), (19, 23, 3), (29, 36, 3)))}

def last():
    """Where LabA is now, off its own trace (written as it plays)."""
    f = sorted((lab.LAB / 'LabA/kata_trace').glob('trace_*.jsonl'))[-1]
    with f.open('rb') as h:
        h.seek(0, 2); h.seek(max(0, h.tell() - 60000)); ls = h.read().split(b'\n')[1:-1]
    for l in reversed(ls):
        if b'"name":"LabA"' in l.replace(b'": "', b'":"') and b'"pos"' in l:
            try: return json.loads(l)['pos']
            except ValueError: pass
    return [0, 0, -99]
def until(a, z, most=4):
    import time; end = time.perf_counter() + most
    while last()[2] < z and time.perf_counter() < end: a.wait(0.008)
def height(a, h, most=3):
    import time; end = time.perf_counter() + most
    while last()[1] > -60 + h and time.perf_counter() < end: a.wait(0.008)

def look(run, step=0.1):
    out = lab.LAB / 'runs' / run; m = json.loads((out / 'marks.json').read_text()); ms = m['marks'] + [['', m['end']]]
    c = cv2.VideoCapture(str(out / 'raw.mp4')); fps = c.get(5)
    for (d, t0), (_, t1) in zip(ms, ms[1:]):
        cells = []; t1 = min(t1, m['end']) - (2.6 if _ else 0)
        for t in np.arange(t0, t1, step):
            c.set(1, int(t * fps)); ok, f = c.read()
            if not ok: break
            h = f.shape[1] // 2; f = cv2.resize(f[60:640, h + 350:h + 930] if d in FAR else f[140:520, h + 390:h + 770], (190, 190), interpolation=cv2.INTER_AREA)
            cv2.putText(f, f'{t - t0:.1f}', (4, 14), 0, 0.42, (0, 0, 200), 1, cv2.LINE_AA); cells.append(f)
        while len(cells) % 10: cells.append(np.zeros((190, 190, 3), np.uint8))
        cv2.imwrite(str(out / f'{d}.png'), np.vstack([np.hstack(cells[i:i + 10]) for i in range(0, len(cells), 10)])); print(out / f'{d}.png', round(t1 - t0, 1), 's')

def jerks(run, most=9):
    """Joints that leap: how far one moves against the body from one frame to the next, more than the frames either side of it."""
    m = json.loads((lab.LAB / 'runs' / run / 'marks.json').read_text()); f = sorted((lab.LAB / 'LabB/kata_trace').glob('trace_*.jsonl'))[-1]
    zero, q = None, []
    for l in f.open(encoding='utf-8'):
        try: o = json.loads(l)
        except ValueError: continue
        if 'ms' in o and zero is None: zero = o['ms']
        if o.get('name') == 'LabA' and 'joints' in o: q.append(o)
    hits = []
    for a, b, e in zip(q, q[1:], q[2:]):
        for j in b['joints']:
            p, r, s = (np.array(x['joints'][j]) for x in (a, b, e)); dt, d2 = max(b['dt'], .008), max(e['dt'], .008)
            v, w = (r - p) / dt / 30, (s - r) / d2 / 30; g = np.linalg.norm(w - v)
            if g > most: hits.append((g, (b['ms'] - zero) / 1000 + m['trace'], j, b['parkour']['mode']))
    hits.sort(reverse=True); seen = []
    for g, t, j, k in hits:
        if any(abs(t - x) < 0.15 for x in seen): continue
        seen.append(t); d = [x for x in m['marks'] if x[1] <= t]
        if d and len(seen) < 16: print(f'{d[-1][0]:8} {t - d[-1][1]:5.2f}s {j:6} {g:4.0f} px  {k}')

if __name__ == '__main__':
    if sys.argv[1] == 'list': raise SystemExit(print(*WAYS))
    run, ws = sys.argv[1], sys.argv[2:]
    if ws and ws[0] == 'look': look(run, *(float(x) for x in ws[1:])); raise SystemExit()
    pack()
    for w in ws:
        f, boxes = WAYS[w]; session.DRILLS[w] = f; session.SOLO.add(w); session.BEFORE[w] = (lambda b, far: lambda: (lane(*b), say(f'tag @e[tag=cam] {far} far')))(boxes, 'add' if w in FAR else 'remove')
    session.main(run, ws); say('fill -1 -60 -4 3 -44 60 air', 'effect clear LabA', f'datapack disable "file/lab"'); look(run); jerks(run)
