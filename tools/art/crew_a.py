"""Buddies 1-20: Mizu to Snowpuff. All designs are original."""
from kit import *  # noqa: F401,F403

WHITE = '#FFFFFF'
CREAM = '#FFF1D6'
NAVY = '#2E3D6B'
RED = '#EE5160'
GOLD = '#FFC84A'
STEEL = '#C3D0E2'


def feet(a, color, y=111, gap=10, rx=8, ry=5):
    a.pair(el(50 - gap, y, rx, ry), color)


def sword(a, x1, y1, x2, y2, blade='#DCE6F2', grip=NAVY):
    """Short sword from pommel (x1, y1) to tip (x2, y2)."""
    import math
    ang = math.degrees(math.atan2(y2 - y1, x2 - x1))
    n = math.dist((x1, y1), (x2, y2))
    a.shape(poly([(x1 + 9, y1 - 2.6), (x1 + n - 5, y1 - 2.6), (x1 + n, y1), (x1 + n - 3, y1 + 2.6),
                  (x1 + 9, y1 + 2.6)], 1.2).rot(ang, x1, y1), blade, w=2.2)
    a.shape(rr(x1 - 2, y1 - 2.2, 11, 4.4, 1.8).rot(ang, x1, y1), grip, w=2.2)
    a.shape(rr(x1 + 8, y1 - 4.8, 3.4, 9.6, 1.5).rot(ang, x1, y1), GOLD, w=2.0)


def mizu(a):
    blue = '#4FCBEF'
    # headband tails and sheathed sword behind
    a.shape(blob((76, 45), (92, 38), (95, 44), (90, 51), (78, 50)), RED)
    a.shape(blob((76, 48), (90, 54), (91, 62), (83, 60), (75, 53)), RED)
    sword(a, 22, 82, 8, 111, NAVY, GOLD)
    feet(a, blue, 111, 10, 7.5, 5)
    # kimono body
    a.shape(sym((50, 78), (64, 80), (69, 94), (70, 107), (50, 110)), NAVY)
    a.fill(poly([(42, 79), (50, 92), (58, 79)]), WHITE)
    a.line(seg((40, 79), (51, 94)), '#8FD8F0', 2.6)
    a.line(seg((60, 79), (49, 94)), '#8FD8F0', 2.6)
    a.shape(rr(31.5, 94, 37, 7, 2), RED, w=2.2)
    a.pair(limb(33, 85, 25, 95, 11, 10), NAVY)
    a.pair(el(24, 97, 4.6), blue, w=2.2)
    # topknot
    a.shape(limb(50, 13, 50, 22, 6), NAVY, w=2.2)
    a.shape(blob((50, 3), (60, 6), (58, 13), (50, 14), (42, 13), (40, 6)), NAVY)
    # droplet head
    head = Path([('M', [(50, 14)]),
                 ('C', [(56, 25), (84, 35), (84, 59)]), ('C', [(84, 77), (69, 87), (50, 87)]),
                 ('C', [(31, 87), (16, 77), (16, 59)]), ('C', [(16, 35), (44, 25), (50, 14)]), ('Z', [])])

    def band():
        a.fill(blob((10, 46), (50, 38), (90, 46), (90, 54), (50, 46), (10, 54)), RED)
        a.line(curve((10, 54), (50, 46), (90, 54)), ink(RED), 1.8)
        a.line(curve((10, 46), (50, 38), (90, 46)), ink(RED), 1.8)
        a.fill(drop(50, 37.5, 46.5, 6.4), WHITE)
    a.shape(head, blue, inner=band)
    a.gloss(36, 33, 6.5, 2.8, -42)
    a.eyes(50, 63, 14, 5.8, 7.2, '#3E7BF0')
    a.blush(50, 73, 23)
    a.mouth(50, 73, 'smile', 4.6)


def botto(a):
    mint, orange, dark = '#63D6B4', '#FF9A4A', '#23324F'
    # light-bulb antenna
    a.line(seg((50, 20), (50, 12)), ink(STEEL), 3.4)
    a.shape(el(50, 8, 6, 6), '#FFE36B')
    a.line(curve((47.5, 9), (49, 6.5), (51, 9.5), (52.5, 7)), '#D98A1E', 1.4)
    a.shape(rr(46, 12.5, 8, 4.4, 1.4), STEEL, w=2)
    # wrench
    a.shape(limb(85, 93, 91, 70, 5), STEEL, w=2.2)
    a.shape(poly([(85, 70), (83, 61), (88, 59), (90, 65), (94, 66), (97, 61), (99, 67), (96, 73), (91, 74)], 1.4),
            STEEL, w=2.2)
    # legs, body, arms
    a.pair(rr(32, 103, 15, 11, 4), dark)
    a.shape(rr(29, 74, 42, 33, 11), mint)
    a.shape(rr(28, 91, 44, 8, 3), orange, w=2.2)
    a.shape(rr(44, 88.5, 12, 13, 3), GOLD, w=2.2)
    a.line(seg((47.5, 95), (52.5, 95)), ink(GOLD), 2)
    a.shape(rr(32, 93, 8, 10, 2), '#E07B30', w=1.8)
    a.pair(limb(28, 81, 19, 90, 8, 8), STEEL)
    a.pair(el(17, 93, 6.4, 6), orange)
    # square head, ear bolts and a screen for a face
    a.pair(rr(9, 37, 11, 20, 4.5), orange)
    a.shape(rr(15, 18, 70, 58, 20), mint)
    a.gloss(27, 26, 6, 2.6, -28)
    a.shape(rr(22.5, 29, 55, 37, 13), dark, dark='#1A2540', w=2.2)
    a.led_eyes(50, 46, 13, 8, 12.5)
    a.blush(50, 56, 19, 3.6, 1.7, '#FF9A4A', 0.85)
    a.mouth(50, 56, 'smile', 4, '#7DF9FF')


