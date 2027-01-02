"""Scenes set up on purpose, for a trailer: who stands where and what they do, recorded as a replay to film from any side.
python stage.py <scenes.txt>     makes <scenes>.mcpr beside it (on the lab's own server and client, started and closed by itself)
The file, a line each (# a note):
  scene wall -46 ground -84 90        a new one: its name, where in the town (x, height or ground, z: ground is the top of whatever's there, roofs too), and which way it faces (0 south, 90 west, 180 north, -90 east)
  world kata_core:tutorial            which world the scenes after it are in (the town, if nothing's said)
  actor Ren 0 0                       somebody in it: blocks to the right and forward of there; a third number turns them (0 as the scene faces, 180 back at it);
                                      then what they look like, in any order: bomber red spiky blond (the words are in HAIR, CLOTHES, COLOURS and DYES below), or look=<a number of Looks>, size=.9, as=<file> (a made character's json)
  1.0 finisher wall Ren Goro          at that second: a finisher of that name, him on the other (skyline headcrack last_word thousand_palms eye_of_the_storm
                                      whirlwind moonfall heavens_gate flash_kick wall faceplant lariat)
  1.2 hit Ren straight Goro .9        a blow, landing at that second (any move there is, by its id; how much is behind a heavy one)
  1.1 guard Goro Ren .4 1             up against him, for so long (0 low, 1 right, 2 left, 3 the knee)     1.1 dodge Goro Ren 2   (0 back, 1 under it, 2 left, 3 right; about .14 before the blow it's for)
  1.0 grab Ren Goro                   takes him in a hold (once more: into a drag, or let go)     1.5 hold Ren 0   in it: 0 a fist to the ribs, 1 a knee, 2 the held one's elbow back, 3 them pulling at it
  2.0 go Ren 0 3 .1                   on his way there, at so many blocks a tick (.1 a stroll, from .2 a run)     2.0 leap Ren 0 3
  2.0 fling Goro 0 1.1 .35            sent flying: which way (as the scene faces), how fast, how much of it up
  2.0 throw Goro 0 -8 2.3 0 1.1 .3 .8   through the air from the start: from there (right, forward, up), which way, how fast, how much of it up; gone so many seconds on
                                      (from out of the picture and out of it again: nobody's seen setting off, landing or getting up)
  2.4 drop Goro                       that was the end of him: he goes down as he is and stays there
  2.0 do Ren pockets                  phone, pockets, browse or nothing     2.0 calm Ren   done fighting     0 empty   nobody from the town about, from then on
  2.5 say kata cars                   any command; {Ren} is them
  long 5                              how long the scene is
In a shot list a staged moment has a name, so times never have to be looked up:  replay scenes.mcpr   then   shot wall-0.4 1.8 orbit  (its first finisher) or fight!+2.4 (its start, and so long after)"""
import json, math, os, pathlib, shutil, subprocess, sys, time
HERE = pathlib.Path(__file__).resolve().parent; sys.path[:0] = [str(HERE.parent), str(HERE)]
import lab, tape
WORLD = 'kata_core:town'; IN = 'execute in kata_core:town '
HAIR = 'short spiky long bob undercut shaved fringe swept'.split(); CLOTHES = 'gakuran open_gakuran blazer sailor suit blouse hoodie tee tracksuit overalls apron cardigan bomber gi dress'.split()
COLOURS = 'red blue green gold purple teal orange pink cream ink earth slate'.split(); DYES = {'black': 0, 'brown': 2, 'grey': 7}
def look(words, n):
    """(See Looks: the same number the town's people are drawn from.)"""
    hair, wear, colour, dye = [(1, 12, 0, 0), (4, 1, 1, 2), (7, 6, 3, 0), (2, 3, 4, 1)][n % 4]
    for w in words:
        if w in HAIR: hair = HAIR.index(w)
        elif w in CLOTHES: wear = CLOTHES.index(w)
        elif w in COLOURS: colour = COLOURS.index(w)
        elif w in DYES or w.startswith('dye'): dye = DYES[w] if w in DYES else int(w[3:])
        else: raise ValueError('nobody looks ' + w)
    return 1 << 30 | n % 3 | hair << 3 | dye << 6 | n % 4 << 10 | wear << 12 | colour << 16
