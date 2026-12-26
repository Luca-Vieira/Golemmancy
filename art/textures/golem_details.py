"""
Detalhes dos golems: folha comum (olhos, faixa dourada, corda) e uma folha por golem.
Os detalhes ficam por cima da textura do material, que muda com o bloco de origem,
então usam cores escuras/neutras que combinam com qualquer variante.
Rodar: python art/textures/golem_details.py
"""
from pixelart import canvas, paint, save

GOLD = {'a': '#f6dc8a', 'b': '#d4a243', 'c': '#96652a'}

# ---------------------------------------------------------------- comum
img = canvas()
paint(img, 0, 0, ['bb', 'bb'], {'b': '#2a2019'})                  # olho escuro (recorte 1x2)
paint(img, 2, 0, ['cc', 'CC'], {'c': '#c6f7ff', 'C': '#47bcd8'})   # olho ciano (máquinas)
paint(img, 0, 2, ['abbbabbbabbbabbb', 'cccccccccccccccc'], GOLD)    # faixa dourada (aro do balão)
paint(img, 0, 4, ['a', 'b', 'a', 'b'], {'a': '#9a7a4c', 'b': '#6e5432'})  # corda
save(img, 'block/golem/golem_details.png')

# ---------------------------------------------------------------- madeira
img = canvas()
paint(img, 0, 0, ['ab.a', '.bab', '..s.'], {'a': '#7ccf4a', 'b': '#4e9a2c', 's': '#6b4a26'})     # broto
paint(img, 0, 4, ['..ab', '.sb.', 's...', 's...'], {'a': '#7ccf4a', 'b': '#4e9a2c', 's': '#5a3d1e'})  # galhinho
paint(img, 8, 0, ['......', '..ab..', '.abba.', '.bccb.', '..bb..', '......'],
      {'a': '#6b4a26', 'b': '#3e2a14', 'c': '#22160a'})                                       # nó no peito
save(img, 'block/golem/wood_details.png')

# ---------------------------------------------------------------- argila: faixa entalhada
img = canvas()
paint(img, 0, 0, ['dddddddd', '........', 'd.d.d.d.'], {'d': '#3f2418'})
save(img, 'block/golem/clay_details.png')

# ---------------------------------------------------------------- cobre: mostrador e rebites
img = canvas()
paint(img, 0, 0, ['ab', 'bc'], {'a': '#ffd49a', 'b': '#f0953f', 'c': '#b85d22'})                 # bulbo
paint(img, 0, 4, [
    'r......r',
    '..abba..',
    '..bgnb..',
    '..bggb..',
    '..cbbc..',
    '........',
    'r......r',
], {'r': '#5c2e17', **GOLD, 'g': '#d8f3e8', 'n': '#2a2019'})
save(img, 'block/golem/copper_details.png')

# ---------------------------------------------------------------- pedra: musgo
img = canvas()
MOSS = {'a': '#6aa03a', 'b': '#4b7d2a'}
paint(img, 0, 0, ['ab..ba.bab', 'bab.abab.b', '.ab....ab.', '..........', 'b........a', 'ab......ba'], MOSS)  # topo do tronco
paint(img, 10, 0, ['abab.a', 'b.ab..', '..b..b', '.....a', 'a.....', 'b....a'], MOSS)                     # topo da cabeça
paint(img, 0, 6, ['abab.bab.a', 'b.a...a..b', '..b......a', '.........b'], MOSS)                         # musgo escorrendo
save(img, 'block/golem/stone_details.png')

# ---------------------------------------------------------------- ferro: crista e placas
img = canvas()
paint(img, 0, 0, ['abbbbb', 'bbcccc', 'bccccd', 'cccddd', 'ccdddd', 'cddddd'],
      {'a': '#f0f0f0', 'b': '#bdbdbd', 'c': '#939393', 'd': '#6b6b6b'})                     # crista
paint(img, 6, 0, [
    'r........r',
    '..........',
    '..........',
    '..........',
    'llllllllll',
    'r........r',
    '..........',
    '..........',
    '..........',
    '..........',
    'r........r',
], {'r': '#4f4f4f', 'l': '#7d7d7d'})                                                       # placas do peito
save(img, 'block/golem/iron_details.png')
