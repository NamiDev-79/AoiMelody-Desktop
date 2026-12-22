"""Accesorios de mascota y rangos. Cada función recibe un Sprite y pinta en unidades de 2 a 30."""
from lienzo import D, I, U, arc, ell, heart, line, polar, poly, rect, rot, spark, star


def note(s):
    s.add(U(rect(11, 5, 14, 24), rect(24, 3, 27, 21), poly((11, 5), (27, 2), (27, 9), (11, 12))), 'blue')
    s.add(rot(ell(9, 24.5, 5.4, 4.4), -18, 9, 24.5), 'blue', 'ball')
    s.add(rot(ell(22, 21.5, 5.4, 4.4), -18, 22, 21.5), 'blue', 'ball')


def bow(s):
    s.add(poly((14, 18), (18, 18), (24, 29), (19, 28), (16, 24), (13, 28), (8, 29)), 'red', tone=1)
    s.add(U(poly((16, 14), (4, 5), (2, 12), (4, 23), (16, 17)), ell(5, 13, 3.4, 8.5)), 'red')
    s.add(U(poly((16, 14), (28, 5), (30, 12), (28, 23), (16, 17)), ell(27, 13, 3.4, 8.5)), 'red')
    if s.big:
        s.add(line(1.4, (7, 12), (13, 15)), 'red', tone=0).add(line(1.4, (25, 12), (19, 15)), 'red', tone=0)
    s.add(rect(12.4, 10.5, 19.6, 19.5, 2.6), 'red', edge=True).px('red', 4, (14, 12.6), (15, 12.6))


def sakura(s):
    for i in range(5):
        a = -90 + 72 * i
        cx, cy = polar(16, 16.6, 8.2, a)
        s.add(D(rot(ell(cx, cy, 6.2, 5.2), a, cx, cy), ell(*polar(16, 16.6, 15.2, a), 2)), 'sakura', edge=s.big, depth=1)
    for i in range(5):
        s.add(line(1.2, (16, 16.6), polar(16, 16.6, 7, -90 + 72 * i)), 'pink', tone=2)
    s.add(ell(16, 16.6, 2.6), 'gold', tone=3)


def star5(s):
    s.add(star(16, 17.2, 15.4, 0.5), 'gold').px('gold', 4, (15, 7), (14, 9), (14, 11))


def shades(s):
    s.add(U(rect(2, 9, 30, 12), rect(12, 9, 20, 13)), 'ink')
    for x in (2.4, 17.6):
        s.add(U(rect(x, 10, x + 12, 16), ell(x + 6, 16, 6, 6)), 'ink', tone=1)
        s.add(line(2.2, (x + 3, 17.5), (x + 7, 12.5)), 'blue', tone=3)


def tophat(s):
    s.add(ell(16, 25.5, 14, 4), 'ink')
    s.add(poly((8, 4), (24, 4), (23, 25), (9, 25)), 'ink', edge=True).add(ell(16, 4.6, 8, 2.2), 'ink', tone=3)
    s.add(rect(9, 18.5, 23, 22.5), 'red').add(line(2, (11, 8), (11.4, 16)), 'ink', tone=3, inside=True)


def sparkles(s):
    s.add(spark(12.5, 18, 12), 'gold').add(spark(24.4, 8, 6.4), 'gold').add(spark(25.4, 25, 4.8), 'gold')
    s.add(spark(12.5, 18, 5), 'gold', tone=4)


def gem(s):
    s.add(poly((8, 5), (24, 5), (30, 13), (16, 29), (2, 13)), 'blue', 'flat')
    s.add(poly((8, 5), (12, 13), (2, 13)), 'blue', tone=3).add(poly((8, 5), (24, 5), (20, 13), (12, 13)), 'blue', tone=4)
    s.add(poly((12, 13), (20, 13), (16, 29)), 'blue', tone=3).add(poly((20, 13), (30, 13), (16, 29)), 'blue', tone=1)


