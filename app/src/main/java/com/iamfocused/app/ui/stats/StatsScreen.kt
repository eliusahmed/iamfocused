package com.iamfocused.app.ui.stats

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iamfocused.app.data.repository.StatsSnapshot
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.UserSettings
import com.iamfocused.app.ui.components.GlassCard
import com.iamfocused.app.ui.components.bi
import com.iamfocused.app.ui.components.formatDurationMinutes

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun StatsScreen(
    settings: UserSettings,
    stats: StatsSnapshot
) {
    val isBangla = settings.language == AppLanguage.BANGLA

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = bi(isBangla, "Study Consistency", "পড়াশোনার ধারাবাহিকতা"),
            style = MaterialTheme.typography.titleLarge
        )

        // 2x2 Summary KPI Grid
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiCard(
                label = bi(isBangla, "Today", "আজ"),
                value = formatDurationMinutes(stats.todayMinutes, isBangla),
                accentTint = Color(0xFF2DD4BF),
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = bi(isBangla, "This Week", "এই সপ্তাহ"),
                value = formatDurationMinutes(stats.weekMinutes, isBangla),
                accentTint = Color(0xFF38BDF8),
                modifier = Modifier.weight(1f)
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KpiCard(
                label = bi(isBangla, "Current Streak", "টানা দিন"),
                value = bi(isBangla, "${stats.streakDays} days", "${stats.streakDays} দিন"),
                accentTint = Color(0xFFF59E0B),
                modifier = Modifier.weight(1f)
            )
            KpiCard(
                label = bi(isBangla, "Distractions Blocked", "বাধা দেওয়া হয়েছে"),
                value = "${stats.totalBlockedAttempts}",
                accentTint = Color(0xFFFB7185),
                modifier = Modifier.weight(1f)
            )
        }

        // 70-day Consistency Heatmap
        GlassCard(
            shape = RoundedCornerShape(18.dp),
            accentTint = Color(0xFF2DD4BF)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = bi(isBangla, "Last 10 Weeks Heatmap", "গত ১০ সপ্তাহের পড়ার চিত্র"),
                    style = MaterialTheme.typography.titleMedium
                )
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
            }
        }

        // BCS Subject Breakdown
        GlassCard(
            shape = RoundedCornerShape(18.dp),
            accentTint = Color(0xFF818CF8)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = bi(isBangla, "Subject Breakdown (70 Days)", "বিষয়ভিত্তিক পড়া"),
                    style = MaterialTheme.typography.titleMedium
                )
                if (stats.subjectBreakdown.isEmpty()) {
                    Text(
                        text = bi(
                            isBangla,
                            "Complete your first focus session to see BCS subject analytics.",
                            "বিষয়ভিত্তিক পরিসংখ্যান দেখতে প্রথম ফোকাস সেশন সম্পন্ন করুন।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    val maxMins = stats.subjectBreakdown.maxOf { it.totalMinutes }.coerceAtLeast(1)
                    stats.subjectBreakdown.forEach { item ->
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = if (isBangla) item.nameBn else item.nameEn,
                                    style = MaterialTheme.typography.bodyMedium,
                                    fontWeight = FontWeight.Medium
                                )
                                Text(
                                    text = formatDurationMinutes(item.totalMinutes, isBangla),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            LinearProgressIndicator(
                                progress = { item.totalMinutes.toFloat() / maxMins },
                                color = Color(item.colorHex),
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
    }
}

@Composable
private fun KpiCard(
    label: String,
    value: String,
    accentTint: Color,
    modifier: Modifier = Modifier
) {
    GlassCard(
        modifier = modifier,
        shape = RoundedCornerShape(18.dp),
        accentTint = accentTint,
        highlighted = true
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.headlineMedium,
                fontWeight = FontWeight.Bold
            )
        }
    }
}

