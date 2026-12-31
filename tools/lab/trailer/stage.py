"""Scenes set up on purpose, for a trailer: who stands where and what they do, recorded as a replay to film from any side.
python stage.py <scenes.txt>     makes <scenes>.mcpr beside it (on the lab's own server and client, started and closed by itself)
The file, a line each (# a note):
  scene wall -46 ground -84 90        a new one: its name, where in the town (x, height or ground, z: ground is the top of whatever's there, roofs too), and which way it faces (0 south, 90 west, 180 north, -90 east)
  actor Ren 0 0                       somebody in it: blocks to the right and forward of there; a third number turns them (0 as the scene faces, 180 back at it);
                                      then what they look like, in any order: bomber red spiky blond (the words are in HAIR, CLOTHES, COLOURS and DYES below)
  1.0 finisher wall Ren Goro          at that second: a finisher of that name, him on the other (skyline headcrack last_word thousand_palms eye_of_the_storm
                                      whirlwind moonfall heavens_gate flash_kick wall faceplant lariat)
  2.0 walk Ren 0 3                    to there, over the next second (walk Ren 0 3 2: over two)
  2.5 say kata cars                   any command; {Ren} is them
  long 5                              how long the scene is
In a shot list a staged moment has a name, so times never have to be looked up:  replay scenes.mcpr   then   shot wall-0.4 1.8 orbit  (its first finisher, or its start)"""
import json, math, os, pathlib, shutil, subprocess, sys, time
HERE = pathlib.Path(__file__).resolve().parent; sys.path[:0] = [str(HERE.parent), str(HERE)]
import lab, tape
IN = 'execute in kata_core:town '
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
def read(f):
    S = []
    for n, l in enumerate(pathlib.Path(f).read_text(encoding='utf8').splitlines(), 1):
        q = l.split('#')[0].split()
        if not q: continue
        try:
            if q[0] == 'scene': S.append(dict(name=q[1], at=(float(q[2]), None if q[3] == 'ground' else float(q[3]), float(q[4])), yaw=float(q[5]) if len(q) > 5 else 0., actors={}, do=[], long=4.))
            elif q[0] == 'actor': S[-1]['actors'][q[1]] = (float(q[2]), float(q[3]), float(q[4]) if len(q) > 4 else 0., look(q[5:], len(S[-1]['actors'])))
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
    S = read(f); say = lab.say; mine = serve(); rec = lab.LAB / 'LabA/replay_recordings'; was = set(rec.glob('*.mcpr')); out = lab.LAB / 'server/out.log'; joined = lambda: out.read_text(errors='ignore').count('LabA joined'); n = joined(); (HERE / '.open').unlink(missing_ok=True); client()
    t = time.time()
    while joined() == n:
        if time.time() - t > 100: sys.exit("the lab's client never got in: is its server up?")
        time.sleep(.5)
    time.sleep(5); say('gamemode spectator LabA'); said = []
    for s in S:
        x, y, z = s['at']; say(IN + f'run tp LabA {x} {110 if y is None else y + 7} {z} {s["yaw"]} 60'); time.sleep(3.5); say(over(x, y, z, 'tp LabA', 7)); gone(say, s['actors']); time.sleep(1.5); tag = {a: f'st_{s["name"]}_{a}' for a in s['actors']}; who = lambda a: f'@e[tag={tag[a]},limit=1]'; turn = {}
        for a, (r, w, face, looks) in s['actors'].items():
            px, py, pz = spot(s, r, w); turn[a] = s['yaw'] + face; say(over(px, py, pz, 'summon kata_core:dummy') + f' {{Tags:["staged","{tag[a]}"],CustomName:\'"{a}"\',Look:{looks},Respawn:0b,Rotation:[{turn[a]}f,0f]}}')
        time.sleep(3.2); t0 = time.time(); todo = []; said.append((s['name'], [d[1] for _, d in sorted(s['do'], key=lambda q: q[0]) if d[0] == 'finisher']))
        for at, d in s['do']:
            if d[0] == 'finisher': todo.append((at, f'execute as {who(d[2])} at @s run kata finisher {d[1]} {who(d[3])}'))
            elif d[0] == 'walk':
                long = float(d[4]) if len(d) > 4 else 1.; ax, _, az = spot(s, *s['actors'][d[1]][:2]); bx, by, bz = spot(s, float(d[2]), float(d[3])); steps = max(1, int(long * 20)); s['actors'][d[1]] = (float(d[2]), float(d[3]), 0, 0)
                todo += [(at + i / 20, over(ax + (bx - ax) * i / steps, by, az + (bz - az) * i / steps, f'tp {who(d[1])}')) for i in range(1, steps + 1)]
            elif d[0] == 'say':
                c = ' '.join(d[1:])
                for a in tag: c = c.replace('{' + a + '}', who(a))
                todo.append((at, c))
            else: sys.exit('nobody knows how to ' + d[0])
        for at, c in sorted(todo): time.sleep(max(0, at - (time.time() - t0))); say(c)
        time.sleep(max(0, s['long'] - (time.time() - t0))); gone(say, s['actors']); time.sleep(1.2)
    say('kick LabA'); t = time.time()
    while not (new := set(rec.glob('*.mcpr')) - was):
        if time.time() - t > 60: sys.exit('no recording came of it')
        time.sleep(.5)
    time.sleep(3); to = pathlib.Path(f).with_suffix('.mcpr'); shutil.copy2(new.pop(), to); client(stop=True); mine and say('stop'); T = tape.Tape(to); fin = [t for t, k, *_ in T.events if k == 'finisher']; marks = {}; i = 0
    for name, ds in said:
        for d in ds:
            if i < len(fin): marks.setdefault(name, fin[i] / 1000); marks[name + '.' + d] = fin[i] / 1000; i += 1
    to.with_suffix('.json').write_text(json.dumps(marks, indent=1)); print(to, marks, f'({len(fin)} finishers seen of {sum(len(d) for _, d in said)})')
if __name__ == '__main__': run(sys.argv[1])
