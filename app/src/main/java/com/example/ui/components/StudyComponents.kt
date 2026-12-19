package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.NoteAdd
import androidx.compose.material.icons.filled.AcUnit
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Snooze
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.ConfidenceLevel
import com.example.data.model.ExamProfile
import com.example.data.model.StudyActivityDay
import com.example.domain.SpacedRepetitionEngine
import com.example.domain.StreakSummary
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusReading
import com.example.ui.theme.StatusShaky
import com.example.ui.theme.StatusStrong
import com.example.ui.theme.StatusUnread
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import kotlinx.coroutines.delay

fun statusColor(status: ChapterStatus, isWeak: Boolean, isDue: Boolean): Color = when {
    isWeak -> StatusWeak
    status == ChapterStatus.MASTERED -> StatusMastered
    isDue -> StatusDueToday
    status == ChapterStatus.READING -> StatusReading
    status == ChapterStatus.UNREAD -> StatusUnread
    else -> StatusStrong
}

@Composable
fun ExamCountdownBanner(
    profile: ExamProfile?,
    chapters: List<Chapter>,
    collapsibleExpanded: Boolean,
    onToggleExpand: () -> Unit
) {
    if (profile == null) return
    val today = SpacedRepetitionEngine.todayEpochDay()
    val daysLeft = (profile.targetExamDateEpochDay - today).coerceAtLeast(0)
    val remaining = chapters.filter { it.status == ChapterStatus.UNREAD || it.status == ChapterStatus.READING }
    val reqChPerDay = if (daysLeft > 0) remaining.size.toDouble() / daysLeft else remaining.size.toDouble()
    val reqPgPerDay = if (daysLeft > 0) remaining.sumOf { it.pageCount }.toDouble() / daysLeft else remaining.sumOf { it.pageCount }.toDouble()

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggleExpand),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "${profile.name} · ${daysLeft}d left",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    color = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                Text(
                    text = "%.1f ch/day · %.0f pg/day".format(reqChPerDay, reqPgPerDay),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(6.dp))
                Icon(
                    if (collapsibleExpanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = "Toggle Exam Countdown",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            AnimatedVisibility(visible = collapsibleExpanded) {
                Column(modifier = Modifier.padding(top = 8.dp)) {
                    val done = chapters.count { it.status != ChapterStatus.UNREAD && it.status != ChapterStatus.READING }
                    val pct = if (chapters.isEmpty()) 0f else done.toFloat() / chapters.size
                    LinearProgressIndicator(
                        progress = { pct },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                    )
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = "$done / ${chapters.size} chapters read or revising (${(pct * 100).toInt()}%)",
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun StreakSummaryCard(
    streak: StreakSummary,
    todayActivity: StudyActivityDay?,
    dueCount: Int,
    readLeftCount: Int,
    onToggleRestDay: () -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.LocalFireDepartment, contentDescription = "Reading streak", tint = StatusDueToday)
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text("${streak.readingStreak}d", style = MaterialTheme.typography.titleMedium.tabular())
                            Text("Read Streak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AutoAwesome, contentDescription = "Revision streak", tint = MaterialTheme.colorScheme.primary)
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text("${streak.revisionStreak}d", style = MaterialTheme.typography.titleMedium.tabular())
                            Text("Rev Streak", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Default.AcUnit, contentDescription = "Freeze tokens", tint = StatusReading)
                        Spacer(Modifier.width(4.dp))
                        Column {
                            Text("${streak.freezeTokensAvailable}/2", style = MaterialTheme.typography.titleMedium.tabular())
                            Text("Freezes", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }

                OutlinedButton(
                    onClick = onToggleRestDay,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("rest_day_toggle")
                ) {
                    Text(if (todayActivity?.isRestDay == true) "Resting" else "Rest", maxLines = 1)
                }
            }

            Spacer(Modifier.height(10.dp))
            val revDone = todayActivity?.revisionsDoneCount ?: 0
            val revTotal = (revDone + dueCount).coerceAtLeast(1)
            val progress = (revDone.toFloat() / revTotal).coerceIn(0f, 1f)
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = "$revDone/$revTotal revisions done today · $readLeftCount chapters unread · ${todayActivity?.focusMinutes ?: 0}m focus",
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
fun ActivityHeatmap90Days(
    activityDays: List<StudyActivityDay>,
    modifier: Modifier = Modifier
) {
    val today = SpacedRepetitionEngine.todayEpochDay()
    val byDay = remember(activityDays) { activityDays.associateBy { it.epochDay } }
    val primary = MaterialTheme.colorScheme.primary
    val emptyColor = MaterialTheme.colorScheme.surfaceVariant
    val freezeColor = StatusReading

    Column(modifier = modifier) {
        Text("90-Day Study Heatmap", style = MaterialTheme.typography.titleSmall)
        Spacer(Modifier.height(8.dp))
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(106.dp)
        ) {
            val cols = 13
            val rows = 7
            val gap = 4.dp.toPx()
            val cellSize = ((size.width - gap * (cols - 1)) / cols).coerceAtMost((size.height - gap * (rows - 1)) / rows)
            val totalDays = cols * rows
            val startDay = today - (totalDays - 1)

            for (i in 0 until totalDays) {
                val c = i / rows
                val r = i % rows
                val day = byDay[startDay + i]
                val intensity = if (day == null) 0 else {
                    day.chaptersReadCount * 2 + day.revisionsDoneCount * 2 + (day.focusMinutes / 15)
                }
                val color = when {
                    day?.freezeUsed == true || day?.isRestDay == true -> freezeColor.copy(alpha = 0.6f)
                    intensity == 0 -> emptyColor
                    intensity <= 2 -> primary.copy(alpha = 0.30f)
                    intensity <= 5 -> primary.copy(alpha = 0.60f)
                    else -> primary
                }
                drawRoundRect(
                    color = color,
                    topLeft = Offset(c * (cellSize + gap), r * (cellSize + gap)),
                    size = Size(cellSize, cellSize),
                    cornerRadius = CornerRadius(3.dp.toPx(), 3.dp.toPx())
                )
            }
        }
    }
}

@Composable
fun ConfidenceSparkline(
    scores: List<Int>,
    modifier: Modifier = Modifier
) {
    if (scores.isEmpty()) return
    val lineColor = MaterialTheme.colorScheme.primary
    Canvas(modifier = modifier.height(22.dp)) {
        if (scores.size == 1) {
            drawCircle(lineColor, radius = 3.dp.toPx(), center = Offset(size.width / 2f, size.height / 2f))
            return@Canvas
        }
        val path = Path()
        scores.forEachIndexed { idx, s ->
            val x = (idx.toFloat() / (scores.size - 1)) * size.width
            val norm = ((s.coerceIn(1, 10) - 1) / 9f)
            val y = size.height - (norm * (size.height - 4.dp.toPx()) + 2.dp.toPx())
            if (idx == 0) path.moveTo(x, y) else path.lineTo(x, y)
            drawCircle(lineColor, radius = 2.5.dp.toPx(), center = Offset(x, y))
        }
        drawPath(path, color = lineColor, style = Stroke(width = 1.8.dp.toPx(), cap = StrokeCap.Round))
    }
}

@Composable
fun ChapterQueueCard(
    chapter: Chapter,
    book: Book?,
    settings: AppSettings,
    isDueOrOverdue: Boolean,
    onOpenDetail: () -> Unit,
    onMarkRead: () -> Unit,
    onLogConfidence: (ConfidenceLevel) -> Unit,
    onSnooze: () -> Unit,
    onOpenPdf: () -> Unit,
    onTogglePyqDone: () -> Unit,
    onEditNote: () -> Unit,
    onToggleHighYield: () -> Unit,
    modifier: Modifier = Modifier
) {
    val dismissState = rememberSwipeToDismissBoxState(
        confirmValueChange = { value ->
            when (value) {
                SwipeToDismissBoxValue.StartToEnd -> {
                    if (chapter.status == ChapterStatus.UNREAD || chapter.status == ChapterStatus.READING) {
                        onMarkRead()
                    } else {
                        onLogConfidence(ConfidenceLevel.STRONG)
                    }
                    false
                }
                SwipeToDismissBoxValue.EndToStart -> {
                    onSnooze()
                    false
                }
                else -> false
            }
        }
    )

    val statusTint = statusColor(chapter.status, chapter.isWeakPinned, isDueOrOverdue)
    val scores = remember(chapter.confidenceHistoryJson) { SpacedRepetitionEngine.parseIntList(chapter.confidenceHistoryJson) }

    SwipeToDismissBox(
        state = dismissState,
        modifier = modifier,
        backgroundContent = {
            val isRight = dismissState.dismissDirection == SwipeToDismissBoxValue.StartToEnd
            Surface(
                modifier = Modifier.fillMaxSize(),
                shape = RoundedCornerShape(16.dp),
                color = if (isRight) StatusStrong.copy(alpha = 0.20f) else StatusDueToday.copy(alpha = 0.20f)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = if (isRight) Arrangement.Start else Arrangement.End
                ) {
                    Icon(
                        if (isRight) Icons.Default.CheckCircle else Icons.Default.Snooze,
                        contentDescription = null,
                        tint = if (isRight) StatusStrong else StatusDueToday
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        if (isRight) "Strong / Mark Read" else "Snooze +1 Day",
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onOpenDetail)
                .testTag("chapter_card_${chapter.id}"),
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, if (chapter.isWeakPinned) StatusWeak.copy(alpha = 0.5f) else MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(statusTint)
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = chapter.title,
                            style = MaterialTheme.typography.titleSmall,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = listOfNotNull(
                                book?.title ?: "Book",
                                book?.subject?.takeIf { it.isNotBlank() },
                                chapter.pageRangeLabel.takeIf { it.isNotBlank() }
                            ).joinToString(" · "),
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onToggleHighYield) {
                        Icon(
                            if (chapter.isHighYield) Icons.Default.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Toggle High-Yield",
                            tint = if (chapter.isHighYield) StatusDueToday else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (settings.enablePdfLinks && (!book?.pdfUri.isNullOrBlank() || !book?.pdfUrl.isNullOrBlank())) {
                        IconButton(onClick = onOpenPdf) {
                            Icon(
                                Icons.Default.PictureAsPdf,
                                contentDescription = "Open Linked PDF",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                Spacer(Modifier.height(8.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.horizontalScroll(rememberScrollState())
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusTint.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = SpacedRepetitionEngine.displayStatusLabel(chapter, settings),
                            style = MaterialTheme.typography.labelSmall,
                            color = statusTint,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                    if (chapter.mistakeTag.isNotBlank()) {
                        Surface(shape = RoundedCornerShape(8.dp), color = StatusWeak.copy(alpha = 0.15f)) {
                            Text(
                                text = chapter.mistakeTag,
                                style = MaterialTheme.typography.labelSmall,
                                color = StatusWeak,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                    if (scores.isNotEmpty()) {
                        ConfidenceSparkline(scores = scores, modifier = Modifier.width(56.dp))
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable(onClick = onTogglePyqDone)
                            .padding(horizontal = 4.dp)
                    ) {
                        Checkbox(
                            checked = chapter.pyqDone,
                            onCheckedChange = { onTogglePyqDone() },
                            colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                        )
                        Text("PYQ", style = MaterialTheme.typography.labelSmall)
                    }
                    TextButton(onClick = onEditNote) {
                        Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (chapter.notes.isBlank()) "Note" else "Edit Note")
                    }
                }

                if (chapter.notes.isNotBlank()) {
                    Text(
                        text = chapter.notes,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                Spacer(Modifier.height(10.dp))
                // Action Row: Mark Read or Confidence Traffic Light
                if (chapter.status == ChapterStatus.UNREAD || chapter.status == ChapterStatus.READING) {
                    Button(
                        onClick = onMarkRead,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = CharcoalBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .testTag("mark_read_btn_${chapter.id}")
                    ) {
                        Text("Mark Read (Schedule Day 1)")
                    }
                } else {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedButton(
                            onClick = { onLogConfidence(ConfidenceLevel.STRONG) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StatusStrong.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("conf_strong_${chapter.id}")
                        ) {
                            Text("Strong", color = StatusStrong, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { onLogConfidence(ConfidenceLevel.SHAKY) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StatusShaky.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("conf_shaky_${chapter.id}")
                        ) {
                            Text("Shaky", color = StatusShaky, style = MaterialTheme.typography.labelMedium)
                        }
                        OutlinedButton(
                            onClick = { onLogConfidence(ConfidenceLevel.WEAK) },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, StatusWeak.copy(alpha = 0.6f)),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("conf_weak_${chapter.id}")
                        ) {
                            Text("Weak", color = StatusWeak, style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FloatingFocusMiniBar(
    chapterTitle: String,
    secondsElapsed: Long,
    isRunning: Boolean,
    onToggle: () -> Unit,
    onStopLog: () -> Unit,
    onEnterPip: () -> Unit,
    onQuickNote: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 6.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
        tonalElevation = 6.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(chapterTitle, style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    text = "%02d:%02d Focus".format(secondsElapsed / 60, secondsElapsed % 60),
                    style = MaterialTheme.typography.labelMedium.tabular(),
                    color = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onQuickNote) {
                Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = "Parking Lot Note", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onEnterPip) {
                Icon(Icons.Default.PictureInPictureAlt, contentDescription = "Picture in Picture", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = onToggle) {
                Icon(
                    if (isRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                    contentDescription = "Pause or Resume Focus",
                    tint = MaterialTheme.colorScheme.primary
                )
            }
            IconButton(onClick = onStopLog) {
                Icon(Icons.Default.Stop, contentDescription = "Stop and Log Focus", tint = StatusWeak)
            }
        }
    }
}

@Composable
fun ActiveRecallPromptDialog(
    chapter: Chapter,
    confidence: ConfidenceLevel,
    onConfirmLog: (score: Int, mistakeTag: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var recallInput by remember { mutableStateOf("") }
    var mistakeTag by remember { mutableStateOf(chapter.mistakeTag) }
    var score by remember {
        mutableFloatStateOf(
            when (confidence) {
                ConfidenceLevel.STRONG -> 9f
                ConfidenceLevel.SHAKY -> 6f
                ConfidenceLevel.WEAK -> 3f
            }
        )
    }
    var secondsLeft by remember { mutableIntStateOf(30) }
    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
    }

    ReviseUnifiedDialog(
        title = "Recall First Check (${confidence.label})",
        subtitle = "${chapter.title} · ${secondsLeft}s recall window",
        icon = Icons.Default.Quiz,
        onDismiss = onDismiss,
        confirmLabel = "Log ${confidence.label}",
        onConfirm = {
            onConfirmLog(score.toInt(), mistakeTag.ifBlank { null })
            onDismiss()
        }
    ) {
        Text(
            text = "Jot 3 key dates, terms, or points you remember before locking confidence:",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = recallInput,
            onValueChange = { recallInput = it },
            label = { Text("3 Key Points Recalled") },
            minLines = 2,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Text("Time Capsule Confidence: ${score.toInt()}/10", style = MaterialTheme.typography.labelMedium.tabular())
        Slider(value = score, onValueChange = { score = it }, valueRange = 1f..10f, steps = 8)
        if (confidence == ConfidenceLevel.WEAK) {
            Spacer(Modifier.height(8.dp))
            Text("Mistake / Weak Tag:", style = MaterialTheme.typography.labelMedium)
            Row(
                modifier = Modifier
                    .horizontalScroll(rememberScrollState())
                    .padding(vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf("Date confusion", "Concept gap", "Silly misread", "Formula forgotten").forEach { tag ->
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (mistakeTag == tag) StatusWeak.copy(alpha = 0.25f) else MaterialTheme.colorScheme.surfaceVariant,
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .clickable { mistakeTag = tag }
                    ) {
                        Text(tag, style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp))
                    }
                }
            }
            OutlinedTextField(
                value = mistakeTag,
                onValueChange = { mistakeTag = it },
                label = { Text("Custom Mistake Tag") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
fun BlurtingModeDialog(
    chapterTitle: String,
    onSaveToNotes: (String) -> Unit,
    onDismiss: () -> Unit
) {
    var brainDump by remember { mutableStateOf("") }
    var useStylusPad by remember { mutableStateOf(false) }
    var secondsLeft by remember { mutableIntStateOf(180) }
    val strokes = remember { mutableStateListOf<List<Offset>>() }
    var currentStroke by remember { mutableStateOf<List<Offset>>(emptyList()) }

    LaunchedEffect(Unit) {
        while (secondsLeft > 0) {
            delay(1000)
            secondsLeft--
        }
    }

    ReviseUnifiedDialog(
        title = "Blurting Mode · %02d:%02d".format(secondsLeft / 60, secondsLeft % 60),
        subtitle = chapterTitle,
        icon = Icons.Default.Warning,
        onDismiss = onDismiss,
        confirmLabel = "Save Gaps to Notes",
        onConfirm = {
            if (brainDump.isNotBlank()) onSaveToNotes(brainDump)
            onDismiss()
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedButton(onClick = { useStylusPad = false }, modifier = Modifier.weight(1f)) {
                Text("Keyboard Dump")
            }
            OutlinedButton(onClick = { useStylusPad = true }, modifier = Modifier.weight(1f)) {
                Text("Stylus Scribble")
            }
        }
        Spacer(Modifier.height(10.dp))
        if (!useStylusPad) {
            OutlinedTextField(
                value = brainDump,
                onValueChange = { brainDump = it },
                label = { Text("Write everything you recall blindly...") },
                minLines = 6,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            val strokeColor = MaterialTheme.colorScheme.primary
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = CharcoalBg,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(220.dp)
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(Unit) {
                            detectDragGestures(
                                onDragStart = { offset -> currentStroke = listOf(offset) },
                                onDrag = { change, _ ->
                                    change.consume()
                                    currentStroke = currentStroke + change.position
                                },
                                onDragEnd = {
                                    if (currentStroke.isNotEmpty()) strokes.add(currentStroke)
                                    currentStroke = emptyList()
                                }
                            )
                        }
                ) {
                    (strokes + listOf(currentStroke)).forEach { pts ->
                        if (pts.size > 1) {
                            val p = Path().apply {
                                moveTo(pts.first().x, pts.first().y)
                                pts.drop(1).forEach { lineTo(it.x, it.y) }
                            }
                            drawPath(p, color = strokeColor, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                        }
                    }
                }
            }
            TextButton(onClick = { strokes.clear() }) { Text("Clear Stylus Canvas") }
        }
    }
}

@Composable
fun QuickReviewFlashFeedDialog(
    dueChapters: List<Chapter>,
    onDismiss: () -> Unit
) {
    var index by remember { mutableIntStateOf(0) }
    var showAnswer by remember { mutableStateOf(false) }

    ReviseUnifiedDialog(
        title = "5-Min Quick Review",
        subtitle = if (dueChapters.isEmpty()) "No due chapters" else "Card ${index + 1} of ${dueChapters.size}",
        onDismiss = onDismiss,
        confirmLabel = if (dueChapters.isNotEmpty() && index < dueChapters.lastIndex) "Next Card" else "Done",
        onConfirm = {
            if (dueChapters.isNotEmpty() && index < dueChapters.lastIndex) {
                index++
                showAnswer = false
            } else {
                onDismiss()
            }
        }
    ) {
        if (dueChapters.isEmpty()) {
            Text("Mark chapters Read or schedule due revisions to use Quick Review cram cards.")
        } else {
            val ch = dueChapters[index]
            Text(ch.title, style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
            Spacer(Modifier.height(8.dp))
            if (ch.cornellCues.isNotBlank()) {
                Text("Cornell Cues:", style = MaterialTheme.typography.labelMedium)
                Text(ch.cornellCues, style = MaterialTheme.typography.bodyMedium)
                Spacer(Modifier.height(8.dp))
            }
            OutlinedButton(onClick = { showAnswer = !showAnswer }) {
                Text(if (showAnswer) "Hide Recall Notes" else "Reveal Notes & Answers")
            }
            if (showAnswer) {
                Spacer(Modifier.height(8.dp))
                Text(
                    text = listOf(ch.cornellAnswers, ch.notes, ch.bilingualGlossary)
                        .filter { it.isNotBlank() }
                        .joinToString("\n\n")
                        .ifBlank { "No micro-notes added yet for this chapter." },
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }
    }
}
