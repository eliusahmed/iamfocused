package com.iamfocused.app.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.GppGood
import androidx.compose.material.icons.rounded.Security
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iamfocused.app.ui.components.GlassCard
import com.iamfocused.app.ui.components.bi
import com.iamfocused.app.util.OemBatteryHelper
import com.iamfocused.app.util.PermissionHelper

private data class GuideItem(
    val titleEn: String,
    val titleBn: String,
    val bodyEn: String,
    val bodyBn: String,
    val actionLabelEn: String? = null,
    val actionLabelBn: String? = null,
    val onAction: (() -> Unit)? = null
)

@Composable
fun FaqAndGuideSheet(
    isBangla: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val oemGuide = remember { OemBatteryHelper.getDeviceGuide() }
    var expandedIndex by remember { mutableIntStateOf(0) }

    val permissionItems = remember(context, oemGuide) {
        listOf(
            GuideItem(
                titleEn = "1. Display Over Other Apps (Required)",
                titleBn = "১. অন্য অ্যাপের ওপর দেখানো (আবশ্যক)",
                bodyEn = "Why: Displays the lock screen shield immediately if you open distracting apps or Recents.\n\nHow: Settings → Apps → Special app access → Display over other apps → I Am Focused → Allow.",
                bodyBn = "কেন প্রয়োজন: অন্য অ্যাপ বা রিসেন্টস খুললে সাথে সাথে লক স্ক্রিন দেখানোর জন্য।\n\nকীভাবে চালু করবেন: Settings → Apps → Special app access → Display over other apps → I Am Focused → Allow।",
                actionLabelEn = "Open Overlay Settings",
                actionLabelBn = "Overlay সেটিংস খুলুন",
                onAction = { PermissionHelper.openOverlaySettings(context) }
            ),
            GuideItem(
                titleEn = "2. Usage Access (Required)",
                titleBn = "২. ইউসেজ অ্যাক্সেস (আবশ্যক)",
                bodyEn = "Why: Checks which app is currently open during a lock session and immediately re-locks when you exit an Allowed Study App. Data stays 100% offline.\n\nHow: Settings → Apps → Special app access → Usage access → I Am Focused → Permit usage access.",
                bodyBn = "কেন প্রয়োজন: লক চলাকালীন কোন অ্যাপ খোলা আছে তা শনাক্ত করতে এবং অনুমোদিত পড়ার অ্যাপ থেকে বের হলেই ফোন পুনরায় লক করতে। ডাটা ১০০% অফলাইন।\n\nকীভাবে চালু করবেন: Settings → Special app access → Usage access → I Am Focused → Allow।",
                actionLabelEn = "Open Usage Access",
                actionLabelBn = "Usage Access খুলুন",
                onAction = { PermissionHelper.openUsageStatsSettings(context) }
            ),
            GuideItem(
                titleEn = "3. Exact Alarms & Watchdog (Required)",
                titleBn = "৩. অ্যালার্ম ও ওয়াচডগ (আবশ্যক)",
                bodyEn = "Why: Starts scheduled BCS study slots on time and powers the watchdog that restores your lock after reboots or Quick Settings stops.\n\nHow: App Info → Alarms & reminders → Allow setting alarms and reminders.",
                bodyBn = "কেন প্রয়োজন: নির্ধারিত পড়ার স্লট ঠিক সময়ে শুরু করতে এবং রিবুট বা কুইক সেটিংস থেকে বন্ধ করলেও লক ফিরিয়ে আনতে।\n\nকীভাবে চালু করবেন: App Info → Alarms & reminders → Allow।",
                actionLabelEn = "Open Exact Alarm Settings",
                actionLabelBn = "অ্যালার্ম সেটিংস খুলুন",
                onAction = { PermissionHelper.openExactAlarmSettings(context) }
            ),
            GuideItem(
                titleEn = "4. Do Not Disturb Access (Recommended)",
                titleBn = "৪. ডু নট ডিস্টার্ব অনুমতি (ঐচ্ছিক)",
                bodyEn = "Why: Automatically silences distracting social notifications during focus locks and restores your previous sound profile on unlock.",
                bodyBn = "কেন প্রয়োজন: পড়ার সময় অপ্রয়োজনীয় নোটিফিকেশন নীরব রাখে এবং আনলক হলে আগের সাউন্ড মোড ফিরিয়ে আনে।",
                actionLabelEn = "Open DND Settings",
                actionLabelBn = "DND সেটিংস খুলুন",
                onAction = { PermissionHelper.openDndSettings(context) }
            ),
            GuideItem(
                titleEn = "5. Battery Unrestricted (${oemGuide.manufacturerLabel})",
                titleBn = "৫. ব্যাটারি সেটিংস (${oemGuide.manufacturerLabel})",
                bodyEn = "Why: Prevents Android OEM memory cleaners from killing scheduled locks.\n\nHow: ${oemGuide.stepsEn}",
                bodyBn = "কেন প্রয়োজন: ব্যাকগ্রাউন্ডে রুটিন লক যেন বন্ধ না হয়।\n\nকীভাবে করবেন: ${oemGuide.stepsBn}",
                actionLabelEn = "Open App Info & Battery",
                actionLabelBn = "App Info ও ব্যাটারি খুলুন",
                onAction = { PermissionHelper.openAppDetailsSettings(context) }
            )
        )
    }

    val faqItems = remember {
        listOf(
            GuideItem(
                titleEn = "Q: Can I receive calls or make emergency calls while locked?",
                titleBn = "প্রশ্ন: ফোন লক থাকলে কি কল রিসিভ বা জরুরি কল করা যাবে?",
                bodyEn = "Yes. Incoming calls always ring normally. Tapping 'Call' on the lock screen opens 999, 112, or a number keypad with a 20-second Dialer grace window (while keeping Settings blocked).",
                bodyBn = "হ্যাঁ। ইনকামিং কল স্বাভাবিকভাবেই আসবে। লক স্ক্রিনের 'কল' বোতামে চাপলে ৯৯৯, ১১২ বা নম্বর ডায়াল করার সুযোগ পাবেন (২০ সেকেন্ড ডায়ালার গ্রেসসহ)।"
            ),
            GuideItem(
                titleEn = "Q: How does Allowed Study Apps mode work?",
                titleBn = "প্রশ্ন: অনুমোদিত পড়ার অ্যাপ মোড কীভাবে কাজ করে?",
                bodyEn = "Choose PDF readers or dictionaries in 'Allowed Study Apps'. During a lock, tap those apps at the bottom of the lock screen to study. The moment you press Home, Back out, or switch to any other app, your phone locks again.",
                bodyBn = "'অনুমোদিত পড়ার অ্যাপ' থেকে পিডিএফ বা ডিকশনারি বেছে নিন। লক স্ক্রিন থেকে অ্যাপগুলো খুলে পড়তে পারবেন; অ্যাপ থেকে বের হলেই ফোন আবার লক হয়ে যাবে।"
            ),
            GuideItem(
                titleEn = "Q: What if I start a lock by mistake?",
                titleBn = "প্রশ্ন: ভুল করে লক শুরু করে ফেললে কী করব?",
                bodyEn = "Every lock has a 5-second countdown before starting, PLUS a 30-second Mistake-Undo grace link at the bottom of the lock screen. Lockdown mode is also capped at 12 hours for safety.",
                bodyBn = "লক শুরু হওয়ার আগে ৫ সেকেন্ডের কাউন্টডাউন আছে, এবং লক শুরু হওয়ার প্রথম ৩০ সেকেন্ডের মধ্যে 'ভুলে শুরু? বাতিল করুন' লিংকে চাপলে সাথে সাথে বাতিল করা যাবে। নিরাপত্তার জন্য লকডাউন সর্বোচ্চ ১২ ঘণ্টা।"
            ),
            GuideItem(
                titleEn = "Q: Does the lock survive phone reboot or clearing Recents?",
                titleBn = "প্রশ্ন: ফোন রিবুট বা রিসেন্টস ক্লিয়ার করলে কি লক ভেঙে যাবে?",
                bodyEn = "No. Active locks are stored in Direct-Boot storage and guarded by exact AlarmManager + JobScheduler watchdogs that restore the lock after reboots or background stops.",
                bodyBn = "না। লক তথ্য Direct-Boot স্টোরেজে সংরক্ষিত থাকে এবং AlarmManager ও JobScheduler ওয়াচডগ রিবুটের পরও লক ফিরিয়ে আনে।"
            ),
            GuideItem(
                titleEn = "Q: Is any personal data or app list uploaded?",
                titleBn = "প্রশ্ন: আমার কোনো ব্যক্তিগত ডাটা বা অ্যাপ তালিকা কি সার্ভারে যায়?",
                bodyEn = "Never. I Am Focused runs 100% offline. You can export or restore your own JSON backup anytime in Settings.",
                bodyBn = "না। আই অ্যাম ফোকাসড ১০০% অফলাইনে কাজ করে। সেটিংস থেকে যেকোনো সময় JSON ব্যাকআপ নিতে পারবেন।"
            ),
            GuideItem(
                titleEn = "Q: Samsung phones blocking APK install or Restricted Settings?",
                titleBn = "প্রশ্ন: Samsung ফোনে APK ইনস্টল বা অনুমতি ব্লক দেখালে কী করব?",
                bodyEn = "If sideloading is blocked, temporarily disable Settings → Security and privacy → Auto Blocker. If Overlay or Usage Access is grayed out, open App Info → top-right ⋮ → 'Allow restricted settings'.",
                bodyBn = "APK ইনস্টল আটকে দিলে Settings → Security and privacy → Auto Blocker সাময়িকভাবে বন্ধ করুন। আর অনুমতি ধূসর দেখালে App Info → উপরে ⋮ মেনু → 'Allow restricted settings' চালু করুন।"
            ),
            GuideItem(
                titleEn = "Q: Honor (MagicOS) & Huawei background lock stops?",
                titleBn = "প্রশ্ন: Honor (MagicOS) বা Huawei ফোনে ব্যাকগ্রাউন্ড লক বন্ধ হয়ে গেলে?",
                bodyEn = "Open Settings → Battery → App launch → I Am Focused → switch off automatic and choose 'Manage manually', then enable Auto-launch, Secondary launch, and Run in background.",
                bodyBn = "Settings → Battery → App launch → I Am Focused → স্বয়ংক্রিয় বন্ধ করে 'Manage manually' দিন এবং Auto-launch, Secondary launch ও Run in background চালু করুন।"
            ),
            GuideItem(
                titleEn = "Q: Xiaomi / Redmi / Poco / Realme / Oppo kills long locks?",
                titleBn = "প্রশ্ন: Xiaomi / Redmi / Poco / Realme / Oppo-তে দীর্ঘ লক থেমে যায় কেন?",
                bodyEn = "Enable Autostart / Auto-launch, set Battery Saver to 'No restrictions', and lock I Am Focused in the Recents screen so the system memory cleaner never closes it.",
                bodyBn = "App Info থেকে Autostart / Auto-launch চালু করুন, Battery Saver-এ 'No restrictions' দিন এবং Recents স্ক্রিনে অ্যাপটি লক করে রাখুন।"
            ),
            GuideItem(
                titleEn = "Q: Getting 'App not installed' or update conflict?",
                titleBn = "প্রশ্ন: 'App not installed' বা আপডেট এরর দেখালে কী করব?",
                bodyEn = "If updating from an older test build with a different signing key, go to Settings → Data & Backup → Export first, uninstall the old build, install the new APK, and tap Restore.",
                bodyBn = "পুরনো টেস্ট বিল্ড থেকে সিগনেচার অমিল হলে আগে Settings → ডাটা ও ব্যাকআপ → Export করুন, পুরনো অ্যাপ আনইনস্টল করে নতুন APK ইনস্টল করুন এবং Restore চাপুন।"
            )
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.HelpOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = bi(isBangla, "FAQ & Permission Guide", "প্রশ্নোত্তর ও অনুমতি গাইড"),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.Bold
                )
            }

            // Highlighted Android 13-16 "Allow Restricted Settings" Fix
            GlassCard(
                shape = RoundedCornerShape(16.dp),
                accentTint = Color(0xFFF59E0B),
                highlighted = true
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Icons.Rounded.GppGood,
                            contentDescription = null,
                            tint = Color(0xFFF59E0B)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = bi(
                                isBangla,
                                "Fix 'Restricted Setting' (Android 13–16)",
                                "'Restricted Setting' সমস্যার সমাধান (Android 13–16)"
                            ),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Text(
                        text = bi(
                            isBangla,
                            "If Usage Access or Overlay is grayed out with \"Restricted setting\" (common when installed from an APK):\n" +
                                "1. Tap 'Open App Info' below.\n" +
                                "2. Tap the ⋮ (3-dot menu) at top-right of App Info (or scroll down on some phones).\n" +
                                "3. Tap 'Allow restricted settings' and verify with PIN/fingerprint.\n" +
                                "4. Return to Permissions and enable Display Over Other Apps & Usage Access.",
                            "APK থেকে ইনস্টল করলে Android-এ অনেক সময় Usage Access বা Overlay অপশন বন্ধ ('Restricted setting') দেখায়:\n" +
                                "১. নিচের 'App Info খুলুন' বোতামে চাপুন।\n" +
                                "২. উপরে ডানদিকের ⋮ (৩-ডট মেনু) চাপুন (অথবা নিচে স্ক্রল করুন)।\n" +
                                "৩. 'Allow restricted settings' নির্বাচন করে পিন/ফিঙ্গারপ্রিন্ট দিন।\n" +
                                "৪. এরপর পুনরায় Permissions থেকে অনুমতিগুলো অন করুন।"
                        ),
                        style = MaterialTheme.typography.bodySmall
                    )
                    OutlinedButton(
                        onClick = { PermissionHelper.openAppDetailsSettings(context) },
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(bi(isBangla, "Open App Info", "App Info খুলুন"))
                    }
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Rounded.Security,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
                Spacer(Modifier.width(8.dp))
                Text(
                    text = bi(isBangla, "How to Enable Permissions & Why", "কোন অনুমতি কেন দরকার ও কীভাবে দেবেন"),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            permissionItems.forEachIndexed { idx, item ->
                ExpandableGuideCard(
                    item = item,
                    isBangla = isBangla,
                    expanded = expandedIndex == idx,
                    accentTint = Color(0xFF2DD4BF),
                    onToggle = { expandedIndex = if (expandedIndex == idx) -1 else idx }
                )
            }

            Spacer(Modifier.height(4.dp))
            Text(
                text = bi(isBangla, "Frequently Asked Questions", "সাধারণ প্রশ্নোত্তর (FAQ)"),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )

            faqItems.forEachIndexed { offset, item ->
                val idx = 100 + offset
                ExpandableGuideCard(
                    item = item,
                    isBangla = isBangla,
                    expanded = expandedIndex == idx,
                    accentTint = Color(0xFF818CF8),
                    onToggle = { expandedIndex = if (expandedIndex == idx) -1 else idx }
                )
            }

            Button(
                onClick = onDismiss,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp, bottom = 18.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(bi(isBangla, "Got It", "বুঝেছি"))
            }
        }
    }
}

@Composable
private fun ExpandableGuideCard(
    item: GuideItem,
    isBangla: Boolean,
    expanded: Boolean,
    accentTint: Color,
    onToggle: () -> Unit
) {
    GlassCard(
        onClick = onToggle,
        shape = RoundedCornerShape(14.dp),
        accentTint = accentTint,
        highlighted = expanded
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isBangla) item.titleBn else item.titleEn,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Icon(
                    imageVector = if (expanded) Icons.Rounded.ExpandLess else Icons.Rounded.ExpandMore,
                    contentDescription = null
                )
            }
            AnimatedVisibility(visible = expanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    Text(
                        text = if (isBangla) item.bodyBn else item.bodyEn,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (item.onAction != null && item.actionLabelEn != null) {
                        Spacer(Modifier.height(6.dp))
                        TextButton(onClick = item.onAction) {
                            Text(
                                text = if (isBangla) (item.actionLabelBn ?: item.actionLabelEn) else item.actionLabelEn,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }
        }
    }
}

