# BoringWidgets · Gemini handoff · 30 December 2026

**Open the existing local `BoringWidgets` worktree.** The standalone Android module lives in `boring-widgets/`. At handoff all 170 source and resource files in that module are untracked. A fresh clone, checkout of the branch elsewhere or ordinary Git diff would miss them. Preserve this entire working directory, including untracked files. Avoid clean, reset, worktree removal or overwriting the folder.

## Current state

- The isolated worktree is on `experiment/standalone-widgets` at base `3d3843a`. Builds 1–7 are local working tree changes. No commit or push was made. Read [PROJECT.md](../PROJECT.md), [the open checklist](NEXT-BUILD-CHECKLIST.md#build-7-owner-qa--next-fixes) and [the build history](BORING_WIDGETS_FEASIBILITY.md).
- The separate main checkout is on `main`. It has ongoing work including edits to NEXT-BUILD-CHECKLIST, PHASE-LOG and ROADMAP. Protect BoringLink and leave those files intact. Most launcher reference code is also present in this worktree under `app/`. Keep any launcher-side fix separate from widget delivery.
- Later owner feedback below takes precedence over the original experiment scope.
- Last installed on Pixel 8 running API 37 with BoringLauncher as Home was **v0.7.0, versionCode 7**, package `com.susobhandash.boringwidgets`. Package manager confirmed the in-place upgrade from 6. The three debug assemblies and APK inspection succeeded. **Build 7 has unresolved owner-reported failures. Build 8 has not started.**
- [Build 7 APK](../.artifacts/BoringWidgets-v0.7.0-build7-debug.apk) is a local ignored artifact, 34,158,467 bytes. SHA-256 `3A0373039F857FFFC117FFF2BF6646E8243A85F9BB6D078EB9BAE0D2DFB428BD`. Debug signer SHA-256 `89efa1bb199fe5536bede2c0175b093909b85e125d21a936220119b3a26990b2`. Keep identity and signer for updates. Preserve placements, permissions, preferences and history.
- No further build, install, device QA, launcher switch, permission grant, commit or publication is authorised by this handoff. The owner has generally requested install only and performed phone QA personally. Confirm the scope of the next request.

## What to preserve

The working BoringLauncher widgets are the functional and visual baseline. Compare each interaction, data model, empty state, editor, compact layout and large layout against the original before changing it. Investigate real platform support when translating Compose to RemoteViews. Document any verified gap before proposing a reduction. The owner expects independent review of basic flows and wants to avoid spending more sessions identifying missing fundamentals.

- Keep Usage Insights untouched. The eleven protected inputs and their hashes are recorded locally in `.artifacts/insights-before7.csv`. They include shared resources and the usage-intelligence module. Preserve local-only operation, existing privacy controls and optional calendar access.
- Retain per-placement settings, the Nothing, Minimalist and Material themes confirmed working by the owner in Build 6, and one Analog Clock provider with eight faces. Build 7 revised those faces. Visual parity still needs review. Keep clock tap to open Clock, responsive layouts and Android configuration with the in-app fallback.
- Earlier Pixel QA confirmed direct volume taps, flashlight, mute, ringer and default player launch. Spotify and Calendar could be added to a stack. Home uses arrows. Horizontal swipe worked only in the expanded host. Third-party inline views depend on the host and provider. Other launchers have no recorded acceptance. Brightness was revised in Build 5 and still needs confirmation with access granted.
- My widgets, Discover and Settings replaced the text-heavy dashboard. Eleven of twelve providers expose configuration. The Insights gallery art and sample stack are illustrative. The agenda preview deliberately hides event names.

## Priority repairs from owner QA

Work through these before expanding the catalogue. The [checklist](NEXT-BUILD-CHECKLIST.md) tracks acceptance. A successful compile or installation alone does not close these issues.

### 1. Restore the multi-activity Habit Tracker

The original [HabitTrackerConfig and HabitEntry](../app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/Build51WidgetModels.kt#L149) support up to eight named habits per widget, stable IDs, per-date check, cross and unmarked states, streaks, add, rename and removal. Inspect [HabitTrackerWidgetCard](../app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/Build51Widgets.kt#L420) and [HabitManagerDialog](../app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/Build51Widgets.kt#L651).

Build 7 [HabitProvider](../boring-widgets/src/main/java/com/susobhandash/boringwidgets/DailyWidgets.kt#L112) stores only one habit. All seven circles are one TextView with the same today toggle as the check button. Repeated taps toggle today between 1 and 0. A next-day history loss was feared but has not been demonstrated. Naming is buried under Appearance. Restore direct management and separate actions for each habit. Label dates and make today's mark distinct from the history display.

Migrate each placement's `HabitProvider-<id>` preferences. Preserve `content` (blank displays Drink water) and `done` (set of epoch-day strings) as one named activity with dated checks. Ensure migration is repeat-safe. Verify multiple rows, check and cross independence, undo, rename without history loss, rollover, recreation and two widget instances.

### 2. Calendar and Checklist actions

- [CalendarProvider](../boring-widgets/src/main/java/com/susobhandash/boringwidgets/CalendarProvider.kt) uses a centred text block with padded spaces. Weekday and date alignment fails visually. Use seven equal columns with explicit blank cells. Check locale week starts, month boundaries, leap years, four to six rows, font scaling and compact sizes. Compare [CalendarAgendaWidgetCard](../app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/Build51Widgets.kt#L824).
- Enable agenda currently opens AppearanceActivity, requiring a second permission action and another mode switch. Start the permission flow directly from the control and show agenda on success. Handle denial, revocation, empty results and return to month. Keep month mode permission-free. Build 7 limits the event list to five entries.
- [ChecklistProvider](../boring-widgets/src/main/java/com/susobhandash/boringwidgets/DailyWidgets.kt#L141) sends Add tasks to the general editor, then requires Edit tasks, Apply and Save. Make direct entry available even on full pages. One save should show the new task immediately. Preserve completion across edits. Build 7 keys completion by task text, so renaming needs care. Compare DailyChecklistItem in Build51WidgetModels and ShelfChecklistCardContent in Build51Widgets.

### 3. Oversized placement across widgets

The owner reports large blocks spilling onto other Home pages. [LauncherWidgetHost](../app/src/main/java/com/susobhandash/boringlauncher/data/widgets/LauncherWidgetHost.kt#L179) passes Android pixel dimensions directly into [WidgetFootprintCalculator](../app/src/main/java/com/susobhandash/boringlauncher/data/widgets/WidgetFootprintCalculator.kt#L19), which divides by 72 dp. This is a likely launcher-side cause. It has not been validated with a fix. Check target cell spans, density conversion, actual grid metrics, available space and provider defaults in `res/xml/`. Keep existing placements stable. Avoid shrinking every provider to compensate for one host. Verify current-page placement when space exists and compare another launcher if authorised.

### 4. Music progress stalls

The owner sees progress change only on tap. [Media.kt](../boring-widgets/src/main/java/com/susobhandash/boringwidgets/Media.kt) reads a session position snapshot and schedules updates on callbacks. [PlayerRenderer.kt](../boring-widgets/src/main/java/com/susobhandash/boringwidgets/PlayerRenderer.kt) draws a static bitmap. Compare resolveDisplayedMediaState and [MediaPlayerWidgetCard](../app/src/main/java/com/susobhandash/boringlauncher/ui/widgets/BuiltinWidgets.kt#L1244). Verify both elapsed text and bar advance without touching Home. Reconcile playback timestamp, speed, pause, seek, track changes, end, missing duration and session changes. Bound updates to active playback and measure battery impact.

## Engineering entry points

Kotlin sources live in [the widget package](../boring-widgets/src/main/java/com/susobhandash/boringwidgets/). LabProvider routes taps and updates, WidgetUpdates refreshes after upgrades, WidgetStyle owns appearance and size selection, AppearanceActivity edits a draft, and Gallery and MainActivity own navigation. HostedStack and StackActivity handle embedded providers. Overwriting IDs or clearing app data would destroy useful QA state.

Build 7 also introduced Digital Clock with three styles, Tap Counter and Daily Quote with fourteen local texts. Their runtime acceptance is open. Remaining roadmap ideas include Scribble Pad, Priority Contacts, Search, Photo Slider, Screen-Time Budget, Quick Actions and further themes. They are deferred.

Android min 34, target 36, compile 37. The following PowerShell commands reproduce local debug assembly from the existing worktree using the Android Studio JBR and cached dependencies. They do not install anything.

```powershell
Set-Location '<BoringWidgets-worktree>'
$env:JAVA_HOME = 'C:\Program Files\Android\Android Studio\jbr'
$env:ANDROID_HOME = "$env:LOCALAPPDATA\Android\Sdk"
$env:GRADLE_USER_HOME = "$HOME\.gradle"
.\gradlew.bat --offline --max-workers=3 --console=plain :boring-widgets:assembleDebug :app:assembleDebug :boring-link:assembleDebug
```

The widget APK output is `boring-widgets/build/outputs/apk/debug/boring-widgets-debug.apk`. Keep generated binaries, private signing material and local configuration out of Git.
