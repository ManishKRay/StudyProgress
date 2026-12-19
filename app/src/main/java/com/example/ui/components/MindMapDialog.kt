package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.ColdStartCard
import com.example.data.model.SubTopicItem
import com.example.export.ExportManager
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusReading
import com.example.ui.theme.StatusStrong
import com.example.ui.theme.StatusUnread
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.roundToInt

data class MindMapNode(
    val id: String,
    val label: String,
    val subtitle: String = "",
    val color: Color,
    val children: List<MindMapNode> = emptyList(),
    val linkedChapter: Chapter? = null,
    val subTopicItem: SubTopicItem? = null
)

private val mindMapMoshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
private val subTopicListAdapter = mindMapMoshi.adapter<List<SubTopicItem>>(
    Types.newParameterizedType(List::class.java, SubTopicItem::class.java)
)

fun buildBookMindMap(book: Book, chapters: List<Chapter>): MindMapNode {
    val ordered = chapters.sortedWith(compareBy({ it.orderIndex }, { it.startPage }))
    val overallPct = if (ordered.isEmpty()) 0 else ordered.sumOf { chapterProgressPercent(it) } / ordered.size

    val chapterNodes = ordered.map { ch ->
        val nodeColor = when {
            ch.isWeakPinned -> StatusWeak
            ch.status == ChapterStatus.MASTERED -> StatusMastered
            ch.rev1DoneAt != null || ch.rev2DoneAt != null || ch.rev3DoneAt != null -> StatusStrong
            ch.completedReadAt != null -> StatusDueToday
            ch.status == ChapterStatus.READING -> StatusReading
            else -> StatusUnread
        }
        val topics = runCatching { subTopicListAdapter.fromJson(ch.subTopicsJson) }.getOrNull().orEmpty()
        val byParent = topics.groupBy { it.parentId }
        val topicNodes = byParent[null].orEmpty().take(6).map { t ->
            val subNodes = byParent[t.id].orEmpty().take(4).map { st ->
                MindMapNode(
                    id = "st_${st.id}",
                    label = st.title,
                    color = if (st.isDone) StatusMastered else StatusDueToday,
                    linkedChapter = ch,
                    subTopicItem = st
                )
            }
            MindMapNode(
                id = "t_${t.id}",
                label = t.title,
                subtitle = if (subNodes.isNotEmpty()) "${subNodes.size} sub" else "",
                color = if (t.isDone) StatusMastered else nodeColor,
                children = subNodes,
                linkedChapter = ch,
                subTopicItem = t
            )
        }
        val pgPart = ch.pageRangeLabel.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
        MindMapNode(
            id = "ch_${ch.id}",
            label = ch.title,
            subtitle = "${chapterProgressPercent(ch)}%$pgPart",
            color = nodeColor,
            children = topicNodes,
            linkedChapter = ch
        )
    }

    return MindMapNode(
        id = "book_${book.id}",
        label = book.title,
        subtitle = "${book.subject} · $overallPct% · ${ordered.size} ch",
        color = Color(0xFF2DD4BF),
        children = chapterNodes
    )
}

