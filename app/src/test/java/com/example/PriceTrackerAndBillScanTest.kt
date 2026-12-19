package com.example

import com.example.data.model.AppSettings
import com.example.data.model.GroceryChecklistItem
import com.example.data.model.PriceEntry
import com.example.ui.components.GroceryCatalogHelper
import com.example.ui.components.PriceTrackerHelper
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class PriceTrackerAndBillScanTest {

    @Test
    fun multiBrandComparison_andTataTeaSavingsWorkAccurately() {
        val entries = listOf(
            PriceEntry("1", "Tata Tea Gold", "Tata Tea Gold", "1 kg", 699.0, "Amazon Fresh", GroceryCatalogHelper.CAT_ESSENTIALS, isOnline = true),
            PriceEntry("2", "Tata Tea Gold", "Tata Tea Gold", "1 kg", 870.0, "Reliance Smart", GroceryCatalogHelper.CAT_ESSENTIALS, isOnline = false),
            PriceEntry("3", "Detergent Powder", "Surf Excel", "1 kg", 145.0, "Reliance Smart", GroceryCatalogHelper.CAT_HOUSEHOLD, isOnline = false),
            PriceEntry("4", "Detergent Powder", "Tide", "1 kg", 105.0, "Vishal Mega Mart", GroceryCatalogHelper.CAT_HOUSEHOLD, isOnline = false),
            PriceEntry("5", "Detergent Powder", "Ariel", "1 kg", 132.0, "Zepto", GroceryCatalogHelper.CAT_HOUSEHOLD, isOnline = true)
        )

        val groups = PriceTrackerHelper.groupByItemAcrossBrands(entries)
        val teaGroup = groups.first { it.itemName == "Tata Tea Gold" }
        assertEquals(699.0, teaGroup.cheapestOverall.price, 0.01)
        assertEquals("Amazon Fresh", teaGroup.cheapestOverall.storeName)
        assertEquals(171.0, teaGroup.maxSavingsAcrossBrands, 0.01)

        val detergentGroup = groups.first { it.itemName == "Detergent Powder" }
        assertEquals(3, detergentGroup.brandSummaries.size)
        assertEquals("Tide", detergentGroup.cheapestOverall.brand)
        assertEquals(105.0, detergentGroup.cheapestOverall.price, 0.01)
        assertEquals(40.0, detergentGroup.maxSavingsAcrossBrands, 0.01)
    }

    @Test
    fun englishAndHindiBillScan_detectsStoreItemsPacksAndFiltersNoise() {
        val bill = """
            RELIANCE SMART BAZAAR
            Bill No: 12345
            Amul Paneer 200g 95.00
            Eggs 12 pcs 84
            सर्फ एक्सेल 1 kg 140
            विम लिक्विड 500 ml 115
            GST 18% 12.00
            TOTAL 434.00
            Thank You Visit Again
        """.trimIndent()

        val result = PriceTrackerHelper.parseBillText(bill)
        assertEquals("Reliance Smart", result.detectedStore)
        assertEquals(4, result.items.size)
        assertEquals("Paneer", result.items[0].itemName)
        assertEquals("Amul", result.items[0].brand)
        assertEquals("200 g", result.items[0].packSize)
        assertEquals(95.0, result.items[0].price, 0.01)
        assertEquals("Detergent Powder", result.items[2].itemName)
        assertEquals(140.0, result.items[2].price, 0.01)
    }

    @Test
    fun csvExportAndImport_roundTripsEntriesCleanly() {
        val original = listOf(
            PriceEntry("1", "Rice (Basmati)", "India Gate", "5 kg", 520.0, "DMart", GroceryCatalogHelper.CAT_ESSENTIALS, isOnline = false, source = "MANUAL"),
            PriceEntry("2", "Besan (Gram Flour)", "Fortune", "1 kg", 92.0, "Blinkit", GroceryCatalogHelper.CAT_PULSES, isOnline = true, source = "BILL_SCAN")
        )
        val csv = PriceTrackerHelper.exportToCsv(original)
        val report = PriceTrackerHelper.importFromCsv(csv)
        assertEquals(2, report.importedCount)
        assertEquals(0, report.skippedCount)
        assertEquals("India Gate", report.entries[0].brand)
        assertEquals(520.0, report.entries[0].price, 0.01)
        assertEquals("Blinkit", report.entries[1].storeName)
        assertTrue(report.entries[1].isOnline)
    }

    @Test
    fun smartShoppingPlan_andQuickCommerceUrlsWork() {
        val grocery = listOf(
            GroceryChecklistItem("g1", "Tata Tea Gold"),
            GroceryChecklistItem("g2", "Haldi (Turmeric Powder)", preferredPlace = "Sarai")
        )
        val prices = listOf(
            PriceEntry("p1", "Tata Tea Gold", "Tata Tea Gold", "1 kg", 699.0, "Amazon Fresh", isOnline = true),
            PriceEntry("p2", "Tata Tea Gold", "Tata Tea Gold", "1 kg", 870.0, "Reliance Smart", isOnline = false)
        )
        val plan = PriceTrackerHelper.buildSmartShoppingPlan(grocery, prices)
        assertTrue(plan.containsKey("Amazon Fresh"))
        assertTrue(plan.containsKey("Sarai"))
        assertTrue(PriceTrackerHelper.buildOnlineSearchUrl("Zepto", "Paneer", "Amul").contains("zeptonow.com"))
        assertTrue(PriceTrackerHelper.buildOnlineSearchUrl("Blinkit", "Eggs").contains("blinkit.com"))
        assertTrue(PriceTrackerHelper.buildOnlineSearchUrl("Swiggy Instamart", "Besan").contains("swiggy.com/instamart"))
        assertTrue(PriceTrackerHelper.buildOnlineSearchUrl("Amazon Fresh", "Tata Tea Gold").contains("amazon.in"))
        assertTrue(PriceTrackerHelper.buildOnlineSearchUrl("Flipkart Minutes", "Sattu").contains("flipkart.com"))
    }

    @Test
    fun appSettings_roundTripsPriceEntriesWithMoshi() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(AppSettings::class.java)
        val original = AppSettings(
            priceEntries = listOf(
                PriceEntry("1", "Sattu (Roasted Chana Flour)", "Rajdhani", "500 g", 78.0, "DMart", GroceryCatalogHelper.CAT_ESSENTIALS)
            )
        )
        val restored = adapter.fromJson(adapter.toJson(original))!!
        assertEquals(1, restored.priceEntries.size)
        assertEquals("Rajdhani", restored.priceEntries.first().brand)
        assertEquals(78.0, restored.priceEntries.first().price, 0.01)
    }
}
