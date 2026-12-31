# BoringLauncher — Phase-Wise Implementation Log

> **BoringWidgets · 30 December 2026** — [Gemini handoff](BORING_WIDGETS_GEMINI_HANDOFF.md). Build 7 is installed with open owner-reported defects. Continue in the existing BoringWidgets worktree. The standalone module is untracked. Build 8 has not started.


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

---

## Phase 6 Sprint — Left Shelf, Photo Slider, Multi-Cell Drag & Dialog Overhaul ✅ *(Verified)*
*(Build & unit tests passing: `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon` — 21 unit tests across 9 suites passing, 0 skipped, 0 failed; debug APK: `app/build/outputs/apk/debug/app-debug.apk`)*

### Home Grid, Drag-Drop & Layout Fixes
- **Multi-Cell Footprint Drag & Live Highlight (`HomeInteractions`, `HomeShellScreen`, `DropTargetSolverTest`):** Updated `DropTargetSolver` with `spanCols`/`spanRows` + grab cell offset (`grabColOffset`, `grabRowOffset`) and full-footprint primary/error grid overlays so `3×2`+ items shift 1 row/col smoothly.
- **Cross-Page Drag Reliability (`HomeShellScreen`):** Keyed edge-flip coroutine on stable `dragEdgeDirection` so 1px pointer jitter never cancels page turns across Home pages `1..N`.
- **Discoverable Add Home Screen Page (`HomeShellScreen`, `LauncherSettingsSheet`):** Added `+` button beside `PageIndicatorRow` and raised `Home Pages` cap to `8`.
- **Floating Move/Resize Top Banner (`HomeShellScreen`):** Moved `"Tap a slot..."` and `"Drag edges to resize"` into a top-aligned floating overlay (`Alignment.TopCenter`) to stop grid layout shifts/flicker.
- **Settings Soft Accordion BG & Dialog Theme Consistency (`LauncherSettingsSheet`, `ThemedLauncherDialog`, `CategoryOrganizerSheet`, `FolderPopupDialog`):** Removed accordion card borders in favor of soft tonal surfaces and standardized dialogs/app pickers on `ThemedLauncherDialog` & `ThemedActionPill`.

### Folders, Shapes, Fonts & Wallpaper Engine
- **Distinct Folder Shapes (`IconShapes`, `FolderTile`):** True square `aspectRatio(1f)` + `CircleShape` clip for Circle, standard rounded rect for Rounded, and capsule stadium (`RoundedCornerShape(percent = 50)` + horizontal preview inset) for Pill.
- **Material vs. Fluid Expressive Contrast (`BoringTheme`, `BoringSurfaceEffects`):** Separated strictly flat M3 tonal Material containers/linear press from gradient tonal Fluid Expressive containers, animated prism borders, and bouncy spring press.
- **Pre-Shipped Fonts (`res/font/`, `VisualCustomization`, `BoringTheme`):** Bundled `Montserrat` (variable weights, SIL OFL) and `Poppins` (`Regular`, `Medium`, `SemiBold`, `Bold`).
- **Home Wallpaper Blur & Muzei/Backdrops Source (`WallpaperEngine`, `WallpaperModels`, `LauncherPreferencesRepository`, `AndroidManifest`):** Added `wallpaperBlurDp` control (`Off`–`25dp`) composable with Frosted overlay blur and Muzei `MuzeiArtProvider` discovery/rotation alongside local SAF folders.

### Drawer Categories, Private Space, Photo Slider & Left Shelf
- **Category Icons, Horizontal Swipe, Delete Flow & Persistence (`CategoryGlyphs`, `AppDrawerOverlay`, `CategoryOrganizerSheet`, `BoringDatabase` v6):** Added `iconKey` (`MIGRATION_5_6`), minimalist category icon picker, `HorizontalPager` category swipe, 1-tap Delete confirmation, and persisted `lastDrawerCategoryId`.
- **Android 15+ Private Space (`InstalledAppsRepository`, `InstalledApp`, `AppDrawerOverlay`):** Detected `USER_TYPE_PROFILE_PRIVATE`, added quiet-mode lock/unlock toggle, broadcast refresh, and dedicated **Private Space** drawer section.
- **Size-Responsive Widgets & Photo Slider (`ClockWidgetFaces`, `BuiltinWidgets`, `PhotoSliderWidget`, `WidgetActionSheet`):** Added `BoxWithConstraints` scaling to Clock/QuickActions/Scribble widgets and built `BuiltinWidgetType.PHOTO_SLIDER` (`Fade`, `Slide`, `Zoom Drift` transitions, speed selector, SAF folder picker, transparent bg).
- **Modular Left-of-Home Shelf (`LeftShelfPage`, `ShelfNotificationTracker`, `HomeShellScreen`, `MainActivity`):** Added swipe-right `-1` Shelf page with toggleable cards: Today Clock & Calendar Agenda (`READ_CALENDAR` opt-in), Notification Previews/Shade shortcut, Shelf Scribble Notes, Battery/Storage & Quick Controls, Recent Apps Strip, and scrollable 3rd-Party `AppWidgetHost` slots.

---

## Phase 6B — Visual Overhaul, Frosted Glass, Neon Glow & On-Device Polish ✅ *(Verified)*
*(Build & unit tests passing: `.\gradlew.bat testDebugUnitTest assembleDebug --no-daemon --console=plain` — 21 unit tests across 9 suites passing, 0 skipped, 0 failed; installed & verified on Pixel 6a `user 0`)*

### Aesthetics, Glass & Neon Engine
- **Neon Surface Aesthetic & Palette Derivation (`DeviceProfile`, `VisualCustomization`, `BoringTheme`, `BoringSurfaceEffects`, `LauncherSettingsSheet`):** Added `SurfaceStyle.NEON` with 6 curated presets (`Cyber Cyan`, `Neon Pink`, `Volt Lime`, `Amber Pulse`, `Ultraviolet`, `Laser Red`), equal-width 6-column color swatches, mathematical HSV secondary/tertiary/obsidian derivation, and `Modifier.neonGlowBorder` (`BlurMaskFilter` outer/inner glow + core rim) across Dock, Quick Actions, Scribble, Shelf, Drawer, and Settings cards.
- **Gemini Crystal-Smoky Frosted Glass (`BoringTheme`, `BoringSurfaceEffects`, `WallpaperEngine`, `BuiltinWidgets`, `HomeShellScreen`, `AppDrawerOverlay`):**
  - Tuned dark `FROSTED` neutral smoky mist, soft `0.85.dp` etched glass rims, divider-free `QuickActionsWidgetCard` capsule, full `50%` semicircular `PILL` / `28.dp` `SOFT` Frosted Dock curvature, and removed muddy shadows on translucent `Theme`/`Ghost` Docks.
  - Added localized `FrostedGlassBackdropLayer` backed by a cached 2-pass blurred wallpaper bitmap (`frosted_backdrop.jpg` in `WallpaperEngine`), plus `WindowManager.LayoutParams.FLAG_BLUR_BEHIND` + `blurBehindRadius` so Home Wallpaper Blur (`Soft`–`Max`) and Drawer/Settings backdrop blur work natively on transparent wallpaper windows.
- **Material vs. Fluid Expressive Contrast & Motion (`BoringTheme`, `BoringSurfaceEffects`, `FolderPopupDialog`, `LauncherSettingsSheet`):** Separated classic flat M3 (`surfaceContainer`, `12–16.dp` corners, non-bouncy `tween`) from high-chroma Expressive color blocking (`primaryContainer`/`secondaryContainer`/`tertiaryContainer` with `contrastSafeInk`, `28–34.dp` corners), wiring `rememberExpressivePressShape`, `rememberExpressiveShapeMorph`, `rememberAdaptiveCardShape`, and `BoringHaptics` across Home, Dock, Shelf, Drawer, and Settings.

### Drawer, Shelf, Wallpaper & UX Fixes
- **Bottom-Anchored Adaptive Categories & Curved Letter Rail (`AppDrawerOverlay`, `LauncherPreferencesRepository`):** Kept `A–Z` & `Hidden` full-screen height while dynamically sizing `Categories` at the bottom (`Alignment.BottomCenter`), restricted `Private Space` to `A–Z` so Categories stay compact, added `showDrawerCategoryLabels` icon-only toggle + auto-scrolling bottom category bar, and upgraded `DrawerIndexScrollerRail` with a continuous `Canvas` cubic Bézier curved bulge around the active letter.
- **Muzei / Backdrops Bridge & Diagnostics (`AndroidManifest`, `WallpaperEngine`, `LauncherSettingsSheet`):** Added `ACCESS_PROVIDER` permission and `net.nurik.roman.muzei` package query, plus automatic fallback to Muzei's public `content://com.google.android.apps.muzei/artwork` bridge when signature-locked plugins like Backdrops restrict direct queries, alongside actionable UI diagnostics.
- **Shelf, Settings & Home Parallax (`LeftShelfPage`, `LauncherSettingsSheet`, `HomeShellScreen`):** Increased Shelf bottom padding (`36.dp`), formatted `100% ⚡` / `30 GB free` cleanly without wrapping, added active `Torch` glow, fixed Settings sheet switching with `skipPartiallyExpanded = true` + `BringIntoViewRequester`, and synced `WallpaperManager.setWallpaperOffsets` across `Shelf <-> Home Pages`.
- **Live Focus Window Blur, Balanced Frosted Legibility & Ambient Wallpaper Sync (`HomeShellScreen`, `WallpaperEngine`, `BoringTheme`, `BoringSurfaceEffects`, `FolderPopupDialog`, `BuiltinWidgets`):**
  - Fixed Android 15/16 SurfaceFlinger `Dim Layer` culling (`alpha=0`) by pairing `FLAG_BLUR_BEHIND` + `FLAG_DIM_BEHIND` (`dimAmount = 0.01f`), `ColorDrawable(0x01000000)`, and `windowManager.updateViewLayout` so live `KawaseDualFilterV2` blur activates immediately while focused on Drawer, Home Wallpaper Blur, Folders, and Settings.
  - Balanced dark `FROSTED` neutral silver-slate frost (`cardContainer`, `dockContainer`, `FrostedGlassBackdropLayer`), removed murky blackish tint on Drawer/Folder/Widgets/Dock without washing out white text contrast, added `hasLiveWindowBlur` pass-through in Drawer & Folder popups, added `.withWallpaperShadow()` to `QuickActionTile` & `ScribblePadWidgetCard`, and synced `WallpaperManager.getWallpaperColors(FLAG_SYSTEM)` ambient hues alongside 3-pass `22px` `frosted_backdrop.jpg` caching.
- **Floating Concentric Letter Rail (`AppDrawerOverlay`):** Moved `DrawerIndexScrollerRail` and its scrub bubble into a floating `Box(Alignment.CenterEnd)` overlay over fixed-padding `LazyColumn` so tapping/scrubbing letters never shifts app icons, and replaced the rail bulge with exact C1-continuous tangent `arcTo` concentric circular curves aligned to the active letter knob across `A`–`#`.
- **Fluid Unified Widget & Cross-Page Drag (`HomeInteractions`, `HostedAppWidgetCard`, `LauncherWidgetHost`, `HomeShellScreen`):** Routed 3rd-party `AppWidgetHostView` and built-in widgets through unified `DraggablePlacementBox` (`PointerEventPass.Initial` consumption + `holdArmedForDrag` pager lock + `suppressChildClicks` click cancellation on `BoringAppWidgetHostView`), added `beyondViewportPageCount` page retention during drags, and added soft grid boundary clamping in `DropTargetSolver`.


## 2026-12-05 — Premium UI + Complete Drag Paging — v0.2.0 Build 2

**State:** Implementation complete; Debug package/install evidence recorded in the build artifact metadata. Automated tests and runtime/visual validation explicitly deferred by owner. No pass claims for phone interactions or performance.

- Fixed the edge-scroll effect being restarted when `PagerState.currentPage` changed mid-animation. A stable drag-session coroutine owns edge dwell, full-page animation, settle and cooldown; release during animation waits before placement resolution. Cancellation settles the pager without saving a move. Keep all source pages composed during a drag and clip the shelf's offscreen drawing.
- Added 16dp page separation, full-opacity/full-scale dragged-page transitions, page/destination label and edge activation cue; destination footprint highlights return only once settled.
- Added local visible-app search, full-name results, keyboard/Back handling, two-line/compact drawer labels, category overflow menu, session scroll retention and selected category name. Preserve custom categories and intentional Other assignments; Other selection is persisted too.
- Refined neutral Material, calmer Fluid, smoked Frosted and restrained static Neon materials; non-glass drawer canvases are opaque. Removed perpetual border animation and package-ID action header noise. Retained custom icon packs, fonts and dock preferences.
- Added separate home/drawer material previews with Apply/Cancel and Reduced effects. Respect disabled system animations; shared press/shape helpers and glass blur opt out. Alphabet rail has direct accessibility actions.
- Moved add-page into indicator options and quieted its frame; app-drawer button has a larger touch target. Settings displays the new version/build identity.
- Root application ID, database schema and debug signing identity retained. VersionCode 1 → 2; versionName 0.1.0-phase0 → 0.2.0.
- Delivery: `:app:assembleDebug` only; no tests/lint/benchmark/runtime launch. Owner will decide acceptance method after checking limits. No commit or push.

**Code:** `HomeShellScreen`, `HomeInteractions`, `HostedAppWidgetCard`, `AppDrawerOverlay`, `AppIconTile`, `AppActionSheet`, `LauncherSettingsSheet`, `AestheticPreview`, `BoringTheme`, `BoringSurfaceEffects`, additive `LauncherPreferencesRepository` options and MainActivity wiring.


### Build 2 delivery evidence

- `:app:assembleDebug --console=plain`: BUILD SUCCESSFUL; no tests, lint or runtime checks executed.
- Artifact: `.artifacts/premium-drag-build2/BoringLauncher-v0.2.0-build2-debug.apk` (72,187,079 bytes).
- Package: `com.susobhandash.boringlauncher`, versionName `0.2.0`, versionCode `2`, debug-signed.
- SHA-256: `7df08e909232ad94f5afd7ad8d351fc505ed27db301a4b26a2f8d6c7ed375b2b`.
- Signer SHA-256: `89efa1bb199fe5536bede2c0175b093909b85e125d21a936220119b3a26990b2`, matches the previous installed APK.
- Packaged native ABIs: `armeabi-v7a`, `arm64-v8a`, `x86`, `x86_64`.
- `adb -s <connected-device> install -r ...`: Success on the Pixel 6a. Package metadata confirms v0.2.0 Build 2. No uninstall/data clearing, app launch or interactive validation performed.
- Build log, package metadata, signing output, delivery JSON and checksum retained beside the APK. Previous installed Build 1 APK retained for signer provenance; it is not a guaranteed downgrade path.
- Source remains uncommitted and unpushed on main. Device appearance, data acceptance, drag behavior, performance and automated checks remain unverified pending the owner's testing decision.


## 2026-12-05 — v0.2.1 Build 3: Frosted correction and reference-inspired clocks

**Scope:** Requested owner corrections to Build 2, plus the owner's explicit clarification that analog additions should be modern/funky rather than conventional fine-line watch faces. Implementation/build/install remain authorized; tests and interactive validation remain deferred.

- **B3-01 Frosted:** Replace Build 2's high-opacity charcoal/slate card gradient and dark card/badge tokens with a light pearl film that transmits wallpaper colours. Preserve the liked dock material. Shared widget/folder/drawer/shelf card surfaces inherit this treatment; clock and theme-default folder backgrounds also use the wallpaper-aligned frosted layer. Preserve explicit custom/transparent folder backgrounds and dedicated clock finishes. Low-effects uses the solid Material surface with matching theme ink.
- **B3-02 Settings:** Move Compact drawer labels inside Font & Labels, preserving the setting value and callback.
- **B3-03 Search spacing:** Add a 16dp bottom inset beneath the drawer app-search field; retain system-bar and IME padding.
- **B3-04 Organizer:** Organize Categories uses a 98.5%-opaque surface and onSurface/onSurfaceVariant text, separated from wallpaper colour and detail. Assignments and custom categories remain unchanged unless the owner explicitly saves edits.
- **B3-05 Digital faces:** Add Dayline (outline weekday with a transparent horizontal break and live time/date), Bold Day, Soft Digits, Serif Time and Handwritten. Respect 12/24h selection, theme colours, transparent-background setting and available widget dimensions. Do not display fake weather.
- **B3-06 Analog faces:** Add Bold Dial (oversized numerals/split colour), Orbit Pop (open arcs/satellite marker), Jelly Bloom (scalloped/petal silhouette), Memphis Pop (tilted rounded tile/asymmetric numerals). Chunky capsule hands retain real hour/minute indication. Existing clock styles/config names are preserved; new named styles appear automatically in digital/analog selectors and previews.
- **B3-07 Delivery:** versionName 0.2.1 / versionCode 3, same application ID and debug signer, universal Debug APK and in-place Pixel 6a install. No uninstall, data clear, schema change, commits or pushes.

**Owner-reported acceptance:** Dragging widgets/folders across home screens worked in Build 2. This is owner evidence, not an agent-run test. The cross-page paging implementation is unchanged in Build 3.

**Acceptance pending:** Owner review of lighter Frosted material on their wallpaper; organizer readability; settings/search spacing; all new clocks at short/wide/square sizes, font scales and transparency; 12/24h and midnight/date changes. Automated tests, lint, screenshots, phone interaction and performance checks have not been run for this release.


### Build 3 delivery evidence and Frosted readability refinement

- Final glass uses a lower-opacity white/pearl film, wallpaper colour transmission and a fine rim. Frosted typography gets a subtle dark contour for white ink or light contour for dark ink; Dayline outline text has local shadow support. This supports legibility without restoring a dark panel fill. It is not a claim of measured wallpaper-dependent contrast or visual acceptance.
- `:app:assembleDebug --console=plain`: BUILD SUCCESSFUL. No tests, lint, screenshots, interactive phone checks or benchmarks run.
- Artifact: `.artifacts/frost-clocks-build3/BoringLauncher-v0.2.1-build3-debug.apk`, 72,815,199 bytes.
- Identity: `com.susobhandash.boringlauncher`, v0.2.1 / versionCode 3, debug.
- SHA-256: `8d20e6cbe960d3b3f56e07a0d785642180f2a85b6f5f7b68f43e4ccab5c315ba`.
- Signer SHA-256: `89efa1bb199fe5536bede2c0175b093909b85e125d21a936220119b3a26990b2`, same as prior installed builds.
- Packaged native ABIs: armeabi-v7a, arm64-v8a, x86, x86_64.
- `adb install -r` succeeded on connected Pixel 6a; package metadata confirms Build 3. No uninstall or data clear; no schema/category/placement migration. No app interaction performed after install.
- Existing settings/layouts and clock-face selections are not reset. To choose additions: long-press a Clock widget, choose Digital or Analog, then select its face from the carousel. Digital: Dayline, Bold Day, Soft Digits, Serif Time, Handwritten. Analog: Bold Dial, Orbit Pop, Jelly Bloom, Memphis Pop.
- Source remains uncommitted/unpushed. Owner visual review and all automated/runtime acceptance remain pending. Build 2 widget/folder cross-page moves were reported working by the owner and that paging logic was not changed in Build 3.


## v0.2.2 Build 4 — Shared surface roles, crisp text and photo controls

**Requested / implemented:**
- **B4-01:** Reuse three application roles: popup-style glass panel, subdued Cancel-style inactive/second-layer control, and strong selected control. `LauncherSurfaceRoles.kt` owns paired inactive/selected ink, border and field/placeholder colours; shared action pills, drawer modes/fields, organizer category/filter/app rows and icon choices reuse them. Inactive is distinct from disabled.
- **B4-02:** Remove the global Frosted text shadow and home/Shelf/native Dayline shadows. Clock-picker labels, organizer Assigned/Uncategorized sublabels and placeholders use crisp text; active and inactive fills are paired with appropriate ink. Save/Create is a plain text action without shadow.
- **B4-03:** Shelf/folder/built-in-widget panels use the shared Frosted treatment. Home panels use a nearly opaque preblurred wallpaper crop when available, preventing sharp wallpaper geometry from leaking behind type. Where external wallpaper pixels are blocked by Android, they use a soft wallpaper-colour gradient with controlled luminance, not a claimed live blur. Shelf inner rows/tiles use the quieter Cancel-style second layer. Dock material, explicit transparent backgrounds and third-party provider rendering are retained.
- **B4-04:** No page-indicator background. Drawer arrow has a compact visible capsule inside a 48dp clickable area. Build/version text is the final settings item.
- **B4-05:** Expand the existing Material Icons Extended category library from 16 to 48 real vector choices. Add search and a bounded scrolling picker; retain every existing icon key and category assignment. Dialog contents can scroll on smaller screens.
- **B4-06:** Photo Slider: single-tap left half goes to previous, right half to next, wrapping around. Double-tap opens the current content URI through ACTION_VIEW with temporary read permission. A missing viewer shows a message. Existing long-press/drag handling is retained. Slide transitions follow navigation direction.
- **B4-07:** Slide Duration adds `0s · Manual`; zero survives JSON round-trip and prevents the timer from starting. Nonzero intervals retain 3–60s bounds. Manual image changes restart the dwell when autoplay is enabled; empty folders retain their chooser action.
- **B4-08:** v0.2.2/versionCode 4; Debug build, in-place Pixel 6a install, docs, commit and push are authorized by the owner. Current-model substitution continues. Automated tests/lint/interactive validation remain explicitly deferred.

**Protected:** Owner-created categories, intentional Other bucket, saved labels/icons/fonts, layouts, notes, widget bindings and photo SAF grants. No schema reset, data clear, uninstall or automatic recategorization. Existing named clock configurations retained. Cross-page drag fix retains owner-reported widget/folder acceptance from Build 2; Build 4 appearance/interaction acceptance is not claimed.

**Pending owner acceptance:** Crisp home/Shelf/clock-picker/organizer text; inactive/selected contrast and search placeholders; glass and second-layer surfaces against wallpapers; 48-icon search/selection and smaller-screen dialog scrolling; settings footer and home-control sizing; photo previous/next/double-tap external-viewer permissions/zero-duration behavior. Existing PhotoSliderConfig test assumptions around a minimum duration may need revision when test authoring/execution is authorized. No tests were added or run in this delivery.


### Build 4 delivery evidence
- Final `:app:assembleDebug --console=plain`: BUILD SUCCESSFUL. No tests, lint, benchmarks or interactive phone validation run.
- Artifact: `.artifacts/surface-roles-build4/BoringLauncher-v0.2.2-build4-debug.apk`.
- Package: `com.susobhandash.boringlauncher`, v0.2.2 / versionCode 4, same debug signer.
- APK SHA-256: `047ad3b418934f5183cb3cd03c114a33fbbe07f6938eb0fce1a9fb97f38b96f7`.
- Signer SHA-256: `89efa1bb199fe5536bede2c0175b093909b85e125d21a936220119b3a26990b2`, unchanged from prior installed builds.
- Native ABI coverage inspected: armeabi-v7a, arm64-v8a, x86, x86_64.
- In-place `adb install -r` succeeded on Pixel 6a; installed package metadata confirms Build 4. No uninstall/data clear or UI interaction.
- Owner authorized committing/pushing the cumulative Builds 2–4 source/docs changes to the existing `susobhandashpro/BoringLauncher` main branch. Remote was fetched with no intervening commits. Final synchronization evidence is recorded in the chat/local delivery metadata.
- APKs, captures, hardware device identifiers and local thread bookmarks are excluded from Git. No CI workflow is configured in this repository. Runtime/visual and automated acceptance remain deferred.

---

## v0.3.0 Build 5 — Drawer Refinements & Four-Screen Minimal Mode (`2026-12-06`)

**Requested / implemented:**
- **Three Regular-Theme Drawer Refinements (`ThemedLauncherDialog.kt`, `AppDrawerOverlay.kt`):**
  - Added bordered rounded Save/Create confirm action (`ThemedActionPill` `outlinedConfirm = true`) matching `Cancel` styling with shadow-free text.
  - Matched `DrawerTopHeader` segmented container (`24dp` / `14dp` flat Material) and `ModePill` tabs (`4dp` inset, concentric `20dp` / `10dp` corners, transparent unselected pills on unified track).
  - Upgraded the Category three-dot trigger (`48dp` target, `38dp` rounded surface-role pill) and `DropdownMenu` (`22dp` / `16dp` rounded popup, surface-role container, `1dp` border, leading icons, shadow-free labels).
- **Minimal Mode & Timed Focus (`MinimalModels.kt`, `LauncherPreferencesRepository.kt`, `ShelfNotificationTracker.kt`, `UsageStatsRepository.kt`, `MinimalSoundController.kt`, `MinimalSystemActions.kt`, `ui/minimal/*`, `MainActivity.kt`, `LauncherSettingsSheet.kt`):**
  - Independent `LauncherMode` & `MinimalPreferences` stored separately from regular `SurfaceStyle` and home/dock/folder/category layouts; entry from Regular Settings (top quick action & `Surface Aesthetic`), exit via `Return to Regular Launcher` on Screen 4.
  - Pure AMOLED black (`#000000`) Dark and eggshell cream-white (`#F5F2EA`) Light matte palettes with restrained orange accent (`#FF6B35` / `#DC4A1C`), system bar icon adaptation, and tab-only compact 4-icon bottom pill dock.
  - **Clock & Sound (`MM-02`):** System 12/24h digital clock (opens Clock), month/year dot, locale week strip (opens Calendar), rotary Media/Ring volume dial with `-`/`+` buttons, and Ring/Vibrate/Silent segmented control synced with `AudioManager` & Notification Policy Access handling.
  - **Essentials & Tools (`MM-03`):** Configurable `6`/`9` name-first slots with monochrome icons & edit/replace/remove dialogs, 7-segment monotonic/reboot-aware Stopwatch with Laps, and Torch / Android Settings / Calculator (+ replacement picker) row.
  - **Apps & Notifications (`MM-04`):** Deduplicated group-summary-aware active notification stack (app + count cards, expandable items, real content intents) above a typographic A–Z app list preserving search, hidden apps, Private Space, and `AppActionSheet`.
  - **Appearance, Usage & Timed Focus (`MM-05`, `MM-06`):** Light/Dark switcher, local-timezone `UsageEvents` today summary, timed Focus (`15m`/`25m`/`45m`/`60m`/`Custom`) hiding Screens 1–3, replacing the dock with a non-tappable `"Focusing · MM:SS"` status pill, concealing notifications visually and semantically until tapped (re-concealing on background/lock/new session), and leaving calls/ringer/DND untouched.

