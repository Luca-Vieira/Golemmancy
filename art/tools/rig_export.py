"""
Exporta cada golem humanoide com TODAS as peças encaixadas para o Blockbench, para o autor ajustar à mão.

Uso:  python art/tools/rig_export.py --vanilla <pasta assets/minecraft>
Sai em run/rig/<golem>.bbmodel (+ <golem>.base.json, a posição de partida de cada peça).

No Blockbench: cada peça é uma pasta (grupo) no painel da esquerda, escondida (olho fechado). Abra o olho da
peça, selecione a PASTA dela e mova/gire com as ferramentas. Salve (Ctrl+S) e rode rig_import.py.
A pose é a de quem segura uma peça nos braços (braços esticados para frente).
"""
import base64
import io
import json
import math
import os
import re
import sys
import uuid

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
SRC = os.path.join(ROOT, 'src', 'main')
sys.path.insert(0, HERE)
import preview as pv  # noqa: E402
from PIL import Image  # noqa: E402

GOLEMS = ['straw_golem', 'wood_golem', 'clay_golem', 'copper_golem', 'stone_golem', 'iron_golem']
ARM_FORWARD = 1.1  # radianos, igual ao HumanoidGolemRenderer
OFFSETS = os.path.join(SRC, 'resources', 'assets', 'golemmancy', 'golem_part_offsets.json')
OUT = os.path.join(ROOT, 'run', 'rig')


def layouts():
    out = {}
    rdir = os.path.join(SRC, 'java', 'com', 'golemmancy', 'client', 'render')
    num = r'(-?[\d.]+)F?'
    for f in os.listdir(rdir):
        s = open(os.path.join(rdir, f), encoding='utf-8').read()
        m = re.search(r'new Layout\("(\w+)",\s*' + r',\s*'.join([num] * 5) +
                      r',\s*new float\[\] \{([^}]*)\},\s*new float\[\] \{([^}]*)\}', s)
        if m:
            g = m.groups()
            fl = lambda t: [float(x.strip().rstrip('F')) for x in t.split(',')]
            out[g[0]] = {'legPivotY': float(g[1]), 'leftLegX': float(g[2]), 'armPivotY': float(g[3]),
                         'leftArmX': float(g[4]), 'headY': float(g[5]), 'armsPart': fl(g[6]), 'corePart': fl(g[7])}
    return out


def parts():
    s = open(os.path.join(SRC, 'java', 'com', 'golemmancy', 'registry', 'ModItems.java'), encoding='utf-8').read()
    found = re.findall(r'registerItem\("([a-z_]+)", props -> new GolemPartItem\(props, PartSlot\.([A-Z_]+)', s)
    held = set(v.split(':')[1] for v in json.load(open(os.path.join(
        SRC, 'resources', 'data', 'golemmancy', 'tags', 'item', 'held_in_hand.json')))['values'])
    out = []
    for name, slot in found:
        if slot == 'ARMS':
            slot = 'HELD' if name in held else 'ARMS'
        out.append((name, slot))
    return out


_tex_index, _textures = {}, []


def tex_id(ref):
    if ref not in _tex_index:
        img = pv.texture(ref)
        buf = io.BytesIO()
        img.save(buf, 'PNG')
        _tex_index[ref] = len(_textures)
        _textures.append({'name': ref.split('/')[-1], 'id': str(len(_textures)), 'uuid': str(uuid.uuid4()),
                          'width': img.width, 'height': img.height, 'uv_width': 16, 'uv_height': 16,
                          'particle': False, 'source': 'data:image/png;base64,' + base64.b64encode(buf.getvalue()).decode()})
    return _tex_index[ref]


def cubes(model_ref, shift, name):
    """Cubos do modelo deslocados (pixels). O Blockbench fica centrado em x=8, z=8 do golem."""
    m = pv.model(model_ref)
    texs = m.get('textures', {})
    out = []
    for i, e in enumerate(m.get('elements', [])):
        f = [e['from'][k] + shift[k] for k in range(3)]
        t = [e['to'][k] + shift[k] for k in range(3)]
        f[0] -= 8; t[0] -= 8; f[2] -= 8; t[2] -= 8
        faces = {}
        for face, fd in e.get('faces', {}).items():
            uv = fd.get('uv') or pv.default_uv(e['from'], e['to'], face)
            faces[face] = {'uv': uv, 'texture': tex_id(pv.resolve(texs, fd['texture'])),
                           **({'rotation': fd['rotation']} if fd.get('rotation') else {})}
        rot, origin = [0, 0, 0], [(f[k] + t[k]) / 2 for k in range(3)]
        if e.get('rotation'):
            r = e['rotation']
            rot['xyz'.index(r['axis'])] = r['angle']
            origin = [r['origin'][0] + shift[0] - 8, r['origin'][1] + shift[1], r['origin'][2] + shift[2] - 8]
        out.append({'name': '%s_%d' % (name, i), 'type': 'cube', 'uuid': str(uuid.uuid4()), 'from': f, 'to': t,
                    'origin': origin, 'rotation': rot, 'faces': faces, 'box_uv': False, 'rescale': False})
    return out


def group(name, origin, children, rotation=(0, 0, 0), visible=True):
    return {'name': name, 'origin': [origin[0] - 8, origin[1], origin[2] - 8], 'rotation': list(rotation),
            'uuid': str(uuid.uuid4()), 'export': True, 'isOpen': False, 'visibility': visible, 'children': children}


