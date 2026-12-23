"""Genera los iconos de AoiMelody y las imágenes del instalador a partir del dibujo original.

    python tools/marca/generar.py

- composeApp/icons/aoimelody.ico            escritorio, menú Inicio e instalador (un dibujo por tamaño)
- composeApp/src/desktopMain/resources/icono/N.png   ventana, barra de tareas y bandeja
- composeApp/asistente/*.bmp               asistente de instalación

Windows elige el tamaño exacto que necesita. Si falta, encoge otro y sale borroso: por eso van todos.
"""
import io, math, os, re, struct
from PIL import Image, ImageDraw, ImageFont

RAIZ = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
PAPEL, NOCHE, AOI = (243, 246, 255), (10, 15, 44), (3, 169, 244)
KANJI = ('M111.96 93.26 85.06 94.79 84.09 85.08 112.38 83.42 112.65 76.90 77.99 78.71 77.30 68.86 113.21 66.92 113.76 55.00 '
         '124.57 55.42 124.16 66.37 159.65 64.43 160.34 74.41 123.74 76.35 123.60 82.73 153.00 81.06 153.83 90.77 123.19 92.57 '
         '122.91 99.36 177.81 96.31 178.50 106.02 111.13 109.90 111.96 93.26ZM61.50 102.83 107.52 100.20 107.11 110.04 62.19 112.67 '
         '61.50 102.83ZM125.55 163.14 143.57 164.25 143.15 154.26 101.98 157.31 101.01 148.86 142.74 145.81 142.46 139.57 103.09 142.76 '
         '102.12 134.30 142.18 131.11 141.90 124.73 103.36 128.20 102.12 118.91 152.58 114.20 155.21 177.00 124.44 171.45 '
         '125.55 163.14ZM86.87 114.47 98.37 115.45 93.80 176.72 82.15 175.75 86.87 114.47Z')
# Escalas de Windows del 100 al 300 % para los iconos de 16, 24, 32 y 48
TAMANOS = [16, 20, 24, 28, 30, 32, 36, 40, 48, 60, 64, 72, 80, 96, 128, 256]


def simbolo(d, x, y, k, tinta, grosor):
    """Auriculares con 青. Coordenadas del isotipo (240×240) colocadas en (x, y) a escala k."""
    p = lambda px, py: (x + px * k, y + py * k)
    r, w = 94.7, grosor
    cx, cy = 120, 120
    # La diadema baja hasta 28,5 unidades por debajo del centro
    a = math.degrees(math.asin(28.5 / r))
    d.arc([*p(cx - r - w / 2, cy - r - w / 2), *p(cx + r + w / 2, cy + r + w / 2)], 180 - a, 360 + a, fill=tinta, width=round(w * k))
    for espejo in (False, True):
        for bx, by, bw, bh, br in ((17, 128, 30, 64, 10), (50, 138, 9, 44, 4)):
            pts, t = [], math.radians(-12)
            for ex, ey, a0 in ((bx + bw - br, by + br, -90), (bx + bw - br, by + bh - br, 0), (bx + br, by + bh - br, 90), (bx + br, by + br, 180)):
                for g in range(0, 91, 6):
                    qx, qy = ex + br * math.cos(math.radians(a0 + g)) - 34, ey + br * math.sin(math.radians(a0 + g)) - 160
                    qx, qy = 34 + qx * math.cos(t) - qy * math.sin(t), 160 + qx * math.sin(t) + qy * math.cos(t)
                    pts.append(p(240 - qx if espejo else qx, qy))
            d.polygon(pts, fill=tinta)
    for trazo in KANJI.split('Z'):
        n = [float(v) for v in re.findall(r'[\d.]+', trazo)]
        if n: d.polygon([p(n[i], n[i + 1]) for i in range(0, len(n), 2)], fill=AOI)


def icono(n):
    """Icono de n píxeles. En pequeño el símbolo ocupa casi todo el cuadro: con el margen normal no se distingue."""
    s = max(4, 2048 // n)
    N = n * s
    img = Image.new('RGBA', (N, N), PAPEL + (0,))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, N - 1, N - 1], N * (0.25 if n >= 64 else 0.22), fill=PAPEL)
    ancho = 0.92 if n <= 24 else 0.84 if n <= 40 else 0.76 if n <= 60 else 0.70 if n < 96 else 0.62
    k = N * ancho / 212
    # Centro visual del símbolo: x 120, y 106. En grande va algo más arriba, como en el dibujo original
    simbolo(d, N / 2 - 120 * k, N * (0.5 if n < 96 else 0.475) - 106 * k, k, NOCHE, 18 if n <= 40 else 22)
    return img.resize((n, n), Image.LANCZOS)


