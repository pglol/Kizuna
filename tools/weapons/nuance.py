"""nuance.py [--write]: what every weapon's moves were given on top of their shapes (run once, CHG-201): the wind-up sinks back instead of standing
still, a swing's caught after it lands by the body it's dragged on, no two moves of a set load alike; and the shapes and recoveries that were wrong.
Without --write it only says what it would do."""
import sys, os, re, json, math, numpy as np
sys.path.insert(0, os.path.dirname(os.path.abspath(__file__))); import spin, look
D = dict(
 odachi=dict(cleaveEnd='g-1,7,-12 d0,-.25,-.97 c30,-10,0', mow='d-.72,0,-.70', spinHit='d-.72,0,-.70', reap='d-.05,-.40,-.92'),
 heavy=dict(buried='c44,-8,0 g-1,8,-13 d0,-.1,-1', sweep='d-.80,.01,-.60', spinHit='d-.80,.01,-.60'),
 blade=dict(menEnd='g-1,8,-11 d0,-.05,-1', do='d-.86,.06,-.51', kesa='d-.64,-.09,-.76'), bat=dict(smashEnd='c34,-10,0 g-1,8,-12 d0,0,-1', swing='d-.82,.01,-.58'),
 chain=dict(side='d-.80,.05,-.60', spinHit='d-.80,.05,-.60'), glaive=dict(jabHigh='d.83,-.24,-.51', jabLow='d.68,.47,-.56', jab='d.83,.06,-.55', low='d-.05,-.33,-.94'), nagamaki=dict(slide='d.80,.07,-.59', chopEnd='d0,-.20,-.98', hook='d-.05,-.19,-.98'))
MID = dict(odachi=dict(harvest='y-364 c8,-20,0 g-1,0,-10 d-.3,-.9,-.3', whole_horizon='y-4 c8,-20,0 g-1,0,-10 d-.3,-.9,-.3', cavalry_cut='y-4 c8,-20,0 g-1,0,-10 d-.3,-.9,-.3', horse_cutter='y-2 c8,-16,0 g-1,0,-10 d.3,-.95,-.1'),
 bat=dict(home_run='y-3 c8,-20,0 g-1,0,-10 d-.3,-.9,-.3', run_swing='y-3 c8,-20,0 g-1,0,-10 d-.3,-.9,-.3'), heavy=dict(landslide='y-6 c8,-20,0 g-1,0,-10 d-.3,-.9,-.3', spin='y-366 c8,-20,0 g-1,0,-10 d-.3,-.9,-.3'),
 chain=dict(crosswind='y0 c8,-18,0 g-1,0,-10 d.3,-.95,-.1', helicopter='y0 c8,-18,0 g-1,0,-10 d.3,-.95,-.1', run_lash='y0 c8,-18,0 g-1,0,-10 d.3,-.95,-.1', whipcrack='y0 c8,-18,0 g-1,0,-10 d.3,-.95,-.1', pinwheel='y-360 c8,-18,0 g-1,0,-10 d.3,-.95,-.1'))
n2 = lambda v: f'{v:.2f}'.rstrip('0').rstrip('.').replace('-0.', '-.').replace('0.', '.', 1) if abs(v) < 1 else f'{v:.1f}'.rstrip('0').rstrip('.')
def word(l, *v): return l + ','.join((lambda s: '0' if s in ('', '-', '-0') else s)(n2(float(x))) for x in v)
def over(words, **kw):
    o = [w for w in words if w[0] not in kw]; return o + [word(l, *(v if isinstance(v, (list, tuple, np.ndarray)) else [v])) for l, v in kw.items()]
def patch(pose, new):
    a = pose.split(); b = {w[0]: w for w in new.split()}; return ' '.join([b.pop(w[0], w) for w in a] + list(b.values()))
