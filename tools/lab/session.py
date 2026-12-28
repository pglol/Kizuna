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

def scene(a, dummy=True, mob=None, x=0.5, gap=0):
    """LabA on the mark facing south, one fresh training dummy 2.5 in front, the camera square to the line."""
    a.release()
    say('kata dummies clear', 'kill @e[tag=mob]', 'kill @e[type=item]', f'tp LabA {x} -60 0.5 0 0', 'effect give LabA minecraft:instant_health 1 10 true')
    if dummy: say('execute as LabA at LabA run kata dummy')
    if mob: say(f'execute as LabA at LabA run summon {mob} ~ ~ ~2 {{Tags:["mob"],Silent:1b,Rotation:[180f,0f],attributes:[{{id:"minecraft:generic.movement_speed",base:0.0}},{{id:"minecraft:generic.max_health",base:500.0}},{{id:"minecraft:generic.attack_damage",base:0.0}},{{id:"minecraft:generic.follow_range",base:0.0}}],Health:500f}}')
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
def style(a):
    """What makes a style itself: how it stands, a string, a heavy, then each way out of a strike."""
    a.tap('r', then=2.2)
    for then in (0.42, 0.46, 1.1): a.tap('left', s=0.05, then=then)
    a.down('left'); a.wait(0.6); a.up('left'); a.wait(1.3)
    for k in ('a', 'd', 's', 'w'):
        a.down(k); a.wait(0.04); a.tap('alt', s=0.06); a.up(k); a.wait(0.75)
def hold(a):
    """Locked on and waiting: the stance has to last on the other screen until it's let go of (at 9.4 s), then end."""
    a.tap('r', then=1.5); a.tap('left', s=0.05, then=7.9); a.tap('r', then=4)
def dodge(a):
    a.tap('r', then=0.4)
    for k in ('a', 'd', 's', 'w'):
        a.down(k); a.wait(0.04); a.tap('alt', s=0.06); a.up(k); a.wait(0.8)
    for k in ('w', 'a'):  # straight into a counter
        a.down(k); a.wait(0.04); a.tap('alt', s=0.06); a.up(k); a.wait(0.12); a.tap('left', s=0.04, then=0.2); a.tap('left', s=0.04, then=0.9)
def shadow(a):
    """The string and the light strikes each way, at nobody: the clean look at the shapes."""
    string(a)
    for k in ('a', 'd', 's'):
        a.down(k); a.wait(0.05); a.tap('left', s=0.06, then=0.05); a.up(k); a.wait(0.8)
def kicks(a):
    """Three light kicks and a held one, whatever kicks deck.py put on the front hand."""
    a.tap('r', then=0.5)
    for _ in range(3): a.tap('left', s=0.05, then=0.85)
    a.down('left'); a.wait(0.55); a.up('left'); a.wait(1.1)
def eachmove(a, back):
    """Each move of the row in turn on a mob: the lights in the deck's order (close enough together that the chain
    goes on to the next), then, on a fresh one, the heavy. (Back: a drag of the mouse down while locked on.)"""
    a.tap('r', then=0.4)
    for held, then in ((0.05, 0.85), (0.05, 0.85), (0.05, 1.2), (0.6, 1.2)):
        if held > 0.1:
            say('kill @e[tag=mob]', 'tp LabA 0.5 -60 0.5 0 0', 'execute as LabA at LabA run summon husk ~ ~ ~2 {Tags:["mob"],Silent:1b,Rotation:[180f,0f],Health:200f,attributes:[{id:"minecraft:generic.follow_range",base:0.0},{id:"minecraft:generic.attack_damage",base:0.0},{id:"minecraft:generic.movement_speed",base:0.0},{id:"minecraft:generic.max_health",base:200.0}]}')
            a.wait(0.5); a.tap('r', then=0.3)
        if back: a.turn(0, 25, s=0.1); a.wait(0.05)
        a.down('left'); a.wait(held); a.up('left'); a.wait(then)
def eachfront(a): eachmove(a, False)
def eachback(a): eachmove(a, True)
def kill(a):
    """A heavy, then one that kills: the dust, the sparks and the ash."""
    a.wait(0.2); say('kill @e[type=husk]'); a.wait(2.6); a.tap('r', then=0.4); a.down('left'); a.wait(0.7); a.up('left'); a.wait(1.0)
    say('kill @e[type=husk]'); a.wait(2.6)
    say('execute as LabA at LabA run kata dummy'); a.wait(2.4); say('kata dummies clear'); a.wait(2.6)
def slip(a):
    """A sparring partner coming at LabA, who only dodges: some of it is slipped clean."""
    say('execute as LabA at LabA run kata spar 1 3'); a.wait(2.0)
    say('execute as LabA at LabA run tp @e[type=!player,type=!item_display,distance=..16,limit=1] ~ ~ ~2 180 0'); a.wait(0.15); a.tap('r', then=0.1)
    for i in range(14):
        a.down('ad'[i % 2]); a.wait(0.04); a.tap('alt', s=0.05); a.up('ad'[i % 2]); a.wait(0.62)
    say('kata spar stop')
