# Minimal Mode — Four-Screen Product and Implementation Plan

Revision: 2026-12-06 (owner-approved native specification & `v0.3.0` Build `5` implementation).
Status: Implemented and verified in `v0.3.0` Build `5` (29/29 unit tests passing, Debug APK installed in-place & UI-verified on Pixel 6a).
This revision replaces the earlier single-home proposal and deferred Focus scope.

## Confirmed decisions

- App-like launcher experience with Blockit-inspired instrument panels and a small four-icon bottom navigation dock.
- Four screens: Clock & Sound, Essentials & Tools, Apps & Notifications, Appearance & Focus.
- Volume dial has a Media/Ring selector. Sound profiles preserve normal system behavior.
- Focus runs for a chosen duration and has an End Focus action. Only screen four remains accessible within this launcher while focused.
- Incoming calls remain answerable and respect the selected Ring/Vibrate/Silent profile. Focus must not change that profile or activate DND automatically.
- Return to Regular Launcher is available on screen four, including during Focus; original theme and home setup must be retained.
- Written plan only; HTML preview declined. Native Kotlin/Compose project and existing repository remain the target.
- Current-model substitution already approved. Automated tests, lint and phone/runtime validation remain deferred until owner authorizes them.

## Purpose and boundaries

Make the launcher feel like a quiet, purposeful instrument. Use bold numerical readouts, precise type, tactile rounded controls, matte surfaces and one restrained accent. Avoid decorative dashboard clutter, text shadows, gloss and glow. Reference images inform proportion and hierarchy; they are not instructions to copy branding.

This remains an Android launcher with app-like navigation. Other apps and Android system screens retain their own design. Focus here hides launcher pages and gates notification visibility; it does not claim to block apps opened through Recents, Android notifications or external links. Strict blocking is a separate future scope.

## Screen specification

### MM-01 — Navigation and mode preservation

- Bottom compact pill dock: Clock, Essentials, Apps, Focus icons in that order. Active icon has a tonal capsule like owner image 3. Keep the dock visually small while each target remains at least 48dp and has an accessible label/selected state.
- Use explicit tab navigation as the primary interaction. Proposed default: no horizontal page swiping, to avoid conflicts with dial manipulation and app-list scrolling.
- Default landing screen is Clock & Sound. Restore the selected screen during normal recreation; an active Focus always resolves to screen four.
- Store Minimal configuration independently from SurfaceStyle and the regular home grid. Preserve pages, dock, widgets/bindings, folders, category assignments, hidden-app rules, custom icon choices and the Other bucket. Do not re-seed or convert layouts.
- Regular launcher settings offer entry into Minimal Mode. Screen four offers Return to Regular Launcher; this ends active Focus, restores the last regular aesthetic and layout, and does not alter system volume/profile. It remains available during Focus. It is not a timed lockout.

### MM-02 — Clock & Sound (owner images 1 and 2)

- Upper section: prominent digital clock, small month/year line, seven-day calendar stripe with today clearly selected. Follow locale week start and system 12/24-hour preference. No seconds by default.
- Calendar stripe is a date overview; reading appointments is not required. Optional calendar launch on date tap is proposed, with a graceful no-handler state.
- Lower section: large circular volume dial with measured tick marks and a restrained accent marker. Media/Ring selector beside it makes the active stream explicit. Volume value and mute state remain readable without relying on colour.
- Beside the dial: one vertically stacked three-segment control for Ring / Vibrate / Silent, following image 2's split-button geometry. Selected segment has strong contrast; inactive segments have clear text.
- Reflect physical volume-key and external sound-profile changes. Provide accessible increment/decrement actions and a non-rotary alternative. Handle devices without vibration and restrictions without pretending a change succeeded.
- Ring volume and ringer mode must stay synchronized. Explain any required system access at the action that needs it; never silently toggle DND or force call audio routing.

### MM-03 — Essentials & Tools (owner image 4)

- Six or nine user-selected app links, configurable as 2 x 3 or 3 x 3. Names stay primary; compact monochrome icons may support recognition. No notification badges or algorithmic recommendations.
- A functional stopwatch panel uses Blockit-like sharp digits and a clear primary action: start/pause/resume and reset. A lap action is proposed if it fits without clutter. A separate countdown timer is not implied by the word stopwatch; Focus has its own chosen duration on screen four.
- Stopwatch uses monotonic elapsed time and survives screen switches/backgrounding without a constant ticking service. Persist running state and define reboot recovery; it must never restart accidentally or jump from wall-clock changes.
- Compact utility row: Torch toggle, Android Settings shortcut and Calculator shortcut. Reuse the existing torch implementation where applicable; expose unavailable/busy hardware states. Launch an installed calculator, with a replacement-picker/no-app fallback rather than adding a calculator engine.
- Essentials retain component/package and user-profile identity. Removed/unavailable apps have replace/remove actions. Setup is explicit rather than guessed from usage history.

