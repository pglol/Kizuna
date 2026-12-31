"""LabA itself using takedowns from its deck and a hold, off its own screen; then the rules: somebody in the air, and somebody only just put down:  python takes.py out.png"""
import ctypes, json, sys, time, cv2, numpy as np
import lab, play, still
u = ctypes.windll.user32; h = play.window(int((lab.LAB / 'LabA/pid').read_text())); w = 'execute in kata_core:town run '; Z = 9900; X, Y = 6000 + int(time.time()) % 40 * 14, 151; at = (360 << 16) | 640; say = lab.say; rows = []
f = lab.LAB / 'LabA/config/kizuna/kata_deck.json'; keep = f.read_text(); d = json.loads(keep)
def key(vk, sc, down): u.PostMessageW(ctypes.c_void_p(h), 0x100 if down else 0x101, vk, 1 | sc << 16 | (0 if down else 3 << 30))
def click(hold=.05): u.PostMessageW(ctypes.c_void_p(h), 0x201, 1, at); time.sleep(hold); u.PostMessageW(ctypes.c_void_p(h), 0x202, 0, at)
def g(): u.PostMessageW(ctypes.c_void_p(h), 0x204, 2, at); time.sleep(.12); u.PostMessageW(ctypes.c_void_p(h), 0x201, 3, at); time.sleep(.06); u.PostMessageW(ctypes.c_void_p(h), 0x202, 2, at); time.sleep(.05); u.PostMessageW(ctypes.c_void_p(h), 0x205, 0, at) # (guard held and a click: the grab)
def film(name, secs, n=9, wait=0):
    time.sleep(wait); t0 = time.time(); fr = []
    while time.time() - t0 < secs: fr.append((time.time() - t0, still.grab(h)))
    out = []
    for i in range(n):
        t, im = fr[i * (len(fr) - 1) // (n - 1)]; H, W = im.shape[:2]; im = cv2.resize(im[int(H * .15):int(H * .95), int(W * .1):int(W * .72)], (266, 214)); cv2.putText(im, (name + ' ' if i == 0 else '') + f'{t:.2f}', (5, 15), 0, .45, (0, 255, 255), 1); out.append(im)
    rows.append(np.hstack(out))
def put(n=1.6, more=''): global Z; Z += 12; say('execute in kata_core:town run kill @e[tag=tkn]'); say(w + f'tp LabA {X} {Y} {Z} 0 12'); say(w + f'summon kata_core:dummy {X} {Y} {Z + n} {{Tags:["tkn","B"],Acting:1b,Respawn:0b,Rotation:[180f,0f]{more}}}'); time.sleep(1.6)
try:
    d['slots'] = [['taijutsu:' + m for m in 'one_two rear_hook ankle_sweep leg_reap'.split()]] * 2 + d['slots'][2:]; f.write_text(json.dumps(d)); (lab.LAB / 'LabA/kata_trace/command').write_text('deck')
    say('gamemode spectator LabA'); say(w + f'tp LabA {X} {Y + 2} {Z + 10}'); time.sleep(3.5); say(w + f'fill {X - 7} {Y - 1} {Z - 9} {X + 7} {Y - 1} {Z + 90} kata:floor_shop'); time.sleep(.6); say(w + f'tp LabA {X} {Y} {Z + 10}'); say('gamemode survival LabA'); time.sleep(1)
    put(); [(click(), time.sleep(.27)) for _ in range(2)]; click(); film('light x3', 1.3)
    put(); click(.4); film('heavy', 1.5)
    put(1.3); g(); film('grab', .5); time.sleep(.5); click(); film('jab', .5); time.sleep(.3); g(); film('let go', .6)
    say('gamemode spectator LabA')
    def pair(more=''):
        put(1.5, more); say(w + f'summon kata_core:dummy {X} {Y} {Z} {{Tags:["tkn","A"],Acting:1b,Respawn:0b,Rotation:[0f,0f]}}'); say(w + f'tp LabA {X + 3.6} {Y - .5} {Z + .8} 90 6'); time.sleep(1.6)
    hit = lambda: say('kata act @e[tag=A,limit=1] strike "taijutsu:ankle_sweep" @e[tag=B,limit=1]')
    pair(',NoGravity:1b'); say('execute as @e[tag=B] at @s run tp @s ~ ~0.6 ~'); time.sleep(.3); hit(); film('in the air', 1.2)
    pair(); hit(); film('once', 1.4); time.sleep(1.0); hit(); film('again at once', 1.4)
finally:
    f.write_text(keep); (lab.LAB / 'LabA/kata_trace/command').write_text('deck'); say('execute in kata_core:town run kill @e[tag=tkn]')
cv2.imwrite(sys.argv[1], np.vstack(rows))
