package com.iamfocused.app.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.ThemeMode
import com.iamfocused.app.domain.model.UserSettings
import com.iamfocused.app.util.OemBatteryHelper
import com.iamfocused.app.util.PermissionHelper
import com.iamfocused.app.util.PermissionStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

fun bi(isBangla: Boolean, en: String, bn: String): String = if (isBangla) bn else en

fun formatDurationMinutes(minutes: Int, isBangla: Boolean): String {
    val hrs = minutes / 60
    val mins = minutes % 60
    return if (isBangla) {
        when {
            hrs > 0 && mins > 0 -> "${hrs}ঘ ${mins}মি"
            hrs > 0 -> "${hrs}ঘ"
            else -> "${mins}মি"
        }
    } else {
        when {
            hrs > 0 && mins > 0 -> "${hrs}h ${mins}m"
            hrs > 0 -> "${hrs}h"
            else -> "${mins}m"
        }
    }
}

fun formatDurationSeconds(totalSeconds: Long, isBangla: Boolean): String {
    val safe = totalSeconds.coerceAtLeast(1L)
    val days = safe / 86_400L
    val hrs = (safe % 86_400L) / 3600L
    val mins = (safe % 3600L) / 60L
    val secs = safe % 60L

    val parts = mutableListOf<String>()
    if (days > 0) parts += if (isBangla) "${days}দিন" else "${days}d"
    if (hrs > 0) parts += if (isBangla) "${hrs}ঘ" else "${hrs}h"
    if (mins > 0) parts += if (isBangla) "${mins}মি" else "${mins}m"
    if (secs > 0 && days == 0L) parts += if (isBangla) "${secs}সে" else "${secs}s"
    if (parts.isEmpty()) parts += if (isBangla) "0সে" else "0s"
    return parts.joinToString(" ")
}

fun formatTimeOfDay(totalMinutes: Int): String {
    val h24 = (totalMinutes / 60) % 24
    val m = totalMinutes % 60
    val amPm = if (h24 < 12) "AM" else "PM"
    val h12 = when {
        h24 == 0 -> 12
        h24 > 12 -> h24 - 12
        else -> h24
    }
    return String.format("%02d:%02d %s", h12, m, amPm)
}

