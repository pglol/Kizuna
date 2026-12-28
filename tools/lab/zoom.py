"""Frames close up, from the other player's screen: python zoom.py <run> <drill> <from> <step> <count> [half width of the crop] [out]"""
import json, sys
import cv2, numpy as np
import lab
run, d, t0, st, n = sys.argv[1], sys.argv[2], float(sys.argv[3]), float(sys.argv[4]), int(sys.argv[5]); r = int(sys.argv[6]) if len(sys.argv) > 6 else 150
out = lab.LAB / 'runs' / run; m = dict(json.loads((out / 'marks.json').read_text())['marks'])[d]
v = cv2.VideoCapture(str(out / 'raw.mp4')); fps = v.get(5); c = []
for i in range(n):
    v.set(1, int((m + t0 + st * i) * fps)); ok, f = v.read()
    if not ok: break
    h = f.shape[1] // 2; x, y = h + h // 2, f.shape[0] // 2; f = cv2.resize(f[max(0, y - r):y + r, x - r:x + r], (300, 300), interpolation=cv2.INTER_CUBIC)
    cv2.putText(f, f'{t0 + st * i:.2f}', (5, 18), 0, 0.5, (0, 0, 200), 1, cv2.LINE_AA); c.append(f)
while len(c) % 6: c.append(np.zeros((300, 300, 3), np.uint8))
p = out / (sys.argv[7] if len(sys.argv) > 7 else 'zoom.png'); cv2.imwrite(str(p), np.vstack([np.hstack(c[i:i + 6]) for i in range(0, len(c), 6)])); print(p)
