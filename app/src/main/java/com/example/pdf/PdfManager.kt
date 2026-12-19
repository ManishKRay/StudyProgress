package com.example.pdf

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import androidx.core.content.FileProvider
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
            if (uriString.startsWith("/")) {
                File(uriString).exists()
            } else {
                val uri = Uri.parse(uriString)
                context.contentResolver.openFileDescriptor(uri, "r")?.use { true } ?: false
            }
        }.getOrDefault(false)
    }

    /**
     * Resolves the user's FolioPDF reader app package if installed on the device.
     * Matches `<queries>` ACTION_VIEW application/pdf visibility in AndroidManifest.xml.
     */
    fun findFolioPdfPackage(context: Context, sampleUri: Uri? = null): String? {
        return runCatching {
            val probe = Intent(Intent.ACTION_VIEW).apply {
                if (sampleUri != null && sampleUri.scheme != "http" && sampleUri.scheme != "https") {
                    setDataAndType(sampleUri, "application/pdf")
                } else {
                    setDataAndType(Uri.parse("content://example.pdf"), "application/pdf")
                }
            }
            val pm = context.packageManager
            val handlers = pm.queryIntentActivities(probe, 0)
            // 1. Exact match on "foliopdf" or ("folio" + "pdf") in app label or package
            val exact = handlers.firstOrNull { info ->
                val pkg = info.activityInfo.packageName.lowercase()
                val label = runCatching { info.loadLabel(pm).toString().lowercase() }.getOrDefault("")
                pkg.contains("foliopdf") ||
                    (pkg.contains("folio") && pkg.contains("pdf")) ||
                    label.contains("foliopdf") ||
                    (label.contains("folio") && label.contains("pdf"))
            }
            if (exact != null) return@runCatching exact.activityInfo.packageName

            // 2. Fallback match on "folio" in label or package
            handlers.firstOrNull { info ->
                val pkg = info.activityInfo.packageName.lowercase()
                val label = runCatching { info.loadLabel(pm).toString().lowercase() }.getOrDefault("")
                pkg.contains("folio") || label.contains("folio")
            }?.activityInfo?.packageName
        }.getOrNull()
    }

    /**
     * Opens a local/cached PDF directly in FolioPDF when installed.
     * Falls back cleanly to the system PDF chooser (or returns false if nothing can open it).
     */
    fun openPdfExternally(context: Context, localUriOrFile: String?, webUrl: String?, page: Int = 1): Boolean {
        return openPdfWithFolioPreferred(context, localUriOrFile, webUrl, page).first
    }

    /**
     * Returns (openedSuccessfully, readerLabelOrStatus).
     */
    fun openPdfWithFolioPreferred(
        context: Context,
        localUriOrFile: String?,
        webUrl: String?,
        page: Int = 1
    ): Pair<Boolean, String> {
        val targetUri: Uri? = when {
            !localUriOrFile.isNullOrBlank() -> {
                if (localUriOrFile.startsWith("/")) {
                    val file = File(localUriOrFile)
                    if (!file.exists()) return false to "PDF file not found"
                    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
                } else {
                    Uri.parse(localUriOrFile)
                }
            }
            !webUrl.isNullOrBlank() -> Uri.parse(webUrl)
            else -> null
        }
        if (targetUri == null) return false to "No PDF attached"

        val isWeb = targetUri.scheme == "http" || targetUri.scheme == "https"
        if (isWeb) {
            val ok = openOnlineUrl(context, targetUri.toString())
            return ok to if (ok) "Opened online link" else "No browser available"
        }

        val folioPkg = findFolioPdfPackage(context, targetUri)
        if (folioPkg != null) {
            val folioIntent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(targetUri, "application/pdf")
                setPackage(folioPkg)
                putExtra("page", page.coerceAtLeast(1))
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val openedFolio = runCatching {
                context.startActivity(folioIntent)
                true
            }.getOrDefault(false)
            if (openedFolio) return true to "Opened in FolioPDF"
        }

        val genericIntent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(targetUri, "application/pdf")
            putExtra("page", page.coerceAtLeast(1))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val opened = runCatching {
            val chooser = Intent.createChooser(genericIntent, "Open PDF with FolioPDF")
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(chooser)
            true
        }.getOrDefault(false)
        return opened to if (opened) "Opened PDF reader" else "No PDF reader found"
    }

    fun openOnlineUrl(context: Context, rawUrl: String): Boolean {
        val trimmed = rawUrl.trim()
        if (trimmed.isBlank()) return false
        val normalized = if (trimmed.startsWith("http://", true) || trimmed.startsWith("https://", true)) {
            trimmed
        } else {
            "https://$trimmed"
        }
        val uri = runCatching { Uri.parse(normalized) }.getOrNull() ?: return false
        if (uri.scheme != "http" && uri.scheme != "https") return false
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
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
