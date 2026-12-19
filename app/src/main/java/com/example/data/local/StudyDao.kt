package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ExamProfile
import com.example.data.model.MockTestEntry
import com.example.data.model.NovelBook
import com.example.data.model.ParkingLotNote
import com.example.data.model.RevisionLog
import com.example.data.model.StudyActivityDay
import com.example.data.model.StudyBlock
import kotlinx.coroutines.flow.Flow

@Dao
interface StudyDao {
    // Exam Profiles
    @Query("SELECT * FROM exam_profiles ORDER BY isArchived ASC, createdAt ASC")
    fun observeExamProfiles(): Flow<List<ExamProfile>>

    @Query("SELECT * FROM exam_profiles")
    suspend fun getAllExamProfilesOnce(): List<ExamProfile>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExamProfile(profile: ExamProfile)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertExamProfiles(profiles: List<ExamProfile>)

    // Books
    @Query("SELECT * FROM books WHERE isDeleted = 0 ORDER BY createdAt DESC")
    fun observeActiveBooks(): Flow<List<Book>>

    @Query("SELECT * FROM books WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeRecycleBinBooks(): Flow<List<Book>>

    @Query("SELECT * FROM books")
    suspend fun getAllBooksOnce(): List<Book>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBook(book: Book)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertBooks(books: List<Book>)

    @Query("DELETE FROM books WHERE id = :id")
    suspend fun hardDeleteBook(id: String)

    // Chapters
    @Query("SELECT * FROM chapters WHERE isDeleted = 0 ORDER BY orderIndex ASC, startPage ASC")
    fun observeActiveChapters(): Flow<List<Chapter>>

    @Query("SELECT * FROM chapters WHERE isDeleted = 1 ORDER BY deletedAt DESC")
    fun observeRecycleBinChapters(): Flow<List<Chapter>>

    @Query("SELECT * FROM chapters WHERE bookId = :bookId AND isDeleted = 0 ORDER BY orderIndex ASC, startPage ASC")
    fun observeChaptersForBook(bookId: String): Flow<List<Chapter>>

    @Query("SELECT * FROM chapters")
    suspend fun getAllChaptersOnce(): List<Chapter>

    @Query("SELECT * FROM chapters WHERE id = :id LIMIT 1")
    suspend fun getChapterByIdOnce(id: String): Chapter?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapter(chapter: Chapter)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertChapters(chapters: List<Chapter>)

    @Query("DELETE FROM chapters WHERE id = :id")
    suspend fun hardDeleteChapter(id: String)

    @Query("DELETE FROM chapters WHERE bookId = :bookId")
    suspend fun hardDeleteChaptersForBook(bookId: String)

    @Query("DELETE FROM chapters WHERE isDeleted = 1")
    suspend fun emptyDeletedChapters()

    @Query("DELETE FROM books WHERE isDeleted = 1")
    suspend fun emptyDeletedBooks()

    @Query("DELETE FROM chapters WHERE isDeleted = 1 AND deletedAt IS NOT NULL AND deletedAt < :cutoffMillis")
    suspend fun purgeOldDeletedChapters(cutoffMillis: Long)

    @Query("DELETE FROM books WHERE isDeleted = 1 AND deletedAt IS NOT NULL AND deletedAt < :cutoffMillis")
    suspend fun purgeOldDeletedBooks(cutoffMillis: Long)

    // Revision Logs
    @Query("SELECT * FROM revision_logs ORDER BY loggedAtMillis DESC")
    fun observeRevisionLogs(): Flow<List<RevisionLog>>

    @Query("SELECT * FROM revision_logs")
    suspend fun getAllRevisionLogsOnce(): List<RevisionLog>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRevisionLog(log: RevisionLog)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRevisionLogs(logs: List<RevisionLog>)

    // Mock Tests
    @Query("SELECT * FROM mock_tests ORDER BY dateEpochDay DESC")
    fun observeMockTests(): Flow<List<MockTestEntry>>

    @Query("SELECT * FROM mock_tests")
    suspend fun getAllMockTestsOnce(): List<MockTestEntry>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMockTest(entry: MockTestEntry)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertMockTests(entries: List<MockTestEntry>)

    @Query("DELETE FROM mock_tests WHERE id = :id")
    suspend fun deleteMockTest(id: String)

    // Study Activity Days (Streaks & Heatmap)
    @Query("SELECT * FROM study_activity_days ORDER BY epochDay ASC")
    fun observeActivityDays(): Flow<List<StudyActivityDay>>

    @Query("SELECT * FROM study_activity_days WHERE epochDay = :epochDay LIMIT 1")
    suspend fun getActivityDayOnce(epochDay: Long): StudyActivityDay?

    @Query("SELECT * FROM study_activity_days")
    suspend fun getAllActivityDaysOnce(): List<StudyActivityDay>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivityDay(day: StudyActivityDay)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertActivityDays(days: List<StudyActivityDay>)

    // Novels (Leisure / Break Mode)
    @Query("SELECT * FROM novels ORDER BY updatedAt DESC")
    fun observeNovels(): Flow<List<NovelBook>>

    @Query("SELECT * FROM novels")
    suspend fun getAllNovelsOnce(): List<NovelBook>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNovel(novel: NovelBook)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertNovels(novels: List<NovelBook>)

    @Query("DELETE FROM novels WHERE id = :id")
    suspend fun deleteNovel(id: String)

    // Study Blocks (Routine Planner)
    @Query("SELECT * FROM study_blocks ORDER BY startHour ASC, startMinute ASC")
    fun observeStudyBlocks(): Flow<List<StudyBlock>>

    @Query("SELECT * FROM study_blocks")
    suspend fun getAllStudyBlocksOnce(): List<StudyBlock>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyBlock(block: StudyBlock)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertStudyBlocks(blocks: List<StudyBlock>)

    @Query("DELETE FROM study_blocks WHERE id = :id")
    suspend fun deleteStudyBlock(id: String)

    // Parking Lot Quick Capture
    @Query("SELECT * FROM parking_lot_notes ORDER BY isResolved ASC, createdAt DESC")
    fun observeParkingLotNotes(): Flow<List<ParkingLotNote>>

    @Query("SELECT * FROM parking_lot_notes")
    suspend fun getAllParkingLotNotesOnce(): List<ParkingLotNote>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParkingLotNote(note: ParkingLotNote)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertParkingLotNotes(notes: List<ParkingLotNote>)

    @Query("DELETE FROM parking_lot_notes WHERE id = :id")
    suspend fun deleteParkingLotNote(id: String)
}
