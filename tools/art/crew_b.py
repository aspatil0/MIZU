"""Buddies 21-40: Chai to Masala. All designs are original."""
from kit import *  # noqa: F401,F403
from crew_a import CREAM, GOLD, NAVY, RED, STEEL, WHITE, feet, sword


def chai(a):
    drag, cup, tea = '#E8A15C', '#FFF8EC', '#B5652F'
    # steam-curl tail
    a.shape(blob((74, 72), (88, 66), (92, 53), (85, 47), (83, 55), (76, 60), (66, 64)), drag)
    a.shape(leaf(86, 50, 93, 35, 10), '#D9533F', w=2.2)
    # wings, horns and ears
    a.pair(blob((27, 60), (13, 49), (3, 52), (7, 60), (5, 68), (14, 68), (20, 74), (30, 72)), '#D9533F')
    a.pair(blob((34, 22), (26, 15), (25, 4), (33, 7), (43, 17)), '#FFE7B5')
    a.pair(blob((21, 40), (10, 34), (8, 25), (18, 25), (27, 31)), drag)
    # head
    a.shape(sym((50, 15), (68, 19), (80, 37), (81, 57), (69, 73), (50, 77)), drag,
            inner=lambda: (a.fill(sym((50, 52), (70, 54), (82, 64), (70, 80), (50, 82)), '#FFE3B8'),
                           a.fill(blob((44, 10), (50, 34), (56, 10)), '#D9533F')))
    a.gloss(32, 29, 5.4, 2.5, -40)
    a.eyes(50, 46, 15, 5.8, 7.2, '#47A06B')
    a.blush(50, 58, 23, 4.2, 2.5)
    a.pfill(el(46, 56.6, 1.4, 1.1), ink(drag))
    a.mouth(50, 63, 'fang', 4.8)
    # cup
    a.line(arc(85, 92, 9.5, -90, 100), ink(cup), 8)
    a.line(arc(85, 92, 9.5, -90, 100), '#E5DCEB', 3.2)
    body = Path([('M', [(13, 80)]), ('L', [(87, 80)]), ('C', [(87, 101), (74, 112), (50, 112)]),
                 ('C', [(26, 112), (13, 101), (13, 80)]), ('Z', [])])
    a.shape(body, cup, inner=lambda: (
        a.fill(blob((0, 94), (25, 90), (50, 95), (75, 90), (100, 94), (100, 100), (75, 96), (50, 101), (25, 96),
                    (0, 100)), '#4FB8C4'),
        [a.fill(star(x, 105, 2.4, 4, 0.45, 0.4), '#D9533F') for x in (36, 50, 64)]))
    a.shape(el(50, 80, 37.5, 5.8), tea)
    a.pair(el(31, 79, 6, 5), drag)
    a.shape(el(50, 115, 24, 3.2), cup, w=2.3)


def mango(a):
    top, mid, green = '#FF7A45', '#FFC23D', '#4FBF73'
    a.pair(el(41, 112, 6, 4), '#7A6A8F')
    # tail feathers
    a.shape(limb(50, 96, 38, 114, 9, 7), green)
    a.shape(limb(50, 96, 62, 114, 9, 7), '#3FA5D9')
    # mango-shaped body
    body = sym((50, 12), (69, 18), (82, 40), (82, 72), (70, 98), (50, 108))

    def ripe():
        a.fill(blob((0, 48), (30, 56), (55, 51), (100, 60), (100, 125), (0, 125)), mid)
        a.fill(el(46, 90, 22, 23), '#FFE48A')
        a.line(arc(41, 84, 3, 25, 155), '#E8A22C', 1.7)
        a.line(arc(53, 84, 3, 25, 155), '#E8A22C', 1.7)
        a.line(arc(47, 91, 3, 25, 155), '#E8A22C', 1.7)
    a.shape(body, top, off=(-3.2, -3.4), inner=ripe)
    a.pair(blob((24, 62), (11, 70), (4, 86), (12, 86), (13, 93), (21, 89), (29, 80)), green)
    a.pline(curve((11, 85), (16, 78), (21, 73)), ink(green), 1.5)
    # crest with a leaf
    a.shape(blob((48, 16), (40, 10), (39, 3), (47, 7), (53, 14)), top)
    a.shape(leaf(50, 16, 74, 4, 13), green)
    a.line(seg((54, 14), (67, 7.5)), ink(green), 1.3)
    # face
    a.pfill(el(36, 43, 14, 15.5), '#FFF4DE')
    a.eyes(50, 42, 15, 6, 7.4, '#2F8FD1')
    a.blush(50, 54, 25, 4.2, 2.5)
    a.shape(blob((42, 48), (50, 44), (58, 48), (58, 58), (50, 68), (44, 59)), '#3D4468')
    a.line(curve((43.5, 56), (50, 58), (57, 55)), '#8C95C4', 1.6)


def ollie(a):
    fur, pale, ring = '#A8714F', '#FFE9CF', '#FF6F7D'
    a.shape(blob((62, 100), (78, 104), (90, 97), (96, 86), (99, 98), (90, 112), (68, 113)), fur)
    feet(a, fur, 112, 13, 8.5, 4.8)
    a.shape(sym((50, 68), (66, 76), (70, 95), (63, 110), (50, 112)), fur,
            inner=lambda: a.fill(el(50, 96, 14, 20), pale))
    a.pair(el(21, 27, 8, 8), fur)
    a.pfill(el(21.5, 28, 4.2, 4.2), '#E8A88A')
    # flat, wide otter head
    a.shape(sym((50, 17), (70, 20), (86, 38), (87, 57), (74, 73), (50, 77)), fur, off=(-3, -3.4),
            inner=lambda: a.fill(sym((50, 49), (67, 48), (89, 56), (74, 79), (50, 82)), pale))
    a.gloss(31, 29, 5.8, 2.6, -38)
    a.eyes(50, 44, 17, 5.8, 7.2, '#3F8FB8')
    a.blush(50, 60, 27, 4.4, 2.6)
    a.shape(el(50, 54.5, 6, 4), '#4C3350', w=0)
    a.fill(el(48, 53.2, 1.8, 0.9, -15), WHITE, 0.7)
    a.mouth(50, 62, 'cat', 4.6)
    for y1, y2 in ((59, 56.5), (64, 65.5)):
        a.pline(seg((22, y1), (8, y2)), '#7A5240', 1.5)
    # striped swim ring held in both paws
    ringp = el(50, 95, 34, 12.5)
    a.shape(ringp, ring, inner=lambda: [
        a.fill(poly([(x, 78), (x + 11, 78), (x + 11 + s, 112), (x + s, 112)]), WHITE)
        for x, s in ((20, -7), (44.5, 0), (69, 7))])
    a.shape(blob((32, 91.5), (50, 94.5), (68, 91.5), (66, 85), (34, 85)), pale, w=0)
    a.line(curve((30.5, 90), (50, 95.5), (69.5, 90)), ink(ring), 2.4)
    a.pair(el(24, 89, 6.6, 5.4, 25), fur)


def pixel(a):
    body, glow = '#A58CFF', '#6FF3FF'
    steps = [(32, 12), (68, 12), (68, 18), (76, 18), (76, 24), (84, 24), (84, 36), (88, 36), (88, 98),
             (82, 98), (82, 104), (76, 104), (76, 98), (68, 98), (68, 104), (62, 104), (62, 110), (56, 110),
             (56, 104), (44, 104), (44, 110), (38, 110), (38, 104), (32, 104), (32, 98), (24, 98), (24, 104),
             (18, 104), (18, 98), (12, 98), (12, 36), (16, 36), (16, 24), (24, 24), (24, 18), (32, 18)]
    # stubby block arms
    a.pair(poly([(13, 62), (4, 62), (4, 68), (1.5, 68), (1.5, 78), (13, 78)], 0.8), body)
    a.shape(poly(steps, 0.8), body, off=(-4, -4), inner=lambda: (
        a.fill(rr(24, 24, 8, 4, 0), WHITE, 0.6), a.fill(rr(20, 28, 4, 8, 0), WHITE, 0.6),
        [a.fill(rr(0, y, 100, 1.6, 0), '#7D62E0', 0.28) for y in range(30, 112, 8)]))
    # little crown of pixels
    a.shape(poly([(38, 12), (38, 2), (43, 2), (43, 6), (47.5, 6), (47.5, 2), (52.5, 2), (52.5, 6), (57, 6),
                  (57, 2), (62, 2), (62, 12)], 0.6), GOLD, w=2.3)
    a.eyes(50, 50, 16, 7, 8.6, glow)
    for x in (22, 70):
        a.fill(rr(x, 63, 8, 4, 0), '#FF7FB5', 0.85)
    a.mouth(50, 65, 'smile', 5)
    # pixel heart
    h = [(40, 80), (46, 80), (46, 83), (54, 83), (54, 80), (60, 80), (60, 83), (63, 83), (63, 90), (60, 90),
         (60, 93), (56, 93), (56, 96), (53, 96), (53, 99), (47, 99), (47, 96), (44, 96), (44, 93), (40, 93),
         (40, 90), (37, 90), (37, 83), (40, 83)]
    a.shape(poly(h, 0.4), '#FF5C8A', w=2.2)
    a.fill(rr(41, 84, 4, 3, 0), WHITE, 0.85)


