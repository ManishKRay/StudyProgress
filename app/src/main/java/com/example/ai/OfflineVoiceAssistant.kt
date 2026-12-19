package com.example.ai

import com.example.ui.components.GroceryCatalogHelper
import java.util.Locale

/**
 * 100% offline, on-device, lifetime-free smart voice & text auto-fix assistant ("Mira").
 * Zero internet, zero API keys, zero cloud quotas, instant response.
 */
class OfflineVoiceAssistant {

    private val studyTypoFixes: List<Pair<Regex, String>> = listOf(
        Regex("""\bfund(?:mntal|amntal|amentl|mental)\b""", RegexOption.IGNORE_CASE) to "Fundamental",
        Regex("""\brghts?\b|\brigts\b""", RegexOption.IGNORE_CASE) to "Rights",
        Regex("""\bdrctve\b|\bdirectv\b|\bdrective\b""", RegexOption.IGNORE_CASE) to "Directive",
        Regex("""\bprnciples\b|\bprincipls\b|\bprincples\b""", RegexOption.IGNORE_CASE) to "Principles",
        Regex("""\bpoltiy\b|\bpolty\b|\bpollity\b""", RegexOption.IGNORE_CASE) to "Polity",
        Regex("""\bhistroy\b|\bhistry\b""", RegexOption.IGNORE_CASE) to "History",
        Regex("""\bgeogrfy\b|\bgeogrphy\b|\bgeogaphy\b""", RegexOption.IGNORE_CASE) to "Geography",
        Regex("""\becnomics\b|\beconmy\b|\beconmics\b""", RegexOption.IGNORE_CASE) to "Economics",
        Regex("""\brevison\b|\brevsn\b|\breviseion\b""", RegexOption.IGNORE_CASE) to "Revision",
        Regex("""\bchaptr\b|\bchptr\b|\bchp\b""", RegexOption.IGNORE_CASE) to "Chapter",
        Regex("""\bconstitutn\b|\bconstituiton\b""", RegexOption.IGNORE_CASE) to "Constitution",
        Regex("""\bparlimnt\b|\bparliamnt\b|\bparlment\b""", RegexOption.IGNORE_CASE) to "Parliament",
        Regex("""\bjudicary\b|\bjudiciery\b""", RegexOption.IGNORE_CASE) to "Judiciary",
        Regex("""\benviroment\b|\benvirnment\b""", RegexOption.IGNORE_CASE) to "Environment",
        Regex("""\bcurnt\b|\bcurent\b""", RegexOption.IGNORE_CASE) to "Current",
        Regex("""\baffirs\b|\bafairs\b""", RegexOption.IGNORE_CASE) to "Affairs",
        Regex("""\bscince\b|\bscnce\b""", RegexOption.IGNORE_CASE) to "Science",
        Regex("""\btommorow\b|\btomrw\b|\btmrw\b""", RegexOption.IGNORE_CASE) to "tomorrow",
        Regex("""\bkilog(?:ram|rams|s)?\b|\bkilo(?:s)?\b""", RegexOption.IGNORE_CASE) to "kg",
        Regex("""\bgrms\b|\bgrams\b|\bgm\b""", RegexOption.IGNORE_CASE) to "g",
        Regex("""\bdarjan\b""", RegexOption.IGNORE_CASE) to "dozen",
        Regex("""\b(?:ltrs?|litres?|liters?)\b""", RegexOption.IGNORE_CASE) to "L",
    )

