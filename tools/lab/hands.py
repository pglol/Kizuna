"""LabA punches a car, grabs at nothing over and over, then lets its aura out and puts it away, LabB watching:  python hands.py out.png"""
import ctypes, re, sys, time, cv2, numpy as np, lab, play, still
u = ctypes.windll.user32; a, b = (play.window(int((lab.LAB / f'Lab{n}/pid').read_text())) for n in 'AB'); w = 'execute in kata_core:town run '; X, Y, Z = 6000, 151, 5935; L = lab.LAB / 'server/out.log'; P = lambda *q: u.PostMessageW(ctypes.c_void_p(a), *q)
at = (360 << 16) | 640
def click(): P(0x201, 1, at); time.sleep(.06); P(0x202, 0, at)
def hold(vk, sc, s): P(0x100, vk, 1 | sc << 16); time.sleep(s); P(0x101, vk, 1 | sc << 16 | 3 << 30)
def film(s, crop=(slice(120, 640), slice(360, 920))):
    t = time.time(); got = []
    while time.time() - t < s: got.append((time.time() - t, still.grab(b)[crop])); time.sleep(.03)
    return got
def strip(got, n): return np.hstack([cv2.resize(got[int(k * (len(got) - 1) / (n - 1))][1], (240, 223)) for k in range(n)])
for c in ('gamemode spectator LabB', 'gamemode survival LabA', 'time set noon', 'kata aura give LabA all', w + f'tp LabA {X} {Y + 2} {Z}'): lab.say(c)
time.sleep(3); lab.say(w + f'fill {X - 9} {Y - 1} {Z - 9} {X + 9} {Y - 1} {Z + 9} kata:floor_shop')
lab.say(w + f'execute positioned {X} {Y} {Z - 4} rotated 0 0 run kata car put van olive'); time.sleep(1); lab.say(w + f'tp LabA {X} {Y} {Z - 1.6} 0 10'); time.sleep(1.5)
for _ in range(3): click(); time.sleep(.7)
lab.say(w + f'data get entity @e[type=kata:car,limit=1,sort=nearest,x={X},y={Y},z={Z}] hurt'); time.sleep(.5); print(L.read_text(errors='ignore').splitlines()[-1][:300])
# grabbing at the air, nine clicks in under five seconds
lab.say(w + f'tp LabA {X} {Y} {Z - 5} 180 0'); lab.say(w + f'tp LabB {X + 2.6} {Y - .2} {Z - 5.8} 73 8'); time.sleep(1.5); P(0x204, 2, at); time.sleep(.5); rows = []; import threading
threading.Thread(target=lambda: [(click(), time.sleep(.45)) for _ in range(9)]).start(); g = film(4.8); P(0x205, 0, at)
base = g[0][1].astype(int); mv = [(t, np.abs(f.astype(int) - base).mean()) for t, f in g]; print(' '.join(f'{t:.1f}:{m:.1f}' for t, m in mv[::3])); rows += [strip(g[:len(g) // 2], 8), strip(g[len(g) // 2:], 8)]
# the aura: out, and away
time.sleep(1); hold(0x56, 0x2f, .5); time.sleep(3); g = film(.3); threading.Thread(target=hold, args=(0x56, 0x2f, .4)).start(); g += film(2.4); rows += [strip(g[:len(g) // 2], 8), strip(g[len(g) // 2:], 8)]
cv2.imwrite(sys.argv[1], np.vstack(rows))
