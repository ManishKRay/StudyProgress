package com.example.data.repository

import android.content.Context
import com.example.data.local.SettingsDataStore
import com.example.data.local.StudyDao
import com.example.data.model.AppSettings
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.ConfidenceLevel
import com.example.data.model.ExamProfile
import com.example.data.model.HolidayRange
import com.example.data.model.MockTestEntry
import com.example.data.model.NovelBook
import com.example.data.model.ParkingLotNote
import com.example.data.model.RevisionLog
import com.example.data.model.StudyActivityDay
import com.example.data.model.StudyBlock
import com.example.data.model.StudyBlockType
import com.example.domain.SpacedRepetitionEngine
import com.squareup.moshi.JsonClass
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.flow.Flow
import java.io.File
import java.util.UUID

@JsonClass(generateAdapter = true)
data class FullBackupPayload(
    val schemaVersion: Int = 1,
    val exportedAt: Long = System.currentTimeMillis(),
    val settings: AppSettings,
    val examProfiles: List<ExamProfile>,
    val books: List<Book>,
    val chapters: List<Chapter>,
    val revisionLogs: List<RevisionLog>,
    val mockTests: List<MockTestEntry>,
    val activityDays: List<StudyActivityDay>,
    val novels: List<NovelBook>,
    val studyBlocks: List<StudyBlock>,
    val parkingLotNotes: List<ParkingLotNote>
)

