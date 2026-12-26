"""
Prévia dos modelos de golem (formato de bloco do Minecraft) sem abrir o jogo.

Desenha cada face texel a texel (cada pixel da textura vira um quadradinho 3D),
com o sombreamento das faces do Minecraft, e monta as partes como o
HumanoidGolemRenderer faz (quadril, ombros, pescoço, peças).

Uso: python art/tools/preview.py <arquivo de cena .json> <saída .png> [--vanilla <pasta assets/minecraft>]
A cena lista as partes: {"parts": [{"model": "golemmancy:entity/straw_golem/body", "pivot": [8,0,8],
"rot": [pitch, yaw], "offset": [x,y,z]}], "views": [[yaw, pitch], ...], "scale": 12}
"""
import json, math, os, sys
from PIL import Image, ImageDraw

ROOT = os.path.dirname(os.path.dirname(os.path.dirname(os.path.abspath(__file__))))
ASSETS = os.path.join(ROOT, 'src', 'main', 'resources', 'assets')
VANILLA = None
SHADE = {'up': 1.0, 'down': 0.5, 'north': 0.8, 'south': 0.8, 'east': 0.6, 'west': 0.6}
_tex_cache, _model_cache = {}, {}


def res_path(ref, kind, ext):
    ns, path = ref.split(':', 1) if ':' in ref else ('minecraft', ref)
    if ns == 'minecraft':
        return os.path.join(VANILLA, kind, path + ext)
    return os.path.join(ASSETS, ns, kind, path + ext)


def texture(ref):
    if ref not in _tex_cache:
        try:
            _tex_cache[ref] = Image.open(res_path(ref, 'textures', '.png')).convert('RGBA')
        except FileNotFoundError:
            # Textura faltando: xadrez roxo e preto, como no jogo.
            img = Image.new('RGBA', (16, 16), (0, 0, 0, 255))
            for y in range(16):
                for x in range(16):
                    if (x // 8 + y // 8) % 2 == 0:
                        img.putpixel((x, y), (248, 0, 248, 255))
            print('textura faltando:', ref)
            _tex_cache[ref] = img
    return _tex_cache[ref]


def model(ref):
    if ref not in _model_cache:
        with open(res_path(ref, 'models', '.json'), encoding='utf-8') as f:
            m = json.load(f)
        if 'parent' in m and 'elements' not in m:
            parent = model(m['parent'])
            merged = dict(parent)
            merged['textures'] = {**parent.get('textures', {}), **m.get('textures', {})}
            m = merged
        _model_cache[ref] = m
    return _model_cache[ref]


def resolve(textures, key):
    seen = 0
    while key.startswith('#') and seen < 10:
        key = textures.get(key[1:], 'missing')
        seen += 1
    return key


# ---- matemática 3D mínima (vetores como tuplas)
def rot_x(p, a, o):
    y, z = p[1] - o[1], p[2] - o[2]
    c, s = math.cos(a), math.sin(a)
    return (p[0], o[1] + y * c - z * s, o[2] + y * s + z * c)


def rot_y(p, a, o):
    x, z = p[0] - o[0], p[2] - o[2]
    c, s = math.cos(a), math.sin(a)
    return (o[0] + x * c + z * s, p[1], o[2] - x * s + z * c)


def rot_z(p, a, o):
    x, y = p[0] - o[0], p[1] - o[1]
    c, s = math.cos(a), math.sin(a)
    return (o[0] + x * c - y * s, o[1] + x * s + y * c, p[2])


def face_corners(f, t, face):
    """Cantos da face na ordem (u0v0, u1v0, u1v1, u0v1) da convenção de UV do Minecraft."""
    x0, y0, z0 = f
    x1, y1, z1 = t
    return {
        'north': [(x1, y1, z0), (x0, y1, z0), (x0, y0, z0), (x1, y0, z0)],
        'south': [(x0, y1, z1), (x1, y1, z1), (x1, y0, z1), (x0, y0, z1)],
        'west': [(x0, y1, z0), (x0, y1, z1), (x0, y0, z1), (x0, y0, z0)],
        'east': [(x1, y1, z1), (x1, y1, z0), (x1, y0, z0), (x1, y0, z1)],
        'up': [(x0, y1, z0), (x1, y1, z0), (x1, y1, z1), (x0, y1, z1)],
        'down': [(x0, y0, z1), (x1, y0, z1), (x1, y0, z0), (x0, y0, z0)],
    }[face]


def lerp3(a, b, t):
    return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t)