def pipko(a):
    fur, cream, spark = '#F2936B', '#FFEBD2', '#5CE0D8'
    # curly cable tail ending in a plug
    a.line(curve((70, 102), (84, 108), (91, 98), (83, 91), (80, 99), (92, 86)), '#3F4A78', 4.2)
    a.shape(rr(86, 73, 12, 12, 3.2).rot(14, 92, 79), '#6C7BC4', w=2.2)
    a.line(seg((91.5, 72), (92.5, 67)), STEEL, 2.6)
    a.line(seg((96.5, 73.5), (97.5, 68.5)), STEEL, 2.6)
    # round ears
    a.pair(el(22, 29, 11, 11), fur)
    a.pfill(el(22.5, 30, 6, 6), '#FFB7A8')
    feet(a, '#FFB7A8', 112, 12, 7, 4.2)
    a.shape(sym((50, 68), (66, 78), (72, 96), (64, 110), (50, 112)), fur,
            inner=lambda: a.fill(el(50, 99, 15, 14), cream))
    # chubby-cheeked head
    head = sym((50, 21), (68, 24), (81, 40), (87, 60), (76, 77), (50, 81))

    def cheeks():
        a.fill(el(24, 69, 19, 16), cream)
        a.fill(el(76, 69, 19, 16), cream)
        a.fill(el(50, 70, 14, 12), cream)
        a.fill(blob((43, 15), (50, 46), (57, 15)), cream)
    a.shape(head, fur, inner=cheeks)
    # static tuft
    a.shape(poly([(38, 26), (43, 9), (48, 16), (55, 2), (57, 15), (66, 10), (60, 27), (50, 23)], 1.6), spark)
    a.gloss(30, 38, 4.6, 2.2, -45)
    a.eyes(50, 54, 15.5, 5.6, 6.8, '#B4643C')
    a.blush(50, 66, 25, 4.6, 2.9, '#FF8466', 0.55)
    a.shape(el(50, 61.4, 2.6, 1.9), '#B4505A', w=0)
    a.mouth(50, 66, 'cat', 4.2)
    # a glowing bulb to nibble
    a.shape(rr(45.6, 99, 8.8, 7, 2), STEEL, w=2)
    a.shape(el(50, 93, 8, 8), '#FFF07A')
    a.line(curve((46.5, 94.5), (48.5, 90.5), (51, 95), (53.5, 91)), '#E0922A', 1.6)
    a.pair(el(39.5, 97, 5.4, 4.2, 20), fur, w=2.2)


def rexi(a):
    teal, belly, plate = '#3FC1B0', '#FFE9B8', '#FF8F5A'
    # tail with plates
    a.shape(poly([(74, 92), (83, 81), (87, 97)], 2), plate)
    a.shape(poly([(84, 99), (95, 90), (95, 107)], 2), plate)
    a.shape(blob((60, 92), (76, 90), (88, 98), (96, 111), (84, 111), (62, 110)), teal)
    # wind-up key
    a.line(seg((34, 88), (19, 88)), ink(GOLD), 5.4)
    a.line(seg((34, 88), (19, 88)), GOLD, 2.6)
    a.shape(el(13, 81.5, 6.6, 6.6) + el(13, 81.5, 2.4, 2.4), GOLD)
    a.shape(el(13, 95, 6.6, 6.6), GOLD)
    a.fill(el(13, 81.5, 2.4), ink(GOLD))
    a.fill(el(13, 95, 2.4), ink(GOLD))
    feet(a, teal, 111, 12, 9, 5)
    a.shape(sym((50, 68), (66, 76), (72, 95), (66, 109), (50, 112)), teal,
            inner=lambda: (a.fill(el(50, 97, 15, 17), belly),
                           a.line(curve((37, 91), (50, 94), (63, 91)), '#E9C583', 1.8),
                           a.line(curve((36, 99), (50, 102), (64, 99)), '#E9C583', 1.8)))
    a.pair(limb(32, 83, 25, 89, 8, 7), teal)
    # back plates over the head
    a.shape(poly([(43, 17), (50, 2), (57, 17)], 2.4), plate)
    a.shape(poly([(59, 19), (71, 8), (73, 24)], 2.4), plate)
    a.shape(poly([(41, 19), (29, 8), (27, 24)], 2.4), plate)
    # head with a broad snout and stitched toy patch
    head = sym((50, 13), (69, 17), (80, 34), (81, 48), (87, 59), (80, 74), (50, 79))

    def marks():
        a.fill(sym((50, 55), (74, 56), (90, 64), (80, 80), (50, 84)), tint(teal, 0.42))
        a.fill(el(69, 24, 9, 7.5, 30), plate)
        a.line(el(69, 24, 6.4, 5, 30), '#FFF1D6', 1.3)
    a.shape(head, teal, inner=marks)
    a.gloss(32, 26, 6, 2.8, -38)
    a.eyes(50, 43, 17, 6, 7.4, '#FF9B3D')
    a.pfill(el(43, 59.5, 1.7, 1.4), ink(teal))
    a.blush(50, 60, 28, 4, 2.4)
    a.mouth(50, 68, 'fang', 6)


