package com.example.database

import kotlinx.coroutines.flow.Flow
import java.util.Calendar

class LauncherRoomRepository(private val db: LauncherDatabase) {
    val stickyNotes: Flow<List<StickyNoteEntity>> = db.stickyNoteDao().observeAll()
    val desktopProfiles: Flow<List<DesktopProfileEntity>> = db.desktopProfileDao().observeAll()
    val appUsage: Flow<List<AppUsageEntity>> = db.appUsageDao().observeAll()
    val activityLogs: Flow<List<ActivityLogEntity>> = db.activityLogDao().observeRecent()
    val focusSessions: Flow<List<FocusSessionEntity>> = db.focusSessionDao().observeAll()
    val nearbyTransfers: Flow<List<NearbyTransferEntity>> = db.nearbyTransferDao().observeAll()

    suspend fun upsertStickyNote(note: StickyNoteEntity) = db.stickyNoteDao().upsert(note)
    suspend fun deleteStickyNote(id: String) = db.stickyNoteDao().deleteById(id)
    suspend fun moveStickyNote(id: String, xDp: Float, yDp: Float) =
        db.stickyNoteDao().updatePosition(id, xDp, yDp, System.currentTimeMillis())
    suspend fun setStickyNotePinned(id: String, pinned: Boolean) =
        db.stickyNoteDao().updatePinned(id, pinned, System.currentTimeMillis())

    suspend fun ensureDefaultProfiles() {
        if (db.desktopProfileDao().count() > 0) return
        val defaults = listOf(
            DesktopProfileEntity(
                id = "profile_personal",
                name = "Personal Mode",
                description = "Balanced everyday desktop with Azure Bloom wallpaper.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "BLUE",
                wallpaperPresetId = "azure",
                iconSize = "MEDIUM",
                taskbarAlignment = "CENTER",
                startMenuLayout = "DEFAULT",
                windowOpacity = 0.97f,
            ),
            DesktopProfileEntity(
                id = "profile_study",
                name = "Study Mode",
                description = "Calm light layout tuned for reading, notes & PDFs.",
                isBuiltIn = true,
                themeMode = "LIGHT",
                accentPreset = "EMERALD",
                wallpaperPresetId = "dawn",
                iconSize = "MEDIUM",
                taskbarAlignment = "CENTER",
                startMenuLayout = "MORE_PINS",
                windowOpacity = 0.99f,
            ),
            DesktopProfileEntity(
                id = "profile_work",
                name = "Work Mode",
                description = "Crisp productivity setup with left-aligned taskbar.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "VIOLET",
                wallpaperPresetId = "aurora",
                iconSize = "SMALL",
                taskbarAlignment = "LEFT",
                startMenuLayout = "MORE_PINS",
                windowOpacity = 0.95f,
            ),
            DesktopProfileEntity(
                id = "profile_entertainment",
                name = "Entertainment Mode",
                description = "Vibrant sunset theme with auto-hiding taskbar.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "CORAL",
                wallpaperPresetId = "sunset",
                iconSize = "LARGE",
                taskbarAlignment = "CENTER",
                taskbarAutoHide = true,
                startMenuLayout = "MORE_RECOMMENDATIONS",
                windowOpacity = 0.92f,
            ),
            DesktopProfileEntity(
                id = "profile_gaming",
                name = "Gaming Mode",
                description = "High-contrast dark setup maximizing screen space.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "ROSE",
                wallpaperPresetId = "aurora",
                iconSize = "SMALL",
                taskbarAlignment = "CENTER",
                taskbarAutoHide = true,
                showDesktopClock = false,
                startMenuLayout = "MORE_PINS",
                windowOpacity = 0.90f,
            ),
        )
        db.desktopProfileDao().insertAllIgnore(defaults)
    }

    suspend fun saveProfile(profile: DesktopProfileEntity) = db.desktopProfileDao().upsert(profile)
    suspend fun deleteCustomProfile(id: String) = db.desktopProfileDao().deleteCustom(id)

    suspend fun recordAppLaunch(itemKey: String, label: String) {
        val now = System.currentTimeMillis()
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val existing = db.appUsageDao().getByKey(itemKey)
        val next = existing?.copy(
            label = label,
            launchCount = existing.launchCount + 1,
            lastUsedMillis = now,
            lastHourOfDay = hour,
        ) ?: AppUsageEntity(
            itemKey = itemKey,
            label = label,
            launchCount = 1,
            lastUsedMillis = now,
            lastHourOfDay = hour,
        )
        db.appUsageDao().upsert(next)
    }

