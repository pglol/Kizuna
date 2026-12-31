"""Deaths filmed on a lit floor in the sky, a row each:  python deaths.py out.png     a fighter struck dead with only a spectator there; the one playing killed (and left lying); up again"""
import sys, time, cv2, numpy as np, lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); T = 'execute in kata_core:town run '; say = lab.say; X, Y, Z = -90, 160 + int(time.time() / 60) % 9 * 14, -84
say('time set 6000'); say('gamemode spectator LabA'); say(T + f'tp LabA {X} {Y + 9} {Z} 0 4'); time.sleep(4); say(T + f'fill -112 {Y - 1} -104 -70 {Y - 1} -60 minecraft:sea_lantern')
def shots(at, t0):
    got = []
    for t in at: time.sleep(max(0, t - (time.time() - t0))); a = still.grab(h); got.append(cv2.resize(a, (480, 270)))
    return np.hstack(got)
rows = []
say(T + f'fill {X + 3} {Y} -104 {X + 3} {Y + 4} -60 minecraft:bricks'); say(T + f'tp LabA {X} {Y + 1} {Z - 7} 0 14'); say(T + f'summon kata_core:dummy {X} {Y} {Z} {{Tags:["dd"],CustomName:\'"One"\',Mortal:1b,Respawn:0b,Rotation:[90f,0f]}}'); time.sleep(3)
say('execute as @e[tag=dd] rotated 15 0 run kata knock @s 0.7 0.45'); time.sleep(.3); say('kill @e[tag=dd]'); rows.append(shots([.15, .5, .9, 1.4, 2.5, 5], time.time()))
say('gamemode survival LabA'); say('gamerule doImmediateRespawn false'); say(T + f'tp LabA {X} {Y} {Z - 4} 0 5'); time.sleep(1.5); say('kill LabA'); t0 = time.time(); rows.append(shots([.2, .6, 1.2, 1.9, 3, 6], t0)); rows.append(shots([9, 12, 15, 17, 19, 21], t0))
say('gamerule doImmediateRespawn true'); say('attribute LabA minecraft:generic.gravity base set 0.08'); cv2.imwrite(sys.argv[1], np.vstack(rows))
time.sleep(1); say('gamerule doImmediateRespawn true') # (whoever joins next isn't left lying)
