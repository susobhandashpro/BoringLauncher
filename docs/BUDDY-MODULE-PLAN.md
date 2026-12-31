# `:utility:buddy` — Buddy ("Office Intern") Companion Module Architecture

> **Status:** Delivered in Builds 63–65 (`v0.9.44`–`v0.9.46` · `2026-12-31`)  
> **Privacy & Architecture Boundaries:** 100% offline (`INTERNET` and location permissions forbidden), zero dependency from `:utility:buddy` on `:app`, no Room v8 schema changes, opt-in battery-friendly Compose lifecycle execution.

---

## 1. Character Identity: **Buddy** (Refined from Owner Design)

**Buddy** is BoringLauncher's flagship companion — a *"pranky, high-energy, coffee-addicted, good-for-nothing office intern"* modeled directly after the owner's Buddy reference:

- **Visual Design (`TeddyCharacterCanvas`):**
  - Warm cinnamon/golden-tan fluffy teddy silhouette (`#C87E3B` base, `#DF9B57` highlight tufts) with round ears, soft cream snout (`#F2D7B4`), dark espresso triangle nose (`#402517`), friendly grin / dynamic brow expressions, and dark brown paw pads (`1` main pad + `4` toe beans) visible when sitting or dangling.
  - **Black Wayfarer Sunglasses:** Worn cool by default, with an articulated nose-bridge **slide-down animation** so Buddy lowers his shades to blink, squint suspiciously, look directly at you, or shoot a grumpy glare when woken up.
  - **Black "Vixeny Technologies" Hoodie:** Matte black/charcoal hoodie with crisp white geometric polygonal fox-head crest and `"Vixeny Technologies"` chest wordmark (scales down cleanly to the fox-head crest at compact footprints), plus a front kangaroo pocket from which Buddy retrieves and tucks away his **tiny steel davara-tumbler**.
- **Character Registry (`BuddyCharacterId` / `BuddyCharacterRegistry`):**
  - Clean `BuddyCharacterId.BUDDY` descriptor (cinnamon fur, Vixeny hoodie + shades) ready for future character expansion if desired, without any cluttering placeholder UI rows.

---

## 2. Independent Module & Host Integration (`:utility:buddy`)

Following the isolation pattern of `:utility:status-pill` and `:utility:usage-intelligence`:

```
utility/buddy/
├── build.gradle.kts                       # Android Library (minSdk = 34, Compose, Coroutines, 0 network deps)
└── src/main/java/com/susobhandash/utilities/buddy/
    ├── model/
    │   ├── BuddyModels.kt                 # BuddyCharacterId (BUDDY), states, cover rects, unified size & prefs
    │   ├── BuddyState.kt                  # BuddyActionState (IDLE, WANDER, COFFEE, CELEBRATE, MISCHIEF, SLEEP) + sub-poses
    │   ├── BuddyPreferences.kt            # Mode mix, animation frequency, shake opt-in (false), occasion/date prefs
    │   └── BuddyEvents.kt                 # Host events (AppLaunched, CoffeeLogged, CoffeeEmpty, GestureEvent)
    ├── engine/
    │   ├── BuddyPersonalityEngine.kt      # Weighted selector combining mode, time, local date, Coffee state & events
    │   └── BuddyPlayfieldController.kt    # Position/velocity/physics, edge/obstacle clamping, idle timer & sleep/wake
    ├── sensors/
    │   └── BuddyShakeDetector.kt          # Opt-in OFF by default; lifecycle-scoped SensorManager accelerometer trigger
    ├── ui/
    │   ├── BuddyPlayfieldSurface.kt       # Compose playfield, hit-testing, pointer gestures (tap, 2x tap, drag, swipe)
    │   ├── TeddyCharacterCanvas.kt        # Articulated Canvas Buddy (shades slide, hoodie, tumbler, paws, Zzz, effects)
    │   └── BuddyOccasionProps.kt          # New Year hat, Rainy-day coffee mood, Snowballs, Birthday, Vixeny anniversary
    └── BuddyHostContract.kt               # Clean bridge interface + theme/motion/battery/event adapters
```

