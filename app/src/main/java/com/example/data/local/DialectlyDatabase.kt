package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [TranslationRecordEntity::class],
    version = 1,
    exportSchema = false,
)
abstract class DialectlyDatabase : RoomDatabase() {
    abstract fun translationRecordDao(): TranslationRecordDao

    companion object {
        @Volatile
        private var instance: DialectlyDatabase? = null

        fun getInstance(context: Context): DialectlyDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    DialectlyDatabase::class.java,
                    "dialectly_local.db",
                ).build().also { instance = it }
            }
        }
    }
}
