# **I was bored, so I built a launcher. Then I got carried away.**

# BoringLauncher

A **100% offline, privacy-focused Android 14+ (API 34+) launcher** built in Kotlin & Jetpack Compose — bringing together the best ideas from launchers across the market into one cohesive, zero-network app.

- **Package:** `com.susobhandash.boringlauncher`
- **Minimum Android:** Android 14 (API 34) · **Target:** API 36 · **Compile:** API 37
- **Current build:** `v0.9.24` — Build `43` on `feat/status-pill-island-redesign` (`67/67` unit tests across `19` suites, `lintVitalRelease`, and signed `:app:assembleRelease` passed; installed on Pixel 6a `user 0` awaiting owner approval before push/merge to `main`; accepted baseline `v0.9.16` Build `35`)
- **Privacy Stance:** Zero `INTERNET` permission, zero analytics/telemetry, zero location permissions.

> Live handoff, tech stack details, and backlog: [PROJECT.md](./PROJECT.md) · [NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md) · [PHASE-LOG.md](./docs/PHASE-LOG.md)

---

## Why BoringLauncher?

I started **BoringLauncher** as a personal experiment for my own daily use, pulling together the best ideas from launchers across the market while stripping out the compromises I hated:

- **Privacy without guesswork:** Strictly **100% offline** — `INTERNET` and location permissions do not exist in the manifest. Nothing leaves your device.
- **No Accessibility permission required for basic launcher functionality:** You shouldn't have to hand Accessibility access to a 3rd-party app just to double-tap lock your screen or gate distracting apps. BoringLauncher uses minimal `<force-lock />` Device Admin for screen lock and Usage Access for App Lock.
- **Two launchers in one (no separate apps needed):** Switch instantly — or automatically on a schedule/charging rule — between a deeply customizable **Regular Mode** and a distraction-free **Minimal & Focus Mode** without maintaining two separate launcher apps.
- **Why Open Source instead of the Play Store:** Publishing via the Play Store would force the exact same policy workarounds, restrictions, and permission compromises that pushed me to build this app in the first place. Open-sourcing it keeps full control in your hands and is my way of giving back to the community.

---

## Screenshots

### Themes, Home Widgets & Live Status Pill
| Light Frosted + Expanded Pill | Dark Frosted + Rotary Dial | Neon Glow + Compact Pill | Material Dynamic Palette |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/Widget_PhotoSlider_AppInsights_Folders_StatusPill.png" width="210" alt="Light Frosted Home with Status Pill, Photo Slider, Rotary Dial, and Usage Insights" /> | <img src="docs/screenshots/Frosted_Theme.png" width="210" alt="Dark Frosted Home" /> | <img src="docs/screenshots/Neon_Theme.png" width="210" alt="Neon Theme Home with Compact Status Pill" /> | <img src="docs/screenshots/Material_Theme.png" width="210" alt="Material Theme Home" /> |

### Left Shelf, Usage Rhythm & Settings
| Left Shelf (`-1` Page) | Usage Rhythm & Next Wallpaper | Unified Settings Hub |
| :---: | :---: | :---: |
| <img src="docs/screenshots/Shelf.png" width="240" alt="Left Shelf with Briefing, Notifications, Quick Notes, and System Utilities" /> | <img src="docs/screenshots/Usage_Analytics.png" width="240" alt="Usage Insights Rhythm tab and Next Wallpaper widget" /> | <img src="docs/screenshots/BoringLauncher_Settings.png" width="240" alt="BoringLauncher Settings" /> |

### Smart App Drawer & Private Space
| A–Z Curved Scrub Rail | Adaptive Categories Sheet | Paged `3×3` Drawer Folders | Private Space in Folder View |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/A-Z_Drawer.png" width="210" alt="A-Z Drawer with curved alphabet scrub rail" /> | <img src="docs/screenshots/Category_Drawer.png" width="210" alt="Categories Drawer View" /> | <img src="docs/screenshots/Folder_Drawer.png" width="210" alt="Folder Drawer View with pagination dots and theme-adaptive labels" /> | <img src="docs/screenshots/Material_Theme_Drawer_Private_Space.png" width="210" alt="Private Space folder inside Drawer Folder View" /> |