fun buildChapterMindMap(chapter: Chapter): MindMapNode {
    val coldAdapter = mindMapMoshi.adapter<List<ColdStartCard>>(
        Types.newParameterizedType(List::class.java, ColdStartCard::class.java)
    )
    val allTopics = runCatching { subTopicListAdapter.fromJson(chapter.subTopicsJson) }.getOrNull().orEmpty()
    val byParent = allTopics.groupBy { it.parentId }

    fun toNode(item: SubTopicItem, depth: Int): MindMapNode {
        val color = when {
            item.isDone -> StatusMastered
            depth == 0 -> Color(0xFF2DD4BF)
            depth == 1 -> StatusReading
            else -> StatusDueToday
        }
        return MindMapNode(
            id = "node_${item.id}",
            label = item.title,
            subtitle = if (item.isDone) "Done" else "",
            color = color,
            children = if (depth < 2) byParent[item.id].orEmpty().take(5).map { toNode(it, depth + 1) } else emptyList(),
            linkedChapter = chapter,
            subTopicItem = item
        )
    }

    val branches = mutableListOf<MindMapNode>()
    val rootTopics = byParent[null].orEmpty()
    if (rootTopics.isNotEmpty()) {
        rootTopics.take(10).forEach { rootTopic ->
            branches.add(toNode(rootTopic, 0))
        }
    }

    val noteLines = chapter.notes.lines().map { it.trim().removePrefix("•").removePrefix("-").trim() }.filter { it.isNotBlank() }.take(6)
    if (noteLines.isNotEmpty()) {
        branches.add(
            MindMapNode(
                id = "branch_notes",
                label = "Key Notes (${noteLines.size})",
                color = StatusReading,
                children = noteLines.mapIndexed { idx, line ->
                    MindMapNode(id = "note_$idx", label = line.take(36), color = StatusReading, linkedChapter = chapter)
                },
                linkedChapter = chapter
            )
        )
    }

    val cueLines = chapter.cornellCues.lines().map { it.trim() }.filter { it.isNotBlank() }.take(5)
    if (cueLines.isNotEmpty()) {
        branches.add(
            MindMapNode(
                id = "branch_cues",
                label = "Cornell Cues",
                color = StatusDueToday,
                children = cueLines.mapIndexed { idx, line ->
                    MindMapNode(id = "cue_$idx", label = line.take(36), color = StatusDueToday, linkedChapter = chapter)
                },
                linkedChapter = chapter
            )
        )
    }

    val glossaryLines = chapter.bilingualGlossary.split(",", ";", "\n").map { it.trim() }.filter { it.isNotBlank() }.take(5)
    if (glossaryLines.isNotEmpty()) {
        branches.add(
            MindMapNode(
                id = "branch_glossary",
                label = "Glossary",
                color = Color(0xFF818CF8),
                children = glossaryLines.mapIndexed { idx, g ->
                    MindMapNode(id = "g_$idx", label = g.take(32), color = Color(0xFF818CF8), linkedChapter = chapter)
                },
                linkedChapter = chapter
            )
        )
    }

    val coldCards = runCatching { coldAdapter.fromJson(chapter.coldStartCardsJson) }.getOrNull().orEmpty().take(4)
    if (coldCards.isNotEmpty()) {
        branches.add(
            MindMapNode(
                id = "branch_quiz",
                label = "Self-Quiz (${coldCards.size})",
                color = StatusStrong,
                children = coldCards.map { c -> MindMapNode(id = "q_${c.id}", label = c.prompt.take(36), color = StatusStrong, linkedChapter = chapter) },
                linkedChapter = chapter
            )
        )
    }

    if (branches.isEmpty()) {
        val pgStep = chapter.pageRangeLabel.takeIf { it.isNotBlank() }?.let { "Read $it" } ?: "Read Chapter"
        branches.add(
            MindMapNode(
                id = "branch_empty",
                label = "Study Plan",
                color = StatusUnread,
                children = listOf(
                    MindMapNode("e1", pgStep, color = StatusReading, linkedChapter = chapter),
                    MindMapNode("e2", "Tap any node to add Topic", color = Color(0xFF2DD4BF), linkedChapter = chapter),
                    MindMapNode("e3", "Revise Day 1 · 4 · 7", color = StatusMastered, linkedChapter = chapter)
                ),
                linkedChapter = chapter
            )
        )
    }

    val pgPart = chapter.pageRangeLabel.takeIf { it.isNotBlank() }?.let { " · $it" }.orEmpty()
    return MindMapNode(
        id = "chapter_${chapter.id}",
        label = chapter.title,
        subtitle = "${chapterProgressPercent(chapter)}%$pgPart",
        color = Color(0xFF2DD4BF),
        children = branches,
        linkedChapter = chapter
    )
}

private data class PositionedNode(
    val node: MindMapNode,
    val centerXPx: Float,
    val centerYPx: Float,
    val widthDp: Float,
    val level: Int,
    val parentXPx: Float? = null,
    val parentYPx: Float? = null
)

