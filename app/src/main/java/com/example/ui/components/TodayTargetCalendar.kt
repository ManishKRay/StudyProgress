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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.EventRepeat
import androidx.compose.material.icons.filled.ExpandLess
import androidx.compose.material.icons.filled.ExpandMore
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.StudyActivityDay
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular

/**
 * Compact weekly (expandable to 4-week) Target Calendar showing Done, Unfinished/Due, and Today status,
 * plus 1-tap Shift Unfinished controls (Tomorrow / Next Sunday).
 */
@Composable
fun TodayTargetCalendarCard(
    activityDays: List<StudyActivityDay>,
    chapters: List<Chapter>,
    unfinishedCount: Int,
    onShiftToTomorrow: () -> Unit,
    onShiftToSunday: () -> Unit,
    modifier: Modifier = Modifier
) {
    val today = SpacedRepetitionEngine.todayEpochDay()
    val monday = remember(today) { SpacedRepetitionEngine.startOfWeekMonday(today) }
    val activityByDay = remember(activityDays) { activityDays.associateBy { it.epochDay } }
    var expandedMonth by remember { mutableStateOf(false) }

    val dayLabels = remember { listOf("M", "T", "W", "T", "F", "S", "S") }
    val weeks = if (expandedMonth) 4 else 1
    val startDay = if (expandedMonth) monday - 14L else monday

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("today_target_calendar_card")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Icon(
                        Icons.Default.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = if (expandedMonth) "Target Calendar (4 Weeks)" else "This Week's Targets",
                        style = MaterialTheme.typography.titleSmall
                    )
                }
                IconButton(onClick = { expandedMonth = !expandedMonth }) {
                    Icon(
                        if (expandedMonth) Icons.Default.ExpandLess else Icons.Default.ExpandMore,
                        contentDescription = if (expandedMonth) "Collapse calendar" else "Expand 4-week calendar"
                    )
                }
            }

            // Weekday header
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceEvenly) {
                dayLabels.forEach { lbl ->
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        Text(lbl, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }

            for (w in 0 until weeks) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    for (d in 0..6) {
                        val epochDay = startDay + (w * 7L) + d
                        val act = activityByDay[epochDay]
                        val isToday = epochDay == today
                        val isDone = act != null && (act.chaptersReadCount > 0 || act.revisionsDoneCount > 0 || act.isRestDay)
                        val scheduledCount = chapters.count {
                            it.status != ChapterStatus.MASTERED && it.nextRevisionAtEpochDay == epochDay
                        }
                        val isPastPending = epochDay < today && !isDone && scheduledCount > 0
                        val hasUpcoming = epochDay >= today && scheduledCount > 0

                        val dotColor = when {
                            isDone -> StatusMastered
                            isPastPending -> StatusWeak
                            hasUpcoming -> StatusDueToday
                            else -> Color.Transparent
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .padding(vertical = 2.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = when {
                                    isDone -> StatusMastered.copy(alpha = 0.22f)
                                    isToday -> MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                    else -> Color.Transparent
                                },
                                border = if (isToday) BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary) else null,
                                modifier = Modifier.size(34.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    if (isDone) {
                                        Icon(
                                            Icons.Default.Check,
                                            contentDescription = "Target done",
                                            tint = StatusMastered,
                                            modifier = Modifier.size(16.dp)
                                        )
                                    } else {
                                        Text(
                                            text = SpacedRepetitionEngine.formatEpochDay(epochDay, "d"),
                                            style = MaterialTheme.typography.labelMedium.tabular(),
                                            fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                                            color = when {
                                                isToday -> MaterialTheme.colorScheme.primary
                                                isPastPending -> StatusWeak
                                                else -> MaterialTheme.colorScheme.onSurface
                                            }
                                        )
                                    }
                                }
                            }
                            Spacer(Modifier.height(2.dp))
                            Box(
                                modifier = Modifier
                                    .size(5.dp)
                                    .clip(CircleShape)
                                    .background(dotColor)
                            )
                        }
                    }
                }
            }

            // 1-Tap Shift Unfinished Options (Tomorrow or Next Sunday)
            if (unfinishedCount > 0) {
                val nextSunLabel = SpacedRepetitionEngine.formatEpochDayShort(SpacedRepetitionEngine.nextSundayEpochDay(today))
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    OutlinedButton(
                        onClick = onShiftToTomorrow,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shift_unfinished_tomorrow_btn")
                    ) {
                        Icon(Icons.Default.EventRepeat, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Shift → Tomorrow", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                    }
                    OutlinedButton(
                        onClick = onShiftToSunday,
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("shift_unfinished_sunday_btn")
                    ) {
                        Text("→ Sun ($nextSunLabel)", maxLines = 1, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
        }
    }
}
