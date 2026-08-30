package com.hendri.callblocker

import android.app.Application
import com.hendri.callblocker.data.local.AppDatabase
import com.hendri.callblocker.data.prefs.SettingsDataStore
import com.hendri.callblocker.data.repository.BlockerRepository
import com.hendri.callblocker.service.BlockNotifier

/**
 * Application-scoped, hand-rolled dependency container. Keeping it lightweight (no Hilt)
 * makes the project easy to open and run without extra annotation processors.
 *
 * Every component (ViewModels + CallScreeningService) reaches its dependencies through
 * `application as CallBlockerApp`.
 */
class CallBlockerApp : Application() {

    val database: AppDatabase by lazy { AppDatabase.getInstance(this) }

    val repository: BlockerRepository by lazy {
        BlockerRepository(database.blockedNumberDao(), database.blockedCallLogDao())
    }

    val settings: SettingsDataStore by lazy { SettingsDataStore(this) }

    val notifier: BlockNotifier by lazy { BlockNotifier(this) }

    override fun onCreate() {
        super.onCreate()
        notifier.ensureChannel()
    }
}
