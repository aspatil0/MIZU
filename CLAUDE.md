# Mizu (水): working notes

Native Android water + meal tracker. Kotlin + Jetpack Compose, one Gradle module (`app`),
package `com.devinetech.mizu`. minSdk 26, compileSdk/targetSdk 35. Light theme by default, with a dark option.

## Rules (always follow)

1. **There is no Android Studio or usable Android SDK on the dev laptop.** The only build check is
   GitHub Actions (`.github/workflows/build-apk.yml`), which runs the JVM tests, renders the
   screens and builds the APKs on every push, on any branch.
2. **After each piece of work:** commit with a clear message, `git push`, wait for the run to finish,
   and fix it if it's red. Never start the next piece of work on a red build.
   - With `gh`: `gh run watch`, `gh run view --log-failed`.
   - Without `gh` (the repo is public):
     `curl -s "https://api.github.com/repos/aspatil0/MIZU/actions/runs?branch=<branch>&per_page=1"`,
     then `/check-runs/<job id>/annotations`. `.github/scripts/annotate.sh` publishes Kotlin, resource
     and test errors there. The unauthenticated limit is 60 requests an hour, so poll gently.
3. **Never break saved user data.** `AppData` is one JSON document in DataStore.
   - New fields always get a default value. Never rename or remove a field or an enum constant, and
     never change a field's type.
   - Keep `ignoreUnknownKeys`, `encodeDefaults` and `coerceInputValues` on in `MizuJson`.
   - Never change the DataStore name (`mizu`) or key (`app_data`), or a buddy's `id`.
   - `SavedDataTest` loads a save in the v1.0 format. Add cases to it, but never edit that string.
4. **Local first, and the cloud only for accounts.** Every change is saved on the phone first, and
   everything works offline.
   - **Guests never contact Firebase:** no reads, writes, sign-ins or crash reports. Firebase doesn't
     start with the app, so call `CloudSetup.start` first. Use Firebase classes only in `cloud/`.
   - Stay on the free **Spark plan**. Don't use Cloud Functions, phone sign-in, scheduled backups or
     anything else that needs Blaze. No analytics or ads.
   - Never lose data when syncing, restoring or upgrading a guest: merge entries by id.
   - Without `google-services.json`, the app must still build and run ("Cloud not configured").
   - Tests use a fake cloud, and never the real project.
   - **Accounts are 18+ only.** Send nothing to the cloud until the age has been checked.
   - **Never save a password,** not even with `rememberSaveable`: use `remember`.
   - Never open the app in account mode before the profile is in the cloud. Use a transaction for
     anything that must be confirmed. Normal offline writes wait in a queue and never report a failure.
   - Read from the server (`Source.SERVER`) before deciding that something doesn't exist.
   - Never reveal whether an email has an account, except at sign-up. Delete data first and the login
     last, and upload nothing while `deletingAccount` is on.
   - The Firestore format works like saved data: only add fields, and never rename, remove or change one.
5. **Original art only.** No copyrighted or trademarked characters, or close lookalikes. Sharing an
   archetype is fine; sharing a recognisable look, colour scheme or name is not.
6. **Tone:** playful and kind. Never shame anyone about body or weight, and make no medical claims.
   Kid mode (age under 14) never shows calories.
7. **Never commit secrets.** The repo is public. The one exception, at the owner's request, is
   `app/mizu-debug.keystore`: a test key that signs every build. `app/google-services.json` isn't a
   secret: every APK contains it, and `firestore.rules` protects the data. Never commit a
   service-account key.
8. **Every APK must install over the previous one.** Never replace `mizu-debug.keystore`, change the
   `applicationId`, or lower the `versionCode` (it comes from the CI run number).
   `.github/scripts/check-signature.sh` fails the build if the key changes. Never use this key for a
   Google Play release.

## Architecture

