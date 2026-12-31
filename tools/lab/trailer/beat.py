"""The music a trailer gets if it has none of its own: played here, note by note, so it's anybody's to use. 150 beats a minute (a beat's .4 s: 8 ticks of the game),
so a fight arranged in beats (see stage.py) lands on it.   python beat.py out.wav 32 drop=8.8
It strolls (electric piano, a brushed beat, a plucked shamisen) up to the drop, holds its breath for a beat, and goes: a driven bass, a bell riff, claps on the half,
the shamisen over the top of it. drop=0: straight in. calm=24: back to the stroll from there. key: up or down so many semitones."""
import sys, wave
import numpy as np
from scipy.signal import butter, fftconvolve, lfilter, sosfilt
R = 44100; B = .4; RNG = np.random.default_rng(11)
hz = lambda n: 440 * 2 ** ((n - 69) / 12)
def T(d): return np.arange(int(d * R)) / R
def band(x, lo, hi, o=2):
    return sosfilt(butter(o, [lo, hi], 'band', fs=R, output='sos') if lo and hi else butter(o, lo or hi, 'high' if lo else 'low', fs=R, output='sos'), x)
def keys(n, d, v=1.): # an electric piano: a bell on top of a soft tone, the bell gone first
    t = T(d + .5); f = hz(n); e = np.exp(-t * 1.5) * np.minimum(1, t / .004) * np.clip((d + .5 - t) / .4, 0, 1)
    return v * e * (np.sin(2 * np.pi * f * t + (1.1 * v) * np.exp(-t * 4) * np.sin(2 * np.pi * f * t)) + .18 * np.exp(-t * 14) * np.sin(2 * np.pi * f * 7 * t) + .25 * np.sin(2 * np.pi * f * 2.003 * t) * np.exp(-t * 3))
def pluck(n, d=1.2, v=1., hard=.5): # a string, struck: noise going round a loop as long as the note is
    f = hz(n); p = int(R / f - .5); x = np.zeros(int(d * R)); b = RNG.uniform(-1, 1, p); b = b - (1 - hard) * np.roll(b, 1) * .6; x[:p] = b; a = np.zeros(p + 2); a[0] = 1; a[p] = a[p + 1] = -.4972 * (.992 if d < 1 else .996)
    y = lfilter([1], a, x); y = y + .7 * band(y, 900, 3200) + .35 * RNG.normal(0, 1, len(y)) * np.exp(-T(len(y) / R)[:len(y)] / .006); return v * .55 * y * np.clip((len(y) - np.arange(len(y))) / 900, 0, 1)
def bell(n, d=.34, v=1.): # the cowbell this kind of music's made of
    t = T(d); f = hz(n); s = np.sign(np.sin(2 * np.pi * f * t)) + np.sign(np.sin(2 * np.pi * f * 1.504 * t)); return v * .4 * np.tanh(1.6 * band(s, f * .9, min(9000, f * 6))) * (np.exp(-t * 16) * .7 + np.exp(-t * 6) * .3) * np.minimum(1, t / .001)
def bass(n, d, v=1., slide=None, drive=3.2):
    t = T(d); f = np.full(len(t), hz(n))
    if slide is not None: k = np.clip((t - d * .55) / (d * .25), 0, 1); f = f * (hz(slide) / hz(n)) ** (k * k * (3 - 2 * k))
    s = np.sin(2 * np.pi * np.cumsum(f * (1 + 1.2 * np.exp(-t / .018))) / R); return v * np.tanh(drive * s * np.exp(-t * .9)) * np.clip((d - t) / .03, 0, 1) * .8
def kick(v=1.): t = T(.34); return v * (np.sin(2 * np.pi * (47 * t + 4.6 * (1 - np.exp(-t / .021)))) * np.exp(-t * 11) + .35 * RNG.normal(0, 1, len(t)) * np.exp(-t / .0025))
def clap(v=1.):
    t = T(.32); e = sum(np.where(t >= q, np.exp(-(t - q) / .007), 0) for q in (0, .011, .021)) * .5 + np.where(t >= .03, np.exp(-(t - .03) / .075), 0); return v * band(RNG.normal(0, 1, len(t)), 900, 7000) * e * .9 + v * .35 * np.sin(2 * np.pi * 190 * t) * np.exp(-t * 26)
