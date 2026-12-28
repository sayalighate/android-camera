---
name: add-preset
description: Add a one-tap camera preset (scene setup). Use when the user asks for a new preset, scene mode or shooting profile.
---
# Add a preset

1. Add the id to `PresetId` in `model/Presets.kt` and a branch in `Presets.apply`. Start from `base`, change only what the scene needs.
2. Add it to `Presets.photo` or `Presets.pro` (or both).
3. Add `preset_<name>` to `res/values/strings.xml` and a branch in `ui/Labels.kt`.
4. Add tests in `PresetsTest`: result with full caps, and result with `CameraCaps()` (must degrade, never throw).
5. Run `./gradlew spotlessApply detekt :app:lintDebug :app:testDebugUnitTest`.