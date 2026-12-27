"""
Ícones dos golems montados (16x16), de frente, no estilo do ícone do golem de palha.
Cada golem é montado com retângulos (cabeça, tronco, braços, pernas) pintados com o material do
corpo, luz de cima à esquerda e contorno escuro; os detalhes (olhos, broto, grade da caldeira...)
vão por cima. Só dois olhos simples, sem boca (decisão do autor).
Rodar: python art/textures/icon_golems.py
"""
from pixelart import canvas, hexc, save


def h(x, y):
    """Ruído fixo por pixel (o mesmo a cada execução)."""
    return ((x * 73856093) ^ (y * 19349663) ^ 0x5bd1e995) & 0xFFFF


# Materiais: claro, médio, escuro e o desenho dos tons dentro de cada parte.
MAT = {
    'oak_log':    (('#8c6a3e', '#6b4f2c', '#4a341c'), lambda x, y: 0 if x % 3 == 0 else (2 if (x + h(x, 0) % 2) % 3 == 2 else 1)),
    'terracotta': (('#c27e63', '#a8664d', '#8a5139'), lambda x, y: 0 if h(x, y) % 7 == 0 else (2 if h(x, y) % 7 == 1 else 1)),
    'copper':     (('#e9936a', '#c96d47', '#a05034'), lambda x, y: 0 if h(x, y) % 5 == 0 else (2 if h(x, y) % 5 == 1 else 1)),
    'stone':      (('#a3a3a3', '#858585', '#6a6a6a'), lambda x, y: 0 if h(x, y) % 4 == 0 else (2 if h(x, y) % 4 == 1 else 1)),
    'iron':       (('#ededed', '#d4d4d4', '#b0b0b0'), lambda x, y: 0 if y % 4 == 0 else (2 if y % 4 == 3 else 1)),
    'wool':       (('#f6f6f6', '#e2e2e2', '#c6c6c6'), lambda x, y: 0 if (x + y) % 3 == 0 else (2 if h(x, y) % 6 == 0 else 1)),
    'wicker':     (('#c99a5b', '#9c7038', '#6e4b22'), lambda x, y: 0 if (x + y) % 2 == 0 else 2),
}


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


def golem(parts, mat_default):
    """parts: lista de (x0, y0, x1, y1[, material]) com x1/y1 inclusivos. Devolve (imagem, máscara).

    Partes com 3+ pixels de lado têm os cantos aparados (silhueta menos quadrada), um brilho no
    canto de cima à esquerda, para dar volume.
    """
    img = canvas()
    filled = set()
    for p in parts:
        x0, y0, x1, y1 = p[:4]
        tones, pattern = MAT[p[4] if len(p) > 4 else mat_default]
        pal = [hexc(t) for t in tones]
        big = x1 - x0 >= 2 and y1 - y0 >= 2
        corners = {(x0, y0), (x1, y0), (x0, y1), (x1, y1)} if big else set()
        for y in range(y0, y1 + 1):
            for x in range(x0, x1 + 1):
                if (x, y) in corners:
                    continue
                t = pattern(x, y)
                if x == x0 or y == y0:
                    t = max(0, t - 1)
                if x == x1 or y == y1:
                    t = min(2, t + 1)
                img.putpixel((x, y), pal[t])
                filled.add((x, y))
        if big:
            img.putpixel((x0 + 1, y0 + 1), shade(pal[0], 1.12))
    return img, filled


def outline(img, filled):
    """Contorno colorido: cada pixel do contorno é o vizinho pintado bem escurecido (fica no tom do material)."""
    edge = []
    for x in range(16):
        for y in range(16):
            if (x, y) in filled:
                continue
            near = [(x + dx, y + dy) for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1)) if (x + dx, y + dy) in filled]
            if near:
                edge.append(((x, y), img.getpixel(near[0])))
    for pos, c in edge:
        img.putpixel(pos, shade(c, 0.38))


def put(img, pixels, color):
    c = hexc(color)
    for x, y in pixels:
        img.putpixel((x, y), c)


def eyes(img, y, xs=(6, 9), color='#1a120a', tall=2):
    put(img, [(x, y + i) for x in xs for i in range(tall)], color)


# Entre as partes fica 1 pixel livre: o contorno passa por ali e separa braços, pernas e cabeça.