def hootini(a):
    purple, pale, hat = '#9A78E8', '#F0E6FF', '#34419A'
    a.pair(el(39, 112, 6.5, 3.8), '#FFAE45')
    # starry cape behind
    a.shape(sym((50, 70), (72, 76), (83, 98), (80, 109), (66, 106), (50, 110)), hat)
    a.shape(sym((50, 64), (68, 76), (71, 96), (62, 109), (50, 111)), purple,
            inner=lambda: a.fill(el(50, 99, 14.5, 17), pale))
    for x, y in ((44.5, 92), (55.5, 92), (50, 98.5), (44.5, 105), (55.5, 105)):
        a.line(arc(x, y - 1.5, 2.9, 25, 155), '#B59AEE', 1.7)
    a.pair(blob((33, 80), (25, 88), (23, 101), (31, 102), (36, 90)), shade(purple))
    # head with feather tufts
    a.shape(sym((50, 30), (64, 30), (87, 23), (82, 42), (82, 62), (68, 78), (50, 81)), purple)
    a.pfill(el(35.5, 56, 15.5, 16.5), pale)
    a.eyes(50, 56, 14.5, 6.6, 7.6, '#FFB938')
    a.line(el(64.5, 56, 12, 12.4), '#B97A1C', 3.6)
    a.line(el(64.5, 56, 12, 12.4), GOLD, 1.8)
    a.line(curve((75.5, 61), (79, 71), (76, 80)), GOLD, 1.6)
    a.shape(poly([(44.5, 62.5), (55.5, 62.5), (50, 72)], 2), '#FFAE45', w=2.2)
    a.blush(50, 72, 24, 4, 2.2)
    # floppy hat
    cone = blob((29, 33), (40, 18), (47, 6), (62, 2), (75, 7), (69, 12), (64, 17), (72, 33), (50, 37))
    a.shape(cone, hat, inner=lambda: a.fill(blob((24, 27), (50, 32), (78, 27), (78, 40), (24, 40)), GOLD))
    a.shape(el(50, 35.5, 37, 5.6), hat)
    a.fill(star(51, 19, 5.2, 5, 0.48, 0.6, 10), GOLD)
    a.fill(star(61, 10, 2.6, 4, 0.4, 0.3), GOLD)
    # potion
    a.shape(rr(77.5, 82, 6, 8, 1.5), '#E4F6FF', w=2)
    a.shape(el(80.5, 95, 8.6, 8.2), '#E4F6FF', inner=lambda: a.fill(rr(68, 94, 26, 14, 0), '#58DCC4'))
    a.gloss(77, 91.5, 2.4, 1.3, -40, 0.9)
    a.shape(rr(76.5, 79, 8, 4, 1.4), '#C98A55', w=1.8)


def mochi(a):
    pink, leafc = '#FFA5C8', '#6CC36A'
    # sprout
    a.line(curve((50, 36), (49.5, 28), (50, 20)), ink(leafc), 5)
    a.line(curve((50, 36), (49.5, 28), (50, 20)), leafc, 2.4)
    a.shape(leaf(50, 22, 27, 11, 14), leafc)
    a.shape(leaf(50, 21, 74, 7, 15), tint(leafc, 0.15))
    a.line(seg((47, 20.5), (35, 15)), ink(leafc), 1.2)
    a.line(seg((54, 18.5), (66, 11.5)), ink(leafc), 1.2)
    body = sym((50, 33), (72, 39), (89, 63), (93, 92), (84, 110), (50, 113))
    a.shape(body, pink, off=(-3.6, -4),
            inner=lambda: (a.fill(blob((0, 100), (25, 92), (50, 97), (75, 92), (100, 100), (100, 120), (0, 120)),
                                  '#FFE0EC')))
    # cherry-leaf wrap
    a.shape(blob((6, 88), (18, 90), (34, 101), (44, 114), (26, 115), (11, 110)), leafc)
    a.shape(blob((94, 88), (82, 90), (66, 101), (56, 114), (74, 115), (89, 110)), shade(leafc), dark=shade(shade(leafc)))
    a.line(curve((11, 93), (24, 103), (37, 112)), ink(leafc), 1.3)
    a.line(curve((89, 93), (76, 103), (63, 112)), ink(leafc), 1.3)
    a.gloss(29, 53, 8, 3.6, -48)
    a.gloss(21, 65, 2.4, 1.8, -50)
    a.eyes(50, 71, 18, 6, 7.2, '#D9508F')
    a.blush(50, 82, 28, 5.6, 3.2)
    a.mouth(50, 79, 'cat', 4.6)
    a.pair(el(33, 95, 5.6, 4.6, 20), pink, w=2.2)


def kenji(a):
    fur, dark = '#F7F8FC', '#343B57'
    # bamboo sword
    a.shape(limb(80, 104, 93, 50, 5.6), '#A4DB6E')
    for x, y in ((83.2, 91), (86.6, 77), (90, 63)):
        a.line(seg((x - 2.6, y - 0.8), (x + 2.6, y + 0.6)), '#4E8A3C', 1.8)
    a.shape(blob((73, 28), (90, 19), (94, 25), (89, 33), (76, 34)), RED)
    a.shape(blob((74, 32), (88, 37), (90, 45), (81, 43)), RED)
    feet(a, dark, 111, 12, 8.5, 5)
    a.shape(sym((50, 72), (66, 78), (73, 94), (71, 107), (50, 111)), '#3F66B8')
    a.fill(poly([(42, 75), (50, 91), (58, 75)]), WHITE)
    a.line(seg((40, 75), (51, 93)), '#BFD7FF', 3)
    a.line(seg((60, 75), (49, 93)), '#BFD7FF', 3)
    a.shape(rr(28, 94, 44, 8, 2.4), '#2B3566', w=2.2)
    a.shape(limb(31, 83, 23, 95, 12, 10), '#3F66B8')
    a.shape(limb(69, 83, 80, 92, 12, 10), '#3F66B8')
    a.shape(el(22, 98, 5.4), dark)
    a.shape(el(82.5, 94, 5.6), dark)
    a.pair(el(24, 22, 11, 11), dark)
    a.pfill(el(24.5, 23, 5, 5), '#596286')
    a.shape(sym((50, 14), (70, 18), (85, 38), (85, 58), (71, 76), (50, 79)), fur,
            inner=lambda: (a.fill(blob((10, 30), (50, 22), (90, 30), (90, 38), (50, 30), (10, 38)), RED),
                           a.line(curve((10, 30), (50, 22), (90, 30)), ink(RED), 1.7),
                           a.line(curve((10, 38), (50, 30), (90, 38)), ink(RED), 1.7),
                           a.fill(leaf(43, 27, 57, 25.5, 6), '#FFE9A0')))
    a.pfill(el(33.5, 52, 10.5, 13, 22), dark)
    a.eyes(50, 51, 15.5, 5, 6.2, '#4FA8E8', white=True, line='#343B57')
    a.shape(el(50, 61, 4.2, 2.8), dark, w=0)
    a.mouth(50, 67.5, 'cat', 4)
    a.blush(50, 67, 26, 4.2, 2.5)


