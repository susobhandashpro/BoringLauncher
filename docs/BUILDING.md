# Building, Signing & Installing from Source

This guide covers cloning the repository, creating your own signing keystore, building **BoringLauncher**, **BoringWidgets**, and **BoringLink** APKs, installing via `adb` or sideloading, and configuring optional advanced ADB grants.

---

## Option A: Pre-Built GitHub Releases & Actions

- **GitHub Releases ([Releases page](https://github.com/susobhandashpro/BoringLauncher/releases)):** Automated signed Release APKs (`BoringLauncher.apk` and `BoringLink.apk`) plus `.sha256` checksums are built and published via [`.github/workflows/release.yml`](../.github/workflows/release.yml).
- **BoringWidgets (`:boring-widgets`):** Standalone BoringWidgets development currently lives on branch **`experiment/standalone-widgets`**. You can trigger an on-demand Release or Debug APK build in GitHub Actions via **[`.github/workflows/boring-widgets-release.yml`](../.github/workflows/boring-widgets-release.yml)** (**Actions → BoringWidgets On-Demand Release Build**), or build locally using the steps below. *(Note: GitHub Actions shows `workflow_dispatch` workflows in the repository **Actions** tab once the workflow file also exists on the default branch `main`.)*

---

## Option B: Build Your Own Signed Release APKs

### Prerequisites (What to Install)
1. **Git** — to clone the repository.
2. **Android Studio** *(Meerkat / Narwhal or newer with AGP `9.4.0` support)* — this single install provides:
   - **JDK 17 / 21 (`jbr`)** including **`keytool`** (for generating your keystore)
   - **Android SDK** (install **Android SDK Platform 37**, **Android SDK Build-Tools 37.0.0**, and **Android SDK Platform-Tools** for `adb` in Android Studio's SDK Manager)
   *(Advanced users can alternatively install standalone JDK 17/21 + Android Command-Line Tools without the full IDE.)*

### Step 1: Copy / Clone the Repository
```bash
git clone https://github.com/susobhandashpro/BoringLauncher.git
cd BoringLauncher
```
If you want to build **BoringWidgets** while it is in active development on the standalone widgets branch:
```bash
git checkout experiment/standalone-widgets
```

### Step 2: Configure `local.properties`
If you open the folder once in Android Studio, it creates `local.properties` automatically. Otherwise, create `local.properties` in the project root (already in `.gitignore`) pointing to your Android SDK:

- **Windows:**
  ```properties
  sdk.dir=C\:\\Users\\<YOUR_USER>\\AppData\\Local\\Android\\Sdk
  ```
- **macOS / Linux:**
  ```properties
  sdk.dir=/Users/<YOUR_USER>/Library/Android/sdk
  ```

### Step 3: Generate Your Own Release Keystore (`.jks`)
Generating your own keystore ensures your APKs are built as **signed Release** packages (required for Google Pay compatibility with BoringLauncher) and allows all future self-built updates to install cleanly in place without losing layouts or data. **Keep this file and its passwords private — never commit them.**

- **Windows (PowerShell, using Android Studio's bundled `keytool`):**
  ```powershell
  & "C:\Program Files\Android\Android Studio\jbr\bin\keytool.exe" -genkeypair `
    -v -keystore "$HOME\boring-release.jks" `
    -alias boringrelease `
    -keyalg RSA -keysize 2048 -validity 10000
  ```
- **macOS / Linux:**
  ```bash
  keytool -genkeypair \
    -v -keystore "$HOME/boring-release.jks" \
    -alias boringrelease \
    -keyalg RSA -keysize 2048 -validity 10000
  ```
Answer the prompts (`storePassword`, `keyPassword`, name/org).

### Step 4: Configure `keystore.properties`
Create `keystore.properties` in the project root (listed in `.gitignore`, never tracked by Git). **All three apps** (`:app`, `:boring-widgets`, and `:boring-link`) read the exact same file:

```properties
storeFile=C:/Users/<YOUR_USER>/boring-release.jks
storePassword=YOUR_STORE_PASSWORD
keyAlias=boringrelease
keyPassword=YOUR_KEY_PASSWORD
```
*(Alternatively, export `ANDROID_KEYSTORE_PATH`, `ANDROID_KEYSTORE_PASSWORD`, `ANDROID_KEY_ALIAS` — or `ANDROID_KEYSTORE_ALIAS` — and `ANDROID_KEY_PASSWORD` as environment variables.)*

> **BoringLink Sync Note:** `BoringLauncher` and `BoringLink` verify matching APK signing certificates before syncing launcher settings. Build both modules with the **same** keystore if you use BoringLink launcher sync.

### Step 5: Assemble Signed Release (or Debug) APKs

#### Windows (PowerShell)
```powershell
$env:JAVA_HOME = "C:\Program Files\Android\Android Studio\jbr"

# BoringLauncher (Signed Release)
.\gradlew.bat :app:assembleRelease --no-daemon --console=plain

# Standalone BoringWidgets (Signed Release, on experiment/standalone-widgets)
.\gradlew.bat :boring-widgets:assembleRelease --no-daemon --console=plain

# Optional BoringLink Companion (Signed Release)
.\gradlew.bat :boring-link:assembleRelease --no-daemon --console=plain

# Or build all Release APKs + run unit tests:
.\gradlew.bat testDebugUnitTest :app:assembleRelease :boring-widgets:assembleRelease :boring-link:assembleRelease --no-daemon --console=plain
```

#### macOS / Linux
```bash
chmod +x gradlew

# BoringLauncher / BoringWidgets / BoringLink (Signed Release)
./gradlew :app:assembleRelease :boring-widgets:assembleRelease :boring-link:assembleRelease --no-daemon --console=plain

# Optional unit tests:
./gradlew testDebugUnitTest --no-daemon --console=plain
```

**Output APK paths:**
- **BoringLauncher:** `app/build/outputs/apk/release/BoringLauncher.apk` *(or `BoringLauncher-unsigned.apk` if signing is omitted)*
- **BoringWidgets:** `boring-widgets/build/outputs/apk/release/BoringWidgets.apk` *(or `BoringWidgets-unsigned.apk` if signing is omitted)*
- **BoringLink:** `boring-link/build/outputs/apk/release/BoringLink.apk` *(or `BoringLink-unsigned.apk` if signing is omitted)*

> Want a quick local test build without generating a keystore first? Use `:boring-widgets:assembleDebug` (`boring-widgets/build/outputs/apk/debug/boring-widgets-debug.apk`) or `:app:assembleDebug` (`app/build/outputs/apk/debug/app-debug.apk`). Note that contactless payment apps like Google Pay require a non-debug **Release** build for daily-driver launcher installs.

#### Automated GitHub Actions Release Builds
- **BoringLauncher & BoringLink ([`.github/workflows/release.yml`](../.github/workflows/release.yml)):** Runs on-demand (**Actions → On-Demand & Tagged Release Build**) or on `v*` tag pushes. Sets up JDK 21 + Android SDK 37, runs `testDebugUnitTest`, `:app:lintVitalRelease`, and `:boring-link:lintVitalRelease`, builds both signed APKs, verifies zero `INTERNET`/location permissions on `BoringLauncher.apk` (and zero location permissions on `BoringLink.apk`) via `aapt2`, validates signatures via `apksigner`, and attaches both `.apk` files + `.sha256` checksums to a GitHub Release.
- **BoringWidgets ([`.github/workflows/boring-widgets-release.yml`](../.github/workflows/boring-widgets-release.yml)):** Runs on-demand (**Actions → BoringWidgets On-Demand Release Build**) to build `:boring-widgets` (`release`, `debug`, or `both`), optionally run `:boring-widgets:testDebugUnitTest`, run `:boring-widgets:lintVitalRelease`, verify `com.susobhandash.boringwidgets` and zero network/location permissions via `aapt2`, validate signatures via `apksigner`, upload a 30-day workflow Artifact + SHA-256 checksum, and optionally publish a `boring-widgets-v<version>-build<code>` GitHub Release (`make_latest: false`). Because GitHub only displays manual `workflow_dispatch` entries from the repository default branch, sync/merge `.github/workflows/boring-widgets-release.yml` to `main` if you haven't merged `experiment/standalone-widgets` yet (the workflow automatically falls back to checking out `experiment/standalone-widgets` when triggered from `main`).

To enable **signed** Release builds in either workflow, add four repository secrets under **Settings → Secrets and variables → Actions**:
- `KEYSTORE_BASE64`: Base64 string of your `.jks` keystore (`[Convert]::ToBase64String([IO.File]::ReadAllBytes("path\to\keystore.jks"))`)
- `KEYSTORE_PASSWORD`: Keystore password
- `KEY_ALIAS`: Release key alias
- `KEY_PASSWORD`: Release key password

### Step 6: Install on Your Phone or Tablet
- **Via USB (`adb`):** Enable **Developer Options → USB Debugging** on your Android device *(and **Install via USB** under Developer Options on Xiaomi HyperOS/MIUI)*, verify `adb devices`, and run:
  ```bash
  adb install --user 0 -r app/build/outputs/apk/release/BoringLauncher.apk
  adb install --user 0 -r boring-widgets/build/outputs/apk/release/BoringWidgets.apk
  ```
- **Or Sideload:** Copy the `.apk` file(s) to your device and install via your file manager.

> **Switching signing keys or moving between `debug` and `release`?** Android blocks in-place upgrades across different signing certificates. For BoringLauncher, export a backup first via **Settings → Backup & Restore → Export**, uninstall the old app, install the new build, and re-import your `.json` backup.

---

## One-Time Setup for Biometric-Safe Lock & Camera Pill Controls (No Root)

To enable **biometric-safe ephemeral double-tap lock**, the **1-tap `Camera Pill` Quick Settings tile**, and **Auto-pause for payment apps** in BoringLauncher, grant `WRITE_SECURE_SETTINGS` once. These grants **persist across reboots and in-place updates** unless you uninstall the app, and you can turn **Wireless debugging / Developer options** back **OFF** afterward.

> **Google Pay (GPay) note:** Confirmed working from BoringLauncher **`v0.9.31` (Build 50)** onwards when this one-time setup is applied. Users still need to **manually turn off the Status Pill (`Camera Pill` tile) from Quick Settings** before using GPay.

### Option 1 (Preferred — On Phone, No Computer): Shizuku + aShell
1. Install **Shizuku** and **aShell** (from GitHub, F-Droid, or Play Store).
2. Enable **Settings → System → Developer options → Wireless debugging**.
3. Open **Shizuku → Start via Wireless debugging → Pairing**, tap **Pair device with pairing code**, enter the 6-digit code in the notification, and start Shizuku.
4. Open **aShell** and run:
   ```sh
   pm grant --user 0 com.susobhandash.boringlauncher android.permission.WRITE_SECURE_SETTINGS
   appops set --user 0 com.susobhandash.boringlauncher ACCESS_RESTRICTED_SETTINGS allow
   ```
5. Turn **Wireless debugging** and **Developer options** back **OFF** *(you can stop/uninstall Shizuku & aShell afterward)*.

### Option 2 (On Phone, No Computer): Termux (`android-tools`) or LADB
1. In **Termux**, run `pkg install android-tools` (or install **LADB**).
2. Open **Developer options → Wireless debugging** in split-screen, tap **Pair device with pairing code**, and run:
   ```sh
   adb pair 127.0.0.1:<PAIRING_PORT>
   adb connect 127.0.0.1:<DEBUG_PORT>
   adb shell pm grant --user 0 com.susobhandash.boringlauncher android.permission.WRITE_SECURE_SETTINGS
   adb shell appops set --user 0 com.susobhandash.boringlauncher ACCESS_RESTRICTED_SETTINGS allow
   ```
3. Turn **Wireless debugging** and **Developer options** back **OFF**.

### Option 3 (Computer via USB): Standard `adb`
Enable **USB debugging**, connect via USB, run the two commands, and turn **Developer options** back **OFF**:
```powershell
adb shell pm grant --user 0 com.susobhandash.boringlauncher android.permission.WRITE_SECURE_SETTINGS
adb shell appops set --user 0 com.susobhandash.boringlauncher ACCESS_RESTRICTED_SETTINGS allow
```

*(Note: Android blocks apps from granting `WRITE_SECURE_SETTINGS` to themselves without ADB/Shizuku/root. `ACCESS_RESTRICTED_SETTINGS` can also be toggled via **Settings → Apps → BoringLauncher → ⋮ → Allow restricted settings**.)*
