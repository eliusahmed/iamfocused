package com.iamfocused.app

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.CenterFocusStrong
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.StrictnessLevel
import com.iamfocused.app.ui.MainViewModel
import com.iamfocused.app.ui.components.AppGlassBackground
import com.iamfocused.app.ui.components.BRUTAL_QUOTES
import com.iamfocused.app.ui.components.BrutalQuoteBanner
import com.iamfocused.app.ui.components.ExamDatePickerDialog
import com.iamfocused.app.ui.components.NotesBottomSheet
import com.iamfocused.app.ui.components.PermissionSetupSheet
import com.iamfocused.app.ui.components.PreLockCountdownDialog
import com.iamfocused.app.ui.components.WhatsNewDialog
import com.iamfocused.app.ui.components.WhitelistedAppsSheet
import com.iamfocused.app.ui.components.bi
import com.iamfocused.app.ui.components.formatDurationSeconds
import com.iamfocused.app.ui.focus.FocusScreen
import com.iamfocused.app.ui.lockscreen.LockOverlayActivity
import com.iamfocused.app.ui.schedule.ScheduleScreen
import com.iamfocused.app.ui.settings.SettingsScreen
import com.iamfocused.app.ui.stats.StatsScreen
import com.iamfocused.app.ui.theme.FocusedTheme
import com.iamfocused.app.ui.theme.LocalIsDarkGlass
import com.iamfocused.app.util.PermissionHelper
import com.iamfocused.app.widget.FocusWidgetProvider
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.random.Random

private data class PendingLockRequest(
    val subjectId: Long,
    val subjectLabel: String,
    val durationSeconds: Long,
    val strictness: StrictnessLevel
)

class MainActivity : ComponentActivity() {

    private val viewModel: MainViewModel by viewModels {
        MainViewModel.Factory(application)
    }

    private var pendingWidgetMinutes by mutableIntStateOf(0)
    private var pendingWidgetPomodoro by mutableStateOf(false)
    private var launchedFromWidget by mutableStateOf(false)

