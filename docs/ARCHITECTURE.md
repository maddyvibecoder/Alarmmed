# Alarmedd — Architecture & Data Model

## 1. Architecture Overview

**Alarmedd** is an offline-first, dual-device alarm system:

- **Android App (Primary Alarm Device)** — Native Kotlin + Jetpack Compose app. It owns alarm scheduling (`AlarmManager.setAlarmClock`), full-volume audio playback (foreground service with `USAGE_ALARM`), lock-screen ringing UI, local OTP verification, and the voice-count (1–50) fallback.
- **Windows Companion (OTP Generator)** — Runs quietly in the Windows system tray (Electron) *or* directly in a browser tab with zero install. It derives 6-digit OTPs from the paired shared secret, the specific `alarmId`, and the current 10-minute time window.
- **Offline Verification (Core)** — At pairing time, both devices share a random 160-bit secret key (base32-encoded). Both sides run standard **HMAC-SHA1 TOTP** over `alarmId:timeWindow`. No internet connection or backend server is required to stop an alarm.
- **Optional Free Sync** — Alarm schedules can optionally sync via Supabase or Firebase free tier later; the core alarm and OTP verification remain 100% local and free.

```
┌─────────────────────────────────┐        ┌─────────────────────────────────┐
│       Android Phone App         │        │     Windows Laptop Companion    │
│  Kotlin + Jetpack Compose       │        │   Electron Tray / Local Web     │
│                                 │        │                                 │
│  AlarmManager (exact alarms)    │        │  Shared Secret (local / Creds)  │
│  AlarmRingingService (fg svc)   │◄──────►│  TOTP Generator (HMAC-SHA1)     │
│  TotpEngine (offline verify)    │ Paired │  Split-Flap 6-Digit OTP Display │
│  VoiceCountFallback (1 to 50)   │ Secret │  10-Minute Expiry Countdown     │
└─────────────────────────────────┘        └─────────────────────────────────┘
```

## 2. Data Model

### Alarm
| Field | Type | Description |
|---|---|---|
| `id` | `String` (UUID) | Unique alarm ID used in OTP derivation |
| `label` | `String` | User-friendly name (e.g., "Morning Gym") |
| `hour` | `Int` (0–23) | Scheduled hour |
| `minute` | `Int` (0–59) | Scheduled minute |
| `daysOfWeek` | `Set<Int>` | 1 = Mon … 7 = Sun (empty = one-time) |
| `enabled` | `Boolean` | Whether the alarm is active |
| `snoozeMinutes` | `Int` | Snooze length (default 5) |
| `maxSnoozes` | `Int` | Snooze limit (default 2) |
| `snoozesUsed` | `Int` | Counter for current occurrence |

### DevicePairing
| Field | Type | Description |
|---|---|---|
| `deviceId` | `String` | Unique ID of the paired Windows laptop |
| `deviceName` | `String` | Display name (e.g., "My Laptop") |
| `sharedSecretBase32` | `String` | 160-bit random secret stored in Android Keystore |
| `pairedAtEpochMs` | `Long` | Timestamp when pairing completed |

### OtpWindowState
| Field | Type | Description |
|---|---|---|
| `alarmId` | `String` | Currently ringing alarm ID |
| `startedAtEpochMs` | `Long` | When the current ringing window started |
| `windowStepSeconds` | `Long` | `600` (10 minutes) |
| `remainingSeconds` | `Long` | Seconds left before OTP window expires |
| `attempts` | `Int` | Wrong-code attempts in this window |
| `fallbackUnlocked` | `Boolean` | True only after 10-minute expiry or disconnect |

## 3. OTP Derivation Algorithm

Both Android (`TotpEngine.kt`) and Windows (`windows/app.js`) compute the exact same code:

1. `windowIndex = floor(unixSeconds / 600)` (10-minute window).
2. `message = "${alarmId.trim()}:${windowIndex}"` (UTF-8 bytes).
3. `hmac = HMAC-SHA1(key = base32Decode(sharedSecretBase32), data = message)`.
4. Dynamic truncation per RFC 4226: take `offset = hmac[last] & 0x0F`, build 31-bit integer from 4 bytes starting at `offset`.
5. `otp = (int % 1_000_000).toString().padStart(6, '0')`.

Verification on Android checks `windowIndex` and `windowIndex - 1` (tiny clock-skew grace only within the active window) so a slightly drifted laptop clock never locks you out.

## 4. Android Restrictions & How We Handle Them

| Restriction | Impact | How Alarmedd Handles It |
|---|---|---|
| **Exact Alarms (`SCHEDULE_EXACT_ALARM`)** | Android 12+ may delay alarms if not granted. | Uses `AlarmManager.setAlarmClock()` and checks `canScheduleExactAlarms()`; links directly to Settings. |
| **Battery Optimization / Doze** | OS kills background apps in battery saver. | Checks `PowerManager.isIgnoringBatteryOptimizations()`; guides user to whitelist Alarmedd. |
| **Full-Screen Intent (Android 14+)** | Lock-screen UI may only show as a banner. | Declares `USE_FULL_SCREEN_INTENT` and provides a high-priority alarm notification with full-screen intent. |
| **Silent Mode / Media Volume** | Normal sound streams can be muted. | Plays via `AudioAttributes.USAGE_ALARM` (`STREAM_ALARM`), which is independent of media/ringer mute. |
| **Do Not Disturb (DND)** | Strict DND can silence alarms if unpermitted. | Declares DND guidance in the Pairing & Readiness screen so the user can allow Alarmedd to break through. |
| **Device Reboot** | `AlarmManager` clears alarms on restart. | `BootReceiver` listens for `BOOT_COMPLETED` and reschedules all enabled alarms automatically. |
| **Force-Stop** | Android blocks *all* receivers after a user Force-Stops an app. | Documented clearly; never force-stop Alarmedd in system settings. |
