"""Makes every logo asset from the one source picture. Run from the repo root:

    python tools/brand/make_icons.py

It needs Pillow. The source (tools/brand/mizu_logo_source.png, 1254 x 1254) has a rounded frame
with black corners baked in, so the first step crops inside it and checks that no frame is left.
Everything the app uses is written as WebP into app/src/main/res; the source stays out of the APK.
"""
import math
import os
import sys

from PIL import Image, ImageChops, ImageDraw, ImageEnhance, ImageFilter, ImageFont, ImageOps

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
BRAND = os.path.join(ROOT, 'tools', 'brand')
SOURCE = os.path.join(BRAND, 'mizu_logo_source.png')
OUT = os.path.join(BRAND, 'out')
RES = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable-nodpi')
# The Play Store art is Focus's now (FocusScreenshotTest draws it into docs/store), so the Mizu
# versions go here, where they can't replace it.
STORE = os.path.join(BRAND, 'out', 'mizu_store')
FONT = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'font', 'fredoka.ttf')

# Inside the frame: the black corners end about 125 px in along the diagonal and the light rim
# about 135 px in. The shoes reach y = 1115, so the bottom edge stops just below them.
SCENE_BOX = (140, 138, 1114, 1112)

# Head and shoulders for the launcher, in source pixels: the square a launcher shows (the middle
# 72 of the icon's 108 dp). The face, goggles and bottle sit inside its middle 66 dp, the safe zone.
ICON_CENTRE = (478, 652)
ICON_SIDE = 520

NAVY = (11, 29, 54)
SKY_TOP = (233, 245, 253)
SKY_BOTTOM = (186, 224, 252)


def fail(message):
    print('FAILED: ' + message)
    sys.exit(1)


def luminance(p):
    return 0.299 * p[0] + 0.587 * p[1] + 0.114 * p[2]


def is_frame(p):
    """The frame's corners are neutral black. Shadows in the scene are dark blue, not grey."""
    return luminance(p) < 60 and max(p) - min(p) < 16


