"""Somebody set on LabA, who stands still somewhere awkward: do they get there, how, and do they go up and down?
python after.py <seconds> <LabA x y z> <from x y z> [out.png]"""
import re, sys, time, lab
log = lab.LAB / 'server/out.log'; T = 'execute in kata_core:town '; W = '@e[tag=after,limit=1]'; a = sys.argv; secs = float(a[1]); me = [float(v) for v in a[2:5]]
def ask(cmd, wait=.1):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
ask('gamemode survival LabA'); ask('effect give LabA minecraft:resistance 600 4 true'); ask('kill @e[tag=after]'); ask(T + 'run tp LabA ' + ' '.join(a[2:5]) + ' 0 20', 6)
ask(T + 'run summon kata_core:dummy ' + ' '.join(a[5:8]) + ' {Tags:["after"],CustomName:\'"After"\'}', .6); print(ask(f'damage {W} 0.1 minecraft:player_attack by LabA', .2)[33:120].strip())
t0 = time.time(); near = None; way = []
while time.time() - t0 < secs:
    m = re.search(r'\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]', ask(f'data get entity {W} Pos', .2))
    if not m: print('gone'); break
    p = [float(v) for v in m.groups()]; way.append(p); d = sum((x - y) ** 2 for x, y in zip(p, me)) ** .5
    if d < 3 and near is None: near = time.time() - t0
    if near is not None and time.time() - t0 > near + 2: break
turns = 0; hi = lo = way[0][1]; up = None
for p in way:
    hi, lo = max(hi, p[1]), min(lo, p[1])
    if up is not True and p[1] - lo > 2: up, hi, turns = True, p[1], turns + 1
    elif up is not False and hi - p[1] > 2: up, lo, turns = False, p[1], turns + 1
    if up: lo = p[1]
    elif up is False: hi = p[1]
print(ask(f'execute as {W} at @s if entity LabA[distance=..3] run say close')[33:80].strip()); print('there after', near and round(near, 1), '| up/down turns', turns, '|', ' '.join('%.0f,%.0f,%.0f' % tuple(p) for p in way[::4]))
