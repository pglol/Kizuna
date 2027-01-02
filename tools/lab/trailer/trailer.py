"""A finished video out of replays, from a list of shots anybody can edit:  python trailer.py <shots.txt> [draft]
  draft: small and quick, with a sheet of pictures of every shot, to choose by.
Only what's changed is filmed again. The list, a line each (# a note):
  replay <file.mcpr> time=12500 mend=1    whichever the shots after it are from; time: of day (6000 noon, 12500 sunset, 18000 midnight), if not as it was;
                                      mend: an old recording, with your own strikes put back as near as can be told
  size 1920 1080 60                   bars .12 (black above and below)      music <file> [from second]   (music none: silent, for a song to be put on after; no such line: drums and booms are made for it)
  beat 8.8 hits=.3 calm=24            (none given: this instead: a tune made for it, strolling to that second and then going; see beat.py)
  card BIG WORDS | small words | 1.4  words on black, for that long        end KIZUNA | small words | 3   the last one
  shot <second> <how long> <move> key=value ...      (how long of the replay it takes: slow= makes it longer to watch)
Moves: orbit (round them)  push (in on them)  pull (out from them)  side (along with them)  low (up at them from the floor)  over (one's shoulder)
       top (from above)  still (stands there and turns to watch)  rise (up and away)
Keys:  on=you|them|both|Ren|Ren+Goro (names from a staged scene; the line between those two)  from=yaw (what angle is counted from, if not that: a scene's own)  angle=degrees round from the line between the two (0 behind you, 90 beside)  turn=how far it goes round  far=blocks (4 or 4>2)
       high=blocks (1 or .3>2)  aim=how high on the body  roll=lean (0 or -8>8)  slow=.3@1.2-1.6 (that speed between those seconds of it; more with ,)
       lens=30 (long, for faces; 70 is wide)
       impact=1.43 (seconds in: the world turns inside out there; auto: each hard hit)  shake=1  zoom=1.2  late=.15 (somebody going fast is drawn that much behind where the tape has them: kept in the middle by it)  shift=.5>1 (on two: from the middle of them over to the second)  text=WORDS  flash=1 (comes in white)  fade=.5  out=.5 (into black)"""
import concurrent.futures, hashlib, json, math, os, pathlib, subprocess, sys, time, wave
import cv2, numpy as np
HERE = pathlib.Path(__file__).resolve().parent; sys.path[:0] = [str(HERE.parent), str(HERE)]
import tape
from PIL import Image, ImageDraw, ImageFont
MOVES = {'orbit': dict(angle=70, turn=60, far='4', high='.4'), 'push': dict(angle=75, turn=6, far='6>3', high='.6>.4'), 'pull': dict(angle=70, turn=8, far='3>7', high='.3>1.2'), 'side': dict(angle=90, turn=0, far='4.4', high='.2'),
    'low': dict(angle=65, turn=14, far='3.6', high='-.8', aim=1.15), 'over': dict(angle=16, turn=-4, far='3.4>3', high='.8', aim=1.3), 'top': dict(angle=80, turn=30, far='1.2', high='6>5'), 'still': dict(angle=70, turn=0, far='5', high='.4', fixed=1),
    'rise': dict(angle=60, turn=40, far='3>9', high='.5>7')}
