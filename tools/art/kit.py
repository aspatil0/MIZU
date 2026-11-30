"""Small vector drawing kit for the Mizu buddies.

Every buddy is drawn in a 100 x 120 box. The kit builds in the style guide, so the crew matches:
  * a 2.6-unit outline in a darker tone of each part's own colour
  * two-tone cel shading, lit from the top left
  * big eyes with exactly one highlight each
  * separate `eyes`, `eyes_closed`, `eyes_happy`, `mouth` and `mouth_happy` groups, which the
    app switches between for blinking and happy reactions

It exports plain Android VectorDrawable XML, plus SVG for previews.
"""
import colorsys
import math
from contextlib import contextmanager

KAPPA = 0.5523
OUTLINE = 2.6


# ------------------------------------------------------------------ colour

def _rgb(c):
    c = c.lstrip('#')
    return [int(c[i:i + 2], 16) / 255 for i in (0, 2, 4)]


def _hex(r, g, b):
    return '#%02X%02X%02X' % tuple(max(0, min(255, round(v * 255))) for v in (r, g, b))


def mix(a, b, t):
    x, y = _rgb(a), _rgb(b)
    return _hex(*[p + (q - p) * t for p, q in zip(x, y)])


def shade(c):
    """Shadow tone: darker, a little richer, and pulled towards violet."""
    r, g, b = _rgb(c)
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    if s < 0.12 or l > 0.93:
        return mix(c, '#5B6FB0', 0.26)
    return mix(_hex(*colorsys.hls_to_rgb(h, l * 0.80, min(1, s * 1.02))), '#6A3FA0', 0.09)


def ink(c):
    """Outline tone: a deep version of the same colour, never pure black."""
    r, g, b = _rgb(c)
    h, l, s = colorsys.rgb_to_hls(r, g, b)
    if s < 0.12 or l > 0.93:
        return mix('#2C3557', c, 0.06)
    return mix(_hex(*colorsys.hls_to_rgb(h, min(0.25, l * 0.38), min(1, s * 0.8))), '#1B1B45', 0.30)


def tint(c, t=0.4):
    return mix(c, '#FFFFFF', t)


# ------------------------------------------------------------------ paths

class Path:
    """A list of (command, points) using only absolute M, L, C and Z."""

    def __init__(self, segs):
        self.segs = segs

    def map(self, f):
        return Path([(c, [f(x, y) for x, y in pts]) for c, pts in self.segs])

    def shift(self, dx, dy=0):
        return self.map(lambda x, y: (x + dx, y + dy))

    def mirror(self, cx=50):
        return self.map(lambda x, y: (2 * cx - x, y))

    def scale(self, sx, sy=None, cx=50, cy=60):
        sy = sx if sy is None else sy
        return self.map(lambda x, y: (cx + (x - cx) * sx, cy + (y - cy) * sy))

    def rot(self, deg, cx=50, cy=60):
        a = math.radians(deg)
        ca, sa = math.cos(a), math.sin(a)
        return self.map(lambda x, y: (cx + (x - cx) * ca - (y - cy) * sa,
                                      cy + (x - cx) * sa + (y - cy) * ca))

    def __add__(self, other):
        return Path(self.segs + other.segs)

    @property
    def d(self):
        def n(v):
            s = '%.2f' % v
            return s.rstrip('0').rstrip('.') if '.' in s else s
        out = []
        for c, pts in self.segs:
            out.append(c + ' '.join('%s,%s' % (n(x), n(y)) for x, y in pts))
        return ' '.join(out)


def el(cx, cy, rx, ry=None, rot=0):
    ry = rx if ry is None else ry
    kx, ky = rx * KAPPA, ry * KAPPA
    p = Path([
        ('M', [(cx, cy - ry)]),
        ('C', [(cx + kx, cy - ry), (cx + rx, cy - ky), (cx + rx, cy)]),
        ('C', [(cx + rx, cy + ky), (cx + kx, cy + ry), (cx, cy + ry)]),
        ('C', [(cx - kx, cy + ry), (cx - rx, cy + ky), (cx - rx, cy)]),
        ('C', [(cx - rx, cy - ky), (cx - kx, cy - ry), (cx, cy - ry)]),
        ('Z', []),
    ])
    return p.rot(rot, cx, cy) if rot else p


