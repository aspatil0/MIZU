"""Checks character pictures and converts them to small WebP files.

    python tools/art/convert_images.py            checks and converts res/drawable-nodpi/
    python tools/art/convert_images.py FOLDER     the same, for another folder

GitHub Actions runs this before every build, so you can simply add
app/src/main/res/drawable-nodpi/char_<id>.png. Each picture is trimmed, centred on a square of
at most 1024 x 1024 and saved as WebP, and the PNG isn't packaged. A picture that's already a
WebP of at most 1024 x 1024 is only checked, so it never loses quality by being saved again.

The Mizu Crew (Pro's crystal avatars) work the same way, from a separate source folder: each
tools/art/crew/crew_<id>.png, where <id> is one of CrewAvatars.kt, becomes
res/drawable-nodpi/crew_<id>.webp (quality 90, transparency kept). The PNG stays in tools/art/crew
as the original, so a crew picture is always made from it and never from an older WebP.

Drop Legends (Pro's 60 daily avatars, Drops.kt) become res/drawable-nodpi/drop_<id>.webp and a small
drop_<id>_256.webp, in the drop's shape (DROP_ASPECT wide for each 1 high). Each comes from
tools/art/drops/drop_<id>.png if there is one (a square scene portrait), or else is cut from the
sheets in tools/art/drops_reference (DROP_SHEETS says where). See convert_drops().

Needs Pillow:  python -m pip install pillow
"""
import os
import re
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
MAIN = os.path.normpath(os.path.join(HERE, '..', '..', 'app', 'src', 'main'))
SIZE = 1024
MARGIN = 16       # kept clear around the character, in pixels
QUALITY = 88
CREW_QUALITY = 90
CREW_SOURCE = os.path.normpath(os.path.join(HERE, 'crew'))
VISIBLE = 24      # the same as VISIBLE_ALPHA in BuddyImages.kt


# Logo pictures made by tools/brand/make_icons.py. They're full squares with no transparency,
# already WebP, and are left alone here.
BRAND = ('ic_launcher_fg', 'ic_launcher_bg', 'ic_pro_icon', 'mizu_scene', 'splash_logo',
         'ic_launcher_fg_sparkle', 'ic_launcher_fg_golden', 'ic_launcher_fg_worried')

# Mizu's mood art, res/drawable-nodpi/mizu_mood_<mood>.webp, is checked like a character.
MOODS = ('overjoyed', 'happy', 'fine', 'grumpy', 'thirsty', 'drying', 'faded', 'evaporated')


def is_brand(name):
    # living_* comes from tools/brand/make_living_icons.py, island_* from make_island_scenes.py and
    # make_island_assets.py, badge_<id> is optional custom art for a badge (ui/components/BadgeArt.kt),
    # and scene_* are the painted page backdrops from make_page_backdrops.py.
    # crew_<id> comes from tools/art/crew and is checked by convert_crew().
    stem = os.path.splitext(name)[0]
    return stem in BRAND or stem.startswith(('living_', 'island_', 'badge_', 'scene_', 'crew_', 'fill_', 'intro_', 'drop_')) or stem == 'ocean_tile'


def buddy_ids():
    path = os.path.join(MAIN, 'java', 'com', 'devinetech', 'mizu', 'data', 'Buddies.kt')
    with open(path, encoding='utf-8') as f:
        return set(re.findall(r'^\s+Buddy\("(\w+)"', f.read(), flags=re.M))


def crew_ids():
    """Every avatar id, in the crew's order."""
    path = os.path.join(MAIN, 'java', 'com', 'devinetech', 'mizu', 'data', 'CrewAvatars.kt')
    with open(path, encoding='utf-8') as f:
        return re.findall(r'^\s+a\("(\w+)"', f.read(), flags=re.M)


def problem_with(name, image, ids):
    """Why this picture can't be used, or None."""
    stem = os.path.splitext(name)[0]
    is_mood = stem.startswith('mizu_mood_') and stem[10:] in MOODS
    if not is_mood and (not stem.startswith('char_') or stem[5:] not in ids):
        return ('the name must be char_<id>, where <id> is a buddy id from Buddies.kt, or '
                'mizu_mood_<mood> (%s), all in lowercase (for example char_mizu.png)' % ', '.join(MOODS))
    return transparency_problem(image)


