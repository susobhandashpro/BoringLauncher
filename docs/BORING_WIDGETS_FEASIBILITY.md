# BoringWidgets · feasibility and delivery history

> **BoringWidgets · 30 December 2026** — [Gemini handoff](BORING_WIDGETS_GEMINI_HANDOFF.md). Build 7 is installed with open owner-reported defects. Continue in the existing BoringWidgets worktree. The standalone module is untracked. Build 8 has not started.


## Historical baseline · 0.1.0 (1)

**Installed on Pixel 8, API 37. Owner testing pending.** BoringLauncher was the active Home at installation. No widgets were placed, no special access was granted and the lab was not launched by the developer. No launcher has passed runtime acceptance. These are experiments, not approved reductions to the original feature set.

## Start here

Open BoringWidgets once. On Home open the widget picker and search for **BoringWidgets** to distinguish the standalone pack from similarly named built-ins. Use a spare page. Start with Stack and Rotary volume. System pin requests are available only on hosts advertising pin support.

For each probe, place a second copy, resize both ways, rotate, return after process recreation and reboot, then remove just one copy. Record launcher name/version, Android API, dimensions, a screenshot with private details hidden, interaction outcome and timing. Compare beside the original with the same stream, clock time or metric where possible. Check TalkBack, large fonts and touch targets, especially the compact Insights controls. Repeat on Pixel Launcher, Nothing, One UI and third-party hosts as available. No host results, runtime memory measurements, battery samples or screenshot comparisons yet.

## Probes and acceptance checks

Source paths below are relative to app/src/main/java/com/susobhandash/boringlauncher unless noted. Lab files are in boring-widgets/src/main/java/com/susobhandash/boringwidgets. All six providers allow horizontal and vertical resizing. Target cells are initial hints.

| Probe | Original behavior and implementation | Build 1 and what to check |
|---|---|---|
| Rotary volume 2×3 | ui/widgets/HomeControls.kt and ui/minimal/MinimalClockSoundScreen.kt, MinimalSoundController.kt. Home 2×2, Media/Ring, touch slop before 135° to 405° drag, endpoint and step haptics, accessibility increments, hold for Home options. | Dial.kt renders a 256² ARGB face (256 KiB) with separate stream and ± actions. Tap the face for the continuous dialog. Check two different streams, hardware keys while open, rapid steps, mute, fixed volume and policy blocks. Ring changes may restore normal ringer mode. External changes while closed can be stale until an action, lab resume, resize or inexact 30-minute update. No direct drag on Home demonstrated. |
| Stack 3×3 | ui/widgets/WidgetStackCard.kt uses HorizontalPager, settled-page feedback and overlay dots. Room stores ordered built-ins and hosted AppWidget IDs. | Stack.kt uses StackView and three RemoteCollectionItems layouts. Try vertical swipes and taps inside Clock, Counter and Checklist. Tab and child taps save selection. Swipe-only selection is host-local and may reset on refresh. Test clock format, increment/reset and each checkbox independently. No external widget nesting, reordering or horizontal parity established. |
| Usage insights 4×3 | ui/widgets/UsageInsightsWidgetCard.kt and utility/usage-intelligence UsageInsightsContent.kt, UsageHistory.kt. Time, Opens, Rhythm, Trends, local hourly summaries. | Insights.kt reuses the actual SQLite history and collector, Doto, chart colors, share ring, up to ten scrollable ranks, hourly and daily charts. Try denied, grant then enable, empty, refresh, Today/7d/30d, revoke and pause. Check for stale data after revocation and midnight/time-zone changes. Labels/icons depend on package visibility. A 160² ring plus ten 48² icons is about 190 KiB raw. Bar chart 384×104. Refresh on host update (~30 min requested), resume and tap, collection gated for 30s or 5s manual. Library worker every six hours while enabled, initial backfill up to three days, 90-day retention on ingestion. Clear pauses and removes local summaries. Budget and enforcement are separate. |
| Media player 4×2 | data/media/MediaPlaybackController.kt uses ShelfNotificationTracker access and per-session callbacks. | Media.kt uses a separate system-bound notification listener. Optional broad access, no notification content processing. Playing first, tap artist to cycle by player package. Test two players, supported buttons, track changes, embedded art (192px max edge), paused/ended sessions, reconnect and revocation. Progress is an event snapshot. Seek, URI covers, app launch and distinct sessions in one package remain open. |
| Swiss clock 2×2 | ui/widgets/ClockWidgetFaces.kt draws the Swiss marks, hands and date in Compose. | Native AnalogClock with light/dark vectors, custom hands and TextClock date. Check red seconds cadence, resize, light/dark and time zone. No app-side ticking. Other faces and live dot typography pending. |
| Control grid 3×1 | ui/widgets/HomeControls.kt maps Torch, Lock, Minimal, Wallpaper, Ring, Vibrate, Silent, Volume, Internet, Wi-Fi, Bluetooth, Airplane, NFC, Display, Battery, Sound, Apps, Access and Settings. | Native intents for Wi-Fi and volume panels and Bluetooth settings, with Settings fallback. Check actual destination and return. Direct torch, ringer, consent and state feedback pending. Minimal and wallpaper refer to launcher features. Next Wallpaper excluded. |

