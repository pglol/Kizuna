"""How fast the player and everyone after them really went, second by second, and how far back they were (LabA's newest trace)."""
import json, math
import lab
who = {}; new = lambda n: max((lab.LAB / n / 'kata_trace').glob('trace*'), key=lambda x: x.stat().st_mtime).open(errors='ignore')
for l in [l for n in ('LabA', 'LabB') for l in new(n) if n == 'LabA' or '"who":"npc"' in l]: # (the ones behind you are only on the other screen)
    if '"who":"me"' not in l and '"who":"npc"' not in l: continue
    try: r = json.loads(l)
    except ValueError: continue
    who.setdefault('me' if r['who'] == 'me' else f"{r.get('name')} {r['id']}", []).append((r['ms'] / 1000, r['pos'][0], r['pos'][2]))
def at(p, t):
    b = min(p, key=lambda q: abs(q[0] - t)); return b if abs(b[0] - t) < 0.3 else None
for p in who.values(): p.sort()
me = who.pop('me'); runs = [t for t in range(int(me[0][0]), int(me[-1][0])) if at(me, t) and at(me, t + 1) and 4 < math.dist(at(me, t)[1:], at(me, t + 1)[1:]) < 20]
for t in runs[-9:]:
    a, b = at(me, t), at(me, t + 1); out = f'{t} you {math.dist(a[1:], b[1:]) / (b[0] - a[0]):.1f}'
    for n, p in who.items():
        c, d = at(p, t), at(p, t + 1)
        if c and d and d[0] > c[0] and math.dist(d[1:], b[1:]) < 40: out += f' | {n} {math.dist(c[1:], d[1:]) / (d[0] - c[0]):.1f} ({math.dist(d[1:], b[1:]):.1f} away)'
    print(out)
