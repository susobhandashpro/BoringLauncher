# BoringLauncher — Biometric-Safe Double-Tap Screen Lock Plan

**Status:** Proposed implementation plan  
**Target Package:** `com.susobhandash.boringlauncher` (`minSdk = 34`, `targetSdk = 36`)  
**Goal:** Enable instant double-tap-to-lock on the home screen while **preserving fingerprint/face unlock** and **keeping Google Pay (GPay) / banking / UPI apps working**, without root, without a paid Play Console account, and without leaving Developer Options or USB Debugging enabled.

---

## 1. Problem Summary & Current Baseline

In the current codebase (`BoringAccessibilityService.kt`, `ScreenLockPlanner.kt`):
- **`DevicePolicyManager.lockNow()`** (`ScreenLockBackend.DEVICE_ADMIN`) locks immediately and does not disturb payment apps, **but** Android's `DevicePolicyManagerService` marks the lock as requiring strong auth (`PIN`/`pattern`), disabling fingerprint/face unlock on the next unlock.
- **`AccessibilityService.GLOBAL_ACTION_LOCK_SCREEN`** (`ScreenLockBackend.ACCESSIBILITY`) is the only unprivileged, non-root Android API that locks the screen immediately while **preserving biometrics**.
- **Conflict with payment apps:** Payment and banking SDKs inspect enabled Accessibility Services (`AccessibilityManager.getEnabledAccessibilityServiceList()`) and their installer source (`PackageManager.getInstallSourceInfo()`). Leaving `BoringAccessibilityService` continuously enabled in a sideloaded (non-Play-Store) APK causes GPay and banking apps to block payments.

---

## 2. Step 0 — Mandatory 30-Second Pre-Flight Check

Before writing code, verify which check your target payment app(s) enforce:

1. Ensure the **signed Release APK** (`:app:assembleRelease`) is installed (never test GPay on a `debug` build; see `docs/NEXT-BUILD-CHECKLIST.md`).
2. Keep `BoringLauncher` set as the default Home app, and turn **`BoringAccessibilityService` OFF** in Android Settings → Accessibility.
3. Open GPay / your banking / UPI apps and check whether they work.

- **Outcome A (Payment apps work when Accessibility is OFF):** The apps check **currently enabled** Accessibility Services. Proceed with **Section 3 (Ephemeral On-Demand Accessibility Lock)**.
- **Outcome B (Payment apps still block when Accessibility is OFF):** A banking SDK is statically scanning installed sideloaded APKs' manifests for `BIND_ACCESSIBILITY_SERVICE`. See **Section 6 (Static-Scan Fallbacks)**.

---

## 3. Architecture: Ephemeral On-Demand Accessibility Lock (`WRITE_SECURE_SETTINGS`)

Instead of leaving `BoringAccessibilityService` permanently enabled, grant `BoringLauncher` `WRITE_SECURE_SETTINGS` once via ADB, then turn Developer Options and USB Debugging back off.

When the user double-taps to lock:
1. `LauncherSystemActions` marks an in-process ephemeral-lock flag and enables `BoringAccessibilityService` in `Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES` (preserving any other active Accessibility Services).
2. `BoringAccessibilityService.onServiceConnected()` sees the ephemeral-lock flag, skips `CapsuleRuntime.attachAccessibility(this)`, executes `performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)`, and immediately calls `disableSelf()` (~100 ms later) to remove itself from `ENABLED_ACCESSIBILITY_SERVICES`.
3. A 1,000 ms failsafe cleanup strips `BoringAccessibilityService` back out of `ENABLED_ACCESSIBILITY_SERVICES` in case `onServiceConnected()` fails to bind in time.

**Result:** The Accessibility Service is active for ~100 ms only while the screen turns off, and is already disabled before you unlock with your fingerprint and open a payment app.

---

## 4. Planned Code & Configuration Changes

