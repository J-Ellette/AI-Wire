package com.example.notifications

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.example.model.BreakthroughAlert

object BreakthroughNotificationHelper {

    const val CHANNEL_BREAKTHROUGH = "aiwire_breakthrough_alerts"
    const val CHANNEL_PAPERS = "aiwire_trending_papers"
    const val EXTRA_ARTICLE_ID = "extra_article_id"

    fun ensureChannels(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            val breakthroughChannel = NotificationChannel(
                CHANNEL_BREAKTHROUGH,
                "Major AI Breakthroughs",
                NotificationManager.IMPORTANCE_HIGH
            ).apply {
                description = "High-priority alerts for frontier model releases and SOTA breakthroughs matching your topics."
                enableVibration(true)
            }

            val paperChannel = NotificationChannel(
                CHANNEL_PAPERS,
                "Trending Research Papers",
                NotificationManager.IMPORTANCE_DEFAULT
            ).apply {
                description = "Daily trending arXiv and Hugging Face research papers matching your technical interests."
            }

            manager.createNotificationChannel(breakthroughChannel)
            manager.createNotificationChannel(paperChannel)
        }
    }

    fun hasNotificationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun dispatchAlert(context: Context, alert: BreakthroughAlert): Boolean {
        ensureChannels(context)
        if (!hasNotificationPermission(context)) return false

        val isPaper = alert.alertType.contains("PAPER", ignoreCase = true)
        val channelId = if (isPaper) CHANNEL_PAPERS else CHANNEL_BREAKTHROUGH

        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra(EXTRA_ARTICLE_ID, alert.articleId)
        }

        val pendingIntent = PendingIntent.getActivity(
            context,
            alert.articleId.hashCode(),
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prefix = if (isPaper) "TRENDING PAPER" else "BREAKING AI"
        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle("[$prefix • ${alert.sourceName}] ${alert.title}")
            .setContentText(alert.message)
            .setStyle(
                NotificationCompat.BigTextStyle()
                    .bigText("${alert.message}\n\nTopics: ${alert.matchedTopicsLabel} • Priority ${alert.priorityScore}/100")
            )
            .setPriority(if (isPaper) NotificationCompat.PRIORITY_DEFAULT else NotificationCompat.PRIORITY_HIGH)
            .setCategory(NotificationCompat.CATEGORY_RECOMMENDATION)
            .setAutoCancel(true)
            .setContentIntent(pendingIntent)
            .build()

        return try {
            NotificationManagerCompat.from(context).notify(alert.articleId.hashCode(), notification)
            true
        } catch (_: SecurityException) {
            false
        }
    }
}