def hand_y(folder):
    m = pv.model('golemmancy:entity/%s/left_arm' % folder)
    return min(min(e['from'][1], e['to'][1]) for e in m['elements'])


def export(golem, lay, part_list, saved):
    _tex_index.clear()
    _textures.clear()
    elements, base = [], {}
    adj = saved.get(golem, {})
    deg = math.degrees(ARM_FORWARD)

    def add(name, ref, shift):
        cs = cubes(ref, shift, name)
        elements.extend(cs)
        return [c['uuid'] for c in cs]

    body = [group('corpo', (8, 0, 8), add('corpo', 'golemmancy:entity/%s/body' % golem, (0, 0, 0))),
            group('cabeca', (8, lay['headY'], 8), add('cabeca', 'golemmancy:entity/%s/head' % golem, (0, lay['headY'], 0)))]
    for side, x in (('braco_esq', lay['leftArmX']), ('braco_dir', 16 - lay['leftArmX'])):
        body.append(group(side, (x, lay['armPivotY'], 8),
                          add(side, 'golemmancy:entity/%s/%s' % (golem, 'left_arm' if side == 'braco_esq' else 'right_arm'),
                              (0, 0, 0)), rotation=(deg, 0, 0)))
    for side in ('left_leg', 'right_leg'):
        body.append(group(side, (8, lay['legPivotY'], 8), add(side, 'golemmancy:entity/%s/%s' % (golem, side), (0, 0, 0))))

    dy = hand_y(golem) - lay['armPivotY']
    hand = (lay['leftArmX'], lay['armPivotY'] + dy * math.cos(ARM_FORWARD), 8 + dy * math.sin(ARM_FORWARD))
    cats = {'HEAD': [], 'HELD': [], 'ARMS': [], 'CORE': [], 'LEGS': []}
    for name, slot in part_list:
        if slot == 'HEAD':
            shift, pivot = (0, lay['headY'] + 6, 0), (8, lay['headY'] + 6, 8)
        elif slot == 'HELD':
            shift, pivot = hand, hand
        elif slot == 'ARMS':
            a = lay['armsPart']; shift, pivot = (a[0], a[1], a[2]), (8 + a[0], a[1], 8 + a[2])
        elif slot == 'CORE':
            c = lay['corePart']; shift, pivot = (c[0], c[1], c[2]), (8 + c[0], c[1], 8 + c[2])
        else:
            shift, pivot = (0, 0, 0), (8, 0, 8)
        cur = adj.get('golemmancy:' + name, {})
        off = cur.get('offset', [0, 0, 0])
        rot = cur.get('rotation', [0, 0, 0])
        moved = [shift[k] + off[k] for k in range(3)]
        els = pv.model('golemmancy:entity/parts/' + name).get('elements', [])
        if not els:
            continue
        uuids = add(name, 'golemmancy:entity/parts/' + name, moved)
        origin = [pivot[k] + off[k] for k in range(3)]
        cats[slot].append(group(name, origin, uuids, rotation=rot, visible=False))
        f0 = els[0]['from']
        base[name] = {'pivot': [pivot[0] - 8, pivot[1], pivot[2] - 8],
                      'from0': [f0[0] + shift[0] - 8, f0[1] + shift[1], f0[2] + shift[2] - 8], 'first': name + '_0'}
    # Uma peça de cada tipo já aparece; as outras ficam com o olho fechado.
    for slot in cats:
        if cats[slot]:
            cats[slot][0]['visibility'] = True
    labels = {'HEAD': 'pecas_cabeca', 'HELD': 'pecas_na_mao', 'ARMS': 'pecas_nos_bracos', 'CORE': 'pecas_coracao',
              'LEGS': 'pecas_pernas'}
    outliner = [group('golem', (8, 0, 8), body)] + [group(labels[s], (8, 0, 8), cats[s]) for s in cats if cats[s]]
    # Os grupos de categoria e o do golem não podem se mexer: só as peças.
    bb = {'meta': {'format_version': '4.10', 'model_format': 'free', 'box_uv': False},
          'name': golem, 'model_identifier': golem, 'visible_box': [1, 1, 0],
          'resolution': {'width': 16, 'height': 16}, 'elements': elements, 'outliner': outliner,
          'textures': list(_textures)}
    os.makedirs(OUT, exist_ok=True)
    with open(os.path.join(OUT, golem + '.bbmodel'), 'w', encoding='utf-8') as f:
        json.dump(bb, f)
    with open(os.path.join(OUT, golem + '.base.json'), 'w', encoding='utf-8') as f:
        json.dump(base, f, indent=1)
    print(golem.ljust(14), len(elements), 'cubos,', len(part_list), 'peças')


def main():
    args = sys.argv[1:]
    if '--vanilla' not in args:
        sys.exit('uso: rig_export.py --vanilla <pasta assets/minecraft>')
    pv.VANILLA = args[args.index('--vanilla') + 1]
    saved = json.load(open(OFFSETS, encoding='utf-8')) if os.path.exists(OFFSETS) else {}
    lays, pl = layouts(), parts()
    for g in GOLEMS:
        export(g, lays[g], pl, saved)


if __name__ == '__main__':
    main()
