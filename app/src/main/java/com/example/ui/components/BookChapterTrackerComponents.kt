package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TableRows
import androidx.compose.material.icons.filled.ViewAgenda
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.AppSettings
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.EnergyLevel
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusReading
import com.example.ui.theme.StatusStrong
import com.example.ui.theme.StatusUnread
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular

@Composable
fun BookProgressOverviewCard(
    book: Book,
    chapters: List<Chapter>,
    selectedStageFilter: ChapterStatus?,
    isMatrixView: Boolean,
    onSelectStageFilter: (ChapterStatus?) -> Unit,
    onToggleMatrixView: () -> Unit,
    onExtendDeadline: () -> Unit
) {
    val today = SpacedRepetitionEngine.todayEpochDay()
    val pace = remember(book, chapters, today) { SpacedRepetitionEngine.estimateBookPace(book, chapters, today) }
    val total = chapters.size.coerceAtLeast(1)

    val unreadCount = chapters.count { it.status == ChapterStatus.UNREAD }
    val readingCount = chapters.count { it.status == ChapterStatus.READING }
    val readCount = chapters.count { it.completedReadAt != null }
    val rev1Count = chapters.count { it.rev1DoneAt != null }
    val rev2Count = chapters.count { it.rev2DoneAt != null }
    val rev3Count = chapters.count { it.rev3DoneAt != null }
    val masteredCount = chapters.count { it.status == ChapterStatus.MASTERED }
    val pyqDoneCount = chapters.count { it.pyqDone }

    val readPct = if (chapters.isEmpty()) 0 else (readCount * 100 / total)
    val masteredPct = if (chapters.isEmpty()) 0 else (masteredCount * 100 / total)
    val totalPages = chapters.sumOf { it.pageCount }
    val readPages = chapters.filter { it.completedReadAt != null || it.status == ChapterStatus.MASTERED }.sumOf { it.pageCount }
    val overallPct = if (chapters.isEmpty()) 0 else chapters.sumOf { chapterProgressPercent(it) } / chapters.size

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "$overallPct% Overall · $readPct% Read · $masteredPct% Mastered",
                        style = MaterialTheme.typography.labelLarge.tabular(),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "$readPages / $totalPages pgs read · $pyqDoneCount/${chapters.size} PYQ done",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.primary
                    )
                    val startText = book.startDateEpochDay?.let { "Start ${SpacedRepetitionEngine.formatEpochDayShort(it)}" } ?: ""
                    val deadlineText = book.deadlineEpochDay?.let {
                        "Due ${SpacedRepetitionEngine.formatEpochDayShort(it)} · %.1f ch/d".format(pace.chaptersPerDayNeeded)
                    } ?: "No deadline"
                    Text(
                        text = listOf(startText, deadlineText).filter { it.isNotBlank() }.joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = if (pace.isBehind) StatusWeak else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    if (book.deadlineEpochDay != null) {
                        TextButton(
                            onClick = onExtendDeadline,
                            modifier = Modifier.testTag("extend_deadline_btn")
                        ) {
                            Text("+7d")
                        }
                    }
                    IconButton(
                        onClick = onToggleMatrixView,
                        modifier = Modifier.testTag("toggle_matrix_view_btn")
                    ) {
                        Icon(
                            if (isMatrixView) Icons.Default.ViewAgenda else Icons.Default.TableRows,
                            contentDescription = if (isMatrixView) "Switch to Card View" else "Switch to Checklist Matrix",
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }

            // Segmented Chapter Status Bar
            if (chapters.isNotEmpty()) {
                val masteredFrac = masteredCount.toFloat() / total
                val revisingFrac = (readCount - masteredCount).coerceAtLeast(0).toFloat() / total
                val readingFrac = readingCount.toFloat() / total
                val unreadFrac = (1f - masteredFrac - revisingFrac - readingFrac).coerceAtLeast(0f)

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(StatusUnread.copy(alpha = 0.2f))
                ) {
                    if (masteredFrac > 0f) Box(Modifier.weight(masteredFrac).height(8.dp).background(StatusMastered))
                    if (revisingFrac > 0f) Box(Modifier.weight(revisingFrac).height(8.dp).background(StatusStrong))
                    if (readingFrac > 0f) Box(Modifier.weight(readingFrac).height(8.dp).background(StatusReading))
                    if (unreadFrac > 0f) Box(Modifier.weight(unreadFrac).height(8.dp).background(StatusUnread.copy(alpha = 0.25f)))
                }
            }

            // Clickable Stage Breakdown Chips
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                StageCountPill("All ${chapters.size}", MaterialTheme.colorScheme.primary, selectedStageFilter == null) {
                    onSelectStageFilter(null)
                }
                StageCountPill("Unread $unreadCount", StatusUnread, selectedStageFilter == ChapterStatus.UNREAD) {
                    onSelectStageFilter(if (selectedStageFilter == ChapterStatus.UNREAD) null else ChapterStatus.UNREAD)
                }
                StageCountPill("Reading $readingCount", StatusReading, selectedStageFilter == ChapterStatus.READING) {
                    onSelectStageFilter(if (selectedStageFilter == ChapterStatus.READING) null else ChapterStatus.READING)
                }
                StageCountPill("Read $readCount", StatusStrong, selectedStageFilter == ChapterStatus.READ) {
                    onSelectStageFilter(if (selectedStageFilter == ChapterStatus.READ) null else ChapterStatus.READ)
                }
                StageCountPill("R1 $rev1Count", StatusDueToday, selectedStageFilter == ChapterStatus.REV_1) {
                    onSelectStageFilter(if (selectedStageFilter == ChapterStatus.REV_1) null else ChapterStatus.REV_1)
                }
                StageCountPill("R2 $rev2Count", StatusDueToday, selectedStageFilter == ChapterStatus.REV_2) {
                    onSelectStageFilter(if (selectedStageFilter == ChapterStatus.REV_2) null else ChapterStatus.REV_2)
                }
                StageCountPill("R3 $rev3Count", StatusStrong, selectedStageFilter == ChapterStatus.REV_3) {
                    onSelectStageFilter(if (selectedStageFilter == ChapterStatus.REV_3) null else ChapterStatus.REV_3)
                }
                StageCountPill("Mastered $masteredCount", StatusMastered, selectedStageFilter == ChapterStatus.MASTERED) {
                    onSelectStageFilter(if (selectedStageFilter == ChapterStatus.MASTERED) null else ChapterStatus.MASTERED)
                }
            }
        }
    }
}

