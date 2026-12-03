package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.data.NewsRepository
import com.example.data.local.AIWireDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.LiveNewsFetcher
import com.example.notifications.BreakthroughNotificationHelper
import com.example.notifications.BreakthroughSyncWorker

class AIWireApplication : Application(), Configuration.Provider {

    lateinit var database: AIWireDatabase
        private set

    lateinit var preferencesRepository: UserPreferencesRepository
        private set

    lateinit var newsRepository: NewsRepository
        private set

    override val workManagerConfiguration: Configuration
        get() = Configuration.Builder()
            .setMinimumLoggingLevel(android.util.Log.INFO)
            .build()

    override fun onCreate() {
        super.onCreate()
        database = AIWireDatabase.getInstance(this)
        preferencesRepository = UserPreferencesRepository(this)
        newsRepository = NewsRepository(
            articleDao = database.articleDao(),
            alertDao = database.alertDao(),
            prefsRepo = preferencesRepository,
            fetcher = LiveNewsFetcher()
        )
        BreakthroughNotificationHelper.ensureChannels(this)
        BreakthroughSyncWorker.schedulePeriodicSync(this)
    }
}
