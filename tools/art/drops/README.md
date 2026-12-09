# Drop Legends pictures

Put one clean picture per legend here as `drop_<id>.png` (ids are in
`app/src/main/java/com/devinetech/mizu/data/Drops.kt`, for example `drop_ronin.png`).

- Square, about 1024 x 1024: the character chest-up, head in the upper middle, with its scene behind.
- No drop, glass, water line, bubbles, text, logo, frame or flag: the app draws the drop.
- Original characters only (CLAUDE.md rule 5).

`tools/art/convert_images.py` (run by CI) turns each into `res/drawable-nodpi/drop_<id>.webp`.
A picture here always wins over the one cut from the sheets in `tools/art/drops_reference`.

Still needed: ronin, kai, hayate, shiden, kairos, kirin, nova, solaris, shogun, obsidian, aurora, mizu.
Hayate and Shiden are drawn in the sheets but held back: they look too much like a famous anime ninja.
