"""
Modelos montados das estruturas (proposta de 31/12/2026: máquinas simples, sem engrenagens, uma parte
animada que mostra o que a máquina faz).

Uso: python art/structures/structures.py            → grava modelos, partes animadas e animações
     python art/structures/structures.py --preview  → também grava art/previews/structures_v2.png
     python art/structures/structures.py <nomes> --preview → só essas; prévia em art/previews/structures_v3.png
"""
import json
import os
import sys
from structkit import B, Box, ASSETS, ROOT, block_model, fix_overlaps, geo_model, write_json, preview

BRASS, IRON, DARK = 'part/mat/brass', 'part/mat/iron', 'part/mat/dark_iron'
CASING = 'casing'
LOG = {'side': 'oak_log', 'top': 'log_top'}
LOG_Z = {'side': 'oak_log', 'north': 'log_top', 'south': 'log_top'}  # tora deitada ao longo de Z


# ------------------------------------------------------------------ peças comuns

def band(y, lo=-16, hi=32):
    """Friso de latão em volta da estrutura (só a borda, 2 pixels para dentro)."""
    return ring(y, y + 1, lo, hi, lo + 2, hi - 2, BRASS)


def port_w(*a, **kw):
    """(Antigo) Os portos agora vêm da forma da estrutura; ver port_cells()."""
    return []


def _old_port_w(y0, y1, inner, tex='machine/golem_port', house=CASING):
    """Porto no lado oeste (coluna 0, fileira do meio)."""
    out = [B(-16, y0 + 1, 1, -15, y1 - 1, 15, tex)]
    if inner > -15:
        out.insert(0, B(-15, y0, 0, inner, y1, 16, house))
    return out


def port_e(*a, **kw):
    return []


def _old_port_e(y0, y1, inner, tex='machine/golem_port', house=CASING):
    out = [B(31, y0 + 1, 1, 32, y1 - 1, 15, tex)]
    if inner < 31:
        out.insert(0, B(inner, y0, 0, 31, y1, 16, house))
    return out


def port_back(*a, **kw):
    return []


def _old_port_back(col, y0, y1, inner, tex='machine/upgrade_port', house=CASING):
    x0 = -16 + 16 * col
    out = [B(x0 + 1, y0 + 1, 31, x0 + 15, y1 - 1, 32, tex)]
    if inner < 31:
        out.insert(0, B(x0, y0, inner, x0 + 16, y1, 31, house))
    return out


def lectern(y0, y1, ctrl, house=CASING):
    """Painel do controlador na frente (célula do meio da frente), com o desenho da frente do bloco."""
    return [B(1, y0, -15, 15, y1, -11, house), B(2, y0 + 1, -16, 14, y1 - 1, -15, 'machine/%s_front' % ctrl)]


def posts(y0, y1, tex, w=4, inset=-15):
    a, b = inset, inset + w
    c, d = 32 - (inset + 16 + w) + 16 - 16, 0
    out = []
    for x0 in (a, 31 - w):
        for z0 in (a, 31 - w):
            out.append(B(x0, y0, z0, x0 + w, y1, z0 + w, tex))
    return out


def ring(y0, y1, lo, hi, hole_lo, hole_hi, tex):
    """Anel quadrado (tampa com furo no meio)."""
    return [B(lo, y0, lo, hi, y1, hole_lo, tex), B(lo, y0, hole_hi, hi, y1, hi, tex),
            B(lo, y0, hole_lo, hole_lo, y1, hole_hi, tex), B(hole_hi, y0, hole_lo, hi, y1, hole_hi, tex)]


def kf(*pairs):
    return {('%.2f' % t).rstrip('0').rstrip('.') if t % 1 else '%.1f' % t: list(v) for t, v in pairs}


# ------------------------------------------------------------------ estruturas

def great_furnace():
    s = [B(-15, -16, -15, 31, -4, 31, 'bricks')] + band(-4)
    s += [B(-14, -3, -14, 30, 20, 30, 'bricks'), B(-11, 20, -11, 27, 26, 27, 'bricks'),
          B(-6, 26, -6, 22, 28, 22, 'bricks'), B(3, 20, 16, 13, 32, 26, {'side': 'bricks', 'top': 'shaft'})]
    s += [B(-6, -3, -15, 22, 13, -14, 'shaft'),  # boca
          B(-8, 13, -16, 24, 15, -14, BRASS), B(-8, -3, -16, -6, 13, -14, BRASS), B(22, -3, -16, 24, 13, -14, BRASS)]
    s += port_w(0, 16, -14, house='bricks') + port_e(0, 16, 30, house='bricks') + port_back(1, 0, 16, 30, house='bricks')
    bones = [('chamas', (8, -3, -15), [B(-4, -3, -15.4, 20, 7, -15.2, 'part/mat/fire'),
                                       B(-5, -3, -15.2, 21, 1, -15, 'embers')])]
    anims = {
        'idle': {'chamas': {'scale': kf((0, (1, 0.35, 1)), (2, (1, 0.35, 1)))}},
        'working': {'chamas': {'scale': kf((0, (1, 0.8, 1)), (0.3, (1, 1.05, 1)), (0.55, (1, 0.85, 1)),
                                           (0.8, (1, 1.1, 1)), (1.2, (1, 0.8, 1)))}},
        'form': {'chamas': {'scale': kf((0, (1, 0, 1)), (0.4, (1, 0.35, 1)))}},
        'done': {'chamas': {'scale': kf((0, (1, 1, 1)), (0.15, (1, 1.3, 1)), (0.3, (1, 1, 1)))}},
    }
    return s, bones, anims


def juicer():
    s = [B(-15, -16, -15, 31, -8, 31, 'smooth_stone')] + band(-8)
    s += [B(-13, -7, -13, 29, 14, 29, 'glass'), B(-12, -7, -12, 28, 8, 28, 'juice'),
          B(-14, 14, -14, 30, 16, 30, 'cut_copper')]
    s += ring(16, 26, -15, 31, -6, 22, 'cut_copper') + [B(-6, 16, -6, 22, 22, 22, 'juice')]
    s += [B(-11, 26, 6, -7, 32, 10, DARK), B(23, 26, 6, 27, 32, 10, DARK), B(-11, 29, 5, 27, 32, 11, DARK)]
    s += [B(1, 1, -14, 15, 13, -13, 'machine/juicer_front')]
    s += port_w(0, 14, -13, house='cut_copper') + port_e(0, 14, 29, house='cut_copper') + port_back(1, 0, 14, 29, house='cut_copper')
    bones = [('prensa', (8, 25, 8), [B(-4, 22, -4, 20, 25, 20, IRON), B(5, 25, 5, 11, 29, 11, BRASS)])]
    anims = {
        'idle': {'prensa': {'position': kf((0, (0, 1, 0)), (2, (0, 1, 0)))}},
        'working': {'prensa': {'position': kf((0, (0, 1, 0)), (0.7, (0, -5, 0)), (1.0, (0, -5, 0)), (1.6, (0, 1, 0)))}},
        'form': {'prensa': {'position': kf((0, (0, 4, 0)), (0.4, (0, 1, 0)))}},
        'done': {'prensa': {'position': kf((0, (0, 1, 0)), (0.15, (0, 3, 0)), (0.3, (0, 1, 0)))}},
    }
    return s, bones, anims


