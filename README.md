# **I was bored, so I built a launcher. Then I got carried away — and broke out standalone widgets too.**

This repository contains an offline, privacy-first Android 14+ customization ecosystem built in Kotlin & Jetpack Compose:

- **BoringLauncher (`:app`)** — `com.susobhandash.boringlauncher` (`v0.9.46` / Build 65): 100% offline dual-mode launcher (**Regular** + **Minimal & Focus**), interactive dial folders, camera-aware Dynamic Island Status Pill, Left Shelf, built-in widgets (including animated Teddy Coffee Tracker & interactive **Buddy Playground**), and custom themes.
- **BoringWidgets (`:boring-widgets`)** — `com.susobhandash.boringwidgets` (`v0.13.0` / Build 13): **standalone** 100% offline Android widget suite bringing BoringLauncher's tested widgets, clocks, and self-contained theme/font engine to **any Android launcher** (HyperOS/MIUI Home, Smart Launcher, Pixel Launcher, Nova, BoringLauncher, and more).
- **BoringLink (`:boring-link`)** — `com.susobhandash.boringlink` (`v0.2.0` / Build 3): standalone LAN / private-VPN companion app in this same repository for local QR pairing, clipboard/link/file handoff, opt-in notifications/DND/call alerts, and launcher sync ([docs/boringlink/README.md](./docs/boringlink/README.md)).

