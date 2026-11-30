"""Buddies 48-60: Sher to Mizu Legend. All designs are original."""
from kit import *  # noqa: F401,F403
from crew_a import CREAM, GOLD, NAVY, RED, STEEL, WHITE, feet


def sher(a):
    fur, pale, kit, stripe = '#FFA245', '#FFF3DC', '#2FA88F', '#5A3340'
    # striped tail
    for c, w in ((ink(fur), 8.6), (fur, 5)):
        a.line(curve((31, 103), (16, 108), (7, 100), (9, 89)), c, w)
    a.line(seg((6.6, 101), (11, 98)), stripe, 2.6)
    a.line(seg((15, 108.4), (17, 104)), stripe, 2.6)
    # bat
    a.shape(poly([(80, 88), (92, 85), (88, 45), (79, 46)], [4, 4, 3, 3]).rot(8, 86, 80), '#F0CE96')
    a.line(seg((84, 82), (83, 52)).rot(8, 86, 80), '#C99A5C', 1.6)
    a.line(seg((89, 88), (90.6, 102)), ink(RED), 6.4)
    a.line(seg((89, 88), (90.6, 102)), RED, 3.6)
    # shoes, pads, jersey
    feet(a, '#E9EFF8', 112.4, 11, 8.6, 4)
    a.pair(rr(31, 95, 15.6, 16, 5), '#FFFDF6')
    a.pline(seg((35.6, 98), (35.6, 107.6)), '#B9C4DA', 1.6)
    a.pline(seg((41.6, 98), (41.6, 107.6)), '#B9C4DA', 1.6)
    a.shape(sym((50, 72), (65, 78), (70, 93), (66, 100), (50, 101)), kit,
            inner=lambda: a.fill(rr(0, 85, 100, 5, 0), GOLD))
    a.shape(limb(32, 83, 23, 91, 11, 10), kit)
    a.shape(limb(68, 83, 84, 92, 11, 10), kit)
    a.shape(el(21, 93, 6, 5.6), '#FFFDF6')
    a.shape(el(88, 95, 6.4, 6), '#FFFDF6')
    # head
    a.pair(el(22, 32, 10, 10), fur)
    a.pfill(el(22.5, 33, 5), pale)

    def marks():
        a.fill(el(36, 66, 18, 13), pale)
        a.fill(el(64, 66, 18, 13), pale)
        for y in (48, 57, 66):
            a.fill(poly([(8, y - 2), (25, y + 1), (8, y + 4)], 0.8), stripe)
            a.fill(poly([(92, y - 2), (75, y + 1), (92, y + 4)], 0.8), stripe)
    a.shape(sym((50, 24), (70, 27), (86, 45), (87, 62), (72, 76), (50, 79)), fur, inner=marks)
    # peaked cap
    a.shape(Path([('M', [(19, 38)]), ('C', [(19, 19), (33, 9), (50, 9)]), ('C', [(67, 9), (81, 19), (81, 38)]),
                  ('C', [(62, 32), (38, 32), (19, 38)]), ('Z', [])]), kit)
    a.shape(blob((21, 36), (50, 29.5), (79, 36), (84, 42), (68, 41), (50, 38.6), (32, 41), (16, 42)), shade(kit), dark=shade(shade(kit)))
    a.shape(el(50, 9.6, 3.6, 2.6), GOLD, w=2)
    a.fill(star(50, 21, 5.4, 5, 0.5, 0.6), GOLD)
    a.eyes(50, 52, 15.5, 5.8, 7.2, '#3F9F5F')
    a.shape(poly([(45.4, 60), (54.6, 60), (50, 65)], 1.8), '#E2637B', w=0)
    a.mouth(50, 68.6, 'fang', 4.4)
    a.blush(50, 66, 26, 4.2, 2.5)


