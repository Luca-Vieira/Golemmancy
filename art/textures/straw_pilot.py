"""
Piloto da reforma visual: texturas do golem de palha, das peças dele e de 6 ícones.
O corpo do golem usa a textura do fardo de feno do Minecraft; aqui ficam só os detalhes.
Rodar: python art/textures/straw_pilot.py
"""
from pixelart import canvas, paint, save

# ---- paleta comum (luz vem de cima, à esquerda)
STRAW = {'L': '#f0d47e', 'M': '#d9b456', 'D': '#b48a35', 'X': '#8a6626', 'o': '#4f3812'}
TWINE = {'d': '#4e3019', 'e': '#7a5032'}
BRASS = {'a': '#f6dc8a', 'b': '#d4a243', 'c': '#96652a'}
CLOTH = {'f': '#9c3b2b', 'g': '#c25a3f', 'h': '#6f2519', 's': '#ead7a4'}

# =========================================================== golem: detalhes
img = canvas()
# rosto (frente da cabeça, 8x7): olhos de botão e boca costurada
paint(img, 0, 0, [
    '........',
    '........',
    '.ab..ab.',
    '.bc..bc.',
    '.e....e.',
    '..dede..',
    '........',
], {'a': '#6b5847', 'b': '#2e231b', 'c': '#1c1510', **TWINE})
# remendo no peito (frente do tronco, 8x7)
paint(img, 8, 0, [
    '........',
    '.sggs...',
    '.gfhg...',
    '.ghfg...',
    '.sggs...',
    '........',
    '........',
], CLOTH)
# franja de palha no lugar da mão (recortes 2x2 de um desenho 4x3)
paint(img, 0, 8, [
    'abab',
    'b.ab',
    'a.b.',
], {'a': '#e0bf55', 'b': '#b8922f'})
save(img, 'block/golem/straw_details.png')

# =========================================================== chave de corda (todos os golens)
img = canvas()
paint(img, 0, 0, [
    'aab.aab',
    'a.cba.c',
    'bcc.bcc',
], BRASS)
paint(img, 8, 0, ['abbbbbbb'] + ['bbbbbbbb'] * 6 + ['cccccccc'], BRASS)
save(img, 'block/golem/wind_key.png')

# =========================================================== chapéu de palha (peça)
img = canvas()
weave = ['LLMD', 'MDLL', 'LMDL', 'DLLM']
brim = []
for y in range(12):
    row = ''
    for x in range(12):
        edge = x in (0, 11) or y in (0, 11)
        c = weave[y % 4][x % 4]
        if edge:
            c = 'D' if c in 'LM' else 'X'
        row += c
    brim.append(row)
paint(img, 0, 0, brim, STRAW)
paint(img, 0, 12, ['DXDXDXDXDXDX'], STRAW)                    # beirada da aba
paint(img, 0, 13, ['LLMDLLM', 'gggffhh', 'ffhhhhh'], {**STRAW, **CLOTH})  # copa + fita
save(img, 'block/part/straw_hat.png')

