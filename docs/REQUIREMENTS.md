# Custom Android Launcher — Requirements Specification

**Status:** v1.0 — Core UX & Phase 0 Decisions Locked  
**Target OS:** Android 14+ (API 34+)  
**Form Factors:** Phones & Tablets (true adaptive layouts)

---

## 1. Core Principles

- **Minimalist by default:** Clean home screen, low visual clutter, fast muscle-memory navigation.
- **Intuitive first, progressive depth:** Keep interactions simple and discoverable; ship basic features first and layer advanced customization in later phases so settings never feel overwhelming.
- **No rush / phase-by-phase:** Build, test, and refine each phase cleanly on both phone and tablet.

---

## 2. Locked Product Decisions

### A. Home Screen, Dock & Tablet Adaptation
- **Home Paradigm:** Classic **multi-page horizontal grid + persistent dock**.
- **Long-Press Empty Home Screen:** Opens **Launcher Settings** (and quick home customization actions).
- **App Drawer Trigger:** **Swipe up** from the home screen.
- **Phone vs. Tablet Layouts:** True adaptive tablet layout rather than a stretched phone grid:
  - **Phone dock:** Up to **5 icons**.
  - **Tablet dock:** Up to **8 icons**, with tablet-appropriate grid density and landscape/multi-column awareness.
- **Multi-Device Backup & Restore *(Later Phase)*:** Export and import layouts (phone & tablet profiles), folders, categories, theme settings, and snapshots via portable JSON.

### B. App Drawer, Categorization & Hidden Apps
- **Default A–Z View:** Grouped by letter sections (`A`, `B`, `C`...) with **top navigation/filter strips**.
- **Categorized View:** **Category names placed at the bottom** for comfortable thumb reach; **auto-seeded from Android app categories** (`ApplicationInfo.category`) and **fully customizable** by the user (create, rename, reorder, reassign apps).
- **Hidden Apps:** Ability to hide rarely used/bloat apps from the drawer (basic hide toggle first; optional biometric gate later).
- **App Search (approved 2026-12-05):** A thumb-reachable drawer field searches visible, non-private app names and custom labels, without web results. Hidden apps and Private Space do not appear in this search. This supersedes the original no-search decision; universal/web search remains out of scope.

### C. Folders & Icon Customization
- **Folders (Home Screen):**
  - **Custom Folder Cover:** Standard icon preview, **minimalist glyph**, or **custom icon**.
  - **Dual Manual Grid Resizing:** Resize **both** the **home-screen folder footprint** (e.g., 1×1 up to larger custom grid spans) and the **open folder popup grid** (custom rows × columns).
- **3rd-Party Icon Packs + Default Themed Mode:**
  - Discover and apply installed Android icon packs, plus per-app icon overrides.
  - Default mode supports optional Material You / monochrome themed icons.
- **Icon Shape & Size:** Configurable icon mask shapes and scaling.
- **Font Shape & Size:** Configurable typefaces and text size scaling (plus optional label hiding).

### D. Surface Styles & Theme
- **Default Aesthetic:** **Minimalist** (clean, crisp, low-clutter surfaces).
- **Selectable Style Presets:** Option to switch between **Minimalist** (default), **Material** (Material You wallpaper-tinted surfaces), and **Frosted** (translucent/blurred glass surfaces).

### E. Gestures & Long-Press Actions
- **Double-Tap Empty Home Space:** Lock screen via opt-in `AccessibilityService` (`GLOBAL_ACTION_LOCK_SCREEN`), preserving fingerprint/face unlock.
- **App Long-Press Menu:** Native Android dynamic/static app shortcuts + quick launcher actions (Edit icon/label, Categorize, Hide, App Info, Uninstall).
- **Swipe Gestures:** Swipe up for drawer, swipe down for notification shade; advanced icon/folder swipe-up secondary actions layered in later.

### F. Wallpaper Engine (Intuitive & Optional — Later Phase)
- **Source:** User-selected **local image folder** via Storage Access Framework (`OPEN_DOCUMENT_TREE`).
- **Two Simple Modes:** **Day / Night** schedule and **Interval rotation** (kept intentionally simple).
- **Targets:** **Home screen** and **Lock screen**, with optional subtle legibility scrim.