FONT = 'C:/Windows/Fonts/impact.ttf'; SMALL = 'C:/Windows/Fonts/bahnschrift.ttf'
def span(v, k): a = [float(q) for q in str(v).split('>')]; k = k * k * (3 - 2 * k); return a[0] + (a[-1] - a[0]) * k
def read(f):
    P = dict(size=(1920, 1080, 60), bars=.1, music='', at=0., beat=None, items=[], name=pathlib.Path(f).stem); rep = None; names = {}
    def when(q):
        for n in sorted(names, key=len, reverse=True):
            if q.startswith(n): return names[n] + float(q[len(n):] or 0)
        return float(q)
    for n, l in enumerate(pathlib.Path(f).read_text(encoding='utf8').splitlines(), 1):
        l = l.split('#')[0].strip()
        if not l: continue
        w, _, r = l.partition(' '); r = r.strip()
        try:
            if w == 'replay':
                q = r.split(' '); o = dict(x.split('=', 1) for x in q if x.startswith(('time=', 'mend='))); r = ' '.join(x for x in q if not x.startswith(('time=', 'mend='))); rep = r if pathlib.Path(r).is_absolute() else str((pathlib.Path(f).parent / r).resolve())
                j = pathlib.Path(rep).with_suffix('.json'); names = json.loads(j.read_text()) if j.exists() else {}
                for k, v in sorted(o.items()):
                    if v == '0' and k == 'mend': continue
                    work = pathlib.Path(f).resolve().parent / (P['name'] + '_work'); work.mkdir(exist_ok=True); to = work / (hashlib.md5(f'{rep}{k}{v}{os.path.getmtime(rep)}'.encode()).hexdigest()[:10] + '.mcpr')
                    if not to.exists(): tape.mend(rep, to) if k == 'mend' else tape.light(rep, to, v)
                    rep = str(to)
            elif w == 'size': P['size'] = tuple(map(int, r.split()))
            elif w == 'beat': q = r.split(); P['beat'] = dict(drop=float(q[0]), **{a: float(b) for a, b in (x.split('=') for x in q[1:])})
            elif w == 'bars': P['bars'] = float(r)
            elif w == 'music': a, _, b = r.rpartition(' '); ok = a and b.replace('.', '').isdigit(); P['music'], P['at'] = (a, float(b)) if ok else (r, 0.)
            elif w in ('card', 'end'): q = [x.strip() for x in r.split('|')] + ['', '']; P['items'].append(dict(kind=w, big=q[0], small=q[1], long=float(q[2] or 1.3)))
            elif w == 'shot':
                text = r.partition('text=')[2]; q = r.partition('text=')[0].split(); k = dict(MOVES[q[2]], on='both', aim=1.05, roll='0', slow='', impact='auto', lens=42, shake=1, zoom='1', flash=0, fade=0, out=0, text=text, fixed=0, late=0, shift='') | {a: b for a, b in MOVES[q[2]].items()} | dict(x.split('=', 1) for x in q[3:])
                P['items'].append(dict(kind='shot', t=when(q[0]), long=float(q[1]), move=q[2], rep=rep, line=l, **{a: b for a, b in k.items()}))
            else: raise ValueError('nothing called ' + w)
        except Exception as e: sys.exit(f'line {n}: {l}\n  {e}')
    return P
def pace(s):
    """How the shot runs: (seconds to watch, seconds of the replay) at each bend."""
    cuts = sorted((float(q.split('@')[1].split('-')[0]), float(q.split('@')[1].split('-')[1]), float(q.split('@')[0])) for q in s['slow'].split(',') if q); out = [(0., 0.)]
    if s['slow'] and '@' not in s['slow']: return [(0., 0.), (s['long'] / float(s['slow']), s['long'])]
    def go(to, v): r, t = out[-1]; to > t + 1e-6 and out.append((r + (to - t) / v, to))
    for a, b, v in cuts: go(min(a, s['long']), 1); go(min(b, s['long']), v)
    go(s['long'], 1); return out
def watch(p, t):
    for (a, b), (c, d) in zip(p, p[1:]):
        if t <= d: return a + (c - a) * (t - b) / max(1e-6, d - b)
    return p[-1][0]
def told(p, r):
    for (a, b), (c, d) in zip(p, p[1:]):
        if r <= c: return b + (d - b) * (r - a) / max(1e-6, c - a)
    return p[-1][1]
