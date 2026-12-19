package com.example

import com.example.data.model.AppSettings
import com.example.data.model.PriceEntry
import com.example.data.model.TrackedPriceItem
import com.example.ui.components.HttpFetchResponse
import com.example.ui.components.WebsitePriceTracker
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WebsitePriceTrackerTest {

    @Test
    fun extractPriceFromHtml_parsesJsonLdOpenGraphAndSsrJson() {
        val jsonLd = """
            <html><head>
            <script type="application/ld+json">
            {"@context":"https://schema.org","@type":"Product","name":"Tata Tea Gold 1kg","offers":{"@type":"Offer","price":"699.00","priceCurrency":"INR"}}
            </script>
            </head><body></body></html>
        """.trimIndent()
        assertEquals(699.0, WebsitePriceTracker.extractPriceFromHtml(jsonLd)!!, 0.01)

        val og = """<html><head><meta property="product:price:amount" content="1,249.50"></head></html>"""
        assertEquals(1249.5, WebsitePriceTracker.extractPriceFromHtml(og)!!, 0.01)

        val ssr = """<html><body><script>window.__DATA__ = {"sellingPrice": 145, "mrp": 190};</script></body></html>"""
        assertEquals(145.0, WebsitePriceTracker.extractPriceFromHtml(ssr)!!, 0.01)

        val emptySpa = """<html><head><title>Zepto</title></head><body><script src="/app.js"></script></body></html>"""
        assertNull(WebsitePriceTracker.extractPriceFromHtml(emptySpa))
    }

    @Test
    fun urlValidationAndLabels_rejectUnsafeSchemesAndLabelStores() {
        assertTrue(WebsitePriceTracker.isValidHttpUrl("https://www.amazon.in/dp/B001"))
        assertFalse(WebsitePriceTracker.isValidHttpUrl("javascript:alert(1)"))
        assertFalse(WebsitePriceTracker.isValidHttpUrl("file:///etc/passwd"))
        assertEquals("https://dmart.in/product/123", WebsitePriceTracker.normalizeCustomUrl("dmart.in/product/123"))
        assertEquals("DMart Ready", WebsitePriceTracker.labelForCustomUrl("https://www.dmart.in/product/123"))
        assertEquals("Zepto", WebsitePriceTracker.labelForCustomUrl("https://www.zeptonow.com/pn/tea"))
    }

    @Test
    fun checkTrackedItemAcrossAllWebsites_extractsLivePricesFlagsBlockedAndDetectsDrops() = runBlocking {
        val item = TrackedPriceItem(
            id = "track-1",
            itemName = "Tata Tea Gold",
            brand = "Tata",
            packSize = "1 kg",
            targetPrice = 700.0,
            trackedSites = listOf("Amazon Fresh", "Zepto", "BigBasket"),
            customUrls = listOf("https://mykirana.example/tata-tea-gold")
        )
        val existing = listOf(
            PriceEntry(
                id = "old-1",
                itemName = "Tata Tea Gold",
                brand = "Tata",
                packSize = "1 kg",
                price = 750.0,
                storeName = "Amazon Fresh",
                isOnline = true,
                recordedAt = 1_000L
            )
        )

        val result = WebsitePriceTracker.checkTrackedItemAcrossAllWebsites(
            item = item,
            existingEntries = existing,
            nowMillis = 10_000L
        ) { url ->
            when {
                "amazon.in" in url -> HttpFetchResponse(
                    200,
                    """<script type="application/ld+json">{"offers":{"price":"699"}}</script>""",
                    url
                )
                "zeptonow.com" in url -> HttpFetchResponse(
                    403,
                    "Access Denied - Cloudflare captcha",
                    url
                )
                "bigbasket.com" in url -> HttpFetchResponse(
                    200,
                    """<html><meta property="og:price:amount" content="715"></html>""",
                    url
                )
                else -> HttpFetchResponse(
                    200,
                    """<html><script src="/bundle.js"></script></html>""",
                    url
                )
            }
        }

        val statuses = result.updatedItem.siteStatuses.associateBy { it.siteName }
        assertEquals(WebsitePriceTracker.STATUS_OK, statuses["Amazon Fresh"]?.status)
        assertEquals(699.0, statuses["Amazon Fresh"]?.lastPrice ?: 0.0, 0.01)
        assertEquals(WebsitePriceTracker.STATUS_BLOCKED, statuses["Zepto"]?.status)
        assertEquals(WebsitePriceTracker.STATUS_OK, statuses["BigBasket"]?.status)
        assertEquals(715.0, statuses["BigBasket"]?.lastPrice ?: 0.0, 0.01)
        assertEquals(WebsitePriceTracker.STATUS_BLOCKED, statuses["mykirana.example"]?.status)

        assertEquals(2, result.newPriceEntries.size)
        assertTrue(result.newPriceEntries.all { it.source == "AUTO_WEB" && it.isOnline })
        assertEquals(1, result.alerts.size)
        assertTrue(result.alerts.first().hitTarget)
        assertEquals("Amazon Fresh", result.alerts.first().siteName)
    }

    @Test
    fun appSettings_moshiRoundTripPersistsTrackedPriceItems() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(AppSettings::class.java)
        val settings = AppSettings(
            autoPriceCheckEnabled = true,
            autoPriceCheckIntervalHours = 6,
            trackedPriceItems = listOf(
                TrackedPriceItem(
                    id = "t-1",
                    itemName = "Basmati Rice",
                    brand = "India Gate",
                    packSize = "5 kg",
                    targetPrice = 499.0,
                    trackedSites = WebsitePriceTracker.DEFAULT_TRACKED_WEBSITES,
                    customUrls = listOf("https://www.dmart.in/basmati")
                )
            )
        )
        val json = adapter.toJson(settings)
        val decoded = adapter.fromJson(json)
        assertNotNull(decoded)
        assertEquals(6, decoded!!.autoPriceCheckIntervalHours)
        assertEquals(1, decoded.trackedPriceItems.size)
        assertEquals("India Gate", decoded.trackedPriceItems.first().brand)
        assertEquals(9, decoded.trackedPriceItems.first().trackedSites.size)
        assertEquals("https://www.dmart.in/basmati", decoded.trackedPriceItems.first().customUrls.first())
    }
}
