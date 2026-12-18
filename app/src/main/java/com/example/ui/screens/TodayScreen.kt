package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.ConfidenceLevel
import com.example.data.model.EnergyLevel
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.StudyUiState
import com.example.ui.StudyViewModel
import com.example.ui.components.ActiveRecallPromptDialog
import com.example.ui.components.ChapterQueueCard
import com.example.ui.components.DailyTargetGoalCard
import com.example.ui.components.EditChapterUnifiedDialog
import com.example.ui.components.EditDailyGoalDialog
import com.example.ui.components.ExamCountdownBanner
import com.example.ui.components.QuickReviewFlashFeedDialog
import com.example.ui.components.StreakSummaryCard
import com.example.ui.components.StudyCoachCard
import com.example.ui.components.TimetableAndAlarmDialog
import com.example.ui.components.WeeklyTimetableEditorDialog
import com.example.ui.components.computeStudyRecommendation
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseTextInputDialog
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusStrong
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular

@Composable
fun TodayScreen(
    state: StudyUiState,
    viewModel: StudyViewModel,
    onOpenChapter: (Chapter) -> Unit,
    onOpenPdfForChapter: (Chapter) -> Unit,
    onGoToScan: () -> Unit,
    onGoToBooks: () -> Unit
) {
    val bookById = remember(state.books) { state.books.associateBy { it.id } }
    val today = SpacedRepetitionEngine.todayEpochDay()
    val todayActivity = remember(state.activityDays, today) { state.activityDays.firstOrNull { it.epochDay == today } }

    var countdownExpanded by remember { mutableStateOf(false) }
    var overdueExpanded by remember { mutableStateOf(true) }
    var dueExpanded by remember { mutableStateOf(true) }
    var upcomingExpanded by remember { mutableStateOf(false) }
    var showLeitnerView by remember { mutableStateOf(false) }

    var showEnergyPicker by remember { mutableStateOf(false) }
    var showQuickReview by remember { mutableStateOf(false) }
    var showParkingLotDialog by remember { mutableStateOf(false) }
    var showEditGoalDialog by remember { mutableStateOf(false) }
    var showTimetableDialog by remember { mutableStateOf(false) }
    var showWeeklyGridDialog by remember { mutableStateOf(false) }
    var editingChapter by remember { mutableStateOf<Chapter?>(null) }
    var showAddNoteDialogFor by remember { mutableStateOf<Chapter?>(null) }
    var pendingRecallCheck by remember { mutableStateOf<Pair<Chapter, ConfidenceLevel>?>(null) }

    val recommendation = remember(
        state.books,
        state.chapters,
        state.overdueChapters,
        state.dueTodayChapters
    ) {
        computeStudyRecommendation(state)
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (state.settings.enableExamCountdown) {
                item {
                    ExamCountdownBanner(
                        profile = state.activeExamProfile,
                        chapters = state.chapters,
                        collapsibleExpanded = countdownExpanded,
                        onToggleExpand = { countdownExpanded = !countdownExpanded }
                    )
                }
            }

            // Daily Target Goal & On-Time Finish Pace Tracker
            item {
                DailyTargetGoalCard(
                    profile = state.activeExamProfile,
                    chapters = state.chapters,
                    todayActivity = todayActivity,
                    dueCount = state.dueTodayChapters.size + state.overdueChapters.size,
                    onEditGoal = { showEditGoalDialog = true }
                )
            }

            // Smart "What to Study Next" Guidance Card (only when user has books)
            if (state.books.isNotEmpty()) {
                item {
                    val recBookChapters = remember(state.chapters, recommendation) {
                        recommendation?.let { r -> state.chapters.filter { it.bookId == r.chapter.bookId } }.orEmpty()
                    }
                    StudyCoachCard(
                        recommendation = recommendation,
                        bookChapters = recBookChapters,
                        onOpenChapter = onOpenChapter,
                        onEditChapter = { editingChapter = it },
                        onStartFocus = { ch ->
                            viewModel.startOrResumeFocus(ch.id)
                            onOpenChapter(ch)
                        },
                        onPrimaryComplete = { ch, isRevision ->
                            if (isRevision) {
                                viewModel.logRevision(ch, ConfidenceLevel.STRONG)
                            } else {
                                viewModel.markChapterRead(ch)
                            }
                        }
                    )
                }
            }

            // Quick Mode Pills: Exam-Week Lock, Shuffle Subjects, High-Yield Only, 5-Min Quick Review, Break Mode
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = state.settings.examWeekLockMode,
                        onClick = { viewModel.updateSettings { it.copy(examWeekLockMode = !it.examWeekLockMode) } },
                        label = { Text("Exam-Week Lock") },
                        leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = state.settings.interleavedQueue,
                        onClick = { viewModel.updateSettings { it.copy(interleavedQueue = !it.interleavedQueue) } },
                        label = { Text("Shuffle Subjects") },
                        leadingIcon = { Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = state.settings.highYieldOnly,
                        onClick = { viewModel.updateSettings { it.copy(highYieldOnly = !it.highYieldOnly) } },
                        label = { Text("High-Yield Only") },
                        leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = showLeitnerView,
                        onClick = { showLeitnerView = !showLeitnerView },
                        label = { Text("Leitner Boxes") },
                        leadingIcon = { Icon(Icons.Default.Inbox, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showQuickReview = true },
                        label = { Text("5-Min Cram") },
                        leadingIcon = { Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    FilterChip(
                        selected = false,
                        onClick = { showEnergyPicker = true },
                        label = { Text("What Now?") },
                        leadingIcon = { Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(16.dp)) }
                    )
                    if (state.settings.enableNovelsSection && state.novels.isNotEmpty() && !state.settings.examWeekLockMode) {
                        FilterChip(
                            selected = false,
                            onClick = { viewModel.startBreakMode(state.novels.first().id, 12) },
                            label = { Text("Feeling Bored?") },
                            leadingIcon = { Icon(Icons.Default.Coffee, contentDescription = null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                }
            }

            if (state.settings.enableStreaks) {
                item {
                    val unreadCount = state.chapters.count { it.status == ChapterStatus.UNREAD || it.status == ChapterStatus.READING }
                    StreakSummaryCard(
                        streak = state.streakSummary,
                        todayActivity = todayActivity,
                        dueCount = state.dueTodayChapters.size + state.overdueChapters.size,
                        readLeftCount = unreadCount,
                        onToggleRestDay = { viewModel.toggleRestDayToday() }
                    )
                }
            }

            // Daily Study Blocks / Timetable & Alarm Clock Bar
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.primaryContainer,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)),
                        modifier = Modifier
                            .clickable { showTimetableDialog = true }
                            .testTag("open_timetable_alarm_btn")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(16.dp))
                            Column {
                                Text("Timetable & Alarms", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                                Text(
                                    text = if (state.settings.enableRevisionAlarms) "Daily %02d:%02d".format(state.settings.alarmHour, state.settings.alarmMinute) else "Alarms off",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = StatusDueToday.copy(alpha = 0.16f),
                        border = BorderStroke(1.dp, StatusDueToday.copy(alpha = 0.55f)),
                        modifier = Modifier
                            .clickable { showWeeklyGridDialog = true }
                            .testTag("open_weekly_grid_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(Icons.Default.GridView, contentDescription = null, tint = StatusDueToday, modifier = Modifier.size(16.dp))
                            Column {
                                Text("Weekly Grid", style = MaterialTheme.typography.labelMedium, color = StatusDueToday)
                                Text(
                                    text = "Colorful · Edit All",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    state.studyBlocks.filter { it.isEnabled }.sortedWith(compareBy({ it.startHour }, { it.startMinute })).forEach { blk ->
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable { showTimetableDialog = true }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text(
                                    text = "%02d:%02d".format(blk.startHour, blk.startMinute),
                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(blk.label, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                }
            }

            // Empty State Hero when no books yet
            if (state.books.isEmpty()) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(20.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Image(
                                painter = painterResource(id = R.drawable.study_hero_banner_1797612700767),
                                contentDescription = "Study desk banner",
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(150.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.height(14.dp))
                            Text("Start Your 1–4–7 Study System", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Scan a book's Table of Contents offline or add a book manually to start tracking chapters, deadlines, and spaced repetition.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                Button(
                                    onClick = onGoToScan,
                                    shape = RoundedCornerShape(12.dp),
                                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Scan ToC (OCR)")
                                }
                                OutlinedButton(
                                    onClick = onGoToBooks,
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Add Book")
                                }
                            }
                        }
                    }
                }
            } else if (showLeitnerView) {
                // Leitner 3-Box View (Box 1 Weak, Box 2 Shaky, Box 3 Strong)
                val box1 = state.chapters.filter { it.isWeakPinned || it.lastConfidence == ConfidenceLevel.WEAK }
                val box2 = state.chapters.filter { !it.isWeakPinned && it.lastConfidence == ConfidenceLevel.SHAKY }
                val box3 = state.chapters.filter { !it.isWeakPinned && (it.lastConfidence == ConfidenceLevel.STRONG || it.status == ChapterStatus.MASTERED) }

                item {
                    LeitnerBoxSection("Box 1 · Weak (Day 1 Focus)", box1, StatusWeak, bookById, onOpenChapter)
                }
                item {
                    LeitnerBoxSection("Box 2 · Shaky (Day 4)", box2, StatusDueToday, bookById, onOpenChapter)
                }
                item {
                    LeitnerBoxSection("Box 3 · Strong (Day 7+ / Mastered)", box3, StatusStrong, bookById, onOpenChapter)
                }
            } else {
                // Overdue Section + Smart Catch-Up & Overwhelmed Reset
                if (state.overdueChapters.isNotEmpty()) {
                    item {
                        AccordionSectionHeader(
                            title = "Overdue & Due Now (${state.overdueChapters.size})",
                            accentColor = StatusWeak,
                            expanded = overdueExpanded,
                            onToggle = { overdueExpanded = !overdueExpanded },
                            trailingAction = {
                                Row {
                                    TextButton(onClick = { viewModel.smartCatchUp() }) { Text("Catch-Up") }
                                    TextButton(onClick = { viewModel.overwhelmedReset() }) { Text("Overwhelmed?") }
                                }
                            }
                        )
                    }
                    if (overdueExpanded) {
                        items(state.overdueChapters, key = { "od_${it.id}" }) { ch ->
                            ChapterQueueCard(
                                chapter = ch,
                                book = bookById[ch.bookId],
                                settings = state.settings,
                                isDueOrOverdue = true,
                                onOpenDetail = { onOpenChapter(ch) },
                                onMarkRead = { viewModel.markChapterRead(ch) },
                                onLogConfidence = { conf ->
                                    if (state.settings.requireRecallBeforeRevision || conf == ConfidenceLevel.WEAK) {
                                        pendingRecallCheck = ch to conf
                                    } else {
                                        viewModel.logRevision(ch, conf)
                                    }
                                },
                                onSnooze = { viewModel.snoozeChapter(ch, 1L) },
                                onOpenPdf = { onOpenPdfForChapter(ch) },
                                onTogglePyqDone = { viewModel.updateChapter(ch.copy(pyqDone = !ch.pyqDone)) },
                                onEditNote = { showAddNoteDialogFor = ch },
                                onToggleHighYield = { viewModel.updateChapter(ch.copy(isHighYield = !ch.isHighYield)) }
                            )
                        }
                    }
                }

                // Due Today Section
                item {
                    AccordionSectionHeader(
                        title = "Due Today (${state.dueTodayChapters.size})",
                        accentColor = StatusDueToday,
                        expanded = dueExpanded,
                        onToggle = { dueExpanded = !dueExpanded }
                    )
                }
                if (dueExpanded) {
                    if (state.dueTodayChapters.isEmpty()) {
                        item {
                            val nextToRead = state.chapters.firstOrNull { it.status == ChapterStatus.UNREAD || it.status == ChapterStatus.READING }
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(16.dp)) {
                                    Text("No 1–4–7 revisions due today", style = MaterialTheme.typography.titleSmall)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = if (nextToRead != null) "Suggested next chapter to read: ${nextToRead.title}" else "All chapters are caught up!",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (nextToRead != null) {
                                        Spacer(Modifier.height(10.dp))
                                        Button(
                                            onClick = { onOpenChapter(nextToRead) },
                                            shape = RoundedCornerShape(12.dp),
                                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg)
                                        ) {
                                            Text("Open Next Chapter")
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(state.dueTodayChapters, key = { "due_${it.id}" }) { ch ->
                            ChapterQueueCard(
                                chapter = ch,
                                book = bookById[ch.bookId],
                                settings = state.settings,
                                isDueOrOverdue = true,
                                onOpenDetail = { onOpenChapter(ch) },
                                onMarkRead = { viewModel.markChapterRead(ch) },
                                onLogConfidence = { conf ->
                                    if (state.settings.requireRecallBeforeRevision || conf == ConfidenceLevel.WEAK) {
                                        pendingRecallCheck = ch to conf
                                    } else {
                                        viewModel.logRevision(ch, conf)
                                    }
                                },
                                onSnooze = { viewModel.snoozeChapter(ch, 1L) },
                                onOpenPdf = { onOpenPdfForChapter(ch) },
                                onTogglePyqDone = { viewModel.updateChapter(ch.copy(pyqDone = !ch.pyqDone)) },
                                onEditNote = { showAddNoteDialogFor = ch },
                                onToggleHighYield = { viewModel.updateChapter(ch.copy(isHighYield = !ch.isHighYield)) }
                            )
                        }
                    }
                }

                // Upcoming Revisions Section
                if (state.upcomingChapters.isNotEmpty()) {
                    item {
                        AccordionSectionHeader(
                            title = "Upcoming (${state.upcomingChapters.size})",
                            accentColor = MaterialTheme.colorScheme.primary,
                            expanded = upcomingExpanded,
                            onToggle = { upcomingExpanded = !upcomingExpanded }
                        )
                    }
                    if (upcomingExpanded) {
                        items(state.upcomingChapters.take(15), key = { "up_${it.id}" }) { ch ->
                            ChapterQueueCard(
                                chapter = ch,
                                book = bookById[ch.bookId],
                                settings = state.settings,
                                isDueOrOverdue = false,
                                onOpenDetail = { onOpenChapter(ch) },
                                onMarkRead = { viewModel.markChapterRead(ch) },
                                onLogConfidence = { conf -> viewModel.logRevision(ch, conf) },
                                onSnooze = { viewModel.snoozeChapter(ch, 1L) },
                                onOpenPdf = { onOpenPdfForChapter(ch) },
                                onTogglePyqDone = { viewModel.updateChapter(ch.copy(pyqDone = !ch.pyqDone)) },
                                onEditNote = { showAddNoteDialogFor = ch },
                                onToggleHighYield = { viewModel.updateChapter(ch.copy(isHighYield = !ch.isHighYield)) }
                            )
                        }
                    }
                }
            }

            // Parking Lot Distraction Catcher List
            if (state.parkingLotNotes.any { !it.isResolved }) {
                item {
                    Surface(
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(14.dp)) {
                            Text("Parking Lot (Stray Thoughts)", style = MaterialTheme.typography.titleSmall)
                            Spacer(Modifier.height(6.dp))
                            state.parkingLotNotes.filter { !it.isResolved }.take(5).forEach { note ->
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 2.dp)
                                ) {
                                    Text(
                                        text = "• ${note.text}",
                                        style = MaterialTheme.typography.bodySmall,
                                        modifier = Modifier.weight(1f)
                                    )
                                    TextButton(onClick = { viewModel.toggleParkingLotResolved(note) }) {
                                        Text("Done")
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item { Spacer(Modifier.height(72.dp)) }
        }

        // Quick-Capture "Parking Lot" FAB
        FloatingActionButton(
            onClick = { showParkingLotDialog = true },
            containerColor = MaterialTheme.colorScheme.primary,
            contentColor = CharcoalBg,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(16.dp)
                .testTag("parking_lot_fab")
        ) {
            Icon(Icons.Default.Add, contentDescription = "Quick Capture Parking Lot")
        }
    }

    if (showParkingLotDialog) {
        ReviseTextInputDialog(
            title = "Quick-Capture Parking Lot",
            subtitle = "Jot down stray thoughts without breaking study flow",
            label = "Thought or Reminder",
            placeholder = "e.g., Check exam form deadline after session",
            confirmLabel = "Capture",
            onConfirm = { viewModel.addParkingLotNote(it) },
            onDismiss = { showParkingLotDialog = false }
        )
    }

    showAddNoteDialogFor?.let { ch ->
        ReviseTextInputDialog(
            title = "Chapter Notes",
            subtitle = ch.title,
            initialValue = ch.notes,
            label = "Micro-Notes & Key Formulas",
            confirmLabel = "Save Note",
            onConfirm = { updated -> viewModel.updateChapter(ch.copy(notes = updated)) },
            onDismiss = { showAddNoteDialogFor = null }
        )
    }

    pendingRecallCheck?.let { (ch, conf) ->
        ActiveRecallPromptDialog(
            chapter = ch,
            confidence = conf,
            onConfirmLog = { score, tag -> viewModel.logRevision(ch, conf, score, tag) },
            onDismiss = { pendingRecallCheck = null }
        )
    }

    if (showQuickReview) {
        QuickReviewFlashFeedDialog(
            dueChapters = (state.overdueChapters + state.dueTodayChapters).distinctBy { it.id },
            onDismiss = { showQuickReview = false }
        )
    }

    if (showEnergyPicker) {
        EnergyTimePickerDialog(
            chapters = state.chapters,
            onSelectChapter = {
                showEnergyPicker = false
                onOpenChapter(it)
            },
            onDismiss = { showEnergyPicker = false }
        )
    }

    if (showEditGoalDialog) {
        state.activeExamProfile?.let { profile ->
            EditDailyGoalDialog(
                profile = profile,
                chapters = state.chapters,
                onSave = { name, chGoal, pgGoal, daysLeft ->
                    viewModel.updateActiveExamProfileGoals(name, chGoal, pgGoal, daysLeft)
                },
                onDismiss = { showEditGoalDialog = false }
            )
        }
    }

    editingChapter?.let { ch ->
        EditChapterUnifiedDialog(
            chapter = ch,
            onSave = { updated ->
                viewModel.updateChapter(updated)
                viewModel.showToast("Updated '${updated.title}'")
            },
            onDismiss = { editingChapter = null }
        )
    }

    if (showTimetableDialog) {
        TimetableAndAlarmDialog(
            settings = state.settings,
            studyBlocks = state.studyBlocks,
            onUpdateSettings = { transform -> viewModel.updateSettings(transform) },
            onUpsertBlock = { blk -> viewModel.upsertStudyBlock(blk) },
            onDeleteBlock = { id -> viewModel.deleteStudyBlock(id) },
            onTestAlarm = { viewModel.triggerTestAlarm() },
            onOpenWeeklyGrid = { showWeeklyGridDialog = true },
            onDismiss = { showTimetableDialog = false }
        )
    }

    if (showWeeklyGridDialog) {
        WeeklyTimetableEditorDialog(
            initialRows = state.settings.weeklyTimetable,
            onSaveAll = { rows -> viewModel.saveWeeklyTimetable(rows) },
            onDismiss = { showWeeklyGridDialog = false }
        )
    }
}

@Composable
private fun AccordionSectionHeader(
    title: String,
    accentColor: androidx.compose.ui.graphics.Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    trailingAction: @Composable (() -> Unit)? = null
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = accentColor,
            modifier = Modifier.weight(1f)
        )
        trailingAction?.invoke()
        IconButton(onClick = onToggle) {
            Icon(
                if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                contentDescription = "Toggle Section",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LeitnerBoxSection(
    title: String,
    chapters: List<Chapter>,
    color: androidx.compose.ui.graphics.Color,
    bookById: Map<String, com.example.data.model.Book>,
    onOpenChapter: (Chapter) -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, color.copy(alpha = 0.5f))
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text("$title (${chapters.size})", style = MaterialTheme.typography.titleSmall, color = color)
            Spacer(Modifier.height(6.dp))
            if (chapters.isEmpty()) {
                Text("No chapters in this box", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            } else {
                chapters.take(10).forEach { ch ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onOpenChapter(ch) }
                            .padding(vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(ch.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        Text(
                            bookById[ch.bookId]?.subject ?: "",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EnergyTimePickerDialog(
    chapters: List<Chapter>,
    onSelectChapter: (Chapter) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedEnergy by remember { mutableStateOf(EnergyLevel.MEDIUM) }
    var maxPages by remember { mutableStateOf(20) }

    val candidates = remember(chapters, selectedEnergy, maxPages) {
        chapters.filter {
            it.status != ChapterStatus.MASTERED &&
                it.energyLevel == selectedEnergy &&
                it.pageCount <= maxPages
        }.take(5)
    }

    ReviseUnifiedDialog(
        title = "What Should I Study Now?",
        subtitle = "Pick your current energy and available time",
        icon = Icons.Default.Bolt,
        onDismiss = onDismiss,
        dismissLabel = "Close"
    ) {
        Text("Energy Level", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            EnergyLevel.entries.forEach { level ->
                FilterChip(
                    selected = selectedEnergy == level,
                    onClick = { selectedEnergy = level },
                    label = { Text(level.label) }
                )
            }
        }
        Text("Available Time Block", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.padding(vertical = 6.dp)) {
            listOf(15 to "15m (<=15p)", 30 to "30m (<=30p)", 999 to "60m+ (Any)").forEach { (pgs, lbl) ->
                FilterChip(
                    selected = maxPages == pgs,
                    onClick = { maxPages = pgs },
                    label = { Text(lbl) }
                )
            }
        }
        Spacer(Modifier.height(8.dp))
        if (candidates.isEmpty()) {
            Text("No matching chapters found — try Medium energy or larger time block.", style = MaterialTheme.typography.bodySmall)
        } else {
            candidates.forEach { ch ->
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                        .clickable { onSelectChapter(ch) },
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(ch.title, style = MaterialTheme.typography.titleSmall)
                            Text("${ch.pageCount} pages · ${ch.status.defaultLabel}", style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Open", color = MaterialTheme.colorScheme.primary, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}