    suspend fun setSuggestionHidden(key: String, hidden: Boolean) = db.appUsageDao().setHidden(key, hidden)
    suspend fun setSuggestionPinned(key: String, pinned: Boolean) = db.appUsageDao().setPinned(key, pinned)
    suspend fun clearAppUsage() = db.appUsageDao().clearAll()

    suspend fun logActivity(category: String, title: String, detail: String = "", targetKey: String? = null) {
        db.activityLogDao().insert(
            ActivityLogEntity(category = category, title = title, detail = detail, targetKey = targetKey)
        )
    }

    suspend fun deleteActivity(id: Long) = db.activityLogDao().deleteById(id)
    suspend fun clearActivities() = db.activityLogDao().clearAll()

    suspend fun logFocusSession(durationMinutes: Int, completed: Boolean, startedAt: Long, endedAt: Long) {
        db.focusSessionDao().insert(
            FocusSessionEntity(
                durationMinutes = durationMinutes,
                completed = completed,
                startedAtMillis = startedAt,
                endedAtMillis = endedAt,
            )
        )
    }

    suspend fun clearFocusSessions() = db.focusSessionDao().clearAll()

    suspend fun logNearbyTransfer(direction: String, fileName: String, peerName: String, sizeBytes: Long, status: String) {
        db.nearbyTransferDao().insert(
            NearbyTransferEntity(
                direction = direction,
                fileName = fileName,
                peerName = peerName,
                sizeBytes = sizeBytes,
                status = status,
            )
        )
    }

    suspend fun clearNearbyTransfers() = db.nearbyTransferDao().clearAll()

    // ==================== ULTIMATE EXPERIENCE 2.0 ====================
    val officeDocuments: Flow<List<OfficeDocumentEntity>> = db.officeDocumentDao().observeAll()
    val ebookRecords: Flow<List<EbookRecordEntity>> = db.ebookRecordDao().observeAll()
    val aiConversations: Flow<List<AiConversationEntity>> = db.aiChatDao().observeConversations()
    val studioProjects: Flow<List<StudioProjectEntity>> = db.studioProjectDao().observeAll()
    val gameFavorites: Flow<List<GameFavoriteEntity>> = db.gameFavoriteDao().observeAll()
    val workspaces: Flow<List<WorkspaceEntity>> = db.workspaceDao().observeAll()
    val desktopTimeline: Flow<List<DesktopTimelineEntity>> = db.desktopTimelineDao().observeRecent()
    val diagnosticReports: Flow<List<DiagnosticReportEntity>> = db.diagnosticReportDao().observeAll()

    fun observeAiMessages(convId: String): Flow<List<AiMessageEntity>> = db.aiChatDao().observeMessages(convId)

    suspend fun upsertOfficeDoc(doc: OfficeDocumentEntity) = db.officeDocumentDao().upsert(doc)
    suspend fun deleteOfficeDoc(id: String) = db.officeDocumentDao().deleteById(id)

    suspend fun upsertEbook(book: EbookRecordEntity) = db.ebookRecordDao().upsert(book)
    suspend fun deleteEbook(id: String) = db.ebookRecordDao().deleteById(id)

    suspend fun upsertAiConversation(conv: AiConversationEntity) = db.aiChatDao().upsertConversation(conv)
    suspend fun insertAiMessage(msg: AiMessageEntity) = db.aiChatDao().insertMessage(msg)
    suspend fun deleteAiConversation(convId: String) {
        db.aiChatDao().deleteMessages(convId)
        db.aiChatDao().deleteConversation(convId)
    }

    suspend fun upsertStudioProject(project: StudioProjectEntity) = db.studioProjectDao().upsert(project)
    suspend fun deleteStudioProject(id: String) = db.studioProjectDao().deleteById(id)

    suspend fun upsertGameFavorite(game: GameFavoriteEntity) = db.gameFavoriteDao().upsert(game)

