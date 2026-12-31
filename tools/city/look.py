"""The town as it stands, from anywhere in it:  python look.py OUT.png ex,ey,ez tx,ty,tz [fov] [reach]     (plan blocks; `python look.py lay` after town.py)"""
import sys, pickle, pathlib, tempfile
import snags
from plan import Plan, shot
KEEP = pathlib.Path(tempfile.gettempdir()) / 'kata_town_at.pickle'
if sys.argv[1] == 'lay': KEEP.write_bytes(pickle.dumps(snags.standing())); print('laid')
else: # (as many views as you like: OUT.png "eye to fov reach" "eye to fov reach" ... two to a row on the one picture)
    from PIL import Image
    at = pickle.loads(KEEP.read_bytes())[0]; views = sys.argv[2:] if ' ' in sys.argv[2] else [' '.join(sys.argv[2:])]; ims = []
    for k, v in enumerate(views):
        a = v.split(); e, t = (tuple(float(q) for q in w.split(',')) for w in a[:2]); fov = float(a[2]) if len(a) > 2 else 70; far = float(a[3]) if len(a) > 3 else 110
        d = [t[i] - e[i] for i in (0, 2)]; m = (d[0] ** 2 + d[1] ** 2) ** .5 or 1; p = Plan('_'); p.at = {c: b for c, b in at.items() if (c[0] - e[0]) ** 2 + (c[2] - e[2]) ** 2 < far * far and ((c[0] - e[0]) * d[0] + (c[2] - e[2]) * d[1]) / m > -4}
        o = f'{sys.argv[1][:-4]}_{k}.png'; shot(p, o, e, t, fov, (1100, 640)); ims.append(Image.open(o).convert('RGB').resize((880, 512)))
    im = Image.new('RGB', (1760, 512 * ((len(ims) + 1) // 2))); [im.paste(q, (880 * (i % 2), 512 * (i // 2))) for i, q in enumerate(ims)]; im.save(sys.argv[1])
