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
| **Did you know?** 120 facts: one a day on Today, and some in reminders | `data/Facts.kt`, `ui/components/FactCard.kt` |
| **Discipline score** with a 7-day trend | `data/Discipline.kt`, `ui/components/DisciplineCard.kt` |
| **Meals:** a four-part bento box, 22 quick-add foods, calories and protein | `ui/screens/TodayScreen.kt` |
| **Ranks** (Recruit to Legend) and badges, **History**, and the **Dojo** leaderboard (demo players) | `ui/screens/` |
| **Mizu Pro:** paywall only, with no payments yet | `billing/`, `data/Pro.kt`, `ui/screens/PaywallScreen.kt` |

### Rules

- **Streak day:** reach your water goal. Meals don't affect the streak. It goes up as soon as you reach the goal. Until then it shows yesterday's streak, and it drops to 0 only after a whole missed day.
- **Goal changes:** once you reach today's goal, the day stays done. If you change your goals after that, the new water goal starts tomorrow.
- **Water limits** (all in `data/Water.kt`): taps within 700 ms of the last add are ignored. More than 1,500 ml in 10 minutes needs a "Did you really drink this?". There's a gentle warning at 200 % of the goal, and nothing is logged past 6,000 ml a day. You can undo your last 5 drinks.
- **Daily buddies:** reach your water goal to collect the day's buddy. The next one appears the following day.
- **Legendary buddies** unlock only with streaks of 7, 14, 21, 30, 45 and 60 days. They need Pro, but streaks from before an upgrade still count.
- **Buddies are never taken away**, even if you undo a drink, lose a streak or stop paying for Pro.
- **Reminders** are skipped outside active hours, on quiet days, after the water goal (or that meal) is done, within one interval of your last drink, and if they're more than 100 minutes late. The streak saver comes only if the water goal isn't reached.
- **Discipline score** (last 7 days): 40 % logging, 30 % main meals logged within 90 minutes of their set times, and 30 % streak. Anything you could still do today doesn't count as missed.
- **Points:** 10 per drink (up to 12) + 25 per meal (up to 6), doubled on streak days, over the last 7 days.
- **Goals:** water is 35 ml per kg, plus extra for activity and heat. Calories use the Mifflin–St Jeor formula.
- **Kid mode** (under 14): water goals based on age, and no calories anywhere.

### Free and Pro

| | Free | Pro |
|---|---|---|
| Buddies | The first 20 | All 60, including Legendary |
| Fill themes | Buddy | Buddy, Tree and Body |
| Reminders | Standard intervals | Custom intervals too |
| Discipline score | No | Yes |

Everything else is free. To try Pro, turn on **Settings → Testing → Mizu Pro**. That switch works only in debug builds, so a release build can't give Pro away by accident. To add real payments, follow the `TODO(billing)` steps in [`EntitlementRepository.kt`](app/src/main/java/com/devinetech/mizu/billing/EntitlementRepository.kt).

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
| 21 | Chai | Teacup dragon | Rare | Pro |
| 22 | Mango | Orchard parrot | Common | Pro |
| 23 | Ollie | River otter | Common | Pro |
| 24 | Pixel | 8-bit ghost | Rare | Pro |
| 25 | Sprout | Seedling knight | Common | Pro |
| 26 | Nimbus | Rain wizard | Rare | Pro |
| 27 | Forge | Armoured inventor | Epic | Pro |
| 28 | Inspector Ink | Hooded detective | Epic | Pro |
| 29 | Raiko | Thunder drummer | Epic | Pro |
| 30 | Kero | Ninja frog | Rare | Pro |
| 31 | Ponpoko | Trickster tanuki | Common | Pro |
| 32 | Yuki | Snow fox spirit | Epic | Pro |
| 33 | Kinmaru | Lucky koi | Rare | Pro |
| 34 | Daru | Never-give-up daruma | Common | Pro |
| 35 | Mecha-Kenji | Robot samurai | Legendary | 21-day streak (Pro) |
| 36 | Astro | Astronaut pup | Rare | Pro |
| 37 | Glorp | Friendly alien | Common | Pro |
| 38 | Tsuki | Moon rabbit | Rare | Pro |
| 39 | Sol | Sun lion | Epic | Pro |
| 40 | Ember | Dragon whelp | Epic | Pro |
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

### Change a buddy's art

Replace `app/src/main/res/drawable/char_<id>.xml` with your own VectorDrawable. You don't need to change any code. The app uses the same file for the silhouette and the fill mask.

- Use a **100 × 120 viewport**. Keep everything inside it, including outlines. Solid, fully opaque shapes make the cleanest mask.
- **Style:** a big head and small body, 2.5–3 unit outlines in a darker shade of each part's colour, two-tone shading lit from the top left, big eyes with one highlight each, and rounded shapes.
- **Expressions (optional):** put each face in a group with one of these names: `eyes`, `eyes_closed`, `eyes_happy`, `mouth`, `mouth_happy`. Set `android:scaleX="0" android:scaleY="0"` on the closed and happy groups. The app shows them when needed, and everything else shows only the normal face. Without these groups, the face just doesn't change.

### Add a buddy

1. Add `app/src/main/res/drawable/char_<id>.xml`. Use lowercase letters, numbers and underscores in the id.
2. Add one line to the list in [`Buddies.kt`](app/src/main/java/com/devinetech/mizu/data/Buddies.kt). **Never change an id after it ships**, because it's saved in users' data.
3. To add a daily buddy, put the line at the end of the list: anything placed in the first 20 changes which buddies are free. For a Legendary buddy, also set `streakDays`.
4. Update the number of buddies and streak milestones in `UnlockTest`, and the table above.

### Drawing with the art tools

The current art was drawn with a small Python kit in `tools/art` (Python 3, nothing to install):
```
python tools/art/build.py preview preview.html          # every buddy on one page
python tools/art/build.py preview preview.html --happy  # or --silhouette
python tools/art/build.py check                         # finds art that doesn't fit the box
python tools/art/build.py export mochi                  # writes char_mochi.xml
python tools/art/build.py icons                         # launcher icon and splash
```
`export` **overwrites** the files you name, and `export --all` overwrites all 60. Don't use it on a buddy you've replaced by hand.

## Your data

Everything is saved as one JSON file in DataStore (`AppData` in `data/Models.kt`). Every new field has a default value, so data from older versions keeps loading. If a save ever can't be read, the app keeps a copy instead of overwriting it. The tests load a save in the version 1 format on every build.

## Credits

[Fredoka](https://fonts.google.com/specimen/Fredoka) and [Nunito](https://fonts.google.com/specimen/Nunito) are used under the SIL Open Font License (see [`licenses/`](licenses)).

Before you change the code, read [`CLAUDE.md`](CLAUDE.md) for the project's structure and rules.
