package com.example.data.local

import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.canonicalizeArticleUrl
import com.example.data.stableArticleId

internal val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE articles ADD COLUMN contentType TEXT NOT NULL DEFAULT 'EXCERPT'")
        db.execSQL("ALTER TABLE articles ADD COLUMN contentHtml TEXT")
        db.execSQL("ALTER TABLE articles ADD COLUMN canonicalUrl TEXT NOT NULL DEFAULT ''")
        db.execSQL("ALTER TABLE articles ADD COLUMN bylineKnown INTEGER NOT NULL DEFAULT 0")
        db.execSQL("ALTER TABLE articles ADD COLUMN licenseId TEXT")
        db.execSQL("ALTER TABLE articles ADD COLUMN licenseUrl TEXT")
        db.execSQL("ALTER TABLE articles ADD COLUMN attributionText TEXT")
        db.execSQL("ALTER TABLE articles ADD COLUMN rightsCheckedAt INTEGER")
        db.execSQL("ALTER TABLE articles ADD COLUMN rightsExpiresAt INTEGER")
        db.execSQL("ALTER TABLE articles ADD COLUMN retrievedAt INTEGER NOT NULL DEFAULT 0")

        db.execSQL(
            """
            CREATE TEMP TABLE article_id_map (
                old_id TEXT NOT NULL PRIMARY KEY,
                new_id TEXT NOT NULL,
                canonical_url TEXT NOT NULL,
                keeper INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX article_id_map_new_id ON article_id_map (new_id)")
        val identities = mutableSetOf<String>()
        db.compileStatement("INSERT INTO article_id_map VALUES (?, ?, ?, ?)").use { map ->
            // Prefer an offline copy when aliases collapse, then prefer the most recent cache.
            db.query(
                """
                SELECT id, sourceName, url FROM articles
                ORDER BY isSavedOffline DESC, cachedAtEpochMs DESC, id
                """.trimIndent()
            ).use { rows ->
                while (rows.moveToNext()) {
                    val oldId = rows.getString(0)
                    val canonical = canonicalizeArticleUrl(rows.getString(2))
                    val newId = if (canonical.isBlank()) oldId else stableArticleId(rows.getString(1), canonical)
                    map.bindString(1, oldId)
                    map.bindString(2, newId)
                    map.bindString(3, canonical)
                    map.bindLong(4, if (identities.add(newId)) 1 else 0)
                    map.executeInsert()
                }
            }
        }

        db.execSQL(
            """
            CREATE TEMP TABLE article_flags AS
            SELECT map.new_id, MAX(articles.isSavedOffline) AS was_saved, MAX(articles.isRead) AS was_read
            FROM articles JOIN article_id_map AS map ON map.old_id = articles.id
            GROUP BY map.new_id
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX article_flags_new_id ON article_flags (new_id)")
        db.execSQL("DELETE FROM articles WHERE id IN (SELECT old_id FROM article_id_map WHERE keeper = 0)")
        db.execSQL(
            """
            UPDATE articles
            SET isSavedOffline = (SELECT was_saved FROM article_flags
                    WHERE new_id = (SELECT new_id FROM article_id_map WHERE old_id = articles.id)),
                isRead = (SELECT was_read FROM article_flags
                    WHERE new_id = (SELECT new_id FROM article_id_map WHERE old_id = articles.id)),
                canonicalUrl = (SELECT canonical_url FROM article_id_map WHERE old_id = articles.id),
                bylineKnown = CASE
                    WHEN trim(author) = '' OR author = sourceDetail || ' Staff'
                        OR (sourceName = 'ARXIV' AND author = 'arXiv Researchers')
                        OR (sourceName = 'HUGGING_FACE' AND author = 'Hugging Face Daily Papers') THEN 0
                    ELSE 1
                END,
                retrievedAt = cachedAtEpochMs,
                id = (SELECT new_id FROM article_id_map WHERE old_id = articles.id)
            """.trimIndent()
        )

        // Keep history for alerts whose articles were already evicted from the v1 cache.
        db.execSQL(
            """
            UPDATE breakthrough_alerts
            SET articleId = COALESCE(
                (SELECT new_id FROM article_id_map WHERE old_id = breakthrough_alerts.articleId),
                articleId
            )
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE TEMP TABLE alert_keepers AS
            SELECT MAX(rowid) AS kept_row, MIN(isRead) AS was_read
            FROM breakthrough_alerts
            GROUP BY articleId, alertType
            """.trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX alert_keepers_row ON alert_keepers (kept_row)")
        db.execSQL("DELETE FROM breakthrough_alerts WHERE rowid NOT IN (SELECT kept_row FROM alert_keepers)")
        db.execSQL(
            """
            UPDATE breakthrough_alerts SET isRead =
                (SELECT was_read FROM alert_keepers WHERE kept_row = breakthrough_alerts.rowid)
            """.trimIndent()
        )
        db.execSQL(
            """
            CREATE UNIQUE INDEX index_breakthrough_alerts_articleId_alertType
            ON breakthrough_alerts (articleId, alertType)
            """.trimIndent()
        )
        db.execSQL("DROP TABLE alert_keepers")
        db.execSQL("DROP TABLE article_flags")
        db.execSQL("DROP TABLE article_id_map")
    }
}
