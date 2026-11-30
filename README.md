# Mizu (水) — water + meal tracker

Native Android app in **Kotlin + Jetpack Compose**. There's no server or database: everything is stored on the phone with DataStore.

## Run it
1. Open the `Mizu` folder in **Android Studio** (Ladybug or newer).
2. Let Gradle sync. Accept it if Android Studio offers to update AGP or Gradle.
3. Run on a phone or emulator (Android 8.0+, API 26).

## What's inside
| Feature | Where |
|---|---|
| Onboarding: name, age, sex, height, weight, target, goal, activity, climate → daily water + kcal + protein | `ui/screens/OnboardingScreen.kt`, `data/Logic.kt → Targets` |
| **Today** › Water: the buddy fills with a springy wave, squishes on every drink and shows a floating "+250 ml". Pick a drink (water, coconut, tea, milk, juice, coffee, each with a hydration factor) and a size, or undo. | `ui/screens/TodayScreen.kt`, `ui/characters/CharacterViews.kt` |
| **Today** › Meals: a bento box whose 4 compartments fill as meals are logged, with ~22 quick-add Indian foods plus custom entries, and calories + protein progress | `TodayScreen.kt` |
| **Crew**: 7 original buddies. Hit the water goal → the buddy joins your crew (confetti) → a new one appears the next day. Locked buddies show as silhouettes. | `ui/screens/CrewScreen.kt`, `ui/characters/Characters.kt` |
| **Ranks**: streak, 7-day dots, Recruit → Warrior → Soldier → Samurai → Shogun → Legend, plus 6 badges | `ui/screens/RanksScreen.kt` |
| **Dojo**: weekly leaderboard (Friends / My college / City) with a podium | `ui/screens/LeaderboardScreen.kt` |
| **History**: every day with its buddy, water, kcal, meals and streak tick | `ui/screens/HistoryScreen.kt` |
| Settings: edit goals, **"Jump to next day"** for testing, reset data | `ui/screens/SettingsScreen.kt` |

### Rules
- **Streak day** = water goal reached **and** at least 2 meals logged.
- **Points** = 10 per drink (max 12) + 25 per meal (max 6), doubled on streak days. Totals cover the last 7 days.
- **Kid mode** turns on automatically for ages under 14. It gives an age-based water goal and meal logging without calorie numbers.
- Water goal = 35 ml/kg, plus extra for activity and a hot climate. Calories use the Mifflin–St Jeor formula × activity, then −450 to lose fat or +300 to build muscle.

## The buddies
Mizu (droplet samurai), Botto (gadget robot), Pipko (spark hamster), Rexi (wind-up toy dino), Hootini (wizard owl), Mochi (squishy blob), Kenji (samurai panda).

They are original characters drawn in code (`Characters.kt`), so there are no image files. Each one is drawn twice: once as a grey silhouette, and once in full colour cut off at the water line. **To add a buddy:** write a `drawX(p)` function, add it to `Characters.all`, and add its id to `CHARACTER_ORDER` in `Logic.kt`.

Later you can swap in professional art (PNG/vector or **Rive** animations) and keep the same fill logic in `CharacterCanvas`. Don't use licensed characters such as Doraemon, Pokémon or Shinchan without a licence.

## Going online later
- `data/MizuRepository.kt` is the only storage class. Replace it with Room or a backend.
- `AppData.leaderboard()` in `Logic.kt` creates **demo** players. Replace it with an API call.
