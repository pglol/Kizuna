"""LabA (recording) strikes, throws, falls and swings, so its replay can be looked at for its own moves:  python echo.py"""
import ctypes, time, lab, play
u = ctypes.windll.user32; h = play.window(int((lab.LAB / 'LabA/pid').read_text())); w = 'execute in kata_core:town run '; X, Y, Z = 6000, 151, 6100; at = (360 << 16) | 640; T0 = time.time()
K = {'w': (0x57, 17), 'space': (0x20, 57), 'g': (0x47, 34), 'a': (0x41, 30), 's': (0x53, 31)}
def note(s): print(f'{time.time() - T0:6.1f} {s}', flush=True)
def key(k, down): vk, sc = K[k]; u.PostMessageW(ctypes.c_void_p(h), 0x100 if down else 0x101, vk, 1 | sc << 16 | (0 if down else 3 << 30))
def click(n, gap=.32, hold=.05, m=0x201):
    for _ in range(n): u.PostMessageW(ctypes.c_void_p(h), m, 1, at); time.sleep(hold); u.PostMessageW(ctypes.c_void_p(h), m + 1, 0, at); time.sleep(gap)
def put(n=1.6): lab.say('execute in kata_core:town run kill @e[tag=echo]'); lab.say(w + f'tp LabA {X} {Y} {Z} 0 5'); lab.say(w + f'summon kata_core:dummy {X} {Y} {Z + n} {{Tags:["echo"]}}'); time.sleep(1.3)
lab.say('gamemode survival LabA'); lab.say(w + f'tp LabA {X} {Y + 1} {Z}'); time.sleep(2)
lab.say(w + f'fill {X - 12} {Y - 1} {Z - 12} {X + 12} {Y - 1} {Z + 24} kata:floor_shop'); lab.say(w + f'fill {X} {Y + 2} {Z + 6} {X} {Y + 12} {Z + 6} minecraft:chain[axis=y]'); time.sleep(.5)
put(); note('lights'); click(6)
put(); note('heavy'); click(1, 1.6, .9)
put(); note('knock'); lab.say(w + 'execute as @e[tag=echo] rotated 0 0 run kata knock @s 0.6 0.5'); time.sleep(3)
put(1.2); note('grab and throw'); key('g', 1); time.sleep(.08); key('g', 0); time.sleep(1.2); click(1); time.sleep(2)
lab.say(w + 'kill @e[tag=echo]'); lab.say(w + f'tp LabA {X + .5} {Y} {Z + 1} 0 0'); time.sleep(1); note('chain'); key('w', 1); time.sleep(.45); key('space', 1); time.sleep(.15); key('space', 0); time.sleep(3); key('w', 0); time.sleep(1); key('s', 1); time.sleep(1.2); key('s', 0); time.sleep(1); key('space', 1); time.sleep(.1); key('space', 0); time.sleep(1.5)
lab.say(w + f'tp LabA {X + 5} {Y + 16} {Z} 0 0'); note('long fall'); time.sleep(4); note('done')
