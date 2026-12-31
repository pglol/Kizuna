"""Robbed, and looking at whoever did it as he goes:  python thief.py out.png"""
import sys, time, re, cv2, numpy as np
import lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); log = lab.LAB / 'server/out.log'; got = []
def ask(cmd, wait=.3):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
for x, z in ((-90, -60), (-20, -120), (-130, -200), (-40, -150), (-54, -180), (40, -150)):
    ask('gamemode spectator LabA'); ask(f'execute in kata_core:town run tp LabA {x} 90 {z}'); time.sleep(4); g = re.findall(r': (\S+ \S+) (-?\d+), (-?\d+), (-?\d+) waiting', ask('kata muggers', 1))
    if g: break
n = g[0][0]; s = f'@e[type=kata_core:dummy,name="{n}",limit=1]'; ask(f'execute in kata_core:town as {s} at @s run tp LabA ^ ^ ^2.2'); ask('gamemode survival LabA'); time.sleep(2.5); ask('execute as LabA run kata muggers rob')
for i in range(4): time.sleep(.5); ask(f'execute as LabA at LabA run tp LabA ~ ~ ~ facing entity {s} eyes', .25); got.append(cv2.resize(still.grab(h), (900, 506)))
cv2.imwrite(sys.argv[1], np.vstack([np.hstack(got[:2]), np.hstack(got[2:])]))
me = re.findall(r'\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d', ask('data get entity LabA Pos'))[-1]; lab.say('effect give LabA resistance 60 4')
for i in range(26):
    time.sleep(1); t = ask('kata muggers', .3); l = next((q[33:] for q in t.split('\n') if n in q), 'gone')
    if i % 4 == 0 or l == 'gone': p = re.search(r'(-?\d+), -?\d+, (-?\d+)', l); print(l.strip()[:70], p and round(np.hypot(int(p[1]) - float(me[0]), int(p[2]) - float(me[2]))))
    if l == 'gone': break
