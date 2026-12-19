package com.example.data.model

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.squareup.moshi.JsonClass

enum class ChapterStatus(val defaultLabel: String, val stepOrder: Int) {
    UNREAD("Unread", 0),
    READING("Reading", 1),
    READ("Read", 2),
    REV_1("Rev 1 (Day 1)", 3),
    REV_2("Rev 2 (Day 4)", 4),
    REV_3("Rev 3 (Day 7)", 5),
    MASTERED("Mastered", 6)
}

enum class ConfidenceLevel(val label: String) {
    STRONG("Strong"),
    SHAKY("Shaky"),
    WEAK("Weak")
}

enum class EnergyLevel(val label: String) {
    HEAVY("Heavy"),
    MEDIUM("Medium"),
    LIGHT("Light")
}

enum class PyqFrequency(val label: String) {
    HIGH("High PYQ"),
    MEDIUM("Med PYQ"),
    LOW("Low PYQ"),
    NONE("No Tag")
}

enum class IntervalPreset(val title: String, val days: List<Int>) {
    CLASSIC_147("1 – 4 – 7 Days (Default)", listOf(1, 4, 7)),
    LONG_TERM("1 – 3 – 7 – 21 – 30 Days", listOf(1, 3, 7, 21, 30)),
    CRASH_124("1 – 2 – 4 Days (Crash)", listOf(1, 2, 4)),
    CUSTOM("Custom Intervals", listOf(1, 4, 7))
}

enum class AccentPreset(val label: String) {
    CALM_TEAL("Calm Teal"),
    FOCUS_INDIGO("Focus Indigo"),
    WARM_AMBER("Warm Amber"),
    MINT("Mint")
}

enum class FontOption(val label: String) {
    SYSTEM("System Default"),
    INTER("Inter"),
    SERIF("Serif")
}

enum class TextSizeOption(val label: String) {
    COMPACT("Compact"),
    STANDARD("Standard"),
    LARGE("Large")
}

enum class WidgetThemeStyle(val label: String) {
    AUTO("Auto"),
    AMOLED("AMOLED"),
    DARK("Dark"),
    COLORFUL("Colorful")
}

enum class StreakThreshold(val label: String) {
    ONE_CHAPTER("1 Chapter Read"),
    TEN_PAGES("10 Pages Read"),
    ONE_REVISION("1 Revision Done"),
    FIFTEEN_MIN_FOCUS("15m Focus Timer")
}

enum class NovelShelf(val label: String) {
    WANT_TO_READ("Want to Read"),
    CURRENTLY_READING("Currently Reading"),
    FINISHED("Finished")
}

enum class StudyBlockType(val label: String) {
    NEW_READING("New Reading"),
    REVISIONS_147("1–4–7 Revisions"),
    WEAK_REVIEW("Weak-Spot Review")
}

@JsonClass(generateAdapter = true)
data class SubTopicItem(
    val id: String,
    val title: String,
    val isDone: Boolean = false,
    val parentId: String? = null
)

@JsonClass(generateAdapter = true)
data class ColdStartCard(
    val id: String,
    val prompt: String,
    val answerHint: String
)

@JsonClass(generateAdapter = true)
data class HolidayRange(
    val id: String,
    val label: String,
    val startEpochDay: Long,
    val endEpochDay: Long
)

@JsonClass(generateAdapter = true)
data class WeeklyTimetableCell(
    val title: String = "",
    val subtitle: String = "",
    val colorKey: String = "blue"
)

@JsonClass(generateAdapter = true)
data class WeeklyTimetableRow(
    val id: String,
    val startTime: String = "06:00",
    val endTime: String = "07:00",
    val colorKey: String = "blue",
    val alarmEnabled: Boolean = true,
    val cells: List<WeeklyTimetableCell> = List(7) { WeeklyTimetableCell(colorKey = "blue") }
)

@Entity(tableName = "exam_profiles")
@JsonClass(generateAdapter = true)
data class ExamProfile(
    @PrimaryKey val id: String,
    val name: String,
    val targetExamDateEpochDay: Long,
    val dailyGoalChapters: Int = 1,
    val dailyGoalPages: Int = 20,
    val isArchived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "books")