    suspend fun ensureDefaultWorkspaces() {
        if (db.workspaceDao().count() > 0) return
        val defaults = listOf(
            WorkspaceEntity(
                id = "ws_personal",
                name = "Personal",
                description = "Everyday balanced Windows-inspired desktop.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "BLUE",
                wallpaperPresetId = "azure",
                iconSize = "MEDIUM",
                taskbarAlignment = "CENTER",
                windowOpacity = 0.97f,
            ),
            WorkspaceEntity(
                id = "ws_study",
                name = "Study",
                description = "Calm light reading workspace for Writer, PDF & E-books.",
                isBuiltIn = true,
                themeMode = "LIGHT",
                accentPreset = "EMERALD",
                wallpaperPresetId = "dawn",
                iconSize = "MEDIUM",
                taskbarAlignment = "CENTER",
                windowOpacity = 0.99f,
            ),
            WorkspaceEntity(
                id = "ws_work",
                name = "Work",
                description = "Focused office workspace with left-aligned taskbar.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "VIOLET",
                wallpaperPresetId = "aurora",
                iconSize = "SMALL",
                taskbarAlignment = "LEFT",
                windowOpacity = 0.96f,
            ),
            WorkspaceEntity(
                id = "ws_development",
                name = "Development",
                description = "Workspace tailored for Dev Studio, Web Studio & Terminal.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "TEAL",
                wallpaperPresetId = "aurora",
                iconSize = "SMALL",
                taskbarAlignment = "LEFT",
                windowOpacity = 0.95f,
            ),
            WorkspaceEntity(
                id = "ws_entertainment",
                name = "Entertainment",
                description = "Relaxed media setup with auto-hiding taskbar.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "CORAL",
                wallpaperPresetId = "sunset",
                iconSize = "LARGE",
                taskbarAlignment = "CENTER",
                taskbarAutoHide = true,
                windowOpacity = 0.92f,
            ),
            WorkspaceEntity(
                id = "ws_gaming",
                name = "Gaming",
                description = "High-contrast dark launcher setup for LT Game Center.",
                isBuiltIn = true,
                themeMode = "DARK",
                accentPreset = "ROSE",
                wallpaperPresetId = "aurora",
                iconSize = "SMALL",
                taskbarAlignment = "CENTER",
                taskbarAutoHide = true,
                showDesktopClock = false,
                windowOpacity = 0.90f,
            ),
        )
        db.workspaceDao().insertAllIgnore(defaults)
    }

    suspend fun upsertWorkspace(ws: WorkspaceEntity) = db.workspaceDao().upsert(ws)
    suspend fun deleteCustomWorkspace(id: String) = db.workspaceDao().deleteCustom(id)

    suspend fun logTimeline(category: String, title: String, detail: String = "", snapshotJson: String? = null) {
        db.desktopTimelineDao().insert(
            DesktopTimelineEntity(
                category = category,
                title = title,
                detail = detail,
                snapshotJson = snapshotJson,
            )
        )
    }

    suspend fun deleteTimelineItem(id: Long) = db.desktopTimelineDao().deleteById(id)
    suspend fun clearTimeline() = db.desktopTimelineDao().clearAll()

    suspend fun saveDiagnosticReport(summary: String, reportText: String, passed: Int, total: Int) {
        db.diagnosticReportDao().insert(
            DiagnosticReportEntity(
                summary = summary,
                reportText = reportText,
                passedChecks = passed,
                totalChecks = total,
            )
        )
    }

    suspend fun clearDiagnosticReports() = db.diagnosticReportDao().clearAll()

    // ==================== ULTIMATE EXPERIENCE 3.0 ====================
    val vaultFiles: Flow<List<VaultFileEntity>> = db.vaultFileDao().observeAll()
    val backupRecords: Flow<List<BackupRecordEntity>> = db.backupRecordDao().observeAll()
    val plannerTasks: Flow<List<PlannerTaskEntity>> = db.plannerTaskDao().observeAll()
    val habits: Flow<List<HabitEntity>> = db.habitDao().observeHabits()
    val habitCheckins: Flow<List<HabitCheckinEntity>> = db.habitDao().observeAllCheckins()
    val pomodoroSessions: Flow<List<PomodoroSessionEntity>> = db.pomodoroSessionDao().observeAll()
    val desktopWidgets: Flow<List<DesktopWidgetConfigEntity>> = db.desktopWidgetDao().observeAll()
    val windowLayouts: Flow<List<WindowLayoutEntity>> = db.windowLayoutDao().observeAll()
    val diagramProjects: Flow<List<DiagramProjectEntity>> = db.diagramProjectDao().observeAll()
    val mindMapProjects: Flow<List<MindMapProjectEntity>> = db.mindMapProjectDao().observeAll()
    val localServerLogs: Flow<List<LocalServerLogEntity>> = db.localServerLogDao().observeRecent()

