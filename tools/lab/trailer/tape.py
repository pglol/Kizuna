"""What's on a replay: who's where, and every moment of a fight worth filming.
python tape.py <replay.mcpr>                      the best stretches of it, to pick shots from
python tape.py <replay.mcpr> 1500-1560            everything that happens between those seconds
python tape.py light <replay.mcpr> <new.mcpr> 12500   a copy at another time of day (trailer.py does this and the next by itself: time= and mend=1)
python tape.py mend <replay.mcpr> <new.mcpr>      an old recording (made before replays kept your own strikes) with them put back as near as can be told:
                                                  from what they landed on, how, and which side it came from. A copy: the old one's left alone."""
import collections, json, math, pathlib, random, struct, sys, zipfile, zlib
CORE = pathlib.Path(__file__).resolve().parents[3] / 'kata-core/src/main/resources/kata_core/styles'
PATHS = ['straight', 'hook', 'upper', 'overhand', 'palm', 'backfist', 'elbow', 'superman', 'front_kick', 'roundhouse', 'side_kick', 'back_kick', 'low_kick', 'knee', 'dropkick']
STRIKE, WINDUP, DOWN, HIT = 1, 5, 8, 11
KIND = {8: 'knockdown', 11: 'hit', 28: 'into a wall', 47: 'throw', 74: 'finisher lands', 75: 'clash', 83: 'swept', 19: 'air hit', 22: 'air combo'}
def vi(d, o):
    r = s = 0
    while 1:
        b = d[o]; o += 1; r |= (b & 127) << s; s += 7
        if not b & 128: return (r - (1 << 32) if r >> 31 else r), o
def uv(v):
    v &= 0xFFFFFFFF; o = b''
    while v > 127: o += bytes([v & 127 | 128]); v >>= 7
    return o + bytes([v])
def packets(f):
    f = zipfile.ZipFile(f).open('recording.tmcpr')
    while len(h := f.read(8)) == 8: t, n = struct.unpack('>ii', h); yield t, f.read(n)
class Tape:
    def __init__(s, f):
        s.track = collections.defaultdict(list); s.events = []; s.told = {}; play = 0; pos = {}; uid = {}; last = {}
        for t, d in packets(f):
            if not d: continue
            if d[0] == 0x2B and len(d) > 40 and not play: play = 1; mine = struct.unpack('>i', d[1:5])[0]
            if not play: continue
            if d[0] == 0x01: e, o = vi(d, 1); uid[d[o:o + 16]] = e; k, o = vi(d, o + 16); pos[e] = list(struct.unpack('>ddd', d[o:o + 24])); s.track[e].append((t, *pos[e]))
            elif d[0] == 0x70: e, o = vi(d, 1); pos[e] = list(struct.unpack('>ddd', d[o:o + 24])); s.track[e].append((t, *pos[e]))
            elif d[0] in (0x2E, 0x2F):
                e, o = vi(d, 1)
                if e in pos: v = struct.unpack('>hhh', d[o:o + 6]); pos[e] = [pos[e][i] + v[i] / 4096 for i in range(3)]; s.track[e].append((t, *pos[e]))
            elif b'stage.' in d[:40]:
                n = d[d.index(b'stage.') + 6:]; n = n[:next(i for i, c in enumerate(n + b'\0') if not chr(c).isalnum() and c != 95)].decode()
                if not any(k == 'scene' and e == n for _, k, e, _ in s.events): s.events.append((t, 'scene', n, 0))
            elif d[0] == 0x58: e, _ = vi(d, 1); s.told.setdefault(e, []).append(d)
            elif d[0] == 25:
                l = d[1]; c = d[2:2 + l].decode('latin1'); o = 2 + l
                if c == 'kata_core:fight_of': e, o = vi(d, o); k, o = vi(d, o); a, o = vi(d, o); s.events.append((t, k, e, a))
                elif c == 'kata_core:finish_of': e, o = vi(d, o); b, o = vi(d, o); s.events.append((t, 'finisher', e, b))
                elif c in ('kata_core:swing_of', 'kata_core:pummel_of', 'kata_core:rag_of'):
                    e, _ = vi(d, o)
                    if t - last.get((c, e), -9999) > 1500: s.events.append((t, {'s': 'swings', 'p': 'pummels', 'r': 'limp'}[c[10]], e, 0))
                    last[c, e] = t
        c = collections.Counter(e for _, k, e, _ in s.events if k in (STRIKE, WINDUP)); s.heroes = [e for e, _ in collections.Counter(e for _, k, e, _ in s.events if k in (HIT, 44)).most_common(2)]
        old = [e for e in s.heroes if not c[e]] # (whoever's recording: in an old one, they're hit and never seen to strike)
        z = zipfile.ZipFile(f); s.me = int(z.read('kata_me')) if 'kata_me' in z.namelist() else old[0] if old else s.heroes[0] if s.heroes else mine if s.track[mine] else -1; s.others = [e for e, n in c.most_common() if n > 20 and e != s.me]
    def called(s, name, t):
        """Whoever went by that name then."""
        best = None
        for e, ds in s.told.items():
            if s.track[e] and s.track[e][0][0] - 500 <= t <= s.track[e][-1][0] + 9000 and any(struct.pack('>H', len(name)) + name.encode() in d for d in ds): best = e
        if best is None: raise SystemExit(f'nobody called {name} at {t / 1000:.2f}')
        return best
    def at(s, e, t):
        import bisect
        p = s.track[e]; i = bisect.bisect_right(p, (t, 9e9))
        if not p: return None
        if i <= 0: return p[0][1:]
        if i >= len(p): return p[-1][1:]
        a, b = p[i - 1], p[i]; k = (t - a[0]) / max(1, b[0] - a[0]); k = 1 if b[0] - a[0] > 400 and k > .5 else 0 if b[0] - a[0] > 400 else k
        return tuple(a[j] + (b[j] - a[j]) * k for j in (1, 2, 3))
    def smooth(s, e, t, wide=260):
        w = [(math.exp(-(d / wide) ** 2 * 2), s.at(e, t + d)) for d in range(-wide, wide + 1, 40)]; n = sum(q for q, _ in w)
        return tuple(sum(q * p[j] for q, p in w) / n for j in range(3))