def kumo(a):
    wool, skin, horn = '#F6FAFF', '#FFD9C2', '#FFC86B'
    a.pair(limb(38, 98, 37, 108, 8, 8), '#6E6C9C')
    a.shape(scallop(50, 88, 27, 18, 11, 0.16), wool)
    a.shape(scallop(50, 46, 34, 31, 13, 0.14, 12), wool)
    # curled horns
    for flip in (False, True):
        h = blob((24, 37), (13, 35), (4, 43), (6, 55), (17, 58), (22, 51), (16, 49), (14, 45), (25, 47))
        a.shape(h.mirror() if flip else h, horn)
        for pts in (((9, 39), (12, 45)), ((5.5, 48), (12, 48.5)), ((11, 57), (14.5, 51.5))):
            ln = seg(*pts)
            a.line(ln.mirror() if flip else ln, ink(horn), 1.5)
    a.shape(sym((50, 33), (64, 35), (73, 48), (71, 63), (60, 73), (50, 75)), skin)
    a.shape(scallop(50, 33, 16, 8.6, 7, 0.2, 20), wool)
    a.eyes(50, 54, 12, 5.2, 6.6, '#6AA7F2')
    a.blush(50, 63.5, 16.5, 3.8, 2.2)
    a.mouth(50, 64, 'cat', 3.6)
    # a raincloud puff to sit on, and a bell
    a.shape(scallop(50, 107, 34, 4.6, 12, 0.15), '#CFE4FF')
    a.shape(el(50, 83, 5.6, 5.6), GOLD)
    a.line(seg((50, 84.5), (50, 88)), ink(GOLD), 1.8)


def tako(a):
    coral = '#FF7668'
    # ladle
    a.line(seg((88, 99), (91, 63)), ink(STEEL), 5.4)
    a.line(seg((88, 99), (91, 63)), STEEL, 2.8)
    a.shape(blob((82, 56), (90, 54), (97, 57), (96, 66), (90, 68), (83, 65)), STEEL)
    # tentacles
    t = blob((36, 78), (26, 88), (14, 91), (6, 98), (9, 108), (18, 108), (17, 101), (27, 104), (40, 100))
    a.shape(t, coral)
    t2 = blob((64, 78), (74, 85), (83, 84), (91, 88), (95, 98), (88, 102), (84, 96), (75, 103), (60, 100))
    a.shape(t2, coral)
    a.pair(blob((44, 84), (33, 99), (24, 110), (31, 116), (41, 112), (48, 98)), coral)
    a.shape(sym((50, 84), (58, 92), (57, 108), (50, 115)), coral)
    for x, y in ((13.5, 103.5), (33, 109), (67, 109), (50, 108), (50, 101)):
        a.fill(el(x, y, 2.2), '#FFC2B4')
    # big head and apron knot
    a.shape(sym((50, 22), (74, 27), (87, 48), (83, 70), (68, 85), (50, 88)), coral, off=(-3.4, -3.8))
    a.fill(el(73, 37, 3.6, 2.8, 30), shade(coral))
    a.fill(el(79, 45, 2.2, 1.8, 30), shade(coral))
    a.shape(poly([(38, 83), (50, 87), (62, 83), (56, 95), (50, 89), (44, 95)], 2), '#4AA5E8', w=2.2)
    # chef hat
    a.shape(scallop(49, 15, 17, 6.4, 8, 0.15, 8), WHITE)
    a.shape(poly([(31, 17), (66, 17), (68, 31), (50, 28.5), (30, 31)], 2.4), WHITE)
    a.line(seg((41, 20), (41, 26)), '#AEBBDC', 1.5)
    a.line(seg((49, 20), (49, 25.5)), '#AEBBDC', 1.5)
    a.line(seg((57, 20), (57.5, 26)), '#AEBBDC', 1.5)
    a.gloss(26, 42, 6, 2.8, -55)
    a.eyes(50, 58, 17, 6, 7.4, '#8F3FB5')
    a.blush(50, 69, 25, 4.6, 2.8, '#FFD0B0', 0.75)
    a.shape(el(50, 71, 4.6, 4), tint(coral, 0.28), w=2)
    a.fill(el(50, 71, 1.7, 1.5), ink(coral))


