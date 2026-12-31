"""Finishers filmed on a floor in the sky beside a wall, between two of the town's fighters:  python takedowns.py out.png which [which ...]
A row each, side on, from just before it starts to after it's over."""
import sys, time, cv2, numpy as np, lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); T = 'execute in kata_core:town run '; say = lab.say; rows = []; X, Y, Z = -46, 160 + int(time.time() / 60) % 9 * 14, -84 # (somewhere new each time: whoever was killed there before gets up again)
say('gamemode spectator LabA'); say('time set 6000'); say(T + f'tp LabA {X} {Y + 9} {Z} 0 4'); time.sleep(4)
say(T + f'fill -56 {Y - 1} -92 -36 {Y - 1} -56 minecraft:sea_lantern'); say(T + f'fill {X + 3} {Y} -92 {X + 3} {Y + 5} -56 minecraft:bricks')
for k, which in enumerate(sys.argv[2:]):
    Z = -62 - 11 * k; say(T + f'tp LabA {X + 1.2} {Y - .75} {Z - 2.5} 0 -2'); time.sleep(.4)
    for i, (n, x, yaw) in enumerate((('One', X, -90), ('Two', X + 1.4, 90))): say(T + f'summon kata_core:dummy {x} {Y} {Z} {{Tags:["td","td{k}{i}"],CustomName:\'"{n}"\',Rotation:[{yaw}f,0f]}}')
    time.sleep(3.5); say(f'execute as @e[tag=td{k}0] at @s run kata finisher {which} @e[tag=td{k}1,limit=1]'); t0 = time.time(); got = []
    while time.time() - t0 < 3: got.append((time.time() - t0, still.grab(h))); time.sleep(.01)
    at = [.1, .3, .4, .6, .85, 1.05, 1.14, 1.2, 1.25, 1.3, 1.38, 1.6, 1.85, 2.3]; pic = [min(got, key=lambda g: abs(g[0] - .08 - t))[1] for t in at]
    pic = [cv2.resize(a[int(a.shape[0] * .28):int(a.shape[0] * .68), int(a.shape[1] * .3):int(a.shape[1] * .66)], (460, 288)) for a in pic]; rows += [np.hstack(pic[:7]), np.hstack(pic[7:])]
cv2.imwrite(sys.argv[1], np.vstack(rows))
