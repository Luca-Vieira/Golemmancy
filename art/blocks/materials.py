"""
Materiais próprios dos blocos (16x16), desenhados por código no espírito dos blocos do Minecraft:
tijolo, pedra lisa, pedregulho, tábuas, tora, cobre, ardósia, obsidiana, terracota...
Cada função devolve uma imagem nova; o ruído é fixo (mesmo resultado a cada execução).
"""
from blockkit import plate, rect, frame, hexc, hsh  # noqa: F401


def _mortar(img, color, rows=4, shift=4, period=8):
    for y in range(16):
        for x in range(16):
            if y % rows == rows - 1 or (x + (shift if (y // rows) % 2 else 0)) % period == period - 1:
                img.putpixel((x, y), hexc(color))
    return img


def _bevel(img, light, dark, rows=4, shift=4, period=8):
    """Luz no alto de cada tijolo e sombra embaixo (só onde não é argamassa)."""
    L, D = hexc(light), hexc(dark)
    for y in range(16):
        for x in range(16):
            if y % rows == rows - 1 or (x + (shift if (y // rows) % 2 else 0)) % period == period - 1:
                continue
            if y % rows == 0:
                img.putpixel((x, y), L)
            elif y % rows == rows - 2 and hsh(x, y) % 3 == 0:
                img.putpixel((x, y), D)
    return img


def bricks():
    return _bevel(_mortar(plate('#96503e', 8, 1), '#b5a698'), '#ad6450', '#7a3c2e')


def stone_bricks():
    return _bevel(_mortar(plate('#7d7d7d', 6, 2), '#5a5a5a', rows=8, shift=8, period=16), '#959595', '#666666', rows=8, shift=8, period=16)


def deepslate_bricks():
    return _bevel(_mortar(plate('#4a4a50', 5, 3), '#2c2c30'), '#5e5e66', '#3a3a3e')


def nether_bricks():
    return _bevel(_mortar(plate('#45221f', 5, 4), '#2a1312'), '#5a2e2a', '#341816')


def smooth_stone():
    img = plate('#9c9c9c', 4, 5)
    frame(img, '#b4b4b4', '#9c9c9c', '#727272')
    return img


def cobblestone():
    img = plate('#7a7a7a', 4, 6)
    for y in range(16):
        for x in range(16):
            v = hsh(x // 3 + (y // 3) * 7, y // 3, 9) % 4
            c = ('#8e8e8e', '#767676', '#646464', '#575757')[v]
            if (x % 3 == 0 and hsh(x, y // 3) % 2) or (y % 3 == 0 and hsh(x // 3, y) % 2):
                c = '#4a4a4a'
            img.putpixel((x, y), hexc(c))
    return img


def planks(base='#a2794a', line='#6e4f2c', light='#b88b58'):
    img = plate(base, 5, 7)
    for y in range(16):
        for x in range(16):
            if y % 4 == 3:
                img.putpixel((x, y), hexc(line))
            elif y % 4 == 0:
                img.putpixel((x, y), hexc(light))
            elif (x + (y // 4) * 5) % 16 == 0:
                img.putpixel((x, y), hexc(line))
    return img


def spruce_planks():
    return planks('#735535', '#4a341d', '#86643f')


def oak_log():
    img = plate('#6b5232', 5, 8)
    for y in range(16):
        for x in range(16):
            if x % 4 == 1 or (x % 4 == 3 and hsh(x, y) % 3 == 0):
                img.putpixel((x, y), hexc('#4f3b22'))
            elif x % 4 == 0 and hsh(x, y) % 4 == 0:
                img.putpixel((x, y), hexc('#83663f'))
    return img


def cut_copper():
    img = plate('#c46b47', 6, 9)
    for y in range(16):
        for x in range(16):
            if x % 8 == 7 or y % 8 == 7:
                img.putpixel((x, y), hexc('#8e4426'))
            elif x % 8 == 0 or y % 8 == 0:
                img.putpixel((x, y), hexc('#e69467'))
    return img


def copper():
    img = plate('#c86c47', 8, 10)
    frame(img, '#eb9a6c', '#c86c47', '#8e4426')
    return img


def polished_deepslate():
    img = plate('#47474c', 4, 11)
    frame(img, '#5c5c62', '#47474c', '#2e2e32')
    return img


def obsidian():
    img = plate('#1b1428', 5, 12)
    for y in range(16):
        for x in range(16):
            if hsh(x, y, 4) % 11 == 0:
                img.putpixel((x, y), hexc('#4a2f78'))
            elif hsh(x, y, 5) % 7 == 0:
                img.putpixel((x, y), hexc('#0e0a16'))
    return img


def terracotta():
    return plate('#985e43', 6, 13)


def prismarine():
    img = plate('#5aa898', 7, 14)
    _mortar(img, '#3f7d70', rows=8, shift=8, period=8)
    return img


# Caixa comum dos portos, upgrades e peças de rede (estilo A): ferro escuro com moldura de latão.
BRASS = ('#e9c46a', '#b8862f', '#6e4b1c')


def casing(seed=0):
    img = plate('#3d3935', 5, 20 + seed)
    frame(img, *BRASS)
    for x, y in ((2, 2), (12, 2), (2, 12), (12, 12)):
        img.putpixel((x, y), hexc('#f6dc8a'))
        img.putpixel((x + 1, y + 1), hexc('#6e4b1c'))
    return img


def brackets(img):
    """Cantoneiras de latão nos 4 cantos: marcam que o bloco é do mod, sem esconder o material."""
    L, M, D = (hexc(c) for c in BRASS)
    for cx, cy, sx, sy in ((0, 0, 1, 1), (15, 0, -1, 1), (0, 15, 1, -1), (15, 15, -1, -1)):
        for i in range(3):
            img.putpixel((cx + sx * i, cy), L if sy > 0 else D)
            img.putpixel((cx, cy + sy * i), L if sx > 0 else D)
        img.putpixel((cx + sx, cy + sy), hexc('#f6dc8a'))
    return img


MATERIALS = {
    'bricks': bricks, 'stone_bricks': stone_bricks, 'deepslate_bricks': deepslate_bricks,
    'nether_bricks': nether_bricks, 'smooth_stone': smooth_stone, 'cobblestone': cobblestone,
    'oak_planks': planks, 'spruce_planks': spruce_planks, 'oak_log': oak_log, 'cut_copper': cut_copper,
    'copper': copper, 'polished_deepslate': polished_deepslate, 'obsidian': obsidian,
    'terracotta': terracotta, 'prismarine': prismarine, 'casing': casing,
}
