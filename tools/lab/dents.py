"""Knocks put into cars by hand, seen close from both sides:  python dents.py out.png [origin]"""
import sys, time, cv2, numpy as np, lab, play, still
X, Y, Z = 6000, 150, 5900; w = 'execute in kata_core:town run '; h = play.window(int((lab.LAB / 'LabA/pid').read_text())); rows = []
def d(x, y, z, wx, wy, wz, deep, wide=60): return [round(v) for v in (x * 48, y * 48, z * 48, wx * 127, wy * 127, wz * 127, deep, wide)]
SETS = {'taxi': [d(.82, .75, -.9, -1, 0, 0, 80)], 'sedan': [d(.82, .7, 0, -1, 0, 0, 100, 65), d(0, .8, 2.2, 0, 0, -1, 90)], 'van': [d(.72, .8, -.6, -.9, 0, .4, 100, 65), d(.72, .8, .5, -1, 0, 0, 50)], 'truck': [d(.72, .8, .8, -1, 0, 0, 90), d(0, 1, 1.4, 0, -1, 0, 70)]}
lab.say('gamemode spectator LabA'); lab.say(w + f'tp LabA {X} {Y + 3} {Z}'); time.sleep(3); lab.say(w + 'kill @e[type=kata:car,y=150,dy=6,x=5990,dx=60,z=5890,dz=20]'); lab.say(w + f'fill {X - 6} {Y} {Z - 8} {X + 40} {Y} {Z + 8} kata:floor_shop'); lab.say(w + f'fill {X - 6} {Y + 1} {Z - 8} {X + 40} {Y + 6} {Z + 8} air')
for i, (m, ds) in enumerate(SETS.items()):
    x = X + 10 * i + .5; got = []
    lab.say(w + f'execute positioned {x} {Y + 1} {Z - 4} rotated 0 0 run kata car put {m} {dict(taxi="cream", sedan="navy", van="olive", truck="white")[m]} driver'); time.sleep(.8)
    lab.say(w + f'data merge entity @e[type=kata:car,limit=1,sort=nearest,x={x},y={Y + 1},z={Z}] {{hurt:{{b:0,d:[B;' + ','.join(f'{v}b' for q in ds for v in q) + ']}}'); time.sleep(.6)
    for dx, dz, yaw in ((2.4, -3.2, 37), (2.4, 3.2, 143), (-1.9, 2.6, -143)): lab.say(w + f'tp LabA {x + dx} {Y + .6} {Z + dz} {yaw} 18'); time.sleep(1); g = still.grab(h); a, b = g.shape[:2]; got.append(cv2.resize(g[int(a * .3):int(a * .62), int(b * .34):int(b * .66)], (640, 360)))
    rows.append(np.hstack(got))
cv2.imwrite(sys.argv[1], np.vstack(rows)); print(lab.LAB)
