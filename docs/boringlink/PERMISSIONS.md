# BoringLink Permissions & Privacy Audit

This document explains **every permission** in `BoringLink.apk` — and proves that **`BoringLauncher.apk` remains 100% offline**.

---

## 1. Proof: `BoringLauncher.apk` Stays Offline

| APK | Package ID | `INTERNET` permission? | Location permission? | Analytics / Cloud? |
| --- | --- | --- | --- | --- |
| **`BoringLauncher.apk`** | `com.susobhandash.boringlauncher` | **NO (CI-enforced)** | **NO (CI-enforced)** | **None** |
| **`BoringLink.apk`** | `com.susobhandash.boringlink` | **YES (required by Android for LAN sockets)** | **NO** | **None** |

In `.github/workflows/release.yml`, `aapt2 dump badging` automatically fails the release build if `INTERNET`, `ACCESS_FINE_LOCATION`, or `ACCESS_COARSE_LOCATION` ever appears in `BoringLauncher.apk`.

---

## 2. Why Does `BoringLink.apk` Declare `INTERNET`?

**Android has no "Local Wi-Fi / LAN Only" permission.**

Any Android app that opens *any* TCP/UDP socket — even strictly to:
- your home Wi-Fi (`192.168.x.x`),
- an offline phone hotspot with no mobile data, or
- a private Tailscale/WireGuard tunnel (`100.64.x.x`) —

**must** declare `android.permission.INTERNET`. Without it, Android's kernel immediately throws `EACCES (Permission denied)` when opening a socket.

This is the exact same reason offline LAN apps like **LocalSend**, **KDE Connect**, and **Syncthing** declare `INTERNET`.

**How BoringLink enforces local/private-only behavior in code:**
- **Zero external endpoints:** No hardcoded backend URLs, no Firebase/Sentry/analytics/crash SDKs, no ads, no update-checker polling.
- **Mutual-pinned TLS:** BoringLink only exchanges data with peers you explicitly pair via QR code (SHA-256 certificate fingerprint pinning).
- **`LAN Only` mode (default ON):** `LinkNetworkPolicy` rejects connections outside private RFC1918, link-local, and IPv6 ULA ranges (`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`, `fc00::/7`, `fe80::/10`).
- **Tailscale / WireGuard mode (opt-in):** Only additionally allows `100.64.0.0/10` or explicit user-saved peer addresses.

You can audit all socket creation directly in `boring-link/src/main/java/com/susobhandash/boringlink/data/transport/`.

---

## 3. Core Permissions (Phase 1)

| Permission | Required? | Why it's needed | If denied / skipped |
| --- | --- | --- | --- |
| `INTERNET` | Yes | Required by Android to open LAN/Tailscale TCP/UDP sockets to paired devices. | Cannot connect to peers. |
| `ACCESS_NETWORK_STATE` | Yes | Distinguishes Wi-Fi/hotspot from mobile data so `LAN Only` mode behaves cleanly. | Automatic LAN/VPN switching degrades. |
| `CHANGE_WIFI_MULTICAST_STATE` | Yes | Lets `NsdManager` (mDNS) discover paired devices on the same Wi-Fi network. | Auto-discovery fails; manual IP still works. |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_SPECIAL_USE` | Yes | Keeps the local TLS listener alive reliably while devices are paired. | Devices can't reach you reliably in background. |
| `POST_NOTIFICATIONS` | Recommended | Shows incoming files/links, minimal listener status, and quick actions. | Transfers/links can't alert you via notification. |
| `REQUEST_IGNORE_BATTERY_OPTIMIZATIONS` | Optional | Opens the system unrestricted-battery prompt from BoringLink's Keep-Alive helper. | You can still adjust Battery manually in App Info. |
| `CAMERA` | Optional | Scans the pairing QR code on another device. | Skip it and paste the pairing code text manually. |
| `com.susobhandash.boringlauncher.permission.LINK_SYNC` *(signature)* | Automatic (same key) | Protects the local IPC bridge between `BoringLauncher` and `BoringLink` so unrelated apps cannot access launcher backups. | Launcher sync disabled if APKs aren't signed with the same key. |

---

## 4. Optional Permissions (Phase 2 — All Off by Default)

| Permission / Access | Feature | Can be skipped? |
| --- | --- | --- |
| `NotificationListenerService` | Mirror, dismiss, and inline-reply to notifications across paired devices (with per-app exclude filter). | **Yes** — skip if you don't want notification sync. |
| `ACCESS_NOTIFICATION_POLICY` | Read/sync Do Not Disturb (DND) state across paired devices. | **Yes** — skip if you don't want DND sync. |
| `READ_PHONE_STATE` / `READ_CALL_LOG` / `RECEIVE_SMS` | Forward incoming call & SMS alerts (plus 1-tap OTP copy buttons) to your paired devices (GitHub APK only). | **Yes** — skip if you don't want call/SMS alerts. |
| `READ_CONTACTS` | Optional display name lookup for incoming Call & SMS alerts (otherwise shows raw number/sender). | **Yes** — skip to avoid granting Contacts access. |

*(Because BoringLink is never published on Google Play, it is unaffected by Play Store policy bans on SMS/Call Log permissions — and they remain strictly opt-in.)*

---

## 5. Optional Power-User Access (Phase 3 — Off by Default)

| Integration | Feature | Can be skipped? |
| --- | --- | --- |
| **Shizuku** (`moe.shizuku.manager`) | Automatic background clipboard sync (bypasses Android 10+ background clipboard restriction). | **Yes** — manual Quick Settings tile / Share / notification button works without Shizuku. |

---

## 6. Backup & Data Retention

- **Private keys & paired peer certificates** are **excluded from Android Auto Backup / cloud device transfer** via `backup_rules.xml` and `data_extraction_rules.xml`.
- **No cloud copy** of your clipboard, notifications, SMS, files, or launcher backups ever exists.
- **SMS / OTP retention note:** In `v0.2.0` (Phase 2), incoming SMS alerts still log a summary line in the local app-private `boring_link_transfers.json` file (already excluded from cloud backup, never written to Android's SMS database). **Phase 3's first logged change** removes that disk write completely so SMS/OTP alerts stay **zero-disk-storage** (notification/RAM-only, with any legacy `TransferKind.SMS` entries scrubbed on upgrade).
- Uninstalling `BoringLink` wipes its local keys, peer list, and transfer history immediately.
