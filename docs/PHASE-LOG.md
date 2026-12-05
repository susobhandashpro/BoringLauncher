# BoringLauncher — Phase-Wise Implementation Log

Detailed record of completed phases, UX/usability passes, and verified build milestones for `com.susobhandash.boringlauncher` (Android 14+ / API 34+, Kotlin + Jetpack Compose, Phone & Tablet).

---

## Phase 0 — Project Scaffold & Architecture Foundation ✅
- Configured Gradle (`compileSdk = 37`, `minSdk = 34`, `targetSdk = 36`), Jetpack Compose Material 3, Room + KSP, DataStore Preferences, and WorkManager.
- Registered launcher activity (`CATEGORY_HOME`, `CATEGORY_DEFAULT`, `CATEGORY_MONKEY`) in `AndroidManifest.xml` with edge-to-edge insets, transparent wallpaper-backed window theme, and predictive back support.
- Built adaptive shell (`DeviceProfile` / `DeviceProfileDefaults`) separating Phone (5-icon dock default) and Tablet (8-icon dock default + landscape layout tuning).
- Added initial Launcher Settings shell triggered by long-press on empty Home space.

---

## Phase 1 — Core Home Grid, Dock & Categorized A–Z Drawer ✅
- Implemented app discovery via `LauncherApps` across user profiles (`InstalledAppsRepository`), including native Android app shortcuts, App Info, and Uninstall actions.
- Built multi-page Home grid (`HorizontalPager`) and persistent Dock (`HomePlacementSolver` + Room `home_placements`).
- Built swipe-up App Drawer (`AppDrawerOverlay`) with A–Z / `#` grouping (`AppCategoryMapper`), auto-seeded Categories mapped from Android `ApplicationInfo.category` with custom category create/rename/delete/assign, and Hidden apps visibility toggle.
- Added `AppActionSheet` for shortcuts, Home/Dock placement, category assignment, custom label/icon overrides, hide/unhide, App Info, and Uninstall.

---

## Phase 2 — Folders & Essential Gestures ✅
- Added Room `folders` and `folder_items` entities (`LauncherDao` + `LauncherWorkspaceRepository`) with collision-to-folder grouping and dissolve support.
- Added dual manual resizing: Home grid footprint (`spanCols × spanRows`) and open popup grid (`popupColumns × popupRows`).
- Implemented Folder cover styles: 2×2/3×3 mini-icon preview grid, minimalist vector glyphs (`FolderGlyphs`), and custom app-icon cover.
- Added `BoringAccessibilityService` (`GLOBAL_ACTION_LOCK_SCREEN`, biometric-safe double-tap-to-lock) and swipe-down notification shade expansion.

---

## Phase 3 — Visual Customization Engine ✅
- Implemented theme surface presets (`Minimalist`, `Material`, `Frosted`, plus `Fluid Expressive` added in the UX polish pass).
- Added 3rd-party icon pack discovery and XML `appfilter.xml` parsing (`IconPackManager`, `AppFilterParser`), per-app custom icon picker (`CustomizeAppDialog`), and Default-mode Material You themed icons.
- Enhanced compatibility with **Icon Pack Studio** and launcher theme receivers (`ACTION_MAIN` launcher query categories + `SET_THEME` / `APPLY_ICON_THEME` / `setGSLTHEME` intent filters).
- Added selectable icon shapes (`Default`, `Circle`, `Squircle`, `Rounded`, `Teardrop`, `Pebble`), icon scaling (`80%–125%`), typography presets + `.ttf`/`.otf` custom font import (`CustomFontStorage`), font scaling, and Home label toggle.

---

## Phase 4 — 3rd-Party Widgets & Built-In Widget Library ✅
- Implemented `LauncherWidgetHost` (`AppWidgetHost` + `ACTION_APPWIDGET_BIND` + `SizeF` responsive widget updates) and `HostedAppWidgetCard`.
- Added 3 theme-synced built-in widgets:
  1. **Clock Widget** (`ClockWidgetCard` + `ClockWidgetConfig`) opening the system Clock on tap.
  2. **Quick Actions Pane** (`QuickActionsWidgetCard`) with live hardware-synced **Torch** (`TorchController` via `CameraManager`), **Android System Settings**, and **Lock Screen**.
  3. **Scribble Pad** (`ScribblePadWidgetCard` + `ScribbleEditorDialog`) persisted in Room (`scribble_notes`) across unlocks and restarts.
- Added `WidgetPickerSheet` and `WidgetActionSheet`.

---

## Phase 5 — Optional Time-Based Wallpaper Engine ✅
- Added SAF folder selection (`OPEN_DOCUMENT_TREE` + persistable URI permissions) and local image discovery (`WallpaperEngine` / `WallpaperPlanner`).
- Implemented **Day / Night** schedule and **Interval rotation** modes with `Home`, `Lock`, or `Both` targets, plus optional legibility scrim (`0%–55%`).
- Scheduled periodic background rotation via `WallpaperRotationWorker`.

---

## Pre-Phase 6 UX, Aesthetic & Animation Refinement Pass ✅ *(Verified)*
*(Build & unit tests passing: `./gradlew.bat testDebugUnitTest assembleDebug` — 18 unit tests across 8 suites passing, 0 skipped/failed)*

