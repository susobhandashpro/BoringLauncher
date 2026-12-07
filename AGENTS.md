# BoringLauncher — Agent & Thread Standing Instructions

1. **Read Project Context First:** Before modifying any file or planning work, read [PROJECT.md](./PROJECT.md) and [docs/NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md) to align on what is implemented, what is pending, architecture, and constraints.
2. **Standing Documentation Rule:**
   - **On new requests / design decisions:** Log every agreed requirement, change, or deferred item immediately into [docs/NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md).
   - **At the end of every build:** Mark completed items as `[x]` in [docs/NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md), add the release entry (version, versionCode, APK hash/size, verified status, and files changed) to [docs/PHASE-LOG.md](./docs/PHASE-LOG.md), and update [README.md](./README.md) and [PROJECT.md](./PROJECT.md) to reflect the latest build state.
3. **Privacy & Architecture Boundaries:**
   - BoringLauncher must remain **100% offline / network-free**. Never add `INTERNET`, network, analytics, crash-reporting, or location permissions without explicit owner approval.
   - Preserve Room database migrations cleanly (never wipe user tables on upgrade) and maintain existing `applicationId` (`com.susobhandash.boringlauncher`), backup compatibility in `LauncherBackupManager`, and existing user data.
4. **Repository Hygiene:**
   - Never commit `*.apk`, `*.aab`, `*.keystore`, `*.jks`, `keystore.properties`, `signing.properties`, `local.properties`, or personal/hardware identifiers.
   - Keep `No tests` vs `Unit tests` vs `ADB install` strictly within whatever scope the owner authorizes for that build.
