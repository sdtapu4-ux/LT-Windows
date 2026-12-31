package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface OfficeDocumentDao {
    @Query("SELECT * FROM office_documents ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<OfficeDocumentEntity>>

    @Query("SELECT * FROM office_documents WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): OfficeDocumentEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(doc: OfficeDocumentEntity)

    @Query("DELETE FROM office_documents WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface EbookRecordDao {
    @Query("SELECT * FROM ebook_records ORDER BY lastReadMillis DESC")
    fun observeAll(): Flow<List<EbookRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(book: EbookRecordEntity)

    @Query("DELETE FROM ebook_records WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface AiChatDao {
    @Query("SELECT * FROM ai_conversations ORDER BY updatedAtMillis DESC")
    fun observeConversations(): Flow<List<AiConversationEntity>>

    @Query("SELECT * FROM ai_messages WHERE conversationId = :convId ORDER BY timestampMillis ASC")
    fun observeMessages(convId: String): Flow<List<AiMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertConversation(conv: AiConversationEntity)

    @Insert
    suspend fun insertMessage(msg: AiMessageEntity)

    @Query("DELETE FROM ai_messages WHERE conversationId = :convId")
    suspend fun deleteMessages(convId: String)

    @Query("DELETE FROM ai_conversations WHERE id = :convId")
    suspend fun deleteConversation(convId: String)
}

@Dao
interface StudioProjectDao {
    @Query("SELECT * FROM studio_projects ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<StudioProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: StudioProjectEntity)

    @Query("DELETE FROM studio_projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface GameFavoriteDao {
    @Query("SELECT * FROM game_favorites ORDER BY isFavorite DESC, lastPlayedMillis DESC")
    fun observeAll(): Flow<List<GameFavoriteEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(game: GameFavoriteEntity)
}

@Dao
interface WorkspaceDao {
    @Query("SELECT * FROM workspaces ORDER BY isBuiltIn DESC, name ASC")
    fun observeAll(): Flow<List<WorkspaceEntity>>

    @Query("SELECT COUNT(*) FROM workspaces")
    suspend fun count(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(ws: WorkspaceEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertAllIgnore(list: List<WorkspaceEntity>)

    @Query("DELETE FROM workspaces WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustom(id: String)
}

@Dao
interface DesktopTimelineDao {
    @Query("SELECT * FROM desktop_timeline ORDER BY timestampMillis DESC LIMIT 300")
    fun observeRecent(): Flow<List<DesktopTimelineEntity>>

    @Insert
    suspend fun insert(entry: DesktopTimelineEntity)

    @Query("DELETE FROM desktop_timeline WHERE id = :id")
    suspend fun deleteById(id: Long)

    @Query("DELETE FROM desktop_timeline")
    suspend fun clearAll()
}

@Dao
interface DiagnosticReportDao {
    @Query("SELECT * FROM diagnostic_reports ORDER BY timestampMillis DESC LIMIT 30")
    fun observeAll(): Flow<List<DiagnosticReportEntity>>

    @Insert
    suspend fun insert(report: DiagnosticReportEntity)

    @Query("DELETE FROM diagnostic_reports")
    suspend fun clearAll()
}
