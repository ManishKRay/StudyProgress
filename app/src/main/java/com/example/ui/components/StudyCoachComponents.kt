package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Flag
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.TrackChanges
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.ExamProfile
import com.example.data.model.StudyActivityDay
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.StudyUiState
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusReading
import com.example.ui.theme.StatusStrong
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import kotlin.math.ceil

data class StudyRecommendation(
    val chapter: Chapter,
    val book: Book?,
    val badge: String,
    val reason: String,
    val accentColor: Color,
    val isRevision: Boolean
)

fun computeStudyRecommendation(state: StudyUiState): StudyRecommendation? {
    val bookById = state.books.associateBy { it.id }
    val today = SpacedRepetitionEngine.todayEpochDay()

    // 1. Weak-pinned or overdue revision takes highest priority
    val urgentOverdue = state.overdueChapters.sortedWith(
        compareByDescending<Chapter> { it.isWeakPinned }
            .thenByDescending { it.isHighYield }
            .thenBy { it.nextRevisionAtEpochDay ?: Long.MAX_VALUE }
    ).firstOrNull()
    if (urgentOverdue != null) {
        val daysLate = urgentOverdue.nextRevisionAtEpochDay?.let { (today - it).coerceAtLeast(1) } ?: 1
        val badge = if (urgentOverdue.isWeakPinned) "Weak Focus" else "Overdue ${daysLate}d"
        val reason = if (urgentOverdue.isWeakPinned) {
            "Pinned weak — quick Day 1 recall keeps it fresh"
        } else {
            "${urgentOverdue.status.defaultLabel} is ${daysLate}d late — clear first to stay on track"
        }
        return StudyRecommendation(
            chapter = urgentOverdue,
            book = bookById[urgentOverdue.bookId],
            badge = badge,
            reason = reason,
            accentColor = StatusWeak,
            isRevision = true
        )
    }

    // 2. Due today 1–4–7 revision
    val dueToday = state.dueTodayChapters.sortedWith(
        compareByDescending<Chapter> { it.isHighYield }
            .thenBy { it.orderIndex }
    ).firstOrNull()
    if (dueToday != null) {
        return StudyRecommendation(
            chapter = dueToday,
            book = bookById[dueToday.bookId],
            badge = "Due Today",
            reason = "Scheduled ${dueToday.status.defaultLabel} review · locks in memory",
            accentColor = StatusDueToday,
            isRevision = true
        )
    }

    // 3. Continue an in-progress (Reading) chapter
    val inProgress = state.chapters
        .filter { it.status == ChapterStatus.READING }
        .sortedWith(
            compareByDescending<Chapter> { it.isHighYield }
                .thenBy { it.orderIndex }
        )
        .firstOrNull()
    if (inProgress != null) {
        return StudyRecommendation(
            chapter = inProgress,
            book = bookById[inProgress.bookId],
            badge = "Continue Reading",
            reason = "In progress · finish reading to schedule Day 1 revision",
            accentColor = StatusReading,
            isRevision = false
        )
    }

    // 4. Pick the smartest next Unread chapter (prioritize behind-pace books, then tightest deadline, then High-Yield)
    val chaptersByBook = state.chapters.groupBy { it.bookId }
    val paceByBook = state.books.associateWith { b ->
        SpacedRepetitionEngine.estimateBookPace(b, chaptersByBook[b.id].orEmpty(), today)
    }
    val nextUnread = state.chapters
        .filter { it.status == ChapterStatus.UNREAD }
        .sortedWith(
            compareByDescending<Chapter> { paceByBook[bookById[it.bookId]]?.isBehind == true }
                .thenByDescending { it.isHighYield }
                .thenBy { bookById[it.bookId]?.deadlineEpochDay ?: Long.MAX_VALUE }
                .thenBy { it.orderIndex }
                .thenBy { it.startPage }
        )
        .firstOrNull()
    if (nextUnread != null) {
        val book = bookById[nextUnread.bookId]
        val pace = book?.let { paceByBook[it] }
        val reason = when {
            pace != null && pace.isBehind -> "Book behind schedule · need %.1f ch/day".format(pace.chaptersPerDayNeeded)
            nextUnread.isHighYield -> "High-Yield chapter · best impact toward exam goal"
            pace != null && book.deadlineEpochDay != null -> "Next in sequence · %.1f ch/day pace to finish on time".format(pace.chaptersPerDayNeeded)
            else -> "Next chapter in sequence · ${nextUnread.pageCount} pages"
        }
        return StudyRecommendation(
            chapter = nextUnread,
            book = book,
            badge = "Up Next",
            reason = reason,
            accentColor = StatusStrong,
            isRevision = false
        )
    }

    return null
}

