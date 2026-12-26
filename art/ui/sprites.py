"""
Sprites das telas (estilo A: ferro escuro e latão), em textures/gui/sprites/.
Os que esticam usam "nine_slice" (cantos fixos, bordas e miolo repetidos), definido no .mcmeta.
Rodar: python art/ui/sprites.py
"""
import json, os
from PIL import Image
from uikit import rect, hexc, noise, ROOT
from styles import IRON as S

OUT = os.path.join(ROOT, 'src/main/resources/assets/golemmancy/textures/gui/sprites')


def save(name, img, nine=None):
    path = os.path.join(OUT, name + '.png')
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path)
    meta = path + '.mcmeta'
    if nine is not None:
        with open(meta, 'w', encoding='utf-8') as f:
            json.dump({'gui': {'scaling': {'type': 'nine_slice', 'width': img.width, 'height': img.height, 'border': nine}}}, f)
    elif os.path.exists(meta):
        os.remove(meta)


def new(w, h):
    return Image.new('RGBA', (w, h), (0, 0, 0, 0))


# Painel principal: moldura de latão com rebites e chapa de ferro escovado.
img = new(32, 32); S.panel(img, 0, 0, 32, 32); save('panel', img, 6)

# Plaqueta do título (faixa gravada no topo do painel).
img = new(32, 13)
rect(img, 0, 0, 32, 13, S.title_edge); rect(img, 1, 1, 31, 12, S.title_bg); rect(img, 1, 1, 31, 2, S.title_hi)
rect(img, 1, 11, 31, 12, '#3a2614')
save('header', img, 3)

# Espaços de item.
img = new(18, 18); S.slot(img, 0, 0); save('slot', img)
img = new(18, 18); S.slot(img, 0, 0, gold=True); save('slot_gold', img)

# Caixa rebaixada (listas, tanques, barras).
img = new(16, 16)
rect(img, 0, 0, 16, 16, S.slot_lo); rect(img, 1, 1, 16, 16, S.slot_hi); rect(img, 1, 1, 15, 15, '#1d1a17')
save('inset', img, 2)

# Selo pequeno (status, bônus).
img = new(16, 10)
rect(img, 0, 0, 16, 10, S.outline); rect(img, 1, 1, 15, 9, S.badge_bg); rect(img, 1, 1, 15, 2, '#3a2c20')
save('badge', img, 2)

# Linha divisória gravada.
img = new(16, 2); rect(img, 0, 0, 16, 1, '#141110'); rect(img, 0, 1, 16, 2, '#5f574f'); save('divider', img, {'left': 1, 'top': 0, 'right': 1, 'bottom': 0})

# Rebite solto.
img = new(3, 3); S.rivet(img, 0, 0); save('rivet', img)

# Seta de progresso vazia e cheia.
img = new(22, 15); S.arrow(img, 0, 0, 0.0); save('arrow_empty', img)
img = new(22, 15); S.arrow(img, 0, 0, 1.0); save('arrow_full', img)

# Botão de informação (i) 9x9: moeda de latão com o "i" gravado.
INFO = ['..#####..',
        '.#ooooo#.',
        '#oooxooo#',
        '#ooooooo#',
        '#oooxooo#',
        '#oooxooo#',
        '#oooxooo#',
        '.#ooooo#.',
        '..#####..']
for hover in (False, True):
    img = new(9, 9)
    for j, row in enumerate(INFO):
        for i, ch in enumerate(row):
            if ch == '#':
                img.putpixel((i, j), hexc('#3a2412'))
            elif ch == 'o':
                img.putpixel((i, j), hexc(('#ffe08a' if hover else '#d4a243') if j < 4 else ('#f0c060' if hover else '#b8843b')))
            elif ch == 'x':
                img.putpixel((i, j), hexc('#2a1a0e'))
    save('info_hover' if hover else 'info', img)

# Chama da fornalha (vazia e acesa), 14x14.
FLAME = ['......##......',
         '......##......',
         '.....####.....',
         '.....####...#.',
         '....######..#.',
         '.#..######.##.',
         '.#.########.#.',
         '.##########.#.',
         '.############.',
         '.############.',
         '..##########..',
         '..##########..',
         '...########...',
         '....######....']


def flame(lit):
    img = new(14, 14)
    for j, row in enumerate(FLAME):
        for i, ch in enumerate(row):
            if ch == '#':
                if lit:
                    c = '#fff09a' if j > 9 and 4 <= i <= 9 else '#ffb03a' if j > 6 else '#e8601c'
                else:
                    c = '#4a423b' if (i + j) % 3 else '#3a3430'
                img.putpixel((i, j), hexc(c))
    return img


save('flame_empty', flame(False))
save('flame_full', flame(True))

# Botões: latão (padrão), esmeralda (ligar/confirmar), cobre (alerta/remover), aba; cada um com versão sob o mouse.
BUTTONS = {
    'brass':   ('#7a5228', '#c8954a', '#3a2412', '#f0c870'),
    'emerald': ('#2b6a36', '#5fbf6c', '#123a1a', '#a4f5aa'),
    'copper':  ('#7a3624', '#c86a46', '#3a160c', '#f7a67e'),
    'tab':     ('#3e2c1e', '#7a5a38', '#1e140c', '#c8a060'),
}


def button(base, hi, lo, glow, hover):
    img = new(32, 12)
    rect(img, 0, 0, 32, 12, S.outline)
    rect(img, 1, 1, 31, 11, base)
    rect(img, 1, 1, 31, 2, glow if hover else hi)
    rect(img, 1, 1, 2, 11, glow if hover else hi)
    rect(img, 1, 10, 31, 11, lo)
    rect(img, 30, 1, 31, 11, lo)
    if hover:
        for x in range(2, 30):
            if noise(x, 3, 1) < 3:
                img.putpixel((x, 3), hexc(hi))
    return img


for name, (base, hi, lo, glow) in BUTTONS.items():
    save('button_' + name, button(base, hi, lo, glow, False), 3)
    save('button_' + name + '_hover', button(base, hi, lo, glow, True), 3)
save('button_selected', button('#9a6a30', '#ffe08a', '#4a2c10', '#fff0b0', True), 3)
save('button_disabled', button('#34302c', '#4a4440', '#1e1b19', '#4a4440', False), 3)

# Livro: pergaminho com capa de couro e cantoneiras de latão.
img = new(32, 32)
rect(img, 0, 0, 32, 32, '#1e120a'); rect(img, 1, 1, 31, 31, '#5a3820'); rect(img, 2, 2, 30, 30, '#b8843b')
rect(img, 3, 3, 29, 29, '#6e4a2a')
for y in range(4, 28):
    for x in range(4, 28):
        n = noise(x, y, 4)
        img.putpixel((x, y), hexc('#efe3c6' if n < 3 else '#dccca6' if n > 13 else '#e8dbbb'))
for cx, cy, dx, dy in ((2, 2, 1, 1), (29, 2, -1, 1), (2, 29, 1, -1), (29, 29, -1, -1)):
    for i in range(5):
        img.putpixel((cx + i * dx, cy), hexc('#f0cd7a')); img.putpixel((cx, cy + i * dy), hexc('#f0cd7a'))
save('book', img, 6)
print('sprites gerados em', OUT)
