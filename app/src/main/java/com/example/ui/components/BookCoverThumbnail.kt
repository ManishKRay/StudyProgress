package com.example.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.compose.AsyncImage
import com.example.data.model.Book
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusMastered
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import java.io.File
import java.io.FileOutputStream
import kotlin.math.abs

private data class CoverPalette(
    val top: Color,
    val bottom: Color,
    val accent: Color
)

private fun paletteForBook(book: Book): CoverPalette {
    val key = "${book.subject} ${book.title}".lowercase()
    return when {
        key.contains("polity") || key.contains("law") || key.contains("constit") ->
            CoverPalette(Color(0xFF312E81), Color(0xFF1E1B4B), Color(0xFF818CF8))
        key.contains("hist") || key.contains("culture") || key.contains("art") ->
            CoverPalette(Color(0xFF78350F), Color(0xFF451A03), Color(0xFFFBBF24))
        key.contains("geo") || key.contains("env") || key.contains("eco") ->
            CoverPalette(Color(0xFF064E3B), Color(0xFF022C22), Color(0xFF34D399))
        key.contains("math") || key.contains("reason") || key.contains("quant") ->
            CoverPalette(Color(0xFF7F1D1D), Color(0xFF450A0A), Color(0xFFF87171))
        key.contains("eng") || key.contains("vocab") || key.contains("gram") ->
            CoverPalette(Color(0xFF0C4A6E), Color(0xFF082F49), Color(0xFF38BDF8))
        key.contains("code") || key.contains("hack") || key.contains("comp") || key.contains("cs") ->
            CoverPalette(Color(0xFF134E4A), Color(0xFF042F2E), Color(0xFF2DD4BF))
        key.contains("ssb") || key.contains("psych") || key.contains("ethic") ->
            CoverPalette(Color(0xFF4C1D95), Color(0xFF2E1065), Color(0xFFC084FC))
        else -> {
            val fallbacks = listOf(
                CoverPalette(Color(0xFF1E3A5F), Color(0xFF0F172A), Color(0xFF38BDF8)),
                CoverPalette(Color(0xFF3F2E56), Color(0xFF1C1427), Color(0xFFA78BFA)),
                CoverPalette(Color(0xFF164E63), Color(0xFF083344), Color(0xFF22D3EE)),
                CoverPalette(Color(0xFF4A2535), Color(0xFF231018), Color(0xFFFB7185))
            )
            fallbacks[abs(book.title.hashCode()) % fallbacks.size]
        }
    }
}

