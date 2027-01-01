"""look.py OUT.png SET [move ...]: a weapon's poses and moves as stick figures from the side and above, without the game.
Each row is a move: its keys in order (the one that lands is framed). Says how far off the target the weapon is when it lands.
The same sums as the game's (FinishForm.pose, Animator.reach, Rig)."""
import sys, json, math, os, re, cv2, numpy as np
D = os.path.join(os.path.dirname(__file__), '../../kata-core/src/main/resources/kata_core/weapon_moves/')
AT = dict(f=0, u=1, z=2, t=3, w=4, y=5, c=6, h=9, a=11, l=15, r=19, k=23, g=27, d=30, o=33); LONG = dict(blade=(-4, 17), bat=(-3, 15), heavy=(-4, 19), staff=(-15, 15), fists=(0, 2), chain=(-2, 14))
GAP = dict(blade=22, bat=22, heavy=23, staff=27, fists=18, chain=22)
def words(s):
    v = np.zeros(36)
    for w in s.split():
        n = [float(x) for x in w[1:].split(',')]; v[AT[w[0]]:AT[w[0]] + len(n)] = n
        if w[0] == 'g': v[34] = 1
        if w[0] == 'o': v[35] = 0 if n[0] < -90 else 1
    return v
def rot(p, y, r):
    p, y, r = map(math.radians, (p, y, r)); cx, sx, cy, sy, cz, sz = math.cos(p), math.sin(p), math.cos(y), math.sin(y), math.cos(r), math.sin(r)
    X = np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]]); Y = np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]); Z = np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]); return Z @ Y @ X
def under(th, kn): return 6 * math.cos(math.radians(th)) + 6 * math.cos(math.radians(th + kn))
def elbow(s, h, pole):
    d = h - s; n = np.linalg.norm(d); L = 6.; F = 7.; m = min(max(n, 1.2), L + F - .05); ax = d / max(n, 1e-6); h = s + ax * m; a = (L * L - F * F + m * m) / (2 * m); q = math.sqrt(max(0, L * L - a * a))
    p = pole - ax * (pole @ ax); p = p / max(np.linalg.norm(p), 1e-6); return s + ax * a + p * q, h, n - m
def solve(v):
    off = np.array([v[2] * 16, 0, -v[0] * 16.]); off[1] = -v[1] * 16 + (12 - max(under(v[19], v[22]), under(v[23], v[26]))) * (1 - min(1, max(0, v[1] / .35))); R = rot(0, v[5], 0); C = R @ rot(*v[6:9])
    root = lambda p: off + np.array([0, 24, 0]) + R @ (np.array(p, float) - [0, 24, 0]); chest = lambda p: root([0, 8, 0]) + C @ (np.array(p, float) - [0, 8, 0]); j = {}; miss = 0
    for n, x, i in (('r', -1.9, 19), ('k', 1.9, 23)):
        T = R @ rot(*v[i:i + 3]); hip = root([x, 12, 0]); kn = hip + T @ [0, 6, 0]; j[n] = [hip, kn, kn + T @ rot(v[i + 3], 0, 0) @ [0, 6, 0]]
    for n, x, i in (('a', -5, 11), ('l', 5, 15)):
        T = C @ rot(*v[i:i + 3]); s = chest([x, 2, 0]); e = s + T @ [0, 6, 0]; j[n] = [s, e, e + T @ rot(-v[i + 3], 0, 0) @ [0, 7, 0]]
    d = v[30:33] / max(np.linalg.norm(v[30:33]), 1e-6)
    if v[34] > .5:
        e, h, m = elbow(j['a'][0], off + v[27:30], C @ [-.5, 1, .3]); j['a'][1:] = [e, h]; miss = m
        if v[35] > .5: e, h2, m2 = elbow(j['l'][0], h + d * v[33], C @ [.5, 1, .3]); j['l'][1:] = [e, h2]; miss = max(miss, m2)
    j['b'] = [chest([0, 0, 0]), root([0, 8, 0]), root([0, 12, 0])]; j['s'] = [j['a'][0], j['l'][0]]; j['h'] = [chest([0, 0, 0]), chest([0, 0, 0]) + rot(v[9], 0, 0) @ [0, -7, 0]]; return j, d, miss
