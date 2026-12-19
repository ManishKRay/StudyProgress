package com.example.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.data.model.Book
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.tabular

@Composable
fun EditBookDialog(
    book: Book,
    currentEdition: String,
    currentNotes: String,
    onSave: (updatedBook: Book, edition: String, notes: String) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val today = remember { SpacedRepetitionEngine.todayEpochDay() }
    var title by remember(book.id) { mutableStateOf(book.title) }
    var subject by remember(book.id) { mutableStateOf(book.subject) }
    var edition by remember(book.id) { mutableStateOf(currentEdition) }
    var volume by remember(book.id) { mutableStateOf(if (book.volumeNumber > 0) book.volumeNumber.toString() else "") }
    var totalPages by remember(book.id) { mutableStateOf(if (book.totalPages > 0) book.totalPages.toString() else "") }
    var notes by remember(book.id) { mutableStateOf(currentNotes) }
    var deadlineDay by remember(book.id) { mutableStateOf(book.deadlineEpochDay) }

    ReviseUnifiedDialog(
        title = "Edit Book & Subject Tag",
        subtitle = "Update title, subject tag, pages, edition or target date",
        icon = Icons.Default.Edit,
        onDismiss = onDismiss,
        confirmLabel = "Save",
        confirmEnabled = title.isNotBlank(),
        onConfirm = {
            onSave(
                book.copy(
                    title = title.trim(),
                    subject = subject.trim().ifBlank { "General" },
                    volumeNumber = volume.toIntOrNull() ?: 0,
                    totalPages = totalPages.toIntOrNull() ?: 0,
                    deadlineEpochDay = deadlineDay,
                    updatedAt = System.currentTimeMillis()
                ),
                edition.trim(),
                notes.trim()
            )
            onDismiss()
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Book Title *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("edit_book_title_input")
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = subject,
            onValueChange = { subject = it },
            label = { Text("Subject Tag (e.g. Polity, History, Physics)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("edit_book_subject_input")
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = edition,
                onValueChange = { edition = it },
                label = { Text("Edition") },
                singleLine = true,
                modifier = Modifier.weight(1.2f)
            )
            OutlinedTextField(
                value = volume,
                onValueChange = { volume = it.filter(Char::isDigit) },
                label = { Text("Vol") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.7f)
            )
            OutlinedTextField(
                value = totalPages,
                onValueChange = { totalPages = it.filter(Char::isDigit) },
                label = { Text("Pages") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                singleLine = true,
                modifier = Modifier.weight(0.9f)
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                openEpochDayDatePicker(context, deadlineDay ?: (today + 30L)) { picked ->
                    deadlineDay = picked
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(6.dp))
            Text(
                text = deadlineDay?.let { "Target Finish: ${SpacedRepetitionEngine.formatEpochDayShort(it)}" } ?: "Set Target Finish Date",
                style = MaterialTheme.typography.labelLarge.tabular(),
                maxLines = 1
            )
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = notes,
            onValueChange = { notes = it },
            label = { Text("Book Notes") },
            maxLines = 3,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
