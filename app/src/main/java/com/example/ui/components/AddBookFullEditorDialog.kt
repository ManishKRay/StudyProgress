package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import com.example.data.remote.OnlineBookResult
import com.example.domain.SpacedRepetitionEngine
import com.example.pdf.PdfManager
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import androidx.compose.material.icons.filled.CloudDownload
import java.util.UUID

data class ManualChapterDraft(
    val id: String = UUID.randomUUID().toString(),
    val title: String = "",
    val startPage: String = "",
    val endPage: String = "",
    val topic: String = "",
    val subTopic: String = "",
    val isFinished: Boolean = false,
    val autoFinishDate: Boolean = true,
    val finishEpochDay: Long? = null,
    val notes: String = ""
)

data class ManualBookDraftPayload(
    val title: String,
    val subject: String,
    val edition: String,
    val examTier: String,
    val paper: String,
    val seriesName: String,
    val volumeNumber: Int,
    val totalPages: Int,
    val startDateEpochDay: Long,
    val finishDateEpochDay: Long?,
    val sharedAcrossExams: Boolean,
    val pdfUri: String?,
    val pdfUrl: String?,
    val coverUri: Uri?,
    val remoteCoverUrl: String? = null,
    val bookNotes: String,
    val chapters: List<ManualChapterDraft>
)

/**
 * Generates [count] editable chapter drafts.
 * Pages are ONLY distributed evenly when [totalPages] > 0; otherwise they stay blank.
 */
fun generateChapterDrafts(
    count: Int,
    totalPages: Int,
    existing: List<ManualChapterDraft> = emptyList()
): List<ManualChapterDraft> {
    val safeCount = count.coerceIn(0, 80)
    if (safeCount == 0) return emptyList()
    val shouldDistribute = totalPages > 0
    val baseSize = if (shouldDistribute) totalPages / safeCount else 0
    val remainder = if (shouldDistribute) totalPages % safeCount else 0
    var cursor = 1
    return List(safeCount) { idx ->
        val startStr: String
        val endStr: String
        if (shouldDistribute) {
            val size = baseSize + if (idx < remainder) 1 else 0
            val start = cursor
            val end = if (size > 0) (cursor + size - 1).coerceAtLeast(start) else start
            cursor = end + 1
            startStr = start.toString()
            endStr = end.toString()
        } else {
            startStr = ""
            endStr = ""
        }
        val prev = existing.getOrNull(idx)
        prev?.copy(
            startPage = if (prev.startPage.isBlank() && shouldDistribute) startStr else prev.startPage,
            endPage = if (prev.endPage.isBlank() && shouldDistribute) endStr else prev.endPage
        ) ?: ManualChapterDraft(
            title = "Chapter ${idx + 1}",
            startPage = startStr,
            endPage = endStr
        )
    }
}

private fun redistributePages(
    drafts: List<ManualChapterDraft>,
    totalPages: Int
): List<ManualChapterDraft> {
    if (drafts.isEmpty() || totalPages <= 0) return drafts
    val safeTotal = totalPages.coerceAtLeast(drafts.size)
    val baseSize = safeTotal / drafts.size
    val remainder = safeTotal % drafts.size
    var cursor = 1
    return drafts.mapIndexed { idx, item ->
        val size = baseSize + if (idx < remainder) 1 else 0
        val start = cursor
        val end = (cursor + size - 1).coerceAtLeast(start)
        cursor = end + 1
        item.copy(startPage = start.toString(), endPage = end.toString())
    }
}

