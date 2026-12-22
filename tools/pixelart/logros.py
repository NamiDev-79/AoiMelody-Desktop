"""Logros (32×32). Comparten motivo con un accesorio cuando el logro lo desbloquea."""
from accesorios import (cassette, crown, flame, headphones, heart1, kadomatsu, mic, note, palette, paw, rainbow, wave)
from lienzo import D, I, U, arc, ell, heart, line, polar, poly, rect, rot, spark, star


def disc(s, mat='silver', cx=16, cy=16, r=14, hub='blue'):
    s.add(ell(cx, cy, r), mat, 'ball', edge=True)
    if mat == 'silver':
        for a, m in ((-60, 'pink'), (-45, 'gold'), (-30, 'green')):
            for b in (a, a + 180):
                s.add(poly((cx, cy), polar(cx, cy, r - 1.2, b - 7), polar(cx, cy, r - 1.2, b + 7)), m, tone=3)
    s.add(ell(cx, cy, r * 0.36), hub, tone=2, edge=True).add(ell(cx, cy, r * 0.14), 'ink', tone=0)


def disc_gold(s):
    s.add(ell(20.6, 11.4, 9.4), 'silver', 'ball')
    disc(s, 'gold', 12.6, 19, 10.6, 'red')
    s.add(arc(12.6, 19, 7.6, 1.1, 190, 260), 'gold', tone=4).add(arc(12.6, 19, 7.6, 1.1, 10, 80), 'gold', tone=1)


def trophy(s):
    s.add(D(ell(16, 9.6, 14, 7), ell(16, 9.6, 11.4, 4.4)), 'gold')
    s.add(U(rect(8, 3, 24, 11), ell(16, 11, 8, 8)), 'gold', edge=True)
    s.add(rect(14, 18, 18, 24), 'gold').add(rect(9, 23.6, 23, 30, 1), 'brown', edge=True).add(rect(13, 25.6, 19, 28), 'gold', tone=3)
    s.add(star(16, 10.6, 4.8, 0.5), 'gold', tone=4).add(rect(9.6, 5, 11, 12), 'gold', tone=4)


def stopwatch(s):
    s.add(rect(14, 2, 18, 7), 'silver').add(rot(rect(23, 5, 27, 8.4), 45, 25, 7), 'silver')
    s.add(ell(16, 18, 12), 'blue').add(ell(16, 18, 9), 'white', 'flat', edge=True)
    for a in range(0, 360, 90):
        s.add(ell(*polar(16, 18, 7.4, a), 0.8), 'ink', tone=2)
    s.add(line(1.6, (16, 18), (16, 12.4)), 'ink', tone=1).add(line(1.6, (16, 18), (20.4, 20)), 'red', tone=2)


def night(s):
    s.add(rect(2, 2, 30, 30, 6), 'navy').add(D(ell(14, 15, 9), ell(18.6, 12, 7.6)), 'gold')
    for x, y, r in ((23.6, 9, 3.6), (25, 20, 2.6), (19.4, 24, 1.8)):
        s.add(spark(x, y, r), 'gold', tone=4)
    s.add(U(ell(7, 28, 5, 3), ell(13, 29, 5, 3.4)), 'navy', tone=3, inside=True)


def planet(s):
    s.add(ell(16, 16, 9.6), 'purple', 'ball')
    s.add(I(rot(U(rect(0, 11, 32, 12.4), rect(0, 20, 32, 21.4)), -20), ell(16, 16, 9.4)), 'pink', tone=2)
    ring = D(rot(ell(16, 16, 15, 4.8), -20), rot(ell(16, 16, 11.4, 2.4), -20))
    s.add(D(ring, I(ell(16, 16, 9.8), rot(rect(-9, -9, 41, 16), -20))), 'gold', edge=True, depth=1)
    s.add(spark(5.6, 6.6, 3.6), 'gold', tone=4).add(spark(26, 26, 3), 'gold', tone=4)


def compass(s):
    s.add(ell(16, 16, 14), 'gold').add(ell(16, 16, 10.6), 'cream', 'flat', edge=True)
    for a in range(0, 360, 90):
        s.add(ell(*polar(16, 16, 9, a), 0.9), 'brown', tone=1)
    s.add(rot(poly((16, 7.6), (18.8, 16), (13.2, 16)), 40), 'red', tone=2)
    s.add(rot(poly((16, 24.4), (18.8, 16), (13.2, 16)), 40), 'navy', tone=2).add(ell(16, 16, 1.4), 'gold', tone=4)


