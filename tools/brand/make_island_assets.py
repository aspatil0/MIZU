"""Turns the island art in tools/brand/island/ into WebPs for the app. Run from the repo root:

    python tools/brand/make_island_assets.py

Needs Pillow. It:
  1. checks every file exists (lighthouse_off.png is optional) and lists any that are missing
  2. checks transparency: every file but ocean_tile.png needs a real alpha channel with transparent
     corners. A file without one is NOT cut out: the script says which, and uses a stand-in if it
     has one (only island_dry, made from island_base)
  3. trims empty margins, keeping a little padding. island_base and island_dry are trimmed to the
     same box, and so are coconut_tree and coconut_tree_droopy, so each pair crossfades cleanly
  4. checks ocean_tile tiles, and blends its edges if the seams show
  5. writes WebPs (the island ground at most 1024 px; objects and the ocean 512 px) to app/src/main/res/drawable-nodpi/island_*.webp
The source PNGs stay in tools/, out of the APK.
"""
import os
import random
import sys

from PIL import Image, ImageChops, ImageDraw, ImageEnhance, ImageFilter

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
SOURCE = os.path.join(ROOT, 'tools', 'brand', 'island')
OUT = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable-nodpi')

# source file -> name in the app
FILES = {
    'island_base': 'island_base',
    'island_dry': 'island_dry',
    'ocean_tile': 'ocean_tile',
    'hut': 'island_hut',
    'coconut_tree': 'island_coconut_tree',
    'coconut_tree_droopy': 'island_coconut_tree_droopy',
    'pier': 'island_pier',
    'garden': 'island_garden',
    'lighthouse': 'island_lighthouse',
    'lighthouse_off': 'island_lighthouse_off',
    'raft': 'island_raft',
    'bottle': 'island_bottle',
}
OPTIONAL = {'lighthouse_off'}
PAIRS = [('island_base', 'island_dry'), ('coconut_tree', 'coconut_tree_droopy')]
MAX_SIZE = 1024     # the island ground, which can fill the screen's width
OBJECT_SIZE = 512   # buildings and props are about 100-150 dp tall on screen
GROUND = {'island_base', 'island_dry'}
OCEAN_SIZE = 512
PAD = 0.02          # padding kept around a trimmed object, as a share of its size
VISIBLE = 16        # alpha below this counts as empty


def has_real_alpha(img):
    if 'A' not in img.getbands():
        return False
    a = img.getchannel('A')
    w, h = img.size
    corners = [a.getpixel(p) for p in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1))]
    return max(corners) < VISIBLE and a.getextrema()[1] > 200


def content_box(img):
    return img.getchannel('A').point(lambda v: 255 if v >= VISIBLE else 0).getbbox()


def padded(box, size):
    l, t, r, b = box
    pad = round(max(r - l, b - t) * PAD)
    return max(0, l - pad), max(0, t - pad), min(size[0], r + pad), min(size[1], b + pad)


def union(a, b):
    return min(a[0], b[0]), min(a[1], b[1]), max(a[2], b[2]), max(a[3], b[3])


