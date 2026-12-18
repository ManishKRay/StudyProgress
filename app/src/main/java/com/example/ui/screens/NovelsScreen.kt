package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.FormatQuote
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.NovelBook
import com.example.data.model.NovelShelf
import com.example.pdf.PdfManager
import com.example.ui.StudyUiState
import com.example.ui.StudyViewModel
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseTextInputDialog
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.util.UUID

@Composable
fun NovelsScreen(
    state: StudyUiState,
    viewModel: StudyViewModel,
    onOpenNovelPdf: (NovelBook) -> Unit
) {
    val moshi = remember { Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build() }
    val quotesAdapter = remember {
        moshi.adapter<List<String>>(Types.newParameterizedType(List::class.java, String::class.java))
    }

    var selectedShelf by remember { mutableStateOf<NovelShelf?>(null) }
    var showAddNovel by remember { mutableStateOf(false) }
    var quoteTargetNovel by remember { mutableStateOf<NovelBook?>(null) }
    var updatePageNovel by remember { mutableStateOf<NovelBook?>(null) }

    val filtered = remember(state.novels, selectedShelf) {
        if (selectedShelf == null) state.novels else state.novels.filter { it.shelf == selectedShelf }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Column {
                    Text("Novels & Leisure Shelf (Break Mode)", style = MaterialTheme.typography.titleLarge)
                    Text(
                        "Zero-pressure reading. Completely separate from exam stats and 1–4–7 revision queues.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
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
                                    "%02d:%02d remaining before study return prompt".format(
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

            item {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = selectedShelf == null,
                        onClick = { selectedShelf = null },
                        label = { Text("All (${state.novels.size})") }
                    )
                    NovelShelf.entries.forEach { shelf ->
                        FilterChip(
                            selected = selectedShelf == shelf,
                            onClick = { selectedShelf = shelf },
                            label = { Text(shelf.label) }
                        )
                    }
                }
            }

            if (filtered.isEmpty()) {
                item {
                    Surface(
                        shape = RoundedCornerShape(18.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(18.dp)) {
                            Text("Your Leisure Shelf is Empty", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Add a novel, biography, or casual read for 10–15 minute refresh breaks.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            items(filtered, key = { it.id }) { novel ->
                val quotes = remember(novel.quotesJson) {
                    runCatching { quotesAdapter.fromJson(novel.quotesJson) }.getOrNull().orEmpty()
                }
                val pct = if (novel.totalPages > 0) (novel.currentPage.toFloat() / novel.totalPages).coerceIn(0f, 1f) else 0f

                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(novel.title, style = MaterialTheme.typography.titleMedium)
                                if (novel.author.isNotBlank()) {
                                    Text(novel.author, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            if (!novel.pdfUri.isNullOrBlank()) {
                                IconButton(onClick = { onOpenNovelPdf(novel) }) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = "Open Novel PDF", tint = MaterialTheme.colorScheme.primary)
                                }
                            }
                            IconButton(onClick = { viewModel.deleteNovel(novel.id) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Delete Novel", tint = StatusWeak)
                            }
                        }

                        LinearProgressIndicator(
                            progress = { pct },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "p.${novel.currentPage} / ${novel.totalPages} (${(pct * 100).toInt()}%) · ${novel.shelf.label}",
                                style = MaterialTheme.typography.labelMedium.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row {
                                (1..5).forEach { star ->
                                    IconButton(onClick = { viewModel.upsertNovel(novel.copy(rating = star)) }) {
                                        Icon(
                                            if (star <= novel.rating) Icons.Default.Star else Icons.Outlined.StarBorder,
                                            contentDescription = "Rate $star stars",
                                            tint = StatusDueToday
                                        )
                                    }
                                }
                            }
                        }

                        if (quotes.isNotEmpty()) {
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    quotes.takeLast(3).forEach { q ->
                                        Text("“$q”", style = MaterialTheme.typography.bodySmall)
                                    }
                                }
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            OutlinedButton(onClick = { updatePageNovel = novel }, modifier = Modifier.weight(1f)) {
                                Text("Bookmark p.${novel.currentPage}")
                            }
                            OutlinedButton(onClick = { quoteTargetNovel = novel }, modifier = Modifier.weight(1f)) {
                                Icon(Icons.Default.FormatQuote, contentDescription = null)
                                Spacer(Modifier.width(4.dp))
                                Text("Add Quote")
                            }
                            Button(
                                onClick = { viewModel.startBreakMode(novel.id, 12) },
                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg)
                            ) {
                                Text("12m Break")
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }

        FloatingActionButton(
            onClick = { showAddNovel = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = CharcoalBg,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("add_novel_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Add Novel")
        }
    }

    if (showAddNovel) {
        val context = LocalContext.current
        var title by remember { mutableStateOf("") }
        var author by remember { mutableStateOf("") }
        var totalPages by remember { mutableStateOf("300") }
        var shelf by remember { mutableStateOf(NovelShelf.CURRENTLY_READING) }
        var pdfUri by remember { mutableStateOf<String?>(null) }
        val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri: Uri? ->
            if (uri != null) {
                PdfManager.takePersistablePermission(context, uri)
                pdfUri = uri.toString()
            }
        }

        ReviseUnifiedDialog(
            title = "Add Novel / Leisure Book",
            onDismiss = { showAddNovel = false },
            confirmLabel = "Add to Shelf",
            confirmEnabled = title.isNotBlank(),
            onConfirm = {
                viewModel.upsertNovel(
                    NovelBook(
                        id = UUID.randomUUID().toString(),
                        title = title.trim(),
                        author = author.trim(),
                        totalPages = totalPages.toIntOrNull() ?: 300,
                        shelf = shelf,
                        pdfUri = pdfUri
                    )
                )
                showAddNovel = false
            }
        ) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Title *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = author, onValueChange = { author = it }, label = { Text("Author") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = totalPages, onValueChange = { totalPages = it }, label = { Text("Total Pages") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                NovelShelf.entries.forEach { s ->
                    FilterChip(selected = shelf == s, onClick = { shelf = s }, label = { Text(s.label) })
                }
            }
            Spacer(Modifier.height(8.dp))
            OutlinedButton(onClick = { picker.launch(arrayOf("application/pdf")) }, modifier = Modifier.fillMaxWidth()) {
                Text(if (pdfUri == null) "Attach Novel PDF (Optional)" else "PDF Attached ✓")
            }
        }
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
                }
            },
            onDismiss = { quoteTargetNovel = null }
        )
    }

    updatePageNovel?.let { novel ->
        ReviseTextInputDialog(
            title = "Update Bookmark Page",
            subtitle = "${novel.title} (Total ${novel.totalPages} pgs)",
            initialValue = novel.currentPage.toString(),
            label = "Current Page",
            singleLine = true,
            onConfirm = { pageStr ->
                val pg = (pageStr.toIntOrNull() ?: novel.currentPage).coerceIn(0, novel.totalPages.coerceAtLeast(1))
                val nextShelf = if (pg >= novel.totalPages && novel.totalPages > 0) NovelShelf.FINISHED else novel.shelf
                viewModel.upsertNovel(novel.copy(currentPage = pg, shelf = nextShelf))
            },
            onDismiss = { updatePageNovel = null }
        )
    }
}