## Audit and boundaries

- Local main and remote HEAD were 3d3843aa9a8a85f8af67b51d98dbd3cb09d76081. Separate worktree on experiment/standalone-widgets. Launcher 0.9.42 (61), Link 0.2.0 (3). The existing release workflow handles both, with signing and privacy checks. No release or CI changes.
- Link has its own network-enabled app, foreground service, tiles, notification listener, share activities and utility/link-contract. Launcher exposes a signature-protected BoringLinkSyncProvider. The lab has no bridge, app dependency, sync permission, shared runtime data or requirement to install either app. Only usage-intelligence is reused as a project dependency. The Doto font is copied for the experiment.
- LauncherEntities.kt defines 19 built-in types. Checklist is a Shelf feature in Build51Widgets.kt. BuiltinWidgets.kt and LauncherWorkspaceRepository.kt confirm typed Scribble notes in Room. PhotoSliderWidget.kt uses quarter-width previous/next taps with a central double tap. Search, Quick Actions, Ringer, Scribble, Link Notes, Photo Slider, Budget, standalone Tap Counter, Habit Tracker, Calendar, Priority Contacts and Daily Quote remain future ports.
- ClockStyle has 11 digital and 16 analog options, including NDot Matrix and Glyph Dial beyond the README counts. Other analog options are Pure Dot, Bauhaus Pop, Disco Gold, Aero Chrono, Bold Dial, Orbit Pop, Jelly Bloom, Memphis Pop, Cushion Chrono, Rams Dial, Chrono Rings, Eclipse Dial, Skeleton Pulse and Radar Sweep. SurfaceStyle defines Minimalist, Material, Fluid Expressive, Frosted, Neon and Nothing. Dark cards, Doto and the adaptive Swiss face are limited samples. No wallpaper blur or six-theme parity claim.
- LabProvider.kt serializes actions off the main thread with goAsync, uses explicit per-instance intents, restricts mutable fill-ins to collection actions, and deletes per-ID state on removal. No polling loop, exact alarm or custom foreground service. Host bitmap limits, redraw latency, lifecycle and independent host behavior require measurements. Review any permanent interaction changes with the owner.
- [RemoteViews](https://developer.android.com/reference/android/widget/RemoteViews) lists native clock and collection views. [Collection widgets](https://developer.android.com/develop/ui/views/appwidgets/collections) document templates and inline collections. [MediaSessionManager](https://developer.android.com/reference/android/media/session/MediaSessionManager) documents listener-based access. These APIs establish implementation options. Runtime acceptance remains separate.

## Build evidence

Android Studio JBR 25, SDK 37, min 34, target 36. Offline Gradle wrapper with --max-workers=3. Baseline :app:assembleDebug :boring-link:assembleDebug succeeded. Final :boring-widgets:assembleDebug :app:assembleDebug :boring-link:assembleDebug succeeded. No unit, lint, instrumentation or interaction tests run. aapt2 dump badging and xmltree verified six receivers, four ABIs and no INTERNET, ACCESS_NETWORK_STATE or LINK_SYNC. Audio modification and Usage Access are declared. WorkManager contributes wake lock, boot and foreground-service permissions. apksigner verified Android Debug v2. ADB install succeeded and package manager reported com.susobhandash.boringwidgets versionCode 1. Build hash and size in PHASE-LOG.md. No launcher or Link package was installed.

## Owner QA after Build 1 installation

Pixel 8 feedback supersedes the initial pending status for these observations only. Rotary drag works in the popup, not on Home. With no playback, tapping Media produced no visible result. Insights was visually close to BoringLauncher. The three text-only control shortcuts opened their system destinations. Selection, icons and a default player are outstanding. No stack, clock, lifecycle or other host acceptance reported.

### Stack acceptance correction

The intended stack is an interactive, user-composed horizontal pager on Home like WidgetStackCard.kt. LauncherWorkspaceRepository supports built-ins, Android AppWidget IDs and moving existing widgets into a stack. Build 1 demonstrates only a fixed native collection. Neither horizontal paging nor arbitrary widget selection is implemented. The owner clarified intent without reporting a stack runtime result. Check host gesture routing separately from the ability to bind and display other providers. No fallback accepted.

## Build 2 · 0.2.0 (2) · Pixel 8 install only

The section above describes Build 1. Build 2 keeps the same six receiver identities and replaces the dial interaction. No listener, usage, widget-binding or settings access was granted during delivery.

### Interaction research

Public product descriptions reviewed, without installing or inspecting competitors’ private code. [Glass Widgets by JustNewDesigns](https://play.google.com/store/apps/details?id=com.jndapp.glass.widgets) describes tapping to customize and a mix of toggles and shortcuts. [Everything Widgets](https://play.google.com/store/apps/details?id=com.jndapp.nothing.widgets.pack) advertises one-tap Quick Settings including Wi-Fi, Bluetooth controls, and player controls. Neither listing establishes an inline rotary gesture, an arbitrary horizontal stack or a direct Wi-Fi state change on a stock Pixel. [Another Glass Widgets pack](https://play.google.com/store/apps/details?id=com.levelpulse.glasswidgets) explicitly describes settings fallback for restricted actions. Android restricts [Wi-Fi](https://developer.android.com/reference/android/net/wifi/WifiManager#setWifiEnabled(boolean)) and [Bluetooth](https://developer.android.com/reference/android/bluetooth/BluetoothAdapter#enable()) for ordinary apps at this target. Neither is included as a pretend direct control.

[Action Launcher](https://play.google.com/store/apps/details?id=com.actionlauncher.playstore) offers stacks at launcher level. [Stackpad](https://play.google.com/store/apps/details?id=com.skerryapps.stackpad) describes representing third-party widgets as pictures, forwarding taps and using optional Accessibility for swipe recognition. Its disclosure notes no internal scrolling. No Accessibility service, synthetic taps or overlay added here.

[Widget gestures](https://developer.android.com/develop/ui/views/appwidgets/overview) cover tap and vertical swipe. SDK 37 RemoteViews exposes clicks and collection scrolling, no public arbitrary motion-event listener. [RemoteViews](https://developer.android.com/reference/android/widget/RemoteViews) supports nesting XML layouts through addView. DrawInstructions cannot nest with classic layouts. These facts do not establish cross-package interaction reliability. [AppWidgetHost](https://developer.android.com/develop/ui/views/appwidgets/host) supports user-approved binding. Build 2 tests these as separate capabilities.

### Owner checks and limitations

1. Stack — tap ＋ or open Edit stack in the lab. Until edited, the original vertical collection remains. Add widget lists personal-profile Home providers and removed sample cards. Choose one of our widgets and a third-party one, complete Android binding and any setup, then reorder. Each stack uses a separate host ID. Removing a hosted instance deletes that instance's binding. The stack itself cannot be added recursively.
2. Live view — select a page and swipe left/right or use Previous/Next. This is an Activity with live AppWidgetHostViews. Gestures inside a child may compete. On Home a composed stack uses arrows and the page count opens Live view. Direct horizontal swiping on Home remains unresolved. BoringLauncher's own native stack continues to support it.
3. Inline experiment — enable Try inline on Home for a third-party page only if comfortable showing its content and actions on Home. Own providers default on. HostedStack.kt requests the latest Android-supplied RemoteViews without disk capture. A listening host runs only in the expanded Activity. External updates can be stale until navigation, returning from the editor or lab refresh. Nested collections, dimensions, tap routing, bitmap limits and host-side inflation failures need testing. If content fails, turn off inline through the lab editor and compare the live version. No broad compatibility claim.
4. Volume — choose Media/Ring then tap the track. Compact and wide use up to 7 and 11 positions with exact ± steps. Test external key changes, mute and endpoint policy. While the process survives, settings and ringer notifications can refresh the display. No permanent service or polling. DialActivity removed.
5. Control grid — tap gear. Three compact and up to six tall slots. Flashlight, mute, media ±, ringer cycle, manual brightness ± and adaptive brightness. Modify system settings access is optional for brightness. Manual steps require adaptive mode off. Android may skip silent. Flashlight follows CameraManager callbacks and can turn off on process exit or camera contention. See [CameraManager](https://developer.android.com/reference/android/hardware/camera2/CameraManager#setTorchMode(java.lang.String,%20boolean)). DND is not a global toggle in this build.
6. Media — tap the body to choose a launchable app, then tap again to open it even with no session. Change default or playback source from the dashboard. Verify transport buttons separately, missing app recovery and multiple widget instances.

Offline combined debug assembly passed after correcting a non-public provider metadata reference. aapt2 verified identity, ABIs, six providers and offline manifest. apksigner verified signer continuity. Installed Build 1 hash matched the previous artifact before adb install -r. Package manager returned versionCode 2. Runtime, visual acceptance, unit tests and lint pending.

### Build 2 owner QA · Pixel 8

The owner confirmed direct volume taps, flashlight, mute, ringer and launching the selected default player. Spotify and Calendar were added successfully. Inline display and chevron navigation appeared to work. Horizontal swiping worked only in the expanded view and failed on Home. Child actions, automatic refresh, resize, persistence and other launchers remain unconfirmed. No final interaction compromise approved.

## Build 3 · v0.3.0 (3) · Nothing

**Scope.** The dark Nothing treatment applies to Volume Slider, Control Grid and Music Player. Stack, Insights and Swiss Clock retain their Build 2 styling. No new permissions, schema changes or style-selection UI.

**Architecture.** WidgetStyle.kt is the per-instance selection point. For now every ID resolves to one immutable set of VolumeRenderer, GridRenderer and PlayerRenderer implementations. Future styles can supply different XML layouts, artwork and sizing from the same volume, control and player state. Providers retain Android access, action dispatch, per-ID preferences and pending intents. Layout names differ from Build 2 to force fresh inflation. Shared bw_ colors and surfaces use matte #0D0D10, white, silver and #D71921. Doto, Space Grotesk and Space Mono are bundled with the OFL notice. Artwork stays local.

**Owner acceptance on Pixel 8 (pending)**

1. Check existing widget positions and saved choices after the update. Compare each standalone widget with its launcher-native equivalent on the same wallpaper. Resize while active and after returning from settings.
2. Volume uses a rounded heavy Doto reading and a segmented tap meter. Try Media and Ring, minimum, maximum and step buttons. Check muted, silent and vibrate states. Compact and wide use up to 7 and 11 targets respectively. The wide layout starts at a reported 228 × 132 dp. Compact targets can be smaller than 48 dp.
3. The grid uses hand-fitted 13 × 13 LED masks, active red pucks and a lower white marker. Check torch, mute and the three ringer glyphs. Open the gear, change a slot, cancel and save separately. A populated second row appears at 100 dp reported height. Captions appear at 100 dp with one row and 164 dp with two. Each 144² ARGB image is 81 KiB, reused across layouts with a bounded 16-entry cache.
4. Music uses a record fallback, circular cover art, vector controls and elapsed/duration labels when supplied. Timing remains a session snapshot, without polling. Check long titles, playback without cover art, play/pause and skip, and tapping the idle card to launch the saved app. Try searching for a new default and clearing the search. Wide layout starts at 268 dp. Extra source line requires 166 dp height.

**Evidence.** Early build started before all drawables were available and failed resource resolution. Final offline :boring-widgets:assembleDebug :app:assembleDebug :boring-link:assembleDebug succeeded. Package inspection confirmed 6 provider identities and unchanged permissions with no INTERNET. V2 debug signer matched Build 2. Verified installed Build 2 hash before in-place update. Package manager reported code 3. No unit, lint, screenshot or interaction tests run. No runtime or visual acceptance claimed.

## Build 4 · 2026-12-30

The standalone Usage Insights card on Pixel 8 set the visual reference for the charcoal surface, rounded corners, spacing, text hierarchy and restrained accents. SHA-256 comparisons matched all 11 protected sources and resources.

| Widget | What to check on the Pixel 8 |
| --- | --- |
| Volume Slider | Switch Media and Ring in the wider tab areas. Compare compact and tall layouts, tap individual levels and try both step buttons. |
| Control Grid | Check the pastel status indicators, direct toggles and overflow editor with three and six items. |
| Music Player | Compare idle and playing layouts. Check long titles, album artwork, transport and default app launch. Progress still reflects media events. |
| Swiss Clock | Check dial and calendar legibility when resized and as the hands pass over the date. |
| Widget Stack | Check existing pages, arrows, page dots, expand and edit controls. Tap the indicator to open the live stack. Horizontal swipes remain in the expanded host. |

Debug builds passed for all three modules. Only BoringWidgets was installed. Package manager confirmed the in-place upgrade from code 3 to 4. Visual and interaction acceptance remains with the owner.

## Build 5 · 2026-12-30

Pixel 8 Build 4 feedback identified a missing permission, an adaptive brightness guard and a clock date overlapping the dial. Build 5 keeps the same providers and preferences.

- Tap a lock on Dim, Bright or Auto to open Modify system settings. Return after granting access and tap again. Permission setup never replays an adjustment. On Android 36.1+ the [display percentage API](https://developer.android.com/reference/android/hardware/display/DisplayManager#setBrightness(int,%20float,%20int)) requests ten percentage points per step and leaves adaptive mode unchanged. The system can readjust. Earlier releases keep manual steps and a separate Auto toggle.
- Compare both Home pages. Clock reserves a date line or places the date beside a wide dial. Very small clocks omit it. Volume uses compact, wide, tall and roomy arrangements. Music moves art beside metadata and adds an artwork-derived artist tint.
- Grid uses a single strip for six slots at 300dp wide and 48–149dp tall. Narrow short grids show the first row. Larger cards have a separate access or settings header.
- Stack has a detached navigation bar under external inline content and updates hosted sizes on resize. External providers control their own layouts and refresh timing. Check the calendar, page changes and expanded swipe view.
- Owner QA pending. Verify brightness response, Auto state, access cancellation, long tracks, tap targets and retained settings at both sizes. No app launch or device interaction testing during delivery.

## Build 6 · 2026-12-30

Use Customise beside a placement ID in BoringWidgets, or widget configuration when available in the launcher. Save publishes the draft. Back discards it. Reset appearance resets only the draft. Nothing, Minimalist and Material use per-placement accent, surface and opacity settings. Stack styles control the frame and navigation. Hosted providers retain their own design. Usage Insights stays outside this editor.

Analog Clock retains ClockProvider. Swiss Dial, Pure Dot, Glyph Dial, Bauhaus Pop, Aero Chrono, Rams Dial, Jelly Bloom and Eclipse Dial share Android timekeeping. Choose the seconds hand, numerals and date independently. Compact clocks can omit the date. Tap the card to open the resolved Clock app, with the alarms intent as fallback.

All five providers declare optional, reconfigurable Android widget setup. Exact dimensions and legacy portrait and landscape bounds are supported. A launcher's reconfigure menu, sizing and third-party stack rendering remain host-dependent. The preview uses reported dimensions over a sample background.

Owner acceptance remains open. Check different faces on two placements, save versus Back, clock launch, light and dark surfaces, transparency, brightness, player taps, resize and stack navigation. Cross-launcher QA should cover placement, editing, resizing and interactions on Pixel Launcher and another Android widget host. No launcher change or runtime QA was performed.

## Build 7 · 2026-12-30

The BoringLauncher picker was reviewed on Pixel 8 and returned to Swiss Dial without selecting another face. My widgets opens placement editors. Use Rename placement to distinguish duplicates and Placement details for IDs and dimensions. Discover groups twelve widget types and offers launcher pinning or instructions. Settings retains usage and media controls. Usage Insights and the native sample stack use illustrations in the gallery. Agenda previews omit event titles.

- Compare the eight analog faces with the picker and each other in compact and large placements. Re-select a face for the revised numeral and seconds defaults. Existing saved choices survive upgrade. Digital Clock offers Soft digits, Big stack and Split bar.
- Calendar arrows change month. Tap the month name to return to today. Month mode needs no permission. Enable agenda in the editor to request read-only calendar access, then choose View agenda. It shows up to five entries in the selected month and starts from now for the current month. No event cache.
- Edit checklist tasks one per line and tap to complete. Up to 60 unique lines, with paging by size. Each Habit Tracker has a daily toggle, seven days and a streak. Tap Counter supports increment, decrement and confirmed reset. Daily Quote rotates 14 local originals with manual advance. Daily refresh depends on host update timing.
- Owner QA remains open for resize, permissions, settings, save and Back, rollover, new controls, visual parity and launcher compatibility. Only the update was installed.

## Build 7 owner feedback · unresolved

The installed build has reported placement, calendar, task entry, multi-habit tracking and playback progress defects. The implementation notes above describe intent and build evidence. See [the handoff](BORING_WIDGETS_GEMINI_HANDOFF.md) for observed behaviour, source references and migration concerns.

## Build 8 implementation · v0.8.0 (code 8) · 2026-12-31

Build 8 rebuilds the standalone widgets and app shell around `BoringLauncher`'s proven widget models and Jetpack Compose editor workflows while keeping the 6-theme engine (`Nothing`, `Minimalist`, `Material`, `Fluid`, `Frosted`, `Neon`, with `System Auto` / `Dark` / `Light` polarity) fully self-contained inside `:boring-widgets`:
- **Habit Tracker:** Replaced the single-habit row with multi-activity `HabitTrackerConfig` / `HabitEntry` / `HabitMark` (up to 8 named activities per placement, independent check/cross/undo actions, streak counts, 7-day dated history visually separated from today's buttons, Compose `HabitManagerActivity`, and repeat-safe Build 7 migration).
- **Calendar:** Replaced space-padded monospace text with 7 fixed equal-weight weekday columns across `4`–`6` week rows (`CalendarGridBuilder`), locale week starts, leap years, `Month Grid` / `Day Strip` / `Month Events` (up to 320 entries), `OpenCalendarActivity` date tap, and direct `CalendarPermissionActivity` permission flow from `Enable agenda`.
- **Checklist:** Kept the `＋ Add` header action visible on populated lists, added direct Compose entry (`ChecklistEditorActivity`) where one `Save` persists/refreshes/reveals the new item, preserved UUID-backed completion across edits, and kept repeat-safe Build 7 migration.
- **Music:** Replaced static progress snapshots with live `Chronometer` + fallback `TextView` + `ProgressBar` via a bounded `1000ms` `partiallyUpdateAppWidget` ticker in `SessionListener` constrained to active playback (`duration > 0`, `position < duration`) while the screen is interactive, plus `MediaProgressCalculator`, metadata URI artwork, idle app-icon fallback, and active-player launch priority.
- **Other refinements & checks:** Added `48dp×48dp` `1×1` resize support for `CounterProvider`, expanded `DailyQuoteLibrary` to 30 curated quotes + custom quotes, added `NDot Matrix` (`day_time_3`), and verified `WidgetModelsTest` (7/7), offline debug builds, all 11 Insights hashes (0 mismatches), and APK signature/permissions without modifying `:app` (`Placement P0`). Updated Pixel 8 in place to `v0.8.0` (code 8); on-device Pixel 8 and cross-launcher QA remain open.

## Build 9 implementation · v0.9.0 (code 9) · 2026-12-31

Built offline on the standalone `experiment/standalone-widgets` worktree in response to Pixel 8 Build 8 QA:
- **Checklist, Daily Quote & Habit Tracker add/load fixes:** Eliminated forbidden `<View>` spacer tags from `day_checklist.xml`, `day_habit.xml`, and `day_quote.xml` (which caused `AppWidgetHostView` `Class not allowed to be inflated android.view.View` on Pixel 8), introduced direct Compose `QuoteLibraryActivity`, wired immediate widget refreshes on save/update across Habit/Checklist/Quote/Calendar editors, and added a launcher pin check in `MainActivity` Discover.
- **Calendar Strip, Highlights & Bottom Events:** Made `DAY_STRIP` accessible before calendar grant, fixed `pill_badge`/`circle_badge` (`#FFFFFFFF`) + `cal_selected_outline` stroke ring so Today and Selected highlights are crisp across all 6 themes, added `cal_bottom_card` for selected-date events on Month Grid and clickable `ListView` events under the 7-day Strip.
- **Music Selection (`Spotify` vs `SpotiQ Ten`) & Compose Picker:** Updated `selectedMediaController` to ignore phantom `state=null`/`STATE_NONE` idle sessions (`telecom`, `com.frack.spotiqten`) and preserve linked-player identity (`com.spotify.music`) unless a genuine playback session is active; rebuilt `MediaPickerActivity` in Compose with app icons.
- **Stack Inline Rendering & Compose Preview Picker:** Migrated Build 7/8 `inline-*` child pages to `true` on upgrade and defaulted new Stack additions to inline Home rendering; rebuilt `StackActivity` in Jetpack Compose matching `BoringWidgetsTheme` with collapsible app groups and visual widget previews (`PreviewContext`, `loadPreviewImage`, `previewLayout`, icons).
- **Fonts & Theme Borders:** Added BoringLauncher fonts (`Poppins`, `Montserrat`, `Space Mono Bold`) alongside `Doto` and `Space Grotesk`, aligned Compose 6-theme tokens and typography pairing with `BoringTheme.kt`, added `skin_nothing.xml` (fixing Nothing light tinting) and `skin_border_*.xml` theme rims across widget layouts. Archived [Build 9 APK](../.artifacts/BoringWidgets-v0.9.0-build9-debug.apk) and installed in place on Pixel 8 (`versionCode = 9`) for owner runtime QA.

## Build 10 implementation · v0.10.0 (code 10) · 2026-12-31

Built offline on `experiment/standalone-widgets` in response to Pixel 8 Build 9 QA and cross-launcher polish feedback (keeping `:boring-widgets` 100% standalone, offline, and independent of `BoringLauncher`):
- **Cross-Launcher Real Font Rendering (`WidgetFontEngine.kt`):** Bypassed Android `AppWidgetHostView` restriction dropping third-party `@font/*.ttf` XML attributes inside external launchers by rendering bundled TTFs (`Doto` wght 850 / ROND 100, `Poppins`, `Montserrat`, `Space Grotesk`, `Space Mono`, `System`) via `android.graphics.fonts.Font.Builder` + density-tagged bitmaps (`StaticLayout`/`Canvas`), while mapping live `TextClock` views (`DigitalProvider`, `swiss_date`) to OS-safe `TypefaceSpan` system families (`systemClockFontFamily()`).
- **True Translucent Frosted Glass & 6-Theme Polish (`WidgetSurfaceRenderer.kt`, `WidgetStyle.kt`):** Lowered default Frosted opacity from `78` to `34` with one-time `frosted_v10_calibrated` migration, diffused permission-free `WallpaperManager.getWallpaperColors(FLAG_SYSTEM)` ambient tints behind a cached `48×48` frosted micro-grain shader + diagonal sheen, replaced harsh `#5CFFFFFF` 1dp wireframe borders with a soft `0.9dp` diagonal specular gradient rim, and gave Stack/Volume/Controls consistent themed skins and Frosted translucent pucks/pills.
- **Calendar Strip `‹` / `›` Buttons, 3-Tab Switcher & Non-Clipping Habits (`CalendarProvider.kt`, `DailyWidgets.kt`):** Added `Grid` | `Strip` | `Agenda` direct mode tabs (`cal_tab_*`) and explicit `‹` / `›` (`cal_strip_prev` / `cal_strip_next`) week navigation controls on Day Strip so launcher horizontal swipe paging never blocks scrolling weeks; compacted Habit rows (`habit_summary_img` + `27dp` check/cross controls) so 3+ habits fit without bottom clipping; added `Aa` font preview chips, Light/Warm/Dark preview backdrops, and Discover/My Widgets workflow clarity in Compose (`AppearanceActivity.kt`, `MainActivity.kt`).
- **Verification:** Offline debug build (`30s`, `:boring-widgets:testDebugUnitTest :boring-widgets:assembleDebug :app:assembleDebug :boring-link:assembleDebug`), `WidgetModelsTest` (`10/10` passed), `11/11` protected Insights SHA-256 hashes unchanged (`mismatches=0`), `.artifacts/BoringWidgets-v0.10.0-build10-debug.apk` (`67,475,538` bytes, SHA-256 `79055B5204B89DBFD0B3064E79EB7A42D9629B2DF82114A6EAEFBB97F4F55837`, V2 signer `89efa1bb...`, zero network/location/storage permissions), in-place Pixel 8 update (`versionCode=10`, `READ_CALENDAR` preserved), zero `logcat` inflation/runtime exceptions, and visual verification on Home Pages 5–7. Interactive tap and cross-launcher QA remain with owner.

## Build 11 implementation · v0.11.0 (code 11) · 2026-12-31

Built offline on `experiment/standalone-widgets` addressing Xiaomi Pad 7 (HyperOS `OS3.0` / MIUI Home) & third-party launcher feedback:
- **Unified High-Contrast `Frosted` Glass (`18%` default):** Removed System Light/Dark polarity switching and surface grain on `Look.Frosted`, calibrated `frostedVeilAlpha(18) = 47` (~18% smoky neutral veil with diagonal highlight rim), paired with pure `#FFFFFFFF` / `#FFE4ECF7` text and dark-smoked `badgeContainer`/`rowContainer` pills (`frosted_v11_calibrated` one-time migration from `34`/`78`).
- **Add-Widget Drawer Previews & Sub-`2×2` Resizing:** Added `@drawable/preview_*` PNG cards and RemoteViews-safe `@layout/preview_*.xml` with `android:previewLayout` + `android:previewImage` on all 11 non-Insights providers (plus `AppWidgetManager.setWidgetPreview` on API 35+ for `InsightsProvider` without modifying protected `insights.xml`). Lowered `minResizeWidth`/`minResizeHeight` (`48dp`–`96dp`) and added `dial_volume_{bar,mini}`, `media_card_{bar,mini}`, compact `NothingGrid`, `ClockProvider`, `DigitalProvider`, `QuoteProvider`, 1-row `CalendarProvider` Strip, and `48×36dp` `stackPageOptions` resizing.
- **Full BoringLauncher Clock Parity (`16` Analog + `11` Digital):** Expanded `ClockArt.kt` to all 16 BoringLauncher analog faces and added `DigitalClockRenderer.kt` rendering all 11 BoringLauncher digital faces (`NDot Matrix` in `Doto`, `Retro 7-Seg`, `Pop Sticker`, `Cyber HUD`, `Dayline`, `Bold Day`, `Bubble Time`, `Big Stack`, `Split Bar`, `Soft Digits`, `Handwritten`) via `ACTION_TIME_TICK`/`SCREEN_ON`/optional `SCHEDULE_EXACT_ALARM` (`DigitalTickReceiver.kt`), falling back cleanly to OS `<TextClock>` if live ticks aren't active.
- **Media Open & Duration Fixes:** Direct player `PendingIntent` (`FLAG_ACTIVITY_NEW_TASK`) on card tap + BAL `ActivityOptions` fallback in `MediaPickerActivity`, and `MediaProgressCalculator` 12h cap eliminating `666:59:59` on YouTube Music radio stations.
- **Verification:** Offline combined debug build (`1m 2s`), `WidgetModelsTest` (`11/11` passed), `11/11` protected Insights hashes unchanged (`mismatches=0`), `.artifacts/BoringWidgets-v0.11.0-build11-debug.apk` (`67,906,110` bytes, SHA-256 `1BE1BC6034C5BDCE87A19687E27C738451AC67AE651E6E0BECF8412A86EDB8E0`, V2 signer `89efa1bb...`, zero network/location permissions), in-place Xiaomi Pad 7 update (`versionCode=11`, `READ_CALENDAR` preserved), zero `logcat` exceptions, and Home Screens 2–3 screenshots inspected (including Stack hosting a 3rd-party Google widget). Manual QA in MIUI Home & Smart Launcher remains with owner.
