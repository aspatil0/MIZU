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


ALL.update({f.__name__: f for f in (icon_glass, icon_glass_large, icon_bottle, icon_bottle_large)})
