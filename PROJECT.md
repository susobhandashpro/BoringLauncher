# BoringLauncher — Project & Architecture Handoff Hub

> **Multi-App Repository (`main`)** — Houses three standalone Android apps in one shared repo: **BoringLauncher** (`:app`, `v0.9.46` / Build 65), **BoringWidgets** (`:boring-widgets`, `v0.13.0` / Build 13, merged from `experiment/standalone-widgets`), and **BoringLink** (`:boring-link`, `v0.2.0` / Build 3), with modular on-demand and tagged builds in `.github/workflows/`.


> Living project brief designed so any developer or new AI thread can immediately understand the app vision, tech stack, implemented builds, pending backlog, and engineering constraints.

---

## 1. App Vision & Core Principles

**BoringLauncher** (`com.susobhandash.boringlauncher`) is a fast, distraction-aware **Android 14+ (API 34+)** Phone and Tablet launcher written cleanly in Kotlin & Jetpack Compose. It combines two intentionally separated launcher modes inside one cohesive app:

1. **Regular Launcher Mode (`HomeShellScreen`):**
   - Multi-page adaptive grid + configurable dock (`Phone` & `Tablet` stored independently), dynamic Left-of-Home **Shelf** (`-1` page), gesture navigation, expandable folders with customizable shapes/backgrounds, and an organized App Drawer (`A–Z` with curved scrub rail + swipeable `Categories` + Android 15+ `Private Space` + `Hidden` apps).
   - Five distinct surface aesthetics (**Minimalist**, **Material**, **Fluid Expressive**, **Frosted**, **Neon**), 3rd-party icon packs (including Icon Pack Studio), bundled `Montserrat` / `Poppins` + custom `.ttf`/`.otf` fonts, live wallpaper blur, offline Wallpaper Engine (SAF local folders & Muzei/Backdrops), 3rd-party `AppWidgetHost` support, **Swipeable Widget Stack** containers, and rich built-in widgets.
2. **Minimal & Focus Mode (`MinimalShell`):**
   - Pure AMOLED `#000000` (Dark) and eggshell cream `#F5F2EA` (Light) 4-screen matte launcher with a subtle burnt-orange accent:
     - **Screen 1 (`Clock & Sound`):** Clock, centered compact week strip, equal-width `Media | Ring` switcher directly above enlarged rotary volume dial, and matching vertical `Ring | Vibrate | Silent` sliding capsule toggle.
     - **Screen 2 (`Essentials & Tools`):** `6/9` quick app links, 7-segment monotonic Stopwatch with laps, 4-tile utility row (**Torch**, **Settings**, **Calculator**, **Lock**), synced **Quick Scratchpad** (shared with Shelf notes), and **Daily Top-3 Checklist**.
     - **Screen 3 (`Apps & Notifications`):** Borderless swipeable active notification card stack + typographic A–Z app list with section scroll haptics.
     - **Screen 4 (`Appearance, Usage & Focus`):** Light/Dark theme switch, today's screen-time summary, timed **Focus Mode** (Expressive wavy progress bar, immersive status bar hiding, semantically concealed notifications, non-tappable status pill, 2s completion confetti), and **Smart Auto-Rules** (zero-location time & charging schedules).
3. **Zero-Network Privacy Guarantee:**
   - Strictly **offline** (`INTERNET` and location permissions are **not** declared in `AndroidManifest.xml`).
   - All layouts, notes, usage summaries, media controls, auto-rules, and `.json` backup/restore stay completely on-device.

---

## 2. Tech Stack & Build Environment

| Layer | Technology / Version (`gradle/libs.versions.toml` & `app/build.gradle.kts`) |
| --- | --- |
| Language & JVM | Kotlin `2.4.10`, Java 17 target |
| Android SDK | `minSdk = 34` (Android 14), `targetSdk = 36`, `compileSdk = 37` |
| Gradle / AGP | Gradle `9.6.0` wrapper, AGP `9.4.0`, KSP `2.3.10` |
| UI Framework | Jetpack Compose (BOM `2026.09.00`), Material 3 `1.5.0` (Expressive APIs), `material-icons-extended` `1.7.8` |
| Persistence | Room `2.8.5` (`BoringDatabase` **version 8**, exported schemas), Preferences DataStore `1.1.7` |
| Background & Lifecycle | WorkManager `2.12.0`, Lifecycle Runtime/Compose `2.11.0`, Coroutines Android `1.10.2` |
| Current Source Build | `versionName = "0.9.24"`, `versionCode = 43` (merged to `main` in `72fc307`, pushed to `origin/main`, installed on Pixel 6a `user 0`): uniform `140.dp` expanded Dynamic-Island card height (`1036×325 px` across all card types, zero height jump/flick on swipe) with aligned headings, Honor/Image 2-style Music & waveform Timer/Stopwatch/Recorder cards, persistent `COMPACT_PILL` for ongoing activities, Android 16+ `ProgressStyle` / Live Updates rendering, `Unified black` / `Active theme` setting, and `IMPORTANCE_HIGH` alert fix; `67/67` unit tests (`19` suites), `lintVitalRelease`, signed `:app:assembleRelease` (`55,232,554` bytes, SHA-256 `FDEA3604F131763694B144E42AFC0F82D8AEE2EA133D07A62C6AF367EBB6B991`), and Pixel 6a 3-card height checks passed. |

---

## 3. Codebase Map (`app/src/main/java/com/susobhandash/boringlauncher/`)

| Package / File | Responsibility |
| --- | --- |
| `BoringApplication.kt` | App-level manual DI container (`preferencesRepository`, `database`, `iconPackManager`, `installedAppsRepository`, `workspaceRepository`, `widgetHost`, `torchController`, `wallpaperEngine`, `usageStatsRepository`, `appLockManager`, `minimalSoundController`, `mediaPlaybackController`, `backupManager`). |
| `MainActivity.kt` | Single-task `HOME` activity switching between `MinimalTheme`/`MinimalShell` and `BoringTheme`/`HomeShellScreen`; enforces `AppLockManager` launch PIN gating (`AppLockPinUnlockDialog`), SAF launchers, widget bind/configure, high-refresh-rate selection, and `SmartAutoRuleEvaluator` power/time loop. |
| `PinShortcutActivity.kt`, `ShareLinkActivity.kt` & `AppLockGateActivity.kt` | `CONFIRM_PIN_SHORTCUT` activity handling browser/app shortcut pinning (`PlacementItemType.SHORTCUT`) without premature dismissal, `ACTION_SEND` `text/plain` `ShareLinkActivity` saving browser URLs to Link Notes, plus translucent `AppLockGateActivity`. |
| `core/model/` | Pure Kotlin models & solvers: `DeviceProfile`, `HomePlacementSolver`, `AppCategoryMapper`, `DockCustomization`, `FolderAppearance`, `FrostedContrast` (`FrostedContrastSolver`), `BubbleClockPalette` (`BubbleClockPaletteResolver`), `VisualCustomization`, `WallpaperModels`, `MinimalModels` (`DailyChecklistItem`, `MinimalChecklistCodec`, `AppTimeLimitRule`, `AppTimeLimitCodec`, `PinHashHelper`), `SmartAutoRules`, `InstalledApp`. |
| `data/db/` | Room `BoringDatabase` (v1–v8 migrations), `LauncherDao`, and entities (`HomePlacementEntity` including `SHORTCUT` & `SEARCH`, `FolderEntity`, `FolderItemEntity` supporting `APP` & `SHORTCUT`, `AppCategoryEntity`, `AppOverrideEntity`, `ScribbleNoteEntity`, `WidgetStackItemEntity`). |
| `data/preferences/` | `LauncherPreferencesRepository` (DataStore) + `CustomFontStorage` (local `.ttf`/`.otf` storage & Base64 backup helpers) + salted App Lock PIN storage. |
| `data/backup/` | `LauncherBackupManager` — versioned portable `.json` export/import across Regular + Minimal setups (`dailyChecklist` & `appTimeLimits` included), Phone + Tablet grids, pinned shortcuts (including inside folders), widget stacks, scribbles, categories, and custom fonts. |
| `data/apps/` & `data/icons/` | `LauncherApps` multi-profile discovery (`Private Space` aware), dynamic + pinned shortcuts (`shortcut_icons/` disk cache), `IconPackManager` (full-bleed adaptive icon shape rendering + `appfilter.xml` parsing via `AppFilterParser`). |
| `data/wallpaper/` | `WallpaperEngine`, `WallpaperPlanner`, `WallpaperRotationWorker` (Manual auto-reset + SAF Local folders + Muzei/Backdrops hub + blurred Frosted backdrop generator). |
| `data/notifications/` & `data/usage/` & `data/media/` | `ShelfNotificationTracker` (`NotificationListenerService` for notification stacks), `UsageStatsRepository` (`UsageStatsAggregator` + `ForegroundPackageTracker`), `AppLockManager`, `MediaPlaybackController`. |
| `data/widgets/` & `data/workspace/` | `LauncherWidgetHost`, `WidgetFootprintCalculator`, `LauncherWorkspaceRepository`. |
| `system/` | `AppLockMonitorService` (Usage-Access outside-launcher App Lock monitor without Accessibility), `BoringDeviceAdminReceiver` (`force-lock` Device Admin screen lock avoiding Accessibility), `BoringAccessibilityService` (optional Notification Shade swipe fallback only), `MinimalSoundController` (`AudioManager` / DND Policy), `TorchController`, `MinimalSystemActions` (`openDefaultBrowserSearch`). |
| `ui/home/` & `ui/shelf/` & `ui/folders/` & `ui/drawer/` | Home grid/dock/immediate-hold quick options/drag-drop/edge-resize, Left Shelf (`LeftShelfPage`), hero Folders, Categorized & A–Z Drawer with curved letter rail & `CategoryOrganizerSheet`. |
| `ui/minimal/` | Four-screen Minimal & Focus experience (`MinimalShell`, `MinimalClockSoundScreen`, `MinimalEssentialsScreen`, `MinimalAppsScreen`, `MinimalFocusScreen` with per-app limits, `MinimalComponents`, `MinimalTheme`). |
| `ui/widgets/` | `BuiltinWidgets` (`Search`, `Clock`, `QuickActions`, `ScribblePad`, `PhotoSlider`, `NextWallpaper`, `MediaPlayer`, all-apps `ScreenTime`), `CoffeeTrackerWidget`, `BuddyWidgets` (`BUDDY_PLAYGROUND`), `LinkNotesWidget` (`LinkNotesWidgetCard` + `LinkNotesManagerDialog`), `ClockWidgetFaces`, `ReferenceClockFaces` (`Bubble Time`, `Bold Day`), `HostedAppWidgetCard`, `WidgetStackCard`, `WidgetPickerSheet`, `WidgetActionSheet`. |
| `ui/settings/` & `ui/theme/` & `ui/components/` | `LauncherSettingsSheet` (including `App Lock PIN`), `BuddySettingsSection`, `AutoMinimalRulesSection`, 5 surface themes + Frosted/Neon shaders (`BoringTheme`, `BoringSurfaceEffects`, `LauncherSurfaceRoles`), `BoringHaptics`, `AppActionSheet`, `ShortcutComponents`, `AppLockPinDialogs`. |

