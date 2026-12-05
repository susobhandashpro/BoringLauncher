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
- **No Universal Search:** Intentionally omitted to keep the drawer fast and uncluttered.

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
