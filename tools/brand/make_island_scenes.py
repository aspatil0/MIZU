"""Turns the painted island scenes in tools/brand/island/ into WebPs for the app. Run from the repo root:

    python tools/brand/make_island_scenes.py

Needs Pillow. The island is four painted scenes (island_stage1..4.png), each with a dry version
(island_stage1..4_dry.png), all drawn with the same island, camera and framing. The script:
  1. checks the scenes exist. A missing dry stage is made from the dry art there is, so that it holds
     exactly the objects of its wet stage: the stage-4 dry scene (which has everything), with the
     objects a later stage added painted back out using the stage-1 dry scene. The wet stages show
     where each object is. If that isn't possible, the nearest dry stage at or below is used, and if
     there's none, the wet stage desaturated and darkened.
  2. checks each wet/dry pair has the same size and lines up (searching a few pixels each way around
     the hut, which is in every scene), and shifts the dry one if needed
  3. writes WebPs (quality 90, at most 1600 px tall) as island_stage<N>[_dry].webp, plus the raft and the
     bottle (the only separate pictures still used), and reports the size added to the APK.
The source PNGs stay in tools/, out of the APK.
"""
import os
import sys

from PIL import Image, ImageChops, ImageEnhance, ImageFilter

ROOT = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), '..', '..'))
SOURCE = os.path.join(ROOT, 'tools', 'brand', 'island')
OUT = os.path.join(ROOT, 'app', 'src', 'main', 'res', 'drawable-nodpi')
STAGES = [1, 2, 3, 4]
MAX_HEIGHT = 1600
QUALITY = 90
# The hut is in every scene, wet and dry: the box used to check alignment (shares of the scene).
HUT = (0.45, 0.10, 0.72, 0.28)
SEARCH = 6  # pixels each way


def load(name):
    path = os.path.join(SOURCE, name + '.png')
    return Image.open(path).convert('RGB') if os.path.exists(path) else None


def added(newer, older, thresh=40):
    """A soft mask of what `newer` has that `older` doesn't (the objects a stage added)."""
    diff = ImageChops.difference(newer, older).convert('L')
    m = diff.point(lambda v: 255 if v > thresh else 0)
    m = m.filter(ImageFilter.MedianFilter(9))   # drops the water's shimmer
    m = m.filter(ImageFilter.MaxFilter(21))     # covers the object's edges
    return m.filter(ImageFilter.GaussianBlur(10))


def best_shift(wet, dry):
    """The (dx, dy) that lines `dry` up best with `wet`, judged on the hut."""
    w, h = wet.size
    box = tuple(round(v) for v in (HUT[0] * w, HUT[1] * h, HUT[2] * w, HUT[3] * h))
    a = wet.crop(box).convert('L').resize(((box[2] - box[0]) // 2, (box[3] - box[1]) // 2))
    best = (0, 0)
    best_score = None
    for dx in range(-SEARCH, SEARCH + 1, 2):
        for dy in range(-SEARCH, SEARCH + 1, 2):
            b = dry.crop((box[0] + dx, box[1] + dy, box[2] + dx, box[3] + dy)).convert('L').resize(a.size)
            score = sum(ImageChops.difference(a, b).getdata())
            if best_score is None or score < best_score:
                best, best_score = (dx, dy), score
    return best


def main():
    wet = {n: load('island_stage%d' % n) for n in STAGES}
    dry = {n: load('island_stage%d_dry' % n) for n in STAGES}
    missing_wet = [n for n in STAGES if wet[n] is None]
    if missing_wet:
        print('FAILED: missing wet scenes: ' + ', '.join('island_stage%d.png' % n for n in missing_wet))
        sys.exit(1)
    size = wet[1].size
    for n in STAGES:
        if wet[n].size != size:
            print('FAILED: island_stage%d.png is %s, not %s like stage 1' % (n, wet[n].size, size))
            sys.exit(1)

    notes = []

    def line_up(n):
        if dry[n].size != size:
            print('FAILED: island_stage%d_dry is %s, not %s like its wet scene' % (n, dry[n].size, size))
            sys.exit(1)
        dx, dy = best_shift(wet[n], dry[n])
        if (dx, dy) != (0, 0):
            if max(abs(dx), abs(dy)) >= SEARCH:
                notes.append('island_stage%d_dry is %d,%d px off: check it' % (n, dx, dy))
            dry[n] = ImageChops.offset(dry[n], -dx, -dy)
            notes.append('island_stage%d_dry shifted by %d,%d px to line up' % (n, -dx, -dy))

    # The dry scenes there are first, lined up, so the missing ones are made from aligned art.
    missing_dry = [n for n in STAGES if dry[n] is None]
    for n in STAGES:
        if n not in missing_dry:
            line_up(n)
    for n in missing_dry:
        if dry[1] is not None and dry[4] is not None and n in (2, 3):
            # Stage 4's dry scene, with the later stages' objects painted out using stage 1's dry scene.
            scene = dry[4]
            for later in range(4, n, -1):
                scene = Image.composite(dry[1], scene, added(wet[later], wet[later - 1]))
            dry[n] = scene
            notes.append('island_stage%d_dry: made from the stage 4 and stage 1 dry scenes' % n)
        else:
            lower = next((m for m in range(n, 0, -1) if dry[m] is not None and m not in missing_dry), None)
            if lower is not None:
                dry[n] = dry[lower]
                notes.append('island_stage%d_dry: uses the stage %d dry scene' % (n, lower))
            else:
                dry[n] = ImageEnhance.Brightness(ImageEnhance.Color(wet[n]).enhance(0.35)).enhance(0.85)
                notes.append('island_stage%d_dry: the wet scene desaturated and darkened' % n)
        line_up(n)

    os.makedirs(OUT, exist_ok=True)
    total = 0

    def save(img, name):
        nonlocal total
        if img.height > MAX_HEIGHT:
            img = img.resize((round(img.width * MAX_HEIGHT / img.height), MAX_HEIGHT), Image.LANCZOS)
        path = os.path.join(OUT, name + '.webp')
        img.save(path, 'WEBP', quality=QUALITY, method=6)
        total += os.path.getsize(path)
        print('%-20s %4d x %-4d %4d KB' % (name, img.width, img.height, os.path.getsize(path) // 1024))

    for n in STAGES:
        save(wet[n], 'island_stage%d' % n)
        save(dry[n], 'island_stage%d_dry' % n)
    for extra in ('raft', 'bottle'):
        path = os.path.join(OUT, 'island_%s.webp' % extra)
        if os.path.exists(path):
            total += os.path.getsize(path)
    print('total %d KB (8 scenes, the raft and the bottle)' % (total // 1024))
    if missing_dry:
        print('missing dry scenes: ' + ', '.join('island_stage%d_dry.png' % n for n in missing_dry))
    for note in notes:
        print('note: ' + note)


if __name__ == '__main__':
    main()
