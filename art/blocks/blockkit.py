"""
Kit das texturas de bloco (16x16): materiais com ruído fixo, molduras, rebites e uma prévia
isométrica (cubo com topo, frente e lado) para comparar sem abrir o jogo.
"""
import os
import sys
from PIL import Image

sys.path.insert(0, os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', 'textures'))
from pixelart import canvas, hexc, save  # noqa: E402


def hsh(x, y, s=0):
    return ((x * 73856093) ^ (y * 19349663) ^ (s * 83492791) ^ 0x5bd1e995) & 0xFFFF


def plate(base, var=6, seed=0, size=16):
    """Chapa lisa com ruído leve (cores próximas da base)."""
    b = hexc(base)
    img = canvas(size, size)
    for y in range(size):
        for x in range(size):
            n = (hsh(x, y, seed) % (2 * var + 1)) - var
            img.putpixel((x, y), tuple(max(0, min(255, c + n)) for c in b[:3]) + (255,))
    return img


def rect(img, x0, y0, x1, y1, color):
    c = hexc(color)
    for y in range(y0, y1 + 1):
        for x in range(x0, x1 + 1):
            img.putpixel((x, y), c)


def frame(img, light, mid, dark, x0=0, y0=0, x1=15, y1=15):
    """Moldura de 1 pixel com luz de cima à esquerda."""
    for x in range(x0, x1 + 1):
        img.putpixel((x, y0), hexc(light))
        img.putpixel((x, y1), hexc(dark))
    for y in range(y0, y1 + 1):
        img.putpixel((x0, y), hexc(light if y < y1 else dark))
        img.putpixel((x1, y), hexc(dark if y > y0 else mid))


def rivets(img, pts, color='#f6dc8a', shadow='#6e4b1c'):
    for x, y in pts:
        img.putpixel((x, y), hexc(color))
        if x + 1 < 16 and y + 1 < 16:
            img.putpixel((x + 1, y + 1), hexc(shadow))


def paint(img, x0, y0, rows, pal):
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch not in '. ':
                img.putpixel((x0 + x, y0 + y), hexc(pal[ch]))


def iso(top, front, side, scale=6):
    """Cubo isométrico: topo, frente (esquerda) e lado (direita), com o sombreamento do Minecraft."""
    s = 16 * scale
    W, H = 2 * s, 2 * s
    out = Image.new('RGBA', (W, H + 4), (0, 0, 0, 0))

    def face(img, shade):
        im = img.resize((s, s), Image.NEAREST).convert('RGBA')
        px = im.load()
        for y in range(s):
            for x in range(s):
                r, g, b, a = px[x, y]
                px[x, y] = (int(r * shade), int(g * shade), int(b * shade), a)
        return im

    # frente: cisalha para baixo à direita
    f = face(front, 0.8)
    fr = Image.new('RGBA', (s, s + s // 2), (0, 0, 0, 0))
    for x in range(s):
        col = f.crop((x, 0, x + 1, s))
        fr.paste(col, (x, x // 2))
    out.alpha_composite(fr, (0, s // 2))
    sd = face(side, 0.6)
    sr = Image.new('RGBA', (s, s + s // 2), (0, 0, 0, 0))
    for x in range(s):
        col = sd.crop((x, 0, x + 1, s))
        sr.paste(col, (x, s // 2 - x // 2))
    out.alpha_composite(sr, (s, s // 2))
    t = face(top, 1.0)
    tp = Image.new('RGBA', (2 * s, s), (0, 0, 0, 0))
    tpx = tp.load()
    tt = t.load()
    for v in range(s):
        for u in range(s):
            X = u + v
            Y = (v - u) // 2 + s // 2
            if 0 <= X < 2 * s and 0 <= Y < s:
                tpx[X, Y] = tt[u, s - 1 - v]
                if X + 1 < 2 * s:
                    tpx[X + 1, Y] = tt[u, s - 1 - v]
    out.alpha_composite(tp, (0, 0))
    return out
