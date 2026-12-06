package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ArticleEntity::class, BreakthroughAlertEntity::class, FeedHealthEntity::class],
    version = 3,
    exportSchema = true
)
abstract class AIWireDatabase : RoomDatabase() {
    abstract fun articleDao(): ArticleDao
    abstract fun alertDao(): AlertDao
    abstract fun feedHealthDao(): FeedHealthDao

    companion object {
        @Volatile
        private var instance: AIWireDatabase? = null

        fun getInstance(context: Context): AIWireDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AIWireDatabase::class.java,
                    "ai_wire_newsroom.db"
                )
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