### Host Bridge (`UtilityHost` in `:app`)
- **Appearance & Scaling:** `:app` passes resolved `BoringThemeTokens` surface colors, primary accent, dark/light polarity, typography, and `reducedEffects` into `BuddyHostContract`.
- **Launcher Events (100% Local, Zero Accessibility Reading):**
  - `onAppLaunched(packageName)` from `MainActivity` / drawer / Home click -> triggers Mischief's *"pretend to work"* pose.
  - `onCoffeeTrackerChanged(totalToday, delta)` when user taps or undoes inside built-in `COFFEE_TRACKER` -> feeds Buddy's `CELEBRATE` party or empty-cup offended reaction.
  - **Minimal / Focus Suppression:** Automatically pauses and stays dormant whenever `Minimal` or `Focus` mode is active.

---

## 3. Six-Action State Machine (`BuddyActionState`)

| State | Behaviors & Sub-Animators | Exit / Transition Rules |
| --- | --- | --- |
| **`IDLE`** | Looks around left/right, natural blinks, **slides black sunglasses down nose to look at you**, sits down swinging brown-padded legs, occasional wave | Advances to `WANDER`, `COFFEE`, `MISCHIEF`, or drifts toward `SLEEP` after idle timeout |
| **`WANDER`** | Walks smoothly with ear/body bob to a new playfield coordinate; avoids clipped edges | Arrives -> `IDLE` or `MISCHIEF` peek |
| **`COFFEE`** | Reaches into hoodie kangaroo pocket, **retrieves tiny davara-tumbler**, sips with rising steam; **offended / crossed-arms pout** when coffee supply is `0` | Tucks tumbler away -> `IDLE`, or jumps straight to `CELEBRATE` on `CoffeeLogged` |
| **`CELEBRATE`** | High-energy **coffee-party victory dance** (hops, paw fist-pumps, bouncy sunglasses, subtle sparkle/coffee hearts) | Settles happily back to `IDLE` or `WANDER` after ~3s |
| **`MISCHIEF`** | Sprints across playfield, hides behind widget/corner props, peeks glasses over corner, darts away; flips immediately to **innocent "pretend working" typing/clipboard pose** when `AppLaunched` fires | Returns to `IDLE` or `WANDER` |
| **`SLEEP`** | Curls into a cozy ball and snoozes (`Zzz`); **disturbing Buddy while sleeping** (tap, swipe, or opt-in shake) triggers an **angry/grumpy wake-up scowl** over lowered shades before cooling down | Gentle timeout wakes naturally, or disturbed -> `GRUMPY_WAKE` (`1.8s`) -> `IDLE` |

---

## 4. Personality Engine, Battery Lifecycle & Occasions

### Configurable Animation Frequency & Battery-Friendly Execution
- **Strict Lifecycle Gate:** Runs strictly on Compose UI `withFrameNanos` / `LaunchedEffect` **only while the Home screen / Buddy widget is resumed (`ON_RESUME`) and screen-on**. Immediately suspends all motion and timers on `ON_STOP`, drawer coverage, screen-off, or Minimal/Focus mode. Zero background `Service` or `WakeLock`.
- **Animation Frequency Presets:**
  - `Calm (Battery Saver)` — Longer rest intervals (`12–20s`), minimal idle fidgets, faster sleep transition, respects system Battery Saver automatically.
  - `Balanced` *(Default)* — `5–10s` autonomous personality shifts, full expressive sunglasses/tumbler animations, naps after ~45s idle.
  - `Hyper Intern` — Rapid mischief & caffeine pacing (`2.5–5s`), frequent glasses peeks and dashes.
- **`reducedEffects` Compliance:** Replaces continuous spring/bounce loops with clean snapped pose changes and static cozy indicators.

### 100% Offline Special Occasions *(Owner Confirmed)*
All occasions resolve strictly from local `LocalDate`, user-configured dates, or manual mood selection — **never network, weather APIs, or location permissions**:
1. **New Year Party Hat:** Active around Dec 31 – Jan 2 (+ manual preview toggle).
2. **Rainy-Day Coffee Mode *(Confirmed Rule)*:** **Manual mood toggle + occasional/seasonal monsoon offline surprise** (soft animated rain streaks outside/window motif + extra-steamy davara-tumbler sipping).
3. **Snowball Fight Animation:** Seasonal Dec/Winter pool + manual toggle (tiny tossable snowballs across playfield).
4. **Birthday Celebration:** User-configured birthday date in Buddy Settings (+ manual preview) with confetti & tiny party cupcake.
5. **Vixeny Technologies Anniversary:** User-configured / milestone date featuring an animated glow on Buddy's Vixeny hoodie crest & celebratory coffee toast.