### Build 5 verification & delivery evidence
- `testDebugUnitTest`: 29 unit tests across 12 suites passing (`failures=0`, `errors=0`, `skipped=0`), including new `MinimalModelsTest`, `NotificationStackHelperTest`, and `UsageStatsAggregatorTest`.
- `assembleDebug`: `versionName = "0.3.0"`, `versionCode = 5` (APK size `73,433,471` bytes, SHA-256 `243FF8EC13BCC0725795495AD6E5B081FF6E4C7F877531F8E170AE0EFA16F005`), installed in-place (`adb install -r`) on connected Pixel 6a without clearing data.
- Device UI hierarchy & runtime verification on Pixel 6a confirmed zero fatal logcat errors, Regular Drawer refinements (`A–Z`/`Categories` tabs, rounded Category overflow popup, bordered `Edit Category` Save pill), all four Minimal Mode screens, clean `UsageStats` app labels, 48dp volume controls, active Focus dock replacement (`Focusing · MM:SS`), semantic notification concealment, and intact restoration of the Regular Home layout.
- Source and docs committed & pushed to `origin/main` as authorized.

---

## v0.3.1 Build 6 — Minimal Mode Observations 1–5 & Portable Backup/Restore (`2026-12-06`)

**Requested / implemented:**
- **Minimal Clock & Sound (`MinimalClockSoundScreen.kt`):**
  - Tightened week strip width/spacing (`~66%` centered, `32.dp` circles, `3.dp` spacing).
  - Matched height (`204.dp`) between the vertical `Ring / Vibrate / Silent` control and the circular volume dial; removed the enclosing box card and `-`/`+` buttons, keeping `Media / Ring` toggle pills and adding a subtle `"Muted"`/`"XX%"` bottom arc readout plus accessibility increment/decrement actions.
- **Swipeable Notification Card Stack (`MinimalComponents.kt`, `MinimalAppsScreen.kt`, `MinimalFocusScreen.kt`):**
  - Replaced accordion groups with a borderless 3-layer peeking swipeable card stack (`NotificationStackHelper.deduplicateAndSort`, horizontal drag + fling + accessible prev/next controls & actions).
  - Added a thin grey `HorizontalDivider` separator below the notification panel on Screen 3 and inside revealed Focus mode on Screen 4 while preserving semantic concealment when hidden.
- **Focus Completion Celebration (`MinimalFocusScreen.kt`, `MinimalShell.kt`):**
  - Added `FocusCompletionSummary` and a clipped `Canvas` confetti burst inside the Focus panel lasting **2 seconds** (holding Screen 4 and `"Focus Complete"` pill) before restoring pre-Focus controls and the 4-tab bottom dock.
- **Portable Export / Import Backup (`LauncherBackupManager.kt`, `LauncherDao.kt`, `LauncherPreferencesRepository.kt`, `CustomFontStorage.kt`, `LauncherSettingsSheet.kt`, `MainActivity.kt`):**
  - Versioned JSON SAF export (`CreateDocument`) & validated import (`OpenDocument` + confirmation dialog) covering all `LauncherPreferences`, `MinimalPreferences`, Phone & Tablet `home_placements`, `folders`, `folder_items`, `app_categories`, `app_overrides`, `scribble_notes` (including `-100L` Shelf note), and Base64 custom fonts, with atomic ID remapping, uninstalled-app filtering, and safe 3rd-party OS widget skip handling.
  - Reachable from Regular Settings (`Backup & Restore` accordion) and idle Screen 4 (`MinimalFocusScreen`) below `Return to Regular Launcher`.

---

## v0.4.0 Build 7 — Shelf Controls, Focus Expressive Polish, New Local Widgets, Smart Auto-Rules & Widget Stack (`2026-12-06`)

**Implemented:**
- **Shelf Widget Sizing & Reordering (`LeftShelfPage.kt`, `HomeShellScreen.kt`, `LauncherWorkspaceRepository.kt`, `LauncherDao.kt`):**
  - Replaced the failing Home-grid resize call with dedicated `resizeShelfWidgetRows(...)` (`S / M / L / XL` size pill cycling `96 / 156 / 228 / 316 dp` + rounded container clip).
  - Added dedicated persistent Up/Down move buttons backed by Room `@Transaction reorderShelfPlacements(...)`.
- **Focus Mode Expressive Bar & Immersive Status Bar (`MinimalFocusScreen.kt`, `MinimalShell.kt`):**
  - Replaced the flat progress bar with Material 3 Expressive `LinearWavyProgressIndicator` (flattened cleanly under Reduced Motion).
  - Enabled transient immersive status bar hiding (`WindowInsetsCompat.Type.statusBars()` + `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`) during active Focus sessions and restored automatically on exit/end.
- **New Offline Built-In Widgets (`LauncherEntities.kt`, `MediaPlaybackController.kt`, `BuiltinWidgets.kt`, `WidgetPickerSheet.kt`, `WidgetActionSheet.kt`):**
  - Added `NEXT_WALLPAPER` (1-tap `applyNextWallpaper(forceAdvance = true)`), `MEDIA_PLAYER` (`MediaSessionManager` bridge using existing Notification Listener permission), and `SCREEN_TIME` (`UsageStatsRepository` today usage vs configurable `1h–5h` daily goal chips), all supporting theme sync and Transparent Background.
- **Smart Auto-Rules (`SmartAutoRules.kt`, `LauncherPreferencesRepository.kt`, `AutoMinimalRulesSection.kt`, `MainActivity.kt`):**
  - Zero-server, zero-location scheduler supporting weekday/time windows and charging/bedtime triggers with quick presets, custom rule editor, auto-enter/optional auto-exit, and sticky manual override per active window.
- **Swipeable Widget Stack Container (`BoringDatabase.kt` v7 `MIGRATION_6_7`, `WidgetStackItemEntity`, `WidgetStackCard.kt`, `LauncherBackupManager.kt`):**
  - Resizable Home container (`4×2` default) with nested `HorizontalPager` and bottom pagination dots capable of holding both Built-in BoringLauncher widgets and 3rd-party Android `AppWidgetHostView`s, managed via `WidgetActionSheet` and covered in JSON backup export/import.

### Build 7 verification
- `:app:assembleDebug` (`versionCode = 7`, `versionName = "0.4.0"`): `BUILD SUCCESSFUL` (APK `72,998,641` bytes, SHA-256 `9266E8790C8739DA7D6A99FFF1AACD48BC64315D8F2EC81F6FF3D47B0CA6B4EF`). Automated tests and phone installation/verification remain left for the owner.

---

## v0.5.0 Build 8 — Capsule Stack Logo, Sliding Segmented Controls, Screen 2 Scratchpad/Checklist & Lock, Screen 4 Declutter & Tactile Haptics (`2026-12-06`)

**Implemented:**
- **Adaptive & Monochrome Logo (`ic_launcher*.xml`, `AndroidManifest.xml`):**
  - Added Concept 3 (`Capsule Stack & B-Dot`) native vector background (`#111113`), foreground (`#F5F2EA` stacked notched pills + `#FF6B35` dot), and Android 13+/14+ `<monochrome>` layer (`ic_launcher_monochrome.xml`) for Material You Themed Icons & Pixel Icon Generator support.
- **Screen 1 Alignment & Sliding Segmented Controls (`MinimalTheme.kt`, `MinimalClockSoundScreen.kt`, `MinimalEssentialsScreen.kt`):**
  - Upgraded `MinimalSegmentedToggle` (`Horizontal`) and introduced `MinimalVerticalSegmentedToggle` (`Vertical`) with matching spring-animated sliding active capsules (snapping under Reduced Motion).
  - Moved `Media | Ring` directly above the enlarged Rotary Volume Dial (`232.dp` portrait / `196.dp` compact) at equal column width, bottom-aligned `Ring | Vibrate | Silent` beside it, and anchored `ClockAndWeekHeader` near the top (`PortraitClockSoundLayout`) with generous breathing room and the Dial block vertically centered in the lower region above the dock.
- **Overlay Chip Contrast Fix (`LauncherSurfaceRoles.kt`, `FolderPopupDialog.kt`, `LeftShelfPage.kt`):**
  - Added shared `overlayFilterChipColors` and `overlayFilterChipBorder` helpers so inactive chips on translucent Frosted glass (over both bright light wallpapers and dark wallpapers) and custom folder backgrounds (`Alabaster`, `Obsidian`, `Accent`, `Custom`) share matching high-contrast ink & borders over a protective frosted pill fill.
- **Screen 2 Lock Utility, Quick Scratchpad & Daily Top-3 Checklist (`MinimalModels.kt`, `LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`, `MinimalEssentialsScreen.kt`, `MinimalShell.kt`, `MainActivity.kt`):**
  - Added `DailyChecklistItem` + pure-Kotlin `MinimalChecklistCodec` (`MAX_ITEMS = 3`, DataStore `KEY_MINIMAL_CHECKLIST`, unified `.json` Backup Export/Import).
  - Expanded Screen 2 tools row from 3 to 4 tiles (**`Torch | Settings | Calculator | Lock`**) backed by `LauncherSystemActions.lockScreen()` with a Snackbar prompt to Accessibility Settings if disabled.
  - Added compact **Quick Scratchpad** (synced bidirectionally with Room `scribble_notes` `SHELF_NOTE_PLACEMENT_ID = -100L`) and **Daily Top-3 Checklist** cards below `Stopwatch`, proportionally split across both columns in tablet `wideLayout`.
- **Screen 4 Declutter (`MinimalFocusScreen.kt`, `MinimalShell.kt`, `MainActivity.kt`):**
  - Removed the `Backup & Restore` card and backup callbacks from Screen 4, keeping unified JSON export/import solely inside Regular Settings (`LauncherSettingsSheet`).
- **Tactile Haptics Audit (`BoringHaptics.kt`, `MinimalAppsScreen.kt`, `MinimalComponents.kt`, `MinimalClockSoundScreen.kt`, `MinimalEssentialsScreen.kt`, `AppDrawerOverlay.kt`, `WidgetStackCard.kt`, `HomeShellScreen.kt`, `LauncherSettingsSheet.kt`, `AutoMinimalRulesSection.kt`, `WidgetActionSheet.kt`):**
  - Added `segmentTick()` (`SEGMENT_TICK`) and `dragTick()` (`SEGMENT_FREQUENT_TICK`).
  - Added scroll letter-boundary `dragTick()` in Minimal Apps & Regular A–Z Drawer, dial step detents + min/max `confirm()`, Notification card stack flips, Category / Widget Stack / Home page settle `tick()`s, `6 | 9` / Drawer mode segment ticks, and consistent taps across Settings accordions, switches, chips, and sheets.

### Build 8 verification
- `./gradlew.bat testDebugUnitTest :app:assembleDebug --no-daemon --console=plain` (`versionCode = 8`, `versionName = "0.5.0"`): **`BUILD SUCCESSFUL`** (12 unit-test suites / **29 tests**, **0 failures**, **0 errors**, **0 skipped**, including `MinimalModelsTest` `MinimalChecklistCodec` coverage).
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk` (**74,189,746 bytes**, SHA-256 `D1AED55E54298113960DD120F2CF8A33E9E225D1BDC15E824433172FEFA6EA6D`).
- `AndroidManifest.xml` re-checked: `@mipmap/ic_launcher` / `@mipmap/ic_launcher_round` present; `INTERNET` and location permissions remain absent. Manual phone verification remains with the owner.

---

## v0.6.0 Build 9 — Search Widget, Browser Pinned Shortcuts, Focus Per-App PIN Limits, Usage Parity Fix, Immediate Hold Options, Alignment & Bubble Clock (`2026-12-07`)

**Implemented:**
- **Theme-Synced Search Widget (`BuiltinWidgetType.SEARCH`, `BuiltinWidgets.kt`, `MinimalSystemActions.kt`, `WidgetActionSheet.kt`, `WidgetStackCard.kt`, `HomeShellScreen.kt`, `AndroidManifest.xml`):**
  - Added theme-synced built-in `Search` widget (`4×1` default) with search engine selector (`Google`, `DuckDuckGo`, `Startpage`, `Bing`), `Transparent Background` support, idle tap-to-edit (preventing text selection conflicts during hold/drag), IME bottom-overlap `translationY` shifting, and default-browser dispatch (`openDefaultBrowserSearch`, `ACTION_VIEW` + `CATEGORY_BROWSABLE` + `<queries>` `https` intent visibility).
- **Browser Shortcut Pinning (`PinShortcutActivity.kt`, `ShortcutComponents.kt`, `InstalledAppsRepository.kt`, `LauncherWorkspaceRepository.kt`, `LauncherDao.kt`, `AndroidManifest.xml`):**
  - Added `CONFIRM_PIN_SHORTCUT` (`LauncherApps.PinItemRequest`) support via translucent confirmation overlay (`PinShortcutActivity`) so browsers can pin webpage/app shortcuts (`PlacementItemType.SHORTCUT`) to BoringLauncher Home, with local `shortcut_icons/` PNG disk caching, Home/Dock drag-and-drop & clean swaps, Rename (`ShortcutActionSheet`), Remove, and JSON Backup/Restore continuity.
- **Focus Mode Per-App Time Limits & Shared Launcher App Lock PIN (`MinimalModels.kt`, `LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`, `AppLockManager.kt`, `AppLockPinDialogs.kt`, `LauncherSettingsSheet.kt`, `MinimalFocusScreen.kt`, `MinimalShell.kt`, `MainActivity.kt`, `BoringAccessibilityService.kt`, `AppLockGateActivity.kt`):**
  - Added shared 4–8 digit numeric Launcher **App Lock PIN** (`PinHashHelper` salted 10,000-round SHA-256 hash stored separately from phone unlock PIN) configured in Regular Settings (`LauncherSettingsSheet` → `App Lock PIN`).
  - Added per-app daily usage limits in Minimal Mode Screen 4 (`MinimalFocusScreen`, persisted via `AppTimeLimitRule` / `AppTimeLimitCodec` and included in JSON backups), requiring PIN verification before modifying/removing currently locked limits.
  - Gated app, shortcut, calculator, and notification launches across both Regular and Minimal modes via `AppLockManager` & `AppLockPinUnlockDialog` (`This visit`, `15 min`, `Today` bypass modes), plus opt-in `BoringAccessibilityService` `typeWindowStateChanged` monitoring raising `AppLockGateActivity` when limited apps are opened outside the launcher or exceed their daily limit in the foreground.
- **Digital Wellbeing App-Time Parity Fix (`UsageStatsRepository.kt`):**
  - Rewrote `UsageStatsAggregator` and `UsageStatsRepository` with 12-hour pre-midnight lookback (`PRE_MIDNIGHT_LOOKBACK_MS`), handling of `SCREEN_NON_INTERACTIVE` / `SCREEN_INTERACTIVE` / `KEYGUARD_SHOWN` / `KEYGUARD_HIDDEN` / `DEVICE_SHUTDOWN` / `DEVICE_STARTUP`, per-package concurrent component merging (`resumedComponentsByPkg` + `pkgOpenSince`) to eliminate multi-window/split-activity double counting, and excluded-package foreground checks so stationary time on BoringLauncher or SystemUI never overcounts.
- **All-Apps Non-Focused Screen-Time Widget (`BuiltinWidgets.kt`, `LauncherEntities.kt`):**
  - Updated `ScreenTimeWidgetCard` (`3×2` default) to show a scrollable `LazyColumn` of all tracked apps today (bars, labels, durations) matching Focus Mode, plus an expandable full-list dialog (`ScreenTimeAllAppsDialog`) on tap.
- **Immediate Hold Quick Options on Folders, Icons & Widgets (`HomeInteractions.kt`, `HostedAppWidgetCard.kt`, `ShortcutComponents.kt`, `HomeShellScreen.kt`):**
  - Updated `DraggablePlacementBox` and `HostedAppWidgetCard` (`onHoldStart`, `onHoldEndWithoutDrag`) to surface `PlacementQuickActionOverlay` immediately at long-press on both Home Grid and Dock without waiting for finger lift, seamlessly dismissing if the user slides past drag slop and locking open for clicks if released cleanly.
- **Pagination Dots Alignment (`HomeShellScreen.kt`):**
  - Centered `PageIndicatorRow` vertically inside a matched `48.dp` `Alignment.Center` container aligned with the `48.dp` drawer up-arrow pill.
- **Pixel-Style Bubble Time & Upgraded Bold Day (`ClockWidgetFaces.kt`, `ReferenceClockFaces.kt`):**
  - Replaced `SERIF_TIME` with `BUBBLE_TIME` (`Bubble Time`, with automatic `SERIF_TIME` legacy config fallback) rendering puffy multi-contour digits with specular highlights and theme-tinted containers; upgraded `BOLD_WEEKDAY` (`Bold Day`) with extra-heavy rounded stroke contours (`weight 950`), playful character tilts/bounce, and tilted accent dot.

### Build 9 verification
- `./gradlew.bat :app:assembleDebug --no-daemon --console=plain` (`versionCode = 9`, `versionName = "0.6.0"`): **`BUILD SUCCESSFUL`** (Debug build only per owner instruction; automated unit tests, APK install, and runtime device checks intentionally omitted).
- Debug APK: `app/build/outputs/apk/debug/app-debug.apk` (**73,952,476 bytes**, SHA-256 `27F32DA9CAF0B8B6AA343E1AD7C0992E4EA269ABB3E85E1C0FAEBB941CC72E4D`).
- `AndroidManifest.xml` re-checked: `INTERNET` and location permissions remain absent (`SET_WALLPAPER`, `READ_CALENDAR`, `ACCESS_HIDDEN_PROFILES`, `ACCESS_NOTIFICATION_POLICY`, `PACKAGE_USAGE_STATS`, `com.google.android.apps.muzei.api.ACCESS_PROVIDER`, plus `<queries>` `https`/`BROWSABLE` for default-browser resolution).

---

## v0.6.1 Build 10 — Release Packaging, Search IME Fix, Icon Shapes, Adaptive Smoked Frost, Wallpaper Engine Isolation, Shortcut Folders & Accessibility-Free App Lock (`2026-12-08`)

**Implemented:**
- **Bottom Search Widget IME Jitter Fix (`BuiltinWidgets.kt`, `WidgetStackCard.kt`, `HomeShellScreen.kt`):**
  - Replaced live shifted `boundsInWindow()` updates during active editing with unshifted `restingBounds` compensation (`appliedImeShiftPx`), resetting cleanly on IME dismiss or window size changes so `searchImeShiftPx` holds steady with zero oscillation.
- **Full-Bleed App Icon Shape Rendering (`IconPackManager.kt`, `InstalledAppsRepository.kt`, `BoringTheme.kt`, `ShortcutComponents.kt`, `PinShortcutActivity.kt`):**
  - Added `renderShapeReadyIconBitmap` drawing `AdaptiveIconDrawable` `background` and `foreground` layers at `108dp→72dp` scale (`0.25f` bleed) without Android's default circular clip, normalizing legacy non-adaptive icons onto subtle plates, preserving profile badges inside the safe corner zone, and updating `IconRenderConfig` and shortcut cache keys when `IconShapePreset != DEFAULT`.
- **Optional Per-Card Adaptive Smoked Frost (`BoringSurfaceEffects.kt`, `BoringTheme.kt`, `LauncherSettingsSheet.kt`, `LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`, `HomeShellScreen.kt`, `MainActivity.kt`):**
  - Added `adaptiveSmokedFrost` setting (persisted in DataStore + JSON backup) under **Settings → Wallpaper Engine** while keeping `Transparent Background` widgets unchanged. Samples `6×6` crop grid luminance (`mean` + `80th-percentile`, with `ambientColors` fallback) inside `FrostedGlassBackdropLayer` to deepen bright or diagonal-straddling cards/folders without darkening dark wallpaper regions.
- **Muzei (Backdrops) Restriction, `Manual` Mode Auto-Reset & Zero-Leak Wallpaper Isolation (`WallpaperModels.kt`, `WallpaperEngine.kt`, `WallpaperRotationWorker.kt`, `LauncherPreferencesRepository.kt`, `LauncherSettingsSheet.kt`, `HomeShellScreen.kt`, `MainActivity.kt`):**
  - Restricted Muzei discovery/queries strictly to `com.google.android.apps.muzei` (**Muzei (Backdrops)**) alongside **Local Folder** and new **`Manual`** mode (`WallpaperSourceMode.MANUAL`).
  - Added external `WallpaperManager.getWallpaperId(FLAG_SYSTEM)` + `OnColorsChangedListener` sync resetting to `Manual`, cancelling WorkManager rotation, purging stale `frosted_backdrop.jpg`, and rebuilding Frosted backdrops solely from the active system wallpaper (or `ambientColors` fallback).
  - Isolated source/folder switches cleanly, recorded `recordWallpaperApplied` + `cacheFrostedBackdrop` strictly after `setBitmap` succeeds, fixed `WallpaperRotationWorker` for Muzei mode, updated `setWallpaperFolder` to switch `sourceMode = LOCAL_FOLDER`, and removed all offline `http`/`https` `web_uri` fetches.
- **Shortcut Folder Grouping & "Add to Folder" (`LauncherEntities.kt`, `BoringDatabase.kt`, `LauncherDao.kt`, `LauncherWorkspaceRepository.kt`, `FolderTile.kt`, `FolderPopupDialog.kt`, `ShortcutComponents.kt`, `AppActionSheet.kt`, `HomeShellScreen.kt`, `LauncherBackupManager.kt`):**
  - Upgraded `BoringDatabase` to **v8** (`MIGRATION_7_8`) adding `itemType` and `customLabel` to `folder_items` (with `8.json` schema exported and JSON backup/restore parity).
  - Enabled `SHORTCUT` drag-drop / move-mode grouping with `SHORTCUT`, `APP`, and `FOLDER` on Home & Dock, added `Folder` & `Add to Folder` actions in `PlacementQuickActionOverlay` / `ShortcutActionSheet`, and added `FolderMemberEntry` mixed rendering & shortcut launch gating in `FolderTile` and `FolderPopupDialog`.
- **Outside-Launcher App Lock Without Accessibility (`UsageStatsRepository.kt`, `AppLockMonitorService.kt`, `BoringAccessibilityService.kt`, `AppLockGateActivity.kt`, `accessibility_service_config.xml`, `AndroidManifest.xml`, `strings.xml`, `LauncherSettingsSheet.kt`, `MinimalFocusScreen.kt`, `MainActivity.kt`):**
  - Removed `TYPE_WINDOW_STATE_CHANGED` App Lock listening from `BoringAccessibilityService` (keeping `GLOBAL_ACTION_LOCK_SCREEN` and `GLOBAL_ACTION_NOTIFICATIONS` gestures opt-in) and replaced it with `PACKAGE_USAGE_STATS`-based monitoring (`ForegroundPackageTracker` + screen-aware `specialUse` `AppLockMonitorService` + `SYSTEM_ALERT_WINDOW` / fallback notification guidance).

### Build 10 verification
- `./gradlew.bat testDebugUnitTest --no-daemon --console=plain`: **`BUILD SUCCESSFUL`** (13 unit-test suites / **32 tests**, **0 failures**, **0 errors**, **0 skipped**, including `ForegroundPackageTracker`, `FolderMemberEntryTest`, and `VisualCustomizationTest` shape-cache coverage).
- `./gradlew.bat :app:assembleRelease --no-daemon --console=plain` (`versionCode = 10`, `versionName = "0.6.1"`): **`BUILD SUCCESSFUL`** (signed Release APK via untracked `keystore.properties`; `isMinifyEnabled = false`; `application-debuggable` absent).
- Release APK: `app/build/outputs/apk/release/app-release.apk` (**53,884,738 bytes**, SHA-256 `D807069F369DF9A0857A3A102F8029F49110577303615B33666064A539EE1DA3`, APK Signature Scheme v2 verified).
- `AndroidManifest.xml` & `aapt2 dump permissions` verified: `INTERNET` and location permissions remain absent (added `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_SPECIAL_USE`, `POST_NOTIFICATIONS`, and `SYSTEM_ALERT_WINDOW` for Usage-Access App Lock monitoring). Manual device installation and runtime acceptance belong to the owner.

---

## v0.6.2 Build 11 — Option B Adaptive Frosted Contrast, Scrim Propagation & Surface Polish (`2026-12-08`)

**Implemented:**
- **Pure-Kotlin Luminance & Option-B Contrast Solver (`FrostedContrast.kt`, `FrostedContrastTest.kt`):**
  - Added `FrostedContrastSolver` resolving `FrostedGlassPolarity` (`LIGHT_GLASS` vs `DARK_GLASS`), `smokeOverlayAlpha`, and `pearlOverlayAlpha` from composited post-scrim wallpaper luminance percentiles (`mean`, `upper 80%`, `lower 20%`), weighted `70%` per-card + `30%` global so adjacent cards stay coherent while adapting over cream, patterned, dimmed, or dark wallpapers.
  - Lowered bright-glass threshold (`0.22f`) to cover warm cream/beige wallpapers cleanly (`LIGHT_GLASS`), lifted dark splotches behind dark ink with a pearlescent `#F4F7FE` veil, and strengthened `Adaptive Smoked Frost` (`0.24f–0.78f` charcoal smoke) with static `reducedEffects` polarity alignment.
- **Backdrop Scrim Propagation & Polarity-Locked Theme Tokens (`BoringTheme.kt`, `BoringSurfaceEffects.kt`, `MainActivity.kt`, `AestheticPreview.kt`):**
  - Passed `wallpaperScrimAlpha` (`Home Readability Dim`) into `BoringTheme` and drew it inside `FrostedGlassBackdropLayer` so Frosted cards dim consistently with the wallpaper and shift cleanly into dark glass at higher dim levels.
  - Added `frostedSurfaceTokens(...)`, `frostedLightAccentColors()`, `FrostedLayerState` (`rememberFrostedLayerState` + `rememberResolvedSurfaceTokensAndBrushes`), `ProvideFrostedSurfaceContrast`, and `ProvideSurfaceTokens` so light-glass overlays receive dark ink (`#141822` / `#3E4759`), soft light frosted inner `badgeContainer` pills (`#B8F8FAFF`), crisp dark-rim borders, and light-safe `MaterialTheme.colorScheme` accents locally without altering Dark Mode Settings or modal bottom sheets.
  - Updated `rememberSurfaceBrushes` (`SurfaceStyle.FROSTED`) so dark-mode Frosted cards no longer wash smoked glass out with translucent white `cardFill`, and added `withContrastWallpaperShadow(ink)`.
