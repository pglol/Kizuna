"""Stairs in town that somebody can't get up for want of headroom:  python headroom.py [place ...]
Every step up of a stair (a tread half a block above the last), and whether a body 1.8 tall and 0.6 wide can rise there."""
import sys, pathlib, collections, plan, kit
def boxes(a, c, memo={}):
    b = a.get(c)
    if not b: return []
    k = b[:2]
    kd = plan.kind(b[0])
    if kd == 'slab': return [(0, .5, 0, 1, 1, 1) if 'top' in b else (0, 0, 0, 1, .5, 1)]
    if kd == 'stairs': return [(0, 0, 0, 1, 1, 1)] if 'top' not in b else [(0, .5, 0, 1, 1, 1)]
    if k not in memo:
        d = kit.BLOCKS.get(b[0]) or {}; out = []
        for e in ([] if d.get('soft') or d.get('walk') else d.get('hit') or d.get('els') or []):
            p, q = (e['a'], e['b']) if isinstance(e, dict) else (e[:3], e[3:]) if len(e) == 6 else e
            if isinstance(e, dict) and (e.get('r') or e.get('ry')): continue
            t = {'north': 0, 'east': 1, 'south': 2, 'west': 3}.get(b[1], 0); (x0, y0, z0), (x1, y1, z1) = p, q
            for _ in range(t): x0, z0, x1, z1 = 16 - z1, x0, 16 - z0, x1
            out.append((x0 / 16, y0 / 16, z0 / 16, x1 / 16, y1 / 16, z1 / 16))
        memo[k] = out
    return memo[k]
names = sys.argv[1:] or sorted(f.stem for f in pathlib.Path('../../kata-mod/src/main/resources/city').glob('*.txt') if not f.stem.startswith('town') and '\n\n' in f.read_text(encoding='utf8'))
UP = {'north': (0, -1), 'south': (0, 1), 'east': (1, 0), 'west': (-1, 0)}
for n in names:
    a = plan.load(n).at; bad = collections.Counter()
    for c, b in a.items():
        if 'stair' not in b[0] and 'step' not in b[0] or b[1] not in UP: continue
        for way in (UP[b[1]],):
            x = c[0] + .5 + way[0] * -.29; z = c[2] + .5 + way[1] * -.29; feet = c[1] + 1 # (just risen onto the back half of it, most of them still over the front)
            low = min((c[1] + dy + q[1] for dy in (1, 2) for ax in {int((x - .29) // 1), int((x + .29) // 1)} for az in {int((z - .29) // 1), int((z + .29) // 1)} for q in boxes(a, (ax, c[1] + dy, az))
                if ax + q[0] < x + .29 and ax + q[3] > x - .29 and az + q[2] < z + .29 and az + q[5] > z - .29 and q[4] + c[1] + dy > feet + .1), default=99)
            if .8 < low - feet < 1.8: bad[(b[0], c, round(low - feet, 2))] += 1
    if bad: print(n, len(bad), list(bad)[:7])