### G. Widgets & Notifications
- **3rd-Party & System Widgets:** Full `AppWidgetHost` support (`ACTION_APPWIDGET_BIND`, resizing on phone & tablet).
- **Built-In Theme-Synced Widget Library** (matches launcher font, surface style, and colors):
  1. **Clock Widget:** Digital and Analog styles; tapping opens the **system Clock app**.
  2. **Quick Actions Pane:** **Torch** (flashlight), **Android System Settings**, and **Lock Screen**.
  3. **Scribble Pad:** **Typed quick notes** directly on the home screen, **persisted across system restarts and lock/unlock cycles** (basic typed notes first; optional sketching only if desired later).
  4. **Notification Stack *(Future / Later Phase Widget)*:** Active + persisted past notifications directly on the home screen; tapping opens the target app / notification action, paired with **notification dots** on icons.

---

## 3. Android 14+ Technical Foundation

- **Biometric-Safe Lock:** `AccessibilityService` (`GLOBAL_ACTION_LOCK_SCREEN`).
- **Icon Pack Visibility:** `<queries>` intent filters in `AndroidManifest.xml`.
- **3rd-Party Widgets:** `AppWidgetHost` + `ACTION_APPWIDGET_BIND` + `SizeF` responsive sizing.
- **Local Wallpaper Folder:** SAF `OPEN_DOCUMENT_TREE` + `takePersistableUriPermission()` + `WorkManager`/`AlarmManager`.
- **Torch State Sync:** `CameraManager.setTorchMode` + `TorchCallback`.
- **Notification Dots & Stack:** `NotificationListenerService` + Room persistence for past notification history.
- **System UX:** Edge-to-edge system bars, predictive back gesture, and `WindowSizeClass` for phone/tablet layouts.


## 2026-12-05 — Approved premium and drag enhancement contract (Build 2)

Status: implemented and Debug packaged; functional acceptance is pending owner decision. The owner explicitly requested no testing yet. Builds and package inspection are delivery work, not runtime or test evidence.

- **PD-01 — Complete cross-page drag:** Apps, folders, built-in widgets and hosted widgets must retain the drag while each edge-triggered page transition completes. A 360ms edge dwell initiates a 300ms full-page move; another page requires a 520ms cooldown plus a fresh dwell. The shelf is excluded as a destination. Retain the source page in composition, separate pages by 16dp, show the destination label/edge cue and suppress drop highlights during motion. A release during motion waits for a settled destination; cancellation saves no placement and leaves no fractional page offset. Boundaries must not loop or skip pages.
- **PD-02 — Drawer clarity:** Add visible-app-only local search with full-name results and an empty state; keyboard appears only on focus. Back clears the query before closing the drawer. Two-line grid labels default on; optional Compact drawer labels restores one line. Preserve each category scroll position while switching during an open drawer session.
- **PD-03 — Preserve owner organization:** Existing categories are owner-created; Other intentionally holds uncategorised apps. Do not re-seed, infer new assignments, automatically recategorize or modify category data. Consolidate category management in an overflow menu, retaining edit/delete confirmation and batch organizer flows. Remember Other as well as named category selection. The selected rail item shows its name even in icon-only mode.
- **PD-04 — Five distinct materials:** Minimalist uses quiet matte treatment; Material uses a neutral canvas and dynamic accents; Fluid Expressive retains expressive shapes with calmer background colour; Frosted uses a stronger smoke layer and finer directional rims; Neon retains obsidian/glow with reduced intensity and no perpetual rim animation. Non-glass drawer surfaces must separate apps from readable home content. Preserve selected font, icon packs, dock overrides and layout.
- **PD-05 — Reversible appearance controls:** Surface Aesthetic provides a theme-local home/drawer sample composition on a shared backdrop, with explicit Apply/Cancel. Preview selection does not persist until Apply; it does not reset other preferences. Samples represent composition/material and are not screenshots of the owner's exact layout. Add Reduced effects to disable glass blur and shared press/shape animation effects. System animation disablement also enables this path.
- **PD-06 — Home/menu finish:** Move add-page into page-indicator options; preserve long-press empty-home settings and Grid & Gestures page count. Quiet the page-indicator frame. Remove the package identifier from the routine app-action header; retain App Info. Keep native haptics at meaningful actions. Alphabet navigation exposes accessibility actions for each letter, retaining a 48dp touch region.