def move(S, J, m, no):
    ks = [k.split() for k in m['keys'].split('|')]; P = J['poses']; V = lambda k: spin.words(P[k[1]] + ' ' + ' '.join(k[2:])); T = lambda k: float(k[0]); c = m['contact']; ci = min(range(len(ks)), key=lambda i: abs(T(ks[i]) - c)); grips = V(ks[ci])[34] > .5; out = list(ks); add = {}
    for i in range(ci - 1):
        a, b = ks[i], ks[i + 1]
        if a[1] == b[1] and a[2:] == b[2:] and not any(w[0] == 's' for w in b[2:]) and i + 1 < ci:
            v, h = V(b), V(ks[ci]); s = 1 if v[5] - h[5] >= 0 else -1; b = b[:2] + over(b[2:], f=v[0] - .05, y=v[5] + 8 * s, c=(v[6] + (4 if v[6] > 4 else -4 if v[6] < -4 else 0), v[7] + 5 * s, v[8])); ta, tb = T(a), T(b)
            if c < .45: ta += (0, -.02, .015)[no % 3]; tb += (0, .015, -.015)[no % 3]
            tb = min(tb, c - .085); ta = min(ta, tb - .035); out[i] = [f'{ta:.3f}'] + a[1:]; out[i + 1] = [f'{tb:.3f}'] + b[1:]
    e = ci + 1
    if e + 1 < len(ks) and T(ks[e + 1]) - T(ks[e]) >= .13 and not any(w[0] == 's' for w in ks[e][2:]):
        v, h = V(ks[e]), V(ks[ci]); dy = v[5] - h[5]; s = 0 if abs(dy) < 1.5 else math.copysign(1, dy); leg, at = ('r', 19) if v[19] < v[23] else ('k', 23); kw = {'y': v[5] + 7 * s, 'c': (min(v[6] + 5, 62), v[7] + 4 * s, v[8]), leg: (*v[at:at + 3], v[at + 3] + 9)}
        if grips:
            a, b = h[30:33] / np.linalg.norm(h[30:33]), v[30:33] / np.linalg.norm(v[30:33]); x = np.cross(a, b)
            if np.linalg.norm(x) > .2 and not (b[1] > .2 and abs(x[0]) > .7) and s: kw['d'] = spin.turn(b, x, 11)
            # (one that's come down to the ground stays there)
        add[e] = [f'{T(ks[e]) + min(.07, (T(ks[e + 1]) - T(ks[e])) * .45):.3f}', ks[e][1]] + over(ks[e][2:], **kw)
    mid = MID.get(S, {}).get(m['id'])
    if mid: add[len(ks) - 2] = [f'{(T(ks[-2]) + T(ks[-1])) / 2:.3f}', 'stand'] + mid.split() if len(ks) - 2 not in add else add[len(ks) - 2]
    if mid and len(ks) - 2 == e: add[e + .5] = [f'{(T(ks[-2]) + T(ks[-1])) / 2 + .02:.3f}', 'stand'] + mid.split()
    allk = sorted(out + list(add.values()), key=lambda k: float(k[0])); return ' | '.join(' '.join([k[0].rstrip('0') if '.' in k[0] else k[0]] + k[1:]) for k in allk)
if __name__ == '__main__':
    for S in 'blade bat heavy odachi chain staff glaive nagamaki fists'.split():
        f = look.D + S + '.json'; text = open(f, encoding='utf8').read(); J = json.loads(text)
        for n, w in D.get(S, {}).items():
            a = f'"{n}": "{J["poses"][n]}"'; assert text.count(a) == 1, n; J['poses'][n] = patch(J['poses'][n], w); text = text.replace(a, f'"{n}": "{J["poses"][n]}"')
        for no, m in enumerate(J['moves']):
            new = move(S, J, m, no); a = f'"keys": "{m["keys"]}"'
            i = text.index(f'"id": "{m["id"]}"'); k = text.index(a, i); text = text[:k] + f'"keys": "{new}"' + text[k + len(a):]
        json.loads(text)
        if '--write' in sys.argv: open(f, 'w', encoding='utf8', newline='\n').write(text)
        else: print(S, new)
