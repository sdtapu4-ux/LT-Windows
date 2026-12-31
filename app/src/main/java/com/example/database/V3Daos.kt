package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface VaultFileDao {
    @Query("SELECT * FROM vault_files ORDER BY addedAtMillis DESC")
    fun observeAll(): Flow<List<VaultFileEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: VaultFileEntity)

    @Query("DELETE FROM vault_files WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM vault_files")
    suspend fun clearAll()
}

@Dao
interface BackupRecordDao {
    @Query("SELECT * FROM backup_records ORDER BY createdAtMillis DESC LIMIT 50")
    fun observeAll(): Flow<List<BackupRecordEntity>>

    @Insert
    suspend fun insert(record: BackupRecordEntity)

    @Query("DELETE FROM backup_records WHERE id = :id")
    suspend fun deleteById(id: Long)
}

@Dao
interface PlannerTaskDao {
    @Query("SELECT * FROM planner_tasks ORDER BY isCompleted ASC, dueDateIso ASC, createdAtMillis DESC")
    fun observeAll(): Flow<List<PlannerTaskEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: PlannerTaskEntity)

    @Query("DELETE FROM planner_tasks WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY isArchived ASC, isPaused ASC, createdAtMillis DESC")
    fun observeHabits(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habit_checkins ORDER BY dateIso DESC")
    fun observeAllCheckins(): Flow<List<HabitCheckinEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertHabit(habit: HabitEntity)

    @Query("DELETE FROM habits WHERE id = :id")
    suspend fun deleteHabit(id: String)

    @Query("DELETE FROM habit_checkins WHERE habitId = :habitId")
    suspend fun deleteCheckinsForHabit(habitId: String)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertCheckin(checkin: HabitCheckinEntity)

    @Query("DELETE FROM habit_checkins WHERE habitId = :habitId AND dateIso = :dateIso")
    suspend fun deleteCheckin(habitId: String, dateIso: String)
}

@Dao
interface PomodoroSessionDao {
    @Query("SELECT * FROM pomodoro_sessions ORDER BY endedAtMillis DESC LIMIT 200")
    fun observeAll(): Flow<List<PomodoroSessionEntity>>

    @Insert
    suspend fun insert(session: PomodoroSessionEntity)

    @Query("DELETE FROM pomodoro_sessions")
    suspend fun clearAll()
}

@Dao
interface DesktopWidgetDao {
    @Query("SELECT * FROM desktop_widgets ORDER BY updatedAtMillis ASC")
    fun observeAll(): Flow<List<DesktopWidgetConfigEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(widget: DesktopWidgetConfigEntity)

    @Query("DELETE FROM desktop_widgets WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM desktop_widgets")
    suspend fun clearAll()
}

@Dao
interface WindowLayoutDao {
    @Query("SELECT * FROM window_layouts ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<WindowLayoutEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(layout: WindowLayoutEntity)

    @Query("DELETE FROM window_layouts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface DiagramProjectDao {
    @Query("SELECT * FROM diagram_projects ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<DiagramProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: DiagramProjectEntity)

    @Query("DELETE FROM diagram_projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface MindMapProjectDao {
    @Query("SELECT * FROM mind_map_projects ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<MindMapProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: MindMapProjectEntity)

    @Query("DELETE FROM mind_map_projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface LocalServerLogDao {
    @Query("SELECT * FROM local_server_logs ORDER BY timestampMillis DESC LIMIT 150")
    fun observeRecent(): Flow<List<LocalServerLogEntity>>

    @Insert
    suspend fun insert(log: LocalServerLogEntity)

    @Query("DELETE FROM local_server_logs")
    suspend fun clearAll()
}
