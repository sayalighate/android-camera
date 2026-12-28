# Android App Template

Jetpack Compose starter with CI, formatting/lint checks, and Kiro agents, skills and steering.

## Use it
1. Click **Use this template** on GitHub (or clone), then rename: `pwsh scripts/rename-app.ps1 -Package com.acme.app -Name "My App"`.
2. Open in Android Studio, or build from the command line (JDK 17+ and Android SDK required).

## Commands
| Task | Command |
|---|---|
| Auto-format | `./gradlew spotlessApply` |
| Check format | `./gradlew spotlessCheck` |
| Static analysis | `./gradlew detekt` |
| Android lint | `./gradlew :app:lintDebug` |
| Unit tests | `./gradlew :app:testDebugUnitTest` |
| Debug APK | `./gradlew :app:assembleDebug` (output in `app/build/outputs/apk/debug`) |

## CI
- `ci.yml` (push to `main`, PRs): spotless, detekt, Android lint, then tests and debug APK (uploaded as artifact). Also validates `.kiro` files.
- `release.yml` (tag `v*`): builds release APK/AAB and attaches them to a GitHub release. Add signing before shipping.
- Dependabot keeps Gradle deps and actions updated.

## Kiro
- `.kiro/steering/`: always-on project rules (stack, commands, conventions).
- `.kiro/skills/`: task playbooks (`rename-app`, `add-screen`).
- `.kiro/agents/`: `android-dev` (implements) and `reviewer` (read-only).
Add new ones by copying an existing file; `scripts/validate-kiro.sh` checks them in CI.

## Managing versions
All dependency and plugin versions are in `gradle/libs.versions.toml`.