### Acceptance deferred, not passed

Cross-page drag/release/cancel in both directions for icons, folders, multi-cell built-in and hosted widgets; repeated traversal and first/last-page limits; collision/drop-footprint behavior; drawer search and IME/Back; category persistence/scroll; five aesthetics on bright/dark/busy wallpapers; Apply/Cancel; font/display scaling; TalkBack; frame timing; signer/data continuity after the upgrade. No unit/UI tests, lint, benchmarks or interactive phone checks were run for Build 2.

### Delivery boundaries

Approved: implementation, documentation, current-model substitution, Debug build and in-place Pixel 6a installation. Not authorized: commits, pushes or publication. Never uninstall/clear storage to resolve a signer issue. No database schema migration or category-assignment migration is part of this release.


## 2026-12-05 — v0.2.1 Build 3: Frosted correction and reference-inspired clocks

**Scope:** Requested owner corrections to Build 2, plus the owner's explicit clarification that analog additions should be modern/funky rather than conventional fine-line watch faces. Implementation/build/install remain authorized; tests and interactive validation remain deferred.

- **B3-01 Frosted:** Replace Build 2's high-opacity charcoal/slate card gradient and dark card/badge tokens with a light pearl film that transmits wallpaper colours. Preserve the liked dock material. Shared widget/folder/drawer/shelf card surfaces inherit this treatment; clock and theme-default folder backgrounds also use the wallpaper-aligned frosted layer. Preserve explicit custom/transparent folder backgrounds and dedicated clock finishes. Low-effects uses the solid Material surface with matching theme ink.
- **B3-02 Settings:** Move Compact drawer labels inside Font & Labels, preserving the setting value and callback.
- **B3-03 Search spacing:** Add a 16dp bottom inset beneath the drawer app-search field; retain system-bar and IME padding.
- **B3-04 Organizer:** Organize Categories uses a 98.5%-opaque surface and onSurface/onSurfaceVariant text, separated from wallpaper colour and detail. Assignments and custom categories remain unchanged unless the owner explicitly saves edits.
- **B3-05 Digital faces:** Add Dayline (outline weekday with a transparent horizontal break and live time/date), Bold Day, Soft Digits, Serif Time and Handwritten. Respect 12/24h selection, theme colours, transparent-background setting and available widget dimensions. Do not display fake weather.
- **B3-06 Analog faces:** Add Bold Dial (oversized numerals/split colour), Orbit Pop (open arcs/satellite marker), Jelly Bloom (scalloped/petal silhouette), Memphis Pop (tilted rounded tile/asymmetric numerals). Chunky capsule hands retain real hour/minute indication. Existing clock styles/config names are preserved; new named styles appear automatically in digital/analog selectors and previews.
- **B3-07 Delivery:** versionName 0.2.1 / versionCode 3, same application ID and debug signer, universal Debug APK and in-place Pixel 6a install. No uninstall, data clear, schema change, commits or pushes.

**Owner-reported acceptance:** Dragging widgets/folders across home screens worked in Build 2. This is owner evidence, not an agent-run test. The cross-page paging implementation is unchanged in Build 3.

**Acceptance pending:** Owner review of lighter Frosted material on their wallpaper; organizer readability; settings/search spacing; all new clocks at short/wide/square sizes, font scales and transparency; 12/24h and midnight/date changes. Automated tests, lint, screenshots, phone interaction and performance checks have not been run for this release.


## v0.2.2 Build 4 — Shared surface roles, crisp text and photo controls

