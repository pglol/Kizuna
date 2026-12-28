"""Overlays the same strike as two clients drew it: LabA's own body (green) and what LabB saw over the network (red).

  python overlay.py <move id, e.g. taijutsu:front_kick> [which time it was thrown, from 0]

Reads each client's latest trace. Side view (the strike goes right), one column per moment since it began on each
client, so what's compared is the shape, not the delay. Prints how far the hands and feet differ, in model pixels.
"""
import json, sys
import cv2, numpy as np
import lab

LIMBS = [('PELVIS', 'NECK'), ('NECK', 'HEAD'), ('NECK', 'RS'), ('RS', 'RE'), ('RE', 'RH'), ('NECK', 'LS'), ('LS', 'LE'), ('LE', 'LH'), ('PELVIS', 'RHIP'), ('RHIP', 'RK'), ('RK', 'RF'), ('PELVIS', 'LHIP'), ('LHIP', 'LK'), ('LK', 'LF')]

def throws(client, move, name='LabA'):
    """Every time that body threw the move: a list of (seconds in, joints)."""
    f = sorted((lab.LAB / client / 'kata_trace').glob('trace_*.jsonl'))[-1]
    out, last = [], None
    for l in open(f, encoding='utf-8'):
        try: o = json.loads(l)
        except ValueError: continue
        if o.get('name') != name or 'joints' not in o: continue
        if o.get('move') == move:
            t = o.get('moveT', 0)
            if last is None or t < last - 0.05: out.append([])
            out[-1].append((t, {k: np.array(v) for k, v in o['joints'].items()})); last = t
        else: last = None
    return out

def at(run, t): return min(run, key=lambda r: abs(r[0] - t))[1]

def draw(img, j, x, y, s, col):
    p = {k: (int(x + -v[2] * s), int(y + v[1] * s)) for k, v in j.items()}
    for a, b in LIMBS: cv2.line(img, p[a], p[b], col, 3, cv2.LINE_AA)
    cv2.circle(img, p['HEAD'], int(4 * s), col, 2, cv2.LINE_AA)

def main(move, which=0):
    a, b = throws('LabA', move)[which], throws('LabB', move)[which]
    end = min(a[-1][0], b[-1][0]); ts = np.linspace(0.02, end, 8); w, h, s = 240, 330, 6.0
    img = np.full((h, w * 8, 3), 255, np.uint8); worst = {}
    for i, t in enumerate(ts):
        ja, jb = at(a, t), at(b, t)
        draw(img, jb, w * i + w // 2, 90, s, (60, 60, 230)); draw(img, ja, w * i + w // 2, 90, s, (60, 160, 40))
        cv2.putText(img, f'{t:.2f}s', (w * i + 8, h - 8), 0, 0.6, (0, 0, 0), 1, cv2.LINE_AA)
    for t in np.linspace(0, end, 60):
        ja, jb = at(a, t), at(b, t)
        for k in ('RH', 'LH', 'RF', 'LF', 'HEAD'): worst[k] = max(worst.get(k, 0), float(np.linalg.norm(ja[k] - jb[k])))
    out = lab.LAB / 'runs' / f"overlay_{move.replace(':', '_')}.png"; cv2.imwrite(str(out), img)
    print(out, 'ends at', round(a[-1][0], 2), 'own /', round(b[-1][0], 2), 'seen; frames', len(a), len(b), '; furthest apart (px):', {k: round(v, 1) for k, v in worst.items()})

if __name__ == '__main__': main(sys.argv[1], int(sys.argv[2]) if len(sys.argv) > 2 else 0)
