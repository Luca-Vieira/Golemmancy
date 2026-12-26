"""
Golem de palha (piloto da reforma visual) e as peças que ele usa no piloto.
Corpo: textura do fardo de feno do Minecraft (combina com pacotes de textura).
Detalhes (rosto, remendo, tufos, chave): pixel art próprio.
Medidas casam com StrawGolemRenderer.LAYOUT (quadril y5 x6, ombro y11 x4, pescoço y11).
Rodar: python art/models/straw_golem.py
"""
from modelkit import box, write

HAY = {'side': 'minecraft:block/hay_block_side', 'end': 'minecraft:block/hay_block_top',
       'details': 'golemmancy:block/golem/straw_details', 'key': 'golemmancy:block/golem/wind_key',
       'particle': 'minecraft:block/hay_block_side'}
S, E, D, K = '#side', '#end', '#details', '#key'
NOTE = 'Gerado por art/models/straw_golem.py; edite o script, não este arquivo.'

# ---- pernas: feixes de palha 2x5x2, amarrados no tornozelo (faixa do fardo na linha 11)
def leg(x0, name, us):
    return [box(name, (x0, 0, 7), (x0 + 2, 5, 9), {
        'north': (S, us[0], 7), 'south': (S, us[1], 7), 'east': (S, us[2], 7), 'west': (S, us[3], 7),
        'up': (E, 6, 6), 'down': (E, 3, 9)})]

write('entity/straw_golem/left_leg.json', HAY, leg(5, 'left_leg', (3, 9, 6, 12)), NOTE)
write('entity/straw_golem/right_leg.json', HAY, leg(9, 'right_leg', (11, 1, 4, 8)), NOTE)

# ---- tronco 6x6x4: a faixa do fardo cai na cintura; remendo no peito; chave de corda nas costas
body = [
    box('torso', (5, 5, 6), (11, 11, 10), {
        'north': (S, 5, 6), 'south': (S, 3, 6), 'east': (S, 10, 6), 'west': (S, 1, 6),
        'up': (E, 4, 3), 'down': (E, 6, 8)}),
    box('patch', (5, 5, 5.95), (11, 11, 6), {'north': (D, 8, 0)}),
    box('key_shaft', (7.5, 7.5, 10), (8.5, 8.5, 11.5), {'all': (K, 9, 2)}),
    box('key_bow', (4.5, 6.5, 11.5), (11.5, 9.5, 12), {
        'south': (K, 0, 0), 'north': (K, 0, 0, 'flip'),
        'up': (K, 8, 1), 'down': (K, 8, 6), 'east': (K, 8, 2), 'west': (K, 8, 2)}),
]
write('entity/straw_golem/body.json', HAY, body, NOTE)

# ---- braços: feixes 2x6x2 com a faixa no punho e uma franja de palha no lugar da mão
def arm(x0, name, us):
    return [
        box(name, (x0, 5, 7), (x0 + 2, 11, 9), {
            'north': (S, us[0], 6), 'south': (S, us[1], 6), 'east': (S, us[2], 6), 'west': (S, us[3], 6),
            'up': (E, 2, 2), 'down': (E, 10, 10)}),
        box(name + '_fringe', (x0, 3, 7), (x0 + 2, 5, 9), {
            'north': (D, 0, 8), 'south': (D, 2, 8), 'east': (D, 1, 8), 'west': (D, 0, 9)}),
    ]

write('entity/straw_golem/left_arm.json', HAY, arm(3, 'left_arm', (0, 5, 13, 7)), NOTE)
write('entity/straw_golem/right_arm.json', HAY, arm(11, 'right_arm', (14, 10, 3, 8)), NOTE)

# ---- cabeça 8x7x7 com rosto de botões e boca costurada
head = [
    box('head', (4, 0, 4.5), (12, 7, 11.5), {
        'north': (S, 4, 4), 'south': (S, 6, 4), 'east': (S, 0, 4), 'west': (S, 9, 4),
        'up': (E, 4, 4), 'down': (E, 8, 1)}),
    box('face', (4, 0, 4.45), (12, 7, 4.5), {'north': (D, 0, 0)}),
]
write('entity/straw_golem/head.json', HAY, head, NOTE)

# ================================================================ peças
# Chapéu de palha: fica 6 px acima da base da cabeça (regra do renderer); a aba corta o topo da cabeça.
H = '#hat'
hat = [
    box('brim', (2, 0.5, 2), (14, 1.5, 14), {'up': (H, 0, 0), 'down': (H, 0, 0), 'all': (H, 0, 12)}),
    box('crown', (4.5, 1.5, 4.5), (11.5, 4.5, 11.5), {'up': (H, 2, 2), 'all': (H, 0, 13)}),
]
write('entity/parts/straw_hat.json', {'hat': 'golemmancy:block/part/straw_hat',
                                      'particle': 'golemmancy:block/part/straw_hat'}, hat, NOTE)

# Cesto de vime: 8x4x5 entre as mãos.
B = '#basket'
basket = [
    box('floor', (4, 0, 5.5), (12, 1, 10.5), {'down': (B, 0, 0), 'up': (B, 3, 5), 'all': (B, 0, 14)}),
    box('front', (4, 1, 5.5), (12, 4, 6.5), {'north': (B, 0, 0), 'south': (B, 4, 4), 'up': (B, 0, 12), 'all': (B, 0, 0)}),
    box('back', (4, 1, 9.5), (12, 4, 10.5), {'south': (B, 2, 3), 'north': (B, 6, 6), 'up': (B, 0, 12), 'all': (B, 0, 0)}),
    box('left', (4, 1, 6.5), (5, 4, 9.5), {'west': (B, 5, 1), 'east': (B, 8, 7), 'up': (B, 1, 12), 'all': (B, 0, 0)}),
    box('right', (11, 1, 6.5), (12, 4, 9.5), {'east': (B, 9, 2), 'west': (B, 3, 8), 'up': (B, 1, 12), 'all': (B, 0, 0)}),
]
write('entity/parts/basket.json', {'basket': 'golemmancy:block/part/basket',
                                   'particle': 'golemmancy:block/part/basket'}, basket, NOTE)

# Plantador: uma enxadinha em cada mão (cabo, amarra e lâmina).
P = '#planter'
def hoe(x):
    return [
        box('handle', (x, 0, 7), (x + 1, 9, 8), {'all': (P, 0, 0), 'up': (P, 0, 0), 'down': (P, 1, 0)}),
        box('grip', (x - 0.5, 1, 6.5), (x + 1.5, 3, 8.5), {'all': (P, 8, 0)}),
        box('blade', (x - 0.25, 8, 3), (x + 1.25, 9, 7), {'all': (P, 4, 0), 'up': (P, 4, 0), 'down': (P, 5, 0)}),
    ]
write('entity/parts/planter.json', {'planter': 'golemmancy:block/part/planter',
                                    'particle': 'golemmancy:block/part/planter'}, hoe(3.5) + hoe(11.5), NOTE)
