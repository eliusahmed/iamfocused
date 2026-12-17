## v1.0.8 (2026-12-17) — `versionCode = 8`

**Schema:** `FocusedDatabase` unchanged at `version = 1` (zero migrations).  
**Core files changed:** 10 UI/data/pref files + `FocusLockService.kt` + 2-line `FocusAntiTamperService.kt` exemption (`anti_tamper_accessibility_config.xml` untouched).

### Features
- Added 4 lock screen presets (`AMOLED_MINIMAL`, `ASPIRANT_MOTIVATION`, `POMODORO_CYCLE`, `AMBIENT_CLASSIC`) with shared `safeDrawing` header and live countdown.
- Added interactive Calendar view inside Analytics.
- Made `WhitelistedAppsSheet` a non-swipeable full-screen picker with a pinned bottom footer.
- Added `RingtoneManager` completion tone picker (`lockEndToneUri`) wired to `SessionCompleteAlarmReceiver`.

### Enforcement Fixes
- Kept enforcement grounded on the clean `v1.0.7` baseline with minimal targeted patches (avoided prior large service refactor).
- `queryForegroundInfo()`: Stateful `activeLauncherKeys` (immune to mid-transition bounces like `ARFilePickerActivity`), `leftAuthToLauncher` override for exiting OEM biometric prompts (`NTAppLockerActivity`) before unlocking, and same-ms `paused-null` → `EXITED_ALLOWED_APP_SENTINEL` fallback.
- `guardJob`: Moved `isLauncherPackage` and `isAllowedPackage` checks above `isTransientOrEmpty && wasInWhitelistedApp` so allowed apps clear launch grace immediately.
- `resolveDynamicPickerPackages()` / `TRANSIENT_SYSTEM_PACKAGES`: Scoped dynamic pickers to `FLAG_SYSTEM` / `FLAG_UPDATED_SYSTEM_APP` only and removed blanket `com.google.android.apps.photos` exemption (explicit picker/crop/get-content classes only).
- `updateFloatingBypassState()`: Runs even when `LockOverlayActivity.hasSettledFocus == true`, keeping `LockWindowOverlay` visible above `mode=pinnedwindow` overlays until `ACTIVITY_STOPPED`, active phone call, or session end.
- Cached `CATEGORY_HOME` package lookup for 5s inside `isLauncherPackage()`.
- Added `com.nothing.applocker` / `ntapplocker` exemption in `FocusAntiTamperService.kt`.

### Verification (Nothing OS)
- Verified instant Recents relock (~1–187 ms in `FLS_DBG` trace; ~20–46 ms typical) on Adobe Reader, Adobe Scan, Google Photos, WhatsApp (pre- and post-biometric), WhatsApp Business, Xodo, and ChatGPT (`photopicker` remained usable).
- Verified `FocusLockService` automatically recovered and resumed locking after an external process kill.
- Remove temporary `FLS_DBG` logging before final build/tag.

### Known / Backlog (`v1.0.9`)
- **Root / Xposed:** Tools with root force-stop privileges (e.g., Xposed Edge Pro) sit outside the non-root sandbox and can bypass user-space lock guards.
- **Gemini cold launch:** `com.google.apps.tiktok.nav.gateway.AnimatedGatewayActivity` triggers one bounce on cold tap before `robin.main.MainActivity` opens cleanly on the second tap.
- Cross-OEM check (e.g., Tecno HiOS cold-start grace) to confirm parity after the `v1.0.8` updates.