| Layer | Where | Notes |
|---|---|---|
| Saved model | `data/Models.kt` | `AppData` is the root. Everything serializable lives here. |
| Rules | `data/Logic.kt`, `Streaks.kt`, `Water.kt`, `Actions.kt`, `Reminders.kt`, `Discipline.kt`, `PremiumRules.kt` | Pure functions on `AppData` / `DayLog`, with no Android classes (`Buddies.kt` only refers to `R.drawable`). Text they return is a `Txt` (a string resource and its values), so screens can translate it. Tests read it with `Txt.en()`. |
| Content | `data/Buddies.kt`, `data/Drinks.kt`, `data/Facts.kt`, `data/Badges.kt`, `res/values/strings.xml` | The buddy list, the drinks (water content and sizes), the facts, the badges and the reminder lines. |
| Storage | `data/MizuRepository.kt` | The only class that touches DataStore. `update {}` is atomic, notes what has to be uploaded, and keeps a copy of any save it can't read. |
| State | `ui/MizuViewModel.kt` | Exposes `StateFlow<AppData?>` (`null` = still loading). Screens call its methods and never write to storage themselves. |
| Shell | `ui/MizuApp.kt` | Splash, then the welcome guide, profile setup or the main app, as `AppData.startStep` says (four tabs, the + button, the menu, and a stack of `Page`s on top), plus the reminder intro, paywall and celebrations. |
| Screens | `ui/screens/*` | Take `AppData` and callbacks. |
| Fill engine | `ui/fill/*` | `LiquidSim` (physics) and `FillState` (frames, splashes, milestones) are shared by every theme. `LiquidFill` and `TreeFill` draw, and `ThemedFill` picks one. |
| Buddy art | `res/drawable/buddy_*.xml`, `res/drawable-nodpi/char_*`, `ui/characters/*` | `BuddyVectors` switches expressions by showing named groups. `BuddyImages` uses a picture instead if there is one. `tools/art` draws the vectors and converts pictures. |
| Reminders | `notifications/*` | `ReminderScheduler` (WorkManager), `Notifier`, and receivers for "+250 ml" and restarts. |
| Cloud | `cloud/*`, `data/AccountRules.kt`, `data/Sync.kt` | `SyncEngine` uploads changes, and `SyncWorker` does it when the app is closed. `Sync.kt` joins copies. |
| Accounts | `cloud/*`, `data/AccountRules.kt` | `Cloud` is the interface, `FirebaseCloud` uses Firebase, and tests use `FakeCloud`. `AccountManager` runs sign-up, login, logout and deletion in a safe order, `CloudMapping` sets the Firestore format, and `CloudSetup` starts Firebase only when an account needs it. |
| Premium | `billing/*`, `data/Purchases.kt`, `data/PremiumRules.kt` | `PlayEntitlementRepository` (Google Play Billing, through `PlayStore`; tests use a fake) saves `AppData.premium`, worked out from `premiumGrants`. Rules read only `premium`. Codes are no longer offered (`CodeEntitlementRepository` stays for old packages and tests). |
| Shared UI | `ui/components/*`, `ui/theme/*` | Use `MizuColors`, `Space`, `MizuShapes`, `GlassSurface` / `MizuCard` and `HeadingFont`. Don't hard-code new base colours, gaps or card corners. |

`firestore.rules` is the security rules, and `firestore.indexes.json` is the index for the leaderboard.
`tools/rules` tests the rules on Firebase's local emulator, with a made-up project (`demo-mizu`). That's a
separate CI job, so check that both jobs pass. `RulesMatchAppTest` checks that the app and rules agree.

## Conventions

- **A day is done when `DayLog.isDone` says so** (its water goal was reached), and `Streaks.kt` is the
  only place streaks are worked out. Never write another version of either check.
- Users add water through `tryLogWater`, inside `repo.update`. All limits live in `WaterLimits`.
- **Welcome guide:** nothing people try in it is saved. Never add made-up reviews or user numbers, health
  claims, trials, countdowns or prices. It comes before we know the user's age, so no calories or buying.
