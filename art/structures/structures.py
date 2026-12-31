"""
Modelos montados das estruturas (proposta de 31/12/2026: máquinas simples, sem engrenagens, uma parte
animada que mostra o que a máquina faz).

Uso: python art/structures/structures.py            → grava modelos, partes animadas e animações
     python art/structures/structures.py --preview  → também grava art/previews/structures_v2.png
"""
import os
import sys
from structkit import B, ASSETS, ROOT, block_model, geo_model, write_json, preview

BRASS, IRON, DARK = 'part/mat/brass', 'part/mat/iron', 'part/mat/dark_iron'
CASING = 'casing'
LOG = {'side': 'oak_log', 'top': 'log_top'}
LOG_Z = {'side': 'oak_log', 'north': 'log_top', 'south': 'log_top'}  # tora deitada ao longo de Z


# ------------------------------------------------------------------ peças comuns

def band(y, lo=-16, hi=32):
    """Friso de latão em volta da estrutura (só a borda, 2 pixels para dentro)."""
    return ring(y, y + 1, lo, hi, lo + 2, hi - 2, BRASS)


def port_w(y0, y1, inner, tex='machine/golem_port', house=CASING):
    """Porto no lado oeste (coluna 0, fileira do meio)."""
    out = [B(-16, y0 + 1, 1, -15, y1 - 1, 15, tex)]
    if inner > -15:
        out.insert(0, B(-15, y0, 0, inner, y1, 16, house))
    return out


def port_e(y0, y1, inner, tex='machine/golem_port', house=CASING):
    out = [B(31, y0 + 1, 1, 32, y1 - 1, 15, tex)]
    if inner < 31:
        out.insert(0, B(inner, y0, 0, 31, y1, 16, house))
    return out


def port_back(col, y0, y1, inner, tex='machine/upgrade_port', house=CASING):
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
    s = [B(-15, -16, -15, 31, -10, 31, 'cobblestone')] + band(-10)
    s += posts(-10, 26, LOG, w=4)
    s += [B(-15, 26, -15, 31, 30, -11, 'oak_planks'), B(-15, 26, 27, 31, 30, 31, 'oak_planks'),
          B(-15, 26, -11, -11, 30, 27, 'oak_planks'), B(27, 26, -11, 31, 30, 27, 'oak_planks'),
          B(-15, 30, -15, 31, 32, 31, 'oak_planks')]
    s += [B(5, 4, -12, 11, 8, -8, 'spruce_planks'), B(5, 4, 24, 11, 26, 28, 'spruce_planks'),
          B(6, 6, -12, 10, 10, 28, DARK)]
    s += lectern(-10, 4, 'power_generator', house='oak_planks')
    s += port_w(-10, 14, -11, tex='machine/upgrade_port', house='oak_planks')
    s += port_back(1, -10, 14, 28, tex='axle_port', house='oak_planks')
    cx, cy = 8, 8
    ringb = []
    for k in range(8):
        ringb.append(B(cx - 6.5, cy + 12, -2, cx + 6.5, cy + 15, 18, 'oak_planks', rot=('z', k * 45, (cx, cy, 8))))
    for k in range(4):
        ringb.append(B(cx - 1, cy - 12, 7, cx + 1, cy + 12, 9, DARK, rot=('z', k * 45, (cx, cy, 8))))
    ringb.append(B(cx - 3, cy - 3, 5, cx + 3, cy + 3, 11, BRASS))
    bones = [('roda', (cx, cy, 8), ringb)]
    anims = {
        'idle': {'roda': {'rotation': kf((0, (0, 0, 0)), (2, (0, 0, 0)))}},
        'working': {'roda': {'rotation': kf((0, (0, 0, 0)), (2.4, (0, 0, -360)))}},
        'form': {'roda': {'rotation': kf((0, (0, 0, 45)), (0.4, (0, 0, 0)))}},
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
    bones = [('brilho', (8, 22.5, 23), [B(5, 21.5, 21, 11, 23.5, 25, 'glow')])]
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


STRUCTURES = {
    'great_furnace': great_furnace, 'juicer': juicer, 'decanter': decanter, 'golem_assembler': golem_assembler,
    'power_generator': power_generator, 'charging_station': charging_station, 'basic_miner': basic_miner,
    'wood_processor': wood_processor,
    'water_pump': lambda: pump('cobblestone', 'oak_planks', 'water', 'water_pump', 'glass'),
    'juice_pump': lambda: pump('stone_bricks', 'cut_copper', 'juice', 'juice_pump', 'glass'),
    'lava_pump': lambda: pump('deepslate_bricks', 'polished_deepslate', 'lava', 'lava_pump', 'obsidian'),
}

# Pose de cada parte animada na prévia (rotação extra, para mostrar o movimento)
PREVIEW_POSE = {'power_generator': [('z', 20, (8, 8, 8))], 'water_pump': [('x', 9, (8, 21.5, 24))],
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


def main():
    want_preview = '--preview' in sys.argv
    sheets = []
    for name, fn in STRUCTURES.items():
        static, bones, anims = fn()
        write_json(os.path.join(ASSETS, 'models', 'block', 'formed', name + '.json'), block_model(static))
        geo, atlas = geo_model(name, bones)
        write_json(os.path.join(ASSETS, 'geo', 'block', name + '.geo.json'), geo)
        atlas.save(os.path.join(ASSETS, 'textures', 'block', name + '.png'))
        write_json(os.path.join(ASSETS, 'animations', 'block', name + '.animation.json'), anim_file(anims))
        n = sum(1 for _ in static)
        print(name.ljust(18), len(block_model(static)['elements']), 'peças fixas,',
              sum(len(b[2]) for b in bones), 'animadas')
        if want_preview:
            pose = PREVIEW_POSE.get(name)
            anim_boxes = [(b, pose) for _, _, bs in bones for b in bs]
            out = os.path.join(os.environ.get('TMP', '.'), 'st_%s.png' % name)
            sheets.append((name, preview(static, anim_boxes, out)))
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
        sheet.save(os.path.join(ROOT, 'art', 'previews', 'structures_v2.png'))


if __name__ == '__main__':
    main()
