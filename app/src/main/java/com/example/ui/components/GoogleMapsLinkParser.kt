package com.example.ui.components

import android.content.Context
import android.content.Intent
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLDecoder

data class ParsedMapLocation(
    val latitude: Double,
    val longitude: Double,
    val label: String = ""
)

/**
 * Parses Google Maps links, geo: URIs, share text, and raw "lat, lng" coordinates.
 * Also resolves shortened maps.app.goo.gl / goo.gl/maps redirect URLs on a background thread.
 */
object GoogleMapsLinkParser {
    private val atCoordsRegex = Regex("""@(-?\d{1,2}\.\d+),\s*(-?\d{1,3}\.\d+)""")
    private val bangCoordsRegex = Regex("""!3d(-?\d{1,2}\.\d+)!4d(-?\d{1,3}\.\d+)""")
    private val queryCoordsRegex = Regex("""(?:[?&](?:q|query|ll|center|destination)=|loc:|geo:)(-?\d{1,2}\.\d+)(?:%2C|,|\s+)\s*(-?\d{1,3}\.\d+)""", RegexOption.IGNORE_CASE)
    private val rawCoordsRegex = Regex("""(-?\d{1,2}\.\d{3,})\s*[,;\s]\s*(-?\d{1,3}\.\d{3,})""")
    private val placePathRegex = Regex("""/maps/place/([^/@?]+)""")
    private val geoLabelRegex = Regex("""\(([^)]+)\)""")
    private val httpUrlRegex = Regex("""https?://\S+""")

    fun isValidCoord(lat: Double, lng: Double): Boolean =
        lat in -90.0..90.0 && lng in -180.0..180.0

    fun extractFirstUrl(text: String): String? =
        httpUrlRegex.find(text)?.value?.trimEnd('.', ',', ')')

    fun parse(rawInput: String): ParsedMapLocation? {
        val text = rawInput.trim()
        if (text.isBlank()) return null

        val decoded = runCatching { URLDecoder.decode(text, "UTF-8") }.getOrDefault(text)
        val extractedLabel = extractLabel(decoded)

        // Check !3d...!4d... first (exact pin location inside long Google Maps URLs)
        bangCoordsRegex.find(decoded)?.let { m ->
            val lat = m.groupValues[1].toDoubleOrNull()
            val lng = m.groupValues[2].toDoubleOrNull()
            if (lat != null && lng != null && isValidCoord(lat, lng)) {
                return ParsedMapLocation(lat, lng, extractedLabel)
            }
        }

        // Check query / geo / loc formats
        queryCoordsRegex.find(decoded)?.let { m ->
            val lat = m.groupValues[1].toDoubleOrNull()
            val lng = m.groupValues[2].toDoubleOrNull()
            if (lat != null && lng != null && isValidCoord(lat, lng)) {
                return ParsedMapLocation(lat, lng, extractedLabel)
            }
        }

        // Check @lat,lng (map viewport center)
        atCoordsRegex.find(decoded)?.let { m ->
            val lat = m.groupValues[1].toDoubleOrNull()
            val lng = m.groupValues[2].toDoubleOrNull()
            if (lat != null && lng != null && isValidCoord(lat, lng)) {
                return ParsedMapLocation(lat, lng, extractedLabel)
            }
        }

        // Check plain "lat, lng"
        rawCoordsRegex.find(decoded)?.let { m ->
            val lat = m.groupValues[1].toDoubleOrNull()
            val lng = m.groupValues[2].toDoubleOrNull()
            if (lat != null && lng != null && isValidCoord(lat, lng)) {
                return ParsedMapLocation(lat, lng, extractedLabel)
            }
        }

        return null
    }

    private fun extractLabel(decodedText: String): String {
        placePathRegex.find(decodedText)?.groupValues?.getOrNull(1)?.let { seg ->
            val clean = seg.replace('+', ' ').trim()
            if (clean.isNotBlank() && !clean.matches(Regex("""^-?\d+\.\d+.*"""))) {
                return clean.take(40)
            }
        }
        geoLabelRegex.find(decodedText)?.groupValues?.getOrNull(1)?.let { seg ->
            val clean = seg.replace('+', ' ').trim()
            if (clean.isNotBlank()) return clean.take(40)
        }
        return ""
    }

    suspend fun parseOrResolveShortLink(rawInput: String): ParsedMapLocation? {
        parse(rawInput)?.let { return it }
        val urlStr = extractFirstUrl(rawInput) ?: return null
        val isShortMaps = urlStr.contains("maps.app.goo.gl", ignoreCase = true) ||
            urlStr.contains("goo.gl/maps", ignoreCase = true)
        if (!isShortMaps) return null

        return withContext(Dispatchers.IO) {
            runCatching {
                var current = urlStr
                repeat(4) {
                    val conn = (URL(current).openConnection() as HttpURLConnection).apply {
                        instanceFollowRedirects = false
                        connectTimeout = 5000
                        readTimeout = 5000
                        requestMethod = "GET"
                        setRequestProperty("User-Agent", "Mozilla/5.0")
                    }
                    try {
                        conn.connect()
                        val locationHeader = conn.getHeaderField("Location")
                        parse(current)?.let { return@withContext it }
                        if (!locationHeader.isNullOrBlank()) {
                            parse(locationHeader)?.let { return@withContext it }
                            current = if (locationHeader.startsWith("http")) locationHeader else current
                        } else {
                            return@withContext parse(conn.url?.toString().orEmpty())
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
                parse(current)
            }.getOrNull()
        }
    }

    fun openGoogleMapsSearch(context: Context, query: String): Boolean {
        val encoded = Uri.encode(query.trim())
        val mapUri = if (encoded.isNotBlank()) {
            Uri.parse("geo:0,0?q=$encoded")
        } else {
            Uri.parse("geo:0,0")
        }
        val mapsIntent = Intent(Intent.ACTION_VIEW, mapUri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedApp = runCatching { context.startActivity(mapsIntent); true }.getOrDefault(false)
        if (openedApp) return true

        val fallbackUrl = if (encoded.isNotBlank()) {
            "https://www.google.com/maps/search/?api=1&query=$encoded"
        } else {
            "https://www.google.com/maps"
        }
        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(fallbackUrl)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        }.getOrDefault(false)
    }

    fun openPinInGoogleMaps(context: Context, lat: Double, lng: Double, label: String = ""): Boolean {
        val encodedLabel = Uri.encode(label.ifBlank { "Task Location" })
        val uri = Uri.parse("geo:$lat,$lng?q=$lat,$lng($encodedLabel)")
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            setPackage("com.google.android.apps.maps")
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val openedApp = runCatching { context.startActivity(intent); true }.getOrDefault(false)
        if (openedApp) return true

        val webUri = Uri.parse("https://www.google.com/maps/search/?api=1&query=$lat,$lng")
        return runCatching {
            context.startActivity(Intent(Intent.ACTION_VIEW, webUri).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
            true
        }.getOrDefault(false)
    }
}
