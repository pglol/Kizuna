"""Plays a lab client the way a person does: real key presses, clicks and mouse movement, and a recorder.

Input only goes out while the lab window is in front. The moment it isn't (you clicked something else),
every held key is let go and Stopped is raised: it never types into another window.
"""
import ctypes, queue, threading, time
from ctypes import wintypes as W
import cv2, numpy as np
import lab

lab.all_cores()

u, g = ctypes.WinDLL('user32', use_last_error=True), ctypes.WinDLL('gdi32')
u.SetProcessDPIAware()
for f, r, a in ((u.GetForegroundWindow, W.HWND, []), (u.GetDC, W.HDC, [W.HWND]), (u.ReleaseDC, ctypes.c_int, [W.HWND, W.HDC]), (g.CreateCompatibleDC, W.HDC, [W.HDC]),
        (g.CreateCompatibleBitmap, W.HBITMAP, [W.HDC, ctypes.c_int, ctypes.c_int]), (g.SelectObject, W.HGDIOBJ, [W.HDC, W.HGDIOBJ]), (g.DeleteObject, W.BOOL, [W.HGDIOBJ]), (g.DeleteDC, W.BOOL, [W.HDC]),
        (g.BitBlt, W.BOOL, [W.HDC] + [ctypes.c_int] * 4 + [W.HDC, ctypes.c_int, ctypes.c_int, W.DWORD]),
        (g.GetDIBits, ctypes.c_int, [W.HDC, W.HBITMAP, W.UINT, W.UINT, ctypes.c_void_p, ctypes.c_void_p, W.UINT]),
        (u.SetWindowPos, W.BOOL, [W.HWND, W.HWND] + [ctypes.c_int] * 4 + [W.UINT]), (u.SetForegroundWindow, W.BOOL, [W.HWND]), (u.PostMessageW, W.BOOL, [W.HWND, W.UINT, W.WPARAM, W.LPARAM]),
        (u.GetWindowThreadProcessId, W.DWORD, [W.HWND, ctypes.POINTER(W.DWORD)])):
    f.restype, f.argtypes = r, a

class Stopped(Exception): pass

class MI(ctypes.Structure): _fields_ = [('dx', W.LONG), ('dy', W.LONG), ('data', W.DWORD), ('flags', W.DWORD), ('time', W.DWORD), ('x', ctypes.c_void_p)]
class KI(ctypes.Structure): _fields_ = [('vk', W.WORD), ('scan', W.WORD), ('flags', W.DWORD), ('time', W.DWORD), ('x', ctypes.c_void_p)]
class IU(ctypes.Union): _fields_ = [('mi', MI), ('ki', KI)]
class INPUT(ctypes.Structure): _fields_ = [('type', W.DWORD), ('u', IU)]

SCAN = dict(zip('1234567890', range(2, 12))) | dict(zip('qwertyuiop', range(16, 26))) | dict(zip('asdfghjkl', range(30, 39))) | dict(zip('zxcvbnm', range(44, 51))) \
    | {'esc': 1, 'ctrl': 29, 'shift': 42, 'alt': 56, 'space': 57, 'enter': 28, 'tab': 15, '/': 53, 'f1': 59, 'f3': 61, 'grave': 41}
MOUSE = {'left': (2, 4), 'right': (8, 16), 'side': (0x80, 0x100)}

def _send(i): u.SendInput(1, ctypes.byref(i), ctypes.sizeof(INPUT))

def idle():
    """Seconds since anyone last touched the mouse or keyboard."""
    class L(ctypes.Structure): _fields_ = [('s', W.UINT), ('t', W.DWORD)]
    l = L(8, 0); u.GetLastInputInfo(ctypes.byref(l))
    return (ctypes.windll.kernel32.GetTickCount() - l.t) / 1000