### 4.1 `app/src/main/AndroidManifest.xml`
Declare `WRITE_SECURE_SETTINGS` so `adb shell pm grant` is permitted by PackageManager (without this manifest declaration, `pm grant` throws `SecurityException`):

```xml
<uses-permission
    android:name="android.permission.WRITE_SECURE_SETTINGS"
    tools:ignore="ProtectedPermissions" />
```

*(Note: `BoringLauncher` keeps a single `<service android:name=".system.BoringAccessibilityService" ...>` entry so Android Accessibility Settings stays uncluttered.)*

### 4.2 `app/src/main/res/xml/accessibility_service_config.xml`
Explicitly keep gesture injection and window-content retrieval disabled:

```xml
<?xml version="1.0" encoding="utf-8"?>
<accessibility-service xmlns:android="http://schemas.android.com/apk/res/android"
    android:accessibilityFeedbackType="feedbackGeneric"
    android:accessibilityFlags="flagDefault"
    android:canPerformGestures="false"
    android:canRetrieveWindowContent="false"
    android:description="@string/accessibility_service_description" />
```

### 4.3 `core/model/ScreenLockPlanner.kt`
Update `ScreenLockBackend` and `ScreenLockPlanner.resolveLockBackend(...)` so biometric-safe ephemeral Accessibility takes priority when `WRITE_SECURE_SETTINGS` is granted (even if Device Admin happens to be active from an earlier setup):

```kotlin
enum class ScreenLockBackend {
    ACCESSIBILITY,
    EPHEMERAL_ACCESSIBILITY,
    DEVICE_ADMIN,
    NONE
}
```

Resolution order:
1. `isAccessibilityActive` → `ACCESSIBILITY` (already connected manually; do not disable on lock)
2. `hasWriteSecureSettings` → `EPHEMERAL_ACCESSIBILITY` (enables briefly, locks, disables self)
3. `isDeviceAdminActive` → `DEVICE_ADMIN` (fallback; locks immediately, requires PIN/pattern on unlock)
4. Else → `NONE`

### 4.4 `system/BoringAccessibilityService.kt` (`BoringAccessibilityService` & `LauncherSystemActions`)

#### Ephemeral Lock State & `BoringAccessibilityService`
- Add a thread-safe ephemeral lock coordinator (e.g., `@Volatile` / `AtomicBoolean` `pendingEphemeralLock` in `BoringAccessibilityService.Companion`):
  - In `onServiceConnected()`:
    - If `pendingEphemeralLock.compareAndSet(true, false)` is true:
      - Do **not** attach `CapsuleRuntime.attachAccessibility(this)`.
      - Call `performGlobalAction(GLOBAL_ACTION_LOCK_SCREEN)`.
      - Post a ~100 ms main-looper runnable calling `disableSelf()` (giving the `performGlobalAction` binder IPC time to complete cleanly before unbinding).
      - Do **not** call `disableSelf()` if the user manually enabled Accessibility (i.e., `pendingEphemeralLock` was `false`).
    - Otherwise (manual enable): keep existing `activeInstance = this` and `CapsuleRuntime.attachAccessibility(this)` behavior unchanged.

#### `LauncherSystemActions` Helpers
- `hasWriteSecureSettings(context: Context): Boolean`  
  `context.checkSelfPermission(Manifest.permission.WRITE_SECURE_SETTINGS) == PackageManager.PERMISSION_GRANTED`
- `lockViaEphemeralAccessibility(context: Context): Boolean`:
  1. Check `hasWriteSecureSettings(context)`.
  2. Read `Settings.Secure.getString(resolver, Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES)`.
  3. Parse colon-separated components cleanly (`split(':').filter { it.isNotBlank() }`) so existing Accessibility Services are never lost.
  4. Set `pendingEphemeralLock.set(true)` (and track whether `BoringAccessibilityService` was already listed).
  5. If not already listed, append `ComponentName(context, BoringAccessibilityService::class.java).flattenToString()`, write `ENABLED_ACCESSIBILITY_SERVICES`, and write `Settings.Secure.ACCESSIBILITY_ENABLED = 1`.
  6. Schedule a 1,000 ms failsafe on the main `Handler` that clears `pendingEphemeralLock` and removes *only* `BoringAccessibilityService` from `ENABLED_ACCESSIBILITY_SERVICES` (setting `ACCESSIBILITY_ENABLED = 0` only if the remaining list is empty) in case binding failed or timed out.
