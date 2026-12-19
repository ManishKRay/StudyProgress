package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Folder
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.filled.FolderOpen
import androidx.compose.material.icons.filled.Palette
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular

data class FolderColorOption(val key: String, val label: String, val color: Color)

val FOLDER_COLOR_OPTIONS: List<FolderColorOption> = listOf(
    FolderColorOption("teal", "Teal", Color(0xFF14B8A6)),
    FolderColorOption("amber", "Amber", Color(0xFFF59E0B)),
    FolderColorOption("indigo", "Indigo", Color(0xFF6366F1)),
    FolderColorOption("rose", "Rose", Color(0xFFF43F5E)),
    FolderColorOption("emerald", "Emerald", Color(0xFF10B981)),
    FolderColorOption("sky", "Sky", Color(0xFF0EA5E9))
)

fun resolveFolderColor(colorKey: String?, fallback: Color): Color =
    FOLDER_COLOR_OPTIONS.firstOrNull { it.key.equals(colorKey, ignoreCase = true) }?.color ?: fallback

/**
 * Pure-Kotlin helpers for nested Folder / Sub-folder paths separated by "/".
 * Example: "  Polity / Modern / Notes  " -> "Polity/Modern/Notes".
 */
object FolderPathUtils {
    fun normalize(raw: String?): String {
        if (raw.isNullOrBlank()) return ""
        return raw.split("/")
            .map { it.trim() }
            .filter { it.isNotBlank() }
            .joinToString("/")
    }

    fun segments(path: String): List<String> =
        normalize(path).split("/").filter { it.isNotBlank() }

    fun displayName(path: String): String =
        segments(path).lastOrNull().orEmpty()

    fun parentOf(path: String): String {
        val parts = segments(path)
        return if (parts.size <= 1) "" else parts.dropLast(1).joinToString("/")
    }

    fun join(parent: String, childName: String): String {
        val p = normalize(parent)
        val c = normalize(childName)
        return when {
            p.isBlank() -> c
            c.isBlank() -> p
            else -> "$p/$c"
        }
    }

    fun isSameOrDescendant(path: String, folder: String): Boolean {
        val p = normalize(path)
        val f = normalize(folder)
        if (f.isBlank()) return true
        return p.equals(f, ignoreCase = true) || p.startsWith("$f/", ignoreCase = true)
    }

    /**
     * Collects all known folder paths (explicit custom folders + inferred parent paths from items).
     */
    fun allFolderPaths(itemPaths: Collection<String>, customFolders: Collection<String>): List<String> {
        val out = linkedMapOf<String, String>()
        fun addWithAncestors(raw: String) {
            val parts = segments(raw)
            for (i in 1..parts.size) {
                val sub = parts.take(i).joinToString("/")
                val key = sub.lowercase()
                if (key !in out) out[key] = sub
            }
        }
        customFolders.forEach { addWithAncestors(it) }
        itemPaths.forEach { addWithAncestors(it) }
        return out.values.sortedBy { it.lowercase() }
    }

    /**
     * Returns immediate child folders under [currentFolder] ("" means root level).
     */
    fun directChildFolders(allPaths: Collection<String>, currentFolder: String): List<String> {
        val cur = normalize(currentFolder)
        val curSegs = segments(cur)
        val seen = linkedMapOf<String, String>()
        allPaths.forEach { raw ->
            val segs = segments(raw)
            if (segs.size > curSegs.size) {
                val matchesPrefix = curSegs.indices.all { i -> segs[i].equals(curSegs[i], ignoreCase = true) }
                if (matchesPrefix) {
                    val child = segs.take(curSegs.size + 1).joinToString("/")
                    val key = child.lowercase()
                    if (key !in seen) seen[key] = child
                }
            }
        }
        return seen.values.sortedBy { displayName(it).lowercase() }
    }
}

