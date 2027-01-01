"""The lettering what's said is shown in (client/Letters.java): every letter and its soft shadow, drawn once at a good size, on one sheet.
python letters.py <font file> <picture to look at>     From Nunito (SIL Open Font License 1.1: see kata_letters_licence.txt), light and round,
its corners hardly squared at all, to be read without being looked at."""
import sys, pathlib
import numpy as np
from PIL import Image, ImageDraw, ImageFont, ImageFilter
EM, PAD, COLS, GRID = 64, 14, 16, 5
CHARS = ''.join(map(chr, range(33, 127))) + ''.join(map(chr, range(161, 256))) + '–—‘’“”…•āīūēōĀĪŪĒŌ'
RES = pathlib.Path(__file__).resolve().parents[2] / 'kata-mod/src/main/resources'
def glyph(font, ch, w, h, squared=.25):
    k = 4; big = ImageFont.truetype(font, EM * k); im = Image.new('L', (w * k, h * k)); ImageDraw.Draw(im).text((PAD * k, PAD * k), ch, 255, font=big)
    if squared:
        g = im.resize((round(w / GRID), round(h / GRID)), Image.BOX).resize(im.size, Image.NEAREST).filter(ImageFilter.GaussianBlur(GRID * k * .33))
        a = np.asarray(im.filter(ImageFilter.GaussianBlur(GRID * k * .2)), float) * (1 - squared) + np.asarray(g, float) * squared
        im = Image.fromarray((np.clip((a / 255 - .5) * 9 + .5, 0, 1) * 255).astype(np.uint8))
    return im.resize((w, h), Image.LANCZOS)
def shade(a):
    """Soft all round, and a little down and right."""
    def off(i, x, y): o = Image.new('L', i.size); o.paste(i, (x, y)); return np.asarray(o, float) / 255
    near = np.clip(off(a, 3, 4).copy(), 0, 1); near = np.asarray(Image.fromarray((near * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(1.6)), float) / 255
    wide = np.clip(np.asarray(Image.fromarray((off(a, 1, 2) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(4.5)), float) / 255 * 1.75, 0, 1)
    return Image.fromarray(((1 - (1 - near * .7) * (1 - wide * .5)) * 255).astype(np.uint8))
def sheet(font, squared=.25):
    f = ImageFont.truetype(font, EM); up, down = f.getmetrics(); h = up + down + PAD * 2; w = max(round(f.getlength(c)) for c in CHARS) + PAD * 2
    rows = -(-len(CHARS) // COLS); al = Image.new('L', (w * COLS, h * rows * 2)); out = [f'{EM} {PAD} {COLS} {w} {h} {up} {f.getlength(" "):.2f}']
    for i, c in enumerate(CHARS):
        g = glyph(font, c, w, h, squared); x, y = i % COLS * w, i // COLS * h; al.paste(g, (x, y)); al.paste(shade(g), (x, y + h * rows)); out.append(f'{ord(c)} {f.getlength(c):.2f}')
    return al, out
def words(al, out, text, size):
    EMs, P, C, w, h, up, sp = out[0].split(); w, h, C, P = int(w), int(h), int(C), int(P); k = size / EM; rows = al.height // 2; adv = {int(a): (i, float(b)) for i, (a, b) in enumerate(l.split() for l in out[1:])}
    W = int(sum(adv[ord(c)][1] if c != ' ' else float(sp) for c in text)) + 2 * P; lay = [Image.new('L', (W, h)) for _ in 'ab']
    for n in (0, 1):
        x = 0
        for c in text:
            if c == ' ': x += float(sp); continue
            i, a = adv[ord(c)]; g = al.crop((i % C * w, i // C * h + n * rows, i % C * w + w, i // C * h + h + n * rows)); z = np.asarray(lay[n], int).copy(); q = np.asarray(g, int); X = round(x); q = q[:, :min(w, W - X)]; z[:, X:X + q.shape[1]] = np.maximum(z[:, X:X + q.shape[1]], q); lay[n] = Image.fromarray(z.astype(np.uint8)); x += a
    return [l.resize((round(W * k), round(h * k)), Image.BILINEAR) for l in lay]
if __name__ == '__main__':
    font, pic = sys.argv[1:3]; im = Image.new('RGB', (1500, 560), '#8fa3a8'); ImageDraw.Draw(im).rectangle((750, 0, 1500, 560), '#e6e4dc')
    for i, s in enumerate((0, .25, .5)):
        al, out = sheet(font, s)
        for j, (t, z, col) in enumerate((('Takumi', 34, '#e8b765'), ('Aye! You think you can just walk past me?', 34, '#f0ead9'), ('Wait, what’s in that box 2 doors down?', 25, '#f0ead9'))):
            a, b = words(al, out, t, z)
            for X in (20, 770): im.paste('#0b0c0e', (X, 10 + i * 185 + j * 50), b); im.paste(col, (X, 10 + i * 185 + j * 50), a)
        if s == .25: keep = al, out
    im.save(pic); al, out = keep; rgba = Image.new('RGBA', al.size, (255, 255, 255, 0)); rgba.putalpha(al); d = RES / 'assets/kata/textures/gui'; d.mkdir(parents=True, exist_ok=True)
    rgba.save(d / 'letters.png', optimize=True); (d / 'letters.png.mcmeta').write_text('{"texture":{"blur":true,"clamp":true}}\n'); (RES / 'kata_letters.txt').write_text('\n'.join(out) + '\n'); print(al.size, (d / 'letters.png').stat().st_size)
