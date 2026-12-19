package com.example.data.remote

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import okhttp3.Request
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.io.FileOutputStream
import java.net.URLEncoder
import java.util.concurrent.TimeUnit

data class OnlineTocChapter(
    val title: String,
    val startPage: Int = 0,
    val endPage: Int = 0
)

data class OnlineBookResult(
    val id: String,
    val source: String, // "Open Library" or "Google Books"
    val title: String,
    val author: String = "",
    val subject: String = "",
    val editionOrYear: String = "",
    val totalPages: Int = 0,
    val description: String = "",
    val coverUrl: String? = null,
    val openLibraryKey: String? = null,
    val isbn: String? = null,
    val onlineReadUrl: String? = null,
    val tableOfContents: List<String> = emptyList(),
    val tocChapters: List<OnlineTocChapter> = emptyList()
)

/**
 * Fetches real book & novel metadata, cover thumbnails, direct online reading links,
 * and available Tables of Contents with page numbers from free public APIs
 * (Open Library + Archive.org link + Google Books) — no API key required.
 */
object OnlineBookSearchService {

    private val client by lazy {
        OkHttpClient.Builder()
            .connectTimeout(12, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    suspend fun searchBooks(query: String): Result<List<OnlineBookResult>> = withContext(Dispatchers.IO) {
        runCatching {
            val cleaned = query.trim()
            if (cleaned.length < 2) return@runCatching emptyList()
            val encoded = URLEncoder.encode(cleaned, "UTF-8")

            val openLibResults = runCatching { searchOpenLibrary(encoded) }.getOrDefault(emptyList())
            val googleResults = runCatching { searchGoogleBooks(encoded) }.getOrDefault(emptyList())

            val merged = mutableListOf<OnlineBookResult>()
            val seenTitles = mutableSetOf<String>()

            // Prefer Open Library entries first when they have edition keys for ToC lookup
            for (item in (openLibResults + googleResults)) {
                val key = "${item.title.lowercase().take(40)}|${item.author.lowercase().take(20)}"
                if (seenTitles.add(key)) {
                    merged.add(item)
                }
            }
            merged.take(15)
        }
    }

    private fun searchOpenLibrary(encodedQuery: String): List<OnlineBookResult> {
        val url = "https://openlibrary.org/search.json?q=$encodedQuery&limit=10" +
            "&fields=key,title,author_name,subject,number_of_pages_median,first_publish_year,cover_i,isbn,edition_key,ia"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "StudyProgressAndroidApp/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string() ?: return emptyList()
            val docs = JSONObject(body).optJSONArray("docs") ?: return emptyList()
            val out = mutableListOf<OnlineBookResult>()
            for (i in 0 until docs.length()) {
                val d = docs.optJSONObject(i) ?: continue
                val title = d.optString("title").trim()
                if (title.isBlank()) continue
                val author = d.optJSONArray("author_name")?.optString(0).orEmpty()
                val subject = d.optJSONArray("subject")?.optString(0).orEmpty()
                val pages = d.optInt("number_of_pages_median", 0)
                val year = d.optInt("first_publish_year", 0).takeIf { it > 0 }?.toString().orEmpty()
                val coverId = d.optInt("cover_i", 0)
                val coverUrl = if (coverId > 0) "https://covers.openlibrary.org/b/id/${coverId}-M.jpg" else null
                val isbn = d.optJSONArray("isbn")?.optString(0)
                val workKey = d.optString("key").takeIf { it.isNotBlank() }
                val editionKey = d.optJSONArray("edition_key")?.optString(0)?.takeIf { it.isNotBlank() }
                val iaId = d.optJSONArray("ia")?.optString(0)?.takeIf { it.isNotBlank() }
                val readUrl = when {
                    iaId != null -> "https://archive.org/details/$iaId"
                    editionKey != null -> "https://openlibrary.org/books/$editionKey"
                    workKey != null -> "https://openlibrary.org$workKey"
                    else -> null
                }
                out.add(
                    OnlineBookResult(
                        id = editionKey ?: workKey ?: "ol_$i",
                        source = "Open Library",
                        title = title,
                        author = author,
                        subject = subject,
                        editionOrYear = year,
                        totalPages = pages,
                        coverUrl = coverUrl,
                        openLibraryKey = editionKey ?: workKey,
                        isbn = isbn,
                        onlineReadUrl = readUrl
                    )
                )
            }
            return out
        }
    }

    private fun searchGoogleBooks(encodedQuery: String): List<OnlineBookResult> {
        val url = "https://www.googleapis.com/books/v1/volumes?q=$encodedQuery&maxResults=10"
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", "StudyProgressAndroidApp/1.0")
            .build()
        client.newCall(req).execute().use { resp ->
            if (!resp.isSuccessful) return emptyList()
            val body = resp.body?.string() ?: return emptyList()
            val items = JSONObject(body).optJSONArray("items") ?: return emptyList()
            val out = mutableListOf<OnlineBookResult>()
            for (i in 0 until items.length()) {
                val obj = items.optJSONObject(i) ?: continue
                val info = obj.optJSONObject("volumeInfo") ?: continue
                val title = info.optString("title").trim()
                if (title.isBlank()) continue
                val authors = info.optJSONArray("authors")
                val author = authors?.optString(0).orEmpty()
                val subject = info.optJSONArray("categories")?.optString(0).orEmpty()
                val pages = info.optInt("pageCount", 0)
                val year = info.optString("publishedDate").take(4)
                val desc = info.optString("description").take(260)
                val rawThumb = info.optJSONObject("imageLinks")?.optString("thumbnail")
                    ?.replace("http://", "https://")
                val readUrl = info.optString("previewLink").takeIf { it.isNotBlank() }
                    ?: info.optString("infoLink").takeIf { it.isNotBlank() }
                val safeReadUrl = readUrl?.replace("http://", "https://")
                out.add(
                    OnlineBookResult(
                        id = obj.optString("id", "gb_$i"),
                        source = "Google Books",
                        title = title,
                        author = author,
                        subject = subject,
                        editionOrYear = year,
                        totalPages = pages,
                        description = desc,
                        coverUrl = rawThumb,
                        onlineReadUrl = safeReadUrl
                    )
                )
            }
            return out
        }
    }

    /**
     * Fetches full edition details, Table of Contents WITH page ranges (when published),
     * and preserves a direct online reading link.
     */
    suspend fun fetchBookDetailsAndToc(book: OnlineBookResult): OnlineBookResult = withContext(Dispatchers.IO) {
        val key = book.openLibraryKey ?: return@withContext book
        val isEdition = !key.startsWith("/works/")
        val url = if (isEdition) {
            "https://openlibrary.org/books/${key.removePrefix("/books/")}.json"
        } else {
            "https://openlibrary.org${key}.json"
        }

        runCatching {
            val req = Request.Builder()
                .url(url)
                .header("User-Agent", "StudyProgressAndroidApp/1.0")
                .build()
            client.newCall(req).execute().use { resp ->
                if (!resp.isSuccessful) return@runCatching book
                val body = resp.body?.string() ?: return@runCatching book
                val json = JSONObject(body)

                val pages = json.optInt("number_of_pages", 0).takeIf { it > 0 } ?: book.totalPages
                val parsedToc = parseTocChapters(json.optJSONArray("table_of_contents"), pages)
                val editionName = json.optString("edition_name").trim().ifBlank { book.editionOrYear }
                val descObj = json.opt("description")
                val desc = when (descObj) {
                    is String -> descObj.take(280)
                    is JSONObject -> descObj.optString("value").take(280)
                    else -> book.description
                }
                val ocaid = json.optString("ocaid").takeIf { it.isNotBlank() }
                val readUrl = when {
                    ocaid != null -> "https://archive.org/details/$ocaid"
                    !book.onlineReadUrl.isNullOrBlank() -> book.onlineReadUrl
                    isEdition -> "https://openlibrary.org/books/${key.removePrefix("/books/")}"
                    else -> "https://openlibrary.org$key"
                }

                book.copy(
                    totalPages = pages,
                    editionOrYear = editionName,
                    description = desc,
                    onlineReadUrl = readUrl,
                    tableOfContents = parsedToc.map { it.title },
                    tocChapters = parsedToc
                )
            }
        }.getOrDefault(book)
    }

    /**
     * Parses Open Library table_of_contents extracting titles and page numbers.
     * Automatically infers endPage from the next chapter's startPage - 1 (or totalPages).
     */
    internal fun parseTocChapters(arr: JSONArray?, totalPages: Int): List<OnlineTocChapter> {
        if (arr == null) return emptyList()
        val raw = mutableListOf<Pair<String, Int>>()
        val seen = mutableSetOf<String>()
        for (i in 0 until arr.length()) {
            val item = arr.opt(i)
            val title: String
            val pageNum: Int
            when (item) {
                is String -> {
                    title = item.trim()
                    pageNum = 0
                }
                is JSONObject -> {
                    title = item.optString("title").trim()
                    pageNum = extractLeadingInt(item.optString("pagenum"))
                }
                else -> {
                    title = ""
                    pageNum = 0
                }
            }
            if (title.length >= 2 && seen.add(title.lowercase())) {
                raw.add(title to pageNum)
            }
        }
        return inferTocPageRanges(raw, totalPages)
    }

    /**
     * Pure-Kotlin helper that infers each chapter's endPage from the next chapter's
     * startPage - 1 (or totalPages for the final chapter).
     */
    internal fun inferTocPageRanges(raw: List<Pair<String, Int>>, totalPages: Int): List<OnlineTocChapter> {
        val capped = raw.take(60)
        return capped.mapIndexed { idx, (title, start) ->
            val end = if (start > 0) {
                val nextStart = capped.drop(idx + 1).firstOrNull { it.second > start }?.second
                when {
                    nextStart != null -> (nextStart - 1).coerceAtLeast(start)
                    totalPages >= start -> totalPages
                    else -> start
                }
            } else 0
            OnlineTocChapter(title = title, startPage = start, endPage = end)
        }
    }

    private fun extractLeadingInt(raw: String?): Int {
        if (raw.isNullOrBlank()) return 0
        val digits = Regex("\\d+").find(raw)?.value ?: return 0
        return digits.toIntOrNull()?.takeIf { it > 0 } ?: 0
    }

    /**
     * Downloads a remote book cover URL directly into app internal storage for offline viewing.
     */
    suspend fun downloadCoverToLocalFile(context: Context, bookId: String, coverUrl: String): String? =
        withContext(Dispatchers.IO) {
            runCatching {
                val safeUrl = coverUrl.replace("http://", "https://")
                val req = Request.Builder()
                    .url(safeUrl)
                    .header("User-Agent", "StudyProgressAndroidApp/1.0")
                    .build()
                client.newCall(req).execute().use { resp ->
                    if (!resp.isSuccessful) return@runCatching null
                    val bytes = resp.body?.bytes() ?: return@runCatching null
                    if (bytes.size < 100) return@runCatching null
                    val dir = File(context.filesDir, "book_covers").apply { mkdirs() }
                    val outFile = File(dir, "cover_${bookId}.jpg")
                    FileOutputStream(outFile).use { it.write(bytes) }
                    outFile.absolutePath
                }
            }.getOrNull()
        }
}
