---
inclusion: always
---
# Conventions

- Format is enforced by `.editorconfig` and ktlint. Never hand-format; run `spotlessApply`.
- User-visible text goes in `res/values/strings.xml`, never hard-coded in composables.
- Composables: PascalCase, state hoisted, one `@Preview` per screen.
- No secrets, keystores, or `local.properties` in git.
- Commits: short imperative subject (`Add login screen`). One logical change per PR.
