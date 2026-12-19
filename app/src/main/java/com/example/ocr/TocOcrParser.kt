package com.example.ocr

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
import com.example.data.model.OcrTrainingProfile
import com.example.domain.SpacedRepetitionEngine
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.devanagari.DevanagariTextRecognizerOptions
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import kotlinx.coroutines.suspendCancellableCoroutine
import java.util.UUID
import kotlin.coroutines.resume

data class ParsedTocChapter(
    val id: String = UUID.randomUUID().toString(),
    val title: String,
    val startPage: Int = 0,
    val endPage: Int = 0
)

enum class BookOcrLayout(val label: String, val hint: String) {
    AUTO("Auto Detect", "Detects Roman, Decimal, NCERT & Hindi patterns"),
    ROMAN_HISTORY("History / Roman", "Chapter XII: Title (1525–1556)"),
    DECIMAL_SCIENCE("Science / Decimal", "1.1 Title, Unit II, Module 3"),
    EXAM_NCERT("Exam / NCERT", "Part A, Appendix, Box, Ch. 1–30"),
    HINDI_DEVANAGARI("Hindi / Bilingual", "अध्याय 1: शीर्षक, पाठ 2")
}

data class TocParseResult(
    val detectedLayout: BookOcrLayout,
    val chapters: List<ParsedTocChapter>,
    val skippedNoiseLines: List<String> = emptyList()
)

object TocOcrParser {

    // Default short UI/header noise tokens ignored automatically unless user overrides
    private val defaultNoiseLines = setOf(
        "contents", "table of contents", "index", "preface", "foreword",
        "acknowledgements", "acknowledgments", "dedication", "copyright",
        "published by", "all rights reserved", "isbn", "page", "pages", "pg",
        "विषय-सूची", "अनुक्रमणिका", "प्रस्तावना"
    )

    private val romanPrefixRegex = Regex(
        """^(?:ch(?:apter)?\.?|part|unit|book|section|module)\s+([IVXLCDM]+)\b[\.:\-–—\s]*""",
        RegexOption.IGNORE_CASE
    )
    private val decimalPrefixRegex = Regex(
        """^(?:(?:unit|module|section|lesson|ch(?:apter)?\.?)\s*)?\d+(?:\.\d+)+\b[\.:\-–—\s]*""",
        RegexOption.IGNORE_CASE
    )
    private val numericPrefixRegex = Regex(
        """^(?:ch(?:apter)?\.?|unit|lesson|module|part|appendix|अध्याय|पाठ|इकाई)\s*[\dIVXLCDM]+[\.:\-–—\s]*""",
        RegexOption.IGNORE_CASE
    )
    private val devaCharRegex = Regex("[\u0900-\u097F]")

    // Trailing page range (e.g., "42-65" or "42–65"), excluding 4-digit year ranges inside parentheses like "(1525-1556)"
    private val trailingRangeRegex = Regex("""^(.+?)\s+(\d{1,3})\s*[-–]\s*(\d{1,3})$""")
    // Trailing single page number (1-3 or 4 digits <= 2500, NOT preceded by "(" or "—")
    private val trailingSinglePageRegex = Regex("""^(.+?)(?<![\(\-–—])\s+(\d{1,4})$""")

    suspend fun recognizeTextOffline(context: Context, uri: Uri, includeDevanagari: Boolean = true): Result<String> = runCatching {
        val image = InputImage.fromFilePath(context, uri)
        recognizeInputImage(image, includeDevanagari)
    }

    suspend fun recognizeBitmapOffline(bitmap: Bitmap, includeDevanagari: Boolean = true): Result<String> = runCatching {
        val image = InputImage.fromBitmap(bitmap, 0)
        recognizeInputImage(image, includeDevanagari)
    }

