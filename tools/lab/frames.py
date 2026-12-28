"""Close frames from a run's film:  python frames.py <run> <A|B> <from> <to> [count] [columns]   -> runs/<run>/frames.png"""
import sys
import cv2, numpy as np
import lab
run, half, t0, t1 = sys.argv[1], sys.argv[2], float(sys.argv[3]), float(sys.argv[4]); n = int(sys.argv[5]) if len(sys.argv) > 5 else 12; cols = int(sys.argv[6]) if len(sys.argv) > 6 else 4
v = cv2.VideoCapture(str(lab.LAB / 'runs' / run / 'raw.mp4')); fps = v.get(5); o = []
for t in np.linspace(t0, t1, n):
    v.set(1, int(t * fps)); ok, f = v.read()
    if not ok: break
    h = f.shape[1] // 2; f = cv2.resize(f[:, :h] if half == 'A' else f[:, h:], (640, 360), interpolation=cv2.INTER_AREA)
    cv2.putText(f, f'{t:.2f}', (6, 22), 0, 0.6, (0, 0, 255), 2); o.append(f)
while len(o) % cols: o.append(np.zeros_like(o[0]))
cv2.imwrite(str(lab.LAB / 'runs' / run / 'frames.png'), np.vstack([np.hstack(o[i:i + cols]) for i in range(0, len(o), cols)]))