def pair(s, T):
    """Who the shot's of: whoever's in a finisher then, else the two who fight most in it."""
    f = [(e, b) for t, k, e, b in T.events if k == 'finisher' and s['t'] * 1000 - 1500 < t < (s['t'] + s['long']) * 1000 and T.track[e] and T.track[b]]
    return f[-1] if f and T.me not in f[-1] else (T.me, next((e for e in T.heroes if e != T.me), T.me))
def camera(s, T):
    """The shot's camera, a key every tenth of a second or so, round whoever it's on."""
    you, them = pair(s, T); named = s['on'] not in ('you', 'them', 'both')
    if named: ids = [int(q) if q.isdigit() else T.called(q, s['t'] * 1000 + 50) for q in s['on'].split('+')]; you, them = ids[0], ids[-1]
    who = ids if named else {'you': [you], 'them': [them], 'both': [you, them]}[s['on']]
    p = pace(s); L = p[-1][0]; mid = (s['t'] + s['long'] / 2) * 1000; a, b = T.smooth(you, mid, 600), T.smooth(them, mid, 600); fx, fz = b[0] - a[0], b[2] - a[2]
    if math.hypot(fx, fz) < .3 or len(who) == 1 and named: x, y = T.smooth(who[0], mid - 700), T.smooth(who[0], mid + 700); fx, fz = y[0] - x[0], y[2] - x[2]
    base = math.atan2(fz, fx) + math.pi if s.get('from') is None else math.radians(float(s['from']) - 90); keys = []; n = max(3, int(L / .12))
    def spot(t): q = [T.smooth(e, t - float(s['late']) * 1000) for e in who]; g = span(s['shift'], min(1, max(0, (t / 1000 - s['t']) / s['long']))) if s['shift'] and len(q) == 2 else .5; return [q[0][i] * (1 - g) + q[1][i] * g for i in range(3)] if len(q) == 2 else [sum(v[i] for v in q) / len(q) for i in range(3)]
    last = None
    for i in range(n + 1):
        k = i / n; t = (s['t'] + told(p, k * L)) * 1000; c = spot(t); o = spot(mid) if float(s['fixed']) else c; w = base + math.radians(float(s['angle']) + float(s['turn']) * (k - .5)); far = span(s['far'], k)
        if s['move'] != 'top' and len(who) > 1: far += .35 * math.dist(T.at(you, t), T.at(them, t)) if math.dist(T.at(you, t), T.at(them, t)) < 8 else 2.8
        at = (o[0] + math.cos(w) * far, o[1] + 1.0 + span(s['high'], k), o[2] + math.sin(w) * far); dx, dy, dz = c[0] - at[0], c[1] + float(s['aim']) - at[1], c[2] - at[2]; at = (at[0], at[1] - 1.62, at[2]) # (the camera looks out of eyes that high)
        yaw = math.degrees(math.atan2(-dx, dz)); yaw = yaw if last is None else last + (yaw - last + 180) % 360 - 180; last = yaw
        keys.append((k * L, *at, yaw, -math.degrees(math.atan2(dy, math.hypot(dx, dz))), span(s['roll'], k)))
    return keys, p, L