def gajju(a):
    grey, pink, red, wood = '#93A6DC', '#FFB9CC', '#E84F6B', '#B8693E'
    # ears
    a.pair(blob((27, 31), (14, 24), (3, 33), (2.4, 51), (9, 66), (20, 69), (29, 58)), grey)
    a.pfill(blob((24, 38), (14, 32), (8, 39), (8, 51), (13, 60), (21, 58)), pink)
    feet(a, grey, 111, 14, 10, 5)
    a.shape(sym((50, 70), (68, 78), (76, 98), (66, 110), (50, 112)), grey)
    a.shape(blob((28, 77), (50, 83), (72, 77), (75, 84), (50, 93), (25, 84)), red, inner=lambda: (
        a.line(curve((26, 83.4), (50, 91), (74, 83.4)), GOLD, 2.2)))
    # head
    a.shape(sym((50, 15), (68, 17), (80, 34), (80, 56), (68, 72), (50, 76)), grey, off=(-3, -3.4))
    # brow ornament
    a.shape(poly([(29, 19), (50, 13), (71, 19), (60, 28), (50, 40), (40, 28)], 3), red)
    a.shape(poly([(50, 20), (55, 25.4), (50, 32.6), (45, 25.4)], 1.4), GOLD, w=2)
    a.fill(el(37.6, 21.8, 1.7), GOLD)
    a.fill(el(62.4, 21.8, 1.7), GOLD)
    a.shape(el(50, 11.6, 4.6, 4.6), GOLD, w=2.2)
    a.eyes(50, 47, 18, 6, 7.4, '#8B5CE0')
    a.blush(50, 58, 25, 4.4, 2.6)
    # tusks, trunk curling up
    a.pair(blob((38, 62), (34, 70), (39, 74), (44, 70), (44, 63)), '#FFF8E6', w=2.2)
    trunk = blob((42, 49), (58, 49), (58, 62), (57, 73), (62, 79), (69, 76), (70, 69), (77, 69), (78, 79), (68, 88),
                 (54, 86), (45, 75), (43, 62))
    a.shape(trunk, grey)
    for x1, y1, x2, y2 in ((44.6, 59, 55, 59), (45.4, 66, 55, 65), (48, 73.6, 56.6, 71)):
        a.line(curve((x1, y1), ((x1 + x2) / 2, y1 + 1.5), (x2, y2)), ink(grey), 1.5)
    # tabla pair
    a.shape(blob((17, 93), (46, 93), (48, 103), (42, 112), (22, 112), (15, 103)), '#C9D6E8')
    a.shape(poly([(56, 91), (81, 91), (85, 112), (53, 112)], [3, 3, 5, 5]), wood)
    for x in (20, 28, 36, 43):
        a.line(seg((x, 97), (x + 3, 109)), '#8894B4', 1.5)
    for x in (59, 66, 73, 80):
        a.line(seg((x, 95), (x, 110)), '#FFD9A0', 1.6)
    a.shape(el(31.5, 93, 16, 5), '#FFF4DE')
    a.shape(el(68.5, 91, 13.6, 4.4), '#FFF4DE')
    a.fill(el(32.5, 93.2, 6.4, 1.9), '#3B3455')
    a.fill(el(68.5, 91, 5.4, 1.6), '#3B3455')
    a.shape(limb(25, 79, 24, 88, 10, 10), grey)
    a.shape(limb(79, 79, 78, 86, 10, 10), grey)


def barish(a):
    skin, coat, leafc = '#5FD3B8', '#FFD23F', '#57B85C'
    feet(a, '#E8505F', 111, 12, 9.4, 5)
    # raincoat
    a.shape(sym((50, 70), (66, 76), (78, 105), (50, 109)), coat,
            inner=lambda: a.fill(rr(0, 102, 100, 10, 0), '#FFE88F'))
    a.line(seg((50, 80), (50, 107)), ink(coat), 1.8)
    for y in (87, 96):
        a.shape(el(55, y, 2.6), '#E8505F', w=1.7)
    # hood, eye bumps and face
    a.shape(sym((50, 28), (72, 31), (89, 50), (85, 69), (70, 80), (50, 83)), coat, off=(-3, -3.4))
    a.pair(el(31, 36, 14, 14), skin)
    a.shape(sym((50, 37), (64, 36), (80, 49), (79, 63), (66, 74), (50, 77)), skin,
            inner=lambda: a.fill(el(50, 74, 24, 12), '#D8F8D0'))
    a.pfill(el(31, 36.4, 9.8, 10), WHITE)
    a.eyes(50, 37.4, 19, 6.4, 7.6, '#E86FA0')
    a.pfill(el(47, 51, 1, 0.8), ink(skin))
    a.blush(50, 59, 24, 4.2, 2.5)
    a.mouth(50, 60.6, 'grin', 6)
    # lotus-leaf umbrella
    a.line(curve((88, 101), (89, 62), (78, 18)), ink(leafc), 6)
    a.line(curve((88, 101), (89, 62), (78, 18)), '#8FDB74', 3)
    canopy = blob((9, 20), (14, 9), (34, 3), (56, 2), (79, 5), (94, 14), (98, 24), (88, 21), (78, 23), (66, 18),
                  (54, 20), (42, 16), (30, 19), (20, 17))
    a.shape(canopy, leafc, off=(-2.6, -3.6))
    for pts in (((60, 5), (38, 8), (22, 13)), ((60, 5), (52, 9), (45, 14)), ((60, 5), (66, 10), (68, 15.5)),
                ((60, 5), (80, 10), (91, 18))):
        a.line(curve(*pts), '#A9E88C', 1.7)
    # raindrops
    a.shape(drop(8, 37, 48, 7.4), '#6FD6FF', w=2)
    a.shape(drop(95, 48, 58, 7), '#6FD6FF', w=2)
    a.shape(drop(10, 69, 79, 7), '#6FD6FF', w=2)
    a.shape(limb(30, 84, 20, 93, 11, 10), coat)
    a.shape(el(18, 95, 5.2), skin)
    a.shape(limb(70, 84, 83, 90, 11, 10), coat)
    a.shape(el(86.6, 90.6, 5.4), skin)


