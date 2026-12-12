# BoringLauncher

Minimalist, privacy-first, deeply customizable **Android 14+ (API 34+)** launcher for phones and tablets built with Kotlin & Jetpack Compose.

**BoringLauncher** combines two seamless experiences in one **100% offline, zero-network** app:
1. **Regular Launcher Mode** — Multi-page home grid, customizable dock, Swipe-Right Left Shelf (`-1` page), folders with custom shapes/backgrounds, curved-rail A–Z & categorized App Drawer, Private Space support, 3rd-party icon packs & fonts, offline Wallpaper Engine, 3rd-party widgets, and swipeable **Widget Stack** containers.
2. **Minimal & Focus Mode** — Pure AMOLED black (`#000000`) & eggshell cream (`#F5F2EA`) 4-screen matte interface with rotary volume/ringer controls, 6/9 Essentials, 7-segment Stopwatch, swipeable notification deck, today's screen-time summary, timed **Focus Mode** with Expressive wavy progress & concealed notifications, and **Smart Auto-Rules**.

- **Package:** `com.susobhandash.boringlauncher`
- **Minimum Android:** Android 14 (API 34) · **Target:** API 36 · **Compile:** API 37
- **Current review build:** `v0.9.16` — Build `35`; rotary dial inertia, uninstall fix, Usage Insights app icons, Private Space category/folder views, theme-adaptive folder name background, separate Home/Drawer icon sizing (`75%–125%`), and paged folder previews with optional direct launch. Broad owner-accepted baseline remains Build 18.
- **Source integration:** `feat/launcher-polish-settings` merged into `main` and pushed to `origin/main`.
- **Privacy Stance:** Zero `INTERNET` permission, zero analytics/telemetry, zero location permissions.

> Live handoff, tech stack details, and backlog: [PROJECT.md](./PROJECT.md) · [NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md) · [PHASE-LOG.md](./docs/PHASE-LOG.md)

---

## Key Features

### Regular Home, Folders, Shelf & Drawer
- **Adaptive Phone & Tablet Grids:** Independent grid density (up to `12` rows on phones / `14` rows on tablets) and dock slots per form factor, plus up to 8 Home pages with cross-page drag-and-drop, immediate long-press quick options across Home & Dock, **browser pinned shortcuts** (`CONFIRM_PIN_SHORTCUT`), and 4-edge live widget/folder resizing.
- **Modular Left Shelf (`-1` Page):** Toggleable cards for Calendar Agenda (`READ_CALENDAR` opt-in), Notification Previews, Shelf Scribble Notes, Battery/Storage & Quick Controls, Recent Apps, and resizable/reorderable 3rd-party `AppWidgetHost` slots.
- **Expandable Folders:** Hero open/close transitions, dual sizing (Home footprint + popup grid), custom cover glyphs/app-icon covers/interactive **Rotary Dial**, and 12 folder shapes (`Rounded`, `Squircle`, `Circle`, `Soft Pill`, `Teardrop`, `Pebble`, `Clover`, `Arch`, `Scallop`, `Hexagon`, `Chamfer`, `Crisp`).
- **Smart App Drawer:** Pull-down-to-close `A–Z` list with curved C1-continuous floating alphabet scrub rail, bottom-anchored `Categories` tab with 48 searchable Material category icons, horizontal pager category swipe, batch category organizer, hidden apps list, and **Android 15+ Private Space** integration.
- **5 Visual Surface Styles:** **Minimalist**, **Material** (flat M3), **Fluid Expressive**, **Frosted** (wallpaper-backed translucent glass + live window blur), and **Neon** (6 HSV-derived glow presets).
- **Icon Packs & Typography:** ADW/Nova/Apex/Launcher icon pack discovery (including Icon Pack Studio), separate Home vs. Drawer icon packs, `Montserrat` + `Poppins` pre-bundled, and local `.ttf`/`.otf` custom font import.

