#!/usr/bin/env python3
"""
clips.py [out.png] [name ...] : the clips of the opening's face-off, written out to kata-mod/src/main/resources/kata/animations.

Each is set out below as where the hands and the feet are and how the trunk leans, every so often; the arms and legs are worked out
from that, on one smooth line through all of it, 30 times a second. Hands that meet really meet, and feet that are stood on stay put.
With a picture's name it also draws them (front and from the corner), to be looked at without the game.

Places are model pixels, as in the game: x to their left, y down (0 the neck, 12 the hips, 24 the floor), z behind them. Hands go with the
chest. R, L: the hands. E: how far the elbows stick out (0 hanging .. 1 level). C, H: chest and head (pitch, yaw, roll). O: the hips shifted.
F, G: the right foot and the left.
"""
import json, os, sys
import numpy as np

OUT = os.path.join(os.path.dirname(os.path.abspath(__file__)), "../../kata-mod/src/main/resources/kata/animations")
RATE = 30
REST = dict(R=(-5.9, 12.1, -1.0), L=(5.9, 12.1, -1.0), E=(.15, .15), C=(2, 0, 0), H=(0, 0, 0), O=(0, .25, 0), F=(-2.3, 24, .3), G=(2.3, 24, -.3))
# Leaning into it, fists half up: where each of them goes from into the run.
GO = dict(R=(-5.4, 9.4, -5.0), L=(5.2, 8.8, -5.8), E=(.25, .25), C=(13, -6, 0), H=(-9, 4, 0), O=(0, 1.1, -.6))
GUARD = dict(R=(-2.9, 4.6, -5.8), L=(2.3, 4.0, -7.4), E=(.1, .1), C=(5, 13, 0), H=(4, -10, 0), O=(0, .8, 0), F=(-3.4, 24, 2.4), G=(2.8, 24, -1.8))



def at(chest, up, across=1.2, reach=10.2):
    """Where the right hand goes, with the chest leant and turned like that, to point straight ahead of them: so far up (degrees), and so far in from the shoulder."""
    p, y, r = np.radians(chest); d = np.array([across / 10, -np.tan(np.radians(up)), -1]); d /= np.linalg.norm(d)
    M = np.array([[np.cos(y), 0, np.sin(y)], [0, 1, 0], [-np.sin(y), 0, np.cos(y)]]) @ np.array([[1, 0, 0], [0, np.cos(p), -np.sin(p)], [0, np.sin(p), np.cos(p)]])
    return tuple(np.array([-5, 2, 0]) + M.T @ d * reach)


def pointing(chest, up=3, **k):
    return dict(C=chest, R=at(chest, up), **k)