def draw(v, name, S, W=150, H=170):
    j, d, miss = solve(v); lo, hi = LONG[S]; pics = []
    for view in 'st':
        im = np.full((H if view == 's' else 110, W, 3), 245, np.uint8); P = (lambda p: (int(45 - p[2] * 3.0), int(48 + p[1] * 3.9))) if view == 's' else (lambda p: (int(45 - p[2] * 3.0), int(55 - p[0] * 3.0)))
        if view == 's': cv2.line(im, (0, P([0, 24, 0])[1]), (W, P([0, 24, 0])[1]), (200, 200, 200), 1); cv2.rectangle(im, P([0, -8, -GAP[S] + 2]), P([0, 24, -GAP[S] - 2]), (225, 215, 250), -1)
        else: cv2.circle(im, P([0, 0, -GAP[S]]), 11, (225, 215, 250), -1)
        for n, col in (('k', (190, 120, 60)), ('l', (190, 120, 60)), ('b', (60, 60, 60)), ('s', (60, 60, 60)), ('h', (60, 60, 60)), ('r', (40, 60, 190)), ('a', (40, 60, 190))):
            q = [P(p) for p in j[n]]
            for x, y in zip(q, q[1:]): cv2.line(im, x, y, col, 3 if n == 'b' else 2, cv2.LINE_AA)
        cv2.circle(im, P(j['h'][1] * .6 + j['h'][0] * .4), 13 if view == 's' else 9, (60, 60, 60), 1, cv2.LINE_AA)
        if v[34] > .5: cv2.line(im, P(j['a'][2] + d * lo), P(j['a'][2] + d * hi), (20, 140, 20), 3, cv2.LINE_AA); cv2.circle(im, P(j['a'][2] + d * hi), 3, (0, 90, 0), -1)
        pics.append(im)
    im = np.vstack(pics); cv2.putText(im, name, (3, 11), 0, .33, (0, 0, 0), 1, cv2.LINE_AA)
    if miss > 1.5: cv2.putText(im, f'reach {miss:.0f}', (90, 11), 0, .33, (0, 0, 220), 1, cv2.LINE_AA)
    ends = [j['a'][2] + d * hi, j['a'][2] + d * lo] if v[34] > .5 else [j['a'][2], j['l'][2]]; return im, min(ends, key=lambda p: p[2])
def main(out, S, only):
    J = json.load(open(D + S + '.json', encoding='utf8')); rows = []
    if not only: rows.append([draw(words(J['poses'][n]), n, S)[0] for n in ('stand', 'guard')])
    for m in J['moves']:
        if only and m['id'] not in only: continue
        row = []
        for k in m['keys'].split('|'):
            t, n, *b = k.split(); im, tip = draw(words(J['poses'][n] + ' ' + ' '.join(b)), f'{t} {n}', S)
            if abs(float(t) - m['contact']) < 1e-3: cv2.rectangle(im, (0, 0), (im.shape[1] - 1, im.shape[0] - 1), (0, 0, 220), 2); print(f"{m['id']:14} lands {-tip[2]:.0f} px out, {24 - tip[1]:.0f} up, {tip[0]:+.0f} across")
            row.append(im)
        cv2.putText(row[0], m['id'], (3, 24), 0, .42, (0, 0, 200), 1, cv2.LINE_AA); rows.append(row)
    n = max(map(len, rows)); cv2.imwrite(out, np.vstack([np.hstack(r + [np.full_like(r[0], 255)] * (n - len(r))) for r in rows]))
if __name__ == '__main__': main(sys.argv[1], sys.argv[2], sys.argv[3:])