def sprout(a):
    leafc, skin, steel = '#63C764', '#FFE9B0', '#C9D6E8'
    # wooden sword
    sword(a, 84, 100, 92, 62, '#E0B07A', '#8A5A3C')
    feet(a, steel, 111, 10, 8, 5)
    a.shape(sym((50, 74), (64, 80), (69, 96), (63, 109), (50, 111)), steel,
            inner=lambda: a.fill(poly([(40, 94), (60, 94), (66, 115), (34, 115)]), leafc))
    a.line(seg((34, 94), (66, 94)), ink(steel), 2)
    a.shape(limb(66, 85, 80, 92, 9, 8), steel)
    a.shape(el(82.5, 94, 5.4), steel)
    # plume made of two leaves
    a.line(curve((50, 24), (50, 16)), ink(leafc), 5)
    a.shape(leaf(50, 19, 25, 4, 15), leafc)
    a.shape(leaf(50, 19, 75, 2, 16), tint(leafc, 0.2))
    a.line(seg((46, 16.5), (33, 9)), ink(leafc), 1.3)
    a.line(seg((54, 16), (67, 7)), ink(leafc), 1.3)
    # seed head in a helmet
    a.shape(sym((50, 18), (71, 23), (83, 42), (82, 62), (68, 77), (50, 80)), steel, off=(-3.2, -3.6))
    a.shape(sym((50, 36), (66, 38), (74, 50), (71, 66), (61, 74), (50, 76)), skin)
    a.shape(poly([(46, 17), (54, 17), (55.5, 40), (50, 45), (44.5, 40)], 2), GOLD, w=2.3)
    a.pfill(el(21.5, 47, 1.9), ink(steel))
    a.pfill(el(23, 59, 1.9), ink(steel))
    a.gloss(33, 28, 5.4, 2.4, -38, 0.85)
    a.eyes(50, 57, 12.5, 5.4, 6.8, '#4BA64F')
    a.blush(50, 67, 18, 3.8, 2.2)
    a.mouth(50, 67, 'smile', 4.2)
    # leaf shield
    a.shape(Path([('M', [(6, 79)]), ('C', [(14, 81), (22, 79), (27, 75)]), ('C', [(40, 86), (36, 103), (20, 112)]),
                  ('C', [(5, 105), (1, 92), (6, 79)]), ('Z', [])]), leafc)
    a.line(curve((24, 80), (20, 94), (19, 107)), '#E4FFD6', 1.9)
    a.line(seg((21, 90), (13, 86)), '#E4FFD6', 1.5)
    a.line(seg((20, 98), (28, 92)), '#E4FFD6', 1.5)


def nimbus(a):
    robe, hat, skin, hair = '#4C7DE0', '#3A4FA8', '#FFDCC0', '#DCEBFF'
    # rain staff
    a.line(seg((87, 112), (87, 60)), ink('#A8744C'), 5.6)
    a.line(seg((87, 112), (87, 60)), '#A8744C', 2.8)
    a.shape(drop(87, 41, 62, 15), '#62D9FF')
    a.gloss(84, 53, 2.2, 1.2, -60, 0.9)
    feet(a, '#4A3B6B', 112, 9, 7.5, 4)
    a.shape(sym((50, 74), (63, 79), (73, 108), (50, 111)), robe,
            inner=lambda: (a.fill(rr(0, 102, 100, 12, 0), tint(robe, 0.5)),
                           [a.fill(drop(x, y, y + 7, 4.4), '#BFE8FF') for x, y in ((40, 89), (58, 92), (49, 94))]))
    a.shape(limb(34, 83, 22, 94, 12, 11), robe)
    a.shape(limb(66, 83, 82, 88, 12, 11), robe)
    a.shape(el(20.5, 97, 5), skin)
    a.shape(el(86, 89, 5.2), skin)
    # fluffy hair, face, cloud collar
    a.shape(scallop(50, 55, 30, 24, 12, 0.14, 15), hair)
    a.shape(sym((50, 34), (67, 38), (74, 54), (67, 70), (50, 76)), skin)
    a.shape(blob((27, 44), (30, 32), (50, 28), (70, 32), (73, 44), (66, 41), (60, 47), (53, 40), (45, 48), (38, 41), (32, 48)), hair)
    a.shape(scallop(50, 79, 21, 5, 8, 0.15), WHITE)
    a.eyes(50, 56, 12.5, 5.6, 7, '#3F74E0')
    a.blush(50, 66, 18, 3.8, 2.2)
    a.mouth(50, 66, 'smile', 4.2)
    # pointed hat wrapped in a raincloud
    a.shape(blob((28, 33), (40, 14), (53, 3), (66, 6), (63, 12), (68, 20), (73, 33), (50, 36)), hat)
    a.fill(star(54, 13, 3.4, 4, 0.42, 0.4), GOLD)
    a.shape(scallop(50, 32, 33, 5.6, 11, 0.16), '#BCD3F7')


def forge(a):
    teal, silver, skin, hair = '#2FA7A0', '#C5D3E3', '#FFD3AE', '#E8743B'
    # exhaust pipes
    a.pair(rr(14, 55, 9, 24, 3), '#6E7C99')
    a.pair(rr(12, 51, 13, 7, 2.6), GOLD, w=2.2)
    # boots, chunky legs, torso with three vents
    a.pair(poly([(27, 99), (46, 99), (48, 114), (22, 114)], 4.4), teal)
    a.shape(poly([(27, 72), (73, 72), (77, 92), (69, 104), (31, 104), (23, 92)], 7), silver,
            inner=lambda: a.fill(poly([(0, 60), (100, 60), (100, 80), (66, 80), (59, 89), (41, 89), (34, 80), (0, 80)]), teal))
    for x in (41.5, 48, 54.5):
        a.fill(rr(x, 92, 4, 8, 1.8), '#FFB347')
        a.line(rr(x, 92, 4, 8, 1.8), ink(silver), 1.4)
    # huge gauntlets
    a.pair(limb(25, 80, 15, 88, 10, 12), silver)
    a.pair(poly([(4, 84), (21, 84), (25, 94), (22, 107), (4, 107), (1.6, 95)], 5), teal)
    a.pline(seg((8, 100), (8, 106)), ink(teal), 1.7)
    a.pline(seg((14, 100), (14, 106)), ink(teal), 1.7)
    a.pfill(el(12.5, 91, 2.4), GOLD)
    # open helmet with a ridge of rivets
    a.shape(poly([(27, 17), (73, 17), (86, 32), (86, 62), (74, 78), (26, 78), (14, 62), (14, 32)], 9), silver, off=(-3.4, -3.6),
            inner=lambda: a.fill(poly([(0, 60), (100, 60), (100, 90), (0, 90)]), teal))
    a.pair(poly([(9, 38), (18, 36), (18, 58), (9, 56)], 3), teal, w=2.3)
    a.shape(poly([(41, 9), (59, 9), (62, 24), (38, 24)], 4), teal)
    for x in (45, 50, 55):
        a.fill(el(x, 16.5, 1.3), '#D8FFF8')
    a.shape(poly([(30, 31), (70, 31), (77, 40), (77, 60), (68, 72), (32, 72), (23, 60), (23, 40)], 8), skin)
    # hair and goggles
    a.shape(blob((23, 42), (27, 31), (50, 28), (73, 31), (77, 42), (68, 40), (63, 46), (56, 39), (48, 45), (40, 39), (33, 46)), hair)
    a.line(curve((20, 35), (50, 30), (80, 35)), '#4A3550', 4.6)
    for x in (38, 62):
        a.shape(el(x, 32.5, 8.2, 7.2), '#8FE9F2', out='#4A3550')
        a.gloss(x - 2.4, 30.2, 2.6, 1.4, -35, 0.95)
    a.eyes(50, 55, 13.5, 5.4, 6.8, '#2F8F7A')
    a.blush(50, 64.5, 19, 3.8, 2.2)
    a.mouth(50, 64, 'grin', 4.2)


