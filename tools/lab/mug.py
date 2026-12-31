"""An alley, and whoever's waiting in it sent out at LabA:  python mug.py out.png stroll|rush [seconds]. A picture every so often, and what's said and taken in the log."""
import sys, time, re, cv2, numpy as np
import lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); out, how = sys.argv[1:3]; secs = float(sys.argv[3]) if len(sys.argv) > 3 else 14; log = lab.LAB / 'server/out.log'
def ask(cmd, wait=.6):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
lab.say('time set 14500'); lab.say('gamemode survival LabA'); lab.say('effect give LabA minecraft:resistance 60 ' + ('1' if how == 'rush' else '3')); lab.say('execute in kata_core:town run spawnpoint LabA -50 68 35')
for x, z in ((-54, -180), (-40, -150), (-90, -60), (-20, -120), (-130, -200)):
    lab.say(f'gamemode spectator LabA'); lab.say(f'execute in kata_core:town run tp LabA {x} 90 {z}'); time.sleep(4); got = re.findall(r': \S+ \S+ (-?\d+), (-?\d+), (-?\d+) waiting', ask('kata muggers', 1))
    if got: break
print(len(got), 'waiting'); x, y, z = map(int, got[0])
print(ask(f'execute in kata_core:town as @e[type=kata_core:dummy,x={x},y={y},z={z},distance=..2,limit=1] at @s run tp LabA ^ ^ ^3.6').strip()[-120:])   # (in front of them, wherever there's sure to be room)
lab.say('gamemode survival LabA'); time.sleep(1.2); lab.say('execute as LabA at LabA run tp LabA ~ ~ ~ facing entity @e[type=kata_core:dummy,distance=..6,sort=nearest,limit=1] eyes')
lab.say('execute as LabA run kata muggers ' + how); got = []
for i in range(6): time.sleep(secs / 6); got.append(cv2.resize(still.grab(h), (900, 506))); print([l[33:] for l in ask('kata muggers', .3).split('\n') if ', ¥' in l or '\u00a5' in l or 'alleys' in l][:4])
print(ask('execute as LabA run cash').strip()[-60:]); cv2.imwrite(out, np.vstack([np.hstack(got[i:i + 2]) for i in range(0, 6, 2)]))
