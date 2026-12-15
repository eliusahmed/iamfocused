<div align="center">

# I Am Focused

**A 100% offline, distraction-free Android study lock & focus companion built for students and competitive exam aspirants.**

*Full **English** & **বাংলা** localization • Light & AMOLED Dark UI • Open-Source & Ad-Free*

<p>
  <a href="https://github.com/eliusahmed/iamfocused/releases/latest">
    <img src="https://img.shields.io/github/v/release/eliusahmed/iamfocused?style=flat-square&color=10b981&label=Latest%20Release" alt="Latest Release v1.0.7" />
  </a>
  <img src="https://img.shields.io/badge/Android-7.0%2B%20%7C%20API%2024%E2%80%9336-3DDC84?style=flat-square&logo=android&logoColor=white" alt="Android 7.0+ | API 24-36" />
  <img src="https://img.shields.io/badge/Stack-Kotlin%20%E2%80%A2%20Jetpack%20Compose%20%E2%80%A2%20Material%203-7F52FF?style=flat-square&logo=kotlin&logoColor=white" alt="Kotlin, Jetpack Compose, Material 3" />
  <img src="https://img.shields.io/badge/Privacy-100%25%20Offline%20%E2%80%A2%20Ad--Free%20%E2%80%A2%20Open%20Source-0f172a?style=flat-square" alt="100% Offline, Ad-Free, Open Source" />
</p>

### [Download Latest APK (v1.0.7)](https://github.com/eliusahmed/iamfocused/releases/latest)

