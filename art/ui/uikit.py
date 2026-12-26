"""
Kit de desenho das telas (pixel art 1:1 em pixels de GUI): fonte do Minecraft, painéis, slots,
barras e setas. Usado para as prévias de estilo e para gerar os sprites das telas.
"""
import os
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.abspath(os.path.join(HERE, '..', '..'))
VANILLA = os.environ.get('MC_VANILLA', 'C:/Users/lulut/AppData/Local/Temp/claude/s/746455874622/scratchpad/vanilla/assets/minecraft')
MOD_TEX = os.path.join(ROOT, 'src/main/resources/assets/golemmancy/textures')


def hexc(h, a=255):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), a)


def noise(x, y, k=0):
    return ((x * 73856093) ^ (y * 19349663) ^ (k * 83492791)) % 16


class Font:
    def __init__(self):
        im = Image.open(os.path.join(VANILLA, 'textures/font/ascii.png')).convert('RGBA')
        self.glyphs, self.widths = {}, {}
        for c in range(32, 127):
            gx, gy = (c % 16) * 8, (c // 16) * 8
            g = im.crop((gx, gy, gx + 8, gy + 8))
            w = 0
            for x in range(8):
                if any(g.getpixel((x, y))[3] > 0 for y in range(8)):
                    w = x + 1
            self.glyphs[chr(c)], self.widths[chr(c)] = g, (w + 1 if c != 32 else 4)

    def width(self, s):
        tr = str.maketrans('áéíóúãõçâê', 'aeiouaocae')
        return sum(self.widths.get(ch, 6) for ch in s.translate(tr))

    def draw(self, img, s, x, y, color, shadow=False):
        col = hexc(color) if isinstance(color, str) else color
        for pass_, (dx, dy, c) in enumerate([(1, 1, tuple(v // 4 for v in col[:3]) + (255,))] if shadow else []):
            self._draw(img, s, x + dx, y + dy, c)
        self._draw(img, s, x, y, col)

    def _draw(self, img, s, x, y, col):
        for ch in s:
            if ch in 'áéíóúãõçâê':
                # Acentos simples (a prévia só tem a fonte ASCII; no jogo a fonte é completa).
                base = {'á': 'a', 'é': 'e', 'í': 'i', 'ó': 'o', 'ú': 'u', 'ã': 'a', 'õ': 'o', 'ç': 'c', 'â': 'a', 'ê': 'e'}[ch]
                self._draw(img, base, x, y, col)
                if ch != 'ç':
                    img.putpixel((x + 2, y + 0), col); img.putpixel((x + 3, y - 1 if y > 0 else y), col)
                x += self.widths.get(base, 6)
                continue
            g = self.glyphs.get(ch)
            if g:
                for gy in range(8):
                    for gx in range(8):
                        if g.getpixel((gx, gy))[3] > 0 and 0 <= x + gx < img.width and 0 <= y + gy < img.height:
                            img.putpixel((x + gx, y + gy), col)
            x += self.widths.get(ch, 6)


FONT = None


def font():
    global FONT
    if FONT is None:
        FONT = Font()
    return FONT


def rect(img, x0, y0, x1, y1, c):
    c = hexc(c) if isinstance(c, str) else c
    for y in range(max(0, y0), min(img.height, y1)):
        for x in range(max(0, x0), min(img.width, x1)):
            img.putpixel((x, y), c)


def icon(img, path, x, y):
    for base in (MOD_TEX, os.path.join(VANILLA, 'textures')):
        p = os.path.join(base, path)
        if os.path.exists(p):
            ic = Image.open(p).convert('RGBA').crop((0, 0, 16, 16))
            img.alpha_composite(ic, (x, y))
            return


def count(img, n, x, y):
    s = str(n)
    font().draw(img, s, x + 17 - font().width(s), y + 9, '#ffffff', shadow=True)


def upscale(img, k=3):
    return img.resize((img.width * k, img.height * k), Image.NEAREST)
