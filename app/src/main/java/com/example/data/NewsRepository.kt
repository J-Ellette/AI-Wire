package com.example.data

import com.example.data.local.AlertDao
import com.example.data.local.ArticleDao
import com.example.data.local.ArticleEntity
import com.example.data.local.BreakthroughAlertEntity
import com.example.data.local.FeedHealthDao
import com.example.data.local.UserPreferences
import com.example.data.local.UserPreferencesRepository
import com.example.data.remote.FetchResult
import com.example.domain.BreakthroughPriorityRanker
import com.example.model.BreakthroughAlert
import com.example.model.NewsArticle
import com.example.model.NewsSource
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.util.UUID

data class RefreshOutcome(
    val fetchedCount: Int,
    val succeededSources: Set<NewsSource>,
    val failedFeedCount: Int,
    val newAlerts: List<BreakthroughAlert>
)

class NewsRepository(
    private val articleDao: ArticleDao,
    private val alertDao: AlertDao,
    private val feedHealthDao: FeedHealthDao,
    private val prefsRepo: UserPreferencesRepository,
    private val fetchAllSources: suspend (Set<NewsSource>) -> FetchResult
) {
    private val refreshMutex = Mutex()

    val allArticlesFlow: Flow<List<NewsArticle>> = articleDao.observeAllArticles()
        .map { list -> list.map { it.toDomain() } }

    val savedOfflineArticlesFlow: Flow<List<NewsArticle>> = articleDao.observeSavedArticles()
        .map { list -> list.map { it.toDomain() } }

    val alertsFlow: Flow<List<BreakthroughAlert>> = alertDao.observeAlerts()
        .map { list -> list.map { it.toDomain() } }

    val unreadAlertsCountFlow: Flow<Int> = alertDao.observeUnreadCount()

    val feedHealthFlow = feedHealthDao.observeChecks()

    val preferencesFlow: Flow<UserPreferences> = prefsRepo.preferencesFlow

    fun observeArticle(articleId: String): Flow<NewsArticle?> =
        articleDao.observeArticleById(articleId).map { it?.toDomain() }

    suspend fun refreshLiveNews(
        forceNetwork: Boolean = false,
        alertsOnly: Boolean = false
    ): RefreshOutcome = refreshMutex.withLock {
        val prefs = preferencesFlow.first()
        if ((prefs.offlineModeEnabled && !forceNetwork) || (alertsOnly && !prefs.alertsEnabled)) {
            return@withLock RefreshOutcome(0, emptySet(), 0, emptyList())
        }

        articleDao.deleteArticlesNotInSources(NewsSource.entries.map { it.name })
        val result = fetchAllSources(prefs.enabledSources)
        feedHealthDao.recordChecks(result.feedChecks)
        if (result.articles.isNotEmpty()) {
            val entities = result.articles.map { ArticleEntity.fromDomain(it) }
            articleDao.upsertPreservingUserFlags(entities)
            val weekAgo = System.currentTimeMillis() - (7L * 24 * 60 * 60 * 1000)
            articleDao.pruneExpiredCache(weekAgo)
        }

        val newAlerts = evaluateAndRecordAlerts(result.articles, preferencesFlow.first())
        RefreshOutcome(
            fetchedCount = result.articles.size,
            succeededSources = result.succeededSources,
            failedFeedCount = result.feedChecks.count { it.error != null },
            newAlerts = newAlerts
        )
    }

    private suspend fun evaluateAndRecordAlerts(
        candidates: List<NewsArticle>,
        prefs: UserPreferences
    ): List<BreakthroughAlert> {
        if (prefs.offlineModeEnabled || !prefs.alertsEnabled) {
            return emptyList()
        }
        val alreadyAlertedIds = alertDao.getAlertedArticleIds().toHashSet()
        val matching = candidates
            .distinctBy { it.id }
            .filter { it.id !in alreadyAlertedIds && it.source in prefs.enabledSources }
            .filter { article ->
                BreakthroughPriorityRanker.shouldDispatchNotification(
                    article = article,
                    subscribedTopics = prefs.subscribedAlertTopics,
                    breakthroughAlertsEnabled = prefs.breakthroughAlertsEnabled,
                    trendingPaperAlertsEnabled = prefs.trendingPaperAlertsEnabled,
                    minimumThreshold = prefs.alertPriorityThreshold
                )
            }
            .sortedByDescending { it.priorityScore }
            .take(3)

        val alerts = matching.map { article ->
            val alertType = if (article.isTrendingPaper) "TRENDING PAPER" else "MAJOR BREAKTHROUGH"
            val matchedLabels = article.matchedTopics
                .filter { it in prefs.subscribedAlertTopics || prefs.subscribedAlertTopics.isEmpty() }
                .ifEmpty { article.matchedTopics }
                .take(2)
                .joinToString(" • ") { it.label }

            BreakthroughAlert(
                id = UUID.randomUUID().toString(),
                articleId = article.id,
                title = article.title,
                message = "${article.sourceDetail} (Priority ${article.priorityScore}/100): ${article.summary}",
                sourceName = article.source.badge,
                alertType = alertType,
                priorityScore = article.priorityScore,
                matchedTopicsLabel = matchedLabels,
                triggeredAtEpochMs = System.currentTimeMillis(),
                isRead = false
            )
        }
        if (alerts.isNotEmpty()) {
            alertDao.insertAlerts(alerts.map(BreakthroughAlertEntity::fromDomain))
        }
        return alerts
    }

    suspend fun toggleSaveOffline(articleId: String, currentlySaved: Boolean) {
        articleDao.setSavedOffline(articleId, !currentlySaved)
    }

    suspend fun downloadTopForOffline(limit: Int = 25): Int {
        val current = articleDao.observeAllArticles().first()
        val ids = current.take(limit).map { it.id }
        if (ids.isNotEmpty()) {
            articleDao.markAllSavedOffline(ids)
        }
        return ids.size
    }

    suspend fun markArticleRead(articleId: String) {
        articleDao.markAsRead(articleId)
    }

    suspend fun clearNonSavedCache() {
        articleDao.clearNonSavedCache()
    }

    suspend fun markAlertRead(alertId: String) {
        alertDao.markRead(alertId)
    }

    suspend fun markAllAlertsRead() {
        alertDao.markAllRead()
    }
}