---

## 4. What's Done vs. What's Pending

### Done (Baseline `v0.6.4` — Build `13`)
- **Builds `1–4` (`v0.1.0`–`v0.2.2`):** Core Home/Dock/Drawer, Folders, Accessibility lock/notifications, 5 Surface Styles + Frosted glass + Neon glow, Icon Packs, Fonts, Multi-cell drag & cross-page drop, Left Shelf, Photo Slider (manual + autoplay + viewer), Clock faces (10 Digital + 9 Analog), 48 category icons, Android 15 Private Space support.
- **Build `5` (`v0.3.0`):** Regular Drawer pill/tab/menu refinements + complete 4-screen Minimal Mode & timed Focus (`v0.3.0`).
- **Build `6` (`v0.3.1`):** Minimal Clock & Sound width/dial polish, Swipeable Notification Card Stack on Screen 3 & Focus, 2-second Focus-complete confetti celebration, and full `.json` Export/Import Backup & Restore.
- **Build `7` (`v0.4.0`):** Shelf 3rd-party widget `S/M/L/XL` resize fix + persistent Up/Down reorder, Focus Material 3 Expressive wavy progress bar (`LinearWavyProgressIndicator`), Focus immersive status-bar hiding, new offline **Next Wallpaper**, **Media Player**, **Screen-Time Budget** widgets, **Smart Auto-Rules** (time + charging schedules), and **Swipeable Widget Stack** container (Built-in + 3rd-party widgets with Room v7 `widget_stack_items`).
- **Build `8` (`v0.5.0`):** Adaptive + Pixel Monochrome **Capsule Stack & B-Dot** app icon (`mipmap-anydpi-v26`), Screen 1 enlarged Dial with equal-width `Media | Ring` and unified horizontal/vertical sliding segmented controls (`MinimalTheme`), Screen 2 `Lock` utility tile + synced **Quick Scratchpad** + **Daily Top-3 Checklist** (DataStore + JSON backup), Screen 4 declutter (`Backup & Restore` kept in Regular Settings), app-wide subtle haptics (`BoringHaptics`: A–Z section boundary scroll ticks, page/stack/card flips, Dial detents & bounds, Settings switches/accordions), and `29/29` unit tests passing.
- **Build `9` (`v0.6.0`):** Theme-synced **Search** widget dispatching to default browser (`openDefaultBrowserSearch`), browser **Add to home screen / shortcut link** support (`PinShortcutActivity`, `PlacementItemType.SHORTCUT`), **Focus Mode per-app daily limits + shared Launcher App Lock PIN**, **Digital Wellbeing usage-parity fix**, **all-apps Home Screen-Time widget**, **immediate hold quick-actions** on Home/Dock folders, icons & widgets, centered bottom pagination dots alignment, and Pixel-style **Bubble Time** + upgraded quirky **Bold Day** clock faces.
- **Build `10` (`v0.6.1`):** Signed **Release** build (`app-release.apk`, GPay-safe non-debuggable), **bottom Search widget IME jitter fix**, full-bleed **App Icon Shape** rendering (`renderShapeReadyIconBitmap`), optional **Adaptive Smoked Frost** over bright/diagonal wallpapers, **Muzei (Backdrops)**-only integration + **`Manual` wallpaper auto-reset** & zero-leak backdrop sync, **pinned shortcut folder grouping** (`BoringDatabase` v8 `MIGRATION_7_8`, `FolderTile`, `FolderPopupDialog`, `ShortcutActionSheet`), **Usage-Access outside-launcher App Lock** (`AppLockMonitorService` + `ForegroundPackageTracker`, replacing Accessibility window monitoring), and `32/32` unit tests passing.
- **Build `11` (`v0.6.2`):** Incremental signed **Release** update implementing **Option B Adaptive Frosted Contrast** (`FrostedContrastSolver`, `FrostedLayerState`, `ProvideFrostedSurfaceContrast`): preserves pearlescent Frosted glass with crisp dark ink (`#141822`) and light-safe accents over cream/bright/patterned wallpapers, propagates `Home Readability Dim` (`wallpaperScrimAlpha`) into `FrostedGlassBackdropLayer`, strengthens `Adaptive Smoked Frost` smoke depth without white `cardFill` washout, syncs Dock/Drawer/Folder/Widget/Clock/Shelf contrast locally while keeping Dark Mode Sheets intact, and `40/40` unit tests passing.
- **Build `12` (`v0.6.3`):** Signed **Release** build (`BoringLauncher.apk`) delivering wallpaper-derived **Bubble Time** clock palette (`BubbleClockPaletteResolver`), reactive **Left Shelf Notification Access** (`NotificationManager.isNotificationListenerAccessGranted`, `requestRebind`, `ON_RESUME`), **Muzei (Backdrops) persistence & translucent Frosted fallback** (`WallpaperSyncDecider`, `FrostedGlassBackdropLayer`), **`12`-row Phone / `14`-row Tablet** Home grids with dense-row icon scaling, **2-second auto-hiding** bottom page indicators & drawer arrow, **edge-to-edge bottom gesture navbar fill** in expanded App Drawer (`A–Z` & `Categories`), and `48/48` unit tests passing.
- **Build `13` (`v0.6.4`):** Signed **Release** build (`BoringLauncher.apk`) merging `exp/device-admin-lock` after Pixel 8 acceptance: GPay-safe minimal `<force-lock />` **Device Admin Lock** (`BoringDeviceAdminReceiver`, `ScreenLockPlanner`) replacing mandatory Accessibility lock, `EXPAND_STATUS_BAR` shade fallback + one-tap deactivation, **non-blocking Muzei/Backdrops sync + wider Next Wallpaper live preview thumbnails** & `Open Muzei` source shortcut, **Digital Wellbeing parity fix** (`midnightContinuationEligible` + `CATEGORY_HOME` exclusions), and `53/53` unit tests passing.

### Pending (Logged in [docs/NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md))
- **Pending Future Work:** Notification dots/unread badges and optional Biometric Gate for Hidden Apps logged in [docs/NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md). *(Buddy flagship companion & Phase B behind-widget pass delivered in Builds 63–65.)*

---

## 5. Documentation & Build Quick Reference

- Full requirements: [docs/REQUIREMENTS.md](./docs/REQUIREMENTS.md) & [docs/MINIMAL-MODE-PLAN.md](./docs/MINIMAL-MODE-PLAN.md)
- Roadmap & historical delivery log: [docs/ROADMAP.md](./docs/ROADMAP.md) & [docs/PHASE-LOG.md](./docs/PHASE-LOG.md)
- Active backlog & Build 8 specs: [docs/NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md)
- Local build & GitHub Actions release workflow: see [README.md](./README.md) & [.github/workflows/release.yml](./.github/workflows/release.yml)


## Build 14 — Frosted follow-up (2026-12-09)

Implemented on `fix/stable-frosted-material`: appearance-stable glass/ink, sampled RGB contrast veil, shadow-free typography, coordinated wallpaper snapshots with callback coalescing/stale-publication protection. Scheduled rotation continues through the same WallpaperEngine path. Signed v0.6.5/code14 installed in place on primary profile. Owner visual/automatic-rotation acceptance and revised contrast tests remain pending; see docs/PHASE-LOG.md and docs/NEXT-BUILD-CHECKLIST.md. No data/schema/backup/application-ID or permission changes. No commit/push/merge for this delivery.

## Build 15 — Frosted film correction (2026-12-09)

On `fix/stable-frosted-material`, corrected ambient RGB fallback protection and reduced duplicate dark films while retaining stable polarity, shadow-free text, source-image caching and automatic snapshot updates. v0.6.6/code15 signed Release assembled and installed on primary profile; focused current-screen capture shows wallpaper colour through the panels. Different wallpaper from the earlier blue reference means no controlled blue comparison or scheduled-rotation acceptance is claimed. Usage behavior unchanged by owner direction; no new permissions, database changes, commit/push/merge or automated tests/lint.
## Build16 — Reference-led glass material (2026-12-09)

New `data/wallpaper/FrostedMaterialRenderer.kt` prepares both material families from the retained source on IO: dim once, thin film, linear-light luminosity compression while retaining spatial colour. Wallpaper-wide polarity and inherited foreground contrast replace the rejected fixed-white-text smoke strategy. `FrostedWallpaperSnapshot` carries raw image, prepared light/dark images, palette and applied dim; a preference observer rebuilds the material on dim changes. Manual/scheduled/provider updates retain the same coalesced publication path. v0.6.7/code16 installed on primary profile; owner turned home dim off and agent retained it. Focused current bright-screen inspection completed, broader rotation/appearance acceptance pending. No tests/lint, usage changes, new permissions, data reset, commit/push/merge.
### Build16 owner acceptance — 2026-12-09

Owner accepted the current Frosted result and authorized merge of `fix/stable-frosted-material` into main after documentation synchronization. Current delivery is v0.6.7/code16; release identity, signer, data and installed package unchanged by the merge step. Scope FG-01–FG-05 is documented in REQUIREMENTS/ROADMAP/checklist. Broader rotation and automated coverage remain explicitly deferred; owner additionally authorized pushing origin/main after merge.
### Main integration — 2026-12-09

Merged owner-approved Frosted branch `fix/stable-frosted-material` into `main` with a merge commit. Implementation commit: `a7bbfe4` (`Fix Frosted glass material and synchronize wallpaper contrast`). Current baseline: v0.6.7/code16. Documentation synchronized; final installed artifact identity unchanged. Tests/lint and controlled automatic-rotation coverage remain deferred as documented. Owner authorized the subsequent push to origin/main. No APKs, signing material, personal captures or local reference images included.
## NP-08 installed trial — 2026-12-10

