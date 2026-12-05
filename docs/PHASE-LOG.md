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