def decanter():
    s = [B(-15, -16, -15, 31, -6, 31, 'terracotta')] + band(-6)
    s += [B(-11, -5, -11, 27, 14, 27, 'cut_copper'), B(-12, 2, -12, 28, 4, 28, BRASS),
          B(-7, 14, -7, 23, 20, 23, 'cut_copper'), B(3, 20, 3, 13, 29, 13, 'cut_copper'), B(2, 29, 2, 14, 31, 14, BRASS)]
    # cano em pescoço de cisne até o pote de recolher (frente, à direita de quem olha)
    s += [B(-6, 25, 6, 3, 28, 10, BRASS), B(-9, 10, 6, -6, 28, 10, BRASS)]
    s += [B(-14, -5, -10, -4, 6, 0, 'glass'), B(-13, -5, -9, -5, 1, -1, 'juice'), B(-14, 6, -10, -4, 7, 0, BRASS)]
    s += [B(3, -4, -12, 15, 10, -11, 'machine/decanter_front')]
    s += [B(1, 0, 27, 15, 14, 28, 'glass')]
    s += port_w(-6, 12, -11, house='terracotta') + port_e(-6, 12, 27, house='terracotta')
    s += port_back(1, -6, 12, 28, house='terracotta')
    bones = [('gota', (-7.5, 9, 8), [B(-8, 8, 7, -7, 10, 9, 'juice')])]
    drop = kf((0, (0, 0, 0)), (0.6, (0, -7, 0)), (0.61, (0, 0, 0)), (1.2, (0, 0, 0)))
    anims = {
        'idle': {'gota': {'scale': kf((0, (0, 0, 0)), (2, (0, 0, 0)))}},
        'working': {'gota': {'position': drop, 'scale': kf((0, (1, 1, 1)), (0.6, (1, 1, 1)), (0.61, (0, 0, 0)),
                                                           (0.9, (0, 0, 0)), (0.91, (1, 1, 1)), (1.2, (1, 1, 1)))}},
        'form': {'gota': {'scale': kf((0, (0, 0, 0)), (0.4, (0, 0, 0)))}},
        'done': {'gota': {'scale': kf((0, (0, 0, 0)), (0.3, (0, 0, 0)))}},
    }
    return s, bones, anims


def golem_assembler():
    s = [B(-15, -16, -15, 31, -4, 31, 'stone_bricks')] + band(-4)
    s += [B(-6, -4, -6, 22, 2, 22, DARK), B(-4, 2, -4, 20, 4, 20, CASING)]
    s += posts(-4, 26, 'terracotta', w=5)
    s += [B(-15, 26, -15, 31, 32, 31, {'side': 'oak_planks', 'top': 'oak_planks'})] + band(26)
    s += [B(-15, -4, 26, 31, 14, 31, 'terracotta')]
    s += lectern(-4, 10, 'golem_assembler', house='terracotta')
    s += port_w(0, 16, -11, house='terracotta') + port_e(0, 16, 27, house='terracotta')
    s += port_back(0, 0, 14, 31) + port_back(2, 0, 14, 31)
    bones = [('braco', (8, 26, 8), [B(6, 14, 6, 10, 26, 10, BRASS), B(3, 10, 4, 13, 14, 12, IRON)])]
    anims = {
        'idle': {'braco': {'position': kf((0, (0, 2, 0)), (2, (0, 2, 0)))}},
        'working': {'braco': {'position': kf((0, (0, 2, 0)), (0.35, (0, -5, 0)), (0.5, (0, -5, 0)), (1.0, (0, 2, 0)))}},
        'form': {'braco': {'position': kf((0, (0, 8, 0)), (0.4, (0, 2, 0)))}},
        'done': {'braco': {'position': kf((0, (0, 2, 0)), (0.15, (0, 5, 0)), (0.3, (0, 2, 0)))}},
    }
    return s, bones, anims


def power_generator():
    """Roda de corrida: o golem pula para o meio (vão de 2 blocos) e corre virado para a frente.
    O tambor gira no eixo X; a frente do telhado fica aberta para o pulo."""
    s = [B(-16, -16, -16, 32, 0, 32, 'cobblestone')] + band(-1)
    s += posts(0, 28, LOG, w=4)
    s += [B(-15, 28, 27, 31, 32, 31, 'oak_planks'), B(-15, 28, -11, -11, 32, 27, 'oak_planks'),
          B(27, 28, -11, 31, 32, 27, 'oak_planks')]
    s += [B(-15, 0, -11, -11, 3, 27, 'oak_planks'), B(27, 0, -11, 31, 3, 27, 'oak_planks')]   # trilhos baixos
    s += [B(-11, 12, 6, -7, 18, 10, 'oak_planks'), B(23, 12, 6, 27, 18, 10, 'oak_planks')]     # mancais
    s += [B(0, 0, -15, 16, 12, -10, 'oak_planks'), B(2, 1, -16, 14, 11, -15, 'machine/power_generator_front')]
    cy, cz, r = 15, 8, 15
    drum = []
    for k in range(12):   # ripas do tambor, paralelas ao eixo
        drum.append(B(-5, cy + r - 1, cz - 2.5, 21, cy + r + 1, cz + 2.5, 'oak_planks', rot=('x', k * 30, (8, cy, cz))))
    for x0 in (-7, 21):   # aros dos lados, com raios até o eixo
        for k in range(8):
            drum.append(B(x0, cy + r - 1.5, cz - 6.5, x0 + 2, cy + r + 1.5, cz + 6.5, DARK, rot=('x', k * 45, (8, cy, cz))))
        for k in range(4):
            drum.append(B(x0 + 0.5, cy - r, cz - 1, x0 + 1.5, cy + r, cz + 1, IRON, rot=('x', k * 45, (8, cy, cz))))
        drum.append(B(x0 - 0.5, cy - 2, cz - 2, x0 + 2.5, cy + 2, cz + 2, BRASS))
    drum += [B(-11, cy - 1, cz - 1, -7, cy + 1, cz + 1, IRON), B(23, cy - 1, cz - 1, 27, cy + 1, cz + 1, IRON)]
    bones = [('roda', (8, cy, cz), drum)]
    anims = {
        'idle': {'roda': {'rotation': kf((0, (0, 0, 0)), (2, (0, 0, 0)))}},
        'working': {'roda': {'rotation': kf((0, (0, 0, 0)), (2.4, (-360, 0, 0)))}},
        'form': {'roda': {'rotation': kf((0, (30, 0, 0)), (0.4, (0, 0, 0)))}},
        'done': {'roda': {'rotation': kf((0, (0, 0, 0)), (0.3, (0, 0, 0)))}},
    }
    return s, bones, anims


def charging_station():
    s = [B(-15, -8, -15, 31, 4, 31, 'stone_bricks')] + band(4)
    s += [B(-14, 5, -14, 30, 7, 30, 'smooth_stone'), B(-4, 7, -4, 20, 8, 20, 'cut_copper')]
    s += [B(1, 7, 17, 15, 10, 29, CASING), B(3, 10, 19, 13, 20, 27, 'coil'), B(2, 20, 18, 14, 21, 28, BRASS),
          B(4, 21, 20, 12, 24, 26, 'glass')]
    s += posts(5, 22, 'oak_planks', w=4) + [B(x0, 22, z0, x0 + 4, 24, z0 + 4, BRASS)
                                            for x0 in (-15, 27) for z0 in (-15, 27)]
    s += lectern(5, 17, 'charging_station', house='stone_bricks')
    s += port_w(5, 21, -11, house='stone_bricks') + port_e(5, 21, 27, tex='machine/upgrade_port', house='stone_bricks') + port_back(1, 5, 21, 29, tex='axle_port', house='stone_bricks')
    pad = [B(-5, 8, -5, 21, 8.5, -4, 'glow'), B(-5, 8, 20, 21, 8.5, 21, 'glow'),
           B(-5, 8, -4, -4, 8.5, 20, 'glow'), B(20, 8, -4, 21, 8.5, 20, 'glow')]
    bones = [('brilho', (8, 22.5, 23), [B(5, 21.5, 21, 11, 23.5, 25, 'glow')] + pad)]
    anims = {
        'idle': {'brilho': {'scale': kf((0, (0.6, 0.6, 0.6)), (2, (0.6, 0.6, 0.6)))}},
        'working': {'brilho': {'scale': kf((0, (0.8, 0.8, 0.8)), (0.4, (1.25, 1.25, 1.25)), (0.8, (0.8, 0.8, 0.8)))}},
        'form': {'brilho': {'scale': kf((0, (0, 0, 0)), (0.4, (0.6, 0.6, 0.6)))}},
        'done': {'brilho': {'scale': kf((0, (1, 1, 1)), (0.15, (1.5, 1.5, 1.5)), (0.3, (1, 1, 1)))}},
    }
    return s, bones, anims