### MM-04 — Apps & Notifications (owner image 5)

- Top: a bounded notification stack. Collapsed cards communicate app and count; tapping expands the stack. Show current active notifications, newest first, deduplicated by notification identity/group. Do not invent an archive of dismissed notifications.
- Below: a scrollable A–Z app-name list with restrained typography and dividers/bullets as appropriate. Keep app search available without automatically opening the keyboard. Preserve hidden/profile rules and app long-press actions. Category data is retained; a category filter is optional rather than a permanent chip bar.
- Notification access is opt-in. If denied/revoked, show a compact enable-access state; app access remains usable. Empty notifications have a calm empty state.
- Notification taps invoke their actual content intent when available; expired/unavailable actions fail gracefully. Do not duplicate group summaries and children indiscriminately or apply the existing six-preview limit as an undocumented total cap.

### MM-05 — Appearance & Focus

- Top: direct Light / Dark appearance switcher. Minimal mode appearance is saved independently of the regular aesthetic.
- Lower region: Digital Wellbeing-inspired usage panel showing today's per-app foreground duration and a clear daily total/summary. Use modest bars and readable durations, not a competitive score or social streak. Allow scrolling at larger text sizes so bottom content is not clipped.
- Usage Access is optional and requested from this panel. No access, unavailable data or limited profile coverage must be labeled; never substitute fabricated zero usage. Usage values come from Android and need not exactly match Digital Wellbeing's private accounting. Keep data local and avoid retaining notification content in usage analytics.
- Place the Focus button beneath usage, as requested. Tapping chooses a duration and starts Focus; show remaining time and an explicit End Focus action once running.
- Return to Regular Launcher is a discoverable secondary action on this screen and stays available during Focus.

### MM-06 — Focus state

- Hide screens one, two and three from both navigation and gestures. Replace the four-tab dock with a compact Focus state indicator or omit it; never leave apparently selectable dead tabs. Home/back/recreation must not reveal another Minimal screen while Focus is active.
- Screen four remains, with appearance control, usage panel, remaining duration, End Focus and Return to Regular Launcher.
- Add a notification section here. Default state is blurred/concealed and inactive; only an explicit tap reveals/activates the stack. It uses the same active-notification model and expansion behavior as screen three.
- Proposed reveal lifecycle: remain revealed until the user closes it or leaves/backgrounds the launcher; conceal again on re-entry, device lock and every new Focus session. New notifications must not automatically reveal it.
- Concealment must hide real content from accessibility semantics as well as visual rendering; a blur effect alone is insufficient. Use a concealed placeholder beneath the visual treatment and expose an accessible Reveal Notifications action.
- Tapping a revealed notification can open its app; returning home resumes the focused fourth screen. This is intentional access, not strict app blocking.
- At expiry or End Focus restore all four screens and remain on screen four, avoiding a surprise page jump. Returning to Regular Launcher also ends Focus. Do not cancel unrelated stopwatch state.
- Persist session state/expiry; check remaining duration on resume/recreation and handle reboot explicitly. A monotonic deadline governs a running boot session; persisted wall-clock end time supports recovery without keeping a background ticker alive. Do not promise a punctual background alarm without implementing and approving that separate behavior.
- Do not intercept incoming calls, cover the system call UI, change ringer/DND settings or request the dialer role. Calls remain answerable; Ring/Vibrate/Silent determines how they alert. Existing system DND/carrier rules still apply.

## Resolved visual contract (`MinimalTheme.kt`)

- **Dark theme:** Pure AMOLED black (`#000000`) canvas, `#0E0E10` matte panels, `#18181B` elevated surfaces, `#F6F3EC` selected capsule with `#0D0E10` ink, `#242428` hairline borders, `#F7F5F0` / `#96948F` ink, restrained `#FF6B35` orange accent (`#000000` ink).
- **Light theme:** Eggshell cream-white (`#F5F2EA`) canvas, `#FCFBF7` matte panels, `#EAE5DC` elevated surfaces, `#1C1C1E` selected capsule with `#FCFBF7` ink, `#E0DAD0` hairline borders, `#1A1918` / `#6B6760` ink, restrained `#DC4A1C` orange accent (`#FFFFFF` ink).
- **Typography & numerals:** Bundled Poppins/Montserrat tabular numerals (`tnum`) for digital clock, usage durations, and countdowns; crisp 7-segment vector readout (`MinimalSegmentedReadout`) for Stopwatch; zero text shadows.
- **Focus dock behavior:** During active Focus, the bottom dock is replaced with a non-tappable `"Focusing · MM:SS"` status pill; duration picker offers `15m`, `25m`, `45m`, `60m`, and `Custom` (1–240m); notifications re-conceal on background/lock/new session.
- **Blur boundary:** Zero glass/frosted blur in Minimal Mode outside the explicit Focus notification concealment placeholder (`Modifier.blur` when `!reducedEffects`, backed by dummy bars & cleared semantics).