@Composable
fun BookCoverThumbnail(
    book: Book,
    coverPath: String?,
    progressPercent: Int = 0,
    width: Dp = 74.dp,
    height: Dp = 104.dp,
    showEditBadge: Boolean = true,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (isPressed) 0.93f else 1f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "book_cover_scale"
    )
    val palette = remember(book.subject, book.title) { paletteForBook(book) }
    val validFile = remember(coverPath) {
        if (!coverPath.isNullOrBlank()) File(coverPath).takeIf { it.exists() && it.length() > 0L } else null
    }

    Box(
        modifier = modifier
            .scale(scale)
            .width(width)
            .height(height)
            .shadow(
                elevation = if (isPressed) 2.dp else 8.dp,
                shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp),
                ambientColor = palette.accent.copy(alpha = 0.35f),
                spotColor = palette.accent.copy(alpha = 0.45f)
            )
            .clip(RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp))
            .background(
                Brush.verticalGradient(listOf(palette.top, palette.bottom))
            )
            .clickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick
            )
            .testTag("book_cover_${book.id}")
    ) {
        if (validFile != null) {
            AsyncImage(
                model = validFile,
                contentDescription = "Cover image for ${book.title}",
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize()
            )
            // Subtle dark bottom scrim for legible progress pill
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(height * 0.38f)
                    .align(Alignment.BottomCenter)
                    .background(
                        Brush.verticalGradient(
                            listOf(Color.Transparent, Color.Black.copy(alpha = 0.72f))
                        )
                    )
            )
        } else {
            // Stylized hardcover pattern
            Canvas(modifier = Modifier.fillMaxSize()) {
                val r = size.width * 0.62f
                drawCircle(
                    color = palette.accent.copy(alpha = 0.14f),
                    radius = r,
                    center = Offset(size.width * 0.85f, size.height * 0.18f)
                )
                drawLine(
                    color = palette.accent.copy(alpha = 0.25f),
                    start = Offset(size.width * 0.18f, size.height * 0.68f),
                    end = Offset(size.width * 0.88f, size.height * 0.68f),
                    strokeWidth = 2f
                )
                drawLine(
                    color = Color.White.copy(alpha = 0.1f),
                    start = Offset(size.width * 0.18f, size.height * 0.74f),
                    end = Offset(size.width * 0.62f, size.height * 0.74f),
                    strokeWidth = 1.5f
                )
            }

            // Cover Title + Subject Monogram
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(start = 10.dp, end = 7.dp, top = 8.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                Surface(
                    shape = RoundedCornerShape(4.dp),
                    color = palette.accent.copy(alpha = 0.22f),
                    border = BorderStroke(0.5.dp, palette.accent.copy(alpha = 0.6f))
                ) {
                    Text(
                        text = book.subject.take(8).uppercase(),
                        fontSize = if (width >= 90.dp) 8.sp else 7.sp,
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFFF8FAFC),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp)
                    )
                }

                Column {
                    Text(
                        text = book.title,
                        style = if (width >= 90.dp) MaterialTheme.typography.titleSmall else MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        maxLines = 3,
                        overflow = TextOverflow.Ellipsis,
                        lineHeight = if (width >= 90.dp) 18.sp else 12.sp
                    )
                    if (book.volumeNumber > 0 && width >= 68.dp) {
                        Text(
                            text = "VOL ${book.volumeNumber}",
                            fontSize = 7.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = palette.accent,
                            letterSpacing = 0.6.sp
                        )
                    }
                }
            }
        }

        // Hardcover left spine crease
        Box(
            modifier = Modifier
                .width(5.dp)
                .fillMaxHeight()
                .align(Alignment.CenterStart)
                .background(
                    Brush.horizontalGradient(
                        listOf(
                            Color.Black.copy(alpha = 0.42f),
                            Color.White.copy(alpha = 0.16f),
                            Color.Transparent
                        )
                    )
                )
        )

        // Subtle crisp book edge border
        Surface(
            modifier = Modifier.fillMaxSize(),
            shape = RoundedCornerShape(topStart = 4.dp, bottomStart = 4.dp, topEnd = 10.dp, bottomEnd = 10.dp),
            color = Color.Transparent,
            border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.18f))
        ) {}

        // Bottom completion progress bar strip
        val clampedPct = progressPercent.coerceIn(0, 100)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.5.dp)
                .align(Alignment.BottomCenter)
                .background(Color.Black.copy(alpha = 0.45f))
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(fraction = clampedPct / 100f)
                    .fillMaxHeight()
                    .background(if (clampedPct >= 100) StatusMastered else palette.accent)
            )
        }

        // Optional percentage pill when tall enough
        if (height >= 120.dp) {
            Surface(
                shape = RoundedCornerShape(6.dp),
                color = Color.Black.copy(alpha = 0.62f),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 6.dp, bottom = 8.dp)
            ) {
                Text(
                    text = "$clampedPct%",
                    style = MaterialTheme.typography.labelSmall.tabular(),
                    color = if (clampedPct >= 100) StatusMastered else Color.White,
                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp)
                )
            }
        }

        // Interactive edit/camera icon badge in top-right
        if (showEditBadge) {
            Surface(
                shape = CircleShape,
                color = Color.Black.copy(alpha = 0.58f),
                border = BorderStroke(0.75.dp, Color.White.copy(alpha = 0.35f)),
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(4.dp)
                    .size(22.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.AddAPhoto,
                        contentDescription = "Change book cover image",
                        tint = Color.White,
                        modifier = Modifier.size(12.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun BookCoverPickerDialog(
    book: Book,
    currentCoverPath: String?,
    progressPercent: Int,
    chapterCount: Int,
    onPickImageUri: (Uri) -> Unit,
    onRemoveCover: () -> Unit,
    onOpenBook: (() -> Unit)? = null,
    onDismiss: () -> Unit
) {
    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onPickImageUri(uri)
        }
    }

    ReviseUnifiedDialog(
        title = "Book Cover Image",
        subtitle = book.title,
        icon = Icons.Default.MenuBook,
        onDismiss = onDismiss,
        dismissLabel = "Done"
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            BookCoverThumbnail(
                book = book,
                coverPath = currentCoverPath,
                progressPercent = progressPercent,
                width = 138.dp,
                height = 194.dp,
                showEditBadge = false,
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                }
            )

            Text(
                text = "${book.subject} · $chapterCount chapters · $progressPercent% complete",
                style = MaterialTheme.typography.bodySmall.tabular(),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Button(
                onClick = {
                    photoPicker.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = CharcoalBg
                ),
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("pick_book_cover_btn")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (currentCoverPath.isNullOrBlank()) "Choose Book Photo" else "Change Book Photo")
            }

            if (!currentCoverPath.isNullOrBlank()) {
                OutlinedButton(
                    onClick = onRemoveCover,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Icon(Icons.Default.Delete, contentDescription = null, tint = StatusWeak, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Use Auto-Styled Cover", color = StatusWeak)
                }
            } else {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(Icons.Default.AutoAwesome, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(14.dp))
                    Text(
                        "Tap the book anytime to customize its cover photo",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (onOpenBook != null) {
                OutlinedButton(
                    onClick = {
                        onDismiss()
                        onOpenBook()
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text("Open Book Chapters")
                }
            }
        }
    }
}

/**
 * Copies & downscales a user-selected cover image into internal app storage so
 * it stays fast, offline-safe, and never breaks when temporary URI grants expire.
 */
fun saveBookCoverImage(context: Context, bookId: String, sourceUri: Uri): String? {
    return runCatching {
        val dir = File(context.filesDir, "book_covers").apply { mkdirs() }
        val outFile = File(dir, "$bookId.jpg")
        val rawBitmap = context.contentResolver.openInputStream(sourceUri)?.use { input ->
            BitmapFactory.decodeStream(input)
        } ?: return null

        val maxSide = 720
        val scale = minOf(1f, maxSide.toFloat() / maxOf(rawBitmap.width, rawBitmap.height).toFloat())
        val targetW = (rawBitmap.width * scale).toInt().coerceAtLeast(1)
        val targetH = (rawBitmap.height * scale).toInt().coerceAtLeast(1)
        val scaled = if (scale < 1f) {
            Bitmap.createScaledBitmap(rawBitmap, targetW, targetH, true)
        } else {
            rawBitmap
        }
        FileOutputStream(outFile).use { fos ->
            scaled.compress(Bitmap.CompressFormat.JPEG, 86, fos)
        }
        if (scaled !== rawBitmap) scaled.recycle()
        rawBitmap.recycle()
        outFile.absolutePath
    }.getOrNull()
}

fun deleteBookCoverImage(path: String?) {
    if (path.isNullOrBlank()) return
    runCatching { File(path).takeIf { it.exists() }?.delete() }
}
