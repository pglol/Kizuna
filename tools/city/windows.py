"""Somebody's always left a window open:  python windows.py   (after the designs, before town.py)
Goes over every place as it's saved and leaves the odd window open, where there's a floor inside to come down on and the way in is clear; the same ones each
time. They're what you climb in at (client.Parkour.open). Up off the street they're one in three; on the ground floor, one in nine."""
import re, sys
import kit, plan
IN = dict(north=(0, 1), south=(0, -1), east=(-1, 0), west=(1, 0)) # (a window faces out; its room's the other way)
def crack(name):
    f = kit.RES / 'city' / (name + '.txt'); raw = f.read_text(encoding='utf8')
    if '_view' not in raw and '_open' not in raw: return 0
    names, runs = [q.split('\n') for q in raw.rstrip('\n').split('\n\n')]; at = {}
    for r in runs:
        y, z, x, n, i = map(int, r.split())
        for k in range(n): at[x + k, y, z] = re.sub(r'^(win_(?:chrome|dark|brown))_open', r'\1_view', names[i])
    P = plan.load(name); free = lambda c: c not in at or P.tall(c) == 0
    n = 0
    for (x, y, z), v in sorted(at.items()):
        m = re.fullmatch(r'win_(chrome|dark|brown)_view\[(\w+)\]', v)
        if not m or not at.get((x, y + 1, z), '').startswith(f'win_{m[1]}_view_up') or at.get((x, y + 2, z), '').startswith('win_'): continue
        dx, dz = IN[m[2]]; i, o = (x + dx, z + dz), (x - dx, z - dz)
        if (x, y - 1, z) not in at or not all(free((i[0], y + k, i[1])) for k in (0, 1)) or not all(free((o[0], y + k, o[1])) for k in (-1, 0, 1)): continue
        drop = next((d for d in (1, 2, 3) if not free((i[0], y - d, i[1]))), None) # (something to land on, and not a long way down)
        if drop is None or (x - abs(dz), y, z - abs(dx)) in at and '_open' in at[x - abs(dz), y, z - abs(dx)]: continue
        if kit.H(x, y, z, 83) > (1 / 3 if y > 4 else 1 / 9) and not (name == 'home_matsu' and y > 4 and (x, z) == (7, 0)): continue
        for k in (0, 1): at[x, y + k, z] = at[x, y + k, z].replace('_view', '_open')
        n += 1
    names, runs = [], []
    for (y, z, x), c in sorted(((y, z, x), c) for (x, y, z), c in at.items()):
        if c not in names: names.append(c)
        i = names.index(c)
        if runs and runs[-1][0] == y and runs[-1][1] == z and runs[-1][4] == i and runs[-1][2] + runs[-1][3] == x: runs[-1][3] += 1
        else: runs.append([y, z, x, 1, i])
    f.write_text('\n'.join(names) + '\n\n' + '\n'.join(' '.join(map(str, r)) for r in runs) + '\n', encoding='utf8', newline='\n'); return n
if __name__ == '__main__':
    got = {f.stem: crack(f.stem) for f in sorted((kit.RES / 'city').glob('*.txt')) if f.stem not in ('index', 'homes', 'town_ground', 'town_roofs')}; print('open:', sum(got.values()), {k: v for k, v in got.items() if v})
