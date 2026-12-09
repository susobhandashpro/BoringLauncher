# BoringLauncher — Next Build & Phase Checklist

Living backlog for upcoming builds. Add items here as you test on your device, and select which items to tackle at the start of the next build.

---

## Standing Build & Release Policy *(Updated 2026-12-08)*

- **Release Build at End of Every Dev Cycle:** Google Pay (GPay) stopped working when the `debug` build was installed on device. From **Build 10** onward, always assemble and install a signed **Release** APK (`:app:assembleRelease`) at the end of each dev cycle instead of installing a `debug` APK for daily-driver use (`testDebugUnitTest` / `:app:assembleDebug` may still be used only for local compilation/unit-test checks).
- **Release Signing & First-Time Migration Note:** `app/build.gradle.kts` reads release signing credentials from untracked `keystore.properties` (or `ANDROID_KEYSTORE_*` env vars); if omitted, Gradle outputs `app-release-unsigned.apk`. Because switching once from the `debug`-signed APK (`Build 9`) to a release-keystore APK changes the signing certificate, export a `.json` backup via **Settings → Backup & Restore** before reinstalling.

---

## Build 12 (`v0.6.3` / Build `12`) — Implemented & Release-Signed *(2026-12-09 — Pending Manual Install & Verification)*

> **Scope & Verification:** Offline-only (`INTERNET` and Location permissions remain absent). `testDebugUnitTest` (**48/48 tests across 15 suites, 0 failures, 0 skipped**, including `BubbleClockPaletteTest`, expanded `DeviceProfileTest`, and `WallpaperPlannerTest` sync-decider coverage), `lintVitalRelease`, and signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **53,966,658 bytes**, SHA-256 `DC366E5C32A61ABDB92E4D717C2D2A863AD789FA3C5B16A5D3839B6FA105F07D`, APK Signature Scheme v2 verified with the same release key) completed. Manual install and device verification belong to the owner.

- [x] **1. Wallpaper-Inspired Colors for Bubble Time Clock Widget (`BubbleClockPalette.kt`, `BoringTheme.kt`, `ReferenceClockFaces.kt`, `BubbleClockPaletteTest.kt`):**
  - Added pure-Kotlin `BubbleClockPaletteResolver` and exposed `BoringThemeTokens.wallpaperDynamicContainers` (`dynamicLightColorScheme` / `dynamicDarkColorScheme`) alongside `BoringThemeTokens.wallpaperAmbientColors`.
  - Updated `BubbleTimeClockFace` (for `Frosted`, `Minimalist`, `Material`, and `Fluid Expressive`, while preserving `Neon` accents) so its 4 inflated digits and date pill render lively, distinct, WCAG-checked wallpaper-inspired colors instead of near-grey monochrome containers inside Light-Glass `Frosted` or `Minimalist` presets.
- [x] **2. Investigate & Fix Left Shelf Notifications Card Reactivity (`ShelfNotificationTracker.kt`, `LeftShelfPage.kt`, `MainActivity.kt`):**
  - Updated `ShelfNotificationTracker.isPermissionGranted` to query `NotificationManager.isNotificationListenerAccessGranted(componentName)` plus `ComponentName.unflattenFromString` matching (handling short/full listener strings cleanly), added `EXTRA_TEXT_LINES` body fallback in `publishSnapshot()`, and added `NotificationListenerService.requestRebind(...)` in `refreshSnapshotIfConnected` when granted before service connection completes.
  - Wired `ON_RESUME` lifecycle observer, `listenerConnected` state flow, and delayed bind check in `LeftShelfPage` (plus `MainActivity` resume refresh) so enabling Notification Access flips the card immediately and populates active alerts cleanly.
- [x] **3. Fix Automatic Wallpaper Frosted Fallback & Muzei Source Reverting to `Manual` (`WallpaperPlanner.kt`, `WallpaperEngine.kt`, `MainActivity.kt`, `BoringSurfaceEffects.kt`, `WallpaperPlannerTest.kt`):**
  - Added `WallpaperSyncDecider`, `lastInternalApplyRealtimeMs` grace tracking, and direct `setBitmap(...)` ID capture so process restarts (`inMemorySystemId <= 0`), async color callbacks, and Muzei Live Wallpaper (`net.nurik.roman.muzei`) updates never spuriously trigger `resetWallpaperToManual` or cancel `WallpaperRotationWorker`.
  - Updated `MainActivity` source selection so choosing `Muzei (Backdrops)` populates `MUZEI_PUBLIC_AUTHORITY` cleanly, and updated `WallpaperEngine` to rebuild Frosted backdrops from `content://com.google.android.apps.muzei/artwork` when `MUZEI_PROVIDER` updates without wiping `_frostedBackdrop` to `null`.
  - Replaced the near-opaque (`0.94f`-alpha `diffuseTone`) fallback inside `FrostedGlassBackdropLayer` (`BoringSurfaceEffects.kt`) with a translucent ambient frosted veil (`0.22f`–`0.28f`) so widgets and folders never turn into harsh white/dark non-frosted rectangles when wallpaper pixels are unavailable.
- [x] **4. Increase Home Grid Maximum Rows (`DeviceProfile.kt`, `LauncherSettingsSheet.kt`, `LauncherBackupManager.kt`, `HomeShellScreen.kt`, `AppIconTile.kt`, `ShortcutComponents.kt`, `DeviceProfileTest.kt`):**
  - Raised `GridSpec` / `DeviceProfileDefaults` and `LauncherBackupManager` limits to **`12` rows** for phones (`MAX_PHONE_ROWS`) and **`14` rows** for tablets (`MAX_TABLET_ROWS`), raised tablet landscape clamp from `5` to `8`, and dynamically scaled `HomeGridPage` row gaps and `AppIconTile` / `ShortcutIconTile` icon sizes (`22.dp`–`48.dp`) for crisp dense-row rendering.
- [x] **5. Auto-Hide Bottom Page Indicators & Drawer Up-Arrow After 2 Seconds (`HomeShellScreen.kt`):**
  - Revealed `PageIndicatorRow` + `KeyboardArrowUp` drawer pill during initial load, page swipes, drags, page-count changes, or open page menu, fading them smoothly out after **2 seconds** of inactivity without shifting the Home grid or Dock layout and disabling hidden hit-targets/semantics.
- [x] **6. Edge-to-Edge Bottom Gesture Navigation Bar Fill in Expanded App Drawer (`HomeShellScreen.kt`, `AppDrawerOverlay.kt`):**
  - Moved `WindowInsets.systemBars` inset consumption from `HomeShellScreen`'s outer root `Box` onto the Home `Column`, top status banners, and `SnackbarHost`, and updated `AppDrawerOverlay` so its drawer surface, border, and `FrostedGlassBackdropLayer` extend behind the bottom gesture navigation bar in both **`A–Z`** and **`Categories`** (plus `Hidden`) modes while inner content respects `navigationBars` + `ime`.
- [x] **7. Output `BoringLauncher.apk` for Signed Release Builds (`app/build.gradle.kts`, `.github/workflows/release.yml`, `README.md`):**
  - Configured AGP 9.4 `androidComponents.onVariants` `VariantOutput.outputFileName` to emit `app/build/outputs/apk/release/BoringLauncher.apk` (`BoringLauncher-unsigned.apk` when unsigned) with v2 signing intact, and updated `.github/workflows/release.yml` and docs to match.
