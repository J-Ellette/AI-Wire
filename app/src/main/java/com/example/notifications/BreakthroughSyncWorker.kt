package com.example.notifications

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import com.example.AIWireApplication
import kotlinx.coroutines.flow.first
import java.util.concurrent.TimeUnit

class BreakthroughSyncWorker(
    appContext: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(appContext, workerParams) {

    override suspend fun doWork(): Result {
        val app = applicationContext as? AIWireApplication ?: return Result.failure()
        val prefs = app.preferencesRepository.preferencesFlow.first()
        if (prefs.offlineModeEnabled) {
            return Result.success()
        }

        return try {
            val outcome = app.newsRepository.refreshLiveNews(forceNetwork = false)
            for (alert in outcome.newAlerts) {
                BreakthroughNotificationHelper.dispatchAlert(applicationContext, alert)
            }
            Result.success()
        } catch (_: Exception) {
            Result.retry()
        }
    }

    companion object {
        private const val WORK_NAME = "aiwire_breakthrough_sync"

        fun schedulePeriodicSync(context: Context) {
            val constraints = Constraints.Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .build()

            val request = PeriodicWorkRequestBuilder<BreakthroughSyncWorker>(2, TimeUnit.HOURS)
                .setConstraints(constraints)
                .build()

            runCatching {
                WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                    WORK_NAME,
                    ExistingPeriodicWorkPolicy.KEEP,
                    request
                )
            }
        }

        fun cancelPeriodicSync(context: Context) {
            runCatching {
                WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME)
            }
        }
    }
}
