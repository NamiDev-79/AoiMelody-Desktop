"""Lienzo de pixel art para logros, rangos y accesorios de AoiMelody.

Los dibujos se describen en una cuadrícula de 32 unidades (el motivo ocupa de 2 a 30) y se rasterizan
a cualquier tamaño. Como en las mascotas: luz desde arriba a la izquierda, 3-4 tonos por material,
contorno oscuro de 1 px y solo alfa 0 o 255.
"""
import math

import numpy as np
from PIL import Image

# material: contorno, sombra, base, luz, brillo
R = {
    'red':    ('4a0f1c', 'a81f35', 'e23b46', 'ff7a6e', 'ffd2c4'),
    'pink':   ('5a1740', 'c74382', 'f573a8', 'ffa9c9', 'ffe6ee'),
    'sakura': ('6b2349', 'e07ba6', 'ffb3cf', 'ffd9e6', 'ffffff'),
    'orange': ('4d1d0c', 'c2501c', 'ee7828', 'ffac54', 'ffe0a8'),
    'gold':   ('4f2a08', 'c17a14', 'f5b52a', 'ffdc62', 'fff6c4'),
    'green':  ('0f3325', '237a48', '45b25c', '8adb74', 'd9f7b0'),
    'teal':   ('0c3038', '125654', '1c8c86', '3cc4b0', 'b4f4e0'),
    'blue':   ('10204f', '2456b8', '3a8cee', '7cc4ff', 'd8f2ff'),
    'navy':   ('0c1030', '1c2456', '2e3b84', '4c62b8', '9cb4f4'),
    'purple': ('2a1250', '6233a8', '9058dc', 'bd90ff', 'ecdcff'),
    'silver': ('262c44', '7c88a8', 'b4c0d8', 'dfe8f6', 'ffffff'),
    'white':  ('3a3450', 'c4c2dc', 'eeeef8', 'ffffff', 'ffffff'),
    'cream':  ('4a2c1c', 'd4a878', 'f6dcb0', 'fff2d4', 'ffffff'),
    'brown':  ('2e160c', '6e3a1c', 'a05c2c', 'cc8a4c', 'f0c080'),
    'ink':    ('0e0c1c', '1e1c34', '343254', '54527c', '9a9cc8'),
}


def rgb(h):
    return tuple(int(h[i:i + 2], 16) for i in (0, 2, 4))


# ---------------------------------------------------------------- formas (funciones de X, Y)

def ell(cx, cy, rx, ry=None):
    ry = rx if ry is None else ry
    return lambda x, y: ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1


def rect(x0, y0, x1, y1, r=0):
    if r == 0:
        return lambda x, y: (x >= x0) & (x <= x1) & (y >= y0) & (y <= y1)

    def f(x, y):
        dx = np.maximum(np.maximum(x0 + r - x, x - (x1 - r)), 0)
        dy = np.maximum(np.maximum(y0 + r - y, y - (y1 - r)), 0)
        return dx * dx + dy * dy <= r * r
    return f


def poly(*pts):
    def f(x, y):
        c = np.zeros(x.shape, bool)
        for (x1, y1), (x2, y2) in zip(pts, pts[1:] + pts[:1]):
            if y1 == y2:
                continue
            c ^= ((y1 > y) != (y2 > y)) & (x < (x2 - x1) * (y - y1) / (y2 - y1) + x1)
        return c
    return f


def line(w, *pts):
    """Trazo de grosor [w] que pasa por los puntos."""
    def f(x, y):
        m = np.zeros(x.shape, bool)
        for (ax, ay), (bx, by) in zip(pts, pts[1:]):
            vx, vy = bx - ax, by - ay
            t = np.clip(((x - ax) * vx + (y - ay) * vy) / (vx * vx + vy * vy + 1e-9), 0, 1)
            m |= (x - ax - vx * t) ** 2 + (y - ay - vy * t) ** 2 <= w * w / 4
        return m
    return f


def polar(cx, cy, r, deg):
    return cx + r * math.cos(math.radians(deg)), cy + r * math.sin(math.radians(deg))


def arc(cx, cy, r, w, a0, a1):
    """Arco de grosor [w] entre dos ángulos (grados; 0 = derecha, sentido horario)."""
    n = max(4, int(abs(a1 - a0) / 8))
    return line(w, *[polar(cx, cy, r, a0 + (a1 - a0) * i / n) for i in range(n + 1)])


def star(cx, cy, r, k=0.45, n=5, a=-90.0):
    return poly(*[polar(cx, cy, r if i % 2 == 0 else r * k, a + i * 180 / n) for i in range(2 * n)])


def spark(cx, cy, r):
    return star(cx, cy, r, 0.26, 4)


def heart(cx, cy, s):
    return U(ell(cx - .47 * s, cy - .3 * s, .53 * s), ell(cx + .47 * s, cy - .3 * s, .53 * s),
             poly((cx - .94 * s, cy - .06 * s), (cx - .4 * s, cy - .3 * s), (cx + .4 * s, cy - .3 * s), (cx + .94 * s, cy - .06 * s), (cx, cy + .96 * s)))