- [ ] Manual owner installation & device acceptance of `v0.6.3` Build `12` (`app/build/outputs/apk/release/BoringLauncher.apk`): verify Bubble Time wallpaper colors (`Frosted` Light-Glass & `Minimalist`), Left Shelf Notification Access reactivity & active previews, Muzei (Backdrops) persistence & Frosted translucency across automatic wallpaper updates, 12-row Phone / 14-row Tablet Home grid, 2-second auto-hiding bottom page indicators & drawer arrow, and edge-to-edge bottom App Drawer fill.

### Post-Build 12 Experimental Branch (`exp/device-admin-lock`, `v0.6.3-admin` / Build `12`) *(Implemented 2026-12-09 — Pending Manual Install & GPay Trial)*
- [x] **Device Admin Mode Lock Screen Trial (Separate Branch `exp/device-admin-lock`):**
  - Added minimal `BoringDeviceAdminReceiver` (`device_admin_policies.xml` declaring `<force-lock />` only) and `ScreenLockPlanner` (`ScreenLockBackend.DEVICE_ADMIN` -> `ACCESSIBILITY` -> `NONE`) so double-tap empty home, Quick Actions Lock, Shelf Lock, and Minimal Essentials Lock lock via `DevicePolicyManager.lockNow()` without enabling Accessibility.
  - Updated `LauncherSystemActions.expandNotifications(context)` + `EXPAND_STATUS_BAR` (`normal` permission) to attempt notification-shade expansion without Accessibility first on compatible ROMs, keeping `BoringAccessibilityService` strictly optional for shade swipe fallback and warning users in Settings/prompts that Accessibility may trigger payment app restrictions (GPay).
  - Kept `versionCode = 12` (`versionName = "0.6.3-admin"`) so `adb install -r` swaps cleanly in both directions with `main` Build 12 (`v0.6.3`) without wiping data.
  - Verified offline (`INTERNET`/location absent), `testDebugUnitTest` (**53/53 tests across 16 suites, 0 failures, 0 skipped**), `lintVitalRelease`, signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **54,017,722 bytes**, SHA-256 `0BDE6C952BD26FC4D17D984B65F6F792DE09CFF330993150C791A36E2FB24210`), and clean `adb install -r` launch on connected Pixel 8 (`pid 6585`).
- [x] **Fix Muzei "Could not decode From your gallery" & Backdrops Multi-Second Spinner (`WallpaperEngine.kt`, `WallpaperPlanner.kt`, `WallpaperPlannerTest.kt`):**
  - Removed sequential 48-row `openAssetFileDescriptor` IPC probing inside `queryProviderUri` (measured at ~0.7–1.2s per row on `BackdropsArtProvider`, previously stalling `applyMutex` for ~40s+), separated `previewMutex` from `applyMutex`, bounded backdrop fallback queries (`maxResults = 4`), moved post-apply preview refresh off `applyNextWallpaper`'s return path, and kept `WallpaperPlanner.pickWallpaperAttemptOrder(...)` wrap-around fallback so Next Wallpaper resolves quickly.
- [x] **Next Wallpaper Preview Thumbnail & Muzei Active-Source Guidance (`WallpaperEngine.kt`, `BuiltinWidgets.kt`, `WidgetStackCard.kt`, `HomeShellScreen.kt`, `LauncherSettingsSheet.kt`):**
  - Added reactive `nextWallpaperPreview` (`320px` thumbnail) rendered with wider framing (`56×38dp` compact, `72×46dp`/`86dp` widget, `88×58dp` Settings) on `NextWallpaperWidgetCard` (direct & inside `WidgetStackCard`) and above `Rotate Wallpaper Now` in `LauncherSettingsSheet` for both **Muzei (Backdrops)** and **Local Folder**.
  - Added explicit diagnostic notice when `content://com.google.android.apps.muzei/artwork` only serves `gallery.art` (`My Photos`) plus an **Open Muzei App (Choose Source)** button since `BackdropsArtProvider` requires Muzei's signature `ACCESS_PROVIDER` permission.
- [x] **Digital Wellbeing Usage Parity Fix (`UsageStatsRepository.kt`, `UsageStatsAggregatorTest.kt`):**
  - Fixed phantom midnight back-billing bug in `UsageStatsAggregator.aggregateToday` (`midnightContinuationEligible`): late unseen `ACTIVITY_PAUSED`/`STOPPED` events after sleep/unlock/other-app transitions (observed on-device billing **8h 42m / 522.6m** to a single news app) no longer credit `startOfTodayMs -> ts`.
  - Excluded all installed `CATEGORY_HOME` home launchers (`queryIntentActivities`) alongside `context.packageName` and `com.android.systemui`, matching Digital Wellbeing.
- [ ] Manual owner verification on `exp/device-admin-lock`: owner confirmed GPay works with Device Admin; inside Muzei app ensure **Backdrops** (rather than `My Photos`) is active under Sources, then verify live Next Wallpaper preview thumbnails and Digital Wellbeing parity on-device before deciding whether to merge into `main`.

---

## Build 11 (`v0.6.2` / Build `11`) — Implemented & Release-Signed *(2026-12-08 — Pending Manual Incremental Install & Verification)*

> **Scope & Verification:** Offline-only (`INTERNET` and Location permissions remain absent). `testDebugUnitTest` (**40/40 tests across 14 suites, 0 failures, 0 skipped**, including `8` new contrast solver tests in `FrostedContrastTest`) and signed `:app:assembleRelease` (`app/build/outputs/apk/release/app-release.apk`, **53,933,890 bytes**, SHA-256 `E26DA7A33D29372E5A790EB45C8906F2418874B4F032C6B78ED247AFBBBB0BBC`, APK Signature Scheme v2 verified with the same release key as Build 10) completed. Incremental install (`adb install -r`) and commit/push await owner post-install confirmation.

- [x] **1. Adaptive Frosted Contrast Solver & Backdrop Scrim Propagation (`FrostedContrast.kt`, `BoringTheme.kt`, `BoringSurfaceEffects.kt`, `MainActivity.kt`, `AestheticPreview.kt`):**
  - Implemented **Option B** (`FrostedContrastSolver`): when `Adaptive Smoked Frost` is off over medium/bright wallpapers (including cream/beige/pastel tones), preserves luminous light pearl Frosted glass (`LIGHT_GLASS`) and automatically switches card/dock/drawer/popup text, icons, inner `badgeContainer` pills, `primary` accents, and glass borders to crisp dark ink (`#141822` / `#3E4759`) with pearl lift over busy wallpaper splotches.
  - Propagated `wallpaperScrimAlpha` (`Home Readability Dim`) into `BoringTheme` and `FrostedGlassBackdropLayer` so dimmed wallpapers also dim Frosted cards and shift contrast polarity consistently instead of leaving cards un-dimmed.
  - Strengthened `Adaptive Smoked Frost` (`smokeOverlayAlpha` up to `0.78f` dark charcoal with dark smoked `cardFill` gradient) so enabling it genuinely deepens bright/diagonal cards for `#FDFEFF` white typography, and aligned `reducedEffects` cleanly with static theme polarity.
