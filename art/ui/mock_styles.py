"""Prévia dos dois estilos (tela do Espremedor) e do JEI antes/depois. Uso: python art/ui/mock_styles.py saída.png"""
import sys, os
from PIL import Image, ImageDraw
from uikit import rect, icon, count, upscale, font, hexc, ROOT
from styles import IRON, BRASS

SHOTS = os.path.join(ROOT, 'run/screenshots/ui')


def juicer(style):
    W, H = 176, 166
    img = Image.new('RGBA', (W, H), (0, 0, 0, 0))
    style.panel(img, 0, 0, W, H)
    style.title(img, 4, 4, W - 8, 'Espremedor', 'Trabalhando', hexc('#5fc35f') if style is BRASS else hexc('#7be082'))
    for i, (tex, n) in enumerate((('item/wheat.png', 4), ('item/sugar_cane.png', 4))):
        style.slot(img, 26 + i * 18, 26)
        icon(img, tex, 27 + i * 18, 27); count(img, n, 27 + i * 18, 27)
    style.slot(img, 26, 48, gold=True)
    icon(img, 'item/copper_ingot.png', 27, 49)
    style.arrow(img, 66, 27, 0.6)
    style.tank(img, 96, 20, 18, 48, 0.55, '#e8c43a', '#fff09a')
    style.slot(img, 124, 22); icon(img, 'item/bucket.png', 125, 23)
    style.slot(img, 124, 48); icon(img, 'item/juice_bucket.png', 125, 49)
    style.label(img, '8.000 mB', 118, 70 - 0, muted=True) if False else None
    style.label(img, 'Inventário', 8, 73, muted=True)
    for r in range(3):
        for c in range(9):
            style.slot(img, 7 + c * 18, 83 + r * 18)
    for c in range(9):
        style.slot(img, 7 + c * 18, 141)
    return img


def jei_panel(w, h):
    img = Image.new('RGBA', (w, h), hexc('#c6c6c6'))
    rect(img, 0, 0, w, 1, '#ffffff'); rect(img, 0, 0, 1, h, '#ffffff')
    rect(img, 0, h - 1, w, h, '#555555'); rect(img, w - 1, 0, w, h, '#555555')
    return img


def vslot(img, x, y):
    rect(img, x, y, x + 18, y + 18, '#373737'); rect(img, x + 1, y + 1, x + 18, y + 18, '#ffffff')
    rect(img, x + 1, y + 1, x + 17, y + 17, '#8b8b8b')


def jei_new():
    W, H = 168, 52
    img = jei_panel(W, H)
    f = font()
    for i, (tex, n) in enumerate((('item/wheat.png', 4), ('item/sugar_cane.png', 4))):
        vslot(img, 8 + i * 18, 12); icon(img, tex, 9 + i * 18, 13); count(img, n, 9 + i * 18, 13)
    # Estação acima da seta, tempo embaixo
    icon(img, 'block/juicer.png', 66, 2) if False else None
    vslot(img, 62, 2); icon(img, 'block/juicer.png', 63, 3) if os.path.exists(os.path.join(ROOT, 'src/main/resources/assets/golemmancy/textures/block/juicer.png')) else None
    IRON.arrow(img, 60, 21, 1.0)
    f.draw(img, '10 s', 64, 38, '#555555')
    vslot(img, 96, 12); icon(img, 'item/juice_bucket.png', 97, 13)
    f.draw(img, '500 mB', 118, 18, '#3f3f3f')
    # Selo de bônus e botão de detalhes
    rect(img, 8, 36, 50, 46, '#b06a3a'); f.draw(img, 'Cu +25%', 10, 37, '#fff0cc')
    rect(img, W - 12, H - 12, W - 3, H - 3, '#373737'); rect(img, W - 11, H - 11, W - 4, H - 4, '#7da0d8')
    f.draw(img, 'i', W - 9, H - 11, '#ffffff')
    return img


def crop_shot(name, box):
    p = os.path.join(SHOTS, name)
    return Image.open(p).convert('RGBA').crop(box) if os.path.exists(p) else Image.new('RGBA', (box[2] - box[0], box[3] - box[1]))


def main(out):
    cur_screen = crop_shot('screen_juicer.png', (447, 150, 993, 720))
    a, b = upscale(juicer(IRON)), upscale(juicer(BRASS))
    cur_jei = crop_shot('jei_jei_juicer.png', (440, 350, 1000, 730))
    new_jei = upscale(jei_new())
    pad, lab = 30, 40
    cols = [cur_screen, a, b]
    W = sum(c.width for c in cols) + pad * 4
    H = lab + max(c.height for c in cols) + pad + lab + max(cur_jei.height, new_jei.height) + pad
    sheet = Image.new('RGBA', (W, H), hexc('#2b2f36'))
    d = ImageDraw.Draw(sheet)
    x = pad
    for c, t in zip(cols, ['Atual', IRON.name, BRASS.name]):
        d.text((x, 12), t.encode('ascii','replace').decode().replace('?','-'), fill=(240, 220, 160, 255)); sheet.alpha_composite(c, (x, lab)); x += c.width + pad
    y = lab + max(c.height for c in cols) + pad
    d.text((pad, y + 12), 'JEI atual', fill=(240, 220, 160, 255)); sheet.alpha_composite(cur_jei, (pad, y + lab))
    x2 = pad * 2 + cur_jei.width
    d.text((x2, y + 12), 'JEI proposto: receita visual, 1 linha, detalhes no (i)', fill=(240, 220, 160, 255))
    sheet.alpha_composite(new_jei, (x2, y + lab))
    sheet.save(out)


if __name__ == '__main__':
    main(sys.argv[1])
