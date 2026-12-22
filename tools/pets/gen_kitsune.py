"""Genera la mascota Kohaku: kitsune naranja con pañuelo turquesa y colas que se multiplican.

Etapas: Cachorro (1 cola, nivel 1), Tres colas (nivel 10) y Nueve colas (nivel 25).
Uso:  python -I gen_kitsune.py <carpeta_salida> [--preview <carpeta_previas>]
"""
import json
import math
import os
import sys

from PIL import Image

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
from pixelpet import (CX, F, GROUND, Canvas, Part, bezier, cap, ell, poly, rot, sheet,  # noqa: E402
                      tube, union)

C = {
    'ol': (60, 26, 18),
    'o_hl': (255, 172, 84), 'o': (238, 120, 40), 'o_sh': (192, 80, 28), 'o_dk': (138, 50, 22),
    'c_hl': (255, 251, 240), 'c': (250, 224, 186), 'c_sh': (218, 178, 134),
    't_hl': (146, 234, 216), 't': (50, 182, 166), 't_sh': (28, 124, 118), 't_dk': (18, 86, 84),
    'eye': (40, 20, 16), 'w': (255, 255, 255), 'blush': (246, 146, 128),
}
MATS = {
    'orange': ('o_hl', 'o', 'o_sh', 'o_dk'),
    'cream': ('c_hl', 'c', 'c_sh', 'o_sh'),
    'teal': ('t_hl', 't', 't_sh', 't_dk'),
}

STAGES = {
    'cachorro': dict(
        nombre='Cachorro', nivel=1,
        head=(14.0, 12.0), neck=1.2, ear_h=12.0,
        eye=(2.4, 3.2), body=(8.5, 9.0), leg_r=2.2, leg_dx=3.8, haunch=(5.6, 5.6),
        tails=[50], tail_len=25, tail_r=8.2, base_dx=0.45,
        scarf=0, eartips=False, marks=False,
    ),
    'tres_colas': dict(
        nombre='Tres colas', nivel=10,
        head=(14.5, 12.2), neck=1.45, ear_h=13.5,
        eye=(2.4, 3.2), body=(9.5, 11.0), leg_r=2.4, leg_dx=4.3, haunch=(6.3, 6.5),
        tails=[24, 56, 88], tail_len=25, tail_r=6.0, base_dx=0.35,
        scarf=1, eartips=True, marks=False,
    ),
    'nueve_colas': dict(
        nombre='Nueve colas', nivel=25,
        head=(14.5, 12.2), neck=1.75, ear_h=15.0,
        eye=(2.4, 3.0), body=(10.0, 13.5), leg_r=2.5, leg_dx=4.6, haunch=(7.0, 7.4),
        tails=[-76, -57, -38, -19, 0, 19, 38, 57, 76], tail_len=30, tail_r=4.6, base_dx=0.0,
        scarf=2, eartips=True, marks=True,
    ),
}


def new_canvas():
    return Canvas(C, MATS)


# ---------------------------------------------------------------- piezas

def tail_curve(base, theta, length, curl):
    d = (math.sin(math.radians(theta)), -math.cos(math.radians(theta)))
    side = 1 if theta >= 0 else -1
    perp = (-d[1] * side, d[0] * side)          # hacia fuera del abanico
    p3 = (base[0] + d[0] * length, base[1] + d[1] * length)
    p1 = (base[0] + d[0] * length * 0.35 + perp[0] * length * 0.18, base[1] + d[1] * length * 0.35 + perp[1] * length * 0.18)
    p2 = (p3[0] + perp[0] * length * curl - d[0] * length * 0.2, p3[1] + perp[1] * length * curl - d[1] * length * 0.2)
    return bezier(base, p1, p2, p3)


def fluffy(R):
    return lambda t: R * max(0.32, math.sin(math.pi * (0.12 + 0.82 * t)) ** 0.8)


