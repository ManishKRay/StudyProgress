package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.data.remote.OnlineBookResult
import com.example.data.remote.OnlineBookSearchService
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import kotlinx.coroutines.launch

@Composable
fun OnlineBookSearchDialog(
    initialQuery: String = "",
    dialogTitle: String = "Search Book Online",
    dialogSubtitle: String = "Auto-fills cover, pages, edition, subject & ToC (when available)",
    onSelectBook: (OnlineBookResult) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf(initialQuery) }
    var isSearching by remember { mutableStateOf(false) }
    var loadingDetailsId by remember { mutableStateOf<String?>(null) }
    var errorMsg by remember { mutableStateOf<String?>(null) }
    var results by remember { mutableStateOf<List<OnlineBookResult>>(emptyList()) }
    var searchedOnce by remember { mutableStateOf(false) }

    fun runSearch() {
        val q = query.trim()
        if (q.length < 2) return
        scope.launch {
            isSearching = true
            errorMsg = null
            searchedOnce = true
            OnlineBookSearchService.searchBooks(q)
                .onSuccess { list ->
                    results = list
                    if (list.isEmpty()) errorMsg = "No books found for \"$q\". Try title or author."
                }
                .onFailure {
                    errorMsg = "Could not connect. Check internet connection and try again."
                }
            isSearching = false
        }
    }

    ReviseUnifiedDialog(
        title = dialogTitle,
        subtitle = dialogSubtitle,
        icon = Icons.Default.CloudDownload,
        onDismiss = onDismiss,
        dismissLabel = "Close"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text("Title, author, or ISBN...") },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { runSearch() }),
                modifier = Modifier
                    .weight(1f)
                    .testTag("online_book_search_input")
            )
            Button(
                onClick = { runSearch() },
                enabled = query.trim().length >= 2 && !isSearching,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = CharcoalBg
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.testTag("online_book_search_btn")
            ) {
                Text("Find", maxLines = 1)
            }
        }

        Spacer(Modifier.height(10.dp))

        if (isSearching) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 24.dp),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator(modifier = Modifier.size(28.dp))
            }
        } else if (errorMsg != null) {
            Text(
                text = errorMsg ?: "",
                style = MaterialTheme.typography.bodySmall,
                color = StatusWeak,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else if (!searchedOnce) {
            Text(
                text = "Searches Open Library & Google Books for free. Select a book to auto-add its cover, details, and chapters (when published).",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(vertical = 8.dp)
            )
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                items(results, key = { "${it.source}_${it.id}" }) { book ->
                    val fetchingThis = loadingDetailsId == book.id
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable(enabled = loadingDetailsId == null) {
                                scope.launch {
                                    loadingDetailsId = book.id
                                    val enriched = OnlineBookSearchService.fetchBookDetailsAndToc(book)
                                    loadingDetailsId = null
                                    onSelectBook(enriched)
                                    onDismiss()
                                }
                            }
                    ) {
                        Row(
                            modifier = Modifier.padding(10.dp),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(width = 44.dp, height = 62.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(MaterialTheme.colorScheme.surface),
                                contentAlignment = Alignment.Center
                            ) {
                                if (!book.coverUrl.isNullOrBlank()) {
                                    AsyncImage(
                                        model = book.coverUrl,
                                        contentDescription = "${book.title} cover",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier.matchParentSize()
                                    )
                                } else {
                                    Icon(
                                        Icons.Default.MenuBook,
                                        contentDescription = null,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = book.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (book.author.isNotBlank()) {
                                    Text(
                                        text = book.author,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                val meta = listOfNotNull(
                                    book.subject.takeIf { it.isNotBlank() }?.take(18),
                                    book.totalPages.takeIf { it > 0 }?.let { "${it}p" },
                                    book.editionOrYear.takeIf { it.isNotBlank() },
                                    if (!book.onlineReadUrl.isNullOrBlank()) "Read Online" else null,
                                    book.source
                                ).joinToString(" · ")
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = if (book.source == "Open Library") StatusMastered else MaterialTheme.colorScheme.primary,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (fetchingThis) {
                                CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
                            }
                        }
                    }
                }
            }
        }
    }
}