- Update `LauncherSystemActions.lockScreen(context)` to dispatch `ScreenLockBackend.EPHEMERAL_ACCESSIBILITY` via `lockViaEphemeralAccessibility(context)`.

### 4.5 Settings UI (`ui/settings/LauncherSettingsSheet.kt` / lock setup dialog)
- Surface the lock backend status clearly in Gesture / Double-Tap Lock settings:
  - **Biometric-safe lock ready (On-Demand)** when `hasWriteSecureSettings(context)` is true (even with Accessibility showing OFF in Android Settings).
  - Setup hint displaying the one-time ADB commands if the user wants biometric-safe locking without keeping Accessibility continuously enabled.
  - Keep existing Device Admin toggle as a zero-ADB fallback (explicitly noting PIN/pattern is required on next unlock).

---

## 5. One-Time Device Setup & Verification Checklist

### One-Time ADB Setup (No Root, No Ongoing ADB)
1. Install the signed **Release** APK (`./gradlew :app:assembleRelease`).
2. Temporarily enable **Developer Options → USB Debugging** on the Pixel and run:
   ```powershell
   adb shell pm grant com.susobhandash.boringlauncher android.permission.WRITE_SECURE_SETTINGS
   adb shell appops set com.susobhandash.boringlauncher ACCESS_RESTRICTED_SETTINGS allow
   ```
3. **Turn OFF USB Debugging and Developer Options.** Both grants persist across reboots.

### Verification Gates
- [ ] Unit tests for `ScreenLockPlanner` covering all combinations of `isAccessibilityActive`, `hasWriteSecureSettings`, and `isDeviceAdminActive`.
- [ ] `:app:assembleRelease` succeeds and installs cleanly on device.
- [ ] Double-tap on empty home screen locks immediately (~100–200 ms).
- [ ] Fingerprint / face unlock works normally on the lock screen (no forced PIN prompt).
- [ ] Immediately after unlocking, **Settings → Accessibility** shows `BoringLauncher` as **Off**.
- [ ] **GPay / banking / UPI apps** open and pass security checks with Developer Options OFF.
- [ ] Existing Accessibility Services (e.g., password manager autofill / TalkBack), if enabled, remain intact across lock cycles.
- [ ] Rapid double-tap / lock → unlock → lock cycles do not leave `BoringAccessibilityService` stuck enabled.
- [ ] Reboot phone and verify `WRITE_SECURE_SETTINGS` persists and double-tap lock still works.

---

## 6. Fallbacks If Step 0 Shows Static Manifest Scanning (Outcome B)

If a specific payment/banking app still blocks `BoringLauncher` even when `BoringAccessibilityService` is completely **OFF**:

1. **Test Play Store installer attribution (only effective against naive `getInstallerPackageName()` checks):**
   ```powershell
   adb install -i com.android.vending -r app\build\outputs\apk\release\BoringLauncher.apk
   ```
   *(Does not bypass `getInstallSourceInfo().initiatingPackageName` or Play Integrity certificate checks.)*
2. **Remove `<service ... BoringAccessibilityService>` from `AndroidManifest.xml` and use `DevicePolicyManager.lockNow()`:**  
   Passes all payment apps with zero Accessibility footprint, at the cost of disabling biometric unlock after a software lock.
3. **Rooted device alternative (`su -c input keyevent 223`):**  
   Calls `KEYCODE_SLEEP` directly with no `AccessibilityService` in the manifest, instant lock, and full biometric unlock (requires root + Play Integrity/denylist hiding).
