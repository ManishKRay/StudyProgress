package com.example

import com.example.ai.VoiceAssistantAction
import com.example.ai.VoicePageContext
import com.example.ai.applyTrainingAliases
import com.example.ai.parseVoiceAssistantResponse
import com.example.data.model.AppSettings
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceAssistantModelsTest {

    @Test
    fun applyTrainingAliases_replacesWholeWordsCaseInsensitively() {
        val aliases = mapOf(
            "sarai" to "Sarai Station",
            "laxmi" to "Laxmikanth Polity"
        )
        val output = applyTrainingAliases("just 3 kg chana dal at sarai and read laxmi", aliases)
        assertEquals("just 3 kg chana dal at Sarai Station and read Laxmikanth Polity", output)
    }

    @Test
    fun parseVoiceAssistantResponse_parsesAddGroceryAndChapterPages() {
        val groceryJson = """
            {
              "actionType": "ADD_GROCERY",
              "fixedText": "Chana Dal 3 kg @ Sarai Station",
              "spokenReply": "Added 3 kilograms of chana dal at Sarai Station.",
              "actionSummary": "Added Chana Dal (3 kg) · Sarai Station",
              "groceryText": "Chana Dal 3 kg @ Sarai Station",
              "place": "Sarai Station"
            }
        """.trimIndent()

        val groceryResult = parseVoiceAssistantResponse(groceryJson, modelUsed = "gemini-4-hydrogen")
        val groceryAction = groceryResult.action as VoiceAssistantAction.AddGrocery
        assertEquals("Chana Dal 3 kg @ Sarai Station", groceryAction.rawGroceryText)
        assertEquals("Sarai Station", groceryAction.place)

        val chapterJson = """
            {
              "actionType": "ADD_CHAPTER_PAGES",
              "fixedText": "Chapter 3: Fundamental Rights (p. 45–68)",
              "spokenReply": "Added chapter 3 Fundamental Rights from page 45 to 68.",
              "actionSummary": "Added Chapter 3 (p.45–68)",
              "bookTitle": "Indian Polity",
              "title": "Chapter 3: Fundamental Rights",
              "startPage": 45,
              "endPage": 68
            }
        """.trimIndent()

        val chapterResult = parseVoiceAssistantResponse(chapterJson)
        val chapterAction = chapterResult.action as VoiceAssistantAction.AddChapterPages
        assertEquals("Indian Polity", chapterAction.bookTitle)
        assertEquals("Chapter 3: Fundamental Rights", chapterAction.chapterTitle)
        assertEquals(45, chapterAction.startPage)
        assertEquals(68, chapterAction.endPage)
    }

    @Test
    fun pageContextPromptSummary_includesActivePageAndTrainedWords() {
        val ctx = VoicePageContext(
            activeTab = "BOOKS",
            selectedBookTitle = "Indian Polity",
            overdueCount = 2,
            dueTodayCount = 4,
            openTasksCount = 3,
            trainingAliases = mapOf("fr" to "Fundamental Rights")
        )
        val summary = ctx.toPromptSummary()
        assertTrue(summary.contains("Books & Chapters"))
        assertTrue(summary.contains("Indian Polity"))
        assertTrue(summary.contains("fr -> Fundamental Rights"))
        assertTrue(summary.contains("overdue=2"))
    }

    @Test
    fun appSettings_roundTripsVoiceAssistantFieldsWithMoshi() {
        val moshi = Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build()
        val adapter = moshi.adapter(AppSettings::class.java)
        val original = AppSettings(
            voiceAssistantEnabled = true,
            voiceAutoSpeakReply = false,
            voiceTrainingAliases = mapOf("sarai" to "Sarai Station")
        )
        val json = adapter.toJson(original)
        val restored = adapter.fromJson(json)!!
        assertEquals(true, restored.voiceAssistantEnabled)
        assertEquals(false, restored.voiceAutoSpeakReply)
        assertEquals("Sarai Station", restored.voiceTrainingAliases["sarai"])
    }
}