def basic_miner():
    s = [B(-15, -16, -15, 31, -6, 31, 'cobblestone'), B(-4, -6, -4, 20, -5, 20, 'shaft')] + band(-6)
    s += posts(-6, 26, LOG, w=4) + ring(26, 32, -15, 31, -4, 20, 'oak_planks')
    s += [B(-11, 10, -15, 27, 12, -12, 'oak_planks'), B(-11, 10, 28, 27, 12, 31, 'oak_planks')]
    s += lectern(-6, 8, 'basic_miner', house='oak_planks')
    s += port_w(-6, 10, -11, house='oak_planks') + port_e(-6, 10, 27, house='oak_planks') + port_back(1, -6, 10, 28, house='oak_planks')
    bones = [('broca', (8, 0, 8), [B(6, 0, 6, 10, 26, 10, DARK), B(3, -4, 3, 13, 0, 13, IRON),
                                   B(5, -8, 5, 11, -4, 11, IRON), B(7, -11, 7, 9, -8, 9, IRON)])]
    anims = {
        'idle': {'broca': {'position': kf((0, (0, 4, 0)), (2, (0, 4, 0)))}},
        'working': {'broca': {'rotation': kf((0, (0, 0, 0)), (1.0, (0, 360, 0))),
                              'position': kf((0, (0, 0, 0)), (0.5, (0, -3, 0)), (1.0, (0, 0, 0)))}},
        'form': {'broca': {'position': kf((0, (0, 10, 0)), (0.4, (0, 4, 0)))}},
        'done': {'broca': {'position': kf((0, (0, 0, 0)), (0.3, (0, 4, 0)))}},
    }
    return s, bones, anims


def wood_processor():
    s = [B(-15, -8, -15, 31, 4, 31, LOG), B(-14, 4, -14, 30, 6, 30, 'oak_planks')] + band(4)
    s += [B(-2, 6, -14, 0, 8, 30, DARK), B(16, 6, -14, 18, 8, 30, DARK), B(1, 6, -9, 15, 14, 26, LOG_Z)]
    s += [B(-7, 6, 6, -3, 24, 10, DARK), B(19, 6, 6, 23, 24, 10, DARK), B(-7, 21, 6, 23, 24, 10, DARK)]
    s += lectern(6, 18, 'wood_processor', house='oak_planks')
    s += port_w(6, 20, -11, house='oak_planks') + port_e(6, 20, 27, house='oak_planks') + port_back(1, 6, 20, 28, house='oak_planks')
    bones = [('serra', (8, 15, 8), [B(-3, 12, 7.5, 19, 16, 8.5, 'blade'), B(-3, 16, 7, 19, 18, 9, BRASS)])]
    anims = {
        'idle': {'serra': {'position': kf((0, (0, 3, 0)), (2, (0, 3, 0)))}},
        'working': {'serra': {'position': kf((0, (0, 1, 0)), (0.25, (0, -4, 0)), (0.5, (0, 1, 0)))}},
        'form': {'serra': {'position': kf((0, (0, 6, 0)), (0.4, (0, 3, 0)))}},
        'done': {'serra': {'position': kf((0, (0, 1, 0)), (0.3, (0, 3, 0)))}},
    }
    return s, bones, anims


def pump(base, body, liquid, ctrl, window):
    s = [B(-15, -16, -15, 31, -6, 31, base)] + band(-6)
    s += ring(-6, 0, -7, 23, -3, 19, body) + [B(-3, -6, -3, 19, -2, 19, liquid)]
    s += posts(-6, 28, body, w=4) + ring(28, 32, -15, 31, -11, 27, body)
    s += [B(4, -6, 21, 12, 20, 27, DARK), B(3, 18, 20, 13, 20, 28, BRASS)]
    s += lectern(-6, 10, ctrl, house=body)
    s += port_w(-6, 12, -11, house=body)
    s += [B(27, -6, 0, 31, 12, 16, body), B(31, -5, 1, 32, 11, 15, window)]
    s += port_back(1, -6, 12, 28, house=body)
    bones = [('bomba', (8, 21.5, 24), [B(6, 20, -1, 10, 23, 30, DARK), B(4, 13, -3, 12, 24, 2, IRON),
                                       B(7, -3, -1, 9, 13, 1, IRON), B(5, 15, 26, 11, 20, 31, IRON)])]
    anims = {
        'idle': {'bomba': {'rotation': kf((0, (0, 0, 0)), (2, (0, 0, 0)))}},
        'working': {'bomba': {'rotation': kf((0, (-9, 0, 0)), (0.8, (9, 0, 0)), (1.6, (-9, 0, 0)))}},
        'form': {'bomba': {'rotation': kf((0, (12, 0, 0)), (0.4, (0, 0, 0)))}},
        'done': {'bomba': {'rotation': kf((0, (0, 0, 0)), (0.3, (0, 0, 0)))}},
    }
    return s, bones, anims



BARREL = {'side': 'barrel_side', 'top': 'barrel_top'}


def glow_pulse(bone, lo=0.6, hi=1.25):
    return {
        'idle': {bone: {'scale': kf((0, (lo, lo, lo)), (2, (lo, lo, lo)))}},
        'working': {bone: {'scale': kf((0, (0.8, 0.8, 0.8)), (0.4, (hi, hi, hi)), (0.8, (0.8, 0.8, 0.8)))}},
        'form': {bone: {'scale': kf((0, (0, 0, 0)), (0.4, (lo, lo, lo)))}},
        'done': {bone: {'scale': kf((0, (1, 1, 1)), (0.15, (1.5, 1.5, 1.5)), (0.3, (1, 1, 1)))}},
    }


def advanced_table():
    s = [B(-15, -8, -15, 31, 4, 31, 'oak_planks')] + band(4)
    s += [B(x, 4, z, x + 3, 14, z + 3, 'oak_log') for x in (-11, 24) for z in (-9, 17)]
    s += [B(-12, 14, -10, 28, 17, 21, 'smooth_stone'), B(-3, 17, -3, 19, 18, 13, 'crafting'),
          B(-12, 17, 17, 28, 20, 21, 'oak_planks')]
    s += [B(-10, 17, -8, -6, 21, -4, IRON), B(22, 17, -8, 25, 19, -2, BRASS)]   # morsa e régua
    s += lectern(5, 15, 'advanced_table', house='smooth_stone')
    bones = [('grade', (8, 18.2, 5), [B(-2, 18, -2, 18, 18.4, 12, 'glow')])]
    return s, bones, glow_pulse('grade', 0.0, 1.0)


