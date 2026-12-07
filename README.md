# I Am Focused

A distraction-free, 100% offline Android study lock & focus companion built for **BCS** and competitive exam aspirants, with full **English** and **বাংলা** support and a modern frosted Glassmorphism UI.

---

## Key Features

### 1. Reliable Focus Lock & 3 Strictness Tiers
Every lock begins with a **5-second countdown** and includes a **30-second accidental-start cancel** grace window on the lock screen.

| Mode | Early Unlock | Emergency Calls | Allowed Study Apps | Max Duration |
| :--- | :--- | :---: | :---: | :--- |
| **Standard** *(Default)* | 3-step reflection (Quote check → 3-min cooldown → Type `QUIT STUDY`) | Allowed | Allowed | Unlimited |
| **Strict** | Not unlockable early | Allowed | Allowed | Unlimited |
| **Lockdown** | Not unlockable early | Blocked | Blocked | 12 hours |

- **Reboot & Background Survival**: Active lock state is stored in Direct-Boot protected storage (`DeviceLockStateStore`) and guarded by `AlarmManager`, `JobScheduler`, foreground service promotion, and screen-wake checks.

### 2. Optional Whitelisted Study App Mode
- Pick approved study tools (such as PDF readers, dictionaries, or note apps) from **Allowed Study Apps**.
- Launch them directly from the lock screen dock in **Standard** or **Strict** mode.
- Leaving or switching away from an allowed app immediately re-locks the device.

### 3. Lock Screen Study Tools & Visuals
- Animated **falling sand-timer** inside a gradient circular countdown ring.
- Live **clock & date** pill (helpful while status bars stay hidden).
- Tap-to-rotate **motivational quotes** in English and বাংলা.
- Built-in **Study Calculator**, offline **Ambient Rain/Brown Noise** synthesizer (`AudioTrack`), and **Emergency Dialer** (`999`, `112`, or custom number with a 20s grace window).

### 4. Subjects, Routine Scheduler & Home Screen Widget
- **Subjects**: 10 pre-seeded BCS subjects (Bangla, English, Bangladesh Affairs, International Affairs, Geography & Environment, General Science, Computer & IT, Mathematics, Mental Ability, Ethics & Good Governance) plus custom subjects in a compact 2-row foldable grid.
- **Convenient Duration Picker**: One-tap presets (`15m`–`12h`), smooth slider, quick `-15m` / `+15m` / `+1h` buttons, and expandable exact `H:M:S` input.
- **Daily/Weekly Routine Slots**: Schedule recurring study locks (`Sat–Thu`, `Every day`, or custom weekdays) with 5-minute pre-lock notifications and optional **Auto Do Not Disturb**.
- **Home Screen Widget**: Shows your exam countdown, today's focus progress, and one-tap **Lock 30m** / **Lock 1h** buttons.

### 5. Full-Featured Study Analytics
- Tapping **Today's Focus** on the home tab opens **Stats** directly.
- Filter analytics across **Today**, **7 Days**, **30 Days**, and **All Time**.
- Includes KPI cards (**Focus Time**, **Completion %**, **Current & Best Streak**, **Distractions Blocked**), **Last 7 Days Trend** bar chart, **Subject Bar Chart** & share-percentage breakdown, **10-Week Consistency Heatmap**, and **Recent Study Sessions** history.

### 6. Settings, Backup & Bilingual Experience
- **100% Offline & Private**: Zero network permission, zero analytics/tracking. Everything stays on your device in Room & DataStore.
- **JSON Backup & Restore**: Export your settings, custom subjects, scheduled slots, and study history to a `.json` file and restore anytime.
- **Themes & Languages**: Light, Dark (AMOLED-friendly), and System theme modes; instant **English / বাংলা** switching.
- **In-App FAQ & Permission Guide**: Step-by-step setup instructions including Android 13–16 **Allow Restricted Settings** fix.

---

## Permissions & Why They Are Needed

