package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DoneAll
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.LinkOff
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.runtime.key
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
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
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.EnergyLevel
import com.example.domain.SpacedRepetitionEngine
import com.example.export.ExportManager
import com.example.pdf.PdfManager
import com.example.ui.StudyUiState
import com.example.ui.StudyViewModel
import com.example.ui.components.AddBookFullEditorDialog
import com.example.ui.components.BookChapterMatrixTable
import com.example.ui.components.BookChapterTrackerCard
import com.example.ui.components.BookCoverPickerDialog
import com.example.ui.components.BookCoverThumbnail
import com.example.ui.components.BookProgressOverviewCard
import com.example.data.remote.OnlineBookResult
import com.example.ui.MainTab
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.EditBookDialog
import com.example.ui.components.EditChapterUnifiedDialog
import com.example.ui.components.FolderBreadcrumbBar
import com.example.ui.components.FolderColorPickerDialog
import com.example.ui.components.FolderPathUtils
import com.example.ui.components.MindMapDialog
import com.example.ui.components.MoveToFolderDialog
import com.example.ui.components.NestedFolderCard
import com.example.ui.components.OnlineBookSearchDialog
import com.example.ui.components.buildBookMindMap
import com.example.ui.components.chapterProgressPercent
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseConfirmDialog
import com.example.ui.theme.ReviseTextInputDialog
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusReading
import com.example.ui.theme.StatusStrong
import com.example.ui.theme.StatusUnread
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular

enum class BookChapterFilter(val label: String) {
    ALL("All"),
    UNREAD("Unread"),
    READING("Reading"),
    DUE_TODAY("Due Today"),
    OVERDUE("Overdue"),
    WEAK_ONLY("Weak Only"),
    MASTERED("Mastered"),
    HIGH_YIELD("High-Yield"),
    MISTAKE_TAG("Mistake Tags")
}

enum class BookSortMode(val label: String) {
    RECENT("Recent"),
    NAME("A–Z"),
    PROGRESS("Progress"),
    DEADLINE("Due Soon")
}