def research_bench():
    """Mesa de pesquisa (Bancada à esquerda, Estante à direita): livro aberto que vira as páginas."""
    # Forma 2×1: x de -8 a 24 (Bancada de -8 a 8, Estante de 8 a 24), y de 0 a 16, frente em z = 0.
    s = [B(-7, 11, 1, 9, 13, 15, 'spruce_planks')]                                  # tampo
    s += [B(x, 0, z, x + 2, 11, z + 2, 'oak_log') for x in (-7, 7) for z in (1, 13)]  # pernas
    s += [B(-6, 4, 2, 8, 5, 14, 'spruce_planks')]                                     # prateleira de baixo
    s += [B(-7, 13, 1, 9, 13.5, 2, BRASS)]                                            # friso de latão na frente
    s += [B(9, 0, 1, 23, 16, 15, {'side': 'bookshelf', 'top': 'oak_planks', 'bottom': 'oak_planks'})]
    s += [B(9, 15.5, 0.5, 23, 16, 15.5, BRASS)]
    # Livro aberto: capa, páginas da esquerda e da direita.
    s += [B(-5, 13, 4, 7, 13.5, 12, 'book_cover'), B(-4.5, 13.5, 4.5, 1, 14, 11.5, 'paper'),
          B(1, 13.5, 4.5, 6.5, 14, 11.5, 'paper')]
    # Tinteiro com pena e uma pilha de papéis.
    s += [B(-6.5, 13, 12, -4.5, 15, 14, DARK), B(-5.75, 15, 12.75, -5.25, 19, 13.25, 'paper')]
    s += [B(3, 13, 12, 8, 13.6, 14.5, 'paper')]
    bones = [('pagina', (1, 14, 8), [B(1, 14, 4.75, 6.25, 14.2, 11.25, 'paper')])]
    anims = {
        'idle': {'pagina': {'rotation': kf((0, (0, 0, 0)), (2, (0, 0, 0)))}},
        'working': {'pagina': {'rotation': kf((0, (0, 0, 0)), (0.7, (0, 0, 180)), (0.71, (0, 0, 0)), (1.4, (0, 0, 0)))}},
        'form': {'pagina': {'rotation': kf((0, (0, 0, 90)), (0.4, (0, 0, 0)))}},
        'done': {'pagina': {'rotation': kf((0, (0, 0, 0)), (0.3, (0, 0, 0)))}},
    }
    return s, bones, anims


def brain_cultivator():
    s = [B(-15, -16, -15, 31, -4, 31, 'smooth_stone')] + band(-4)
    s += [B(-12, -3, -12, 28, 19, 28, 'glass'), B(-11, -3, -11, 27, 1, 27, 'juice')]
    s += [B(-15, 19, -15, 31, 25, 31, 'smooth_stone')] + band(19)
    s += [B(4, 25, 4, 12, 29, 12, 'amethyst'), B(6, 29, 6, 10, 31, 10, 'amethyst')]
    s += lectern(-3, 11, 'brain_cultivator', house='smooth_stone')
    bones = [('cerebro', (8, 11, 8), [B(0, 4, 0, 16, 16, 16, 'brain'), B(6, 16, 6, 10, 19, 10, DARK)])]
    anims = {
        'idle': {'cerebro': {'position': kf((0, (0, 0, 0)), (2, (0, 0, 0)))}},
        'working': {'cerebro': {'position': kf((0, (0, 0, 0)), (1.0, (0, 1.5, 0)), (2.0, (0, 0, 0))),
                                'scale': kf((0, (1, 1, 1)), (0.5, (1.06, 1.06, 1.06)), (1.0, (1, 1, 1)))}},
        'form': {'cerebro': {'scale': kf((0, (0.3, 0.3, 0.3)), (0.4, (1, 1, 1)))}},
        'done': {'cerebro': {'scale': kf((0, (1, 1, 1)), (0.15, (1.15, 1.15, 1.15)), (0.3, (1, 1, 1)))}},
    }
    return s, bones, anims


def lid_anims(bone):
    return {
        'idle': {bone: {'rotation': kf((0, (0, 0, 0)), (2, (0, 0, 0)))}},
        'working': {bone: {'rotation': kf((0, (0, 0, 0)), (0.3, (-25, 0, 0)), (0.8, (-25, 0, 0)), (1.1, (0, 0, 0)),
                                          (2.0, (0, 0, 0)))}},
        'form': {bone: {'rotation': kf((0, (-40, 0, 0)), (0.4, (0, 0, 0)))}},
        'done': {bone: {'rotation': kf((0, (0, 0, 0)), (0.3, (0, 0, 0)))}},
    }


def small_item_stock():
    s = [B(-15, -8, -15, 31, 4, 31, 'oak_planks')] + band(4)
    s += [B(-14, 4, -14, -3, 20, -3, BARREL), B(19, 4, -14, 30, 20, -3, BARREL),
          B(-14, 4, 19, -3, 20, 30, BARREL), B(19, 4, 19, 30, 20, 30, BARREL), B(2, 4, 18, 14, 18, 30, BARREL)]
    s += [B(-1, 4, 2, 17, 12, 14, 'spruce_planks'), B(-1, 12, 2, 17, 13, 14, BRASS)]   # caixote no meio
    s += lectern(5, 17, 'small_item_stock', house='oak_planks')
    bones = [('tampa', (8, 18, 30), [B(2, 18, 18, 14, 19, 30, 'barrel_top')])]
    return s, bones, lid_anims('tampa')


def large_item_stock():
    s = [B(-15, -16, -15, 31, -4, 31, 'spruce_planks')] + band(-4)
    s += [B(-14, -4, -14, -3, 12, -3, BARREL), B(19, -4, -14, 30, 12, -3, BARREL),
          B(2, -4, 18, 14, 12, 30, BARREL), B(-2, -4, 2, 18, 8, 14, 'spruce_planks')]
    s += [B(-15, 12, -15, 31, 16, 31, 'spruce_planks')] + band(16)
    s += [B(-14, 16, -14, -3, 30, -3, BARREL), B(19, 16, -14, 30, 30, -3, BARREL), B(-14, 16, 19, -3, 30, 30, BARREL),
          B(19, 16, 19, 30, 30, 30, BARREL), B(2, 16, 2, 14, 28, 14, BARREL)]
    s += lectern(-3, 11, 'large_item_stock', house='spruce_planks')
    bones = [('tampa', (8, 28, 14), [B(2, 28, 2, 14, 29, 14, 'barrel_top')])]
    return s, bones, lid_anims('tampa')


def level_anims(bone, lo=0.9, hi=1.0):
    return {
        'idle': {bone: {'scale': kf((0, (1, lo, 1)), (2, (1, lo, 1)))}},
        'working': {bone: {'scale': kf((0, (1, lo, 1)), (1.0, (1, hi, 1)), (2.0, (1, lo, 1)))}},
        'form': {bone: {'scale': kf((0, (1, 0.1, 1)), (0.4, (1, lo, 1)))}},
        'done': {bone: {'scale': kf((0, (1, hi, 1)), (0.3, (1, lo, 1)))}},
    }


def small_fluid_stock():
    s = [B(-15, -8, -15, 31, 4, 31, 'smooth_stone')] + band(4)
    s += [B(-12, 4, -12, 28, 22, 28, 'glass'), B(-13, 22, -13, 29, 25, 29, 'smooth_stone')] + band(22, -13, 29)
    s += [B(4, 25, 4, 12, 27, 12, DARK), B(6, 27, 6, 10, 29, 10, BRASS)]   # bocal
    s += lectern(5, 17, 'small_fluid_stock', house='smooth_stone')
    bones = [('nivel', (8, 6, 8), [B(-11, 6, -11, 27, 20, 27, 'water')])]
    return s, bones, level_anims('nivel', 0.85, 1.0)


def large_fluid_stock():
    s = [B(-15, -16, -15, 31, -4, 31, 'cut_copper')] + band(-4)
    s += [B(-12, -4, -12, 28, 28, 28, 'glass')]
    s += [B(-13, y, -13, 29, y + 2, 29, 'cut_copper') for y in (-4, 11, 28)]
    s += [B(x, -4, z, x + 3, 30, z + 3, 'cut_copper') for x in (-14, 27) for z in (-14, 27)]
    s += lectern(-3, 11, 'large_fluid_stock', house='cut_copper')
    bones = [('nivel', (8, -2, 8), [B(-11, -2, -11, 27, 26, 27, 'water')])]
    return s, bones, level_anims('nivel', 0.8, 1.0)