def poly(pts, r=0):
    """Polygon with corners rounded by r (one value, or one per corner)."""
    n = len(pts)
    rs = list(r) if isinstance(r, (list, tuple)) else [r] * n
    segs = []
    for i in range(n):
        p0, p1, p2 = pts[i - 1], pts[i], pts[(i + 1) % n]
        d1 = math.dist(p0, p1) or 1
        d2 = math.dist(p1, p2) or 1
        q = min(rs[i], d1 / 2, d2 / 2)
        a = (p1[0] + (p0[0] - p1[0]) * q / d1, p1[1] + (p0[1] - p1[1]) * q / d1)
        b = (p1[0] + (p2[0] - p1[0]) * q / d2, p1[1] + (p2[1] - p1[1]) * q / d2)
        segs.append(('M' if i == 0 else 'L', [a]))
        if q > 0:
            t = 0.6
            segs.append(('C', [(a[0] + (p1[0] - a[0]) * t, a[1] + (p1[1] - a[1]) * t),
                               (b[0] + (p1[0] - b[0]) * t, b[1] + (p1[1] - b[1]) * t), b]))
    segs.append(('Z', []))
    return Path(segs)


def rr(x, y, w, h, r=4):
    return poly([(x, y), (x + w, y), (x + w, y + h), (x, y + h)], r)


def _spline(pts, closed, k):
    n = len(pts)
    segs = [('M', [pts[0]])]
    for i in range(n if closed else n - 1):
        if closed:
            p0, p1, p2, p3 = pts[i - 1], pts[i], pts[(i + 1) % n], pts[(i + 2) % n]
        else:
            p0, p1, p2 = pts[max(i - 1, 0)], pts[i], pts[i + 1]
            p3 = pts[min(i + 2, n - 1)]
        segs.append(('C', [(p1[0] + (p2[0] - p0[0]) * k / 6, p1[1] + (p2[1] - p0[1]) * k / 6),
                           (p2[0] - (p3[0] - p1[0]) * k / 6, p2[1] - (p3[1] - p1[1]) * k / 6), p2]))
    if closed:
        segs.append(('Z', []))
    return Path(segs)


def blob(*pts, k=1.0):
    """Smooth closed shape through the points."""
    return _spline(list(pts), True, k)


def sym(*half, k=1.0):
    """Smooth shape that's symmetric about x = 50. List the right side from top to bottom."""
    left = [(100 - x, y) for x, y in reversed(half) if abs(x - 50) > 0.01]
    return _spline(list(half) + left, True, k)


def curve(*pts, k=1.0):
    """Smooth open line, for strokes."""
    return _spline(list(pts), False, k)


def seg(*pts):
    """Straight open line, for strokes."""
    return Path([('M' if i == 0 else 'L', [p]) for i, p in enumerate(pts)])


def arc(cx, cy, r, a0, a1, ry=None):
    """Open arc from angle a0 to a1 (degrees: 0 = right, 90 = down)."""
    ry = r if ry is None else ry
    n = max(1, math.ceil(abs(a1 - a0) / 60))
    step = math.radians((a1 - a0) / n)
    t = 4 / 3 * math.tan(step / 4)
    a = math.radians(a0)
    segs = [('M', [(cx + r * math.cos(a), cy + ry * math.sin(a))])]
    for _ in range(n):
        b = a + step
        segs.append(('C', [
            (cx + r * (math.cos(a) - t * math.sin(a)), cy + ry * (math.sin(a) + t * math.cos(a))),
            (cx + r * (math.cos(b) + t * math.sin(b)), cy + ry * (math.sin(b) - t * math.cos(b))),
            (cx + r * math.cos(b), cy + ry * math.sin(b))]))
        a = b
    return Path(segs)


def star(cx, cy, r, n=5, inner=0.5, rnd=1.0, rot=0):
    pts = []
    for i in range(n * 2):
        rad = r if i % 2 == 0 else r * inner
        a = -math.pi / 2 + i * math.pi / n + math.radians(rot)
        pts.append((cx + math.cos(a) * rad, cy + math.sin(a) * rad))
    return poly(pts, rnd)