### Get the Builds & APKs
- **Pre-built APKs & On-Demand CI Artifacts:** Download published Release APKs and `.sha256` checksums from [GitHub Releases](https://github.com/susobhandashpro/BoringLauncher/releases), or trigger on-demand signed APK builds directly from **Actions** via **[On-Demand & Tagged Release Build](./.github/workflows/release.yml)** (`target_app`: `all`, `boringlauncher`, `boringwidgets`, or `boringlink`) or **[BoringWidgets On-Demand Release Build](./.github/workflows/boring-widgets-release.yml)**.
- **Build, Sign & Install Locally (Launcher, Widgets & Link):** Step-by-step instructions to clone the repo, create your release keystore, compile APKs, and install via `adb` or sideloading are in **[docs/BUILDING.md](./docs/BUILDING.md)**.

---

## Meet **Buddy** — Your Interactive Office-Intern Mascot *(Flagship USP)*

<table>
  <tr>
    <td width="250" align="center" valign="top">
      <img src="docs/screenshots/Buddy_Mascot.jpg" width="230" alt="Buddy — BoringLauncher's pranky, coffee-addicted office intern teddy mascot in black Wayfarer sunglasses and a Vixeny Technologies hoodie" />
      <br />
      <sub><strong>Buddy</strong> · Isolated <code>:utility:buddy</code> Compose engine</sub>
    </td>
    <td valign="top">
      <strong>Not a static sticker — Buddy is a live, personality-driven office intern teddy</strong> built natively in Jetpack Compose Canvas (<code>100%</code> offline inside independent library module <code>:utility:buddy</code>):
      <ul>
        <li><strong>Widget &amp; True Behind-Widget Free-Roam:</strong> Play with him inside the resizable <strong>Buddy Playground</strong> widget (<code>BUDDY_PLAYGROUND</code>), or enable the <strong>Home screen roaming overlay</strong> so he wanders across your Home pages, <strong>sneaks behind placed widgets</strong> (<code>Hide &amp; Peek</code> / <code>Mischief</code> mode or 1-tap <em>"Sneak Behind a Widget Now"</em>), keeps all icons &amp; widgets clickable, and pretends to work when you open an app.</li>
        <li><strong>Live Coffee Tracker Sync:</strong> Pulls his tiny steel <em>davara-tumbler</em> out of his <strong>Vixeny Technologies</strong> hoodie to sip, breaks into a celebration party dance when you log a coffee on the animated <strong>Coffee Tracker</strong> widget, and drops his black Wayfarers into a grumpy pout if you undo or hit <code>0</code>.</li>
        <li><strong>6 Gestures &amp; Grumpy Naps:</strong> Tap his head (nose boop), tap his body (wave/peek), double-tap (excited dance), long-press &amp; drag (dangling hoodie pickup), swipe (fast dash), or shake (opt-in startle) — leave him idle and he curls up into <code>SLEEP</code> (and glares if disturbed!).</li>
        <li><strong>Battery-Safe &amp; 100% Offline:</strong> Ticks strictly while Home is visible in Regular mode (<code>Calm</code>, <code>Balanced</code>, <code>Hyper Intern</code>), disappears in Minimal &amp; Focus mode, scales identically (<code>75%–165%</code>) across widget and free-roam, and celebrates 5 offline occasions (New Year, Rainy-day coffee, Winter snowballs, Birthday, Vixeny Anniversary).</li>
      </ul>
      <p><a href="./docs/BUDDY-MODULE-PLAN.md">Read the full <code>:utility:buddy</code> architecture &amp; gesture guide →</a></p>
    </td>
  </tr>
</table>

---

## Objective

Build a fast, cohesive, genuinely customizable Android Home & widget experience that never depends on cloud accounts, telemetry SDKs, hidden trackers, or invasive Accessibility hacks — and keep **BoringWidgets** self-contained so users on *other launchers* can enjoy the same signature typography, smoked glass aesthetics, clocks, and daily productivity tools without switching their default launcher.

---

## Why BoringLauncher & BoringWidgets?

I started **BoringLauncher** as a personal experiment for my own daily use, pulling together the best ideas from launchers and widget packs across Android while stripping out the compromises I hated:

- **Privacy without guesswork:** Both **BoringLauncher** and **BoringWidgets** are strictly **100% offline** — `INTERNET` and location permissions do not exist in their manifests. Nothing leaves your device.
- **No Accessibility permission required for core features:** You shouldn't have to hand full Accessibility screen-reading to an app just to double-tap lock your screen, track habits, or gate distracting apps. Screen lock uses minimal `<force-lock />` Device Admin and App Lock uses Usage Access.
- **Two launchers in one (no separate apps needed):** Switch instantly — or automatically on a time/charging rule — between a richly styled **Regular Mode** and a calm, distraction-free **Minimal & Focus Mode**.
- **Standalone cross-launcher widgets (`BoringWidgets`):** Carrying BoringLauncher's themes (`Nothing`, `Minimalist`, `Material`, `Fluid Expressive`, `Frosted`, `Neon`) and custom fonts (`Doto`, `Poppins`, `Montserrat`, `Space Grotesk`, `Space Mono`) directly inside `:boring-widgets` means every widget keeps its visual identity even inside MIUI/HyperOS Home, Smart Launcher, or Pixel Launcher.
- **Why Open Source instead of the Play Store:** Play Store distribution forces restrictive workarounds and permission compromises. Keeping everything open source puts full control, inspectability, and self-signing in your hands.

---

## Launcher Features & Screenshots (`BoringLauncher`)

### Highlights
- **Regular Mode:** Independent phone (`up to 12 rows`, `8` dock slots) and tablet (`up to 14 rows`, `11` dock slots) grids with orientation-scoped saved Layout Profiles, up to `8` Home pages, drag-and-drop pinning, **Left Shelf (`-1` Page)** (Calendar Agenda, Notification previews, Notes, Battery/Storage/RAM stats, Recent Apps, hosted `AppWidgetHost` slots), and **Interactive Folders** (`12` shapes, `7` backgrounds, paged previews, plus an **inertia-driven Rotary Dial** cover).
- **Smart App Drawer:** Curved `A–Z` scrub rail, adaptive `Categories` pager, `2×2`/`3×3` `Folders`, `Hidden` apps, and Android 15+ **Private Space** integration.
- **5 Visual Surface Styles & Built-in Theme Engine:** **Minimalist**, **Material**, **Fluid Expressive**, **Frosted** (wallpaper-backed live blur + automatic polarity contrast), **Neon**, 3rd-party icon packs, `13×13` dark-puck Nothing LED icon styling, bundled `Doto` / `Space Grotesk` / `Space Mono` / `Montserrat` / `Poppins`, and offline wallpaper rotation (SAF local folders, Muzei/Backdrops, `24`-slot local history).
- **Camera-Aware Unified Status Pill (`:utility:status-pill`):** Regular-mode-only Dynamic Island capsule with idle ring, ongoing pill, almost-full-width expanded card, and Android 16+ `Notification.ProgressStyle` support for timers, media, calls, charging, and deliveries.
- **Minimal & Focus Mode + Unified Backup:** 4-screen matte AMOLED/Eggshell shell with Stopwatch, Quick Scratchpad, Top-3 Daily Checklist, shared-PIN App Limits, Timed Focus sessions, Smart Auto-Rules, and single `.json` backup/restore across phone and tablet layouts.

### Launcher Screenshots

| Light Frosted + Expanded Pill | Dark Frosted + Rotary Dial | Neon Glow + Compact Pill | Material Dynamic Palette |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/Widget_PhotoSlider_AppInsights_Folders_StatusPill.png" width="210" alt="Light Frosted Home with Status Pill, Photo Slider, Rotary Dial, and Usage Insights" /> | <img src="docs/screenshots/Frosted_Theme.png" width="210" alt="Dark Frosted Home" /> | <img src="docs/screenshots/Neon_Theme.png" width="210" alt="Neon Theme Home with Compact Status Pill" /> | <img src="docs/screenshots/Material_Theme.png" width="210" alt="Material Theme Home" /> |

| Left Shelf (`-1` Page) | Usage Rhythm & Next Wallpaper | Unified Settings Hub |
| :---: | :---: | :---: |
| <img src="docs/screenshots/Shelf.png" width="240" alt="Left Shelf with Briefing, Notifications, Quick Notes, and System Utilities" /> | <img src="docs/screenshots/Usage_Analytics.png" width="240" alt="Usage Insights Rhythm tab and Next Wallpaper widget" /> | <img src="docs/screenshots/BoringLauncher_Settings.png" width="240" alt="BoringLauncher Settings" /> |

| A–Z Curved Scrub Rail | Adaptive Categories Sheet | Paged `3×3` Drawer Folders | Private Space in Folder View |
| :---: | :---: | :---: | :---: |
| <img src="docs/screenshots/A-Z_Drawer.png" width="210" alt="A-Z Drawer with curved alphabet scrub rail" /> | <img src="docs/screenshots/Category_Drawer.png" width="210" alt="Categories Drawer View" /> | <img src="docs/screenshots/Folder_Drawer.png" width="210" alt="Folder Drawer View with pagination dots" /> | <img src="docs/screenshots/Material_Theme_Drawer_Private_Space.png" width="210" alt="Private Space folder inside Drawer Folder View" /> |

| Minimal Clock & Sound (Light) | Usage, App Limits & Focus Setup | Active Focus Mode (AMOLED Dark) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/Focus_Home.png" width="240" alt="Minimal Mode Clock and Sound screen" /> | <img src="docs/screenshots/Focus_Mode.png" width="240" alt="Minimal Mode Usage, Limits, and Focus setup" /> | <img src="docs/screenshots/Minimal_Focus_Active.png" width="240" alt="Active Focus session with wavy progress bar" /> |

---

## Widget Features & Screenshots (`BoringWidgets` · Standalone)

[`boring-widgets`](./boring-widgets) packages **17 standalone offline widgets** (`v0.13.0` / Build 13, Android 14+) that run natively inside **any Android Home launcher**:

### Highlights
- **Cross-Launcher Theme & Font Engine:** Self-contained 6-theme cards (**Nothing**, **Minimalist**, **Material**, **Fluid Expressive**, unified **`18%` smoked Frosted** glass with high-contrast white text, **Neon**) and bundled **Doto**, **Poppins**, **Montserrat**, **Space Grotesk**, **Space Mono**, and **System** fonts rendered reliably across launchers (bypassing Android `RemoteViews` cross-package Roboto fallback), with live Compose **My Widgets** & **Discover** dashboards.
- **16 Analog & 11 Digital Clock Faces:** Full visual parity with BoringLauncher — Analog faces (`Swiss Dial`, `Pure Dot`, `Glyph Dial`, `Bauhaus Pop`, `Aero Chrono`, `Rams Dial`, `Jelly Bloom`, `Eclipse Dial`, `Disco Gold`, `Bold Dial`, `Orbit Pop`, `Memphis Pop`, `Cushion Chrono`, `Chrono Rings`, `Skeleton Pulse`, `Radar Sweep`) and Digital faces (`Soft Digits`, `Big Stack`, `Split Bar`, `NDot Matrix` in `Doto`, `Retro 7-Seg`, `Pop Sticker`, `Cyber HUD`, `Dayline`, `Bold Day`, `Bubble Time`, `Handwritten`) with tap-to-open system Clock.
- **Daily Productivity, Notes, Photos & Coffee:**
  - **Calendar:** Fixed 7-column layout, **Grid | Strip | Agenda** direct tabs, explicit `‹` / `›` week navigation buttons on Strip mode (avoiding launcher swipe conflicts), vivid Today & Selected highlights, bottom selected-date event bar, and compact 1-row Strip support.
  - **Habit Tracker:** Up to 8 named daily habits per widget with independent ✓ / ✕ / undo toggles, streaks, and 7-day dot history.
  - **Coffee Tracker:** Add people or coffee types with a single text input; cards auto-arrange side-by-side when wide and stack vertically when tall; each card taps independently with last-tap time, per-card undo, and a brief teddy-holding-coffee celebration sticker.
  - **Link Notes & Quick Notes:** Save links via Android Share (`Save to Link Notes`) or type links/quick notes in the editor, tap to open URLs directly, and copy in 1 tap.
  - **Photo Slider:** Pick a local folder, tap left/right edges to flip photos, and open a swipeable full-screen viewer.
  - **Checklist, Tap Counter & Daily Quote:** Always-reachable `+ Add` Compose editors, UUID-preserved completions, `1×1`–`2×2` Tap Counter, and 30 curated quotes + custom mantras.
- **Controls, Contacts, Budget, Media, Insights & Stack:**
  - **Volume Slider** & **Control Grid:** Direct Media/Ring levels, step buttons, Torch, Ringer cycle, direct Ring/Vibrate/Silent/DND quick toggles, and Brightness controls scaling down to `1×1` / `2×1` bars.
  - **Priority Contacts:** Pick or enter contacts with direct 1-tap Call/Dial, SMS, and Email buttons on the Home widget.
  - **Screen-Time Budget & Usage Insights:** Today's foreground usage vs. daily goal gauge alongside multi-tab `Time` / `Opens` / `Rhythm` / `Trends` 90-day local charts.
  - **Music Player:** Live playback controls, artwork/player linking without idle session hijacks, direct target app launch on card tap, and clean progress bars (`1×1`, `2×1`, up to `4×3`).
  - **Widget Stack:** Compose-configured container combining **built-in BoringWidgets and installed 3rd-party Android widgets** inline on Home or in an expanded live pager.
- **Add-Widget Drawer Previews & Compact Resizing:** Visual rounded-glass thumbnails (`previewLayout` + `previewImage`) in launcher widget pickers and compact resize support (`48dp`–`96dp`) below `2×2` (`1×1`, `1×2`, `2×1`).

### Standalone BoringWidgets Screenshots

| Phone (`BoringLauncher` Host · Build 10) | Tablet Stack (Google Widget), Clocks & Media (`Xiaomi Pad 7` · Build 11) | Tablet Quote, Insights & Checklist (`Xiaomi Pad 7` · Build 11) |
| :---: | :---: | :---: |
| <img src="docs/screenshots/BoringWidgets_Phone_Controls_Habits_Quote.png" width="215" alt="Control Grid, Volume, Checklist, Habits, Tap Counter, and Daily Quote on Pixel 8" /> | <img src="docs/screenshots/BoringWidgets_Tablet_Stack_Clocks_Media.png" width="250" alt="Volume, Stack hosting a 3rd-party Google YouTube widget, Habits, NDot Matrix Digital Clock, Control Grid, Orbit Pop Analog Clock, Media Player, and Calendar on Xiaomi Pad 7" /> | <img src="docs/screenshots/BoringWidgets_Tablet_Quote_Insights_Checklist.png" width="250" alt="Unified 18% Frosted Daily Quote, Usage Insights Time/Opens/Rhythm/Trends, Tap Counter, and Checklist on Xiaomi Pad 7" /> |

---

## Permissions & Privacy Transparency

Both **BoringLauncher** and **BoringWidgets** request optional permissions only when you turn on the corresponding feature:

| Permission / Service | App(s) | Why Used | Required? |
| --- | --- | --- | --- |
| Default Home Role (`ROLE_HOME`) | BoringLauncher | Act as your device launcher & unlock Android 15+ Private Space access | Optional |
| Notification Listener | Both | Media Player active sessions/controls, launcher notification cards/previews, Status Pill signals, and interactive `ACTION_TIME_TICK` for custom Digital Clock fonts | Optional |
| Device Admin (`force-lock`) | BoringLauncher | Double-tap / Lock button screen lock without Accessibility (keeps banking apps unblocked) | Optional |
| Accessibility Service (`BoringAccessibilityService`) | BoringLauncher | **Off by default.** Optional ephemeral biometric-safe lock (`WRITE_SECURE_SETTINGS` via ADB), camera-cutout Status Pill interaction, or notification-shade pull-down (`canRetrieveWindowContent="false"`, zero screen reading) | Optional |
| Usage Access (`PACKAGE_USAGE_STATS`) | Both | Foreground time summaries, Usage Insights widget & BoringLauncher App Lock | Optional |
| Display Over Other Apps (`SYSTEM_ALERT_WINDOW`) | BoringLauncher | Outside-launcher App Lock PIN overlay & Status Pill overlay | Optional |
| Notification Policy (`ACCESS_NOTIFICATION_POLICY`) | Both | Switching ringer mode to Silent or toggling Do Not Disturb directly | Optional |
| Direct Call (`CALL_PHONE`) | BoringWidgets | Optional 1-tap direct calling in Priority Contacts (defaults to dialer if ungranted) | Optional |
| Read Calendar (`READ_CALENDAR`) | Both | Today's events / Agenda views on Left Shelf & BoringWidgets Calendar | Optional |
| Modify System Settings (`WRITE_SETTINGS`) | BoringWidgets | Optional Dim / Bright / Auto brightness tiles in Control Grid | Optional |
| Alarms & Reminders (`SCHEDULE_EXACT_ALARM`) | BoringWidgets | Optional minute-accurate custom-font Digital Clock updates when Notification Access is off | Optional |
| Bind AppWidgets (`BIND_APPWIDGET`) | Both | Hosting 3rd-party widgets inside Shelf / Widget Stack containers | Optional |
| Hidden Profiles (`ACCESS_HIDDEN_PROFILES`) | BoringLauncher | Discover and toggle Android 15+ Private Space apps | Install-time |
| **Internet / Location** | **Both** | **Never requested** *(WorkManager transitively merges unused `ACCESS_NETWORK_STATE` only)* | **Never** |

*(For optional companion sync permissions, see [docs/boringlink/PERMISSIONS.md](./docs/boringlink/PERMISSIONS.md).)*

---

## Known Limitations & Important Notes

1. **Google Pay (GPay) / Banking Apps & Accessibility Permission:**
   - Payment apps (notably **Google Pay**) monitor active Accessibility Services and `debug`-signed builds. BoringLauncher does **not** require Accessibility for core use — keep `BoringAccessibilityService` disabled unless explicitly needed, and always build/install a **signed Release APK** ([docs/BUILDING.md](./docs/BUILDING.md)) for daily-driver use.
   - Confirmed GPay compatibility from BoringLauncher **`v0.9.31` (Build 50)+** when applying the one-time ADB commands in [docs/BUILDING.md](./docs/BUILDING.md#one-time-setup-for-biometric-safe-lock--camera-pill-controls-no-root) and toggling the **Status Pill (`Camera Pill`)** Quick Settings tile OFF before paying.
2. **Third-Party Launcher Frosted Blur Limit (`BoringWidgets`):**
   - **BoringLauncher** runs inside its own Home window and therefore renders genuine per-pixel behind-widget wallpaper blur. Standard Android `AppWidgetProvider` (`RemoteViews`) widgets cannot access another launcher's behind-widget pixels or screen coordinates across third-party hosts, so standalone `BoringWidgets` renders a smooth `18%` translucent smoky glass veil with high-contrast white ink and specular diagonal rims instead.
3. **Custom-Font Digital Clocks Across Launchers (`BoringWidgets`):**
   - Android drops bundled `@font/*.ttf` XML attributes inside external launchers' `<TextClock>` views. BoringWidgets renders BoringLauncher's **11** bitmap Digital Clock faces (`NDot Matrix`, `Retro 7-Seg`, `Bubble Time`, etc.) whenever **Notification Access** or **Alarms & reminders** (`SCHEDULE_EXACT_ALARM`) is enabled, and safely falls back to native OS `<TextClock>` fonts otherwise so time never freezes under battery restrictions (HyperOS `SmartPower` / Doze).
4. **Widget Stack Swiping on External Launchers:**
   - Built-in stacks inside BoringLauncher swipe directly on Home. Because Android `AppWidgetHost` / third-party launchers own horizontal Home page swipes, standalone `BoringWidgets` Stack cards navigate via capsule `‹` / `›` buttons inline on Home or full horizontal swipe inside the expanded Live Stack screen.
5. **Status Pill & Platform Limits:**
   - Without optional Accessibility-overlay mode, Android constrains interactive overlay windows below the system status bar. Android also suppresses overlays on lock screens, AOD, DRM/protected video, and fullscreen immersive playback.
6. **Device Admin Lock, Private Space & Insights Window:**
   - Device Admin `lockNow()` may require your PIN/pattern/password on next unlock depending on ROM policy. Android limits Private Space (`ROLE_HOME`) to whichever launcher is currently default. Usage Insights collects 90-day local summaries going forward once enabled rather than reconstructing pre-install history.
7. **OS Requirement:** Both apps require **Android 14 (API 34) or newer** (`targetSdk = 36`, `compileSdk = 37`).

---

## Device Compatibility & Community Testing

### Currently Exercised Configurations
- **Pixel 8 (Android 16–17):** Primary daily validation for **BoringLauncher** (Regular, Minimal & Focus, Status Pill, Folders, Shelf, Backup) and standalone **BoringWidgets**.
- **Xiaomi Pad 7 (HyperOS `OS3.0` / Android 16):** Tablet grids/reflow testing for **BoringLauncher** and standalone **BoringWidgets** across **MIUI/HyperOS Home** and **Smart Launcher**. *(Keep MIUI/HyperOS **Install via USB** enabled in Developer Options when installing via ADB.)*

How do BoringLauncher or BoringWidgets work on your device or launcher? [Share a report on GitHub Issues](https://github.com/susobhandashpro/BoringLauncher/issues/new):

```text
Device model & Android / OS version:
App & build tested (BoringLauncher / BoringWidgets / BoringLink + version):
Host launcher tested (for BoringWidgets — e.g. Pixel Launcher, HyperOS Home, Smart Launcher, Nova):
Permissions granted/denied (Notification Access, Alarms & reminders, Usage Access, etc.):
BoringLauncher Accessibility service (enabled or disabled + GPay/banking result if tested):
What worked smoothly:
What broke or looked off (include widget sizes or steps to reproduce):
```

Please keep personal account info, notification text, and backup files private when posting reports.

---

## Documentation Index

- [LICENSE](./LICENSE) — Apache License 2.0 (`Copyright 2026 Susobhan Dash`)
- [PRIVACY.md](./PRIVACY.md) — Offline & zero-telemetry privacy commitment
- [CONTRIBUTING.md](./CONTRIBUTING.md) — Build, lint/test checks & contribution guidelines
- [docs/BUILDING.md](./docs/BUILDING.md) — Clone, keystore generation, Release/Debug APK builds & ADB install instructions
- [PROJECT.md](./PROJECT.md) — Architecture map, tech stack, and done vs. pending summary
- [AGENTS.md](./AGENTS.md) — Standing documentation & privacy rules for contributors / AI threads
- [docs/REQUIREMENTS.md](./docs/REQUIREMENTS.md) — Functional specifications (`PD`, `B3`, `B4`)
- [docs/MINIMAL-MODE-PLAN.md](./docs/MINIMAL-MODE-PLAN.md) — Four-screen Minimal & Focus Mode design spec
- [docs/ROADMAP.md](./docs/ROADMAP.md) — Phased project roadmap
- [docs/NEXT-BUILD-CHECKLIST.md](./docs/NEXT-BUILD-CHECKLIST.md) — Active backlog & build specs
- [docs/PHASE-LOG.md](./docs/PHASE-LOG.md) — Complete build-by-build engineering changelog & APK checksums
- [docs/BUDDY-MODULE-PLAN.md](./docs/BUDDY-MODULE-PLAN.md) — Isolated `:utility:buddy` companion module architecture & gestures spec
- [docs/BORING_WIDGETS_FEASIBILITY.md](./docs/BORING_WIDGETS_FEASIBILITY.md) — Standalone BoringWidgets design notes & host matrix
- [docs/boringlink/README.md](./docs/boringlink/README.md) — Optional **BoringLink** companion app setup, permissions & protocol
