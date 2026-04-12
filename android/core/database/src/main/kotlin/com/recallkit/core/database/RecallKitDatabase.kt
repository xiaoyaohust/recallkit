package com.recallkit.core.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.recallkit.core.database.dao.CardProgressDao
import com.recallkit.core.database.dao.StudySessionDao
import com.recallkit.core.database.model.CardProgressEntity
import com.recallkit.core.database.model.StudySessionEntity

@Database(
    entities = [
        CardProgressEntity::class,
        StudySessionEntity::class,
    ],
    version = 3,
    exportSchema = false,
)
abstract class RecallKitDatabase : RoomDatabase() {
    abstract fun cardProgressDao(): CardProgressDao
    abstract fun studySessionDao(): StudySessionDao

    companion object {
        @Volatile
        private var instance: RecallKitDatabase? = null

        private val Migration1To2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS study_sessions (
                        sessionId TEXT NOT NULL PRIMARY KEY,
                        deckId TEXT,
                        startedAt TEXT NOT NULL,
                        endedAt TEXT,
                        mode TEXT NOT NULL,
                        reviewedCount INTEGER NOT NULL,
                        againCount INTEGER NOT NULL,
                        hardCount INTEGER NOT NULL,
                        goodCount INTEGER NOT NULL
                    )
                    """.trimIndent()
                )
            }
        }

        private val Migration2To3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE card_progress ADD COLUMN isFavorite INTEGER NOT NULL DEFAULT 0")
            }
        }

        fun getInstance(context: Context): RecallKitDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RecallKitDatabase::class.java,
                    "recallkit.db",
                )
                    .addMigrations(Migration1To2, Migration2To3)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
