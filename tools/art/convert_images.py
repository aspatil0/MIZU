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
BRAND = ('ic_launcher_fg', 'ic_launcher_bg', 'mizu_scene', 'splash_logo',
         'ic_launcher_fg_sparkle', 'ic_launcher_fg_golden', 'ic_launcher_fg_worried')

# Mizu's mood art, res/drawable-nodpi/mizu_mood_<mood>.webp, is checked like a character.
MOODS = ('overjoyed', 'happy', 'fine', 'grumpy', 'thirsty', 'drying', 'faded', 'evaporated')


def is_brand(name):
    # living_* comes from tools/brand/make_living_icons.py, island_* from make_island_scenes.py and
    # make_island_assets.py, badge_<id> is optional custom art for a badge (ui/components/BadgeArt.kt),
    # and scene_* are the painted page backdrops from make_page_backdrops.py.
    # crew_<id> comes from tools/art/crew and is checked by convert_crew().
    stem = os.path.splitext(name)[0]
    return stem in BRAND or stem.startswith(('living_', 'island_', 'badge_', 'scene_', 'crew_', 'fill_', 'intro_')) or stem == 'ocean_tile'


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


def dhash(path):
    """A 64-bit difference hash of the picture's content (trimmed, on grey, 64 px), for spotting
    near-identical pictures."""
    with Image.open(path) as source:
        image = source.convert('RGBA')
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


def check_duplicates(paths):
    """Warns about crew pictures that look nearly the same (dHash distance 10 or less). Never fails."""
    hashes = []
    for p in paths:
        try:
            hashes.append((os.path.basename(p), dhash(p)))
        except Exception as e:  # a broken picture is reported elsewhere
            print('Could not hash %s: %s' % (p, e))
    for i in range(len(hashes)):
        for j in range(i + 1, len(hashes)):
            distance = bin(hashes[i][1] ^ hashes[j][1]).count('1')
            if distance <= 10:
                a, b = (os.path.splitext(n)[0] for n in (hashes[i][0], hashes[j][0]))
                print('::warning title=Crew pictures::Possible duplicate: %s and %s (distance %d)' % (a, b, distance))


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
    sys.exit(1 if failed else 0)


if __name__ == '__main__':
    main()
