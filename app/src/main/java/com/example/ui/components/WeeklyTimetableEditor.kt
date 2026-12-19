package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Alarm
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DarkMode
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.EditNote
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.LightMode
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Save
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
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
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.WeeklyTimetableCell
import com.example.data.model.WeeklyTimetableRow
import com.example.export.ExportManager
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import java.util.UUID

data class TimetableColorSwatch(
    val key: String,
    val label: String,
    val lightBgHex: String,
    val lightBorderHex: String,
    val darkBgHex: String,
    val darkBorderHex: String,
    val dotHex: String
)

val TIMETABLE_SWATCHES = listOf(
    TimetableColorSwatch("blue", "Sky Blue", "#DBEAFE", "#2563EB", "#172554", "#60A5FA", "#3B82F6"),
    TimetableColorSwatch("rose", "Rose Pink", "#FCE7F3", "#BE185D", "#3B0A24", "#F472B6", "#EC4899"),
    TimetableColorSwatch("lavender", "Lavender", "#EDE9FE", "#6D28D9", "#241345", "#A78BFA", "#8B5CF6"),
    TimetableColorSwatch("green", "Sage Green", "#DCFCE7", "#15803D", "#0B2E1B", "#4ADE80", "#22C55E"),
    TimetableColorSwatch("coral", "Coral Red", "#FEE2E2", "#B91C1C", "#3B1111", "#F87171", "#EF4444"),
    TimetableColorSwatch("amber", "Warm Amber", "#FEF3C7", "#B45309", "#3B2409", "#FBBF24", "#F59E0B"),
    TimetableColorSwatch("teal", "Calm Teal", "#CCFBF1", "#0F766E", "#0B2E2B", "#2DD4BF", "#14B8A6"),
    TimetableColorSwatch("peach", "Soft Peach", "#FFEDD5", "#C2410C", "#3B1A0B", "#FB923C", "#F97316"),
    TimetableColorSwatch("slate", "Cool Gray", "#E2E8F0", "#475569", "#1E2430", "#64748B", "#94A3B8")
)

fun timetableSwatchForKey(key: String): TimetableColorSwatch =
    TIMETABLE_SWATCHES.firstOrNull { it.key == key } ?: TIMETABLE_SWATCHES.first()

private fun parseColor(hex: String): Color = Color(android.graphics.Color.parseColor(hex))

private val WEEK_DAYS = listOf("Monday", "Tuesday", "Wednesday", "Thursday", "Friday", "Saturday", "Sunday")

/**
 * Starter editable template modeled after the classic printed weekly wall schedule
 * so users immediately see a colorful grid and can edit every row/cell all at once.
 */
fun defaultColorfulWeeklyTemplate(): List<WeeklyTimetableRow> {
    fun row(
        start: String,
        end: String,
        mainColor: String,
        mainTitle: String,
        mainSub: String,
        sunTitle: String,
        sunSub: String,
        sunColor: String = "rose",
        alarm: Boolean = true
    ): WeeklyTimetableRow {
        val cells = List(7) { idx ->
            if (idx == 6) WeeklyTimetableCell(sunTitle, sunSub, sunColor)
            else WeeklyTimetableCell(mainTitle, mainSub, mainColor)
        }
        return WeeklyTimetableRow(
            id = UUID.randomUUID().toString(),
            startTime = start,
            endTime = end,
            colorKey = mainColor,
            alarmEnabled = alarm,
            cells = cells
        )
    }
    return listOf(
        row("04:00", "05:00", "rose", "Geography", "NCERT, Editorial", "Geo Revision", "NCERT, Editorial", "lavender"),
        row("05:00", "06:30", "rose", "Polity", "NCERT, Laxmikanth", "Polity Revision", "", "lavender"),
        row("06:30", "07:00", "green", "Exercise", "", "Exercise", "", "green", alarm = false),
        row("07:00", "08:15", "lavender", "SSB", "PPDT, SRT, WAT, TAT, Topic Speaking", "SSB Revision", "", "coral"),
        row("17:00", "18:00", "peach", "Exercise", "Running, Gym, Fitness", "SSB Revision", "", "coral"),
        row("18:00", "19:00", "green", "Rest / Sleep", "", "Revision", "", "coral", alarm = false),
        row("19:00", "20:00", "coral", "Maths & Reasoning", "Practice 20 Questions Each, 1 Topic", "Maths Revision", "", "coral"),
        row("20:00", "23:00", "blue", "History & English", "Art and Culture, Grammar", "Revision", "", "rose"),
        row("23:00", "00:00", "amber", "Coding", "Projects & Practice", "", "", "slate", alarm = false)
    )
}