def add_tail(cv, base, theta, length, R, curl=0.28):
    pts = tail_curve(base, theta, length, curl)
    rad = fluffy(R)
    idx = cv.add(Part(tube(pts, rad), 'orange', (pts[len(pts) // 2][0] - 2, pts[len(pts) // 2][1] - 2, R * 2, R * 2), line=True))
    k = int(len(pts) * 0.8)
    tip = tube(pts[k:], lambda t: rad(0.8 + 0.2 * t) + 0.6)
    cv.paint(tip, 'cream', (pts[-1][0] - 1, pts[-1][1] - 1, R * 1.4, R * 1.4), only={idx})
    return idx


def ear_poly(hx, hy, rx, ry, side, h, state):
    base_out = (hx + side * rx * 0.95, hy - ry * 0.2)
    base_in = (hx + side * rx * 0.08, hy - ry * 0.92)
    if state == 'down':
        apex = (hx + side * (rx + h * 0.48), hy - ry * 0.05)
        base_in = (hx + side * rx * 0.3, hy - ry * 0.98)
    elif state == 'relax':
        apex = (hx + side * (rx * 0.95 + h * 0.3), hy - ry * 0.7 - h * 0.6)
    elif state == 'perk':
        apex = (hx + side * rx * 0.7, hy - ry - h * 0.98)
    else:
        apex = (hx + side * rx * 0.8, hy - ry - h * 0.78)
    return [base_out, apex, base_in]


def shrink(pts, k, dy=0.0):
    cx = sum(p[0] for p in pts) / 3
    cy = sum(p[1] for p in pts) / 3
    return [(cx + (p[0] - cx) * k, cy + (p[1] - cy) * k + dy) for p in pts]


def head_parts(cv, s, hcx, hcy, ears):
    hrx, hry = s['head']
    ear_ids = []
    for side in (-1, 1):
        pts = ear_poly(hcx, hcy, hrx, hry, side, s['ear_h'], ears)
        eid = cv.add(Part(poly(pts), 'orange', (hcx, hcy - hry, hrx * 1.2, hry)))
        ear_ids.append((eid, pts))
        inner = shrink(pts, 0.55, 1.2)
        cv.add(Part(poly(inner), 'cream', (sum(p[0] for p in inner) / 3 - 1, sum(p[1] for p in inner) / 3 - 1, 4, 5)))
    head = union(ell(hcx, hcy, hrx, hry), ell(hcx, hcy + hry * 0.32, hrx * 1.05, hry * 0.6))
    hid = cv.add(Part(head, 'orange', (hcx, hcy, hrx, hry), line=True))
    # mechones de las mejillas
    for side in (-1, 1):
        tuft = poly([(hcx + side * hrx * 0.78, hcy + hry * 0.05), (hcx + side * (hrx + 3.6), hcy + hry * 0.52),
                     (hcx + side * (hrx + 0.6), hcy + hry * 0.62), (hcx + side * (hrx + 2.0), hcy + hry * 0.85),
                     (hcx + side * hrx * 0.6, hcy + hry * 0.9)])
        cv.add(Part(tuft, 'cream', (hcx + side * hrx, hcy + hry * 0.4, 5, 5)))
    # máscara clara del hocico y la parte baja de la cara
    mask = union(ell(hcx - hrx * 0.3, hcy + hry * 0.5, hrx * 0.5, hry * 0.48),
                 ell(hcx + hrx * 0.3, hcy + hry * 0.5, hrx * 0.5, hry * 0.48))
    cv.paint(mask, 'cream', (hcx, hcy + hry * 0.4, hrx, hry * 0.6), only={hid})
    return hid, ear_ids


def face(cv, s, hcx, hcy, eyes, look, mouth):
    hrx, hry = s['head']
    erx, ery = s['eye']
    ey = hcy + hry * 0.08
    for side in (-1, 1):
        ex = hcx + side * hrx * 0.42
        draw_eye(cv, ex, ey, erx, ery, eyes, look, side)
        if eyes != 'sad':
            bx = int(math.floor(ex + side * erx * 0.9))
            by = int(math.floor(ey + ery + 1.6))
            cv.put(bx, by, 'blush'); cv.put(bx + side, by, 'blush')
    ny = int(math.floor(hcy + hry * 0.42))
    x0 = int(math.floor(hcx)) - 1
    cv.put(x0, ny, 'eye'); cv.put(x0 + 1, ny, 'eye')
    y = ny + 1
    o = 'ol'
    if mouth in ('neutral', 'smile'):
        cv.put(x0, y, o); cv.put(x0 + 1, y, o)
        cv.put(x0 - 1, y + 1, o); cv.put(x0 + 2, y + 1, o)
        if mouth == 'smile':
            cv.put(x0 - 2, y, o); cv.put(x0 + 3, y, o)
    elif mouth == 'open':
        for xx in range(x0 - 1, x0 + 3):
            cv.put(xx, y + 1, o)
        cv.put(x0, y, o); cv.put(x0 + 1, y, o)
        cv.put(x0, y + 2, o); cv.put(x0 + 1, y + 2, o)
        cv.put(x0, y + 1, 'blush'); cv.put(x0 + 1, y + 1, 'blush')
    elif mouth == 'sad':
        cv.put(x0, y + 1, o); cv.put(x0 + 1, y + 1, o)
        cv.put(x0 - 1, y + 2, o); cv.put(x0 + 2, y + 2, o)


def draw_eye(cv, ex, ey, erx, ery, state, look, side):
    if state in ('open', 'wide', 'sad', 'half'):
        g = 0.3 if state == 'wide' else 0.0
        inside = ell(ex, ey, erx + g, ery + g)
        pix = [(x, y) for y in range(F) for x in range(F) if inside(x + 0.5, y + 0.5)]
        for x, y in pix:
            cv.col[y][x] = 'eye'
        lx, ly = look
        hx = math.floor(ex + lx - erx * 0.45)
        hy = math.floor(ey + ly - ery * 0.45)
        cv.put(hx, hy, 'w'); cv.put(hx + 1, hy, 'w'); cv.put(hx, hy + 1, 'w')
        cv.put(math.floor(ex + lx + erx * 0.4), math.floor(ey + ly + ery * 0.45), 'w')
        if state == 'half':
            for x, y in pix:
                if y + 0.5 < ey:
                    cv.col[y][x] = 'o'
        if state == 'sad':
            for x, y in pix:
                u = ((x + 0.5) - ex) * side / erx
                top = ey - ery * 0.5 + u * ery * 0.45
                if y + 0.5 < top:
                    cv.col[y][x] = 'o'
            # la tapa del párpado inclinada, en línea oscura
            for x, y in pix:
                u = ((x + 0.5) - ex) * side / erx
                top = ey - ery * 0.5 + u * ery * 0.45
                if top <= y + 0.5 < top + 1:
                    cv.col[y][x] = 'ol'
        return
    n = max(4, int(round(erx * 2.4)))
    for i in range(n + 1):
        u = (i / n) * 2 - 1
        x = ex - erx * 1.1 + i * (2.2 * erx / n)
        y = ey + 0.4 - (1 - u * u) * 1.8 if state == 'happy' else ey + 0.3 + (1 - u * u) * 1.4
        cv.put(x, y, 'ol')


# ---------------------------------------------------------------- render

def render(stage, dx=0.0, dy=0.0, squash=0.0, hx=0.0, hy=0.0, ears='up', eyes='open',
           look=(0.0, 0.0), mouth='smile', arms=('down', 'down'), tail=0.0, tail_pose='up',
           loaf=False, breathe=0.0):
    s = STAGES[stage]
    if loaf:
        return render_loaf(s, breathe)
    cv = new_canvas()
    hrx, hry = s['head']
    brx, bry = s['body']
    G = GROUND + dy
    bry_ = bry - squash
    brx_ = brx + squash * 0.6
    bcx, bcy = CX + dx, G - bry_
    hcx = CX + dx + hx
    hcy = G - bry * s['neck'] - hry * 0.95 + hy + squash * 0.8

    # --- colas (de fuera hacia dentro, todas detrás)
    base = (bcx + brx_ * s['base_dx'], bcy + bry_ * 0.35)
    thetas = list(s['tails'])
    if tail_pose == 'down':
        n = len(thetas)
        thetas = [96 + (i - (n - 1) / 2) * (10 if n < 9 else 5) for i in range(n)]
        length = s['tail_len'] * 0.9
    else:
        thetas = [t + tail for t in thetas]
        length = s['tail_len']
    order = sorted(range(len(thetas)), key=lambda i: -abs(thetas[i] - (thetas[len(thetas) // 2] if len(thetas) > 1 else 0)))
    for i in order:
        th = thetas[i]
        b = base
        if tail_pose == 'down':
            b = (bcx + brx_ * 0.4, G - 3.0)
            add_tail(cv, b, th, length, s['tail_r'] * 0.9, curl=-0.12)
        else:
            add_tail(cv, b, th, length, s['tail_r'])

    # --- cuerpo, pecho, muslos
    cv.add(Part(ell(bcx, bcy, brx_, bry_), 'orange', (bcx, bcy, brx_, bry_)))
    body_id = len(cv.parts) - 1
    cv.paint(ell(bcx, bcy - bry_ * 0.15, brx_ * 0.58, bry_ * 0.62), 'cream', (bcx, bcy - bry_ * 0.3, brx_, bry_), only={body_id})
    hrx_, hry_ = s['haunch']
    for side in (-1, 1):
        hxc = bcx + side * brx_ * 0.62
        cv.add(Part(ell(hxc, G - hry_ + squash * 0.3, hrx_, hry_ - squash * 0.3), 'orange',
                    (hxc - 1, G - hry_, hrx_ * 1.2, hry_ * 1.2), line=True))

    lr = s['leg_r']
    shoulder_y = bcy - bry_ * 0.45
    leg_ids = []

    def legs(raised):
        for side, arm in ((-1, arms[0]), (1, arms[1])):
            if (arm != 'down') != raised:
                continue
            if arm == 'down':
                sx = bcx + side * s['leg_dx']
                ex_, ey_ = sx + side * 0.3, G - lr * 0.9
                shape = union(cap(sx, shoulder_y, ex_, ey_ - lr * 0.4, lr), ell(ex_ + side * 0.4, ey_, lr * 1.3, lr * 0.95))
                sy = shoulder_y
            else:
                sx, sy = bcx + side * brx_ * 0.6, hcy + hry * 0.95
                elx, ely = hcx + side * (hrx * 1.02 + lr * 0.6), hcy + hry * 0.75
                if arm == 'up':
                    ex_, ey_ = hcx + side * (hrx * 1.05 + lr * 1.2), hcy - hry * 0.15
                elif arm == 'mid':
                    elx, ely = bcx + side * (brx_ + lr * 0.6), sy + lr * 0.4
                    ex_, ey_ = bcx + side * (brx_ + lr * 2.2), sy - lr * 0.6
                else:
                    ex_, ey_ = hcx + side * (hrx * 1.12 + lr * 2.2), hcy - hry * 0.65
                shape = union(cap(sx, sy, elx, ely, lr), cap(elx, ely, ex_, ey_, lr), ell(ex_, ey_, lr * 1.25, lr * 1.25))
            idx = cv.add(Part(shape, 'orange', (sx - 2, sy, lr * 3, max(6.0, abs(ey_ - sy))), line=True))
            leg_ids.append((idx, ex_, ey_))

    legs(False)

    # --- pañuelo: banda en el cuello (la cabeza tapa la parte de arriba)
    neck_y = hcy + hry * 0.92
    cv.add(Part(ell(hcx, neck_y, hrx * 0.62, 2.8), 'teal', (hcx - 2, neck_y - 2, hrx * 0.6, 3), line=True))

    hid, ear_ids = head_parts(cv, s, hcx, hcy, ears)

    # --- pico del pañuelo sobre el pecho
    w = 4.6 + s['scarf'] * 0.6
    lng = 6.0 + s['scarf'] * 1.6
    cv.add(Part(poly([(hcx - w, neck_y + 0.6), (hcx + w, neck_y + 0.6), (hcx + 0.8, neck_y + lng)]), 'teal',
                (hcx - 2, neck_y, w, lng), line=True))
    if s['scarf'] >= 1:   # puntas del nudo a un lado
        kx = hcx + hrx * 0.5
        cv.add(Part(union(poly([(kx - 1, neck_y), (kx + 3.5 + s['scarf'], neck_y + 2), (kx + 2.5 + s['scarf'], neck_y + 4)]),
                          poly([(kx - 1, neck_y + 1), (kx + 1.5, neck_y + 5 + s['scarf']), (kx - 1.5, neck_y + 4 + s['scarf'])])),
                    'teal', (kx, neck_y + 1, 3, 3), line=True))
    legs(True)
    cv.lines()

    if s['eartips']:
        for eid, pts in ear_ids:
            apex = pts[1]
            f = poly(pts)
            for y in range(F):
                for x in range(F):
                    if f(x + 0.5, y + 0.5) and cv.owner[y][x] == eid and y + 0.5 < apex[1] + 3.4:
                        cv.col[y][x] = 'o_dk'
    for idx, ex_, ey_ in leg_ids:   # patitas oscuras
        for y in range(F):
            for x in range(F):
                if cv.owner[y][x] == idx and y + 0.5 > ey_ + 0.2 and cv.col[y][x] != 'o_dk':
                    cv.col[y][x] = 'o_sh'
    if s['marks']:   # marcas turquesa sobre los ojos
        for side in (-1, 1):
            mx = hcx + side * hrx * 0.42
            my = hcy - hry * 0.42
            for ddx, ddy, c in ((0, 0, 't'), (0, -1, 't'), (side, -2, 't_hl'), (-side, 0, 't_sh')):
                cv.put(mx + ddx, my + ddy, c)

    face(cv, s, hcx, hcy, eyes, look, mouth)
    cv.outline()
    return cv.image()


def render_loaf(s, breathe):
    cv = new_canvas()
    hrx, hry = s['head']
    brx, bry = s['body']
    G = GROUND
    lrx, lry = brx * 1.7, bry * 0.62 + breathe
    bcx, bcy = CX + 5, G - lry
    # colas extra asomando por detrás
    extra = len(s['tails']) - 1
    for i in range(extra):
        th = 20 + (i * (70 / max(1, extra - 1)) if extra > 1 else 35)
        add_tail(cv, (bcx + lrx * 0.5, bcy), th, s['tail_len'] * 0.7, s['tail_r'] * 0.85)
    cv.add(Part(ell(bcx, bcy, lrx, lry), 'orange', (bcx, bcy, lrx, lry)))
    cv.add(Part(ell(bcx + lrx * 0.45, G - lry * 0.75, lrx * 0.42, lry * 0.75), 'orange',
                (bcx + lrx * 0.4, G - lry, lrx * 0.5, lry), line=True))
    # la cola grande envuelve el frente
    R = s['tail_r'] * 0.95
    pts = bezier((bcx + lrx * 0.8, G - 4), (bcx + lrx * 0.7, G - 0.5), (bcx - lrx * 0.2, G - 1), (bcx - lrx * 1.05, G - 5))
    rad = lambda t: R * max(0.45, math.sin(math.pi * (0.1 + 0.85 * t)) ** 0.7) * 0.85
    tid = cv.add(Part(tube(pts, rad), 'orange', (bcx, G - 6, lrx, 6), line=True))
    cv.paint(tube(pts[int(len(pts) * 0.72):], lambda t: rad(0.72 + 0.28 * t) + 0.6), 'cream', (bcx - lrx, G - 6, 5, 5), only={tid})
    # cabeza apoyada sobre la cola
    hcx = CX - hrx * 0.4
    hcy = G - hry * 0.95 - R * 0.9 - breathe * 0.5
    neck_y = hcy + hry * 0.92
    cv.add(Part(ell(hcx + 2, neck_y, hrx * 0.6, 2.6), 'teal', (hcx, neck_y - 2, hrx * 0.6, 3), line=True))
    hid, ear_ids = head_parts(cv, s, hcx, hcy, 'relax')
    cv.lines()
    if s['eartips']:
        for eid, p in ear_ids:
            f = poly(p)
            for y in range(F):
                for x in range(F):
                    if cv.owner[y][x] == eid and f(x + 0.5, y + 0.5) and y + 0.5 < p[1][1] + 3.4:
                        cv.col[y][x] = 'o_dk'
    if s['marks']:
        for side in (-1, 1):
            mx = hcx + side * hrx * 0.42
            my = hcy - hry * 0.42
            cv.put(mx, my, 't'); cv.put(mx - side, my, 't'); cv.put(mx, my - 1, 't_sh')
    face(cv, s, hcx, hcy, 'closed', (0, 0), 'neutral')
    cv.outline()
    return cv.image()


# ---------------------------------------------------------------- animaciones

def frames_for(stage):
    frames, anims = [], {}

    def add(**kw):
        frames.append(render(stage, **kw))
        return len(frames) - 1

    r0 = add(tail=0)
    r1 = add(hy=1, squash=0.5, tail=-4)
    r2 = add(tail=-8)
    r3 = add(hy=1, squash=0.5, tail=-4)
    anims['reposo'] = dict(frames=[r0, r0, r1, r1, r2, r2, r3, r3], bucle=True)

    b0 = add(eyes='half')
    b1 = add(eyes='closed')
    anims['parpadeo'] = dict(frames=[b0, b1, b0], bucle=False)

    dance = []
    for i in range(8):
        ph = math.sin(i / 8 * 2 * math.pi)
        bob = abs(math.cos(i / 8 * 2 * math.pi))
        arms = ('wave', 'down') if ph > 0.3 else (('down', 'wave') if ph < -0.3 else ('mid', 'mid'))
        dance.append(add(dx=round(ph * 1.5), hx=round(ph * 2.0), dy=-round((1 - bob) * 2), arms=arms,
                         tail=-ph * 14, eyes='happy' if i % 4 in (1, 2) else 'open',
                         mouth='open' if i % 4 in (1, 2) else 'smile', ears='perk'))
    anims['baile'] = dict(frames=dance, bucle=True)

    s0 = add(loaf=True, breathe=0.0)
    s1 = add(loaf=True, breathe=0.5)
    s2 = add(loaf=True, breathe=1.0)
    anims['dormida'] = dict(frames=[s0, s0, s0, s1, s1, s2, s2, s2, s1, s1], bucle=True)

    c0 = add(squash=2, hy=1, eyes='happy', mouth='smile', ears='perk')
    c1 = add(dy=-4, arms=('mid', 'mid'), eyes='happy', mouth='open', ears='perk', tail=-8)
    c2 = add(dy=-8, arms=('up', 'up'), eyes='happy', mouth='open', ears='perk', tail=-14)
    c3 = add(dy=-9, arms=('up', 'up'), eyes='happy', mouth='open', ears='perk', tail=-18)
    c4 = add(dy=-5, arms=('mid', 'mid'), eyes='happy', mouth='open', ears='perk', tail=-10)
    c5 = add(squash=2, hy=1, eyes='happy', mouth='smile', ears='perk')
    c6 = add(arms=('up', 'up'), eyes='happy', mouth='open', ears='perk', tail=-12)
    c7 = add(eyes='happy', mouth='smile', ears='perk', tail=-5)
    anims['celebrar'] = dict(frames=[c0, c1, c2, c3, c3, c4, c5, c6, c6, c7, c6, c6, c7, c7], bucle=False)

    t0 = add(hy=2, squash=0.5, ears='down', eyes='sad', look=(0, 0.6), mouth='sad', tail_pose='down')
    t1 = add(hy=3, squash=1.0, ears='down', eyes='sad', look=(0, 0.6), mouth='sad', tail_pose='down')
    t2 = add(hy=2, hx=-1, squash=0.5, ears='down', eyes='sad', look=(-0.6, 0.6), mouth='sad', tail_pose='down')
    t3 = add(hy=3, squash=1.0, ears='down', eyes='closed', mouth='sad', tail_pose='down')
    anims['triste'] = dict(frames=[t0, t0, t0, t1, t1, t1, t0, t0, t2, t2, t2, t3, t3, t1], bucle=True)

    e0 = add(hy=1, ears='relax', eyes='wide', mouth='neutral', tail=-3)
    e1 = add(ears='perk', eyes='wide', mouth='open', tail=-10)
    e2 = add(squash=2, hy=1, ears='perk', eyes='happy', mouth='smile', tail=-8)
    e3 = add(dy=-5, arms=('up', 'up'), ears='perk', eyes='happy', mouth='open', tail=-16)
    e4 = add(dy=-3, arms=('mid', 'mid'), ears='perk', eyes='happy', mouth='open', tail=-12)
    e5 = add(ears='perk', eyes='happy', mouth='smile', tail=-6)
    anims['reencuentro'] = dict(frames=[e0, e0, e1, e1, e2, e3, e3, e2, e4, e2, e5, e5, e5], bucle=False)
    return frames, anims


def main():
    out = sys.argv[1]
    preview = sys.argv[sys.argv.index('--preview') + 1] if '--preview' in sys.argv else None
    os.makedirs(out, exist_ok=True)
    pack = dict(formato=1, id='kohaku', nombre='Kohaku', autor='AoiMelody', licencia='CC-BY-4.0',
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
                base.resize((sh.width * 2, sh.height * 2), Image.NEAREST).save(os.path.join(preview, f'{sid}_{name}.png'))
    with open(os.path.join(out, 'mascota.json'), 'w', encoding='utf-8') as fh:
        json.dump(pack, fh, ensure_ascii=False, indent=2)


if __name__ == '__main__':
    main()
