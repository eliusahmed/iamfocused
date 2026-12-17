package com.iamfocused.app.ui.settings

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.media.RingtoneManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Apps
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.BatterySaver
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Policy
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.StarRate
import androidx.compose.material.icons.rounded.Storage
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Upload
import androidx.compose.material.icons.rounded.Wallpaper
import androidx.compose.material.icons.rounded.WarningAmber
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
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.iamfocused.app.BuildConfig
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.LockScreenPreset
import com.iamfocused.app.domain.model.StrictnessLevel
import com.iamfocused.app.domain.model.ThemeMode
import com.iamfocused.app.domain.model.UserSettings
import com.iamfocused.app.service.FocusAntiTamperService
import com.iamfocused.app.service.FocusDeviceAdminReceiver
import com.iamfocused.app.ui.components.AntiTamperDisclosureDialog
import com.iamfocused.app.ui.components.GlassCard
import com.iamfocused.app.ui.components.WhatsNewDialog
import com.iamfocused.app.ui.components.appFilterChipBorder
import com.iamfocused.app.ui.components.appFilterChipColors
import com.iamfocused.app.ui.components.bi
import com.iamfocused.app.ui.components.formatDurationMinutes
import com.iamfocused.app.ui.components.formatDurationSeconds
import com.iamfocused.app.util.PermissionStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import kotlin.math.max
import kotlin.math.roundToInt

