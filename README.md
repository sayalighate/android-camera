# Lumen Camera

A lightweight Android camera app with one-tap presets and a full manual Pro mode. Built with Kotlin, Jetpack Compose,
CameraX and Camera2 interop. Created from [template-mobile-app](https://github.com/sayalighate/template-mobile-app).

## Features

| Area | What you get |
|------|--------------|
| Modes | Photo, Video, Pro |
| Pro controls | Manual ISO, shutter speed (to the device limit), exposure compensation, white balance, manual focus |
| Presets | Photo: Auto, Portrait, Landscape, Night, Food, Sunset. Pro: Auto, Sport, Night, Astro, Landscape |
| Device features | Vendor HDR, Night and Portrait (bokeh) extensions, Ultra HDR JPEG (Android 14+), torch, 4K video where supported |
| Handling | Pinch zoom, zoom chips (ultra-wide when available), tap to focus, timer, grid (thirds or golden), level indicator, volume-key shutter, pause/resume video |
| Output | Saved to `Pictures/Lumen` and `Movies/Lumen` through MediaStore, rotated to match how you hold the phone |

Controls the device does not support are hidden or disabled. The app reads what the camera reports (`CameraCaps`) and
clamps every setting before it reaches the hardware.

Not included yet: RAW/DNG capture (needs CameraX 1.5), histogram, focus peaking, HDR+ burst stacking.

## Architecture

```
model/    Pure Kotlin: settings, capabilities, presets, formatting. Fully unit tested.
camera/   CameraController (the only CameraX/Camera2 code), MediaStore saving, preferences.
ui/       Stateless Compose screens and overlays.
CameraViewModel  Single source of UI state.
```

Manual controls are sent with Camera2 capture request options, so they apply live without rebinding the camera.

## Build

Requires JDK 17+ and the Android SDK (`ANDROID_HOME` or `local.properties` with `sdk.dir`).

| Task | Command |
|------|---------|
| Format | `./gradlew spotlessApply` |
| Static analysis | `./gradlew detekt` |
| Android lint | `./gradlew :app:lintDebug` |
| Unit tests | `./gradlew :app:testDebugUnitTest` |
| Debug APK | `./gradlew :app:assembleDebug` |
| Release APK/AAB | `./gradlew :app:assembleRelease :app:bundleRelease` |

## CI and releases

- `ci.yml` runs on every push to `main` and every pull request: format, detekt, lint, unit tests, debug and release builds
  (release verifies R8). It uploads the debug APK, test and lint reports, and prints APK sizes.
- `release.yml` runs on tags `v*`. It tests, builds a signed APK and AAB, and attaches them to a GitHub release.
  Add secrets `LUMEN_KEYSTORE_BASE64`, `LUMEN_KEYSTORE_PASSWORD`, `LUMEN_KEY_ALIAS`, `LUMEN_KEY_PASSWORD` to sign.
  Without them the artifacts are unsigned.
- For local signing, create a git-ignored `keystore.properties` with `storeFile`, `storePassword`, `keyAlias`, `keyPassword`.

## Testing

Unit tests cover the logic in `model/`. Camera hardware behavior cannot run on CI or an emulator. Use the manual
checklist in `.kiro/skills/device-test/SKILL.md` on a real phone before each release.

## Kiro (AI-assisted development)

- Steering: `.kiro/steering/` holds product and architecture rules.
- Skills: `add-preset`, `add-pro-control`, `add-screen`, `camera-review`, `device-test`, `release`, `rename-app`.
- Agents: `android-dev` (implements), `reviewer` (read-only review), `camera-qa` (tests).