def tmap(s):
    s.add(poly((2, 7), (11, 4), (11, 26), (2, 29)), 'cream').add(poly((11, 4), (21, 7), (21, 29), (11, 26)), 'cream', tone=1)
    s.add(poly((21, 7), (30, 4), (30, 26), (21, 29)), 'cream')
    s.add(ell(6, 22, 3, 2.4), 'green', tone=2).add(ell(25, 21, 3.4, 4), 'green', tone=2).add(ell(14.6, 10, 2.4), 'blue', tone=2)
    for p in ((5, 13), (8, 15), (12, 19), (15.4, 20.4), (19, 18)):
        s.add(ell(*p, 0.95), 'red', tone=1)
    s.add(U(line(2, (22.4, 9.6), (27, 14.4)), line(2, (27, 9.6), (22.4, 14.4))), 'red', tone=2)


def bolt(s):
    s.add(poly((19, 2), (6, 18), (14, 18), (11, 30), (26, 13), (17.4, 13), (23, 2)), 'gold').add(line(1.4, (18, 5), (11, 14.6)), 'gold', tone=4)


def branch(s):
    s.add(line(3, (2.6, 29), (11, 22), (19, 20), (29, 9)), 'brown').add(line(2, (17, 20), (25, 25)), 'brown')
    for cx, cy, r in ((11, 11, 8.6), (24, 22.6, 6.6)):
        for i in range(5):
            s.add(ell(*polar(cx, cy, r * .56, -90 + 72 * i), r * .42), 'sakura', edge=True, depth=1)
        s.add(ell(cx, cy, r * .3), 'pink', tone=2).add(ell(cx, cy, r * .15), 'gold', tone=3)
    s.add(ell(26.4, 9, 2.6), 'pink', edge=True)


def owl(s):
    s.add(U(ell(16, 18, 11, 12), poly((5.4, 4), (13, 8), (6, 15)), poly((26.6, 4), (19, 8), (26, 15))), 'brown')
    s.add(ell(16, 23, 6.4, 6.6), 'cream', 'flat')
    for p in ((14, 22.4), (18, 22.4), (16, 24.6), (12.4, 25), (19.6, 25), (16, 27.6)):
        s.add(ell(*p, 0.8), 'brown', tone=2)
    for x in (11, 21):
        s.add(ell(x, 13.4, 4.8), 'cream', tone=3, edge=True).add(ell(x, 13.4, 3.2), 'gold', tone=2).add(ell(x, 13.4, 1.9), 'ink', tone=0)
        s.px('white', 3, (x - 1, 12.6))
    s.add(poly((14.2, 15.6), (17.8, 15.6), (16, 19.4)), 'orange', edge=True)


def sunrise(s):
    for a in (-160, -125, -90, -55, -20):
        s.add(line(2.4, polar(16, 19, 11, a), polar(16, 19, 14, a)), 'gold', tone=3)
    s.add(D(ell(16, 19, 8.6), rect(0, 20, 32, 40)), 'orange', 'ball').add(rect(2, 20, 30, 29, 2), 'blue')
    for y, a, b in ((22, 10, 22), (24.6, 12, 20), (27, 14, 18)):
        s.add(rect(a, y, b, y + 1.2), 'gold', tone=3)
    s.add(rect(4, 24, 8, 25), 'blue', tone=3).add(rect(23, 26, 27, 27), 'blue', tone=3)


def heart_arrow(s):
    s.add(line(2.2, (3.4, 26.6), (28.6, 6)), 'brown')
    heart1(s)
    s.add(line(2.2, (20, 13), (27, 7.2)), 'brown', edge=True).add(poly((30, 3), (28.8, 11), (22.4, 5)), 'silver', edge=True)
    s.add(poly((2, 24), (6, 21.6), (9, 24.6), (7, 29.6), (4.6, 27.6)), 'white', edge=True)


def notes(s):
    s.add(rect(4, 4, 23, 30, 1.6), 'cream')
    for x in (7, 11, 15, 19):
        s.add(rect(x, 2, x + 1.6, 6), 'silver', tone=1)
    for y in (10, 14, 18, 22):
        s.add(rect(7, y, 19 - (y == 22) * 4, y + 1.2), 'blue', tone=2)
    s.add(poly((25.6, 8), (30, 11.4), (18, 27), (13.4, 24)), 'gold', edge=True).add(poly((18, 27), (13.4, 24), (12.4, 29)), 'cream', edge=True)
    s.add(poly((25.6, 8), (30, 11.4), (28, 14), (23.6, 10.6)), 'pink').px('ink', 1, (13, 28))


