package com.example.ui.screens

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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.material.icons.filled.DeleteForever
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.data.model.PyqFrequency
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.StudyUiState
import com.example.ui.StudyViewModel
import com.example.ui.components.ActivityHeatmap90Days
import com.example.ui.components.FocusAnalyticsCard
import com.example.ui.components.StreakSummaryCard
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseConfirmDialog
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular

@Composable
fun StatsScreen(
    state: StudyUiState,
    viewModel: StudyViewModel,
    onOpenSettings: () -> Unit
) {
    val today = SpacedRepetitionEngine.todayEpochDay()
    val todayActivity = remember(state.activityDays, today) { state.activityDays.firstOrNull { it.epochDay == today } }
    val activeProfile = state.activeExamProfile
    val activeBookIds = remember(state.books) { state.books.map { it.id }.toSet() }
    val scopedLogs = remember(state.revisionLogs, activeBookIds) {
        state.revisionLogs.filter { it.bookId in activeBookIds }
    }
    val scopedMocks = remember(state.mockTests, activeProfile?.id) {
        if (activeProfile == null) state.mockTests
        else state.mockTests.filter { it.examProfileId == activeProfile.id }
    }
    var showAddMockDialog by remember { mutableStateOf(false) }
    var showEmptyBinConfirm by remember { mutableStateOf(false) }
    var showCreateExamDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 1. Clean Header + Quick Settings Button
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Stats & Exams", style = MaterialTheme.typography.titleLarge)
                    Text(
                        activeProfile?.let { "Showing stats for ${it.name}" } ?: "Overview of your study progress",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                OutlinedButton(
                    onClick = onOpenSettings,
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    Text("Settings", maxLines = 1)
                }
            }
        }

        // 2. Active Exam Switcher Chips (always visible right at the top!)
        item {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                state.examProfiles.filter { !it.isArchived }.forEach { profile ->
                    val isSelected = profile.id == activeProfile?.id
                    FilterChip(
                        selected = isSelected,
                        onClick = { viewModel.switchExamProfile(profile.id) },
                        label = { Text(profile.name, maxLines = 1) },
                        modifier = Modifier.testTag("stats_exam_chip_${profile.id}")
                    )
                }
                FilterChip(
                    selected = false,
                    onClick = { showCreateExamDialog = true },
                    leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) },
                    label = { Text("New Exam", maxLines = 1) },
                    modifier = Modifier.testTag("stats_add_exam_chip")
                )
            }
        }

        // 3. Active Exam KPI Snapshot Card (100% scoped to selected exam!)
        item {
            val totalCh = state.chapters.size
            val masteredCh = state.chapters.count { it.status == com.example.data.model.ChapterStatus.MASTERED }
            val dueNow = state.dueTodayChapters.size + state.overdueChapters.size
            val onTimePct = if (scopedLogs.isEmpty()) 100 else (scopedLogs.count { it.wasOnTime } * 100 / scopedLogs.size)
            val daysLeft = activeProfile?.let { (it.targetExamDateEpochDay - today).coerceAtLeast(0L) }
            val masteredPct = if (totalCh == 0) 0 else (masteredCh * 100 / totalCh)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(activeProfile?.name ?: "Primary Exam", style = MaterialTheme.typography.titleMedium)
                            if (activeProfile != null) {
                                Text(
                                    "Target: ${SpacedRepetitionEngine.formatEpochDay(activeProfile.targetExamDateEpochDay, "d MMM yyyy")}",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        if (daysLeft != null) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    text = "${daysLeft}d left",
                                    style = MaterialTheme.typography.labelLarge.tabular(),
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StatsKpiTile("Books", "${state.books.size}", Modifier.weight(1f))
                        StatsKpiTile("Mastered", "$masteredCh/$totalCh", Modifier.weight(1f), highlight = masteredPct >= 80)
                        StatsKpiTile("Due", "$dueNow", Modifier.weight(1f), warn = dueNow > 0)
                        StatsKpiTile("On-Time", "$onTimePct%", Modifier.weight(1f))
                    }

                    LinearProgressIndicator(
                        progress = { if (totalCh == 0) 0f else masteredCh.toFloat() / totalCh },
                        modifier = Modifier.fillMaxWidth().height(7.dp).clip(RoundedCornerShape(4.dp))
                    )
                    Text(
                        "$masteredPct% chapters mastered in ${activeProfile?.name ?: "this exam"}",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 3b. Focus & Pomodoro 7-Day Bar Chart + Subject Breakdown
        item {
            FocusAnalyticsCard(
                todayEpochDay = today,
                logs = state.settings.pomodoroLogs,
                activityDays = state.activityDays
            )
        }

        // 4. Tablet side-by-side Streak + Optional 90-Day Heatmap
        if (state.settings.enableStreaks || state.settings.enableHeatmap) {
            item {
                BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                    val isWide = maxWidth >= 680.dp
                    if (isWide) {
                        Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                            if (state.settings.enableStreaks) {
                                Box(modifier = Modifier.weight(1f)) {
                                    StreakSummaryCard(
                                        streak = state.streakSummary,
                                        todayActivity = todayActivity,
                                        dueCount = state.dueTodayChapters.size,
                                        readLeftCount = state.chapters.count { it.status.stepOrder <= 1 },
                                        onToggleRestDay = { viewModel.toggleRestDayToday() }
                                    )
                                }
                            }
                            if (state.settings.enableHeatmap) {
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    ActivityHeatmap90Days(state.activityDays, modifier = Modifier.padding(16.dp))
                                }
                            }
                        }
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            if (state.settings.enableStreaks) {
                                StreakSummaryCard(
                                    streak = state.streakSummary,
                                    todayActivity = todayActivity,
                                    dueCount = state.dueTodayChapters.size,
                                    readLeftCount = state.chapters.count { it.status.stepOrder <= 1 },
                                    onToggleRestDay = { viewModel.toggleRestDayToday() }
                                )
                            }
                            if (state.settings.enableHeatmap) {
                                Surface(
                                    modifier = Modifier.fillMaxWidth(),
                                    shape = RoundedCornerShape(18.dp),
                                    color = MaterialTheme.colorScheme.surface,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    ActivityHeatmap90Days(state.activityDays, modifier = Modifier.padding(16.dp))
                                }
                            }
                        }
                    }
                }
            }
        }

        // 5. Milestone Badges (scroll-safe)
        if (state.settings.enableStreaks) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Streak Milestones", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(7, 14, 30, 60, 100).forEach { days ->
                                val unlocked = days in state.streakSummary.earnedMilestones
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (unlocked) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Icon(
                                            Icons.Default.EmojiEvents,
                                            contentDescription = null,
                                            tint = if (unlocked) StatusDueToday else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(Modifier.width(4.dp))
                                        Text("${days}d", style = MaterialTheme.typography.labelMedium.tabular(), maxLines = 1)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 6. Visual Revision Load Calendar (Next 14 Days — scoped to active exam!)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Upcoming 14-Day Revision Load", style = MaterialTheme.typography.titleSmall)
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (offset in 0..13) {
                            val day = today + offset
                            val count = state.chapters.count { it.nextRevisionAtEpochDay == day }
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (count > 0) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant
                            ) {
                                Column(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Text(SpacedRepetitionEngine.formatEpochDayDayMonth(day), style = MaterialTheme.typography.labelSmall.tabular())
                                    Text("$count", style = MaterialTheme.typography.titleMedium.tabular(), color = if (count > 0) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    }
                }
            }
        }

        // 7. Subject Focus Time, Velocity & Trouble List (scoped to active exam!)
        item {
            val totalLogs = scopedLogs.size.coerceAtLeast(1)
            val onTimeLogs = scopedLogs.count { it.wasOnTime }
            val onTimePct = if (scopedLogs.isEmpty()) 100 else (onTimeLogs * 100 / totalLogs)
            val bookById = state.books.associateBy { it.id }
            val subjectMinutes = state.chapters.groupBy { bookById[it.bookId]?.subject?.ifBlank { "General" } ?: "General" }
                .mapValues { (_, list) -> list.sumOf { it.focusSecondsSpent } / 60 }
            val troubleChapters = state.chapters.filter { it.resetToWeakCount > 0 }.sortedByDescending { it.resetToWeakCount }.take(5)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Velocity & Subject Focus", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "On-time revisions: $onTimePct% (${scopedLogs.size} logs in this exam)",
                        style = MaterialTheme.typography.bodySmall.tabular()
                    )
                    LinearProgressIndicator(
                        progress = { onTimePct / 100f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                    )
                    if (subjectMinutes.isNotEmpty()) {
                        Text("Focus Time by Subject:", style = MaterialTheme.typography.labelMedium)
                        subjectMinutes.entries.sortedByDescending { it.value }.forEach { (subj, mins) ->
                            Text("• $subj: ${mins}m", style = MaterialTheme.typography.bodySmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    if (troubleChapters.isNotEmpty()) {
                        Text("Trouble List (Repeatedly Weak):", style = MaterialTheme.typography.labelMedium, color = StatusWeak)
                        troubleChapters.forEach { ch ->
                            Text("• ${ch.title} (${ch.resetToWeakCount} resets)", style = MaterialTheme.typography.bodySmall, color = StatusWeak)
                        }
                    }
                }
            }
        }

        // 8. Mock Test & PYQ Tracker (scoped to active exam!)
        if (state.settings.enableMockTests) {
            item {
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Mock Tests (${activeProfile?.name ?: "Exam"})", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { showAddMockDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Log Mock", maxLines = 1)
                            }
                        }
                        if (scopedMocks.isEmpty()) {
                            Text("Log mock scores against chapters. Scores < ${state.settings.mockThresholdDropPercent}% auto-drop chapters to Box 1 (Weak).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            scopedMocks.take(5).forEach { m ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Text("${m.title} (${m.subject})", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                    Text(
                                        "${m.scorePercent}%",
                                        style = MaterialTheme.typography.labelLarge.tabular(),
                                        color = if (m.scorePercent < state.settings.mockThresholdDropPercent) StatusWeak else StatusMastered
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 9. Reports & Exports (clean 2×2 buttons)
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Reports & Exports", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.exportDetailedCsvAndShare() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg),
                            modifier = Modifier.weight(1f).testTag("export_csv_btn")
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("CSV", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.exportDetailedPdfAndShare(printableChecklist = false) },
                            modifier = Modifier.weight(1f).testTag("export_pdf_btn")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF", maxLines = 1)
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.exportDetailedPdfAndShare(printableChecklist = true) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Wall Sheet", maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = { viewModel.shareDailyProgressCard() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Daily Card", maxLines = 1)
                        }
                    }
                }
            }
        }

        // 30-Day Recycle Bin & Storage Cleanup (Minimizable)
        item {
            val totalBinItems = state.recycleBinBooks.size + state.recycleBinChapters.size
            val binMinimized = "stats_recycle_bin" in state.settings.minimizedSettingsSections
            fun toggleBinMinimized() {
                viewModel.updateSettings { s ->
                    val next = if (binMinimized) s.minimizedSettingsSections - "stats_recycle_bin"
                    else s.minimizedSettingsSections + "stats_recycle_bin"
                    s.copy(minimizedSettingsSections = next)
                }
            }
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { toggleBinMinimized() }
                    ) {
                        Text(
                            "30-Day Recycle Bin ($totalBinItems)",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            onClick = { toggleBinMinimized() },
                            modifier = Modifier.testTag("stats_recycle_bin_minimize_btn")
                        ) {
                            Icon(
                                imageVector = if (binMinimized) Icons.Default.ExpandMore else Icons.Default.ExpandLess,
                                contentDescription = if (binMinimized) "Expand Recycle Bin" else "Minimize Recycle Bin",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    AnimatedVisibility(visible = !binMinimized) {
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.End,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                TextButton(onClick = { viewModel.clearMasteredMediaStorage() }) {
                                    Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Clean Media", maxLines = 1)
                                }
                            }
                            if (totalBinItems == 0) {
                                Text(
                                    "Recycle Bin is empty. Deleted books and chapters stay here for 30 days.",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            } else {
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                                    OutlinedButton(
                                        onClick = { viewModel.restoreAllFromRecycleBin() },
                                        modifier = Modifier.weight(1f).testTag("stats_restore_all_bin_btn")
                                    ) {
                                        Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Restore All", maxLines = 1)
                                    }
                                    OutlinedButton(
                                        onClick = { showEmptyBinConfirm = true },
                                        border = BorderStroke(1.dp, StatusWeak.copy(alpha = 0.7f)),
                                        modifier = Modifier.weight(1f).testTag("stats_empty_bin_btn")
                                    ) {
                                        Icon(Icons.Default.DeleteForever, contentDescription = null, tint = StatusWeak, modifier = Modifier.size(16.dp))
                                        Spacer(Modifier.width(4.dp))
                                        Text("Empty Bin", color = StatusWeak, maxLines = 1)
                                    }
                                }

                                state.recycleBinBooks.forEach { b ->
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text("Book: ${b.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        TextButton(onClick = { viewModel.restoreBookFromBin(b) }) {
                                            Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("Restore", maxLines = 1)
                                        }
                                        IconButton(onClick = { viewModel.permanentlyDeleteBook(b) }) {
                                            Icon(Icons.Default.DeleteForever, contentDescription = "Delete book permanently", tint = StatusWeak, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                                state.recycleBinChapters.forEach { ch ->
                                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                        Text("Ch: ${ch.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                                        TextButton(onClick = { viewModel.restoreChapterFromBin(ch) }) {
                                            Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Text("Restore", maxLines = 1)
                                        }
                                        IconButton(onClick = { viewModel.permanentlyDeleteChapter(ch) }) {
                                            Icon(Icons.Default.DeleteForever, contentDescription = "Delete chapter permanently", tint = StatusWeak, modifier = Modifier.size(18.dp))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(48.dp)) }
    }

    if (showEmptyBinConfirm) {
        val count = state.recycleBinBooks.size + state.recycleBinChapters.size
        ReviseConfirmDialog(
            title = "Empty Recycle Bin?",
            message = "This will permanently delete all $count items in the Recycle Bin. This cannot be undone.",
            confirmLabel = "Empty Bin",
            destructive = true,
            onConfirm = { viewModel.emptyRecycleBin() },
            onDismiss = { showEmptyBinConfirm = false }
        )
    }

    if (showAddMockDialog) {
        var title by remember { mutableStateOf("") }
        var subject by remember { mutableStateOf("") }
        var score by remember { mutableStateOf("65") }
        var notes by remember { mutableStateOf("") }
        var pyqWeight by remember { mutableStateOf(PyqFrequency.HIGH) }
        var selectedChapters by remember { mutableStateOf(setOf<String>()) }

        ReviseUnifiedDialog(
            title = "Log Mock Test / PYQ Set",
            subtitle = "Scores below ${state.settings.mockThresholdDropPercent}% auto-reset linked chapters to Box 1",
            onDismiss = { showAddMockDialog = false },
            confirmLabel = "Save Mock",
            confirmEnabled = title.isNotBlank(),
            onConfirm = {
                viewModel.addMockTest(title.trim(), subject.trim(), score.toIntOrNull() ?: 65, pyqWeight, selectedChapters.toList(), notes)
                showAddMockDialog = false
            }
        ) {
            OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Mock Name *") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(6.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(value = subject, onValueChange = { subject = it }, label = { Text("Subject") }, singleLine = true, modifier = Modifier.weight(1f))
                OutlinedTextField(value = score, onValueChange = { score = it }, label = { Text("Score %") }, singleLine = true, modifier = Modifier.weight(1f))
            }
            Spacer(Modifier.height(8.dp))
            Text("Linked Chapters (${selectedChapters.size}):", style = MaterialTheme.typography.labelMedium)
            Row(modifier = Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                state.chapters.take(12).forEach { ch ->
                    FilterChip(
                        selected = ch.id in selectedChapters,
                        onClick = {
                            selectedChapters = if (ch.id in selectedChapters) selectedChapters - ch.id else selectedChapters + ch.id
                        },
                        label = { Text(ch.title.take(18)) }
                    )
                }
            }
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(value = notes, onValueChange = { notes = it }, label = { Text("Analysis Notes") }, modifier = Modifier.fillMaxWidth())
        }
    }

    if (showCreateExamDialog) {
        val ctx = androidx.compose.ui.platform.LocalContext.current
        var name by remember { mutableStateOf("") }
        var targetEpochDay by remember { mutableStateOf(today + 90L) }
        val daysLeft = (targetEpochDay - today).coerceAtLeast(1L)
        ReviseUnifiedDialog(
            title = "New Exam Workspace",
            subtitle = "Choose your target examination date",
            onDismiss = { showCreateExamDialog = false },
            confirmLabel = "Create",
            confirmEnabled = name.isNotBlank(),
            onConfirm = {
                viewModel.createExamProfile(name.trim(), targetEpochDay, 1, 20)
                showCreateExamDialog = false
            }
        ) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exam Name (e.g. UPSC Prelims, GATE)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedButton(
                onClick = {
                    com.example.ui.components.openEpochDayDatePicker(ctx, targetEpochDay) { picked ->
                        targetEpochDay = picked.coerceAtLeast(today + 1L)
                    }
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("new_exam_date_picker_btn")
            ) {
                Text(
                    text = "Exam Date: ${SpacedRepetitionEngine.formatEpochDay(targetEpochDay, "d MMM yyyy")} · ${daysLeft}d left",
                    style = MaterialTheme.typography.labelLarge.tabular(),
                    maxLines = 1
                )
            }
        }
    }
}

@Composable
private fun StatsKpiTile(
    label: String,
    value: String,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    warn: Boolean = false
) {
    val accent = when {
        highlight -> StatusMastered
        warn -> StatusWeak
        else -> MaterialTheme.colorScheme.onSurface
    }
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.tabular(),
                color = accent,
                maxLines = 1
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }
    }
}