CLIPS = {
    # The biggest: a fist into the other palm, pressed, the neck let roll over after it; then the other way about. Well out in front of him,
    # clear of a coat, elbows out. Cracks at 0.95 and 1.75.
    "knuckles": dict(length=3.6, blend_in=.3, blend_out=.35, keys=[
        (0, REST), (.4, dict(R=(-4.3, 7.0, -7.0), L=(4.4, 6.6, -8.0), E=(.6, .6), C=(1, -3, 1))), (.68, dict(R=(-3.2, 5.6, -7.0), L=(3.0, 5.6, -8.2), E=(.85, .85), C=(-1, -5, 1), O=(-.3, .2, 0), H=(-2, 0, -2))),
        (.84, dict(R=(-1.5, 5.8, -7.0), L=(1.6, 5.7, -8.3), E=(.95, .85), C=(2, 0, 0))), (.95, dict(R=(-.5, 6.0, -7.1), L=(1.5, 5.9, -8.3), E=(1, .9), C=(8, 7, -3), O=(.5, .6, 0), H=(4, -3, 3))),
        (1.08, dict(H=(6, -5, 12))), (1.25, dict(R=(-.3, 6.2, -7.0), L=(1.7, 6.1, -8.2), E=(1, .9), C=(9, 8, -3), O=(.6, .65, 0), H=(3, -6, 15))),
        (1.48, dict(R=(-3.0, 5.6, -8.2), L=(3.2, 5.6, -7.0), E=(.85, .85), C=(-1, 2, 0), O=(.1, .2, 0), H=(-5, 0, 4))), (1.64, dict(R=(-1.6, 5.7, -8.3), L=(1.5, 5.8, -7.0), E=(.85, .95), C=(2, 0, 0))),
        (1.75, dict(R=(-1.5, 5.9, -8.3), L=(.5, 6.0, -7.1), E=(.9, 1), C=(8, -7, 3), O=(-.5, .6, 0), H=(4, 3, -3))), (1.88, dict(H=(6, 5, -12))), (2.1, dict(R=(-1.7, 6.1, -8.2), L=(.3, 6.2, -7.0), E=(.9, 1), C=(9, -8, 3), O=(-.6, .65, 0), H=(2, 6, -15))),
        (2.5, dict(R=(-5.4, 10.6, -5.2), L=(5.2, 10.4, -5.4), E=(.3, .3), C=(0, 0, 0), O=(0, .25, 0), H=(-7, 0, -3))),
        (3.1, GO), (3.6, dict(GO, C=(16, -8, 0), O=(0, 1.3, -.9)))]),
    # The other one: the neck round, a shoulder, then one arm pulled across the chest.
    "stretch": dict(length=5.8, blend_in=.35, blend_out=.35, keys=[
        (0, REST), (.45, dict(H=(8, 0, 17), C=(3, 0, 1.5), O=(.3, .3, 0))), (.85, dict(H=(23, 0, 8), C=(5, 0, 1), R=(-5.7, 12, -1.8), L=(5.7, 12, -1.8))), (1.2, dict(H=(17, 0, -12), C=(4, 0, -1))), (1.55, dict(H=(2, 0, -19), C=(1, 0, -2), O=(-.3, .3, 0))), (1.9, dict(H=(-5, 0, -4), C=(0, 0, 0))),
        (1.75, dict(R=(-6.3, 11.9, 1.2), E=(.3, .15))), (2.05, dict(R=(-7.6, 11.0, 1.8), L=(5.9, 12, -.8), E=(.6, .15), C=(-1, 7, 4), O=(.2, .3, 0))), (2.35, dict(R=(-7.4, 10.4, -1.6), E=(.6, .2), C=(1, -2, 3))), (2.6, dict(R=(-5.9, 11.4, -3.2), E=(.25, .2), C=(3, -6, 0), H=(0, 3, 2))),
        (3.1, dict(R=(-6.0, 11.8, -1.6), L=(6.0, 11.8, -1.6), C=(1, 0, 0), H=(-2, 0, 0), E=(.2, .2))), (3.5, dict(L=(6.4, 7.2, -8.2))), (3.8, dict(R=(-3.4, 7.6, -8.0), L=(1.2, 3.4, -9.9), E=(.4, .5), C=(1, 2, 0), H=(0, 0, 0))), (4.1, dict(R=(.7, 5.4, -8.3), L=(-2.4, 3.1, -8.2), E=(.55, .9), C=(1, 10, 0), O=(-.3, .35, 0), H=(-2, -4, -2))),
        (4.4, dict(R=(-.1, 5.0, -7.5), L=(-3.0, 3.0, -7.9), E=(.6, 1), C=(0, 19, 1), O=(-.5, .45, 0), H=(-4, -10, -6))), (4.72, dict(R=(.1, 5.1, -7.7), L=(-2.8, 3.0, -8.0), C=(0, 16, 1))), (5.0, dict(R=(-.4, 4.9, -7.3), L=(-3.2, 2.9, -7.8), E=(.6, 1), C=(0, 24, 1), O=(-.6, .45, 0), H=(-5, -14, -8))),
        (5.25, dict(R=(-4.6, 8.6, -6.6), L=(4.2, 6.6, -8.4), E=(.3, .4), C=(4, 6, 0), O=(0, .5, 0), H=(-5, -2, 0))), (5.5, GO), (5.8, dict(GO, C=(15, 6, 0), O=(0, 1.25, -.8)))]),
    # Kept ready for either of them: loosening up, a one and a two at nobody.
    "one_two": dict(length=4.6, blend_in=.3, blend_out=.35, keys=[
        (0, REST), (.5, dict(GUARD, C=(4, 12, 0))), (.85, dict(GUARD, O=(.2, 1.1, 0), C=(6, 9, 0))), (1.0, dict(L=(1.9, 2.7, -9.7), C=(6, 19, 0), E=(.15, .5), O=(.2, .9, -.6))), (1.16, dict(GUARD, C=(5, 6, 0))),
        (1.32, dict(R=(-1.4, 2.7, -9.5), L=(2.9, 3.8, -6.6), C=(8, -26, 0), E=(.6, .1), O=(-.2, 1, -1.1), H=(2, 22, 0))), (1.55, dict(GUARD, H=(4, -8, 0))), (1.95, dict(GUARD, O=(-.6, .5, .2), C=(3, 13, 3), H=(2, -10, 4))), (2.35, dict(GUARD, O=(.6, .6, .2), C=(3, 13, -3), H=(2, -10, -6))),
        (2.9, dict(REST, R=(-6.3, 11.4, -3), L=(6.3, 11.4, -3), C=(0, 2, 0), H=(-6, 0, 8), E=(.4, .4))), (3.25, dict(REST, R=(-6.4, 11.5, -2), L=(6.4, 11.5, -2), C=(0, -2, 0), H=(-6, 0, -7), E=(.4, .4))), (4.0, dict(REST, **GO)), (4.6, dict(REST, **dict(GO, C=(16, -7, 0))))]),
    # The boy who started it: you, there.
    "point": dict(length=2.5, blend_in=.12, blend_out=.45, keys=[
        (0, REST), (.2, dict(R=(-6.3, 9.0, 1.0), L=(5.7, 11.2, -2.2), C=(0, 9, 0), E=(.5, .25), O=(0, .3, .5), H=(2, -4, 0))), (.44, pointing((6, -17, 0), L=(5.8, 10.8, -1.0), E=(.35, .3), O=(0, .5, -1.0), H=(-4, 13, 0))), (.6, pointing((5, -15, 0), 1, H=(-5, 12, 3))),
        (1.0, pointing((3, -11, 0), -2, O=(0, .4, -.6), H=(-3, 9, 4))), (1.16, pointing((7, -18, 0), 4, O=(0, .55, -1.1), H=(-5, 14, -2))), (1.6, pointing((5, -14, 0), 1, H=(-3, 11, -3))), (2.15, dict(REST, R=(-5.7, 11, -3), L=(5.8, 11.6, -1.6))), (2.5, REST)]),
    # And them: a thumb over the shoulder, and the head with it, twice.
    "thumb": dict(length=2.0, blend_in=.15, blend_out=.4, keys=[
        (0, REST), (.3, dict(R=(-5.6, 4.6, -5.6), C=(2, -5, 0), E=(.5, .15), H=(2, -4, -0))), (.52, dict(R=(-8.3, .6, -1.2), C=(-3, 10, 2), E=(.7, .2), O=(.4, .3, .3), H=(-4, 4, -9))), (.64, dict(H=(-7, 12, -15))), (.8, dict(R=(-7.4, 1.8, -2.8), C=(0, 5, 1), H=(-3, 4, -8))), (1.0, dict(R=(-8.5, .5, -.9), C=(-4, 12, 2), H=(-6, 9, -12), O=(.5, .3, .4))), (1.1, dict(H=(-8, 14, -15))),
        (1.3, dict(R=(-7.8, 2.0, -2.0), C=(-2, 7, 1), H=(-4, 3, -6))), (1.75, dict(REST, R=(-6.2, 11, -2.6))), (2.0, REST)]),
    # Stood back with his arms folded, chin up, letting the others get on with it.
    "fold": dict(length=5.0, blend_in=.45, blend_out=.45, keys=[
        (0, REST), (.35, dict(R=(-3.2, 8.4, -6.0), L=(3.4, 7.6, -6.8), C=(0, 0, 0), E=(.3, .3))), (.75, dict(R=(2.2, 6.9, -5.4), L=(-2.4, 5.2, -6.6), E=(.2, .25), C=(-4, 3, 2), O=(.9, .35, 0), H=(-6, 0, 5))), (2.0, dict(R=(2.3, 6.8, -5.4), L=(-2.5, 5.1, -6.6), C=(-5, 4, 2), O=(1, .35, 0), H=(-7, 0, 7))),
        (3.0, dict(R=(2.2, 6.9, -5.4), L=(-2.4, 5.2, -6.6), C=(-3.5, -2, -2), O=(-.7, .35, 0), H=(-5, 0, -4))), (4.2, dict(R=(2.3, 6.8, -5.4), L=(-2.5, 5.1, -6.6), C=(-4.5, -3, -2), O=(-.9, .35, 0), H=(-7, 0, -6))), (5.0, REST)]),
    # Come on, then.
    "taunt": dict(length=1.9, blend_in=.18, blend_out=.35, keys=[
        (0, REST), (.35, dict(R=(-4.6, 4.9, -8.6), L=(6.4, 11.3, -1), C=(-3, -8, 0), E=(.2, .4), H=(-7, 5, 6), O=(0, .3, .3))), (.58, dict(R=(-4.9, 3.1, -5.8), H=(-9, 5, 9))), (.82, dict(R=(-4.6, 4.9, -8.6), H=(-6, 5, 6))), (1.06, dict(R=(-4.9, 3.1, -5.8), H=(-9, 5, 10))), (1.3, dict(R=(-5, 6.4, -6.4), H=(-4, 2, 3), C=(-1, -4, 0))), (1.9, REST)]),
    # One of your two: a foot back, sinks into it, and his hands come up.
    "set": dict(length=3.6, blend_in=.25, blend_out=.35, keys=[
        (0, REST), (.3, dict(C=(1, 0, 0), O=(.8, .3, 0), H=(3, 0, 0), F=(-2.3, 24, .3))), (.5, dict(F=(-2.9, 22.9, 1.6), O=(1, .5, 0), C=(4, 5, -2))), (.72, dict(F=(-3.4, 24, 2.6), O=(.2, .7, .3))), (1.0, dict(G=(2.3, 24, -.3), O=(-.5, .7, .4))), (1.16, dict(G=(2.7, 23.2, -1.2), O=(-.7, .8, .3))), (1.34, dict(G=(2.8, 24, -1.9), O=(0, 1.0, 0), R=(-5.2, 10.2, -4.2), L=(5.0, 9.4, -4.8), C=(6, 9, 0), H=(2, -6, 0))),
        (1.85, dict(GUARD, F=(-3.4, 24, 2.6), G=(2.8, 24, -1.9), O=(0, .9, 0))), (2.5, dict(C=(6, 13, 1), O=(.3, 1.05, 0), H=(4, -10, 1), R=(-2.9, 4.8, -5.7), L=(2.3, 4.2, -7.3))), (3.1, dict(C=(5, 13, -1), O=(-.3, .9, 0), H=(4, -10, -1), R=(-2.9, 4.5, -5.8), L=(2.3, 3.9, -7.4))), (3.6, dict(C=(8, 12, 0), O=(0, 1.1, -.5)))]),
    # The other: a breath let out, his hands shaken loose, and then up.
    "ready": dict(length=3.4, blend_in=.3, blend_out=.35, keys=[
        (0, REST), (.55, dict(C=(-3, 0, 0), O=(0, .15, 0), H=(-5, 0, 0), R=(-6.3, 11.8, -1), L=(6.3, 11.8, -1), E=(.4, .4))), (1.05, dict(C=(5, 0, 0), O=(0, .6, 0), H=(4, 0, 0), R=(-5.9, 11.7, -2.4), L=(5.9, 11.7, -2.4), E=(.15, .15))), (1.3, dict(R=(-6.5, 11.3, -2.8), L=(5.6, 11.9, -2.2))), (1.5, dict(R=(-5.7, 11.9, -2.4), L=(6.5, 11.3, -2.8))), (1.7, dict(R=(-6.3, 11.3, -3), L=(5.8, 11.7, -2.6), C=(3, 0, 0))),
        (2.0, dict(F=(-2.3, 24, .3), O=(.7, .6, 0), R=(-5.6, 9.8, -4.4), L=(5.4, 9.6, -4.6))), (2.18, dict(F=(-2.9, 23.1, 1.5), O=(.8, .7, 0))), (2.38, dict(GUARD, O=(0, .9, 0), G=(2.3, 24, -.3))), (3.0, dict(GUARD, G=(2.3, 24, -.3), C=(6, 13, 1), O=(.2, 1, 0))), (3.4, dict(GUARD, G=(2.3, 24, -.3), C=(8, 12, 0), O=(0, 1.1, -.5)))]),
}


