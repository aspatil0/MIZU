"""Art that isn't a buddy. Each entry is exported as res/drawable/<name>.xml."""
from kit import *  # noqa: F401,F403


def theme_body(a):
    """A simple, gender-neutral figure that fills like a glass."""
    base, dark, line = '#4CCBF2', '#2BA3DA', '#12466F'
    parts = [
        limb(57, 69, 57.4, 89, 14.4, 11), limb(43, 69, 42.6, 89, 14.4, 11),
        limb(57.4, 89, 57, 107, 10.8, 8.4), limb(42.6, 89, 43, 107, 10.8, 8.4),
        el(58.8, 111.6, 6.6, 3.8), el(41.2, 111.6, 6.6, 3.8),
        limb(64.6, 38, 72.4, 54, 10, 8.2), limb(35.4, 38, 27.6, 54, 10, 8.2),
        limb(72.4, 54, 75.4, 67, 8, 6.8), limb(27.6, 54, 24.6, 67, 8, 6.8),
        el(76.2, 70.6, 4.2, 5, -12), el(23.8, 70.6, 4.2, 5, 12),
        rr(44.8, 20, 10.4, 13, 3),
        sym((50, 29.4), (60, 30.6), (68.6, 36), (66.4, 47), (63.6, 56), (64.6, 64), (63.4, 72), (50, 75)),
        el(50, 14.4, 10.2, 10.6),
    ]
    # Outline every part first, then fill them all, so they merge into one figure.
    for p in parts:
        a.line(p, line, 4.6)
    for p in parts:
        a.fill(p, dark)
    for p in parts:
        with a.clip(p):
            a.fill(p.shift(-1.8, -1.6), base)
    # Highlights, like light on glass.
    a.fill(el(45.8, 10, 3.2, 1.8, -38), '#FFFFFF', 0.75)
    a.line(curve((38.6, 38), (38.8, 45), (40.8, 53)), '#FFFFFF', 2.1, 0.6)
    a.line(curve((39.2, 75), (39, 83), (39.6, 91)), '#FFFFFF', 1.8, 0.45)
    # A water-drop heart.
    a.fill(drop(53.4, 38, 50.5, 8.6), '#D9FAFF', 0.95)


ALL = {'theme_body': theme_body}


# ------------------------------------------------------------------ quick add icons

# The app swaps WATER and WATER_LIGHT for each drink's colour (see ServingIcon.kt). If you change
# them, change them there too, and use them only for the drink itself.
WATER, WATER_LIGHT, GLASS = '#3FA9FF', '#8AD4FF', '#EAF6FF'


def _water(a, top):
    """Water inside a container, with a lighter wavy surface. Call it while drawing a shape."""
    a.fill(blob((0, top), (25, top - 2.5), (50, top), (75, top + 2.5), (100, top), (100, 130), (0, 130)), WATER)
    a.fill(blob((0, top), (25, top - 2.5), (50, top), (75, top + 2.5), (100, top), (100, top + 6), (75, top + 8),
                (50, top + 6), (25, top + 4), (0, top + 6)), WATER_LIGHT)


def _tumbler(a, top, half_top, half_bottom, water):
    cup = poly([(50 - half_top, top), (50 + half_top, top), (50 + half_bottom, 108), (50 - half_bottom, 108)],
               [4, 4, 12, 12])
    a.shape(cup, GLASS, out='#1B5FB8', w=4, inner=lambda: _water(a, water))
    a.line(curve((50 - half_top + 10, top + 14), (50 - half_bottom + 8, 92)), '#FFFFFF', 4, 0.85)


def icon_glass(a):
    _tumbler(a, 34, 29, 22, 58)


def icon_glass_large(a):
    a.line(seg((60, 30), (72, 4)), '#1B5FB8', 8)
    a.line(seg((60, 30), (72, 4)), '#FF7F93', 4.4)
    _tumbler(a, 18, 31, 22, 40)


def icon_bottle(a):
    a.shape(rr(39, 4, 22, 15, 4.5), '#2F8CFF', out='#1B5FB8', w=4)
    body = sym((50, 20), (58, 21), (61, 32), (74, 46), (74, 100), (66, 112), (50, 114), k=0.75)
    a.shape(body, GLASS, out='#1B5FB8', w=4, inner=lambda: (
        _water(a, 50), a.fill(rr(0, 70, 100, 20, 0), '#FFFFFF', 0.92),
        a.fill(drop(50, 72, 88, 11), '#2F8CFF')))
    a.line(curve((36, 52), (34.5, 60)), '#FFFFFF', 4, 0.9)