    private val leadingFillerRegex = Regex(
        """^(?:hey\s+mira|ok\s+mira|mira|please|just|uh+|um+|can\s+you|could\s+you|kindly|plz)\s+[,:\-]*\s*""",
        RegexOption.IGNORE_CASE
    )
    private val fixPrefixRegex = Regex(
        """^(?:auto\s*-?\s*fix|fix\s+(?:this\s+)?(?:text|line|chapter|note)|clean\s+(?:this\s+)?text|correct\s+(?:this\s+)?text)\s*[:\-–—]?\s+""",
        RegexOption.IGNORE_CASE
    )
    private val trainAliasRegex = Regex(
        """^(?:when\s+i\s+say|remember|train|map)\s+["']?(.+?)["']?\s+(?:as|to|mean|means|->|=>|=)\s+["']?(.+?)["']?$""",
        RegexOption.IGNORE_CASE
    )
    private val shortAliasRegex = Regex(
        """^["']?([A-Za-z0-9\s]{1,28})["']?\s+(?:means|->|=>)\s+["']?(.+?)["']?$""",
        RegexOption.IGNORE_CASE
    )
    private val openTabRegex = Regex(
        """^(?:open|go\s+to|show|switch\s+to|take\s+me\s+to)\s+(?:the\s+)?(today|home|tasks?|grocery|groceries|to\s*-?\s*do|books?|chapters?|focus|pomodoro|timer|novels?|stats?|analytics|progress|scan(?:\s+toc)?|toc)(?:\s+tab|\s+page|\s+screen)?$""",
        RegexOption.IGNORE_CASE
    )
    private val searchRegex = Regex(
        """^(?:search|find|look\s*up|filter)\s+(?:for\s+)?(.+?)(?:\s+in\s+(books?|novels?|tasks?|today))?$""",
        RegexOption.IGNORE_CASE
    )
    private val focusControlRegex = Regex(
        """^(pause|resume|continue|reset|stop|finish|end)\s*(?:the\s+)?(?:focus|pomodoro|timer|break|session)?$""",
        RegexOption.IGNORE_CASE
    )
    private val focusStartRegex = Regex(
        """(?:start|begin|switch\s+to|set|run)?\s*(?:a\s+)?(?:(\d{1,3})\s*(?:min|mins|minute|minutes|m)\s+)?(short\s+break|long\s+break|break|stopwatch|focus|pomodoro|study)(?:\s+(?:for\s+)?(\d{1,3})\s*(?:min|mins|minute|minutes|m))?(?:\s+(?:on|for)\s+(.+))?$""",
        RegexOption.IGNORE_CASE
    )
    private val novelPageRegex = Regex(
        """^(?:log|update|set|mark|at)?\s*(?:page|pg|p\.?)\s*(\d{1,5})\s+(?:in|of|for|on)\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val novelPageAltRegex = Regex(
        """^(.+?)\s+(?:page|pg|p\.?)\s*(\d{1,5})$""",
        RegexOption.IGNORE_CASE
    )
    private val chapterPagesRegex = Regex(
        """^(?:add\s+|create\s+|save\s+|new\s+)?(?:chapter|ch\.?)\s*(\d+)?\s*[:\-]?\s*(.+?)\s+(?:pages?|pg\.?|p\.?)\s*(\d{1,5})\s*(?:to|[-–—])\s*(\d{1,5})(?:\s+(?:in|to|of)\s+(?:book\s+)?(.+))?$""",
        RegexOption.IGNORE_CASE
    )
    private val chapterSinglePageRegex = Regex(
        """^(?:add\s+|create\s+|save\s+|new\s+)?(?:chapter|ch\.?)\s*(\d+)?\s*[:\-]?\s*(.+?)\s+(?:pages?|pg\.?|p\.?)\s*(\d{1,5})(?:\s+(?:in|to|of)\s+(?:book\s+)?(.+))?$""",
        RegexOption.IGNORE_CASE
    )
    private val addTaskRegex = Regex(
        """^(?:add\s+(?:a\s+)?task|new\s+task|task|remind\s+me(?:\s+to)?|to\s*-?\s*do|remember\s+to)\s*[:\-]?\s+(.+)$""",
        RegexOption.IGNORE_CASE
    )
    private val todaySummaryRegex = Regex(
        """\b(?:summary|status|what(?:'s|\s+is)\s+due|due\s+today|overdue|today'?s\s+(?:plan|news|tasks?|revision|study)|news\s+today)\b""",
        RegexOption.IGNORE_CASE
    )
    private val trailingPlaceRegex = Regex(
        """\s+(?:@|at|from|near)\s+([A-Za-z][A-Za-z0-9\s]{1,28}?)\s*$""",
        RegexOption.IGNORE_CASE
    )
    private val groceryKeywordRegex = Regex(
        """\b(?:dal|daal|moong|chana|toor|masoor|urad|rajma|chole|atta|rice|chawal|wheat|gehu|sugar|cheeni|salt|namak|haldi|turmeric|jeera|cumin|masala|mirch|dhaniya|oil|tel|ghee|milk|doodh|paneer|aloo|potato|piyaz|pyaz|onion|tamatar|tomato|ginger|adrak|garlic|lahsun|sabzi|tea|chai|coffee|soap|sabun|detergent|poha|suji|besan|daliya|sabudana|maida|kaju|badam|kishmish|makhana|sarai|mandi|kirana|dmart|grocery|groceries|ration|kg|kilog|g|gm|ml|dozen|darjan|pkt|pao|dedh|dhai)\b""",
        RegexOption.IGNORE_CASE
    )

    fun processCommand(
        rawUserInput: String,
        pageContext: VoicePageContext
    ): VoiceAssistantResult {
        val original = rawUserInput.trim()
        val withAliases = applyTrainingAliases(original, pageContext.trainingAliases)
        val stripped = stripFillers(withAliases)
        val lower = stripped.lowercase(Locale.ROOT)

        // 1. Custom word training command ("when I say X mean Y")
        (trainAliasRegex.matchEntire(stripped) ?: shortAliasRegex.matchEntire(stripped))?.let { m ->
            val from = m.groupValues[1].trim()
            val to = m.groupValues[2].trim()
            if (from.isNotBlank() && to.isNotBlank()) {
                return VoiceAssistantResult(
                    action = VoiceAssistantAction.TrainAlias(from, to),
                    fixedInputText = "$from → $to",
                    spokenReply = "Got it. From now on I will change $from to $to.",
                    actionSummary = "Trained: \"$from\" → \"$to\""
                )
            }
        }

        // 2. Explicit text auto-fix command ("fix text: ...")
        fixPrefixRegex.find(stripped)?.let { match ->
            val body = stripped.removeRange(match.range).trim()
            val fixed = autoFixTextForPage(body, pageContext.activeTab, pageContext.savedPlaces)
            return VoiceAssistantResult(
                action = VoiceAssistantAction.FixText(fixed, pageContext.activeTab),
                fixedInputText = fixed,
                spokenReply = "I cleaned up your text for ${pageContext.pageDisplayName()}.",
                actionSummary = "Auto-fixed text (${pageContext.pageDisplayName()})"
            )
        }

        // 3. Today's summary / due count / news today
        if (todaySummaryRegex.containsMatchIn(lower)) {
            val reply = "Today you have ${pageContext.overdueCount} overdue and ${pageContext.dueTodayCount} chapters due for revision, plus ${pageContext.openTasksCount} open tasks."
            return VoiceAssistantResult(
                action = VoiceAssistantAction.ReadTodaySummary,
                fixedInputText = reply,
                spokenReply = reply,
                actionSummary = "Today: ${pageContext.overdueCount} overdue · ${pageContext.dueTodayCount} due · ${pageContext.openTasksCount} tasks"
            )
        }

        // 4. Focus timer controls (pause / resume / reset / stop)
        focusControlRegex.matchEntire(stripped)?.let { m ->
            val rawCmd = m.groupValues[1].lowercase(Locale.ROOT)
            val cmd = when (rawCmd) {
                "pause" -> "PAUSE"
                "reset" -> "RESET"
                "stop", "finish", "end" -> "STOP"
                else -> "RESUME"
            }
            val spoken = when (cmd) {
                "PAUSE" -> "Focus timer paused."
                "RESET" -> "Focus timer reset."
                "STOP" -> "Timer stopped and saved."
                else -> "Focus timer resumed."
            }
            return VoiceAssistantResult(
                action = VoiceAssistantAction.ControlFocus(cmd),
                fixedInputText = spoken,
                spokenReply = spoken,
                actionSummary = spoken.removeSuffix(".")
            )
        }

        // 5. Open tab command ("open books", "go to tasks")
        openTabRegex.matchEntire(stripped)?.let { m ->
            val tabKey = mapTabName(m.groupValues[1])
            val display = tabKey.lowercase(Locale.ROOT).replaceFirstChar { it.uppercase() }
            return VoiceAssistantResult(
                action = VoiceAssistantAction.OpenTab(tabKey),
                fixedInputText = "Open $display",
                spokenReply = "Opening $display.",
                actionSummary = "Opened $display tab"
            )
        }

        // 6. Start Focus / Pomodoro / Break
        if (Regex("""\b(?:focus|pomodoro|short\s+break|long\s+break|stopwatch|break)\b""", RegexOption.IGNORE_CASE).containsMatchIn(stripped)) {
            focusStartRegex.matchEntire(stripped)?.let { m ->
                val minBefore = m.groupValues[1].toIntOrNull()
                val modeWord = m.groupValues[2].lowercase(Locale.ROOT)
                val minAfter = m.groupValues[3].toIntOrNull()
                val targetQuery = fixStudyText(m.groupValues[4].trim())
                val mode = when {
                    "short" in modeWord -> "SHORT_BREAK"
                    "long" in modeWord -> "LONG_BREAK"
                    "break" in modeWord -> "SHORT_BREAK"
                    "stopwatch" in modeWord -> "STOPWATCH"
                    else -> "FOCUS"
                }
                val defaultMins = when (mode) {
                    "SHORT_BREAK" -> 5
                    "LONG_BREAK" -> 15
                    else -> 25
                }
                val mins = (minBefore ?: minAfter ?: defaultMins).coerceIn(1, 180)
                val label = when (mode) {
                    "SHORT_BREAK" -> "Short Break"
                    "LONG_BREAK" -> "Long Break"
                    "STOPWATCH" -> "Stopwatch"
                    else -> "Focus"
                }
                val fixed = if (mode == "STOPWATCH") "Start Stopwatch" else "Start $mins min $label"
                return VoiceAssistantResult(
                    action = VoiceAssistantAction.StartFocus(mins, mode, targetQuery),
                    fixedInputText = fixed,
                    spokenReply = if (mode == "STOPWATCH") "Starting stopwatch." else "Starting a $mins minute $label session.",
                    actionSummary = fixed
                )
            }
        }

        // 7. Add chapter + page range (e.g., "ch 3 fundmntal rghts p 45-68")
        parseChapterPages(stripped, pageContext)?.let { return it }

        // 8. Log novel page (e.g., "log page 120 in atomic habits")
        parseNovelPage(stripped, pageContext)?.let { return it }

        // 9. Search content ("search fundamental rights")
        searchRegex.matchEntire(stripped)?.let { m ->
            val query = fixStudyText(m.groupValues[1])
            val targetTab = m.groupValues[2].takeIf { it.isNotBlank() }?.let { mapTabName(it) }.orEmpty()
            return VoiceAssistantResult(
                action = VoiceAssistantAction.SearchContent(query, targetTab),
                fixedInputText = query,
                spokenReply = "Searching for $query.",
                actionSummary = "Searched: $query"
            )
        }

        // 10. Explicit Add Task ("add task ...", "remind me ...")
        addTaskRegex.matchEntire(stripped)?.let { m ->
            val rawTask = m.groupValues[1].trim()
            val (taskBody, place) = extractTrailingPlace(rawTask)
            val fixedTitle = fixStudyText(taskBody)
            val placeSuffix = if (place.isNotBlank()) " @ $place" else ""
            return VoiceAssistantResult(
                action = VoiceAssistantAction.AddTask(title = fixedTitle, place = place),
                fixedInputText = "$fixedTitle$placeSuffix",
                spokenReply = if (place.isNotBlank()) "Added task $fixedTitle at $place." else "Added task $fixedTitle.",
                actionSummary = "Added task: $fixedTitle$placeSuffix"
            )
        }

        // 11. Grocery parsing (works from ANY page when grocery words/quantities appear!)
        if (groceryKeywordRegex.containsMatchIn(stripped) || pageContext.activeTab.equals("TASKS", ignoreCase = true)) {
            val report = GroceryCatalogHelper.parseListTextWithReport(
                rawText = stripped,
                knownPlaceNames = pageContext.savedPlaces
            )
            if (report.items.isNotEmpty() &&
                (groceryKeywordRegex.containsMatchIn(stripped) || report.items.any { it.hasQuantity || it.preferredPlace.isNotBlank() })
            ) {
                val preview = report.items.joinToString(", ") { item ->
                    val q = if (item.qtyLabel.isNotBlank()) " ${item.qtyLabel}" else ""
                    val p = if (item.preferredPlace.isNotBlank()) " · ${item.preferredPlace}" else ""
                    "${item.name}$q$p"
                }
                val firstPlace = report.items.firstOrNull { it.preferredPlace.isNotBlank() }?.preferredPlace.orEmpty()
                val rawClean = report.cleanedText.ifBlank { stripped }
                return VoiceAssistantResult(
                    action = VoiceAssistantAction.AddGrocery(rawGroceryText = rawClean, place = firstPlace),
                    fixedInputText = preview,
                    spokenReply = "Added $preview to your grocery list.",
                    actionSummary = "Grocery: $preview"
                )
            }
        }

        // 12. Smart default per active page: clean & fix text
        val fixed = autoFixTextForPage(stripped, pageContext.activeTab, pageContext.savedPlaces)
        return when (pageContext.activeTab.uppercase(Locale.ROOT)) {
            "BOOKS" -> VoiceAssistantResult(
                action = VoiceAssistantAction.FixText(fixed, "BOOKS"),
                fixedInputText = fixed,
                spokenReply = "I fixed your chapter text offline: $fixed",
                actionSummary = "Auto-fixed for Books"
            )
            else -> VoiceAssistantResult(
                action = VoiceAssistantAction.FixText(fixed, pageContext.activeTab),
                fixedInputText = fixed,
                spokenReply = "Here is your cleaned text: $fixed",
                actionSummary = "Auto-fixed text (offline)"
            )
        }
    }

    private fun parseChapterPages(stripped: String, ctx: VoicePageContext): VoiceAssistantResult? {
        val rangeMatch = chapterPagesRegex.matchEntire(stripped)
        if (rangeMatch != null) {
            val chNum = rangeMatch.groupValues[1].trim()
            val rawName = rangeMatch.groupValues[2].trim()
            val startPage = rangeMatch.groupValues[3].toIntOrNull() ?: 0
            val endPage = (rangeMatch.groupValues[4].toIntOrNull() ?: startPage).coerceAtLeast(startPage)
            val rawBook = rangeMatch.groupValues[5].trim()
            return buildChapterResult(chNum, rawName, startPage, endPage, rawBook, ctx)
        }
        val singleMatch = chapterSinglePageRegex.matchEntire(stripped)
        if (singleMatch != null) {
            val chNum = singleMatch.groupValues[1].trim()
            val rawName = singleMatch.groupValues[2].trim()
            val startPage = singleMatch.groupValues[3].toIntOrNull() ?: 0
            val rawBook = singleMatch.groupValues[4].trim()
            return buildChapterResult(chNum, rawName, startPage, startPage, rawBook, ctx)
        }
        return null
    }

    private fun buildChapterResult(
        chNum: String,
        rawName: String,
        startPage: Int,
        endPage: Int,
        rawBook: String,
        ctx: VoicePageContext
    ): VoiceAssistantResult {
        val cleanName = fixStudyText(rawName)
        val chapterTitle = if (chNum.isNotBlank()) "Chapter $chNum: $cleanName" else cleanName
        val matchedBook = matchTitle(rawBook, ctx.bookTitles).ifBlank {
            rawBook.ifBlank { ctx.selectedBookTitle }
        }
        val pageLabel = if (endPage > startPage) "p.$startPage–$endPage" else "p.$startPage"
        val fixed = if (matchedBook.isNotBlank()) "$chapterTitle ($pageLabel) · $matchedBook" else "$chapterTitle ($pageLabel)"
        return VoiceAssistantResult(
            action = VoiceAssistantAction.AddChapterPages(
                bookTitle = matchedBook,
                chapterTitle = chapterTitle,
                startPage = startPage,
                endPage = endPage
            ),
            fixedInputText = fixed,
            spokenReply = "Added $chapterTitle, pages $startPage to $endPage.",
            actionSummary = "Added $chapterTitle ($pageLabel)"
        )
    }

    private fun parseNovelPage(stripped: String, ctx: VoicePageContext): VoiceAssistantResult? {
        val m1 = novelPageRegex.matchEntire(stripped)
        if (m1 != null) {
            val page = m1.groupValues[1].toIntOrNull() ?: 0
            val rawTitle = m1.groupValues[2].trim()
            val matched = matchTitle(rawTitle, ctx.novelTitles).ifBlank { titleCase(rawTitle) }
            if (page > 0 && matched.isNotBlank()) {
                return VoiceAssistantResult(
                    action = VoiceAssistantAction.LogNovelPage(matched, page),
                    fixedInputText = "$matched · p.$page",
                    spokenReply = "Updated $matched to page $page.",
                    actionSummary = "Logged p.$page in $matched"
                )
            }
        }
        if (ctx.activeTab.equals("NOVELS", ignoreCase = true)) {
            val m2 = novelPageAltRegex.matchEntire(stripped)
            if (m2 != null) {
                val rawTitle = m2.groupValues[1].trim()
                val page = m2.groupValues[2].toIntOrNull() ?: 0
                val matched = matchTitle(rawTitle, ctx.novelTitles).ifBlank { titleCase(rawTitle) }
                if (page > 0 && matched.isNotBlank()) {
                    return VoiceAssistantResult(
                        action = VoiceAssistantAction.LogNovelPage(matched, page),
                        fixedInputText = "$matched · p.$page",
                        spokenReply = "Updated $matched to page $page.",
                        actionSummary = "Logged p.$page in $matched"
                    )
                }
            }
        }
        return null
    }

    fun autoFixTextForPage(raw: String, activeTab: String, savedPlaces: List<String> = emptyList()): String {
        val trimmed = stripFillers(raw)
        if (trimmed.isBlank()) return ""
        val looksLikeGrocery = activeTab.equals("TASKS", ignoreCase = true) && groceryKeywordRegex.containsMatchIn(trimmed)
        if (looksLikeGrocery) {
            val report = GroceryCatalogHelper.parseListTextWithReport(trimmed, knownPlaceNames = savedPlaces)
            if (report.items.isNotEmpty()) {
                return report.items.joinToString("\n") { item ->
                    val q = if (item.qtyLabel.isNotBlank()) " ${item.qtyLabel}" else ""
                    val p = if (item.preferredPlace.isNotBlank()) " @ ${item.preferredPlace}" else ""
                    "${item.name}$q$p"
                }
            }
        }
        return fixStudyText(trimmed)
    }

    fun fixStudyText(raw: String): String {
        var out = raw.trim()
        // Expand leading "ch 4" -> "Chapter 4:"
        out = out.replace(Regex("""^\bch\.?\s*(\d+)\b\s*[:\-]?\s*""", RegexOption.IGNORE_CASE), "Chapter $1: ")
        // Normalize page range like "p 69-82" -> "(p.69–82)"
        out = out.replace(
            Regex("""\b(?:pages?|pg\.?|p\.?)\s*(\d+)\s*[-–—to]+\s*(\d+)\b""", RegexOption.IGNORE_CASE),
            "p.$1–$2"
        )
        out = out.replace(
            Regex("""\b(?:pages?|pg\.?|p\.?)\s*(\d+)\b""", RegexOption.IGNORE_CASE),
            "p.$1"
        )
        studyTypoFixes.forEach { (regex, replacement) ->
            out = out.replace(regex, replacement)
        }
        out = out.replace(Regex("""\s+"""), " ").trim()
        return titleCaseKeepingAbbreviations(out)
    }

    private fun stripFillers(input: String): String {
        var working = input.trim()
        repeat(3) {
            val next = leadingFillerRegex.replace(working, "").trim()
            if (next == working) return working
            working = next
        }
        return working
    }

    private fun extractTrailingPlace(text: String): Pair<String, String> {
        val m = trailingPlaceRegex.find(text) ?: return text.trim() to ""
        val place = titleCase(m.groupValues[1].trim())
        val cleaned = text.removeRange(m.range).trim()
        return cleaned to place
    }

    private fun matchTitle(query: String, candidates: List<String>): String {
        val q = query.trim().lowercase(Locale.ROOT)
        if (q.isBlank() || candidates.isEmpty()) return ""
        return candidates.firstOrNull { it.equals(q, ignoreCase = true) }
            ?: candidates.firstOrNull { it.lowercase(Locale.ROOT).contains(q) }
            ?: candidates.firstOrNull { q.contains(it.lowercase(Locale.ROOT)) }
            ?: ""
    }

    private fun mapTabName(raw: String): String = when (raw.lowercase(Locale.ROOT).replace(" ", "")) {
        "home", "today" -> "TODAY"
        "task", "tasks", "todo", "to-do", "grocery", "groceries" -> "TASKS"
        "book", "books", "chapter", "chapters" -> "BOOKS"
        "focus", "pomodoro", "timer" -> "POMODORO"
        "novel", "novels" -> "NOVELS"
        "stat", "stats", "analytics", "progress" -> "STATS"
        "scan", "scantoc", "toc" -> "SCAN"
        else -> "TODAY"
    }

    private fun titleCase(text: String): String =
        text.split(Regex("""\s+""")).filter { it.isNotBlank() }.joinToString(" ") { word ->
            word.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString() }
        }

    private fun titleCaseKeepingAbbreviations(text: String): String {
        val keepLower = setOf("of", "in", "on", "at", "to", "for", "and", "the", "a", "an", "kg", "g", "ml", "l")
        val romanRegex = Regex("""^[IVXLCDM]+$""", RegexOption.IGNORE_CASE)
        return text.split(Regex("""\s+""")).mapIndexed { idx, word ->
            when {
                word.startsWith("p.", ignoreCase = true) -> word
                word == "L" || word == "kg" || word == "g" -> word
                romanRegex.matches(word) && word.length >= 2 -> word.uppercase(Locale.ROOT)
                idx > 0 && word.lowercase(Locale.ROOT) in keepLower -> word.lowercase(Locale.ROOT)
                else -> word.replaceFirstChar { ch -> if (ch.isLowerCase()) ch.titlecase(Locale.ROOT) else ch.toString() }
            }
        }.joinToString(" ")
    }
}