def rx(a): c, s = np.cos(a), np.sin(a); return np.array([[1, 0, 0], [0, c, -s], [0, s, c]])
def ry(a): c, s = np.cos(a), np.sin(a); return np.array([[c, 0, s], [0, 1, 0], [-s, 0, c]])
def rz(a): c, s = np.cos(a), np.sin(a); return np.array([[c, -s, 0], [s, c, 0], [0, 0, 1]])
def rot(p, y, r): return rz(np.radians(r)) @ ry(np.radians(y)) @ rx(np.radians(p))


def line(ts, vs, t):
    """One smooth line through the points, never past them (Fritsch and Carlson)."""
    ts, vs = np.array(ts, float), np.array(vs, float)
    if len(ts) == 1 or t <= ts[0]: return vs[0]
    if t >= ts[-1]: return vs[-1]
    h = np.diff(ts); d = np.diff(vs) / h; m = np.zeros(len(ts))
    for i in range(1, len(ts) - 1):
        if d[i - 1] * d[i] > 0:
            a, b = 2 * h[i] + h[i - 1], h[i] + 2 * h[i - 1]
            m[i] = (a + b) / (a / d[i - 1] + b / d[i])
    i = min(len(h) - 1, int(np.searchsorted(ts, t, "right") - 1)); u = (t - ts[i]) / h[i]
    return (1 + 2 * u) * (1 - u) ** 2 * vs[i] + u * (1 - u) ** 2 * h[i] * m[i] + u * u * (3 - 2 * u) * vs[i + 1] + u * u * (u - 1) * h[i] * m[i + 1]


