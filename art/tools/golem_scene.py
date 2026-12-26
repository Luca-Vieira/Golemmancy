"""
Monta a cena de prévia de um golem com as mesmas medidas do HumanoidGolemRenderer.Layout.
Uso: python art/tools/golem_scene.py <pasta> <saída.json> [--head peça] [--arms peça] [--legs peça] [--core peça]
     [--layout legPivotY,leftLegX,armPivotY,leftArmX,headY] [--armsPart x,y,z] [--corePart x,y,z] [--walk]
"""
import json, math, sys

args = sys.argv[1:]
folder, out = args[0], args[1]
opts = {}
i = 2
while i < len(args):
    if args[i] == '--walk':
        opts['walk'] = True
        i += 1
    else:
        opts[args[i][2:]] = args[i + 1]
        i += 2

legY, legX, armY, armX, headY = [float(v) for v in opts.get('layout', '5,6,12,3,12').split(',')]
arms_off = [float(v) for v in opts.get('armsPart', '0,6.5,-5.5').split(',')]
core_off = [float(v) for v in opts.get('corePart', '0,6,-3').split(',')]
walk = 0.6 if opts.get('walk') else 0.0
held = 'arms' in opts
arm_swing = 1.1 if held else 0.0
m = lambda n: 'golemmancy:entity/%s/%s' % (folder, n)
p = lambda n: 'golemmancy:entity/parts/%s' % n

# O renderer gira o golem 180° e os modelos têm a frente no norte (-z).
# Na prévia os ângulos seguem o modelo como está no arquivo: pitch positivo levanta para trás,
# então o "braço para frente" do jogo (rotação em X) vira -ângulo aqui.
parts = []
if 'legs' in opts:
    parts.append({'model': p(opts['legs'])})
else:
    parts.append({'model': m('left_leg'), 'pivot': [legX, legY, 8], 'rot': [walk, 0]})
    parts.append({'model': m('right_leg'), 'pivot': [16 - legX, legY, 8], 'rot': [-walk, 0]})
parts.append({'model': m('body')})
la = arm_swing if held else -walk * 0.6
ra = arm_swing if held else walk * 0.6
parts.append({'model': m('left_arm'), 'pivot': [armX, armY, 8], 'rot': [la, 0]})
parts.append({'model': m('right_arm'), 'pivot': [16 - armX, armY, 8], 'rot': [ra, 0]})
HELD = {'golem_sword', 'golem_spear', 'stone_pickaxe_part', 'iron_pickaxe_part', 'diamond_pickaxe_part',
        'golem_crossbow', 'golem_flamethrower', 'fluid_tank_part', 'quill_and_ink', 'wrench'}  # etiqueta held_in_hand
if held and opts['arms'] in HELD:
    # Ferramenta de mão: origem na ponta do braço esquerdo, que está inclinado para frente.
    import os
    arm_file = os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..', 'src', 'main', 'resources', 'assets',
                            'golemmancy', 'models', 'entity', folder, 'left_arm.json')
    hand_y = min(e['from'][1] for e in json.load(open(arm_file, encoding='utf-8'))['elements'])
    L = armY - hand_y
    parts.append({'model': p(opts['arms']), 'offset': [armX, armY - L * math.cos(la), 8 - L * math.sin(la)]})
elif held:
    parts.append({'model': p(opts['arms']), 'offset': arms_off})
if 'core' in opts:
    parts.append({'model': p(opts['core']), 'offset': core_off})
parts.append({'model': m('head'), 'offset': [0, headY, 0]})
if 'head' in opts:
    parts.append({'model': p(opts['head']), 'offset': [0, headY + 6, 0]})
json.dump({'parts': parts, 'scale': float(opts.get('scale', 13)), 'size': [340, 400]}, open(out, 'w'), indent=1)