DOES = dict(nothing=0, browse=6, phone=7, pockets=9)
def contact(move): return next(max(1, round(m['contact'] * 20)) for _, m in tape.moves() if m['id'] == move)
def read(f):
    global WORLD; S = []
    for n, l in enumerate(pathlib.Path(f).read_text(encoding='utf8').splitlines(), 1):
        q = l.split('#')[0].split()
        if not q: continue
        try:
            if q[0] == 'world': WORLD = q[1]
            elif q[0] == 'scene': S.append(dict(name=q[1], at=(float(q[2]), None if q[3] == 'ground' else float(q[3]), float(q[4])), yaw=float(q[5]) if len(q) > 5 else 0., world=WORLD, more={}, actors={}, do=[], long=4.))
            elif q[0] == 'actor': o = dict(x.split('=', 1) for x in q if '=' in x); q = [x for x in q if '=' not in x]; S[-1]['more'][q[1]] = o; S[-1]['actors'][q[1]] = (float(q[2]), float(q[3]), float(q[4]) if len(q) > 4 else 0., look(q[5:], len(S[-1]['actors'])))
            elif q[0] == 'long': S[-1]['long'] = float(q[1])
            else: S[-1]['do'].append((float(q[0]), q[1:]))
        except Exception as e: sys.exit(f'line {n}: {l}\n  {e}')
    return S
def spot(s, right, fwd):
    a = math.radians(s['yaw']); x, y, z = s['at']; return x - math.sin(a) * fwd - math.cos(a) * right, y, z + math.cos(a) * fwd - math.sin(a) * right
def over(x, y, z, do, up=0):
    """Something done at a spot there, or on top of whatever's there."""
    return IN + (f'positioned {x:.3f} 0 {z:.3f} positioned over motion_blocking_no_leaves run {do} ~ ~{up or ""} ~' if y is None else f'run {do} {x:.3f} {y + up} {z:.3f}')
def gone(say, names):
    """Whoever was on stage: gone, and not to come back (fighters get up again at their spot by themselves, with nothing left on them but their name)."""
    say('execute as @e[tag=staged] run kata act @s gone')
    for w in ['tag=staged'] + ['name=' + n for n in names]: say(f'execute as @e[type=kata_core:dummy,{w}] run data merge entity @s {{Respawn:0b}}'); say(f'kill @e[type=kata_core:dummy,{w}]')
