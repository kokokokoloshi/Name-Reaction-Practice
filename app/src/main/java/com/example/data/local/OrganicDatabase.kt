package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        ReactionEntity::class,
        ReviewProgressEntity::class,
        UserNoteEntity::class,
        QuizRecordEntity::class,
        DailyStudyLogEntity::class,
    ],
    version = 2,
    exportSchema = false,
)
abstract class OrganicDatabase : RoomDatabase() {
    abstract fun reactionDao(): ReactionDao

    companion object {
        @Volatile
        private var instance: OrganicDatabase? = null

        fun getInstance(context: Context): OrganicDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    OrganicDatabase::class.java,
                    "organic_name_cards.db",
                )
                    .fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { instance = it }
            }
        }
    }
}