@Composable
fun BooksScreen(
    state: StudyUiState,
    viewModel: StudyViewModel,
    searchFocusRequester: FocusRequester,
    onOpenChapter: (Chapter) -> Unit,
    onOpenPdfForBook: (Book, Int) -> Unit,
    onOpenPdfForChapter: (Chapter) -> Unit
) {
    val context = LocalContext.current
    var activeFilter by remember { mutableStateOf(BookChapterFilter.ALL) }
    var sortMode by remember { mutableStateOf(BookSortMode.RECENT) }
    var showAddBookDialog by remember { mutableStateOf(false) }
    var showAddMenu by remember { mutableStateOf(false) }
    var showOnlineSearchDialog by remember { mutableStateOf(false) }
    var pendingOnlineBook by remember { mutableStateOf<OnlineBookResult?>(null) }
    var selectedSubjectFilter by remember { mutableStateOf<String?>(null) }
    val groupBySubjectFolders = state.settings.booksFolderViewEnabled
    val currentBookFolderPath = state.settings.lastBookFolderPath
    var createBookFolderParent by remember { mutableStateOf<String?>(null) }
    var colorPickerBookFolder by remember { mutableStateOf<String?>(null) }
    var moveBookTarget by remember { mutableStateOf<Book?>(null) }
    var editingBookTarget by remember { mutableStateOf<Book?>(null) }
    var showAddChapterDialogFor by remember { mutableStateOf<Book?>(null) }
    var bookToRelink by remember { mutableStateOf<Book?>(null) }
    var bookToDelete by remember { mutableStateOf<Book?>(null) }
    var selectedChapterIdsForBatch by remember { mutableStateOf(setOf<String>()) }
    var noteEditChapter by remember { mutableStateOf<Chapter?>(null) }
    var editChapterTarget by remember { mutableStateOf<Chapter?>(null) }
    var selectedStageFilter by remember { mutableStateOf<ChapterStatus?>(null) }
    var isMatrixView by remember { mutableStateOf(false) }
    var showBookMindMap by remember { mutableStateOf(false) }
    var coverPickerBook by remember { mutableStateOf<Book?>(null) }

    val relinkPdfLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        val target = bookToRelink
        if (uri != null && target != null) {
            PdfManager.takePersistablePermission(context, uri)
            viewModel.updateBook(target.copy(pdfUri = uri.toString()))
            viewModel.showToast("Relinked PDF to ${target.title}")
        }
        bookToRelink = null
    }

    val csvImportLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
        if (uri != null) viewModel.importCsvChapters(uri)
    }

    val availableSubjects = remember(state.books) {
        state.books.map { it.subject.trim() }.filter { it.isNotBlank() }.distinct().sorted()
    }
    val today = SpacedRepetitionEngine.todayEpochDay()
    val filteredBooks = remember(
        state.books,
        state.chapters,
        state.searchQuery,
        activeFilter,
        selectedSubjectFilter,
        sortMode,
        state.settings.bookLastAccessedAt
    ) {
        val q = state.searchQuery.trim()
        val matching = state.books.filter { book ->
            val chs = state.chapters.filter { it.bookId == book.id }
            val matchSubject = selectedSubjectFilter == null || book.subject.equals(selectedSubjectFilter, ignoreCase = true)
            val matchQuery = q.isBlank() ||
                book.title.contains(q, ignoreCase = true) ||
                book.subject.contains(q, ignoreCase = true) ||
                chs.any { it.title.contains(q, ignoreCase = true) }
            val matchFilter = when (activeFilter) {
                BookChapterFilter.ALL -> true
                BookChapterFilter.UNREAD -> chs.any { it.status == ChapterStatus.UNREAD }
                BookChapterFilter.READING -> chs.any { it.status == ChapterStatus.READING }
                BookChapterFilter.DUE_TODAY -> chs.any { it.nextRevisionAtEpochDay == today }
                BookChapterFilter.OVERDUE -> chs.any { it.nextRevisionAtEpochDay != null && it.nextRevisionAtEpochDay < today }
                BookChapterFilter.WEAK_ONLY -> chs.any { it.isWeakPinned }
                BookChapterFilter.MASTERED -> chs.any { it.status == ChapterStatus.MASTERED }
                BookChapterFilter.HIGH_YIELD -> chs.any { it.isHighYield }
                BookChapterFilter.MISTAKE_TAG -> chs.any { it.mistakeTag.isNotBlank() }
            }
            matchSubject && matchQuery && matchFilter
        }
        when (sortMode) {
            BookSortMode.RECENT -> matching.sortedByDescending { b ->
                state.settings.bookLastAccessedAt[b.id] ?: b.updatedAt
            }
            BookSortMode.NAME -> matching.sortedBy { it.title.lowercase() }
            BookSortMode.PROGRESS -> matching.sortedByDescending { b ->
                val chs = state.chapters.filter { it.bookId == b.id }
                if (chs.isEmpty()) 0 else chs.sumOf { chapterProgressPercent(it) } / chs.size
            }
            BookSortMode.DEADLINE -> matching.sortedBy { it.deadlineEpochDay ?: Long.MAX_VALUE }
        }
    }

    val selectedBook = remember(state.books, state.selectedBookId) {
        state.books.firstOrNull { it.id == state.selectedBookId }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        if (selectedBook != null) {
            BackHandler {
                selectedChapterIdsForBatch = emptySet()
                selectedStageFilter = null
                viewModel.selectBook(null)
            }
            // All chapters belonging to this book
            val allBookChapters = remember(state.chapters, selectedBook.id) {
                state.chapters.filter { it.bookId == selectedBook.id }
            }
            // Filtered chapters for display
            val bookChapters = remember(allBookChapters, activeFilter, selectedStageFilter, state.searchQuery) {
                val q = state.searchQuery.trim()
                allBookChapters.filter { ch ->
                    val matchQ = q.isBlank() || ch.title.contains(q, ignoreCase = true) || ch.notes.contains(q, ignoreCase = true)
                    val matchStage = selectedStageFilter == null || when (selectedStageFilter) {
                        ChapterStatus.READ -> ch.completedReadAt != null
                        ChapterStatus.REV_1 -> ch.rev1DoneAt != null
                        ChapterStatus.REV_2 -> ch.rev2DoneAt != null
                        ChapterStatus.REV_3 -> ch.rev3DoneAt != null
                        else -> ch.status == selectedStageFilter
                    }
                    val matchF = when (activeFilter) {
                        BookChapterFilter.ALL -> true
                        BookChapterFilter.UNREAD -> ch.status == ChapterStatus.UNREAD
                        BookChapterFilter.READING -> ch.status == ChapterStatus.READING
                        BookChapterFilter.DUE_TODAY -> ch.nextRevisionAtEpochDay == today
                        BookChapterFilter.OVERDUE -> ch.nextRevisionAtEpochDay != null && ch.nextRevisionAtEpochDay < today
                        BookChapterFilter.WEAK_ONLY -> ch.isWeakPinned
                        BookChapterFilter.MASTERED -> ch.status == ChapterStatus.MASTERED
                        BookChapterFilter.HIGH_YIELD -> ch.isHighYield
                        BookChapterFilter.MISTAKE_TAG -> ch.mistakeTag.isNotBlank()
                    }
                    matchQ && matchStage && matchF
                }
            }

            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Surface(color = MaterialTheme.colorScheme.surface, tonalElevation = 2.dp) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(onClick = {
                                selectedChapterIdsForBatch = emptySet()
                                selectedStageFilter = null
                                viewModel.selectBook(null)
                            }) {
                                Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back to Books")
                            }
                            val detailPct = if (allBookChapters.isEmpty()) 0 else {
                                allBookChapters.sumOf { chapterProgressPercent(it) } / allBookChapters.size
                            }
                            BookCoverThumbnail(
                                book = selectedBook,
                                coverPath = state.settings.bookCoverPaths[selectedBook.id],
                                progressPercent = detailPct,
                                width = 46.dp,
                                height = 64.dp,
                                showEditBadge = true,
                                onClick = { coverPickerBook = selectedBook }
                            )
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text(selectedBook.title, style = MaterialTheme.typography.titleMedium)
                                val edLabel = state.settings.bookEditions[selectedBook.id].orEmpty()
                                val volLabel = if (selectedBook.volumeNumber > 0) "Vol. ${selectedBook.volumeNumber}" else ""
                                Text(
                                    listOf(selectedBook.subject, edLabel, volLabel, selectedBook.examTier, selectedBook.paper)
                                        .filter { it.isNotBlank() }
                                        .joinToString(" · "),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                val bookNote = state.settings.bookNotes[selectedBook.id].orEmpty()
                                if (bookNote.isNotBlank()) {
                                    Text(
                                        bookNote,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1
                                    )
                                }
                            }
                            IconButton(
                                onClick = { editingBookTarget = selectedBook },
                                modifier = Modifier.testTag("edit_book_detail_btn")
                            ) {
                                Icon(Icons.Default.Edit, contentDescription = "Edit Book & Subject Tag")
                            }
                            IconButton(
                                onClick = { showBookMindMap = true },
                                modifier = Modifier.testTag("book_mind_map_btn")
                            ) {
                                Icon(Icons.Default.AccountTree, contentDescription = "Generate Book Mind Map", tint = MaterialTheme.colorScheme.primary)
                            }
                            IconButton(onClick = { viewModel.exportDetailedPdfAndShare(printableChecklist = true) }) {
                                Icon(Icons.Default.Print, contentDescription = "Export Printable Sheet")
                            }
                            IconButton(onClick = { bookToDelete = selectedBook }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Book", tint = StatusWeak)
                            }
                        }

                        // PDF Link Status + Relink / Download Offline
                        if (state.settings.enablePdfLinks) {
                            val hasLocal = !selectedBook.pdfUri.isNullOrBlank()
                            val localOk = hasLocal && PdfManager.isLocalUriAccessible(context, selectedBook.pdfUri)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(top = 6.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                if (hasLocal && !localOk) {
                                    OutlinedButton(onClick = {
                                        bookToRelink = selectedBook
                                        relinkPdfLauncher.launch(arrayOf("application/pdf"))
                                    }) {
                                        Icon(Icons.Default.LinkOff, contentDescription = null, tint = StatusWeak)
                                        Spacer(Modifier.width(6.dp))
                                        Text("PDF Moved · Relink File", color = StatusWeak)
                                    }
                                } else if (hasLocal || !selectedBook.localCachedPdfPath.isNullOrBlank()) {
                                    Button(
                                        onClick = { onOpenPdfForBook(selectedBook, selectedBook.lastReadPage.coerceAtLeast(1)) },
                                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg)
                                    ) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open PDF (p.${selectedBook.lastReadPage.coerceAtLeast(1)})")
                                    }
                                } else if (!selectedBook.pdfUrl.isNullOrBlank()) {
                                    OutlinedButton(onClick = { onOpenPdfForBook(selectedBook, 1) }) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Open Web PDF (Online)")
                                    }
                                    OutlinedButton(onClick = { viewModel.downloadWebPdfForOffline(selectedBook) }) {
                                        Icon(Icons.Default.CloudDownload, contentDescription = null)
                                        Spacer(Modifier.width(4.dp))
                                        Text("Offline")
                                    }
                                } else {
                                    OutlinedButton(onClick = {
                                        bookToRelink = selectedBook
                                        relinkPdfLauncher.launch(arrayOf("application/pdf"))
                                    }) {
                                        Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                                        Spacer(Modifier.width(6.dp))
                                        Text("Attach PDF")
                                    }
                                }
                            }
                        }

                        // Batch selection bar
                        if (selectedChapterIdsForBatch.isNotEmpty()) {
                            Spacer(Modifier.height(8.dp))
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 10.dp, vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${selectedChapterIdsForBatch.size} selected", style = MaterialTheme.typography.labelLarge)
                                    Row {
                                        TextButton(onClick = {
                                            viewModel.bulkMarkRead(selectedChapterIdsForBatch)
                                            selectedChapterIdsForBatch = emptySet()
                                        }) { Text("Mark Read") }
                                        TextButton(onClick = {
                                            viewModel.bulkToggleHighYield(selectedChapterIdsForBatch, true)
                                            selectedChapterIdsForBatch = emptySet()
                                        }) { Text("Star") }
                                        TextButton(onClick = {
                                            viewModel.bulkShiftDeadline(selectedChapterIdsForBatch, 2L)
                                            selectedChapterIdsForBatch = emptySet()
                                        }) { Text("+2d") }
                                    }
                                }
                            }
                        }
                    }
                }

                LazyColumn(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item {
                        Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                            BookProgressOverviewCard(
                                book = selectedBook,
                                chapters = allBookChapters,
                                selectedStageFilter = selectedStageFilter,
                                isMatrixView = isMatrixView,
                                onSelectStageFilter = { selectedStageFilter = it },
                                onToggleMatrixView = { isMatrixView = !isMatrixView },
                                onExtendDeadline = { viewModel.extendBookDeadline(selectedBook, 7L) }
                            )
                        }
                    }

                    if (allBookChapters.isEmpty()) {
                        item {
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp),
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Column(
                                    modifier = Modifier.padding(20.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    Text("No Chapters Added Yet", style = MaterialTheme.typography.titleMedium)
                                    Text(
                                        "Add chapters manually to track Read, Rev 1 (Day 1), Rev 2 (Day 4), Rev 3 (Day 7), Mastered, PYQs, and notes.",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Button(
                                        onClick = { showAddChapterDialogFor = selectedBook },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = CharcoalBg
                                        ),
                                        shape = RoundedCornerShape(12.dp)
                                    ) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(Modifier.width(6.dp))
                                        Text("Add First Chapter")
                                    }
                                }
                            }
                        }
                    } else if (bookChapters.isEmpty()) {
                        item {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text("No chapters match this filter.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                TextButton(onClick = {
                                    selectedStageFilter = null
                                    activeFilter = BookChapterFilter.ALL
                                }) {
                                    Text("Clear Filters")
                                }
                            }
                        }
                    } else if (isMatrixView) {
                        item {
                            BookChapterMatrixTable(
                                chapters = bookChapters,
                                onOpenDetail = { onOpenChapter(it) },
                                onToggleMilestone = { ch, ms -> viewModel.toggleChapterMilestone(ch, ms) },
                                onTogglePyq = { ch -> viewModel.updateChapter(ch.copy(pyqDone = !ch.pyqDone)) }
                            )
                        }
                    } else {
                        items(bookChapters, key = { it.id }) { ch ->
                            val isSelected = ch.id in selectedChapterIdsForBatch
                            val chNumber = allBookChapters.indexOfFirst { it.id == ch.id } + 1
                            Box(modifier = Modifier.padding(horizontal = 16.dp)) {
                                BookChapterTrackerCard(
                                    indexNumber = chNumber.coerceAtLeast(1),
                                    chapter = ch,
                                    book = selectedBook,
                                    settings = state.settings,
                                    isSelectedForBatch = isSelected,
                                    onToggleBatchSelect = { checked ->
                                        selectedChapterIdsForBatch = if (checked) {
                                            selectedChapterIdsForBatch + ch.id
                                        } else {
                                            selectedChapterIdsForBatch - ch.id
                                        }
                                    },
                                    onOpenDetail = { onOpenChapter(ch) },
                                    onEditChapter = { editChapterTarget = ch },
                                    onToggleMilestone = { ms -> viewModel.toggleChapterMilestone(ch, ms) },
                                    onTogglePyqDone = { viewModel.updateChapter(ch.copy(pyqDone = !ch.pyqDone)) },
                                    onEditNote = { noteEditChapter = ch },
                                    onToggleHighYield = { viewModel.updateChapter(ch.copy(isHighYield = !ch.isHighYield)) },
                                    onOpenPdf = { onOpenPdfForChapter(ch) }
                                )
                            }
                        }
                    }
                    item { Spacer(Modifier.height(72.dp)) }
                }
            }

            FloatingActionButton(
                onClick = { showAddChapterDialogFor = selectedBook },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = CharcoalBg,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
                    .testTag("add_chapter_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Chapter")
            }

            if (showBookMindMap) {
                val mindMapRoot = remember(selectedBook, allBookChapters) {
                    buildBookMindMap(selectedBook, allBookChapters)
                }
                MindMapDialog(
                    title = "${selectedBook.title} · Mind Map",
                    rootNode = mindMapRoot,
                    onSelectChapter = { ch -> onOpenChapter(ch) },
                    onUpdateChapter = { updated -> viewModel.updateChapter(updated) },
                    onDismiss = { showBookMindMap = false }
                )
            }
        } else {
            // Books Shelf / Subject Folders / Multi-Column Tablet Grid
            Column(modifier = Modifier.fillMaxSize()) {
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    // Compact sleek 48.dp single-line search bar
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                Icons.Default.Search,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Box(modifier = Modifier.weight(1f)) {
                                if (state.searchQuery.isEmpty()) {
                                    Text(
                                        "Search books, subjects, chapters...",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                BasicTextField(
                                    value = state.searchQuery,
                                    onValueChange = { viewModel.updateSearchQuery(it) },
                                    singleLine = true,
                                    textStyle = MaterialTheme.typography.bodyMedium.copy(
                                        color = MaterialTheme.colorScheme.onSurface
                                    ),
                                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .focusRequester(searchFocusRequester)
                                        .testTag("books_search_input")
                                )
                            }
                            if (state.searchQuery.isNotEmpty()) {
                                IconButton(onClick = { viewModel.updateSearchQuery("") }) {
                                    Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BookChapterFilter.entries.forEach { f ->
                            FilterChip(
                                selected = activeFilter == f,
                                onClick = { activeFilter = f },
                                label = { Text(f.label, maxLines = 1) }
                            )
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = groupBySubjectFolders,
                            onClick = { viewModel.updateSettings { it.copy(booksFolderViewEnabled = !it.booksFolderViewEnabled) } },
                            leadingIcon = {
                                Icon(
                                    if (groupBySubjectFolders) Icons.Default.FolderOpen else Icons.Default.Folder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Folders", maxLines = 1) },
                            modifier = Modifier.testTag("books_folders_toggle")
                        )
                        if (availableSubjects.isNotEmpty()) {
                            FilterChip(
                                selected = selectedSubjectFilter == null,
                                onClick = { selectedSubjectFilter = null },
                                label = { Text("All Subjects", maxLines = 1) }
                            )
                            availableSubjects.forEach { subj ->
                                FilterChip(
                                    selected = selectedSubjectFilter.equals(subj, ignoreCase = true),
                                    onClick = {
                                        selectedSubjectFilter = if (selectedSubjectFilter.equals(subj, ignoreCase = true)) null else subj
                                    },
                                    label = { Text(subj, maxLines = 1) }
                                )
                            }
                        }
                    }
                    Spacer(Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        BookSortMode.entries.forEach { mode ->
                            FilterChip(
                                selected = sortMode == mode,
                                onClick = { sortMode = mode },
                                leadingIcon = when (mode) {
                                    BookSortMode.RECENT -> { { Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(15.dp)) } }
                                    BookSortMode.NAME -> { { Icon(Icons.Default.SortByAlpha, contentDescription = null, modifier = Modifier.size(15.dp)) } }
                                    else -> null
                                },
                                label = { Text(mode.label, maxLines = 1) },
                                modifier = Modifier.testTag("books_sort_${mode.name.lowercase()}")
                            )
                        }
                        OutlinedButton(
                            onClick = { csvImportLauncher.launch(arrayOf("text/csv", "text/comma-separated-values", "*/*")) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Import CSV", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.exportDetailedCsvAndShare() },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("Export CSV", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.exportDetailedPdfAndShare(printableChecklist = false) },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text("PDF", maxLines = 1)
                        }
                    }
                }

                if (groupBySubjectFolders) {
                    if (currentBookFolderPath.isNotBlank()) {
                        BackHandler {
                            val up = FolderPathUtils.parentOf(currentBookFolderPath)
                            viewModel.updateSettings { it.copy(lastBookFolderPath = up) }
                        }
                    }
                    fun effectiveFolder(book: Book): String {
                        val custom = state.settings.bookFolderPaths[book.id]
                        return FolderPathUtils.normalize(custom?.takeIf { it.isNotBlank() } ?: book.subject.ifBlank { "General" })
                    }
                    val allBookFolders = remember(filteredBooks, state.settings.bookFolderPaths, state.settings.customBookFolders) {
                        FolderPathUtils.allFolderPaths(
                            itemPaths = filteredBooks.map { effectiveFolder(it) },
                            customFolders = state.settings.customBookFolders
                        )
                    }
                    val childFolders = remember(allBookFolders, currentBookFolderPath) {
                        FolderPathUtils.directChildFolders(allBookFolders, currentBookFolderPath)
                    }
                    val directBooks = remember(filteredBooks, currentBookFolderPath, state.settings.bookFolderPaths) {
                        filteredBooks.filter { effectiveFolder(it).equals(currentBookFolderPath, ignoreCase = true) }
                    }

                    FolderBreadcrumbBar(
                        currentPath = currentBookFolderPath,
                        rootLabel = "All Folders",
                        onNavigateTo = { path -> viewModel.updateSettings { it.copy(lastBookFolderPath = path) } },
                        onCreateFolderHere = { createBookFolderParent = currentBookFolderPath }
                    )

                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 88.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (childFolders.isEmpty() && directBooks.isEmpty()) {
                            item {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(
                                        modifier = Modifier.padding(16.dp),
                                        verticalArrangement = Arrangement.spacedBy(6.dp)
                                    ) {
                                        Text(
                                            if (currentBookFolderPath.isBlank()) "No Folders Yet" else "This Folder is Empty",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        Text(
                                            "Tap the + folder icon above to create a folder or sub-folder, or tap the Move icon on any book to file it here.",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                        items(childFolders, key = { "bf_$it" }) { folderPath ->
                            val descendantBooks = filteredBooks.filter {
                                FolderPathUtils.isSameOrDescendant(effectiveFolder(it), folderPath)
                            }
                            val subCount = FolderPathUtils.directChildFolders(allBookFolders, folderPath).size
                            val fChapters = state.chapters.filter { ch -> descendantBooks.any { it.id == ch.bookId } }
                            val fPct = if (fChapters.isEmpty()) 0 else fChapters.sumOf { chapterProgressPercent(it) } / fChapters.size
                            val isCustom = state.settings.customBookFolders.any { it.equals(folderPath, ignoreCase = true) }
                            val folderColorKey = state.settings.folderColors["book:${folderPath.lowercase()}"]
                            NestedFolderCard(
                                folderPath = folderPath,
                                itemCount = descendantBooks.size,
                                itemSingular = "book",
                                subFolderCount = subCount,
                                progressPercent = fPct,
                                colorKey = folderColorKey,
                                onOpen = { viewModel.updateSettings { it.copy(lastBookFolderPath = folderPath) } },
                                onCreateSubFolder = { createBookFolderParent = folderPath },
                                onPickColor = { colorPickerBookFolder = folderPath },
                                onDeleteFolder = if (isCustom) { { viewModel.deleteCustomBookFolder(folderPath) } } else null
                            )
                        }
                        items(directBooks, key = { "fb_${it.id}" }) { book ->
                            val chs = state.chapters.filter { it.bookId == book.id }
                            val pace = remember(book, chs) { SpacedRepetitionEngine.estimateBookPace(book, chs, today) }
                            val done = chs.count { it.status != ChapterStatus.UNREAD && it.status != ChapterStatus.READING }
                            val totalPages = chs.sumOf { it.pageCount }
                            val readPages = chs.filter { it.completedReadAt != null || it.status == ChapterStatus.MASTERED }.sumOf { it.pageCount }
                            val overallPct = if (chs.isEmpty()) 0 else chs.sumOf { chapterProgressPercent(it) } / chs.size
                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectBook(book.id) },
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BookCoverThumbnail(
                                        book = book,
                                        coverPath = state.settings.bookCoverPaths[book.id],
                                        progressPercent = overallPct,
                                        width = 56.dp,
                                        height = 80.dp,
                                        showEditBadge = true,
                                        onClick = { coverPickerBook = book }
                                    )
                                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Text(book.title, style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                                            IconButton(onClick = { moveBookTarget = book }) {
                                                Icon(Icons.Default.DriveFileMove, contentDescription = "Move to folder", modifier = Modifier.size(18.dp), tint = MaterialTheme.colorScheme.primary)
                                            }
                                            IconButton(onClick = { editingBookTarget = book }) {
                                                Icon(Icons.Default.Edit, contentDescription = "Edit book", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        LinearProgressIndicator(
                                            progress = { (overallPct / 100f).coerceIn(0f, 1f) },
                                            modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                                        )
                                        Text(
                                            "$overallPct% · $done/${chs.size} ch · $readPages/${if (book.totalPages > 0) book.totalPages else totalPages} pgs · ${pace.statusBadge}",
                                            style = MaterialTheme.typography.labelSmall.tabular(),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                } else {
                BoxWithConstraints(modifier = Modifier.weight(1f)) {
                    val columns = when {
                        maxWidth >= 900.dp -> 3
                        maxWidth >= 600.dp -> 2
                        else -> 1
                    }
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(columns),
                        contentPadding = PaddingValues(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        items(filteredBooks, key = { it.id }) { book ->
                            val chs = state.chapters.filter { it.bookId == book.id }
                            val pace = remember(book, chs) { SpacedRepetitionEngine.estimateBookPace(book, chs, today) }
                            val done = chs.count { it.status != ChapterStatus.UNREAD && it.status != ChapterStatus.READING }
                            val totalCh = chs.size.coerceAtLeast(1)
                            val masteredCount = chs.count { it.status == ChapterStatus.MASTERED }
                            val revisingCount = chs.count { it.completedReadAt != null && it.status != ChapterStatus.MASTERED }
                            val readingCount = chs.count { it.status == ChapterStatus.READING }
                            val totalPages = chs.sumOf { it.pageCount }
                            val readPages = chs.filter { it.completedReadAt != null || it.status == ChapterStatus.MASTERED }.sumOf { it.pageCount }
                            val overallPct = if (chs.isEmpty()) 0 else chs.sumOf { chapterProgressPercent(it) } / chs.size

                            Surface(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { viewModel.selectBook(book.id) }
                                    .testTag("book_card_${book.id}"),
                                shape = RoundedCornerShape(18.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                            ) {
                                Row(
                                    modifier = Modifier.padding(14.dp),
                                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    // Interactive Book Cover Thumbnail (tap to preview or pick custom photo!)
                                    BookCoverThumbnail(
                                        book = book,
                                        coverPath = state.settings.bookCoverPaths[book.id],
                                        progressPercent = overallPct,
                                        width = 76.dp,
                                        height = 108.dp,
                                        showEditBadge = true,
                                        onClick = { coverPickerBook = book }
                                    )

                                    Column(modifier = Modifier.weight(1f)) {
                                        Row(verticalAlignment = Alignment.Top) {
                                            Column(modifier = Modifier.weight(1f)) {
                                                if (book.seriesName.isNotBlank()) {
                                                    Text(
                                                        "${book.seriesName} · Vol. ${book.volumeNumber.coerceAtLeast(1)}",
                                                        style = MaterialTheme.typography.labelSmall,
                                                        color = MaterialTheme.colorScheme.primary
                                                    )
                                                }
                                                Text(book.title, style = MaterialTheme.typography.titleMedium)
                                                val edText = state.settings.bookEditions[book.id].orEmpty()
                                                Text(
                                                    listOf(book.subject, edText, book.examTier)
                                                        .filter { it.isNotBlank() }
                                                        .joinToString(" · "),
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                            IconButton(onClick = { moveBookTarget = book }) {
                                                Icon(
                                                    Icons.Default.DriveFileMove,
                                                    contentDescription = "Move book to folder or sub-folder",
                                                    tint = MaterialTheme.colorScheme.primary,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            IconButton(onClick = { editingBookTarget = book }) {
                                                Icon(
                                                    Icons.Default.Edit,
                                                    contentDescription = "Edit book and tag subject",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                            Surface(
                                                shape = RoundedCornerShape(10.dp),
                                                color = (if (pace.isBehind) StatusWeak else StatusMastered).copy(alpha = 0.16f)
                                            ) {
                                                Text(
                                                    text = pace.statusBadge,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = if (pace.isBehind) StatusWeak else StatusMastered,
                                                    maxLines = 1,
                                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                                )
                                            }
                                        }

                                        Spacer(Modifier.height(10.dp))
                                        // Segmented Book Progress Bar (Mastered / Revising / Reading / Unread)
                                        val mFrac = masteredCount.toFloat() / totalCh
                                        val revFrac = revisingCount.toFloat() / totalCh
                                        val rdFrac = readingCount.toFloat() / totalCh
                                        val unFrac = (1f - mFrac - revFrac - rdFrac).coerceAtLeast(0f)
                                        val unreadCount = (chs.size - masteredCount - revisingCount - readingCount).coerceAtLeast(0)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(10.dp)
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(StatusUnread.copy(alpha = 0.22f))
                                        ) {
                                            if (mFrac > 0f) Box(Modifier.weight(mFrac).height(10.dp).background(StatusMastered))
                                            if (revFrac > 0f) Box(Modifier.weight(revFrac).height(10.dp).background(StatusStrong))
                                            if (rdFrac > 0f) Box(Modifier.weight(rdFrac).height(10.dp).background(StatusReading))
                                            if (unFrac > 0f) Box(Modifier.weight(unFrac).height(10.dp).background(StatusUnread.copy(alpha = 0.22f)))
                                        }
                                        Spacer(Modifier.height(5.dp))
                                        // Compact legend dots showing exact progress breakdown
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                            verticalAlignment = Alignment.CenterVertically
                                        ) {
                                            Text(
                                                "$overallPct%",
                                                style = MaterialTheme.typography.labelMedium.tabular(),
                                                color = if (overallPct >= 100) StatusMastered else MaterialTheme.colorScheme.primary
                                            )
                                            Text(
                                                "● $masteredCount M",
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = StatusMastered
                                            )
                                            Text(
                                                "● $revisingCount Rev",
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = StatusStrong
                                            )
                                            Text(
                                                "● $readingCount Rd",
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = StatusReading
                                            )
                                            Text(
                                                "● $unreadCount Left",
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = StatusUnread
                                            )
                                        }
                                        Spacer(Modifier.height(4.dp))
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Text(
                                                "$done/${chs.size} ch · $readPages/${if (book.totalPages > 0) book.totalPages else totalPages} pgs",
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                            if (book.deadlineEpochDay != null) {
                                                Text(
                                                    "%.1f ch/d".format(pace.chaptersPerDayNeeded),
                                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                            }
                                        }
                                        val startDay = book.startDateEpochDay
                                        val endDay = book.deadlineEpochDay
                                        if (startDay != null || endDay != null) {
                                            Text(
                                                text = listOfNotNull(
                                                    startDay?.let { "Start ${SpacedRepetitionEngine.formatEpochDayShort(it)}" },
                                                    endDay?.let { "Target ${SpacedRepetitionEngine.formatEpochDayShort(it)}" }
                                                ).joinToString(" → "),
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.padding(top = 2.dp)
                                            )
                                        }
                                        val bNote = state.settings.bookNotes[book.id].orEmpty()
                                        if (bNote.isNotBlank()) {
                                            Text(
                                                text = bNote,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                modifier = Modifier.padding(top = 2.dp)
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

            Box(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(16.dp)
            ) {
                DropdownMenu(
                    expanded = showAddMenu,
                    onDismissRequest = { showAddMenu = false }
                ) {
                    DropdownMenuItem(
                        text = { Text("Add Book Manually") },
                        leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                        onClick = {
                            showAddMenu = false
                            pendingOnlineBook = null
                            showAddBookDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Search Book Online (Auto-Fill)") },
                        leadingIcon = { Icon(Icons.Default.CloudDownload, contentDescription = null) },
                        onClick = {
                            showAddMenu = false
                            showOnlineSearchDialog = true
                        }
                    )
                    DropdownMenuItem(
                        text = { Text("Scan ToC / Book Cover") },
                        leadingIcon = { Icon(Icons.Default.DocumentScanner, contentDescription = null) },
                        onClick = {
                            showAddMenu = false
                            viewModel.selectTab(MainTab.SCAN)
                        }
                    )
                }
                FloatingActionButton(
                    onClick = { showAddMenu = true },
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = CharcoalBg,
                    modifier = Modifier.testTag("add_book_fab")
                ) {
                    Icon(Icons.Default.Add, contentDescription = "Add or Scan Book")
                }
            }
        }
    }

    if (showOnlineSearchDialog) {
        OnlineBookSearchDialog(
            onSelectBook = { picked ->
                pendingOnlineBook = picked
                showAddBookDialog = true
            },
            onDismiss = { showOnlineSearchDialog = false }
        )
    }

    if (showAddBookDialog) {
        key(pendingOnlineBook?.id ?: "manual") {
            AddBookFullEditorDialog(
                initialOnlineBook = pendingOnlineBook,
                onSave = { payload ->
                    viewModel.addManualBookWithChapters(payload)
                    pendingOnlineBook = null
                },
                onDismiss = {
                    showAddBookDialog = false
                    pendingOnlineBook = null
                }
            )
        }
    }

    editingBookTarget?.let { target ->
        EditBookDialog(
            book = target,
            currentEdition = state.settings.bookEditions[target.id].orEmpty(),
            currentNotes = state.settings.bookNotes[target.id].orEmpty(),
            onSave = { updatedBook, edition, notes ->
                viewModel.updateBookFull(updatedBook, edition, notes)
            },
            onDismiss = { editingBookTarget = null }
        )
    }

    showAddChapterDialogFor?.let { book ->
        AddChapterUnifiedDialog(
            bookTitle = book.title,
            onSave = { title, start, end, highYield, energy ->
                viewModel.addSingleChapter(book.id, title, start, end, highYield, energy)
            },
            onImportOnlineChapters = { onlineResult ->
                val toc = if (onlineResult.tocChapters.isNotEmpty()) {
                    onlineResult.tocChapters
                } else {
                    onlineResult.tableOfContents.map { com.example.data.remote.OnlineTocChapter(title = it) }
                }
                if (toc.isNotEmpty()) {
                    viewModel.addBulkChaptersToBook(book.id, toc)
                } else {
                    viewModel.showToast("No published chapters found online — add manually below.")
                }
            },
            onDismiss = { showAddChapterDialogFor = null }
        )
    }

    bookToDelete?.let { book ->
        ReviseConfirmDialog(
            title = "Move Book to Recycle Bin?",
            message = "‘${book.title}’ and its chapters will be kept in the 30-day Recycle Bin so you can restore anytime.",
            confirmLabel = "Delete",
            destructive = true,
            onConfirm = { viewModel.deleteBookWithUndo(book) },
            onDismiss = { bookToDelete = null }
        )
    }

    noteEditChapter?.let { ch ->
        ReviseTextInputDialog(
            title = "Chapter Notes",
            subtitle = ch.title,
            initialValue = ch.notes,
            label = "Notes",
            confirmLabel = "Save",
            onConfirm = { viewModel.updateChapter(ch.copy(notes = it)) },
            onDismiss = { noteEditChapter = null }
        )
    }

    editChapterTarget?.let { ch ->
        EditChapterUnifiedDialog(
            chapter = ch,
            onSave = { updated -> viewModel.updateChapter(updated) },
            onDismiss = { editChapterTarget = null }
        )
    }

    coverPickerBook?.let { book ->
        val bookChs = state.chapters.filter { it.bookId == book.id }
        val pct = if (bookChs.isEmpty()) 0 else bookChs.sumOf { chapterProgressPercent(it) } / bookChs.size
        BookCoverPickerDialog(
            book = book,
            currentCoverPath = state.settings.bookCoverPaths[book.id],
            progressPercent = pct,
            chapterCount = bookChs.size,
            onPickImageUri = { uri -> viewModel.setBookCoverImage(book.id, uri) },
            onRemoveCover = { viewModel.removeBookCoverImage(book.id) },
            onOpenBook = if (selectedBook?.id != book.id) { { viewModel.selectBook(book.id) } } else null,
            onDismiss = { coverPickerBook = null }
        )
    }

    createBookFolderParent?.let { parent ->
        CreateFolderDialog(
            parentPath = parent,
            existingLabel = "Book Folder",
            onCreate = { fullPath -> viewModel.addCustomBookFolder(fullPath) },
            onDismiss = { createBookFolderParent = null }
        )
    }

    colorPickerBookFolder?.let { path ->
        FolderColorPickerDialog(
            folderPath = path,
            currentColorKey = state.settings.folderColors["book:${path.lowercase()}"],
            onSelectColor = { key -> viewModel.setFolderColor("book", path, key) },
            onDismiss = { colorPickerBookFolder = null }
        )
    }

    moveBookTarget?.let { target ->
        val allFolders = remember(state.books, state.settings.bookFolderPaths, state.settings.customBookFolders) {
            FolderPathUtils.allFolderPaths(
                itemPaths = state.books.map {
                    state.settings.bookFolderPaths[it.id]?.takeIf { p -> p.isNotBlank() } ?: it.subject.ifBlank { "General" }
                },
                customFolders = state.settings.customBookFolders
            )
        }
        MoveToFolderDialog(
            itemTitle = target.title,
            currentFolderPath = state.settings.bookFolderPaths[target.id].orEmpty(),
            allFolders = allFolders,
            onMoveTo = { newPath -> viewModel.setBookFolderPath(target.id, newPath) },
            onDismiss = { moveBookTarget = null }
        )
    }
}

@Composable
private fun AddChapterUnifiedDialog(
    bookTitle: String,
    onSave: (title: String, startPage: Int, endPage: Int, highYield: Boolean, energy: EnergyLevel) -> Unit,
    onImportOnlineChapters: (OnlineBookResult) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var startPage by remember { mutableStateOf("") }
    var endPage by remember { mutableStateOf("") }
    var highYield by remember { mutableStateOf(false) }
    var energy by remember { mutableStateOf(EnergyLevel.MEDIUM) }
    var showOnlineFetch by remember { mutableStateOf(false) }

    ReviseUnifiedDialog(
        title = "Add Chapter",
        subtitle = "$bookTitle · Works offline manually or fetch online",
        onDismiss = onDismiss,
        confirmLabel = "Add",
        confirmEnabled = title.isNotBlank(),
        onConfirm = {
            val s = startPage.toIntOrNull() ?: 0
            val e = endPage.toIntOrNull() ?: s
            onSave(title.trim(), s, e, highYield, energy)
            onDismiss()
        }
    ) {
        OutlinedButton(
            onClick = { showOnlineFetch = true },
            modifier = Modifier
                .fillMaxWidth()
                .testTag("book_fetch_chapters_online_btn")
        ) {
            Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text("Auto-Add Chapters Online (Optional)", maxLines = 1)
        }
        Spacer(Modifier.height(10.dp))
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Chapter Title * (Offline Manual)") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_chapter_title")
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = startPage,
                onValueChange = { startPage = it.filter(Char::isDigit) },
                label = { Text("Start Pg (Optional)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            OutlinedTextField(
                value = endPage,
                onValueChange = { endPage = it.filter(Char::isDigit) },
                label = { Text("End Pg (Optional)") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("80/20 High-Yield Star Chapter", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Switch(checked = highYield, onCheckedChange = { highYield = it })
        }
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            EnergyLevel.entries.forEach { lvl ->
                FilterChip(selected = energy == lvl, onClick = { energy = lvl }, label = { Text(lvl.label) })
            }
        }
    }

    if (showOnlineFetch) {
        OnlineBookSearchDialog(
            initialQuery = bookTitle,
            dialogTitle = "Import Chapters Online",
            dialogSubtitle = "Pulls published chapter names & page ranges into this book",
            onSelectBook = { picked ->
                onImportOnlineChapters(picked)
                onDismiss()
            },
            onDismiss = { showOnlineFetch = false }
        )
    }
}
