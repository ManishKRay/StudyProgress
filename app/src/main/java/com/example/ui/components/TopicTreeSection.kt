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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.data.model.SubTopicItem
import com.example.ui.theme.ReviseTextInputDialog
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusUnread
import com.example.ui.theme.tabular
import java.util.UUID

@Composable
fun TopicTreeSection(
    items: List<SubTopicItem>,
    onItemsChanged: (List<SubTopicItem>) -> Unit,
    modifier: Modifier = Modifier
) {
    var addingParent by remember { mutableStateOf<Pair<String?, String>?>(null) } // (parentId, promptTitle)
    var editingItem by remember { mutableStateOf<SubTopicItem?>(null) }

    val totalCount = items.size
    val doneCount = items.count { it.isDone }
    val pct = if (totalCount == 0) 0 else (doneCount * 100 / totalCount)
    val frac = if (totalCount == 0) 0f else (doneCount.toFloat() / totalCount)

    val byParent = remember(items) { items.groupBy { it.parentId } }
    val rootTopics = byParent[null].orEmpty()

    fun deleteWithDescendants(targetId: String): List<SubTopicItem> {
        val toRemove = mutableSetOf(targetId)
        var changed = true
        while (changed) {
            changed = false
            for (item in items) {
                if (item.parentId != null && item.parentId in toRemove && item.id !in toRemove) {
                    toRemove.add(item.id)
                    changed = true
                }
            }
        }
        return items.filterNot { it.id in toRemove }
    }

    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .testTag("topic_tree_section")
    ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Topics & Sub-Topics ($doneCount/$totalCount · $pct%)",
                        style = MaterialTheme.typography.titleSmall.tabular()
                    )
                    Text(
                        text = "Organize chapter into Topic → Sub-topic → Point",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                TextButton(
                    onClick = { addingParent = null to "Add Topic" },
                    modifier = Modifier.testTag("add_root_topic_btn")
                ) {
                    Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Topic")
                }
            }

            if (totalCount > 0) {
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
                                .background(if (pct == 100) StatusMastered else MaterialTheme.colorScheme.primary)
                        )
                    }
                }
            }

            if (rootTopics.isEmpty()) {
                Text(
                    text = "No topics yet — tap + Topic to break this chapter down into sub-topics.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(vertical = 4.dp)
                )
            } else {
                rootTopics.forEach { topic ->
                    val subTopics = byParent[topic.id].orEmpty()
                    TopicNodeRow(
                        item = topic,
                        level = 0,
                        childProgress = if (subTopics.isNotEmpty()) "${subTopics.count { it.isDone }}/${subTopics.size}" else null,
                        onToggleDone = { checked ->
                            onItemsChanged(items.map { if (it.id == topic.id) it.copy(isDone = checked) else it })
                        },
                        onAddChild = { addingParent = topic.id to "Add Sub-Topic under '${topic.title}'" },
                        onEdit = { editingItem = topic },
                        onDelete = { onItemsChanged(deleteWithDescendants(topic.id)) }
                    )

                    subTopics.forEach { sub ->
                        val leafItems = byParent[sub.id].orEmpty()
                        TopicNodeRow(
                            item = sub,
                            level = 1,
                            childProgress = if (leafItems.isNotEmpty()) "${leafItems.count { it.isDone }}/${leafItems.size}" else null,
                            onToggleDone = { checked ->
                                onItemsChanged(items.map { if (it.id == sub.id) it.copy(isDone = checked) else it })
                            },
                            onAddChild = { addingParent = sub.id to "Add Sub-Point under '${sub.title}'" },
                            onEdit = { editingItem = sub },
                            onDelete = { onItemsChanged(deleteWithDescendants(sub.id)) }
                        )

                        leafItems.forEach { leaf ->
                            TopicNodeRow(
                                item = leaf,
                                level = 2,
                                childProgress = null,
                                onToggleDone = { checked ->
                                    onItemsChanged(items.map { if (it.id == leaf.id) it.copy(isDone = checked) else it })
                                },
                                onAddChild = null,
                                onEdit = { editingItem = leaf },
                                onDelete = { onItemsChanged(deleteWithDescendants(leaf.id)) }
                            )
                        }
                    }
                }
            }
        }
    }

    addingParent?.let { (parentId, dialogTitle) ->
        ReviseTextInputDialog(
            title = dialogTitle,
            label = if (parentId == null) "Topic Name" else "Sub-Topic / Point Name",
            placeholder = when {
                parentId == null -> "e.g., Fundamental Rights"
                else -> "e.g., Article 14–18 Equality"
            },
            singleLine = true,
            confirmLabel = "Add",
            onConfirm = { title ->
                val clean = title.trim()
                if (clean.isNotEmpty()) {
                    onItemsChanged(
                        items + SubTopicItem(
                            id = UUID.randomUUID().toString(),
                            title = clean,
                            parentId = parentId
                        )
                    )
                }
            },
            onDismiss = { addingParent = null }
        )
    }

    editingItem?.let { item ->
        ReviseTextInputDialog(
            title = "Rename Item",
            initialValue = item.title,
            label = "Title",
            singleLine = true,
            confirmLabel = "Save",
            onConfirm = { newTitle ->
                val clean = newTitle.trim()
                if (clean.isNotEmpty()) {
                    onItemsChanged(items.map { if (it.id == item.id) it.copy(title = clean) else it })
                }
            },
            onDismiss = { editingItem = null }
        )
    }
}

@Composable
private fun TopicNodeRow(
    item: SubTopicItem,
    level: Int,
    childProgress: String?,
    onToggleDone: (Boolean) -> Unit,
    onAddChild: (() -> Unit)?,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val startIndent = (level * 18).dp
    val accent = when (level) {
        0 -> MaterialTheme.colorScheme.primary
        1 -> MaterialTheme.colorScheme.secondary
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = startIndent)
    ) {
        if (level > 0) {
            Box(
                modifier = Modifier
                    .width(2.dp)
                    .height(28.dp)
                    .background(accent.copy(alpha = 0.35f))
            )
            Spacer(Modifier.width(4.dp))
        }
        Checkbox(
            checked = item.isDone,
            onCheckedChange = onToggleDone,
            colors = CheckboxDefaults.colors(checkedColor = StatusMastered)
        )
        Column(
            modifier = Modifier
                .weight(1f)
                .clickable(onClick = onEdit)
        ) {
            Text(
                text = item.title,
                style = when (level) {
                    0 -> MaterialTheme.typography.bodyMedium
                    else -> MaterialTheme.typography.bodySmall
                },
                fontWeight = if (level == 0) FontWeight.SemiBold else FontWeight.Normal,
                textDecoration = if (item.isDone) TextDecoration.LineThrough else TextDecoration.None,
                color = if (item.isDone) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
            )
            if (childProgress != null) {
                Text(
                    text = "$childProgress done",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = accent
                )
            }
        }
        if (onAddChild != null) {
            IconButton(onClick = onAddChild) {
                Icon(
                    Icons.Default.Add,
                    contentDescription = "Add nested sub-topic",
                    tint = accent,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
        IconButton(onClick = onEdit) {
            Icon(
                Icons.Default.Edit,
                contentDescription = "Rename topic",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
        IconButton(onClick = onDelete) {
            Icon(
                Icons.Default.Close,
                contentDescription = "Remove topic",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
