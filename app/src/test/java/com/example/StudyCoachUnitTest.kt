package com.example

import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.StudyUiState
import com.example.ui.components.computeStudyRecommendation
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StudyCoachUnitTest {

    @Test
    fun prioritizesOverdueOverDueTodayAndUnread() {
        val today = SpacedRepetitionEngine.todayEpochDay()
        val book = Book(id = "b1", subject = "History", title = "Modern India", deadlineEpochDay = today + 10)
        val chUnread = Chapter(id = "c1", bookId = "b1", orderIndex = 0, title = "Unread Ch", status = ChapterStatus.UNREAD)
        val chDue = Chapter(id = "c2", bookId = "b1", orderIndex = 1, title = "Due Ch", status = ChapterStatus.REV_1, nextRevisionAtEpochDay = today)
        val chOverdue = Chapter(id = "c3", bookId = "b1", orderIndex = 2, title = "Late Ch", status = ChapterStatus.REV_2, nextRevisionAtEpochDay = today - 2)

        val rec = computeStudyRecommendation(
            StudyUiState(
                books = listOf(book),
                chapters = listOf(chUnread, chDue, chOverdue),
                overdueChapters = listOf(chOverdue),
                dueTodayChapters = listOf(chDue)
            )
        )
        assertNotNull(rec)
        assertEquals("c3", rec!!.chapter.id)
        assertTrue(rec.isRevision)
    }

    @Test
    fun picksReadingBeforeUnreadAndHighYieldUnreadNext() {
        val today = SpacedRepetitionEngine.todayEpochDay()
        val book = Book(id = "b1", subject = "Polity", title = "Laxmikanth", deadlineEpochDay = today + 30)
        val chUnreadLow = Chapter(id = "c1", bookId = "b1", orderIndex = 0, title = "Intro", status = ChapterStatus.UNREAD, isHighYield = false)
        val chUnreadHigh = Chapter(id = "c2", bookId = "b1", orderIndex = 1, title = "Fundamental Rights", status = ChapterStatus.UNREAD, isHighYield = true)

        val recHigh = computeStudyRecommendation(
            StudyUiState(books = listOf(book), chapters = listOf(chUnreadLow, chUnreadHigh))
        )
        assertNotNull(recHigh)
        assertEquals("c2", recHigh!!.chapter.id)
        assertFalse(recHigh.isRevision)

        val chReading = chUnreadLow.copy(status = ChapterStatus.READING)
        val recReading = computeStudyRecommendation(
            StudyUiState(books = listOf(book), chapters = listOf(chReading, chUnreadHigh))
        )
        assertEquals("c1", recReading!!.chapter.id)
        assertEquals("Continue Reading", recReading.badge)
    }
}
