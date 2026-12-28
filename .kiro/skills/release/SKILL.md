---
name: release
description: Cut a versioned release of the app. Use when the user asks to release, tag or publish a build.
---
# Release

1. Make sure `main` is green in CI.
2. Bump `versionCode` and `versionName` in `app/build.gradle.kts`; commit as `Release vX.Y.Z`.
3. Tag and push: `git tag vX.Y.Z && git push origin main vX.Y.Z`.
4. `release.yml` builds the APK and AAB and attaches them to the GitHub release. It signs them when the
   secrets `LUMEN_KEYSTORE_BASE64`, `LUMEN_KEYSTORE_PASSWORD`, `LUMEN_KEY_ALIAS`, `LUMEN_KEY_PASSWORD` exist.
   Without them the artifacts are unsigned and cannot be installed or uploaded to a store.
5. Never commit a keystore or `keystore.properties`.