- [x] **2. Sync Frosted Ink, Accents & Borders Across Shelf, Widgets, Clock Faces, Folders, Dock & Drawer (`LeftShelfPage.kt`, `BuiltinWidgets.kt`, `PhotoSliderWidget.kt`, `WidgetStackCard.kt`, `ClockWidgetFaces.kt`, `FolderTile.kt`, `FolderPopupDialog.kt`, `AppDrawerOverlay.kt`, `ThemedLauncherDialog.kt`, `ShortcutComponents.kt`, `AppIconTile.kt`, `HomeShellScreen.kt`):**
  - Bound each Frosted card/panel (`ShelfCardContainer`, `ThemeWidgetSurface`, `ClockFaceContent`, `QuickActionsWidgetCard`, `ScribblePadWidgetCard`, `PhotoSliderWidgetCard`, `FolderTile`, `FolderPopupDialog`, `AppDrawerOverlay`, `AdaptiveDockBar`, `PlacementQuickActionOverlay`) to its `FrostedLayerState` (`FrostedSurfacePlan`) via `ProvideFrostedSurfaceContrast` / `ProvideSurfaceTokens`, adapting outer ink, inner badges, and light-glass `MaterialTheme.colorScheme` accents locally without turning Dark Mode Settings sheets light.
  - Adapted Shelf header text, transparent-background widgets, transparent/outline folders, Drawer scrub rail, and Frosted Home icon labels to wallpaper brightness with polarity-aware shadows (`withContrastWallpaperShadow`).
- [x] **3. Build 11 Version Bump, Unit Tests & Signed Incremental Release APK (`app/build.gradle.kts`, `FrostedContrastTest.kt`):**
  - Bumped `versionCode = 11`, `versionName = "0.6.2"` for clean in-place incremental update over Build 10, verified `testDebugUnitTest` (`40/40`), and assembled/verified signed `app-release.apk`.
- [ ] Manual incremental owner install (`adb install -r`) & post-install contrast/GPay verification of `v0.6.2` Build `11`, followed by git commit & push confirmation.

---

## Build 10 (`v0.6.1` / Build `10`) — Implemented & Release-Signed *(2026-12-08 — Pending Manual Install & Device Acceptance)*

> **Scope & Verification:** Offline-only (`INTERNET` and Location permissions remain absent). `testDebugUnitTest` (**32/32 tests across 13 suites, 0 failures, 0 skipped**) and signed `:app:assembleRelease` (`app/build/outputs/apk/release/app-release.apk`, **53,884,738 bytes**, SHA-256 `D807069F369DF9A0857A3A102F8029F49110577303615B33666064A539EE1DA3`, APK Signature Scheme v2 verified) completed. Manual install and post-install device testing remain with the owner.

- [x] **1. Fix Bottom-Placed Search Widget IME Jitter / Screen Flicker (`HomeShellScreen.kt`, `BuiltinWidgets.kt`, `WidgetStackCard.kt`):**
  - Anchored `SearchWidgetCard` to unshifted `restingBounds` (compensating for `appliedImeShiftPx` while idle and locking bounds once `isEditing` starts), plus auto-resetting on IME dismiss or window size changes so `searchImeShiftPx` holds rock-solid without oscillation.
- [x] **2. Fix App Icon Shape Rendering Not Applying Visually (`InstalledAppsRepository.kt`, `IconPackManager.kt`, `BoringTheme.kt`, `ShortcutComponents.kt`, `PinShortcutActivity.kt`):**
  - Added `renderShapeReadyIconBitmap` rendering `AdaptiveIconDrawable` `background` and `foreground` layers full-bleed at exact `108dp→72dp` scale (`0.25f` bleed) without Android's default system mask, normalizing legacy non-adaptive icons onto subtle plates, preserving profile badges inside the safe zone, and including shape state in `IconRenderConfig` / shortcut icon cache keys.
- [x] **3. Optional Per-Card Adaptive Smoked Frost Over Light & Diagonal Wallpapers (`BoringSurfaceEffects.kt`, `BoringTheme.kt`, `LauncherSettingsSheet.kt`, `LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`, `MainActivity.kt`, `HomeShellScreen.kt`):**
  - Added **Adaptive Smoked Frost** under **Settings → Wallpaper Engine** (persisted in DataStore + JSON backup, leaving `Transparent Background` widgets untouched). Samples a `6×6` crop grid per card/folder/dock inside `FrostedGlassBackdropLayer` (`mean` + `80th-percentile` luminance, with `ambientColors` fallback) to keep airy frost over dark regions and deepen bright or diagonal-straddling cards for clean white typography without text shadows.
- [x] **4. Restrict Muzei Integration to Muzei + Backdrops Only (`WallpaperEngine.kt`, `LauncherSettingsSheet.kt`):**
  - Removed standalone signature-protected `MuzeiArtProvider` discovery entries and cross-authority fallbacks; kept only **Muzei (Backdrops)** via `content://com.google.android.apps.muzei/artwork` with clear `Open Muzei → Sources → Backdrops` guidance alongside **Local Folder** and **Manual**.
- [x] **5. Fix Wallpaper Source Switching, `Manual` Mode Auto-Reset, Zero-Leak Isolation & Backdrop Sync (`WallpaperModels.kt`, `WallpaperEngine.kt`, `WallpaperRotationWorker.kt`, `LauncherPreferencesRepository.kt`, `MainActivity.kt`, `HomeShellScreen.kt`):**
  - Added `WallpaperSourceMode.MANUAL` (`Manual`) and persisted `wallpaperLastSystemId`. External `WallpaperManager` updates (`OnColorsChangedListener` + `getWallpaperId(FLAG_SYSTEM)` mismatch on resume/init) reset source to `Manual`, cancel `WallpaperRotationWorker`, purge stale `frosted_backdrop.jpg`, and re-sync Frosted surfaces from the active system wallpaper (or `ambientColors` / live blur fallback).
  - Isolated source/folder switches cleanly (clearing `lastSlot`/`lastIndex`/`lastAppliedMs`), updated `recordWallpaperApplied` + `cacheFrostedBackdrop` strictly after `setBitmap` succeeds, fixed `WallpaperRotationWorker` source checks for Muzei mode, updated `setWallpaperFolder` to select `LOCAL_FOLDER`, and removed all offline `http`/`https` `web_uri` fetches.
- [x] **6. Folder Grouping & "Add to Folder" for Pinned Browser Shortcuts (`LauncherEntities.kt`, `BoringDatabase.kt`, `LauncherDao.kt`, `LauncherWorkspaceRepository.kt`, `ShortcutComponents.kt`, `FolderTile.kt`, `FolderPopupDialog.kt`, `HomeShellScreen.kt`, `LauncherBackupManager.kt`):**
  - Upgraded `FolderItemEntity` (`BoringDatabase` **v8** `MIGRATION_7_8`) with `itemType` and `customLabel`, added JSON backup/restore parity for shortcuts inside folders, enabled Home/Dock drag-and-drop & move-mode collisions between `SHORTCUT` and `SHORTCUT`/`APP`/`FOLDER`, exposed `Folder` & `Add to Folder` in `ShortcutActionSheet` / `PlacementQuickActionOverlay`, and rendered/launched shortcuts cleanly in `FolderTile` and `FolderPopupDialog`.
- [x] **7. End-of-Cycle Signed Release Build (`keystore.properties`, `app/build.gradle.kts`):**
  - Bumped `versionName = "0.6.1"`, `versionCode = 10`, and built signed Release APK `app/build/outputs/apk/release/app-release.apk` (`isMinifyEnabled = false`, `application-debuggable` absent).
- [x] **8. Outside-Launcher App Lock Without Accessibility (`UsageStatsRepository.kt`, `AppLockMonitorService.kt`, `BoringAccessibilityService.kt`, `AppLockGateActivity.kt`, `accessibility_service_config.xml`, `AndroidManifest.xml`, `strings.xml`, `LauncherSettingsSheet.kt`, `MinimalFocusScreen.kt`, `MainActivity.kt`):**
  - Replaced `BoringAccessibilityService`'s `TYPE_WINDOW_STATE_CHANGED` window listener with `PACKAGE_USAGE_STATS`-based monitoring (`ForegroundPackageTracker` + screen-aware `AppLockMonitorService`), retaining `GLOBAL_ACTION_LOCK_SCREEN` and `GLOBAL_ACTION_NOTIFICATIONS` gestures as optional Accessibility-only actions and adding `Usage Access` + `"Display over other apps"` guidance in Settings & Focus.
