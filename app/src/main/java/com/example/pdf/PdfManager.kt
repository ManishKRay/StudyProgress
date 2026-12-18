package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.File

object PdfManager {
    private val client = OkHttpClient()

    fun takePersistablePermission(context: Context, uri: Uri) {
        runCatching {
            context.contentResolver.takePersistableUriPermission(
                uri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION
            )
        }
    }

    fun isLocalUriAccessible(context: Context, uriString: String?): Boolean {
        if (uriString.isNullOrBlank()) return false
        return runCatching {
            val uri = Uri.parse(uriString)
            context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
        }.getOrDefault(false)
    }

    fun openPdfExternally(context: Context, localUriOrFile: String?, webUrl: String?, page: Int = 1): Boolean {
        val targetUri: Uri? = when {
            !localUriOrFile.isNullOrBlank() -> {
                if (localUriOrFile.startsWith("/")) {
                    androidx.core.content.FileProvider.getUriForFile(
                        context,
                        "${context.packageName}.fileprovider",
                        File(localUriOrFile)
                    )
                } else {
                    Uri.parse(localUriOrFile)
                }
            }
            !webUrl.isNullOrBlank() -> Uri.parse(webUrl)
            else -> null
        }
        if (targetUri == null) return false

        val intent = Intent(Intent.ACTION_VIEW).apply {
            if (targetUri.scheme == "http" || targetUri.scheme == "https") {
                setData(targetUri)
            } else {
                setDataAndType(targetUri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            putExtra("page", page)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        return runCatching {
            context.startActivity(intent)
            true
        }.getOrDefault(false)
    }

    suspend fun downloadWebPdfForOffline(context: Context, url: String, bookId: String): Result<String> =
        withContext(Dispatchers.IO) {
            runCatching {
                val parsed = Uri.parse(url)
                require(parsed.scheme == "https" || parsed.scheme == "http") { "Only HTTP/HTTPS PDF URLs are supported" }
                val req = Request.Builder().url(url).build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) error("Download failed (${resp.code})")
                    val bytes = resp.body?.bytes() ?: error("Empty PDF response")
                    val dir = File(context.filesDir, "cached_pdfs").apply { mkdirs() }
                    val out = File(dir, "book_${bookId}.pdf")
                    out.writeBytes(bytes)
                    out.absolutePath
                }
            }
        }

    fun getPdfPageCount(context: Context, uriString: String): Int {
        return runCatching {
            openPfd(context, uriString)?.use { pfd ->
                PdfRenderer(pfd).use { it.pageCount }
            } ?: 0
        }.getOrDefault(0)
    }

    suspend fun renderPdfPage(
        context: Context,
        uriString: String,
        pageIndexZeroBased: Int,
        targetWidthPx: Int = 1080
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            openPfd(context, uriString)?.use { pfd ->
                PdfRenderer(pfd).use { renderer ->
                    if (renderer.pageCount <= 0) return@runCatching null
                    val safeIndex = pageIndexZeroBased.coerceIn(0, renderer.pageCount - 1)
                    renderer.openPage(safeIndex).use { page ->
                        val ratio = targetWidthPx.toFloat() / page.width.coerceAtLeast(1)
                        val height = (page.height * ratio).toInt().coerceAtLeast(1)
                        val bitmap = Bitmap.createBitmap(targetWidthPx, height, Bitmap.Config.ARGB_8888)
                        bitmap.eraseColor(android.graphics.Color.WHITE)
                        page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bitmap
                    }
                }
            }
        }.getOrNull()
    }

    private fun openPfd(context: Context, uriString: String): ParcelFileDescriptor? {
        return if (uriString.startsWith("/")) {
            val file = File(uriString)
            if (file.exists()) ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY) else null
        } else {
            context.contentResolver.openFileDescriptor(Uri.parse(uriString), "r")
        }
    }
}
