package com.hfcypm.reader.feature.reader

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * Thin TextToSpeech wrapper for word / sentence reading.
 * Speaks English with the configured rate (0.75x-1.5x via AppSettings.ttsRate).
 */
class TtsManager(
    context: Context,
    private val onReady: () -> Unit = {},
) {
    private var tts: TextToSpeech? = null
    private var ready = false

    init {
        @Suppress("DEPRECATION")
        tts = TextToSpeech(context.applicationContext) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.US
                ready = true
                onReady()
            }
        }
    }

    fun speak(text: String, rate: Float = 1.0f) {
        if (!ready || text.isBlank()) return
        tts?.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "reader_tts")
    }

    fun shutdown() {
        tts?.shutdown()
        tts = null
        ready = false
    }
}