### Minimal & Focus Mode
| Clock & Rotary Sound (Light) | Usage, App Limits & Focus Setup | Active Focus Mode (AMOLED Dark) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/Focus_Home.png" width="240" alt="Minimal Mode Clock and Sound screen" /> | <img src="docs/screenshots/Focus_Mode.png" width="240" alt="Minimal Mode Usage, Limits, and Focus setup" /> | <img src="docs/screenshots/Minimal_Focus_Active.png" width="240" alt="Active Focus session with wavy progress bar and concealed notifications" /> |

---

## Features & Functionalities

### 1. Regular Launcher Mode
- **Adaptive Phone & Tablet Grids:** Independent grid density (up to `12` rows on phones / `14` rows on tablets) and expanded Dock capacity (up to `8` Phone / `11` Tablet slots) stored per form factor, up to `8` Home pages, cross-page drag-and-drop, immediate hold quick-actions, **browser pinned shortcuts** (`CONFIRM_PIN_SHORTCUT`), and 4-edge live widget/folder resizing.
- **Modular Left-of-Home Shelf (`-1` Page):** Toggleable cards for Calendar Agenda (`READ_CALENDAR` opt-in), Notification Previews, Shelf Scribble Notes, Battery level/charging + `free/total GB` Storage + live Used RAM, Recent Apps, and resizable/reorderable 3rd-party `AppWidgetHost` slots.
- **Expandable & Interactive Folders:**
  - Hero open/close transitions, dual sizing (Home footprint + customizable popup grid), **12 folder shapes** (`Rounded`, `Squircle`, `Circle`, `Soft Pill`, `Teardrop`, `Pebble`, `Clover`, `Arch`, `Scallop`, `Hexagon`, `Chamfer`, `Crisp`), and **7 folder backgrounds**.
  - Four cover styles: **App Preview** (`2×2`–`4×4`), **Minimalist Glyph**, **App Icon Cover**, and interactive **Rotary Dial** with **fidget-spinner angular inertia**, detent haptics, touch-to-catch, virtual carousel indexing, and center-hub popup access.
  - **Paged Folder Previews:** Folders with more icons than fit on one preview grid page show bottom-inset pagination dots and support left/right swiping, with an optional **Direct launch from folder preview** preference (off by default).
- **Smart App Drawer:**
  - Pull-down-to-close **`A–Z`** view with a curved C1-continuous floating alphabet scrub rail.
  - **`Categories`** view with 48 searchable category icons, horizontal pager swipe, adaptive sheet height, batch Category Organizer, and toggleable category labels.
  - **`Folders`** view grouping categories into `2×2` or `3×3` paged folder cards with theme-adaptive name pills, bottom pagination dots, optional direct launch, and full-screen hero folder expansion.
  - **`Hidden`** apps tab and **Android 15+ Private Space** integrated across `A–Z`, `Categories`, and `Folders` (with Lock/Unlock controls and locked-state previews).
  - Live app search and long-press app actions (Pin, Customize icon/label, Category, Hide, App Info, Uninstall, Dynamic Shortcuts).
- **5 Visual Surface Styles, Icon Packs & Typography:**
  - **Minimalist**, **Material** (flat M3), **Fluid Expressive**, **Frosted** (wallpaper-backed diffused material with automatic light/dark contrast polarity, optional Adaptive Smoked Frost, and live window blur), and **Neon** (6 accent presets).
  - 3rd-party icon pack support (ADW/Nova/Apex/Launcher & Icon Pack Studio), **separate Home vs. Drawer icon packs**, **independent Home and Drawer icon sizes (`75%–125%`)**, 6 icon shapes, Material You themed icons, bundled `Montserrat` + `Poppins`, and local `.ttf`/`.otf` custom font import.
- **Offline Wallpaper Engine:** Manual auto-reset, SAF local folder rotation (including downloaded Backdrops folders), Muzei provider integration, day/night or interval scheduling, blur/readability dim, and bounded device-local SHA-256 `Current` / `Previous` / up to `24` `Favourites` history.