- [ ] Manual owner installation & post-install acceptance of `v0.6.1` Build `10` (`app/build/outputs/apk/release/app-release.apk`) — export `.json` backup before replacing Debug Build 9, verify GPay compatibility, Search IME stability, Icon Shapes, Adaptive Smoked Frost, Manual/Muzei/Local wallpaper isolation, Shortcut folder grouping, and Usage-Access outside-launcher App Lock.

---

## Build 9 (`v0.6.0` / Build `9`) — Implemented *(2026-12-07 — Debug Build Only; Pending Manual Device Check)*

> **Scope & Boundaries:** Offline-only (`INTERNET` and Location permissions remain absent). Delivery scope completed for this pass is source implementation + documentation + `:app:assembleDebug` only (`73,952,476` bytes, SHA-256 `27F32DA9CAF0B8B6AA343E1AD7C0992E4EA269ABB3E85E1C0FAEBB941CC72E4D`; automated unit tests, ADB install, and phone runtime verification were intentionally omitted per delivery instructions).

- [x] **1. Theme-Synced Web Search Widget (`BuiltinWidgetType.SEARCH`, `BuiltinWidgets.kt`, `MinimalSystemActions.kt`, `AndroidManifest.xml`, `WidgetActionSheet.kt`, `HomeShellScreen.kt`):**
  - Added built-in `Search` widget synced with active surface aesthetic (`Minimalist`, `Material`, `Fluid Expressive`, `Frosted`, `Neon`, and `Transparent Background`), configurable search engine preset, idle tap-to-edit (preventing text-selection/long-press conflicts), and IME overlap shift.
  - Pressing the search icon or keyboard Enter/Search opens the device's **default browser** (`ACTION_VIEW` + `CATEGORY_BROWSABLE` resolved against `https://example.com` with `<queries>` visibility) with the typed query searched.
- [x] **2. Browser "Add to Home Screen / Shortcut Link" Support (`PinShortcutActivity.kt`, `AndroidManifest.xml`, `InstalledAppsRepository.kt`, `LauncherWorkspaceRepository.kt`, `ShortcutComponents.kt`, `HomeShellScreen.kt`):**
  - Handled `android.content.pm.action.CONFIRM_PIN_SHORTCUT` (`LauncherApps.PinItemRequest`) via translucent confirmation dialog so browsers (Chrome, Firefox, Edge, Brave, etc.) can pin shortcuts directly onto BoringLauncher's Home grid.
  - Added `PlacementItemType.SHORTCUT` support across Home grid, Dock, drag-and-drop (swapping cleanly without spurious app-folder collisions), Move, Rename, Remove, disk icon caching (`shortcut_icons/`), and JSON Backup/Restore.
- [x] **3. Focus Mode Per-App Time Limits & Launcher App Lock PIN (`MinimalModels.kt`, `LauncherPreferencesRepository.kt`, `AppLockManager.kt`, `LauncherSettingsSheet.kt`, `MinimalFocusScreen.kt`, `MinimalShell.kt`, `MainActivity.kt`, `BoringAccessibilityService.kt`, `AppLockGateActivity.kt`):**
  - Added a shared 4–8 digit numeric Launcher **App Lock PIN** (`PinHashHelper` salted SHA-256 hash stored locally; independent from device lock PIN) managed in Regular Launcher Settings (`LauncherSettingsSheet`).
  - Added per-app daily time limits inside Minimal Mode Screen 4 (`MinimalFocusScreen`) + central launch gating (`requestGatedLaunch`) across Regular Home, Dock, Shelf, Drawer, Folders, Shortcuts, Notifications, and Minimal Mode, plus opt-in `BoringAccessibilityService` `typeWindowStateChanged` protection (`AppLockGateActivity`) for Recents/notification opens and foreground overruns with `"This visit"`, `"15 min"`, and `"Today"` unlock passes.
- [x] **4. Digital Wellbeing App-Time Parity Investigation & Aggregator Fix (`UsageStatsRepository.kt`):**
  - Fixed 4 divergence root causes in `UsageStatsAggregator` / `UsageStatsRepository`: added 12-hour pre-midnight lookback (`PRE_MIDNIGHT_LOOKBACK_MS`), closed intervals on `SCREEN_NON_INTERACTIVE` / `KEYGUARD_SHOWN` / `DEVICE_SHUTDOWN` / `DEVICE_STARTUP`, merged concurrent overlapping component intervals per package (`resumedComponentsByPkg` + `pkgOpenSince`), and tracked excluded launcher/SystemUI packages before closing ongoing sessions.
  - Documented remaining Android OS boundaries: privileged system cross-profile visibility (Work / Private Space) and long-term internal storage reserved for Digital Wellbeing, plus minute-floor formatting display.
- [x] **5. Screen-Time Widget Shows All Apps (`BuiltinWidgets.kt`, `LauncherEntities.kt`):**
  - Upgraded `ScreenTimeWidgetCard` (non-Focused Home Screen-Time widget) to display a scrollable list of **all** used apps with proportional bars and durations matching Focus Mode, plus an expandable full-list dialog when tapped.
- [x] **6. Immediate Hold Options on Folders, Icons & Widgets in Home & Dock (`HomeInteractions.kt`, `HomeShellScreen.kt`, `HostedAppWidgetCard.kt`, `ShortcutComponents.kt`):**
  - Updated `DraggablePlacementBox` and `HostedAppWidgetCard` so holding an app, shortcut, folder, or widget on Home or Dock immediately triggers an anchored quick-options overlay (`PlacementQuickActionOverlay`) at long-press without waiting for finger release, while seamlessly dismissing the overlay and starting drag-and-drop if the user slides past `dragStartSlop`.
- [x] **7. Home Bottom Pagination Dots Vertical Alignment (`HomeShellScreen.kt`):**
  - Centered `PageIndicatorRow` inside a matching `48.dp` `Alignment.Center` container vertically aligned with the `48.dp` app drawer up-arrow pill button.
- [x] **8. Replace Serif Time with Pixel-Style Bubble Time Clock & Upgrade Bold Day (`ClockWidgetFaces.kt`, `ReferenceClockFaces.kt`):**
  - Replaced `SERIF_TIME` with `BUBBLE_TIME` (`Bubble Time`, mapping saved `SERIF_TIME` configurations cleanly) featuring multi-layered inflated contours, alternating theme container fills, and specular highlights in stacked 2×2 or wide layouts.
  - Upgraded `BOLD_WEEKDAY` (`Bold Day`) with extra-heavy rounded stroke thickening (`weight 950`), playful tilted/bounced letterforms, oversized tilted accent dot, and crisp time/date readout.
- [ ] Manual on-device verification of `v0.6.0` Build `9` (`app/build/outputs/apk/debug/app-debug.apk`) on Android 14+ hardware (default-browser search, browser `Add to home screen`, per-app PIN locks, Usage Access parity check, all-apps Screen-Time scroll, immediate Home/Dock hold quick-actions + drag handoff, pagination dot alignment, and `Bubble Time` / `Bold Day` clock faces).

---

## Build 8 (`v0.5.0` / Build `8`) — Implemented *(2026-12-06 — Pending Manual Device Check)*

