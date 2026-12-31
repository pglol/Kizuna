"""Do people go round whoever's in the way?  python passby.py       about a minute, off the lab server itself (no screen needed)
Ten lanes: a walker each, and in the way: nobody, someone standing, someone coming, a body on the ground, two abreast, a narrow way with someone in it, LabA, a run past someone, and two finding their own way home."""
import math, re, sys, time
import lab
W = 'execute in kata_core:town run '; X, Y, Z = 6000, 151, 7100; say = lab.say; LOG = lab.LAB / 'server/out.log'
KIND = ['nobody', 'standing', 'coming', 'a body', 'two abreast', 'narrow, standing', 'LabA', 'run, standing', 'own way, standing', 'own way, a body']
def pos(tag):
    """(By asking for it: every one of them with that tag, by name.)"""
    n = LOG.stat().st_size; say(f'execute as @e[tag={tag}] run data get entity @s Pos'); time.sleep(.12)
    with open(LOG, encoding='utf8', errors='ignore') as f: f.seek(n); return {a: tuple(float(q) for q in b) for a, *b in re.findall(r'(\w+) has the following entity data: \[([-\d.E]+)d, ([-\d.E]+)d, ([-\d.E]+)d\]', f.read())}
def body(a, b, lying):
    if not lying: return math.dist(a, b)
    return min(math.dist(a, (b[0], b[1] + s)) for s in (-.8, -.4, 0, .4, .8))
def main():
    say('gamerule doImmediateRespawn true'); time.sleep(.5); say('gamemode spectator LabA'); say(W + f'tp LabA {X + 24} {Y} {Z + 6} 180 10'); time.sleep(4); say(W + f'fill {X - 3} {Y - 1} {Z - 3} {X + 40} {Y - 1} {Z + 16} kata:floor_shop')
    x = X + 20 
    for s in (-1, 1): say(W + f'fill {x + s} {Y} {Z + 3} {x + s} {Y + 2} {Z + 9} minecraft:bricks')
    time.sleep(.5); say(W + f'tp LabA {X + 24.5} {Y} {Z + 6} 180 10'); say('gamemode survival LabA'); worst = {k: 9 for k in KIND}; there = {k: 0 for k in KIND}
    for r in range(2):
        say(W + 'kill @e[tag=pas]'); time.sleep(.4); mk = lambda n, tag, x, z, yaw: say(W + f'summon kata_core:dummy {x} {Y} {z} {{Tags:["pas","{tag}"],Acting:1b,Respawn:0b,CustomName:\'"{n}"\',Rotation:[{yaw}f,0f]}}')
        for i, k in enumerate(KIND):
            x = X + i * 4 + .5; mk(f'W{i}', 'wk', x, Z + .5, 0) if 'own' not in k else say(W + f'summon kata_core:dummy {x} {Y} {Z + .5} {{Tags:["pas","wk"],Training:1b,Respawn:0b,Home:{(int(x) << 38) | ((Z + 13) << 12) | Y}L,CustomName:\'"W{i}"\'}}')
            if k in ('standing', 'narrow, standing', 'run, standing', 'own way, standing'): mk(f'O{i}', 'ob', x + (.1 if r else 0), Z + 6, 180)
            if k == 'coming': mk(f'O{i}', 'ob', x, Z + 11.5, 180)
            if k == 'two abreast': mk(f'O{i}', 'ob', x - .4, Z + 6, 180); mk(f'P{i}', 'ob', x + .4, Z + 6, 180)
            if 'a body' in k: mk(f'O{i}', 'ob', x, Z + 6, 0)
        time.sleep(.6); [say(W + f'execute as @e[tag=ob,name=O{q}] rotated 90 0 run kata knock @s .05 .1') for q in (3, 9)]; time.sleep(1.6)
        for i, k in enumerate(KIND): say(W + f'kata act @e[name=W{i},limit=1] go {X + i * 4 + .5} {Y} {Z + 11.5} {.25 if "run" in k else .12}') if 'own' not in k else None
        say(W + f'kata act @e[name=O2,limit=1] go {X + 8.5} {Y} {Z + .5} .12'); t = time.time()
        while time.time() - t < 8:
            w, o = pos('wk'), pos('ob')
            for i, k in enumerate(KIND):
                a = w.get(f'W{i}')
                if not a: continue
                if a[2] > Z + 11: there[k] |= 1 << r
                for q in [o.get(f'O{i}'), o.get(f'P{i}')] + ([(X + 24.5, Y, Z + 6)] if k == 'LabA' else []):
                    if q: worst[k] = min(worst[k], body((a[0], a[2]), (q[0], q[2]), 'a body' in k))
    say(W + 'kill @e[tag=pas]')
    for k in KIND: print(f'{k:18} nearest they came {worst[k]:.2f}   got there {bin(there[k]).count("1")} of 2')
main()