def film(s, T, size, out):
    """Has the lab client film it (see replay.py); only if it isn't there already."""
    import lab, replay
    keys, p, L = camera(s, T); w, h, fps = size; lead = 700; P = lambda q: str(q.resolve()).replace('\\', '/')
    lines = [f'size {w} {h} {fps}'] + [f'time 0 {round(s["t"] * 1000) - lead}'] + [f'time {round(a * 1000) + lead} {round((s["t"] + b) * 1000)}' for a, b in p] + [f'cam {round(k[0] * 1000) + lead} ' + ' '.join(f'{v:.3f}' for v in k[1:]) for k in keys]
    lines[1:1] = [f'fov {s["lens"]}', 'smooth ' + ('X2' if w > 1000 else 'NONE')]; lines.insert(4 + len(p), f'cam 0 ' + ' '.join(f'{v:.3f}' for v in keys[0][1:])); mark = hashlib.md5(('\n'.join(lines) + s['rep']).encode()).hexdigest()[:12]; d = out / mark
    if not (d / 'done').exists():
        ready(s['rep']); d.mkdir(parents=True, exist_ok=True); [q.unlink() for q in d.rglob('*.png')]; f = d / 'shot.txt'; f.write_text('\n'.join([f'out {P(d)}/f'] + lines)); log = lab.LAB / 'LabA/client.log'; said = lambda: (lambda q: q.count('Filmed: ') + q.count("couldn't be filmed"))(log.read_text(errors='ignore'))
        n = said(); r = replay.order('shoot ' + P(f)); t = time.time()
        if r != 'done': sys.exit('it would not film: ' + r)
        while said() == n:
            if time.time() - t > 600: sys.exit('it never finished filming')
            time.sleep(.4)
        if not any(d.rglob('*.png')): sys.exit('nothing was filmed of: ' + s['line'] + '  (lens= wants a whole number; the lab log says why)')
        (d / 'done').write_text(r)
    pics = sorted(d.rglob('*.png'), key=lambda q: (len(q.stem), q.stem)); return pics[round(lead / 1000 * fps):], p, L
def ready(rep):
    import lab, replay
    now = HERE / '.open'; r = replay.order('who', wait=3)
    want = os.environ.get('LAB_SHADERS', ''); log = pathlib.Path(HERE.parents[3] / 'kata-lab/LabA/client.log'); plain = bool(want) and (not log.exists() or want not in log.read_text('utf8', 'replace'))  # (a client left in from playing has no shaders on)
    if r[:1].isdigit() and not plain and now.exists() and now.read_text() == rep: return
    if plain or not r[:1].isdigit() and r != "no replay's open": subprocess.run(['bash', str(HERE.parent / 'watch.sh'), rep.replace('\\', '/')], env=dict(os.environ, SKIP='1', LAB_SHADERS=os.environ.get('LAB_SHADERS', '')))
    else:
        if r[:1].isdigit(): replay.order('close'); time.sleep(5)
        replay.order('open ' + rep.replace('\\', '/')); time.sleep(14); replay.order('speed 0')
    now.write_text(rep); time.sleep(2)
# ---- what's done to the pictures
def lines(w, h, seed, n=150):
    m = np.zeros((h, w), np.uint8); r = np.random.default_rng(seed); c = np.array([w / 2, h / 2])
    for a in r.uniform(0, 2 * math.pi, n):
        d = np.array([math.cos(a), math.sin(a)]); q = np.array([-d[1], d[0]]); i = r.uniform(.3, .5) * w; b = r.uniform(.002, .011) * w; cv2.fillConvexPoly(m, np.int32([c + d * i, c + d * w + q * b, c + d * w - q * b]), 255, cv2.LINE_AA)
    return m
def impact(a, k, seed):
    """The world inside out for a frame or three: first black on white, then the other way, with a colour in it."""
    g = cv2.GaussianBlur(cv2.cvtColor(a, cv2.COLOR_BGR2GRAY), (0, 0), max(1, a.shape[1] / 900)); lo, hi = np.percentile(g, (40, 78)); m = lines(a.shape[1], a.shape[0], seed)[..., None] / 255.
    dark, mid, light = ((12, 6, 8), (40, 20, 215), (250, 250, 250)) if k == 1 else ((250, 250, 250), (250, 250, 250), (10, 6, 8)) if k == 0 else ((30, 8, 12), (255, 205, 120), (255, 250, 245))
    o = np.where((g < lo)[..., None], dark, np.where((g < hi)[..., None], mid, light)).astype(float); return (o * (1 - m) + np.array(dark if k != 0 else (10, 6, 8), float) * m).astype(np.uint8)
