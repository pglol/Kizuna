"""How bodies come to rest: thrown every way there is, half of them killed, and each one's own points read back off LabA's recording.
python bodies.py play      about a minute     python bodies.py <replay.mcpr>
flat: how square to the sky the chest or back ends up (1 flat, 0 on its side)     slid: how far the hips went after the first 1.2 s on the ground"""
import collections, math, pathlib, struct, sys, time
import lab
sys.path.insert(0, str(pathlib.Path(__file__).parent / 'trailer')); import tape
def run():
    w = 'execute in kata_core:town run '; X, Y, Z = 6000, 151, 6400; say = lab.say; rec = lab.LAB / 'LabA/replay_recordings'; was = set(rec.glob('*.mcpr'))
    say('gamemode spectator LabA'); say(w + f'tp LabA {X} {Y + 5} {Z - 9} 0 30'); time.sleep(4); say(w + f'fill {X - 34} {Y - 1} {Z - 32} {X + 34} {Y - 1} {Z + 32} kata:floor_shop'); time.sleep(.5)
    for r in range(5):
        say('execute in kata_core:town run kill @e[tag=bod]'); time.sleep(.3)
        for i in range(8): say(w + f'summon kata_core:dummy {X - 14 + i * 4} {Y} {Z} {{Tags:["bod","b{i}"],Mortal:1b,Respawn:0b,Rotation:[{i * 45}f,0f]}}')
        time.sleep(1)
        for i in range(8): say(f'execute as @e[tag=b{i}] rotated {r * 72 + i * 20} 0 run kata knock @s {[.35, .55, .8, .5, 1.0][r]} {[.3, .2, .45, .6, .3][r]}')
        time.sleep(.25)
        for i in range(0, 8, 2): say(f'kill @e[tag=b{i}]')
        time.sleep(8)
    say('execute in kata_core:town run kill @e[tag=bod]'); say('kick LabA'); t = time.time()
    while not (new := set(rec.glob('*.mcpr')) - was):
        if time.time() - t > 40: sys.exit('no recording')
        time.sleep(.5)
    time.sleep(2); return new.pop()
def bodies(f):
    """(Its own words on them come back to it to be recorded: kata_core:echo, kind 4.)"""
    B = collections.defaultdict(list)
    for t, d in tape.packets(f):
        if d[:1] != b'\x19' or b'kata_core:echo' not in d[:24]: continue
        o = 2 + d[1]
        if d[o] != 4: continue
        e, o = tape.vi(d, o + 1); a = struct.unpack('>ddd', d[o:o + 24]); n, o = tape.vi(d, o + 24); s = struct.unpack(f'>{n}h', d[o:o + 2 * n])
        B[e].append((t, [[s[i * 3 + j] / 256 + a[j] for j in range(3)] for i in range(15)], s[45:]))
    return B
def flat(p):
    u = [p[1][j] - p[0][j] for j in range(3)]; r = [p[3][j] - p[6][j] for j in range(3)]; f = [u[1] * r[2] - u[2] * r[1], u[2] * r[0] - u[0] * r[2], u[0] * r[1] - u[1] * r[0]]; return abs(f[1]) / (math.hypot(*f) or 1)
def swirl(w):
    """How far it's turned about the upright, all told (degrees), while it lies more flat than upright: a body swirls, a fall only tips. And the fastest of it over a quarter of a second."""
    seen = []; total = 0
    for t, p, _ in w:
        u = [p[1][j] - p[0][j] for j in range(3)]; n = math.hypot(*u) or 1
        if abs(u[1]) / n > .75: seen.append((t, None)); continue
        a = math.degrees(math.atan2(u[0], u[2])); last = seen[-1][1] if seen else None
        if last is not None: total += (a - last + 180) % 360 - 180; a = last + (a - last + 180) % 360 - 180
        seen.append((t, a))
    ok = [q for q in seen if q[1] is not None]; fast = max([abs(b[1] - a[1]) * 1000 / (b[0] - a[0]) for i, a in enumerate(ok) for b in ok[i + 1:i + 8] if 200 <= b[0] - a[0] <= 320] or [0])
    return round(abs(total)), round(fast)
def measure(f):
    B = bodies(f); out = collections.defaultdict(list)
    for e, v in B.items():
        knocks = collections.defaultdict(list) # (a living one's falls told apart by their number)
        for q in v: knocks[q[2][1] if len(q[2]) > 1 else 'dead'].append(q)
        for k, w in knocks.items():
            if len(w) < 8: continue
            low = [q[1][0][1] for q in w]; g = min(low); down = next(i for i, y in enumerate(low) if y < g + .25); late = [q for q in w[down:] if q[0] >= w[down][0] + 1200] or w[-1:]
            path = sum(math.dist((a[1][0][0], a[1][0][2]), (b[1][0][0], b[1][0][2])) for a, b in zip(late, late[1:])); out['dead' if k == 'dead' else 'knocked down'].append((round(flat(w[-1][1]), 2), round(path, 2), round((w[-1][0] - w[down][0]) / 1000, 1), *swirl(w)))
    for k, v in out.items():
        n = len(v); print(f'{k:13} {n} falls  on their side at the end (flat < .7): {sum(q[0] < .7 for q in v)}   slid over .3 late on: {sum(q[1] > .3 for q in v)}\n   flat {sorted(q[0] for q in v)}\n   slid {sorted((q[1] for q in v), reverse=True)[:14]}\n   told for (s) {sorted(q[2] for q in v)}\n   turned about the upright (deg) {sorted((q[3] for q in v), reverse=True)}\n   fastest of it (deg/s) {sorted((q[4] for q in v), reverse=True)}')
if __name__ == '__main__': f = run() if sys.argv[1] == 'play' else sys.argv[1]; print(f); measure(f)
