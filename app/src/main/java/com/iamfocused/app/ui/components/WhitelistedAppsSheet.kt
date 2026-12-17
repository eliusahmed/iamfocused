package com.iamfocused.app.ui.components

import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import com.iamfocused.app.domain.model.InstalledAppInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private val DISALLOWED_WHITELIST_PACKAGES = setOf(
    "com.android.settings",
    "com.android.packageinstaller",
    "com.google.android.packageinstaller",
    "com.android.vending",
    "com.android.systemui",
    "com.miui.securitycenter",
    "com.samsung.android.lool",
    "com.coloros.safecenter",
    "com.oplus.safecenter",
    "com.iqoo.secure"
)

private val STUDY_APP_KEYWORDS = listOf(
    "pdf",
    "adobe",
    "reader",
    "docs",
    "drive",
    "sheets",
    "slides",
    "office",
    "wps",
    "word",
    "notes",
    "keep",
    "notion",
    "onenote",
    "obsidian",
    "evernote",
    "anki",
    "quiz",
    "mcq",
    "bcs",
    "study",
    "dictionary",
    "translate",
    "chatgpt",
    "openai",
    "gemini",
    "claude",
    "perplexity",
    "camscanner",
    "scanner",
    "kindle",
    "classroom",
    "coursera",
    "udemy",
    "khan",
    "calculator",
    "contacts"
)

private enum class WhitelistFilterTab {
    ALL,
    SUGGESTED,
    SELECTED
}