CURVE = np.clip((np.arange(256) / 255 - .5) * 1.12 + .5, 0, 1); CURVE = np.round(CURVE * 255).astype(np.uint8)
def grade(a):
    """A bit more contrast and colour, cool shadows, warm lights (one table and one matrix: it's done to every frame)."""
    m = np.full((3, 3), -.04) + np.eye(3) * 1.12; m[0] -= .006; m[2] += .006; return cv2.transform(cv2.LUT(a, CURVE), np.hstack([m, [[4.6], [0], [0]]]))
def move(a, z, dx, dy, r=0):
    h, w = a.shape[:2]; return a if z == 1 and not dx and not dy and not r else cv2.warpAffine(a, cv2.getRotationMatrix2D((w / 2, h / 2), r, z) + np.float32([[0, 0, dx], [0, 0, dy]]), (w, h), flags=cv2.INTER_LINEAR, borderMode=cv2.BORDER_REFLECT)
def words(w, h, big, small, k, end=False):
    """Words slammed onto black: a red stroke behind them."""
    S = 2; im = Image.new('RGB', (w, h), (7, 6, 9)); d = ImageDraw.Draw(im); s = int(h * (.24 if end else .17)); f = ImageFont.truetype(FONT, s)
    while d.textlength(big, f) > w * .86: s = int(s * .93); f = ImageFont.truetype(FONT, s)
    tw = d.textlength(big, f); x, y = (w - tw) / 2, h * .5 - s * .66; e = min(1, k / .16); e = 1 - (1 - e) ** 3; b = s * .12
    d.polygon([(x - s * .5, y + s * .98), (x - s * .5 + (tw + s) * e, y + s * .55), (x - s * .5 + (tw + s) * e, y + s * .55 + b), (x - s * .5, y + s * .98 + b * 1.7)], fill=(196, 32, 40)); d.text((x, y), big, (246, 243, 238), f)
    if small and k > .25: g = ImageFont.truetype(SMALL, int(h * .034)); q = min(1, (k - .25) / .3); t = '  '.join(small.upper()); t = small.upper(); d.text(((w - d.textlength(t, g)) / 2, y + s * 1.42), t, tuple(int(150 * q + 7) for _ in range(3)), g)
    return cv2.cvtColor(np.array(im), cv2.COLOR_RGB2BGR)
def caption(a, text, k):
    h, w = a.shape[:2]; im = Image.fromarray(cv2.cvtColor(a, cv2.COLOR_BGR2RGB)); d = ImageDraw.Draw(im); f = ImageFont.truetype(FONT, int(h * .085)); q = 1 - (1 - min(1, k / .18)) ** 3; x, y = w * .06 - (1 - q) * w * .3, h * .76; d.text((x + h * .004, y + h * .004), text, (0, 0, 0), f); d.text((x, y), text, (246, 243, 238), f)
    return cv2.cvtColor(np.array(im), cv2.COLOR_RGB2BGR)