### Usability & Reliability Fixes
- **Wallpaper Unlock Loop Fix (`WallpaperEngine`, `WallpaperRotationWorker`):** Added `Mutex`, 2-minute anti-bounce cooldown, timestamped interval gating (`wallpaperLastAppliedEpochMs`), `ExistingPeriodicWorkPolicy.KEEP` with 15-minute initial delay, and `Result.success()` to prevent rapid multi-swap loops on unlock.
- **60–120Hz High Refresh Rate (`MainActivity`):** Added `requestHighRefreshRate()` selecting the highest `refreshRate` matching active physical display mode in `onCreate`/`onResume`; aligned digital clock updates cleanly to minute boundaries.
- **App Drawer Pull-to-Close & Right-Side Index Scroller (`AppDrawerOverlay`):** Pull-down at scroll top (`NestedScrollConnection`) smoothly closes drawer without needing an `X` button; moved the A–Z / `#` scroller to a vertical right-edge rail supporting tap + finger scrubbing with haptic ticks and a bouncing preview bubble.
- **Last Drawer View Persistence (`LauncherPreferencesRepository`, `AppDrawerOverlay`):** Persists the last selected drawer mode (`A–Z` or `Categories`) across closes, unlocks, and restarts without letting temporary `Hidden` visits overwrite it.
- **Fast Batch Category Organizer (`CategoryOrganizerSheet`, `LauncherWorkspaceRepository`):** Multi-select sheet to toggle apps across categories in one pass with live draft counts, inline category creation, `All`/`Uncategorized`/`In Category` filters, search, and atomic `assignAppCategoriesBatch` commit.
- **True Drag-Drop & Edge Resize (`HomeInteractions`, `HomeShellScreen`, `HostedAppWidgetCard`):** Long-press-to-drag across Home pages, Dock, and **from App Drawer onto Home/Dock**, including auto edge page flip, floating drag ghost, and 4-edge draggable resize handles on Folders & Widgets.
- **Direct Drag-to-Folder (`HomeShellScreen`):** Dragging apps from either Home/Dock or App Drawer directly onto Home/Dock Folders highlights the folder (`Add` badge + magnetic swell) and adds the app directly into the folder.
- **Consistent Action Menus (`ActionSheetQuickBar`):** Fixed top 4-action row (`Move`, `Resize`/`Folder`, `Customize`/`Edit`, `Remove`) across App, Folder, and Widget action sheets for muscle memory.
- **Scribble Pad Cancel Data Loss Fix (`BuiltinWidgets`):** Fixed `remember(initialContent)` re-keying bug; added `snapshotOnOpen` so **Cancel** restores prior text and moved **Clear** to top-right with **Undo**.

### Visual, Theme, Widget & Folder Upgrades
- **Accordion Settings (`LauncherSettingsSheet`):** Single-open section accordions with animated chevrons and live Icon/Font/Surface previews.
- **Dock Customization (`DockCustomization`, `HomeShellScreen`, `LauncherSettingsSheet`):** Show/hide dock, 4 dock styles (`Edge Shelf`, `Floating Bar`, `Borderless`, `Line Shelf`), 4 backgrounds (`Theme`, `Ghost`, `Obsidian`, `Accent`), opacity slider, corner presets (`Crisp`, `Soft`, `Pill`), dock capacity stepper, and dock labels toggle.
- **Folder Appearance & Inside-Border Labels (`FolderTile`, `FolderAppearance`, `BoringDatabase` v5):** Moved labels cleanly inside folder borders; added per-folder shapes (`Rounded`, `Squircle`, `Circle`, `Soft Pill`, `Chamfer`, `Crisp`) and backgrounds (`Theme`, `Transparent` borderless, `Outline`, `Obsidian`, `Alabaster`, `Accent`, `Custom` swatches).
- **Hero Folder Open/Close & Playful Micro-Animations (`FolderPopupDialog`, `HomeShellScreen`, `ActionSheetQuickBar`, `AppDrawerOverlay`, `BuiltinWidgets`):** Folders spring-enlarge out from their closed bounds on Home/Dock and shrink cleanly back on close, with staggered inner icon reveals, mode cross-fades, staggered quick-bar pops, and active Torch/preview card bounces.
- **4 Surface Themes & True Milky Frosted Glass (`BoringTheme`, `BoringSurfaceEffects`, `HomeShellScreen`, `FolderPopupDialog`):**
  - Separated **Material** (flat tonal M3) from **Fluid Expressive** (dynamic colors + prism shimmer borders + spring bounce + press corner morphing).
  - Fixed **Frosted** black-tint issue with luminous milky slate/pearl frost surfaces + live Android backdrop blur (`window.setBackgroundBlurRadius`, `Modifier.blur` on Home behind overlays, and dialog `FLAG_BLUR_BEHIND`).
- **Separate Home & Drawer Icon Packs (`LauncherPreferencesRepository`, `BoringTheme`, `LauncherSettingsSheet`):** Optional **Separate Drawer Icon Pack** toggle allowing independent icon packs or Default System icons for Home vs. App Drawer.
- **10 Clock Styles (`ClockWidgetFaces`, `WidgetActionSheet`):** 5 Digital (`Split Bar`, `Big Stack`, `Retro 7-Seg`, `Pop Sticker`, `Cyber HUD`) + 5 Analog (`Swiss Dial`, `Pure Dot`, `Bauhaus Pop`, `Disco Gold`, `Aero Chrono`) with live miniature previews in Widget customization.
- **App-Grouped Searchable Widget Picker & Transparent Widgets (`WidgetPickerSheet`, `HostedAppWidgetCard`, `BuiltinWidgets`, `WidgetActionSheet`):** Searchable collapsible app cards with app icons and widget counts + per-widget **Transparent Background** toggle for both built-in and 3rd-party widgets.