- **Intro** (`ui/intro/IntroScreen.kt`, `data/Intro.kt`, `strings_intro.xml`): the four pages before sign-up,
  shown by `GuideScreen`. Its colours are its own (Pro's sky, page 2's painted cover, then Playful's or
  Pro's after page 2's pick), and its art is `intro_<name>` from `tools/art/intro` (`convert_images.py`).
  Page 2's cover (`intro_choose`) is the middle of the owner's design with no words in it: every word
  on the page is real text. Page 3's facts each name a public
  source and make no claim; `IntroTest` checks the words. Page 2's pick lives only in memory
  (`MizuViewModel.introStyle`) and starts the sign-up's look step on it.
- **Guest mode** (`data/Guest.kt`): always show `guestWarning` before it starts. Suggest an account only
  if `canCreateAccount` is true, never to anyone under 18, and show each `Nudge` at most once. Check
  `hasAccount` before the leaderboard, buying a package or entering a code.
- **Sync:**
  - Upload only through `SyncEngine`. It joins the phone's copy with the cloud's in one transaction, and
    never replaces it. Don't use Firestore's offline queue: it can overwrite another phone's entries.
  - Use `repo.updateSynced` only for data that's already in the cloud. Use `repo.update` for everything else.
  - Anything that removes an entry must add its id to `DayLog.removed`, or a merge will bring it back.
  - To back up a new field in users/{uid}, add it to `stateParts`, `toCloudState` and `mergedWithCloud`.
    New `DayLog` fields are included automatically, but `mergedWith` must join them.
  - Logging out and deleting an account run inside `SyncEngine.exclusive`. Never call `sync` inside it.
  - Syncing and publishing must check that users/{uid} exists, so a phone that's still logged in can't bring back
    a deleted account. Only `createProfile` may create it.
  - Never replace a cloud copy that can't be read or is in a newer format.
- **Existing users** (a profile with `AppMode.NONE`) choose on `BackUpPromptScreen` before Home opens, and
  keep everything whatever they choose. Pop-ups and celebrations wait for Home (`home` in `MizuApp`).
- If a login stops working, only log in again to the same uid, and never replace what's on the phone.
- **Leaderboard** (`data/Leaderboard.kt`): people pick nicknames and never type them. The words and
  `MAX_WEEKLY_POINTS` must match `firestore.rules`. Share only the five fields in `BoardEntry.toCloud`.
  Change entries only through `publishEntry`, which checks that the user isn't hidden. Hide or show
  people only with `withHidden`, so that an entry from another phone is deleted too.
- **Security rules:** the owner publishes them by hand, so remind them after every change to
  `firestore.rules`, and never change the real project yourself. Add a test to `tools/rules/rules.test.js`
  for everything that's newly allowed or refused. Older versions of the app must keep working. A rule for
  `users/{uid}/{document=**}` would also match `users/{uid}` and skip its age check.
- **Privacy:** if what's stored, sent or shown publicly changes, or a library that collects data is
  added, update `docs/privacy.html` and its date, `CLOUD_NOTICE`, and the Data safety answers in
  README.md in the same commit. Remind the owner to upload the page and update Play Console.
  Never put the owner's email address in the repo. `HEALTH_NOTE` has Google Play's required wording.
- **Guest to account:** switch only when what's on the phone is exactly what was uploaded (`uploadAndSwitch`).
- Keep Android's own backup off (`allowBackup="false"` and `data_extraction_rules.xml`). Guests are told
  that their data stays on the phone.
- `buddyDates` and `badgeDates` are real dates, or 0 if unknown. Never make one up.
- **Drinks:** use `Drink.waterIn(ml)` for the water in a drink, and never work it out anywhere else.
  `waterPercent` is by volume and needs a source, or must be called an estimate. `WaterEntry.ml` is the
  whole drink (the daily cap and burst check use it), and `hydrationMl` is its water (the goal and the
  200 % warning use it). Never recalculate saved drinks. `ServingIcon` recolours `WATER` and `WATER_LIGHT` in the icons.
- Every change to today's log goes through `data/Actions.kt`, which also handles unlocks.
  Celebrations wait in `pendingReveals` until the app shows them. Never remove anything from
  `collected`.