Accepted main/release baseline remains v0.6.7/code16. Owner-review trial **v0.6.8/code16** installed in place on primary profile from `fix/light-frost-translucency`. Only light-glass floor/film/fallback and paired dark secondary ink changed; accepted dark output and other functionality retained. No automated tests/lint or appearance checks; owner will assess before authorizing a proper release. No commit/merge/push/publication. Explicit owner exception retains versionCode16 for this trial; do not treat it as the normal release increment policy.
### NP-08 accepted patch — 2026-12-10

Owner accepted v0.6.8/code16's light-glass improvement after personal phone review and requested docs/commit/push on `fix/light-frost-translucency`. Supplied current screenshots show light-glass visibility on several wallpapers; image5 was explicitly identified as an old pre-patch capture and excluded. Preserve the same installed signed artifact and retained code16. No new formal release, main merge, build/install or automated verification requested by this source-handoff step. Main baseline remains v0.6.7/code16 pending separate integration. NP01–NP07 stay planned/unimplemented; dark appearance, usage and wallpaper-flicker scope unchanged.

## Build17 implementation handoff — 2026-12-10

Current source is v0.7.0/code17 on `feat/launcher-polish-settings`, based on accepted NP08 e2397e6. NP01–NP07 implementation is complete; installation and testing remain deferred. Last accepted phone package remains v0.6.8/code16; main is unchanged at v0.6.7/code16. No commit/push/merge authorized for this cycle.

`WallpaperLibrary` is a bounded device-local SHA256 image store with atomic metadata, current/previous and24 favourites within64MiB. Engine-owned widget action state provides shared busy/Applied feedback; the common successful-apply path covers rotation. Saved copies do not enter Room or the existing JSON backup. System wallpaper IDs prevent a stale copy being offered as current after an external replacement. `WallpaperLibraryControls` is shared by the Next overflow and Wallpaper settings. Existing Frosted snapshot/renderer, source scheduling and usage calculations remain intact.

`LauncherSettings` is an exported MAIN/LAUNCHER activity alias targeting MainActivity, which routes it to the same full-screen settings used by Home. HOME intents clear the entry route. Existing callbacks/launchers are reused, category scroll state retained, and Minimal selection preserved through dismissal/picker completion. Drawer/folder motion now tracks direct progress, including predictive Back and shared backdrop blur; native haptics coalesce nested feedback. Full scope, implementation decisions and deferred owner checks are recorded in [NEXT-BUILD-CHECKLIST.md](docs/NEXT-BUILD-CHECKLIST.md).

Final Build17 APK: `.artifacts/np01-07-polish/BoringLauncher-v0.7.0-build17-review.apk`; 54148878 bytes; SHA256 `7D6ACF9D118EDE651853C04EDA409C04C139632AC088461F95FA087C5A19BE90`.
Updated Build17 follow-up APK (wallpaper Previous/preview grid fix + Drawer `Folders` view with configurable `2×2`/`3×3` previews & full-screen open folders): `app/build/outputs/apk/release/BoringLauncher.apk`; 54329102 bytes; SHA256 `00F5D5314BE34720CBCE090231E8B3694D7C78EF3CBFBEE069CB8AC411DF84AA`. Owner install/testing pending. Detailed package evidence: [PHASE-LOG.md](docs/PHASE-LOG.md).


## Build18 implementation handoff — 2026-12-11

`v0.8.0` / `versionCode = 18` (merged from `feat/launcher-polish-settings` into `main` after owner phone verification): expanded dock limits (`8` Phone / `11` Tablet), persisted Photo Slider indices/URIs + anti-flicker runtime store + `25% / 50% / 25%` tap zones, fixed Next Wallpaper widget trailing spacing/cropping, added 6 new analog clock faces (`Cushion Chrono`, `Rams Dial`, `Chrono Rings`, `Eclipse Dial`, `Skeleton Pulse`, `Radar Sweep`), 6 Android-inspired folder shapes (`Teardrop`, `Pebble`, `Clover`, `Arch`, `Scallop`, `Hexagon`), interactive `Rotary Dial` folder mode, and Shelf battery icon + `free/total GB` storage + live Used RAM tile. `testDebugUnitTest` (`55/55` across `16` suites), `lintVitalRelease`, and signed `:app:assembleRelease` (`54,411,026` bytes, SHA-256 `7B049DA1E455B8A44AD1360739ED06EDDF1031ECC69DE52419285EF7087A3A27`) passed and owner confirmed on-device. Build 19 backlog logged in [NEXT-BUILD-CHECKLIST.md](docs/NEXT-BUILD-CHECKLIST.md).

## Build19 planning review — 2026-12-11