- **Full Surface Contrast Integration (`LeftShelfPage.kt`, `BuiltinWidgets.kt`, `PhotoSliderWidget.kt`, `WidgetStackCard.kt`, `ClockWidgetFaces.kt`, `FolderTile.kt`, `FolderPopupDialog.kt`, `AppDrawerOverlay.kt`, `ThemedLauncherDialog.kt`, `ShortcutComponents.kt`, `AppIconTile.kt`, `HomeShellScreen.kt`):**
  - Wired `FrostedLayerState` + `ProvideFrostedSurfaceContrast` across Shelf cards (`Today's Briefing`, `Notifications`, `Quick Notes`, `System & Utilities`, `Recent & Frequent`, Shelf widgets, Customize card), all built-in widgets (`Clock`, `Quick Actions`, `Scribble Pad`, `Photo Slider`, `Next Wallpaper`, `Media Player`, `Screen Time`, `Search`, `Widget Stack`), Home/Dock Folders + Open Folder popup, App Drawer + curved A–Z scrub rail, `PlacementQuickActionOverlay`, `ThemedLauncherDialog`, and `AdaptiveDockBar` (including `DARK_MATTE` / `ACCENT_TINT` label polarity).
  - Updated Shelf headers, transparent-background widgets (`resolveWidgetOverlayInk`), transparent/outline folders, and Frosted Home icon labels to follow wallpaper brightness cleanly with polarity-aware shadows.

### Build 11 verification
- `./gradlew.bat testDebugUnitTest --no-daemon --console=plain`: **`BUILD SUCCESSFUL`** (14 unit-test suites / **40 tests**, **0 failures**, **0 errors**, **0 skipped**, including `8` new tests in `FrostedContrastTest`).
- `./gradlew.bat :app:assembleRelease --no-daemon --console=plain` (`versionCode = 11`, `versionName = "0.6.2"`): **`BUILD SUCCESSFUL`** (`lintVitalRelease` passed; `isMinifyEnabled = false`; `application-debuggable` absent).
- Release APK: `app/build/outputs/apk/release/app-release.apk` (**53,933,890 bytes**, SHA-256 `E26DA7A33D29372E5A790EB45C8906F2418874B4F032C6B78ED247AFBBBB0BBC`, `apksigner verify` APK Signature Scheme v2 `Verifies` with the same release certificate as Build 10).
- `aapt2 dump badging` & `aapt2 dump permissions` verified (`versionCode='11'`, `versionName='0.6.2'`, `INTERNET` and location permissions absent). Incremental install (`adb install -r`) and git commit/push await owner install & verification.

---

## v0.6.3 Build 12 — Bubble Time Wallpaper Palette, Shelf Notification Reactivity, Frosted/Muzei Wallpaper Sync, 12/14-Row Grid, Auto-Hide Page Controls, Edge-to-Edge Drawer & `BoringLauncher.apk` (`2026-12-09`)

**Implemented:**
- **Wallpaper-Inspired Bubble Time Palette (`BubbleClockPalette.kt`, `BoringTheme.kt`, `ReferenceClockFaces.kt`, `BubbleClockPaletteTest.kt`):**
  - Added pure-Kotlin `BubbleClockPaletteResolver` and exposed `BoringThemeTokens.wallpaperDynamicContainers` (`dynamicLightColorScheme` / `dynamicDarkColorScheme`) alongside `BoringThemeTokens.wallpaperAmbientColors`.
  - Updated `BubbleTimeClockFace` (while keeping `SurfaceStyle.NEON` accents explicit) so all 4 inflated bubble digits and the date pill use lively, distinct, WCAG-checked (`>= 4.5:1`) wallpaper-derived tones instead of near-grey monochrome fills inside Light-Glass `Frosted` or `Minimalist` presets.
- **Left Shelf Notification Access Reactivity (`ShelfNotificationTracker.kt`, `LeftShelfPage.kt`, `MainActivity.kt`):**
  - Replaced `remember(now.minute)` permission caching with `ON_RESUME` lifecycle observation, `ShelfNotificationTracker.listenerConnected` collection, and `MainActivity` resume sync.
  - Upgraded `ShelfNotificationTracker.isPermissionGranted` to query `NotificationManager.isNotificationListenerAccessGranted(...)` + `ComponentName.unflattenFromString` matching, added `EXTRA_TEXT_LINES` body extraction fallback, and triggered `requestRebind(...)` when granted before service connection finishes.
- **Frosted Backdrop Fallback & Muzei Sync Persistence (`WallpaperPlanner.kt`, `WallpaperEngine.kt`, `MainActivity.kt`, `BoringSurfaceEffects.kt`, `WallpaperPlannerTest.kt`):**
  - Added `WallpaperSyncDecider`, `lastInternalApplyRealtimeMs` grace tracking, direct `setBitmap(...)` wallpaper ID capture, and Muzei Live Wallpaper (`net.nurik.roman.muzei`) awareness so restarts, async color callbacks, and Muzei updates no longer falsely call `resetWallpaperToManual` or cancel `WallpaperRotationWorker`.
  - Auto-bound `MUZEI_PUBLIC_AUTHORITY` when selecting `Muzei (Backdrops)` in Settings, rebuilt `_frostedBackdrop` via `content://com.google.android.apps.muzei/artwork` when `MUZEI_PROVIDER` updates, and replaced `FrostedGlassBackdropLayer`'s `0.94f`-alpha opaque `diffuseTone` fallback with a translucent ambient frosted veil (`0.22f`–`0.28f`).
- **12-Row Phone / 14-Row Tablet Home Grid (`DeviceProfile.kt`, `LauncherSettingsSheet.kt`, `LauncherBackupManager.kt`, `HomeShellScreen.kt`, `AppIconTile.kt`, `ShortcutComponents.kt`, `DeviceProfileTest.kt`):**
  - Raised max rows to `12` (`MAX_PHONE_ROWS`) on phones and `14` (`MAX_TABLET_ROWS`) on tablets across `GridSpec`, `LauncherSettingsSheet`, and JSON backup import/export, increased tablet landscape row cap to `8`, and scaled Home grid row spacing and `AppIconTile`/`ShortcutIconTile` icon sizes (`22.dp`–`48.dp`) cleanly for dense grids.
- **Auto-Hiding Bottom Page Controls (`HomeShellScreen.kt`):**
  - Revealed `PageIndicatorRow` + `KeyboardArrowUp` drawer pill during page swipes, drags, page count changes, and open page options, smoothly fading them out after **2 seconds** of inactivity without shifting the Home grid or Dock layout.
- **Edge-to-Edge Expanded App Drawer Bottom Fill (`HomeShellScreen.kt`, `AppDrawerOverlay.kt`):**
  - Moved `WindowInsets.systemBars` consumption off `HomeShellScreen`'s outer root `Box` onto the Home `Column`, top status banners, and `SnackbarHost`, extending `AppDrawerOverlay`'s surface and `FrostedGlassBackdropLayer` cleanly behind the gesture navigation bar in both `A–Z` and `Categories` (and `Hidden`) modes while keeping inner content clear of `navigationBars` and `ime`.
- **`BoringLauncher.apk` Release Naming (`app/build.gradle.kts`, `.github/workflows/release.yml`, `README.md`):**
  - Configured AGP 9.4 `androidComponents.onVariants` `VariantOutput.outputFileName` to produce `app/build/outputs/apk/release/BoringLauncher.apk` (`BoringLauncher-unsigned.apk` when unsigned) and aligned CI packaging and docs.

### Build 12 verification
- `./gradlew.bat testDebugUnitTest --no-daemon --console=plain`: **`BUILD SUCCESSFUL`** (15 unit-test suites / **48 tests**, **0 failures**, **0 errors**, **0 skipped**, including `BubbleClockPaletteTest`, expanded `DeviceProfileTest`, and `WallpaperPlannerTest` sync-decider coverage).
- `./gradlew.bat :app:assembleRelease --no-daemon --console=plain` (`versionCode = 12`, `versionName = "0.6.3"`): **`BUILD SUCCESSFUL`** (`lintVitalRelease` passed; `isMinifyEnabled = false`; `application-debuggable` absent).
- Release APK: `app/build/outputs/apk/release/BoringLauncher.apk` (**53,966,658 bytes**, SHA-256 `DC366E5C32A61ABDB92E4D717C2D2A863AD789FA3C5B16A5D3839B6FA105F07D`, `apksigner verify` APK Signature Scheme v2 `Verifies` with the existing release certificate).
- `aapt2 dump badging` & `aapt2 dump permissions` verified (`versionCode='12'`, `versionName='0.6.3'`, `INTERNET` and location permissions absent). Manual device installation and runtime verification deferred to the owner.

---

## v0.6.4 Build 13 (`exp/device-admin-lock` Merged to `main`) — Device Admin Lock (GPay-Safe), Muzei/Backdrops Live Preview & Non-Blocking Rotation, and Digital Wellbeing Usage Parity (`2026-12-09`)

**Merged from `exp/device-admin-lock` & finalized on `main`:**
- **Minimal Device Admin Lock (`BoringDeviceAdminReceiver.kt`, `device_admin_policies.xml`, `ScreenLockPlanner.kt`, `BoringAccessibilityService.kt`, `AndroidManifest.xml`, `strings.xml`, `ScreenLockPlannerTest.kt`):**
  - Added `BoringDeviceAdminReceiver` with `<force-lock />` policy only, `ScreenLockPlanner` preferring `DevicePolicyManager.lockNow()` over Accessibility, and one-tap **Enable / Deactivate Device Admin Lock** helpers in `LauncherSystemActions` (verified GPay-compatible on Pixel 8).
  - Updated `expandNotifications(context)` + `EXPAND_STATUS_BAR` permission to try `StatusBarManager.expandNotificationsPanel()` without Accessibility first on supporting OEM ROMs, leaving `BoringAccessibilityService` strictly optional for shade expansion only.
- **Settings, Home & Minimal Prompts (`MainActivity.kt`, `HomeShellScreen.kt`, `MinimalShell.kt`, `LauncherSettingsSheet.kt`, `app/build.gradle.kts`):**
  - Prompted for **Device Admin Lock** on double-tap empty home, Home Quick Actions Lock, Shelf Lock, and Minimal Essentials Lock instead of Accessibility, added `Deactivate Device Admin Lock` control, and surfaced explicit GPay warning if Accessibility remains enabled.
- **Muzei Stale-Row, Backdrops Non-Blocking Sync & Wider Next Wallpaper Preview (`WallpaperEngine.kt`, `WallpaperPlanner.kt`, `BuiltinWidgets.kt`, `WidgetStackCard.kt`, `HomeShellScreen.kt`, `LauncherSettingsSheet.kt`, `WallpaperPlannerTest.kt`):**
  - Deduplicated Muzei candidates by `imageUri`, added `WallpaperPlanner.pickWallpaperAttemptOrder(...)` wrap-around fallback, removed the slow ~0.7–1.2s-per-row `openAssetFileDescriptor` loop from `queryProviderUri`, separated `previewMutex` from `applyMutex`, bounded backdrop fallback queries (`maxResults = 4`), and launched post-apply preview generation asynchronously.
  - Added reactive `nextWallpaperPreview` (`320px` scaled thumbnail) rendered with wider framing (`56×38dp` compact, `72×46dp`/`86dp` widget, `88×58dp` Settings) on `NextWallpaperWidgetCard` (including inside `WidgetStackCard`) and above **Rotate Wallpaper Now** in Settings, plus `gallery.art` active-source hint & **Open Muzei App (Choose Source)** button.
- **Digital Wellbeing App-Usage Parity Fix (`UsageStatsRepository.kt`, `UsageStatsAggregatorTest.kt`):**
  - Fixed phantom overnight continuation bug in `UsageStatsAggregator.aggregateToday` via `midnightContinuationEligible` so stray unseen `ACTIVITY_PAUSED`/`STOPPED` events after sleep/lock/app-resume cycles (verified against live 24h `dumpsys usagestats`) are no longer billed from `startOfTodayMs`, and excluded all `CATEGORY_HOME` home launchers alongside `context.packageName` and `com.android.systemui`.

### Build 13 verification
- `./gradlew.bat testDebugUnitTest lintVitalRelease :app:assembleRelease --no-daemon --console=plain`: **`BUILD SUCCESSFUL`** (16 unit-test suites / **53 tests**, **0 failures**, **0 errors**, **0 skipped**, including `ScreenLockPlannerTest`, expanded `WallpaperPlannerTest`, and expanded `UsageStatsAggregatorTest`).
- Signed Release APK: `app/build/outputs/apk/release/BoringLauncher.apk` (**54,017,726 bytes**, SHA-256 `5973F9A91058F77C2960531AF557920261FB1444D474BD1C6BF2C7C0CC21B7E8`, `apksigner verify` APK Signature Scheme v2 `Verifies`, `versionCode='13'`, `versionName='0.6.4'`, `application-debuggable` absent, `INTERNET`/location permissions absent).
- Installed on connected Pixel 8 (`adb install -r` -> `Success`, `pidof = 7314`, zero crashes).

## Build 14 — v0.6.5 — Stable Frosted Material (2026-12-09)

Branch: `fix/stable-frosted-material`. Implemented and Release-installed; owner visual/rotation acceptance pending. No commit, push or merge performed.

- Replaced wallpaper-triggered light/dark glass switching with appearance-stable material/ink and RGB-composited crop contrast protection. Secondary ink drives conservative dark/light luminance limits; optional smoked mode provides extra depth. Retained existing material colour, shape and typography families.
- No text shadows or light halos: wallpaper-shadow helpers now explicitly clear text shadows and base typography is shadow-free. Deliberately transparent widgets remain an opt-out of material contrast protection.
- Added `FrostedWallpaperSnapshot` consumed atomically by MainActivity. Scheduled/manual apply paths and external/provider sync publish after image and palette updates; callbacks coalesce, in-flight stale sync requests cannot publish, and unavailable captures remove stale imagery. Dark/light identity does not animate through opposite-polarity text. Protection strengthens immediately and relaxes over 280ms, respecting reduced motion.
- Files: `FrostedContrast.kt`, `BoringSurfaceEffects.kt`, `BoringTheme.kt`, `WallpaperEngine.kt`, `MainActivity.kt`, `LauncherSettingsSheet.kt`, `app/build.gradle.kts`; design contract/backlog/README/PROJECT/release documentation updated.

Evidence: initial `:app:assembleRelease` passed, including automatically invoked `lintVital*` dependencies. After the final fallback-palette/shadow cleanup, `:app:assembleRelease -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease` passed. No unit tests or interactive phone/runtime validation ran. Legacy contrast tests encode superseded polarity behavior and need revision when testing is authorized.

Artifact: `.artifacts/stable-frosted-build14/BoringLauncher-v0.6.5-build14-release.apk`, **54,017,726 bytes**, SHA-256 **210E172D55D8C786172C38B3A064EFDD28E25E942BF0C0F28A2D9EF46DAA5299**. APK identity `com.susobhandash.boringlauncher`, code 14/version 0.6.5; release certificate matched the primary-profile installed Build 13; APK signature verified. ABIs: arm64-v8a, armeabi-v7a, x86, x86_64. Non-debuggable; INTERNET/location permissions absent.

`adb install --user 0 -r` returned Success; installed package metadata confirms v0.6.5/code14 on primary profile. No uninstall, clear-data, wallpaper changes or app UI interaction. Automatic rotation is wired through the common engine but has not been observed on-device for this build.
## Build 15 — v0.6.6 — Lighter Frosted Film (2026-12-09)

Branch: `fix/stable-frosted-material`; source remains uncommitted/unpushed.

- Corrected ambient palette sampling to use `computeMetricsFromArgb`, retaining actual RGB-derived veil requirements. The previous luminance-only palette path unnecessarily invoked worst-white/worst-black protection despite available colour data.
- Reduced dark card/dock decorative-film opacity to 3–8/255 instead of 54–102/255 so it no longer stacks a strong smoke fill on top of contrast protection. Ambient fallback now retains wallpaper brightness with a .12 film instead of forcing HSV value .24 and using .28 alpha. Removed duplicate Home Readability Dim on the already-dimmed live translucent fallback; pixel-backed crops still apply it once.
- Preserved stable light/dark polarity, shadow-free text, existing per-pixel contrast constraints, original-source backdrop cache, and Build14 coordinated snapshot path for manual/scheduled/provider changes. No new permissions, source/network changes, usage changes or layout changes.
- Files changed this iteration: `BoringTheme.kt`, `BoringSurfaceEffects.kt`, `app/build.gradle.kts`, AGENTS design contract and synchronized documentation. Earlier uncommitted Build14 changes remain on the same branch.

Evidence: `:app:assembleRelease --console=plain -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease` succeeded; no tests or lint run for Build15. APK package/version metadata and signature verified; certificate matched the installed primary-profile APK. Four ABIs: arm64-v8a, armeabi-v7a, x86, x86_64; non-debuggable and no INTERNET/location permission.

Artifact: `.artifacts/stable-frosted-build15/BoringLauncher-v0.6.6-build15-release.apk`, **54,017,726 bytes**, SHA-256 **9CB0108FEECCB8702A43F06A1D0E1F8103A80340B26F3F3CB230F005B4CE2D83**. In-place primary-profile installation returned Success; package metadata confirms v0.6.6/code15. No uninstall or data clearing.

Focused visual inspection was authorized by the owner during this follow-up. A post-install current-screen capture shows diffused wallpaper colour visible in the glass and crisp text. The wallpaper had changed since the blue screenshot; no controlled blue-wallpaper comparison or automatic-rotation trigger was performed/verified. Owner acceptance over bright/mixed wallpapers and scheduled rotation remains pending. Captures remain in ignored local artifacts, not repository documentation.

Owner directed leaving usage calculations unchanged after accepting system app-activity details as the comparison reference. This is an owner decision, not a new claim of raw-log parity.
## Build16 — v0.6.7 — Reference-Led Diffused Glass (2026-12-09)

Owner approved an incremental refinement using the long translucent slider tracks in reference image2 and backdrop diffusion in image4. Builds14–15 were rejected as smoky grey slabs. Branch: `fix/stable-frosted-material`; source remains uncommitted/unpushed.

### Implementation

- Added `FrostedMaterialRenderer.kt`: prepare light/dark glass variants on WallpaperEngine's IO path from the real already-blurred source. Apply current home dim in sRGB once, then thin film and linear-light luminosity compression per pixel (pearl floor .50, dark ceiling .10). Retain broad spatial colour/light variation instead of using one worst-pixel black veil over the whole panel. Lookup tables avoid per-channel power calculations inside the pixel loop; no image generation/allocation runs in the Compose drawing pass.
- Wallpaper-wide polarity uses mean post-dim luminance (.18 light / .10 dark, previous polarity retained in the dead band). Local card placement cannot select a different ink family. Material and foreground are paired, including inherited LocalContentColor and nested light/dark Material controls. Existing shapes/type remain; no text shadows/halos.
- Reduced pearl decorative film/rim/sheens to match the reference's thin surface. Existing crop sampling may supply small residual contrast protection; optional smoked dark mode remains available. Opposite-polarity alpha animation is explicitly excluded.
- Snapshot now includes retained raw backdrop, both prepared variants, palette and applied dim. Source cache restores prepare variants before publication. Existing worker/manual/provider routes share this state; dim preference changes rebuild variants from retained pixels under the same apply mutex. Existing callback coalescing/stale sync guards retained. No new permissions/network/source changes.
- Usage calculations, database, backups, application ID, signing key, layout, gestures and other aesthetics remain unchanged by this iteration.

### Evidence and limits

Signed `:app:assembleRelease --console=plain -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease` succeeded after the final dim/foreground corrections. No tests or lint run. An intermediate current-screen review exposed undimmed glass against a dimmed wallpaper; the corrected final package includes dim-aware preparation and a preference observer. Owner then reported turning 15% home dim off; agent retained that setting.

Final APK: `.artifacts/stable-frosted-build16/BoringLauncher-v0.6.7-build16-release.apk`, **54,034,110 bytes**, SHA-256 **7958F03C007557776B213AA22862F1196B2F2D9A0890B994B586C8F0A27AD979**. Signature verified and certificate matched the installed release; package `com.susobhandash.boringlauncher`, code16/version0.6.7, non-debuggable, four ABIs (arm64-v8a, armeabi-v7a, x86, x86_64), INTERNET/location permissions absent.

`adb install --user 0 -r` returned Success; package metadata confirms the version on primary profile. No uninstall/clear-data or agent wallpaper/layout/dim changes. Authorized final current-screen capture shows diffused wallpaper colour in pearl glass with crisp dark text. This is one bright-wallpaper observation, not universal visual acceptance or scheduled-rotation validation. Captures remain ignored local artifacts.

Files this iteration: new `FrostedMaterialRenderer.kt`; `WallpaperEngine.kt`, `MainActivity.kt`, `FrostedContrast.kt`, `BoringTheme.kt`, `BoringSurfaceEffects.kt`, `app/build.gradle.kts`, AGENTS material contract and synchronized project/release docs. Prior uncommitted Builds14–15 changes remain on the branch. Revised solver/material/rotation tests remain pending authorization. Owner approval of the final look and automatic rotations remains pending.
### Build16 owner acceptance and integration authorization — 2026-12-09

Owner accepted the current result and requested updated documentation and merge to main. Final source baseline remains v0.6.7/code16 and the previously verified/installed APK hash remains unchanged. No new source edits, build, tests, lint or phone changes are part of this documentation/merge step. Owner additionally authorized pushing main after merge. Focused visual evidence and owner approval are distinguished from deferred varied-wallpaper/scheduled-rotation and automated coverage. Git history records the implementation commit and local merge.
### Main integration — 2026-12-09

Merged owner-approved Frosted branch `fix/stable-frosted-material` into `main` with a merge commit. Implementation commit: `a7bbfe4` (`Fix Frosted glass material and synchronize wallpaper contrast`). Current baseline: v0.6.7/code16. Documentation synchronized; final installed artifact identity unchanged. Tests/lint and controlled automatic-rotation coverage remain deferred as documented. Owner authorized the subsequent push to origin/main. No APKs, signing material, personal captures or local reference images included.
## NP-08 incremental trial — v0.6.8 / versionCode16 (2026-12-10)

Owner explicitly requested only NP-08, an incremental phone install and retention of build/code16. VersionName0.6.8 uses the existing three-part patch convention. The accepted main baseline remains v0.6.7/code16 until trial acceptance/release authorization. Working branch: `fix/light-frost-translucency`; no commit/merge/push/publication.

### Changes limited to light Frosted treatment

- Shared `FrostedContrastSolver.LIGHT_MIN_LUMINANCE = .28` replaces the overly whitening .50 floor in both preparation and residual veil solving. The light linear base film drops .06 -> .008, matching the existing dark film. Dark ceiling/base-film output, smoke and tokens remain unchanged.
- Light muted/secondary/tertiary ink is #20252B so the lower material floor retains ordinary text contrast without broad whitening. Primary dark ink and shadow-free text remain. Light card/dock film and container/badge opacity reduced; fallback retains actual wallpaper hue/value with a thinner .12 film/.025 sheen.
- No changes to wallpaper cache/selection/rotation/dim/snapshot plumbing, usage, gestures, settings navigation, app entry, favourites, data/schema, permissions or any NP01–NP07 implementation. Existing wishlist/checklist edits carried forward without implementing them.

### Delivery evidence

`:app:assembleRelease --console=plain -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease` succeeded. No tests or lint executed. Diff reviewed; APK package/version/signature verified, certificate matched the installed release; four ABIs (arm64-v8a, armeabi-v7a, x86, x86_64), non-debuggable, no INTERNET/location permission.

Artifact: `.artifacts/np08-light-frost-trial/BoringLauncher-v0.6.8-build16-np08-trial.apk`, **54,034,110 bytes**, SHA-256 **79967D9D80D0AA9E4C99FA7845EBBCB230F23CAE67F999E75A64B771B9523723**.

`adb install --user 0 -r` returned Success. Installed metadata confirms v0.6.8/code16. No uninstall/data reset or agent wallpaper/settings/UI interactions. Release variant was used for signing continuity, not formal release publication. Owner visual acceptance of light/mixed wallpaper and text contrast remains pending; no runtime appearance/rotation acceptance claimed.

Files: `FrostedMaterialRenderer.kt`, `FrostedContrast.kt`, `BoringTheme.kt`, `BoringSurfaceEffects.kt`, versionName in `app/build.gradle.kts`, scoped AGENTS trial contract and synchronized documentation.
### NP-08 acceptance and branch synchronization — 2026-12-10

Owner reported the v0.6.8/code16 light-glass result is much better and acceptable, supplied several Home/Shelf wallpaper examples and authorized documentation/commit/push. Image5 is old pre-patch material, per explicit owner correction; it is not current-result evidence. This is owner-reported acceptance, not agent-executed automated coverage or exhaustive rotation validation.

Retain the existing installed incremental APK and SHA-256 `79967D9D80D0AA9E4C99FA7845EBBCB230F23CAE67F999E75A64B771B9523723`; no version increment, rebuild, reinstall or publication in this step. Commit/push target is `fix/light-frost-translucency`; main merge was not requested. No tests/lint run. NP01–NP07 remain deferred to the next planned build; screenshots/captures/binaries/signing material excluded from Git.

## v0.7.0 Build17 — NP01–NP07 review build (2026-12-10)

Owner authorized the next logged set with installation and testing deferred. Implemented measured builtin layouts, semantic/native haptics and press refinements, in-widget wallpaper completion, private favourites/Previous history, direct drawer/folder/Back gesture progress, the app-drawer settings icon and shared full-screen category/detail settings. Accepted NP08 light/dark Frosted material and all existing stored data, backup format and offline permissions are retained.

