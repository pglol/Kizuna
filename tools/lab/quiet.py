"""Waits until nobody has touched the PC for a while, so the lab doesn't take the window from under them: python quiet.py [seconds idle] [most to wait]"""
import ctypes, sys, time
class L(ctypes.Structure): _fields_ = [('n', ctypes.c_uint), ('t', ctypes.c_uint)]
def idle():
    l = L(8, 0); ctypes.windll.user32.GetLastInputInfo(ctypes.byref(l)); return (ctypes.windll.kernel32.GetTickCount() - l.t & 0xffffffff) / 1000
want, most = (float(x) for x in (sys.argv[1:] + ['12', '80'][len(sys.argv) - 1:]))
end = time.time() + most
while idle() < want and time.time() < end: time.sleep(0.5)
print('quiet' if idle() >= want else 'in use'); sys.exit(idle() < want)
