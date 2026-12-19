package com.example.ui.components

import com.example.data.model.SavedPlace

data class VoiceTaskDraft(
    val title: String,
    val reminderHour: Int? = null,
    val reminderMinute: Int? = null,
    val locationHint: String = "",
    val matchedPlace: SavedPlace? = null
)

/**
 * Lightweight parser for spoken task phrases like:
 * - "Buy vegetables at market at 5 pm"
 * - "Call doctor 10:30 am"
 * - "Go to market buy milk"
 */
object VoiceTaskParser {
    private val timeRegex = Regex(
        """(?:\bat\s+)?(\d{1,2})(?::(\d{2}))?\s*(a\.?m\.?|p\.?m\.?)\b""",
        RegexOption.IGNORE_CASE
    )
    private val time24Regex = Regex(
        """(?:\bat\s+)([01]?\d|2[0-3]):([0-5]\d)\b""",
        RegexOption.IGNORE_CASE
    )
    private val placeCueRegex = Regex(
        """\b(?:at|near|to|in)\s+([a-zA-Z][a-zA-Z0-9\s]{1,20}?)(?:\s+at\b|\s+by\b|\s+on\b|$)""",
        RegexOption.IGNORE_CASE
    )

    private val voiceUnitFixRegex = Regex("""\bk[io]ll?ogs?\.?\b""", RegexOption.IGNORE_CASE)
    private val leadingFillerRegex = Regex("""^(?:please|pls|just|only)\s+""", RegexOption.IGNORE_CASE)

    fun parse(rawInput: String, savedPlaces: List<SavedPlace> = emptyList()): VoiceTaskDraft {
        val cleaned = rawInput
            .trim()
            .replace(Regex("\\s+"), " ")
            .replace(leadingFillerRegex, "")
            .replace(voiceUnitFixRegex, "kg")
        if (cleaned.isBlank()) return VoiceTaskDraft(title = "")

        var hour: Int? = null
        var minute: Int? = null

        val m12 = timeRegex.find(cleaned)
        if (m12 != null) {
            var h = m12.groupValues[1].toIntOrNull()
            val min = m12.groupValues[2].toIntOrNull() ?: 0
            val ampm = m12.groupValues[3].lowercase().replace(".", "")
            if (h != null && h in 1..12 && min in 0..59) {
                h = when {
                    ampm == "am" && h == 12 -> 0
                    ampm == "pm" && h < 12 -> h + 12
                    else -> h
                }
                hour = h
                minute = min
            }
        } else {
            val m24 = time24Regex.find(cleaned)
            if (m24 != null) {
                val h = m24.groupValues[1].toIntOrNull()
                val min = m24.groupValues[2].toIntOrNull()
                if (h != null && min != null) {
                    hour = h
                    minute = min
                }
            }
        }

        // First prefer direct match against user's saved places (e.g. "Sarai Station", "Market", "Library")
        val lower = cleaned.lowercase()
        val matchedPlace = savedPlaces
            .sortedByDescending { it.name.length }
            .firstOrNull { it.name.isNotBlank() && lower.contains(it.name.trim().lowercase()) }

        var locationHint = matchedPlace?.name.orEmpty()
        if (locationHint.isBlank()) {
            val placeMatch = placeCueRegex.find(cleaned)
            val candidate = placeMatch?.groupValues?.getOrNull(1)?.trim().orEmpty()
            if (candidate.isNotBlank() && candidate.lowercase() !in setOf("home time", "noon", "midnight", "morning", "evening", "night")) {
                locationHint = candidate.split(" ").joinToString(" ") { word ->
                    word.replaceFirstChar { it.uppercase() }
                }
            }
        }

        return VoiceTaskDraft(
            title = cleaned.replaceFirstChar { it.uppercase() },
            reminderHour = hour,
            reminderMinute = minute,
            locationHint = locationHint,
            matchedPlace = matchedPlace
        )
    }
}