def sora(a):
    sky, sun, rose = '#4BB4F5', '#FFD45C', '#FF7F93'
    # ribbon tail with bows
    for c, w in ((ink(sky), 5), ('#DDF1FF', 2.6)):
        a.line(curve((50, 90), (55, 97), (50, 104), (56, 110), (68, 110)), c, w)
    for x, y, c, r in ((53, 100, rose, -12), (66, 110, sun, 10)):
        for side in (-1, 1):
            a.shape(poly([(x, y), (x + side * 11, y - 5.5), (x + side * 11, y + 5.5)], 1.8).rot(r, x, y), c, w=2.2)
        a.shape(el(x, y, 2.6), c, w=2)
    # feathered wings
    a.pair(blob((25, 46), (11, 33), (2, 37), (5, 46), (2, 53), (8, 59), (12, 67), (28, 68)), rose)
    a.pline(curve((6, 46), (14, 49), (21, 54)), ink(rose), 1.5)
    a.pline(curve((8, 58), (15, 59), (22, 61)), ink(rose), 1.5)
    kite = poly([(50, 6), (91, 49), (50, 97), (9, 49)], [11, 9, 8, 9])

    def panels():
        a.fill(poly([(50, 0), (100, 49), (50, 49)]), sun)
        a.fill(poly([(0, 49), (50, 49), (50, 100)]), tint(sky, 0.32))
        a.fill(poly([(100, 49), (50, 49), (50, 100)]), rose)
        a.line(seg((50, 5), (50, 97)), WHITE, 1.8, 0.8)
        a.line(seg((6, 49), (94, 49)), WHITE, 1.8, 0.8)
    a.shape(kite, sky, off=(0, 0), inner=panels)
    # crest and face
    a.shape(blob((50, 15), (42, 12), (38, 5), (46, 7), (50, 2.4), (54, 7), (62, 5), (58, 12)), sky)
    a.shape(sym((50, 25), (67, 29), (76, 47), (66, 66), (50, 72)), WHITE)
    a.eyes(50, 46, 12.5, 6, 7.4, '#2F86DB')
    a.blush(50, 57, 18, 4, 2.4)
    a.shape(poly([(43.5, 54), (56.5, 54), (50, 63.5)], 2), '#FFA53D', w=2.3)


def pebble(a):
    rock, moss, glow = '#93A4C2', '#7CCB6B', '#62F0DC'
    a.pair(poly([(28, 100), (46, 100), (47, 114), (25, 114)], 4.5), shade(rock))
    a.shape(poly([(31, 72), (69, 72), (75, 92), (68, 107), (32, 107), (25, 92)], 5), rock,
            inner=lambda: a.fill(poly([(60, 70), (80, 70), (80, 110), (64, 110), (68, 92)]), shade(rock)))
    a.line(seg((45, 85), (51, 90), (48, 96), (55, 102)), '#2E6E82', 3.4)
    a.line(seg((45, 85), (51, 90), (48, 96), (55, 102)), glow, 1.8)
    a.pair(poly([(11, 80), (24, 77), (29, 88), (25, 101), (10, 101), (5, 90)], 5), rock)
    a.pline(seg((11, 96), (12, 91)), ink(rock), 1.6)
    a.pline(seg((17, 97), (17.5, 91.5)), ink(rock), 1.6)
    head = poly([(31, 17), (70, 15), (87, 34), (88, 59), (75, 76), (27, 77), (12, 60), (14, 34)], 8)

    def facets():
        a.fill(poly([(70, 10), (95, 30), (95, 80), (70, 80), (81, 56), (79, 34)]), shade(rock))
        a.fill(poly([(14, 30), (32, 16), (40, 24), (24, 39)]), tint(rock, 0.28))
    a.shape(head, rock, inner=facets)
    a.line(seg((72, 62), (77, 57), (75, 50)), '#2E6E82', 3.2)
    a.line(seg((72, 62), (77, 57), (75, 50)), glow, 1.6)
    # moss cap with a flower
    a.shape(blob((18, 29), (27, 13), (50, 8), (73, 12), (83, 27), (76, 33), (69, 26), (60, 33), (50, 25),
                 (39, 33), (31, 26), (25, 34)), moss)
    for i in range(5):
        a.shape(el(66, 5.4, 3.0, 3.8).rot(i * 72, 66, 10.4), '#FFB3D1', w=1.5)
    a.shape(el(66, 10.4, 2.8, 2.8), GOLD, w=1.5)
    a.eyes(50, 51, 15, 5.8, 7.2, '#28C7B4')
    a.blush(50, 62, 24, 4.4, 2.5)
    a.mouth(50, 63, 'smile', 4.6)


def fizz(a):
    lime, glass = '#8BE04E', '#DFF8FF'
    a.pair(limb(38, 101, 37, 110, 8, 9), shade(lime))
    # straw
    a.line(seg((64, 40), (71, 10), (84, 6)), ink(RED), 7.4)
    a.line(seg((64, 40), (71, 10), (84, 6)), WHITE, 4.6)
    for p in (((67, 28), (68.2, 23)), ((69.6, 17), (70.6, 12.5)), ((76, 8.6), (80, 7.3))):
        a.line(seg(*p), RED, 4.6)
    a.pair(limb(21, 75, 10, 68, 7, 8), lime)
    cup = poly([(16, 33), (84, 33), (74, 106), (26, 106)], [4, 4, 10, 10])

    def soda():
        a.fill(rr(0, 42, 100, 80, 0), shade(lime))
        a.fill(poly([(14, 42), (77, 42), (67, 103), (25, 103)], [0, 4, 8, 0]), lime)
        a.fill(rr(20, 40, 5, 60, 2.5).rot(-7, 22, 60), WHITE, 0.45)
        for x, y, r in ((31, 93, 3), (68, 89, 2.4), (62, 97, 1.8), (38, 100, 1.8), (72, 52, 2.2), (45, 92, 1.5)):
            a.line(el(x, y, r), '#F3FFD9', 1.4)
    a.shape(cup, glass, inner=soda)
    # foam and a citrus slice
    a.shape(blob((14, 37), (14, 27), (23, 24), (28, 16), (39, 19), (48, 12), (57, 19), (68, 18), (73, 25),
                 (84, 27), (86, 37), (77, 43), (69, 38), (61, 45), (52, 38), (43, 44), (34, 38), (24, 43)), '#FFFDF2')
    a.shape(el(25, 20, 11.5), '#FFD23F')
    a.fill(el(25, 20, 7.8), '#FFF3A8')
    for i in range(3):
        a.line(seg((25, 13), (25, 27)).rot(i * 60, 25, 20), '#FFD23F', 1.5)
    a.eyes(50, 64, 13.5, 5.8, 7.2, '#1F9D6B')
    a.blush(50, 75, 21, 4.2, 2.5)
    a.mouth(50, 74, 'grin', 5)


