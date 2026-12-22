"""Motor mínimo de pixel art para las mascotas de AoiMelody.

Las piezas se rasterizan de atrás hacia delante en un lienzo de 96×96. Cada pieza tiene
un material con tres tonos (luz, base, sombra) y un color de línea interior. Al final se
añade un contorno exterior de 1 px. Solo hay alfa 0 o 255.
"""
import math

from PIL import Image

F = 96
GROUND = 87.0   # la fila 87 es el contorno de los pies (8 px de margen inferior)
CX = 48.0       # centro entre las columnas 47 y 48


# ---------------------------------------------------------------- formas

def ell(cx, cy, rx, ry):
    return lambda x, y: ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.0


def seg_dist(px, py, ax, ay, bx, by):
    vx, vy = bx - ax, by - ay
    L = vx * vx + vy * vy
    t = 0.0 if L == 0 else max(0.0, min(1.0, ((px - ax) * vx + (py - ay) * vy) / L))
    return math.hypot(px - (ax + vx * t), py - (ay + vy * t)), t


def cap(ax, ay, bx, by, r):
    return lambda x, y: seg_dist(x, y, ax, ay, bx, by)[0] <= r


def poly(pts):
    def inside(x, y):
        c = False
        n = len(pts)
        for i in range(n):
            x1, y1 = pts[i]
            x2, y2 = pts[(i + 1) % n]
            if (y1 > y) != (y2 > y) and x < (x2 - x1) * (y - y1) / (y2 - y1) + x1:
                c = not c
        return c
    return inside


def bezier(p0, p1, p2, p3, n=36):
    out = []
    for i in range(n + 1):
        t = i / n
        a = (1 - t) ** 3; b = 3 * (1 - t) ** 2 * t; c = 3 * (1 - t) * t * t; d = t ** 3
        out.append((a * p0[0] + b * p1[0] + c * p2[0] + d * p3[0],
                    a * p0[1] + b * p1[1] + c * p2[1] + d * p3[1]))
    return out


def tube(pts, radius):
    """Tubo a lo largo de una polilínea; radius(t) con t de 0 a 1."""
    n = len(pts) - 1
    xs = [p[0] for p in pts]; ys = [p[1] for p in pts]
    rmax = max(radius(i / n) for i in range(n + 1))
    x0, x1, y0, y1 = min(xs) - rmax, max(xs) + rmax, min(ys) - rmax, max(ys) + rmax

    def inside(x, y):
        if x < x0 or x > x1 or y < y0 or y > y1:
            return False
        for i in range(n):
            d, t = seg_dist(x, y, *pts[i], *pts[i + 1])
            if d <= radius((i + t) / n):
                return True
        return False
    return inside


def union(*fs):
    return lambda x, y: any(f(x, y) for f in fs)


def minus(a, b):
    return lambda x, y: a(x, y) and not b(x, y)


def rot(p, o, deg):
    a = math.radians(deg)
    dx, dy = p[0] - o[0], p[1] - o[1]
    return (o[0] + dx * math.cos(a) - dy * math.sin(a), o[1] + dx * math.sin(a) + dy * math.cos(a))


# ---------------------------------------------------------------- lienzo

class Part:
    def __init__(self, inside, mat, light, line=False):
        self.inside, self.mat, self.light, self.line = inside, mat, light, line


class Canvas:
    """mats: nombre -> (luz, base, sombra, línea interior), nombres de color de `colors`."""

    def __init__(self, colors, mats, outline='ol'):
        self.colors, self.mats, self.ol = colors, mats, outline
        self.owner = [[-1] * F for _ in range(F)]
        self.col = [[None] * F for _ in range(F)]
        self.parts = []

    def tone(self, mat, x, y, light):
        if mat not in self.mats:
            return mat
        hl, base, sh, _ = self.mats[mat]
        cx, cy, rx, ry = light
        nx, ny = (x - cx) / rx, (y - cy) / ry
        d = nx * 0.5 + ny * 0.86
        if d < -0.55 and nx < 0.15:
            return hl
        return sh if d > 0.42 else base

    def add(self, part):
        idx = len(self.parts)
        self.parts.append(part)
        for y in range(F):
            for x in range(F):
                if part.inside(x + 0.5, y + 0.5):
                    self.owner[y][x] = idx
                    self.col[y][x] = self.tone(part.mat, x + 0.5, y + 0.5, part.light)
        return idx

    def paint(self, inside, mat, light, only=None):
        """Pinta encima de lo ya dibujado (marcas, máscara de la cara) sin cambiar el dueño."""
        for y in range(F):
            for x in range(F):
                o = self.owner[y][x]
                if o >= 0 and (only is None or o in only) and inside(x + 0.5, y + 0.5):
                    self.col[y][x] = self.tone(mat, x + 0.5, y + 0.5, light)

    def lines(self):
        out = []
        for y in range(F):
            for x in range(F):
                p = self.owner[y][x]
                if p < 0 or not self.parts[p].line:
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    q = self.owner[y + dy][x + dx] if 0 <= x + dx < F and 0 <= y + dy < F else -1
                    if 0 <= q < p:
                        out.append((x, y))
                        break
        for x, y in out:
            m = self.parts[self.owner[y][x]].mat
            self.col[y][x] = self.mats[m][3] if m in self.mats else self.ol

    def put(self, x, y, c):
        x, y = int(math.floor(x)), int(math.floor(y))
        if 0 <= x < F and 0 <= y < F and self.col[y][x] is not None:
            self.col[y][x] = c

    def outline(self):
        add = []
        for y in range(F):
            for x in range(F):
                if self.col[y][x] is not None:
                    continue
                for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
                    if 0 <= x + dx < F and 0 <= y + dy < F and self.col[y + dy][x + dx] is not None:
                        add.append((x, y))
                        break
        for x, y in add:
            self.col[y][x] = self.ol

    def image(self):
        im = Image.new('RGBA', (F, F), (0, 0, 0, 0))
        px = im.load()
        for y in range(F):
            for x in range(F):
                c = self.col[y][x]
                if c is not None:
                    px[x, y] = self.colors[c] + (255,)
        return im


def sheet(frames):
    rows = (len(frames) + 7) // 8
    im = Image.new('RGBA', (F * 8, F * rows), (0, 0, 0, 0))
    for i, fr in enumerate(frames):
        im.paste(fr, ((i % 8) * F, (i // 8) * F))
    return im
