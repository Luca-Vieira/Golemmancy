"""
Kit dos ícones de item (16x16): desenho em texto + contorno automático na cor do material.
Cada letra é uma cor (paleta PAL abaixo); '.' é vazio. O contorno é posto em volta de tudo,
escurecendo a cor vizinha, então o desenho deixa 1 pixel livre nas bordas.
"""
from pixelart import canvas, hexc, save

PAL = {
    # metais
    'I': '#f4f4f4', 'i': '#c9c9c9', 'j': '#8f8f8f',            # ferro
    'S': '#b0b0b0', 's': '#838383', 't': '#5e5e5e',            # pedra
    'D': '#c6fff6', 'd': '#4be3d3', 'e': '#1c9a90',            # diamante
    'a': '#f6dc8a', 'b': '#d4a243', 'c': '#96652a',            # latão
    'C': '#f2a774', 'k': '#cf6f43', 'K': '#8e4426',            # cobre
    'G': '#7fd3b0', 'g': '#3f9f80',                            # cobre oxidado
    # madeira, couro, tecido
    'w': '#b07e48', 'W': '#7a5230', 'x': '#4f331b',            # madeira
    'L': '#c48a52', 'l': '#8e5a30',                            # couro
    'r': '#d4473a', 'R': '#8f2a22',                            # vermelho
    'y': '#ffe08a', 'Y': '#ffb03a', 'o': '#e8641e',            # fogo / brilho
    'u': '#9fe9ff', 'U': '#3fb6e0',                            # vidro / água
    'p': '#d690ff', 'P': '#8a4ec2',                            # ametista
    'n': '#e8e0d0', 'N': '#b8ab95',                            # linha / pano claro
    'h': '#2a2420',                                            # ferro escuro
    'z': '#ff5a5a', 'Z': '#a01818',                            # redstone
    'v': '#86d84a', 'V': '#3f8f2a',                            # folha / esmeralda clara
}


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c[:3]) + (255,)


def icon(rows, name, outline=True, extra=None):
    assert len(rows) == 16, (name, len(rows))
    for r in rows:
        assert len(r) == 16, (name, r)
    pal = dict(PAL, **(extra or {}))
    img = canvas()
    filled = set()
    for y, row in enumerate(rows):
        for x, ch in enumerate(row):
            if ch == '.':
                continue
            img.putpixel((x, y), hexc(pal[ch]))
            filled.add((x, y))
    if outline:
        edge = []
        for x in range(16):
            for y in range(16):
                if (x, y) in filled:
                    continue
                near = [(x + dx, y + dy) for dx, dy in ((0, -1), (-1, 0), (1, 0), (0, 1))
                        if (x + dx, y + dy) in filled]
                if near:
                    # o vizinho mais escuro dá o tom do contorno
                    c = min((img.getpixel(n) for n in near), key=lambda p: sum(p[:3]))
                    edge.append(((x, y), c))
        for pos, c in edge:
            img.putpixel(pos, shade(c, 0.4))
    save(img, 'item/' + name + '.png')