- Package limits change what's *used* (`activeTheme`, `activeInterval`), never what's *saved*. Never
  show made-up prices. `proUnlocked` is the old test switch: keep the field, but don't use it.
- **Never write a real unlock code anywhere:** not in code, tests, docs or commit messages. Only
  SHA-256 hashes, in `UnlockCodes.kt`. `PremiumTest` uses made-up codes and checks for leaks.
- Every build unlocks packages the same way. Don't add a test unlock: the debug APK is public.
- **Google Play Billing:** one product, `mizu_lifetime` (never change the id), which unlocks `LIFETIME_PLAN`.
  Never consume it (`BillingTest` checks). Unlock only on PURCHASED, never PENDING; acknowledge every
  PURCHASED purchase and retry on the next check. Check with `queryPurchasesAsync` on every start, after login
  and on Restore purchases, and change nothing unless Google Play answered. A grant ends only on a phone whose
  Play account showed it (`playSeen`, never synced); a package from a code or another purchase stays.
  `premiumGrants` sync and are joined (`joinGrants`); never save a raw purchase token, only `purchaseKey`.
  Only Google Play's own formatted price is shown.
- **Free vs Premium** (`PremiumRules.kt` is the only place): free has water and meals, reminders (custom too),
  streak, ranks and the Discipline score, badges, Day and Week stats, cloud backup, buddies and legends 1 to 20,
  Mori with Home Meadow and neem, and the small widget. Premium adds the rest (`longStats`, `allMori`,
  `allWidgets`, `iconPacks`, `streakFreezes`, `legends`, `legendPerks`). Any code package counts as Premium and
  keeps its own buddy and theme sizes. Never take away what someone had: owned Mori items stay, and legends
  unlocked before the limit stay (`Drops.kept`). Legends earned past 20 wait, and Premium brings them in at once
  (only the newest is celebrated, `withLegendsReleased`). "Hayate is waiting" shows at most once a day.
- **Streak freezes** live in `Streaks.kt` (`frozenDays`): Premium only, one a week, a missed day between goal days,
  only from `freezeSince` (synced, earliest wins). A frozen day isn't a goal day (no coin, plant or legend).
- **Promo codes:** Mizu never checks a code; `promoRedeemUrl` opens Google Play's redeem page. Purchases are
  checked on every resume (`MizuViewModel.onResumed`), and a new one shows "Welcome, Legend." (`premiumWelcome`,
  phone only) before anything else.
- WorkManager can't repeat more often than every 15 minutes. Check the rules again when a worker
  runs, and queue the next fixed reminder before doing anything that could fail.
- Reminder lines: use only `{name}`, `{buddy}`, `{left}` and `{streak}`, and escape apostrophes as `\'`.
  Never put the same line in two lists. Each `ReminderVoice` has its own lines (English in `strings.xml`,
  the others in `reminders_<voice>.xml`, listed in `ReminderLines.kt`). Speak to the user without
  gendered verbs, and mark Hindi and Marathi lines `<!-- REVIEW -->` until a native speaker checks them.
- **Vectors are `buddy_<id>.xml` and pictures are `char_<id>.webp`.** They must never share a name:
  Android would choose between them by screen density, and the vector loader crashes on a picture.
  Draw buddies with `CharacterCanvas` or `rememberBuddyPainter(buddy)`, so both kinds work.
  `char_test_image.webp` is a sample in `src/debug` for the tests.
- `tools/art/build.py export` overwrites the XML files you name. Never use it on hand-made art.
- The splash icon (`splash_icon`: the app icon's empty drop, `ic_focus_fg_p0`, inside a 192 dp circle on
  288 dp) and `SplashOverlay` must show it at the same size and place.