@Composable
fun MindMapDialog(
    title: String,
    rootNode: MindMapNode,
    onSelectChapter: ((Chapter) -> Unit)? = null,
    onUpdateChapter: ((Chapter) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var zoom by remember { mutableFloatStateOf(0.85f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var editingNode by remember { mutableStateOf<MindMapNode?>(null) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(10.dp)
                .testTag("mind_map_dialog"),
            shape = RoundedCornerShape(22.dp),
            color = CharcoalBg,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                // Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AccountTree, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "Drag to pan · Tap node to edit · ${rootNode.children.size} branches",
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.4f) }) {
                        Icon(Icons.Default.Remove, contentDescription = "Zoom out")
                    }
                    IconButton(onClick = { zoom = (zoom + 0.15f).coerceAtMost(1.8f) }) {
                        Icon(Icons.Default.Add, contentDescription = "Zoom in")
                    }
                    IconButton(onClick = {
                        val file = exportMindMapPng(context, title, rootNode)
                        ExportManager.shareFile(context, file, "image/png", "Share Mind Map")
                    }) {
                        Icon(Icons.Default.Share, contentDescription = "Share Mind Map PNG", tint = MaterialTheme.colorScheme.primary)
                    }
                    IconButton(onClick = onDismiss) {
                        Icon(Icons.Default.Close, contentDescription = "Close Mind Map")
                    }
                }

                // Interactive Density-Aware 3-Level Canvas
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                panOffset += dragAmount
                            }
                        }
                        .background(CharcoalBg)
                ) {
                    val primary = MaterialTheme.colorScheme.primary
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(
                                scaleX = zoom,
                                scaleY = zoom,
                                translationX = panOffset.x,
                                translationY = panOffset.y
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        MindMapCanvasLayout(
                            root = rootNode,
                            centerBorderColor = primary,
                            onNodeClick = { node ->
                                if (onUpdateChapter != null && node.linkedChapter != null) {
                                    editingNode = node
                                } else if (node.linkedChapter != null && onSelectChapter != null) {
                                    onSelectChapter(node.linkedChapter)
                                    onDismiss()
                                }
                            }
                        )
                    }
                }

                // Bottom Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Tap any node to rename, add topic/sub-topic, or open",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            zoom = 0.85f
                            panOffset = Offset.Zero
                        },
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceVariant,
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Reset", maxLines = 1)
                    }
                }
            }
        }
    }

    // Inline Mind Map Node Editor (Rename / Add Topic or Sub-topic / Delete / Open Chapter)
    editingNode?.let { node ->
        val chapter = node.linkedChapter
        if (chapter != null && onUpdateChapter != null) {
            MindMapNodeEditorDialog(
                node = node,
                chapter = chapter,
                onSaveTitle = { newTitle ->
                    if (node.subTopicItem != null) {
                        val list = runCatching { subTopicListAdapter.fromJson(chapter.subTopicsJson) }.getOrNull().orEmpty()
                        val updated = list.map { if (it.id == node.subTopicItem.id) it.copy(title = newTitle) else it }
                        onUpdateChapter(chapter.copy(subTopicsJson = subTopicListAdapter.toJson(updated)))
                    } else {
                        onUpdateChapter(chapter.copy(title = newTitle))
                    }
                    editingNode = null
                },
                onAddChild = { childTitle ->
                    val list = runCatching { subTopicListAdapter.fromJson(chapter.subTopicsJson) }.getOrNull().orEmpty().toMutableList()
                    list.add(
                        SubTopicItem(
                            id = UUID.randomUUID().toString(),
                            title = childTitle,
                            isDone = false,
                            parentId = node.subTopicItem?.id // null adds a root Topic under chapter; non-null adds a Sub-topic!
                        )
                    )
                    onUpdateChapter(chapter.copy(subTopicsJson = subTopicListAdapter.toJson(list)))
                    editingNode = null
                },
                onDeleteNode = if (node.subTopicItem != null) {
                    {
                        val targetId = node.subTopicItem.id
                        val list = runCatching { subTopicListAdapter.fromJson(chapter.subTopicsJson) }.getOrNull().orEmpty()
                        val updated = list.filter { it.id != targetId && it.parentId != targetId }
                        onUpdateChapter(chapter.copy(subTopicsJson = subTopicListAdapter.toJson(updated)))
                        editingNode = null
                    }
                } else null,
                onOpenChapter = onSelectChapter?.let { opener ->
                    {
                        editingNode = null
                        opener(chapter)
                        onDismiss()
                    }
                },
                onDismiss = { editingNode = null }
            )
        }
    }
}

