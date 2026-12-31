"""Every kick thrown at somebody, and where the foot was when it landed, off LabA's own trace:  python kicks.py play | <trace.jsonl>
off: how far (degrees) the foot is out from the line to them, from the hips, at the moment it lands     out: how far it's gone towards them (model pixels, 16 a block)
best: when it does point at them, if it isn't then (seconds from the landing)"""
import collections, json, math, pathlib, sys, time
import lab
sys.path.insert(0, str(pathlib.Path(__file__).parent / 'trailer')); import tape
KICKS = [dict(m, id=n + ':' + m['id']) for n, m in tape.moves() if any(w in m['path'].lower() for w in ('kick', 'round', 'knee'))]; WHERE = lab.LAB / 'LabA/kata_trace'
def told(c): (WHERE / 'command').write_text(c); time.sleep(1)
def run():
    w = 'execute in kata_core:town run '; X, Y, Z = 6000, 151, 6800; say = lab.say
    say('gamemode spectator LabA'); say(w + f'tp LabA {X} {Y + 11} {Z - 11} 0 42'); time.sleep(4); say(w + f'fill {X - 22} {Y - 1} {Z - 10} {X + 22} {Y - 1} {Z + 14} kata:floor_shop'); time.sleep(.5); told('start')
    for r in range(2):
        for i in range(0, len(KICKS), 8):
            say('execute in kata_core:town run kill @e[tag=kik]'); lot = KICKS[i:i + 8]; time.sleep(.3)
            for j, m in enumerate(lot):
                for who, z, y in (('A', 0, 0), ('B', 2.2 if r == 0 else 1.5, 180)): say(w + f'summon kata_core:dummy {X - 14 + j * 4} {Y} {Z + z} {{Tags:["kik","k{who}{j}"],Acting:1b,Respawn:0b,CustomName:\'"{who}{j}"\',Rotation:[{y}f,0f]}}')
            time.sleep(1.9)
            for j, m in enumerate(lot): say(f'kata act @e[tag=kA{j},limit=1] strike "{m["id"]}" @e[tag=kB{j},limit=1]')
            time.sleep(1.7)
    told('stop'); say('execute in kata_core:town run kill @e[tag=kik]'); return max(WHERE.glob('trace_*.jsonl'), key=lambda f: f.stat().st_mtime)
def measure(f):
    P = collections.defaultdict(list); L = {}; by = {m['id']: m for m in KICKS}
    for l in open(f, encoding='utf8'):
        try: o = json.loads(l)
        except ValueError: continue
        n = o.get('name', '')
        if n[:1] == 'B': L.setdefault(n[1:], []).append((o['ms'], o['pos']))
        if n[:1] == 'A' and o.get('move'): # (a fighter's own trace doesn't say how far in it is: from the first frame of it)
            q = P[n[1:]]
            if not q or q[-1][-1]['id'] != o['id'] or q[-1][-1]['move'] != o['move']: q.append([])
            o['moveT'] = (o['ms'] - (q[-1][0]['ms'] if q[-1] else o['ms'])) / 1000 + .025
            q[-1].append(o)
    rows = []
    for j, runs in P.items():
        for r in runs:
            m = by.get(r[0]['move'])
            if not m or len(r) < 6: continue
            c = m['contact']; got = []
            for o in r:
                b = min(L[j], key=lambda q: abs(q[0] - o['ms']))[1]; to = math.degrees(math.atan2(-(b[0] - o['pos'][0]), b[2] - o['pos'][2])) - o['bodyYaw']; J = o['joints']; best = None
                for foot in (('RK', 'LK') if 'knee' in m['path'].lower() else ('RF', 'LF')):
                    x, y, z = J[foot][0] - J['PELVIS'][0], J[foot][1], J[foot][2] - J['PELVIS'][2]; a = math.degrees(math.atan2(x, -z)); far = math.hypot(x, z); d = (a - to + 180) % 360 - 180; s = far * math.cos(math.radians(d))
                    if best is None or s > best[1]: best = (d, s, y)
                got.append((o['moveT'] - c, *best))
            at = min(got, key=lambda q: abs(q[0])); most = max(got, key=lambda q: q[2]); rows.append((abs(at[1]), m['id'], m['path'], bool(m.get('heavy')), at[1], at[2], most[0], most[2]))
    for _, i, p, h, off, out, when, most in sorted(rows, reverse=True): print(f'{i:34} {p:11} {"heavy" if h else "":5} off {off:6.0f}  out {out:5.1f}   furthest {most:5.1f} at {when:+.2f}')
if __name__ == '__main__': f = run() if sys.argv[1] == 'play' else sys.argv[1]; print(f, len(KICKS)); measure(f)