def kettle(a):
    copper, dark, brass = '#E8875A', '#3A2F4F', '#FFD071'
    # arched handle, spout
    a.line(arc(50, 33, 29, 188, 352, 25), ink(dark), 8.6)
    a.line(arc(50, 33, 29, 188, 352, 25), '#6B5A8C', 4.6)
    a.shape(poly([(78, 62), (91, 46), (88, 41), (99, 41), (97, 53), (85, 80)], [2, 4, 1.4, 1.4, 4, 3]), copper)
    # feet, arms
    a.pair(rr(29, 104, 16, 10, 4), dark)
    body = Path([('M', [(27, 30)]), ('L', [(73, 30)]), ('C', [(84, 42), (91, 66), (86, 106)]),
                 ('C', [(66, 110), (34, 110), (14, 106)]), ('C', [(9, 66), (16, 42), (27, 30)]), ('Z', [])])
    a.shape(body, copper, off=(-4, -3.4), inner=lambda: (
        a.fill(rr(0, 91, 100, 6, 0), brass), a.line(seg((8, 91), (92, 91)), ink(copper), 1.6),
        a.line(seg((8, 97), (92, 97)), ink(copper), 1.6)))
    a.fill(blob((24, 44), (28, 38), (31, 40), (26, 52), (23, 70), (19.6, 70)), WHITE, 0.5)
    # lid
    a.shape(sym((50, 14), (66, 18), (75, 28), (70, 32), (50, 33.4)), brass)
    a.shape(el(50, 12.4, 5.4, 4.6), '#E4574F')
    # screen face
    a.shape(rr(24, 45, 52, 35, 13), dark, dark='#2A2140', w=2.3)
    a.led_eyes(50, 59, 12.5, 7.6, 11.5, '#FFD86B')
    a.blush(50, 69, 18, 3.6, 1.7, '#FF8A70', 0.9)
    a.mouth(50, 69.6, 'smile', 4, '#FFD86B')
    for x in (27, 38.5, 50, 61.5, 73):
        a.fill(el(x, 102, 1.4), ink(copper))
    # holding a little glass of chai
    a.shape(limb(15, 82, 8.6, 91, 7, 8), '#8C7BB5')
    a.shape(el(8.4, 94, 5.6), brass)
    a.shape(limb(85, 84, 82, 93, 7, 8), '#8C7BB5')
    a.shape(poly([(77, 87), (94, 87), (91.6, 108), (79.4, 108)], 2.2), '#E6F6FF',
            inner=lambda: a.fill(rr(70, 92, 30, 20, 0), '#C67A45'))
    a.line(seg((82, 93), (82.8, 104)), WHITE, 1.6, 0.7)
    a.shape(el(78, 99, 5.2), brass)


def tiffin(a):
    steel, c1, c2, c3 = '#D3DDEC', '#FF8C5A', '#4FC5B8', '#FFCB4F'
    # frame, handle and clip
    a.line(arc(50, 22, 15, 184, 356, 15), ink(steel), 8)
    a.line(arc(50, 22, 15, 184, 356, 15), steel, 4.2)
    a.pair(rr(31, 105, 15, 9.4, 4), '#5B6A96')
    a.pair(rr(9.4, 30, 8.4, 70, 3.6), '#8D9CC4')
    for y, c, h in ((83, c3, 24), (46, c2, 38), (25, c1, 22)):
        a.shape(rr(15, y, 70, h, 8), c, off=(-4, -3),
                inner=lambda y=y, h=h: a.fill(rr(20, y + 5, 4.4, h - 10, 2.2), WHITE, 0.5))
    for y in (46, 83):
        a.shape(rr(12.6, y - 2.6, 74.8, 5.6, 2.8), steel, w=2.2)
    a.shape(rr(20, 18, 60, 9.4, 4.4), steel)
    a.shape(el(50, 17, 5, 3.6), c1, w=2.2)
    # face on the middle tier
    a.eyes(50, 62, 15, 6, 7.4, '#E8683A')
    a.blush(50, 73, 23.5, 4.4, 2.5, '#FF7F8F', 0.8)
    a.mouth(50, 73, 'grin', 4.8)
    # patterns
    for x in (32, 41, 50, 59, 68):
        a.fill(star(x, 35.4, 3, 4, 0.5, 0.5), '#FFF0C4')
    for x in (32, 44, 56, 68):
        a.line(arc(x, 93, 4, 200, 340), '#E8683A', 2.1)
        a.fill(el(x, 98.6, 1.6), '#E8683A')
    # arms: a spoon in one, a wave from the other
    a.line(seg((90, 92), (95, 70)), ink(steel), 4.8)
    a.line(seg((90, 92), (95, 70)), steel, 2.4)
    a.shape(el(95, 62, 4, 6.6, 10), steel, w=2.2)
    a.shape(limb(85, 82, 88, 91, 7, 7.6), '#8D9CC4')
    a.shape(el(90, 93, 5.4), c2)
    a.shape(limb(15, 80, 7.6, 70, 7, 7.6), '#8D9CC4')
    a.shape(el(7, 67, 5.4), c2)


