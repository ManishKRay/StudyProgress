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
        assertEquals("अध्याय 2: भारत में राष्ट्रवाद - Part Ii", hi)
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
        assertEquals("The Making Of A Global World", parsed[0].title)
        assertEquals(1, parsed[0].startPage)
        assertEquals(24, parsed[0].endPage)
        assertEquals(25, parsed[1].startPage)
        assertEquals(47, parsed[1].endPage)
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