def nori(a):
    rice, seaweed, salmon = '#FFFBF2', '#2F5548', '#FF8A5C'
    a.shape(blob((69, 100), (84, 103), (93, 93), (88, 81), (94, 79), (98, 92), (92, 109), (72, 112)), rice)
    feet(a, rice, 111, 13, 7.5, 4.6)
    a.shape(sym((50, 72), (67, 78), (75, 95), (70, 109), (50, 112)), rice,
            inner=lambda: a.fill(rr(0, 87, 100, 15, 0), seaweed))
    a.line(curve((26, 87), (50, 88), (74, 87)), '#1D3A33', 1.6)
    a.line(curve((26, 102), (50, 103), (74, 102)), '#1D3A33', 1.6)
    a.pair(el(37, 95, 5.6, 7, 12), rice)
    # ears and head
    a.pair(poly([(14, 46), (13, 12), (40, 29)], [3, 5, 3]), rice)
    a.pfill(poly([(18, 35), (17.5, 20), (30, 28)], 2.4), '#FFB6C0')
    a.shape(sym((50, 25), (70, 28), (86, 46), (85, 63), (72, 77), (50, 80)), rice)
    for x, y in ((20, 58), (24, 68), (79, 66), (82, 55)):
        a.line(seg((x, y), (x + 1.6, y + 1.8)), '#D9CFC0', 2)
    # salmon hat held on with a seaweed strap
    slab = blob((30, 28), (34, 17), (50, 12), (66, 17), (71, 28), (66, 34), (50, 31), (34, 34))
    a.shape(slab, salmon, inner=lambda: [
        a.line(curve((x, 6), (x + 4, 20), (x - 2, 36)), '#FFD2BC', 2.4) for x in (35, 61)])
    a.shape(poly([(45, 11), (55, 11), (56, 32.5), (44, 32.5)], 1.6), seaweed)
    a.eyes(50, 55, 15.5, 5.8, 7.2, '#4FB06D')
    a.shape(el(50, 62.4, 2.6, 1.8), '#FF8E9B', w=0)
    a.mouth(50, 67, 'cat', 4)
    a.blush(50, 66, 25, 4.4, 2.6)
    a.pline(seg((19, 60), (8, 57)), '#8C8794', 1.5)
    a.pline(seg((19, 65), (9, 67)), '#8C8794', 1.5)


def bun(a):
    dough, wood = '#FFF4E3', '#DDA066'
    # bunny ears (one folded)
    a.shape(blob((32, 32), (22, 18), (22, 4.4), (31, 2.6), (40, 13), (43, 28)), dough)
    a.fill(blob((33, 26), (27, 15), (28, 7), (34, 11), (38, 24)), '#FFBFC9')
    a.shape(blob((58, 27), (62, 10), (74, 5), (86, 12), (92, 25), (85, 30), (78, 21), (70, 31)), dough)
    a.fill(blob((64, 25), (67, 14), (75, 11), (73, 19), (69, 27)), '#FFBFC9')
    # bun head with pleats
    a.shape(sym((50, 18), (66, 24), (84, 42), (90, 62), (80, 80), (50, 85)), dough, off=(-3.4, -3.8))
    a.shape(blob((50, 13), (58, 16), (60, 23), (54, 28), (46, 28), (40, 23), (42, 16)), dough, w=2.3)
    for pts in (((46, 29), (36, 34), (30, 43)), ((54, 29), (64, 34), (70, 43)), ((50, 30), (50, 35), (50, 40)),
                ((41, 25), (28, 30), (20, 40)), ((59, 25), (72, 30), (80, 40))):
        a.line(curve(*pts), '#D9B48C', 1.8)
    a.gloss(27, 49, 4.6, 2.2, -58, 0.9)
    a.eyes(50, 60, 17, 5.8, 7.2, '#C9744F')
    a.blush(50, 71, 27, 5, 3)
    a.shape(el(50, 66.6, 2.4, 1.7), '#FF8E9B', w=0)
    a.mouth(50, 70.6, 'cat', 3.8)
    # steamer basket
    a.shape(rr(13, 86, 74, 27, 6), wood, inner=lambda: (
        a.fill(rr(0, 96, 100, 5, 0), shade(wood)),
        [a.line(seg((x, 87), (x, 95)), '#B87A45', 1.4) for x in range(22, 86, 9)],
        [a.line(seg((x, 102), (x, 112)), '#B87A45', 1.4) for x in range(17, 90, 9)]))
    a.shape(rr(10, 82, 80, 7.6, 3.4), tint(wood, 0.18))
    a.pair(el(30, 84, 6.6, 5), dough)


