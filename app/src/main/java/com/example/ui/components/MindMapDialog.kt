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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Remove
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import kotlin.math.roundToInt

data class MindMapNode(
    val id: String,
    val label: String,
    val subtitle: String = "",
    val color: Color,
    val children: List<MindMapNode> = emptyList(),
    val linkedChapter: Chapter? = null
)

fun buildBookMindMap(book: Book, chapters: List<Chapter>): MindMapNode {
    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    val subAdapter = moshi.adapter<List<SubTopicItem>>(Types.newParameterizedType(List::class.java, SubTopicItem::class.java))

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
        val topics = runCatching { subAdapter.fromJson(ch.subTopicsJson) }.getOrNull().orEmpty()
        val rootTopics = topics.filter { it.parentId == null }.take(5).map { t ->
            MindMapNode(
                id = "t_${t.id}",
                label = t.title,
                color = if (t.isDone) StatusMastered else nodeColor
            )
        }
        MindMapNode(
            id = "ch_${ch.id}",
            label = ch.title,
            subtitle = "${chapterProgressPercent(ch)}% · p.${ch.startPage}-${ch.endPage}",
            color = nodeColor,
            children = rootTopics,
            linkedChapter = ch
        )
    }

    return MindMapNode(
        id = "book_${book.id}",
        label = book.title,
        subtitle = "${book.subject} · $overallPct% · ${ordered.size} chapters",
        color = Color(0xFF2DD4BF),
        children = chapterNodes
    )
}

fun buildChapterMindMap(chapter: Chapter): MindMapNode {
    val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    val subAdapter = moshi.adapter<List<SubTopicItem>>(Types.newParameterizedType(List::class.java, SubTopicItem::class.java))
    val coldAdapter = moshi.adapter<List<ColdStartCard>>(Types.newParameterizedType(List::class.java, ColdStartCard::class.java))

    val allTopics = runCatching { subAdapter.fromJson(chapter.subTopicsJson) }.getOrNull().orEmpty()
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
            children = if (depth < 2) byParent[item.id].orEmpty().take(5).map { toNode(it, depth + 1) } else emptyList()
        )
    }

    val branches = mutableListOf<MindMapNode>()

    val rootTopics = byParent[null].orEmpty()
    if (rootTopics.isNotEmpty()) {
        branches.add(
            MindMapNode(
                id = "branch_topics",
                label = "Topics (${rootTopics.size})",
                color = Color(0xFF2DD4BF),
                children = rootTopics.take(8).map { toNode(it, 0) }
            )
        )
    }

    val noteLines = chapter.notes.lines().map { it.trim().removePrefix("•").removePrefix("-").trim() }.filter { it.isNotBlank() }.take(6)
    if (noteLines.isNotEmpty()) {
        branches.add(
            MindMapNode(
                id = "branch_notes",
                label = "Key Notes (${noteLines.size})",
                color = StatusReading,
                children = noteLines.mapIndexed { idx, line ->
                    MindMapNode(id = "note_$idx", label = line.take(36), color = StatusReading)
                }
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
                    MindMapNode(id = "cue_$idx", label = line.take(36), color = StatusDueToday)
                }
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
                    MindMapNode(id = "g_$idx", label = g.take(32), color = Color(0xFF818CF8))
                }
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
                children = coldCards.map { c -> MindMapNode(id = "q_${c.id}", label = c.prompt.take(36), color = StatusStrong) }
            )
        )
    }

    if (branches.isEmpty()) {
        branches.add(
            MindMapNode(
                id = "branch_empty",
                label = "Study Plan",
                color = StatusUnread,
                children = listOf(
                    MindMapNode("e1", "Read p.${chapter.startPage}-${chapter.endPage}", color = StatusReading),
                    MindMapNode("e2", "Add Topics & Sub-topics", color = Color(0xFF2DD4BF)),
                    MindMapNode("e3", "Revise Day 1 · 4 · 7", color = StatusMastered)
                )
            )
        )
    }

    return MindMapNode(
        id = "chapter_${chapter.id}",
        label = chapter.title,
        subtitle = "${chapterProgressPercent(chapter)}% · p.${chapter.startPage}-${chapter.endPage}",
        color = Color(0xFF2DD4BF),
        children = branches
    )
}

