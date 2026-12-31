"""A car knocked on its side, light and hard, filmed from behind:  python sway.py out.png"""
import sys, time, cv2, numpy as np, lab, play, still
X, Y, Z = 6000, 150, 5920; w = 'execute in kata_core:town run '; h = play.window(int((lab.LAB / 'LabB/pid').read_text())); rows = []
lab.say('gamemode spectator LabB'); lab.say(w + f'tp LabB {X} {Y + 3} {Z}'); time.sleep(3); lab.say(w + f'fill {X - 6} {Y} {Z - 8} {X + 40} {Y} {Z + 8} kata:floor_shop')
for i, over in enumerate((.035, .065, .1)):
    x = X + 10 * i + .5; lab.say(w + f'execute positioned {x} {Y + 1} {Z - 4} rotated 0 0 run kata car put van olive driver'); lab.say(w + f'tp LabB {x} {Y + .3} {Z - 4.4} 0 12'); time.sleep(2); got = []
    lab.say(w + f'data merge entity @e[type=kata:car,limit=1,sort=nearest,x={x},y={Y + 1},z={Z}] {{hurt:{{b:0,over:{over}f,t:{i},d:[B;39b,38b,-10b,-127b,0b,0b,60b,55b]}}}}'); t = time.time()
    while time.time() - t < 1.5: got.append(still.grab(h)[180:560, 380:900]); time.sleep(.03)
    rows.append(np.hstack([cv2.resize(got[int(k * (len(got) - 1) / 6)], (364, 266)) for k in range(7)]))
cv2.imwrite(sys.argv[1], np.vstack(rows)); print(len(got))
