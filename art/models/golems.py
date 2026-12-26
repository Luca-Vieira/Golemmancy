"""
Os 6 golems da segunda leva da reforma visual (madeira, argila, cobre, pedra, ferro e lã).

Regras (PROJETO §9.1): o corpo usa a textura do bloco do material (#side nas laterais, #end em cima e
embaixo); no jogo, o MaterialSkin troca essas texturas pelas do bloco de onde o golem nasceu.
Rosto: só dois olhos simples. Todos têm a chave de corda nas costas. UV sempre 1:1.
As medidas casam com o Layout de cada renderizador (comentado em cada golem).
Rodar: python art/models/golems.py
"""
from modelkit import box, cross, mirror_x, write

S, E, D, K = '#side', '#end', '#details', '#key'
NOTE = 'Gerado por art/models/golems.py; edite o script, não este arquivo.'
DETAILS = 'golemmancy:block/golem/golem_details'
KEY = 'golemmancy:block/golem/wind_key'


X = '#own'


def textures(side, end=None, own=None):
    t = {'side': side, 'end': end or side, 'details': DETAILS, 'key': KEY, 'particle': side}
    if own:
        t['own'] = 'golemmancy:block/golem/%s_details' % own
    return t


def overlay(name, f, t, face, u, v):
    """Plano de detalhe colado numa face (afastado 0,05 px para não piscar)."""
    f, t = list(f), list(t)
    axis = {'north': (2, -1), 'south': (2, 1), 'west': (0, -1), 'east': (0, 1), 'up': (1, 1), 'down': (1, -1)}[face]
    i, sign = axis
    if sign < 0:
        t[i] = f[i]; f[i] -= 0.05
    else:
        f[i] = t[i]; t[i] += 0.05
    return box(name, tuple(f), tuple(t), {face: (X, u, v)})


def mat(name, f, t, seed=0):
    """Cubo do material com recortes 1:1 espalhados pela textura (cada face num lugar diferente)."""
    def fit(size, k):
        room = int(16 - size)
        return 0 if room <= 0 else (seed * 5 + k * 3) % (room + 1)
    dx, dy, dz = t[0] - f[0], t[1] - f[1], t[2] - f[2]
    faces = {
        'north': (S, fit(dx, 0), fit(dy, 1)), 'south': (S, fit(dx, 2), fit(dy, 3)),
        'east': (S, fit(dz, 4), fit(dy, 5)), 'west': (S, fit(dz, 6), fit(dy, 7)),
        'up': (E, fit(dx, 8), fit(dz, 9)), 'down': (E, fit(dx, 10), fit(dz, 11)),
    }
    return box(name, f, t, faces)


def eyes(x_left, x_right, y, z, cyan=False):
    u = 2 if cyan else 0
    return [box('eye_l', (x_left, y, z - 0.05), (x_left + 1, y + 2, z), {'north': (D, u, 0)}),
            box('eye_r', (x_right, y, z - 0.05), (x_right + 1, y + 2, z), {'north': (D, u + 1 if cyan else u, 0)})]


def wind_key(y, z):
    """Chave de corda: haste saindo das costas (z) e a borboleta de duas voltas."""
    return [box('key_shaft', (7.5, y + 1, z), (8.5, y + 2, z + 1.5), {'all': (K, 9, 2)}),
            box('key_bow', (4.5, y, z + 1.5), (11.5, y + 3, z + 2), {
                'south': (K, 0, 0), 'north': (K, 0, 0, 'flip'),
                'up': (K, 8, 1), 'down': (K, 8, 6), 'east': (K, 8, 2), 'west': (K, 8, 2)})]


