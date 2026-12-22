"""Genera la mascota por defecto de AoiMelody: Neiro, gato negro de magia y música.

Dibuja cada frame en pixel art a partir de formas (elipses, cápsulas, polígonos) con
contorno exterior de 1 px, líneas interiores y sombreado de 3 tonos con luz desde
arriba a la izquierda. Escribe mascota.json y una hoja PNG de 8 columnas por etapa.

Uso:  python -I gen_neiro.py <carpeta_salida> [--preview <carpeta_previas>]
"""
import json
import math
import os
import sys

from PIL import Image

F = 96
GROUND = 87.0          # la fila 87 es el contorno de los pies (8 px de margen inferior)
CX = 48.0              # centro entre las columnas 47 y 48

C = {
    'ol': (14, 13, 26),
    'f_hl': (86, 86, 120), 'f': (54, 54, 78), 'f_sh': (36, 36, 56), 'f_dk': (25, 24, 40),
    'f_lt': (132, 136, 178),
    'b_hl': (164, 232, 255), 'b': (60, 156, 244), 'b_sh': (32, 96, 210), 'b_dk': (24, 60, 150),
    'w': (244, 246, 255),
    'pupil': (14, 20, 46),
}

STAGES = {
    'cria': dict(
        nombre='Cría', nivel=1,
        head=(12.5, 10.5), neck=1.15, ear_h=7.5, ear_w=0.62,
        eye=(3.2, 4.2), eye_dx=0.43, eye_dy=0.18,
        body=(7.5, 8.0), leg_r=2.0, leg_dx=3.6, haunch=(5.0, 5.0),
        tail=(0.75, 1.7), tuft=2.6, flame=False,
        bands=0, chest=None, eartips=False, brow=False,
    ),
    'aprendiz': dict(
        nombre='Aprendiz', nivel=10,
        head=(14.0, 11.5), neck=1.45, ear_h=9.5, ear_w=0.6,
        eye=(3.4, 4.0), eye_dx=0.42, eye_dy=0.16,
        body=(9.0, 11.0), leg_r=2.3, leg_dx=4.2, haunch=(6.2, 6.5),
        tail=(1.0, 2.0), tuft=3.6, flame=False,
        bands=2, chest='star', eartips=False, brow=False,
    ),
    'arcana': dict(
        nombre='Arcana', nivel=25,
        head=(14.0, 11.5), neck=1.75, ear_h=11.5, ear_w=0.58,
        eye=(3.4, 3.4), eye_dx=0.42, eye_dy=0.14,
        body=(10.0, 14.0), leg_r=2.5, leg_dx=4.6, haunch=(7.0, 7.5),
        tail=(1.25, 2.3), tuft=4.6, flame=True,
        bands=2, chest='note', eartips=True, brow=True,
    ),
}

STAMPS = {
    'star': ["..##..",
             ".####.",
             "######",
             ".####.",
             ".#..#."],
    'note': ["...##.",
             "...#.#",
             "...#..",
             ".###..",
             "####..",
             ".##..."],
}


# ---------------------------------------------------------------- formas

def ell(cx, cy, rx, ry):
    return lambda x, y: ((x - cx) / rx) ** 2 + ((y - cy) / ry) ** 2 <= 1.0


def seg_dist(px, py, ax, ay, bx, by):
    vx, vy = bx - ax, by - ay
    L = vx * vx + vy * vy
    t = 0.0 if L == 0 else max(0.0, min(1.0, ((px - ax) * vx + (py - ay) * vy) / L))
    qx, qy = ax + vx * t, ay + vy * t
    return math.hypot(px - qx, py - qy), t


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


def bezier(p0, p1, p2, p3, n=40):
    out = []
    for i in range(n + 1):
        t = i / n
        a = (1 - t) ** 3; b = 3 * (1 - t) ** 2 * t; c = 3 * (1 - t) * t * t; d = t ** 3
        out.append((a * p0[0] + b * p1[0] + c * p2[0] + d * p3[0],
                    a * p0[1] + b * p1[1] + c * p2[1] + d * p3[1]))
    return out