    suspend fun upsertVaultFile(file: VaultFileEntity) = db.vaultFileDao().upsert(file)
    suspend fun deleteVaultFile(id: String) = db.vaultFileDao().deleteById(id)

    suspend fun insertBackupRecord(record: BackupRecordEntity) = db.backupRecordDao().insert(record)
    suspend fun deleteBackupRecord(id: Long) = db.backupRecordDao().deleteById(id)

    suspend fun upsertPlannerTask(task: PlannerTaskEntity) = db.plannerTaskDao().upsert(task)
    suspend fun deletePlannerTask(id: String) = db.plannerTaskDao().deleteById(id)

    suspend fun upsertHabit(habit: HabitEntity) = db.habitDao().upsertHabit(habit)
    suspend fun deleteHabit(id: String) {
        db.habitDao().deleteCheckinsForHabit(id)
        db.habitDao().deleteHabit(id)
    }
    suspend fun setHabitCheckin(habitId: String, dateIso: String, completed: Boolean) {
        if (completed) db.habitDao().upsertCheckin(HabitCheckinEntity(habitId, dateIso))
        else db.habitDao().deleteCheckin(habitId, dateIso)
    }

    suspend fun insertPomodoroSession(session: PomodoroSessionEntity) = db.pomodoroSessionDao().insert(session)
    suspend fun clearPomodoroSessions() = db.pomodoroSessionDao().clearAll()

    suspend fun upsertDesktopWidget(widget: DesktopWidgetConfigEntity) = db.desktopWidgetDao().upsert(widget)
    suspend fun deleteDesktopWidget(id: String) = db.desktopWidgetDao().deleteById(id)
    suspend fun clearDesktopWidgets() = db.desktopWidgetDao().clearAll()

    suspend fun upsertWindowLayout(layout: WindowLayoutEntity) = db.windowLayoutDao().upsert(layout)
    suspend fun deleteWindowLayout(id: String) = db.windowLayoutDao().deleteById(id)

    suspend fun upsertDiagramProject(project: DiagramProjectEntity) = db.diagramProjectDao().upsert(project)
    suspend fun deleteDiagramProject(id: String) = db.diagramProjectDao().deleteById(id)

    suspend fun upsertMindMapProject(project: MindMapProjectEntity) = db.mindMapProjectDao().upsert(project)
    suspend fun deleteMindMapProject(id: String) = db.mindMapProjectDao().deleteById(id)

    suspend fun logLocalServer(level: String, message: String) =
        db.localServerLogDao().insert(LocalServerLogEntity(level = level, message = message))
    suspend fun clearLocalServerLogs() = db.localServerLogDao().clearAll()

    // ==================== ULTIMATE EXPERIENCE 4.0 ====================
    val mailAccounts: Flow<List<MailAccountEntity>> = db.mailDao().observeAccounts()
    val mailMessages: Flow<List<MailMessageEntity>> = db.mailDao().observeMessages()
    val localContacts: Flow<List<LocalContactEntity>> = db.localContactDao().observeAll()
    val meetings: Flow<List<MeetingEntity>> = db.meetingDao().observeAll()
    val mediaProjects: Flow<List<MediaProjectEntity>> = db.mediaProjectDao().observeAll()
    val screenshotRecords: Flow<List<ScreenshotRecordEntity>> = db.screenshotRecordDao().observeAll()
    val archiveHistory: Flow<List<ArchiveHistoryEntity>> = db.archiveHistoryDao().observeRecent()
    val fileComparisons: Flow<List<FileComparisonEntity>> = db.fileComparisonDao().observeRecent()
    val flashcards: Flow<List<FlashcardEntity>> = db.educationDao().observeFlashcards()
    val quizzes: Flow<List<QuizRecordEntity>> = db.educationDao().observeQuizzes()
    val vocabEntries: Flow<List<VocabEntryEntity>> = db.educationDao().observeVocab()
    val formulas: Flow<List<FormulaEntryEntity>> = db.educationDao().observeFormulas()
    val studySessions: Flow<List<StudySessionEntity>> = db.educationDao().observeStudySessions()
    val exams: Flow<List<ExamEntity>> = db.educationDao().observeExams()
    val automationRules: Flow<List<AutomationRuleEntity>> = db.automationDao().observeRules()
    val automationLogs: Flow<List<AutomationLogEntity>> = db.automationDao().observeLogs()
    val workflows: Flow<List<WorkflowEntity>> = db.workflowDao().observeWorkflows()
    val workflowLogs: Flow<List<WorkflowLogEntity>> = db.workflowDao().observeLogs()