def books(s):
    for x0, x1, y, m in ((3, 9, 5, 'red'), (9.4, 14, 8, 'gold'), (14.4, 20.4, 3, 'blue')):
        s.add(rect(x0, y, x1, 28, 0.6), m, edge=True)
        s.add(rect(x0 + 1, y + 3, x1 - 1, y + 5), m, tone=4).add(rect(x0 + 1, 23, x1 - 1, 24.2), m, tone=4)
    s.add(rot(rect(21.4, 6, 26.8, 28, 0.6), -14, 24, 28), 'green', edge=True).add(rot(rect(22.4, 9, 25.8, 11), -14, 24, 28), 'green', tone=4)
    s.add(rect(2, 28, 30, 30), 'brown')


def star_judge(s):
    s.add(poly((9, 18), (15, 20), (12, 30), (9.4, 27), (5, 28)), 'red').add(poly((23, 18), (17, 20), (20, 30), (22.6, 27), (27, 28)), 'blue')
    s.add(star(16, 13.4, 12, 0.52), 'gold', edge=True).px('gold', 4, (15, 6), (14, 8), (13, 10))


def sliders(s):
    s.add(rect(2, 3, 30, 29, 2.6), 'ink')
    for x, y, m in ((7, 18, 'pink'), (13, 9, 'gold'), (19, 14, 'teal'), (25, 20, 'blue')):
        s.add(rect(x - 0.7, 6, x + 0.7, 26), 'ink', tone=0).add(rect(x - 0.7, y, x + 0.7, 26), m, tone=2)
        s.add(rect(x - 2.4, y - 1.8, x + 2.4, y + 2), 'silver', edge=True, depth=1)


def shoe(s):
    s.add(poly((9, 7), (16, 8), (19, 14), (28, 18), (30, 23), (30, 26), (8, 26), (7, 16)), 'red')
    s.add(rect(7.4, 23.6, 30, 28, 1.6), 'white', edge=True).add(poly((9, 7), (16, 8), (15, 11), (8.6, 10.6)), 'cream', edge=True)
    for x, y in ((17, 13.6), (19.6, 15.4), (22.4, 17)):
        s.add(line(1.4, (x, y), (x - 2.4, y + 2.6)), 'white', tone=3)
    s.add(poly((10, 21), (18, 18), (17, 22)), 'gold', tone=3)
    for y, a in ((11, 3), (16, 2), (21, 3)):
        s.add(rect(a, y, a + 3, y + 1.4), 'blue', tone=3)


def hearts2(s):
    s.add(heart(21, 11.6, 9), 'purple').add(ell(17, 8, 1.6, 1.3), 'purple', tone=4)
    s.add(heart(12.4, 19.6, 11), 'pink', edge=True).add(ell(7.6, 15, 2.2, 1.7), 'pink', tone=4)


def window(s):
    s.add(rect(2, 4, 26, 24, 2), 'silver').add(rect(4, 9.4, 24, 22, 0.8), 'navy', 'flat')
    for x, m in ((5, 'red'), (8.4, 'gold'), (11.8, 'green')):
        s.add(ell(x, 6.8, 1.2), m, tone=2)
    s.add(rect(13.4, 15, 30, 29, 2), 'pink', edge=True).add(poly((19.6, 18.6), (26, 22), (19.6, 25.4)), 'white', tone=3)


def studio(s):
    s.add(D(U(rect(6, 12, 26, 18), ell(16, 18, 10, 8)), rect(8.6, 0, 23.4, 18), ell(16, 18, 7.4, 5.6)), 'silver', tone=1)
    s.add(rect(14.8, 25, 17.2, 28), 'silver').add(rect(9, 27.4, 23, 30, 1), 'silver').add(rect(10.4, 2, 21.6, 22, 5.4), 'gold', edge=True)
    for y in (6, 9, 12):
        s.add(rect(12.4, y, 19.6, y + 1.1), 'gold', tone=0)
    s.add(rect(10.4, 14.6, 21.6, 16.8), 'red', tone=2).px('gold', 4, (12.6, 4.4), (13.6, 3.8))


def globe(s):
    s.add(arc(15, 14, 13, 2, -55, 125), 'gold').add(rect(14, 26, 17, 29), 'gold').add(rect(9, 28, 22, 30.4, 1), 'brown')
    b = ell(14, 14, 10.4)
    s.add(ell(14, 14, 10.8), 'blue', 'ball', edge=True)
    s.add(I(U(ell(10, 9.4, 4.6, 3.4), poly((9, 12), (15, 12), (12, 20)), ell(20.4, 15, 3.2, 4.4), ell(18, 6.4, 2.8, 1.8)), b), 'green', depth=1)