@Composable
private fun StageCountPill(
    label: String,
    color: Color,
    selected: Boolean,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (selected) color.copy(alpha = 0.28f) else MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, if (selected) color else MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall.tabular(),
            color = if (selected) color else MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp)
        )
    }
}

fun chapterProgressPercent(chapter: Chapter): Int {
    if (chapter.status == ChapterStatus.MASTERED) return 100
    val milestonePct = when {
        chapter.rev3DoneAt != null -> 90
        chapter.rev2DoneAt != null -> 75
        chapter.rev1DoneAt != null -> 55
        chapter.completedReadAt != null -> 35
        chapter.status == ChapterStatus.READING -> {
            if (chapter.lastViewedPdfPage > chapter.startPage && chapter.pageCount > 1) {
                val readFrac = ((chapter.lastViewedPdfPage - chapter.startPage).toFloat() / chapter.pageCount).coerceIn(0f, 1f)
                (10 + (readFrac * 22)).toInt()
            } else 15
        }
        else -> 0
    }
    return milestonePct.coerceIn(0, 100)
}

@Composable
fun ChapterProgressBar(
    chapter: Chapter,
    showStageLabel: Boolean = true,
    modifier: Modifier = Modifier
) {
    val pct = chapterProgressPercent(chapter)
    val frac = pct / 100f
    val color = when {
        chapter.isWeakPinned -> StatusWeak
        chapter.status == ChapterStatus.MASTERED -> StatusMastered
        chapter.rev1DoneAt != null || chapter.rev2DoneAt != null || chapter.rev3DoneAt != null -> StatusStrong
        chapter.completedReadAt != null -> StatusDueToday
        chapter.status == ChapterStatus.READING -> StatusReading
        else -> StatusUnread
    }

    Column(modifier = modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(3.dp)) {
        if (showStageLabel) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = chapter.status.defaultLabel + if (chapter.isWeakPinned) " · Weak" else "",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (chapter.isWeakPinned) StatusWeak else MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    text = "$pct%",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = color,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(StatusUnread.copy(alpha = 0.22f))
        ) {
            if (frac > 0f) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(frac)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(color)
                )
            }
        }
    }
}

