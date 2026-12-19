package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.PomodoroLogEntry
import com.example.data.model.StudyActivityDay
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.tabular

/**
 * Pure-Kotlin 7-day aggregation helper (unit-testable on JVM without Android stubs).
 */
data class DailyFocusPoint(
    val epochDay: Long,
    val dayLabel: String,
    val minutes: Int,
    val isToday: Boolean
)

object FocusAnalyticsCalculator {
    fun lastSevenDays(
        todayEpochDay: Long,
        logs: List<PomodoroLogEntry>,
        activityDays: List<StudyActivityDay>
    ): List<DailyFocusPoint> {
        val logMinsByDay = logs.groupBy { it.epochDay }.mapValues { (_, list) ->
            list.sumOf { it.durationMinutes }
        }
        val actMinsByDay = activityDays.associateBy({ it.epochDay }, { it.focusMinutes })
        return (6L downTo 0L).map { offset ->
            val day = todayEpochDay - offset
            val mins = maxOf(logMinsByDay[day] ?: 0, actMinsByDay[day] ?: 0)
            DailyFocusPoint(
                epochDay = day,
                dayLabel = SpacedRepetitionEngine.formatEpochDay(day, "EEE").take(2),
                minutes = mins,
                isToday = day == todayEpochDay
            )
        }
    }

    fun subjectBreakdown(logs: List<PomodoroLogEntry>): List<Pair<String, Int>> {
        if (logs.isEmpty()) return emptyList()
        return logs
            .groupBy { it.subject.ifBlank { it.bookTitle.ifBlank { "Free Study" } } }
            .mapValues { (_, list) -> list.sumOf { it.durationMinutes } }
            .entries
            .sortedByDescending { it.value }
            .take(5)
            .map { it.key to it.value }
    }
}

@Composable
fun FocusAnalyticsCard(
    todayEpochDay: Long,
    logs: List<PomodoroLogEntry>,
    activityDays: List<StudyActivityDay>,
    modifier: Modifier = Modifier
) {
    val weekPoints = remember(todayEpochDay, logs, activityDays) {
        FocusAnalyticsCalculator.lastSevenDays(todayEpochDay, logs, activityDays)
    }
    val breakdown = remember(logs) {
        FocusAnalyticsCalculator.subjectBreakdown(logs)
    }
    val weekTotalMinutes = remember(weekPoints) { weekPoints.sumOf { it.minutes } }
    val maxDayMinutes = remember(weekPoints) { (weekPoints.maxOfOrNull { it.minutes } ?: 0).coerceAtLeast(25) }
    val maxSubjectMinutes = remember(breakdown) { (breakdown.maxOfOrNull { it.second } ?: 1).coerceAtLeast(1) }

    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("stats_focus_analytics_card")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    Icons.Default.Timer,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    "Focus & Pomodoro",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = MaterialTheme.colorScheme.primaryContainer
                ) {
                    Text(
                        "${weekTotalMinutes}m · 7d",
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                    )
                }
            }

            // 7-day bar chart
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(104.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                weekPoints.forEach { pt ->
                    val fraction = (pt.minutes.toFloat() / maxDayMinutes.toFloat()).coerceIn(0f, 1f)
                    val barColor = when {
                        pt.isToday -> MaterialTheme.colorScheme.primary
                        pt.minutes > 0 -> StatusMastered.copy(alpha = 0.8f)
                        else -> MaterialTheme.colorScheme.outline.copy(alpha = 0.22f)
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Bottom
                    ) {
                        Text(
                            text = if (pt.minutes > 0) "${pt.minutes}" else "",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = if (pt.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                        Spacer(Modifier.height(3.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth(0.7f)
                                .height(if (pt.minutes > 0) (60f * fraction).coerceAtLeast(8f).dp else 4.dp)
                                .clip(RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 2.dp, bottomEnd = 2.dp))
                                .background(barColor)
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = pt.dayLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = if (pt.isToday) FontWeight.Bold else FontWeight.Normal,
                            color = if (pt.isToday) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1
                        )
                    }
                }
            }

            if (breakdown.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Time by Subject (${logs.size} sessions)",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    breakdown.forEach { (label, mins) ->
                        val frac = (mins.toFloat() / maxSubjectMinutes.toFloat()).coerceIn(0f, 1f)
                        Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    label,
                                    style = MaterialTheme.typography.labelSmall,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                Text(
                                    "${mins}m",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(6.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(MaterialTheme.colorScheme.outline.copy(alpha = 0.2f))
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(frac)
                                        .fillMaxHeight()
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(StatusMastered)
                                )
                            }
                        }
                    }
                }
            } else {
                Text(
                    "Finish a Pomodoro session in the Focus tab to see your subject breakdown here.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
