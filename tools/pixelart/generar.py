"""Genera los PNG de `pixelart/` (logros, rangos y accesorios).

Uso: python tools/pixelart/generar.py [hoja.png]   (con la hoja se revisan todos juntos, ampliados)
"""
import sys
from pathlib import Path

from PIL import Image

from accesorios import ACCESSORIES, RANKS
from lienzo import Sprite
from logros import ACHIEVEMENTS

OUT = Path(__file__).resolve().parents[2] / 'composeApp/src/desktopMain/resources/pixelart'


def draw(fn, n=32):
    s = Sprite(n)
    fn(s)
    return s.image()


jobs = [('achievement', k, draw(f)) for k, f in ACHIEVEMENTS.items()]
jobs += [('rank', str(k), draw(f)) for k, f in RANKS.items()]
jobs += [('accessory', k, draw(f, n)) for k, (f, n) in ACCESSORIES.items()]
jobs += [('icon', k, draw(f)) for k, (f, _) in ACCESSORIES.items()]   # el mismo accesorio a 32 px, para el catálogo y los avisos
for kind, name, im in jobs:
    (OUT / kind).mkdir(parents=True, exist_ok=True)
    im.save(OUT / kind / f'{name}.png', optimize=True)
print(len(jobs), 'dibujos')

if len(sys.argv) > 1:
    z, cols, cell = 4, 12, 32 * 4 + 12
    small = [im for kind, _, im in jobs if im.width <= 32 and kind != 'icon']
    big = [im for _, _, im in jobs if im.width > 32]
    rows = (len(small) + cols - 1) // cols
    sheet = Image.new('RGBA', (cols * cell, rows * cell + 84 * z), '#dfe6f5')
    for i, im in enumerate(small):
        im = im.resize((im.width * z, im.height * z), 0)
        sheet.paste(im, ((i % cols) * cell + 6, (i // cols) * cell + 6), im)
    x = 6
    for im in big:
        im = im.resize((im.width * z, im.height * z), 0)
        sheet.paste(im, (x, rows * cell), im)
        x += im.width + 12
    sheet.save(sys.argv[1])
