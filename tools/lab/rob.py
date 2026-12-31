"""Both ways a mugging can end:  python rob.py out.png. LabA goes down to one (and is robbed), then a mugger's put down (and what he had is picked up)."""
import sys, time, re, cv2, numpy as np
import lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); log = lab.LAB / 'server/out.log'; got = []
def ask(cmd, wait=.4):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
def shot(): got.append(cv2.resize(still.grab(h), (900, 506)))
def last(t): return [l[33:] for l in t.strip().split('\n')][-1][:110]
def find():
    for x, z in ((-40, -150), (-90, -60), (-54, -180), (-20, -120), (-130, -200), (40, -150)):
        ask('gamemode spectator LabA'); ask(f'execute in kata_core:town run tp LabA {x} 90 {z}'); time.sleep(4); g = re.findall(r': (\S+ \S+) (-?\d+), (-?\d+), (-?\d+) waiting', ask('kata muggers', 1))
        if g: break
    n = g[0][0]; sel = f'@e[type=kata_core:dummy,name="{n}",limit=1]'; ask(f'execute in kata_core:town as {sel} at @s run tp LabA ^ ^ ^2.2'); ask('gamemode survival LabA'); time.sleep(2.5); return n, sel
lab.say('gamemode survival LabA'); lab.say('effect give LabA minecraft:instant_health 1 6'); time.sleep(2); lab.say('time set 5000'); print('cash', last(ask('execute as LabA run cash')))
n, sel = find(); print('robber', n); ask('execute as LabA run kata muggers rob')
for i in range(3): time.sleep(.9); shot()
ask('execute as LabA at LabA run tp LabA ~ ~ ~ ~150 0'); time.sleep(.6); shot(); print('after', last(ask('execute as LabA run cash')), '|', next((l[33:] for l in ask('kata muggers').split('\n') if n in l), 'gone'))
ask('effect give LabA minecraft:instant_health 1 5'); n, sel = find(); print('beaten', n, last(ask(f'data get entity {sel} Pos')))
ask(f'execute as LabA run cash'); lab.say(f'damage {sel} 500 minecraft:player_attack by LabA'); time.sleep(1.2); shot(); print('lying', last(ask('execute in kata_core:town as @e[type=item] run data get entity @s Item.id')))
ask('execute as LabA at @e[type=item,limit=1,sort=nearest] run tp LabA ~ ~ ~'); time.sleep(2); shot(); print('then', last(ask('execute as LabA run cash')))
cv2.imwrite(sys.argv[1], np.vstack([np.hstack(got[i:i + 2]) for i in range(0, len(got) // 2 * 2, 2)]))
