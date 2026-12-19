package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.Bolt
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Coffee
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.FilterList
import androidx.compose.material.icons.filled.FlashOn
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Inbox
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Shuffle
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Today
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.example.ui.components.TodayTargetCalendarCard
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

    val collapsed = remember(state.settings.todayCollapsedSections) {
        state.settings.todayCollapsedSections.toSet()
    }
    fun toggleSection(key: String) {
        viewModel.updateSettings { s ->
            val next = if (key in s.todayCollapsedSections) {
                s.todayCollapsedSections - key
            } else {
                s.todayCollapsedSections + key
            }
            s.copy(todayCollapsedSections = next)
        }
    }

    val calendarMinimized = "calendar" in collapsed
    val streakMinimized = "streak" in collapsed
    val scheduleMinimized = "schedule" in collapsed
    val dailyGoalMinimized = "daily_goal" in collapsed
    val filtersMinimized = "queue_filters" in collapsed
    val overdueExpanded = "overdue" !in collapsed
    val dueExpanded = "due" !in collapsed
    val upcomingExpanded = "upcoming" !in collapsed
    val parkingLotMinimized = "parking_lot" in collapsed

    var countdownExpanded by remember { mutableStateOf(false) }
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
    val totalPendingToday = state.overdueChapters.size + state.dueTodayChapters.size

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Compact Exam Countdown Banner (above the fold header)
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

            // One-tap Collapse All / Expand All toggle for a tidy Today tab
            item {
                val allCollapsibleKeys = listOf(
                    "daily_goal", "queue_filters", "overdue", "due", "upcoming", "schedule", "calendar", "streak", "parking_lot"
                )
                val mostlyCollapsed = allCollapsibleKeys.count { it in collapsed } >= 5
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            viewModel.updateSettings { s ->
                                s.copy(todayCollapsedSections = if (mostlyCollapsed) emptyList() else allCollapsibleKeys)
                            }
                        },
                        modifier = Modifier.testTag("today_collapse_expand_all_btn")
                    ) {
                        Icon(
                            if (mostlyCollapsed) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp)
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(if (mostlyCollapsed) "Expand All" else "Minimize All", maxLines = 1)
                    }
                }
            }

            // 2. Always-visible Today's Goal right below countdown (minimizable & remembered)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    val goalDone = todayActivity?.chaptersReadCount ?: 0
                    val goalTarget = state.activeExamProfile?.dailyGoalChapters ?: 1
                    CollapsibleTodayBar(
                        icon = Icons.Default.Star,
                        title = "Today's Goal",
                        badge = "$goalDone/$goalTarget ch",
                        accent = MaterialTheme.colorScheme.primary,
                        expanded = !dailyGoalMinimized,
                        onToggle = { toggleSection("daily_goal") },
                        testTag = "today_toggle_daily_goal"
                    )
                    AnimatedVisibility(
                        visible = !dailyGoalMinimized,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        DailyTargetGoalCard(
                            profile = state.activeExamProfile,
                            chapters = state.chapters,
                            todayActivity = todayActivity,
                            dueCount = totalPendingToday,
                            onEditGoal = { showEditGoalDialog = true }
                        )
                    }
                }
            }

            // 3. Empty State Hero right below Today's Goal when no books exist yet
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
                                    .height(156.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                                contentScale = ContentScale.Crop
                            )
                            Spacer(Modifier.height(14.dp))
                            Text("Start Your 1–4–7 Study System", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Add your first book manually, search online, or scan a Table of Contents to build your daily plan.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(12.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                Button(
                                    onClick = onGoToBooks,
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = CharcoalBg
                                    ),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Icon(Icons.Default.MenuBook, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text("Go to Books")
                                }
                                OutlinedButton(
                                    onClick = onGoToScan,
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text("Scan ToC")
                                }
                            }
                        }
                    }
                }
            } else {
                // 2. Primary Focal Point: Smart "What to Study Next" Action Card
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

                // 4. Action Queue Header + Minimizable Filter/Mode Chips
                item {
                    val activeFilterCount = listOf(
                        showLeitnerView,
                        state.settings.highYieldOnly,
                        state.settings.interleavedQueue,
                        state.settings.examWeekLockMode
                    ).count { it }
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Spacer(Modifier.height(2.dp))
                        TodaySectionLabel(
                            icon = Icons.Default.Today,
                            title = if (showLeitnerView) "Leitner Boxes" else "Today's Queue",
                            badge = if (showLeitnerView) null else if (totalPendingToday > 0) "$totalPendingToday due" else "All clear",
                            accent = if (state.overdueChapters.isNotEmpty()) StatusWeak else MaterialTheme.colorScheme.primary,
                            trailingAction = {
                                FilterChip(
                                    selected = !filtersMinimized || activeFilterCount > 0,
                                    onClick = { toggleSection("queue_filters") },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Default.FilterList,
                                            contentDescription = null,
                                            modifier = Modifier.size(15.dp)
                                        )
                                    },
                                    label = {
                                        Text(
                                            if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters",
                                            maxLines = 1
                                        )
                                    },
                                    modifier = Modifier.testTag("today_toggle_filters")
                                )
                            }
                        )
                        AnimatedVisibility(
                            visible = !filtersMinimized,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                FilterChip(
                                    selected = showLeitnerView,
                                    onClick = { showLeitnerView = !showLeitnerView },
                                    label = { Text("Leitner Boxes", maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Default.Inbox, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                FilterChip(
                                    selected = state.settings.highYieldOnly,
                                    onClick = { viewModel.updateSettings { it.copy(highYieldOnly = !it.highYieldOnly) } },
                                    label = { Text("High-Yield", maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Default.Star, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                FilterChip(
                                    selected = state.settings.interleavedQueue,
                                    onClick = { viewModel.updateSettings { it.copy(interleavedQueue = !it.interleavedQueue) } },
                                    label = { Text("Shuffle", maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Default.Shuffle, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                FilterChip(
                                    selected = state.settings.examWeekLockMode,
                                    onClick = { viewModel.updateSettings { it.copy(examWeekLockMode = !it.examWeekLockMode) } },
                                    label = { Text("Exam Lock", maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Default.Lock, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { showQuickReview = true },
                                    label = { Text("5-Min Cram", maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Default.FlashOn, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                FilterChip(
                                    selected = false,
                                    onClick = { showEnergyPicker = true },
                                    label = { Text("What Now?", maxLines = 1) },
                                    leadingIcon = { Icon(Icons.Default.Psychology, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                )
                                if (state.settings.enableNovelsSection && state.novels.isNotEmpty() && !state.settings.examWeekLockMode) {
                                    FilterChip(
                                        selected = false,
                                        onClick = { viewModel.startBreakMode(state.novels.first().id, 12) },
                                        label = { Text("Break", maxLines = 1) },
                                        leadingIcon = { Icon(Icons.Default.Coffee, contentDescription = null, modifier = Modifier.size(16.dp)) }
                                    )
                                }
                            }
                        }
                    }
                }

                // 5. Queue Body (Leitner 3-Box OR Overdue + Due Today + Upcoming)
                if (showLeitnerView) {
                    val box1 = state.chapters.filter { it.isWeakPinned || it.lastConfidence == ConfidenceLevel.WEAK }
                    val box2 = state.chapters.filter { !it.isWeakPinned && it.lastConfidence == ConfidenceLevel.SHAKY }
                    val box3 = state.chapters.filter { !it.isWeakPinned && (it.lastConfidence == ConfidenceLevel.STRONG || it.status == ChapterStatus.MASTERED) }

                    item { LeitnerBoxSection("Box 1 · Weak (Day 1 Focus)", box1, StatusWeak, bookById, onOpenChapter) }
                    item { LeitnerBoxSection("Box 2 · Shaky (Day 4)", box2, StatusDueToday, bookById, onOpenChapter) }
                    item { LeitnerBoxSection("Box 3 · Strong (Day 7+ / Mastered)", box3, StatusStrong, bookById, onOpenChapter) }
                } else {
                    if (state.overdueChapters.isNotEmpty()) {
                        item {
                            AccordionSectionHeader(
                                title = "Overdue & Due Now (${state.overdueChapters.size})",
                                accentColor = StatusWeak,
                                expanded = overdueExpanded,
                                onToggle = { toggleSection("overdue") },
                                trailingAction = {
                                    Row {
                                        TextButton(onClick = { viewModel.smartCatchUp() }) { Text("Catch-Up", maxLines = 1) }
                                        TextButton(onClick = { viewModel.overwhelmedReset() }) { Text("Reset?", maxLines = 1) }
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

                    item {
                        AccordionSectionHeader(
                            title = "Due Today (${state.dueTodayChapters.size})",
                            accentColor = StatusDueToday,
                            expanded = dueExpanded,
                            onToggle = { toggleSection("due") }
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
                                    Row(
                                        modifier = Modifier.padding(14.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("No 1–4–7 revisions due today", style = MaterialTheme.typography.titleSmall)
                                            Spacer(Modifier.height(2.dp))
                                            Text(
                                                text = if (nextToRead != null) "Next up: ${nextToRead.title}" else "All chapters are caught up!",
                                                style = MaterialTheme.typography.bodySmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 2,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                        if (nextToRead != null) {
                                            Button(
                                                onClick = { onOpenChapter(nextToRead) },
                                                shape = RoundedCornerShape(12.dp),
                                                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg)
                                            ) {
                                                Text("Open", maxLines = 1)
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

                    if (state.upcomingChapters.isNotEmpty()) {
                        item {
                            AccordionSectionHeader(
                                title = "Upcoming (${state.upcomingChapters.size})",
                                accentColor = MaterialTheme.colorScheme.primary,
                                expanded = upcomingExpanded,
                                onToggle = { toggleSection("upcoming") }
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
            }

            // 6. Clean Balanced 2-Column Schedule & Alarms Section (minimizable & remembered)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.height(2.dp))
                    CollapsibleTodayBar(
                        icon = Icons.Default.Alarm,
                        title = "Schedule & Alarms",
                        badge = if (state.settings.enableRevisionAlarms) "%02d:%02d".format(state.settings.alarmHour, state.settings.alarmMinute) else "Off",
                        accent = MaterialTheme.colorScheme.primary,
                        expanded = !scheduleMinimized,
                        onToggle = { toggleSection("schedule") },
                        testTag = "today_toggle_schedule"
                    )
                    AnimatedVisibility(
                        visible = !scheduleMinimized,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.72f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showTimetableDialog = true }
                                        .testTag("open_timetable_alarm_btn")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.16f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.Alarm, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Daily Alarms", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = if (state.settings.enableRevisionAlarms) "%02d:%02d active".format(state.settings.alarmHour, state.settings.alarmMinute) else "Alarms off",
                                                style = MaterialTheme.typography.labelSmall.tabular(),
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }

                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = StatusDueToday.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, StatusDueToday.copy(alpha = 0.45f)),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable { showWeeklyGridDialog = true }
                                        .testTag("open_weekly_grid_chip")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(CircleShape)
                                                .background(StatusDueToday.copy(alpha = 0.2f)),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(Icons.Default.GridView, contentDescription = null, tint = StatusDueToday, modifier = Modifier.size(18.dp))
                                        }
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text("Weekly Grid", style = MaterialTheme.typography.labelLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(
                                                text = if (state.settings.weeklyTimetable.isNotEmpty()) "${state.settings.weeklyTimetable.size} slots synced" else "Set timetable",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            val enabledBlocks = state.studyBlocks
                                .filter { it.isEnabled }
                                .sortedWith(compareBy({ it.startHour }, { it.startMinute }))
                            if (enabledBlocks.isNotEmpty()) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    enabledBlocks.forEach { blk ->
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                            modifier = Modifier.clickable { showTimetableDialog = true }
                                        ) {
                                            Row(
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                                            ) {
                                                Text(
                                                    text = "%02d:%02d".format(blk.startHour, blk.startMinute),
                                                    style = MaterialTheme.typography.labelMedium.tabular(),
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Text(blk.label, style = MaterialTheme.typography.bodySmall, maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 7. Minimizable Calendar (minimized by default & remembered)
            item {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Spacer(Modifier.height(2.dp))
                    CollapsibleTodayBar(
                        icon = Icons.Default.CalendarMonth,
                        title = "Target Calendar",
                        badge = if (totalPendingToday > 0) "$totalPendingToday pending" else "On track",
                        accent = MaterialTheme.colorScheme.primary,
                        expanded = !calendarMinimized,
                        onToggle = { toggleSection("calendar") },
                        testTag = "today_toggle_calendar"
                    )
                    AnimatedVisibility(
                        visible = !calendarMinimized,
                        enter = expandVertically() + fadeIn(),
                        exit = shrinkVertically() + fadeOut()
                    ) {
                        TodayTargetCalendarCard(
                            activityDays = state.activityDays,
                            chapters = state.chapters,
                            unfinishedCount = totalPendingToday,
                            onShiftToTomorrow = { viewModel.shiftUnfinishedToTomorrow() },
                            onShiftToSunday = { viewModel.shiftUnfinishedToNextSunday() }
                        )
                    }
                }
            }

            // 8. Minimizable Streak & Consistency Card (remembered)
            if (state.settings.enableStreaks) {
                item {
                    val unreadCount = state.chapters.count { it.status == ChapterStatus.UNREAD || it.status == ChapterStatus.READING }
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CollapsibleTodayBar(
                            icon = Icons.Default.LocalFireDepartment,
                            title = "Streak & Consistency",
                            badge = "${maxOf(state.streakSummary.readingStreak, state.streakSummary.revisionStreak)}d streak",
                            accent = StatusDueToday,
                            expanded = !streakMinimized,
                            onToggle = { toggleSection("streak") },
                            testTag = "today_toggle_streak"
                        )
                        AnimatedVisibility(
                            visible = !streakMinimized,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            StreakSummaryCard(
                                streak = state.streakSummary,
                                todayActivity = todayActivity,
                                dueCount = totalPendingToday,
                                readLeftCount = unreadCount,
                                onToggleRestDay = { viewModel.toggleRestDayToday() }
                            )
                        }
                    }
                }
            }

            // 9. Minimizable Parking Lot Distraction Catcher List (only when items exist)
            val unresolvedNotes = state.parkingLotNotes.filter { !it.isResolved }
            if (unresolvedNotes.isNotEmpty()) {
                item {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        CollapsibleTodayBar(
                            icon = Icons.Default.Inbox,
                            title = "Parking Lot",
                            badge = "${unresolvedNotes.size} saved",
                            accent = MaterialTheme.colorScheme.secondary,
                            expanded = !parkingLotMinimized,
                            onToggle = { toggleSection("parking_lot") },
                            testTag = "today_toggle_parking_lot"
                        )
                        AnimatedVisibility(
                            visible = !parkingLotMinimized,
                            enter = expandVertically() + fadeIn(),
                            exit = shrinkVertically() + fadeOut()
                        ) {
                            Surface(
                                shape = RoundedCornerShape(16.dp),
                                color = MaterialTheme.colorScheme.surface,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(14.dp)) {
                                    unresolvedNotes.take(5).forEach { note ->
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
                }
            }

            item { Spacer(Modifier.height(28.dp)) }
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
        val bookSubjects = remember(state.books) {
            state.books.map { it.subject.trim() }.filter { it.isNotBlank() }.distinct().sorted()
        }
        WeeklyTimetableEditorDialog(
            initialRows = state.settings.weeklyTimetable,
            availableBookSubjects = bookSubjects,
            onSaveAll = { rows -> viewModel.saveWeeklyTimetable(rows) },
            onDismiss = { showWeeklyGridDialog = false }
        )
    }
}

@Composable
private fun TodaySectionLabel(
    icon: ImageVector,
    title: String,
    badge: String?,
    accent: androidx.compose.ui.graphics.Color,
    expanded: Boolean? = null,
    onToggle: (() -> Unit)? = null,
    toggleTag: String? = null,
    trailingAction: (@Composable () -> Unit)? = null
) {
    val rowMod = if (onToggle != null) {
        Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onToggle)
            .let { if (toggleTag != null) it.testTag(toggleTag) else it }
    } else {
        Modifier.fillMaxWidth()
    }
    Row(
        modifier = rowMod,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        if (!badge.isNullOrBlank()) {
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.14f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = accent,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
        }
        trailingAction?.invoke()
        if (onToggle != null && expanded != null) {
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Minimize $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun CollapsibleTodayBar(
    icon: ImageVector,
    title: String,
    badge: String,
    accent: androidx.compose.ui.graphics.Color,
    expanded: Boolean,
    onToggle: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            if (expanded) accent.copy(alpha = 0.45f) else MaterialTheme.colorScheme.outline
        ),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.14f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(icon, contentDescription = null, tint = accent, modifier = Modifier.size(16.dp))
            }
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Surface(
                shape = RoundedCornerShape(8.dp),
                color = accent.copy(alpha = 0.12f)
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = accent,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                )
            }
            IconButton(onClick = onToggle) {
                Icon(
                    imageVector = if (expanded) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                    contentDescription = if (expanded) "Minimize $title" else "Expand $title",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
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
            .padding(vertical = 2.dp),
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
