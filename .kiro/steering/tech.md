---
inclusion: always
---
# Tech stack and commands

- Kotlin, Jetpack Compose, Material 3, single `:app` module. Sources live in `app/src/*/kotlin`.
- Dependencies and plugin versions are only declared in `gradle/libs.versions.toml`.
- Format: `./gradlew spotlessApply` (ktlint). Lint: `./gradlew detekt :app:lintDebug`.
- Test: `./gradlew :app:testDebugUnitTest`. Build: `./gradlew :app:assembleDebug`.
- CI (`.github/workflows/ci.yml`) runs the same commands. Run them locally before pushing.
