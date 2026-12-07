# Changelog

All notable changes to **I Am Focused** (`com.iamfocused.app`) are documented in this file.

## [1.0.2] - 2026-12-07

### Highlights & UI
- **Version Bump**: Updated app version to `1.0.2` (`versionCode = 2`).
- **Subject Breakdown Chart Upgrade**: Replaced single-word `.take(7)` truncation with horizontally scrollable `80.dp` columns (stretching evenly when 1–3 subjects exist), aligned 2-line captions showing full English/বাংলা subject names, and interactive tap-to-highlight selection synced across the chart bars, breakdown rows, and header pill.

### Battery & Recovery
- **Screen-Off Battery Optimization**: Suspended foreground guard polling (`guardJob`) and countdown/notification IPC updates (`timerJob`) completely while the screen is off (`ACTION_SCREEN_OFF` / `isInteractive`), increased active guard interval to `250ms` and lock-screen clock updates to `1000ms`, capped lock-screen particle animation at ~30fps (`33ms` frame pacing with `22s`/`28s` aurora cycles), and backed off screen-off watchdog alarms to `120s`.
- **Reliable Quick Settings Stop Recovery**: Added an instant `~1.5s` `onDestroy()` fast-recovery hook alongside exact `AlarmManager.setAlarmClock` (`8s` active / `120s` screen-off) and `JobScheduler` (`12–20s`) watchdogs with immediate `8s` resync on screen wake, preserving Android 12+ background lock recovery even when killed via `Active Apps -> Stop`.

### Fixes & Stability
- **Eliminated Overlay Ping-Pong Loops**: Capped relaunch attempts (`MAX_REASSERT_ATTEMPTS = 2`), added `hasSettledFocus` hysteresis (`320ms`), updated the live countdown timer in-place inside `LockWindowOverlay`, and removed `FLAG_ACTIVITY_REORDER_TO_FRONT` / transition animations during notifications, Recents, and external app switches.
- **Reinforced Immersive Fullscreen Lock**: Applied `android:windowFullscreen=true`, `OnApplyWindowInsetsListener` bar re-hiding, and `LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES` to keep system/QS bars locked down across custom ROMs and Android 15–17 devices.
- **Clean Return to App**: Returned directly to `MainActivity` when a focus timer finishes naturally or is unlocked early instead of dismissing to the Home screen.

## [1.0.1] - 2026-12-07

### Highlights & Added
- **Focus Lock Engine**: Play-Store-compliant phone locking using Foreground Service (`specialUse`), `SYSTEM_ALERT_WINDOW`, `PACKAGE_USAGE_STATS`, Direct-Boot `DeviceLockStateStore`, and `AlarmManager` + `JobScheduler` watchdogs that survive device reboots and background kills.
- **3 Strictness Tiers**:
  - **Standard (Default)**: Early unlock requires a 3-step reflection flow (motivational quote confirmation → 3-minute cooldown wait → typing `"QUIT STUDY"`). Emergency calls and Allowed Study Apps remain accessible.
  - **Strict**: Non-unlockable before the timer completes, while keeping Emergency Calls and Allowed Study Apps accessible.
  - **Lockdown (Max 12h)**: Non-unlockable pure focus mode with Emergency Calls and Allowed Study Apps disabled.
- **Pre-Lock Safety Controls**: 5-second frosted-glass countdown before locking (`Lock Now` / `Cancel`) plus a 30-second accidental-start cancel window on the lock screen.
- **Optional Whitelisted Study App Mode**: Launch approved study apps (PDF readers, dictionaries, notes) from the lock screen; exiting an allowed app immediately re-locks the phone.
- **Lock Screen Experience**: Falling colored sand-timer animation inside the circular countdown ring, live clock & date pill, rotating motivational quotes (EN/বাংলা), offline brown/rain ambient sound generator, built-in calculator, and emergency dialer.
- **Routine Scheduler & BCS Subjects**: Pre-seeded 10 BCS subjects plus custom subjects in a compact 2-row foldable grid, convenient lock duration selector (one-tap presets, slider, `-15m`/`+15m`/`+1h`, exact `H:M:S`), recurring time slots (`Sat–Thu`, `Every day`, custom weekdays) with 5-minute pre-lock warnings, and Auto Do Not Disturb.
- **Full-Featured Stats & Analytics**: Timeframe selector (`Today`, `7 Days`, `30 Days`, `All Time`), KPI cards (Focus Time, Completion %, Current & Best Streak, Distractions Blocked), **Last 7 Days Trend** bar chart, **Subject Bar Chart** & breakdown with share percentages, **10-Week Consistency Heatmap**, and **Recent Study Sessions** history.
- **Settings, Backup & Guide**: Full Glass UI Settings screen, JSON export/restore backup, stats reset, English & বাংলা localization, Light/Dark/System themes, Home Screen Quick-Lock Widget (`30m` / `1h`), and an expandable **FAQ & Permission Guide** including Android 13–16 *Allow Restricted Settings* instructions.

### Fixes & Stability
- Fixed background guard stall when `UsageEvents` returns no new events after 20+ seconds by tracking `LockOverlayActivity` visibility, confirmed external study apps, and dynamic screen-on/unlock broadcasts.
- Promoted `FocusLockService` synchronously in `onStartCommand` to prevent Android 12+ `ForegroundServiceDidNotStartInTimeException`.
- Tuned watchdog intervals (`12s` alarm / `12–20s` job) and added `MY_PACKAGE_REPLACED` handling for reliable OEM persistence.
- Fixed lock-screen focus/overlay ping-pong shaking during notification shade swipes and multi-activity study-app transitions.
- Fixed incoming caller-ID / dialer overlays (Truecaller, Eyecon, CallApp, Hiya) and unresponsive `"Tap anywhere to return"` shield states via `onNewIntent` and automatic shield cleanup.
- Fixed English unit labels (`h`/`m`) appearing with Bangla (`মি`) in Stats analytics and improved 5-second countdown dialog theme contrast.