def tube(pts, r0, r1):
    n = len(pts) - 1

    def inside(x, y):
        for i in range(n):
            d, t = seg_dist(x, y, *pts[i], *pts[i + 1])
            r = r0 + (r1 - r0) * ((i + t) / n)
            if d <= r:
                return True
        return False
    return inside


def union(*fs):
    return lambda x, y: any(f(x, y) for f in fs)


def rot(p, o, deg):
    a = math.radians(deg)
    dx, dy = p[0] - o[0], p[1] - o[1]
    return (o[0] + dx * math.cos(a) - dy * math.sin(a), o[1] + dx * math.sin(a) + dy * math.cos(a))


# ---------------------------------------------------------------- lienzo

class Part:
    def __init__(self, inside, mat, light, line=False):
        self.inside, self.mat, self.light, self.line = inside, mat, light, line


def shade(mat, x, y, light):
    cx, cy, rx, ry = light
    nx, ny = (x - cx) / rx, (y - cy) / ry
    d = nx * 0.5 + ny * 0.86
    if mat == 'fur':
        if d < -0.62 and nx < 0.1:
            return 'f_hl'
        return 'f_sh' if d > 0.42 else 'f'
    if mat == 'blue':
        if d < -0.25:
            return 'b_hl'
        return 'b_sh' if d > 0.45 else 'b'
    return mat


class Canvas:
    def __init__(self):
        self.owner = [[-1] * F for _ in range(F)]
        self.col = [[None] * F for _ in range(F)]
        self.parts = []

    def add(self, part):
        idx = len(self.parts)
        self.parts.append(part)
        for y in range(F):
            for x in range(F):
                if part.inside(x + 0.5, y + 0.5):
                    self.owner[y][x] = idx
                    self.col[y][x] = shade(part.mat, x + 0.5, y + 0.5, part.light)
        return idx

    def lines(self):
        # Línea interior en el borde de una parte delantera que pisa una trasera.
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
            self.col[y][x] = 'f_dk' if self.parts[self.owner[y][x]].mat == 'fur' else 'b_dk'

    def put(self, x, y, c, only_filled=True):
        x, y = int(x), int(y)
        if 0 <= x < F and 0 <= y < F and (not only_filled or self.col[y][x] is not None):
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
            self.col[y][x] = 'ol'

    def image(self):
        im = Image.new('RGBA', (F, F), (0, 0, 0, 0))
        px = im.load()
        for y in range(F):
            for x in range(F):
                c = self.col[y][x]
                if c is not None:
                    px[x, y] = C[c] + (255,)
        return im


# ---------------------------------------------------------------- gato

def ear_poly(hx, hy, rx, ry, side, s, state):
    """Triángulo de la oreja. side -1 izquierda, +1 derecha."""
    base_out = (hx + side * rx * 0.92, hy - ry * 0.28)
    base_in = (hx + side * rx * 0.12, hy - ry * 0.93)
    h = s['ear_h']
    if state == 'down':
        apex = (hx + side * (rx + h * 0.72), hy - ry * 0.32)
        base_in = (hx + side * rx * 0.32, hy - ry * 0.98)
        base_out = (hx + side * rx * 0.92, hy - ry * 0.3)
    elif state == 'relax':
        apex = (hx + side * (rx * 0.95 + h * 0.2), hy - ry * 0.8 - h * 0.6)
    elif state == 'perk':
        apex = (hx + side * rx * 0.72, hy - ry - h * 1.08)
    else:
        apex = (hx + side * rx * 0.8, hy - ry - h * 0.82)
    return [base_out, apex, base_in]


def shrink(pts, k, dy=0.0):
    cx = sum(p[0] for p in pts) / 3
    cy = sum(p[1] for p in pts) / 3
    return [(cx + (p[0] - cx) * k, cy + (p[1] - cy) * k + dy) for p in pts]


