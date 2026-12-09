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

## Frosted material contract — Build16 / 2026-12-09

Owner reference: long translucent slider tracks in `docs/designs/frosted-02-slider-track-primary.png`, plus spatial backdrop diffusion in image4. This approved refinement supersedes the appearance-fixed smoke strategy of Builds14–15, which the owner rejected as grey slabs.

- Choose a single glass/ink polarity for the whole wallpaper: mean post-dim luminance >= .18 uses pearl/dark ink, <= .10 uses dark/light ink; retain previous polarity in the dead band. Moving/resizing a card never selects its own polarity.
- Prepare both glass backdrop variants from the actual already-blurred source on the wallpaper IO path. Linear-light tone compression retains spatial colour/light variation: pearl floor .50, dark ceiling .10. Thin base film is .06/.008 in linear light respectively. Retain existing paired foreground colours, shapes, fonts and inset rules.
- MainActivity consumes raw source, both prepared variants and palette as one wallpaper revision. Scheduled/manual/source updates rebuild the same snapshot; stale callback publication protection remains. No new permissions/network access.
- Surface decoration stays thin (light film alpha 8–20/255; dark 3–8/255), subtle rim/sheen. Do not stack a heavy uniform smoke layer over a prepared glass backdrop. Extra Smoked Frost remains an optional deeper dark-material treatment, not a trigger for per-card ink flipping.
- No text shadows/halos anywhere. Global foreground/material changes are paired; opposite-polarity veil animation must not leak across a wallpaper switch. For same-polarity residual protection, raise immediately and relax over 280ms (zero under reduced effects).
- Pixel-unavailable fallback uses actual ambient RGB. It is a fallback, not a claim of identical per-pixel glass. Retain existing source-cache access; do not add broad storage permissions.

- Build16 final dim integration: apply current home dim once to source pixels before tone compression; publish applied dim with both prepared images. Rebuild on distinct dim preference changes under applyMutex. Do not apply Home Readability Dim a second time to prepared glass, and keep global polarity analysis paired with the prepared revision's dim.