@Composable
private fun MindMapNodeEditorDialog(
    node: MindMapNode,
    chapter: Chapter,
    onSaveTitle: (String) -> Unit,
    onAddChild: (String) -> Unit,
    onDeleteNode: (() -> Unit)?,
    onOpenChapter: (() -> Unit)?,
    onDismiss: () -> Unit
) {
    var editedTitle by remember(node.id) { mutableStateOf(node.label) }
    var newChildTitle by remember(node.id) { mutableStateOf("") }
    val isTopic = node.subTopicItem != null

    ReviseUnifiedDialog(
        title = if (isTopic) "Edit Topic / Sub-topic" else "Edit Chapter Node",
        subtitle = chapter.title,
        icon = Icons.Default.Edit,
        onDismiss = onDismiss,
        confirmLabel = "Save",
        confirmEnabled = editedTitle.isNotBlank(),
        onConfirm = { onSaveTitle(editedTitle.trim()) }
    ) {
        OutlinedTextField(
            value = editedTitle,
            onValueChange = { editedTitle = it },
            label = { Text("Node Title") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(10.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = newChildTitle,
                onValueChange = { newChildTitle = it },
                label = { Text(if (isTopic) "Add Sub-topic" else "Add Topic") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            Button(
                onClick = {
                    val t = newChildTitle.trim()
                    if (t.isNotBlank()) onAddChild(t)
                },
                enabled = newChildTitle.isNotBlank(),
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg),
                shape = RoundedCornerShape(10.dp)
            ) {
                Text("Add")
            }
        }
        Spacer(Modifier.height(8.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (onDeleteNode != null) {
                TextButton(onClick = onDeleteNode) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = StatusWeak)
                    Spacer(Modifier.width(4.dp))
                    Text("Delete", color = StatusWeak)
                }
            } else {
                Spacer(Modifier.width(1.dp))
            }
            if (onOpenChapter != null) {
                OutlinedButton(onClick = onOpenChapter) {
                    Text("Open Chapter")
                }
            }
        }
    }
}

@Composable
private fun MindMapCanvasLayout(
    root: MindMapNode,
    centerBorderColor: Color,
    onNodeClick: (MindMapNode) -> Unit
) {
    val density = LocalDensity.current
    val placedNodes = remember(root, density) {
        with(density) {
            val l1GapX = 215.dp.toPx()
            val l2GapX = 180.dp.toPx()
            val unitStepY = 54.dp.toPx()
            val minBranchStepY = 76.dp.toPx()

            fun subtreeHeight(n: MindMapNode): Float {
                if (n.children.isEmpty()) return unitStepY
                val childSum = n.children.take(5).sumOf { child ->
                    maxOf(unitStepY.toDouble(), child.children.take(3).size * 38.dp.toPx().toDouble())
                }.toFloat()
                return maxOf(minBranchStepY, childSum)
            }

            val items = mutableListOf<PositionedNode>()
            val leftItems = root.children.filterIndexed { idx, _ -> idx % 2 == 1 }
            val rightItems = root.children.filterIndexed { idx, _ -> idx % 2 == 0 }

            fun layoutSide(side: Float, list: List<MindMapNode>) {
                if (list.isEmpty()) return
                val heights = list.map { subtreeHeight(it) }
                val totalH = heights.sum()
                var cursorY = -totalH / 2f
                list.forEachIndexed { i, branch ->
                    val h = heights[i]
                    val bx = side * l1GapX
                    val by = cursorY + h / 2f
                    cursorY += h
                    items.add(
                        PositionedNode(
                            node = branch,
                            centerXPx = bx,
                            centerYPx = by,
                            widthDp = 152f,
                            level = 1,
                            parentXPx = 0f,
                            parentYPx = 0f
                        )
                    )
                    // Render level-2 children (topics / sub-topics!) with zero overlap
                    val visibleKids = branch.children.take(5)
                    if (visibleKids.isNotEmpty()) {
                        val subStep = 48.dp.toPx()
                        val subTotal = (visibleKids.size - 1) * subStep
                        visibleKids.forEachIndexed { j, kid ->
                            val kx = bx + side * l2GapX
                            val ky = by - subTotal / 2f + j * subStep
                            items.add(
                                PositionedNode(
                                    node = kid,
                                    centerXPx = kx,
                                    centerYPx = ky,
                                    widthDp = 132f,
                                    level = 2,
                                    parentXPx = bx,
                                    parentYPx = by
                                )
                            )
                        }
                    }
                }
            }

            layoutSide(-1f, leftItems)
            layoutSide(1f, rightItems)
            items
        }
    }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Curved Bézier connector lines using exact same density-aware coordinates
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f
            placedNodes.forEach { p ->
                val sx = cx + (p.parentXPx ?: 0f)
                val sy = cy + (p.parentYPx ?: 0f)
                val tx = cx + p.centerXPx
                val ty = cy + p.centerYPx
                val dir = if (tx >= sx) 1f else -1f
                val path = Path().apply {
                    moveTo(sx, sy)
                    cubicTo(
                        sx + dir * 70f, sy,
                        tx - dir * 60f, ty,
                        tx, ty
                    )
                }
                drawPath(
                    path = path,
                    color = p.node.color.copy(alpha = if (p.level == 1) 0.7f else 0.45f),
                    style = Stroke(width = if (p.level == 1) 3.5f else 2f)
                )
            }
        }

        // Center Node
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF181B22),
            border = BorderStroke(2.dp, centerBorderColor),
            modifier = Modifier
                .width(156.dp)
                .clickable { onNodeClick(root) }
        ) {
            Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = root.label,
                    style = MaterialTheme.typography.titleSmall,
                    color = Color(0xFFF3F4F6),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    fontWeight = FontWeight.Bold
                )
                if (root.subtitle.isNotBlank()) {
                    Text(
                        text = root.subtitle,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = centerBorderColor,
                        maxLines = 1
                    )
                }
            }
        }

        // Positioned Level-1 & Level-2 Nodes
        placedNodes.forEach { p ->
            Surface(
                shape = RoundedCornerShape(if (p.level == 1) 12.dp else 10.dp),
                color = if (p.level == 1) Color(0xFF181B22) else Color(0xFF12151C),
                border = BorderStroke(if (p.level == 1) 1.5.dp else 1.dp, p.node.color.copy(alpha = if (p.level == 1) 0.85f else 0.65f)),
                modifier = Modifier
                    .offset { IntOffset(p.centerXPx.roundToInt(), p.centerYPx.roundToInt()) }
                    .width(p.widthDp.dp)
                    .clickable { onNodeClick(p.node) }
            ) {
                Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = if (p.level == 1) 6.dp else 4.dp)) {
                    Text(
                        text = p.node.label,
                        style = if (p.level == 1) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelSmall,
                        color = Color(0xFFF3F4F6),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (p.node.subtitle.isNotBlank()) {
                        Text(
                            text = p.node.subtitle,
                            style = MaterialTheme.typography.labelSmall.tabular(),
                            color = p.node.color,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    } else if (p.level == 2 && p.node.children.isNotEmpty()) {
                        Text(
                            text = p.node.children.joinToString(" · ") { it.label },
                            style = MaterialTheme.typography.labelSmall,
                            color = Color(0xFF9CA3AF),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }
}

private fun exportMindMapPng(context: Context, title: String, root: MindMapNode): File {
    val w = 1600
    val h = maxOf(960, 280 + (root.children.size * 90))
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val c = android.graphics.Canvas(bmp)
    c.drawColor(android.graphics.Color.parseColor("#0F1115"))

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#2DD4BF")
        textSize = 36f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val boxPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#181B22")
        style = Paint.Style.FILL
    }
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#F3F4F6")
        textSize = 21f
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#9CA3AF")
        textSize = 16f
    }
    val linePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeWidth = 3f
    }

    c.drawText("Mind Map · $title", 48f, 58f, titlePaint)

    val cx = w / 2f
    val cy = h / 2f + 20f
    val left = root.children.filterIndexed { i, _ -> i % 2 == 1 }
    val right = root.children.filterIndexed { i, _ -> i % 2 == 0 }

    fun drawSide(side: Float, list: List<MindMapNode>) {
        if (list.isEmpty()) return
        val step = minOf(130f, (h - 220f) / list.size.coerceAtLeast(1))
        val topY = cy - ((list.size - 1) * step) / 2f
        list.forEachIndexed { i, node ->
            val nx = cx + side * 420f
            val ny = topY + i * step
            linePaint.color = node.color.toArgb()
            val p = android.graphics.Path().apply {
                moveTo(cx, cy)
                cubicTo(cx + side * 200f, cy, nx - side * 120f, ny, nx, ny)
            }
            c.drawPath(p, linePaint)
            val rect = RectF(nx - 140f, ny - 34f, nx + 140f, ny + 34f)
            c.drawRoundRect(rect, 14f, 14f, boxPaint)
            c.drawRoundRect(rect, 14f, 14f, linePaint)
            c.drawText(node.label.take(24), rect.left + 14f, rect.top + 28f, textPaint)
            val detail = node.subtitle.ifBlank { node.children.take(2).joinToString(" · ") { it.label } }
            if (detail.isNotBlank()) c.drawText(detail.take(30), rect.left + 14f, rect.top + 52f, subPaint)
        }
    }

    drawSide(-1f, left)
    drawSide(1f, right)

    val centerRect = RectF(cx - 165f, cy - 48f, cx + 165f, cy + 48f)
    linePaint.color = root.color.toArgb()
    c.drawRoundRect(centerRect, 18f, 18f, boxPaint)
    c.drawRoundRect(centerRect, 18f, 18f, linePaint)
    c.drawText(root.label.take(22), centerRect.left + 20f, centerRect.top + 42f, textPaint)
    if (root.subtitle.isNotBlank()) c.drawText(root.subtitle.take(30), centerRect.left + 20f, centerRect.top + 72f, subPaint)

    val dir = File(context.filesDir, "exports").apply { mkdirs() }
    val out = File(dir, "studyprogress_mindmap_${System.currentTimeMillis()}.png")
    FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
    return out
}