Source review addressed duplicate drawer exit animations, current-position animation handoff, settings opened from Minimal mode through widget-picker completion, remaining native drag haptics, atomic library storage/bounds/failures, and external wallpaper-ID reconciliation. This is development review and compilation, not runtime evidence. Pending owner scenarios are in NEXT-BUILD-CHECKLIST.md.

Changed implementation: `MainActivity.kt`, `AndroidManifest.xml`, `InstalledAppsRepository.kt`, `WallpaperEngine.kt`, new `WallpaperLibrary.kt`, new `WallpaperLibraryControls.kt`, `BuiltinWidgets.kt`, `HomeShellScreen.kt`, `HomeInteractions.kt`, `AppDrawerOverlay.kt`, `FolderPopupDialog.kt`, `LauncherSettingsSheet.kt`, `BoringHaptics.kt`, `BoringSurfaceEffects.kt`, PIN error feedback in `AppLockPinDialogs.kt`, and version identity in `app/build.gradle.kts`. Documentation synchronized in AGENTS/README/PROJECT/REQUIREMENTS/ROADMAP/checklist.


### Build17 package evidence — 2026-12-10

- VersionName **0.7.0**, versionCode **17**, package `com.susobhandash.boringlauncher`; non-debuggable signed Release review package.
- `:app:assembleRelease --console=plain -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease` succeeded. Build/package inspection only; no tests/lint or runtime validation performed.
- Artifact: `.artifacts/np01-07-polish/BoringLauncher-v0.7.0-build17-review.apk`, **54,148,878 bytes**, SHA-256 **7D6ACF9D118EDE651853C04EDA409C04C139632AC088461F95FA087C5A19BE90**. Package inspection, checksum file and assembly log retained alongside the ignored APK.
- APK signature verified; certificate SHA-256 `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667` matches the prior accepted v0.6.8/code16 artifact. All four ABIs: arm64-v8a, armeabi-v7a, x86, x86_64. No permissions added versus the accepted APK; no INTERNET/location permission. Existing transitive ACCESS_NETWORK_STATE remains unchanged.
- LauncherSettings MAIN/LAUNCHER alias present in packaged manifest, separate from HOME routing. No Room schema, JSON-backup format, accepted NP08 renderer or usage-calculation changes.
- **Installation and testing deferred.** No ADB/phone/browser actions, data clear, uninstall, commit, push, merge or publication. Branch `feat/launcher-polish-settings` remains local with uncommitted source/docs; main and installed package unchanged.

### Build17 follow-up — Wallpaper Preview/Previous Fix & Drawer Category Folders (2026-12-10)

- **Requested / implemented:**
  - Kept `WallpaperLibraryControls` mounted while `busy` is true (`BuiltinWidgets.kt`, `WallpaperLibraryControls.kt`) and executed `performWidgetAction` inside `WallpaperEngine.backdropScope.async` (`WallpaperEngine.kt`) so tapping **Previous wallpaper** or a saved favourite never aborts mid-apply.
  - Resolved authoritative `WallpaperManager.getWallpaperId(...)` after `setBitmap` in `applyNextWallpaper` and `applySavedWallpaper` and guarded `WallpaperLibrary.reconcileSystemIds` against `-1` and 12s internal apply races.
  - Added downsampled `LruCache`-backed `decodeThumbnail` in `WallpaperLibrary.kt` and replaced the text-only favourites alert with a `ThemedLauncherDialog` 2-column visual preview grid (portrait cards, titles, `Current`/`Previous` badges, tap-to-apply, remove button), plus thumbnail previews on `Previous wallpaper` and Settings `Saved wallpapers`.
  - Added **`Folders`** drawer mode (`DrawerViewMode.FOLDERS`, `DrawerFolderPreviewGrid` `2×2`/`3×3` preference + JSON backup parity in `AppCategoryMapper.kt`, `LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`, `HomeShellScreen.kt`, `MainActivity.kt`, and `AppDrawerOverlay.kt`): hides empty categories, places `Other` at the end, shows 2 folders per row on phones (`3` on tablet), configures `2×2`/`3×3` previews inline, and expands folders full-screen from their bounds with Predictive Back / pull-down returning to the Folder View.
- **Updated Release APK evidence:**
  - `:app:assembleRelease --console=plain --no-daemon -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease` succeeded (`BUILD SUCCESSFUL`).
  - Artifact: `app/build/outputs/apk/release/BoringLauncher.apk`, **54,329,102 bytes**, SHA-256 `00F5D5314BE34720CBCE090231E8B3694D7C78EF3CBFBEE069CB8AC411DF84AA`.
  - `apksigner verify --print-certs`: V2 signer SHA-256 `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667` (matches prior installed release key). `aapt2 dump badging`: `com.susobhandash.boringlauncher`, `versionCode='17'`, `versionName='0.7.0'`, non-debuggable, no `INTERNET` or location permissions.
  - Automated unit tests, lint, ADB installation, and on-device runtime acceptance remain left to the owner (`I will install and test`).

---

## v0.8.0 Build 18 — Dock Expansion, Photo Slider Persistence, Next Wallpaper Layout, 6 Analog Clocks, Android Folder Shapes, Rotary Dial & Shelf Live Stats (2026-12-11)

- **Requested / implemented:**
  - **Dock Capacity Expansion:** Raised Phone max dock capacity to **`8`** (`MAX_PHONE_DOCK`) and Tablet max dock capacity to **`11`** (`MAX_TABLET_DOCK`), keeping `5` / `8` defaults (`DeviceProfile.kt`, `LauncherSettingsSheet.kt`, `LauncherBackupManager.kt`, `HomeShellScreen.kt`, `DeviceProfileTest.kt`).
  - **Photo Slider Persistence, Anti-Flicker & `25% / 50% / 25%` Tap Zones:** Added `PhotoSliderRuntimeStore` (folder listing cache, active position cache, `LruCache` bitmap cache, stable bitmap hold) + persisted `lastIndex` / `lastUri` in `PhotoSliderConfig` across Home and Widget Stack placements, and split tap regions into **25% left** (instant continuous previous), **50% center** (double-tap open preview), and **25% right** (instant continuous next) (`PhotoSliderWidget.kt`, `WidgetStackCard.kt`, `HomeShellScreen.kt`, `PhotoSliderConfigTest.kt`).
  - **Next Wallpaper Widget Cropping Fix:** Tightened the trailing `34×44.dp` 3-dot trigger, spacing, and compact width threshold so title, source label, and preview image use available width cleanly (`BuiltinWidgets.kt`, `WallpaperLibraryControls.kt`).
  - **6 New Analog Clock Faces:** Added **`Cushion Chrono`**, **`Rams Dial`**, **`Chrono Rings`**, **`Eclipse Dial`**, **`Skeleton Pulse`**, and **`Radar Sweep`** (`ClockWidgetFaces.kt`, `ReferenceClockFaces.kt`).
  - **6 Android-Inspired Folder Shapes & Rotary Circular Dial:** Added `Teardrop`, `Pebble`, `Clover`, `Arch`, `Scallop`, and `Hexagon` folder shapes (`FolderAppearance.kt`, `IconShapes.kt`, `FolderPopupDialog.kt`) and interactive **`Rotary Dial`** folder cover mode with radial drag spinning, haptic ticks, virtual indexing, direct app/shortcut launch, and center-hub popup access (`LauncherEntities.kt`, `FolderTile.kt`, `HomeShellScreen.kt`, `FolderMemberEntryTest.kt`).
  - **Shelf System & Utilities Upgrade:** Added battery level/charging icon beside `%`, `StorageStatsManager` `<free>/<total> GB free` storage readout, and replaced `Lock` with a zero-permission live **Used RAM** tile (`ActivityManager.getMemoryInfo`, tap to refresh) (`LeftShelfPage.kt`, `HomeShellScreen.kt`).
  - **Updated `FrostedContrastTest.kt`** to match the current NP-08 / Build 16 `FrostedContrastSolver` contract.
- **Verification & Release APK evidence:**
  - `testDebugUnitTest`: **55/55 tests passed across 16 suites** (`0` failures, `0` skipped).
  - `lintVitalRelease` & signed `:app:assembleRelease`: `BUILD SUCCESSFUL`.
  - Artifact: `app/build/outputs/apk/release/BoringLauncher.apk`, **54,411,026 bytes**, SHA-256 `7B049DA1E455B8A44AD1360739ED06EDDF1031ECC69DE52419285EF7087A3A27`, `versionCode = 18`, `versionName = "0.8.0"`, offline-only (no `INTERNET` / location permissions).
  - Owner on-device installation & runtime verification completed (`"working as expected"`); merged `feat/launcher-polish-settings` into `main` and pushed to `origin/main`.


## v0.9.0 Build19 — Usage intelligence & Regular-only cross-app capsule (2026-12-11)

Implemented independent usage-intelligence and status-pill Android libraries, native settings integration, local usage database, notification/media/battery/timer/order adapters and shared Regular/Focus suppression. Room8 and existing layout/backup format remain unchanged; no INTERNET/location/Accessibility dependency. Utility history/activation preferences are excluded from OS backup/transfer. Detailed scope, setup, limits and owner checklist: NEXT-BUILD-CHECKLIST.md, Build19 delivery.

- Owner authorized development/build/commit/push; owner installs/tests. No tests/lint/device/browser actions run.
- Command: gradlew.bat :app:assembleRelease --console=plain --no-daemon -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease → BUILD SUCCESSFUL.
- Signed universal non-debuggable Release v0.9.0/code19. 54543334 bytes; SHA256 FFF369E47C4BABB7CC4EF7CBB4B00E0DA3B250A1CE2AB4BF823863CC0550EE82; signer SHA256 133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667, same as accepted NP08. Package identity, four ABIs and absent INTERNET/location verified from APK. Runtime/provider compatibility remains pending.
- Versioned artifact: .artifacts/build19/BoringLauncher-v0.9.0-build19-release.apk; final assembly log and package inspection retained locally. No signing material or APK staged.
- Files: utility/{usage-intelligence,status-pill}; UtilityHost.kt; UtilitySettings.kt; MainActivity/BoringApplication/ShelfNotificationTracker/settings integration; backup-rule XML/manifest; Gradle wiring/version; AGENTS, gitignore and release docs.
- Repository target: https://github.com/susobhandashpro/BoringLauncher, main. Git Credential Manager account susobhandashpro; origin/main baseline9889e44 checked before source handoff. GitHub CLI token invalid, Git transport authenticated separately. Final push result recorded in chat/bookmark; no release publication or workflow dispatch.

## v0.9.1 Build20 — Stable/fluid capsule and graphical Usage Insights widget (2026-12-12)

Owner requested connected-device flicker diagnosis, a separate colourful telemetry widget and premium fluid interactions. Read-only Pixel6a/Build19 geometry snapshots confirmed a same-size overlay jumping between left and centred coordinates. Device screenshot/window details remain private in ignored local evidence. No package install, input/settings change, data clear or new-build runtime validation performed.

- Removed overlay-local inset feedback. One screen-based geometry calculation now controls initial attachment, resizing and anchoring from WindowMetrics; no competing callback writes. One continuous animation progress controls width/height/corner radius/anchor, interrupted easing, finger-follow vertical drag, velocity settle, cancellation and compact/detail crossfade. Reduced Effects preserved. Premium feel and stability of this new package remain owner-pending.
- Added built-in Usage Insights widget to Home picker and Widget Stack (default4×3); Time/Opens/Rhythm/Trends tabs, Today/7/30-day periods, colourful share/ranking/hourly/daily charts and coverage-gated completed-week comparison. Graphical content lives in the portable usage library with host-provided theme ink. Compact footprints simplify, larger charts scroll, and move-mode controls/scrolling disable. Existing layouts/history and Room8 stay unchanged.
- Settings retains collection/access/clear and Add widget controls; the inline telemetry report is removed. Add-widget flow uses the existing shared picker. Existing Screen-Time Budget widget remains available separately.
- Signed non-debuggable Release build succeeded with lint tasks excluded. APK appId com.susobhandash.boringlauncher, version0.9.1/code20, same signer 133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667, four actual packaged ABIs. No INTERNET/location permission. 54559718 bytes; SHA256 C6D98803DD48C67A8648DF9FC7C895D7E781AB33C2E2F1EA32AD21C28EC225A6. Artifact: .artifacts/build20/BoringLauncher-v0.9.1-build20-release.apk.
- No unit tests/lint/emulator/new-APK phone tests were run. Original Build19 fault was device-observed; compiled fix and owner acceptance are separate. No new history/schema/backup/permission changes. Source commit/push continues the previously authorized follow-up workflow; final remote hash recorded in chat/bookmark.

Owner acceptance: upgrade in place; verify idle pill stays anchored, rapid/partial drag-release and reverse settle without jumps, two-second previews/manual panels, reduced effects and large text, Regular/Focus suppression; add Usage Insights via Home widget picker or Settings Add widget, exercise all tabs/periods/resizing and stack persistence. Do not replace existing placements automatically. Delivery-provider compatibility still inherits Build19's conditional-notification limits.
## Camera capsule rebuild — internal candidates21–27 (2026-12-12)

Owner authorized rebuilding the capsule, signed build and source push, then explicitly allowed in-place install and pill-only device checks. Optional Accessibility overlay rendering was explicitly approved after ordinary application-overlay taps were intercepted by StatusBar. Existing optional Android service was already enabled; only the approved launcher preference was enabled. No screen-reading/event monitoring capability, ADB permission grant, global animation-setting change, default Home selection, data clear, or telemetry test.

Build21 established true DisplayCutout-path placement and launcher typography/material with native icons/artwork, but camera-region input failed. Build22 established optional Accessibility tap input; owner rejected its connecting neck and abrupt motion. Build23 removed the connector and passed tap toggle/chevron/outside dismissal, but vertical drag failed. Builds24–26 isolated stable-window input, native compact dispatch and Android ACTION_CANCEL plus excessive slow-swipe settle threshold. Build27 passed the shorter upward panel collapse; downward camera-edge drag still opened Android shade. These are internal iterations, not owner acceptance. Temporary gesture diagnostics were removed before27. No unit/lint suite was run; earlier-build results do not apply to this rewrite.

## v0.9.10 Build29 — Final capsule rebuild handoff (2026-12-12)

- Signed Release assembled successfully with lint tasks explicitly excluded. AppId com.susobhandash.boringlauncher, code29/version0.9.10, non-debuggable; four packaged ABIs arm64-v8a/armeabi-v7a/x86/x86_64; no INTERNET/location permission. Signer matches the installed baseline:133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667. In-place owner-profile install succeeded and installed package identity was rechecked; no uninstall/clear/schema change.
- APK:.artifacts/build29/BoringLauncher-v0.9.10-build29-release.apk;54690870 bytes;SHA256 E985EDFE78480FD1BC811CBC463682943A6B050664383AC4EF7FB0E95461C61A. Build log and private phone evidence remain ignored. Notification action drawables now use their source-package Context; the previously caught resource-not-found warnings did not recur in the final scoped log read. No FATAL EXCEPTION matched that read.
- Implemented: actual cutout-path camera geometry; lifecycle-owned Compose in independent capsule library; host appearance bridge for selected launcher font/material/prepared Frosted backdrop; real source icons/album artwork/media controls/progress/supplied actions; optional existing Accessibility host; separate unconnected head and detail surfaces; stable input windows; local460ms open/360ms close/min220ms partial settle; Reduced Effects preserved; outside dismissal and deliberate directional swipe settle. Global0.5x animation settings are unchanged.
- Final Pixel6a pill-only checks passed: tap expands with real playing-music artwork/title/artist/progress/control layout; slow upward panel swipe closes; outside tap closes; head toggle closes; chevron closes. Window touchability was checked after each result, with final expanded screenshot inspected; returned to compact Home. Charging composition/camera placement were observed in earlier candidates. Actual transport-button dispatch and timer/order/notification content paths were not exercised in final29.
- Explicit unresolved interaction: camera-strip downward drag cancels on this phone. It previously opened Android shade; scoped gesture exclusion still did not establish reliable drag-open. Do not mark drag-open or overall premium motion accepted. Tap remains the working expansion path. Android system monitors and other enabled overlays were not disabled to force a pass.
- Short diagnostic sample, not a benchmark: panel275 frames/12 janky(4.36%),median15ms/p9517ms; compact463 frames/1 janky(0.22%),p9518ms. Do not claim zero-jank or broad performance acceptance. Unit/lint, telemetry, Focus/Minimal runtime regression, text scaling/reduced effects, rotations/other phones and delivery/timer/provider actions remain untested in this pill-only session.
- Files changed: capsule Runtime/Service/new Content/Visuals/build config; host AppearanceBridge/MainActivity; existing optional Accessibility service/strings; own capsule setting; app version; AGENTS/README/PROJECT/checklist/phase log. Room8, portable launcher backup, telemetry library/widget and privacy permissions unchanged.

## v0.9.11 Build 30 (2026-12-12)

Camera-level event previews and rotating app icons, notification tap actions, and compact activity controls. Home overlay transitions use content-layer blur. External wallpaper changes preserve the selected rotation source. Usage Insights has tighter rankings and labels for hourly and daily totals.

Signed release installed in place over Build 29 on the Pixel 6a. Package version verified. Functional and visual testing is pending owner review.

APK .artifacts/build30/BoringLauncher-v0.9.11-build30-release.apk, 54,690,874 bytes. SHA-256 37B4023385C70B0DA88CD057AD71071585C077BDCBF2765B89EF0873C9D74C19. Package and signature verified before installation. Unit tests and lint were skipped for owner testing.

Changed the app version, manifest, UtilityHost, ShelfNotificationTracker, WallpaperEngine, HomeShellScreen, capsule content/runtime/service/visuals, UsageInsightsContent and release documentation.

## v0.9.13 Build 32 (2026-12-12)

Restores the camera pill on Home. A transparent, non-interactive application overlay measures the status bar separately from the camera-sized accessibility window. Usage Insights insets the donut stroke and spaces ranking rows 8dp apart. Drawer transitions keep the home widget layer stable, and pull releases settle from the current drag position.

Installed in place on the Pixel 6a. A cropped Home screenshot confirmed the pill with an app icon. Fullscreen playback, drawer motion and both usage tabs await owner review.
Internal Build 31 restored Home visibility but its accessibility observer reported y=0 with the system bar visible. Final Build 32 reported y=132 on Home. Signed APK .artifacts/build32/BoringLauncher-v0.9.13-build32-release.apk, 54,690,870 bytes, SHA-256 232BE09B7A64AB0D0456221F040EBC64E1E64B548DE8305B5BF82FD981C217AC. Files changed include MainActivity, HomeShellScreen, AppDrawerOverlay, CapsuleRuntime, CapsuleService, UsageInsightsContent, app version and release documentation. Unit tests and lint skipped.

## v0.9.14 Build 33 (2026-12-12)

A compact tap opens the lower panel. Swipe horizontally in the open panel to select an activity by ID. Tap an expanded notification to run its default intent. The music title opens the player and the transport buttons control playback independently. Timer, stopwatch and music activity previews can expand downward. Clock entries use their own notification keys, the launcher stopwatch has its own entry, and a media session occupies one player page across playback and pause. The selected player page tolerates a short session interruption during track changes.

Signed release installed in place on Pixel 6a. Package version confirmed. Real three-activity paging, transport and default actions await owner review.
APK .artifacts/build33/BoringLauncher-v0.9.14-build33-release.apk, 54,690,870 bytes, SHA-256 DD981101C941A85094C7746E5473174E7B716BCBEBC48AFF53E57B002EE53EA1. Updated app version, CapsuleService, CapsuleRuntime, CapsuleContent and release documentation. Unit tests and lint were skipped.

## v0.9.15 Build 34 (2026-12-12)

Google Clock on the Pixel publishes distinct Android 17 MetricStyle notifications for the running timer and stopwatch. Both had empty standard title and text fields and showChronometer=false. Read the typed time-difference metric before filtering empty notifications. Use its countdown direction, monotonic base or paused duration and preserve the source actions. The compact capsule reserves more space around the physical camera.

Signed Build 34 installed in place on Pixel 6a. With the owner's activities running, the Spotify icon was visible left of the camera. A compact tap opened the music panel. Two horizontal swipes showed the Stopwatch and Timer pages with distinct times and controls.
APK .artifacts/build34/BoringLauncher-v0.9.15-build34-release.apk, 54,707,254 bytes, SHA-256 A7B6AA3B8B66EAD538FECAAE6D6662C1D47F5C0ADD6A702C91F0A0C0B4E84858. Updated app version, capsule runtime, visuals, service and content plus release notes. Clock and media controls were not invoked. No unit tests or lint run.

## v0.9.16 Build 35 (2026-12-12)

Added inertial fidget-spinner coasting and touch-to-catch to the Rotary Dial folder, fixed long-press app uninstall (`REQUEST_DELETE_PACKAGES` + `Intent.EXTRA_USER` profile targeting), added mini app icons beside app names in Usage Insights `Time` and `Opens` tabs, exposed Private Space as a dedicated Category tab and Folder card with Lock/Unlock/Set-Default controls, added theme-adaptive background pills behind Drawer Folder names, separated Home and Drawer icon size controls (`75%–125%`, persisted in DataStore and JSON backup), and added swipe-paged previews with bottom-inset pagination dots plus an optional direct-launch-from-folder-preview toggle.

Signed Release assembled (`lintVitalRelease` + `:app:assembleRelease`), unit-tested (`testDebugUnitTest`: `55/55` tests passed across `16` suites, `0` failures, `0` skipped), and installed in place (`adb install --user 0 -r`) on Pixel 6a (`versionCode=35`, `versionName=0.9.16`). Promoted to the accepted baseline.
APK `.artifacts/build35/BoringLauncher-v0.9.16-build35-release.apk`, `54,789,202` bytes, SHA-256 `D1DC84E337DD41B4333B88EDD5AA009ABB4F5EAB512873D27A8BF5956FC6C108`, V2 signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`, four ABIs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), no `INTERNET` or location permissions. Unit tests were not run.
Files changed: `app/build.gradle.kts`, `AndroidManifest.xml`, `InstalledAppsRepository.kt`, `LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`, `BoringTheme.kt`, `MainActivity.kt`, `HomeShellScreen.kt`, `AppIconTile.kt`, `FolderTile.kt`, `AppDrawerOverlay.kt`, `LauncherSettingsSheet.kt`, `UsageInsightsContent.kt`, and release documentation.

## v0.9.17 Build 36 (2026-12-13)

Added Accessibility quick-off shortcut in Usage & Status Pill settings (for fast GPay toggling when granted), made Quick Actions configurable for all users (1–4 selectable actions from Torch, Android Settings, Lock, Accessibility Settings, and Minimal Mode with automatic width resizing), added manual Status Pill X/Y position and width sliders in settings, fixed immediate long-press context menus + uninterrupted drag-to-Home across all 3 Drawer modes (A–Z, Categories, Folders) and Search, added drag-and-drop auto-add onto Widget Stacks, kept Status Pill Timer/Stopwatch/Recorder activities expanded until manually collapsed/dismissed, enabled tapping name/time to open Timer/Stopwatch/Recorder, upgraded Recorder classification/display, and added a matching dismiss button beside each notification in the Status Pill.

`testDebugUnitTest` (`58/58` tests passed across `17` suites, `0` failures, `0` skipped, including `QuickActionsWidgetConfigTest`), `lintVitalRelease`, and signed `:app:assembleRelease` passed, and Build 36 was installed in place on Pixel 6a (`adb install --user 0 -r`, `versionCode=36`, `versionName=0.9.17`); on-device phone testing is deferred to the owner.
APK `.artifacts/build36/BoringLauncher-v0.9.17-build36-release.apk`, `54,854,734` bytes, SHA-256 `17ACEC22E715B65DEA644A12A2604DF85DB7A083A220DEA76D5D2EFAD4D986EA`, V2 signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`, four ABIs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), no `INTERNET` or location permissions.
Files changed: `app/build.gradle.kts`, `BuiltinWidgets.kt`, `WidgetActionSheet.kt`, `WidgetStackCard.kt`, `HomeShellScreen.kt`, `AppDrawerOverlay.kt`, `LauncherWorkspaceRepository.kt`, `ShelfNotificationTracker.kt`, `UtilityHost.kt`, `UtilitySettings.kt`, `CapsuleRuntime.kt`, `CapsuleVisuals.kt`, `CapsuleService.kt`, `CapsuleContent.kt`, `QuickActionsWidgetConfigTest.kt`, and release documentation.

## v0.9.18 Build 37 (2026-12-15)

Implemented biometric-safe ephemeral on-demand double-tap screen lock (`WRITE_SECURE_SETTINGS` + `EPHEMERAL_ACCESSIBILITY` in `ScreenLockPlanner` / `BoringAccessibilityService` with ~120 ms `disableSelf()`, 1,000 ms failsafe, preservation of other enabled Accessibility services, and Settings ADB setup card), fixed intermittent first-attempt auto-dismissal of browser "Add to Home screen" shortcut confirmation in `PinShortcutActivity` (removed `android:noHistory="true"`, isolated `taskAffinity=""` + `singleTop` + `onNewIntent`, added 450 ms backdrop guard and pin-time URL capture), and added the hybrid **`Link Notes`** built-in widget (`BuiltinWidgetType.LINK_NOTES`, Home & Widget Stack drag-and-drop shortcut capture, `ShareLinkActivity` `ACTION_SEND` `text/plain` share-to-save target, visitable links, add/edit/delete, plain-text **Copy All** / **Export**, and automatic Room v8 / JSON backup compatibility).

