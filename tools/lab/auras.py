"""Auras in the game, on LabA, without the mouse:  python auras.py out.png form,colour ...   (coming out, stood, run, struck, burst)
LabA's options have to have attack on ] for it (key_key.attack:key.keyboard.right.bracket)."""
import sys, time, ctypes, cv2, numpy as np
import lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); u = play.u; rows = []
def key(vk, sc, down): u.PostMessageW(ctypes.c_void_p(h), 0x100 if down else 0x101, vk, 1 | sc << 16 | (0 if down else 3 << 30))
def tap(vk, sc, long=.06): key(vk, sc, 1); time.sleep(long); key(vk, sc, 0)
V, P, W, T, F5 = (0x56, 47), (0xDD, 27), (0x57, 17), (0xBF, 53), (0x74, 63)
def typed(s):
    tap(*T); time.sleep(.35)
    for ch in s: u.PostMessageW(ctypes.c_void_p(h), 0x102, ord(ch), 1)
    time.sleep(.1); tap(0x0D, 28); time.sleep(.3)
def shot(): a = still.grab(h); t, w = a.shape[:2]; return cv2.resize(a[t // 8:t * 7 // 8, w // 2 - t * 5 // 8:w // 2 + t // 8], (400, 400))
def put(): lab.say('execute in kata_core:town positioned -66 0 -80 positioned over motion_blocking run tp LabA ~ ~ ~ -90 5')
lab.say('gamemode survival LabA'); lab.say('time set 6000'); lab.say('effect clear LabA'); lab.say('effect give LabA resistance 300 4 true'); lab.say('kata aura give LabA all'); put(); time.sleep(4)
tap(*F5); time.sleep(.2); tap(*F5); time.sleep(.3)
for x in sys.argv[2:]:
    for n in x.split(','): typed('aura ' + n)
    got = []; key(*V, 1); time.sleep(.5)
    for _ in range(2): got.append(shot()); time.sleep(.12)
    key(*V, 0); time.sleep(1.6); got.append(shot()); time.sleep(.4); got.append(shot())
    key(*W, 1); key(0x10, 42, 1); time.sleep(.8); got.append(shot()); key(0x10, 42, 0); key(*W, 0); time.sleep(.5)
    for _ in range(2):
        tap(*P, long=.1)
        for _ in range(2): got.append(shot()); time.sleep(.08)
        time.sleep(.5)
    tap(*V, long=.45); time.sleep(.9); key(0x10, 42, 1); key(*V, 1); time.sleep(1.75); got.append(shot()); time.sleep(.35); got.append(shot()); key(*V, 0); key(0x10, 42, 0); time.sleep(.5); tap(*V, long=.45); time.sleep(.6); put(); time.sleep(.5); rows.append(np.hstack(got))
tap(*F5)
cv2.imwrite(sys.argv[1], np.vstack(rows))