---

## 5. Interactive Gesture Matrix (`BuddyPlayfieldSurface`)

| Interaction | Reaction |
| --- | --- |
| **Tap head** | Nose boop + happy bounce *(or grumpy wake-up glare if currently `SLEEP`ing!)* |
| **Double tap** | Excited coffee-party `CELEBRATE` dance |
| **Long press** | Pick Buddy up by his hoodie — he dangles & swings legs following pointer drag until released |
| **Swipe** | Runs/scampers quickly in the swipe direction, skidding softly at playfield borders |
| **Shake phone** | **Opt-in OFF by default** (`Settings → Buddy`, low-power accelerometer active only while resumed) -> startled jump & askew sunglasses *(or grumpy wake-up if sleeping)* |
| **Leave idle** | Yawns, curls up into `SLEEP` (`Zzz`) until nudged or caffeinated |

---

## 6. Delivered Phases Inside BoringLauncher (`Builds 63–65`)

1. **Phase A — Dedicated Built-in Widget & Buddy Settings (`Build 63` / `v0.9.44`):**
   - Added `BuiltinWidgetType.BUDDY_PLAYGROUND` (`default 3×2`, resizable, stack & shelf compatible inside `WidgetStackCard` / `LeftShelfPage`) rendered with BoringLauncher's active surface/frosted theme.
   - Synced Coffee Tracker increments & resets with `BuddyRuntime`.
   - Added **Settings → Buddy Companion** subpage in `LauncherSettingsSheet` (`BuddySettingsSection.kt`: mode selector, animation frequency, Rainy-day / occasion toggles & custom dates, Shake opt-in switch defaulting `OFF`, gesture legend).
2. **Phase B — Unified Size Slider, Coffee Reactions, True Behind-Widget Hiding & Hide & Peek Polish (`Builds 64–65` / `v0.9.45`–`v0.9.46`):**
   - **Widget-Bounds Peeking (`BuddyCoverRect`):** Converts placed Home widget/folder cells in `HomeGridPage` into cover rectangles passed to `BuddyPersonalityEngine` so `MISCHIEF_HIDE_PEEK` targets left, right, top, and full-width bottom edges (`rectB`) of real placed widgets and slides out past their borders.
   - **True Behind-Widget Layering:** Hoisted `BuddyHomeRoamState` in `HomeShellScreen` and split `BuddyRoamLayer` into a behind-items layer inside `HomeGridPage` (drawn before widget/icon cards so built-in & 3rd-party widgets naturally cover Buddy's tucked body while his peeking side remains clickable) and a front layer above items for `IDLE`, `WANDER`, `CELEBRATE`, and `PICKED_UP` drag.
   - **Explicit Hide & Peek Controls (`Build 65`):** Added dedicated **`Hide & Peek`** personality mode (`BuddyBehaviorMode.HIDE_PEEK`), `FORCE_PEEK` immediate signal (`BuddyRuntime.triggerHideAndPeekNow`), and **"Sneak Behind a Widget Now"** / **"Sneak Behind a Home Widget Now"** buttons in `BuddySettingsSection` and `WidgetActionSheet` (automatically enabling `Home screen roaming overlay` and closing the sheet).
   - **In-Widget Cover & Direct Coffee Tile Sync:** Added `BuddyInWidgetCornerCover` inside `BUDDY_PLAYGROUND`, plus `COFFEE_INCREMENTED` (`CELEBRATE`) / `COFFEE_DECREMENTED` (`COFFEE_OFFENDED_EMPTY` sad grumpy reaction with teardrop) wired across both `CoffeeTrackerManageDialog` and direct Home tile taps/undos (`CoffeeTrackerWidget.kt`).
   - **Unified Enlarged Size (`128.dp` Base):** Added shared `BuddySizeControl` (`75%–165%` stepper + `80%/100%/125%/150%` presets) across **Settings → Buddy Companion** and `WidgetActionSheet` so both `BUDDY_PLAYGROUND` widget and free-roam overlay render identically.