def icon_bottle_large(a):
    a.line(arc(78, 72, 15, -80, 80, 22), '#1B5FB8', 12)
    a.line(arc(78, 72, 15, -80, 80, 22), '#5BC0FF', 5)
    a.shape(rr(32, 3, 28, 16, 5), '#FFB84D', out='#935500', w=4)
    body = poly([(34, 20), (58, 20), (60, 30), (80, 42), (80, 114), (12, 114), (12, 42), (32, 30)],
                [2, 2, 6, 12, 13, 13, 12, 6])
    a.shape(body, GLASS, out='#1B5FB8', w=4, inner=lambda: _water(a, 52))
    for y in (66, 79, 92):
        a.line(seg((56, y), (68, y)), '#FFFFFF', 3.4, 0.95)
    a.line(curve((24, 56), (23, 74), (24, 96)), '#FFFFFF', 4.4, 0.85)


LINE, CHINA = '#1B5FB8', '#FFFFFF'


def icon_tea_glass(a):
    """A small ribbed tea glass, for cutting chai."""
    glass = poly([(27, 46), (73, 46), (66, 108), (34, 108)], [4, 4, 9, 9])
    a.shape(glass, GLASS, out=LINE, w=4, inner=lambda: _water(a, 60))
    for top, bottom in ((39, 42), (50, 50), (61, 58)):
        a.line(seg((top, 74), (bottom, 98)), '#FFFFFF', 3.2, 0.55)


def _rim(a, cx, y, rx, ry):
    """The top of a cup, with the drink inside."""
    a.shape(el(cx, y, rx, ry), CHINA, out=LINE, w=4)
    a.fill(el(cx, y + 0.8, rx - 5, ry - 3), WATER)
    a.fill(el(cx - rx * 0.24, y - 0.4, rx * 0.36, (ry - 3) * 0.42), WATER_LIGHT)


def _steam(a, xs, bottom):
    for x in xs:
        a.line(curve((x, bottom), (x - 4, bottom - 7), (x + 3, bottom - 14), (x, bottom - 21)), '#9CC4EC', 4, 0.9)


def _teacup(a, top, half):
    a.shape(el(48, 107, 41, 7.5), '#D9EBFB', out=LINE, w=4)
    handle = arc(46 + half * 0.86, top + (104 - top) * 0.42, 12, -85, 85, (104 - top) * 0.25)
    a.line(handle, LINE, 12)
    a.line(handle, CHINA, 4.6)
    a.shape(poly([(46 - half, top), (46 + half, top), (46 + half * 0.58, 104), (46 - half * 0.58, 104)],
                 [2, 2, 15, 15]), CHINA, out=LINE, w=4)
    _rim(a, 46, top, half, 9)
    _steam(a, (38, 54), top - 14)


def icon_cup(a):
    _teacup(a, 64, 29)


def icon_cup_large(a):
    _teacup(a, 50, 34)


def icon_mug(a):
    handle = arc(70, 74, 17, -85, 85, 19)
    a.line(handle, LINE, 13)
    a.line(handle, '#5BC0FF', 5.4)
    a.shape(rr(12, 40, 60, 73, 12), '#5BC0FF', out=LINE, w=4, inner=lambda: (
        a.fill(rr(0, 66, 100, 22, 0), '#FFFFFF', 0.92), a.fill(heart(42, 77, 7.5), '#FF7F93')))
    _rim(a, 42, 41, 30, 9)
    _steam(a, (34, 50), 27)


def icon_coconut(a):
    """A green coconut with its top cut off, and a straw."""
    a.shape(blob((50, 42), (76, 48), (87, 74), (74, 102), (50, 113), (26, 102), (13, 74), (24, 48)),
            '#6CC24A', out='#22631F', w=4, inner=lambda: (
                a.line(curve((29, 62), (25, 80), (34, 98)), '#FFFFFF', 4.4, 0.45)))
    a.shape(el(50, 47, 25, 9.5), '#FFFDF2', out='#22631F', w=4)
    a.fill(el(50, 47.8, 15, 4.8), WATER)
    a.line(seg((53, 47), (69, 9)), '#B5354F', 8)
    a.line(seg((53, 47), (69, 9)), '#FF7F93', 4.4)


