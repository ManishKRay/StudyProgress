package com.example

import com.example.data.model.AppSettings
import com.example.data.model.WeeklyTimetableCell
import com.example.data.model.WeeklyTimetableRow
import com.example.ui.components.TIMETABLE_SWATCHES
import com.example.ui.components.defaultColorfulWeeklyTemplate
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class TimetableAndCoverUnitTest {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val adapter = moshi.adapter(AppSettings::class.java)

    @Test
    fun defaultColorfulTemplate_hasSevenCellsPerRowAndValidColors() {
        val rows = defaultColorfulWeeklyTemplate()
        assertTrue(rows.isNotEmpty())
        val validKeys = TIMETABLE_SWATCHES.map { it.key }.toSet()
        rows.forEach { row ->
            assertEquals("Row ${row.startTime} should have 7 day cells", 7, row.cells.size)
            assertTrue("Row colorKey ${row.colorKey} must be valid", row.colorKey in validKeys)
            row.cells.forEach { cell ->
                assertTrue("Cell colorKey ${cell.colorKey} must be valid", cell.colorKey in validKeys)
            }
        }
    }

    @Test
    fun appSettings_roundTripsTimetableAndBookCovers() {
        val original = AppSettings(
            weeklyTimetable = listOf(
                WeeklyTimetableRow(
                    id = "r1",
                    startTime = "05:00",
                    endTime = "06:30",
                    colorKey = "rose",
                    alarmEnabled = true,
                    cells = List(7) { idx ->
                        WeeklyTimetableCell(
                            title = if (idx == 6) "Polity Revision" else "Polity",
                            subtitle = "NCERT, Laxmikanth",
                            colorKey = if (idx == 6) "lavender" else "rose"
                        )
                    }
                )
            ),
            bookCoverPaths = mapOf("book_1" to "/data/user/0/com.example/files/book_covers/book_1.jpg")
        )
        val json = adapter.toJson(original)
        val decoded = adapter.fromJson(json)
        assertNotNull(decoded)
        assertEquals(1, decoded!!.weeklyTimetable.size)
        assertEquals("Polity Revision", decoded.weeklyTimetable[0].cells[6].title)
        assertEquals(
            "/data/user/0/com.example/files/book_covers/book_1.jpg",
            decoded.bookCoverPaths["book_1"]
        )
    }

    @Test
    fun appSettings_legacyJsonWithoutNewFields_defaultsSafely() {
        val legacyJson = """{"activeExamProfileId":"default_exam","amoledBlack":true}"""
        val decoded = adapter.fromJson(legacyJson)
        assertNotNull(decoded)
        assertTrue(decoded!!.amoledBlack)
        assertTrue(decoded.weeklyTimetable.isEmpty())
        assertTrue(decoded.bookCoverPaths.isEmpty())
        assertTrue(decoded.bookEditions.isEmpty())
        assertTrue(decoded.bookNotes.isEmpty())
    }

    @Test
    fun generateChapterDrafts_createsTenChaptersSpanningTotalPages() {
        val drafts = com.example.ui.components.generateChapterDrafts(count = 10, totalPages = 300)
        assertEquals(10, drafts.size)
        assertEquals("Chapter 1", drafts.first().title)
        assertEquals("1", drafts.first().startPage)
        assertEquals("30", drafts.first().endPage)
        assertEquals("Chapter 10", drafts.last().title)
        assertEquals("271", drafts.last().startPage)
        assertEquals("300", drafts.last().endPage)
    }

    @Test
    fun generateChapterDrafts_preservesExistingCustomTitles() {
        val existing = listOf(
            com.example.ui.components.ManualChapterDraft(title = "Historical Background", startPage = "1", endPage = "18")
        )
        val regenerated = com.example.ui.components.generateChapterDrafts(count = 5, totalPages = 100, existing = existing)
        assertEquals(5, regenerated.size)
        assertEquals("Historical Background", regenerated[0].title)
        assertEquals("Chapter 2", regenerated[1].title)
    }
}