@Composable
fun WeeklyTimetableEditorDialog(
    initialRows: List<WeeklyTimetableRow>,
    availableBookSubjects: List<String> = emptyList(),
    onSaveAll: (List<WeeklyTimetableRow>) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val rows = remember {
        mutableStateListOf<WeeklyTimetableRow>().apply {
            addAll(
                if (initialRows.isEmpty()) defaultColorfulWeeklyTemplate()
                else initialRows.map { r ->
                    if (r.cells.size == 7) r else r.copy(
                        cells = List(7) { i -> r.cells.getOrNull(i) ?: WeeklyTimetableCell(colorKey = r.colorKey) }
                    )
                }
            )
        }
    }

    var isBulkEditMode by remember { mutableStateOf(false) }
    var isLightWallPreview by remember { mutableStateOf(true) }
    var editingCell by remember { mutableStateOf<Pair<Int, Int>?>(null) } // rowIndex, dayIndex
    var editingRowTime by remember { mutableStateOf<Int?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 6.dp, vertical = 12.dp),
            shape = RoundedCornerShape(20.dp),
            color = if (isLightWallPreview && !isBulkEditMode) Color(0xFFFFFFFF) else CharcoalBg,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Top toolbar (kept dark & crisp so actions are effortless)
                Surface(color = Color(0xFF181B22)) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = onDismiss) {
                                Icon(Icons.Default.Close, contentDescription = "Close timetable", tint = Color(0xFFF3F4F6))
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    "Weekly Schedule",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color(0xFFF3F4F6),
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    if (isBulkEditMode) "Edit all rows, colors & Sunday at once"
                                    else "Tap any colored cell or time to edit",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color(0xFF9CA3AF)
                                )
                            }
                            Button(
                                onClick = {
                                    onSaveAll(rows.toList())
                                    onDismiss()
                                },
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = CharcoalBg
                                ),
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier.testTag("save_weekly_timetable_btn")
                            ) {
                                Icon(Icons.Default.Save, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(5.dp))
                                Text("Save All")
                            }
                        }

                        // Action chips row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = !isBulkEditMode,
                                onClick = { isBulkEditMode = false },
                                label = { Text("Colorful Grid") },
                                leadingIcon = { Icon(Icons.Default.GridView, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("timetable_grid_mode_chip")
                            )
                            FilterChip(
                                selected = isBulkEditMode,
                                onClick = { isBulkEditMode = true },
                                label = { Text("Edit All at Once") },
                                leadingIcon = { Icon(Icons.Default.EditNote, contentDescription = null, modifier = Modifier.size(16.dp)) },
                                modifier = Modifier.testTag("timetable_bulk_mode_chip")
                            )
                            FilterChip(
                                selected = isLightWallPreview,
                                onClick = { isLightWallPreview = !isLightWallPreview },
                                label = { Text(if (isLightWallPreview) "Paper Colors" else "Dark Colors") },
                                leadingIcon = {
                                    Icon(
                                        if (isLightWallPreview) Icons.Default.LightMode else Icons.Default.DarkMode,
                                        contentDescription = null,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    rows.add(
                                        WeeklyTimetableRow(
                                            id = UUID.randomUUID().toString(),
                                            startTime = "09:00",
                                            endTime = "10:00",
                                            colorKey = TIMETABLE_SWATCHES[rows.size % TIMETABLE_SWATCHES.size].key,
                                            alarmEnabled = true,
                                            cells = List(7) {
                                                WeeklyTimetableCell(
                                                    title = "New Subject",
                                                    subtitle = "",
                                                    colorKey = TIMETABLE_SWATCHES[rows.size % TIMETABLE_SWATCHES.size].key
                                                )
                                            }
                                        )
                                    )
                                },
                                label = { Text("Add Row") },
                                leadingIcon = { Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val png = exportWeeklyTimetablePng(context, "Weekly Schedule", rows.toList())
                                    ExportManager.shareFile(context, png, "image/png", "Share Weekly Schedule Image")
                                },
                                label = { Text("PNG") },
                                leadingIcon = { Icon(Icons.Default.Image, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    val pdf = exportWeeklyTimetablePdf(context, "Weekly Schedule", rows.toList())
                                    ExportManager.shareFile(context, pdf, "application/pdf", "Print / Share Weekly Schedule PDF")
                                },
                                label = { Text("Print PDF") },
                                leadingIcon = { Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                            FilterChip(
                                selected = false,
                                onClick = {
                                    rows.clear()
                                    rows.addAll(defaultColorfulWeeklyTemplate())
                                },
                                label = { Text("Template") },
                                leadingIcon = { Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(16.dp)) }
                            )
                        }
                    }
                }

                // Body
                if (isBulkEditMode) {
                    BulkWeeklyTimetableEditorList(
                        rows = rows,
                        onUpdateRow = { idx, updated -> rows[idx] = updated },
                        onDeleteRow = { idx -> rows.removeAt(idx) },
                        onAddRow = {
                            val sw = TIMETABLE_SWATCHES[rows.size % TIMETABLE_SWATCHES.size]
                            rows.add(
                                WeeklyTimetableRow(
                                    id = UUID.randomUUID().toString(),
                                    startTime = "10:00",
                                    endTime = "11:00",
                                    colorKey = sw.key,
                                    alarmEnabled = true,
                                    cells = List(7) { WeeklyTimetableCell("New Subject", "", sw.key) }
                                )
                            )
                        }
                    )
                } else {
                    ColorfulWeeklyGridTable(
                        rows = rows,
                        lightPaper = isLightWallPreview,
                        onTapCell = { rIdx, dIdx -> editingCell = rIdx to dIdx },
                        onTapTime = { rIdx -> editingRowTime = rIdx }
                    )
                }
            }
        }
    }

    editingCell?.let { (rIdx, dIdx) ->
        if (rIdx in rows.indices) {
            val row = rows[rIdx]
            val cell = row.cells.getOrElse(dIdx) { WeeklyTimetableCell(colorKey = row.colorKey) }
            EditTimetableCellDialog(
                dayName = WEEK_DAYS[dIdx],
                timeLabel = "${row.startTime} - ${row.endTime}",
                initialCell = cell,
                availableBookSubjects = availableBookSubjects,
                onApply = { updated, scope ->
                    val newCells = row.cells.toMutableList()
                    when (scope) {
                        ApplyScope.SINGLE_DAY -> newCells[dIdx] = updated
                        ApplyScope.MON_TO_SAT -> for (i in 0..5) newCells[i] = updated
                        ApplyScope.ALL_SEVEN_DAYS -> for (i in 0..6) newCells[i] = updated
                    }
                    rows[rIdx] = row.copy(
                        colorKey = if (scope != ApplyScope.SINGLE_DAY) updated.colorKey else row.colorKey,
                        cells = newCells
                    )
                },
                onDismiss = { editingCell = null }
            )
        }
    }

    editingRowTime?.let { rIdx ->
        if (rIdx in rows.indices) {
            val row = rows[rIdx]
            EditTimetableRowTimeDialog(
                row = row,
                onSave = { start, end, alarm ->
                    rows[rIdx] = row.copy(startTime = start, endTime = end, alarmEnabled = alarm)
                },
                onDelete = { rows.removeAt(rIdx) },
                onDismiss = { editingRowTime = null }
            )
        }
    }
}