def inspector_ink(a):
    cloak, inner, skin, quill = '#4B3F8F', '#2C2558', '#FFE3CF', '#6FF0FF'
    feet(a, '#2C2558', 112, 9, 7.5, 4)
    # cloak
    a.shape(sym((50, 70), (66, 76), (79, 107), (66, 110), (50, 107)), cloak)
    a.shape(poly([(44, 80), (56, 80), (60, 107), (50, 105), (40, 107)], 2), '#F1ECFF', w=2.2)
    a.shape(poly([(46.5, 82), (53.5, 82), (55, 96), (50, 101), (45, 96)], 1.5), '#E05A7B', w=1.9)
    # hood with a soft point
    hood = blob((50, 5), (63, 8), (80, 24), (89, 48), (83, 70), (68, 80), (50, 82), (32, 80), (17, 70),
                (11, 48), (20, 24), (37, 8))
    a.shape(hood, cloak, off=(-3.4, -3.6))
    a.fill(sym((50, 20), (68, 27), (79, 49), (72, 70), (50, 77)), inner)
    a.line(sym((50, 20), (68, 27), (79, 49), (72, 70), (50, 77)), '#E8C46A', 2)
    a.fill(sym((50, 33), (66, 37), (73, 53), (66, 68), (50, 74)), skin)
    # silver fringe
    a.shape(blob((27, 51), (28, 35), (40, 26), (56, 25), (71, 34), (73, 50), (67, 43), (62, 38), (57, 47), (50, 39),
                 (43, 49), (37, 41), (31, 47)), '#D5DAF0')
    a.eyes(50, 56, 12.5, 5.6, 6.8, '#8B5CF0')
    a.line(el(37.5, 56, 9.8, 9.8), ink(GOLD), 3.4)
    a.line(el(37.5, 56, 9.8, 9.8), GOLD, 1.7)
    a.line(curve((29, 61), (24, 70), (28, 79)), GOLD, 1.5)
    a.blush(50, 66.5, 17, 3.6, 2)
    a.mouth(51, 67, 'smirk', 4)
    # clasp, sleeves, glowing quill and a magnifying glass
    a.shape(poly([(50, 76), (55, 81), (50, 86), (45, 81)], 1.4), GOLD, w=2.1)
    a.shape(blob((97, 49), (98, 64), (92, 80), (86, 85), (83, 78), (87, 62)), quill, dark='#37BFE8', out='#1B6C9E')
    a.line(curve((95, 55), (90, 70), (82, 97)), WHITE, 1.7)
    for p in (((91, 68), (95.5, 66)), ((88.5, 75), (86.5, 70))):
        a.line(seg(*p), '#1B6C9E', 1.3)
    a.shape(limb(70, 84, 81, 91, 13, 12), cloak)
    a.shape(el(83.5, 92, 5), skin)
    a.line(seg((17, 99), (10, 109)), ink('#A8744C'), 5.6)
    a.line(seg((17, 99), (10, 109)), '#A8744C', 2.6)
    a.shape(el(21, 92, 8.6, 8.6), '#CDF4FF', out='#A8772A')
    a.gloss(18, 89, 3, 1.6, -35, 0.95)
    a.shape(limb(30, 84, 20, 100, 13, 11), cloak)
    a.shape(el(17.5, 102, 5), skin)


def raiko(a):
    skin, hair, coat, drum = '#F7B98C', '#E9F1FF', '#2FA3A0', '#E4574F'
    # arc of festival drums
    a.line(arc(50, 56, 38.4, 180, 360, 46), '#B27B4B', 3.4)
    for x, y in ((11.6, 56), (19, 21), (81, 21), (88.4, 56)):
        a.shape(el(x, y, 10, 10), drum)
        a.shape(el(x, y, 6, 6), '#FFF3D9', w=1.9)
        a.line(arc(x, y, 2.4, 60, 330), drum, 1.7)
    feet(a, skin, 111, 10, 7.5, 4.6)
    a.shape(sym((50, 74), (64, 79), (70, 107), (50, 109)), coat,
            inner=lambda: (a.fill(rr(46, 70, 8, 45, 0), '#FFE6A8'),
                           a.fill(rr(0, 101, 100, 12, 0), '#FFE6A8')))
    a.shape(rr(32, 91, 36, 6, 2.4), '#F2B13C', w=2.2)
    # wild cloud hair, golden horns
    a.shape(scallop(50, 48, 26, 26, 10, 0.12, 18), hair)
    a.pair(blob((35, 21), (30, 14), (32, 4), (38, 8), (43, 18)), GOLD)
    a.pline(seg((32, 13), (38, 11.5)), ink(GOLD), 1.4)
    a.shape(sym((50, 33), (66, 35), (75, 51), (69, 69), (50, 77)), skin)
    a.shape(blob((25, 45), (31, 31), (50, 25), (69, 31), (75, 45), (67, 40), (61, 47), (54, 38), (47, 47), (39, 39), (33, 47)), hair)
    a.line(seg((34, 48.5), (43, 50.5)), '#8D9CC9', 2.4)
    a.line(seg((66, 48.5), (57, 50.5)), '#8D9CC9', 2.4)
    a.eyes(50, 58, 12.5, 5.4, 6.4, '#F0A62B')
    a.blush(50, 67, 18.5, 3.8, 2.2, '#F2685C', 0.6)
    a.mouth(50, 67, 'fang', 4.6)
    # wooden storm mallet
    a.line(seg((80, 108), (86, 79)), ink('#B27B4B'), 5.8)
    a.line(seg((80, 108), (86, 79)), '#B27B4B', 3)
    m = rr(75, 68, 24, 15, 5).rot(12, 87, 75.5)
    a.shape(m, '#D79A5B')
    a.line(curve((83, 78), (86, 72.5), (91, 75), (89, 79), (86.6, 76.6)), '#7A4A26', 1.8)
    a.shape(limb(66, 84, 80, 91, 11, 10), coat)
    a.shape(el(82.5, 92.5, 5.2), skin)
    a.shape(limb(34, 84, 22, 92, 11, 10), coat)
    a.shape(el(19.5, 94, 5.2), skin)


def kero(a):
    green, wrap, scarf = '#79D25C', '#38446F', '#F25F6B'
    # scarf tails
    a.shape(blob((72, 74), (86, 70), (97, 76), (95, 85), (86, 80), (74, 83)), scarf)
    a.shape(blob((70, 78), (80, 85), (91, 91), (85, 98), (76, 92), (67, 86)), shade(scarf))
    feet(a, green, 111, 14, 10, 4.8)
    a.shape(sym((50, 72), (65, 78), (71, 94), (64, 109), (50, 111)), wrap)
    a.line(seg((40, 78), (54, 96)), '#8FA0DC', 2.4)
    a.line(seg((60, 78), (46, 96)), '#8FA0DC', 2.4)
    a.shape(rr(31, 95, 38, 6.4, 2.4), scarf, w=2.2)
    # eye bumps and wide head
    a.pair(el(29, 26, 15, 15.5), green)
    a.shape(sym((50, 24), (68, 25), (90, 46), (87, 64), (71, 77), (50, 79)), green, off=(-3, -3.4),
            inner=lambda: (a.fill(blob((0, 31), (30, 38), (50, 35), (70, 38), (100, 31), (100, 43), (70, 48), (50, 45),
                                       (30, 48), (0, 43)), wrap),
                           a.fill(el(50, 72, 33, 15), '#E6F7B8')))
    a.shape(rr(39, 34, 22, 12.5, 4), STEEL, w=2.3)
    a.fill(drop(50, 36, 44.5, 6), '#3E7BF0')
    a.pfill(el(29, 25, 10.6, 11.4), WHITE)
    a.eyes(50, 26, 21, 7, 8.6, '#F0963A')
    a.blush(50, 59, 31, 4.4, 2.6)
    a.mouth(50, 60, 'smile', 8)
    a.shape(blob((29, 78), (50, 83), (71, 78), (74, 84), (50, 91), (26, 84)), scarf)
    # lotus throwing star
    for i in range(4):
        a.shape(leaf(15, 96, 15, 83, 8.6).rot(i * 90 + 20, 15, 96), '#FF9CC9', w=2)
    a.shape(el(15, 96, 3.2), GOLD, w=1.8)
    a.shape(limb(33, 86, 24, 93, 8, 8), green)
    a.shape(limb(67, 86, 75, 96, 8, 8), green)