### 1. Adaptive Launcher Icon (`Capsule Stack & B-Dot`) & App Name
- [x] **Native Adaptive + Monochrome Vector Icon (`res/mipmap-anydpi-v26/ic_launcher*.xml`, `res/drawable/ic_launcher_*.xml`, `AndroidManifest.xml`):**
  - Implemented **Concept 3 (`Capsule Stack & B-Dot`)** in vector drawables (`#111113` matte charcoal background, `#F5F2EA` stacked notched capsule bars, and `#FF6B35` accent dot within the adaptive safe zone).
  - Provided `<monochrome>` layer (`ic_launcher_monochrome.xml`) for Android 14+ Material You Themed Icons and Pixel Icon Generator support.
  - Wired `android:icon="@mipmap/ic_launcher"` and `android:roundIcon="@mipmap/ic_launcher_round"` on `<application>` in `AndroidManifest.xml`; retained app display name **`BoringLauncher`** in `strings.xml`.

### 2. Minimal Mode Screen 1 (`MinimalClockSoundScreen`) Refinement
- [x] **Matched Dial & Switcher Alignment + Enlarged Dial (`MinimalClockSoundScreen.kt`):**
  - Moved the horizontal `Media | Ring` switcher directly above the Dial column so both share exact column width (`Modifier.weight(1f)`), enlarged the rotary volume dial (`232.dp` portrait / `196.dp` compact), and centered Screen 1 vertical spacing above the bottom dock.
- [x] **Unified Sliding-Thumb Segmented Controls (`MinimalTheme.kt`, `MinimalClockSoundScreen.kt`, `MinimalEssentialsScreen.kt`):**
  - Upgraded `MinimalSegmentedToggle` (Horizontal: `Media | Ring`, `6 | 9`) and added `MinimalVerticalSegmentedToggle` (Vertical: `Ring | Vibrate | Silent`) using a shared spring-animated active pill inside `p.surfaceElevated` tracks (snapping cleanly under Reduced Motion).

### 3. Minimal Mode Screen 2 (`MinimalEssentialsScreen`) Balance & Tools
- [x] **4-Tile Utility Row Including Biometric-Safe Lock Screen (`MinimalEssentialsScreen.kt`, `MinimalShell.kt`):**
  - Expanded `UtilityToolsRow` into 4 equal tiles (**`Torch | Settings | Calculator | Lock`**) invoking `LauncherSystemActions.lockScreen()` with a Snackbar shortcut to Accessibility Settings when the gesture service is off.
- [x] **Synced Quick Scratchpad & Daily Top-3 Checklist (`MinimalEssentialsScreen.kt`, `MinimalModels.kt`, `LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`):**
  - Added a compact **Quick Scratchpad** card synced with Room `scribble_notes` (`SHELF_NOTE_PLACEMENT_ID = -100L`) and a **Daily Top-3 Checklist** card (`DailyChecklistItem` / `MinimalChecklistCodec`, JSON backup/restore compatible) balanced below `Stopwatch` in portrait and across both columns on tablet.

### 4. Minimal Mode Screen 4 (`MinimalFocusScreen`) Declutter
- [x] **Remove Export/Import Backup Card from Screen 4 (`MinimalFocusScreen.kt`, `MinimalShell.kt`, `MainActivity.kt`):**
  - Removed the `Backup & Restore` panel and callbacks from `MinimalFocusScreen` / `MinimalShell`, keeping unified `.json` Backup/Restore solely in Regular Settings (`LauncherSettingsSheet`).

### 5. Tactile Haptics Audit Sweep
- [x] **System-Consistent Haptics (`BoringHaptics.kt`, `MinimalClockSoundScreen.kt`, `MinimalEssentialsScreen.kt`, `MinimalAppsScreen.kt`, `MinimalComponents.kt`, `AppDrawerOverlay.kt`, `WidgetStackCard.kt`, `HomeShellScreen.kt`, `LauncherSettingsSheet.kt`, `AutoMinimalRulesSection.kt`, `WidgetActionSheet.kt`):**
  - Added `segmentTick()` (`SEGMENT_TICK`) and `dragTick()` (`SEGMENT_FREQUENT_TICK`) helpers in `BoringHaptics.kt`.
  - Wired `dragTick()` on A–Z first-letter section boundary crossings in both `MinimalAppsScreen` and `AppDrawerOverlay`, `tick()` on Widget Stack / Home / Drawer category page settles and settings steppers, `segmentTick()` on Dial steps (with `confirm()` at `0%`/`100%` bounds), Notification card flips, `Media|Ring`/`Ring|Vibrate|Silent`/`6|9`/Drawer mode toggles, and `tap()` across clock, calendar chips, buttons, switches, chips, and accordions.

### 6. Build Verification & Pre-Open-Source Checklist
- [x] **Standing Docs & Release CI Setup:** Root [AGENTS.md](../../AGENTS.md), [PROJECT.md](../../PROJECT.md), open-source [README.md](../../README.md), optional signing config in `app/build.gradle.kts`, and on-demand [release.yml](../../.github/workflows/release.yml) added.
- [x] **Automated Unit Tests (`testDebugUnitTest`):** `29/29` unit tests passed across `12` test suites (`0` failures, `0` skipped), including `MinimalChecklistCodec` round-trip and cap tests in `MinimalModelsTest.kt`.
- [ ] Manual device verification of `v0.5.0` Build `8` (`app-debug.apk`) on Pixel/Android 14+ hardware (including Pixel Themed Icon / adaptive icon check, haptics feel, and Screen 1/2/4 checks).

---

## Planned Next Build (`v0.4.0` / Build `7`) — Finalized Scope *(Implemented 2026-12-06 — Pending Manual Device Check)*

> **Privacy boundary locked:** Keep BoringLauncher **100% offline/network-free** (`INTERNET` and Location permissions remain omitted; Weather widget intentionally excluded).

### 1. Shelf & Focus Refinements (Reqs 1, 2, 4, 5)
- [x] **Shelf 3rd-Party Widget Size Management (`LeftShelfPage.kt`, `HomeShellScreen.kt`, `LauncherWorkspaceRepository.kt`, `HostedAppWidgetCard.kt`):**
  - Fixed the broken Shelf resize path (`HomeShellScreen.kt` previously passed `container = PlacementContainer.HOME.name` into `resizeHomePlacement()`, causing `HomePlacementSolver.canPlaceWithSpan` against Home grid bounds to fail silently).
  - Added dedicated `resizeShelfWidgetRows(...)` height management (`S / M / L / XL` size pill cycling `96 / 156 / 228 / 316 dp`) and rounded clipping for oversized widgets.
- [x] **Shelf 3rd-Party Widget Reordering & Persistence (`LeftShelfPage.kt`, `LauncherWorkspaceRepository.kt`, `LauncherDao.kt`):**
  - Separated size vs. sequence cleanly: added Up/Down move buttons and atomic `reorderShelfPlacements` persistence in Room `home_placements` (`container = 'SHELF'`).
- [x] **Expressive Material 3 Wavy Progress Bar in Focus Mode (`MinimalFocusScreen.kt`):**
  - Replaced the flat Focus remaining-time bar with Material 3 Expressive `LinearWavyProgressIndicator`, flattening (`amplitude = { 0f }`) under Reduced Motion.
- [x] **Immersive Status Bar Hiding During Focus Mode (`MinimalShell.kt`, `MainActivity.kt`):**
  - Hides `WindowInsetsCompat.Type.statusBars()` with `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE` while active Focus runs, restoring automatically on Focus end or exit.