def dodgesolo(a): dodge(a)
def block(a):
    """Guard held while a sparring partner comes at LabA."""
    say('execute as LabA at LabA run kata spar 1 3'); a.wait(2.0)
    say('execute as LabA at LabA run tp @e[type=!player,type=!item_display,distance=..16,limit=1] ~ ~ ~2 180 0'); a.wait(0.15); a.tap('r', then=0.1)
    a.down('right'); a.wait(6.5); a.up('right'); a.wait(0.3); say('kata spar stop')
def kicksolo(a): kicks(a)
def backs(a):
    """The same from the back stance (a quick drag of the mouse down takes it), one light and one held at a time."""
    a.tap('r', then=0.5)
    for held in (0.05, 0.55):
        a.turn(0, 25, s=0.12); a.wait(0.1); a.turn(0, -25, s=1.4); a.wait(0.2)
        a.down('left'); a.wait(held); a.up('left'); a.wait(1.2)
def fast(a):
    """Clicking as a player does in a fight: a new press every fifth of a second or so."""
    a.tap('r', then=0.4)
    for _ in range(12): a.tap('left', s=0.04, then=0.16)
    a.wait(1.0)
def fastsolo(a): fast(a)
def fastmob(a): fast(a)
def impact(a):
    """One held strike at a time on a fresh target each: how far it sends them."""
    a.tap('r', then=0.4)
    for held in (0.05, 0.3, 0.9):
        a.down('left'); a.wait(held); a.up('left'); a.wait(1.7)
def zombie(a): impact(a)
def launchmob(a): launcher(a)
def launchmob2(a): launcher(a)
def backsolo(a): backs(a)
MOB = {'kill', 'hold', 'style', 'eachfront', 'eachback', 'zombie', 'fastmob', 'launchmob', 'launchmob2'}
SOLO = {'shadow', 'kicksolo', 'backsolo', 'fastsolo', 'dodgesolo', 'block', 'slip'}
HIGH = {'launcher', 'launchmob', 'launchmob2'}  # (up in the air: the camera back and up)
DRILLS = {'kill': kill, 'slip': slip, 'hold': hold, 'style': style, 'shadow': shadow, 'kicks': kicks, 'kicksolo': kicksolo, 'backs': backs, 'impact': impact, 'fast': fast, 'fastsolo': fastsolo, 'fastmob': fastmob, 'zombie': zombie, 'eachfront': eachfront, 'eachback': eachback, 'launchmob': launchmob, 'launchmob2': launchmob2, 'backsolo': backsolo, 'string': string, 'heavy': heavy, 'launcher': launcher, 'directions': directions, 'heavies': rightkicks, 'dodge': dodge, 'dodgesolo': dodgesolo, 'block': block}

BEFORE = {}  # (what to do ahead of a drill: see moves.py)

def main(name, drills):
    out = lab.LAB / 'runs' / name; out.mkdir(parents=True, exist_ok=True)
    for n in ('LabA', 'LabB'): P[n] = play.Player(int((lab.LAB / n / 'pid').read_text()))
    a, b = P['LabA'], P['LabB']
    play.place(a, 0, 360); play.place(b, 1280, 360)
    say('gamemode adventure LabA', 'gamemode spectator LabB', 'kill @e[tag=cam]', 'summon item_display 0 -58.9 2.2 {teleport_duration:2,Rotation:[-90f,4f],Tags:["cam"]}', 'tp LabB 0 -58 2')
    time.sleep(0.6); say('spectate @e[tag=cam,limit=1] LabB'); clear_menu(b); a.enter(); clear_menu(a)
    marks, why = [], None
    try:
        with play.Recorder([a, b], out / 'raw.mp4') as r:
            trace('start'); seen = lab.LAB / 'LabB/kata_trace/command'
            while seen.exists() and r.now() < 3: time.sleep(0.005)
            began = r.now(); a.wait(0.7)  # (when LabB's trace starts, on the film's clock)
            for d in drills:
                if d in BEFORE: BEFORE[d]()
                scene(a, dummy=d not in SOLO and d not in MOB, mob='minecraft:husk' if d in MOB else None); say(f"tp @e[tag=cam] {'1.2 -59.0 1.3' if d in SOLO else '-2.5 -55.6 3' if d in HIGH else '0 -58.9 2.2'} -90 4"); a.wait(0.3); marks.append([d, round(r.now(), 2)]); DRILLS[d](a)
    except play.Stopped as e: why = str(e)
    finally:
        a.release(); trace('stop'); play.unplace(a); play.unplace(b)
    (out / 'marks.json').write_text(json.dumps({'marks': marks, 'trace': began, 'end': r.times[-1], 'captured_fps': r.real(), 'stopped': why}))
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
