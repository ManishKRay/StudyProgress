package com.example.ai

import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory

sealed class VoiceAssistantAction {
    data class OpenTab(val tabName: String) : VoiceAssistantAction()
    data class FixText(val fixedText: String, val targetHint: String = "") : VoiceAssistantAction()
    data class SearchContent(val query: String, val targetTab: String = "") : VoiceAssistantAction()
    data class AddChapterPages(
        val bookTitle: String,
        val chapterTitle: String,
        val startPage: Int,
        val endPage: Int
    ) : VoiceAssistantAction()
    data class StartFocus(
        val minutes: Int,
        val mode: String = "FOCUS",
        val bookOrChapterQuery: String = ""
    ) : VoiceAssistantAction()
    data class ControlFocus(val command: String) : VoiceAssistantAction()
    data class AddTask(
        val title: String,
        val notes: String = "",
        val place: String = ""
    ) : VoiceAssistantAction()
    data class AddGrocery(
        val rawGroceryText: String,
        val place: String = ""
    ) : VoiceAssistantAction()
    data class LogNovelPage(
        val novelTitle: String,
        val page: Int
    ) : VoiceAssistantAction()
    data object ReadTodaySummary : VoiceAssistantAction()
    data class TrainAlias(
        val spokenPhrase: String,
        val correctedText: String
    ) : VoiceAssistantAction()
    data class AnswerOnly(val answer: String) : VoiceAssistantAction()
}

data class VoiceAssistantResult(
    val action: VoiceAssistantAction,
    val fixedInputText: String,
    val spokenReply: String,
    val actionSummary: String,
    val modelUsed: String = ""
)

sealed interface VoiceAssistantUiState {
    data object Idle : VoiceAssistantUiState
    data object Thinking : VoiceAssistantUiState
    data class Success(val result: VoiceAssistantResult) : VoiceAssistantUiState
    data class Error(val message: String) : VoiceAssistantUiState
}

data class VoicePageContext(
    val activeTab: String,
    val selectedBookTitle: String = "",
    val selectedChapterTitle: String = "",
    val bookTitles: List<String> = emptyList(),
    val chapterTitles: List<String> = emptyList(),
    val novelTitles: List<String> = emptyList(),
    val savedPlaces: List<String> = emptyList(),
    val overdueCount: Int = 0,
    val dueTodayCount: Int = 0,
    val openTasksCount: Int = 0,
    val focusRunning: Boolean = false,
    val focusPhaseLabel: String = "Focus",
    val trainingAliases: Map<String, String> = emptyMap(),
    val manualTextDraft: String = ""
) {
    fun pageDisplayName(): String = when (activeTab.uppercase()) {
        "TODAY" -> "Today"
        "TASKS" -> "Tasks & Grocery"
        "BOOKS" -> "Books & Chapters"
        "POMODORO" -> "Focus Timer"
        "NOVELS" -> "Novels"
        "STATS" -> "Stats"
        "SCAN" -> "Scan ToC"
        else -> activeTab
    }

    fun examplePrompts(): List<String> = when (activeTab.uppercase()) {
        "TASKS" -> listOf(
            "just 3 kilog chana dal at sarai station",
            "add task revise polity tomorrow",
            "fix text: 1/2 kg haldi powder @ sarai"
        )
        "BOOKS" -> listOf(
            "add chapter 3 fundamental rights page 45 to 68",
            "search fundamental rights",
            "fix text: ch 4 drctve prnciples p 69-82"
        )
        "POMODORO" -> listOf(
            "start 45 minute focus",
            "switch to short break",
            "pause timer"
        )
        "NOVELS" -> listOf(
            "log page 120 in atomic habits",
            "search atomic habits",
            "open focus timer"
        )
        "TODAY" -> listOf(
            "read my study summary for today",
            "open books tab",
            "just 2 kilog moong dal at sarai"
        )
        else -> listOf(
            "read today's summary",
            "open tasks tab",
            "start 25 minute focus"
        )
    }

    fun toPromptSummary(): String {
        val sb = StringBuilder()
        sb.appendLine("ACTIVE_PAGE: ${pageDisplayName()} ($activeTab)")
        if (selectedBookTitle.isNotBlank()) sb.appendLine("SELECTED_BOOK: $selectedBookTitle")
        if (selectedChapterTitle.isNotBlank()) sb.appendLine("SELECTED_CHAPTER: $selectedChapterTitle")
        if (bookTitles.isNotEmpty()) sb.appendLine("BOOKS: ${bookTitles.take(15).joinToString(" | ")}")
        if (chapterTitles.isNotEmpty()) sb.appendLine("CHAPTERS: ${chapterTitles.take(20).joinToString(" | ")}")
        if (novelTitles.isNotEmpty()) sb.appendLine("NOVELS: ${novelTitles.take(12).joinToString(" | ")}")
        if (savedPlaces.isNotEmpty()) sb.appendLine("PLACES: ${savedPlaces.take(12).joinToString(" | ")}")
        sb.appendLine("TODAY_COUNTS: overdue=$overdueCount, dueToday=$dueTodayCount, openTasks=$openTasksCount")
        sb.appendLine("FOCUS_STATUS: running=$focusRunning, phase=$focusPhaseLabel")
        if (trainingAliases.isNotEmpty()) {
            val aliases = trainingAliases.entries.take(30).joinToString("; ") { "${it.key} -> ${it.value}" }
            sb.appendLine("USER_TRAINED_WORDS: $aliases")
        }
        if (manualTextDraft.isNotBlank()) {
            sb.appendLine("MANUAL_TEXT_TO_FIX: ${manualTextDraft.take(600)}")
        }
        return sb.toString().trim()
    }
}