### 2. New Pre-Shipped Built-In Widgets (Local, Private & Theme-Synced)
- [x] **Next Wallpaper Tile (`BuiltinWidgetType.NEXT_WALLPAPER`):**
  - Theme-synced tile invoking `wallpaperEngine.applyNextWallpaper(forceAdvance = true)` on click for Local SAF folders and Muzei/Backdrops.
- [x] **Media Now-Playing Bar (`BuiltinWidgetType.MEDIA_PLAYER`):**
  - Local `MediaPlaybackController` (`MediaSessionManager` reusing Notification Listener access) showing track/artist + Play/Pause/Prev/Next controls.
- [x] **Screen-Time Budget Pill (`BuiltinWidgetType.SCREEN_TIME`):**
  - Reuses `UsageStatsRepository` to show today's foreground duration against customizable daily goal chips (`1h`–`5h`).

### 3. Smart Auto-Rules (Zero-Server, Zero-Location Context Switching)
- [x] **Minimal Mode Auto-Rules Engine (`SmartAutoRules.kt`, `LauncherPreferencesRepository.kt`, `AutoMinimalRulesSection.kt`, `MainActivity.kt`):**
  - Time & weekday schedules + Charging / Bedtime triggers, quick presets, custom rule editor, auto-enter & optional auto-return, and sticky manual override until the next window/trigger.

### 4. Swipeable Widget Stack Container (Built-In + 3rd-Party Widgets)
- [x] **Widget Stack Container (`WidgetStackCard.kt`, `LauncherEntities.kt`, `BoringDatabase.kt` v7 `MIGRATION_6_7`, `WidgetActionSheet.kt`, `HomeShellScreen.kt`):**
  - Resizable Home container (`HorizontalPager` + bottom pagination dots) stacking both Built-in widgets and 3rd-party `AppWidgetHostView`s, with Stack management in `WidgetActionSheet` (`Add`, `Move Up/Down`, `Remove`, nested scribble/photo folder config, `appWidgetId` cleanup) and full `LauncherBackupManager` export/import support.

---

## Immediate Testing / Next Build Candidates (Device Verification & Quick Wins)
- [ ] On-device smoke test of Debug APK (`app-debug.apk`) on Android 14+ Phone & Tablet (or emulator)
  - [ ] Verify Frosted live backdrop blur + Folder hero open/close animation feel smooth at 120Hz
  - [ ] Verify Drag-from-Drawer onto Home Folder & Home empty slots across both pages
  - [ ] Verify 3rd-party widgets with **Transparent Background** toggle enabled across your installed widgets
  - [ ] Verify Separate Home vs. Drawer Icon Pack switching (including Icon Pack Studio packs)
  - [ ] Verify Clock widget styles (all 5 Digital & 5 Analog faces) across different grid footprints (`2x1`, `2x2`, `4x2`)
- [ ] Optional: Replace deprecated Compose `rememberModalBottomSheetState(skipPartiallyExpanded = true)` calls in `CategoryOrganizerSheet.kt` and `WidgetPickerSheet.kt` and `onActivityResult` in `MainActivity.kt` cleanly

---

## Phase 6 — Notification Stack, Awareness & Portable Backup *(Planned)*
- [ ] **Notification Integration (`NotificationListenerService`):**
  - [ ] Opt-in listener service + permission setup flow in Settings
  - [ ] Notification dots / unread badges on Home, Dock, Folder, and Drawer icons
  - [ ] **Notification Stack Built-In Widget:** Live active + persisted notification history card on Home; tap launches target app/notification action; supports Transparent Background
- [x] **Portable Export / Import Backup:** *(Implemented in `v0.3.1` Build `6` — `LauncherBackupManager`)*
  - [x] Versioned JSON export via SAF (`CREATE_DOCUMENT`) covering Phone & Tablet grids, Dock config, Folders/items, Categories, App overrides, Scribble notes, custom fonts, Minimal Mode preferences, and Theme/Wallpaper preferences
  - [x] JSON import (`OPEN_DOCUMENT`) with confirmation dialog, ID remapping, validation & graceful handling for uninstalled apps and non-portable 3rd-party OS widgets
  - [ ] Optional quick local layout snapshots (save/restore snapshot before experimenting)
- [ ] **Advanced Optional Polish:**
  - [ ] Optional Biometric Gate (`BiometricPrompt`) for opening the **Hidden Apps** view
  - [ ] Optional lightweight swipe-up secondary launch actions on Home/Dock icons or folders
  - [x] Release signing config setup via external untracked `keystore.properties` (verified locally via `:app:signingReport`; GitHub Secrets optional for CI releases)

---

## User-Added Requests for Next Build
*(Logged from device testing feedback on 2026-12-05 — completed in Phase 6 / Next-Build Sprint!)*

### Home Grid, Drag-Drop & Pages
- [x] **1. Multi-Cell (e.g. 3×2) Drag Footprint & Drop Highlight Fix:**
  - Dragging a `3×2` folder/widget highlights only a single cell and treats the finger position as top-left, causing valid 1-row/1-col shifts (like moving down into 1 free bottom row) to clamp awkwardly or fail.
  - Fix `DropTargetSolver` / `HomeShellScreen` to track the dragged item's full `(spanCols × spanRows)` footprint (accounting for grab offset / clamped anchor inside grid bounds) and highlight the full `spanCols × spanRows` destination footprint live on the grid.
- [x] **3. Add / Manage Home Screen Pages Easily:**
  - Provide an obvious, discoverable control to add (and remove/reorder) Home screen pages directly from the Home screen / page indicator or Settings (beyond buried Grid settings).
- [x] **12. Smooth Cross-Page Dragging (Apps, Widgets, Folders):**
  - Ensure dragging icons, widgets (including 3rd-party `AppWidgetHostView`), and folders smoothly across multiple Home screen pages works reliably near screen edges without losing touch tracking or requiring manual page switches.

### Folders, Shapes & Theme Polish
- [x] **9. Distinct Folder Shapes (`Circle`, `Rounded`, `Pill`):**
  - Right now `Circle`, `Rounded`, and `Pill` look nearly identical when a folder has 5+ items on an expanded/rectangular grid.
  - Make **Circle** render as a true circular container (with `aspectRatio(1f)` centered or true circular clipping around inner icons), keep **Rounded** as standard rounded rect, and give **Pill** a genuinely distinct capsule/stadium geometry (full 50% capsule corners + distinct inner padding/grid layout so it never looks like Rounded).
- [x] **10. Stronger Visual & Motion Contrast Between `Fluid Expressive` vs. `Material` (Flat):**
  - Both currently still feel too close visually/behaviorally.
  - Make **Material** strictly flat/classic M3 (solid tonal surfaces, crisp square-ish/standard corners, minimal motion), and push **Fluid Expressive** much further with vibrant M3 Expressive pastel/bold container pairings, variable expressive shape language (asymmetric/pill/squircle containers, segmented buttons/tabs), and lively spring-driven UI reactions across Home, Settings, Drawer, and Sheets.
- [x] **11. Home Screen Wallpaper Blur Control:**
  - Add a **Wallpaper Blur** slider/level in Launcher Settings alongside **Wallpaper Dimming (Scrim)** (`window.setBackgroundBlurRadius` when on Home, composable with overlay blur).

### Fonts, Icons & Built-In Widgets
- [x] **2. Pre-Shipped Fonts: Montserrat & Poppins:**
  - Bundle `Montserrat` and `Poppins` font weights (SIL OFL) in `res/font/` and expose them in **Font & Labels** alongside existing presets and custom font import.
