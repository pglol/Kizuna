"""LabB watches a car up the slope: python drive.py out.png  (LabA stands off, out of sight, so that there are cars)"""
import sys, time, re, cv2, numpy as np
import lab, play, still
b = play.window(int((lab.LAB / 'LabB/pid').read_text())); L = lab.LAB / 'server/out.log'; w = 'execute in kata_core:town run '; got = []; ys = []
X = int(sys.argv[2]) if len(sys.argv) > 2 else 6000 # (the town's 0 0)
lab.say('tick unfreeze'); lab.say('gamemode creative LabA'); lab.say('gamemode spectator LabB'); lab.say(w + f'tp LabA {X + 40} 90 {X + 165}'); lab.say('execute as LabA at LabA run kata traffic cars 11'); end = time.time() + 55
while time.time() < end and len(got) < 8:
    n = L.stat().st_size; lab.say('execute as LabA at LabA run kata traffic'); time.sleep(.4)
    t = L.read_bytes()[n:].decode('utf8', 'ignore')
    for m, x, y, z, v in re.findall(r'(\w+) at (-?\d+), (-?\d+), (-?\d+), (\d+) km/h', t):
        x, y, z = int(x), int(y), int(z)
        if X + 130 < z < X + 198 and x < X + 100 and int(v) > 5: # held still for the picture, seen from the side, low
            lab.say('tick freeze'); lab.say(w + f'execute positioned {x} {y} {z} at @e[type=kata:car,sort=nearest,limit=1] run tp LabB ~4.2 ~-.5 ~ 90 9'); time.sleep(1.1); got.append(cv2.resize(still.grab(b), (900, 506))); ys.append((m, z - X, y, v)); lab.say('tick unfreeze'); time.sleep(.8); break
    else: time.sleep(.5)
lab.say('tick unfreeze'); print(ys); lab.say('execute as LabA at LabA run kata traffic cars 11')
if len(got) % 2: got.append(np.zeros_like(got[0]))
if got: cv2.imwrite(sys.argv[1], np.vstack([np.hstack(got[i:i + 2]) for i in range(0, len(got), 2)]))
