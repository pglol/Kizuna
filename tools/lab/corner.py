"""LabA killed in the open, against a wall, in an alley a block and a half wide, in a corner with a roof on, and off a ledge:  python corner.py out.png"""
import sys, time, cv2, numpy as np, lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); T = 'execute in kata_core:town run '; say = lab.say; X, Y, Z = 6000, 151, 6700; rows = []
for c in ('gamerule doImmediateRespawn true', 'gamemode spectator LabA', 'time set 6000', T + f'tp LabA {X} {Y + 4} {Z}'): say(c)
time.sleep(4); B = 'minecraft:bricks'
for a in (f'{X - 6} {Y - 1} {Z - 6} {X + 45} {Y - 1} {Z + 6} kata:floor_shop', f'{X + 9} {Y} {Z + 1} {X + 14} {Y + 5} {Z + 1} {B}', f'{X + 18} {Y} {Z + 1} {X + 24} {Y + 6} {Z + 1} {B}', f'{X + 18} {Y} {Z - 2} {X + 24} {Y + 6} {Z - 2} {B}', f'{X + 28} {Y} {Z - 3} {X + 28} {Y + 3} {Z + 3} {B}', f'{X + 28} {Y} {Z + 1} {X + 34} {Y + 3} {Z + 1} {B}', f'{X + 28} {Y + 4} {Z - 3} {X + 34} {Y + 4} {Z + 1} {B}'): say(T + 'fill ' + a)
for x, z in ((0, 0), (11.5, .4), (21.5, -.5), (29.6, .3), (45.6, 0)):
    time.sleep(3); say('gamemode survival LabA'); say('attribute LabA minecraft:generic.gravity base set 0.08'); say(T + f'tp LabA {X + x} {Y} {Z + z} 0 5'); time.sleep(6); say('gamerule doImmediateRespawn false'); time.sleep(.1); say('kill LabA'); t0 = time.time(); got = []
    for t in (.15, .4, .7, 1.2, 3): time.sleep(max(0, t - (time.time() - t0))); got.append(cv2.resize(still.grab(h), (512, 288)))
    rows.append(np.hstack(got)); h2 = __import__('ctypes').c_void_p(h)
    for vk, sc in ((9, 15), (13, 28)): play.u.PostMessageW(h2, 0x100, vk, 1 | sc << 16); time.sleep(.06); play.u.PostMessageW(h2, 0x101, vk, 1 | sc << 16 | 3 << 30); time.sleep(.3)
    time.sleep(1.5)
say('gamerule doImmediateRespawn true'); cv2.imwrite(sys.argv[1], np.vstack(rows))
