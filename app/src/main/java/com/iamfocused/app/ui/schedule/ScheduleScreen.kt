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
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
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
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Keyboard
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimeInput
import androidx.compose.material3.TimePicker
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.material3.rememberTimePickerState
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
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.iamfocused.app.data.local.db.SubjectEntity
import com.iamfocused.app.data.local.db.TimeSlotEntity
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.DayBitmask
import com.iamfocused.app.domain.model.StrictnessLevel
import com.iamfocused.app.domain.model.UserSettings
import com.iamfocused.app.service.SlotScheduler
import com.iamfocused.app.ui.components.GlassCard
import com.iamfocused.app.ui.components.bi
import com.iamfocused.app.ui.components.formatDurationMinutes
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
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val maxSheetHeight = LocalConfiguration.current.screenHeightDp.dp * 0.90f
    var label by remember { mutableStateOf(initialSlot.label) }
    var startMinutes by remember { mutableIntStateOf(initialSlot.startMinutes) }
    var endMinutes by remember { mutableIntStateOf(initialSlot.endMinutes) }
    var daysMask by remember { mutableIntStateOf(initialSlot.daysBitmask) }
    var subjectId by remember { mutableLongStateOf(initialSlot.subjectId) }
    var strictness by remember { mutableStateOf(initialSlot.strictness) }
    var autoDnd by remember { mutableStateOf(initialSlot.autoDnd) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var pickingStartTime by remember { mutableStateOf<Boolean?>(null) }

    val dayLabelsEn = listOf("Mo", "Tu", "We", "Th", "Fr", "Sa", "Su")
    val dayLabelsBn = listOf("সো", "ম", "বু", "বৃ", "শু", "শ", "র")

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .navigationBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp)
        ) {
            Text(
                text = bi(isBangla, "Configure Study Slot", "পড়ার স্লট সেট করুন"),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.padding(top = 4.dp, bottom = 10.dp)
            )

            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    label = { Text(bi(isBangla, "Slot Title (e.g. Morning Slot)", "স্লটের নাম")) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )

                // Start & End Time Picker Cards
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    TimePickerCard(
                        title = bi(isBangla, "Start", "শুরু"),
                        minutes = startMinutes,
                        isBangla = isBangla,
                        onClick = { pickingStartTime = true },
                        modifier = Modifier.weight(1f)
                    )
                    TimePickerCard(
                        title = bi(isBangla, "End", "শেষ"),
                        minutes = endMinutes,
                        isBangla = isBangla,
                        onClick = { pickingStartTime = false },
                        modifier = Modifier.weight(1f)
                    )
                }

                val computedDurationMins = SlotScheduler.computeSlotDurationMinutes(
                    initialSlot.copy(startMinutes = startMinutes, endMinutes = endMinutes)
                )
                Text(
                    text = bi(
                        isBangla,
                        "Duration: ${formatDurationMinutes(computedDurationMins, false)}",
                        "সময়কাল: ${formatDurationMinutes(computedDurationMins, true)}"
                    ),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary
                )

                // Days of week — single compact 7-item row
                Text(bi(isBangla, "Repeat Days", "কোন কোন দিন"), style = MaterialTheme.typography.titleMedium)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    DayOfWeek.entries.forEach { day ->
                        val selected = DayBitmask.contains(daysMask, day)
                        val dayText = if (isBangla) dayLabelsBn[day.value - 1] else dayLabelsEn[day.value - 1]
                        Surface(
                            selected = selected,
                            onClick = { daysMask = DayBitmask.toggle(daysMask, day) },
                            modifier = Modifier
                                .weight(1f)
                                .height(36.dp),
                            shape = RoundedCornerShape(10.dp),
                            color = if (selected) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            border = BorderStroke(
                                width = if (selected) 1.5.dp else 1.dp,
                                color = if (selected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                                }
                            )
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = dayText,
                                    fontSize = 12.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                    color = if (selected) {
                                        MaterialTheme.colorScheme.onPrimaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Clip
                                )
                            }
                        }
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
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(bi(isBangla, "Enable Do Not Disturb", "অটো ডু নট ডিস্টার্ব"), style = MaterialTheme.typography.bodyLarge)
                    Switch(checked = autoDnd, onCheckedChange = { autoDnd = it })
                }
            }

            HorizontalDivider(
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 12.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(onClick = onDismiss) {
                    Text(bi(isBangla, "Cancel", "বাতিল"), maxLines = 1, softWrap = false)
                }

                if (initialSlot.id != 0L) {
                    OutlinedButton(
                        onClick = { showDeleteConfirm = true },
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = MaterialTheme.colorScheme.error),
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.height(46.dp)
                    ) {
                        Icon(Icons.Rounded.DeleteOutline, contentDescription = null, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(bi(isBangla, "Delete", "মুছুন"), maxLines = 1, softWrap = false)
                    }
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
                        .weight(1f)
                        .height(46.dp),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (initialSlot.id == 0L) {
                            bi(isBangla, "Save & Activate", "সংরক্ষণ ও চালু")
                        } else {
                            bi(isBangla, "Save", "সংরক্ষণ")
                        },
                        maxLines = 1,
                        softWrap = false
                    )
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

    pickingStartTime?.let { isStart ->
        val initialMins = if (isStart) startMinutes else endMinutes
        val pickerState = rememberTimePickerState(
            initialHour = initialMins / 60,
            initialMinute = initialMins % 60,
            is24Hour = false
        )
        var useKeyboardInput by remember { mutableStateOf(false) }

        AlertDialog(
            onDismissRequest = { pickingStartTime = null },
            title = {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (isStart) {
                            bi(isBangla, "Select Start Time", "শুরুর সময় বাছাই")
                        } else {
                            bi(isBangla, "Select End Time", "শেষের সময় বাছাই")
                        },
                        style = MaterialTheme.typography.titleLarge
                    )
                    IconButton(onClick = { useKeyboardInput = !useKeyboardInput }) {
                        Icon(
                            imageVector = if (useKeyboardInput) Icons.Rounded.Schedule else Icons.Rounded.Keyboard,
                            contentDescription = bi(isBangla, "Switch input mode", "ইনপুট মোড পরিবর্তন")
                        )
                    }
                }
            },
            text = {
                Box(
                    modifier = Modifier.fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    if (useKeyboardInput) {
                        TimeInput(state = pickerState)
                    } else {
                        TimePicker(state = pickerState)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val updatedMins = (pickerState.hour * 60) + pickerState.minute
                        if (isStart) startMinutes = updatedMins else endMinutes = updatedMins
                        pickingStartTime = null
                    }
                ) {
                    Text(bi(isBangla, "OK", "ঠিক আছে"))
                }
            },
            dismissButton = {
                TextButton(onClick = { pickingStartTime = null }) {
                    Text(bi(isBangla, "Cancel", "বাতিল"))
                }
            }
        )
    }
}

@Composable
private fun TimePickerCard(
    title: String,
    minutes: Int,
    isBangla: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Card(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(title, style = MaterialTheme.typography.labelMedium)
                Icon(
                    imageVector = Icons.Rounded.Edit,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = formatTimeOfDay(minutes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = bi(isBangla, "Tap to change", "পরিবর্তন করতে ট্যাপ"),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

