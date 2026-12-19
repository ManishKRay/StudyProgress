package com.example.ai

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
    val modelUsed: String = "offline-engine"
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