@Composable
fun PermissionSetupSheet(
    status: PermissionStatus,
    isBangla: Boolean,
    onRefresh: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefresh() }

    val oemGuide = remember { OemBatteryHelper.getDeviceGuide() }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(
                text = bi(isBangla, "Focus Lock Permissions", "ফোকাস লক অনুমতি"),
                style = MaterialTheme.typography.titleLarge
            )
            Text(
                text = bi(
                    isBangla,
                    "100% offline & Play-safe. No Accessibility or Device Admin required.",
                    "১০০% অফলাইন ও প্লে-স্টোর নিরাপদ। কোনো ডাটা বাইরে যায় না।"
                ),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            PermissionRow(
                title = bi(isBangla, "1. Display Over Other Apps (Required)", "১. অন্য অ্যাপের ওপর দেখানো (আবশ্যক)"),
                subtitle = bi(isBangla, "Shows the calm lock screen when you switch apps.", "অন্য অ্যাপে গেলে লক স্ক্রিন দেখায়।"),
                granted = status.hasOverlay,
                isBangla = isBangla,
                onGrant = { PermissionHelper.openOverlaySettings(context) }
            )

            PermissionRow(
                title = bi(isBangla, "2. Usage Access (Required)", "২. ইউসেজ অ্যাক্সেস (আবশ্যক)"),
                subtitle = bi(isBangla, "Detects distracting app opens during a lock slot.", "লক চলাকালীন অন্য অ্যাপ খোলা শনাক্ত করে।"),
                granted = status.hasUsageStats,
                isBangla = isBangla,
                onGrant = { PermissionHelper.openUsageStatsSettings(context) }
            )

            PermissionRow(
                title = bi(isBangla, "3. Do Not Disturb Access", "৩. ডু নট ডিস্টার্ব অনুমতি"),
                subtitle = bi(isBangla, "Silences social notifications while studying.", "পড়ার সময় অপ্রয়োজনীয় নোটিফিকেশন বন্ধ রাখে।"),
                granted = status.hasDndAccess,
                isBangla = isBangla,
                onGrant = { PermissionHelper.openDndSettings(context) }
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                PermissionRow(
                    title = bi(isBangla, "4. Exact Alarms & Watchdog (Required)", "৪. অ্যালার্ম ও ওয়াচডগ (আবশ্যক)"),
                    subtitle = bi(isBangla, "Keeps lock active across reboots and if stopped from Quick Settings.", "রিবুট বা কুইক সেটিংস থেকে বন্ধ করলেও লক চালু রাখে।"),
                    granted = status.hasExactAlarms,
                    isBangla = isBangla,
                    onGrant = { PermissionHelper.openExactAlarmSettings(context) }
                )
            }

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                PermissionRow(
                    title = bi(isBangla, "5. Timer Notifications", "৫. টাইমার নোটিফিকেশন"),
                    subtitle = bi(isBangla, "Displays remaining study time in the status bar.", "স্ট্যাটাস বারে বাকি সময় দেখায়।"),
                    granted = status.hasNotifications,
                    isBangla = isBangla,
                    onGrant = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) }
                )
            }

            Card(
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(modifier = Modifier.padding(14.dp)) {
                    Text(
                        text = bi(
                            isBangla,
                            "Restricted Setting Grayed Out? (Android 13–16)",
                            "অপশন বন্ধ ('Restricted Setting') দেখাচ্ছে?"
                        ),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = bi(
                            isBangla,
                            "Tap 'Open App Info' → top-right ⋮ menu → 'Allow restricted settings' → verify PIN/fingerprint, then come back and enable Overlay & Usage Access.",
                            "'App Info খুলুন' চাপুন → উপরে ডানদিকে ⋮ মেনু → 'Allow restricted settings' → পিন দিন, তারপর ফিরে এসে অনুমতি অন করুন।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text(
                        text = "${oemGuide.manufacturerLabel} Tip",
                        style = MaterialTheme.typography.titleSmall
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = if (isBangla) oemGuide.stepsBn else oemGuide.stepsEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    OutlinedButton(onClick = { PermissionHelper.openAppDetailsSettings(context) }) {
                        Text(bi(isBangla, "Open App Info & Battery", "App Info ও ব্যাটারি খুলুন"))
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRefresh,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(bi(isBangla, "Refresh Status", "রিফ্রেশ"))
                }
                Button(
                    onClick = onDismiss,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(bi(isBangla, "Done", "সম্পন্ন"))
                }
            }
        }
    }
}

@Composable
private fun PermissionRow(
    title: String,
    subtitle: String,
    granted: Boolean,
    isBangla: Boolean,
    onGrant: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (granted) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = if (granted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleMedium)
                Text(
                    subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (!granted) {
                Spacer(Modifier.width(8.dp))
                TextButton(onClick = onGrant) {
                    Text(bi(isBangla, "Allow", "অনুমতি"), fontWeight = FontWeight.SemiBold)
                }
            }
        }
    }
}

