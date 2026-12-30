# BoringLink Setup Guide

> **Current Status:** Phase 1 & Phase 2 (`v0.2.0`) implemented — pairing setup & clipboard sharing confirmed on Pixel 6a ↔ Pixel 8; Phase 2 opt-in integrations installed.

---

## 1. Requirements

- **Android 14 (API 34) or newer** on every device you want to link (matches BoringLauncher's `minSdk = 34`).
  - Older phones (e.g., a stock OnePlus 6 on Android 11) must be running an Android 14+ OS build to install BoringLink.
- Same **Wi-Fi / hotspot** for standard `LAN Only` QR pairing (no internet access required), **or** both devices connected via **Tailscale / WireGuard** (see Section 5).
- For **BoringLauncher layout/theme sync:** install `BoringLauncher.apk` and `BoringLink.apk` from the **same GitHub Release** (both must be signed with the same key for Android signature-protected IPC).

---

## 2. Installing & Updating (GitHub Releases / Obtainium)

Neither BoringLauncher nor BoringLink is published on Google Play.

1. Open the repository's **Releases** page on GitHub.
2. Download `BoringLink-<tag>-release.apk` (and `BoringLauncher-<tag>-release.apk` if you use the launcher).
3. Verify the matching `.sha256` checksum if desired.
4. Install both APKs (allow "Install unknown apps" for your browser/downloader, or use **Obtainium** to track GitHub releases automatically).

---

## 3. First-Time Setup & Pairing (~30 seconds on Wi-Fi)

1. Open **BoringLink** on Device A and Device B.
2. **Step 1 — Name this device:** Confirm or edit the pre-filled display name (e.g., `Pixel 8`, `OnePlus Pad Go`) and tap **Continue**.
3. **Step 2 — Pair your first device:**
   - Ensure both devices are on the **same Wi-Fi or mobile hotspot** *(if pairing over mobile data via Tailscale instead, see Section 5 below)*.
   - On Device A, tap **Show QR**.
   - On Device B, tap **Pair Device**:
     - Choose **Scan QR** (grant optional Camera permission) and point at Device A's QR code, **or**
     - Tap **Copy Code** on Device A and paste into **Paste Code → Connect & Pair** on Device B (zero Camera permission needed).
   - On Device A, verify the 6-digit **Verification Code** matches and tap **Trust Device**.
4. **Step 3 — Optional extras (all skippable):**
   - **Allow** Notifications (shows incoming links, saved files, and **Copy** / **Open** actions).
   - Review the **Keep-Alive** card for your device brand and tap **Battery Settings** if on OnePlus or Xiaomi tablets (see [BATTERY-OPTIMIZATION.md](./BATTERY-OPTIMIZATION.md)).
   - Tap **Add Tile** to pin the **Send Clipboard** Quick Settings tile.
   - Tap **Finish Setup**.

Paired devices immediately support:
- Online/offline status & live **battery % / charging** indicator
- Text & link handoff (**Share → Send via BoringLink** or **Send Link/Text** on a peer card)
- File & photo drops (**Send File** → saved to `Downloads/BoringLink/`)
- Manual clipboard **Push Clip / Pull Clip** and the **Send Clipboard** Quick Settings tile

---

## 4. Enabling BoringLauncher Layout & Theme Sync

Launcher sync is **opt-in on both devices**:
1. On **both** devices, open **BoringLauncher → Settings → Backup & Restore** and toggle **Allow BoringLink sync** ON.
   *(If you need to inspect or refresh the connection, check **BoringLink → Settings → BoringLauncher Sync Bridge**.)*
2. In **BoringLink → Devices**, tap **Push Layout** (or **Pull Layout**) on the target device card.
3. On the receiving device, tap the notification or review the **Apply BoringLauncher layout?** prompt and tap **Apply Layout**.

Under the hood, BoringLink transfers the exact portable JSON payload from **LauncherBackupManager** (Regular & Minimal/Focus modes, Phone & Tablet grids, dock, shelf, folders, shortcuts, widget stacks, categories, scribbles, checklist, limits, settings, and embedded custom fonts). Third-party Android widgets cannot be migrated across devices by Android and are skipped cleanly.

---

## 5. Local Wi-Fi (Default) vs. Remote Access via Tailscale / WireGuard (Optional)

### Local Wi-Fi / Hotspot (`LAN Only` — Default)
- **LAN Only** is enabled by default.
- BoringLink discovers paired peers on the same Wi-Fi or mobile hotspot via mDNS (`_boringlink._tcp.`).
- Cellular carrier NAT interfaces (`rmnet` / `clat`) are excluded automatically so mobile-data `10.x` carrier IPs never interfere with local Wi-Fi addresses.
- Works completely offline — even on a phone hotspot with no mobile data.

### Remote Access via Tailscale or WireGuard (Optional)
Use this when your phone and tablet are on **different networks** (for example, phone on 5G/LTE cellular data and tablet at home on Wi-Fi), **without exposing any public server or relay**:

1. **Install Tailscale** (free for personal use up to 100 devices from Google Play or F-Droid; or use your own WireGuard tunnel) on every device you want to link.
2. Open **Tailscale** on each device, sign in with the **same account**, approve the Android VPN prompt, and toggle Tailscale **ON** so each device receives a `100.x.x.x` Tailscale IP.
3. In **BoringLink** on **all** participating devices:
   - If you are still in first-run onboarding Step 2, tap **Skip for now → Finish Setup** first so the bottom navigation bar appears.
   - Open **Settings → Network Scope** and select **`LAN + Private VPN (Tailscale / WireGuard)`** on **both** devices *(both sender and receiver must enable this so the receiving phone accepts incoming `100.64.0.0/10` Tailscale connections)*.
4. **How to pair with Tailscale:**
   - **Easiest (already on Wi-Fi):** Leave Tailscale ON while pairing on home Wi-Fi — BoringLink embeds **both** your Wi-Fi IP (`192.168.x.x`) and your Tailscale IP (`100.x.x.x`) into the QR code automatically.
   - **Pairing over Cellular ↔ Wi-Fi directly (no shared Wi-Fi):** Make sure **LAN + Private VPN** is already selected on both devices (step 3), then go to **Devices → Show QR** on Device A (verify the `100.x.x.x` IP appears under the QR) and **Pair Device** on Device B. Device B checks any LAN IP for ~4 seconds, then automatically connects over the `100.x.x.x` Tailscale IP.
5. **Updating or adding an IP later:** On any paired peer card in **Devices**, tap **Set Tailscale/VPN IP** to save or edit a `100.x.x.x` IP, MagicDNS hostname (e.g. `pixel-8.tailnet.ts.net`), or WireGuard peer IP anytime.

> **Security note:** Switching to `LAN + Private VPN` only permits private LAN subnets plus Tailscale CGNAT (`100.64.0.0/10`) and hostnames/IPs explicitly saved on paired peer cards. BoringLink never contacts any cloud server or external domain.

---

## 6. Optional Phase 2 & 3 Integrations (All Off by Default)

Enable only what you want under **BoringLink → Settings**:
- **Notification Mirroring (Phase 2):** Grant Notification Access and toggle **Send my notifications** on your phone and **Show notifications from paired devices** on your tablet/secondary phone. Use **Excluded Apps** to silence noisy apps; mirrored notifications support **Dismiss**, app actions, and inline **Reply**.
- **Do Not Disturb Sync (Phase 2):** Grant Do Not Disturb Access and toggle **Mirror Do Not Disturb changes** (or tap the **DND** chip on a paired peer card).
- **Calls & SMS Forwarding (Phase 2):** Toggle **Forward incoming calls**, **Forward incoming SMS** (includes 1-tap **Copy OTP** buttons on alerts and in **Activity**), and optionally grant **Contacts** so alerts show contact names.
- **Keep-Alive Shortcut:** Tap **Battery / Autostart** inside Settings to open your device's unrestricted-battery or autostart page — see [BATTERY-OPTIMIZATION.md](./BATTERY-OPTIMIZATION.md).
- **Enhanced Mode / Shizuku (Planned Phase 3):** Strictly optional for automatic background clipboard sync — see [SHIZUKU.md](./SHIZUKU.md).

---

## 7. Troubleshooting Quick Checks

- **"This device is not connected to Wi-Fi or a Hotspot":**
  - Connect both devices to the same Wi-Fi network, **or** turn Tailscale ON on both devices and switch **Settings → Network Scope** to **`LAN + Private VPN (Tailscale / WireGuard)`** on both.
- **"Could not reach \<Device\>" or devices stay "Waiting on network":**
  - Confirm both devices are not on a guest Wi-Fi with client/AP isolation enabled.
  - If using Tailscale, confirm Tailscale is connected on **both** devices and **both** have **LAN + Private VPN** selected.
  - Verify **BoringLink** isn't paused by OEM battery optimization (see [BATTERY-OPTIMIZATION.md](./BATTERY-OPTIMIZATION.md)).
- **QR camera scan fails or Camera permission is skipped:**
  - Tap **Scan Again** after fixing Wi-Fi, or tap **Copy Code** under the QR on Device A and use **Paste Code** on Device B.
- **"BoringLauncher sync unavailable / Signing mismatch":**
  - Confirm **BoringLauncher** and **BoringLink** were installed from the **same GitHub Release** (matching signing key).
  - Confirm **Allow BoringLink sync** is ON in **BoringLauncher → Settings → Backup & Restore**, then tap **Refresh Status** in **BoringLink → Settings**.
- **Transfers stop when screen turns off on OnePlus / Xiaomi tablets:**
  - Apply the brand-specific Autostart / Unrestricted Battery / Recents Lock steps in [BATTERY-OPTIMIZATION.md](./BATTERY-OPTIMIZATION.md).