def coco(a):
    shellc, red = '#9B6A48', '#FF6F4E'
    for dy, x in ((0, 12), (8, 17)):
        a.pair(limb(32, 94 + dy, x, 103 + dy, 6, 4.6), shade(red))
    # body
    a.shape(sym((50, 46), (72, 52), (83, 76), (74, 104), (50, 111)), red, off=(-3, -3.4),
            inner=lambda: a.fill(el(50, 111, 25, 14), '#FFD3A8'))
    # half a coconut as a helmet
    shell = Path([('M', [(17, 51)]), ('C', [(15, 24), (30, 10), (50, 10)]), ('C', [(70, 10), (85, 24), (83, 51)]),
                  ('C', [(76, 60), (24, 60), (17, 51)]), ('Z', [])])

    def hair():
        a.fill(blob((10, 45), (50, 55), (90, 45), (90, 66), (10, 66)), '#FFF6E4')
        a.line(curve((10, 43.5), (50, 54), (90, 43.5)), ink(shellc), 1.8)
        for pts in (((28, 24), (25, 35)), ((37, 17), (35, 28)), ((49, 15), (50, 25)), ((62, 18), (65, 29)),
                    ((72, 26), (75, 36)), ((43, 32), (42, 42)), ((58, 33), (60, 43))):
            a.line(seg(*pts), '#6E4529', 1.8)
    a.shape(shell, shellc, off=(-4, -4), inner=hair)
    a.shape(leaf(50, 14, 72, 3, 10), '#6CC36A', w=2.2)
    a.shape(leaf(50, 14, 32, 4, 9), '#6CC36A', w=2.2)
    a.eyes(50, 74, 14, 6, 7.4, '#B5351E')
    a.blush(50, 85, 22, 4.2, 2.5, '#FFC09A', 0.85)
    a.mouth(50, 85, 'smile', 4.6)
    # big claws, held up in front
    a.pair(limb(21, 90, 14, 84, 8, 8), red)
    a.pair(blob((13, 88), (4, 82), (2.4, 68), (6, 60), (9, 69), (13, 73), (17, 64), (24, 68), (25, 80), (20, 88)), red)
    a.pline(curve((8.5, 69), (11, 74), (13, 75)), ink(red), 1.6)


def lumi(a):
    night, glow = '#4A5AA8', '#E8FF5C'
    # antennae
    for flip in (False, True):
        for c, w in ((ink(night), 4.4), (night, 2.0)):
            p = curve((41, 22), (34, 10), (24, 7), (19, 13), (25, 16))
            a.line(p.mirror() if flip else p, c, w)
    # wings
    a.pair(blob((34, 76), (16, 64), (4, 69), (6, 82), (20, 88), (34, 86)), '#CFF2FF')
    a.pair(blob((34, 84), (18, 88), (12, 98), (21, 103), (35, 94)), '#A8E0F7')
    a.pline(curve((10, 74), (19, 77), (28, 80)), '#7FBEDD', 1.4)
    # glowing tail
    a.shape(sym((50, 80), (65, 85), (70, 99), (62, 113), (50, 116)), glow, dark='#F7C93B', out='#8A7A1A',
            inner=lambda: a.fill(el(47, 97, 9, 9), '#FCFFD0'))
    a.line(curve((31.5, 97), (50, 101.5), (68.5, 97)), '#B5A32A', 1.8)
    a.line(curve((35, 107), (50, 111), (65, 107)), '#B5A32A', 1.8)
    a.shape(sym((50, 72), (63, 75), (67, 85), (50, 91)), night)
    a.pair(limb(37, 80, 29, 85, 5.6), night, w=2.3)
    # head
    a.shape(sym((50, 18), (71, 22), (85, 43), (82, 63), (68, 76), (50, 79)), night,
            inner=lambda: a.fill(sym((50, 36), (66, 36), (77, 48), (74, 66), (50, 74)), '#FFE3C4'))
    a.gloss(32, 29, 6, 2.6, -38, 0.5)
    a.eyes(50, 54, 14, 6, 7.6, '#C9B82A')
    a.blush(50, 65, 20, 4, 2.4)
    a.mouth(50, 65, 'smile', 4.4)


def taro(a):
    skin, milk, pearl = '#8FD694', '#B79BEA', '#4B3364'
    # boba-cup shell with a straw
    a.line(seg((69, 36), (80, 5)), ink('#FF8FB5'), 8)
    a.line(seg((69, 36), (80, 5)), '#FF8FB5', 5)
    a.shape(sym((50, 33), (74, 38), (91, 62), (90, 88), (78, 106), (50, 110)), milk, off=(-3.4, -3.4),
            inner=lambda: [a.fill(el(x, y, 4.2), pearl) for x, y in (
                (14, 82), (20, 93), (29, 102), (86, 82), (80, 93), (71, 102), (13, 70), (87, 70))])
    a.line(curve((13, 60), (20, 45), (33, 37)), '#E4D6FF', 2.6)
    feet(a, skin, 110, 16, 8.5, 5.4)
    a.shape(sym((50, 77), (65, 81), (69, 96), (61, 108), (50, 110)), '#FFF0C9')
    a.line(curve((34, 90), (50, 93), (66, 90)), '#E2C27C', 1.6)
    a.line(curve((34, 100), (50, 103), (66, 100)), '#E2C27C', 1.6)
    a.pair(limb(33, 85, 22, 92, 10, 9), skin)
    # head under a clear dome lid
    a.shape(sym((50, 27), (68, 30), (81, 47), (79, 64), (67, 77), (50, 80)), skin)
    a.shape(blob((27, 33), (34, 18), (50, 12), (66, 18), (73, 33), (50, 37)), '#E6F7FF',
            inner=lambda: a.fill(blob((33, 33), (42, 23), (50, 26), (58, 22), (67, 33), (50, 40)), '#FFFDF6'))
    a.shape(rr(23, 31, 54, 6.4, 3.2), '#E6F7FF')
    a.gloss(38, 21, 4, 1.8, -42, 0.95)
    a.eyes(50, 56, 14, 5.8, 7.2, '#7A55C7')
    a.blush(50, 66, 22, 4.2, 2.5)
    a.mouth(50, 66, 'smile', 4.6)