@Composable
private fun ColorfulWeeklyGridTable(
    rows: List<WeeklyTimetableRow>,
    lightPaper: Boolean,
    onTapCell: (rowIndex: Int, dayIndex: Int) -> Unit,
    onTapTime: (rowIndex: Int) -> Unit
) {
    val hScroll = rememberScrollState()
    val vScroll = rememberScrollState()
    val timeWidth = 86.dp
    val cellWidth = 114.dp
    val rowHeight = 76.dp

    val sheetBg = if (lightPaper) Color.White else CharcoalBg
    val headerBg = if (lightPaper) Color(0xFFF3F4F6) else Color(0xFF181B22)
    val headerText = if (lightPaper) Color(0xFF111827) else Color(0xFFF3F4F6)
    val gridLine = if (lightPaper) Color(0xFFD1D5DB) else Color(0xFF262B36)
    val timeBg = if (lightPaper) Color(0xFFF9FAFB) else Color(0xFF13161C)
    val timeText = if (lightPaper) Color(0xFF1F2937) else Color(0xFFE5E7EB)
    val emptyBg = if (lightPaper) Color(0xFFF3F4F6) else Color(0xFF151821)

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(sheetBg)
            .verticalScroll(vScroll)
            .padding(10.dp)
    ) {
        Text(
            text = "Weekly Schedule",
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.Bold,
            color = headerText,
            modifier = Modifier.padding(bottom = 10.dp, start = 2.dp)
        )

        Box(modifier = Modifier.horizontalScroll(hScroll)) {
            Column(modifier = Modifier.border(1.dp, gridLine)) {
                // Header Row
                Row(modifier = Modifier.background(headerBg)) {
                    Box(
                        modifier = Modifier
                            .width(timeWidth)
                            .height(40.dp)
                            .border(0.5.dp, gridLine)
                            .padding(horizontal = 8.dp),
                        contentAlignment = Alignment.CenterStart
                    ) {
                        Text("Time", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = headerText)
                    }
                    WEEK_DAYS.forEach { day ->
                        Box(
                            modifier = Modifier
                                .width(cellWidth)
                                .height(40.dp)
                                .border(0.5.dp, gridLine)
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(day, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = headerText)
                        }
                    }
                }

                // Body Rows
                rows.forEachIndexed { rIdx, row ->
                    Row(modifier = Modifier.height(rowHeight)) {
                        // Time cell
                        Box(
                            modifier = Modifier
                                .width(timeWidth)
                                .fillMaxSize()
                                .background(timeBg)
                                .border(0.5.dp, gridLine)
                                .clickable { onTapTime(rIdx) }
                                .padding(horizontal = 6.dp, vertical = 6.dp)
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = "${row.startTime} -",
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    fontWeight = FontWeight.SemiBold,
                                    color = timeText
                                )
                                Text(
                                    text = row.endTime,
                                    style = MaterialTheme.typography.labelSmall.tabular(),
                                    color = timeText
                                )
                                if (row.alarmEnabled) {
                                    Icon(
                                        Icons.Default.Alarm,
                                        contentDescription = "Alarm active",
                                        tint = if (lightPaper) Color(0xFF0F766E) else Color(0xFF2DD4BF),
                                        modifier = Modifier.size(13.dp)
                                    )
                                }
                            }
                        }

                        // 7 Day cells
                        for (d in 0 until 7) {
                            val cell = row.cells.getOrNull(d) ?: WeeklyTimetableCell(colorKey = row.colorKey)
                            val hasContent = cell.title.isNotBlank()
                            val sw = timetableSwatchForKey(cell.colorKey)
                            val bg = when {
                                !hasContent -> emptyBg
                                lightPaper -> parseColor(sw.lightBgHex)
                                else -> parseColor(sw.darkBgHex)
                            }
                            val border = when {
                                !hasContent -> gridLine
                                lightPaper -> parseColor(sw.lightBorderHex)
                                else -> parseColor(sw.darkBorderHex)
                            }
                            val titleColor = if (lightPaper) Color(0xFF111827) else Color(0xFFF9FAFB)
                            val subColor = if (lightPaper) Color(0xFF374151) else Color(0xFFD1D5DB)

                            Box(
                                modifier = Modifier
                                    .width(cellWidth)
                                    .fillMaxSize()
                                    .background(bg)
                                    .border(1.25.dp, border)
                                    .clickable { onTapCell(rIdx, d) }
                                    .padding(horizontal = 7.dp, vertical = 6.dp)
                            ) {
                                if (hasContent) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            text = cell.title,
                                            fontSize = 11.5.sp,
                                            fontWeight = FontWeight.Bold,
                                            lineHeight = 13.5.sp,
                                            color = titleColor,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                        if (cell.subtitle.isNotBlank()) {
                                            Text(
                                                text = cell.subtitle,
                                                fontSize = 9.5.sp,
                                                lineHeight = 11.5.sp,
                                                color = subColor,
                                                maxLines = 3,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(16.dp))
    }
}

@Composable
private fun BulkWeeklyTimetableEditorList(
    rows: List<WeeklyTimetableRow>,
    onUpdateRow: (Int, WeeklyTimetableRow) -> Unit,
    onDeleteRow: (Int) -> Unit,
    onAddRow: () -> Unit
) {
    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(CharcoalBg),
        contentPadding = PaddingValues(12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        itemsIndexed(rows, key = { _, r -> r.id }) { idx, row ->
            val monCell = row.cells.getOrElse(0) { WeeklyTimetableCell(colorKey = row.colorKey) }
            val sunCell = row.cells.getOrElse(6) { WeeklyTimetableCell(colorKey = row.colorKey) }
            val sw = timetableSwatchForKey(row.colorKey)

            Surface(
                shape = RoundedCornerShape(16.dp),
                color = Color(0xFF181B22),
                border = BorderStroke(1.5.dp, parseColor(sw.darkBorderHex).copy(alpha = 0.7f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = row.startTime,
                            onValueChange = { onUpdateRow(idx, row.copy(startTime = it)) },
                            label = { Text("Start") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = row.endTime,
                            onValueChange = { onUpdateRow(idx, row.copy(endTime = it)) },
                            label = { Text("End") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("Alarm", style = MaterialTheme.typography.labelSmall, color = Color(0xFF9CA3AF))
                            Switch(
                                checked = row.alarmEnabled,
                                onCheckedChange = { onUpdateRow(idx, row.copy(alarmEnabled = it)) }
                            )
                        }
                        IconButton(onClick = { onDeleteRow(idx) }) {
                            Icon(Icons.Default.Delete, contentDescription = "Delete row", tint = StatusWeak)
                        }
                    }

                    // Color swatch strip
                    ColorSwatchPickerRow(
                        selectedKey = row.colorKey,
                        onSelectKey = { newKey ->
                            val newCells = row.cells.mapIndexed { i, c ->
                                if (i < 6) c.copy(colorKey = newKey) else c
                            }
                            onUpdateRow(idx, row.copy(colorKey = newKey, cells = newCells))
                        }
                    )

                    // Mon–Sat shared edit fields (updates all 6 weekday cells instantly!)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = monCell.title,
                            onValueChange = { newTitle ->
                                val newCells = row.cells.mapIndexed { i, c ->
                                    if (i < 6) c.copy(title = newTitle) else c
                                }
                                onUpdateRow(idx, row.copy(cells = newCells))
                            },
                            label = { Text("Mon–Sat Subject") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = monCell.subtitle,
                            onValueChange = { newSub ->
                                val newCells = row.cells.mapIndexed { i, c ->
                                    if (i < 6) c.copy(subtitle = newSub) else c
                                }
                                onUpdateRow(idx, row.copy(cells = newCells))
                            },
                            label = { Text("Topic / Notes") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    // Sunday independent edit fields (matches revision Sunday pattern in photos!)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = sunCell.title,
                            onValueChange = { newTitle ->
                                val newCells = row.cells.toMutableList()
                                newCells[6] = sunCell.copy(title = newTitle)
                                onUpdateRow(idx, row.copy(cells = newCells))
                            },
                            label = { Text("Sunday Title") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        OutlinedTextField(
                            value = sunCell.subtitle,
                            onValueChange = { newSub ->
                                val newCells = row.cells.toMutableList()
                                newCells[6] = sunCell.copy(subtitle = newSub)
                                onUpdateRow(idx, row.copy(cells = newCells))
                            },
                            label = { Text("Sunday Notes") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item {
            OutlinedButton(
                onClick = onAddRow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.Add, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Add Time Slot Row")
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun ColorSwatchPickerRow(
    selectedKey: String,
    onSelectKey: (String) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        TIMETABLE_SWATCHES.forEach { sw ->
            val selected = sw.key == selectedKey
            Box(
                modifier = Modifier
                    .minimumInteractiveComponentSize()
                    .size(32.dp)
                    .clip(CircleShape)
                    .background(parseColor(sw.dotHex))
                    .border(
                        width = if (selected) 2.5.dp else 1.dp,
                        color = if (selected) Color.White else Color.Transparent,
                        shape = CircleShape
                    )
                    .clickable { onSelectKey(sw.key) },
                contentAlignment = Alignment.Center
            ) {
                if (selected) {
                    Icon(Icons.Default.Check, contentDescription = sw.label, tint = Color.White, modifier = Modifier.size(16.dp))
                }
            }
        }
    }
}

private enum class ApplyScope(val label: String) {
    SINGLE_DAY("This Day"),
    MON_TO_SAT("Mon–Sat"),
    ALL_SEVEN_DAYS("All 7 Days")
}

@Composable
private fun EditTimetableCellDialog(
    dayName: String,
    timeLabel: String,
    initialCell: WeeklyTimetableCell,
    availableBookSubjects: List<String>,
    onApply: (WeeklyTimetableCell, ApplyScope) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf(initialCell.title) }
    var subtitle by remember { mutableStateOf(initialCell.subtitle) }
    var colorKey by remember { mutableStateOf(initialCell.colorKey) }
    var scope by remember {
        mutableStateOf(if (dayName == "Sunday") ApplyScope.SINGLE_DAY else ApplyScope.MON_TO_SAT)
    }

    ReviseUnifiedDialog(
        title = "$dayName · $timeLabel",
        subtitle = "Sync with book subject, customize notes & apply to days",
        onDismiss = onDismiss,
        confirmLabel = "Apply",
        onConfirm = {
            onApply(WeeklyTimetableCell(title.trim(), subtitle.trim(), colorKey), scope)
            onDismiss()
        }
    ) {
        OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            label = { Text("Subject Title (blank to clear)") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (availableBookSubjects.isNotEmpty()) {
            Spacer(Modifier.height(6.dp))
            Text("Sync from Book Subjects:", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                availableBookSubjects.forEach { subj ->
                    FilterChip(
                        selected = title.equals(subj, ignoreCase = true),
                        onClick = { title = subj },
                        label = { Text(subj, maxLines = 1) }
                    )
                }
            }
        }
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = subtitle,
            onValueChange = { subtitle = it },
            label = { Text("Subtitle / Books / Tasks") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Text("Cell Color", style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.height(6.dp))
        ColorSwatchPickerRow(selectedKey = colorKey, onSelectKey = { colorKey = it })
        Spacer(Modifier.height(10.dp))
        Text("Apply Change To", style = MaterialTheme.typography.labelMedium)
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ApplyScope.entries.forEach { s ->
                FilterChip(
                    selected = scope == s,
                    onClick = { scope = s },
                    label = { Text(s.label) }
                )
            }
        }
    }
}

@Composable
private fun EditTimetableRowTimeDialog(
    row: WeeklyTimetableRow,
    onSave: (start: String, end: String, alarmEnabled: Boolean) -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    var start by remember { mutableStateOf(row.startTime) }
    var end by remember { mutableStateOf(row.endTime) }
    var alarm by remember { mutableStateOf(row.alarmEnabled) }

    ReviseUnifiedDialog(
        title = "Edit Time Row",
        subtitle = "24-hour format (e.g., 05:00 – 06:30)",
        icon = Icons.Default.Alarm,
        onDismiss = onDismiss,
        confirmLabel = "Update",
        confirmEnabled = start.isNotBlank() && end.isNotBlank(),
        onConfirm = {
            onSave(start.trim(), end.trim(), alarm)
            onDismiss()
        }
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(value = start, onValueChange = { start = it }, label = { Text("Start") }, singleLine = true, modifier = Modifier.weight(1f))
            OutlinedTextField(value = end, onValueChange = { end = it }, label = { Text("End") }, singleLine = true, modifier = Modifier.weight(1f))
        }
        Spacer(Modifier.height(10.dp))
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            Text("Alarm at Start Time", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
            Switch(checked = alarm, onCheckedChange = { alarm = it })
        }
        Spacer(Modifier.height(8.dp))
        TextButton(
            onClick = {
                onDelete()
                onDismiss()
            }
        ) {
            Icon(Icons.Default.Delete, contentDescription = null, tint = StatusWeak, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(4.dp))
            Text("Remove This Time Row", color = StatusWeak)
        }
    }
}
