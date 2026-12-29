"""Fights nobody watches, by the numbers, on a platform high over the street (LabA's there, looking on, so it's all awake).
   python measure.py duels 3 1      twelve pairs, that good against that good: who's won, who gave the ground
   python measure.py ranks 6        that many on LabA: how far round it they stand, how far off, how near each other"""
import math, re, sys, time
import lab
from town import say, D
LOG = lab.LAB / 'server/logs/latest.log'
Y = 160
def ask(cmd, pause=0.35):
    at = LOG.stat().st_size; say(cmd); time.sleep(pause)
    with LOG.open('rb') as f: f.seek(at); return f.read().decode('utf-8', 'replace')
def spots(sel, pause=0.35):
    t = ask(D + f'execute as {sel} run data get entity @s Pos', pause)
    return [tuple(float(v) for v in m) for m in re.findall(r'\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]', t)]
def floor(block): say(*[D + f'fill {x} {Y - 1} -40 {x + 31} {Y - 1} 40 {block}' for x in (-84, -52, -20)])
N = 12
def duels(x, y, secs=45):
    say('gamemode spectator LabA', D + f'tp LabA -44 {Y + 12} 0 0 90'); time.sleep(2); floor('minecraft:stone'); time.sleep(.5)
    P = [(-72 + 23 * (i % 4), -26 + 26 * (i // 4)) for i in range(N)]
    for i, (px, pz) in enumerate(P):
        for n, s, dx in (('a', x, -2), ('b', y, 2)): say(D + f'summon kata_core:dummy {px + dx} {Y} {pz} {{Mortal:1b,Respawn:0b,Skill:{s},Tags:["m{n}{i}","mm"]}}')
    time.sleep(1.5)
    for i in range(N): say(D + f'damage @e[tag=mb{i},limit=1] 0.1 minecraft:mob_attack by @e[tag=ma{i},limit=1]', D + f'damage @e[tag=ma{i},limit=1] 0.1 minecraft:mob_attack by @e[tag=mb{i},limit=1]')
    ground = [0.0] * N; was = [None] * N; gap = []; t = time.time(); hp = lambda n, i: re.findall(r'data: (-?[\d.]+)f', ask(D + f'data get entity @e[tag=m{n}{i},limit=1] Health', .12))
    while time.time() - t < secs:
        for i in range(N):
            a, b = spots(f'@e[tag=ma{i}]', .12), spots(f'@e[tag=mb{i}]', .12)
            if not a or not b: continue
            a, b = a[0], b[0]; d = math.hypot(b[0] - a[0], b[2] - a[2]) or 1; gap.append(d); mid = ((a[0] + b[0]) / 2, (a[2] + b[2]) / 2)
            if was[i]: ground[i] += (mid[0] - was[i][0]) * (b[0] - a[0]) / d + (mid[1] - was[i][1]) * (b[2] - a[2]) / d
            was[i] = mid
    end = [(hp('a', i) or ['down'], hp('b', i) or ['down']) for i in range(N)]
    print(f'{x} v {y} after {secs} s, health left:', ' '.join(f'{a[0][:4]}-{b[0][:4]}' for a, b in end)); print('ground the first drove the second (blocks):', [round(g, 1) for g in ground], ' apart, middle:', round(sorted(gap)[len(gap) // 2], 2))
    v = lambda q: float(q[0]) if q[0] != 'down' else 0.0
    print('the first ahead in', sum(v(a) > v(b) for a, b in end), 'of', N, ' health on the whole', round(sum(v(a) for a, b in end)), '-', round(sum(v(b) for a, b in end)))
    say(D + 'kill @e[tag=mm]'); floor('minecraft:air')
def ranks(n):
    say(D + 'kill @e[tag=mm]'); floor('minecraft:stone'); say('gamemode adventure LabA', D + 'effect give LabA minecraft:resistance 60 4 true', D + f'tp LabA -44 {Y} 0 -90 0'); time.sleep(1.5); say(f'execute as LabA at LabA run kata crew tetsu {n} 2'); time.sleep(4)
    for _ in range(12):
        me = spots('LabA'); them = spots('@e[tag=kata_crew]')
        if not me or not them: continue
        m = me[0]; at = sorted(math.degrees(math.atan2(p[2] - m[2], p[0] - m[0])) % 360 for p in them)
        gaps = [(at[(i + 1) % len(at)] - at[i]) % 360 for i in range(len(at))]; near = min((math.dist(p, q) for i, p in enumerate(them) for q in them[i + 1:]), default=0)
        print(len(them), 'spread over', round(360 - max(gaps)), 'degrees; off', [round(math.dist(p, m), 1) for p in sorted(them, key=lambda p: math.dist(p, m))], 'closest two', round(near, 1)); time.sleep(.5)
    say('kata crew clear', 'execute as LabA at LabA run kata crew clear', D + 'effect clear LabA minecraft:resistance'); floor('minecraft:air')
if __name__ == '__main__':
    n = [int(v) for v in sys.argv[2:]]; duels(*n) if sys.argv[1] == 'duels' else ranks(*n)
