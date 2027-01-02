"""What both lab screens hear of staged blows (clients started with -Dkata.sounds=true):  python heard.py"""
import ctypes, re, time
import lab, play
u = ctypes.windll.user32; h = play.window(int((lab.LAB / 'LabA/pid').read_text())); w = 'execute in kata_core:town run '; at = (360 << 16) | 640; say = lab.say
X, Y, Z = 6000 + int(time.time()) % 40 * 14, 151, 9900
logs = {n: lab.LAB / n / 'logs/latest.log' for n in ('LabA', 'LabB')}; size = {}
def mark(): size.update({n: f.stat().st_size for n, f in logs.items()})
def told(name):
    print(f'-- {name}')
    for n, f in logs.items():
        with f.open('rb') as q: q.seek(size[n]); t = q.read().decode(errors='ignore')
        r = re.findall(r'(\d\d:\d\d:\d\d)\].*?SFX (play|once) (\S+)(?: fight/\S*?(\d+))?', t); print('  ', n, ' '.join(('(' + s + ')') if k == 'once' else s + '#' + i for _, k, s, i in r) or 'nothing')
def click(hold=.05): u.PostMessageW(ctypes.c_void_p(h), 0x201, 1, at); time.sleep(hold); u.PostMessageW(ctypes.c_void_p(h), 0x202, 0, at)
def put(n=1.5, two=False, more=''):
    global Z; Z += 12; say(w + 'kill @e[tag=sfx]'); say(w + f'fill {X - 7} {Y - 1} {Z - 6} {X + 7} {Y - 1} {Z + 10} stone'); say(w + f'tp LabB {X - 4} {Y} {Z + 1} -90 8')
    say(w + f'summon kata_core:dummy {X} {Y} {Z + n} {{Tags:["sfx","B"],Acting:1b,Respawn:0b,Rotation:[180f,0f]{more}}}')
    if two: say(w + f'summon kata_core:dummy {X} {Y} {Z} {{Tags:["sfx","A"],Acting:1b,Respawn:0b,Rotation:[0f,0f]}}'); say(w + f'tp LabA {X + 4} {Y} {Z + 1} 90 8')
    else: say(w + f'tp LabA {X} {Y} {Z} 0 12')
    time.sleep(1.5)
say('gamemode survival LabA'); say('gamemode survival LabB'); say(w + f'forceload add {X - 8} {Z} {X + 8} {Z + 160}')
def strike(m): say(f'kata act @e[tag=A,limit=1] strike "{m}" @e[tag=B,limit=1]')
put(); time.sleep(1.5); mark(); [(click(), time.sleep(.3)) for _ in range(6)]; time.sleep(1); told('your own six light punches')
put(); mark(); click(.6); time.sleep(1.8); told('your own held heavy')
put(two=True); mark(); [(strike('taijutsu:one_two'), time.sleep(1.1)) for _ in range(3)]; time.sleep(.5); told("somebody else's three jabs")
put(two=True); mark(); strike('taijutsu:leg_reap'); time.sleep(1.8); told("somebody else's leg reap")
put(two=True); say('kata act @e[tag=B,limit=1] guard @e[tag=A,limit=1] 60'); time.sleep(.4); mark(); strike('taijutsu:one_two'); time.sleep(1); told('a jab on a guard')
put(); mark(); say(f'execute positioned {X} {Y} {Z} rotated 0 0 run kata knock @e[tag=B] 0.9 0.5'); time.sleep(2); told('sent flying')
put(n=1.2); time.sleep(.5); mark(); say('execute as LabA at @s run kata finisher last_word @e[tag=B,limit=1]'); time.sleep(6); told('a finisher')
say(w + 'kill @e[tag=sfx]')
