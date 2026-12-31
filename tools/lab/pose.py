"""Someone who's waiting in an alley, stood in the open and looked at from three sides:  python pose.py out.png"""
import sys, time, re, cv2, numpy as np
import lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); log = lab.LAB / 'server/out.log'; got = []
def ask(cmd, wait=.3):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
lab.say('time set 6000'); lab.say('gamemode spectator LabA')
for x, z in ((-40, -150), (-90, -60), (-54, -180), (-20, -120), (-130, -200), (40, -150)):
    ask(f'execute in kata_core:town run tp LabA {x} 90 {z}'); time.sleep(4); g = re.findall(r': (\S+ \S+) (-?\d+), (-?\d+), (-?\d+) waiting', ask('kata muggers', 1))
    if g: break
for n, *_ in g[:1]:
    s = f'@e[type=kata_core:dummy,name="{n}",limit=1]'; ask(f'execute in kata_core:town run tp {s} -30 64 -131'); ask('execute in kata_core:town run tp LabA -30 64 -128'); time.sleep(1.5)
    for a in (0, 50, 100):
        ask(f'execute in kata_core:town as {s} at @s rotated ~{a} 0 positioned ^ ^-.5 ^1.5 facing entity @s feet run tp LabA ~ ~ ~ ~ 16', .7); im = still.grab(h); w = im.shape[1]; got.append(cv2.resize(im[:, w * 3 // 8:w * 5 // 8], (480, 1080)))
cv2.imwrite(sys.argv[1], np.vstack([np.hstack(got[i:i + 3]) for i in range(0, len(got), 3)]))