def ponpoko(a):
    fur, mask, pale = '#A97C5B', '#5B4245', '#FFE8C9'
    # striped tail
    a.shape(blob((66, 102), (78, 82), (92, 76), (99, 87), (95, 103), (80, 112)), fur, inner=lambda: (
        a.fill(poly([(76, 70), (84, 70), (92, 116), (84, 116)]), mask),
        a.fill(poly([(90, 70), (100, 70), (104, 116), (98, 116)]), mask)))
    # straw hat on its back
    a.shape(el(50, 72, 43, 11), '#EBC673')
    feet(a, mask, 111, 14, 9, 5)
    a.shape(sym((50, 70), (69, 77), (79, 96), (70, 110), (50, 112)), fur,
            inner=lambda: a.fill(el(50, 98, 20, 18), pale))
    a.line(arc(50, 98, 6, 20, 330), '#E2BE92', 1.9)
    a.pair(limb(30, 83, 21, 93, 10, 9), mask)
    # ears, head and mask
    a.pair(el(25, 24, 10.5, 10.5), mask)
    a.pfill(el(25.5, 25, 5, 5), '#C99A7B')
    a.shape(sym((50, 19), (69, 21), (84, 40), (90, 58), (74, 74), (50, 78)), fur, off=(-3, -3.4),
            inner=lambda: (a.fill(sym((50, 56), (62, 55), (92, 56), (74, 80), (50, 84)), pale),
                           a.fill(blob((44, 12), (46, 40), (50, 56), (54, 40), (56, 12)), pale)))
    a.pfill(blob((46, 46), (38, 39), (26, 42), (16, 54), (19, 63), (30, 64), (41, 60)), mask)
    a.eyes(50, 52, 16, 5.6, 6.8, '#E0A23A', white=True, line=mask)
    a.shape(el(50, 61, 4.6, 3.2), '#33263B', w=0)
    a.mouth(50, 67.5, 'cat', 4.2)
    a.blush(50, 68, 24, 4, 2.3)
    # magic leaf on its head
    a.shape(leaf(34, 18, 66, 12, 17), '#7BC95A')
    a.line(seg((39, 17), (60, 13.2)), ink('#7BC95A'), 1.5)
    # water gourd
    a.line(curve((83, 79), (78, 84), (80, 89)), '#E4574F', 2)
    a.shape(el(84, 90, 5.6, 5.4) + el(84, 102, 8.6, 8.4), '#E8964F', w=0)
    a.shape(blob((84, 84), (89, 88), (88, 94), (92.6, 101), (90, 109), (84, 111), (78, 109), (75.4, 101), (80, 94), (79, 88)), '#E8964F')
    a.shape(rr(81.4, 79, 5.2, 6, 1.6), '#7A4F36', w=1.9)
    a.line(seg((80, 95.5), (88, 95.5)), '#E4574F', 2.4)
    a.shape(el(74.5, 95, 5, 5), mask)


def yuki(a):
    fur, ice, deep = '#FAFCFF', '#8FD3FF', '#5B7FE0'
    # three frost-tipped tails
    tail = blob((47, 103), (34, 94), (16, 92), (4, 78), (7, 64), (17, 72), (30, 80), (46, 86))

    def tip():
        a.fill(poly([(0, 58), (22, 58), (14, 74), (16, 82), (0, 90)]), ice)
    a.shape(tail, fur, inner=tip)
    a.shape(tail.mirror(), fur, inner=lambda: a.fill(poly([(100, 58), (78, 58), (86, 74), (84, 82), (100, 90)]), ice))
    a.shape(blob((56, 104), (76, 109), (92, 104), (97, 93), (86, 97), (76, 93), (60, 92)), fur,
            inner=lambda: a.fill(poly([(86, 90), (100, 88), (100, 112), (88, 112)]), ice))
    feet(a, fur, 111, 9, 6.5, 4.6)
    a.shape(sym((50, 70), (61, 78), (65, 96), (60, 109), (50, 111)), fur)
    a.shape(blob((50, 96), (43, 88), (35, 80), (50, 76), (65, 80), (57, 88)), tint(ice, 0.45), w=2.2)
    # ears and pointed head
    a.pair(poly([(15, 47), (11, 8), (42, 27)], [4, 5, 4]), fur,
           inner=None)
    a.pfill(poly([(18, 36), (16, 17), (32, 27)], 2.6), ice)
    a.shape(sym((50, 23), (70, 26), (89, 49), (75, 66), (61, 76), (50, 80)), fur, off=(-3, -3.2),
            inner=lambda: (a.fill(blob((0, 52), (18, 56), (33, 70), (40, 84), (0, 84)), tint(ice, 0.35)),
                           a.fill(blob((100, 52), (82, 56), (67, 70), (60, 84), (100, 84)), tint(ice, 0.35))))
    # snowflake mark
    for i in range(3):
        a.line(seg((50, 29.5), (50, 40.5)).rot(i * 60, 50, 35), deep, 2)
    a.eyes(50, 53, 15.5, 5.8, 7, '#5B9DF5')
    a.pline(curve((27, 47.5), (31, 44), (37, 43.5)), deep, 1.9)
    a.blush(50, 63, 22, 4, 2.3, '#FF9CBF')
    a.shape(el(50, 64, 2.8, 2), '#3E4878', w=0)
    a.mouth(50, 69, 'cat', 3.6)
    # foxfire
    for x, y in ((9, 49), (91, 49)):
        a.shape(flame(x, y - 10, y + 7, 12, 2 if x < 50 else -2), '#7BE6FF', dark='#4BB5FF', out='#2A5FB0', w=2.2)
        a.fill(flame(x, y - 2, y + 4.6, 5.4), WHITE, 0.9)


def kinmaru(a):
    white, orange, gold = '#FFFAF0', '#FF7B3F', '#FFD35C'
    # splash of water
    a.shape(blob((10, 111), (8, 101), (14, 96), (21, 103), (28, 99), (34, 106), (50, 103), (66, 106), (72, 99),
                 (79, 103), (86, 96), (92, 101), (90, 111), (70, 116), (30, 116)), '#5CC8F2')
    # flowing tail and fins
    a.pair(blob((49, 93), (39, 92), (24, 98), (15, 110), (27, 111), (33, 107), (38, 113), (48, 107)), gold)
    a.pline(curve((24, 106), (33, 100), (44, 97)), ink(gold), 1.4)
    a.pair(blob((24, 56), (10, 54), (2, 64), (6, 72), (5, 80), (14, 79), (20, 84), (28, 76)), gold)
    a.pline(curve((8, 66), (15, 66), (22, 66)), ink(gold), 1.4)
    a.pline(curve((9, 76), (16, 73), (23, 71)), ink(gold), 1.4)
    # dorsal fin as a crest
    a.shape(blob((40, 18), (41, 7), (48, 11), (52, 3), (56, 11), (64, 7), (61, 19), (50, 22)), orange)
    body = sym((50, 14), (70, 20), (83, 44), (79, 70), (65, 92), (50, 103))

    def patches():
        a.fill(blob((26, 10), (50, 6), (72, 12), (70, 28), (58, 30), (50, 37), (40, 29), (28, 27)), orange)
        a.fill(blob((62, 68), (74, 62), (92, 70), (80, 94), (66, 86)), orange)
        a.fill(blob((20, 74), (32, 78), (36, 92), (22, 98)), gold)
        for x, y in ((43, 86), (53, 86), (48, 92), (57, 92), (52, 98)):
            a.line(arc(x, y, 4, 20, 160), '#E5CDA8', 1.6)
    a.shape(body, white, off=(-3.2, -3.4), inner=patches)
    a.gloss(33, 34, 4.2, 2, -48, 0.95)
    a.eyes(50, 50, 18, 6.2, 7.6, '#D98A1E')
    a.blush(50, 62, 26, 4.4, 2.6)
    a.mouth(50, 64, 'o', 5)
    # whiskers
    a.pline(curve((45, 69), (40, 76), (31, 76)), '#C9762E', 1.9)


def daru(a):
    red, face, gold = '#E8484F', '#FFEBD0', '#FFCB52'
    body = sym((50, 12), (72, 16), (90, 40), (92, 75), (80, 105), (50, 112))

    def marks():
        for x, f in ((22, False), (78, True)):
            for r, w in ((11, 2.6), (6, 2.6)):
                p = arc(22, 88, r, 110, 380)
                a.line(p.mirror() if f else p, gold, w)
        a.fill(drop(50, 86, 106, 15), gold)
        a.fill(drop(50, 92, 104, 8), red)
    a.shape(body, red, off=(-4, -4), inner=marks)
    a.shape(sym((50, 30), (66, 27), (80, 38), (82, 55), (72, 70), (50, 75)), face)
    # knotted towel
    a.shape(blob((76, 23), (84, 11), (93, 11), (92, 19), (83, 27)), WHITE)
    a.shape(blob((78, 26), (91, 24), (97, 31), (90, 35), (80, 32)), WHITE)
    a.shape(blob((17, 31), (29, 19), (50, 15), (71, 19), (83, 31), (79, 37), (50, 25), (21, 37)), WHITE,
            inner=lambda: [a.fill(el(x, y, 2.4), '#4E7BD6') for x, y in ((28, 27), (39, 22), (50, 20.5), (61, 22), (72, 27))])
    a.shape(el(79, 27, 4.6, 5.2), WHITE, w=2.3)
    # fluffy painted brows
    a.pair(blob((44, 43), (38, 37), (28, 37), (22, 44), (30, 42.6), (37, 44)), '#3B3150', w=0)
    a.eyes(50, 54, 15.5, 5.8, 7, '#C2572E', white=True, line='#3B3150')
    a.blush(50, 64, 23.5, 4.2, 2.4)
    a.mouth(50, 66, 'smile', 5)


