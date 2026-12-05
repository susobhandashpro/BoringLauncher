# BoringLauncher

Minimalist, intuitive, deeply customizable Android 14+ launcher for phones and tablets.

- **Package:** `com.susobhandash.boringlauncher`
- **Target:** Android 14+ (API 34+), Phone & Tablet
- **Current Debug:** `v0.3.0` — Build `5` (3 drawer UI refinements + 4-screen Minimal Mode & timed Focus; 29/29 unit tests passing, installed & verified in-place on Pixel 6a)
- **Status:** Phases 0–6B + Minimal Mode (`v0.3.0` Build `5`) Complete — Ready for Notification Badges & Export/Import Backup

## Documentation

- [Requirements Specification](./docs/REQUIREMENTS.md)
- [Phased Build Roadmap](./docs/ROADMAP.md)
- [Phase-Wise Change Log](./docs/PHASE-LOG.md)
- [Next Build & Phase Checklist](./docs/NEXT-BUILD-CHECKLIST.md)


## Build 2 refinement

Local app search, readable drawer labels, quieter category management, theme previews with Apply/Cancel, refined materials and Reduced effects. Edge dragging now uses complete page transitions with explicit separation and deferred drop resolution. Existing custom categories and Other assignments are preserved. See [Requirements](docs/REQUIREMENTS.md) for PD-01–PD-06 and [Phase Log](docs/PHASE-LOG.md) for implementation/delivery status. Automated and interactive acceptance remain pending; no commit/push is part of this delivery.


## Build 3 visual follow-up

Lighter pearl Frosted cards with the dock finish preserved, Compact drawer labels inside Font & Labels, search bottom spacing and near-opaque category organization. Adds five reference-inspired digital faces and four modern/funky analog faces. Build 2 cross-page drag remains unchanged and was reported working by the owner. See B3-01–B3-07 in the requirements and phase log. Testing remains deferred.


## Build 4 refinement

Shared popup-style glass, quiet Cancel-style controls and selected states; crisp typography and placeholders; 48 searchable Material category icons; unframed home page dots, a compact drawer arrow and settings build footer. Photo Slider supports previous/next by left/right tap, double-tap image viewing and 0-second manual mode. The owner authorized commit/push; testing and visual/runtime acceptance remain deferred. See B4-01–B4-08 in the requirements and phase log.

## v0.3.0 Build 5 — UI Refinements & Minimal Mode (`2026-12-06`)

Adds the three drawer UI refinements (bordered Save/Create pill, concentric A–Z/Categories tab geometry, and rounded Category overflow trigger/popup) plus the reversible four-screen Minimal Mode shell (`MinimalShell`): pure AMOLED black (Dark) and eggshell cream-white (Light) themes with restrained orange accent, Clock & Sound (week strip, Media/Ring rotary volume dial, Ring/Vibrate/Silent selector), Essentials & Tools (6/9 slots, 7-segment monotonic Stopwatch with Laps, Torch/Settings/Calculator), Apps & Notifications (deduplicated active stacks + typographic A–Z list), and Appearance, Today's Usage & timed Focus with semantically concealed notifications and a non-tappable Focusing status pill. See [MINIMAL-MODE-PLAN.md](docs/MINIMAL-MODE-PLAN.md) and [PHASE-LOG.md](docs/PHASE-LOG.md).
