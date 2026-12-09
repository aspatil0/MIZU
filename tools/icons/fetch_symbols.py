"""Downloads the Focus style's line icons and turns them into Android vector drawables.

The icons are Google's Material Symbols Rounded at weight 300 (Apache License 2.0, see
/licenses). Each becomes app/src/main/res/drawable/sym_<name>.xml. Change this list and run it
again rather than editing those files:

    python tools/icons/fetch_symbols.py            (all of them)
    python tools/icons/fetch_symbols.py --missing  (only those not made yet)

Only plain path data is accepted, so a changed or unexpected download can't put anything else
into the app.
"""
import pathlib
import re
import sys
import urllib.request

# Our name -> the Material Symbols name.
ICONS = {
    # Navigation and actions
    "home": "home",
    "insights": "monitoring",
    "goals": "flag",
    "profile": "person",
    "add": "add",
    "menu": "menu",
    "bell": "notifications",
    "settings": "settings",
    "chevron": "chevron_right",
    "close": "close",
    "edit": "edit",
    "calendar": "calendar_month",
    "clock": "schedule",
    "history": "history",
    "meals": "restaurant",
    "drop": "water_drop",
    "flame": "local_fire_department",
    "check": "check_circle",
    "trend_up": "trending_up",
    "trend_down": "trending_down",
    "trend_flat": "trending_flat",
    "bolt": "bolt",
    "palette": "palette",
    "sun": "light_mode",
    "moon": "dark_mode",
    "widgets": "widgets",
    # Mori, Pro's forest: its tab, the grove shop and sharing a plot
    "forest": "forest",
    "shop": "storefront",
    "share": "share",
    # The intro's style cards: Playful's game controller (Pro's card uses the crown, rank_legend)
    "gamepad": "sports_esports",
    # Rank insignia, Recruit to Legend
    "rank_recruit": "keyboard_arrow_up",
    "rank_warrior": "keyboard_double_arrow_up",
    "rank_soldier": "shield",
    "rank_samurai": "swords",
    "rank_shogun": "castle",
    "rank_legend": "crown",
    # Badge categories, drawn in the middle of a medal
    "badge_first_steps": "eco",
    "badge_streaks": "local_fire_department",
    "badge_comebacks": "restart_alt",
    "badge_water": "water_drop",
    "badge_goal_days": "target",
    "badge_timing": "wb_twilight",
    "badge_meals": "restaurant",
    "badge_drinks": "local_cafe",
    "badge_buddies": "pets",
    "badge_island": "landscape",
    "badge_dojo": "emoji_events",
    "badge_secret": "star",
    "badge_mori": "forest",
}

URL = ("https://raw.githubusercontent.com/google/material-design-icons/master/symbols/web/"
       "{0}/materialsymbolsrounded/{0}_wght300_24px.svg")
OUT = pathlib.Path(__file__).resolve().parents[2] / "app/src/main/res/drawable"
PATH_DATA = re.compile(r"^[MmLlHhVvCcSsQqTtAaZz0-9eE.,\s-]+$")

TEMPLATE = """<?xml version="1.0" encoding="utf-8"?>
<!-- Material Symbols Rounded "{symbol}", weight 300 (Apache License 2.0).
     Made by tools/icons/fetch_symbols.py: change the script, not this file. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp"
    android:viewportWidth="960" android:viewportHeight="960">
    <group android:translateY="960">
{paths}
    </group>
</vector>
"""


def fetch(symbol: str) -> list[str]:
    with urllib.request.urlopen(URL.format(symbol), timeout=30) as r:
        svg = r.read(200_000).decode("utf-8")
    if 'viewBox="0 -960 960 960"' not in svg:
        raise ValueError("unexpected viewBox")
    paths = re.findall(r'<path d="([^"]+)"', svg)
    if not paths or any(not PATH_DATA.match(p) for p in paths):
        raise ValueError("unexpected path data")
    return paths


def main() -> int:
    failed = []
    missing_only = "--missing" in sys.argv
    for name, symbol in ICONS.items():
        if missing_only and (OUT / f"sym_{name}.xml").exists():
            continue
        try:
            paths = fetch(symbol)
        except Exception as e:  # report every missing icon, not just the first
            failed.append(f"{name} ({symbol}): {e}")
            continue
        body = "\n".join(
            f'        <path android:fillColor="#FF000000" android:pathData="{p}" />' for p in paths
        )
        (OUT / f"sym_{name}.xml").write_text(TEMPLATE.format(symbol=symbol, paths=body), encoding="utf-8", newline="\n")
        print("wrote", f"sym_{name}.xml")
    for f in failed:
        print("FAILED", f, file=sys.stderr)
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
