---
name: device-test
description: Manual test plan for the camera on a real phone. Use before a release or after changing camera control code.
---
# Device test plan

Install `app-debug.apk` (CI artifact or `./gradlew :app:installDebug`). Test on at least one phone with manual sensor support.

1. First launch: camera permission prompt; deny microphone and confirm video still records without sound.
2. Photo: capture, thumbnail appears, image opens in gallery and is upright in all four device orientations.
3. Presets: each preset changes the preview; Night/Landscape/Portrait only enabled where the device offers the extension.
4. Pro: ISO, shutter and EV change preview brightness; Auto returns to normal; manual focus moves the focus plane.
5. Pro long exposure: 1s+ shutter still saves a photo.
6. Video: start, pause, resume, stop; file plays; torch works with flash On.
7. Lens switch, pinch zoom, zoom chips, tap to focus, timer 3s/10s, grid, level, volume-key shutter.
8. Background and resume the app mid-session; rotate the phone; deny then grant permission from settings.
9. Record findings with device model and Android version.