- [x] **7. Pre-Shipped Photo Slider Widget:**
  - Add a new built-in, resizable **Photo Slider** widget (`BuiltinWidgetType.PHOTO_SLIDER`) with per-widget config: choose local SAF folder, slide transition animations (fade, slide, zoom/ken-burns), slideshow interval duration, and Transparent Background support.
- [x] **8. Wallpaper Engine Source Hookup with Backdrops (via Muzei Provider / Art Source):**
  - Investigate whether **Backdrops** exposes a `MuzeiArtProvider` / `ContentProvider` or wallpaper-sharing integration that BoringLauncher can query/subscribe to alongside local SAF folders (note: check `queries` / `MuzeiArtProvider` contract and whether Backdrops exports an accessible provider vs internal-only).

### App Drawer, Categories & Profiles
- [x] **4. Custom Minimalist Icons for Drawer Categories + Horizontal Swipe Between Categories:**
  - Add a curated built-in minimalist monochrome/vector icon set (generic category glyphs like Work, Social, Media, Games, Finance, Travel, Tools, Shopping, etc.) selectable per drawer category.
  - In Drawer **Categories** mode, support horizontal left/right swipe (`HorizontalPager`) to cycle between categories smoothly in addition to tapping category pills at the bottom.
- [x] **5. Android 15+ Private Space Apps Support in Drawer:**
  - Discover and display/toggle **Private Space** profile apps cleanly in the App Drawer (using Android 15 `UserManager` private profile flags/queries, unlock/lock state awareness, and badging/separate Private Space section without leaking apps when locked).
- [x] **6. Clear / Intuitive Delete & Remove Category Flow:**
  - Make deleting/removing any drawer category obvious and 1-tap discoverable (e.g., inside `CategoryOrganizerSheet` and Categories header/edit sheet, not only via long-pressing bottom category chips).
- [x] **13. Persist Last Selected Category Inside Drawer:**
  - In addition to remembering `A–Z` vs `Categories`, persist the **last selected category ID** (or `Other`) across drawer closes, screen unlocks, and restarts.
- [x] **14. Floating Resize / Move Top Banner (Fix Screen Flicker):**
  - Currently `"Tap a slot to place..."` and `"Drag edges to resize"` render inside the main Home `Column`, pushing the Home Grid down on entry and snapping it back up on dismiss.
  - Overlay them cleanly inside the root `Box` (`Alignment.TopCenter` with `AnimatedVisibility` + `systemBars` padding) so the Home grid & widgets never shift or flicker when entering/exiting Resize or Move mode.
- [x] **15. Size-Responsive Widget Scaling (Clock & Built-In Widgets):**
  - Currently Digital Clock faces and other built-in widget text/spacing use fixed typography/dp values regardless of widget span (`2x1` vs `4x2` vs `4x4`).
  - Use `BoxWithConstraints` dimensions cleanly so Clock digits, date tags, Quick Actions tiles, Scribble Pad typography, and future Photo Slider / Shelf cards scale proportionally with the resized widget footprint.
- [x] **16. Optional Left-of-Home Shelf (`-1` Page Swipe Right from Home Page 1):**
  - *(Candidate / design in review)* Optional swipe-right Shelf panel to keep the main Home grid minimal while housing quick-glance tools (e.g., expanded Scribble notes, Clock/Calendar agenda, Quick Actions/Device toggles, Recent/Pinned apps, Step/Battery or 3rd-party widget canvas, Notification Stack from Phase 6).

---

## Next Build Requirements — On-Device Audit & Material vs. Fluid Expressive Overhaul *(Completed 2026-12-05)*

### 1. Material vs. Fluid Expressive Clear Separation (Visual + Interactive Motion)
- [x] **Distinct Visual & Color Architecture (`BoringTheme.kt`, `BoringSurfaceEffects.kt`):**
  - **Material** stays flat/classic M3: matte `surfaceContainer` fills, subdued `outlineVariant` borders, standard `12–16.dp` rectangular corners, and non-bouncy `tween` transitions.
  - **Fluid Expressive** uses high-chroma M3 Expressive color-blocking (`primaryContainer` / `secondaryContainer` / `tertiaryContainer` paired accents + `contrastSafeInk`), sculptural `28–34.dp` corners, and vibrant diagonal gradients.
- [x] **Real Component Shape-Morphing & Spring Choreography:**
  - Wired `rememberExpressivePressShape`, `rememberExpressiveShapeMorph`, `rememberAdaptiveCardShape`, and bouncy spring physics (`tactilePressScale`, Drawer tabs/pills, Shelf cards & chips, Quick Actions tiles, Page indicator controls, App tiles, Settings accordions, and Folder open/close).

### 2. Device Audit Fixes & User Refinements
- [x] **Frosted Crystal Glass Pill Matching Gemini Reference (`BoringTheme.kt`, `BoringSurfaceEffects.kt`, `BuiltinWidgets.kt`):**
  - Tuned dark `FROSTED` tokens & `cardFill`/`cardBorder` to sheer translucent crystal frost with bright directional upper-edge refraction (`0.74f -> 0.12f -> 0.42f` white rim) and sleek `1`-row Quick Actions pill proportions without harsh dividers, while keeping 3rd-party widget backgrounds (e.g. Firefox Focus) untouched by default.
- [x] **Backdrops / Muzei Provider Permission & Diagnostic Fallback (`AndroidManifest.xml`, `WallpaperEngine.kt`, `LauncherSettingsSheet.kt`):**
  - Declared `com.google.android.apps.muzei.api.ACCESS_PROVIDER` in `AndroidManifest.xml` and surfaced actionable `SecurityException` vs. empty-artwork diagnostics in `WallpaperEngine` and Settings.
- [x] **Private Space Only in Drawer A–Z (`AppDrawerOverlay.kt`):**
  - Removed `Private Space` from Categories view (`Category` pages and adaptive sheet height) so compact categories stay small and thumb-reachable; retained `Private Space` exclusively in `A–Z`.
- [x] **Shelf Bottom Padding & `100%` Battery Tile Clipping (`LeftShelfPage.kt`):**
  - Increased `LeftShelfPage` bottom `contentPadding` (`36.dp`) to clear the floating page indicator cleanly and reformatted the Battery card so `100% ⚡` never drops/wraps off.
- [x] **Settings Sheet Accordion Switching & Full-Height Behavior (`LauncherSettingsSheet.kt`):**
  - Enabled `rememberModalBottomSheetState(skipPartiallyExpanded = true)` and `BringIntoViewRequester` smooth reveal when switching accordions.

### 3. Premium Tactile & Motion Polish
- [x] **Unified Press-Spring + Haptic Feedback:** Wired `tactilePressScale`, `rememberExpressivePressShape`, and `rememberBoringHaptics()` across Dock slots, Page Indicator `+` / `^`, Drawer pills, Quick Actions, and Shelf controls (`Torch` warm amber active glow).
- [x] **Subtle Horizontal Wallpaper Parallax (`HomeShellScreen.kt`):** Synced `WallpaperManager.setWallpaperOffsets` cleanly with horizontal `HorizontalPager` scroll across `Shelf <-> Home Pages`.
- [x] **Drawer & Folder Morph Transitions (`AppDrawerOverlay.kt`, `FolderPopupDialog.kt`):** Theme-aware spring morphs for Categories height, `ModePill`/category bar tabs, and Folder open/close.
- [x] **Live Focus SurfaceFlinger Blur, Frosted Contrast & Floating Concentric Rail (`HomeShellScreen.kt`, `WallpaperEngine.kt`, `BoringSurfaceEffects.kt`, `BoringTheme.kt`, `AppDrawerOverlay.kt`, `FolderPopupDialog.kt`, `BuiltinWidgets.kt`):** Fixed Android 15/16 `Dim Layer` focus culling (`FLAG_BLUR_BEHIND` + `FLAG_DIM_BEHIND` `dimAmount = 0.01f` + `updateViewLayout`), balanced Frosted slate/silver opacity + text shadows for readable typography, added ambient `WallpaperColors` sync, moved `DrawerIndexScrollerRail` into a floating `Box` overlay with tangent `arcTo` concentric circular ear geometry across `A`–`#`, and unified built-in & 3rd-party widget dragging through `DraggablePlacementBox` (`beyondViewportPageCount` + `suppressChildClicks`).