def torii(s):
    for x in (8, 24):
        s.add(poly((x - 1.8, 9), (x + 1.8, 9), (x + 2.3, 28), (x - 2.3, 28)), 'red')
        s.add(rect(x - 2.8, 26.5, x + 2.8, 30), 'ink')
    s.add(rect(4, 13, 28, 16), 'red', edge=True).add(rect(14.4, 9, 17.6, 13.4), 'red')
    s.add(poly((3, 6.4), (29, 6.4), (28, 10), (4, 10)), 'red', edge=True)
    s.add(poly((2, 3), (9, 4.4), (23, 4.4), (30, 3), (29.4, 7), (23, 7.4), (9, 7.4), (2.6, 7)), 'ink', edge=True)


def headphones(s):
    s.add(D(ell(16, 17, 13.6, 14.4), ell(16, 18, 10.4, 11.8), rect(0, 18.5, 32, 32)), 'navy')
    for x, left in ((6, True), (26, False)):
        s.add(rect(x - 3.6, 16, x + 3.6, 29, 3), 'navy', edge=True)
        s.add(rect(x, 17, x + 3.6, 28, 1.4) if left else rect(x - 3.6, 17, x, 28, 1.4), 'pink', edge=True)


def crown(s):
    s.add(poly((3, 9), (9, 17), (16, 4), (23, 17), (29, 9), (26, 27), (6, 27)), 'gold')
    s.add(rect(6, 22, 26, 27), 'gold', edge=s.big)
    for x, y in ((3.6, 8.6), (16, 4.2), (28.4, 8.6)):
        s.add(ell(x, y, 2.1), 'gold', tone=4)
    s.add(ell(16, 17.4, 2.8, 3.2), 'red', edge=s.big)
    if s.big:
        for x, m in ((9.4, 'blue'), (16, 'green'), (22.6, 'blue')):
            s.add(ell(x, 24.4, 1.4), m, tone=3)


def mic(s):
    s.add(poly((13, 15), (18, 20), (6, 30), (2.6, 26.6)), 'navy')
    s.add(line(3.6, (13, 14.5), (18.5, 20)), 'gold', edge=True)
    s.add(ell(20.6, 11, 8.6), 'silver', 'ball', edge=True)
    if s.big:
        head = ell(20.6, 11, 8.2)
        for k in (-6, -2, 2, 6):
            s.add(I(line(0.9, (11.6 + k, 20), (29.6 + k, 2)), head), 'silver', tone=1)
            s.add(I(line(0.9, (11.6 + k, 2), (29.6 + k, 20)), head), 'silver', tone=1)
        s.px('silver', 4, (17, 7), (18, 6), (16, 8))


def heart1(s):
    s.add(heart(16, 16, 14.4), 'pink').add(ell(9.4, 10, 2.6, 2), 'pink', tone=4)


def flame(s):
    s.add(U(ell(16, 20.5, 10, 9.5), poly((17, 2), (24, 11), (26, 20), (6, 20), (7, 13), (11, 15), (13, 8))), 'red')
    s.add(U(ell(16, 22.6, 7, 7.2), poly((17.4, 9), (22.4, 18), (22.6, 23), (9.4, 23), (12, 17), (14, 18))), 'orange', 'flat')
    s.add(U(ell(16, 25, 4, 4.8), poly((16.4, 16), (19.8, 24), (12.2, 24))), 'gold', tone=3)


def moon(s):
    s.add(D(ell(16, 16, 14), ell(22, 12, 11.4)), 'gold')
    if s.big:
        s.px('gold', 1, (8, 20), (9, 20), (13, 26), (8, 13))


def medal(s):
    s.add(poly((6, 2), (13, 2), (18, 13), (12, 15)), 'blue').add(poly((26, 2), (19, 2), (14, 13), (20, 15)), 'red')
    s.add(ell(16, 20.4, 9.4), 'gold', 'ball', edge=True).add(star(16, 20.8, 5.6, 0.5), 'gold', tone=1)


