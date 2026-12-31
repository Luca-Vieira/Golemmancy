"""
Kit dos modelos montados das estruturas.

Cada estrutura é uma lista de caixas em pixels do modelo (o bloco do meio vai de 0 a 16; uma estrutura 3x3x3
vai de -16 a 32; a frente é o -Z). Daqui saem:
- o modelo montado (formato de bloco do Minecraft, em models/block/formed/<nome>.json), sem custo por quadro;
- a parte animada (GeckoLib: geo/block/<nome>.geo.json + textures/block/<nome>.png + animations/block/...);
- uma prévia em PNG, sem abrir o jogo.

As caixas são cortadas na grade de 16 para cada face caber num ladrilho 16x16 (pixel do modelo = pixel da
textura) e só as faces de fora de cada caixa são geradas.
"""
import json
import math
import os
import sys
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(os.path.dirname(HERE))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets', 'golemmancy')
sys.path.insert(0, os.path.join(ROOT, 'art', 'tools'))

FACES = ('north', 'south', 'east', 'west', 'up', 'down')


class Box:
    """Caixa: tex é um nome de ladrilho ou um dict por face ('side', 'top', 'bottom', ou o nome da face)."""

    def __init__(self, a, b, tex, faces=FACES, rot=None):
        self.a, self.b = tuple(a), tuple(b)
        self.tex = tex
        self.faces = faces
        self.rot = rot  # (eixo, ângulo, origem) — só nas partes animadas

    def tex_for(self, face):
        t = self.tex
        if isinstance(t, str):
            return t
        if face in t:
            return t[face]
        if face == 'up':
            return t.get('top', t.get('side'))
        if face == 'down':
            return t.get('bottom', t.get('top', t.get('side')))
        return t.get('side')


def B(x0, y0, z0, x1, y1, z1, tex, **kw):
    return Box((x0, y0, z0), (x1, y1, z1), tex, **kw)


def _cuts(lo, hi):
    pts = [lo]
    k = math.floor(lo / 16) * 16 + 16
    while k < hi:
        pts.append(k)
        k += 16
    pts.append(hi)
    return list(zip(pts[:-1], pts[1:]))


def _uv(lo, hi):
    """Faixa de UV (0..16) de um trecho que cabe numa célula da grade."""
    base = math.floor(lo / 16) * 16
    if hi - base > 16:  # trecho começa exatamente na borda
        base += 16
    return lo - base, hi - base


def split(box):
    """Corta a caixa na grade de 16 e devolve (de, até, faces visíveis) de cada pedaço."""
    out = []
    xs, ys, zs = _cuts(box.a[0], box.b[0]), _cuts(box.a[1], box.b[1]), _cuts(box.a[2], box.b[2])
    for x0, x1 in xs:
        for y0, y1 in ys:
            for z0, z1 in zs:
                vis = []
                for f in box.faces:
                    if (f == 'west' and x0 == box.a[0]) or (f == 'east' and x1 == box.b[0]) \
                            or (f == 'down' and y0 == box.a[1]) or (f == 'up' and y1 == box.b[1]) \
                            or (f == 'north' and z0 == box.a[2]) or (f == 'south' and z1 == box.b[2]):
                        vis.append(f)
                if vis:
                    out.append(((x0, y0, z0), (x1, y1, z1), vis))
    return out


def face_uv(f, t, face):
    """UV no ladrilho, igual ao UV automático do Minecraft (o ladrilho continua de uma célula para a outra)."""
    (u0x, u1x), (u0y, u1y), (u0z, u1z) = _uv(f[0], t[0]), _uv(f[1], t[1]), _uv(f[2], t[2])
    return {
        'north': [16 - u1x, 16 - u1y, 16 - u0x, 16 - u0y],
        'south': [u0x, 16 - u1y, u1x, 16 - u0y],
        'east': [16 - u1z, 16 - u1y, 16 - u0z, 16 - u0y],
        'west': [u0z, 16 - u1y, u1z, 16 - u0y],
        'up': [u0x, u0z, u1x, u1z],
        'down': [u0x, 16 - u1z, u1x, 16 - u0z],
    }[face]


def tex_ref(name):
    """Nome curto do ladrilho → textura do jogo."""
    if ':' in name:
        return name
    if name.startswith('machine/') or name.startswith('part/'):
        return 'golemmancy:block/' + name
    return 'golemmancy:block/structure/' + name


def _in_cells(f, t, cells):
    return any(all(c[k] <= f[k] and t[k] <= c[k] + 16 for k in range(3)) for c in cells)


