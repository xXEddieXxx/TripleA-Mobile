# Beta Build Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development. Steps use checkbox (`- [ ]`) syntax.

**Goal:** Every push to `multiplayer-beta` builds a "TripleA Beta" APK that installs next to the normal app and is published as the rolling GitHub pre-release `beta`.

**Architecture:** A Gradle property `BETA=true` turns a debug build into the beta app (own package id and label, updater channel `beta`). A new workflow `.github/workflows/beta.yml`, modelled on `android.yml`, builds it on push to `multiplayer-beta` and moves the `beta` tag/release.

**Tech Stack:** Gradle Kotlin DSL (Android Gradle Plugin), GitHub Actions, the existing `AppUpdater`.

**Spec (agreed in chat with the owner, 2026-12-08):** separate app next to the normal one; own local data (Android isolates apps by package id); online data shared through the same account on the server; same stored debug key as the dev build (secret `DEV_KEYSTORE_B64`); the in-app updater of the beta only offers beta builds.

## Global Constraints
- Branch `multiplayer-beta`, checkout `C:\dev\triplea-game.github.io\triplea-mobile`; the owner commits.
- Beta values: `applicationIdSuffix = ".beta"` (→ `org.triplea.mobile.beta`), label "TripleA Beta", version name `beta-<yyyyMMdd>-<shortsha>`, rolling tag and release `beta` (pre-release), assets `triplea-mobile-beta-<date>-<sha>.apk` and `triplea-mobile-beta.apk`.
- Without `BETA=true` nothing changes (local builds, dev and release workflows stay as they are).
- Firebase: `google-services.json` is applied only when it lists a client for the build's package; otherwise the beta builds without push (as builds without the file do today).
- Every `${applicationId}`-based value (file provider authority etc.) must follow the suffix; nothing may hard-code `org.triplea.mobile` where the running package is meant.

## Review Focus
- Installing the beta next to the normal debug app: both installed at once, both start, both keep their own data (Task 1 device check).
- The beta updater must never offer a `dev` or official release, and a `dev` build never a beta (Task 1, `AppUpdater` unit test or the existing app test setup if any; else reasoning + device check).
- A local build without `BETA` is byte-for-byte the old configuration (same package id/label) (Task 1 check: `aapt dump badging` or `apkanalyzer manifest application-id` on both APKs).

---

### Task 1: Beta flavour switch in the app
**Files:** `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml` (label via manifest placeholder), `app/src/main/java/org/triplea/mobile/app/update/AppUpdater.kt` (channel from the version prefix: `dev-` → tag `dev`/asset `triplea-mobile-dev.apk`, `beta-` → tag `beta`/asset `triplea-mobile-beta.apk`, else official), `docs/DEVELOPMENT.md` (beta build paragraph).
- [ ] Implement `BETA` (Gradle property) → `applicationIdSuffix ".beta"`, label "TripleA Beta" (manifest placeholder `appLabel`, default the existing `@string/app_name`), Firebase rule from the constraints.
- [ ] Generalise the updater's dev handling to a channel (dev/beta) without changing dev or official behaviour.
- [ ] Build both `./gradlew :app:assembleDebug` and `./gradlew :app:assembleDebug -PBETA=true -PAPP_VERSION=beta-20261208-test`; check the package ids of both APKs.
- [ ] Device: install the beta APK next to the installed normal debug app (`adb install --user 0`, no `-r` needed for a new package), screenshot the launcher/app drawer with both icons and the beta's About screen (version `beta-…`); never uninstall or clear the normal app.

### Task 2: Workflow `beta.yml`
**Files:** `.github/workflows/beta.yml` (new), `README.md` (one line with the beta download link `https://github.com/xXEddieXxx/TripleA-Mobile/releases/tag/beta`).
- [ ] Copy the structure of `android.yml`: trigger `push` on `multiplayer-beta` + `workflow_dispatch`; concurrency group `beta-build`; same JDK/SDK/Gradle/keystore steps; tests `:engine:test :protocol:test :online:test :online-client:test`; build with `-PBETA=true -PAPP_VERSION=beta-<date>-<sha>`; name files; artifact; move tag `beta`; publish rolling pre-release `beta` (name "Beta build", body like dev's, saying it installs next to the normal app).
- [ ] Validate the YAML (`python -c "import yaml,sys;yaml.safe_load(open(sys.argv[1]))"` or `actionlint` if available) and dry-read every step against `android.yml`.
