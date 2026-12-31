"""
Ladrilhos 16x16 dos modelos montados (textures/block/structure/). Os materiais vêm de art/blocks/materials.py
(os mesmos dos controladores); aqui ficam os que só as estruturas usam: líquidos, vidro, poço, eixo, brasas.
"""
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, os.path.join(HERE, '..', 'blocks'))
import materials as M  # noqa: E402
from blockkit import plate, rect, frame, hexc, hsh  # noqa: E402
from structkit import ASSETS  # noqa: E402

OUT = os.path.join(ASSETS, 'textures', 'block', 'structure')


def liquid(base, light, dark, seed):
    img = plate(base, var=5, seed=seed)
    for y in range(16):
        for x in range(16):
            h = hsh(x // 2, y, seed) % 23
            if h == 0:
                img.putpixel((x, y), hexc(light))
            elif h == 1:
                img.putpixel((x, y), hexc(dark))
    for x in range(2, 7):
        img.putpixel((x, 3), hexc(light))
    for x in range(9, 13):
        img.putpixel((x, 10), hexc(light))
    return img


def glass():
    """Vidro com moldura e miolo vazado (o que está atrás aparece)."""
    from PIL import Image
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    frame(img, '#e8f4f6', '#b9d3d8', '#8fb0b8')
    for i in range(3, 7):
        img.putpixel((i, 9 - i), hexc('#f4fbfc'))
    img.putpixel((11, 4), hexc('#f4fbfc'))
    return img


def shaft():
    img = plate('#141210', var=3, seed=4)
    frame(img, '#2a2622', '#201d1a', '#0c0b0a')
    return img


def axle_port():
    """Porto de rotação sem engrenagem: chapa com cubo redondo e furo quadrado do eixo."""
    img = M.casing(seed=3)
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 5.2:
                img.putpixel((x, y), hexc('#d4a243' if d > 3.9 else '#8a6a3a'))
            if 4.2 < d < 5.2 and x + y < 15:
                img.putpixel((x, y), hexc('#f6dc8a'))
    rect(img, 6, 6, 9, 9, '#1c1917')
    return img


def embers():
    img = plate('#2a1810', var=4, seed=8)
    for y in range(16):
        for x in range(16):
            h = hsh(x, y, 8) % 11
            if h == 0:
                img.putpixel((x, y), hexc('#ff9a2a'))
            elif h == 1:
                img.putpixel((x, y), hexc('#c8461a'))
    return img


def log_top():
    img = plate('#b08850', var=4, seed=2)
    for y in range(16):
        for x in range(16):
            d = max(abs(x - 7.5), abs(y - 7.5))
            if d > 6.5:
                img.putpixel((x, y), hexc('#5e4528'))
            elif int(d) % 2 == 0:
                img.putpixel((x, y), hexc('#9a7444'))
    return img


def blade():
    """Lâmina de serrote (dentes só na borda de baixo)."""
    img = plate('#c9cdd2', var=4, seed=5)
    for x in range(16):
        img.putpixel((x, 0), hexc('#eef1f3'))
        for y in range(12, 16):
            if (x + (15 - y)) % 4 >= 2:
                img.putpixel((x, y), (0, 0, 0, 0))
    return img


def coil():
    img = plate('#c46f3e', var=5, seed=6)
    for y in range(16):
        if y % 4 == 3:
            for x in range(16):
                img.putpixel((x, y), hexc('#6e3a1c'))
        elif y % 4 == 0:
            for x in range(16):
                img.putpixel((x, y), hexc('#e89a62'))
    return img


def glow():
    img = plate('#7ff0ff', var=6, seed=9)
    frame(img, '#d8fbff', '#9ff4ff', '#4fc8dc')
    return img


TILES = {
    'water': lambda: liquid('#3a6fd8', '#7aa6f0', '#2a52a8', 1),
    'juice': lambda: liquid('#f08a2a', '#ffc070', '#c0601a', 2),
    'lava': lambda: liquid('#e0581a', '#ffd040', '#8a2a10', 3),
    'glass': glass, 'shaft': shaft, 'axle_port': axle_port, 'embers': embers, 'log_top': log_top,
    'blade': blade, 'coil': coil, 'glow': glow,
}


def main():
    os.makedirs(OUT, exist_ok=True)
    for name, fn in list(M.MATERIALS.items()) + list(TILES.items()):
        fn().save(os.path.join(OUT, name + '.png'))
    print(len(M.MATERIALS) + len(TILES), 'ladrilhos em', OUT)


if __name__ == '__main__':
    main()
