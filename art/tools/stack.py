"""Junta várias imagens numa coluna: python art/tools/stack.py saída.png a.png b.png ..."""
import sys
from PIL import Image
ims = [Image.open(f) for f in sys.argv[2:]]
out = Image.new('RGBA', (max(i.width for i in ims), sum(i.height for i in ims)))
y = 0
for i in ims:
    out.paste(i, (0, y)); y += i.height
out.save(sys.argv[1])
