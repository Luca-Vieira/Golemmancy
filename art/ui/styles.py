"""
Dois estilos de tela propostos ao autor. Cada estilo sabe desenhar: painel, faixa de título,
slot, slot de destaque, seta de progresso, tanque e botão.
"""
from uikit import rect, hexc, noise, font


class Style:
    def __init__(self, **kw):
        self.__dict__.update(kw)

    # Placa com textura leve (metal escovado ou papel), moldura e rebites.
    def panel(self, img, x, y, w, h):
        rect(img, x, y, x + w, y + h, self.outline)
        rect(img, x + 1, y + 1, x + w - 1, y + h - 1, self.frame)
        rect(img, x + 1, y + 1, x + w - 1, y + 2, self.frame_hi)
        rect(img, x + 1, y + 1, x + 2, y + h - 1, self.frame_hi)
        rect(img, x + 1, y + h - 2, x + w - 1, y + h - 1, self.frame_lo)
        rect(img, x + w - 2, y + 1, x + w - 1, y + h - 1, self.frame_lo)
        rect(img, x + 3, y + 3, x + w - 3, y + h - 3, self.bevel)
        for yy in range(y + 4, y + h - 4):
            for xx in range(x + 4, x + w - 4):
                n = noise(xx // 3, yy, 7)
                c = self.plate_hi if n < 2 else self.plate_lo if n > 13 else self.plate
                img.putpixel((xx, yy), hexc(c))
        for rx, ry in ((x + 1, y + 1), (x + w - 4, y + 1), (x + 1, y + h - 4), (x + w - 4, y + h - 4)):
            self.rivet(img, rx, ry)

    def rivet(self, img, x, y):
        rect(img, x, y, x + 3, y + 3, self.rivet_lo)
        rect(img, x, y, x + 2, y + 2, self.rivet_mid)
        img.putpixel((x, y), hexc(self.rivet_hi))

    def title(self, img, x, y, w, text, status=None, status_color=None):
        # Plaqueta gravada: texto centralizado, status à direita num selo pequeno.
        rect(img, x, y, x + w, y + 13, self.title_edge)
        rect(img, x + 1, y + 1, x + w - 1, y + 12, self.title_bg)
        rect(img, x + 1, y + 1, x + w - 1, y + 2, self.title_hi)
        f = font()
        f.draw(img, text, x + 5, y + 3, self.title_text, shadow=self.title_shadow)
        if status:
            sw = f.width(status) + 6
            sx = x + w - sw - 3
            rect(img, sx, y + 2, sx + sw, y + 11, self.badge_bg)
            rect(img, sx, y + 2, sx + 1, y + 11, status_color)
            f.draw(img, status, sx + 4, y + 3, status_color)

    def slot(self, img, x, y, gold=False):
        rect(img, x, y, x + 18, y + 18, self.slot_lo)
        rect(img, x + 1, y + 1, x + 18, y + 18, self.slot_hi)
        rect(img, x + 1, y + 1, x + 17, y + 17, self.slot_bg)
        if gold:
            for i in range(18):
                for (px, py) in ((x + i, y), (x + i, y + 17), (x, y + i), (x + 17, y + i)):
                    img.putpixel((px, py), hexc(self.accent))

    def label(self, img, text, x, y, muted=False):
        font().draw(img, text, x, y, self.text_muted if muted else self.text)

    def arrow(self, img, x, y, progress):
        # Seta grossa 22x15 (haste + ponta), contorno de latão e miolo que enche da esquerda para a direita.
        inside = set()
        for j in range(15):
            for i in range(22):
                shaft = 4 <= j <= 10 and i <= 13
                head = i >= 13 and abs(j - 7) <= (21 - i)
                if shaft or head:
                    inside.add((i, j))
        fill_to = int(22 * progress)
        for (i, j) in inside:
            edge = any((i + di, j + dj) not in inside for di, dj in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            c = self.arrow_edge if edge else (self.arrow_fill if i < fill_to else self.arrow_empty)
            img.putpixel((x + i, y + j), hexc(c))

    def tank(self, img, x, y, w, h, ratio, liquid, liquid_hi):
        rect(img, x, y, x + w, y + h, self.slot_lo)
        rect(img, x + 1, y + 1, x + w, y + h, self.slot_hi)
        rect(img, x + 1, y + 1, x + w - 1, y + h - 1, self.slot_bg)
        top = y + h - 1 - int((h - 2) * ratio)
        rect(img, x + 1, top, x + w - 1, y + h - 1, liquid)
        rect(img, x + 1, top, x + w - 1, top + 1, liquid_hi)
        for k in range(1, 4):
            my = y + h * k // 4
            rect(img, x + 1, my, x + 4, my + 1, self.accent)
        rect(img, x + w - 4, y + 2, x + w - 3, y + h - 2, '#ffffff', ) if False else None

    def button(self, img, x, y, w, text):
        rect(img, x, y, x + w, y + 12, self.outline)
        rect(img, x + 1, y + 1, x + w - 1, y + 11, self.button_bg)
        rect(img, x + 1, y + 1, x + w - 1, y + 2, self.button_hi)
        rect(img, x + 1, y + 10, x + w - 1, y + 11, self.button_lo)
        f = font()
        f.draw(img, text, x + (w - f.width(text)) // 2 + 1, y + 2, self.button_text)


IRON = Style(
    name='A — Ferro escuro e latão',
    outline='#120c08', frame='#b8843b', frame_hi='#f0cd7a', frame_lo='#6e4a22', bevel='#1a1411',
    plate='#3b3733', plate_hi='#423e39', plate_lo='#35312d',
    rivet_lo='#5a3a18', rivet_mid='#c99a4a', rivet_hi='#ffe7a6',
    title_edge='#120c08', title_bg='#5a3c22', title_hi='#7a5634', title_text='#f3d58d', title_shadow=True,
    badge_bg='#2a1f17', accent='#d4a243',
    slot_lo='#141110', slot_hi='#5f574f', slot_bg='#25211e',
    text='#eae0ce', text_muted='#a89a86',
    arrow_edge='#d4a243', arrow_fill='#ffd77a', arrow_empty='#25211e',
    button_bg='#6e4a22', button_hi='#b8843b', button_lo='#3a2612', button_text='#f3d58d',
)

BRASS = Style(
    name='B — Latão claro e cobre',
    outline='#2a1a0e', frame='#b06a3a', frame_hi='#e3a06a', frame_lo='#6e3a1a', bevel='#7a5a3a',
    plate='#cdb68a', plate_hi='#d8c49c', plate_lo='#c2aa7c',
    rivet_lo='#6e3a1a', rivet_mid='#c47a44', rivet_hi='#ffd0a0',
    title_edge='#6e3a1a', title_bg='#8a5a32', title_hi='#a87244', title_text='#fff0cc', title_shadow=True,
    badge_bg='#5a3a20', accent='#8a5a24',
    slot_lo='#5a4630', slot_hi='#f2e4c4', slot_bg='#8b7a60',
    text='#3a2614', text_muted='#6e5638',
    arrow_edge='#6e4a22', arrow_fill='#e8a030', arrow_empty='#a8946e',
    button_bg='#8a5a32', button_hi='#c48a52', button_lo='#4a2a14', button_text='#fff0cc',
)
