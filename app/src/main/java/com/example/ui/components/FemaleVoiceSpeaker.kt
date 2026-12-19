package com.example.ui.components

import android.content.Context
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.Locale
import java.util.UUID

/**
 * On-device female voice speaker using Android TextToSpeech.
 * Prefers natural Indian English or US/UK female voices with warm pitch/rate.
 */
class FemaleVoiceSpeaker(context: Context) {
    private val _isSpeaking = MutableStateFlow(false)
    val isSpeaking: StateFlow<Boolean> = _isSpeaking.asStateFlow()

    private val _voiceLabel = MutableStateFlow("Female voice")
    val voiceLabel: StateFlow<String> = _voiceLabel.asStateFlow()

    private val _ready = MutableStateFlow(false)
    val ready: StateFlow<Boolean> = _ready.asStateFlow()

    private var tts: TextToSpeech? = null
    private var pendingText: String? = null

    init {
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                configureFemaleVoice()
                _ready.value = true
                pendingText?.let { text ->
                    pendingText = null
                    speak(text)
                }
            }
        }.apply {
            setOnUtteranceProgressListener(object : UtteranceProgressListener() {
                override fun onStart(utteranceId: String?) {
                    _isSpeaking.value = true
                }

                override fun onDone(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                @Deprecated("Deprecated in Java")
                override fun onError(utteranceId: String?) {
                    _isSpeaking.value = false
                }

                override fun onStop(utteranceId: String?, interrupted: Boolean) {
                    _isSpeaking.value = false
                }
            })
        }
    }

    private fun configureFemaleVoice() {
        val engine = tts ?: return
        val preferredLocales = listOf(Locale("en", "IN"), Locale.US, Locale.UK)
        val voices = runCatching { engine.voices }.getOrNull().orEmpty()

        val femaleHints = listOf("female", "f00", "sfg", "tpf", "tpc", "ene", "enc", "end", "ena", "fis", "gba", "gbc", "neural")
        val maleAvoidHints = listOf("male", "iom", "iol", "iob", "iod", "tpd", "sfb", "gbb", "gbd")

        fun scoreVoice(v: Voice): Int {
            val n = v.name.lowercase(Locale.ROOT)
            val isEnglish = v.locale.language.equals("en", ignoreCase = true)
            if (!isEnglish) return -1
            var score = 0
            if (v.locale.country.equals("IN", ignoreCase = true)) score += 60
            else if (v.locale.country.equals("US", ignoreCase = true)) score += 35
            else if (v.locale.country.equals("GB", ignoreCase = true)) score += 30
            if (femaleHints.any { it in n }) score += 50
            if ("female" in v.features.joinToString(" ").lowercase(Locale.ROOT)) score += 80
            if (maleAvoidHints.any { it in n && "female" !in n }) score -= 60
            if (!v.isNetworkConnectionRequired) score += 10
            return score
        }

        val bestFemale = voices
            .map { it to scoreVoice(it) }
            .filter { it.second > 0 }
            .maxByOrNull { it.second }
            ?.first

        if (bestFemale != null) {
            runCatching { engine.voice = bestFemale }
            val localeTag = bestFemale.locale.displayCountry.ifBlank { bestFemale.locale.language.uppercase() }
            _voiceLabel.value = "Mira · $localeTag"
        } else {
            val fallback = preferredLocales.firstOrNull { locale ->
                val res = engine.setLanguage(locale)
                res != TextToSpeech.LANG_MISSING_DATA && res != TextToSpeech.LANG_NOT_SUPPORTED
            }
            _voiceLabel.value = if (fallback != null) "Mira · ${fallback.country}" else "Mira voice"
        }

        // Gentle, warm female vocal tuning
        engine.setPitch(1.06f)
        engine.setSpeechRate(0.97f)
    }

    fun speak(text: String) {
        val cleaned = text
            .replace(Regex("[*_`#]+"), "")
            .replace(Regex("\\s+"), " ")
            .trim()
        if (cleaned.isBlank()) return
        val engine = tts ?: return
        if (!_ready.value) {
            pendingText = cleaned
            return
        }
        val utteranceId = "mira_${UUID.randomUUID()}"
        engine.speak(cleaned, TextToSpeech.QUEUE_FLUSH, null, utteranceId)
    }

    fun stop() {
        pendingText = null
        runCatching { tts?.stop() }
        _isSpeaking.value = false
    }

    fun shutdown() {
        stop()
        runCatching { tts?.shutdown() }
        tts = null
    }
}
