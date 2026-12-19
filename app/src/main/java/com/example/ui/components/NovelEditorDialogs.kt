package com.example.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.NovelBook
import com.example.data.model.NovelChapterItem
import com.example.data.model.NovelShelf
import com.example.data.remote.OnlineBookResult
import com.example.pdf.PdfManager
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import java.io.File
import java.util.UUID

/**
 * Generates [count] novel chapter items, distributing pages evenly only when [totalPages] > 0.
 */
private fun generateNovelChapters(
    count: Int,
    totalPages: Int,
    existing: List<NovelChapterItem> = emptyList()
): List<NovelChapterItem> {
    val safeCount = count.coerceIn(1, 80)
    val base = if (totalPages > 0) totalPages / safeCount else 0
    val rem = if (totalPages > 0) totalPages % safeCount else 0
    var cursor = 1
    return List(safeCount) { idx ->
        val startPg: Int
        val endPg: Int
        if (totalPages > 0) {
            val sz = base + if (idx < rem) 1 else 0
            startPg = cursor
            endPg = if (sz > 0) (cursor + sz - 1).coerceAtLeast(startPg) else startPg
            cursor = endPg + 1
        } else {
            startPg = 0
            endPg = 0
        }
        existing.getOrNull(idx)?.let { prev ->
            if (prev.startPage == 0 && startPg > 0) prev.copy(startPage = startPg, endPage = endPg) else prev
        } ?: NovelChapterItem(
            id = UUID.randomUUID().toString(),
            title = "Chapter ${idx + 1}",
            startPage = startPg,
            endPage = endPg
        )
    }
}

private fun onlineResultToNovelChapters(result: OnlineBookResult): List<NovelChapterItem> {
    return if (result.tocChapters.isNotEmpty()) {
        result.tocChapters.map {
            NovelChapterItem(
                id = UUID.randomUUID().toString(),
                title = it.title,
                startPage = it.startPage,
                endPage = it.endPage
            )
        }
    } else {
        result.tableOfContents.map {
            NovelChapterItem(
                id = UUID.randomUUID().toString(),
                title = it
            )
        }
    }
}

/**
 * Full editable dialog for adding or editing a Novel with cover, page progress,
 * offline PDF + online reading link, shelf state, and chapter checklist with pages
 * (works completely offline manually OR auto-fills online).
 */