def mor(a):
    blue, teal, green, gold = '#3F7BE8', '#22B8B0', '#5FD08A', '#FFD35C'
    # fan of feathers
    for ang in (-78, 78, -52, 52, -26, 26, 0):
        f = Path([('M', [(50, 78)]), ('C', [(36, 50), (36, 14), (50, 5)]), ('C', [(64, 14), (64, 50), (50, 78)]), ('Z', [])])
        # Side feathers are shorter, because the box is narrower than it is tall.
        k = 0.94 - abs(ang) / 78 * 0.30
        f = f.scale(1 - abs(ang) / 78 * 0.1, k, 50, 78).rot(ang * 0.9, 50, 76)
        a.shape(f, green if ang % 52 else teal, off=(-1.6, -2))
        a.fill(el(50, 20, 6, 7.4).scale(1, k, 50, 78).rot(ang * 0.9, 50, 76), gold)
        a.fill(el(50, 20.6, 3.7, 4.6).scale(1, k, 50, 78).rot(ang * 0.9, 50, 76), '#2A3F9E')
    # legs with ankle bells, one lifted
    a.line(seg((43, 104), (43, 112)), ink(gold), 5.6)
    a.line(seg((43, 104), (43, 112)), '#FFB347', 2.8)
    a.line(seg((57, 103), (65, 108), (63, 113)), ink(gold), 5.6)
    a.line(seg((57, 103), (65, 108), (63, 113)), '#FFB347', 2.8)
    a.shape(rr(38.6, 106, 9, 4, 1.9), gold, w=1.8)
    a.shape(sym((50, 70), (62, 78), (69, 94), (60, 106), (50, 108)), blue,
            inner=lambda: a.fill(el(50, 98, 11, 14), '#7FB4FF'))
    a.shape(blob((36, 82), (24, 80), (13, 85), (11, 93), (22, 95), (35, 95)), teal)
    a.shape(blob((64, 82), (76, 76), (87, 77), (91, 84), (80, 91), (66, 95)), teal)
    # necklace
    a.line(curve((37, 81), (50, 89), (63, 81)), gold, 2.6)
    a.shape(el(50, 89.4, 3.2), RED, w=1.9)
    # crown feathers and head
    for x, y in ((40, 24), (50, 20), (60, 24)):
        a.line(seg((50, 38), (x, y)), ink(blue), 2.6)
        a.shape(el(x, y, 3.8, 4.4), gold, w=2)
    a.shape(sym((50, 34), (65, 37), (76, 52), (74, 65), (63, 76), (50, 79)), blue,
            inner=lambda: (a.fill(el(38, 57, 12, 12.6), WHITE), a.fill(el(62, 57, 12, 12.6), WHITE)))
    a.gloss(36, 42.6, 4, 1.8, -40)
    a.eyes(50, 57, 11.6, 5.6, 7, '#1F9D8F')
    a.blush(50, 68, 16.5, 3.6, 2.1)
    a.shape(poly([(45, 63), (55, 63), (50, 71)], 1.8), '#FFA53D', w=2.2)


def ret(a):
    sand, pale, red, teal = '#E3B272', '#FFEBC6', '#E84F6B', '#2FB5A8'
    # two humps behind, tail
    a.line(curve((82, 92), (92, 94), (94, 104)), ink(sand), 4.6)
    a.shape(el(94, 106, 3, 4), '#8A5A38', w=2)
    a.shape(blob((19, 88), (22, 66), (33, 60), (42, 70), (50, 76), (58, 70), (67, 60), (78, 66), (82, 88), (50, 96)), sand)
    for x in (25, 39, 61, 75):
        a.shape(rr(x - 5.4, 97, 10.8, 17, 4.6), sand if x in (39, 61) else shade(sand))
        a.fill(rr(x - 4.2, 109.6, 8.4, 3.2, 1.2), '#8A5A38')
    a.shape(sym((50, 76), (76, 79), (84, 92), (76, 104), (50, 106)), sand,
            inner=lambda: a.fill(el(50, 106, 22, 10), pale))
    # patterned blanket with tassels
    a.shape(poly([(17, 79), (31, 77), (33, 98), (15, 98)], 2), red)
    a.shape(poly([(83, 79), (69, 77), (67, 98), (85, 98)], 2), red)
    for f in (False, True):
        for p, c, w in ((seg((17, 84), (31.6, 83)), GOLD, 2), (seg((16, 93), (32.4, 93)), teal, 2.4)):
            a.line(p.mirror() if f else p, c, w)
        d = poly([(24, 85.6), (27.4, 88.6), (24, 91.6), (20.6, 88.6)], 0.6)
        a.fill(d.mirror() if f else d, GOLD)
        for x in (18, 24, 30):
            t = seg((x, 99.4), (x, 102.6))
            a.line(t.mirror() if f else t, GOLD, 2.6)
    # ears, long face
    a.pair(blob((27, 34), (17, 30), (12, 21), (21, 20), (31, 25)), sand)
    head = sym((50, 18), (66, 20), (76, 36), (74, 52), (77, 66), (68, 78), (50, 81))
    a.shape(head, sand, off=(-3, -3.4), inner=lambda: a.fill(sym((50, 56), (66, 57), (80, 66), (68, 83), (50, 86)), pale))
    # turban with a feathered pin
    a.shape(blob((61, 12), (63, 4), (71, 1.8), (71, 9), (66, 16)), '#6FE0F2', w=2.2)
    a.shape(blob((24, 29), (21, 17), (34, 8), (50, 6), (66, 8), (79, 17), (76, 29), (50, 23)), red, inner=lambda: (
        a.line(curve((20, 22), (42, 12), (70, 6)), GOLD, 2.8),
        a.line(curve((28, 29), (54, 17), (82, 16)), teal, 2.8)))
    a.shape(el(62, 16, 4.2), GOLD, w=2)
    a.eyes(50, 44, 15, 5.8, 7.2, '#8A5A2E')
    # long lashes
    a.pline(seg((29.6, 40), (25.4, 37.6)), '#1D2142', 2)
    a.pline(seg((29, 43.8), (24.6, 43)), '#1D2142', 2)
    a.blush(50, 55, 21, 4, 2.4)
    a.pfill(el(44, 63, 2, 1.5, 30), ink(sand))
    a.mouth(50, 70, 'smirk', 6)


