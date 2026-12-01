"""Builds the buddy art.

    python tools/art/build.py preview out.html [--happy] [--silhouette] [id ...]
    python tools/art/build.py check                   finds buddies that don't fit the 100 x 120 box
    python tools/art/build.py export id [id ...]      writes res/drawable/buddy_<id>.xml
                                                      (or theme_body.xml for theme_body)
    python tools/art/build.py icons                   writes the launcher icon and splash from Mizu
    python tools/art/build.py export --all            overwrites EVERY buddy

The XML files are what ship. A designer can edit or replace one directly, so `export` only
touches the ids you name: exporting a buddy replaces any hand-made version of it.
"""
import os
import re
import sys

sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))

from kit import Art  # noqa: E402
import buddies  # noqa: E402
import scenes  # noqa: E402

RES = os.path.normpath(os.path.join(
    os.path.dirname(os.path.abspath(__file__)), '..', '..', 'app', 'src', 'main', 'res', 'drawable'))


def draw(buddy_id):
    art = Art()
    (buddies.ALL.get(buddy_id) or scenes.ALL[buddy_id])(art)
    over = overflow(art)
    if max(over) > 0.05:
        art.fit(*over)
    return art


def preview(path, ids, happy, silhouette):
    cells = []
    for i in ids:
        inner = draw(i).svg(i, happy, '#B9D0EA' if silhouette else None)
        cells.append('<div><svg viewBox="0 0 100 120">%s</svg><p>%s</p></div>' % (inner, i))
    html = ('<!doctype html><meta charset="utf-8"><style>body{margin:0;background:#16263B;color:#EAF2FA;'
            'font:13px sans-serif;display:grid;grid-template-columns:repeat(var(--c,5),1fr);gap:10px;padding:12px}'
            'div{text-align:center}svg{width:100%%;overflow:visible}p{margin:2px}</style>%s' % ''.join(cells))
    with open(path, 'w', encoding='utf-8') as f:
        f.write(html)


def overflow(art):
    """How far each side's outline goes outside the 100 x 120 box: (left, top, right, bottom)."""
    nums = re.compile(r'-?[0-9.]+')
    worst = [0, 0, 0, 0]

    def walk(nodes):
        for n in nodes:
            if n['t'] == 'clip' or n.get('hidden'):
                continue  # clipped markings can't stick out, and the alternate faces match the normal one
            if n['t'] == 'group':
                walk(n['children'])
                continue
            half, pos = n.get('sw', 0) / 2, None
            for cmd, body in re.findall(r'([MLCZ])([^MLCZ]*)', n['d']):
                v = [float(x) for x in nums.findall(body)]
                p = list(zip(v[::2], v[1::2]))
                pts = p
                if cmd == 'C':
                    a, b, c, d = pos, *p
                    pts = [tuple((1 - t) ** 3 * a[k] + 3 * (1 - t) ** 2 * t * b[k] + 3 * (1 - t) * t * t * c[k]
                                 + t ** 3 * d[k] for k in (0, 1)) for t in (i / 10 for i in range(11))]
                for x, y in pts:
                    for k, over in enumerate((half - x, half - y, x + half - 100, y + half - 120)):
                        worst[k] = max(worst[k], over)
                if p:
                    pos = p[-1]
    walk(art.root)
    return worst


def icons():
    mizu = draw('mizu')
    # The splash icon area is 288 dp. Mizu must be 120 x 144 dp there, like in SplashOverlay.kt.
    # Launcher icons are 108 dp, and only the middle 66 dp is never cropped.
    files = {
        'splash_mizu': mizu.flat('#B9D0EA').placed_xml(288, 1.2, 84, 72),
        'ic_launcher_foreground': mizu.placed_xml(108, 0.56, 26, 19.5),
        'ic_launcher_monochrome': mizu.flat('#FFFFFF').placed_xml(108, 0.56, 26, 19.5),
    }
    for name, xml in files.items():
        with open(os.path.join(RES, name + '.xml'), 'w', encoding='utf-8', newline='\n') as f:
            f.write(xml)
    print('exported', ', '.join(files))


def main():
    args = sys.argv[1:]
    if not args or args[0] not in ('preview', 'check', 'icons', 'export'):
        sys.exit(__doc__)
    flags = {a for a in args if a.startswith('--')}
    names = [a for a in args[1:] if not a.startswith('--')]
    if args[0] == 'preview':
        out, ids = names[0], names[1:] or list(buddies.ALL)
        preview(out, ids, '--happy' in flags, '--silhouette' in flags)
        return
    if args[0] == 'check':
        bad = 0
        for i in buddies.ALL:
            fit = draw(i).root[0].get('fit')
            if fit and fit[0] < 0.96:
                bad += 1
                print('%-16s had to shrink to %d %%: move its parts back inside the box' % (i, fit[0] * 100))
        print('%d buddies, %d far outside the box' % (len(buddies.ALL), bad))
        sys.exit(1 if bad else 0)
    if args[0] == 'icons':
        icons()
        return
    ids = list(buddies.ALL) if '--all' in flags else names
    if not ids:
        sys.exit(__doc__)
    for i in ids:
        name = i if i in scenes.ALL else 'buddy_' + i
        with open(os.path.join(RES, name + '.xml'), 'w', encoding='utf-8', newline='\n') as f:
            f.write(draw(i).xml())
    print('exported %d' % len(ids))


if __name__ == '__main__':
    main()