def limb(x1, y1, x2, y2, w1, w2=None):
    """Rounded arm or leg between two points. w1 and w2 are the widths at each end."""
    w2 = w1 if w2 is None else w2
    a = math.degrees(math.atan2(y2 - y1, x2 - x1))
    start = arc(x1, y1, w1 / 2, a + 90, a + 270)
    end = arc(x2, y2, w2 / 2, a - 90, a + 90)
    return Path(start.segs + [('L', end.segs[0][1])] + end.segs[1:] + [('Z', [])])


def leaf(x0, y0, x1, y1, w):
    """Pointed leaf from one tip to the other. w is its full width."""
    dx, dy = x1 - x0, y1 - y0
    ln = math.hypot(dx, dy)
    nx, ny = -dy / ln * w * 0.68, dx / ln * w * 0.68

    def at(t, s):
        return (x0 + dx * t + nx * s, y0 + dy * t + ny * s)
    return Path([('M', [(x0, y0)]),
                 ('C', [at(0.25, 1), at(0.72, 1), (x1, y1)]),
                 ('C', [at(0.72, -1), at(0.25, -1), (x0, y0)]), ('Z', [])])


def drop(cx, top, bottom, w):
    """Water drop."""
    h = bottom - top
    r = w / 2
    return Path([
        ('M', [(cx, top)]),
        ('C', [(cx + r * 0.22, top + h * 0.18), (cx + r, top + h * 0.40), (cx + r, top + h * 0.65)]),
        ('C', [(cx + r, top + h * 0.86), (cx + r * 0.56, bottom), (cx, bottom)]),
        ('C', [(cx - r * 0.56, bottom), (cx - r, top + h * 0.86), (cx - r, top + h * 0.65)]),
        ('C', [(cx - r, top + h * 0.40), (cx - r * 0.22, top + h * 0.18), (cx, top)]),
        ('Z', []),
    ])


def flame(cx, top, bottom, w, lean=0.0):
    """Flame that leans sideways by `lean` units at its tip."""
    h = bottom - top
    r = w / 2
    return Path([
        ('M', [(cx + lean, top)]),
        ('C', [(cx + lean * 0.2 + r * 0.1, top + h * 0.25), (cx + r * 1.1, top + h * 0.42), (cx + r, top + h * 0.7)]),
        ('C', [(cx + r * 0.95, top + h * 0.9), (cx + r * 0.5, bottom), (cx, bottom)]),
        ('C', [(cx - r * 0.55, bottom), (cx - r, top + h * 0.88), (cx - r, top + h * 0.68)]),
        ('C', [(cx - r, top + h * 0.42), (cx + lean - r * 0.5, top + h * 0.3), (cx + lean, top)]),
        ('Z', []),
    ])


def heart(cx, cy, s):
    return Path([
        ('M', [(cx, cy + s)]),
        ('C', [(cx - s * 1.5, cy), (cx - s * 1.1, cy - s * 1.1), (cx, cy - s * 0.35)]),
        ('C', [(cx + s * 1.1, cy - s * 1.1), (cx + s * 1.5, cy), (cx, cy + s)]),
        ('Z', []),
    ])


def scallop(cx, cy, rx, ry, n, depth=0.14, rot=0):
    """Fluffy outline made of n bumps, for clouds and wool.

    Bumps are evenly spaced along the edge and stick straight out from it, so flat ovals
    look as fluffy as circles.
    """
    steps = 720
    ring = [(cx + rx * math.cos(2 * math.pi * i / steps + math.radians(rot)),
             cy + ry * math.sin(2 * math.pi * i / steps + math.radians(rot))) for i in range(steps + 1)]
    total = sum(math.dist(ring[i], ring[i + 1]) for i in range(steps))
    pts, run = [ring[0]], 0.0
    for i in range(steps):
        run += math.dist(ring[i], ring[i + 1])
        if run >= total * len(pts) / n and len(pts) < n:
            pts.append(ring[i + 1])
    segs = [('M', [pts[0]])]
    for i in range(n):
        a, b = pts[i], pts[(i + 1) % n]
        dx, dy = b[0] - a[0], b[1] - a[1]
        k = depth * 4.2
        ox, oy = dy * k, -dx * k
        segs.append(('C', [(a[0] + ox, a[1] + oy), (b[0] + ox, b[1] + oy), b]))
    segs.append(('Z', []))
    return Path(segs)


