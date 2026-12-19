package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.AppSettings
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.NovelBook
import com.example.data.model.NovelShelf
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.tabular
import java.io.File

/**
 * 2-step Book -> Chapter picker so users can easily link a Pomodoro session
 * to any specific chapter inside any book.
 */
@Composable
fun BookChapterPickerDialog(
    books: List<Book>,
    chapters: List<Chapter>,
    bookCoverPaths: Map<String, String>,
    selectedChapterId: String?,
    onSelectChapter: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    val initialBookId = remember(selectedChapterId, chapters) {
        selectedChapterId?.let { id -> chapters.firstOrNull { it.id == id }?.bookId }
    }
    var browsingBookId by remember { mutableStateOf(initialBookId) }
    var searchQuery by remember { mutableStateOf("") }

    val browsingBook = remember(books, browsingBookId) {
        books.firstOrNull { it.id == browsingBookId }
    }
    val q = searchQuery.trim()

    ReviseUnifiedDialog(
        title = if (browsingBook != null) browsingBook.title else "Link Book & Chapter",
        subtitle = if (browsingBook != null) {
            "Choose a chapter to save focus minutes to"
        } else {
            "Pick a book first, then choose its chapter"
        },
        icon = Icons.Default.MenuBook,
        onDismiss = onDismiss,
        dismissLabel = "Close"
    ) {
        if (browsingBook != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                TextButton(
                    onClick = {
                        browsingBookId = null
                        searchQuery = ""
                    },
                    modifier = Modifier.testTag("pomo_picker_back_to_books")
                ) {
                    Icon(
                        Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text("All Books")
                }
            }
        }

        OutlinedTextField(
            value = searchQuery,
            onValueChange = { searchQuery = it },
            placeholder = {
                Text(if (browsingBook != null) "Search chapters..." else "Search books or chapters...")
            },
            leadingIcon = {
                Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp))
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("pomo_picker_search_input")
        )
        Spacer(Modifier.height(8.dp))

        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 340.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            if (browsingBook == null) {
                // Free study option at root
                if (q.isBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (selectedChapterId == null) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectChapter(null)
                                    onDismiss()
                                }
                                .testTag("pomo_picker_free_study")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Free Study (No specific chapter)",
                                    style = MaterialTheme.typography.bodyMedium,
                                    modifier = Modifier.weight(1f)
                                )
                                if (selectedChapterId == null) {
                                    Text(
                                        "Active",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }

                val filteredBooks = books.filter { b ->
                    if (q.isBlank()) true
                    else {
                        b.title.contains(q, ignoreCase = true) ||
                            b.subject.contains(q, ignoreCase = true) ||
                            chapters.any { it.bookId == b.id && it.title.contains(q, ignoreCase = true) }
                    }
                }

                if (filteredBooks.isEmpty()) {
                    item {
                        Text(
                            if (books.isEmpty()) "No books added yet. Add a book in the Books tab first."
                            else "No matching books or chapters.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    items(filteredBooks, key = { it.id }) { book ->
                        val bookChs = chapters.filter { it.bookId == book.id }
                        val openChs = bookChs.count { it.status != ChapterStatus.MASTERED }
                        val coverFile = bookCoverPaths[book.id]?.let { File(it) }?.takeIf { it.exists() }
                        val hasSelectedHere = bookChs.any { it.id == selectedChapterId }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (hasSelectedHere) {
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f)
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
                            },
                            border = if (hasSelectedHere) {
                                BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
                            } else null,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    browsingBookId = book.id
                                    searchQuery = ""
                                }
                                .testTag("pomo_picker_book_${book.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                if (coverFile != null) {
                                    AsyncImage(
                                        model = coverFile,
                                        contentDescription = "${book.title} cover",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(width = 36.dp, height = 50.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                    )
                                } else {
                                    Box(
                                        modifier = Modifier
                                            .size(width = 36.dp, height = 50.dp)
                                            .clip(RoundedCornerShape(6.dp))
                                            .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            Icons.Default.MenuBook,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(18.dp)
                                        )
                                    }
                                }
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        book.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        listOf(book.subject.ifBlank { "General" }, "$openChs/${bookChs.size} active ch")
                                            .joinToString(" · "),
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1
                                    )
                                }
                                Icon(
                                    Icons.Default.ChevronRight,
                                    contentDescription = "Browse chapters",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else {
                val bookChapters = chapters
                    .filter { it.bookId == browsingBook.id }
                    .filter { ch ->
                        q.isBlank() || ch.title.contains(q, ignoreCase = true)
                    }
                    .sortedBy { it.orderIndex }

                if (bookChapters.isEmpty()) {
                    item {
                        Text(
                            "No chapters found in this book.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                } else {
                    items(bookChapters, key = { it.id }) { ch ->
                        val isSel = ch.id == selectedChapterId
                        val statusColor = when (ch.status) {
                            ChapterStatus.MASTERED -> StatusMastered
                            ChapterStatus.UNREAD -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> StatusDueToday
                        }
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isSel) {
                                MaterialTheme.colorScheme.primaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f)
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    onSelectChapter(ch.id)
                                    onDismiss()
                                }
                                .testTag("pomo_picker_chapter_${ch.id}")
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        ch.title,
                                        style = MaterialTheme.typography.bodyMedium,
                                        fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    val meta = buildString {
                                        append(ch.status.defaultLabel)
                                        if (ch.hasPageRange) append(" · ${ch.pageRangeLabel}")
                                        if (ch.focusSecondsSpent >= 60L) {
                                            append(" · ${ch.focusSecondsSpent / 60L}m focused")
                                        }
                                    }
                                    Text(
                                        meta,
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = statusColor
                                    )
                                }
                                if (isSel) {
                                    Text(
                                        "Linked",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

/**
 * Break Reading card inside Pomodoro screen showing novel reading options
 * (choose novel, start break timer synced to that novel, open PDF in FolioPDF, or open online link).
 */
@Composable
fun BreakNovelReadingCard(
    novels: List<NovelBook>,
    settings: AppSettings,
    selectedNovelId: String?,
    isBreakMode: Boolean,
    breakMinutes: Int,
    onSelectNovel: (String) -> Unit,
    onStartBreakWithNovel: (NovelBook, Int) -> Unit,
    onOpenNovelPdf: (NovelBook) -> Unit,
    onOpenNovelOnline: (NovelBook, String) -> Unit,
    onGoToNovels: () -> Unit
) {
    val readingCandidates = remember(novels) {
        novels.sortedWith(
            compareBy<NovelBook> {
                when (it.shelf) {
                    NovelShelf.CURRENTLY_READING -> 0
                    NovelShelf.WANT_TO_READ -> 1
                    NovelShelf.FINISHED -> 2
                }
            }.thenByDescending { it.updatedAt }
        )
    }
    val activeNovel = remember(readingCandidates, selectedNovelId) {
        readingCandidates.firstOrNull { it.id == selectedNovelId } ?: readingCandidates.firstOrNull()
    }
    val accent = if (isBreakMode) StatusMastered else MaterialTheme.colorScheme.secondary

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = if (isBreakMode) {
            StatusMastered.copy(alpha = 0.08f)
        } else {
            MaterialTheme.colorScheme.surface
        },
        border = BorderStroke(
            1.dp,
            if (isBreakMode) StatusMastered.copy(alpha = 0.55f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("pomo_break_novel_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Coffee,
                    contentDescription = null,
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = if (isBreakMode) "Break Novel Reading" else "Break Reward · Novel",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                if (readingCandidates.isNotEmpty()) {
                    TextButton(onClick = onGoToNovels) {
                        Text("Shelf", maxLines = 1)
                    }
                }
            }

            if (activeNovel == null) {
                Text(
                    "Add a novel to unwind with a quick chapter during Pomodoro breaks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                OutlinedButton(
                    onClick = onGoToNovels,
                    modifier = Modifier.testTag("pomo_add_novel_cta")
                ) {
                    Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Go to Novels")
                }
            } else {
                // Quick novel selector chips when multiple novels exist
                if (readingCandidates.size > 1) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        readingCandidates.take(8).forEach { n ->
                            val selected = n.id == activeNovel.id
                            Surface(
                                shape = RoundedCornerShape(999.dp),
                                color = if (selected) accent.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                border = BorderStroke(
                                    1.dp,
                                    if (selected) accent else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                ),
                                modifier = Modifier.clickable { onSelectNovel(n.id) }
                            ) {
                                Text(
                                    n.title,
                                    style = MaterialTheme.typography.labelSmall,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) accent else MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                                )
                            }
                        }
                    }
                }

                val novelChapters = settings.novelChapters[activeNovel.id].orEmpty()
                val doneCh = novelChapters.count { it.isDone }
                val nextCh = novelChapters.firstOrNull { !it.isDone }
                val pct = when {
                    activeNovel.shelf == NovelShelf.FINISHED -> 1f
                    novelChapters.isNotEmpty() -> (doneCh.toFloat() / novelChapters.size).coerceIn(0f, 1f)
                    activeNovel.totalPages > 0 -> (activeNovel.currentPage.toFloat() / activeNovel.totalPages).coerceIn(0f, 1f)
                    else -> 0f
                }
                val coverFile = settings.bookCoverPaths["novel_${activeNovel.id}"]
                    ?.let { File(it) }
                    ?.takeIf { it.exists() }
                val onlineUrl = settings.novelOnlineUrls[activeNovel.id]
                val hasPdf = !activeNovel.pdfUri.isNullOrBlank()
                val hasOnline = !onlineUrl.isNullOrBlank()

                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.size(width = 50.dp, height = 70.dp)
                    ) {
                        if (coverFile != null) {
                            AsyncImage(
                                model = coverFile,
                                contentDescription = "${activeNovel.title} cover",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(RoundedCornerShape(10.dp))
                            )
                        } else {
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    Icons.Default.MenuBook,
                                    contentDescription = null,
                                    tint = accent,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            activeNovel.title,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        val subtitle = when {
                            nextCh != null -> "Next: ${nextCh.title}"
                            activeNovel.author.isNotBlank() -> activeNovel.author
                            else -> activeNovel.shelf.label
                        }
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                            ) {
                                if (pct > 0f) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth(pct)
                                            .fillMaxHeight()
                                            .clip(RoundedCornerShape(3.dp))
                                            .background(StatusMastered)
                                    )
                                }
                            }
                            Text(
                                "${(pct * 100).toInt()}%",
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = StatusMastered,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                // Break reading actions: Start Break Timer, Read PDF (FolioPDF), Read Online
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = { onStartBreakWithNovel(activeNovel, breakMinutes) },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = StatusMastered,
                            contentColor = CharcoalBg
                        ),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.testTag("pomo_start_novel_break_btn")
                    ) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("${breakMinutes}m Break Read", maxLines = 1)
                    }
                    if (hasPdf) {
                        OutlinedButton(
                            onClick = { onOpenNovelPdf(activeNovel) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("pomo_novel_read_pdf_btn")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Read PDF", maxLines = 1)
                        }
                    }
                    if (hasOnline && !onlineUrl.isNullOrBlank()) {
                        OutlinedButton(
                            onClick = { onOpenNovelOnline(activeNovel, onlineUrl) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                            modifier = Modifier.testTag("pomo_novel_read_online_btn")
                        ) {
                            Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Online", maxLines = 1)
                        }
                    }
                }
            }
        }
    }
}