@Composable
fun AddBookFullEditorDialog(
    initialOnlineBook: OnlineBookResult? = null,
    onSave: (ManualBookDraftPayload) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val today = remember { SpacedRepetitionEngine.todayEpochDay() }

    var title by remember { mutableStateOf(initialOnlineBook?.title.orEmpty()) }
    var subject by remember { mutableStateOf(initialOnlineBook?.subject.orEmpty()) }
    var edition by remember { mutableStateOf(initialOnlineBook?.editionOrYear.orEmpty()) }
    var tier by remember { mutableStateOf("") }
    var paper by remember { mutableStateOf("") }
    var series by remember { mutableStateOf("") }
    var vol by remember { mutableStateOf("1") }
    var totalPagesInput by remember {
        mutableStateOf(initialOnlineBook?.totalPages?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var chapterCountInput by remember {
        val count = initialOnlineBook?.tocChapters?.takeIf { it.isNotEmpty() }?.size
            ?: initialOnlineBook?.tableOfContents?.takeIf { it.isNotEmpty() }?.size
        mutableStateOf(count?.toString().orEmpty())
    }
    var bookNotes by remember {
        val note = listOfNotNull(
            initialOnlineBook?.author?.takeIf { it.isNotBlank() }?.let { "Author: $it" },
            initialOnlineBook?.description?.takeIf { it.isNotBlank() }
        ).joinToString("\n")
        mutableStateOf(note)
    }
    var shared by remember { mutableStateOf(false) }
    var showOnlineSearch by remember { mutableStateOf(false) }
    var autoFilledFromOnline by remember { mutableStateOf(initialOnlineBook != null) }
    var pageSplitHint by remember { mutableStateOf<String?>(null) }

    // Auto vs Manual Book Dates
    var autoBookDates by remember { mutableStateOf(true) }
    var startDateEpochDay by remember { mutableStateOf(today) }
    var finishDateEpochDay by remember { mutableStateOf(today + 30L) }

    var pdfUri by remember { mutableStateOf<String?>(null) }
    var pdfUrl by remember { mutableStateOf(initialOnlineBook?.onlineReadUrl.orEmpty()) }
    var coverUri by remember { mutableStateOf<Uri?>(null) }
    var remoteCoverUrl by remember { mutableStateOf(initialOnlineBook?.coverUrl) }

    var expandedIds by remember { mutableStateOf(setOf<String>()) }

    val chapterDrafts = remember {
        mutableStateListOf<ManualChapterDraft>().apply {
            val richToc = initialOnlineBook?.tocChapters.orEmpty()
            val onlineToc = initialOnlineBook?.tableOfContents.orEmpty()
            when {
                richToc.isNotEmpty() -> addAll(
                    richToc.map {
                        ManualChapterDraft(
                            title = it.title,
                            startPage = if (it.startPage > 0) it.startPage.toString() else "",
                            endPage = if (it.endPage > 0) it.endPage.toString() else ""
                        )
                    }
                )
                onlineToc.isNotEmpty() -> addAll(onlineToc.map { ManualChapterDraft(title = it) })
                // Do not pre-add dummy chapters; show rows only after user enters a count and taps Generate (or adds manually)
            }
        }
    }

    fun applyOnlineBook(result: OnlineBookResult) {
        title = result.title
        if (result.subject.isNotBlank()) subject = result.subject
        if (result.editionOrYear.isNotBlank()) edition = result.editionOrYear
        totalPagesInput = result.totalPages.takeIf { it > 0 }?.toString().orEmpty()
        remoteCoverUrl = result.coverUrl
        if (!result.onlineReadUrl.isNullOrBlank() && pdfUrl.isBlank()) {
            pdfUrl = result.onlineReadUrl
        }
        coverUri = null
        val note = listOfNotNull(
            result.author.takeIf { it.isNotBlank() }?.let { "Author: $it" },
            result.description.takeIf { it.isNotBlank() }
        ).joinToString("\n")
        if (note.isNotBlank()) bookNotes = note
        if (result.tocChapters.isNotEmpty()) {
            chapterDrafts.clear()
            chapterDrafts.addAll(
                result.tocChapters.map {
                    ManualChapterDraft(
                        title = it.title,
                        startPage = if (it.startPage > 0) it.startPage.toString() else "",
                        endPage = if (it.endPage > 0) it.endPage.toString() else ""
                    )
                }
            )
            chapterCountInput = chapterDrafts.size.toString()
        } else if (result.tableOfContents.isNotEmpty()) {
            chapterDrafts.clear()
            chapterDrafts.addAll(result.tableOfContents.map { ManualChapterDraft(title = it) })
            chapterCountInput = chapterDrafts.size.toString()
        }
        autoFilledFromOnline = true
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            PdfManager.takePersistablePermission(context, uri)
            pdfUri = uri.toString()
        }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) coverUri = uri
    }

    val effectiveFinishDay = if (autoBookDates) {
        val count = chapterDrafts.size.coerceAtLeast(1)
        today + count.toLong().coerceAtLeast(10L)
    } else {
        finishDateEpochDay
    }
    val effectiveStartDay = if (autoBookDates) today else startDateEpochDay
    val effectiveTotalPages = totalPagesInput.toIntOrNull()?.takeIf { it > 0 }
        ?: chapterDrafts.maxOfOrNull { it.endPage.toIntOrNull() ?: 0 } ?: 0

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 8.dp, vertical = 14.dp),
            shape = RoundedCornerShape(22.dp),
            color = CharcoalBg,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Surface(color = MaterialTheme.colorScheme.surface) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = onDismiss) {
                            Icon(Icons.Default.Close, contentDescription = "Close add book dialog")
                        }
                        Icon(
                            Icons.Default.MenuBook,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Add Book & Chapters", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "${chapterDrafts.size} chapters · $effectiveTotalPages pages",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Button(
                            onClick = {
                                onSave(
                                    ManualBookDraftPayload(
                                        title = title.trim(),
                                        subject = subject.trim().ifBlank { "General" },
                                        edition = edition.trim(),
                                        examTier = tier.trim(),
                                        paper = paper.trim(),
                                        seriesName = series.trim(),
                                        volumeNumber = vol.toIntOrNull() ?: 0,
                                        totalPages = effectiveTotalPages,
                                        startDateEpochDay = effectiveStartDay,
                                        finishDateEpochDay = effectiveFinishDay,
                                        sharedAcrossExams = shared,
                                        pdfUri = pdfUri,
                                        pdfUrl = pdfUrl.trim().ifBlank { null },
                                        coverUri = coverUri,
                                        remoteCoverUrl = remoteCoverUrl,
                                        bookNotes = bookNotes.trim(),
                                        chapters = chapterDrafts.toList()
                                    )
                                )
                                onDismiss()
                            },
                            enabled = title.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = CharcoalBg
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.testTag("save_manual_book_btn")
                        ) {
                            Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(5.dp))
                            Text("Save")
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Section 1: Book Identity & Cover Thumbnail
                    item {
                        SectionCard(title = "Book Details & Cover") {
                            if (autoFilledFromOnline) {
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = StatusMastered.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, StatusMastered.copy(alpha = 0.45f)),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Text(
                                            "Auto-filled from internet — review & edit any field or chapter below before saving.",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            modifier = Modifier.weight(1f)
                                        )
                                        TextButton(onClick = { showOnlineSearch = true }) {
                                            Text("Re-search", maxLines = 1)
                                        }
                                    }
                                }
                            }
                            OutlinedButton(
                                onClick = { showOnlineSearch = true },
                                modifier = Modifier.fillMaxWidth().testTag("autofill_online_book_btn"),
                                shape = RoundedCornerShape(10.dp)
                            ) {
                                Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (autoFilledFromOnline) "Search Another Book Online" else "Auto-Fill from Internet (Cover + ToC)",
                                    maxLines = 1
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                // Interactive cover preview box
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                                    modifier = Modifier
                                        .size(width = 68.dp, height = 94.dp)
                                        .clickable {
                                            coverPicker.launch(
                                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                            )
                                        }
                                        .testTag("add_book_cover_btn")
                                ) {
                                    if (coverUri != null || !remoteCoverUrl.isNullOrBlank()) {
                                        AsyncImage(
                                            model = coverUri ?: remoteCoverUrl,
                                            contentDescription = "Selected book cover thumbnail",
                                            contentScale = ContentScale.Crop,
                                            modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(10.dp))
                                        )
                                    } else {
                                        Column(
                                            modifier = Modifier.fillMaxSize().padding(6.dp),
                                            verticalArrangement = Arrangement.Center,
                                            horizontalAlignment = Alignment.CenterHorizontally
                                        ) {
                                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(22.dp))
                                            Spacer(Modifier.height(4.dp))
                                            Text("Cover", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                }

                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = title,
                                        onValueChange = { title = it },
                                        label = { Text("Book Title *") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth().testTag("new_book_title")
                                    )
                                    OutlinedTextField(
                                        value = subject,
                                        onValueChange = { subject = it },
                                        label = { Text("Subject (Polity, History...)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = edition,
                                    onValueChange = { edition = it },
                                    label = { Text("Edition (e.g. 7th Ed)") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.3f).testTag("new_book_edition")
                                )
                                OutlinedTextField(
                                    value = vol,
                                    onValueChange = { vol = it.filter(Char::isDigit) },
                                    label = { Text("Vol No.") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(0.7f).testTag("new_book_volume")
                                )
                                OutlinedTextField(
                                    value = totalPagesInput,
                                    onValueChange = { totalPagesInput = it.filter(Char::isDigit) },
                                    label = { Text("Total Pages") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("new_book_total_pages")
                                )
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(value = tier, onValueChange = { tier = it }, label = { Text("Exam Tier") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = paper, onValueChange = { paper = it }, label = { Text("Paper") }, singleLine = true, modifier = Modifier.weight(1f))
                                OutlinedTextField(value = series, onValueChange = { series = it }, label = { Text("Series") }, singleLine = true, modifier = Modifier.weight(1f))
                            }

                            OutlinedTextField(
                                value = bookNotes,
                                onValueChange = { bookNotes = it },
                                label = { Text("Book Notes (author, sources, strategy, anything...)") },
                                maxLines = 3,
                                modifier = Modifier.fillMaxWidth().testTag("new_book_notes")
                            )

                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text("Share across all Exam Profiles", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                Switch(checked = shared, onCheckedChange = { shared = it })
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedButton(
                                    onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text(if (pdfUri == null) "Attach PDF" else "PDF ✓")
                                }
                                OutlinedTextField(
                                    value = pdfUrl,
                                    onValueChange = { pdfUrl = it },
                                    label = { Text("Or Web PDF URL") },
                                    singleLine = true,
                                    modifier = Modifier.weight(1.4f)
                                )
                            }
                        }
                    }

                    // Section 2: Reading Start & Finish Date (Auto / Manual Checkbox)
                    item {
                        SectionCard(title = "Reading Dates (Start & Finish)") {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { autoBookDates = !autoBookDates }
                            ) {
                                Checkbox(
                                    checked = autoBookDates,
                                    onCheckedChange = { autoBookDates = it },
                                    modifier = Modifier.testTag("book_auto_dates_checkbox")
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        if (autoBookDates) "Auto Date Selection (Editable)" else "Manual Date Selection",
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        if (autoBookDates) "Auto-filled · tap Start or Finish anytime to customize"
                                        else "Custom dates active · tap Start or Finish to change",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                OutlinedButton(
                                    onClick = {
                                        openEpochDayDatePicker(context, effectiveStartDay) {
                                            autoBookDates = false
                                            startDateEpochDay = it
                                            if (finishDateEpochDay < it) finishDateEpochDay = it
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("book_start_date_btn")
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Start: ${SpacedRepetitionEngine.formatEpochDayShort(effectiveStartDay)}", style = MaterialTheme.typography.labelMedium.tabular())
                                }
                                OutlinedButton(
                                    onClick = {
                                        openEpochDayDatePicker(context, effectiveFinishDay) {
                                            autoBookDates = false
                                            finishDateEpochDay = it
                                        }
                                    },
                                    modifier = Modifier.weight(1f).testTag("book_finish_date_btn")
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Finish: ${SpacedRepetitionEngine.formatEpochDayShort(effectiveFinishDay)}", style = MaterialTheme.typography.labelMedium.tabular())
                                }
                            }
                        }
                    }

                    // Section 3: Auto-Generate Chapters Control
                    item {
                        SectionCard(title = "Chapters Generator (Auto-Creates Editable Rows)") {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = chapterCountInput,
                                    onValueChange = { chapterCountInput = it.filter(Char::isDigit).take(2) },
                                    label = { Text("No. of Chapters") },
                                    placeholder = { Text("e.g. 12") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.weight(1f).testTag("chapter_count_input")
                                )
                                val parsedCount = chapterCountInput.toIntOrNull()?.takeIf { it > 0 }
                                Button(
                                    onClick = {
                                        val count = (parsedCount ?: return@Button).coerceIn(1, 80)
                                        val total = totalPagesInput.toIntOrNull() ?: 0
                                        pageSplitHint = null
                                        val updated = generateChapterDrafts(count, total, chapterDrafts.toList())
                                        chapterDrafts.clear()
                                        chapterDrafts.addAll(updated)
                                    },
                                    enabled = parsedCount != null,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = CharcoalBg
                                    ),
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.testTag("generate_chapters_btn")
                                ) {
                                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(5.dp))
                                    Text("Generate")
                                }
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (chapterDrafts.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            val total = totalPagesInput.toIntOrNull() ?: 0
                                            if (total <= 0) {
                                                pageSplitHint = "Enter Total Pages first to split evenly."
                                            } else {
                                                pageSplitHint = null
                                                val spread = redistributePages(chapterDrafts.toList(), total)
                                                chapterDrafts.clear()
                                                chapterDrafts.addAll(spread)
                                            }
                                        }
                                    ) {
                                        Text("Split Pages Evenly")
                                    }
                                }
                                TextButton(
                                    onClick = {
                                        val lastEnd = chapterDrafts.lastOrNull()?.endPage?.toIntOrNull() ?: 0
                                        val hasPages = lastEnd > 0
                                        val newDraft = ManualChapterDraft(
                                            title = "Chapter ${chapterDrafts.size + 1}",
                                            startPage = if (hasPages) (lastEnd + 1).toString() else "",
                                            endPage = ""
                                        )
                                        chapterDrafts.add(newDraft)
                                        chapterCountInput = chapterDrafts.size.toString()
                                        expandedIds = expandedIds + newDraft.id
                                    }
                                ) {
                                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Add Row")
                                }
                                if (chapterDrafts.isNotEmpty()) {
                                    TextButton(
                                        onClick = {
                                            expandedIds = if (expandedIds.size == chapterDrafts.size) {
                                                emptySet()
                                            } else {
                                                chapterDrafts.map { it.id }.toSet()
                                            }
                                        }
                                    ) {
                                        Text(
                                            if (expandedIds.size == chapterDrafts.size) "Collapse All" else "Edit All",
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                            if (chapterDrafts.isEmpty()) {
                                Text(
                                    "Enter the number of chapters above and tap Generate, or tap Add Row to add one manually.",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            pageSplitHint?.let { hint ->
                                Text(hint, style = MaterialTheme.typography.labelSmall, color = StatusWeak)
                            }
                        }
                    }

                    // Individual Editable Chapter Rows
                    itemsIndexed(chapterDrafts, key = { _, ch -> ch.id }) { idx, draft ->
                        val isExpanded = draft.id in expandedIds
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(
                                1.dp,
                                if (draft.isFinished) StatusMastered.copy(alpha = 0.6f)
                                else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(10.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                // Compact header row: # + Editable Name + Finished Checkbox + Expand Details
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)
                                    ) {
                                        Text(
                                            text = "${idx + 1}",
                                            style = MaterialTheme.typography.labelLarge.tabular(),
                                            color = MaterialTheme.colorScheme.primary,
                                            fontWeight = FontWeight.Bold,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    OutlinedTextField(
                                        value = draft.title,
                                        onValueChange = { chapterDrafts[idx] = draft.copy(title = it) },
                                        label = { Text("Chapter ${idx + 1} Name") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                        Text("Done", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                        Checkbox(
                                            checked = draft.isFinished,
                                            onCheckedChange = { checked ->
                                                chapterDrafts[idx] = draft.copy(
                                                    isFinished = checked,
                                                    finishEpochDay = if (checked) (draft.finishEpochDay ?: today) else null
                                                )
                                            }
                                        )
                                    }
                                    IconButton(onClick = {
                                        expandedIds = if (isExpanded) expandedIds - draft.id else expandedIds + draft.id
                                    }) {
                                        Icon(
                                            if (isExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                                            contentDescription = "Expand chapter details"
                                        )
                                    }
                                }

                                // Page range + Topic/Subtopic summary always easy to edit
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = draft.startPage,
                                        onValueChange = { chapterDrafts[idx] = draft.copy(startPage = it.filter(Char::isDigit)) },
                                        label = { Text("From Pg") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.8f)
                                    )
                                    OutlinedTextField(
                                        value = draft.endPage,
                                        onValueChange = { chapterDrafts[idx] = draft.copy(endPage = it.filter(Char::isDigit)) },
                                        label = { Text("To Pg") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(0.8f)
                                    )
                                    OutlinedTextField(
                                        value = draft.topic,
                                        onValueChange = { chapterDrafts[idx] = draft.copy(topic = it) },
                                        label = { Text("Topic") },
                                        singleLine = true,
                                        modifier = Modifier.weight(1.4f)
                                    )
                                }

                                if (isExpanded || draft.subTopic.isNotBlank() || draft.notes.isNotBlank() || draft.isFinished) {
                                    OutlinedTextField(
                                        value = draft.subTopic,
                                        onValueChange = { chapterDrafts[idx] = draft.copy(subTopic = it) },
                                        label = { Text("Sub-topics (comma separated)") },
                                        singleLine = true,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    OutlinedTextField(
                                        value = draft.notes,
                                        onValueChange = { chapterDrafts[idx] = draft.copy(notes = it) },
                                        label = { Text("Chapter Notes (anything important)") },
                                        maxLines = 2,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                    if (draft.isFinished) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier.clickable {
                                                    chapterDrafts[idx] = draft.copy(autoFinishDate = !draft.autoFinishDate)
                                                }
                                            ) {
                                                Checkbox(
                                                    checked = draft.autoFinishDate,
                                                    onCheckedChange = { auto ->
                                                        chapterDrafts[idx] = draft.copy(
                                                            autoFinishDate = auto,
                                                            finishEpochDay = if (auto) today else (draft.finishEpochDay ?: today)
                                                        )
                                                    }
                                                )
                                                Text("Auto date", style = MaterialTheme.typography.labelMedium)
                                            }
                                            val chFinish = if (draft.autoFinishDate) today else (draft.finishEpochDay ?: today)
                                            OutlinedButton(
                                                onClick = {
                                                    openEpochDayDatePicker(context, chFinish) { picked ->
                                                        chapterDrafts[idx] = draft.copy(
                                                            autoFinishDate = false,
                                                            finishEpochDay = picked
                                                        )
                                                    }
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(Modifier.width(4.dp))
                                                Text("Finished: ${SpacedRepetitionEngine.formatEpochDayShort(chFinish)}", style = MaterialTheme.typography.labelSmall.tabular())
                                            }
                                        }
                                    }
                                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                                        TextButton(
                                            onClick = {
                                                chapterDrafts.removeAt(idx)
                                                chapterCountInput = chapterDrafts.size.toString()
                                            }
                                        ) {
                                            Icon(Icons.Default.Delete, contentDescription = null, tint = StatusWeak, modifier = Modifier.size(15.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Remove Chapter", color = StatusWeak)
                                        }
                                    }
                                }
                            }
                        }
                    }

                    item { Spacer(Modifier.height(24.dp)) }
                }
            }
        }
    }

    if (showOnlineSearch) {
        OnlineBookSearchDialog(
            initialQuery = title,
            onSelectBook = { applyOnlineBook(it) },
            onDismiss = { showOnlineSearch = false }
        )
    }
}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.Bold)
            content()
        }
    }
}
