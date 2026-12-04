"""Makes the painted page backdrops from the island paintings. Run from the repo root:

    python tools/brand/make_page_backdrops.py

Needs Pillow. Writes, into app/src/main/res/drawable-nodpi:
  - scene_page_day.webp: the light theme's backdrop. The sky and clouds from the top of
    tools/brand/island/island_stage1.png fade into sunlit water (tools/brand/island/ocean_tile.png),
    washed with white so dark text stays readable on it.
  - scene_page_night.webp: the dark theme's backdrop. The same picture at night: deep blue, with a
    few stars, so light text stays readable.
Both are 720 x 1560 (phones are about 9 : 19.5) and drawn cropped to fill the screen, from the top.
"""
import os
import random

from PIL import Image, ImageChops, ImageDraw, ImageFilter, ImageOps

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
ISLAND = os.path.join(ROOT, 'tools', 'brand', 'island')
OUT = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable-nodpi')

W, H = 720, 1560
SKY_CROP = 225       # rows of island_stage1.png above the palm and the flag: only sky and clouds
SKY_BAND = 300       # rows from the top to the horizon, where the water starts


def gradient_mask(height, start, length):
    """L mask: 255 above [start], fading to 0 over [length] rows."""
    m = Image.new('L', (W, height), 0)
    d = ImageDraw.Draw(m)
    for y in range(height):
        if y < start:
            v = 255
        elif y < start + length:
            t = (y - start) / length
            v = round(255 * (1 - t * t * (3 - 2 * t)))  # smoothstep
        else:
            v = 0
        d.line([(0, y), (W, y)], fill=v)
    return m


def vertical(colours, height):
    """A vertical gradient through [colours], evenly spaced."""
    img = Image.new('RGB', (W, height))
    d = ImageDraw.Draw(img)
    n = len(colours) - 1
    for y in range(height):
        t = y / max(1, height - 1) * n
        i = min(int(t), n - 1)
        f = t - i
        c = tuple(round(colours[i][k] + (colours[i + 1][k] - colours[i][k]) * f) for k in range(3))
        d.line([(0, y), (W, y)], fill=c)
    return img


def base_scene():
    stage = Image.open(os.path.join(ISLAND, 'island_stage1.png')).convert('RGB')
    sky = stage.crop((0, 0, stage.width, SKY_CROP)).resize((W, round(SKY_CROP * W / stage.width)), Image.LANCZOS)
    # Below the painted sky, its own lowest colour fades into a pale haze at the horizon.
    low = sky.crop((0, sky.height - 6, W, sky.height)).resize((1, 1), Image.LANCZOS).getpixel((0, 0))
    horizon = SKY_BAND
    scene = vertical([low, low, (214, 240, 252)], horizon)
    scene.paste(sky, (0, 0), gradient_mask(sky.height, sky.height - 40, 40))

    tile = Image.open(os.path.join(ISLAND, 'ocean_tile.png')).convert('RGB').resize((W, W), Image.LANCZOS)
    water = Image.new('RGB', (W, H))
    for y in range(0, H, W):
        water.paste(tile, (0, y))
    # The water deepens further down, like looking into the sea.
    deep = vertical([(120, 226, 238), (40, 190, 214), (0, 140, 186)], H)
    water = Image.blend(water, deep, 0.35)

    full = Image.new('RGB', (W, H))
    full.paste(water, (0, 0))
    full.paste(scene, (0, 0), gradient_mask(horizon, horizon - 70, 70))
    # Soften the busiest sparkles so cards and text on top stay calm.
    return full.filter(ImageFilter.GaussianBlur(1.4))


def day(scene):
    white = Image.new('RGB', (W, H), (255, 255, 255))
    # A light wash: less at the top so the sky keeps its colour, more under the cards.
    wash = vertical([(70, 70, 70), (125, 125, 125), (150, 150, 150)], H).convert('L')
    return Image.composite(white, scene, wash)


def night(scene):
    # Moonlit: every colour becomes a shade of deep blue, so the sun turns into a soft moon glow
    # and the sparkles into pale cyan glints.
    grey = scene.convert('L')
    out = ImageOps.colorize(grey, black=(4, 10, 28), mid=(12, 34, 74), white=(96, 160, 214), midpoint=150)
    out = Image.blend(out, Image.new('RGB', (W, H), (8, 18, 46)), 0.35)
    rnd = random.Random(11)
    stars = Image.new('RGB', (W, H), (0, 0, 0))
    d = ImageDraw.Draw(stars)
    for _ in range(52):
        x, y = rnd.randrange(W), rnd.randrange(round(SKY_BAND * 0.8))
        r = rnd.choice([1, 1, 1, 2])
        b = rnd.randrange(110, 220)
        d.ellipse([x - r, y - r, x + r, y + r], fill=(b, b, min(255, b + 25)))
    return ImageChops.add(out, stars.filter(ImageFilter.GaussianBlur(0.6)))


def save(img, name):
    path = os.path.join(OUT, name)
    img.save(path, 'WEBP', quality=86, method=6)
    print('%s: %d KB' % (name, os.path.getsize(path) // 1024))


def main():
    scene = base_scene()
    save(day(scene), 'scene_page_day.webp')
    save(night(scene), 'scene_page_night.webp')


if __name__ == '__main__':
    main()
