# Brand assets

`mizu_logo_source.png` is the official Mizu logo (1254 × 1254). It has a rounded frame with black
corners baked in, so nothing uses it directly. `make_icons.py` makes everything from it:

| Output | Used for |
|---|---|
| `out/mizu_scene_1024.png`, `res/drawable-nodpi/mizu_scene.webp` | The whole scene without the frame: splash, Welcome, the store |
| `out/mizu_icon_crop_1024.png` | Head and shoulders: the part a launcher shows |
| `res/drawable-nodpi/ic_launcher_fg.webp`, `ic_launcher_bg.webp` | Adaptive launcher icon layers (432 px = 108 dp) |
| `res/drawable/ic_launcher_mono.xml` | Android 13+ themed icon: a plain drop (hand-made, not generated) |
| `docs/store/icon_512.png` | Play Store icon: square, no frame (Google rounds it) |
| `docs/store/feature_1024x500.png` | Play Store feature graphic |
| `icon_preview.png` | The icon at 192, 96, 64 and 48 px in three launcher shapes. Check the face is readable at 48 px |

Run it from the repo root with `python tools/brand/make_icons.py` (needs Pillow). It fails if any
frame black is left in the corners. The source PNG stays in `tools/`, out of the APK.

A threshold silhouette of Mizu for the themed icon didn't work (blue hair on a blue drop), so the
themed icon is a plain drop.

## Living icon art

`living/` holds the six approved Living icon scenes (1254 × 1254, the same Mizu in each):
`wakeup`, `tired`, `joyful`, `wilt`, `bloom` and `celebrate`. `make_living_icons.py` turns them into
launcher icons and the smaller pictures the app uses.

`reference/` holds the character sheets, for reference only.

Nothing in `tools/` is ever packaged: Gradle only builds `app/src`. Only the WebPs the scripts write
into `app/src/main/res` reach the APK.

## Island art

`island/` holds the island pictures (1024+ px PNGs; all transparent except `ocean_tile.png`).
`make_island_assets.py` checks them, trims them (each crossfade pair to the same box), checks the
ocean tiles, and writes `island_*.webp` and `ocean_tile.webp` (objects at most 512 px, the island
ground 1024 px). About 670 KB in the APK.

- `island_dry.png` has no real transparency (a checkerboard is painted in), so the script makes a
  stand-in from `island_base` instead. Add a transparent `island_dry.png` with the same outline and it's
  used automatically.
- `lighthouse_off.png` is optional. Without it, the lighthouse's lamp glow is simply not drawn by day.
