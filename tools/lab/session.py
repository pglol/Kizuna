"""Plays drills on the lab clients, records them, and lays out what to look at.

  python session.py <out name> <drill> [drill ...]      (python session.py list: what there is)

LabA fights; LabB is the side camera (what another player sees, over the network). Left in the picture is
LabA's own view, right is LabB's. Out: <lab>/runs/<name>/ clip.mp4 (H.264), marks.json, the traces' stamps.
"""
import json, subprocess, sys, time
from pathlib import Path
import cv2, numpy as np
import lab, play

P = {}
def say(*cs):
    for c in cs: lab.say(c)

def trace(cmd):
    for n in ('LabA', 'LabB'):
        d = lab.LAB / n / 'kata_trace'; d.mkdir(exist_ok=True); (d / 'command').write_text(cmd)

def clear_menu(p):
    """Kata's menu is dark all down its right side; a window that opened it (it lost the pointer) gets one Escape."""
    for _ in range(2):
        g = play.Grab(p); f = g.frame(); g.close()
        if f[150:600, 1000:1240].mean() > 70: return
        play.u.PostMessageW(p.h, 0x100, 0x1B, 0x00010001); time.sleep(0.05); play.u.PostMessageW(p.h, 0x101, 0x1B, 0xC0010001); time.sleep(0.8)
    raise SystemExit('a menu is still open on the lab window')

def scene(a, dummy=True, x=0.5, gap=0):
    """LabA on the mark facing south, one fresh training dummy 2.5 in front, the camera square to the line."""
    a.release()
    say('kata dummies clear', f'tp LabA {x} -60 0.5 0 0', 'effect give LabA minecraft:instant_health 1 10 true')
    if dummy: say('execute as LabA at LabA run kata dummy')
    a.wait(2.6)  # (until it's whole: it arrives out of ash)

def string(a):
    a.tap('r', then=0.4)
    for _ in range(4): a.tap('left', s=0.06, then=0.30)
    a.wait(0.8)
def heavy(a):
    a.tap('r', then=0.4); a.down('left'); a.wait(0.7); a.up('left'); a.wait(1.4)
def launcher(a):
    a.tap('r', then=0.4); a.down('w'); a.wait(0.12); a.up('w')
    a.down('space'); a.wait(0.05); a.tap('left', s=0.06); a.up('space'); a.wait(0.45)
    for _ in range(3): a.tap('left', s=0.06, then=0.34)
    a.wait(1.6)
def directions(a):
    a.tap('r', then=0.4)
    for k in ('w', 's', 'a', 'd'):
        a.down(k); a.wait(0.05); a.tap('left', s=0.06, then=0.05); a.up(k); a.wait(0.75)
def rightkicks(a):
    a.tap('r', then=0.4)
    for k in ('w', 'a', 'd'):
        a.down(k); a.wait(0.05); a.down('left'); a.wait(0.45); a.up('left', k); a.wait(1.1)
def dodge(a):
    a.tap('r', then=0.4)
    for k in ('a', 'd', 's'):
        a.down(k); a.wait(0.04); a.tap('alt', s=0.06); a.up(k); a.wait(0.8)
def shadow(a):
    """The string and the light strikes each way, at nobody: the clean look at the shapes."""
    string(a)
    for k in ('a', 'd', 's'):
        a.down(k); a.wait(0.05); a.tap('left', s=0.06, then=0.05); a.up(k); a.wait(0.8)
SOLO = {'shadow'}
DRILLS = {'shadow': shadow, 'string': string, 'heavy': heavy, 'launcher': launcher, 'directions': directions, 'heavies': rightkicks, 'dodge': dodge}

def main(name, drills):
    out = lab.LAB / 'runs' / name; out.mkdir(parents=True, exist_ok=True)
    for n in ('LabA', 'LabB'): P[n] = play.Player(int((lab.LAB / n / 'pid').read_text()))
    a, b = P['LabA'], P['LabB']
    play.place(a, 0, 360); play.place(b, 1280, 360)
    say('gamemode adventure LabA', 'gamemode spectator LabB', 'kill @e[tag=cam]', 'summon item_display 0 -58.9 2.2 {Rotation:[-90f,4f],Tags:["cam"]}', 'tp LabB 0 -58 2')
    time.sleep(0.6); say('spectate @e[tag=cam,limit=1] LabB'); clear_menu(b); a.enter(); clear_menu(a)
    marks, why = [], None
    try:
        with play.Recorder([a, b], out / 'raw.mp4') as r:
            trace('start'); a.wait(0.7)
            for d in drills:
                scene(a, dummy=d not in SOLO); say(f"tp @e[tag=cam] {'1.2 -59.0 1.3' if d in SOLO else '0 -58.9 2.2'} -90 4"); a.wait(0.3); marks.append([d, round(r.now(), 2)]); DRILLS[d](a)
    except play.Stopped as e: why = str(e)
    finally:
        a.release(); trace('stop'); play.unplace(a); play.unplace(b)
    (out / 'marks.json').write_text(json.dumps({'marks': marks, 'end': r.times[-1], 'captured_fps': r.real(), 'stopped': why}))
    subprocess.run(['powershell', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', str(Path(__file__).with_name('tomp4.ps1')), '-In', str(out / 'raw.mp4'), '-Out', str(out / 'clip.mp4')], check=True)
    print(out, 'captured', round(r.real(), 1), 'fps;', marks, why or '')

def sheet(name, t0, t1, n=12, view='B', cols=4, w=480):
    """n frames between two moments, as one picture (view A: LabA's own, B: the side camera)."""
    out = lab.LAB / 'runs' / name; v = cv2.VideoCapture(str(out / 'raw.mp4')); fps = v.get(5); t = []
    for s in np.linspace(t0, t1, n):
        v.set(1, int(s * fps)); ok, f = v.read()
        if not ok: break
        h = f.shape[1] // 2; f = f[:, :h] if view == 'A' else f[:, h:]
        f = cv2.resize(f[100:660, 260:1120] if view == 'B' else f, (w, int(w * 0.62)), interpolation=cv2.INTER_AREA)
        cv2.putText(f, f'{s:.2f}', (6, 20), 0, 0.6, (0, 0, 255), 2); t.append(f)
    while len(t) % cols: t.append(np.zeros_like(t[0]))
    p = out / f'sheet_{view}_{t0:.2f}.png'; cv2.imwrite(str(p), np.vstack([np.hstack(t[i:i + cols]) for i in range(0, len(t), cols)])); print(p)

if __name__ == '__main__':
    if sys.argv[1] == 'list': print(*DRILLS)
    elif sys.argv[1] == 'sheet': sheet(sys.argv[2], float(sys.argv[3]), float(sys.argv[4]), *(int(x) for x in sys.argv[5:6]), **({'view': sys.argv[6]} if len(sys.argv) > 6 else {}))
    else: main(sys.argv[1], sys.argv[2:])
