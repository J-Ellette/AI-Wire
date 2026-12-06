package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import kotlinx.coroutines.flow.Flow

@Dao
interface ArticleDao {

    @Query("SELECT * FROM articles ORDER BY isBreaking DESC, priorityScore DESC, publishedAtEpochMs DESC")
    fun observeAllArticles(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE isSavedOffline = 1 ORDER BY cachedAtEpochMs DESC")
    fun observeSavedArticles(): Flow<List<ArticleEntity>>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    fun observeArticleById(id: String): Flow<ArticleEntity?>

    @Query("SELECT * FROM articles WHERE id = :id LIMIT 1")
    suspend fun getArticleById(id: String): ArticleEntity?

    @Query("SELECT id FROM articles WHERE isSavedOffline = 1")
    suspend fun getSavedOfflineIds(): List<String>

    @Query("SELECT id FROM articles WHERE isRead = 1")
    suspend fun getReadArticleIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(articles: List<ArticleEntity>)

    @Query("UPDATE articles SET isSavedOffline = :saved WHERE id = :articleId")
    suspend fun setSavedOffline(articleId: String, saved: Boolean)

    @Query("UPDATE articles SET isRead = 1 WHERE id = :articleId")
    suspend fun markAsRead(articleId: String)

    @Query("UPDATE articles SET isSavedOffline = 1 WHERE id IN (:articleIds)")
    suspend fun markAllSavedOffline(articleIds: List<String>)

    @Query(
        """
        DELETE FROM articles WHERE isSavedOffline = 0 AND cachedAtEpochMs < :olderThanEpochMs
            AND NOT EXISTS (
                SELECT 1 FROM feed_health
                WHERE latestFailed = 1 AND (
                    instr(lastGoodArticleIds, '|' || articles.id || '|') > 0
                    OR (lastSuccessAt IS NULL AND feed_health.sourceName = articles.sourceName
                        AND (feed_health.outletName = articles.sourceDetail
                            OR articles.sourceName IN ('ARXIV', 'HUGGING_FACE')))
                )
            )
        """
    )
    suspend fun pruneExpiredCache(olderThanEpochMs: Long)

    @Query("DELETE FROM articles WHERE isSavedOffline = 0")
    suspend fun clearNonSavedCache()

    @Query("DELETE FROM articles WHERE isSavedOffline = 0 AND sourceName NOT IN (:validSources)")
    suspend fun deleteArticlesNotInSources(validSources: List<String>)

    @Transaction
    suspend fun upsertPreservingUserFlags(incoming: List<ArticleEntity>) {
        if (incoming.isEmpty()) return
        val savedIds = getSavedOfflineIds().toHashSet()
        val readIds = getReadArticleIds().toHashSet()
        val merged = incoming.map { entity ->
            entity.copy(
                isSavedOffline = entity.isSavedOffline || savedIds.contains(entity.id),
                isRead = entity.isRead || readIds.contains(entity.id)
            )
        }
        upsertAll(merged)
    }
}

@Dao
interface AlertDao {

    @Query("SELECT * FROM breakthrough_alerts ORDER BY triggeredAtEpochMs DESC")
    fun observeAlerts(): Flow<List<BreakthroughAlertEntity>>

    @Query("SELECT COUNT(*) FROM breakthrough_alerts WHERE isRead = 0")
    fun observeUnreadCount(): Flow<Int>

    @Query("SELECT articleId FROM breakthrough_alerts")
    suspend fun getAlertedArticleIds(): List<String>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertAlerts(alerts: List<BreakthroughAlertEntity>)

    @Query("UPDATE breakthrough_alerts SET isRead = 1 WHERE id = :alertId")
    suspend fun markRead(alertId: String)

    @Query("UPDATE breakthrough_alerts SET isRead = 1")
    suspend fun markAllRead()
}