@Composable
fun BookChapterTrackerCard(
    indexNumber: Int,
    chapter: Chapter,
    book: Book,
    settings: AppSettings,
    isSelectedForBatch: Boolean,
    onToggleBatchSelect: (Boolean) -> Unit,
    onOpenDetail: () -> Unit,
    onEditChapter: () -> Unit,
    onToggleMilestone: (ChapterStatus) -> Unit,
    onTogglePyqDone: () -> Unit,
    onEditNote: () -> Unit,
    onToggleHighYield: () -> Unit,
    onOpenPdf: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = SpacedRepetitionEngine.todayEpochDay()
    val isDue = chapter.nextRevisionAtEpochDay != null && chapter.nextRevisionAtEpochDay <= today && chapter.status != ChapterStatus.MASTERED
    val statusTint = statusColor(chapter.status, chapter.isWeakPinned, isDue)
    val scores = remember(chapter.confidenceHistoryJson) { SpacedRepetitionEngine.parseIntList(chapter.confidenceHistoryJson) }

    val startLabel = chapter.startDateEpochDay?.let { SpacedRepetitionEngine.formatEpochDayShort(it) } ?: "Not started"
    val nextRevLabel = when {
        chapter.status == ChapterStatus.MASTERED -> "Mastered"
        chapter.nextRevisionAtEpochDay == null -> null
        chapter.nextRevisionAtEpochDay < today -> "Overdue (${today - chapter.nextRevisionAtEpochDay}d)"
        chapter.nextRevisionAtEpochDay == today -> "Due Today"
        else -> "Next: ${SpacedRepetitionEngine.formatEpochDayShort(chapter.nextRevisionAtEpochDay)}"
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onOpenDetail)
            .testTag("book_chapter_card_${chapter.id}"),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(
            1.dp,
            when {
                isSelectedForBatch -> MaterialTheme.colorScheme.primary
                chapter.isWeakPinned -> StatusWeak.copy(alpha = 0.6f)
                chapter.status == ChapterStatus.MASTERED -> StatusMastered.copy(alpha = 0.45f)
                else -> MaterialTheme.colorScheme.outline
            }
        )
    ) {
        Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Checkbox(
                    checked = isSelectedForBatch,
                    onCheckedChange = onToggleBatchSelect,
                    colors = CheckboxDefaults.colors(checkedColor = MaterialTheme.colorScheme.primary)
                )
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(statusTint.copy(alpha = 0.18f)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$indexNumber",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = statusTint,
                        fontWeight = FontWeight.Bold
                    )
                }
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
                            chapter.pageRangeLabel.takeIf { it.isNotBlank() },
                            startLabel,
                            nextRevLabel
                        ).joinToString(" · "),
                        style = MaterialTheme.typography.bodySmall.tabular(),
                        color = if (isDue) StatusDueToday else MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onToggleHighYield) {
                    Icon(
                        if (chapter.isHighYield) Icons.Default.Star else Icons.Outlined.StarBorder,
                        contentDescription = "Toggle High-Yield",
                        tint = if (chapter.isHighYield) StatusDueToday else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(onClick = onEditChapter) {
                    Icon(
                        Icons.Default.Edit,
                        contentDescription = "Edit Chapter Tracking Details",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            // Chapter Milestone Progress Bar (0% Unread -> 100% Mastered)
            ChapterProgressBar(
                chapter = chapter,
                showStageLabel = true,
                modifier = Modifier.padding(horizontal = 4.dp)
            )

            // 1-Tap Chapter Stage & 1-4-7 Milestone Tracker Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                MilestoneToggleChip(
                    label = "Read",
                    done = chapter.completedReadAt != null,
                    activeColor = StatusReading,
                    onClick = { onToggleMilestone(ChapterStatus.READ) },
                    testTag = "ms_read_${chapter.id}"
                )
                MilestoneToggleChip(
                    label = "R1 (D1)",
                    done = chapter.rev1DoneAt != null,
                    activeColor = StatusDueToday,
                    onClick = { onToggleMilestone(ChapterStatus.REV_1) },
                    testTag = "ms_r1_${chapter.id}"
                )
                MilestoneToggleChip(
                    label = "R2 (D4)",
                    done = chapter.rev2DoneAt != null,
                    activeColor = StatusDueToday,
                    onClick = { onToggleMilestone(ChapterStatus.REV_2) },
                    testTag = "ms_r2_${chapter.id}"
                )
                MilestoneToggleChip(
                    label = "R3 (D7)",
                    done = chapter.rev3DoneAt != null,
                    activeColor = StatusStrong,
                    onClick = { onToggleMilestone(ChapterStatus.REV_3) },
                    testTag = "ms_r3_${chapter.id}"
                )
                MilestoneToggleChip(
                    label = "Mastered",
                    done = chapter.status == ChapterStatus.MASTERED,
                    activeColor = StatusMastered,
                    onClick = { onToggleMilestone(ChapterStatus.MASTERED) },
                    testTag = "ms_master_${chapter.id}"
                )
                MilestoneToggleChip(
                    label = "PYQ",
                    done = chapter.pyqDone,
                    activeColor = MaterialTheme.colorScheme.primary,
                    onClick = onTogglePyqDone,
                    testTag = "ms_pyq_${chapter.id}"
                )
            }

            // Bottom Metadata + Quick Actions (Notes, PDF, Sparkline)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    if (chapter.notes.isNotBlank()) {
                        Text(
                            text = chapter.notes,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    } else if (chapter.status == ChapterStatus.UNREAD) {
                        TextButton(onClick = { onToggleMilestone(ChapterStatus.READING) }) {
                            Text("Start Reading", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                    if (scores.isNotEmpty()) {
                        ConfidenceSparkline(scores = scores, modifier = Modifier.width(48.dp))
                    }
                }
                Row(verticalAlignment = Alignment.CenterVertically) {
                    TextButton(onClick = onEditNote) {
                        Icon(Icons.AutoMirrored.Filled.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text(if (chapter.notes.isBlank()) "Note" else "Edit", style = MaterialTheme.typography.labelMedium)
                    }
                    if (settings.enablePdfLinks && (!book.pdfUri.isNullOrBlank() || !book.pdfUrl.isNullOrBlank() || !book.localCachedPdfPath.isNullOrBlank())) {
                        IconButton(onClick = onOpenPdf) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = "Open Chapter PDF", tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(20.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MilestoneToggleChip(
    label: String,
    done: Boolean,
    activeColor: Color,
    onClick: () -> Unit,
    testTag: String
) {
    Surface(
        shape = RoundedCornerShape(10.dp),
        color = if (done) activeColor.copy(alpha = 0.22f) else MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, if (done) activeColor else MaterialTheme.colorScheme.outline),
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 9.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (done) {
                Icon(
                    Icons.Default.Check,
                    contentDescription = "$label completed",
                    tint = activeColor,
                    modifier = Modifier.size(13.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = if (done) activeColor else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (done) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}

@Composable
fun BookChapterMatrixTable(
    chapters: List<Chapter>,
    onOpenDetail: (Chapter) -> Unit,
    onToggleMilestone: (Chapter, ChapterStatus) -> Unit,
    onTogglePyq: (Chapter) -> Unit
) {
    val hScroll = rememberScrollState()
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(modifier = Modifier.horizontalScroll(hScroll)) {
            // Table Header
            Row(
                modifier = Modifier
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("#", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(28.dp))
                Text("Chapter", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(168.dp))
                Text("Pages", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(64.dp))
                Text("Read", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(52.dp))
                Text("R1", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(52.dp))
                Text("R2", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(52.dp))
                Text("R3", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(52.dp))
                Text("PYQ", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(52.dp))
                Text("Mast.", style = MaterialTheme.typography.labelSmall, modifier = Modifier.width(52.dp))
            }
            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            chapters.forEachIndexed { idx, ch ->
                Row(
                    modifier = Modifier
                        .clickable { onOpenDetail(ch) }
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "${idx + 1}",
                        style = MaterialTheme.typography.labelMedium.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(28.dp)
                    )
                    Text(
                        ch.title,
                        style = MaterialTheme.typography.bodySmall,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.width(168.dp)
                    )
                    Text(
                        "${ch.startPage}-${ch.endPage}",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.width(64.dp)
                    )
                    MatrixCheckCell(ch.completedReadAt != null, StatusReading, 52.dp) {
                        onToggleMilestone(ch, ChapterStatus.READ)
                    }
                    MatrixCheckCell(ch.rev1DoneAt != null, StatusDueToday, 52.dp) {
                        onToggleMilestone(ch, ChapterStatus.REV_1)
                    }
                    MatrixCheckCell(ch.rev2DoneAt != null, StatusDueToday, 52.dp) {
                        onToggleMilestone(ch, ChapterStatus.REV_2)
                    }
                    MatrixCheckCell(ch.rev3DoneAt != null, StatusStrong, 52.dp) {
                        onToggleMilestone(ch, ChapterStatus.REV_3)
                    }
                    MatrixCheckCell(ch.pyqDone, MaterialTheme.colorScheme.primary, 52.dp) {
                        onTogglePyq(ch)
                    }
                    MatrixCheckCell(ch.status == ChapterStatus.MASTERED, StatusMastered, 52.dp) {
                        onToggleMilestone(ch, ChapterStatus.MASTERED)
                    }
                }
                if (idx < chapters.lastIndex) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                }
            }
        }
    }
}

@Composable
private fun MatrixCheckCell(
    checked: Boolean,
    color: Color,
    width: androidx.compose.ui.unit.Dp,
    onToggle: () -> Unit
) {
    Box(
        modifier = Modifier.width(width),
        contentAlignment = Alignment.CenterStart
    ) {
        IconButton(onClick = onToggle) {
            Icon(
                if (checked) Icons.Default.CheckCircle else Icons.Default.Check,
                contentDescription = if (checked) "Completed" else "Mark done",
                tint = if (checked) color else MaterialTheme.colorScheme.outline,
                modifier = Modifier.size(20.dp)
            )
        }
    }
}

@Composable
fun EditChapterUnifiedDialog(
    chapter: Chapter,
    onSave: (Chapter) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember(chapter.id) { mutableStateOf(chapter.title) }
    var startPage by remember(chapter.id) { mutableStateOf(chapter.startPage.toString()) }
    var endPage by remember(chapter.id) { mutableStateOf(chapter.endPage.toString()) }
    var pdfPage by remember(chapter.id) { mutableStateOf(chapter.pdfStartPage.coerceAtLeast(1).toString()) }
    var lastReadPdf by remember(chapter.id) { mutableStateOf(chapter.lastViewedPdfPage.toString()) }
    var status by remember(chapter.id) { mutableStateOf(chapter.status) }
    var highYield by remember(chapter.id) { mutableStateOf(chapter.isHighYield) }
    var pyqDone by remember(chapter.id) { mutableStateOf(chapter.pyqDone) }
    var energy by remember(chapter.id) { mutableStateOf(chapter.energyLevel) }
    var mistakeTag by remember(chapter.id) { mutableStateOf(chapter.mistakeTag) }
    var markStartedToday by remember(chapter.id) { mutableStateOf(chapter.startDateEpochDay != null) }

    ReviseUnifiedDialog(
        title = "Edit Chapter Tracking",
        subtitle = chapter.startDateEpochDay?.let { "Started ${SpacedRepetitionEngine.formatEpochDayIso(it)}" } ?: "Not started yet",
        icon = Icons.Default.DateRange,
        onDismiss = onDismiss,
        confirmLabel = "Save",
        confirmEnabled = title.isNotBlank(),
        onConfirm = {
            val sp = (startPage.toIntOrNull() ?: chapter.startPage).coerceAtLeast(1)
            val ep = (endPage.toIntOrNull() ?: chapter.endPage).coerceAtLeast(sp)
            val today = SpacedRepetitionEngine.todayEpochDay()
            onSave(
                chapter.copy(
                    title = title.trim(),
                    startPage = sp,
                    endPage = ep,
                    pdfStartPage = (pdfPage.toIntOrNull() ?: sp).coerceAtLeast(1),
                    lastViewedPdfPage = (lastReadPdf.toIntOrNull() ?: 0).coerceAtLeast(0),
                    status = status,
                    isHighYield = highYield,
                    pyqDone = pyqDone,
                    energyLevel = energy,
                    mistakeTag = mistakeTag.trim(),
                    startDateEpochDay = if (markStartedToday) chapter.startDateEpochDay ?: today else null,
                    updatedAt = System.currentTimeMillis()
                )
            )
            onDismiss()
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Chapter Title *") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("edit_chapter_title")
        )
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = startPage, onValueChange = { startPage = it }, label = { Text("Start Pg") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = endPage, onValueChange = { endPage = it }, label = { Text("End Pg") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = pdfPage, onValueChange = { pdfPage = it }, label = { Text("PDF Start Pg") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = lastReadPdf, onValueChange = { lastReadPdf = it }, label = { Text("Bookmark Pg") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(8.dp))
        Text("Current Stage", style = MaterialTheme.typography.labelMedium)
        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()).padding(vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            ChapterStatus.entries.forEach { st ->
                FilterChip(selected = status == st, onClick = { status = st }, label = { Text(st.defaultLabel) })
            }
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Track Start Date", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Switch(checked = markStartedToday, onCheckedChange = { markStartedToday = it })
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("High-Yield Star Chapter", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Switch(checked = highYield, onCheckedChange = { highYield = it })
        }
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("PYQ Done", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
            Switch(checked = pyqDone, onCheckedChange = { pyqDone = it })
        }
        Text("Energy Level", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.padding(vertical = 4.dp)) {
            EnergyLevel.entries.forEach { lvl ->
                FilterChip(selected = energy == lvl, onClick = { energy = lvl }, label = { Text(lvl.label) })
            }
        }
        OutlinedTextField(
            value = mistakeTag,
            onValueChange = { mistakeTag = it },
            label = { Text("Mistake Tag (Optional)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
    }
}