def limb(root, to, pole, a, b, way):
    """Shoulder and elbow (or hip and knee) that put the end there: pitch, yaw, roll, bend. way: -1 an elbow, 1 a knee."""
    d = np.array(to, float) - root; n = min(np.linalg.norm(d), a + b - .03); d /= np.linalg.norm(d)
    bend = np.arccos(np.clip((n * n - a * a - b * b) / (2 * a * b), -1, 1))
    own = np.array([0, a + b * np.cos(bend), way * b * np.sin(bend)]); own /= np.linalg.norm(own)
    mid = np.array([0, 1, 0.]) - own * own[1]; mid = mid if np.linalg.norm(mid) > 1e-4 else np.array([0, 0, -way]) ; mid /= np.linalg.norm(mid)
    out = np.array(pole, float) - d * np.dot(pole, d); out /= np.linalg.norm(out)
    M = np.column_stack([d, out, np.cross(d, out)]) @ np.column_stack([own, mid, np.cross(own, mid)]).T
    y = np.arcsin(np.clip(-M[2, 0], -1, 1))
    return [np.degrees(np.arctan2(M[2, 1], M[2, 2])), np.degrees(y), np.degrees(np.arctan2(M[1, 0], M[0, 0])), np.degrees(bend)]


def near(v, w):
    """The way of writing that turn nearest to the last."""
    best = None
    for p, y, r in ((v[0], v[1], v[2]), (v[0] + 180, 180 - v[1], v[2] + 180)):
        c = [q + 360 * round((l - q) / 360) for q, l in zip((p, y, r), w)]
        if best is None or sum(abs(x - l) for x, l in zip(c, w)) < sum(abs(x - l) for x, l in zip(best, w)): best = c
    return best


