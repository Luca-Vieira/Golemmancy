"""
Peças vistas no golem (models/entity/parts/<item>.json), exceto chapéu, cesto e plantador
(feitos à mão em straw_golem.py).

A forma de cada peça está em parts_geometry.json: cubos com o material de cada face
(nomes da biblioteca art/textures/part_materials.py). Aqui cada face ganha a UV 1:1,
recortada num lugar diferente do material para não repetir o desenho.
Para mudar uma peça, edite parts_geometry.json e rode: python art/models/parts.py
"""
import json, os
from modelkit import write, face_size

HERE = os.path.dirname(os.path.abspath(__file__))
NOTE = 'Gerado por art/models/parts.py a partir de parts_geometry.json; edite a fonte, não este arquivo.'


def crop(size, k):
    size = min(size, 16.0)
    room = 16.0 - size
    return 0.0 if room <= 0 else float((k * 5) % (int(room) + 1))


def build(name, elements):
    used = sorted({m for e in elements for m in e['faces'].values()})
    textures = {m: 'golemmancy:block/part/mat/%s' % m for m in used}
    textures['particle'] = textures[used[0]]
    out = []
    for i, e in enumerate(elements):
        faces = {}
        for j, (face, material) in enumerate(e['faces'].items()):
            w, h = face_size(e['from'], e['to'], face)
            u, v = crop(w, i * 7 + j), crop(h, i * 3 + j * 2 + 1)
            faces[face] = {'uv': [u, v, round(u + min(w, 16), 4), round(v + min(h, 16), 4)], 'texture': '#' + material}
        el = {'name': e['name'], 'from': e['from'], 'to': e['to'], 'faces': faces}
        if 'rotation' in e:
            el['rotation'] = e['rotation']
        out.append(el)
    write('entity/parts/%s.json' % name, textures, out, NOTE)


with open(os.path.join(HERE, 'parts_geometry.json'), encoding='utf-8') as f:
    for name, elements in json.load(f).items():
        build(name, elements)