@Composable
fun MindMapDialog(
    title: String,
    rootNode: MindMapNode,
    onSelectChapter: ((Chapter) -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var zoom by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .padding(12.dp)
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
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.AccountTree, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        Text(
                            "Drag to pan · ${rootNode.children.size} branches",
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    IconButton(onClick = { zoom = (zoom - 0.15f).coerceAtLeast(0.55f) }) {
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

                // Interactive Canvas Area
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
                                node.linkedChapter?.let { ch ->
                                    onSelectChapter?.invoke(ch)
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
                        text = if (onSelectChapter != null) "Tap a chapter node to open it" else "Built from your chapter outline & notes",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = {
                            zoom = 1f
                            panOffset = Offset.Zero
                        },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.surfaceVariant, contentColor = MaterialTheme.colorScheme.onSurface),
                        shape = RoundedCornerShape(10.dp)
                    ) {
                        Text("Reset View")
                    }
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
    val children = root.children
    val branchGapPx = 92f
    val leftItems = children.filterIndexed { idx, _ -> idx % 2 == 1 }
    val rightItems = children.filterIndexed { idx, _ -> idx % 2 == 0 }

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        // Curved Bézier connector lines
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cx = size.width / 2f
            val cy = size.height / 2f

            fun drawBranch(side: Float, list: List<MindMapNode>) {
                val count = list.size
                if (count == 0) return
                val totalHeight = (count - 1) * branchGapPx
                list.forEachIndexed { i, node ->
                    val targetX = cx + side * 240f
                    val targetY = cy - (totalHeight / 2f) + (i * branchGapPx)
                    val path = Path().apply {
                        moveTo(cx, cy)
                        cubicTo(
                            cx + side * 120f, cy,
                            targetX - side * 80f, targetY,
                            targetX, targetY
                        )
                    }
                    drawPath(
                        path = path,
                        color = node.color.copy(alpha = 0.65f),
                        style = Stroke(width = 3.5f)
                    )
                    // Sub-node hairline connectors
                    node.children.take(3).forEachIndexed { j, sub ->
                        val subX = targetX + side * 185f
                        val subY = targetY + ((j - (node.children.take(3).size - 1) / 2f) * 38f)
                        val subPath = Path().apply {
                            moveTo(targetX, targetY)
                            cubicTo(
                                targetX + side * 90f, targetY,
                                subX - side * 70f, subY,
                                subX, subY
                            )
                        }
                        drawPath(
                            path = subPath,
                            color = sub.color.copy(alpha = 0.4f),
                            style = Stroke(width = 2f)
                        )
                    }
                }
            }

            drawBranch(-1f, leftItems)
            drawBranch(1f, rightItems)
        }

        // Center Node
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = Color(0xFF181B22),
            border = BorderStroke(2.dp, centerBorderColor),
            modifier = Modifier.width(156.dp)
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

        // Branch Nodes (positioned symmetrically around center)
        MindMapSideNodes(
            side = -1,
            list = leftItems,
            branchGapPx = branchGapPx,
            onNodeClick = onNodeClick
        )
        MindMapSideNodes(
            side = 1,
            list = rightItems,
            branchGapPx = branchGapPx,
            onNodeClick = onNodeClick
        )
    }
}

@Composable
private fun MindMapSideNodes(
    side: Int,
    list: List<MindMapNode>,
    branchGapPx: Float,
    onNodeClick: (MindMapNode) -> Unit
) {
    val totalHeight = (list.size - 1) * branchGapPx
    list.forEachIndexed { i, node ->
        val dx = side * 240
        val dy = (-(totalHeight / 2f) + (i * branchGapPx)).roundToInt()
        Surface(
            shape = RoundedCornerShape(12.dp),
            color = Color(0xFF181B22),
            border = BorderStroke(1.5.dp, node.color.copy(alpha = 0.8f)),
            modifier = Modifier
                .offset { IntOffset(dx, dy) }
                .width(142.dp)
                .clickable { onNodeClick(node) }
        ) {
            Column(modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)) {
                Text(
                    text = node.label,
                    style = MaterialTheme.typography.labelMedium,
                    color = Color(0xFFF3F4F6),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (node.subtitle.isNotBlank()) {
                    Text(
                        text = node.subtitle,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = node.color,
                        maxLines = 1
                    )
                } else if (node.children.isNotEmpty()) {
                    Text(
                        text = node.children.take(2).joinToString(" · ") { it.label },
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

private fun exportMindMapPng(context: Context, title: String, root: MindMapNode): File {
    val w = 1400
    val h = maxOf(860, 260 + (root.children.size * 70))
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
        textSize = 22f
    }
    val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = android.graphics.Color.parseColor("#9CA3AF")
        textSize = 17f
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
        val step = minOf(120f, (h - 200f) / list.size.coerceAtLeast(1))
        val topY = cy - ((list.size - 1) * step) / 2f
        list.forEachIndexed { i, node ->
            val nx = cx + side * 380f
            val ny = topY + i * step
            linePaint.color = node.color.toArgb()
            val p = android.graphics.Path().apply {
                moveTo(cx, cy)
                cubicTo(cx + side * 190f, cy, nx - side * 120f, ny, nx, ny)
            }
            c.drawPath(p, linePaint)
            val rect = RectF(nx - 140f, ny - 34f, nx + 140f, ny + 34f)
            c.drawRoundRect(rect, 14f, 14f, boxPaint)
            c.drawRoundRect(rect, 14f, 14f, linePaint)
            c.drawText(node.label.take(22), rect.left + 16f, rect.top + 30f, textPaint)
            val detail = node.subtitle.ifBlank { node.children.take(2).joinToString(" · ") { it.label } }
            if (detail.isNotBlank()) c.drawText(detail.take(30), rect.left + 16f, rect.top + 54f, subPaint)
        }
    }

    drawSide(-1f, left)
    drawSide(1f, right)

    val centerRect = RectF(cx - 160f, cy - 48f, cx + 160f, cy + 48f)
    linePaint.color = root.color.toArgb()
    c.drawRoundRect(centerRect, 18f, 18f, boxPaint)
    c.drawRoundRect(centerRect, 18f, 18f, linePaint)
    c.drawText(root.label.take(22), centerRect.left + 20f, centerRect.top + 42f, textPaint)
    if (root.subtitle.isNotBlank()) c.drawText(root.subtitle.take(30), centerRect.left + 20f, centerRect.top + 72f, subPaint)

    val dir = File(context.filesDir, "exports").apply { mkdirs() }
    val out = File(dir, "revise147_mindmap_${System.currentTimeMillis()}.png")
    FileOutputStream(out).use { bmp.compress(Bitmap.CompressFormat.PNG, 95, it) }
    return out
}