    suspend fun upsertMailAccount(account: MailAccountEntity) = db.mailDao().upsertAccount(account)
    suspend fun deleteMailAccount(id: String) {
        db.mailDao().deleteMessagesForAccount(id)
        db.mailDao().deleteAccount(id)
    }
    suspend fun upsertMailMessage(msg: MailMessageEntity) = db.mailDao().upsertMessage(msg)
    suspend fun upsertMailMessages(msgs: List<MailMessageEntity>) = db.mailDao().upsertMessages(msgs)
    suspend fun deleteMailMessage(id: String) = db.mailDao().deleteMessage(id)

    suspend fun upsertLocalContact(contact: LocalContactEntity) = db.localContactDao().upsert(contact)
    suspend fun deleteLocalContact(id: String) = db.localContactDao().deleteById(id)

    suspend fun upsertMeeting(meeting: MeetingEntity) = db.meetingDao().upsert(meeting)
    suspend fun deleteMeeting(id: String) = db.meetingDao().deleteById(id)

    suspend fun upsertMediaProject(project: MediaProjectEntity) = db.mediaProjectDao().upsert(project)
    suspend fun deleteMediaProject(id: String) = db.mediaProjectDao().deleteById(id)

    suspend fun upsertScreenshotRecord(record: ScreenshotRecordEntity) = db.screenshotRecordDao().upsert(record)
    suspend fun deleteScreenshotRecord(id: String) = db.screenshotRecordDao().deleteById(id)

    suspend fun insertArchiveHistory(entry: ArchiveHistoryEntity) = db.archiveHistoryDao().insert(entry)
    suspend fun clearArchiveHistory() = db.archiveHistoryDao().clearAll()

    suspend fun insertFileComparison(entry: FileComparisonEntity) = db.fileComparisonDao().insert(entry)
    suspend fun clearFileComparisons() = db.fileComparisonDao().clearAll()

    suspend fun upsertFlashcard(card: FlashcardEntity) = db.educationDao().upsertFlashcard(card)
    suspend fun deleteFlashcard(id: String) = db.educationDao().deleteFlashcard(id)
    suspend fun upsertQuiz(quiz: QuizRecordEntity) = db.educationDao().upsertQuiz(quiz)
    suspend fun deleteQuiz(id: String) = db.educationDao().deleteQuiz(id)
    suspend fun upsertVocab(entry: VocabEntryEntity) = db.educationDao().upsertVocab(entry)
    suspend fun deleteVocab(id: String) = db.educationDao().deleteVocab(id)
    suspend fun upsertFormula(entry: FormulaEntryEntity) = db.educationDao().upsertFormula(entry)
    suspend fun deleteCustomFormula(id: String) = db.educationDao().deleteCustomFormula(id)
    suspend fun insertStudySession(session: StudySessionEntity) = db.educationDao().insertStudySession(session)
    suspend fun clearStudySessions() = db.educationDao().clearStudySessions()
    suspend fun upsertExam(exam: ExamEntity) = db.educationDao().upsertExam(exam)
    suspend fun deleteExam(id: String) = db.educationDao().deleteExam(id)

    suspend fun upsertAutomationRule(rule: AutomationRuleEntity) = db.automationDao().upsertRule(rule)
    suspend fun deleteAutomationRule(id: String) = db.automationDao().deleteRule(id)
    suspend fun insertAutomationLog(log: AutomationLogEntity) = db.automationDao().insertLog(log)
    suspend fun clearAutomationLogs() = db.automationDao().clearLogs()