def moves():
    out = []
    for n in json.loads((CORE / 'index.json').read_text(encoding='utf8'))['styles']: out += [(n, m) for m in json.loads((CORE / (n + '.json')).read_text(encoding='utf8'))['moves']]
    return [q for q in out if not q[1].get('late')] + [('run', {'id': 'run_thrust', 'contact': .2}), ('run', {'id': 'run_haymaker', 'contact': .2})] + [q for q in out if q[1].get('late')] # (as they're numbered)
def light(src, dst, hour):
    """A copy of it at another time of day (0 sunrise, 6000 noon, 12500 sunset, 18000 midnight), held there."""
    out = bytearray()
    for t, d in packets(src):
        if d[:1] == b'\x64' and len(d) == 17: d = d[:9] + struct.pack('>q', -int(hour) or -1)
        out += struct.pack('>ii', t, len(d)) + d
    put(src, dst, out)
def put(src, dst, out, **more):
    with zipfile.ZipFile(src) as a, zipfile.ZipFile(dst, 'w', zipfile.ZIP_DEFLATED, compresslevel=1) as b:
        for n in a.namelist():
            if n not in more: b.writestr(n, bytes(out) if n == 'recording.tmcpr' else str(zlib.crc32(out)) if n.endswith('.crc32') else a.read(n))
        for n, v in more.items(): b.writestr(n, v)
def mend(src, dst):
    T = Tape(src); M = moves(); rnd = random.Random(1); new = []; free = 0; struck = {}
    style = collections.Counter(a for _, k, e, a in T.events if k == 44 and e == T.me).most_common(1)
    for t, k, e, a in T.events:
        if k == STRIKE and e != T.me: struck[e] = t
        if any(q == 'finisher' and 0 <= t - v < 2500 for v, q, _, _ in T.events if q == 'finisher') or k != HIT or e == T.me or not T.track[T.me]: continue
        if e not in T.others and any(t - v < 160 and math.dist(T.at(o, t), T.at(e, t)) < 4.5 for o, v in struck.items()): continue # (that was somebody else's)
        if math.dist(T.at(T.me, t), T.at(e, t)) > 4.6: continue
        path, heavy, right = PATHS[min(a >> 2 & 31, 14)], a >> 8 & 1, a >> 7 & 1
        can = [i for i, (s, m) in enumerate(M) if m['path'] == path and m.get('from') != 'air'] or [0]
        can = [i for i in can if (M[i][1]['kind'] == 'heavy') == bool(heavy)] or can; i = rnd.choice(can); begun = max(free, t - M[i][1]['contact'] * 1000)
        if begun > t - 30: continue
        new.append((int(begun), i | right << 8 | (90 if heavy else 0) << 9)); free = t + 20
    name = b'kata_core:fight_of'; new.sort(); out = bytearray(); i = 0
    def add(t, d): out.extend(struct.pack('>ii', t, len(d)) + d)
    for t, d in packets(src):
        while i < len(new) and new[i][0] <= t: add(new[i][0], b'\x19' + bytes([len(name)]) + name + uv(T.me) + uv(WINDUP) + uv(new[i][1])); i += 1
        add(t, d)
    put(src, dst, out, kata_me=str(T.me))
    print(len(new), 'strikes put back')
if __name__ == '__main__':
    if sys.argv[1] == 'light': light(*sys.argv[2:5]); sys.exit()
    if sys.argv[1] == 'mend': mend(*sys.argv[2:4]); sys.exit()
    T = Tape(sys.argv[1]); say = lambda e: 'you' if e == T.me else 'player ' + str(e) if e in T.others[:3] else 'npc ' + str(e)
    if len(sys.argv) > 2:
        a, b = map(float, sys.argv[2].split('-'))
        for t, k, e, x in T.events:
            if a * 1000 <= t <= b * 1000 and (k in KIND or isinstance(k, str)): print(f'{t / 1000:8.2f} {KIND.get(k, k):14} {say(e):14}', ' '.join('%.1f' % v for v in T.at(e, t) or ()), 'heavy' if k == HIT and x >> 8 & 1 else '')
    else:
        W = {8: 3, 11: 1, 28: 6, 74: 12, 75: 4, 83: 3, 22: 4, 'swings': 5, 'pummels': 4}; n = collections.Counter()
        for t, k, e, x in T.events: n[t // 5000] += W.get(k, 0) * (2 if k == HIT and x >> 8 & 1 else 1)
        for b, v in sorted(n.most_common(30)): print(f'{b * 5:5}-{b * 5 + 5} s  {"#" * min(60, v):60}', dict(collections.Counter(KIND.get(k, k) for t, k, e, x in T.events if t // 5000 == b and (k in KIND or isinstance(k, str)))))