class StudyRepository(
    private val context: Context,
    private val dao: StudyDao,
    val settingsStore: SettingsDataStore
) {
    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val backupAdapter = moshi.adapter(FullBackupPayload::class.java)

    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow
    val examProfilesFlow: Flow<List<ExamProfile>> = dao.observeExamProfiles()
    val booksFlow: Flow<List<Book>> = dao.observeActiveBooks()
    val chaptersFlow: Flow<List<Chapter>> = dao.observeActiveChapters()
    val recycleBinBooksFlow: Flow<List<Book>> = dao.observeRecycleBinBooks()
    val recycleBinChaptersFlow: Flow<List<Chapter>> = dao.observeRecycleBinChapters()
    val revisionLogsFlow: Flow<List<RevisionLog>> = dao.observeRevisionLogs()
    val mockTestsFlow: Flow<List<MockTestEntry>> = dao.observeMockTests()
    val activityDaysFlow: Flow<List<StudyActivityDay>> = dao.observeActivityDays()
    val novelsFlow: Flow<List<NovelBook>> = dao.observeNovels()
    val studyBlocksFlow: Flow<List<StudyBlock>> = dao.observeStudyBlocks()
    val parkingLotFlow: Flow<List<ParkingLotNote>> = dao.observeParkingLotNotes()

    suspend fun ensureDefaultsInitialized() {
        val profiles = dao.getAllExamProfilesOnce()
        if (profiles.isEmpty()) {
            val defaultExam = ExamProfile(
                id = "default_exam",
                name = "Primary Exam",
                targetExamDateEpochDay = SpacedRepetitionEngine.todayEpochDay() + 120L,
                dailyGoalChapters = 1,
                dailyGoalPages = 20
            )
            dao.upsertExamProfile(defaultExam)
        }
        val blocks = dao.getAllStudyBlocksOnce()
        if (blocks.isEmpty()) {
            dao.upsertStudyBlocks(
                listOf(
                    StudyBlock("blk_morning", "Morning New Reading", 7, 30, StudyBlockType.NEW_READING),
                    StudyBlock("blk_evening", "Evening 1–4–7 Revisions", 18, 0, StudyBlockType.REVISIONS_147),
                    StudyBlock("blk_night", "Night Weak-Spot Review", 21, 30, StudyBlockType.WEAK_REVIEW)
                )
            )
        }
        // Purge recycle bin items older than 30 days
        val cutoff = System.currentTimeMillis() - (30L * 24L * 60L * 60L * 1000L)
        dao.purgeOldDeletedChapters(cutoff)
        dao.purgeOldDeletedBooks(cutoff)
    }

    suspend fun applyAutoFreezeIfNeeded() {
        val settings = settingsStore.getSettingsOnce()
        if (!settings.autoFreezeEnabled || settings.freezeTokens <= 0) return
        val yesterday = SpacedRepetitionEngine.todayEpochDay() - 1
        val twoDaysAgo = yesterday - 1
        val yDay = dao.getActivityDayOnce(yesterday)
        val prevDay = dao.getActivityDayOnce(twoDaysAgo)
        val prevHadActivity = prevDay != null && (prevDay.chaptersReadCount > 0 || prevDay.revisionsDoneCount > 0 || prevDay.focusMinutes >= 15 || prevDay.isRestDay)
        val yesterHadActivity = yDay != null && (yDay.chaptersReadCount > 0 || yDay.revisionsDoneCount > 0 || yDay.focusMinutes >= 15 || yDay.isRestDay || yDay.freezeUsed)
        if (prevHadActivity && !yesterHadActivity) {
            dao.upsertActivityDay((yDay ?: StudyActivityDay(epochDay = yesterday)).copy(freezeUsed = true))
            settingsStore.updateSettings { it.copy(freezeTokens = (it.freezeTokens - 1).coerceAtLeast(0)) }
        }
    }

    suspend fun upsertExamProfile(profile: ExamProfile) = dao.upsertExamProfile(profile.copy(updatedAt = System.currentTimeMillis()))
    suspend fun upsertBook(book: Book) = dao.upsertBook(book.copy(updatedAt = System.currentTimeMillis()))
    suspend fun upsertChapter(chapter: Chapter) = dao.upsertChapter(chapter.copy(updatedAt = System.currentTimeMillis()))
    suspend fun upsertChapters(chapters: List<Chapter>) = dao.upsertChapters(chapters)

    suspend fun softDeleteBook(book: Book) {
        val now = System.currentTimeMillis()
        dao.upsertBook(book.copy(isDeleted = true, deletedAt = now, updatedAt = now))
        val chs = dao.getAllChaptersOnce().filter { it.bookId == book.id && !it.isDeleted }
        dao.upsertChapters(chs.map { it.copy(isDeleted = true, deletedAt = now, updatedAt = now) })
    }

    suspend fun restoreBook(book: Book) {
        val now = System.currentTimeMillis()
        dao.upsertBook(book.copy(isDeleted = false, deletedAt = null, updatedAt = now))
        val chs = dao.getAllChaptersOnce().filter { it.bookId == book.id && it.isDeleted }
        dao.upsertChapters(chs.map { it.copy(isDeleted = false, deletedAt = null, updatedAt = now) })
    }

    suspend fun softDeleteChapter(chapter: Chapter) {
        val now = System.currentTimeMillis()
        dao.upsertChapter(chapter.copy(isDeleted = true, deletedAt = now, updatedAt = now))
    }

    suspend fun restoreChapter(chapter: Chapter) {
        val now = System.currentTimeMillis()
        dao.upsertChapter(chapter.copy(isDeleted = false, deletedAt = null, updatedAt = now))
    }

    suspend fun hardDeleteBook(bookId: String) {
        dao.hardDeleteChaptersForBook(bookId)
        dao.hardDeleteBook(bookId)
    }

    suspend fun hardDeleteChapter(chapterId: String) = dao.hardDeleteChapter(chapterId)

    suspend fun emptyRecycleBin() {
        dao.emptyDeletedChapters()
        dao.emptyDeletedBooks()
    }

    suspend fun restoreAllFromBin() {
        val now = System.currentTimeMillis()
        val binBooks = dao.getAllBooksOnce().filter { it.isDeleted }
        val binChapters = dao.getAllChaptersOnce().filter { it.isDeleted }
        if (binBooks.isNotEmpty()) {
            dao.upsertBooks(binBooks.map { it.copy(isDeleted = false, deletedAt = null, updatedAt = now) })
        }
        if (binChapters.isNotEmpty()) {
            dao.upsertChapters(binChapters.map { it.copy(isDeleted = false, deletedAt = null, updatedAt = now) })
        }
    }

    suspend fun shiftChaptersToEpochDay(chapterIds: Set<String>, targetEpochDay: Long): Int {
        val now = System.currentTimeMillis()
        val targets = dao.getAllChaptersOnce()
            .filter { !it.isDeleted && it.id in chapterIds && it.status != ChapterStatus.MASTERED }
            .map { ch ->
                ch.copy(
                    nextRevisionAtEpochDay = targetEpochDay,
                    snoozeCount = ch.snoozeCount + 1,
                    updatedAt = now
                )
            }
        if (targets.isNotEmpty()) dao.upsertChapters(targets)
        return targets.size
    }

    suspend fun markChapterRead(chapter: Chapter) {
        val settings = settingsStore.getSettingsOnce()
        val updated = SpacedRepetitionEngine.markRead(chapter, settings)
        dao.upsertChapter(updated)
        recordActivity(chaptersRead = 1, pagesRead = chapter.pageCount)
    }

    suspend fun logRevision(
        chapter: Chapter,
        confidence: ConfidenceLevel,
        score1To10: Int? = null,
        mistakeTag: String? = null
    ) {
        val settings = settingsStore.getSettingsOnce()
        val today = SpacedRepetitionEngine.todayEpochDay()
        val wasOnTime = chapter.nextRevisionAtEpochDay == null || today <= chapter.nextRevisionAtEpochDay
        val updated = SpacedRepetitionEngine.applyRevision(chapter, confidence, score1To10, mistakeTag, settings, today)
        dao.upsertChapter(updated)
        dao.insertRevisionLog(
            RevisionLog(
                id = UUID.randomUUID().toString(),
                chapterId = chapter.id,
                bookId = chapter.bookId,
                stage = updated.status,
                confidence = confidence,
                score1To10 = score1To10 ?: when (confidence) {
                    ConfidenceLevel.STRONG -> 9
                    ConfidenceLevel.SHAKY -> 6
                    ConfidenceLevel.WEAK -> 3
                },
                wasOnTime = wasOnTime
            )
        )
        recordActivity(revisionsDone = 1)
    }

    suspend fun snoozeChapter(chapter: Chapter, days: Long = 1L) {
        val today = SpacedRepetitionEngine.todayEpochDay()
        val base = (chapter.nextRevisionAtEpochDay ?: today).coerceAtLeast(today)
        dao.upsertChapter(
            chapter.copy(
                nextRevisionAtEpochDay = base + days,
                snoozeCount = chapter.snoozeCount + 1,
                updatedAt = System.currentTimeMillis()
            )
        )
    }

    suspend fun smartCatchUpReschedule(spreadDays: Int = 3) {
        val today = SpacedRepetitionEngine.todayEpochDay()
        val overdue = dao.getAllChaptersOnce()
            .filter { !it.isDeleted && it.status != ChapterStatus.MASTERED && it.nextRevisionAtEpochDay != null && it.nextRevisionAtEpochDay < today }
            .sortedBy { it.nextRevisionAtEpochDay }
        val updated = overdue.mapIndexed { idx, ch ->
            val offset = (idx % spreadDays.coerceAtLeast(1)) + 1L
            ch.copy(nextRevisionAtEpochDay = today + offset, updatedAt = System.currentTimeMillis())
        }
        if (updated.isNotEmpty()) dao.upsertChapters(updated)
    }

    suspend fun overwhelmedBacklogReset() = smartCatchUpReschedule(spreadDays = 6)

    suspend fun applyHolidayRange(range: HolidayRange) {
        val shiftDays = (range.endEpochDay - range.startEpochDay + 1).coerceAtLeast(1)
        val allChapters = dao.getAllChaptersOnce().filter { !it.isDeleted }
        val shifted = allChapters.mapNotNull { ch ->
            val rev = ch.nextRevisionAtEpochDay
            val dl = ch.deadlineEpochDay
            val newRev = if (rev != null && rev in range.startEpochDay..range.endEpochDay) rev + shiftDays else rev
            val newDl = if (dl != null && dl in range.startEpochDay..range.endEpochDay) dl + shiftDays else dl
            if (newRev != rev || newDl != dl) {
                ch.copy(nextRevisionAtEpochDay = newRev, deadlineEpochDay = newDl, updatedAt = System.currentTimeMillis())
            } else null
        }
        if (shifted.isNotEmpty()) dao.upsertChapters(shifted)
        settingsStore.updateSettings { s ->
            s.copy(holidayRanges = (s.holidayRanges + range).distinctBy { it.id })
        }
    }

    suspend fun logFocusTime(chapterId: String?, seconds: Long) {
        if (seconds <= 0) return
        if (chapterId != null) {
            val ch = dao.getChapterByIdOnce(chapterId)
            if (ch != null) {
                dao.upsertChapter(ch.copy(focusSecondsSpent = ch.focusSecondsSpent + seconds, updatedAt = System.currentTimeMillis()))
            }
        }
        val mins = (seconds / 60L).toInt().coerceAtLeast(1)
        recordActivity(focusMinutes = mins)
    }

    suspend fun toggleRestDayToday() {
        val today = SpacedRepetitionEngine.todayEpochDay()
        val existing = dao.getActivityDayOnce(today) ?: StudyActivityDay(epochDay = today)
        dao.upsertActivityDay(existing.copy(isRestDay = !existing.isRestDay, updatedAt = System.currentTimeMillis()))
    }

    private suspend fun recordActivity(
        chaptersRead: Int = 0,
        pagesRead: Int = 0,
        revisionsDone: Int = 0,
        focusMinutes: Int = 0
    ) {
        val today = SpacedRepetitionEngine.todayEpochDay()
        val existing = dao.getActivityDayOnce(today) ?: StudyActivityDay(epochDay = today)
        val updated = existing.copy(
            chaptersReadCount = existing.chaptersReadCount + chaptersRead,
            pagesReadCount = existing.pagesReadCount + pagesRead,
            revisionsDoneCount = existing.revisionsDoneCount + revisionsDone,
            focusMinutes = existing.focusMinutes + focusMinutes,
            updatedAt = System.currentTimeMillis()
        )
        dao.upsertActivityDay(updated)

        // Check if user hit a 7-day multiple to earn a Freeze token (max 2)
        val settings = settingsStore.getSettingsOnce()
        val allDays = dao.getAllActivityDaysOnce()
        val summary = SpacedRepetitionEngine.computeStreaks(allDays, settings, today)
        val streak = maxOf(summary.readingStreak, summary.revisionStreak)
        if (streak > 0 && streak % 7 == 0 && settings.freezeTokens < 2) {
            settingsStore.updateSettings { it.copy(freezeTokens = (it.freezeTokens + 1).coerceAtMost(2)) }
        }
    }

    suspend fun logMockTest(entry: MockTestEntry) {
        dao.upsertMockTest(entry)
        val settings = settingsStore.getSettingsOnce()
        if (entry.scorePercent < settings.mockThresholdDropPercent) {
            val linkedIds = parseStringList(entry.linkedChapterIdsJson)
            val today = SpacedRepetitionEngine.todayEpochDay()
            val chapters = linkedIds.mapNotNull { dao.getChapterByIdOnce(it) }.map { ch ->
                ch.copy(
                    status = ChapterStatus.READ,
                    revisionStep = 0,
                    isWeakPinned = true,
                    nextRevisionAtEpochDay = today + 1,
                    mistakeTag = if (ch.mistakeTag.isBlank()) "Mock < ${settings.mockThresholdDropPercent}%" else ch.mistakeTag,
                    resetToWeakCount = ch.resetToWeakCount + 1,
                    updatedAt = System.currentTimeMillis()
                )
            }
            if (chapters.isNotEmpty()) dao.upsertChapters(chapters)
        }
    }

    suspend fun deleteMockTest(id: String) = dao.deleteMockTest(id)
    suspend fun upsertNovel(novel: NovelBook) = dao.upsertNovel(novel.copy(updatedAt = System.currentTimeMillis()))
    suspend fun deleteNovel(id: String) = dao.deleteNovel(id)
    suspend fun upsertStudyBlock(block: StudyBlock) = dao.upsertStudyBlock(block)
    suspend fun deleteStudyBlock(id: String) = dao.deleteStudyBlock(id)
    suspend fun upsertParkingLotNote(note: ParkingLotNote) = dao.upsertParkingLotNote(note)
    suspend fun deleteParkingLotNote(id: String) = dao.deleteParkingLotNote(id)

    suspend fun exportBackupJson(): String {
        val payload = FullBackupPayload(
            settings = settingsStore.getSettingsOnce(),
            examProfiles = dao.getAllExamProfilesOnce(),
            books = dao.getAllBooksOnce(),
            chapters = dao.getAllChaptersOnce(),
            revisionLogs = dao.getAllRevisionLogsOnce(),
            mockTests = dao.getAllMockTestsOnce(),
            activityDays = dao.getAllActivityDaysOnce(),
            novels = dao.getAllNovelsOnce(),
            studyBlocks = dao.getAllStudyBlocksOnce(),
            parkingLotNotes = dao.getAllParkingLotNotesOnce()
        )
        return backupAdapter.toJson(payload)
    }

    suspend fun saveRollingAutoBackup() {
        runCatching {
            val dir = File(context.filesDir, "backups").apply { mkdirs() }
            val json = exportBackupJson()
            File(dir, "revise147_rolling_autosave.json").writeText(json)
        }
    }

    /**
     * Multi-device conflict resolution: merges incoming payload using latest updatedAt wins.
     */
    suspend fun mergeBackupJson(json: String, overwriteAll: Boolean = false): Result<Int> = runCatching {
        val incoming = backupAdapter.fromJson(json) ?: error("Invalid backup format")
        if (overwriteAll) {
            settingsStore.overwriteSettings(incoming.settings)
            dao.upsertExamProfiles(incoming.examProfiles)
            dao.upsertBooks(incoming.books)
            dao.upsertChapters(incoming.chapters)
            dao.insertRevisionLogs(incoming.revisionLogs)
            dao.upsertMockTests(incoming.mockTests)
            dao.upsertActivityDays(incoming.activityDays)
            dao.upsertNovels(incoming.novels)
            dao.upsertStudyBlocks(incoming.studyBlocks)
            dao.upsertParkingLotNotes(incoming.parkingLotNotes)
            return@runCatching incoming.chapters.size
        }

        val localProfiles = dao.getAllExamProfilesOnce().associateBy { it.id }
        val mergedProfiles = incoming.examProfiles.filter { it.updatedAt >= (localProfiles[it.id]?.updatedAt ?: 0L) }
        if (mergedProfiles.isNotEmpty()) dao.upsertExamProfiles(mergedProfiles)

        val localBooks = dao.getAllBooksOnce().associateBy { it.id }
        val mergedBooks = incoming.books.filter { it.updatedAt >= (localBooks[it.id]?.updatedAt ?: 0L) }
        if (mergedBooks.isNotEmpty()) dao.upsertBooks(mergedBooks)

        val localChapters = dao.getAllChaptersOnce().associateBy { it.id }
        val mergedChapters = incoming.chapters.filter { it.updatedAt >= (localChapters[it.id]?.updatedAt ?: 0L) }
        if (mergedChapters.isNotEmpty()) dao.upsertChapters(mergedChapters)

        val localLogs = dao.getAllRevisionLogsOnce().map { it.id }.toSet()
        val newLogs = incoming.revisionLogs.filter { it.id !in localLogs }
        if (newLogs.isNotEmpty()) dao.insertRevisionLogs(newLogs)

        val localMocks = dao.getAllMockTestsOnce().associateBy { it.id }
        val mergedMocks = incoming.mockTests.filter { it.updatedAt >= (localMocks[it.id]?.updatedAt ?: 0L) }
        if (mergedMocks.isNotEmpty()) dao.upsertMockTests(mergedMocks)

        val localDays = dao.getAllActivityDaysOnce().associateBy { it.epochDay }
        val mergedDays = incoming.activityDays.filter { it.updatedAt >= (localDays[it.epochDay]?.updatedAt ?: 0L) }
        if (mergedDays.isNotEmpty()) dao.upsertActivityDays(mergedDays)

        val localNovels = dao.getAllNovelsOnce().associateBy { it.id }
        val mergedNovels = incoming.novels.filter { it.updatedAt >= (localNovels[it.id]?.updatedAt ?: 0L) }
        if (mergedNovels.isNotEmpty()) dao.upsertNovels(mergedNovels)

        val localNotes = dao.getAllParkingLotNotesOnce().map { it.id }.toSet()
        val newNotes = incoming.parkingLotNotes.filter { it.id !in localNotes }
        if (newNotes.isNotEmpty()) dao.upsertParkingLotNotes(newNotes)

        mergedChapters.size + mergedBooks.size
    }

    private fun parseStringList(json: String): List<String> {
        val cleaned = json.trim().removePrefix("[").removeSuffix("]")
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split(",").map { it.trim().removeSurrounding("\"") }.filter { it.isNotBlank() }
    }
}