def shila(a):
    fur, rosette, ice = '#EAF0FA', '#7F8CB3', '#7FDCFF'
    # long thick tail
    tail = blob((62, 103), (79, 106), (89, 96), (85, 82), (83, 68), (91, 60), (99, 68), (97, 80), (98.4, 98), (86, 113), (66, 114))

    def rings():
        for p in (((80, 74), (99, 78)), ((82, 85), (100, 90)), ((82, 99), (95, 106))):
            a.line(seg(*p), rosette, 3.6)
        a.fill(el(91, 61, 10, 7), rosette)
    a.shape(tail, fur, inner=rings)
    feet(a, fur, 111, 12, 8.4, 5)
    a.shape(sym((50, 70), (65, 78), (71, 96), (64, 109), (50, 111)), fur, inner=lambda: (
        a.fill(el(50, 98, 13, 16), WHITE),
        [a.line(el(x, y, 2.4, 2), rosette, 1.8) for x, y in ((33, 92), (31, 101), (67, 92), (69, 101))]))
    # rounded ears, head
    a.pair(el(22, 28, 10, 9.6), fur)
    a.pfill(el(22.5, 29, 5, 4.6), rosette)

    def spots():
        for x, y, r in ((37, 27, 3), (63, 27, 3), (50, 23, 2.6), (43, 34, 2.2), (57, 34, 2.2),
                        (21, 43, 2.8), (79, 43, 2.8), (18, 53, 2.2), (82, 53, 2.2)):
            a.line(el(x, y, r, r * 0.8), rosette, 1.9)
        a.fill(el(37, 67, 17, 12), WHITE)
        a.fill(el(63, 67, 17, 12), WHITE)
    a.shape(sym((50, 18), (70, 21), (86, 41), (90, 61), (73, 76), (50, 79)), fur, off=(-3, -3.4), inner=spots)
    a.eyes(50, 51, 16, 6, 7.4, '#3FB8F0')
    a.pline(curve((27.4, 45), (24.4, 42.6), (22, 42.4)), '#1D2142', 1.9)
    a.shape(poly([(45.4, 59), (54.6, 59), (50, 64)], 1.8), '#F28BA8', w=0)
    a.mouth(50, 68, 'cat', 4.6)
    a.blush(50, 64, 26, 4.2, 2.5)
    # woven collar and an ice crystal
    a.shape(blob((30, 76), (50, 81.4), (70, 76), (72, 82), (50, 88.4), (28, 82)), '#7A5CC9', inner=lambda: [
        a.fill(el(x, y, 1.5), GOLD) for x, y in ((35, 81.2), (42, 83.4), (58, 83.4), (65, 81.2))])
    a.shape(poly([(50, 84), (56.4, 90.6), (50, 101), (43.6, 90.6)], 1.2), ice, w=2.3)
    a.line(seg((45.6, 90.6), (54.4, 90.6)), '#E6FBFF', 1.5)


def nebula(a):
    deep, belly, pink = '#5B45B8', '#B9A5FF', '#FF8FD8'
    # starry spout
    a.line(curve((50, 24), (49, 15), (38, 8), (30, 14)), '#8FF0FF', 4)
    a.line(curve((50, 24), (51, 15), (62, 8), (70, 14)), '#8FF0FF', 4)
    a.shape(star(29, 18, 6.4, 5, 0.5, 1.4, -8), GOLD, w=2.2)
    a.shape(star(71, 18, 6.4, 5, 0.5, 1.4, 8), GOLD, w=2.2)
    a.shape(star(50, 8.4, 6.6, 5, 0.5, 1.4), '#FFF0A8', w=2.2)
    # flukes
    a.shape(blob((74, 92), (82, 86), (82, 73), (76, 63), (88, 64), (92, 69), (98.4, 62), (97, 74), (92, 84), (91, 98),
                 (78, 106)), deep, inner=lambda: a.fill(poly([(72, 60), (100, 60), (100, 72), (80, 76)]), pink))
    # whale body
    body = blob((50, 24), (71, 28), (87, 48), (90, 74), (82, 98), (64, 110), (36, 110), (17, 98), (9, 74), (13, 48), (29, 28))

    def sky():
        a.fill(blob((0, 34), (24, 32), (44, 23), (64, 27), (100, 20), (100, 33), (72, 40), (46, 35), (22, 47), (0, 52)), '#8A5CE0')
        a.fill(blob((0, 40), (24, 38), (42, 30), (36, 35), (20, 45), (0, 50)), pink)
        for x, y, r in ((31, 31, 2.6), (71, 36, 3), (80, 54, 2.2), (20, 56, 2.2), (60, 31, 1.8), (45, 41, 1.8)):
            a.fill(star(x, y, r, 4, 0.36, 0.2), WHITE)
        for x, y in ((39, 35), (66, 44), (25, 45), (77, 46), (53, 37)):
            a.fill(el(x, y, 0.9), '#FFF3B8')
        a.fill(sym((50, 79), (68, 76), (95, 84), (80, 116), (50, 120)), belly)
        for p in (((35, 88), (36, 98), (39, 108)), ((50, 88), (50, 99), (50, 110)), ((65, 88), (64, 98), (61, 108))):
            a.line(curve(*p), '#8F78E0', 1.9)
    a.shape(body, deep, off=(-3.8, -4), inner=sky)
    a.eyes(50, 63, 22, 6.8, 8.4, '#7FF0FF')
    a.blush(50, 75.4, 31, 5, 3, pink, 0.75)
    a.mouth(50, 72.4, 'smile', 8)
    # flippers and a planet ring
    a.shape(blob((17, 82), (6, 84), (1.8, 96), (8, 103), (18, 99), (25, 90)), deep)
    a.shape(blob((78, 88), (86, 92), (91, 102), (84, 108), (75, 103), (71, 94)), deep)
    a.shape(el(92, 48, 5.6, 5.6), '#FFB25C', w=2.2)
    a.line(arc(92, 48, 7, -20, 200, 2.4).rot(-16, 92, 48), '#FFF0C4', 2)