- **The default app icon** is Pro's glass drop, the owner's design in `tools/brand/pro_icon_source.png`.
  `tools/brand/make_pro_icon.py` turns it into `drawable-nodpi/ic_pro_icon.webp` (the whole 108 dp
  layer, ring inside the safe zone), and `tools/brand/make_focus_icons.py` writes `ic_launcher` to use
  it, with `ic_focus_mono` as its themed icon. The progress icons, the splash and `ic_focus_*` are still
  Focus's option A vectors (`tools/brand/icons_mature/icon_A.svg`). `FocusScreenshotTest` draws the
  store icon and previews into `build/screens`, from where they're copied to `docs/store`. Change the
  scripts, never the XML or WebP.
- **The Mizu logo** is `tools/brand/mizu_logo_source.png`. `tools/brand/make_icons.py` makes the Mizu
  icon (`ic_launcher_mizu`), `mizu_scene` and Mizu store art (in `tools/brand/out`) from it. Change the
  script, never the WebPs by hand.
  Draw the logo with `MizuLogo`. `drawable-nodpi` holds only `char_<id>`, `crew_<id>`, `drop_<id>`, `fill_<name>`, `intro_<name>`, `mizu_mood_<mood>`, those
  logo files, the `living_*` files from `tools/brand/make_living_icons.py`, the `island_*` files, the
  `scene_*` page backdrops and any `badge_<id>` art (`tools/art/convert_images.py` checks the names), and `ic_pro_icon` (the app icon).
- **The Mizu Crew** (`data/CrewAvatars.kt`, `ui/focus/CrewArt.kt`): Pro's crystal avatars, one per buddy
  in the buddies' order, so they share its unlock. The originals are `tools/art/crew/crew_<id>.png`;
  `convert_images.py` makes `drawable-nodpi/crew_<id>.webp` from them (never edit the WebP). Draw them
  with `CrewFill`: without a picture it draws a frosted bust (never a vessel). Each picture is trimmed
  and centred on 1024 x 1024 with an 8 % margin. The build log lists missing pictures and warns about
  near-duplicates (dHash). `tools/art/crew/rejected` holds pictures taken out of the app. Every
  avatar is its own picture: never recolour or tint one to stand in for another. Never change an id.
- **Crew progress** (`data/CrewProgress.kt`): "collected on" reads `buddyDates`; `crewDays` (days active,
  counted once a day for the avatar Home fills) and `crewSeen` (no "New" dot) sync as `users/{uid}.crew`
  and are joined (higher count, union). `crewUnlock` is the only place a locked slot's unlock text is
  worked out, from Playful's rules. Tiles load 256 px pictures; the hero and showroom load bigger ones.
- **Today's fill** (`data/DailyFill.kt`): Pro's Today fills the avatar being collected once it has its
  picture; until then a different fill each day (`DailyFills.cycle`: crystal pictures, the extra
  `fill_<name>` pictures from `tools/art/crew/unused`, vessels, and shapes drawn in `ShapeFills.kt`).
  Display only: nothing is saved or collected.
- **Water facts** (`data/HydrationFacts.kt`): one a day on Pro's Today. Each says what its named source
  says, and none makes a health claim.
