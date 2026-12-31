"""The lab client's own picture, without bringing it to the front or touching the mouse:  python still.py out.png x y z yaw pitch [more: out x y z yaw pitch]
LabA is put there as a spectator, in the town."""
import ctypes, sys, time
from ctypes import wintypes as W
import cv2, numpy as np
import lab, play
u, g = ctypes.windll.user32, ctypes.windll.gdi32
def grab(h):
    r = W.RECT(); u.GetClientRect(h, ctypes.byref(r)); w, t = r.right, r.bottom
    s = u.GetDC(None); d = g.CreateCompatibleDC(s); b = g.CreateCompatibleBitmap(s, w, t); g.SelectObject(d, b)
    u.PrintWindow(h, d, 3) # (its client area, as the screen's own compositor has it)
    head = (ctypes.c_byte * 40)(); np.frombuffer(head, np.int32)[:3] = (40, w, -t); np.frombuffer(head, np.int16)[6:8] = (1, 32); a = np.empty((t, w, 4), np.uint8)
    g.GetDIBits(d, b, 0, t, a.ctypes.data_as(ctypes.c_void_p), head, 0); g.DeleteObject(b); g.DeleteDC(d); u.ReleaseDC(None, s); return a[:, :, :3].copy()
if __name__ == '__main__':
    h = play.window(int((lab.LAB / 'LabA/pid').read_text())); a = sys.argv[1:]
    lab.say('gamemode spectator LabA')
    for i in range(0, len(a), 6):
        lab.say('execute in kata_core:town run tp LabA ' + ' '.join(a[i + 1:i + 6])); time.sleep(4 if i else 7); cv2.imwrite(a[i], grab(h))
