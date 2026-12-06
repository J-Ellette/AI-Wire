package com.example.data.local

import androidx.room.Dao
import androidx.room.Entity
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.PrimaryKey
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.remote.FeedCheck
import com.example.model.ContentType
import kotlinx.coroutines.flow.Flow

@Entity(tableName = "feed_health")
data class FeedHealthEntity(
    @PrimaryKey val url: String,
    val sourceName: String,
    val outletName: String,
    val lastSuccessAt: Long?,
    val lastErrorAt: Long?,
    val lastError: String?,
    val latestFailed: Boolean,
    val httpStatus: Int?,
    val itemCount: Int,
    val medianBodyLength: Int,
    val excerptCount: Int,
    val feedBodyCount: Int,
    val abstractCount: Int,
    val readerViewCount: Int,
    val licensedFullCount: Int,
    val lastGoodArticleIds: String
) {
    constructor(check: FeedCheck) : this(
        url = check.endpoint.url,
        sourceName = check.endpoint.source.name,
        outletName = check.endpoint.outletName,
        lastSuccessAt = null,
        lastErrorAt = null,
        lastError = null,
        latestFailed = false,
        httpStatus = null,
        itemCount = 0,
        medianBodyLength = 0,
        excerptCount = 0,
        feedBodyCount = 0,
        abstractCount = 0,
        readerViewCount = 0,
        licensedFullCount = 0,
        lastGoodArticleIds = ""
    )

    fun record(check: FeedCheck): FeedHealthEntity {
        if (check.error != null) {
            return copy(
                lastErrorAt = check.checkedAt,
                lastError = check.error,
                latestFailed = true,
                httpStatus = check.httpStatus
            )
        }
        return copy(
            lastSuccessAt = check.checkedAt,
            latestFailed = false,
            httpStatus = check.httpStatus,
            itemCount = check.itemCount,
            medianBodyLength = check.medianBodyLength,
            excerptCount = check.contentCounts[ContentType.EXCERPT] ?: 0,
            feedBodyCount = check.contentCounts[ContentType.FEED_BODY] ?: 0,
            abstractCount = check.contentCounts[ContentType.ABSTRACT] ?: 0,
            readerViewCount = check.contentCounts[ContentType.READER_VIEW] ?: 0,
            licensedFullCount = check.contentCounts[ContentType.LICENSED_FULL] ?: 0,
            lastGoodArticleIds = check.articleIds.joinToString(separator = "|", prefix = "|", postfix = "|")
        )
    }
}

@Dao
interface FeedHealthDao {
    @Query("SELECT * FROM feed_health")
    fun observeChecks(): Flow<List<FeedHealthEntity>>

    @Query("SELECT * FROM feed_health")
    suspend fun getChecks(): List<FeedHealthEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun saveChecks(checks: List<FeedHealthEntity>)

    @Transaction
    suspend fun recordChecks(checks: List<FeedCheck>) {
        if (checks.isEmpty()) return
        val existing = getChecks().associateBy { it.url }
        saveChecks(checks.map { (existing[it.endpoint.url] ?: FeedHealthEntity(it)).record(it) })
    }
}

internal val MIGRATION_2_3 = object : Migration(2, 3) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS feed_health (
                url TEXT NOT NULL PRIMARY KEY,
                sourceName TEXT NOT NULL,
                outletName TEXT NOT NULL,
                lastSuccessAt INTEGER,
                lastErrorAt INTEGER,
                lastError TEXT,
                latestFailed INTEGER NOT NULL,
                httpStatus INTEGER,
                itemCount INTEGER NOT NULL,
                medianBodyLength INTEGER NOT NULL,
                excerptCount INTEGER NOT NULL,
                feedBodyCount INTEGER NOT NULL,
                abstractCount INTEGER NOT NULL,
                readerViewCount INTEGER NOT NULL,
                licensedFullCount INTEGER NOT NULL,
                lastGoodArticleIds TEXT NOT NULL
            )
            """.trimIndent()
        )
    }
}