def draw_eye(cv, ex, ey, erx, ery, state, look, side):
    ex0, ey0 = ex, ey
    if state in ('open', 'wide', 'sad', 'half'):
        inside = ell(ex0, ey0, erx + (0.3 if state == 'wide' else 0), ery + (0.3 if state == 'wide' else 0))
        pix = [(x, y) for y in range(F) for x in range(F) if inside(x + 0.5, y + 0.5)]
        S = set(pix)
        lx, ly = look
        iris = ell(ex0 + lx, ey0 + 0.6 + ly, erx * 0.78, ery * 0.82)
        pupil = ell(ex0 + lx, ey0 + 0.9 + ly, 0.8, ery * 0.5)
        for x, y in pix:
            cx_, cy_ = x + 0.5, y + 0.5
            c = 'w'
            if iris(cx_, cy_):
                c = 'b_sh' if cy_ < ey0 - ery * 0.25 + ly else 'b'
            if pupil(cx_, cy_):
                c = 'pupil'
            cv.col[y][x] = c
        # borde del ojo: párpado superior grueso
        for x, y in pix:
            edge = any((x + dx, y + dy) not in S for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)))
            if edge:
                cv.col[y][x] = 'ol'
        # brillo
        hx_, hy_ = math.floor(ex0 + lx - erx * 0.5), math.floor(ey0 + ly - ery * 0.2)
        cv.put(hx_, hy_, 'w')
        # párpados
        if state == 'half':
            top = ey0 - 0.2
            for x, y in pix:
                if y + 0.5 < top:
                    cv.col[y][x] = 'f'
                elif y + 0.5 < top + 1:
                    cv.col[y][x] = 'ol'
        if state == 'sad':
            # párpado inclinado: más bajo hacia fuera
            for x, y in pix:
                u = ((x + 0.5) - ex0) * side / erx      # -1 dentro, +1 fuera
                top = ey0 - ery * 0.55 + u * ery * 0.45
                if y + 0.5 < top:
                    cv.col[y][x] = 'f'
                elif y + 0.5 < top + 1.1:
                    cv.col[y][x] = 'ol'
        return
    # ojos cerrados: arco de línea clara
    n = int(round(erx * 2))
    for i in range(n + 1):
        u = (i / n) * 2 - 1
        x = ex0 - erx + i * (2 * erx / n)
        if state == 'happy':
            y = ey0 + 0.6 - (1 - u * u) * 1.8
        else:  # closed / sleep
            y = ey0 + 0.4 + (1 - u * u) * 1.4
        cv.put(math.floor(x), math.floor(y), 'f_lt')


def draw_mouth(cv, nx, ny, state):
    # nx: columna izquierda de la nariz (2 px de ancho)
    x0 = int(nx)
    cv.put(x0, ny, 'b'); cv.put(x0 + 1, ny, 'b')
    cv.put(x0 - 1, ny - 1, 'b_hl'); cv.put(x0, ny - 1, 'b_hl'); cv.put(x0 + 1, ny - 1, 'b'); cv.put(x0 + 2, ny - 1, 'b')
    y = ny + 1
    if state == 'neutral':
        cv.put(x0, y, 'ol'); cv.put(x0 + 1, y, 'ol')
        cv.put(x0 - 1, y + 1, 'ol'); cv.put(x0 + 2, y + 1, 'ol')
    elif state == 'smile':
        cv.put(x0, y, 'ol'); cv.put(x0 + 1, y, 'ol')
        cv.put(x0 - 1, y + 1, 'ol'); cv.put(x0 + 2, y + 1, 'ol')
        cv.put(x0 - 2, y, 'ol'); cv.put(x0 + 3, y, 'ol')
    elif state == 'open':
        for xx in range(x0 - 1, x0 + 3):
            cv.put(xx, y, 'ol')
            cv.put(xx, y + 1, 'ol')
        cv.put(x0, y + 2, 'ol'); cv.put(x0 + 1, y + 2, 'ol')
        cv.put(x0, y + 1, 'b_sh'); cv.put(x0 + 1, y + 1, 'b_sh')
    elif state == 'sad':
        cv.put(x0, y + 1, 'ol'); cv.put(x0 + 1, y + 1, 'ol')
        cv.put(x0 - 1, y + 2, 'ol'); cv.put(x0 + 2, y + 2, 'ol')


