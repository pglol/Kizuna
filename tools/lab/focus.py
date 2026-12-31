"""Focus on, over people of the town stood and running; and somebody thrown into the back of a truck, then driven off in it.
python focus.py out.png [town | truck]     (LabA started with LAB_KEYS=key_key.kata_core.focus=key.keyboard.right.bracket; how far their heads are from the boxes they're hit by is in the trace: DRAWN)"""
import sys, time, ctypes, cv2, numpy as np
import lab, play, still
ZOOM = 'zoom' in sys.argv
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); log = lab.LAB / 'server/out.log'; u = play.u; rows = []
def ask(cmd, wait=.12):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
def key(vk, sc, down): u.PostMessageW(ctypes.c_void_p(h), 0x100 if down else 0x101, vk, 1 | sc << 16 | (0 if down else 3 << 30))
def typed(s):
    key(0xBF, 53, 1); time.sleep(.06); key(0xBF, 53, 0); time.sleep(.4)
    for ch in s: u.PostMessageW(ctypes.c_void_p(h), 0x102, ord(ch), 1)
    time.sleep(.1); key(0x0D, 28, 1); time.sleep(.05); key(0x0D, 28, 0); time.sleep(.3)
def focus(): key(0xDD, 27, 1); time.sleep(.06); key(0xDD, 27, 0)
T = 'execute in kata_core:town '; W = '@e[tag=fallen,limit=1]'
def near(): return cv2.resize(still.grab(h)[160:560, 285:995], (640, 360))
def shot(): a = still.grab(h); return cv2.resize(a[180:540, 320:960] if ZOOM else a, (640, 360))
ask('gamemode creative LabA'); ask('time set 18000')
truck = 'truck' in sys.argv
if 'town' in sys.argv: # people as they go by on the street
    import re
    ask(T + 'run tp LabA 0 72 0', 4); typed('ktrace')
    for r in range(3):
        got = []
        for i in range(3):
            ask(T + f'run execute as @e[type=kata_core:dummy,sort=random,limit=1] at @s run tp LabA ^-.5 ^ ^-2.4 ~ 4', .7); focus(); time.sleep(.75); got.append(shot()); time.sleep(1.6)
        rows.append(np.hstack(got))
    typed('ktrace'); cv2.imwrite(sys.argv[1], np.vstack(rows)); sys.exit()
ask(T + 'run tp LabA -40 151 -92 0 8', 3)
ask(T + 'run fill -52 146 -96 -28 150 -70 minecraft:stone', .4); ask(T + 'run kill @e[type=kata_core:dummy,x=-60,y=140,z=-100,dx=40,dy=30,dz=40]'); ask(T + 'run tp LabA -40 151 -92 0 8', .5)
ask(T + 'run summon kata_core:dummy -41.2 151 -88.9 {Tags:["fallen"],Rotation:[150f,0f]}'); ask(T + 'run summon kata_core:dummy -38.6 151 -89.4 {Tags:["run"],Rotation:[-30f,0f]}', 1)
typed('ktrace'); got = []
if not truck:
    for i in range(3):
        if i: ask(T + 'run tp @e[tag=run,limit=1] -37.5 151 -88.6'); ask(T + 'rotated 90 0 run kata knock @e[tag=run,limit=1] 0.3 0.25', .1)
        focus(); time.sleep(.75); got += [shot()]; time.sleep(2.6)
    rows.append(np.hstack(got)); ask(T + 'run kill @e[tag=run]'); ask('time set 6000')
ask('time set 6000')
# into the back of a truck: stood, and going (three blocks a second)
C = '@e[type=kata:car,x=-60,y=148,z=-100,dx=40,dy=6,dz=40,limit=1]'
for go in (0, 1):
    ask(T + 'run kill @e[type=kata:car,x=-60,y=148,z=-100,dx=40,dy=6,dz=40]'); ask('gamemode spectator LabA')
    ask(T + 'positioned -36.0 151 -88 rotated 0 0 run kata car put truck maroon', .3)
    ask(T + 'run tp LabA -36.5 151.8 -87.0 0 22', 1); ask(T + f'run tp {W} -34.8 151.8 -84.0 90 0', .8); ask(T + f'rotated 90 0 run kata knock {W} 0.06 0.08', .25); got = []
    for i in range(6):
        got.append(near())
        for k in range(9):
            if go: lab.say(T + f'run execute as {C} at @s run tp @s ~-.09 ~ ~')
            time.sleep(.05)
    rows += [np.hstack(got[:3]), np.hstack(got[3:])]; typed('ktrace mark truck%d' % go)
typed('ktrace'); cv2.imwrite(sys.argv[1], np.vstack(rows))
