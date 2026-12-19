package com.example.domain

import com.example.data.model.AppSettings
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.ConfidenceLevel
import com.example.data.model.IntervalPreset
import com.example.data.model.StreakThreshold
import com.example.data.model.StudyActivityDay
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.TimeZone
import kotlin.math.ceil

data class StreakSummary(
    val readingStreak: Int,
    val revisionStreak: Int,
    val freezeTokensAvailable: Int,
    val todayQualified: Boolean,
    val earnedMilestones: List<Int>
)

data class PaceEstimate(
    val chaptersRemaining: Int,
    val pagesRemaining: Int,
    val daysRemaining: Int,
    val chaptersPerDayNeeded: Double,
    val pagesPerDayNeeded: Double,
    val statusBadge: String,
    val isBehind: Boolean,
    val projectedFinishEpochDay: Long?
)

object SpacedRepetitionEngine {
    internal const val MILLIS_PER_DAY = 86_400_000L

    fun todayEpochDay(): Long {
        val cal = Calendar.getInstance()
        val offset = cal.get(Calendar.ZONE_OFFSET) + cal.get(Calendar.DST_OFFSET)
        return Math.floorDiv(cal.timeInMillis + offset, MILLIS_PER_DAY)
    }

    fun formatEpochDay(epochDay: Long, pattern: String = "yyyy-MM-dd"): String {
        val fmt = SimpleDateFormat(pattern, Locale.getDefault()).apply {
            timeZone = TimeZone.getTimeZone("UTC")
        }
        return fmt.format(Date(epochDay * MILLIS_PER_DAY))
    }

    fun formatEpochDayIso(epochDay: Long): String = formatEpochDay(epochDay, "yyyy-MM-dd")

    fun formatEpochDayShort(epochDay: Long): String = formatEpochDay(epochDay, "d MMM")

    fun formatEpochDayDayMonth(epochDay: Long): String = formatEpochDay(epochDay, "d/M")

    /** Returns Calendar.SUNDAY (1) .. Calendar.SATURDAY (7) for a given epochDay (API 24-safe). */
    fun dayOfWeek(epochDay: Long): Int {
        val cal = Calendar.getInstance(TimeZone.getTimeZone("UTC")).apply {
            timeInMillis = epochDay * MILLIS_PER_DAY
        }
        return cal.get(Calendar.DAY_OF_WEEK)
    }

    /** Returns the epochDay of the next upcoming Sunday (strictly after [fromEpochDay]). */
    fun nextSundayEpochDay(fromEpochDay: Long = todayEpochDay()): Long {
        val dow = dayOfWeek(fromEpochDay) // 1=Sun, 2=Mon, ..., 7=Sat
        val daysUntilSunday = if (dow == Calendar.SUNDAY) 7L else (8 - dow).toLong()
        return fromEpochDay + daysUntilSunday
    }

    /** Returns the epochDay for the Monday of the week containing [epochDay]. */
    fun startOfWeekMonday(epochDay: Long = todayEpochDay()): Long {
        val dow = dayOfWeek(epochDay)
        val offsetFromMonday = if (dow == Calendar.SUNDAY) 6L else (dow - Calendar.MONDAY).toLong()
        return epochDay - offsetFromMonday
    }

    fun formatPageRange(startPage: Int, endPage: Int): String =
        if (startPage > 0 && endPage >= startPage) "p.$startPage-$endPage" else ""

    fun activeIntervals(settings: AppSettings): List<Int> {
        return when (settings.intervalPreset) {
            IntervalPreset.CUSTOM -> settings.customIntervals.filter { it > 0 }.ifEmpty { listOf(1, 4, 7) }
            else -> settings.intervalPreset.days
        }
    }

    fun stageForStep(step: Int): ChapterStatus = when (step) {
        0 -> ChapterStatus.READ
        1 -> ChapterStatus.REV_1
        2 -> ChapterStatus.REV_2
        3 -> ChapterStatus.REV_3
        else -> ChapterStatus.MASTERED
    }

    fun displayStatusLabel(chapter: Chapter, settings: AppSettings): String {
        if (chapter.customStatusLabel.isNotBlank()) return chapter.customStatusLabel
        return settings.customStatusLabels[chapter.status.name] ?: chapter.status.defaultLabel
    }

    fun markRead(chapter: Chapter, settings: AppSettings, today: Long = todayEpochDay()): Chapter {
        val intervals = activeIntervals(settings)
        val firstInterval = intervals.firstOrNull() ?: 1
        val nextDay = adjustForHolidays(today + firstInterval, settings)
        val now = System.currentTimeMillis()
        val history = parseIntList(chapter.confidenceHistoryJson).toMutableList()
        if (history.isEmpty()) history.add(5)
        return chapter.copy(
            status = ChapterStatus.READ,
            startDateEpochDay = chapter.startDateEpochDay ?: today,
            completedReadAt = chapter.completedReadAt ?: now,
            revisionStep = 0,
            nextRevisionAtEpochDay = nextDay,
            confidenceHistoryJson = encodeIntList(history),
            updatedAt = now
        )
    }