def small_energy_stock():
    s = [B(-15, -8, -15, 31, 4, 31, 'deepslate_bricks')] + band(4)
    s += [B(-11, 4, -11, 27, 20, 27, 'copper'), B(-12, 20, -12, 28, 22, 28, 'polished_deepslate')] + band(20, -12, 28)
    s += [B(-5, 22, -5, 21, 24, 21, 'polished_deepslate'), B(2, 24, 2, 14, 27, 14, 'coil')]
    s += [B(x, 6, -12, x + 3, 18, -11, 'shaft') for x in (-9, 19)]
    s += lectern(5, 17, 'small_energy_stock', house='copper')
    bones = [('carga', (8, 12, -11.5), [B(-8.5, 7, -12.2, -6.5, 17, -12, 'glow'), B(19.5, 7, -12.2, 21.5, 17, -12, 'glow')])]
    return s, bones, level_anims('carga', 0.5, 1.0)


def large_energy_stock():
    s = [B(-15, -16, -15, 31, -4, 31, 'deepslate_bricks')] + band(-4)
    s += [B(-12, -4, -12, 28, 26, 28, 'copper'), B(-13, 26, -13, 29, 28, 29, 'polished_deepslate')]
    s += band(11, -13, 29) + band(26, -13, 29)
    s += [B(1, 14, -13, 15, 25, -12, 'glass'), B(2, 15, -12, 14, 24, -11, 'redstone')]
    s += [B(2, 28, 2, 14, 31, 14, 'coil')]
    s += lectern(-3, 10, 'large_energy_stock', house='copper')
    bones = [('nucleo', (8, 19.5, -12.5), [B(3, 16, -13.2, 13, 23, -13, 'glow')])]
    return s, bones, glow_pulse('nucleo', 0.5, 1.0)


def nether_upgrade():
    s = [B(-7, -8, -7, 23, 2, 23, 'nether_bricks'), B(-8, 2, -8, 24, 3, 24, BRASS)]
    s += [B(x, 3, z, x + 5, 24, z + 5, 'obsidian') for x in (-7, 18) for z in (-7, 18)]
    s += [B(-7, 19, -7, 23, 24, 23, 'obsidian'), B(-2, 3, -2, 18, 6, 18, 'nether_bricks')]
    s += [B(1, 4, -8, 15, 16, -7, 'machine/nether_upgrade_front')]
    bones = [('chamas', (8, 6, 8), [B(0, 6, 0, 16, 16, 16, 'part/mat/fire')])]
    anims = {
        'idle': {'chamas': {'scale': kf((0, (0.8, 0.4, 0.8)), (2, (0.8, 0.4, 0.8)))}},
        'working': {'chamas': {'scale': kf((0, (0.9, 0.8, 0.9)), (0.3, (1, 1.05, 1)), (0.6, (0.9, 0.85, 0.9)),
                                           (1.0, (1, 1.1, 1)), (1.4, (0.9, 0.8, 0.9)))}},
        'form': {'chamas': {'scale': kf((0, (0, 0, 0)), (0.4, (0.8, 0.4, 0.8)))}},
        'done': {'chamas': {'scale': kf((0, (1, 1, 1)), (0.15, (1.1, 1.3, 1.1)), (0.3, (1, 1, 1)))}},
    }
    return s, bones, anims



# ------------------------------------------------------------------ estruturas grandes (casca segue a forma)

SHELL_TILES = {
    'minecraft:stone_bricks': 'stone_bricks', 'minecraft:smooth_stone': 'smooth_stone', 'minecraft:iron_bars': 'iron_bars',
    'minecraft:polished_deepslate': 'polished_deepslate', 'minecraft:copper_block': 'copper',
    'minecraft:oak_planks': 'oak_planks', 'minecraft:prismarine_bricks': 'prismarine', 'minecraft:glass': 'glass',
    'minecraft:deepslate_bricks': 'deepslate_bricks', 'minecraft:obsidian': 'obsidian', 'minecraft:white_wool': 'wool',
    'minecraft:gold_block': 'gold', 'minecraft:cobblestone': 'cobblestone',
}


def _shape(name):
    d = json.load(open(os.path.join(MULTIBLOCKS, name + '.json'), encoding='utf-8'))
    return d['pattern'], d['key'], bounds(name)


def shell(name, skip=(), house=None):
    """A casca da estrutura: cada bloco da forma vira o material dele, recuado 1 pixel nas faces de fora
    (o friso de latão sobra para fora). Portos e controlador ficam de fora: são desenhados à parte."""
    layers, key, bx = _shape(name)
    x0, y0, z0, x1, y1, z1 = bx
    out = []
    for li, layer in enumerate(layers):
        for ri, row in enumerate(layer):
            ci = 0
            while ci < len(row):
                block = key.get(row[ci])
                tile = SHELL_TILES.get(block)
                if block in skip or tile is None:
                    ci += 1
                    continue
                cj = ci
                while cj + 1 < len(row) and row[cj + 1] == row[ci]:
                    cj += 1
                a = [x0 + 16 * ci, y0 + 16 * li, z0 + 16 * ri]
                b = [x0 + 16 * (cj + 1), y0 + 16 * (li + 1), z0 + 16 * (ri + 1)]
                if li > 0:  # a base fica inteira; as paredes recuam 1 pixel para fora
                    if a[0] == x0: a[0] += 1
                    if b[0] == x1: b[0] -= 1
                    if a[2] == z0: a[2] += 1
                    if b[2] == z1: b[2] -= 1
                out.append(Box(a, b, tile))
                ci = cj + 1
    # controlador: caixa do material da casa com a frente do bloco
    for li, layer in enumerate(layers):
        for ri, row in enumerate(layer):
            for ci, ch in enumerate(row):
                if key.get(ch, '').startswith('golemmancy:') and key[ch].split(':')[1] == name:
                    x, y, z = x0 + 16 * ci, y0 + 16 * li, z0 + 16 * ri
                    out += [B(x, y, z + 1, x + 16, y + 16, z + 16, house or PORT_HOUSE[name]),
                            B(x + 2, y + 2, z, x + 14, y + 14, z + 1, 'machine/%s_front' % name)]
    return out


def rect_band(y, bx, w=2, tex=BRASS):
    """Friso de latão em volta de uma forma retangular."""
    x0, _, z0, x1, _, z1 = bx
    return [B(x0, y, z0, x1, y + 1, z0 + w, tex), B(x0, y, z1 - w, x1, y + 1, z1, tex),
            B(x0, y, z0 + w, x0 + w, y + 1, z1 - w, tex), B(x1 - w, y, z0 + w, x1, y + 1, z1 - w, tex)]


def drill_bone(top, tip, cx=8, cz=8, big=False):
    w = 3 if big else 2
    parts = [B(cx - w, tip + 7, cz - w, cx + w, top, cz + w, DARK),
             B(cx - 6 - w, tip + 3, cz - 6 - w, cx + 6 + w, tip + 7, cz + 6 + w, IRON if not big else 'copper'),
             B(cx - 4 - w, tip, cz - 4 - w, cx + 4 + w, tip + 3, cz + 4 + w, IRON),
             B(cx - 1, tip - 3, cz - 1, cx + 1, tip, cz + 1, IRON)]
    anims = {
        'idle': {'broca': {'position': kf((0, (0, 4, 0)), (2, (0, 4, 0)))}},
        'working': {'broca': {'rotation': kf((0, (0, 0, 0)), (1.0, (0, 360, 0))),
                              'position': kf((0, (0, 0, 0)), (0.5, (0, -3, 0)), (1.0, (0, 0, 0)))}},
        'form': {'broca': {'position': kf((0, (0, 10, 0)), (0.4, (0, 4, 0)))}},
        'done': {'broca': {'position': kf((0, (0, 0, 0)), (0.3, (0, 4, 0)))}},
    }
    return [('broca', (cx, tip, cz), parts)], anims


