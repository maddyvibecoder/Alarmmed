# Alarmedd — Phone Alarm Verified by Your Laptop (100% Free & Offline)

Alarmedd is an Android alarm app paired with a Windows laptop companion. When your phone rings, the only way to stop it is to walk to your laptop and enter the 6-digit OTP shown for that alarm (valid for 10 minutes, verified **100% offline** with no paid server).

If the 10-minute OTP window expires or no laptop is paired, a forgiving **Voice Count (1 to 50)** fallback unlocks on the phone (with a text-based safety reset if the mic isn't working).

---

## Project Structure

- `android/` — Native Kotlin + Jetpack Compose Android app (`AlarmManager.setAlarmClock`, foreground alarm service, offline HMAC-SHA1 TOTP engine, Android Keystore pairing storage, Voice Count fallback).
- `windows/` — Windows OTP companion (works **both** as an Electron system-tray app **and** directly by opening `windows/index.html` in Chrome/Edge with zero install).
- `docs/ARCHITECTURE.md` — Architecture overview, data model, OTP algorithm, and Android restriction handling.
- `.github/workflows/android-build.yml` — Free GitHub Actions workflow that builds your installable `.apk` in the cloud.

---

## Why NOT "Web App → GitHub → Vercel → APK Converter"?

A web-to-APK converter (like PWABuilder or WebView wrappers) **cannot** reliably ring alarms when your phone is locked, in battery saver, or after a reboot. Native Android alarms require real `AlarmManager`, a foreground service (`mediaPlayback`), and `USAGE_ALARM` audio.

Instead, here is the **completely free** way to put this native APK on your phone:

### Option A: GitHub Actions (Recommended — Free, No Android Studio Needed)
1. Create a free repository on GitHub and push this entire `Alarmedd` folder to `main`.
2. Open your repo on GitHub → click the **Actions** tab.
3. GitHub automatically runs **Build Android APK** (`.github/workflows/android-build.yml`) for free.
4. When it turns green, click the run → scroll to **Artifacts** → download **`Alarmedd-debug-apk`**.
5. Unzip it, transfer `app-debug.apk` to your Android phone (USB, Google Drive, or WhatsApp to yourself), tap it, allow **Install unknown apps**, and install.

### Option B: Android Studio (Free, Local)
1. Open the `android/` folder in **Android Studio**.
2. Connect your Android phone via USB (with Developer Options → USB Debugging on).
3. Click **Run ▶** to install directly on your phone, or **Build → Build Bundle(s) / APK(s) → Build APK(s)**.

---

## Running the Windows Companion (100% Free)

### Zero-Install Way (Fastest)
Just double-click `windows/index.html` — it opens right in Chrome or Edge and works **100% offline**.

### System-Tray App Way (Electron)
```powershell
cd windows
npm install
npm start
```

---

## How to Pair Phone & Laptop (Takes 30 Seconds)
1. Open **Alarmedd** on your Android phone → tap **PAIR** (top-right).
2. Copy the **Base32 Shared Secret** and tap **Save Pairing**.
3. On Windows Alarmedd → open the **Pairing** tab → paste the exact same secret → click **Save Pairing**.
4. Also on the Android Pairing screen, tap **Allow** for **Exact Alarms** and **Battery Optimization Off** so alarms never get delayed.
5. Create an alarm, copy its **Alarm ID** into the Windows app, and hit **Test Ring** on Android to verify!

---

## Is Any Paid Connectivity Needed?
**No.** Everything runs completely free and offline using shared-secret TOTP (just like Google Authenticator).
If you later want alarm schedules to auto-sync over the internet, you can connect a **free-tier** Supabase or Firebase project while keeping OTP verification 100% local.
