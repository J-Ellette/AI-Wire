package com.example

import android.app.Application
import androidx.work.Configuration
import com.example.data.NewsRepository
import com.example.data.local.AIWireDatabase
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.FeedHttpClient
import com.example.data.remote.LiveNewsFetcher
import com.example.notifications.BreakthroughNotificationHelper
import com.example.notifications.BreakthroughSyncWorker
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.File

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
            feedHealthDao = database.feedHealthDao(),
            prefsRepo = preferencesRepository,
            fetchAllSources = LiveNewsFetcher(FeedHttpClient(File(cacheDir, "feed_http")))::fetchAllSources
        )
        BreakthroughNotificationHelper.ensureChannels(this)
        CoroutineScope(Dispatchers.IO).launch {
            preferencesRepository.preferencesFlow.map { it.alertsEnabled }
                .distinctUntilChanged()
                .collect { enabled ->
                    if (enabled) {
                        BreakthroughSyncWorker.schedulePeriodicSync(this@AIWireApplication)
                    } else {
                        BreakthroughSyncWorker.cancelPeriodicSync(this@AIWireApplication)
                    }
                }
        }
    }
}
