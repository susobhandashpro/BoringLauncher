# Contributing to BoringLauncher

Thank you for your interest in contributing to BoringLauncher!

## Core Architecture & Privacy Boundaries
Before opening a pull request, please make sure your changes preserve these non-negotiable guarantees:
1. **100% Offline:** Never add `INTERNET`, `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, analytics, ads, or crash-reporting SDKs.
2. **Data & Migration Safety:** Preserve `applicationId` (`com.susobhandash.boringlauncher`), maintain backward-compatible `LauncherBackupManager` JSON import/export, and always provide safe, data-preserving Room migrations when changing database entities.
3. **Module Isolation:** Keep utility modules (`:utility:usage-intelligence`, `:utility:status-pill`, `:utility:buddy`) free of dependencies on `:app`.
4. **Repository Hygiene:** Never commit `*.apk`, `*.aab`, `*.keystore`, `*.jks`, `keystore.properties`, `signing.properties`, `local.properties`, or personal/hardware identifiers.

## Local Build & Verification
BoringLauncher targets Android 14+ (`minSdk = 34`, `targetSdk = 36`, Kotlin / Jetpack Compose / Material 3).

```bash
# Run unit tests (all modules or :app + :utility:buddy)
./gradlew :app:testDebugUnitTest :utility:buddy:testDebugUnitTest

# Run Release Lint (must pass with 0 errors)
./gradlew :app:lintRelease

# Build debug APK
./gradlew :app:assembleDebug
```

## Pull Request Checklist
- [ ] Unit tests pass (`./gradlew :app:testDebugUnitTest :utility:buddy:testDebugUnitTest`)
- [ ] Lint passes with 0 errors (`./gradlew :app:lintRelease`)
- [ ] No new network, location, or tracking permissions introduced
- [ ] Documentation updated (`docs/NEXT-BUILD-CHECKLIST.md`, `PROJECT.md` where architecture changes)
