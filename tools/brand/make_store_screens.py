"""Makes the Play Store art in docs/store from the screens CI renders.

    python tools/brand/make_store_screens.py <screens folder>

The folder is `screens` from a build's mizu-screens.zip (or app/build/screens after the tests). It
needs Pillow. It writes:
  docs/store/screens/01..06_*.png   1080 x 1920 screenshots: a caption over the screen, Focus first,
                                    then one Playful
  docs/store/icon_512.png           the 512 px icon (FocusScreenshotTest.appIconSizes)
  docs/store/feature_1024x500.png   the feature graphic (FocusScreenshotTest.featureGraphic)

Captions describe what the app does: no reviews, user numbers, health claims or prices.
"""
import os
import shutil
import sys

from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
STORE = os.path.join(ROOT, 'docs', 'store')
FONT = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'font', 'inter.ttf')

W, H = 1080, 1920
TOP, BOTTOM = (18, 58, 107), (7, 26, 51)  # the icon's navy gradient
PHONE = 411 / 891  # the screens' width over a phone's height

# (file, rendered screen, caption, how much of the screen's top to show (None: a phone's height))
SHOTS = [
    ('01_home', 'focus_home_dark.png', 'Every glass, at a glance', None),
    ('02_insights', 'focus_insights_dark.png', 'See your patterns, not just numbers', None),
    ('03_goals', 'focus_goals_dark.png', 'Build streaks. Rise from Recruit to Legend.', None),
    ('04_badge', 'focus_badge_unlock_platinum.png', '55 badges for real consistency', None),
    ('05_widget', 'focus_widget_dark.png', 'Log water from your home screen', 0.5),
    ('06_playful', 'home_55.png', 'Prefer fun? Switch to Playful: buddies, an island and more.', None),
]


def font(size, weight):
    f = ImageFont.truetype(FONT, size)
    try:
        f.set_variation_by_axes([14, weight])  # Inter's axes: optical size, then weight
    except Exception:
        try:
            f.set_variation_by_axes([weight])
        except Exception:
            pass
    return f


def gradient():
    img = Image.new('RGB', (W, H))
    d = ImageDraw.Draw(img)
    for y in range(H):
        t = y / (H - 1)
        d.line([(0, y), (W, y)], fill=tuple(round(a + (b - a) * t) for a, b in zip(TOP, BOTTOM)))
    return img


def wrap(text, f, width, draw):
    lines, line = [], ''
    for word in text.split():
        trial = (line + ' ' + word).strip()
        if draw.textlength(trial, font=f) <= width or not line:
            line = trial
        else:
            lines.append(line)
            line = word
    lines.append(line)
    return lines


def shot(name, source, caption, share, folder):
    screen = Image.open(os.path.join(folder, source)).convert('RGB')
    sw, sh = screen.size
    crop_h = round(sw / PHONE) if share is None else round(sh * share)
    screen = screen.crop((0, 0, sw, min(sh, crop_h)))

    img = gradient()
    d = ImageDraw.Draw(img)
    title = font(64, 700)
    y = 120
    for line in wrap(caption, title, W - 160, d):
        d.text(((W - d.textlength(line, font=title)) / 2, y), line, font=title, fill=(232, 238, 245))
        y += 80

    # The screen, as large as fits under the caption, with rounded corners and a thin edge.
    top = y + 60
    box_w, box_h = W - 160, H - top - 90
    scale = min(box_w / screen.width, box_h / screen.height)
    shown = screen.resize((round(screen.width * scale), round(screen.height * scale)), Image.LANCZOS)
    x = (W - shown.width) // 2
    mask = Image.new('L', shown.size, 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, shown.width - 1, shown.height - 1), radius=44, fill=255)
    img.paste(shown, (x, top), mask)
    d.rounded_rectangle((x - 2, top - 2, x + shown.width + 1, top + shown.height + 1), radius=46, outline=(34, 48, 63), width=3)

    out = os.path.join(STORE, 'screens', name + '.png')
    img.save(out)
    print('wrote', os.path.relpath(out, ROOT))


def main():
    if len(sys.argv) != 2:
        sys.exit(__doc__)
    folder = sys.argv[1]
    os.makedirs(os.path.join(STORE, 'screens'), exist_ok=True)
    for name, source, caption, share in SHOTS:
        shot(name, source, caption, share, folder)
    for source, target in (('focus_store_icon_512.png', 'icon_512.png'), ('focus_feature_1024x500.png', 'feature_1024x500.png')):
        shutil.copyfile(os.path.join(folder, source), os.path.join(STORE, target))
        print('copied', target)


if __name__ == '__main__':
    main()