def mecha_kenji(a):
    white, dark, cyan = '#E8EEF8', '#2C3352', '#5CF2FF'
    # katana
    a.shape(blob((83, 84), (87, 60), (89, 42), (95, 28), (97, 44), (94, 64), (90, 85), k=0.8), STEEL)
    a.line(curve((93, 78), (95.4, 60), (95.4, 42)), cyan, 1.6)
    a.shape(rr(82, 84, 9.4, 18, 3).rot(8, 86, 92), dark)
    a.shape(rr(78.5, 81, 17, 5.6, 2.4).rot(8, 86, 84), GOLD, w=2.2)
    # thrusters
    a.pair(poly([(16, 64), (28, 66), (26, 84), (11, 80)], 3), '#5566A0')
    # feet, skirt plates, torso
    a.pair(poly([(29, 101), (46, 101), (48, 114), (24, 114)], 4), dark)
    a.shape(poly([(31, 72), (69, 72), (73, 92), (66, 103), (34, 103), (27, 92)], 6), white)
    a.pair(poly([(29, 91), (47, 93), (46, 106), (25, 104)], 3), '#D94A5A')
    a.line(seg((30, 98.5), (44.5, 100)), GOLD, 1.9)
    a.line(seg((70, 98.5), (55.5, 100)), GOLD, 1.9)
    a.shape(poly([(50, 77), (57, 81), (57, 88), (50, 92), (43, 88), (43, 81)], 1.6), cyan, dark='#2BB9E0', w=2.2)
    # shoulders and arms
    a.pair(limb(23, 84, 18, 92, 8.6, 9.6), dark)
    a.pair(poly([(12, 76), (31, 74), (31, 85), (9, 88)], 4), '#D94A5A')
    a.pair(el(17, 96, 5.8), white)
    # panda ears, head plates
    a.pair(el(23, 27, 10.6, 10.6), dark)
    a.pfill(el(23.5, 28, 4.4), cyan)
    a.shape(sym((50, 18), (72, 22), (86, 41), (84, 62), (68, 77), (50, 80)), white, off=(-3.2, -3.4),
            inner=lambda: (a.fill(el(32, 54, 14, 16, 20), dark), a.fill(el(68, 54, 14, 16, -20), dark)))
    a.line(curve((50, 66), (50, 72), (50, 80)), '#9AA8C8', 1.6)
    # gold crest
    a.shape(blob((45, 31), (33, 25), (21, 13), (18, 2), (31, 11), (46, 19)), GOLD)
    a.shape(blob((55, 31), (67, 25), (79, 13), (82, 2), (69, 11), (54, 19)), GOLD)
    a.shape(sym((50, 22), (68, 25), (81, 37), (66, 35), (50, 38)), '#D94A5A')
    a.shape(poly([(50, 14), (58, 25), (50, 36), (42, 25)], 2), GOLD, w=2.3)
    a.gloss(47.6, 22, 2.2, 1.2, -50, 0.95)
    a.led_eyes(50, 54, 18, 8, 11, cyan)
    a.shape(poly([(46, 62), (54, 62), (50, 66.5)], 1.4), dark, w=0)
    a.mouth(50, 71, 'smile', 4)


def astro(a):
    suit, orange, fur, glass = '#F3F7FF', '#FF8B4D', '#E8B27A', '#BFEBFF'
    # flag
    a.line(seg((90, 110), (90, 70)), ink(STEEL), 4.4)
    a.line(seg((90, 110), (90, 70)), STEEL, 2)
    a.shape(poly([(90, 70), (99, 75), (90, 84), (80, 86), (76, 78), (81, 72)], 1.6), '#4FC3F0', w=2.2)
    # backpack, suit and boots
    a.shape(rr(22, 72, 56, 30, 8), '#8D9CC4')
    a.pair(rr(31, 102, 15, 12, 5), orange)
    a.shape(sym((50, 72), (65, 77), (70, 93), (65, 107), (50, 109)), suit)
    a.shape(rr(39, 87, 22, 13, 4), '#4B5A8C', w=2.2)
    for x, c in ((44, '#FF6B7D'), (50, GOLD), (56, '#6FE39A')):
        a.fill(el(x, 93.5, 2), c)
    a.pair(limb(31, 83, 20, 90, 11, 10), suit)
    a.pair(el(17, 93, 6.4, 6), orange)
    # helmet glass, puppy inside
    a.line(seg((73, 20), (80, 8)), ink(STEEL), 4.4)
    a.line(seg((73, 20), (80, 8)), STEEL, 2)
    a.shape(el(81, 7, 4.6), orange, w=2.2)
    a.pair(rr(6, 38, 11, 19, 4.6), orange)
    a.shape(el(50, 46, 38.5, 35), glass, dark='#93CBEF', out='#4A5C94', w=3)
    a.shape(sym((50, 25), (66, 27), (75, 42), (77, 59), (65, 72), (50, 75)), fur,
            inner=lambda: (a.fill(blob((43, 18), (50, 46), (57, 18)), CREAM),
                           a.fill(sym((50, 50), (62, 54), (69, 66), (50, 80)), CREAM),
                           a.fill(el(66, 47, 10.5, 12), '#B5784A')))
    a.pair(blob((32, 28), (22, 28), (16, 39), (18, 54), (25, 56), (30, 46), (36, 36)), '#B5784A')
    a.eyes(50, 48, 14, 5.6, 7, '#8A5A2E')
    a.shape(el(50, 57, 4.6, 3.2), '#3F2E4A', w=0)
    a.mouth(50, 63.5, 'grin', 4.4)
    a.blush(50, 62, 20, 3.8, 2.2)
    a.line(arc(50, 46, 33, 198, 246, 30), WHITE, 3.4, 0.9)
    a.shape(rr(27, 76, 46, 7, 3.4), orange)


def glorp(a):
    body, saucer, neon = '#F28CCB', '#38BFC9', '#FFE35C'
    # three eye stalks
    for pts, x, y in ((((38, 40), (30, 28), (22, 22)), 21, 19), (((62, 40), (70, 28), (78, 22)), 79, 19)):
        a.line(curve(*pts), ink(body), 8)
        a.line(curve(*pts), body, 4.4)
        a.shape(el(x, y, 9.6, 9.6), body)
    a.line(seg((50, 34), (50, 18)), ink(body), 8)
    a.line(seg((50, 34), (50, 18)), body, 4.4)
    a.shape(el(50, 14, 11, 11), body)
    # squishy body
    a.shape(sym((50, 32), (67, 37), (81, 58), (84, 84), (73, 96), (50, 99)), body, off=(-3.4, -3.8),
            inner=lambda: [a.fill(el(x, y, r, r * 0.85), '#FFD36B') for x, y, r in
                           ((24, 66, 4), (31, 77, 2.6), (75, 62, 3.6), (79, 73, 2.4))])
    a.gloss(32, 52, 6, 2.8, -52)
    a.eyes(50, 14, 0, 6.4, 7.4, '#8E5CF0', xs=[50])
    a.eyes(50, 19, 0, 5.4, 6.2, '#8E5CF0', xs=[21, 79])
    a.blush(50, 64, 23, 5, 3)
    a.mouth(50, 60, 'grin', 8.5)
    a.pair(limb(22, 79, 11, 70, 7, 8), body)
    # saucer
    a.shape(el(50, 98, 46, 12.4), saucer)
    a.fill(el(50, 94.6, 33, 5.4), shade(saucer))
    for x, y in ((14, 100), (31, 105.4), (50, 107), (69, 105.4), (86, 100)):
        a.shape(el(x, y, 3.2, 2.7), neon, w=1.7)


def tsuki(a):
    fur, robe, moon = '#F3EEFF', '#3C4A9E', '#FFE07A'
    # crescent moon behind
    cres = Path([('M', [(71, 6)]), ('C', [(89, 3), (100, 16), (98, 31)]), ('C', [(96, 47), (82, 55), (66, 49)]),
                 ('C', [(81, 46), (88, 36), (87, 25)]), ('C', [(86, 15), (80, 9), (71, 6)]), ('Z', [])])
    a.shape(cres, moon)
    # long ears
    a.shape(blob((35, 34), (27, 22), (26, 6), (33, 1.6), (41, 9), (45, 30)), fur)
    a.fill(blob((36, 29), (31, 19), (31, 9), (35, 8), (40, 26)), '#D9B8F5')
    a.shape(blob((55, 30), (59, 9), (67, 1.6), (74, 6), (73, 22), (65, 34)), fur)
    a.fill(blob((60, 26), (65, 8), (69, 9), (69, 19), (64, 29)), '#D9B8F5')
    feet(a, fur, 111, 10, 8, 4.8)
    a.shape(sym((50, 72), (64, 78), (71, 107), (50, 110)), robe,
            inner=lambda: [a.fill(star(x, y, r, 4, 0.4, 0.3), moon) for x, y, r in
                           ((37, 103, 3), (62, 99, 2.6), (58, 106, 1.8), (41, 93, 1.8))])
    a.line(seg((40, 77), (51, 93)), '#C9D3FF', 2.8)
    a.line(seg((60, 77), (49, 93)), '#C9D3FF', 2.8)
    a.shape(rr(32, 90, 36, 6.4, 2.4), '#E58FC0', w=2.2)
    a.pair(limb(33, 83, 24, 94, 12, 11), robe)
    a.shape(sym((50, 26), (68, 29), (83, 47), (81, 64), (67, 77), (50, 80)), fur, off=(-3, -3.4))
    a.fill(Path([('M', [(52, 30)]), ('C', [(42, 31), (42, 43), (52, 44)]), ('C', [(47, 40), (47, 34), (52, 30)]), ('Z', [])]), '#F2B93B')
    a.eyes(50, 56, 15, 5.8, 7.2, '#9A5CE8')
    a.shape(el(50, 63, 2.4, 1.8), '#E577A8', w=0)
    a.mouth(50, 67.5, 'cat', 3.8)
    a.blush(50, 66.5, 23, 4.2, 2.5)
    # mochi on a wooden tray
    a.shape(rr(30, 100, 40, 6, 2.6), '#D79A5B', w=2.3)
    for x, c in ((39, '#FFB8D6'), (50, WHITE), (61, '#BEE8A0')):
        a.shape(el(x, 96.5, 5.6, 5), c, w=2.1)
    a.pair(el(27, 100, 5.6, 5), fur)


