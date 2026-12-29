---
inclusion: always
---
# Camera architecture rules

- `model/` is pure Kotlin (no Context, no CameraX). All decisions live here and are unit tested:
  `CameraSettings.coerce(caps)`, `Presets.apply`, `ProMath`, `Sensors`.
- `camera/CameraController` is the only class that touches CameraX/Camera2. Main thread only.
- `CameraViewModel` is the single source of UI state (`CameraUiState`). Composables are stateless.
- Manual controls use `Camera2CameraControl.setCaptureRequestOptions` (no rebind). Changes that need new use cases
  (mode, lens, extension, aspect, video quality, Ultra HDR) go through `BindKey`.
- Every new setting must be clamped in `CameraSettings.coerce` so an unsupported value cannot reach the camera.
- Manual exposure needs both ISO and shutter (AE off). Manual focus sets AF off. Extensions and manual controls are exclusive.
- Camera2 interop APIs need `@androidx.annotation.OptIn(ExperimentalCamera2Interop::class)` (lint requires the androidx one).
- Saved media goes to MediaStore (`Pictures/Lumen`, `Movies/Lumen`). Do not request broad storage permissions above API 28.
- No emulator exposes real manual sensor controls. Say so when a change is only unit tested and list what needs a device.
- Image quality rules: photos use `CAPTURE_MODE_MAXIMIZE_QUALITY` (never MINIMIZE_LATENCY). Quality flags (noise reduction,
  edge, tonemap and so on) go on the `ImageCapture` builder via `Camera2Interop.Extender`, not on live preview requests.
- RAW and vendor extensions are exclusive. A RAW format choice wins and turns the extension off.
- Check `CameraInfo` capabilities before choosing an output format. Never request an unsupported one.
- Save paths come from `SavePath.sanitize`. Never build a MediaStore path from raw user input.
