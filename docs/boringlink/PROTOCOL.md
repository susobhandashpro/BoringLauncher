# BoringLink Protocol & IPC Specification (Draft v1)

> Living design contract shared between `:utility:link-contract`, `:boring-link`, and `:app`'s thin local bridge. Updated as implementation progresses.

---

## 1. Identity & Security Model

- **No accounts, no central server, no plaintext LAN traffic.**
- On first launch, each BoringLink install generates:
  - A random `deviceId` (UUID v4)
  - An asymmetric keypair + self-signed **X.509 certificate** stored inside BoringLink's app-private storage (excluded from Android Auto Backup / device transfer).
  - Its **SHA-256 certificate fingerprint** (`certSha256`), used for mutual certificate pinning.
- **QR Code Pairing Payload (JSON / compact URI):**
  ```json
  {
    "v": 1,
    "id": "550e8400-e29b-41d4-a716-446655440000",
    "name": "Pixel 8",
    "port": 48155,
    "lan": ["192.168.1.42"],
    "vpn": ["100.80.12.5"],
    "fp": "<base64url-sha256-cert-fingerprint>",
    "nonce": "<one-time-pairing-nonce>"
  }
  ```
- **Transport:** Mutual TLS 1.3 (`SSLContext` with custom `X509TrustManager` pinning the exact stored peer `certSha256`). Any connection presenting an unpinned or mismatched certificate is closed immediately.
- **Short verification code:** Derived from both peers' fingerprints so users can confirm they paired the right device visually.

---

## 2. Network Policy (`LinkNetworkPolicy` in `:utility:link-contract`)

Enforced before every outbound socket connection and on every accepted peer:

| Mode | Allowed IP Ranges |
| --- | --- |
| **`LAN_ONLY` (Default)** | RFC1918 (`10.0.0.0/8`, `172.16.0.0/12`, `192.168.0.0/16`), IPv4 link-local (`169.254.0.0/16`), IPv6 ULA (`fc00::/7`), IPv6 link-local (`fe80::/10`). |
| **`LAN_AND_PRIVATE_VPN` (Opt-in)** | All `LAN_ONLY` ranges **plus** Tailscale CGNAT (`100.64.0.0/10`) and any exact host/IP explicitly saved by the user on a paired peer card (e.g., WireGuard tunnel IP or MagicDNS name). |

Connections to arbitrary public IPs are blocked by default unless explicitly saved as a peer endpoint by the user.

---

## 3. Discovery

1. **Primary (LAN / Hotspot):** Android `NsdManager` registering/browsing `_boringlink._tcp.` with TXT metadata (`v`, `id`, `name` — **no** sensitive data or keys in mDNS broadcasts).
2. **Fallback (Remote / No Multicast):** Periodic reconnect/probe to each paired peer's saved `lan` and `vpn` endpoints (e.g., Tailscale IP / MagicDNS hostname).

---

## 4. Wire Framing (Over Mutual-Pinned TLS)

Each message uses a simple length-prefixed frame so JSON control packets and binary file streams share the same connection cleanly:

```text
[4-byte big-endian uint32 headerLength]
[UTF-8 JSON header (LinkEnvelope)]
[optional raw binary payload of header.payloadBytes bytes]
```

Example header (`LinkEnvelope`):
```json
{
  "v": 1,
  "type": "CLIPBOARD_PUSH",
  "msgId": "a1b2c3d4",
  "from": "<deviceId>",
  "ts": 1767029000000,
  "payloadBytes": 0,
  "meta": {
    "text": "https://example.com"
  }
}
```

### Planned Message Types
- **Phase 1:** `HELLO`, `PING`, `PONG`, `BATTERY_STATUS`, `TEXT_SHARE`, `CLIPBOARD_PUSH`, `CLIPBOARD_PULL_REQ`, `CLIPBOARD_PULL_RES`, `FILE_OFFER`, `FILE_ACCEPT`, `FILE_DATA`, `FILE_DONE`, `LAUNCHER_SYNC_PUSH`, `LAUNCHER_SYNC_PULL_REQ`, `LAUNCHER_SYNC_RES`, `ACK`, `ERROR`.
- **Phase 2:** `NOTIF_POST`, `NOTIF_REMOVE`, `NOTIF_ACTION`, `DND_STATE`, `DND_SET`, `CALL_ALERT`, `SMS_ALERT`.

Max JSON header size is bounded (e.g., `1 MiB`) to prevent memory-exhaustion bugs from malformed frames.

---

## 5. On-Device IPC Contract (`:app` ↔ `:boring-link`)

Both APKs declare `<queries>` for each other's package and communicate **only** via a `protectionLevel="signature"` permission defined in `:utility:link-contract`:

- **Permission:** `com.susobhandash.boringlauncher.permission.LINK_SYNC` (`android:protectionLevel="signature"`)
- **Provider authority:** `com.susobhandash.boringlauncher.link`
- **Certificate enforcement:** `BoringLinkSyncProvider` verifies `PackageManager.checkSignatures(Process.myUid(), Binder.getCallingUid()) == SIGNATURE_MATCH` and `BORING_LINK_PACKAGE` on every `call()` and `openFile()` invocation (immune to APK install order while matching `protectionLevel="signature"` security).
- **Operations (backup stream active only when user enables *Settings → Backup & Restore → Allow BoringLink sync* inside BoringLauncher):**
  - `call(METHOD_STATUS)` → reports `available`, `syncEnabled`, `versionCode`, and `versionName`.
  - `openInputStream(content://com.susobhandash.boringlauncher.link/backup)` → streams `LauncherBackupManager.createBackupPayload()` JSON over `ParcelFileDescriptor.createReliablePipe()` (avoids Binder 1 MB transaction limits).
  - `openOutputStream(content://com.susobhandash.boringlauncher.link/backup, "w")` → reads streamed JSON and runs `LauncherBackupManager.restoreBackupJson(rawJson)`.
  - `call(METHOD_LAST_IMPORT_REPORT)` → returns summary or error from the latest restore.

Unrelated third-party apps cannot query or invoke this provider because Android enforces signing certificate equality.

---

## 6. Module Boundaries

```text
:app (:boringlauncher)  ──depends on──►  :utility:link-contract (zero permissions)
:boring-link            ──depends on──►  :utility:link-contract (zero permissions)
```

`:app` **never** depends on `:boring-link`, and `:utility:link-contract` **never** declares `INTERNET`, network, location, or any Android runtime permission.

---

## 7. CI Verification Contract (Implemented in `.github/workflows/release.yml`)

- **`BoringLauncher.apk`:** existing strict ban on `INTERNET`, `ACCESS_FINE_LOCATION`, and `ACCESS_COARSE_LOCATION` stays enforced via `aapt2`.
- **`BoringLink.apk`:** separate verification banning `ACCESS_FINE_LOCATION`, `ACCESS_COARSE_LOCATION`, and `ACCESS_BACKGROUND_LOCATION`, verifying signatures via `apksigner`, and publishing both APKs + `.sha256` files to GitHub Releases.
