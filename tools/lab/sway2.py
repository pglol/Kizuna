"""LabA runs at a cable (and at a chain), jumps, hangs on and lets it die: how fast, how far, for how long.  python sway2.py"""
import ctypes, re, sys, time, math, lab, play
u = ctypes.windll.user32; h = play.window(int((lab.LAB / 'LabA/pid').read_text())); log = lab.LAB / 'server/out.log'; w = 'execute in kata_core:town run '; X, Y, Z = -60, 230, 100
K = {'w': (0x57, 17), 'space': (0x20, 57), 'ctrl': (0x11, 29)}
def key(k, down): vk, sc = K[k]; u.PostMessageW(ctypes.c_void_p(h), 0x100 if down else 0x101, vk, 1 | sc << 16 | (0 if down else 3 << 30))
lab.say('gamemode survival LabA'); lab.say('effect give LabA resistance 600 4 true'); lab.say(w + f'tp LabA {X} {Y + 1} {Z}'); time.sleep(3)
lab.say(w + f'fill {X - 9} {Y - 1} {Z - 12} {X + 9} {Y - 1} {Z + 24} minecraft:stone'); lab.say(w + f'fill {X - 9} {Y} {Z - 12} {X + 9} {Y + 12} {Z + 24} minecraft:air')
for what, rig in [q for q in (('cable', [f'fill {X - 7} {Y} {Z + 7} {X - 7} {Y + 3} {Z + 7} minecraft:stone', f'fill {X + 7} {Y} {Z + 7} {X + 7} {Y + 3} {Z + 7} minecraft:stone', f'fill {X - 6} {Y + 3} {Z + 7} {X + 6} {Y + 3} {Z + 7} kata:line_cable[axis=x]']),
        ('chain', [f'fill {X - 7} {Y} {Z + 7} {X + 7} {Y + 3} {Z + 7} minecraft:air', f'fill {X} {Y + 2} {Z + 7} {X} {Y + 10} {Z + 7} minecraft:chain[axis=y]'])) if q[0] in (sys.argv[1:] or q[0])]:
    for r in rig: lab.say(w + r)
    lab.say(w + f'tp LabA {X + .5} {Y} {Z + .5} 0 0'); time.sleep(1.2); n = log.stat().st_size; sent = []; t0 = time.time()
    plan = [(0, 'w', 1), (.75, 'space', 1), (.9, 'space', 0), (1.15, 'w', 0)] if what == 'cable' else [(0, 'w', 1), (1.0, 'space', 1), (1.15, 'space', 0), (1.75, 'w', 0)]
    while (t := time.time() - t0) < 13:
        while plan and t >= plan[0][0]: key(*plan.pop(0)[1:])
        lab.say('data get entity LabA Pos'); sent.append(t); time.sleep(.05)
    time.sleep(.6); f = open(log, encoding='utf8', errors='replace'); f.seek(n); p = [[float(v) for v in m] for m in re.findall(r'data: \[(-?[\d.]+)d, (-?[\d.]+)d, (-?[\d.]+)d\]', f.read())]
    print(what, len(sent), len(p)); q = list(zip(sent, p)); s = [(b[0], math.dist(a[1], b[1]) / max(.03, b[0] - a[0])) for a, b in zip(q[::3], q[3::3])]
    print(' top speed', round(max(v for t, v in s if t > 1.3), 1), 'blocks/s |', ' '.join(f'{t:.1f}s:z{b[2] - Z - 7:+.1f},y{b[1] - Y:.1f}' for t, b in q[::7]))
key('space', 1); time.sleep(.1); key('space', 0)
