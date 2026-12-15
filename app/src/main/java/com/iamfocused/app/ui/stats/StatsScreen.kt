package com.iamfocused.app.ui.stats

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronLeft
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamfocused.app.data.local.db.TimeSlotEntity
import com.iamfocused.app.data.repository.DayStudySummary
import com.iamfocused.app.data.repository.StatsSnapshot
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.DayBitmask
import com.iamfocused.app.domain.model.UserSettings
import com.iamfocused.app.ui.components.GlassCard
import com.iamfocused.app.ui.components.appFilterChipBorder
import com.iamfocused.app.ui.components.appFilterChipColors
import com.iamfocused.app.ui.components.bi
import com.iamfocused.app.ui.components.formatDurationMinutes
import com.iamfocused.app.ui.components.formatTimeOfDay
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale

private enum class StatsRange(val labelEn: String, val labelBn: String) {
    TODAY("Today", "আজ"),
    WEEK("7 Days", "৭ দিন"),
    MONTH("30 Days", "৩০ দিন"),
    ALL("All Time", "সর্বমোট")
}

private enum class StatsViewMode(val labelEn: String, val labelBn: String) {
    OVERVIEW("Overview", "ওভারভিউ"),
    CALENDAR("Calendar", "ক্যালেন্ডার")
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    settings: UserSettings,
    stats: StatsSnapshot,
    slots: List<TimeSlotEntity> = emptyList(),
    initialViewCalendar: Boolean = false,
    onOpenFocus: () -> Unit = {},
    onOpenSchedule: () -> Unit = {}
) {
    val isBangla = settings.language == AppLanguage.BANGLA
    var viewMode by remember(initialViewCalendar) {
        mutableStateOf(if (initialViewCalendar) StatsViewMode.CALENDAR else StatsViewMode.OVERVIEW)
    }
    var selectedRange by remember { mutableStateOf(StatsRange.WEEK) }

    val period = when (selectedRange) {
        StatsRange.TODAY -> stats.todayStats
        StatsRange.WEEK -> stats.weekStats
        StatsRange.MONTH -> stats.monthStats
        StatsRange.ALL -> stats.allTimeStats
    }

    val completionPct = if (period.sessionCount > 0) {
        ((period.completedCount * 100f) / period.sessionCount).toInt().coerceIn(0, 100)
    } else 0
    val avgSessionMins = if (period.sessionCount > 0) {
        period.totalMinutes / period.sessionCount
    } else 0

    val todayEpoch = remember { LocalDate.now().toEpochDay() }
    val filteredRecent = remember(stats.recentSessionSummaries, selectedRange, todayEpoch) {
        when (selectedRange) {
            StatsRange.TODAY -> stats.recentSessionSummaries.filter { it.epochDay == todayEpoch }
            StatsRange.WEEK -> stats.recentSessionSummaries.filter { it.epochDay >= todayEpoch - 6 }
            StatsRange.MONTH -> stats.recentSessionSummaries.filter { it.epochDay >= todayEpoch - 29 }
            StatsRange.ALL -> stats.recentSessionSummaries
        }
    }
    var showAllRecent by remember(selectedRange) { mutableStateOf(false) }

    val sessionDateFormatter = remember { DateTimeFormatter.ofPattern("MMM d, hh:mm a") }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = bi(isBangla, "Study Analytics", "পড়াশোনার বিশ্লেষণ"),
                style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = bi(
                    isBangla,
                    "Daily goal: ${formatDurationMinutes(settings.dailyGoalMinutes, false)} • All time: ${formatDurationMinutes(stats.totalMinutes, false)}",
                    "দৈনিক লক্ষ্য: ${formatDurationMinutes(settings.dailyGoalMinutes, true)} • সর্বমোট: ${formatDurationMinutes(stats.totalMinutes, true)}"
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        // Analytics Mode Switcher (Overview | Calendar)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            StatsViewMode.entries.forEach { mode ->
                val isSel = viewMode == mode
                FilterChip(
                    selected = isSel,
                    onClick = { viewMode = mode },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(selected = isSel),
                    modifier = Modifier.weight(1f),
                    leadingIcon = {
                        Icon(
                            imageVector = if (mode == StatsViewMode.OVERVIEW) {
                                Icons.Rounded.BarChart
                            } else {
                                Icons.Rounded.CalendarMonth
                            },
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                    },
                    label = {
                        Text(
                            text = if (isBangla) mode.labelBn else mode.labelEn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        if (viewMode == StatsViewMode.CALENDAR) {
            StatsCalendarSection(
                isBangla = isBangla,
                daySummaries = stats.allDaySummaries,
                slots = slots,
                onOpenFocus = onOpenFocus,
                onOpenSchedule = onOpenSchedule
            )
            Spacer(Modifier.height(12.dp))
            return@Column
        }

        // Timeframe Switcher
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            StatsRange.entries.forEach { range ->
                val isSel = selectedRange == range
                FilterChip(
                    selected = isSel,
                    onClick = { selectedRange = range },
                    colors = appFilterChipColors(),
                    border = appFilterChipBorder(selected = isSel),
                    modifier = Modifier.weight(1f),
                    label = {
                        Text(
                            text = if (isBangla) range.labelBn else range.labelEn,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                )
            }
        }

        // 2x2 Summary KPI Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            val avgText = if (period.sessionCount > 0 && avgSessionMins == 0) {
                bi(isBangla, "<1m", "<১মি")
            } else {
                formatDurationMinutes(avgSessionMins, isBangla)
            }
            KpiCard(
                icon = Icons.Rounded.Schedule,
                label = bi(isBangla, "Focus Time", "মোট পড়া"),
                value = formatDurationMinutes(period.totalMinutes, isBangla),
                sublabel = bi(
                    isBangla,
                    "Avg $avgText / session",
                    "গড় $avgText / সেশন"
                ),
                accentTint = Color(0xFF2DD4BF),
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                icon = Icons.Rounded.CheckCircle,
                label = bi(isBangla, "Completion", "সফলতা"),
                value = "$completionPct%",
                sublabel = bi(
                    isBangla,
                    "${period.completedCount}/${period.sessionCount} sessions",
                    "${period.completedCount}/${period.sessionCount} সেশন"
                ),
                accentTint = Color(0xFF38BDF8),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiCard(
                icon = Icons.Rounded.LocalFireDepartment,
                label = bi(isBangla, "Streak", "ধারাবাহিকতা"),
                value = bi(isBangla, "${stats.streakDays}d", "${stats.streakDays} দিন"),
                sublabel = bi(isBangla, "Best: ${stats.bestStreakDays}d", "সেরা: ${stats.bestStreakDays} দিন"),
                accentTint = Color(0xFFF59E0B),
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                icon = Icons.Rounded.Block,
                label = bi(isBangla, "Blocked", "বাধা দেওয়া"),
                value = "${period.blockedAttempts}",
                sublabel = bi(
                    isBangla,
                    "All time: ${stats.totalBlockedAttempts}",
                    "সর্বমোট: ${stats.totalBlockedAttempts}"
                ),
                accentTint = Color(0xFFFB7185),
                modifier = Modifier.weight(1f)
            )
        }

        // Last 7 Days Daily Bar Chart
        GlassCard(
            shape = RoundedCornerShape(18.dp),
            accentTint = Color(0xFF38BDF8)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.BarChart,
                            contentDescription = null,
                            tint = Color(0xFF38BDF8),
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = bi(isBangla, "Last 7 Days Trend", "গত ৭ দিনের পড়া"),
                            style = MaterialTheme.typography.titleMedium
                        )
                    }
                    val goalDaysHit = stats.weeklyTrend.count { it.totalMinutes >= settings.dailyGoalMinutes }
                    Text(
                        text = bi(isBangla, "$goalDaysHit/7 goal days", "$goalDaysHit/৭ দিন লক্ষ্য পূরণ"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }

                val maxBarMins = maxOf(
                    stats.weeklyTrend.maxOfOrNull { it.totalMinutes } ?: 0,
                    settings.dailyGoalMinutes,
                    60
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(132.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    stats.weeklyTrend.forEach { point ->
                        val date = LocalDate.ofEpochDay(point.epochDay)
                        val dayLabel = date.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.US).take(3)
                        val barFraction = (point.totalMinutes.toFloat() / maxBarMins.toFloat()).coerceIn(0f, 1f)
                        val hitGoal = point.totalMinutes >= settings.dailyGoalMinutes

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Bottom
                        ) {
                            Text(
                                text = formatCompactBarValue(point.totalMinutes, isBangla),
                                style = MaterialTheme.typography.labelSmall,
                                color = if (point.totalMinutes > 0) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1
                            )
                            Spacer(Modifier.height(4.dp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .width(20.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)),
                                contentAlignment = Alignment.BottomCenter
                            ) {
                                if (point.totalMinutes > 0) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .fillMaxHeight(barFraction.coerceAtLeast(0.08f))
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(
                                                Brush.verticalGradient(
                                                    if (hitGoal) {
                                                        listOf(Color(0xFF2DD4BF), Color(0xFF10B981))
                                                    } else {
                                                        listOf(Color(0xFF38BDF8), Color(0xFF6366F1))
                                                    }
                                                )
                                            )
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            Text(
                                text = dayLabel,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (point.epochDay == todayEpoch) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                fontWeight = if (point.epochDay == todayEpoch) FontWeight.Bold else FontWeight.Normal
                            )
                        }
                    }
                }
            }
        }

        // Subject-Wise Breakdown
        var selectedSubjectId by remember(selectedRange, period.subjectBreakdown) {
            mutableStateOf<Long?>(null)
        }
        val totalRangeMins = period.subjectBreakdown.sumOf { it.totalMinutes }.coerceAtLeast(1)
        val activeSubject = period.subjectBreakdown.firstOrNull { it.subjectId == selectedSubjectId }

        GlassCard(
            shape = RoundedCornerShape(18.dp),
            accentTint = Color(0xFF818CF8)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bi(isBangla, "Subject Breakdown", "বিষয়ভিত্তিক বিশ্লেষণ"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    val headerSubject = activeSubject ?: period.subjectBreakdown.firstOrNull()
                    headerSubject?.let { subject ->
                        Spacer(Modifier.width(8.dp))
                        val subjectName = if (isBangla) subject.nameBn else subject.nameEn
                        val sharePct = ((subject.totalMinutes * 100f) / totalRangeMins).toInt().coerceIn(0, 100)
                        val pillText = if (activeSubject != null) {
                            "$subjectName • ${formatDurationMinutes(subject.totalMinutes, isBangla)} ($sharePct%)"
                        } else {
                            bi(isBangla, "Top: $subjectName", "শীর্ষ: $subjectName")
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .clip(RoundedCornerShape(50))
                                .background(Color(subject.colorHex).copy(alpha = if (activeSubject != null) 0.26f else 0.18f))
                                .padding(horizontal = 10.dp, vertical = 4.dp)
                        ) {
                            Text(
                                text = pillText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                if (period.subjectBreakdown.isEmpty()) {
                    Text(
                        text = bi(
                            isBangla,
                            "No completed focus minutes in this timeframe yet.",
                            "এই সময়সীমায় এখনো কোনো পড়াশোনার তথ্য নেই।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    period.subjectBreakdown.forEach { item ->
                        val sharePct = ((item.totalMinutes * 100f) / totalRangeMins).toInt().coerceIn(0, 100)
                        val isSelected = selectedSubjectId == item.subjectId
                        val itemColor = Color(item.colorHex)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(if (isSelected) itemColor.copy(alpha = 0.10f) else Color.Transparent)
                                .clickable {
                                    selectedSubjectId = if (isSelected) null else item.subjectId
                                }
                                .padding(horizontal = if (isSelected) 6.dp else 0.dp, vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(10.dp)
                                            .clip(CircleShape)
                                            .background(itemColor)
                                    )
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = if (isBangla) item.nameBn else item.nameEn,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (item.sessionCount > 0) {
                                        Spacer(Modifier.width(6.dp))
                                        Text(
                                            text = "(${item.sessionCount})",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                Text(
                                    text = "${formatDurationMinutes(item.totalMinutes, isBangla)} • $sharePct%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { item.totalMinutes.toFloat() / totalRangeMins.toFloat() },
                                color = itemColor,
                                trackColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(4.dp))
                            )
                        }
                    }
                }
            }
        }

        // 70-day Consistency Heatmap
        val activeDays70 = stats.dailyHeatmap.count { it.totalMinutes > 0 }
        GlassCard(
            shape = RoundedCornerShape(18.dp),
            accentTint = Color(0xFF2DD4BF)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bi(isBangla, "Last 10 Weeks Heatmap", "গত ১০ সপ্তাহের পড়ার চিত্র"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Text(
                        text = bi(isBangla, "$activeDays70/70 active days", "$activeDays70/৭০ দিন পড়া হয়েছে"),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    stats.dailyHeatmap.forEach { day ->
                        val ratio = (day.totalMinutes.toFloat() / settings.dailyGoalMinutes.coerceAtLeast(1)).coerceIn(0f, 1f)
                        val cellColor = when {
                            day.totalMinutes == 0 -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
                            ratio < 0.35f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)
                            ratio < 0.70f -> MaterialTheme.colorScheme.primary.copy(alpha = 0.65f)
                            else -> MaterialTheme.colorScheme.primary
                        }
                        Box(
                            modifier = Modifier
                                .size(14.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(cellColor)
                        )
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bi(isBangla, "Less", "কম"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(6.dp))
                    listOf(0.08f, 0.35f, 0.65f, 1f).forEachIndexed { idx, alpha ->
                        val c = if (idx == 0) MaterialTheme.colorScheme.onSurface.copy(alpha = alpha)
                        else MaterialTheme.colorScheme.primary.copy(alpha = alpha)
                        Box(
                            modifier = Modifier
                                .padding(horizontal = 2.dp)
                                .size(11.dp)
                                .clip(RoundedCornerShape(2.dp))
                                .background(c)
                        )
                    }
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = bi(isBangla, "More", "বেশি"),
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Recent Sessions Log
        GlassCard(
            shape = RoundedCornerShape(18.dp),
            accentTint = Color(0xFF34D399)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.History,
                        contentDescription = null,
                        tint = Color(0xFF34D399),
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = bi(isBangla, "Recent Study Sessions", "সাম্প্রতিক পড়ার সেশন"),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                if (filteredRecent.isEmpty()) {
                    Text(
                        text = bi(
                            isBangla,
                            "Your completed and early-stopped sessions will appear here.",
                            "আপনার সম্পন্ন হওয়া সেশনগুলো এখানে দেখা যাবে।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val displayedRecent = if (showAllRecent) filteredRecent else filteredRecent.take(5)
                    displayedRecent.forEachIndexed { idx, s ->
                        if (idx > 0) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        }
                        val timeText = Instant.ofEpochMilli(s.startedAtMs)
                            .atZone(ZoneId.systemDefault())
                            .format(sessionDateFormatter)
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(10.dp)
                                    .clip(CircleShape)
                                    .background(Color(s.subjectColorHex))
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isBangla) s.subjectNameBn else s.subjectNameEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Text(
                                    text = timeText + if (s.blockedAttempts > 0) {
                                        " • ${s.blockedAttempts} " + bi(isBangla, "blocked", "বাধা")
                                    } else "",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Column(horizontalAlignment = Alignment.End) {
                                Text(
                                    text = if (s.durationMinutes == 0) {
                                        bi(isBangla, "<1m", "<১মি")
                                    } else {
                                        formatDurationMinutes(s.durationMinutes, isBangla)
                                    },
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = if (s.completed) {
                                        bi(isBangla, "Completed", "সম্পন্ন")
                                    } else {
                                        bi(isBangla, "Ended Early", "আগে বন্ধ")
                                    },
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (s.completed) Color(0xFF10B981) else Color(0xFFF59E0B)
                                )
                            }
                        }
                    }
                    if (filteredRecent.size > 5) {
                        TextButton(
                            onClick = { showAllRecent = !showAllRecent },
                            modifier = Modifier.align(Alignment.CenterHorizontally)
                        ) {
                            Text(
                                text = if (showAllRecent) {
                                    bi(isBangla, "Show less", "কম দেখুন")
                                } else {
                                    bi(isBangla, "View all (${filteredRecent.size})", "সব দেখুন (${filteredRecent.size})")
                                }
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun KpiCard(
    icon: ImageVector,
    label: String,
    value: String,
    sublabel: String,
    accentTint: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        accentTint = accentTint,
        highlighted = true
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = accentTint,
                    modifier = Modifier.size(15.dp)
                )
                Spacer(Modifier.width(5.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatCompactBarValue(minutes: Int, isBangla: Boolean): String {
    return if (minutes >= 60) {
        if (isBangla) "${minutes / 60}ঘ" else "${minutes / 60}h"
    } else {
        if (isBangla) "${minutes}মি" else "${minutes}m"
    }
}

@Composable
private fun StatsCalendarSection(
    isBangla: Boolean,
    daySummaries: Map<Long, DayStudySummary>,
    slots: List<TimeSlotEntity>,
    onOpenFocus: () -> Unit,
    onOpenSchedule: () -> Unit
) {
    val today = remember { LocalDate.now() }
    var visibleMonth by remember { mutableStateOf(YearMonth.from(today)) }
    var selectedDate by remember { mutableStateOf(today) }

    val locale = remember(isBangla) { if (isBangla) Locale("bn") else Locale.ENGLISH }
    val monthTitle = remember(visibleMonth, isBangla) {
        val monthName = visibleMonth.month.getDisplayName(TextStyle.FULL, locale)
        "$monthName ${visibleMonth.year}"
    }
    val weekdayHeaders = remember(isBangla) {
        if (isBangla) listOf("সো", "ম", "বু", "বৃ", "শু", "শ", "র")
        else listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    }
    val selectedDateFormatter = remember(locale) {
        DateTimeFormatter.ofPattern("EEE, dd MMM yyyy", locale)
    }

    val firstOfMonth = visibleMonth.atDay(1)
    val leadingEmptyCells = firstOfMonth.dayOfWeek.value - 1
    val daysInMonth = visibleMonth.lengthOfMonth()
    val totalCells = ((leadingEmptyCells + daysInMonth + 6) / 7) * 7

    GlassCard(shape = RoundedCornerShape(18.dp), accentTint = Color(0xFF2DD4BF)) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = { visibleMonth = visibleMonth.minusMonths(1) }) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronLeft,
                        contentDescription = bi(isBangla, "Previous month", "আগের মাস")
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = monthTitle,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    if (visibleMonth != YearMonth.from(today) || selectedDate != today) {
                        Text(
                            text = bi(isBangla, "Jump to Today", "আজকে যান"),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.clickable {
                                visibleMonth = YearMonth.from(today)
                                selectedDate = today
                            }
                        )
                    }
                }
                IconButton(onClick = { visibleMonth = visibleMonth.plusMonths(1) }) {
                    Icon(
                        imageVector = Icons.Rounded.ChevronRight,
                        contentDescription = bi(isBangla, "Next month", "পরের মাস")
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                weekdayHeaders.forEach { dayName ->
                    Text(
                        text = dayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            for (rowStart in 0 until totalCells step 7) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    for (col in 0 until 7) {
                        val cellIndex = rowStart + col
                        val dayNumber = cellIndex - leadingEmptyCells + 1
                        if (dayNumber !in 1..daysInMonth) {
                            Spacer(modifier = Modifier.weight(1f).height(42.dp))
                        } else {
                            val date = visibleMonth.atDay(dayNumber)
                            val epoch = date.toEpochDay()
                            val summary = daySummaries[epoch]
                            val hasLogs = (summary?.totalMinutes ?: 0) > 0
                            val hasSlots = slots.any {
                                it.isEnabled && DayBitmask.contains(it.daysBitmask, date.dayOfWeek)
                            }
                            val isSelected = date == selectedDate
                            val isToday = date == today

                            Surface(
                                onClick = { selectedDate = date },
                                modifier = Modifier
                                    .weight(1f)
                                    .height(42.dp),
                                shape = RoundedCornerShape(10.dp),
                                color = when {
                                    isSelected -> MaterialTheme.colorScheme.primaryContainer
                                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.12f)
                                    else -> Color.Transparent
                                },
                                border = when {
                                    isSelected -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                    isToday -> BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f))
                                    else -> null
                                }
                            ) {
                                Column(
                                    modifier = Modifier.fillMaxSize(),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center
                                ) {
                                    Text(
                                        text = dayNumber.toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        fontWeight = if (isSelected || isToday) FontWeight.Bold else FontWeight.Medium,
                                        color = if (isSelected) {
                                            MaterialTheme.colorScheme.onPrimaryContainer
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        }
                                    )
                                    if (hasLogs || hasSlots) {
                                        Spacer(Modifier.height(2.dp))
                                        Box(
                                            modifier = Modifier
                                                .size(5.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    if (hasLogs) Color(0xFF10B981) else Color(0xFF818CF8)
                                                )
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    val selectedSummary = daySummaries[selectedDate.toEpochDay()]
    val dayMinutes = selectedSummary?.totalMinutes ?: 0
    val matchingSlots = remember(slots, selectedDate) {
        slots.filter { it.isEnabled && DayBitmask.contains(it.daysBitmask, selectedDate.dayOfWeek) }
    }

    GlassCard(shape = RoundedCornerShape(18.dp), accentTint = Color(0xFF38BDF8), highlighted = true) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = selectedDate.format(selectedDateFormatter),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        text = formatDurationMinutes(dayMinutes, isBangla),
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                DayStatPill(
                    label = bi(isBangla, "Completed", "সম্পন্ন"),
                    value = (selectedSummary?.completedCount ?: 0).toString(),
                    tint = Color(0xFF10B981),
                    modifier = Modifier.weight(1f)
                )
                DayStatPill(
                    label = bi(isBangla, "Ended Early", "আগে বন্ধ"),
                    value = (selectedSummary?.endedEarlyCount ?: 0).toString(),
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.weight(1f)
                )
                DayStatPill(
                    label = bi(isBangla, "Blocked", "বাধা"),
                    value = (selectedSummary?.blockedAttempts ?: 0).toString(),
                    tint = Color(0xFFF43F5E),
                    modifier = Modifier.weight(1f)
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))

            Text(
                text = bi(isBangla, "Scheduled Study Slots", "নির্ধারিত পড়ার স্লট"),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold
            )

            if (matchingSlots.isEmpty()) {
                Text(
                    text = bi(
                        isBangla,
                        "No active schedule slots for this weekday.",
                        "এই দিনের জন্য কোনো সক্রিয় রুটিন স্লট নেই।"
                    ),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    matchingSlots.forEach { slot ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = slot.label.ifBlank { bi(isBangla, "Study Slot", "পড়ার স্লট") },
                                style = MaterialTheme.typography.bodyMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "${formatTimeOfDay(slot.startMinutes)} – ${formatTimeOfDay(slot.endMinutes)}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpenSchedule,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(bi(isBangla, "Manage Slots", "রুটিন দেখুন"), maxLines = 1)
                }
                Button(
                    onClick = onOpenFocus,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(bi(isBangla, "Start Focus", "ফোকাস শুরু"), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun DayStatPill(
    label: String,
    value: String,
    tint: Color,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        color = tint.copy(alpha = 0.12f),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.28f))
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                color = tint
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}