def quartz(a):
    main, light, deep, glow = '#E58AE8', '#FFD3F7', '#A85CD6', '#8FF5FF'
    # crystals on the shoulders and back
    for pts, c in (([(16, 70), (8, 48), (17, 40), (26, 56), (28, 72)], '#8FB8FF'),
                   ([(84, 70), (92, 48), (83, 40), (74, 56), (72, 72)], '#8FB8FF')):
        a.shape(poly(pts, 1.4), c)
    a.pair(poly([(28, 99), (46, 99), (46, 114), (24, 114)], 3), deep)

    def torso():
        a.fill(poly([(50, 70), (80, 70), (80, 110), (60, 110)]), shade(main))
        a.fill(poly([(28, 72), (50, 72), (40, 90)]), light)
    a.shape(poly([(31, 72), (69, 72), (77, 89), (66, 106), (34, 106), (23, 89)], 3), main, inner=torso)
    a.shape(poly([(50, 82), (57, 89), (50, 100), (43, 89)], 1), glow, w=2.2)
    a.line(seg((45, 89), (55, 89)), WHITE, 1.4)
    # fists
    fist = poly([(6, 82), (18, 77), (27, 86), (24, 100), (10, 102), (2.4, 92)], 2.6)
    a.pair(fist, main)
    a.pfill(poly([(7, 84), (17, 79.4), (13, 91)]), light)
    # crown of crystals
    for pts, c in (([(31, 30), (25, 13), (33, 6), (42, 26)], '#8FB8FF'),
                   ([(69, 30), (75, 13), (67, 6), (58, 26)], '#8FB8FF'),
                   ([(40, 27), (42, 9), (50, 2), (58, 9), (60, 27)], glow)):
        a.shape(poly(pts, 1), c, off=(-3.4, -1))
    a.line(seg((47, 10), (46.4, 22)), WHITE, 1.6, 0.9)
    # faceted head
    head = poly([(32, 23), (68, 23), (86, 40), (87, 58), (72, 78), (28, 78), (13, 58), (14, 40)], 4)

    def facets():
        a.fill(poly([(68, 20), (95, 38), (92, 62), (72, 82), (64, 74), (80, 56), (78, 42)]), shade(main))
        a.fill(poly([(32, 23), (14, 40), (28, 45), (44, 32)]), light)
        a.fill(poly([(32, 23), (68, 23), (56, 33), (44, 32)]), tint(main, 0.35))
        a.fill(poly([(13, 58), (28, 78), (34, 70), (22, 56)]), tint(main, 0.2))
    a.shape(head, main, inner=facets)
    a.eyes(50, 54, 15.5, 6, 7.4, '#7A3FE0')
    a.blush(50, 65, 24, 4.2, 2.5, '#FF5CA8', 0.55)
    a.mouth(50, 65, 'smile', 4.8)


