"""Measures the town as it's built: reads the world's own files, and says how much room there is, block by block.
python survey.py [world] [out.png]"""
import sys, zlib, gzip, struct, pathlib, numpy as np, cv2
MIN, P, R, LOT, G, N = -206, 100, 13, 87, 64, 413
WORLD = pathlib.Path(sys.argv[1]) if len(sys.argv) > 1 else pathlib.Path.home() / 'kata-lab/server/town/dimensions/kata_core/town'
Y0, YN = 60, 144

def nbt(b):
    i = 0
    def take(f):
        nonlocal i
        v = struct.unpack_from('>' + f, b, i)[0]; i += struct.calcsize(f); return v
    def text():
        nonlocal i
        n = take('H'); v = b[i:i + n].decode('utf-8', 'replace'); i += n; return v
    def val(t):
        nonlocal i
        if t in (1, 2, 3, 4, 5, 6): return take(' bhiqfd'[t])
        if t in (7, 11, 12):
            n = take('i'); w = {7: 1, 11: 4, 12: 8}[t]; v = np.frombuffer(b, {7: 'i1', 11: '>i4', 12: '>u8'}[t], n, i); i += n * w; return v
        if t == 8: return text()
        if t == 9:
            k, n = take('b'), take('i'); return [val(k) for _ in range(n)]
        d = {}
        while (k := take('b')): d[text()] if False else d.__setitem__(text(), val(k))
        return d
    i = 1; text(); return val(10)

# What you walk through, and what's a step up rather than a wall.
OPEN = ('air', 'sign', 'torch', 'flower', 'poppy', 'dandelion', 'tulip', 'short_grass', 'tall_grass', 'fern', 'petals', 'carpet', 'pressure_plate', 'ladder', 'chain', 'lantern', 'tripwire', 'rail', 'button', 'azure', 'daisy', 'allium', 'lilac', 'vine', 'light', 'water')
LOW = ('slab', 'trapdoor')
def kind(name):
    n = name.split(':')[1]
    if n in ('air', 'cave_air', 'void_air', 'light') or n.endswith(('_sign', '_torch', '_plate', '_button', 'carpet', '_tulip', 'grass', 'chain', 'lantern', 'ladder', 'petals', '_hook')) and n not in ('sea_lantern',) or n in ('poppy', 'dandelion', 'fern', 'rail', 'powered_rail', 'azure_bluet', 'oxeye_daisy', 'allium', 'lilac', 'vine', 'cornflower'): return 0
    if n == 'water': return 3
    if n.endswith('_slab'): return 2
    return 1

def load():
    vol = np.zeros((N, YN - Y0, N), np.uint8)
    for f in WORLD.glob('region/r.*.mca'):
        rx, rz = map(int, f.name.split('.')[1:3])
        if rx not in (-1, 0) or rz not in (-1, 0): continue
        raw = f.read_bytes()
        for k in range(1024):
            off = int.from_bytes(raw[k * 4:k * 4 + 3], 'big') * 4096
            if not off: continue
            cx, cz = rx * 32 + k % 32, rz * 32 + k // 32
            if cx * 16 + 15 < MIN or cx * 16 >= MIN + N or cz * 16 + 15 < MIN or cz * 16 >= MIN + N: continue
            n = int.from_bytes(raw[off:off + 4], 'big'); z = raw[off + 5:off + 4 + n]
            c = nbt(zlib.decompress(z) if raw[off + 4] == 2 else gzip.decompress(z) if raw[off + 4] == 1 else z)
            for s in c['sections']:
                y = s['Y'] * 16
                if y + 15 < Y0 or y >= YN or 'block_states' not in s: continue
                pal = np.array([kind(p['Name']) for p in s['block_states']['palette']], np.uint8)
                if 'data' in s['block_states']:
                    bits = max(4, int(np.ceil(np.log2(len(pal))))); per = 64 // bits; d = s['block_states']['data'].astype(np.uint64)
                    idx = np.stack([(d >> np.uint64(bits * j)) & np.uint64((1 << bits) - 1) for j in range(per)], 1).ravel()[:4096].astype(int)
                    a = pal[idx].reshape(16, 16, 16)
                else: a = np.full((16, 16, 16), pal[0], np.uint8)
                for x in range(16):
                    X = cx * 16 + x - MIN
                    if not 0 <= X < N: continue
                    z0, z1 = max(0, MIN - cz * 16), min(16, MIN + N - cz * 16); y0, y1 = max(0, Y0 - y), min(16, YN - y)
                    vol[X, y + y0 - Y0:y + y1 - Y0, cz * 16 + z0 - MIN:cz * 16 + z1 - MIN] = a[y0:y1, z0:z1, x]
    return vol

def rooms(free, least=2.5, most=6):
    """The biggest clear circles in a mask, biggest first, none over another: (radius, x, z)."""
    m = np.pad(free.astype(np.uint8), 1); d = cv2.distanceTransform(m, cv2.DIST_L2, 5)[1:-1, 1:-1].copy(); out = []
    while len(out) < most:
        k = np.unravel_index(d.argmax(), d.shape); r = float(d[k]) - 0.5
        if r < least: break
        out.append((round(r, 1), int(k[0]), int(k[1]))); xx, zz = np.ogrid[:d.shape[0], :d.shape[1]]; d[(xx - k[0]) ** 2 + (zz - k[1]) ** 2 < (r * 1.7) ** 2] = 0
    return out

