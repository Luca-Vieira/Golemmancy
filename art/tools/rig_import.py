"""
Lê os ajustes feitos à mão no Blockbench (run/rig/<golem>.bbmodel) e grava
src/main/resources/assets/golemmancy/golem_part_offsets.json, que o jogo usa para posicionar as peças.

Uso:  python art/tools/rig_import.py            (todos os golems exportados)
      python art/tools/rig_import.py wood_golem (só um)

Vale mover a pasta da peça ou os cubos dela, girar a pasta e até mudar o ponto de giro: o resultado é
convertido para "deslocamento + giro em volta do ponto de encaixe", que é o que o jogo aplica.
"""
import json
import math
import os
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
RIG = os.path.join(ROOT, 'run', 'rig')
OFFSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'golemmancy', 'golem_part_offsets.json')


def rot_zyx(deg, v):
    """Aplica Rz·Ry·Rx (mesma ordem do Blockbench e do jogo) ao vetor v."""
    x, y, z = v
    a, b, c = (math.radians(d) for d in deg)
    y, z = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
    x, z = x * math.cos(b) + z * math.sin(b), -x * math.sin(b) + z * math.cos(b)
    x, y = x * math.cos(c) - y * math.sin(c), x * math.sin(c) + y * math.cos(c)
    return [x, y, z]


def walk(nodes):
    for n in nodes:
        if isinstance(n, dict):
            yield n
            yield from walk(n.get('children', []))


def read(golem):
    bb = json.load(open(os.path.join(RIG, golem + '.bbmodel'), encoding='utf-8'))
    base = json.load(open(os.path.join(RIG, golem + '.base.json'), encoding='utf-8'))
    cubes = {e['name']: e for e in bb['elements']}
    groups = {g['name']: g for g in walk(bb['outliner'])}
    out = {}
    for part, info in base.items():
        g, cube = groups.get(part), cubes.get(info['first'])
        if g is None or cube is None:
            continue
        d = [cube['from'][k] - info['from0'][k] for k in range(3)]   # quanto os cubos andaram
        r = [float(v) for v in g.get('rotation', [0, 0, 0])]
        o, p = g['origin'], info['pivot']
        # Blockbench: v' = o + R(v + d - o).  Jogo: v' = off + p + R(v - p).  =>  off = R(d - o + p) + o - p
        rv = rot_zyx(r, [d[k] - o[k] + p[k] for k in range(3)])
        off = [round(rv[k] + o[k] - p[k], 3) for k in range(3)]
        r = [round(v, 3) for v in r]
        if any(abs(v) > 1e-3 for v in off + r):
            out['golemmancy:' + part] = {'offset': off, 'rotation': r}
    return out


def main():
    golems = sys.argv[1:] or sorted(f[:-8] for f in os.listdir(RIG) if f.endswith('.bbmodel'))
    saved = json.load(open(OFFSETS, encoding='utf-8')) if os.path.exists(OFFSETS) else {}
    for g in golems:
        saved[g] = read(g)
        print(g.ljust(14), len(saved[g]), 'peças ajustadas')
    saved = {k: v for k, v in sorted(saved.items()) if v}
    with open(OFFSETS, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(saved, f, indent=2, ensure_ascii=False)
        f.write('\n')


if __name__ == '__main__':
    main()
