package com.example

import com.example.ai.OfflineVoiceAssistant
import com.example.ai.VoiceAssistantAction
import com.example.ai.VoicePageContext
import com.example.ai.applyTrainingAliases
import com.example.data.model.AppSettings
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VoiceAssistantModelsTest {

    private val assistant = OfflineVoiceAssistant()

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
    fun offlineAssistant_parsesGroceryWithFillerKilogAndMarket() {
        val ctx = VoicePageContext(activeTab = "TASKS")
        val res = assistant.processCommand("just 3 kilog chana dal at sarai station", ctx)
        val action = res.action as VoiceAssistantAction.AddGrocery
        assertEquals("Sarai Station", action.place)
        assertTrue(res.fixedInputText.contains("Chana Dal"))
        assertTrue(res.fixedInputText.contains("3 kg"))
        assertTrue(res.fixedInputText.contains("Sarai Station"))
    }

    @Test
    fun offlineAssistant_addsChapterWithPagesAndFixesTypos() {
        val ctx = VoicePageContext(
            activeTab = "BOOKS",
            selectedBookTitle = "Indian Polity",
            bookTitles = listOf("Indian Polity", "Modern History")
        )
        val res = assistant.processCommand("add chapter 3 fundmntal rghts page 45 to 68 in polity", ctx)
        val action = res.action as VoiceAssistantAction.AddChapterPages
        assertEquals("Indian Polity", action.bookTitle)
        assertEquals("Chapter 3: Fundamental Rights", action.chapterTitle)
        assertEquals(45, action.startPage)
        assertEquals(68, action.endPage)
    }

    @Test
    fun offlineAssistant_handlesFixTextForBooksPage() {
        val ctx = VoicePageContext(activeTab = "BOOKS")
        val res = assistant.processCommand("fix text: ch 4 drctve prnciples p 69-82", ctx)
        val action = res.action as VoiceAssistantAction.FixText
        assertEquals("Chapter 4: Directive Principles p.69–82", action.fixedText)
    }

    @Test
    fun offlineAssistant_handlesFocusNovelSummarySearchAndTraining() {
        val focusRes = assistant.processCommand("start 45 minute focus", VoicePageContext("POMODORO"))
        val focusAction = focusRes.action as VoiceAssistantAction.StartFocus
        assertEquals(45, focusAction.minutes)
        assertEquals("FOCUS", focusAction.mode)

        val pauseRes = assistant.processCommand("pause timer", VoicePageContext("POMODORO"))
        assertEquals("PAUSE", (pauseRes.action as VoiceAssistantAction.ControlFocus).command)

        val novelRes = assistant.processCommand(
            "log page 120 in atomic habits",
            VoicePageContext("NOVELS", novelTitles = listOf("Atomic Habits"))
        )
        val novelAction = novelRes.action as VoiceAssistantAction.LogNovelPage
        assertEquals("Atomic Habits", novelAction.novelTitle)
        assertEquals(120, novelAction.page)

        val summaryRes = assistant.processCommand(
            "read my study summary for today",
            VoicePageContext("TODAY", overdueCount = 2, dueTodayCount = 5, openTasksCount = 3)
        )
        assertTrue(summaryRes.action is VoiceAssistantAction.ReadTodaySummary)
        assertTrue(summaryRes.spokenReply.contains("2 overdue"))
        assertTrue(summaryRes.spokenReply.contains("5 chapters"))

        val searchRes = assistant.processCommand("search fundamental rights", VoicePageContext("BOOKS"))
        assertEquals("Fundamental Rights", (searchRes.action as VoiceAssistantAction.SearchContent).query)

        val trainRes = assistant.processCommand("when i say sarai mean Sarai Station", VoicePageContext("TASKS"))
        val trainAction = trainRes.action as VoiceAssistantAction.TrainAlias
        assertEquals("sarai", trainAction.spokenPhrase)
        assertEquals("Sarai Station", trainAction.correctedText)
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