def block_model(boxes, skip=(), fix=True):
    """skip: cantos (x, y, z) de células de 16 onde fica um bloco de verdade (porto): nada é desenhado nelas."""
    textures, keys, elements = {}, {}, []
    for box in boxes:
        for f, t, vis in split(box):
            if _in_cells(f, t, skip):
                continue
            faces = {}
            for face in vis:
                ref = tex_ref(box.tex_for(face))
                if ref not in keys:
                    keys[ref] = 't%d' % len(keys)
                    textures[keys[ref]] = ref
                faces[face] = {'uv': face_uv(f, t, face), 'texture': '#' + keys[ref]}
            elements.append({'from': list(f), 'to': list(t), 'faces': faces})
    if fix:
        fix_overlaps(elements)
    first = next(iter(textures.values()))
    textures['particle'] = first
    return {'render_type': 'minecraft:cutout', 'textures': textures, 'elements': elements}


_AXIS = {'west': (0, 0), 'east': (0, 1), 'down': (1, 0), 'up': (1, 1), 'north': (2, 0), 'south': (2, 1)}


def overlaps(elements):
    """Pares de faces no mesmo plano, na mesma direção e com área em comum (piscam no jogo)."""
    planes = {}
    for i, e in enumerate(elements):
        f, t = e['from'], e['to']
        for name in e['faces']:
            k, hi = _AXIS[name]
            o = [j for j in range(3) if j != k]
            planes.setdefault((name, round(t[k] if hi else f[k], 4)), []).append(
                ((f[o[0]], t[o[0]], f[o[1]], t[o[1]]), i))
    out = []
    for (name, _), rects in planes.items():
        for a in range(len(rects)):
            for b in range(a + 1, len(rects)):
                (r1, i), (r2, j) = rects[a], rects[b]
                if min(r1[1], r2[1]) - max(r1[0], r2[0]) > 1e-6 and min(r1[3], r2[3]) - max(r1[2], r2[2]) > 1e-6:
                    out.append((name, i, j))
    return out


def fix_overlaps(elements, step=0.02, lo=-16, hi=32):
    """Afasta um fio (invisível) a face da peça desenhada depois, para não brigar com a de baixo."""
    LO, HI = lo, hi
    for attempt in range(1, 6):
        bad = overlaps(elements)
        if not bad:
            return
        moved = set()
        for name, i, j in bad:
            if (j, name) in moved:
                continue
            k, hi = _AXIS[name]
            d = step * attempt
            e = elements[j]
            if hi and e['to'][k] + d <= HI:
                e['to'][k] = round(e['to'][k] + d, 4)
            elif not hi and e['from'][k] - d >= LO:
                e['from'][k] = round(e['from'][k] - d, 4)
            else:  # na borda do modelo: encolhe a de baixo
                e = elements[i]
                if hi:
                    e['to'][k] = round(e['to'][k] - d, 4)
                else:
                    e['from'][k] = round(e['from'][k] + d, 4)
            moved.add((j, name))
    if overlaps(elements):
        print('  AVISO: faces sobrepostas que não deu para separar:', len(overlaps(elements)))


def tile_path(name):
    ref = tex_ref(name).split(':', 1)[1]
    return os.path.join(ASSETS, 'textures', ref + '.png')


