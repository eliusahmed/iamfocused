package com.iamfocused.app

import android.app.Application
import android.content.Context
import android.os.UserManager
import com.iamfocused.app.data.local.db.FocusedDatabase
import com.iamfocused.app.data.local.prefs.FocusPreferences
import com.iamfocused.app.data.repository.FocusRepository
import com.iamfocused.app.service.FocusLockService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    private val database by lazy { FocusedDatabase.getInstance(application) }
    private val preferences by lazy { FocusPreferences(application) }
    val repository by lazy { FocusRepository(database, preferences) }
}

class FocusedApp : Application() {
    val container: AppContainer by lazy { AppContainer(this) }

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        val um = getSystemService(Context.USER_SERVICE) as UserManager
        if (um.isUserUnlocked) {
            FocusLockService.createNotificationChannels(this)
            appScope.launch {
                container.repository.ensureSeeded()
            }
        }
    }
}

