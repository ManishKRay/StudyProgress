package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.OpenInBrowser
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Replay
import androidx.compose.material.icons.filled.Schedule
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.SortByAlpha
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.model.NovelBook
import com.example.data.model.NovelShelf
import com.example.data.remote.OnlineBookResult
import com.example.pdf.PdfManager
import com.example.ui.StudyUiState
import com.example.ui.StudyViewModel
import com.example.ui.components.CreateFolderDialog
import com.example.ui.components.FolderBreadcrumbBar
import com.example.ui.components.FolderColorPickerDialog
import com.example.ui.components.FolderPathUtils
import com.example.ui.components.MoveToFolderDialog
import com.example.ui.components.NestedFolderCard
import com.example.ui.components.NovelChaptersDialog
import com.example.ui.components.NovelEditorDialog
import com.example.ui.components.OnlineBookSearchDialog
import com.example.ui.components.novelShortShelfLabel
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseTextInputDialog
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File

enum class NovelSortMode(val label: String) {
    RECENT("Recent"),
    NAME("A–Z"),
    PROGRESS("Progress"),
    RATING("Top Rated")
}

@Composable
fun NovelsScreen(
    state: StudyUiState,
    viewModel: StudyViewModel,
    onOpenNovelPdf: (NovelBook) -> Unit
) {
    val context = LocalContext.current
    val moshi = remember { Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build() }
    val quotesAdapter = remember {
        moshi.adapter<List<String>>(Types.newParameterizedType(List::class.java, String::class.java))
    }

    var selectedShelf by remember { mutableStateOf<NovelShelf?>(null) }
    var sortMode by remember { mutableStateOf(NovelSortMode.RECENT) }
    var searchQuery by remember { mutableStateOf("") }
    var showAddMenu by remember { mutableStateOf(false) }
    var showAddNovelDialog by remember { mutableStateOf(false) }
    var showOnlineNovelSearch by remember { mutableStateOf(false) }
    var pendingOnlineNovel by remember { mutableStateOf<OnlineBookResult?>(null) }
    var editingNovel by remember { mutableStateOf<NovelBook?>(null) }
    var chaptersDialogNovel by remember { mutableStateOf<NovelBook?>(null) }
    var quoteTargetNovel by remember { mutableStateOf<NovelBook?>(null) }
    var updatePageNovel by remember { mutableStateOf<NovelBook?>(null) }
    var coverTargetNovelId by remember { mutableStateOf<String?>(null) }
    val groupByFolders = state.settings.novelsFolderViewEnabled
    val currentNovelFolderPath = state.settings.lastNovelFolderPath
    var createNovelFolderParent by remember { mutableStateOf<String?>(null) }
    var colorPickerNovelFolder by remember { mutableStateOf<String?>(null) }
    var moveNovelTarget by remember { mutableStateOf<NovelBook?>(null) }

    BackHandler(enabled = groupByFolders && currentNovelFolderPath.isNotBlank()) {
        val up = FolderPathUtils.parentOf(currentNovelFolderPath)
        viewModel.updateSettings { it.copy(lastNovelFolderPath = up) }
    }

    val quickCoverPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        val id = coverTargetNovelId
        if (uri != null && id != null) {
            viewModel.setNovelCoverImage(id, uri)
        }
        coverTargetNovelId = null
    }

    fun novelProgressFraction(novel: NovelBook): Float {
        val chs = state.settings.novelChapters[novel.id].orEmpty()
        val doneCh = chs.count { it.isDone }
        return when {
            novel.shelf == NovelShelf.FINISHED -> 1f
            chs.isNotEmpty() -> (doneCh.toFloat() / chs.size).coerceIn(0f, 1f)
            novel.totalPages > 0 -> (novel.currentPage.toFloat() / novel.totalPages).coerceIn(0f, 1f)
            else -> 0f
        }
    }

    val filtered = remember(
        state.novels,
        selectedShelf,
        searchQuery,
        sortMode,
        state.settings.novelLastAccessedAt,
        state.settings.novelChapters
    ) {
        val q = searchQuery.trim()
        val matched = state.novels.filter { novel ->
            val matchShelf = selectedShelf == null || novel.shelf == selectedShelf
            val matchQ = q.isBlank() ||
                novel.title.contains(q, ignoreCase = true) ||
                novel.author.contains(q, ignoreCase = true)
            matchShelf && matchQ
        }
        when (sortMode) {
            NovelSortMode.RECENT -> matched.sortedByDescending { n ->
                state.settings.novelLastAccessedAt[n.id] ?: n.updatedAt
            }
            NovelSortMode.NAME -> matched.sortedBy { it.title.lowercase() }
            NovelSortMode.PROGRESS -> matched.sortedByDescending { novelProgressFraction(it) }
            NovelSortMode.RATING -> matched.sortedByDescending { it.rating }
        }
    }

    val allNovelFolders = remember(state.novels, state.settings.novelFolderPaths, state.settings.customNovelFolders) {
        FolderPathUtils.allFolderPaths(
            itemPaths = state.novels.mapNotNull { state.settings.novelFolderPaths[it.id] },
            customFolders = state.settings.customNovelFolders
        )
    }
    val childNovelFolders = remember(allNovelFolders, currentNovelFolderPath) {
        FolderPathUtils.directChildFolders(allNovelFolders, currentNovelFolderPath)
    }
    val directFolderNovels = remember(filtered, currentNovelFolderPath, state.settings.novelFolderPaths) {
        val cur = FolderPathUtils.normalize(currentNovelFolderPath)
        filtered.filter { n ->
            val path = FolderPathUtils.normalize(state.settings.novelFolderPaths[n.id])
            path.equals(cur, ignoreCase = true)
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Novels & Leisure Shelf", style = MaterialTheme.typography.titleLarge)
                        Text(
                            "Cover, chapters, pages & online/offline reading.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    OutlinedButton(
                        onClick = { showOnlineNovelSearch = true },
                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                        modifier = Modifier.testTag("novel_search_online_btn")
                    ) {
                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Online", maxLines = 1)
                    }
                }
            }

            // Compact Search Bar
            item {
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
                            if (searchQuery.isEmpty()) {
                                Text(
                                    "Search your novels or authors...",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            BasicTextField(
                                value = searchQuery,
                                onValueChange = { searchQuery = it },
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyMedium.copy(
                                    color = MaterialTheme.colorScheme.onSurface
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("novels_search_input")
                            )
                        }
                        if (searchQuery.isNotEmpty()) {
                            IconButton(onClick = { searchQuery = "" }) {
                                Icon(Icons.Default.Close, contentDescription = "Clear search", modifier = Modifier.size(18.dp))
                            }
                        }
                    }
                }
            }

            if (state.breakSecondsRemaining > 0) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(Icons.Default.Coffee, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                            Spacer(Modifier.width(10.dp))
                            Column(modifier = Modifier.weight(1f)) {
                                Text("Refresh Break Active", style = MaterialTheme.typography.titleSmall)
                                Text(
                                    "%02d:%02d remaining".format(
                                        state.breakSecondsRemaining / 60,
                                        state.breakSecondsRemaining % 60
                                    ),
                                    style = MaterialTheme.typography.bodySmall.tabular()
                                )
                            }
                            TextButton(onClick = { viewModel.stopBreakMode() }) {
                                Text("Back to Study")
                            }
                        }
                    }
                }
            }

            // Shelf Filter Tabs + Sort Arrangement Row
            item {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FilterChip(
                            selected = selectedShelf == null,
                            onClick = { selectedShelf = null },
                            label = { Text("All (${state.novels.size})", maxLines = 1) },
                            modifier = Modifier.testTag("novel_tab_all")
                        )
                        NovelShelf.entries.forEach { shelf ->
                            val count = state.novels.count { it.shelf == shelf }
                            FilterChip(
                                selected = selectedShelf == shelf,
                                onClick = { selectedShelf = shelf },
                                label = { Text("${novelShortShelfLabel(shelf)} ($count)", maxLines = 1) },
                                modifier = Modifier.testTag("novel_tab_${shelf.name.lowercase()}")
                            )
                        }
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        NovelSortMode.entries.forEach { mode ->
                            FilterChip(
                                selected = sortMode == mode,
                                onClick = { sortMode = mode },
                                leadingIcon = when (mode) {
                                    NovelSortMode.RECENT -> { { Icon(Icons.Default.Schedule, contentDescription = null, modifier = Modifier.size(15.dp)) } }
                                    NovelSortMode.NAME -> { { Icon(Icons.Default.SortByAlpha, contentDescription = null, modifier = Modifier.size(15.dp)) } }
                                    else -> null
                                },
                                label = { Text(mode.label, maxLines = 1) },
                                modifier = Modifier.testTag("novels_sort_${mode.name.lowercase()}")
                            )
                        }
                        FilterChip(
                            selected = groupByFolders,
                            onClick = { viewModel.updateSettings { it.copy(novelsFolderViewEnabled = !it.novelsFolderViewEnabled) } },
                            leadingIcon = {
                                Icon(
                                    if (groupByFolders) Icons.Default.FolderOpen else Icons.Default.Folder,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = { Text("Folders", maxLines = 1) },
                            modifier = Modifier.testTag("novels_folders_toggle")
                        )
                    }
                }
            }

            if (groupByFolders) {
                item {
                    FolderBreadcrumbBar(
                        currentPath = currentNovelFolderPath,
                        rootLabel = "All Folders",
                        onNavigateTo = { path -> viewModel.updateSettings { it.copy(lastNovelFolderPath = path) } },
                        onCreateFolderHere = { createNovelFolderParent = currentNovelFolderPath }
                    )
                }
                if (childNovelFolders.isNotEmpty()) {
                    items(childNovelFolders, key = { "novel_folder_$it" }) { folderPath ->
                        val descendantNovels = filtered.filter { n ->
                            val path = FolderPathUtils.normalize(state.settings.novelFolderPaths[n.id])
                            FolderPathUtils.isSameOrDescendant(path, folderPath)
                        }
                        val subCount = FolderPathUtils.directChildFolders(allNovelFolders, folderPath).size
                        val avgPct = if (descendantNovels.isEmpty()) null else {
                            (descendantNovels.map { novelProgressFraction(it) * 100f }.average()).toInt().coerceIn(0, 100)
                        }
                        val isCustom = state.settings.customNovelFolders.any { it.equals(folderPath, ignoreCase = true) }
                        val folderColorKey = state.settings.folderColors["novel:${folderPath.lowercase()}"]
                        NestedFolderCard(
                            folderPath = folderPath,
                            itemCount = descendantNovels.size,
                            itemSingular = "novel",
                            subFolderCount = subCount,
                            progressPercent = avgPct,
                            colorKey = folderColorKey,
                            onOpen = { viewModel.updateSettings { it.copy(lastNovelFolderPath = folderPath) } },
                            onCreateSubFolder = { createNovelFolderParent = folderPath },
                            onPickColor = { colorPickerNovelFolder = folderPath },
                            onDeleteFolder = if (isCustom) {
                                {
                                    viewModel.deleteCustomNovelFolder(folderPath)
                                    if (FolderPathUtils.isSameOrDescendant(currentNovelFolderPath, folderPath)) {
                                        val up = FolderPathUtils.parentOf(folderPath)
                                        viewModel.updateSettings { it.copy(lastNovelFolderPath = up) }
                                    }
                                }
                            } else null
                        )
                    }
                }
                if (childNovelFolders.isEmpty() && directFolderNovels.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = if (currentNovelFolderPath.isBlank()) "No Folders or Novels Here" else "This Folder is Empty",
                                    style = MaterialTheme.typography.titleMedium
                                )
                                Text(
                                    text = "Create a folder/sub-folder above, or tap the move icon on any novel card to organize it here.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            } else if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(18.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = when (selectedShelf) {
                                    NovelShelf.FINISHED -> "No Finished Novels Yet"
                                    NovelShelf.WANT_TO_READ -> "Want to Read Shelf is Empty"
                                    NovelShelf.CURRENTLY_READING -> "Not Currently Reading Any Novel"
                                    null -> "Your Leisure Shelf is Empty"
                                },
                                style = MaterialTheme.typography.titleMedium
                            )
                            Text(
                                text = if (selectedShelf == NovelShelf.FINISHED) {
                                    "Tap \"Finish\" on any novel card (or check off all its chapters) to move it here."
                                } else {
                                    "Search online to auto-add cover, pages, link & chapters — or add manually offline."
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (selectedShelf == null) {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    Button(
                                        onClick = { showOnlineNovelSearch = true },
                                        colors = ButtonDefaults.buttonColors(
                                            containerColor = MaterialTheme.colorScheme.primary,
                                            contentColor = CharcoalBg
                                        )
                                    ) {
                                        Icon(Icons.Default.CloudDownload, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(5.dp))
                                        Text("Search Online")
                                    }
                                    OutlinedButton(onClick = {
                                        pendingOnlineNovel = null
                                        showAddNovelDialog = true
                                    }) {
                                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Add Manual")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(if (groupByFolders) directFolderNovels else filtered, key = { it.id }) { novel ->
                val quotes = remember(novel.quotesJson) {
                    runCatching { quotesAdapter.fromJson(novel.quotesJson) }.getOrNull().orEmpty()
                }
                val novelChapters = state.settings.novelChapters[novel.id].orEmpty()
                val doneCh = novelChapters.count { it.isDone }
                val nextChapter = novelChapters.firstOrNull { !it.isDone }
                val coverPath = state.settings.bookCoverPaths["novel_${novel.id}"]
                val coverFile = coverPath?.let { File(it) }?.takeIf { it.exists() }
                val onlineUrl = state.settings.novelOnlineUrls[novel.id]
                val hasPdf = !novel.pdfUri.isNullOrBlank()
                val hasOnline = !onlineUrl.isNullOrBlank()

                val pct = novelProgressFraction(novel)
                val animatedPct by animateFloatAsState(
                    targetValue = pct,
                    animationSpec = tween(durationMillis = 380),
                    label = "novel_progress_${novel.id}"
                )
                val isFinished = novel.shelf == NovelShelf.FINISHED
                val barColor = when {
                    isFinished -> StatusMastered
                    novel.shelf == NovelShelf.WANT_TO_READ && pct <= 0f -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                    else -> MaterialTheme.colorScheme.primary
                }

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(
                        1.dp,
                        if (isFinished) StatusMastered.copy(alpha = 0.6f) else MaterialTheme.colorScheme.outline
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            viewModel.markNovelAccessed(novel.id)
                            chaptersDialogNovel = novel
                        }
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.Top
                        ) {
                            // Tappable Novel Cover Thumbnail
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .size(width = 66.dp, height = 96.dp)
                                    .clickable {
                                        viewModel.markNovelAccessed(novel.id)
                                        coverTargetNovelId = novel.id
                                        quickCoverPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    }
                            ) {
                                if (coverFile != null) {
                                    AsyncImage(
                                        model = coverFile,
                                        contentDescription = "${novel.title} cover",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .clip(RoundedCornerShape(10.dp))
                                    )
                                } else {
                                    Column(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .padding(4.dp),
                                        verticalArrangement = Arrangement.Center,
                                        horizontalAlignment = Alignment.CenterHorizontally
                                    ) {
                                        Icon(
                                            Icons.Default.MenuBook,
                                            contentDescription = "Tap to add novel cover",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                        Text(
                                            "Cover",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }

                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = novel.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        fontWeight = FontWeight.SemiBold,
                                        modifier = Modifier.weight(1f),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    if (isFinished) {
                                        Surface(
                                            shape = RoundedCornerShape(8.dp),
                                            color = StatusMastered.copy(alpha = 0.16f)
                                        ) {
                                            Text(
                                                "Finished ✓",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = StatusMastered,
                                                maxLines = 1,
                                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 3.dp)
                                            )
                                        }
                                    }
                                }
                                if (novel.author.isNotBlank()) {
                                    Text(
                                        novel.author,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                if (nextChapter != null && !isFinished) {
                                    val pgSuffix = if (nextChapter.startPage > 0) " · ${nextChapter.pageRangeLabel}" else ""
                                    Text(
                                        "Next: ${nextChapter.title}$pgSuffix",
                                        style = MaterialTheme.typography.labelSmall.tabular(),
                                        color = MaterialTheme.colorScheme.primary,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                } else if (novel.reflection.isNotBlank()) {
                                    Text(
                                        novel.reflection,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.End,
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    IconButton(onClick = { moveNovelTarget = novel }) {
                                        Icon(Icons.Default.DriveFileMove, contentDescription = "Move to folder", modifier = Modifier.size(18.dp))
                                    }
                                    IconButton(onClick = {
                                        viewModel.markNovelAccessed(novel.id)
                                        editingNovel = novel
                                    }) {
                                        Icon(Icons.Default.Edit, contentDescription = "Edit novel", modifier = Modifier.size(18.dp))
                                    }
                                    if (hasPdf) {
                                        IconButton(onClick = { onOpenNovelPdf(novel) }) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = "Read Novel PDF in FolioPDF", tint = MaterialTheme.colorScheme.primary)
                                        }
                                    }
                                    if (hasOnline) {
                                        IconButton(onClick = {
                                            viewModel.markNovelAccessed(novel.id)
                                            val ok = PdfManager.openOnlineUrl(context, onlineUrl)
                                            if (!ok) viewModel.showToast("Could not open online link")
                                        }) {
                                            Icon(Icons.Default.OpenInBrowser, contentDescription = "Open Novel Online", tint = StatusMastered)
                                        }
                                    }
                                    IconButton(onClick = { viewModel.deleteNovel(novel.id) }) {
                                        Icon(Icons.Default.Delete, contentDescription = "Delete Novel", tint = StatusWeak)
                                    }
                                }
                            }
                        }

                        // Polished Rounded Progress Card with Percentage Pill & Breakdown
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    val breakdown = buildString {
                                        if (novelChapters.isNotEmpty()) append("$doneCh/${novelChapters.size} ch")
                                        if (novel.totalPages > 0) {
                                            if (isNotEmpty()) append(" · ")
                                            append("p.${novel.currentPage}/${novel.totalPages}")
                                        } else if (novel.currentPage > 0) {
                                            if (isNotEmpty()) append(" · ")
                                            append("p.${novel.currentPage}")
                                        }
                                        if (isEmpty()) append("No progress logged yet")
                                    }
                                    Text(
                                        breakdown,
                                        style = MaterialTheme.typography.labelMedium.tabular(),
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.weight(1f)
                                    )
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = barColor.copy(alpha = 0.18f)
                                    ) {
                                        Text(
                                            "${(pct * 100).toInt()}%",
                                            style = MaterialTheme.typography.labelMedium.tabular(),
                                            fontWeight = FontWeight.Bold,
                                            color = if (isFinished) StatusMastered else MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(10.dp)
                                        .clip(RoundedCornerShape(5.dp))
                                        .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.25f))
                                ) {
                                    if (animatedPct > 0f) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth(animatedPct.coerceIn(0f, 1f))
                                                .fillMaxHeight()
                                                .clip(RoundedCornerShape(5.dp))
                                                .background(barColor)
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                if (hasPdf) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.primaryContainer
                                    ) {
                                        Text(
                                            "Offline PDF",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                                if (hasOnline) {
                                    Surface(
                                        shape = RoundedCornerShape(8.dp),
                                        color = StatusMastered.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            "Online Link",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = StatusMastered,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                        )
                                    }
                                }
                            }
                            Row {
                                (1..5).forEach { star ->
                                    Icon(
                                        imageVector = if (star <= novel.rating) Icons.Default.Star else Icons.Outlined.StarBorder,
                                        contentDescription = "Rate $star stars",
                                        tint = StatusDueToday,
                                        modifier = Modifier
                                            .size(22.dp)
                                            .clickable { viewModel.upsertNovel(novel.copy(rating = star)) }
                                    )
                                }
                            }
                        }

                        if (quotes.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.surfaceVariant,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    quotes.takeLast(3).forEach { q ->
                                        Text("“$q”", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (hasPdf) {
                                Button(
                                    onClick = { onOpenNovelPdf(novel) },
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = CharcoalBg
                                    )
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Read PDF", maxLines = 1)
                                }
                            }
                            if (hasOnline) {
                                OutlinedButton(onClick = {
                                    viewModel.markNovelAccessed(novel.id)
                                    val ok = PdfManager.openOnlineUrl(context, onlineUrl)
                                    if (!ok) viewModel.showToast("Could not open online link")
                                }) {
                                    Icon(Icons.Default.OpenInBrowser, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Online", maxLines = 1)
                                }
                            }
                            OutlinedButton(onClick = {
                                viewModel.markNovelAccessed(novel.id)
                                chaptersDialogNovel = novel
                            }) {
                                Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text(
                                    if (novelChapters.isEmpty()) "+ Chapters" else "Ch ($doneCh/${novelChapters.size})",
                                    maxLines = 1
                                )
                            }
                            OutlinedButton(onClick = {
                                viewModel.markNovelAccessed(novel.id)
                                updatePageNovel = novel
                            }) {
                                Text("Page ${novel.currentPage}", maxLines = 1)
                            }
                            OutlinedButton(onClick = {
                                val nextShelf = if (isFinished) NovelShelf.CURRENTLY_READING else NovelShelf.FINISHED
                                val nextPage = if (nextShelf == NovelShelf.FINISHED && novel.totalPages > 0) novel.totalPages else novel.currentPage
                                viewModel.upsertNovel(novel.copy(shelf = nextShelf, currentPage = nextPage))
                                viewModel.markNovelAccessed(novel.id)
                            }) {
                                Icon(
                                    if (isFinished) Icons.Default.Replay else Icons.Default.CheckCircle,
                                    contentDescription = null,
                                    tint = if (isFinished) MaterialTheme.colorScheme.onSurfaceVariant else StatusMastered,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(Modifier.width(4.dp))
                                Text(if (isFinished) "Reopen" else "Finish", maxLines = 1)
                            }
                            OutlinedButton(onClick = { quoteTargetNovel = novel }) {
                                Icon(Icons.Default.FormatQuote, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Quote", maxLines = 1)
                            }
                            OutlinedButton(onClick = {
                                viewModel.markNovelAccessed(novel.id)
                                viewModel.startBreakMode(novel.id, 12)
                            }) {
                                Text("12m Break", maxLines = 1)
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }

        // + FAB Chooser Menu (Manual / Search Online)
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
                    text = { Text("Add Novel Manually (Offline)") },
                    leadingIcon = { Icon(Icons.Default.MenuBook, contentDescription = null) },
                    onClick = {
                        showAddMenu = false
                        pendingOnlineNovel = null
                        showAddNovelDialog = true
                    }
                )
                DropdownMenuItem(
                    text = { Text("Search Novel Online (Auto-Fill)") },
                    leadingIcon = { Icon(Icons.Default.CloudDownload, contentDescription = null) },
                    onClick = {
                        showAddMenu = false
                        showOnlineNovelSearch = true
                    }
                )
            }
            FloatingActionButton(
                onClick = { showAddMenu = true },
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = CharcoalBg,
                modifier = Modifier.testTag("add_novel_fab")
            ) {
                Icon(Icons.Default.Add, contentDescription = "Add Novel")
            }
        }
    }

    if (showOnlineNovelSearch) {
        OnlineBookSearchDialog(
            dialogTitle = "Search Novel Online",
            dialogSubtitle = "Auto-fills cover, author, pages, link & chapters (with pages when available)",
            onSelectBook = { picked ->
                pendingOnlineNovel = picked
                showAddNovelDialog = true
            },
            onDismiss = { showOnlineNovelSearch = false }
        )
    }

    if (showAddNovelDialog) {
        val seed = pendingOnlineNovel
        NovelEditorDialog(
            initialOnlineBook = seed,
            onSave = { novel, coverUri, remoteUrl, chapters, onlineUrl ->
                viewModel.saveNovelFull(novel, coverUri, remoteUrl, chapters, onlineUrl)
                pendingOnlineNovel = null
            },
            onDismiss = {
                showAddNovelDialog = false
                pendingOnlineNovel = null
            }
        )
    }

    editingNovel?.let { target ->
        NovelEditorDialog(
            existingNovel = target,
            existingCoverPath = state.settings.bookCoverPaths["novel_${target.id}"],
            existingChapters = state.settings.novelChapters[target.id].orEmpty(),
            existingOnlineUrl = state.settings.novelOnlineUrls[target.id],
            onSave = { novel, coverUri, remoteUrl, chapters, onlineUrl ->
                viewModel.saveNovelFull(novel, coverUri, remoteUrl, chapters, onlineUrl)
            },
            onRemoveCover = { viewModel.removeNovelCover(target.id) },
            onDismiss = { editingNovel = null }
        )
    }

    chaptersDialogNovel?.let { target ->
        NovelChaptersDialog(
            novel = target,
            initialChapters = state.settings.novelChapters[target.id].orEmpty(),
            onSaveChapters = { updated, foundUrl, foundPages ->
                viewModel.updateNovelChapters(target.id, updated)
                val allDone = updated.isNotEmpty() && updated.all { it.isDone }
                val nextShelf = when {
                    allDone -> NovelShelf.FINISHED
                    target.shelf == NovelShelf.FINISHED && !allDone -> NovelShelf.CURRENTLY_READING
                    else -> target.shelf
                }
                val resolvedTotal = if (foundPages > 0 && target.totalPages == 0) foundPages else target.totalPages
                val mergedNovel = target.copy(
                    shelf = nextShelf,
                    totalPages = resolvedTotal,
                    currentChapter = updated.firstOrNull { !it.isDone }?.title
                        ?: updated.lastOrNull()?.title.orEmpty()
                )
                if (!foundUrl.isNullOrBlank()) {
                    viewModel.saveNovelFull(
                        novel = mergedNovel,
                        coverUri = null,
                        remoteCoverUrl = null,
                        chapters = updated,
                        onlineUrl = foundUrl
                    )
                } else {
                    viewModel.upsertNovel(mergedNovel)
                }
            },
            onDismiss = { chaptersDialogNovel = null }
        )
    }

    quoteTargetNovel?.let { novel ->
        ReviseTextInputDialog(
            title = "Save Favorite Quote",
            subtitle = novel.title,
            label = "Quote or Reflection",
            onConfirm = { quote ->
                if (quote.isNotBlank()) {
                    val existing = runCatching { quotesAdapter.fromJson(novel.quotesJson) }.getOrNull().orEmpty()
                    viewModel.upsertNovel(novel.copy(quotesJson = quotesAdapter.toJson(existing + quote.trim())))
                    viewModel.markNovelAccessed(novel.id)
                }
            },
            onDismiss = { quoteTargetNovel = null }
        )
    }

    updatePageNovel?.let { novel ->
        val totalLabel = if (novel.totalPages > 0) " (Total ${novel.totalPages} pgs)" else ""
        ReviseTextInputDialog(
            title = "Update Finished Page",
            subtitle = "${novel.title}$totalLabel",
            initialValue = novel.currentPage.toString(),
            label = "Current Page",
            singleLine = true,
            onConfirm = { pageStr ->
                val rawPg = (pageStr.toIntOrNull() ?: novel.currentPage).coerceAtLeast(0)
                val pg = if (novel.totalPages > 0) rawPg.coerceAtMost(novel.totalPages) else rawPg
                val nextShelf = when {
                    novel.totalPages > 0 && pg >= novel.totalPages -> NovelShelf.FINISHED
                    novel.shelf == NovelShelf.FINISHED && novel.totalPages > 0 && pg < novel.totalPages -> NovelShelf.CURRENTLY_READING
                    novel.shelf == NovelShelf.WANT_TO_READ && pg > 0 -> NovelShelf.CURRENTLY_READING
                    else -> novel.shelf
                }
                viewModel.upsertNovel(novel.copy(currentPage = pg, shelf = nextShelf))
                viewModel.markNovelAccessed(novel.id)
            },
            onDismiss = { updatePageNovel = null }
        )
    }

    createNovelFolderParent?.let { parentPath ->
        CreateFolderDialog(
            parentPath = parentPath,
            existingLabel = "Folder",
            onCreate = { fullPath -> viewModel.addCustomNovelFolder(fullPath) },
            onDismiss = { createNovelFolderParent = null }
        )
    }

    colorPickerNovelFolder?.let { path ->
        FolderColorPickerDialog(
            folderPath = path,
            currentColorKey = state.settings.folderColors["novel:${path.lowercase()}"],
            onSelectColor = { key -> viewModel.setFolderColor("novel", path, key) },
            onDismiss = { colorPickerNovelFolder = null }
        )
    }

    moveNovelTarget?.let { target ->
        MoveToFolderDialog(
            itemTitle = target.title,
            currentFolderPath = state.settings.novelFolderPaths[target.id].orEmpty(),
            allFolders = allNovelFolders,
            onMoveTo = { newPath -> viewModel.setNovelFolderPath(target.id, newPath) },
            onDismiss = { moveNovelTarget = null }
        )
    }
}
