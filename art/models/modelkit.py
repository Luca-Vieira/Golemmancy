"""
Monta modelos no formato de bloco do Minecraft com UV 1:1 (1 pixel da textura = 1 pixel do modelo).

box(de, até, faces) cria um cubo; cada face recebe (textura, u, v): o canto da textura onde começa
o recorte, que tem o mesmo tamanho da face. Assim nunca há textura esticada.
"""
import json, os

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
MODELS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'golemmancy', 'models')


def face_size(f, t, face):
    dx, dy, dz = t[0] - f[0], t[1] - f[1], t[2] - f[2]
    return {'north': (dx, dy), 'south': (dx, dy), 'east': (dz, dy), 'west': (dz, dy),
            'up': (dx, dz), 'down': (dx, dz)}[face]


def box(name, f, t, faces, rotation=None, tex_size=None):
    """faces: {'north': ('#tex', u, v), ...}; 'all' vale para as faces não listadas.
    tex_size: {'#tex': 32} para texturas maiores que 16 (a UV do modelo vai de 0 a 16)."""
    tex_size = tex_size or {}
    out = {}
    for face in ('north', 'south', 'east', 'west', 'up', 'down'):
        spec = faces.get(face, faces.get('all'))
        if spec is None:
            continue
        tex, u, v = spec[:3]
        w, h = face_size(f, t, face)
        k = 16.0 / tex_size.get(tex, 16)
        uv = [u * k, v * k, (u + w) * k, (v + h) * k]
        if len(spec) > 3 and spec[3] == 'flip':
            uv = [uv[2], uv[1], uv[0], uv[3]]
        out[face] = {'uv': [round(c, 4) for c in uv], 'texture': tex}
    e = {'name': name, 'from': list(f), 'to': list(t), 'faces': out}
    if rotation:
        e['rotation'] = rotation
    return e


def cross(name, center, width, y0, y1, tex, u, v):
    """Dois planos cruzados a 45° (como o capim do jogo), visíveis dos dois lados."""
    cx, cz = center
    h = width / 2.0
    rot = {'origin': [cx, (y0 + y1) / 2.0, cz], 'axis': 'y', 'angle': 45}
    a = box(name + '_a', (cx - h, y0, cz), (cx + h, y1, cz),
            {'north': (tex, u, v), 'south': (tex, u, v)}, rot)
    b = box(name + '_b', (cx, y0, cz - h), (cx, y1, cz + h),
            {'east': (tex, u, v), 'west': (tex, u, v)}, rot)
    return [a, b]


def write(relpath, textures, elements, comment=None):
    data = {}
    if comment:
        data['__comment'] = comment
    data['textures'] = textures
    data['elements'] = elements
    path = os.path.join(MODELS, relpath)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as fp:
        json.dump(data, fp, indent=2)
        fp.write('\n')
    print('gravado', relpath)


def mirror_x(elements):
    """Espelha elementos no eixo x (lado esquerdo -> direito): x vira 16 - x e leste/oeste trocam."""
    import copy
    out = []
    for e in elements:
        m = copy.deepcopy(e)
        f, t = e['from'], e['to']
        m['from'] = [16 - t[0], f[1], f[2]]
        m['to'] = [16 - f[0], t[1], t[2]]
        faces = m['faces']
        if 'east' in faces or 'west' in faces:
            east, west = faces.pop('east', None), faces.pop('west', None)
            if west:
                faces['east'] = west
            if east:
                faces['west'] = east
        for face in faces.values():
            u0, v0, u1, v1 = face['uv']
            face['uv'] = [u1, v0, u0, v1]   # espelha o desenho também
        if 'rotation' in m:
            r = m['rotation']
            r['origin'] = [16 - r['origin'][0], r['origin'][1], r['origin'][2]]
            if r['axis'] in ('y', 'z'):
                r['angle'] = -r['angle']
        m['name'] = e['name'].replace('left', 'right')
        out.append(m)
    return out
