"""The two test windows next to each other, without taking the keyboard:  python side.py"""
import ctypes, lab, play
from ctypes import wintypes as W
u = ctypes.windll.user32; r = W.RECT(); u.SystemParametersInfoW(0x30, 0, ctypes.byref(r), 0); w = (r.right - r.left) // 2; hh = min(r.bottom - r.top, int(w * 9 / 16) + 40)
for i, n in enumerate('AB'):
    h = play.window(int((lab.LAB / f'Lab{n}/pid').read_text())); u.ShowWindow(h, 4); u.SetWindowPos(W.HWND(h), W.HWND(0), r.left + i * w, r.top + (r.bottom - r.top - hh) // 2, w, hh, 0x0010)
