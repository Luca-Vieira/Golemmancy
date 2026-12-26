"""Folha de comparação de ícones: python art/tools/icons.py saída.png pastaA pastaB nome1 nome2 ...
Linha de cima = pasta A, linha de baixo = pasta B; cada ícone ampliado 8x e também em tamanho real."""
import sys, os
from PIL import Image
out, a, b, names = sys.argv[1], sys.argv[2], sys.argv[3], sys.argv[4:]
Z = 8
sheet = Image.new('RGBA', (len(names) * (16 * Z + 40), 2 * (16 * Z + 12)), (139, 139, 139, 255))
for r, folder in enumerate((a, b)):
    for i, n in enumerate(names):
        im = Image.open(os.path.join(folder, n + '.png')).convert('RGBA')
        x, y = i * (16 * Z + 40) + 4, r * (16 * Z + 12) + 6
        sheet.alpha_composite(im.resize((16 * Z, 16 * Z), Image.NEAREST), (x, y))
        sheet.alpha_composite(im.resize((32, 32), Image.NEAREST), (x + 16 * Z + 4, y + 16 * Z - 32))
sheet.save(out)