def rainbow(s):
    for i, m in enumerate(('red', 'orange', 'gold', 'green', 'blue', 'purple')):
        r = 14 - i * 1.55
        s.add(D(ell(16, 22, r, r * 1.2), ell(16, 22, r - 1.75, (r - 1.75) * 1.2), rect(0, 22.6, 32, 40)), m, tone=2 if i else 3)
    for x in (6.6, 25.4):
        s.add(U(ell(x - 1.6, 23.6, 3, 2.6), ell(x + 1.4, 22.6, 3.4, 3.2), rect(x - 4.4, 23.4, x + 4.4, 26.2, 1.4)), 'white', edge=True, depth=1)


def maple(s):
    s.add(line(2.2, (16, 21), (17.4, 29.6)), 'brown')
    s.add(poly((16, 2), (19, 8.4), (23, 6.4), (21, 13), (30, 9), (27, 14.4), (30, 17.4), (21.4, 20), (24, 25), (17, 23),
               (15, 23), (8, 25), (10.6, 20), (2, 17.4), (5, 14.4), (2, 9), (11, 13), (9, 6.4), (13, 8.4)), 'orange')
    for p in ((16, 7), (25, 13), (7, 13)):
        s.add(line(1.1 if s.big else 1.5, (16, 21), p), 'orange', tone=1)


def kadomatsu(s):
    for x, y in ((10.4, 8), (21.6, 8), (16, 3)):
        s.add(poly((x - 3, y + 5), (x + 3, y - 1), (x + 3, 22), (x - 3, 22)), 'green', edge=True)
        s.add(poly((x - 3, y + 5), (x + 3, y - 1), (x + 3, y + 1.8), (x - 3, y + 6.8)), 'cream', tone=3)
        s.add(line(1, (x - 3, y + 11), (x + 3, y + 11)), 'green', tone=0)
    for x in (5, 27):
        s.add(poly((x, 13), (x + 3, 22), (x - 3, 22)), 'teal', edge=True)
    s.add(rect(5, 20.6, 27, 30, 1), 'cream', edge=True).add(rect(5, 23.6, 27, 26), 'red').add(ell(16, 24.8, 2.8), 'red', edge=True)


def cassette(s):
    s.add(rect(2, 6, 30, 26, 2), 'navy').add(rect(4.6, 8.4, 27.4, 19.6, 1), 'cream', 'flat')
    s.add(rect(4.6, 8.4, 27.4, 11), 'pink', tone=2).add(rect(8, 12.6, 24, 18, 2.4), 'ink', tone=1)
    for x in (11.4, 20.6):
        s.add(ell(x, 15.3, 2), 'white', tone=2)
    s.add(poly((9, 26), (11, 21.6), (21, 21.6), (23, 26)), 'silver', tone=1)


def palette(s):
    s.add(D(U(ell(16, 16, 14, 11.6), ell(21, 19, 8, 8)), ell(21.6, 21.6, 2.8)), 'cream')
    for x, y, m in ((8, 14, 'red'), (13, 9, 'gold'), (20, 8.8, 'green'), (25.6, 13, 'blue'), (9.4, 20.6, 'purple')):
        s.add(ell(x, y, 2.5), m, tone=2).px(m, 3, (x - 1, y - 1))


def paw(s):
    s.add(U(ell(16, 22, 8, 6.6), ell(11.4, 24.4, 4, 4), ell(20.6, 24.4, 4, 4)), 'pink')
    for x, y, a in ((5.4, 15, -20), (11.6, 7.6, -8), (20.4, 7.6, 8), (26.6, 15, 20)):
        s.add(rot(ell(x, y, 3.3, 4.6), a, x, y), 'pink', depth=1)


def lantern(s):
    body = ell(16, 16, 11.4, 10.6)
    s.add(rect(15, 1.6, 17, 6), 'ink').add(body, 'red', 'ball')
    if s.big:
        for y in (10, 13.4, 17, 20.6):
            s.add(I(rect(0, y, 32, y + 1), body), 'red', tone=1)
    s.add(ell(16, 16, 4.4, 5), 'gold', tone=3)
    s.add(rect(10.4, 4.4, 21.6, 7.2), 'ink').add(rect(10.4, 24.8, 21.6, 27.4), 'ink').add(rect(15, 27, 17, 30.4), 'gold')


