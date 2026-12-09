"""Makes the Focus app icon (option A, tools/brand/icons_mature/icon_A.svg) as Android vectors.

    python tools/brand/make_focus_icons.py

Writes, in app/src/main/res/drawable:
  ic_focus_bg.xml           the navy gradient background
  ic_focus_fg.xml           the drop filling inside a progress ring (as in icon_A.svg)
  ic_focus_mono.xml         the same shapes in one colour, for Android 13's themed icons
  ic_focus_fg_p<N>.xml      the optional progress icon: ring and water at N = 0, 25, 50, 75, 100 %
and in app/src/main/res/mipmap-anydpi-v26 the adaptive icons that use them. The default launcher
icon (ic_launcher.xml) shows Pro's icon instead, drawable-nodpi/ic_pro_icon.webp, made from the
owner's design by tools/brand/make_pro_icon.py; its themed icon still uses ic_focus_mono.

The foreground is scaled so the ring stays inside the adaptive icon's 66 dp safe zone. Change
this script and run it again rather than editing the files it writes. The PNGs (store icon,
previews, feature graphic) are drawn from these vectors by FocusScreenshotTest in CI.
"""
import pathlib

ROOT = pathlib.Path(__file__).resolve().parents[2]
DRAWABLE = ROOT / "app/src/main/res/drawable"
MIPMAP = ROOT / "app/src/main/res/mipmap-anydpi-v26"

# From icon_A.svg (a 108 x 108 grid, the same as an adaptive icon).
DROP = "M54,18 C46,31 33,44 33,60 C33,72.7 42.4,82 54,82 C65.6,82 75,72.7 75,60 C75,44 62,31 54,18 Z"
RING = "M54,14 a40,40 0 1,1 0,80 a40,40 0 1,1 0,-80"  # starts at the top, clockwise
HIGHLIGHT = "M44,48 C42,52 41,56 41.5,60"
# The ring's outer edge is at 42 units: scaled to 0.78 it's 32.8, inside the 33-unit safe zone.
SCALE = 0.78

HEADER = """<?xml version="1.0" encoding="utf-8"?>
<!-- {what} Made by tools/brand/make_focus_icons.py from icon_A.svg: change the script, not this file. -->
"""


def water(level_y: float) -> str:
    """The water inside the drop, its gentle wave at [level_y]."""
    y = level_y
    return (f"M28,{y:g} C36,{y - 4:g} 42,{y + 4:g} 54,{y:g} C66,{y - 4:g} 72,{y + 4:g} 80,{y:g} "
            f"L80,90 L28,90 Z")


def foreground(ring: float, level_y: float | None, what: str) -> str:
    water_part = "" if level_y is None else f"""
        <group>
            <clip-path android:pathData="{DROP}" />
            <path android:pathData="{water(level_y)}">
                <aapt:attr name="android:fillColor">
                    <gradient android:type="linear" android:startX="54" android:startY="{level_y - 4:g}"
                        android:endX="54" android:endY="82"
                        android:startColor="#FF5FE1FF" android:endColor="#FF1F7BFF" />
                </aapt:attr>
            </path>
        </group>"""
    arc = "" if ring <= 0 else f"""
        <path android:pathData="{RING}" android:strokeColor="#FF5FE1FF" android:strokeWidth="4"
            android:strokeLineCap="round" android:trimPathEnd="{ring:g}" />"""
    return HEADER.format(what=what) + f"""<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <group android:pivotX="54" android:pivotY="54" android:scaleX="{SCALE}" android:scaleY="{SCALE}">
        <path android:pathData="{RING}" android:strokeColor="#1FFFFFFF" android:strokeWidth="4" />{arc}
        <path android:pathData="{DROP}" android:strokeColor="#59FFFFFF" android:strokeWidth="1.2">
            <aapt:attr name="android:fillColor">
                <gradient android:type="linear" android:startX="54" android:startY="18"
                    android:endX="54" android:endY="82"
                    android:startColor="#38FFFFFF" android:endColor="#14FFFFFF" />
            </aapt:attr>
        </path>{water_part}
        <path android:pathData="{HIGHLIGHT}" android:strokeColor="#B3FFFFFF" android:strokeWidth="2.2"
            android:strokeLineCap="round" />
    </group>
</vector>
"""


BACKGROUND = HEADER.format(what="The Focus icon's background: a navy gradient.") + """<vector xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:aapt="http://schemas.android.com/aapt"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <path android:pathData="M0,0 H108 V108 H0 Z">
        <aapt:attr name="android:fillColor">
            <gradient android:type="linear" android:startX="0" android:startY="0"
                android:endX="108" android:endY="108"
                android:startColor="#FF123A6B" android:endColor="#FF071A33" />
        </aapt:attr>
    </path>
</vector>
"""

MONO = HEADER.format(what="The Focus icon in one colour (Android 13's themed icon).") + f"""<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="108dp" android:height="108dp"
    android:viewportWidth="108" android:viewportHeight="108">
    <group android:pivotX="54" android:pivotY="54" android:scaleX="{SCALE}" android:scaleY="{SCALE}">
        <path android:pathData="{RING}" android:strokeColor="#FF000000" android:strokeWidth="4.5"
            android:strokeLineCap="round" android:trimPathEnd="0.75" />
        <path android:pathData="{DROP}" android:strokeColor="#FF000000" android:strokeWidth="2.5" />
        <group>
            <clip-path android:pathData="{DROP}" />
            <path android:pathData="{water(55)}" android:fillColor="#FF000000" />
        </group>
    </group>
</vector>
"""


def adaptive(foreground_name: str, what: str) -> str:
    return HEADER.format(what=what) + f"""<adaptive-icon xmlns:android="http://schemas.android.com/apk/res/android">
    <background android:drawable="@drawable/ic_focus_bg" />
    <foreground android:drawable="@drawable/{foreground_name}" />
    <monochrome android:drawable="@drawable/ic_focus_mono" />
</adaptive-icon>
"""


def level_for(progress: float) -> float | None:
    """The water's height in the drop: empty at 0, near the top at 100 %."""
    return None if progress <= 0 else 82 - 58 * progress


def main() -> None:
    files = {
        DRAWABLE / "ic_focus_bg.xml": BACKGROUND,
        DRAWABLE / "ic_focus_fg.xml": foreground(0.75, 55, "The Focus icon: a drop filling inside a progress ring."),
        DRAWABLE / "ic_focus_mono.xml": MONO,
        MIPMAP / "ic_launcher.xml": adaptive("ic_pro_icon", "The default launcher icon: Pro's glass drop (make_pro_icon.py)."),
    }
    for p in (0, 25, 50, 75, 100):
        files[DRAWABLE / f"ic_focus_fg_p{p}.xml"] = foreground(
            p / 100, level_for(p / 100), f"The progress icon at {p} %."
        )
        files[MIPMAP / f"ic_launcher_progress_{p}.xml"] = adaptive(
            f"ic_focus_fg_p{p}", f"The progress icon at {p} % (Settings > App icon > Progress icon)."
        )
    for path, text in files.items():
        path.write_text(text, encoding="utf-8", newline="\n")
        print("wrote", path.relative_to(ROOT))


if __name__ == "__main__":
    main()
