package com.example.ui.components

import com.example.data.model.PriceEntry
import com.example.data.model.TrackedPriceItem
import com.example.data.model.TrackedWebsiteStatus
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.net.HttpURLConnection
import java.net.URI
import java.net.URL
import java.util.Locale
import java.util.UUID

data class HttpFetchResponse(
    val httpCode: Int,
    val body: String,
    val finalUrl: String,
    val errorMessage: String = ""
)

data class PriceDropAlert(
    val itemName: String,
    val siteName: String,
    val newPrice: Double,
    val previousPrice: Double,
    val hitTarget: Boolean
)

data class WebsiteCheckResult(
    val updatedItem: TrackedPriceItem,
    val newPriceEntries: List<PriceEntry>,
    val alerts: List<PriceDropAlert>
)

/**
 * 100% free, on-device multi-website price tracker.
 *
 * Fetches real product/search HTML pages directly over HTTP and extracts structured price metadata
 * (JSON-LD Offer/AggregateOffer, OpenGraph/Meta tags, itemprop price, and common SSR JSON price keys).
 * Never fabricates or hardcodes online prices: when a website blocks automated HTTP requests or
 * renders prices strictly via client-side JavaScript, it honestly marks that site as BLOCKED /
 * NOT_FOUND so the user gets a 1-tap Open + Log ₹ shortcut instead.
 */
object WebsitePriceTracker {

    const val STATUS_PENDING = "PENDING"
    const val STATUS_OK = "OK"
    const val STATUS_BLOCKED = "BLOCKED"
    const val STATUS_NOT_FOUND = "NOT_FOUND"
    const val STATUS_ERROR = "ERROR"

    val DEFAULT_TRACKED_WEBSITES: List<String> = listOf(
        "Amazon Fresh",
        "Amazon",
        "Flipkart Minutes",
        "Flipkart",
        "Zepto",
        "Blinkit",
        "Swiggy Instamart",
        "BigBasket",
        "JioMart"
    )

    val INTERVAL_OPTIONS_HOURS: List<Int> = listOf(6, 12, 24)

    private const val CONNECT_TIMEOUT_MS = 8_000
    private const val READ_TIMEOUT_MS = 10_000
    private const val MAX_BODY_BYTES = 350 * 1024
    private const val MAX_CONCURRENT_REQUESTS = 4
    private const val MIN_VALID_PRICE = 1.0
    private const val MAX_VALID_PRICE = 200_000.0

