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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.SelectableDates
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.iamfocused.app.service.FocusAntiTamperService
import com.iamfocused.app.service.FocusDeviceAdminReceiver
import com.iamfocused.app.util.OemBatteryHelper
import com.iamfocused.app.util.PermissionHelper
import com.iamfocused.app.util.PermissionStatus
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneOffset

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
    val lifecycleOwner = LocalLifecycleOwner.current
    val notifLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { onRefresh() }

    var isDeviceAdminActive by remember {
        mutableStateOf(FocusDeviceAdminReceiver.isActive(context))
    }
    var isAntiTamperEnabled by remember {
        mutableStateOf(FocusAntiTamperService.isEnabled(context))
    }
    var showAntiTamperDisclosure by remember { mutableStateOf(false) }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                isDeviceAdminActive = FocusDeviceAdminReceiver.isActive(context)
                isAntiTamperEnabled = FocusAntiTamperService.isEnabled(context)
                onRefresh()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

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

            PermissionRow(
                title = bi(isBangla, "Unrestricted Battery (MIUI / Realme / OEM)", "ব্যাটারি আনরেস্ট্রিক্টেড (MIUI / Realme)"),
                subtitle = bi(
                    isBangla,
                    "Prevents Xiaomi/Realme/Vivo from killing long 3–4h focus locks. Also enable Autostart in App Info.",
                    "দীর্ঘ ফোকাস লক যাতে বন্ধ না হয় সেজন্য ব্যাটারি 'No restrictions' ও 'Autostart' চালু রাখুন।"
                ),
                granted = status.hasBatteryUnrestricted,
                isBangla = isBangla,
                onGrant = { PermissionHelper.openAppDetailsSettings(context) }
            )

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isDeviceAdminActive) {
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
                        imageVector = if (isDeviceAdminActive) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isDeviceAdminActive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bi(isBangla, "Uninstall Protection (Device Admin)", "আনইনস্টল প্রোটেকশন (Device Admin)"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = bi(
                                isBangla,
                                "Prevent uninstalling the app while focus lock is active",
                                "ফোকাস লক চলাকালীন অ্যাপ আনইনস্টল হওয়া প্রতিরোধ করুন"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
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
                }
            }

            Card(
                shape = RoundedCornerShape(14.dp),
                colors = CardDefaults.cardColors(
                    containerColor = if (isAntiTamperEnabled) {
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
                        imageVector = if (isAntiTamperEnabled) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
                        contentDescription = null,
                        tint = if (isAntiTamperEnabled) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = bi(isBangla, "Anti-Tamper Guard (Accessibility)", "অ্যান্টি-ট্যাম্পার গার্ড (Accessibility)"),
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = bi(
                                isBangla,
                                "Block Force Stop & Active Apps while locked (Optional)",
                                "লক চলাকালীন Force Stop ও Active Apps বন্ধ রাখুন (ঐচ্ছিক)"
                            ),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Switch(
                        checked = isAntiTamperEnabled,
                        onCheckedChange = { enable ->
                            if (enable && !FocusAntiTamperService.isEnabled(context)) {
                                showAntiTamperDisclosure = true
                            } else {
                                FocusAntiTamperService.openAccessibilitySettings(context)
                            }
                        }
                    )
                }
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
}

@Composable
fun AntiTamperDisclosureDialog(
    isBangla: Boolean,
    onOpenAppInfo: () -> Unit,
    onContinue: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = bi(isBangla, "Anti-Tamper Guard (Optional)", "অ্যান্টি-ট্যাম্পার গার্ড (ঐচ্ছিক)"),
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = bi(
                        isBangla,
                        "• Why it's needed: Activates ONLY during an active focus lock to block App Info (Force Stop), Active Apps, and Device Admin deactivation.",
                        "• কেন প্রয়োজন: শুধুমাত্র ফোকাস লক চলাকালীন App Info (Force Stop), Active Apps ও Device Admin বন্ধ করা প্রতিরোধ করতে কাজ করে।"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Text(
                    text = bi(
                        isBangla,
                        "• Privacy guarantee: Runs 100% offline. Never reads passwords, messages, or personal apps.",
                        "• প্রাইভেসি গ্যারান্টি: ১০০% অফলাইন। কখনোই পাসওয়ার্ড, মেসেজ বা ব্যক্তিগত অ্যাপ পড়ে না।"
                    ),
                    style = MaterialTheme.typography.bodySmall
                )
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Column(
                        modifier = Modifier.padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = bi(isBangla, "Android 13–16 Restricted Settings Note", "Android 13–16 Restricted Settings নোট"),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            text = bi(
                                isBangla,
                                "If Android blocks the toggle as a 'Restricted setting', tap Open App Info → ⋮ (top-right) → Allow restricted settings, then return here.",
                                "অ্যান্ড্রয়েড যদি 'Restricted setting' দেখিয়ে ব্লক করে, তবে Open App Info → উপরে ডানদিকে ⋮ → Allow restricted settings চালু করে ফিরে আসুন।"
                            ),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = onOpenAppInfo,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(bi(isBangla, "Open App Info", "App Info খুলুন"))
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(onClick = onContinue) {
                Text(bi(isBangla, "Continue to Accessibility", "Accessibility খুলুন"))
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text(bi(isBangla, "Cancel", "বাতিল"))
            }
        }
    )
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