## v0.2.0 Build 2 — Premium + Drag Paging (2026-12-05)

- [x] Implement PD-01–PD-06 premium/drag scope in REQUIREMENTS.md.
- [x] Increment APK/settings identity to v0.2.0 Build 2.
- [x] Preserve layout/category/schema/application ID and signer; no recategorization or reseeding.
- [ ] Owner decision on testing method after checking limits — **explicitly deferred; run no tests yet**.
- [ ] Cross-page drag: icon, folder, built-in widget and hosted widget; both directions and multiple pages. Expect each page to fully settle, a visible destination and an accurate footprint.
- [ ] Release midway through a transition, then cancel another drag. Expect one settled destination, no duplicate/lost placement, and no partial page.
- [ ] Verify first/last-page boundaries and shelf exclusion; destination collisions and multi-cell footprints.
- [ ] Verify drawer search, clear/Back/IME, no results, hidden/private exclusion and long custom labels.
- [ ] Verify custom categories/Other unchanged, selected names, Other persistence, per-category scroll and overflow management.
- [ ] Verify all five themes, preview Apply/Cancel, Reduced effects, larger text, TalkBack and frame timing.

Build/install alone does not establish any unchecked item above. Earlier checked cross-page-drag entries are historical implementation records; they do not constitute Build 2 acceptance.

- [x] Build 2 Debug package inspected (identity, four ABIs, hash, matching signer) and installed in place on Pixel 6a. Runtime/automated acceptance remains unchecked.


## v0.2.1 Build 3 — Owner visual corrections + new clocks
- [x] B3-01: Light pearl Frosted cards/shelf/drawer/folders; preserve dock material.
- [x] B3-02: Compact drawer labels inside Font & Labels.
- [x] B3-03: 16dp drawer search bottom spacing.
- [x] B3-04: Near-opaque Organize Categories with matching readable text.
- [x] B3-05: Five new digital styles with live date/time and no fake weather.
- [x] B3-06: Four modern/funky analog styles with graphic shapes and capsule hands.
- [x] B3-07: New v0.2.1 Build 3 identity.
- [ ] Owner acceptance of glass brightness, organizer, spacing and new clock faces/footprints.
- [ ] Automated/runtime validation — explicitly deferred; do not run until owner authorizes it.
- Owner reported Build 2 widget/folder cross-page dragging worked. Retain that implementation unchanged.

- [x] Build 3 Debug assembled, package/signer/four ABIs/hash inspected, and installed in place.
- [ ] Owner review: reference-like glass colour/clarity and white/dark text readability on bright, dark and busy wallpapers; no automated or visual acceptance claimed.


## v0.2.2 Build 4 — Shared surface roles + manual photo navigation
- [x] B4-01–B4-03: Three reusable surface roles, shadow-free typography, paired inactive/selected ink, popup-style panels and quiet second-layer content.
- [x] B4-04: Unframed page dots, compact arrow/48dp touch region, build info at settings end.
- [x] B4-05: 48 searchable Material category icons, saved keys retained.
- [x] B4-06–B4-07: Left/right photo navigation, double-tap viewer, 0-second manual mode and timer reset after manual advancement.
- [ ] Owner review of visual and photo behavior; automated/runtime validation remains deferred.
- [ ] Revise/run PhotoSliderConfig tests for explicit zero support if/when testing is authorized.

- [x] Build 4 Debug package/identity/signer/four ABIs/hash inspected and installed in place.
- [ ] Owner runtime/visual acceptance remains pending; no tests run.

## Next Build — Owner UI Refinements (2026-12-06)

Status: implemented in `v0.3.0` Build `5`; unit tests & Debug APK install complete, on-device visual/interactive acceptance pending.

- [x] **Edit Category — bordered Save button:** Added a visible border around Save/Create (`ThemedActionPill` `outlinedConfirm = true`) matching the popup's rounded action styling and shadow-free typography.
- [x] **Drawer A–Z / Categories — consistent roundness:** Aligned outer segmented track corner radius (`24dp` / `14dp` flat Material), `4dp` uniform inset, and concentric inner `ModePill` corners (`20dp` / `10dp` flat Material) inside a shared track.
- [x] **Category three-dot menu — rounded styling:** Replaced the plain trigger and blunt dropdown with a `48dp`-target rounded surface-role trigger and rounded `DropdownMenu` (`22dp` / `16dp` Material, border, leading icons, shadow-free labels).


## Minimal Mode — v0.3.0 Build 5 (2026-12-06)

- [x] **MM-01 Navigation & mode separation:** Independent `LauncherMode` (`REGULAR` / `MINIMAL`) and `MinimalPreferences`, compact 4-icon bottom pill dock (Clock, Essentials, Apps, Focus), tab-only navigation, entry via Regular Launcher Settings (top quick action + Surface Aesthetic), and `Return to Regular Launcher` on Screen 4 preserving regular layout & aesthetic.
- [x] **MM-02 Clock & Sound:** Pure AMOLED black (Dark) and eggshell cream-white (Light) matte themes with restrained orange accent; digital clock (system 12/24h, taps to system Clock), month/year dot header, locale-aware 7-day strip (taps to Calendar), Media/Ring rotary volume dial with `-`/`+` accessible buttons, and Ring/Vibrate/Silent segmented control synced with `AudioManager` and Policy Access explanations.
- [x] **MM-03 Essentials & Tools:** Configurable `6` (`2×3`) or `9` (`3×3`) name-first app links with compact monochrome icons, Edit/replace/remove flows, 7-segment monotonic reboot-aware Stopwatch with Laps, and Torch / Settings / Calculator (+ replacement picker) utility row.
- [x] **MM-04 Apps & Notifications:** Deduplicated, group-summary-aware active notification stack with app-count collapsed cards, expandable items & real content intents; typography-led A–Z app list with non-autofocused search, hidden-apps & Private Space preservation, and existing long-press action sheet.
- [x] **MM-05 / MM-06 Appearance, Usage & Timed Focus:** Direct Light/Dark switcher, local-timezone `UsageStatsRepository` today foreground usage summary, timed Focus (`15m`/`25m`/`45m`/`60m`/`Custom`) hiding Screens 1–3, replacing the dock with a non-tappable `"Focusing · MM:SS"` status pill, concealing Focus notifications from both rendering & accessibility semantics until tapped, auto-re-concealing on background/lock/new session, and leaving calls/ringer/DND untouched.
- [x] **Owner & device verification:** Verified on Pixel 6a (`v0.3.0` Build `5` installed in-place): Regular Drawer (`A–Z`/`Categories` tabs, rounded Category overflow menu, bordered `Edit Category` Save pill), all 4 Minimal Mode screens, AMOLED dark / eggshell light palettes, 48dp volume controls, Focus dock status pill & concealed notification semantics, and intact exit back to Regular Launcher with zero fatal logcat errors.