### Built-In Widgets & Swipeable Widget Stack
- **9 Theme-Synced Built-In Widgets** (all supporting `Transparent Background`):
  - **Search:** Theme-synced search bar that hands off queries directly to your default browser (`Google`, `DuckDuckGo`, `Startpage`, `Bing`).
  - **Clock:** 10 Digital + 15 Analog faces (`Split Bar`, `Big Stack`, `Retro 7-Seg`, `Pop Sticker`, `Cyber HUD`, `Dayline`, quirky `Bold Day`, `Soft Digits`, Pixel-style `Bubble Time`, `Handwritten`, `Swiss Dial`, `Pure Dot`, `Bauhaus Pop`, `Disco Gold`, `Aero Chrono`, `Bold Dial`, `Orbit Pop`, `Jelly Bloom`, `Memphis Pop`, `Cushion Chrono`, `Rams Dial`, `Chrono Rings`, `Eclipse Dial`, `Skeleton Pulse`, `Radar Sweep`).
  - **Quick Actions:** Hardware Torch, Android Settings, Device Admin Screen Lock.
  - **Scribble Pad:** Typed notes persisted locally in Room across reboots.
  - **Photo Slider:** Resizable photo slideshow (`Fade`, `Slide`, `Zoom Drift`, `0s Manual` or interval autoplay, double-tap system viewer).
  - **Next Wallpaper:** Instant 1-tap wallpaper advance with live upcoming wallpaper preview for Local SAF folders or Muzei (Backdrops).
  - **Media Player:** Offline `MediaSessionManager` now-playing bar (`Play`/`Pause`/`Previous`/`Next`) powered via existing Notification Listener access.
  - **Screen-Time:** Scrollable list of all apps used today against customizable `1h–5h` daily goals, plus an expandable full breakdown dialog.
  - **Widget Stack Container:** Resizable Home container (`HorizontalPager` + interactive bottom dots) holding an ordered stack of **both Built-in and 3rd-party Android widgets**.

### Minimal Mode, Timed Focus, Smart Auto-Rules & Portable Backup
- **4-Screen Minimal Shell:** Clock & Sound (centered weekday strip + aligned `Media | Ring` switcher + enlarged rotary volume dial + sliding `Ring | Vibrate | Silent`), Essentials & Tools (`6/9` slots + monotonic Stopwatch with Laps + `Torch / Settings / Calculator / Lock` + synced **Quick Scratchpad** + **Daily Top-3 Checklist**), Apps & Notifications (swipeable borderless notification card deck + typographic A–Z list), and Appearance/Usage/Focus.
- **Per-App Daily Time Limits & Launcher PIN Lock:** Set per-app daily usage allowances in Minimal Screen 4; when an app reaches its daily limit, lock it across all launcher surfaces (and outside-launcher Usage Access monitoring via `AppLockMonitorService`, without requiring Accessibility) behind a shared numeric Launcher **App Lock PIN** configured in Regular Settings (separate from your device lock screen PIN).
- **Themed Adaptive Launcher Icon:** Native `Capsule Stack & B-Dot` adaptive vector icon with Android 14+ `<monochrome>` Material You & Pixel themed icon support.
- **Timed Focus Mode:** Hides Screens 1–3, shows a non-tappable `"Focusing · MM:SS"` status pill, renders a Material 3 Expressive wavy progress indicator, hides the status bar in transient immersive mode, keeps notifications blurred & semantically concealed until tapped, and celebrates completion with 2-second panel confetti.
- **Smart Auto-Rules:** On-device schedules (time/weekday windows and charging/bedtime triggers) to auto-enter and optionally exit Minimal Mode with manual-exit pause protection.
- **Unified JSON Backup & Restore:** Single SAF `.json` export/import in Regular Settings covering **both Regular & Minimal/Focus modes**, Phone & Tablet grids, dock, shelf, folders, pinned shortcuts, widget stacks, categories, app overrides, scribble notes, Daily Top-3 Checklist, per-app limits, settings, and embedded custom fonts.

---

## Permissions & Privacy Transparency

BoringLauncher requests permissions **strictly opt-in** when you enable the feature:

