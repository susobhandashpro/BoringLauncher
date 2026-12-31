# Privacy Policy — BoringLauncher

BoringLauncher (along with its companion offline modules **BoringWidgets** and **BoringLink**) is designed as a **100% offline, local-only Android launcher**.

## Zero Network & Zero Tracking
- **No `INTERNET` permission:** The APK does not declare `android.permission.INTERNET`. It cannot make network requests, send telemetry, upload analytics, or contact crash-reporting servers. (Standard AndroidX WorkManager manifest metadata merges `ACCESS_NETWORK_STATE`, `WAKE_LOCK`, and `RECEIVE_BOOT_COMPLETED` for local offline scheduling, with zero network capability or usage.)
- **No Location access:** BoringLauncher never requests GPS, coarse location, or Wi-Fi/Bluetooth scanning permissions.
- **No accounts or ads:** There are no accounts, ads, third-party tracking SDKs, or cloud backends.

## Optional On-Device Permissions
Every sensitive Android permission is optional, strictly user-initiated, and processed exclusively on your device:
- **Usage Access (`PACKAGE_USAGE_STATS`):** Powers the optional Usage Insights local utility database (90-day local summary retention in `:utility:usage-intelligence`). Excluded from OS cloud backup and device transfer.
- **Notification Access (`NotificationListenerService`):** Feeds active notifications to the Left Shelf preview and optional Status Pill (`:utility:status-pill`) for media controls, timers, and progress indicators. Nothing leaves the device.
- **Display Over Other Apps (`SYSTEM_ALERT_WINDOW`) & Optional Accessibility Overlay (`BoringAccessibilityService`):** Used solely to render the optional Status Pill overlay (`canRetrieveWindowContent="false"`, no event scraping or gesture automation).
- **Read Calendar / Read Contacts (`READ_CALENDAR`, `READ_CONTACTS`):** Used only on-device when you place the Calendar Agenda or Favorite Contacts built-in widgets.
- **Wallpaper History & JSON Backups:** Private wallpaper copies (saved in app-private storage) are excluded from OS cloud backup and portable launcher JSON backups. Manual JSON backups (`LauncherBackupManager`) are exported only to locations you explicitly choose.