def render(stage, dx=0.0, dy=0.0, squash=0.0, hx=0.0, hy=0.0, ears='up', eyes='open',
           look=(0.0, 0.0), mouth='neutral', arms=('down', 'down'), tail=0.0, tail_pose='up',
           loaf=False, breathe=0.0, tuft_glow=False):
    s = STAGES[stage]
    cv = Canvas()
    hrx, hry = s['head']
    brx, bry = s['body']
    G = GROUND + dy

    if loaf:
        return render_loaf(stage, s, breathe)

    bry_ = bry - squash
    brx_ = brx + squash * 0.6
    bcx, bcy = CX + dx, G - bry_
    # cabeza: apoyada sobre el pecho
    hcx = CX + dx + hx
    hcy = G - bry * s['neck'] - hry * 0.95 + hy + squash * 0.8
    tl = s['tail']

    # --- cola (detrás)
    base = (bcx + brx_ * 0.55, G - 2.5 * tl[0])
    k = tl[1]
    if tail_pose == 'down':
        pts = [base, (base[0] + 6 * k, G - 1.2 * tl[0]), (base[0] + 11 * k, G - 1.2 * tl[0]), (base[0] + 12.5 * k, G - 4.5 * k)]
    else:
        pts = [base, (base[0] + 7 * k, base[1]), (base[0] + 10 * k, base[1] - 7 * k), (base[0] + 7.5 * k, base[1] - 13 * k)]
        pts = [pts[0]] + [rot(p, base, tail) for p in pts[1:]]
    curve = bezier(*pts)
    r_tail = 1.15 * tl[0] + 0.5
    cv.add(Part(tube(curve, r_tail + 0.3, r_tail), 'fur', (base[0] + 4, base[1] - 6, 10, 10)))
    tip = curve[-1]
    prev = curve[-6]
    tr = s['tuft'] + (0.5 if tuft_glow else 0.0)
    if s['flame']:
        ang = math.atan2(tip[1] - prev[1], tip[0] - prev[0])
        cxt, cyt = tip[0] + math.cos(ang) * tr * 0.4, tip[1] + math.sin(ang) * tr * 0.4
        point = (cxt + math.cos(ang) * tr * 2.1, cyt + math.sin(ang) * tr * 2.1)
        side1 = (cxt + math.cos(ang + 1.75) * tr * 0.95, cyt + math.sin(ang + 1.75) * tr * 0.95)
        side2 = (cxt + math.cos(ang - 1.75) * tr * 0.95, cyt + math.sin(ang - 1.75) * tr * 0.95)
        shape = union(ell(cxt, cyt, tr, tr), poly([side1, point, side2]))
        cv.add(Part(shape, 'blue', (cxt, cyt, tr * 1.3, tr * 1.3), line=True))
    else:
        ang = math.atan2(tip[1] - prev[1], tip[0] - prev[0])
        cxt, cyt = tip[0] + math.cos(ang) * tr * 0.5, tip[1] + math.sin(ang) * tr * 0.5
        cv.add(Part(ell(cxt, cyt, tr, tr * 1.05), 'blue', (cxt, cyt, tr, tr), line=True))

    # --- cuerpo, muslos
    cv.add(Part(ell(bcx, bcy, brx_, bry_), 'fur', (bcx, bcy, brx_, bry_)))
    hrx_, hry_ = s['haunch']
    for side in (-1, 1):
        hxc = bcx + side * brx_ * 0.62
        cv.add(Part(ell(hxc, G - hry_ + squash * 0.3, hrx_, hry_ - squash * 0.3), 'fur',
                    (hxc - 1, G - hry_, hrx_ * 1.2, hry_ * 1.2), line=True))

    lr = s['leg_r']
    leg_parts = []
    shoulder_y = bcy - bry_ * 0.45

    def legs(raised):
        for side, arm in ((-1, arms[0]), (1, arms[1])):
            if (arm != 'down') != raised:
                continue
            sx = bcx + side * s['leg_dx']
            if arm == 'down':
                ex_, ey_ = sx + side * 0.3, G - lr * 0.9
                shape = union(cap(sx, shoulder_y, ex_, ey_ - lr * 0.4, lr),
                              ell(ex_ + side * 0.4, ey_, lr * 1.3, lr * 0.95))
                sy = shoulder_y
            else:
                sx = bcx + side * (brx_ * 0.6)
                sy = hcy + hry * 0.95
                elx, ely = hcx + side * (hrx * 1.02 + lr * 0.6), hcy + hry * 0.75
                if arm == 'up':
                    ex_, ey_ = hcx + side * (hrx * 1.08 + lr * 1.3), hcy - hry * 0.3
                elif arm == 'mid':
                    elx, ely = bcx + side * (brx_ + lr * 0.6), sy + lr * 0.4
                    ex_, ey_ = bcx + side * (brx_ + lr * 2.2), sy - lr * 0.6
                else:  # wave
                    ex_, ey_ = hcx + side * (hrx * 1.1 + lr * 2.0), hcy - hry * 0.65
                shape = union(cap(sx, sy, elx, ely, lr), cap(elx, ely, ex_, ey_, lr),
                              ell(ex_, ey_, lr * 1.25, lr * 1.25))
            idx = cv.add(Part(shape, 'fur', (sx - 2, sy, lr * 3, max(6.0, abs(ey_ - sy))), line=True))
            leg_parts.append((idx, sx, sy, ex_, ey_, arm))

    legs(False)

    # --- orejas y cabeza
    ear_pts = []
    for side in (-1, 1):
        pts_e = ear_poly(hcx, hcy, hrx, hry, side, s, ears)
        ear_pts.append(pts_e)
        cv.add(Part(poly(pts_e), 'fur', (hcx, hcy - hry, hrx * 1.3, hry)))
        inner = shrink(pts_e, 0.56, 0.8)
        cv.add(Part(poly(inner), 'blue', (sum(p[0] for p in inner) / 3 - 1, sum(p[1] for p in inner) / 3 - 1, 4, 4)))
    head = union(ell(hcx, hcy, hrx, hry), ell(hcx, hcy + hry * 0.3, hrx * 1.06, hry * 0.62))
    cv.add(Part(head, 'fur', (hcx, hcy, hrx, hry), line=True))
    legs(True)

    cv.lines()

    # --- puntas de oreja (Arcana)
    if s['eartips']:
        for pts_e in ear_pts:
            apex = pts_e[1]
            f = poly(pts_e)
            for y in range(F):
                for x in range(F):
                    if f(x + 0.5, y + 0.5) and y + 0.5 < apex[1] + 3.2 and cv.owner[y][x] >= 0:
                        cv.col[y][x] = 'b' if x + 0.5 > apex[0] - 0.5 else 'b_hl'

    # --- franjas en las patas
    if s['bands']:
        for idx, sx, sy, ex_, ey_, arm in leg_parts:
            for y in range(F):
                for x in range(F):
                    if cv.owner[y][x] != idx or cv.col[y][x] in ('f_dk',):
                        continue
                    d, t = seg_dist(x + 0.5, y + 0.5, sx, sy, ex_, ey_)
                    if arm == 'down':
                        if 0.5 <= t < 0.62 or 0.74 <= t < 0.86:
                            cv.col[y][x] = 'b_sh' if (x + 0.5 - sx) * 1 > 0.6 else 'b'
                    else:
                        if 0.55 <= t < 0.7 or 0.8 <= t < 0.93:
                            cv.col[y][x] = 'b'

    # --- marca del pecho
    if s['chest']:
        st = STAMPS[s['chest']]
        w = len(st[0])
        x0 = int(round(bcx - w / 2))
        y0 = int(round(bcy - bry_ * 0.25))
        for j, row in enumerate(st):
            for i, ch in enumerate(row):
                if ch == '#':
                    xx, yy = x0 + i, y0 + j
                    if 0 <= yy < F and cv.owner[yy][xx] >= 0 and cv.parts[cv.owner[yy][xx]].mat == 'fur':
                        cv.col[yy][xx] = 'b_hl' if j <= 1 else 'b'

    # --- marca de la frente (Arcana)
    if s['brow']:
        fx = int(hcx) - 1
        fy = int(hcy - hry * 0.62)
        for xx, yy, c in ((fx, fy, 'b_hl'), (fx + 1, fy, 'b'), (fx, fy + 1, 'b'), (fx + 1, fy + 1, 'b_sh')):
            cv.put(xx, yy, c)

    # --- cara
    erx, ery = s['eye']
    for side in (-1, 1):
        ex = hcx + side * hrx * s['eye_dx']
        ey = hcy + hry * s['eye_dy']
        draw_eye(cv, ex, ey, erx, ery, eyes, look, side)
    nose_y = int(hcy + hry * s['eye_dy'] + ery + 1.2)
    draw_mouth(cv, hcx - 1, nose_y, mouth)

    cv.outline()
    return cv.image()