@Composable
fun FolderBreadcrumbBar(
    currentPath: String,
    rootLabel: String = "All Folders",
    onNavigateTo: (String) -> Unit,
    onCreateFolderHere: () -> Unit,
    modifier: Modifier = Modifier
) {
    val segs = remember(currentPath) { FolderPathUtils.segments(currentPath) }
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .horizontalScroll(rememberScrollState()),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val atRoot = segs.isEmpty()
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = if (atRoot) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.clickable { onNavigateTo("") }
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        if (atRoot) Icons.Default.FolderOpen else Icons.Default.Folder,
                        contentDescription = null,
                        tint = if (atRoot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        rootLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = if (atRoot) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1
                    )
                }
            }
            segs.forEachIndexed { idx, seg ->
                Icon(
                    Icons.Default.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(16.dp)
                )
                val targetPath = segs.take(idx + 1).joinToString("/")
                val isCurrent = idx == segs.lastIndex
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier = Modifier.clickable { onNavigateTo(targetPath) }
                ) {
                    Text(
                        seg,
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (isCurrent) FontWeight.SemiBold else FontWeight.Normal,
                        color = if (isCurrent) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                    )
                }
            }
        }
        IconButton(
            onClick = onCreateFolderHere,
            modifier = Modifier.testTag("create_folder_btn")
        ) {
            Icon(
                Icons.Default.CreateNewFolder,
                contentDescription = "New Folder or Sub-folder",
                tint = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Composable
fun NestedFolderCard(
    folderPath: String,
    itemCount: Int,
    itemSingular: String,
    subFolderCount: Int,
    progressPercent: Int?,
    colorKey: String? = null,
    onOpen: () -> Unit,
    onCreateSubFolder: () -> Unit,
    onPickColor: (() -> Unit)? = null,
    onDeleteFolder: (() -> Unit)? = null
) {
    val name = FolderPathUtils.displayName(folderPath)
    val folderTint = resolveFolderColor(colorKey, MaterialTheme.colorScheme.primary)
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, folderTint.copy(alpha = 0.42f)),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen)
            .testTag("folder_card_$folderPath")
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Folder,
                    contentDescription = null,
                    tint = folderTint,
                    modifier = Modifier.size(26.dp)
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = name,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    val meta = buildString {
                        append("$itemCount ${if (itemCount == 1) itemSingular else "${itemSingular}s"}")
                        if (subFolderCount > 0) append(" · $subFolderCount sub-folder${if (subFolderCount == 1) "" else "s"}")
                        if (progressPercent != null) append(" · $progressPercent%")
                    }
                    Text(
                        text = meta,
                        style = MaterialTheme.typography.labelSmall.tabular(),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (onPickColor != null) {
                    IconButton(onClick = onPickColor) {
                        Icon(
                            Icons.Default.Palette,
                            contentDescription = "Change color for $name",
                            tint = folderTint,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
                IconButton(onClick = onCreateSubFolder) {
                    Icon(
                        Icons.Default.CreateNewFolder,
                        contentDescription = "Add sub-folder inside $name",
                        tint = folderTint,
                        modifier = Modifier.size(18.dp)
                    )
                }
                if (onDeleteFolder != null) {
                    IconButton(onClick = onDeleteFolder) {
                        Icon(
                            Icons.Default.Delete,
                            contentDescription = "Remove folder $name",
                            tint = StatusWeak,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
            if (progressPercent != null) {
                LinearProgressIndicator(
                    progress = { (progressPercent / 100f).coerceIn(0f, 1f) },
                    color = folderTint,
                    trackColor = folderTint.copy(alpha = 0.16f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(5.dp)
                        .clip(RoundedCornerShape(3.dp))
                )
            }
        }
    }
}

@Composable
fun FolderColorPickerDialog(
    folderPath: String,
    currentColorKey: String?,
    onSelectColor: (String?) -> Unit,
    onDismiss: () -> Unit
) {
    ReviseUnifiedDialog(
        title = "Folder Color",
        subtitle = FolderPathUtils.displayName(folderPath),
        icon = Icons.Default.Palette,
        onDismiss = onDismiss,
        dismissLabel = "Close"
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 8.dp),
            horizontalArrangement = Arrangement.SpaceEvenly,
            verticalAlignment = Alignment.CenterVertically
        ) {
            FOLDER_COLOR_OPTIONS.forEach { opt ->
                val isSelected = opt.key.equals(currentColorKey, ignoreCase = true)
                androidx.compose.foundation.layout.Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .clickable {
                            onSelectColor(opt.key)
                            onDismiss()
                        },
                    contentAlignment = Alignment.Center
                ) {
                    androidx.compose.foundation.layout.Box(
                        modifier = Modifier
                            .size(if (isSelected) 36.dp else 30.dp)
                            .clip(CircleShape)
                            .background(opt.color)
                            .border(
                                width = if (isSelected) 3.dp else 0.dp,
                                color = if (isSelected) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                shape = CircleShape
                            )
                    )
                }
            }
        }
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = {
                onSelectColor(null)
                onDismiss()
            }) {
                Text("Use Default Color")
            }
        }
    }
}

@Composable
fun CreateFolderDialog(
    parentPath: String,
    existingLabel: String = "Folder",
    onCreate: (fullPath: String) -> Unit,
    onDismiss: () -> Unit
) {
    var name by remember { mutableStateOf("") }
    val normalizedParent = FolderPathUtils.normalize(parentPath)

    ReviseUnifiedDialog(
        title = if (normalizedParent.isBlank()) "New $existingLabel" else "New Sub-folder",
        subtitle = if (normalizedParent.isBlank()) "You can also nest using \"/\" (e.g. Polity/Notes)" else "Inside: $normalizedParent",
        icon = Icons.Default.CreateNewFolder,
        onDismiss = onDismiss,
        confirmLabel = "Create",
        confirmEnabled = FolderPathUtils.normalize(name).isNotBlank(),
        onConfirm = {
            val full = FolderPathUtils.join(normalizedParent, name)
            if (full.isNotBlank()) onCreate(full)
            onDismiss()
        }
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            label = { Text(if (normalizedParent.isBlank()) "Folder Name" else "Sub-folder Name") },
            placeholder = { Text(if (normalizedParent.isBlank()) "e.g. History / Modern" else "e.g. Part 2") },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("new_folder_name_input")
        )
    }
}

