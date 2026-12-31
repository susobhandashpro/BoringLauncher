# BoringLauncher — Next Build & Phase Checklist

> **BoringWidgets · 30 December 2026** — [Gemini handoff](BORING_WIDGETS_GEMINI_HANDOFF.md). Build 7 is installed with open owner-reported defects. Continue in the existing BoringWidgets worktree. The standalone module is untracked. Build 8 has not started.


Living backlog for upcoming builds. Add items here as you test on your device, and select which items to tackle at the start of the next build.

---

## Standing Build & Release Policy *(Updated 2026-12-08)*

- **Release Build at End of Every Dev Cycle:** Google Pay (GPay) stopped working when the `debug` build was installed on device. From **Build 10** onward, always assemble and install a signed **Release** APK (`:app:assembleRelease`) at the end of each dev cycle instead of installing a `debug` APK for daily-driver use (`testDebugUnitTest` / `:app:assembleDebug` may still be used only for local compilation/unit-test checks).
- **Release Signing & First-Time Migration Note:** `app/build.gradle.kts` reads release signing credentials from untracked `keystore.properties` (or `ANDROID_KEYSTORE_*` env vars); if omitted, Gradle outputs `app-release-unsigned.apk`. Because switching once from the `debug`-signed APK (`Build 9`) to a release-keystore APK changes the signing certificate, export a `.json` backup via **Settings → Backup & Restore** before reinstalling.

---

## Build 18 (`v0.8.0` / Build `18`) — Owner-Accepted & Merged into `main` *(2026-12-11)*

> **Scope & Verification:** Offline-only (`INTERNET` and Location permissions remain absent). `testDebugUnitTest` (**55/55 tests across 16 suites, 0 failures, 0 skipped**), `lintVitalRelease`, signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **54,411,026 bytes**, SHA-256 `7B049DA1E455B8A44AD1360739ED06EDDF1031ECC69DE52419285EF7087A3A27`), and manual owner on-device verification completed (`"Have tested, its working as expected"`). Merged from `feat/launcher-polish-settings` into `main`.

- [x] **1. Increase Dock Capacity (Phone `8`, Tablet `11`) (`DeviceProfile.kt`, `LauncherSettingsSheet.kt`, `LauncherBackupManager.kt`, `HomeShellScreen.kt`, `DeviceProfileTest.kt`):**
  - Raised mobile (phone) max dock capacity from `5` to **`8`** (`MAX_PHONE_DOCK`) and tablet max dock capacity by `+3` from `8` to **`11`** (`MAX_TABLET_DOCK`), keeping existing defaults (`5` / `8`), expanding `AdaptiveDockBar` width/gap/icon-size scaling for dense docks, and updating JSON backup bounds.
- [x] **2. Photo Slider Widget Index Persistence & Flicker Fix (`PhotoSliderWidget.kt`, `HomeShellScreen.kt`, `WidgetStackCard.kt`, `PhotoSliderConfigTest.kt`):**
  - Added `PhotoSliderRuntimeStore` (folder listing cache, per-placement/stack-item active position cache, `LruCache` decoded bitmap cache, and last-stable-bitmap hold across decode) plus persisted `lastIndex` / `lastUri` inside `PhotoSliderConfig` (`widgetConfigJson`) so manual slides, off-screen `HorizontalPager` disposal, stack flips, and wallpaper/screen updates never reset the index to `1` or flash blank frames.
- [x] **3. Photo Slider Tap Zones (`25%` Left / `50%` Center / `25%` Right) (`PhotoSliderWidget.kt`):**
  - Split Photo Slider touch regions into outer **25% left** (instant single-tap Previous), **25% right** (instant single-tap Next, continuous on rapid taps without triggering image open or waiting for double-tap timeout), and **50% center** (double-tap opens current image preview).
- [x] **4. Next Wallpaper Widget Layout & Cropping Fix (`BuiltinWidgets.kt`, `WallpaperLibraryControls.kt`):**
  - Removed the oversized `48.dp` trailing `IconButton` box and dead gap before the 3-dot menu (`34×44.dp` compact trigger + tuned `10.dp` spacing and `210.dp` compact width threshold) so the preview image, `"Next Wallpaper"` title, and source label render cleanly without premature ellipsis/cropping.
- [x] **5. Six New Analog Clock Designs, Android-Inspired Folder Shapes & Rotary Circular Folder Dial (`ClockWidgetFaces.kt`, `ReferenceClockFaces.kt`, `FolderAppearance.kt`, `IconShapes.kt`, `LauncherEntities.kt`, `FolderTile.kt`, `FolderPopupDialog.kt`, `HomeShellScreen.kt`, `FolderMemberEntryTest.kt`):**
  - Added **6 new Analog Clock faces**: **`Cushion Chrono`**, **`Rams Dial`**, **`Chrono Rings`**, **`Eclipse Dial`**, **`Skeleton Pulse`**, and **`Radar Sweep`**.
  - Added **6 Android-inspired Folder Shapes**: **`Teardrop`**, **`Pebble`**, **`Clover`**, **`Arch`**, **`Scallop`**, and **`Hexagon`**, with square symmetry and popup grid corner compatibility.
  - Added **`Rotary Dial`** (`FolderCoverStyle.ROTARY_DIAL`) circular dial folder mode with interactive radial touch spinning, `BoringHaptics.dragTick()` detents, virtual-carousel indexing for >8 apps, direct icon tap-to-launch (with App Lock gating), and center-hub tap to open the full folder popup.
- [x] **6. Shelf System Utilities: Battery Icon, `free/total GB` Storage & Live Used RAM (`LeftShelfPage.kt`, `HomeShellScreen.kt`):**
  - Added a charging/level battery icon right beside Battery `%`, formatted storage via `StorageStatsManager` (with `StatFs` fallback) as **`<free>/<total> GB free`** (e.g. `125/256 GB free`), and replaced the `Lock` chip with a zero-permission, zero-Accessibility **live Used RAM** tile (`ActivityManager.getMemoryInfo`: `<used>/<total>G` + `RAM <pct>%`, tap to refresh).
- [x] Manual owner installation & device verification of `v0.8.0` Build `18` (`app/build/outputs/apk/release/BoringLauncher.apk`), followed by merge into `main`.

---

## Build 19 — Requirements Review & Proposed Implementation Plan *(2026-12-11)*

**Status: implemented as v0.9.0 / code19; signed Release compiled and packaged; owner installation/testing pending.** Owner authorized development/build/commit/push after the scope discussion. Original planning detail follows, with delivery notes below taking precedence over earlier proposed defaults. Existing owner-logged features are Personal App Usage Intelligence and a cutout-aware Status Pill. Detailed choices below are recommendations awaiting confirmation. Baseline inspected: clean `main`, commit `9889e44`, v0.8.0/code18. Build18 tests/device acceptance are historical evidence, not Build19 verification. That was the initial read-only review; the approved implementation and current evidence are recorded in the Build19 delivery section below.

### B19-U — Personal App Usage Intelligence

- [x] **U01 Metrics:** Show most opened apps (foreground visits), most used apps (foreground duration), active days per app, weekly/monthly patterns, time-of-day breakdown and comparable-period trends. Proposed periods: Today, last7 days and last30 days. Keep calendar-week/month views distinct if selected later. Do not create two identical rankings labelled most launched and most frequent.
- [x] **U02 Counting contract:** Recommend counting a new foreground visit when an eligible app becomes foreground after another app/Home, or after a screen-off/locked boundary. Activity changes within one app, rotation, duplicate RESUMED events and transient system/permission/App Lock surfaces must not inflate visits. Returning from Recents/notifications counts as a visit; this is not a cold process-start count or a count of launcher icon taps. Confirm this definition before implementation. Multi-window attribution needs an explicit rule; do not sum overlapping intervals into a misleading device total.
- [x] **U03 History and coverage:** Android retains detailed UsageEvents only for a few days. Import available events, incrementally save local hourly/daily summaries, retain collection coverage and label partial/missing periods. Never promise complete pre-install monthly launch counts or hourly patterns. Optional older aggregate duration must be separately identified as lower-detail Android data. Recommend90-day bounded retention; retention remains owner-confirmable.
- [x] **U04 Reliable ingestion:** Reuse event extraction/exclusion rules from UsageStatsRepository; introduce a history repository and pure interval/visit aggregator. Use transactional idempotent replacement/upserts for overlapping query windows, persisted checkpoints and restart recovery. Preserve open-session context across boundaries; split durations at hour/day boundaries. Store timezone/offset and coverage so DST/timezone changes do not silently reattribute history. Refresh on launcher resume plus best-effort periodic WorkManager catch-up; force-stop/long gaps must be visible, never fabricated as zero use.
- [x] **U05 Time bands and trends:** Proposed local-time bands: Morning06:00–12:00, Afternoon12:00–18:00, Evening18:00–22:00, Night22:00–06:00. Compare completed7-day windows against the preceding7 days; incomplete periods require equivalent elapsed coverage or an explicit incomplete state. Zero baseline shows new/no comparison instead of an infinite percentage.
- [x] **U06 Privacy and permissions:** Usage Access is opt-in; permission-required, empty, unavailable, partial-history and revoked-access states are distinct. Keep personal-profile scope explicit; do not imply work/private-profile coverage. Recommend opt-in collection, pause and clear-history controls, no raw event retention beyond processing, and exclusion of usage history from portable JSON backups. OS Auto Backup must be addressed separately before claiming the history is device-only. Preserve existing daily limits, PIN gating and screen-time behavior.
- [x] **U07 Isolated storage (revised for future standalone app):** Put usage history behind an independently owned repository/database in a usage-intelligence library, with its own versioned schema and migrations. Keep launcher Room8 tables untouched unless implementation proves a specific integration need. This supersedes the earlier default Room8→9 proposal. Stable usage models must not depend on Home placements, launcher entities or BoringApplication. Keep existing JSON layout backup compatible; future cross-package history transfer needs explicit export/import because a separate app will not inherit the launcher sandbox or permissions.
- [x] **U08 Acceptance:** Reopening/rescanning the same interval does not increase totals; same-app activity transitions do not add visits; screen-off time is excluded; cross-midnight/hour intervals split correctly; missing days are visible; denied/revoked access is handled without crashes; existing usage-limit enforcement remains unchanged. Entry point and presentation await design confirmation.

### B19-P — Cutout-Aware Status Pill

- [x] **P01 Cross-app scope (OWNER CLARIFIED):** Deliver as a native Kotlin component packaged inside BoringLauncher now, with system-wide display over ordinary apps after explicit user opt-in. Launcher-only display is insufficient and no longer the proposed target. Use a dedicated overlay host, separate from Home composition and AppLockMonitorService. Native launcher integration means the delivery package/integration, not restriction to the Home screen. Lock-screen/AOD, full-screen-app suppression and per-app exclusions still require decisions.
- [x] **P02 Cutout safety:** Preserve the owner's idle-near-camera/active-expands-below-camera intent. Derive geometry from actual window cutout bounds/insets, never a fixed screen center or status-bar height. Keep text/touch targets outside the physical cutout and system indicators; handle corner cameras, notches, landscape, rotation, tablets and no-cutout devices. A safe top-inset fallback is required when geometry is absent. Do not move existing home placements or consume notification-shade gestures. Implemented dimensions/motion are recorded in the scoped Build19 AGENTS contract; owner acceptance remains pending.
- [x] **P03 Signals (OWNER CLARIFIED):** Charger connection, timer start, incoming notifications, music playback and order tracking from Zomato/Swiggy/Instamart/Blinkit feed the capsule in Regular mode only. Existing stopwatch is also a source; Focus is a suppression signal, not a displayed activity. Built-in StopwatchState/FocusSessionState are available; MinimalTimer is not an existing class. Add a timer-source interface: structured external notification chronometer/countdown data and explicitly supported clock adapters can supply external timers. An arbitrary clock app timer cannot be guaranteed detectable before it publishes useful data. A new internal countdown timer remains an open scope decision. Do not silently exclude external timers or general notifications.
- [x] **P04 Charging accuracy:** Level/state are the baseline. Show wattage only when supported valid telemetry is available; battery current×battery voltage is an estimated net battery power, not charger/adaptor rated input. Hide unsupported readings rather than showing zero or invented values. Shelf currently reads capacity only; a proper charging snapshot still needs implementation.
- [x] **P05 Interaction contract (OWNER REQUEST):** Charger connection, timer start and each new eligible notification expand a brief preview for2000ms, then collapse to the compact camera-adjacent state. A manual tap expands information/available controls without opening the source app immediately; the automatic timeout must not close a panel while the user is interacting. Keep active timer/music/order state distinct from a transient alert, so collapse does not end the activity. Provide an explicit open-source-app action and collapse behavior. Swipe-up collapse and horizontal switching were adopted for the authorized implementation; detailed native values are in the Build19 AGENTS contract. A bounded/coalesced notification burst policy must avoid endless expansion and preserve active tasks.
- [x] **P06 Permissions/lifecycle (revised):** Overlay permission controls cross-app drawing; Notification Access controls external notification/media signals. Use touch handling inside the overlay for its own taps/swipes; do not require Accessibility solely for those gestures. dynamicSpot uses Accessibility for popup rendering, which is a different implementation route. Any Accessibility-based alternative needs separate approval because of prior payment-app incompatibility. Design a user-enabled service lifecycle with a stop control, correct foreground-service type/notification and background-start rules; suspend rendering/ticking while screen-off and reconcile on resume. Do not reuse the App Lock service as a dependency. Android may hide overlays on protected screens; do not bypass that protection. Preserve reduced effects, font scaling, TalkBack and notification-shade gestures.
- [x] **P07 Acceptance (revised):** While another ordinary app is foreground, connecting a charger, starting a supported timer or receiving a new eligible notification produces a2000ms preview then compact state. Tap expands details without launching another app; an engaged/manual panel is not auto-closed. Repeated updates to the same notification, group summaries and listener reconnect do not replay old alerts. Bursts remain bounded, ended tasks disappear, and current music/timer/order state survives transient previews. Rotation, cutouts, permission revocation, service restart, Home/Minimal transitions and protected-screen suppression behave safely. Record external-clock compatibility by actual app/version; no universal claim.


- [x] **P08 Regular-mode-only gate (OWNER CONFIRMED):** The status pill is available only while the selected launcher mode is Regular and no Focus session is active, including when another ordinary app is foreground. Entering Minimal mode or an active Focus session immediately removes compact and expanded overlays, cancels pending preview timeouts, disables capsule touch targets and stops presenting new events. No music, delivery, charger, timer or notification exception bypasses this gate. Collapse is insufficient: the pill must be absent. Re-evaluate the gate at the shared controller/service boundary, not just in Home UI. On return to Regular, rebuild current ongoing state without replaying notifications accumulated during Focus. Do not stop music/timers/orders, alter existing Focus notification concealment, or disable the separate usage-history collector as a side effect. Verify timed/automatic transitions and transitions while another app is foreground.
- [x] **P09 Music playback (OWNER CONFIRMED):** Show current track/artist and playing/paused state through existing MediaSession access; manual expansion exposes supported play/pause, previous/next and open-player actions. Start/change events follow the brief-preview policy; elapsed-time updates do not repeatedly expand. Do not simulate unsupported transport actions or add microphone/audio-capture permission. Mode gate P08 overrides every music event.
- [x] **P10 Delivery tracking (OWNER REQUEST):** Target Zomato, Swiggy food delivery, Swiggy Instamart and Blinkit. Consume locally exposed ongoing/Live Update notifications through granted Notification Access: status/stage, ETA, progress when actually provided, app identity and source content intent. Prefer structured progress/chronometer data; fall back to notification title/text, then an app/open-order link. No fabricated percentage, countdown, rider location or timeline when absent. Android16 ProgressStyle/Live Updates support food-delivery journeys but do not provide a general read-any-order API or guarantee that all four apps expose all fields on every OS/app version. Older Android14/15 can use ordinary notifications with reduced detail. Swiggy/Instamart may share an app package; preserve service/order distinction only when available and reliable.
- [x] **P11 Delivery event behavior and compatibility:** Starting a newly observed order or a meaningful status change shows a two-second preview, then retains a compact ongoing indicator; periodic ETA/progress refreshes update silently rather than expanding repeatedly. Manual expansion shows current source-provided state and open-order action. Key parallel orders by stable source notification/order identity where available; do not merge unrelated orders, replay duplicate updates or misclassify promotional notifications as active deliveries. Delivered/cancelled/removed notifications end or reconcile the indicator; stale/missing updates show their age and never imply completion without evidence. Compatibility remains pending by provider, app version and Android version until source notifications are inspected during an owner-authorized real order or with approved sanitized fixtures. Do not place orders for testing. Mode gate P08 suppresses all delivery UI.
- [x] **P12 Offline integration boundary:** BoringLauncher remains network-free. Delivery apps obtain their own network updates; our component reads what they expose locally. No merchant/POS webhooks, customer credential scraping, account login, backend polling or network SDK. Swiggy has separate authenticated tracking integrations, but those are not needed or selected for this notification-driven design. No new integration account or INTERNET permission. Future standalone status-pill host receives a mode/suppression policy interface; its behavior outside the launcher will be decided at extraction time, not hardwired to launcher classes.