def dry_stand_in(base):
    """island_dry made from island_base: the same outline and place, so the crossfade is clean.
    The sand goes pale, the grass turns to dry straw (keeping its shading), and long branching
    cracks run across the top. Used only until a transparent island_dry.png exists."""
    rgba = base.convert('RGBA')
    r, g, b, a = rgba.split()
    rgb = Image.merge('RGB', (r, g, b))
    px = rgb.load()
    w, h = rgb.size
    for y in range(h):
        for x in range(w):
            pr, pg, pb = px[x, y]
            if pg > pr + 8 and pg > pb + 8:
                lum = 0.3 * pr + 0.59 * pg + 0.11 * pb
                px[x, y] = (min(255, int(lum * 1.05 + 45)), min(255, int(lum * 0.88 + 30)), int(lum * 0.5 + 10))
    rgb = ImageEnhance.Color(rgb).enhance(0.6)
    rgb = Image.blend(rgb, Image.new('RGB', rgb.size, (232, 214, 178)), 0.22)
    out = Image.merge('RGBA', (*rgb.split(), a))
    box = content_box(out)
    if not box:
        return out
    l, t, rr, bb = box
    cw, ch = rr - l, bb - t
    crack = Image.new('L', out.size, 0)
    d = ImageDraw.Draw(crack)
    rnd = random.Random(11)
    width = max(2, cw // 400)

    def branch(x, y, angle, length, depth):
        import math
        points = [(x, y)]
        for _ in range(6):
            angle += rnd.uniform(-0.5, 0.5)
            x += math.cos(angle) * length / 6
            y += math.sin(angle) * length / 6 * 0.55   # the top is seen at an angle: flatter
            points.append((x, y))
        d.line(points, fill=200, width=width, joint='curve')
        if depth > 0:
            for _ in range(2):
                i = rnd.randint(2, 5)
                branch(points[i][0], points[i][1], angle + rnd.choice((-1, 1)) * rnd.uniform(0.6, 1.1), length * 0.5, depth - 1)

    for cx, cy in ((0.35, 0.30), (0.62, 0.26), (0.50, 0.45), (0.28, 0.50), (0.70, 0.48)):
        branch(l + cw * cx, t + ch * cy, rnd.uniform(0, 6.28), cw * 0.16, 2)
    crack = ImageChops.multiply(crack.filter(ImageFilter.GaussianBlur(0.8)), a)
    shade = Image.new('RGBA', out.size, (128, 96, 64, 255))
    return Image.composite(shade, out, crack.point(lambda v: v * 0.75))


def ocean_seams(tile):
    """How visible the seams are: the mean colour difference between opposite edges."""
    w, h = tile.size
    left, right = tile.crop((0, 0, 1, h)), tile.crop((w - 1, 0, w, h))
    top, bottom = tile.crop((0, 0, w, 1)), tile.crop((0, h - 1, w, h))
    def diff(p, q):
        d = ImageChops.difference(p, q).convert('L')
        return sum(d.getdata()) / (d.size[0] * d.size[1])
    return max(diff(left, right), diff(top, bottom))


def make_tileable(tile):
    """Blends the edges by crossfading with a copy shifted by half, so seams disappear."""
    w, h = tile.size
    shifted = ImageChops.offset(tile, w // 2, h // 2)
    mask = Image.new('L', (w, h), 0)
    d = ImageDraw.Draw(mask)
    band = w // 6
    for i in range(band):
        v = round(255 * (1 - i / band))
        d.rectangle([i, i, w - 1 - i, h - 1 - i], outline=v)
    return Image.composite(shifted, tile, mask)


def save(img, name, limit):
    if max(img.size) > limit:
        scale = limit / max(img.size)
        img = img.resize((max(1, round(img.width * scale)), max(1, round(img.height * scale))), Image.LANCZOS)
    path = os.path.join(OUT, name + '.webp')
    img.save(path, 'WEBP', quality=85, alpha_quality=90, method=6)
    return os.path.getsize(path), img.size


def main():
    missing = [f for f in FILES if not os.path.exists(os.path.join(SOURCE, f + '.png'))]
    required_missing = [f for f in missing if f not in OPTIONAL]
    for f in missing:
        print('missing%s: %s.png' % (' (optional)' if f in OPTIONAL else '', f))
    images = {f: Image.open(os.path.join(SOURCE, f + '.png')) for f in FILES if f not in missing}

    stand_ins = []
    for f, img in list(images.items()):
        if f == 'ocean_tile':
            continue
        if not has_real_alpha(img):
            print('NOT TRANSPARENT: %s.png has no real transparent background, so it isn\'t used.' % f)
            del images[f]
            if f not in missing:
                missing.append(f)
    if 'island_dry' not in images and 'island_base' in images:
        images['island_dry'] = dry_stand_in(images['island_base'])
        stand_ins.append('island_dry (made from island_base)')
        if 'island_dry' in missing:
            missing.remove('island_dry')
    still_missing = [f for f in missing if f not in OPTIONAL]
    if still_missing:
        print('FAILED: these are needed and have no stand-in: ' + ', '.join(still_missing))
        sys.exit(1)

    images = {f: (img if f == 'ocean_tile' else img.convert('RGBA')) for f, img in images.items()}
    boxes = {}
    for a, b in PAIRS:
        assert images[a].size == images[b].size, 'a pair must share its canvas: %s, %s' % (a, b)
        box = padded(union(content_box(images[a]), content_box(images[b])), images[a].size)
        boxes[a] = boxes[b] = box
    os.makedirs(OUT, exist_ok=True)
    total = 0
    for f, img in images.items():
        if f == 'ocean_tile':
            tile = img.convert('RGB')
            seam = ocean_seams(tile)
            if seam > 6:
                print('ocean_tile: seams visible (%.1f), blending the edges' % seam)
                tile = make_tileable(tile)
            size, dims = save(tile, FILES[f], OCEAN_SIZE)
        else:
            box = boxes.get(f) or padded(content_box(img), img.size)
            size, dims = save(img.crop(box), FILES[f], MAX_SIZE if f in GROUND else OBJECT_SIZE)
        total += size
        print('%-22s %4d x %-4d %4d KB' % (FILES[f], dims[0], dims[1], size // 1024))
    print('total %d KB in %d files' % (total // 1024, len(images)))
    if stand_ins:
        print('stand-ins: ' + ', '.join(stand_ins))
    if missing:
        print('optional, not present: ' + ', '.join(m + '.png' for m in missing))


if __name__ == '__main__':
    main()
