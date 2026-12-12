"""Every move in a Kata trace, bone by bone: stutters, jumps and over-bent hinges.

Usage: python anim_report.py <trace_*.jsonl> [entity id]
  stutter: a frame turning under a third of both neighbours while they turn over 6 deg (a catch mid-swing)
  jump:    a frame turning over 3x the bigger neighbour and over 25 deg (a cut)
  bend:    an elbow or knee outside 0..150 deg
"""
import json, sys
from collections import defaultdict

path = sys.argv[1]
me = int(sys.argv[2]) if len(sys.argv) > 2 else None
rows = []
with open(path, encoding='utf-8', errors='replace') as f:
    for l in f:
        if not l.startswith('{"f"'):
            continue
        try:
            o = json.loads(l)
        except ValueError:
            continue
        if me is None and o.get('who') == 'me':
            me = o['id']
        if o['id'] == me:
            rows.append(o)
HINGES = ('RIGHT_FOREARM', 'LEFT_FOREARM', 'RIGHT_SHIN', 'LEFT_SHIN')
stats = defaultdict(lambda: defaultdict(lambda: [0, 0, 0, []]))  # move -> bone -> [stutter, jump, bend, at]
seen = defaultdict(int)
for i in range(1, len(rows) - 1):
    a, o, c = rows[i - 1], rows[i], rows[i + 1]
    mv = o.get('move') or ('parkour:' + o['parkour']['mode'] if o['parkour']['mode'] != 'NONE' else None)
    if not mv:
        continue
    if a.get('move') != o.get('move'):
        seen[mv] += 1
    t = o.get('moveT', 0)
    for b, d in o['bones'].items():
        tb, ta, tc = d['turn'], a['bones'][b]['turn'], c['bones'][b]['turn']
        s = stats[mv][b]
        if ta > 6 and tc > 6 and tb < min(ta, tc) / 3:
            s[0] += 1; s[3].append('%.2f' % t)
        if tb > 25 and tb > 3 * max(ta, tc):
            s[1] += 1; s[3].append('J%.2f' % t)
        if b in HINGES and not (-2 <= d['e'][0] <= 150):
            s[2] += 1
print('entity', me, '-', len(rows), 'frames')
print('%-34s %4s  %-14s %7s %5s %5s  at (s into the move; J = jump)' % ('move', 'done', 'bone', 'stutter', 'jump', 'bend'))
for mv in sorted(stats, key=lambda m: -sum(v[0] + v[1] for v in stats[m].values())):
    for b, (st, jp, bd, at) in sorted(stats[mv].items(), key=lambda kv: -(kv[1][0] + kv[1][1] + kv[1][2])):
        if st + jp + bd == 0:
            continue
        print('%-34s %4d  %-14s %7d %5d %5d  %s' % (mv, seen[mv], b, st, jp, bd, ' '.join(sorted(set(at)))[:60]))
