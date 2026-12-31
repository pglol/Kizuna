"""Where somebody standing up can't get through: every place in town that's reached if you count in whole blocks, and not if you count heads (a step laid at a
doorway's own level puts a head into the lintel).  python snags.py [place ...]     (after town.py; it names the doors)"""
import sys, pickle, collections, pathlib
import kit, plan
from plan import Plan, load, STEP, kind
def standing():
    """The town as it stands in the game: town.map, laid. (block at each place; whose ground it is)"""
    import town
    T = town.Town(); own = {}
    for l in (kit.RES / 'city/town.map').read_text(encoding='utf8').split('\n'):
        a = l.split()
        if not a: continue
        if a[0] == 'clear':
            lo, hi = [int(v) for v in a[1:4]], [int(v) for v in a[4:7]]
            for x in range(lo[0], hi[0] + 1):
                for y in range(lo[1], hi[1] + 1):
                    for z in range(lo[2], hi[2] + 1): T.at.pop((x, y, z), None)
        if a[0] == 'place':
            p = load(a[1]); x0, z0, t, y0 = int(a[2]), int(a[3]), int(a[4]), int(a[5]) if len(a) > 5 else 0; T.add(p, x0, z0, t, None, y0)
            if not a[1].startswith('town_'):
                for x, _, z in p.at: u, v = town.turned(x, z, t); own[u + x0, v + z0] = a[1]
    return T.at, own
def heads(at):
    """can(a, b): a body 1.8 high fits all the way from one place to the next beside it."""
    P = Plan('_'); memo = {}
    def tall(c):
        b = at.get(c)
        if not b: return 0
        if b not in memo: P.at = {(0, 0, 0): b}; memo[b] = Plan.tall(P, (0, 0, 0))
        return memo[b]
    P.tall = tall; feet = lambda c: c[1] + tall(c)
    foot = lambda c: next((c[1] + e + (8 / 16 if at[c[0], c[1] + e, c[2]][2] == 'top' else 0) for e in (1, 2) if tall((c[0], c[1] + e, c[2])) > 0), 99) # the first thing overhead
    return P, tall, lambda a, b: max(feet(a), feet(b)) + 1.8 <= min(foot(a), foot(b)) + 1e-6
if __name__ == '__main__':
    at, own = standing(); P, tall, can = heads(at); P.at = at
    loose = P.reach((150, 1, -4)); P.fits = can; tight = P.reach((150, 1, -4)); print('to be got to', len(loose), 'standing up', len(tight))
    lost = loose - tight; by = collections.Counter(own.get((c[0], c[2]), 'town') for c in lost); print(dict(by.most_common()))
    for (x, y, z), (n, f, _) in sorted(at.items()):
        if kind(n) not in kit.MOVES: continue
        a, b = STEP[f] if f in STEP else (0, 1); c = (x, y, z)
        for s in (1, -1):
            o = next(((x + a * s, y + e, z + b * s) for e in (0, -1, 1) if tall((x + a * s, y + e, z + b * s)) < .6 and (tall((x + a * s, y + e, z + b * s)) > 0 or tall((x + a * s, y + e - 1, z + b * s)) > .5)), None)
            if o and not can(c, o): print('head', own.get((x, z)), n, c, 'from', o, at.get(o, ('',))[0], 'under', at.get((o[0], o[1] + 2, o[2]), ('',))[0], '| over the door', at.get((x, y + 2, z), ('',))[0])
