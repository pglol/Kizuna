"""Everyone walking near LabA with their hands in their pockets: one of them, close, eight frames running:  python arms.py out.png"""
import re, sys, time, cv2, numpy as np
import lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); log = lab.LAB / 'server/out.log'; got = []
def ask(cmd, wait=.3):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
ask('gamemode spectator LabA'); ask('execute in kata_core:town run tp LabA -30 66 -128 0 10'); time.sleep(3)
for i in range(3): # (whoever's sent strolling comes back with them in there, walking)
    g = re.findall(r': (\S+ \S+) (-?\d+), (-?\d+), (-?\d+) waiting', ask('kata muggers', .6))
    if g: break
    ask('execute in kata_core:town run tp LabA -20 90 -120'); time.sleep(4)
n = g[0][0]; s = f'@e[type=kata_core:dummy,name="{n}",limit=1]'
ask('gamemode survival LabA'); ask(f'execute in kata_core:town as {s} at @s run tp LabA ^ ^ ^12 facing entity @s eyes'); time.sleep(1.5); ask('execute as LabA run kata muggers stroll'); time.sleep(4)
for i in range(8):
    if i % 4 == 0: ask(f'execute in kata_core:town as {s} at @s positioned ^3 ^ ^2.6 run tp LabA ~ ~ ~ facing entity {s} eyes', .5)
    got.append(cv2.resize(still.grab(h)[60:660, 340:940], (450, 450))); time.sleep(.2)
cv2.imwrite(sys.argv[1], np.vstack([np.hstack(got[:4]), np.hstack(got[4:])]))
