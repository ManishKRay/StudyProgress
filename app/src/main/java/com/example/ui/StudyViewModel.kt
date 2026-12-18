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
import com.example.data.model.PyqFrequency
import com.example.data.model.RevisionLog
import com.example.data.model.StreakThreshold
import com.example.data.model.StudyActivityDay
import com.example.data.model.StudyBlock
import com.example.data.model.StudyBlockType
import com.example.data.model.SubTopicItem
import com.example.data.model.TextSizeOption
import com.example.data.model.WeeklyTimetableRow
import com.example.ui.components.ManualBookDraftPayload
import com.example.ui.components.deleteBookCoverImage
import com.example.ui.components.saveBookCoverImage
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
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
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

enum class MainTab(val label: String) {
    TODAY("Today"),
    BOOKS("Books"),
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
    val breakSecondsRemaining: Long = 0L,
    val breakNovelId: String? = null,
    val isSyncingDrive: Boolean = false,
    val toastMessage: String? = null,
    val undoSnapshot: UndoSnapshot? = null,
    val pendingDriveResolution: IntentSender? = null,
    val appUnlocked: Boolean = true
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
    val breakSecondsRemaining: Long = 0L,
    val breakNovelId: String? = null,
    val isSyncingDrive: Boolean = false,
    val toastMessage: String? = null,
    val undoSnapshot: UndoSnapshot? = null,
    val pendingDriveResolution: IntentSender? = null,
    val appUnlocked: Boolean = true
)

class StudyViewModel(application: Application) : AndroidViewModel(application) {
    private val app = application as ReviseApp
    private val repo = app.repository
    private val driveSync = GoogleDriveSyncManager(application, repo)

    private val localUi = MutableStateFlow(TimerAndNavState())
    private var focusTimerJob: Job? = null
    private var breakTimerJob: Job? = null
    private var undoJob: Job? = null
    private var lockChecked = false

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
            if (settings.appLockEnabled) {
                localUi.update { it.copy(appUnlocked = false) }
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
            breakSecondsRemaining = local.breakSecondsRemaining,
            breakNovelId = local.breakNovelId,
            isSyncingDrive = local.isSyncingDrive,
            toastMessage = local.toastMessage,
            undoSnapshot = local.undoSnapshot,
            pendingDriveResolution = local.pendingDriveResolution,
            appUnlocked = local.appUnlocked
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
    }

    fun selectBook(bookId: String?) {
        localUi.update { it.copy(selectedBookId = bookId) }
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
                val startPg = (draft.startPage.toIntOrNull() ?: 1).coerceAtLeast(1)
                val endPg = (draft.endPage.toIntOrNull() ?: startPg).coerceAtLeast(startPg)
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
            val ch = Chapter(
                id = UUID.randomUUID().toString(),
                bookId = bookId,
                orderIndex = existingCount,
                title = title,
                startPage = startPage.coerceAtLeast(1),
                endPage = endPage.coerceAtLeast(startPage),
                pdfStartPage = startPage.coerceAtLeast(1),
                isHighYield = isHighYield,
                energyLevel = energy
            )
            repo.upsertChapter(ch)
            showToast("Added chapter: $title")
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
                localUi.update { it.copy(focusSecondsElapsed = it.focusSecondsElapsed + 1) }
            }
        }
    }

    fun pauseFocusTimer() {
        focusTimerJob?.cancel()
        localUi.update { it.copy(focusRunning = false) }
    }

    fun toggleFocusTimer() {
        if (localUi.value.focusRunning) pauseFocusTimer() else startOrResumeFocus(localUi.value.focusTargetChapterId)
    }

    fun stopAndLogFocusTimer(exitNote: String? = null) {
        focusTimerJob?.cancel()
        val elapsed = localUi.value.focusSecondsElapsed
        val targetId = localUi.value.focusTargetChapterId ?: uiState.value.settings.activeFocusChapterId
        localUi.update { it.copy(focusRunning = false, focusSecondsElapsed = 0L) }
        viewModelScope.launch {
            if (elapsed >= 5) {
                repo.logFocusTime(targetId, elapsed)
            }
            if (!exitNote.isNullOrBlank() && targetId != null) {
                val ch = uiState.value.chapters.firstOrNull { it.id == targetId }
                if (ch != null) {
                    val combined = if (ch.notes.isBlank()) exitNote else "${ch.notes}\n• $exitNote"
                    repo.upsertChapter(ch.copy(notes = combined))
                }
            }
            showToast("Focus logged (${elapsed / 60}m ${elapsed % 60}s)")
            StudyWidgetProvider.refreshAllWidgets(app)
        }
    }

    fun togglePomodoroMode() {
        localUi.update { it.copy(isPomodoroMode = !it.isPomodoroMode) }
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

    fun deleteNovel(id: String) {
        viewModelScope.launch { repo.deleteNovel(id) }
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
}
