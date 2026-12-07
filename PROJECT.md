# BoringLauncher — Project & Architecture Handoff Hub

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
     - **Screen 2 (`Essentials & Tools`):** `6/9` quick app links, 7-segment monotonic Stopwatch with laps, 4-tile utility row (**Torch**, **Settings**, **Calculator**, biometric-safe **Lock**), synced **Quick Scratchpad** (shared with Shelf notes), and **Daily Top-3 Checklist**.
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
| Persistence | Room `2.8.5` (`BoringDatabase` **version 7**, exported schemas), Preferences DataStore `1.1.7` |
| Background & Lifecycle | WorkManager `2.12.0`, Lifecycle Runtime/Compose `2.11.0`, Coroutines Android `1.10.2` |
| Current Release Baseline | `versionName = "0.6.0"`, `versionCode = 9` (`:app:assembleDebug` verified) |

---

## 3. Codebase Map (`app/src/main/java/com/susobhandash/boringlauncher/`)

| Package / File | Responsibility |
| --- | --- |
| `BoringApplication.kt` | App-level manual DI container (`preferencesRepository`, `database`, `iconPackManager`, `installedAppsRepository`, `workspaceRepository`, `widgetHost`, `torchController`, `wallpaperEngine`, `usageStatsRepository`, `appLockManager`, `minimalSoundController`, `mediaPlaybackController`, `backupManager`). |
| `MainActivity.kt` | Single-task `HOME` activity switching between `MinimalTheme`/`MinimalShell` and `BoringTheme`/`HomeShellScreen`; enforces `AppLockManager` launch PIN gating (`AppLockPinUnlockDialog`), SAF launchers, widget bind/configure, high-refresh-rate selection, and `SmartAutoRuleEvaluator` power/time loop. |
| `PinShortcutActivity.kt` & `AppLockGateActivity.kt` | `CONFIRM_PIN_SHORTCUT` activity handling browser/app shortcut pinning to Home (`PlacementItemType.SHORTCUT`), plus translucent `AppLockGateActivity` shown when limited apps launch outside the launcher or exceed limits in foreground. |
| `core/model/` | Pure Kotlin models & solvers: `DeviceProfile`, `HomePlacementSolver`, `AppCategoryMapper`, `DockCustomization`, `FolderAppearance`, `VisualCustomization`, `WallpaperModels`, `MinimalModels` (`DailyChecklistItem`, `MinimalChecklistCodec`, `AppTimeLimitRule`, `AppTimeLimitCodec`, `PinHashHelper`), `SmartAutoRules`, `InstalledApp`. |
| `data/db/` | Room `BoringDatabase` (v1–v7 migrations), `LauncherDao`, and entities (`HomePlacementEntity` including `SHORTCUT` & `SEARCH`, `FolderEntity`, `FolderItemEntity`, `AppCategoryEntity`, `AppOverrideEntity`, `ScribbleNoteEntity`, `WidgetStackItemEntity`). |
| `data/preferences/` | `LauncherPreferencesRepository` (DataStore) + `CustomFontStorage` (local `.ttf`/`.otf` storage & Base64 backup helpers) + salted App Lock PIN storage. |
| `data/backup/` | `LauncherBackupManager` — versioned portable `.json` export/import across Regular + Minimal setups (`dailyChecklist` & `appTimeLimits` included), Phone + Tablet grids, pinned shortcuts, widget stacks, scribbles, categories, and custom fonts. |
| `data/apps/` & `data/icons/` | `LauncherApps` multi-profile discovery (`Private Space` aware), dynamic + pinned shortcuts (`shortcut_icons/` disk cache), `IconPackManager` & `appfilter.xml` parsing (`AppFilterParser`). |
| `data/wallpaper/` | `WallpaperEngine`, `WallpaperPlanner`, `WallpaperRotationWorker` (SAF folders + Muzei/Backdrops providers + blurred Frosted backdrop generator). |
| `data/notifications/` & `data/usage/` & `data/media/` | `ShelfNotificationTracker` (`NotificationListenerService` for notification stacks), `UsageStatsRepository` (`UsageEvents` aggregator with pre-midnight lookback & interactive/keyguard/overlap merging), `AppLockManager`, `MediaPlaybackController`. |
| `data/widgets/` & `data/workspace/` | `LauncherWidgetHost`, `WidgetFootprintCalculator`, `LauncherWorkspaceRepository`. |
| `system/` | `BoringAccessibilityService` (biometric-safe Lock Screen, Notification Shade, and opt-in `AppLockGateActivity` foreground window monitor), `MinimalSoundController` (`AudioManager` / DND Policy), `TorchController`, `MinimalSystemActions` (`openDefaultBrowserSearch`). |
| `ui/home/` & `ui/shelf/` & `ui/folders/` & `ui/drawer/` | Home grid/dock/immediate-hold quick options/drag-drop/edge-resize, Left Shelf (`LeftShelfPage`), hero Folders, Categorized & A–Z Drawer with curved letter rail & `CategoryOrganizerSheet`. |
| `ui/minimal/` | Four-screen Minimal & Focus experience (`MinimalShell`, `MinimalClockSoundScreen`, `MinimalEssentialsScreen`, `MinimalAppsScreen`, `MinimalFocusScreen` with per-app limits, `MinimalComponents`, `MinimalTheme`). |
| `ui/widgets/` | `BuiltinWidgets` (`Search`, `Clock`, `QuickActions`, `ScribblePad`, `PhotoSlider`, `NextWallpaper`, `MediaPlayer`, all-apps `ScreenTime`), `ClockWidgetFaces`, `ReferenceClockFaces` (`Bubble Time`, `Bold Day`), `HostedAppWidgetCard`, `WidgetStackCard`, `WidgetPickerSheet`, `WidgetActionSheet`. |
| `ui/settings/` & `ui/theme/` & `ui/components/` | `LauncherSettingsSheet` (including `App Lock PIN`), `AutoMinimalRulesSection`, 5 surface themes + Frosted/Neon shaders (`BoringTheme`, `BoringSurfaceEffects`, `LauncherSurfaceRoles`), `BoringHaptics`, `AppActionSheet`, `ShortcutComponents`, `AppLockPinDialogs`. |