def zap(a):
    body, cap, volt = '#3E4A78', '#D5DEEC', '#FFE14A'
    a.pair(rr(31, 104, 15, 10, 4), cap)
    a.shape(rr(38, 7, 24, 13, 4), cap)
    a.line(seg((46, 13.5), (54, 13.5)), ink(cap), 2)
    a.line(seg((50, 9.8), (50, 17.2)), ink(cap), 2)
    # arms: one flexing, one with a bolt
    a.shape(limb(22, 75, 10, 82, 7, 8), cap)
    a.shape(limb(78, 75, 88, 66, 7, 8), cap)
    a.shape(poly([(88, 67), (83, 51), (90, 52), (87, 38), (99, 56), (92, 55), (95, 67)], 1.2), volt)
    case = rr(19, 17, 62, 91, 17)

    def bands():
        a.fill(rr(0, 10, 100, 17.5, 0), volt)
        a.fill(rr(0, 73, 100, 60, 0), volt)
        a.fill(rr(69, 10, 14, 17.5, 0), shade(volt))
        a.fill(rr(69, 73, 14, 60, 0), shade(volt))
        a.line(seg((15, 27.5), (85, 27.5)), ink(body), 2)
        a.line(seg((15, 73), (85, 73)), ink(body), 2)
    a.shape(case, body, inner=bands)
    a.fill(rr(25, 22, 4.6, 78, 2.3), WHITE, 0.28)
    # charge meter
    a.shape(rr(33, 82, 34, 15, 5), '#27305A', w=2.2)
    for i, c in enumerate(('#7CF28A', '#7CF28A', '#7CF28A', '#4E5C92')):
        a.fill(rr(37 + i * 6.9, 85.6, 5.2, 7.8, 1.8), c)
    a.eyes(50, 47, 13.5, 6.2, 7.8, '#FFC629', white=True, line='#27305A')
    a.blush(50, 60, 21, 4.2, 2.4, '#FF8AA0', 0.75)
    a.mouth(50, 61, 'grin', 4.8)


def pudding(a):
    custard, caramel = '#FFD977', '#A8562A'
    # plate
    a.shape(el(50, 108, 45, 7.6), '#EAF3FF')
    a.fill(el(50, 106, 36, 4.4), '#C7D8F0')
    form = sym((50, 24), (66, 25), (74, 33), (81, 70), (89, 101), (78, 108), (50, 110))

    def top():
        a.fill(blob((0, 0), (100, 0), (100, 36), (82, 42), (77, 54), (71, 54), (67, 43), (58, 43), (54, 51),
                    (48, 51), (43, 42), (34, 43), (31, 57), (25, 57), (20, 43), (0, 40)), caramel)
        a.line(curve((15, 40), (25, 57), (31, 57), (34, 43), (43, 42), (48, 51), (54, 51), (58, 43), (67, 43),
                     (71, 54), (77, 54), (84, 40)), ink(caramel), 1.6)
    a.shape(form, custard, off=(-3.6, -3.4), inner=top)
    a.gloss(34, 33, 6, 2.4, -20, 0.6)
    # cream and cherry
    a.shape(scallop(50, 22, 14, 7, 7, 0.22, 10), '#FFFDF6')
    a.line(curve((51, 10), (54, 4), (61, 2)), '#4F8A3C', 2.2)
    a.shape(el(50, 14, 6.8, 6.4), '#F2405E')
    a.gloss(47.6, 11.6, 1.9, 1.2, -40, 0.95)
    a.eyes(50, 73, 16, 6, 7.4, '#B8621F')
    a.blush(50, 84, 26, 5, 3)
    a.mouth(50, 82, 'cat', 4.6)
    a.pair(el(19, 93, 6.4, 5, -30), custard)


def snowpuff(a):
    fur, skin, scarf = '#EEF7FF', '#7CB9F0', '#FF6F7D'
    feet(a, skin, 111, 13, 9.5, 5)
    a.shape(scallop(50, 92, 25, 18, 11, 0.12, 8), fur)
    a.pair(blob((28, 80), (14, 84), (8, 96), (14, 103), (24, 98), (33, 90)), fur)
    a.pair(el(13, 101, 5.6, 5), skin)
    # horns
    a.pair(blob((28, 25), (18, 18), (17, 6), (25, 10), (36, 18)), '#FFD98A')
    a.pline(curve((20.5, 14.5), (23, 15.5), (26, 14)), '#A8752C', 1.4)
    a.shape(scallop(50, 48, 34, 31, 14, 0.11), fur)
    a.shape(sym((50, 36), (60, 32), (73, 42), (73, 60), (62, 71), (50, 73)), skin)
    # forelock
    a.shape(blob((34, 24), (44, 15), (51, 20), (61, 14), (67, 25), (60, 38), (54, 31), (48, 41), (42, 31), (36, 37)), fur)
    a.eyes(50, 53, 12, 5.6, 7.2, '#2B5FC4')
    a.blush(50, 63, 17, 3.8, 2.2, '#FF8FB0', 0.8)
    a.mouth(50, 63.5, 'fang', 4.6)
    # scarf
    a.shape(blob((57, 82), (68, 84), (72, 103), (60, 105)), shade(scarf))
    a.shape(blob((27, 76), (50, 81), (73, 76), (77, 84), (50, 91), (23, 84)), scarf)
    a.line(seg((61, 98), (70, 96.5)), '#FFE1E5', 1.8)
    a.line(seg((36, 80.5), (35, 87.5)), '#FFE1E5', 1.8)
    a.line(seg((46, 82), (45.6, 89.6)), '#FFE1E5', 1.8)


ALL = {f.__name__: f for f in (
    mizu, botto, pipko, rexi, hootini, mochi, kenji, kumo, tako, sora,
    pebble, fizz, nori, bun, coco, lumi, taro, zap, pudding, snowpuff)}
