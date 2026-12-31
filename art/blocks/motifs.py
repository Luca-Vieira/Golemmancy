"""
Símbolos das frentes dos blocos: cada um diz o que a máquina faz (boca de fornalha, janela com
líquido, mostrador, engrenagem...). Pintam por cima do material, dentro de uma placa de latão.
"""
import math
from blockkit import rect, paint, hexc

BR = {'a': '#f6dc8a', 'b': '#d4a243', 'c': '#8a5a22', 'h': '#1c1917', 'H': '#2e2a26'}


def panel(img, x0, y0, x1, y1, inner='#1c1917'):
    """Placa embutida com moldura de latão (luz em cima/esquerda)."""
    for x in range(x0, x1 + 1):
        img.putpixel((x, y0), hexc(BR['a']))
        img.putpixel((x, y1), hexc(BR['c']))
    for y in range(y0, y1 + 1):
        img.putpixel((x0, y), hexc(BR['a'] if y < y1 else BR['c']))
        img.putpixel((x1, y), hexc(BR['c'] if y > y0 else BR['b']))
    rect(img, x0 + 1, y0 + 1, x1 - 1, y1 - 1, inner)


def furnace(img, on=False):
    panel(img, 3, 5, 12, 13)
    rect(img, 4, 6, 11, 6, '#2e2a26')
    for x in (5, 7, 9):
        rect(img, x, 7, x, 12, '#3a3530')            # grade
    if on:
        for x in range(4, 12):
            img.putpixel((x, 12), hexc('#ffd25a' if x % 2 else '#ff8a2a'))
            img.putpixel((x, 11), hexc('#ff8a2a' if x % 2 else '#e0461e'))
            if x % 3 == 1:
                img.putpixel((x, 10), hexc('#ffb347'))
    else:
        for x in range(4, 12):
            img.putpixel((x, 12), hexc('#4a2a1a' if x % 2 else '#3a2014'))


def window(img, liquid, light=None, level=0.55, box=(4, 3, 11, 12), bubbles=None):
    x0, y0, x1, y1 = box
    panel(img, x0, y0, x1, y1, '#8fbfcc')
    top = y1 - 1 - int((y1 - y0 - 2) * level)
    rect(img, x0 + 1, top, x1 - 1, y1 - 1, liquid)
    rect(img, x0 + 1, top, x1 - 1, top, light or liquid)
    img.putpixel((x0 + 1, y0 + 1), hexc('#e6fbff'))
    img.putpixel((x0 + 2, y0 + 1), hexc('#e6fbff'))
    img.putpixel((x0 + 1, y0 + 2), hexc('#e6fbff'))
    for x, y, c in bubbles or []:
        img.putpixel((x, y), hexc(c))


def gauge(img, needle='#d4473a', cx=7.5, cy=7.5, r=4.6):
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r - 1.2:
                img.putpixel((x, y), hexc('#efe6cf'))
            elif d <= r:
                img.putpixel((x, y), hexc(BR['a'] if (x - cx) + (y - cy) < 0 else BR['c']))
    for i in range(1, 4):
        img.putpixel((int(cx) + i, int(cy) - i), hexc(needle))
    img.putpixel((int(cx), int(cy)), hexc('#2a2420'))
    for x, y in ((int(cx) - 3, int(cy)), (int(cx), int(cy) - 3), (int(cx) + 3, int(cy))):
        img.putpixel((x, y), hexc('#6a5a48'))


def gear(img, cx=7.5, cy=7.5, r=5.0, glow=False, colors=('#f6dc8a', '#d4a243', '#8a5a22')):
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            d = math.hypot(dx, dy)
            ang = math.atan2(dy, dx)
            tooth = math.cos(ang * 8) > 0.35
            if d <= 1.4:
                img.putpixel((x, y), hexc('#ffb347' if glow else '#2a2420'))
            elif d <= r - 1.6 or (d <= r and tooth):
                img.putpixel((x, y), hexc(colors[0] if dx + dy < -1 else (colors[2] if dx + dy > 2 else colors[1])))