    fun applyRevision(
        chapter: Chapter,
        confidence: ConfidenceLevel,
        score1To10: Int?,
        mistakeTag: String?,
        settings: AppSettings,
        today: Long = todayEpochDay()
    ): Chapter {
        val intervals = activeIntervals(settings)
        val now = System.currentTimeMillis()
        val history = parseIntList(chapter.confidenceHistoryJson).toMutableList()
        val effectiveScore = score1To10 ?: when (confidence) {
            ConfidenceLevel.STRONG -> 9
            ConfidenceLevel.SHAKY -> 6
            ConfidenceLevel.WEAK -> 3
        }
        history.add(effectiveScore.coerceIn(1, 10))

        return when (confidence) {
            ConfidenceLevel.STRONG -> {
                val nextStep = chapter.revisionStep + 1
                val newStatus = stageForStep(nextStep)
                val isMastered = nextStep > intervals.size
                val nextRevDay = if (isMastered) {
                    null
                } else {
                    val intervalDays = intervals.getOrElse(nextStep.coerceAtMost(intervals.lastIndex)) { 7 }
                    adjustForHolidays(today + intervalDays, settings)
                }
                chapter.copy(
                    status = if (isMastered) ChapterStatus.MASTERED else newStatus,
                    revisionStep = nextStep,
                    rev1DoneAt = if (nextStep >= 1 && chapter.rev1DoneAt == null) now else chapter.rev1DoneAt,
                    rev2DoneAt = if (nextStep >= 2 && chapter.rev2DoneAt == null) now else chapter.rev2DoneAt,
                    rev3DoneAt = if (nextStep >= 3 && chapter.rev3DoneAt == null) now else chapter.rev3DoneAt,
                    nextRevisionAtEpochDay = nextRevDay,
                    lastConfidence = confidence,
                    isWeakPinned = false,
                    confidenceHistoryJson = encodeIntList(history),
                    updatedAt = now
                )
            }
            ConfidenceLevel.SHAKY -> {
                val currentInterval = intervals.getOrElse(chapter.revisionStep.coerceIn(0, intervals.lastIndex)) { 4 }
                val nextRevDay = adjustForHolidays(today + currentInterval, settings)
                val currentStage = if (chapter.status == ChapterStatus.UNREAD || chapter.status == ChapterStatus.READING) {
                    ChapterStatus.REV_1
                } else chapter.status
                chapter.copy(
                    status = currentStage,
                    nextRevisionAtEpochDay = nextRevDay,
                    lastConfidence = confidence,
                    confidenceHistoryJson = encodeIntList(history),
                    updatedAt = now
                )
            }
            ConfidenceLevel.WEAK -> {
                val nextRevDay = adjustForHolidays(today + 1, settings)
                chapter.copy(
                    status = ChapterStatus.READ,
                    revisionStep = 0,
                    nextRevisionAtEpochDay = nextRevDay,
                    lastConfidence = confidence,
                    isWeakPinned = true,
                    mistakeTag = mistakeTag?.takeIf { it.isNotBlank() } ?: chapter.mistakeTag,
                    resetToWeakCount = chapter.resetToWeakCount + 1,
                    confidenceHistoryJson = encodeIntList(history),
                    updatedAt = now
                )
            }
        }
    }

    fun adjustForHolidays(epochDay: Long, settings: AppSettings): Long {
        var candidate = epochDay
        for (range in settings.holidayRanges.sortedBy { it.startEpochDay }) {
            if (candidate in range.startEpochDay..range.endEpochDay) {
                candidate = range.endEpochDay + 1
            }
        }
        return candidate
    }

    fun computeStreaks(
        days: List<StudyActivityDay>,
        settings: AppSettings,
        today: Long = todayEpochDay()
    ): StreakSummary {
        val byDay = days.associateBy { it.epochDay }
        fun qualifies(day: StudyActivityDay?): Boolean {
            if (day == null) return false
            if (day.isRestDay || day.freezeUsed) return true
            return when (settings.streakThreshold) {
                StreakThreshold.ONE_CHAPTER -> day.chaptersReadCount >= 1
                StreakThreshold.TEN_PAGES -> day.pagesReadCount >= 10
                StreakThreshold.ONE_REVISION -> day.revisionsDoneCount >= 1
                StreakThreshold.FIFTEEN_MIN_FOCUS -> day.focusMinutes >= 15
            }
        }

        fun countBack(predicate: (StudyActivityDay?) -> Boolean): Int {
            var streak = 0
            var cursor = if (predicate(byDay[today])) today else today - 1
            while (predicate(byDay[cursor])) {
                streak++
                cursor--
            }
            return streak
        }

        val readingStreak = countBack { d -> d != null && (d.chaptersReadCount > 0 || d.pagesReadCount > 0 || d.isRestDay || d.freezeUsed) }
        val revisionStreak = countBack { d -> d != null && (d.revisionsDoneCount > 0 || d.isRestDay || d.freezeUsed) }
        val mainStreak = countBack(::qualifies)
        val milestones = listOf(7, 14, 30, 60, 100).filter { mainStreak >= it }

        return StreakSummary(
            readingStreak = readingStreak,
            revisionStreak = revisionStreak,
            freezeTokensAvailable = settings.freezeTokens.coerceIn(0, 2),
            todayQualified = qualifies(byDay[today]),
            earnedMilestones = milestones
        )
    }