@JsonClass(generateAdapter = true)
data class Book(
    @PrimaryKey val id: String,
    val examProfileId: String? = null, // null means shared across exam profiles
    val subject: String,
    val examTier: String = "",
    val paper: String = "",
    val title: String,
    val seriesName: String = "",
    val volumeNumber: Int = 0,
    val startDateEpochDay: Long? = null,
    val deadlineEpochDay: Long? = null,
    val pdfUri: String? = null,
    val pdfUrl: String? = null,
    val isPdfOfflineCached: Boolean = false,
    val localCachedPdfPath: String? = null,
    val lastReadPage: Int = 0,
    val totalPages: Int = 0,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "chapters")
@JsonClass(generateAdapter = true)
data class Chapter(
    @PrimaryKey val id: String,
    val bookId: String,
    val orderIndex: Int = 0,
    val title: String,
    val startPage: Int = 1,
    val endPage: Int = 20,
    val status: ChapterStatus = ChapterStatus.UNREAD,
    val customStatusLabel: String = "",
    val startDateEpochDay: Long? = null,
    val deadlineEpochDay: Long? = null,
    val completedReadAt: Long? = null,
    val rev1DoneAt: Long? = null,
    val rev2DoneAt: Long? = null,
    val rev3DoneAt: Long? = null,
    val nextRevisionAtEpochDay: Long? = null,
    val revisionStep: Int = 0,
    val lastConfidence: ConfidenceLevel? = null,
    val isWeakPinned: Boolean = false,
    val mistakeTag: String = "",
    val isHighYield: Boolean = false,
    val energyLevel: EnergyLevel = EnergyLevel.MEDIUM,
    val pyqFrequency: PyqFrequency = PyqFrequency.NONE,
    val pyqDone: Boolean = false,
    val notes: String = "",
    val cornellCues: String = "",
    val cornellAnswers: String = "",
    val feynmanCheckDone: Boolean = false,
    val sq3rMask: Int = 0,
    val subTopicsJson: String = "[]",
    val confidenceHistoryJson: String = "[]",
    val coldStartCardsJson: String = "[]",
    val linkedChapterIdsJson: String = "[]",
    val dependsOnChapterId: String? = null,
    val focusSecondsSpent: Long = 0L,
    val pdfStartPage: Int = 0,
    val lastViewedPdfPage: Int = 0,
    val bilingualGlossary: String = "",
    val photoAttachmentsJson: String = "[]",
    val voiceMemoPath: String? = null,
    val snoozeCount: Int = 0,
    val resetToWeakCount: Int = 0,
    val isDeleted: Boolean = false,
    val deletedAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
) {
    val hasPageRange: Boolean get() = startPage > 0 && endPage >= startPage
    val pageCount: Int get() = if (hasPageRange) (endPage - startPage + 1).coerceAtLeast(1) else 0
    val pageRangeLabel: String get() = if (hasPageRange) "p.$startPage-$endPage ($pageCount p)" else ""
}

@Entity(tableName = "revision_logs")
@JsonClass(generateAdapter = true)
data class RevisionLog(
    @PrimaryKey val id: String,
    val chapterId: String,
    val bookId: String,
    val stage: ChapterStatus,
    val confidence: ConfidenceLevel,
    val score1To10: Int,
    val loggedAtMillis: Long = System.currentTimeMillis(),
    val wasOnTime: Boolean = true,
    val durationSeconds: Long = 0L
)

