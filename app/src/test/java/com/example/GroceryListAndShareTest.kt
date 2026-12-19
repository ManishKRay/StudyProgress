package com.example

import com.example.data.model.AppSettings
import com.example.data.model.GroceryChecklistItem
import com.example.data.model.TaskRecurrence
import com.example.data.model.TodoTaskItem
import com.example.ui.components.GroceryCatalogHelper
import com.example.ui.components.TodoTaskHelper
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class GroceryListAndShareTest {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val settingsAdapter = moshi.adapter(AppSettings::class.java)

    @Test
    fun catalogSearch_findsExpandedIndianGroceryItems() {
        assertTrue("Expected 150+ Indian grocery items, got ${GroceryCatalogHelper.CATALOG.size}", GroceryCatalogHelper.CATALOG.size >= 150)

        val moongResults = GroceryCatalogHelper.searchCatalog("moong", GroceryCatalogHelper.CAT_PULSES)
        assertTrue(moongResults.any { it.name.contains("Moong Whole") })
        assertTrue(moongResults.any { it.name.contains("Moong Dal (Yellow") })
        assertTrue(moongResults.any { it.name.contains("Moong Dal (Chilka") })

        val dalResults = GroceryCatalogHelper.searchCatalog("dal", GroceryCatalogHelper.CAT_PULSES)
        assertTrue(dalResults.any { it.name.contains("Toor Dal") })
        assertTrue(dalResults.any { it.name.contains("Masoor Dal") })
        assertTrue(dalResults.any { it.name.contains("Urad Dal") })
        assertTrue(dalResults.any { it.name.contains("Mix Dal") })

        val grainResults = GroceryCatalogHelper.searchCatalog("grain", GroceryCatalogHelper.CAT_ESSENTIALS)
        assertTrue(grainResults.any { it.name.contains("Wheat (Gehu)") })
        assertTrue(grainResults.any { it.name.contains("Bajra") })
        assertTrue(grainResults.any { it.name.contains("Jowar") })
        assertTrue(grainResults.any { it.name.contains("Ragi") })
        assertTrue(grainResults.any { it.name.contains("Oats") })

        val oils = GroceryCatalogHelper.searchCatalog("oil")
        assertTrue(oils.any { it.name.contains("Mustard Oil") })
        assertTrue(oils.any { it.name.contains("Coconut Oil") })
        assertTrue(oils.any { it.name.contains("Olive Oil") })
        assertTrue(oils.any { it.name.contains("Rice Bran") })

        val masalas = GroceryCatalogHelper.searchCatalog("masala")
        assertTrue(masalas.any { it.name.contains("Haldi") })
        assertTrue(masalas.any { it.name.contains("Garam Masala") })
        assertTrue(masalas.any { it.name.contains("Biryani") })
        assertTrue(masalas.any { it.name.contains("Tandoori") })
        assertTrue(masalas.any { it.name.contains("Sambhar") })

        assertTrue(GroceryCatalogHelper.searchCatalog("sugar").any { it.name.contains("Sugar") })
        assertTrue(GroceryCatalogHelper.searchCatalog("salt").any { it.name.contains("Salt") })
        assertTrue(GroceryCatalogHelper.searchCatalog("aloo").any { it.name.contains("Potato") })
        assertTrue(GroceryCatalogHelper.searchCatalog("kapur").any { it.name.contains("Camphor") })

        // Ensure zero duplicate catalog names
        val names = GroceryCatalogHelper.CATALOG.map { it.name }
        assertEquals(names.size, names.toSet().size)
    }

    @Test
    fun noDefaults_remembersLastQuantityOnly_andStepsCorrectly() {
        val haldiEntry = GroceryCatalogHelper.CATALOG.first { it.name.contains("Haldi") }
        val moongEntry = GroceryCatalogHelper.CATALOG.first { it.name.contains("Moong Dal (Yellow") }

        // Fresh item with no history must NOT have a forced default quantity
        val freshHaldi = GroceryCatalogHelper.toChecklistItem(haldiEntry, emptyMap())
        assertEquals("", freshHaldi.quantity)
        assertFalse(freshHaldi.hasQuantity)
        assertEquals("", freshHaldi.qtyLabel)

        // Smart +/- quantity stepper
        assertEquals("50", GroceryCatalogHelper.stepQuantity("", "g", +1))
        assertEquals("100", GroceryCatalogHelper.stepQuantity("50", "g", +1))
        assertEquals("150", GroceryCatalogHelper.stepQuantity("100", "g", +1))
        assertEquals("100", GroceryCatalogHelper.stepQuantity("150", "g", -1))
        assertEquals("", GroceryCatalogHelper.stepQuantity("25", "g", -1))
        assertEquals("0.5", GroceryCatalogHelper.stepQuantity("", "kg", +1))
        assertEquals("1", GroceryCatalogHelper.stepQuantity("0.5", "kg", +1))
        assertEquals("1", GroceryCatalogHelper.stepQuantity("", "pcs", +1))
        assertEquals("2", GroceryCatalogHelper.stepQuantity("1", "pcs", +1))

        // Record remembered quantities and verify they are restored on next add
        val remembered = GroceryCatalogHelper.recordLastQuantities(
            existing = emptyMap(),
            items = listOf(
                freshHaldi.copy(quantity = "250", unit = "g"),
                GroceryCatalogHelper.toChecklistItem(moongEntry).copy(quantity = "1.5", unit = "kg")
            )
        )
        val reloadedHaldi = GroceryCatalogHelper.toChecklistItem(haldiEntry, remembered)
        assertEquals("250", reloadedHaldi.quantity)
        assertEquals("g", reloadedHaldi.unit)
        assertEquals("250 g", reloadedHaldi.qtyLabel)
        assertEquals("250 g", GroceryCatalogHelper.formatLastQty(remembered, haldiEntry.name))

        val monthlyPack = GroceryCatalogHelper.monthlyPantryPack(remembered)
        assertEquals(monthlyPack.size, monthlyPack.map { it.name }.toSet().size)
        assertEquals("250 g", monthlyPack.first { it.name == haldiEntry.name }.qtyLabel)
        assertEquals("1.5 kg", monthlyPack.first { it.name == moongEntry.name }.qtyLabel)
        // Items never bought before remain blank (no default forced)
        assertEquals("", monthlyPack.first { it.name.contains("Garam Masala") }.quantity)
    }

    @Test
    fun parseListText_usesExplicitQtyThenRememberedThenBlankForCatalogOrPcsForExtras() {
        val haldiName = GroceryCatalogHelper.CATALOG.first { it.name.contains("Haldi") }.name
        val remembered = mapOf(GroceryCatalogHelper.keyFor(haldiName) to GroceryCatalogHelper.encodeLastQty("150", "g"))

        val rawWhatsApp = """
            - 2 kg aloo
            • 500gm toor dal
            haldi
            salt
            6 lemon
            Bread x2
            MysteryGadget
        """.trimIndent()

        val parsed = GroceryCatalogHelper.parseListText(rawWhatsApp, remembered)
        assertEquals(7, parsed.size)

        val potato = parsed.first { it.name.contains("Potato") }
        assertEquals("2", potato.quantity)
        assertEquals("kg", potato.unit)

        val dal = parsed.first { it.name.contains("Toor Dal") }
        assertEquals("500", dal.quantity)
        assertEquals("g", dal.unit)

        // Remembered quantity restored
        val haldi = parsed.first { it.name == haldiName }
        assertEquals("150", haldi.quantity)
        assertEquals("g", haldi.unit)

        // Known catalog item without history stays blank (no forced default)
        val salt = parsed.first { it.name.contains("Salt") }
        assertEquals("", salt.quantity)

        val lemon = parsed.first { it.name.contains("Lemon") }
        assertEquals("6", lemon.quantity)
        assertEquals("pcs", lemon.unit)

        val bread = parsed.first { it.name.contains("Bread") }
        assertEquals("2", bread.quantity)
        assertEquals("pcs", bread.unit)

        // Unknown extra defaults to 1 pcs
        val extra = parsed.first { it.name == "MysteryGadget" }
        assertEquals("1", extra.quantity)
        assertEquals("pcs", extra.unit)
    }

    @Test
    fun monthlyWeekendAutoSchedule_alwaysLandsOnSaturdayOrSundayAndResetsChecks() {
        // Test every day across a week in Jan 2026
        for (day in 10..20) {
            val d = TodoTaskHelper.localDateToEpochDay(2026, 0, day)
            val nextSat = TodoTaskHelper.nextMonthWeekendEpochDay(d, Calendar.SATURDAY)
            val nextSun = TodoTaskHelper.nextMonthWeekendEpochDay(d, Calendar.SUNDAY)
            assertTrue("Expected weekend for nextSat from Jan $day", TodoTaskHelper.isWeekend(nextSat))
            assertTrue("Expected weekend for nextSun from Jan $day", TodoTaskHelper.isWeekend(nextSun))
        }

        val jan18 = TodoTaskHelper.localDateToEpochDay(2026, 0, 18) // Sunday Jan 18, 2026
        val items = listOf(
            GroceryChecklistItem("1", "Mustard Oil (Sarso Tel)", "2", "L", GroceryCatalogHelper.CAT_ESSENTIALS, isChecked = true),
            GroceryChecklistItem("2", "Haldi (Turmeric Powder)", "200", "g", GroceryCatalogHelper.CAT_MASALA, isChecked = true)
        )
        val monthlyTask = TodoTaskItem(
            id = "monthly_weekend_pantry",
            title = "Monthly Pantry",
            dueEpochDay = jan18,
            recurrence = TaskRecurrence.MONTHLY,
            monthlyWeekendOnly = true,
            checklistItems = items
        )

        val (rolled, didRollOver) = TodoTaskHelper.applyTaskCompletion(monthlyTask, today = jan18, nowMillis = 999L)
        assertTrue(didRollOver)
        assertFalse(rolled.isDone)
        assertTrue("Rolled date must fall on Saturday or Sunday", TodoTaskHelper.isWeekend(rolled.dueEpochDay!!))
        assertTrue("All items should reset to unchecked", rolled.checklistItems.none { it.isChecked })
        assertEquals("2 L", rolled.checklistItems.first { it.name.contains("Mustard Oil") }.qtyLabel)
        assertEquals("200 g", rolled.checklistItems.first { it.name.contains("Haldi") }.qtyLabel)
        assertEquals("Monthly (Sat/Sun)", TodoTaskHelper.recurrenceLabel(rolled))
    }

    @Test
    fun formatForShare_andMoshiRoundTripWorkCleanly() {
        val items = listOf(
            GroceryChecklistItem("1", "Toor Dal (Arhar)", "1", "kg", GroceryCatalogHelper.CAT_PULSES, isChecked = false),
            GroceryChecklistItem("2", "Garam Masala", "", "g", GroceryCatalogHelper.CAT_MASALA, isChecked = false),
            GroceryChecklistItem("3", "Salt (Namak / Iodized)", "2", "kg", GroceryCatalogHelper.CAT_ESSENTIALS, isChecked = true)
        )
        val shared = GroceryCatalogHelper.formatForShare("Weekend Grocery", items)
        assertTrue(shared.contains("*Weekend Grocery*"))
        assertTrue(shared.contains("☐ Toor Dal (Arhar) - 1 kg"))
        assertTrue(shared.contains("☐ Garam Masala\n") || shared.endsWith("☐ Garam Masala"))
        assertTrue(shared.contains("✓ Salt (Namak / Iodized) - 2 kg"))

        val legacyJson = """{"todoTasks":[{"id":"old","title":"Legacy task"}]}"""
        val legacyDecoded = settingsAdapter.fromJson(legacyJson)
        assertNotNull(legacyDecoded)
        assertTrue(legacyDecoded!!.todoTasks.first().checklistItems.isEmpty())
        assertTrue(legacyDecoded.lastGroceryQuantities.isEmpty())
        assertTrue(legacyDecoded.lastGroceryPlaces.isEmpty())
        assertFalse(legacyDecoded.todoTasks.first().monthlyWeekendOnly)

        val roundTrip = AppSettings(
            lastGroceryQuantities = mapOf("haldi (turmeric powder)" to "250|g"),
            lastGroceryPlaces = mapOf("haldi (turmeric powder)" to "Sarai"),
            todoTasks = listOf(
                TodoTaskItem(
                    id = "g1",
                    title = "Weekend Grocery",
                    monthlyWeekendOnly = true,
                    checklistItems = items
                )
            )
        )
        val decoded = settingsAdapter.fromJson(settingsAdapter.toJson(roundTrip))!!
        assertEquals("250|g", decoded.lastGroceryQuantities["haldi (turmeric powder)"])
        assertEquals("Sarai", decoded.lastGroceryPlaces["haldi (turmeric powder)"])
        assertTrue(decoded.todoTasks.first().monthlyWeekendOnly)
    }

    @Test
    fun cheapMarkets_tagsMasalaToSarai_remembersPlace_andGroupsShareOutput() {
        val haldi = GroceryCatalogHelper.CATALOG.first { it.name.contains("Haldi") }
        val garam = GroceryCatalogHelper.CATALOG.first { it.name == "Garam Masala" }
        val aloo = GroceryCatalogHelper.CATALOG.first { it.name.contains("Potato") }

        val rawItems = listOf(
            GroceryCatalogHelper.toChecklistItem(haldi).copy(quantity = "200", unit = "g"),
            GroceryCatalogHelper.toChecklistItem(garam).copy(quantity = "100", unit = "g"),
            GroceryCatalogHelper.toChecklistItem(aloo).copy(quantity = "2", unit = "kg", preferredPlace = "Mandi")
        )

        val (tagged, count) = GroceryCatalogHelper.tagMasalaItemsWithPlace(rawItems, "Sarai")
        assertEquals(2, count)
        assertEquals("Sarai", tagged.first { it.name == haldi.name }.preferredPlace)
        assertEquals("Sarai", tagged.first { it.name == garam.name }.preferredPlace)
        assertEquals("Mandi", tagged.first { it.name == aloo.name }.preferredPlace)

        val savedPlaces = GroceryCatalogHelper.recordLastPlaces(emptyMap(), tagged)
        val reloadedHaldi = GroceryCatalogHelper.toChecklistItem(haldi, emptyMap(), savedPlaces)
        assertEquals("Sarai", reloadedHaldi.preferredPlace)

        val grouped = GroceryCatalogHelper.groupItemsByPlace(tagged)
        assertEquals("Sarai", grouped.first().first)
        assertEquals(2, grouped.first().second.size)

        val fullShare = GroceryCatalogHelper.formatForShare("Weekend Grocery", tagged)
        assertTrue(fullShare.contains("_Sarai_"))
        assertTrue(fullShare.contains("_Mandi_"))

        val saraiOnlyShare = GroceryCatalogHelper.formatForShare("Weekend Grocery", tagged, filterPlace = "Sarai")
        assertTrue(saraiOnlyShare.contains("*Weekend Grocery · Sarai*"))
        assertTrue(saraiOnlyShare.contains("Haldi"))
        assertFalse(saraiOnlyShare.contains("Potato"))

        val alertTask = TodoTaskItem(
            id = "market_task",
            title = "Weekend Grocery",
            checklistItems = tagged
        )
        val saraiAlertItems = GroceryCatalogHelper.itemsForPlaceAlert("sarai", listOf(alertTask))
        assertEquals(2, saraiAlertItems.size)
        assertTrue(saraiAlertItems.all { it.preferredPlace == "Sarai" })
    }

    @Test
    fun whatsAppAutoFix_cleansHeadersFractionsTyposMarketsAndDuplicates() {
        val messyMessage = """
            [19/12, 9:15 AM] Mom: *Grocery List*
            *Sarai:*
            • 200 grms hldi
            • 100g malasala garam
            • jeera @ Sarai
            *Mandi:*
            - 1 kg alooo
            - ½ kg piyaz
            - 1 kg potato
            - half kg toordal + 1 pao tamater
        """.trimIndent()

        val report = GroceryCatalogHelper.parseListTextWithReport(
            rawText = messyMessage,
            knownPlaceNames = listOf("Sarai", "Mandi")
        )
        assertTrue("Expected auto-fix summary notes", report.autoFixes.isNotEmpty())
        assertEquals(1, report.mergedDuplicates)

        val haldi = report.items.first { it.name.contains("Haldi") }
        assertEquals("200", haldi.quantity)
        assertEquals("g", haldi.unit)
        assertEquals("Sarai", haldi.preferredPlace)

        val jeera = report.items.first { it.name.contains("Jeera (Cumin") }
        assertEquals("Sarai", jeera.preferredPlace)

        // Merged 1 kg alooo + 1 kg potato = 2 kg Potato (Aloo)
        val potato = report.items.first { it.name.contains("Potato") }
        assertEquals("2", potato.quantity)
        assertEquals("kg", potato.unit)
        assertEquals("Mandi", potato.preferredPlace)

        val onion = report.items.first { it.name.contains("Onion") }
        assertEquals("0.5", onion.quantity)
        assertEquals("kg", onion.unit)

        val toor = report.items.first { it.name.contains("Toor Dal") }
        assertEquals("0.5", toor.quantity)
        assertEquals("kg", toor.unit)

        val tomato = report.items.first { it.name.contains("Tomato") }
        assertEquals("250", tomato.quantity)
        assertEquals("g", tomato.unit)
    }

    @Test
    fun voiceInput_fixesKilogFillerAndMultiWordLocation() {
        val spoken = "just 3 kilog chana dal at sarai station"

        val report = GroceryCatalogHelper.parseListTextWithReport(spoken)
        assertEquals(1, report.items.size)
        val item = report.items.first()
        assertEquals("Chana Dal", item.name)
        assertEquals("3", item.quantity)
        assertEquals("kg", item.unit)
        assertEquals("Sarai Station", item.preferredPlace)

        val draft = com.example.ui.components.VoiceTaskParser.parse(spoken)
        assertEquals("Sarai Station", draft.locationHint)
        assertTrue("Expected kilog normalized to kg in title: ${draft.title}", draft.title.contains("3 kg chana dal", ignoreCase = true))
    }
}
