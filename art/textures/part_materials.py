"""
Biblioteca de materiais das peças (textures/block/part/mat/<nome>.png), pixel art 16x16 próprio.
Cada material tem 3-4 tons (luz de cima à esquerda) e um padrão pequeno que funciona recortado em
qualquer lugar (as faces das peças recortam pedaços 1:1). O padrão é desenhado por regra fixa,
sem sorteio: rodar de novo gera os mesmos PNGs.
Rodar: python art/textures/part_materials.py
"""
from pixelart import canvas, hexc, save


def tile(name, palette, pattern):
    """pattern(x, y) -> índice na paleta (ou None para transparente)."""
    img = canvas()
    pal = [hexc(c) for c in palette]
    for y in range(16):
        for x in range(16):
            i = pattern(x, y)
            if i is not None:
                img.putpixel((x, y), pal[i])
    save(img, 'block/part/mat/%s.png' % name)


def h(x, y, k=0):
    """Ruído fixo (hash) 0..15 para variar os padrões sem sortear."""
    return ((x * 73856093) ^ (y * 19349663) ^ (k * 83492791)) % 16


# Metais: risco escovado na horizontal, um brilho a cada tanto.
def brushed(x, y):
    v = h(x // 3, y, 1)
    if v < 2: return 1      # claro
    if v > 13: return 2     # escuro
    if (x + y * 5) % 11 == 0: return 3
    return 0


tile('iron', ['#c9c9c9', '#e6e6e6', '#a3a3a3', '#8a8a8a'], brushed)
tile('brass', ['#d4a243', '#f3d47e', '#a8772e', '#8a5e22'], brushed)
tile('copper', ['#d9804e', '#f2a578', '#a8552e', '#8a4424'], brushed)
tile('patina', ['#5fa88f', '#88cdb2', '#3f7a66', '#336352'], brushed)
tile('dark_iron', ['#5b5b62', '#74747c', '#45454b', '#38383d'], brushed)


# Pedras preciosas: facetas em diagonal.
def facets(x, y):
    d = (x + y) % 8
    if d == 0: return 1
    if (x - y) % 8 == 0: return 2
    if d in (4, 5) and h(x, y, 2) < 6: return 3
    return 0


tile('diamond', ['#64dbd8', '#c4fffa', '#2fa3a5', '#9cf0eb'], facets)
tile('emerald', ['#3fcf78', '#a6f5c2', '#1f8a4c', '#7be6a3'], facets)
tile('amethyst', ['#9f74dc', '#d8c0ff', '#6a44a6', '#bb98f0'], facets)
tile('ice', ['#9ccdfb', '#e2f4ff', '#6aa2df', '#c0e2ff'], facets)


# Redstone: pó granulado com pontos brilhantes.
def dust(x, y):
    v = h(x, y, 3)
    return 1 if v < 2 else 2 if v > 12 else 3 if v == 7 else 0


tile('redstone', ['#b3261c', '#ff5a48', '#7a140d', '#e2382a'], dust)
tile('fire', ['#f08a32', '#ffd77a', '#c4401c', '#ffb04a'], lambda x, y: 1 if h(x, y // 2, 4) < 4 else 2 if (y + h(x, 0, 4)) % 5 == 0 else 3 if h(x, y, 5) < 3 else 0)


# Madeiras: veio horizontal (tábua) ou vertical (cabo).
def grain(x, y):
    if y % 4 == 3: return 2                       # junta entre tábuas
    if h(x // 4, y, 6) < 3: return 1
    if h(x, y // 2, 7) == 0: return 3
    return 0


tile('wood', ['#b8875a', '#d6a979', '#8c6239', '#a1744a'], grain)
tile('dark_wood', ['#6b4a2e', '#89633f', '#4a3220', '#5c3f27'], grain)
tile('handle', ['#a37a4a', '#c0925c', '#7a5630', '#8d683c'], lambda x, y: 1 if x % 3 == 0 else 2 if (x % 3 == 2 and h(x, y // 3, 8) < 8) else 0)
tile('barrel', ['#9a6a3c', '#b8844f', '#6e4a28', '#4a4a4f'], lambda x, y: 3 if y in (3, 12) else (1 if x % 4 == 0 else 2 if x % 4 == 3 else 0))


# Pedras: salpicado.
def speckle(x, y):
    v = h(x, y, 9)
    return 1 if v < 3 else 2 if v > 12 else 0


tile('stone', ['#8b8b8b', '#a6a6a6', '#6c6c6c'], speckle)
tile('dark_stone', ['#4c4c54', '#62626b', '#36363c'], speckle)


# Tecidos: trama miúda.
def weave(x, y):
    return 1 if (x + y) % 2 == 0 and h(x // 2, y // 2, 10) < 8 else 2 if (x % 4 == 3 and y % 2 == 0) else 0


tile('cloth', ['#e9e4d9', '#f8f5ee', '#cfc7b8'], weave)
tile('red_cloth', ['#b83d2b', '#d65d42', '#86291c'], weave)
tile('blue_cloth', ['#3b5fb0', '#5d80d2', '#28427c'], weave)
tile('orange_cloth', ['#e0802c', '#f3a04e', '#a85a1a'], weave)
tile('leather', ['#8b5a34', '#a9744a', '#5f3a1e'], lambda x, y: 1 if h(x, y, 11) < 3 else 2 if h(x, y, 12) < 2 else 0)
tile('straw', ['#d9b456', '#f0d47e', '#b48a35'], lambda x, y: 1 if (x + 2 * y) % 4 == 0 else 2 if (x + 2 * y) % 4 == 2 and y % 2 else 0)

# Cores lisas com pouco relevo.
tile('ink', ['#1d1d24', '#30303a', '#121217'], speckle)
tile('cyan', ['#3fb5c6', '#6fd6e3', '#2a8290'], speckle)
tile('slime', ['#7ad04a', '#a6ea72', '#4f9a2a'], speckle)
tile('brain', ['#f2a3b4', '#ffc9d4', '#c9677f'], lambda x, y: 2 if (x + h(0, y // 2, 13)) % 5 == 0 else 1 if (x + y) % 6 == 0 else 0)

# Vidro: quase todo transparente, com reflexos em diagonal e alguns pontos de borda.
tile('glass', ['#e4f7ff', '#a9d8ea'], lambda x, y: 0 if (x - y) % 9 == 0 and (x + y) % 3 else 1 if (x - y) % 9 == 1 and (x + y) % 4 == 0 else None)
