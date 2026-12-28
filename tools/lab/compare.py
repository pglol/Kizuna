"""Before over after, the same drill, from the side camera.  python compare.py <before run> <after run> <drill> <from> <seconds>
Real speed, then a third of it. Out: <lab>/runs/<after run>/compare.mp4"""
import json, subprocess, sys
from pathlib import Path
import cv2, numpy as np
import lab

def frames(run, drill, a, secs):
    d = lab.LAB / 'runs' / run; v = cv2.VideoCapture(str(d / 'raw.mp4')); fps = v.get(5)
    v.set(1, int((dict(json.loads((d / 'marks.json').read_text())['marks'])[drill] + a) * fps)); out = []
    for _ in range(int(secs * fps)):
        ok, f = v.read()
        if not ok: break
        out.append(cv2.resize(f[90:630, f.shape[1] // 2 + 60:f.shape[1] // 2 + 1020], (960, 540)))
    return out, fps

def main(before, after, drill, a, secs):
    (x, fps), (y, _) = frames(before, drill, float(a), float(secs)), frames(after, drill, float(a), float(secs))
    raw = lab.LAB / 'runs' / after / 'compare_raw.mp4'; o = cv2.VideoWriter(str(raw), cv2.VideoWriter_fourcc(*'mp4v'), fps, (1920, 540))
    for slow in (1, 3):
        for p, q in zip(x, y):
            f = np.hstack([p, q]); f[:, 958:962] = 30
            for i, t in enumerate(('BEFORE', 'AFTER')): cv2.putText(f, t + ('' if slow == 1 else '  (1/3 speed)'), (960 * i + 16, 36), 0, 0.9, (30, 30, 30), 2, cv2.LINE_AA)
            for _ in range(slow): o.write(f)
    o.release(); out = raw.with_name('compare.mp4')
    subprocess.run(['powershell', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', str(Path(__file__).with_name('tomp4.ps1')), '-In', str(raw), '-Out', str(out), '-Mbps', '8'], check=True); print(out)

if __name__ == '__main__': main(*sys.argv[1:])