# ------------------------------------------------------------------ drawing

class Art:
    EYE = '#1D2142'
    MOUTH = '#7A2340'
    TONGUE = '#FF8C9E'

    def __init__(self):
        self.root = []
        self._stack = [self.root]

    def _add(self, node):
        self._stack[-1].append(node)

    @contextmanager
    def _nest(self, node):
        self._add(node)
        self._stack.append(node['children'])
        yield
        self._stack.pop()

    def group(self, name, hidden=False):
        return self._nest({'t': 'group', 'name': name, 'hidden': hidden, 'children': []})

    def clip(self, path):
        return self._nest({'t': 'clip', 'd': path.d, 'children': []})

    # -- primitives

    def fill(self, path, color, alpha=1.0):
        self._add({'t': 'path', 'd': path.d, 'fill': color, 'fa': alpha})

    def line(self, path, color, w=1.8, alpha=1.0):
        self._add({'t': 'path', 'd': path.d, 'stroke': color, 'sw': w, 'sa': alpha})

    def shape(self, path, color, dark=None, out=None, w=OUTLINE, off=(-2.6, -3.0), inner=None):
        """One part: shadow tone, lit tone, then the outline.

        `inner` is an optional function that draws markings. They're clipped to the part and
        sit under its outline.
        """
        dark = dark or shade(color)
        self.fill(path, dark)
        with self.clip(path):
            self.fill(path.shift(*off), color)
            if inner:
                inner()
        if w:
            self.line(path, out or ink(color), w)

    def pair(self, path, color, **kw):
        """A part and its mirror image."""
        self.shape(path, color, **kw)
        self.shape(path.mirror(), color, **kw)

    def pfill(self, path, color, alpha=1.0):
        self.fill(path, color, alpha)
        self.fill(path.mirror(), color, alpha)

    def pline(self, path, color, w=1.8, alpha=1.0):
        self.line(path, color, w, alpha)
        self.line(path.mirror(), color, w, alpha)

    def gloss(self, cx, cy, rx=5, ry=2.8, rot=-32, alpha=0.55):
        self.fill(el(cx, cy, rx, ry, rot), '#FFFFFF', alpha)

    # -- faces

    def eyes(self, cx, cy, gap, rx=5.0, ry=6.2, iris='#5B8DEF', only=None, xs=None, line='#1D2142', white=False):
        """Big eyes in three moods. `only` ('l' or 'r') draws a single eye (eye patches)."""
        xs = xs or [cx - gap, cx + gap]
        if only == 'l':
            xs = xs[:1]
        elif only == 'r':
            xs = xs[1:]
        with self.group('eyes'):
            for x in xs:
                if white:
                    self.fill(el(x, cy, rx + 1.9, ry + 1.9), '#FFFFFF')
                    self.line(el(x, cy, rx + 1.9, ry + 1.9), line, 1.4)
                eye = el(x, cy, rx, ry)
                self.fill(eye, self.EYE)
                with self.clip(eye):
                    self.fill(el(x, cy + ry * 0.62, rx * 0.86, ry * 0.60), iris)
                self.fill(el(x - rx * 0.30, cy - ry * 0.36, rx * 0.40, rx * 0.44), '#FFFFFF')
        with self.group('eyes_closed', hidden=True):
            for x in xs:
                self.line(arc(x, cy - ry * 0.1, rx * 0.95, 25, 155, ry * 0.5), line, 2.5)
        with self.group('eyes_happy', hidden=True):
            for x in xs:
                self.line(arc(x, cy + ry * 0.42, rx * 0.98, 200, 340, ry * 0.95), line, 2.7)

    def led_eyes(self, cx, cy, gap, w=6.5, h=10, color='#7DF9FF'):
        """Glowing screen eyes for robots. Each has one highlight, like every other eye."""
        with self.group('eyes'):
            for x in (cx - gap, cx + gap):
                self.fill(rr(x - w / 2, cy - h / 2, w, h, w * 0.48), color)
                self.fill(el(x - w * 0.16, cy - h * 0.22, w * 0.19, w * 0.21), '#FFFFFF')
        with self.group('eyes_closed', hidden=True):
            for x in (cx - gap, cx + gap):
                self.line(seg((x - w * 0.55, cy), (x + w * 0.55, cy)), color, 2.4)
        with self.group('eyes_happy', hidden=True):
            for x in (cx - gap, cx + gap):
                self.line(seg((x - w * 0.62, cy + h * 0.2), (x, cy - h * 0.24), (x + w * 0.62, cy + h * 0.2)),
                          color, 2.6)

    def mouth(self, cx, cy, kind='smile', s=4.0, color='#1D2142', happy=True):
        with self.group('mouth'):
            if kind == 'smile':
                self.line(arc(cx, cy - s * 0.3, s, 25, 155, s * 0.85), color, 2.1)
            elif kind == 'cat':
                self.line(arc(cx - s * 0.62, cy, s * 0.62, 10, 175), color, 2.0)
                self.line(arc(cx + s * 0.62, cy, s * 0.62, 5, 170), color, 2.0)
            elif kind == 'fang':
                self.line(arc(cx, cy - s * 0.3, s * 1.15, 22, 158, s * 0.85), color, 2.1)
                self.fill(poly([(cx + s * 0.25, cy + s * 0.42), (cx + s * 0.95, cy + s * 0.22),
                                (cx + s * 0.72, cy + s * 1.15)], 0.5), '#FFFFFF')
            elif kind == 'smirk':
                self.line(curve((cx - s, cy + 0.2), (cx + s * 0.2, cy + s * 0.35), (cx + s, cy - s * 0.45)), color, 2.1)
            elif kind == 'o':
                self.fill(el(cx, cy, s * 0.5, s * 0.62), self.MOUTH)
            elif kind == 'grin':
                self._open_mouth(cx, cy - s * 0.4, s)
        with self.group('mouth_happy', hidden=True):
            if happy:
                self._open_mouth(cx, cy - s * 0.5, s * 1.12)

    def _open_mouth(self, cx, cy, s):
        m = Path([('M', [(cx - s, cy)]),
                  ('C', [(cx - s * 0.4, cy + s * 0.22), (cx + s * 0.4, cy + s * 0.22), (cx + s, cy)]),
                  ('C', [(cx + s * 0.95, cy + s * 1.05), (cx + s * 0.5, cy + s * 1.45), (cx, cy + s * 1.45)]),
                  ('C', [(cx - s * 0.5, cy + s * 1.45), (cx - s * 0.95, cy + s * 1.05), (cx - s, cy)]),
                  ('Z', [])])
        self.fill(m, self.MOUTH)
        with self.clip(m):
            self.fill(el(cx, cy + s * 1.35, s * 0.62, s * 0.5), self.TONGUE)
        self.line(m, self.EYE, 1.5)

    def blush(self, cx, cy, gap, rx=4.2, ry=2.5, color='#FF7F9F', alpha=0.6):
        self.fill(el(cx - gap, cy, rx, ry), color, alpha)
        self.fill(el(cx + gap, cy, rx, ry), color, alpha)

    # -- export

    def fit(self, left, top, right, bottom):
        """Shrinks and moves the whole drawing a little so its outline stays inside the box."""
        scale = min(100 / (100 + left + right), 120 / (120 + top + bottom))
        self.root = [{'t': 'group', 'name': 'fit', 'hidden': False, 'children': self.root,
                      'fit': (scale, (left - right) / 2 * scale, (top - bottom) / 2 * scale)}]

    def xml(self):
        out = ['<?xml version="1.0" encoding="utf-8"?>',
               '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
               '    android:width="100dp" android:height="120dp"',
               '    android:viewportWidth="100" android:viewportHeight="120">']
        self._xml(self.root, out, 1)
        out.append('</vector>')
        return '\n'.join(out) + '\n'

    def _xml(self, nodes, out, depth):
        pad = '    ' * depth
        for n in nodes:
            if n['t'] == 'path':
                a = []
                if 'fill' in n:
                    a.append('android:fillColor="%s"' % n['fill'])
                    if n['fa'] < 1:
                        a.append('android:fillAlpha="%.2f"' % n['fa'])
                else:
                    a += ['android:strokeColor="%s"' % n['stroke'], 'android:strokeWidth="%.1f"' % n['sw'],
                          'android:strokeLineCap="round"', 'android:strokeLineJoin="round"']
                    if n['sa'] < 1:
                        a.append('android:strokeAlpha="%.2f"' % n['sa'])
                out.append('%s<path %s\n%s    android:pathData="%s" />' % (pad, ' '.join(a), pad, n['d']))
            elif n['t'] == 'clip':
                out.append(pad + '<group>')
                out.append('%s    <clip-path android:pathData="%s" />' % (pad, n['d']))
                self._xml(n['children'], out, depth + 1)
                out.append(pad + '</group>')
            else:
                if not n['children']:
                    continue
                # Alternate expressions are scaled to nothing. Anything that doesn't know about
                # them (notifications, design tools) just shows the normal face.
                extra = ' android:scaleX="0" android:scaleY="0"' if n['hidden'] else ''
                if 'fit' in n:
                    extra = (' android:pivotX="50" android:pivotY="60" android:scaleX="%.4f" android:scaleY="%.4f"'
                             ' android:translateX="%.2f" android:translateY="%.2f"' % (n['fit'][0], *n['fit']))
                out.append('%s<group android:name="%s"%s>' % (pad, n['name'], extra))
                self._xml(n['children'], out, depth + 1)
                out.append(pad + '</group>')

    def flat(self, color):
        """A one-colour copy: just the silhouette. Used for the splash and themed icons."""
        out = Art()

        def walk(nodes):
            for n in nodes:
                if n['t'] == 'clip' or n.get('hidden'):
                    continue  # markings and alternate faces are inside the outline anyway
                if n['t'] == 'group':
                    walk(n['children'])
                elif n.get('fa', 1) == 1 and n.get('sa', 1) == 1:
                    out._add({**n, **({'fill': color} if 'fill' in n else {'stroke': color})})
        walk(self.root)
        return out

    def placed_xml(self, box, scale, x, y):
        """Like xml(), but scaled and placed on a square canvas of `box` units (and dp)."""
        out = ['<?xml version="1.0" encoding="utf-8"?>',
               '<vector xmlns:android="http://schemas.android.com/apk/res/android"',
               '    android:width="%ddp" android:height="%ddp"' % (box, box),
               '    android:viewportWidth="%d" android:viewportHeight="%d">' % (box, box),
               '    <group android:scaleX="%.4f" android:scaleY="%.4f" android:translateX="%.2f" '
               'android:translateY="%.2f">' % (scale, scale, x, y)]
        self._xml(self.root, out, 2)
        return '\n'.join(out + ['    </group>', '</vector>']) + '\n'

    def svg(self, uid, happy=False, silhouette=None):
        """Inner SVG markup for previews."""
        out, defs = [], []
        skip = {'eyes', 'eyes_closed', 'mouth'} if happy else {'eyes_closed', 'eyes_happy', 'mouth_happy'}
        self._svg(self.root, out, defs, uid, skip, silhouette)
        return '<defs>%s</defs>%s' % (''.join(defs), ''.join(out))

    def _svg(self, nodes, out, defs, uid, skip, sil):
        for n in nodes:
            if n['t'] == 'path':
                if 'fill' in n:
                    out.append('<path d="%s" fill="%s" fill-opacity="%s"/>' % (n['d'], sil or n['fill'], n['fa']))
                else:
                    out.append('<path d="%s" fill="none" stroke="%s" stroke-width="%s" stroke-opacity="%s" '
                               'stroke-linecap="round" stroke-linejoin="round"/>'
                               % (n['d'], sil or n['stroke'], n['sw'], n['sa']))
            elif n['t'] == 'clip':
                cid = '%s_%d' % (uid, len(defs))
                defs.append('<clipPath id="%s"><path d="%s"/></clipPath>' % (cid, n['d']))
                out.append('<g clip-path="url(#%s)">' % cid)
                self._svg(n['children'], out, defs, uid, skip, sil)
                out.append('</g>')
            elif n['name'] not in skip:
                fit = n.get('fit')
                out.append('<g transform="translate(%s %s) translate(50 60) scale(%s) translate(-50 -60)">'
                           % (fit[1], fit[2], fit[0]) if fit else '<g>')
                self._svg(n['children'], out, defs, uid, skip, sil)
                out.append('</g>')
