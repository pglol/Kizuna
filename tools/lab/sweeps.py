"""Every takedown done to somebody, seen from the side as it happens, once more against a guard:  python sweeps.py out.png [only this one]
And what came of it: how far off they came down (blocks)."""
import re, sys, time, cv2, numpy as np
import lab, play, still
sys.path.insert(0, str(lab.REPO / 'tools/lab/trailer')); import tape
X, Y, Z = 6000, 151, 9200; say = lab.say; w = 'execute in kata_core:town run '; M = [(n + ':' + m['id'], m['contact'] * (1.0 if m['kind'] == 'heavy' else 1.08)) for n, m in tape.moves() if m.get('takedown')]; h = play.window(int((lab.LAB / 'LabA/pid').read_text()))
if len(sys.argv) > 2: M = [q for q in M if sys.argv[2] in q[0]]
def last(cmd, pat): n = (o := lab.LAB / 'server/out.log').stat().st_size; say(cmd); time.sleep(.35); f = open(o, 'rb'); f.seek(n); return re.findall(pat, f.read().decode('utf8', 'replace'))
say('gamemode spectator LabA'); say(w + f'tp LabA {X + 3.4} {Y - .5} {Z + .5} 90 8'); time.sleep(3); say(w + f'fill {X - 9} {Y - 1} {Z - 20} {X + 9} {Y - 1} {Z + 120} kata:floor_shop'); say(w + f'fill {X - 6} {Y} {Z - 20} {X - 6} {Y + 6} {Z + 120} minecraft:light_gray_concrete'); time.sleep(.6); rows = []
def go(m, c, guard):
    global Z # (somewhere new each time: nobody lying about, no dust from the last)
    say(w + 'kill @e[tag=swp]'); Z += 14; say(w + f'tp LabA {X + 3.4} {Y - .5} {Z + .5} 90 8'); time.sleep(.5)
    for t, z, y in (('sA', 0, 0), ('sB', 1.5, 180)): say(w + f'summon kata_core:dummy {X} {Y} {Z + z} {{Tags:["swp","{t}"],Acting:1b,Respawn:0b,Rotation:[{y}f,0f]}}')
    time.sleep(2.4)
    if guard: say('kata act @e[tag=sB,limit=1] guard @e[tag=sA,limit=1] 40 0'); time.sleep(.3)
    say(f'kata act @e[tag=sA,limit=1] strike "{m}" @e[tag=sB,limit=1]'); t0 = time.time(); fr = []
    while time.time() - t0 < 1.5: fr.append((time.time() - t0 - .08, still.grab(h)))
    p = last('data get entity @e[tag=sB,limit=1] Pos', r'data: \[[-\d.]+d, [-\d.]+d, ([-\d.]+)d')
    print(f'{m:28} {"guarded" if guard else "":8} {len(fr)} frames, they end up {float(p[0]) - Z:.2f} off (1.50 before)'); out = []
    for q in (.08, c - .14, c - .05, c + .02, c + .12, c + .3, c + .55, 1.35):
        a = min(fr, key=lambda f: abs(f[0] - q)); im = a[1]; H, W = im.shape[:2]; im = cv2.resize(im[int(H * .2):int(H * .9), int(W * .22):int(W * .78)], (300, 233)); cv2.putText(im, f'{a[0] - c:+.2f}', (6, 18), 0, .5, (255, 255, 255), 1); out.append(im)
    cv2.putText(out[0], m.split(':')[1] + (' guarded' if guard else ''), (6, 225), 0, .5, (0, 255, 255), 1); rows.append(np.hstack(out))
for m, c in M: go(m, c, False)
if len(sys.argv) < 3: go(*M[0], True)
say(w + 'kill @e[tag=swp]'); cv2.imwrite(sys.argv[1], np.vstack(rows))