def tsuru(a):
    white, gold, red, navy = '#FFFDF6', '#FFC93F', '#E5405A', '#2E3A78'
    # spread wings with gold and navy tips
    wing = blob((32, 72), (20, 58), (8, 41), (2.6, 46), (4, 56), (1.8, 63), (6, 71), (5, 79), (13, 84), (16, 91), (32, 92), k=0.9)

    def tips():
        a.fill(poly([(0, 38), (10, 38), (12, 60), (14, 78), (20, 94), (0, 94)]), navy)
        a.line(seg((11, 40), (13, 60), (15, 78), (21, 95)), gold, 2.4)
    a.shape(wing, white, inner=tips)
    a.shape(wing.mirror(), white, inner=lambda: (
        a.fill(poly([(100, 38), (90, 38), (88, 60), (86, 78), (80, 94), (100, 94)]), navy),
        a.line(seg((89, 40), (87, 60), (85, 78), (79, 95)), gold, 2.4)))
    # legs
    for x in (43, 57):
        a.line(seg((x, 104), (x, 112)), ink(navy), 5)
        a.line(seg((x - 5, 113), (x, 111), (x + 5, 113)), ink(navy), 3.4)
    # lamellar armour
    a.shape(sym((50, 68), (66, 76), (73, 96), (65, 107), (50, 109)), red, inner=lambda: (
        [a.line(curve((24, y), (50, y + 3.4), (76, y)), gold, 2) for y in (88, 95, 102)],
        a.fill(poly([(46, 84), (54, 84), (55, 112), (45, 112)]), navy)))
    a.pair(poly([(20, 77), (37, 74), (37, 86), (17, 91)], 3), gold)
    a.pline(seg((20.6, 82.6), (36, 79.6)), ink(gold), 1.5)
    # head
    a.shape(sym((50, 24), (68, 28), (80, 46), (78, 62), (66, 75), (50, 78)), white, off=(-3, -3.4))
    # crested helmet
    a.shape(blob((44, 28), (31, 24), (18, 14), (14, 2), (25, 8), (36, 10), (46, 17)), gold)
    a.shape(blob((56, 28), (69, 24), (82, 14), (86, 2), (75, 8), (64, 10), (54, 17)), gold)
    a.shape(Path([('M', [(17, 46)]), ('C', [(18, 28), (31, 18), (50, 18)]), ('C', [(69, 18), (82, 28), (83, 46)]),
                  ('C', [(70, 39), (60, 37), (50, 37)]), ('C', [(40, 37), (30, 39), (17, 46)]), ('Z', [])]), red,
            inner=lambda: (a.line(curve((18, 41), (50, 31), (82, 41)), gold, 2.6),
                           a.line(seg((36, 20), (33, 35)), shade(red), 1.8),
                           a.line(seg((64, 20), (67, 35)), shade(red), 1.8)))
    a.shape(el(50, 21, 9.4, 9.4), gold)
    a.shape(el(50, 21, 4.8, 4.8), '#FF6B5C', w=1.9)
    a.eyes(50, 53, 14, 6, 7.4, '#E0A020')
    a.pline(curve((27.6, 48), (24.4, 45), (22.4, 45)), red, 2.2)
    a.blush(50, 64, 20, 4, 2.4)
    a.shape(poly([(44.4, 59.6), (55.6, 59.6), (50, 71.6)], 1.8), navy)
    # folding fan
    import math
    cx, cy = 79, 108
    arc_pts = [(cx + 23 * math.cos(math.radians(t)), cy + 23 * math.sin(math.radians(t))) for t in range(-140, -19, 24)]
    a.shape(poly([(cx, cy)] + arc_pts, [2] + [1.4] * len(arc_pts)), gold,
            inner=lambda: (a.line(arc(cx, cy, 15, -145, -15), red, 4.4),
                           [a.line(seg((cx, cy), p), ink(gold), 1.3) for p in arc_pts[1:-1]]))


def aqua_rex(a):
    teal, deep, pale, gold = '#20B5C9', '#2459B8', '#C9FBF2', '#FFCB45'
    # coiled tail with a wave fluke
    a.shape(blob((60, 98), (77, 101), (88, 92), (86, 79), (94, 76), (99, 88), (94, 105), (76, 115), (58, 113)), teal,
            inner=lambda: a.line(curve((62, 109), (80, 108), (92, 94), (91, 80)), pale, 3.4))
    a.shape(blob((87, 82), (79, 76), (80, 64), (87, 69), (91, 60), (95, 69), (99, 66), (98, 78)), deep)
    # fin wings
    wing = blob((31, 75), (19, 60), (4, 52), (6, 63), (2, 71), (9, 77), (7, 87), (18, 87), (30, 91), k=0.75)
    a.pair(wing, deep)
    a.pline(curve((8, 56), (19, 67), (29, 80)), '#7FE4FF', 1.9)
    a.pline(seg((6.4, 71), (19, 74)), '#7FE4FF', 1.7)
    feet(a, teal, 111, 13, 9.6, 5)
    a.shape(sym((50, 68), (67, 77), (73, 96), (64, 110), (50, 112)), teal,
            inner=lambda: (a.fill(el(50, 98, 15, 18), pale),
                           [a.line(curve((36, y), (50, y + 3), (64, y)), '#7FD8CF', 1.9) for y in (91, 98, 105)]))
    # golden collar with a pearl
    a.shape(blob((29, 77), (50, 82), (71, 77), (74, 85), (50, 94), (26, 85)), gold)
    a.shape(el(50, 88, 5.6, 5.6), '#F4FBFF', w=2.2)
    a.gloss(48.4, 86.4, 1.6, 1, -40, 1)
    # ear fins, antlers, head
    a.pair(poly([(21, 42), (5, 30), (8, 41), (2.6, 46), (9, 52), (7, 60), (22, 58)], 2), deep)
    a.pline(seg((10, 36), (20, 46)), '#7FE4FF', 1.6)
    for f in (False, True):
        for c, w in ((ink(gold), 6.4), (gold, 3.4)):
            for p in (curve((33, 25), (25, 18), (20, 5)), curve((25.4, 18.4), (17, 18), (12, 13))):
                a.line(p.mirror() if f else p, c, w)
    a.shape(sym((50, 17), (69, 21), (82, 40), (82, 55), (84, 64), (70, 76), (50, 79)), teal, off=(-3, -3.4),
            inner=lambda: (a.fill(sym((50, 57), (70, 58), (88, 66), (70, 82), (50, 84)), pale),
                           a.fill(el(27, 34, 2.6, 2), deep), a.fill(el(73, 34, 2.6, 2), deep)))
    # crown
    a.shape(poly([(34, 27), (31, 9), (41, 17), (50, 4), (59, 17), (69, 9), (66, 27), (50, 30)], 1.8), gold)
    a.shape(drop(50, 13, 24, 7.6), '#4FC8FF', w=2)
    a.fill(el(39, 22, 1.7), RED)
    a.fill(el(61, 22, 1.7), RED)
    a.eyes(50, 47, 16, 6.2, 7.6, '#FFD23F')
    a.pline(curve((28, 41), (25, 37.6), (21.6, 37)), deep, 2.3)
    a.pfill(el(45, 61, 1.6, 1.3), ink(teal))
    a.blush(50, 60, 26, 4.2, 2.5)
    a.mouth(50, 67, 'fang', 5.6)
    # whiskers
    for c, w in ((ink(gold), 4), (gold, 1.9)):
        a.pline(curve((28, 66), (18, 70), (11, 66)), c, w)
    a.pair(limb(32, 86, 25, 94, 9, 8), teal)