def hat(v=1., d=.03): t = T(d * 6); return v * band(RNG.normal(0, 1, len(t)), 7500, None) * np.exp(-t / d) * .5
def rim(v=1.): t = T(.08); return v * (np.sin(2 * np.pi * 1700 * t) * .5 + band(RNG.normal(0, 1, len(t)), 1500, 6000)) * np.exp(-t / .012) * .6
def rise(d): t = np.linspace(0, 1, int(d * R)); n = RNG.normal(0, 1, len(t)); return (band(n, 600, 2500) * (1 - t) + band(n, 2500, 11000) * t) * t ** 2.5
CHORDS = [(45, (57, 60, 64, 67, 71)), (41, (57, 60, 64, 65, 72)), (38, (57, 60, 62, 65, 69)), (40, (56, 59, 62, 64, 71))] # Am9 Fmaj7 Dm7 E7
RIFF = [(0, 69), (.75, 72), (1.5, 76), (2, 74), (2.75, 72), (3.5, 69), (4, 69), (4.75, 72), (5.5, 77), (6, 76), (6.75, 72), (7.25, 74)]
TUNE = [(0, 81), (.5, 79), (.75, 76), (1.5, 74), (2, 76), (3, 72), (3.5, 74), (4, 76), (4.5, 79), (5, 81), (6, 84), (6.5, 83), (7, 79)]
def song(long, drop=8., calm=None, key=0):
    calm = long + 9 if calm is None else calm; N = int((long + 3) * R); lead, low, drum, room = (np.zeros((N, 2)) for _ in range(4)); kicks = []
    def put(bus, at, s, v=1., pan=0., wet=0.):
        i = int(at * R); s = s[:max(0, N - i)] * v
        if at < 0 or not len(s): return
        for c, g in ((0, 1 - max(0, pan)), (1, 1 + min(0, pan))):
            bus[i:i + len(s), c] += s * g
            if wet: room[i:i + len(s), c] += s * g * wet
    def stroll(a, z, phase=0):
        n = int(round((z - a) / B))
        for q in range(0, n, 8): # (two bars to a chord, half time)
            root, notes = CHORDS[(q // 8 + phase) % 4]; at = a + q * B
            for j, note in enumerate(notes): put(lead, at + .012 * j, keys(note + key, min(3.1, z - at), .8), .2, (j - 2) * .22, .5); at + 1.8 < z and put(lead, at + 2 + .01 * j, keys(note + key, min(1.1, z - at - 2), .45), .16, (j - 2) * .22, .5)
            for g, d in ((0, 1.1), (1.5, .4), (2.0, .9)): at + g * 1 < z - .1 and put(low, at + g, band(bass(root + key, min(d, z - at - g), 1, None, 1.6), 0, 900), .13)
        for q in range(n):
            at = a + q * B
            if q % 8 in (0, 5): put(drum, at, band(kick(), 0, 3000), .32)
            if q % 8 == 4: put(drum, at, rim(), .4, .1, .4)
            for h in (0, .5): put(drum, at + h * B * 1.12, hat(1, .018), .2 if h else .3, .25)
        for q in range(0, n, 16):
            for g, note in [(2, 76), (2.5, 79), (3, 76), (4.5, 74), (5, 72), (9, 69), (9.5, 72), (10, 74), (12, 76)]: a + (q + g) * B < z - .3 and put(lead, a + (q + g) * B, pluck(note + key, 1.1, 1, .4), .42, -.3, .5)
    def go(a, z):
        n = int(round((z - a) / B))
        for q in range(0, n, 8):
            k = q // 8; root = CHORDS[k % 4][0]; at = a + q * B; full = k % 4 != 3
            for g, d, sl in ((0, 1.15, None), (1.2, .55, None), (2.0, .75, None), (2.6, .55, root + 12)): at + g < z - .05 and put(low, at + g, bass(root - 12 + key + (0 if g != 2 else 0), min(d, z - at - g), 1, sl and sl + key - 12, 5), .3)
            for g in ((0, 1.5, 3, 5, 6.5) if k % 2 == 0 else (0, 1.5, 3, 5, 5.5, 7)): at + g * B < z and (put(drum, at + g * B, kick(), .62), kicks.append(at + g * B))
            put(drum, at + 4 * B, clap(), .95, 0, .35) if at + 4 * B < z else None
            for h in range(16):
                t = at + h * B / 2
                if t < z: put(drum, t, hat(1, .022 if h % 4 else .05), .34 if h % 2 else .46, .2)
            if at + 8 * B <= z + .01:
                for h in range(12 if k % 2 else 6): put(drum, at + (6 if k % 2 else 3) * B + h * B / 6, hat(1, .015), .1 + .018 * h, -.35) # (a roll)
            up = {41: -4, 38: 5, 40: -5}.get(root, 0) * 0
            for g, note in RIFF:
                t = at + g * B
                if t < z: put(lead, t, bell(note + key + up + (0 if full else -1 if note in (69, 77) else 0)), .5, .12, .22)
            if k % 4 >= 2 or k >= 4:
                for g, note in TUNE:
                    t = at + g * B
                    if t < z: put(lead, t, pluck(note + key - 0, .8, 1, .9), .62, -.25, .35)
            put(drum, at, band(RNG.normal(0, 1, int(1.6 * R)), 3500, None) * np.exp(-T(1.6)[:int(1.6 * R)] / .5), .16, 0, .3) if k % 4 == 0 else None
    if drop > 0:
        stop = drop - B * 2; stroll(0, stop); put(drum, stop, band(kick(), 0, 900), .5); put(drum, drop - B * 1.9, rise(B * 1.9), .17, 0, .2)
        for h, note in enumerate((64, 69, 72, 76)): put(lead, drop - B + h * B / 4, pluck(note + key, .5, 1, .9), .3, 0, .5)
    put(drum, drop, bass(33 - 12 + key, 1.6, 1, None, 1.5), .3); go(drop, min(calm, long)); calm < long and stroll(calm, long)
    duck = np.ones(N)
    for k in kicks: i = int(k * R); m = min(N - i, int(.2 * R)); duck[i:i + m] = np.minimum(duck[i:i + m], .35 + .65 * np.linspace(0, 1, max(1, m)) ** .7)
    t = T(1.5); ir = np.stack([band(RNG.normal(0, 1, len(t)), 250, 6500) * np.exp(-t / .33) for _ in 'lr'], 1); ir /= np.sqrt((ir ** 2).sum(0)); wet = np.stack([fftconvolve(room[:, c], ir[:, c])[:N] for c in (0, 1)], 1)
    o = drum + (lead + wet * .7) * (.45 + .55 * duck)[:, None] + low * duck[:, None]; o = o - np.stack([band(o[:, c], 0, 28) for c in (0, 1)], 1); o = o + .35 * np.stack([band(o[:, c], 1800, None) for c in (0, 1)], 1); o = np.tanh(o * 1.7) * .82; return o[:int(long * R) + 1]
def save(f, o):
    o = o if o.ndim == 2 else np.stack([o, o], 1); w = wave.open(str(f), 'wb'); w.setnchannels(2); w.setsampwidth(2); w.setframerate(R); w.writeframes((np.clip(o, -1, 1) * 32000).astype('<i2').tobytes()); w.close()
if __name__ == '__main__':
    k = dict(q.split('=') for q in sys.argv[3:]); o = song(float(sys.argv[2]), **{a: int(b) if a == 'key' else float(b) for a, b in k.items()}); save(sys.argv[1], o)
    for i in range(0, len(o), int(1.6 * R)): p = o[i:i + int(1.6 * R)].mean(1); s = np.abs(np.fft.rfft(p)) ** 2; f = np.fft.rfftfreq(len(p), 1 / R); print(f'{i / R:5.1f}s  {20 * np.log10(np.sqrt((p ** 2).mean()) + 1e-9):6.1f} dB  low {s[f < 150].sum() / s.sum():.2f}  mid {s[(f >= 150) & (f < 2500)].sum() / s.sum():.2f}  high {s[f >= 2500].sum() / s.sum():.2f}')
