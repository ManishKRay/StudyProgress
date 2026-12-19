package com.example

import com.example.data.model.AppSettings
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.ConfidenceLevel
import com.example.domain.SpacedRepetitionEngine
import com.example.ocr.TocOcrParser
import com.example.sync.BackupCrypto
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyEngineUnitTest {

    @Test
    fun titleCasePreservesNumbersAndDevanagari() {
        val en = SpacedRepetitionEngine.formatTitleCase("1. the rise of nationalism in india")
        assertEquals("1. The Rise Of Nationalism In India", en)

        val hi = SpacedRepetitionEngine.formatTitleCase("अध्याय 2: भारत में राष्ट्रवाद - part ii")
        assertEquals("अध्याय 2: भारत में राष्ट्रवाद - Part II", hi)
    }

    @Test
    fun spacedRepetition147LifecycleAndConfidence() {
        val settings = AppSettings()
        val today = 20_000L
        val ch = Chapter(id = "c1", bookId = "b1", title = "Polity Ch 1", startPage = 1, endPage = 25)

        val read = SpacedRepetitionEngine.markRead(ch, settings, today)
        assertEquals(ChapterStatus.READ, read.status)
        assertEquals(today + 1, read.nextRevisionAtEpochDay)

        val rev1 = SpacedRepetitionEngine.applyRevision(read, ConfidenceLevel.STRONG, 8, null, settings, today + 1)
        assertEquals(ChapterStatus.REV_1, rev1.status)
        assertEquals(today + 1 + 4, rev1.nextRevisionAtEpochDay)

        val weakReset = SpacedRepetitionEngine.applyRevision(rev1, ConfidenceLevel.WEAK, 3, "Date confusion", settings, today + 5)
        assertEquals(ChapterStatus.READ, weakReset.status)
        assertTrue(weakReset.isWeakPinned)
        assertEquals(0, weakReset.revisionStep)
        assertEquals(today + 6, weakReset.nextRevisionAtEpochDay)
    }

    @Test
    fun tocParserExtractsChaptersAndPages() {
        val raw = """
            1. the making of a global world 1-24
            2. print culture and the modern world 25
            3. resources and development 48
        """.trimIndent()
        val parsed = TocOcrParser.parseTocLines(raw, applyTitleCase = true)
        assertEquals(3, parsed.size)
        assertEquals("1. The Making Of A Global World", parsed[0].title)
        assertEquals(1, parsed[0].startPage)
        assertEquals(24, parsed[0].endPage)
        assertEquals(25, parsed[1].startPage)
        assertEquals(47, parsed[1].endPage)
    }

    @Test
    fun tocParserPreservesMughalRomanNumeralsYearsAndBlankPages() {
        val raw = """
            CONTENTS
            Chapter XII: Struggle for Empire in North India — Mughals and Afghans (1525–1556)
            Chapter XIII: Consolidation of the Mughal Empire — Age of Akbar
            Chapter XIV: The Deccan and South India (up to 1656)
            Chapter XV: India in the First Half of the Seventeenth Century
            Chapter XVI: Economic and Social Life and Cultural Developments Under the Mughals
            Chapter XVII: Climax and Disintegration of the Mughal Empire—1
            Chapter XVIII: Climax and Disintegration of the Mughal Empire—2
            Chapter XIX: Assessment and Review
        """.trimIndent()
        val result = TocOcrParser.parseTocAdaptive(raw, applyTitleCase = false)
        assertEquals(com.example.ocr.BookOcrLayout.ROMAN_HISTORY, result.detectedLayout)
        assertEquals(8, result.chapters.size)
        assertEquals("Chapter XII: Struggle for Empire in North India — Mughals and Afghans (1525–1556)", result.chapters[0].title)
        assertEquals("Chapter XVII: Climax and Disintegration of the Mughal Empire—1", result.chapters[5].title)
        assertEquals("Chapter XIX: Assessment and Review", result.chapters[7].title)
        result.chapters.forEach {
            assertEquals("Pages must remain blank when absent in ToC", 0, it.startPage)
            assertEquals("Pages must remain blank when absent in ToC", 0, it.endPage)
        }
        assertTrue(result.skippedNoiseLines.any { it.equals("CONTENTS", ignoreCase = true) })
    }

    @Test
    fun tocParserLearnsCustomProfileNoiseTokens() {
        val profile = TocOcrParser.buildLearnedProfile(
            name = "Satish Chandra Style",
            bookType = com.example.ocr.BookOcrLayout.ROMAN_HISTORY,
            rawText = "Chapter XII: Struggle for Empire\nChapter XIII: Age of Akbar\nSample Watermark",
            discardedLines = listOf("Sample Watermark"),
            existingProfiles = emptyList()
        )
        assertEquals("Satish Chandra Style", profile.name)
        assertTrue(profile.ignorePatterns.contains("Sample Watermark"))

        val reParsed = TocOcrParser.parseTocAdaptive(
            rawText = "Sample Watermark\nChapter XII: Struggle for Empire\nChapter XIII: Age of Akbar",
            customProfiles = listOf(profile),
            selectedProfileId = profile.id
        )
        assertEquals(2, reParsed.chapters.size)
        assertTrue(reParsed.skippedNoiseLines.contains("Sample Watermark"))
    }

    @Test
    fun nextSundayEpochDayAlwaysReturnsFutureOrUpcomingSunday() {
        // 2026-12-18 is a Friday (epochDay check via dayOfWeek)
        val today = SpacedRepetitionEngine.todayEpochDay()
        val sun = SpacedRepetitionEngine.nextSundayEpochDay(today)
        assertTrue(sun > today)
        assertEquals(java.util.Calendar.SUNDAY, SpacedRepetitionEngine.dayOfWeek(sun))
    }

    @Test
    fun paceEstimateDetectsBehindSchedule() {
        val today = 20_000L
        val book = Book(
            id = "b1",
            subject = "History",
            title = "Modern India",
            startDateEpochDay = today - 10,
            deadlineEpochDay = today + 2
        )
        val chapters = (1..10).map { i ->
            Chapter(id = "c$i", bookId = "b1", title = "Ch $i", startPage = 1, endPage = 20, status = ChapterStatus.UNREAD)
        }
        val pace = SpacedRepetitionEngine.estimateBookPace(book, chapters, today)
        assertEquals(10, pace.chaptersRemaining)
        assertTrue(pace.isBehind)
    }

    @Test
    fun aesGcmBackupRoundTrip() {
        val original = """{"books":[{"title":"Laxmikanth"}]}"""
        val encrypted = BackupCrypto.encrypt(original, "secret-passphrase")
        assertTrue(BackupCrypto.isEncrypted(encrypted))
        assertFalse(encrypted.contains("Laxmikanth"))
        val decrypted = BackupCrypto.decrypt(encrypted, "secret-passphrase")
        assertEquals(original, decrypted)
    }
}
