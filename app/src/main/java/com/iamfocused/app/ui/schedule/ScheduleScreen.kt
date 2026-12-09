package com.iamfocused.app.ui.schedule

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.iamfocused.app.data.local.db.SubjectEntity
import com.iamfocused.app.data.local.db.TimeSlotEntity
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.DayBitmask
import com.iamfocused.app.domain.model.StrictnessLevel
import com.iamfocused.app.domain.model.UserSettings
import com.iamfocused.app.ui.components.GlassCard
import com.iamfocused.app.ui.components.bi
import com.iamfocused.app.ui.components.formatTimeOfDay
import java.time.DayOfWeek

@Composable
fun ScheduleScreen(
    settings: UserSettings,
    slots: List<TimeSlotEntity>,
    subjects: List<SubjectEntity>,
    allSubjects: List<SubjectEntity> = subjects,
    onToggleSlot: (TimeSlotEntity, Boolean) -> Unit,
    onSaveSlot: (TimeSlotEntity) -> Unit,
    onDeleteSlot: (Long) -> Unit
) {
    val isBangla = settings.language == AppLanguage.BANGLA
    val subjectMap = remember(allSubjects) { allSubjects.associateBy { it.id } }
    var editingSlot by remember { mutableStateOf<TimeSlotEntity?>(null) }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        floatingActionButton = {
            FloatingActionButton(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                onClick = {
                    editingSlot = TimeSlotEntity(
                        label = "",
                        startMinutes = 9 * 60,
                        endMinutes = 12 * 60,
                        daysBitmask = DayBitmask.EVERYDAY,
                        subjectId = subjects.firstOrNull()?.id ?: 1L,
                        strictness = settings.defaultStrictness,
                        autoDnd = true,
                        isEnabled = true
                    )
                }
            ) {
                Icon(Icons.Rounded.Add, contentDescription = bi(isBangla, "Add Slot", "স্লট যোগ"))
            }
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text(
                        text = bi(isBangla, "Daily Study Time Slots", "দৈনিক পড়ার সময়সূচি"),
                        style = MaterialTheme.typography.titleLarge
                    )
                    Text(
                        text = bi(
                            isBangla,
                            "Enable recurring slots to auto-lock your phone during your study blocks.",
                            "আপনার পড়ার সময়গুলোতে অটো-লক চালু রাখতে স্লট অন করুন।"
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            items(slots, key = { it.id }) { slot ->
                val subject = subjectMap[slot.subjectId]
                SlotCard(
                    slot = slot,
                    subject = subject,
                    isBangla = isBangla,
                    onClick = { editingSlot = slot },
                    onToggle = { enabled -> onToggleSlot(slot, enabled) }
                )
            }

            item { Spacer(Modifier.height(72.dp)) }
        }
    }

    editingSlot?.let { current ->
        SlotEditorSheet(
            initialSlot = current,
            subjects = subjects,
            isBangla = isBangla,
            onSave = { updated ->
                onSaveSlot(updated)
                editingSlot = null
            },
            onDelete = { slotId ->
                onDeleteSlot(slotId)
                editingSlot = null
            },
            onDismiss = { editingSlot = null }
        )
    }
}

@Composable
private fun SlotCard(
    slot: TimeSlotEntity,
    subject: SubjectEntity?,
    isBangla: Boolean,
    onClick: () -> Unit,
    onToggle: (Boolean) -> Unit
) {
    GlassCard(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        accentTint = subject?.let { Color(it.colorHex) } ?: MaterialTheme.colorScheme.primary,
        highlighted = slot.isEnabled
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = Icons.Rounded.Schedule,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = "${formatTimeOfDay(slot.startMinutes)} – ${formatTimeOfDay(slot.endMinutes)}",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                }

                Text(
                    text = slot.label.ifBlank { bi(isBangla, "Study Slot", "পড়ার স্লট") },
                    style = MaterialTheme.typography.bodyLarge
                )

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (subject != null) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(Color(subject.colorHex))
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(
                                text = if (isBangla) subject.nameBn else subject.nameEn,
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    Text(
                        text = "• ${DayBitmask.formatShort(slot.daysBitmask, isBangla)}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (slot.autoDnd) {
                        Icon(
                            imageVector = Icons.Rounded.DoNotDisturbOn,
                            contentDescription = "Auto DND",
                            modifier = Modifier.size(14.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            Switch(
                checked = slot.isEnabled,
                onCheckedChange = onToggle
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun SlotEditorSheet(
    initialSlot: TimeSlotEntity,
    subjects: List<SubjectEntity>,
    isBangla: Boolean,
    onSave: (TimeSlotEntity) -> Unit,
    onDelete: (Long) -> Unit,
    onDismiss: () -> Unit
) {
    var label by remember { mutableStateOf(initialSlot.label) }
    var startMinutes by remember { mutableIntStateOf(initialSlot.startMinutes) }
    var endMinutes by remember { mutableIntStateOf(initialSlot.endMinutes) }
    var daysMask by remember { mutableIntStateOf(initialSlot.daysBitmask) }
    var subjectId by remember { mutableLongStateOf(initialSlot.subjectId) }
    var strictness by remember { mutableStateOf(initialSlot.strictness) }
    var autoDnd by remember { mutableStateOf(initialSlot.autoDnd) }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    val dayLabelsEn = listOf("Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun")
    val dayLabelsBn = listOf("সোম", "মঙ্গল", "বুধ", "বৃহঃ", "শুক্র", "শনি", "রবি")

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Text(
                text = bi(isBangla, "Configure Study Slot", "পড়ার স্লট সেট করুন"),
                style = MaterialTheme.typography.titleLarge
            )

            OutlinedTextField(
                value = label,
                onValueChange = { label = it },
                label = { Text(bi(isBangla, "Slot Title (e.g. Morning Slot)", "স্লটের নাম")) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )

            // Start & End Time Stepper Controls (30-min or 15-min increments)
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                TimeAdjustCard(
                    title = bi(isBangla, "Start", "শুরু"),
                    minutes = startMinutes,
                    onAdjust = { delta ->
                        startMinutes = ((startMinutes + delta) + 1440) % 1440
                    },
                    modifier = Modifier.weight(1f)
                )
                TimeAdjustCard(
                    title = bi(isBangla, "End", "শেষ"),
                    minutes = endMinutes,
                    onAdjust = { delta ->
                        endMinutes = ((endMinutes + delta) + 1440) % 1440
                    },
                    modifier = Modifier.weight(1f)
                )
            }

            // Days of week
            Text(bi(isBangla, "Repeat Days", "কোন কোন দিন"), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                DayOfWeek.entries.forEach { day ->
                    val selected = DayBitmask.contains(daysMask, day)
                    FilterChip(
                        selected = selected,
                        onClick = { daysMask = DayBitmask.toggle(daysMask, day) },
                        label = { Text(if (isBangla) dayLabelsBn[day.value - 1] else dayLabelsEn[day.value - 1]) }
                    )
                }
            }

            // Subject
            Text(bi(isBangla, "Subject", "বিষয়"), style = MaterialTheme.typography.titleMedium)
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                subjects.forEach { sub ->
                    FilterChip(
                        selected = sub.id == subjectId,
                        onClick = { subjectId = sub.id },
                        label = { Text(if (isBangla) sub.nameBn else sub.nameEn) }
                    )
                }
            }

            // Strictness
            Text(bi(isBangla, "Lock Strictness", "কঠোরতা"), style = MaterialTheme.typography.titleMedium)
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                StrictnessLevel.entries.forEach { level ->
                    FilterChip(
                        selected = strictness == level,
                        onClick = { strictness = level },
                        modifier = Modifier.weight(1f),
                        label = { Text(if (isBangla) level.titleBn else level.titleEn, maxLines = 1) }
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(bi(isBangla, "Enable Do Not Disturb", "অটো ডু নট ডিস্টার্ব"), style = MaterialTheme.typography.bodyLarge)
                Switch(checked = autoDnd, onCheckedChange = { autoDnd = it })
            }

            Button(
                onClick = {
                    onSave(
                        initialSlot.copy(
                            label = label.ifBlank { bi(isBangla, "Study Slot", "পড়ার স্লট") },
                            startMinutes = startMinutes,
                            endMinutes = endMinutes,
                            daysBitmask = if (daysMask == 0) DayBitmask.EVERYDAY else daysMask,
                            subjectId = subjectId,
                            strictness = strictness,
                            autoDnd = autoDnd,
                            isEnabled = true
                        )
                    )
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = if (initialSlot.id == 0L) 18.dp else 0.dp)
                    .height(50.dp),
                shape = RoundedCornerShape(14.dp)
            ) {
                Text(bi(isBangla, "Save & Activate Slot", "সংরক্ষণ ও চালু করুন"))
            }

            if (initialSlot.id != 0L) {
                OutlinedButton(
                    onClick = { showDeleteConfirm = true },
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 18.dp)
                        .height(48.dp),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(bi(isBangla, "Delete Slot", "স্লট মুছুন"))
                }
            }
        }
    }

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text(bi(isBangla, "Delete Study Slot?", "পড়ার স্লট মুছবেন?")) },
            text = {
                Text(
                    bi(
                        isBangla,
                        "This recurring schedule will be removed.",
                        "এই রুটিন স্লটটি স্থায়ীভাবে মুছে যাবে।"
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
                        showDeleteConfirm = false
                        onDelete(initialSlot.id)
                    }
                ) {
                    Text(bi(isBangla, "Delete", "মুছুন"))
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text(bi(isBangla, "Cancel", "বাতিল"))
                }
            }
        )
    }
}

@Composable
private fun TimeAdjustCard(
    title: String,
    minutes: Int,
    onAdjust: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(title, style = MaterialTheme.typography.labelMedium)
            Spacer(Modifier.height(4.dp))
            Text(
                text = formatTimeOfDay(minutes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                OutlinedButton(
                    onClick = { onAdjust(-15) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("-15m")
                }
                OutlinedButton(
                    onClick = { onAdjust(15) },
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 2.dp),
                    modifier = Modifier.height(32.dp)
                ) {
                    Text("+15m")
                }
            }
        }
    }
}

