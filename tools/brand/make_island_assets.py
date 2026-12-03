"""The island's two separate pictures, the raft and the bottle. Run from the repo root:

    python tools/brand/make_island_assets.py

Needs Pillow. The island itself is painted scenes now (make_island_scenes.py); only the raft (which
carries the crew away and back) and the message in a bottle are drawn on top of them. Each must
have a real transparent background. They're trimmed, kept at most 512 px and saved as
app/src/main/res/drawable-nodpi/island_raft.webp and island_bottle.webp.
"""
import os
import sys

from PIL import Image

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
SOURCE = os.path.join(ROOT, 'tools', 'brand', 'island')
OUT = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable-nodpi')
FILES = {'raft': 'island_raft', 'bottle': 'island_bottle'}
SIZE = 512
VISIBLE = 16


def main():
    for source, name in FILES.items():
        path = os.path.join(SOURCE, source + '.png')
        if not os.path.exists(path):
            print('FAILED: missing ' + path)
            sys.exit(1)
        img = Image.open(path)
        a = img.getchannel('A') if 'A' in img.getbands() else None
        w, h = img.size
        if a is None or max(a.getpixel(p) for p in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1))) >= VISIBLE:
            print('FAILED: %s.png has no real transparent background' % source)
            sys.exit(1)
        img = img.convert('RGBA')
        l, t, r, b = a.point(lambda v: 255 if v >= VISIBLE else 0).getbbox()
        pad = round(max(r - l, b - t) * 0.02)
        img = img.crop((max(0, l - pad), max(0, t - pad), min(w, r + pad), min(h, b + pad)))
        img.thumbnail((SIZE, SIZE), Image.LANCZOS)
        out = os.path.join(OUT, name + '.webp')
        img.save(out, 'WEBP', quality=85, alpha_quality=90, method=6)
        print('%-14s %d x %d  %d KB' % (name, img.width, img.height, os.path.getsize(out) // 1024))


if __name__ == '__main__':
    main()
