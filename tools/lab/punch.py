"""LabA hits a car, LabB behind it:  python punch.py out.png"""
import ctypes, sys, time, cv2, numpy as np, lab, play, still
u = ctypes.windll.user32; a, b = (play.window(int((lab.LAB / f'Lab{n}/pid').read_text())) for n in 'AB'); w = 'execute in kata_core:town run '; X, Y, Z = 6000, 151, 5960; at = (360 << 16) | 640; L = lab.LAB / 'server/out.log'
for c in ('gamemode spectator LabB', 'gamemode survival LabA', w + f'tp LabA {X} {Y + 2} {Z}'): lab.say(c)
time.sleep(2.5); lab.say(w + f'fill {X - 9} {Y - 1} {Z - 9} {X + 9} {Y - 1} {Z + 9} kata:floor_shop'); lab.say(w + f'execute positioned {X} {Y} {Z - 4} rotated 0 0 run kata car put van olive driver'); time.sleep(.6)
lab.say(w + f'tp LabA {X} {Y} {Z - 1.35} 0 15'); lab.say(w + f'tp LabB {X - 2.6} {Y} {Z - 3.4} -40 14'); time.sleep(2.5); got = []
for i in range(4):
    u.PostMessageW(ctypes.c_void_p(a), 0x201, 1, at); time.sleep(.06); u.PostMessageW(ctypes.c_void_p(a), 0x202, 0, at)
    for _ in range(2): time.sleep(.22); got.append(cv2.resize(still.grab(b), (480, 270)))
    time.sleep(.5)
lab.say(w + f'data get entity @e[type=kata:car,limit=1,sort=nearest,x={X},y={Y},z={Z}] hurt'); time.sleep(.6); print(L.read_text(errors='ignore').splitlines()[-1][:400])
cv2.imwrite(sys.argv[1], np.vstack([np.hstack(got[:4]), np.hstack(got[4:])]))