@Entity(tableName = "mock_tests")
@JsonClass(generateAdapter = true)
data class MockTestEntry(
    @PrimaryKey val id: String,
    val examProfileId: String,
    val title: String,
    val subject: String,
    val dateEpochDay: Long,
    val scorePercent: Int,
    val pyqWeight: PyqFrequency = PyqFrequency.MEDIUM,
    val linkedChapterIdsJson: String = "[]",
    val notes: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_activity_days")
@JsonClass(generateAdapter = true)
data class StudyActivityDay(
    @PrimaryKey val epochDay: Long,
    val chaptersReadCount: Int = 0,
    val pagesReadCount: Int = 0,
    val revisionsDoneCount: Int = 0,
    val focusMinutes: Int = 0,
    val isRestDay: Boolean = false,
    val freezeUsed: Boolean = false,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "novels")
@JsonClass(generateAdapter = true)
data class NovelBook(
    @PrimaryKey val id: String,
    val title: String,
    val author: String = "",
    val shelf: NovelShelf = NovelShelf.CURRENTLY_READING,
    val currentPage: Int = 0,
    val totalPages: Int = 250,
    val currentChapter: String = "",
    val rating: Int = 0,
    val quotesJson: String = "[]",
    val reflection: String = "",
    val pdfUri: String? = null,
    val lastBreakAt: Long? = null,
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "study_blocks")
@JsonClass(generateAdapter = true)
data class StudyBlock(
    @PrimaryKey val id: String,
    val label: String,
    val startHour: Int,
    val startMinute: Int,
    val blockType: StudyBlockType,
    val isEnabled: Boolean = true
)

@Entity(tableName = "parking_lot_notes")
@JsonClass(generateAdapter = true)
data class ParkingLotNote(
    @PrimaryKey val id: String,
    val text: String,
    val chapterTitle: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val isResolved: Boolean = false
)

@JsonClass(generateAdapter = true)
data class NovelChapterItem(
    val id: String,
    val title: String,
    val isDone: Boolean = false,
    val notes: String = "",
    val startPage: Int = 0,
    val endPage: Int = 0
) {
    val hasPages: Boolean get() = startPage > 0 && endPage >= startPage
    val pageRangeLabel: String
        get() = when {
            startPage > 0 && endPage > startPage -> "p.$startPage–$endPage"
            startPage > 0 -> "p.$startPage"
            else -> ""
        }
}

@JsonClass(generateAdapter = true)
data class OcrTrainingProfile(
    val id: String,
    val name: String,
    val bookType: String, // e.g., "History / Roman", "Science / Decimal", "Exam / NCERT", "Hindi / Devanagari", "Custom"
    val chapterPrefixRegex: String = "",
    val ignorePatterns: List<String> = emptyList(),
    val keepRomanNumerals: Boolean = true,
    val samplesCount: Int = 1,
    val updatedAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class AppSettings(
    val activeExamProfileId: String = "default_exam",
    val amoledBlack: Boolean = false,
    val accentPreset: AccentPreset = AccentPreset.CALM_TEAL,
    val fontOption: FontOption = FontOption.INTER,
    val textSizeOption: TextSizeOption = TextSizeOption.STANDARD,
    val warmNightTint: Boolean = false,
    val intervalPreset: IntervalPreset = IntervalPreset.CLASSIC_147,
    val customIntervals: List<Int> = listOf(1, 4, 7),
    val streakThreshold: StreakThreshold = StreakThreshold.ONE_REVISION,
    val autoFreezeEnabled: Boolean = true,
    val freezeTokens: Int = 1,
    // Optional Feature Toggles (minimalist defaults — Novels kept ON!)
    val enableStreaks: Boolean = true,
    val enableHeatmap: Boolean = false,
    val enableExamCountdown: Boolean = true,
    val enableFocusTimer: Boolean = true,
    val enableVoiceMemos: Boolean = false,
    val enableRevisionAlarms: Boolean = true,
    val enableNovelsSection: Boolean = true,
    val enablePdfLinks: Boolean = true,
    val enableStudyTechniques: Boolean = false,
    val enableMockTests: Boolean = false,
    // Modes & Preferences
    val examWeekLockMode: Boolean = false,
    val interleavedQueue: Boolean = false,
    val highYieldOnly: Boolean = false,
    val requireRecallBeforeRevision: Boolean = false,
    val dailyRevisionCap: Int = 6,
    val mockThresholdDropPercent: Int = 60,
    // Alarm & Quiet Hours
    val alarmHour: Int = 7,
    val alarmMinute: Int = 30,
    val snoozeMinutes: Int = 30,
    val quietStartHour: Int = 23,
    val quietEndHour: Int = 6,
    val customAlarmToneUri: String? = null,
    val enableLockScreenTaskCard: Boolean = false,
    val widgetThemeStyle: WidgetThemeStyle = WidgetThemeStyle.AUTO,
    val enableTasksTab: Boolean = true,
    val todoTasks: List<TodoTaskItem> = emptyList(),
    val savedPlaces: List<SavedPlace> = emptyList(),
    val lastGroceryQuantities: Map<String, String> = emptyMap(),
    val lastGroceryPlaces: Map<String, String> = emptyMap(),
    val priceEntries: List<PriceEntry> = emptyList(),
    val trackedPriceItems: List<TrackedPriceItem> = emptyList(),
    val autoPriceCheckEnabled: Boolean = true,
    val autoPriceCheckIntervalHours: Int = 12,
    // Security
    val appLockEnabled: Boolean = false,
    val pinHash: String? = null,
    // Google Drive Backup & Multi-Device Sync
    val driveAutoBackupEnabled: Boolean = false,
    val driveWifiOnly: Boolean = true,
    val driveChargingOnly: Boolean = false,
    val driveEncryptedPassphraseSet: Boolean = false,
    val driveAccountEmail: String? = null,
    val driveLastSyncedAt: Long = 0L,
    val driveAutoSyncOnLaunch: Boolean = true,
    // Custom Status Labels & Holidays
    val customStatusLabels: Map<String, String> = emptyMap(),
    val holidayRanges: List<HolidayRange> = emptyList(),
    // Colorful Weekly Schedule Grid (Time x Mon-Sun)
    val weeklyTimetable: List<WeeklyTimetableRow> = emptyList(),
    // Book Cover Thumbnail Images (bookId -> local file path in app filesDir)
    val bookCoverPaths: Map<String, String> = emptyMap(),
    // Book Edition labels and free-form book notes (zero-migration extension)
    val bookEditions: Map<String, String> = emptyMap(),
    val bookNotes: Map<String, String> = emptyMap(),
    // Remember last open tab & minimized Settings sections
    val rememberLastTab: Boolean = true,
    val lastActiveTab: String = "TODAY",
    val minimizedSettingsSections: List<String> = emptyList(),
    // Persisted minimized sections on Today tab (clean uncluttered default)
    val todayCollapsedSections: List<String> = listOf("calendar", "queue_filters", "upcoming"),
    // On-device adaptive ML Kit ToC parser training profiles & learned noise tokens
    val ocrTrainingProfiles: List<OcrTrainingProfile> = emptyList(),
    val ocrNoiseTokens: List<String> = emptyList(),
    // Novel chapters (leisure reading checklist — no spaced repetition clutter)
    val novelChapters: Map<String, List<NovelChapterItem>> = emptyMap(),
    // Recent access timestamps for sorting Books & Novels (Recent Access)
    val bookLastAccessedAt: Map<String, Long> = emptyMap(),
    val novelLastAccessedAt: Map<String, Long> = emptyMap(),
    // Direct online reading/preview URLs for Novels
    val novelOnlineUrls: Map<String, String> = emptyMap(),
    // Nested Folder / Sub-folder paths (e.g., "Polity/Laxmikanth", "Fiction/Sci-Fi/Dune")
    val bookFolderPaths: Map<String, String> = emptyMap(),
    val novelFolderPaths: Map<String, String> = emptyMap(),
    val customBookFolders: List<String> = emptyList(),
    val customNovelFolders: List<String> = emptyList(),
    // Daily Pomodoro session counter & auto-cycle + history
    val pomodoroSessionsToday: Int = 0,
    val pomodoroLastDateEpochDay: Long = 0L,
    val pomodoroAutoAdvance: Boolean = true,
    val pomodoroLogs: List<PomodoroLogEntry> = emptyList(),
    // Remembered folder views & custom folder colors
    val booksFolderViewEnabled: Boolean = false,
    val novelsFolderViewEnabled: Boolean = false,
    val lastBookFolderPath: String = "",
    val lastNovelFolderPath: String = "",
    val folderColors: Map<String, String> = emptyMap(),
    // Active Focus Timer Persistence
    val activeFocusChapterId: String? = null,
    // Page-Aware 100% Offline Voice Assistant (on-device NLP + female voice TTS)
    val voiceAssistantEnabled: Boolean = true,
    val voiceAutoSpeakReply: Boolean = true,
    val voiceTrainingAliases: Map<String, String> = emptyMap()
)

@JsonClass(generateAdapter = true)
data class PriceEntry(
    val id: String,
    val itemName: String,
    val brand: String = "",
    val packSize: String = "",
    val price: Double,
    val storeName: String,
    val category: String = "Other",
    val isOnline: Boolean = false,
    val source: String = "MANUAL",
    val recordedAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class TrackedWebsiteStatus(
    val siteName: String,
    val url: String,
    val lastPrice: Double = 0.0,
    val lastCheckedAt: Long = 0L,
    val status: String = "PENDING", // PENDING, OK, BLOCKED, NOT_FOUND, ERROR
    val statusNote: String = ""
)

@JsonClass(generateAdapter = true)
data class TrackedPriceItem(
    val id: String,
    val itemName: String,
    val brand: String = "",
    val packSize: String = "",
    val category: String = "Other",
    val targetPrice: Double = 0.0,
    val trackedSites: List<String> = emptyList(),
    val customUrls: List<String> = emptyList(),
    val autoCheckEnabled: Boolean = true,
    val siteStatuses: List<TrackedWebsiteStatus> = emptyList(),
    val lastCheckedAt: Long = 0L,
    val createdAt: Long = System.currentTimeMillis()
)

@JsonClass(generateAdapter = true)
data class PomodoroLogEntry(
    val id: String,
    val epochDay: Long,
    val completedAtMillis: Long,
    val durationMinutes: Int,
    val bookId: String? = null,
    val bookTitle: String = "",
    val chapterTitle: String = "",
    val subject: String = ""
)

@JsonClass(generateAdapter = true)
data class SavedPlace(
    val id: String,
    val name: String,
    val latitude: Double,
    val longitude: Double,
    val defaultRadiusMeters: Int = 250
)

enum class TaskRecurrence(val label: String, val shortLabel: String) {
    NONE("Does not repeat", "Once"),
    DAILY("Every day", "Daily"),
    WEEKDAYS("Mon – Fri", "Weekdays"),
    WEEKLY("Every week", "Weekly"),
    MONTHLY("Every month", "Monthly"),
    CUSTOM("Custom interval", "Custom")
}

@JsonClass(generateAdapter = true)
data class GroceryChecklistItem(
    val id: String,
    val name: String,
    val quantity: String = "",
    val unit: String = "",
    val category: String = "Other",
    val isChecked: Boolean = false,
    val preferredPlace: String = "",
    val brand: String = "",
    val estimatedPrice: Double = 0.0
) {
    val hasQuantity: Boolean get() = quantity.trim().isNotBlank()

    val qtyLabel: String
        get() {
            val q = quantity.trim()
            if (q.isBlank()) return ""
            val u = unit.trim()
            return if (u.isNotBlank()) "$q $u" else q
        }
}

@JsonClass(generateAdapter = true)
data class TodoTaskItem(
    val id: String,
    val title: String,
    val notes: String = "",
    val dueEpochDay: Long? = null,
    val isDone: Boolean = false,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val reminderEnabled: Boolean = false,
    val locationName: String = "",
    val latitude: Double? = null,
    val longitude: Double? = null,
    val radiusMeters: Int = 250,
    val locationAlertEnabled: Boolean = false,
    val recurrence: TaskRecurrence = TaskRecurrence.NONE,
    val recurrenceIntervalDays: Int = 1,
    val recurrenceDaysOfWeek: List<Int> = emptyList(),
    val monthlyWeekendOnly: Boolean = false,
    val checklistItems: List<GroceryChecklistItem> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null
)
