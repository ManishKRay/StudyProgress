package com.example.export

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.ExamProfile
import com.example.domain.SpacedRepetitionEngine
import com.example.domain.StreakSummary
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID

object ExportManager {

    private val dateFmt = SimpleDateFormat("yyyy-MM-dd", Locale.getDefault())

    private fun formatEpochDay(epochDay: Long?): String =
        if (epochDay == null) "-" else SpacedRepetitionEngine.formatEpochDayIso(epochDay)

    private fun formatMillisDate(millis: Long?): String =
        if (millis == null) "No" else "Yes (${dateFmt.format(Date(millis))})"

    private fun csvEscape(value: String): String {
        val clean = value.replace("\n", " ").replace("\r", " ")
        return "\"${clean.replace("\"", "\"\"")}\""
    }

    /**
     * Section 18 exact column specification:
     * Book Name | Chapter | Start Date | Read Done | 1st Revision Done | 2nd Revision Done | 3rd Revision Done | PYQ Done | Confidence | Notes
     */
    fun exportDetailedCsv(context: Context, books: List<Book>, chapters: List<Chapter>): File {
        val bookById = books.associateBy { it.id }
        val sb = StringBuilder()
        sb.appendLine("Book Name,Chapter,Start Date,Read Done,1st Revision Done,2nd Revision Done,3rd Revision Done,PYQ Done,Confidence,Notes")
        for (ch in chapters.sortedWith(compareBy({ bookById[it.bookId]?.title ?: "" }, { it.orderIndex }))) {
            val bookName = bookById[ch.bookId]?.title ?: "Unassigned"
            val row = listOf(
                csvEscape(bookName),
                csvEscape(ch.title),
                csvEscape(formatEpochDay(ch.startDateEpochDay)),
                csvEscape(formatMillisDate(ch.completedReadAt)),
                csvEscape(formatMillisDate(ch.rev1DoneAt)),
                csvEscape(formatMillisDate(ch.rev2DoneAt)),
                csvEscape(formatMillisDate(ch.rev3DoneAt)),
                csvEscape(if (ch.pyqDone) "Yes" else "No"),
                csvEscape(ch.lastConfidence?.label ?: ch.status.defaultLabel),
                csvEscape(ch.notes)
            ).joinToString(",")
            sb.appendLine(row)
        }
        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val out = File(dir, "revise147_progress_${System.currentTimeMillis()}.csv")
        out.writeText(sb.toString(), Charsets.UTF_8)
        return out
    }

    /**
     * CSV Importer for existing Excel / Google Sheets chapter trackers.
     */
    fun importCsvChapters(context: Context, uri: Uri, defaultSubject: String = "Imported"): Result<Pair<List<Book>, List<Chapter>>> = runCatching {
        val text = context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
            ?: error("Unable to read CSV file")
        val lines = text.lines().filter { it.isNotBlank() }
        if (lines.size <= 1) error("CSV has no data rows")
        val booksMap = mutableMapOf<String, Book>()
        val chapters = mutableListOf<Chapter>()

        for (line in lines.drop(1)) {
            val cols = parseCsvLine(line)
            if (cols.size < 2) continue
            val bookName = cols[0].trim().ifBlank { "Imported Book" }
            val chTitle = cols[1].trim()
            if (chTitle.isBlank()) continue
            val book = booksMap.getOrPut(bookName) {
                Book(
                    id = UUID.randomUUID().toString(),
                    subject = defaultSubject,
                    title = bookName
                )
            }
            val readDone = cols.getOrNull(3)?.startsWith("Yes", ignoreCase = true) == true
            val pyqDone = cols.getOrNull(7)?.startsWith("Yes", ignoreCase = true) == true
            val notes = cols.getOrNull(9)?.trim() ?: ""
            chapters.add(
                Chapter(
                    id = UUID.randomUUID().toString(),
                    bookId = book.id,
                    orderIndex = chapters.count { it.bookId == book.id },
                    title = chTitle,
                    status = if (readDone) ChapterStatus.READ else ChapterStatus.UNREAD,
                    completedReadAt = if (readDone) System.currentTimeMillis() else null,
                    pyqDone = pyqDone,
                    notes = notes
                )
            )
        }
        booksMap.values.toList() to chapters
    }

    private fun parseCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            if (c == '"') {
                if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                    cur.append('"')
                    i++
                } else {
                    inQuotes = !inQuotes
                }
            } else if (c == ',' && !inQuotes) {
                out.add(cur.toString())
                cur.clear()
            } else {
                cur.append(c)
            }
            i++
        }
        out.add(cur.toString())
        return out
    }

    /**
     * Generates a clean A4 black-and-white print-ready PDF report containing:
     * Book Name | Chapter | Start Date | Read Done | 1st Rev | 2nd Rev | 3rd Rev | PYQ Done | Confidence | Notes
     */
    fun exportDetailedPdfReport(
        context: Context,
        profileName: String,
        books: List<Book>,
        chapters: List<Chapter>,
        printableChecklistOnly: Boolean = false
    ): File {
        val pdf = PdfDocument()
        val pageWidth = 842 // A4 Landscape for clean 10-column readability
        val pageHeight = 595
        val bookById = books.associateBy { it.id }
        val sorted = chapters.sortedWith(compareBy({ bookById[it.bookId]?.title ?: "" }, { it.orderIndex }))

        val titlePaint = Paint().apply {
            color = Color.BLACK
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val headerPaint = Paint().apply {
            color = Color.BLACK
            textSize = 9.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val cellPaint = Paint().apply {
            color = Color.DKGRAY
            textSize = 8.5f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        }
        val linePaint = Paint().apply {
            color = Color.LTGRAY
            strokeWidth = 0.8f
        }

        val rowsPerPage = 22
        val totalPages = ((sorted.size.coerceAtLeast(1) - 1) / rowsPerPage) + 1

        for (pageIdx in 0 until totalPages) {
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIdx + 1).create()
            val page = pdf.startPage(pageInfo)
            val c = page.canvas
            c.drawColor(Color.WHITE)

            val heading = if (printableChecklistOnly) {
                "StudyProgress Printable Wall Checklist — $profileName (Page ${pageIdx + 1}/$totalPages)"
            } else {
                "StudyProgress Progress Report — $profileName (Page ${pageIdx + 1}/$totalPages)"
            }
            c.drawText(heading, 24f, 34f, titlePaint)
            c.drawText("Generated: ${SpacedRepetitionEngine.formatEpochDayIso(SpacedRepetitionEngine.todayEpochDay())}", 680f, 34f, cellPaint)

            // Column X offsets
            val xs = floatArrayOf(24f, 130f, 265f, 330f, 385f, 440f, 495f, 550f, 600f, 668f)
            val headers = if (printableChecklistOnly) {
                listOf("Book Name", "Chapter", "Start", "[ ] Read", "[ ] Day 1", "[ ] Day 4", "[ ] Day 7", "[ ] PYQ", "Mastered", "Notes")
            } else {
                listOf("Book Name", "Chapter", "Start Date", "Read Done", "1st Rev", "2nd Rev", "3rd Rev", "PYQ Done", "Confidence", "Notes")
            }

            var y = 62f
            headers.forEachIndexed { idx, h -> c.drawText(h, xs[idx], y, headerPaint) }
            y += 6f
            c.drawLine(24f, y, pageWidth - 24f, y, linePaint)
            y += 16f

            val chunk = sorted.drop(pageIdx * rowsPerPage).take(rowsPerPage)
            for (ch in chunk) {
                val bookName = (bookById[ch.bookId]?.title ?: "-").take(18)
                val chTitle = ch.title.take(22)
                val startStr = formatEpochDay(ch.startDateEpochDay)
                val vals = if (printableChecklistOnly) {
                    listOf(
                        bookName, chTitle, startStr,
                        if (ch.completedReadAt != null) "[x]" else "[ ]",
                        if (ch.rev1DoneAt != null) "[x]" else "[ ]",
                        if (ch.rev2DoneAt != null) "[x]" else "[ ]",
                        if (ch.rev3DoneAt != null) "[x]" else "[ ]",
                        if (ch.pyqDone) "[x]" else "[ ]",
                        if (ch.status == ChapterStatus.MASTERED) "[x]" else "[ ]",
                        ch.notes.take(26)
                    )
                } else {
                    listOf(
                        bookName, chTitle, startStr,
                        if (ch.completedReadAt != null) "Done" else "No",
                        if (ch.rev1DoneAt != null) "Done" else "-",
                        if (ch.rev2DoneAt != null) "Done" else "-",
                        if (ch.rev3DoneAt != null) "Done" else "-",
                        if (ch.pyqDone) "Yes" else "No",
                        ch.lastConfidence?.label ?: ch.status.defaultLabel.take(10),
                        ch.notes.take(28)
                    )
                }
                vals.forEachIndexed { idx, v -> c.drawText(v, xs[idx], y, cellPaint) }
                y += 6f
                c.drawLine(24f, y, pageWidth - 24f, y, linePaint)
                y += 15f
            }

            pdf.finishPage(page)
        }

        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val fileName = if (printableChecklistOnly) "revise147_wall_checklist_${System.currentTimeMillis()}.pdf" else "revise147_report_${System.currentTimeMillis()}.pdf"
        val out = File(dir, fileName)
        FileOutputStream(out).use { pdf.writeTo(it) }
        pdf.close()
        return out
    }

    /**
     * 1-tap Shareable Dark-Mode Daily Progress Card image for study groups.
     */
    fun exportDailyProgressCardImage(
        context: Context,
        profile: ExamProfile?,
        streak: StreakSummary,
        revisionsDoneToday: Int,
        chaptersReadToday: Int,
        focusMinutesToday: Int
    ): File {
        val w = 1080
        val h = 620
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(Color.parseColor("#0F1115"))

        val borderPaint = Paint().apply {
            color = Color.parseColor("#2A3140")
            style = Paint.Style.STROKE
            strokeWidth = 4f
        }
        c.drawRoundRect(24f, 24f, w - 24f, h - 24f, 36f, 36f, borderPaint)

        val accentPaint = Paint().apply {
            color = Color.parseColor("#2DD4BF")
            textSize = 36f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val titlePaint = Paint().apply {
            color = Color.parseColor("#F3F4F6")
            textSize = 54f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }
        val subPaint = Paint().apply {
            color = Color.parseColor("#9CA3AF")
            textSize = 30f
        }
        val statPaint = Paint().apply {
            color = Color.parseColor("#F59E0B")
            textSize = 48f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        }

        c.drawText("REVISE147 · DAILY STUDY LOG", 64f, 104f, accentPaint)
        c.drawText(profile?.name ?: "Study Progress", 64f, 174f, titlePaint)
        c.drawText("Date: ${SpacedRepetitionEngine.formatEpochDayIso(SpacedRepetitionEngine.todayEpochDay())}", 64f, 224f, subPaint)

        c.drawText("Revisions Done: $revisionsDoneToday", 64f, 320f, statPaint)
        c.drawText("Chapters Read: $chaptersReadToday", 64f, 390f, statPaint)
        c.drawText("Focus Logged: ${focusMinutesToday}m", 64f, 460f, statPaint)
        c.drawText("Streaks: ${streak.readingStreak}d Read · ${streak.revisionStreak}d Revision", 64f, 540f, accentPaint)

        val dir = File(context.filesDir, "exports").apply { mkdirs() }
        val out = File(dir, "revise147_daily_card_${System.currentTimeMillis()}.png")
        FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
        return out
    }

    fun exportBookTocText(book: Book, chapters: List<Chapter>): String {
        return buildString {
            appendLine("${book.title} (${book.subject})")
            appendLine("=".repeat(32))
            chapters.sortedBy { it.orderIndex }.forEachIndexed { idx, ch ->
                appendLine("${idx + 1}. ${ch.title} [p.${ch.startPage}-${ch.endPage}] (${ch.status.defaultLabel})")
            }
        }
    }

    fun shareFile(context: Context, file: File, mimeType: String, chooserTitle: String) {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = mimeType
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, chooserTitle).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }

    fun sharePlainText(context: Context, text: String, title: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, text)
        }
        context.startActivity(Intent.createChooser(intent, title).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    }
}
