"""spin.py OUT.png SET [move ...]: a weapon's moves as they play, every 1/30 s (from the front corner, and from above), as FinishForm.value and
ArmsForm.clear have them. The frame that lands is boxed. Says how far the hands are short of it, how far it had to be pushed off the body, how
near the floor it goes, how fast it turns, and where it lands."""
import sys, json, math, os, cv2, numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); import look
from look import rot, under
AT = dict(look.AT, s=36, x=37, p=40)
def words(s):
    v = np.zeros(41)
    for w in s.split():
        n = [float(x) for x in w[1:].split(',')]; v[AT[w[0]]:AT[w[0]] + len(n)] = n
        if w[0] == 'g': v[34] = 1
        if w[0] == 'o':
            v[35] = 0 if n[0] < -90 else 1
            if n[0] < -90: v[33] = -3
    return v
def turn(d, x, a):
    x = x / np.linalg.norm(x); c, s = math.cos(math.radians(a)), math.sin(math.radians(a)); return d * c + np.cross(x, d) * s + x * (x @ d) * (1 - c)
LEAD = [(list(range(19, 27)) + [0, 1, 2], .08), ([3, 4, 5], .07), (list(range(6, 9)), .035)]; HAND = list(range(11, 19)) + list(range(27, 41)); BODY = [c for g, _ in LEAD for c in g] + [9, 10]
def value(T, V, u, hit=None):
    """hit: when it lands (FinishForm.value's three-argument one): feet, hips, chest, then the weapon, still gaining as it lands."""
    u = min(max(u, 0), T[-1]); n = len(T); k0 = min(range(n), key=lambda i: abs(T[i] - hit)) if hit and hit > 0 else -1
    def key(u, W, at=-1, stop=None):
        i = 0; u = min(u, T[-1])
        while i < n - 2 and u >= T[i + 1]: i += 1
        sec = lambda k: (W[k + 1] - W[k]) / (T[k + 1] - T[k])
        def slope(k):
            if k in (0, n - 1) or stop and stop[k]: return np.zeros(W.shape[1])
            l, r = sec(k - 1), sec(k); q = l * r; return np.where(q <= 0, 0, 2 * q / np.where(np.abs(l + r) < 1e-9, 1, l + r))
        h = T[i + 1] - T[i]; x = min(max((u - T[i]) / h, 0), 1); a, b = slope(i), slope(i + 1); x2, x3 = x * x, x ** 3
        if at > 0 and i + 1 == at: b = 2 * sec(i)
        if 0 < at < n - 1 and i == at and not (stop and stop[i]): a = np.where(sec(i - 1) * sec(i) > 0, 2 * sec(i), a)
        return W[i] * (2 * x3 - 3 * x2 + 1) + a * h * (x3 - 2 * x2 + x) + W[i + 1] * (3 * x2 - 2 * x3) + b * h * (x3 - x2), i
    if k0 < 0: v = key(u, V)[0]
    else:
        v = key(u, V)[0]; w = min(max((hit - u) / .09, 0), 1); v[HAND] = key(u, V[:, HAND], k0)[0]
        for cols, l in LEAD: v[cols] = key(u + l * w, V[:, cols])[0]
        if V[:, 34].max() > .5:
            d = V[:, 30:33] / np.linalg.norm(V[:, 30:33], axis=1)[:, None]; an = [math.acos(min(1, max(-1, d[i] @ d[i + 1]))) for i in range(n - 1)]; ax = [np.cross(d[i], d[i + 1]) for i in range(n - 1)]
            A = np.cumsum([0] + an)[:, None]; a, i = key(u, A, k0, [False] + [bool(ax[k - 1] @ ax[k] < 0) for k in range(1, n - 1)] + [False]); th = an[i]; x = ax[i] if np.linalg.norm(ax[i]) > 1e-5 else np.array([0., 1, 0])
            v[30:33] = turn(d[i], x, math.degrees(a[0] - A[i][0])) if th > 1e-3 else d[i]
    if v[36] and np.linalg.norm(v[37:40]) > .01: v[30:33] = turn(v[30:33], v[37:40], v[36])
    v[30:33] /= max(np.linalg.norm(v[30:33]), 1e-6); return v
