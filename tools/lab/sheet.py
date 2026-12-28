"""Looks side by side: one row a look, the same moments of each.  python sheet.py <run> <from> <to> <count> <out.png> <name> <at> [<name> <at> ...]   (seconds after its mark)"""
import sys
import cv2, numpy as np
import lab
run, a, b, n, out, *m = sys.argv[1:]
v = cv2.VideoCapture(str(lab.LAB / 'runs' / run / 'raw.mp4')); fps = v.get(5); rows = []
for name, at in zip(m[::2], m[1::2]):
    row = []
    for t in np.linspace(float(a), float(b), int(n)):
        v.set(1, int((float(at) + t) * fps)); f = v.read()[1]; h = f.shape[1] // 2; w = h * 5 // 8
        f = cv2.resize(f[40:40 + w * 9 // 16 + 240, :w], None, fx=.5, fy=.5, interpolation=cv2.INTER_AREA)
        cv2.putText(f, f'{name} {t:.2f}', (6, 20), 0, 0.55, (0, 0, 255), 2); row.append(f)
    rows.append(np.hstack(row))
cv2.imwrite(str(lab.LAB / 'runs' / run / out), np.vstack(rows))
