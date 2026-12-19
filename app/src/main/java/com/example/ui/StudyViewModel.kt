package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.IntentSender
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.ReviseApp
import com.example.data.model.AccentPreset
import com.example.data.model.AppSettings
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.ConfidenceLevel
import com.example.data.model.EnergyLevel
import com.example.data.model.ExamProfile
import com.example.data.model.FontOption
import com.example.data.model.HolidayRange
import com.example.data.model.IntervalPreset
import com.example.data.model.MockTestEntry
import com.example.data.model.NovelBook
import com.example.data.model.ParkingLotNote
import com.example.data.model.PomodoroLogEntry
import com.example.data.model.PyqFrequency
import com.example.data.model.RevisionLog
import com.example.data.model.SavedPlace
import com.example.data.model.StreakThreshold
import com.example.data.model.StudyActivityDay
import com.example.data.model.StudyBlock
import com.example.data.model.StudyBlockType
import com.example.data.model.SubTopicItem
import com.example.data.model.TextSizeOption
import com.example.data.model.TodoTaskItem
import com.example.data.model.WeeklyTimetableRow
import com.example.ui.components.ManualBookDraftPayload
import com.example.ui.components.deleteBookCoverImage
import com.example.ui.components.saveBookCoverImage
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import com.example.data.model.OcrTrainingProfile
import com.example.data.remote.OnlineBookSearchService
import com.example.domain.SpacedRepetitionEngine
import com.example.domain.StreakSummary
import com.example.export.ExportManager
import com.example.ocr.ParsedTocChapter
import com.example.pdf.PdfManager
import com.example.sync.DriveAuthState
import com.example.sync.DriveBackupWorker
import com.example.sync.GoogleDriveSyncManager
import com.example.system.StudyNotificationHelper
import com.example.system.StudyWidgetProvider
import android.util.Log
import com.example.ai.OfflineVoiceAssistant
import com.example.ai.VoiceAssistantAction
import com.example.ai.VoiceAssistantResult
import com.example.ai.VoiceAssistantUiState
import com.example.ai.VoicePageContext
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class MainTab(val label: String) {
    TODAY("Today"),
    TASKS("Tasks"),
    BOOKS("Books"),
    POMODORO("Focus"),
    SCAN("Scan ToC"),
    NOVELS("Novels"),
    STATS("Stats")
}

data class UndoSnapshot(
    val message: String,
    val restoreAction: suspend () -> Unit
)

data class StudyUiState(
    val settings: AppSettings = AppSettings(),
    val examProfiles: List<ExamProfile> = emptyList(),
    val activeExamProfile: ExamProfile? = null,
    val books: List<Book> = emptyList(),
    val chapters: List<Chapter> = emptyList(),
    val recycleBinBooks: List<Book> = emptyList(),
    val recycleBinChapters: List<Chapter> = emptyList(),
    val revisionLogs: List<RevisionLog> = emptyList(),
    val mockTests: List<MockTestEntry> = emptyList(),
    val activityDays: List<StudyActivityDay> = emptyList(),
    val novels: List<NovelBook> = emptyList(),
    val studyBlocks: List<StudyBlock> = emptyList(),
    val parkingLotNotes: List<ParkingLotNote> = emptyList(),
    val streakSummary: StreakSummary = StreakSummary(0, 0, 1, false, emptyList()),
    val overdueChapters: List<Chapter> = emptyList(),
    val dueTodayChapters: List<Chapter> = emptyList(),
    val upcomingChapters: List<Chapter> = emptyList(),
    val selectedBookId: String? = null,
    val selectedChapterId: String? = null,
    val activeTab: MainTab = MainTab.TODAY,
    val searchQuery: String = "",
    val focusRunning: Boolean = false,
    val focusSecondsElapsed: Long = 0L,
    val focusTargetChapterId: String? = null,
    val focusPomodoroTargetSeconds: Long = 25 * 60L,
    val isPomodoroMode: Boolean = true,
    val focusPhase: FocusTimerPhase = FocusTimerPhase.FOCUS,
    val breakSecondsRemaining: Long = 0L,
    val breakNovelId: String? = null,
    val isSyncingDrive: Boolean = false,
    val toastMessage: String? = null,
    val undoSnapshot: UndoSnapshot? = null,
    val pendingDriveResolution: IntentSender? = null,
    val appUnlocked: Boolean = true,
    val pendingSharedMapText: String? = null
)

private data class TimerAndNavState(
    val selectedBookId: String? = null,
    val selectedChapterId: String? = null,
    val activeTab: MainTab = MainTab.TODAY,
    val searchQuery: String = "",
    val focusRunning: Boolean = false,
    val focusSecondsElapsed: Long = 0L,
    val focusTargetChapterId: String? = null,
    val focusPomodoroTargetSeconds: Long = 25 * 60L,
    val isPomodoroMode: Boolean = true,
    val focusPhase: FocusTimerPhase = FocusTimerPhase.FOCUS,
    val breakSecondsRemaining: Long = 0L,
    val breakNovelId: String? = null,
    val isSyncingDrive: Boolean = false,
    val toastMessage: String? = null,
    val undoSnapshot: UndoSnapshot? = null,
    val pendingDriveResolution: IntentSender? = null,
    val appUnlocked: Boolean = true,
    val pendingSharedMapText: String? = null
)

enum class FocusTimerPhase(val label: String, val defaultMinutes: Int) {
    FOCUS("Focus", 25),
    SHORT_BREAK("Short Break", 5),
    LONG_BREAK("Long Break", 15),
    STOPWATCH("Stopwatch", 0)
}

class StudyViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ReviseApp
    private val repo = app.repository
    private val driveSync = GoogleDriveSyncManager(application, repo)

    private val localUi = MutableStateFlow(TimerAndNavState())
    private val voiceAssistant by lazy { OfflineVoiceAssistant() }
    private val _voiceAssistantState = MutableStateFlow<VoiceAssistantUiState>(VoiceAssistantUiState.Idle)
    val voiceAssistantState: StateFlow<VoiceAssistantUiState> = _voiceAssistantState.asStateFlow()
    private var focusTimerJob: Job? = null
    private var breakTimerJob: Job? = null
    private var undoJob: Job? = null
    private var lockChecked = false
    private var initialTabRestored = false

    val uiState: StateFlow<StudyUiState> = combine(
        combine(
            repo.settingsFlow,
            repo.examProfilesFlow,
            repo.booksFlow,
            repo.chaptersFlow,
            repo.activityDaysFlow
        ) { settings, profiles, books, chapters, days ->
            listOf(settings, profiles, books, chapters, days)
        },
        combine(
            repo.revisionLogsFlow,
            repo.mockTestsFlow,
            repo.novelsFlow,
            repo.studyBlocksFlow,
            repo.parkingLotFlow
        ) { logs, mocks, novels, blocks, notes ->
            listOf(logs, mocks, novels, blocks, notes)
        },
        combine(
            repo.recycleBinBooksFlow,
            repo.recycleBinChaptersFlow,
            localUi
        ) { binBooks, binChapters, local ->
            Triple(binBooks, binChapters, local)
        }
    ) { core, extra, tail ->
        @Suppress("UNCHECKED_CAST")
        val settings = core[0] as AppSettings
        @Suppress("UNCHECKED_CAST")
        val profiles = core[1] as List<ExamProfile>
        @Suppress("UNCHECKED_CAST")
        val allBooks = core[2] as List<Book>
        @Suppress("UNCHECKED_CAST")
        val allChapters = core[3] as List<Chapter>
        @Suppress("UNCHECKED_CAST")
        val days = core[4] as List<StudyActivityDay>

        @Suppress("UNCHECKED_CAST")
        val logs = extra[0] as List<RevisionLog>
        @Suppress("UNCHECKED_CAST")
        val mocks = extra[1] as List<MockTestEntry>
        @Suppress("UNCHECKED_CAST")
        val novels = extra[2] as List<NovelBook>
        @Suppress("UNCHECKED_CAST")
        val blocks = extra[3] as List<StudyBlock>
        @Suppress("UNCHECKED_CAST")
        val notes = extra[4] as List<ParkingLotNote>

        val (binBooks, binChapters, local) = tail

        if (!lockChecked) {
            lockChecked = true
            localUi.update { it.copy(appUnlocked = true) }
        }
        if (!initialTabRestored) {
            initialTabRestored = true
            if (settings.rememberLastTab) {
                val restoredTab = runCatching { MainTab.valueOf(settings.lastActiveTab) }.getOrDefault(MainTab.TODAY)
                val safeTab = when {
                    restoredTab == MainTab.SCAN -> MainTab.BOOKS
                    restoredTab == MainTab.NOVELS && !settings.enableNovelsSection -> MainTab.TODAY
                    restoredTab == MainTab.TASKS && !settings.enableTasksTab -> MainTab.TODAY
                    else -> restoredTab
                }
                if (safeTab != local.activeTab) {
                    localUi.update { it.copy(activeTab = safeTab) }
                }
            }
        }

        val activeProfile = profiles.firstOrNull { it.id == settings.activeExamProfileId && !it.isArchived }
            ?: profiles.firstOrNull { !it.isArchived }
            ?: profiles.firstOrNull()

        val activeProfileId = activeProfile?.id
        val scopedBooks = allBooks.filter { it.examProfileId == null || it.examProfileId == activeProfileId }
        val scopedBookIds = scopedBooks.map { it.id }.toSet()
        val scopedChapters = allChapters.filter { it.bookId in scopedBookIds }

        val today = SpacedRepetitionEngine.todayEpochDay()
        val filteredForExamLock = scopedChapters.filter { ch ->
            val passLock = !settings.examWeekLockMode || ch.isHighYield || ch.isWeakPinned || ch.mistakeTag.isNotBlank() || ch.nextRevisionAtEpochDay != null
            val passHighYield = !settings.highYieldOnly || ch.isHighYield
            passLock && passHighYield
        }

        val overdue = filteredForExamLock.filter {
            it.status != ChapterStatus.MASTERED && it.nextRevisionAtEpochDay != null && it.nextRevisionAtEpochDay < today
        }
        val rawDueToday = filteredForExamLock.filter {
            it.status != ChapterStatus.MASTERED && it.nextRevisionAtEpochDay != null && it.nextRevisionAtEpochDay == today
        }
        val cappedDueToday = applyBurnoutCap(rawDueToday, settings, scopedBooks)
        val orderedDueToday = if (settings.interleavedQueue) interleaveBySubject(cappedDueToday, scopedBooks) else cappedDueToday
        val upcoming = filteredForExamLock.filter {
            it.status != ChapterStatus.MASTERED && it.nextRevisionAtEpochDay != null && it.nextRevisionAtEpochDay > today
        }.sortedBy { it.nextRevisionAtEpochDay }

        val streak = SpacedRepetitionEngine.computeStreaks(days, settings, today)

        StudyUiState(
            settings = settings,
            examProfiles = profiles,
            activeExamProfile = activeProfile,
            books = scopedBooks,
            chapters = scopedChapters,
            recycleBinBooks = binBooks,
            recycleBinChapters = binChapters,
            revisionLogs = logs,
            mockTests = mocks,
            activityDays = days,
            novels = novels,
            studyBlocks = blocks,
            parkingLotNotes = notes,
            streakSummary = streak,
            overdueChapters = overdue,
            dueTodayChapters = orderedDueToday,
            upcomingChapters = upcoming,
            selectedBookId = local.selectedBookId,
            selectedChapterId = local.selectedChapterId,
            activeTab = local.activeTab,
            searchQuery = local.searchQuery,
            focusRunning = local.focusRunning,
            focusSecondsElapsed = local.focusSecondsElapsed,
            focusTargetChapterId = local.focusTargetChapterId ?: settings.activeFocusChapterId,
            focusPomodoroTargetSeconds = local.focusPomodoroTargetSeconds,
            isPomodoroMode = local.isPomodoroMode,
            focusPhase = local.focusPhase,
            breakSecondsRemaining = local.breakSecondsRemaining,
            breakNovelId = local.breakNovelId,
            isSyncingDrive = local.isSyncingDrive,
            toastMessage = local.toastMessage,
            undoSnapshot = local.undoSnapshot,
            pendingDriveResolution = local.pendingDriveResolution,
            appUnlocked = local.appUnlocked,
            pendingSharedMapText = local.pendingSharedMapText
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), StudyUiState())

    private fun applyBurnoutCap(due: List<Chapter>, settings: AppSettings, books: List<Book>): List<Chapter> {
        val cap = settings.dailyRevisionCap.coerceAtLeast(1)
        if (due.size <= cap) return due
        return due.sortedWith(
            compareByDescending<Chapter> { it.isWeakPinned }
                .thenByDescending { it.isHighYield }
                .thenBy { it.revisionStep }
        ).take(cap)
    }

    private fun interleaveBySubject(chapters: List<Chapter>, books: List<Book>): List<Chapter> {
        val subjectByBook = books.associate { it.id to it.subject }
        val grouped = chapters.groupBy { subjectByBook[it.bookId] ?: "General" }.values.map { it.toMutableList() }.toMutableList()
        val result = mutableListOf<Chapter>()
        while (grouped.any { it.isNotEmpty() }) {
            for (bucket in grouped) {
                if (bucket.isNotEmpty()) result.add(bucket.removeAt(0))
            }
        }
        return result
    }

    fun selectTab(tab: MainTab) {
        localUi.update { it.copy(activeTab = tab) }
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                if (s.lastActiveTab == tab.name) s else s.copy(lastActiveTab = tab.name)
            }
        }
    }

    fun selectBook(bookId: String?) {
        localUi.update { it.copy(selectedBookId = bookId) }
        if (bookId != null) {
            markBookAccessed(bookId)
        }
    }

    fun markBookAccessed(bookId: String) {
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                s.copy(bookLastAccessedAt = s.bookLastAccessedAt + (bookId to now))
            }
        }
    }

    fun markNovelAccessed(novelId: String) {
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                s.copy(novelLastAccessedAt = s.novelLastAccessedAt + (novelId to now))
            }
        }
    }

    fun selectChapter(chapterId: String?) {
        localUi.update { it.copy(selectedChapterId = chapterId) }
    }

    fun updateSearchQuery(query: String) {
        localUi.update { it.copy(searchQuery = query) }
    }

    fun unlockApp() {
        localUi.update { it.copy(appUnlocked = true) }
    }

    fun showToast(msg: String) {
        localUi.update { it.copy(toastMessage = msg) }
    }

    fun clearToast() {
        localUi.update { it.copy(toastMessage = null) }
    }

    private fun postUndo(message: String, restore: suspend () -> Unit) {
        undoJob?.cancel()
        localUi.update { it.copy(undoSnapshot = UndoSnapshot(message, restore)) }
        undoJob = viewModelScope.launch {
            delay(5000)
            localUi.update { it.copy(undoSnapshot = null) }
        }
    }

    fun triggerUndo() {
        val snap = localUi.value.undoSnapshot ?: return
        undoJob?.cancel()
        localUi.update { it.copy(undoSnapshot = null) }
        viewModelScope.launch {
            snap.restoreAction()
            showToast("Undid: ${snap.message}")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    // Book & Chapter CRUD
    fun addBookWithChapters(
        title: String,
        subject: String,
        examTier: String,
        paper: String,
        seriesName: String,
        volumeNumber: Int,
        deadlineEpochDay: Long?,
        sharedAcrossExams: Boolean,
        pdfUri: String?,
        pdfUrl: String?,
        parsedChapters: List<ParsedTocChapter>,
        coverImageUri: Uri? = null
    ) {
        viewModelScope.launch {
            val activeId = uiState.value.activeExamProfile?.id
            val bookId = UUID.randomUUID().toString()
            val book = Book(
                id = bookId,
                examProfileId = if (sharedAcrossExams) null else activeId,
                subject = subject.ifBlank { "General" },
                examTier = examTier,
                paper = paper,
                title = title.ifBlank { "Untitled Book" },
                seriesName = seriesName,
                volumeNumber = volumeNumber,
                startDateEpochDay = SpacedRepetitionEngine.todayEpochDay(),
                deadlineEpochDay = deadlineEpochDay,
                pdfUri = pdfUri,
                pdfUrl = pdfUrl,
                totalPages = parsedChapters.maxOfOrNull { it.endPage } ?: 0
            )
            repo.upsertBook(book)
            if (coverImageUri != null) {
                val savedPath = saveBookCoverImage(app, bookId, coverImageUri)
                if (savedPath != null) {
                    repo.settingsStore.updateSettings { s ->
                        s.copy(bookCoverPaths = s.bookCoverPaths + (bookId to savedPath))
                    }
                }
            }
            val chapters = parsedChapters.mapIndexed { index, item ->
                Chapter(
                    id = UUID.randomUUID().toString(),
                    bookId = bookId,
                    orderIndex = index,
                    title = item.title,
                    startPage = item.startPage,
                    endPage = item.endPage,
                    pdfStartPage = item.startPage
                )
            }
            if (chapters.isNotEmpty()) repo.upsertChapters(chapters)
            localUi.update { it.copy(selectedBookId = bookId, activeTab = MainTab.BOOKS) }
            showToast("Saved ${book.title} (${chapters.size} chapters)")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun addManualBookWithChapters(payload: ManualBookDraftPayload) {
        viewModelScope.launch {
            val activeId = uiState.value.activeExamProfile?.id
            val bookId = UUID.randomUUID().toString()
            val today = SpacedRepetitionEngine.todayEpochDay()
            val settings = uiState.value.settings
            val maxChapterEnd = payload.chapters.maxOfOrNull { it.endPage.toIntOrNull() ?: 0 } ?: 0
            val book = Book(
                id = bookId,
                examProfileId = if (payload.sharedAcrossExams) null else activeId,
                subject = payload.subject.ifBlank { "General" },
                examTier = payload.examTier,
                paper = payload.paper,
                title = payload.title.ifBlank { "Untitled Book" },
                seriesName = payload.seriesName,
                volumeNumber = payload.volumeNumber,
                startDateEpochDay = payload.startDateEpochDay,
                deadlineEpochDay = payload.finishDateEpochDay,
                pdfUri = payload.pdfUri,
                pdfUrl = payload.pdfUrl,
                totalPages = if (payload.totalPages > 0) payload.totalPages else maxChapterEnd
            )
            repo.upsertBook(book)

            val savedCoverPath = payload.coverUri?.let { saveBookCoverImage(app, bookId, it) }
                ?: payload.remoteCoverUrl?.takeIf { it.isNotBlank() }?.let { url ->
                    OnlineBookSearchService.downloadCoverToLocalFile(app, bookId, url)
                }
            repo.settingsStore.updateSettings { s ->
                s.copy(
                    bookCoverPaths = if (savedCoverPath != null) s.bookCoverPaths + (bookId to savedCoverPath) else s.bookCoverPaths,
                    bookEditions = if (payload.edition.isNotBlank()) s.bookEditions + (bookId to payload.edition) else s.bookEditions,
                    bookNotes = if (payload.bookNotes.isNotBlank()) s.bookNotes + (bookId to payload.bookNotes) else s.bookNotes
                )
            }

            val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
            val subTopicListAdapter = moshi.adapter<List<SubTopicItem>>(
                Types.newParameterizedType(List::class.java, SubTopicItem::class.java)
            )
            val firstIntervalDays = SpacedRepetitionEngine.activeIntervals(settings).firstOrNull()?.toLong() ?: 1L

            val chapters = payload.chapters.mapIndexed { index, draft ->
                val rawStart = draft.startPage.toIntOrNull() ?: 0
                val rawEnd = draft.endPage.toIntOrNull() ?: 0
                val startPg = if (rawStart > 0) rawStart else 0
                val endPg = when {
                    startPg <= 0 -> 0
                    rawEnd >= startPg -> rawEnd
                    else -> startPg
                }
                val finishedDay = if (draft.isFinished) {
                    if (draft.autoFinishDate) today else (draft.finishEpochDay ?: today)
                } else null
                val finishedMillis = finishedDay?.let { it * 86_400_000L }

                val subTopics = mutableListOf<SubTopicItem>()
                val topicLabel = draft.topic.trim()
                val parentId = if (topicLabel.isNotBlank()) {
                    val id = UUID.randomUUID().toString()
                    subTopics.add(SubTopicItem(id = id, title = topicLabel, isDone = draft.isFinished, parentId = null))
                    id
                } else null

                draft.subTopic.split(",")
                    .map { it.trim() }
                    .filter { it.isNotBlank() }
                    .forEach { st ->
                        subTopics.add(
                            SubTopicItem(
                                id = UUID.randomUUID().toString(),
                                title = st,
                                isDone = draft.isFinished,
                                parentId = parentId
                            )
                        )
                    }

                Chapter(
                    id = UUID.randomUUID().toString(),
                    bookId = bookId,
                    orderIndex = index,
                    title = draft.title.trim().ifBlank { "Chapter ${index + 1}" },
                    startPage = startPg,
                    endPage = endPg,
                    pdfStartPage = startPg,
                    startDateEpochDay = payload.startDateEpochDay,
                    deadlineEpochDay = payload.finishDateEpochDay,
                    status = if (draft.isFinished) ChapterStatus.READ else ChapterStatus.UNREAD,
                    completedReadAt = finishedMillis,
                    nextRevisionAtEpochDay = finishedDay?.let { it + firstIntervalDays },
                    notes = draft.notes.trim(),
                    subTopicsJson = if (subTopics.isNotEmpty()) subTopicListAdapter.toJson(subTopics) else "[]"
                )
            }
            if (chapters.isNotEmpty()) repo.upsertChapters(chapters)
            localUi.update { it.copy(selectedBookId = bookId, activeTab = MainTab.BOOKS) }
            showToast("Saved ${book.title} (${chapters.size} chapters)")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun updateBookFull(updatedBook: Book, edition: String, notes: String) {
        viewModelScope.launch {
            repo.upsertBook(updatedBook)
            repo.settingsStore.updateSettings { s ->
                s.copy(
                    bookEditions = if (edition.isNotBlank()) s.bookEditions + (updatedBook.id to edition) else s.bookEditions - updatedBook.id,
                    bookNotes = if (notes.isNotBlank()) s.bookNotes + (updatedBook.id to notes) else s.bookNotes - updatedBook.id
                )
            }
            showToast("Updated '${updatedBook.title}'")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun shiftUnfinishedToTomorrow() {
        val today = SpacedRepetitionEngine.todayEpochDay()
        val ids = (uiState.value.overdueChapters + uiState.value.dueTodayChapters).map { it.id }.toSet()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val count = repo.shiftChaptersToEpochDay(ids, today + 1L)
            showToast("Shifted $count unfinished item${if (count == 1) "" else "s"} to Tomorrow")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun shiftUnfinishedToNextSunday() {
        val nextSun = SpacedRepetitionEngine.nextSundayEpochDay()
        val ids = (uiState.value.overdueChapters + uiState.value.dueTodayChapters).map { it.id }.toSet()
        if (ids.isEmpty()) return
        viewModelScope.launch {
            val count = repo.shiftChaptersToEpochDay(ids, nextSun)
            val label = SpacedRepetitionEngine.formatEpochDayShort(nextSun)
            showToast("Shifted $count unfinished item${if (count == 1) "" else "s"} to Sunday ($label)")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun saveOcrTrainingProfile(profile: OcrTrainingProfile, learnedNoiseTokens: List<String>) {
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                val others = s.ocrTrainingProfiles.filterNot { it.id == profile.id || it.name.equals(profile.name, ignoreCase = true) }
                val mergedNoise = (s.ocrNoiseTokens + learnedNoiseTokens.map { it.trim() }.filter { it.length in 3..60 }).distinct().take(80)
                s.copy(
                    ocrTrainingProfiles = (others + profile).sortedByDescending { it.updatedAt },
                    ocrNoiseTokens = mergedNoise
                )
            }
            showToast("Saved OCR pattern '${profile.name}'")
        }
    }

    fun deleteOcrTrainingProfile(profileId: String) {
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                s.copy(ocrTrainingProfiles = s.ocrTrainingProfiles.filterNot { it.id == profileId })
            }
        }
    }

    fun permanentlyDeleteBook(book: Book) {
        viewModelScope.launch {
            repo.hardDeleteBook(book.id)
            showToast("Permanently deleted '${book.title}'")
        }
    }

    fun permanentlyDeleteChapter(chapter: Chapter) {
        viewModelScope.launch {
            repo.hardDeleteChapter(chapter.id)
            showToast("Permanently deleted '${chapter.title}'")
        }
    }

    fun restoreAllFromRecycleBin() {
        viewModelScope.launch {
            repo.restoreAllFromBin()
            showToast("Restored all items from Recycle Bin")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun emptyRecycleBin() {
        viewModelScope.launch {
            repo.emptyRecycleBin()
            showToast("Recycle Bin emptied")
        }
    }

    fun updateBook(book: Book) {
        viewModelScope.launch {
            repo.upsertBook(book)
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun deleteBookWithUndo(book: Book) {
        viewModelScope.launch {
            repo.softDeleteBook(book)
            if (localUi.value.selectedBookId == book.id) {
                localUi.update { it.copy(selectedBookId = null, selectedChapterId = null) }
            }
            postUndo("Deleted ${book.title}") { repo.restoreBook(book) }
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun restoreBookFromBin(book: Book) {
        viewModelScope.launch {
            repo.restoreBook(book)
            showToast("Restored ${book.title}")
        }
    }

    fun addSingleChapter(bookId: String, title: String, startPage: Int, endPage: Int, isHighYield: Boolean, energy: EnergyLevel) {
        viewModelScope.launch {
            val existingCount = uiState.value.chapters.count { it.bookId == bookId }
            val safeStart = startPage.coerceAtLeast(0)
            val safeEnd = if (safeStart > 0) endPage.coerceAtLeast(safeStart) else 0
            val ch = Chapter(
                id = UUID.randomUUID().toString(),
                bookId = bookId,
                orderIndex = existingCount,
                title = title,
                startPage = safeStart,
                endPage = safeEnd,
                pdfStartPage = safeStart,
                isHighYield = isHighYield,
                energyLevel = energy
            )
            repo.upsertChapter(ch)
            markBookAccessed(bookId)
            showToast("Added chapter: $title")
        }
    }

    fun addBulkChaptersToBook(
        bookId: String,
        items: List<com.example.data.remote.OnlineTocChapter>,
        energy: EnergyLevel = EnergyLevel.MEDIUM
    ) {
        if (items.isEmpty()) return
        viewModelScope.launch {
            val baseIndex = uiState.value.chapters.count { it.bookId == bookId }
            val created = items.mapIndexed { idx, toc ->
                val safeStart = toc.startPage.coerceAtLeast(0)
                val safeEnd = if (safeStart > 0) toc.endPage.coerceAtLeast(safeStart) else 0
                Chapter(
                    id = UUID.randomUUID().toString(),
                    bookId = bookId,
                    orderIndex = baseIndex + idx,
                    title = toc.title.trim(),
                    startPage = safeStart,
                    endPage = safeEnd,
                    pdfStartPage = safeStart,
                    energyLevel = energy
                )
            }
            created.forEach { repo.upsertChapter(it) }
            markBookAccessed(bookId)
            showToast("Added ${created.size} chapters")
        }
    }

    fun updateChapter(chapter: Chapter) {
        viewModelScope.launch {
            repo.upsertChapter(chapter)
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun deleteChapterWithUndo(chapter: Chapter) {
        viewModelScope.launch {
            repo.softDeleteChapter(chapter)
            if (localUi.value.selectedChapterId == chapter.id) {
                localUi.update { it.copy(selectedChapterId = null) }
            }
            postUndo("Moved '${chapter.title}' to Recycle Bin") { repo.restoreChapter(chapter) }
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun restoreChapterFromBin(chapter: Chapter) {
        viewModelScope.launch {
            repo.restoreChapter(chapter)
            showToast("Restored ${chapter.title}")
        }
    }

    fun markChapterRead(chapter: Chapter) {
        val before = chapter
        viewModelScope.launch {
            repo.markChapterRead(chapter)
            postUndo("Marked '${chapter.title}' Read") { repo.upsertChapter(before) }
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun logRevision(chapter: Chapter, confidence: ConfidenceLevel, score1To10: Int? = null, mistakeTag: String? = null) {
        val before = chapter
        viewModelScope.launch {
            repo.logRevision(chapter, confidence, score1To10, mistakeTag)
            postUndo("Logged ${confidence.label} for '${chapter.title}'") { repo.upsertChapter(before) }
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun snoozeChapter(chapter: Chapter, days: Long = 1L) {
        val before = chapter
        viewModelScope.launch {
            repo.snoozeChapter(chapter, days)
            postUndo("Snoozed '${chapter.title}' +${days}d") { repo.upsertChapter(before) }
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun toggleChapterMilestone(chapter: Chapter, milestone: ChapterStatus) {
        val before = chapter
        val now = System.currentTimeMillis()
        val today = SpacedRepetitionEngine.todayEpochDay()
        val settings = uiState.value.settings
        val intervals = SpacedRepetitionEngine.activeIntervals(settings)
        val updated = when (milestone) {
            ChapterStatus.READING -> {
                if (chapter.status == ChapterStatus.READING) {
                    chapter.copy(status = ChapterStatus.UNREAD, updatedAt = now)
                } else {
                    chapter.copy(
                        status = ChapterStatus.READING,
                        startDateEpochDay = chapter.startDateEpochDay ?: today,
                        updatedAt = now
                    )
                }
            }
            ChapterStatus.READ -> {
                if (chapter.completedReadAt != null) {
                    chapter.copy(
                        status = ChapterStatus.UNREAD,
                        completedReadAt = null,
                        rev1DoneAt = null,
                        rev2DoneAt = null,
                        rev3DoneAt = null,
                        revisionStep = 0,
                        nextRevisionAtEpochDay = null,
                        updatedAt = now
                    )
                } else {
                    SpacedRepetitionEngine.markRead(chapter, settings, today)
                }
            }
            ChapterStatus.REV_1 -> {
                if (chapter.rev1DoneAt != null) {
                    chapter.copy(
                        status = ChapterStatus.READ,
                        rev1DoneAt = null,
                        rev2DoneAt = null,
                        rev3DoneAt = null,
                        revisionStep = 0,
                        nextRevisionAtEpochDay = SpacedRepetitionEngine.adjustForHolidays(today + (intervals.getOrElse(0) { 1 }), settings),
                        updatedAt = now
                    )
                } else {
                    chapter.copy(
                        status = ChapterStatus.REV_1,
                        startDateEpochDay = chapter.startDateEpochDay ?: today,
                        completedReadAt = chapter.completedReadAt ?: now,
                        rev1DoneAt = now,
                        revisionStep = 1,
                        nextRevisionAtEpochDay = SpacedRepetitionEngine.adjustForHolidays(today + (intervals.getOrElse(1) { 4 }), settings),
                        isWeakPinned = false,
                        updatedAt = now
                    )
                }
            }
            ChapterStatus.REV_2 -> {
                if (chapter.rev2DoneAt != null) {
                    chapter.copy(
                        status = ChapterStatus.REV_1,
                        rev2DoneAt = null,
                        rev3DoneAt = null,
                        revisionStep = 1,
                        nextRevisionAtEpochDay = SpacedRepetitionEngine.adjustForHolidays(today + (intervals.getOrElse(1) { 4 }), settings),
                        updatedAt = now
                    )
                } else {
                    chapter.copy(
                        status = ChapterStatus.REV_2,
                        startDateEpochDay = chapter.startDateEpochDay ?: today,
                        completedReadAt = chapter.completedReadAt ?: now,
                        rev1DoneAt = chapter.rev1DoneAt ?: now,
                        rev2DoneAt = now,
                        revisionStep = 2,
                        nextRevisionAtEpochDay = SpacedRepetitionEngine.adjustForHolidays(today + (intervals.getOrElse(2) { 7 }), settings),
                        isWeakPinned = false,
                        updatedAt = now
                    )
                }
            }
            ChapterStatus.REV_3 -> {
                if (chapter.rev3DoneAt != null) {
                    chapter.copy(
                        status = ChapterStatus.REV_2,
                        rev3DoneAt = null,
                        revisionStep = 2,
                        nextRevisionAtEpochDay = SpacedRepetitionEngine.adjustForHolidays(today + (intervals.getOrElse(2) { 7 }), settings),
                        updatedAt = now
                    )
                } else {
                    chapter.copy(
                        status = ChapterStatus.REV_3,
                        startDateEpochDay = chapter.startDateEpochDay ?: today,
                        completedReadAt = chapter.completedReadAt ?: now,
                        rev1DoneAt = chapter.rev1DoneAt ?: now,
                        rev2DoneAt = chapter.rev2DoneAt ?: now,
                        rev3DoneAt = now,
                        revisionStep = 3,
                        nextRevisionAtEpochDay = SpacedRepetitionEngine.adjustForHolidays(today + (intervals.getOrElse(3) { 14 }), settings),
                        isWeakPinned = false,
                        updatedAt = now
                    )
                }
            }
            ChapterStatus.MASTERED -> {
                if (chapter.status == ChapterStatus.MASTERED) {
                    chapter.copy(
                        status = if (chapter.rev3DoneAt != null) ChapterStatus.REV_3 else ChapterStatus.READ,
                        nextRevisionAtEpochDay = today + 1,
                        updatedAt = now
                    )
                } else {
                    chapter.copy(
                        status = ChapterStatus.MASTERED,
                        startDateEpochDay = chapter.startDateEpochDay ?: today,
                        completedReadAt = chapter.completedReadAt ?: now,
                        rev1DoneAt = chapter.rev1DoneAt ?: now,
                        rev2DoneAt = chapter.rev2DoneAt ?: now,
                        rev3DoneAt = chapter.rev3DoneAt ?: now,
                        revisionStep = 4,
                        nextRevisionAtEpochDay = null,
                        isWeakPinned = false,
                        updatedAt = now
                    )
                }
            }
            ChapterStatus.UNREAD -> chapter.copy(
                status = ChapterStatus.UNREAD,
                completedReadAt = null,
                rev1DoneAt = null,
                rev2DoneAt = null,
                rev3DoneAt = null,
                revisionStep = 0,
                nextRevisionAtEpochDay = null,
                isWeakPinned = false,
                updatedAt = now
            )
        }
        viewModelScope.launch {
            repo.upsertChapter(updated)
            postUndo("Updated '${chapter.title}' → ${updated.status.defaultLabel}") { repo.upsertChapter(before) }
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun extendBookDeadline(book: Book, addDays: Long = 7L) {
        val today = SpacedRepetitionEngine.todayEpochDay()
        val base = (book.deadlineEpochDay ?: today).coerceAtLeast(today)
        viewModelScope.launch {
            repo.upsertBook(book.copy(deadlineEpochDay = base + addDays, updatedAt = System.currentTimeMillis()))
            showToast("Extended deadline by +${addDays}d — daily pace updated")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun smartCatchUp() {
        viewModelScope.launch {
            repo.smartCatchUpReschedule(3)
            showToast("Overdue revisions spread evenly over next 3 days")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun overwhelmedReset() {
        viewModelScope.launch {
            repo.overwhelmedBacklogReset()
            showToast("Backlog spread gently over next 6 days — streak safe")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun bulkMarkRead(chapterIds: Set<String>) {
        viewModelScope.launch {
            val targets = uiState.value.chapters.filter { it.id in chapterIds }
            targets.forEach { repo.markChapterRead(it) }
            showToast("Marked ${targets.size} chapters Read")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun bulkToggleHighYield(chapterIds: Set<String>, highYield: Boolean) {
        viewModelScope.launch {
            val targets = uiState.value.chapters.filter { it.id in chapterIds }.map {
                it.copy(isHighYield = highYield, updatedAt = System.currentTimeMillis())
            }
            repo.upsertChapters(targets)
            showToast("Updated High-Yield on ${targets.size} chapters")
        }
    }

    fun bulkShiftDeadline(chapterIds: Set<String>, deltaDays: Long) {
        viewModelScope.launch {
            val today = SpacedRepetitionEngine.todayEpochDay()
            val targets = uiState.value.chapters.filter { it.id in chapterIds }.map {
                val base = it.deadlineEpochDay ?: today
                it.copy(deadlineEpochDay = base + deltaDays, updatedAt = System.currentTimeMillis())
            }
            repo.upsertChapters(targets)
            showToast("Shifted deadlines by +${deltaDays}d")
        }
    }

    // Focus Timer & Break Mode
    fun startOrResumeFocus(chapterId: String?) {
        localUi.update {
            it.copy(
                focusRunning = true,
                focusTargetChapterId = chapterId ?: it.focusTargetChapterId
            )
        }
        if (chapterId != null) {
            viewModelScope.launch {
                repo.settingsStore.updateSettings { it.copy(activeFocusChapterId = chapterId) }
            }
        }
        focusTimerJob?.cancel()
        focusTimerJob = viewModelScope.launch {
            while (localUi.value.focusRunning) {
                delay(1000)
                val next = localUi.value.focusSecondsElapsed + 1
                val isPomo = localUi.value.isPomodoroMode
                val target = localUi.value.focusPomodoroTargetSeconds.coerceAtLeast(60L)
                if (isPomo && next >= target) {
                    localUi.update { it.copy(focusSecondsElapsed = target) }
                    completePomodoroAuto(target)
                    break
                } else {
                    localUi.update { it.copy(focusSecondsElapsed = next) }
                }
            }
        }
    }

    private suspend fun recordPomodoroLogEntry(targetId: String?, durationMinutes: Int) {
        if (durationMinutes <= 0) return
        val today = SpacedRepetitionEngine.todayEpochDay()
        val ch = targetId?.let { id -> uiState.value.chapters.firstOrNull { it.id == id } }
        val book = ch?.let { c -> uiState.value.books.firstOrNull { it.id == c.bookId } }
        val entry = PomodoroLogEntry(
            id = "pomo_${System.currentTimeMillis()}",
            epochDay = today,
            completedAtMillis = System.currentTimeMillis(),
            durationMinutes = durationMinutes,
            bookId = book?.id,
            bookTitle = book?.title.orEmpty(),
            chapterTitle = ch?.title.orEmpty(),
            subject = book?.subject.orEmpty()
        )
        repo.settingsStore.updateSettings { s ->
            val updated = (s.pomodoroLogs + entry).takeLast(200)
            s.copy(pomodoroLogs = updated)
        }
    }

    private suspend fun completePomodoroAuto(elapsedSeconds: Long) {
        val targetId = localUi.value.focusTargetChapterId ?: uiState.value.settings.activeFocusChapterId
        val today = SpacedRepetitionEngine.todayEpochDay()
        val currentPhase = localUi.value.focusPhase
        val isBreak = currentPhase == FocusTimerPhase.SHORT_BREAK || currentPhase == FocusTimerPhase.LONG_BREAK
        val autoAdvance = uiState.value.settings.pomodoroAutoAdvance
        val minsLogged = (elapsedSeconds / 60L).toInt().coerceAtLeast(1)

        var nextPhase = currentPhase
        var nextTargetSeconds = localUi.value.focusPomodoroTargetSeconds
        var nextSessionsCount = uiState.value.settings.pomodoroSessionsToday

        if (!isBreak) {
            repo.logFocusTime(targetId, elapsedSeconds)
            recordPomodoroLogEntry(targetId, minsLogged)
            repo.settingsStore.updateSettings { s ->
                val prev = if (s.pomodoroLastDateEpochDay == today) s.pomodoroSessionsToday else 0
                nextSessionsCount = prev + 1
                s.copy(pomodoroSessionsToday = nextSessionsCount, pomodoroLastDateEpochDay = today)
            }
            if (autoAdvance) {
                nextPhase = if (nextSessionsCount % 4 == 0) FocusTimerPhase.LONG_BREAK else FocusTimerPhase.SHORT_BREAK
                nextTargetSeconds = nextPhase.defaultMinutes * 60L
            }
        } else if (autoAdvance) {
            nextPhase = FocusTimerPhase.FOCUS
            nextTargetSeconds = FocusTimerPhase.FOCUS.defaultMinutes * 60L
        }

        localUi.update {
            it.copy(
                focusRunning = false,
                focusSecondsElapsed = 0L,
                focusPhase = nextPhase,
                focusPomodoroTargetSeconds = nextTargetSeconds,
                isPomodoroMode = nextPhase != FocusTimerPhase.STOPWATCH
            )
        }
        runCatching {
            val tone = android.media.RingtoneManager.getDefaultUri(android.media.RingtoneManager.TYPE_NOTIFICATION)
            android.media.RingtoneManager.getRingtone(app, tone)?.play()
        }
        val msg = when {
            isBreak && autoAdvance -> "Break finished — ready for a 25m Focus session!"
            isBreak -> "Break finished — ready to focus!"
            autoAdvance -> "Focus complete (${minsLogged}m logged)! Switched to ${nextPhase.defaultMinutes}m ${nextPhase.label}."
            else -> "Pomodoro complete! ${minsLogged}m logged."
        }
        showToast(msg)
        StudyWidgetProvider.refreshAllWidgets(app)
    }

    fun pauseFocusTimer() {
        focusTimerJob?.cancel()
        localUi.update { it.copy(focusRunning = false) }
    }

    fun resetFocusTimer() {
        focusTimerJob?.cancel()
        localUi.update { it.copy(focusRunning = false, focusSecondsElapsed = 0L) }
    }

    fun setPomodoroPhase(phase: FocusTimerPhase, customMinutes: Int? = null) {
        focusTimerJob?.cancel()
        val isPomo = phase != FocusTimerPhase.STOPWATCH
        val mins = (customMinutes ?: phase.defaultMinutes).coerceIn(1, 120)
        localUi.update {
            it.copy(
                focusRunning = false,
                focusSecondsElapsed = 0L,
                focusPhase = phase,
                isPomodoroMode = isPomo,
                focusPomodoroTargetSeconds = if (isPomo) mins * 60L else it.focusPomodoroTargetSeconds
            )
        }
    }

    fun setPomodoroMinutes(minutes: Int) {
        val clamped = minutes.coerceIn(1, 120)
        focusTimerJob?.cancel()
        localUi.update {
            it.copy(
                focusRunning = false,
                focusSecondsElapsed = 0L,
                focusPomodoroTargetSeconds = clamped * 60L
            )
        }
    }

    fun setPomodoroMode(enabled: Boolean) {
        focusTimerJob?.cancel()
        localUi.update {
            it.copy(
                focusRunning = false,
                focusSecondsElapsed = 0L,
                isPomodoroMode = enabled,
                focusPhase = if (enabled) FocusTimerPhase.FOCUS else FocusTimerPhase.STOPWATCH
            )
        }
    }

    fun setFocusTargetChapter(chapterId: String?) {
        localUi.update { it.copy(focusTargetChapterId = chapterId) }
        viewModelScope.launch {
            repo.settingsStore.updateSettings { it.copy(activeFocusChapterId = chapterId) }
        }
    }

    fun toggleFocusTimer() {
        if (localUi.value.focusRunning) pauseFocusTimer() else startOrResumeFocus(localUi.value.focusTargetChapterId)
    }

    fun stopAndLogFocusTimer(exitNote: String? = null) {
        focusTimerJob?.cancel()
        val elapsed = localUi.value.focusSecondsElapsed
        val targetId = localUi.value.focusTargetChapterId ?: uiState.value.settings.activeFocusChapterId
        val wasBreak = localUi.value.focusPhase == FocusTimerPhase.SHORT_BREAK || localUi.value.focusPhase == FocusTimerPhase.LONG_BREAK
        val today = SpacedRepetitionEngine.todayEpochDay()
        localUi.update { it.copy(focusRunning = false, focusSecondsElapsed = 0L) }
        viewModelScope.launch {
            if (!wasBreak && elapsed >= 5) {
                repo.logFocusTime(targetId, elapsed)
            }
            if (!wasBreak && elapsed >= 60) {
                recordPomodoroLogEntry(targetId, (elapsed / 60L).toInt().coerceAtLeast(1))
            }
            if (!wasBreak && elapsed >= 60 * 5 && localUi.value.isPomodoroMode) {
                repo.settingsStore.updateSettings { s ->
                    val prev = if (s.pomodoroLastDateEpochDay == today) s.pomodoroSessionsToday else 0
                    s.copy(pomodoroSessionsToday = prev + 1, pomodoroLastDateEpochDay = today)
                }
            }
            if (!exitNote.isNullOrBlank() && targetId != null) {
                val ch = uiState.value.chapters.firstOrNull { it.id == targetId }
                if (ch != null) {
                    val combined = if (ch.notes.isBlank()) exitNote else "${ch.notes}\n• $exitNote"
                    repo.upsertChapter(ch.copy(notes = combined))
                }
            }
            showToast(if (wasBreak) "Break ended" else "Focus logged (${elapsed / 60}m ${elapsed % 60}s)")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun setFolderColor(scope: String, folderPath: String, colorKey: String?) {
        val norm = com.example.ui.components.FolderPathUtils.normalize(folderPath).lowercase()
        if (norm.isBlank()) return
        val key = "$scope:$norm"
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                val next = if (colorKey.isNullOrBlank()) s.folderColors - key else s.folderColors + (key to colorKey)
                s.copy(folderColors = next)
            }
        }
    }

    fun togglePomodoroMode() {
        setPomodoroMode(!localUi.value.isPomodoroMode)
    }

    fun startBreakMode(novelId: String, minutes: Int = 12) {
        pauseFocusTimer()
        localUi.update { it.copy(breakNovelId = novelId, breakSecondsRemaining = minutes * 60L, activeTab = MainTab.NOVELS) }
        breakTimerJob?.cancel()
        breakTimerJob = viewModelScope.launch {
            while (localUi.value.breakSecondsRemaining > 0) {
                delay(1000)
                localUi.update { it.copy(breakSecondsRemaining = (it.breakSecondsRemaining - 1).coerceAtLeast(0)) }
            }
            showToast("Break complete! Ready to return to your study queue.")
        }
    }

    fun stopBreakMode() {
        breakTimerJob?.cancel()
        localUi.update { it.copy(breakSecondsRemaining = 0L, breakNovelId = null, activeTab = MainTab.TODAY) }
    }

    // Exam Profiles & Novels & Study Blocks & Parking Lot & Mock Tests
    fun createExamProfile(name: String, examEpochDay: Long, dailyChapters: Int, dailyPages: Int) {
        viewModelScope.launch {
            val p = ExamProfile(
                id = UUID.randomUUID().toString(),
                name = name,
                targetExamDateEpochDay = examEpochDay,
                dailyGoalChapters = dailyChapters,
                dailyGoalPages = dailyPages
            )
            repo.upsertExamProfile(p)
            repo.settingsStore.updateSettings { it.copy(activeExamProfileId = p.id) }
            showToast("Switched to $name")
        }
    }

    fun switchExamProfile(id: String) {
        viewModelScope.launch {
            repo.settingsStore.updateSettings { it.copy(activeExamProfileId = id) }
        }
    }

    fun archiveExamProfile(profile: ExamProfile) {
        viewModelScope.launch {
            repo.upsertExamProfile(profile.copy(isArchived = true))
            showToast("Archived '${profile.name}' to Hall of Fame")
        }
    }

    fun updateActiveExamProfileGoals(
        name: String,
        dailyChapters: Int,
        dailyPages: Int,
        daysFromToday: Long
    ) {
        val current = uiState.value.activeExamProfile ?: return
        val newTargetDay = SpacedRepetitionEngine.todayEpochDay() + daysFromToday.coerceAtLeast(1)
        viewModelScope.launch {
            repo.upsertExamProfile(
                current.copy(
                    name = name.ifBlank { current.name },
                    dailyGoalChapters = dailyChapters.coerceAtLeast(1),
                    dailyGoalPages = dailyPages.coerceAtLeast(1),
                    targetExamDateEpochDay = newTargetDay
                )
            )
            showToast("Daily target updated ($dailyChapters ch/day · $dailyPages pg/day)")
        }
    }

    fun nextUnreadChapterAfter(currentChapter: Chapter): Chapter? {
        val sameBook = uiState.value.chapters
            .filter {
                it.bookId == currentChapter.bookId &&
                    it.id != currentChapter.id &&
                    (it.status == ChapterStatus.UNREAD || it.status == ChapterStatus.READING)
            }
            .sortedWith(compareBy({ it.orderIndex }, { it.startPage }))
        return sameBook.firstOrNull { it.orderIndex > currentChapter.orderIndex } ?: sameBook.firstOrNull()
    }

    fun toggleRestDayToday() {
        viewModelScope.launch {
            repo.toggleRestDayToday()
            showToast("Updated Rest Day status for today")
        }
    }

    fun addMockTest(title: String, subject: String, scorePercent: Int, pyqWeight: PyqFrequency, linkedChapterIds: List<String>, notes: String) {
        viewModelScope.launch {
            val profileId = uiState.value.activeExamProfile?.id ?: "default_exam"
            val jsonIds = linkedChapterIds.joinToString(prefix = "[", postfix = "]") { "\"$it\"" }
            val entry = MockTestEntry(
                id = UUID.randomUUID().toString(),
                examProfileId = profileId,
                title = title,
                subject = subject,
                dateEpochDay = SpacedRepetitionEngine.todayEpochDay(),
                scorePercent = scorePercent.coerceIn(0, 100),
                pyqWeight = pyqWeight,
                linkedChapterIdsJson = jsonIds,
                notes = notes
            )
            repo.logMockTest(entry)
            val threshold = uiState.value.settings.mockThresholdDropPercent
            val msg = if (scorePercent < threshold && linkedChapterIds.isNotEmpty()) {
                "Mock logged ($scorePercent%) — linked chapters dropped to Box 1 (Weak)"
            } else "Mock test logged ($scorePercent%)"
            showToast(msg)
        }
    }

    fun upsertNovel(novel: NovelBook) {
        viewModelScope.launch { repo.upsertNovel(novel) }
    }

    fun saveNovelFull(
        novel: NovelBook,
        coverUri: Uri?,
        remoteCoverUrl: String?,
        chapters: List<com.example.data.model.NovelChapterItem>,
        onlineUrl: String? = null
    ) {
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            repo.upsertNovel(novel)
            repo.settingsStore.updateSettings { s ->
                val cleanedUrl = onlineUrl?.trim().orEmpty()
                val nextUrls = if (cleanedUrl.isNotBlank()) {
                    s.novelOnlineUrls + (novel.id to cleanedUrl)
                } else {
                    s.novelOnlineUrls - novel.id
                }
                s.copy(
                    novelChapters = s.novelChapters + (novel.id to chapters),
                    novelOnlineUrls = nextUrls,
                    novelLastAccessedAt = s.novelLastAccessedAt + (novel.id to now)
                )
            }
            val coverKey = "novel_${novel.id}"
            if (coverUri != null) {
                val savedPath = com.example.ui.components.saveBookCoverImage(app, coverKey, coverUri)
                if (savedPath != null) {
                    repo.settingsStore.updateSettings { s ->
                        s.copy(bookCoverPaths = s.bookCoverPaths + (coverKey to savedPath))
                    }
                }
            } else if (!remoteCoverUrl.isNullOrBlank()) {
                val downloaded = com.example.data.remote.OnlineBookSearchService.downloadCoverToLocalFile(
                    context = app,
                    bookId = coverKey,
                    coverUrl = remoteCoverUrl
                )
                if (downloaded != null) {
                    repo.settingsStore.updateSettings { s ->
                        s.copy(bookCoverPaths = s.bookCoverPaths + (coverKey to downloaded))
                    }
                }
            }
            showToast("Saved '${novel.title}'")
        }
    }

    fun updateNovelChapters(novelId: String, chapters: List<com.example.data.model.NovelChapterItem>) {
        val now = System.currentTimeMillis()
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                s.copy(
                    novelChapters = s.novelChapters + (novelId to chapters),
                    novelLastAccessedAt = s.novelLastAccessedAt + (novelId to now)
                )
            }
        }
    }

    fun setNovelCoverImage(novelId: String, uri: Uri) {
        viewModelScope.launch {
            val coverKey = "novel_$novelId"
            val savedPath = com.example.ui.components.saveBookCoverImage(app, coverKey, uri)
            if (savedPath != null) {
                repo.settingsStore.updateSettings { s ->
                    s.copy(bookCoverPaths = s.bookCoverPaths + (coverKey to savedPath))
                }
                showToast("Novel cover updated")
            } else {
                showToast("Could not save selected image")
            }
        }
    }

    fun removeNovelCover(novelId: String) {
        viewModelScope.launch {
            val coverKey = "novel_$novelId"
            val existing = uiState.value.settings.bookCoverPaths[coverKey]
            if (!existing.isNullOrBlank()) runCatching { File(existing).delete() }
            repo.settingsStore.updateSettings { s ->
                s.copy(bookCoverPaths = s.bookCoverPaths - coverKey)
            }
            showToast("Novel cover removed")
        }
    }

    fun deleteNovel(id: String) {
        viewModelScope.launch {
            repo.deleteNovel(id)
            val coverKey = "novel_$id"
            val existing = uiState.value.settings.bookCoverPaths[coverKey]
            if (!existing.isNullOrBlank()) runCatching { File(existing).delete() }
            repo.settingsStore.updateSettings { s ->
                s.copy(
                    bookCoverPaths = s.bookCoverPaths - coverKey,
                    novelChapters = s.novelChapters - id,
                    novelOnlineUrls = s.novelOnlineUrls - id,
                    novelLastAccessedAt = s.novelLastAccessedAt - id,
                    novelFolderPaths = s.novelFolderPaths - id
                )
            }
        }
    }

    // Nested Folder / Sub-folder management for Books & Novels
    fun setBookFolderPath(bookId: String, folderPath: String?) {
        val norm = com.example.ui.components.FolderPathUtils.normalize(folderPath)
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                val nextMap = if (norm.isBlank()) s.bookFolderPaths - bookId else s.bookFolderPaths + (bookId to norm)
                val nextCustom = if (norm.isNotBlank() && s.customBookFolders.none { it.equals(norm, ignoreCase = true) }) {
                    s.customBookFolders + norm
                } else s.customBookFolders
                s.copy(bookFolderPaths = nextMap, customBookFolders = nextCustom)
            }
            showToast(if (norm.isBlank()) "Moved to root folder" else "Moved to '$norm'")
        }
    }

    fun addCustomBookFolder(folderPath: String) {
        val norm = com.example.ui.components.FolderPathUtils.normalize(folderPath)
        if (norm.isBlank()) return
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                if (s.customBookFolders.any { it.equals(norm, ignoreCase = true) }) s
                else s.copy(customBookFolders = s.customBookFolders + norm)
            }
            showToast("Created folder '$norm'")
        }
    }

    fun deleteCustomBookFolder(folderPath: String) {
        val norm = com.example.ui.components.FolderPathUtils.normalize(folderPath)
        if (norm.isBlank()) return
        val parent = com.example.ui.components.FolderPathUtils.parentOf(norm)
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                val nextFolders = s.customBookFolders.filterNot {
                    com.example.ui.components.FolderPathUtils.isSameOrDescendant(it, norm)
                }
                val nextPaths = s.bookFolderPaths.mapValues { (_, v) ->
                    if (com.example.ui.components.FolderPathUtils.isSameOrDescendant(v, norm)) parent else v
                }.filterValues { it.isNotBlank() }
                s.copy(customBookFolders = nextFolders, bookFolderPaths = nextPaths)
            }
            showToast("Removed folder '$norm'")
        }
    }

    fun setNovelFolderPath(novelId: String, folderPath: String?) {
        val norm = com.example.ui.components.FolderPathUtils.normalize(folderPath)
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                val nextMap = if (norm.isBlank()) s.novelFolderPaths - novelId else s.novelFolderPaths + (novelId to norm)
                val nextCustom = if (norm.isNotBlank() && s.customNovelFolders.none { it.equals(norm, ignoreCase = true) }) {
                    s.customNovelFolders + norm
                } else s.customNovelFolders
                s.copy(novelFolderPaths = nextMap, customNovelFolders = nextCustom)
            }
            showToast(if (norm.isBlank()) "Moved to root folder" else "Moved to '$norm'")
        }
    }

    fun addCustomNovelFolder(folderPath: String) {
        val norm = com.example.ui.components.FolderPathUtils.normalize(folderPath)
        if (norm.isBlank()) return
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                if (s.customNovelFolders.any { it.equals(norm, ignoreCase = true) }) s
                else s.copy(customNovelFolders = s.customNovelFolders + norm)
            }
            showToast("Created folder '$norm'")
        }
    }

    fun deleteCustomNovelFolder(folderPath: String) {
        val norm = com.example.ui.components.FolderPathUtils.normalize(folderPath)
        if (norm.isBlank()) return
        val parent = com.example.ui.components.FolderPathUtils.parentOf(norm)
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                val nextFolders = s.customNovelFolders.filterNot {
                    com.example.ui.components.FolderPathUtils.isSameOrDescendant(it, norm)
                }
                val nextPaths = s.novelFolderPaths.mapValues { (_, v) ->
                    if (com.example.ui.components.FolderPathUtils.isSameOrDescendant(v, norm)) parent else v
                }.filterValues { it.isNotBlank() }
                s.copy(customNovelFolders = nextFolders, novelFolderPaths = nextPaths)
            }
            showToast("Removed folder '$norm'")
        }
    }

    fun upsertStudyBlock(block: StudyBlock) {
        viewModelScope.launch {
            repo.upsertStudyBlock(block)
            StudyNotificationHelper.scheduleStudyBlockAlarm(app, block)
            showToast(
                if (block.isEnabled) "Alarm set for %02d:%02d · ${block.label}".format(block.startHour, block.startMinute)
                else "Paused timetable block: ${block.label}"
            )
        }
    }

    fun deleteStudyBlock(blockId: String) {
        viewModelScope.launch {
            repo.deleteStudyBlock(blockId)
            StudyNotificationHelper.cancelStudyBlockAlarm(app, blockId)
            showToast("Removed timetable block")
        }
    }

    fun triggerTestAlarm() {
        StudyNotificationHelper.fireTestAlarmNotification(app)
        showToast("Test alarm notification sent")
    }

    fun saveWeeklyTimetable(rows: List<WeeklyTimetableRow>) {
        viewModelScope.launch {
            val previousRows = uiState.value.settings.weeklyTimetable
            repo.settingsStore.updateSettings { it.copy(weeklyTimetable = rows) }
            // Cancel alarms for removed rows
            val newIds = rows.map { it.id }.toSet()
            previousRows.filter { it.id !in newIds }.forEach { old ->
                StudyNotificationHelper.cancelStudyBlockAlarm(app, "wt_${old.id}")
            }
            // Schedule/cancel alarms for current rows
            var activeAlarms = 0
            rows.forEach { r ->
                val parts = r.startTime.split(":")
                val hr = parts.getOrNull(0)?.trim()?.toIntOrNull()
                val mn = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 0
                if (hr != null && hr in 0..23 && mn in 0..59) {
                    val label = r.cells.firstOrNull { it.title.isNotBlank() }?.title ?: "Scheduled Study"
                    StudyNotificationHelper.scheduleStudyBlockAlarm(
                        app,
                        StudyBlock(
                            id = "wt_${r.id}",
                            label = label,
                            startHour = hr,
                            startMinute = mn,
                            blockType = StudyBlockType.NEW_READING,
                            isEnabled = r.alarmEnabled
                        )
                    )
                    if (r.alarmEnabled) activeAlarms++
                }
            }
            StudyWidgetProvider.refreshAllWidgets(app)
            showToast("Saved weekly schedule (${rows.size} rows · $activeAlarms alarms active)")
        }
    }

    fun setBookCoverImage(bookId: String, uri: Uri) {
        viewModelScope.launch {
            val savedPath = saveBookCoverImage(app, bookId, uri)
            if (savedPath != null) {
                repo.settingsStore.updateSettings { s ->
                    s.copy(bookCoverPaths = s.bookCoverPaths + (bookId to savedPath))
                }
                showToast("Book cover image updated")
            } else {
                showToast("Could not load selected image")
            }
        }
    }

    fun removeBookCoverImage(bookId: String) {
        viewModelScope.launch {
            val oldPath = uiState.value.settings.bookCoverPaths[bookId]
            deleteBookCoverImage(oldPath)
            repo.settingsStore.updateSettings { s ->
                s.copy(bookCoverPaths = s.bookCoverPaths - bookId)
            }
            showToast("Switched back to styled book cover")
        }
    }

    fun addParkingLotNote(text: String, chapterTitle: String = "") {
        if (text.isBlank()) return
        viewModelScope.launch {
            repo.upsertParkingLotNote(
                ParkingLotNote(
                    id = UUID.randomUUID().toString(),
                    text = text.trim(),
                    chapterTitle = chapterTitle
                )
            )
            showToast("Saved to Parking Lot")
        }
    }

    fun toggleParkingLotResolved(note: ParkingLotNote) {
        viewModelScope.launch { repo.upsertParkingLotNote(note.copy(isResolved = !note.isResolved)) }
    }

    fun deleteParkingLotNote(id: String) {
        viewModelScope.launch { repo.deleteParkingLotNote(id) }
    }

    fun addHolidayRange(label: String, startEpochDay: Long, endEpochDay: Long) {
        viewModelScope.launch {
            repo.applyHolidayRange(
                HolidayRange(UUID.randomUUID().toString(), label, startEpochDay, endEpochDay)
            )
            showToast("Shifted revisions around '$label'")
        }
    }

    // PDF Download for Offline
    fun downloadWebPdfForOffline(book: Book) {
        val url = book.pdfUrl ?: return
        viewModelScope.launch {
            showToast("Downloading PDF for offline use...")
            val res = PdfManager.downloadWebPdfForOffline(app, url, book.id)
            res.onSuccess { path ->
                repo.upsertBook(book.copy(isPdfOfflineCached = true, localCachedPdfPath = path))
                showToast("PDF cached offline")
            }.onFailure { err ->
                showToast("Download failed: ${err.localizedMessage}")
            }
        }
    }

    // Exports & CSV Import
    fun exportDetailedCsvAndShare() {
        viewModelScope.launch {
            val file = ExportManager.exportDetailedCsv(app, uiState.value.books, uiState.value.chapters)
            ExportManager.shareFile(app, file, "text/csv", "Export Detailed Study CSV")
        }
    }

    fun exportDetailedPdfAndShare(printableChecklist: Boolean = false) {
        viewModelScope.launch {
            val name = uiState.value.activeExamProfile?.name ?: "Study Plan"
            val file = ExportManager.exportDetailedPdfReport(app, name, uiState.value.books, uiState.value.chapters, printableChecklist)
            ExportManager.shareFile(app, file, "application/pdf", "Export Study PDF")
        }
    }

    fun shareDailyProgressCard() {
        viewModelScope.launch {
            val today = SpacedRepetitionEngine.todayEpochDay()
            val todayStats = uiState.value.activityDays.firstOrNull { it.epochDay == today }
            val file = ExportManager.exportDailyProgressCardImage(
                context = app,
                profile = uiState.value.activeExamProfile,
                streak = uiState.value.streakSummary,
                revisionsDoneToday = todayStats?.revisionsDoneCount ?: 0,
                chaptersReadToday = todayStats?.chaptersReadCount ?: 0,
                focusMinutesToday = todayStats?.focusMinutes ?: 0
            )
            ExportManager.shareFile(app, file, "image/png", "Share Daily Progress Card")
        }
    }

    fun exportLocalJsonBackupAndShare() {
        viewModelScope.launch {
            val json = repo.exportBackupJson()
            val dir = File(app.filesDir, "backups").apply { mkdirs() }
            val out = File(dir, "revise147_backup_${System.currentTimeMillis()}.json")
            out.writeText(json)
            ExportManager.shareFile(app, out, "application/json", "Export Local JSON Backup")
        }
    }

    fun importLocalJsonBackup(uri: Uri) {
        viewModelScope.launch {
            val text = runCatching {
                app.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            }.getOrNull()
            if (text.isNullOrBlank()) {
                showToast("Could not read backup file")
                return@launch
            }
            repo.mergeBackupJson(text).onSuccess { count ->
                showToast("Merged $count records from JSON backup")
            }.onFailure {
                showToast("Restore failed: ${it.localizedMessage}")
            }
        }
    }

    fun importCsvChapters(uri: Uri) {
        viewModelScope.launch {
            ExportManager.importCsvChapters(app, uri).onSuccess { (books, chapters) ->
                books.forEach { repo.upsertBook(it) }
                repo.upsertChapters(chapters)
                showToast("Imported ${books.size} books and ${chapters.size} chapters")
            }.onFailure {
                showToast("CSV import failed: ${it.localizedMessage}")
            }
        }
    }

    // Settings Updates
    fun updateSettings(transform: (AppSettings) -> AppSettings) {
        viewModelScope.launch {
            repo.settingsStore.updateSettings(transform)
            val updated = repo.settingsStore.getSettingsOnce()
            StudyNotificationHelper.scheduleDailyAlarmWindow(app, updated)
            DriveBackupWorker.schedulePeriodicBackup(app, updated)
        }
    }

    fun setDrivePassphrase(passphrase: String) {
        driveSync.setPassphrase(passphrase)
        updateSettings { it.copy(driveEncryptedPassphraseSet = passphrase.isNotBlank()) }
        showToast("Encryption passphrase updated")
    }

    // Google Drive OAuth & Sync
    fun syncWithGoogleDrive(activity: Activity) {
        viewModelScope.launch {
            localUi.update { it.copy(isSyncingDrive = true) }
            when (val auth = driveSync.requestDriveAuthorization(activity)) {
                is DriveAuthState.Authorized -> {
                    if (!auth.accountEmail.isNullOrBlank()) {
                        repo.settingsStore.updateSettings { it.copy(driveAccountEmail = auth.accountEmail) }
                    }
                    performDriveSyncWithToken(auth.accessToken)
                }
                is DriveAuthState.NeedsResolution -> {
                    localUi.update { it.copy(isSyncingDrive = false, pendingDriveResolution = auth.intentSender) }
                }
                is DriveAuthState.Failed -> {
                    localUi.update { it.copy(isSyncingDrive = false) }
                    showToast(auth.message)
                }
            }
        }
    }

    fun clearPendingDriveResolution() {
        localUi.update { it.copy(pendingDriveResolution = null) }
    }

    fun onDriveResolutionResult(token: String?, email: String?) {
        localUi.update { it.copy(pendingDriveResolution = null) }
        if (token.isNullOrBlank()) {
            showToast("Google Drive permission was not granted")
            return
        }
        driveSync.cacheToken(token)
        viewModelScope.launch {
            if (!email.isNullOrBlank()) {
                repo.settingsStore.updateSettings { it.copy(driveAccountEmail = email) }
            }
            localUi.update { it.copy(isSyncingDrive = true) }
            performDriveSyncWithToken(token)
        }
    }

    private suspend fun performDriveSyncWithToken(token: String) {
        driveSync.syncWithDrive(token).onSuccess { res ->
            localUi.update { it.copy(isSyncingDrive = false) }
            showToast(res.message)
        }.onFailure { err ->
            localUi.update { it.copy(isSyncingDrive = false) }
            showToast("Drive sync failed: ${err.localizedMessage}")
        }
    }

    fun clearMasteredMediaStorage(): Long {
        var freed = 0L
        val mastered = uiState.value.chapters.filter { it.status == ChapterStatus.MASTERED }
        mastered.forEach { ch ->
            ch.voiceMemoPath?.let { path ->
                val f = File(path)
                if (f.exists()) {
                    freed += f.length()
                    f.delete()
                }
            }
        }
        viewModelScope.launch {
            val cleaned = mastered.map { it.copy(voiceMemoPath = null, photoAttachmentsJson = "[]") }
            if (cleaned.isNotEmpty()) repo.upsertChapters(cleaned)
            showToast("Cleaned ${freed / 1024} KB from mastered chapters")
        }
        return freed
    }

    fun onSharedMapTextReceived(text: String) {
        val trimmed = text.trim()
        if (trimmed.isBlank()) return
        localUi.update { it.copy(activeTab = MainTab.TASKS, pendingSharedMapText = trimmed) }
    }

    fun consumePendingSharedMapText() {
        localUi.update { it.copy(pendingSharedMapText = null) }
    }

    fun upsertTodoTask(task: TodoTaskItem) {
        val normalized = task.copy(
            radiusMeters = task.radiusMeters.coerceIn(25, 5000),
            recurrenceIntervalDays = task.recurrenceIntervalDays.coerceIn(1, 365)
        )
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                val exists = s.todoTasks.any { it.id == normalized.id }
                val updated = if (exists) {
                    s.todoTasks.map { if (it.id == normalized.id) normalized else it }
                } else {
                    listOf(normalized) + s.todoTasks
                }
                s.copy(todoTasks = updated)
            }
            if (!normalized.isDone && normalized.reminderEnabled) {
                StudyNotificationHelper.scheduleTodoTaskAlarm(app, normalized)
            } else {
                StudyNotificationHelper.cancelTodoTaskAlarm(app, normalized.id)
            }
            if (!normalized.isDone && normalized.locationAlertEnabled) {
                val registered = StudyNotificationHelper.registerTodoLocationAlert(app, normalized)
                if (registered) {
                    val radiusLabel = com.example.ui.components.TodoTaskHelper.formatRadius(normalized.radiusMeters)
                    showToast("Place alert active ($radiusLabel)")
                } else if (normalized.latitude != null && normalized.longitude != null) {
                    showToast("Allow location access to activate the place alert")
                }
            } else {
                StudyNotificationHelper.removeTodoLocationAlert(app, normalized.id)
            }
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun toggleTodoTaskDone(taskId: String) {
        viewModelScope.launch {
            var updatedTask: TodoTaskItem? = null
            var rolledOver = false
            val today = SpacedRepetitionEngine.todayEpochDay()
            val now = System.currentTimeMillis()
            repo.settingsStore.updateSettings { s ->
                s.copy(
                    todoTasks = s.todoTasks.map { t ->
                        if (t.id == taskId) {
                            val (next, didRollOver) = com.example.ui.components.TodoTaskHelper.applyTaskCompletion(t, today, now)
                            updatedTask = next
                            rolledOver = didRollOver
                            next
                        } else {
                            t
                        }
                    }
                )
            }
            updatedTask?.let { t ->
                if (t.isDone) {
                    StudyNotificationHelper.cancelTodoTaskAlarm(app, t.id)
                    StudyNotificationHelper.removeTodoLocationAlert(app, t.id)
                } else {
                    if (t.reminderEnabled) StudyNotificationHelper.scheduleTodoTaskAlarm(app, t)
                    if (t.locationAlertEnabled) StudyNotificationHelper.registerTodoLocationAlert(app, t)
                    if (rolledOver) {
                        val nextLabel = com.example.ui.components.TodoTaskHelper.dateBadgeLabel(t.dueEpochDay, today)
                        val recLabel = com.example.ui.components.TodoTaskHelper.recurrenceLabel(t)
                        showToast("Completed · Next: $nextLabel ($recLabel)")
                    }
                }
            }
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun deleteTodoTask(taskId: String) {
        viewModelScope.launch {
            StudyNotificationHelper.cancelTodoTaskAlarm(app, taskId)
            StudyNotificationHelper.removeTodoLocationAlert(app, taskId)
            repo.settingsStore.updateSettings { s ->
                s.copy(todoTasks = s.todoTasks.filterNot { it.id == taskId })
            }
            StudyWidgetProvider.refreshAllWidgets(app)
            showToast("Task deleted")
        }
    }

    fun upsertSavedPlace(place: SavedPlace) {
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                val exists = s.savedPlaces.any { it.id == place.id || it.name.equals(place.name, ignoreCase = true) }
                val updated = if (exists) {
                    s.savedPlaces.map {
                        if (it.id == place.id || it.name.equals(place.name, ignoreCase = true)) place else it
                    }
                } else {
                    s.savedPlaces + place
                }
                s.copy(savedPlaces = updated)
            }
            showToast("Saved place: ${place.name}")
        }
    }

    fun deleteSavedPlace(placeId: String) {
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                s.copy(savedPlaces = s.savedPlaces.filterNot { it.id == placeId })
            }
        }
    }

    fun toggleTodoChecklistItem(taskId: String, itemId: String) {
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                s.copy(
                    todoTasks = s.todoTasks.map { t ->
                        if (t.id == taskId) {
                            t.copy(
                                checklistItems = t.checklistItems.map { item ->
                                    if (item.id == itemId) item.copy(isChecked = !item.isChecked) else item
                                }
                            )
                        } else {
                            t
                        }
                    }
                )
            }
        }
    }

    fun saveTodoChecklist(
        existingTaskId: String?,
        title: String,
        items: List<com.example.data.model.GroceryChecklistItem>,
        dueEpochDay: Long? = null,
        recurrence: com.example.data.model.TaskRecurrence? = null,
        monthlyWeekendOnly: Boolean? = null,
        reminderEnabled: Boolean? = null,
        reminderHour: Int? = null,
        reminderMinute: Int? = null,
        linkedPlace: SavedPlace? = null
    ) {
        viewModelScope.launch {
            val today = SpacedRepetitionEngine.todayEpochDay()
            var savedTask: TodoTaskItem? = null
            repo.settingsStore.updateSettings { s ->
                val updatedLastQty = com.example.ui.components.GroceryCatalogHelper.recordLastQuantities(
                    s.lastGroceryQuantities,
                    items
                )
                val updatedLastPlaces = com.example.ui.components.GroceryCatalogHelper.recordLastPlaces(
                    s.lastGroceryPlaces,
                    items
                )
                val existing = existingTaskId?.let { id -> s.todoTasks.firstOrNull { it.id == id } }
                if (existing != null) {
                    val updated = existing.copy(
                        title = title,
                        checklistItems = items,
                        dueEpochDay = dueEpochDay ?: existing.dueEpochDay,
                        recurrence = recurrence ?: existing.recurrence,
                        monthlyWeekendOnly = monthlyWeekendOnly ?: existing.monthlyWeekendOnly,
                        reminderEnabled = reminderEnabled ?: existing.reminderEnabled,
                        reminderHour = if (reminderEnabled == true) (reminderHour ?: existing.reminderHour ?: 9) else if (reminderEnabled == false) null else existing.reminderHour,
                        reminderMinute = if (reminderEnabled == true) (reminderMinute ?: existing.reminderMinute ?: 0) else if (reminderEnabled == false) null else existing.reminderMinute,
                        locationName = linkedPlace?.name ?: existing.locationName,
                        latitude = linkedPlace?.latitude ?: existing.latitude,
                        longitude = linkedPlace?.longitude ?: existing.longitude,
                        radiusMeters = linkedPlace?.defaultRadiusMeters ?: existing.radiusMeters,
                        locationAlertEnabled = if (linkedPlace != null) true else existing.locationAlertEnabled
                    )
                    savedTask = updated
                    s.copy(
                        lastGroceryQuantities = updatedLastQty,
                        lastGroceryPlaces = updatedLastPlaces,
                        todoTasks = s.todoTasks.map { t ->
                            if (t.id == existing.id) updated else t
                        }
                    )
                } else {
                    val useReminder = reminderEnabled ?: false
                    val created = TodoTaskItem(
                        id = UUID.randomUUID().toString(),
                        title = title,
                        dueEpochDay = dueEpochDay ?: today,
                        recurrence = recurrence ?: com.example.data.model.TaskRecurrence.NONE,
                        monthlyWeekendOnly = monthlyWeekendOnly ?: false,
                        reminderEnabled = useReminder,
                        reminderHour = if (useReminder) (reminderHour ?: 9) else null,
                        reminderMinute = if (useReminder) (reminderMinute ?: 0) else null,
                        locationName = linkedPlace?.name.orEmpty(),
                        latitude = linkedPlace?.latitude,
                        longitude = linkedPlace?.longitude,
                        radiusMeters = linkedPlace?.defaultRadiusMeters ?: 250,
                        locationAlertEnabled = linkedPlace != null,
                        checklistItems = items
                    )
                    savedTask = created
                    s.copy(
                        lastGroceryQuantities = updatedLastQty,
                        lastGroceryPlaces = updatedLastPlaces,
                        todoTasks = listOf(created) + s.todoTasks
                    )
                }
            }
            savedTask?.let { t ->
                if (!t.isDone && t.reminderEnabled) {
                    StudyNotificationHelper.scheduleTodoTaskAlarm(app, t)
                } else {
                    StudyNotificationHelper.cancelTodoTaskAlarm(app, t.id)
                }
                if (!t.isDone && t.locationAlertEnabled && t.latitude != null && t.longitude != null) {
                    StudyNotificationHelper.registerTodoLocationAlert(app, t)
                }
            }
            val recNote = if ((recurrence ?: savedTask?.recurrence) == com.example.data.model.TaskRecurrence.MONTHLY) {
                if (monthlyWeekendOnly == true || savedTask?.monthlyWeekendOnly == true) {
                    " · Auto-repeats monthly (Sat/Sun)"
                } else {
                    " · Auto-repeats monthly"
                }
            } else ""
            val placeNote = linkedPlace?.let { " · Alert at ${it.name}" }.orEmpty()
            showToast("Saved $title (${items.size} items)$recNote$placeNote")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    // ── Page-Aware Mini AI Voice Assistant (Firebase AI Logic) ──────────────

    fun buildVoicePageContext(manualTextDraft: String = ""): VoicePageContext {
        val s = uiState.value
        val selectedBook = s.books.firstOrNull { it.id == s.selectedBookId }
        val selectedChapter = s.chapters.firstOrNull { it.id == s.selectedChapterId }
        val scopedChapters = if (selectedBook != null) {
            s.chapters.filter { it.bookId == selectedBook.id }
        } else {
            s.chapters
        }
        return VoicePageContext(
            activeTab = s.activeTab.name,
            selectedBookTitle = selectedBook?.title.orEmpty(),
            selectedChapterTitle = selectedChapter?.title.orEmpty(),
            bookTitles = s.books.map { it.title },
            chapterTitles = scopedChapters.map { it.title },
            novelTitles = s.novels.map { it.title },
            savedPlaces = s.settings.savedPlaces.map { it.name },
            overdueCount = s.overdueChapters.size,
            dueTodayCount = s.dueTodayChapters.size,
            openTasksCount = s.settings.todoTasks.count { !it.isDone },
            focusRunning = s.focusRunning,
            focusPhaseLabel = s.focusPhase.label,
            trainingAliases = s.settings.voiceTrainingAliases,
            manualTextDraft = manualTextDraft
        )
    }

    fun clearVoiceAssistantState() {
        _voiceAssistantState.value = VoiceAssistantUiState.Idle
    }

    fun saveVoiceTrainingAlias(spoken: String, corrected: String) {
        val key = spoken.trim()
        val value = corrected.trim()
        if (key.isBlank() || value.isBlank()) return
        updateSettings { s ->
            s.copy(voiceTrainingAliases = s.voiceTrainingAliases + (key to value))
        }
        showToast("Learned: \"$key\" → \"$value\"")
    }

    fun deleteVoiceTrainingAlias(spoken: String) {
        updateSettings { s ->
            s.copy(voiceTrainingAliases = s.voiceTrainingAliases - spoken)
        }
        showToast("Removed word \"$spoken\"")
    }

    fun runVoiceAssistantCommand(rawInput: String) {
        val cleaned = rawInput.trim()
        if (cleaned.isBlank()) return
        val context = buildVoicePageContext(manualTextDraft = cleaned)
        _voiceAssistantState.value = VoiceAssistantUiState.Thinking
        try {
            val result = voiceAssistant.processCommand(cleaned, context)
            val applied = applyVoiceAssistantAction(result)
            _voiceAssistantState.value = VoiceAssistantUiState.Success(applied)
        } catch (e: Exception) {
            Log.e("OfflineVoiceAssistant", "Offline voice assistant error", e)
            _voiceAssistantState.value = VoiceAssistantUiState.Error(
                e.localizedMessage ?: "Could not parse command."
            )
        }
    }

    private fun applyVoiceAssistantAction(result: VoiceAssistantResult): VoiceAssistantResult {
        val s = uiState.value
        val today = SpacedRepetitionEngine.todayEpochDay()
        return when (val action = result.action) {
            is VoiceAssistantAction.OpenTab -> {
                val target = runCatching { MainTab.valueOf(action.tabName) }.getOrNull()
                if (target != null) {
                    if (target == MainTab.TASKS && !s.settings.enableTasksTab) {
                        updateSettings { it.copy(enableTasksTab = true) }
                    }
                    selectTab(target)
                }
                result
            }
            is VoiceAssistantAction.SearchContent -> {
                val target = runCatching { MainTab.valueOf(action.targetTab) }.getOrNull()
                if (target != null) selectTab(target) else if (s.activeTab != MainTab.BOOKS) selectTab(MainTab.BOOKS)
                updateSearchQuery(action.query)
                result
            }
            is VoiceAssistantAction.AddChapterPages -> {
                val targetBook = s.books.firstOrNull {
                    action.bookTitle.isNotBlank() && it.title.contains(action.bookTitle, ignoreCase = true)
                } ?: s.books.firstOrNull { it.id == s.selectedBookId } ?: s.books.firstOrNull()
                if (targetBook != null && action.chapterTitle.isNotBlank()) {
                    addSingleChapter(
                        bookId = targetBook.id,
                        title = action.chapterTitle,
                        startPage = action.startPage,
                        endPage = action.endPage,
                        isHighYield = false,
                        energy = EnergyLevel.MEDIUM
                    )
                    selectBook(targetBook.id)
                    selectTab(MainTab.BOOKS)
                    result.copy(
                        actionSummary = "Added ${action.chapterTitle} (p.${action.startPage}–${action.endPage}) to ${targetBook.title}"
                    )
                } else {
                    result
                }
            }
            is VoiceAssistantAction.StartFocus -> {
                val phase = when (action.mode.uppercase()) {
                    "SHORT_BREAK" -> FocusTimerPhase.SHORT_BREAK
                    "LONG_BREAK" -> FocusTimerPhase.LONG_BREAK
                    "STOPWATCH" -> FocusTimerPhase.STOPWATCH
                    else -> FocusTimerPhase.FOCUS
                }
                val matchedCh = if (action.bookOrChapterQuery.isNotBlank()) {
                    s.chapters.firstOrNull { it.title.contains(action.bookOrChapterQuery, ignoreCase = true) }
                } else null
                setPomodoroPhase(phase, customMinutes = action.minutes)
                startOrResumeFocus(matchedCh?.id ?: s.focusTargetChapterId)
                selectTab(MainTab.POMODORO)
                result
            }
            is VoiceAssistantAction.ControlFocus -> {
                when (action.command.uppercase()) {
                    "PAUSE" -> pauseFocusTimer()
                    "RESET" -> resetFocusTimer()
                    "STOP" -> stopAndLogFocusTimer()
                    else -> startOrResumeFocus(s.focusTargetChapterId)
                }
                result
            }
            is VoiceAssistantAction.AddTask -> {
                if (action.title.isNotBlank()) {
                    val linkedPlace = s.settings.savedPlaces.firstOrNull {
                        action.place.isNotBlank() && it.name.contains(action.place, ignoreCase = true)
                    }
                    upsertTodoTask(
                        TodoTaskItem(
                            id = UUID.randomUUID().toString(),
                            title = action.title,
                            notes = action.notes,
                            dueEpochDay = today,
                            locationName = action.place.ifBlank { linkedPlace?.name.orEmpty() },
                            latitude = linkedPlace?.latitude,
                            longitude = linkedPlace?.longitude,
                            radiusMeters = linkedPlace?.defaultRadiusMeters ?: 250,
                            locationAlertEnabled = linkedPlace != null
                        )
                    )
                    if (!s.settings.enableTasksTab) updateSettings { it.copy(enableTasksTab = true) }
                }
                result
            }
            is VoiceAssistantAction.AddGrocery -> {
                val raw = action.rawGroceryText.ifBlank { result.fixedInputText }
                val report = com.example.ui.components.GroceryCatalogHelper.parseListTextWithReport(
                    rawText = raw,
                    lastQuantities = s.settings.lastGroceryQuantities,
                    lastPlaces = s.settings.lastGroceryPlaces
                )
                val finalItems = if (action.place.isNotBlank()) {
                    report.items.map { item ->
                        if (item.preferredPlace.isBlank()) item.copy(preferredPlace = action.place) else item
                    }
                } else {
                    report.items
                }
                if (finalItems.isNotEmpty()) {
                    val existingGrocery = s.settings.todoTasks.firstOrNull { !it.isDone && it.checklistItems.isNotEmpty() }
                    val merged = if (existingGrocery != null) {
                        existingGrocery.checklistItems + finalItems
                    } else {
                        finalItems
                    }
                    val linkedPlace = s.settings.savedPlaces.firstOrNull { p ->
                        action.place.isNotBlank() && p.name.contains(action.place, ignoreCase = true)
                    }
                    saveTodoChecklist(
                        existingTaskId = existingGrocery?.id,
                        title = existingGrocery?.title ?: "Monthly Grocery List",
                        items = merged,
                        linkedPlace = linkedPlace
                    )
                    if (!s.settings.enableTasksTab) updateSettings { it.copy(enableTasksTab = true) }
                }
                result
            }
            is VoiceAssistantAction.LogNovelPage -> {
                val novel = s.novels.firstOrNull {
                    action.novelTitle.isNotBlank() && it.title.contains(action.novelTitle, ignoreCase = true)
                } ?: s.novels.firstOrNull()
                if (novel != null && action.page > 0) {
                    upsertNovel(novel.copy(currentPage = action.page.coerceAtMost(novel.totalPages.coerceAtLeast(action.page))))
                    selectTab(MainTab.NOVELS)
                    result.copy(actionSummary = "Updated ${novel.title} to page ${action.page}")
                } else {
                    result
                }
            }
            is VoiceAssistantAction.ReadTodaySummary -> {
                val openTasks = s.settings.todoTasks.count { !it.isDone }
                val summary = "Today you have ${s.overdueChapters.size} overdue and ${s.dueTodayChapters.size} chapters due for revision, plus $openTasks open tasks."
                result.copy(
                    spokenReply = summary,
                    actionSummary = "Today: ${s.overdueChapters.size} overdue · ${s.dueTodayChapters.size} due · $openTasks tasks"
                )
            }
            is VoiceAssistantAction.TrainAlias -> {
                if (action.spokenPhrase.isNotBlank() && action.correctedText.isNotBlank()) {
                    saveVoiceTrainingAlias(action.spokenPhrase, action.correctedText)
                }
                result
            }
            is VoiceAssistantAction.FixText -> result
            is VoiceAssistantAction.AnswerOnly -> result
        }
    }

    // ── Price Tracker Database, Bill Scan & CSV Import/Export ───────────────

    fun addPriceEntries(
        newEntries: List<com.example.data.model.PriceEntry>,
        alsoAddToGrocery: Boolean = false
    ) {
        val valid = newEntries.filter { it.itemName.isNotBlank() && it.price > 0.0 && it.storeName.isNotBlank() }
        if (valid.isEmpty()) return
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                val updatedPlaces = valid.fold(s.lastGroceryPlaces) { acc, entry ->
                    acc + (com.example.ui.components.GroceryCatalogHelper.keyFor(entry.itemName) to entry.storeName)
                }
                s.copy(
                    priceEntries = (valid + s.priceEntries).take(5000),
                    lastGroceryPlaces = updatedPlaces
                )
            }
            if (alsoAddToGrocery) {
                val groceryItems = valid.map { entry ->
                    com.example.data.model.GroceryChecklistItem(
                        id = UUID.randomUUID().toString(),
                        name = entry.itemName,
                        category = entry.category,
                        preferredPlace = entry.storeName,
                        brand = entry.brand,
                        estimatedPrice = entry.price
                    )
                }
                val existing = uiState.value.settings.todoTasks.firstOrNull { !it.isDone && it.checklistItems.isNotEmpty() }
                val merged = if (existing != null) existing.checklistItems + groceryItems else groceryItems
                saveTodoChecklist(
                    existingTaskId = existing?.id,
                    title = existing?.title ?: "Monthly Grocery List",
                    items = merged
                )
            }
            showToast(
                if (valid.size == 1) {
                    val e = valid.first()
                    "Saved ${e.itemName}: ${com.example.ui.components.PriceTrackerHelper.formatRupee(e.price)} @ ${e.storeName}"
                } else {
                    "Saved ${valid.size} prices to database"
                }
            )
        }
    }

    fun deletePriceEntry(entryId: String) {
        viewModelScope.launch {
            repo.settingsStore.updateSettings { s ->
                s.copy(priceEntries = s.priceEntries.filterNot { it.id == entryId })
            }
            showToast("Deleted price record")
        }
    }

    fun addGroceryItemFromPriceTracker(
        itemName: String,
        brand: String,
        storeName: String,
        price: Double,
        category: String
    ) {
        val item = com.example.data.model.GroceryChecklistItem(
            id = UUID.randomUUID().toString(),
            name = if (brand.isNotBlank() && !itemName.contains(brand, ignoreCase = true)) "$brand $itemName" else itemName,
            category = category.ifBlank { "Other" },
            preferredPlace = storeName,
            brand = brand,
            estimatedPrice = price
        )
        val existing = uiState.value.settings.todoTasks.firstOrNull { !it.isDone && it.checklistItems.isNotEmpty() }
        val merged = if (existing != null) existing.checklistItems + item else listOf(item)
        saveTodoChecklist(
            existingTaskId = existing?.id,
            title = existing?.title ?: "Monthly Grocery List",
            items = merged
        )
    }

    // ── Auto-Track Every Website Watchlist ──────────────────────────────────

    private val _checkingTrackedIds = MutableStateFlow<Set<String>>(emptySet())
    val checkingTrackedIds: StateFlow<Set<String>> = _checkingTrackedIds.asStateFlow()

    fun upsertTrackedPriceItem(
        item: com.example.data.model.TrackedPriceItem,
        checkImmediately: Boolean = true
    ) {
        viewModelScope.launch {
            val cleanItem = item.copy(
                itemName = item.itemName.trim(),
                brand = item.brand.trim(),
                packSize = item.packSize.trim(),
                category = item.category.ifBlank { "Other" }
            )
            var updatedSettings = uiState.value.settings
            repo.settingsStore.updateSettings { s ->
                val exists = s.trackedPriceItems.any { it.id == cleanItem.id }
                val nextList = if (exists) {
                    s.trackedPriceItems.map { if (it.id == cleanItem.id) cleanItem else it }
                } else {
                    listOf(cleanItem) + s.trackedPriceItems
                }
                s.copy(trackedPriceItems = nextList).also { updatedSettings = it }
            }
            com.example.sync.PriceTrackWorker.schedulePeriodicCheck(app, updatedSettings)
            showToast(
                if (checkImmediately) "Tracking ${cleanItem.itemName} across websites..."
                else "Saved auto-track for ${cleanItem.itemName}"
            )
            if (checkImmediately) {
                checkTrackedItemNow(cleanItem.id)
            }
        }
    }

    fun deleteTrackedPriceItem(itemId: String) {
        viewModelScope.launch {
            var updatedSettings = uiState.value.settings
            repo.settingsStore.updateSettings { s ->
                s.copy(trackedPriceItems = s.trackedPriceItems.filterNot { it.id == itemId })
                    .also { updatedSettings = it }
            }
            com.example.sync.PriceTrackWorker.schedulePeriodicCheck(app, updatedSettings)
            showToast("Removed from auto-track list")
        }
    }

    fun updateAutoPriceCheckSettings(enabled: Boolean, intervalHours: Int) {
        val safeHours = intervalHours.coerceIn(6, 24)
        viewModelScope.launch {
            var updatedSettings = uiState.value.settings
            repo.settingsStore.updateSettings { s ->
                s.copy(
                    autoPriceCheckEnabled = enabled,
                    autoPriceCheckIntervalHours = safeHours
                ).also { updatedSettings = it }
            }
            com.example.sync.PriceTrackWorker.schedulePeriodicCheck(app, updatedSettings)
            showToast(
                if (enabled) "Auto-check every ${safeHours}h enabled"
                else "Background auto-check paused"
            )
        }
    }

    fun checkTrackedItemNow(itemId: String) {
        if (itemId in _checkingTrackedIds.value) return
        viewModelScope.launch {
            val snapshot = repo.settingsStore.getSettingsOnce()
            val item = snapshot.trackedPriceItems.firstOrNull { it.id == itemId } ?: return@launch
            _checkingTrackedIds.value = _checkingTrackedIds.value + itemId
            try {
                val result = com.example.ui.components.WebsitePriceTracker.checkTrackedItemAcrossAllWebsites(
                    item = item,
                    existingEntries = snapshot.priceEntries
                )
                repo.settingsStore.updateSettings { s ->
                    s.copy(
                        trackedPriceItems = s.trackedPriceItems.map { if (it.id == itemId) result.updatedItem else it },
                        priceEntries = if (result.newPriceEntries.isNotEmpty()) {
                            (result.newPriceEntries + s.priceEntries).take(5000)
                        } else {
                            s.priceEntries
                        }
                    )
                }
                if (result.alerts.isNotEmpty()) {
                    val first = result.alerts.first()
                    com.example.system.StudyNotificationHelper.firePriceDropNotification(
                        context = app,
                        title = if (first.hitTarget) "Target hit: ${first.itemName}" else "Price drop: ${first.itemName}",
                        body = result.alerts.take(3).joinToString(" · ") {
                            "${it.itemName}: ${com.example.ui.components.PriceTrackerHelper.formatRupee(it.newPrice)} @ ${it.siteName}"
                        },
                        notificationId = 8400 + (itemId.hashCode() and 0x0FF)
                    )
                }
                val okCount = result.updatedItem.siteStatuses.count {
                    it.status == com.example.ui.components.WebsitePriceTracker.STATUS_OK
                }
                val totalCount = result.updatedItem.siteStatuses.size
                showToast(
                    if (okCount > 0) "${item.itemName}: $okCount/$totalCount sites returned live price"
                    else "${item.itemName}: $totalCount sites checked (tap Open to view JS-protected apps)"
                )
            } finally {
                _checkingTrackedIds.value = _checkingTrackedIds.value - itemId
            }
        }
    }

    fun checkAllTrackedItemsNow() {
        viewModelScope.launch {
            val snapshot = repo.settingsStore.getSettingsOnce()
            val items = snapshot.trackedPriceItems
            if (items.isEmpty()) {
                showToast("Add an item to track first")
                return@launch
            }
            val ids = items.map { it.id }.toSet()
            _checkingTrackedIds.value = _checkingTrackedIds.value + ids
            try {
                var totalOk = 0
                var totalSites = 0
                var runningEntries = snapshot.priceEntries
                val updatedMap = mutableMapOf<String, com.example.data.model.TrackedPriceItem>()
                val newEntriesAll = mutableListOf<com.example.data.model.PriceEntry>()
                val allAlerts = mutableListOf<com.example.ui.components.PriceDropAlert>()

                for (item in items) {
                    val result = com.example.ui.components.WebsitePriceTracker.checkTrackedItemAcrossAllWebsites(
                        item = item,
                        existingEntries = runningEntries
                    )
                    updatedMap[item.id] = result.updatedItem
                    newEntriesAll.addAll(result.newPriceEntries)
                    runningEntries = result.newPriceEntries + runningEntries
                    allAlerts.addAll(result.alerts)
                    totalOk += result.updatedItem.siteStatuses.count {
                        it.status == com.example.ui.components.WebsitePriceTracker.STATUS_OK
                    }
                    totalSites += result.updatedItem.siteStatuses.size
                }

                repo.settingsStore.updateSettings { s ->
                    s.copy(
                        trackedPriceItems = s.trackedPriceItems.map { updatedMap[it.id] ?: it },
                        priceEntries = if (newEntriesAll.isNotEmpty()) {
                            (newEntriesAll + s.priceEntries).take(5000)
                        } else {
                            s.priceEntries
                        }
                    )
                }

                if (allAlerts.isNotEmpty()) {
                    val first = allAlerts.first()
                    com.example.system.StudyNotificationHelper.firePriceDropNotification(
                        context = app,
                        title = if (allAlerts.size == 1) "Price alert: ${first.itemName}" else "${allAlerts.size} price drops found",
                        body = allAlerts.take(4).joinToString(" · ") {
                            "${it.itemName}: ${com.example.ui.components.PriceTrackerHelper.formatRupee(it.newPrice)} @ ${it.siteName}"
                        },
                        notificationId = 8400
                    )
                }
                showToast("Checked ${items.size} items · $totalOk/$totalSites live prices fetched")
            } finally {
                _checkingTrackedIds.value = _checkingTrackedIds.value - ids
            }
        }
    }
}