# =========================================================== cesto (peça)
img = canvas()
W = {'1': '#e8c486', '2': '#b8834a', '3': '#93602f', '4': '#6a4220', '5': '#4a2c12'}
rows = []
for y in range(12):
    row = ''
    for x in range(16):
        if x % 3 == 2:
            row += '4' if y % 2 == 0 else '3'          # varetas
        else:
            row += '1' if (x // 3 + y) % 2 == 0 else '2'  # trançado por cima / por baixo
    rows.append(row)
paint(img, 0, 0, rows, W)
paint(img, 0, 12, ['3434343434343434', '4545454545454545'], W)   # borda
paint(img, 0, 14, ['3333333333333333', '4444444444444444'], W)   # fundo
save(img, 'block/part/basket.png')

# =========================================================== plantador (peça): cabo, lâmina e amarra
img = canvas()
paint(img, 0, 0, ['ab'] * 16, {'a': '#a37a4a', 'b': '#7a5630'})                       # cabo
paint(img, 4, 0, ['aaab', 'abbc', 'abbc', 'bccc'], {'a': '#f0f0f0', 'b': '#bdbdbd', 'c': '#808080'})  # lâmina
paint(img, 8, 0, ['ab', 'ba', 'ab', 'ba'], {'a': '#c9a55a', 'b': '#9d7c3a'})          # amarra
save(img, 'block/part/planter.png')

# =========================================================== ícones (16x16)
img = canvas()
paint(img, 0, 0, [
    '................',
    '................',
    '................',
    '................',
    '......oooo......',
    '.....oLLLMo.....',
    '....oLLLMMDo....',
    '....oLMLMDDo....',
    '....ogggfhho....',
    '..oooffffhhooo..',
    '.oLLLMLMMMMMDDo.',
    'oLLMMLMMDMMMMDDo',
    '.oDDMMDMMMDDDXo.',
    '..ooXDDDDDDDXoo.',
    '....oooooooo....',
    '................',
], {**STRAW, **CLOTH})
save(img, 'item/straw_hat.png')

img = canvas()
paint(img, 0, 0, [
    '................',
    '.....oooooo.....',
    '....o344443o....',
    '...o3o....o4o...',
    '...o3o....o4o...',
    '..oooooooooooo..',
    '.o112121212134o.',
    '.o334343434345o.',
    '..o1214121412o..',
    '..o2141214124o..',
    '..o1214121414o..',
    '...o14121414o...',
    '...o21412414o...',
    '....oooooooo....',
    '................',
    '................',
], {**W, 'o': '#3d2610'})
save(img, 'item/basket.png')

img = canvas()
paint(img, 0, 0, [
    '................',
    '.......ooooo....',
    '......oaaabbo...',
    '......obbbbcoo..',
    '.......ooocohho.',
    '..........ohWo..',
    '.........ohWo...',
    '........ohWo....',
    '.......oggo.....',
    '......oGgo......',
    '.....ohWo.......',
    '....ohWo........',
    '...ohWo.........',
    '..ohWo..........',
    '..oho...........',
    '...o............',
], {'a': '#f4f4f4', 'b': '#c4c4c4', 'c': '#858585',
    'h': '#b08654', 'W': '#7a5630', 'g': '#d8b465', 'G': '#9d7c3a', 'o': '#2f2415'})
save(img, 'item/planter.png')

img = canvas()
paint(img, 0, 0, [
    '..............oo',
    '.............oTo',
    '............oTto',
    '...........oaco.',
    '..........oaco..',
    '.........owWo...',
    '........owWo....',
    '.......owWo.....',
    '......owWo......',
    '.....owWo.......',
    '....oabo........',
    '...oHHo.........',
    '..oHhHo.........',
    '.oHhHo..........',
    '.oHHo...........',
    '..oo............',
], {'T': '#bdf3ff', 't': '#5ec8e6', **BRASS, 'w': '#8a5a34', 'W': '#5e3a1e',
    'H': '#3b2418', 'h': '#5a3826', 'o': '#1e130b'})
save(img, 'item/command_baton.png')

img = canvas()
paint(img, 0, 0, [
    '................',
    '.....oooooo.....',
    '....oaaabbco....',
    '....oooooooo....',
    '...oG......Go...',
    '...oGPPpPPpgo...',
    '...ogPpPPpPgo...',
    '...ogPPpPPpgo...',
    '...ogpPPpPPgo...',
    '...ogGpPPpGgo...',
    '...oggggggggo...',
    '..oaabbbbbbbco..',
    '..obbbbbbbccco..',
    '...oooooooooo...',
    '................',
    '................',
], {**BRASS, 'G': '#e8f6fb', 'g': '#a9cdd8', 'P': '#f4a5b5', 'p': '#c9677f', 'o': '#2a2018'})
save(img, 'item/simple_brain.png')

img = canvas()
paint(img, 0, 0, [
    '................',
    '......oooo......',
    '.....oLLMDo.....',
    '.....ofgfho.....',
    '..oooooooooooo..',
    '.oLLLMMMMMMMDDo.',
    '..ooohhhhHHooo..',
    '....ohbhhbHo....',
    '....ohhhhhHo....',
    '....ohdeedHo....',
    '..ooooooooooOo..',
    '.ohohhfghhHohHo.',
    '.ohohhghhhHohHo.',
    '.oaoerreerroaao.',
    '..o.ohHoohHo.o..',
    '....oooooooo....',
], {**STRAW, **CLOTH, **TWINE, 'h': '#e2c25e', 'H': '#b8962f', 'b': '#2e231b', 'a': '#e0bf55',
    'r': '#a5492c', 'O': '#4f3812'})
save(img, 'item/assembled_straw_golem.png')