def clear(v, tip, aft):
    g, d = v[27:30].copy(), v[30:33].copy()
    def push(t, p, big, deep, dx, dz):
        nonlocal g, d
        far = np.linalg.norm(p)
        if far >= big: return
        s = np.array([dz, 0, -dx]); s = s / np.linalg.norm(s) if s @ s > 1e-4 else np.array([-1., 0, 0])
        if s[0] + s[2] * .5 > 0: s = -s
        k = min(max(1 - far / 1.2, 0), 1); w = p / max(far, 1e-3) * (1 - k) + s * k; w = w / max(np.linalg.norm(w), 1e-6) * (big - far); w[2] /= deep
        if abs(t) < 5: g = g + w
        else: g = g + w * .5; d = d + w * .5 / t; d /= np.linalg.norm(d)
    for _ in range(4):
        deep = 4.7 / 2.8; lo, hi = -aft, tip
        if abs(d[1]) > 1e-3: a, b = (-.5 - g[1]) / d[1], (12.5 - g[1]) / d[1]; lo = max(lo, min(a, b)); hi = min(hi, max(a, b))
        elif g[1] < -.5 or g[1] > 12.5: hi = lo - 1
        if lo < hi:
            dx, dz, gx, gz = d[0], d[2] * deep, g[0], g[2] * deep; l2 = dx * dx + dz * dz; t = (lo + hi) / 2 if l2 < 1e-4 else min(max(-(gx * dx + gz * dz) / l2, lo), hi); push(t, np.array([gx + dx * t, 0, gz + dz * t]), 4.7, deep, dx, dz)
        t = min(max((np.array([0, -4.2, 0]) - g) @ d, -aft), tip); push(t, d * t + g - [0, -4.2, 0], 5.4, 1, d[0], d[2])
    moved = np.linalg.norm(g - v[27:30]) + 17 * np.linalg.norm(d - v[30:33]); v[27:30], v[30:33] = g, d; return moved
ARM = 10.4; RS, LS = np.array([-5., 2, 0]), np.array([5., 2, 0])
def near(at, s): d = at - s; n = np.linalg.norm(d); return at if n <= ARM else s + d / n * ARM
def on(g, d, o, s):
    best = (s - g) @ d; inn = min(max(best, min(o, -3)), max(o, 3)); to = g + d * o
    for i in range(1, 13):
        if np.linalg.norm(to - s) <= ARM: break
        to = g + d * (o + (inn - o) * i / 12)
    return to
def solve(v):
    off = np.array([v[2] * 16, 0, -v[0] * 16.]); off[1] = -v[1] * 16 + (12 - max(under(v[19], v[22]), under(v[23], v[26]))) * (1 - min(1, max(0, v[1] / .35))); R = rot(0, v[5], 0); C = R @ rot(*v[6:9])
    root = lambda p: off + np.array([0, 24, 0]) + R @ (np.array(p, float) - [0, 24, 0]); chest = lambda p: root([0, 12, 0]) + C @ (np.array(p, float) - [0, 12, 0]); j = {}
    for n, x, i in (('r', -1.9, 19), ('k', 1.9, 23)):
        T = R @ rot(*v[i:i + 3]); hip = root([x, 12, 0]); kn = hip + T @ [0, 6, 0]; j[n] = [hip, kn, kn + T @ rot(v[i + 3], 0, 0) @ [0, 6, 0]]
    for n, x, i in (('a', -5, 11), ('l', 5, 15)):
        T = C @ rot(*v[i:i + 3]); s = chest([x, 2, 0]); e = s + T @ [0, 6, 0]; j[n] = [s, e, e + T @ rot(-v[i + 3], 0, 0) @ [0, 7, 0]]
    g, d, p = v[27:30], v[30:33], v[40]; gr, gl = near(g, RS), near(g, LS); r = gr + (on(gl, d, v[33], LS * [-1, 1, 1]) - gr) * p; l = on(gr, d, v[33], LS); l = l + (gl - l) * p
    had, has = min(max((.75 - p) / .3, 0), 1), min(max((p - .25) / .3, 0), 1); wr, wl = max(v[35], had), max(v[35], has)
    for n, s, h, w, px in (('a', RS, r, wr, -1.1), ('l', LS, l, wl, 1.1)):
        e, h2, _ = look.elbow(chest(s), chest(h), C @ [px, 1, .25]); a = j[n]; a[1] = a[1] + (e - a[1]) * w; a[2] = a[2] + (h2 - a[2]) * w
    hand = j['a'][2] + (j['l'][2] - j['a'][2]) * (lambda q: q * q * (3 - 2 * q))(min(max((p - .3) / .4, 0), 1)); j['b'] = [chest([0, 0, 0]), chest([0, 12, 0])]; j['s'] = [j['a'][0], j['l'][0]]; j['h'] = [chest([0, 0, 0]), chest([0, -7, 0])]
    miss = np.linalg.norm(g - (gr if p < .5 else gl)); return j, hand, C @ d, miss
