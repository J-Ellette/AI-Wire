package com.example.data.local

import android.database.sqlite.SQLiteConstraintException
import androidx.room.testing.MigrationTestHelper
import androidx.sqlite.db.SupportSQLiteDatabase
import androidx.test.platform.app.InstrumentationRegistry
import com.example.data.stableArticleId
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [35])
class AIWireMigrationTest {
    @get:Rule
    val helper = MigrationTestHelper(InstrumentationRegistry.getInstrumentation(), AIWireDatabase::class.java)

    @Test
    fun `migration preserves saved copies read flags and linked alert history`() {
        val canonical = "https://example.com/Story?edition=First"
        val other = "https://example.com/Story?edition=Second"
        val stableId = stableArticleId("TECHCRUNCH", canonical)
        val otherId = stableArticleId("TECHCRUNCH", other)

        helper.createDatabase(TEST_DB, 1).use { db ->
            db.insertArticle("old-saved", "https://EXAMPLE.com/Story?utm_source=rss&edition=First", 1, 0, 20)
            db.insertArticle("old-read", "$canonical&fbclid=click", 0, 1, 30)
            db.insertArticle("old-other", other, 0, 1, 40, author = "Named Author")
            db.insertAlert("one", "old-saved", "MAJOR BREAKTHROUGH", 0)
            db.insertAlert("two", "old-read", "MAJOR BREAKTHROUGH", 1)
            db.insertAlert("different-type", "old-read", "TRENDING PAPER", 1)
            db.insertAlert("other", "old-other", "MAJOR BREAKTHROUGH", 1)
            db.insertAlert("orphan", "already-evicted", "MAJOR BREAKTHROUGH", 0)
        }

        helper.runMigrationsAndValidate(TEST_DB, 2, true, MIGRATION_1_2).use { db ->
            db.query(
                """
                SELECT id, title, canonicalUrl, isSavedOffline, isRead, contentType, bylineKnown,
                    retrievedAt, contentHtml, licenseId, licenseUrl, attributionText, rightsCheckedAt, rightsExpiresAt
                FROM articles ORDER BY retrievedAt
                """.trimIndent()
            ).use { rows ->
                assertTrue(rows.moveToNext())
                assertEquals(stableId, rows.getString(0))
                assertEquals("Fixture old-saved", rows.getString(1))
                assertEquals(canonical, rows.getString(2))
                assertEquals(1, rows.getInt(3))
                assertEquals(1, rows.getInt(4))
                assertEquals("EXCERPT", rows.getString(5))
                assertEquals(0, rows.getInt(6))
                assertEquals(20L, rows.getLong(7))
                for (column in 8..13) assertTrue(rows.isNull(column))

                assertTrue(rows.moveToNext())
                assertEquals(otherId, rows.getString(0))
                assertEquals(0, rows.getInt(3))
                assertEquals(1, rows.getInt(4))
                assertEquals(1, rows.getInt(6))
                assertFalse(rows.moveToNext())
            }

            val alerts = db.query("SELECT articleId, alertType, isRead FROM breakthrough_alerts").use { rows ->
                buildSet {
                    while (rows.moveToNext()) {
                        add(Triple(rows.getString(0), rows.getString(1), rows.getInt(2)))
                    }
                }
            }
            assertEquals(
                setOf(
                    Triple(stableId, "MAJOR BREAKTHROUGH", 0),
                    Triple(stableId, "TRENDING PAPER", 1),
                    Triple(otherId, "MAJOR BREAKTHROUGH", 1),
                    Triple("already-evicted", "MAJOR BREAKTHROUGH", 0)
                ),
                alerts
            )

            assertThrows(SQLiteConstraintException::class.java) {
                db.insertAlert("duplicate", stableId, "MAJOR BREAKTHROUGH", 1)
            }
        }
    }

    @Test
    fun `adding feed health preserves articles and alerts from v2`() {
        helper.createDatabase(HEALTH_DB, 2).use { db ->
            db.insertArticle("saved", "https://example.com/saved", 1, 1, 10)
            db.insertAlert("saved-alert", "saved", "MAJOR BREAKTHROUGH", 0)
        }

        helper.runMigrationsAndValidate(HEALTH_DB, 3, true, MIGRATION_2_3).use { db ->
            db.query("SELECT isSavedOffline, isRead FROM articles WHERE id = 'saved'").use { rows ->
                assertTrue(rows.moveToFirst())
                assertEquals(1, rows.getInt(0))
                assertEquals(1, rows.getInt(1))
            }
            db.query("SELECT articleId FROM breakthrough_alerts WHERE id = 'saved-alert'").use { rows ->
                assertTrue(rows.moveToFirst())
                assertEquals("saved", rows.getString(0))
            }
            db.query("SELECT COUNT(*) FROM feed_health").use { rows ->
                assertTrue(rows.moveToFirst())
                assertEquals(0, rows.getInt(0))
            }
        }
    }

    private fun SupportSQLiteDatabase.insertArticle(
        id: String,
        url: String,
        saved: Int,
        read: Int,
        cachedAt: Long,
        author: String = "Example Staff"
    ) {
        execSQL(
            """
            INSERT INTO articles (id, title, summary, fullContent, technicalInsightsJoined, sourceName,
                sourceDetail, categoryName, complexityName, matchedTopicsJoined, author, url, pdfOrRepoUrl,
                imageUrl, publishedAtEpochMs, popularityScore, commentCount, priorityScore, priorityTierName,
                isBreaking, isTrendingPaper, readTimeMinutes, isSavedOffline, isRead, cachedAtEpochMs)
            VALUES (?, ?, 's', 'body', '', 'TECHCRUNCH', 'Example', 'TOP_STORIES',
                'EXECUTIVE_BRIEF', 'LLMS', ?, ?, NULL, NULL, 0, 0, 0, 50, 'STANDARD_WIRE', 0, 0, 1, ?, ?, ?)
            """.trimIndent(),
            arrayOf<Any>(id, "Fixture $id", author, url, saved, read, cachedAt)
        )
    }

    private fun SupportSQLiteDatabase.insertAlert(id: String, articleId: String, type: String, read: Int) {
        execSQL(
            """
            INSERT INTO breakthrough_alerts (id, articleId, title, message, sourceName, alertType,
                priorityScore, matchedTopicsLabel, triggeredAtEpochMs, isRead)
            VALUES (?, ?, 'Fixture alert', 'Fixture message', 'TC AI', ?, 80, '', 10, ?)
            """.trimIndent(),
            arrayOf<Any>(id, articleId, type, read)
        )
    }

    private companion object {
        const val TEST_DB = "migration-test.db"
        const val HEALTH_DB = "health-migration-test.db"
    }
}
