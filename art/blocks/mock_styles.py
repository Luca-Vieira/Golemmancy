"""Amostra de dois estilos de bloco (A: caixa de máquina comum; B: material de cada máquina)."""
import math
from PIL import Image, ImageDraw
from blockkit import plate, rect, frame, rivets, paint, iso, hexc

BR = ('#e9c46a', '#b8862f', '#6e4b1c')


def casing(seed=0):
    img = plate('#3d3935', 5, seed)
    frame(img, *BR)
    rivets(img, [(2, 2), (12, 2), (2, 12), (12, 12)])
    return img


def casing_top():
    img = casing(3)
    for y in (5, 7, 9):
        rect(img, 4, y, 11, y, '#1c1917')
    return img


def furnace_mouth(img, x0=4, y0=6, x1=11, y1=13, frame_c=BR):
    rect(img, x0, y0, x1, y1, frame_c[1])
    rect(img, x0 + 1, y0 + 1, x1 - 1, y1 - 1, '#1a1210')
    for x in range(x0 + 1, x1):
        img.putpixel((x, y1 - 1), hexc('#ff8a2a' if x % 2 else '#ffd25a'))
        if x % 3 == 0:
            img.putpixel((x, y1 - 2), hexc('#ff8a2a'))


def window(img, liquid='#f2c94c', x0=4, y0=3, x1=11, y1=12, fc=BR):
    rect(img, x0, y0, x1, y1, fc[1])
    rect(img, x0 + 1, y0 + 1, x1 - 1, y1 - 1, '#7fb6c8')
    rect(img, x0 + 1, (y0 + y1) // 2, x1 - 1, y1 - 1, liquid)
    img.putpixel((x0 + 1, y0 + 1), hexc('#e6fbff'))
    img.putpixel((x0 + 2, y0 + 1), hexc('#e6fbff'))


def hatch(img, cx=7.5, cy=7.5, r=5.2, ring=BR, inner='#1c1917'):
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r - 1.4:
                img.putpixel((x, y), hexc(inner))
            elif d <= r:
                img.putpixel((x, y), hexc(ring[0] if (x - cx) + (y - cy) < 0 else ring[1]))
    paint(img, 6, 6, ['.aa.', 'aaaa', '.aa.', '.aa.'], {'a': '#5ee6f2'})


def coil(img, c=('#f2a774', '#cf6f43', '#8e4426')):
    for y in range(4, 12):
        rect(img, 5, y, 10, y, c[0] if y % 2 == 0 else c[2])
    paint(img, 6, 5, ['..y.', '.yy.', 'yyyy', '.yy.', '.y..'], {'y': '#fff27a'})


# ---------------- estilo A: caixa comum de ferro escuro e latão; a frente diz o que a máquina faz
A = {}
for name, fn in (('Grande Fornalha', furnace_mouth), ('Espremedor', window), ('Porto de Golem', hatch),
                 ('Estacao de Carga', coil)):
    f = casing(1)
    fn(f)
    A[name] = iso(casing_top(), f, casing(2))

# ---------------- estilo B: cada máquina no seu material (tijolo, cobre, madeira, pedra) com detalhes de latão
def bricks():
    img = plate('#8f4a3a', 6, 7)
    for y in range(16):
        for x in range(16):
            if y % 4 == 3 or (x + (4 if (y // 4) % 2 else 0)) % 8 == 7:
                img.putpixel((x, y), hexc('#b9a99a'))
    return img


def copper():
    img = plate('#c96d47', 7, 8)
    frame(img, '#f2a774', '#c96d47', '#8e4426')
    rect(img, 7, 1, 7, 14, '#a5553a')
    return img


def planks():
    img = plate('#a27a4a', 6, 9)
    for y in (3, 7, 11, 15):
        rect(img, 0, y, 15, y, '#6e4f2c')
    return img


def stone():
    img = plate('#8e8e8e', 6, 10)
    frame(img, '#b0b0b0', '#8e8e8e', '#5e5e5e')
    return img


B = {}
f = bricks(); furnace_mouth(f, frame_c=('#d0d0d0', '#8f8f8f', '#555555')); B['Grande Fornalha'] = iso(bricks(), f, bricks())
f = copper(); window(f); B['Espremedor'] = iso(copper(), f, copper())
f = planks(); hatch(f); B['Porto de Golem'] = iso(planks(), f, planks())
f = stone(); coil(f); B['Estacao de Carga'] = iso(stone(), f, stone())

cell = 230
out = Image.new('RGBA', (4 * cell + 120, 2 * cell + 30), (60, 60, 60, 255))
d = ImageDraw.Draw(out)
for r, (label, group) in enumerate((('A', A), ('B', B))):
    d.text((10, 30 + r * cell + 90), 'Estilo ' + label, fill=(255, 255, 255, 255))
    for i, (name, im) in enumerate(group.items()):
        out.alpha_composite(im, (110 + i * cell, 20 + r * cell))
        if r == 0:
            d.text((120 + i * cell, 4), name, fill=(255, 255, 255, 255))
out.save('../previews/blocks_styles.png')
print('ok')
