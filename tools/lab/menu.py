"""Clicks in LabA's open menu and takes pictures: python menu.py <out.png> [x,y ...]   (x, y in the window's 1280x720; key:K presses K)"""
import sys, time, cv2, numpy as np
import lab, play
a = play.Player(int((lab.LAB / 'LabA/pid').read_text())); shots = []
def shot(): g = play.Grab(a); shots.append(g.frame()); g.close()
for w in sys.argv[2:]:
    if w.startswith('key:'):
        vk = 0x1B if w[4:] == 'esc' else ord(w[4:]); sc = play.u.MapVirtualKeyW(vk, 0)
        play.u.PostMessageW(a.h, 0x100, vk, 1 | sc << 16); time.sleep(.05); play.u.PostMessageW(a.h, 0x101, vk, 0xC0000001 | sc << 16)
    else:
        x, y = map(int, w.split(',')); at = y << 16 | x
        ox, oy, *_ = a.rect(); play.u.SetCursorPos(ox + x, oy + y); play.u.PostMessageW(a.h, 0x200, 0, at); time.sleep(.15)
        play.u.PostMessageW(a.h, 0x201, 1, at); time.sleep(.06); play.u.PostMessageW(a.h, 0x202, 0, at)
    time.sleep(.6); shot()
cv2.imwrite(sys.argv[1], np.vstack([s[60:660, 620:] for s in shots]))
