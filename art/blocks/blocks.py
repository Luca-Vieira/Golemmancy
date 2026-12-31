"""
Texturas dos blocos do mod (estilo misto, decidido pelo autor em 31/12/2026):
- controladores no material da própria estrutura (tijolo, cobre, tábuas...) com cantoneiras de latão
  e um símbolo na frente que diz o que a máquina faz;
- portos, upgrades e peças de rede com a caixa comum de ferro escuro e latão.
Gera textures/block/machine/*.png e aponta os modelos de bloco para elas.
Rodar: python art/blocks/blocks.py
"""
import json
import os
from functools import partial

from PIL import Image

import materials as M
import motifs as F
from blockkit import save

MODELS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources',
                      'assets', 'golemmancy', 'models', 'block')

W = '#3f7fd0'
LIQ = {
    'water': ('#3f76e4', '#7aa8f0'), 'juice': ('#f2c94c', '#ffe58a'), 'lava': ('#e0571e', '#ffb347'),
    'mud': ('#6e5a3a', '#9a8460'),
}


def side_of(mat):
    return M.brackets(M.MATERIALS[mat]())


def front_of(mat, motif):
    img = M.brackets(M.MATERIALS[mat]())
    motif(img)
    return img


def win(kind, **kw):
    liquid, light = LIQ[kind]
    return partial(F.window, liquid=liquid, light=light, **kw)


# nome do bloco: (material, símbolo, símbolo aceso ou None)
CONTROLLERS = {
    'great_furnace':      ('bricks', partial(F.furnace, on=False), partial(F.furnace, on=True)),
    'juicer':             ('cut_copper', win('juice'), None),
    'decanter':           ('terracotta', win('mud', level=0.4), None),
    'wood_processor':     ('oak_log', F.on_panel(F.saw), None),
    'electrifier':        ('polished_deepslate', F.on_panel(F.bolt, box=(3, 2, 12, 12)), None),
    'aquatic_farm':       ('prismarine', win('water', level=0.7, bubbles=[(6, 7, '#f2a774'), (7, 7, '#f2a774'), (9, 10, '#e6fbff')]), None),
    'brain_cultivator':   ('smooth_stone', F.brain_jar, None),
    'basic_miner':        ('cobblestone', partial(F.drill_bit, tip=('#c9c9c9', '#7a7a7a')), None),
    'medium_miner':       ('smooth_stone', partial(F.drill_bit, tip=('#f6dc8a', '#b8862f')), None),
    'advanced_miner':     ('deepslate_bricks', partial(F.drill_bit, tip=('#c6fff6', '#3fc9bb')), None),
    'advanced_table':     ('oak_planks', partial(F.grid, lit=False), partial(F.grid, lit=True)),
    'golem_assembler':    ('stone_bricks', F.on_panel(partial(F.anvil, sparks=False), box=(1, 1, 14, 12)), F.on_panel(partial(F.anvil, sparks=True), box=(1, 1, 14, 12))),
    'research_bench':     ('oak_planks', F.book, None),
    'shelf':              ('oak_planks', F.shelf, None),
    'charging_station':   ('stone_bricks', partial(F.coil, n=1), partial(F.coil, n=1, on=True)),
    'charging_station_2': ('stone_bricks', partial(F.coil, n=2), partial(F.coil, n=2, on=True)),
    'charging_station_4': ('stone_bricks', partial(F.coil, n=4), partial(F.coil, n=4, on=True)),
    'power_generator':    ('oak_planks', F.wheel, partial(F.wheel, glow=True)),
    'dimensional_portal': ('obsidian', F.portal, None),
    'nether_upgrade':     ('nether_bricks', partial(F.portal, colors=('#ffb347', '#e0461e', '#5a1208')), None),
    'mob_trap':           ('deepslate_bricks', F.cage, None),
    'mother_assembler':   ('deepslate_bricks', F.on_panel(F.crown, box=(2, 2, 13, 15)), None),
    'distant_transport':  ('stone_bricks', F.on_panel(F.balloon, box=(2, 1, 13, 12), inner='#7fb6d8'), None),
    'small_item_stock':   ('oak_planks', partial(F.ring_hatch, r=4.0), None),
    'large_item_stock':   ('spruce_planks', partial(F.ring_hatch, r=5.6), None),
    'small_fluid_stock':  ('smooth_stone', win('water', box=(5, 4, 10, 11)), None),
    'large_fluid_stock':  ('cut_copper', win('water', box=(3, 2, 12, 13), level=0.6), None),
    'small_energy_stock': ('deepslate_bricks', partial(F.meter, level=2, bars=3), None),
    'large_energy_stock': ('copper', partial(F.meter, level=4, bars=4), None),
    'water_pump':         ('cobblestone', win('water'), None),
    'juice_pump':         ('cut_copper', win('juice', level=0.7), None),
    'lava_pump':          ('deepslate_bricks', win('lava', level=0.6), None),
}