def solve(clip):
    tracks = {}
    for t, k in sorted(clip["keys"], key=lambda x: x[0]):
        for n, v in k.items(): tracks.setdefault(n, []).append((t, v))
    frames, last = [], {"right_arm": (0, 0, 0), "left_arm": (0, 0, 0), "right_leg": (0, 0, 0), "left_leg": (0, 0, 0)}
    for i in range(int(round(clip["length"] * RATE)) + 1):
        t = i / RATE
        v = {n: np.array([line([q[0] for q in tr], [q[1][a] for q in tr], t) for a in range(len(tr[0][1]))]) for n, tr in tracks.items()}
        f = {"t": round(t, 4), "head": list(v["H"]), "chest": list(v["C"]), "offset": list(v["O"])}
        for side, hand, s, e in (("right", "R", -1, 0), ("left", "L", 1, 1)):
            x = limb(np.array([5. * s, 2, 0]), v[hand], (s * (.25 + 1.6 * v["E"][e]), 1 - .8 * v["E"][e], .45), 4, 6.5, -1)
            last[side + "_arm"] = near(x, last[side + "_arm"]); f[side + "_arm"] = list(last[side + "_arm"]); f[side + "_forearm"] = [x[3]]
        for side, foot, s in (("right", "F", -1), ("left", "G", 1)):
            x = limb(np.array([1.9 * s, 12, 0]) + v["O"], v[foot], (.12 * s, 0, -1), 6, 6, 1)
            last[side + "_leg"] = near(x, last[side + "_leg"]); f[side + "_leg"] = list(last[side + "_leg"]); f[side + "_shin"] = [x[3]]
        frames.append(f)
    return frames


