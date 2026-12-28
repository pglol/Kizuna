"""Moments of a run side by side, one row each:  python cut.py <run> <A|B> <out.png> <count> <from> <to> <at> [<at> ...]"""
import sys
import cv2, numpy as np
import lab
run, half, out, n, a, b, *at = sys.argv[1:]
v = cv2.VideoCapture(str(lab.LAB / 'runs' / run / 'raw.mp4')); fps = v.get(5); rows = []
for t0 in at:
    row = []
    for t in np.linspace(float(a), float(b), int(n)):
        v.set(1, int((float(t0) + t) * fps)); ok, f = v.read(); h = f.shape[1] // 2; f = f[:, :h] if half == 'A' else f[:, h:]
        w = f.shape[1]; f = cv2.resize(f[:, w // 5:w * 4 // 5], (346, 324), interpolation=cv2.INTER_AREA)
        cv2.putText(f, f'{t:.2f}', (6, 20), 0, 0.55, (0, 0, 255), 2); row.append(f)
    rows.append(np.hstack(row))
cv2.imwrite(str(lab.LAB / 'runs' / run / out), np.vstack(rows))