@Composable
fun SettingsDialog(
    settings: UserSettings,
    onUpdateExam: (String, Long) -> Unit,
    onUpdateDailyGoal: (Int) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onSetAutoDnd: (Boolean) -> Unit,
    onOpenPermissions: () -> Unit,
    onDismiss: () -> Unit
) {
    val isBangla = settings.language == AppLanguage.BANGLA
    val today = remember { LocalDate.now() }
    var examTitle by remember(settings.examTitle) { mutableStateOf(settings.examTitle) }
    var selectedEpochDay by remember(settings.examEpochDay) { mutableLongStateOf(settings.examEpochDay) }
    var showDatePicker by remember { mutableStateOf(false) }
    var goalMinutes by remember(settings.dailyGoalMinutes) { mutableIntStateOf(settings.dailyGoalMinutes) }

    val selectedDate = LocalDate.ofEpochDay(selectedEpochDay)
    val daysLeft = ChronoUnit.DAYS.between(today, selectedDate).coerceAtLeast(0L)
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(bi(isBangla, "Study Settings", "পড়াশোনার সেটিংস")) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = examTitle,
                    onValueChange = { examTitle = it },
                    label = { Text(bi(isBangla, "Target Exam Name", "লক্ষ্য পরীক্ষার নাম")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                Card(
                    onClick = { showDatePicker = true },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bi(isBangla, "Exam Date", "পরীক্ষার তারিখ"),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Text(
                                text = selectedDate.format(dateFormatter),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = bi(
                                    isBangla,
                                    "$daysLeft days left from today",
                                    "আজ থেকে $daysLeft দিন বাকি"
                                ),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Icon(
                            imageVector = Icons.Rounded.CalendarMonth,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                Text(
                    text = bi(
                        isBangla,
                        "Daily Focus Goal: ${formatDurationMinutes(goalMinutes, false)}",
                        "দৈনিক লক্ষ্য: ${formatDurationMinutes(goalMinutes, true)}"
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Medium
                )
                Slider(
                    value = (goalMinutes / 30).toFloat(),
                    onValueChange = { goalMinutes = it.toInt() * 30 },
                    valueRange = 2f..28f
                )

                Text(bi(isBangla, "Language / ভাষা", "ভাষা / Language"), style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    AppLanguage.entries.forEach { lang ->
                        FilterChip(
                            selected = settings.language == lang,
                            onClick = { onSetLanguage(lang) },
                            label = { Text(lang.displayName) }
                        )
                    }
                }

                Text(bi(isBangla, "Theme", "থিম"), style = MaterialTheme.typography.labelMedium)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    ThemeMode.entries.forEach { mode ->
                        FilterChip(
                            selected = settings.themeMode == mode,
                            onClick = { onSetTheme(mode) },
                            label = { Text(mode.name.lowercase().replaceFirstChar { it.uppercase() }) }
                        )
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = bi(isBangla, "Auto DND on Quick Lock", "কুইক লকে অটো DND"),
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Switch(
                        checked = settings.autoDndQuickLock,
                        onCheckedChange = onSetAutoDnd
                    )
                }

                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenPermissions()
                    },
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(bi(isBangla, "Check Permissions & Battery Guide", "অনুমতি ও ব্যাটারি গাইড"))
                }
            }
        },
        confirmButton = {
            Button(onClick = {
                onUpdateExam(examTitle, selectedEpochDay)
                onUpdateDailyGoal(goalMinutes)
                onDismiss()
            }) {
                Text(bi(isBangla, "Save", "সংরক্ষণ"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(bi(isBangla, "Cancel", "বাতিল"))
            }
        }
    )

    if (showDatePicker) {
        ExamDatePickerDialog(
            initialEpochDay = selectedEpochDay,
            isBangla = isBangla,
            onDateSelected = { pickedEpochDay ->
                selectedEpochDay = pickedEpochDay
                showDatePicker = false
            },
            onDismiss = { showDatePicker = false }
        )
    }
}

@Composable
fun ExamDatePickerDialog(
    initialEpochDay: Long,
    isBangla: Boolean,
    onDateSelected: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    val todayUtcMillis = remember {
        LocalDate.now().atStartOfDay(ZoneOffset.UTC).toInstant().toEpochMilli()
    }
    val initialUtcMillis = remember(initialEpochDay) {
        LocalDate.ofEpochDay(initialEpochDay)
            .atStartOfDay(ZoneOffset.UTC)
            .toInstant()
            .toEpochMilli()
            .coerceAtLeast(todayUtcMillis)
    }
    val datePickerState = rememberDatePickerState(
        initialSelectedDateMillis = initialUtcMillis,
        selectableDates = object : SelectableDates {
            override fun isSelectableDate(utcTimeMillis: Long): Boolean {
                return utcTimeMillis >= todayUtcMillis
            }
        }
    )

    DatePickerDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(
                onClick = {
                    val millis = datePickerState.selectedDateMillis ?: initialUtcMillis
                    val pickedDate = Instant.ofEpochMilli(millis).atZone(ZoneOffset.UTC).toLocalDate()
                    onDateSelected(pickedDate.toEpochDay())
                }
            ) {
                Text(bi(isBangla, "Set Date", "নির্বাচন করুন"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(bi(isBangla, "Cancel", "বাতিল"))
            }
        }
    ) {
        DatePicker(state = datePickerState)
    }
}

data class BrutalQuote(val en: String, val bn: String)

val BRUTAL_QUOTES = listOf(
    BrutalQuote(
        en = "While you're scrolling reels, someone with fewer resources is finishing another BCS chapter.",
        bn = "আপনি যখন রিলস দেখছেন, তখন আপনার চেয়ে কম সুযোগ পাওয়া কেউ আরেকটি বিসিএস অধ্যায় শেষ করছে।"
    ),
    BrutalQuote(
        en = "Nobody cares how tired you are. The merit list only counts marks.",
        bn = "আপনি কতটা ক্লান্ত তা কেউ দেখবে না। মেধা তালিকা শুধু নম্বর গোনে।"
    ),
    BrutalQuote(
        en = "Every 10 minutes wasted on your phone is a question left blank in the exam hall.",
        bn = "ফোনে নষ্ট করা প্রতি ১০ মিনিট পরীক্ষার হলে একটি উত্তর না জানা প্রশ্নের সমান।"
    ),
    BrutalQuote(
        en = "Thousands are fighting for the same cadre post. Your phone is their biggest ally.",
        bn = "হাজার হাজার প্রতিযোগী একই ক্যাডার পদের জন্য লড়ছে—আপনার ফোনই তাদের সবচেয়ে বড় বন্ধু।"
    ),
    BrutalQuote(
        en = "Stop negotiating with your laziness. Lock the phone and open the book.",
        bn = "অলসতার সাথে আপস বন্ধ করুন। ফোন লক করুন, বই খুলুন।"
    ),
    BrutalQuote(
        en = "You don't lack time. You leak hours into a glowing screen.",
        bn = "আপনার সময়ের অভাব নেই—আপনি ঘণ্টার পর ঘণ্টা স্ক্রিনের পেছনে নষ্ট করছেন।"
    ),
    BrutalQuote(
        en = "One year of brutal discipline beats a lifetime of explaining why you failed.",
        bn = "এক বছরের কঠোর পরিশ্রম সারা জীবনের ব্যর্থতার অজুহাত দেওয়ার চেয়ে অনেক ভালো।"
    ),
    BrutalQuote(
        en = "If your screen time is higher than your study hours, you already know the result.",
        bn = "যদি আপনার স্ক্রিন টাইম পড়ার সময়ের চেয়ে বেশি হয়, ফলাফল আপনি আগেই জানেন।"
    ),
    BrutalQuote(
        en = "Comfort now means panic later. Choose the harder chair today.",
        bn = "আজকের আরাম মানে পরীক্ষার আগের দিন আতঙ্ক। আজই কঠিন পরিশ্রম বেছে নিন।"
    ),
    BrutalQuote(
        en = "Your future self is watching what you do right now. Don't betray them for a notification.",
        bn = "আপনার ভবিষ্যৎ আপনার বর্তমানের দিকে তাকিয়ে আছে। সামান্য নোটিফিকেশনের জন্য নিজেকে ঠকাবেন না।"
    )
)

@Composable
fun BrutalQuoteBanner(
    isBangla: Boolean,
    quoteIndex: Int,
    onTapNext: () -> Unit
) {
    val quote = BRUTAL_QUOTES[quoteIndex.mod(BRUTAL_QUOTES.size)]
    GlassCard(
        shape = RoundedCornerShape(14.dp),
        accentTint = MaterialTheme.colorScheme.primary,
        onClick = onTapNext,
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 4.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(16.dp)
            )
            Spacer(Modifier.width(8.dp))
            AnimatedContent(
                targetState = if (isBangla) quote.bn else quote.en,
                label = "brutal_quote"
            ) { text ->
                Text(
                    text = text,
                    style = MaterialTheme.typography.bodySmall,
                    fontStyle = FontStyle.Italic,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.85f),
                    maxLines = 2
                )
            }
        }
    }
}

