"""Runners followed out past where the world stands still (server.properties simulation-distance), and somebody walking with their hands in their pockets, frame by frame:  python far.py out.png"""
import re, sys, time, math, cv2, numpy as np
import lab, play, still
h = play.window(int((lab.LAB / 'LabA/pid').read_text())); log = lab.LAB / 'server/out.log'; got = []
def ask(cmd, wait=.3):
    n = log.stat().st_size; lab.say(cmd); time.sleep(wait)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); return f.read()
def about(): return {n: (int(x), int(z), how.strip()) for n, x, z, how in re.findall(r': (\S+ \S+) (-?\d+), -?\d+, (-?\d+) ?([^\n]*)', ask('execute in kata_core:town run kata rovers', .4))}
X, Z = -60, -128; ask('gamemode spectator LabA'); ask(f'execute in kata_core:town run tp LabA {X} 90 {Z} 0 40'); time.sleep(14); was = about(); far = moved = 0
for i in range(10):
    time.sleep(2); now = about()
    for n, (x, z, how) in now.items():
        d = max(abs(x - X), abs(z - Z))
        if n in was and d > 64: far += 1; m = math.dist((x, z), was[n][:2]); moved += m > 4 or 'standing' in how; print(f'{n} {d} off, {m:.0f} on in two seconds, {how}')
    was = now
print(f'{moved} of {far} seen past 64 blocks were going (or stood on purpose)')