I Am Focused avoids Play-Store-restricted Accessibility Services and Device Admin APIs. Instead, it uses standard Android focus permissions locally:

| Permission | Purpose |
| :--- | :--- |
| **Display over other apps** (`SYSTEM_ALERT_WINDOW`) | Shows the lock shield immediately when leaving the lock screen or switching out of an allowed app. |
| **Usage Access** (`PACKAGE_USAGE_STATS`) | Detects foreground app switches during active lock sessions. |
| **Alarms & Reminders** (`SCHEDULE_EXACT_ALARM`) | Triggers scheduled study slots on time and powers lock watchdogs. |
| **Do Not Disturb Access** (`ACCESS_NOTIFICATION_POLICY`) | *(Optional)* Enables Auto-DND during focus sessions and restores your previous ringer profile afterward. |
| **Notifications** (`POST_NOTIFICATIONS`) | Displays the active timer status and 5-minute pre-lock slot reminders. |

### Fixing "Restricted Setting" on Android 13–16 (Sideloaded APKs)
When installing APKs directly outside Google Play, Android may gray out **Usage Access** or **Display over other apps**:
1. Open **App Info** for **I Am Focused** (accessible from the in-app Permissions / FAQ sheet).
2. Tap the **⋮** (3-dot menu) at the top-right corner of **App Info**.
3. Select **Allow restricted settings** and verify with your PIN or fingerprint.
4. Return to **Permissions** and grant **Usage Access** and **Display over other apps**.

> **Tip for Xiaomi / Oppo / Realme / Vivo / Samsung users:** Set Battery usage to **Unrestricted / No restrictions** (and enable **Autostart** where available) so background timers and scheduled slots are not killed by OEM power savers.

---

## Tech Stack & Project Structure

- **Language & UI**: Kotlin, Jetpack Compose, Material 3 (`compileSdk 36`, `targetSdk 36`, `minSdk 26`)
- **Persistence**: Room (`FocusedDatabase`, DAOs, entities) + Jetpack Preferences DataStore + Direct-Boot `SharedPreferences`
- **Background & Locking**: `FocusLockService` (Foreground `specialUse`), `LockWatchdogScheduler`, `LockWatchdogReceiver`, `LockWatchdogJobService`, `SlotScheduler`, `BootCompletedReceiver`

```text
app/src/main/java/com/iamfocused/app/
├── data/
│   ├── local/db/       # Room database, entities, DAOs
│   ├── local/prefs/    # DataStore & Direct-Boot DeviceLockStateStore
│   └── repository/     # FocusRepository & stats/backup engine
├── domain/model/       # StrictnessLevel, ActiveLockState, UserSettings, DayBitmask
├── service/            # FocusLockService, window shield, watchdogs, boot/slot receivers
├── ui/
│   ├── components/     # Glass UI components, countdown dialog, permissions & app picker
│   ├── focus/          # FocusScreen
│   ├── lockscreen/     # LockOverlayActivity & sand-timer/aurora Canvas effects
│   ├── schedule/       # ScheduleScreen & TimeSlot editor
│   ├── settings/       # SettingsScreen & FaqAndGuideSheet
│   ├── stats/          # StatsScreen (charts, heatmap, breakdown, history)
│   └── theme/          # Material 3 Light/Dark Glass theme
├── util/               # PermissionHelper, OemBatteryHelper, AmbientSoundPlayer
└── widget/             # FocusWidgetProvider
```

---

## Build & Test

```bash
# Run unit tests
./gradlew testDebugUnitTest

# Build debug APK
./gradlew assembleDebug
```

## Developer & Community
- **Developer**: [Elius Ahmed](https://github.com/eliusahmed)
- **Repository**: [github.com/eliusahmed/iamfocused](https://github.com/eliusahmed/iamfocused)
- **Telegram Community**: [t.me/IamFocusedNow](https://t.me/IamFocusedNow)