fun applyTrainingAliases(input: String, aliases: Map<String, String>): String {
    var result = input.trim()
    if (result.isBlank() || aliases.isEmpty()) return result
    aliases.entries
        .sortedByDescending { it.key.length }
        .forEach { (spoken, corrected) ->
            val key = spoken.trim()
            val value = corrected.trim()
            if (key.isNotBlank() && value.isNotBlank()) {
                val pattern = Regex("(?i)\\b${Regex.escape(key)}\\b")
                result = result.replace(pattern, value)
            }
        }
    return result
}

private data class VoiceActionPayload(
    val actionType: String? = "ANSWER_ONLY",
    val fixedText: String? = "",
    val spokenReply: String? = "Done.",
    val actionSummary: String? = null,
    val targetTab: String? = "",
    val query: String? = "",
    val title: String? = "",
    val bookTitle: String? = "",
    val startPage: Int? = 0,
    val endPage: Int? = null,
    val minutes: Int? = 25,
    val mode: String? = "FOCUS",
    val place: String? = "",
    val groceryText: String? = "",
    val spokenAlias: String? = "",
    val correctedAlias: String? = ""
)

private val voicePayloadAdapter by lazy {
    Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()
        .adapter(VoiceActionPayload::class.java)
}

fun parseVoiceAssistantResponse(jsonString: String, modelUsed: String = ""): VoiceAssistantResult {
    val payload = voicePayloadAdapter.fromJson(jsonString)
        ?: throw IllegalArgumentException("Invalid assistant JSON response.")
    val actionType = payload.actionType.orEmpty().trim().uppercase().ifBlank { "ANSWER_ONLY" }
    val fixedText = payload.fixedText.orEmpty().trim()
    val spokenReply = payload.spokenReply.orEmpty().trim().ifBlank { "Done." }
    val actionSummary = payload.actionSummary.orEmpty().trim().ifBlank { actionType.replace('_', ' ') }
    val targetTab = payload.targetTab.orEmpty().trim().uppercase()
    val query = payload.query.orEmpty().trim()
    val title = payload.title.orEmpty().trim()
    val bookTitle = payload.bookTitle.orEmpty().trim()
    val startPage = (payload.startPage ?: 0).coerceAtLeast(0)
    val endPage = (payload.endPage ?: startPage).coerceAtLeast(startPage)
    val minutes = (payload.minutes ?: 25).coerceIn(1, 180)
    val mode = payload.mode.orEmpty().trim().uppercase().ifBlank { "FOCUS" }
    val place = payload.place.orEmpty().trim()
    val groceryText = payload.groceryText.orEmpty().trim()
    val spokenAlias = payload.spokenAlias.orEmpty().trim()
    val correctedAlias = payload.correctedAlias.orEmpty().trim()

    val action = when (actionType) {
        "OPEN_TAB" -> VoiceAssistantAction.OpenTab(targetTab.ifBlank { "TODAY" })
        "FIX_TEXT" -> VoiceAssistantAction.FixText(fixedText = fixedText, targetHint = query)
        "SEARCH_CONTENT" -> VoiceAssistantAction.SearchContent(query = query.ifBlank { fixedText }, targetTab = targetTab)
        "ADD_CHAPTER_PAGES" -> VoiceAssistantAction.AddChapterPages(
            bookTitle = bookTitle,
            chapterTitle = title.ifBlank { fixedText },
            startPage = startPage,
            endPage = endPage
        )
        "START_FOCUS" -> VoiceAssistantAction.StartFocus(
            minutes = minutes,
            mode = mode,
            bookOrChapterQuery = query.ifBlank { title }
        )
        "CONTROL_FOCUS" -> VoiceAssistantAction.ControlFocus(command = mode.ifBlank { "PAUSE" })
        "ADD_TASK" -> VoiceAssistantAction.AddTask(
            title = title.ifBlank { fixedText },
            notes = query,
            place = place
        )
        "ADD_GROCERY" -> VoiceAssistantAction.AddGrocery(
            rawGroceryText = groceryText.ifBlank { fixedText },
            place = place
        )
        "LOG_NOVEL_PAGE" -> VoiceAssistantAction.LogNovelPage(
            novelTitle = title.ifBlank { bookTitle },
            page = startPage
        )
        "READ_TODAY_SUMMARY" -> VoiceAssistantAction.ReadTodaySummary
        "TRAIN_ALIAS" -> VoiceAssistantAction.TrainAlias(
            spokenPhrase = spokenAlias,
            correctedText = correctedAlias.ifBlank { fixedText }
        )
        else -> VoiceAssistantAction.AnswerOnly(spokenReply)
    }

    return VoiceAssistantResult(
        action = action,
        fixedInputText = fixedText,
        spokenReply = spokenReply,
        actionSummary = actionSummary,
        modelUsed = modelUsed
    )
}
