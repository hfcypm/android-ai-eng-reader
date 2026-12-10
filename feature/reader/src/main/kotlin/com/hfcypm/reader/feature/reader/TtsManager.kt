/**
 * TtsManager.kt — 系统 TTS 封装（feature:reader）
 *
 * 职责：单词/整句朗读的 TextToSpeech 薄封装：按文种自适应
 * （含 CJK 字符 → 中文 zh-CN，否则美式英语 en-US），
 * 语速可配（0.75x-1.5x，来自 AppSettings.ttsRate）。
 * 系统 TTS 就绪前的调用直接忽略，不排队。
 */
package com.hfcypm.reader.feature.reader

import android.content.Context
import android.speech.tts.TextToSpeech
import java.util.Locale

/**
 * TextToSpeech 薄封装（单词/句子朗读）。
 * 以配置语速（AppSettings.ttsRate，0.75x-1.5x）朗读英文或中文。
 */
class TtsManager(
    context: Context,
    /** TTS 引擎就绪回调。 */
    private val onReady: () -> Unit = {},
) {
    /** TTS 引擎实例。 */
    private var tts: TextToSpeech? = null

    /** 引擎是否就绪。 */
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

    /** 朗读文本（未就绪或空文本直接忽略）；rate 为语速倍率。 */
    fun speak(text: String, rate: Float = 1.0f) {
        if (!ready || text.isBlank()) return
        // 按文种选择发音语言：含 CJK 字符用中文（zh-CN），否则美式英语；
        // 引擎缺少对应语种时 setLanguage 返回错误，仍以默认语音兜底朗读。
        tts?.language = if (text.any { it.code in 0x4E00..0x9FFF }) Locale.CHINA else Locale.US
        tts?.setSpeechRate(rate.coerceIn(0.5f, 2.0f))
        tts?.speak(text, TextToSpeech.QUEUE_FLUSH, null, "reader_tts")
    }

    /** 释放 TTS 引擎。 */
    fun shutdown() {
        tts?.shutdown()
        tts = null
        ready = false
    }
}
