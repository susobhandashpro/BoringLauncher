# Custom Android Launcher — Phased Build Roadmap

**Strategy:** Build intuitively from basic core interactions up to advanced customization—verifying each phase on **Android 14+ Phone & Tablet** before moving forward.

---

## Phase 0 — Project Scaffold & Architecture Foundation
**Goal:** Clean Kotlin + Jetpack Compose project ready to run as an Android Home launcher.
- Set up Gradle project (Android 14+ / API 34+, Kotlin, Jetpack Compose, Material 3, Room, DataStore).
- Register `CATEGORY_HOME` / `CATEGORY_DEFAULT` launcher activity, edge-to-edge insets, and predictive back handling.
- Implement adaptive `WindowSizeClass` shell distinguishing **Phone** (5-icon dock) and **Tablet** (8-icon dock, tablet grid density).
- Wire **Long-press on empty home space → Launcher Settings** shell.

**Exit Criteria:** Installs cleanly, selectable as default Home app, renders empty adaptive Phone/Tablet home + dock + Launcher Settings screen.

---

## Phase 1 — Core Home Grid, Dock & Categorized A–Z Drawer (Basic UX First)
**Goal:** A clean, fast daily-driver launcher for organizing and launching apps.
- App discovery via `LauncherApps` (icon + label + system category metadata).
- **Multi-page home grid:** Place, move, reorder, and remove app icons; persistent **5-icon (Phone) / 8-icon (Tablet) dock**.
- **Swipe-up App Drawer:**
  - **Default view:** A–Z grouped by letter sections with **top strips**.
  - **Categorized view:** **Bottom category bar**, **auto-seeded** from Android app categories with user customization (add/rename/reassign).
  - **Hidden apps:** Basic hide/unhide toggle from drawer.
- **Long-press app menu:** Native Android app shortcuts + App Info / Uninstall / Categorize / Hide.

**Exit Criteria:** Smooth daily app launching, page management, A–Z top-strip drawer, bottom-bar auto-seeded categories, and hidden apps.

---

## Phase 2 — Folders & Essential Gestures
**Goal:** Grouping and core muscle-memory interactions.
- **Home Folders:** Drag-to-create, rename, and organize icons.
- **Dual Manual Folder Resizing:**
  - Resize **folder footprint** on the home grid (1×1 up to custom spans).
  - Resize **open folder popup grid** (custom rows × columns).
- **Folder Cover Options:** Standard preview, **minimalist glyph**, or **custom icon**.
- **Core Gestures:**
  - **Double-tap empty home space → Lock screen** (`AccessibilityService`, biometric-safe).
  - Swipe down → System notification shade.
  - *(Advanced icon/folder swipe-up secondary actions kept lightweight/optional so UI stays intuitive.)*

**Exit Criteria:** Flexible folders (both footprint and popup resizing) + reliable biometric-safe double-tap lock.

---

## Phase 3 — Visual Customization Engine (Minimalist / Material / Frosted)
**Goal:** Cohesive visual personalization without cluttered settings.
- **Surface Style Presets:** **Minimalist** (default), **Material** (Material You), and **Frosted** (translucent glass).
- **Icons:** 3rd-party icon pack discovery (`<queries>`) + default-mode Material You themed icons + per-app override.
- **Icon Shape & Size:** Mask shapes (circle, squircle, rounded square, etc.) + size scale.
- **Font Shape & Size:** Curated built-in fonts (+ optional `.ttf`/`.otf` import later), font size scaling, and label visibility toggle.

**Exit Criteria:** Switching Minimalist/Material/Frosted, icon packs, shapes, sizes, or fonts updates home, dock, folders, and drawer consistently.

---

## Phase 4 — 3rd-Party Widgets & Built-In Widget Library (v1)
**Goal:** Combine Android's widget ecosystem with theme-matched built-in tools.
- **3rd-Party & System Widgets:** `AppWidgetHost` + `ACTION_APPWIDGET_BIND` flow, move, and tablet/phone responsive resizing (`SizeF`).
- **Built-In Theme-Synced Widgets (v1):**
  1. **Clock Widget:** Digital & Analog toggle; tapping opens **system Clock app**.
  2. **Quick Actions Pane:** **Torch** (`CameraManager`), **Android System Settings**, and **Lock Screen**.
  3. **Scribble Pad:** **Typed quick notes** that **persist across reboots and lock/unlock cycles**.

**Exit Criteria:** Both 3rd-party widgets and all 3 built-in widgets work reliably across lock/unlock and device restarts.

---

## Phase 5 — Optional Time-Based Wallpaper Engine
**Goal:** Simple, intuitive local wallpaper rotation.
- Local image folder selection via SAF (`OPEN_DOCUMENT_TREE`).
- Two clean modes: **Day / Night** schedule and **Interval rotation**.
- Apply to **Home**, **Lock screen**, or **Both**, plus optional subtle legibility scrim.

