"""Does a strike carry LabA through whoever it's for? Run at them, jumped at them and stood right by them, then measured off its own recording:
python through.py play      about a minute, LabA being kicked at the end so the recording's written     python through.py <replay.mcpr>   what came of it"""
import collections, ctypes, math, pathlib, sys, time
import lab, play
sys.path.insert(0, str(pathlib.Path(__file__).parent / 'trailer')); import tape
KINDS = ['run heavy', 'run light', 'leap heavy', 'close heavy']
def run():
    u = ctypes.windll.user32; h = play.window(int((lab.LAB / 'LabA/pid').read_text())); w = 'execute in kata_core:town run '; X, Y, Z = 6000, 151, 6200; at = (360 << 16) | 640; rec = lab.LAB / 'LabA/replay_recordings'; was = set(rec.glob('*.mcpr'))
    K = {'w': (0x57, 17), 'space': (0x20, 57), 'ctrl': (0x11, 29)}; say = lab.say
    def key(k, down): vk, sc = K[k]; u.PostMessageW(ctypes.c_void_p(h), 0x100 if down else 0x101, vk, 1 | sc << 16 | (0 if down else 3 << 30))
    def click(hold): u.PostMessageW(ctypes.c_void_p(h), 0x201, 1, at); time.sleep(hold); u.PostMessageW(ctypes.c_void_p(h), 0x202, 0, at)
    say('gamemode survival LabA'); say(w + f'tp LabA {X} {Y + 1} {Z} 0 5'); time.sleep(4); say(w + f'fill {X - 12} {Y - 1} {Z - 12} {X + 12} {Y - 1} {Z + 24} kata:floor_shop')
    for i in range(20):
        k = KINDS[i % 4]; far = 1.1 if k == 'close heavy' else {'run heavy': 5, 'run light': 3.8, 'leap heavy': 4.4}[k]
        say('execute in kata_core:town run kill @e[tag=thru]'); say(w + f'tp LabA {X} {Y} {Z} 0 5'); say(w + f'summon kata_core:dummy {X} {Y} {Z + far} {{Tags:["thru"],Acting:1b,Rotation:[180f,0f]}}'); time.sleep(.9); say(f'execute as LabA at @s run playsound kata:stage.k{i} master @s')
        if far > 2: key('ctrl', 1); key('w', 1); time.sleep(.42)
        if 'leap' in k: key('space', 1); time.sleep(.12); key('space', 0)
        click(.3 if 'leap' in k else .5 if 'heavy' in k else .05); time.sleep(.35)
        if far > 2: key('w', 0); key('ctrl', 0)
        time.sleep(1.1)
    say('execute in kata_core:town run kill @e[tag=thru]'); say('kick LabA'); t = time.time()
    while not (new := set(rec.glob('*.mcpr')) - was):
        if time.time() - t > 40: sys.exit('no recording')
        time.sleep(.5)
    time.sleep(2); return new.pop()
def measure(f):
    T = tape.Tape(f); marks = sorted((t, int(e[1:])) for t, k, e, _ in T.events if k == 'scene' and str(e)[0] == 'k'); got = collections.defaultdict(list)
    for (t, i), nxt in zip(marks, [q[0] for q in marks[1:]] + [marks[-1][0] + 3000]):
        hit = [(q, e) for q, k, e, a in T.events if k == tape.HIT and t <= q < nxt and e != T.me]
        if not hit: got[KINDS[i % 4]].append(None); continue
        q, e = hit[0]; a, b = T.at(T.me, t), T.at(e, t); d = [b[0] - a[0], b[2] - a[2]]; n = math.hypot(*d); gap = lambda s: ((T.at(e, s)[0] - T.at(T.me, s)[0]) * d[0] + (T.at(e, s)[2] - T.at(T.me, s)[2]) * d[1]) / n
        got[KINDS[i % 4]].append(round(min(gap(q + s) for s in range(0, 601, 50)), 2))
    for k in KINDS: v = [x for x in got[k] if x is not None]; print(f'{k:12} landed {len(v)}/{len(got[k])}  went past {sum(x < 0 for x in v)}  nearest {sorted(v)}')
if __name__ == '__main__': f = run() if sys.argv[1] == 'play' else sys.argv[1]; print(f); measure(f)