**Requested / implemented:**
- **B4-01:** Reuse three application roles: popup-style glass panel, subdued Cancel-style inactive/second-layer control, and strong selected control. `LauncherSurfaceRoles.kt` owns paired inactive/selected ink, border and field/placeholder colours; shared action pills, drawer modes/fields, organizer category/filter/app rows and icon choices reuse them. Inactive is distinct from disabled.
- **B4-02:** Remove the global Frosted text shadow and home/Shelf/native Dayline shadows. Clock-picker labels, organizer Assigned/Uncategorized sublabels and placeholders use crisp text; active and inactive fills are paired with appropriate ink. Save/Create is a plain text action without shadow.
- **B4-03:** Shelf/folder/built-in-widget panels use the shared Frosted treatment. Home panels use a nearly opaque preblurred wallpaper crop when available, preventing sharp wallpaper geometry from leaking behind type. Where external wallpaper pixels are blocked by Android, they use a soft wallpaper-colour gradient with controlled luminance, not a claimed live blur. Shelf inner rows/tiles use the quieter Cancel-style second layer. Dock material, explicit transparent backgrounds and third-party provider rendering are retained.
- **B4-04:** No page-indicator background. Drawer arrow has a compact visible capsule inside a 48dp clickable area. Build/version text is the final settings item.
- **B4-05:** Expand the existing Material Icons Extended category library from 16 to 48 real vector choices. Add search and a bounded scrolling picker; retain every existing icon key and category assignment. Dialog contents can scroll on smaller screens.
- **B4-06:** Photo Slider: single-tap left half goes to previous, right half to next, wrapping around. Double-tap opens the current content URI through ACTION_VIEW with temporary read permission. A missing viewer shows a message. Existing long-press/drag handling is retained. Slide transitions follow navigation direction.
- **B4-07:** Slide Duration adds `0s · Manual`; zero survives JSON round-trip and prevents the timer from starting. Nonzero intervals retain 3–60s bounds. Manual image changes restart the dwell when autoplay is enabled; empty folders retain their chooser action.
- **B4-08:** v0.2.2/versionCode 4; Debug build, in-place Pixel 6a install, docs, commit and push are authorized by the owner. Current-model substitution continues. Automated tests/lint/interactive validation remain explicitly deferred.

**Protected:** Owner-created categories, intentional Other bucket, saved labels/icons/fonts, layouts, notes, widget bindings and photo SAF grants. No schema reset, data clear, uninstall or automatic recategorization. Existing named clock configurations retained. Cross-page drag fix retains owner-reported widget/folder acceptance from Build 2; Build 4 appearance/interaction acceptance is not claimed.

**Pending owner acceptance:** Crisp home/Shelf/clock-picker/organizer text; inactive/selected contrast and search placeholders; glass and second-layer surfaces against wallpapers; 48-icon search/selection and smaller-screen dialog scrolling; settings footer and home-control sizing; photo previous/next/double-tap external-viewer permissions/zero-duration behavior. Existing PhotoSliderConfig test assumptions around a minimum duration may need revision when test authoring/execution is authorized. No tests were added or run in this delivery.

---

## v0.3.0 Build 5 — Drawer UI Refinements & Minimal Mode (`2026-12-06`)

**Status:** Implemented, 29/29 JVM unit tests passing, Debug APK (`v0.3.0` Build `5`) installed in-place & UI-verified on Pixel 6a, and committed/pushed to `origin/main`.

