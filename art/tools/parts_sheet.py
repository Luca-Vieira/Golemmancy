"""Folha com todas as peças sozinhas (vista 3/4). Uso: python art/tools/parts_sheet.py saída.png --vanilla <pasta> [nomes...]"""
import json, os, sys, tempfile
from PIL import Image, ImageDraw
HERE = os.path.dirname(os.path.abspath(__file__))
sys.path.insert(0, HERE)
import preview

args = sys.argv[1:]
out = args.pop(0)
i = args.index('--vanilla'); preview.VANILLA = args[i + 1]; del args[i:i + 2]
parts_dir = os.path.join(preview.ASSETS, 'golemmancy', 'models', 'entity', 'parts')
names = args or sorted(f[:-5] for f in os.listdir(parts_dir))
W, H, cols = 170, 170, 8
sheet = Image.new('RGBA', (cols * W, ((len(names) + cols - 1) // cols) * H), (70, 78, 90, 255))
d = ImageDraw.Draw(sheet)
for k, n in enumerate(names):
    polys = []
    preview.collect({'model': 'golemmancy:entity/parts/' + n}, polys)
    xs = [p[0] for q, _ in polys for p in q]; ys = [p[1] for q, _ in polys for p in q]; zs = [p[2] for q, _ in polys for p in q]
    cx, cy, cz = (min(xs) + max(xs)) / 2, (min(ys) + max(ys)) / 2, (min(zs) + max(zs)) / 2
    size = max(max(xs) - min(xs), max(ys) - min(ys), max(zs) - min(zs), 1)
    polys = [([(x - cx + 8, y - cy + 6, z - cz + 8) for x, y, z in q], c) for q, c in polys]
    img = preview.render(polys, -35, 25, 100.0 / size, (W, H))
    x, y = (k % cols) * W, (k // cols) * H
    sheet.alpha_composite(img, (x, y - 30))
    d.text((x + 4, y + H - 14), n, fill=(240, 220, 160, 255))
sheet.save(out)
