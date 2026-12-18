package com.example.ocr

import android.content.Context
import android.graphics.Bitmap
import android.net.Uri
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
    val startPage: Int,
    val endPage: Int
)

object TocOcrParser {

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
        // Merge unique lines preserving order when bilingual Devanagari + English text appears
        val latinLines = latinText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val devaLines = devaText.lines().map { it.trim() }.filter { it.isNotBlank() }
        val hasDeva = devaLines.any { line -> line.any { ch -> ch in '\u0900'..'\u097F' } }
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
     * Parses raw ToC OCR lines into structured chapter titles + start/end pages.
     * Supports formats like:
     * - "1. The Rise of Nationalism in India ... 24"
     * - "Chapter 3: Constitutional Design 42-65"
     * - "अध्याय 2: संसाधन एवं विकास 18"
     */
    fun parseTocLines(rawText: String, applyTitleCase: Boolean): List<ParsedTocChapter> {
        val lines = rawText.lines()
            .map { it.trim().replace(Regex("\\.{2,}"), " ") }
            .filter { it.length >= 3 }

        val rawParsed = mutableListOf<Pair<String, Pair<Int, Int?>>>()
        val rangeRegex = Regex("""^(?:(?:ch(?:apter)?\.?|unit|lesson|अध्याय|पाठ)?\s*\d+[\.\):\-]?\s*)?(.+?)\s+(\d{1,4})\s*[-–]\s*(\d{1,4})$""", RegexOption.IGNORE_CASE)
        val singlePageRegex = Regex("""^(?:(?:ch(?:apter)?\.?|unit|lesson|अध्याय|पाठ)?\s*\d+[\.\):\-]?\s*)?(.+?)\s+(\d{1,4})$""", RegexOption.IGNORE_CASE)

        for (line in lines) {
            val rangeMatch = rangeRegex.find(line)
            if (rangeMatch != null) {
                val title = cleanTitle(rangeMatch.groupValues[1], applyTitleCase)
                val start = rangeMatch.groupValues[2].toIntOrNull() ?: 1
                val end = rangeMatch.groupValues[3].toIntOrNull()
                if (title.isNotBlank()) rawParsed.add(title to (start to end))
                continue
            }
            val singleMatch = singlePageRegex.find(line)
            if (singleMatch != null) {
                val title = cleanTitle(singleMatch.groupValues[1], applyTitleCase)
                val start = singleMatch.groupValues[2].toIntOrNull() ?: 1
                if (title.isNotBlank()) rawParsed.add(title to (start to null))
                continue
            }
            // Fallback line without trailing page number
            val cleaned = cleanTitle(line, applyTitleCase)
            if (cleaned.length >= 3 && !cleaned.all { it.isDigit() }) {
                rawParsed.add(cleaned to (0 to null))
            }
        }

        val result = mutableListOf<ParsedTocChapter>()
        var cursorPage = 1
        for (i in rawParsed.indices) {
            val (title, pages) = rawParsed[i]
            val start = if (pages.first > 0) pages.first else cursorPage
            val nextStart = rawParsed.getOrNull(i + 1)?.second?.first ?: 0
            val end = pages.second ?: when {
                nextStart > start -> nextStart - 1
                else -> start + 15
            }
            cursorPage = (end + 1).coerceAtLeast(start + 1)
            result.add(ParsedTocChapter(title = title, startPage = start, endPage = end.coerceAtLeast(start)))
        }
        return result
    }

    private fun cleanTitle(raw: String, applyTitleCase: Boolean): String {
        val trimmed = raw.trim()
            .replace(Regex("^\\d+[\\.)\\-:]\\s*"), "")
            .replace(Regex("\\s{2,}"), " ")
            .trim(' ', '.', '-', ':')
        return if (applyTitleCase) SpacedRepetitionEngine.formatTitleCase(trimmed) else trimmed
    }
}