def U(*fs):
    return lambda x, y: np.logical_or.reduce([f(x, y) for f in fs])


def I(*fs):
    return lambda x, y: np.logical_and.reduce([f(x, y) for f in fs])


def D(a, *bs):
    return lambda x, y: a(x, y) & ~U(*bs)(x, y)


def rot(f, deg, cx=16, cy=16):
    c, s = math.cos(math.radians(-deg)), math.sin(math.radians(-deg))
    return lambda x, y: f(cx + (x - cx) * c - (y - cy) * s, cy + (x - cx) * s + (y - cy) * c)


# ---------------------------------------------------------------- lienzo

def shift(m, dx, dy):
    """Valor de la máscara en el vecino (dx, dy)."""
    out = np.zeros_like(m)
    h, w = m.shape
    out[max(0, -dy):h - max(0, dy), max(0, -dx):w - max(0, dx)] = m[max(0, dy):h + min(0, dy), max(0, dx):w + min(0, dx)]
    return out


class Sprite:
    def __init__(self, n=32):
        self.n = n
        self.k = (n - 2) / 28
        self.rgb = np.zeros((n, n, 3), np.uint8)
        self.ol = np.zeros((n, n, 3), np.uint8)
        self.on = np.zeros((n, n), bool)
        self.big = n >= 26

    def mask(self, f):
        """Cobertura mayoritaria de cada píxel (4×4 muestras): contornos limpios, sin dientes sueltos."""
        s = 4
        g = (np.arange(self.n * s) + 0.5) / s
        X, Y = np.meshgrid((g - 1) / self.k + 2, (g - 1) / self.k + 2)
        return f(X, Y).reshape(self.n, s, self.n, s).mean((1, 3)) >= 0.5

    def add(self, f, mat, shade='bevel', edge=False, tone=None, inside=False, depth=None):
        """Pinta una pieza. shade: bevel | ball | flat. edge: línea oscura donde pisa a otra pieza."""
        m = self.mask(f)
        if inside:
            m &= self.on
        if not m.any():
            return self
        c = [np.array(rgb(h), np.uint8) for h in R[mat]]
        if edge:
            grown = m | shift(m, 1, 0) | shift(m, -1, 0) | shift(m, 0, 1) | shift(m, 0, -1)
            self.rgb[grown & self.on & ~m] = c[0]
        if tone is not None:
            self.rgb[m] = c[tone]
        else:
            self.rgb[m] = c[2]
            if shade == 'bevel':
                d = depth or (2 if self.n >= 26 else 1)
                self.rgb[m & ~(shift(m, d, d) & shift(m, 0, d))] = c[1]
                self.rgb[m & ~(shift(m, -1, -1) & shift(m, 0, -1))] = c[3]
            elif shade == 'ball':
                ys, xs = np.nonzero(m)
                cx, cy = (xs.min() + xs.max()) / 2, (ys.min() + ys.max()) / 2
                rx, ry = max(1, (xs.max() - xs.min() + 1) / 2), max(1, (ys.max() - ys.min() + 1) / 2)
                yy, xx = np.mgrid[0:self.n, 0:self.n]
                nx, ny = (xx - cx) / rx, (yy - cy) / ry
                self.rgb[m & (nx * 0.55 + ny * 0.83 > 0.4)] = c[1]
                self.rgb[m & ((nx + 0.36) ** 2 + (ny + 0.42) ** 2 < 0.2)] = c[3]
        self.ol[m] = c[0]
        self.on |= m
        return self

    def px(self, mat, tone, *pts):
        """Píxeles sueltos (en unidades) sobre lo ya pintado."""
        for x, y in pts:
            i, j = int((x - 2) * self.k + 1), int((y - 2) * self.k + 1)
            if 0 <= i < self.n and 0 <= j < self.n and self.on[j, i]:
                self.rgb[j, i] = rgb(R[mat][tone])
        return self

    def rows(self, x, y, rows, mat, tone):
        """Mapa de bits de texto colocado en píxeles."""
        for j, r in enumerate(rows):
            for i, ch in enumerate(r):
                if ch == '#':
                    self.rgb[y + j, x + i] = rgb(R[mat][tone])
        return self

    def image(self):
        n = self.n
        out = np.zeros((n, n, 4), np.uint8)
        out[self.on, :3] = self.rgb[self.on]
        out[self.on, 3] = 255
        for dx, dy in ((0, 1), (0, -1), (1, 0), (-1, 0)):
            e = ~self.on & (out[..., 3] == 0) & shift(self.on, dx, dy)
            out[e, :3] = np.roll(self.ol, (-dy, -dx), (0, 1))[e]
            out[e, 3] = 255
        return Image.fromarray(out, 'RGBA')