def drill(img, tip):
    paint(img, 4, 2, [
        '...bb...',
        '..bccb..',
        '..bhhb..',
        '.bbbbbb.',
        '..1112..',
        '..1122..',
        '...12...',
        '...12...',
        '...22...',
        '....2...',
    ], dict(BR, **{'1': tip[0], '2': tip[1]}))


def brain_jar(img):
    paint(img, 3, 2, [
        '..bbbbbb..',
        '..cccccc..',
        '.uu....uu.',
        '.u.pPpP.u.',
        '.uPpPpPpu.',
        '.upPppPPu.',
        '.uPpPpPpu.',
        '.u.PpPp.u.',
        '.uuuuuuuu.',
        'bbbbbbbbbb',
        'cccccccccc',
    ], dict(BR, u='#a9d6e0', p='#f4a5b5', P='#c9677f'))


def saw(img):
    gear(img, r=5.4, colors=('#f0f0f0', '#c9c9c9', '#8f8f8f'))
    img.putpixel((7, 7), hexc('#d4a243'))
    img.putpixel((8, 8), hexc('#8a5a22'))


def grid(img, lit=False):
    panel(img, 3, 3, 12, 12, '#6e4f2c')
    for i in (6, 9):
        rect(img, 4, i, 11, i, '#3a2814')
        rect(img, i, 4, i, 11, '#3a2814')
    if lit:
        for x, y in ((5, 5), (8, 8), (10, 10), (8, 5)):
            img.putpixel((x, y), hexc('#ffe08a'))


def anvil(img, sparks=False):
    paint(img, 2, 4, [
        '..IIIIIIIII.',
        '.IIiiiiiiiij',
        '...jiiiiij..',
        '....jiiij...',
        '.....iij....',
        '...IIiiiij..',
        '..Iiiiiiiij.',
    ], {'I': '#e0e0e0', 'i': '#a8a8a8', 'j': '#6a6a6a'})
    if sparks:
        for x, y in ((3, 2), (6, 1), (10, 2), (12, 3)):
            img.putpixel((x, y), hexc('#ffd25a'))


def book(img):
    paint(img, 3, 3, [
        '.RRRRRRRR.',
        '.RrrrrrrRn',
        '.RrbbbbrRn',
        '.RrbaabrRn',
        '.RrbbbbrRn',
        '.RrrrrrrRn',
        '.RrrrrrrRn',
        '.RRRRRRRRn',
        '..nnnnnnnn',
    ], dict(BR, R='#4a2016', r='#7a3a2a', n='#e8e0d0'))


def shelf(img):
    for y0 in (2, 9):
        rect(img, 2, y0, 13, y0 + 5, '#2e1f12')
        cols = ('#8f2a22', '#2f5f9a', '#3f8f2a', '#b8862f', '#6a3a8a', '#8f2a22')
        for i, x in enumerate(range(3, 13, 2)):
            rect(img, x, y0 + 1 + (i % 2), x, y0 + 5, cols[i % len(cols)])
        rect(img, 2, y0 + 6, 13, y0 + 6, '#b8862f')


def coil(img, n=1, on=False):
    spots = {1: [(7, 7)], 2: [(5, 7), (10, 7)], 4: [(5, 5), (10, 5), (5, 10), (10, 10)]}[n]
    size = 3 if n == 1 else (2 if n == 2 else 1)
    for cx, cy in spots:
        for dy in range(-size - 1, size + 2):
            c = '#f2a774' if dy % 2 == 0 else '#8e4426'
            rect(img, cx - size, cy + dy, cx + size, cy + dy, c)
        if on:
            img.putpixel((cx, cy), hexc('#fff27a'))
            img.putpixel((cx, cy - 1), hexc('#fff27a'))


def bolt(img, color='#fff27a', dark='#c9a21a'):
    paint(img, 5, 3, [
        '...yy.',
        '..yy..',
        '.yy...',
        'yyyyy.',
        '..yy..',
        '.yy...',
        '.y....',
    ], {'y': color})
    img.putpixel((9, 6), hexc(dark))


