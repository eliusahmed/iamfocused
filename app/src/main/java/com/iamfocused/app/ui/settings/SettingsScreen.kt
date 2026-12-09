package com.iamfocused.app.ui.settings

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlin.math.roundToInt
import com.iamfocused.app.BuildConfig
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.StrictnessLevel
import com.iamfocused.app.domain.model.ThemeMode
import com.iamfocused.app.domain.model.UserSettings
import com.iamfocused.app.ui.components.GlassCard
import com.iamfocused.app.ui.components.appFilterChipBorder
import com.iamfocused.app.ui.components.appFilterChipColors
import com.iamfocused.app.ui.components.bi
import com.iamfocused.app.ui.components.formatDurationMinutes
import com.iamfocused.app.util.PermissionStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit

@Composable
fun SettingsScreen(
    settings: UserSettings,
    permissionStatus: PermissionStatus,
    onBack: () -> Unit,
    onUpdateExam: (String, Long) -> Unit,
    onOpenExamDatePicker: () -> Unit,
    onUpdateDailyGoal: (Int) -> Unit,
    onSetDefaultStrictness: (StrictnessLevel) -> Unit,
    onSetAutoDnd: (Boolean) -> Unit,
    onSetLanguage: (AppLanguage) -> Unit,
    onSetTheme: (ThemeMode) -> Unit,
    onOpenWhitelist: () -> Unit,
    onOpenPermissions: () -> Unit,
    onExportBackup: (Uri, (Boolean) -> Unit) -> Unit,
    onImportBackup: (Uri, (Boolean) -> Unit) -> Unit,
    onResetStats: () -> Unit
) {
    BackHandler { onBack() }

    val context = LocalContext.current
    val isBangla = settings.language == AppLanguage.BANGLA
    val today = remember { LocalDate.now() }
    val selectedDate = LocalDate.ofEpochDay(settings.examEpochDay)
    val daysLeft = ChronoUnit.DAYS.between(today, selectedDate).coerceAtLeast(0L)
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    var examTitle by remember(settings.examTitle) { mutableStateOf(settings.examTitle) }
    var goalMinutes by remember(settings.dailyGoalMinutes) { mutableIntStateOf(settings.dailyGoalMinutes) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showFaqSheet by remember { mutableStateOf(false) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            onExportBackup(uri) { ok ->
                Toast.makeText(
                    context,
                    if (ok) bi(isBangla, "Backup exported", "ব্যাকআপ সংরক্ষিত হয়েছে")
                    else bi(isBangla, "Export failed", "ব্যাকআপ ব্যর্থ হয়েছে"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportBackup(uri) { ok ->
                Toast.makeText(
                    context,
                    if (ok) bi(isBangla, "Backup restored", "ব্যাকআপ পুনরুদ্ধার হয়েছে")
                    else bi(isBangla, "Invalid backup file", "সঠিক ব্যাকআপ ফাইল নয়"),
                    Toast.LENGTH_SHORT
                ).show()
            }
        }
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color.Transparent,
                    titleContentColor = MaterialTheme.colorScheme.onBackground,
                    navigationIconContentColor = MaterialTheme.colorScheme.onBackground
                ),
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = bi(isBangla, "Back", "পেছনে")
                        )
                    }
                },
                title = {
                    Text(
                        text = bi(isBangla, "Settings", "সেটিংস"),
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 1. Exam & Study Goals
            SectionTitle(bi(isBangla, "Exam & Daily Goal", "পরীক্ষা ও দৈনিক লক্ষ্য"))
            GlassCard(accentTint = Color(0xFF2DD4BF)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = examTitle,
                            onValueChange = { examTitle = it },
                            label = { Text(bi(isBangla, "Target Exam Name", "লক্ষ্য পরীক্ষার নাম")) },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Button(
                            onClick = { onUpdateExam(examTitle, settings.examEpochDay) },
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Text(bi(isBangla, "Save", "সেভ"))
                        }
                    }

                    SettingsActionRow(
                        icon = Icons.Rounded.CalendarMonth,
                        title = bi(isBangla, "Exam Date", "পরীক্ষার তারিখ"),
                        subtitle = "${selectedDate.format(dateFormatter)} • ${bi(isBangla, "$daysLeft days left", "$daysLeft দিন বাকি")}",
                        trailingText = bi(isBangla, "Change", "পরিবর্তন"),
                        onClick = onOpenExamDatePicker
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    Column {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = bi(isBangla, "Daily Focus Goal", "দৈনিক পড়ার লক্ষ্য"),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = formatDurationMinutes(goalMinutes, isBangla),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary,
                                fontWeight = FontWeight.Bold
                            )
                        }
                        Slider(
                            value = (goalMinutes / 30f).coerceIn(2f, 48f),
                            onValueChange = { goalMinutes = it.roundToInt().coerceIn(2, 48) * 30 },
                            onValueChangeFinished = { onUpdateDailyGoal(goalMinutes) },
                            valueRange = 2f..48f
                        )
                    }
                }
            }

            // 2. Focus & Lock Behavior
            SectionTitle(bi(isBangla, "Focus & Lock Controls", "ফোকাস ও লক নিয়ন্ত্রণ"))
            GlassCard(accentTint = Color(0xFF818CF8)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = bi(isBangla, "Default Strictness", "ডিফল্ট কঠোরতা"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StrictnessLevel.entries.forEach { level ->
                            val isSel = settings.defaultStrictness == level
                            FilterChip(
                                selected = isSel,
                                onClick = { onSetDefaultStrictness(level) },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(selected = isSel),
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

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = bi(isBangla, "Auto Do Not Disturb", "অটো ডু নট ডিস্টার্ব"),
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = bi(isBangla, "Silence distracting notifications while locked", "লক অবস্থায় নোটিফিকেশন নীরব রাখে"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Switch(
                            checked = settings.autoDndQuickLock,
                            onCheckedChange = onSetAutoDnd
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    SettingsActionRow(
                        icon = Icons.Rounded.Apps,
                        title = bi(isBangla, "Allowed Study Apps", "অনুমোদিত পড়ার অ্যাপ"),
                        subtitle = if (settings.whitelistedPackages.isEmpty()) {
                            bi(isBangla, "Full phone lock (0 apps)", "সম্পূর্ণ ফোন লক (০টি অ্যাপ)")
                        } else {
                            bi(isBangla, "${settings.whitelistedPackages.size} app(s) allowed", "${settings.whitelistedPackages.size}টি অ্যাপ অনুমোদিত")
                        },
                        trailingText = bi(isBangla, "Manage", "পরিচালনা"),
                        onClick = onOpenWhitelist
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    SettingsActionRow(
                        icon = Icons.Rounded.Security,
                        title = bi(isBangla, "Permissions & Battery Guide", "অনুমতি ও ব্যাটারি গাইড"),
                        subtitle = if (permissionStatus.isCoreLockReady) {
                            bi(isBangla, "All core lock permissions granted", "সকল মূল অনুমতি দেওয়া আছে")
                        } else {
                            bi(isBangla, "Action needed for reliable locking", "সঠিক লকের জন্য অনুমতি প্রয়োজন")
                        },
                        trailingText = bi(isBangla, "Open", "খুলুন"),
                        onClick = onOpenPermissions
                    )
                }
            }

            // 3. Appearance & Language
            SectionTitle(bi(isBangla, "Appearance & Language", "থিম ও ভাষা"))
            GlassCard(accentTint = Color(0xFF38BDF8)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text(
                        text = bi(isBangla, "App Language", "অ্যাপের ভাষা"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        AppLanguage.entries.forEach { lang ->
                            val isSel = settings.language == lang
                            FilterChip(
                                selected = isSel,
                                onClick = { onSetLanguage(lang) },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(selected = isSel),
                                modifier = Modifier.weight(1f),
                                label = { Text(lang.displayName, maxLines = 1) }
                            )
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    Text(
                        text = bi(isBangla, "Theme Mode", "থিম মোড"),
                        style = MaterialTheme.typography.titleMedium
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        ThemeMode.entries.forEach { mode ->
                            val isSel = settings.themeMode == mode
                            FilterChip(
                                selected = isSel,
                                onClick = { onSetTheme(mode) },
                                colors = appFilterChipColors(),
                                border = appFilterChipBorder(selected = isSel),
                                modifier = Modifier.weight(1f),
                                label = {
                                    Text(
                                        text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                        maxLines = 1
                                    )
                                }
                            )
                        }
                    }
                }
            }

            // 4. Data & Backup
            SectionTitle(bi(isBangla, "Data & Backup", "ডাটা ও ব্যাকআপ"))
            GlassCard(accentTint = Color(0xFFF59E0B)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = { exportLauncher.launch("i_am_focused_backup.json") },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Upload, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(bi(isBangla, "Export", "এক্সপোর্ট"), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { importLauncher.launch(arrayOf("application/json", "*/*")) },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(bi(isBangla, "Restore", "রিস্টোর"), maxLines = 1)
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    SettingsActionRow(
                        icon = Icons.Rounded.DeleteForever,
                        title = bi(isBangla, "Reset Study Statistics", "পড়ার পরিসংখ্যান মুছুন"),
                        subtitle = bi(isBangla, "Clears session logs & streak (keeps schedules)", "সেশন ও স্ট্রিক মুছে ফেলবে (রুটিন থাকবে)"),
                        trailingText = bi(isBangla, "Reset", "রিসেট"),
                        onClick = { showResetConfirm = true }
                    )
                }
            }

            // 5. About & Developer
            SectionTitle(bi(isBangla, "About", "সম্পর্কে"))
            GlassCard(accentTint = Color(0xFFFB7185)) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    SettingsInfoRow(
                        icon = Icons.Rounded.Code,
                        title = bi(isBangla, "Developer", "ডেভেলপার"),
                        value = "Elius Ahmed"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    SettingsInfoRow(
                        icon = Icons.Rounded.Info,
                        title = bi(isBangla, "App Version", "অ্যাপ সংস্করণ"),
                        value = "I Am Focused v${BuildConfig.VERSION_NAME} (${BuildConfig.VERSION_CODE})"
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    SettingsActionRow(
                        icon = Icons.AutoMirrored.Rounded.HelpOutline,
                        title = bi(isBangla, "FAQ & Troubleshooting", "প্রশ্নোত্তর ও সমস্যা সমাধান"),
                        subtitle = bi(
                            isBangla,
                            "How to enable permissions, Restricted Settings fix & FAQ",
                            "সব অনুমতি, Restricted Settings সমাধান ও সাধারণ প্রশ্ন"
                        ),
                        trailingText = bi(isBangla, "Open", "খুলুন"),
                        onClick = { showFaqSheet = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    SettingsActionRow(
                        icon = Icons.Rounded.Groups,
                        title = bi(isBangla, "Telegram Group", "টেলিগ্রাম গ্রুপ"),
                        subtitle = bi(
                            isBangla,
                            "Join community for updates, feedback & support",
                            "আপডেট, মতামত ও সহায়তার জন্য গ্রুপে যুক্ত হোন"
                        ),
                        trailingText = bi(isBangla, "Join", "যুক্ত হোন"),
                        onClick = {
                            openExternalUrl(
                                context = context,
                                url = "https://t.me/IamFocusedNow",
                                errorMessage = bi(
                                    isBangla,
                                    "No app found to open Telegram link",
                                    "লিংক খোলার কোনো অ্যাপ পাওয়া যায়নি"
                                )
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    SettingsActionRow(
                        icon = Icons.Rounded.Public,
                        title = bi(isBangla, "GitHub", "গিটহাব"),
                        subtitle = "github.com/eliusahmed/iamfocused",
                        trailingText = bi(isBangla, "Open", "খুলুন"),
                        onClick = {
                            openExternalUrl(
                                context = context,
                                url = "https://github.com/eliusahmed/iamfocused",
                                errorMessage = bi(
                                    isBangla,
                                    "No browser found to open link",
                                    "লিংক খোলার কোনো ব্রাউজার পাওয়া যায়নি"
                                )
                            )
                        }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    SettingsActionRow(
                        icon = Icons.Rounded.Policy,
                        title = bi(isBangla, "Privacy Policy", "প্রাইভেসি পলিসি"),
                        subtitle = bi(isBangla, "100% offline local processing, zero tracking", "১০০% অফলাইন, কোনো ট্র্যাকিং নেই"),
                        trailingText = bi(isBangla, "View", "দেখুন"),
                        onClick = { showPrivacyDialog = true }
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedButton(
                            onClick = {
                                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                                    type = "text/plain"
                                    putExtra(
                                        Intent.EXTRA_TEXT,
                                        "Stay distraction-free for BCS & competitive exams with I Am Focused! https://play.google.com/store/apps/details?id=${context.packageName}"
                                    )
                                }
                                context.startActivity(Intent.createChooser(shareIntent, "Share I Am Focused"))
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(bi(isBangla, "Share", "শেয়ার"), maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = {
                                val marketIntent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("market://details?id=${context.packageName}")
                                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                runCatching { context.startActivity(marketIntent) }.onFailure {
                                    val webIntent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://play.google.com/store/apps/details?id=${context.packageName}")
                                    ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                                    runCatching { context.startActivity(webIntent) }
                                }
                            },
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Icon(Icons.Rounded.StarRate, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(6.dp))
                            Text(bi(isBangla, "Rate App", "রেট দিন"), maxLines = 1)
                        }
                    }
                }
            }

            Spacer(Modifier.height(24.dp))
        }
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            title = { Text(bi(isBangla, "Reset Study Stats?", "পরিসংখ্যান মুছবেন?")) },
            text = {
                Text(
                    bi(
                        isBangla,
                        "All recorded focus sessions and your streak will be deleted permanently.",
                        "সংরক্ষিত সকল ফোকাস সেশন ও স্ট্রিক স্থায়ীভাবে মুছে যাবে।"
                    )
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.error),
                    onClick = {
                        onResetStats()
                        showResetConfirm = false
                        Toast.makeText(
                            context,
                            bi(isBangla, "Stats reset", "পরিসংখ্যান মুছে ফেলা হয়েছে"),
                            Toast.LENGTH_SHORT
                        ).show()
                    }
                ) {
                    Text(bi(isBangla, "Delete All", "মুছে ফেলুন"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(bi(isBangla, "Cancel", "বাতিল"))
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text(bi(isBangla, "Privacy Policy", "প্রাইভেসি পলিসি")) },
            text = {
                Text(
                    bi(
                        isBangla,
                        "I Am Focused operates 100% offline on your device.\n\n• Usage Access & Display Over Other Apps are used solely to detect distracting app launches during active focus locks.\n• Installed app selection (Allowed Study Apps) stays strictly on-device and is never transmitted.\n• Exact Alarms & Do Not Disturb keep your study schedule reliable.\n\nDeveloper: Elius Ahmed",
                        "আই অ্যাম ফোকাসড আপনার ডিভাইসে ১০০% অফলাইনে কাজ করে।\n\n• Usage Access ও Overlay শুধুমাত্র লক চলাকালীন অন্য অ্যাপ বন্ধ রাখতে ব্যবহৃত হয়।\n• অনুমোদিত অ্যাপের তালিকা কখনোই বাইরে পাঠানো হয় না।\n• অ্যালার্ম ও DND শুধুমাত্র রুটিন অনুযায়ী লক চালাতে ব্যবহৃত হয়।\n\nডেভেলপার: Elius Ahmed"
                    )
                )
            },
            confirmButton = {
                Button(onClick = { showPrivacyDialog = false }) {
                    Text("OK")
                }
            }
        )
    }

    if (showFaqSheet) {
        FaqAndGuideSheet(
            isBangla = isBangla,
            onDismiss = { showFaqSheet = false }
        )
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.primary,
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(horizontal = 4.dp)
    )
}

@Composable
private fun SettingsActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    trailingText: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        TextButton(onClick = onClick) {
            Text(trailingText, fontWeight = FontWeight.SemiBold)
        }
    }
}

@Composable
private fun SettingsInfoRow(
    icon: ImageVector,
    title: String,
    value: String
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            modifier = Modifier.weight(1f)
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary
        )
    }
}

private fun openExternalUrl(context: Context, url: String, errorMessage: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
    }
}

