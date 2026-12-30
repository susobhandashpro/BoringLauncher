# BoringLink

**BoringLink** is the optional, open-source companion app for **BoringLauncher** that links your own Android 14+ phones and tablets directly over your local Wi-Fi (or your private **Tailscale / WireGuard** network).

- **Package:** `com.susobhandash.boringlink`
- **Minimum Android:** Android 14 (API 34) · **Target:** API 36 · **Compile:** API 37
- **Distribution:** GitHub Releases only (never published to Google Play)
- **Privacy Guarantee:** No account, no cloud server, no analytics, no telemetry. **BoringLauncher itself remains 100% offline with zero `INTERNET` permission.**
- **Status:** **Phase 1 & Phase 2 implemented (`v0.2.0` / Build `3`)** — pairing setup, clipboard sharing, and SMS alerts confirmed on Pixel 6a ↔ Pixel 8; remaining Phase 2 features ready to test; Phase 3 (starting with zero-disk SMS/OTP alerts + optional Shizuku auto-clipboard) planned.

---

## Why a Separate Companion APK?

BoringLauncher's core guarantee is that **`BoringLauncher.apk` has zero `INTERNET` permission** (verified automatically on every release build in `.github/workflows/release.yml`).

Keeping BoringLink as a separate companion APK inside this same repository gives you both:
1. If you only want an offline launcher, **don't install BoringLink** — nothing changes.
2. If you want multi-device sync, install **BoringLink.apk** alongside BoringLauncher. Both APKs are signed with the same release key so they talk securely on-device via a `signature`-protected bridge without exposing launcher data to any other app.

---

## 3-Step Quick Start

1. **Install `BoringLink.apk`** on two or more Android 14+ devices from GitHub Releases (same release as `BoringLauncher.apk` for launcher sync).
2. **Name each device** on first launch (pre-filled from your device model).
3. **Scan the QR code** on the second device to pair — encrypted direct pairing completes immediately.

No account creation, no email, no server setup, and **no Shizuku or PC required**.

---

## Core Mode vs. Optional Shizuku Mode

| Feature | Core Mode (Default — zero Shizuku) | Enhanced Mode (Optional Shizuku) |
| --- | --- | --- |
| QR pairing, mutual-pinned TLS, LAN/Tailscale discovery | Yes | Yes |
| Live online status & battery level / charging | Yes | Yes |
| Send links / text ("Open on tablet") | Yes | Yes |
| File & photo drop with progress | Yes | Yes |
| BoringLauncher layout, theme & settings sync | Yes | Yes |
| Manual clipboard push/pull (QS tile / Share / notification) | Yes | Yes |
| Notification mirror, dismiss & inline reply *(opt-in)* | Yes | Yes |
| DND state sync *(opt-in)* | Yes | Yes |
| SMS/OTP & incoming call alerts *(opt-in)* | Yes | Yes |
| **Automatic background clipboard sync** *(Phase 3)* | No *(blocked by Android 10+)* | **Yes** |

You can skip every optional permission during setup and enable features one at a time later.

---

## Documentation

| Guide | What it covers |
| --- | --- |
| [SETUP.md](./SETUP.md) | Installing, QR pairing, LAN vs. Tailscale/WireGuard remote setup, and updating via GitHub / Obtainium |
| [PERMISSIONS.md](./PERMISSIONS.md) | Why BoringLink declares `INTERNET`, every optional permission explained, and proof `BoringLauncher.apk` stays offline |
| [BATTERY-OPTIMIZATION.md](./BATTERY-OPTIMIZATION.md) | Keeping BoringLink alive on **Pixel**, **OnePlus (OxygenOS/ColorOS)**, **Xiaomi (HyperOS)**, and **Samsung** |
| [SHIZUKU.md](./SHIZUKU.md) | Optional Phase 3 setup for automatic background clipboard sync (plus why most users don't need it) |
| [PROTOCOL.md](./PROTOCOL.md) | Mutual-pinned TLS, QR payload, IP safety policy, framing, and `LauncherBackupManager` IPC contract |

---

## Planned Delivery Phases

- **Phase 1 — Frictionless MVP (Done):** QR pairing, mDNS LAN discovery + saved Tailscale/WireGuard peers, pinned TLS, `LAN Only` guard, battery status, link/text/file transfer, manual clipboard Quick Settings tile, and BoringLauncher sync.
- **Phase 2 — Opt-in Daily Integration (Done, `v0.2.0`):** Notifications mirror/reply/dismiss with per-app exclude list, DND state sync, Call & SMS/OTP alerts with optional contact names, and OEM keep-alive helpers.
- **Phase 3 — Zero-Disk SMS/OTP & Optional Shizuku Mode (Planned):**
  - **First change:** Zero-disk-storage for incoming SMS/OTP alerts (notification/RAM-only; no writes to `boring_link_transfers.json`, with legacy SMS rows scrubbed on startup).
  - **Optional Shizuku Mode:** Automatic background clipboard sync (ignoring `EXTRA_IS_SENSITIVE` password copies) with automatic fallback to manual mode after a reboot.
