"""How bodies lie after being thrown at the foot of a wall:  python bywall.py   about a minute; reads LabA's recording as bodies.py does"""
import sys, time
import lab, bodies
def run():
    w = 'execute in kata_core:town run '; X, Y, Z = 6000, 151, 7400; say = lab.say; rec = lab.LAB / 'LabA/replay_recordings'; was = set(rec.glob('*.mcpr'))
    say('gamemode spectator LabA'); say(w + f'tp LabA {X} {Y + 8} {Z - 12} 0 35'); time.sleep(4); say(w + f'fill {X - 24} {Y - 1} {Z - 16} {X + 24} {Y - 1} {Z + 16} kata:floor_shop'); say(w + f'fill {X - 20} {Y} {Z + 3} {X + 20} {Y + 3} {Z + 3} minecraft:bricks')
    for r, kind in enumerate(('knock',) * 5):
        say(w + 'kill @e[tag=slm]'); time.sleep(.3); z = Z + [.7, 1.6, -.5, 1.2, .2][r]
        for i in range(6):
            x = X - 12.5 + i * 5; say(w + f'summon kata_core:dummy {x} {Y} {z} {{Tags:["slm","v{i}"],Mortal:1b,Respawn:0b,Rotation:[180f,0f]}}')
        time.sleep(1.6)
        for i in range(6): say(f'execute as @e[tag=v{i}] rotated {i * 12 - 30 + r * 7} 0 run kata knock @s {[.9, .5, .7, 1.1, .6][r]} {[.25, .15, .4, .2, .3][r]}')
        time.sleep(.2); [say(f'kill @e[tag=v{i}]') for i in range(0, 6, 2)]
        time.sleep(6)
    say(w + 'kill @e[tag=slm]'); say('kick LabA'); t = time.time()
    while not (new := set(rec.glob('*.mcpr')) - was):
        if time.time() - t > 40: sys.exit('no recording')
        time.sleep(.5)
    time.sleep(2); return new.pop()
f = run() if len(sys.argv) < 2 else sys.argv[1]; print(f); bodies.measure(f)
import collections
for e, v in bodies.bodies(f).items(): # (each one that ended badly, moment by moment: seconds, how flat, its hips' height and how far short of the wall they are)
    K = collections.defaultdict(list)
    for q in v: K[q[2][1] if len(q[2]) > 1 else 'dead'].append(q)
    for k, w in K.items():
        if len(w) < 8 or bodies.flat(w[-1][1]) >= .7: continue
        print(e, k, f'{(w[-1][0] - w[0][0]) / 1000:.1f} s, then {(v[-1][0] - w[-1][0]) / 1000:.1f} more of it', w[-1][2], 'neck off hips', [round(w[-1][1][1][i] - w[-1][1][0][i], 2) for i in range(3)]); print('   ', *[f'{(q[0] - w[0][0]) / 1000:.1f}:{bodies.flat(q[1]):.2f},{q[1][0][1] - 151:.2f},{7403 - q[1][0][2]:.2f}' for q in w[::max(1, len(w) // 16)]])