**Exit Criteria:** Reliable background rotation from the chosen local folder without complex configuration.

---

## Phase 6 — Notification Stack, Polish & Multi-Device Backup
**Goal:** Advanced awareness features and multi-device portability.
- **Done:**
  - Portable JSON export/import backup of Phone & Tablet layouts, categories, folders, and preferences (`LauncherBackupManager`).
  - Release signing config + GitHub Actions CI release workflow.
  - Opt-in `NotificationListenerService` (`ShelfNotificationTracker`) and **Left Shelf** Notifications card.
  - Device-local **Layout Profiles** (`LayoutProfileStore`, multiple named profiles per orientation).
- **Deferred to future builds *(not in Build 51)*:**
  - Notification **dots / unread badges** on Home, Dock, Folder, and Drawer icons.
  - Optional **Biometric Gate (`BiometricPrompt`)** for Hidden Apps.
- **Discarded *(owner decision, 2026-12-24)*:**
  - **Notification Stack Built-In Home Widget** — already lives on the Left Shelf; duplicating it as a Home widget loses Shelf card value.
  - **Optional swipe-up secondary launch actions** on Home/Dock icons or folders — clashes with generic launcher gestures.
  - **Automatic quick undo / layout snapshot** before experimenting or shrinking grids — not needed (Layout Profiles cover this).

**Status:** Phase 6 is largely closed; active development continues through post-roadmap builds (`v0.9.x`, Build 51+ widgets & Shelf upgrades, Build 52 candidate: **Nothing-inspired theme**).


## Premium refinement / drag reliability — Build 2 (2026-12-05)

Approved PD-01–PD-06 in REQUIREMENTS.md are implemented. Debug packaging and in-place install are authorized; automated and runtime acceptance are explicitly deferred. Keep notification/backup work in its existing future phase. This release preserves the owner's custom categories and Other bucket.

Next acceptance: select owner-manual or automated/device testing when the owner decides; validate cross-page apps/folders/widgets, search/IME, category navigation, themes and reduced effects before marking this refinement device-verified.


## Build 3 visual follow-up (2026-12-05)

B3-01–B3-07 address owner feedback: light Frosted material, settings/search/organizer corrections and five digital/four modern analog clock additions. Cross-page drag retained; owner reported widget/folder moves worked. Acceptance remains owner-pending; tests explicitly deferred.


## Build 4 (2026-12-05)

B4-01–B4-08 consolidate reusable glass/inactive/selected roles and crisp typography; expand category icons; refine home/settings chrome; add photo tap directions, double-tap viewing and manual slideshow mode. Owner authorized Debug install plus commit/push. Automated/runtime acceptance remains deferred.

---

## v0.3.0 Build 5 — UI Refinements & Minimal Mode (2026-12-06)

Implements the three drawer UI refinements (`Edit Category` bordered Save pill, concentric `A–Z`/`Categories` segmented roundness, rounded Category three-dot trigger & menu) and the reversible four-screen Minimal Mode & timed Focus shell (`MM-01`–`MM-06`). Unit tests (29/29) pass and Debug APK v0.3.0 Build 5 is installed & UI-verified in-place on Pixel 6a.

## v0.6.7 Build16 — Frosted material follow-up (2026-12-09)

**Status:** Implemented, signed Release installed on primary profile; owner accepted the current result and authorized integration into main.

FG-01–FG-05 replace the rejected Builds14–15 smoke treatment with prepared diffused wallpaper material, wallpaper-wide coherent ink, shadow-free text and synchronized source/material/palette/dim updates. Automatic/manual/provider rotation uses the existing common engine; dim preference changes rebuild retained images. Other features and usage calculations are unchanged.

**Evidence:** Final APK SHA-256 `7958F03C007557776B213AA22862F1196B2F2D9A0890B994B586C8F0A27AD979`; signed v0.6.7/code16 installed in place; focused current bright-screen inspection and owner merge approval. No final Build16 tests/lint or controlled scheduled-rotation checks. Broader wallpaper acceptance and revised contrast/material tests remain deferred. See PHASE-LOG.md for the complete handoff; source integration recorded by Git history.
### Main integration — 2026-12-09

Merged owner-approved Frosted branch `fix/stable-frosted-material` into `main` with a merge commit. Implementation commit: `a7bbfe4` (`Fix Frosted glass material and synchronize wallpaper contrast`). Current baseline: v0.6.7/code16. Documentation synchronized; final installed artifact identity unchanged. Tests/lint and controlled automatic-rotation coverage remain deferred as documented. Owner authorized the subsequent push to origin/main. No APKs, signing material, personal captures or local reference images included.
## NP-08 patch — v0.6.8 / code16 (2026-12-10)

