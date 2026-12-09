"""Makes Pro's default app icon from tools/brand/pro_icon_source.png.

    python tools/brand/make_pro_icon.py

The source is the owner's design: a glass drop half full of water inside a progress ring, on a
frosted blue tile. This writes app/src/main/res/drawable-nodpi/ic_pro_icon.webp, the whole
108 x 108 dp adaptive-icon layer (768 px, so the 512 px store icon stays sharp).
tools/brand/make_focus_icons.py makes the default launcher icon (mipmap-anydpi-v26/ic_launcher.xml)
use it as its foreground; the themed (monochrome) icon keeps the drop and ring vector.

Launchers show only the middle 72 dp, masked to their own shape, and promise the middle 66 dp. So
the layer is centred on the ring and scaled until the ring's outer edge is at RING_DP from the
middle: inside the safe zone on every launcher, with the tile's own glass rim cut away.
Change this script and run it again rather than editing the WebP. Needs Pillow.
"""
import pathlib

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parents[2]
SOURCE = ROOT / "tools/brand/pro_icon_source.png"
TARGET = ROOT / "app/src/main/res/drawable-nodpi/ic_pro_icon.webp"

# Measured on pro_icon_source.png (1254 x 1254): the ring's middle and its outer radius, in pixels.
RING_CENTRE = (622, 612)
RING_RADIUS = 378
# Where the ring's outer edge goes, in dp from the middle of the 108 dp layer (the safe zone is 33).
RING_DP = 31
SIZE = 768


def main() -> None:
    source = Image.open(SOURCE).convert("RGB")
    half = round(RING_RADIUS / RING_DP * 54)  # the layer's half width, in source pixels
    cx, cy = RING_CENTRE
    # The layer reaches a little past the picture's edges, which no launcher shows: fill them with
    # the tile's average blue so nothing dark can ever peek through.
    canvas = Image.new("RGB", (half * 2, half * 2), (96, 150, 232))
    canvas.paste(source, (half - cx, half - cy))
    layer = canvas.resize((SIZE, SIZE), Image.LANCZOS)
    TARGET.parent.mkdir(parents=True, exist_ok=True)
    layer.save(TARGET, "WEBP", quality=92, method=6)
    print("wrote", TARGET.relative_to(ROOT), "(%d KB)" % (TARGET.stat().st_size // 1024))


if __name__ == "__main__":
    main()
