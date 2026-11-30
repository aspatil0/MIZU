# Mizu (水): working notes

Native Android water + meal tracker. Kotlin + Jetpack Compose, one Gradle module (`app`),
package `com.devinetech.mizu`. minSdk 26, compileSdk/targetSdk 35. Dark theme only.

## Rules (always follow)

1. **There is no Android Studio or usable Android SDK on the dev laptop.** The only build check is
   GitHub Actions (`.github/workflows/build-apk.yml`), which builds the APK, runs the JVM tests and
   renders the screens on every push, on any branch.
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
4. **Offline and local only.** No server, login, analytics or `INTERNET` permission.
5. **Original art only.** No copyrighted or trademarked characters, or close lookalikes. Sharing an
   archetype is fine; sharing a recognisable look, colour scheme or name is not.
6. **Tone:** playful and kind. Never shame anyone about body or weight, and make no medical claims.
   Kid mode (age under 14) never shows calories.
7. Never commit a keystore or any other secret. The repo is public.

## Architecture

| Layer | Where | Notes |
|---|---|---|
| Saved model | `data/Models.kt` | `AppData` is the root. Everything serializable lives here. |
| Rules | `data/Logic.kt` | Pure extension functions on `AppData` / `DayLog`. No Android types. |
| Storage | `data/MizuRepository.kt` | The only class that touches DataStore. `update {}` is atomic and keeps a copy of any save it can't read. |
| State | `ui/MizuViewModel.kt` | Exposes `StateFlow<AppData?>` (`null` = still loading). Screens call its methods and never write to storage themselves. |
| Shell | `ui/MizuApp.kt` | Onboarding or the tab shell, plus the celebration dialog. |
| Screens | `ui/screens/*` | Take `AppData` and callbacks. |
| Fill engine | `ui/fill/*` | `LiquidSim` (physics) + `LiquidFill` (drawing). |
| Buddies | `ui/characters/*` | Art and the views that draw it. |
| Shared UI | `ui/components/*`, `ui/theme/*` | Use `MizuColors`. Don't hard-code new base colours. |

## Conventions

- Put every rule in a pure function in `data/` so it can be unit tested.
- Use `AppData.today()` / `todayKey()`, never `LocalDate.now()`. Settings → Testing can shift the date.
- Read animation state in the draw or layer phase (`drawWithCache`, `graphicsLayer {}`), not in
  composition. Don't allocate in draw loops: reuse `Path`s, brushes and `FloatArray`s.
- Guard newer APIs with `Build.VERSION.SDK_INT` and provide a fallback down to API 26.
- Anything tappable or meaningful needs a TalkBack label. Decorative drawings have none.
- Text sizes use `sp`, and layouts must survive a 1.3× font scale.
- Comments explain *why*. Keep user-facing text in plain, friendly English.

## Tests (`app/src/test`)

JVM tests with Robolectric (`sdk=34`, native graphics). Screen tests save PNGs to `app/build/screens`.
Each successful build attaches them to its GitHub release as `mizu-screens.zip`; look at them
after changing any UI. Screens that animate forever need `mainClock.autoAdvance = false`.
