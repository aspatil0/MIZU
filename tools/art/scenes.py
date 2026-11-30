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
