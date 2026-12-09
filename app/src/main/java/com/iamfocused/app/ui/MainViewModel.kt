package com.iamfocused.app.ui

import android.app.Application
import android.app.LocaleManager
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.iamfocused.app.FocusedApp
import com.iamfocused.app.data.local.db.SubjectEntity
import com.iamfocused.app.data.local.db.TimeSlotEntity
import com.iamfocused.app.data.repository.StatsSnapshot
import com.iamfocused.app.domain.model.ActiveLockState
import com.iamfocused.app.domain.model.AppLanguage
import com.iamfocused.app.domain.model.StrictnessLevel
import com.iamfocused.app.domain.model.ThemeMode
import com.iamfocused.app.domain.model.UserSettings
import com.iamfocused.app.service.FocusLockService
import com.iamfocused.app.service.SlotScheduler
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as FocusedApp).container.repository

    val settings: StateFlow<UserSettings> = repo.userSettingsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), UserSettings())

    val subjects: StateFlow<List<SubjectEntity>> = repo.subjectsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val allSubjects: StateFlow<List<SubjectEntity>> = repo.allSubjectsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val slots: StateFlow<List<TimeSlotEntity>> = repo.slotsFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    val activeLock: StateFlow<ActiveLockState> = repo.activeLockFlow
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), ActiveLockState())

    val todayMinutes: StateFlow<Int> = repo.observeTodayMinutes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), 0)

    val stats: StateFlow<StatsSnapshot> = repo.observeFullStats()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StatsSnapshot())

    init {
        viewModelScope.launch {
            repo.ensureSeeded()
            val enabled = repo.getEnabledSlots()
            SlotScheduler.rescheduleAll(getApplication(), enabled)
        }
    }

    fun startQuickLock(
        subjectId: Long,
        durationSeconds: Long,
        strictness: StrictnessLevel,
        enableDnd: Boolean
    ) {
        FocusLockService.startLock(
            context = getApplication(),
            subjectId = subjectId,
            slotId = null,
            durationSeconds = durationSeconds,
            strictness = strictness,
            enableDnd = enableDnd
        )
    }

    fun saveSlot(slot: TimeSlotEntity) {
        viewModelScope.launch {
            val savedId = repo.upsertTimeSlot(slot)
            val saved = slot.copy(id = savedId)
            SlotScheduler.scheduleSlot(getApplication(), saved)
        }
    }

    fun toggleSlot(slot: TimeSlotEntity, enabled: Boolean) {
        viewModelScope.launch {
            repo.toggleTimeSlot(slot, enabled)
            val updated = slot.copy(isEnabled = enabled)
            SlotScheduler.scheduleSlot(getApplication(), updated)
        }
    }

    fun deleteSlot(slotId: Long) {
        viewModelScope.launch {
            SlotScheduler.cancelSlot(getApplication(), slotId)
            repo.deleteTimeSlot(slotId)
        }
    }

    fun addCustomSubject(nameEn: String, nameBn: String, colorHex: Long) {
        if (nameEn.isBlank()) return
        viewModelScope.launch {
            repo.addCustomSubject(nameEn, nameBn, colorHex)
        }
    }

    fun updateSubject(subject: SubjectEntity, name: String, colorHex: Long) {
        if (name.isBlank()) return
        viewModelScope.launch {
            repo.updateSubject(subject, name, colorHex)
        }
    }

    fun deleteSubject(subjectId: Long) {
        viewModelScope.launch {
            repo.archiveSubject(subjectId)
        }
    }

    fun updateExamGoal(title: String, epochDay: Long) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(examTitle = title.ifBlank { "BCS Preliminary" }, examEpochDay = epochDay) }
            com.iamfocused.app.widget.FocusWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun updateDailyGoal(minutes: Int) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(dailyGoalMinutes = minutes.coerceIn(60, 1440)) }
            com.iamfocused.app.widget.FocusWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun updateWhitelistedPackages(packages: Set<String>) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(whitelistedPackages = packages) }
        }
    }

    fun setLanguage(language: AppLanguage) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(language = language) }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                val lm = getApplication<Application>().getSystemService(LocaleManager::class.java)
                lm?.applicationLocales = LocaleList.forLanguageTags(language.code)
            }
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(themeMode = mode) }
        }
    }

    fun setAutoDndQuickLock(enabled: Boolean) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(autoDndQuickLock = enabled) }
        }
    }

    fun setDefaultStrictness(level: StrictnessLevel) {
        viewModelScope.launch {
            repo.updateSettings { it.copy(defaultStrictness = level) }
        }
    }

    fun resetStudyStats() {
        viewModelScope.launch {
            repo.clearAllStats()
            com.iamfocused.app.widget.FocusWidgetProvider.requestUpdate(getApplication())
        }
    }

    fun exportBackupToUri(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val json = repo.exportBackupJson()
                    getApplication<Application>().contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(json.toByteArray(Charsets.UTF_8))
                    } ?: return@runCatching false
                    true
                }.getOrDefault(false)
            }
            onResult(ok)
        }
    }

    fun importBackupFromUri(uri: Uri, onResult: (Boolean) -> Unit) {
        viewModelScope.launch {
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val text = getApplication<Application>().contentResolver.openInputStream(uri)?.use { input ->
                        input.bufferedReader(Charsets.UTF_8).readText()
                    } ?: return@runCatching false
                    val imported = repo.importBackupJson(text)
                    if (imported) {
                        val enabled = repo.getEnabledSlots()
                        SlotScheduler.rescheduleAll(getApplication(), enabled)
                        com.iamfocused.app.widget.FocusWidgetProvider.requestUpdate(getApplication())
                    }
                    imported
                }.getOrDefault(false)
            }
            onResult(ok)
        }
    }

    fun markOnboardingSeen() {
        viewModelScope.launch {
            repo.updateSettings { it.copy(onboardingSeen = true) }
        }
    }

    class Factory(private val app: Application) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return MainViewModel(app) as T
        }
    }
}