def wave(s):
    s.add(U(D(ell(15, 17, 13, 13), ell(21, 18.6, 8.6, 8.4), rect(22, 0, 40, 40)), poly((2, 17), (12, 22), (28, 23), (30, 26), (28, 29), (5, 29), (2, 26)),
            ell(22, 8.6, 3.4, 3)), 'blue')
    s.add(D(arc(15, 17, 10, 2, 150, 290), rect(19, 0, 40, 40)), 'blue', tone=3, inside=True)
    s.add(arc(14, 19, 7, 1.6, 130, 235), 'blue', tone=1, inside=True)
    for x, y, r in ((12, 5.2, 2.4), (16.6, 4.6, 2.8), (21.4, 6.4, 2.8), (24.6, 9.4, 2.4), (25, 12.6, 1.7)):
        s.add(ell(x, y, r), 'white', tone=3)
    s.add(line(2, (12, 26), (18, 24.6), (24, 26), (30, 24.8)), 'blue', tone=4, inside=True)


# ---------------------------------------------------------------- solo rangos

def sprout(s):
    s.add(line(2.4, (16, 26), (16, 13)), 'green').add(U(poly((16, 15), (4, 5), (2.6, 11), (8, 16)), ell(7, 10.4, 5, 5)), 'green')
    s.add(U(poly((16, 13), (28, 3), (29.4, 9), (24, 14)), ell(25, 8.4, 5, 5)), 'green')
    s.add(line(1.1, (6, 9), (15, 15)), 'green', tone=4).add(line(1.1, (26, 7), (17, 13)), 'green', tone=4)
    s.add(ell(16, 28, 12, 5), 'brown', edge=True)


def backpack(s):
    s.add(D(ell(16, 6, 5, 4), ell(16, 6.4, 2.6, 2)), 'ink').add(rect(3, 15, 7, 26, 1.6), 'red').add(rect(25, 15, 29, 26, 1.6), 'red')
    s.add(rect(5.6, 5, 26.4, 30, 5), 'red', edge=True).add(rect(8, 17, 24, 28, 2), 'red', edge=True).add(rect(8, 19.6, 24, 21), 'gold', tone=2)
    s.add(rect(14.8, 19, 17.2, 23.4), 'gold', edge=True).add(rect(11, 9.4, 21, 13), 'cream', edge=True)


def superstar(s):
    for a in range(8):
        d = 22.5 + a * 45
        s.add(line(2, polar(16, 16, 12, d), polar(16, 16, 14, d)), 'pink', tone=3)
    s.add(star(16, 16.6, 12.4, 0.52), 'gold').add(star(16, 16.8, 6.4, 0.52), 'gold', tone=4)


RANKS = {1: sprout, 3: backpack, 5: mic, 8: sparkles, 12: star5, 16: superstar, 20: crown, 30: torii}

# Accesorio: (dibujo, lado en píxeles de la mascota, cuyo cuadro mide 96)
ACCESSORIES = {
    'note': (note, 16), 'bow': (bow, 18), 'sakura': (sakura, 15), 'star': (star5, 15), 'shades': (shades, 28),
    'tophat': (tophat, 22), 'sparkles': (sparkles, 20), 'gem': (gem, 11), 'torii': (torii, 84), 'headphones': (headphones, 42),
    'crown': (crown, 20), 'mic': (mic, 18), 'heart': (heart1, 14), 'flame': (flame, 17), 'moon': (moon, 18), 'medal': (medal, 14),
    'rainbow': (rainbow, 72), 'maple': (maple, 20), 'kadomatsu': (kadomatsu, 26), 'cassette': (cassette, 20),
    'palette': (palette, 20), 'paw': (paw, 14), 'lantern': (lantern, 19), 'wave': (wave, 60),
}
