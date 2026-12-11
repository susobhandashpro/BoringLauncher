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

## NP-08 trial contract — 2026-12-10

- Owner approved only the light-glass correction as an incremental trial. Keep versionCode16 explicitly; use patch versionName0.6.8. No publication, merge or push until requested; sign with the installed key for in-place data-preserving install.
- Light material floor is now .28, shared by renderer and residual contrast solver, paired with light secondary/tertiary ink #20252B. Primary dark ink remains #141822. Base linear white film is .008 (same as existing dark path). Light decorative film alpha4–12/255; light container alpha26/255, badge48/255. Light fallback retains actual hue/value rather than forcing .82 value/desaturation, with .12 film and .025 sheen.
- Dark output (including its .10 ceiling, .008 base film, tokens, optional smoke and decoration) remains unchanged. Preserve blur radius, shadow-free text, wallpaper-wide polarity, snapshot/dim observers, source/cache/rotation paths and all NP01–07 deferred functionality.
- These trial values supersede the light-only .50 floor/.06 film of the Build16 contract above. Owner visual acceptance remains required; no new automated testing authorization inferred.


## NP01–NP07 delivery contract — Build17 / 2026-12-10

- Owner authorized the next logged set; build/package work is allowed. Installation, tests/lint, runtime/device/browser validation, commit/push and merge are deferred. Continue with the previously approved current model.
- Use existing surface tokens, theme palettes/fonts, Material shapes/insets and press components. No new palette or text shadows. Preserve the accepted NP08 .28 light floor/.008 film and unchanged dark treatment.
- Full-screen settings has a fixed safe-inset Back bar, category landing/detail routes, retained route scroll state, shared existing callbacks, and build info last. The LauncherSettings MAIN/LAUNCHER alias opens this destination; MAIN/HOME still opens Home. Preserve Minimal mode and the existing Android Settings utility.
- Built-in compact layout uses measured width/height and system/app font scaling; third-party widget views, placements and stored spans stay intact. Ordinary taps, selection ticks, completed actions and rejected actions use native semantic haptics with shared duplicate suppression and system-setting respect; reduced effects suppress ornamental ticks/motion.
- Wallpaper success appears inside the Next tile. Prominent failures remain. One shared busy guard, bounded atomic private history (current/previous plus up to24 favourites,64MiB), SHA256 image identity, and successful-apply-only history; source/schedule remain configured when restoring saved images. Copies are device-local and excluded from JSON backup. External wallpaper-ID changes invalidate unsaved-current history while retaining favourites; never label an unrelated old copy as current.
- Drawer/folder gestures use one position for finger tracking, settling, cancellation and Back; preserve nested scroll/app drag ownership and child dialog priority. No Accessibility dependency. Conditional wallpaper flicker and usage calculations remain outside this change.


## Build19 delivery contract — 2026-12-11

- Owner authorized development, signed Release build, commit and push; owner will install/test. No agent test/lint/device/browser execution, APK install, data clearing or GitHub Release publication. Continue current-model implementation as in the existing project workflow; no model-switch claim.
- Two independent Android libraries: usage-intelligence owns a versioned SQLite utility database and bounded90-day local summaries; status-pill owns its service, preferences, state and Android signals. Keep Room8/layout schema unchanged. No INTERNET, location, Accessibility dependency or new account/backend.
- Pill exists across ordinary apps only while Regular is selected and no Focus is active; disappear completely in Minimal/Focus, including expanded/queued previews. Display only while unlocked/screen-on. Two-second automatic preview, manual tap expands, swipe up collapses and sideways switches activities. Coalesce bursts with a bounded latest-event slot and5-second preview start spacing.
- Settings reuse existing MaterialTheme typography, colours, spacing and controls in the shared full-screen settings. No changes to existing Frosted/token/font systems. Overlay uses a compact black capsule with white/grey ink, no text shadows,36dp compact height/152dp nominal width,188dp expanded height/up to348dp width bounded by display width minus24dp. Read actual cutout/insets; safe below-status-bar fallback is expected for third-party overlay limits. Use240ms interruptible resize (zero under reduced effects), respect font scale, expose accessible actions. Device acceptance remains owner-pending; no polished-motion claim from compilation.
- Music uses MediaSession; timer uses structured notification chronometer data. Delivery support consumes only exposed local notifications/progress, with conditional provider compatibility. Do not invent ETA/percentage, scrape accounts or place test orders. No new countdown-timer product in this build.
- Utility history and auto-enable preferences are excluded from OS cloud backup/device transfer; existing portable launcher JSON stays compatible. Separate utility packages and migration of history/permissions are future work.

## Build20 correction contract — 2026-12-12

- Owner requested checking connected phone flicker, moving telemetry from settings into a Home widget with colourful metric tabs, and premium/fluid pill interactions. Read-only ADB geometry/current-screen diagnosis is authorized; installation and agent-run automated tests remain owner-directed/deferred. Existing dev/build/push authorization continues for this follow-up; no device data clearing.
- Reproduced on connected Build19: compact overlay frame alternated between left and centre positions at the same size. Overlay-local insets and animation both wrote window coordinates. Build20 derives all geometry from maximum screen WindowMetrics, with one layout writer and no inset callback mutation. Initial attachment uses the same calculation.
- Pill morph: one continuous0–1 progress drives width152→348dp (bounded by screen margins), height36→188dp, radius18→28dp and compact cutout-anchor→expanded-centre position. Use interruptible220–320ms cubic easing(.2,0,0,1), finger-follow vertical drag with velocity-aware settling, cancellation to starting state, and fading compact/detail content. Reduced effects disables animated settling. Dark subtle gradient/rim, restrained activity colour accent; no shadows or heavy glow. Stability/premium acceptance requires owner review of the new APK; original device observation is not verification of the fix.
- Usage Insights is an optional built-in Home/stack widget, default4×3, with Time/Opens/Rhythm/Trends tabs and Today/7d/30d periods. Shared theme surface/font/foreground remain authoritative. Only data marks use azure#73B4FF, lilac#C2A6FF, mint#70DBB9, peach#FFAC82 and pink#FF8DB0. Numeric labels accompany every chart; missing days are faint/labelled, not fabricated zeroes. Compact footprints simplify; inner metric content scrolls at larger spans. Settings holds enable/access/clear/Add-widget controls, no inline report. Existing widget placements are not moved or auto-replaced.
- Measured current phone viewport1080×2400px with356dpi override; use actual constraints and user font scale, never fixed device dimensions for layout. No Room/user-history/schema/backup changes. Keep Regular-only/Focus suppression and extraction-ready library ownership.