[Features](#core-features) • [Screenshots](#screenshots) • [Download](#installation-updating--oem-setup) • [Permissions & Privacy](#privacy--transparency) • [Tech Stack](#tech-stack--architecture) • [Build from Source](#build-from-source)

</div>

---

## Why I Am Focused?

| Capability | I Am Focused (`v1.0.7`) | Generic Phone Lockers / Detox Apps |
| :--- | :---: | :---: |
| **100% Offline Privacy** | ✅ Zero internet permission, zero trackers | ❌ Cloud accounts, analytics, or telemetry |
| **Ads & Paywalls** | ✅ Completely free & open-source | ❌ Subscriptions, ads, or locked tiers |
| **Study Tracking & Exam Countdown** | ✅ Subject-wise stats, goals, streaks & countdown | ⚠️ Basic screen-time counters only |
| **Pomodoro + Lock-Screen Tools** | ✅ `25/5` & `50/10` cycles, To-Dos & ambient audio | ❌ Usually separate paid apps |
| **Smart Study App Whitelist** | ✅ PDFs, AI tools & Dual/Cloned apps supported | ⚠️ Often breaks on OEM App Lock or Dual Apps |
| **Optional Anti-Tamper Protection** | ✅ Opt-in Device Admin & scoped Accessibility Guard | ❌ Either missing or always mandatory |
| **Bilingual UI** | ✅ Full **English** & **বাংলা** | ❌ English-only |

---

## Core Features

### Focus & Study Engine
- **3 Strictness Tiers:** Choose **Standard** *(3-step reflection unlock)*, **Strict** *(no early unlock; calls & allowed study apps stay accessible)*, or **Lockdown** *(maximum focus; blocks all external apps and calls)*.
- **Recurring Daily Schedules:** Create study time slots with fast **alarm-style Start/End time pickers**, duration preview, compact single-row repeat days, automatic DND activation, and a `"Scheduled"` badge on slot-triggered lock screens.
- **Subjects, Goals & Interactive Calendar Analytics:** Comes with 10 editable/archivable starter subjects, custom subject colors, daily focus goals (up to 24h), study streaks, subject breakdowns, sub-minute (`<1m`) session formatting, and an **Overview | Calendar** view with monthly indicators, per-day session/schedule details, and 1-tap navigation from the Focus dashboard's upcoming-slot pill.

### Pomodoro & Lock Screen Studio
- **Auto-Rollover Pomodoro Cycles:** Built-in `25/5` and `50/10` cycles with round counters, ongoing break status notifications, and 30-second break-ending warnings.
- **Lock Screen Studio (with Live Preview):** Set a custom gallery wallpaper with a `25%`–`85%` dim slider, pin a personal motivational quote or dua, and preview changes in real time.
- **Lock-Screen To-Dos & Display Timer:** Tick off up to 3 active checklist tasks directly from the lock screen, and choose a display-off timeout (`Default`, `30s`, `1m`, `5m`, `10m`, `Custom`, or **`Keep On`**) to watch your countdown and quote without premature dimming.
- **Offline Procedural Ambient Audio:** Zero-bloat `AudioTrack`-generated **Brown Noise**, **Soft Fan**, **Rain**, and **White Noise**—no external MP3 assets or internet required.
- **Reliable Screen-Off Completion Alerts:** Uses `AlarmManager.setExactAndAllowWhileIdle` (with safe fallback) and a dedicated `focus_complete_v2` notification channel so end-of-session sound and vibration fire reliably even with the screen off.

### Smart Whitelist & Multi-Layer Anti-Tamper
- **Allowed Study Apps (Primary & Dual/Work Profiles):** Whitelist PDF readers, ChatGPT, Gemini, Live MCQ, dictionaries, or cloned/dual apps with API 34+ Background Activity Launch support, OEM App Lock grace, and instant re-lock when you exit.
- **Optional Uninstall Protection (Device Admin):** Opt-in toggle in *Focus & Lock Controls* and *Permissions & Battery Guide* to prevent accidental uninstallation while locked (can be toggled off anytime).
- **Optional Anti-Tamper Guard (Scoped Accessibility):** Strictly opt-in, package-filtered `AccessibilityService` (`com.android.settings`, `com.android.systemui`, and OEM security managers) that blocks **Force Stop**, **Quick Settings Active Apps**, **Device Admin** deactivation, **Date & Time** tampering, and **split-screen / floating mini-windows** over whitelisted apps during active focus locks—with zero node traversal when unlocked.
- **Split-Screen & Monotonic Clock Hardening:** `LockOverlayActivity` disables multi-window/PiP resizing and reasserts full-screen on focus loss, while active lock timers use monotonic `SystemClock.elapsedRealtime()` reconciled with `BOOT_COUNT` on reboot so changing system date/time cannot end a session early.

### 4×2 AMOLED Home-Screen Widget
- Displays your target exam name, today's focus progress, remaining days (or study streak), and pinned/daily-rotating quote.
- Dual-state bottom bar: 1-tap **`25m`**, **`45m`**, **`1h`**, and **`Pomo`** quick-lock buttons when idle, or a live **`Focusing • Ends ...`** status pill when locked.

### Bilingual, Themeable & Portable
- Switch seamlessly between **English** and **বাংলা** and across **System**, **Light**, and **AMOLED Dark** themes.
- Export and restore your subjects, schedules, stats, and preferences offline via portable **JSON backup** (`v1.0.5`+ backward-compatible).

---

## Screenshots

<!-- Drop PNG captures into docs/screenshots/ matching the filenames below -->
<div align="center">
<table>
  <tr>
    <td align="center"><b>Focus Dashboard</b></td>
    <td align="center"><b>Lock Screen Studio</b></td>
    <td align="center"><b>Allowed Study Apps</b></td>
    <td align="center"><b>4×2 AMOLED Widget</b></td>
  </tr>
  <tr>
    <td><img src="docs/screenshots/focus_dashboard.png" alt="Focus Dashboard" width="200" /></td>
    <td><img src="docs/screenshots/lock_screen_studio.png" alt="Lock Screen Studio" width="200" /></td>
    <td><img src="docs/screenshots/whitelist_sheet.png" alt="Allowed Study Apps" width="200" /></td>
    <td><img src="docs/screenshots/home_widget.png" alt="4x2 AMOLED Home Widget" width="200" /></td>
  </tr>
</table>
</div>

---

## Installation, Updating & OEM Setup

1. Download the latest universal APK from [**GitHub Releases (v1.0.7)**](https://github.com/eliusahmed/iamfocused/releases/latest).
2. Open the APK on your Android device (`Android 7.0+`, API `24–36`) and allow installing from your browser/file manager if prompted.
3. Grant **Display Over Other Apps** and **Usage Access** in the setup sheet (optional permissions like DND, Device Admin, and Anti-Tamper Guard can be enabled anytime from Settings).

> **Updating from `v1.0.5` or `v1.0.6`:** Install `v1.0.7` directly over your existing app—your subjects, study history, schedules, notes, and settings are preserved automatically (`FocusedDatabase` stays at `version = 1`).

<details>
<summary><b>OEM Battery, Restricted Settings & Lock Reliability Tips (Samsung, Xiaomi, Honor, Tecno)</b></summary>

- **Samsung (One UI):**
  - If sideloading is blocked, temporarily turn off **Auto Blocker** in *Settings → Security and privacy*.
  - If Accessibility or Usage Access is grayed out (*"Restricted setting"*), open *App Info → ⋮ (top-right) → Allow restricted settings*.
- **Xiaomi / Redmi / Poco (MIUI / HyperOS):**
  - Enable **Autostart** in *App Info*, set Battery Saver to **No restrictions**, and lock **I Am Focused** in Recents.
- **Honor (MagicOS) & Huawei:**
  - Open *Settings → Battery → App launch → I Am Focused → Manage manually* and enable **Auto-launch**, **Secondary launch**, and **Run in background**.
- **Tecno / Infinix (HiOS / XOS):**
  - Exempt **I Am Focused** in *Phone Master / Battery Lab* and enable **Allow background activity** so screen-off `AlarmManager` completion alerts fire on time.

</details>

---

## Privacy & Transparency

**I Am Focused** does **not** request `INTERNET` permission. Every study session, note, wallpaper, and backup file stays 100% on your device—with zero ads, zero analytics, and zero cloud tracking.

| Permission / Capability | Required? | Why It Is Used |
| :--- | :---: | :--- |
| **Usage Access** (`PACKAGE_USAGE_STATS`) | Required | Detects distracting app launches during an active lock so allowed study apps stay open and everything else re-locks. |
| **Display Over Other Apps** (`SYSTEM_ALERT_WINDOW`) | Required | Displays the full-screen focus lock and shield overlay over distracting apps. |
| **Exact Alarms & Battery Exemption** | Recommended | Keeps scheduled study slots, Pomodoro breaks, and screen-off session completion alerts accurate. |
| **Do Not Disturb Access** | Optional | Silences social notifications automatically while studying while allowing calls in Standard/Strict modes. |
| **Device Admin** (`BIND_DEVICE_ADMIN`) | Optional | Prevents uninstalling the app while Uninstall Protection is toggled ON (no wipe or password policies). |
| **Accessibility Service** (`FocusAntiTamperService`) | Optional | Strictly scoped to Settings & SystemUI to block *Force Stop*, *Active Apps*, and *Device Admin* changes only while locked. |

---

## Tech Stack & Architecture

- **Language & UI:** Kotlin, Jetpack Compose (BOM), Material 3 (`1.0.7` / `versionCode = 7`, `minSdk = 24`, `targetSdk = 36`, Java 17 + core library desugaring)
- **Local Persistence:** Room (`FocusedDatabase`, `version = 1` via KSP), Jetpack DataStore Preferences, Direct-Boot Device-Protected `SharedPreferences` (`DeviceLockStateStore`)
- **Background & Scheduling:** `ForegroundService` (`specialUse`), `AlarmManager` (`SessionCompleteAlarmReceiver`, `LockWatchdogReceiver`, `SlotAlarmReceiver`, `PomodoroAlarmReceiver`), `JobScheduler` (`LockWatchdogJobService`)
- **Audio & Home Widget:** Procedural `AudioTrack` noise synthesis (`AmbientSoundPlayer`) and pure XML `RemoteViews` app widget (`FocusWidgetProvider`)

---

## Build from Source

```bash
git clone https://github.com/eliusahmed/iamfocused.git
cd iamfocused
./gradlew assembleDebug
```

---

<div align="center">

Built by **Elius Ahmed** • Join the community on [Telegram](https://t.me/IamFocusedNow)

</div>