def portal(img, colors=('#c070ff', '#7a2fd0', '#3a0f6e')):
    panel(img, 3, 2, 12, 13, colors[2])
    for y in range(3, 13):
        for x in range(4, 12):
            v = (x * 3 + y * 5 + (x * y) % 7) % 9
            if v < 2:
                img.putpixel((x, y), hexc(colors[0]))
            elif v < 5:
                img.putpixel((x, y), hexc(colors[1]))


def cage(img):
    panel(img, 3, 3, 12, 12, '#141212')
    for x in (5, 7, 9, 11):
        rect(img, x, 4, x, 11, '#8f8f8f')
    rect(img, 4, 7, 11, 7, '#6a6a6a')
    img.putpixel((6, 9), hexc('#d4473a'))
    img.putpixel((8, 9), hexc('#d4473a'))


def crown(img):
    paint(img, 3, 4, [
        'a...a...a.',
        'aa.aaa.aa.',
        'abaabaabab',
        'abbbbbbbbc',
        'bbzbbbzbbc',
        'cccccccccc',
    ], dict(BR, z='#d4473a'))
    paint(img, 5, 11, ['rr..rr', 'rrrrrr', '.rrrr.', '..rr..'], {'r': '#d4473a'})


def ring_hatch(img, r=5.0, inner='#5a3a1e', mark=None):
    cx = cy = 7.5
    for y in range(16):
        for x in range(16):
            d = math.hypot(x - cx, y - cy)
            if d <= r - 1.4:
                img.putpixel((x, y), hexc(inner))
            elif d <= r:
                img.putpixel((x, y), hexc(BR['a'] if (x - cx) + (y - cy) < 0 else BR['c']))
    if mark:
        paint(img, 6, 6, ['.mm.', 'mmmm', '.mm.', '.mm.'], {'m': mark})


def balloon(img):
    paint(img, 4, 2, [
        '..wwww..',
        '.wwwwWw.',
        'wwwwwwWw',
        'wwwwwwWw',
        '.bbbbbb.',
        '..w..w..',
        '..w..w..',
        '.kkkkkk.',
        '.kKkKkK.',
        '..KKKK..',
    ], dict(BR, w='#f2f2f2', W='#c8c8c8', k='#b07e48', K='#6e4f2c'))


def flame(img):
    paint(img, 5, 3, [
        '...y..',
        '..yy..',
        '..yoy.',
        '.yoooy',
        '.yoroy',
        'yorrro',
        'yorrro',
        '.orro.',
    ], {'y': '#ffd25a', 'o': '#ff8a2a', 'r': '#e0461e'})


def crank(img):
    gear(img, r=4.2)
    paint(img, 7, 2, ['bb', 'bc', '.c', '.c'], BR)
    paint(img, 9, 1, ['ww', 'wW'], {'w': '#b07e48', 'W': '#6e4f2c'})


def socket(img):
    panel(img, 4, 4, 11, 11, '#141212')
    rect(img, 6, 6, 9, 9, '#3a3530')
    for x, y in ((6, 6), (9, 6), (6, 9), (9, 9)):
        img.putpixel((x, y), hexc('#d4a243'))


def wool_knot(img, color='#f2f2f2', shade='#c8c8c8'):
    paint(img, 4, 4, [
        '..wwww..',
        '.wWwwWw.',
        'wwWwWwWw',
        'wWwwwWww',
        'wwWwWwWw',
        '.wwWwww.',
        '..wwww..',
    ], {'w': color, 'W': shade})


def arrow_up(img, color='#5ee6f2'):
    paint(img, 6, 4, ['.mm.', 'mmmm', '.mm.', '.mm.', '.mm.'], {'m': color})


# --- versões com placa escura atrás (lidas melhor sobre pedra e tábuas) ---
def on_panel(fn, box=(2, 2, 13, 13), inner='#1c1917'):
    def draw(img):
        panel(img, *box, inner)
        fn(img)
    return draw


def meter(img, level=3, bars=4, color=('#ff5a5a', '#a01818')):
    """Medidor de carga: barras que acendem de baixo para cima (estoques de energia)."""
    panel(img, 4, 2, 11, 13)
    h = 10 // bars
    for i in range(bars):
        y1 = 12 - i * h
        y0 = y1 - h + 2
        lit = i < level
        rect(img, 5, y0, 10, y1, color[0] if lit else '#3a3530')
        if lit:
            rect(img, 5, y0, 10, y0, '#ffb0a0')
            rect(img, 10, y0, 10, y1, color[1])