def mizu_legend(a):
    blue, gold, deep, red = '#4FCBEF', '#FFC636', '#E39A1E', '#E5405A'
    # halo of light
    halo = star(50, 48, 45.6, 16, 0.84, 1.6)
    a.shape(halo, '#FFE9A0', dark='#FFD35C', out='#C98A1E', w=2.2)
    a.fill(el(50, 48, 33), '#FFF8DC')
    # cape
    a.shape(sym((50, 72), (70, 76), (90, 108), (74, 105), (62, 111), (50, 107)), red)
    feet(a, gold, 111, 10.4, 8.6, 5)
    # gold armour
    a.shape(sym((50, 74), (65, 79), (70, 96), (67, 107), (50, 109)), gold, inner=lambda: (
        a.line(curve((30, 100), (50, 103.6), (70, 100)), deep, 2.1),
        a.line(seg((50, 92), (50, 110)), deep, 1.9)))
    a.shape(drop(50, 78, 93, 10.6), '#8FF0FF', w=2.2)
    a.gloss(48, 88, 1.8, 1.1, -50, 1)
    a.shape(rr(31, 94, 38, 5.6, 2.4), red, w=2.2)
    a.pair(limb(27, 85, 20, 94, 9, 8.6), blue)
    a.pair(poly([(15, 77), (34, 73.6), (35, 85), (12, 91)], 3.4), gold)
    a.pline(seg((15.6, 83), (33.6, 79.4)), deep, 1.7)
    a.pair(el(18.4, 97, 6, 5.6), gold)
    # droplet head
    head = Path([('M', [(50, 13)]),
                 ('C', [(56, 24), (84, 34), (84, 58)]), ('C', [(84, 76), (69, 86), (50, 86)]),
                 ('C', [(31, 86), (16, 76), (16, 58)]), ('C', [(16, 34), (44, 24), (50, 13)]), ('Z', [])])
    a.shape(head, blue)
    # helmet: neck guards, dome, crest
    a.pair(poly([(13, 47), (24, 46), (21, 68), (7, 71)], 3), gold)
    a.pline(seg((12.4, 54.4), (21.6, 53.6)), deep, 1.6)
    a.pline(seg((10.6, 62.4), (20.6, 61.4)), deep, 1.6)
    dome = Path([('M', [(50, 9)]), ('C', [(57, 22), (80, 28), (85, 50)]), ('C', [(72, 42), (60, 41), (50, 41)]),
                 ('C', [(40, 41), (28, 42), (15, 50)]), ('C', [(20, 28), (43, 22), (50, 9)]), ('Z', [])])
    a.shape(dome, gold, off=(-3, -2.4), inner=lambda: (
        a.line(curve((16, 46), (50, 35.6), (84, 46)), red, 3),
        a.line(curve((45, 22), (38, 30), (35, 38)), deep, 1.7),
        a.line(curve((55, 22), (62, 30), (65, 38)), deep, 1.7)))
    a.shape(blob((44, 34), (30, 31), (16, 21), (11, 5), (23, 13), (34, 17), (46, 23)), '#FFE27A', out=ink(gold))
    a.shape(blob((56, 34), (70, 31), (84, 21), (89, 5), (77, 13), (66, 17), (54, 23)), '#FFE27A', out=ink(gold))
    a.shape(poly([(50, 18), (58.6, 28.4), (50, 40), (41.4, 28.4)], 1.8), '#5CE0FF', w=2.4)
    a.gloss(47.4, 26, 2.4, 1.3, -50, 1)
    a.eyes(50, 60, 14.5, 6, 7.4, '#FFC636')
    a.pline(curve((28, 54.6), (25, 52), (22.4, 52.4)), '#1D2142', 2.1)
    a.blush(50, 71, 23, 4.2, 2.5)
    a.mouth(50, 71.4, 'smile', 5)


ALL = {f.__name__: f for f in (
    sher, gajju, barish, kettle, tiffin, mor, ret, shila, nebula, quartz, tsuru, aqua_rex, mizu_legend)}
