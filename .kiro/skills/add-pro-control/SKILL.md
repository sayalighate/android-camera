---
name: add-pro-control
description: Add a manual camera control (for example tint, noise reduction, edge mode). Use when the user wants a new Pro mode control.
---
# Add a Pro control

1. Read the range or modes from `CameraCharacteristics` in `CameraController.readCaps` and add them to `CameraCaps`.
2. Add the value to `CameraSettings` and clamp it in `coerce`. Add a test in `CameraSettingsTest`.
3. Send it with a `CaptureRequest` key in `CameraController.requestOptions`. Leave the key unset when the control is in Auto.
4. Add a `ProTab` entry, a control in `ui/ProPanel.kt`, a label in `ui/Labels.kt` and strings.
5. Put any formatting or stop-table logic in `ProMath` with tests.
6. Run `./gradlew spotlessApply detekt :app:lintDebug :app:testDebugUnitTest :app:assembleDebug`.
7. List what needs a real device to confirm.