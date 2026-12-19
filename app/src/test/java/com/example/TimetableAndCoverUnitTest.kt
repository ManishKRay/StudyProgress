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

    @Test
    fun generateChapterDrafts_withoutTotalPages_doesNotAutoDistributePages() {
        val drafts = com.example.ui.components.generateChapterDrafts(count = 10, totalPages = 0)
        assertEquals(10, drafts.size)
        drafts.forEach { d ->
            assertEquals("", d.startPage)
            assertEquals("", d.endPage)
        }
    }

    @Test
    fun appSettings_minimalDefaultsKeepNovelsOnAndPersistPreferences() {
        val defaults = AppSettings()
        assertTrue("Novels tab should stay enabled by default", defaults.enableNovelsSection)
        assertEquals(false, defaults.enableHeatmap)
        assertEquals(false, defaults.enableVoiceMemos)
        assertEquals(false, defaults.enableStudyTechniques)
        assertEquals(false, defaults.enableMockTests)

        val customized = defaults.copy(
            rememberLastTab = true,
            lastActiveTab = "books",
            minimizedSettingsSections = listOf("display", "backup"),
            ocrNoiseTokens = listOf("Published by XYZ")
        )
        val decoded = adapter.fromJson(adapter.toJson(customized))
        assertNotNull(decoded)
        assertTrue(decoded!!.rememberLastTab)
        assertEquals("books", decoded.lastActiveTab)
        assertEquals(listOf("display", "backup"), decoded.minimizedSettingsSections)
        assertEquals(listOf("Published by XYZ"), decoded.ocrNoiseTokens)
    }

    @Test
    fun novelChapters_andStatsBinMinimize_roundTrip() {
        val original = AppSettings(
            novelChapters = mapOf(
                "novel_1" to listOf(
                    com.example.data.model.NovelChapterItem(id = "nc1", title = "Prologue", isDone = true),
                    com.example.data.model.NovelChapterItem(id = "nc2", title = "Chapter 1", isDone = false)
                )
            ),
            bookCoverPaths = mapOf("novel_novel_1" to "/data/files/cover_novel_1.jpg"),
            minimizedSettingsSections = listOf("stats_recycle_bin")
        )
        val decoded = adapter.fromJson(adapter.toJson(original))
        assertNotNull(decoded)
        val chs = decoded!!.novelChapters["novel_1"].orEmpty()
        assertEquals(2, chs.size)
        assertEquals("Prologue", chs[0].title)
        assertTrue(chs[0].isDone)
        assertTrue("stats_recycle_bin" in decoded.minimizedSettingsSections)
    }

    @Test
    fun inferTocPageRanges_computesEndPagesFromNextStartAndTotal() {
        val raw = listOf(
            "Part I: Origins" to 1,
            "Part II: Expansion" to 42,
            "Epilogue" to 120
        )
        val parsed = com.example.data.remote.OnlineBookSearchService.inferTocPageRanges(raw, totalPages = 150)
        assertEquals(3, parsed.size)
        assertEquals("Part I: Origins", parsed[0].title)
        assertEquals(1, parsed[0].startPage)
        assertEquals(41, parsed[0].endPage)
        assertEquals(42, parsed[1].startPage)
        assertEquals(119, parsed[1].endPage)
        assertEquals(120, parsed[2].startPage)
        assertEquals(150, parsed[2].endPage)
    }

    @Test
    fun novelChapterPages_andRecentAccessMaps_roundTripSafely() {
        val original = AppSettings(
            novelChapters = mapOf(
                "n1" to listOf(
                    com.example.data.model.NovelChapterItem(
                        id = "c1",
                        title = "The Beginning",
                        isDone = true,
                        startPage = 1,
                        endPage = 24
                    )
                )
            ),
            bookLastAccessedAt = mapOf("b1" to 1700000100L),
            novelLastAccessedAt = mapOf("n1" to 1700000200L),
            novelOnlineUrls = mapOf("n1" to "https://archive.org/details/example")
        )
        val decoded = adapter.fromJson(adapter.toJson(original))
        assertNotNull(decoded)
        val ch = decoded!!.novelChapters["n1"]!!.first()
        assertEquals("p.1–24", ch.pageRangeLabel)
        assertEquals(1700000100L, decoded.bookLastAccessedAt["b1"])
        assertEquals(1700000200L, decoded.novelLastAccessedAt["n1"])
        assertEquals("https://archive.org/details/example", decoded.novelOnlineUrls["n1"])
    }

    @Test
    fun folderPathUtils_normalizesAndComputesDirectChildren() {
        val utils = com.example.ui.components.FolderPathUtils
        assertEquals("Polity/Modern/Notes", utils.normalize("  Polity /  Modern / Notes  "))
        assertEquals("Polity/Modern", utils.parentOf("Polity/Modern/Notes"))
        assertEquals("", utils.parentOf("Polity"))
        assertTrue(utils.isSameOrDescendant("Polity/Modern/Notes", "polity/modern"))
        assertEquals(false, utils.isSameOrDescendant("PolityX/Notes", "Polity"))

        val all = utils.allFolderPaths(
            itemPaths = listOf("History/Ancient/Indus", "History/Modern"),
            customFolders = listOf("Polity/Constitution")
        )
        assertEquals(listOf("History", "Polity"), utils.directChildFolders(all, ""))
        assertEquals(listOf("History/Ancient", "History/Modern"), utils.directChildFolders(all, "History"))
        assertEquals(listOf("History/Ancient/Indus"), utils.directChildFolders(all, "History/Ancient"))
    }

    @Test
    fun appSettings_foldersPomodoroAndTodayCollapsed_roundTripSafely() {
        val defaults = AppSettings()
        assertTrue("calendar" in defaults.todayCollapsedSections)
        assertTrue("queue_filters" in defaults.todayCollapsedSections)
        assertTrue("upcoming" in defaults.todayCollapsedSections)

        val custom = defaults.copy(
            bookFolderPaths = mapOf("b1" to "Polity/Laxmikanth"),
            novelFolderPaths = mapOf("n1" to "Sci-Fi/Dune"),
            customBookFolders = listOf("Polity/Notes"),
            customNovelFolders = listOf("Sci-Fi/Classics"),
            pomodoroSessionsToday = 4,
            pomodoroLastDateEpochDay = 20400L,
            todayCollapsedSections = listOf("schedule", "streak")
        )
        val decoded = adapter.fromJson(adapter.toJson(custom))
        assertNotNull(decoded)
        assertEquals("Polity/Laxmikanth", decoded!!.bookFolderPaths["b1"])
        assertEquals("Sci-Fi/Dune", decoded.novelFolderPaths["n1"])
        assertEquals(listOf("Polity/Notes"), decoded.customBookFolders)
        assertEquals(listOf("Sci-Fi/Classics"), decoded.customNovelFolders)
        assertEquals(4, decoded.pomodoroSessionsToday)
        assertEquals(20400L, decoded.pomodoroLastDateEpochDay)
        assertEquals(listOf("schedule", "streak"), decoded.todayCollapsedSections)
    }

    @Test
    fun focusAnalyticsCalculator_aggregatesWeeklyAndSubjects() {
        val today = 20400L
        val logs = listOf(
            com.example.data.model.PomodoroLogEntry("p1", today, 1000L, 25, "b1", "Laxmikanth", "Ch 1", "Polity"),
            com.example.data.model.PomodoroLogEntry("p2", today, 2000L, 25, "b1", "Laxmikanth", "Ch 2", "Polity"),
            com.example.data.model.PomodoroLogEntry("p3", today - 1, 3000L, 45, "b2", "Spectrum", "Ch 5", "History")
        )
        val week = com.example.ui.components.FocusAnalyticsCalculator.lastSevenDays(today, logs, emptyList())
        assertEquals(7, week.size)
        assertEquals(50, week.last().minutes)
        assertTrue(week.last().isToday)
        assertEquals(45, week[5].minutes)

        val subjects = com.example.ui.components.FocusAnalyticsCalculator.subjectBreakdown(logs)
        assertEquals("Polity" to 50, subjects[0])
        assertEquals("History" to 45, subjects[1])
    }

    @Test
    fun appSettings_pomodoroHistoryAndFolderMemory_roundTripSafely() {
        val original = AppSettings(
            pomodoroAutoAdvance = false,
            pomodoroLogs = listOf(
                com.example.data.model.PomodoroLogEntry("l1", 20400L, 5000L, 25, "b1", "Book", "Ch 1", "Math")
            ),
            booksFolderViewEnabled = true,
            novelsFolderViewEnabled = true,
            lastBookFolderPath = "Polity/Notes",
            lastNovelFolderPath = "Sci-Fi",
            folderColors = mapOf("book:polity" to "amber", "novel:sci-fi" to "indigo")
        )
        val decoded = adapter.fromJson(adapter.toJson(original))
        assertNotNull(decoded)
        assertEquals(false, decoded!!.pomodoroAutoAdvance)
        assertEquals(1, decoded.pomodoroLogs.size)
        assertEquals("Math", decoded.pomodoroLogs[0].subject)
        assertTrue(decoded.booksFolderViewEnabled)
        assertTrue(decoded.novelsFolderViewEnabled)
        assertEquals("Polity/Notes", decoded.lastBookFolderPath)
        assertEquals("Sci-Fi", decoded.lastNovelFolderPath)
        assertEquals("amber", decoded.folderColors["book:polity"])
    }

    @Test
    fun googleMapsLinkParser_parsesCommonFormats() {
        val parser = com.example.ui.components.GoogleMapsLinkParser

        val placeUrl = parser.parse("https://www.google.com/maps/place/Central+Market/@28.6139,77.2090,17z/data=!3m1!4b1!3d28.6145!4d77.2099")
        assertNotNull(placeUrl)
        assertEquals(28.6145, placeUrl!!.latitude, 0.0001)
        assertEquals(77.2099, placeUrl.longitude, 0.0001)
        assertEquals("Central Market", placeUrl.label)

        val queryUrl = parser.parse("https://www.google.com/maps/search/?api=1&query=19.0760%2C72.8777")
        assertNotNull(queryUrl)
        assertEquals(19.0760, queryUrl!!.latitude, 0.0001)
        assertEquals(72.8777, queryUrl.longitude, 0.0001)

        val geoUri = parser.parse("geo:12.9716,77.5946?q=12.9716,77.5946(City+Library)")
        assertNotNull(geoUri)
        assertEquals(12.9716, geoUri!!.latitude, 0.0001)
        assertEquals(77.5946, geoUri.longitude, 0.0001)
        assertEquals("City Library", geoUri.label)

        val raw = parser.parse("28.5355, 77.3910")
        assertNotNull(raw)
        assertEquals(28.5355, raw!!.latitude, 0.0001)
        assertEquals(77.3910, raw.longitude, 0.0001)

        assertEquals(null, parser.parse("no location here"))
    }

    @Test
    fun todoTaskHelper_filtersTodayUpcomingAndClampsEditableRadius() {
        val helper = com.example.ui.components.TodoTaskHelper
        val today = helper.localDateToEpochDay(2026, 11, 18) // Dec 18, 2026

        assertEquals(25, helper.clampRadius(5))
        assertEquals(350, helper.clampRadius(350))
        assertEquals(5000, helper.clampRadius(9999))
        assertEquals(175, helper.parseRadiusInput("175m"))
        assertEquals(1000, helper.parseRadiusInput("1000"))
        assertEquals("1 km", helper.formatRadius(1000))
        assertEquals("325m", helper.formatRadius(325))

        val tOverdue = com.example.data.model.TodoTaskItem(id = "1", title = "Pay bill", dueEpochDay = today - 2)
        val tToday = com.example.data.model.TodoTaskItem(id = "2", title = "Buy milk", dueEpochDay = today, reminderEnabled = true, reminderHour = 17, reminderMinute = 30)
        val tTomorrow = com.example.data.model.TodoTaskItem(id = "3", title = "Visit market", dueEpochDay = today + 1, locationAlertEnabled = true, locationName = "Market", latitude = 28.6, longitude = 77.2, radiusMeters = 325)
        val tLater = com.example.data.model.TodoTaskItem(id = "4", title = "Submit form", dueEpochDay = today + 5, reminderEnabled = true, reminderHour = 10, reminderMinute = 0)
        val tDone = com.example.data.model.TodoTaskItem(id = "5", title = "Done task", dueEpochDay = today, isDone = true)

        val all = listOf(tLater, tDone, tTomorrow, tToday, tOverdue)
        val todayList = helper.filterTasks(all, com.example.ui.components.TodoFilterMode.TODAY, today)
        assertEquals(listOf("1", "2"), todayList.map { it.id })

        val upcomingList = helper.filterTasks(all, com.example.ui.components.TodoFilterMode.UPCOMING, today)
        assertEquals(listOf("3", "4"), upcomingList.map { it.id })

        val timedList = helper.filterTasks(all, com.example.ui.components.TodoFilterMode.TIMED, today)
        assertEquals(listOf("2", "4"), timedList.map { it.id })

        val placeList = helper.filterTasks(all, com.example.ui.components.TodoFilterMode.PLACES, today)
        assertEquals(listOf("3"), placeList.map { it.id })

        val doneList = helper.filterTasks(all, com.example.ui.components.TodoFilterMode.DONE, today)
        assertEquals(listOf("5"), doneList.map { it.id })

        assertEquals("Today", helper.dateBadgeLabel(today, today))
        assertEquals("Tomorrow", helper.dateBadgeLabel(today + 1, today))
        assertTrue(helper.dateBadgeLabel(today - 2, today).startsWith("Overdue"))
    }
}