# Upgrades e peças de caixa comum (orientable: frente com símbolo)
CASED = {
    'crank_upgrade':      F.crank,
    'combustion_upgrade': F.flame,
    'energy_upgrade':     partial(F.bolt, color='#ff5a5a', dark='#a01818'),
    'fluid_upgrade':      win('water', box=(5, 3, 10, 12)),
}


def write_model(name, textures, parent=None):
    path = os.path.join(MODELS, name + '.json')
    with open(path, encoding='utf-8') as f:
        model = json.load(f)
    model['textures'] = textures
    if parent:
        model['parent'] = parent
    with open(path, 'w', encoding='utf-8') as f:
        json.dump(model, f, indent=2)
        f.write('\n')


def tex(name):
    return 'golemmancy:block/machine/' + name


def has_model(name):
    return os.path.exists(os.path.join(MODELS, name + '.json'))


for name, (mat, motif, lit) in CONTROLLERS.items():
    save(side_of(mat), 'block/machine/%s_side.png' % name)
    save(side_of(mat), 'block/machine/%s_top.png' % name)
    save(front_of(mat, motif), 'block/machine/%s_front.png' % name)
    write_model(name, {'front': tex(name + '_front'), 'side': tex(name + '_side'), 'top': tex(name + '_top'),
                       'particle': tex(name + '_side')})
    if lit and has_model(name + '_on'):
        save(front_of(mat, lit), 'block/machine/%s_front_on.png' % name)
        write_model(name + '_on', {'front': tex(name + '_front_on'), 'side': tex(name + '_side'),
                                   'top': tex(name + '_top'), 'particle': tex(name + '_side')})

save(M.casing(0), 'block/machine/casing.png')
save(M.casing(1), 'block/machine/casing_top.png')

for name, motif in CASED.items():
    save(front_of('casing', motif), 'block/machine/%s_front.png' % name)
    write_model(name, {'front': tex(name + '_front'), 'side': tex('casing'), 'top': tex('casing_top'),
                       'particle': tex('casing')})

# Porto de golem: escotilha nos lados e no topo
save(front_of('casing', partial(F.ring_hatch, r=5.0, inner='#1c1917', mark='#5ee6f2')), 'block/machine/golem_port.png')
write_model('golem_port', {'side': tex('golem_port'), 'top': tex('golem_port'), 'bottom': tex('casing'),
                           'particle': tex('casing')})
# Porto de upgrade: soquete
save(front_of('casing', F.socket), 'block/machine/upgrade_port.png')
write_model('upgrade_port', {'side': tex('upgrade_port'), 'top': tex('casing_top'), 'bottom': tex('casing'),
                             'particle': tex('casing')})
# Porto de rotação e caixa de engrenagens
save(front_of('casing', F.axle), 'block/machine/gear_face.png')
write_model('rotation_port', {'end': tex('gear_face'), 'side': tex('casing'), 'particle': tex('casing')})
# Caixa de engrenagens: janela com a engrenagem parada; o modelo "_spinning" usa a tira animada
# (8 quadros de 7,5 graus, gearbox_spinning.png.mcmeta), trocada pelo estado "spinning" do bloco.
save(front_of('casing', F.gear_window), 'block/machine/gearbox.png')
_strip = Image.new('RGBA', (16, 16 * 8))
for _k in range(8):
    _strip.paste(front_of('casing', partial(F.gear_window, phase=_k * 7.5)), (0, 16 * _k))