def humanoid(folder, tex, leg, torso, arm, head, extras_body=(), extras_head=(), extras_arm=(), cyan=False):
    """leg/arm: (x0, largura, altura, profundidade, y0); torso/head: ((de), (até)).
    As pernas e os braços da direita são espelhados (16 - x)."""
    lx, lw, lh, ld, ly = leg
    zc = 8 - ld / 2.0
    write('entity/%s/left_leg.json' % folder, tex, [mat('left_leg', (lx, ly, zc), (lx + lw, ly + lh, zc + ld), 1)], NOTE)
    write('entity/%s/right_leg.json' % folder, tex, [mat('right_leg', (16 - lx - lw, ly, zc), (16 - lx, ly + lh, zc + ld), 2)], NOTE)
    ax, aw, ah, ad, ay = arm
    za = 8 - ad / 2.0
    left = [mat('left_arm', (ax, ay, za), (ax + aw, ay + ah, za + ad), 3)] + list(extras_arm)
    write('entity/%s/left_arm.json' % folder, tex, left, NOTE)
    write('entity/%s/right_arm.json' % folder, tex, mirror_x(left), NOTE)
    tf, tt = torso
    key_y = tf[1] + (tt[1] - tf[1]) / 2.0 - 1.5
    write('entity/%s/body.json' % folder, tex, [mat('torso', tf, tt, 5)] + wind_key(key_y, tt[2]) + list(extras_body), NOTE)
    hf, ht = head
    write('entity/%s/head.json' % folder, tex, [mat('head', hf, ht, 6)]
          + eyes(hf[0] + 1 if ht[0] - hf[0] >= 8 else hf[0] + 1, ht[0] - 2, 2, hf[2], cyan) + list(extras_head), NOTE)


# ---- Madeira: alta e fina, broto no topo, galhinho na cabeça e nó no peito. Layout(10, 6, 20, 4, 20)
humanoid('wood_golem', textures('minecraft:block/oak_log', 'minecraft:block/oak_log_top', 'wood'),
         leg=(5, 2, 10, 2, 0), arm=(3, 2, 10, 2, 10),
         torso=((5, 10, 6), (11, 20, 10)), head=((5, 0, 5), (11, 6, 11)),
         extras_body=[overlay('knot', (5, 10, 6), (11, 16, 10), 'north', 8, 0)],
         extras_head=cross('sprout', (8, 8), 4, 6, 9, X, 0, 0)
                     + [box('twig', (10.9, 3, 6), (10.9, 7, 10), {'east': (X, 0, 4), 'west': (X, 0, 4, 'flip')})])

# ---- Argila (terracota): robusta, braços grossos, faixa entalhada no peito. Layout(7, 6, 16, 2.5, 16)
humanoid('clay_golem', textures('minecraft:block/terracotta', own='clay'),
         leg=(4.5, 3, 7, 3, 0), arm=(1, 3, 9, 3, 7),
         torso=((4, 7, 5.5), (12, 16, 10.5)), head=((5, 0, 5), (11, 6, 11)),
         extras_body=[overlay('band', (4, 7.5, 5.5), (12, 10.5, 10.5), 'north', 0, 0),
                      overlay('band_back', (4, 7.5, 5.5), (12, 10.5, 10.5), 'south', 0, 0)])

# ---- Cobre: pequeno robô com antena, mostrador e rebites no peito. Layout(6, 6, 13, 3, 13)
humanoid('copper_golem', textures('minecraft:block/copper_block', own='copper'),
         leg=(4.5, 3, 6, 3, 0), arm=(2, 2, 7, 2, 6),
         torso=((4, 6, 5.5), (12, 13, 10.5)), head=((4, 0, 5), (12, 6, 11)),
         extras_body=[overlay('gauge', (4, 6, 5.5), (12, 13, 10.5), 'north', 0, 4)],
         extras_head=[mat('antenna', (7.5, 6, 7.5), (8.5, 9, 8.5), 7),
                      box('bulb', (7, 9, 7), (9, 11, 9), {'all': (X, 0, 0)})], cyan=True)

