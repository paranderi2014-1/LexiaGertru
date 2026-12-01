package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        LegalChunkEntity::class,
        OfflineCaseEntity::class,
        OfflineTaskEntity::class,
        OfflineSyncOpEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class LexiaDatabase : RoomDatabase() {
    abstract fun legalChunkDao(): LegalChunkDao
    abstract fun offlineCaseDao(): OfflineCaseDao
    abstract fun offlineTaskDao(): OfflineTaskDao
    abstract fun offlineSyncDao(): OfflineSyncDao

    companion object {
        @Volatile
        private var INSTANCE: LexiaDatabase? = null

        fun getInstance(context: Context): LexiaDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LexiaDatabase::class.java,
                    "lexiapy_offline_vault.db"
                ).build().also { INSTANCE = it }
            }
        }
    }
}