def render_loaf(stage, s, breathe):
    cv = Canvas()
    hrx, hry = s['head']
    brx, bry = s['body']
    G = GROUND
    lrx, lry = brx * 1.75, bry * 0.62 + breathe
    bcx, bcy = CX + 4, G - lry
    tl = s['tail']
    # cola: rodea el cuerpo por delante
    k = tl[1]
    base = (bcx + lrx * 0.7, G - 2)
    pts = [base, (base[0] + 6 * k, G - 1), (base[0] + 2 * k, G + 0.2), (bcx - lrx * 0.1, G - 1.2)]
    curve = bezier(*pts)
    r_tail = 1.15 * tl[0] + 0.5
    cv.add(Part(ell(bcx, bcy, lrx, lry), 'fur', (bcx, bcy, lrx, lry)))
    # muslo trasero
    cv.add(Part(ell(bcx + lrx * 0.45, G - lry * 0.75, lrx * 0.42, lry * 0.75), 'fur',
                (bcx + lrx * 0.4, G - lry, lrx * 0.5, lry), line=True))
    cv.add(Part(tube(curve, r_tail + 0.2, r_tail), 'fur', (bcx, G - 4, lrx, 6), line=True))
    tip = curve[-1]
    tr = s['tuft'] * 0.85
    cv.add(Part(ell(tip[0] - tr * 0.4, tip[1] - tr * 0.3, tr, tr * 0.85), 'blue', (tip[0], tip[1] - 1, tr, tr), line=True))
    # patas delanteras recogidas
    lr = s['leg_r']
    hcx = CX - hrx * 0.45
    for px_ in (hcx - hrx * 0.45, hcx + hrx * 0.35):
        cv.add(Part(ell(px_, G - lr * 0.9, lr * 1.5, lr * 0.95), 'fur', (px_ - 1, G - lr * 2, lr * 2, lr * 2), line=True))
    # cabeza apoyada
    hcy = G - hry * 0.95 - lr * 0.9 - breathe * 0.5
    ear_pts = []
    for side in (-1, 1):
        pts_e = ear_poly(hcx, hcy, hrx, hry, side, s, 'relax')
        ear_pts.append(pts_e)
        cv.add(Part(poly(pts_e), 'fur', (hcx, hcy - hry, hrx * 1.3, hry)))
        inner = shrink(pts_e, 0.56, 0.8)
        cv.add(Part(poly(inner), 'blue', (sum(p[0] for p in inner) / 3 - 1, sum(p[1] for p in inner) / 3 - 1, 4, 4)))
    head = union(ell(hcx, hcy, hrx, hry), ell(hcx, hcy + hry * 0.3, hrx * 1.06, hry * 0.62))
    cv.add(Part(head, 'fur', (hcx, hcy, hrx, hry), line=True))
    cv.lines()
    if s['eartips']:
        for pts_e in ear_pts:
            apex = pts_e[1]
            f = poly(pts_e)
            for y in range(F):
                for x in range(F):
                    if f(x + 0.5, y + 0.5) and y + 0.5 < apex[1] + 3.2 and cv.owner[y][x] >= 0:
                        cv.col[y][x] = 'b'
    if s['brow']:
        fx = int(hcx) - 1
        fy = int(hcy - hry * 0.62)
        for xx, yy, c in ((fx, fy, 'b_hl'), (fx + 1, fy, 'b'), (fx, fy + 1, 'b'), (fx + 1, fy + 1, 'b_sh')):
            cv.put(xx, yy, c)
    erx, ery = s['eye']
    for side in (-1, 1):
        ex = hcx + side * hrx * s['eye_dx']
        ey = hcy + hry * s['eye_dy']
        draw_eye(cv, ex, ey, erx, ery, 'closed', (0, 0), side)
    nose_y = int(hcy + hry * s['eye_dy'] + ery + 1.2)
    draw_mouth(cv, hcx - 1, nose_y, 'neutral')
    cv.outline()
    return cv.image()


