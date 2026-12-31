"""Prancha isométrica de todos os blocos (para conferir sem abrir o jogo). Uso: python sheet.py <saída.png> [nomes...]"""
import json
import sys
from PIL import Image, ImageDraw
from blockkit import iso

T = '../../src/main/resources/assets/golemmancy/textures/'
MO = '../../src/main/resources/assets/golemmancy/models/block/'
ALL = ['great_furnace', 'great_furnace_on', 'juicer', 'decanter', 'wood_processor', 'electrifier', 'aquatic_farm',
       'brain_cultivator', 'basic_miner', 'medium_miner', 'advanced_miner', 'advanced_table', 'golem_assembler',
       'golem_assembler_on', 'research_bench', 'shelf', 'charging_station', 'charging_station_2_on',
       'charging_station_4_on', 'power_generator', 'power_generator_on', 'dimensional_portal', 'nether_upgrade',
       'mob_trap', 'mother_assembler', 'distant_transport', 'small_item_stock', 'large_item_stock',
       'small_fluid_stock', 'large_fluid_stock', 'small_energy_stock', 'large_energy_stock', 'water_pump',
       'juice_pump', 'lava_pump', 'crank_upgrade', 'combustion_upgrade', 'energy_upgrade', 'fluid_upgrade',
       'golem_port', 'upgrade_port', 'rotation_port', 'gearbox', 'storage_interface', 'delivery_interface',
       'delivery_interface_linked', 'sugar_block']


def load(ref):
    return Image.open(T + ref.split(':')[1] + '.png').convert('RGBA')


def cube(n):
    t = json.load(open(MO + n + '.json'))['textures']
    if 'front' in t:
        return iso(load(t['top']), load(t['front']), load(t['side']), scale=5)
    if 'all' in t:
        return iso(load(t['all']), load(t['all']), load(t['all']), scale=5)
    if 'end' in t:
        return iso(load(t['end']), load(t['side']), load(t['side']), scale=5)
    return iso(load(t['top']), load(t['side']), load(t['side']), scale=5)


if __name__ == '__main__':
    names = sys.argv[2:] or ALL
    cols, cell = 9, 200
    out = Image.new('RGBA', (cols * cell, ((len(names) + cols - 1) // cols) * cell), (60, 60, 60, 255))
    d = ImageDraw.Draw(out)
    for i, n in enumerate(names):
        x, y = (i % cols) * cell, (i // cols) * cell
        out.alpha_composite(cube(n), (x + 20, y + 10))
        d.text((x + 8, y + 180), n[:28], fill=(255, 255, 255, 255))
    out.save(sys.argv[1])