def sol(a):
    mane, gold, face = '#FF9A3D', '#FFC94A', '#FFDC8A'
    a.line(curve((68, 104), (82, 108), (91, 98)), ink(face), 6.6)
    a.line(curve((68, 104), (82, 108), (91, 98)), face, 3.6)
    a.shape(flame(91, 82, 101, 13, 3), '#FF7043')
    feet(a, face, 111, 13, 8.5, 5)
    a.shape(sym((50, 70), (64, 78), (70, 96), (64, 109), (50, 111)), face,
            inner=lambda: a.fill(el(50, 99, 12, 14), '#FFF3CF'))
    # sunburst mane
    a.shape(star(50, 47, 47, 14, 0.80, 2.2), '#FF7043')
    a.shape(star(50, 47, 38.5, 14, 0.84, 2.0, 12.86), gold)
    a.pair(el(27, 24, 8, 8), face, w=2.3)
    a.pfill(el(27.5, 25, 4), mane)
    a.shape(sym((50, 20), (66, 23), (78, 40), (77, 58), (65, 72), (50, 75)), face, off=(-3, -3.2),
            inner=lambda: a.fill(sym((50, 55), (63, 58), (66, 70), (50, 80)), '#FFF6DE'))
    # sun mark
    a.fill(el(50, 30, 3.6), '#FF7043')
    for i in range(8):
        a.line(seg((50, 24.6), (50, 23.2)).rot(i * 45, 50, 30), '#FF7043', 1.7)
    a.eyes(50, 48, 14, 5.8, 7.2, '#E0692A')
    a.shape(poly([(45, 57), (55, 57), (50, 62.5)], 2), '#A8482E', w=0)
    a.mouth(50, 66, 'cat', 4.6)
    a.blush(50, 62, 21, 4.2, 2.5, '#FF7A5C', 0.55)
    a.pair(el(38, 93, 6.6, 5.6, 15), face)


def ember(a):
    plum, belly, hot = '#C2475C', '#FFD98F', '#4A4668'
    # tail with a coal tip, and bat wings
    a.shape(blob((62, 98), (78, 105), (90, 99), (93, 88), (98, 99), (91, 111), (68, 113)), plum)
    a.shape(flame(93, 75, 97, 11, 2), '#FFC13D')
    wing = blob((32, 78), (20, 62), (3, 57), (6, 67), (2, 75), (9, 79), (10, 88), (19, 86), (30, 91), k=0.7)
    a.pair(wing, hot)
    a.pline(curve((7, 60), (18, 69), (30, 82)), ink(hot), 1.6)
    a.pline(seg((13, 79), (22, 76)), ink(hot), 1.5)
    feet(a, plum, 111, 13, 9, 5)
    a.shape(sym((50, 70), (66, 78), (70, 96), (63, 109), (50, 111)), plum,
            inner=lambda: a.fill(el(50, 97, 14, 17), belly))
    # glowing cracks on the belly
    a.line(seg((46, 87), (52, 91), (47, 96), (54, 101)), '#F0792E', 2)
    a.pair(limb(33, 84, 26, 91, 8, 7.4), plum)
    # horns, ear frills and head
    a.pair(blob((30, 27), (21, 20), (16, 4), (27, 9), (41, 19)), '#E9E2F2')
    a.pline(curve((20.4, 13), (24, 13.6), (27, 11)), '#8C83A8', 1.4)
    a.pair(poly([(20, 41), (4, 33), (8, 43), (4, 50), (20, 56)], 2.2), hot)
    a.shape(sym((50, 18), (69, 21), (84, 42), (82, 58), (70, 74), (50, 78)), plum, off=(-3, -3.4),
            inner=lambda: a.fill(sym((50, 57), (68, 58), (80, 66), (68, 82), (50, 84)), '#F09A93'))
    a.shape(flame(50, 20, 39, 10), '#FFC13D', w=2.2)
    a.fill(flame(50, 28, 37, 4.6), '#FFF3C4')
    a.gloss(32, 31, 5.4, 2.5, -40, 0.45)
    a.eyes(50, 48, 16, 6, 7.4, '#F5A623')
    a.pfill(el(45.6, 60, 1.5, 1.2), ink(plum))
    a.blush(50, 60, 25, 4.2, 2.5, '#FF7FA8', 0.7)
    a.mouth(50, 66, 'fang', 5)


def blaze(a):
    red, orange, yellow = '#F2503F', '#FF8E35', '#FFD84F'
    # three layered fire tails
    for x, t, w, l, c in ((20, 70, 22, -8, orange), (80, 70, 22, 8, orange)):
        a.shape(flame(x, t, 110, w, l), c)
        a.fill(flame(x, t + 17, 106, w * 0.48, l * 0.5), yellow)
    a.pair(el(41, 112, 6.6, 4), '#FFB02E')
    # wings of flame
    w = blob((30, 70), (18, 63), (7, 47), (3, 58), (1.8, 70), (7, 74), (6, 84), (14, 83), (18, 92), (33, 88))
    a.pair(w, red)
    a.pfill(blob((28, 76), (17, 70), (9, 60), (9, 68), (15, 74), (14, 79), (21, 82)), yellow)
    a.shape(sym((50, 64), (67, 72), (74, 92), (65, 107), (50, 110)), orange,
            inner=lambda: a.fill(sym((50, 80), (60, 84), (64, 98), (50, 114)), yellow))
    for x, y in ((45, 91), (55, 91), (50, 98)):
        a.line(arc(x, y, 3, 25, 155), '#E8872E', 1.8)
    # triple flame crest behind the head
    a.shape(flame(36, 5, 38, 19, -8), orange)
    a.shape(flame(64, 5, 38, 19, 8), orange)
    a.shape(flame(50, 2, 38, 24, 0), red)
    a.fill(flame(50, 12, 34, 10, 0), yellow)
    a.shape(sym((50, 26), (68, 29), (82, 46), (81, 61), (68, 74), (50, 77)), red, off=(-3, -3.4),
            inner=lambda: a.fill(sym((50, 47), (59, 40), (74, 45), (75, 62), (63, 74), (50, 76)), '#FFE9B8'))
    # crown
    a.shape(poly([(37, 34), (35.5, 22), (43, 27), (50, 18), (57, 27), (64.5, 22), (63, 34)], 1.5), GOLD)
    a.shape(el(50, 29, 2.6), '#4FD6FF', w=1.7)
    a.gloss(27, 41, 4.6, 2.2, -52)
    a.eyes(50, 54, 14.5, 6, 7.4, '#E8582E')
    a.blush(50, 65, 21, 4.2, 2.5)
    a.shape(poly([(43.5, 60.5), (56.5, 60.5), (50, 70)], 2.2), '#FFA51F')


