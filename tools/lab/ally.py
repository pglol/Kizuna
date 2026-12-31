"""An ally kept with LabA as it stands, walks, runs, walks, stops:  python ally.py out.png  (every third of a second: how far off, LabA's speed, theirs)"""
import re, sys, time, math, ctypes, cv2, numpy as np
import lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); log = lab.LAB / 'server/out.log'; shots = []; u = play.u
def ask(*cmds, wait=.1):
    n = log.stat().st_size
    for c in cmds: lab.say(c)
    time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
def key(vk, sc, down): u.PostMessageW(ctypes.c_void_p(h), 0x100 if down else 0x101, vk, 1 | sc << 16 | (0 if down else 3 << 30))
W = (0x57, 0x11)
ask('gamemode survival LabA', 'effect give LabA resistance 90 4', 'execute in kata_core:town run kata ally clear', 'execute in kata_core:town run tp LabA -112 64.2 -125 -90 5', wait=3)
name = re.search(r'\[@: ([^\]]+?) is with you|(\S+ \S+) is with you', ask('execute as LabA run kata ally', wait=1.2)); s = '@e[type=kata_core:dummy,tag=kata_ally,limit=1]'
was = None; t0 = time.time(); plan = [(0, None), (2, 'walk'), (6, 'run'), (11.5, 'walk'), (14, 'stop'), (18, 'end')]; now = None
while True:
    t = time.time() - t0; do = [p for p in plan if p[0] <= t][-1][1]
    if do == 'end': break
    if do != now:
        key(*W, False); time.sleep(.05)
        if do == 'run': key(*W, True); time.sleep(.05); key(*W, False); time.sleep(.05) # (twice, quick: a run)
        key(*W, do in ('walk', 'run')); now = do
    T = time.time(); g = re.findall(r'\[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d', ask('data get entity LabA Pos', f'data get entity {s} Pos'))
    if len(g) == 2:
        a, b = (tuple(map(float, q)) for q in g)
        if was: k = T - was[0]; print(f'{t:5.1f} {str(do):5} off {math.dist(a, b):5.2f}  you {math.dist(a, was[1]) / k:4.1f}  them {math.dist(b, was[2]) / k:4.1f} b/s', flush=True)
        was = T, a, b
    if len(shots) < 6 and t > 3 + len(shots) * 2.4: shots.append(cv2.resize(still.grab(h), (800, 450)))
    time.sleep(max(0, .33 - (time.time() - T)))
key(*W, False)
while len(shots) < 6: shots.append(np.zeros((450, 800, 3), np.uint8))
cv2.imwrite(sys.argv[1], np.vstack([np.hstack(shots[i:i + 3]) for i in (0, 3)]))