- **Drawer refinements:** Bordered rounded Save/Create confirm pill in `CategoryNameDialog`, concentric segmented capsule/tab corners (`24dp` / `20dp` or `14dp` / `10dp` flat Material) in `DrawerTopHeader`, and surface-role rounded three-dot trigger & rounded `DropdownMenu` in drawer Categories view.
- **MM-01–MM-06 Minimal Mode:** Independent `LauncherMode` and `MinimalPreferences` preserving all regular layouts, dock, folders, categories, and `SurfaceStyle`; entry from Regular Settings (top action + Surface Aesthetic) and exit via `Return to Regular Launcher`. Pure AMOLED black Dark & eggshell cream-white Light matte palettes with restrained orange accent; four-screen tab-only compact pill dock (`Clock`, `Essentials`, `Apps`, `Focus`); `MM-02` digital clock/week strip, Media/Ring rotary dial & Ring/Vibrate/Silent synced with `AudioManager`; `MM-03` 6/9 Essentials, 7-seg monotonic Stopwatch + Laps, Torch/Settings/Calculator; `MM-04` deduplicated active notification stack + A–Z app list; `MM-05`/`MM-06` Light/Dark switcher, local-timezone today usage stats, timed Focus hiding Screens 1–3 behind a non-tappable `"Focusing"` status pill and semantically concealing notifications until explicitly revealed.

## Frosted material refinement — v0.6.7 Build16 (2026-12-09)

Status: implemented, Release-installed and owner-approved for main integration.

- **FG-01 — Reference-led material:** Use the owner-supplied slider-track and backdrop-diffusion references: preserve soft spatial wallpaper colours through blur with thin film/rims; avoid uniform grey/black slabs. Prepare light/dark tone-compressed material from retained source pixels off the UI draw path.
- **FG-02 — Coherent foreground:** Choose one material/ink polarity across the whole wallpaper, with a luminance dead band. Moving/resizing a widget/folder must not flip its own light/dark identity. Propagate foregrounds into nested controls and default text. No text shadows or halos.
- **FG-03 — Reactive wallpaper state:** Manual/scheduled/provider updates and cached-source restoration publish source, prepared materials, palette and applied dim together. Coalesce callbacks and suppress stale sync publication. Home dim is applied once before material compression; changing dim rebuilds from retained source automatically.
- **FG-04 — Protected behavior:** Preserve the current layout, categories, data, signing identity, other aesthetics and usage calculations. No new network/storage/accessibility permissions. Source references/captures remain local and ignored.
- **FG-05 — Evidence:** Signed Release build/package/signature/primary-profile install and focused current-screen inspection completed. Owner accepted the result and authorized merge. Broad rotation validation and automated solver/material tests remain deferred; no universal wallpaper acceptance is claimed.

Exact material constraints and reference mapping are recorded in AGENTS.md and docs/NEXT-BUILD-CHECKLIST.md. Latest artifact evidence is in docs/PHASE-LOG.md.
## NP-08 — Light-glass translucency correction (2026-12-10)

Implemented and owner-accepted in v0.6.8/code16 on `fix/light-frost-translucency`. Preserve blurred wallpaper colour/shape in the light treatment with dark crisp text, no shadows, and no change to accepted dark glass. Shared light brightness floor .28 and .008 film are paired with stronger #20252B secondary/tertiary ink and thinner light decoration/container/fallback layers. Renderer and residual veil use the same floor so contrast protection does not re-whiten the material. Keep automatic source/dim/snapshot handling and all unrelated functionality unchanged.

Owner requested code16 retained for the patch; source commit/push authorized after visual review. Formal release/main merge not requested in this handoff. Earlier deferred automated coverage remains deferred. NP01–NP07 are planned requirements, not implemented by NP-08. See NEXT-BUILD-CHECKLIST and PHASE-LOG for the acceptance record and exclusion of old screenshot5.

## NP01–NP07 implementation status — 2026-12-10

Implemented for v0.7.0/code17; runtime acceptance is pending. Measured compact widgets and font-scale breakpoints; semantic haptics and restrained press responses; inline Next completion/errors; local favourites and Previous; interruptible drawer/folder/Back progress; discoverable launcher-settings icon; full-screen category/detail settings with retained handlers and build footer last. Existing nine category names reuse the control grouping; no new visual palette. Private image history is bounded to current/previous plus24 favourites within64MiB and excluded from JSON backup. External ID changes invalidate unavailable current history while retaining favourites. Preserve accepted NP08, existing data, offline permissions and usage calculations. Installation, tests/lint, commit/push/merge are deferred. Full decisions and pending acceptance: [NEXT-BUILD-CHECKLIST.md](NEXT-BUILD-CHECKLIST.md).