CAM = rot(0, 0, 0)
def draw(v, name, S, land, ghosts, W=116, H=150):
    fore, aft = 17, 17 if S == 'staff' else 4; moved = clear(v, fore, aft); j, hand, d, miss = solve(v); a, b = hand + d * fore, hand - d * aft; pics = []
    y = math.radians(38); E = np.array([math.cos(y), 0, math.sin(y)]); N = np.array([-math.sin(y), 0, math.cos(y)])
    P1 = lambda p: (int(W / 2 - (p @ E) * 2.0), int(62 + (p[1] - (p @ N) * .18) * 2.6)); P2 = lambda p: (int(W / 2 - p[0] * 2.0), int(55 + p[2] * 2.0))
    for P, h in ((P1, H), (P2, 100)):
        im = np.full((h, W, 3), 245, np.uint8)
        for k, (ga, gb) in enumerate(ghosts[-5:]): cv2.line(im, P(ga), P(gb), (225 - k * 12, 235 - k * 5, 225 - k * 12), 1, cv2.LINE_AA)
        for n, col, th in (('k', (190, 120, 60), 3), ('l', (190, 120, 60), 3), ('b', (90, 90, 90), 7), ('s', (90, 90, 90), 3), ('r', (40, 60, 190), 3), ('a', (40, 60, 190), 3)):
            q = [P(p) for p in j[n]]
            for x, z in zip(q, q[1:]): cv2.line(im, x, z, col, th, cv2.LINE_AA)
        cv2.circle(im, P(j['h'][1] * .6 + j['h'][0] * .4), 9, (90, 90, 90), 1, cv2.LINE_AA); cv2.line(im, P(a), P(b), (20, 140, 20), 2, cv2.LINE_AA); cv2.circle(im, P(a), 3, (0, 90, 0), -1); pics.append(im)
    im = np.vstack(pics); cv2.putText(im, name, (3, 11), 0, .33, (0, 0, 220) if land else (0, 0, 0), 1, cv2.LINE_AA)
    if land: cv2.rectangle(im, (0, 0), (W - 1, im.shape[0] - 1), (0, 0, 220), 2)
    ghosts.append((a, b)); return im, moved, miss, max(a[1], b[1]), a, b
def main(out, S, only):
    J = json.load(open(look.D + S + '.json', encoding='utf8')); rows = []; worst = []
    for m in J['moves'] + [dict(id=f['id'], keys=f['by'], contact=-1) for f in J.get('finishers', [])]:
        if only and m['id'] not in only: continue
        ks = []
        for k in m['keys'].split('|'): t, n, *b = k.split(); ks.append((float(t), words(J['poses'].get(n, '') + ' ' + ' '.join(b))))
        T = [k[0] for k in ks]; V = np.array([k[1] for k in ks]); ts = sorted(set([round(i / 30, 3) for i in range(int(T[-1] * 30) + 1)] + ([m['contact']] if m['contact'] > 0 else []))); row = []; gh = []; gh2 = []
        fine = [draw(value(T, V, i / 60, m['contact']), '', S, False, gh2) for i in range(int(T[-1] * 60) + 1)]; speed = max(math.degrees(math.acos(min(1, max(-1, ((p[4] - p[5]) / 34) @ ((q[4] - q[5]) / 34))))) for p, q in zip(fine, fine[1:]))
        at = lambda k: f'{max(f[k] for f in fine):.1f}@{max(range(len(fine)), key=lambda i: fine[i][k]) / 60:.2f}'
        line = f"{m['id']:13} pushed {at(1)}  short {at(2)}  lowest {at(3)}/24  fastest {speed:.0f} deg a frame"
        for t in ts:
            r = draw(value(T, V, t, m['contact']), f'{t:.2f}', S, t == m['contact'], gh); row.append(r[0])
            if t == m['contact']: tip = min(r[4:], key=lambda p: p[2]); line += f'  lands {-tip[2]:.0f} out {24 - tip[1]:.0f} up {tip[0]:+.0f} across'
        print(line); cv2.putText(row[0], m['id'], (3, 24), 0, .42, (0, 0, 200), 1, cv2.LINE_AA)
        while row: rows.append(row[:16]); row = row[16:]
    n = max(map(len, rows)); cv2.imwrite(out, np.vstack([np.hstack(r + [np.full_like(r[0], 255)] * (n - len(r))) for r in rows]))
if __name__ == '__main__': main(sys.argv[1], sys.argv[2], sys.argv[3:])
