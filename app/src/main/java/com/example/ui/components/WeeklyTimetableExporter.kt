package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import com.example.data.model.WeeklyTimetableRow
import java.io.File
import java.io.FileOutputStream

private val EXPORT_DAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

/**
 * Renders the colorful Weekly Schedule wall sheet (matching crisp white paper,
 * colored borders, pastel cell fills, bold title + wrapped subtitle) into a PNG image.
 */
fun exportWeeklyTimetablePng(
    context: Context,
    title: String,
    rows: List<WeeklyTimetableRow>
): File {
    val width = 1920
    val height = maxOf(1080, 210 + rows.size * 118 + 60)
    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawWeeklyScheduleCanvas(canvas, width.toFloat(), height.toFloat(), title, rows)

    val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(outDir, "StudyProgress_Weekly_Schedule.png")
    FileOutputStream(outFile).use { fos ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
    }
    bitmap.recycle()
    return outFile
}

/**
 * Renders a crisp landscape A4 printable PDF of the colorful Weekly Schedule.
 */
fun exportWeeklyTimetablePdf(
    context: Context,
    title: String,
    rows: List<WeeklyTimetableRow>
): File {
    val pageW = 1190
    val pageH = 842
    val doc = PdfDocument()
    val pageInfo = PdfDocument.PageInfo.Builder(pageW, pageH, 1).create()
    val page = doc.startPage(pageInfo)
    drawWeeklyScheduleCanvas(page.canvas, pageW.toFloat(), pageH.toFloat(), title, rows)
    doc.finishPage(page)

    val outDir = File(context.cacheDir, "exports").apply { mkdirs() }
    val outFile = File(outDir, "StudyProgress_Weekly_Schedule.pdf")
    FileOutputStream(outFile).use { fos -> doc.writeTo(fos) }
    doc.close()
    return outFile
}

private fun drawWeeklyScheduleCanvas(
    canvas: Canvas,
    w: Float,
    h: Float,
    title: String,
    rows: List<WeeklyTimetableRow>
) {
    canvas.drawColor(AndroidColor.WHITE)

    val padX = w * 0.032f
    val padTop = h * 0.055f
    val tableW = w - (padX * 2f)
    val timeColW = tableW * 0.11f
    val dayColW = (tableW - timeColW) / 7f

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#111827")
        textSize = (w * 0.025f).coerceIn(22f, 44f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    canvas.drawText(title, padX, padTop + titlePaint.textSize, titlePaint)

    val headerTop = padTop + titlePaint.textSize + h * 0.025f
    val headerH = (h * 0.055f).coerceIn(34f, 64f)

    val headerBg = Paint().apply { color = AndroidColor.parseColor("#F3F4F6") }
    val gridBorder = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#D1D5DB")
        style = Paint.Style.STROKE
        strokeWidth = 1.5f
    }
    val headerText = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#1F2937")
        textSize = (w * 0.0115f).coerceIn(12f, 22f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }

    canvas.drawRect(padX, headerTop, padX + tableW, headerTop + headerH, headerBg)
    canvas.drawRect(padX, headerTop, padX + tableW, headerTop + headerH, gridBorder)
    canvas.drawText("Time", padX + 10f, headerTop + headerH * 0.64f, headerText)
    EXPORT_DAYS.forEachIndexed { i, day ->
        val x = padX + timeColW + i * dayColW
        canvas.drawLine(x, headerTop, x, headerTop + headerH, gridBorder)
        canvas.drawText(day, x + 10f, headerTop + headerH * 0.64f, headerText)
    }

    val safeRows = rows.size.coerceAtLeast(1)
    val availableH = h - (headerTop + headerH) - (h * 0.055f)
    val rowH = (availableH / safeRows).coerceIn(58f, 128f)

    val timePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#1F2937")
        textSize = (w * 0.0096f).coerceIn(10f, 18f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
    }
    val cellTitlePaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#111827")
        textSize = (w * 0.0102f).coerceIn(10.5f, 19f)
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val cellSubPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#374151")
        textSize = (w * 0.0082f).coerceIn(8.5f, 15.5f)
    }
    val timeCellBg = Paint().apply { color = AndroidColor.parseColor("#F9FAFB") }

    rows.forEachIndexed { rIdx, row ->
        val y = headerTop + headerH + rIdx * rowH
        // Time column
        canvas.drawRect(padX, y, padX + timeColW, y + rowH, timeCellBg)
        canvas.drawRect(padX, y, padX + timeColW, y + rowH, gridBorder)
        canvas.drawText("${row.startTime} - ${row.endTime}", padX + 8f, y + rowH * 0.45f, timePaint)

        for (d in 0 until 7) {
            val cell = row.cells.getOrNull(d)
            val x = padX + timeColW + d * dayColW
            val rect = RectF(x, y, x + dayColW, y + rowH)
            if (cell != null && cell.title.isNotBlank()) {
                val swatch = timetableSwatchForKey(cell.colorKey)
                val fill = Paint().apply { color = AndroidColor.parseColor(swatch.lightBgHex) }
                val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
                    color = AndroidColor.parseColor(swatch.lightBorderHex)
                    style = Paint.Style.STROKE
                    strokeWidth = 2.4f
                }
                canvas.drawRect(rect, fill)
                canvas.drawRect(rect, stroke)

                val innerW = (dayColW - 18f).toInt().coerceAtLeast(24)
                val titleLayout = StaticLayout.Builder.obtain(
                    cell.title, 0, cell.title.length, cellTitlePaint, innerW
                ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(2).build()

                canvas.save()
                canvas.translate(x + 9f, y + 10f)
                titleLayout.draw(canvas)
                if (cell.subtitle.isNotBlank()) {
                    canvas.translate(0f, titleLayout.height.toFloat() + 3f)
                    val subLayout = StaticLayout.Builder.obtain(
                        cell.subtitle, 0, cell.subtitle.length, cellSubPaint, innerW
                    ).setAlignment(Layout.Alignment.ALIGN_NORMAL).setMaxLines(3).build()
                    subLayout.draw(canvas)
                }
                canvas.restore()
            } else {
                val emptyFill = Paint().apply { color = AndroidColor.parseColor("#F3F4F6") }
                canvas.drawRect(rect, emptyFill)
                canvas.drawRect(rect, gridBorder)
            }
        }
    }

    val footerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = AndroidColor.parseColor("#6B7280")
        textSize = (w * 0.0082f).coerceIn(9f, 14f)
    }
    canvas.drawText("Created with StudyProgress · Printable Weekly Schedule", padX, h - h * 0.02f, footerPaint)
}
