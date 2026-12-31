package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface StickyNoteDao {
    @Query("SELECT * FROM sticky_notes ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<StickyNoteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(note: StickyNoteEntity)

    @Query("DELETE FROM sticky_notes WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("UPDATE sticky_notes SET xDp = :xDp, yDp = :yDp, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updatePosition(id: String, xDp: Float, yDp: Float, updatedAt: Long)

    @Query("UPDATE sticky_notes SET isPinnedToDesktop = :pinned, updatedAtMillis = :updatedAt WHERE id = :id")
    suspend fun updatePinned(id: String, pinned: Boolean, updatedAt: Long)
}

@Dao
interface DesktopProfileDao {
    @Query("SELECT * FROM desktop_profiles ORDER BY isBuiltIn DESC, name ASC")
    fun observeAll(): Flow<List<DesktopProfileEntity>>

    @Query("SELECT COUNT(*) FROM desktop_profiles")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(profile: DesktopProfileEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(profiles: List<DesktopProfileEntity>)

    @Query("DELETE FROM desktop_profiles WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustom(id: String)
}

@Dao
interface AppUsageDao {
    @Query("SELECT * FROM app_usage ORDER BY lastUsedMillis DESC")
    fun observeAll(): Flow<List<AppUsageEntity>>

    @Query("SELECT * FROM app_usage WHERE itemKey = :key LIMIT 1")
    suspend fun getByKey(key: String): AppUsageEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: AppUsageEntity)

    @Query("UPDATE app_usage SET isHiddenSuggestion = :hidden WHERE itemKey = :key")
    suspend fun setHidden(key: String, hidden: Boolean)

    @Query("UPDATE app_usage SET isPinnedSuggestion = :pinned WHERE itemKey = :key")
    suspend fun setPinned(key: String, pinned: Boolean)

    @Query("DELETE FROM app_usage")
    suspend fun clearAll()
}

@Dao
interface ActivityLogDao {
    @Query("SELECT * FROM activity_logs ORDER BY timestampMillis DESC LIMIT 250")
    fun observeRecent(): Flow<List<ActivityLogEntity>>

    @Insert
    suspend fun insert(entry: ActivityLogEntity)

    @Query("DELETE FROM activity_logs WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM activity_logs")
    suspend fun clearAll()
}

@Dao
interface FocusSessionDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAtMillis DESC LIMIT 50")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Insert
    suspend fun insert(session: FocusSessionEntity)

    @Query("DELETE FROM focus_sessions")
    suspend fun clearAll()
}

@Dao
interface NearbyTransferDao {
    @Query("SELECT * FROM nearby_transfers ORDER BY timestampMillis DESC LIMIT 60")
    fun observeAll(): Flow<List<NearbyTransferEntity>>

    @Insert
    suspend fun insert(record: NearbyTransferEntity)

    @Update
    suspend fun update(record: NearbyTransferEntity)

    @Query("DELETE FROM nearby_transfers")
    suspend fun clearAll()
}
