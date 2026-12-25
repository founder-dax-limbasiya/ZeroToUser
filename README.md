# ZeroToUsers — Android Growth Workspace

A free-first, local-first Android app for founders and small businesses. One installation can hold multiple business workspaces, with each workspace's records kept separate on the device.

## v0.3.0 Scope

- Multiple business workspaces
- Customer discovery shortcuts for Google, Reddit, YouTube, Quora, LinkedIn and Product Hunt
- Customer-problem / insight notebook
- Content planner with share-sheet handoff
- Lead pipeline with search, stages and phone/email/browser handoff
- Manual DM/comment follow-up tracker
- Reusable reply templates
- Weekly growth checklist
- Social profile directory (labels only)
- CSV export for one active workspace
- SQLite persistence; no paid backend, AI API, sign-in or remote analytics

## Honest Platform Status

This release does **not** connect social accounts, auto-publish posts, sync DMs/comments, scrape communities or send automatic replies. Those features need official platform APIs, developer app registration, user permission and sometimes platform review. This app does not use private endpoints or bypass platform rules.

Data stays on the phone. Export a workspace before uninstalling or clearing app data. See [PRIVACY.md](PRIVACY.md) for details.

## Build & Smoke Test

Toolchain: **JDK 17**, **Android Gradle Plugin 8.10.1**, **Gradle 8.13**, **Android SDK 36** (`minSdk 23`, `targetSdk 35`).

```bash
# Build debug APK
gradle :app:assembleDebug --no-daemon

# Build release APK (R8/ProGuard shrinking enabled)
gradle :app:assembleRelease --no-daemon

# Run Android Lint
gradle :app:lintDebug --no-daemon
```

GitHub Actions compiles both debug and release APKs, runs lint, checks the Android package contents and debug signature, installs the app in an Android emulator, and verifies workspace creation end-to-end.

## Release Signing (for Play Store / Public Distribution)

Set these environment variables locally or in GitHub Actions Secrets before running `:app:assembleRelease` or `:app:bundleRelease`:

- `KEYSTORE_FILE` — path to your `.jks` / `.keystore` file
- `KEYSTORE_PASSWORD` — keystore password
- `KEY_ALIAS` — signing key alias
- `KEY_PASSWORD` — signing key password

Never commit keystore files or passwords to the repository.

## Launch Checklist

- [x] Real Android source extracted as the single source of truth (`app/`)
- [x] Adaptive launcher icons configured (`ic_launcher`)
- [x] App name extracted to `res/values/strings.xml`
- [x] Release build configured with R8/ProGuard shrinking & env-based signing
- [x] Local-first Privacy Policy (`PRIVACY.md`)
- [x] CI validates project, builds debug & release APKs, runs lint, and verifies workspace creation on emulator
- [ ] Generate upload keystore and configure release signing secrets
- [ ] Create Google Play Console listing (screenshots, feature graphic, short/full descriptions)
- [ ] Upload signed `.aab` (`gradle :app:bundleRelease`) to Play Console Internal Testing
