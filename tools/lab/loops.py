"""Do the ones who run about town go up and down the same place?  python loops.py <seconds>   (each one's ups and downs of over 3 blocks, from where to where)"""
import re, sys, time, lab
log = lab.LAB / 'server/out.log'; way = {}; t0 = time.time()
while time.time() - t0 < float(sys.argv[1]):
    n = log.stat().st_size; lab.say('execute as LabA run kata rovers'); time.sleep(1)
    with open(log, encoding='utf8', errors='replace') as f: f.seek(n); txt = f.read()
    for a, x, y, z in re.findall(r'INFO\]: (?:\[[^\]]*\] )?(\S+ \S+) (-?\d+), (-?\d+), (-?\d+) ', txt): way.setdefault(a, []).append((int(x), int(y), int(z)))
for a, p in way.items():
    turns, ref, up = [], p[0][1], None; hi = lo = p[0][1]
    for q in p:
        hi, lo = max(hi, q[1]), min(lo, q[1])
        if up is not True and q[1] - lo > 3: up, hi = True, q[1]; turns.append(('up', q))
        elif up is not False and hi - q[1] > 3: up, lo = False, q[1]; turns.append(('down', q))
        if up: lo = q[1]
        elif up is False: hi = q[1]
    print(a, len(p), 'seen, went', round(sum(((b[0] - c[0]) ** 2 + (b[2] - c[2]) ** 2) ** .5 for b, c in zip(p, p[1:]))), 'blocks |', len(turns), 'turns', turns[:6])
