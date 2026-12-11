# Mizu (水): water + meal tracker

Drink water, log meals and collect 60 original buddies. Mizu is a native Android app built with **Kotlin + Jetpack Compose**. As a guest, everything stays on the phone. A free account (18+) backs it up with Firebase, so it comes back on any phone. There are no ads.

## Build and install

There's nothing to set up on your laptop. **GitHub Actions builds the app on every push**, on any branch ([workflow](.github/workflows/build-apk.yml)). It runs the unit tests first, and a separate job tests the security rules. Check that both jobs pass. Each successful build becomes a [release](https://github.com/aspatil0/MIZU/releases) with:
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
| **Reminders:** water, meals and a 20:00 streak saver, with **+250 ml** and **+ Meal** buttons. Playful lines in English, Hinglish, Hindi or Marathi (Reminders › Reminder language), 60+ each. The Hindi and Marathi lines are drafts marked `REVIEW` for a native speaker | `notifications/`, `data/Reminders.kt`, `res/values/strings.xml`, `res/values/reminders_*.xml` |
| **Did you know?** 120 facts: one a day on Home, and some in reminders | `data/Facts.kt`, `ui/components/FactCard.kt` |
| **Discipline score** with a 7-day trend | `data/Discipline.kt`, `ui/components/DisciplineCard.kt` |
| **Welcome guide:** four pages for new users, which can be skipped, then the Welcome screen: create an account, log in or continue as a guest. Reopen it from Settings, Profile or the menu | `data/Welcome.kt`, `ui/screens/WelcomeScreen.kt` |
| **Home:** the day's buddy filling with water and the water meter on top, then Water (Mizu's mood and quick add), Today's meals (with a **Food menu**), Your streak and a fact | `ui/screens/HomeScreen.kt`, `HomeSheets.kt`, `data/HomeText.kt` |
| **Mizu's moods:** overjoyed, happy, fine, grumpy, thirsty, drying, faded or evaporated, worked out from the water log the moment anything is logged. Shown on Home, in notifications and on the widget. A drink after days away is a **comeback**. Settings › Mizu's moods can hide the sad ones. The faces are stand-ins made from the logo until `mizu_mood_<mood>.webp` art is added | `data/Mood.kt`, `ui/components/MoodAvatar.kt` |
| **Home-screen widget:** 2 × 2 (Mizu and today's %) and 4 × 2 (with ml, the streak and **+250 ml**) | `widget/MizuWidget.kt`, `data/Widget.kt` |
| **Island:** the streak as a place, painted, full screen, with pinch-zoom (1× to 1.8×) and double-tap to reset. Four painted stages by best streak (the first at 0, then 7, 14 and 30 days, and a rainbow at 60), each wet and dry: the painting fades from wet to dry as the water drains. Miss days and the crew sails away on a raft (leaving a message in a bottle); come back and the crew comes home, one buddy a goal day. The island never shrinks. Choose a crew of 5 (6 from a 21-day best streak); they wander on walkable spots (`data/IslandSpots.kt`). Gentle mode keeps the crew home. Stories in `assets/story/island_en.json` | `data/IslandState.kt`, `data/IslandSpots.kt`, `ui/island/`, `notifications/IslandNotices.kt`, `tools/brand/make_island_scenes.py` |
| **Badges:** 55 badges in 12 categories and 4 tiers (Bronze, Silver, Gold, Legendary), all worked out from saved data and never taken away. None rewards drinking past the limits, and none is about weight. A new badge opens a full-screen unlock screen (up to 3 in a row, then one summary) with **Share** (a 1080 × 1920 card through the share sheet) and **Download** (to Pictures/Mizu). The card shows the badge and, if the switch is on, the first name only (off by default under 18). Gallery under Goals › Badges. Silver and up make the Living icon celebrate for a day; a badge earned while the app is closed gets a notification. Existing users get their badges silently, with one summary screen. Custom art: `res/drawable-nodpi/badge_<id>.webp` replaces the drawn medallion | `data/Badges.kt`, `ui/badges/`, `ui/components/BadgeArt.kt` |
| **App icons:** Classic, Sparkle (7-day streak) and Golden (Legend) in Settings › App icon, and an optional mood icon that turns worried in the evening while the streak is at risk | `data/AppIcons.kt`, `icons/AppIconSwitcher.kt` |
| **Living icon:** the launcher icon follows the day (waking up, joyful or tired at midday, blooming or wilting in the evening) and celebrates each new badge for a day. The same pictures are on Home, in notifications and on the widget. On by default in test builds; choosing Sparkle or Golden turns it off | `data/LivingIcon.kt`, `icons/`, `tools/brand/make_living_icons.py` |
| **Meals:** a four-part bento box, and 178 Indian quick-add foods by region, with home portions (katori, plate, piece, roti, ladle, glass) and search that understands Hindi and Marathi spellings. **Build a thali** logs dal, rice, roti, sabzi, salad, curd and a sweet as one meal. Calories and protein are approximate | `data/Foods.kt`, `ui/screens/MealsScreen.kt` |
| **Light and dark looks:** light by default. Change it in Settings › Look | `ui/theme/Theme.kt` |
| **App language:** English, Hindi or Marathi, or the phone's language, in Settings › App language. Screens are being translated a few at a time, and the Hindi and Marathi text is a draft marked `REVIEW` | `data/Language.kt`, `res/values-hi`, `res/values-mr` |
| **Goals:** your streak, ranks (Recruit to Legend) and badges. **History**, and the **Dojo**, a real weekly leaderboard for account users | `ui/screens/` |
| **Accounts:** sign up, log in, reset or change the password, back up and restore, log out and delete the account. **Guest mode** needs none of this | `cloud/`, `data/AccountRules.kt`, `data/Guest.kt`, `data/Sync.kt` |
| **Mizu Premium:** one lifetime purchase on Google Play (`mizu_lifetime`), which unlocks everything | `billing/`, `data/Purchases.kt`, `data/PremiumRules.kt`, `ui/screens/PaywallScreen.kt` |

### Rules

- **Streak day:** reach your water goal. Meals don't affect the streak. It goes up as soon as you reach the goal. Until then it shows yesterday's streak, and it drops to 0 only after a whole missed day.
- **Goal changes:** once you reach today's goal, the day stays done. If you change your goals after that, the new water goal starts tomorrow.
- **Water limits** (all in `data/Water.kt`): taps within 700 ms of the last add are ignored. More than 1,500 ml in 10 minutes needs a "Did you really drink this?". There's a gentle warning at 200 % of the goal, and nothing is logged past 6,000 ml a day. You can undo your last 5 drinks.
- **Drinks** (all in `data/Drinks.kt`): only the water in a drink counts towards the goal: water 100 %, jaljeera 97 %, coconut water 96 %, juice and chaas 93 %, nimbu pani 92 %, milk 91 %, tea and coffee with milk and sugar 90 %, kokum sharbat 90 %, kulhad chai 89 %, cutting chai, filter coffee and aam panna 88 %, sol kadhi 87 %, sugarcane juice 83 %, and sweet lassi 80 %. Juice, milk, coconut water, chaas (as buttermilk), nimbu pani (as lemonade) and sugarcane juice use [USDA FoodData Central](https://fdc.nal.usda.gov/) figures, converted from weight to volume. The others are estimates, because they depend on the recipe. Each drink has its own sizes, such as a cutting glass, kulhad, steel tumbler or katori. Sweet drinks show a kind note: "Sweet drink 🍬. Water is still Mizu's favourite." The daily cap and the 10-minute check count the whole drink, while the 200 % warning counts only its water. Changing a percentage never changes drinks that are already logged.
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

**How buying works:** Mizu sells one Google Play product, **`mizu_lifetime`**: a one-time ("managed") product that unlocks Legend, everything. Create it in Play Console under **Monetize › Products › In-app products**, with that exact ID. The app shows Google Play's own price. The purchase is never consumed, so it stays owned for good. Only a PURCHASED payment unlocks (never PENDING), and every purchase is acknowledged (again on the next start if that failed: Google refunds one left unacknowledged for three days). On every start, after logging in and under **Restore purchases**, the app asks Google Play what's owned. A refunded purchase ends Premium, unless a code or another purchase still gives it. With an account, the package syncs to `users/{uid}`, so a new phone unlocks after login, even with another Play account. Test it with [`docs/BILLING_TEST.md`](docs/BILLING_TEST.md).

**Free and Premium:** free has water and meal tracking, reminders, the streak, ranks, badges, Day and Week stats, cloud backup, avatars and buddies 1 to 20, Mori with one land, and the small widget. Premium adds all 60 avatars and buddies, all themes, Month and All-time stats, every Mori land and tree (bought with coins), every widget and icon, streak freezes, and the Legend frame on the profile and leaderboard.

**Promo codes:** create one-time codes for `mizu_lifetime` in Play Console (**Monetize › Promotions**). People redeem them in the Play Store, or under **Premium and purchases › Redeem a promo code**, which opens Google Play's redeem page with the code filled in. Mizu checks Google Play on every resume, so the unlock arrives as soon as Mizu is back on screen.

**Codes:** packages people already unlocked with a code are kept for good, but the app no longer offers codes. `UnlockCodes.kt` (SHA-256 hashes only) and the code screens stay in the code for now. **Never put a real code in this repository.** A test checks for that.

**Know the limits:** there's no server on the Spark plan to check purchases with Google, so the app writes the package to `users/{uid}` itself, and someone technical could give themselves one. A server of your own, or Cloud Functions (Blaze), checking purchase tokens with the Google Play Developer API, would stop that.

## Meet Mizu

Mizu is a cheerful explorer kid with **hair made of water**, gold goggles, a red scarf and a white
jacket with a blue wave pattern. Wherever Mizu goes, a big glossy **water drop companion** comes
along, and it fills up as you drink. Mizu is easy-going and a little dramatic: happy and bouncy
when you keep up, grumpy when you forget for hours, and "drying up" when your streak is at risk,
but never anything worse. One glass brings the colour straight back.

The official picture is `tools/brand/mizu_logo_source.png`. `tools/brand/make_icons.py` turns it
into the launcher icon, the splash, the store icon and feature graphic (see `tools/brand/README.md`).
Mizu's crew card still uses the older droplet drawing until a picture of the new Mizu with a
transparent background is added as `char_mizu`.

**Story outline.** Mizu grew up beside a waterfall and set off to explore with nothing but goggles,
a scarf and a drop of water that never runs dry, as long as someone keeps drinking. Every day a new
buddy joins the journey when you reach your water goal, and together the crew keeps every
traveller they meet from going thirsty.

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
python tools/brand/make_icons.py                        # launcher icon, splash and store art, from the logo
```
`export` **overwrites** the files you name, and `export --all` overwrites all 60. Don't use it on a buddy you've replaced by hand.

## Guests and accounts

**Guest:** Welcome → "Continue as guest" → a warning that the data is only on this phone → profile → Home. Guests never contact Firebase, so they use none of its free limits. They can't use the leaderboard, buy packages or enter codes. The app suggests an account at most twice, and never to anyone under 18.

**Create an account:** Welcome → name, email, password and Privacy Policy → body details → goals → Home. Nothing is sent until the last step, after the age has been checked, and anyone under 18 is offered guest mode. If the connection drops, sign-up continues where it stopped, so nobody opens the app with an account but no profile.

**Guest to account:** "Back up my progress" creates an account, or logs in to one you already have. Everything is uploaded first, and the app switches only once it's all in the cloud. If the account already has progress, the two are joined.

**Log in:** downloads the profile, progress and every day, and joins them with anything already on the phone. **Log out** uploads what's left, then clears the phone. **Delete my account** asks for the password, deletes the cloud data, then the login, then the phone's copy.

**Syncing:**
- Every change is saved on the phone first, so everything works offline. Changes are uploaded 10 seconds after the last one, when the goal is reached, when the app goes to the background, and when the internet comes back.
- Drinks and meals are matched by id, so nothing is lost or repeated when two phones are used. Anything removed stays removed. For the profile and settings, the newest change wins.
- Each uploaded day takes about three reads and one write, including the rules' own check. Progress such as streaks, badges or settings takes one more of each, and a leaderboard update about two more reads and one write. Each leaderboard download takes up to 20 reads. Someone who logs at many different times can use more than 10 writes or 50 reads a day. Check **Firebase → Firestore → Usage** as Mizu grows: the free plan has daily limits, and syncing waits if they're reached.

> **Get legal advice before you allow accounts for anyone under 18.** Children's data has stricter rules in India (the DPDP Act) and many other countries. This includes checking with a parent. Until then, keep the 18+ limit in both the app and `firestore.rules`. The age is only what people enter, so it isn't proof.

**Test it on a real phone** with the steps in [`docs/testing.md`](docs/testing.md). The automatic tests never use the real Firebase project.

## Firebase setup

Mizu uses the free **Spark plan**: Authentication (email and password), Cloud Firestore and Crashlytics. Without `app/google-services.json`, the app still builds and works for guests, and accounts say "Cloud not configured". That file isn't a secret. It's in every APK, and the security rules protect the data. **Never add a service-account key to this repository.**

1. Create a Firebase project on the Spark plan. Add an Android app with the package name `com.devinetech.mizu`, and put its `google-services.json` in `app/`.
2. In **Authentication**, turn on only **Email/Password**. In its settings, check that **email enumeration protection** is on, so nobody can find out which emails have accounts.
3. Create a **Firestore** database in **production mode**. **Never use test mode,** because it lets anyone read everyone's data.
4. **Publish the rules:** go to **Firestore → Rules**, replace everything with [`firestore.rules`](firestore.rules), and choose **Publish**. Do this again whenever that file changes.
5. **Create the leaderboard index:** go to **Firestore → Indexes → Composite** and create an index. Use the collection `leaderboard`, with `weekId` **Ascending** then `weeklyPoints` **Descending**, and the query scope **Collection**. Wait until it's **Enabled**. The same settings are in [`firestore.indexes.json`](firestore.indexes.json).
6. Open **Crashlytics** and turn it on.

| Path | What's there | Who can use it |
|---|---|---|
| `users/{uid}` | Profile, settings, package, streaks, badges and buddies | Only its owner, and only if the profile is 18+ |
| `users/{uid}/days/{date}` | A day's drinks and meals | Only its owner |
| `leaderboard/{uid}` | Nickname, rank, streak, weekly points and week | Anyone logged in can read up to 20 at a time. Only the owner can change it |

**Test the rules** on a local emulator. It uses a made-up project, never the real one. You need Node.js 22 and Java 21:
```
cd tools/rules
npm ci --ignore-scripts
npm test
```

**Know the limits:** users can edit their own cloud data. Someone technical could give themselves a package, or up to 2,000 leaderboard points. Only a trusted server can stop that (see `EntitlementRepository.kt`).

### When someone asks you to delete their account

Google Play requires a way to ask without the app, and the [privacy page](docs/privacy.html) promises to do it within 30 days.

1. Check that the request really is from the account's owner: email the address on the account and wait for a reply. **Never ask for their password.**
2. In **Firebase → Authentication**, find the email. Copy the **User UID**, then **disable** the account.
3. In **Firestore**, delete `users/<UID>`. Check that its `days` collection is gone too, because Firestore can keep a subcollection after its parent is deleted. Then delete `leaderboard/<UID>`.
4. Back in **Authentication**, delete the account.
5. Reply to say it's done. Then delete the messages, including any copy in **Web3Forms**. It can keep messages for up to three years, so set the shortest time it allows.

## Publishing on Google Play

Checked on 1 December 2026. Google changes these rules, so check each one again before you publish.

### Before you publish

- [ ] **Update to Android 16 (API 36).** Mizu targets 35, but [since 31 August 2026](https://support.google.com/googleplay/android-developer/answer/11926878), new apps and updates must target 36. Test it on a real phone afterwards.
- [ ] **Check your account type.** Google says ["health apps, such as medical apps and human subjects research apps"](https://support.google.com/googleplay/android-developer/answer/13634885) need an **organisation** account. That page doesn't say whether this includes water and meal trackers, so ask Play Console support. Changing this later can be slow.
- [ ] **Plan for testing.** Personal accounts created after 13 November 2023 need a [closed test](https://support.google.com/googleplay/android-developer/answer/14151465) with at least **12 testers for 14 days in a row**.
- [ ] **Create a private signing key** and build an app bundle (`bundleRelease`). Never use the test key. Google Play's version will be signed differently, so people with a test APK must uninstall it first. **This deletes guest data**, so they need to create an account and wait for "All progress saved ✓" before they uninstall.
- [ ] **Create the `mizu_lifetime` product** (one-time, managed) and set its price, then go through [`docs/BILLING_TEST.md`](docs/BILLING_TEST.md) with license testers. Buying needs the app to be uploaded to a testing track first.
- [ ] **Upload the privacy policy.** Put [`docs/privacy.html`](docs/privacy.html) on the website as `privacy.html`. Check it's true for you, especially the 30-day promise, who can see the data and how you handle messages. A lawyer should check it too.
- [ ] **Choose the target audience carefully.** Accounts are 18+, but guests can be as young as 5 and there's a kid mode. Choosing any age group under 13 brings in Google's Families rules. Get advice before choosing any group under 18. Cute characters can appeal to children, so Google may still ask about this.
- [ ] **Fill in the Health apps declaration.** [Nutrition and Weight Management](https://support.google.com/googleplay/android-developer/answer/14738291) fits best. Activity and Fitness may apply too, because it includes measuring weight.
- [ ] **Add the health wording to the store description:**

  > Mizu's goals are general estimates. Mizu is not a medical device and does not diagnose, treat, cure, or prevent any medical condition. Please ask a doctor or another healthcare professional for medical advice, diagnosis or treatment.

### Data safety cheat sheet

These answers are for this version of the app. You're responsible for what you submit, so compare them with Google's [Data safety guide](https://support.google.com/googleplay/android-developer/answer/10787469) and Firebase's [data guide](https://firebase.google.com/docs/android/play-data-disclosure). Update them if the app or its libraries change.

| Question | Answer |
|---|---|
| Does the app collect or share any of the listed types of data? | **Yes** |
| Is all collected data encrypted in transit? | **Yes** |
| How can people create an account? | **Username and password** (an email address and password) |
| Link to the privacy policy | `https://mizuprivacy.netlify.app/` |
| Link for deleting an account | `https://mizudeleteacc.netlify.app/` |
| Can people ask to delete some data without deleting their account? | **No** (this question is optional) |

Sharing a badge card doesn't need an answer: it's a picture made on the phone and sent only where the person
chooses in Android's share sheet (a user-initiated transfer), and Mizu itself never receives it.

Choose these types. For **all of them**, choose **Collected**, not **Shared**, **not** processed ephemerally, and **Required**:

| Type | What it is in Mizu | Purposes |
|---|---|---|
| Personal info: **Name** | Name and leaderboard nickname | App functionality, Account management |
| Personal info: **Email address** | Login email | App functionality, Account management |
| Personal info: **User IDs** | Firebase account ID | App functionality, Account management |
| Personal info: **Other info** | Age and sex | App functionality, Account management |
| Financial info: **Purchase history** | Which package is unlocked, and for a Google Play purchase a hash of its token with when it was confirmed or refunded (no payment details; Google Play handles the payment) | App functionality |
| Health and fitness: **Health info** | Height, weight, goals, drinks, meals, calories and protein | App functionality |
| Health and fitness: **Fitness info** | Activity level | App functionality |
| App activity: **App interactions** | When the app was opened (from Crashlytics) | Analytics |
| App activity: **Other actions** | Streaks, points, rank, badges, buddies, Pro crew progress, Pro forest choices, coins and settings | App functionality |
| App activity: **Other user-generated content** | The island's name and Pro forest plot names, if someone types them | App functionality |
| App info and performance: **Crash logs** | Crash reports | Analytics |
| App info and performance: **Diagnostics** | App state, device information and network type (from Firebase) | Analytics |
| Device or other IDs: **Device or other IDs** | Firebase and Crashlytics installation IDs, and the IP addresses Firebase uses to protect logins | App functionality, Analytics, Fraud prevention, security, and compliance |

- **Why "Collected":** anything sent off the phone counts, even if it only goes to Firebase. Guest data isn't sent, so it doesn't count.
- **Why not "Shared":** Firebase processes data for you, so it's a service provider. People choose to join the leaderboard after seeing what's public. Google doesn't say exactly how this applies to leaderboards, so check this answer.
- **Why "Required":** guests don't send this data, but account users can't turn off most of it. "Optional" can't be used for data that any user has to provide, so this is the safer choice.
- **Types to leave out:** location, contacts, photos, files, messages and advertising IDs. Mizu doesn't collect these. Firebase uses IP addresses for security, and Mizu never uses them to find anyone's location. There are no ads, and Google Analytics isn't included.

## Saved data

Everything is saved on the phone as one JSON file in DataStore (`AppData` in `data/Models.kt`). Every new field has a default value, so data from older versions keeps loading. If a save ever can't be read, the app keeps a copy instead of overwriting it. The tests load a save in the version 1 format on every build.

## Credits

[Fredoka](https://fonts.google.com/specimen/Fredoka) and [Nunito](https://fonts.google.com/specimen/Nunito) are used under the SIL Open Font License (see [`licenses/`](licenses)).

Before you change the code, read [`CLAUDE.md`](CLAUDE.md) for the project's structure and rules.
