# Close frames, the player's screen over the other's: python close.py <run> <from> <to> [count]  -> z.png
import cv2, sys, numpy as np
from pathlib import Path
run, a, b = sys.argv[1], float(sys.argv[2]), float(sys.argv[3]); n = int((sys.argv + ['9'])[4]) if len(sys.argv) > 4 else 9
d = Path.home() / 'kata-lab/runs' / run; v = cv2.VideoCapture(str(d / 'raw.mp4')); fps = v.get(5); rows = [[], []]
for i in range(n):
    t = a + (b - a) * i / max(1, n - 1); v.set(1, int(t * fps)); ok, f = v.read(); h, w = f.shape[:2]
    for s in (0, 1):
        g = f[:, w // 2 * s:w // 2 * (s + 1)]; H, W = g.shape[:2]
        c = cv2.resize(g[int(H * .2):int(H * .85), int(W * .32):int(W * .68)], (290, int(290 * H * .65 / (W * .36)))); cv2.putText(c, '%.2f' % t, (5, 22), 0, .7, (0, 0, 255), 2); rows[s].append(c)
cv2.imwrite(str(d / 'z.png'), np.vstack([np.hstack(r) for r in rows]))