def dial(img, needle='#5ee6f2'):
    """Mostrador meia-lua com ponteiro (eletrificador)."""
    panel(img, 2, 3, 13, 12, '#efe6cf')
    import math as _m
    for a in range(0, 181, 30):
        x = 7.5 + 4.6 * _m.cos(_m.radians(180 - a))
        y = 10 - 4.6 * _m.sin(_m.radians(180 - a))
        img.putpixel((int(round(x)), int(round(y))), hexc('#6a5a48'))
    for i in range(0, 5):
        img.putpixel((7 + (i + 1) // 2, 10 - i), hexc(needle))
    rect(img, 7, 10, 8, 10, '#2a2420')
    rect(img, 3, 11, 12, 11, '#d4473a')


def drill_bit(img, tip):
    """Broca cônica com espiral, apontando para baixo (mineradoras)."""
    panel(img, 3, 1, 12, 14)
    paint(img, 4, 2, [
        '.bbbbbb.',
        '.cccccc.',
        '..1122..',
        '..1212..',
        '..2112..',
        '...12...',
        '...21...',
        '...12...',
        '....2...',
        '....2...',
        '........',
        '........',
    ], dict(BR, **{'1': tip[0], '2': tip[1]}))


def axle(img):
    """Cubo de eixo (sem engrenagem): anel de latão e furo quadrado do eixo."""
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if d < 5.2:
                img.putpixel((x, y), hexc('#d4a243' if d > 3.9 else '#8a6a3a'))
            if 4.2 < d < 5.2 and x + y < 15:
                img.putpixel((x, y), hexc('#f6dc8a'))
    for y in range(6, 10):
        for x in range(6, 10):
            img.putpixel((x, y), hexc('#1c1917'))


def wheel(img, glow=False):
    """Roda de correr (a do Gerador): aro de madeira, 4 raios e cubo de latão."""
    rim, rim_hi = ('#b88b58', '#e0b070') if not glow else ('#e0a040', '#ffd27a')
    for y in range(16):
        for x in range(16):
            d = ((x - 7.5) ** 2 + (y - 7.5) ** 2) ** 0.5
            if 4.6 < d < 6.6:
                img.putpixel((x, y), hexc(rim_hi if x + y < 14 else rim))
            elif d <= 4.6 and (abs(x - 7.5) < 1 or abs(y - 7.5) < 1):
                img.putpixel((x, y), hexc('#6e4f2c'))
    for y in range(6, 10):
        for x in range(6, 10):
            img.putpixel((x, y), hexc('#d4a243'))


def gear_window(img, phase=0.0):
    """
    Janela redonda da Caixa de Engrenagens: fundo escuro e uma engrenagem de latão com 6 dentes.
    {@code phase} (graus) gira a engrenagem; o desenho repete a cada 60 graus, então a animação usa
    8 quadros de 7,5 graus.
    """
    import math as _m
    cx = cy = 7.5
    inside = set()
    for y in range(16):
        for x in range(16):
            dx, dy = x - cx, y - cy
            d = _m.hypot(dx, dy)
            if d > 6.7:
                continue
            img.putpixel((x, y), hexc('#2b2724' if d > 6.0 else '#141210'))
            if d > 6.0:
                continue
            ang = (_m.degrees(_m.atan2(dy, dx)) - phase) % 60.0
            tooth = abs(ang - 30.0) > 16.0
            if d <= 3.5 or (d <= 5.4 and tooth):
                inside.add((x, y))
    for (x, y) in inside:
        edge = any((x + ox, y + oy) not in inside for ox, oy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
        dx, dy = x - cx, y - cy
        if _m.hypot(dx, dy) <= 1.2:
            color = '#5a3d1a'
        elif edge:
            color = '#f6dc8a' if dx + dy < 0 else '#8a5a22'
        else:
            color = '#d4a243'
        img.putpixel((x, y), hexc(color))