def bmp_ico(img):
    """Entrada de mapa de bits de 32 bits: la entienden todos los programas, no solo los que leen PNG."""
    n = img.width
    px = img.transpose(Image.FLIP_TOP_BOTTOM).tobytes('raw', 'BGRA')
    fila = (n + 31) // 32 * 4
    return struct.pack('<IiiHHIIiiII', 40, n, n * 2, 1, 32, 0, len(px) + fila * n, 0, 0, 0, 0) + px + bytes(fila * n)


def guardar_ico(ruta, imgs):
    datos = []
    for i in imgs:
        if i.width < 256: datos.append(bmp_ico(i))
        else:
            b = io.BytesIO(); i.save(b, 'PNG', optimize=True); datos.append(b.getvalue())
    pos = 6 + 16 * len(imgs)
    with open(ruta, 'wb') as f:
        f.write(struct.pack('<HHH', 0, 1, len(imgs)))
        for i, dat in zip(imgs, datos):
            f.write(struct.pack('<BBBBHHII', i.width % 256, i.width % 256, 0, 0, 1, 32, len(dat), pos)); pos += len(dat)
        for dat in datos: f.write(dat)


def rotulo(d, x, y, alto, aoi, tinta):
    """«AoiMelody» centrado en x."""
    f = ImageFont.truetype(os.path.join(RAIZ, 'aoimelody-design-system/fonts/Dancing_Script/static/DancingScript-Bold.ttf'), round(alto))
    a, m = d.textlength('Aoi', f), d.textlength('Melody', f)
    d.text((x - (a + m) / 2, y), 'Aoi', aoi, f); d.text((x - (a + m) / 2 + a, y), 'Melody', tinta, f)


def olas(img, w, h, s):
    """Manchas suaves de acuarela, como el fondo de la app."""
    for base, amp, fase, color, alfa in ((0.70, 16, 0.4, (31, 200, 227), 34), (0.79, 13, 2.2, (61, 139, 242), 52), (0.89, 9, 4.0, AOI, 66)):
        capa = Image.new('RGBA', img.size, color + (0,))
        ImageDraw.Draw(capa).polygon([(0, h * s)] + [(x * s, (h * base + amp * math.sin(x / 34 + fase)) * s) for x in range(w + 1)] + [(w * s, h * s)], fill=color + (alfa,))
        img.alpha_composite(capa)


ESCALA = 2  # el asistente se agranda en pantallas al 125-200 %: con el doble de píxeles sigue nítido


def bienvenida():
    """Primera y última página (493×312): panel de marca a la izquierda; el texto del asistente va sobre el blanco."""
    s, panel = ESCALA * 3, 164
    img = Image.new('RGBA', (493 * s, 312 * s), (255, 255, 255, 255))
    lado = Image.new('RGBA', (panel * s, 312 * s), NOCHE + (255,))
    olas(lado, panel, 312, s)
    d = ImageDraw.Draw(lado)
    k = 104 * s / 212
    simbolo(d, panel * s / 2 - 120 * k, 112 * s - 106 * k, k, PAPEL, 11)
    rotulo(d, panel * s / 2, 172 * s, 31 * s, AOI, PAPEL)
    img.paste(lado, (0, 0))
    return img.convert('RGB').resize((493 * ESCALA, 312 * ESCALA), Image.LANCZOS)


def cabecera():
    """Franja superior de las demás páginas (493×58): el título va a la izquierda."""
    s = ESCALA * 3
    img = Image.new('RGBA', (493 * s, 58 * s), (255, 255, 255, 255))
    k = 46 * s / 212
    simbolo(ImageDraw.Draw(img), (493 - 36) * s - 120 * k, 29 * s - 106 * k, k, NOCHE, 14)
    return img.convert('RGB').resize((493 * ESCALA, 58 * ESCALA), Image.LANCZOS)


if __name__ == '__main__':
    imgs = {n: icono(n) for n in TAMANOS}
    guardar_ico(os.path.join(RAIZ, 'composeApp/icons/aoimelody.ico'), list(imgs.values()))
    res = os.path.join(RAIZ, 'composeApp/src/desktopMain/resources/icono'); os.makedirs(res, exist_ok=True)
    for n in (16, 20, 24, 28, 32, 40, 48, 64, 128, 256): imgs[n].save(os.path.join(res, f'{n}.png'), optimize=True)
    ins = os.path.join(RAIZ, 'composeApp/asistente'); os.makedirs(ins, exist_ok=True)
    bienvenida().save(os.path.join(ins, 'bienvenida.bmp')); cabecera().save(os.path.join(ins, 'cabecera.bmp'))
