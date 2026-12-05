package com.example.data.local

import androidx.room.testing.MigrationTestHelper
import androidx.test.platform.app.InstrumentationRegistry
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Migration tests for [AIWireDatabase]. Session 00 establishes the exported v1 baseline;
 * Session 04 adds the v1 → v2 migration test that must preserve saved/read flags and alert links.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AIWireMigrationTest {

    @get:Rule
    val helper = MigrationTestHelper(
        InstrumentationRegistry.getInstrumentation(),
        AIWireDatabase::class.java
    )

    @Test
    fun `exported v1 schema creates a database with articles and alerts tables`() {
        helper.createDatabase(TEST_DB, 1).use { db ->
            db.execSQL(
                """
                INSERT INTO articles (id, title, summary, fullContent, technicalInsightsJoined, sourceName,
                    sourceDetail, categoryName, complexityName, matchedTopicsJoined, author, url, pdfOrRepoUrl,
                    imageUrl, publishedAtEpochMs, popularityScore, commentCount, priorityScore, priorityTierName,
                    isBreaking, isTrendingPaper, readTimeMinutes, isSavedOffline, isRead, cachedAtEpochMs)
                VALUES ('a1', 'Saved story', 's', 'body', '', 'TECHCRUNCH', 'TechCrunch AI', 'TOP_STORIES',
                    'EXECUTIVE_BRIEF', 'LLMS', 'Staff', 'https://example.com/a1', NULL, NULL, 0, 0, 0, 50,
                    'STANDARD_WIRE', 0, 0, 1, 1, 1, 0)
                """.trimIndent()
            )
            db.query("SELECT COUNT(*) FROM articles WHERE isSavedOffline = 1").use { c ->
                c.moveToFirst()
                assertEquals(1, c.getInt(0))
            }
            db.query("SELECT COUNT(*) FROM breakthrough_alerts").use { c ->
                c.moveToFirst()
                assertEquals(0, c.getInt(0))
            }
        }
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
    }
}