`testDebugUnitTest` (`63/63` tests passed across `18` suites, `0` failures, `0` skipped, including expanded `ScreenLockPlannerTest` and new `LinkNotesCodecTest`), `lintVitalRelease`, and signed `:app:assembleRelease` succeeded. Installation was paused at owner request pending switch from Pixel 6a to Pixel 8; manual phone verification is deferred to the owner.
APK `.artifacts/build37/BoringLauncher-v0.9.18-build37-release.apk`, `55,018,842` bytes, SHA-256 `03E9D82E89B87C857D84DE8CBA266071883F324FCDD7E895E1525F615A12E176`, V2 signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`, four ABIs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), no `INTERNET` or location permissions.
Files changed: `app/build.gradle.kts`, `AndroidManifest.xml`, `accessibility_service_config.xml`, `ScreenLockPlanner.kt`, `BoringAccessibilityService.kt`, `LinkNotesModels.kt`, `PinShortcutActivity.kt`, `ShareLinkActivity.kt`, `InstalledAppsRepository.kt`, `LauncherWorkspaceRepository.kt`, `LauncherEntities.kt`, `LinkNotesWidget.kt`, `WidgetPickerSheet.kt`, `WidgetActionSheet.kt`, `WidgetStackCard.kt`, `ShortcutComponents.kt`, `LauncherSettingsSheet.kt`, `HomeShellScreen.kt`, `MainActivity.kt`, `ScreenLockPlannerTest.kt`, `LinkNotesCodecTest.kt`, and release documentation.

## v0.9.19 Build 38 (2026-12-15)

Added a 1-tap Quick Settings tile (`CameraPillTileService` + `Add QS tile` in Usage & Status Pill settings) using granted `WRITE_SECURE_SETTINGS` to toggle Camera-Cutout Status Pill Accessibility ON/OFF from anywhere while preserving other enabled Accessibility services, plus **Auto-pause for payment apps** (`accessibilityAutoPauseEnabled` + `accessibilityAutoPausePackages` persisted in DataStore and JSON backup, searchable picker with suggested payment/banking app selection) that disables `BoringAccessibilityService` before launching protected apps from BoringLauncher and restores Camera-Pill Accessibility when returning Home.

`testDebugUnitTest` (`65/65` tests passed across `18` suites, `0` failures, `0` skipped), `lintVitalRelease`, and signed `:app:assembleRelease` passed; source pushed to `origin/main` and Build 38 installed on Pixel 8 User 0 (`adb install --user 0 -r`, preserving `WRITE_SECURE_SETTINGS` & `ACCESS_RESTRICTED_SETTINGS` on User 0); manual phone testing deferred to owner. Also updated `.github/workflows/release.yml` (JDK 21, SDK 37, `v*` tags + `workflow_dispatch`, signing secret checks, `lintVitalRelease`, and `aapt2`/`apksigner` checks).
APK `.artifacts/build38/BoringLauncher-v0.9.19-build38-release.apk`, `55,085,098` bytes, SHA-256 `89141DBCDAFCDD890A715375E06CB96AC1D3A3ACD8CD3DE807789326A0545586`, V2 signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`, four ABIs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), no `INTERNET` or location permissions.
Files changed: `app/build.gradle.kts`, `AndroidManifest.xml`, `ic_qs_camera_pill.xml`, `CameraPillTileService.kt`, `BoringAccessibilityService.kt`, `ScreenLockPlanner.kt`, `LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`, `MainActivity.kt`, `HomeShellScreen.kt`, `LauncherSettingsSheet.kt`, `UtilitySettings.kt`, `ScreenLockPlannerTest.kt`, and release documentation.

## v0.9.20 Build 39 (2026-12-18)

Floated the Home pager indicator & drawer arrow compactly above the Dock without reserving the `48.dp` + `8.dp` layout gap, unified Home widget cell padding (`2.dp`) and expanded-folder footprint filling (`FolderTile` no longer forces `aspectRatio(1f)` on multi-cell square spans like `3×3`), fixed 1-row `Next Wallpaper` label & source truncation, redesigned `Media Player` across 1-row through 5-row footprints with album art (`MediaMetadata` bitmap/URI extraction in `MediaPlaybackController`), searchable **Linked Music Player** selection (`MediaPlayerWidgetConfig`), and whole-card tap-to-open outside transport buttons, and resolved `Fluid Expressive` contrast mismatches (`dockContent` gradient contrast token, Drawer `ModePill`, bottom category bar icons/labels, `Folders` `2×2`/`3×3` toggle, `PrivateSpaceDrawerSection`, `CategoryOrganizerSheet`, `FolderTile` dial hub count, `LeftShelfPage` badges, clock faces, and `SettingsAccordionCard`). Also logged owner transparency note that other banking apps work after Build 38 while GPay remains non-working (no code change requested).

`testDebugUnitTest` (`67/67` tests passed across `19` suites, `0` failures, `0` skipped, including new `MediaPlayerWidgetConfigTest`), `:app:lintVitalRelease`, and signed `:app:assembleRelease` succeeded (`app/build/outputs/apk/release/BoringLauncher.apk`, `55,150,634` bytes, SHA-256 `789006DB2B330D37DB28A44CFDEB471195CDC3B8CA2CB9CD1E0E640599D0EB99`, no `INTERNET` or location permissions). Source pushed to `origin/main`; GitHub Actions Release APK generation and manual Pixel 8 installation/testing belong to the owner.
Files changed: `app/build.gradle.kts`, `MediaPlaybackController.kt`, `BoringTheme.kt`, `HomeShellScreen.kt`, `FolderTile.kt`, `AppDrawerOverlay.kt`, `CategoryOrganizerSheet.kt`, `LeftShelfPage.kt`, `LauncherSettingsSheet.kt`, `BuiltinWidgets.kt`, `ClockWidgetFaces.kt`, `ReferenceClockFaces.kt`, `LinkNotesWidget.kt`, `PhotoSliderWidget.kt`, `WidgetActionSheet.kt`, `WidgetStackCard.kt`, `MediaPlayerWidgetConfigTest.kt`, and release documentation.

## v0.9.21 Build 40 — Unified Dynamic-Island Status Pill & Android 16 `ProgressStyle` Live Updates (Branch: `feat/status-pill-island-redesign`, 2026-12-19)

Rebuilt `:utility:status-pill` from the disconnected two-window overlay (`view` + `panelView`) into a **single unified `WindowManager` pill** anchored to the physical camera cutout: circular at rest (with optional `2.dp` colored activity ring / progress arc around the camera lens), brief ~2s horizontal peek on new notifications or meaningful live updates (app icon left, `shortCriticalText`/ETA/glyph right), and smooth spring-driven tap expansion into one seamless card containing the camera cutout at the top (no disconnected lower panel), with horizontal swipe paging, pagination dots, vertical swipe-up / outside-tap collapse, and user-selectable **Unified black** vs **Active theme** (including prepared Frosted backdrop) expanded style.

Added **Android 16+ (API 36+) `Notification.ProgressStyle` / Promoted Ongoing Live Updates** extraction (`progress`, `progressMax`, colored `segments`, milestone `points`, moving `trackerIcon`, `startIcon`, `endIcon`, `isProgressIndeterminate`, `shortCriticalText`, `FLAG_PROMOTED_ONGOING`, `hasPromotableCharacteristics()`, and `largeIcon`) with custom `ProgressStyleBar` rendering for Blinkit, Swiggy, Zomato, Instamart, Uber, and any Live Update provider, and fixed `ShelfNotificationTracker` excluding `IMPORTANCE_HIGH` alerts (`until` -> `>=`).

`testDebugUnitTest` (`67/67` tests passed across `19` suites, `0` failures, `0` skipped), `:app:lintVitalRelease`, and signed `:app:assembleRelease` succeeded (`app/build/outputs/apk/release/BoringLauncher.apk`, `55,216,170` bytes, SHA-256 `50AAF147C2B8EBB5F07758C75AE4556918E0A6F9901EABD43C463F92D8AF8B73`, no `INTERNET` or location permissions). Subsequently refined through Builds `41–43` and merged into `main` (`72fc307`).
Files changed: `app/build.gradle.kts`, `utility/status-pill/src/main/java/com/susobhandash/utilities/capsule/{CapsuleVisuals,CapsuleRuntime,CapsuleService,CapsuleContent}.kt`, `app/src/main/java/com/susobhandash/boringlauncher/data/notifications/ShelfNotificationTracker.kt`, `app/src/main/java/com/susobhandash/boringlauncher/ui/settings/UtilitySettings.kt`, and release documentation.

## v0.9.22 Build 41 — Honor / Dynamic-Island Proportions & Persistent Ongoing Pill (Branch: `feat/status-pill-island-redesign`, 2026-12-19)

Addressed owner Pixel 6a visual feedback on Build 40 (`801×554 px` card with `140 px` side gutters, wasted forehead, colliding `< >` arrows, unneeded bottom dots): expanded card now spans `screenWidth - 20.dp` (up to `540.dp`) with concentric display corner curve (`WindowInsets.getRoundedCorner`), places album art (`86.dp`) high beside the camera cutout, clears `camera.bottom` directly (`cameraClearTop`, zero dead forehead), shrinks Music card height to `140.dp`, removes `< >` chevrons and bottom pagination dots in favor of horizontal swipe + slim `34×3.dp` bottom grab bar, removes M3 `drawStopIndicator` dot from the playback track, and widens notification button spacing to `8.dp`.

Added persistent `PillMode.COMPACT_PILL` so ongoing activities (music, timer, stopwatch, recorder, call, delivery/`ProgressStyle`, charging) keep a sleek OLED black horizontal pill around the camera while pure idle stays a circle and non-ongoing notifications peek for ~2s then retract back. Added Image 2-inspired Timer/Stopwatch/Recorder layout (animated waveform + tabular clock + circular Play/Pause & white-ringed Stop/Lap buttons).

`testDebugUnitTest` (`67/67` across `19` suites, `0` failures, `0` skipped), `:app:lintVitalRelease`, signed `:app:assembleRelease` (`55,232,554` bytes, SHA-256 `C6DD63D6A16826A3D6328645295A27C8C6BBF6C21D17D6CB5CF628D946384718`, no `INTERNET` or location permissions), and in-place Pixel 6a `user 0` install (`Success`) completed. Subsequently refined in Builds `42–43` and merged into `main` (`72fc307`).
Files changed: `app/build.gradle.kts`, `utility/status-pill/src/main/java/com/susobhandash/utilities/capsule/{CapsuleVisuals,CapsuleService,CapsuleContent}.kt`, and release documentation.

## v0.9.23 Build 42 — Waveform & White-Ringed Controls for Timer & Stopwatch (Branch: `feat/status-pill-island-redesign`, 2026-12-19)

Extended the Image 2-inspired live animated waveform, large `27.sp` `tnum` clock, inline source icon subtitle, and white-ringed accent second action button (`ringLast = !isCall`) from `recording` only to **Timer**, **Stopwatch**, and **Recorder** alike (Google Clock `MetricStyle` notifications confirmed live). Tightened top clearance slightly (`maxOf(8.dp, cameraClearTop - 6.dp)`) and bumped button size to `42.dp`.

Signed `:app:assembleRelease` (`55,232,554` bytes, SHA-256 `A608041250DEF43482BB3912B21BF6723F3578B60D4EFBBC53C321BA89E053E5`) installed in place on Pixel 6a `user 0` (`Success`). Live Pixel 6a captures confirmed both **Stopwatch (`3:52`, Pause + white-ringed Reset)** and **Timer (`11:14`, Pause + white-ringed `+`)**. Subsequently finalized in Build `43` and merged into `main` (`72fc307`).
Files changed: `app/build.gradle.kts`, `utility/status-pill/src/main/java/com/susobhandash/utilities/capsule/CapsuleContent.kt`, and release documentation.

## v0.9.24 Build 43 — Uniform Expanded Height & Aligned Headings (Branch: `feat/status-pill-island-redesign`, 2026-12-19)

Eliminated horizontal swipe height jumps and bottom-edge flicker by locking expanded `panelHeight` to a single uniform height (`140.dp + extraFont`, `1036×325 px` on Pixel 6a) across Music, Order/`ProgressStyle`, Timer/Stopwatch/Recorder/Call, and Notifications — so switching pages never triggers `wm.updateViewLayout()` height resizes. Aligned headings to one consistent top baseline (`maxOf(10.dp, cameraClearTop - 2.dp)`) and moved notification message previews cleanly beneath the title/action row (`maxLines = 2`, ellipsis).

`testDebugUnitTest` (`67/67` across `19` suites, `0` failures, `0` skipped), `:app:lintVitalRelease`, signed `:app:assembleRelease` (`55,232,554` bytes, SHA-256 `FDEA3604F131763694B144E42AFC0F82D8AEE2EA133D07A62C6AF367EBB6B991`, no `INTERNET` or location permissions), and Pixel 6a `user 0` install (`Success`) passed. Three consecutive live captures (Spotify Music and 2 Reddit notifications) confirmed identical `1036×325 px` bounds. Merged `feat/status-pill-island-redesign` (`b922ee0`) into `main` (`72fc307`) and pushed to `origin/main` (real Recorder / Blinkit / Swiggy / Zomato `ProgressStyle` field checks remain open).
Files changed: `app/build.gradle.kts`, `utility/status-pill/src/main/java/com/susobhandash/utilities/capsule/{CapsuleService,CapsuleContent}.kt`, and release documentation.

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

### Changed files

- `PROJECT.md`
- `README.md`
- `app/build.gradle.kts`
- `app/src/main/java/com/susobhandash/boringlauncher/data/db/LauncherEntities.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/folders/FolderPopupDialog.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/folders/FolderTile.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/home/HomeShellScreen.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/minimal/MinimalClockSoundScreen.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/shelf/LeftShelfPage.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/theme/IconShapes.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/BuiltinWidgets.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/HomeControls.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/WidgetActionSheet.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/WidgetPickerSheet.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/WidgetStackCard.kt`
- `app/src/test/java/com/susobhandash/boringlauncher/ui/widgets/ControlGridTest.kt`
- `docs/NEXT-BUILD-CHECKLIST.md`
- `docs/PHASE-LOG.md`

## v0.9.31 Build 50 — Widget transparency/themes, Finance readiness, Tablet orientations & Profiles (2026-12-22)

Removes Android's default `AppWidgetHostView` host padding (`setPadding(0, 0, 0, 0)`) on 3rd-party widgets so they align with BoringLauncher's `2.dp` cell margin. Fixes 3rd-party widgets staying blank when toggling `Transparent Background` off by keying `AndroidView` on `(appWidgetId, providerInfo, transparentBackground)`, and adds optional **Themed Background** (`themedBg` in `WidgetAppearanceConfig`) wrapping transparent 3rd-party widgets in `ThemeWidgetSurface` (Frosted, Minimalist, Material, Fluid Expressive, Neon).

Updates `CameraPillTileService` so turning the QS tile OFF also calls `CapsuleRuntime.setEnabled(this, false)`, removing both `TYPE_APPLICATION_OVERLAY` windows (`BoringLauncher activity capsule` and `BoringLauncher status bar observer`). Fixes `pauseAccessibilityForProtectedApp` / `resumeAccessibilityIfPaused` to save/restore prior Accessibility, `accessibility_overlay`, and pill `enabled` states, adds a bounded `500 ms` unbind wait before launching selected finance apps, and adds a live **Finance app readiness** card in Settings (including Developer Options shortcut and Play Store vs. sideloaded labels on other enabled Accessibility services).