## Delivery & verification status

- `testDebugUnitTest`: 29 unit tests across 12 suites passing (including `MinimalModelsTest`, `NotificationStackHelperTest`, `UsageStatsAggregatorTest`).
- `assembleDebug`: `v0.3.0` / `versionCode = 5` built, installed in-place via `adb install -r` on Pixel 6a, and UI/runtime verified across all 4 screens, Focus gating/concealment, and return to Regular Launcher with zero fatal logcat errors.

## Existing-system assessment and architecture

- Existing Kotlin/Compose/Material 3 application and preferences remain in place. Add a separate launcher mode enum and Minimal preferences, not another SurfaceStyle value.
- MinimalShell owns the selected destination and Focus routing; MinimalClockSoundScreen, MinimalEssentialsScreen, MinimalAppsScreen and MinimalFocusScreen own screen content. Shared Minimal tokens scope launcher menus/settings while active without altering regular themes.
- Share the existing app catalogue and profile-aware launch paths. Store selected essentials by stable app/profile identity, plus 6/9 capacity, appearance, selected volume stream, stopwatch state and Focus session state.
- The existing ShelfNotificationTracker is reusable as a service foundation, but currently emits only six text previews, excludes ongoing events and has no actionable content intents/profile metadata in its preview model. Introduce a suitable shared notification repository/model without regressing the regular Shelf. Handle listener disconnect/reconnect/removal and access revocation explicitly.
- Add a local UsageStats repository. Define today's boundary using local timezone and aggregate foreground activity without blindly treating a broad bucket query as exact today. Explain missing/profile-limited data. Refresh on entry/resume, not constantly.
- Add an AudioManager-backed controller that observes system changes, clamps stream levels and reports denied operations. Audio settings that cross DND boundaries can require Notification Policy Access; evaluate actual platform behavior before promising all profile changes without access.
- Reuse available torch support; Settings/Calculator launch via supported intents/selected applications with graceful fallbacks.
- Optional access: existing Notification Access for stacks; new Usage Access for usage panel; audio modification permission and potentially policy access only where system requires it. No accessibility-based app blocker is in scope. Calendar stripe alone needs no calendar permission.

## Delivery sequence and acceptance gates

1. Approve revised product scope and resolve remaining visual contract. HTML preview remains declined.
2. Build the reversible four-screen shell, scoped themes, navigation and restore-to-regular action; then clock/calendar, sound controls, essentials/utilities and stopwatch.
3. Integrate notifications and usage with permission/empty/error states, then timed Focus routing and concealed notifications. These are now in the requested first feature scope, replacing the previous deferred Focus proposal.
4. Update canonical requirements, roadmap, next-build checklist and release notes with final IDs/status, release identity and delivery evidence. Version and build/install/commit/push for this new feature are to be confirmed when implementation is approved.
5. Acceptance remains unverified until owner review. Do not create/run tests, lint or runtime/phone validation without renewed authorization. Build/package/install evidence, if later requested, must remain distinct from acceptance.

Planned acceptance: regular setup restored intact; four destinations coherent in both themes; six/nine essentials accessible; dial and profiles mirror real system state; stopwatch stable across navigation; notification permission/reconnect/stack behavior correct; today usage honestly represented; Focus hides other launcher pages, survives recreation and expires correctly; concealed notifications require explicit reveal; incoming calls remain answerable under selected sound profile; exit-to-regular always available. Existing cross-page drag remains intact in the regular shell.

## Open review points and proposed defaults

- No horizontal page swipe by default; tab dock controls navigation.
- Focus notification reveal re-conceals on background/lock/re-entry.
- Stopwatch laps are optional; separate general-purpose countdown is not yet requested.
- Initial usage panel covers today; historical charts/schedules, website blocking, strict app enforcement and global grayscale are deferred.
- Exact tokens/font choices and target dimensions remain TBD before native design approval.

## Sources and reference mapping

The five owner-provided images are saved unchanged in [designs/](designs/MINIMAL-REFERENCES.md), with filenames mapped to their intended screens.

- Owner image 1: digital clock and weekly date stripe.
- Owner image 2: volume dial geometry and vertical three-way sound selector.
- Owner image 3: compact four-icon dock.
- Owner image 4: numerical stopwatch panel character.
- Owner image 5: typography-led app-name list.
- [AudioManager](https://developer.android.com/reference/android/media/AudioManager): volume/ringer behavior and policy-access restrictions.
- [NotificationListenerService](https://developer.android.com/reference/android/service/notification/NotificationListenerService): active notification/listener lifecycle integration.
- [UsageStatsManager](https://developer.android.com/reference/android/app/usage/UsageStatsManager): usage access and platform usage data.

The three previously requested regular-theme refinements remain separately tracked in NEXT-BUILD-CHECKLIST.md. This document does not mark them implemented.