- **Calm Pro** (`ui/theme/FocusTheme.kt`): Pro sits on a full-screen gradient (light "Sky", dark "Deep
  Ocean", drawn by `mizuBackdrop`), cards are frosted glass with no borders, Inter is never heavier than
  Medium, and there's one water accent (no orange). Sheets and dialogs use `MizuColors.Sheet`, never the
  see-through `Card`. `CalmContrastTest` checks every text colour on the gradients and glass.
- **Mood check-in** (`data/Feelings.kt`): Pro only, off by default, once a day after the third drink.
  `AppData.feelings` and `feelingCheckIn` stay on the phone: never add them to the cloud copy or to `DayLog`.
- **The page backdrop** (`mizuBackdrop`) is a painted sky over water, or a moonlit sea in the dark theme,
  from `tools/brand/make_page_backdrops.py`. Change the script, never the WebPs. Text sits on it, so
  keep the day one washed light and the night one dark.
- **Colours:** use `MizuColors`, which follows the light or dark theme, and check both. Never copy one
  into a top-level `val`, or it won't change with the theme. Text needs a contrast of at least 4.5, so
  use `Link` and `AmberText` for coloured text. `Accent` and `Amber` are only for fills, icons and lines.
- **Shadows:** use `softShadow`, never `Modifier.shadow`. On tall screens, Android shadows leave a
  hard-edged strip under cards.
- The two halves of the splash are always the app icon's navy. Keep their colours the same.
- Put every rule in a pure function in `data/` so it can be unit tested.
- Use `AppData.today()` / `todayKey()`, never `LocalDate.now()`. Tests can shift the date (`dayOffset`); the app clears it on open (`withoutTestTools`).
- Read animation state in the draw or layer phase (`drawWithCache`, `graphicsLayer {}`), not in
  composition. Don't allocate in draw loops: reuse `Path`s, brushes and `FloatArray`s.
- Guard newer APIs with `Build.VERSION.SDK_INT` and provide a fallback down to API 26.
- Anything tappable or meaningful needs a TalkBack label. Decorative drawings have none.
- **Never put a text box in an `AlertDialog`.** It never settles in tests ("Compose did not get idle"),
  even before anyone types. Use a full page instead.
- Text sizes use `sp`, and layouts must survive a 1.3× font scale.
- Comments explain *why*. Keep user-facing text in plain, friendly English.
- **App language** (`data/Language.kt`, `ui/AppLanguages.kt`): Android stores the choice through AppCompat,
  so `MizuActivity` stays an `AppCompatActivity` with an AppCompat theme. Screens being translated use
  `stringResource`. Every string in `values-hi` and `values-mr` needs `<!-- REVIEW -->` until a native
  speaker checks it, and needs an English original. Hindi screens use आप, and Marathi ones तुम्ही. Numbers use 0 to 9 in every language: `MizuTheme` wraps
  screens in `LatinDigits`, so a phone set to Marathi doesn't mix ० to ९ into sentences.

## Moods, the widget and app icons

- **Mood** (`data/Mood.kt`): `moodFor` is the only place moods are worked out. Every drink counts.
  A reached goal always wins, then the saddest mood that applies. Dramatic but cute: drying, faded,
  evaporated, never dying or skulls. "Show sad moods" off means never below THIRSTY. A comeback
  (a drink while grey) shows once a day, and Mizu stays in colour for the rest of that day.
- Mood art is `res/drawable-nodpi/mizu_mood_<mood>.webp`, found by name (keep.xml keeps it). Until
  it exists, `MoodAvatar` makes stand-ins from the logo with `moodColours`.
- **Widget** (`widget/MizuWidget.kt`, Glance): it reads saved data only. Its +250 ml goes through
  `AddWaterReceiver.addWater`, so the usual limits apply. Refresh it with `MizuWidget.refresh`.
- **App icons:** one `activity-alias` per `AppIcon`, all opening `MizuActivity`. The classic alias is
  called `.MainActivity` (the activity's old name) so home-screen icons survive updates; it shows the
  default (Focus) icon, and the Mizu character is `.IconMizu`. The progress icon is off by default. Never rename
  an alias, never turn the classic one off in the manifest, and switch only through
  `AppIconSwitcher` (new one on first, then the old one off, and never while the app is on screen).
- **Living icon** (`data/LivingIcon.kt`): `livingStateFor` is the only place its state is worked out
  (celebration > festival > the daily cycle; the night until 05:00 belongs to the evening before).
  `LivingIconWorker` wakes at 05:00, 12:00, 17:00 and when a celebration ends. The same pictures
  (`LivingState.art`) are used on Home, in notifications and on the widget. A fixed icon turns it off.
  `livingIcon` is null until someone chooses, so `LivingRules.ON_BY_DEFAULT` can change later.

## The island

- `islandStateFor` (`data/IslandState.kt`) is the only place the island's state is worked out, and only
  from the day history (`isDayDone`, `bestStreak`): never store the state. A restore, a reinstall or the
  date jump must give the same island. 3 missed days and the crew leaves; one comes home per goal day.
- **Tone:** cute and hopeful. Buddies get scared and sail away on a raft; they always come back. Never
  graves, RIP, skulls, death or dying, in words or pictures. `IslandStoriesTest` checks the words.
- Grown things stay forever (best streak). Buddies away keep their place in the crew, and nothing is
  ever removed from `collected`.
- `AppData.island` (name, crew, settings, what's been shown) syncs with the other settings
  (`settingsParts`), so an animation never causes a Firestore write.
- Island art: the painted stages (`island_stage<n>[_dry]`) come from `tools/brand/make_island_scenes.py`
  (it builds a missing dry stage from the others), the raft and bottle from `make_island_assets.py`.
  Where things stand in the paintings is in `data/IslandSpots.kt`. Story texts are in
  `assets/story/island_en.json` for the writer; keep the ids.

## Drop Legends, Pro's 60 daily avatars

- `dropState` (`data/Drops.kt`) is the only place unlocks are worked out: one legend per goal day
  after `drops.startAt`, in day order, plus `drops.carried` (what the old Pro crew had collected).
  Never save unlocks, dates or stars. A missed day loses nothing; after 60, each goal day gives the
  active legend an Ascension star (max 3). Rarity comes from the day (ten each).
- They replace the crystal crew in Pro only (Today's fill, Crew > Avatars, the goal celebration).
  `CrewAvatars` and `crew*` fields stay (saved data and Playful's buddies are unchanged).
- Pictures: `tools/art/drops/drop_<id>.png` (real, square portraits) always win, framed with the face
  (`DROP_FACES`) in the drop's wide upper middle; otherwise `convert_images.py` cuts a temp one from
  `tools/art/drops_reference` (`DROP_SHEETS`), keeping only what's above the painted water
  (`DROP_WATER`). It masks everything outside the drop, writes `drop_<id>.webp` + `drop_<id>_256.webp`,
  and logs a table of every id: real, temp or missing. `DROP_WITHHELD` lists sheet art held back
  under rule 5. A legend without a picture shows the frosted bust; locked ones are veiled at 45 %.
- Ronin (#1) has a first-day moment on Today (`drops.heroShown`) and a slower unlock: a push-in under the moon.
- The drop is drawn in code (`ui/drops/DropArt.kt`); `dropPath` and `DROP_ASPECT` must match
  `drop_outline` and `DROP_ASPECT` in `convert_images.py`.
- Unlock effects (`DropUnlock.kt`) are skippable and fade only with Reduce motion. Syncs as
  `users/{uid}.drops`, joined with `Drops.joinedWith`.

## Coins (Pro's Today and Mori's shop)

- `coinState` (`data/Coins.kt`) is the only place coins are worked out: +1 for every goal day
  (`goalDates`), +5 for every full tree in the forest, minus every purchase, in time order (that's the
  history). Never add coins up in a saved counter: a coin can't be awarded twice, even by two phones.
- Undoing below the goal takes that day's coin back by itself, unless it was spent: then
  `withGoalCoinChecked` keeps it (`Coins.kept`), so the balance never goes below 0.
- Coins are only earned: never bought with money or a package. Everything since the first goal day
  counts; `withCoinsStart` announces it once (`coinBackfillToShow`). Toasts go through `coinNews`.
- `users/{uid}.coins` holds `Coins` (joined with `Coins.joinedWith`) plus the balance and recent
  history as read-only numbers.

## Mori (森), Pro's forest

- `forest` (`data/Mori.kt`) is the only place the forest is worked out: it replays the goal days
  (`DayLog.isDone`) with what's saved in `AppData.mori` (start day, species and plot choices,
  purchases, plot names). Never save plants, growth or coins: a restore, two phones or the date
  must always grow the same forest, and a coin can never be counted twice.
- A goal day plants one seed and grows every plant by one; 15 goal days make a full tree, worth
  `TREE_COINS` (5) coins (see Coins below). Missed days grow nothing (plants look thirsty) and nothing is ever removed.
  Existing users get their last 30 goal days as a forest (`BACKFILL_MAX`), announced and celebrated quietly (`withMoriStart`).
- **One forest, many lands:** there is one set of plants (`MoriForest.plants`), and every owned land shows
  it in its own scenery (`MoriPlot` is a land + the same plants). Never give a land its own plants, and count
  trees once. Spots are on a 10 × 7 grid (`SPOT_ORDER`): the middle 6 × 5 first (where plants always stood),
  then all lands grow together to 48, then 70 (`moriCapacity`); only after 70 does a seed wait. A spot's place
  never depends on the land. The Home land (Today, shares) is the newest bought unless one was picked since
  (`MoriChoice.plot`, `withHomeLand`). A saved name that's still a default (`isDefaultName`) shows the land's name.
- Land scenery is drawn in `MoriArt.kt` around the grid (margin): River Bank's river runs in the stream gap and
  always shows today's water; the others get a stream at 10 full trees.
- Prices are in coins only, all in `data/ShopPrices.kt` (land 10 to 29, trees 4 to 14, neem free).
  Each purchase records what it cost (`MoriBuy.price`), so changing a price never changes anyone's
  coins; older purchases without a price cost what that version charged (`ShopPrices.BEFORE_RECORDING`).
- `users/{uid}.mori` is joined, never replaced (`Mori.joinedWith`): every choice and purchase
  (each item once), the newest name per plot, celebrations seen. Guests keep it on the phone.
- The share text is `moriShareLine` ("My forest has 11 plants growing…" / "I've grown 3 trees and 11 more…"),
  and `STORE_LINK` is built from `BuildConfig.APPLICATION_ID`.
- Pro only: the fifth tab, Today's card, the moments and the toast. Playful keeps the island, and
  lists Mori badges only once one is earned. Mori badges are earned in Pro only.
- Art is drawn in code (`ui/mori/MoriArt.kt`): no pictures, faces or outlines. The land is a cached
  layer; only water, leaves and small life redraw. Never allocate while drawing.
- Tone: thirsty and waiting, never dying or withering. `MoriTextTest` checks the words.

## Badges

- `data/Badges.kt` holds all 65 (`BADGES`). Every rule reads saved data through `BadgeFacts`; never
  store a badge's progress. Never rename or remove a badge id (the six originals are kept), and never
  take a badge away: `badgeDates` only grows. A date of 0 means "earned before dates were kept".
- No badge may reward drinking past `WaterLimits`, or be about weight, body or looks. Protein badges
  never count for kids.
- Awarding goes through `withNewBadges` only (Actions and app open). The first run for an existing
  user awards silently and lists them once in `badgeSummary`. New ones queue in `pendingBadges`, at
  most `BADGES_ONE_BY_ONE`; the rest go to the summary. Other pop-ups wait while `badgesWaiting`.
- Only Silver and up make the Living icon celebrate (`celebrates`). The "You earned …" notification
  is only posted when the app isn't on screen.
- Share cards (`ui/badges/BadgeCard.kt`) are drawn on the phone at 1080 × 1920. They may show the
  badge, its date and the first name (`shareName`, off by default under 18), never weight, body
  details, email or water totals beyond a water badge's own tag. Shared files go through the
  FileProvider in `cacheDir/shared` only.

## Tests (`app/src/test`)

Only `docs/testing.md`, which the owner follows by hand, tests the real Firebase project and a real phone.
Keep its steps and wording the same as the app.

`AppLaunchTest` opens the real app and visits every tab, page and menu. Keep it passing: the screenshot tests draw
screens on their own, so they can't catch a crash at startup.

JVM tests with Robolectric (`sdk=34`, native graphics). Screen tests save PNGs to `app/build/screens`.
Each successful build attaches them to its GitHub release as `mizu-screens.zip`; look at them
after changing any UI. Screens that animate forever need `mainClock.autoAdvance = false`. With that set, never call
`performScrollTo()`: it waits forever. Use a taller screen in `@Config` instead.
