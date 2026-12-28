# Leaps side by side from a film: python strip.py <run> <A|B> <out.png> <count> <secs> <from>... (a row each, cropped round the middle)
import os, sys, cv2, numpy as np, glob
run, half, out, n, secs = sys.argv[1], sys.argv[2], sys.argv[3], int(sys.argv[4]), float(sys.argv[5])
v = cv2.VideoCapture(glob.glob(os.path.expanduser('~') + f'/kata-lab/runs/{run}/*.mp4')[0]); fps = v.get(5); rows = []
for t in map(float, sys.argv[6:]):
    row = []
    for i in range(n):
        v.set(1, int((t + secs * i / (n - 1)) * fps)); ok, f = v.read()
        if not ok: f = np.zeros((900, 2560, 3), np.uint8)
        h, w = f.shape[:2]
        wide = w > 2.2 * h
        f = (f[:, :w//2] if half == 'A' else f[:, w//2:]) if wide else (f[:h//2] if half == 'A' else f[h//2:])
        h, w = f.shape[:2]; c = f[int(h*.2):int(h*.85), int(w*.32):int(w*.68)]
        row.append(cv2.resize(c, (240, int(240 * c.shape[0] / c.shape[1]))))
    rows.append(np.hstack(row))
cv2.imwrite(out, np.vstack(rows))