@Composable
fun WhitelistedAppsSheet(
    selectedPackages: Set<String>,
    isBangla: Boolean,
    onSave: (Set<String>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var allApps by remember { mutableStateOf<List<InstalledAppInfo>>(emptyList()) }
    var isLoading by remember { mutableStateOf(true) }
    var searchQuery by remember { mutableStateOf("") }
    var activeTab by remember { mutableStateOf(WhitelistFilterTab.ALL) }
    var draftSelected by remember(selectedPackages) { mutableStateOf(selectedPackages) }

    LaunchedEffect(Unit) {
        isLoading = true
        allApps = withContext(Dispatchers.IO) {
            loadLaunchableStudyApps(context.packageManager, context.packageName)
        }
        isLoading = false
    }

    val suggestedSet = remember(allApps) {
        allApps
            .filter { app -> isSuggestedStudyApp(app) }
            .map { it.packageName }
            .toSet()
    }

    val selectedAppInfos = remember(allApps, draftSelected) {
        allApps.filter { draftSelected.contains(it.packageName) }
    }

    val filtered = remember(allApps, searchQuery, activeTab, draftSelected, suggestedSet) {
        val base = when (activeTab) {
            WhitelistFilterTab.ALL -> allApps
            WhitelistFilterTab.SUGGESTED -> allApps.filter { suggestedSet.contains(it.packageName) }
            WhitelistFilterTab.SELECTED -> allApps.filter { draftSelected.contains(it.packageName) }
        }
        val query = searchQuery.trim()
        val searched = if (query.isBlank()) {
            base
        } else {
            base.filter {
                it.label.contains(query, ignoreCase = true) ||
                    it.packageName.contains(query, ignoreCase = true)
            }
        }
        // Pin already-selected apps and suggested study apps to the top in All view
        if (activeTab == WhitelistFilterTab.ALL && query.isBlank()) {
            searched.sortedWith(
                compareByDescending<InstalledAppInfo> { draftSelected.contains(it.packageName) }
                    .thenByDescending { suggestedSet.contains(it.packageName) }
                    .thenBy { it.label.lowercase() }
            )
        } else {
            searched
        }
    }

    fun togglePackage(pkg: String) {
        draftSelected = if (draftSelected.contains(pkg)) {
            draftSelected - pkg
        } else {
            draftSelected + pkg
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Surface(
            modifier = Modifier.fillMaxSize(),
            color = MaterialTheme.colorScheme.background
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = bi(isBangla, "Allowed Study Apps", "অনুমোদিত স্টাডি অ্যাপ"),
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = if (draftSelected.isEmpty()) {
                            MaterialTheme.colorScheme.surfaceVariant
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        }
                    ) {
                        Text(
                            text = bi(
                                isBangla,
                                "${draftSelected.size} selected",
                                "${draftSelected.size}টি নির্বাচিত"
                            ),
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(
                            imageVector = Icons.Rounded.Close,
                            contentDescription = bi(isBangla, "Close", "বন্ধ")
                        )
                    }
                }

            // Compact local-only disclosure for Play Store compliance
            Card(
                shape = RoundedCornerShape(12.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = bi(
                            isBangla,
                            "Allowed apps open during study lock and re-lock as soon as you exit. 100% offline.",
                            "অনুমোদিত অ্যাপ থেকে বের হলেই ফোন আবার লক হয়ে যাবে। অ্যাপ তালিকা ১০০% অফলাইন।"
                        ),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                trailingIcon = {
                    if (searchQuery.isNotEmpty()) {
                        IconButton(onClick = { searchQuery = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = null)
                        }
                    }
                },
                placeholder = { Text(bi(isBangla, "Search apps (e.g. PDF, Live MCQ, ChatGPT)", "অ্যাপ খুঁজুন")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Quick Filter Tabs: All / Study / Selected
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FilterChip(
                    selected = activeTab == WhitelistFilterTab.ALL,
                    onClick = { activeTab = WhitelistFilterTab.ALL },
                    label = {
                        Text(bi(isBangla, "All (${allApps.size})", "সব (${allApps.size})"), maxLines = 1)
                    }
                )
                if (suggestedSet.isNotEmpty()) {
                    FilterChip(
                        selected = activeTab == WhitelistFilterTab.SUGGESTED,
                        onClick = { activeTab = WhitelistFilterTab.SUGGESTED },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = {
                            Text(bi(isBangla, "Study (${suggestedSet.size})", "পড়া (${suggestedSet.size})"), maxLines = 1)
                        }
                    )
                }
                FilterChip(
                    selected = activeTab == WhitelistFilterTab.SELECTED,
                    onClick = { activeTab = WhitelistFilterTab.SELECTED },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            modifier = Modifier.size(15.dp)
                        )
                    },
                    label = {
                        Text(bi(isBangla, "Selected (${draftSelected.size})", "নির্বাচিত (${draftSelected.size})"), maxLines = 1)
                    }
                )
            }

            // Selected apps quick-remove chip bar
            if (selectedAppInfos.isNotEmpty()) {
                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(vertical = 2.dp)
                ) {
                    items(selectedAppInfos, key = { "chip_${it.packageName}" }) { app ->
                        val chipIcon = remember(app.packageName) {
                            runCatching {
                                context.packageManager.getApplicationIcon(app.packageName)
                                    .toBitmap(40, 40)
                                    .asImageBitmap()
                            }.getOrNull()
                        }
                        InputChip(
                            selected = true,
                            onClick = { togglePackage(app.packageName) },
                            leadingIcon = chipIcon?.let { bmp ->
                                {
                                    Image(
                                        bitmap = bmp,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            },
                            trailingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = null,
                                    modifier = Modifier.size(15.dp)
                                )
                            },
                            label = {
                                Text(
                                    text = app.label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }
            }

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator()
                    }
                }
                filtered.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = if (activeTab == WhitelistFilterTab.SELECTED) {
                                bi(isBangla, "No apps selected yet.", "এখনো কোনো অ্যাপ নির্বাচিত হয়নি।")
                            } else {
                                bi(isBangla, "No matching apps found.", "কোনো মিল পাওয়া যায়নি।")
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        items(filtered, key = { it.packageName }) { app ->
                            val checked = draftSelected.contains(app.packageName)
                            val isSuggested = suggestedSet.contains(app.packageName)
                            val iconBitmap = remember(app.packageName) {
                                runCatching {
                                    context.packageManager.getApplicationIcon(app.packageName)
                                        .toBitmap(72, 72)
                                        .asImageBitmap()
                                }.getOrNull()
                            }
                            Card(
                                onClick = { togglePackage(app.packageName) },
                                shape = RoundedCornerShape(12.dp),
                                colors = CardDefaults.cardColors(
                                    containerColor = if (checked) {
                                        MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                                    } else {
                                        MaterialTheme.colorScheme.surface
                                    }
                                )
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 12.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    if (iconBitmap != null) {
                                        Image(
                                            bitmap = iconBitmap,
                                            contentDescription = null,
                                            modifier = Modifier.size(32.dp)
                                        )
                                        Spacer(Modifier.width(12.dp))
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = app.label,
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = if (checked) FontWeight.SemiBold else FontWeight.Normal,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (isSuggested && !checked) {
                                            Text(
                                                text = bi(isBangla, "Suggested study / tool app", "পড়াশোনা / সহায়ক অ্যাপ"),
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.primary
                                            )
                                        }
                                    }
                                    Checkbox(
                                        checked = checked,
                                        onCheckedChange = { togglePackage(app.packageName) }
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .imePadding(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { draftSelected = emptySet() },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(bi(isBangla, "Full Lock (0)", "সম্পূর্ণ লক (০)"))
                    }
                    Button(
                        onClick = {
                            onSave(draftSelected)
                            onDismiss()
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text(bi(isBangla, "Save (${draftSelected.size})", "সংরক্ষণ (${draftSelected.size})"))
                    }
                }
            }
        }
        }
    }
}

private fun isSuggestedStudyApp(app: InstalledAppInfo): Boolean {
    val labelLower = app.label.lowercase()
    val pkgLower = app.packageName.lowercase()
    return STUDY_APP_KEYWORDS.any { kw -> labelLower.contains(kw) || pkgLower.contains(kw) }
}

private fun loadLaunchableStudyApps(pm: PackageManager, selfPackage: String): List<InstalledAppInfo> {
    val homeIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_HOME)
    val launcherPackages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(homeIntent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(homeIntent, 0)
    }.mapNotNull { it.activityInfo?.packageName }.toSet()

    val mainIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
    val resolved = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        pm.queryIntentActivities(mainIntent, PackageManager.ResolveInfoFlags.of(0))
    } else {
        @Suppress("DEPRECATION")
        pm.queryIntentActivities(mainIntent, 0)
    }

    return resolved
        .mapNotNull { info ->
            val pkg = info.activityInfo?.packageName ?: return@mapNotNull null
            if (pkg == selfPackage ||
                DISALLOWED_WHITELIST_PACKAGES.contains(pkg) ||
                launcherPackages.contains(pkg)
            ) {
                return@mapNotNull null
            }
            val label = info.loadLabel(pm)?.toString()?.takeIf { it.isNotBlank() } ?: pkg
            InstalledAppInfo(packageName = pkg, label = label)
        }
        .distinctBy { it.packageName }
        .sortedBy { it.label.lowercase() }
}