    fun estimateBookPace(
        book: Book,
        chapters: List<Chapter>,
        today: Long = todayEpochDay()
    ): PaceEstimate {
        val remainingChapters = chapters.filter {
            it.status == ChapterStatus.UNREAD || it.status == ChapterStatus.READING
        }
        val remChCount = remainingChapters.size
        val remPages = remainingChapters.sumOf { it.pageCount }
        val deadline = book.deadlineEpochDay
        if (deadline == null) {
            return PaceEstimate(
                chaptersRemaining = remChCount,
                pagesRemaining = remPages,
                daysRemaining = 0,
                chaptersPerDayNeeded = 0.0,
                pagesPerDayNeeded = 0.0,
                statusBadge = if (remChCount == 0) "Completed" else "No Deadline",
                isBehind = false,
                projectedFinishEpochDay = null
            )
        }
        val daysLeft = (deadline - today).coerceAtLeast(1).toInt()
        val chPerDay = remChCount.toDouble() / daysLeft
        val pgPerDay = remPages.toDouble() / daysLeft

        val completedCount = chapters.size - remChCount
        val start = book.startDateEpochDay ?: (book.createdAt / 86_400_000L)
        val elapsedDays = (today - start).coerceAtLeast(1)
        val avgChaptersPerDay = if (completedCount > 0) completedCount.toDouble() / elapsedDays else 0.5
        val projectedDaysNeeded = if (avgChaptersPerDay > 0.01) ceil(remChCount / avgChaptersPerDay).toLong() else 999L
        val projectedFinish = today + projectedDaysNeeded

        val (badge, behind) = when {
            remChCount == 0 -> "Completed" to false
            today > deadline -> "${today - deadline}d Overdue" to true
            projectedFinish > deadline -> "${(projectedFinish - deadline).coerceAtLeast(1)}d Behind" to true
            daysLeft <= 3 -> "Deadline Tight" to false
            else -> "On Track" to false
        }

        return PaceEstimate(
            chaptersRemaining = remChCount,
            pagesRemaining = remPages,
            daysRemaining = daysLeft,
            chaptersPerDayNeeded = chPerDay,
            pagesPerDayNeeded = pgPerDay,
            statusBadge = badge,
            isBehind = behind,
            projectedFinishEpochDay = if (remChCount == 0) today else projectedFinish
        )
    }

    private val romanNumeralRegex = Regex("^(?=[MDCLXVI]+$)M{0,4}(CM|CD|D?C{0,3})(XC|XL|L?X{0,3})(IX|IV|V?I{0,3})$", RegexOption.IGNORE_CASE)

    fun formatTitleCase(input: String): String {
        return input.split(Regex("(\\s+)")).joinToString(" ") { rawWord ->
            // Preserve pure Roman numerals (e.g. I, II, IV, XI, XII, XIX) and short ALL-CAPS acronyms (e.g. UPSC, NCERT, GDP)
            val core = rawWord.trim(':', ';', ',', '.', '(', ')', '-', '–', '—', '/')
            if (core.isNotEmpty() && romanNumeralRegex.matches(core) && (core.length >= 2 || core.equals("i", ignoreCase = true))) {
                rawWord.uppercase(Locale.getDefault())
            } else if (core.length in 2..5 && core.all { it.isUpperCase() }) {
                rawWord
            } else {
                val sb = StringBuilder()
                var capitalizeNext = true
                for (ch in rawWord) {
                    if (ch == '-' || ch == '/' || ch == '(' || ch == ':') {
                        sb.append(ch)
                        capitalizeNext = true
                    } else if (ch in 'a'..'z' || ch in 'A'..'Z') {
                        if (capitalizeNext) {
                            sb.append(ch.uppercaseChar())
                            capitalizeNext = false
                        } else {
                            sb.append(ch.lowercaseChar())
                        }
                    } else {
                        sb.append(ch)
                        if (ch.isLetter()) capitalizeNext = false
                    }
                }
                sb.toString()
            }
        }
    }

    fun parseIntList(json: String): List<Int> {
        val cleaned = json.trim().removePrefix("[").removeSuffix("]")
        if (cleaned.isBlank()) return emptyList()
        return cleaned.split(",").mapNotNull { it.trim().toIntOrNull() }
    }

    fun encodeIntList(items: List<Int>): String = items.joinToString(prefix = "[", postfix = "]")
}