def client(stop=False):
    f = lab.LAB / 'LabA/pid'
    if f.exists(): subprocess.run(['taskkill', '/PID', f.read_text(), '/F'], capture_output=True)
    if not stop: subprocess.Popen([sys.executable, str(HERE.parent / 'lab.py'), 'client', 'LabA', '60'], env=dict(os.environ, LAB_REPLAY='1', KATA_TOWN='1'), stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
def serve():
    """The lab's server, if it isn't up already."""
    import socket
    up = lambda: socket.socket().connect_ex(('127.0.0.1', lab.PORT)) == 0
    if up(): return False
    subprocess.Popen([sys.executable, str(HERE.parent / 'lab.py'), 'server'], env=dict(os.environ, KATA_TOWN='1'), stdout=open(lab.LAB / 'server/out.log', 'w'), stderr=subprocess.STDOUT); t = time.time()
    while not up():
        if time.time() - t > 120: sys.exit("the lab's server never came up")
        time.sleep(1)
    time.sleep(6); return True
def run(f):
    S = read(f); say = lab.say; mine = serve(); rec = lab.LAB / 'LabA/replay_recordings'; was = set(rec.glob('*.mcpr')); out = lab.LAB / 'server/out.log'; joined = lambda: out.read_text(errors='ignore').count('LabA joined'); n = joined(); say('gamerule doImmediateRespawn true'); (HERE / '.open').unlink(missing_ok=True); client()
    t = time.time()
    while joined() == n:
        if time.time() - t > 100: sys.exit("the lab's client never got in: is its server up?")
        time.sleep(.5)
    time.sleep(5); [say(q) for q in ('gamemode creative LabA', 'effect give LabA invisibility infinite 0 true', 'attribute LabA minecraft:generic.gravity base set 0')]; mark = []
    global IN
    for s in S:
        IN = f'execute in {s["world"]} '; x, y, z = s['at']; say(IN + f'run tp LabA {x} {110 if y is None else y + 16} {z} {s["yaw"]} 60'); time.sleep(3.5); say(over(x, y, z, 'tp LabA', 16)); gone(say, s['actors']); time.sleep(1.5); tag = {a: f'st_{s["name"]}_{a}' for a in s['actors']}; who = lambda a: f'@e[tag={tag[a]},limit=1]'; turn = {}
        for a, (r, w, face, looks) in s['actors'].items():
            px, py, pz = spot(s, r, w); turn[a] = s['yaw'] + face; say(over(px, py, pz, 'summon kata_core:dummy') + f' {{Tags:["staged","{tag[a]}"],CustomName:\'"{a}"\',Look:{s["more"][a].get("look", looks)},Respawn:0b,Acting:1b,Rotation:[{turn[a]}f,0f]}}')
        time.sleep(3.2); cues = [(0, f'execute as LabA at @s run playsound kata:stage.{s["name"]} master @s')]; there = lambda q: spot(s, float(q[0]), float(q[1]))
        def at_spot(q, c, end=''): x, y, z = there(q); return over(x, y, z, c) + end
        for a, o in s['more'].items():
            if 'size' in o: cues.append((0, f'attribute {who(a)} minecraft:generic.scale base set {o["size"]}'))
            if 'as' in o: cues.append((0, f'kata dress {who(a)} {(pathlib.Path(f).parent / o["as"]).read_text(encoding="utf8").strip()}'))
        for at, d in s['do']:
            t, w = round(at * 20), d[0]
            if w == 'finisher': c = f'execute as {who(d[2])} at @s run kata finisher {d[1]} {who(d[3])}'
            elif w == 'hit': t -= contact(d[2]); c = f'kata act {who(d[1])} strike {d[2]} {who(d[3])} {d[4] if len(d) > 4 else 1}'
            elif w == 'guard': c = f'kata act {who(d[1])} guard {who(d[2])} {round(float(d[3]) * 20)} {d[4] if len(d) > 4 else 1}'
            elif w == 'dodge': c = f'kata act {who(d[1])} dodge {who(d[2])} {d[3]}'
            elif w == 'grab': c = f'kata act {who(d[1])} grab {who(d[2])}'
            elif w == 'hold': c = f'kata act {who(d[1])} hold {d[2]}'
            elif w == 'go': c = at_spot(d[2:], f'kata act {who(d[1])} go', f' {d[4]}')
            elif w == 'leap': c = at_spot(d[2:], f'kata act {who(d[1])} leap')
            elif w == 'fling': c = f'execute rotated {s["yaw"] + float(d[2])} 0 run kata knock {who(d[1])} {d[3]} {d[4]}'
            elif w == 'throw':
                x, y, z = there(d[2:]); cues.append((max(0, t - 4), over(x, y, z, f'tp {who(d[1])}', float(d[4]) + .6))); cues.append((t + round(float(d[8]) * 20), f'kata act {who(d[1])} gone')); c = f'execute rotated {s["yaw"] + float(d[5])} 0 run kata knock {who(d[1])} {d[6]} {d[7]}'
            elif w == 'drop': c = f'kill {who(d[1])}'
            elif w == 'do': c = f'kata act {who(d[1])} doing {DOES[d[2]]}'
            elif w == 'empty': cues.append((t, 'kata street closed')); continue
            elif w == 'calm': c = f'kata act {who(d[1])} calm'
            elif w == 'say':
                c = ' '.join(d[1:])
                for a in tag: c = c.replace('{' + a + '}', who(a))
            else: sys.exit('nobody knows how to ' + w)
            cues.append((max(0, t), c))
        blows = sorted((at, d[1], d[2]) for at, d in s['do'] if d[0] == 'hit')
        for i, (at, a, m) in enumerate(blows):
            for b, a2, m2 in blows[:i]:
                if a2 == a and at - contact(m) / 20 < b - .001: print(f'  {a}: {m} at {at} has to begin before {m2} at {b} has landed: a quicker one, or later')
        say('kata cue clear')
        for t, c in cues: say(f'kata cue {t} {c}')
        say('kata cue go'); mark.append((s['name'], s['do'])); time.sleep(s['long']); gone(say, s['actors']); time.sleep(1.2)
    say('kata street open'); say('kick LabA'); t = time.time()
    while not (new := set(rec.glob('*.mcpr')) - was):
        if time.time() - t > 60: sys.exit('no recording came of it')
        time.sleep(.5)
    time.sleep(3); to = pathlib.Path(f).with_suffix('.mcpr'); shutil.copy2(new.pop(), to); client(stop=True); mine and say('stop'); told(to, mark)
def told(to, mark):
    """When everything on it happens, and which blows never landed."""
    T = tape.Tape(to); marks = {}
    if not any(len(q) > 20 for q in T.track.values()): sys.exit('nobody is on that recording: was LabA alive?')
    for name, do in mark:
        t0 = next(t for t, k, e, _ in T.events if k == 'scene' and e == name)
        marks[name + '!'] = t0 / 1000; fin = [(at, d) for at, d in do if d[0] == 'finisher']
        for at, d in fin: marks.setdefault(name, t0 / 1000 + at); marks[name + '.' + d[1]] = t0 / 1000 + at
        want = [at for at, d in do if d[0] == 'hit' and not any(0 < q - at < .3 and e[0] == 'dodge' for q, e in do)]; got = [(t - t0) / 1000 for t, k, *_ in T.events if k == tape.HIT and t0 <= t]
        print(name, 'blows that came to nothing:', [w for w in want if not any(abs(g - w) < .13 for g in got)])
    to.with_suffix('.json').write_text(json.dumps(marks, indent=1)); print(to, marks)
if __name__ == '__main__': told(pathlib.Path(sys.argv[1]).with_suffix('.mcpr'), [(s['name'], s['do']) for s in read(sys.argv[1])]) if 'again' in sys.argv else run(sys.argv[1])