def check_no_frame(img, name, edges=True):
    """Fails if any corner, or (with [edges]) any edge, still has frame black.

    The launcher crop lies well inside the frame (main() checks its box), and the character's
    dark trousers touch its edges, so only its corners are checked.
    """
    w, h = img.size
    px = img.convert('RGB').load()
    size = max(8, w // 40)
    for cx, cy in ((0, 0), (w - 1, 0), (0, h - 1), (w - 1, h - 1)):
        for dx in range(size):
            for dy in range(size - dx):  # the triangle in the very corner
                x = cx + dx if cx == 0 else cx - dx
                y = cy + dy if cy == 0 else cy - dy
                if is_frame(px[x, y]):
                    fail('%s: dark frame pixel %s at (%d, %d)' % (name, px[x, y], x, y))
    if not edges:
        return
    # Nowhere along the edges may there be frame black.
    for edge in ([(x, 0) for x in range(w)], [(x, h - 1) for x in range(w)],
                 [(0, y) for y in range(h)], [(w - 1, y) for y in range(h)]):
        for x, y in edge:
            if is_frame(px[x, y]):
                fail('%s: frame-black pixel %s on the edge at (%d, %d)' % (name, px[x, y], x, y))


def gradient(size, top, bottom):
    w, h = size
    img = Image.new('RGB', size)
    draw = ImageDraw.Draw(img)
    for y in range(h):
        t = y / max(1, h - 1)
        draw.line([(0, y), (w, y)], fill=tuple(round(a + (b - a) * t) for a, b in zip(top, bottom)))
    return img


def save_webp(img, path, lossless=False):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    if lossless:
        img.save(path, 'WEBP', lossless=True, method=6)
    else:
        img.save(path, 'WEBP', quality=88, method=6)


def mask(shape, size):
    """Launcher masks: circle, squircle and teardrop (one square corner, like some Pixel themes)."""
    big = size * 4
    m = Image.new('L', (big, big), 0)
    d = ImageDraw.Draw(m)
    if shape == 'circle':
        d.ellipse([0, 0, big - 1, big - 1], fill=255)
    elif shape == 'squircle':
        n = 4.0
        pts = []
        for i in range(720):
            a = 2 * math.pi * i / 720
            c, s = math.cos(a), math.sin(a)
            x = (abs(c) ** (2 / n)) * (1 if c >= 0 else -1)
            y = (abs(s) ** (2 / n)) * (1 if s >= 0 else -1)
            pts.append(((x + 1) * (big - 1) / 2, (y + 1) * (big - 1) / 2))
        d.polygon(pts, fill=255)
    else:  # teardrop: round except the top-right corner
        r = big // 2
        d.ellipse([0, 0, big - 1, big - 1], fill=255)
        d.rectangle([r, 0, big - 1, r], fill=255)
    return m.resize((size, size), Image.LANCZOS)


def adaptive_preview(fg, bg, shape, size):
    """What a launcher shows: the middle 72 of 108 dp of the layers, in the launcher's mask."""
    layer = Image.alpha_composite(bg.convert('RGBA'), fg.convert('RGBA'))
    s = layer.size[0]
    inset = round(s * 18 / 108)
    visible = layer.crop((inset, inset, s - inset, s - inset)).resize((size, size), Image.LANCZOS)
    out = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    out.paste(visible, (0, 0), mask(shape, size))
    return out


def star(draw, cx, cy, r, colour):
    """A four-pointed sparkle."""
    t = r * 0.22
    draw.polygon([(cx, cy - r), (cx + t, cy - t), (cx + r, cy), (cx + t, cy + t),
                  (cx, cy + r), (cx - t, cy + t), (cx - r, cy), (cx - t, cy - t)], fill=colour)


def sparkle(fg):
    """Unlocked by a 7-day streak: a little brighter, with sparkles around the head."""
    img = ImageEnhance.Brightness(ImageEnhance.Color(fg).enhance(1.15)).enhance(1.05).convert('RGBA')
    glow = Image.new('RGBA', img.size, (0, 0, 0, 0))
    d = ImageDraw.Draw(glow)
    s = img.size[0]
    # Inside the safe zone (the middle 61 %), around the face.
    for x, y, r in ((0.30, 0.30, 0.07), (0.70, 0.27, 0.05), (0.74, 0.58, 0.06), (0.27, 0.66, 0.04), (0.55, 0.22, 0.035)):
        star(d, x * s, y * s, r * s, (255, 247, 200, 255))
    halo = glow.filter(ImageFilter.GaussianBlur(s * 0.012))
    img = Image.alpha_composite(img, halo)
    return Image.alpha_composite(img, glow).convert('RGB')


def golden(fg):
    """The Legend package's icon: the picture graded towards gold."""
    grey = ImageOps.autocontrast(ImageOps.grayscale(fg), cutoff=1)
    gold = ImageOps.colorize(grey, black=(74, 38, 4), mid=(232, 168, 36), white=(255, 246, 205))
    return ImageEnhance.Contrast(Image.blend(fg, gold, 0.82)).enhance(1.08)


def worried(fg):
    """The mood icon after 20:00 when the streak is at risk: washed out and a little darker."""
    pale = ImageEnhance.Color(fg).enhance(0.12)
    return ImageEnhance.Brightness(pale).enhance(0.9)


def main():
    if not os.path.exists(SOURCE):
        fail('no source picture at ' + SOURCE)
    src = Image.open(SOURCE).convert('RGB')
    if src.size != (1254, 1254):
        fail('expected a 1254 x 1254 source, got %s' % (src.size,))
    os.makedirs(OUT, exist_ok=True)

    # 1. The whole scene, without the frame.
    scene = src.crop(SCENE_BOX).resize((1024, 1024), Image.LANCZOS)
    check_no_frame(scene, 'scene')
    scene.save(os.path.join(OUT, 'mizu_scene_1024.png'))
    save_webp(scene.resize((720, 720), Image.LANCZOS), os.path.join(RES, 'mizu_scene.webp'))

    # 1b. The system splash icon: a pale version of the scene in a 192 dp circle on a 288 dp
    # square (Android's size for a splash icon without a background). SplashOverlay.kt draws the
    # full-colour scene over it, rising from the bottom, at exactly the same size.
    pale = ImageEnhance.Color(scene).enhance(0.15)
    pale = Image.blend(pale, Image.new('RGB', pale.size, (255, 255, 255)), 0.45)
    splash = Image.new('RGBA', (576, 576), (0, 0, 0, 0))
    circle = mask('circle', 384)
    splash.paste(pale.resize((384, 384), Image.LANCZOS), (96, 96), circle)
    save_webp(splash, os.path.join(RES, 'splash_logo.webp'), lossless=False)

    # 2. Head and shoulders for the launcher.
    cx, cy = ICON_CENTRE
    half = ICON_SIDE // 2
    box = (cx - half, cy - half, cx + half, cy + half)
    if box[0] < SCENE_BOX[0] or box[1] < SCENE_BOX[1] or box[2] > SCENE_BOX[2] or box[3] > SCENE_BOX[3]:
        fail('the launcher crop %s reaches into the frame' % (box,))
    crop = src.crop(box).resize((1024, 1024), Image.LANCZOS)
    check_no_frame(crop, 'launcher crop', edges=False)
    crop.save(os.path.join(OUT, 'mizu_icon_crop_1024.png'))

    # 3. Adaptive icon layers, 432 px = 108 dp at xxxhdpi. The foreground covers the whole layer:
    # the launcher crop in the middle 72 dp, and around it the rest of the scene. Launchers only
    # show that outer ring while animating, and where it would reach the frame, a blurred copy of
    # the scene stands in.
    extended = scene.resize(src.size, Image.LANCZOS).filter(ImageFilter.GaussianBlur(24))
    extended.paste(src.crop(SCENE_BOX), SCENE_BOX[:2])
    layer_half = round(ICON_SIDE * 108 / 72) // 2
    layer = extended.crop((cx - layer_half, cy - layer_half, cx + layer_half, cy + layer_half))
    fg = layer.resize((432, 432), Image.LANCZOS)
    bg = gradient((432, 432), SKY_TOP, SKY_BOTTOM)
    save_webp(fg, os.path.join(RES, 'ic_launcher_fg.webp'))
    save_webp(bg, os.path.join(RES, 'ic_launcher_bg.webp'))

    # 3b. The other app icons (Settings > App icon), made from the same layers. Each is a full
    # foreground, because the picture covers the whole icon.
    for name, made in (('sparkle', sparkle(fg)), ('golden', golden(fg)), ('worried', worried(fg))):
        save_webp(made, os.path.join(RES, 'ic_launcher_fg_%s.webp' % name))

    # 4. Play Store icon: square, no corners rounded (Google does that), no frame.
    os.makedirs(STORE, exist_ok=True)
    crop_store = crop.resize((512, 512), Image.LANCZOS)
    check_no_frame(crop_store, 'store icon', edges=False)
    crop_store.save(os.path.join(STORE, 'icon_512.png'))

    # 5. Feature graphic: the scene on the left fading into the sky, the wordmark on the right.
    feature = gradient((1024, 500), SKY_TOP, SKY_BOTTOM)
    fade = Image.new('L', (500, 500), 255)
    fd = ImageDraw.Draw(fade)
    for x in range(400, 500):
        fd.line([(x, 0), (x, 499)], fill=round(255 * (499 - x) / 99))
    feature.paste(scene.resize((500, 500), Image.LANCZOS), (0, 0), fade)
    d = ImageDraw.Draw(feature)
    title = ImageFont.truetype(FONT, 168)
    try:
        title.set_variation_by_axes([600])
    except Exception:
        pass
    small = ImageFont.truetype(FONT, 38)
    for text, font, y, colour in (('Mizu', title, 120, NAVY), ('Your water buddy', small, 340, (42, 75, 110))):
        w = d.textlength(text, font=font)
        d.text((762 - w / 2, y), text, font=font, fill=colour)
    feature.save(os.path.join(STORE, 'feature_1024x500.png'))

    # 6. Preview sheet: 192, 96, 64 and 48 px in three masks, on light and dark wallpapers.
    sizes = [192, 96, 64, 48]
    shapes = ['circle', 'squircle', 'teardrop']
    cell = 220
    sheet = Image.new('RGB', (cell * len(sizes) * 2 + 40, cell * len(shapes) + 60), (255, 255, 255))
    for half_i, (wall, label) in enumerate((((236, 242, 248), 'light'), ((24, 26, 32), 'dark'))):
        x0 = half_i * (cell * len(sizes) + 40)
        sheet.paste(wall, (x0, 0, x0 + cell * len(sizes), sheet.size[1]))
        ImageDraw.Draw(sheet).text((x0 + 10, sheet.size[1] - 40), label + ' wallpaper', fill=(128, 128, 128))
        for r, shape in enumerate(shapes):
            for c, size in enumerate(sizes):
                icon = adaptive_preview(fg, bg, shape, size)
                px_ = x0 + c * cell + (cell - size) // 2
                py_ = r * cell + (cell - size) // 2
                sheet.paste(icon, (px_, py_), icon)
    sheet.save(os.path.join(BRAND, 'icon_preview.png'))

    # The four app icons side by side, at 96 and 48 px.
    variants = [fg, sparkle(fg), golden(fg), worried(fg)]
    strip = Image.new('RGB', (4 * 140, 220), (236, 242, 248))
    for i, v in enumerate(variants):
        for size, y in ((96, 10), (48, 140)):
            icon = adaptive_preview(v, bg, 'circle', size)
            strip.paste(icon, (i * 140 + (140 - size) // 2, y), icon)
    strip.save(os.path.join(BRAND, 'icon_variants_preview.png'))

    print('ok: scene, launcher crop, adaptive layers, store icon, feature graphic and preview written')


if __name__ == '__main__':
    main()