    private suspend fun recognizeInputImage(image: InputImage, includeDevanagari: Boolean): String {
        val latinText = runRecognizer(TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS), image)
        if (!includeDevanagari) return latinText
        val devaText = runCatching {
            runRecognizer(TextRecognition.getClient(DevanagariTextRecognizerOptions.Builder().build()), image)
        }.getOrDefault("")
        val latinLines = latinText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val devaLines = devaText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val hasDeva = devaLines.any { devaCharRegex.containsMatchIn(it) }
        return if (hasDeva) {
            (devaLines + latinLines).distinct().joinToString("\n")
        } else {
            latinText
        }
    }

    private suspend fun runRecognizer(
        recognizer: com.google.mlkit.vision.text.TextRecognizer,
        image: InputImage
    ): String = suspendCancellableCoroutine { cont ->
        recognizer.process(image)
            .addOnSuccessListener { result ->
                if (cont.isActive) cont.resume(result.text)
            }
            .addOnFailureListener { err ->
                if (cont.isActive) cont.resume("")
                err.printStackTrace()
            }
    }

    /**
     * Classifies the dominant book ToC layout from raw OCR lines.
     */
    fun detectBookLayout(lines: List<String>): BookOcrLayout {
        val devaHits = lines.count { devaCharRegex.containsMatchIn(it) }
        if (devaHits >= 2) return BookOcrLayout.HINDI_DEVANAGARI

        val romanHits = lines.count { romanPrefixRegex.containsMatchIn(it) }
        if (romanHits >= 2) return BookOcrLayout.ROMAN_HISTORY

        val decimalHits = lines.count { decimalPrefixRegex.containsMatchIn(it) }
        if (decimalHits >= 2) return BookOcrLayout.DECIMAL_SCIENCE

        val examHits = lines.count {
            it.contains("appendix", ignoreCase = true) ||
                it.contains("part ", ignoreCase = true) ||
                it.contains("prelims", ignoreCase = true) ||
                it.contains("mains", ignoreCase = true) ||
                numericPrefixRegex.containsMatchIn(it)
        }
        if (examHits >= 2) return BookOcrLayout.EXAM_NCERT

        return BookOcrLayout.AUTO
    }

    /**
     * Adaptive ToC parser preserving original casing by default (no forced first-letter caps)
     * and never fabricating fake page ranges when page numbers are absent.
     */
    fun parseTocAdaptive(
        rawText: String,
        applyTitleCase: Boolean = false,
        layoutOverride: BookOcrLayout = BookOcrLayout.AUTO,
        learnedNoiseTokens: List<String> = emptyList(),
        customProfiles: List<OcrTrainingProfile> = emptyList(),
        selectedProfileId: String? = null
    ): TocParseResult {
        val rawLines = rawText.lines()
            .map { it.trim().replace(Regex("\\.{2,}"), " ").replace(Regex("\\s{2,}"), " ") }
            .filter { it.length >= 3 }

        val detected = if (layoutOverride == BookOcrLayout.AUTO) detectBookLayout(rawLines) else layoutOverride
        val activeProfile = customProfiles.firstOrNull { it.id == selectedProfileId }

        val customNoise = buildSet {
            addAll(defaultNoiseLines)
            addAll(learnedNoiseTokens.map { it.trim().lowercase() })
            activeProfile?.ignorePatterns?.forEach { add(it.trim().lowercase()) }
        }
        val skipped = mutableListOf<String>()
        val rawParsed = mutableListOf<Pair<String, Pair<Int, Int>>>()

        for (line in rawLines) {
            val lower = line.lowercase().trim(':', '-', '.', ' ')
            // Filter obvious headers, footers, bare numbers, and user-trained noise tokens
            if (lower in customNoise || line.all { it.isDigit() || it == '.' || it == '-' }) {
                skipped.add(line)
                continue
            }
            if (customNoise.any { token -> token.length >= 5 && lower == token }) {
                skipped.add(line)
                continue
            }

            val lineWithoutNoise = line
            val rangeMatch = trailingRangeRegex.find(lineWithoutNoise)
            if (rangeMatch != null) {
                val candidateTitle = cleanTitle(rangeMatch.groupValues[1], applyTitleCase)
                val start = rangeMatch.groupValues[2].toIntOrNull() ?: 0
                val end = rangeMatch.groupValues[3].toIntOrNull() ?: 0
                if (candidateTitle.isNotBlank() && start > 0 && end >= start && end <= 2500) {
                    rawParsed.add(candidateTitle to (start to end))
                    continue
                }
            }

            // Avoid turning chapter numbers inside "Mughal Empire—1" or years like "(1525–1556)" into page numbers!
            val looksLikePartSuffix = line.endsWith("—1") || line.endsWith("—2") || line.endsWith("-1") || line.endsWith("-2")
            val singleMatch = if (!looksLikePartSuffix) trailingSinglePageRegex.find(lineWithoutNoise) else null
            if (singleMatch != null) {
                val pNum = singleMatch.groupValues[2].toIntOrNull() ?: 0
                val isLikelyYear = pNum in 1000..2099 && !line.contains("p.", ignoreCase = true)
                val candidateTitle = cleanTitle(singleMatch.groupValues[1], applyTitleCase)
                if (!isLikelyYear && candidateTitle.isNotBlank() && pNum in 1..2500) {
                    rawParsed.add(candidateTitle to (pNum to 0))
                    continue
                }
            }

            val cleaned = cleanTitle(lineWithoutNoise, applyTitleCase)
            if (cleaned.length >= 3 && !cleaned.all { it.isDigit() }) {
                rawParsed.add(cleaned to (0 to 0))
            }
        }

        // Fill endPage ONLY when the line actually had a startPage from OCR!
        val result = rawParsed.mapIndexed { i, (title, pages) ->
            val start = pages.first
            val explicitEnd = pages.second
            val end = when {
                start <= 0 -> 0 // Leave blank — zero fake page distribution!
                explicitEnd >= start -> explicitEnd
                else -> {
                    val nextStart = rawParsed.drop(i + 1).firstOrNull { it.second.first > start }?.second?.first ?: 0
                    if (nextStart > start) nextStart - 1 else start
                }
            }
            ParsedTocChapter(title = title, startPage = start, endPage = end)
        }

        return TocParseResult(
            detectedLayout = detected,
            chapters = result,
            skippedNoiseLines = skipped
        )
    }

    /** Backwards-compatible convenience entry point (defaults to applyTitleCase = false). */
    fun parseTocLines(rawText: String, applyTitleCase: Boolean = false): List<ParsedTocChapter> =
        parseTocAdaptive(rawText, applyTitleCase = applyTitleCase).chapters

    /**
     * Learns an on-device training profile from a scanned book's text + lines the user removed as noise.
     */
    fun buildLearnedProfile(
        name: String,
        bookType: BookOcrLayout,
        rawText: String,
        discardedLines: List<String>,
        existingProfiles: List<OcrTrainingProfile>
    ): OcrTrainingProfile {
        val sampleLines = rawText.lines().map { it.trim() }.filter { it.length >= 3 }
        val inferredType = if (bookType == BookOcrLayout.AUTO) detectBookLayout(sampleLines) else bookType
        val regexHint = when (inferredType) {
            BookOcrLayout.ROMAN_HISTORY -> """^(?:Chapter|Part|Unit)\s+[IVXLCDM]+[:\.\-—\s]+"""
            BookOcrLayout.DECIMAL_SCIENCE -> """^\d+(?:\.\d+)+\s+"""
            BookOcrLayout.EXAM_NCERT -> """^(?:Ch(?:apter)?\.?|Part|Appendix)\s*[\dIVXLCDM]+"""
            BookOcrLayout.HINDI_DEVANAGARI -> """^(?:अध्याय|पाठ|इकाई)\s*\d+"""
            BookOcrLayout.AUTO -> ""
        }
        val cleanNoise = discardedLines.map { it.trim() }.filter { it.length in 3..60 }.distinct().take(25)
        val existing = existingProfiles.firstOrNull { it.name.equals(name.trim(), ignoreCase = true) }
        return if (existing != null) {
            existing.copy(
                bookType = inferredType.label,
                chapterPrefixRegex = regexHint.ifBlank { existing.chapterPrefixRegex },
                ignorePatterns = (existing.ignorePatterns + cleanNoise).distinct().take(40),
                samplesCount = existing.samplesCount + 1,
                updatedAt = System.currentTimeMillis()
            )
        } else {
            OcrTrainingProfile(
                id = UUID.randomUUID().toString(),
                name = name.trim().ifBlank { "${inferredType.label} Style" },
                bookType = inferredType.label,
                chapterPrefixRegex = regexHint,
                ignorePatterns = cleanNoise,
                keepRomanNumerals = true,
                samplesCount = 1,
                updatedAt = System.currentTimeMillis()
            )
        }
    }

    private fun cleanTitle(raw: String, applyTitleCase: Boolean): String {
        val trimmed = raw.trim()
            .replace(Regex("\\s{2,}"), " ")
            .trim(' ', '.', '-', ':')
        return if (applyTitleCase) SpacedRepetitionEngine.formatTitleCase(trimmed) else trimmed
    }
}