Requirements and proposed implementation sequence for offline usage intelligence and the cutout-aware status pill are recorded in [NEXT-BUILD-CHECKLIST.md](docs/NEXT-BUILD-CHECKLIST.md#build-19--requirements-review--proposed-implementation-plan-2026-12-11). This is an unapproved planning draft; baseline remains v0.8.0/code18. Owner clarified cross-app capsule visibility: charger/timer/new-notification previews expand for2 seconds, then collapse; tap expands details. Both features must be independent native libraries for future extraction into two utility apps. Design/testing opt-ins and detailed policies remain open. No Build19 source, build, test, installation or source-control delivery performed.

Build19 scope clarification: status pill is Regular-mode-only, including cross-app display; completely absent in Minimal/active Focus mode. Music playback and Zomato/Swiggy/Instamart/Blinkit delivery notifications are required sources. Order detail is limited to locally exposed notification/Live Update data; no network integration or universal provider compatibility claimed. See checklist P08–P12.


## v0.9.0 Build19 — Usage & Status Pill

Build19 adds independent native utility libraries for local usage intelligence and a cross-app activity capsule. Open Settings → Usage & Status Pill to enable each feature and grant its optional access. Usage history offers time/visit rankings,7/30-day patterns and coverage-aware trends; it is retained locally for90 days. The pill previews charging, music, supported timers, notifications and exposed delivery updates for2 seconds, supports manual expansion and controls, and disappears completely in Minimal/Focus. Both components are structured for future standalone apps.

Signed Release compiled and package identity/signature/four ABIs inspected. Owner installation/testing pending; no Build19 tests/lint/device validation run. Delivery/provider data is conditional on local notifications; camera placement uses safe insets and is not OEM system-UI integration. No INTERNET permission, backend, Accessibility dependency or launcher Room/schema change. Artifact: .artifacts/build19/BoringLauncher-v0.9.0-build19-release.apk (54543334 bytes; SHA256 FFF369E47C4BABB7CC4EF7CBB4B00E0DA3B250A1CE2AB4BF823863CC0550EE82). Setup and acceptance checklist: [NEXT-BUILD-CHECKLIST.md](docs/NEXT-BUILD-CHECKLIST.md).

## v0.9.1 Build20 — Capsule motion & Usage Insights

Build20 replaces conflicting capsule layout updates with one screen-based anchor/morph, adds finger-follow/interruptible fluid interaction, and moves telemetry from inline settings into the optional Usage Insights Home/stack widget. Add it from Home → Add Widget → Usage Insights or Settings → Usage & Status Pill → Add widget. Time/Opens/Rhythm/Trends tabs show colourful charts and partial-history-aware metrics. Existing surfaces/fonts, Room8, saved layouts/history and Regular/Focus policy remain intact.

Signed Release compiled and package/signature/four ABIs checked; no INTERNET/location permission. APK: .artifacts/build20/BoringLauncher-v0.9.1-build20-release.apk (54559718 bytes, SHA256 C6D98803DD48C67A8648DF9FC7C895D7E781AB33C2E2F1EA32AD21C28EC225A6). Original Build19 position jump was reproduced on the connected phone; Build20 installation/runtime/visual acceptance remains with the owner. No unit tests/lint or installation performed. Full evidence and acceptance checklist: docs/NEXT-BUILD-CHECKLIST.md.
## v0.9.10 Build29 — Camera capsule and deliberate panel motion (2026-12-12)

The compact silhouette follows the actual camera cutout path, with icons beside a protected camera core. Expanded content uses the launcher font, material and accent, actual app icons/music artwork, media controls/progress and supplied notification action icons. Optional Camera-area interaction uses the existing Accessibility service without screen reading; ordinary overlay fallback is below the status bar. Both utility libraries remain independent for future apps.

The camera head and detail card have no connecting strip. Panel-local open/close timing is460/360ms with at least220ms partial settling, independent of the phone's global0.5x setting; global settings are unchanged. Reduced Effects and disabled animation still snap. Stable native hosts avoid OS resizing each rendered frame; outside tap, head toggle, chevron and deliberate upward swipe close the panel. Closed detail host is invisible/non-touchable, and Minimal/Focus gating removes both windows.

Pill-only Pixel6a checks: camera alignment, charging/music composition, tap expansion, outside dismissal, head toggle, chevron collapse and upward panel swipe were exercised. Camera-strip downward drag remains unreliable: Android cancelled the stream; scoped gesture exclusion did not establish reliable drag-open. Tap expansion remains available. This is an explicit unresolved interaction, not premium-motion acceptance. External delivery/timer/notification actions, all themes/text sizes, Reduced Effects, other phones and telemetry remain unverified in this session. No unit tests/lint or data clearing. See the phase log for final package and phone evidence.

## v0.9.11 Build 30 (2026-12-12)

Camera-level event previews and rotating app icons, notification tap actions, and compact activity controls. Home overlay transitions use content-layer blur. External wallpaper changes preserve the selected rotation source. Usage Insights has tighter rankings and labels for hourly and daily totals.

Signed release installed in place over Build 29 on the Pixel 6a. Package version verified. Functional and visual testing is pending owner review.

## v0.9.13 Build 32 (2026-12-12)

Restores the camera pill on Home. A transparent, non-interactive application overlay measures the status bar separately from the camera-sized accessibility window. Usage Insights insets the donut stroke and spaces ranking rows 8dp apart. Drawer transitions keep the home widget layer stable, and pull releases settle from the current drag position.

Installed in place on the Pixel 6a. A cropped Home screenshot confirmed the pill with an app icon. Fullscreen playback, drawer motion and both usage tabs await owner review.

## v0.9.14 Build 33 (2026-12-12)

A compact tap opens the lower panel. Swipe horizontally in the open panel to select an activity by ID. Tap an expanded notification to run its default intent. The music title opens the player and the transport buttons control playback independently. Timer, stopwatch and music activity previews can expand downward. Clock entries use their own notification keys, the launcher stopwatch has its own entry, and a media session occupies one player page across playback and pause. The selected player page tolerates a short session interruption during track changes.

Signed release installed in place on Pixel 6a. Package version confirmed. Real three-activity paging, transport and default actions await owner review.

## v0.9.15 Build 34 (2026-12-12)

Google Clock on the Pixel publishes distinct Android 17 MetricStyle notifications for the running timer and stopwatch. Both had empty standard title and text fields and showChronometer=false. Read the typed time-difference metric before filtering empty notifications. Use its countdown direction, monotonic base or paused duration and preserve the source actions. The compact capsule reserves more space around the physical camera.

Signed Build 34 installed in place on Pixel 6a. With the owner's activities running, the Spotify icon was visible left of the camera. A compact tap opened the music panel. Two horizontal swipes showed the Stopwatch and Timer pages with distinct times and controls.

## v0.9.16 Build 35 (2026-12-12)

Adds fidget-spinner inertia and touch-to-catch to Rotary Dial folders, fixes app long-press uninstall (`REQUEST_DELETE_PACKAGES` + `Intent.EXTRA_USER`), shows mini app icons in Usage Insights `Time` & `Opens` tabs, adds `Private Space` to Drawer Categories and Folders views, adds theme-adaptive background pills behind Drawer Folder names, separates Home vs. Drawer icon size (`75%–125%`), and adds swipeable paged folder previews with bottom pagination dots plus an opt-in direct-launch toggle. `testDebugUnitTest` (`55/55` across `16` suites), `lintVitalRelease`, and signed Release (`54,789,202` bytes, SHA-256 `D1DC84E337DD41B4333B88EDD5AA009ABB4F5EAB512873D27A8BF5956FC6C108`) installed in place on Pixel 6a (`--user 0 -r`); promoted as the accepted baseline.

## v0.9.17 Build 36 (2026-12-13)

Adds Accessibility quick-off access in Usage & Status Pill settings (for GPay toggling), makes Quick Actions configurable for all users (1–4 actions from Torch, Settings, Lock, Accessibility Settings, and Minimal Mode with automatic width sizing), adds manual Status Pill X/Y position and width sliders, fixes immediate long-press context menus + uninterrupted drag-to-Home across all 3 Drawer modes (A–Z, Categories, Folders) and Search, adds drag-and-drop auto-add onto Widget Stacks, keeps Status Pill Timer/Stopwatch/Recorder cards expanded until manually dismissed/collapsed, fixes tap-to-open on name/time, upgrades Recorder support, and adds a direct dismiss button beside each Status Pill notification. `testDebugUnitTest` (`58/58` across `17` suites), `lintVitalRelease`, and signed Release (`54,854,734` bytes, SHA-256 `17ACEC22E715B65DEA644A12A2604DF85DB7A083A220DEA76D5D2EFAD4D986EA`) installed in place on Pixel 6a (`--user 0 -r`); owner phone testing pending.

## v0.9.18 Build 37 (2026-12-15)

Adds biometric-safe ephemeral on-demand double-tap screen lock (`WRITE_SECURE_SETTINGS` + `EPHEMERAL_ACCESSIBILITY` in `ScreenLockPlanner` / `BoringAccessibilityService` with ~120 ms `disableSelf()` and 1,000 ms failsafe while preserving other enabled Accessibility services and keeping GPay unblocked), fixes intermittent first-attempt dismissal of browser "Add to Home screen" shortcut modals (`PinShortcutActivity` isolated `taskAffinity` + `singleTop` + `noHistory` removed + 450 ms backdrop guard), and introduces the hybrid **`Link Notes`** built-in widget (`BuiltinWidgetType.LINK_NOTES`, Home & Widget Stack drag-and-drop shortcut capture, `ShareLinkActivity` `ACTION_SEND` `text/plain` share target, visitable links, plain-text **Copy All** / **Export**, and automatic Room v8 / JSON backup parity). `testDebugUnitTest` (`63/63` across `18` suites), `lintVitalRelease`, and signed Release (`55,018,842` bytes, SHA-256 `03E9D82E89B87C857D84DE8CBA266071883F324FCDD7E895E1525F615A12E176`) installed on Pixel 8 User 0 (`--user 0 -r`) with `WRITE_SECURE_SETTINGS` + `ACCESS_RESTRICTED_SETTINGS` granted.

## v0.9.19 Build 38 (2026-12-15)

Adds a 1-tap **`Camera Pill`** Quick Settings tile (`CameraPillTileService` + `Add QS tile` button) using `WRITE_SECURE_SETTINGS` to toggle Camera-Cutout Status Pill Accessibility ON/OFF from anywhere while preserving other Accessibility services, and adds **Auto-pause for payment apps** (`accessibilityAutoPauseEnabled` + `accessibilityAutoPausePackages` in DataStore and JSON backup, searchable picker with suggested payment/banking app selection) that pauses `BoringAccessibilityService` before launching protected apps from BoringLauncher and restores Camera-Pill Accessibility on resume back to Home. `testDebugUnitTest` (`65/65` across `18` suites), `lintVitalRelease`, and signed Release (`55,085,098` bytes, SHA-256 `89141DBCDAFCDD890A715375E06CB96AC1D3A3ACD8CD3DE807789326A0545586`) installed on Pixel 8 User 0 (`--user 0 -r`) and pushed to `origin/main`; `.github/workflows/release.yml` updated for JDK 21 / Android SDK 37 release builds; owner phone testing pending.


## v0.9.20 Build 39 (2026-12-18)

Floats the Home pager indicator & drawer arrow compactly above the Dock without reserving vertical grid height, standardizes `2.dp` widget/expanded-folder cell padding (`FolderTile` no longer forces `aspectRatio(1f)` on expanded square spans like `3×3`), fixes 1-row `Next Wallpaper` title & source truncation, upgrades **`Media Player`** with album art (`MediaMetadata` bitmap/URI extraction in `MediaPlaybackController`), responsive 1-row to 5-row layouts, selectable **Linked Music Player** (`MediaPlayerWidgetConfig`), and whole-card tap-to-open outside transport buttons, and resolves `Fluid Expressive` ink contrast across Drawer tabs, bottom category bar (`dockContent` token), `Folders` toggle, `PrivateSpaceDrawerSection`, `CategoryOrganizerSheet`, Rotary Dial hub count, `LeftShelfPage`, clocks, and `SettingsAccordionCard`. Also logs owner note that banking apps work after Build 38 while GPay remains non-working. `testDebugUnitTest` (`67/67` across `19` suites), `lintVitalRelease`, and signed `:app:assembleRelease` (`55,150,634` bytes, SHA-256 `789006DB2B330D37DB28A44CFDEB471195CDC3B8CA2CB9CD1E0E640599D0EB99`) passed; pushed to `origin/main` for GitHub Actions APK generation & owner testing.

## v0.9.21 Build 40 (Branch: `feat/status-pill-island-redesign`, 2026-12-19)

Replaces the disconnected two-window status pill (`view` + `panelView`) with a single unified Dynamic-Island overlay anchored to the camera cutout: circular at rest with optional colored activity ring/progress arc, brief 2s horizontal peek with app icon + ETA/`shortCriticalText`, and spring-driven expansion into one seamless card (horizontal swipe paging, pagination dots, vertical swipe-up & outside-tap dismissal, and **Unified black** vs **Active theme** expanded style toggle). Adds Android 16+ `Notification.ProgressStyle` / Promoted Ongoing Live Updates extraction (`segments`, `points`, moving `trackerIcon`, `largeIcon`, `shortCriticalText`, `FLAG_PROMOTED_ONGOING`) with custom `ProgressStyleBar` rendering and fixes `ShelfNotificationTracker` excluding `IMPORTANCE_HIGH` alerts. `testDebugUnitTest` (`67/67` across `19` suites), `lintVitalRelease`, and signed `:app:assembleRelease` (`55,216,170` bytes, SHA-256 `50AAF147C2B8EBB5F07758C75AE4556918E0A6F9901EABD43C463F92D8AF8B73`) passed; awaiting owner Pixel 8 verification before pushing/merging to `main`.

## v0.9.22 Build 41 (Branch: `feat/status-pill-island-redesign`, 2026-12-19)

Refines the unified pill to Honor Magic Capsule / Dynamic-Island proportions after live Pixel 6a review: almost-full-width (`screenWidth - 20.dp`) concentric-corner expanded card with zero dead forehead (`cameraClearTop` instead of `safeTop`, album art tucked high beside the lens, Music height `140.dp`), no `< >` arrows or bottom dots (horizontal swipe + subtle `34×3.dp` bottom grab bar), persistent `COMPACT_PILL` for ongoing activities (circle when idle, 2s horizontal peek for ordinary alerts), Image 2-style Timer/Stopwatch/Recorder layout (waveform + tabular clock + circular Play/Pause & white-ringed Stop/Lap), clean M3 progress track (`drawStopIndicator = {}`), and `8.dp` notification button gap. `testDebugUnitTest` (`67/67` across `19` suites), `lintVitalRelease`, signed `:app:assembleRelease` (`55,232,554` bytes, SHA-256 `C6DD63D6A16826A3D6328645295A27C8C6BBF6C21D17D6CB5CF628D946384718`), and Pixel 6a `user 0` install (`Success`) passed.

## v0.9.23 Build 42 (Branch: `feat/status-pill-island-redesign`, 2026-12-19)

Extends the live animated waveform, large `27.sp` `tnum` clock, inline source icon subtitle, and white-ringed accent second button to **Timer**, **Stopwatch**, and **Recorder** (previously gated to `recording` only). Signed `:app:assembleRelease` (`55,232,554` bytes, SHA-256 `A608041250DEF43482BB3912B21BF6723F3578B60D4EFBBC53C321BA89E053E5`) installed on Pixel 6a `user 0` (`Success`) with live captures confirming both Stopwatch (`3:52`, Pause + white-ringed Reset) and Timer (`11:14`, Pause + white-ringed `+`).

## v0.9.24 Build 43 (Merged to `main` in `72fc307`, 2026-12-19)

Locks expanded `panelHeight` to a single uniform height (`140.dp + extraFont`, `1036×325 px` on Pixel 6a) across all card types so horizontal swipes never resize the OS window or flicker, aligns headings to one consistent top baseline (`maxOf(10.dp, cameraClearTop - 2.dp)`), and lays notification bodies out full-width beneath the title/action row (`maxLines = 2`, ellipsis). `testDebugUnitTest` (`67/67` across `19` suites), `lintVitalRelease`, signed `:app:assembleRelease` (`55,232,554` bytes, SHA-256 `FDEA3604F131763694B144E42AFC0F82D8AEE2EA133D07A62C6AF367EBB6B991`), and Pixel 6a `user 0` install (`Success`) verified with 3 consecutive identical-height captures. Merged from `feat/status-pill-island-redesign` (`b922ee0`) into `main` (`72fc307`) and pushed to `origin/main`.

## v0.9.25 Build 44 — Status Pill, Phase 2

Compact swipes switch live activities. A second circle expands its own page and rotates remaining icons every 3.5 seconds. Camera-relative bounds support either side and a single-island fallback.

Signed release, 55,248,938 bytes, SHA-256 `286D15F4CB46D11390363DC6F12F9A1C50753B354808DA68695FC0FF4B639B92`. Release assembly, vital lint and APK signature verification passed. Pixel 8 user 0 updated in place from Build 39 and installed version confirmed. No unit tests or interactive acceptance claimed.
Changed CapsuleService.kt, CapsuleContent.kt, CapsuleVisuals.kt, app/build.gradle.kts, README.md, PROJECT.md, docs/PHASE-LOG.md and docs/NEXT-BUILD-CHECKLIST.md.

## v0.9.26 Build 45 — Status Pill, Phase 1

Live selections persist across collapse for the active service session. Calls, the last 10 seconds of a countdown and recognised imminent delivery or ride arrivals can temporarily take priority. Arrival detection uses English provider text. Generic progress loses priority to active media. Expanded horizontal pages follow the finger and use velocity, spring settling and a commit haptic. Verified the running service and overlay after opening Home on Pixel 8 for builds 44 and 45.

Signed release, 55,248,938 bytes, SHA-256 `CA5FF1CBBD6F2831E766873F96DA0411A824D1356409128925309BA25A2CE53C`. Release assembly, vital lint and APK signature verification passed. Pixel 8 user 0 updated in place from Build 44 and installed version confirmed. No unit tests or interactive acceptance claimed.
Changed CapsuleService.kt, CapsuleContent.kt, CapsuleVisuals.kt, CapsuleRuntime.kt, app/build.gradle.kts, README.md, PROJECT.md, docs/PHASE-LOG.md and docs/NEXT-BUILD-CHECKLIST.md.

## v0.9.27 Build 46 — Status Pill, Phase 3

Expanded music uses a locally sampled muted album colour, soft gradient below the camera, cover crossfade, animated play/pause control and waveform that settles on pause. Dragging the timeline previews the time and sends a single seek on release for sessions with known duration and ACTION_SEEK_TO. Session and metadata checks guard against track changes. Verified the running Pill service and overlay on Home after install.

Signed release, 55,281,706 bytes, SHA-256 `C63BB42E94223180C71A4E38C9D941D645E07DAC114BDC0B8C4D31320CD73CE8`. Release assembly, vital lint and APK signature verification passed. Pixel 8 user 0 updated in place from Build 45 and installed version confirmed. No unit tests or interactive acceptance claimed.
Changed CapsuleMusic.kt, CapsuleService.kt, CapsuleContent.kt, CapsuleVisuals.kt, app/build.gradle.kts, README.md, PROJECT.md, docs/PHASE-LOG.md and docs/NEXT-BUILD-CHECKLIST.md.

## v0.9.28 Build 47 — Status Pill, Phase 4

Brief completion peeks cover observed countdown expiry, app-ended timers and active calls, 100% charging, completed progress transfers, recognised delivery updates and newly connected Bluetooth audio outputs. Android can report speakers and earbuds through the same audio route. No additional permissions. Call duration requires an elapsed chronometer. Delivery matching depends on provider text in English. A generic removal or listener reconnect does not imply success.

Repeated alerts from one app share an animated count during the peek. Expanded notifications stay separate. Queued previews expire after 6.5 seconds and are rechecked against source availability, app exclusions, privacy, interaction, fullscreen and DND. The compact selection remains independent of preview state.

Signed release, 55,314,474 bytes, SHA-256 `64884560859486944E93787B2B5EDBD084D6642E4BDDA49546F060D4923B9674`. Release assembly, vital lint and signature verification passed. Pixel 8 user 0 updated in place from Build 46. Installed version, Pill service and overlay window verified on Home. No unit tests or live completion scenarios run.
Changed CapsuleRuntime.kt, CapsuleService.kt, CapsuleVisuals.kt, CapsuleContent.kt, ShelfNotificationTracker.kt, app/build.gradle.kts, README.md, PROJECT.md, docs/PHASE-LOG.md and docs/NEXT-BUILD-CHECKLIST.md.

## v0.9.29 Build 48 — Status Pill Phases 5 and 6

On `feat/pill-dual-activity`, pending owner review on Pixel 8. Main remains at Build 43.

- Navigation uses available next-turn distances, directional icons and provider instructions. Recognised manoeuvres within 150 m temporarily take priority. Rides and deliveries retain provider ETAs and progress milestones. Transfers show measured percentages or indeterminate progress. Unknown providers keep their original text.
- Tap the charging pill or swipe to the battery page for charge level and available power details. Bluetooth audio uses the system route and available ongoing headset notifications. No battery estimate is invented. Calls show the caller and elapsed time when available. Actions depend on the provider. Music and Clock retain their existing controls.
- The cover follows expansion from the music pill. Activity changes use directional motion. App icons trim excess transparent padding, numeric fields reserve stable space, edges use a thin highlight and rapid haptics are limited. Reduced motion stops automatic satellite rotation and indeterminate animation. Clock updates and service polling slow down when idle.
- Provider text recognition is English-oriented. Status bar banner management is deferred. No change to system settings, permissions, backup format or database.

Verification — 72/72 debug unit tests across 20 suites (67 app and 5 Status Pill), release vital lint, signed release assembly and APK verification passed. Build 48 installed in place over 47 on Pixel 8 user 0. Confirmed package version, running service and overlay window. Live provider behaviour, visual review and merge approval remain with the owner.

Release APK — 55,330,858 bytes. SHA-256 `454E507305EE82AEA9B9095623C700F484791912F8B99D7F31D6DC99F51CA161`.

Files changed across the feature branch
- `PROJECT.md`
- `README.md`
- `docs/PHASE-LOG.md`
- `docs/NEXT-BUILD-CHECKLIST.md`
- `app/build.gradle.kts`
- `app/src/main/java/com/susobhandash/boringlauncher/data/notifications/ShelfNotificationTracker.kt`
- `utility/status-pill/build.gradle.kts`
- `utility/status-pill/src/main/java/com/susobhandash/utilities/capsule/CapsuleContent.kt`
- `utility/status-pill/src/main/java/com/susobhandash/utilities/capsule/CapsuleMusic.kt`
- `utility/status-pill/src/main/java/com/susobhandash/utilities/capsule/CapsuleRuntime.kt`
- `utility/status-pill/src/main/java/com/susobhandash/utilities/capsule/CapsuleService.kt`
- `utility/status-pill/src/main/java/com/susobhandash/utilities/capsule/CapsuleVisuals.kt`
- `utility/status-pill/src/main/java/com/susobhandash/utilities/capsule/LiveContext.kt`
- `utility/status-pill/src/test/java/com/susobhandash/utilities/capsule/LiveContextTest.kt`

## v0.9.30 Build 49 — Home controls and layout (2026-12-20)

Main advanced from 1a40b6d to 493d4f0 before this work, bringing in the Build 48 Status Pill changes. Build 49 keeps Quick Actions intact and adds three built-ins on Home and in stacks. Control Grid stores assignments by row and column in the existing widgetConfigJson, so hidden slots survive resizing. Its seven direct actions and twelve Android shortcuts use existing launcher callbacks, sound controls and system intents. Volume Dial shares the Focus dial, with a drag threshold on Home to preserve stationary holds. Ringer follows the system mode. No schema, backup format or manifest change.

All Home folder presets share the widget margin. Clover and Hexagon use normalized outlines. Customize stays rounded regardless of the selection. Stack dots float above full-size pages. Third-party Shelf headings match the other card titles.

- Signed APK `.artifacts/build49/BoringLauncher-v0.9.30-build49-release.apk`, 55,396,394 bytes, SHA-256 `BAD7D44D6F3F573F1B9249AD75C473D757231CCD0C2B8C30FAABCF8A7CE876E8`. Package `com.susobhandash.boringlauncher` includes arm64-v8a, armeabi-v7a, x86 and x86_64. No Internet or location permissions.
- Build 48 and 49 signer SHA-256 matched (`133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`). In-place Pixel 8 user 0 installation succeeded. Package manager confirmed version 0.9.30, code 49. Phone interaction checks and owner acceptance remain pending.
- JVM tests passed (75 across 21 suites, none skipped). Release assembly and lintVitalRelease passed. Full lintRelease failed with 13 errors, 93 warnings and 2 hints. Errors are in unchanged WallpaperEngine (four permission checks), CameraPillTileService (one deprecated launch call) and ReferenceClockFaces (eight locale reads). No new permissions or lint suppressions added.

## v0.9.31 Build 50 — Widget padding/theme, Finance readiness, Tablet orientations & Profiles (2026-12-22)

Removes default `AppWidgetHostView` host padding on 3rd-party widgets, fixes widgets staying blank after turning `Transparent Background` off (keyed `AndroidView`), and adds optional **Themed Background** (`themedBg` in `WidgetAppearanceConfig` → `ThemeWidgetSurface`).

Updates `CameraPillTileService` so toggling OFF also disables `CapsuleService` overlays (removing both `TYPE_APPLICATION_OVERLAY` windows), fixes `pauseAccessibilityForProtectedApp` / `resumeAccessibilityIfPaused` to preserve exact prior Accessibility/overlay/pill states with bounded unbind polling, and adds a live **Finance app readiness** card in Settings (including Developer Options shortcut and Play Store vs. sideloaded badges).

Adds independent `DeviceFormFactor.TABLET_LANDSCAPE` grids and layouts with safe one-time cloning from Portrait, `HomePlacementSolver.reflowPlacementsToGrid` on grid changes, and JSON backup parity, plus device-local atomic **Layout Profiles** (`LayoutProfileStore`, multiple named profiles per orientation, Settings management & Home quick-switching). No Room schema change (v8 preserved) or new permissions.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **55,609,386 bytes**, SHA-256 `A33B3956B6E84D0D41800EB95A60CA9413A18B3BC257E190B40B50B648574C2C`.
- `testDebugUnitTest` (**80/80 across 22 suites, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed. Installed in place on Pixel 8 `user 0` (`Success`, `versionCode=50`, `versionName=0.9.31`, `WRITE_SECURE_SETTINGS: granted=true`); **owner confirmed GPay compatibility (2026-12-24)** — custom ADB script + Build 50+ work with GPay when users manually turn off Status Pill from Quick Settings. Other widget/tablet/profile checks remain pending.

## v0.9.32 Build 51 — Shelf Checklist, 5 new Built-In Widgets & Built-Ins on Shelf (2026-12-24)

Adds **`ShelfCardType.CHECKLIST`** (up to 12 tasks via `ShelfChecklistCodec`, DataStore + JSON backup parity), enables 11 built-in widgets inside the Left Shelf (`-1` page) via `addShelfBuiltinWidget`, and adds 5 new built-in widgets in `Build51WidgetModels.kt` / `Build51Widgets.kt`: **Tap Counter**, **Habit Tracker** (green check / red uncheck + 7-day dots & streaks), **Calendar** (Month Grid / Day Strip / Month Events List, reusing opt-in `READ_CALENDAR`), **Priority Contacts** (system contact picker, zero `READ_CONTACTS`), and **Daily Quote** (30 pre-seeded + custom entries, daily auto-rotation, no manual "Next" button). Zero Room schema changes (v8 preserved) or new permissions.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **55,969,834 bytes**, SHA-256 `55A4177E9287B0C71C217F78ABDE3651CB20144D23F64EF9D2D765E230AB9FA0`.
- `testDebugUnitTest` (**81/81 app tests across 22 suites + 5/5 status-pill tests = 86/86, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed. Installed in place on Pixel 8 `user 0` (`Success`, `versionCode=51`, `versionName=0.9.32`, `WRITE_SECURE_SETTINGS: granted=true`); owner device review pending.

## v0.9.33 Build 52 — Nothing Theme, Widget Fixes, Calendar Invites & Concentric Highlights (2026-12-24)

Adds **`SurfaceStyle.NOTHING`** (monochrome dark/chalk-light palettes, hairline borders, Nothing Red `#D71921` accent, static `Modifier.nothingDotMatrix` card texture), makes **Habit Tracker** vertically scrollable, adds label-free **`1×1` Tap Counter**, fixes missing **Calendar invites** (drops `VISIBLE = 1`, pads `±1` day, expands multi-day events, skips only canceled/declined, bumps cap `120` → `320`, refreshes on `ON_RESUME`) + opens clicked dates directly in system Calendar, and matches **Ringer / Quick Actions / Control Grid** edge highlight corners (plus solid `primary`/`onPrimary` active fill on **Ringer**) to **`Media | Ring`**. Zero Room schema changes (v8 preserved) or new permissions.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **55,986,218 bytes**, SHA-256 `8B7B6D5F8D5F0FEDEC76D59A67D3D11492C04990095459F348CDE10536AC68DD`.
- `testDebugUnitTest` (**81/81 app tests across 22 suites + 5/5 status-pill tests = 86/86, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed. Installed in place on Pixel 8 `user 0` (`Success`, `versionCode=52`, `versionName=0.9.33`, `WRITE_SECURE_SETTINGS: granted=true`, `READ_CALENDAR: granted=true`); **owner marked all items through Build 52 tested (`2026-12-24`).**

## v0.9.34 Build 53 — Theme-Adaptive & Dot-Matrix Built-In Icon Styling (2026-12-24)

Adds **`BuiltinThemeIconStyle`** (`DOT_MATRIX`, `NEON_OUTLINE`, `GLASS`, `MONOCHROME`, `STANDARD`) in `IconPackManager.kt` + **`matchIconsToTheme`** toggle (default `true`, DataStore + JSON backup parity). Whenever no 3rd-party icon pack is set for Home or Drawer, icons render to match the active `SurfaceStyle` (including crisp `15×15` dot-matrix glyphs with Nothing Red accent dot on **Nothing**), with cache-key separation per `(style, bg, fg, accent)`. Zero Room schema changes (v8 preserved) or new permissions.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,002,602 bytes**, SHA-256 `293083CC4B8048345926B27467B05A1203A18414F972472AFFFA9E1F6B44CB31`.
- `testDebugUnitTest` (**82/82 app tests across 22 suites + 5/5 status-pill tests = 87/87, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed. Installed in place on Pixel 8 `user 0` (`Success`, `versionCode=53`, `versionName=0.9.34`, `WRITE_SECURE_SETTINGS: granted=true`, `READ_CALENDAR: granted=true`); owner device review pending.

## v0.9.35 Build 54 — Icon As-Is Fallback, Wavy Pill Progress & Muzei Pool Loading (2026-12-28)

Adds **`MonochromeMaskAnalyzer`** in `IconPackManager.kt` so icons lacking a usable monochrome/transparent silhouette render **as-is** instead of turning into solid/dot-filled boxes; upgrades **`ProgressStyleBar`** in `CapsuleContent.kt` to an animated **wavy / waveform progress bar** (preserving multi-color `segments`, milestone `points`, `trackerIcon`, and Reduced Effects flat fallback); and raises `MAX_MUZEI_CANDIDATES` (`48` → `200`) with `TaskerActionReceiver` (`FIRE_SETTING`) auto-advance + **"Load More from Muzei"** in **Settings → Wallpaper Engine**. Zero Room schema changes (v8 preserved) or new permissions.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,035,370 bytes**, SHA-256 `ED97F7DD281EA66ADD4BA6F686FF82BB0786AE505AB40F9DE92575E6542072CA`.
- `testDebugUnitTest` (**83/83 app tests across 22 suites + 5/5 status-pill tests = 88/88, 0 failures, 0 skipped**), `:app:lintVitalRelease`, signed `:app:assembleRelease`, and `apksigner verify` passed. Installed in place on connected Android tablet (`Success`, `versionCode=54`, `versionName=0.9.35`, `android.app.role.HOME=com.susobhandash.boringlauncher`) and Pixel 8 `user 0` (`Success`, `WRITE_SECURE_SETTINGS: granted=true`, `READ_CALENDAR: granted=true`); owner device review pending.

## v0.9.36 Build 55 — Tablet Landscape Drawer & Folders Layout Fix (2026-12-28)

Fixes `DeviceFormFactor.TABLET_LANDSCAPE` falling back to phone drawer dimensions (`4` app columns, `2` huge folder columns, `16.dp` padding) and ignored `widthIn(max)` constraints in `AppDrawerOverlay.kt`. Switches drawer/open-folder checks to `formFactor.isTablet`, enforces `.fillMaxHeight().widthIn(max = 1040.dp).fillMaxWidth()` centering on wide screens, uses `8` app columns in tablet landscape (`6` portrait, `4` phone), and computes folder grid columns via `BoxWithConstraints` (`resolveDrawerFolderColumns`: `5` columns at `>= 900.dp` width / `4` at `>= 660.dp` in tablet landscape, keeping `3` in tablet portrait and `2` in phone portrait). Zero Room schema changes (v8 preserved) or new permissions.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,035,370 bytes**, SHA-256 `BDBA78DB4226243D70842DCC3C07F270CB9F5E6EEBD37E561F441B3A8C630702`.
- `testDebugUnitTest` (**84/84 app tests across 22 suites + 5/5 status-pill tests = 89/89, 0 failures, 0 skipped**), `:app:lintVitalRelease`, signed `:app:assembleRelease`, and `apksigner verify` passed. Installed in place on connected Android tablet (`Success`, `versionCode=55`, `versionName=0.9.36`) and verified in Landscape & Portrait.

## v0.9.37 Build 56 — Next Wallpaper Preview-to-Apply Sync Fix (2026-12-28)

Fixes `applyNextWallpaper` jumping past the artwork shown in Settings and Next Wallpaper widget previews after Muzei pool loading: tracks `lastPreviewCandidateUri` across unified preview refreshes, promotes it with `WallpaperPlanner.prioritizeUri(...)`, and moves automatic `< 20`-pool Muzei fetching + `WallpaperPlanner.resolveIndexForUri(...)` index re-anchoring to run *after* applying the previewed wallpaper. Zero Room schema changes (v8 preserved) or new permissions.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,035,370 bytes**, SHA-256 `A3FF0D123FF490995C329AC68CA72262A32DF829584817E89A113F2B5C89B194`.
- `testDebugUnitTest` (**86/86 app tests across 22 suites + 5/5 status-pill tests = 91/91, 0 failures, 0 skipped**), `:app:lintVitalRelease`, signed `:app:assembleRelease`, and `apksigner verify` passed. Installed in place on connected Android tablet (`Success`, `versionCode=56`, `versionName=0.9.37`), pushed as `v0.9.37-build56`, and confirmed working by owner (`2026-12-28`).

## v0.9.38 Build 57 — Distinct Surface Aesthetic Icons & Nothing Theme Overhaul (2026-12-28)

Differentiates every built-in `BuiltinThemeIconStyle` (`MATERIAL_TONAL`, `EXPRESSIVE_DUOTONE`, `MONOCHROME`, `GLASS`, `NEON_OUTLINE`, `DOT_MATRIX`) with shape-aware rims in `AppIconTile.kt`; adds `IconGlyphExtractor` (plate-contrast silhouette extraction, inner-logo badge isolation, and alpha-driven `computeDotStrengths` fixing two-tone logos like Netflix's red `N` turning into a single slanted line) with cohesive theme-matched fallbacks; bundles SIL OFL `Doto`, `Space Grotesk`, and `Space Mono` fonts (`FontFamilyPreset.DOT_MATRIX`, `SPACE_GROTESK`, `SPACE_MONO`) auto-paired on `SurfaceStyle.NOTHING`; sharpens OLED void/chalk contrast and `nothingDotMatrix` across widgets, Quick Actions, Dock, Folders, Shelf, Drawer, and previews; and adds `NDOT_DIGITAL` (`NDot Matrix`) and `NDOT_DIAL` (`Glyph Dial`) clock faces. Zero Room schema changes (v8 preserved) or new permissions.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,241,134 bytes**, SHA-256 `F9311D3A6542781087725D917FC74A3B97CC27FF037A88B5734AE8F39FF3A66D`.
- `testDebugUnitTest` (**89/89 app tests across 22 suites + 5/5 status-pill tests = 94/94, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed. Owner install/visual verification pending.

## v0.9.39 Build 58 — Recycled-Bitmap Crash Fix (2026-12-28)

Removes 7 unsafe `.recycle()` calls on shared `BitmapDrawable` bitmaps returned by `renderOriginalIconAsIs` / `renderShapeReadyIconBitmap` inside `IconPackManager.kt` that crashed with `Canvas: trying to use a recycled bitmap` / `cannot use a recycled source in createBitmap` on Build 57.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,241,134 bytes**, SHA-256 `8BB1991476A858C4AB77930730E8376CDC8BFDC1A69F8582577D850A882A9D05`.
- `testDebugUnitTest` (**89/89 app tests across 22 suites + 5/5 status-pill tests = 94/94, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed. Installed in place on connected tablet (`a1ecb572`, user `0`, `Success`, `versionCode=58`, `versionName=0.9.39`) and verified crash-free launch (`TotalTime: 397ms`, `PID_AFTER_4S=30868`, empty crash buffer).

## v0.9.40 Build 59 — Drawer Scroll `getPixels()` Bounds Fix (2026-12-28)

Draws `rawComposite` onto an exact software `ARGB_8888` `96×96` analysis canvas before calling `getPixels()` inside `IconPackManager.extractUnifiedGlyphMask`, preventing `IllegalArgumentException: x + width must be <= bitmap.width()` on legacy `<96×96` or non-square icons when scrolling the drawer, and guards `renderShapeReadyIconBitmap` against `Bitmap.Config.HARDWARE` / non-square sources.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,241,134 bytes**, SHA-256 `ACF56E20EBDBB8134AABDFA1A6B4C82806D9E214A063D65034D41994AC9CDD03`.
- `testDebugUnitTest` (**89/89 app tests across 22 suites + 5/5 status-pill tests = 94/94, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed. Installed in place on connected tablet (`a1ecb572`, user `0`, `Success`, `versionCode=59`, `versionName=0.9.40`) and verified crash-free launch + full drawer scroll (`PID_AFTER_FULL_SCROLL=32539`, empty crash buffer).

## v0.9.41 Build 60 — Dynamic Wallpaper Icon Color Sync Fix (2026-12-28)

Keys `dynamicLightPalette` and `dynamicPalette` in `BoringTheme.kt` on `(context, configuration, darkTheme, wallpaperAmbientColors, frostedBackdrop)` instead of `remember(context)` alone, and uses `colorScheme.primaryContainer` / `colorScheme.onPrimaryContainer` directly for `SurfaceStyle.MATERIAL` icons so icons and `Bubble Time` never retain the previous wallpaper's palette when widgets update.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,241,134 bytes**, SHA-256 `79DE7E5A1F8680A0FFC24286694773B47779F3251CED24247539FBA89DA9EBAC`.
- `testDebugUnitTest` (**89/89 app tests across 22 suites + 5/5 status-pill tests = 94/94, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed. Installed in place on connected tablet (`a1ecb572`, user `0`, `Success`, `versionCode=60`, `versionName=0.9.41`, `TotalTime: 686ms`, `PID_AFTER_3S=4672`, zero crashes in `com.susobhandash.boringlauncher`). **Owner confirmed working (`2026-12-28`):** dynamic wallpaper color sync, 6 distinct Surface Aesthetic icon design languages, and Netflix/duo-tone icons.

## v0.9.42 Build 61 — Nothing Dark-Puck LED Icons, Expanded Doto Typography & Red Accents (2026-12-28)

Follows owner Build 60 review by sharpening the Nothing aesthetic across icons, typography, and accents: switches `renderDotMatrixIconBitmap` from fine `17×17` grain to a bold **`13×13` circular LED dot matrix** on a matte dark puck (`#0D0D10` dark / `#17171B` light) with an opaque cool-grey recessed grid (`#2B2B33`), two-tone pure white (`#FFFFFF`) & silver-grey (`#8C8E96`) glyph dots, monochrome LED halftone fallback, and crisp `0.95.dp` rim; strengthens `DotoFontFamily` weights (`600–900`, `ROND=100`) and applies `Doto` to `displayLarge..titleSmall` + `labelLarge`; increases `nothingDotMatrix` texture visibility; and surfaces signature **Nothing Red `#D71921`** on widget corner LED dots (`ThemeWidgetSurface`), active Home page indicator, active Quick Actions toggle, Search icon, and `slotOutline`. Zero Room schema changes (v8 preserved) or new permissions.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,241,134 bytes**, SHA-256 `CB67766D7588639FF1CFEDC0C09FC48D7AE2DFD678BE9B08ED55748F01D1BBC5`.
- `testDebugUnitTest` (**89/89 app tests across 22 suites + 5/5 status-pill tests = 94/94, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed. Installed in place on connected Pixel 8 (`46271VDJH01202`, user `0`, `Success`, `versionCode=61`, `versionName=0.9.42`, `TotalTime: 841ms`, `PIXEL8_PID_AFTER_SCROLL=21834`, zero crashes). **Owner confirmed working (`2026-12-28`):** Nothing `Doto` typography, dark-puck LED icon color contrast & `#D71921` accents, and Google Calendar events populating on Pixel 8.

## BoringLink Companion App (`v0.2.0` / Build `3`) — Phase 1 & Phase 2 Implemented (2026-12-29)

Adds `:utility:link-contract` (`com.susobhandash.utilities.link`, zero permissions) and standalone companion APK `:boring-link` (`com.susobhandash.boringlink`, `minSdk = 34`, `v0.2.0` / `code 3`) plus a signature-verified `BoringLinkSyncProvider` (`ParcelFileDescriptor` pipe over `LauncherBackupManager` JSON, gated by opt-in `boringLinkSyncEnabled` in **Settings → Backup & Restore**). Phase 2 adds strictly opt-in Notification mirroring/dismiss/inline reply (with per-app exclude filter), DND sync with echo-loop suppression, Call & SMS/OTP forwarding (with optional `READ_CONTACTS` names), and OEM battery/autostart helpers. **`BoringLauncher.apk` keeps zero `INTERNET`, SMS, Call Log, Contacts, and Location permissions** (verified via `aapt2` and `.github/workflows/release.yml`).

- **BoringLauncher APK (`v0.9.42` / code `61` with BoringLink bridge):** `56,306,774` bytes, SHA-256 `DEB8E9865B0F54366F408A578BF8FBA3BA7BF25967954251FB3950B4658AC529` (`89/89` app + `5/5` status-pill tests, `:app:lintVitalRelease`).
- **BoringLink APK (`v0.2.0` / code `3`):** `59,875,092` bytes, SHA-256 `0AE94CFE9AAA07E0F246B65974DBB6D7D54945F70C2F42E12FD7073EEEAD774F` (`8/8` link-contract + `6/6` boring-link tests = `108/108` total, `:boring-link:lintVitalRelease`, matching V2 signer `133fac6d...`).
- Installed on Pixel 6a & Pixel 8 (`user 0`); **owner confirmed setup/pairing and clipboard sharing working (`2026-12-29`)**; Phase 2 live checks pending owner review. Docs: `docs/boringlink/`.

## BoringWidgets feasibility lab
The independent offline `:boring-widgets` APK v0.1.0 (1) includes six experimental Android widgets. Installed on Pixel 8 for owner testing. [Audit, host checks and current gaps](docs/BORING_WIDGETS_FEASIBILITY.md). Launcher and BoringLink releases are unchanged.

**Widget lab update v0.2.0 (2)** — Pixel 8 updated in place for owner QA. Tap volume slider, configurable direct controls, default media apps and user-composed stack experiment. Horizontal gestures are in the expanded host. Third-party inline behavior is unverified. See [Build 2 findings](docs/BORING_WIDGETS_FEASIBILITY.md).

**Widget lab v0.3.0 (3)** — Volume Slider, Control Grid and Music Player now use dedicated Nothing renderers behind a shared style selection point. Pixel 8 updated in place. [Design details and pending owner checks](docs/BORING_WIDGETS_FEASIBILITY.md). Existing launcher and Link builds are unchanged.

**Widget lab v0.4.0 (4)** — Five widgets now follow the Usage Insights design. Usage Insights remains unchanged. Installed on Pixel 8 for [owner QA](docs/BORING_WIDGETS_FEASIBILITY.md).

**Widget lab v0.5.0 (5)** — Responsive layouts and brightness setup installed on Pixel 8. See [Build 5 and owner QA](docs/BORING_WIDGETS_FEASIBILITY.md).

**Widget lab v0.6.0 (6)** — Installed on Pixel 8. Open BoringWidgets and select Customise for a placed widget. One Analog Clock includes eight faces. See [Build 6 compatibility and QA](docs/BORING_WIDGETS_FEASIBILITY.md).

**BoringWidgets v0.7.0 (7)** — My widgets and Discover, revised analog faces and six added providers. Installed on Pixel 8. [Build 7 owner checks](docs/BORING_WIDGETS_FEASIBILITY.md).

**BoringWidgets v0.8.0 (8)** — Rebuilt `:boring-widgets` around BoringLauncher parity: multi-activity Habit Tracker + Build 7 migration, 7-column Calendar + 3 variants + direct agenda flow, direct Checklist entry with UUID completion, live Music progress (`Chronometer` + bounded `ProgressBar` ticks), self-contained 6-theme engine across launchers, and Compose UI/editors. Offline debug assembly + `7/7` unit tests + `11/11` Insights hash checks passed; installed in place on Pixel 8 for owner QA.

**BoringWidgets v0.9.0 (9)** — Resolved Build 8 owner QA issues: removed `<View>` spacers causing Checklist/Habit/Quote Home inflation failures, fixed `#24FFFFFF` tint masking on `pill_badge`/`circle_badge`, enabled unconditional Calendar Day Strip + vivid Today/Selected highlights + bottom selected-date events, added direct Compose `QuoteLibraryActivity`, filtered idle `state=null` ghost media sessions (`SpotiQ Ten`) + built Compose `MediaPickerActivity`, enabled inline Stack rendering by default + rebuilt Compose `StackActivity` with preview picker, and bundled full BoringLauncher fonts (`Poppins`, `Montserrat`, `Doto`, `Space Grotesk`, `Space Mono`) + 6-theme card borders & Compose theming. Verified offline (`7/7` tests, `11/11` Insights hashes); installed in place on Pixel 8 for owner QA.

**BoringWidgets v0.10.0 (10)** — Added standalone `WidgetFontEngine` (`Font.Builder` + density-tagged bitmaps so `Doto`, `Poppins`, `Montserrat`, `Space Grotesk`, and `Space Mono` render reliably across third-party launchers without Android `RemoteViews` Roboto fallback), `WidgetSurfaceRenderer` (`DEFAULT_FROSTED_OPACITY = 34`, permission-free `WallpaperColors` ambient tint diffusion, frosted micro-grain, diagonal sheen, `0.9dp` specular gradient rim, and one-time `78 -> 34` migration), explicit `Grid` | `Strip` | `Agenda` Calendar tabs + `‹` / `›` Day Strip week navigation buttons, unclipped 3-row Habits layout, and Compose UX polish (`Aa` font chips, Light/Warm/Dark preview backdrops, quick-action pills). Offline debug builds + `10/10` unit tests + `11/11` Insights hashes verified; installed in place on Pixel 8 (`versionCode = 10`) and visually confirmed across Home screens 5–7; owner interactive QA pending.

**BoringWidgets v0.11.0 (11) & `main` merge** — Unified `Frosted` to one grain-free `18%` smoky glass style with high-contrast white ink (no light/dark Frosted switch), added Add-Widget `previewLayout` + `previewImage` cards for all widgets (plus API 35+ dynamic preview registration for protected Insights), enabled sub-`2×2` resizing (`48dp`–`96dp`) with new `1×1`/`2×1` compact layouts, ported all **16 Analog** & **11 Digital** BoringLauncher-matching clock faces (`DigitalClockRenderer` + live `ACTION_TIME_TICK`/exact-alarm updates + visual face previews), fixed direct Music app launch on tap, and clamped `> 12h` livestream sentinel durations. Verified offline (`11/11` `:boring-widgets` unit tests, `11/11` Insights hashes intact), exercised across Pixel 8 & Xiaomi Pad 7 and across 2 launchers (`BoringLauncher`, MIUI/HyperOS Home), merged `experiment/standalone-widgets` into `main`, and updated `.github/workflows/{release.yml,boring-widgets-release.yml}` so `BoringLauncher`, `BoringWidgets`, and `BoringLink` build cleanly on demand or together in the same multi-app repo.

**BoringWidgets v0.12.0 (12)** — Expanded standalone `:boring-widgets` to **17 providers**: expanded `ControlsProvider` with direct **Ring**, **Vibrate**, **Silent**, and **Do Not Disturb** 1-tap quick toggles (`ACCESS_NOTIFICATION_POLICY` optional; excluded Lock & Settings-page links per owner direction), and added **Photo Slider** (SAF folder + left/right browse + fullscreen viewer + optional auto-cycle), **Link Notes** (`ACTION_SEND` Share target + Compose quick notes + URL launcher + Copy), **Screen-Time Budget** (daily foreground usage vs. configurable goal gauge), **Priority Contacts** (direct Call/Dial, SMS & Email buttons straight from widget), and **Coffee Tracker** (single text entry for people/coffee types, side-by-side wide / stacked tall layout, independent counters with multi-step undo & last tap time, and brief teddy-holding-coffee celebration). Verified offline (`WidgetModelsTest`: `13/13`, `:boring-widgets:lintVitalRelease`, Debug/Release APKs, `11/11` Insights hashes intact) and installed in place on Xiaomi Pad 7 (`versionCode = 12`, `versionName = 0.12.0`, `READ_CALENDAR` preserved, zero `logcat` errors); owner runtime QA pending.

**BoringWidgets v0.13.0 (13)** — Fixed Xiaomi Pad 7 Build 12 QA issues: removed unsupported `RemoteViews.setInt(..., "setOrientation", ...)` calls in `CoffeeProvider` (replacing `coffee_cards_host` with static horizontal/vertical `coffee_cards_h` & `coffee_cards_v` containers in `widget_coffee.xml`) that caused `AppWidgetHostView` `"Can't load widget"` inflation errors, and wrapped weighted `ImageView` text labels (`widget_screen_time_row.xml` `st_app_name` and `widget_coffee_card_h.xml` `coffee_card_label` / `coffee_card_count`) inside weighted `LinearLayout` containers so `adjustViewBounds` never stretches short app names or card labels vertically. Added body-tap goal configuration on Screen Budget. Verified offline (`WidgetModelsTest`: `13/13`, `:boring-widgets:lintVitalRelease`, Debug/Release APKs, `11/11` Insights hashes intact), installed in place on Xiaomi Pad 7 (`versionCode = 13`), and visually verified via Home screenshot + `logcat` (Coffee Tracker loaded cleanly and Screen Budget app rows rendered at crisp native size).

---

## v0.9.43 Build 62 — Widget Placement P0, Animated Coffee Tracker, Zero Lint Errors & Open-Source Readiness (2026-12-31)

Resolves BoringLauncher's third-party widget `Placement P0` bug (`WidgetFootprintCalculator`, `LauncherWidgetHost`, `LauncherWorkspaceRepository`, `EdgeResizeOverlay`, `WidgetPickerSheet`, `WidgetActionSheet`, `HomeShellScreen`) by honoring Android 12+ `targetCellWidth`/`Height` first, converting px -> dp with real display density against measured `GridCellMetrics`, stepping down within `[minSpan..preferredSpan]` on the target page instead of collapsing to `1×1`, and enforcing `resizeMode`/`minResize`/`maxResize` bounds. Adds the built-in **`COFFEE_TRACKER`** widget (`CoffeeTrackerWidget.kt`, `CoffeeTrackerConfig`, Room `TEXT`-backed with zero schema change) with a real Jetpack Compose Canvas animated Teddy celebration (`AnimatedTeddyCoffeeArt`). Cleans all pre-existing `lintRelease` errors (`0` errors) and deprecated Compose/Clipboard/Tile/Locale/Icon APIs, adds Apache-2.0 `LICENSE`, `PRIVACY.md`, `CONTRIBUTING.md`, Android CI (`.github/workflows/ci.yml`), and BoringLauncher issue templates, and logs the upcoming `:utility:buddy` ("Teddy Office Intern") module plan in `docs/NEXT-BUILD-CHECKLIST.md`.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,454,230 bytes**, SHA-256 `88A5105F64000BED957F9A611BD60B9BD318BA6C16AF6CDE21C656EEBF50918B` (V2 signer `133fac6d...`).
- `:app:testDebugUnitTest` (**93/93 across 22 suites, 0 failures, 0 skipped**), `:app:lintRelease` (**0 errors, 94 warnings**), and signed `:app:assembleRelease` passed locally; device installation & runtime QA pending owner test.

---

## v0.9.44 Build 63 — `:utility:buddy` ("Buddy" Office Intern Companion Module) & Pixel 6a Install (2026-12-31)

Introduces the isolated `:utility:buddy` Android library module (`com.susobhandash.utilities.buddy`, zero `:app` deps, 100% offline, Room v8 untouched) featuring **Buddy** — a cinnamon teddy in slide-down black Wayfarer shades and a Vixeny Technologies black hoodie — with a 6-action state machine (`IDLE`, `WANDER`, `COFFEE`, `CELEBRATE`, `MISCHIEF`, `SLEEP` + grumpy wake-up when disturbed), battery-friendly `ON_RESUME` Compose ticker & `Calm`/`Balanced`/`Hyper Intern` frequencies, Coffee Tracker party/empty sync, `AppLaunched` pretend-working reaction, 6 pointer/sensor gestures (Shake opt-in `OFF` by default), 5 offline special occasions, dedicated **`BUDDY_PLAYGROUND`** Home/Stack/Shelf widget, optional Home-grid roaming overlay, and **Settings → Buddy Companion**. Architecture spec: [docs/BUDDY-MODULE-PLAN.md](./docs/BUDDY-MODULE-PLAN.md).

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,699,990 bytes**, SHA-256 `30CB531F2DC44517B0FD1F4FD20A90B9F938C3FBD70E9933A5F5CC4421FE5056` (V2 signer `133fac6d...`).
- `:app:testDebugUnitTest` (`93/93` across `22` suites) + `:utility:buddy:testDebugUnitTest` (`5/5`) = **98/98 unit tests passed**, `:app:lintRelease` (**0 errors, 94 warnings**), and signed `:app:assembleRelease` passed. Installed in place on connected Pixel 6a (`Success`, `versionCode=63`, `versionName=0.9.44`, existing user data and permissions preserved); owner interactive QA pending.

---

## v0.9.45 Build 64 — Unified Enlarged Buddy Size, Coffee Add/Remove Reactions, Behind-Widget Peeking & Folder Blur Fix (2026-12-31)

Enlarges **Buddy** (`BASE_SPRITE_DP = 128f`) and adds shared `BuddySizeControl` (`75%–165%` stepper + `80%`/`100%/125%/150%` presets) across **Settings → Buddy Companion** and `WidgetActionSheet` so both `BUDDY_PLAYGROUND` and free-roam render at identical physical size; fires happy `CELEBRATE` dances on Coffee Tracker increments and sad/grumpy `COFFEE_OFFENDED_EMPTY` reactions (with teardrop + lowered shades) whenever coffee cups are removed/undone or empty; wires hoisted `BuddyHomeRoamState` behind-widget and front layers inside `HomeGridPage` using real placed `BuddyCoverRect` geometry (plus `BuddyInWidgetCornerCover` inside the widget card); removes placeholder multi-character slots while keeping Buddy's **Vixeny Technologies** hoodie & anniversary intact; and fixes the folder-close double-flash blur bug in `HomeShellScreen.kt` & `FolderPopupDialog.kt`.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,749,142 bytes**, SHA-256 `88D2D6F927C8373D16C6C62E79C8A36BD334781DC16B0E9FDF716A7A97ED4A05` (V2 signer `133fac6d...`).
- `:app:testDebugUnitTest` (`93/93` across `22` suites) + `:utility:buddy:testDebugUnitTest` (`6/6`) = **99/99 unit tests passed**, `:app:lintRelease` (**0 errors, 94 warnings**), and signed `:app:assembleRelease` passed. Installed in place on Pixel 6a (`Success`, `versionCode=64`, `versionName=0.9.45`, `LAUNCHER_PID=26466`); owner QA pending.
