# Color Flow – Water Sort Puzzle

An original, commercial-quality Water Sort Puzzle Android game built with **Godot 4 (Compatibility Renderer, 2D)** and typed **GDScript**, featuring **1,000 verified solvable levels**, modular architecture, offline-first gameplay, robust save recovery, and Android export presets.

## Project Structure

- `scenes/` — `boot/`, `menu/`, `level_select/`, `gameplay/`, `popups/`, `settings/`, `shop/`
- `scripts/`
  - `core/` — `EventBus`, `GameConfig`, `SceneManager`
  - `puzzle/` — `BottleData`, `PuzzleState`, `MoveValidator`, `MoveExecutor`, `UndoManager`, `HintEngine`
  - `solver/` — `PuzzleSolver` (bounded best-first search with canonical duplicate-state pruning)
  - `generator/` & `validation/` — `PuzzleGenerator`, `LevelValidator`
  - `bottle/` — `BottleView` (procedural glass skins, liquid meniscus, accessibility symbols, shake/lift animations)
  - `gameplay/` — `GameplayScreen` (pooled `BottleView` nodes, pouring stream, HUD, Pause & Win overlays)
  - `save/` — `SaveManager` (versioned JSON, atomic writes, `.bak` rotation, SHA-256 corruption detection)
  - `economy/` — `EconomyManager` (coins, hints, extra bottles, daily rewards, streaks, themes, skins)
  - `ads/` — `AdManager`, `AdAdapter`, `AdMobAdapter`, `NullAdAdapter`
  - `analytics/` — `AnalyticsManager` (consent-aware, offline-safe)
  - `audio/` — `AudioManager` (pooled SFX, music loop, haptics)
  - `levels/` — `LevelManager`
- `resources/levels/levels.json` — 1,000 verified solvable levels across 7 difficulty tiers:
  - **1–100**: Beginner
  - **101–250**: Easy
  - **251–450**: Normal
  - **451–650**: Medium
  - **651–800**: Hard
  - **801–950**: Expert
  - **951–1000**: Master
- `tools/` — `level_generator/generate_levels.py`, `level_validator/validate_levels.gd`, `generate_audio_assets.py`, `export/build_android.sh`
- `tests/` — `unit/`, `integration/`, `level_validation/`

## Running Automated Tests

1. Import the project (first time only):
   ```bash
   godot --headless --path . --import --quit
   ```
2. Run unit + integration tests:
   ```bash
   godot --headless --path . --script res://tests/run_tests.gd -- --with-integration
   ```
3. Validate all 1,000 levels inside Godot:
   ```bash
   godot --headless --path . --script res://tools/level_validator/validate_levels.gd
   ```

## Android Compatibility Profile

- **Minimum Android SDK**: API 24 (Android 7.0 Nougat)
- **Target Android SDK**: API 35
- **Renderer**: `gl_compatibility` (broadest GPU compatibility across Mali, Adreno, PowerVR)
- **Orientation**: Portrait with `DisplayServer.get_display_safe_area()` notch/cutout margins
- **Low-End Mode**: Disables animated liquid waves and win particles in Settings

## Building Android Debug APK & Signed Release AAB

### Prerequisites
1. **Godot 4.7+ Export Templates** installed (`Editor -> Manage Export Templates`).
2. **Android SDK** (API 35, Build-Tools, Platform-Tools) and **OpenJDK 17** configured in `Editor -> Editor Settings -> Export -> Android`.
3. For AdMob / Google Play Billing, install the corresponding Godot Android plugins under `android/plugins/` and enable Gradle Build in `export_presets.cfg`.

### Debug APK (CLI)
```bash
./tools/export/build_android.sh
```

### Signed Release AAB for Google Play
1. Generate a release keystore (keep this private and never commit it to Git):
   ```bash
   keytool -genkey -v -keystore color_flow_release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias colorflow
   ```
2. In Godot Editor (`Project -> Export -> Android Play Store AAB`), set:
   - **Keystore -> Release**: path to `color_flow_release.jks`
   - **Release User**: `colorflow`
   - **Release Password**: your keystore password
3. Export via UI or CLI:
   ```bash
   godot --headless --path . --export-release "Android Play Store AAB" builds/color_flow_release.aab
   ```
4. Upload `builds/color_flow_release.aab` to the Google Play Console Internal Testing track first and verify on low-end, mid-range, and tablet devices.