### 2. Built-In Widgets & Swipeable Widget Stack
All built-in widgets adapt to your active theme & typography and support `Transparent Background`:
- **Search:** Theme-synced search bar dispatching directly to your default browser.
- **Clock:** `10` Digital + `15` Analog faces (`Split Bar`, `Big Stack`, `Retro 7-Seg`, `Pop Sticker`, `Cyber HUD`, `Dayline`, `Bold Day`, `Soft Digits`, `Bubble Time`, `Handwritten`, `Swiss Dial`, `Pure Dot`, `Bauhaus Pop`, `Disco Gold`, `Aero Chrono`, `Bold Dial`, `Orbit Pop`, `Jelly Bloom`, `Memphis Pop`, `Cushion Chrono`, `Rams Dial`, `Chrono Rings`, `Eclipse Dial`, `Skeleton Pulse`, `Radar Sweep`).
- **Quick Actions:** Configurable `1–4` action deck (Torch, Android Settings, Device Admin Lock, Accessibility Settings shortcut, Minimal Mode launcher) with dynamic width scaling.
- **Scribble Pad:** Quick typed thoughts persisted locally in Room across reboots (synced with Minimal Scratchpad).
- **Link Notes:** Hybrid bookmark/link note widget capturing dragged browser shortcuts and **Share → Save Link to BoringLauncher** (`ACTION_SEND`) URLs as visitable, copy-pasteable, exportable plain-text notes (included in JSON backup).
- **Photo Slider:** Resizable local-folder photo frame (`Fade`, `Slide`, `Zoom Drift`, `0s Manual` or interval autoplay, `25%` Prev / `50%` Double-Tap Viewer / `25%` Next tap zones, persistent active position).
- **Next Wallpaper:** Instant 1-tap wallpaper advance with live next-wallpaper preview, `Previous`, and `Favourites` grid.
- **Media Player:** Offline `MediaSessionManager` widget scaling from 1-row compact bar to 5-row hero card with live album art, user-selectable linked music player, tap-to-open player, and `Play`/`Pause`/`Previous`/`Next` controls.
- **Screen-Time Budget:** Today's foreground usage across all apps vs. customizable `1h–5h` daily targets.
- **Usage Insights (`:utility:usage-intelligence`):** Graphical Home/stack widget with **`Time`**, **`Opens`**, **`Rhythm`**, and **`Trends`** tabs across `Today` / `7d` / `30d` periods, mini app icons beside app names, and bounded 90-day local SQLite summaries.
- **Widget Stack Container:** Resizable Home container (`HorizontalPager` + dots) holding an ordered stack of **both Built-in and 3rd-party Android widgets**, supporting drag-and-drop auto-add directly from Home.

### 3. Camera-Aware Unified Status Pill (`:utility:status-pill`)
- **Regular-mode-only Dynamic-Island capsule:** Automatically disappears completely in Minimal Mode and active Focus sessions (including when another app is foreground).
- **Circle when idle, compact pill when ongoing, full-width sleek card when expanded:** Stays a tight black circle when idle (optional activity ring), keeps a sleek horizontal pill around the camera while music, timer, stopwatch, recorder, call, delivery, or charging is active, peeks horizontally for ~2s on ordinary alerts, and expands into **one almost-full-width concentric-corner card** around the camera (no dead forehead, no `< >` arrows, no bottom dots) with **Unified black** or **Active theme** (including Frosted backdrop) styling.
- **Android 16+ Live Updates (`ProgressStyle`):** Reads `Notification.ProgressStyle` (`segments`, `points`, moving `trackerIcon`, `largeIcon`, `shortCriticalText`, `FLAG_PROMOTED_ONGOING`) for Blinkit, Swiggy, Zomato, Instamart, Uber, and any supported provider alongside media artwork/controls, waveform Timer/Stopwatch/Recorder cards, charging status, and notifications with action & direct-dismiss buttons.
- Supports tap-to-expand, horizontal swipe paging, outside-tap dismissal, and upward swipe collapse.

