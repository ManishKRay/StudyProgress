package com.example.ai

import android.util.Log
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.Schema
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "StudyVoiceAssistant"
private const val PRIMARY_MODEL = "gemini-4-hydrogen"
private const val FALLBACK_MODEL = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded",
)

private val voiceActionSchema = Schema.obj(
    properties = mapOf(
        "actionType" to Schema.enumeration(
            values = listOf(
                "OPEN_TAB",
                "FIX_TEXT",
                "SEARCH_CONTENT",
                "ADD_CHAPTER_PAGES",
                "START_FOCUS",
                "CONTROL_FOCUS",
                "ADD_TASK",
                "ADD_GROCERY",
                "LOG_NOVEL_PAGE",
                "READ_TODAY_SUMMARY",
                "TRAIN_ALIAS",
                "ANSWER_ONLY"
            ),
            description = "The single best action matching the user's request on the current page."
        ),
        "fixedText" to Schema.string(
            description = "Clean, corrected spelling/punctuation/units/chapter-page formatting of the user's spoken or typed text."
        ),
        "spokenReply" to Schema.string(
            description = "Short, warm, natural 1-2 sentence reply suitable for speaking aloud in a calm female assistant voice."
        ),
        "actionSummary" to Schema.string(
            description = "Very short label summarizing the action, e.g. 'Added Chana Dal (3 kg) · Sarai Station' or 'Started 45m Focus'."
        ),
        "targetTab" to Schema.string(
            description = "Optional tab name: TODAY, TASKS, BOOKS, POMODORO, NOVELS, STATS, SCAN.",
            nullable = true
        ),
        "query" to Schema.string(
            description = "Search query, task notes, or target hint.",
            nullable = true
        ),
        "title" to Schema.string(
            description = "Task title, chapter title, or novel title.",
            nullable = true
        ),
        "bookTitle" to Schema.string(
            description = "Matched or spoken book title when adding or updating a chapter.",
            nullable = true
        ),
        "startPage" to Schema.integer(
            description = "Chapter start page or novel current page (0 if not specified).",
            nullable = true
        ),
        "endPage" to Schema.integer(
            description = "Chapter end page (0 if not specified).",
            nullable = true
        ),
        "minutes" to Schema.integer(
            description = "Focus or break duration in minutes (default 25 for focus, 5 short break, 15 long break).",
            nullable = true
        ),
        "mode" to Schema.string(
            description = "For START_FOCUS: FOCUS, SHORT_BREAK, LONG_BREAK, STOPWATCH. For CONTROL_FOCUS: PAUSE, RESUME, RESET, STOP.",
            nullable = true
        ),
        "place" to Schema.string(
            description = "Optional shop/market or location name, e.g. Sarai Station or Sarai.",
            nullable = true
        ),
        "groceryText" to Schema.string(
            description = "For ADD_GROCERY: cleaned line(s) formatted like 'Chana Dal 3 kg @ Sarai Station'.",
            nullable = true
        ),
        "spokenAlias" to Schema.string(
            description = "For TRAIN_ALIAS: the spoken/misheard phrase to remember.",
            nullable = true
        ),
        "correctedAlias" to Schema.string(
            description = "For TRAIN_ALIAS: the exact corrected text to replace it with.",
            nullable = true
        )
    ),
    optionalProperties = listOf(
        "targetTab",
        "query",
        "title",
        "bookTitle",
        "startPage",
        "endPage",
        "minutes",
        "mode",
        "place",
        "groceryText",
        "spokenAlias",
        "correctedAlias"
    )
)

private val systemInstructionContent = content {
    text(
        """
        You are Mira, a calm, helpful female mini AI voice assistant built into the StudyProgress Android app.
        Your job is to understand noisy voice dictation, Hinglish/Indian-English speech, and messy manual typing,
        auto-fix it according to the active page, and choose the single best structured app action.

        Rules:
        1. Always apply USER_TRAINED_WORDS when cleaning spellings or names.
        2. Fix typos, filler words ('just', 'uh', 'please', 'add', 'buy'), units ('kilog'->'kg', 'grms'->'g', 'darjan'->'dozen'),
           fractions ('half'->'0.5', '1/2'->'0.5', 'dedh'->'1.5', 'dhai'->'2.5', 'pao'->'250 g'), and chapter/page shorthand
           ('ch 3 fundmntal rghts p 45-68' -> 'Chapter 3: Fundamental Rights', startPage=45, endPage=68).
        3. For groceries (including Indian items like chana dal, moong dal, haldi, jeera, garam masala), use ADD_GROCERY
           and put clean item lines with quantity, unit, and market in 'groceryText', and market name in 'place' (e.g. Sarai Station).
        4. For study tasks/reminders that are not groceries, use ADD_TASK.
        5. When the user gives chapter + page numbers, use ADD_CHAPTER_PAGES and match the closest book in BOOKS or SELECTED_BOOK.
        6. When the user asks to search books, chapters, notes, or tasks, use SEARCH_CONTENT.
        7. When the user asks to start/switch focus/Pomodoro/break, use START_FOCUS; for pause/resume/reset/stop use CONTROL_FOCUS.
        8. When the user says 'log page X in <novel>', use LOG_NOVEL_PAGE.
        9. When the user asks to teach a word (e.g. 'when I say X mean Y' or 'remember X as Y'), use TRAIN_ALIAS.
        10. When the user only wants messy text cleaned/rewritten for the current page, use FIX_TEXT and put the clean text in 'fixedText'.
        11. When the user asks for today's study summary/news/status, use READ_TODAY_SUMMARY.
        12. Keep 'spokenReply' warm, concise (1-2 short sentences), natural for text-to-speech, with no markdown symbols.
        """.trimIndent()
    )
}

class StudyVoiceAssistant {
    private fun createModel(modelName: String, level: ThinkingLevel): GenerativeModel =
        Firebase.ai.generativeModel(
            modelName = modelName,
            systemInstruction = systemInstructionContent,
            generationConfig = generationConfig {
                responseMimeType = "application/json"
                responseSchema = voiceActionSchema
                maxOutputTokens = 4096
                thinkingConfig = thinkingConfig {
                    thinkingLevel = level
                }
            }
        )

    private val primaryModel by lazy {
        createModel(modelName = PRIMARY_MODEL, level = ThinkingLevel.LOW)
    }

    private val fallbackModel by lazy {
        createModel(modelName = FALLBACK_MODEL, level = ThinkingLevel.MINIMAL)
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        block: suspend (GenerativeModel, String) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(primaryModel, PRIMARY_MODEL) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(fallbackModel, FALLBACK_MODEL) }
    }

    suspend fun processCommand(
        rawUserInput: String,
        pageContext: VoicePageContext
    ): VoiceAssistantResult {
        val preCleaned = applyTrainingAliases(rawUserInput, pageContext.trainingAliases)
        val prompt = buildString {
            appendLine(pageContext.toPromptSummary())
            appendLine()
            appendLine("USER_INPUT: $preCleaned")
        }

        val (jsonString, modelUsed) = runWithFallback { model, name ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString() to name
        }

        if (jsonString.isBlank()) {
            throw IllegalStateException("AI assistant returned an empty response.")
        }

        return parseVoiceAssistantResponse(jsonString, modelUsed = modelUsed)
    }
}