def transparency_problem(image):
    if 'A' not in image.getbands() and 'transparency' not in image.info:
        return 'it has no transparent background, so it would show as a box'
    alpha = image.convert('RGBA').getchannel('A')
    if alpha.getextrema()[0] >= VISIBLE:
        return 'its background isn\'t transparent, so it would show as a box'
    if alpha.getextrema()[1] < VISIBLE:
        return 'it\'s completely transparent'
    return None


def convert_square(path, target, quality=CREW_QUALITY, size=1024, margin=0.08):
    """A crew or fill picture: trimmed, scaled (up or down) to fit inside an [margin] border, centred
    on a [size] square. Every avatar is then the same size in its tile, whatever the source was."""
    with Image.open(path) as source:
        image = source.convert('RGBA')
    box = image.getchannel('A').point(lambda a: 255 if a >= VISIBLE else 0).getbbox()
    image = image.crop(box)
    room = size * (1 - 2 * margin)
    scale = room / max(image.size)
    image = image.resize([max(1, round(v * scale)) for v in image.size], Image.LANCZOS)
    square = Image.new('RGBA', (size, size), (0, 0, 0, 0))
    square.paste(image, ((size - image.width) // 2, (size - image.height) // 2))
    temp = target + '.tmp'
    square.save(temp, 'WEBP', quality=quality, alpha_quality=100, method=6)
    os.replace(temp, target)


def dhash(path, region=None):
    """A 64-bit difference hash of the picture's content (trimmed, on grey, 64 px), for spotting
    near-identical pictures. [region] (left, top, right, bottom, as shares) hashes only that part."""
    with Image.open(path) as source:
        image = source.convert('RGBA')
    if region:
        w, h = image.size
        image = image.crop((round(region[0] * w), round(region[1] * h), round(region[2] * w), round(region[3] * h)))
    box = image.getchannel('A').point(lambda a: 255 if a >= VISIBLE else 0).getbbox()
    image = image.crop(box)
    grey = Image.new('RGBA', image.size, (128, 128, 128, 255))
    grey.alpha_composite(image)
    small = grey.convert('L').resize((64, 64), Image.LANCZOS).resize((9, 8), Image.LANCZOS)
    px = list(small.getdata())
    bits = 0
    for row in range(8):
        for col in range(8):
            bits = (bits << 1) | (1 if px[row * 9 + col] > px[row * 9 + col + 1] else 0)
    return bits


def check_duplicates(paths, limit=10, region=None, title='Crew pictures'):
    """Warns about pictures that look nearly the same (dHash distance [limit] or less). Never fails."""
    hashes = []
    for p in paths:
        try:
            hashes.append((os.path.basename(p), dhash(p, region)))
        except Exception as e:  # a broken picture is reported elsewhere
            print('Could not hash %s: %s' % (p, e))
    for i in range(len(hashes)):
        for j in range(i + 1, len(hashes)):
            distance = bin(hashes[i][1] ^ hashes[j][1]).count('1')
            if distance <= limit:
                a, b = (os.path.splitext(n)[0] for n in (hashes[i][0], hashes[j][0]))
                print('::warning title=%s::Possible duplicate: %s and %s (distance %d)' % (title, a, b, distance))


def convert(path, target, quality=QUALITY):
    with Image.open(path) as source:
        image = source.convert('RGBA')
    box = image.getchannel('A').point(lambda a: 255 if a >= VISIBLE else 0).getbbox()
    image = image.crop(box)
    room = SIZE - 2 * MARGIN
    scale = min(1.0, room / max(image.size))
    if scale < 1:
        image = image.resize([max(1, round(v * scale)) for v in image.size], Image.LANCZOS)
    side = max(image.size) + 2 * MARGIN
    square = Image.new('RGBA', (side, side), (0, 0, 0, 0))
    square.paste(image, ((side - image.width) // 2, (side - image.height) // 2))
    temp = target + '.tmp'
    square.save(temp, 'WEBP', quality=quality, alpha_quality=100, method=6)
    os.replace(temp, target)


def convert_crew(folder):
    """Makes crew_<id>.webp in [folder] from each tools/art/crew/crew_<id>.png. True if all went well."""
    ids = crew_ids()
    ok = True
    sources = sorted(os.listdir(CREW_SOURCE)) if os.path.isdir(CREW_SOURCE) else []
    made = set()
    for name in sources:
        # Folders: unused/ holds extra pictures (Today's fills), rejected/ ones taken out of the app.
        if os.path.isdir(os.path.join(CREW_SOURCE, name)):
            continue
        stem, ext = os.path.splitext(name)
        if ext.lower() != '.png' or not stem.startswith('crew_') or stem[5:] not in ids:
            print('::error title=Crew picture::tools/art/crew/%s: the name must be crew_<id>.png, where <id> '
                  'is an id from CrewAvatars.kt, in lowercase (for example crew_ronin.png).' % name)
            ok = False
            continue
        path = os.path.join(CREW_SOURCE, name)
        with Image.open(path) as image:
            problem = transparency_problem(image)
        if problem:
            print('::error title=Crew picture::tools/art/crew/%s: %s.' % (name, problem))
            ok = False
            continue
        target = os.path.join(folder, stem + '.webp')
        made.add(stem + '.webp')
        if os.path.exists(target) and os.path.getmtime(target) >= os.path.getmtime(path):
            print('%s: up to date (%d KB)' % (stem + '.webp', os.path.getsize(target) // 1024))
            continue
        convert_square(path, target)
        print('%s: made from tools/art/crew/%s, %d KB' % (stem + '.webp', name, os.path.getsize(target) // 1024))
    # A crew picture without its original, or with a name the app doesn't know, is a mistake.
    for name in sorted(os.listdir(folder)) if os.path.isdir(folder) else []:
        if name.startswith('crew_') and name not in made:
            print('::error title=Crew picture::res/drawable-nodpi/%s: add tools/art/crew/%s.png instead; '
                  'crew pictures are made from it.' % (name, os.path.splitext(name)[0]))
            ok = False
    print('%d crew picture%s' % (len(made), '' if len(made) == 1 else 's'))
    # Not an error: Pro shows a "coming soon" crystal bust until a picture arrives. "::notice"
    # puts the list on the build's page, so it's easy to see what's still to draw.
    # Near-identical crew pictures (a variant of another avatar) are reported, never fatal.
    crew_paths = [os.path.join(CREW_SOURCE, n.replace('.webp', '.png')) for n in sorted(made)]
    check_duplicates(crew_paths)
    # A picture set aside (rejected/) shouldn't come back under another name.
    rejected_dir = os.path.join(CREW_SOURCE, 'rejected')
    rejected = sorted(os.path.join(rejected_dir, n) for n in os.listdir(rejected_dir) if n.endswith('.png')) if os.path.isdir(rejected_dir) else []
    for r in rejected:
        try:
            rh = dhash(r)
        except Exception:
            continue
        for p in crew_paths:
            if bin(rh ^ dhash(p)).count('1') <= 10:
                print('::warning title=Crew pictures::%s looks like the rejected %s' % (
                    os.path.splitext(os.path.basename(p))[0], os.path.splitext(os.path.basename(r))[0]))
    ok = convert_fills(folder) and ok
    missing = [i for i in ids if 'crew_%s.webp' % i not in made]
    if missing:
        print('::notice title=Crew pictures still missing::%d of %d: %s' % (len(missing), len(ids), ', '.join(missing)))
    return ok


def convert_fills(folder):
    """Pro's extra daily-fill pictures: tools/art/crew/unused/<name>.png becomes fill_<name>.webp."""
    source = os.path.join(CREW_SOURCE, 'unused')
    names = sorted(os.listdir(source)) if os.path.isdir(source) else []
    ok = True
    made = set()
    for name in names:
        stem, ext = os.path.splitext(name)
        if ext.lower() != '.png' or not re.fullmatch(r'[a-z0-9_]+', stem):
            print('::error title=Fill picture::tools/art/crew/unused/%s: use a lowercase .png name '
                  '(letters, digits and _).' % name)
            ok = False
            continue
        path = os.path.join(source, name)
        with Image.open(path) as image:
            problem = transparency_problem(image)
        if problem:
            print('::error title=Fill picture::tools/art/crew/unused/%s: %s.' % (name, problem))
            ok = False
            continue
        target = os.path.join(folder, 'fill_' + stem + '.webp')
        made.add(os.path.basename(target))
        if os.path.exists(target) and os.path.getmtime(target) >= os.path.getmtime(path):
            continue
        convert_square(path, target)
        print('%s: made from tools/art/crew/unused/%s, %d KB' % (os.path.basename(target), name, os.path.getsize(target) // 1024))
    for name in sorted(os.listdir(folder)) if os.path.isdir(folder) else []:
        if name.startswith('fill_') and name not in made:
            print('::error title=Fill picture::res/drawable-nodpi/%s has no original in tools/art/crew/unused.' % name)
            ok = False
    print('%d fill picture%s' % (len(made), '' if len(made) == 1 else 's'))
    return ok


INTRO_SOURCE = os.path.normpath(os.path.join(HERE, 'intro'))


def convert_intro(folder):
    """The intro's pictures: tools/art/intro/intro_<name>.png becomes intro_<name>.webp, at most 1024 px
    on its longer side. Transparency is kept where there is any; a missing one just isn't made."""
    names = sorted(os.listdir(INTRO_SOURCE)) if os.path.isdir(INTRO_SOURCE) else []
    for name in names:
        stem, ext = os.path.splitext(name)
        if ext.lower() != '.png' or not re.fullmatch(r'intro_[a-z0-9_]+', stem):
            print('::warning title=Intro picture::tools/art/intro/%s: use intro_<name>.png in lowercase.' % name)
            continue
        path = os.path.join(INTRO_SOURCE, name)
        target = os.path.join(folder, stem + '.webp')
        if os.path.exists(target) and os.path.getmtime(target) >= os.path.getmtime(path):
            continue
        with Image.open(path) as source:
            image = source.convert('RGBA' if ('A' in source.getbands() or 'transparency' in source.info) else 'RGB')
        # Backgrounds fill a whole screen, so they keep up to 1600 px; the rest 1024.
        scale = min(1.0, (1600 if image.size[1] > image.size[0] * 1.5 else 1024) / max(image.size))
        if scale < 1:
            image = image.resize([max(1, round(v * scale)) for v in image.size], Image.LANCZOS)
        temp = target + '.tmp'
        image.save(temp, 'WEBP', quality=88, alpha_quality=100, method=6)
        os.replace(temp, target)
        print('%s: made from tools/art/intro/%s, %d KB' % (stem + '.webp', name, os.path.getsize(target) // 1024))


# ---------- Drop Legends ----------

DROP_SOURCE = os.path.normpath(os.path.join(HERE, 'drops'))
DROP_REFERENCE = os.path.normpath(os.path.join(HERE, 'drops_reference'))
DROP_ASPECT = 288 / 393   # the app's drop is this wide for each 1 high (DropArt.kt: DROP_ASPECT)
DROP_HEIGHT = 1024
DROP_THUMB = 256


def drop_ids():
    """Every legend id, in day order."""
    path = os.path.join(MAIN, 'java', 'com', 'devinetech', 'mizu', 'data', 'Drops.kt')
    with open(path, encoding='utf-8') as f:
        return re.findall(r'^\s+l\("(\w+)"', f.read(), flags=re.M)


def _grid(sheet, top0, top1, height):
    """A 5 x 2 sheet (1536 x 1024): each cell's drop, by column and row."""
    def at(col, row):
        cx = col * 307.2 + 159
        top = top0 if row == 0 else top1
        w = DROP_ASPECT * height
        return sheet, (round(cx - w / 2), top, round(cx + w / 2), top + height)
    return at


def _box(sheet, cx, top, height):
    w = DROP_ASPECT * height
    return sheet, (round(cx - w / 2), top, round(cx + w / 2), top + height)


_A = _grid('Neon Crystal Mizu Avatar Collection.png', 22, 532, 393)
_B = _grid('Celestial Bubble Heroes Grid.png', 20, 528, 393)
_C = _grid('Elemental Ninja Droplets Grid.png', 26, 530, 400)
_D = _grid('Neon Fantasy Portraits in Water Droplets.png', 22, 526, 400)
_E = _grid('Mizu Crew Legendary Set.png', 70, 527, 370)
_W = 'Celestial Waterbound Legends.png'
_K = 'Cultural Legends in Waterdrop Realms.png'

# Where each legend is in the reference sheets: the box around its drop. The sheets already have
# the glass, water and a label painted in; the app clips inside the drop, so only the scene shows.
# A clean tools/art/drops/drop_<id>.png always wins over this.
DROP_SHEETS = {
    'kaizen': _A(0, 0), 'mizuki': _A(1, 0), 'ryuu': _A(2, 0), 'lumos': _A(3, 0), 'astra': _A(4, 0),
    'veyron': _A(1, 1), 'nami': _A(2, 1), 'sora': _A(3, 1),
    'zenro': _B(0, 0), 'kitsune': _B(1, 0), 'auron': _B(2, 0), 'nyx': _B(3, 0), 'elara': _B(4, 0),
    'ignis': _B(0, 1), 'nepta': _B(1, 1), 'flora': _B(2, 1), 'orbit': _B(3, 1),
    'akuma': _C(1, 0), 'kasa': _C(2, 0), 'take': _C(4, 0),
    'homura': _C(0, 1), 'hyouga': _C(1, 1), 'suiren': _C(2, 1), 'kinjo': _C(3, 1), 'sakuya': _C(4, 1),
    'seiryu': _D(0, 0), 'hanami': _D(1, 0), 'cipher': _D(2, 0), 'garo': _D(3, 0), 'kaen': _D(4, 0),
    'sylva': _D(0, 1), 'selene': _D(2, 1),
    'raiken': _E(0, 0), 'orion': _E(2, 0), 'levia': _E(3, 0), 'vardan': _E(4, 0),
    'pyrin': _E(0, 1), 'auriel': _E(1, 1), 'umbra': _E(2, 1), 'fenrir': _E(3, 1), 'eden': _E(4, 1),
    'renge': _box(_W, 942, 18, 572), 'akashi': _box(_W, 330, 640, 575),
    # Veer's sheet has a flag beside the drop: it's outside the box, so it's never used.
    'veer': _box(_K, 318, 10, 590), 'yukihime': _box(_K, 940, 10, 590),
    'bjorn': _box(_K, 318, 635, 590), 'nefera': _box(_K, 940, 635, 590),
    'tenjin': _box('Celestial Guardian in a Water Orb.png', 625, 65, 1075),
}

# Drawn in the sheets, but too close to a famous character's look to use (CLAUDE.md rule 5).
# They show the frosted drop until an original picture is added as tools/art/drops/drop_<id>.png.
DROP_WITHHELD = {
    'hayate': 'white spiky hair, a face mask and a forehead plate: too close to a well-known anime ninja',
    'shiden': 'white spiky hair, a face mask and lightning: too close to a well-known anime ninja',
}


# How far down each sheet drop its painted water starts (a share of the drop's height).
DROP_WATER = 0.6


def _above_water(box):
    """The part of a sheet drop above its painted water: the top DROP_WATER of it, centred, in the drop's
    shape, so it fills the drop with no painted water showing."""
    x0, y0, x1, y1 = box
    w = (x1 - x0) * DROP_WATER
    h = (y1 - y0) * DROP_WATER
    cx = (x0 + x1) / 2
    return round(cx - w / 2), y0, round(cx + w / 2), round(y0 + h)


# Real pictures (square portraits): where the face is, as a share across and down. The face is placed
# in the drop's wide upper middle; anything not listed uses DEFAULT_FACE.
DEFAULT_FACE = (0.5, 0.22)
DROP_FACES = {
    'ronin': (0.47, 0.27), 'kai': (0.5, 0.22), 'hayate': (0.55, 0.2), 'shiden': (0.5, 0.25),
    'kairos': (0.47, 0.2), 'kirin': (0.62, 0.17), 'nova': (0.47, 0.2), 'solaris': (0.58, 0.24),
    'shogun': (0.58, 0.24), 'obsidian': (0.55, 0.2), 'aurora': (0.55, 0.14), 'mizu': (0.45, 0.2),
}
# How much of a real picture's height the drop shows, and how far down the drop the face sits.
PORTRAIT_ZOOM = 0.85
FACE_IN_DROP = 0.42


def _portrait_shaped(image, face):
    """A real picture framed for the drop: zoomed a little, with the face in the drop's wide upper
    middle. If that needs room above the picture, its own top is mirrored and blurred to make it."""
    from PIL import ImageFilter
    w, h = image.size
    hc = h * PORTRAIT_ZOOM
    wc = hc * DROP_ASPECT
    top = face[1] * h - FACE_IN_DROP * hc
    left = min(max(face[0] * w - wc / 2, 0), w - wc)
    pad = max(0, int(-top) + 1)
    if pad:
        padded = Image.new('RGB', (w, h + pad))
        padded.paste(image, (0, pad))
        sky = image.crop((0, 0, w, min(pad, h))).transpose(Image.FLIP_TOP_BOTTOM).filter(ImageFilter.GaussianBlur(14))
        padded.paste(sky, (0, pad - sky.size[1]))
        image = padded
    top += pad
    return image.crop((round(left), round(top), round(left + wc), round(top + hc)))


def _drop_shaped(image):
    """[image] cropped to the drop's shape: DROP_ASPECT wide for each 1 high, keeping the top (the head)."""
    w, h = image.size
    if w / h > DROP_ASPECT:
        nw = round(h * DROP_ASPECT)
        left = (w - nw) // 2
        return image.crop((left, 0, left + nw, h))
    nh = round(w / DROP_ASPECT)
    return image.crop((0, 0, w, min(h, nh)))


def drop_outline(w, h, grow=1.0):
    """The app's drop (DropArt.kt dropPath) in a w x h box, as points: a pointed tip at the top and a
    round bottom, with curved sides. [grow] scales it about the middle."""
    import math
    r = w / 2
    cx, cy = w / 2, h - r
    pts = []

    def cubic(p0, p1, p2, p3, steps=40):
        for i in range(steps + 1):
            t = i / steps
            a, b, c, e = (1 - t) ** 3, 3 * (1 - t) ** 2 * t, 3 * (1 - t) * t * t, t ** 3
            pts.append((a * p0[0] + b * p1[0] + c * p2[0] + e * p3[0], a * p0[1] + b * p1[1] + c * p2[1] + e * p3[1]))
    cubic((cx, 0), (cx - w * 0.10, h * 0.16), (0, cy - r * 0.95), (0, cy))
    for i in range(61):
        a = math.pi - i * math.pi / 60
        pts.append((cx + math.cos(a) * r, cy + math.sin(a) * r))
    cubic((w, cy), (w, cy - r * 0.95), (cx + w * 0.10, h * 0.16), (cx, 0))
    return [(w / 2 + (x - w / 2) * grow, h / 2 + (y - h / 2) * grow) for x, y in pts]


def _save_drop(image, folder, legend):
    from PIL import ImageDraw
    image = image.convert('RGB')
    w = round(DROP_HEIGHT * DROP_ASPECT)
    image = image.resize((w, DROP_HEIGHT), Image.LANCZOS)
    # Only what's inside the drop is ever shown, so nothing outside it (a flag beside a drop in a
    # sheet, say) is shipped at all.
    mask = Image.new('L', image.size, 0)
    ImageDraw.Draw(mask).polygon(drop_outline(w, DROP_HEIGHT, grow=1.03), fill=255)
    image = Image.composite(image, Image.new('RGB', image.size, (8, 14, 24)), mask)
    image.save(os.path.join(folder, 'drop_%s.webp' % legend), 'WEBP', quality=86, method=6)
    tw = round(DROP_THUMB * DROP_ASPECT)
    image.resize((tw, DROP_THUMB), Image.LANCZOS).save(os.path.join(folder, 'drop_%s_256.webp' % legend), 'WEBP', quality=82, method=6)


def convert_drops(folder):
    """Makes drop_<id>.webp and drop_<id>_256.webp for every legend that has a picture. True if all went well."""
    ids = drop_ids()
    ok = True
    if len(ids) != 60:
        print('::error title=Drop Legends::Drops.kt has %d legends; there must be 60.' % len(ids))
        ok = False
    made, sources = [], {}
    clean = {}
    if os.path.isdir(DROP_SOURCE):
        for name in sorted(os.listdir(DROP_SOURCE)):
            stem, ext = os.path.splitext(name)
            if ext.lower() not in ('.png', '.webp', '.jpg', '.jpeg'):
                continue  # notes such as README.md
            if ext.lower() != '.png' or not stem.startswith('drop_') or stem[5:] not in ids:
                import difflib
                guess = difflib.get_close_matches(stem.lower().replace('drop_', '', 1), ids, n=1)
                hint = (' Did you mean drop_%s.png?' % guess[0]) if guess else ''
                print('::error title=Drop picture::tools/art/drops/%s: the name must be drop_<id>.png, where <id> '
                      'is an id from Drops.kt, in lowercase (for example drop_ronin.png).%s' % (name, hint))
                ok = False
                continue
            clean[stem[5:]] = os.path.join(DROP_SOURCE, name)
    sheets = {}
    for legend in ids:
        try:
            if legend in clean:
                with Image.open(clean[legend]) as image:
                    picture = _portrait_shaped(image.convert('RGB'), DROP_FACES.get(legend, DEFAULT_FACE))
                where = 'tools/art/drops/drop_%s.png' % legend
            elif legend in DROP_SHEETS and legend not in DROP_WITHHELD:
                sheet, box = DROP_SHEETS[legend]
                if sheet not in sheets:
                    sheets[sheet] = Image.open(os.path.join(DROP_REFERENCE, sheet)).convert('RGB')
                picture = sheets[sheet].crop(_above_water(box))
                where = '%s %s, above its painted water' % (sheet, box)
            else:
                continue
            _save_drop(picture, folder, legend)
            made.append(legend)
            sources[legend] = os.path.join(folder, 'drop_%s_256.webp' % legend)
            print('drop_%s.webp: from %s' % (legend, where))
        except Exception as e:
            print('::error title=Drop picture::%s: %s' % (legend, e))
            ok = False
    # A drop picture the app doesn't know is a mistake (a renamed legend, say).
    for name in sorted(os.listdir(folder)):
        stem = os.path.splitext(name)[0]
        if stem.startswith('drop_'):
            legend = stem[5:-4] if stem.endswith('_256') else stem[5:]
            if legend not in made:
                print('::error title=Drop picture::res/drawable-nodpi/%s: drop pictures are made from tools/art/drops '
                      'or the reference sheets; remove it.' % name)
                ok = False
    for legend, why in DROP_WITHHELD.items():
        if legend not in clean:
            print('::warning title=Drop Legends::%s is held back (%s). Add tools/art/drops/drop_%s.png.' % (legend, why, legend))
    missing = [i for i in ids if i not in made]
    print('%d of %d drop pictures. Missing (the frosted drop shows): %s' % (len(made), len(ids), ', '.join(missing) or 'none'))
    # Every legend, in day order: where its picture comes from.
    print('Drop Legends pictures:')
    print('  %-3s %-10s %s' % ('#', 'id', 'picture'))
    for day, legend in enumerate(ids, 1):
        kind = 'real' if legend in clean else ('temp' if legend in made else 'missing')
        print('  %-3d %-10s %s' % (day, legend, kind))
    print('  real %d, temp %d, missing %d' % (sum(1 for i in ids if i in clean), sum(1 for i in made if i not in clean), len(missing)))
    # Every drop shares the glass and water, so only the character (the upper middle) is compared.
    check_duplicates([sources[i] for i in made], limit=6, region=(0.2, 0.12, 0.8, 0.58), title='Drop pictures')
    return ok


def main():
    folder = sys.argv[1] if len(sys.argv) > 1 else os.path.join(MAIN, 'res', 'drawable-nodpi')
    names = sorted(os.listdir(folder)) if os.path.isdir(folder) else []
    pictures = [n for n in names if n.lower().endswith(('.png', '.webp', '.jpg', '.jpeg')) and not is_brand(n)]
    ids = buddy_ids()
    failed = False

    # WebP first, so a new PNG of the same buddy replaces the older WebP.
    for name in sorted(pictures, key=lambda n: not n.lower().endswith('.webp')):
        path = os.path.join(folder, name)
        with Image.open(path) as image:
            size, is_webp = image.size, image.format == 'WEBP'
            problem = problem_with(name, image, ids)
        if problem:
            # "::error" makes GitHub show this on the build's page.
            print('::error title=Character picture::%s: %s.' % (name, problem))
            failed = True
            continue
        target = os.path.join(folder, os.path.splitext(name)[0] + '.webp')
        if is_webp and path == target and max(size) <= SIZE:
            print('%s: already a WebP (%d KB)' % (name, os.path.getsize(path) // 1024))
            continue
        before = os.path.getsize(path)
        convert(path, target)
        if path != target:
            os.remove(path)
        print('%s: converted, %d KB -> %d KB' % (name, before // 1024, os.path.getsize(target) // 1024))

    print('%d character picture%s' % (len(pictures), '' if len(pictures) == 1 else 's'))
    if len(sys.argv) <= 1 and not convert_crew(folder):
        failed = True
    if len(sys.argv) <= 1:
        convert_intro(folder)
    if len(sys.argv) <= 1 and not convert_drops(folder):
        failed = True
    sys.exit(1 if failed else 0)


if __name__ == '__main__':
    main()
