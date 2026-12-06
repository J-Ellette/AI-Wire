package com.example.data.local

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.example.model.BreakthroughAlert
import com.example.model.ContentType
import com.example.model.InterestTopic
import com.example.model.NewsArticle
import com.example.model.NewsCategory
import com.example.model.NewsSource
import com.example.model.PriorityTier
import com.example.model.TechnicalComplexityLevel

@Entity(tableName = "articles")
data class ArticleEntity(
    @PrimaryKey val id: String,
    val title: String,
    val summary: String,
    val fullContent: String,
    val technicalInsightsJoined: String,
    val sourceName: String,
    val sourceDetail: String,
    val categoryName: String,
    val complexityName: String,
    val matchedTopicsJoined: String,
    val author: String,
    val url: String,
    val pdfOrRepoUrl: String?,
    val imageUrl: String?,
    val publishedAtEpochMs: Long,
    val popularityScore: Int,
    val commentCount: Int,
    val priorityScore: Int,
    val priorityTierName: String,
    val isBreaking: Boolean,
    val isTrendingPaper: Boolean,
    val readTimeMinutes: Int,
    val isSavedOffline: Boolean,
    val isRead: Boolean,
    val cachedAtEpochMs: Long,
    @ColumnInfo(defaultValue = "'EXCERPT'") val contentType: String,
    val contentHtml: String?,
    @ColumnInfo(defaultValue = "''") val canonicalUrl: String,
    @ColumnInfo(defaultValue = "0") val bylineKnown: Boolean,
    val licenseId: String?,
    val licenseUrl: String?,
    val attributionText: String?,
    val rightsCheckedAt: Long?,
    val rightsExpiresAt: Long?,
    @ColumnInfo(defaultValue = "0") val retrievedAt: Long
) {
    fun toDomain(): NewsArticle {
        val source = runCatching { NewsSource.valueOf(sourceName) }.getOrDefault(NewsSource.TECHCRUNCH)
        val category = runCatching { NewsCategory.valueOf(categoryName) }.getOrDefault(NewsCategory.TOP_STORIES)
        val complexity = runCatching { TechnicalComplexityLevel.valueOf(complexityName) }
            .getOrDefault(TechnicalComplexityLevel.EXECUTIVE_BRIEF)
        val tier = runCatching { PriorityTier.valueOf(priorityTierName) }
            .getOrDefault(PriorityTier.STANDARD_WIRE)
        val topics = matchedTopicsJoined
            .split("|")
            .filter { it.isNotBlank() }
            .mapNotNull { runCatching { InterestTopic.valueOf(it) }.getOrNull() }
        val insights = technicalInsightsJoined
            .split("||")
            .filter { it.isNotBlank() }

        return NewsArticle(
            id = id,
            title = title,
            summary = summary,
            fullContent = fullContent,
            technicalInsights = insights,
            source = source,
            sourceDetail = sourceDetail,
            category = category,
            complexityLevel = complexity,
            matchedTopics = topics,
            author = author,
            url = url,
            pdfOrRepoUrl = pdfOrRepoUrl,
            imageUrl = imageUrl,
            publishedAtEpochMs = publishedAtEpochMs,
            // Version 1 stored placeholder values for every source except HF.
            huggingFaceUpvotes = if (source == NewsSource.HUGGING_FACE) popularityScore else 0,
            commentCount = commentCount,
            priorityScore = priorityScore,
            priorityTier = tier,
            isBreaking = isBreaking,
            isTrendingPaper = isTrendingPaper && source != NewsSource.EPOCH_AI,
            readTimeMinutes = readTimeMinutes,
            isSavedOffline = isSavedOffline,
            isRead = isRead,
            cachedAtEpochMs = cachedAtEpochMs,
            contentType = ContentType.entries.firstOrNull { it.name == contentType } ?: ContentType.EXCERPT,
            contentHtml = contentHtml,
            canonicalUrl = canonicalUrl,
            bylineKnown = bylineKnown,
            licenseId = licenseId,
            licenseUrl = licenseUrl,
            attributionText = attributionText,
            rightsCheckedAt = rightsCheckedAt,
            rightsExpiresAt = rightsExpiresAt,
            retrievedAt = retrievedAt
        )
    }

    companion object {
        fun fromDomain(article: NewsArticle): ArticleEntity = ArticleEntity(
            id = article.id,
            title = article.title,
            summary = article.summary,
            fullContent = article.fullContent,
            technicalInsightsJoined = article.technicalInsights.joinToString("||"),
            sourceName = article.source.name,
            sourceDetail = article.sourceDetail,
            categoryName = article.category.name,
            complexityName = article.complexityLevel.name,
            matchedTopicsJoined = article.matchedTopics.joinToString("|") { it.name },
            author = article.author,
            url = article.url,
            pdfOrRepoUrl = article.pdfOrRepoUrl,
            imageUrl = article.imageUrl,
            publishedAtEpochMs = article.publishedAtEpochMs,
            popularityScore = article.huggingFaceUpvotes,
            commentCount = article.commentCount,
            priorityScore = article.priorityScore,
            priorityTierName = article.priorityTier.name,
            isBreaking = article.isBreaking,
            isTrendingPaper = article.isTrendingPaper,
            readTimeMinutes = article.readTimeMinutes,
            isSavedOffline = article.isSavedOffline,
            isRead = article.isRead,
            cachedAtEpochMs = article.cachedAtEpochMs,
            contentType = article.contentType.name,
            contentHtml = article.contentHtml,
            canonicalUrl = article.canonicalUrl,
            bylineKnown = article.bylineKnown,
            licenseId = article.licenseId,
            licenseUrl = article.licenseUrl,
            attributionText = article.attributionText,
            rightsCheckedAt = article.rightsCheckedAt,
            rightsExpiresAt = article.rightsExpiresAt,
            retrievedAt = article.retrievedAt
        )
    }
}

@Entity(
    tableName = "breakthrough_alerts",
    indices = [Index(value = ["articleId", "alertType"], unique = true)]
)
data class BreakthroughAlertEntity(
    @PrimaryKey val id: String,
    val articleId: String,
    val title: String,
    val message: String,
    val sourceName: String,
    val alertType: String,
    val priorityScore: Int,
    val matchedTopicsLabel: String,
    val triggeredAtEpochMs: Long,
    val isRead: Boolean
) {
    fun toDomain(): BreakthroughAlert = BreakthroughAlert(
        id = id,
        articleId = articleId,
        title = title,
        message = message,
        sourceName = sourceName,
        alertType = alertType,
        priorityScore = priorityScore,
        matchedTopicsLabel = matchedTopicsLabel,
        triggeredAtEpochMs = triggeredAtEpochMs,
        isRead = isRead
    )

    companion object {
        fun fromDomain(alert: BreakthroughAlert): BreakthroughAlertEntity = BreakthroughAlertEntity(
            id = alert.id,
            articleId = alert.articleId,
            title = alert.title,
            message = alert.message,
            sourceName = alert.sourceName,
            alertType = alert.alertType,
            priorityScore = alert.priorityScore,
            matchedTopicsLabel = alert.matchedTopicsLabel,
            triggeredAtEpochMs = alert.triggeredAtEpochMs,
            isRead = alert.isRead
        )
    }
}