# ---------------------------------------------------------------- animaciones

def frames_for(stage):
    """Devuelve (lista de imágenes, animaciones) para una etapa."""
    frames, anims = [], {}

    def add(**kw):
        frames.append(render(stage, **kw))
        return len(frames) - 1

    # reposo: respiración y cola
    r0 = add(tail=0)
    r1 = add(hy=1, squash=0.5, tail=-4)
    r2 = add(tail=-8)
    r3 = add(hy=1, squash=0.5, tail=-4)
    anims['reposo'] = dict(frames=[r0, r0, r1, r1, r2, r2, r3, r3], bucle=True)

    b0 = add(tail=0, eyes='half')
    b1 = add(tail=0, eyes='closed')
    anims['parpadeo'] = dict(frames=[b0, b1, b0], bucle=False)

    # baile: balanceo de lado a lado, saludo alterno
    dance = []
    for i in range(8):
        ph = math.sin(i / 8 * 2 * math.pi)
        bob = abs(math.cos(i / 8 * 2 * math.pi))
        arms = ('wave', 'down') if ph > 0.3 else (('down', 'wave') if ph < -0.3 else ('mid', 'mid'))
        dance.append(add(dx=round(ph * 1.5), hx=round(ph * 2.0), dy=-round((1 - bob) * 2), arms=arms,
                         tail=-ph * 18, eyes='happy' if i % 4 in (1, 2) else 'open',
                         mouth='open' if i % 4 in (1, 2) else 'smile', ears='perk', tuft_glow=i % 2 == 0))
    anims['baile'] = dict(frames=dance, bucle=True)

    # dormida
    s0 = add(loaf=True, breathe=0.0)
    s1 = add(loaf=True, breathe=0.5)
    s2 = add(loaf=True, breathe=1.0)
    anims['dormida'] = dict(frames=[s0, s0, s0, s1, s1, s2, s2, s2, s1, s1], bucle=True)

    # celebrar: agacharse, saltar con los brazos arriba y aterrizar
    c0 = add(squash=2, hy=1, eyes='happy', mouth='smile', arms=('down', 'down'), ears='perk')
    c1 = add(dy=-4, arms=('mid', 'mid'), eyes='happy', mouth='open', ears='perk', tail=-10)
    c2 = add(dy=-8, arms=('up', 'up'), eyes='happy', mouth='open', ears='perk', tail=-18, tuft_glow=True)
    c3 = add(dy=-9, arms=('up', 'up'), eyes='happy', mouth='open', ears='perk', tail=-22, tuft_glow=True)
    c4 = add(dy=-5, arms=('mid', 'mid'), eyes='happy', mouth='open', ears='perk', tail=-12)
    c5 = add(squash=2, hy=1, eyes='happy', mouth='smile', ears='perk')
    c6 = add(arms=('up', 'up'), eyes='happy', mouth='open', ears='perk', tail=-14, tuft_glow=True)
    c7 = add(eyes='happy', mouth='smile', ears='perk', tail=-6)
    anims['celebrar'] = dict(frames=[c0, c1, c2, c3, c3, c4, c5, c6, c6, c7, c6, c6, c7, c7], bucle=False)

    # triste: orejas caídas, mirada baja, cola en el suelo
    t0 = add(hy=2, squash=0.5, ears='down', eyes='sad', look=(0, 0.8), mouth='sad', tail_pose='down')
    t1 = add(hy=3, squash=1.0, ears='down', eyes='sad', look=(0, 0.8), mouth='sad', tail_pose='down')
    t2 = add(hy=2, hx=-1, squash=0.5, ears='down', eyes='sad', look=(-0.6, 0.8), mouth='sad', tail_pose='down')
    t3 = add(hy=3, squash=1.0, ears='down', eyes='closed', mouth='sad', tail_pose='down')
    anims['triste'] = dict(frames=[t0, t0, t0, t1, t1, t1, t0, t0, t2, t2, t2, t3, t3, t1], bucle=True)

    # reencuentro: levanta las orejas, abre los ojos y da dos saltitos
    e0 = add(hy=1, ears='relax', eyes='wide', mouth='neutral', tail=-4)
    e1 = add(ears='perk', eyes='wide', mouth='open', tail=-12)
    e2 = add(squash=2, hy=1, ears='perk', eyes='happy', mouth='smile', tail=-10)
    e3 = add(dy=-5, arms=('up', 'up'), ears='perk', eyes='happy', mouth='open', tail=-20, tuft_glow=True)
    e4 = add(dy=-3, arms=('mid', 'mid'), ears='perk', eyes='happy', mouth='open', tail=-14)
    e5 = add(ears='perk', eyes='happy', mouth='smile', tail=-8)
    anims['reencuentro'] = dict(frames=[e0, e0, e1, e1, e2, e3, e3, e2, e4, e2, e5, e5, e5], bucle=False)
    return frames, anims