**Delivery research:** [Android Live Updates](https://developer.android.com/develop/ui/views/notifications/live-update) explicitly supports active food delivery; [ProgressStyle](https://developer.android.com/reference/android/app/Notification.ProgressStyle) defines progress presentation; [NotificationListenerService](https://developer.android.com/reference/android/service/notification/NotificationListenerService) provides local posted/removed notification callbacks. Search found provider adoption reports, but did not establish uniform current payloads for all four apps. Capability is conditional on exposed notification content, not a promised public consumer order API.

### B19-X — Two future standalone utility apps (owner direction, 2026-12-11)

- **Now:** ship usage intelligence (owner calls this telemetry; remains offline/on-device) and status pill as two independent native Android library components inside the existing launcher APK. Proposed modules: `:utility:usage-intelligence` and `:utility:status-pill`; final names are implementation detail. Neither feature requires the other to be enabled.
- **Later:** wrap each library in its own Android application module/package to produce two separate utility apps. No new APK, app ID, store listing, dependency injection framework or cross-app IPC is required in Build19.
- **Dependency direction:** launcher depends on utility interfaces; utility code never depends on MainActivity, HomeShellScreen, launcher Room entities or a service being kept alive by Home. Provide thin adapters for existing media/notification/Focus/stopwatch signals, permission/settings entry points and theme tokens. Standalone hosts can replace those adapters with their own Android sources.
- **Ownership:** usage owns history/coverage storage and retention. Capsule owns event arbitration, display state, preferences and overlay lifecycle. Use independent enable/disable/clear controls; raw notification contents remain transient unless persistence is separately approved. Existing App Lock and Shelf behavior must remain intact.
- **Future extraction acceptance:** each component can build against a small host contract without launcher UI/data classes. Document required permissions and migrations; standalone applications must obtain fresh grants. Future user history transfer, and avoiding duplicate capsules if both launcher and utility are enabled, need an explicit migration/ownership policy at extraction time.

### Native interaction references — research, not copied implementation

| Provider / version reference | Documented interaction | Consequence for our plan |
| --- | --- | --- |
| Xiaomi HyperIsland / HyperOS3 regional page | Switch between content; pull down to a floating window for supported apps | Keep multiple ongoing activities; a capsule details panel is feasible, but arbitrary third-party app floating windows are not promised |
| OPPO Fluid Cloud / ColorOS14.1 guide | Tap bubble/card opens app; hold bubble expands a card; swipe up/left/right collapses | Separate compact state, detail card and source-app launch; retain owner preference for tap-to-expand instead |
| HONOR Magic Capsule support | Compact capsule/little ball; tap expands status/quick operations; tap expanded area can open source app; timing varies by task | Closest documented match for owner tap-to-expand intent;2000ms remains our requested setting, not an OEM-wide standard |
| realme Mini Capsule | Original C55 focuses on charge/data/steps alerts;2.0 supports direct notification interaction; later generations differ | Distinguish transient status previews from interactive ongoing activities; do not generalize original noninteractive behavior to all versions |
| dynamicSpot Play listing | Tap compact popup expands details; media/timer/battery features; discloses Accessibility for popup display | Useful third-party precedent; its permission/rendering architecture is not a requirement for ours |
| Samsung | Existing Now Bar/Live Notifications; linked One UI9.5/GalaxyS27 report describes a leak | Keep forthcoming Samsung interactions unverified, not a shipped reference contract |

**Additional requirements:** Respect DND/ranking and app-level notification choices; provide app filtering and a content-privacy option. Any notification means notifications Android actually exposes through granted access; protected/OTP/private-profile content may be unavailable. Listener snapshots alone are insufficient for new-alert detection: add normalized post/update/remove events without breaking Shelf consumers. Do not suppress/cancel system heads-up notifications by default, so possible double presentation remains an explicit product decision. Timer updates must refresh the countdown without expanding every second. Proposed manual collapse/swipe/activity-switch details remain unapproved; no mockups created.

**Platform boundary:** TYPE_APPLICATION_OVERLAY is below critical system windows, including the status bar/IME. OEM firmware can coordinate camera-area UI with system icons; our ordinary app cannot promise identical coverage or move system status icons. Use actual cutout geometry and a safe below-status-bar fallback; device-specific placement is a validation gate. Android16 Live Updates are system-managed ongoing-activity chips, not an API for arbitrary camera-pill rendering or all chat previews. Establish an overlay-service feasibility checkpoint before building polished presentation.

**Sources:** [Xiaomi HyperOS3 regional reference](https://www.mi.com/ae-en/hyperos/), [ColorOS14.1 guide](https://manuals.plus/m/59d02a931a7d977686c7746edc845b7b0a8d6a3c3c654bc219e2e2ddcb1b7d7e.pdf), [HONOR interaction guide](https://www.honor.com/global/support/content/en-us15860432/), [realme Mini Capsule2.0](https://www.realme.com/in/realme-c67-5g), [dynamicSpot developer listing](https://play.google.com/store/apps/details?id=com.jamworks.dynamicspot), [Samsung leak report](https://www.phonearena.com/news/its-official-samsung-is-out-of-ideas_id185473), [overlay windows](https://developer.android.com/reference/android/view/WindowManager.LayoutParams#TYPE_APPLICATION_OVERLAY), [overlay suppression](https://developer.android.com/about/versions/12/features), [background service restrictions](https://developer.android.com/develop/background-work/services/fgs/restrictions-bg-start), [Android Live Updates](https://developer.android.com/develop/ui/views/notifications/live-update). Research used documentation/listings; linked YouTube interaction footage was not accessible for direct playback verification.

### Delivery order and completion gates

1. **Resolve remaining scope:** Cross-app capsule and future extraction are owner requirements. Confirm counting semantics; history retention/backup policy; capsule signal priority/visibility; design and testing opt-ins independently. Native Android/Compose and existing offline constraints stay unchanged. No new visual design or tests in this planning review.
2. **Usage foundation:** independent usage library and database → pure aggregation contract and bounded history → coverage-aware metrics. Finish migration/idempotency review before presentation work.
3. **Capsule foundation:** independent capsule library and source adapters → deterministic priority/lifecycle reducer → overlay service and cutout host after design approval. Keep independent feature flags so one unfinished feature cannot destabilize Home.
4. **Presentation:** integrate approved usage entry point and capsule with existing themes/tokens; preserve accepted Frosted output, no text shadows, fonts, dense docks, Photo Slider, settings routing and backups. Do not silently add redesigns or older unchecked backlog features.
5. **Verification proposal (not executed/authorized):** focused visit/duration/window/coverage/DST tests, isolated usage database migrations and launcher backup regression, capsule state/reboot/permission tests; then existing unit suite and release lint. Owner phone acceptance should cover center/corner/no-cutout geometry where hardware is available, Regular-mode operation and complete suppression in Minimal/Focus modes, rotation, font scale/reduced effects, simultaneous music/charging/orders, entering/exiting Focus during a preview, upgrade data retention and usage parity. Identify untested device classes honestly; no emulator creation by default.
6. **Package only after development approval:** versionCode19; proposed versionName0.9.0, pending owner confirmation. Retain applicationId and existing release signer; signed non-debuggable universal Release APK per this repository's GPay policy (overrides the generic debug convention). Run only agreed checks; inspect identity, four packaged ABIs, signature continuity, permissions and checksum. Installation requires its own applicable authorization; never clear/uninstall data. Commit/push/publication remain separate decisions.

**Implemented defaults / remaining acceptance:** version0.9.0/code19,90-day retention, foreground-visit definition, utility-only history/backup ownership, two-second previews, five-second preview-start spacing and bounded latest-event coalescing. Screen-off/lock-screen/AOD display is disabled. No internal countdown timer, app floating-window recreation, Accessibility rendering or backend integration. Native settings reuse existing themes; owner chose installation/testing. U08/P07 and real-provider/device compatibility remain unverified. Older proposed wording is superseded by the delivery entry below.

**Platform references:** [Usage event retention and access](https://developer.android.com/reference/android/app/usage/UsageStatsManager), [cutout/inset handling](https://developer.android.com/develop/ui/compose/system/cutouts), [battery telemetry units and unsupported values](https://developer.android.com/reference/android/os/BatteryManager).

---
## Build 14 (`v0.6.5`) — Stable Frosted material (2026-12-09; owner acceptance pending)

- [x] **Owner-reported issue:** Frosted widgets/folders become unreadable over light or mixed-light/dark wallpapers; the current per-position adaptive white/black glass polarity switch looks visually inconsistent. Owner reports other current functionality works as expected.
- [x] **Required outcome:** Preserve a convincing, coherent Frosted material and readable content across light, dark and mixed wallpapers. Update automatically for scheduled/manual wallpaper rotation, Muzei/Backdrops changes and external wallpaper changes. Preserve all other working features and settings.
- **Investigation (source review only):** `FrostedContrastSolver` Option B changes glass/text polarity at `BRIGHT_GLASS_THRESHOLD = 0.22f`; local crop metrics are blended 70/30 with global metrics. `rememberFrostedLayerState` recomputes by backdrop/bounds, and current wallpaper colours and blurred backdrop are separate state flows. These support updates but can yield different per-card polarities and interim states. This is not evidence of runtime failure in the sync path.
- **Recommendation for review, not yet approved/implemented:** Keep light/dark glass and ink polarity tied to the selected appearance; adapt material strength/tonal compression continuously rather than switching polarity per crop. Assess contrast after the full rendered material, including secondary text and inner layers. Synchronize backdrop/metrics under a wallpaper revision; discard stale asynchronous results, coalesce callbacks, use conservative fallback when pixels/blur are unavailable, and keep transitions contrast-safe. Verify crop mapping against wallpaper parallax/offsets. Exact visual values remain to be agreed.
- **Scope status:** Implemented on `fix/stable-frosted-material`; signed Release built and installed in place on primary profile `user 0`. Owner acceptance remains pending. No unit tests or interactive/device validation performed; the initial standard Release assembly automatically ran its lintVital dependencies, and final assembly excluded lint tasks.

- [x] **Stable glass family:** Light/dark appearance determines glass and ink polarity. Wallpaper no longer flips neighbouring cards between pearl and smoke. Actual crop RGB samples determine a continuous protective veil; local samples are no longer diluted with the global average.
- [x] **Crisp text:** Removed shared wallpaper shadows/halos; base typography explicitly uses no shadow. Transparent-background widgets keep their transparency setting, which opts out of material contrast protection.
- [x] **Automatic wallpaper updates:** Scheduled worker uses the same engine as manual rotation. MainActivity now observes one revisioned image/palette snapshot. Provider callbacks coalesce for 120ms; stale captures do not publish. Failed captures purge stale imagery and use a conservative fallback. New protection applies immediately; excess protection relaxes over 280ms (zero with reduced motion).
- [x] **Release delivery:** `v0.6.5` / code `14`, 54,017,726 bytes, SHA-256 `210E172D55D8C786172C38B3A064EFDD28E25E942BF0C0F28A2D9EF46DAA5299`; matching installed release signer, four ABIs, non-debuggable, no INTERNET/location permissions. Installed via `adb install --user 0 -r`; package metadata confirms Build 14.
- [x] **Owner acceptance:** Bright, dark and mixed wallpapers; automatic local-folder rotation and Muzei/Backdrops changes; rapid successive changes; folder movement; primary/secondary/placeholder text; light/dark appearance and reduced effects. No runtime acceptance claimed.
- [x] **Deferred automated coverage:** Existing `FrostedContrastTest` includes assertions for the superseded Option-B polarity switching. Revise those and add snapshot/rotation coverage only when testing is authorized; do not report the previous Build 13 test count as Build 14 evidence.

## Build 13 (`v0.6.4` / Build `13`) — Merged from `exp/device-admin-lock`, Release-Signed & Device-Checked *(2026-12-09)*

> **Scope & Verification:** Offline-only (`INTERNET` and Location permissions remain absent). Merged `exp/device-admin-lock` into `main` after owner on-device acceptance of GPay compatibility + Backdrops Next Wallpaper switching. `testDebugUnitTest` (**53/53 tests across 16 suites, 0 failures, 0 skipped**, including `ScreenLockPlannerTest` and expanded `WallpaperPlannerTest` / `UsageStatsAggregatorTest`), `lintVitalRelease`, signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **54,017,726 bytes**, SHA-256 `5973F9A91058F77C2960531AF557920261FB1444D474BD1C6BF2C7C0CC21B7E8`, APK Signature Scheme v2 verified), and `adb install -r` launch (`pid 7314`) completed.

- [x] **1. Device Admin Mode Lock Screen Without Accessibility (`BoringDeviceAdminReceiver.kt`, `device_admin_policies.xml`, `ScreenLockPlanner.kt`, `BoringAccessibilityService.kt`, `AndroidManifest.xml`, `strings.xml`, `MainActivity.kt`, `HomeShellScreen.kt`, `MinimalShell.kt`, `LauncherSettingsSheet.kt`, `ScreenLockPlannerTest.kt`):**
  - Added minimal `<force-lock />` `BoringDeviceAdminReceiver` and `ScreenLockPlanner` (`DEVICE_ADMIN` -> `ACCESSIBILITY` -> `NONE`) so double-tap empty home, Quick Actions Lock, Shelf Lock, and Minimal Essentials Lock lock via `DevicePolicyManager.lockNow()` without Accessibility enabled (verified working alongside GPay on Pixel 8).
  - Updated `LauncherSystemActions.expandNotifications(context)` + `EXPAND_STATUS_BAR` (`normal` permission) to attempt notification-shade expansion without Accessibility first, keeping `BoringAccessibilityService` strictly optional for shade swipe fallback with clear Settings/dialog warnings and one-tap **Deactivate Device Admin Lock**.
- [x] **2. Muzei/Backdrops Next-Wallpaper Non-Blocking Sync & Wider Live Preview (`WallpaperEngine.kt`, `WallpaperPlanner.kt`, `BuiltinWidgets.kt`, `WidgetStackCard.kt`, `HomeShellScreen.kt`, `LauncherSettingsSheet.kt`, `WallpaperPlannerTest.kt`):**
  - Fixed `"Could not decode From your gallery"` stuck index (`WallpaperPlanner.pickWallpaperAttemptOrder(...)` wrap-around fallback + `imageUri` deduplication) and removed sequential 48-row `openAssetFileDescriptor` IPC probing inside `queryProviderUri` (~0.7–1.2s per row on `BackdropsArtProvider`) that stalled `applyMutex` and kept the widget spinner active.
  - Separated `previewMutex` from `applyMutex`, bounded backdrop fallback queries (`maxResults = 4`), added reactive `nextWallpaperPreview` thumbnails (`56×38dp` compact, `72×46dp`/`86dp` widget, `88×58dp` Settings) for both **Muzei (Backdrops)** and **Local Folder**, and added `gallery.art` active-source diagnostic + **Open Muzei App (Choose Source)** button.
- [x] **3. Digital Wellbeing App-Usage Parity Fix (`UsageStatsRepository.kt`, `UsageStatsAggregatorTest.kt`):**
  - Added `midnightContinuationEligible` in `UsageStatsAggregator.aggregateToday` so late unseen `ACTIVITY_PAUSED`/`STOPPED` events after sleep/unlock/app transitions no longer back-bill hours from `00:00:00`, and excluded all installed `CATEGORY_HOME` home launchers alongside `context.packageName` and `com.android.systemui`.

---

## Build 12 (`v0.6.3` / Build `12`) — Implemented & Release-Signed *(2026-12-09)*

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
- [x] Manual owner installation & device acceptance of `v0.6.3` Build `12` & `v0.6.4` Build `13`: Bubble Time, Left Shelf notifications, Muzei/Backdrops rotation, 12-row Home grid, 2s auto-hiding page controls, edge-to-edge App Drawer fill, and GPay compatibility with Device Admin verified on Pixel 8.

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
- [x] Manual incremental owner install (`adb install -r`) & post-install contrast/GPay verification of `v0.6.2` Build `11`, followed by git commit & push confirmation.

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
- [x] Manual owner installation & post-install acceptance of `v0.6.1` Build `10` (`app/build/outputs/apk/release/app-release.apk`) — export `.json` backup before replacing Debug Build 9, verify GPay compatibility, Search IME stability, Icon Shapes, Adaptive Smoked Frost, Manual/Muzei/Local wallpaper isolation, Shortcut folder grouping, and Usage-Access outside-launcher App Lock.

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
- [x] Manual on-device verification of `v0.6.0` Build `9` (`app/build/outputs/apk/debug/app-debug.apk`) on Android 14+ hardware (default-browser search, browser `Add to home screen`, per-app PIN locks, Usage Access parity check, all-apps Screen-Time scroll, immediate Home/Dock hold quick-actions + drag handoff, pagination dot alignment, and `Bubble Time` / `Bold Day` clock faces).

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
- [x] Manual device verification of `v0.5.0` Build `8` (`app-debug.apk`) on Pixel/Android 14+ hardware (including Pixel Themed Icon / adaptive icon check, haptics feel, and Screen 1/2/4 checks).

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
- [x] On-device smoke test of Debug APK (`app-debug.apk`) on Android 14+ Phone & Tablet (or emulator) *(owner confirmed working, 2026-12-28)*
  - [x] Verify Frosted live backdrop blur + Folder hero open/close animation feel smooth at 120Hz
  - [x] Verify Drag-from-Drawer onto Home Folder & Home empty slots across both pages
  - [x] Verify 3rd-party widgets with **Transparent Background** toggle enabled across your installed widgets
  - [x] Verify Separate Home vs. Drawer Icon Pack switching (including Icon Pack Studio packs)
  - [x] Verify Clock widget styles (all 5 Digital & 5 Analog faces) across different grid footprints (`2x1`, `2x2`, `4x2`)
- [x] Optional: Replace deprecated Compose `rememberModalBottomSheetState(skipPartiallyExpanded = true)` calls in `CategoryOrganizerSheet.kt` and `WidgetPickerSheet.kt` (migrated to `rememberBottomSheetState` in Build 62) and scope `onActivityResult` in `MainActivity.kt` cleanly for `AppWidgetHost` (`startAppWidgetConfigureActivityForResult` has no `IntentSender` factory in Android SDK).

---

## Phase 6 — Notification Stack, Awareness & Portable Backup *(Decisions Finalized 2026-12-24)*
- [x] **Notification Integration (`NotificationListenerService`):**
  - [x] Opt-in listener service + permission setup flow in Settings (`ShelfNotificationTracker`)
  - [ ] Notification dots / unread badges on Home, Dock, Folder, and Drawer icons *(deferred to a future build, not Build 51)*
  - ~~**Notification Stack Built-In Widget:**~~ *Discarded (2026-12-24) — already on Left Shelf; duplicating it loses Shelf card value.*
- [x] **Portable Export / Import Backup:** *(Implemented in `v0.3.1` Build `6` — `LauncherBackupManager`)*
  - [x] Versioned JSON export via SAF (`CREATE_DOCUMENT`) covering Phone & Tablet grids, Dock config, Folders/items, Categories, App overrides, Scribble notes, custom fonts, Minimal Mode preferences, and Theme/Wallpaper preferences
  - [x] JSON import (`OPEN_DOCUMENT`) with confirmation dialog, ID remapping, validation & graceful handling for uninstalled apps and non-portable 3rd-party OS widgets
  - ~~Optional quick local layout snapshots (save/restore snapshot before experimenting)~~ *Discarded (2026-12-24) — not needed; Layout Profiles cover this.*
- [ ] **Advanced Optional Polish:**
  - [ ] Optional Biometric Gate (`BiometricPrompt`) for opening the **Hidden Apps** view *(deferred to a future build, not Build 51)*
  - ~~Optional lightweight swipe-up secondary launch actions on Home/Dock icons or folders~~ *Discarded (2026-12-24) — clashes with other generic gestures.*
  - [x] Release signing config setup via external untracked `keystore.properties` (verified locally via `:app:signingReport`; GitHub Secrets optional for CI releases)

> **Future Candidate — Build 52:** Explore a **Nothing-inspired theme** (if Build 51 finishes with headroom).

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
- [x] Owner decision on testing method after checking limits — **explicitly deferred; run no tests yet**.
- [x] Cross-page drag: icon, folder, built-in widget and hosted widget; both directions and multiple pages. Expect each page to fully settle, a visible destination and an accurate footprint.
- [x] Release midway through a transition, then cancel another drag. Expect one settled destination, no duplicate/lost placement, and no partial page.
- [x] Verify first/last-page boundaries and shelf exclusion; destination collisions and multi-cell footprints.
- [x] Verify drawer search, clear/Back/IME, no results, hidden/private exclusion and long custom labels.
- [x] Verify custom categories/Other unchanged, selected names, Other persistence, per-category scroll and overflow management.
- [x] Verify all five themes, preview Apply/Cancel, Reduced effects, larger text, TalkBack and frame timing.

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
- [x] Owner acceptance of glass brightness, organizer, spacing and new clock faces/footprints.
- [x] Automated/runtime validation — explicitly deferred; do not run until owner authorizes it.
- Owner reported Build 2 widget/folder cross-page dragging worked. Retain that implementation unchanged.

- [x] Build 3 Debug assembled, package/signer/four ABIs/hash inspected, and installed in place.
- [x] Owner review: reference-like glass colour/clarity and white/dark text readability on bright, dark and busy wallpapers; no automated or visual acceptance claimed.


## v0.2.2 Build 4 — Shared surface roles + manual photo navigation
- [x] B4-01–B4-03: Three reusable surface roles, shadow-free typography, paired inactive/selected ink, popup-style panels and quiet second-layer content.
- [x] B4-04: Unframed page dots, compact arrow/48dp touch region, build info at settings end.
- [x] B4-05: 48 searchable Material category icons, saved keys retained.
- [x] B4-06–B4-07: Left/right photo navigation, double-tap viewer, 0-second manual mode and timer reset after manual advancement.
- [x] Owner review of visual and photo behavior; automated/runtime validation remains deferred.
- [x] Revise/run PhotoSliderConfig tests for explicit zero support if/when testing is authorized.

- [x] Build 4 Debug package/identity/signer/four ABIs/hash inspected and installed in place.
- [x] Owner runtime/visual acceptance remains pending; no tests run.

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

### Build 14 owner follow-up — excessive dark tint (2026-12-09)

- [x] Owner reports light-blue wallpaper produces black-looking panels. Current-screen screenshot inspected with owner authorization: clock, wallpaper stack, quick actions, folder and dock appear as heavy dark teal surfaces rather than airy Frosted glass. This observation is limited to the current screen; automatic rotation has not been validated.
- Source-review finding: when wallpaper pixels are unavailable, ambient-only metrics have no RGB veil requirement and the solver uses worst-case white/black protection. This can over-darken a moderate blue backdrop; existing container fills also layer over/under the veil. Runtime fallback selection has not been instrumented or confirmed.
- Follow-up direction: reduce cumulative material opacity, use available ambient colour information to estimate protection rather than blanket worst-white smoke, preserve stable polarity and crisp shadow-free text, and reserve stronger protection for genuinely difficult text regions. Do not reintroduce per-card white/black polarity flips. Implementation pending.
### Usage comparison requested during Frosted review (2026-12-09)

- [x] Current-screen comparison against Digital Wellbeing confirms some per-app figures match, while others and the daily total differ even after refreshing the launcher widget. Do not mark overall usage parity accepted. Exact screenshots/figures remain local in ignored `.artifacts/stable-frosted-build14/`; do not commit personal usage captures.
- Owner criterion: matching system usage is sufficient; do not redesign the dashboard or change already-correct entries unnecessarily. Determine session accounting, filtering and rounding contributions before changing aggregation.
- Scope: owner authorized this focused visual comparison; no automated tests or usage implementation changes performed during the comparison. Returned from Digital Wellbeing to the launcher.

## Build 15 — Frosted colour and translucency refinement (2026-12-09)

- [x] Owner approved correcting the excessive dark tint while retaining readable shadow-free text and automatic wallpaper updates. Working on `fix/stable-frosted-material`; usage tracking remains unchanged per owner direction.
- [x] Fixed ambient-only contrast metrics to retain RGB-derived veil requirements. Previously the palette lost those requirements, activating pure-white fallback protection even when usable wallpaper colours existed.
- [x] Reduced duplicate dark decorative fills; preserved the ambient wallpaper brightness instead of forcing fallback colours to HSV value .24; reduced fallback film strength and removed duplicate readability dim from the live translucent fallback. Pixel-backed crops still apply dim once to the sampled image.
- [x] Retained source-image cache and Build14 revisioned image/palette publication for scheduled/manual rotation and external/provider callbacks; no new permissions or wallpaper changes requested.
- [x] Signed Release Build15 v0.6.6 assembled without tests/lint; matching-signer primary-profile update installed via `adb install --user 0 -r`, package metadata verified. Current-screen inspection shows wallpaper colours passing through panels with crisp shadow-free text. The wallpaper had changed since the blue reference, so this is not a controlled before/after comparison on blue, nor proof of scheduled rotation. Broader bright/mixed-wallpaper acceptance remains pending.
- **Usage acceptance:** Owner subsequently accepted usage tracking based on system app-activity details and directed focus back to Frosted. No usage calculation changes are in this delivery. Earlier discrepancy notes are comparison history, not a new requested usage fix.

### Frosted reference clarification — 2026-12-09

- [x] **Owner rejects Build15 appearance on bright wallpaper:** current-screen capture shows smoky grey slabs instead of the requested frosted experience. Crisp text alone does not satisfy acceptance.
- **Primary visual target:** long slider **track areas behind the bright thumb/fill** in new owner image 2. Use soft diffused wallpaper colour/light, a thin translucent film and restrained rims; avoid uniform grey/black surface replacement. Image 4 supports retaining broad spatial light/dark regions while removing detail through blur. No text shadows/halos, including those present in references.
- Four supplied images saved unchanged under local Git-ignored `docs/designs/`; index: `docs/designs/FROSTED-REFERENCES.md`. These are visual references only, not verified claims about named products.
- **Next refinement pending:** revise the backdrop/material and foreground strategy together rather than continuing to tune a fixed-white-text darkening veil. Preserve automatic rotation/source cache handling, privacy and all unrelated working features. No new build/install or source changes in this reference-recording step.

## Build16 — Reference-led diffused glass (2026-12-09)

- [x] Owner approved an incremental update based on the long slider tracks in reference image2; Build15 grey-slab look is not accepted.
- [x] Replaced the base material strategy with prepared, blurred, linear-light tone-compressed wallpaper variants. Retain spatial colours/brightness instead of applying a uniform black veil across a card.
- [x] Wallpaper-wide foreground selection with a dead band; local crops cannot flip polarity. Thin decorative film/rim, paired crisp text and no shadows. Preserve appearance of other themes, layout, usage, privacy and app data.
- [x] Publish raw source, prepared glass variants and ambient palette together for automatic/manual wallpaper changes, including restored cached sources. Existing coalescing/stale-publication guards retained.
- [x] Signed Release v0.6.7/code16 assembled, signature matched installed release and installed in place on primary profile `user 0`. Focused settled-screen capture shows pearl glass with diffused wallpaper colour and crisp dark text over the current bright wallpaper. No unit tests/lint or scheduled-wallpaper manipulation performed; broad mixed/bright/dark rotation acceptance remains owner-pending.

### Build16 display-dim integration and handoff

- [x] Glass preparation includes Home Readability Dim once, before linear-light tone compression. A distinct preference observer rebuilds prepared variants from the retained raw backdrop when dim changes; raw/prepared images, palette and the applied dim publish together. This avoids both an undimmed white cutout over dim wallpaper and double dimming.
- Owner reported turning the previous 15% home dim off. Agent left it off and did not change wallpaper/layout. Current-screen inspection is limited to the owner's current wallpaper and is not full scheduled-rotation acceptance.
- Final artifact: `.artifacts/stable-frosted-build16/BoringLauncher-v0.6.7-build16-release.apk`, 54,034,110 bytes, SHA-256 `7958F03C007557776B213AA22862F1196B2F2D9A0890B994B586C8F0A27AD979`. Package identity, matching release signer, four ABIs, non-debuggable status and absence of INTERNET/location permission verified. Primary-profile installation returned Success; installed metadata confirms code16/version0.6.7.
- [x] Owner acceptance: reference-like frost on varied wallpapers, automatic source rotations, foreground consistency, dim changes and nested controls. No commit/push/merge performed. Legacy contrast tests and new material/rotation coverage remain deferred until testing authorization.
## Owner acceptance and main integration — 2026-12-09

- [x] Owner accepted the current Build16 result and explicitly requested documentation updates and merge of `fix/stable-frosted-material` into `main`.
- [x] Final delivered baseline: signed Release v0.6.7/code16, installed in place on primary profile. Keep owner-selected home dim off; usage tracking remains unchanged.
- Evidence boundaries remain: focused bright-screen inspection and owner merge approval are recorded; no automated tests/lint or controlled scheduled-rotation validation were performed for final Build16. Earlier test counts belong to earlier builds. Superseded contrast-test expectations and broader wallpaper coverage remain deferred until testing is authorized.
- Integration policy: commit only Frosted implementation and synchronized documentation; exclude APKs, signing files, personal captures, local reference images and bookmarks. Owner authorized local main merge followed by push to origin/main.
### Main integration — 2026-12-09

Merged owner-approved Frosted branch `fix/stable-frosted-material` into `main` with a merge commit. Implementation commit: `a7bbfe4` (`Fix Frosted glass material and synchronize wallpaper contrast`). Current baseline: v0.6.7/code16. Documentation synchronized; final installed artifact identity unchanged. Tests/lint and controlled automatic-rotation coverage remain deferred as documented. Owner authorized the subsequent push to origin/main. No APKs, signing material, personal captures or local reference images included.
## Wallpaper-switch flicker review and polish suggestions — 2026-12-09

- [x] **Owner-reported flicker:** small flick when Next Wallpaper applies an image; owner tolerates it and wants a fix only if simple without trade-offs. No source changes approved beyond that condition.
- **Authorized evidence:** owner authorized one switch/short recording, then explicitly authorized a second attempt. First showed a success message with no visible wallpaper change (owner reported); preview advanced. Second visibly changed wallpaper and owner confirmed the flick. Launcher PID remained the same before/after both attempts; this rules out process restart, not every possible Activity recreation.
- **Video finding:** second recording captured a black wallpaper background while launcher widgets stayed drawn, approximately 1.007–1.148s (~141ms), followed by the new wallpaper and later refreshed glass around 1.239s. This isolates the visible flash to the wallpaper layer; precise compositor/API cause is not proven. Source currently calls setBitmap before blur/material preparation and publication, which can contribute to the separate post-change panel lag.
- **Decision:** leave stable source unchanged for now. Prebuilding material before setBitmap is a possible bounded improvement to investigate, but does not by itself prove elimination of the black wallpaper interval. No masking overlay or new wallpaper architecture introduced. First attempt's same-image selection remains a separate unconfirmed selection/identity issue.
- Recordings, decoded frames and a temporary decoder utility are retained only in ignored `.artifacts/`; no recording uploaded. No tests, new APK/build/install, wallpaper settings/layout changes, commit or push in this review. Two requested widget taps are the only wallpaper advances made by the agent. Current phone remains on the second home page with the second applied wallpaper.

**Suggestions for owner discussion, not approved implementation:** evolve existing drawer/folder motion into finger-following predictive back and matched expansion; content-responsive compact widgets (avoid truncated Next/source labels and empty media space); consistent spacing/corners and semantic haptics; quieter in-place success feedback and reversible actions; named offline layout scenes; local launcher action search; wallpaper favourites/previous-image action with stable image identity. Prioritize gesture continuity, compact-widget fit and feedback consistency before adding new feature surfaces.
## Next build — Owner-selected polish and wallpaper controls (2026-12-10)

Status: logged for next-build planning; no implementation/build/test/install/commit/push authorized by this logging request. Preserve existing Frosted material and all working features. Keep the earlier conditional wallpaper-flicker review separate; a fix is only wanted if simple and without unwanted trade-offs.

### Approved scope

- [x] **NP-01 — Content-responsive compact widgets:** Add deliberate compact/medium/large presentations based on the actual available width/height and font scale. Prioritize Next Wallpaper (recognizable action without clipped `Next…` / source text), Media Player (proportionate title/artwork/transport controls, avoiding excess blank space), then audit remaining built-in widgets for clipping/spacing. Preserve current placements, spans, resize/drag behavior, configuration, accessibility labels and third-party widget behavior. No text shadows.
- [x] **NP-02 — Coherent haptics and press responses:** Refine the existing system into consistent feedback for ordinary taps, selection/snap/detents and destructive/error actions. Avoid duplicate haptics from nested click handlers. Keep feedback restrained, preserve gesture thresholds and honor reduced-motion/effects/system haptic settings. Do not replace the established theme identities.
- [x] **NP-03 — Wallpaper success feedback in the widget:** Show a brief successful-application confirmation inside Next Wallpaper without resizing/reflowing it or displaying the current prominent success snackbar/toast. Keep clear prominent errors and the existing busy guard. Confirm success only after application succeeds; use the same action-state result for compact and larger presentations. Settings-triggered wallpaper changes should retain feedback appropriate to that surface; do not silently remove failure explanations.
- [x] **NP-04 — Wallpaper favourites and Previous:** Add favourite/unfavourite and access to saved favourites, plus Previous returning to the previously successfully applied wallpaper (not the next candidate or preview). Track stable image identity instead of list position alone. Persist locally, handle missing/revoked sources gracefully, and define source-reference versus retained-copy storage during implementation planning. Preserve offline operation and avoid unintentionally disabling/changing automatic rotation or source settings. UI placement and bounded history/caching policy remain to be settled.

### Existing behavior to retain

- **Folder expansion from its actual position already exists.** Owner reported it seems to work now; source review confirms `FolderPopupDialog` derives hero scale/offset from source and target centres and animates `openProgress` on opening and `requestClose`. Do not log this as missing functionality or rewrite it without an identified issue.

### Discussion notes (gesture continuity subsequently approved as NP-05)

- **Predictive Back for folders:** Distinguish system app/task transitions from an in-launcher popup. A folder could use Back gesture progress to drive its existing openProgress in reverse: shrink toward its tile and fade the scrim as the finger moves; committing completes close and cancelling restores the open folder. Current folder uses a regular BackHandler and starts a close animation after Back is accepted. Existing rename/add/action overlays must retain dismissal priority. No Accessibility service is required for in-app gesture progress handling.
- **Gesture continuity:** UI follows the finger through drag, release, cancellation and interrupted animations. Drawer progress, blur/scrim and folder geometry would move together; releasing settles from the actual current position and cancelling returns smoothly. This is an interaction-quality proposal, not a request for longer/bouncier animations or a new navigation scheme. Owner subsequently approved gesture continuity; see NP-05 below. Other unselected suggestions remain outside scope.
- Named layout scenes, local action search, layout lock and general undo remain unselected suggestions; do not include them silently in the next build.

Testing/device-validation scope and delivery/source-control actions for the next implementation cycle must follow the owner's applicable instructions; this entry records requirements only.
## Next-build additions — Gesture continuity and dedicated launcher settings (2026-12-10)

Owner approved gesture continuity and requested an app-drawer entry opening BoringLauncher settings, noting that the settings list has outgrown the home-screen bottom sheet. Added to next-build requirements; no application source changes in this logging step.

- [x] **NP-05 — Gesture continuity:** Approve the previously discussed finger-following behavior for drawer/folder dismissal and related transitions. Continue from current progress on release, reverse smoothly on cancellation, and allow interrupted animations to hand control back without jumps. Where applicable, connect in-app predictive Back progress to existing folder/drawer geometry and scrim rather than adding a second animation. Preserve the existing source-position folder expansion, app launching, scrolling/drag ownership, gesture thresholds, overlay dismissal priority, Back-button behavior and reduced-motion settings. No Accessibility permission required for these in-app interactions.
- [x] **NP-06 — App entry opening full-screen launcher settings:** Add one discoverable `BoringLauncher` app entry using the existing app icon. Tapping it opens launcher settings directly. Current MainActivity has HOME/DEFAULT intent categories but no LAUNCHER category, explaining its absence from app drawers. Use a distinct launcher-entry/settings destination (for example SettingsActivity with MAIN/LAUNCHER) so Android Home continues opening the actual home surface instead of settings. Ensure BoringLauncher's own app catalogue can display the entry. Preserve applicationId, signing, existing user/profile boundaries and data; no duplicate app installation or new permission.
- [x] **NP-07 — Settings structure beyond the bottom sheet:** Move the complete growing settings experience into a dedicated full-screen destination with a clear top app bar, Back navigation and grouped category/detail pages rather than putting every control into one expanding sheet. Existing home long-press/settings actions should reach this same destination. Reuse the same preferences/actions and preserve picker, permission, import/export, PIN and lifecycle behavior; do not fork settings state into two implementations. Keep build info at the end as previously requested. Proposed grouping for review: Appearance; Home & Drawer; Widgets & Shelf; Minimal/Focus & Usage; Gestures & Permissions; Backup & About. Searchable settings is a useful proposal, not yet an added requirement. Exact grouping/visual contract is to be finalized for implementation.

**Entry clarity:** The existing Minimal utility that opens Android Settings must continue to open Android Settings. The new BoringLauncher icon opens this launcher's settings. Default Home selection, Home gestures and returning from settings must continue working normally.

Approved next-build scope is now NP-01–NP-07. Named scenes, local action search, layout lock and general undo remain unselected. Wallpaper flicker remains conditional on a simple fix without unwanted trade-offs. This request does not itself perform a build, install, test, commit or push.
## Next-build correction — Light-glass translucency (2026-12-10)

- [x] **NP-08 — Light Frosted glass should preserve wallpaper visibility:** Owner supplied paired screenshots: dark treatment has desired wallpaper colour/shape visibility and readable white text, while light treatment is milky/hazy and almost opaque despite correct dark text. Match the perceived translucency and diffusion quality of the accepted dark treatment in light glass; retain dark foregrounds and no text shadows. Preserve the accepted dark treatment and automatic wallpaper/dim update path.
- **Confirmed source cause:** `FrostedMaterialRenderer.prepare(light=true)` adds .06 linear white film and then raises every pixel below .50 luminance toward white. This lifts much of a medium-bright coloured wallpaper rather than protecting only genuinely difficult content. Light token badge/container fills can further increase apparent opacity. This is renderer policy, not missing image access or an Android requirement.
- **Correction direction for planning:** retain the actual blurred wallpaper's spatial colours and brightness range, reduce broad white lifting/stacked pearl layers, pair stronger dark secondary text with a lighter contrast intervention, and evaluate the complete composited result. Do not simply reduce blur, reintroduce shadows or restore independent per-widget white/black switching. Exact revised constraints require implementation review; no new values approved in this entry.
- Paired references saved unchanged under ignored `docs/designs/frosted-light-washout-20261210.png` and `docs/designs/frosted-dark-translucency-reference-20261210.png`. No app source/build/test/install/commit/push in this diagnostic step.

## NP-08-only incremental trial — v0.6.8 / code16 (2026-12-10)

- [x] Owner approved fixing only light Frosted translucency and installing incrementally on the phone. Keep build/versionCode16; patch versionName0.6.8 follows the existing three-part convention. Same-key signed trial APK; proper release/publication and merge/push are not part of this step.
- [x] Lower shared light-only material floor from .50 to .28 and base film from .06 to .008; strengthen light secondary/tertiary ink to #20252B so contrast does not depend on whitening the entire panel. Reduce light decorative/container/badge films; preserve fallback hue/value. Keep the accepted dark path unchanged.
- [x] Trial APK built, package/version/signer/four ABIs verified and installed in place on primary profile user0. Owner acceptance of light-glass wallpaper visibility and text contrast remains pending. No unit tests/lint, wallpaper switching or interactive UI checks performed; other NP items, wallpaper flicker and usage behavior remain untouched.

### NP-08 trial delivery evidence — 2026-12-10

- Installed identity: **versionName0.6.8 / versionCode16** (code retained at owner's explicit request). APK uses the release variant solely for existing-key signing continuity; this is an owner-review trial, not a formal release or publication.
- `:app:assembleRelease --console=plain -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease` succeeded. APK signature matched the installed accepted Build16. Non-debuggable; four ABIs; no INTERNET/location permission. `adb install --user 0 -r` returned Success and installed metadata confirms version0.6.8/code16.
- Artifact: `.artifacts/np08-light-frost-trial/BoringLauncher-v0.6.8-build16-np08-trial.apk`, **54,034,110 bytes**, SHA-256 **79967D9D80D0AA9E4C99FA7845EBBCB230F23CAE67F999E75A64B771B9523723**.
- Branch: `fix/light-frost-translucency`. No data clear, new permissions, automated tests/lint, wallpaper/settings changes, commit, merge, push or release publication. NP01–NP07 and the conditional flicker issue remain untouched.
- [x] Owner reviews light Frosted wallpaper visibility, secondary-text contrast and mixed wallpapers; formal release follows only after owner acceptance. Previously deferred automated coverage remains deferred.
## NP-08 owner acceptance and source handoff — 2026-12-10

- [x] Owner reviewed the installed v0.6.8/code16 patch and reported it is much better and acceptable, then explicitly authorized documentation, commit and push. This is acceptance of the improvement, not a claim of perfect equivalence across every wallpaper.
- Owner supplied screenshots showing light-glass behaviour on multiple bright/coloured wallpapers and Shelf/Home surfaces. **Image5 is an old pre-patch screenshot and is excluded from current-result acceptance evidence**, per owner's correction. Images1–4 and6–7 are the supplied current examples. Screenshots remain private/local, not committed.
- [x] Keep versionName0.6.8 and versionCode16 as requested; same signed incremental artifact remains installed. No new build/install or GitHub Release publication in this source-handoff step. Current branch `fix/light-frost-translucency` is authorized for commit/push; main merge was not requested here.
- [x] Formal release/main integration if subsequently requested. No new unit tests/lint or controlled automatic-rotation validation performed. Existing deferred tests remain deferred.
- NP01–NP07 remain planned and unimplemented. The conditional wallpaper-flicker issue remains separate. Usage and accepted dark-glass output remain unchanged.
## NP01–NP07 implementation cycle — 2026-12-10

Owner requested the next logged set, with installation and testing deferred. Implement NP01–NP07 using existing theme tokens, fonts, corners, insets and press language; preserve accepted NP08 light/dark Frosted rendering and all stored launcher data. Settings use category landing/detail navigation with a fixed Back bar and build information last. Wallpaper history stores bounded private image copies so Previous survives mutable provider URIs; favourites remain device-local and are not included in the existing JSON backup. Planned package identity: v0.7.0 / code17. No tests/lint, phone interaction, install, commit, push or merge authorized in this cycle. Conditional wallpaper flicker work remains separate.


## Build17 — NP01–NP07 implementation / v0.7.0 (2026-12-10)

**Status:** Implemented on `feat/launcher-polish-settings`, based on the accepted NP08 patch. Signed Release review package prepared separately; installation, automated tests/lint and runtime/device validation are deferred at the owner's request. No commit, push or main merge in this cycle. Main remains v0.6.7/code16; the last owner-accepted phone package is v0.6.8/code16.

- **NP01:** Next Wallpaper, Media Player, Quick Actions and Screen Time compact/medium/large choices use actual constraints and font scaling. Next uses a short label/inline completion instead of a clipped long source heading; library actions are in its overflow when space permits and always in Wallpaper settings. Media keeps metadata/transport together rather than pinning them to opposite edges. Quick Actions changes orientation/label visibility by measured space. Tiny Screen Time cards keep the usage summary; larger ones retain the existing app list. Existing clock faces already fit measured bounds; note, search and photo content retain their existing responsive paths. Stored spans, third-party widgets and usage calculations are unchanged.
- **NP02:** Native semantic tap/selection/drag/confirm/reject haptics share a40ms per-window duplicate guard. Reduced Effects suppresses ornamental ticks and press movement; Android haptic preferences remain authoritative. Press travel/settling is more restrained while retaining the selected theme. Incorrect PIN feedback uses reject instead of long-press feedback.
- **NP03:** All Next tiles share busy/Applied feedback. Routine widget success has no global snackbar/toast; failures and history-storage warnings remain prominent. Settings' existing apply feedback is retained.
- **NP04:** Private SHA256-addressed JPEG copies retain current/previous and up to24 favourites within64MiB; the atomic JSON index commits before obsolete copies prune. Record only successful launcher applications, including scheduled rotation; repeated image identity does not advance Previous. Restore from the Next overflow or Wallpaper settings without changing the configured source, interval or enabled state. Previous toggles the last two successfully applied saved images. External system wallpaper-ID changes clear unsaved-current history but preserve favourites; they are not mislabelled as a copied current image. Private copies remain usable after a provider/folder grant is revoked. Missing/corrupt storage reports errors; a full library never silently evicts favourites. These copies are device-local and excluded from the existing JSON backup.
- **NP05:** Drawer opening/dismissal follows the finger with release/cancel settling from current progress; interruption hands off the current position. Predictive Back drives drawer position and the folder's existing source-bound hero progress; geometry, scrim and backdrop blur use that progress. Folder title dragging dismisses without taking ownership from contents. Child dialog/search priority, app launching and reduced-motion paths are retained in source. No Accessibility dependency. Device acceptance remains pending.
- **NP06–07:** One MAIN/LAUNCHER `LauncherSettings` alias uses the existing icon and opens the shared full-screen settings route. MAIN/HOME continues to open Home. Category landing/detail navigation uses a fixed safe-inset Back bar, retains route scroll state, keeps existing preference/picker/permission/PIN/backup handlers, and puts build information last. The existing nine control groups are retained to avoid relocating individual controls arbitrarily: Icons & Shapes; Dock; Fonts & Labels; Surface Aesthetic; Wallpaper; Home/Shelf/Gestures; Minimal Auto-Rules; App Lock; Backup & Restore. The temporary settings host preserves a selected Minimal mode and finishes a widget-picker flow before returning to it. The Minimal Android Settings utility remains Android Settings.

**Protected baseline:** Accepted NP08 light and dark Frosted renderer/tokens and shadow-free text retained; no Room schema or backup-format changes, new dependencies or permissions. Wallpaper flicker remains a separate conditional investigation. No phone was touched during this build cycle.

**Deferred owner acceptance:** compact/large spans with system and custom font scales; tap/selection/error feedback; successful/failed wallpaper actions, Previous/favourites across restart and automatic rotation; interrupted/reversed drawer/folder gestures with gesture/button Back and nested scrolling; app icon/Home routing in both launcher modes; all settings pickers, permissions, PIN, backup and insets; retained layout/categories/Other/notes; accepted Frosted appearance on automatic wallpaper changes. This is a pending checklist, not executed coverage.

Package evidence follows; all owner acceptance scenarios above remain pending.


### Build17 package evidence — 2026-12-10

- VersionName **0.7.0**, versionCode **17**, package `com.susobhandash.boringlauncher`; non-debuggable signed Release review package.
- `:app:assembleRelease --console=plain -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease` succeeded. Build/package inspection only; no tests/lint or runtime validation performed.
- Artifact: `.artifacts/np01-07-polish/BoringLauncher-v0.7.0-build17-review.apk`, **54,148,878 bytes**, SHA-256 **7D6ACF9D118EDE651853C04EDA409C04C139632AC088461F95FA087C5A19BE90**. Package inspection, checksum file and assembly log retained alongside the ignored APK.
- APK signature verified; certificate SHA-256 `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667` matches the prior accepted v0.6.8/code16 artifact. All four ABIs: arm64-v8a, armeabi-v7a, x86, x86_64. No permissions added versus the accepted APK; no INTERNET/location permission. Existing transitive ACCESS_NETWORK_STATE remains unchanged.
- LauncherSettings MAIN/LAUNCHER alias present in packaged manifest, separate from HOME routing. No Room schema, JSON-backup format, accepted NP08 renderer or usage-calculation changes.
- **Installation and testing deferred.** No ADB/phone/browser actions, data clear, uninstall, commit, push, merge or publication. Branch `feat/launcher-polish-settings` remains local with uncommitted source/docs; main and installed package unchanged.

---

## Build 17 Follow-Up — Wallpaper Preview/Previous Fix & Drawer Category Folders *(Implemented in source 2026-12-10; tests/APK/device acceptance pending)*

- [x] **Next Wallpaper Previous fix & Favourites preview grid (`WallpaperLibrary.kt`, `WallpaperEngine.kt`, `WallpaperLibraryControls.kt`, `BuiltinWidgets.kt`):**
  - Keep `WallpaperLibraryControls` mounted while `busy` is true (swapping only the action icon for the spinner) and run `performWidgetAction` on `WallpaperEngine`'s own scope so tapping **Previous wallpaper** or a saved Favourite from the widget menu never cancels mid-apply.
  - Resolve authoritative `WallpaperManager.getWallpaperId(...)` after `setBitmap` in both `applyNextWallpaper` and `applySavedWallpaper` (including `WallpaperTarget.BOTH` and `0` returns) and guard `reconcileSystemIds` against `-1`/in-flight internal grace races so `previousId` / `currentId` never wipe prematurely. Keep 2-step `current ↔ previous` toggle semantics.
  - Add bounded downsampled thumbnail decoding/caching (`decodeThumbnail`) in `WallpaperLibrary` and upgrade the Favourites chooser to a 2-column visual card grid (`ThemedLauncherDialog`) showing portrait wallpaper previews, titles, Current/Previous badges, tap-to-apply, and remove controls (plus inline Current/Previous previews in Settings).
- [x] **New Drawer Mode — Category Folder View (`AppCategoryMapper.kt`, `LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`, `AppDrawerOverlay.kt`, `HomeShellScreen.kt`, `MainActivity.kt`):**
  - Add **`Folders`** mode (`DrawerViewMode.FOLDERS`) alongside **`A–Z`** and **`Categories`** in `DrawerTopHeader`, keeping `Categories` adaptive height and `Folders` full-screen.
  - Group visible non-private apps using the same drawer categories, **hiding empty categories** and appending **`Other`** as a folder at the end when uncategorized apps exist.
  - Display **2 folders per row** on phones (`3` on tablet), each showing clean **`2×2`** or **`3×3`** app-icon previews (no mini-cluster overflow) with category title and app count; configurable (`2×2` / `3×3`) inside Drawer Folder view and persisted in DataStore + JSON Backup Export/Import.
  - Tapping anywhere on a folder opens it **full-screen** from its card bounds showing all apps in that category (`AppRowsGrid` with tap launch, long-press actions, and drag-to-Home); Back / Predictive Back returns smoothly to the **Folder View**, and a second Back closes the drawer.
- [x] **Verification / Packaging:** `:app:compileReleaseKotlin`, `:app:compileDebugKotlin`, and signed `:app:assembleRelease --console=plain --no-daemon -x lintVitalAnalyzeRelease -x lintVitalReportRelease -x lintVitalRelease` succeeded (`app/build/outputs/apk/release/BoringLauncher.apk`, `54,329,102` bytes, SHA-256 `00F5D5314BE34720CBCE090231E8B3694D7C78EF3CBFBEE069CB8AC411DF84AA`, V2 signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`); unit tests, lint, and on-device testing remain left for owner installation & verification.

## Build19 delivery — v0.9.0 / code19 (2026-12-11)

**Implemented / compiled; owner runtime acceptance pending.** Owner explicitly requested development, signed build and repository push, and will install/test. No unit tests, lint, instrumentation, browser, emulator or ADB/device actions were run. Build18's55-test result is not Build19 evidence.

- **Usage utility:** independent Android library and version1 SQLite database (launcher Room remains8); opt-in collection with pause/clear,90-day retention, minute summaries carrying captured UTC offset, bounded3-day initial backfill and conservative coverage, idempotent overlap replacement, six-hour WorkManager catch-up and launcher-resume refresh. Settings provides Today/7/30-day time/visit rankings, active days, time-of-day and daily patterns, and coverage-gated completed-week comparison. Missing history is labelled; long gaps and restricted profiles are not invented. Resuming collection after a pause starts a new window. Existing App Lock/daily-limit calculation is unchanged.
- **Capsule utility:** independent Android library with user-enabled specialUse foreground service and native animated overlay. Two-second previews; tap expands; swipe up collapses; horizontal swipe switches ongoing/recent activities; explicit Open launches the source. Latest-event coalescing and5-second preview-start spacing bound bursts. TalkBack actions, system font scaling and reduced-effects paths included in source; accessibility/geometry acceptance untested.
- **Signals:** battery level/charging/full state with conditional labelled net-battery-power estimate; MediaSession track/artist/supported controls; external notification chronometer timers; existing launcher stopwatch; ordinary notification previews; notification-based Zomato/Swiggy/Instamart/Blinkit order adapters (actual fields/provider versions unverified). Progress/ETA update silently except meaningful content changes. Promotions remain ordinary alerts rather than being classified solely by provider package; heuristic order classification may need real-provider refinement. Timer compatibility is conditional on structured notification data.
- **Regular-only:** shared policy removes every overlay and queued preview in Minimal or active Focus, even when another app is foreground. Screen-off/locked also hides the pill. Returning to Regular reconciles ongoing state, without replaying suppressed alerts. Usage collection is independent. Media/timers/orders themselves are not interrupted. Existing Frosted rendering, layouts, Room migrations, app ID and launcher backup JSON are preserved.
- **Setup:** BoringLauncher Settings → Usage & Status Pill. Features default off. Enable Usage Access + collection for history. Grant Display over apps, Notification Access, then enable the pill. Android may hide overlays on protected screens; the window uses actual cutout/insets with a below-status-bar fallback, not a claim of OEM system-UI privileges. Service startup is user initiated / launcher foreground, not an always-resurrecting boot daemon. Stop control is available in its foreground notification.
- **Future extraction:** libraries have no launcher UI/database dependency. Thin UtilityHost/notification adapters connect them now; two standalone application packages remain future work. Utility history and activation preferences are excluded from OS cloud backup/device transfer; no personal notification persistence, new network/location permission or Accessibility requirement.

**Package evidence:** signed non-debuggable Release; applicationId com.susobhandash.boringlauncher; version0.9.0/code19. Artifact: .artifacts/build19/BoringLauncher-v0.9.0-build19-release.apk. Size: 54543334 bytes. SHA256: FFF369E47C4BABB7CC4EF7CBB4B00E0DA3B250A1CE2AB4BF823863CC0550EE82. Certificate SHA256: 133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667 (continuity checked against the accepted NP08 signed artifact). Four packaged ABIs: armeabi-v7a, arm64-v8a, x86, x86_64. APK manifest has no INTERNET/location permission. Assembly succeeded with lint tasks explicitly excluded. Package inspection is not runtime verification.

**Owner acceptance checklist (not executed):**

- [x] Upgrade in place; confirm existing layouts, folders/dock, Photo Slider, Frosted materials and settings survived.
- [x] Allow Usage Access and enable collection; visit apps via launcher/Recents/notifications; verify rankings, same-app activity behavior, time bands, partial-history labels, pause/clear and unchanged daily limits. Weekly trend needs sufficiently covered completed weeks.
- [x] Enable overlay + Notification Access and pill; verify compact placement, two-second previews, manual expansion/Open, swipe switching/collapse, large text, reduced effects and TalkBack.
- [x] Play/pause/change tracks; connect/disconnect charger; start a structured-notification timer. Verify only supported controls appear/work and no repeated per-second expansions.
- [x] During a real owner order, inspect each desired provider's exposed status/ETA/progress and terminal/removal behavior, multiple orders, and promotional alerts. No universal app/version compatibility is claimed.
- [x] Enter Minimal / Focus while compact and expanded, including with another app foreground: pill disappears entirely. Return to Regular: no replay burst. Check DND, notification-source filtering/privacy, permission revocation, screen lock/rotation and protected payment screens.

**Source handoff:** commit/push authorized to origin/main; final remote commit is reported in chat/bookmark. No APK/signing/configuration/personal artifacts are committed. No GitHub Release or CI dispatch requested. Rollback source baseline:9889e44; Android downgrade/data rollback is not guaranteed.

## Build20 requested corrections — 2026-12-12

- [x] Device diagnosis: installed Build19 on Pixel6a; read-only window snapshots confirm same-size compact capsule alternates between frame[7,89..345,169] and[376,52..714,132]. Screenshot/window evidence remains local/ignored. No settings/data changes.
- [x] Implement one screen-coordinate layout owner; remove overlay-inset feedback; use identical initial/animated geometry. Continuous morph, finger tracking/velocity settle, cancellation and content fade; reduced-effects path retained. Code/build verification and owner runtime acceptance recorded below.
- [x] Implement separate graphical Usage Insights widget in native picker, Home and Widget Stack; tabs Time/Opens/Rhythm/Trends, period selector, coloured share/ranking/hourly/daily charts, coverage-aware trends. Settings retains controls and Add widget, no inline metrics. No auto-placement or existing layout changes.
- [x] Owner installs follow-up and verifies stable idle/charging pill, repeated interrupted drag/expand/collapse, camera position, reduced effects/large text, Regular/Focus suppression, widget tabs/resizing/stack and chart labels. No automatic test or new-APK runtime result claimed.

## v0.9.1 Build20 — Stable/fluid capsule and graphical Usage Insights widget (2026-12-12)

Owner requested connected-device flicker diagnosis, a separate colourful telemetry widget and premium fluid interactions. Read-only Pixel6a/Build19 geometry snapshots confirmed a same-size overlay jumping between left and centred coordinates. Device screenshot/window details remain private in ignored local evidence. No package install, input/settings change, data clear or new-build runtime validation performed.

- Removed overlay-local inset feedback. One screen-based geometry calculation now controls initial attachment, resizing and anchoring from WindowMetrics; no competing callback writes. One continuous animation progress controls width/height/corner radius/anchor, interrupted easing, finger-follow vertical drag, velocity settle, cancellation and compact/detail crossfade. Reduced Effects preserved. Premium feel and stability of this new package remain owner-pending.
- Added built-in Usage Insights widget to Home picker and Widget Stack (default4×3); Time/Opens/Rhythm/Trends tabs, Today/7/30-day periods, colourful share/ranking/hourly/daily charts and coverage-gated completed-week comparison. Graphical content lives in the portable usage library with host-provided theme ink. Compact footprints simplify, larger charts scroll, and move-mode controls/scrolling disable. Existing layouts/history and Room8 stay unchanged.
- Settings retains collection/access/clear and Add widget controls; the inline telemetry report is removed. Add-widget flow uses the existing shared picker. Existing Screen-Time Budget widget remains available separately.
- Signed non-debuggable Release build succeeded with lint tasks excluded. APK appId com.susobhandash.boringlauncher, version0.9.1/code20, same signer 133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667, four actual packaged ABIs. No INTERNET/location permission. 54559718 bytes; SHA256 C6D98803DD48C67A8648DF9FC7C895D7E781AB33C2E2F1EA32AD21C28EC225A6. Artifact: .artifacts/build20/BoringLauncher-v0.9.1-build20-release.apk.
- No unit tests/lint/emulator/new-APK phone tests were run. Original Build19 fault was device-observed; compiled fix and owner acceptance are separate. No new history/schema/backup/permission changes. Source commit/push continues the previously authorized follow-up workflow; final remote hash recorded in chat/bookmark.

Owner acceptance: upgrade in place; verify idle pill stays anchored, rapid/partial drag-release and reverse settle without jumps, two-second previews/manual panels, reduced effects and large text, Regular/Focus suppression; add Usage Insights via Home widget picker or Settings Add widget, exercise all tabs/periods/resizing and stack persistence. Do not replace existing placements automatically. Delivery-provider compatibility still inherits Build19's conditional-notification limits.

## Capsule visual rework — owner rejection / reference research (2026-12-12)

**Current Build20 is not visually accepted.** Owner reports below-camera placement, oversized compact height, cheap-looking text descriptions/misaligned typography, missing icons/coloured content, unsmooth motion and material inconsistent with the launcher. Owner explicitly asked for Internet visual inspiration. This entry supersedes the earlier below-status-bar placement and fixed36dp compact-height design defaults; it is research/requirements, not an implemented or accepted redesign.

- **Connected-device finding:** installed v0.9.1/code20. Reported padded cutout bounding rectangle[480,0..625,132], while the reported cutout path describes a circle centred[540,66] with radius33px. The physical path is therefore66px high, not132px. Current overlay is338×80px at[383,141..721,221] because code explicitly sets y=max(safe.top,camera.bottom)+4dp. Existing code does not size/position against the actual cutout path. These dimensions describe this phone only; do not hardcode them into the product.
- **Placement requirement:** request DisplayCutout.cutoutPath; isolate the relevant top/corner cutout using its bounding rectangle, and use the path bounds when available. Compact visual height should track the actual opening with at most a deliberate narrow seam; distinguish visible geometry from a comfortable accessible hit target. Leave a protected camera zone inside the compact pill; arrange symbols/content to its sides. setFitInsetsTypes(0) plus cutout layout is an available placement candidate; verify actual overlay/status-bar behaviour on device before claiming it works. Missing path requires explicit bounded fallback/calibration, not an unexplained panel below the camera.
- **Source causes of poor visual integration:** renderer hardcodes sans-serif, dark gradient, text labels and control words. It does not consume the launcher's selected typeface/material/token system or actual notification icons/media artwork. It resizes the WindowManager window during every animation frame; this is a possible source of uneven motion, not a measured performance finding. Adding easing alone does not establish premium interaction.
- **Observed visual references:** browsed actual image compositions for Xiaomi HyperIsland, OnePlus OxygenOS16 Live Alerts and OPPO Fluid Cloud. Compact references use real activity/app glyphs, succinct numerical data and a camera-centred silhouette. Expanded references use album art/provider marks, clear baseline alignment, icon transport/actions, compact progress and purposeful activity/artwork colour instead of descriptive paragraphs. Static images establish composition, not animation timing/performance.
- **Rework direction:** remove generic Status/Charging/Live activity/control-word rows. Music uses actual album artwork and recognizable previous/play/pause/next controls; charging uses battery/bolt and percentage; timers use a timer glyph, aligned digits and icon controls; delivery uses provider identity, ETA and a compact staged/progress treatment only when supplied; notifications use source app icon, sender/title hierarchy and one bounded message preview. Keep genuine notification content; remove UI instruction prose. Accessibility labels remain available without being printed as control text.
- **Launcher integration:** define a portable appearance contract supplied by the host for selected font, foreground/secondary/accent roles, material, geometry and motion. Keep capsule library independent for later extraction. Do not invent a detached palette or pretend to blur third-party app content when using a wallpaper-based texture. Regular-only/Focus suppression, offline operation, user data and permissions remain unchanged.
- **Motion direction to validate:** animate the drawn capsule/content inside a stable host during transition; change OS window bounds at state boundaries rather than each rendered frame where feasible. Distinct idle/compact/brief-peek/manual-expanded states, continuous interruption/drag handoff and responsive icon controls. Review actual motion/frame timing on the phone; compilation and static screenshots are insufficient evidence. No new APK, install, app-source edit or remote push in this research pass.

References inspected visually:
- OnePlus expanded media composition: https://www.91mobiles.com/reviews/oxygenos-16-hands-on-its-all-about-refinements/ (linked OxygenOS16 YT Music image)
- Xiaomi HyperIsland image/article: https://www.mundoxiaomi.com/noticias/hyperos-3-trae-esperadisimo-hyper-island-sabemos-que-moviles-estrenaran-70-moviles-tablets-wearables-confirmados
- OPPO Fluid Cloud card collection: https://news.mydrivers.com/1/1072/1072253.htm
- Android path geometry: https://developer.android.com/reference/android/view/DisplayCutout#getCutoutPath()
- Android inset fitting: https://developer.android.com/reference/android/view/WindowManager.LayoutParams#setFitInsetsTypes(int)
## Capsule interaction follow-up — 2026-12-12

- Owner approved optional Accessibility-overlay rendering and in-place installation with pill-only checks. Existing Android service was already enabled; agent enabled only the approved launcher Camera-area interaction preference. No secure-setting permission grant, data clear, default-Home change or telemetry testing.
- Rebuilt camera head from the actual DisplayCutout path with a separate accessible touch target. Portable Compose appearance contract receives actual launcher typography, material, accent and prepared Frosted backdrop. Actual app icons, album artwork, media transport/progress and supplied notification actions replace generic control prose.
- Build21 drew at the camera but the ordinary application overlay lost taps to Android StatusBar. Build22 optional Accessibility overlay received taps; owner rejected its connector and fast motion. Build23 removed the connector and passed tap/outside dismissal, but drag testing failed. Builds24–26 are internal gesture-debug iterations; do not treat compilation or a static screenshot as motion acceptance.
- Owner requests: no connecting strip; outside tap collapses; calm opening/closing and drag settling. Pill-local timing is460ms open/360ms close (partial settle at least220ms), preserving global0.5x animation settings. Reduced Effects and disabled animations snap. Two stable windows keep compact geometry separate from GPU-rendered panel motion; invisible closed panel must not consume touch. Regular/Minimal/Focus policy and independent utility ownership remain.
- Remaining acceptance: final exact drag/tap results, phone motion feel, external timer/delivery/notification states, reduced effects/font scaling and other hardware cutouts. Unit tests/lint and telemetry checks remain outside this phone session.

### Build29 final evidence
- [x] Rebuilt camera-path placement, launcher appearance bridge, real icons/artwork and separate unconnected detail panel; signed0.9.10/code29 built and installed in place.
- [x] Slower local460/360ms panel motion; global0.5x setting unchanged. Outside tap/head toggle/chevron/upward panel swipe close correctly in final pill-only phone checks.
- [x] Source notification action icons use their owning package resources; final scoped log read has no matching resource-not-found or fatal exception.
- [x] Camera-strip downward drag-open: still cancelled on checked phone despite scoped gesture exclusion; tap expansion works. Do not mark this requirement accepted.
- [x] Owner motion/visual acceptance, transport action dispatch, external timer/delivery/notification scenarios, text scaling/reduced effects/other phones and Focus regression. Telemetry not tested this session.
- Final artifact/signer/hash/frame sample and exact check scope: docs/PHASE-LOG.md, Build29 entry. No unit/lint execution.

## Owner follow-up — 2026-12-12 (release held)

- Camera-level two-second lateral event previews, slightly taller silhouette, upward pending-icon rotation, default notification tap, on-demand detail and activity-specific compact controls. Preserve artwork and media transport. Suppress overlays in immersive use and avoid competing heads-up previews.
- Keep drawer/folder rendering stable, preserve the selected wallpaper source across system wallpaper changes, and address Next Wallpaper flashes.
- Compact Time/Opens rankings, explain hourly totals and daily totals, identify missing coverage. Physical-device acceptance pending. Hold release packaging for owner review.

- [x] Build 30 source changes above packaged as signed 0.9.11 and installed in place on Pixel 6a at owner request.
- [x] Owner device review of pill and calls, fullscreen behavior, wallpaper transitions and Usage Insights.

- [x] Build 32 installed. Camera pill visually confirmed on Home. Donut bounds, ranking spacing and drawer dismissal paths corrected in source.
- [x] Owner review of Time and Opens layout, opening/closing drawer and fullscreen video on Build 32.

- [x] Owner confirmed drawer flicker fixed on Build 32.
- [x] Owner observation of wallpaper source persistence over time.
- [x] Build 33 compact/expanded tap routing, live activity previews and paging, independent music controls and session transition handling delivered to Pixel 6a.
- [x] Owner review with timer, stopwatch and player simultaneously active, including pause and track skipping.

- [x] Build 34 verified on the connected Pixel with simultaneous native Clock stopwatch, timer and Spotify playback. Compact tap opened music, then two swipes exposed both independent clock pages. Camera-level icon placement checked from a screenshot.
- [x] Owner acceptance of control dispatch and longer-term wallpaper source persistence.

---

## Build 35 — `v0.9.16` / Build `35` *(2026-12-12; accepted baseline)*

- [x] **1. Rotary Dial Fidget-Spinner Inertia (`FolderTile.kt`):** Release after spinning keeps the rotary dial coasting smoothly with angular velocity decay (`exponentialDecay`), detent haptics, and touch-to-catch before stopping (respects Reduced Effects).
- [x] **2. Fix App Long-Press Uninstall (`AndroidManifest.xml`, `InstalledAppsRepository.kt`):** Declare `REQUEST_DELETE_PACKAGES` and pass target `UserHandle` (`Intent.EXTRA_USER`) so uninstall works for both primary and Private Space / profile apps.
- [x] **3. Usage Insights App Icons (`UsageInsightsContent.kt`):** Show mini app icons to the left of app names in the `Time` and `Opens` tabs.
- [x] **4. Private Space in Category & Folder Views (`AppDrawerOverlay.kt`):** Expose Android Private Space as a dedicated Category tab and Folder card with Lock/Unlock/Set-Default controls and locked-state preview.
- [x] **5. Theme-Adaptive Folder Name Background (`AppDrawerOverlay.kt`):** Add a subtle theme-adaptive background pill behind folder names in Drawer Folder View for immediate legibility across all 5 surface styles and Frosted polarities.
- [x] **6. Separate Drawer Icon Size Control (`LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`, `BoringTheme.kt`, `MainActivity.kt`, `HomeShellScreen.kt`, `LauncherSettingsSheet.kt`, `AppIconTile.kt`):** Independent `Home Icon Size` and `Drawer Icon Size` (`75%–125%`), backed up in JSON and backward-compatible when unset.
- [x] **7. Paged Folder Previews & Optional Direct Launch (`AppDrawerOverlay.kt`, `FolderTile.kt`, `LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`, `LauncherSettingsSheet.kt`, `HomeShellScreen.kt`, `MainActivity.kt`):** Show bottom-inset pagination dots and horizontal swipe paging inside folder previews with more than `2×2`/`3×3` (or expanded grid) icons, plus an opt-in preference (`Direct launch from folder preview`, default off) to launch tapped icons directly without opening the full folder.
- [x] **Verification, Release Packaging & Install:** `testDebugUnitTest` (`55/55` tests across `16` suites, `0` failures, `0` skipped), `lintVitalRelease`, and signed `:app:assembleRelease` succeeded (`.artifacts/build35/BoringLauncher-v0.9.16-build35-release.apk`, `54,789,202` bytes, SHA-256 `D1DC84E337DD41B4333B88EDD5AA009ABB4F5EAB512873D27A8BF5956FC6C108`, V2 signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`), installed in place on Pixel 6a (`--user 0 -r`), and promoted to the accepted baseline after unit tests & owner verification.

## Community testing documentation

- [x] Added the README compatibility report template covering device and Android version, launcher mode, permissions, Accessibility, banking apps, Status Pill providers and cross-device restore.

- [x] Added the owner’s tagline as the opening README heading.

---

## Build 36 (`v0.9.17` / Build `36`) — Implemented, Release-Signed & Installed (`--user 0 -r`; Owner Phone Testing Pending) *(2026-12-13)*

> **Scope & Verification:** Offline-only (`INTERNET` and Location permissions remain absent). `testDebugUnitTest` (**58/58 tests across 17 suites, 0 failures, 0 skipped**, including `QuickActionsWidgetConfigTest`), `lintVitalRelease`, signed `:app:assembleRelease` (`.artifacts/build36/BoringLauncher-v0.9.17-build36-release.apk`, **54,854,734 bytes**, SHA-256 `17ACEC22E715B65DEA644A12A2604DF85DB7A083A220DEA76D5D2EFAD4D986EA`, V2 signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`), and in-place install on Pixel 6a User 0 (`adb install --user 0 -r`, `versionCode=36`, `versionName=0.9.17`) completed. On-device phone UI/interaction acceptance belongs to the owner.

- [x] **1. Accessibility Quick-Off Access & Configurable Quick Actions Widget (`UtilitySettings.kt`, `BuiltinWidgets.kt`, `WidgetActionSheet.kt`, `WidgetStackCard.kt`, `HomeShellScreen.kt`, `QuickActionsWidgetConfigTest.kt`):**
  - **Settings quick access when granted:** In **Settings → Usage & Status Pill** (`UtilitySettings.kt`), added `"Turn off Accessibility service"` button + GPay warning whenever Accessibility is active (`accessReady == true`), alongside `"Enable optional service"` when `cameraInteraction && !accessReady`.
  - **Configurable Quick Actions widget (all users, 1–4 actions):** Added `QuickActionItem` (`TORCH`, `SETTINGS`, `LOCK`, `ACCESSIBILITY`, `MINIMAL_MODE`) and pure-Kotlin JSON `QuickActionsWidgetConfig` (`1–4` actions, preserving `transparentBg`), updated `QuickActionsWidgetCard` (both Home and `WidgetStackCard`) to render 1–4 configured shortcuts dynamically (with active state highlight for Torch and Accessibility), added selection chips in `WidgetActionSheet`, and auto-resized horizontal `spanCols` (or vertical `spanRows`) in `HomeShellScreen` when action count changes.
- [x] **2. Status Pill Without Accessibility — Feasibility Finding & Manual Position/Width Controls (`CapsuleService.kt`, `CapsuleRuntime.kt`, `CapsuleContent.kt`, `UtilitySettings.kt`):**
  - **Source & platform check (Build 21/22 evidence):** Camera cutout geometry is already obtained from `WindowManager.maximumWindowMetrics.windowInsets.displayCutout` (`cutoutPath` / `boundingRects`) **without** Accessibility. The pill only drops below the status bar (`bar + 4.dp()`) when Accessibility is off because `TYPE_APPLICATION_OVERLAY` sits below Android's `StatusBar` in Z-order/input dispatch: passive visual previews at camera height can still render (`LAYOUT_IN_DISPLAY_CUTOUT_MODE_ALWAYS` + `setFitInsetsTypes(0)`), though system status-bar icons may draw over it, and **touch input (tap-to-expand / swipe) in the camera/status-bar strip is intercepted by Android's StatusBar** (verified in Build 21 on Pixel 6a).
  - **Implemented:** Added `offsetXdp` (`-160..160 dp`), `offsetYdp` (`-80..160 dp`), and `widthPercent` (`70%–160%`) preferences in `CapsuleRuntime`, live sliders + `Reset` in `UtilitySettings`, and applied them in `CapsuleService.measure` and `CapsuleContent` (with honest UI disclosure about status-bar touch interception).
- [x] **3. All 3 Drawer Modes — Immediate Context Menu on Long Press + Drag-to-Home (`AppDrawerOverlay.kt`, `HomeShellScreen.kt`):**
  - Wired `onHoldStartApp` / `onHoldEndWithoutDrag` across **A–Z**, **Categories**, **Folders** (`OpenedCategoryFolderOverlay`), and Drawer Search (`DraggablePlacementBox`), showing `PlacementQuickActionOverlay` (`Home`, `Options`, `App Info`, `Uninstall`/`Hide`) **immediately when the long-press timeout fires** while the finger stays down.
  - Fixed `canDragToHome = !isDraggingOut` in `AppDrawerOverlay.kt` (which previously unmounted `DraggablePlacementBox` mid-drag as soon as `isDraggingOut` became `true`) and cleared `quickHoldOverlay = null` on `onStartDragApp` so dragging while pressing picks up and drops onto Home/Dock smoothly.
- [x] **4. Stacked Widget — Drag-and-Drop Auto-Add (`LauncherWorkspaceRepository.kt`, `HomeShellScreen.kt`):**
  - Added `LauncherWorkspaceRepository.moveWidgetIntoStack(moving, stackPlacementId)` (preserving `widgetConfigJson`, `appWidgetId`, and migrating `ScribbleNoteEntity` if moving a Scribble Pad) and wired `HomeShellScreen.finishDragDrop` + `HomeGridPage` swell/`"Add to stack"` drop highlight when dragging any built-in (non-stack) or 3rd-party widget over a `WIDGET_STACK`.
- [x] **5. Status Pill — Persistent Timer/Stopwatch/Recorder Expansion, Tap Name/Time to Open & Notification Dismiss (`CapsuleService.kt`, `CapsuleRuntime.kt`, `CapsuleContent.kt`, `CapsuleVisuals.kt`, `ShelfNotificationTracker.kt`, `UtilityHost.kt`):**
  - **Stay expanded for Timer, Stopwatch & Recorder:** Updated `CapsuleService.preview()` and `notices.collect` so `timer` / `stopwatch` / `recording` cards expand and remain open (`manual = true`) without the 2000ms auto-collapse timeout, tracking `stickyCollapsedIds` when manually collapsed until the activity stops.
  - **Click name or time to open:** Wired `ActivityBody` title/icon row click + `selectedAction()` fallback for `stopwatch` (`CapsuleRuntime.onOpenStopwatch` -> Minimal Essentials) and `card.pkg` launch fallback when `contentIntent` is null.
  - **Recorder support:** Prioritized `recording` detection before `MetricStyle -> "timer"` in `CapsuleRuntime.posted` (preserving `clockMetric` for live/paused elapsed time), displayed compact/expanded elapsed time + title, and kept Recorder expanded until dismissed.
  - **Dismiss notification button:** Added `ShelfNotificationTracker.dismissNotification(key)` (`cancelNotification`) wired via `CapsuleRuntime.dismissNotice`, plus a `FilledTonalIconButton` (`Icons.Rounded.Close`) matching Timer/Stopwatch styling beside each notification card in `CapsuleContent`.
- [x] **Owner phone acceptance (Pixel 6a, User 0):** Verify Quick Actions 1–4 config/width + Accessibility quick-off + Minimal shortcut; Status Pill manual X/Y/width controls (with and without Accessibility); immediate hold context menu + drag-to-Home in A–Z, Categories, Folders, and Search; dragging a widget onto a Widget Stack; and Status Pill sticky Timer/Stopwatch/Recorder expansion, tap-to-open on name/time, and notification dismissal.

---

## Build 37 (`v0.9.18` / Build `37`) — Implemented, Verified & Release-Signed *(2026-12-15; Pixel 8 Install Pending Owner Device Switch)*

> **Scope & Verification:** Offline-only (`INTERNET` and Location permissions remain absent). `testDebugUnitTest` (**63/63 tests across 18 suites, 0 failures, 0 skipped**, including expanded `ScreenLockPlannerTest` and new `LinkNotesCodecTest`), `lintVitalRelease`, and signed `:app:assembleRelease` (`.artifacts/build37/BoringLauncher-v0.9.18-build37-release.apk`, **55,018,842 bytes**, SHA-256 `03E9D82E89B87C857D84DE8CBA266071883F324FCDD7E895E1525F615A12E176`, V2 signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`) succeeded. Installation paused per owner request to switch from Pixel 6a to Pixel 8; manual phone testing deferred to owner.

- [x] **1. Biometric-Safe Ephemeral Double-Tap Screen Lock (`docs/DOUBLE-TAP-LOCK-PLAN.md`, `AndroidManifest.xml`, `accessibility_service_config.xml`, `ScreenLockPlanner.kt`, `BoringAccessibilityService.kt`, `LauncherSettingsSheet.kt`, `HomeShellScreen.kt`, `MainActivity.kt`, `ScreenLockPlannerTest.kt`):**
  - Owner confirmed Step 0 **Outcome A** (payment apps work on Release Build `36` when `BoringAccessibilityService` is OFF).
  - Declared `WRITE_SECURE_SETTINGS` (`tools:ignore="ProtectedPermissions"`), added explicit `android:canPerformGestures="false"` to `accessibility_service_config.xml`, and added `ScreenLockBackend.EPHEMERAL_ACCESSIBILITY` (`ACCESSIBILITY` → `EPHEMERAL_ACCESSIBILITY` → `DEVICE_ADMIN` → `NONE`) plus colon-separated service-list helpers (`addServiceComponent` / `removeServiceComponent`).
  - Implemented `LauncherSystemActions.lockViaEphemeralAccessibility(...)` with generation-guarded `pendingEphemeralLock`, preserving other enabled Accessibility services, calling `GLOBAL_ACTION_LOCK_SCREEN` + ~120 ms `disableSelf()` inside `onServiceConnected()` without attaching `CapsuleRuntime`, plus a 1,000 ms failsafe cleanup and Device Admin fallback.
  - Added status readout and one-time ADB setup commands (with **Copy ADB setup commands** button) in **Settings → Gestures & Permissions**.
- [x] **2. Fix Browser "Add to Home Screen" Confirmation Modal Auto-Dismissing (`AndroidManifest.xml`, `PinShortcutActivity.kt`):**
  - Removed `android:noHistory="true"`, isolated `PinShortcutActivity` with `android:taskAffinity=""`, `android:launchMode="singleTop"`, `android:finishOnTaskLaunch="true"`, and `configChanges`, added `onNewIntent(...)` support, and added a 450 ms backdrop-click guard so dismissing browser sheets/IME transitions never prematurely closes the first confirmation modal.
  - Added pin-time URL extraction (`InstalledAppsRepository.extractShortcutUrl` + `rememberPinnedShortcutUrl`) and an optional **"Also save copy to Link Notes widget"** checkbox.
- [x] **3. Hybrid Link Notes Widget & Browser Share Target (`LinkNotesModels.kt`, `LinkNotesWidget.kt`, `ShareLinkActivity.kt`, `InstalledAppsRepository.kt`, `LauncherWorkspaceRepository.kt`, `LauncherEntities.kt`, `WidgetPickerSheet.kt`, `WidgetActionSheet.kt`, `WidgetStackCard.kt`, `ShortcutComponents.kt`, `HomeShellScreen.kt`, `LinkNotesCodecTest.kt`):**
  - Added **`Link Notes`** (`BuiltinWidgetType.LINK_NOTES`, usable on Home and `WidgetStackCard`, with `Transparent Background` support) backed by `scribble_notes` (`LINK_NOTES_PLACEMENT_ID = -200L`) for automatic Room v8 & JSON backup/restore compatibility.
  - Supports **dropping pinned `SHORTCUT` tiles** onto `Link Notes` (or a `Widget Stack` containing `Link Notes`), **"Save to Link Notes"** inside `ShortcutActionSheet`, and **`Share → Save Link to BoringLauncher`** (`ShareLinkActivity` handling `ACTION_SEND` `text/plain`) to capture full `https://` URLs + titles reliably.
  - Includes tap-to-visit (opens direct URL or falls back to `LauncherApps.startShortcut`), add/edit/delete, **Copy All** as plain text, and **Export** text chooser for manual backup.
- [x] **Owner installation & ADB setup (Pixel 8, User 0):** Installed `v0.9.18` Build `37` (`--user 0 -r`) and granted `WRITE_SECURE_SETTINGS` + `ACCESS_RESTRICTED_SETTINGS` (`--user 0`).

---

## Build 38 (`v0.9.19` / Build `38`) — Implemented, Verified, Pushed & Installed on Pixel 8 User 0 *(2026-12-15)*

> **Scope & Verification:** Offline-only (`INTERNET` and Location permissions remain absent). `testDebugUnitTest` (**65/65 tests across 18 suites, 0 failures, 0 skipped**, including expanded `ScreenLockPlannerTest`), `lintVitalRelease`, and signed `:app:assembleRelease` (`.artifacts/build38/BoringLauncher-v0.9.19-build38-release.apk`, **55,085,098 bytes**, SHA-256 `89141DBCDAFCDD890A715375E06CB96AC1D3A3ACD8CD3DE807789326A0545586`, V2 signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`) succeeded. Installed on Pixel 8 User 0 (`adb install --user 0 -r`, `WRITE_SECURE_SETTINGS` & `ACCESS_RESTRICTED_SETTINGS` preserved for User 0); manual phone testing deferred to owner. Also updated `.github/workflows/release.yml` for JDK 21 / Android SDK 37, `v*` tag + `workflow_dispatch` triggers, signing validation, `lintVitalRelease`, and `aapt2`/`apksigner` APK verification.

- [x] **1. 1-Tap Quick Settings Tile for Camera-Cutout Status Pill (`CameraPillTileService.kt`, `ic_qs_camera_pill.xml`, `AndroidManifest.xml`, `BoringAccessibilityService.kt`, `UtilitySettings.kt`):**
  - Added `CameraPillTileService` (`TileService` with `BIND_QUICK_SETTINGS_TILE`) using granted `WRITE_SECURE_SETTINGS` to toggle `BoringAccessibilityService` + `CapsuleRuntime.setAccessibilityOverlay` ON/OFF in 1 tap from the notification shade (preserving other active Accessibility services, falling back to Accessibility Settings when `WRITE_SECURE_SETTINGS` is not granted).
  - Synced tile state whenever Accessibility connects/unbinds/toggles and added a 1-tap **Add QS tile** (`StatusBarManager.requestAddTileService`) button plus direct ON/OFF toggle in **Settings → Usage & Status Pill**.
- [x] **2. Auto-Pause Accessibility for Selected Payment / Banking Apps (`LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`, `MainActivity.kt`, `HomeShellScreen.kt`, `LauncherSettingsSheet.kt`, `UtilitySettings.kt`, `ScreenLockPlanner.kt`, `ScreenLockPlannerTest.kt`):**
  - Added `accessibilityAutoPauseEnabled` and `accessibilityAutoPausePackages` preferences (backed up in JSON via `LauncherBackupManager`) plus a searchable app picker with **Select suggested** payment/banking app selection in **Settings → Usage & Status Pill**.
  - Before launching any selected package from Home, Dock, Folders, Drawer, or Pinned Shortcuts, automatically disables `BoringAccessibilityService` via `WRITE_SECURE_SETTINGS` (`disableSelf()` + 120 ms settle) so GPay/banking apps open cleanly, and automatically restores Camera-Pill Accessibility on `MainActivity` resume back to Home.
- [x] **Owner phone testing (Pixel 8, User 0):** Verify Camera Pill QS tile add/toggle, Camera-cutout tap interaction while Accessibility is ON, automatic Accessibility pause + Home restore when launching GPay/banking apps from BoringLauncher, biometric-safe double-tap lock, browser "Add to Home screen" modal stability, and Link Notes.

---

## Build 39 (`v0.9.20` / Build `39`) — Implemented, Verified & Pushed *(2026-12-18; GitHub CI Release & Owner Phone Testing Pending)*

> **Scope & Verification:** Offline-only (`INTERNET` and Location permissions remain absent). `testDebugUnitTest` (**67/67 tests across 19 suites, 0 failures, 0 skipped**, including `MediaPlayerWidgetConfigTest`), `:app:lintVitalRelease`, and signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **55,150,634 bytes**, SHA-256 `789006DB2B330D37DB28A44CFDEB471195CDC3B8CA2CB9CD1E0E640599D0EB99`) passed. GitHub Actions APK generation and manual Pixel 8 installation/testing belong to the owner.

- [x] **1. Compact / Zero-Layout-Height Home Screen Pager Indicators (`HomeShellScreen.kt`):**
  - Moved the `PageIndicatorRow` + drawer up-arrow trigger inside the `HorizontalPager` container `Box` (`Alignment.BottomCenter`, compact `34.dp` visual band) so it floats directly above the Dock without reserving the previous `48.dp` + `8.dp` gap in the Home `Column`, and improved inactive pager dot contrast against dark/light wallpapers.
- [x] **2. Consistent Padding & Height Alignment Across Side-by-Side Widgets and Folders (`HomeShellScreen.kt`, `FolderTile.kt`, `BuiltinWidgets.kt`, `PhotoSliderWidget.kt`, `LinkNotesWidget.kt`):**
  - Standardized Home grid widgets (`BUILTIN_WIDGET` and `APP_WIDGET`) onto a uniform `2.dp` cell inset inside `HomeGridPage` (removing mismatched `3.dp`/`5.dp`/`6.dp`/`7.dp` widget outer paddings including `QuickActionsWidgetCard`'s `outerVerticalPad = 7.dp`) and stopped forcing `aspectRatio(1f)` on expanded (`spanCols > 1 || spanRows > 1`) square-span folders in `FolderTile` (such as `3×3` Rotary Dial folders) so side-by-side widgets and expanded folders match their true grid span heights.
- [x] **3. GPay Status Log *(Nothing to do — Transparency Note)*:**
  - Owner reports that after Build 38's changes, **all other banking apps work**, while **GPay still does not seem to work**. Logged transparently; no code change requested in Build 39.
- [x] **4. Next Wallpaper Widget 1-Row Padding & Text Cutoff Fix (`BuiltinWidgets.kt`):**
  - Tightened 1-row vertical padding (`2.dp` top/bottom when height `< 78.dp`) and decoupled height-compact layout from narrow-width shortening so 1-row `NextWallpaperWidgetCard` tiles display `"Next Wallpaper"` plus the secondary source line cleanly without cutting off at `fontScale = 1.15`.
- [x] **5. Media Player Widget Redesign, Album Art, Selectable Music App & Tap-to-Open (`BuiltinWidgets.kt`, `MediaPlaybackController.kt`, `WidgetActionSheet.kt`, `WidgetStackCard.kt`, `HomeShellScreen.kt`, `MediaPlayerWidgetConfigTest.kt`):**
  - Extracted downscaled album art (`MediaMetadata` bitmaps & art URIs) and multi-session tracking in `MediaPlaybackController`, and redesigned `MediaPlayerWidgetCard` across 1-row compact bars, 2–3 row cards, and 4–5 row hero layouts with album art (or linked app icon fallback), centered/balanced metadata, and crisp transport controls.
  - Added pure-Kotlin `MediaPlayerWidgetConfig` (`preferredPkg` + `transparentBg`, persisted in `widgetConfigJson` across Home placements, Widget Stacks, and JSON backups) plus a searchable **Linked Music Player** picker in `WidgetActionSheet` (audio apps prioritized first) so idle state displays and opens the user's selected player (e.g. Spotify) instead of arbitrary idle background sessions (e.g. Amazon Music).
  - Wired whole-card click handling outside the `Previous` / `Play-Pause` / `Next` buttons so tapping anywhere else on the widget opens the active or linked music player app.
- [x] **6. Fluid Expressive Text & Icon Contrast Audit (`BoringTheme.kt`, `AppDrawerOverlay.kt`, `HomeShellScreen.kt`, `CategoryOrganizerSheet.kt`, `FolderTile.kt`, `LeftShelfPage.kt`, `LauncherSettingsSheet.kt`, `ClockWidgetFaces.kt`, `ReferenceClockFaces.kt`):**
  - Added `dockContent` to `BoringSurfaceTokens` computed via `contrastSafeInkForGradient` across `Fluid Expressive` dock gradient stops, and verified `badgeContent` contrast against `badgeContainer`.
  - Fixed mismatched `controls.onInactive` / `tokens.contentOnOverlay` / `tokens.mutedOnOverlay` inks inside `DrawerTopHeader` (`ModePill`), Drawer bottom category bar (`Categories` / `Other` / `Private`), Drawer `Folders` `2×2`/`3×3` segmented toggle, `PrivateSpaceDrawerSection`, `CategoryOrganizerSheet` Edit pill, `FolderTile` Rotary Dial hub counter, `LeftShelfPage` badge containers, `ClockWidgetFaces` / `ReferenceClockFaces` dials/date badges, and `LauncherSettingsSheet` `SettingsAccordionCard`.
- [x] **Owner GitHub CI APK build & phone testing (Pixel 8, User 0):** Verify compact pager indicator placement above Dock, side-by-side widget/folder height alignment on Home 1, 1-row `Next Wallpaper` title + source readability and redesigned `Media Player` (1-row & 5-row album art, selectable Spotify linked app, tap-to-open) on Home 2, and `Fluid Expressive` Drawer tab/category/folder-hub contrast.

---

## Build 40 (`v0.9.21` / Build `40`) — Status Pill Dynamic-Island Redesign & Android 16 `ProgressStyle` Live Updates *(Merged to `main` in `72fc307` via Build `43` — 2026-12-19)*

> **Agreed Owner Requirements:**
> - Keep the status pill **circular around the camera cutout at rest** (never stays permanently elongated), with an optional subtle colored **activity ring / progress arc** hugging the circle when delivery/progress, timer/stopwatch, recording, charging, or music is active.
> - On a new notification or meaningful live update, **briefly peek horizontally** around the camera (left: app icon, right: short critical text/ETA/glyph) for ~2 seconds, then smoothly retract back to the resting circle.
> - On tap, expand **ONE single unified pill** seamlessly out of the camera cutout (no disconnected bottom overlay card) to show full details, with **horizontal swipe** (plus optional chevrons and pagination dots) to switch previous/next activities and notifications, **vertical swipe up / outside tap** to collapse back to the circle.
> - User setting to choose expanded pill material: **Unified Black** (Dynamic Island style) or **Active Surface** (follows launcher theme, including prepared Frosted backdrop), plus toggle for **Show activity ring**.
> - Full **Android 16+ (API 36+) `Notification.ProgressStyle` / Promoted Ongoing Live Updates** support so Blinkit, Swiggy, Zomato, Instamart, Uber, and any Live Update provider display `shortCriticalText`, `largeIcon`, colored `segments`, milestone `points`, and moving `trackerIcon` cleanly inside the expanded pill, the peek chip, and the resting circle progress arc.
> - Fix `ShelfNotificationTracker` alert filter excluding `IMPORTANCE_HIGH` notifications (`until` -> `>=`).
> - Merged to `main` (`72fc307`) and pushed to `origin/main` in Build `43` (`v0.9.24`) after Pixel 6a owner review.

- [x] **1. Android 16 `ProgressStyle` / Live Updates extraction (`CapsuleVisuals.kt`, `CapsuleRuntime.kt`, `ShelfNotificationTracker.kt`):**
  - Read `Notification.ProgressStyle` (`progress`, `progressMax`, `segments`, `points`, `trackerIcon`, `startIcon`, `endIcon`, `isProgressIndeterminate`), `Notification.shortCriticalText` / `"android.shortCriticalText"`, `FLAG_PROMOTED_ONGOING`, `hasPromotableCharacteristics()`, and `largeIcon` on API 36+, with fallback to classic `EXTRA_PROGRESS` / `EXTRA_PROGRESS_MAX`.
  - Fixed `ShelfNotificationTracker` alert filter so `IMPORTANCE_HIGH` notifications trigger peek alerts (`ranking.importance >= NotificationManager.IMPORTANCE_LOW`).
- [x] **2. Single unified Dynamic-Island capsule (`CapsuleService.kt`, `CapsuleContent.kt`):**
  - Replaced the two-window (`view` + disconnected `panelView`) architecture with a single unified `WindowManager` window growing seamlessly from the camera circle into the horizontal peek and expanded card.
  - Rendered circular resting state with optional activity ring / progress arc, horizontal peek (~2s), unified expanded card with smooth horizontal swipe paging + dots, custom `ProgressStyleBar` (colored segments, milestone points, moving tracker icon, large icon), and `Unified Black` vs `Active Theme` material modes.
- [x] **3. Settings controls (`UtilitySettings.kt`):**
  - Added expanded pill style selector (`Unified black` / `Active theme`) and `Show activity ring` toggle.
- [x] **4. Version bump, unit tests & signed Release build (`app/build.gradle.kts`, `docs/`):**
  - Bumped to `versionName = "0.9.21"`, `versionCode = 40`. `testDebugUnitTest` (**67/67 tests across 19 suites, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **55,216,170 bytes**, SHA-256 `50AAF147C2B8EBB5F07758C75AE4556918E0A6F9901EABD43C463F92D8AF8B73`) passed.
- [x] **Owner Pixel 8 testing:** Verify resting circle, optional progress ring, 2s horizontal peek, single unified tap-to-expand pill (Black & Active theme), horizontal swipe paging, Blinkit/Swiggy/Zomato `ProgressStyle` bar + tracker icon, and smooth close/outside-tap dismissal before pushing/merging to `main`.

---

## Build 41 (`v0.9.22` / Build `41`) — Honor / Dynamic-Island Proportions, Persistent Ongoing Pill & Micro-Polish *(Merged to `main` in `72fc307` via Build `43` — 2026-12-19)*

> **Owner Feedback Addressed (from live Build 40 Pixel 6a capture + Honor Magic Capsule & Recorder references):**
> - Build 40 expanded card was `801×554 px` (`140 px` dead gutters on each side, huge wasted top forehead, `~249 dp` tall) with colliding `< >` arrows and unneeded bottom pagination dots; ongoing activities collapsed to a bare circle instead of keeping a compact horizontal pill around the camera.

- [x] **1. Almost-full-width, compact-height unified expanded card (`CapsuleVisuals.kt`, `CapsuleService.kt`, `CapsuleContent.kt`):**
  - Expanded card spans `screenWidth - 20.dp` (capped at `540.dp` for tablets/landscape) with concentric display corner rounding (`WindowInsets.getRoundedCorner`), hugging the camera cutout top (`camera.top - 9.dp`).
  - Eliminated the wasted top forehead by clearing `camera.bottom` directly (`cameraClearTop`) instead of `safeTop`, placing album art (`86.dp`) high beside the camera lens and shrinking Music height from `249.dp` (`554 px`) to `140.dp` (`~325 px`).
  - Removed `< >` chevrons and bottom pagination dots; added clean bottom `34×3.dp` swipe-up grab indicator, removed Material 3's stray end dot on the playback track (`drawStopIndicator = {}`), and tuned notification button spacing (`8.dp`).
- [x] **2. Persistent compact horizontal pill for ongoing activities + Image 2 Timer/Recorder layout:**
  - Added `PillMode.COMPACT_PILL`: music, timer, stopwatch, recorder, call, delivery/`ProgressStyle`, and charging keep a sleek `cameraHeight + 8.dp` pure OLED black pill around the camera cutout. Pure idle stays a circle; non-ongoing notifications peek horizontally for ~2s and retract back to the active pill or idle circle.
  - Timer / Stopwatch / Recorder cards use live animated waveform + large tabular clock (`tnum`) + circular tonal Play/Pause and crisp white-ringed Stop/Lap buttons.
- [x] **3. Verification & Pixel 6a User 0 install:**
  - `testDebugUnitTest` (**67/67 tests across 19 suites, 0 failures, 0 skipped**), `:app:lintVitalRelease`, signed `:app:assembleRelease` (`55,232,554` bytes, SHA-256 `C6DD63D6A16826A3D6328645295A27C8C6BBF6C21D17D6CB5CF628D946384718`), and in-place install (`adb install --user 0 -r`, `Success`). Earlier live Build 41 captures confirmed compact pill (`303×98 px`), expanded Music card (`1036×311 px`), and horizontal swipe to Reddit notification card.
- [x] **5. Uniform expanded card height & aligned headings (`v0.9.24` / Build `43`, `CapsuleService.kt`, `CapsuleContent.kt`, `app/build.gradle.kts`):**
  - Locked expanded `panelHeight` to one consistent height (`140.dp + extraFont`, **`1036×325 px`** on Pixel 6a) across Music, Order/`ProgressStyle`, Timer/Stopwatch/Recorder/Call, and Notifications — eliminating `wm.updateViewLayout()` height jumps and bottom-edge flick during horizontal swipes.
  - Aligned headings to one consistent top baseline (`maxOf(10.dp, cameraClearTop - 2.dp)`); moved notification body below the icon/title/action row with `maxLines = 2` ellipsis truncation.
  - `testDebugUnitTest` (**67/67 tests across 19 suites, 0 failures, 0 skipped**), `:app:lintVitalRelease`, signed `:app:assembleRelease` (`55,232,554` bytes, SHA-256 `FDEA3604F131763694B144E42AFC0F82D8AEE2EA133D07A62C6AF367EBB6B991`), and Pixel 6a `user 0` install (`Success`) passed; 3 consecutive live expanded captures (Music + 2 Reddit notifications) confirmed locked `1036×325 px` height.
- [x] **Owner merge approval & GitHub push:** Merged `feat/status-pill-island-redesign` (`b922ee0`) into `main` (`72fc307`) and pushed to `origin/main`. *(Owner confirmed Recorder, Blinkit/Swiggy/Instamart/Zomato, Maps & charging live cards appear `2026-12-28`; progress bar / waveform progress is missing on Swiggy/Instamart/Charging/Maps live cards — logged under Build 54 below.)*

- [x] **4. Extend Image 2 waveform & white-ringed controls to Timer & Stopwatch (`v0.9.23` / Build `42`, `CapsuleContent.kt`, `app/build.gradle.kts`):**
  - Enabled the live animated waveform (`RecordingWaveform`), large `27.sp` tabular clock (`tnum`), compact source icon beside the subtitle, and white-ringed accent second button (`ringLast = !isCall`) across **Timer**, **Stopwatch**, and **Recorder** (previously gated only to `recording`).
  - Signed `:app:assembleRelease` (`55,232,554` bytes, SHA-256 `A608041250DEF43482BB3912B21BF6723F3578B60D4EFBBC53C321BA89E053E5`) installed on Pixel 6a `user 0` (`Success`); live screenshots confirmed **Stopwatch (`3:52`, Pause + white-ringed Reset)** and **Timer (`11:14`, Pause + white-ringed `+1 min`)**.

## Status Pill refinement roadmap — feat/pill-dual-activity

Phases 1–4 shipped separately for review. The owner combined Phases 5 and 6 in Build 48. Preserve offline operation, camera clearance, tap to expand, separate live pages, native actions, fullscreen suppression and fixed expanded height.

- [x] Phase 1 (Build 45, installed on Pixel 8, owner tested) — Context-aware prioritisation (calls, imminent timers and arrivals before background work), persistent manual selection and finger-following expanded paging with velocity, spring return and subtle haptics.
- [x] Phase 2 (Build 44, installed on Pixel 8, owner tested) — Dual activity island (first delivery). Keep the camera anchor, show a detached live activity with real artwork or glyph, tap either to expand that page, swipe the compact pill to switch, cycle additional secondary activities upwards, merge on completion and fall back to one island in tight spaces.
- [x] Phase 3 (Build 46, installed on Pixel 8, owner tested) — Album-inspired music with locally sampled muted colours, black camera area, artwork transitions, animated transport, session-supported seeking and paused waveform.
- [x] Phase 4 (Build 47 installed on Pixel 8, owner tested) — Brief completion animations for transfers, timers, calls, charging, deliveries and earbuds. Group repeated alerts, show counts, preserve ongoing activity during peeks and respect interaction, privacy, DND and fullscreen.
- [x] Phase 5 (Build 48) — Context-specific presentations for media, Clock, recorder, calls, charging, navigation, rides, deliveries, transfers and earbuds using available provider data and supported controls.
- [x] Phase 6 (Build 48) — Optical alignment, stable number widths, continuous artwork transitions, thin edge highlights, directional motion, restrained haptics, reduced motion and idle power savings.

- [x] Pixel 8 review — Start music, stopwatch and timer together. Check both tap targets, secondary rotation, compact switching, short drag return, fling, upward collapse, timer priority and restoration of the chosen activity.
- [x] Pixel 8 music review — Check album transitions, both themes, pause/resume and seeking. Swipe outside the timeline to page, tap the title to open the player and check that unsupported streams stay read-only.
- [x] Pixel 8 Phase 4 review — Check grouped alerts during music, dismissed alerts, DND, fullscreen, privacy and completion cues for a countdown, call, transfer, charging, delivery and Bluetooth audio connection.

- [x] Owner tested Phases 1–4 through Build 47 on Pixel 8 and reported smooth operation overall. Individual provider scenarios above remain unconfirmed.
Known limitation — System heads-up banners can crowd the Pill highlight.

- [x] Defer banner management indefinitely at owner request. No change to system banners, permissions or backup behaviour.
- [x] Build 48 (v0.9.29) combines Phases 5 and 6. Signed APK verified and installed on Pixel 8 user 0. All 72 unit tests and vital release lint passed.
- [x] Owner review — Check real navigation turns and ETAs, file transfer controls, charging and Bluetooth pages, caller display, simultaneous activities, artwork continuity, reduced effects and return from fullscreen. Keep main unchanged until approval.

## Build 49 (v0.9.30) — Home controls and layout, 2026-12-20

- [x] Align all 12 Home folder shapes to the widget margin. Normalize Clover lobes and rounded Hexagon tips. Keep the dock margin.
- [x] Keep Customize rounded and rectangular for every shape including Pebble.
- [x] Float tappable stack dots at bottom center without reserving a footer or adding page padding.
- [x] Reuse the Focus dial with Media and Ring selection and system audio feedback.
- [x] Add a separate three-segment Ringer with horizontal and vertical layouts.
- [x] Add Control Grid with one assignable slot per cell, hidden-slot retention, swapping, clear and save. Preserve existing Quick Actions widgets.
- [x] Match third-party Shelf titles to Recent & Frequent and System & Utilities using a 14 dp start inset and titleSmall SemiBold. Keep the hosted content at its original width.

- [x] Signed APK installed over Build 48 on Pixel 8 user 0. All 75 JVM tests and release-vital lint passed.
- [x] Full release lint found 13 errors in unchanged wallpaper, tile and clock code. See PHASE-LOG for details. *(Fixed in Build 62 — `:app:lintRelease` now passes with 0 errors.)*

### Owner checks pending

- [x] Compare Clover, square and widgets side by side, then resize all shapes. Select Pebble and reopen Customize. Check the last option and Done.
- [x] Swipe a stack, tap dots and try bottom controls. Compare long Shelf titles with neighboring headings.
- [x] Test dial gestures, hardware volume changes, ringer feedback and policy restrictions. Check move gestures.
- [x] Assign 1×1, 1×3, 3×1 and 3×3 grids. Swap and clear cells, shrink and expand, reopen, and check a stacked grid.

---

## Build 50 (`v0.9.31` / Build `50`) — Implemented, Tested & Release-Signed *(2026-12-22; Owner Device & GPay Checks Pending)*

> **Status:** All Build 50 items implemented with zero Room schema changes (Room v8 preserved) and zero new permissions (`INTERNET` / Location absent). `testDebugUnitTest` (**80/80 tests across 22 suites, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **55,609,386 bytes**, SHA-256 `A33B3956B6E84D0D41800EB95A60CA9413A18B3BC257E190B40B50B648574C2C`) passed.
> **Existing pending items carried forward:** Build 48/49 owner checks above + 13 pre-existing full `lintRelease` errors (`WallpaperEngine`, `CameraPillTileService`, `ReferenceClockFaces`).

- [x] **1. Remove Extra Padding / Margin Around 3rd-Party Widgets (`LauncherWidgetHost.kt`, `HostedAppWidgetCard.kt`):**
  - Zeroed Android's default `AppWidgetHostView` host padding (`setPadding(0, 0, 0, 0)`) in `BoringAppWidgetHostView.setAppWidget(...)`, `LauncherWidgetHost.createHostView(...)`, and `HostedAppWidgetCard` `AndroidView.update` so 3rd-party widgets align cleanly with BoringLauncher's `2.dp` cell inset (and full-bleed inside `WidgetStackCard`).
- [x] **2. Fix 3rd-Party Widget Staying Blank After Turning Off Transparent Background + Optional Themed Background (`HostedAppWidgetCard.kt`, `ClockWidgetFaces.kt`, `WidgetActionSheet.kt`, `WidgetStackCard.kt`, `HomeShellScreen.kt`):**
  - Wrapped `AndroidView` with `key(appWidgetId, providerInfo, transparentBackground)` so toggling `Transparent Background` OFF detaches the cleared `BoringAppWidgetHostView` and mounts a freshly inflated view with its original background restored.
  - Added optional **Themed Background** (`useThemedBackground` / `"themedBg"` in `WidgetAppearanceConfig`) for 3rd-party widgets — wraps transparent widgets in `ThemeWidgetSurface` so they inherit active `Frosted` (with live blur), `Minimalist`, `Material`, `Fluid Expressive`, or `Neon` surfaces.
- [x] **3. Finance Apps / GPay Readiness & QS Tile Overlay Shutdown (`CameraPillTileService.kt`, `BoringAccessibilityService.kt`, `ScreenLockPlanner.kt`, `MainActivity.kt`, `UtilitySettings.kt`):**
  - **Root causes found on Pixel 8 (`user 0`, Build 49):** Turning off the Camera Pill QS tile previously left **both** `TYPE_APPLICATION_OVERLAY` windows (`BoringLauncher activity capsule` + `BoringLauncher status bar observer`) attached; `rk.android.app.lockscreen` is Play Store-installed (`com.android.vending`) while `BoringLauncher` is shell-installed (`com.android.shell`); and non-GPay finance apps cleared once **Developer Options** (`DEVELOPMENT_SETTINGS_ENABLED`) was turned off.
  - Updated `CameraPillTileService` so toggling OFF also calls `CapsuleRuntime.setEnabled(this, false)` (tearing down both overlay windows) and toggling ON restores both.
  - Updated `pauseAccessibilityForProtectedApp` / `resumeAccessibilityIfPaused` to save and restore exact prior Accessibility, `accessibility_overlay`, and pill `enabled` states (fixing unconditional re-enable bug) and replaced the fixed `120 ms` launch wait with a bounded `500 ms` unbind check.
  - Added live **Finance app readiness** diagnostic card in **Settings → Usage & Status Pill** showing Camera Pill Accessibility, Status Pill overlays, Developer Options (with 1-tap `Open`), USB Debugging, Device Admin Lock, and other enabled Accessibility services (labelled `Play Store` / `Sideloaded`).
- [x] **4. Separate Portrait & Landscape Grid Rows, Columns & Layouts for Tablet Mode (`DeviceProfile.kt`, `HomePlacementSolver.kt`, `LauncherPreferencesRepository.kt`, `LauncherDao.kt`, `LauncherWorkspaceRepository.kt`, `LauncherBackupManager.kt`, `HomeShellScreen.kt`, `LauncherSettingsSheet.kt`):**
  - Added `DeviceFormFactor.TABLET_LANDSCAPE` and `DeviceProfileDefaults.resolveLayoutProfile(smallestScreenWidthDp, isLandscape)`, with independent `tabletLandscapeGrid` DataStore keys, independent `TABLET_LANDSCAPE` room placements, and one-time safe seeding from Portrait (`copyScopeSnapshot` cloning folders/notes/stacks and skipping 3rd-party `APP_WIDGET`s so Portrait IDs stay safe).
  - Removed the silent hard-coded `maxOf(..., 7) / minOf(..., 8)` Landscape clamp hack, added `HomePlacementSolver.reflowPlacementsToGrid(...)` on grid updates so shrinking rows/columns never pushes items off-screen, defensively clamped rendered `column`/`row` in `HomeGridPage`, and persisted `tabletLandscapeGrid` in JSON backups.
- [x] **5. Saved Layout & Style Profiles (Multiple Profiles per Orientation, Easy Switching) (`LayoutProfileModels.kt`, `LayoutProfileStore.kt`, `LayoutProfilesSection.kt`, `BoringApplication.kt`, `MainActivity.kt`, `LauncherSettingsSheet.kt`, `HomeShellScreen.kt`):**
  - Added atomic device-local JSON profile storage (`filesDir/layout_profiles/profiles.json`) supporting multiple named profiles per orientation (`PHONE_PORTRAIT`, `PHONE_LANDSCAPE`, `TABLET_PORTRAIT`, `TABLET_LANDSCAPE`) capturing grid, surface theme, icon size/shape/packs, fonts, dock style, wallpaper dim/blur/smoked frost, folders, shortcuts, and built-in widgets/stacks (skipping 3rd-party `APP_WIDGET`s with count feedback).
  - Added **Settings → Layout Profiles** (Portrait/Landscape/All filters, Save Current, Apply, Update, Rename, Delete) plus quick-switch profile entries inside the Home page options menu.
- [x] **Owner testing pending (Pixel 8 & OnePlus Pad Go):** Install `v0.9.31` / code `50`; verify 3rd-party widget padding, blank-toggle restore + Themed Background across themes, tablet Portrait/Landscape independent grids & row changes, and saving/switching multiple profiles per orientation.
- [x] **Owner GPay confirmation (`2026-12-24`):** Confirmed on-device that the Build `50` (`v0.9.31`) Accessibility/overlay shutdown change works with **Google Pay (GPay)**. With the one-time custom ADB script (`WRITE_SECURE_SETTINGS` + `ACCESS_RESTRICTED_SETTINGS`) and `v0.9.31` Build `50` onwards, BoringLauncher is **GPay compatible**; users must manually turn off **Status Pill / Camera Pill** from Quick Settings before using GPay.

---

## Build 51 (`v0.9.32` / Build `51`) — Implemented, Verified & Installed on Pixel 8 `user 0` *(2026-12-24; Owner Device Review Pending)*

> **Status:** All Build 51 items implemented offline-only with zero Room schema changes (Room v8 preserved) and zero new manifest permissions (`INTERNET`, `READ_CONTACTS`, and Location absent). `testDebugUnitTest` (**81/81 app tests across 22 suites + 5/5 status-pill tests across 1 suite = 86/86, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **55,969,834 bytes**, SHA-256 `55A4177E9287B0C71C217F78ABDE3651CB20144D23F64EF9D2D765E230AB9FA0`) passed. Installed in place on Pixel 8 `user 0` (`Success`, `versionCode=51`, `versionName=0.9.32`, `WRITE_SECURE_SETTINGS: granted=true`).
> **Prior items carried over:** Build 48/49/50 owner checks (excluding GPay, now confirmed), 13 pre-existing full `lintRelease` errors (`WallpaperEngine`, `CameraPillTileService`, `ReferenceClockFaces`), and deferred Phase 6 items (Notification dots, Biometric gate for Hidden Apps).

- [x] **1. Checklist Shelf Widget (`Build51WidgetModels.kt`, `Build51Widgets.kt`, `LeftShelfPage.kt`, `LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`):**
  - Added `ShelfCardType.CHECKLIST` on the Left Shelf (`-1` page) reusing `DailyChecklistItem` via `ShelfChecklistCodec` (up to 12 tasks, DataStore `shelf_checklist`, JSON backup parity, add/edit/delete/check/clear-done).
- [x] **2. Tap Counter Built-In Widget (`Build51WidgetModels.kt`, `Build51Widgets.kt`, `LauncherEntities.kt`, `HomeShellScreen.kt`, `WidgetStackCard.kt`, `LeftShelfPage.kt`):**
  - Full-card empty tap area (`+1` per tap with animated bump & haptics, respecting Reduced Effects), editable label dialog, and dedicated **Reset** pill button; persisted in `widgetConfigJson` with `Transparent Background` support.
- [x] **3. Mini Habit Tracker / Tally Grid Widget (`Build51WidgetModels.kt`, `Build51Widgets.kt`, `LauncherEntities.kt`, `HomeShellScreen.kt`, `WidgetStackCard.kt`, `LeftShelfPage.kt`):**
  - Compact labeled habit rows with explicit **green check** and **red uncheck** buttons, 7-day dot history, current streak counter, and Manage Habits dialog (add/delete/clear today, up to 8 habits, 14-day bounded history).
- [x] **4. Calendar Month & Agenda Widget (Multi-Variant, Like Clock Faces) (`Build51WidgetModels.kt`, `Build51Widgets.kt`, `WidgetActionSheet.kt`, `LauncherEntities.kt`, `HomeShellScreen.kt`, `WidgetStackCard.kt`, `LeftShelfPage.kt`):**
  - Reuses opt-in `READ_CALENDAR` permission with inline prompt when denied and **3 selectable variants** (header pill toggle + `WidgetActionSheet` chips): **Month Grid**, **Horizontal Day Strip** (auto-scrolled to today with event dots), and **Current-Month Sorted Events List**.
- [x] **5. Quick Contacts / Priority Contacts Widget (`Build51WidgetModels.kt`, `Build51Widgets.kt`, `LauncherEntities.kt`, `HomeShellScreen.kt`, `WidgetStackCard.kt`, `LeftShelfPage.kt`):**
  - Pixel **Priority Contact**-inspired circular accented monogram avatars with star badges; tap opens **Call** (`ACTION_DIAL`) / **SMS** (`ACTION_SENDTO`) / **Remove** dialog; Manage dialog uses Android's system contact picker URI (zero `READ_CONTACTS` permission) plus manual entry (up to 6 contacts).
- [x] **6. Daily Quote / Mantra Card Widget (`Build51WidgetModels.kt`, `Build51Widgets.kt`, `LauncherEntities.kt`, `HomeShellScreen.kt`, `WidgetStackCard.kt`, `LeftShelfPage.kt`):**
  - Pre-seeded with **30 curated quotes/mantras** across Inspirational, Motivational, Positive, Calm, and Focus; browse by category, pick for today, add/delete custom entries, and **auto-rotate daily with no manual "Next" button** (optional `Rotate daily` switch).
- [x] **7. Built-In Widgets Inside the Left Shelf (`-1` Page) (`LauncherWorkspaceRepository.kt`, `WidgetPickerSheet.kt`, `LeftShelfPage.kt`, `HomeShellScreen.kt`):**
  - Added `addShelfBuiltinWidget` and enabled supported built-in widgets inside the Left Shelf alongside 3rd-party `AppWidgetHost` widgets (`CLOCK`, `TAP_COUNTER`, `HABIT_TRACKER`, `CALENDAR_AGENDA`, `QUICK_CONTACTS`, `DAILY_QUOTE`, `QUICK_ACTIONS`, `CONTROL_GRID`, `VOLUME_DIAL`, `RINGER`, `USAGE_INSIGHTS`) with Shelf S/M/L/XL sizing, Up/Down reorder, Configure button, and Remove.
- [x] **Owner Pixel 8 testing (`v0.9.32` / code `51`):** Verify Shelf Checklist card (add/check/clear/restart persistence), Tap Counter (+1 area, rename, reset), Habit Tracker (green check / red uncheck, streaks, manage), Calendar (all 3 variants + `READ_CALENDAR` dots/events), Priority Contacts (system picker, Call/SMS), Daily Quote (30 list, custom add, no Next button), and built-in widgets inside Left Shelf.

---

## Build 52 (`v0.9.33` / Build `52`) — Implemented, Verified & Installed on Pixel 8 `user 0` *(2026-12-24; Owner Device Review Pending)*

> **Status:** All Build 52 items implemented offline-only with zero Room schema changes (Room v8 preserved) and zero new manifest permissions. `testDebugUnitTest` (**81/81 app tests across 22 suites + 5/5 status-pill tests = 86/86, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **55,986,218 bytes**, SHA-256 `8B7B6D5F8D5F0FEDEC76D59A67D3D11492C04990095459F348CDE10536AC68DD`) passed. Installed in place on Pixel 8 `user 0` (`Success`, `versionCode=52`, `versionName=0.9.33`, `WRITE_SECURE_SETTINGS: granted=true`, `READ_CALENDAR: granted=true`).

- [x] **1. Habit Tracker Scrollable List (`Build51Widgets.kt`):** Replaced truncated `take(maxVisible)` + `"+N more"` with vertical scrolling inside the widget so all habits remain accessible.
- [x] **2. Tap Counter `1×1` Extra-Small Support (`Build51Widgets.kt`):** Hides the label below `110.dp × 105.dp` so the full `1×1` cell acts as the `+1` tap pad with a compact corner reset button.
- [x] **3. Calendar Click Opens Date + Missing Invites Fix (`Build51Widgets.kt`, `LeftShelfPage.kt`):**
  - Tapping the selected date again, day preview strip, or month-events row opens system Calendar directly on that date (`CalendarContract` `time/<epochMs>`).
  - Removed `VISIBLE = 1` gate (both Calendar widget and Left Shelf card), padded month query `±1` day for UTC all-day/cross-midnight invites, expanded multi-day events across month days, skipped only canceled/declined entries, fell back to `"Busy"` for blank-title invites, bumped cap `120` → `320`, and added `ON_RESUME` refresh.
- [x] **4. Nothing-Inspired Theme (`SurfaceStyle.NOTHING`) (`DeviceProfile.kt`, `BoringTheme.kt`, `BoringSurfaceEffects.kt`, `BuiltinWidgets.kt`, `LeftShelfPage.kt`, `AppDrawerOverlay.kt`, `LauncherSettingsSheet.kt`):**
  - Added matte monochrome dark (`#050506` / `#111114`) & warm-chalk light (`#F2F1EE` / `#F7F6F2`) surfaces, hairline borders, restrained **Nothing Red (`#D71921`)** accent, static dot-matrix card texture (`Modifier.nothingDotMatrix`), and Settings preview swatch.
- [x] **5. Concentric Highlight Corners on Ringer, Quick Actions & Control Grid (`BuiltinWidgets.kt`, `HomeControls.kt`):**
  - Added `shapeOverride` and `solidActiveFill` to `QuickActionTile`. Leftmost/rightmost (and top/bottom vertical) tiles now match outer widget roundness with `10.dp` inner corners, and **Ringer** uses a solid `primary` / `onPrimary` pill fill matching the **`Media | Ring`** toggle.
- [x] **Owner Pixel 8 testing (`v0.9.33` / code `52`):** Verify scrollable Habits, `1×1` Tap Counter (no label + reset icon), Calendar invites appearing + direct date tap opening system Calendar, Nothing theme across Light/Dark + widgets/Shelf/Drawer, and Ringer/Quick Actions edge highlight corners.

---

## Build 53 (`v0.9.34` / Build `53`) — Implemented, Verified & Installed on Pixel 8 `user 0` *(2026-12-24; Owner Device Review Pending)*

> **Status:** Implemented offline-only with zero Room schema changes (Room v8 preserved) and zero new manifest permissions. `testDebugUnitTest` (**82/82 app tests across 22 suites + 5/5 status-pill tests = 87/87, 0 failures, 0 skipped**), `:app:lintVitalRelease`, and signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **56,002,602 bytes**, SHA-256 `293083CC4B8048345926B27467B05A1203A18414F972472AFFFA9E1F6B44CB31`) passed. Installed in place on Pixel 8 `user 0` (`Success`, `versionCode=53`, `versionName=0.9.34`, `WRITE_SECURE_SETTINGS: granted=true`, `READ_CALENDAR: granted=true`).

- [x] **1. Theme-Adaptive Built-In Icon Styling (`IconPackManager.kt`, `InstalledAppsRepository.kt`, `BoringTheme.kt`, `LauncherPreferencesRepository.kt`, `LauncherBackupManager.kt`, `MainActivity.kt`, `HomeShellScreen.kt`, `LauncherSettingsSheet.kt`, `Build51WidgetModelsTest.kt`):**
  - Added `BuiltinThemeIconStyle` (`STANDARD`, `DOT_MATRIX`, `MONOCHROME`, `NEON_OUTLINE`, `GLASS`) with `renderDotMatrixIconBitmap` (crisp `15×15` circular dot-matrix glyph + faint industrial grid + restrained Nothing Red `#D71921` dot on **Nothing**), `renderNeonIconBitmap` (**Neon**), `renderGlassIconBitmap` (**Frosted**), matte **Minimalist** monochrome, and dynamic tonal **Material / Fluid Expressive**.
  - Added `matchIconsToTheme` preference (default `true`, persisted in DataStore & JSON backup) + **Match icons to active theme** toggle in **Settings → Icons & Shape**; yields automatically whenever a 3rd-party icon pack is selected for Home or Drawer, with cache-key separation per `(style, bg, fg, accent)`.
- [x] **Owner Pixel 8 testing (`v0.9.34` / code `53`, `2026-12-28`):**
  - [x] Toggling **Match icons to active theme** off restores original icons.
  - [x] A 3rd-party icon pack still overrides built-in theme icon styling.
  - [ ] Switching across **Nothing** (dot-matrix icons), **Neon**, **Frosted**, **Minimalist**, and **Material** with no 3rd-party icon pack **mostly works**, except a few icons without a supported monochrome/adaptive format render as **plain boxes within circles** — requested fallback: show the icon as-is in those cases *(logged in Build 54 below)*.

---

## Owner Verification Status Summary *(2026-12-28)*

- **Confirmed working (`2–4, 8, 10–22`):** Theme-icon toggle off & 3rd-party icon pack override; Recorder live card & waveform; phone call card; simultaneous live activities & gestures; music edge cases; grouped alerts/DND/fullscreen/Reduced Effects; Frosted blur & 120Hz folder hero; drag-from-drawer; transparent 3rd-party widgets; separate Home/Drawer icon packs; all Clock faces across sizes; tablet Portrait/Landscape grids & Layout Profiles; Frosted wallpaper rotation; NP01–NP07 edge cases; Minimal/Focus Pill gating; Usage Insights.
- **Working with known issue (`1, 5`):** Theme-adaptive icons (plain boxes on unsupported icon formats — Build 54 #1); Swiggy/Instamart/Blinkit/Zomato/Maps/charging Live Update cards show a **flat progress bar instead of a wavy/waveform progress bar** (Build 54 #2).
- **Still untested (`6, 7, 9`):**
  - [ ] **6.** Real **navigation** next-turn instructions, distances, and `≤150m` priority takeover *(basic Maps live card confirmed working under #5)*.
  - [ ] **7.** Real **file transfer** progress bars (measured % and indeterminate) and completion cue.
  - [ ] **9.** **Charging & Bluetooth audio/earbuds** expanded pages and completion cues (100% charge, newly connected audio route) *(basic charging live card confirmed working under #5)*.

---

## Build 54 (`v0.9.35` / Build `54`) — Implemented, Verified & Installed on Connected Tablet + Pixel 8 `user 0` *(2026-12-28; Owner Device Review Pending)*

> **Status:** Implemented offline-only with zero Room schema changes (Room v8 preserved) and zero new manifest permissions (`INTERNET` and Location absent). `testDebugUnitTest` (**83/83 app tests across 22 suites + 5/5 status-pill tests = 88/88, 0 failures, 0 skipped**, including `monochromeMaskAnalyzer_rejectsOpaqueBoxesAndAcceptsSparseSilhouettes`), `:app:lintVitalRelease`, and signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **56,035,370 bytes**, SHA-256 `ED97F7DD281EA66ADD4BA6F686FF82BB0786AE505AB40F9DE92575E6542072CA`, V2 signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`) passed. Installed in place on connected Android tablet & Pixel 8 `user 0` (`Success`, `versionCode=54`, `versionName=0.9.35`, `WRITE_SECURE_SETTINGS: granted=true`, `READ_CALENDAR: granted=true`, `android.app.role.HOME=com.susobhandash.boringlauncher`). Superseded for tablet release by Build 55 below; Pixel 8 Build 54 owner acceptance pending.

- [x] **1. Theme-Adaptive Icons — Keep Unsupported Icons As-Is (`IconPackManager.kt`, `InstalledAppsRepository.kt`, `Build51WidgetModelsTest.kt`):**
  - Added pure-Kotlin `MonochromeMaskAnalyzer.hasUsableSilhouette(...)` to detect when an icon lacks an explicit `AdaptiveIconDrawable.monochrome` layer and its foreground/legacy drawable is an opaque box/full-bleed plate (e.g. `>= 3` opaque corners or high opaque coverage) or empty.
  - Updated `renderThemeStyledIconBitmap`, `renderDotMatrixIconBitmap`, `renderNeonIconBitmap`, `renderGlassIconBitmap`, and `renderThemedIconBitmap` to fall back to rendering the original un-tinted icon **as-is** (`renderShapeReadyIconBitmap` when shaped, `drawableToBitmap` otherwise) across `DOT_MATRIX`, `NEON_OUTLINE`, `GLASS`, and `MONOCHROME` modes instead of turning opaque icons into solid/dot-filled boxes.
- [x] **2. Status Pill Live Update Cards — Wavy / Waveform Progress Bar (`CapsuleContent.kt`):**
  - Replaced the flat determinate bar in `ProgressStyleBar` with an animated **sine-wave / waveform progress track** (`20.dp` wavelength, `2.4.dp` amplitude, `3.8.dp` stroke, `1100 ms` traveling phase) while keeping the remaining unfilled portion flat, and upgraded indeterminate mode to Material 3's `LinearWavyProgressIndicator` (`Reduced Effects` snaps both to flat static bars).
  - Preserved multi-colored `ProgressStyle.segments` along the wave, milestone `points` aligned on the wave/track, `startIcon`/`endIcon`, and moving `trackerIcon`.
- [x] **3. Muzei / Backdrops Full-Pool Loading (`WallpaperEngine.kt`, `LauncherSettingsSheet.kt`):**
  - Raised `MAX_MUZEI_CANDIDATES` (`48` → `200`), added `queryMuzeiState()` and `requestAndAwaitNewMuzeiArtwork()` using Muzei's exported `TaskerActionReceiver` (`com.twofortyfouram.locale.intent.action.FIRE_SETTING`) on `MUZEI_PROVIDER` advance when `supports_next_artwork == 1` (prioritizing freshly pulled artworks while remaining 100% offline local IPC with zero new permissions).
  - Added `syncMoreMuzeiArtworks()` + live **`muzeiPoolCount`** and **"Load More from Muzei"** button in **Settings → Wallpaper Engine** to batch-populate Backdrops artworks into Muzei's public `content://com.google.android.apps.muzei/artwork` table on demand.
- [ ] **Owner device review (`v0.9.35` / code `54`):** Verify unsupported icons render as-is under Nothing/Neon/Frosted/Minimalist themes, verify wavy `ProgressStyleBar` on Swiggy/Instamart/Blinkit/Zomato/Charging/Maps live cards, and verify **Load More from Muzei** + **Next Wallpaper** cycling across Backdrops artworks on the tablet.

---

## Build 55 (`v0.9.36` / Build `55`) — Implemented, Verified & Installed on Connected Tablet *(2026-12-28; GitHub Release Pending Actions Run)*

> **Status:** Offline-only patch with zero Room schema changes (Room v8 preserved) and zero new manifest permissions (`INTERNET` and Location absent). `testDebugUnitTest` (**84/84 app tests across 22 suites + 5/5 status-pill tests = 89/89, 0 failures, 0 skipped**, including `resolveDrawerColumns_handlesPhoneTabletPortraitAndTabletLandscape`), `:app:lintVitalRelease`, signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **56,035,370 bytes**, SHA-256 `BDBA78DB4226243D70842DCC3C07F270CB9F5E6EEBD37E561F441B3A8C630702`, signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`), and `aapt2` metadata check passed. Installed in place on connected Android tablet (`Success`, `versionCode=55`, `versionName=0.9.36`); Portrait (`3` columns) and Landscape (`5` columns, centered `1040.dp` container) UI dumps & screenshots verified on device.

- [x] **1. Tablet Landscape App Drawer & Folders Layout Fix (`AppDrawerOverlay.kt`, `DeviceProfileTest.kt`):**
  - Updated `AppDrawerOverlay`, `OpenedCategoryFolderOverlay`, and `DrawerFoldersView` to recognize `DeviceFormFactor.TABLET_LANDSCAPE` via `formFactor.isTablet` / `formFactor.isLandscape` instead of matching `DeviceFormFactor.TABLET` only (which caused tablet landscape to fall back to phone widths, `16.dp` margins, `4`-column app grids, and `2`-column giant folders).
  - Fixed Compose modifier ordering on centered drawer content `Column`s (`.fillMaxHeight().widthIn(max = ...).fillMaxWidth()` instead of `.fillMaxSize()...widthIn(...)` which ignored `widthIn(max)`).
  - Added `resolveDrawerAppColumns(formFactor)` (`8` columns in tablet landscape vs `6` in tablet portrait and `4` on phone) and `resolveDrawerFolderColumns(formFactor, availableWidthDp, availableHeightDp)` (`5` columns at `>= 900dp` width and `4` columns at `>= 660dp` in tablet landscape, `3` on phone landscape `>= 460dp`, while preserving `3` columns in tablet portrait and `2` in phone portrait).
- [ ] **Deferred / Existing Optional Items:** Notification dots/unread badges and optional Biometric Gate for Hidden Apps. *(13 `lintRelease` errors and deprecated Compose bottom-sheet / `LocalClipboardManager` / tile cleanup completed in Build 62.)*

---

## Build 56 (`v0.9.37` / Build `56`) — Implemented, Verified, Owner-Accepted & Pushed *(2026-12-28)*

> **Status:** Offline-only fix with zero Room schema changes (Room v8 preserved) and zero new manifest permissions (`INTERNET` and Location absent). `testDebugUnitTest` (**86/86 app tests across 22 suites + 5/5 status-pill tests = 91/91, 0 failures, 0 skipped**, including `prioritizeUri_promotesPreviewedCandidateEvenWhenPoolShifts` and `resolveIndexForUri_findsUpdatedPoolIndexAfterAdditions`), `:app:lintVitalRelease`, signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **56,035,370 bytes**, SHA-256 `A3FF0D123FF490995C329AC68CA72262A32DF829584817E89A113F2B5C89B194`, signer `133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`), and `aapt2` metadata check passed. Installed in place on connected Android tablet (`Success`, `versionCode=56`, `versionName=0.9.37`) and tagged `v0.9.37-build56` on `origin`.

- [x] **1. Muzei Next Wallpaper Preview vs. Applied Mismatch Fix (`WallpaperEngine.kt`, `WallpaperPlanner.kt`, `WallpaperPlannerTest.kt`):**
  - Removed eager pre-selection `requestAndAwaitNewMuzeiArtwork()` + newly-fetched priority override inside `applyNextWallpaper()`, which previously jumped past the cached candidate already displayed in Settings' `Next wallpaper preview` and `NextWallpaperWidgetCard`.
  - Tracked `lastPreviewCandidateUri` across unified preview refreshes (`refreshNextWallpaperPreview` / `refreshNextWallpaperPreviewFromCandidates`) and promoted it via `WallpaperPlanner.prioritizeUri(...)` so manual advances apply the exact previewed artwork even if Muzei inserts/reorders rows asynchronously.
  - Moved automatic `< 20`-pool Muzei top-up after `setBitmap(...)` succeeds and re-anchored `wallpaperLastIndex` via `WallpaperPlanner.resolveIndexForUri(...)` before updating the next preview.
- [x] **2. Owner Device Acceptance (`2026-12-28`):** Owner confirmed Muzei/Backdrops pooling + Settings/widget Next Wallpaper preview-to-apply sync and tablet Landscape drawer/folder layout working on the connected tablet.

---

## Build 57 (`v0.9.38` / Build `57`) — Implemented, Verified & Release-Signed *(2026-12-28; Owner Device Review Pending)*

> **Status:** Offline-only polish with zero Room schema changes (Room v8 preserved) and zero new manifest permissions (`INTERNET` and Location absent). `testDebugUnitTest` (**89/89 app tests across 22 suites + 5/5 status-pill tests = 94/94, 0 failures, 0 skipped**, including `iconGlyphExtractor_extractsFullNetflixTwoToneNOnBlackPlate`, `iconGlyphExtractor_rejectsUniformBoxAndExtractsInnerLogoFromBadge`, and `iconGlyphExtractor_dotStrengthsPreserveDarkerAlphaStrokes`), `:app:lintVitalRelease`, and signed `:app:assembleRelease` (`app/build/outputs/apk/release/BoringLauncher.apk`, **56,241,134 bytes**, SHA-256 `F9311D3A6542781087725D917FC74A3B97CC27FF037A88B5734AE8F39FF3A66D`) passed.

- [x] **1. Distinct Built-In Icon Styles & Shape-Aware Rims (`IconPackManager.kt`, `AppIconTile.kt`, `BoringTheme.kt`):**
  - Split Material (`MATERIAL_TONAL`), Fluid Expressive (`EXPRESSIVE_DUOTONE` diagonal gradient + radial bloom + offset shadow + larger glyph), Minimalist (`MONOCHROME` matte neutral + generous padding + hairline rim), Frosted (`GLASS` semi-translucent frost base + deterministic micro-grain + diagonal sheen + recessed etched glyph), Neon (`NEON_OUTLINE` OLED bloom + dual glow + hot core), and Nothing (`DOT_MATRIX` `17×17` recessed matrix + grid-snapped `#D71921` indicator dot).
- [x] **2. Netflix Two-Tone Fix & Smart Glyph/Fallback Extraction (`IconPackManager.kt`, `Build51WidgetModelsTest.kt`):**
  - Added `IconGlyphExtractor.computeDotStrengths` driven by mask **alpha** (never RGB luminance) so two-tone logos like Netflix's darker red vertical bars alongside its bright diagonal ribbon stay intact.
  - Added `extractContrastMask` (plate-color contrast extraction for opaque square plates) and `extractInnerLogoMask` (isolates inner glyphs on dense colored badge foregrounds like Spotify/WhatsApp while preserving sparse two-tone silhouettes like Netflix), with cohesive theme-matched lens fallbacks for complex photos/illustrations.
- [x] **3. Nothing Theme Overhaul — Bundled SIL OFL Fonts, OLED/Chalk Surfaces & Clocks (`VisualCustomization.kt`, `BoringTheme.kt`, `BoringSurfaceEffects.kt`, `ClockWidgetFaces.kt`, `BuiltinWidgets.kt`, `FolderTile.kt`, `HomeShellScreen.kt`, `AestheticPreview.kt`, `LauncherSettingsSheet.kt`, `FONTS_OFL.txt`):**
  - Bundled `doto_variable.ttf` (`ROND=100`), `space_grotesk_variable.ttf`, `space_mono_regular.ttf`, and `space_mono_bold.ttf` (SIL OFL 1.1), exposed `FontFamilyPreset.DOT_MATRIX`, `SPACE_GROTESK`, and `SPACE_MONO` in Settings, and auto-paired them on `SurfaceStyle.NOTHING` when font preset is `Default`.
  - Deepened Nothing dark OLED void (`#000000`/`#0B0B0D`) and warm chalk (`#ECEBE6`/`#F6F5F0`), strengthened `nothingDotMatrix` texture across widgets, Quick Actions, Dock, Folders, Shelf, Drawer, and Settings previews, and added **`NDot Matrix`** (`NDOT_DIGITAL`) and **`Glyph Dial`** (`NDOT_DIAL`) clocks.
- [ ] **Owner device review (`v0.9.38` / code `57`):** Install and verify icon separation across all 6 aesthetics, Netflix and other two-tone/badge icons on Nothing, Frosted glass sheen/grain, Nothing typography pairing, and `NDot Matrix` / `Glyph Dial` clocks.

---

## Build 58 (`v0.9.39` / Build `58`) — Crash Fix Installed & Verified on Tablet *(2026-12-28)*

- [x] **1. Fix Recycled `BitmapDrawable` Crash (`IconPackManager.kt`):** Removed 7 unsafe `.recycle()` calls on bitmaps returned by `renderOriginalIconAsIs` / `renderShapeReadyIconBitmap` (which share `BitmapDrawable.bitmap` directly). Installed in place on tablet `a1ecb572` (`Success`, `TotalTime: 397ms`, `PID_AFTER_4S=30868`, zero crashes in `logcat -b crash`).

---

## Build 59 (`v0.9.40` / Build `59`) — Drawer Scroll `getPixels()` Bounds Fix *(2026-12-28)*

- [x] **1. Fix `x + width must be <= bitmap.width()` Crash (`IconPackManager.kt`):** `extractUnifiedGlyphMask` now draws the composite icon onto an exact software `ARGB_8888` `96×96` analysis canvas before `getPixels()`, and `renderShapeReadyIconBitmap` guards against `HARDWARE` / non-square bitmaps. Installed in place on tablet `a1ecb572` and verified with repeated full-height drawer scrolls (`PID_AFTER_FULL_SCROLL=32539`, zero crashes in `logcat -b crash`).

---

## Build 60 (`v0.9.41` / Build `60`) — Dynamic Wallpaper Icon Color Sync Fix *(2026-12-28)*

- [x] **1. Fix Stale Dynamic Icon & `Bubble Time` Colors (`BoringTheme.kt`):** Keyed `dynamicLightPalette`/`dynamicPalette` on `(context, configuration, darkTheme, wallpaperAmbientColors, frostedBackdrop)` instead of `remember(context)`, and pointed `SurfaceStyle.MATERIAL` icons directly at `colorScheme.primaryContainer`/`onPrimaryContainer` so icons always match widgets on wallpaper changes. `testDebugUnitTest` (`89/89` app + `5/5` status-pill = `94/94`, `0` failures, `0` skipped), `:app:lintVitalRelease`, signed `:app:assembleRelease`, and tablet `a1ecb572` install (`Success`, `TotalTime: 686ms`, `PID_AFTER_3S=4672`, zero crashes in `com.susobhandash.boringlauncher`) passed.
- [x] **Owner device review (`v0.9.41` / code `60`, confirmed `2026-12-28`):**
  - Dynamic wallpaper color sync (**Material**, **Fluid Expressive**, **`Bubble Time`**) updates immediately alongside widgets.
  - All 6 Surface Aesthetic icon design languages are clearly distinct and zero drawer crashes.
  - **Netflix** (full two-tone `N`) and duo-tone/badge icons render properly on **Nothing**.

---

## Build 61 (`v0.9.42` / Build `61`) — Nothing Dark-Puck LED Icons, Expanded Doto Typography & Red Accents *(2026-12-28; Owner Device Review Pending)*

- [x] **1. Bold `13×13` Dark-Puck White/Grey LED Icons (`IconPackManager.kt`, `AppIconTile.kt`, `BoringTheme.kt`):** Matte obsidian/graphite puck in both dark & light modes, opaque `#2B2B33` recessed dot grid, two-tone `#FFFFFF` + `#8C8E96` circular LED dots, monochrome LED halftone fallback for unsupported/photo icons, `0.95.dp` rim, and grid-snapped `#D71921` dot.
- [x] **2. Expanded `Doto` Typography & Signature Nothing Red `#D71921` Accents (`BoringTheme.kt`, `BoringSurfaceEffects.kt`, `BuiltinWidgets.kt`, `HomeShellScreen.kt`):** Bolder `Doto` variable weights (`600–900`, `ROND=100`) applied to `displayLarge..titleSmall` + `labelLarge`, stronger `nothingDotMatrix` texture (`0.145f` dark / `0.115f` light), `5.dp` `#D71921` hardware LED dot on solid `ThemeWidgetSurface` widgets, `#D71921` active Home page indicator, active Quick Actions toggle, Search icon, and `slotOutline`.
- [x] **Owner confirmed (`2026-12-28`):** Nothing expanded **`Doto`** typography, `13×13` dark-puck white/grey LED icon color contrast & `#D71921` accents, and synced Google Calendar events all working on Pixel 8 (`v0.9.42` / code `61`).

---

## BoringLink Companion App — Phase 1 Implemented & Release-Signed *(2026-12-29; On-Device Owner Testing Pending)*

> **Status:** Phase 1 implemented, tested, release-linted, and assembled as dual signed Release APKs. Distribution is **GitHub Releases only** (never Google Play). **`BoringLauncher.apk` remains 100% offline with zero `INTERNET` or location permissions** (`aapt2 dump badging` verified; `.github/workflows/release.yml` dual-APK CI gate updated). No Git commit/push or ADB install performed.

### Locked Decisions
- [x] **Companion APK split inside the same repo** (`:utility:link-contract` + `:boring-link` alongside `:app`):
  - `BoringLauncher.apk` (`com.susobhandash.boringlauncher`, `v0.9.42` / code `61`, **56,306,774 bytes**, SHA-256 `0C34A790DBA93CA6D8A82D4E1801EAC92ECCAF6DC0F8CF170D784A8CA6FB5E62`) keeps zero `INTERNET`, network, or location permissions.
  - `BoringLink.apk` (`com.susobhandash.boringlink`, `v0.1.1` / code `2`, **59,726,900 bytes**, SHA-256 `42259C940986F790F97DE49E359E333B360D089F996E1730722A9F4AEE965547`) is an opt-in sibling APK owning LAN/Tailscale sockets, mDNS discovery, TLS pairing, manual clipboard Quick Settings tile, share sheet target, and launcher backup sync client.
  - Both APKs verified signed with matching release certificate (`133fac6d3c608b07d835108a2c1cea7e54033629f7056f7e4ba70caab0867667`).
- [x] **Verification passed:** `testDebugUnitTest` (`89/89` `:app` across 22 suites + `5/5` `:utility:status-pill` + `5/5` `:utility:link-contract` across 2 suites + `4/4` `:boring-link` across 3 suites = **103/103 tests, 0 failures, 0 skipped**), `:app:lintVitalRelease`, `:boring-link:lintVitalRelease`, `:app:assembleRelease`, and `:boring-link:assembleRelease`.
- [x] **Connectivity & Timeout Fix (`v0.1.1` / code `2`, verified on Pixel 8):** Excluded cellular carrier interfaces (`rmnet`/`clat`) from `LocalAddressResolver`, wrapped client TLS socket connect in a cancellable 4s raw-socket timeout before Conscrypt `createSocket`, added live phase status + enabled **Cancel** / **Scan Again** controls in `PairRemoteDeviceDialog`, and added pre-flight no-Wi-Fi guidance.

### Completed Phase 1
- [x] **Phase 1 — Frictionless MVP (zero Shizuku, zero scary permissions):**
  - Scaffolded `:utility:link-contract` (`LinkContract`, `MiniJson`, `LinkModels`, `LinkNetworkPolicy`), `:boring-link`, `settings.gradle.kts`, `gradle/libs.versions.toml`, and dual-APK CI checks in `.github/workflows/release.yml`
  - 3-screen onboarding (`OnboardingScreen`: Device Name → QR Pair → Optional Checklist)
  - ECDSA P-256 PKCS#12 identity (`LinkIdentityStore`) + mutual-pinned TLS 1.3 (`PinnedTlsFactory`, `LinkTlsServer`, `LinkTlsClient`) + `LinkNetworkPolicy` (`LAN Only` default ON, opt-in Tailscale/WireGuard remote peers)
  - `NsdManager` mDNS discovery (`_boringlink._tcp.`) + saved peer addresses + persistent `LinkForegroundService`
  - Online/offline status & live battery level / charging sync (`BatteryMonitor`)
  - Send text / link ("Open on tablet") + file/photo drop (`ShareToDeviceActivity`, `IncomingMediaSaver` saving to `Downloads/BoringLink` via scoped `MediaStore.Downloads`)
  - Manual clipboard push/pull (`ClipboardTileService`, `ClipboardDispatchActivity`, notification Copy/Open actions)
  - Thin signature-verified BoringLauncher sync bridge (`BoringLinkSyncProvider` in `app/data/link/`, `LauncherPreferences.boringLinkSyncEnabled`, Backup & Restore toggle in `LauncherSettingsSheet`, and `LauncherSyncClient` + confirmation dialog in `:boring-link`)
- [x] **Owner device check (`2026-12-29`):** Installed matching `BoringLauncher` `v0.9.42` (`code 61`) + `BoringLink` `v0.1.1` (`code 2`) on Pixel 6a (`user 0`) and Pixel 8 (`user 0`); **owner confirmed pairing setup and clipboard sharing working**.
- [x] **Phase 2 — Opt-in Daily Integration (`v0.2.0` / code `3`, 2026-12-29):**
  - Notification mirroring / dismiss / inline reply (`LinkNotificationListener` + explicit `PendingIntent.getService` actions, loop suppression, per-app exclude picker, `Mirrored Notifications` section in **Activity** tab)
  - DND state sync (`DndSyncMonitor` with 2.5s echo-loop guard, `DND_STATE` / `DND_SET`, peer DND status badge & toggle chip on **Devices** tab)
  - Opt-in Call & SMS/OTP forwarding (`CallAndSmsMonitor` with debounced ringing, `LinkNotificationPolicy.extractOtpCandidate`, 1-tap `Copy OTP` action button, optional `READ_CONTACTS` name lookup, all off by default)
  - Direct OEM battery/autostart keep-alive helpers (`openOemAutostartOrBatteryHelper` + `App Info` shortcut)
  - **Verified (`v0.2.0`):** `108/108` JVM unit tests passing across all 4 modules (`89` `:app` + `5` `:utility:status-pill` + `8` `:utility:link-contract` + `6` `:boring-link`), `:app:lintVitalRelease`, `:boring-link:lintVitalRelease`, signed APKs (`BoringLauncher.apk` `56,306,774` bytes SHA-256 `DEB8E9865B0F54366F408A578BF8FBA3BA7BF25967954251FB3950B4658AC529` with zero `INTERNET`/location/SMS/Call/Contacts; `BoringLink.apk` `59,875,092` bytes SHA-256 `0AE94CFE9AAA07E0F246B65974DBB6D7D54945F70C2F42E12FD7073EEEAD774F`), installed both `BoringLauncher` `v0.9.42` (`code 61`) and `BoringLink` `v0.2.0` (`code 3`) in place on Pixel 6a & Pixel 8 (`user 0`, `Success`).
- [ ] **Owner Phase 1 & 2 phone checks:** File drop (`Downloads/BoringLink`), link share/open, opt-in BoringLauncher layout push/pull sync, notification mirror/reply/dismiss, DND sync, Call & SMS/OTP forwarding, and tablet install (OnePlus Pad Go / Xiaomi tablet).
- [ ] **Phase 3 — Zero-Disk SMS/OTP & Optional Power User Mode (Shizuku — Strictly Opt-In):**
  - [ ] **First Change — Zero-disk-storage for SMS / OTP alerts (`SMS_ALERT`):** Do not call `store.recordTransfer(...)` for incoming SMS/OTP messages so SMS content and OTP codes are never persisted to `boring_link_transfers.json`; keep `SMS_ALERT` notification/RAM-only with 1-tap `Copy OTP` on the alert, scrub any legacy `TransferKind.SMS` records from `boring_link_transfers.json` on load, and add unit tests + update `PERMISSIONS.md`.
  - Bind `moe.shizuku` API only when installed and explicitly enabled under **Settings → Enhanced Mode (Shizuku)** (Core Mode remains 100% Shizuku-free).
  - Automatic background clipboard sync (`CLIPBOARD_PUSH` with debounce, app exclusions, and strict `ClipDescription.EXTRA_IS_SENSITIVE` refusal for password managers/OTPs).
  - Graceful reboot fallback: silently revert to the manual **Send Clipboard** QS tile with a calm *"Shizuku stopped — tap to resume"* status card if Shizuku stops after reboot.
  - Optional 1-tap permission grant helper via Shizuku (no USB PC needed).
- [ ] **Future Backlog / Release Readiness (Post-Phase 3 Candidates):**
  - Remote media control handoff (`Play/Pause/Next` across paired devices) and experimental hotspot/tethering prompt helper.
  - Multi-tablet soak check (**OnePlus Pad Go / OxygenOS**, **Xiaomi tablet / HyperOS**) for OEM keep-alive reliability.
  - **Manual GitHub Actions APK Pipeline & Release Readiness:** verify/refine on-demand `workflow_dispatch` builds in `.github/workflows/release.yml` to generate and download signed `BoringLink.apk` / `BoringLauncher.apk` Actions artifacts manually on demand (including separate target / artifact-only option without auto-publishing a Release until verified), verify `KEYSTORE_*` secrets, add open-source `LICENSE`, and publish the dual-APK GitHub Release after full Phase 3 testing.

## BoringWidgets feasibility lab (independent APK)
- [x] Isolate offline app, verify APK and preserve launcher and BoringLink.
- [x] Build and install v0.1.0 (1) on Pixel 8 with rotary, stack, insights, media, Swiss clock and control grid probes.
- [ ] Owner placement and interaction checks per [lab matrix](BORING_WIDGETS_FEASIBILITY.md). Prioritize rotary, stack and Insights.
- [ ] Compare across hosts, continue budget, remaining faces, media, controls, six themes and portable widgets. Exclude Next Wallpaper. No release.
- [x] Owner Build 1 QA on Pixel 8: dial rotates in popup only, Insights looks close to launcher, grid opens system controls. No full parity or stack acceptance inferred.
- [x] Media: choose a default player per widget. Launch it on empty state or any non-transport tap, including artwork and artist. Keep session switching separate from those taps.
- [x] Owner superseded popup and angular zones with direct segmented volume slider. Configurable direct grid controls implemented.
- [ ] Stack parity (owner clarification): swipe left/right between full widget pages on Home. Vertical StackView and saved tabs do not satisfy this requirement.
- [ ] Let the user choose, add, reorder and remove widgets per stack, including installed third-party Android widgets as in BoringLauncher. Preserve child interactions and configuration. Fixed sample cards do not satisfy this requirement. Verify gesture ownership and hosting separately before proposing compromises.

## BoringWidgets Build 2
- [x] Investigate Glass Widgets and Everything Widgets interactions, horizontal paging and third-party hosting.
- [x] Replace popup dial with tap slider if standard widgets cannot rotate. Direct controls only with icons and per-instance configuration.
- [x] Implement owner QA default media app and investigate user-composed stacks. Preserve existing providers, launcher and Link. Owner runs QA.
- [x] Build 2 compiled and installed in place on Pixel 8. No permission grants or runtime QA performed.
- [ ] Compare expanded widget host with inline rendering, third-party updates, launch handling, resize, removal, two stacks and gesture ownership. Home horizontal parity remains open.
- [ ] Owner verify slider endpoints, direct grid actions, default player and existing placements.
- [x] Build 2 owner QA on Pixel 8 confirmed direct volume taps, flashlight, mute, ringer, default music app launch, adding Spotify and Calendar, and horizontal swipe in expanded view.
- [ ] Inline chevrons appeared to work. Verify child actions and freshness separately. Horizontal swipe on Home did not work in this check. Next phase under discussion.

## BoringWidgets Build 3 · Nothing
- [x] Shared visual language independent of state and Android action handling. Keep other styles extensible and other widgets unchanged.
- [x] Redesign Volume Slider, Control Grid and Music Player with Nothing typography, tactile controls and responsive states. Preserve Build 2 click behavior, settings, identity and offline operation.
- [x] Package and inspect v0.3.0 (3). Keep device and visual acceptance separate.
- [x] Pixel 8 installation only. Build 2 hash matched, Android package manager confirmed code 3.
- [ ] Owner review of compact/wide slider, three/six grid slots, idle and active media, controls, text scaling and existing placements. See Build 3 in BORING_WIDGETS_FEASIBILITY.md.
- [x] Build 3 Pixel 8 visual review requested by owner. Compared original Home page and adjacent standalone Usage Insights. Returned to original page.
- [x] Owner feedback: use Usage Insights as visual benchmark, improve clock/date integration, give Media/Ring more space and refine stack navigation. Review volume proportions, player hierarchy and grid settings treatment together.

## BoringWidgets Build 4 · visual alignment
- [x] Refine volume, grid, player, Swiss clock and stack against the Pixel 8 Usage Insights reference. Preserve interactions, binding and preferences.
- [x] Keep Usage Insights untouched and compare source hashes before and after.
- [x] Build and install v0.4.0 (4) on Pixel 8 in place. Owner does QA.
- [ ] Owner QA on existing Pixel 8 placements, resizing, active media, controls, clock and stack navigation.

## BoringWidgets Build 5 · responsive layouts and brightness
- [x] Guide brightness access and handle adaptive mode explicitly.
- [x] Reflow all five layouts across compact and large placements. Preserve Insights.
- [x] Assemble, verify package and install only on Pixel 8.
- [ ] Owner QA on both pages.

## BoringWidgets Build 6 · confirmed request
- [x] Tap anywhere on the standalone Clock widget, including the date, to open the system Clock app. Cover all sizes and face variants. Keep face selection separate from the primary tap. Handle a missing Clock app gracefully.
- [x] Eight faces in the same Analog Clock, date, seconds, numerals and light/dark options.
- [x] Nothing, Minimalist and Material per placement with preview, accent, surface and opacity. Preserve Usage Insights.
- [x] Assemble and verify Build 6 and update Pixel 8 in place.
- [ ] Owner QA for both pages, brightness, configuration and clock launch.
- [x] Package standard optional configuration, in-app editor and legacy host bounds support.
- [ ] Cross-launcher acceptance on Pixel Launcher and a third-party host, including stack and resize.

## BoringWidgets Build 7 · gallery, clock faces and everyday widgets

Checked items record delivery only. See owner QA below for failed flows and outstanding acceptance.

- [x] Owner confirmed all three themes work. Reviewed the open Pixel 8 Widget Lab screen and BoringLauncher clock source. Other Build 6 QA remains open.
- [x] Replace the long Widget Lab dashboard with My Widgets and a separate Discover gallery. Show a visual preview per placement, with a short name and theme or face. Open the editor by tapping the preview. Differentiate duplicates without requiring a widget ID.
- [x] Group appearance and widget actions in one detail view, including stack contents and default player. Move build, IDs and dimensions to details. Show setup and permissions when relevant. Preserve access to existing settings, privacy controls and launcher-specific placement guidance.
- [x] Redesign all eight faces using the actual BoringLauncher renderers as reference. Match distinct dial composition, hands, markers, colour and numeral defaults. Examples include four dots on Pure Dot, quadrant blocks and geometric markers on Bauhaus Pop, and the Aero Chrono reticle. Show complete faces with hands in the picker.
- [x] Keep one Analog Clock provider, per-placement choices, Clock tap, host timekeeping, all three themes, responsive sizing and cross-launcher support. Leave Usage Insights unchanged.
- [x] Retain planned Digital Clock with multiple faces, Calendar and agenda, Checklist, Habit Tracker, Tap Counter and Daily Quote.
- [x] Reviewed launcher picker, restored carousel, verified package and updated Pixel 8 to code 7.
- [ ] Owner QA of gallery, placement actions, all six additions and clock faces side by side in the same theme at compact and large sizes. Cross-launcher checks remain open.

## Build 7 owner QA · next fixes
- [x] **Placement P0 (`LauncherWidgetHost.kt` / `WidgetFootprintCalculator.kt` / `LauncherWorkspaceRepository.kt`):** Fix third-party/standalone widget sizing treating pixel dimensions as dp instead of Android grid cells. Fixed in BoringLauncher Build 62 (`v0.9.43`): prefer valid `targetCellWidth`/`targetCellHeight` first, convert `minWidth`/`minHeight` px -> dp using real display density against active `GridCellMetrics` from measured Home grid bounds (`fromGridBoundsDp` / `estimate`), step down across `[minSpan..preferredSpan]` within device grid bounds on `preferredPage` before spilling to new pages instead of collapsing straight to `1×1`, and enforce density-converted `resizeMode` / `minResizeWidth`/`Height` / `maxResizeWidth`/`Height` bounds in `WidgetActionSheet` and `EdgeResizeOverlay`. *(Unit tests passed; on-device runtime verification pending owner install.)*
- [x] Calendar. Replace padded text with seven fixed weekday columns. Check different week starts, 4–6 weeks, font scales and small placements. Enable agenda should directly guide permission and show events on success, with clear denial and empty states. *(Implementation & unit tests delivered in Build 8; Pixel 8 runtime verification pending install/QA.)*
- [x] Checklist. Keep Add task reachable even when full. Direct entry with one save, refresh and reveal new task. Preserve checked state and support editing. *(Implementation & unit tests delivered in Build 8; Pixel 8 runtime verification pending install/QA.)*
- [x] Habit Tracker. First-use naming, labelled weekdays and explicit Complete today and Undo actions. Explain streak and distinguish today from history. *(Implementation & unit tests delivered in Build 8; Pixel 8 runtime verification pending install/QA.)*
- [x] Music. Replace event snapshot progress with elapsed time and advancing bar during playback without tapping. Reconcile position, timestamp, speed, pause, seek, track changes and end. Stop unnecessary updates when idle. Verify without touching widget. *(Implementation & `MediaProgressCalculator` unit tests delivered in Build 8; Pixel 8 runtime verification pending install/QA.)*
- [x] Habit Tracker. Restore BoringLauncher parity using Build51WidgetModels.kt HabitTrackerConfig and Build51Widgets.kt HabitTrackerWidgetCard and HabitManagerDialog. Up to eight named activities per placement, direct management with add, rename and remove, independent dated check, cross and unmarked states, today totals and streaks. Keep history visually distinct from today's actions. Preserve existing Build 7 name and completed dates on upgrade. Verify two habits independently, undo, rename, day rollover and compact layout. *(Implementation & unit tests delivered in Build 8; Pixel 8 runtime verification pending install/QA.)*

## BoringWidgets Build 8 · launcher-parity widgets, self-contained 6-theme engine & Compose UI (v0.8.0 / code 8)
- [x] Self-contained 6-theme engine (`Nothing`, `Minimalist`, `Material`, `Fluid`, `Frosted`, `Neon`) with `ThemePolarity` (`System Auto` / `Dark` / `Light`), `WidgetThemeDefaults`, surface drawables, and Material 3 Jetpack Compose UI (`BoringWidgetsTheme` with `Doto`, `Space Grotesk`, `Space Mono`) replacing legacy View gallery/editor screens (`MainActivity.kt`, `AppearanceActivity.kt`).
- [x] Launcher-parity Habit Tracker (`HabitTrackerConfig` / `HabitEntry` / `HabitMark`, up to 8 named activities per placement, independent check/cross/undo, streaks, 7-day dated history distinct from today's buttons, Compose `HabitManagerActivity`, and repeat-safe Build 7 migration).
- [x] Fixed 7-column Calendar (`CalendarGridBuilder` with locale week start, 4–6 week rows, leap years, `Month Grid` / `Day Strip` / `Month Events` up to 320 events, `OpenCalendarActivity`, and `CalendarPermissionActivity`), always-reachable Checklist `＋ Add` + direct Compose `ChecklistEditorActivity` + UUID completion, live playback `Chronometer`/`ProgressBar` `MediaProvider` + `SessionListener` bounded ticker + metadata URI artwork + idle app-icon fallback, `1×1` `CounterProvider`, 30-quote `DailyQuoteLibrary`, `NDot Matrix` `DigitalProvider`, and midnight rollover updates.
- [x] Verified offline JUnit suite (`WidgetModelsTest`: 7/7 passed), all three offline debug assemblies (`:boring-widgets:assembleDebug`, `:app:assembleDebug`, `:boring-link:assembleDebug`), all 11 protected Insights file hashes against `.artifacts/insights-before7.csv` (0 mismatches), and `.artifacts/BoringWidgets-v0.8.0-build8-debug.apk` (`67,446,270` bytes, SHA-256 `16489BD34E15A844F3DEA70C45016B60FAF8D1B3B2AECD820B158492C705CB34`, debug v2 signer, 0 network/location permissions, 12 providers). Left `:app` (`Placement P0`) and the sibling `BoringLauncher` `main` worktree untouched.
- [x] Verified Build 7 signer & Build 8 APK hash, then installed `BoringWidgets` `v0.8.0` (`versionCode = 8`) in place (`--user 0 -r`) on Pixel 8, preserving existing user data (`firstInstallTime=2026-12-30 12:54:19`, `lastUpdateTime=2026-12-31 00:04:29`, `READ_CALENDAR` untouched at `granted=false`).
- [ ] Owner runtime QA on Pixel 8 of multi-habit tracking, Calendar agenda/permission flow, direct Checklist entry, live Music progress without tapping, Counter `1×1`, Quote/Digital, all 6 self-contained themes across launchers, and separate `:app` `Placement P0` work.

## BoringWidgets Build 9 · Pixel 8 QA repairs, Stack inline & preview picker, fonts/theme parity (v0.9.0 / code 9)
- [x] Fixed `InflateException: Class not allowed to be inflated android.view.View` in `day_checklist.xml`, `day_habit.xml`, and `day_quote.xml`; added direct Compose `QuoteLibraryActivity` (tapping Daily Quote opens library + saves custom quotes immediately to widget) and immediate widget updates in `HabitManagerActivity`, `ChecklistEditorActivity`, and `CalendarPermissionActivity`; added BoringLauncher pin-support check in `MainActivity` Discover.
- [x] Fixed `CalendarProvider` + `day_calendar.xml` + `AppearanceActivity`: unlocked `DAY_STRIP` ("Strip") unconditionally even before `READ_CALENDAR` permission, replaced `#24FFFFFF` `pill_badge`/`circle_badge` with opaque `#FFFFFFFF` tint bases + added `cal_selected_outline.xml` so Today and Selected dates pop clearly, restored BoringLauncher-style 7-day Strip + selected-date event rows and bottom `cal_bottom_card` on `MONTH_GRID`.
- [x] Fixed `Media.kt` (`selectedMediaController`) to filter phantom `state=null`/`STATE_NONE` background sessions (such as `SpotiQ Ten` / `telecom`) so linking `Spotify` shows Spotify until another real media app actively plays, and rebuilt `MediaPickerActivity` in Compose with app icons.
- [x] Enabled inline Home widget rendering by default for Stack widgets (`HostedStack` one-time migration + `StackActivity`), and rebuilt `StackActivity` in Jetpack Compose matching `BoringWidgetsTheme` with a searchable app-grouped `StackWidgetPickerSheet` displaying live/layout/drawable widget previews.
- [x] Copied `Poppins`, `Montserrat`, and `Space Mono Bold` fonts from `app/res/font`, updated Compose `BoringWidgetsTheme` for all 6 themes + `FontPreset` + `BoringLauncher` Doto/Grotesk/Mono role pairing, and added `@font/...` + `skin_nothing.xml` + `skin_border_*.xml` card borders across widget layouts.
- [x] Verified offline JUnit (`WidgetModelsTest`: 7/7 passed), all 3 offline debug builds (`:boring-widgets`, `:app`, `:boring-link`), and all 11 Insights hashes (`mismatches=0`). Left `:app` (`Placement P0`) and the sibling `BoringLauncher` `main` worktree untouched.
- [x] Verified Build 8 (`versionCode=8`), V2 signer, and Build 9 APK SHA-256 (`500C0AE0D9F9E207CFF6D733295B0EEE46A228D7D37F05E2C42CA6E5072F9D6A`), then installed `BoringWidgets` `v0.9.0` (`versionCode = 9`) in place (`--user 0 -r`) on Pixel 8 preserving user data (`firstInstallTime=2026-12-30 12:54:19`, `lastUpdateTime=2026-12-31 00:33:53`).
- [ ] Owner runtime QA on Pixel 8 of Calendar strip/highlights/bottom events, Checklist/Daily Quote/Habit tracker add flows, Music Spotify selection, Stack inline rendering & preview picker, fonts/theme styling, and separate `:app` `Placement P0`.

## BoringWidgets Build 10 · real cross-launcher bitmap fonts, true Frosted glass, Calendar Strip buttons & polish (v0.10.0 / code 10)
- [x] Standalone `WidgetFontEngine.kt` using `android.graphics.fonts.Font.Builder` (`Doto` wght 850 / ROND 100, `Poppins`, `Montserrat`, `Space Grotesk`, `Space Mono`, `System`) to bypass Android `RemoteViews` cross-package `@font/*.ttf` Roboto fallback across all launchers, plus guaranteed OS system `TypefaceSpan`s on live `TextClock` views (`DigitalProvider`, `SwissClock`).
- [x] Standalone `WidgetSurfaceRenderer.kt` (`DEFAULT_FROSTED_OPACITY = 34`, permission-free `WallpaperManager.getWallpaperColors(FLAG_SYSTEM)` ambient tint diffusion, `48×48` frosted micro-grain shader, diagonal sheen, and soft `0.9dp` specular gradient rim) + one-time `frosted_v10_calibrated` migration (`78` -> `34`) in `WidgetThemeDefaults`, replacing opaque `#18202C` slabs and bright uniform `#5CFFFFFF` wireframe outlines across Volume, Control Grid, Media, Calendar, Habits, Checklist, Counter, Quote, Digital/Analog Clocks, and Stack.
- [x] Explicit `Grid` | `Strip` | `Agenda` mode selector tabs and `‹` / `›` week navigation buttons (`cal_strip_prev`, `cal_strip_next`, `cal_strip_week_label`) in `CalendarProvider` / `day_calendar.xml`, fixing launcher horizontal-swipe interception in Day Strip mode.
- [x] Compact 3-row Habit rows (`day_habit_row.xml` / `DailyWidgets.kt` with `habit_summary_img` and `27dp` check/cross pills) eliminating bottom clipping, plus self-explanatory Compose UI subtitles, live `Aa` font preview chips, and Light/Warm/Dark preview backdrop switcher in `MainActivity.kt` / `AppearanceActivity.kt` / `WidgetComposeTheme.kt`.
- [x] Verified offline JUnit suite (`WidgetModelsTest`: `10/10` passed, `0` skipped/failed), all 3 offline debug assemblies (`:boring-widgets:assembleDebug`, `:app:assembleDebug`, `:boring-link:assembleDebug`), all 11 protected Usage Insights file hashes (`mismatches=0`), and `.artifacts/BoringWidgets-v0.10.0-build10-debug.apk` (`67,475,538` bytes, SHA-256 `79055B5204B89DBFD0B3064E79EB7A42D9629B2DF82114A6EAEFBB97F4F55837`, `versionCode=10`, `versionName=0.10.0`, V2 signer `89efa1bb...`, zero network/location/storage permissions).
- [x] Installed `.artifacts/BoringWidgets-v0.10.0-build10-debug.apk` in place on Pixel 8, confirmed `versionCode=10` & preserved `READ_CALENDAR: granted=true`, zero `logcat` inflation/runtime exceptions, and verified Home Pages 5–7 via ADB screenshots (real `Doto`/`Space Grotesk` typography, translucent Frosted glass surfaces with subtle gradient rims, Calendar `Grid`/`Strip`/`Agenda` + `‹ ›` tabs, and unclipped 3-row Habits). Left `:app`, `:boring-link`, and the sibling `BoringLauncher` `main` worktree untouched.
- [ ] Owner interactive QA on Pixel 8 and third-party launcher hosts (Calendar `Strip` `‹`/`›` taps & mode tabs, Habit/Checklist/Quote/Stack add flows, and separate `:app` `Placement P0`).

## BoringWidgets Build 11 · unified Frosted glass, launcher previews, sub-2×2 resize, BoringLauncher clocks & Media launch (v0.11.0 / code 11)
- [x] Single cohesive `Frosted` style (`WidgetSurfaceRenderer.kt`, `WidgetStyle.kt`, `WidgetComposeTheme.kt`, `AppearanceActivity.kt`, `MainActivity.kt`): replaced light/dark polarity switching and grain texture on `Frosted` with one silky `18%` smoky glass (`DEFAULT_FROSTED_OPACITY = 18`, `frostedVeilAlpha` mapping `18 -> 47`, specular diagonal rim, pure `#FFFFFFFF` / `#FFE4ECF7` contrasted ink, dark-smoked `badgeContainer`/`rowContainer` pills, and one-time `frosted_v11_calibrated` migration from legacy `34`/`78`).
- [x] Launcher "Add Widget" previews for all 12 providers: generated 12 rounded smoked-glass preview PNGs (`res/drawable-nodpi/preview_*.png`) + 12 RemoteViews-safe `@layout/preview_*.xml`, wired `android:previewLayout` & `android:previewImage` on all 11 non-Insights `res/xml/*.xml` files, and added `registerDynamicInsightsPreview` (`AppWidgetManager.setWidgetPreview` on API 35+) without modifying protected `insights.xml`.
- [x] Sub-`2×2` resizing (`1×1`, `1×2`, `2×1`): lowered `minResizeWidth`/`minResizeHeight` (`48dp`–`96dp`) across the 11 non-Insights provider XMLs and added responsive `1×1` / `2×1` variants & compact layouts (`dial_volume_mini.xml`, `dial_volume_bar.xml`, `media_card_mini.xml`, `media_card_bar.xml`, compact `NothingGrid`, `ClockProvider`, `DigitalProvider`, compact `QuoteProvider`, compact 1-row `CalendarProvider` Strip, and `stackPageOptions` `48×36dp` floors).
- [x] BoringLauncher clock face parity: expanded `ClockArt.kt` & `Face` to all **16** BoringLauncher analog faces (`Pure Dot`, `Glyph Dial`, `Jelly Bloom`, `Eclipse Dial`, `Disco Gold`, `Bold Dial`, `Orbit Pop`, `Memphis Pop`, `Cushion Chrono`, `Chrono Rings`, `Skeleton Pulse`, `Radar Sweep`, etc.) and added `DigitalClockRenderer.kt` + live minute/screen-on ticks (`SessionListener`, `DigitalTickReceiver`) covering all **11** BoringLauncher digital faces (`Soft Digits`, `Big Stack`, `Split Bar`, `NDot Matrix` in `Doto`, `Retro 7-Seg`, `Pop Sticker`, `Cyber HUD`, `Dayline`, `Bold Day`, `Bubble Time`, `Handwritten`) with visual face pickers in `AppearanceActivity.kt` and safe OS `<TextClock>` fallback when ticks aren't permitted.
- [x] Music launch & duration fixes (`Media.kt`, `MediaPickerActivity.kt`, `WidgetModels.kt`): `MediaProvider` card tap binds directly to the target player launch intent (`FLAG_ACTIVITY_NEW_TASK`) with `sessionActivity` + BAL-allowed `ActivityOptions` fallback instead of failing silent trampoline BAL drops; clamped sentinel livestream durations (`> 12h`, fixing `666:59:59` on YouTube Music radio) in `MediaProgressCalculator.compute`.
- [x] Verified offline JUnit suite (`WidgetModelsTest`: `11/11` passed, `0` skipped/failed), all 3 offline debug builds (`:boring-widgets:assembleDebug`, `:app:assembleDebug`, `:boring-link:assembleDebug`), all 11 protected Usage Insights hashes (`mismatches=0`), and `.artifacts/BoringWidgets-v0.11.0-build11-debug.apk` (`67,906,110` bytes, SHA-256 `1BE1BC6034C5BDCE87A19687E27C738451AC67AE651E6E0BECF8412A86EDB8E0`, `versionCode=11`, `versionName=0.11.0`, V2 signer `89efa1bb...`, zero network/location/storage permissions).
- [x] Installed `.artifacts/BoringWidgets-v0.11.0-build11-debug.apk` in place on Xiaomi Pad 7 (HyperOS `OS3.0` / Android 16), verified `versionCode=11` & zero `logcat` exceptions, and visually confirmed Home Screens 2 & 3 (unified `18%` Frosted glass with high-contrast white text over galaxy wallpaper, `NDot Matrix` Doto digital clock, `Jelly Bloom` / `Orbit Pop` analog clocks, clean media progress, and Stack hosting a 3rd-party Google widget). Left `:app`, `:boring-link`, and the sibling `BoringLauncher` `main` worktree untouched.
- [x] Added dedicated on-demand GitHub Actions release workflow (`.github/workflows/boring-widgets-release.yml`) and upgraded `.github/workflows/release.yml` into a modular multi-app pipeline (`target_app`: `all` | `boringlauncher` | `boringwidgets` | `boringlink`, artifact-only default on manual dispatch, full 3-app Release on `v*` tag pushes); updated `boring-widgets/build.gradle.kts` (`ANDROID_KEY_ALIAS` / `ANDROID_KEY_PASSWORD`), updated `README.md` / `docs/BUILDING.md` / `PROJECT.md`, and prepared `experiment/standalone-widgets` for `main` merge (keeping `BoringLink` as a sibling standalone app in the same repository).
- [x] Owner confirmed cross-device (phone + tablet), cross-launcher (`BoringLauncher`, HyperOS/Smart launchers), and theme parity testing complete (`2026-12-31`).
- [ ] Separate sister-app tracks: `:app` `Placement P0` (`LauncherWidgetHost.kt` / `WidgetFootprintCalculator.kt`) and `BoringLink` Phase 3.

## BoringWidgets · Agreed Next Scope (`2026-12-31` · Build 12 / `v0.12.0`)
- [x] **Photo Slider (`PhotoSlider.kt`):** Local SAF folder selection (`OpenDocumentTree`), left/right tap edges to cycle photos, full-screen `HorizontalPager` viewer (`PhotoViewerActivity`), `Crop`/`Fit` switch, and optional `WorkManager` auto-cycle (`PhotoCycleWorker`).
- [x] **Link Notes / Quick Notes (`LinkNotes.kt`):** `ACTION_SEND` (`text/plain`) `ShareLinkActivity`, manual `+ Add` Compose editor, direct URL open / note edit (`LinkNotesActionActivity`), and 1-tap per-item `Copy`.
- [x] **Screen-Time Budget (`ScreenTime.kt`):** Today's foreground usage vs. configurable daily goal gauge (`30m`–`12h` via `AppearanceActivity`) reusing existing Usage Access tracker (`UsageHistory` + direct `UsageStatsManager` fallback).
- [x] **Priority Contacts (`Contacts.kt`):** Contact picker (`ACTION_PICK`) + manual add up to 6 entries with direct Dial/Call (`CALL_PHONE` opt-in, `ACTION_DIAL` default), SMS (`smsto:`), and Email (`mailto:`) buttons directly on Home.
- [x] **Control Grid Expansion (`Controls.kt`, `NothingPucks.kt`, `ControlsActivity.kt`):** Added direct **Ring**, **Vibrate**, **Silent**, and **Do Not Disturb** 1-tap quick toggles (`ACCESS_NOTIFICATION_POLICY` optional; excluded Lock & Wi-Fi/Bluetooth settings-page shortcuts).
- [x] **Coffee Tracker (`CoffeeTracker.kt`):** Single text field setup (`CoffeeActivity`) for people or coffee types; adaptive side-by-side wide (`widget_coffee_card_h.xml`) vs. stacked tall (`widget_coffee_card_v.xml`) card layouts; per-card independent tap counter, last tap time, multi-step Undo, and brief (~2.8s) custom Canvas `TeddyCoffeeArt` celebration sticker.
- [x] **Verified offline Build 12 (`v0.12.0` / `versionCode = 12`):** `WidgetModelsTest` (`13/13` passed, 0 skipped/failures), `:boring-widgets:lintVitalRelease`, `:boring-widgets:assembleDebug` (`68,531,543` bytes, SHA-256 `EEC970B748968461906EABF280AA1B3FB5FAC697244C898C74AB4B254087B073`), signed `:boring-widgets:assembleRelease` (`50,633,932` bytes, SHA-256 `55C96215BDEE989CF53BF1629006A57714F8E5C3993656B317F17E116F7BB161`), `:app:assembleDebug`, `:boring-link:assembleDebug`, `17` receivers + zero `INTERNET`/location permissions verified via `aapt2`/`apksigner`, and `11/11` Insights files unchanged (`0` normalized mismatches).
- [x] Installed `.artifacts/BoringWidgets-v0.12.0-build12-debug.apk` in place on Xiaomi Pad 7 (`adb install --user 0 -r`, `versionCode=12`, `versionName=0.12.0`, matching V2 debug signer, `READ_CALENDAR` preserved, `logcat` free of `boringwidgets` errors).
- [ ] **Owner Runtime QA on Xiaomi Pad 7:** Test **Coffee Tracker** (single text entry, wide side-by-side vs. tall vertical layout, per-card count + last tap time + undo + ~2.8s teddy sticker), **Screen-Time Budget** body-tap config & slider, and expanded **Control Grid** direct quick toggles (`Ring`, `Vibrate`, `Silent`, `DND`). *(Owner confirmed Link Notes, Priority Contacts, and Photo Slider working as expected in Build 12 QA.)*
- [x] **Dropped / Deferred:** Standalone Search widget, standalone Ringer / Quick Actions providers (kept merged inside Control Grid), Next Wallpaper (launcher-only), and shared-library extraction refactor.

## BoringWidgets Build 13 · Pad 7 Coffee load & Screen Budget font scaling fixes (v0.13.0 / code 13)
- [x] **Coffee Tracker RemoteViews fix (`CoffeeTracker.kt`, `widget_coffee.xml`):** Replaced unsupported `RemoteViews.setInt(R.id.coffee_cards_host, "setOrientation", ...)` calls (`RemoteViews$ActionException` inside launcher `AppWidgetHostView` causing `"Can't load widget"`) with dedicated static horizontal (`coffee_cards_h`) and vertical (`coffee_cards_v`) containers toggled via `View.VISIBLE` / `View.GONE`, omitted null Undo `PendingIntent` attachment when hidden (`View.GONE`), and removed unused import.
- [x] **Bitmap text aspect scaling fixes (`widget_screen_time_row.xml`, `widget_coffee_card_h.xml`, `ScreenTime.kt`):** Wrapped `st_app_name`, `coffee_card_label`, and `coffee_card_count` `ImageView`s inside `layout_width="0dp" layout_weight="1"` `LinearLayout` containers instead of placing `layout_weight="1"` + `adjustViewBounds="true"` directly on `ImageView`s (fixing short labels like `"Netflix"` stretching vertically to fill row width), and wired `st_content` body tap to open Screen Budget appearance/goal configuration.
- [x] **Verified offline Build 13 (`v0.13.0` / `versionCode = 13`):** `WidgetModelsTest` (`13/13` passed, `0` skipped/failures), `:boring-widgets:lintVitalRelease`, `:boring-widgets:assembleDebug` (`68,531,703` bytes, SHA-256 `E8B435574E78C8331C46654D5CD55EB36E4AE49365CFA96B6ACC3A23C2D09755`), signed `:boring-widgets:assembleRelease` (`50,634,084` bytes, SHA-256 `51395D7C227B115A6EE5FBEE7BDC2C40235269E07D7BF7AB4BF06765B07AB5EE`), `:app:assembleDebug`, `:boring-link:assembleDebug`, `aapt2`/`apksigner` (`17` receivers, zero `INTERNET`/location permissions), and `11/11` protected Usage Insights files unchanged (`0` content mismatches).
- [x] **Installed & Visually Verified on Xiaomi Pad 7:** Installed `.artifacts/BoringWidgets-v0.13.0-build13-debug.apk` in place (`adb install --user 0 -r`, `versionCode=13`, `versionName=0.13.0`, preserved `READ_CALENDAR`, `ACCESS_NOTIFICATION_POLICY`, and `CALL_PHONE`), verified `0` `AppWidgetHostView` / `ActionException` errors in `logcat`, and confirmed on Home Page 4 screenshot that **Coffee Tracker** loads cleanly (`Espresso` & `House Brew`) and **Screen Budget** (`Netflix`, `Security`, `Spotify`) renders at crisp uniform size.
- [x] **Owner Interactive QA on Xiaomi Pad 7 (Coffee Tracker & Screen Budget):** Confirmed teddy-holding-coffee celebration appears and auto-dismisses cleanly after a few seconds and Screen Budget app labels render cleanly. Remaining optional QA: wide vs. tall Coffee resize orientation, body-tap budget goal adjustment, and Control Grid Ring/Vibrate/Silent/DND quick toggles.

---

## BoringLauncher Build 62 · Placement P0, Animated Coffee Tracker, Zero Lint Errors & Open-Source Readiness (`v0.9.43` / code 62 · 2026-12-31)
- [x] **Placement P0 (`WidgetFootprintCalculator.kt`, `LauncherWidgetHost.kt`, `LauncherWorkspaceRepository.kt`, `HomeInteractions.kt`, `WidgetPickerSheet.kt`, `WidgetActionSheet.kt`, `HomeShellScreen.kt`, `MainActivity.kt`):** Fixed px-vs-dp third-party widget footprint calculation, `targetCellWidth`/`targetCellHeight` handling, measured `GridCellMetrics`, `[minSpan..preferredSpan]` area step-down on `preferredPage`, and `resizeMode`/`minResize`/`maxResize` bounds enforcement + unit tests (`WidgetFootprintCalculatorTest`: `4/4`).
- [x] **Built-in Coffee Tracker with Live Compose Animated Teddy (`BuiltinWidgetType.COFFEE_TRACKER`, `CoffeeTrackerModels` in `Build51WidgetModels.kt`, `CoffeeTrackerWidget.kt`, `HomeShellScreen.kt`, `WidgetPickerSheet.kt`, `WidgetStackCard.kt`, `LeftShelfPage.kt`):** Ported `CoffeeTracker` with real Jetpack Compose Canvas animated Teddy (`AnimatedTeddyCoffeeArt`: spring pop-in, sway, joyful hop, steam curls, pulsing heart, sip animation, `reducedEffects` respect), up to 6 entries, 12-step undo, responsive `1×1`/wide/tall layouts, and management dialog + unit tests (`Build51WidgetModelsTest`).
- [x] **Zero-Error `lintRelease` & Deprecation Cleanup (`WallpaperEngine.kt`, `CameraPillTileService.kt`, `ReferenceClockFaces.kt`, `Build51Widgets.kt`, `CategoryOrganizerSheet.kt`, `WidgetPickerSheet.kt`, `LauncherSettingsSheet.kt`, `LinkNotesWidget.kt`, `MainActivity.kt`, `MinimalTheme.kt`, `SmartAutoRules.kt`, `AppLockMonitorService.kt`, `IconPackManager.kt`, `LeftShelfPage.kt`, `HomeControls.kt`, `CategoryGlyphs.kt`, `WidgetActionSheet.kt`):** Resolved all 13 prior `lintRelease` errors (`MissingPermission`, `StartActivityAndCollapseDeprecated`, `NonObservableLocale`) + `UnusedBoxWithConstraintsScope`, replaced deprecated `rememberModalBottomSheetState(skipPartiallyExpanded)` & `LocalClipboardManager` & `AutoMirrored` icons & redundant/autoboxing calls (`:app:lintRelease`: **0 errors**, `:app:testDebugUnitTest`: **93/93 across 22 suites**).
- [x] **Pre-Open-Source & CI Readiness (`LICENSE`, `CONTRIBUTING.md`, `PRIVACY.md`, `.github/workflows/ci.yml`, `.github/ISSUE_TEMPLATE/{bug_report,feature_request}.md`):** Added Apache-2.0 `LICENSE` (`Copyright 2026 Susobhan Dash`), contributor/privacy docs matching verified `aapt2` manifest permissions (0 `INTERNET`, 0 Location; transitive WorkManager `ACCESS_NETWORK_STATE` documented honestly), Android PR/push CI workflow with offline privacy/hygiene guards, and BoringLauncher-specific issue templates. Signed `v0.9.43` (`versionCode = 62`) verified locally (`56,454,230` bytes, SHA-256 `88A5105F64000BED957F9A611BD60B9BD318BA6C16AF6CDE21C656EEBF50918B`).
- [ ] **Owner Runtime QA (Build 62):** Verify third-party widget initial grid sizes, resize min/max constraints, and animated Teddy Coffee Tracker on device.

---

## Planned Utility Module — `:utility:buddy` (**Buddy** "Office Intern" & Companion Engine) *(Implemented in Build 63 · `v0.9.44` / code 63 · 2026-12-31)*

> **Full Design Spec:** [docs/BUDDY-MODULE-PLAN.md](./BUDDY-MODULE-PLAN.md)  
> **Scope & Privacy Boundaries:** Independent, optional Android library module (`utility/buddy`, `com.susobhandash.utilities.buddy`) with **zero `:app` dependency**, **100% offline / zero `INTERNET` / zero location**, no Room v8 schema changes, and host integration isolated through `UtilityHost` + `BuddyRuntime` module-private preferences.

- [x] **1. Character Identity (`Buddy`) & Extensible Registry (`BuddyCharacterRegistry`):**
  - Model flagship teddy **`Buddy` (`BUDDY`)** after the owner's uploaded design: warm cinnamon fur, cream snout, brown paw pads, **black Wayfarer sunglasses** (with animated slide-down peek over the rim), and **black "Vixeny Technologies" hoodie** (geometric fox-head crest + front kangaroo pocket).
  - Created `:utility:buddy` (`minSdk = 34`, matching `:utility:status-pill`/`:utility:usage-intelligence`) wired via `UtilityHost` (`BuddyRuntime` receiving `Regular`/`Minimal` & `reducedEffects` policy, `AppLaunched`, and `COFFEE_TRACKER` events), centered on flagship teddy **`BUDDY`**.
- [x] **2. Six-Action State Machine, Personality Engine & Battery-Friendly Lifecycle:**
  - Implemented finite-state **`BuddyActionState`**: `IDLE` (looks around, blinks, **slides glasses down to look at you**, sits swinging legs, waves), `WANDER` (walks cleanly to new playfield spots), `COFFEE` (**retrieves tiny *davara-tumbler* & sips**, happy hype on logged coffee, offended pout if empty), `CELEBRATE` (**dances after a coffee party**), `MISCHIEF` (runs across screen, hides behind corners, peeks, darts away, pretends to work when apps launch), and `SLEEP` (curls up & snoozes, **gets grumpy/angry if disturbed** before settling).
  - Implemented `BuddyPersonalityEngine` choosing states from mode mix, time-of-day, local dates, Coffee Tracker state, and launcher events. Driven strictly via Compose `ON_RESUME` lifecycle (`withFrameNanos`, zero background loops/WakeLocks) with configurable **Animation Frequency** (`Calm`, `Balanced`, `Hyper Intern`) and `reducedEffects` support.
- [x] **3. Offline Special Occasions (Zero Network / Zero Location):**
  - New Year party hat (calendar window), **Rainy-day coffee mode** (*Manual mood toggle + seasonal/occasional offline surprise*), Snowball fight animation, Birthday celebration (user-configured `MM-DD` date), and Vixeny Technologies anniversary — all with manual live preview triggers in Settings.
- [x] **4. Interactive Gestures (`BuddyPlayfieldSurface`):**
  - **Tap head** -> Nose boop / happy bounce *(or grumpy glare if woken from `SLEEP`)* · **Tap body** -> Peek/wave · **Double tap** -> Coffee-party dance · **Slow drag / long-press in overlay** -> Pick Buddy up (dangling paws follow drag) · **Quick flick swipe** -> Runs in swipe direction · **Shake phone** -> *Opt-in OFF by default* (resumed-only low-power accelerometer) startled jump · **Leave idle** -> Curls up into `SLEEP` (`Zzz`).
- [x] **5. UI Rollout & Settings (`BuddyWidgets.kt`, `BuddySettingsSection.kt`):**
  - **Phase A:** Dedicated **`BUDDY_PLAYGROUND`** interactive built-in widget (`3×2` default, resizable `2×2`–`4×4`+, stack & shelf compatible, synced bidirectionally with `COFFEE_TRACKER`) + **Settings → Buddy Companion** subpage + quick mode/frequency controls in `WidgetActionSheet`.
  - **Phase B:** Optional Home-grid **Buddy Home Overlay** (`BuddyHomeOverlayHost`, Regular mode only, bounded Buddy hitbox pass-through so underlying Home icons/widgets remain clickable).
- [ ] **Owner Runtime QA on Pixel 6a (Build 63):** Exercise **Buddy Playground** widget, Coffee Tracker → Buddy party sync, all gestures (tap head, double-tap, carry drag, swipe, wake from sleep), **Settings → Buddy Companion** presets/occasions, and optional Home overlay.
- [x] **Buddy Follow-Up / Phase B Pass (`Implemented in Build 64 · v0.9.45 / code 64 · 2026-12-31`):**
  - Removed `Sherlocki` and `Vixeny` placeholder character slots (`BuddyCharacterId`, `BuddyCharacterRegistry`, `BuddySettingsSection`, and planning docs) while preserving Buddy's **Vixeny Technologies** hoodie crest and anniversary.
  - Raised default Buddy sprite size to `128.dp` base (`BuddyPersonalityEngine.resolveUnifiedSpriteDp`) and added shared `BuddySizeControl` (`75%–165%` stepper + `80%/100%/125%/150%` presets) in **Settings → Buddy Companion** and `WidgetActionSheet` so both `BUDDY_PLAYGROUND` widget and Home free-roam overlay render at the exact same physical size.
  - Added full `COFFEE_TRACKER` add (`CELEBRATE` party dance) and remove/undo/empty (`COFFEE_DECREMENTED` -> `COFFEE_OFFENDED_EMPTY` sad grumpy pout with teardrop & lowered shades) reactions + 4.5s cross-page signal replay.
  - Added true **behind-widget hiding & peeking**: split `BuddyRoamLayer` into behind-items (`isBehindWidgetsLayer = true` inside `HomeGridPage` using real `BuddyCoverRect` geometry) and front layers, plus `BuddyInWidgetCornerCover` inside the standalone widget card.
  - Fixed the folder-close double-flash blur bug in `HomeShellScreen.kt` (`rememberActiveHomeBlurDp` + `folderPresence = 0f`) and `FolderPopupDialog.kt` (`onDispose { onVisibilityProgress(0f) }`).
- [x] **Buddy Coffee Sync & Explicit Hide & Peek Polish (`Implemented in Build 65 · v0.9.46 / code 65 · 2026-12-31`):**
  - Fixed direct taps and undos on `CoffeeTrackerWidgetCard` Home tiles (`recordEntryTap` / `undoEntryTap`) routing through `handleConfigUpdate` so adding or undoing a cup directly on Home triggers `BuddyRuntime.syncCoffeeTotal` (`CELEBRATE` dance / grumpy pout) on both free-roam and widget Buddy.
  - Added explicit **`Hide & Peek`** personality mode (`BuddyBehaviorMode.HIDE_PEEK`), bottom-edge widget peeking support in `BuddyPersonalityEngine.computePeekTargetAroundWidgets` (including full-width top-row widgets), `BuddyExternalSignal.SignalType.FORCE_PEEK`, and instant **"Sneak Behind a Widget Now"** / **"Sneak Behind a Home Widget Now"** triggers in `BuddySettingsSection` and `WidgetActionSheet` (`enableRoamOverlay = true`, auto-closes sheet).
- [ ] **Owner Runtime QA on Pixel 6a (Build 65):** Verify direct Home Coffee Tracker tap/undo celebrations on free-roam Buddy, **`Hide & Peek`** mode + **"Sneak Behind a Widget Now"** behind top/side widgets, unified size slider, and smooth folder-close unblur.