@Composable
fun StudyCoachCard(
    recommendation: StudyRecommendation?,
    bookChapters: List<Chapter> = emptyList(),
    onOpenChapter: (Chapter) -> Unit,
    onEditChapter: (Chapter) -> Unit,
    onStartFocus: (Chapter) -> Unit,
    onPrimaryComplete: (Chapter, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    if (recommendation == null) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = RoundedCornerShape(18.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, StatusMastered.copy(alpha = 0.45f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, tint = StatusMastered)
                Column(modifier = Modifier.weight(1f)) {
                    Text("You're completely caught up!", style = MaterialTheme.typography.titleSmall, color = StatusMastered)
                    Text(
                        "Add another book or scan a Table of Contents to queue your next study target.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        return
    }

    val ch = recommendation.chapter
    val accent = recommendation.accentColor

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable { onOpenChapter(ch) }
            .testTag("study_coach_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, accent.copy(alpha = 0.55f))
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.Default.AutoAwesome,
                        contentDescription = null,
                        tint = accent,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "WHAT TO STUDY NEXT",
                        style = MaterialTheme.typography.labelSmall,
                        color = accent
                    )
                }
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = accent.copy(alpha = 0.16f)
                ) {
                    Text(
                        text = recommendation.badge,
                        style = MaterialTheme.typography.labelSmall,
                        color = accent,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = ch.title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = listOfNotNull(
                            recommendation.book?.title ?: "Study Book",
                            ch.pageRangeLabel.takeIf { it.isNotBlank() }
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(
                    onClick = { onEditChapter(ch) },
                    modifier = Modifier.testTag("coach_edit_chapter_btn")
                ) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit chapter name and details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Text(
                text = recommendation.reason,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Chapter progress bar + parent book completion indicator
            ChapterProgressBar(chapter = ch, showStageLabel = true)
            if (bookChapters.isNotEmpty()) {
                val bookDone = bookChapters.count { it.completedReadAt != null || it.status == ChapterStatus.MASTERED }
                val bookPct = bookChapters.sumOf { chapterProgressPercent(it) } / bookChapters.size
                Text(
                    text = "Book progress: $bookDone/${bookChapters.size} chapters read · $bookPct% overall",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Button(
                    onClick = { onPrimaryComplete(ch, recommendation.isRevision) },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("coach_complete_btn")
                ) {
                    Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(if (recommendation.isRevision) "Strong / Done" else "Mark Read")
                }
                OutlinedButton(
                    onClick = { onOpenChapter(ch) },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("coach_open_btn")
                ) {
                    Text("Open")
                }
                IconButton(
                    onClick = { onStartFocus(ch) },
                    modifier = Modifier.testTag("coach_focus_btn")
                ) {
                    Icon(
                        Icons.Default.PlayArrow,
                        contentDescription = "Start Focus Timer",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }
    }
}

@Composable
fun DailyTargetGoalCard(
    profile: ExamProfile?,
    chapters: List<Chapter>,
    todayActivity: StudyActivityDay?,
    dueCount: Int,
    onEditGoal: () -> Unit,
    modifier: Modifier = Modifier
) {
    if (profile == null) return

    val today = SpacedRepetitionEngine.todayEpochDay()
    val daysLeft = (profile.targetExamDateEpochDay - today).coerceAtLeast(1)
    val unreadChapters = chapters.filter { it.status == ChapterStatus.UNREAD || it.status == ChapterStatus.READING }
    val remChCount = unreadChapters.size
    val remPgCount = unreadChapters.sumOf { it.pageCount }

    val reqChPerDay = remChCount.toDouble() / daysLeft
    val reqPgPerDay = remPgCount.toDouble() / daysLeft

    val goalCh = profile.dailyGoalChapters.coerceAtLeast(1)
    val goalPg = profile.dailyGoalPages.coerceAtLeast(1)
    val doneCh = todayActivity?.chaptersReadCount ?: 0
    val donePg = todayActivity?.pagesReadCount ?: 0
    val doneRev = todayActivity?.revisionsDoneCount ?: 0
    val totalRevTarget = (doneRev + dueCount).coerceAtLeast(1)

    val chPct = (doneCh.toFloat() / goalCh).coerceIn(0f, 1f)
    val pgPct = (donePg.toFloat() / goalPg).coerceIn(0f, 1f)
    val revPct = (doneRev.toFloat() / totalRevTarget).coerceIn(0f, 1f)

    val targetMet = doneCh >= goalCh || donePg >= goalPg
    val behindRequiredPace = remChCount > 0 && (goalCh < ceil(reqChPerDay).toInt() && goalPg < ceil(reqPgPerDay).toInt())

    val statusLabel = when {
        targetMet -> "Goal Met"
        behindRequiredPace -> "Raise Pace"
        remChCount == 0 -> "Syllabus Read"
        else -> "On Track"
    }
    val statusColor = when {
        targetMet || remChCount == 0 -> StatusMastered
        behindRequiredPace -> StatusWeak
        else -> MaterialTheme.colorScheme.primary
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .testTag("daily_target_goal_card"),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.Default.TrackChanges,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Daily Target Goal", style = MaterialTheme.typography.titleSmall)
                }
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = statusColor.copy(alpha = 0.16f)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = statusColor,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                        )
                    }
                    TextButton(
                        onClick = onEditGoal,
                        modifier = Modifier.testTag("edit_daily_goal_btn")
                    ) {
                        Text("Edit Goal")
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                GoalMiniMeter(
                    label = "Chapters",
                    valueText = "$doneCh / $goalCh",
                    progress = chPct,
                    color = if (doneCh >= goalCh) StatusMastered else MaterialTheme.colorScheme.primary,
                    modifier = Modifier.weight(1f)
                )
                GoalMiniMeter(
                    label = "Pages",
                    valueText = "$donePg / $goalPg",
                    progress = pgPct,
                    color = if (donePg >= goalPg) StatusMastered else StatusReading,
                    modifier = Modifier.weight(1f)
                )
                GoalMiniMeter(
                    label = "Revisions",
                    valueText = "$doneRev / $totalRevTarget",
                    progress = revPct,
                    color = if (dueCount == 0 && doneRev > 0) StatusMastered else StatusDueToday,
                    modifier = Modifier.weight(1f)
                )
            }

            Text(
                text = if (remChCount > 0) {
                    "To finish in ${daysLeft}d: need %.1f ch/day (%.0f pg/day) · %d chapters left".format(reqChPerDay, reqPgPerDay, remChCount)
                } else {
                    "All chapters read — keep up your 1–4–7 revisions to master everything!"
                },
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = if (behindRequiredPace) StatusWeak else MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun GoalMiniMeter(
    label: String,
    valueText: String,
    progress: Float,
    color: Color,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Text(valueText, style = MaterialTheme.typography.labelLarge.tabular(), color = MaterialTheme.colorScheme.onSurface)
        LinearProgressIndicator(
            progress = { progress },
            color = color,
            trackColor = color.copy(alpha = 0.18f),
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
        )
    }
}

@Composable
fun EditDailyGoalDialog(
    profile: ExamProfile,
    chapters: List<Chapter>,
    onSave: (name: String, dailyChapters: Int, dailyPages: Int, daysFromToday: Long) -> Unit,
    onDismiss: () -> Unit
) {
    val context = androidx.compose.ui.platform.LocalContext.current
    val today = SpacedRepetitionEngine.todayEpochDay()
    val unread = chapters.filter { it.status == ChapterStatus.UNREAD || it.status == ChapterStatus.READING }

    var name by remember(profile.id) { mutableStateOf(profile.name) }
    var chGoal by remember(profile.id) { mutableStateOf(profile.dailyGoalChapters.toString()) }
    var pgGoal by remember(profile.id) { mutableStateOf(profile.dailyGoalPages.toString()) }
    var targetExamEpochDay by remember(profile.id) {
        mutableStateOf(profile.targetExamDateEpochDay.coerceAtLeast(today + 1L))
    }

    val parsedDays = (targetExamEpochDay - today).coerceAtLeast(1L)
    val neededCh = ceil(unread.size.toDouble() / parsedDays).toInt().coerceAtLeast(1)
    val totalRemPages = unread.sumOf { it.pageCount }
    val neededPg = if (totalRemPages > 0) ceil(totalRemPages.toDouble() / parsedDays).toInt().coerceAtLeast(1) else 0

    ReviseUnifiedDialog(
        title = "Daily Target & Exam Date",
        subtitle = "Pick your target examination date to auto-calculate daily pace",
        icon = Icons.Default.Flag,
        onDismiss = onDismiss,
        confirmLabel = "Save Goal",
        confirmEnabled = name.isNotBlank(),
        onConfirm = {
            onSave(
                name.trim(),
                (chGoal.toIntOrNull() ?: profile.dailyGoalChapters).coerceAtLeast(1),
                (pgGoal.toIntOrNull() ?: profile.dailyGoalPages).coerceAtLeast(1),
                parsedDays
            )
            onDismiss()
        }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text("Exam / Target Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("goal_exam_name_input")
        )
        Spacer(Modifier.height(8.dp))
        OutlinedButton(
            onClick = {
                openEpochDayDatePicker(context, targetExamEpochDay) { picked ->
                    targetExamEpochDay = picked.coerceAtLeast(today + 1L)
                }
            },
            shape = RoundedCornerShape(12.dp),
            modifier = Modifier.fillMaxWidth().testTag("goal_exam_date_picker_btn")
        ) {
            Text(
                text = "Target Exam Date: ${SpacedRepetitionEngine.formatEpochDay(targetExamEpochDay, "d MMM yyyy")} · ${parsedDays}d left",
                style = MaterialTheme.typography.labelLarge.tabular(),
                maxLines = 1
            )
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = chGoal,
                onValueChange = { chGoal = it.filter { c -> c.isDigit() } },
                label = { Text("Chapters / Day") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("goal_chapters_input")
            )
            OutlinedTextField(
                value = pgGoal,
                onValueChange = { pgGoal = it.filter { c -> c.isDigit() } },
                label = { Text("Pages / Day") },
                singleLine = true,
                modifier = Modifier.weight(1f).testTag("goal_pages_input")
            )
        }
        if (unread.isNotEmpty()) {
            Spacer(Modifier.height(10.dp))
            OutlinedButton(
                onClick = {
                    chGoal = neededCh.toString()
                    pgGoal = neededPg.toString()
                },
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth().testTag("match_required_pace_btn")
            ) {
                Text("Match Required Pace ($neededCh ch/day · $neededPg pg/day)")
            }
        }
    }
}
