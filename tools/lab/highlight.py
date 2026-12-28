"""Cuts moments out of several runs into one clip, from the side camera, each with a caption (starting with @: the player's own screen).
python highlight.py <out.mp4> <run>:<from>:<secs>:<caption> [...]"""
import subprocess, sys
from pathlib import Path
import cv2
import lab
out = Path(sys.argv[1]).resolve(); raw = out.with_suffix('.raw.mp4'); w = None
for part in sys.argv[2:]:
    run, t0, secs, text = part.split(':', 3); v = cv2.VideoCapture(str(lab.LAB / 'runs' / run / 'raw.mp4')); fps = v.get(5)
    v.set(1, int(float(t0) * fps))
    for _ in range(int(float(secs) * fps)):
        ok, f = v.read()
        if not ok: break
        h = f.shape[1] // 2; own = text[0] == '@'; f = f[:, :h // 2 * 2] if own else f[:, h:h + h // 2 * 2]
        g, k = f.shape[:2]; z = f if own else f[int(g * .18):int(g * .83), int(k * .18):int(k * .83)]; f = cv2.resize(z, (k, g), interpolation=cv2.INTER_CUBIC)  # in closer
        if w is None: size = (f.shape[1], f.shape[0]); w = cv2.VideoWriter(str(raw), cv2.VideoWriter_fourcc(*'mp4v'), fps, size)
        f = cv2.resize(f, size)
        for c, t in (((0, 0, 0), 5), ((255, 255, 255), 2)): cv2.putText(f, text.lstrip('@'), (24, size[1] - 28), 0, 0.9, c, t, cv2.LINE_AA)
        w.write(f)
w.release()
subprocess.run(['powershell', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', str(Path(__file__).with_name('tomp4.ps1')), '-In', str(raw), '-Out', str(out)], check=True)
raw.unlink(); print(out, out.stat().st_size)
