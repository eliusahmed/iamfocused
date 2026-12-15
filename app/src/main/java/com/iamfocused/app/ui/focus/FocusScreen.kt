package com.iamfocused.app.ui.focus

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import com.iamfocused.app.data.local.db.SubjectEntity
import com.iamfocused.app.data.local.db.TimeSlotEntity
import com.iamfocused.app.data.local.prefs.DeviceLockStateStore
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.DayBitmask
import com.iamfocused.app.domain.model.PomodoroPhase
import com.iamfocused.app.domain.model.PomodoroState
import com.iamfocused.app.domain.model.StrictnessLevel
import com.iamfocused.app.domain.model.UserSettings
import com.iamfocused.app.ui.components.GlassCard
import com.iamfocused.app.ui.components.GradientGlassButton
import com.iamfocused.app.ui.components.appFilterChipBorder
import com.iamfocused.app.ui.components.appFilterChipColors
import com.iamfocused.app.ui.components.bi
import com.iamfocused.app.ui.components.formatDurationMinutes
import com.iamfocused.app.ui.components.formatDurationSeconds
import com.iamfocused.app.ui.components.formatTimeOfDay
import com.iamfocused.app.util.PermissionStatus
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.LocalTime
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

private val SLIDER_STOPS_SECONDS = listOf(
    60L, 120L, 300L, 600L, 900L, 1200L, 1500L,
    1800L, 2700L, 3600L, 5400L, 7200L, 9000L, 10800L, 14400L,
    18000L, 21600L, 28800L, 36000L, 43200L
)