def bilerp(c, u, v):
    top = lerp3(c[0], c[1], u)
    bot = lerp3(c[3], c[2], u)
    return lerp3(top, bot, v)


def collect(part, polys):
    m = model(part['model'])
    texs = m.get('textures', {})
    pivot = part.get('pivot', [8, 0, 8])
    pitch, yaw = (part.get('rot') or [0, 0])
    off = part.get('offset', [0, 0, 0])

    def xf(p):
        if 'elem_rot' in xf.__dict__:
            pass
        p = (p[0] + off[0], p[1] + off[1], p[2] + off[2])
        if pitch:
            p = rot_x(p, pitch, pivot)
        if yaw:
            p = rot_y(p, yaw, pivot)
        return p

    for e in m.get('elements', []):
        f, t = e['from'], e['to']
        r = e.get('rotation')
        for face, fd in e.get('faces', {}).items():
            tex = texture(resolve(texs, fd['texture']))
            tw, th = tex.size
            uv = fd.get('uv') or default_uv(f, t, face)
            su, sv = tw / 16.0, th / 16.0
            u0, v0, u1, v1 = uv[0] * su, uv[1] * sv, uv[2] * su, uv[3] * sv
            nu, nv = max(1, round(abs(u1 - u0))), max(1, round(abs(v1 - v0)))
            corners = face_corners(f, t, face)
            if r:
                o, a = r['origin'], math.radians(r['angle'])
                fn = {'x': rot_x, 'y': rot_y, 'z': rot_z}[r['axis']]
                corners = [fn(c, a, o) for c in corners]
            corners = [xf(c) for c in corners]
            shade = SHADE[face]
            for j in range(nv):
                for i in range(nu):
                    tu = u0 + (u1 - u0) * (i + 0.5) / nu
                    tv = v0 + (v1 - v0) * (j + 0.5) / nv
                    px = tex.getpixel((min(tw - 1, int(tu)), min(th - 1, int(tv))))
                    if px[3] < 128:
                        continue
                    q = [bilerp(corners, i / nu, j / nv), bilerp(corners, (i + 1) / nu, j / nv),
                         bilerp(corners, (i + 1) / nu, (j + 1) / nv), bilerp(corners, i / nu, (j + 1) / nv)]
                    col = tuple(int(c * shade) for c in px[:3])
                    polys.append((q, col))


def default_uv(f, t, face):
    if face in ('up', 'down'):
        return [f[0], f[2], t[0], t[2]]
    if face in ('north', 'south'):
        return [f[0], 16 - t[1], t[0], 16 - f[1]]
    return [f[2], 16 - t[1], t[2], 16 - f[1]]


def render(polys, yaw, pitch, scale, size):
    a, b = math.radians(yaw), math.radians(pitch)
    out = Image.new('RGBA', size, (0, 0, 0, 0))
    d = ImageDraw.Draw(out)
    proj = []
    for q, col in polys:
        pts, depth = [], 0
        for (x, y, z) in q:
            x, z = x - 8, z - 8
            rx = x * math.cos(a) - z * math.sin(a)
            rz = x * math.sin(a) + z * math.cos(a)
            ry = y * math.cos(b) - rz * math.sin(b)
            dz = y * math.sin(b) + rz * math.cos(b)
            pts.append((size[0] / 2 + rx * scale, size[1] * 0.88 - ry * scale))
            depth += dz
        proj.append((depth / 4, pts, col))
    proj.sort(key=lambda p: -p[0])
    for _, pts, col in proj:
        d.polygon(pts, fill=col + (255,), outline=col + (255,))
    return out


def main():
    global VANILLA
    args = sys.argv[1:]
    if '--vanilla' in args:
        i = args.index('--vanilla')
        VANILLA = args[i + 1]
        del args[i:i + 2]
    scene_file, out_file = args
    with open(scene_file, encoding='utf-8') as f:
        scene = json.load(f)
    polys = []
    for part in scene['parts']:
        collect(part, polys)
    scale = scene.get('scale', 12)
    views = scene.get('views', [[-35, 25], [145, 25]])
    w, h = scene.get('size', [360, 380])
    sheet = Image.new('RGBA', (w * len(views), h), tuple(scene.get('background', [70, 78, 90, 255])))
    for k, (yaw, pitch) in enumerate(views):
        sheet.alpha_composite(render(polys, yaw, pitch, scale, (w, h)), (k * w, 0))
    sheet.save(out_file)


if __name__ == '__main__':
    main()