def window(pid):
    found = []
    @ctypes.WINFUNCTYPE(W.BOOL, W.HWND, W.LPARAM)
    def each(h, _):
        p = W.DWORD(); u.GetWindowThreadProcessId(h, ctypes.byref(p))
        if p.value == pid and u.IsWindowVisible(h): found.append(h)
        return True
    u.EnumWindows(each, 0)
    return found[0] if found else None

def who():
    """The program whose window is in front (its file name only)."""
    h, p, b, n = u.GetForegroundWindow(), W.DWORD(), ctypes.create_unicode_buffer(400), W.DWORD(400)
    u.GetWindowThreadProcessId(h, ctypes.byref(p)); k = ctypes.WinDLL('kernel32'); k.OpenProcess.restype = W.HANDLE
    o = W.HANDLE(k.OpenProcess(0x1000, False, p.value)); k.QueryFullProcessImageNameW(o, 0, b, ctypes.byref(n)); k.CloseHandle(o)
    return f'{b.value.split(chr(92))[-1]} {p.value}'

class Player:
    def __init__(self, pid):
        self.pid, self.h, self.held = pid, window(pid), set()
        if not self.h: raise SystemExit('no game window')

    def front(self):
        if u.GetForegroundWindow() == self.h: return
        u.ShowWindow(self.h, 9)
        u.keybd_event(0x12, 0, 0, 0); u.keybd_event(0x12, 0, 2, 0)  # Windows only hands focus over to whoever last had input
        u.SetForegroundWindow(self.h)
        time.sleep(0.4)
        if u.GetForegroundWindow() != self.h: raise Stopped("couldn't bring the game to the front")

    def enter(self):
        """Click into the game, as you would: it takes the pointer, so later clicks can't land on another window."""
        self.front(); x, y, w, h = self.rect(); u.SetCursorPos(x + w // 2, y + h // 2); time.sleep(0.05); self.tap('left', then=0.3)

    def ok(self):
        end = time.perf_counter() + 0.3
        while not u.GetForegroundWindow() and time.perf_counter() < end: time.sleep(0.005)  # between windows for a moment: nobody's in front
        if u.GetForegroundWindow() != self.h:
            self.release()
            raise Stopped(f'the game is no longer in front ({who()} is)')

    def _key(self, k, down):
        if k in MOUSE: _send(INPUT(0, IU(mi=MI(0, 0, 1 if k == 'side' else 0, MOUSE[k][0 if down else 1], 0, None))))
        else: _send(INPUT(1, IU(ki=KI(0, SCAN[k], 8 | (0 if down else 2), 0, None))))

    def down(self, *ks):
        self.ok()
        for k in ks: self._key(k, True); self.held.add(k)

    def up(self, *ks):
        for k in ks: self._key(k, False); self.held.discard(k)

    def release(self): self.up(*list(self.held))

    def wait(self, s):
        end = time.perf_counter() + s
        while (left := end - time.perf_counter()) > 0:
            self.ok(); time.sleep(min(left, 0.02))

    def tap(self, *ks, s=0.05, then=0.0):
        self.down(*ks); self.wait(s); self.up(*ks); self.wait(then)

    def turn(self, yaw, pitch=0.0, s=0.25):
        """Look by degrees, as a hand moves the mouse (0.15 deg a count at the default sensitivity)."""
        n = max(1, int(s / 0.01)); done = [0, 0]
        for i in range(1, n + 1):
            k = i / n; k = k * k * (3 - 2 * k)
            want = [round(yaw / 0.15 * k), round(pitch / 0.15 * k)]
            self.ok(); _send(INPUT(0, IU(mi=MI(want[0] - done[0], want[1] - done[1], 0, 1, 0, None)))); done = want
            time.sleep(0.01)

    def type(self, text):
        """Into the game's chat."""
        self.tap('t', then=0.25)
        for c in text:
            for up in (0, 2):
                self.ok(); _send(INPUT(1, IU(ki=KI(0, ord(c), 4 | up, 0, None))))
            time.sleep(0.01)
        self.wait(0.1); self.tap('enter', then=0.25)

    def rect(self):
        r, p = W.RECT(), W.POINT()
        u.GetClientRect(self.h, ctypes.byref(r)); u.ClientToScreen(self.h, ctypes.byref(p))
        return p.x, p.y, r.right, r.bottom

def place(player, x, y):
    """Put a window's picture at x, y on the screen, over everything (so nothing covers the recording)."""
    r, c = W.RECT(), player.rect(); u.GetWindowRect(player.h, ctypes.byref(r))
    u.SetWindowPos(player.h, W.HWND(-1), x - (c[0] - r.left), y - (c[1] - r.top), 0, 0, 0x0011)

def unplace(player): u.SetWindowPos(player.h, W.HWND(-2), 0, 0, 0, 0, 0x0013)

class Grab:
    """The game's picture, off the screen."""
    def __init__(self, player, width=None):
        self.x, self.y, self.w, self.h = player.rect()
        self.w = width or self.w
        self.w -= self.w % 2; self.h -= self.h % 2
        self.s = u.GetDC(None); self.d = g.CreateCompatibleDC(self.s); self.b = g.CreateCompatibleBitmap(self.s, self.w, self.h); g.SelectObject(self.d, self.b)
        self.head = (ctypes.c_byte * 40)(); np.frombuffer(self.head, np.int32)[:3] = (40, self.w, -self.h); np.frombuffer(self.head, np.int16)[6:8] = (1, 32)
    def frame(self):
        g.BitBlt(self.d, 0, 0, self.w, self.h, self.s, self.x, self.y, 0x00CC0020)
        a = np.empty((self.h, self.w, 4), np.uint8)
        g.GetDIBits(self.d, self.b, 0, self.h, a.ctypes.data_as(ctypes.c_void_p), self.head, 0)
        return a[:, :, :3].copy()
    def close(self): g.DeleteObject(self.b); g.DeleteDC(self.d); u.ReleaseDC(None, self.s)

def writer(path, fps, size):
    v = cv2.VideoWriter(str(path), cv2.CAP_MSMF, cv2.VideoWriter_fourcc(*'H264'), fps, size)
    return v if v.isOpened() else cv2.VideoWriter(str(path), cv2.VideoWriter_fourcc(*'mp4v'), fps, size)

class Recorder(threading.Thread):
    """Records one or more windows side by side, steadily. times: when each frame was really taken (s since start)."""
    def __init__(self, players, path, fps=60):
        super().__init__(daemon=True)
        self.ps, self.path, self.fps, self.on, self.times = players, path, fps, True, []
        self.q = queue.Queue(600)
    def encode(self):
        out = None
        while (it := self.q.get()) is not None:
            fs, k = it; f = np.hstack(fs) if len(fs) > 1 else fs[0]
            if out is None: out = writer(self.path, self.fps, (f.shape[1], f.shape[0]))
            for _ in range(k): out.write(f)
        if out: out.release()
    def run(self):
        ctypes.WinDLL('winmm').timeBeginPeriod(1)
        cams = [Grab(self.ps[0], sum(p.rect()[2] for p in self.ps))]  # (they stand side by side: one grab, one moment)
        e = threading.Thread(target=self.encode); e.start()
        self.t0 = time.perf_counter(); n = 0
        while self.on:
            fs = [c.frame() for c in cams]; t = time.perf_counter() - self.t0
            k = max(1, int(t * self.fps) + 1 - n); n += k; self.times += [t] * k
            self.q.put((fs, k))
            time.sleep(max(0, n / self.fps - (time.perf_counter() - self.t0)))
        self.q.put(None); e.join()
        for c in cams: c.close()
    def __enter__(self): self.start(); time.sleep(0.3); return self
    def __exit__(self, *a): self.on = False; self.join()
    def now(self): return time.perf_counter() - self.t0
    def real(self): return len(set(self.times)) / max(self.times[-1], 1e-6) if self.times else 0