# ------------------------------------------------------------------ madeira: alta e fina, broto no topo
img, f = golem([(5, 2, 10, 6), (6, 8, 9, 11), (4, 8, 4, 11), (11, 8, 11, 11), (6, 13, 6, 15), (9, 13, 9, 15)], 'oak_log')
outline(img, f)
put(img, [(8, 0), (7, 1), (8, 1)], '#5fa83a')
put(img, [(9, 0), (9, 1)], '#3c7a22')
put(img, [(7, 10)], '#3a2814')                      # nó no peito
put(img, [(6, 4), (7, 4), (9, 4), (8, 4), (6, 5), (9, 5), (7, 5), (8, 5), (7, 3), (8, 3)], '#bd9760')   # rosto mais claro
eyes(img, 4, color='#140b04')
save(img, 'item/assembled_wood_golem.png')

# ------------------------------------------------------------------ argila: robusta, friso na cintura
img, f = golem([(5, 1, 10, 4), (4, 6, 11, 10), (1, 6, 2, 11), (13, 6, 14, 11), (4, 12, 6, 14), (9, 12, 11, 14)], 'terracotta')
outline(img, f)
put(img, [(x, 9) for x in range(5, 11) if x % 2 == 1], '#6e3f2c')
eyes(img, 2)
save(img, 'item/assembled_clay_golem.png')

# ------------------------------------------------------------------ cobre: pequeno, antena de bulbo e mostrador
img, f = golem([(4, 3, 11, 7), (5, 9, 10, 11), (2, 9, 3, 11), (12, 9, 13, 11), (5, 13, 6, 14), (9, 13, 10, 14)], 'copper')
outline(img, f)
put(img, [(7, 2), (8, 2)], '#7a4a2a')
put(img, [(7, 0), (8, 0), (7, 1), (8, 1)], '#ffb347')
put(img, [(7, 0)], '#ffe0a0')
put(img, [(7, 9), (8, 9), (7, 10), (8, 10)], '#d4a243')
put(img, [(7, 9)], '#f6dc8a')
put(img, [(8, 10)], '#5a3a1a')
eyes(img, 5, color='#5ee6f2', tall=1)
save(img, 'item/assembled_copper_golem.png')

# ------------------------------------------------------------------ pedra: larga e baixa, punhos grandes, musgo
img, f = golem([(5, 2, 10, 5), (4, 7, 11, 11), (1, 7, 2, 12), (13, 7, 14, 12), (4, 13, 6, 14), (9, 13, 11, 14)], 'stone')
outline(img, f)
put(img, [(1, 7), (2, 7), (13, 7), (14, 7), (4, 7), (5, 7), (11, 7), (5, 2), (6, 2), (10, 2)], '#6aa03a')
put(img, [(1, 8), (14, 8), (6, 7)], '#4b7d2a')
eyes(img, 3, tall=1)
save(img, 'item/assembled_stone_golem.png')

# ------------------------------------------------------------------ ferro: caldeira com fogo na grade e chaminés
img, f = golem([(6, 2, 9, 5), (4, 3, 4, 5), (11, 3, 11, 5), (4, 6, 11, 11), (1, 6, 2, 12), (13, 6, 14, 12),
                (4, 13, 6, 15), (9, 13, 11, 15)], 'iron')
put(img, [(4, y) for y in range(3, 6)] + [(11, y) for y in range(3, 6)], '#3c3c3c')
put(img, [(4, 3), (11, 3)], '#606060')
outline(img, f)
for x in range(6, 10):
    for y in range(7, 11):
        img.putpixel((x, y), hexc('#2a1a12'))
put(img, [(6, 9), (8, 9), (7, 10), (9, 10), (7, 8)], '#ff8a2a')
put(img, [(6, 10), (8, 10)], '#ffd25a')
put(img, [(6, 7), (7, 7), (8, 7), (9, 7)], '#6a6a6a')
eyes(img, 3, xs=(6, 9), color='#5ee6f2', tall=1)
save(img, 'item/assembled_iron_golem.png')

# ------------------------------------------------------------------ lã: balão com aro dourado e gôndola de vime
img, f = golem([(4, 1, 11, 8), (3, 2, 12, 7), (5, 0, 10, 0), (5, 12, 10, 14, 'wicker')], 'wool')
outline(img, f)
put(img, [(x, 8) for x in range(4, 12)], '#d4a243')
put(img, [(4, 8)], '#f6dc8a')
put(img, [(5, 9), (5, 10), (5, 11), (10, 9), (10, 10), (10, 11)], '#6e4b22')
eyes(img, 4, tall=1)
save(img, 'item/assembled_wool_golem.png')
