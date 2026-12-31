package com.example.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        StickyNoteEntity::class,
        DesktopProfileEntity::class,
        AppUsageEntity::class,
        ActivityLogEntity::class,
        FocusSessionEntity::class,
        NearbyTransferEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class LauncherDatabase : RoomDatabase() {
    abstract fun stickyNoteDao(): StickyNoteDao
    abstract fun desktopProfileDao(): DesktopProfileDao
    abstract fun appUsageDao(): AppUsageDao
    abstract fun activityLogDao(): ActivityLogDao
    abstract fun focusSessionDao(): FocusSessionDao
    abstract fun nearbyTransferDao(): NearbyTransferDao

    companion object {
        @Volatile
        private var INSTANCE: LauncherDatabase? = null

        fun getInstance(context: Context): LauncherDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    LauncherDatabase::class.java,
                    "lt_win11_launcher_db",
                ).fallbackToDestructiveMigration(dropAllTables = true)
                    .build()
                    .also { INSTANCE = it }
            }
    }
}