    private fun consumeWidgetLaunchIntent(intent: Intent?) {
        if (intent == null) return
        val quickMins = intent.getIntExtra(FocusWidgetProvider.EXTRA_WIDGET_QUICK_MINUTES, 0)
        val quickPomo = intent.getBooleanExtra(FocusWidgetProvider.EXTRA_WIDGET_QUICK_POMODORO, false)
        if (quickMins > 0) {
            pendingWidgetMinutes = quickMins
            launchedFromWidget = true
            intent.removeExtra(FocusWidgetProvider.EXTRA_WIDGET_QUICK_MINUTES)
        }
        if (quickPomo) {
            pendingWidgetPomodoro = true
            launchedFromWidget = true
            intent.removeExtra(FocusWidgetProvider.EXTRA_WIDGET_QUICK_POMODORO)
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        consumeWidgetLaunchIntent(intent)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        consumeWidgetLaunchIntent(intent)

        setContent {
            val settings by viewModel.settings.collectAsStateWithLifecycle()
            val subjects by viewModel.subjects.collectAsStateWithLifecycle()
            val allSubjects by viewModel.allSubjects.collectAsStateWithLifecycle()
            val slots by viewModel.slots.collectAsStateWithLifecycle()
            val activeLock by viewModel.activeLock.collectAsStateWithLifecycle()
            val todayMinutes by viewModel.todayMinutes.collectAsStateWithLifecycle()
            val stats by viewModel.stats.collectAsStateWithLifecycle()

            val context = LocalContext.current
            val lifecycleOwner = LocalLifecycleOwner.current

            var permissionStatus by remember { mutableStateOf(PermissionHelper.checkAll(context)) }
            var selectedTab by remember { mutableIntStateOf(0) }
            var statsInitialCalendar by remember { mutableStateOf(false) }
            var showPermissions by remember { mutableStateOf(false) }
            var showSettings by remember { mutableStateOf(false) }
            var showNotesSheet by remember { mutableStateOf(false) }
            var notesList by remember { mutableStateOf(DeviceLockStateStore.getNotes(context)) }
            var showExamDatePicker by remember { mutableStateOf(false) }
            var showWhitelistSheet by remember { mutableStateOf(false) }
            var pendingLockRequest by remember { mutableStateOf<PendingLockRequest?>(null) }
            var todayDate by remember { mutableStateOf(LocalDate.now()) }
            var quoteIndex by remember { mutableIntStateOf(Random.nextInt(BRUTAL_QUOTES.size)) }

            fun pickRandomQuote() {
                if (BRUTAL_QUOTES.size <= 1) return
                var next = Random.nextInt(BRUTAL_QUOTES.size)
                if (next == quoteIndex) {
                    next = (quoteIndex + 1) % BRUTAL_QUOTES.size
                }
                quoteIndex = next
            }

            DisposableEffect(lifecycleOwner) {
                val observer = LifecycleEventObserver { _, event ->
                    if (event == Lifecycle.Event.ON_RESUME) {
                        permissionStatus = PermissionHelper.checkAll(context)
                        todayDate = LocalDate.now()
                        notesList = DeviceLockStateStore.getNotes(context)
                        pickRandomQuote()
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            // Hide from Recents and redirect straight to LockOverlayActivity while a lock session is active
            LaunchedEffect(activeLock.isLocked, activeLock.endAtMs) {
                val dpLocked = DeviceLockStateStore.read(context).isLocked
                val lockedNow = activeLock.isLocked &&
                    activeLock.endAtMs > System.currentTimeMillis() &&
                    dpLocked
                val am = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
                am.appTasks.forEach { it.setExcludeFromRecents(lockedNow) }
                if (lockedNow) {
                    startActivity(
                        Intent(this@MainActivity, LockOverlayActivity::class.java)
                            .addFlags(Intent.FLAG_ACTIVITY_REORDER_TO_FRONT or Intent.FLAG_ACTIVITY_NO_ANIMATION)
                    )
                }
            }

            LaunchedEffect(pendingWidgetMinutes, pendingWidgetPomodoro, subjects, activeLock.isLocked, activeLock.endAtMs) {
                val mins = pendingWidgetMinutes
                val pomo = pendingWidgetPomodoro
                if (mins <= 0 && !pomo) return@LaunchedEffect

                val status = PermissionHelper.checkAll(context)
                if (!status.isCoreLockReady) {
                    pendingWidgetMinutes = 0
                    pendingWidgetPomodoro = false
                    selectedTab = 0
                    showSettings = false
                    showPermissions = true
                    return@LaunchedEffect
                }

                val dpLocked = DeviceLockStateStore.read(context).isLocked
                val lockedNow = (activeLock.isLocked && activeLock.endAtMs > System.currentTimeMillis()) || dpLocked
                if (lockedNow) {
                    pendingWidgetMinutes = 0
                    pendingWidgetPomodoro = false
                    return@LaunchedEffect
                }

                val subjectId = subjects.firstOrNull()?.id ?: 1L
                pendingWidgetMinutes = 0
                pendingWidgetPomodoro = false
                if (pomo) {
                    viewModel.startPomodoro(
                        subjectId = subjectId,
                        workDurationSec = 25 * 60L,
                        breakDurationSec = 5 * 60L,
                        totalRounds = 4,
                        strictness = settings.defaultStrictness,
                        enableDnd = settings.autoDndQuickLock
                    )
                } else {
                    viewModel.startQuickLock(
                        subjectId = subjectId,
                        durationSeconds = mins * 60L,
                        strictness = settings.defaultStrictness,
                        enableDnd = settings.autoDndQuickLock
                    )
                }
            }

            FocusedTheme(themeMode = settings.themeMode) {
                val isBangla = settings.language == AppLanguage.BANGLA
                val isDarkGlass = LocalIsDarkGlass.current
                val daysLeft = ChronoUnit.DAYS.between(
                    todayDate,
                    LocalDate.ofEpochDay(settings.examEpochDay)
                ).coerceAtLeast(0L)

                AppGlassBackground {
                    if (showSettings) {
                        SettingsScreen(
                            settings = settings,
                            permissionStatus = permissionStatus,
                            onBack = { showSettings = false },
                            onUpdateExam = viewModel::updateExamGoal,
                            onOpenExamDatePicker = { showExamDatePicker = true },
                            onUpdateDailyGoal = viewModel::updateDailyGoal,
                            onSetDefaultStrictness = viewModel::setDefaultStrictness,
                            onSetAutoDnd = viewModel::setAutoDndQuickLock,
                            onSetLanguage = viewModel::setLanguage,
                            onSetTheme = viewModel::setThemeMode,
                            onSetLockEndSound = viewModel::setLockEndSoundEnabled,
                            onSetLockEndVibration = viewModel::setLockEndVibrationEnabled,
                            onSetCustomWallpaper = viewModel::setCustomWallpaper,
                            onSetWallpaperDimAlpha = viewModel::setWallpaperDimAlpha,
                            onSetCustomPinnedQuote = viewModel::setCustomPinnedQuote,
                            onSetShowLockScreenTodos = viewModel::setShowLockScreenTodos,
                            onSetLockScreenTimeout = viewModel::setLockScreenTimeoutSeconds,
                            onSetLockScreenPreset = viewModel::setLockScreenPreset,
                            onSetLockEndToneUri = viewModel::setLockEndToneUri,
                            onOpenWhitelist = { showWhitelistSheet = true },
                            onOpenPermissions = { showPermissions = true },
                            onExportBackup = viewModel::exportBackupToUri,
                            onImportBackup = viewModel::importBackupFromUri,
                            onResetStats = viewModel::resetStudyStats
                        )
                    } else {
                        Scaffold(
                            containerColor = Color.Transparent,
                            contentColor = MaterialTheme.colorScheme.onBackground,
                            topBar = {
                                TopAppBar(
                                    colors = TopAppBarDefaults.topAppBarColors(
                                        containerColor = Color.Transparent,
                                        titleContentColor = MaterialTheme.colorScheme.onBackground,
                                        actionIconContentColor = MaterialTheme.colorScheme.onBackground
                                    ),
                                    title = {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            Text(
                                                text = bi(isBangla, "I Am Focused", "আই অ্যাম ফোকাসড"),
                                                fontWeight = FontWeight.Bold
                                            )
                                            Box(
                                                modifier = Modifier
                                                    .clip(RoundedCornerShape(50))
                                                    .background(
                                                        if (isDarkGlass) Color(0x332DD4BF)
                                                        else MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.85f)
                                                    )
                                                    .clickable { showExamDatePicker = true }
                                                    .padding(horizontal = 10.dp, vertical = 4.dp)
                                            ) {
                                                Text(
                                                    text = bi(isBangla, "${daysLeft}d left", "${daysLeft} দিন বাকি"),
                                                    style = MaterialTheme.typography.labelMedium,
                                                    color = MaterialTheme.colorScheme.primary,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                            }
                                        }
                                    },
                                    actions = {
                                        IconButton(onClick = {
                                            notesList = DeviceLockStateStore.getNotes(context)
                                            showNotesSheet = true
                                        }) {
                                            Box {
                                                Icon(
                                                    Icons.Rounded.Checklist,
                                                    contentDescription = bi(isBangla, "Notes", "নোট")
                                                )
                                                if (notesList.any { !it.isDone }) {
                                                    Box(
                                                        modifier = Modifier
                                                            .align(Alignment.TopEnd)
                                                            .size(8.dp)
                                                            .clip(CircleShape)
                                                            .background(Color(0xFF2DD4BF))
                                                    )
                                                }
                                            }
                                        }
                                        IconButton(onClick = { showSettings = true }) {
                                            Icon(Icons.Rounded.Settings, contentDescription = "Settings")
                                        }
                                    }
                                )
                            },
                            bottomBar = {
                                Column {
                                    BrutalQuoteBanner(
                                        isBangla = isBangla,
                                        quoteIndex = quoteIndex,
                                        onTapNext = { pickRandomQuote() }
                                    )
                                    NavigationBar(
                                        containerColor = if (isDarkGlass) {
                                            Color(0xD60A111E)
                                        } else {
                                            Color(0xDDF7FBF9)
                                        },
                                        contentColor = MaterialTheme.colorScheme.onSurface
                                    ) {
                                        val navItemColors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            indicatorColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                        )
                                        NavigationBarItem(
                                            selected = selectedTab == 0,
                                            onClick = {
                                                selectedTab = 0
                                                pickRandomQuote()
                                            },
                                            colors = navItemColors,
                                            icon = { Icon(Icons.Rounded.CenterFocusStrong, contentDescription = null) },
                                            label = { Text(bi(isBangla, "Focus", "ফোকাস")) }
                                        )
                                        NavigationBarItem(
                                            selected = selectedTab == 1,
                                            onClick = {
                                                selectedTab = 1
                                                pickRandomQuote()
                                            },
                                            colors = navItemColors,
                                            icon = { Icon(Icons.Rounded.Schedule, contentDescription = null) },
                                            label = { Text(bi(isBangla, "Schedule", "রুটিন")) }
                                        )
                                        NavigationBarItem(
                                            selected = selectedTab == 2,
                                            onClick = {
                                                statsInitialCalendar = false
                                                selectedTab = 2
                                                pickRandomQuote()
                                            },
                                            colors = navItemColors,
                                            icon = { Icon(Icons.Rounded.BarChart, contentDescription = null) },
                                            label = { Text(bi(isBangla, "Stats", "পরিসংখ্যান")) }
                                        )
                                    }
                                }
                            }
                        ) { innerPadding ->
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(innerPadding)
                            ) {
                                when (selectedTab) {
                                    0 -> FocusScreen(
                                        settings = settings,
                                        subjects = subjects,
                                        slots = slots,
                                        todayMinutes = todayMinutes,
                                        streakDays = stats.streakDays,
                                        permissionStatus = permissionStatus,
                                        onOpenStats = {
                                            statsInitialCalendar = false
                                            selectedTab = 2
                                            pickRandomQuote()
                                        },
                                        onOpenCalendar = {
                                            statsInitialCalendar = true
                                            selectedTab = 2
                                            pickRandomQuote()
                                        },
                                        onOpenPermissions = { showPermissions = true },
                                        onOpenWhitelist = { showWhitelistSheet = true },
                                        onAddSubject = viewModel::addCustomSubject,
                                        onUpdateSubject = viewModel::updateSubject,
                                        onDeleteSubject = viewModel::deleteSubject,
                                        onStartPomodoro = { subjectId, workSec, breakSec, rounds, strictness ->
                                            viewModel.startPomodoro(
                                                subjectId = subjectId,
                                                workDurationSec = workSec,
                                                breakDurationSec = breakSec,
                                                totalRounds = rounds,
                                                strictness = strictness,
                                                enableDnd = settings.autoDndQuickLock
                                            )
                                        },
                                        onStartNextPomodoroNow = viewModel::startNextPomodoroRoundNow,
                                        onStopPomodoro = viewModel::stopPomodoro,
                                        onStartLock = { subjectId, durationSeconds, strictness ->
                                            val sub = subjects.firstOrNull { it.id == subjectId }
                                            val label = if (isBangla) {
                                                sub?.nameBn ?: "পড়াশোনা"
                                            } else {
                                                sub?.nameEn ?: "Study Focus"
                                            }
                                            pendingLockRequest = PendingLockRequest(
                                                subjectId = subjectId,
                                                subjectLabel = label,
                                                durationSeconds = durationSeconds,
                                                strictness = strictness
                                            )
                                        }
                                    )
                                    1 -> ScheduleScreen(
                                        settings = settings,
                                        slots = slots,
                                        subjects = subjects,
                                        allSubjects = allSubjects,
                                        onToggleSlot = viewModel::toggleSlot,
                                        onSaveSlot = viewModel::saveSlot,
                                        onDeleteSlot = viewModel::deleteSlot
                                    )
                                    2 -> StatsScreen(
                                        settings = settings,
                                        stats = stats,
                                        slots = slots,
                                        initialViewCalendar = statsInitialCalendar,
                                        onOpenFocus = {
                                            selectedTab = 0
                                            pickRandomQuote()
                                        },
                                        onOpenSchedule = {
                                            selectedTab = 1
                                            pickRandomQuote()
                                        }
                                    )
                                }
                            }
                        }
                    }
                }

                if (showNotesSheet) {
                    NotesBottomSheet(
                        notes = notesList,
                        isBangla = isBangla,
                        onAddNote = { text -> notesList = DeviceLockStateStore.addNote(context, text) },
                        onToggleNote = { idx -> notesList = DeviceLockStateStore.toggleNote(context, idx) },
                        onDeleteNote = { idx -> notesList = DeviceLockStateStore.deleteNote(context, idx) },
                        onClearCompleted = { notesList = DeviceLockStateStore.clearCompletedNotes(context) },
                        onDismiss = { showNotesSheet = false }
                    )
                }

                if (showPermissions) {
                    PermissionSetupSheet(
                        status = permissionStatus,
                        isBangla = isBangla,
                        onRefresh = { permissionStatus = PermissionHelper.checkAll(context) },
                        onDismiss = {
                            viewModel.markOnboardingSeen()
                            showPermissions = false
                        }
                    )
                }

                if (showExamDatePicker) {
                    ExamDatePickerDialog(
                        initialEpochDay = settings.examEpochDay,
                        isBangla = isBangla,
                        onDateSelected = { pickedEpochDay ->
                            viewModel.updateExamGoal(settings.examTitle, pickedEpochDay)
                            showExamDatePicker = false
                        },
                        onDismiss = { showExamDatePicker = false }
                    )
                }

                if (showWhitelistSheet) {
                    WhitelistedAppsSheet(
                        selectedPackages = settings.whitelistedPackages,
                        isBangla = isBangla,
                        onSave = viewModel::updateWhitelistedPackages,
                        onDismiss = { showWhitelistSheet = false }
                    )
                }

                val isCurrentlyLocked = (activeLock.isLocked && activeLock.endAtMs > System.currentTimeMillis()) ||
                    DeviceLockStateStore.read(context).isLocked
                val shouldShowWhatsNew = settings.onboardingSeen &&
                    settings.lastSeenVersionCode < BuildConfig.VERSION_CODE &&
                    !isCurrentlyLocked &&
                    !launchedFromWidget &&
                    pendingWidgetMinutes <= 0 &&
                    !pendingWidgetPomodoro &&
                    !showPermissions &&
                    !showSettings &&
                    pendingLockRequest == null

                if (shouldShowWhatsNew) {
                    WhatsNewDialog(
                        onDismiss = { viewModel.markWhatsNewSeen() }
                    )
                }

                pendingLockRequest?.let { pending ->
                    PreLockCountdownDialog(
                        subjectLabel = pending.subjectLabel,
                        durationLabel = formatDurationSeconds(pending.durationSeconds, isBangla),
                        isBangla = isBangla,
                        onLockNow = {
                            pendingLockRequest = null
                            viewModel.startQuickLock(
                                subjectId = pending.subjectId,
                                durationSeconds = pending.durationSeconds,
                                strictness = pending.strictness,
                                enableDnd = settings.autoDndQuickLock
                            )
                        },
                        onCancel = { pendingLockRequest = null }
                    )
                }
            }
        }
    }
}