### 4. Minimal & Focus Mode, Smart Auto-Rules & Portable Backup
- **4-Screen Matte Minimal Shell (AMOLED Dark & Eggshell Light):**
  1. **Clock & Sound:** Clock, centered weekday strip, `Media | Ring` switcher, enlarged rotary volume dial, and sliding `Ring | Vibrate | Silent` capsule toggle.
  2. **Essentials & Tools:** `6` or `9` quick app links, 7-segment monotonic Stopwatch with laps, `Torch / Settings / Calculator / Lock` utility row, synced **Quick Scratchpad**, and **Daily Top-3 Checklist**.
  3. **Apps & Notifications:** Swipeable borderless notification card stack + typographic `A–Z` app list.
  4. **Appearance, Usage & Focus:** Light/Dark switch, today's screen-time summary, **per-app daily time limits** gated by a shared **Launcher App Lock PIN** (enforced across Home/Drawer/Folders and outside the launcher via `UsageStatsManager` without Accessibility), **Timed Focus Mode** (M3 Expressive wavy progress bar, immersive status-bar hiding, concealed notifications, non-tappable status pill, 2s completion confetti), and zero-location **Smart Auto-Rules** (time/weekday & charging triggers).
- **Unified JSON Backup & Restore:** Single SAF `.json` export/import covering **both Regular & Minimal/Focus modes**, Phone & Tablet grids, dock, shelf, folders, pinned shortcuts, widget stacks, categories, app overrides, scribble notes, Daily Top-3 Checklist, per-app limits, settings, and embedded custom fonts. *(Usage Insights SQLite history and OS cloud backup stay device-local and excluded by design.)*

---

## Permissions & Privacy Transparency

BoringLauncher requests permissions **strictly opt-in** when you enable the corresponding feature:

| Permission / Service | Why Used | Required? |
| --- | --- | --- |
| Default Home Role (`ROLE_HOME`) | Act as your device launcher & unlock Android 15+ Private Space access | Optional |
| Notification Listener (`ShelfNotificationTracker`) | Notification card stack, Shelf previews, Media Player controls, Status Pill signals | Optional |
| Device Admin (`BoringDeviceAdminReceiver`) | Minimal `<force-lock />` screen lock via double-tap / Lock buttons without Accessibility (keeps GPay unblocked) | Optional |
| Accessibility Service (`BoringAccessibilityService`) | **Off by default.** Optional biometric-safe on-demand ephemeral lock (requires one-time ADB `WRITE_SECURE_SETTINGS` grant; self-disables in ~120ms), optional camera-area tap interaction for the Status Pill (`Camera Pill` Quick Settings tile + payment-app auto-pause with `WRITE_SECURE_SETTINGS`), or optional notification-shade swipe fallback (`canRetrieveWindowContent="false"`, zero screen reading) | Optional |
| Expand Status Bar (`EXPAND_STATUS_BAR`) | Attempt notification-shade expansion without Accessibility | Install-time |
| Usage Access (`PACKAGE_USAGE_STATS`) | Screen-time summary, Usage Insights widget & outside-launcher App Lock monitoring | Optional |
| Display Over Other Apps (`SYSTEM_ALERT_WINDOW`) | Outside-launcher App Lock PIN screen & Status Pill overlay | Optional |
| Notification Policy Access (`ACCESS_NOTIFICATION_POLICY`) | Switching ringer profile to `Silent` (DND) on Minimal Screen 1 | Optional |
| Read Calendar (`READ_CALENDAR`) | Today's events card on Left Shelf | Optional |
| Request Delete Packages (`REQUEST_DELETE_PACKAGES`) | Trigger system uninstall dialog from app long-press sheet | Install-time |
| Hidden Profiles (`ACCESS_HIDDEN_PROFILES`) | Discover and toggle Android 15+ Private Space apps | Install-time |
| Muzei Art Provider (`ACCESS_PROVIDER`) | Fetch wallpaper artwork from installed Muzei/Backdrops providers | Optional |
| **Internet / Location** | **Not requested** | **Never** |

---

## Known Limitations & Important Notes