def marina(a):
    grey, pale, navy = '#8FB3DA', '#F0F8FF', '#33508F'
    # tail flippers
    a.pair(blob((50, 103), (38, 104), (27, 102), (18, 107), (24, 114), (38, 115), (50, 112)), grey)
    a.shape(sym((50, 62), (70, 72), (78, 94), (68, 108), (50, 111)), grey,
            inner=lambda: a.fill(el(50, 99, 18, 18), pale))
    a.pair(blob((27, 82), (15, 87), (6, 100), (14, 104), (25, 101), (32, 93)), grey)
    a.shape(sym((50, 17), (69, 20), (86, 40), (86, 59), (71, 75), (50, 78)), grey, off=(-3.2, -3.6),
            inner=lambda: (a.fill(el(27, 31, 2.6, 2), '#6C92C0'), a.fill(el(33, 25.4, 1.9, 1.5), '#6C92C0'),
                           a.fill(el(73, 31, 2.6, 2), '#6C92C0')))
    a.gloss(38, 26, 5.2, 2.2, -18)
    a.eyes(50, 47, 18, 6.8, 8.4, '#3563C9')
    a.shape(el(43.6, 62, 8.4, 6.6) + el(56.4, 62, 8.4, 6.6), pale, w=0)
    a.line(arc(43.6, 62, 8.4, 60, 300, 6.6), ink(grey), 1.8)
    a.line(arc(56.4, 62, 8.4, -120, 120, 6.6), ink(grey), 1.8)
    a.shape(el(50, 56.4, 4.6, 3.2), '#33385F', w=0)
    for x, y in ((39, 61.5), (41.5, 64.5), (38, 65)):
        a.pfill(el(x, y, 0.9), '#7E93B8')
    a.mouth(50, 64.6, 'smile', 3.4)
    a.blush(50, 60, 29, 4, 2.4)
    # sailor collar, bow and hat
    a.shape(poly([(27, 77), (50, 81), (73, 77), (71, 90), (57, 87), (50, 95), (43, 87), (29, 90)], 2.4), navy)
    a.line(seg((31, 86.4), (43, 83.6), (50, 91), (57, 83.6), (69, 86.4)), WHITE, 1.6)
    a.shape(poly([(50, 91), (40, 86.5), (41, 98)], 1.8), RED, w=2.1)
    a.shape(poly([(50, 91), (60, 86.5), (59, 98)], 1.8), RED, w=2.1)
    a.shape(el(50, 92, 3.2), RED, w=1.9)
    a.shape(blob((33, 18), (31, 7), (50, 2), (69, 7), (67, 18), (50, 20)), WHITE)
    a.shape(rr(31, 13.5, 38, 7.6, 3.4), navy, w=2.3)
    a.fill(star(50, 8, 3, 5, 0.5, 0.4), '#4FC3F0')
    # starfish
    a.shape(star(85, 84, 10.5, 5, 0.55, 3.2, 12), '#FFA24D')
    a.fill(el(83, 84, 1.1), ink('#FFA24D'))
    a.fill(el(87.4, 84.8, 1.1), ink('#FFA24D'))


def captain_flip(a):
    body, belly, coat, hat = '#3F5285', '#FFFFFF', '#B8405C', '#2E2A4F'
    a.pair(el(38, 111.5, 9.6, 4.6), '#FFB02E')
    a.shape(sym((50, 60), (71, 72), (77, 94), (66, 109), (50, 111)), body,
            inner=lambda: a.fill(el(50, 96, 18, 22), belly))
    # open coat
    c = blob((37, 74), (26, 76), (21, 92), (23, 108), (36, 108), (39, 92), k=0.8)
    a.pair(c, coat)
    a.pline(curve((38, 78), (39.4, 92), (36.4, 106)), GOLD, 2.2)
    a.pfill(el(32, 92, 1.7), GOLD)
    a.pfill(el(31, 100, 1.7), GOLD)
    a.shape(blob((27, 78), (14, 85), (8, 98), (14, 102), (25, 94)), body)
    a.shape(blob((73, 78), (84, 80), (92, 74), (95, 80), (87, 91), (75, 92)), body)
    # spyglass
    a.shape(limb(88, 81, 92, 62, 6, 7), GOLD, w=2.3)
    a.shape(limb(92, 62, 94, 52, 8.4, 9.4), '#A8683C', w=2.3)
    # head
    a.shape(sym((50, 19), (70, 23), (84, 43), (82, 61), (68, 75), (50, 78)), body, off=(-3, -3.2),
            inner=lambda: (a.fill(el(36, 54, 16.5, 19), belly), a.fill(el(64, 54, 16.5, 19), belly),
                           a.fill(el(50, 66, 18, 12), belly)))
    a.line(curve((17, 38), (40, 40), (82, 58)), '#2A2140', 2.2)
    a.eyes(50, 51, 14.5, 6, 7.4, '#3E8FE0', only='l')
    a.shape(blob((57, 43.6), (66, 43), (73, 47), (71.6, 56), (65, 60), (58.4, 55)), '#2A2140')
    a.gloss(62, 47.6, 2.4, 1.1, -20, 0.5)
    a.blush(50, 63, 21.5, 4, 2.4)
    a.shape(blob((41.5, 57), (50, 54), (58.5, 57), (55, 64), (50, 66.5), (45, 64)), '#FFB02E')
    a.line(curve((43, 59.6), (50, 61.6), (57, 59.6)), ink('#FFB02E'), 1.5)
    # bicorne with a water-drop badge
    a.shape(blob((7, 33), (14, 22), (30, 17), (38, 6), (50, 3), (62, 6), (70, 17), (86, 22), (93, 33), (72, 33),
                 (50, 29), (28, 33)), hat)
    a.line(curve((12, 29.4), (30, 27.6), (50, 24), (70, 27.6), (88, 29.4)), GOLD, 2.1)
    a.fill(drop(50, 7, 20, 10), '#7FE4FF')
    a.fill(el(48, 15.6, 1.2, 1.8, 20), WHITE, 0.9)


def merlina(a):
    fur, hat, trim = '#5A4B8F', '#C2478F', '#FFD35C'
    a.shape(blob((66, 102), (82, 106), (93, 96), (89, 84), (95, 79), (99, 91), (95, 108), (70, 113)), fur)
    feet(a, fur, 111, 11, 7.5, 4.6)
    a.shape(sym((50, 70), (64, 78), (69, 96), (62, 109), (50, 111)), fur)
    # short cape
    a.shape(sym((50, 74), (66, 77), (79, 96), (66, 95), (58, 99), (50, 94)), hat)
    a.shape(poly([(50, 75), (54.6, 80), (50, 85.4), (45.4, 80)], 1.2), '#5CF0C8', w=2)
    # ears, head, cheek tufts
    a.pair(poly([(13, 52), (9, 22), (38, 34)], [4, 5, 4]), fur)
    a.pfill(poly([(17, 43), (15, 30), (29, 36)], 2.2), '#E58FC0')
    a.shape(sym((50, 29), (70, 31), (86, 50), (91, 64), (73, 75), (50, 79)), fur, off=(-3, -3.4),
            inner=lambda: a.fill(el(50, 72, 15, 9.6), '#8A78C4'))
    a.eyes(50, 56, 16, 6, 7.6, '#6FE05A', white=True, line='#2E2552')
    a.shape(el(50, 64.6, 2.8, 2), '#FF8FB0', w=0)
    a.mouth(50, 69.4, 'cat', 3.8, '#1B1638')
    a.blush(50, 68, 25, 4, 2.4, '#FF7FC0', 0.7)
    a.pline(seg((20, 64), (8, 62)), '#B9ACE8', 1.5)
    a.pline(seg((21, 68.6), (9, 70.6)), '#B9ACE8', 1.5)
    # bent witch hat with a buckle
    a.shape(blob((27, 35), (36, 18), (44, 8), (30, 8), (22, 14), (26, 4), (44, 1.8), (58, 7), (66, 20), (73, 35), (50, 38)), hat,
            inner=lambda: a.fill(blob((0, 27), (50, 31), (100, 27), (100, 42), (0, 42)), '#43306E'))
    a.shape(el(50, 36.4, 41, 5.6), hat)
    a.line(rr(45, 25.4, 10, 8, 1.6), ink(trim), 4)
    a.line(rr(45, 25.4, 10, 8, 1.6), trim, 2)
    a.fill(star(57, 15, 2.8, 4, 0.42, 0.3), trim)
    # crystal ball
    a.shape(poly([(38, 107), (62, 107), (65, 114), (35, 114)], 2.4), trim, w=2.3)
    a.shape(el(50, 98, 11.6, 11.6), '#9BE8FF', inner=lambda: (
        a.fill(blob((36, 100), (45, 95), (52, 100), (64, 94), (64, 112), (36, 112)), '#B08CF5'),
        a.fill(star(54, 94, 2.4, 4, 0.4, 0.2), WHITE)))
    a.gloss(45, 92.4, 3.2, 1.7, -40, 0.95)
    a.pair(el(37.6, 99, 5, 6, 10), fur)