@Composable
fun NovelEditorDialog(
    existingNovel: NovelBook? = null,
    existingCoverPath: String? = null,
    existingChapters: List<NovelChapterItem> = emptyList(),
    existingOnlineUrl: String? = null,
    initialOnlineBook: OnlineBookResult? = null,
    onSave: (
        novel: NovelBook,
        coverUri: Uri?,
        remoteCoverUrl: String?,
        chapters: List<NovelChapterItem>,
        onlineUrl: String?
    ) -> Unit,
    onRemoveCover: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val novelId = remember { existingNovel?.id ?: UUID.randomUUID().toString() }

    var title by remember { mutableStateOf(initialOnlineBook?.title ?: existingNovel?.title.orEmpty()) }
    var author by remember { mutableStateOf(initialOnlineBook?.author ?: existingNovel?.author.orEmpty()) }
    var totalPages by remember {
        val pg = initialOnlineBook?.totalPages?.takeIf { it > 0 }
            ?: existingNovel?.totalPages?.takeIf { it > 0 }
            ?: 0
        mutableStateOf(if (pg > 0) pg.toString() else "")
    }
    var currentPage by remember {
        mutableStateOf(existingNovel?.currentPage?.takeIf { it > 0 }?.toString().orEmpty())
    }
    var shelf by remember { mutableStateOf(existingNovel?.shelf ?: NovelShelf.CURRENTLY_READING) }
    var reflection by remember {
        mutableStateOf(existingNovel?.reflection ?: initialOnlineBook?.description.orEmpty())
    }
    var pdfUri by remember { mutableStateOf(existingNovel?.pdfUri) }
    var onlineUrl by remember {
        mutableStateOf(existingOnlineUrl ?: initialOnlineBook?.onlineReadUrl.orEmpty())
    }
    var pickedCoverUri by remember { mutableStateOf<Uri?>(null) }
    var remoteCoverUrl by remember { mutableStateOf(initialOnlineBook?.coverUrl) }
    var coverRemoved by remember { mutableStateOf(false) }
    var showOnlineAutofill by remember { mutableStateOf(false) }
    var newChapterText by remember { mutableStateOf("") }
    var newChapterStartPg by remember { mutableStateOf("") }
    var newChapterEndPg by remember { mutableStateOf("") }
    var autoChapterCount by remember { mutableStateOf("") }

    val chapters = remember {
        mutableStateListOf<NovelChapterItem>().apply {
            val onlineMapped = initialOnlineBook?.let { onlineResultToNovelChapters(it) }.orEmpty()
            if (existingChapters.isNotEmpty()) {
                addAll(existingChapters)
            } else if (onlineMapped.isNotEmpty()) {
                addAll(onlineMapped)
            }
        }
    }

    val pdfPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) {
            PdfManager.takePersistablePermission(context, uri)
            pdfUri = uri.toString()
        }
    }
    val coverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            pickedCoverUri = uri
            coverRemoved = false
        }
    }

    fun applyOnlineResult(result: OnlineBookResult) {
        title = result.title
        if (result.author.isNotBlank()) author = result.author
        if (result.totalPages > 0) totalPages = result.totalPages.toString()
        if (result.description.isNotBlank() && reflection.isBlank()) reflection = result.description
        if (!result.onlineReadUrl.isNullOrBlank()) onlineUrl = result.onlineReadUrl
        remoteCoverUrl = result.coverUrl
        pickedCoverUri = null
        coverRemoved = false
        val mapped = onlineResultToNovelChapters(result)
        if (mapped.isNotEmpty()) {
            chapters.clear()
            chapters.addAll(mapped)
        }
    }

    val coverModel: Any? = when {
        pickedCoverUri != null -> pickedCoverUri
        !remoteCoverUrl.isNullOrBlank() -> remoteCoverUrl
        !coverRemoved && !existingCoverPath.isNullOrBlank() && File(existingCoverPath).exists() -> File(existingCoverPath)
        else -> null
    }

    ReviseUnifiedDialog(
        title = if (existingNovel == null) "Add Novel" else "Edit Novel",
        subtitle = "Cover, chapters, pages, offline PDF & online link (no revision clutter)",
        onDismiss = onDismiss,
        confirmLabel = if (existingNovel == null) "Add to Shelf" else "Save Changes",
        confirmEnabled = title.isNotBlank(),
        onConfirm = {
            val totPg = totalPages.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val curPg = currentPage.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val safeCurPg = if (totPg > 0) curPg.coerceAtMost(totPg) else curPg
            val chList = chapters.toList()
            val allChaptersDone = chList.isNotEmpty() && chList.all { it.isDone }
            val resolvedShelf = when {
                shelf == NovelShelf.FINISHED -> NovelShelf.FINISHED
                totPg > 0 && safeCurPg >= totPg -> NovelShelf.FINISHED
                allChaptersDone -> NovelShelf.FINISHED
                else -> shelf
            }
            val finalCurPg = if (resolvedShelf == NovelShelf.FINISHED && totPg > 0 && safeCurPg == 0) totPg else safeCurPg

            if (coverRemoved && existingNovel != null) {
                onRemoveCover?.invoke()
            }
            val savedNovel = (existingNovel ?: NovelBook(id = novelId, title = title.trim())).copy(
                id = novelId,
                title = title.trim(),
                author = author.trim(),
                totalPages = totPg,
                currentPage = finalCurPg,
                shelf = resolvedShelf,
                currentChapter = chList.firstOrNull { !it.isDone }?.title
                    ?: chList.lastOrNull()?.title.orEmpty(),
                reflection = reflection.trim(),
                pdfUri = pdfUri
            )
            onSave(
                savedNovel,
                pickedCoverUri,
                if (coverRemoved) null else remoteCoverUrl,
                chList,
                onlineUrl.trim().takeIf { it.isNotBlank() }
            )
            onDismiss()
        }
    ) {
        if (initialOnlineBook != null) {
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = StatusMastered.copy(alpha = 0.14f),
                border = BorderStroke(1.dp, StatusMastered.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusMastered, modifier = Modifier.size(16.dp))
                    Text(
                        "Auto-filled from online — edit any field below before saving.",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            Spacer(Modifier.height(8.dp))
        }

        OutlinedButton(
            onClick = { showOnlineAutofill = true },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("novel_online_autofill_btn")
        ) {
            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Auto-Fill Novel Online (Cover + Chapters + Link)", maxLines = 1)
        }
        Spacer(Modifier.height(10.dp))

        Row(
            verticalAlignment = Alignment.Top,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)),
                    modifier = Modifier
                        .size(width = 66.dp, height = 94.dp)
                        .clickable {
                            coverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        }
                        .testTag("novel_cover_picker_btn")
                ) {
                    if (coverModel != null) {
                        AsyncImage(
                            model = coverModel,
                            contentDescription = "Novel cover preview",
                            contentScale = ContentScale.Crop,
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(RoundedCornerShape(10.dp))
                        )
                    } else {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Icon(Icons.Default.PhotoLibrary, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                            Text("Cover", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
                if (coverModel != null) {
                    TextButton(onClick = {
                        pickedCoverUri = null
                        remoteCoverUrl = null
                        coverRemoved = true
                    }) {
                        Text("Remove", style = MaterialTheme.typography.labelSmall, color = StatusWeak)
                    }
                }
            }

            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Novel Title *") },
                    singleLine = true,
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("novel_title_input")
                )
                OutlinedTextField(
                    value = author,
                    onValueChange = { author = it },
                    label = { Text("Author") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedTextField(
                value = currentPage,
                onValueChange = { currentPage = it.filter(Char::isDigit) },
                label = { Text("Finished Pg") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = totalPages,
                onValueChange = { totalPages = it.filter(Char::isDigit) },
                label = { Text("Total Pages") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }

        Spacer(Modifier.height(8.dp))
        Text("Shelf Status", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            NovelShelf.entries.forEach { s ->
                FilterChip(
                    selected = shelf == s,
                    onClick = { shelf = s },
                    label = { Text(novelShortShelfLabel(s), maxLines = 1) }
                )
            }
        }

        Spacer(Modifier.height(8.dp))
        // Novel Chapters section (offline manual + optional online fetch + quick Gen with pages!)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                "Chapters (${chapters.count { it.isDone }}/${chapters.size})",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                OutlinedTextField(
                    value = autoChapterCount,
                    onValueChange = { autoChapterCount = it.filter(Char::isDigit).take(2) },
                    label = { Text("#") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.width(56.dp)
                )
                val parsedNovelCount = autoChapterCount.toIntOrNull()?.takeIf { it > 0 }
                TextButton(
                    enabled = parsedNovelCount != null,
                    onClick = {
                        val count = (parsedNovelCount ?: return@TextButton).coerceIn(1, 80)
                        val tot = totalPages.toIntOrNull() ?: 0
                        val updated = generateNovelChapters(count, tot, chapters.toList())
                        chapters.clear()
                        chapters.addAll(updated)
                    }
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(15.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Gen", maxLines = 1)
                }
            }
        }

        // Offline Manual Chapter Entry (Title + Optional Start/End Pages)
        OutlinedTextField(
            value = newChapterText,
            onValueChange = { newChapterText = it },
            placeholder = { Text("Add chapter name (works offline)...") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = newChapterStartPg,
                onValueChange = { newChapterStartPg = it.filter(Char::isDigit) },
                placeholder = { Text("Start pg") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = newChapterEndPg,
                onValueChange = { newChapterEndPg = it.filter(Char::isDigit) },
                placeholder = { Text("End pg") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = {
                val label = newChapterText.trim().ifBlank { "Chapter ${chapters.size + 1}" }
                val s = newChapterStartPg.toIntOrNull() ?: 0
                val e = (newChapterEndPg.toIntOrNull() ?: s).let { if (s > 0) it.coerceAtLeast(s) else 0 }
                chapters.add(
                    NovelChapterItem(
                        id = UUID.randomUUID().toString(),
                        title = label,
                        startPage = s,
                        endPage = e
                    )
                )
                newChapterText = ""
                newChapterStartPg = ""
                newChapterEndPg = ""
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add novel chapter", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(3.dp))
                Text("Add", maxLines = 1)
            }
        }

        if (chapters.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Column(verticalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                chapters.forEachIndexed { idx, item ->
                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Checkbox(
                                checked = item.isDone,
                                onCheckedChange = { checked -> chapters[idx] = item.copy(isDone = checked) }
                            )
                            OutlinedTextField(
                                value = item.title,
                                onValueChange = { chapters[idx] = item.copy(title = it) },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            IconButton(onClick = { chapters.removeAt(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove chapter", tint = StatusWeak, modifier = Modifier.size(18.dp))
                            }
                        }
                        if (item.startPage > 0) {
                            Text(
                                text = item.pageRangeLabel,
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(start = 48.dp)
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = reflection,
            onValueChange = { reflection = it },
            label = { Text("Notes / Summary (Optional)") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(8.dp))
        Text("Direct Access (Offline & Online)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(4.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            OutlinedButton(
                onClick = { pdfPicker.launch(arrayOf("application/pdf")) },
                modifier = Modifier.weight(1f)
            ) {
                Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(4.dp))
                Text(if (pdfUri == null) "Attach PDF" else "PDF Linked ✓", maxLines = 1)
            }
            if (pdfUri != null) {
                TextButton(onClick = { pdfUri = null }) {
                    Text("Clear", color = StatusWeak)
                }
            }
        }
        Spacer(Modifier.height(6.dp))
        OutlinedTextField(
            value = onlineUrl,
            onValueChange = { onlineUrl = it },
            label = { Text("Online Reading URL (Optional)") },
            placeholder = { Text("https://archive.org/... or preview link") },
            leadingIcon = { Icon(Icons.Default.Link, contentDescription = null, modifier = Modifier.size(18.dp)) },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("novel_online_url_input")
        )
    }

    if (showOnlineAutofill) {
        OnlineBookSearchDialog(
            initialQuery = title,
            dialogTitle = "Search Novel Online",
            dialogSubtitle = "Auto-fills cover, author, pages, reading link & chapters (with pages when available)",
            onSelectBook = { applyOnlineResult(it) },
            onDismiss = { showOnlineAutofill = false }
        )
    }
}

/**
 * Simple standalone checklist dialog for adding & ticking off novel chapters offline or fetching online,
 * including optional page numbers and a nice progress bar.
 */
@Composable
fun NovelChaptersDialog(
    novel: NovelBook,
    initialChapters: List<NovelChapterItem>,
    onSaveChapters: (chapters: List<NovelChapterItem>, onlineUrlFound: String?, totalPagesFound: Int) -> Unit,
    onDismiss: () -> Unit
) {
    val items = remember { mutableStateListOf<NovelChapterItem>().apply { addAll(initialChapters) } }
    var newTitle by remember { mutableStateOf("") }
    var newStartPg by remember { mutableStateOf("") }
    var newEndPg by remember { mutableStateOf("") }
    var showOnlineFetch by remember { mutableStateOf(false) }
    var onlineUrlFound by remember { mutableStateOf<String?>(null) }
    var totalPagesFound by remember { mutableStateOf(0) }
    val doneCount = items.count { it.isDone }
    val pct = if (items.isNotEmpty()) (doneCount * 100) / items.size else 0

    ReviseUnifiedDialog(
        title = "${novel.title} · Chapters",
        subtitle = if (items.isEmpty()) "Add manually offline or auto-fetch online" else "$doneCount/${items.size} finished ($pct%)",
        icon = Icons.Default.MenuBook,
        onDismiss = onDismiss,
        confirmLabel = "Save",
        onConfirm = {
            onSaveChapters(items.toList(), onlineUrlFound, totalPagesFound)
            onDismiss()
        }
    ) {
        if (items.isNotEmpty()) {
            LinearProgressIndicator(
                progress = { (doneCount.toFloat() / items.size).coerceIn(0f, 1f) },
                color = if (pct >= 100) StatusMastered else MaterialTheme.colorScheme.primary,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(RoundedCornerShape(4.dp))
            )
            Spacer(Modifier.height(8.dp))
        }

        OutlinedButton(
            onClick = { showOnlineFetch = true },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("novel_chapters_fetch_online_btn")
        ) {
            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Auto-Add Chapters & Pages Online", maxLines = 1)
        }
        Spacer(Modifier.height(8.dp))

        OutlinedTextField(
            value = newTitle,
            onValueChange = { newTitle = it },
            placeholder = { Text("New chapter title (works offline)...") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("novel_add_chapter_input")
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            OutlinedTextField(
                value = newStartPg,
                onValueChange = { newStartPg = it.filter(Char::isDigit) },
                placeholder = { Text("Start pg") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = newEndPg,
                onValueChange = { newEndPg = it.filter(Char::isDigit) },
                placeholder = { Text("End pg") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedButton(onClick = {
                val label = newTitle.trim().ifBlank { "Chapter ${items.size + 1}" }
                val s = newStartPg.toIntOrNull() ?: 0
                val e = (newEndPg.toIntOrNull() ?: s).let { if (s > 0) it.coerceAtLeast(s) else 0 }
                items.add(
                    NovelChapterItem(
                        id = UUID.randomUUID().toString(),
                        title = label,
                        startPage = s,
                        endPage = e
                    )
                )
                newTitle = ""
                newStartPg = ""
                newEndPg = ""
            }) {
                Icon(Icons.Default.Add, contentDescription = "Add Chapter", modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(3.dp))
                Text("Add", maxLines = 1)
            }
        }
        Spacer(Modifier.height(8.dp))
        if (items.isEmpty()) {
            Text(
                "No chapters yet. Enter a title above to add offline, fetch online, or generate below.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            var genCount by remember { mutableStateOf("") }
            Spacer(Modifier.height(6.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = genCount,
                    onValueChange = { genCount = it.filter(Char::isDigit).take(2) },
                    label = { Text("No. of chapters") },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f)
                )
                val parsed = genCount.toIntOrNull()?.takeIf { it > 0 }
                OutlinedButton(
                    enabled = parsed != null,
                    onClick = {
                        val c = (parsed ?: return@OutlinedButton).coerceIn(1, 80)
                        items.addAll(generateNovelChapters(c, novel.totalPages))
                    }
                ) {
                    Text("Generate", maxLines = 1)
                }
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 280.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                itemsIndexed(items, key = { _, ch -> ch.id }) { idx, ch ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp)
                        ) {
                            Checkbox(
                                checked = ch.isDone,
                                onCheckedChange = { checked -> items[idx] = ch.copy(isDone = checked) }
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = ch.title,
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        textDecoration = if (ch.isDone) TextDecoration.LineThrough else TextDecoration.None
                                    ),
                                    color = if (ch.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                                )
                                if (ch.startPage > 0) {
                                    Text(
                                        text = ch.pageRangeLabel,
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                            IconButton(onClick = { items.removeAt(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete chapter", tint = StatusWeak, modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }
        }
    }

    if (showOnlineFetch) {
        OnlineBookSearchDialog(
            initialQuery = novel.title,
            dialogTitle = "Fetch Novel Chapters Online",
            dialogSubtitle = "Imports published chapter names & page ranges",
            onSelectBook = { picked ->
                val mapped = onlineResultToNovelChapters(picked)
                if (mapped.isNotEmpty()) {
                    items.clear()
                    items.addAll(mapped)
                }
                if (!picked.onlineReadUrl.isNullOrBlank()) {
                    onlineUrlFound = picked.onlineReadUrl
                }
                if (picked.totalPages > 0) {
                    totalPagesFound = picked.totalPages
                }
            },
            onDismiss = { showOnlineFetch = false }
        )
    }
}

fun novelShortShelfLabel(shelf: NovelShelf): String = when (shelf) {
    NovelShelf.WANT_TO_READ -> "Want to Read"
    NovelShelf.CURRENTLY_READING -> "Reading"
    NovelShelf.FINISHED -> "Finished"
}
