# Minesweeper

Classic Minesweeper for the browser and Android. Three difficulty levels, a
safe first click, flags, chording, and best times saved per level.

```
web/       the browser game (static site, no build step)
android/   native Android app (Kotlin + Jetpack Compose)
```

Both versions share the same rules: `android/.../game/Game.kt` is a direct
port of `web/public/engine.js`, and its tests mirror `web/test/engine.test.js`.

## Download for Android

**[Download Minesweeper.apk](https://github.com/infinityat0/Minesweeper/releases/latest/download/Minesweeper.apk)** (Android 8.0+).
Open it on your phone and allow installing from your browser or file manager when asked.
Every change to `android/` on `master` publishes a new build to
[Releases](https://github.com/infinityat0/Minesweeper/releases) via `.github/workflows/android-release.yml`.

## Web

Flags via right-click, long-press, or Flag mode on touch screens; full
keyboard play. Like the Android app, the wide Hard board is shown transposed
(16 wide, 30 tall) on portrait screens so it fits a phone without sideways
scrolling; arrow keys still move in the direction you see.

```sh
cd web
npm start          # or: python3 -m http.server -d public
npm test           # Node 18+, built-in test runner
```

Serve `public/` over HTTP (ES modules don't load from `file://`).

- `web/public/engine.js` – pure game rules (mine placement, flood reveal, flags, chording, win/loss)
- `web/public/main.js` – UI: rendering, input (mouse, touch, keyboard), timer, best times
- `web/public/index.html`, `base.css`, `style.css` – page and styling (light and dark)
- `web/test/` – engine tests

### Deploy

Static site; the root `vercel.json` serves `web/public/` with no build.
Import the repository in Vercel, or run `vercel --prod` from the repo root.

## Android

Tap to uncover, long-press (or Flag mode) to flag, tap a number to chord.
In portrait the 30×16 Hard board is turned sideways so it fits a phone.
Follows the system light/dark theme. Requires Android 8.0 (API 26) or later.

Open `android/` in Android Studio, or from the command line (JDK 17+ and the
Android SDK, with `ANDROID_HOME` or `android/local.properties` pointing at it):

```sh
cd android
./gradlew installDebug        # build and install on a connected device/emulator
./gradlew testDebugUnitTest   # engine tests + Robolectric UI tests
./gradlew assembleRelease     # minified release APK (sign it before distributing)
```

The UI tests save screenshots to `android/app/build/screenshots/`.

- `app/src/main/java/.../game/Game.kt` – the rules, no Android dependencies
- `app/src/main/java/.../ui/MinesweeperViewModel.kt` – game state, timer, best times
- `app/src/main/java/.../ui/MinesweeperScreen.kt` – Compose UI
- `app/src/main/java/.../ui/Theme.kt` – colours from the web version, light and dark