---

## 4. What's Done vs. What's Pending

### Done (Baseline `v0.6.0` — Build `9`)
- **Builds `1–4` (`v0.1.0`–`v0.2.2`):** Core Home/Dock/Drawer, Folders, Accessibility lock/notifications, 5 Surface Styles + Frosted glass + Neon glow, Icon Packs, Fonts, Multi-cell drag & cross-page drop, Left Shelf, Photo Slider (manual + autoplay + viewer), Clock faces (10 Digital + 9 Analog), 48 category icons, Android 15 Private Space support.
- **Build `5` (`v0.3.0`):** Regular Drawer pill/tab/menu refinements + complete 4-screen Minimal Mode & timed Focus (`v0.3.0`).
- **Build `6` (`v0.3.1`):** Minimal Clock & Sound width/dial polish, Swipeable Notification Card Stack on Screen 3 & Focus, 2-second Focus-complete confetti celebration, and full `.json` Export/Import Backup & Restore.
- **Build `7` (`v0.4.0`):** Shelf 3rd-party widget `S/M/L/XL` resize fix + persistent Up/Down reorder, Focus Material 3 Expressive wavy progress bar (`LinearWavyProgressIndicator`), Focus immersive status-bar hiding, new offline **Next Wallpaper**, **Media Player**, **Screen-Time Budget** widgets, **Smart Auto-Rules** (time + charging schedules), and **Swipeable Widget Stack** container (Built-in + 3rd-party widgets with Room v7 `widget_stack_items`).
- **Build `8` (`v0.5.0`):** Adaptive + Pixel Monochrome **Capsule Stack & B-Dot** app icon (`mipmap-anydpi-v26`), Screen 1 enlarged Dial with equal-width `Media | Ring` and unified horizontal/vertical sliding segmented controls (`MinimalTheme`), Screen 2 `Lock` utility tile + synced **Quick Scratchpad** + **Daily Top-3 Checklist** (DataStore + JSON backup), Screen 4 declutter (`Backup & Restore` kept in Regular Settings), app-wide subtle haptics (`BoringHaptics`: A–Z section boundary scroll ticks, page/stack/card flips, Dial detents & bounds, Settings switches/accordions), and `29/29` unit tests passing.
- **Build `9` (`v0.6.0`):** Theme-synced **Search** widget dispatching to default browser (`openDefaultBrowserSearch`), browser **Add to home screen / shortcut link** support (`PinShortcutActivity`, `PlacementItemType.SHORTCUT`), **Focus Mode per-app daily limits + shared Launcher App Lock PIN** (`AppLockManager`, `AppLockGateActivity`, Regular Settings `App Lock PIN`), **Digital Wellbeing usage-parity fix** (`UsageStatsAggregator` pre-midnight lookback + screen/keyguard/shutdown + multi-window overlap merging), **all-apps Home Screen-Time widget**, **immediate hold quick-actions** on Home/Dock folders, icons & widgets (`PlacementQuickActionOverlay`), centered bottom pagination dots alignment, and Pixel-style **Bubble Time** + upgraded quirky **Bold Day** clock faces (`:app:assembleDebug` verified).

### Pending (Logged in [docs/NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md))
- **Manual On-Device Acceptance (`v0.6.0` Build `9`):** Verify `app/build/outputs/apk/debug/app-debug.apk` on Android 14+ hardware (default-browser Search widget, browser shortcut pinning, Focus per-app PIN locks, Digital Wellbeing time comparison, all-apps Screen-Time widget scroll, immediate Home/Dock hold quick options + drag transition, pagination alignment, and `Bubble Time` / `Bold Day` clocks) plus full unit-test run when authorized.
- **Pre-Open-Source Housekeeping (when ready):** Verify release keystore via `keystore.properties` / GitHub Secrets, add an open-source `LICENSE`, and tag initial public release.

---

## 5. Documentation & Build Quick Reference

- Full requirements: [docs/REQUIREMENTS.md](./docs/REQUIREMENTS.md) & [docs/MINIMAL-MODE-PLAN.md](./docs/MINIMAL-MODE-PLAN.md)
- Roadmap & historical delivery log: [docs/ROADMAP.md](./docs/ROADMAP.md) & [docs/PHASE-LOG.md](./docs/PHASE-LOG.md)
- Active backlog & Build 8 specs: [docs/NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md)
- Local build & GitHub Actions release workflow: see [README.md](./README.md) & [.github/workflows/release.yml](./.github/workflows/release.yml)
