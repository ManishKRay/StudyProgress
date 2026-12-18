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
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.RestoreFromTrash
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.TableChart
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
import com.example.ui.components.StreakSummaryCard
import com.example.ui.theme.CharcoalBg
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
    var showAddMockDialog by remember { mutableStateOf(false) }
    var showCreateExamDialog by remember { mutableStateOf(false) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Analytics, Mocks & Exports", style = MaterialTheme.typography.titleLarge)
                OutlinedButton(onClick = onOpenSettings) {
                    Text("Settings & Sync")
                }
            }
        }

        // Tablet side-by-side Streak + 90-Day Heatmap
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

        // Milestone Badges
        if (state.settings.enableStreaks) {
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(modifier = Modifier.padding(14.dp)) {
                        Text("Milestone Badges", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
                                        Text("${days}d", style = MaterialTheme.typography.labelMedium.tabular())
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Detailed Exports & Shareable Progress Card
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Reports, Print Sheets & Share Logs", style = MaterialTheme.typography.titleSmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Button(
                            onClick = { viewModel.exportDetailedCsvAndShare() },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg),
                            modifier = Modifier.weight(1f).testTag("export_csv_btn")
                        ) {
                            Icon(Icons.Default.TableChart, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("10-Col CSV")
                        }
                        OutlinedButton(
                            onClick = { viewModel.exportDetailedPdfAndShare(printableChecklist = false) },
                            modifier = Modifier.weight(1f).testTag("export_pdf_btn")
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("PDF Report")
                        }
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(
                            onClick = { viewModel.exportDetailedPdfAndShare(printableChecklist = true) },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("A4 Wall Sheet")
                        }
                        OutlinedButton(
                            onClick = { viewModel.shareDailyProgressCard() },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Daily Card PNG")
                        }
                    }
                }
            }
        }

        // Revision Velocity, Subject Focus Time & Trouble List
        item {
            val totalLogs = state.revisionLogs.size.coerceAtLeast(1)
            val onTimeLogs = state.revisionLogs.count { it.wasOnTime }
            val onTimePct = if (state.revisionLogs.isEmpty()) 100 else (onTimeLogs * 100 / totalLogs)
            val bookById = state.books.associateBy { it.id }
            val subjectMinutes = state.chapters.groupBy { bookById[it.bookId]?.subject ?: "General" }
                .mapValues { (_, list) -> list.sumOf { it.focusSecondsSpent } / 60 }
            val troubleChapters = state.chapters.filter { it.resetToWeakCount > 0 }.sortedByDescending { it.resetToWeakCount }.take(5)

            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Revision Velocity & Trouble List", style = MaterialTheme.typography.titleSmall)
                    Text("On-time revisions: $onTimePct% (${state.revisionLogs.size} total logs)", style = MaterialTheme.typography.bodySmall.tabular())
                    LinearProgressIndicator(
                        progress = { onTimePct / 100f },
                        modifier = Modifier.fillMaxWidth().height(6.dp).clip(RoundedCornerShape(3.dp))
                    )
                    if (subjectMinutes.isNotEmpty()) {
                        Text("Focus Time by Subject:", style = MaterialTheme.typography.labelMedium)
                        subjectMinutes.forEach { (subj, mins) ->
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

        // Visual Revision Load Calendar (Next 14 Days)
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

        // Mock Test & PYQ Tracker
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
                            Text("Mock Tests & PYQ Accuracy", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                            OutlinedButton(onClick = { showAddMockDialog = true }) {
                                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Log Mock")
                            }
                        }
                        if (state.mockTests.isEmpty()) {
                            Text("Log mock scores against chapters. Scores < ${state.settings.mockThresholdDropPercent}% auto-drop chapters to Box 1 (Weak).", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        } else {
                            state.mockTests.take(5).forEach { m ->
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

        // Multi-Exam Profiles + Hall of Fame
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Exam Workspaces & Hall of Fame", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                        TextButton(onClick = { showCreateExamDialog = true }) { Text("+ New Exam") }
                    }
                    state.examProfiles.forEach { profile ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { if (!profile.isArchived) viewModel.switchExamProfile(profile.id) }
                                .padding(vertical = 4.dp)
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "${profile.name}${if (profile.isArchived) " (Archived)" else ""}",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = if (profile.id == state.activeExamProfile?.id) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                Text("Exam date: ${SpacedRepetitionEngine.formatEpochDayIso(profile.targetExamDateEpochDay)}", style = MaterialTheme.typography.bodySmall.tabular(), color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            if (!profile.isArchived && state.examProfiles.count { !it.isArchived } > 1) {
                                TextButton(onClick = { viewModel.archiveExamProfile(profile) }) {
                                    Icon(Icons.Default.Archive, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Archive")
                                }
                            }
                        }
                    }
                }
            }
        }

        // 30-Day Recycle Bin & Storage Cleanup
        item {
            Surface(
                shape = RoundedCornerShape(18.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "30-Day Recycle Bin (${state.recycleBinBooks.size + state.recycleBinChapters.size})",
                            style = MaterialTheme.typography.titleSmall,
                            modifier = Modifier.weight(1f)
                        )
                        TextButton(onClick = { viewModel.clearMasteredMediaStorage() }) {
                            Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Clean Mastered")
                        }
                    }
                    state.recycleBinBooks.forEach { b ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Book: ${b.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.restoreBookFromBin(b) }) {
                                Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Restore")
                            }
                        }
                    }
                    state.recycleBinChapters.forEach { ch ->
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("Ch: ${ch.title}", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                            TextButton(onClick = { viewModel.restoreChapterFromBin(ch) }) {
                                Icon(Icons.Default.RestoreFromTrash, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Restore")
                            }
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(48.dp)) }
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
        var name by remember { mutableStateOf("") }
        var daysLeft by remember { mutableStateOf("90") }
        ReviseUnifiedDialog(
            title = "New Exam Workspace",
            onDismiss = { showCreateExamDialog = false },
            confirmLabel = "Create",
            confirmEnabled = name.isNotBlank(),
            onConfirm = {
                val target = today + (daysLeft.toLongOrNull() ?: 90L)
                viewModel.createExamProfile(name.trim(), target, 1, 20)
                showCreateExamDialog = false
            }
        ) {
            OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Exam Name (e.g. UPSC Prelims, GATE)") }, singleLine = true, modifier = Modifier.fillMaxWidth())
            Spacer(Modifier.height(8.dp))
            OutlinedTextField(value = daysLeft, onValueChange = { daysLeft = it }, label = { Text("Days until Exam") }, singleLine = true, modifier = Modifier.fillMaxWidth())
        }
    }
}