def medium_miner():
    bx = bounds('medium_miner')
    s = shell('medium_miner') + rect_band(-8, bx) + rect_band(40 - 1, bx)
    bones, anims = drill_bone(24, -6)
    return s, bones, anims


def electrifier():
    bx = bounds('electrifier')
    s = shell('electrifier', skip=('minecraft:lightning_rod',)) + rect_band(-8, bx)
    s += [B(3, -8, 3, 13, 16, 13, 'coil'), B(2, 16, 2, 14, 18, 14, BRASS), B(5, 18, 5, 11, 22, 11, 'polished_deepslate')]
    s += [B(7, 22, 7, 9, 38, 9, 'copper'), B(6, 38, 6, 10, 40, 10, 'copper')]   # para-raios
    bones = [('arco', (8, 17, 8), [B(0, 16.5, 0, 16, 17.5, 16, 'glow'), B(6.5, 24, 6.5, 9.5, 36, 9.5, 'glow')])]
    return s, bones, glow_pulse('arco', 0.0, 1.0)


def charger_pads(slots, y, coil):
    """Pastilhas de cobre onde os golems ficam (as vagas de dentro) e uma bobina que serve todas."""
    cx, cz = coil
    s = [B(cx - 4, y, cz - 4, cx + 4, y + 13, cz + 4, 'coil'), B(cx - 5, y + 13, cz - 5, cx + 5, y + 14, cz + 5, BRASS)]
    parts = [B(cx - 3, y + 14, cz - 3, cx + 3, y + 16, cz + 3, 'glow')]
    for px, pz in slots:
        s.append(B(px - 6, y, pz - 6, px + 6, y + 0.5, pz + 6, 'cut_copper'))
        parts += [B(px - 7, y + 0.5, pz - 7, px + 7, y + 1, pz - 6, 'glow'), B(px - 7, y + 0.5, pz + 6, px + 7, y + 1, pz + 7, 'glow'),
                  B(px - 7, y + 0.5, pz - 6, px - 6, y + 1, pz + 6, 'glow'), B(px + 6, y + 0.5, pz - 6, px + 7, y + 1, pz + 6, 'glow')]
    return s, parts


def charging_station_2():
    bx = bounds('charging_station_2')
    s = shell('charging_station_2') + rect_band(8, bx)
    extra, parts = charger_pads([(-8, 8), (24, 8)], 8, (8, 8))
    return s + extra, [('brilho', (8, 21, 8), parts)], glow_pulse('brilho')


def charging_station_4():
    bx = bounds('charging_station_4')
    s = shell('charging_station_4') + rect_band(8, bx)
    extra, parts = charger_pads([(-8, -8), (24, -8), (-8, 24), (24, 24)], 8, (8, 8))
    return s + extra, [('brilho', (8, 21, 8), parts)], glow_pulse('brilho')


def aquatic_farm():
    bx = bounds('aquatic_farm')
    s = shell('aquatic_farm') + rect_band(0, bx) + rect_band(31, bx)
    s += [B(-16, 0, -16, 32, 3, 32, 'water')]
    s += [B(x, 3, z, x + 2, 3 + h, z + 2, 'prismarine') for x, z, h in ((-10, -6, 9), (18, 20, 12), (-4, 22, 7), (24, -10, 10))]
    parts = [B(-8, 3, 6, 0, 11, 6.2, 'bubble'), B(14, 3, 14, 22, 11, 14.2, 'bubble'), B(2, 3, -8, 10, 11, -7.8, 'bubble')]
    anims = {
        'idle': {'bolhas': {'scale': kf((0, (0, 0, 0)), (2, (0, 0, 0)))}},
        'working': {'bolhas': {'position': kf((0, (0, 0, 0)), (1.6, (0, 14, 0)), (1.61, (0, 0, 0))),
                               'scale': kf((0, (1, 1, 1)), (1.6, (1, 1, 1)))}},
        'form': {'bolhas': {'scale': kf((0, (0, 0, 0)), (0.4, (0, 0, 0)))}},
        'done': {'bolhas': {'scale': kf((0, (0, 0, 0)), (0.3, (0, 0, 0)))}},
    }
    return s, [('bolhas', (8, 3, 8), parts)], anims


def dimensional_portal():
    bx = bounds('dimensional_portal')
    s = shell('dimensional_portal') + rect_band(-8, bx)
    parts = [B(-16, 8, -8.5, 32, 24, -7.5, 'portal'), B(-16, 8, 23.5, 32, 24, 24.5, 'portal')]
    anims = {
        'idle': {'portal': {'scale': kf((0, (1, 1, 1)), (1.5, (0.97, 0.97, 1)), (3.0, (1, 1, 1)))}},
        'working': {'portal': {'scale': kf((0, (1, 1, 1)), (0.4, (0.95, 0.95, 1)), (0.8, (1, 1, 1)))}},
        'form': {'portal': {'scale': kf((0, (0, 0, 1)), (0.4, (1, 1, 1)))}},
        'done': {'portal': {'scale': kf((0, (1, 1, 1)), (0.15, (1.03, 1.08, 1)), (0.3, (1, 1, 1)))}},
    }
    return s, [('portal', (8, 16, 8), parts)], anims


def advanced_miner():
    bx = bounds('advanced_miner')
    s = shell('advanced_miner') + rect_band(-8, bx) + rect_band(39, bx)
    s += [B(-31, 32, 5, 47, 36, 11, DARK), B(4, 28, 4, 12, 32, 12, BRASS)]
    bones, anims = drill_bone(28, -6, big=True)
    return s, bones, anims


def distant_transport():
    bx = bounds('distant_transport')
    s = shell('distant_transport', skip=('minecraft:white_wool',)) + rect_band(-8, bx)
    s += [B(5, -8, 5, 11, 8, 11, 'oak_log'), B(3, 6, 3, 13, 8, 13, BRASS)]
    # balão cheio: a camada de cima inteira (3x3) e o pescoço no meio da camada 2, onde ficam os blocos de lã
    balloon = [B(-15, 25, -15, 31, 39, 31, 'wool'), B(-12, 39, -12, 28, 40, 28, 'wool'),
               B(-12, 24, -12, 28, 25, 28, 'wool'), B(-16, 30, -16, 32, 32, 32, BRASS),
               B(1, 9, 1, 15, 24, 15, 'wool'), B(0, 8, 0, 16, 10, 16, BRASS)]
    rope = []
    anims = {
        'idle': {'balao': {'position': kf((0, (0, 0, 0)), (1.5, (0, 0.5, 0)), (3.0, (0, 0, 0)))}},
        'working': {'balao': {'position': kf((0, (0, 0, 0)), (0.7, (0, 1, 0)), (1.4, (0, 0, 0)))}},
        'form': {'balao': {'position': kf((0, (0, -4, 0)), (0.4, (0, 0, 0)))}},
        'done': {'balao': {'position': kf((0, (0, 0, 0)), (0.3, (0, 0, 0)))}},
    }
    return s, [('balao', (8, 30, 8), rope + balloon)], anims


