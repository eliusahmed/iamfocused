# I Am Focused

A distraction-free Android study lock & focus companion built for **BCS** and competitive exam aspirants (English & বাংলা).

## Key Features
- **Strict Study Focus Lock**: Full-screen focus lock overlay (`SYSTEM_ALERT_WINDOW` + foreground watchdog) with pre-lock 5-second countdown, falling colored sand-timer visualization, live lock-screen clock/date, and reboot persistence.
- **Optional Whitelisted Study App Mode**: Allow selected study apps (e.g., PDF reader, dictionary, notes) during a lock while automatically re-locking whenever you switch away.
- **Routine & Subject Tracker**: Daily/weekly time slots, 10 pre-seeded BCS subjects, custom subjects, daily study goal, exam countdown, and streak/statistics tracking.
- **Glassmorphism UI**: Pitch-black AMOLED dark theme, frosted Glass UI across screens, bilingual (English / বাংলা) support, ambient study sounds, and home-screen widget.
- **100% Offline & Privacy-First**: Room + DataStore local storage with JSON backup export/restore and zero tracking.

## Developer & Community
- **Developer**: [Elius Ahmed](https://github.com/eliusahmed)
- **Telegram Group**: [t.me/IamFocusedNow](https://t.me/IamFocusedNow)

## Tech Stack
- Kotlin + Jetpack Compose + Material 3
- Room Database + Preferences DataStore
- Foreground Service + AlarmManager + JobScheduler Watchdogs
- Target SDK 36 / Min SDK 26

## Build
```bash
./gradlew testDebugUnitTest assembleDebug
```

