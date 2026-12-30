# Optional Shizuku Mode (Phase 3)

> **You probably don't need this.**
> Everything in BoringLink Core Mode — pairing, battery status, links, files, BoringLauncher sync, notifications, DND, and **manual clipboard push/pull** — works without Shizuku, root, or a PC.

---

## 1. Why Does Shizuku Exist Here?

Starting with **Android 10+**, the OS blocks normal apps from reading the clipboard in the background (to stop spyware from scraping passwords and bank details).

That leaves two options on stock Android without a custom ROM:
- **Without Shizuku (Default):** Tap the **Send Clipboard** Quick Settings tile, Share action, or notification button whenever you want to push or pull your clipboard. Reliable on every Android 14+ phone/tablet, zero extra setup.
- **With Shizuku (Optional Phase 3):** BoringLink uses Shizuku's ADB-level privileges to watch clipboard changes automatically in the background and sync them to your paired devices without tapping anything.

---

## 2. Privacy Safeguard for Auto-Clipboard

When automatic clipboard sync is enabled (Phase 3), BoringLink checks Android's sensitive-content flag (`ClipDescription.EXTRA_IS_SENSITIVE` — used by password managers, OTP autofills, and keyboards) and **refuses to broadcast sensitive clips automatically**.

You can also exclude specific apps or pause clipboard sync from Settings anytime.

---

## 3. One-Time Setup (No Root, No PC)

1. Install **Shizuku** from its official GitHub releases or F-Droid.
2. On your Android 14+ device:
   - Open **Settings → About phone** and tap **Build number** 7 times to enable **Developer options**.
   - Open **Settings → System → Developer options** and enable **Wireless debugging** (must be connected to Wi-Fi).
3. Open **Shizuku → Pairing**, tap **Pair device with pairing code** inside Wireless debugging, and enter the 6-digit code in Shizuku's notification.
4. Return to Shizuku and tap **Start**.
5. Open **BoringLink → Settings → Advanced → Enhanced Mode (Shizuku)**, turn it ON, and approve the permission prompt from Shizuku.

---

## 4. Important Caveat: Reboots

On non-rooted stock Android, **Shizuku stops when your phone/tablet reboots**.
- BoringLink **will not crash or break** — it simply falls back quietly to manual clipboard mode and shows a subtle *"Shizuku stopped — tap to resume"* notice in Settings.
- Re-enabling takes ~10 seconds: turn **Wireless debugging** ON → open **Shizuku** → tap **Start** (no re-pairing needed).

*(On tablets or phones that stay powered on for weeks at a time, this rarely comes up.)*

---

## 5. Banking & Payment App Note

Unlike unlocking a bootloader or rooting, **Shizuku does not trip Play Integrity** by itself, though some very strict banking/payment apps dislike **Developer options / Wireless debugging** staying turned on.
- You can turn **Wireless debugging** OFF after Shizuku starts — Shizuku typically keeps running until reboot.
- If a specific banking app still objects to Developer options, simply skip Shizuku and use BoringLink's manual Quick Settings tile.