def write(name, clip, frames):
    keys = []
    for f in frames: keys.append({k: (round(v, 3) if k == "t" else [round(float(x), 2 if k == "offset" else 1) for x in (v if k == "offset" else v + [0, 0] if len(v) == 1 else v)]) for k, v in f.items()})
    with open(os.path.join(OUT, name + ".json"), "w", newline="\n") as o:
        head = {k: clip[k] for k in ("length", "blend_in", "blend_out")}
        o.write(json.dumps(head)[:-1] + ', "ease": "linear", "keys": [\n' + ",\n".join(json.dumps(k, separators=(",", ":")) for k in keys) + "\n]}\n")


# ---- drawn, to be looked at ----

def boxes(f):
    o = np.array(f["offset"]); C = rot(*f["chest"]); waist = np.array([0, 8., 0])
    ch = lambda p: C @ (p - waist) + waist + o
    out = []
    def box(at, M, lo, hi, col):
        c = np.array([[x, y, z] for x in (lo[0], hi[0]) for y in (lo[1], hi[1]) for z in (lo[2], hi[2])], float)
        out.append((np.array([at(M @ p) for p in c]), col))
    box(ch, np.eye(3), (-4, 0, -2), (4, 8, 2), (60, 62, 76)); box(lambda p: p + o, np.eye(3), (-4, 8, -2), (4, 12, 2), (50, 52, 64))
    H = rot(*f["head"]); box(lambda p: C @ (H @ p - waist) + waist + o, np.eye(3), (-4, -8, -4), (4, 0, 4), (225, 185, 150))
    nose = lambda p: C @ (H @ p - waist) + waist + o; box(nose, np.eye(3), (-3, -5, -4.3), (-1, -3, -4), (30, 30, 40)); box(nose, np.eye(3), (1, -5, -4.3), (3, -3, -4), (30, 30, 40))
    for s, n, c in ((-1, "right", (150, 70, 70)), (1, "left", (70, 90, 150))):
        A = rot(*f[n + "_arm"]); sh = np.array([5. * s, 2, 0]); B = rx(-np.radians(f[n + "_forearm"][0]))
        box(lambda p: ch(A @ p + sh), np.eye(3), (-1.5, -2, -2), (1.5, 4, 2), c)
        box(lambda p: ch(A @ (B @ p + [0, 4, 0]) + sh), np.eye(3), (-1.5, 0, -1.8), (1.5, 5, 1.8), tuple(int(q * 1.15) for q in c)); box(lambda p: ch(A @ (B @ p + [0, 4, 0]) + sh), np.eye(3), (-1.5, 5, -1.8), (1.5, 8, 1.8), (225, 185, 150))
        A2 = rot(*f[n + "_leg"]); hp = np.array([1.9 * s, 12, 0]) + o; K = rx(np.radians(f[n + "_shin"][0]))
        box(lambda p: A2 @ p + hp, np.eye(3), (-1.9, 0, -1.9), (1.9, 6, 1.9), (60, 60, 75)); box(lambda p: A2 @ (K @ p + [0, 6, 0]) + hp, np.eye(3), (-1.9, 0, -1.9), (1.9, 6, 1.9), (75, 75, 92))
    return out


