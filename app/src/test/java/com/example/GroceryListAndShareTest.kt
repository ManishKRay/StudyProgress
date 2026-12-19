package com.example

import com.example.data.model.AppSettings
import com.example.data.model.GroceryChecklistItem
import com.example.data.model.TodoTaskItem
import com.example.ui.components.GroceryCatalogHelper
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class GroceryListAndShareTest {

    private val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
    private val settingsAdapter = moshi.adapter(AppSettings::class.java)

    @Test
    fun catalogSearch_findsPulsesGrainsMasalaVegetablesSaltAndSugar() {
        val dalResults = GroceryCatalogHelper.searchCatalog("dal", GroceryCatalogHelper.CAT_PULSES)
        assertTrue(dalResults.any { it.name.contains("Toor Dal") })
        assertTrue(dalResults.any { it.name.contains("Moong Dal") })
        assertTrue(dalResults.any { it.name.contains("Masoor Dal") })

        val grainResults = GroceryCatalogHelper.searchCatalog("grain", GroceryCatalogHelper.CAT_ESSENTIALS)
        assertTrue(grainResults.any { it.name.contains("Wheat (Gehu)") })
        assertTrue(grainResults.any { it.name.contains("Bajra") })
        assertTrue(grainResults.any { it.name.contains("Jowar") })
        assertTrue(grainResults.any { it.name.contains("Ragi") })
        assertTrue(grainResults.any { it.name.contains("Oats") })

        val masalaResults = GroceryCatalogHelper.searchCatalog("masala", GroceryCatalogHelper.CAT_MASALA)
        assertTrue(masalaResults.any { it.name.contains("Haldi") })
        assertTrue(masalaResults.any { it.name.contains("Garam Masala") })

        val vegResults = GroceryCatalogHelper.searchCatalog("aloo", GroceryCatalogHelper.CAT_VEGETABLES)
        assertTrue(vegResults.any { it.name.contains("Potato") })

        assertTrue(GroceryCatalogHelper.searchCatalog("sugar").any { it.name.contains("Sugar") })
        assertTrue(GroceryCatalogHelper.searchCatalog("salt").any { it.name.contains("Salt") })
        assertTrue(GroceryCatalogHelper.searchCatalog("namak").any { it.name.contains("Salt") })
        assertTrue(GroceryCatalogHelper.searchCatalog("cheeni").any { it.name.contains("Sugar") })

        val starter = GroceryCatalogHelper.essentialsStarterPack()
        assertTrue(starter.any { it.name.contains("Wheat") })
        assertTrue(starter.any { it.name.contains("Rice") })
        assertTrue(starter.any { it.name.contains("Salt") })
        assertTrue(starter.any { it.name.contains("Sugar") })
        assertTrue(starter.any { it.name.contains("Toor Dal") })
    }

    @Test
    fun parseListText_detectsQuantitiesUnitsAndDefaultsExtrasToPcs() {
        val rawWhatsApp = """
            - 2 kg aloo
            • 500gm toor dal
            1. Sugar 2kg
            Salt
            6 lemon
            Bread x2
            MysteryGadget
        """.trimIndent()

        val parsed = GroceryCatalogHelper.parseListText(rawWhatsApp)
        assertEquals(7, parsed.size)

        val potato = parsed.first { it.name.contains("Potato") }
        assertEquals("2", potato.quantity)
        assertEquals("kg", potato.unit)

        val dal = parsed.first { it.name.contains("Toor Dal") }
        assertEquals("500", dal.quantity)
        assertEquals("g", dal.unit)

        val sugar = parsed.first { it.name.contains("Sugar") }
        assertEquals("2", sugar.quantity)
        assertEquals("kg", sugar.unit)

        val salt = parsed.first { it.name.contains("Salt") }
        assertEquals("1", salt.quantity)
        assertEquals("kg", salt.unit)

        val lemon = parsed.first { it.name.contains("Lemon") }
        assertEquals("6", lemon.quantity)
        assertEquals("pcs", lemon.unit)

        val bread = parsed.first { it.name.contains("Bread") }
        assertEquals("2", bread.quantity)
        assertEquals("pcs", bread.unit)

        val extra = parsed.first { it.name == "MysteryGadget" }
        assertEquals("1", extra.quantity)
        assertEquals("pcs", extra.unit)
    }

    @Test
    fun formatForShare_andMoshiRoundTripWorkCleanly() {
        val items = listOf(
            GroceryChecklistItem("1", "Toor Dal (Arhar)", "1", "kg", GroceryCatalogHelper.CAT_PULSES, isChecked = false),
            GroceryChecklistItem("2", "Salt (Namak)", "1", "kg", GroceryCatalogHelper.CAT_ESSENTIALS, isChecked = true)
        )
        val shared = GroceryCatalogHelper.formatForShare("Sunday Grocery", items)
        assertTrue(shared.contains("*Sunday Grocery*"))
        assertTrue(shared.contains("☐ Toor Dal (Arhar) - 1 kg"))
        assertTrue(shared.contains("✓ Salt (Namak) - 1 kg"))

        val legacyJson = """{"todoTasks":[{"id":"old","title":"Legacy task"}]}"""
        val legacyDecoded = settingsAdapter.fromJson(legacyJson)
        assertNotNull(legacyDecoded)
        assertTrue(legacyDecoded!!.todoTasks.first().checklistItems.isEmpty())

        val roundTrip = AppSettings(
            todoTasks = listOf(
                TodoTaskItem(id = "g1", title = "Sunday Grocery", checklistItems = items)
            )
        )
        val decoded = settingsAdapter.fromJson(settingsAdapter.toJson(roundTrip))
        assertEquals(2, decoded!!.todoTasks.first().checklistItems.size)
        assertEquals("1 kg", decoded.todoTasks.first().checklistItems.first().qtyLabel)
    }

    @Test
    fun oilsMasalaMonthlyPack_andNextMonthAutoRolloverResetChecks() {
        val oils = GroceryCatalogHelper.searchCatalog("oil")
        assertTrue(oils.any { it.name.contains("Mustard Oil") })
        assertTrue(oils.any { it.name.contains("Sunflower") })
        assertTrue(oils.any { it.name.contains("Coconut Oil") })
        assertTrue(oils.any { it.name.contains("Olive Oil") })
        assertTrue(oils.any { it.name.contains("Groundnut") })
        assertTrue(oils.any { it.name.contains("Sesame Oil") })
        assertTrue(oils.any { it.name.contains("Rice Bran") })

        val masalas = GroceryCatalogHelper.searchCatalog("masala")
        assertTrue(masalas.any { it.name.contains("Biryani Masala") })
        assertTrue(masalas.any { it.name.contains("Tandoori Masala") })
        assertTrue(masalas.any { it.name.contains("Nutmeg") })

        val monthlyPack = GroceryCatalogHelper.monthlyPantryPack()
        assertTrue(monthlyPack.size >= 25)
        // Ensure no duplicate item names
        assertEquals(monthlyPack.size, monthlyPack.map { it.name }.toSet().size)
        assertEquals("2 L", monthlyPack.first { it.name.contains("Mustard Oil") }.qtyLabel)
        assertEquals("200 g", monthlyPack.first { it.name.contains("Haldi") }.qtyLabel)
        assertEquals("10 kg", monthlyPack.first { it.name.contains("Atta") }.qtyLabel)

        // Completing a monthly grocery list rolls due date to next month & unchecks items while keeping quantities
        val jan18 = com.example.ui.components.TodoTaskHelper.localDateToEpochDay(2026, 0, 18)
        val feb18 = com.example.ui.components.TodoTaskHelper.localDateToEpochDay(2026, 1, 18)
        val checkedPack = monthlyPack.map { it.copy(isChecked = true) }
        val monthlyTask = TodoTaskItem(
            id = "monthly_pantry",
            title = "Monthly Pantry",
            dueEpochDay = jan18,
            recurrence = com.example.data.model.TaskRecurrence.MONTHLY,
            checklistItems = checkedPack
        )

        val (rolled, didRollOver) = com.example.ui.components.TodoTaskHelper.applyTaskCompletion(
            monthlyTask,
            today = jan18,
            nowMillis = 123456L
        )
        assertTrue(didRollOver)
        assertEquals(false, rolled.isDone)
        assertEquals(feb18, rolled.dueEpochDay)
        assertTrue("All items should reset to unchecked for next month", rolled.checklistItems.none { it.isChecked })
        assertEquals("2 L", rolled.checklistItems.first { it.name.contains("Mustard Oil") }.qtyLabel)
        assertEquals("200 g", rolled.checklistItems.first { it.name.contains("Haldi") }.qtyLabel)
    }
}