save(_strip, 'block/machine/gearbox_spinning.png')
with open(os.path.join(MODELS, '..', '..', 'textures', 'block', 'machine', 'gearbox_spinning.png.mcmeta'),
          'w', encoding='utf-8', newline='\n') as _f:
    json.dump({'animation': {'frametime': 2, 'interpolate': False}}, _f, indent=2)
    _f.write('\n')
for _name, _t in (('gearbox', 'gearbox'), ('gearbox_spinning', 'gearbox_spinning')):
    with open(os.path.join(MODELS, _name + '.json'), 'w', encoding='utf-8', newline='\n') as _f:
        json.dump({'parent': 'minecraft:block/cube_all',
                   'textures': {'all': tex(_t), 'particle': tex('gearbox')}}, _f, indent=2)
        _f.write('\n')
# Rede de lã: interface de armazenamento e de entrega
save(front_of('casing', partial(F.grid)), 'block/machine/storage_interface_top.png')
write_model('storage_interface', {'side': tex('casing'), 'top': tex('storage_interface_top'),
                                  'bottom': tex('casing'), 'particle': tex('casing')})
for suffix, wool in (('', ('#f2f2f2', '#c8c8c8')), ('_linked', ('#9fd8ff', '#5aa8e0'))):
    save(front_of('casing', partial(F.wool_knot, color=wool[0], shade=wool[1])),
         'block/machine/delivery_interface%s.png' % suffix)
    write_model('delivery_interface' + suffix, {'side': tex('delivery_interface' + suffix), 'top': tex('casing_top'),
                                                'bottom': tex('casing'), 'particle': tex('casing')})
    # Conector: base de caixa, haste de latão e novelo
    write_model('connector' + suffix, {'planks': tex('casing'), 'log': tex('brass_rod'), 'log_top': tex('brass_rod'),
                                       'wool': tex('wool' + suffix), 'particle': tex('wool' + suffix)})
    from blockkit import plate
    save(plate(wool[0], 6, 30 + len(suffix)), 'block/machine/wool%s.png' % suffix)

rod = M.plate('#d4a243', 6, 40)
for y in range(16):
    rod.putpixel((0, y), M.hexc('#f6dc8a'))
    rod.putpixel((15, y), M.hexc('#8a5a22'))
save(rod, 'block/machine/brass_rod.png')

# Cadeira de controle: ferro claro, ferro escuro, almofada de couro vermelho, núcleo de redstone, latão
save(M.plate('#c9c9c9', 6, 41), 'block/machine/chair_iron.png')
save(M.plate('#35312d', 5, 42), 'block/machine/chair_dark.png')
save(M.plate('#9c3b2b', 7, 43), 'block/machine/chair_cushion.png')
save(M.plate('#e0301e', 10, 44), 'block/machine/chair_core.png')
save(M.plate('#d4a243', 6, 45), 'block/machine/chair_brass.png')
write_model('control_chair', {'iron': tex('chair_iron'), 'dark': tex('chair_dark'), 'cushion': tex('chair_cushion'),
                              'core': tex('chair_core'), 'gold': tex('chair_brass'), 'particle': tex('chair_iron')})

# Bloco de açúcar
sugar = M.plate('#f4f1ea', 8, 46)
for y in range(16):
    for x in range(16):
        if (x * 7 + y * 3) % 11 == 0:
            sugar.putpixel((x, y), M.hexc('#ffffff'))
        elif (x * 5 + y * 9) % 13 == 0:
            sugar.putpixel((x, y), M.hexc('#d8d2c4'))
save(sugar, 'block/machine/sugar_block.png')
write_model('sugar_block', {'all': tex('sugar_block'), 'particle': tex('sugar_block')})
print('blocos prontos')