| Permission / Service | Why Used | Required? |
| --- | --- | --- |
| Default Home Role (`ROLE_HOME`) | Act as your device launcher | Optional |
| Notification Listener (`ShelfNotificationTracker`) | Notification card stack, Shelf previews, Media Player controls | Optional |
| Device Admin (`BoringDeviceAdminReceiver`) | Minimal `force-lock` Screen Lock via double-tap / Lock buttons without Accessibility (keeps GPay unblocked) | Optional |
| Accessibility Service (`BoringAccessibilityService`) | Optional notification-shade gesture fallback only (off by default so payment apps stay unblocked) | Optional |
| Expand Status Bar (`EXPAND_STATUS_BAR`) | Attempt notification-shade expansion without Accessibility on compatible ROMs | Install-time |
| Usage Access (`PACKAGE_USAGE_STATS`) | Screen-time summary, Screen-Time widget & outside-launcher App Lock monitoring | Optional |
| Display Over Other Apps (`SYSTEM_ALERT_WINDOW`) | Present outside-launcher App Lock PIN screen automatically without Accessibility | Optional |
| Notification Policy Access (`ACCESS_NOTIFICATION_POLICY`) | Switching ringer profile to `Silent` (DND) on Minimal Screen 1 | Optional |
| Read Calendar (`READ_CALENDAR`) | Today's events card on Left Shelf | Optional |
| Muzei Art Provider (`ACCESS_PROVIDER`) | Fetch wallpaper artwork from installed Muzei/Backdrops providers | Optional |
| **Internet / Location** | **Not requested** | **Never** |

---

## Clone & Build Locally

### Prerequisites
- **Android Studio** (Meerkat / Narwhal or newer with Android Gradle Plugin `9.4.0` support)
- **JDK 17** (bundled Android Studio JBR works cleanly)
- **Android SDK** with Platform API `34`–`37` installed

### 1. Copy / Clone the Repository
```bash
git clone <repository-url>
cd BoringLauncher
```
Android Studio users can open this folder directly and click **Sync Project with Gradle Files**.

