"""Makes the Living icon from the six scenes in tools/brand/living/. Run from the repo root:

    python tools/brand/make_living_icons.py

Needs Pillow. For each scene it writes, into app/src/main/res:
  - drawable-nodpi/living_<name>_bg.webp: the scene enlarged to the whole 108 dp layer and blurred.
    Only seen outside the visible 72 dp, when a launcher moves the layers (parallax).
  - drawable-nodpi/living_<name>_fg.webp: the WHOLE scene filling the visible 72 dp, edge to edge, so
    the launcher's own mask gives the shape. It used to be a smaller card with rounded corners over
    the blurred copy, which showed as a soft, smeary frame on phones (Xiaomi, for one).
  - drawable-nodpi/living_<name>.webp: the scene for the app itself (Home, notifications, widget)
  - mipmap-anydpi-v26/ic_launcher_living_<name>.xml: the adaptive icon, with the plain drop as its
    themed (monochrome) layer
and tools/brand/living_preview.png, every icon in three launcher shapes at 120, 96, 64 and 48 px.
Every image in the app stays under 512 px.
"""
import os
import sys

from PIL import Image, ImageDraw, ImageFilter

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
SOURCE = os.path.join(ROOT, 'tools', 'brand', 'living')
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res')
NODPI = os.path.join(RES, 'drawable-nodpi')
MIPMAP = os.path.join(RES, 'mipmap-anydpi-v26')
PREVIEW = os.path.join(ROOT, 'tools', 'brand', 'living_preview.png')

NAMES = ['wakeup', 'tired', 'joyful', 'wilt', 'bloom', 'celebrate']

LAYER = 432                    # 108 dp at xxxhdpi
VISIBLE = LAYER * 72 // 108    # what a launcher shows of the layer: 288 px
# The scene fills the whole visible area, plus 4 px into the hidden edge on each side so no hairline
# of the blurred background shows where they meet. A round mask trims the scene's corners; the
# face is in the middle, so it stays whole.
ART = VISIBLE + 8
BLUR = 40 * LAYER / 1080       # radius 40 at 1080 px
APP_SIZE = 480                 # the scene inside the app


def fail(message):
    print('FAILED: ' + message)
    sys.exit(1)


def rounded(size, radius):
    big = size * 4
    m = Image.new('L', (big, big), 0)
    ImageDraw.Draw(m).rounded_rectangle([0, 0, big - 1, big - 1], radius=radius * 4, fill=255)
    return m.resize((size, size), Image.LANCZOS)


def save_webp(img, path):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    assert max(img.size) < 512, (path, img.size)
    img.save(path, 'WEBP', quality=94, method=6)


def layers(scene):
    bg = scene.resize((LAYER, LAYER), Image.LANCZOS).filter(ImageFilter.GaussianBlur(BLUR))
    fg = Image.new('RGBA', (LAYER, LAYER), (0, 0, 0, 0))
    # A light sharpen keeps the face crisp at launcher sizes after the big downscale.
    art = scene.resize((ART, ART), Image.LANCZOS).filter(ImageFilter.UnsharpMask(radius=1.2, percent=60, threshold=2))
    at = (LAYER - ART) // 2
    fg.paste(art.convert('RGBA'), (at, at))
    return bg, fg


def mask(shape, size):
    """Launcher masks: circle, squircle, and teardrop (one square corner)."""
    big = size * 4
    m = Image.new('L', (big, big), 0)
    d = ImageDraw.Draw(m)
    if shape == 'circle':
        d.ellipse([0, 0, big - 1, big - 1], fill=255)
    elif shape == 'squircle':
        d.rounded_rectangle([0, 0, big - 1, big - 1], radius=big * 0.3, fill=255)
    else:
        d.ellipse([0, 0, big - 1, big - 1], fill=255)
        d.rectangle([big // 2, 0, big - 1, big // 2], fill=255)
    return m.resize((size, size), Image.LANCZOS)


def launcher_view(bg, fg, shape, size):
    """What a launcher draws: the middle 72 of 108 dp of both layers, in its mask."""
    layer = Image.alpha_composite(bg.convert('RGBA'), fg)
    inset = (LAYER - VISIBLE) // 2
    visible = layer.crop((inset, inset, LAYER - inset, LAYER - inset)).resize((size, size), Image.LANCZOS)
    out = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    out.paste(visible, (0, 0), mask(shape, size))
    return out


def main():
    scenes = {}
    for name in NAMES:
        path = os.path.join(SOURCE, name + '.png')
        if not os.path.exists(path):
            fail('missing ' + path)
        img = Image.open(path).convert('RGB')
        if img.size[0] != img.size[1]:
            fail('%s is %s, not square' % (name, img.size))
        scenes[name] = img

    made = {}
    for name, scene in scenes.items():
        bg, fg = layers(scene)
        made[name] = (bg, fg)
        save_webp(bg, os.path.join(NODPI, 'living_%s_bg.webp' % name))
        save_webp(fg, os.path.join(NODPI, 'living_%s_fg.webp' % name))
        save_webp(scene.resize((APP_SIZE, APP_SIZE), Image.LANCZOS), os.path.join(NODPI, 'living_%s.webp' % name))
        os.makedirs(MIPMAP, exist_ok=True)
        with open(os.path.join(MIPMAP, 'ic_launcher_living_%s.xml' % name), 'w', encoding='utf-8', newline='\n') as f:
            f.write('''<?xml version="1.0" encoding="utf-8"?>
<!-- Living icon: %s. Made by tools/brand/make_living_icons.py. -->
<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/living_%s_bg" />
    <foreground android:drawable="@drawable/living_%s_fg" />
    <monochrome android:drawable="@drawable/ic_launcher_mono" />
</adaptive-icon>
''' % (name, name, name))

    # Preview: a row per icon; three shapes at four sizes; light then dark wallpaper.
    sizes = [120, 96, 64, 48]
    shapes = ['circle', 'squircle', 'teardrop']
    cell = 132
    half = cell * len(sizes) * len(shapes)
    sheet = Image.new('RGB', (half * 2 + 30, cell * len(NAMES) + 20), (255, 255, 255))
    for side, wall in enumerate(((236, 242, 248), (24, 26, 32))):
        x0 = side * (half + 30)
        sheet.paste(wall, (x0, 0, x0 + half, sheet.size[1]))
        for r, name in enumerate(NAMES):
            bg, fg = made[name]
            for s, shape in enumerate(shapes):
                for c, size in enumerate(sizes):
                    icon = launcher_view(bg, fg, shape, size)
                    x = x0 + (s * len(sizes) + c) * cell + (cell - size) // 2
                    y = 10 + r * cell + (cell - size) // 2
                    sheet.paste(icon, (x, y), icon)
    sheet.save(PREVIEW)
    print('ok: %d Living icons, their app pictures and %s' % (len(NAMES), os.path.relpath(PREVIEW, ROOT)))


if __name__ == '__main__':
    main()
