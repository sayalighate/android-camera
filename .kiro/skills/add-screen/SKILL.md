---
name: add-screen
description: Add a new Compose screen. Use when the user asks for a new screen, page or UI feature.
---
# Add a screen

1. Create `<Name>Screen.kt` in the app package with a stateless `@Composable` taking state and callbacks.
2. Add strings to `res/values/strings.xml`.
3. Add a `@Preview` and a unit test for any logic.
4. Run `./gradlew spotlessApply detekt :app:lintDebug :app:testDebugUnitTest`.