def draw(path, names, every=.2):
    from PIL import Image, ImageDraw
    rows = []
    for n in names:
        fr = SOLVED[n]; step = max(1, int(round(every * RATE))); pick = fr[::step]
        for turn in (0, 50):
            V = rx(np.radians(8)) @ ry(np.radians(turn)); im = Image.new("RGB", (110 * len(pick), 150), (236, 232, 224)); d = ImageDraw.Draw(im)
            for i, f in enumerate(pick):
                faces = []
                for c, col in boxes(f):
                    q = c @ V.T
                    for ids, k in (((0, 1, 3, 2), .8), ((4, 5, 7, 6), .8), ((0, 1, 5, 4), 1.1), ((2, 3, 7, 6), .6), ((0, 2, 6, 4), 1), ((1, 3, 7, 5), .7)):
                        faces.append((q[list(ids), 2].mean(), [(55 + 110 * i + x * 4, 42 + y * 4) for x, y in q[list(ids), :2]], tuple(min(255, int(w * k)) for w in col)))
                for z, poly, col in sorted(faces, key=lambda x: -x[0]): d.polygon(poly, fill=col, outline=(20, 20, 24))
                d.text((110 * i + 3, 2), "%s %.1f" % (n, f["t"]), fill=(0, 0, 0))
            rows.append(im)
    W = max(r.width for r in rows); sheet = Image.new("RGB", (W, 150 * len(rows)), (255, 255, 255))
    for i, r in enumerate(rows): sheet.paste(r, (0, 150 * i))
    sheet.save(path)


SOLVED = {}
if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    args = sys.argv[1:]; pic = args[0] if args else None; names = args[1:] or list(CLIPS)
    for n in names:
        SOLVED[n] = solve(CLIPS[n]); write(n, CLIPS[n], SOLVED[n])
        jump = max(abs(a[k][i] - b[k][i]) * RATE for a, b in zip(SOLVED[n], SOLVED[n][1:]) for k in a if k != "t" for i in range(len(a[k])))
        print("%-10s %.1f s, quickest turn %d degrees a second" % (n, CLIPS[n]["length"], jump))
    if pic: draw(pic, names, .25)
