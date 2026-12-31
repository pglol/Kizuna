"""Somebody from the town knocked down on a floor in the sky and into a pool beside it: is their body where they are, and how long are they down?
python falls.py out.png    (cases: once; hit again as they lie; looked away from; in water; in water and looked away from)"""
import re, sys, time, ctypes, json, cv2, numpy as np
import lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); log = lab.LAB / 'server/out.log'; u = play.u; rows = []
def ask(cmd, wait=.12):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
def key(vk, sc, down): u.PostMessageW(ctypes.c_void_p(h), 0x100 if down else 0x101, vk, 1 | sc << 16 | (0 if down else 3 << 30))
def typed(s):
    key(0xBF, 53, 1); time.sleep(.06); key(0xBF, 53, 0); time.sleep(.4)
    for ch in s: u.PostMessageW(ctypes.c_void_p(h), 0x102, ord(ch), 1)
    time.sleep(.1); key(0x0D, 28, 1); time.sleep(.05); key(0x0D, 28, 0); time.sleep(.3)
T = 'execute in kata_core:town '; W = '@e[tag=fallen,limit=1]'
def shot(): a = still.grab(h); return cv2.resize(a[110:630, 240:1040], (400, 260))
def look(away=False): ask(T + f'run tp LabA -40 153.6 -92 {180 if away else 0} 22', .05)
ask('gamemode spectator LabA'); ask('time set 6000'); ask(T + 'run tp LabA -40 153.6 -92 0 22', 3)
ask(T + 'run fill -52 146 -92 -28 150 -76 minecraft:stone', .4); ask(T + 'run fill -39 148 -91 -29 150 -77 minecraft:water', .4); ask(T + 'run kill @e[tag=fallen]'); ask(T + 'run tp LabA -60 90 -128 0 40', 5)
ask(T + 'positioned -60 66 -128 run tag @e[type=kata_core:dummy,sort=nearest,limit=1] add fallen', .3); look(); ask(T + f'run tp {W} -46 151.2 -84 180 0', 1); who = ask(f'data get entity {W} Pos'); print(who[-160:])
if 'No entity' in who: ask(T + 'run summon kata_core:dummy -46 151.2 -84 {Tags:["fallen"],CustomName:\'"Nobody"\'}', .5)
typed('ktrace')
for name, x, hits, away in (('once', -46, 1, 0), ('hit again', -46, 2, 0), ('looked away', -46, 2, 1), ('water', -34, 1, 0), ('water, away', -34, 1, 1)):
    look(); ask(T + f'run tp {W} {x} 151.2 -84 180 0', 1.2); typed('ktrace mark ' + name); got = [shot()]
    ask(T + f'rotated 0 0 run kata knock {W} 0.35 0.3', .5); got.append(shot())
    if away: look(True)
    if hits > 1: time.sleep(.5); ask(T + f'rotated 180 0 run kata knock {W} 0.35 0.3', .4)
    if away: time.sleep(3.2); look(); time.sleep(.2); got += [shot()] * 1
    while len(got) < 7: got.append(shot()); time.sleep(.42)
    rows.append(np.hstack(got[:7]))
typed('ktrace'); cv2.imwrite(sys.argv[1], np.vstack(rows))