private enum class SettingsTopic {
    HUB,
    GOAL,
    LOCK_CONTROLS,
    LOCK_STUDIO,
    APPEARANCE,
    DATA,
    ABOUT
}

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
    onSetLockEndSound: (Boolean) -> Unit,
    onSetLockEndVibration: (Boolean) -> Unit,
    onSetCustomWallpaper: (Boolean) -> Unit,
    onSetWallpaperDimAlpha: (Float) -> Unit,
    onSetCustomPinnedQuote: (String) -> Unit,
    onSetShowLockScreenTodos: (Boolean) -> Unit,
    onSetLockScreenTimeout: (Int) -> Unit,
    onSetLockScreenPreset: (LockScreenPreset) -> Unit,
    onSetLockEndToneUri: (String?) -> Unit,
    onOpenWhitelist: () -> Unit,
    onOpenPermissions: () -> Unit,
    onExportBackup: (Uri, (Boolean) -> Unit) -> Unit,
    onImportBackup: (Uri, (Boolean) -> Unit) -> Unit,
    onResetStats: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val isBangla = settings.language == AppLanguage.BANGLA

    var isDeviceAdminActive by remember {
        mutableStateOf(FocusDeviceAdminReceiver.isActive(context))
    }
    var isAntiTamperEnabled by remember {
        mutableStateOf(FocusAntiTamperService.isEnabled(context))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDeviceAdminActive = FocusDeviceAdminReceiver.isActive(context)
                isAntiTamperEnabled = FocusAntiTamperService.isEnabled(context)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    var currentTopic by rememberSaveable { mutableStateOf(SettingsTopic.HUB) }
    var wallpaperReloadKey by remember { mutableIntStateOf(0) }

    BackHandler(enabled = true) {
        if (currentTopic != SettingsTopic.HUB) {
            currentTopic = SettingsTopic.HUB
        } else {
            onBack()
        }
    }

    val today = remember { LocalDate.now() }
    val selectedDate = LocalDate.ofEpochDay(settings.examEpochDay)
    val daysLeft = ChronoUnit.DAYS.between(today, selectedDate).coerceAtLeast(0L)
    val dateFormatter = remember { DateTimeFormatter.ofPattern("dd MMM yyyy") }

    var examTitle by remember(settings.examTitle) { mutableStateOf(settings.examTitle) }
    var goalMinutes by remember(settings.dailyGoalMinutes) { mutableIntStateOf(settings.dailyGoalMinutes) }
    var dimAlpha by remember(settings.wallpaperDimAlpha) { mutableStateOf(settings.wallpaperDimAlpha) }
    var pinnedQuoteInput by remember(settings.customPinnedQuote) { mutableStateOf(settings.customPinnedQuote) }
    var showResetConfirm by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var showFaqSheet by remember { mutableStateOf(false) }
    var showWhatsNewDialog by remember { mutableStateOf(false) }
    var showAntiTamperDisclosure by remember { mutableStateOf(false) }
    var showCustomTimeoutDialog by remember { mutableStateOf(false) }

    // Hoisted ActivityResultLaunchers outside AnimatedContent so results survive transitions
    val wallpaperPickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val saved = withContext(Dispatchers.IO) {
                    saveDownscaledWallpaper(context, uri)
                }
                if (saved) {
                    wallpaperReloadKey++
                    onSetCustomWallpaper(true)
                    Toast.makeText(
                        context,
                        bi(isBangla, "Lock wallpaper saved", "লক ওয়ালপেপার সংরক্ষিত হয়েছে"),
                        Toast.LENGTH_SHORT
                    ).show()
                } else {
                    Toast.makeText(
                        context,
                        bi(isBangla, "Could not load selected image", "ছবিটি লোড করা যায়নি"),
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }
    }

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

    val ringtonePickerLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val pickedUri: Uri? = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI, Uri::class.java)
            } else {
                @Suppress("DEPRECATION")
                result.data?.getParcelableExtra(RingtoneManager.EXTRA_RINGTONE_PICKED_URI)
            }
            onSetLockEndToneUri(pickedUri?.toString())
        }
    }

    val topBarTitle = when (currentTopic) {
        SettingsTopic.HUB -> bi(isBangla, "Settings", "সেটিংস")
        SettingsTopic.GOAL -> bi(isBangla, "Exam & Daily Goal", "পরীক্ষা ও দৈনিক লক্ষ্য")
        SettingsTopic.LOCK_CONTROLS -> bi(isBangla, "Focus & Lock Controls", "ফোকাস ও লক নিয়ন্ত্রণ")
        SettingsTopic.LOCK_STUDIO -> bi(isBangla, "Lock Screen Studio", "লক স্ক্রিন স্টুডিও")
        SettingsTopic.APPEARANCE -> bi(isBangla, "Appearance & Language", "থিম ও ভাষা")
        SettingsTopic.DATA -> bi(isBangla, "Data & Backup", "ডাটা ও ব্যাকআপ")
        SettingsTopic.ABOUT -> bi(isBangla, "Help & About", "সহায়তা ও সম্পর্কে")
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
                    IconButton(
                        onClick = {
                            if (currentTopic != SettingsTopic.HUB) {
                                currentTopic = SettingsTopic.HUB
                            } else {
                                onBack()
                            }
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = bi(isBangla, "Back", "পেছনে")
                        )
                    }
                },
                title = {
                    Text(
                        text = topBarTitle,
                        fontWeight = FontWeight.Bold
                    )
                }
            )
        }
    ) { innerPadding ->
        AnimatedContent(
            targetState = currentTopic,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            transitionSpec = {
                if (targetState == SettingsTopic.HUB) {
                    (slideInHorizontally { -it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { it / 4 } + fadeOut())
                } else {
                    (slideInHorizontally { it / 4 } + fadeIn()) togetherWith
                        (slideOutHorizontally { -it / 4 } + fadeOut())
                }
            },
            label = "settings_topic_nav"
        ) { topic ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                when (topic) {
                    SettingsTopic.HUB -> {
                        // 1. Hero Exam & Goal Summary Card
                        GlassCard(
                            onClick = { currentTopic = SettingsTopic.GOAL },
                            shape = RoundedCornerShape(22.dp),
                            accentTint = Color(0xFF2DD4BF),
                            highlighted = true
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(
                                    modifier = Modifier.weight(1f),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Text(
                                        text = settings.examTitle.ifBlank { bi(isBangla, "Target Exam", "লক্ষ্য পরীক্ষা") },
                                        style = MaterialTheme.typography.titleLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val examMonthYear = remember(settings.examEpochDay) {
                                        selectedDate.format(DateTimeFormatter.ofPattern("MMM yyyy"))
                                    }
                                    Text(
                                        text = bi(
                                            isBangla,
                                            "$daysLeft days left ($examMonthYear) • Goal: ${formatDurationMinutes(settings.dailyGoalMinutes, false)}/day",
                                            "$daysLeft দিন বাকি ($examMonthYear) • লক্ষ্য: ${formatDurationMinutes(settings.dailyGoalMinutes, true)}/দিন"
                                        ),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = bi(isBangla, "Edit", "সম্পাদনা"),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    }
                                }
                            }
                        }

                        // 2. 2-Column Bento Quick-Status Row
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            val permOk = permissionStatus.isCoreLockReady
                            val permColor = if (permOk) Color(0xFF10B981) else Color(0xFFF59E0B)
                            GlassCard(
                                onClick = onOpenPermissions,
                                shape = RoundedCornerShape(20.dp),
                                accentTint = permColor,
                                highlighted = !permOk,
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(permColor.copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = if (permOk) Icons.Rounded.Security else Icons.Rounded.WarningAmber,
                                            contentDescription = null,
                                            tint = permColor,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = bi(isBangla, "Protection", "সুরক্ষা"),
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (permOk) {
                                            bi(isBangla, "All OK", "সব ঠিক আছে")
                                        } else {
                                            bi(isBangla, "Action needed", "অনুমতি দিন")
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        color = permColor,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            val strictTitle = if (isBangla) settings.defaultStrictness.titleBn else settings.defaultStrictness.titleEn
                            val allowedCount = settings.whitelistedPackages.size
                            GlassCard(
                                onClick = { currentTopic = SettingsTopic.LOCK_CONTROLS },
                                shape = RoundedCornerShape(20.dp),
                                accentTint = Color(0xFF818CF8),
                                modifier = Modifier.weight(1f)
                            ) {
                                Column(
                                    modifier = Modifier.padding(14.dp),
                                    verticalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(Color(0xFF818CF8).copy(alpha = 0.16f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Apps,
                                            contentDescription = null,
                                            tint = Color(0xFF818CF8),
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                    Text(
                                        text = strictTitle,
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                    Text(
                                        text = if (allowedCount == 0) {
                                            bi(isBangla, "Full lock (0)", "ফুল লক (০)")
                                        } else {
                                            bi(isBangla, "$allowedCount allowed apps", "${allowedCount}টি অ্যাপ অনুমোদিত")
                                        },
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }

                        // 3. Topic-Wise Grouped Expressive List
                        val strictText = if (isBangla) settings.defaultStrictness.titleBn else settings.defaultStrictness.titleEn
                        val dndText = if (settings.autoDndQuickLock) bi(isBangla, "DND On", "DND চালু") else bi(isBangla, "DND Off", "DND বন্ধ")
                        val vibText = if (settings.lockEndVibrationEnabled) bi(isBangla, "Vibration On", "ভাইব্রেশন চালু") else bi(isBangla, "Vibration Off", "ভাইব্রেশন বন্ধ")
                        val presetName = if (isBangla) settings.lockScreenPreset.titleBn else settings.lockScreenPreset.titleEn
                        val wallText = if (settings.hasCustomWallpaper) bi(isBangla, "Custom wallpaper", "কাস্টম ওয়ালপেপার") else bi(isBangla, "Default theme", "ডিফল্ট থিম")
                        val todoText = if (settings.showLockScreenTodos) bi(isBangla, "To-Do On", "টু-ডু চালু") else bi(isBangla, "To-Do Off", "টু-ডু বন্ধ")
                        val timeoutText = when (settings.lockScreenTimeoutSeconds) {
                            -1 -> bi(isBangla, " • Keep On", " • স্ক্রিন চালু")
                            0 -> ""
                            else -> " • ${formatDurationSeconds(settings.lockScreenTimeoutSeconds.toLong(), isBangla)} ${bi(isBangla, "off", "অফ")}"
                        }
                        val themeText = when (settings.themeMode) {
                            ThemeMode.SYSTEM -> bi(isBangla, "System theme", "সিস্টেম থিম")
                            ThemeMode.LIGHT -> bi(isBangla, "Light theme", "লাইট থিম")
                            ThemeMode.DARK -> bi(isBangla, "Dark theme", "ডার্ক থিম")
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            HubTopicRow(
                                icon = Icons.Rounded.Lock,
                                tint = Color(0xFF818CF8),
                                title = bi(isBangla, "Focus & Lock Controls", "ফোকাস ও লক নিয়ন্ত্রণ"),
                                subtitle = "$strictText • $dndText • $vibText",
                                shape = expressiveRowShape(index = 0, count = 5),
                                onClick = { currentTopic = SettingsTopic.LOCK_CONTROLS }
                            )
                            HubTopicRow(
                                icon = Icons.Rounded.Wallpaper,
                                tint = Color(0xFF2DD4BF),
                                title = bi(isBangla, "Lock Screen Studio", "লক স্ক্রিন স্টুডিও"),
                                subtitle = "$presetName • $wallText • ${bi(isBangla, "Dim", "ডিম")} ${(settings.wallpaperDimAlpha * 100).toInt()}%$timeoutText • $todoText",
                                shape = expressiveRowShape(index = 1, count = 5),
                                onClick = { currentTopic = SettingsTopic.LOCK_STUDIO }
                            )
                            HubTopicRow(
                                icon = Icons.Rounded.Palette,
                                tint = Color(0xFF38BDF8),
                                title = bi(isBangla, "Appearance & Language", "থিম ও ভাষা"),
                                subtitle = "${settings.language.displayName} • $themeText",
                                shape = expressiveRowShape(index = 2, count = 5),
                                onClick = { currentTopic = SettingsTopic.APPEARANCE }
                            )
                            HubTopicRow(
                                icon = Icons.Rounded.Storage,
                                tint = Color(0xFFF59E0B),
                                title = bi(isBangla, "Data & Backup", "ডাটা ও ব্যাকআপ"),
                                subtitle = bi(isBangla, "Offline JSON export & restore", "অফলাইন JSON ব্যাকআপ ও রিস্টোর"),
                                shape = expressiveRowShape(index = 3, count = 5),
                                onClick = { currentTopic = SettingsTopic.DATA }
                            )
                            HubTopicRow(
                                icon = Icons.Rounded.Info,
                                tint = Color(0xFFFB7185),
                                title = bi(isBangla, "Help & About", "সহায়তা ও সম্পর্কে"),
                                subtitle = "v${BuildConfig.VERSION_NAME} • FAQ • Telegram • GitHub",
                                shape = expressiveRowShape(index = 4, count = 5),
                                onClick = { currentTopic = SettingsTopic.ABOUT }
                            )
                        }
                    }

                    SettingsTopic.GOAL -> {
                        GlassCard(shape = RoundedCornerShape(20.dp), accentTint = Color(0xFF2DD4BF)) {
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

                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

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
                    }

                    SettingsTopic.LOCK_CONTROLS -> {
                        GlassCard(shape = RoundedCornerShape(20.dp), accentTint = Color(0xFF818CF8)) {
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

                                SettingsSwitchRow(
                                    title = bi(isBangla, "Auto Do Not Disturb", "অটো ডু নট ডিস্টার্ব"),
                                    subtitle = bi(isBangla, "Silence distracting notifications while locked", "লক অবস্থায় নোটিফিকেশন নীরব রাখে"),
                                    checked = settings.autoDndQuickLock,
                                    onCheckedChange = onSetAutoDnd
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                                SettingsSwitchRow(
                                    title = bi(isBangla, "Lock-End Sound", "সেশন শেষে সাউন্ড"),
                                    subtitle = bi(isBangla, "Play a short chime when a focus session finishes", "ফোকাস সেশন শেষে ছোট অ্যালার্ট সাউন্ড বাজাবে"),
                                    checked = settings.lockEndSoundEnabled,
                                    onCheckedChange = onSetLockEndSound
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                                val currentToneUri = remember(settings.lockEndToneUri) {
                                    settings.lockEndToneUri?.takeIf { it.isNotBlank() }?.let {
                                        runCatching { Uri.parse(it) }.getOrNull()
                                    }
                                }
                                val currentToneTitle = remember(currentToneUri, isBangla) {
                                    currentToneUri?.let { uri ->
                                        runCatching { RingtoneManager.getRingtone(context, uri)?.getTitle(context) }
                                            .getOrNull()
                                            ?.takeIf { it.isNotBlank() }
                                    } ?: bi(isBangla, "Default", "ডিফল্ট")
                                }
                                SettingsActionRow(
                                    icon = Icons.Rounded.MusicNote,
                                    title = bi(isBangla, "Completion Tone", "সেশন সমাপ্তি টোন"),
                                    subtitle = currentToneTitle,
                                    trailingText = bi(isBangla, "Choose", "বাছাই"),
                                    onClick = {
                                        val existingUri = currentToneUri
                                            ?: RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION)
                                        val pickerIntent = Intent(RingtoneManager.ACTION_RINGTONE_PICKER).apply {
                                            putExtra(
                                                RingtoneManager.EXTRA_RINGTONE_TYPE,
                                                RingtoneManager.TYPE_NOTIFICATION or RingtoneManager.TYPE_ALARM
                                            )
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_DEFAULT, true)
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_SHOW_SILENT, false)
                                            putExtra(RingtoneManager.EXTRA_RINGTONE_EXISTING_URI, existingUri)
                                            putExtra(
                                                RingtoneManager.EXTRA_RINGTONE_TITLE,
                                                bi(isBangla, "Select Completion Tone", "সেশন সমাপ্তি টোন বাছাই")
                                            )
                                        }
                                        ringtonePickerLauncher.launch(pickerIntent)
                                    }
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                                SettingsSwitchRow(
                                    title = bi(isBangla, "Lock-End Vibration", "সেশন শেষে ভাইব্রেশন"),
                                    subtitle = bi(isBangla, "Vibrate briefly when a focus session finishes", "ফোকাস সেশন শেষে সংক্ষিপ্ত ভাইব্রেশন দেবে"),
                                    checked = settings.lockEndVibrationEnabled,
                                    onCheckedChange = onSetLockEndVibration
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                                SettingsSwitchRow(
                                    title = bi(isBangla, "Uninstall Protection (Device Admin)", "আনইনস্টল প্রোটেকশন (Device Admin)"),
                                    subtitle = bi(
                                        isBangla,
                                        "Prevent uninstalling the app while focus lock is active",
                                        "ফোকাস লক চলাকালীন অ্যাপ আনইনস্টল হওয়া প্রতিরোধ করুন"
                                    ),
                                    checked = isDeviceAdminActive,
                                    onCheckedChange = { enable ->
                                        if (enable) {
                                            FocusDeviceAdminReceiver.requestEnable(context)
                                        } else {
                                            FocusDeviceAdminReceiver.removeActiveAdmin(context)
                                            isDeviceAdminActive = FocusDeviceAdminReceiver.isActive(context)
                                        }
                                    }
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                                SettingsSwitchRow(
                                    title = bi(isBangla, "Anti-Tamper Guard (Accessibility)", "অ্যান্টি-ট্যাম্পার গার্ড (Accessibility)"),
                                    subtitle = bi(
                                        isBangla,
                                        "Block Force Stop & Active Apps while locked (Optional)",
                                        "লক চলাকালীন Force Stop ও Active Apps বন্ধ রাখুন (ঐচ্ছিক)"
                                    ),
                                    checked = isAntiTamperEnabled,
                                    onCheckedChange = { enable ->
                                        if (enable && !FocusAntiTamperService.isEnabled(context)) {
                                            showAntiTamperDisclosure = true
                                        } else {
                                            if (!enable) {
                                                Toast.makeText(
                                                    context,
                                                    bi(
                                                        isBangla,
                                                        "Turn off I Am Focused in Accessibility Settings",
                                                        "Accessibility Settings থেকে এটি বন্ধ করুন"
                                                    ),
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            }
                                            FocusAntiTamperService.openAccessibilitySettings(context)
                                        }
                                    }
                                )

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
                    }

                    SettingsTopic.LOCK_STUDIO -> {
                        LockScreenStudioPreview(
                            preset = settings.lockScreenPreset,
                            examTitle = settings.examTitle,
                            daysLeft = daysLeft,
                            hasCustomWallpaper = settings.hasCustomWallpaper,
                            wallpaperReloadKey = wallpaperReloadKey,
                            wallpaperDimAlpha = dimAlpha,
                            pinnedQuote = pinnedQuoteInput,
                            showLockScreenTodos = settings.showLockScreenTodos,
                            isBangla = isBangla
                        )

                        GlassCard(shape = RoundedCornerShape(20.dp), accentTint = Color(0xFF818CF8)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Text(
                                    text = bi(isBangla, "Lock Screen Style", "লক স্ক্রিন স্টাইল"),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                LockScreenPreset.entries.chunked(2).forEach { rowPresets ->
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        rowPresets.forEach { preset ->
                                            val isSel = settings.lockScreenPreset == preset
                                            val presetIcon = when (preset) {
                                                LockScreenPreset.AMOLED_MINIMAL -> Icons.Rounded.BatterySaver
                                                LockScreenPreset.ASPIRANT_MOTIVATION -> Icons.Rounded.Flag
                                                LockScreenPreset.POMODORO_CYCLE -> Icons.Rounded.Timer
                                                LockScreenPreset.AMBIENT_CLASSIC -> Icons.Rounded.AutoAwesome
                                            }
                                            Surface(
                                                onClick = { onSetLockScreenPreset(preset) },
                                                modifier = Modifier.weight(1f),
                                                shape = RoundedCornerShape(14.dp),
                                                color = if (isSel) {
                                                    MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)
                                                },
                                                border = BorderStroke(
                                                    width = if (isSel) 1.5.dp else 1.dp,
                                                    color = if (isSel) {
                                                        MaterialTheme.colorScheme.primary
                                                    } else {
                                                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                                                    }
                                                )
                                            ) {
                                                Row(
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Icon(
                                                        imageVector = presetIcon,
                                                        contentDescription = null,
                                                        tint = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                        modifier = Modifier.size(18.dp)
                                                    )
                                                    Spacer(Modifier.width(8.dp))
                                                    Column(modifier = Modifier.weight(1f)) {
                                                        Text(
                                                            text = if (isBangla) preset.titleBn else preset.titleEn,
                                                            style = MaterialTheme.typography.labelLarge,
                                                            fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                        Text(
                                                            text = if (isBangla) preset.tagBn else preset.tagEn,
                                                            style = MaterialTheme.typography.labelSmall,
                                                            color = if (isSel) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        GlassCard(shape = RoundedCornerShape(20.dp), accentTint = Color(0xFF2DD4BF)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = bi(isBangla, "Lock Screen Wallpaper", "লক স্ক্রিন ওয়ালপেপার"),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = { wallpaperPickerLauncher.launch("image/*") },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(bi(isBangla, "Choose Photo", "ছবি বাছাই"), maxLines = 1)
                                    }
                                    OutlinedButton(
                                        enabled = settings.hasCustomWallpaper,
                                        onClick = {
                                            runCatching { File(context.filesDir, "lock_wallpaper.jpg").delete() }
                                            wallpaperReloadKey++
                                            onSetCustomWallpaper(false)
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(bi(isBangla, "Reset Default", "ডিফল্ট রিসেট"), maxLines = 1)
                                    }
                                }

                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        Text(
                                            text = bi(isBangla, "Background Dim", "ব্যাকগ্রাউন্ড ডিম"),
                                            style = MaterialTheme.typography.bodyMedium
                                        )
                                        Text(
                                            text = "${(dimAlpha * 100).toInt()}%",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                    Slider(
                                        value = dimAlpha.coerceIn(0.25f, 0.85f),
                                        onValueChange = { dimAlpha = it },
                                        onValueChangeFinished = { onSetWallpaperDimAlpha(dimAlpha) },
                                        valueRange = 0.25f..0.85f
                                    )
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                                Text(
                                    text = bi(isBangla, "Pinned Lock Quote", "লক স্ক্রিনে পিন করা কোট"),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                OutlinedTextField(
                                    value = pinnedQuoteInput,
                                    onValueChange = { if (it.length <= 150) pinnedQuoteInput = it },
                                    placeholder = {
                                        Text(
                                            bi(
                                                isBangla,
                                                "Optional custom quote  for lock screen",
                                                "লক স্ক্রিনের জন্য নিজের কোট (ঐচ্ছিক)"
                                            )
                                        )
                                    },
                                    maxLines = 2,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Button(
                                        onClick = {
                                            onSetCustomPinnedQuote(pinnedQuoteInput)
                                            Toast.makeText(
                                                context,
                                                bi(isBangla, "Pinned quote saved", "কোট সংরক্ষিত হয়েছে"),
                                                Toast.LENGTH_SHORT
                                            ).show()
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(bi(isBangla, "Save", "সেভ"))
                                    }
                                    OutlinedButton(
                                        enabled = pinnedQuoteInput.isNotEmpty() || settings.customPinnedQuote.isNotEmpty(),
                                        onClick = {
                                            pinnedQuoteInput = ""
                                            onSetCustomPinnedQuote("")
                                        },
                                        modifier = Modifier.weight(1f),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Text(bi(isBangla, "Clear", "মুছুন"))
                                    }
                                }

                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                                SettingsSwitchRow(
                                    title = bi(isBangla, "Show To-Do on Lock Screen", "লক স্ক্রিনে টু-ডু দেখান"),
                                    subtitle = bi(isBangla, "Display up to 3 unchecked tasks while locked", "লক থাকা অবস্থায় সর্বোচ্চ ৩টি বাকি কাজ দেখান"),
                                    checked = settings.showLockScreenTodos,
                                    onCheckedChange = onSetShowLockScreenTodos
                                )

                                HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.1f))

                                Text(
                                    text = bi(isBangla, "Lock Screen Timeout", "লক স্ক্রিন অটো অফ টাইমার"),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = bi(
                                        isBangla,
                                        "Turn off screen automatically while locked to save battery",
                                        "ব্যাটারি বাঁচাতে লক অবস্থায় স্বয়ংক্রিয়ভাবে স্ক্রিন বন্ধ হবে"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val presetRow1 = listOf(
                                    0 to bi(isBangla, "Default", "ডিফল্ট"),
                                    30 to bi(isBangla, "30s", "৩০সে"),
                                    60 to bi(isBangla, "1m", "১মি"),
                                    300 to bi(isBangla, "5m", "৫মি")
                                )
                                val presetRow2 = listOf(
                                    600 to bi(isBangla, "10m", "১০মি"),
                                    -1 to bi(isBangla, "Keep On", "স্ক্রিন চালু")
                                )
                                val presetValues = setOf(-1, 0, 30, 60, 300, 600)
                                val isCustomTimeout = settings.lockScreenTimeoutSeconds !in presetValues
                                val customLabel = if (isCustomTimeout) {
                                    "${bi(isBangla, "Custom", "কাস্টম")} (${formatDurationSeconds(settings.lockScreenTimeoutSeconds.toLong(), isBangla)})"
                                } else {
                                    bi(isBangla, "Custom", "কাস্টম")
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    presetRow1.forEach { (sec, label) ->
                                        val isSel = settings.lockScreenTimeoutSeconds == sec
                                        FilterChip(
                                            selected = isSel,
                                            onClick = { onSetLockScreenTimeout(sec) },
                                            colors = appFilterChipColors(),
                                            border = appFilterChipBorder(selected = isSel),
                                            modifier = Modifier.weight(1f),
                                            label = {
                                                Text(
                                                    text = label,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Clip
                                                )
                                            }
                                        )
                                    }
                                }

                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    presetRow2.forEach { (sec, label) ->
                                        val isSel = settings.lockScreenTimeoutSeconds == sec
                                        FilterChip(
                                            selected = isSel,
                                            onClick = { onSetLockScreenTimeout(sec) },
                                            colors = appFilterChipColors(),
                                            border = appFilterChipBorder(selected = isSel),
                                            modifier = Modifier.weight(1f),
                                            label = {
                                                Text(
                                                    text = label,
                                                    maxLines = 1,
                                                    softWrap = false,
                                                    overflow = TextOverflow.Clip
                                                )
                                            }
                                        )
                                    }
                                    FilterChip(
                                        selected = isCustomTimeout,
                                        onClick = { showCustomTimeoutDialog = true },
                                        colors = appFilterChipColors(),
                                        border = appFilterChipBorder(selected = isCustomTimeout),
                                        modifier = Modifier.weight(1.3f),
                                        label = {
                                            Text(
                                                text = customLabel,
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

                    SettingsTopic.APPEARANCE -> {
                        GlassCard(shape = RoundedCornerShape(20.dp), accentTint = Color(0xFF38BDF8)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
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
                    }

                    SettingsTopic.DATA -> {
                        GlassCard(shape = RoundedCornerShape(20.dp), accentTint = Color(0xFFF59E0B)) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Text(
                                    text = bi(isBangla, "Offline JSON Backup", "অফলাইন JSON ব্যাকআপ"),
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = bi(
                                        isBangla,
                                        "Export or restore your subjects, study schedules, calendar routines, goals, and session history locally.",
                                        "আপনার বিষয়, পড়ার রুটিন ও ক্যালেন্ডার শিডিউল, লক্ষ্য ও পড়ার ইতিহাস স্থানীয়ভাবে সংরক্ষণ বা পুনরুদ্ধার করুন।"
                                    ),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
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
                            }
                        }

                        // Visually separated Danger Zone card
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.45f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.45f)),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = bi(isBangla, "Danger Zone", "সতর্কতা অঞ্চল"),
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.error,
                                    fontWeight = FontWeight.Bold
                                )
                                SettingsActionRow(
                                    icon = Icons.Rounded.DeleteForever,
                                    title = bi(isBangla, "Reset Study Statistics", "পড়ার পরিসংখ্যান মুছুন"),
                                    subtitle = bi(isBangla, "Clears session logs & streak (keeps schedules)", "সেশন ও স্ট্রিক মুছে ফেলবে (রুটিন থাকবে)"),
                                    trailingText = bi(isBangla, "Reset", "রিসেট"),
                                    onClick = { showResetConfirm = true }
                                )
                            }
                        }
                    }

                    SettingsTopic.ABOUT -> {
                        GlassCard(shape = RoundedCornerShape(20.dp), accentTint = Color(0xFFFB7185)) {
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
                                    icon = Icons.Rounded.AutoAwesome,
                                    title = bi(isBangla, "What's New", "নতুন আপডেট"),
                                    subtitle = bi(isBangla, "See what's new in v1.0.7", "v1.0.7-এর নতুন ফিচারগুলো দেখুন"),
                                    trailingText = bi(isBangla, "View", "দেখুন"),
                                    onClick = { showWhatsNewDialog = true }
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
                    }
                }

                Spacer(Modifier.height(24.dp))
            }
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

    if (showWhatsNewDialog) {
        WhatsNewDialog(
            onDismiss = { showWhatsNewDialog = false }
        )
    }

    if (showAntiTamperDisclosure) {
        AntiTamperDisclosureDialog(
            isBangla = isBangla,
            onOpenAppInfo = {
                showAntiTamperDisclosure = false
                FocusAntiTamperService.openAppInfoSettings(context)
            },
            onContinue = {
                showAntiTamperDisclosure = false
                FocusAntiTamperService.openAccessibilitySettings(context)
            },
            onDismiss = { showAntiTamperDisclosure = false }
        )
    }

    if (showCustomTimeoutDialog) {
        var useMinutes by remember {
            mutableStateOf(settings.lockScreenTimeoutSeconds <= 0 || settings.lockScreenTimeoutSeconds >= 60)
        }
        var inputText by remember {
            val initVal = when {
                settings.lockScreenTimeoutSeconds <= 0 -> "3"
                useMinutes -> (settings.lockScreenTimeoutSeconds / 60).coerceAtLeast(1).toString()
                else -> settings.lockScreenTimeoutSeconds.toString()
            }
            mutableStateOf(initVal)
        }
        AlertDialog(
            onDismissRequest = { showCustomTimeoutDialog = false },
            title = { Text(bi(isBangla, "Custom Screen Timeout", "কাস্টম স্ক্রিন টাইমার")) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = bi(
                            isBangla,
                            "Set how long the lock screen stays lit before dimming (5s to 2h).",
                            "ডিম হওয়ার আগে লক স্ক্রিন কতক্ষণ চালু থাকবে তা লিখুন (৫সে – ২ঘ)।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = inputText,
                        onValueChange = { value -> inputText = value.filter { it.isDigit() }.take(4) },
                        label = {
                            Text(
                                if (useMinutes) bi(isBangla, "Minutes", "মিনিট")
                                else bi(isBangla, "Seconds", "সেকেন্ড")
                            )
                        },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = useMinutes,
                            onClick = { useMinutes = true },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(selected = useMinutes),
                            modifier = Modifier.weight(1f),
                            label = { Text(bi(isBangla, "Minutes", "মিনিট")) }
                        )
                        FilterChip(
                            selected = !useMinutes,
                            onClick = { useMinutes = false },
                            colors = appFilterChipColors(),
                            border = appFilterChipBorder(selected = !useMinutes),
                            modifier = Modifier.weight(1f),
                            label = { Text(bi(isBangla, "Seconds", "সেকেন্ড")) }
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val raw = inputText.toIntOrNull() ?: 1
                        val totalSec = (if (useMinutes) raw * 60 else raw).coerceIn(5, 7200)
                        onSetLockScreenTimeout(totalSec)
                        showCustomTimeoutDialog = false
                    }
                ) {
                    Text(bi(isBangla, "Save", "সেভ"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showCustomTimeoutDialog = false }) {
                    Text(bi(isBangla, "Cancel", "বাতিল"))
                }
            }
        )
    }
}

private fun expressiveRowShape(index: Int, count: Int): Shape {
    val top = if (index == 0) 20.dp else 6.dp
    val bottom = if (index == count - 1) 20.dp else 6.dp
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom
    )
}

@Composable
private fun HubTopicRow(
    icon: ImageVector,
    tint: Color,
    title: String,
    subtitle: String,
    shape: Shape,
    onClick: () -> Unit
) {
    GlassCard(
        onClick = onClick,
        shape = shape,
        accentTint = tint
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(tint.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(20.dp)
                )
            }
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LockScreenStudioPreview(
    preset: LockScreenPreset,
    examTitle: String,
    daysLeft: Long,
    hasCustomWallpaper: Boolean,
    wallpaperReloadKey: Int,
    wallpaperDimAlpha: Float,
    pinnedQuote: String,
    showLockScreenTodos: Boolean,
    isBangla: Boolean
) {
    val context = LocalContext.current
    var previewBitmap by remember { mutableStateOf<ImageBitmap?>(null) }

    LaunchedEffect(hasCustomWallpaper, wallpaperReloadKey, preset) {
        previewBitmap = if (hasCustomWallpaper && preset != LockScreenPreset.AMOLED_MINIMAL) {
            withContext(Dispatchers.IO) {
                val file = File(context.filesDir, "lock_wallpaper.jpg")
                if (file.exists()) {
                    runCatching {
                        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
                    }.getOrNull()
                } else null
            }
        } else {
            null
        }
    }

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = if (preset == LockScreenPreset.AMOLED_MINIMAL) Color.Black else Color(0xFF0A0D10),
        border = BorderStroke(1.dp, Color(0x38FFFFFF)),
        modifier = Modifier
            .fillMaxWidth()
            .height(210.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            if (preset != LockScreenPreset.AMOLED_MINIMAL) {
                val bmp = previewBitmap
                if (bmp != null) {
                    Image(
                        bitmap = bmp,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize()
                    )
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = wallpaperDimAlpha.coerceIn(0.25f, 0.85f)))
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    listOf(Color(0xFF0A0D10), Color(0xFF0F1B26), Color(0xFF0A0D10))
                                )
                            )
                    )
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                val topBadgeText = when (preset) {
                    LockScreenPreset.AMOLED_MINIMAL -> bi(isBangla, "Minimal AMOLED • Battery Saver", "মিনিমাল AMOLED • ব্যাটারি সেভার")
                    LockScreenPreset.ASPIRANT_MOTIVATION -> "${examTitle.ifBlank { "Exam" }} • ${daysLeft}d left"
                    LockScreenPreset.POMODORO_CYCLE -> bi(isBangla, "Focus Session 1 of 4", "ফোকাস সেশন ১/৪")
                    LockScreenPreset.AMBIENT_CLASSIC -> bi(isBangla, "General Study", "সাধারণ পড়াশোনা")
                }
                Surface(
                    shape = RoundedCornerShape(50),
                    color = if (preset == LockScreenPreset.AMOLED_MINIMAL) Color(0x14FFFFFF) else Color(0x332DD4BF),
                    border = BorderStroke(
                        1.dp,
                        if (preset == LockScreenPreset.AMOLED_MINIMAL) Color(0x28FFFFFF) else Color(0x552DD4BF)
                    )
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Lock,
                            contentDescription = null,
                            tint = if (preset == LockScreenPreset.AMOLED_MINIMAL) Color(0xFF94A3B8) else Color(0xFF99F6E4),
                            modifier = Modifier.size(12.dp)
                        )
                        Spacer(Modifier.width(5.dp))
                        Text(
                            text = topBadgeText,
                            color = Color.White,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = if (preset == LockScreenPreset.AMOLED_MINIMAL) "00:45:00" else "25:00",
                        color = Color.White,
                        fontSize = if (preset == LockScreenPreset.AMOLED_MINIMAL) 38.sp else 34.sp,
                        fontWeight = if (preset == LockScreenPreset.AMOLED_MINIMAL) FontWeight.ExtraLight else FontWeight.Bold
                    )
                    if (preset == LockScreenPreset.AMOLED_MINIMAL) {
                        Text(
                            text = bi(isBangla, "Unlocks 05:30 PM", "আনলক ০৫:৩০ PM"),
                            color = Color(0xFF64748B),
                            fontSize = 10.sp
                        )
                    } else if (preset == LockScreenPreset.POMODORO_CYCLE) {
                        Text(
                            text = bi(isBangla, "Next phase: Short Break in 25m", "পরবর্তী: ২৫মি পর বিরতি"),
                            color = Color(0xFF5EEAD4),
                            fontSize = 10.sp
                        )
                    }
                }

                Text(
                    text = pinnedQuote.ifBlank {
                        bi(
                            isBangla,
                            "\"One focused hour changes your entire day.\"",
                            "\"একটি মনোযোগী ঘণ্টাই বদলে দিতে পারে আজকের দিন।\""
                        )
                    },
                    color = if (preset == LockScreenPreset.AMOLED_MINIMAL) Color(0xFF64748B) else Color(0xFFE2E8F0),
                    fontSize = 11.sp,
                    fontStyle = FontStyle.Italic,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )

                if (showLockScreenTodos && preset != LockScreenPreset.AMOLED_MINIMAL && preset != LockScreenPreset.POMODORO_CYCLE) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = Color.Black.copy(alpha = 0.45f),
                        border = BorderStroke(1.dp, Color(0x28FFFFFF)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            listOf(
                                bi(isBangla, "Revise Chapter 4", "অধ্যায় ৪ রিভিশন"),
                                bi(isBangla, "Solve 20 MCQs", "২০টি MCQ সমাধান")
                            ).forEach { sample ->
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(
                                        imageVector = Icons.Rounded.RadioButtonUnchecked,
                                        contentDescription = null,
                                        tint = Color(0xFF5EEAD4),
                                        modifier = Modifier.size(11.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = sample,
                                        color = Color.White,
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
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

@Composable
private fun SettingsSwitchRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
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

private fun saveDownscaledWallpaper(context: Context, uri: Uri): Boolean {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, bounds)
        }
        val origW = bounds.outWidth
        val origH = bounds.outHeight
        if (origW <= 0 || origH <= 0) return false

        var sampleSize = 1
        while ((origW / sampleSize) > 2880 || (origH / sampleSize) > 2880) {
            sampleSize *= 2
        }
        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
        val decoded = context.contentResolver.openInputStream(uri)?.use { input ->
            BitmapFactory.decodeStream(input, null, decodeOpts)
        } ?: return false

        val longest = max(decoded.width, decoded.height)
        val finalBmp = if (longest > 1440) {
            val scale = 1440f / longest.toFloat()
            val targetW = (decoded.width * scale).roundToInt().coerceAtLeast(1)
            val targetH = (decoded.height * scale).roundToInt().coerceAtLeast(1)
            Bitmap.createScaledBitmap(decoded, targetW, targetH, true).also {
                if (it !== decoded) decoded.recycle()
            }
        } else {
            decoded
        }

        val outFile = File(context.filesDir, "lock_wallpaper.jpg")
        FileOutputStream(outFile).use { fos ->
            finalBmp.compress(Bitmap.CompressFormat.JPEG, 88, fos)
        }
        finalBmp.recycle()
        true
    }.getOrDefault(false)
}

private fun openExternalUrl(context: Context, url: String, errorMessage: String) {
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse(url))
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }.onFailure {
        Toast.makeText(context, errorMessage, Toast.LENGTH_SHORT).show()
    }
}