Adds independent `DeviceFormFactor.TABLET_LANDSCAPE` grids and layouts (one-time cloned from Portrait with reflow, skipping 3rd-party `APP_WIDGET`s to protect Portrait IDs), removes the hard-coded Landscape row/column clamp, adds `HomePlacementSolver.reflowPlacementsToGrid` on grid changes + defensive render clamping, and persists `tabletLandscapeGrid` in JSON backups. Adds device-local atomic **Layout Profiles** (`LayoutProfileStore`, `filesDir/layout_profiles/profiles.json`) supporting multiple named profiles per orientation with Settings management and Home page quick-switching. No Room schema change (v8 preserved), no new permissions, and no `INTERNET`/location access.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **55,609,386 bytes**, SHA-256 `A33B3956B6E84D0D41800EB95A60CA9413A18B3BC257E190B40B50B648574C2C`.
- Verified: `testDebugUnitTest` (**80/80 tests across 22 suites, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed.
- Installed in place on Pixel 8 (`user 0`, `adb install --user 0 -r`, `Success`); verified `versionCode=50`, `versionName=0.9.31`, and `WRITE_SECURE_SETTINGS: granted=true` preserved. **Owner confirmed GPay compatibility (2026-12-24):** the Build 50 Accessibility/overlay shutdown change + one-time custom ADB script make BoringLauncher GPay compatible, provided users manually turn off Status Pill from Quick Settings. Remaining widget/tablet/profile checks pending.

### Changed files

- `PROJECT.md`
- `README.md`
- `app/build.gradle.kts`
- `app/src/main/java/com/susobhandash/boringlauncher/BoringApplication.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/MainActivity.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/core/model/DeviceProfile.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/core/model/HomePlacementSolver.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/core/model/LayoutProfileModels.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/core/model/ScreenLockPlanner.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/backup/LauncherBackupManager.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/backup/LayoutProfileStore.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/db/LauncherDao.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/preferences/LauncherPreferencesRepository.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/widgets/LauncherWidgetHost.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/workspace/LauncherWorkspaceRepository.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/system/BoringAccessibilityService.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/system/CameraPillTileService.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/home/HomeShellScreen.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/settings/LauncherSettingsSheet.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/settings/LayoutProfilesSection.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/settings/UtilitySettings.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/ClockWidgetFaces.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/HostedAppWidgetCard.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/WidgetActionSheet.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/WidgetStackCard.kt`
- `app/src/test/java/com/susobhandash/boringlauncher/core/model/Build50CoreTest.kt`
- `docs/NEXT-BUILD-CHECKLIST.md`
- `docs/PHASE-LOG.md`

## v0.9.32 Build 51 — Shelf Checklist, 5 new Built-In Widgets & Built-Ins on Shelf (2026-12-24)

Adds the **Shelf Checklist** card (`ShelfCardType.CHECKLIST`, up to 12 tasks persisted in DataStore `shelf_checklist` and JSON backup via `ShelfChecklistCodec`), enables supported **built-in widgets inside the Left Shelf (`-1` page)** alongside 3rd-party `AppWidgetHost` widgets, and adds **5 new built-in widgets** usable on Home, Widget Stacks, and Shelf (with zero Room migration — v8 preserved — and zero new manifest permissions):

- **Tap Counter** — generous empty tap area (`+1` per tap with animated bump & haptics), rename dialog, and dedicated **Reset** button.
- **Habit Tracker** — compact habit rows with explicit **green check** / **red uncheck** buttons, 7-day dot history, streak counter, and Manage dialog (up to 8 habits, 14-day bounded history).
- **Calendar** — reuses opt-in `READ_CALENDAR` permission with 3 selectable variants (**Month Grid**, **Horizontal Day Strip** with event dots, and **Current-Month Events List**).
- **Priority Contacts** — circular accented monogram avatars with star badges, Call (`ACTION_DIAL`) / SMS (`ACTION_SENDTO`) dialog, and Android system contact picker URI (no `READ_CONTACTS` permission).
- **Daily Quote** — 30 pre-seeded curated quotes/mantras across 5 categories, browse/select + custom quotes, and automatic daily rotation with **no manual "Next" button**.

Also updates `docs/ROADMAP.md` and `docs/NEXT-BUILD-CHECKLIST.md` with owner Phase 6 decisions (Notification dots & Biometric gate deferred; Notification Stack widget, swipe-up icon actions, and auto-undo snapshots discarded; Build 52 candidate: Nothing-inspired theme).

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **55,969,834 bytes**, SHA-256 `55A4177E9287B0C71C217F78ABDE3651CB20144D23F64EF9D2D765E230AB9FA0`.
- Verified: `testDebugUnitTest` (**81/81 app tests across 22 suites + 5/5 status-pill tests across 1 suite = 86/86, 0 failures, 0 skipped**, including `Build51WidgetModelsTest` 6/6), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed.
- Installed in place on Pixel 8 (`user 0`, `adb install --user 0 -r`, `Success`); verified `versionCode=51`, `versionName=0.9.32`, and `WRITE_SECURE_SETTINGS: granted=true` preserved (no `INTERNET` or location permissions). Owner device review pending.

### Changed files

- `PROJECT.md`
- `README.md`
- `app/build.gradle.kts`
- `app/src/main/java/com/susobhandash/boringlauncher/MainActivity.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/backup/LauncherBackupManager.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/db/LauncherEntities.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/preferences/LauncherPreferencesRepository.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/workspace/LauncherWorkspaceRepository.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/home/HomeShellScreen.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/shelf/LeftShelfPage.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/Build51WidgetModels.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/Build51Widgets.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/WidgetActionSheet.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/WidgetPickerSheet.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/WidgetStackCard.kt`
- `app/src/test/java/com/susobhandash/boringlauncher/ui/widgets/Build51WidgetModelsTest.kt`
- `docs/NEXT-BUILD-CHECKLIST.md`
- `docs/PHASE-LOG.md`
- `docs/ROADMAP.md`

## v0.9.33 Build 52 — Nothing Theme, Widget Fixes, Calendar Invites & Concentric Highlights (2026-12-24)

Adds the **Nothing-inspired theme (`SurfaceStyle.NOTHING`)** (matte monochrome dark `#050506`/`#111114` and warm-chalk light `#F2F1EE`/`#F7F6F2` palettes, crisp hairline borders, restrained **Nothing Red `#D71921`** accent, static `Modifier.nothingDotMatrix` card texture across built-in widgets, Left Shelf, and App Drawer, plus Settings preview swatch).

Fixes Build 51 follow-ups and visual alignment:
- **Habit Tracker:** vertically scrollable list so habits beyond widget height remain accessible.
- **Tap Counter:** dedicated label-free `1×1` extra-small layout with full-cell `+1` tap pad and compact top-end reset icon.
- **Calendar widget & invites:** tapping the selected date, preview strip, or month-events row opens system Calendar on that exact date (`CalendarContract` `time/<epochMs>`). Dropped `VISIBLE = 1` gate (widget + Shelf), padded query window `±1` day, expanded multi-day events across month days, skipped only canceled/declined entries, fell back to `"Busy"` for blank-title invites, raised instance cap `120` → `320`, and added `ON_RESUME` refresh.
- **Ringer, Quick Actions & Control Grid:** added `shapeOverride` and `solidActiveFill` to `QuickActionTile` so edge highlights match the outer pill/rounded widget curve with `10.dp` inner corners; **Ringer** now uses solid `primary`/`onPrimary` active fill matching **`Media | Ring`**.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **55,986,218 bytes**, SHA-256 `8B7B6D5F8D5F0FEDEC76D59A67D3D11492C04990095459F348CDE10536AC68DD`.
- Verified: `testDebugUnitTest` (**81/81 app tests across 22 suites + 5/5 status-pill tests = 86/86, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed.
- Installed in place on Pixel 8 (`user 0`, `adb install --user 0 -r`, `Success`); verified `versionCode=52`, `versionName=0.9.33`, `WRITE_SECURE_SETTINGS: granted=true`, and `READ_CALENDAR: granted=true`. **Owner marked all items through Build 52 tested (`2026-12-24`).**

### Changed files

- `PROJECT.md`
- `README.md`
- `app/build.gradle.kts`
- `app/src/main/java/com/susobhandash/boringlauncher/core/model/DeviceProfile.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/drawer/AppDrawerOverlay.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/settings/LauncherSettingsSheet.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/shelf/LeftShelfPage.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/theme/BoringSurfaceEffects.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/theme/BoringTheme.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/Build51Widgets.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/BuiltinWidgets.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/HomeControls.kt`
- `docs/NEXT-BUILD-CHECKLIST.md`
- `docs/PHASE-LOG.md`

## v0.9.34 Build 53 — Theme-Adaptive & Dot-Matrix Built-In Icon Styling (2026-12-24)

Adds automatic built-in icon styling (`BuiltinThemeIconStyle`: `DOT_MATRIX`, `MONOCHROME`, `NEON_OUTLINE`, `GLASS`, `STANDARD`) driven by the active `SurfaceStyle` whenever **no 3rd-party icon pack** is selected for Home or Drawer:

- **Nothing (`DOT_MATRIX`):** renders a crisp `15×15` circular dot-matrix glyph from `AdaptiveIconDrawable.monochrome` (with high-contrast luminance fallback) over matte `#111114` dark / `#ECEBE7` light backing, faint matrix dots, and a tiny Nothing Red (`#D71921`) corner dot.
- **Neon (`NEON_OUTLINE`):** deep `#080F18` obsidian tile with glowing accent-tinted glyph.
- **Frosted (`GLASS`):** subtle pearl/smoke gradient tile with contrast-paired glyph.
- **Minimalist (`MONOCHROME`)** and **Material / Fluid Expressive (`STANDARD`):** clean matte neutral or dynamic tonal containers.
- Adds **`matchIconsToTheme`** (default `true`, persisted in DataStore and JSON backup), cache-key isolation per `(style, bg, fg, accent)`, and a **Match icons to active theme** switch in **Settings → Icons & Shape**. Zero Room migration (v8 preserved) or new permissions.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,002,602 bytes**, SHA-256 `293083CC4B8048345926B27467B05A1203A18414F972472AFFFA9E1F6B44CB31`.
- Verified: `testDebugUnitTest` (**82/82 app tests across 22 suites + 5/5 status-pill tests = 87/87, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` passed.
- Installed in place on Pixel 8 (`user 0`, `adb install --user 0 -r`, `Success`); verified `versionCode=53`, `versionName=0.9.34`, `WRITE_SECURE_SETTINGS: granted=true`, and `READ_CALENDAR: granted=true`. Owner device review pending.

### Changed files

- `PROJECT.md`
- `README.md`
- `app/build.gradle.kts`
- `app/src/main/java/com/susobhandash/boringlauncher/MainActivity.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/apps/InstalledAppsRepository.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/backup/LauncherBackupManager.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/icons/IconPackManager.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/preferences/LauncherPreferencesRepository.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/home/HomeShellScreen.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/settings/LauncherSettingsSheet.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/theme/BoringTheme.kt`
- `app/src/test/java/com/susobhandash/boringlauncher/ui/widgets/Build51WidgetModelsTest.kt`
- `docs/NEXT-BUILD-CHECKLIST.md`
- `docs/PHASE-LOG.md`

## v0.9.35 Build 54 — Icon As-Is Fallback, Wavy Pill Progress & Muzei Pool Loading (2026-12-28)

Fixes two Build 53 follow-ups and expands Muzei/Backdrops wallpaper pool loading (zero Room schema changes — v8 preserved — and zero new permissions):

- **Theme-Adaptive Icons Fallback (`IconPackManager.kt`, `InstalledAppsRepository.kt`, `MonochromeMaskAnalyzer`):** Detects drawables without an explicit `AdaptiveIconDrawable.monochrome` layer whose foreground/legacy bitmap is an opaque box or empty, and renders the original un-tinted icon **as-is** across `DOT_MATRIX`, `NEON_OUTLINE`, `GLASS`, and `MONOCHROME` modes.
- **Status Pill Wavy Progress Bar (`CapsuleContent.kt`):** Replaces the flat bar in `ProgressStyleBar` with a traveling sine-wave progress track (preserving multi-color `segments`, milestone `points`, `startIcon`/`endIcon`, and `trackerIcon`), upgrades indeterminate mode to `LinearWavyProgressIndicator`, and snaps to a static flat track under **Reduced Effects**.
- **Muzei / Backdrops Full-Pool Loading (`WallpaperEngine.kt`, `LauncherSettingsSheet.kt`):** Raises `MAX_MUZEI_CANDIDATES` (`48` → `200`), sends Muzei's exported `TaskerActionReceiver` (`FIRE_SETTING`) local IPC broadcast on Muzei advance when `supports_next_artwork == 1`, prioritizes freshly pulled Backdrops artworks, and adds **`muzeiPoolCount`** + **"Load More from Muzei"** in **Settings → Wallpaper Engine**.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,035,370 bytes**, SHA-256 `ED97F7DD281EA66ADD4BA6F686FF82BB0786AE505AB40F9DE92575E6542072CA`.
- Verified: `testDebugUnitTest` (**83/83 app tests across 22 suites + 5/5 status-pill tests = 88/88, 0 failures, 0 skipped**), `:app:lintVitalRelease`, signed `:app:assembleRelease`, and `apksigner verify` (SHA-256 `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`) passed.
- Installed in place on connected Android tablet (`adb install -r`, `Success`, `versionCode=54`, `versionName=0.9.35`, `android.app.role.HOME=com.susobhandash.boringlauncher`) and Pixel 8 `user 0` (`adb install --user 0 -r`, `Success`, `WRITE_SECURE_SETTINGS: granted=true`, `READ_CALENDAR: granted=true`, `android.app.role.HOME=com.susobhandash.boringlauncher`). Owner device review pending.

### Changed files

- `PROJECT.md`
- `README.md`
- `app/build.gradle.kts`
- `app/src/main/java/com/susobhandash/boringlauncher/data/apps/InstalledAppsRepository.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/icons/IconPackManager.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/wallpaper/WallpaperEngine.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/settings/LauncherSettingsSheet.kt`
- `app/src/test/java/com/susobhandash/boringlauncher/ui/widgets/Build51WidgetModelsTest.kt`
- `docs/NEXT-BUILD-CHECKLIST.md`
- `docs/PHASE-LOG.md`
- `utility/status-pill/src/main/java/com/susobhandash/utilities/capsule/CapsuleContent.kt`

## v0.9.36 Build 55 — Tablet Landscape Drawer & Folders Layout Fix (2026-12-28)

Fixes oversized folder cards and phone-density fallbacks in tablet Landscape (`DeviceFormFactor.TABLET_LANDSCAPE`) across the App Drawer (zero Room schema changes — v8 preserved — and zero new permissions):

- **Tablet-Aware Width & Modifier Order (`AppDrawerOverlay.kt`):** Switches `AppDrawerOverlay` and `OpenedCategoryFolderOverlay` checks from `formFactor == DeviceFormFactor.TABLET` to `formFactor.isTablet` (fixing `1040.dp` max width and `28.dp` horizontal padding in tablet landscape), and places `.widthIn(max = ...)` before `.fillMaxWidth()` on `.fillMaxHeight()` columns so centering caps actually constrain wide windows.
- **Responsive Drawer & Folder Columns (`resolveDrawerAppColumns`, `resolveDrawerFolderColumns`):** Scales `A–Z`, `Categories`, `Search`, and opened folders to `8` columns in tablet landscape (`6` portrait, `4` phone), and computes folder columns responsively via `BoxWithConstraints` (`5` columns at `>= 900.dp` width / `4` at `>= 660.dp` in tablet landscape, `3` in phone landscape `>= 460.dp`, while preserving `3` in tablet portrait and `2` in phone portrait).

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,035,370 bytes**, SHA-256 `BDBA78DB4226243D70842DCC3C07F270CB9F5E6EEBD37E561F441B3A8C630702`.
- Verified: `testDebugUnitTest` (**84/84 app tests across 22 suites + 5/5 status-pill tests = 89/89, 0 failures, 0 skipped**), `:app:lintVitalRelease`, signed `:app:assembleRelease`, and `apksigner verify` (SHA-256 `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`) passed.
- Installed in place on connected Android tablet (`adb install -r`, `Success`, `versionCode=55`, `versionName=0.9.36`) and visually verified in both Landscape (5-column two-row fit) and Portrait (3-column layout preserved).

### Changed files

- `PROJECT.md`
- `README.md`
- `app/build.gradle.kts`
- `app/src/main/java/com/susobhandash/boringlauncher/ui/drawer/AppDrawerOverlay.kt`
- `app/src/test/java/com/susobhandash/boringlauncher/core/model/DeviceProfileTest.kt`
- `docs/NEXT-BUILD-CHECKLIST.md`
- `docs/PHASE-LOG.md`


## v0.9.37 Build 56 — Next Wallpaper Preview-to-Apply Sync Fix (2026-12-28)

Fixes a Build 54 regression where **Rotate Wallpaper Now** in Settings and the **Next Wallpaper** widget applied a newly pulled Muzei artwork instead of the artwork shown in the preview (zero Room schema changes — v8 preserved — and zero new permissions):

- **Preview-First Selection (`WallpaperEngine.kt`, `WallpaperPlanner.kt`):** Stops calling `requestAndAwaitNewMuzeiArtwork()` ahead of `applyNextWallpaper()` selection, tracks `lastPreviewCandidateUri` cleanly in unified preview refreshes, and promotes it via `WallpaperPlanner.prioritizeUri(...)` when present so the applied wallpaper matches Settings and widget previews even if Muzei's pool changes.
- **Post-Apply Top-Up & Index Re-Anchoring (`WallpaperPlanner.resolveIndexForUri`):** Tops up small Muzei pools (`< 20`) only *after* applying the previewed wallpaper, re-anchors `wallpaperLastIndex` in the sorted pool, and refreshes the next preview once without flicker.

- Signed APK: `app/build/outputs/apk/release/BoringLauncher.apk`, **56,035,370 bytes**, SHA-256 `A3FF0D123FF490995C329AC68CA72262A32DF829584817E89A113F2B5C89B194`.
- Verified: `testDebugUnitTest` (**86/86 app tests across 22 suites + 5/5 status-pill tests = 91/91, 0 failures, 0 skipped**), `:app:lintVitalRelease`, signed `:app:assembleRelease`, and `apksigner verify` passed.
- Installed in place on connected Android tablet (`adb install -r`, `Success`, `versionCode=56`, `versionName=0.9.37`), live-tested Next Wallpaper preview-to-apply match, tagged `v0.9.37-build56`, and **confirmed working by the owner (`2026-12-28`)**.

### Changed files

- `PROJECT.md`
- `README.md`
- `app/build.gradle.kts`
- `app/src/main/java/com/susobhandash/boringlauncher/data/wallpaper/WallpaperEngine.kt`
- `app/src/main/java/com/susobhandash/boringlauncher/data/wallpaper/WallpaperPlanner.kt`
- `app/src/test/java/com/susobhandash/boringlauncher/data/wallpaper/WallpaperPlannerTest.kt`
- `docs/NEXT-BUILD-CHECKLIST.md`
- `docs/PHASE-LOG.md`

## v0.9.38 Build 57 — Distinct Surface Aesthetic Icons & Nothing Theme Overhaul (2026-12-28)

- **Version:** `0.9.38` (`versionCode = 57`)
- **APK:** `app/build/outputs/apk/release/BoringLauncher.apk` (`56,241,134` bytes, SHA-256 `F9311D3A6542781087725D917FC74A3B97CC27FF037A88B5734AE8F39FF3A66D`)
- **Verified:** `testDebugUnitTest` (`89/89` app tests across `22` suites + `5/5` status-pill tests = `94/94`, 0 failures, 0 skipped), `:app:lintVitalRelease`, signed `:app:assembleRelease`. Installed in place on tablet `a1ecb572` (user `0`, superseded by Builds 58–60 due to runtime bitmap crashes).
- **Files changed:** `app/build.gradle.kts`, `app/src/main/assets/FONTS_OFL.txt`, `app/src/main/res/font/{doto_variable.ttf,space_grotesk_variable.ttf,space_mono_regular.ttf,space_mono_bold.ttf}`, `VisualCustomization.kt`, `IconPackManager.kt`, `AppIconTile.kt`, `BoringTheme.kt`, `BoringSurfaceEffects.kt`, `AestheticPreview.kt`, `ClockWidgetFaces.kt`, `BuiltinWidgets.kt`, `FolderTile.kt`, `HomeShellScreen.kt`, `LauncherSettingsSheet.kt`, `Build51WidgetModelsTest.kt`, `README.md`, `PROJECT.md`, `docs/PHASE-LOG.md`, `docs/NEXT-BUILD-CHECKLIST.md`.

## v0.9.39 Build 58 — Recycled-Bitmap Crash Fix (2026-12-28)

- **Version:** `0.9.39` (`versionCode = 58`)
- **APK:** `app/build/outputs/apk/release/BoringLauncher.apk` (`56,241,134` bytes, SHA-256 `8BB1991476A858C4AB77930730E8376CDC8BFDC1A69F8582577D850A882A9D05`)
- **Verified:** `testDebugUnitTest` (`89/89` app tests across `22` suites + `5/5` status-pill tests = `94/94`, 0 failures, 0 skipped), `:app:lintVitalRelease`, signed `:app:assembleRelease`, and in-place tablet install (`a1ecb572`, user `0`, `TotalTime: 397ms`, `PID_AFTER_4S=30868`, zero crashes on launch; superseded by Build 59 for drawer scroll bounds crash).
- **Files changed:** `app/build.gradle.kts`, `IconPackManager.kt`, `README.md`, `PROJECT.md`, `docs/PHASE-LOG.md`, `docs/NEXT-BUILD-CHECKLIST.md`.

## v0.9.40 Build 59 — Drawer Scroll `getPixels()` Bounds Fix (2026-12-28)

- **Version:** `0.9.40` (`versionCode = 59`)
- **APK:** `app/build/outputs/apk/release/BoringLauncher.apk` (`56,241,134` bytes, SHA-256 `ACF56E20EBDBB8134AABDFA1A6B4C82806D9E214A063D65034D41994AC9CDD03`)
- **Verified:** `testDebugUnitTest` (`89/89` app tests across `22` suites + `5/5` status-pill tests = `94/94`, 0 failures, 0 skipped), `:app:lintVitalRelease`, signed `:app:assembleRelease`, and in-place tablet install (`a1ecb572`, user `0`, `TotalTime: 452ms`, repeated full-height drawer scrolls at `2136×3200`, `PID_AFTER_FULL_SCROLL=32539`, zero crashes).
- **Files changed:** `app/build.gradle.kts`, `IconPackManager.kt`, `README.md`, `PROJECT.md`, `docs/PHASE-LOG.md`, `docs/NEXT-BUILD-CHECKLIST.md`.

## v0.9.41 Build 60 — Dynamic Wallpaper Icon Color Sync Fix (2026-12-28)

- **Version:** `0.9.41` (`versionCode = 60`)
- **APK:** `app/build/outputs/apk/release/BoringLauncher.apk` (`56,241,134` bytes, SHA-256 `79DE7E5A1F8680A0FFC24286694773B47779F3251CED24247539FBA89DA9EBAC`)
- **Verified:** `testDebugUnitTest` (`89/89` app tests across `22` suites + `5/5` status-pill tests = `94/94`, 0 failures, 0 skipped), `:app:lintVitalRelease`, signed `:app:assembleRelease`, and in-place tablet install (`a1ecb572`, user `0`, `Success`, `TotalTime: 686ms`, `PID_AFTER_3S=4672`, zero crashes in `com.susobhandash.boringlauncher`). Owner visual & wallpaper-rotation verification pending.
- **Files changed:** `app/build.gradle.kts`, `BoringTheme.kt`, `README.md`, `PROJECT.md`, `docs/PHASE-LOG.md`, `docs/NEXT-BUILD-CHECKLIST.md`.

## v0.9.42 Build 61 — Nothing Dark-Puck LED Icons, Expanded Doto Typography & Red Accents (2026-12-28)

- **Version:** `0.9.42` (`versionCode = 61`)
- **APK:** `app/build/outputs/apk/release/BoringLauncher.apk` (`56,241,134` bytes, SHA-256 `CB67766D7588639FF1CFEDC0C09FC48D7AE2DFD678BE9B08ED55748F01D1BBC5`)
- **Verified:** `testDebugUnitTest` (`89/89` app tests across `22` suites + `5/5` status-pill tests = `94/94`, 0 failures, 0 skipped), `:app:lintVitalRelease`, signed `:app:assembleRelease`, and in-place Pixel 8 install (`46271VDJH01202`, user `0`, `Success`, `TotalTime: 841ms`, `PIXEL8_PID_AFTER_SCROLL=21834`, zero crashes). **Owner confirmed working (`2026-12-28`):** Nothing `Doto` typography, dark-puck white/grey LED icon color contrast & `#D71921` accents, and Google Calendar events populating on Pixel 8.
- **Files changed:** `app/build.gradle.kts`, `IconPackManager.kt`, `AppIconTile.kt`, `BoringTheme.kt`, `BoringSurfaceEffects.kt`, `BuiltinWidgets.kt`, `HomeShellScreen.kt`, `README.md`, `PROJECT.md`, `docs/PHASE-LOG.md`, `docs/NEXT-BUILD-CHECKLIST.md`.

## BoringLink Phase 1 (`v0.1.1` / Build `2`) + BoringLauncher Companion Bridge (2026-12-29)

Introduces the **BoringLink** companion app (`:boring-link`, `com.susobhandash.boringlink`) and zero-permission shared contract (`:utility:link-contract`) inside the BoringLauncher repository while keeping **`BoringLauncher.apk` 100% offline with zero `INTERNET` or location permissions**:

- **Zero-Permission Shared Contract (`:utility:link-contract`):** `LinkContract`, `MiniJson`, `LinkModels` (`LinkEnvelope`, `PairingPayload`, symmetric 6-digit verification code), and `LinkNetworkPolicy` (`LAN_ONLY` default blocking non-private IPs & external DNS lookups vs. opt-in `LAN_AND_PRIVATE_VPN` allowing `100.64.0.0/10` Tailscale CGNAT and saved peer hosts).
- **Signature-Guarded Launcher Sync Bridge (`:app`):** Added `BoringLinkSyncProvider` (`ParcelFileDescriptor.createReliablePipe()` streaming JSON to avoid Binder limits, enforcing APK signing cert equality via `checkSignatures` and `BORING_LINK_PACKAGE`) + opt-in **Allow BoringLink sync** toggle in **Backup & Restore** (`LauncherPreferencesRepository`, `LauncherSettingsSheet`, `HomeShellScreen`, `MainActivity`).
- **BoringLink Companion App (`:boring-link`):**
  - ECDSA P-256 PKCS#12 identity (`LinkIdentityStore`) + mutual-pinned TLS 1.3 (`PinnedTlsFactory`, `LinkTlsServer`, `LinkTlsClient` with cancellable 4s raw-socket connect timeout)
  - `NsdManager` mDNS (`_boringlink._tcp.`) + `LocalAddressResolver` (excluding cellular `rmnet`/`clat` carrier NATs ahead of `wlan`/`tun`) + `LinkForegroundService`
  - QR code generator + CameraX/ZXing scanner + copy/paste fallback (`QrCodeHelper`, `PairingDialogs`), 3-step onboarding (`OnboardingScreen`), battery monitor (`BatteryMonitor`), `ShareToDeviceActivity` + scoped `MediaStore.Downloads` saver (`IncomingMediaSaver`), manual `Send Clipboard` Quick Settings tile (`ClipboardTileService` + focused `ClipboardDispatchActivity`), and `LauncherSyncClient` with apply-confirmation dialog.
- **Dual-APK CI & Documentation:** Updated `.github/workflows/release.yml` (enforcing zero `INTERNET`/location on `BoringLauncher.apk`, zero location on `BoringLink.apk`) and added `docs/boringlink/{README,SETUP,PERMISSIONS,BATTERY-OPTIMIZATION,SHIZUKU,PROTOCOL}.md`.
- **Signed Artifacts:**
  - `app/build/outputs/apk/release/BoringLauncher.apk` (`v0.9.42` / `code 61`, **56,306,774 bytes**, SHA-256 `0C34A790DBA93CA6D8A82D4E1801EAC92ECCAF6DC0F8CF170D784A8CA6FB5E62`, V2 signer `133fac6d...`, `INTERNET` absent).
  - `boring-link/build/outputs/apk/release/BoringLink.apk` (`v0.1.1` / `code 2`, **59,726,900 bytes**, SHA-256 `42259C940986F790F97DE49E359E333B360D089F996E1730722A9F4AEE965547`, matching V2 signer `133fac6d...`, location absent).
- **Verified:** `:app` (`89/89`), `:utility:status-pill` (`5/5`), `:utility:link-contract` (`5/5`) passed before `v0.1.1` boring-link-only patch; `:boring-link:testDebugUnitTest` (`4/4` across `3` suites), `:boring-link:lintVitalRelease`, and `:boring-link:assembleRelease` passed after `v0.1.1` edits. Installed on **Pixel 6a** (`user 0`, `Success`) and **Pixel 8** (`user 0`, `Success`); **owner confirmed pairing setup and clipboard sharing working** (remaining Phase 1 flows & tablet install pending owner verification).
- **Files changed:** `settings.gradle.kts`, `gradle/libs.versions.toml`, `.github/workflows/release.yml`, `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/src/main/java/.../{data/link/BoringLinkSyncProvider.kt, data/preferences/LauncherPreferencesRepository.kt, ui/settings/LauncherSettingsSheet.kt, ui/home/HomeShellScreen.kt, MainActivity.kt}`, `utility/link-contract/**`, `boring-link/**`, `docs/boringlink/**`, `docs/NEXT-BUILD-CHECKLIST.md`, `docs/PHASE-LOG.md`, `PROJECT.md`, `README.md`.

## BoringLink Phase 2 (`v0.2.0` / Build `3`) — Opt-In Notifications, DND & Call/SMS Forwarding (2026-12-29)

Adds opt-in Phase 2 cross-device integrations to `:utility:link-contract` and `:boring-link` (`v0.2.0` / `code 3`) while leaving **`BoringLauncher.apk` strictly offline and permission-free for `INTERNET`, SMS, Call Log, Contacts, and Location**:

- **Notification Mirroring, Dismiss & Inline Reply (`LinkNotificationListener.kt`, `LinkNotificationPolicy.kt`, `LinkNotificationHelper.kt`, `LinkForegroundService.kt`, `TransfersTab.kt`):** Separate opt-in **Send my notifications** / **Show notifications from paired devices** switches, loop & ongoing/group-summary suppression, searchable **Excluded Apps** picker, explicit `PendingIntent.getService` action/RemoteInput buttons, and live **Mirrored Notifications** section in **Activity**.
- **Do Not Disturb Sync (`DndSyncMonitor.kt`, `DevicesTab.kt`):** Opt-in `ACCESS_NOTIFICATION_POLICY` sync (`DND_STATE` / `DND_SET`) with a 2.5s echo-loop guard plus peer DND badge and toggle chip on peer cards.
- **Calls & SMS/OTP Forwarding (`CallAndSmsMonitor.kt`, `SettingsTab.kt`):** Opt-in `READ_PHONE_STATE` + `READ_CALL_LOG`, `RECEIVE_SMS`, and optional `READ_CONTACTS` display-name resolution; extracts OTP codes (`LinkNotificationPolicy.extractOtpCandidate`) with 1-tap `Copy OTP` actions on alerts and in **Activity**.
- **OEM Keep-Alive Helpers (`LinkNotificationHelper.openOemAutostartOrBatteryHelper`):** Direct Xiaomi HyperOS / OnePlus OxygenOS / Android unrestricted-battery navigation with graceful App Info fallback.
- **Signed Artifacts & Verification:**
  - `BoringLauncher.apk` (`v0.9.42` / `code 61`, `56,306,774` bytes, SHA-256 `DEB8E9865B0F54366F408A578BF8FBA3BA7BF25967954251FB3950B4658AC529`, `INTERNET` & Location absent).
  - `BoringLink.apk` (`v0.2.0` / `code 3`, `59,875,092` bytes, SHA-256 `0AE94CFE9AAA07E0F246B65974DBB6D7D54945F70C2F42E12FD7073EEEAD774F`, matching V2 signer `133fac6d...`, Location absent).
  - Full `testDebugUnitTest`: **108/108 passed** (`89` `:app` + `5` `:utility:status-pill` + `8` `:utility:link-contract` + `6` `:boring-link`), `:app:lintVitalRelease`, `:boring-link:lintVitalRelease`, and zero compiler warnings in `:boring-link` / `:utility:link-contract`.
  - Installed both `BoringLauncher` (`v0.9.42` / `code 61`) and `BoringLink` (`v0.2.0` / `code 3`) in place on **Pixel 6a** (`user 0`, `Success`) and **Pixel 8** (`user 0`, `Success`); Phase 2 live tests pending owner review.
- **Planned Next (Logged in `NEXT-BUILD-CHECKLIST.md` & `ROADMAP.md`):**
  - **Phase 3 (First Change + Optional Shizuku Mode):**
    1. **First change — Zero-disk-storage for SMS / OTP alerts (`SMS_ALERT`):** stop persisting incoming SMS/OTP entries to `boring_link_transfers.json` (keep alerts notification/RAM-only with 1-tap `Copy OTP`, and scrub any previously saved `TransferKind.SMS` records on load).
    2. **Optional Shizuku Mode:** opt-in automatic background clipboard sync (`EXTRA_IS_SENSITIVE` filter, app exclusions, graceful fallback to manual QS tile on reboot) and optional Shizuku permission helper.
  - **Post-Phase 3 Candidates:** remote media playback control across paired devices, tablet soak checks (OnePlus Pad Go & Xiaomi tablet), manual `workflow_dispatch` GitHub Actions APK pipeline verification/refinement (artifact-only & target selection for `BoringLink.apk` / `BoringLauncher.apk`, `KEYSTORE_*` secrets), and `LICENSE` + final GitHub Release publication.
- **Files changed:** `utility/link-contract/src/{main,test}/java/com/susobhandash/utilities/link/{LinkModels.kt, LinkNotificationPolicy.kt, LinkNotificationPolicyTest.kt}`, `boring-link/{build.gradle.kts, src/main/AndroidManifest.xml, src/main/res/values/strings.xml}`, `boring-link/src/main/java/com/susobhandash/boringlink/{core/model/LinkAppModels.kt, data/store/LinkPreferencesRepository.kt, data/features/DndSyncMonitor.kt, data/features/CallAndSmsMonitor.kt, data/features/LinkNotificationHelper.kt, data/BoringLinkManager.kt, service/LinkForegroundService.kt, service/LinkNotificationListener.kt, ui/devices/DevicesTab.kt, ui/transfers/TransfersTab.kt, ui/settings/SettingsTab.kt}`, `boring-link/src/test/java/com/susobhandash/boringlink/Phase2FeatureTest.kt`, `docs/boringlink/{README.md, PERMISSIONS.md, SETUP.md}`, `docs/NEXT-BUILD-CHECKLIST.md`, `docs/PHASE-LOG.md`, `docs/ROADMAP.md`, `PROJECT.md`.

## BoringWidgets v0.1.0 / code 1 · 2026-12-30
- Independent lab in boring-widgets/ plus settings.gradle.kts, .gitignore, README, PROJECT, checklist and feasibility matrix. No existing app or utility source changes.
- BoringWidgets-v0.1.0-build1-debug.apk, 33,775,483 bytes. SHA-256 1AACB96B2437387E1A6051373EB30A8DF400905727A2A10418316EE59615EC67. Android Debug V2 signer SHA-256 89efa1bb199fe5536bede2c0175b093909b85e125d21a936220119b3a26990b2.
- All three debug APKs assembled. Lab signature, offline manifest, 6 providers, arm64-v8a/armeabi-v7a/x86/x86_64 verified. Installed only the lab on Pixel 8 API 37. Placement and runtime checks owner-pending. No publication.

## BoringWidgets v0.2.0 / code 2 · 2026-12-30
- BoringWidgets-v0.2.0-build2-debug.apk, 33,623,297 bytes. SHA-256 EE624EBA366E73FD419471BC53049A20EB95E548390C87E6CAE509E58831A766. Android Debug V2 SHA-256 89efa1bb199fe5536bede2c0175b093909b85e125d21a936220119b3a26990b2.
- boring-widgets build, manifest, provider infrastructure, dashboard, Dial, Controls, Torch, Media, Stack and associated resources. Audit, checklist, README and PROJECT updated. All three debug assemblies passed. Offline universal APK updated Pixel 8 in place, code 2 confirmed. No runtime checks, grants or publication. Inline third-party stack experiment pending QA.

## BoringWidgets v0.3.0 / code 3 · 2026-12-30
- BoringWidgets-v0.3.0-build3-debug.apk, 34,089,781 bytes. SHA-256 874EFAB5EA19A6647E19D0CBE7540EB3287B1BCCCFDDAF28B6F7958C26F165EA. Android Debug V2 signer SHA-256 89efa1bb199fe5536bede2c0175b093909b85e125d21a936220119b3a26990b2.
- Changes under boring-widgets include Gradle metadata, manifest, WidgetStyle, VolumeWidgetModel, VolumeRenderer, NothingGrid, NothingPucks, PlayerRenderer, Dial, Controls, Media, editors, dashboard, fonts, OFL notice, layouts and drawables. Updated handoff, checklist and feasibility record.
- Three debug builds passed. Four ABIs (arm64-v8a, armeabi-v7a, x86 and x86_64), offline permissions, provider IDs and signer inspected. Pixel 8 updated from code 2 to 3. Visual and functional review reserved for owner. No release.

## BoringWidgets v0.4.0 / code 4 · 2026-12-30
- Updated widget styles, volume, grid, player, Swiss clock and stack renderers, layouts, drawables and dashboard hints. All 11 protected Insights hashes matched.
- Assembled all three debug modules offline. Verified six providers, four ABIs, no internet permission and the retained Android Debug v2 signer. Local .artifacts/BoringWidgets-v0.4.0-build4-debug.apk is 33,886,513 bytes. SHA-256 90F825BF3E38274967D096E7F354138DDEEA075ED26B611741FA08B290865B89.
- Matched installed Build 3 hash, installed only BoringWidgets in place on Pixel 8 and confirmed code 4. No app launch, permission grants or device QA. Owner review pending.

## BoringWidgets v0.5.0 / code 5 · 2026-12-30
- Updated Controls, ControlsActivity, NothingGrid, NothingPucks, NativeWidgets, VolumeRenderer, PlayerRenderer, stack host and activity, layouts, drawables, dashboard and version. All 11 protected Insights hashes unchanged.
- Three offline debug assemblies passed. Six widget providers, four ABIs, no internet permission, same v2 debug signer. .artifacts/BoringWidgets-v0.5.0-build5-debug.apk is 34,132,914 bytes. SHA-256 C8DCF8C489DBBF2FC51EF94ED765A20FE5FCB00A8C2E94DB4FBADC470ACF83D1.
- Verified installed Build 4 hash. Updated only BoringWidgets on Pixel 8 in place and confirmed version code 5. No permission changes or device tests. Owner QA pending.

## BoringWidgets v0.6.0 / code 6 · 2026-12-30
- AppearanceActivity, WidgetStyle, ClockArt, NativeWidgets, MainActivity, provider layouts, metadata, renderers and stack sizing updated in the isolated lab. All 11 protected Insights hashes matched.
- Offline debug assemblies passed for all three modules. APK inspection confirmed six providers, five configurable entries, four ABIs, no internet permission and the retained Android Debug v2 signer. .artifacts/BoringWidgets-v0.6.0-build6-debug.apk is 34,035,666 bytes. SHA-256 D8FFC34A4D39C724702E64DB75E573A09251D563FDC2E922FFE52F186611293B.
- Matched Build 5 hash and installed only BoringWidgets in place. Pixel 8 confirmed code 6. No launcher change, grants, launch, runtime tests or publication. Owner QA and cross-launcher acceptance pending.

## BoringWidgets v0.7.0 / code 7 · 2026-12-30
- Updated MainActivity, Gallery, AppearanceActivity, EditorText, clock art, styles, daily providers, calendar, layouts and metadata. Verified all 11 protected Insights hashes unchanged.
- All three offline debug assemblies succeeded. Twelve providers, eleven configurable entries, same Android Debug v2 signer, four ABIs, no internet permission. READ_CALENDAR is the only added permission. Local .artifacts/BoringWidgets-v0.7.0-build7-debug.apk is 34,158,467 bytes. SHA-256 3A0373039F857FFFC117FFF2BF6646E8243A85F9BB6D078EB9BAE0D2DFB428BD.
- Verified installed Build 6 hash, then installed BoringWidgets only. Pixel 8 confirmed code 7. No application launch, grants, Home change, runtime QA or publication.

## BoringWidgets transition to Gemini · 2026-12-30
Documentation only. Build 7 remains the installed version. Recorded five unresolved QA areas and linked the original launcher implementations in the [Gemini handoff](BORING_WIDGETS_GEMINI_HANDOFF.md). No source, device or Git history changes.

## BoringWidgets v0.8.0 / code 8 · 2026-12-31
- Rebuilt `boring-widgets` (`versionCode = 8`, `versionName = "0.8.0"`) around `BoringLauncher` widget parity and a self-contained 6-theme engine (`Nothing`, `Minimalist`, `Material`, `Fluid`, `Frosted`, `Neon` with `System Auto` / `Dark` / `Light` polarity and `WidgetThemeDefaults`) plus Jetpack Compose Material 3 UI (`Doto`, `Space Grotesk`, `Space Mono`).
- Files changed (`boring-widgets`):
  - Gradle & manifest: `boring-widgets/build.gradle.kts`, `boring-widgets/src/main/AndroidManifest.xml`, removed unused `Gallery.kt` and `EditorText.kt`.
  - Themes & Compose screens: `WidgetStyle.kt`, `WidgetComposeTheme.kt`, `MainActivity.kt`, `AppearanceActivity.kt`, `HabitManagerActivity.kt`, `ChecklistEditorActivity.kt`, `CalendarPermissionActivity.kt`, plus `ClockArt.kt`, `VolumeRenderer.kt`, `NothingPucks.kt`, `Stack.kt` updated from `.spec.light` to `.isLight`.
  - Models, providers & tests: `WidgetModels.kt`, `DailyWidgets.kt`, `CalendarProvider.kt`, `PlayerModel.kt`, `PlayerRenderer.kt`, `Media.kt`, `MediaPickerActivity.kt`, `WidgetUpdates.kt`, and `boring-widgets/src/test/java/com/susobhandash/boringwidgets/WidgetModelsTest.kt`.
  - Resources: `res/xml/{day_calendar,day_checklist,day_counter,day_habit,media}.xml`, `res/drawable/{skin_material,skin_fluid,skin_frosted,skin_neon,pill_badge,circle_badge}.xml`, and `res/layout/{day_habit,day_habit_row,day_checklist,day_checklist_row,day_calendar,day_calendar_event_row,day_counter,day_counter_compact,day_quote,day_time_3,media_player_timing}.xml`.
- Verified status:
  - `.\gradlew.bat --offline --max-workers=3 --console=plain :boring-widgets:testDebugUnitTest :boring-widgets:assembleDebug :app:assembleDebug :boring-link:assembleDebug` succeeded in 13s (174 tasks; 1 deprecation warning on Material3 `Slider` in `AppearanceActivity.kt:593`).
  - `WidgetModelsTest`: 7 tests, 0 skipped, 0 failures, 0 errors.
  - Protected Usage Insights integrity check against `.artifacts/insights-before7.csv`: 11 files, 0 mismatches.
  - Archived `.artifacts/BoringWidgets-v0.8.0-build8-debug.apk`: `67,446,270` bytes, SHA-256 `16489BD34E15A844F3DEA70C45016B60FAF8D1B3B2AECD820B158492C705CB34`, `aapt2`/`apksigner` verified `com.susobhandash.boringwidgets`, `versionCode='8'`, `versionName='0.8.0'`, `compileSdkVersion='37'`, 12 providers, 4 ABIs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), zero network/location permissions, V2 debug signer `89efa1bb199fe5536bede2c0175b093909b85e125d21a936220119b3a26990b2`.
- Verified pre-install Build 7 (`versionCode=7`, V2 signer `89EFA1BB199FE5536BEDE2C0175B093909B85E125D21A936220119B3A26990B2`) and APK SHA-256 on Pixel 8, then installed `BoringWidgets` only in place (`adb install --user 0 -r`). Post-install `dumpsys package com.susobhandash.boringwidgets` confirmed `versionCode=8`, `versionName=0.8.0`, matching V2 signer, `firstInstallTime=2026-12-30 12:54:19`, `lastUpdateTime=2026-12-31 00:04:29`, and `READ_CALENDAR: granted=false`. No app launch, ADB grants, Home change, `:app` (`Placement P0`) edits, `BoringLauncher` `main` edits, runtime QA, or publication.

## BoringWidgets v0.9.0 / code 9 · 2026-12-31
- Rebuilt `:boring-widgets` (`versionCode = 9`, `versionName = "0.9.0"`) to resolve all Pixel 8 Build 8 QA findings and deepen visual/typography parity with `BoringLauncher`.
- Root causes fixed & files changed:
  - Fixed `InflateException: Class not allowed to be inflated android.view.View` on Pixel 8 in `day_checklist.xml`, `day_habit.xml`, and `day_quote.xml`; added direct Compose `QuoteLibraryActivity` (`AndroidManifest.xml`), immediate widget updates in `HabitManagerActivity.kt`, `ChecklistEditorActivity.kt`, `CalendarPermissionActivity.kt`, and `AppearanceActivity.kt`, plus BoringLauncher pin-confirm detection in `MainActivity.kt`.
  - Fixed Calendar in `CalendarProvider.kt` and `day_calendar.xml`: unlocked `DAY_STRIP` without requiring `READ_CALENDAR` first, changed `pill_badge.xml` and `circle_badge.xml` from `#24FFFFFF` (which muted tints to 14% alpha) to opaque `#FFFFFFFF` + added `cal_selected_outline.xml`, added `day_calendar_event_row.xml` accent bar, and added `cal_bottom_card` for selected-date events under `MONTH_GRID`.
  - Fixed `Spotify` vs `SpotiQ Ten` in `Media.kt` (`selectedMediaController` filters `state=null`/`STATE_NONE` background sessions and retains linked player identity unless genuine playback is active) and rebuilt `MediaPickerActivity.kt` in Jetpack Compose with app icons.
  - Enabled inline Home rendering by default for Stack (`HostedStack.kt` one-time migration + `StackActivity.kt` `complete`), and rebuilt `StackActivity.kt` in Jetpack Compose (`BoringWidgetsTheme`) with `HorizontalPager`, theme switcher, and searchable app-grouped `StackWidgetPickerSheet` showing visual widget previews.
  - Added BoringLauncher fonts (`poppins_regular.ttf`, `poppins_medium.ttf`, `poppins_semibold.ttf`, `poppins_bold.ttf`, `montserrat_variable.ttf`, `space_mono_bold.ttf`), updated `WidgetStyle.kt`, `WidgetComposeTheme.kt`, `skin_nothing.xml`, `skin_minimalist_card.xml`, `skin_border_*.xml`, `day_counter*.xml`, `day_time_*.xml`, `media_card_*.xml`, `media_player_timing.xml`, `media_player_open.xml`, and `stack_home_chrome.xml`.
  - Bumped `boring-widgets/build.gradle.kts` to `versionCode = 9`, `versionName = "0.9.0"`.
- Verified status:
  - `.\gradlew.bat --offline --max-workers=3 --console=plain :boring-widgets:testDebugUnitTest :boring-widgets:assembleDebug :app:assembleDebug :boring-link:assembleDebug` succeeded in 33s (`174` tasks; Material3 deprecation warnings on `AppearanceActivity.kt:613` and `StackActivity.kt:854`).
  - `WidgetModelsTest`: `7` tests, `0` skipped, `0` failures, `0` errors.
  - Protected Usage Insights integrity check against `.artifacts/insights-before7.csv`: `11` files, `0` mismatches.
  - Archived `.artifacts/BoringWidgets-v0.9.0-build9-debug.apk`: `67,418,878` bytes, SHA-256 `500C0AE0D9F9E207CFF6D733295B0EEE46A228D7D37F05E2C42CA6E5072F9D6A`, `aapt2`/`apksigner` verified `com.susobhandash.boringwidgets`, `versionCode='9'`, `versionName='0.9.0'`, `compileSdkVersion='37'`, `4` ABIs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), zero network/location permissions, V2 debug signer `89efa1bb199fe5536bede2c0175b093909b85e125d21a936220119b3a26990b2`.
- Verified pre-install Build 8 (`versionCode=8`, V2 signer `89EFA1BB199FE5536BEDE2C0175B093909B85E125D21A936220119B3A26990B2`) and Build 9 APK SHA-256 on Pixel 8, then installed `BoringWidgets` only in place (`adb install --user 0 -r`). Post-install `dumpsys package com.susobhandash.boringwidgets` confirmed `versionCode=9`, `versionName=0.9.0`, matching V2 signer, `firstInstallTime=2026-12-30 12:54:19`, `lastUpdateTime=2026-12-31 00:33:53`, and preserved `READ_CALENDAR: granted=true`. No app launch, ADB permission grants, Home change, `:app` (`Placement P0`) edits, `BoringLauncher` `main` edits, runtime QA, or publication.

## BoringWidgets v0.10.0 / code 10 · 2026-12-31
- Rebuilt `:boring-widgets` (`versionCode = 10`, `versionName = "0.10.0"`) as a 100% standalone, cross-launcher polish release addressing Pixel 8 Build 9 visual/QA feedback without referencing or altering `BoringLauncher` (`:app`) or `:boring-link`.
- Root causes fixed & files changed:
  - **Cross-launcher real typography (`WidgetFontEngine.kt`, `WidgetStyle.kt`, `ClockArt.kt`, `NativeWidgets.kt`, `PlayerRenderer.kt`, `VolumeRenderer.kt`, `NothingGrid.kt`, `DailyWidgets.kt`, `CalendarProvider.kt`, `HostedStack.kt`, and `res/layout/{dial_nothing_*,media_card_*,media_player_open,grid_*,day_*,stack_missing}.xml`):** Android `RemoteViews` inflated inside another launcher's `AppWidgetHostView` falls back to system Roboto for custom `@font/*.ttf` XML attributes. Added standalone `WidgetFontEngine` (`Font.Builder` + `Typeface.CustomFallbackBuilder` + density-tagged bitmap rendering) across widgets so `Doto` (`wght 850`, `ROND 100`), `Poppins`, `Montserrat`, `Space Grotesk`, and `Space Mono` render reliably on any launcher, while keeping live `TextClock` widgets (`DigitalProvider`, `swiss_date`) on OS-native `TypefaceSpan` system font families (`systemClockFontFamily()`).
  - **True Frosted glass & 6-theme card engine (`WidgetSurfaceRenderer.kt`, `WidgetStyle.kt`, `skin_frosted.xml`, `skin_border_frosted.xml`):** Replaced Build 9's heavy `opacity = 78` navy slab and uniform bright `#5CFFFFFF` 1dp wireframe outline with `WidgetSurfaceRenderer` (`DEFAULT_FROSTED_OPACITY = 34`, permission-free `WallpaperManager.getWallpaperColors(FLAG_SYSTEM)` ambient tint diffusion, `48×48` micro-grain `BitmapShader`, diagonal sheen, `0.9dp` soft specular gradient rim, and one-time `frosted_v10_calibrated` migration from legacy `78` to `34`). Removed mismatched wireframe borders across Volume, Controls, Player, Clocks, Calendar, Checklist, Habits, Quote, Counter, and Stack.
  - **Calendar Day Strip buttons & 3-tab selector (`CalendarProvider.kt`, `day_calendar.xml`, `day_calendar_event_row.xml`):** Added explicit `Grid` | `Strip` | `Agenda` mode selector tabs (`cal_tab_grid`, `cal_tab_strip`, `cal_tab_agenda`) and `‹` / `›` week navigation buttons (`cal_strip_prev`, `cal_strip_next`, `cal_strip_week_label`) in Day Strip view so horizontal paging in launchers never blocks week switching.
  - **Compact Habits & standalone Compose polish (`day_habit.xml`, `day_habit_row.xml`, `DailyWidgets.kt`, `WidgetComposeTheme.kt`, `AppearanceActivity.kt`, `MainActivity.kt`, `WidgetModelsTest.kt`, `boring-widgets/build.gradle.kts`):** Compacted Habit rows (`habit_summary_img` + `27dp` check/cross controls) so 3+ habits fit without clipping; added live `Aa` font preview chips, Dark/Warm/Light preview backdrop switcher, quick-action pills on My Widgets cards, descriptive subtitles in Discover, and bumped to `versionCode = 10`, `versionName = "0.10.0"`.
- Verified status:
  - `.\gradlew.bat --offline --max-workers=3 --console=plain :boring-widgets:testDebugUnitTest :boring-widgets:assembleDebug :app:assembleDebug :boring-link:assembleDebug` succeeded in `30s` (`174` tasks; Material3 `Slider` deprecation warning at `AppearanceActivity.kt:665`).
  - `WidgetModelsTest`: `10` tests, `0` skipped, `0` failures, `0` errors (`frostedVeilAlpha_mapsDefaultAndBoundsAcrossPolarities`, `legacyFrostedCalibration_migratesAuto78OnceAndPreservesCustomValues`, `appearanceAndCalendarVariant_roundTripBuild10DefaultsAndStripVariant` added).
  - Protected Usage Insights integrity check against `.artifacts/insights-before7.csv`: `11` files, `0` mismatches.
  - Archived `.artifacts/BoringWidgets-v0.10.0-build10-debug.apk`: `67,475,538` bytes, SHA-256 `79055B5204B89DBFD0B3064E79EB7A42D9629B2DF82114A6EAEFBB97F4F55837`, `aapt2`/`apksigner` verified `com.susobhandash.boringwidgets`, `versionCode='10'`, `versionName='0.10.0'`, `compileSdkVersion='37'`, `targetSdkVersion='36'`, zero `INTERNET`/location/storage permissions, V2 debug signer `89efa1bb199fe5536bede2c0175b093909b85e125d21a936220119b3a26990b2`.
- Installed `.artifacts/BoringWidgets-v0.10.0-build10-debug.apk` in place on Pixel 8 (`adb install --user 0 -r`). Post-install `dumpsys package com.susobhandash.boringwidgets` confirmed `versionCode=10`, `versionName=0.10.0`, and preserved `READ_CALENDAR: granted=true`; `logcat` showed zero inflation/runtime exceptions across widget updates; and Pixel 8 Home Page 5–7 screenshots verified real rendered `Doto`/`Space Grotesk` fonts, translucent Frosted glass cards with gradient rims, Calendar `Grid`/`Strip`/`Agenda` header + `‹ ›` buttons, and unclipped 3-row Habits. Owner interactive tap/cross-launcher QA pending; `:app`, `:boring-link`, and the sibling `BoringLauncher` `main` worktree left untouched.

## BoringWidgets v0.11.0 / code 11 · 2026-12-31
- Rebuilt standalone `:boring-widgets` (`versionCode = 11`, `versionName = "0.11.0"`) for Xiaomi Pad 7 / cross-launcher testing (MIUI/HyperOS Home, Smart Launcher, etc.) without modifying `:app`, `:boring-link`, or the sibling `BoringLauncher` `main` worktree.
- Root causes fixed & files changed:
  - **Unified high-contrast `Frosted` style (`WidgetSurfaceRenderer.kt`, `WidgetStyle.kt`, `WidgetComposeTheme.kt`, `AppearanceActivity.kt`, `MainActivity.kt`):** Removed `Frosted` light/dark polarity switching (`isLight = false` on `Look.Frosted`) and removed noise grain so System Light Mode no longer turns widgets into washed-out milky grey fog over dark wallpapers. Lowered `DEFAULT_FROSTED_OPACITY` to `18` (`frostedVeilAlpha(18) = 47`), added one-time `frosted_v11_calibrated` migration from legacy `34`/`78`, paired with crisp `#FFFFFFFF` / `#FFE4ECF7` ink, dark-smoked `badgeContainer` (`0x660B1018`) & `rowContainer` (`0x420A0F17`) pills, and specular diagonal glass rims.
  - **Add Widget picker previews (`res/drawable-nodpi/preview_*.png`, `res/layout/preview_*.xml`, 11 non-Insights `res/xml/*.xml`, `DigitalTickReceiver.kt`, `WidgetUpdates.kt`, `MainActivity.kt`):** Added `android:previewLayout` + `android:previewImage` across all 11 non-Insights provider XMLs and registered dynamic `AppWidgetManager.setWidgetPreview(...)` on API 35+ for `InsightsProvider` while keeping protected `insights.xml` byte-for-byte intact.
  - **Sub-`2×2` resizing (`res/xml/*.xml`, `dial_volume_{bar,mini}.xml`, `media_card_{bar,mini}.xml`, `VolumeRenderer.kt`, `NothingGrid.kt`, `PlayerRenderer.kt`, `NativeWidgets.kt`, `CalendarProvider.kt`, `DailyWidgets.kt`, `HostedStack.kt`):** Lowered `minResizeWidth`/`minResizeHeight` (`48dp`–`96dp`) across non-Insights providers and added `1×1` & `2×1` variants (mini/bar Volume, 2–3 puck Controls strip, mini/bar Media card, compact Clock/Digital/Quote, 1-row Calendar Strip, and `48×36dp` `stackPageOptions` floor).
  - **BoringLauncher Analog & Digital clock face parity (`ClockArt.kt`, `DigitalClockRenderer.kt`, `DailyWidgets.kt`, `WidgetStyle.kt`, `AppearanceActivity.kt`):** Expanded Analog faces to all **16** BoringLauncher dials/hands (`Pure Dot`, `Glyph Dial`, `Jelly Bloom`, `Eclipse Dial`, `Disco Gold`, `Bold Dial`, `Orbit Pop`, `Memphis Pop`, `Cushion Chrono`, `Chrono Rings`, `Skeleton Pulse`, `Radar Sweep`, etc.) and added `DigitalClockRenderer` + live `ACTION_TIME_TICK`/`SCREEN_ON`/`USER_PRESENT` + `SCHEDULE_EXACT_ALARM` (`DigitalTickReceiver.kt`, `Media.kt`, `AndroidManifest.xml`) rendering all **11** BoringLauncher Digital faces (`Soft Digits`, `Big Stack`, `Split Bar`, `NDot Matrix` in `Doto`, `Retro 7-Seg`, `Pop Sticker`, `Cyber HUD`, `Dayline`, `Bold Day`, `Bubble Time`, `Handwritten`) with visual pickers in `AppearanceActivity` and OS `<TextClock>` fallback if live ticks are ungranted.
  - **Music open & duration fixes (`Media.kt`, `MediaPickerActivity.kt`, `WidgetModels.kt`):** Directly targeted the player launch `Intent` (`FLAG_ACTIVITY_NEW_TASK`) in `MediaProvider` + BAL `ActivityOptions` fallback in `MediaPickerActivity`, and rejected invalid `> 12h` livestream sentinel durations (`MediaProgressCalculator.MAX_REASONABLE_DURATION_MS`, eliminating `666:59:59` on YouTube Music radio).
  - **Tests & Gradle (`WidgetModelsTest.kt`, `boring-widgets/build.gradle.kts`):** Bumped to `versionCode = 11`, `versionName = "0.11.0"`, and updated/added unit tests (`frostedVeilAlpha`, `calibrateLegacyFrostedIfNeeded`, 16 analog + 11 digital count, sentinel duration rejection).
- Verified status:
  - `.\gradlew.bat --offline --max-workers=3 --console=plain :boring-widgets:testDebugUnitTest :boring-widgets:assembleDebug :app:assembleDebug :boring-link:assembleDebug` succeeded in `1m 2s` (`174` tasks; Material3 `Slider` deprecation warning at `AppearanceActivity.kt:749`).
  - `WidgetModelsTest`: `11` tests, `0` skipped, `0` failures, `0` errors.
  - Protected Usage Insights integrity check against `.artifacts/insights-before7.csv`: `11` files, `0` mismatches.
  - Archived `.artifacts/BoringWidgets-v0.11.0-build11-debug.apk`: `67,906,110` bytes, SHA-256 `1BE1BC6034C5BDCE87A19687E27C738451AC67AE651E6E0BECF8412A86EDB8E0`, `aapt2`/`apksigner` verified `com.susobhandash.boringwidgets`, `versionCode='11'`, `versionName='0.11.0'`, `compileSdkVersion='37'`, `targetSdkVersion='36'`, zero `INTERNET`/location/storage permissions, V2 debug signer `89efa1bb199fe5536bede2c0175b093909b85e125d21a936220119b3a26990b2`.
- Installed `.artifacts/BoringWidgets-v0.11.0-build11-debug.apk` in place on Xiaomi Pad 7 (`adb install --user 0 -r`). Post-install `dumpsys package com.susobhandash.boringwidgets` confirmed `versionCode=11`, `versionName=0.11.0`, `lastUpdateTime=2026-12-31 12:02:20`, and preserved `READ_CALENDAR: granted=true`; `logcat` showed zero inflation/runtime exceptions; and Xiaomi Pad 7 Home Screen screenshots confirmed unified `18%` Frosted glass with crisp white ink, genuine `Doto` `NDot Matrix` digital clock, `Jelly Bloom` / `Orbit Pop` analog faces, clean media duration, and Stack hosting a 3rd-party Google widget. Owner manual QA across MIUI Home & Smart Launcher (picker previews, `< 2×2` resize, Music tap, clock faces) pending.
- Added on-demand GitHub Actions workflow `.github/workflows/boring-widgets-release.yml` (`BoringWidgets On-Demand Release Build`, `workflow_dispatch`) plus `ANDROID_KEY_ALIAS` / `ANDROID_KEY_PASSWORD` signing env parity in `boring-widgets/build.gradle.kts`, and updated `.github/workflows/release.yml` (`target_app` selector across `all`, `boringlauncher`, `boringwidgets`, `boringlink` with artifact-only manual default) ahead of merging `experiment/standalone-widgets` into `main` alongside `:app` (`BoringLauncher`) and `:boring-link` (`BoringLink`). Updated `docs/BUILDING.md`, `README.md`, `PROJECT.md`, `docs/NEXT-BUILD-CHECKLIST.md`, and `docs/PHASE-LOG.md`.

## BoringWidgets v0.12.0 / code 12 · 2026-12-31
- Expanded standalone `:boring-widgets` (`versionCode = 12`, `versionName = "0.12.0"`) from 12 to **17 providers** plus genuine quick toggles on `main`:
  - **Control Grid quick toggles (`Controls.kt`, `NothingPucks.kt`, `NothingGrid.kt`, `ControlsActivity.kt`, `WidgetUpdates.kt`, `AndroidManifest.xml`):** Added 1-tap `RING`, `VIBRATE`, `SILENT`, and `DND` quick toggles (`ACCESS_NOTIFICATION_POLICY` optional with guided permission action when needed; excluded Lock and Wi-Fi/Bluetooth settings-page shortcuts as requested).
  - **Photo Slider (`PhotoSlider.kt`, `widget_photo_slider.xml`, `xml/photo_slider.xml`):** Local SAF photo folder (`OpenDocumentTree`), rounded widget photo rendering with `prev`/`view`/`next` tap zones, fullscreen `HorizontalPager` viewer (`PhotoViewerActivity`), `Crop`/`Fit` switch, and optional `WorkManager` auto-cycle (`PhotoCycleWorker`, `15m`/`30m`/`1h`/`Daily`).
  - **Link Notes & Quick Notes (`LinkNotes.kt`, `widget_link_notes{,_row}.xml`, `xml/link_notes.xml`):** Android `ACTION_SEND` (`text/plain`) `ShareLinkActivity`, Compose editor (`LinkNotesActivity`), scrollable home rows + BAL-safe `LinkNotesActionActivity` opening URLs or editing notes directly plus one-tap `Copy`.
  - **Screen-Time Budget (`ScreenTime.kt`, `widget_screen_time{,_row}.xml`, `xml/screen_time.xml`, `AppearanceActivity.kt`):** Today's foreground usage vs. configurable daily budget (`30m`–`12h`) bar + status + top apps, using `UsageHistory` and direct `UsageStatsManager` fallback when Usage Access is granted.
  - **Priority Contacts (`Contacts.kt`, `widget_contacts{,_row}.xml`, `xml/contacts.xml`):** Up to 6 contacts (SAF `ACTION_PICK` or manual entry) with direct `Dial`/`Call` (`CALL_PHONE` optional toggle defaulting safely to `ACTION_DIAL`), `SMS`, and `Email` actions directly from each widget row.
  - **Coffee Tracker (`CoffeeTracker.kt`, `widget_coffee{,_card_h,_card_v,_row_container}.xml`, `xml/coffee.xml`):** Single text field setup for people or coffee types, wide side-by-side / tall stacked card layout, independent per-card counters + last tap time + multi-step `Undo`, and brief (`~2.8s`) custom Canvas `TeddyCoffeeArt` celebration sticker on the tapped card.
  - **Dashboard, Previews, Manifest, Gradle & Tests (`WidgetModels.kt`, `LabProvider.kt`, `AppearanceActivity.kt`, `MainActivity.kt`, `WidgetModelsTest.kt`, `boring-widgets/build.gradle.kts`):** Generated 5 matching Add-Widget preview PNGs & RemoteViews preview layouts, wired all 5 new widgets into Discover / My Widgets / Settings, bumped `versionCode = 12` / `versionName = "0.12.0"`, and added `WidgetModelsTest` coverage.
- Verified status:
  - `.\gradlew.bat --offline --max-workers=3 --console=plain :boring-widgets:testDebugUnitTest :boring-widgets:lintVitalRelease :boring-widgets:assembleDebug :boring-widgets:assembleRelease :app:assembleDebug :boring-link:assembleDebug` succeeded in `3m 14s` (`257` tasks).
  - `WidgetModelsTest`: `13` tests, `0` skipped, `0` failures, `0` errors.
  - Protected Usage Insights integrity check against `.artifacts/insights-before7.csv`: `11` files, `0` normalized text mismatches.
  - Archived `.artifacts/BoringWidgets-v0.12.0-build12-debug.apk` (`68,531,543` bytes, SHA-256 `EEC970B748968461906EABF280AA1B3FB5FAC697244C898C74AB4B254087B073`) and `.artifacts/BoringWidgets-v0.12.0-build12-release.apk` (`50,633,932` bytes, SHA-256 `55C96215BDEE989CF53BF1629006A57714F8E5C3993656B317F17E116F7BB161`); `aapt2` verified `17` widget receivers and zero `INTERNET`/location permissions.
  - Installed `.artifacts/BoringWidgets-v0.12.0-build12-debug.apk` in place on Xiaomi Pad 7 (`adb install --user 0 -r`, `Success`, `versionCode=12`, `versionName=0.12.0`, `lastUpdateTime=2026-12-31 14:12:23`, `READ_CALENDAR: granted=true`, `ACCESS_NOTIFICATION_POLICY: granted=true`, `CALL_PHONE: granted=false`, matching V2 debug signer `89efa1bb...`, zero `boringwidgets` errors in `logcat`). Owner runtime QA across Xiaomi Pad 7 launchers pending.

## BoringWidgets v0.13.0 / code 13 · 2026-12-31
- Rebuilt `:boring-widgets` (`versionCode = 13`, `versionName = "0.13.0"`) to resolve Xiaomi Pad 7 Build 12 QA issues (`Coffee Tracker` failing to load in HyperOS Home and `Screen Budget` top-app names rendering oversized):
  - **Coffee Tracker (`CoffeeTracker.kt`, `res/layout/widget_coffee.xml`):** Removed `RemoteViews.setInt(R.id.coffee_cards_host, "setOrientation", ...)` (which threw `RemoteViews$ActionException: view ... can't use method with RemoteViews: setOrientation(int)` inside `AppWidgetHostView`) and replaced `coffee_cards_host` with static horizontal (`coffee_cards_h`) and vertical (`coffee_cards_v`) `LinearLayout` containers inside `coffee_cards_box`, toggling visibility instead of reflection. Hid inactive Undo buttons with `View.GONE` without passing null `PendingIntent`s.
  - **Weighted bitmap text sizing (`res/layout/widget_screen_time_row.xml`, `res/layout/widget_coffee_card_h.xml`, `ScreenTime.kt`):** Moved `layout_width="0dp"` + `layout_weight="1"` off `<ImageView>` (`st_app_name`, `coffee_card_label`, `coffee_card_count`) onto enclosing `<LinearLayout>` wrappers so `adjustViewBounds="true"` never scales short label bitmaps proportionally to fill row width. Added body tap on `st_content` in `ScreenTime.kt` to open Screen Budget goal & theme settings.
  - **Gradle & Docs (`boring-widgets/build.gradle.kts`, `README.md`, `PROJECT.md`, `docs/NEXT-BUILD-CHECKLIST.md`, `docs/PHASE-LOG.md`):** Bumped `versionCode = 13`, `versionName = "0.13.0"`, and updated release documentation.
- Verified status:
  - `.\gradlew.bat --offline --max-workers=3 --console=plain :boring-widgets:testDebugUnitTest :boring-widgets:lintVitalRelease :boring-widgets:assembleDebug :boring-widgets:assembleRelease :app:assembleDebug :boring-link:assembleDebug` succeeded in `1m 46s` (`257` tasks).
  - `WidgetModelsTest`: `13` tests, `0` skipped, `0` failures, `0` errors.
  - Protected Usage Insights integrity check against `.artifacts/insights-before7.csv`: `11` files, `0` normalized content mismatches.
  - Archived `.artifacts/BoringWidgets-v0.13.0-build13-debug.apk` (`68,531,703` bytes, SHA-256 `E8B435574E78C8331C46654D5CD55EB36E4AE49365CFA96B6ACC3A23C2D09755`, V2 Debug signer `89efa1bb199fe5536bede2c0175b093909b85e125d21a936220119b3a26990b2`) and `.artifacts/BoringWidgets-v0.13.0-build13-release.apk` (`50,634,084` bytes, SHA-256 `51395D7C227B115A6EE5FBEE7BDC2C40235269E07D7BF7AB4BF06765B07AB5EE`, V2 Release signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`); `aapt2` verified `17` `APPWIDGET_UPDATE` receivers and zero `INTERNET`/location permissions.
  - Installed `.artifacts/BoringWidgets-v0.13.0-build13-debug.apk` in place on Xiaomi Pad 7 (`adb install --user 0 -r`, `Success`, `versionCode=13`, `versionName=0.13.0`, `lastUpdateTime=2026-12-31 14:25:47`, `READ_CALENDAR: granted=true`, `ACCESS_NOTIFICATION_POLICY: granted=true`, `CALL_PHONE: granted=true`). Verified zero `AppWidgetHostView` / `ActionException` errors in `logcat`, visually confirmed Home Page 4 rendering (**Coffee Tracker** `Espresso` / `House Brew` cards and **Screen Budget** `Netflix`, `Security`, `Spotify` rows), and **owner confirmed teddy celebration timing and Screen Budget labels fixed** on device. Also enriched `Placement P0` details in `docs/NEXT-BUILD-CHECKLIST.md`.

---

## BoringLauncher v0.9.43 / Build 62 · 2026-12-31
- Built and verified `:app` (`versionCode = 62`, `versionName = "0.9.43"`) focusing on BoringLauncher only (`Placement P0` fix, animated Coffee Tracker built-in widget, full `lintRelease` & deprecation cleanup, and pre-open-source/CI readiness; sister-app modules untouched).
- Root causes fixed & files changed:
  - **Widget Placement P0 (`WidgetFootprintCalculator.kt`, `LauncherWidgetHost.kt`, `LauncherWorkspaceRepository.kt`, `HomeInteractions.kt`, `WidgetPickerSheet.kt`, `WidgetActionSheet.kt`, `HomeShellScreen.kt`, `MainActivity.kt`, `WidgetFootprintCalculatorTest.kt`):** Added `GridCellMetrics` (`fromGridBoundsDp` / `estimate`) and `WidgetResizeBounds`; switched `loadInstalledProviders` to use `targetCellWidth`/`targetCellHeight` first and fall back to `(minWidthPx / density)` / `(minHeightPx / density)` against measured cell dp rather than dividing raw pixel sizes by `72f`; stepped `addAppWidget` down across `[minSpan..preferredSpan]` by area on `preferredPage` before spilling pages; and enforced density-converted `resizeMode`/`minResize`/`maxResize` bounds on `APP_WIDGET` handles and steppers.
  - **Animated Coffee Tracker Built-in Widget (`LauncherEntities.kt`, `Build51WidgetModels.kt`, `CoffeeTrackerWidget.kt`, `WidgetPickerSheet.kt`, `HomeShellScreen.kt`, `WidgetStackCard.kt`, `LeftShelfPage.kt`, `Build51WidgetModelsTest.kt`):** Added `BuiltinWidgetType.COFFEE_TRACKER` (`3×2` default, Room `TEXT`-backed without schema version bump), `CoffeeEntry`/`CoffeeTapSnapshot`/`CoffeeTrackerConfig` (up to 6 entries, 12-step undo, celebration window), live Compose Canvas `AnimatedTeddyCoffeeArt` (spring pop-in, sway, joyful hop, steam curls, pulsing heart, mug sip, `reducedEffects` support), responsive `1×1`/wide/tall cards, and `CoffeeTrackerManageDialog`.
  - **Lint (`0` errors) & Deprecation Cleanup (`WallpaperEngine.kt`, `CameraPillTileService.kt`, `ReferenceClockFaces.kt`, `Build51Widgets.kt`, `CategoryOrganizerSheet.kt`, `WidgetPickerSheet.kt`, `LauncherSettingsSheet.kt`, `LinkNotesWidget.kt`, `MainActivity.kt`, `MinimalTheme.kt`, `SmartAutoRules.kt`, `AppLockMonitorService.kt`, `IconPackManager.kt`, `LeftShelfPage.kt`, `HomeControls.kt`, `CategoryGlyphs.kt`, `WidgetActionSheet.kt`):** Fixed all 13 pre-existing `lintRelease` errors (`MissingPermission` lint annotation on system backdrop fallback, `PendingIntent` `startActivityAndCollapse` in TileService, `LocalLocale.current.platformLocale` in clock composables & CalendarAgenda) plus `UnusedBoxWithConstraintsScope` in `HabitTrackerWidgetCard`; replaced deprecated `rememberModalBottomSheetState(skipPartiallyExpanded)` with `rememberBottomSheetState`, replaced deprecated `LocalClipboardManager` with platform `ClipboardManager` + `ClipData`, migrated deprecated `Icons.Outlined` to `Icons.AutoMirrored.Outlined`, switched `Int` states to `mutableIntStateOf` / `.intValue`, used lambda `.offset { IntOffset(...) }` in `MinimalTheme`, cleaned obsolete pre-API-34 branches and explicit `Locale.US` formatting, and bumped `app/build.gradle.kts` to `versionCode = 62`, `versionName = "0.9.43"`.
  - **Open-Source & CI Readiness (`LICENSE`, `PRIVACY.md`, `CONTRIBUTING.md`, `.github/workflows/ci.yml`, `.github/ISSUE_TEMPLATE/{bug_report,feature_request}.md`):** Added Apache-2.0 `LICENSE` (`Copyright 2026 Susobhan Dash`), contributor/privacy docs, CI PR/push verification workflow (`:app:testDebugUnitTest :app:lintRelease` + offline manifest/hygiene checks), and Android issue templates; logged `:utility:buddy` ("Teddy Office Intern") module plan in `docs/NEXT-BUILD-CHECKLIST.md`.
- Verified status:
  - `.\gradlew.bat --offline --max-workers=3 --console=plain :app:testDebugUnitTest :app:lintRelease :app:assembleRelease` succeeded in `6m 39s` (`233` tasks).
  - `:app` JVM unit tests: **93/93 tests across 22 suites, 0 failures, 0 skipped** (including `WidgetFootprintCalculatorTest`: `4/4` and `Build51WidgetModelsTest`: `12/12` covering `coffeeTracker_roundTripsAddRenameTapMultiUndoResetAndCelebration`).
  - `:app:lintRelease`: **0 errors, 94 warnings** (`app/build/intermediates/lint_intermediate_text_report/release/lintReportRelease/lint-results-release.txt`).
  - Signed Release APK (`app/build/outputs/apk/release/BoringLauncher.apk`): **56,454,230 bytes**, SHA-256 `88A5105F64000BED957F9A611BD60B9BD318BA6C16AF6CDE21C656EEBF50918B`.
  - `aapt2` & `apksigner` verified `com.susobhandash.boringlauncher`, `versionCode='62'`, `versionName='0.9.43'`, `compileSdkVersion='37'`, `minSdkVersion='34'`, `targetSdkVersion='36'`, `4` ABIs (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`), V2 Release signer (`133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`), zero `INTERNET` or location permissions (`ACCESS_NETWORK_STATE`, `WAKE_LOCK`, and `RECEIVE_BOOT_COMPLETED` merged transitively from `androidx.work:work-runtime:2.12.0`). No ADB install, device/runtime QA, git commit/push, or GitHub Release publication performed (pending owner verification).

---

## BoringLauncher v0.9.44 / Build 63 · 2026-12-31
- Built, verified, signed, and installed `:app` (`versionCode = 63`, `versionName = "0.9.44"`) in place on the connected **Pixel 6a**, introducing the independent **`:utility:buddy`** module (**Buddy** "Office Intern" companion engine) with zero Room schema changes (v8 preserved) and zero `INTERNET`/location permissions.
- Features & files changed:
  - **Isolated `:utility:buddy` Module (`settings.gradle.kts`, `utility/buddy/build.gradle.kts`, `BuddyModels.kt`, `BuddyPersonalityEngine.kt`, `BuddyRuntime.kt`, `BuddyShakeDetector.kt`, `TeddyCharacterCanvas.kt`, `BuddyPlayfieldSurface.kt`, `BuddyPersonalityEngineTest.kt`):** Implemented the Compose Canvas **Buddy** character modeled after the owner's reference (warm cinnamon teddy, articulated black Wayfarer sunglasses sliding down to peek, black Vixeny Technologies hoodie with white geometric fox crest and kangaroo pocket, brown paw pads, steel *davara-tumbler*), extensible `BuddyCharacterRegistry` (slots reserved for future `SHERLOCKI` and `VIXENY`), 6-action finite-state machine (`IDLE`, `WANDER`, `COFFEE`, `CELEBRATE`, `MISCHIEF`, `SLEEP` + `GRUMPY_WAKE` when disturbed), weighted personality engine + Compose `ON_RESUME`-only ticker + configurable `Calm`/`Balanced`/`Hyper Intern` frequencies, 6 interactive gestures (head boop, body peek/wave, double-tap coffee-party dance, drag pickup, swipe dash, opt-in OFF-by-default accelerometer shake), and 5 offline special occasions (New Year, manual + seasonal/occasional Rainy-day coffee, Snowball fight, user Birthday, Vixeny Anniversary).
  - **`:app` Integration (`app/build.gradle.kts`, `UtilityHost.kt`, `MainActivity.kt`, `LauncherEntities.kt`, `BuddyWidgets.kt`, `BuddySettingsSection.kt`, `CoffeeTrackerWidget.kt`, `WidgetPickerSheet.kt`, `WidgetStackCard.kt`, `LeftShelfPage.kt`, `WidgetActionSheet.kt`, `LauncherSettingsSheet.kt`, `HomeShellScreen.kt`):** Added `BuiltinWidgetType.BUDDY_PLAYGROUND` (`3×2` default, resizable, stack & shelf compatible) and optional Phase B `BuddyHomeOverlayHost` with Buddy-only hitbox pass-through; added **Settings → Buddy Companion** subpage & `WidgetActionSheet` quick mode/frequency controls; wired `COFFEE_TRACKER` increments/empty resets (`CoffeeTrackerWidget.kt`) and `MainActivity` app launches (`BuddyRuntime.notifyAppLaunched()`) + Regular/Minimal/reduced-effects policy (`UtilityHost.kt`); bumped to `versionCode = 63`, `versionName = "0.9.44"`.
  - **Docs (`docs/BUDDY-MODULE-PLAN.md`, `docs/NEXT-BUILD-CHECKLIST.md`, `docs/PHASE-LOG.md`, `PROJECT.md`, `README.md`):** Recorded architecture spec and Build 63 release log.
- Verified status:
  - `.\gradlew.bat --offline --max-workers=3 --console=plain :utility:buddy:testDebugUnitTest :app:testDebugUnitTest :app:lintRelease :app:assembleRelease` succeeded in `6m 1s` (`289` tasks).
  - Unit tests: **98/98 passed, 0 failures, 0 skipped** (`:app` `93/93` across `22` suites + `:utility:buddy` `5/5` in `BuddyPersonalityEngineTest`).
  - `:app:lintRelease`: **0 errors, 94 warnings**.
  - Signed Release APK (`app/build/outputs/apk/release/BoringLauncher.apk`): **56,699,990 bytes**, SHA-256 `30CB531F2DC44517B0FD1F4FD20A90B9F938C3FBD70E9933A5F5CC4421FE5056`, V2 Release signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`, `aapt2` verified `versionCode='63'`, `versionName='0.9.44'`, `minSdkVersion:'34'`, `targetSdkVersion:'36'`, `4` ABIs, zero `INTERNET`/location permissions.
  - Installed in place (`adb install --user 0 -r`) on connected Pixel 6a (`Success`, `versionCode=63`, `versionName=0.9.44`, matching `Signing KeySets: 877`, preserved `firstInstallTime=2026-12-08 22:13:12` & `READ_CALENDAR`/`POST_NOTIFICATIONS` user grants). Interactive runtime QA on Pixel 6a pending owner review.

---

## BoringLauncher v0.9.45 / Build 64 · 2026-12-31
- Built, verified, signed, and installed `:app` (`versionCode = 64`, `versionName = "0.9.45"`) in place on the connected **Pixel 6a** delivering Phase B behind-widget hiding/peeking, unified larger Buddy size controls, Coffee add/remove reactions, `Sherlocki`/`Vixeny` placeholder slot removal, and the folder-close double-flash blur fix (Room v8 & offline permissions unchanged).
- Fixes & files changed:
  - **Enlarged Unified Buddy Size & Slider (`BuddyModels.kt`, `BuddyPersonalityEngine.kt`, `BuddyRuntime.kt`, `BuddyWidgets.kt`, `BuddySettingsSection.kt`, `WidgetActionSheet.kt`):** Raised `BASE_SPRITE_DP` to `128f` (`BuddyPersonalityEngine.resolveUnifiedSpriteDp`) and persisted `sizeScale` (`0.75f..1.65f`), exposed via shared `BuddySizeControl` (`5%` stepper + `80%/100%/125%/150%` presets) across **Settings → Buddy Companion** and `WidgetActionSheet` so both `BUDDY_PLAYGROUND` widget and free-roam overlay render at the exact same physical size; removed placeholder `Sherlocki`/`Vixeny` character slots while preserving Buddy's Vixeny Technologies hoodie & anniversary.
  - **Coffee Add & Remove Reactions (`BuddyRuntime.kt`, `BuddyPersonalityEngine.kt`, `CoffeeTrackerWidget.kt`, `TeddyCharacterCanvas.kt`, `BuddyPlayfieldSurface.kt`, `BuddyPersonalityEngineTest.kt`):** Replaced `COFFEE_UPDATED` with `COFFEE_DECREMENTED` so both empty cups and any cup removal/undo/entry deletion trigger Buddy's sad grumpy reaction (`COFFEE_OFFENDED_EMPTY`, lowered shades, furrowed brows, grumpy tilt shiver, sad teardrop) while increments trigger `CELEBRATE`, with a `4.5s` replay window on cross-page mounts.
  - **True Behind-Widget Hiding & Peeking (`BuddyModels.kt`, `BuddyPersonalityEngine.kt`, `BuddyPlayfieldSurface.kt`, `TeddyCharacterCanvas.kt`, `HomeShellScreen.kt`):** Hoisted `BuddyHomeRoamState` in `HomeShellScreen`, fed placed widget/folder `BuddyCoverRect` geometry from `HomeGridPage`, split `BuddyRoamLayer` into a behind-items layer (`HomeGridPage`, before widgets/icons so cards naturally cover ~60% of Buddy while the peeking ~40% stays clickable) and a front layer (`HomeGridPage` tail), and added `BuddyInWidgetCornerCover` inside `BUDDY_PLAYGROUND`; adjusted upright `TeddyCharacterSprite` headroom (`0.88f` scale) so party hats and hops never clip.
  - **Folder-Close Double-Flash & Bytecode Refactor (`FolderPopupDialog.kt`, `HomeShellScreen.kt`, `app/build.gradle.kts`):** Fixed `FolderPopupDialog` `onDispose { onVisibilityProgress(0f) }` and separated `rememberActiveHomeBlurDp` from `settingsOrPickerBlurDp` (`folderPresence` starts at `0f`) so closing a folder unblurs smoothly once instead of re-spiking to `34dp`; extracted `SeedBuddyCoffeeTotalEffect`, `HomeWindowBlurAndWallpaperEffects`, and `HomeModeStatusBanners` to keep `HomeShellScreen` cleanly below JVM's 64 KB method limit; bumped to `versionCode = 64`, `versionName = "0.9.45"`.
- Verified status:
  - `.\gradlew.bat --offline --max-workers=3 --console=plain :utility:buddy:testDebugUnitTest :app:testDebugUnitTest :app:lintRelease :app:assembleRelease` succeeded in `5m 52s` (`289` tasks).
  - Unit tests: **99/99 passed, 0 failures, 0 skipped** (`:app` `93/93` across `22` suites + `:utility:buddy` `6/6` in `BuddyPersonalityEngineTest`).
  - `:app:lintRelease`: **0 errors, 94 warnings**.
  - Signed Release APK (`app/build/outputs/apk/release/BoringLauncher.apk`): **56,749,142 bytes**, SHA-256 `88D2D6F927C8373D16C6C62E79C8A36BD334781DC16B0E9FDF716A7A97ED4A05`, V2 Release signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`, `aapt2` verified `versionCode='64'`, `versionName='0.9.45'`, `minSdkVersion:'34'`, `targetSdkVersion:'36'`, `4` ABIs, zero `INTERNET`/location permissions.
  - Installed in place (`adb install --user 0 -r`) on connected Pixel 6a (`Success`, `versionCode=64`, `versionName=0.9.45`, matching `Signing KeySets: 877`, preserved `firstInstallTime=2026-12-08 22:13:12`, launched `MainActivity` `LAUNCHER_PID=26466` with zero `AndroidRuntime` errors). Owner interactive QA on Pixel 6a pending.

---

## BoringLauncher v0.9.46 / Build 65 · 2026-12-31
- Built, verified, signed, and installed `:app` (`versionCode = 65`, `versionName = "0.9.46"`) in place on the connected **Pixel 6a** fixing Coffee Tracker Home tile celebration sync and adding explicit **Hide & Peek** controls plus bottom-edge widget peeking (Room v8 & offline permissions unchanged).
- Fixes & files changed:
  - **Direct Coffee Tracker Sync (`CoffeeTrackerWidget.kt`):** Extracted `recordEntryTap` / `undoEntryTap` helpers and routed every Home tile tap and Undo across all 4 responsive `CoffeeTrackerWidgetCard` layouts through `handleConfigUpdate(...)` so `BuddyRuntime.syncCoffeeTotal` fires reliably from the Home screen as well as from the management dialog.
  - **Explicit Hide & Peek Mode & Bottom-Edge Peeking (`BuddyModels.kt`, `BuddyRuntime.kt`, `BuddyPersonalityEngine.kt`, `BuddyPlayfieldSurface.kt`, `BuddySettingsSection.kt`, `LauncherSettingsSheet.kt`, `WidgetActionSheet.kt`, `BuddyPersonalityEngineTest.kt`):** Added `BuddyBehaviorMode.HIDE_PEEK`, updated `computePeekTargetAroundWidgets` (`0.16f` L/R/T margin, bottom-edge `rectB` candidate for full-width top-row widgets, corner fallback), added `BuddyExternalSignal.SignalType.FORCE_PEEK` + `BuddyRuntime.triggerHideAndPeekNow(context, enableRoamOverlay = true)` (with `6s` replay window and measured-layout wait in `rememberBuddyHomeRoamState`), added **"Sneak Behind a Widget Now"** / **"Sneak Behind a Home Widget Now"** triggers in `BuddySettingsSection` and `WidgetActionSheet`, and bumped `app/build.gradle.kts` to `versionCode = 65`, `versionName = "0.9.46"`.
- Verified status:
  - `.\gradlew.bat --offline --max-workers=3 --console=plain :utility:buddy:testDebugUnitTest :app:testDebugUnitTest :app:lintRelease :app:assembleRelease` succeeded in `5m 2s` (`289` tasks).
  - Unit tests: **100/100 passed, 0 failures, 0 skipped** (`:app` `93/93` across `22` suites + `:utility:buddy` `7/7` in `BuddyPersonalityEngineTest`).
  - `:app:lintRelease`: **0 errors, 0 warnings** (`app/build/reports/lint-results-release.sarif`, `94` baseline/info diagnostics with `errors=0`, `warnings=0`).
  - Signed Release APK (`app/build/outputs/apk/release/BoringLauncher.apk`): **56,749,142 bytes**, SHA-256 `3E5906D510183BEC756511DE4926CC113128D842E6701216E764A93CC53B551F`, `aapt2` verified `versionCode='65'`, `versionName='0.9.46'`, `minSdkVersion:'34'`, `targetSdkVersion:'36'`, zero `INTERNET`/location permissions.
  - Installed in place (`adb install --user 0 -r`) on connected Pixel 6a (`Success`, `versionCode=65`, `versionName=0.9.46`, matching `Signing KeySets: 877`, launched `MainActivity` `LAUNCHER_PID=28938` with zero `AndroidRuntime` errors). Owner interactive QA on Pixel 6a pending.
