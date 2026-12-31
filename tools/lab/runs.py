"""Somebody who runs the streets, from the side and then from in front, a tenth of a second apart:  python runs.py out.png"""
import re, sys, time, math, cv2, numpy as np
import lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); log = lab.LAB / 'server/out.log'; got = []
def ask(cmd, wait=.3):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
def about(): return {n: (int(x), int(y), int(z), how.strip()) for n, x, y, z, how in re.findall(r': (\S+ \S+) (-?\d+), (-?\d+), (-?\d+) ?([^\n]*)', ask('execute in kata_core:town run kata rovers', .4))}
ask('gamemode spectator LabA'); ask('execute in kata_core:town run tp LabA -60 90 -128 0 40'); time.sleep(5); ask('tag @e remove filmed')
for go in range(14):
    was = about(); time.sleep(1); now = about(); on = [(math.dist(p[:3], was[n][:3]), n) for n, p in now.items() if n in was]; on = [q for q in on if 3 < q[0] < 14]
    if not on: continue
    far, n = max(on); x, y, z, how = now[n]; ask(f'execute in kata_core:town positioned {x} {y} {z} run tag @e[type=kata_core:dummy,sort=nearest,limit=1] add filmed', .05); print(n, how, f'{far:.0f} blocks in a second'); took = 0
    for i in range(12):
        side = '^3 ^.4 ^1.2' if i < 8 else '^.6 ^.5 ^4.5'
        ask(f'execute as @e[tag=filmed,limit=1] at @s positioned {side} run tp LabA ~ ~ ~ facing entity @s eyes', .16); got.append(cv2.resize(still.grab(h)[60:660, 340:940], (400, 400))); took += 1
    ask('tag @e remove filmed', .05)
    if len(got) >= 24: break
got += [np.zeros((400, 400, 3), np.uint8)] * (-len(got) % 6)
cv2.imwrite(sys.argv[1], np.vstack([np.hstack(got[i:i + 6]) for i in range(0, len(got), 6)]))