@Composable
fun MoveToFolderDialog(
    itemTitle: String,
    currentFolderPath: String,
    allFolders: List<String>,
    onMoveTo: (newPath: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var customPath by remember { mutableStateOf("") }
    val currentNormalized = FolderPathUtils.normalize(currentFolderPath)

    ReviseUnifiedDialog(
        title = "Move to Folder",
        subtitle = itemTitle,
        icon = Icons.Default.DriveFileMove,
        onDismiss = onDismiss,
        dismissLabel = "Close"
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = customPath,
                onValueChange = { customPath = it },
                placeholder = { Text("New path e.g. Sci-Fi/Classics") },
                singleLine = true,
                modifier = Modifier.weight(1f)
            )
            TextButton(
                enabled = FolderPathUtils.normalize(customPath).isNotBlank(),
                onClick = {
                    onMoveTo(FolderPathUtils.normalize(customPath))
                    onDismiss()
                }
            ) {
                Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(2.dp))
                Text("Move", maxLines = 1)
            }
        }
        Spacer(Modifier.height(8.dp))
        LazyColumn(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = 260.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            item {
                val isRoot = currentNormalized.isBlank()
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isRoot) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            onMoveTo(null)
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.FolderOpen, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text("Root / Default", style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f))
                        if (isRoot) Text("Current", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                    }
                }
            }
            items(allFolders, key = { it }) { folder ->
                val depth = (FolderPathUtils.segments(folder).size - 1).coerceAtLeast(0)
                val isCurrent = folder.equals(currentNormalized, ignoreCase = true)
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (isCurrent) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.55f),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = (depth * 14).dp)
                        .clickable {
                            onMoveTo(folder)
                            onDismiss()
                        }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                        Text(
                            FolderPathUtils.displayName(folder),
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f)
                        )
                        if (isCurrent) {
                            Text("Current", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }
    }
}