def mob_trap():
    bx = bounds('mob_trap')
    s = shell('mob_trap') + rect_band(-8, bx) + rect_band(39, bx)
    s += [B(x, -8, z, x + 2, -5, z + 2, IRON) for x in (-10, 0, 10, 20) for z in (-10, 0, 10, 20)]   # espetos
    parts = [B(-14, 21, -14, 30, 24, 30, DARK), B(6, 24, 6, 10, 25, 10, BRASS)]
    anims = {
        'idle': {'prensa': {'position': kf((0, (0, 0, 0)), (2, (0, 0, 0)))}},
        'working': {'prensa': {'position': kf((0, (0, 0, 0)), (0.4, (0, -20, 0)), (0.6, (0, -20, 0)), (1.4, (0, 0, 0)))}},
        'form': {'prensa': {'position': kf((0, (0, 0, 0)), (0.4, (0, 0, 0)))}},
        'done': {'prensa': {'position': kf((0, (0, 0, 0)), (0.3, (0, 0, 0)))}},
    }
    return s, [('prensa', (8, 22, 8), parts)], anims


def mother_assembler():
    bx = bounds('mother_assembler')
    s = shell('mother_assembler') + rect_band(-16, bx) + rect_band(47, bx)
    s += [B(-31, 40, 5, 47, 44, 11, DARK)]
    parts = [B(6, 12, 6, 10, 40, 10, BRASS), B(-2, 6, -2, 18, 12, 18, 'gold'),
             B(-2, 12, -2, 1, 16, -1 + 2, 'gold'), B(15, 12, -2, 18, 16, 1, 'gold'),
             B(-2, 12, 15, 1, 16, 18, 'gold'), B(15, 12, 15, 18, 16, 18, 'gold')]
    anims = {
        'idle': {'braco': {'position': kf((0, (0, 4, 0)), (2, (0, 4, 0)))}},
        'working': {'braco': {'position': kf((0, (0, 4, 0)), (0.5, (0, -8, 0)), (0.8, (0, -8, 0)), (1.6, (0, 4, 0)))}},
        'form': {'braco': {'position': kf((0, (0, 14, 0)), (0.4, (0, 4, 0)))}},
        'done': {'braco': {'position': kf((0, (0, 4, 0)), (0.15, (0, 8, 0)), (0.3, (0, 4, 0)))}},
    }
    return s, [('braco', (8, 40, 8), parts)], anims


STRUCTURES = {
    'great_furnace': great_furnace, 'juicer': juicer, 'decanter': decanter, 'golem_assembler': golem_assembler,
    'power_generator': power_generator, 'charging_station': charging_station, 'basic_miner': basic_miner,
    'wood_processor': wood_processor,
    'water_pump': lambda: pump('cobblestone', 'oak_planks', 'water', 'water_pump', 'glass'),
    'juice_pump': lambda: pump('stone_bricks', 'cut_copper', 'juice', 'juice_pump', 'glass'),
    'lava_pump': lambda: pump('deepslate_bricks', 'polished_deepslate', 'lava', 'lava_pump', 'obsidian'),
    'advanced_table': advanced_table, 'brain_cultivator': brain_cultivator, 'research_bench': research_bench,
    'small_item_stock': small_item_stock, 'large_item_stock': large_item_stock,
    'small_fluid_stock': small_fluid_stock, 'large_fluid_stock': large_fluid_stock,
    'small_energy_stock': small_energy_stock, 'large_energy_stock': large_energy_stock,
    'nether_upgrade': nether_upgrade,
    'medium_miner': medium_miner, 'electrifier': electrifier, 'charging_station_2': charging_station_2,
    'charging_station_4': charging_station_4, 'aquatic_farm': aquatic_farm, 'dimensional_portal': dimensional_portal,
    'advanced_miner': advanced_miner, 'distant_transport': distant_transport, 'mob_trap': mob_trap,
    'mother_assembler': mother_assembler,
}

# Pose de cada parte animada na prévia (rotação extra, para mostrar o movimento)
PREVIEW_POSE = {'research_bench': [('z', 90, (1, 14, 8))], 'power_generator': [('z', 20, (8, 8, 8))], 'water_pump': [('x', 9, (8, 21.5, 24))],
                'juice_pump': [('x', 9, (8, 21.5, 24))], 'lava_pump': [('x', 9, (8, 21.5, 24))]}


def anim_file(anims):
    out = {}
    for name, bones in anims.items():
        loop = name in ('idle', 'working')
        length = 0
        for chans in bones.values():
            for frames in chans.values():
                length = max(length, max(float(t) for t in frames))
        out[name] = {'loop': loop, 'animation_length': length, 'bones': bones}
    return {'format_version': '1.8.0', 'animations': out}



MULTIBLOCKS = os.path.join(ROOT, 'src', 'main', 'resources', 'data', 'golemmancy', 'golemmancy_multiblock')
# Portos da forma: ao montar, o bloco some e o modelo desenha a placa do porto no lugar certo.
PORT_TEX = {'golemmancy:golem_port': 'machine/golem_port', 'golemmancy:rotation_port': 'axle_port',
            'golemmancy:upgrade_port': 'machine/upgrade_port'}
# Material da moldura dos portos de cada estrutura (o mesmo do corpo dela).
PORT_HOUSE = {'great_furnace': 'bricks', 'juicer': 'cut_copper', 'decanter': 'terracotta',
              'golem_assembler': 'terracotta', 'power_generator': 'oak_planks', 'charging_station': 'stone_bricks',
              'basic_miner': 'oak_planks', 'wood_processor': 'oak_planks', 'water_pump': 'oak_planks',
              'juice_pump': 'cut_copper', 'lava_pump': 'polished_deepslate', 'advanced_table': 'oak_planks',
              'brain_cultivator': 'smooth_stone', 'small_item_stock': 'oak_planks', 'large_item_stock': 'spruce_planks',
              'small_fluid_stock': 'smooth_stone', 'large_fluid_stock': 'cut_copper', 'small_energy_stock': 'copper',
              'large_energy_stock': 'copper', 'nether_upgrade': 'nether_bricks', 'research_bench': 'oak_planks', 'medium_miner': 'smooth_stone',
              'electrifier': 'copper', 'charging_station_2': 'oak_planks', 'charging_station_4': 'oak_planks',
              'aquatic_farm': 'stone_bricks', 'dimensional_portal': 'obsidian', 'advanced_miner': 'polished_deepslate',
              'distant_transport': 'oak_planks', 'mob_trap': 'deepslate_bricks', 'mother_assembler': 'deepslate_bricks'}
DEPTH = 4  # quanto a moldura do porto entra na estrutura (pixels)


def port_cells(name):
    """Portos da forma: (canto da célula, textura). Camada 0 = baixo, fileira 0 = frente, coluna = x."""
    d = json.load(open(os.path.join(MULTIBLOCKS, name + '.json'), encoding='utf-8'))
    layers = d['pattern']
    # O centro do modelo (8, 8, 8) fica no centro da forma.
    y0, z0, x0 = 8 - 8 * len(layers), 8 - 8 * len(layers[0]), 8 - 8 * len(layers[0][0])
    out = []
    for li, layer in enumerate(layers):
        for ri, row in enumerate(layer):
            for ci, ch in enumerate(row):
                block = d['key'].get(ch)
                if block in PORT_TEX:
                    out.append(((x0 + 16 * ci, y0 + 16 * li, z0 + 16 * ri), PORT_TEX[block]))
    return out


def bounds(name):
    """Caixa da forma em pixels do modelo: (x0, y0, z0, x1, y1, z1)."""
    layers = json.load(open(os.path.join(MULTIBLOCKS, name + '.json'), encoding='utf-8'))['pattern']
    nl, nr, nc = len(layers), len(layers[0]), len(layers[0][0])
    x0, y0, z0 = 8 - 8 * nc, 8 - 8 * nl, 8 - 8 * nr
    return x0, y0, z0, x0 + 16 * nc, y0 + 16 * nl, z0 + 16 * nr


