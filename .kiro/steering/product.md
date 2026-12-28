---
inclusion: always
---
# Product

Lumen Camera is a lightweight Android camera app (`com.sayalighate.camera`, minSdk 24, portrait UI).

- Modes: Photo, Video, Pro. Pro exposes manual ISO, shutter, EV, white balance and focus.
- Presets: one-tap scene setups (Portrait, Landscape, Night, Food, Sunset in Photo; Sport, Night, Astro, Landscape in Pro).
- Extras: pinch zoom, tap to focus, grid, level, timer, flash/torch, Ultra HDR, volume-key shutter, vendor HDR/Night/Bokeh via CameraX Extensions.
- Principle: use every capability the device reports, hide what it does not. Never assume support; read `CameraCaps`.
- Principle: stay small. No image-loading, DI or extended-icon libraries. Check APK size impact before adding a dependency.