### 2. Local CLI Build (Debug APK)
**Windows (PowerShell):**
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
.\gradlew.bat :app:assembleDebug --no-daemon --console=plain
```
**macOS / Linux:**
```bash
chmod +x gradlew
./gradlew :app:assembleDebug --no-daemon --console=plain
```
Output APK: `app/build/outputs/apk/debug/app-debug.apk`

### 3. Run Unit Tests
```bash
./gradlew testDebugUnitTest --no-daemon --console=plain
```

### 4. Local Signed Release APK (Optional)
Release signing is kept untracked via `keystore.properties` in the project root (listed in `.gitignore`). Create `keystore.properties`:
```properties
storeFile=/absolute/path/to/your-release-keystore.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=YOUR_KEY_ALIAS
keyPassword=YOUR_KEY_PASSWORD
```
Then assemble:
```bash
./gradlew :app:assembleRelease --no-daemon --console=plain
```
Output APK: `app/build/outputs/apk/release/BoringLauncher.apk`. If `keystore.properties` (or `ANDROID_KEYSTORE_PATH` env vars) are omitted, Gradle builds `app/build/outputs/apk/release/BoringLauncher-unsigned.apk` cleanly without failing.

---

## On-Demand GitHub Actions Release Build

This repository includes an on-demand workflow at [.github/workflows/release.yml](./.github/workflows/release.yml) triggered manually from GitHub **Actions → On-Demand Release Build → Run workflow**:

- **Workflow Inputs:**
  - `build_variant`: `release` (default), `debug`, or `both`
  - `run_tests`: run `./gradlew testDebugUnitTest` before packaging (`true` by default)
  - `publish_draft_release`: attach built `.apk` + `.sha256` files to a **Draft GitHub Release** (`false` by default; uploads workflow artifacts either way)
  - `release_tag`: optional tag (defaults to `v<versionName>-build<versionCode>`)
- **Optional GitHub Repository Secrets (for Signed Releases):**
  Add these secrets under **Settings → Secrets and variables → Actions** if you want CI to sign release APKs automatically:
  - `KEYSTORE_BASE64` — Base64-encoded `.jks`/`.keystore` file (`base64 -w 0 release-keystore.jks`)
  - `KEYSTORE_PASSWORD`
  - `KEY_ALIAS`
  - `KEY_PASSWORD`
  If `KEYSTORE_BASE64` is not set, CI still produces an unsigned release APK cleanly for testing.

---

## Build-Wise Features & Changelog

| Build | Version | Key Highlights |
| --- | --- | --- |
| **Build 1** | `v0.1.0` | **Phases 0–6B Foundation:** Adaptive Phone/Tablet Home grid & Dock, Swipe-up A–Z & Categorized Drawer (`Android 15 Private Space`), Expandable Hero Folders (`6` shapes, `7` backgrounds), `Minimalist` / `Material` / `Fluid Expressive` / `Frosted` / `Neon` aesthetics, 3rd-party Icon Packs & custom fonts, Biometric-safe Lock Accessibility gesture, Left-of-Home Shelf, Clock / Quick Actions / Scribble Pad / Photo Slider widgets, Offline SAF + Muzei Wallpaper Engine. |
| **Build 2** | `v0.2.0` | **Drag Paging & Drawer Search:** Cross-page drag with deferred drop resolution, 16dp page separation, Home/Shelf clipping, live invisible/non-package Drawer search, separate Home & Drawer Surface Previews with Apply/Cancel, Reduced Effects mode, discovery-friendly `+` add-page menu. |
| **Build 3** | `v0.2.1` | **Light Pearl Frosted & Reference Clocks:** Translucent light pearl Frosted cards (preserving dock glass), Compact Drawer labels toggle, 16dp drawer search inset, near-opaque Category Organizer, 5 new Digital faces (`Dayline`, `Bold Day`, `Soft Digits`, `Serif Time`, `Handwritten`) & 4 modern Analog faces (`Bold Dial`, `Orbit Pop`, `Jelly Bloom`, `Memphis Pop`). |
| **Build 4** | `v0.2.2` | **Shared Surface Roles & Manual Photo Slider:** Unified `LauncherSurfaceRoles` across popups/chips/fields, 48 searchable Material category icons, unframed Home page dots + compact drawer handle + build footer, left/right tap + double-tap viewer + `0s · Manual` mode for Photo Slider. |
| **Build 5** | `v0.3.0` | **Minimal Mode & Drawer Refinements:** Bordered Save/Create pill, concentric `A–Z` / `Categories` tabs, rounded Category overflow menu; full 4-screen **Minimal Mode** (AMOLED Dark & Eggshell Light themes, Clock & Sound rotary dial, 6/9 Essentials + 7-seg Stopwatch, Notification stacks, Usage & Focus Mode with concealed notifications & non-tappable Focusing pill). |
| **Build 6** | `v0.3.1` | **Minimal Polish & Portable Backup:** Centered compact week strip, equal-height cardless volume dial & ringer selector, borderless Swipeable Notification Card Stack on Screen 3 & Focus Mode, 2-second Focus-complete confetti celebration, and full `.json` SAF Backup Export/Import. |
| **Build 7** | `v0.4.0` | **Shelf Fix, Expressive Focus, New Widgets, Auto-Rules & Widget Stack:** Fixed Shelf 3rd-party widget `S/M/L/XL` resize & added persistent Up/Down reorder, Expressive M3 wavy Focus progress bar, transient immersive status-bar hiding during Focus, **Next Wallpaper** / **Media Player** / **Screen-Time Budget** widgets, zero-location **Smart Auto-Rules** (schedules + charging), and **Swipeable Widget Stack** container (Built-in + 3rd-party widgets, Room v7). |
| **Build 8** | `v0.5.0` | **Logo, Screen 1/2/4 Polish & Haptics:** Adaptive + Pixel Monochrome **Capsule Stack & B-Dot** app icon (`mipmap-anydpi-v26`), Screen 1 enlarged Dial with equal-width `Media \| Ring` + unified horizontal/vertical sliding segmented controls, Screen 2 **Lock Screen** tile + synced **Quick Scratchpad** & **Daily Top-3 Checklist**, Screen 4 declutter (`Backup & Restore` unified in Regular Settings), and app-wide tactile haptic detents. |
| **Build 9** | `v0.6.0` | **Search Widget, Browser Shortcuts, App Lock PIN & Clocks:** Theme-synced **Search** widget opening default browser, browser **Add to Home screen** pinned shortcuts (`CONFIRM_PIN_SHORTCUT`), **Focus per-app limits & Launcher App Lock PIN**, Digital Wellbeing usage-parity fix, all-apps Screen-Time widget, immediate hold quick-options, pagination alignment, and **Bubble Time** / upgraded **Bold Day** clock faces. |
| **Build 10** | `v0.6.1` | **Signed Release Delivery, Icon Shapes, Smoked Frost, Wallpaper Sync, Shortcut Folders & Usage-Access App Lock:** Signed end-of-cycle **Release** build (`app-release.apk`), bottom Search IME jitter fix, full-bleed **App Icon Shapes**, optional **Adaptive Smoked Frost**, **Muzei (Backdrops)** + **`Manual`** auto-reset & zero-leak wallpaper sync, **pinned shortcut folder grouping** (Room v8), and **Accessibility-free outside-launcher App Lock** via `PACKAGE_USAGE_STATS`. |
| **Build 11** | `v0.6.2` | **Option B Adaptive Frosted Contrast & Scrim Sync:** Pure-Kotlin luminance contrast solver (`FrostedContrastSolver`), adaptive light pearl vs. smoked dark Frosted cards/widgets/clock faces/folders/Drawer/Dock with contrast-locked ink, inner pills & light-safe accents, `Home Readability Dim` backdrop scrim propagation, strengthened `Adaptive Smoked Frost`, and `40/40` unit tests passing. |
| **Build 12** | `v0.6.3` | **Bubble Time Palette, Shelf Notifications Fix, Frosted/Muzei Sync, 12/14-Row Grid, Auto-Hide Page Controls, Edge-to-Edge Drawer & `BoringLauncher.apk`:** Wallpaper-derived contrast-safe Bubble Time clock digits, reactive Left Shelf notification listener & `ON_RESUME` refresh, `WallpaperSyncDecider` + translucent Frosted backdrop fallback preventing `Manual` resets & opaque card boxes, `12`/`14` max Home rows, 2s auto-hiding page indicators & drawer arrow, edge-to-edge gesture navbar fill in App Drawer, `BoringLauncher.apk` release output, and `48/48` unit tests passing. |
| **Build 13** | `v0.6.4` | **GPay-Safe Device Admin Lock, Muzei/Backdrops Preview & Digital Wellbeing Parity:** Merged `exp/device-admin-lock` after device verification: replaces Accessibility-required screen lock with minimal `<force-lock />` `BoringDeviceAdminReceiver` (`DevicePolicyManager.lockNow()`), adds `EXPAND_STATUS_BAR` shade fallback + one-tap Device Admin deactivation in Settings, removes blocking Muzei file probes + adds wider Next Wallpaper live preview thumbnails & `Open Muzei` shortcut, fixes overnight stale-pause usage inflation (`midnightContinuationEligible`) + home-launcher exclusions for Digital Wellbeing parity, and passes `53/53` unit tests + `lintVitalRelease`. |

---

## Documentation Index

- [PROJECT.md](./PROJECT.md) — Architecture map, tech stack, done vs. pending overview
- [AGENTS.md](./AGENTS.md) — Standing documentation & privacy rules for contributors / AI threads
- [docs/REQUIREMENTS.md](./docs/REQUIREMENTS.md) — Functional specifications (`PD`, `B3`, `B4`)
- [docs/MINIMAL-MODE-PLAN.md](./docs/MINIMAL-MODE-PLAN.md) — Four-screen Minimal & Focus Mode design spec
- [docs/ROADMAP.md](./docs/ROADMAP.md) — Original phased build strategy
- [docs/NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md) — Active backlog & Build 8 spec
- [docs/PHASE-LOG.md](./docs/PHASE-LOG.md) — Detailed build-by-build engineering & verification log


## Build 14 — Frosted stability

Frosted glass now keeps its light/dark identity as wallpaper changes and adjusts contrast strength without per-widget ink flips. Text shadows/halos are removed. Automatic/manual wallpaper changes publish a coordinated backdrop/palette snapshot. Signed Release Build 14 was installed in place on the primary profile; owner visual and automatic-rotation acceptance remain pending. No unit tests were run; see [PHASE-LOG.md](docs/PHASE-LOG.md) for exact build evidence and deferred legacy-test updates.

## Build 15 — Lighter Frosted film

Reduced stacked smoke opacity and corrected ambient RGB contrast calculations so wallpaper colours remain visible through Frosted panels. Shadow-free typography and coordinated automatic-wallpaper snapshots are retained. Signed v0.6.6/code15 installed in place on the primary profile. Focused current-screen inspection completed; bright/mixed-wallpaper and scheduled-rotation acceptance remain owner-pending. No tests/lint run in this iteration; usage tracking unchanged.
## Build16 — Diffused glass material

Frosted now prepares a soft, wallpaper-coloured material with per-pixel luminosity control and one wallpaper-wide foreground treatment. Bright wallpaper uses pearl glass/dark text; dark wallpaper uses light ink, without individual cards flipping on movement. Text is shadow-free. Source images, prepared variants, palette and applied home dim update coherently for wallpaper and dim changes. Signed v0.6.7/code16 installed in place on primary profile; current bright screen inspected and owner accepted the result; merged into main on 2026-12-09. Broader automatic-rotation checks and automated coverage remain deferred; no Build16 tests/lint run. Usage unchanged; see PHASE-LOG for exact evidence.
## NP-08 accepted patch — v0.6.8 / code16

Light Frosted glass preserves more wallpaper colour with reduced white lifting/film and stronger dark secondary text. Accepted dark-glass treatment is unchanged. Same-key signed trial installed incrementally on primary profile; build code16 retained explicitly at owner request. Owner accepted the light-glass improvement on 2026-12-10 and authorized commit/push. No tests/lint or formal release publication; see PHASE-LOG.md for artifact evidence. Next-build wishlist features remain unimplemented.

## v0.7.0 Build17 — Review package

NP01–NP07 now implement measured compact widgets, consistent native feedback, in-widget wallpaper completion, private favourites/Previous, interruptible drawer/folder gestures, and a BoringLauncher app icon opening full-screen category/detail settings. Accepted NP08 glass is retained. Installation, tests/lint and runtime acceptance remain deferred; source is uncommitted and has not been pushed or merged. Details and owner acceptance scenarios: [next-build checklist](docs/NEXT-BUILD-CHECKLIST.md).

Final Build17 APK: `.artifacts/np01-07-polish/BoringLauncher-v0.7.0-build17-review.apk`; 54148878 bytes; SHA256 `7D6ACF9D118EDE651853C04EDA409C04C139632AC088461F95FA087C5A19BE90`.
Updated Build17 follow-up APK (wallpaper previews/Previous fix + Drawer `Folders` mode): `app/build/outputs/apk/release/BoringLauncher.apk`; 54329102 bytes; SHA256 `00F5D5314BE34720CBCE090231E8B3694D7C78EF3CBFBEE069CB8AC411DF84AA`. Owner install/testing pending. Detailed package evidence: [PHASE-LOG.md](docs/PHASE-LOG.md).

## v0.8.0 Build 18 — Dock Expansion, Photo Slider Fixes, 6 Analog Clocks, Android Folder Shapes, Rotary Dial & Shelf Live Stats

Adds 8-slot Phone / 11-slot Tablet dock limits, Photo Slider runtime/persisted index + anti-flicker + `25% / 50% / 25%` tap zones, Next Wallpaper layout fix, 6 new analog clocks, 6 Android-inspired folder shapes, interactive `Rotary Dial` folder mode, and Shelf Battery icon + `free/total GB` storage + live Used RAM readout. `55/55` unit tests (`16` suites), `lintVitalRelease`, and signed Release APK (`54,411,026` bytes, SHA-256 `7B049DA1E455B8A44AD1360739ED06EDDF1031ECC69DE52419285EF7087A3A27`) passed; owner-verified on device and merged into `main`.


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

Adds fidget-spinner inertia to Rotary Dial folders, fixes long-press app uninstall (`REQUEST_DELETE_PACKAGES` + `Intent.EXTRA_USER`), shows mini app icons in Usage Insights `Time` & `Opens` tabs, adds Private Space to Category and Folder views, adds theme-adaptive backgrounds to Drawer Folder labels, separates Home and Drawer icon sizing (`75%–125%`), and adds swipe-paged folder previews with pagination dots and optional direct launch. Signed Release (`54,789,202` bytes, SHA-256 `D1DC84E337DD41B4333B88EDD5AA009ABB4F5EAB512873D27A8BF5956FC6C108`) installed in place on Pixel 6a; owner on-device testing pending.
