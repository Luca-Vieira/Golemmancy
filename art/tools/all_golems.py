"""Prévia de todos os golems lado a lado (vista de frente e de costas).
Uso: python art/tools/all_golems.py saída.png --vanilla <pasta assets/minecraft> [--parts]"""
import json, os, subprocess, sys, tempfile
from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
LAYOUTS = [('straw_golem', '5,6,11,4,11'), ('wood_golem', '10,6,20,4,20'), ('clay_golem', '7,6,16,2.5,16'),
           ('copper_golem', '6,6,13,3,13'), ('stone_golem', '4,5.5,12,1.5,11'), ('iron_golem', '8,5.5,19,1.5,19')]
out, args = sys.argv[1], sys.argv[2:]
vanilla = args[args.index('--vanilla') + 1]
tmp = tempfile.mkdtemp()
imgs = []
for folder, layout in LAYOUTS:
    scene, png = os.path.join(tmp, folder + '.json'), os.path.join(tmp, folder + '.png')
    extra = ['--head', 'straw_hat'] if folder == 'straw_golem' else []
    subprocess.check_call([sys.executable, os.path.join(HERE, 'golem_scene.py'), folder, scene, '--layout', layout, '--scale', '9'] + extra)
    subprocess.check_call([sys.executable, os.path.join(HERE, 'preview.py'), scene, png, '--vanilla', vanilla])
    imgs.append(png)
m = lambda n: 'golemmancy:entity/wool_golem/' + n
scene, png = os.path.join(tmp, 'wool.json'), os.path.join(tmp, 'wool.png')
json.dump({'parts': [{'model': m('balloon')}, {'model': m('left_arm'), 'pivot': [3, 9, 8]},
                     {'model': m('right_arm'), 'pivot': [13, 9, 8]}], 'scale': 9, 'size': [340, 400]}, open(scene, 'w'))
subprocess.check_call([sys.executable, os.path.join(HERE, 'preview.py'), scene, png, '--vanilla', vanilla])
imgs.append(png)
ims = [Image.open(p) for p in imgs]
w, h = ims[0].width // 2, ims[0].height
sheet = Image.new('RGBA', (w * len(ims), h * 2))
for i, im in enumerate(ims):
    sheet.paste(im.crop((0, 0, w, h)), (i * w, 0))
    sheet.paste(im.crop((w, 0, 2 * w, h)), (i * w, h))
sheet.save(out)