# ---- what's heard, if no music's given
def sound(marks, long, f, hits=1, under=None):
    R = 44100; o = np.zeros(int((long + 1.5) * R)); rng = np.random.default_rng(4)
    def put(t, s, v=1.): i = int(max(0, t) * R); s = s[:len(o) - i]; o[i:i + len(s)] += s * v
    def drum(lo=52, hi=150, d=.5): t = np.arange(int(d * 2.2 * R)) / R; return np.sin(2 * np.pi * (lo * t + (hi - lo) * .035 * (1 - np.exp(-t / .035)))) * np.exp(-t / d * 2.6) + rng.normal(0, .25, len(t)) * np.exp(-t / .012)
    def air(d, up): n = int(d * R); s = np.cumsum(rng.normal(0, 1, n)); s = s - np.convolve(s, np.ones(160) / 160, 'same'); t = np.linspace(0, 1, n); return s / np.abs(s).max() * (t ** 3 if up else np.sin(np.pi * t) ** 2)
    t = np.arange(len(o)) / R; music = under is None; o += music * .05 * (np.sin(2 * np.pi * 41 * t) + .6 * np.sin(2 * np.pi * 61.5 * t + np.sin(t * .7))) * np.minimum(1, t / 2) * np.clip((long - t) / .6, 0, 1); beat = 60 / 132; end = next((m for m, k in marks if k == 'end'), long)
    for i in range(int(end / beat * 2) if music else 0):
        at = i * beat / 2; v = {0: .55, 3: .3, 4: .42, 6: .3, 7: .24}.get(i % 8, 0) * min(1, .35 + at / max(1, end) * .9)
        if v and at < end - .5: put(at, drum(70 if i % 8 else 58, 190, .28), v)
    for m, k in marks:
        if k == 'cut': put(m - .16, air(.32, 0), .22)
        if k == 'hit': put(m, drum(60, 260, .22), .5)
        if k == 'impact': put(m, drum(34, 170, 1.1), 1.); put(m, air(.5, 1)[::-1], .4)
        if k in ('card', 'end'): put(m, drum(30, 120, 1.5 if k == 'card' else 2.4), 1.05); put(m - .8, air(.8, 1), .35)
    if not music: import beat as b; q = np.stack([o, o], 1)[:len(under)] * hits; b.save(f, np.tanh(under[:len(q)] + q) * .95); return
    o = np.tanh(o * 1.15) * .85; o[-int(.8 * R):] *= np.linspace(1, 0, int(.8 * R)); w = wave.open(str(f), 'wb'); w.setnchannels(1); w.setsampwidth(2); w.setframerate(R); w.writeframes((o * 32000).astype('<i2').tobytes()); w.close()
