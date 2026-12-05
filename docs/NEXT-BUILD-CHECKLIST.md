# BoringLauncher — Next Build & Phase Checklist

Living backlog for upcoming builds. Add items here as you test on your device, and select which items to tackle at the start of the next build.

---

## Immediate Testing / Next Build Candidates (Device Verification & Quick Wins)
- [ ] On-device smoke test of Debug APK (`app-debug.apk`) on Android 14+ Phone & Tablet (or emulator)
  - [ ] Verify Frosted live backdrop blur + Folder hero open/close animation feel smooth at 120Hz
  - [ ] Verify Drag-from-Drawer onto Home Folder & Home empty slots across both pages
  - [ ] Verify 3rd-party widgets with **Transparent Background** toggle enabled across your installed widgets
  - [ ] Verify Separate Home vs. Drawer Icon Pack switching (including Icon Pack Studio packs)
  - [ ] Verify Clock widget styles (all 5 Digital & 5 Analog faces) across different grid footprints (`2x1`, `2x2`, `4x2`)
- [ ] Optional: Replace deprecated Compose `rememberModalBottomSheetState(skipPartiallyExpanded = true)` calls in `CategoryOrganizerSheet.kt` and `WidgetPickerSheet.kt` and `onActivityResult` in `MainActivity.kt` cleanly

---

## Phase 6 — Notification Stack, Awareness & Portable Backup *(Planned)*
- [ ] **Notification Integration (`NotificationListenerService`):**
  - [ ] Opt-in listener service + permission setup flow in Settings
  - [ ] Notification dots / unread badges on Home, Dock, Folder, and Drawer icons
  - [ ] **Notification Stack Built-In Widget:** Live active + persisted notification history card on Home; tap launches target app/notification action; supports Transparent Background
- [ ] **Portable Export / Import Backup:**
  - [ ] Versioned JSON export via SAF (`CREATE_DOCUMENT`) covering Phone & Tablet grids, Dock config, Folders/items, Categories, App overrides, Scribble notes, and Theme/Wallpaper preferences
  - [ ] JSON import (`OPEN_DOCUMENT`) with validation & graceful handling for uninstalled apps
  - [ ] Optional quick local layout snapshots (save/restore snapshot before experimenting)
- [ ] **Advanced Optional Polish:**
  - [ ] Optional Biometric Gate (`BiometricPrompt`) for opening the **Hidden Apps** view
  - [ ] Optional lightweight swipe-up secondary launch actions on Home/Dock icons or folders
  - [ ] Release signing config setup via external untracked `keystore.properties` (for local release APK & Play/GitHub release readiness)

---

## User-Added Requests for Next Build
*(Share items during review and they will be appended here.)*
- [ ] *(Ready for your next list of tweaks / features)*