def letter(s):
    s.add(rect(2, 7, 30, 27, 1.4), 'cream').add(line(1.3, (3, 26), (13, 17)), 'cream', tone=1).add(line(1.3, (29, 26), (19, 17)), 'cream', tone=1)
    s.add(poly((2.4, 7), (29.6, 7), (16, 19.4)), 'cream', edge=True).add(heart(16, 17, 6), 'red', edge=True).px('red', 4, (13.4, 14.6))


def album(s):
    s.add(ell(20.4, 16, 10), 'ink', 'ball').add(ell(20.4, 16, 7.4), 'ink', tone=0).add(ell(20.4, 16, 6.4), 'ink', tone=2)
    s.add(ell(20.4, 16, 3.2), 'red', tone=2)
    s.add(rect(2, 5, 19, 27, 0.8), 'teal', edge=True).add(ell(11, 13, 4.6), 'orange', tone=3)
    s.add(poly((3, 25), (8, 16), (12, 21), (15, 18), (18, 25)), 'navy', tone=2)


def telescope(s):
    for x in (8, 23, 15.6):
        s.add(line(2.2, (15.6, 19), (x, 30)), 'brown')
    s.add(rot(rect(3, 13.4, 13, 19, 0.6), -28), 'gold').add(rot(rect(11, 12, 26, 20.4, 0.6), -28), 'blue', edge=True)
    s.add(rot(rect(25, 11, 28.6, 21.4, 0.6), -28), 'gold', edge=True)
    s.add(ell(15.6, 19, 2.2), 'silver', edge=True).add(spark(8, 6.4, 4.4), 'gold', tone=4)


def target(s):
    for r, m, t in ((13, 'red', None), (9.8, 'white', 2), (6.8, 'red', 2), (3.8, 'white', 3), (1.6, 'red', 1)):
        s.add(ell(14.6, 17.4, r), m, tone=t)
    s.add(line(2, (14.6, 17.4), (26, 6)), 'brown', edge=True)
    s.add(poly((23.4, 8.6), (23.4, 4.4), (27, 2), (27, 5), (30, 5), (27.6, 8.6)), 'blue', edge=True)


def fullmoon(s):
    s.add(ell(16, 16, 14), 'gold', 'ball')
    for x, y, r in ((21, 10, 3), (10, 19, 3.6), (20, 22, 2.4), (13, 9, 1.6), (25, 16.6, 1.4)):
        s.add(ell(x, y, r), 'gold', tone=1).add(ell(x + .7, y + .7, r * .66), 'gold', tone=2)


def seasons(s):
    for m, r in (('sakura', (2, 2, 15.4, 15.4)), ('gold', (16.6, 2, 30, 15.4)), ('orange', (2, 16.6, 15.4, 30)), ('blue', (16.6, 16.6, 30, 30))):
        s.add(rect(*r, 2), m)
    for i in range(5):
        s.add(ell(*polar(8.7, 8.7, 2.9, -90 + 72 * i), 1.8), 'pink', tone=2)
    s.add(ell(8.7, 8.7, 1.1), 'gold', tone=4)
    s.add(star(23.3, 8.7, 5.6, 0.62, 8), 'orange', tone=2).add(ell(23.3, 8.7, 2.8), 'gold', tone=4)
    s.add(rot(ell(8.7, 22.6, 2.6, 4.8), 40, 8.7, 22.6), 'red', tone=1).add(line(1.2, (5, 27), (11.4, 19.4)), 'gold', tone=3)
    for a in (30, 90, 150):
        s.add(line(1.4, polar(23.3, 23.3, 5, a), polar(23.3, 23.3, 5, a + 180)), 'white', tone=3)


def fuji(s):
    s.add(ell(22, 9.6, 6.6), 'red', 'ball').add(poly((12, 7), (17, 7), (30, 27), (2, 27)), 'blue', edge=True)
    s.add(poly((12, 7), (17, 7), (21.4, 14), (18.6, 13), (16.6, 16.6), (14, 13), (11.4, 16), (9.4, 13), (8, 14)), 'white', tone=3)
    s.add(U(ell(6, 27, 4, 2.6), ell(11, 26.4, 4, 3), ell(24, 27, 5, 2.8), rect(2, 26.6, 30, 29.6, 1.4)), 'white', edge=True, depth=1)