**Status:** Implemented, same-key incremental install completed, owner accepted the light-glass improvement and authorized branch commit/push. VersionCode16 retained explicitly. Supplied current examples support owner acceptance; old image5 excluded. No new tests/lint, formal release publication or main merge in this handoff. Main baseline remains v0.6.7/code16. Next-build NP01–NP07 remain planned/unimplemented; wallpaper-flicker review remains conditional and separate.

## v0.7.0 Build17 — NP01–NP07 polish and settings (2026-12-10)

Implementation complete on `feat/launcher-polish-settings` from the accepted NP08 patch; signed Release review APK assembled; package identity/signature/four ABIs/no added permissions verified. Covers responsive builtin widgets, coherent feedback, inline wallpaper status, favourites/Previous, gesture continuity and a dedicated full-screen settings route/app icon. Existing themes and NP08 glass retained. Installation and all testing/runtime acceptance are deferred; no commit, push, main merge or publication requested. Main and the installed phone package are unchanged. See [NEXT-BUILD-CHECKLIST.md](NEXT-BUILD-CHECKLIST.md) for implementation details and pending scenarios; [PHASE-LOG.md](PHASE-LOG.md) will hold the final package identity.

Final Build17 APK: `.artifacts/np01-07-polish/BoringLauncher-v0.7.0-build17-review.apk`; 54148878 bytes; SHA256 `7D6ACF9D118EDE651853C04EDA409C04C139632AC088461F95FA087C5A19BE90`. Installation/testing deferred. Detailed package evidence: [PHASE-LOG.md](PHASE-LOG.md).

---

## BoringLink Companion App Roadmap (`:utility:link-contract` + `:boring-link`)

**Architecture Rule:** `BoringLauncher.apk` remains strictly offline (zero `INTERNET`, SMS, Call Log, Contacts, or Location permissions). Multi-device networking lives solely in the companion APK `BoringLink.apk` signed with the same release key for signature-protected local IPC ([docs/boringlink/README.md](./boringlink/README.md)).

- **Phase 1 — Frictionless MVP ✅ (`v0.1.0`–`v0.1.1`, 2026-12-29):**
  - QR / paste pairing (`NsdManager` mDNS + saved Tailscale/WireGuard peers), mutual-pinned TLS 1.3, `LinkNetworkPolicy` (`LAN_ONLY` default + opt-in `LAN_AND_PRIVATE_VPN`, cellular `rmnet`/`clat` exclusion), battery status, Share sheet links/text/files (`Downloads/BoringLink`), manual **Send Clipboard** Quick Settings tile, and opt-in BoringLauncher JSON backup/restore sync via `BoringLinkSyncProvider`.
- **Phase 2 — Opt-In Daily Integration ✅ (`v0.2.0`, 2026-12-29):**
  - Opt-in notification mirroring / remote dismiss / inline reply (`LinkNotificationListener` + per-app exclude list + **Mirrored Notifications** feed), Do Not Disturb sync (`DndSyncMonitor` with 2.5s echo-loop suppression + peer DND chip), opt-in Call & SMS/OTP forwarding (`CallAndSmsMonitor` + `Copy OTP` + optional `READ_CONTACTS` names), and direct OEM keep-alive battery/autostart helpers.
- **Phase 3 — Zero-Disk SMS/OTP & Optional Power User Mode (Shizuku — Planned):**
  - **First change:** Zero-disk-storage for incoming SMS / OTP alerts (`SMS_ALERT`) — stop writing SMS bodies or OTP codes to `boring_link_transfers.json`, keep alerts notification/RAM-only with 1-tap `Copy OTP`, and scrub legacy `TransferKind.SMS` entries on upgrade.
  - Opt-in **Enhanced Mode (Shizuku)** under *Settings → Advanced* for automatic background clipboard sync (ignoring `ClipDescription.EXTRA_IS_SENSITIVE`, debounced, per-app exclusions), graceful fallback to the manual Quick Settings tile when Shizuku stops after reboot, and optional 1-tap Shizuku permission grant helper.
- **Future Backlog (Post-Phase 3 Candidates):**
  - Remote media playback control across paired devices, experimental hotspot prompt helper, and multi-tablet OEM keep-alive soak pass (OnePlus Pad Go / Xiaomi tablet).
  - Manual GitHub Actions APK pipeline (`workflow_dispatch` refinement/verification to pull signed `BoringLink.apk` & `BoringLauncher.apk` on demand as workflow artifacts or Releases after thorough testing), `KEYSTORE_*` secret verification, and open-source `LICENSE`.
