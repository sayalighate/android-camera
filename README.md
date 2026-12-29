# Lumen Camera

A lightweight Android camera app with one-tap presets and a full manual Pro mode. Built with Kotlin, Jetpack Compose,
CameraX and Camera2 interop. Created from [template-mobile-app](https://github.com/sayalighate/template-mobile-app).

## Features

| Area | What you get |
|------|--------------|
| Modes | Photo, Video, Pro |
| Image quality | Quality-first capture, the phone's own HDR/Night/Auto processing on by default, high-quality noise reduction and sharpening on stills, optional full-sensor resolution |
| Formats | JPEG, Ultra HDR (Android 14+), RAW (DNG), RAW + JPEG. Only formats the camera supports are offered |
| Pro controls | Manual ISO, shutter speed (to the device limit), exposure compensation, white balance, manual focus |
| Locks | Exposure, white balance and focus lock. Long-press the preview to lock exposure and focus, tap to release |
| Color | Standard, Punch, Black & white, Sepia, Negative. Only looks the camera supports are offered |
| Presets | Photo: Auto, Portrait, Landscape, Night, Food, Sunset. Pro: Auto, Sport, Night, Astro, Landscape |
| Capture methods | Shutter button, hold for burst, timer (3s/10s), volume keys as shutter or zoom, shutter sound |
| Save | Choose DCIM or Pictures and a folder name. Videos follow the same folder |
| Handling | Pinch zoom, zoom chips (ultra-wide when available), tap to focus, grid (thirds or golden), level indicator, pause/resume video |

Controls the device does not support are hidden or disabled. The app reads what the camera reports (`CameraCaps`) and
clamps every setting before it reaches the hardware.

### How image quality works

Google Camera's quality comes from HDR+: a burst of deliberately underexposed raw frames that are aligned and merged
([Google Research](https://research.google/blog/hdr-with-bracketing-on-pixel-phones/)). That pipeline is closed and runs on
the phone's own hardware, so a third-party app cannot copy it. Lumen gets as close as the platform allows:

- It asks the phone's own multi-frame engine (CameraX Extensions: Auto, HDR, Night, Portrait) to process photos.
- It uses quality-first capture instead of the speed-first default, and requests high-quality noise reduction, edge,
  hot-pixel, lens-shading, aberration and tone-map modes on still captures only (the preview stays smooth).
- It can save RAW (DNG) for editing in Lightroom or Snapseed.

Results depend on the phone. Phones with no extensions still get the quality-first settings.

Not included yet: its own multi-frame merge for phones without extensions, histogram, focus peaking.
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