def sir_prickle(a):
    spine, face, steel, plume = '#8A5F46', '#FFE6C4', '#C6D2E6', '#E8505F'
    # back of rounded spines
    pts = []
    import math
    n = 22
    for i in range(n * 2):
        r = 1.0 if i % 2 == 0 else 0.83
        t = -math.pi / 2 + i * math.pi / n
        pts.append((50 + math.cos(t) * 46 * r, 62 + math.sin(t) * 47 * r))
    a.shape(poly(pts, 2.2), spine, off=(-3.4, -3.8))
    feet(a, face, 111, 11, 7.5, 4.4)
    a.shape(sym((50, 70), (64, 78), (68, 95), (61, 108), (50, 110)), steel,
            inner=lambda: a.line(seg((50, 70), (50, 112)), ink(steel), 1.9))
    a.line(curve((33, 97), (50, 101), (67, 97)), ink(steel), 1.9)
    a.pair(el(19, 49, 7.4, 7.4), face)
    a.shape(sym((50, 32), (67, 34), (79, 50), (77, 64), (65, 75), (50, 78)), face, off=(-3, -3.2))
    # open helmet, raised visor, plume
    a.shape(blob((50, 14), (46, 5), (55, 1.6), (70, 4), (82, 14), (85, 25), (74, 22), (66, 16), (56, 17)), plume)
    a.shape(Path([('M', [(18, 44)]), ('C', [(18, 22), (32, 12), (50, 12)]), ('C', [(68, 12), (82, 22), (82, 44)]),
                  ('C', [(70, 38), (60, 36), (50, 36)]), ('C', [(40, 36), (30, 38), (18, 44)]), ('Z', [])]), steel)
    a.shape(blob((21, 38), (30, 25), (50, 21), (70, 25), (79, 38), (66, 33), (50, 31), (34, 33)), tint(steel, 0.35), w=2.3)
    for x in (38, 44, 50, 56, 62):
        a.line(seg((x, 25.2), (x, 28)), ink(steel), 1.7)
    a.eyes(50, 53, 14, 5.6, 7, '#4F8F5B')
    a.shape(el(50, 61.4, 4.8, 3.6), '#4A3444', w=0)
    a.fill(el(48.4, 60.2, 1.4, 0.8, -15), WHITE, 0.7)
    a.mouth(50, 68.4, 'smile', 4.2)
    a.blush(50, 63.4, 21, 4, 2.4)
    # sword and shield
    sword(a, 83, 101, 91, 60)
    a.shape(limb(66, 85, 79, 92, 9, 8), steel)
    a.shape(el(82, 94, 5.2), steel)
    a.shape(Path([('M', [(7, 80)]), ('L', [(34, 80)]), ('C', [(36, 96), (31, 106), (20.5, 112)]),
                  ('C', [(10, 106), (5, 96), (7, 80)]), ('Z', [])]), plume)
    a.shape(drop(20.5, 84, 104, 13), '#8FE4FF', w=2)
    a.gloss(17.6, 97, 2.2, 1.2, -60, 0.95)


def bjorn(a):
    fur, pale, beard, steel = '#D8B48C', '#FFF3DF', '#F2A33D', '#AEBBD0'
    feet(a, '#FFB7A8', 112, 12, 7, 4)
    a.shape(sym((50, 70), (67, 79), (73, 97), (64, 110), (50, 112)), '#5C7FB5')
    a.shape(rr(27.6, 100, 44.8, 6.6, 2.4), '#7A4F36', w=2.2)
    a.shape(el(50, 103.3, 4.6, 4.6), GOLD, w=2.1)
    # fur cape
    a.shape(scallop(50, 80, 28, 7, 11, 0.16), '#8F7A78')
    a.pair(el(17, 44, 8, 8), fur)
    a.pfill(el(17.5, 45, 4.2), '#FFB7A8')
    a.shape(sym((50, 24), (70, 28), (85, 48), (88, 62), (74, 76), (50, 79)), fur, off=(-3, -3.2),
            inner=lambda: (a.fill(el(27, 68, 16, 14), pale), a.fill(el(73, 68, 16, 14), pale)))
    # plaited beard
    a.shape(blob((30, 64), (40, 62), (50, 66), (60, 62), (70, 64), (68, 78), (58, 88), (50, 97), (42, 88), (32, 78)), beard)
    a.line(curve((42, 75), (45, 82), (49, 88)), ink(beard), 1.5)
    a.line(curve((58, 75), (55, 82), (51, 88)), ink(beard), 1.5)
    a.shape(rr(45.8, 91, 8.4, 4.6, 1.8), GOLD, w=1.9)
    a.shape(poly([(47, 95.4), (53, 95.4), (50, 102)], 1.4), beard, w=2)
    # helmet with horns
    a.pair(blob((23, 34), (10, 31), (3, 17), (6, 6), (12, 17), (28, 22)), '#FFF0CF')
    a.pline(curve((7.6, 22), (11, 21.4), (13, 18)), '#B89A64', 1.5)
    a.shape(Path([('M', [(19, 41)]), ('C', [(19, 20), (32, 10), (50, 10)]), ('C', [(68, 10), (81, 20), (81, 41)]),
                  ('C', [(60, 37), (40, 37), (19, 41)]), ('Z', [])]), steel)
    a.shape(poly([(46, 10), (54, 10), (55, 47), (50, 51), (45, 47)], 2), GOLD, w=2.3)
    a.shape(blob((17, 38), (50, 33), (83, 38), (83, 45), (50, 40), (17, 45)), GOLD, w=2.3)
    a.shape(poly([(46, 33), (54, 33), (54, 46), (50, 49.6), (46, 46)], 1.8), GOLD, w=2.1)
    a.gloss(33, 22, 5, 2.2, -38, 0.8)
    a.eyes(50, 55, 16, 5.6, 7, '#3F7FC4')
    a.shape(el(50, 60.4, 3, 2.1), '#B4505A', w=0)
    a.blush(50, 65, 27, 4, 2.4)
    a.mouth(50, 68.4, 'smile', 4.4, '#7A3F1C')
    # round shield
    a.shape(el(17, 94, 15, 15), '#B8774A', inner=lambda: (
        a.fill(poly([(17, 94), (17, 70), (41, 94)]), '#E8505F'),
        a.fill(poly([(17, 94), (17, 118), (-8, 94)]), '#E8505F')))
    a.shape(el(17, 94, 4.8), STEEL, w=2.2)
    a.shape(el(80, 92, 6, 5.4), fur)


def masala(a):
    fur, muzzle, apron, saffron = '#9C6644', '#FFDDB0', '#FFF8EA', '#FF9A2E'
    feet(a, fur, 111, 14, 9.6, 5)
    a.shape(sym((50, 68), (69, 78), (76, 97), (66, 110), (50, 112)), fur)
    a.shape(poly([(37, 80), (63, 80), (68, 95), (66, 109), (34, 109), (32, 95)], 4), apron)
    a.shape(poly([(41, 94), (59, 94), (57, 105), (43, 105)], 2.4), '#FFE0A8', w=1.9)
    a.fill(star(50, 99, 3, 5, 0.5, 0.3), '#E8505F')
    a.pair(el(24, 27, 11, 11), fur)
    a.pfill(el(24.5, 28, 5.4), '#E0A070')
    a.shape(sym((50, 21), (70, 24), (86, 43), (86, 60), (71, 76), (50, 79)), fur, off=(-3.2, -3.4))
    a.shape(el(50, 64, 16.5, 12.6), muzzle, w=0)
    # soft saffron chef's cap
    a.shape(blob((24, 27), (18, 14), (31, 5), (46, 8), (57, 2.4), (74, 7), (82, 17), (75, 28), (50, 22)), saffron)
    a.line(curve((37, 21), (36, 15), (39, 11)), ink(saffron), 1.6)
    a.line(curve((52, 20), (53, 14), (57, 10)), ink(saffron), 1.6)
    a.line(curve((65, 22), (68, 17), (73, 15)), ink(saffron), 1.6)
    a.shape(blob((23, 26), (50, 19), (77, 26), (78, 34), (50, 27.4), (22, 34)), '#E8505F')
    a.eyes(50, 49, 16, 5.8, 7.2, '#B8622E')
    a.shape(el(50, 59, 6, 4.2), '#42283B', w=0)
    a.fill(el(48, 57.6, 1.8, 0.9, -15), WHITE, 0.7)
    a.mouth(50, 67, 'grin', 5)
    a.blush(50, 62, 25, 4.4, 2.6, '#FF7F6F', 0.7)
    # neckerchief
    a.shape(poly([(34, 77), (66, 77), (50, 90)], 3), saffron, w=2.3)
    # chilli and a pan of curry
    a.shape(blob((10, 79), (16, 80), (17, 89), (13, 99), (8, 104), (9, 94), (7, 86)), '#F0443E', w=2.3)
    a.line(curve((12, 80), (13, 76), (17, 73)), '#4F9A3C', 2.8)
    a.shape(limb(29, 86, 18, 93, 11, 10), fur)
    a.line(seg((78, 92), (67, 95)), ink('#4A4F6B'), 5.6)
    a.shape(blob((69, 88), (98, 88), (95, 100), (83, 104), (72, 100)), '#5A6284')
    a.shape(el(83.5, 88.4, 14.6, 4.8), '#FFB02E')
    a.fill(el(79, 88, 2.2, 1.2), '#D9441F')
    a.fill(el(87, 89, 2.4, 1.2), '#6CC24A')
    a.shape(limb(71, 84, 73, 93, 11, 10), fur)


ALL = {f.__name__: f for f in (
    chai, mango, ollie, pixel, sprout, nimbus, forge, inspector_ink, raiko, kero,
    ponpoko, yuki, kinmaru, daru, mecha_kenji, astro, glorp, tsuki, sol, ember,
    blaze, marina, captain_flip, merlina, sir_prickle, bjorn, masala)}