# ---- Pedra: larga e baixa, punhos grandes, musgo. Layout(4, 5.5, 12, 1.5, 11)
humanoid('stone_golem', textures('minecraft:block/stone', own='stone'),
         leg=(4, 3, 4, 3, 0), arm=(0, 3, 7, 3, 5),
         torso=((3, 4, 5), (13, 12, 11)), head=((5, 0, 4.5), (11, 6, 10.5)),
         extras_body=[overlay('moss_top', (3, 4, 5), (13, 12, 11), 'up', 0, 0),
                      overlay('moss_front', (3, 8, 5), (13, 12, 11), 'north', 0, 6)],
         extras_head=[overlay('moss_head', (5, 0, 4.5), (11, 6, 10.5), 'up', 10, 0)],
         extras_arm=[mat('left_fist', (-0.5, 2, 6), (3.5, 5, 10), 13)])

# ---- Ferro: máquina a vapor atarracada — peito de caldeira com fogo na grade, duas chaminés nas costas
# e antebraços grossos (escolhido pelo autor entre duas propostas, versão simples). Layout(7, 5.5, 18, 1.5, 17)
def iron_golem():
    F, T = 'iron_golem', textures('minecraft:block/iron_block', own='iron')
    pipe = (X, 0, 6)
    leg = [mat('left_leg', (3.5, 0, 6), (7.5, 7, 10), 1)]
    write('entity/%s/left_leg.json' % F, T, leg, NOTE)
    write('entity/%s/right_leg.json' % F, T, mirror_x(leg), NOTE)
    write('entity/%s/body.json' % F, T, [
        mat('boiler', (3, 7, 4.5), (13, 18, 11.5), 4),
        overlay('grate', (5, 10, 4.5), (11, 15, 11.5), 'north', 0, 0),
        box('chimney_l', (3.5, 14, 11.5), (5.5, 22, 13.5), {'all': pipe, 'up': (X, 0, 9)}),
        box('chimney_r', (10.5, 14, 11.5), (12.5, 22, 13.5), {'all': pipe, 'up': (X, 0, 9)}),
    ] + wind_key(9, 11.5), NOTE)
    arm = [mat('left_upper', (0, 12, 6.5), (3, 18, 9.5), 6), mat('left_forearm', (-1, 5, 6), (3.5, 12, 10), 7)]
    write('entity/%s/left_arm.json' % F, T, arm, NOTE)
    write('entity/%s/right_arm.json' % F, T, mirror_x(arm), NOTE)
    write('entity/%s/head.json' % F, T, [mat('head', (5, 0, 5), (11, 6, 11), 9)] + eyes(6, 9, 2, 5, cyan=True), NOTE)


iron_golem()

# ---- Lã: balão com bracinhos, aro dourado e gôndola de vime. Renderizador próprio (WoolGolemRenderer):
# braços giram em (3, 9, 8) e (13, 9, 8); a peça da cabeça fica em y=14.
wool = textures('minecraft:block/white_wool')
wool['basket'] = 'golemmancy:block/part/basket'
B = '#basket'
balloon = [
    mat('balloon', (3, 6, 3), (13, 14, 13), 8),
    mat('balloon_top', (4, 14, 4), (12, 15, 12), 9),
    mat('balloon_bottom', (4, 5, 4), (12, 6, 12), 10),
    box('ring', (2.9, 6.5, 2.9), (13.1, 7.5, 13.1), {'north': (D, 0, 2), 'south': (D, 2, 2), 'east': (D, 1, 2), 'west': (D, 3, 2)}),
    box('gondola', (5, 0, 5), (11, 3, 11), {'all': (B, 0, 0), 'up': (B, 0, 14), 'down': (B, 2, 0)}),
] + [box('rope_%d' % i, (x, 3, z), (x + 0.5, 5, z + 0.5), {'all': (D, 0, 4)})
     for i, (x, z) in enumerate([(5, 5), (10.5, 5), (5, 10.5), (10.5, 10.5)])] \
  + eyes(6, 9, 10, 3) + wind_key(8.5, 13)
write('entity/wool_golem/balloon.json', wool, balloon, NOTE)
write('entity/wool_golem/left_arm.json', wool, [mat('left_arm', (1, 4, 7), (3, 9, 9), 11)], NOTE)
write('entity/wool_golem/right_arm.json', wool, [mat('right_arm', (13, 4, 7), (15, 9, 9), 12)], NOTE)
