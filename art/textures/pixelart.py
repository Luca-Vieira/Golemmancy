"""
Ajuda para desenhar pixel art em texto: cada letra é uma cor da paleta e '.' é transparente.
Os scripts das texturas chamam paint() e save(); rodar de novo gera os mesmos PNGs.
"""
import os
from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
TEXTURES = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'golemmancy', 'textures')


def hexc(h):
    h = h.lstrip('#')
    return (int(h[0:2], 16), int(h[2:4], 16), int(h[4:6], 16), 255)


def canvas(w=16, h=16):
    return Image.new('RGBA', (w, h), (0, 0, 0, 0))


def paint(img, x0, y0, rows, palette):
    """Pinta um desenho em texto na posição (x0, y0). Espaços e '.' ficam como estão."""
    pal = {k: hexc(v) for k, v in palette.items()}
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch in '. ':
                continue
            img.putpixel((x0 + x, y0 + y), pal[ch])


def save(img, relpath):
    path = os.path.join(TEXTURES, relpath)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    print('gravado', relpath)
