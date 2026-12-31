"""LabA tries seats, one after another, while LabB looks on from the front and the side; the keys go to its window alone, so the mouse stays yours:  python sits.py out.png seat seat ..."""
import ctypes, sys, time, math, cv2, numpy as np
import lab, play, still
u = ctypes.windll.user32; h = play.window(int((lab.LAB / 'LabA/pid').read_text())); w = 'execute in kata_core:town run '; X, Y, Z = 6000, 150, 5900
def click(down, up, wp): u.PostMessageW(ctypes.c_void_p(h), down, wp, (360 << 16) | 640); time.sleep(.08); u.PostMessageW(ctypes.c_void_p(h), up, 0, (360 << 16) | 640)
def key(vk, sc): u.PostMessageW(ctypes.c_void_p(h), 0x100, vk, 1 | sc << 16); time.sleep(.06); u.PostMessageW(ctypes.c_void_p(h), 0x101, vk, 1 | sc << 16 | 3 << 30)
b = play.window(int((lab.LAB / 'LabB/pid').read_text()))
out, *names = sys.argv[1:]; rows = []
lab.say(w + f'tp LabA {X} {Y + 3} {Z}'); lab.say('gamemode creative LabA'); lab.say('gamemode spectator LabB'); time.sleep(3); lab.say(w + f'fill {X - 4} {Y} {Z - 6} {X + 4 * len(names) + 4} {Y} {Z + 6} kata:floor_shop')
lab.say(w + f'fill {X - 4} {Y + 1} {Z - 6} {X + 4 * len(names) + 4} {Y + 6} {Z + 6} air')
for i, n in enumerate(names): lab.say(w + f'setblock {X + 4 * i} {Y + 1} {Z} kata:{n}[facing=north]')
for i, n in enumerate(names):
    x = X + 4 * i; got = []; lab.say(w + f'tp LabA {x + .5} {Y + 1} {Z - 3} 180 0'); time.sleep(.9)
    lab.say(w + f'tp LabA {x + .5} {Y + 1} {Z - 1.2} 0 45'); time.sleep(1); key(0x46, 0x21); time.sleep(.3)
    for dx, dz, yaw in ((-1.1, -1.7, -33), (1.9, 0, 90)): lab.say(w + f'tp LabB {x + .5 + dx} {Y + .9} {Z + .5 + dz} {yaw} 18'); time.sleep(1.1); got.append(still.grab(b))
    row = np.hstack([cv2.resize(g[int(g.shape[0] * .08):int(g.shape[0] * .92), int(g.shape[1] * .18):int(g.shape[1] * .82)], (480, 360)) for g in got]); cv2.putText(row, n, (8, 30), 0, .9, (0, 0, 255), 2); rows.append(row)
if len(rows) % 2: rows.append(np.zeros_like(rows[0]))
cv2.imwrite(out, np.vstack([np.hstack(rows[i:i + 2]) for i in range(0, len(rows), 2)]))
# out of a crouch, and swinging at the air while sat: neither may show
x = X + 1.5 - 1; got = []; lab.say(w + f'tp LabA {x} {Y + 1} {Z - 3} 180 0'); time.sleep(1); lab.say(w + f'tp LabA {x} {Y + 1} {Z - 1.2} 0 27'); lab.say(w + f'tp LabB {x - 1.1} {Y + .9} {Z - 1.2} -33 18'); time.sleep(1)
u.PostMessageW(ctypes.c_void_p(h), 0x100, 0x11, 1 | 0x1d << 16); time.sleep(.5); got.append(still.grab(b)); key(0x46, 0x21); time.sleep(1.2); got.append(still.grab(b)); u.PostMessageW(ctypes.c_void_p(h), 0x101, 0x11, 1 | 0x1d << 16 | 3 << 30); time.sleep(.6); got.append(still.grab(b))
click(0x201, 0x202, 1); time.sleep(.12); got.append(still.grab(b)); time.sleep(.3); got.append(still.grab(b)); u.PostMessageW(ctypes.c_void_p(h), 0x100, 0x11, 1 | 0x1d << 16); time.sleep(.2); u.PostMessageW(ctypes.c_void_p(h), 0x101, 0x11, 1 | 0x1d << 16 | 3 << 30); time.sleep(.8); got.append(still.grab(b))
row = np.hstack([cv2.resize(g[int(g.shape[0] * .08):int(g.shape[0] * .92), int(g.shape[1] * .18):int(g.shape[1] * .82)], (480, 360)) for g in got[:3]]), np.hstack([cv2.resize(g[int(g.shape[0] * .08):int(g.shape[0] * .92), int(g.shape[1] * .18):int(g.shape[1] * .82)], (480, 360)) for g in got[3:]]); cv2.imwrite(out.replace('.png', '_crouch.png'), np.vstack(row))