def make(f, draft=False):
    P = read(f); W, H, fps = P['size'] if not draft else ((640, 360, 20) if P['size'][0] > P['size'][1] else (360, 640, 20)); work = pathlib.Path(f).resolve().parent / (P['name'] + '_work'); work.mkdir(exist_ok=True); tapes = {}; raw = work / ('draft.avi' if draft else 'cut.avi'); marks = []; now = 0.; sheet = []; t0 = time.time(); pool = concurrent.futures.ThreadPoolExecutor(6)
    out = cv2.VideoWriter(str(raw), cv2.CAP_FFMPEG, cv2.VideoWriter_fourcc(*'MJPG'), fps, (W, H)); out.set(cv2.VIDEOWRITER_PROP_QUALITY, 97); bar = int(H * P['bars'])
    tapeof = lambda s: tapes.get(s['rep']) or tapes.setdefault(s['rep'], tape.Tape(s['rep'])); shots = [s for s in P['items'] if s['kind'] == 'shot']
    for rep in sorted({s['rep'] for s in shots}, key=lambda q: not ((HERE / '.open').exists() and (HERE / '.open').read_text() == q)): # (all that's to be filmed of a replay at one opening of it)
        for s in shots:
            if s['rep'] == rep: s['got'] = film(s, tapeof(s), (W, H, fps), work); print('filmed', s['line'][:80], flush=True)
    for n, s in enumerate(P['items'], 1):
        if s['kind'] != 'shot':
            marks.append((now, s['kind'])); N = round(s['long'] * fps)
            for i in range(N):
                k = i / fps; e = math.exp(-k * 14); a = words(W, H, s['big'], s['small'], k, s['kind'] == 'end'); a = move(a, 1 + .35 * e + k * .012, *(np.random.default_rng(i).uniform(-1, 1, 2) * W * .012 * e)); q = min(1, (N - i) / (fps * .7)) if s['kind'] == 'end' else 1; out.write((a * q).astype(np.uint8) if q < 1 else a)
            now += N / fps; continue
        T = tapeof(s); pics, p, L = s['got']; N = min(len(pics), round(L * fps)); marks.append((now, 'cut'))
        hits = [((t / 1000 - s['t']), a >> 8 & 1, a >> 9) for t, k, e, a in T.events if k == tape.HIT and s['t'] <= t / 1000 <= s['t'] + s['long'] and e in pair(s, T)]; big = [watch(p, t) for t, hv, tier in hits if hv] if s['impact'] == 'auto' else [watch(p, float(q)) for q in str(s['impact']).split(',') if float(q) > 0]
        small = [watch(p, t) for t, hv, tier in hits]; big = [b for i, b in enumerate(big) if not i or b - big[i - 1] > .35]; marks += [(now + b, 'impact') for b in big] + [(now + b, 'hit') for b in small if all(abs(b - g) > .05 for g in big)]; keep = []
        for i in range(N):
            r = i / fps; a = got[i % 24] if i % 24 else (got := list(pool.map(lambda q: cv2.imread(str(q)), pics[i:min(N, i + 24)])))[0]; a = a if a.shape[:2] == (H, W) else cv2.resize(a, (W, H)); a = grade(a); z = span(s['zoom'], i / max(1, N - 1)); dx = dy = 0.
            for b in small + big:
                if 0 <= r - b < .5: e = math.exp(-(r - b) * 13) * (1 if b in big else .4) * float(s['shake']); z += .055 * e; g = np.random.default_rng(i * 7 + n); dx += g.uniform(-1, 1) * W * .011 * e; dy += g.uniform(-1, 1) * W * .009 * e
            a = move(a, z, dx, dy)
            for b in big:
                k = int((r - b) * 24 + 1e-6)
                if 0 <= r - b and k < 3: a = impact(a, k, n * 10 + k)
            if float(s['flash']) and r < .22: a = cv2.addWeighted(a, r / .22, np.full_like(a, 255), 1 - r / .22, 0)
            if float(s['fade']): a = (a * min(1, r / float(s['fade']))).astype(np.uint8)
            if float(s['out']) and (N - i) / fps < float(s['out']): a = (a * ((N - i) / fps / float(s['out']))).astype(np.uint8)
            if s['text']: a = caption(a, s['text'], r)
            if bar: a[:bar] = 0; a[-bar:] = 0
            out.write(a); keep.append(cv2.resize(a, (384, 216), interpolation=cv2.INTER_AREA))
        now += N / fps; pick = [keep[round(j * (N - 1) / 5)] for j in range(6)] if N else []; row = np.hstack([cv2.resize(q, (384, 216)) for q in pick]); cv2.putText(row, f'{n}: {s["line"][:150]}', (6, 210), 0, .5, (255, 255, 255), 1, cv2.LINE_AA); sheet.append(row); print(f'{n}: {N / fps:.1f} s of it, {time.time() - t0:.0f} s so far', flush=True)
    out.release(); cv2.imwrite(str(work / 'sheet.jpg'), np.vstack(sheet), [cv2.IMWRITE_JPEG_QUALITY, 88]) if sheet else None; m = P['music']
    if m == 'none': m = ''
    elif not m:
        m = work / 'sound.wav'
        if P['beat']: import beat; q = dict(P['beat']); hits = q.pop('hits', .3); q['key'] = int(q.get('key', 0)); o = beat.song(now, **q); sound([k for k in marks if k[1] in ('hit', 'impact')], now, m, hits, o)
        else: sound(marks, now, m)
    to = pathlib.Path(f).resolve().parent / (P['name'] + ('_draft' if draft else '') + '.mp4'); r = subprocess.run(['powershell', '-NoProfile', '-ExecutionPolicy', 'Bypass', '-File', str(HERE / 'finish.ps1'), '-video', str(raw), '-out', str(to), '-music', str(pathlib.Path(m).resolve()) if m else '', '-w', str(W), '-h', str(H), '-fps', str(fps), '-mbit', '3' if draft else '22', '-from', str(P['at'])], capture_output=True, text=True)
    print(to, f'{now:.1f} s long, {to.stat().st_size / 1e6 if to.exists() else 0:.0f} MB, made in {time.time() - t0:.0f} s', r.stdout.strip(), r.stderr[:300]); raw.unlink(missing_ok=True)
if __name__ == '__main__':
    make(sys.argv[1], 'draft' in sys.argv)
