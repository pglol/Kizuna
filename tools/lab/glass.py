"""Bodies thrown at glass, and fighters' dodges against the strikes they're for, off one recording of LabA's:
python glass.py            the glass, about a minute        python glass.py fights   eight pairs at it, the same        python glass.py <replay.mcpr>   the dodges on that"""
import collections, math, re, sys, time
import lab, bodies
from trailer import tape
X, Y, Z = 6000, 151, 8000; PANES = ['kata:shop_glass', 'kata:win_dark_view', 'kata:clear', 'minecraft:glass_pane[east=true,west=true]', 'minecraft:glass', 'kata:office_view', 'kata:win_dark_sky', 'minecraft:bricks']
def asked(cmds, pat, wait=2.5):
    out = lab.LAB / 'server/out.log'; n = out.stat().st_size; [lab.say(c) for c in cmds]; time.sleep(wait); f = open(out, 'rb'); f.seek(n); return re.findall(pat, f.read().decode('utf8', 'replace'))
def run():
    say = lab.say; w = 'execute in kata_core:town run '; rec = lab.LAB / 'LabA/replay_recordings'; was = set(rec.glob('*.mcpr'))
    say('gamemode spectator LabA'); say(w + f'tp LabA {X} {Y + 7} {Z - 14} 0 25'); time.sleep(4); say(w + 'kill @e[tag=gls]'); say(w + f'fill {X - 34} {Y - 1} {Z - 34} {X + 34} {Y - 1} {Z + 34} kata:floor_shop')
    say(w + f'fill {X - 18} {Y} {Z} {X + 18} {Y + 4} {Z} minecraft:smooth_stone')
    x = lambda i: X - 15 + i * 4
    for i, p in enumerate(PANES): say(w + f'fill {x(i)} {Y} {Z} {x(i) + 2} {Y + 2} {Z} {p}')
    thrown = collections.defaultdict(list); lost = collections.defaultdict(list)
    for r in range(2):
        say(w + f'kill @e[tag=gls]'); time.sleep(.4)
        for i in range(len(PANES)): say(w + f'summon kata_core:dummy {x(i) + 1.5} {Y} {Z - 3} {{Tags:["gls","g{i}"],Mortal:1b,Respawn:0b,Rotation:[180f,0f]}}')
        time.sleep(1.2)
        for i in range(len(PANES)): say(f'execute as @e[tag=g{i}] rotated 0 0 run kata knock @s {[1.0, .7][r]} {[.25, .2][r]}')
        time.sleep(1.6)
        for i in range(len(PANES)):
            g = asked([f'data get entity @e[tag=g{i},limit=1] Pos'], r'following entity data: \[[-\d.]+d, [-\d.]+d, ([-\d.]+)d', .35); thrown[i].append(round(float(g[0]) - Z, 1) if g else None)
            lost[i].append(sum(a == 'passed' for a in asked([w + f'execute if block {x(i) + a} {Y + b} {Z} minecraft:air' for a in range(3) for b in range(3)], r'Test (passed)', .35)))
        if r == 0: # (out of the way, so it's put back while we wait on the fights)
            say(w + 'kill @e[tag=gls]'); say(w + f'tp LabA {X} {Y + 7} {Z - 40} 0 25'); time.sleep(33); print('back after 33 s with nobody by:', [9 - sum(a == 'passed' for a in asked([w + f'execute if block {x(i) + a} {Y + b} {Z} minecraft:air' for a in range(3) for b in range(3)], r'Test (passed)', .35)) for i in range(len(PANES))]); say(w + f'tp LabA {X} {Y + 7} {Z - 14} 0 25'); time.sleep(1.5)
    for i, p in enumerate(PANES): print(f'{p[:32]:33} came down {thrown[i]} past it (at 20 and 14 m/s), {lost[i]} of 9 blocks out')
    say(w + 'kill @e[tag=gls]'); return done(was)
def done(was):
    rec = lab.LAB / 'LabA/replay_recordings'; lab.say('kick LabA'); t = time.time()
    while not (new := set(rec.glob('*.mcpr')) - was):
        if time.time() - t > 40: sys.exit('no recording')
        time.sleep(.5)
    time.sleep(2); return max(new, key=lambda q: q.name) # (an older one may only now have been put right)
def fights():
    say = lab.say; w = 'execute in kata_core:town run '; was = set((lab.LAB / 'LabA/replay_recordings').glob('*.mcpr')); x, z = X, Z + 400
    say('gamemode spectator LabA'); say(w + f'tp LabA {x} {Y + 9} {z - 16} 0 35'); time.sleep(4); say(w + 'kill @e[tag=dg]'); say(w + f'fill {x - 40} {Y - 1} {z - 20} {x + 40} {Y - 1} {z + 20} kata:floor_shop'); time.sleep(.5)
    for i in range(8):
        for s in (0, 1): say(w + f'summon kata_core:dummy {x - 35 + i * 10} {Y} {z + s * 3} {{Tags:["dg","d{i}{s}"],Skill:{1 + i % 3},Respawn:0b,Rotation:[{s * 180}f,0f]}}')
    time.sleep(1.5)
    for _ in range(4):
        for i in range(8): [say(f'damage @e[tag=d{i}{s},limit=1] 0.1 minecraft:mob_attack by @e[tag=d{i}{1 - s},limit=1]') for s in (0, 1)]
        time.sleep(9)
    say(w + 'kill @e[tag=dg]'); return done(was)
def told(d):
    """An entity's own data, as far as it can be read: {index: value}."""
    e, o = tape.vi(d, 1); out = {}
    while o < len(d) and d[o] != 255:
        i = d[o]; k, o = tape.vi(d, o + 1); v = 0
        if k in (0, 8): v = d[o]; o += 1
        elif k == 1: v, o = tape.vi(d, o)
        elif k == 3: o += 4
        elif k == 4: n, o = tape.vi(d, o); o += n
        elif k == 6 and not d[o]: o += 1
        else: break
        out[i] = v
    return e, out
def dodges(f):
    """Of every step, slip and duck: was there a strike due that it was for (within .35 s, from somebody in reach), and did it go by? (17, 18: a dummy's move and when.)"""
    T = tape.Tape(f); M = tape.moves(); S = []; now = {}
    for t, d in tape.packets(f):
        if d[:1] != b'\x58': continue
        e, m = told(d); now[e] = m.get(17, now.get(e, -1))
        if 18 in m and 0 <= now[e] < len(M): S.append((t + M[now[e]][1]['contact'] * 1000, e))
    D = [(t, e) for t, k, e, a in T.events if k == DODGE and a <= 4]; V = [(t, e) for t, k, e, a in T.events if k == EVADED]
    near = lambda t, a, b: (lambda p, q: p and q and math.dist(p, q) < 4.5)(T.at(a, t), T.at(b, t))
    print(f'{len(S)} strikes, {len(D)} dodges: {sum(any(b != e and -60 <= s - t <= 350 and near(t, e, b) for s, b in S) for t, e in D)} with a strike due, {sum(any(q == e and -60 <= s - t <= 450 for s, q in V) for t, e in D)} let it by')
DODGE, EVADED = [int(re.search(rf'\b{n} = (\d+)', (lab.REPO / 'kata-core/src/main/java/net/pglol/kata/KataNet.java').read_text(encoding='utf8'))[1]) for n in ('DODGE', 'EVADED')]
if len(sys.argv) < 2: print(run())
else: f = fights() if sys.argv[1] == 'fights' else sys.argv[1]; print(f); dodges(f)