NAMES = {(0, 0): 'Downtown', (1, 0): 'Old centre W', (2, 0): 'Old centre E', (3, 0): 'Ishikawa', (0, 1): 'Kaze', (1, 1): 'Academy', (2, 1): 'Sports field', (3, 1): 'Onoda', (0, 2): 'Tora', (1, 2): 'Budokan', (2, 2): 'Shops', (3, 2): 'Rail yard', (0, 3): 'Ishi', (1, 3): 'Kumo', (2, 3): 'Ryu', (3, 3): 'Hana'}
def leaps(v):
    """Every roof (30 blocks or more, level, nothing over it), and the easiest way off it to another: (gap, how much higher), what a runner can make."""
    roofs = []
    for y in range(G - Y0 + 4, YN - Y0 - 5):
        m = ((v[:, y - 1] == 1) | (v[:, y - 1] == 2)) & ~(v[:, y:y + 4] > 0).any(1) & ~(v[:, y + 4:] == 1).any(1)
        n, lab, st, _ = cv2.connectedComponentsWithStats(m.astype(np.uint8), connectivity=4)
        roofs += [(y + Y0, st[k, 4], lab, k, st[k]) for k in range(1, n) if st[k, 4] >= 30]
    out = []
    for i, (y, area, lab, k, b) in enumerate(roofs):
        x0, z0 = max(0, b[1] - 9), max(0, b[0] - 9); s = np.s_[x0:b[1] + b[3] + 9, z0:b[0] + b[2] + 9]
        d = cv2.distanceTransform((lab[s] != k).astype(np.uint8), cv2.DIST_L2, 5); ways = []
        for j, (y2, _, lab2, k2, _) in enumerate(roofs):
            if j == i or not -9 <= y2 - y <= 5: continue
            hit = lab2[s] == k2
            if hit.any(): ways.append((round(float(d[hit].min()) - 1, 1), y2 - y))
        ok = [w for w in ways if w[0] <= (5.5 if w[1] <= 1 else 4 if w[1] <= 4 else 0)]
        out.append((area, y, int(b[1] + b[3] // 2) + MIN, int(b[0] + b[2] // 2) + MIN, len(ok), sorted(ways)[:2]))
    return out

def main():
    v = load(); solid = (v == 1); g = G - Y0
    if not solid.any(): sys.exit('nothing read')
    def clear(y, h=4): return ~(v[:, y:y + h] > 0).any(1)          # room to stand, jump and be thrown
    floor = (v[:, g - 1] == 1) | (v[:, g - 1] == 2)
    street = clear(g) & floor
    # (a pavement's a half block up: it's walked over, not round)
    kerb = (v[:, g] == 2) & ~(v[:, g + 1:g + 4] > 0).any(1); ground = street | kerb
    top = np.where(v.any(1), YN - 1 - np.argmax((v > 0)[:, ::-1], 1), 0)
    img = np.zeros((N, N, 3), np.uint8); t = np.clip((top - 63) * 3, 0, 200); img[..., 0] = img[..., 1] = img[..., 2] = 40 + t.astype(np.uint8); img[ground] = (90, 150, 90)
    print('block           open ground   biggest clear circles, across (x, z)            roofs: biggest flat, across, at y')
    for iz in range(4):
        for ix in range(4):
            x0, z0 = R + ix * P, R + iz * P; s = np.s_[x0:x0 + LOT, z0:z0 + LOT]; a = ground[s]; rr = rooms(a)
            roof = []
            for y in range(g + 5, YN - Y0 - 5):
                m = ((v[x0:x0 + LOT, y - 1, z0:z0 + LOT] > 0) & ~(v[x0:x0 + LOT, y:YN - Y0, z0:z0 + LOT] > 0).any(1))
                if m.sum() > 40: roof += [(r, x + x0 + MIN, z + z0 + MIN, y + Y0) for r, x, z in rooms(m, 2.5, 3)]
            roof.sort(reverse=True)
            print(f'{NAMES[ix, iz]:14s} {a.mean() * 100:5.0f}%   ', '  '.join(f'{r * 2:.0f} ({x + x0 + MIN},{z + z0 + MIN})' for r, x, z in rr[:4]).ljust(62), '  '.join(f'{r * 2:.0f}@{y}' for r, _, _, y in roof[:5]), f'({len(roof)})')
            for r, x, z in rr[:4]: cv2.circle(img, (z + z0, x + x0), int(r), (60, 60, 255), 1)
    print('streets: clear width between what stands on them, every 5 blocks (least / usual)')
    for k in range(5):
        for ns in (True, False):
            w = []
            for a in range(4, N - 4, 5):
                if (a % P) < R: continue
                l = ground[k * P:k * P + R, a] if ns else ground[a, k * P:k * P + R]
                run = best = 0
                for q in l: run = run + 1 if q else 0; best = max(best, run)
                w.append((best, a + MIN))
            print(' ', 'x' if ns else 'z', k * P + MIN, 'least', min(w), 'usual', int(np.median([q[0] for q in w])))
    L = leaps(v); gaps = [w[0] for r in L for w in r[5][:1] if w[0] > 0.5]
    print(f'roofs: {len(L)}; with another in reach of a jump: {sum(r[4] > 0 for r in L)}; with two or more ways on: {sum(r[4] > 1 for r in L)}; usual gap {np.median(gaps):.1f}')
    print('  on their own:', '  '.join(f'({x},{z})@{y} {a} blocks' for a, y, x, z, n, w in sorted(L, reverse=True) if n == 0))
    img = img.transpose(1, 0, 2)
    out = sys.argv[2] if len(sys.argv) > 2 else str(pathlib.Path.home() / 'kata-lab/runs/survey.png'); cv2.imwrite(out, cv2.resize(img, None, fx=3, fy=3, interpolation=cv2.INTER_NEAREST)); np.save(out[:-4] + '.npy', v); print(out)
if __name__ == '__main__': main()