def sheet(frames):
    rows = (len(frames) + 7) // 8
    im = Image.new('RGBA', (F * 8, F * rows), (0, 0, 0, 0))
    for i, fr in enumerate(frames):
        im.paste(fr, ((i % 8) * F, (i // 8) * F))
    return im


def main():
    out = sys.argv[1]
    preview = sys.argv[sys.argv.index('--preview') + 1] if '--preview' in sys.argv else None
    os.makedirs(out, exist_ok=True)
    pack = dict(formato=1, id='neiro', nombre='Neiro', autor='AoiMelody', licencia='CC-BY-4.0',
                frame=F, fps=8, etapas=[])
    for sid, s in STAGES.items():
        frames, anims = frames_for(sid)
        sh = sheet(frames)
        sh.save(os.path.join(out, sid + '.png'), optimize=True)
        pack['etapas'].append(dict(id=sid, nombre=s['nombre'], nivel=s['nivel'], hoja=sid + '.png', animaciones=anims))
        if preview:
            os.makedirs(preview, exist_ok=True)
            for bg, name in (((236, 238, 246), 'claro'), ((28, 30, 44), 'oscuro')):
                base = Image.new('RGBA', sh.size, bg + (255,))
                base.alpha_composite(sh)
                base.resize((sh.width * 2, sh.height * 2), Image.NEAREST).save(
                    os.path.join(preview, f'{sid}_{name}.png'))
    with open(os.path.join(out, 'mascota.json'), 'w', encoding='utf-8') as fh:
        json.dump(pack, fh, ensure_ascii=False, indent=2)


if __name__ == '__main__':
    main()
