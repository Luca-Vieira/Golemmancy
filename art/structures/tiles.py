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


def barrel_side():
    img = plate('#8a6236', var=6, seed=11)
    for y in range(16):
        for x in range(16):
            if x % 4 == 3:
                img.putpixel((x, y), hexc('#5e4022'))
    for y in (2, 13):
        for x in range(16):
            img.putpixel((x, y), hexc('#4a4a50'))
            img.putpixel((x, y + 1), hexc('#2e2e32'))
    return img


def barrel_top():
    img = plate('#9a7040', var=5, seed=12)
    frame(img, '#6e6e76', '#4a4a50', '#2e2e32')
    rect(img, 5, 5, 10, 10, '#6a4a28')
    rect(img, 6, 6, 9, 9, '#3a2814')
    return img


def amethyst():
    img = plate('#8a5cc8', var=10, seed=13)
    for y in range(16):
        for x in range(16):
            h = hsh(x, y, 13) % 9
            if h == 0:
                img.putpixel((x, y), hexc('#d8b4ff'))
            elif h == 1:
                img.putpixel((x, y), hexc('#5a3490'))
    return img


def redstone():
    img = plate('#b0160e', var=10, seed=14)
    for y in range(16):
        for x in range(16):
            if hsh(x, y, 14) % 7 == 0:
                img.putpixel((x, y), hexc('#ff5a3a'))
    return img


def crafting():
    """Tampo da mesa de trabalho: tábua com a grade 3x3 marcada."""
    img = M.planks()
    for i in (1, 5, 10, 14):
        for j in range(1, 15):
            img.putpixel((i, j), hexc('#4a3218'))
            img.putpixel((j, i), hexc('#4a3218'))
    return img


def brain():
    img = plate('#e89aa8', var=6, seed=15)
    for y in range(16):
        for x in range(16):
            if (x + 2 * (y // 3)) % 6 == 0 or (y % 5 == 2 and x % 3 == 0):
                img.putpixel((x, y), hexc('#b8606e'))
            elif hsh(x, y, 15) % 11 == 0:
                img.putpixel((x, y), hexc('#ffd0d8'))
    return img


def iron_bars():
    from PIL import Image
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for x in (1, 5, 10, 14):
        for y in range(16):
            img.putpixel((x, y), hexc('#9a9aa2' if y % 5 else '#c8c8d0'))
            img.putpixel((x + 1, y), hexc('#5c5c64'))
    for y in (0, 15):
        for x in range(16):
            img.putpixel((x, y), hexc('#6e6e76'))
    return img


def wool():
    img = plate('#e8e8e4', var=5, seed=16)
    for y in range(16):
        for x in range(16):
            if (x * 3 + y * 5) % 7 == 0:
                img.putpixel((x, y), hexc('#cfcfca'))
    return img


def gold():
    img = plate('#f2c832', var=8, seed=17)
    frame(img, '#fff2a0', '#e8b820', '#a87810')
    return img


def portal():
    img = plate('#6a2ad0', var=14, seed=18)
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if int(d * 1.6 + (x - y) * 0.3) % 4 == 0:
                img.putpixel((x, y), hexc('#c890ff'))
    return img


def bubble():
    from PIL import Image
    img = Image.new('RGBA', (16, 16), (0, 0, 0, 0))
    for cx, cy, r in ((4, 4, 2), (11, 7, 3), (6, 12, 2)):
        for y in range(16):
            for x in range(16):
                d = ((x - cx) ** 2 + (y - cy) ** 2) ** 0.5
                if r - 0.8 < d <= r:
                    img.putpixel((x, y), hexc('#d8f4ff'))
    return img


def bookshelf():
    """Lombadas de livros coloridas entre duas prateleiras de madeira."""
    img = M.MATERIALS['oak_planks']()
    colors = ['#8a2f2a', '#2f5a8a', '#3f7a3a', '#8a6a2a', '#5a3a7a', '#a0502a', '#2a6a6a']
    for shelf_y in (1, 9):
        x = 1
        k = shelf_y
        while x < 15:
            w = 1 + (hsh(x, shelf_y, 5) % 2)
            c = colors[(x + k) % len(colors)]
            h = 6 - (hsh(x, shelf_y, 9) % 2)
            for dx in range(w):
                for dy in range(h):
                    if x + dx < 15:
                        img.putpixel((x + dx, shelf_y + 6 - h + dy), hexc(c if dy else '#e0c890'))
            x += w + (1 if hsh(x, k, 3) % 4 == 0 else 0)
    return img


def paper():
    """Página de livro: creme com linhas de escrita."""
    img = plate('#efe3c2', var=2, seed=11)
    for y in range(3, 15, 3):
        for x in range(2, 14):
            if hsh(x, y, 2) % 5:
                img.putpixel((x, y), hexc('#9a8a70'))
    return img


def book_cover():
    img = plate('#6a2a22', var=4, seed=13)
    frame(img, '#8a3a2e', '#6a2a22', '#3e1814')
    for x in range(5, 11):
        img.putpixel((x, 7), hexc('#d4a243'))
        img.putpixel((x, 8), hexc('#d4a243'))
    return img


TILES = {
    'bookshelf': bookshelf, 'paper': paper, 'book_cover': book_cover,
    'iron_bars': iron_bars, 'wool': wool, 'gold': gold, 'portal': portal, 'bubble': bubble,
    'barrel_side': barrel_side, 'barrel_top': barrel_top, 'amethyst': amethyst, 'redstone': redstone,
    'crafting': crafting, 'brain': brain,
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