1. **Google Pay (GPay) / Banking Apps & Accessibility Permission:**
   - Payment and banking apps (notably **Google Pay**) detect active Accessibility Services on Android and may warn or block tap-to-pay transactions while an Accessibility Service is enabled.
   - BoringLauncher **does not require Accessibility** for core launcher features — screen lock uses minimal Device Admin (`force-lock`) and App Lock uses Usage Access + Overlay. Keep `BoringAccessibilityService` **disabled** if GPay or your banking app flags it.
   - Two optional conveniences can use Accessibility if you choose to turn it on: (a) notification-shade pull-down on ROMs that block `EXPAND_STATUS_BAR`, and (b) **Camera-area interaction for the Status Pill** (`TYPE_ACCESSIBILITY_OVERLAY`, which allows touches directly over the camera cutout area that Android's StatusBar window otherwise intercepts). Even in that mode, `canRetrieveWindowContent` is `false` and no screen content is read.
   - **Always install a signed Release APK for daily-driver use:** Google Pay also blocks contactless payments when a `debug`-signed APK is installed.
2. **Device Admin Lock & Biometrics:** Locking the screen via Device Admin `lockNow()` immediately secures the device; depending on your Android ROM/security policy, the next unlock may require your PIN/pattern/password rather than fingerprint/face unlock.
3. **Status Pill Platform Limits:**
   - Without optional Accessibility-overlay mode enabled, Android places `TYPE_APPLICATION_OVERLAY` below the status bar, so the Status Pill uses a safe below-status-bar fallback for interactive touches.
   - Even with Accessibility-overlay enabled, downward drag-open directly on the narrow camera strip can be cancelled by Android's system notification-shade gesture on some devices (tapping the compact pill to expand works reliably).
   - Android suppresses overlays on lock screens, AOD, protected/DRM screens, and fullscreen immersive playback.
4. **Delivery & External Timer Data:** Status Pill delivery tracking (`Zomato`, `Swiggy`, `Instamart`, `Blinkit`) and external clock timers read only the local notifications / `MediaSession` / Android `MetricStyle` fields those apps expose on-device. Behaviour varies by provider app version and Android version.
5. **Android 15+ Private Space:** Android restricts Private Space profile access to whichever launcher currently holds the **Default Home (`ROLE_HOME`)** role.
6. **Usage Insights History Window:** Android only keeps detailed `UsageEvents` for a few days. BoringLauncher begins storing local 90-day hourly/daily summaries once you grant Usage Access and turn on collection; pre-install launch counts and Private Space app usage cannot be reconstructed, and incomplete days are labelled rather than zero-filled.
7. **OS Requirement:** Requires **Android 14 (API 34) or newer** (`targetSdk = 36`, `compileSdk = 37`).

---

## Device Compatibility & Community Testing

How does BoringLauncher work on your phone? [Share a report on GitHub Issues](https://github.com/susobhandashpro/BoringLauncher/issues/new). We welcome successful results and bug reports alike. Copy the template below and fill in whichever parts you tested.

```text
Device model, Android version and BoringLauncher build:
Launcher mode (Regular or Minimal) and whether Focus was active:
Relevant permissions granted or denied (e.g. Notification Access, Display over other apps):
BoringLauncher Accessibility service (enabled or disabled):
GPay or other banking app — app name, feature used and any warning or block:
Status Pill — app or notification provider, activity and what the pill displayed:
Backup and restore — source and destination devices, what transferred and what was missing:
```

If something went wrong, include the steps to reproduce it and what you expected to happen. Keep account details, transaction information, notification contents and backup files private.

---

## Build Your Own Signed Release APK

> **GitHub Actions status:** The workflow at [`.github/workflows/release.yml`](./.github/workflows/release.yml) is **not configured yet** to run automated/signed public releases, though it will be configured soon. In the meantime, anyone can clone the repository, generate their own signing keystore, and build a GPay-safe signed Release APK locally in a few minutes.

### Prerequisites (What to Install)
1. **Git** — to clone the repository.
2. **Android Studio** *(Meerkat / Narwhal or newer with AGP `9.4.0` support)* — this single install gives you:
   - **JDK 17 (`jbr`)** including **`keytool`** (for generating your keystore)
   - **Android SDK** (install **Android SDK Platform 37**, **Android SDK Build-Tools**, and **Android SDK Platform-Tools** for `adb` inside Android Studio's SDK Manager)
   *(Advanced users can alternatively install standalone JDK 17 + Android Command-Line Tools without the full IDE.)*

### Step 1: Copy / Clone the Repository
```bash
git clone https://github.com/susobhandashpro/BoringLauncher.git
cd BoringLauncher
```

### Step 2: Configure `local.properties`
If you open the folder once in Android Studio, it creates `local.properties` automatically. Otherwise, create `local.properties` in the project root (already in `.gitignore`) pointing to your Android SDK:

- **Windows:**
  ```properties
  sdk.dir=C\:\\Users\\<YOUR_USER>\\AppData\\Local\\Android\\Sdk
  ```
- **macOS / Linux:**
  ```properties
  sdk.dir=/Users/<YOUR_USER>/Library/Android/sdk
  ```

### Step 3: Generate Your Own Release Keystore (`.jks`)
Generating your own keystore ensures your APK is built as a **signed Release** (required for Google Pay compatibility) and lets all your future self-built updates install cleanly in place without losing layouts or data. **Keep this file and its passwords private — never commit them.**

- **Windows (PowerShell, using Android Studio's bundled `keytool`):**
  ```powershell
  & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair `
    -v -keystore "$HOME\boringlauncher-release.jks" `
    -alias boringlauncher `
    -keyalg RSA -keysize 2048 -validity 10000
  ```
- **macOS / Linux:**
  ```bash
  keytool -genkeypair \
    -v -keystore "$HOME/boringlauncher-release.jks" \
    -alias boringlauncher \
    -keyalg RSA -keysize 2048 -validity 10000
  ```
Answer the prompts (`storePassword`, `keyPassword`, name/org).

### Step 4: Configure `keystore.properties`
Create `keystore.properties` in the project root (listed in `.gitignore`, never tracked by Git):

```properties
storeFile=C:/Users/<YOUR_USER>/boringlauncher-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=boringlauncher
keyPassword=YOUR_KEY_PASSWORD
```
*(Alternatively, you can pass `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS`, and `ANDROID_KEY_PASSWORD` as environment variables.)*

### Step 5: Assemble the Signed Release APK
- **Windows (PowerShell):**
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"
  .\gradlew.bat :app:assembleRelease --no-daemon --console=plain
  ```
- **macOS / Linux:**
  ```bash
  chmod +x gradlew
  ./gradlew :app:assembleRelease --no-daemon --console=plain
  ```
*(Optional unit tests: `.\gradlew.bat testDebugUnitTest --no-daemon --console=plain` or `./gradlew testDebugUnitTest --no-daemon --console=plain`.)*

Output signed APK:
```text
app/build/outputs/apk/release/BoringLauncher.apk
```
*(If `keystore.properties` and env vars are omitted, Gradle builds `app/build/outputs/apk/release/BoringLauncher-unsigned.apk` instead, which Android will not install directly without signing.)*

#### Automated GitHub Actions Release Build ([.github/workflows/release.yml](./.github/workflows/release.yml))
To run signed Release builds in GitHub Actions (either on-demand via **Actions → Run workflow** or automatically on pushing a `v*` tag), add four repository secrets under **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64`: Base64 string of your `.jks` keystore (`[Convert]::ToBase64String([IO.File]::ReadAllBytes("path\to\keystore.jks"))`)
- `KEYSTORE_PASSWORD`: Keystore password
- `KEY_ALIAS`: Release key alias
- `KEY_PASSWORD`: Release key password

The workflow uses **JDK 21** + **Android SDK 37**, runs `testDebugUnitTest` + `:app:lintVitalRelease` + `:app:assembleRelease`, verifies zero `INTERNET`/location permissions via `aapt2` and validates the V2/V3 signature via `apksigner`, and attaches the standalone `.apk` + `.sha256` directly to a published **GitHub Release** on the repository's **Releases** page (as well as uploading an Actions artifact).

### Step 6: Install on Your Phone
- **Via USB (`adb`):** Enable **Developer Options → USB Debugging** on your Android phone, verify `adb devices`, and run:
  ```bash
  adb install --user 0 -r app/build/outputs/apk/release/BoringLauncher.apk
  ```
- **Or Sideload:** Copy `BoringLauncher.apk` to your phone and open it with your file manager.

> **Switching from a `debug` build or another person's signature?** Android blocks in-place upgrades across different signing certificates. Export a backup first via **Settings → Backup & Restore → Export**, uninstall the old app, install your newly signed `BoringLauncher.apk`, and import your `.json` backup.

---

## Documentation Index

- [PROJECT.md](./PROJECT.md) — Architecture map, tech stack, done vs. pending overview
- [AGENTS.md](./AGENTS.md) — Standing documentation & privacy rules for contributors / AI threads
- [docs/REQUIREMENTS.md](./docs/REQUIREMENTS.md) — Functional specifications (`PD`, `B3`, `B4`)
- [docs/MINIMAL-MODE-PLAN.md](./docs/MINIMAL-MODE-PLAN.md) — Four-screen Minimal & Focus Mode design spec
- [docs/ROADMAP.md](./docs/ROADMAP.md) — Original phased build strategy
- [docs/NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md) — Active backlog & build specs
- [docs/PHASE-LOG.md](./docs/PHASE-LOG.md) — Detailed build-by-build engineering & verification log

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
| **Builds 14–16** | `v0.6.5`–`v0.6.8` | **Reference-Led Frosted Material:** Wallpaper-wide glass/ink polarity, shadow-free typography, per-pixel linear-light luminosity compression (`FrostedMaterialRenderer`) preserving spatial colour, coordinated wallpaper/dim snapshots, and NP-08 light-glass translucency tuning. |
| **Build 17** | `v0.7.0` | **Launcher Polish, Wallpaper Library & Drawer Folders:** Device-local SHA-256 wallpaper history (`Previous` + up to `24` `Favourites`), `LauncherSettings` icon entry into full-screen category/detail settings, direct-progress drawer/folder/predictive-Back motion, measured compact widgets, and Drawer `Folders` mode (`2×2`/`3×3`). |
| **Build 18** | `v0.8.0` | **Dock Expansion, Photo Slider, Analog Clocks, Folder Shapes & Rotary Dial:** `8` Phone / `11` Tablet dock slots, Photo Slider persisted index & `25%/50%/25%` tap zones, `6` new analog clock faces, `6` Android-inspired folder shapes, interactive `Rotary Dial` folder mode, and Shelf Battery icon + `free/total GB` storage + live Used RAM readout (`55/55` unit tests, `lintVitalRelease`, merged into `main`). |
| **Builds 19–20** | `v0.9.0`–`v0.9.1` | **Usage Intelligence & Status Pill Foundation:** Extracted independent `:utility:usage-intelligence` (90-day SQLite summaries) and `:utility:status-pill` (Regular-only cross-app capsule), added graphical **Usage Insights** widget (`Time`/`Opens`/`Rhythm`/`Trends`), and unified WindowMetrics capsule anchor/morph. |
| **Builds 21–34** | `v0.9.2`–`v0.9.15` | **Camera-Aligned Status Pill & Stability:** Rebuilt cutout-path-aligned camera head + unconnected theme-synced detail panel with deliberate `460/360ms` motion, optional Accessibility camera-area interaction, swipeable multi-activity paging, album art & transport controls, Android 17 `MetricStyle` clock timer/stopwatch support, Usage Insights chart spacing, and flicker-free drawer transitions. |
| **Build 35** | `v0.9.16` | **Rotary Inertia, Uninstall Fix, Usage Icons, Private Space & Paged Folders:** Added fidget-spinner inertia + touch-to-catch on Rotary Dial folders, fixed long-press app uninstall (`REQUEST_DELETE_PACKAGES` + `Intent.EXTRA_USER`), added mini app icons in Usage Insights `Time`/`Opens`, added Private Space to Drawer `Categories` & `Folders`, added theme-adaptive folder name pills, separated Home vs. Drawer icon sizing (`75%–125%`), and added swipe-paged folder previews with pagination dots and optional direct launch. |
| **Build 36** | `v0.9.17` | **Quick Actions Config, Pill Position Sliders, Drawer Drag & Sticky Activities:** Configurable 1–4 Quick Actions, Accessibility quick-off button, manual Status Pill X/Y/width controls, immediate Drawer hold menus + drag-to-Home across all 3 modes, Widget Stack drag-to-add, sticky Timer/Stopwatch/Recorder expansion, tap-to-open, and notification dismiss (`58/58` unit tests, `lintVitalRelease`). |
| **Build 37** | `v0.9.18` | **Biometric-Safe Ephemeral Lock, Shortcut Modal Fix & Link Notes Widget:** On-demand `WRITE_SECURE_SETTINGS` ephemeral Accessibility screen lock (~120 ms `disableSelf()` keeping GPay safe), `PinShortcutActivity` isolated taskAffinity/singleTop fix, and hybrid `Link Notes` widget (Home/Stack drag-drop shortcut capture + `Share → Save Link to BoringLauncher` + plain-text Copy All / Export, `63/63` unit tests). |
| **Build 38** | `v0.9.19` | **Camera Pill Quick Settings Tile, Payment-App Auto-Pause & CI Pipeline:** 1-tap `Camera Pill` QS tile (`CameraPillTileService`) + searchable **Auto-pause for payment apps** (auto-disables Accessibility before launching selected payment/banking apps from BoringLauncher and restores on Home resume), plus JDK 21 / Android SDK 37 GitHub Actions Release workflow (`65/65` unit tests, `lintVitalRelease`, signed Release installed on Pixel 8 User 0). |

> For full artifact hashes, verification notes, and per-build file lists, see [docs/PHASE-LOG.md](./docs/PHASE-LOG.md).

---

## One-Time Setup for Biometric-Safe Lock & Camera Pill Controls (No Root)

To enable **biometric-safe ephemeral double-tap lock**, the **1-tap `Camera Pill` Quick Settings tile**, and **Auto-pause for payment apps**, grant `WRITE_SECURE_SETTINGS` once. Both grants **persist across reboots and in-place updates** unless you uninstall the app, and you can turn **Wireless debugging / Developer options** back **OFF** right after.

### Option 1 (Preferred — On Phone, No Computer): Shizuku + aShell
1. Install **Shizuku** and **aShell** (from GitHub, F-Droid, or Play Store).
2. Enable **Settings → System → Developer options → Wireless debugging**.
3. Open **Shizuku → Start via Wireless debugging → Pairing**, tap **Pair device with pairing code**, enter the 6-digit code in the notification, and start Shizuku.
4. Open **aShell** and run:
   ```sh
   pm grant --user 0 com.susobhandash.boringlauncher android.permission.WRITE_SECURE_SETTINGS
   appops set --user 0 com.susobhandash.boringlauncher ACCESS_RESTRICTED_SETTINGS allow
   ```
5. Turn **Wireless debugging** and **Developer options** back **OFF** *(you can stop/uninstall Shizuku & aShell afterward)*.

### Option 2 (On Phone, No Computer): Termux (`android-tools`) or LADB
1. In **Termux**, run `pkg install android-tools` (or install **LADB**).
2. Open **Developer options → Wireless debugging** in split-screen, tap **Pair device with pairing code**, and run:
   ```sh
   adb pair 127.0.0.1:<PAIRING_PORT>
   adb connect 127.0.0.1:<DEBUG_PORT>
   adb shell pm grant --user 0 com.susobhandash.boringlauncher android.permission.WRITE_SECURE_SETTINGS
   adb shell appops set --user 0 com.susobhandash.boringlauncher ACCESS_RESTRICTED_SETTINGS allow
   ```
3. Turn **Wireless debugging** and **Developer options** back **OFF**.

### Option 3 (Computer via USB): Standard `adb`
Enable **USB debugging**, connect via USB, run the two commands, and turn **Developer options** back **OFF**:
```powershell
adb shell pm grant --user 0 com.susobhandash.boringlauncher android.permission.WRITE_SECURE_SETTINGS
adb shell appops set --user 0 com.susobhandash.boringlauncher ACCESS_RESTRICTED_SETTINGS allow
```

*(Note: Android blocks apps from granting `WRITE_SECURE_SETTINGS` to themselves without ADB/Shizuku/root. Separately, `ACCESS_RESTRICTED_SETTINGS` can also be enabled in **Settings → Apps → BoringLauncher → ⋮ → Allow restricted settings**.)*