def clock12(s):
    s.add(ell(16, 16, 14), 'navy').add(ell(16, 16, 11), 'white', 'flat', edge=True)
    for a in range(0, 360, 30):
        s.add(ell(*polar(16, 16, 9.2, a), 0.7 if a % 90 else 1), 'navy', tone=2)
    s.add(line(2.4, (16, 16), (16, 10.6)), 'navy', tone=1).add(line(1.2, (16.6, 16), (16.6, 8)), 'red', tone=2).add(ell(16.3, 16.3, 1.6), 'gold', tone=2)


def tent(s):
    s.add(rect(15.4, 2, 16.8, 8), 'brown').add(poly((16.8, 2), (24, 4), (16.8, 6.4)), 'gold')
    s.add(poly((16, 7), (30, 17), (27.6, 29), (4.4, 29), (2, 17)), 'red')
    for a, b, c, d in ((6.6, 11.4, 7.4, 12), (20.6, 25.4, 20, 24.6)):
        s.add(poly((16, 7), (b, 17), (d, 29), (c, 29), (a, 17)), 'white', tone=2)
    s.add(poly((16, 15), (20, 29), (12, 29)), 'ink', tone=1)
    for i in range(7):
        s.add(ell(4 + i * 4, 17.4, 2.1), 'gold' if i % 2 else 'red', tone=3 if i % 2 else 2, edge=True)


def sunmoon(s):
    disk, left, right = ell(16, 16, 9.4), rect(0, 0, 16, 32), rect(16, 0, 32, 32)
    for a in (90, 126, 162, 198, 234, 270):
        s.add(line(2.4, polar(15, 16, 11, a), polar(15, 16, 13, a)), 'orange', tone=2)
    s.add(I(disk, left), 'gold', 'flat').add(I(disk, right), 'navy', 'flat').add(I(ell(12.4, 12, 3, 2.6), left), 'gold', tone=4)
    s.add(D(ell(19.4, 16, 5), ell(22, 14.4, 4.2), left), 'silver', tone=3)
    s.add(spark(27.6, 7, 2.6), 'gold', tone=4).add(spark(28, 24, 2.2), 'gold', tone=4)


def bubbles(s):
    s.add(U(rect(2, 2.6, 19.6, 17, 3), poly((5, 16), (11, 16), (4.6, 21.6))), 'blue')
    s.add(U(rect(12.6, 12.6, 30, 27, 3), poly((21, 26), (27, 26), (27.6, 30.4))), 'white', edge=True)
    s.rows(6, 4, ['..#..', '..#..', '.#.#.', '.#.#.', '#####', '#...#', '#...#'], 'white', 3)
    s.rows(18, 15, ['..#....', '######.', '..#....', '..####.', '.##.#.#', '#.##..#', '#.#..#.', '.#..#..'], 'red', 2)


def loop1(s):
    s.add(arc(16, 16, 11, 4, -10, 150), 'teal').add(arc(16, 16, 11, 4, 170, 330), 'teal')
    s.add(poly((30.4, 6), (30, 16), (20.6, 13)), 'teal').add(poly((1.6, 26), (2, 16), (11.4, 19)), 'teal')
    s.add(U(rect(14.6, 10, 18, 21), poly((14.8, 10), (14.8, 13.8), (11.6, 14.6), (11.6, 12.4)), rect(11.8, 19.6, 20.6, 22)), 'gold')


ACHIEVEMENTS = {
    'first_song': note, 'plays_100': disc, 'plays_500': disc_gold, 'plays_2000': trophy, 'hours_1': stopwatch,
    'hours_10': headphones, 'hours_50': night, 'hours_200': planet, 'explorer_50': compass, 'explorer_300': tmap,
    'streak_3': flame, 'streak_7': bolt, 'streak_30': branch, 'night_owl': owl, 'early_bird': sunrise,
    'fav_10': heart1, 'fav_50': heart_arrow, 'curator': notes, 'library_500': books, 'critic': star_judge,
    'eq_master': sliders, 'karaoke': mic, 'marathon': shoe, 'rainbow': rainbow, 'kamioshi': hearts2, 'mini': window,
    'stylist': palette, 'center': crown, 'artists_100': studio, 'genres_15': globe, 'oshi_50': letter,
    'album_day': album, 'discover_day': telescope, 'no_skip': target, 'session_2h': wave, 'full_moon': fullmoon,
    'four_seasons': seasons, 'nihongo': fuji, 'new_year': kadomatsu, 'midnight': clock12, 'weekend_3h': tent,
    'full_day': sunmoon, 'rewind': cassette, 'translator': bubbles, 'pet_pal': paw, 'one_hit': loop1,
}
