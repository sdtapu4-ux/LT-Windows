package com.example.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface MailDao {
    @Query("SELECT * FROM mail_accounts ORDER BY createdAtMillis DESC")
    fun observeAccounts(): Flow<List<MailAccountEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: MailAccountEntity)

    @Query("DELETE FROM mail_accounts WHERE id = :id")
    suspend fun deleteAccount(id: String)

    @Query("DELETE FROM mail_messages WHERE accountId = :accountId")
    suspend fun deleteMessagesForAccount(accountId: String)

    @Query("SELECT * FROM mail_messages ORDER BY timestampMillis DESC")
    fun observeMessages(): Flow<List<MailMessageEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessage(message: MailMessageEntity)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMessages(messages: List<MailMessageEntity>)

    @Query("DELETE FROM mail_messages WHERE id = :id")
    suspend fun deleteMessage(id: String)
}

@Dao
interface LocalContactDao {
    @Query("SELECT * FROM local_contacts ORDER BY isFavorite DESC, name ASC")
    fun observeAll(): Flow<List<LocalContactEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(contact: LocalContactEntity)

    @Query("DELETE FROM local_contacts WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface MeetingDao {
    @Query("SELECT * FROM meetings ORDER BY dateIso ASC, timeLabel ASC")
    fun observeAll(): Flow<List<MeetingEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(meeting: MeetingEntity)

    @Query("DELETE FROM meetings WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface MediaProjectDao {
    @Query("SELECT * FROM media_projects ORDER BY updatedAtMillis DESC")
    fun observeAll(): Flow<List<MediaProjectEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(project: MediaProjectEntity)

    @Query("DELETE FROM media_projects WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ScreenshotRecordDao {
    @Query("SELECT * FROM screenshot_records ORDER BY createdAtMillis DESC")
    fun observeAll(): Flow<List<ScreenshotRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(record: ScreenshotRecordEntity)

    @Query("DELETE FROM screenshot_records WHERE id = :id")
    suspend fun deleteById(id: String)
}

@Dao
interface ArchiveHistoryDao {
    @Query("SELECT * FROM archive_history ORDER BY timestampMillis DESC LIMIT 100")
    fun observeRecent(): Flow<List<ArchiveHistoryEntity>>

    @Insert
    suspend fun insert(entry: ArchiveHistoryEntity)

    @Query("DELETE FROM archive_history")
    suspend fun clearAll()
}

@Dao
interface FileComparisonDao {
    @Query("SELECT * FROM file_comparisons ORDER BY timestampMillis DESC LIMIT 100")
    fun observeRecent(): Flow<List<FileComparisonEntity>>

    @Insert
    suspend fun insert(entry: FileComparisonEntity)

    @Query("DELETE FROM file_comparisons")
    suspend fun clearAll()
}

@Dao
interface EducationDao {
    @Query("SELECT * FROM flashcards ORDER BY nextReviewMillis ASC, updatedAtMillis DESC")
    fun observeFlashcards(): Flow<List<FlashcardEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFlashcard(card: FlashcardEntity)

    @Query("DELETE FROM flashcards WHERE id = :id")
    suspend fun deleteFlashcard(id: String)

    @Query("SELECT * FROM quiz_records ORDER BY updatedAtMillis DESC")
    fun observeQuizzes(): Flow<List<QuizRecordEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertQuiz(quiz: QuizRecordEntity)

    @Query("DELETE FROM quiz_records WHERE id = :id")
    suspend fun deleteQuiz(id: String)

    @Query("SELECT * FROM vocab_entries ORDER BY isFavorite DESC, word ASC")
    fun observeVocab(): Flow<List<VocabEntryEntity>>

    @Query("SELECT COUNT(*) FROM vocab_entries")
    suspend fun vocabCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertVocab(entry: VocabEntryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertVocabIgnore(entries: List<VocabEntryEntity>)

    @Query("DELETE FROM vocab_entries WHERE id = :id")
    suspend fun deleteVocab(id: String)

    @Query("SELECT * FROM formula_entries ORDER BY isFavorite DESC, category ASC, title ASC")
    fun observeFormulas(): Flow<List<FormulaEntryEntity>>

    @Query("SELECT COUNT(*) FROM formula_entries")
    suspend fun formulaCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertFormula(entry: FormulaEntryEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFormulasIgnore(entries: List<FormulaEntryEntity>)

    @Query("DELETE FROM formula_entries WHERE id = :id AND isBuiltIn = 0")
    suspend fun deleteCustomFormula(id: String)

    @Query("SELECT * FROM study_sessions ORDER BY timestampMillis DESC LIMIT 200")
    fun observeStudySessions(): Flow<List<StudySessionEntity>>

    @Insert
    suspend fun insertStudySession(session: StudySessionEntity)

    @Query("DELETE FROM study_sessions")
    suspend fun clearStudySessions()

    @Query("SELECT * FROM exams ORDER BY examDateIso ASC")
    fun observeExams(): Flow<List<ExamEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExam(exam: ExamEntity)

    @Query("DELETE FROM exams WHERE id = :id")
    suspend fun deleteExam(id: String)
}

@Dao
interface AutomationDao {
    @Query("SELECT * FROM automation_rules ORDER BY enabled DESC, createdAtMillis DESC")
    fun observeRules(): Flow<List<AutomationRuleEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertRule(rule: AutomationRuleEntity)

    @Query("DELETE FROM automation_rules WHERE id = :id")
    suspend fun deleteRule(id: String)

    @Query("SELECT * FROM automation_logs ORDER BY timestampMillis DESC LIMIT 150")
    fun observeLogs(): Flow<List<AutomationLogEntity>>

    @Insert
    suspend fun insertLog(log: AutomationLogEntity)

    @Query("DELETE FROM automation_logs")
    suspend fun clearLogs()
}

@Dao
interface WorkflowDao {
    @Query("SELECT * FROM workflows ORDER BY isTemplate ASC, updatedAtMillis DESC")
    fun observeWorkflows(): Flow<List<WorkflowEntity>>

    @Query("SELECT COUNT(*) FROM workflows")
    suspend fun workflowCount(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertWorkflow(workflow: WorkflowEntity)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertWorkflowsIgnore(workflows: List<WorkflowEntity>)

    @Query("DELETE FROM workflows WHERE id = :id")
    suspend fun deleteWorkflow(id: String)

    @Query("SELECT * FROM workflow_logs ORDER BY timestampMillis DESC LIMIT 150")
    fun observeLogs(): Flow<List<WorkflowLogEntity>>

    @Insert
    suspend fun insertLog(log: WorkflowLogEntity)

    @Query("DELETE FROM workflow_logs")
    suspend fun clearLogs()
}