    private val jsonLdBlockRegex = Regex(
        """<script[^>]*type\s*=\s*["']application/ld\+json["'][^>]*>(.*?)</script>""",
        setOf(RegexOption.IGNORE_CASE, RegexOption.DOT_MATCHES_ALL)
    )
    private val jsonLdPriceRegex = Regex(
        """"(?:lowPrice|price)"\s*:\s*"?(?:₹|rs\.?|inr|\s)*([0-9][0-9,]*(?:\.[0-9]{1,2})?)"?""",
        RegexOption.IGNORE_CASE
    )
    private val metaPricePatterns = listOf(
        Regex("""<meta[^>]+property\s*=\s*["'](?:product:price:amount|og:price:amount)["'][^>]+content\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE),
        Regex("""<meta[^>]+content\s*=\s*["']([^"']+)["'][^>]+property\s*=\s*["'](?:product:price:amount|og:price:amount)["']""", RegexOption.IGNORE_CASE),
        Regex("""<meta[^>]+itemprop\s*=\s*["']price["'][^>]+content\s*=\s*["']([^"']+)["']""", RegexOption.IGNORE_CASE),
        Regex("""<meta[^>]+content\s*=\s*["']([^"']+)["'][^>]+itemprop\s*=\s*["']price["']""", RegexOption.IGNORE_CASE),
        Regex("""itemprop\s*=\s*["']price["'][^>]*>\s*(?:₹|rs\.?|inr|\s)*([0-9][0-9,]*(?:\.[0-9]{1,2})?)""", RegexOption.IGNORE_CASE)
    )
    private val ssrJsonPriceRegex = Regex(
        """"(?:priceToPay|sellingPrice|offerPrice|finalPrice|priceAmount|discountedPrice|sp|current_price)"\s*:\s*(?:\{[^}]{0,80}"amount"\s*:\s*)?"?([0-9][0-9,]*(?:\.[0-9]{1,2})?)"?""",
        RegexOption.IGNORE_CASE
    )
    private val rupeeHtmlRegex = Regex(
        """(?:₹|&#8377;|&#x20b9;|&\#x20B9;)\s*([0-9]{1,3}(?:,[0-9]{2,3})*(?:\.[0-9]{1,2})?|[0-9]{1,5}(?:\.[0-9]{1,2})?)""",
        RegexOption.IGNORE_CASE
    )

    private val blockMarkers = listOf(
        "captcha",
        "robot check",
        "automated access",
        "cf-browser-verification",
        "just a moment",
        "access denied",
        "request blocked",
        "enter the characters you see",
        "please enable js",
        "sorry, we just need to make sure"
    )

    fun isValidHttpUrl(raw: String): Boolean {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return false
        return runCatching {
            val uri = URI(trimmed)
            val scheme = uri.scheme?.lowercase(Locale.ROOT)
            (scheme == "http" || scheme == "https") && !uri.host.isNullOrBlank()
        }.getOrDefault(false)
    }

    fun normalizeCustomUrl(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        val withScheme = if (!trimmed.startsWith("http://", ignoreCase = true) &&
            !trimmed.startsWith("https://", ignoreCase = true)
        ) {
            "https://$trimmed"
        } else {
            trimmed
        }
        return if (isValidHttpUrl(withScheme)) withScheme else ""
    }

    fun labelForCustomUrl(url: String): String {
        return runCatching {
            val host = URI(url.trim()).host.orEmpty().removePrefix("www.")
            when {
                "amazon." in host -> "Amazon"
                "flipkart." in host -> "Flipkart"
                "zeptonow." in host || "zepto." in host -> "Zepto"
                "blinkit." in host -> "Blinkit"
                "swiggy." in host -> "Swiggy Instamart"
                "bigbasket." in host -> "BigBasket"
                "jiomart." in host -> "JioMart"
                "dmart." in host -> "DMart Ready"
                "reliancesmart." in host -> "Reliance Smart"
                "1mg." in host -> "Tata 1mg"
                "nykaa." in host -> "Nykaa"
                host.isNotBlank() -> host
                else -> "Website"
            }
        }.getOrDefault("Website")
    }

    fun isBotOrJsBlocked(httpCode: Int, html: String): Boolean {
        if (httpCode in setOf(401, 403, 406, 429, 503)) return true
        if (html.isBlank()) return httpCode >= 400
        val sample = html.take(40_000).lowercase(Locale.ROOT)
        if (blockMarkers.any { it in sample }) return true
        // Very small HTML shell with script tags strongly indicates a client-rendered SPA
        if (html.length < 4_500 && "<script" in sample && "₹" !in html && "ld+json" !in sample) {
            return true
        }
        return false
    }

    fun extractPriceFromHtml(html: String): Double? {
        if (html.isBlank()) return null

        // 1. JSON-LD Offer / AggregateOffer (most accurate, structured standard)
        jsonLdBlockRegex.findAll(html).forEach { match ->
            val block = match.groupValues[1]
            if (block.contains("price", ignoreCase = true)) {
                jsonLdPriceRegex.findAll(block).forEach { pm ->
                    val parsed = parseCleanPrice(pm.groupValues[1])
                    if (parsed != null) return parsed
                }
            }
        }

        // 2. OpenGraph / schema.org meta tags
        for (regex in metaPricePatterns) {
            regex.find(html)?.let { match ->
                val parsed = parseCleanPrice(match.groupValues[1])
                if (parsed != null) return parsed
            }
        }

        // 3. Common SSR JSON fields on e-commerce HTML pages
        ssrJsonPriceRegex.findAll(html).forEach { match ->
            val parsed = parseCleanPrice(match.groupValues[1])
            if (parsed != null) return parsed
        }

        // 4. Visible currency token near price markers (avoid random footer/cart ₹0 values)
        val candidates = rupeeHtmlRegex.findAll(html.take(180_000))
            .mapNotNull { parseCleanPrice(it.groupValues[1]) }
            .filter { it >= 5.0 }
            .toList()
        if (candidates.size in 1..6) {
            return candidates.first()
        }

        return null
    }

    private fun parseCleanPrice(raw: String): Double? {
        val cleaned = raw
            .replace(",", "")
            .replace("₹", "")
            .replace(Regex("(?i)rs\\.?|inr"), "")
            .trim()
        val value = cleaned.toDoubleOrNull() ?: return null
        return if (value in MIN_VALID_PRICE..MAX_VALID_PRICE) value else null
    }

    fun buildTargetsForItem(item: TrackedPriceItem): List<Pair<String, String>> {
        val targets = mutableListOf<Pair<String, String>>()
        val seenUrls = mutableSetOf<String>()
        item.customUrls.forEach { raw ->
            val url = normalizeCustomUrl(raw)
            if (url.isNotBlank() && seenUrls.add(url.lowercase(Locale.ROOT))) {
                targets.add(labelForCustomUrl(url) to url)
            }
        }
        val sites = if (item.trackedSites.isEmpty() && item.customUrls.isEmpty()) {
            DEFAULT_TRACKED_WEBSITES
        } else {
            item.trackedSites
        }
        sites.forEach { site ->
            val url = PriceTrackerHelper.buildOnlineSearchUrl(site, item.itemName, item.brand, item.packSize)
            if (seenUrls.add(url.lowercase(Locale.ROOT))) {
                targets.add(site to url)
            }
        }
        return targets
    }

    suspend fun fetchHtml(urlString: String): HttpFetchResponse = withContext(Dispatchers.IO) {
        if (!isValidHttpUrl(urlString)) {
            return@withContext HttpFetchResponse(0, "", urlString, "Invalid URL")
        }
        var connection: HttpURLConnection? = null
        try {
            val url = URL(urlString)
            connection = (url.openConnection() as HttpURLConnection).apply {
                instanceFollowRedirects = true
                connectTimeout = CONNECT_TIMEOUT_MS
                readTimeout = READ_TIMEOUT_MS
                requestMethod = "GET"
                setRequestProperty(
                    "User-Agent",
                    "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36"
                )
                setRequestProperty("Accept", "text/html,application/xhtml+xml,application/xml;q=0.9,*/*;q=0.8")
                setRequestProperty("Accept-Language", "en-IN,en;q=0.9,hi;q=0.8")
            }
            val code = connection.responseCode
            val stream = if (code in 200..299) connection.inputStream else connection.errorStream
            val body = if (stream != null) {
                BufferedInputStream(stream).use { bis ->
                    val out = ByteArrayOutputStream()
                    val buf = ByteArray(8192)
                    var total = 0
                    while (total < MAX_BODY_BYTES) {
                        val read = bis.read(buf)
                        if (read <= 0) break
                        out.write(buf, 0, read)
                        total += read
                    }
                    out.toString(Charsets.UTF_8.name())
                }
            } else ""
            HttpFetchResponse(
                httpCode = code,
                body = body,
                finalUrl = connection.url?.toString() ?: urlString
            )
        } catch (e: Exception) {
            HttpFetchResponse(
                httpCode = 0,
                body = "",
                finalUrl = urlString,
                errorMessage = e.localizedMessage?.take(80).orEmpty().ifBlank { "Network error" }
            )
        } finally {
            connection?.disconnect()
        }
    }

    suspend fun checkTrackedItemAcrossAllWebsites(
        item: TrackedPriceItem,
        existingEntries: List<PriceEntry>,
        nowMillis: Long = System.currentTimeMillis(),
        fetcher: suspend (String) -> HttpFetchResponse = { fetchHtml(it) }
    ): WebsiteCheckResult = coroutineScope {
        val targets = buildTargetsForItem(item)
        val semaphore = Semaphore(MAX_CONCURRENT_REQUESTS)
        val previousByUrl = item.siteStatuses.associateBy { it.url.lowercase(Locale.ROOT) }
        val previousBySite = item.siteStatuses.associateBy { it.siteName.lowercase(Locale.ROOT) }

        val checkedStatuses = targets.map { (siteName, url) ->
            async {
                semaphore.withPermit {
                    val prev = previousByUrl[url.lowercase(Locale.ROOT)] ?: previousBySite[siteName.lowercase(Locale.ROOT)]
                    val resp = fetcher(url)
                    evaluateResponse(siteName, url, resp, prev, nowMillis)
                }
            }
        }.awaitAll()

        val newEntries = mutableListOf<PriceEntry>()
        val alerts = mutableListOf<PriceDropAlert>()

        for (status in checkedStatuses) {
            if (status.status != STATUS_OK || status.lastPrice <= 0.0) continue

            val prevEntry = existingEntries
                .filter {
                    it.itemName.equals(item.itemName, ignoreCase = true) &&
                        it.storeName.equals(status.siteName, ignoreCase = true) &&
                        it.price > 0.0
                }
                .maxByOrNull { it.recordedAt }

            val prevPrice = prevEntry?.price ?: 0.0
            val priceChanged = prevEntry == null || kotlin.math.abs(prevEntry.price - status.lastPrice) >= 0.01
            val isStaleSamePrice = prevEntry != null && (nowMillis - prevEntry.recordedAt) > 24L * 60L * 60L * 1000L

            if (priceChanged || isStaleSamePrice) {
                newEntries.add(
                    PriceEntry(
                        id = UUID.randomUUID().toString(),
                        itemName = item.itemName.trim(),
                        brand = item.brand.trim(),
                        packSize = item.packSize.trim(),
                        price = status.lastPrice,
                        storeName = status.siteName,
                        category = item.category.ifBlank { "Other" },
                        isOnline = true,
                        source = "AUTO_WEB",
                        recordedAt = nowMillis
                    )
                )
            }

            val dropped = prevPrice > 0.0 && status.lastPrice < prevPrice - 0.5
            val hitTarget = item.targetPrice > 0.0 && status.lastPrice <= item.targetPrice
            if (dropped || (hitTarget && (prevPrice <= 0.0 || prevPrice > item.targetPrice))) {
                alerts.add(
                    PriceDropAlert(
                        itemName = item.itemName,
                        siteName = status.siteName,
                        newPrice = status.lastPrice,
                        previousPrice = prevPrice,
                        hitTarget = hitTarget
                    )
                )
            }
        }

        WebsiteCheckResult(
            updatedItem = item.copy(
                siteStatuses = checkedStatuses,
                lastCheckedAt = nowMillis
            ),
            newPriceEntries = newEntries,
            alerts = alerts
        )
    }

    private fun evaluateResponse(
        siteName: String,
        url: String,
        resp: HttpFetchResponse,
        previous: TrackedWebsiteStatus?,
        nowMillis: Long
    ): TrackedWebsiteStatus {
        if (resp.httpCode == 0) {
            return TrackedWebsiteStatus(
                siteName = siteName,
                url = url,
                lastPrice = previous?.lastPrice ?: 0.0,
                lastCheckedAt = nowMillis,
                status = STATUS_ERROR,
                statusNote = resp.errorMessage.ifBlank { "Offline / timeout" }
            )
        }
        val extracted = extractPriceFromHtml(resp.body)
        if (extracted != null && resp.httpCode in 200..299) {
            return TrackedWebsiteStatus(
                siteName = siteName,
                url = url,
                lastPrice = extracted,
                lastCheckedAt = nowMillis,
                status = STATUS_OK,
                statusNote = "${PriceTrackerHelper.formatRupee(extracted)} fetched"
            )
        }
        if (isBotOrJsBlocked(resp.httpCode, resp.body)) {
            val codeHint = if (resp.httpCode in 400..599) "HTTP ${resp.httpCode}" else "JS/bot-protected"
            return TrackedWebsiteStatus(
                siteName = siteName,
                url = url,
                lastPrice = previous?.lastPrice ?: 0.0,
                lastCheckedAt = nowMillis,
                status = STATUS_BLOCKED,
                statusNote = "$codeHint — tap Open"
            )
        }
        return TrackedWebsiteStatus(
            siteName = siteName,
            url = url,
            lastPrice = previous?.lastPrice ?: 0.0,
            lastCheckedAt = nowMillis,
            status = STATUS_NOT_FOUND,
            statusNote = "Price not exposed — tap Open"
        )
    }
}