def geo_model(name, bones):
    """bones: [(nome, pivô, [caixas])]. Monta a textura da parte animada com os ladrilhos usados."""
    tiles = []
    for _, _, boxes in bones:
        for box in boxes:
            for face in box.faces:
                tn = box.tex_for(face)
                if tn not in tiles:
                    tiles.append(tn)
    cols = 4
    rows = max(1, math.ceil(len(tiles) / cols))
    size = 16 * cols
    hgt = 16 * max(rows, 1)
    # GeckoLib pede textura quadrada em potência de 2 para não esticar: usamos 64 de largura e altura
    hgt = 64 if hgt <= 64 else 128
    atlas = Image.new('RGBA', (size, hgt), (0, 0, 0, 0))
    pos = {}
    for i, tn in enumerate(tiles):
        img = Image.open(tile_path(tn)).convert('RGBA').resize((16, 16), Image.NEAREST)
        x, y = (i % cols) * 16, (i // cols) * 16
        atlas.paste(img, (x, y))
        pos[tn] = (x, y)
    geo_bones = []
    for bname, pivot, boxes in bones:
        cubes = []
        for box in boxes:
            for f, t, vis in split(box):
                uv = {}
                for face in vis:
                    u0, v0, u1, v1 = face_uv(f, t, face)
                    ox, oy = pos[box.tex_for(face)]
                    # O GeckoLib espelha o X (formato Bedrock): leste/oeste trocam de nome.
                    gface = {'east': 'west', 'west': 'east'}.get(face, face)
                    uv[gface] = {'uv': [ox + u0, oy + v0], 'uv_size': [u1 - u0, v1 - v0]}
                cube = {'origin': [8 - t[0], f[1], f[2] - 8], 'size': [t[0] - f[0], t[1] - f[1], t[2] - f[2]],
                        'uv': uv}
                if box.rot:
                    axis, ang, org = box.rot
                    r = [0, 0, 0]
                    r['xyz'.index(axis)] = -ang if axis in 'xy' else ang
                    cube['rotation'] = r
                    cube['pivot'] = [8 - org[0], org[1], org[2] - 8]
                cubes.append(cube)
        geo_bones.append({'name': bname, 'pivot': [8 - pivot[0], pivot[1], pivot[2] - 8], 'cubes': cubes})
    geo = {'format_version': '1.12.0', 'minecraft:geometry': [{
        'description': {'identifier': 'geometry.' + name, 'texture_width': size, 'texture_height': hgt,
                        'visible_bounds_width': 4, 'visible_bounds_height': 4, 'visible_bounds_offset': [0, 1, 0]},
        'bones': geo_bones}]}
    return geo, atlas


def write_json(path, data):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, 'w', encoding='utf-8', newline='\n') as f:
        json.dump(data, f, indent=1)
        f.write('\n')


# ------------------------------------------------------------------ prévia

def _rotate_box_points(pts, rot):
    axis, ang, org = rot
    a = math.radians(ang)
    out = []
    for x, y, z in pts:
        x, y, z = x - org[0], y - org[1], z - org[2]
        if axis == 'x':
            y, z = y * math.cos(a) - z * math.sin(a), y * math.sin(a) + z * math.cos(a)
        elif axis == 'y':
            x, z = x * math.cos(a) + z * math.sin(a), -x * math.sin(a) + z * math.cos(a)
        else:
            x, y = x * math.cos(a) - y * math.sin(a), x * math.sin(a) + y * math.cos(a)
        out.append((x + org[0], y + org[1], z + org[2]))
    return out


def preview(boxes, anim_boxes, out, views=((-35, -28), (145, -28)), scale=4.6, size=(330, 330)):
    """Desenha as caixas (estáticas + animadas já na pose) com a sombra das faces do Minecraft."""
    import preview as pv
    pv.VANILLA = os.path.join(ROOT, 'missing')
    polys = []
    for box, extra in [(b, None) for b in boxes] + [(b, r) for b, r in anim_boxes]:
        for f, t, vis in split(box):
            for face in vis:
                tex = Image.open(tile_path(box.tex_for(face))).convert('RGBA')
                u0, v0, u1, v1 = face_uv(f, t, face)
                nu, nv = max(1, round(u1 - u0)), max(1, round(v1 - v0))
                corners = pv.face_corners(list(f), list(t), face)
                for rr in ([box.rot] if box.rot else []) + (extra or []):
                    corners = _rotate_box_points(corners, rr)
                corners = [(c[0], c[1] + 16, c[2]) for c in corners]
                shade = pv.SHADE[face]
                for j in range(nv):
                    for i in range(nu):
                        px = tex.getpixel((min(15, int(u0 + i)), min(15, int(v0 + j))))
                        if px[3] < 128:
                            continue
                        q = [pv.bilerp(corners, i / nu, j / nv), pv.bilerp(corners, (i + 1) / nu, j / nv),
                             pv.bilerp(corners, (i + 1) / nu, (j + 1) / nv), pv.bilerp(corners, i / nu, (j + 1) / nv)]
                        polys.append((q, tuple(int(c * shade) for c in px[:3])))
    imgs = []
    for yaw, pitch in views:
        big = pv.render(polys, yaw, pitch, scale, (size[0] * 2, size[1] * 2))
        bb = big.getbbox()
        cx = (bb[0] + bb[2]) // 2
        cy = (bb[1] + bb[3]) // 2
        imgs.append(big.crop((cx - size[0] // 2, cy - size[1] // 2, cx + size[0] // 2, cy + size[1] // 2)))
    sheet = Image.new('RGBA', (size[0] * len(imgs), size[1]), (0, 0, 0, 0))
    for i, im in enumerate(imgs):
        sheet.alpha_composite(im, (i * size[0], 0))
    sheet.save(out)
    return sheet
