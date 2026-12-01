# Mizu (水): water + meal tracker

Drink water, log meals and collect 60 original buddies. Mizu is a native Android app built with **Kotlin + Jetpack Compose**. There's no server, account or tracking: everything stays on the phone.

## Build and install

There's nothing to set up on your laptop. **GitHub Actions builds the app on every push**, on any branch ([workflow](.github/workflows/build-apk.yml)). It runs the unit tests first. Each successful build becomes a [release](https://github.com/aspatil0/MIZU/releases) with:
- `mizu.apk`: **the app**. Download it on your phone (Android 8.0 or newer) and install it.
- `mizu-debug.apk`: a slower build that adds the date-jump tools in Settings, for testing.
- `mizu-screens.zip`: pictures of the screens, drawn by the tests. Use them to check a design without a phone.

If a build fails, the run page lists the compile errors and failed tests.

To build locally, open the folder in Android Studio. You need Android SDK 35 and JDK 17.

### Updates keep your data

Every build is signed with the same key, `app/mizu-debug.keystore`, so **a new APK installs over the old one and keeps everything**. CI checks the key on every build, and each build has a higher version number than the last. `mizu.apk` and `mizu-debug.apk` can also replace each other, as long as you don't go back to an older build.

Builds 1 to 12 each used a different random key. If you have one of those installed, uninstall it **one last time** (this deletes its data), then install a newer build.

**This key is only for test builds.** It's in a public repository, so anyone could sign an app with it. Before you publish on Google Play, create a private key, keep it out of this repository, and use it for the `release` build type (see `TODO(release)` in `app/build.gradle.kts`).

## Features

| Feature | Where |
|---|---|
| **Liquid fill:** parallax waves, slosh, bubbles, splashes and a golden finish, all masked to the buddy. Light ripples on Android 13+. | `ui/fill/` |
| **60 buddies** in four rarities, each with its own story, card frame and unlock animation. Legendary ones get a full-screen reveal. | `data/Buddies.kt`, `ui/screens/CrewScreen.kt`, `ui/screens/BuddyReveal.kt` |
| **Fill themes:** Buddy, Tree (it grows and blossoms) and Body | `ui/fill/ThemedFill.kt`, `ui/fill/TreeFill.kt` |
| **Reminders:** water, meals and a 20:00 streak saver, with **+250 ml** and **+ Meal** buttons and 68 playful lines | `notifications/`, `data/Reminders.kt`, `res/values/strings.xml` |
| **Did you know?** 120 facts: one a day on Home, and some in reminders | `data/Facts.kt`, `ui/components/FactCard.kt` |
| **Discipline score** with a 7-day trend | `data/Discipline.kt`, `ui/components/DisciplineCard.kt` |
| **Welcome guide:** four pages for new users, which can be skipped, then the Welcome screen: create an account, log in or continue as a guest. Reopen it from Settings, Profile or the menu | `data/Welcome.kt`, `ui/screens/WelcomeScreen.kt` |
| **Home:** the filling buddy with a speech bubble, a progress ring, quick add, the streak card and updates from the bell | `ui/screens/HomeScreen.kt`, `HomeSheets.kt`, `data/HomeText.kt` |
| **Meals:** a four-part bento box, 22 quick-add foods, calories and protein | `ui/screens/MealsScreen.kt` |
| **Light and dark looks:** light by default. Change it in Settings › Look | `ui/theme/Theme.kt` |
| **Goals:** your streak, ranks (Recruit to Legend) and badges. **History**, and the **Dojo** leaderboard (demo players) | `ui/screens/` |
| **Mizu Premium:** three packages, unlocked with codes | `billing/`, `data/PremiumRules.kt`, `ui/screens/PaywallScreen.kt`, `CodeEntryScreen.kt` |

### Rules