private val SUBJECT_COLOR_SWATCHES = listOf(
    0xFF2E7D32L,
    0xFF1565C0L,
    0xFF00695CL,
    0xFF4527A0L,
    0xFF558B2FL,
    0xFF0277BDL,
    0xFFD84315L,
    0xFF6A1B9AL,
    0xFFAD1457L,
    0xFF5D4037L
)

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FocusScreen(
    settings: UserSettings,
    subjects: List<SubjectEntity>,
    slots: List<TimeSlotEntity> = emptyList(),
    todayMinutes: Int,
    streakDays: Int,
    permissionStatus: PermissionStatus,
    onOpenStats: () -> Unit,
    onOpenCalendar: () -> Unit = onOpenStats,
    onOpenPermissions: () -> Unit,
    onOpenWhitelist: () -> Unit,
    onAddSubject: (String, String, Long) -> Unit,
    onUpdateSubject: (SubjectEntity, String, Long) -> Unit,
    onDeleteSubject: (Long) -> Unit,
    onStartPomodoro: (subjectId: Long, workSec: Long, breakSec: Long, rounds: Int, strictness: StrictnessLevel) -> Unit,
    onStartNextPomodoroNow: () -> Unit,
    onStopPomodoro: () -> Unit,
    onStartLock: (subjectId: Long, durationSeconds: Long, strictness: StrictnessLevel) -> Unit
) {
    val focusContext = LocalContext.current
    val isBangla = settings.language == AppLanguage.BANGLA
    var selectedSubjectId by remember(subjects) {
        mutableLongStateOf(subjects.firstOrNull()?.id ?: 1L)
    }
    var isPomodoroMode by remember { mutableStateOf(false) }
    var pomodoroPresetIndex by remember { mutableStateOf(0) } // 0 = 25/5, 1 = 50/10
    var pomodoroRounds by remember { mutableStateOf(4) }
    var pomodoroState by remember { mutableStateOf(DeviceLockStateStore.readPomodoroState(focusContext)) }
    var breakNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }

    androidx.compose.runtime.LaunchedEffect(pomodoroState.isPomodoroActive, pomodoroState.phase) {
        while (pomodoroState.isPomodoroActive && pomodoroState.phase == PomodoroPhase.BREAK) {
            breakNowMs = System.currentTimeMillis()
            pomodoroState = DeviceLockStateStore.readPomodoroState(focusContext)
            delay(1000L)
        }
    }

    var durationSeconds by remember { mutableLongStateOf(3600L) }
    var isCustomDuration by remember { mutableStateOf(false) }
    var hoursInput by remember { mutableStateOf("1") }
    var minutesInput by remember { mutableStateOf("0") }
    var secondsInput by remember { mutableStateOf("0") }
    var strictness by remember(settings.defaultStrictness) {
        mutableStateOf(settings.defaultStrictness)
    }
    var subjectsExpanded by remember { mutableStateOf(false) }
    var showAddSubjectDialog by remember { mutableStateOf(false) }
    var editingSubject by remember { mutableStateOf<SubjectEntity?>(null) }
    var showManageSubjectsDialog by remember { mutableStateOf(false) }

    fun syncInputsFromSeconds(totalSec: Long) {
        val safe = totalSec.coerceAtLeast(6L)
        durationSeconds = safe
        hoursInput = (safe / 3600L).toString()
        minutesInput = ((safe % 3600L) / 60L).toString()
        secondsInput = (safe % 60L).toString()
    }

    fun updateFromTypedInputs(hText: String, mText: String, sText: String) {
        hoursInput = hText
        minutesInput = mText
        secondsInput = sText
        val h = hText.toLongOrNull() ?: 0L
        val m = mText.toLongOrNull() ?: 0L
        val s = sText.toLongOrNull() ?: 0L
        val computed = (h * 3600L) + (m * 60L) + s
        durationSeconds = computed.coerceAtLeast(6L)
    }

    val presets = listOf(
        300L to formatDurationSeconds(300L, isBangla),
        900L to formatDurationSeconds(900L, isBangla),
        1500L to formatDurationSeconds(1500L, isBangla),
        2700L to formatDurationSeconds(2700L, isBangla),
        3600L to formatDurationSeconds(3600L, isBangla),
        7200L to formatDurationSeconds(7200L, isBangla),
        10800L to formatDurationSeconds(10800L, isBangla),
        21600L to formatDurationSeconds(21600L, isBangla)
    )
    val goalProgress = (todayMinutes.toFloat() / settings.dailyGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        if (pomodoroState.isPomodoroActive && pomodoroState.phase == PomodoroPhase.BREAK) {
            val remSec = ((pomodoroState.breakEndEpochMs - breakNowMs) / 1000L).coerceAtLeast(0L)
            val breakClock = String.format(Locale.US, "%02d:%02d", remSec / 60L, remSec % 60L)
            val nextRound = (pomodoroState.currentRound + 1).coerceAtMost(pomodoroState.totalRounds)
            GlassCard(
                shape = RoundedCornerShape(18.dp),
                accentTint = Color(0xFF2DD4BF),
                highlighted = true
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = bi(
                            isBangla,
                            "Break: $breakClock remaining • Next: Round $nextRound/${pomodoroState.totalRounds}",
                            "বিরতি: $breakClock বাকি • পরবর্তী: রাউন্ড $nextRound/${pomodoroState.totalRounds}"
                        ),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Button(
                            onClick = {
                                onStartNextPomodoroNow()
                                pomodoroState = DeviceLockStateStore.readPomodoroState(focusContext)
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(bi(isBangla, "Start Next Now", "এখনই শুরু করুন"), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                onStopPomodoro()
                                pomodoroState = PomodoroState()
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(bi(isBangla, "Stop Pomodoro", "পোমোডোরো বন্ধ"), maxLines = 1)
                        }
                    }
                }
            }
        }

        // Daily Progress + Streak Glass Hero Card (tap to open Stats)
        GlassCard(
            onClick = onOpenStats,
            accentTint = Color(0xFF2DD4BF),
            highlighted = true
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = bi(isBangla, "Today's Focus", "আজকের পড়া"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(4.dp))
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                    Text(
                        text = "${formatDurationMinutes(todayMinutes, isBangla)} / ${formatDurationMinutes(settings.dailyGoalMinutes, isBangla)}",
                        style = MaterialTheme.typography.headlineMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(Color(0x28F97316))
                            .padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.LocalFireDepartment,
                            contentDescription = null,
                            tint = Color(0xFFF97316),
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = bi(isBangla, "$streakDays day streak", "$streakDays দিন ধারাবাহিক"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    val upcomingPillText = remember(slots, subjects, settings.examTitle, settings.examEpochDay, isBangla) {
                        val nowDate = LocalDate.now()
                        val nowTime = LocalTime.now()
                        val nowMin = (nowTime.hour * 60) + nowTime.minute
                        val nextSlot = slots
                            .filter { it.isEnabled && DayBitmask.contains(it.daysBitmask, nowDate.dayOfWeek) && it.startMinutes > nowMin }
                            .minByOrNull { it.startMinutes }
                        if (nextSlot != null) {
                            val sub = subjects.firstOrNull { it.id == nextSlot.subjectId }
                            val subLabel = if (isBangla) {
                                sub?.nameBn ?: nextSlot.label.ifBlank { "পড়া" }
                            } else {
                                sub?.nameEn ?: nextSlot.label.ifBlank { "Study" }
                            }
                            bi(
                                isBangla,
                                "Next slot: ${formatTimeOfDay(nextSlot.startMinutes)} • $subLabel",
                                "পরবর্তী স্লট: ${formatTimeOfDay(nextSlot.startMinutes)} • $subLabel"
                            )
                        } else if (settings.examTitle.isNotBlank()) {
                            val daysLeft = ChronoUnit.DAYS.between(
                                nowDate,
                                LocalDate.ofEpochDay(settings.examEpochDay)
                            ).coerceAtLeast(0L)
                            bi(
                                isBangla,
                                "${settings.examTitle} • ${daysLeft}d left",
                                "${settings.examTitle} • $daysLeft দিন বাকি"
                            )
                        } else {
                            null
                        }
                    }
                    if (upcomingPillText != null) {
                        Surface(
                            onClick = onOpenCalendar,
                            shape = RoundedCornerShape(50),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.72f)
                        ) {
                            Text(
                                text = upcomingPillText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                            )
                        }
                    }
                }

                Spacer(Modifier.width(12.dp))

                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier.size(68.dp)
                ) {
                    val trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.12f)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val stroke = 7.dp.toPx()
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                        drawArc(
                            brush = Brush.sweepGradient(
                                listOf(
                                    Color(0xFF2DD4BF),
                                    Color(0xFF38BDF8),
                                    Color(0xFF818CF8),
                                    Color(0xFF2DD4BF)
                                )
                            ),
                            startAngle = -90f,
                            sweepAngle = 360f * goalProgress,
                            useCenter = false,
                            style = Stroke(width = stroke, cap = StrokeCap.Round)
                        )
                    }
                    Text(
                        text = "${(goalProgress * 100).toInt()}%",
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Permission banner if core permissions missing
        if (!permissionStatus.isCoreLockReady) {
            GlassCard(
                onClick = onOpenPermissions,
                accentTint = Color(0xFFFB7185),
                highlighted = true,
                shape = RoundedCornerShape(16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.WarningAmber,
                        contentDescription = null,
                        tint = Color(0xFFFB7185)
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bi(isBangla, "Setup Lock Permissions", "লক অনুমতি সেট করুন"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = bi(
                                isBangla,
                                "Tap to allow Overlay, Usage Access & Exact Alarms for reliable lock.",
                                "ফোন লক সঠিকভাবে কাজ করতে Overlay, Usage ও Exact Alarm দিন।"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Compact 2-Column Subject Grid (2 rows visible, rest foldable)
        val primarySubjects = subjects.take(4)
        val extraSubjects = subjects.drop(4)
        val selectedInExtra = extraSubjects.firstOrNull { it.id == selectedSubjectId }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = bi(isBangla, "Study Subject", "পড়ার বিষয়"),
                    style = MaterialTheme.typography.titleMedium
                )
                TextButton(
                    onClick = { showAddSubjectDialog = true },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(30.dp)
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(4.dp))
                    Text(bi(isBangla, "Add Subject", "নতুন বিষয়"), style = MaterialTheme.typography.labelMedium)
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                primarySubjects.chunked(2).forEach { rowSubjects ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowSubjects.forEach { subject ->
                            SubjectGridTile(
                                subject = subject,
                                selected = subject.id == selectedSubjectId,
                                isBangla = isBangla,
                                onClick = { selectedSubjectId = subject.id },
                                onLongClick = { editingSubject = subject },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (rowSubjects.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            if (extraSubjects.isNotEmpty()) {
                AnimatedVisibility(visible = subjectsExpanded) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        extraSubjects.chunked(2).forEach { rowSubjects ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                rowSubjects.forEach { subject ->
                                    SubjectGridTile(
                                        subject = subject,
                                        selected = subject.id == selectedSubjectId,
                                        isBangla = isBangla,
                                        onClick = { selectedSubjectId = subject.id },
                                        onLongClick = { editingSubject = subject },
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                if (rowSubjects.size == 1) {
                                    Spacer(Modifier.weight(1f))
                                }
                            }
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 2.dp),
                            horizontalArrangement = Arrangement.End
                        ) {
                            TextButton(
                                onClick = { showManageSubjectsDialog = true },
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                modifier = Modifier.height(30.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(14.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    text = bi(isBangla, "Manage Subjects", "বিষয় সম্পাদনা"),
                                    style = MaterialTheme.typography.labelMedium
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                        .clickable { subjectsExpanded = !subjectsExpanded }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    val toggleText = if (subjectsExpanded) {
                        bi(isBangla, "Show fewer subjects", "কম বিষয় দেখুন")
                    } else if (selectedInExtra != null) {
                        val selName = if (isBangla) selectedInExtra.nameBn else selectedInExtra.nameEn
                        bi(
                            isBangla,
                            "Show ${extraSubjects.size} more • Selected: $selName",
                            "আরো ${extraSubjects.size}টি দেখুন • নির্বাচিত: $selName"
                        )
                    } else {
                        bi(
                            isBangla,
                            "Show ${extraSubjects.size} more subjects",
                            "আরো ${extraSubjects.size}টি বিষয় দেখুন"
                        )
                    }
                    Text(
                        text = toggleText,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = if (subjectsExpanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }

        // Convenient One-Tap + Slider + Custom Duration Selector (Focus Lock vs Pomodoro)
        val pomoWorkSec = if (pomodoroPresetIndex == 0) 25 * 60L else 50 * 60L
        val pomoBreakSec = if (pomodoroPresetIndex == 0) 5 * 60L else 10 * 60L
        val nearestSliderIdx = remember(durationSeconds) {
            SLIDER_STOPS_SECONDS.indices.minByOrNull { idx ->
                abs(SLIDER_STOPS_SECONDS[idx] - durationSeconds)
            } ?: 0
        }
        GlassCard(
            shape = RoundedCornerShape(20.dp),
            accentTint = Color(0xFF38BDF8)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !isPomodoroMode,
                        onClick = { isPomodoroMode = false },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(selected = !isPomodoroMode),
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                text = bi(isBangla, "Focus Lock", "ফোকাস লক"),
                                maxLines = 1
                            )
                        }
                    )
                    FilterChip(
                        selected = isPomodoroMode,
                        onClick = { isPomodoroMode = true },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(selected = isPomodoroMode),
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                text = bi(isBangla, "Pomodoro", "পোমোডোরো"),
                                maxLines = 1
                            )
                        }
                    )
                }

                if (isPomodoroMode) {
                    Text(
                        text = bi(isBangla, "Pomodoro Cycle", "পোমোডোরো চক্র"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        val isClassic = pomodoroPresetIndex == 0
                        FilterChip(
                            selected = isClassic,
                            onClick = { pomodoroPresetIndex = 0 },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(selected = isClassic),
                            modifier = Modifier.weight(1f),
                            label = {
                                Text(
                                    text = bi(isBangla, "25m / 5m Classic", "২৫মি / ৫মি ক্লাসিক"),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                        FilterChip(
                            selected = !isClassic,
                            onClick = { pomodoroPresetIndex = 1 },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(selected = !isClassic),
                            modifier = Modifier.weight(1f),
                            label = {
                                Text(
                                    text = bi(isBangla, "50m / 10m Deep", "৫০মি / ১০মি ডিপ"),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = bi(isBangla, "Rounds:", "রাউন্ড:"),
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        listOf(2, 4, 6).forEach { rounds ->
                            val isSel = pomodoroRounds == rounds
                            FilterChip(
                                selected = isSel,
                                onClick = { pomodoroRounds = rounds },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(selected = isSel),
                                modifier = Modifier.weight(1f),
                                label = {
                                    Text(
                                        text = bi(isBangla, "$rounds", "$rounds"),
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                    Text(
                        text = bi(
                            isBangla,
                            "Auto-cycles $pomodoroRounds rounds of ${pomoWorkSec / 60}m study with ${pomoBreakSec / 60}m breaks in between.",
                            "${pomodoroRounds} রাউন্ড (${pomoWorkSec / 60}মি পড়া + ${pomoBreakSec / 60}মি বিরতি) স্বয়ংক্রিয়ভাবে চলবে।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bi(isBangla, "Lock Duration", "লকের সময়কাল"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(50))
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .clickable { isCustomDuration = !isCustomDuration }
                            .padding(horizontal = 12.dp, vertical = 5.dp)
                    ) {
                        Text(
                            text = formatDurationSeconds(durationSeconds, isBangla),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                // Symmetric 4x2 preset grid
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    presets.chunked(4).forEach { rowPresets ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            rowPresets.forEach { (sec, label) ->
                                val isSel = durationSeconds == sec
                                FilterChip(
                                    selected = isSel,
                                    onClick = { syncInputsFromSeconds(sec) },
                                    colors = appFilterChipColors(),
                                    border = appFilterChipBorder(selected = isSel),
                                    modifier = Modifier.weight(1f),
                                    label = {
                                        Text(
                                            text = label,
                                            maxLines = 1,
                                            softWrap = false,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                )
                            }
                        }
                    }
                }

                Slider(
                    value = nearestSliderIdx.toFloat(),
                    onValueChange = { raw ->
                        val idx = raw.roundToInt().coerceIn(0, SLIDER_STOPS_SECONDS.lastIndex)
                        syncInputsFromSeconds(SLIDER_STOPS_SECONDS[idx])
                    },
                    valueRange = 0f..SLIDER_STOPS_SECONDS.lastIndex.toFloat()
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("1m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("15m", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("1h", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("4h", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Text("12h+", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                // Quick +/- steppers & Fine-tune toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = { syncInputsFromSeconds((durationSeconds - 900L).coerceAtLeast(6L)) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("-15m", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { syncInputsFromSeconds(durationSeconds + 900L) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("+15m", style = MaterialTheme.typography.labelMedium)
                    }
                    OutlinedButton(
                        onClick = { syncInputsFromSeconds(durationSeconds + 3600L) },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                        modifier = Modifier.height(34.dp)
                    ) {
                        Text("+1h", style = MaterialTheme.typography.labelMedium)
                    }
                    Spacer(Modifier.weight(1f))
                    FilterChip(
                        selected = isCustomDuration,
                        onClick = { isCustomDuration = !isCustomDuration },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(selected = isCustomDuration),
                        leadingIcon = {
                            Icon(Icons.Rounded.Tune, contentDescription = null, modifier = Modifier.size(16.dp))
                        },
                        label = { Text(bi(isBangla, "Exact", "নির্দিষ্ট")) }
                    )
                }

                AnimatedVisibility(visible = isCustomDuration) {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = hoursInput,
                                onValueChange = { v ->
                                    val clean = v.filter { it.isDigit() }.take(5)
                                    updateFromTypedInputs(clean, minutesInput, secondsInput)
                                },
                                label = { Text(bi(isBangla, "Hours", "ঘণ্টা")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = minutesInput,
                                onValueChange = { v ->
                                    val clean = v.filter { it.isDigit() }.take(4)
                                    updateFromTypedInputs(hoursInput, clean, secondsInput)
                                },
                                label = { Text(bi(isBangla, "Min", "মিনিট")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = secondsInput,
                                onValueChange = { v ->
                                    val clean = v.filter { it.isDigit() }.take(4)
                                    updateFromTypedInputs(hoursInput, minutesInput, clean)
                                },
                                label = { Text(bi(isBangla, "Sec", "সেকেন্ড")) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                modifier = Modifier.weight(1f)
                            )
                        }

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            listOf(
                                6L to "+6s",
                                60L to "+1m",
                                86400L to "+24h"
                            ).forEach { (delta, tag) ->
                                OutlinedButton(
                                    onClick = { syncInputsFromSeconds(durationSeconds + delta) },
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                                    modifier = Modifier.height(32.dp)
                                ) {
                                    Text(tag, style = MaterialTheme.typography.labelMedium)
                                }
                            }
                            TextButton(
                                onClick = { syncInputsFromSeconds(6L) },
                                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 2.dp),
                                modifier = Modifier.height(32.dp)
                            ) {
                                Text(bi(isBangla, "Test 6s", "টেস্ট ৬সে"), style = MaterialTheme.typography.labelMedium)
                            }
                        }
                    }
                }
                }
            }
        }

        // Strictness Selector (Lockdown capped at 12h for safety)
        val effectiveDurationForLockdown = if (isPomodoroMode) pomoWorkSec else durationSeconds
        val lockdownAllowed = effectiveDurationForLockdown <= 43_200L
        if (!lockdownAllowed && strictness == StrictnessLevel.LOCKDOWN) {
            strictness = StrictnessLevel.STRICT
        }
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(
                text = bi(isBangla, "Lock Strictness", "লকের কঠোরতা"),
                style = MaterialTheme.typography.titleMedium
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StrictnessLevel.entries.forEach { level ->
                    val enabled = level != StrictnessLevel.LOCKDOWN || lockdownAllowed
                    val isSel = strictness == level
                    FilterChip(
                        selected = isSel,
                        enabled = enabled,
                        onClick = { strictness = level },
                        colors = appFilterChipColors(),
                        border = appFilterChipBorder(selected = isSel, enabled = enabled),
                        modifier = Modifier.weight(1f),
                        label = {
                            Text(
                                text = if (isBangla) level.titleBn else level.titleEn,
                                maxLines = 1
                            )
                        }
                    )
                }
            }
            Text(
                text = if (!lockdownAllowed) {
                    bi(
                        isBangla,
                        "Lockdown is capped at 12h for safety. Sessions over 12h use Strict mode (no early unlock, calls & allowed apps enabled).",
                        "নিরাপত্তার জন্য লকডাউন সর্বোচ্চ ১২ ঘণ্টা। ১২ ঘণ্টার বেশি হলে কঠোর মোড (আনলক বন্ধ, তবে কল ও অ্যাপ চালু) থাকবে।"
                    )
                } else {
                    if (isBangla) strictness.descBn else strictness.descEn
                },
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Optional Whitelisted Study Apps Glass Card
        val isLockdownSelected = strictness == StrictnessLevel.LOCKDOWN
        val previewAllowedApps = remember(settings.whitelistedPackages) {
            settings.whitelistedPackages.mapNotNull { pkg ->
                runCatching {
                    val info = focusContext.packageManager.getApplicationInfo(pkg, 0)
                    val label = focusContext.packageManager.getApplicationLabel(info).toString()
                    pkg to label
                }.getOrNull()
            }.sortedBy { it.second.lowercase() }
        }
        GlassCard(
            onClick = if (isLockdownSelected) null else onOpenWhitelist,
            shape = RoundedCornerShape(16.dp),
            accentTint = if (isLockdownSelected) Color(0xFFFB7185) else Color(0xFF818CF8),
            highlighted = isLockdownSelected || settings.whitelistedPackages.isNotEmpty()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Apps,
                            contentDescription = null,
                            tint = if (isLockdownSelected) Color(0xFFFB7185) else MaterialTheme.colorScheme.primary
                        )
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text(
                                text = bi(isBangla, "Allowed Study Apps", "অনুমোদিত পড়ার অ্যাপ"),
                                style = MaterialTheme.typography.titleMedium
                            )
                            val count = settings.whitelistedPackages.size
                            Text(
                                text = when {
                                    isLockdownSelected -> bi(
                                        isBangla,
                                        "Disabled in Lockdown mode (calls & apps blocked)",
                                        "লকডাউন মোডে বন্ধ (কল ও সব অ্যাপ ব্লক)"
                                    )
                                    count == 0 -> bi(
                                        isBangla,
                                        "Tap to allow PDF, Dictionary, or MCQ apps",
                                        "PDF, ডিকশনারি বা পড়ার অ্যাপ যোগ করতে ট্যাপ করুন"
                                    )
                                    else -> bi(
                                        isBangla,
                                        "$count study app(s) allowed • Re-locks on exit",
                                        "$count টি অ্যাপ অনুমোদিত • বের হলেই অটো লক"
                                    )
                                },
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    if (!isLockdownSelected) {
                        Text(
                            text = if (settings.whitelistedPackages.isEmpty()) {
                                bi(isBangla, "Select", "বাছাই")
                            } else {
                                bi(isBangla, "Edit", "পরিবর্তন")
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                }

                if (!isLockdownSelected && previewAllowedApps.isNotEmpty()) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(previewAllowedApps, key = { it.first }) { (pkg, label) ->
                            val iconBmp = remember(pkg) {
                                runCatching {
                                    focusContext.packageManager.getApplicationIcon(pkg)
                                        .toBitmap(44, 44)
                                        .asImageBitmap()
                                }.getOrNull()
                            }
                            Row(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.45f))
                                    .padding(horizontal = 8.dp, vertical = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (iconBmp != null) {
                                    Image(
                                        bitmap = iconBmp,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Spacer(Modifier.width(5.dp))
                                }
                                Text(
                                    text = label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(4.dp))

        // Main Gradient Action Button
        GradientGlassButton(
            onClick = {
                if (!permissionStatus.isCoreLockReady) {
                    onOpenPermissions()
                } else if (isPomodoroMode) {
                    onStartPomodoro(selectedSubjectId, pomoWorkSec, pomoBreakSec, pomodoroRounds, strictness)
                } else {
                    onStartLock(selectedSubjectId, durationSeconds, strictness)
                }
            }
        ) {
            Icon(Icons.Rounded.Lock, contentDescription = null, tint = Color.White)
            Spacer(Modifier.width(10.dp))
            Text(
                text = if (isPomodoroMode) {
                    bi(
                        isBangla,
                        "Start Pomodoro ($pomodoroRounds × ${pomoWorkSec / 60}m)",
                        "পোমোডোরো শুরু ($pomodoroRounds × ${pomoWorkSec / 60}মি)"
                    )
                } else {
                    bi(
                        isBangla,
                        "Lock Phone for ${formatDurationSeconds(durationSeconds, false)}",
                        "${formatDurationSeconds(durationSeconds, true)} এর জন্য ফোন লক করুন"
                    )
                },
                style = MaterialTheme.typography.titleMedium,
                color = Color.White,
                fontWeight = FontWeight.SemiBold
            )
        }
    }

    if (showAddSubjectDialog) {
        var nameEn by remember { mutableStateOf("") }
        var nameBn by remember { mutableStateOf("") }
        AlertDialog(
            onDismissRequest = { showAddSubjectDialog = false },
            title = { Text(bi(isBangla, "Add Study Subject", "নতুন বিষয় যোগ করুন")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = nameEn,
                        onValueChange = { nameEn = it },
                        label = { Text("Subject Name (English)") },
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = nameBn,
                        onValueChange = { nameBn = it },
                        label = { Text("বিষয়ের নাম (বাংলা - ঐচ্ছিক)") },
                        singleLine = true
                    )
                }
            },
            confirmButton = {
                Button(
                    enabled = nameEn.isNotBlank(),
                    onClick = {
                        onAddSubject(nameEn, nameBn, 0xFF00796B)
                        showAddSubjectDialog = false
                    }
                ) {
                    Text(bi(isBangla, "Add", "যোগ করুন"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showAddSubjectDialog = false }) {
                    Text(bi(isBangla, "Cancel", "বাতিল"))
                }
            }
        )
    }

    editingSubject?.let { target ->
        var editName by remember(target.id) {
            mutableStateOf(if (isBangla) target.nameBn else target.nameEn)
        }
        var editColorHex by remember(target.id) { mutableLongStateOf(target.colorHex) }
        var confirmDelete by remember(target.id) { mutableStateOf(false) }
        val canDelete = subjects.size > 1

        if (confirmDelete) {
            AlertDialog(
                onDismissRequest = { confirmDelete = false },
                title = { Text(bi(isBangla, "Delete Subject?", "বিষয়টি মুছবেন?")) },
                text = {
                    Text(
                        bi(
                            isBangla,
                            "Past study stats for \"${editName.trim()}\" will remain preserved, and any scheduled slots using it will move to another active subject.",
                            "\"${editName.trim()}\" এর আগের পড়ার পরিসংখ্যান সংরক্ষিত থাকবে এবং রুটিন স্লট অন্য বিষয়ে স্থানান্তর হবে।"
                        )
                    )
                },
                confirmButton = {
                    Button(
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.error,
                            contentColor = Color.White
                        ),
                        onClick = {
                            onDeleteSubject(target.id)
                            confirmDelete = false
                            editingSubject = null
                        }
                    ) {
                        Text(bi(isBangla, "Delete", "মুছুন"))
                    }
                },
                dismissButton = {
                    TextButton(onClick = { confirmDelete = false }) {
                        Text(bi(isBangla, "Cancel", "বাতিল"))
                    }
                }
            )
        } else {
            AlertDialog(
                onDismissRequest = { editingSubject = null },
                title = { Text(bi(isBangla, "Edit Subject", "বিষয় সম্পাদনা")) },
                text = {
                    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedTextField(
                            value = editName,
                            onValueChange = { editName = it },
                            label = { Text(bi(isBangla, "Subject Name", "বিষয়ের নাম")) },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Text(
                            text = bi(isBangla, "Color", "রং"),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            SUBJECT_COLOR_SWATCHES.forEach { hex ->
                                val picked = editColorHex == hex
                                Box(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape)
                                        .background(Color(hex))
                                        .border(
                                            width = if (picked) 2.5.dp else 1.dp,
                                            color = if (picked) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                            shape = CircleShape
                                        )
                                        .clickable { editColorHex = hex }
                                )
                            }
                        }
                        if (!canDelete) {
                            Text(
                                text = bi(
                                    isBangla,
                                    "At least one active subject is required.",
                                    "কমপক্ষে একটি সক্রিয় বিষয় থাকা আবশ্যক।"
                                ),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                },
                confirmButton = {
                    Button(
                        enabled = editName.isNotBlank(),
                        onClick = {
                            onUpdateSubject(target, editName, editColorHex)
                            editingSubject = null
                        }
                    ) {
                        Text(bi(isBangla, "Save", "সেভ"))
                    }
                },
                dismissButton = {
                    Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                        TextButton(
                            enabled = canDelete,
                            onClick = { confirmDelete = true }
                        ) {
                            Text(
                                text = bi(isBangla, "Delete", "মুছুন"),
                                color = if (canDelete) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(onClick = { editingSubject = null }) {
                            Text(bi(isBangla, "Cancel", "বাতিল"))
                        }
                    }
                }
            )
        }
    }

    if (showManageSubjectsDialog) {
        AlertDialog(
            onDismissRequest = { showManageSubjectsDialog = false },
            title = { Text(bi(isBangla, "Manage Subjects", "বিষয় পরিচালনা")) },
            text = {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    subjects.forEach { sub ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f))
                                .clickable {
                                    showManageSubjectsDialog = false
                                    editingSubject = sub
                                }
                                .padding(horizontal = 10.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(sub.colorHex))
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = if (isBangla) sub.nameBn else sub.nameEn,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(
                                onClick = {
                                    showManageSubjectsDialog = false
                                    editingSubject = sub
                                },
                                modifier = Modifier.size(30.dp)
                            ) {
                                Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                            }
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showManageSubjectsDialog = false }) {
                    Text(bi(isBangla, "Close", "বন্ধ করুন"))
                }
            }
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SubjectGridTile(
    subject: SubjectEntity,
    selected: Boolean,
    isBangla: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val accent = Color(subject.colorHex)
    GlassCard(
        shape = RoundedCornerShape(12.dp),
        accentTint = accent,
        highlighted = selected,
        modifier = modifier
            .clip(RoundedCornerShape(12.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(9.dp)
                    .clip(CircleShape)
                    .background(accent)
            )
            Text(
                text = if (isBangla) subject.nameBn else subject.nameEn,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            if (selected) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(15.dp)
                )
            }
        }
    }
}

