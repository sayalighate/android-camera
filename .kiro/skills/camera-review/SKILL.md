---
name: camera-review
description: Review a camera change against this app's rules. Use before merging, or when asked to review a diff or PR.
---
# Camera review checklist

Read the diff, then check each item and report findings with file and line.

- Capability: is every new value clamped in `CameraSettings.coerce` and hidden in the UI when `CameraCaps` says unsupported?
- Threading: CameraX calls on the main thread; no blocking work in composables; MediaStore reads on `Dispatchers.IO`.
- Lifecycle: nothing holds a `PreviewView`, `Activity` or `LifecycleOwner` beyond `detach()`; sensors and listeners are unregistered.
- Rebinding: does a change that needs new use cases go through `BindKey`? Does a live change avoid a rebind?
- Permissions: camera is required, microphone is optional (video still works without it), no storage permission above API 28.
- Size and speed: new dependencies justified with APK size impact; no work per frame in Compose.
- Strings, previews and tests follow `conventions.md`. Logic changes have unit tests.
- Verify yourself: run `./gradlew spotlessCheck detekt :app:lintDebug :app:testDebugUnitTest`.

End with APPROVE, or REQUEST CHANGES and the blocking items.