def port_boxes(cell, tex, house, box=(-16, -16, -16, 32, 32, 32)):
    """Moldura + placa do porto em cada lado da célula que dá para fora. Devolve (caixas, regiões a limpar)."""
    x, y, z = cell
    boxes, regions = [], []
    sides = []
    if x == box[0]:
        sides.append(('x', box[0], 1))
    if x + 16 == box[3]:
        sides.append(('x', box[3], -1))
    if z == box[2]:
        sides.append(('z', box[2], 1))
    if z + 16 == box[5]:
        sides.append(('z', box[5], -1))
    for axis, edge, inward in sides:
        lo, hi = sorted((edge, edge + inward * DEPTH))
        p_lo, p_hi = sorted((edge, edge + inward))
        if axis == 'x':
            region = ((lo, y + 1, z + 1), (hi, y + 15, z + 15))
            plate = B(p_lo, y + 2, z + 2, p_hi, y + 14, z + 14, tex)
            h_lo, h_hi = sorted((edge + inward, edge + inward * DEPTH))
            housing = B(h_lo, y + 1, z + 1, h_hi, y + 15, z + 15, house)
        else:
            region = ((x + 1, y + 1, lo), (x + 15, y + 15, hi))
            plate = B(x + 2, y + 2, p_lo, x + 14, y + 14, p_hi, tex)
            h_lo, h_hi = sorted((edge + inward, edge + inward * DEPTH))
            housing = B(x + 1, y + 1, h_lo, x + 15, y + 15, h_hi, house)
        boxes += [housing, plate]
        regions.append(region)
    return boxes, regions


def _overlap(a0, a1, r):
    return all(a0[k] < r[1][k] and a1[k] > r[0][k] for k in range(3))


def subtract(box, region):
    """A caixa menos a região. As faces novas (no corte) não aparecem: a moldura do porto as cobre."""
    if box.rot or not _overlap(box.a, box.b, region):
        return [box]
    out = []
    lo, hi = list(box.a), list(box.b)
    names = (('west', 'east'), ('down', 'up'), ('north', 'south'))
    for k in range(3):
        for side in (0, 1):
            a, b = list(lo), list(hi)
            if side == 0:
                if lo[k] >= region[0][k]:
                    continue
                b[k] = region[0][k]
            else:
                if hi[k] <= region[1][k]:
                    continue
                a[k] = region[1][k]
            cut = names[k][1 - side]
            faces = tuple(f for f in box.faces if f != cut)
            out.append(Box(a, b, box.tex, faces=faces))
            if side == 0:
                lo[k] = region[0][k]
            else:
                hi[k] = region[1][k]
    return out


def _ground(static, box):
    """Altura do topo do que está logo abaixo da moldura (para ela não ficar flutuando)."""
    top = None
    for s in static:
        if s.rot or not (s.a[0] < box.b[0] and s.b[0] > box.a[0] and s.a[2] < box.b[2] and s.b[2] > box.a[2]):
            continue
        if s.b[1] <= box.a[1] and (top is None or s.b[1] > top):
            top = s.b[1]
    return top


def with_ports(name, static):
    boxes, regions = [], []
    bx = bounds(name)
    for cell, tex in port_cells(name):
        b, r = port_boxes(cell, tex, PORT_HOUSE[name], bx)
        housings = b[0::2]
        for i, h in enumerate(housings):
            top = _ground(static, h)
            if top is not None and top < h.a[1]:
                housings[i] = Box((h.a[0], top, h.a[2]), h.b, h.tex)
                lo, hi = r[i]
                r[i] = ((lo[0], top, lo[2]), hi)
        b = [x for pair in zip(housings, b[1::2]) for x in pair]
        boxes += b
        regions += r
    for region in regions:
        static = [piece for box in static for piece in subtract(box, region)]
    return static + boxes, regions


def write_formed(name, static):
    """Grava o modelo montado; maior que 3x3x3 vira pedaços de 3 blocos (formed/<nome>/<i>_<j>_<k>.json)."""
    import shutil
    single = os.path.join(ASSETS, 'models', 'block', 'formed', name + '.json')
    folder = os.path.join(ASSETS, 'models', 'block', 'formed', name)
    model = block_model(static, fix=False)
    pieces = {}
    for e in model['elements']:
        idx = tuple(int((e['from'][k] + 16) // 48) for k in range(3))
        pieces.setdefault(idx, []).append(e)
    if list(pieces) == [(0, 0, 0)]:
        if os.path.isdir(folder):
            shutil.rmtree(folder)
        fix_overlaps(model['elements'])
        write_json(single, model)
        return model
    if os.path.exists(single):
        os.remove(single)
    if os.path.isdir(folder):
        shutil.rmtree(folder)
    os.makedirs(folder)
    total = []
    for (i, j, k), els in pieces.items():
        for e in els:
            for axis, d in enumerate((i, j, k)):
                e['from'][axis] -= 48 * d
                e['to'][axis] -= 48 * d
                assert -16 <= e['from'][axis] and e['to'][axis] <= 32, (name, e)
        fix_overlaps(els)
        used = {f['texture'][1:] for e in els for f in e['faces'].values()}
        tex = {key: v for key, v in model['textures'].items() if key in used}
        tex['particle'] = model['textures']['particle']
        write_json(os.path.join(folder, '%d_%d_%d.json' % (i, j, k)),
                   {'render_type': model['render_type'], 'textures': tex, 'elements': els})
        total += els
    return {'elements': total}


def main():
    want_preview = '--preview' in sys.argv
    only = [a for a in sys.argv[1:] if not a.startswith('--')]
    sheets = []
    for name, fn in STRUCTURES.items():
        if only and name not in only:
            continue
        static, bones, anims = fn()
        static, regions = with_ports(name, static)
        for _, _, bs in bones:
            for b in bs:
                if any(_overlap(b.a, b.b, r) for r in regions):
                    print('  AVISO: parte animada entra num porto em', name, b.a, b.b)
        model = write_formed(name, static)
        geo, atlas = geo_model(name, bones)
        write_json(os.path.join(ASSETS, 'geo', 'block', name + '.geo.json'), geo)
        atlas.save(os.path.join(ASSETS, 'textures', 'block', name + '.png'))
        write_json(os.path.join(ASSETS, 'animations', 'block', name + '.animation.json'), anim_file(anims))
        print(name.ljust(18), len(model['elements']), 'peças fixas,',
              sum(len(b[2]) for b in bones), 'animadas')
        if want_preview:
            pose = PREVIEW_POSE.get(name)
            anim_boxes = [(b, pose) for _, _, bs in bones for b in bs]
            out = os.path.join(os.environ.get('TMP', '.'), 'st_%s.png' % name)
            bx = bounds(name)
            ext = max(bx[3] - bx[0], bx[4] - bx[1], bx[5] - bx[2])
            sheets.append((name, preview(static, anim_boxes, out, scale=4.6 * 48 / max(48, ext))))
    if want_preview:
        from PIL import Image, ImageDraw
        w, h = sheets[0][1].size
        cols = 2
        rows = (len(sheets) + cols - 1) // cols
        sheet = Image.new('RGBA', (w * cols, h * rows), (52, 56, 66, 255))
        d = ImageDraw.Draw(sheet)
        for i, (name, im) in enumerate(sheets):
            x, y = (i % cols) * w, (i // cols) * h
            sheet.alpha_composite(im, (x, y))
            d.text((x + 8, y + 6), name, fill=(255, 255, 255, 255))
        sheet.save(os.path.join(ROOT, 'art', 'previews', 'structures_v3.png' if only else 'structures_v2.png'))


if __name__ == '__main__':
    main()
