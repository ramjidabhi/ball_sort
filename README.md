# Color Flow: Ball Sort Puzzle (Native Android / Kotlin)

A native Android Ball Sort Puzzle game built with **Kotlin**, **Jetpack Compose**, **Google Mobile Ads (AdMob)**, and **Google Play In-App Review**, featuring **1,000 verified solvable levels** and a **6.0 MB** release `.aab`.

## Architecture

- `app/src/main/java/com/colorflow/watersort/`
  - `core/` — `GameConfig` (16 colors + colorblind symbols, 7 difficulty tiers, 4 themes, 4 bottle skins, economy & growth rules)
  - `puzzle/` — `BottleData`, `PuzzleState`, `MoveValidator`, `MoveExecutor`, `UndoManager`, `HintEngine` (including full **Guided-Hint** level walkthroughs)
  - `solver/` — `PuzzleSolver` (bounded best-first search with canonical duplicate-state pruning)
  - `generator/` — `PuzzleGenerator` (date-seeded **Daily Challenge** generator)
  - `levels/` — `LevelManager` (loads 1,000 levels from `app/src/main/assets/levels.json`)
  - `save/` — `SaveManager` (atomic JSON + `.bak` rotation + SHA-256 checksum verification + `StateFlow`)
  - `economy/` — `EconomyManager` (coins, hints, extra tubes, daily rewards, streaks, themes, skins)
  - `audio/` — `AudioManager` (`SoundPool` SFX, looping `MediaPlayer` ambient music, haptics)
  - `ads/` — `AdManager` (native Google Mobile Ads SDK: Banner, Interstitial with Levels 1–10 grace period, Rewarded)
  - `ui/` — Jetpack Compose screens (`HomeScreen`, `LevelSelectScreen`, `GameplayScreen`, `ShopScreen`, `SettingsScreen`) & `BottleCanvas` (Mystery `?` layers, colorblind symbols, animated liquid meniscus)

## Running Tests & Building Signed `.aab`

1. Run Kotlin unit tests:
   ```bash
   gradlew.bat testDebugUnitTest
   ```
2. Add your keystore password to `keystore.properties` (never commit this file):
   ```properties
   storeFile=../color_flow_release.jks
   storePassword=YOUR_PASSWORD
   keyAlias=colorflow
   keyPassword=YOUR_PASSWORD
   ```
3. Build the signed Play Store `.aab`:
   ```bash
   gradlew.bat bundleRelease
   ```
   Output: `app/build/outputs/bundle/release/app-release.aab`
