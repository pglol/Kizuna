"""A hold from the side, a strip for each thing done in it (taken from the front, a fist, a knee, an elbow back, a pull at it, the drag, let go):  python grabs.py out.png"""
import sys, time, cv2, numpy as np
import lab, play, still
X, Y, Z = 6000, 151, 9600; say = lab.say; w = 'execute in kata_core:town run '; h = play.window(int((lab.LAB / 'LabA/pid').read_text())); rows = []; X += int(time.time()) % 40 * 14 - 280; # (somewhere new each time: the last lot may still be lying there)
A, B = '@e[tag=gA,limit=1]', '@e[tag=gB,limit=1]'
say('gamemode spectator LabA'); say(w + f'tp LabA {X + 2.4} {Y - .5} {Z + .6} 90 8'); time.sleep(3.5); say(w + 'kill @e[tag=grb]'); say(w + f'fill {X - 9} {Y - 1} {Z - 20} {X + 9} {Y - 1} {Z + 20} kata:floor_shop'); [say(w + f'fill {X + q} {Y} {Z - 20} {X + q} {Y + 6} {Z + 20} minecraft:light_gray_concrete') for q in (-6, 6)]; time.sleep(.5)
for t, z, y in (('gA', 0, 0), ('gB', 1.4, 180)): say(w + f'summon kata_core:dummy {X} {Y} {Z + z} {{Tags:["grb","{t}"],Acting:1b,Respawn:0b,Rotation:[{y}f,0f]}}')
time.sleep(2.6)
for name, cmd, at in (('taken', f'kata act {A} grab {B}', (.05, .1, .15, .2, .25, .3, .4, .8)), ('fist', f'kata act {A} hold 0', (0, .04, .08, .12, .17, .25, .35, .5)), ('knee', f'kata act {A} hold 1', (0, .04, .08, .12, .17, .25, .35, .5)), ('elbow', f'kata act {B} hold 2', (0, .05, .1, .14, .18, .25, .35, .5)), ('pull', f'kata act {B} hold 3', (0, .04, .08, .12, .17, .25, .35, .5)), ('dragged', f'kata act {A} grab {B}', (0, .05, .1, .15, .2, .25, .35, .5))):
    side = -1 if name in ('elbow', 'pull') else 1; say(w + f'tp LabA {X + 2.9 * side} {Y - .3} {Z + .6} {90 * side} 8'); time.sleep(.7); say(cmd); t0 = time.time(); fr = []
    while time.time() - t0 < 1.1: fr.append((time.time() - t0 - .08, still.grab(h)))
    out = []
    for q in at:
        a = min(fr, key=lambda f: abs(f[0] - q)); im = a[1]; H, W = im.shape[:2]; im = cv2.resize(im[int(H * .2):int(H * .9), int(W * .22):int(W * .78)], (300, 233)); cv2.putText(im, f'{a[0]:.2f}', (6, 18), 0, .5, (255, 255, 255), 1); out.append(im)
    cv2.putText(out[0], name, (6, 225), 0, .5, (0, 255, 255), 1); rows.append(np.hstack(out)); time.sleep(.5)
say(w + 'kill @e[tag=grb]'); cv2.imwrite(sys.argv[1], np.vstack(rows))
