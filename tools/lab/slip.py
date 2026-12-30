"""While a foot's down, does it stay where it is? From LabA's latest trace (every pose as drawn): python slip.py [seconds from the end] [who: me, player, npc]"""
import glob, json, math, os, sys
import lab
f = max(glob.glob(str(lab.LAB / 'LabA/kata_trace/trace*')), key=os.path.getmtime); R = []; ONE = {}
S, FLOOR = .9375 / 16, .5
WHO = sys.argv[2] if len(sys.argv) > 2 else 'me'
def rot(e, v):
    """As the model turns a part: roll of yaw of pitch."""
    (x, y, z), (p, w, r) = v, map(math.radians, e)
    y, z = y * math.cos(p) - z * math.sin(p), y * math.sin(p) + z * math.cos(p)
    x, z = x * math.cos(w) + z * math.sin(w), -x * math.sin(w) + z * math.cos(w)
    return [x * math.cos(r) - y * math.sin(r), x * math.sin(r) + y * math.cos(r), z]
def foot(j, s):
    """Where a sole is (pixels): down is up in number, 24 is the floor, forward is minus."""
    b, o = j['bones'], j['offset']; e = lambda k: b[k]['e'] if k in b else (0, 0, 0)
    v = rot(e(s + '_SHIN'), [0, 6, 0]); v = rot(e(s + '_LEG'), [v[0], v[1] + 6, v[2]]); v = rot(e('ROOT'), [v[0], v[1] - 12, v[2]])
    return [v[0] + o[0], v[1] + 24 + o[1], v[2] + o[2]]
for l in open(f, errors='ignore'):
    if f'"who":"{WHO}"' in l and '"bones"' in l:
        try: j = json.loads(l)
        except ValueError: continue
        ONE.setdefault(j['id'], []).append((j['ms'] / 1000, j['pos'], foot(j, 'RIGHT'), foot(j, 'LEFT'), j['ground']))
R = max(ONE.values(), key=lambda q: sum(math.dist(a[1], b[1]) for a, b in zip(q, q[1:]) if math.dist(a[1], b[1]) < 2)) # (whoever went furthest)
if len(sys.argv) > 1: R = [r for r in R if r[0] > R[-1][0] - float(sys.argv[1])]
B = {}
for i in range(1, len(R) - 1):
    a, m, b = R[i - 1], R[i], R[i + 1]; dt = b[0] - a[0]
    if not 0 < dt < .12 or not (a[4] and b[4]): continue
    v = math.dist(a[1], b[1]) / dt
    if not 1 < v < 13: continue
    n = B.setdefault(int(v), [0, [], v]); n[0] += 1
    for s in (2, 3):
        if all(r[s][1] > max(r[2][1], r[3][1]) - .4 and abs(r[s][1] - 24) < FLOOR for r in (a, m, b)): n[1].append(v - (b[s][2] - a[s][2]) * S / dt)
for k in sorted(B):
    n, q, _ = B[k]; q.sort()
    if n > 15 and q: print(f'{k}-{k + 1} m/s: a foot down {len(q) / n:.2f} of the time, sliding forward at {q[len(q) // 2]:+.1f} m/s (middle half {q[len(q) // 4]:+.1f} to {q[len(q) * 3 // 4]:+.1f})')