    suspend fun upsertWorkflow(wf: WorkflowEntity) = db.workflowDao().upsertWorkflow(wf)
    suspend fun deleteWorkflow(id: String) = db.workflowDao().deleteWorkflow(id)
    suspend fun insertWorkflowLog(log: WorkflowLogEntity) = db.workflowDao().insertLog(log)
    suspend fun clearWorkflowLogs() = db.workflowDao().clearLogs()

    suspend fun ensureDefaultEducationSeeds() {
        if (db.educationDao().formulaCount() == 0) {
            db.educationDao().insertFormulasIgnore(
                listOf(
                    FormulaEntryEntity("f_pyth", "Math", "Pythagorean Theorem", "a² + b² = c²", "Right triangle hypotenuse relation.", "length", isBuiltIn = true),
                    FormulaEntryEntity("f_quad", "Math", "Quadratic Formula", "x = (−b ± √(b² − 4ac)) / 2a", "Roots of ax² + bx + c = 0.", "scalar", isBuiltIn = true),
                    FormulaEntryEntity("f_circle", "Math", "Area of Circle", "A = πr²", "Area enclosed by radius r.", "m²", isBuiltIn = true),
                    FormulaEntryEntity("f_newton", "Physics", "Newton's Second Law", "F = m × a", "Net force equals mass times acceleration.", "N (kg·m/s²)", isBuiltIn = true),
                    FormulaEntryEntity("f_ke", "Physics", "Kinetic Energy", "KE = ½mv²", "Energy of a body in motion.", "J (Joules)", isBuiltIn = true),
                    FormulaEntryEntity("f_ohm", "Physics", "Ohm's Law", "V = I × R", "Voltage across an ohmic resistor.", "V (Volts)", isBuiltIn = true),
                    FormulaEntryEntity("f_einstein", "Physics", "Mass-Energy Equivalence", "E = mc²", "Rest energy equivalent to mass m.", "J (Joules)", isBuiltIn = true),
                    FormulaEntryEntity("f_ideal", "Chemistry", "Ideal Gas Law", "PV = nRT", "Pressure, volume, moles & temperature.", "atm·L", isBuiltIn = true),
                    FormulaEntryEntity("f_ph", "Chemistry", "pH Definition", "pH = −log₁₀[H⁺]", "Acidity measure from hydrogen ion molarity.", "unitless", isBuiltIn = true),
                    FormulaEntryEntity("f_molar", "Chemistry", "Molarity", "M = n / V", "Moles of solute per liter of solution.", "mol/L", isBuiltIn = true),
                    FormulaEntryEntity("f_big_o", "CS", "Binary Search Complexity", "O(log₂ n)", "Halves search space each comparison.", "operations", isBuiltIn = true),
                    FormulaEntryEntity("f_shannon", "CS", "Shannon Entropy", "H = −∑ pᵢ log₂(pᵢ)", "Average information per symbol.", "bits", isBuiltIn = true),
                )
            )
        }
        if (db.educationDao().vocabCount() == 0) {
            db.educationDao().insertVocabIgnore(
                listOf(
                    VocabEntryEntity("v_resilient", "Resilient", "adj.", "Able to recover quickly from difficulties.", "Low-memory apps must be resilient to process restarts."),
                    VocabEntryEntity("v_concise", "Concise", "adj.", "Giving a lot of information clearly in few words.", "Write a concise summary before revising the chapter."),
                    VocabEntryEntity("v_pragmatic", "Pragmatic", "adj.", "Dealing with things sensibly and realistically.", "A pragmatic design uses built-in Android APIs first."),
                    VocabEntryEntity("v_ephemeral", "Ephemeral", "adj.", "Lasting for a very short time.", "Cache files are ephemeral and safe to clean up."),
                    VocabEntryEntity("v_lucid", "Lucid", "adj.", "Expressed clearly and easy to understand.", "Her lucid explanation made calculus approachable."),
                    VocabEntryEntity("v_diligent", "Diligent", "adj.", "Showing steady and earnest care in work.", "Diligent daily revision builds lasting memory."),
                )
            )
        }
    }

    suspend fun ensureDefaultWorkflowTemplates(defaultTemplates: List<WorkflowEntity>) {
        if (db.workflowDao().workflowCount() == 0) {
            db.workflowDao().insertWorkflowsIgnore(defaultTemplates)
        }
    }
}
