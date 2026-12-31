"""Every takedown, done to people already in a fighting stance, off LabA's own trace: do they land on their backs, away from whoever did it?  python onbacks.py [rounds]"""
import json, sys, time
import lab
sys.path.insert(0, str(lab.REPO / 'tools/lab/trailer')); import tape
M = [n + ':' + m['id'] for n, m in tape.moves() if m.get('takedown')]; say = lab.say; w = 'execute in kata_core:town run '; X, Y, Z = 6000 + int(time.time()) % 40 * 14, 151, 10400; W = lab.LAB / 'LabA/kata_trace'
def told(c): (W / 'command').write_text(c); time.sleep(.6)
say('gamemode spectator LabA'); say(w + f'tp LabA {X} {Y + 7} {Z - 8} 0 38'); time.sleep(4); say(w + f'fill {X - 12} {Y - 1} {Z - 6} {X + 12} {Y - 1} {Z + 10} kata:floor_shop'); time.sleep(.5); told('start'); good = {m: [0, 0] for m in M}; T = []
for r in range(int(sys.argv[1]) if sys.argv[1:] else 3):
    say('kill @e[tag=fal]'); time.sleep(.3)
    for j, m in enumerate(M):
        for who, z, y in (('A', 0, 0), ('B', 1.4, 180)): say(w + f'summon kata_core:dummy {X - 10 + j * 4} {Y} {Z + z} {{Tags:["fal","f{who}{j}"],Acting:1b,Respawn:0b,CustomName:\'"{who}{r}{j}"\',Rotation:[{y}f,0f]}}')
    time.sleep(1.8)
    for j in range(len(M)): say(f'kata act @e[tag=fA{j},limit=1] strike "taijutsu:one_two" @e[tag=fB{j},limit=1]') # (punched first: up in their stance)
    time.sleep(.9 + r * .15)
    for j, m in enumerate(M): say(f'execute as @e[tag=fA{j}] at @e[tag=fB{j}] run tp @s ~ ~ ~-1.4 0 0'); say(f'kata act @e[tag=fA{j},limit=1] strike "{m}" @e[tag=fB{j},limit=1]')
    time.sleep(1.5)
told('stop'); say('kill @e[tag=fal]'); L = {}
for l in open(max(W.glob('trace_*.jsonl'), key=lambda f: f.stat().st_mtime), encoding='utf8'):
    o = json.loads(l); L.setdefault(o.get('name', ''), []).append(o)
for n, v in L.items():
    if n[:1] != 'B': continue
    o = v[-1]; J = o['joints']; q = [J['HEAD'][i] - J['PELVIS'][i] for i in range(3)]; m = M[int(n[2:])]; flat = abs(q[1]) < 9; away = q[2] > 2 # (model space, turned 180: back is +z)
    good[m][0] += flat and away; good[m][1] += 1; T.append((m, round(q[1], 1), round(q[2], 1), round(o['bodyYaw'])))
for m, (a, b) in good.items(): print(f'{m:28} {a} of {b} on their back, away')
bad = [t for t in T if not (abs(t[1]) < 9 and t[2] > 2)]; print('not:', bad)
