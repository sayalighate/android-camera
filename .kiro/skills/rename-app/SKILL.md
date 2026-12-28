---
name: rename-app
description: Rename the template to a real app. Use when the user wants to set the app name, package name or applicationId for a new app created from this template.
---
# Rename the app

Ask the user for: app display name, package name (e.g. `com.acme.notes`).

1. Run `pwsh scripts/rename-app.ps1 -Package <package> -Name "<display name>"`.
2. Run `./gradlew spotlessCheck :app:assembleDebug` and fix any failures.
3. Update `.kiro/steering/product.md` with a one-paragraph description of the app.
