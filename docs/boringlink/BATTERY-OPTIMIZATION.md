# Keeping BoringLink Alive (OEM Battery Settings)

Android manufacturers apply very different background-killing policies. Stock **Pixels** keep a clean foreground service running easily, while **OnePlus (OxygenOS/ColorOS)** and **Xiaomi (HyperOS)** aggressively suspend background listeners — especially on tablets.

Apply only the section matching your device. BoringLink's in-app **Keep Alive** card detects your manufacturer and links directly to the relevant Settings screen when available.

---

## Google Pixel (Pixel 6a, Pixel 8, etc.)

Pixels are very friendly to background services:
1. Long-press **BoringLink → App info → App battery usage**.
2. Toggle **Allow background usage** ON, then tap the label and select **Unrestricted**.
3. Keep the minimal persistent notification channel muted/minimized (do **not** disable the service itself).

---

## OnePlus (OxygenOS / ColorOS — e.g., OnePlus Pad Go)

OnePlus aggressively pauses background apps and sockets when the screen turns off:
1. **App info → Battery usage** → set to **Allow background activity** (and **Allow auto-launch** ON).
2. **Settings → Battery → More settings → Optimize battery use** (if present) → **BoringLink → Don't optimize**.
3. **Settings → Battery → Sleep standby optimization** → turn **OFF** if transfers still drop overnight *(optional; slightly increases standby drain)*.
4. Open **Recents**, tap the `⋮` menu on **BoringLink**, and tap **Lock** so "Close All" won't kill the listener.

---

## Xiaomi / Redmi / POCO (HyperOS / MIUI)

HyperOS is the strictest background killer of the four:
1. **App info → Autostart (Background autostart)** → turn **ON**.
2. **App info → Battery saver** → select **No restrictions**.
3. Open **Recents**, press and hold **BoringLink**, and tap the **Padlock** icon to lock it in memory.
4. *(If using Notifications / Quick Settings tile after reboot)*: Verify **App info → Other permissions → Display pop-up windows while running in the background** is allowed if you want incoming link prompts to open smoothly.

---

## Samsung (One UI)

1. **App info → Battery** → select **Unrestricted**.
2. **Settings → Device care → Battery → Background usage limits → Never auto sleeping apps** → add **BoringLink**.

---

## Battery Impact Note

- On **LAN Only** mode, BoringLink uses Android's `NsdManager` + an idle TLS listener socket — negligible battery impact when no transfers are running.
- When you **don't** have any active sync needs for a while (e.g., traveling without your tablet), you can pause the listener right from BoringLink's persistent notification (**Pause**) or toggle it off inside the app.