def icon_carton(a):
    """A small juice box. Its band takes the drink's colour."""
    a.line(seg((58, 34), (62, 7)), '#B5354F', 7.4)
    a.line(seg((58, 34), (62, 7)), '#FF7F93', 4)
    a.shape(rr(23, 31, 54, 81, 6), CHINA, out=LINE, w=4, inner=lambda: (
        a.fill(rr(0, 52, 100, 40, 0), WATER), a.fill(rr(0, 52, 100, 5, 0), WATER_LIGHT),
        a.fill(drop(50, 60, 86, 12), '#FFFFFF', 0.95)))


CLAY, CLAY_RIM, CLAY_LINE = '#D9824F', '#EBA77C', '#7A3416'
STEEL, STEEL_DARK, STEEL_LINE = '#D3DDE8', '#AEBBCB', '#4F6178'


def _drink_top(a, cx, y, rx, ry, rim, line):
    """The top of a cup or bowl in its own material, with the drink inside."""
    a.shape(el(cx, y, rx, ry), rim, out=line, w=4)
    a.fill(el(cx, y + 0.8, rx - 5, ry - 3), WATER)
    a.fill(el(cx - rx * 0.24, y - 0.4, rx * 0.36, (ry - 3) * 0.42), WATER_LIGHT)


def _kulhad(a, top, half_top, half_bottom):
    """A clay cup: wide at the top, narrow at the base, with a darker band of wet clay."""
    cup = poly([(50 - half_top, top), (50 + half_top, top), (50 + half_bottom, 108), (50 - half_bottom, 108)],
               [3, 3, 9, 9])
    a.shape(cup, CLAY, out=CLAY_LINE, w=4, inner=lambda: (
        a.fill(rr(0, 92, 100, 30, 0), CLAY_LINE, 0.22),
        a.line(curve((50 - half_top + 9, top + 13), (50 - half_bottom + 6, 96)), '#FFFFFF', 4, 0.4)))
    _drink_top(a, 50, top, half_top, 8.5, CLAY_RIM, CLAY_LINE)
    _steam(a, (42, 58), top - 13)


def icon_kulhad(a):
    """For kulhad chai and lassi."""
    _kulhad(a, 54, 30, 19)


def icon_kulhad_large(a):
    _kulhad(a, 38, 34, 21)


def icon_tumbler(a):
    """A South Indian steel tumbler standing in its bowl (davara), for filter coffee."""
    a.shape(el(50, 84, 40, 8), STEEL_DARK, out=STEEL_LINE, w=4)
    tumbler = poly([(31, 32), (69, 32), (64, 102), (36, 102)], [3, 3, 6, 6])
    a.shape(tumbler, STEEL, out=STEEL_LINE, w=4, inner=lambda: (
        a.line(curve((39, 44), (41, 92)), '#FFFFFF', 4.4, 0.9)))
    _drink_top(a, 50, 32, 19, 7, STEEL, STEEL_LINE)
    bowl = poly([(10, 84), (90, 84), (79, 110), (21, 110)], [2, 2, 12, 12])
    a.shape(bowl, STEEL, out=STEEL_LINE, w=4, inner=lambda: (
        a.line(curve((20, 91), (30, 103)), '#FFFFFF', 4, 0.9)))
    _steam(a, (43, 57), 19)


def icon_katori(a):
    """A small steel bowl, for sol kadhi."""
    a.shape(el(50, 104, 17, 5), STEEL_DARK, out=STEEL_LINE, w=4)
    bowl = poly([(13, 64), (87, 64), (73, 101), (27, 101)], [2, 2, 16, 16])
    a.shape(bowl, STEEL, out=STEEL_LINE, w=4, inner=lambda: (
        a.line(curve((22, 72), (32, 93)), '#FFFFFF', 4.4, 0.9)))
    _drink_top(a, 50, 64, 37, 10, STEEL, STEEL_LINE)


ALL.update({f.__name__: f for f in (
    icon_glass, icon_glass_large, icon_bottle, icon_bottle_large,
    icon_tea_glass, icon_cup, icon_cup_large, icon_mug, icon_coconut, icon_carton,
    icon_kulhad, icon_kulhad_large, icon_tumbler, icon_katori)})
