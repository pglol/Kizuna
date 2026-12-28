"""Films every move of a style, each on its own: python moves.py <run> <style> front|back|air [first deck] [decks]
Then: <lab>/runs/<run>/<move>.png (its frames, from the other player's screen) and what each one met."""
import json, sys, time
from pathlib import Path
import lab, session
JSON = Path(__file__).parents[2] / 'kata-core/src/main/resources/kata_core/styles'

def decks(style, row):
    ms = [m for m in json.loads((JSON / f'{style}.json').read_text(encoding='utf-8'))['moves'] if m.get('from', 'front') == row]
    by = [[m['id'] for m in ms if m.get('role') == r] for r in ('opener', 'link', 'finisher')] + [[m['id'] for m in ms if not m.get('role')]]
    n = max(map(len, by))
    return [[f'{style}:{b[i % len(b)]}' if b else None for b in by] for i in range(n)]

def put(style, row, d):
    rows = {k: [None] * 4 for k in ('front', 'back', 'air')}; rows[row] = d
    f = lab.LAB / 'LabA/config/kizuna/kata_deck.json'
    f.write_text(json.dumps({'style': style, 'known': ['taijutsu', 'senpu', 'tenkyaku'], 'learned': sorted({m for m in d if m}), 'slots': [rows['front']] * 2 + [rows['back']] * 2 + [rows['air']]}))
    (lab.LAB / 'LabA/kata_trace/command').write_text('deck')

def airheavy(a):
    """Up after them, then the press held: the air heavy."""
    a.tap('r', then=0.4); a.down('w'); a.wait(0.12); a.up('w')
    a.down('space'); a.wait(0.05); a.tap('left', s=0.06); a.up('space'); a.wait(0.62)
    a.down('left'); a.wait(0.4); a.up('left'); a.wait(1.7)

def rows(run, high):
    """One row a move, as the other player saw it: from its start to its end, cropped to the one throwing it."""
    import cv2, numpy as np
    out = lab.LAB / 'runs' / run; at = json.loads((out / 'marks.json').read_text())['trace']
    f = sorted((lab.LAB / 'LabB/kata_trace').glob('trace_*.jsonl'))[-1]
    seen, zero, was = [], None, None
    for l in f.open(encoding='utf-8'):
        try: o = json.loads(l)
        except ValueError: continue
        if 'ms' not in o: continue
        zero = o['ms'] if zero is None else zero
        if o.get('name') != 'LabA' or 'joints' not in o: continue
        m, t = o.get('move') if 'moveT' in o else None, (o['ms'] - zero) / 1000 + at
        if m and (m != was or o['moveT'] < seen[-1][3] - 0.15): seen.append([m, t - o['moveT'], t, o['moveT'], []])
        if m: seen[-1][2] = t; seen[-1][3] = o['moveT']; seen[-1][4].append((t, o['pos'][2]))
        was = m
    c = cv2.VideoCapture(str(out / 'clip.mp4')); W, H = int(c.get(3)) // 2, int(c.get(4)); big, u = [], W / 240
    for m, a, b, _, zs in seen:
        cells = []
        for i in range(10):
            t = a + 0.03 + (b - a) * i / 9.5; c.set(0, t * 1000); ok, fr = c.read()
            if not ok: fr = np.zeros((H, W * 2, 3), np.uint8)
            z = min(zs, key=lambda q: abs(q[0] - t))[1]
            x0 = int((30 if high else max(0, min(100, z * 36 + 27 - 45))) * u); fr = fr[int(38 * u):int(134 * u), W + int(36 * u):W + int(136 * u)] if high else fr[:int(135 * u), W + x0:W + x0 + int(140 * u)]
            fr = cv2.resize(fr, (190, 183)); cv2.putText(fr, (m.split(':')[1] + ' ' if i == 0 else '') + f'{t - a:.2f}', (4, 14), 0, 0.42, (0, 0, 200), 1, cv2.LINE_AA); cells.append(fr)
        big.append(np.hstack(cells))
    for i in range(0, len(big), 6):
        q = out / f'rows_{i // 6}.png'; cv2.imwrite(str(q), np.vstack(big[i:i + 6])); print(q, [x[0].split(':')[1] for x in seen[i:i + 6]])

if __name__ == '__main__':
    run, style, row = sys.argv[1:4]
    ds = decks(style, row); first = int(sys.argv[4]) if sys.argv[4:] else 0
    ds = ds[first:first + (int(sys.argv[5]) if sys.argv[5:] else 9)]
    names = []
    for i, d in enumerate(ds):
        for k in (('eachfront',) if row == 'front' else ('eachback',) if row == 'back' else ('launchmob', 'airheavy')):
            n = f'{k}#{first + i}'; names.append(n)
            base = airheavy if k == 'airheavy' else session.DRILLS[k]
            session.DRILLS[n] = (lambda b: lambda a: b(a))(base)
            session.MOB.add(n)
            if row == 'air': session.HIGH.add(n)
            session.BEFORE[n] = (lambda d: lambda: put(style, row, d))(d)
    session.main(run, names)
    rows(run, row == 'air')
