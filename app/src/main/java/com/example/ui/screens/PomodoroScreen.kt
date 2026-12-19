package com.example.ui.screens

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.Chapter
import com.example.data.model.NovelBook
import com.example.domain.SpacedRepetitionEngine
import com.example.pdf.PdfManager
import com.example.ui.FocusTimerPhase
import com.example.ui.StudyUiState
import com.example.ui.StudyViewModel
import com.example.ui.components.BookChapterPickerDialog
import com.example.ui.components.BreakNovelReadingCard
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.tabular

@Composable
fun PomodoroScreen(
    state: StudyUiState,
    viewModel: StudyViewModel,
    onOpenChapter: (Chapter) -> Unit = {},
    onOpenPdfForChapter: (Chapter) -> Unit = {},
    onOpenNovelPdf: (NovelBook) -> Unit = {},
    onGoToNovels: () -> Unit = {}
) {
    val context = LocalContext.current
    val today = SpacedRepetitionEngine.todayEpochDay()
    val todayActivity = remember(state.activityDays, today) {
        state.activityDays.firstOrNull { it.epochDay == today }
    }
    val targetMinutes = (state.focusPomodoroTargetSeconds / 60L).toInt().coerceAtLeast(1)
    val activePhase = state.focusPhase
    val isBreakPreset = activePhase == FocusTimerPhase.SHORT_BREAK || activePhase == FocusTimerPhase.LONG_BREAK
    var showChapterPicker by remember { mutableStateOf(false) }
    var selectedBreakNovelId by remember(state.breakNovelId) {
        mutableStateOf(state.breakNovelId)
    }

    val selectedChapter = remember(state.chapters, state.focusTargetChapterId) {
        state.chapters.firstOrNull { it.id == state.focusTargetChapterId }
    }
    val selectedBook = remember(state.books, selectedChapter) {
        selectedChapter?.let { ch -> state.books.firstOrNull { it.id == ch.bookId } }
    }
    val hasSelectedChapterPdf = remember(selectedBook) {
        selectedBook != null && (!selectedBook.pdfUri.isNullOrBlank() || !selectedBook.pdfUrl.isNullOrBlank())
    }
    val breakDurationMinutes = when (activePhase) {
        FocusTimerPhase.LONG_BREAK -> 15
        FocusTimerPhase.SHORT_BREAK -> 5
        else -> 12
    }

    val totalTarget = state.focusPomodoroTargetSeconds.coerceAtLeast(60L)
    val displaySeconds = if (state.isPomodoroMode) {
        (totalTarget - state.focusSecondsElapsed).coerceAtLeast(0L)
    } else {
        state.focusSecondsElapsed
    }
    val rawProgress = if (state.isPomodoroMode) {
        (displaySeconds.toFloat() / totalTarget.toFloat()).coerceIn(0f, 1f)
    } else {
        ((state.focusSecondsElapsed % 3600L).toFloat() / 3600f).coerceIn(0f, 1f)
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = tween(durationMillis = 350),
        label = "pomodoro_ring"
    )

    val sessionsToday = if (state.settings.pomodoroLastDateEpochDay == today) {
        state.settings.pomodoroSessionsToday
    } else 0
    val cycleFilled = sessionsToday % 4
    val ringColor = if (isBreakPreset) StatusMastered else MaterialTheme.colorScheme.primary
    val topStreak = maxOf(state.streakSummary.readingStreak, state.streakSummary.revisionStreak)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Header
        item {
            Column(modifier = Modifier.fillMaxWidth()) {
                Text("Pomodoro Focus", style = MaterialTheme.typography.titleLarge)
                Text(
                    "Stay locked in with timed deep-work blocks & gentle breaks.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // Mode Switcher Chips
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FocusTimerPhase.entries.forEach { mode ->
                    FilterChip(
                        selected = activePhase == mode,
                        onClick = { viewModel.setPomodoroPhase(mode) },
                        leadingIcon = if (mode == FocusTimerPhase.SHORT_BREAK || mode == FocusTimerPhase.LONG_BREAK) {
                            { Icon(Icons.Default.Coffee, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        } else {
                            { Icon(Icons.Default.Timer, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        },
                        label = { Text(mode.label, maxLines = 1) },
                        modifier = Modifier.testTag("pomo_mode_${mode.name.lowercase()}")
                    )
                }
                FilterChip(
                    selected = state.settings.pomodoroAutoAdvance,
                    onClick = { viewModel.updateSettings { it.copy(pomodoroAutoAdvance = !it.pomodoroAutoAdvance) } },
                    leadingIcon = { Icon(Icons.Default.Refresh, contentDescription = null, modifier = Modifier.size(15.dp)) },
                    label = { Text("Auto-Cycle", maxLines = 1) },
                    modifier = Modifier.testTag("pomo_auto_cycle_toggle")
                )
            }
        }

        // Main Circular Timer Dial Card
        item {
            Surface(
                shape = RoundedCornerShape(26.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, ringColor.copy(alpha = if (state.focusRunning) 0.65f else 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(vertical = 24.dp, horizontal = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(18.dp)
                ) {
                    // Status Pill
                    Surface(
                        shape = RoundedCornerShape(999.dp),
                        color = ringColor.copy(alpha = 0.14f)
                    ) {
                        Text(
                            text = when {
                                !state.isPomodoroMode -> if (state.focusRunning) "STOPWATCH RUNNING" else "STOPWATCH"
                                isBreakPreset -> if (state.focusRunning) "RESTING" else "BREAK READY"
                                state.focusRunning -> "DEEP FOCUS"
                                state.focusSecondsElapsed > 0 -> "PAUSED"
                                else -> "READY TO FOCUS"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = ringColor,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp)
                        )
                    }

                    // Circular Canvas Dial
                    val trackColor = MaterialTheme.colorScheme.outline.copy(alpha = 0.25f)
                    Box(
                        modifier = Modifier.size(236.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.fillMaxSize()) {
                            val strokeW = 14.dp.toPx()
                            val pad = strokeW / 2f + 4.dp.toPx()
                            val arcSize = Size(size.width - pad * 2, size.height - pad * 2)
                            drawArc(
                                color = trackColor,
                                startAngle = -90f,
                                sweepAngle = 360f,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                            drawArc(
                                color = ringColor,
                                startAngle = -90f,
                                sweepAngle = 360f * animatedProgress,
                                useCenter = false,
                                topLeft = Offset(pad, pad),
                                size = arcSize,
                                style = Stroke(width = strokeW, cap = StrokeCap.Round)
                            )
                        }
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = "%02d:%02d".format(displaySeconds / 60, displaySeconds % 60),
                                style = MaterialTheme.typography.displayMedium.tabular().copy(
                                    fontSize = 52.sp,
                                    fontWeight = FontWeight.Bold
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            if (state.isPomodoroMode) {
                                Text(
                                    text = "${targetMinutes} min session",
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Text(
                                    text = "Elapsed time",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }

                    // Duration Stepper & Presets (Pomodoro mode)
                    if (state.isPomodoroMode && !state.focusRunning) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            IconButton(
                                onClick = { viewModel.setPomodoroMinutes((targetMinutes - 5).coerceAtLeast(5)) },
                                enabled = targetMinutes > 5
                            ) {
                                Icon(Icons.Default.Remove, contentDescription = "Subtract 5 minutes")
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(15, 25, 45, 60).forEach { mins ->
                                    val selected = targetMinutes == mins
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = if (selected) ringColor.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                        border = BorderStroke(
                                            1.dp,
                                            if (selected) ringColor else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                        ),
                                        modifier = Modifier.clickable {
                                            viewModel.setPomodoroMinutes(mins)
                                        }
                                    ) {
                                        Text(
                                            "${mins}m",
                                            style = MaterialTheme.typography.labelMedium.tabular(),
                                            color = if (selected) ringColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                            IconButton(
                                onClick = { viewModel.setPomodoroMinutes((targetMinutes + 5).coerceAtMost(120)) },
                                enabled = targetMinutes < 120
                            ) {
                                Icon(Icons.Default.Add, contentDescription = "Add 5 minutes")
                            }
                        }
                    }

                    // Primary Controls (Reset · Play/Pause · Log)
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(16.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedButton(
                            onClick = { viewModel.resetFocusTimer() },
                            enabled = state.focusSecondsElapsed > 0 || state.focusRunning,
                            shape = CircleShape,
                            modifier = Modifier.size(56.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Default.Refresh, contentDescription = "Reset Timer")
                        }
                        Button(
                            onClick = { viewModel.toggleFocusTimer() },
                            colors = ButtonDefaults.buttonColors(
                                containerColor = ringColor,
                                contentColor = CharcoalBg
                            ),
                            shape = CircleShape,
                            modifier = Modifier
                                .size(76.dp)
                                .testTag("pomo_play_pause_btn"),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(
                                if (state.focusRunning) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = if (state.focusRunning) "Pause" else "Start",
                                modifier = Modifier.size(36.dp)
                            )
                        }
                        OutlinedButton(
                            onClick = { viewModel.stopAndLogFocusTimer() },
                            enabled = state.focusSecondsElapsed >= 5,
                            shape = CircleShape,
                            modifier = Modifier.size(56.dp),
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Icon(Icons.Default.Check, contentDescription = "Finish & Log Session")
                        }
                    }

                    // 4-Session Pomodoro Cycle Dots
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        repeat(4) { idx ->
                            val filled = idx < cycleFilled || (sessionsToday > 0 && cycleFilled == 0)
                            Box(
                                modifier = Modifier
                                    .size(if (filled) 12.dp else 10.dp)
                                    .clip(CircleShape)
                                    .background(
                                        if (filled) StatusMastered else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                    )
                            )
                        }
                        Spacer(Modifier.width(4.dp))
                        Text(
                            "$sessionsToday done today",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // During breaks, show Novel Break Reading card first; during focus, show Book -> Chapter link first
        if (isBreakPreset && state.settings.enableNovelsSection) {
            item {
                BreakNovelReadingCard(
                    novels = state.novels,
                    settings = state.settings,
                    selectedNovelId = selectedBreakNovelId,
                    isBreakMode = true,
                    breakMinutes = breakDurationMinutes,
                    onSelectNovel = { selectedBreakNovelId = it },
                    onStartBreakWithNovel = { novel, mins ->
                        viewModel.markNovelAccessed(novel.id)
                        viewModel.startBreakMode(novel.id, mins)
                    },
                    onOpenNovelPdf = { novel ->
                        viewModel.markNovelAccessed(novel.id)
                        onOpenNovelPdf(novel)
                    },
                    onOpenNovelOnline = { novel, url ->
                        viewModel.markNovelAccessed(novel.id)
                        val ok = PdfManager.openOnlineUrl(context, url)
                        if (!ok) viewModel.showToast("Could not open online link")
                    },
                    onGoToNovels = onGoToNovels
                )
            }
        }

        // Link Focus Session to a Chapter inside a Book
        item {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { showChapterPicker = true }
                    .testTag("pomo_select_chapter_card")
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                Icons.Default.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = selectedChapter?.title ?: "Free Study Session",
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            val subText = if (selectedBook != null && selectedChapter != null) {
                                buildString {
                                    append(selectedBook.title)
                                    if (selectedChapter.hasPageRange) append(" · ${selectedChapter.pageRangeLabel}")
                                }
                            } else {
                                "Tap to pick a book & chapter"
                            }
                            Text(
                                text = subText,
                                style = MaterialTheme.typography.labelSmall.tabular(),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Text(
                            if (selectedChapter != null) "Change" else "Pick",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    if (selectedChapter != null) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { onOpenChapter(selectedChapter) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                modifier = Modifier.testTag("pomo_open_linked_chapter_btn")
                            ) {
                                Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Open Chapter", maxLines = 1)
                            }
                            if (hasSelectedChapterPdf) {
                                OutlinedButton(
                                    onClick = { onOpenPdfForChapter(selectedChapter) },
                                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp),
                                    modifier = Modifier.testTag("pomo_open_linked_pdf_btn")
                                ) {
                                    Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(15.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Read PDF", maxLines = 1)
                                }
                            }
                        }
                    }
                }
            }
        }

        // During focus mode, keep Break Novel Reading options neatly accessible right underneath
        if (!isBreakPreset && state.settings.enableNovelsSection) {
            item {
                BreakNovelReadingCard(
                    novels = state.novels,
                    settings = state.settings,
                    selectedNovelId = selectedBreakNovelId,
                    isBreakMode = false,
                    breakMinutes = breakDurationMinutes,
                    onSelectNovel = { selectedBreakNovelId = it },
                    onStartBreakWithNovel = { novel, mins ->
                        viewModel.markNovelAccessed(novel.id)
                        viewModel.startBreakMode(novel.id, mins)
                    },
                    onOpenNovelPdf = { novel ->
                        viewModel.markNovelAccessed(novel.id)
                        onOpenNovelPdf(novel)
                    },
                    onOpenNovelOnline = { novel, url ->
                        viewModel.markNovelAccessed(novel.id)
                        val ok = PdfManager.openOnlineUrl(context, url)
                        if (!ok) viewModel.showToast("Could not open online link")
                    },
                    onGoToNovels = onGoToNovels
                )
            }
        }

        // Today's Focus Metrics (Balanced 3-Column Row)
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FocusMetricTile(
                    label = "Focus Today",
                    value = "${todayActivity?.focusMinutes ?: 0}m",
                    accent = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                FocusMetricTile(
                    label = "Pomodoros",
                    value = "$sessionsToday",
                    accent = StatusMastered,
                    modifier = Modifier.weight(1f)
                )
                FocusMetricTile(
                    label = "Streak",
                    value = "${topStreak}d",
                    accent = StatusDueToday,
                    leadingFire = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }

    if (showChapterPicker) {
        BookChapterPickerDialog(
            books = state.books,
            chapters = state.chapters,
            bookCoverPaths = state.settings.bookCoverPaths,
            selectedChapterId = selectedChapter?.id,
            onSelectChapter = { chId -> viewModel.setFocusTargetChapter(chId) },
            onDismiss = { showChapterPicker = false }
        )
    }
}

@Composable
private fun FocusMetricTile(
    label: String,
    value: String,
    accent: androidx.compose.ui.graphics.Color,
    leadingFire: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(vertical = 12.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                if (leadingFire) {
                    Icon(Icons.Default.LocalFireDepartment, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
                }
                Text(
                    value,
                    style = MaterialTheme.typography.titleMedium.tabular(),
                    fontWeight = FontWeight.Bold,
                    color = accent
                )
            }
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