- **Streak day:** reach your water goal. Meals don't affect the streak. It goes up as soon as you reach the goal. Until then it shows yesterday's streak, and it drops to 0 only after a whole missed day.
- **Goal changes:** once you reach today's goal, the day stays done. If you change your goals after that, the new water goal starts tomorrow.
- **Water limits** (all in `data/Water.kt`): taps within 700 ms of the last add are ignored. More than 1,500 ml in 10 minutes needs a "Did you really drink this?". There's a gentle warning at 200 % of the goal, and nothing is logged past 6,000 ml a day. You can undo your last 5 drinks.
- **Drinks** (all in `data/Drinks.kt`): only the water in a drink counts towards the goal: water 100 %, coconut water 96 %, juice 93 %, milk 91 %, and tea and coffee with milk and sugar 90 %. Juice, milk and coconut water use [USDA FoodData Central](https://fdc.nal.usda.gov/) figures, converted from weight to volume. Tea and coffee are estimates. Each drink has its own sizes, such as cutting chai, cup, big cup and mug for tea. The daily cap and the 10-minute check count the whole drink, while the 200 % warning counts only its water. Changing a percentage never changes drinks that are already logged.
- **Daily buddies:** reach your water goal to collect the day's buddy. The next one appears the following day.
- **Legendary buddies** unlock only with streaks of 7, 14, 21, 30, 45 and 60 days. The package must include them, but streaks from before an upgrade still count.
- **Buddies are never taken away**, even if you undo a drink or lose a streak.
- **Reminders** are skipped outside active hours, on quiet days, after the water goal (or that meal) is done, within one interval of your last drink, and if they're more than 100 minutes late. The streak saver comes only if the water goal isn't reached.
- **Discipline score** (last 7 days): 40 % logging, 30 % main meals logged within 90 minutes of their set times, and 30 % streak. Anything you could still do today doesn't count as missed.
- **Points:** each day, 10 per drink (up to 12) + 25 per meal (up to 6), doubled if the goal is reached. They count from Monday to Sunday, up to 2,000 a week.
- **Leaderboard** (`data/Leaderboard.kt`): the top 20 this week, downloaded at most once an hour. It's only for account users who have chosen a nickname. Nicknames are picked from a list, never typed, and can't include the user's own name. Only the nickname, rank, streak, weekly points and week are public. "Hide me" deletes the entry.
- **Goals:** water is 35 ml per kg, plus extra for activity and heat. Calories use the Mifflin–St Jeor formula.
- **Kid mode** (under 14): water goals based on age, and no calories anywhere.

### Packages

| | Free | Starter | Pro | Legend |
|---|---|---|---|---|
| Buddies | 1–20 | 1–40 | All 60 | All 60 |
| Fill themes | Buddy | Buddy, Tree | All | All |
| Custom reminders | No | No | Yes | Yes |
| Discipline score | No | No | Yes | Yes |
| Golden skins for Legendary buddies, and a Legend badge in the Dojo | No | No | No | Yes |

**How codes work:** "Get Premium" opens the contact page in the browser. The buyer then gets a 4-digit code and enters it under "I have a code" or **Settings › Premium**. The app checks it offline and saves the package with the rest of the data, so it survives restarts, updates and "Reset all data" (but not uninstalling). A bigger code upgrades the package, and a smaller one changes nothing. After 5 wrong codes there's a 60-second wait, even if the app is restarted.

**To change a code,** replace its SHA-256 hash in [`UnlockCodes.kt`](app/src/main/java/com/devinetech/mizu/billing/UnlockCodes.kt). **Never put a real code in this repository.** A test checks for that. In Git Bash, this works out a hash (use your new code instead of `NEWCODE`):
```
printf '%s' 'NEWCODE' | sha256sum
```

**Know the limits:** hashing hides the codes from casual readers, but it doesn't make them secure. There are only 10,000 four-digit codes, so anyone can quickly test them all against the hashes. Everyone who buys a package also gets the same code, so it can be shared. If that becomes a problem, use Google Play Billing or long one-time codes.

**Before publishing on Google Play,** check its payments policy. Digital features in apps on Google Play normally have to use its billing system. The steps for switching are in `TODO(billing)` in [`EntitlementRepository.kt`](app/src/main/java/com/devinetech/mizu/billing/EntitlementRepository.kt).

## The buddies

| # | Name | Type | Rarity | How to get it |
|---|---|---|---|---|
| 1 | Mizu | Droplet samurai | Common | Free |
| 2 | Botto | Gadget robot | Common | Free |
| 3 | Pipko | Spark hamster | Common | Free |
| 4 | Rexi | Wind-up dino | Common | Free |
| 5 | Hootini | Wizard owl | Rare | Free |
| 6 | Mochi | Squishy dumpling | Common | Free |
| 7 | Kenji | Samurai panda | Rare | Free |
| 8 | Kumo | Cloud sheep | Common | Free |
| 9 | Tako | Octopus chef | Common | Free |
| 10 | Sora | Kite bird | Common | Free |
| 11 | Pebble | Rock golem kid | Rare | Free |
| 12 | Fizz | Soda sprite | Common | Free |
| 13 | Nori | Sushi cat | Common | Free |
| 14 | Bun | Bao bunny | Common | Free |
| 15 | Coco | Coconut crab | Common | Free |
| 16 | Lumi | Firefly | Rare | Free |
| 17 | Taro | Boba turtle | Common | Free |
| 18 | Zap | Battery bot | Rare | Free |
| 19 | Pudding | Flan slime | Common | Free |
| 20 | Snowpuff | Yeti cub | Epic | Free |
| 21 | Chai | Teacup dragon | Rare | Starter |
| 22 | Mango | Orchard parrot | Common | Starter |
| 23 | Ollie | River otter | Common | Starter |
| 24 | Pixel | 8-bit ghost | Rare | Starter |
| 25 | Sprout | Seedling knight | Common | Starter |
| 26 | Nimbus | Rain wizard | Rare | Starter |
| 27 | Forge | Armoured inventor | Epic | Starter |
| 28 | Inspector Ink | Hooded detective | Epic | Starter |
| 29 | Raiko | Thunder drummer | Epic | Starter |
| 30 | Kero | Ninja frog | Rare | Starter |
| 31 | Ponpoko | Trickster tanuki | Common | Starter |
| 32 | Yuki | Snow fox spirit | Epic | Starter |
| 33 | Kinmaru | Lucky koi | Rare | Starter |
| 34 | Daru | Never-give-up daruma | Common | Starter |
| 35 | Mecha-Kenji | Robot samurai | Legendary | 21-day streak (Starter) |
| 36 | Astro | Astronaut pup | Rare | Starter |
| 37 | Glorp | Friendly alien | Common | Starter |
| 38 | Tsuki | Moon rabbit | Rare | Starter |
| 39 | Sol | Sun lion | Epic | Starter |
| 40 | Ember | Dragon whelp | Epic | Starter |
| 41 | Blaze | Phoenix chick | Legendary | 7-day streak (Pro) |
| 42 | Marina | Sailor seal | Common | Pro |
| 43 | Captain Flip | Pirate penguin | Rare | Pro |
| 44 | Merlina | Wizard cat | Epic | Pro |
| 45 | Sir Prickle | Hedgehog knight | Rare | Pro |
| 46 | Bjorn | Viking hamster | Rare | Pro |
| 47 | Masala | Chef bear | Common | Pro |
| 48 | Sher | Tiger cricketer | Rare | Pro |
| 49 | Gajju | Tabla elephant | Rare | Pro |
| 50 | Barish | Monsoon frog | Common | Pro |
| 51 | Kettle | Chai robot | Rare | Pro |
| 52 | Tiffin | Lunchbox bot | Common | Pro |
| 53 | Mor | Peacock dancer | Epic | Pro |
| 54 | Ret | Desert camel | Common | Pro |
| 55 | Shila | Snow leopard | Epic | Pro |
| 56 | Nebula | Galaxy whale | Legendary | 14-day streak (Pro) |
| 57 | Quartz | Crystal golem | Epic | Pro |
| 58 | Tsuru | Golden crane shogun | Legendary | 30-day streak (Pro) |
| 59 | Aqua Rex | Water dragon king | Legendary | 45-day streak (Pro) |
| 60 | Mizu Legend | Golden guardian | Legendary | 60-day streak (Pro) |

All 60 are original designs. Don't add copyrighted or trademarked characters, or close lookalikes.

### Use a picture for a buddy (soft 3D renders and more)

1. Make a picture with a **transparent background**, about **1024 × 1024**, showing the whole character from head to feet. A solid background, even white, won't work.
2. Name it `char_<id>.png` or `char_<id>.webp`, all in lowercase. The ids are in [`Buddies.kt`](app/src/main/java/com/devinetech/mizu/data/Buddies.kt), for example `char_mizu.png` or `char_inspector_ink.png`.
3. Put it in `app/src/main/res/drawable-nodpi/`, commit and push.

**You don't need to change any code.** The picture replaces the drawing everywhere, including in the Crew, unlock animations and notifications. Only the splash screen and app icon still use the drawing. The silhouette comes from the picture's transparency, and the colour, waves, bubbles and glow stay inside its shape. Buddies without a picture keep their drawing. To go back to the drawing, delete the picture.

**GitHub does the rest on each build:** it checks every picture, trims the empty space, centres it and turns it into a small WebP, so PNGs don't make the APK bigger. If a picture can't be used (wrong name or no transparent background), the build stops and says why. To do this yourself and keep the repository small too, run this and commit the WebP instead of the PNG:
```
python -m pip install pillow
python tools/art/convert_images.py
```

**For the best results:**
- Use clean, solid edges. Leave out backgrounds, floor shadows and smoke.
- Ask for the same style, lighting and camera angle for every character, facing forward.
- A picture has just one face, so it doesn't blink or change expression. Drawings do.
- Golden skins work on pictures too.
- Use only original characters, and check that your AI tool's terms allow commercial use.

### Change a buddy's drawing

Replace `app/src/main/res/drawable/buddy_<id>.xml` with your own VectorDrawable. You don't need to change any code. The app uses the same file for the silhouette and the fill mask. A picture called `char_<id>` takes priority over the drawing. Never give a drawing a name that starts with `char_`: that prefix is only for pictures.

- Use a **100 × 120 viewport**. Keep everything inside it, including outlines. Solid, fully opaque shapes make the cleanest mask.
- **Style:** a big head and small body, 2.5–3 unit outlines in a darker shade of each part's colour, two-tone shading lit from the top left, big eyes with one highlight each, and rounded shapes.
- **Expressions (optional):** put each face in a group with one of these names: `eyes`, `eyes_closed`, `eyes_happy`, `mouth`, `mouth_happy`. Set `android:scaleX="0" android:scaleY="0"` on the closed and happy groups. The app shows them when needed, and everything else shows only the normal face. Without these groups, the face just doesn't change.

### Add a buddy

1. Add a drawing as `app/src/main/res/drawable/buddy_<id>.xml`. Every buddy needs one, even if it also has a picture. Use lowercase letters, numbers and underscores in the id.
2. Add one line to the list in [`Buddies.kt`](app/src/main/java/com/devinetech/mizu/data/Buddies.kt). **Never change an id after it ships**, because it's saved in users' data.
3. To add a daily buddy, put the line at the end of the list: a buddy's place in the list decides its package (1–20 Free, 21–40 Starter, the rest Pro). For a Legendary buddy, also set `streakDays`.
4. Update the number of buddies and streak milestones in `UnlockTest`, and the table above.

### Drawing with the art tools

The current art was drawn with a small Python kit in `tools/art` (Python 3, nothing to install):
```
python tools/art/build.py preview preview.html          # every buddy on one page
python tools/art/build.py preview preview.html --happy  # or --silhouette
python tools/art/build.py check                         # finds art that doesn't fit the box
python tools/art/build.py export mochi                  # writes buddy_mochi.xml
python tools/art/build.py icons                         # launcher icon and splash
```
`export` **overwrites** the files you name, and `export --all` overwrites all 60. Don't use it on a buddy you've replaced by hand.

## Your data

Everything is saved as one JSON file in DataStore (`AppData` in `data/Models.kt`). Every new field has a default value, so data from older versions keeps loading. If a save ever can't be read, the app keeps a copy instead of overwriting it. The tests load a save in the version 1 format on every build.

## Credits

[Fredoka](https://fonts.google.com/specimen/Fredoka) and [Nunito](https://fonts.google.com/specimen/Nunito) are used under the SIL Open Font License (see [`licenses/`](licenses)).

Before you change the code, read [`CLAUDE.md`](CLAUDE.md) for the project's structure and rules.
